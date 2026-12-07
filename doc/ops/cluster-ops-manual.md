> 【占位符说明】本文档中的服务器地址、密钥与密码均为模拟占位值，非真实可用凭据，部署时请自行配置。
# 惠点点智能开发平台 — 集群与负载均衡运维手册

> **版本**：v1.0 | **更新**：2026-05-11  
> **适用范围**：`base-ry` 主应用 + lowCode/AI/File/Sync 扩展模块  
> **前置阅读**：`doc/plans/2026-04-14-cluster-solution-a-plus.md`

---

## 一、快速说明：单机 vs 集群模式

本系统已内置集群开关，**一个配置项**即可切换模式，无需重新编译部署代码。

| 模式 | 配置值 | 适用场景 |
|---|---|---|
| **单机（默认）** | `huidiandian.cluster.enabled: false` | 开发环境、小规模生产 |
| **集群** | `huidiandian.cluster.enabled: true` | 生产多节点、高可用部署 |

开关影响范围：

| 组件 | 单机（false） | 集群（true） |
|---|---|---|
| Quartz 定时任务 | 内存模式（RAMJobStore），无需数据库表 | JDBC 集群锁，需 QRTZ_* 表 |
| AI 提示词同步 MQ | CLUSTERING 单节点消费 | BROADCASTING 广播，每节点均消费 |
| RocketMQ | 可关闭（`rocketmq.enabled: false`） | 必须开启（`rocketmq.enabled: true`） |

---

## 二、服务器资源规划（最小集群）

| 角色 | 数量 | 推荐配置 | IP 示例 |
|---|---|---|---|
| 应用节点 | 2 | 4C8G | `192.168.1.11`, `192.168.1.12` |
| Nginx 接入层 | 2 | 2C2G | `192.168.1.20`(主), `192.168.1.21`(备) |
| VIP（虚拟 IP） | 1 | — | `192.168.1.100`（Keepalived 管理） |
| MySQL 主库 | 1 | 8C16G | `192.168.1.40` |
| MySQL 从库 | 1 | 8C16G | `192.168.1.41` |
| Redis 节点 | 3（1主+2副本） | 2C4G | `192.168.1.50/51/52:6379` |
| Redis 哨兵 | 3 | 与 Redis 共置 | 端口 `26379` |
| RocketMQ | 2 Master + 2 Slave | 4C8G | `192.168.1.60`, `192.168.1.61` |
| NFS 存储 | 1 | 按容量定 | `192.168.1.30` |

> **云端提示**：可用 RDS 代替自建 MySQL 主从，用 OSS/MinIO 代替 NFS，用云厂商 Redis 集群代替自建 Sentinel，可大幅降低运维成本。

---

## 三、集群启用步骤（按序执行）

### Step 1：时钟同步（NTP）— 所有节点执行

> [!IMPORTANT]
> Quartz 集群强依赖节点时钟一致，**必须首先完成**，节点时差建议 < 1s。

```bash
# CentOS / RHEL
yum install -y chrony
systemctl enable chronyd --now

# 验证同步状态，System time offset 应 < 0.1s
chronyc tracking
```

---

### Step 2：确认 Quartz 数据库表已初始化

> 💡 系统的默认初始化 SQL 脚本（如 `init.sql` 或 `base-ry.sql`）中**已自带完整的 QRTZ_* 系列表结构**。如果是首次建库或日常环境，无需额外导入。

只需连接至 MySQL 主库，运行以下命令验证表结构是否已经存在：
验证（应有 11 张 QRTZ_* 表）：

```sql
SHOW TABLES LIKE 'QRTZ_%';
-- 预期：QRTZ_BLOB_TRIGGERS / QRTZ_CALENDARS / QRTZ_CRON_TRIGGERS
--       QRTZ_FIRED_TRIGGERS / QRTZ_JOB_DETAILS / QRTZ_LOCKS
--       QRTZ_PAUSED_TRIGGER_GRPS / QRTZ_SCHEDULER_STATE
--       QRTZ_SIMPLE_TRIGGERS / QRTZ_SIMPROP_TRIGGERS / QRTZ_TRIGGERS
```

---

### Step 3：搭建 NFS 共享存储

**NFS 服务端**（`192.168.1.30`）：

```bash
yum install -y nfs-utils
mkdir -p /exports/huidiandian/{uploadPath,modules}
echo "/exports/huidiandian 192.168.1.0/24(rw,sync,no_subtree_check,no_root_squash)" >> /etc/exports
systemctl enable nfs-server --now
exportfs -arv
```

