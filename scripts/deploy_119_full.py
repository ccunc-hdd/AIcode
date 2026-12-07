# 【占位符说明】本文件中的服务器地址、密钥、Token 与密码均为模拟占位值，非真实可用凭据，部署时请自行配置
import pymysql
import paramiko
import json
import time
import os

# 1. 导出本地数据库相关配置
LOCAL_DB = {
    'host': '127.0.0.1',
    'port': 3306,
    'user': 'root',
    'password': 'root',
    'database': 'base-ry',
    'charset': 'utf8mb4'
}

def escape_sql(val):
    if val is None:
        return 'NULL'
    if isinstance(val, (int, float)):
        return str(val)
    if isinstance(val, (dict, list)):
        val = json.dumps(val, ensure_ascii=False)
    val = str(val).replace('\\', '\\\\').replace("'", "\\'")
    return f"'{val}'"

def dump_table_rows(conn, table_name, where_clause):
    cursor = conn.cursor(pymysql.cursors.DictCursor)
    sql = f"SELECT * FROM `{table_name}` WHERE {where_clause}"
    cursor.execute(sql)
    rows = cursor.fetchall()
    if not rows:
        return []
    
    statements = []
    for row in rows:
        cols = list(row.keys())
        cols_str = ', '.join([f"`{c}`" for c in cols])
        vals_str = ', '.join([escape_sql(row[c]) for c in cols])
        update_parts = [f"`{c}`=VALUES(`{c}`)" for c in cols if c not in ('id', 'create_time', 'create_by')]
        up_str = ', '.join(update_parts) if update_parts else f"`{cols[0]}`=VALUES(`{cols[0]}`)"
        stmt = f"INSERT INTO `{table_name}` ({cols_str}) VALUES ({vals_str}) ON DUPLICATE KEY UPDATE {up_str};"
        statements.append(stmt)
    return statements

def generate_sync_sql():
    conn = pymysql.connect(**LOCAL_DB)
    sqls = ["-- 星级评审可视化与低代码配置同步脚本"]
    
    # sys_visualization_template
    sqls.append("\n-- 1. 模板配置 sys_visualization_template")
    sqls.extend(dump_table_rows(conn, 'sys_visualization_template', "id IN ('vis_star_evaluation_list', 'vis_star_evaluation_form')"))
    
    # sys_lc_data_service
    sqls.append("\n-- 2. 数据服务 sys_lc_data_service")
    sqls.extend(dump_table_rows(conn, 'sys_lc_data_service', "code IN ('ds_star_evaluation_list')"))
    
    # sys_lc_page_source
    sqls.append("\n-- 3. 动态页面源码 sys_lc_page_source")
    sqls.extend(dump_table_rows(conn, 'sys_lc_page_source', "page_code IN ('v_star_list', 'v_star_form')"))
    
    # sys_lc_page_registry
    sqls.append("\n-- 4. 页面注册表 sys_lc_page_registry")
    sqls.extend(dump_table_rows(conn, 'sys_lc_page_registry', "page_code IN ('v_star_list', 'v_star_form')"))
    
    # sys_menu
    sqls.append("\n-- 5. 菜单配置 sys_menu")
    sqls.extend(dump_table_rows(conn, 'sys_menu', "path LIKE '%v_star%' OR path LIKE '%star_evaluation%'"))
    
    conn.close()
    return '\n'.join(sqls) + '\n'

