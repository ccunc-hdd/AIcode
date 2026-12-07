#!/bin/bash
# 【占位符说明】本文件中的服务器地址、密钥、Token 与密码均为模拟占位值，非真实可用凭据，部署时请自行配置
# ============================================================
# MySQL 低代码平台主从复制搭建脚本（DBA 手动执行参考）
# 主库: 192.168.1.40  从库: 192.168.1.41
# ============================================================

# ================================================================
# 第一阶段: 主库操作（在 192.168.1.40 上以 root 执行 MySQL 命令）
# ================================================================

echo "=== [Step 1] 在主库创建专属复制账号 ==="
# 在主库 MySQL 中执行以下 SQL：
cat <<'MASTER_SQL'
-- 创建专用复制账号（仅允许从库 IP 连接）
CREATE USER 'replicator'@'192.168.1.41' IDENTIFIED WITH mysql_native_password BY 'CHANGE_ME_REPL_PASSWORD';
GRANT REPLICATION SLAVE ON *.* TO 'replicator'@'192.168.1.41';
FLUSH PRIVILEGES;

-- 确认账号权限已生效
SHOW GRANTS FOR 'replicator'@'192.168.1.41';
MASTER_SQL

echo ""
echo "=== [Step 2] 主库全量备份（使用 mysqldump 带锁确保一致性快照）==="
# 在主库服务器上执行以下 Shell 命令：
cat <<'MASTER_DUMP'
# 记录主库当前 Binlog 位点并备份所有 db_ 开头的库
# --master-data=2: 在 dump 文件中注释形式记录 CHANGE MASTER 语句（从库恢复后无需手动查位点）
# --single-transaction: 利用 InnoDB MVCC 快照，对 InnoDB 表无锁备份
# --databases: 按需选择要同步的数据库（可使用通配符扩展）
mysqldump \
  -h 127.0.0.1 -u root -p \
  --master-data=2 \
  --single-transaction \
  --routines \
  --triggers \
  --databases $(mysql -u root -p -N -e "SHOW DATABASES LIKE 'db_%'" | tr '\n' ' ') \
  > /tmp/master_full_backup.sql

echo "备份完成，查看当前位点（用于后续从库配置）："
grep "CHANGE MASTER" /tmp/master_full_backup.sql | head -5
MASTER_DUMP


# ================================================================
# 第二阶段: 从库操作（在 192.168.1.41 上执行）
# ================================================================

echo ""
echo "=== [Step 3] 将备份文件传输到从库并恢复 ==="
cat <<'SLAVE_RESTORE'
# 从主库拷贝备份文件到从库
scp root@192.168.1.40:/tmp/master_full_backup.sql /tmp/

# 在从库 MySQL 中恢复数据
mysql -u root -p < /tmp/master_full_backup.sql
SLAVE_RESTORE

echo ""
echo "=== [Step 4] 在从库 MySQL 中配置主从复制并启动 ==="
cat <<'SLAVE_SQL'
-- 【重要】将以下参数替换为实际值（从 master_full_backup.sql 中 grep "CHANGE MASTER" 查看）
-- 示例：MASTER_LOG_FILE='mysql-bin.000123', MASTER_LOG_POS=4096

CHANGE MASTER TO
  MASTER_HOST     = '192.168.1.40',
  MASTER_USER     = 'replicator',
  MASTER_PASSWORD = 'CHANGE_ME_REPL_PASSWORD',
  MASTER_LOG_FILE = 'mysql-bin.XXXXXX',  -- 替换为备份时记录的 Binlog 文件名
  MASTER_LOG_POS  = XXXXXX;              -- 替换为备份时记录的 Binlog 位点

-- 启动从库复制线程
START SLAVE;
-- MySQL 8.0.22+ 使用新语法
-- START REPLICA;
SLAVE_SQL

echo ""
echo "=== [Step 5] 验证主从同步状态 ==="
cat <<'VERIFY_SQL'
-- 在从库执行，验证以下两行均为 Yes 则说明主从复制正常运行：
SHOW SLAVE STATUS\G
-- MySQL 8.0.22+ 使用新语法
-- SHOW REPLICA STATUS\G

-- 关注以下两个关键字段：
--   Slave_IO_Running:  Yes   ← I/O 线程正在拉取主库 Binlog
--   Slave_SQL_Running: Yes   ← SQL 线程正在重放 Binlog（同步 DDL 和 DML）
--   Seconds_Behind_Master: 0 ← 主从延迟（越小越好，0 表示完全同步）

-- 验证低代码租户库是否在同步列表中（应返回所有 db_xxx 库的行）
SHOW SLAVE STATUS\G
-- 检查 Replicate_Wild_Do_Table 字段是否为 db_%.%
VERIFY_SQL

echo ""
echo "=== [Step 6] 模拟验证低代码 DDL 自动同步 ==="
cat <<'DDL_TEST_SQL'
-- 在主库执行以下模拟 DDL：
-- （这模拟了低代码前端新增一个模型字段后，后端在主库执行的 ALTER TABLE）

USE db_testapp;  -- 替换为任意一个真实存在的租户库
ALTER TABLE lc_data_test_model ADD COLUMN test_slave_sync VARCHAR(100) DEFAULT NULL COMMENT '主从同步测试字段';

-- 随后立刻在从库查询，应能看到该字段已同步：
SHOW COLUMNS FROM db_testapp.lc_data_test_model LIKE 'test_slave_sync';
-- 预期：返回字段信息则说明 DDL 已自动同步到从库 ✓

-- 清理测试字段
ALTER TABLE db_testapp.lc_data_test_model DROP COLUMN test_slave_sync;
DDL_TEST_SQL

echo ""
echo "✅ 主从复制配置指引输出完成，请按顺序手动在对应机器上执行以上 SQL 和 Shell 命令。"