**所有应用节点**：

```bash
yum install -y nfs-utils
mkdir -p /mnt/nfs/huidiandian
mount -t nfs 192.168.1.30:/exports/huidiandian /mnt/nfs/huidiandian
echo "192.168.1.30:/exports/huidiandian /mnt/nfs/huidiandian nfs defaults,_netdev 0 0" >> /etc/fstab

# 验证
df -h | grep nfs
```

---

### Step 4：搭建 MySQL 主从复制（读写分离前置条件）

> [!IMPORTANT]
> 低代码平台的各微应用数据库（`db_{appKey}`）在运行时动态创建，因此从库配置必须使用通配符匹配而不能指定固定库名。

**4.1 主库配置文件追加** （`192.168.1.40`，`/etc/my.cnf` 或 `/etc/mysql/my.cnf`）：

```ini
[mysqld]
server-id  = 101
log-bin    = mysql-bin
binlog_format = ROW
sync_binlog = 1
innodb_flush_log_at_trx_commit = 1
```

**4.2 从库配置文件追加** （`192.168.1.41`）：

```ini
[mysqld]
server-id    = 102
read_only    = 1
super_read_only = 1

# 核心：通配符匹配所有动态创建的微应用数据库（db_xxx）
replicate-wild-do-table = db_%.%
```

两台机器均执行：
```bash
systemctl restart mysqld
```

**4.3 主库创建复制账号**（在主库 MySQL 执行）：

```sql
CREATE USER 'replicator'@'192.168.1.41'
  IDENTIFIED WITH mysql_native_password BY 'CHANGE_ME_REPL_PASSWORD';
GRANT REPLICATION SLAVE ON *.* TO 'replicator'@'192.168.1.41';
FLUSH PRIVILEGES;
```

**4.4 主库备份并传输到从库**（主库服务器执行）：

```bash
# --master-data=2 自动在 dump 中记录当前 Binlog 位点
mysqldump -u root -p \
  --master-data=2 --single-transaction --routines --triggers \
  --databases $(mysql -u root -p -N -e "SHOW DATABASES LIKE 'db_%'" | tr '\n' ' ') \
  > /tmp/master_full_backup.sql

# 传输到从库
scp /tmp/master_full_backup.sql root@192.168.1.41:/tmp/
```

**4.5 从库恢复并启动复制**（从库 MySQL 执行）：

```bash
# 恢复数据
mysql -u root -p < /tmp/master_full_backup.sql
```

```sql
-- 从备份文件查询位点（grep "CHANGE MASTER" /tmp/master_full_backup.sql）
CHANGE MASTER TO
  MASTER_HOST     = '192.168.1.40',
  MASTER_USER     = 'replicator',
  MASTER_PASSWORD = 'CHANGE_ME_REPL_PASSWORD',
  MASTER_LOG_FILE = 'mysql-bin.XXXXXX',  -- 替换实际文件名
  MASTER_LOG_POS  = XXXXXX;              -- 替换实际位点

START SLAVE;  -- MySQL 8.0.22+ 改为 START REPLICA;
```

**4.6 验证同步状态**（从库执行）：

```sql
SHOW SLAVE STATUS\G
-- Slave_IO_Running: Yes  ← Binlog 拉取正常
-- Slave_SQL_Running: Yes ← DDL/DML 重放正常
-- Seconds_Behind_Master: 0 ← 延迟为零
-- Replicate_Wild_Do_Table: db_%.% ← 确认通配符配置生效
```

> 完整操作脚本参见：`doc/ops/mysql-replication-setup.sh`  
> 配置文件模板：`doc/ops/mysql-master.cnf` / `doc/ops/mysql-slave.cnf`

---

### Step 5：部署 Redis 哨兵集群

Redis 主节点（`192.168.1.50`）关键配置（`/etc/redis/redis.conf`）：

```conf
bind 0.0.0.0
requirepass yourRedisPassword
masterauth yourRedisPassword
```

Redis 副本节点（`.51/.52`）额外追加：

```conf
replicaof 192.168.1.50 6379
```

三个哨兵节点各自执行（`/etc/redis/sentinel.conf`）：

```conf
sentinel monitor mymaster 192.168.1.50 6379 2
sentinel auth-pass mymaster yourRedisPassword
sentinel down-after-milliseconds mymaster 5000
sentinel failover-timeout mymaster 60000
sentinel parallel-syncs mymaster 1
```