def main():
    print("=== 开始执行 119 服务器自动化部署 ===")
    
    # 步骤 1：生成同步 SQL 并传输到 119
    sync_sql = generate_sync_sql()
    local_sql_file = "scripts/sync_119_vis.sql"
    with open(local_sql_file, 'w', encoding='utf-8') as f:
        f.write(sync_sql)
    print(f"[+] 本地生成同步 SQL 文件成功: {len(sync_sql)} 字符")
    
    ssh = paramiko.SSHClient()
    ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    print("[*] 正在连接服务器 YOUR_SERVER_IP:22 ...")
    ssh.connect('YOUR_SERVER_IP', 22, 'root', 'CHANGE_ME_SSH_PASSWORD', timeout=20)
    print("[+] SSH 连接成功！")

    def run_remote(cmd, desc="", timeout=600):
        print(f"\n--- [{desc}] EXEC: {cmd} ---")
        stdin, stdout, stderr = ssh.exec_command(cmd, timeout=timeout)
        for line in stdout:
            print(line, end="")
        rc = stdout.channel.recv_exit_status()
        err = stderr.read().decode('utf-8', errors='ignore')
        if err and rc != 0:
            print("STDERR:", err)
        print(f"--- FINISHED [{desc}] STATUS: {rc} ---")
        if rc != 0:
            raise Exception(f"命令执行失败，状态码: {rc}")
        return rc
    
    # 步骤 2：直接通过 pymysql 将配置同步至 119 服务器 MySQL
    print("\n[*] 正在通过 pymysql 将配置数据同步至 119 服务器 base-ry 库...")
    remote_conn = pymysql.connect(
        host='YOUR_SERVER_IP',
        port=3306,
        user='root',
        password='CHANGE_ME_DB_PASSWORD',
        database='base-ry',
        charset='utf8mb4'
    )
    cursor = remote_conn.cursor()
    success_count = 0
    # 先设置 max_allowed_packet
    try:
        cursor.execute("SET GLOBAL max_allowed_packet=104857600;")
    except Exception as e:
        print(f"提示: 设置 GLOBAL max_allowed_packet 略过: {e}")

    for stmt in sync_sql.split(';\n'):
        stmt = stmt.strip()
        if not stmt or stmt.startswith('--'):
            continue
        try:
            cursor.execute(stmt)
            success_count += 1
        except Exception as e:
            print(f"执行 SQL 警告: {e}\n语句: {stmt[:120]}...")
    remote_conn.commit()
    remote_conn.close()
    print(f"[+] 成功同步 {success_count} 条配置数据至 119 服务器！")

    # 清理 Redis 缓存
    run_remote(
        "redis-cli del 'lcDataServiceCode::ds_star_evaluation_list'",
        "清理数据服务 Redis 缓存"
    )

    # 步骤 3：在服务器端编译后端
    run_remote(
        "cd /data/workspace/base-ry && mvn clean package -DskipTests",
        "后端 Maven 构建"
    )

    # 步骤 4：在服务器端编译前端
    run_remote(
        "cd /data/workspace/base-ry/huidiandian-ui && pnpm run build:prod",
        "前端 pnpm 构建"
    )

    # 步骤 5：备份当前线上版本并发布新产物
    deploy_cmd = """
    DEPLOY_TIME=$(date +%Y%m%d_%H%M%S)
    BACKUP_DIR="/data/backup-vdb/hdd-backup/deploy_${DEPLOY_TIME}"
    mkdir -p "${BACKUP_DIR}"
    echo "备份目录: ${BACKUP_DIR}"
    
    # 备份当前 jar 和 dist
    cp /data/hdd/huidiandian-admin/target/huidiandian-admin.jar "${BACKUP_DIR}/"
    tar -czf "${BACKUP_DIR}/dist_backup.tar.gz" -C /data/hdd/huidiandian-ui dist
    
    # 复制新构建的 jar
    cp /data/workspace/base-ry/huidiandian-admin/target/huidiandian-admin.jar /data/hdd/huidiandian-admin/target/
    
    # 覆盖前端 dist
    rm -rf /data/hdd/huidiandian-ui/dist/*
    cp -r /data/workspace/base-ry/huidiandian-ui/dist/* /data/hdd/huidiandian-ui/dist/
    
    # 重启后端服务
    systemctl restart huidiandian-admin
    sleep 5
    systemctl status huidiandian-admin --no-pager | head -n 15
    """
    run_remote(deploy_cmd, "发布新版本与重启服务")

    # 步骤 6：等待后端端口健康就绪
    print("\n[*] 等待后端 8080 服务就绪与健康检查...")
    check_cmd = """
    for i in {1..30}; do
        CODE=$(curl -s -o /dev/null -w "%{http_code}" http://127.0.0.1:8080/ || true)
        if [ "$CODE" == "200" ] || [ "$CODE" == "404" ] || [ "$CODE" == "401" ]; then
            echo "后端服务已响应 HTTP CODE: $CODE"
            exit 0
        fi
        echo "等待后端启动中... ($i/30)"
        sleep 3
    done
    echo "后端启动超时！"
    exit 1
    """
    run_remote(check_cmd, "健康检查")

    ssh.close()
    print("\n[✔] 119 服务器自动化编译、部署与服务重启全部成功完成！")

if __name__ == '__main__':
    main()