```bash
redis-sentinel /etc/redis/sentinel.conf --daemonize yes
# 验证
redis-cli -h 192.168.1.50 -p 26379 sentinel masters
```

---

### Step 5：部署 RocketMQ 集群（2m-2s-async）

```bash
export ROCKETMQ_HOME=/opt/rocketmq

# 两个节点各启动一个 NameServer
nohup sh $ROCKETMQ_HOME/bin/mqnamesrv &

# Master-a（192.168.1.60）
nohup sh $ROCKETMQ_HOME/bin/mqbroker \
  -c $ROCKETMQ_HOME/conf/2m-2s-async/broker-a.properties &

# Slave-a（192.168.1.61）
nohup sh $ROCKETMQ_HOME/bin/mqbroker \
  -c $ROCKETMQ_HOME/conf/2m-2s-async/broker-a-s.properties &

# 验证：2 个 Master + 2 个 Slave 均 ONLINE
sh $ROCKETMQ_HOME/bin/mqadmin clusterList -n 192.168.1.60:9876
```

---

### Step 6：修改应用配置（两个应用节点相同）

**`application.yml`** 关键修改项：

```yaml
huidiandian:
  # 1. 上传路径改为 NFS 共享路径
  profile: /mnt/nfs/huidiandian/uploadPath
  # 2. 开启集群模式（核心开关）
  cluster:
    enabled: true

# 3. 开启 RocketMQ
rocketmq:
  enabled: true
  name-server: 192.168.1.60:9876;192.168.1.61:9876
  producer:
    group: huidiandian_app_producer_group

spring:
  lifecycle:
    timeout-per-shutdown-phase: 60s
  data:
    redis:
      # 4. 注释单机配置，启用哨兵配置
      sentinel:
        master: mymaster
        nodes:
          - 192.168.1.50:26379
          - 192.168.1.51:26379
          - 192.168.1.52:26379
      password: ${REDIS_PASSWORD:}
      timeout: 10s
      lettuce:
        pool:
          min-idle: 0
          max-idle: 16
          max-active: 32
          max-wait: -1ms
```

**`application-druid.yml`** 启用从库读写分离：

```yaml
slave:
  enabled: true    # 5. 开启从库
  url: jdbc:mysql://192.168.1.41:3306/base-ry?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=true&serverTimezone=GMT%2B8
  username: readonly_user
  password: ${DB_SLAVE_PASSWORD}
```

---

### Step 7：部署 Nginx + Keepalived（接入层 HA）

**Nginx 配置**（`/etc/nginx/conf.d/huidiandian.conf`，两台相同）：

```nginx
upstream huidiandian_backend {
    server 192.168.1.11:8080 max_fails=3 fail_timeout=30s;
    server 192.168.1.12:8080 max_fails=3 fail_timeout=30s;
    keepalive 32;
}

server {
    listen 80;
    server_name your-domain.com;
    root /workspace/dist;
    index index.html;
    gzip on;

    location / { try_files $uri $uri/ /index.html; }

    # 低代码构建产物（NFS 共享，强缓存）
    location /modules/ {
        alias /mnt/nfs/huidiandian/modules/;
        expires 30d;
        add_header Cache-Control "public, no-transform";
    }

    # 普通 API
    location /api/ {
        proxy_pass http://huidiandian_backend;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_next_upstream error timeout http_502 http_503;
        proxy_next_upstream_tries 2;
        proxy_connect_timeout 5s;
        proxy_read_timeout 120s;
    }

    # AI 接口（SSE 流式，必须关闭缓冲）
    location /api/ai/ {
        proxy_pass http://huidiandian_backend;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_buffering off;
        proxy_cache off;
        proxy_read_timeout 300s;
    }

    location = /api/health {
        proxy_pass http://huidiandian_backend/monitor/health;
    }
}
```

**Keepalived 主节点**（`192.168.1.20`，`/etc/keepalived/keepalived.conf`）：

```conf
vrrp_script chk_nginx {
    script "/bin/bash -c 'systemctl is-active nginx || exit 1'"
    interval 2
    weight -20
}

vrrp_instance VI_1 {
    state MASTER
    interface eth0
    virtual_router_id 51
    priority 100        # 备节点改为 80
    advert_int 1
    authentication { auth_type PASS; auth_pass hdd2026 }
    virtual_ipaddress { 192.168.1.100/24 }
    track_script { chk_nginx }
}
```

备节点（`192.168.1.21`）：`state BACKUP`，`priority 80`，其余相同。

```bash
systemctl enable nginx keepalived --now

# 验证 VIP 绑定
ip addr show eth0 | grep 192.168.1.100
# 停主节点 Nginx，VIP 应在 ≤2s 漂移到备节点
systemctl stop nginx
```

---

### Step 8：启动应用并验证

```bash
# 两个应用节点分别执行
export DB_MASTER_PASSWORD=yourMasterPwd
export DB_SLAVE_PASSWORD=yourSlavePwd
export REDIS_PASSWORD=yourRedisPassword

java -jar huidiandian-admin.jar --spring.profiles.active=druid
```

验证清单：

```bash
# 健康检查
curl http://192.168.1.11:8080/monitor/health   # Node A
curl http://192.168.1.12:8080/monitor/health   # Node B
curl http://192.168.1.100/api/health           # 经 VIP（验证负载均衡）
```

```sql
-- 验证 Quartz 集群注册（应有 2 条记录）
SELECT INSTANCE_NAME, LAST_CHECKIN_TIME FROM `base-ry`.QRTZ_SCHEDULER_STATE;
```

---

## 四、滚动升级（零停机部署）

以升级 Node A 为例，Node B 全程在线：

```bash
# 1. 从 Nginx upstream 临时摘除 Node A（注释 server 行后 reload）
nginx -s reload

# 2. 等待 Node A 当前请求处理完（优雅停机最多 60s）
kill -SIGTERM $(pgrep -f huidiandian-admin.jar)

# 3. 上传新 JAR 并重启
scp huidiandian-admin.jar root@192.168.1.11:/opt/app/
ssh root@192.168.1.11 "java -jar /opt/app/huidiandian-admin.jar &"

# 4. 健康检查通过后，恢复 Node A 到 Nginx upstream 并 reload
curl http://192.168.1.11:8080/monitor/health

# 5. 同法升级 Node B
```

---

## 五、常见问题排查

| 现象 | 排查步骤 |
|---|---|
| 启动报 `QRTZ_LOCKS table not found` | 确认 Step 2 已执行；`SHOW TABLES LIKE 'QRTZ_%'` 应有 11 张表 |
| 定时任务两个节点均执行 | 确认 `cluster.enabled: true`；查 `QRTZ_SCHEDULER_STATE` 应有 2 条节点记录 |
| AI 提示词修改后某节点未更新 | 确认 `rocketmq.enabled: true`；查该节点日志是否有 `接收到提示词同步消息(集群广播)` |
| 文件在某节点 404 | 检查 NFS 挂载 `df -h`；检查 `huidiandian.profile` 是否指向 NFS 路径 |
| Redis 故障切换后持续报连接错误 | Sentinel 选主需 10～30s，属正常现象；检查配置是 `sentinel` 块而非单机 `host` |
| VIP 未漂移到备节点 | `journalctl -u keepalived` 查日志；确认 `chk_nginx` 脚本执行正常 |
| Quartz 节点时差导致任务乱序 | `chronyc tracking` 查 offset；重启 `chronyd`；确认 NTP 服务器可达 |

---

## 六、监控与日志

### 健康检查端点

```
GET /monitor/health    → HTTP 200 = 正常
GET /actuator/health   → {"status":"UP"} = 正常
```

### traceId 跨节点日志追踪

日志格式已包含 `[traceId]` 字段，可在 Loki/ELK 通过 traceId 过滤完整请求链路：

```
2026-05-11 17:00:01 [http-nio-8080-exec-1] INFO  [abc123ef] c.h.SysUserController - 查询用户列表
```

> [!WARNING]
> `traceId` 绑定在 `ThreadLocal`（MDC），使用 `@Async` 异步方法时须实现 `TaskDecorator` 将 MDC 透传到子线程，否则异步日志中 `traceId` 字段为空。

---

## 七、回退到单机模式

修改 `application.yml` 后重启即刻生效，无需操作数据库：

```yaml
huidiandian:
  profile: /home/huidiandian/uploadPath  # 改回本地路径
  cluster:
    enabled: false                        # 关闭集群

rocketmq:
  enabled: false                          # 关闭 MQ（可选）

spring:
  data:
    redis:
      # 注释掉 sentinel 配置，恢复单机
      host: localhost
      port: 6379
      database: 0
      password:
      timeout: 10s
```

Quartz 自动切回 `RAMJobStore` 内存模式，无需删除 QRTZ_* 表（保留不影响单机运行）。

---

## 八、高级部署模式：开启集群但不开启负载均衡

在部分特定的业务或环境需求中，用户可能需要保障**应用状态在多节点间的高度一致性**（例如防止多实例重复执行 Quartz 定时任务、同步 AI 提示词本地缓存、共享低代码编译产物等），但出于网络架构精简、安全隔离或临时过渡考虑，**并不希望引入前置负载均衡层（如 Nginx upstream 流量分发或 Keepalived VIP 漂移）**。

### 8.1 架构简图

在这种模式下，外部请求（或管理员）通常直接访问特定节点，而所有后台节点依然通过分布式锁和共享组件紧密结合，保证状态一致：

```mermaid
graph TD
    User((外部用户/管理端)) --> NodeA["App Node A\n:8080 (主运行/流量承载)"]
    User -.->|故障时人工切换/内网直接访问| NodeB["App Node B\n:8080 (热备/纯后台任务)"]

    subgraph "Stateless App Cluster"
        NodeA & NodeB --> RMQ["RocketMQ 集群\n2Master-2Slave"]
        RMQ -->|BROADCASTING 广播| NodeA
        RMQ -->|BROADCASTING 广播| NodeB
    end

    subgraph "Shared Storage"
        NodeA & NodeB --> NFS["NFS / 共享存储\n同步低代码产物和 profile"]
    end

    subgraph "Middleware & Database"
        NodeA & NodeB --> MySQL["MySQL 数据库\n(Quartz 锁 / 业务数据)"]
        NodeA & NodeB --> RedisSentinel["Redis Sentinel 集群\n(共享 Session 与 Cache)"]
    end
```

### 8.2 典型适用场景

1. **Active-Passive 热备/冷备模式**：
   - 流量只打到 Node A。Node B 平时作为备份，仅在 Node A 故障时由运维手动修改 DNS 域名解析、单机 Nginx 转发路径或进行容器漂移来接管流量。
   - 开启集群模式，使得 Node B 在作为备份节点的同时，其数据和本地缓存也是 100% 实时同步的。

2. **多节点异构功能分工（计算与 Web 隔离）**：
   - **Node A (API 节点)**：对外暴露，专门应对高并发的用户 HTTP API 请求，不执行任何耗费 CPU 算力的长定时任务或大批量同步。
   - **Node B (Job 节点)**：不对外暴露任何 HTTP 接口，专门利用 Quartz 集群能力处理后台重型定时任务、大文件处理、AI 模型调用等。
   - 这种模式下，**无需配置负载均衡器**把外部流量分发给 Node B，但两台机器必须通过开启集群模式（Quartz 集群锁）协同工作，防止定时任务冲突或重复执行。

### 8.3 部署实施细则

若要实现**“只开启集群，不开启负载均衡”**，其配置工作极其精简。请对照本手册中的 **三、集群启用步骤**，做如下筛选执行：

| 启用步骤 | 操作状态 | 运维要点 |
|---|---|---|
| **Step 1：时钟同步（NTP）** | **必须执行** | 保证多节点秒级对时，避免 Quartz 锁异常或时间戳混乱。 |
| **Step 2：Quartz 数据库表确认** | **必须执行** | 运行 `SHOW TABLES LIKE 'QRTZ_%'` 确保 11 张 Quartz 系统表已存在。 |
| **Step 3：共享存储挂载 (NFS)** | **必须执行** | 两台机器必须挂载到同一个 NFS 目录，确保低代码产物/用户上传文件双向实时一致。 |
| **Step 4：Redis 哨兵模式** | **必须执行** | 提供跨节点的分布式锁和共享 Cache/Session。 |
| **Step 5：RocketMQ 集群配置** | **必须执行** | 用于广播提示词（PromptSync）以及其他节点间失效消息。 |
| **Step 6：修改应用配置 (`application.yml`)** | **必须执行** | 每一个应用节点的 `huidiandian.cluster.enabled` 均设为 `true`。 |
| **Step 7：部署 Nginx + Keepalived** | ❌ **完全跳过** | **无需部署** Keepalived；Nginx 仅作为单机静态服务或单向反向代理，**不配置 upstream 负载均衡策略**。 |

---

