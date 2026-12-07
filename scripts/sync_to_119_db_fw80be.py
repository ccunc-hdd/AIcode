# 【占位符说明】本文件中的服务器地址、密钥、Token 与密码均为模拟占位值，非真实可用凭据，部署时请自行配置
import pymysql
import subprocess
import json
import os
import tempfile

LOCAL_DB = {
    'host': '127.0.0.1',
    'port': 3306,
    'user': 'root',
    'password': 'root',
    'database': 'db_fw80be',
    'charset': 'utf8mb4'
}

PAGE_CODES = [
    'edu_annual_plan_portal',
    'edu_annual_plan_board',
    'edu_academic_affairs_board',
    'edu_review_meeting_board'
]

TEMPLATE_IDS = [
    'b0100000000040008000000000000001',
    'afc910f1adce4ef4b95abb08495d1cc3',
    'b0100000000040008000000000000003',
    'b0100000000040008000000000000004'
]

DATA_SERVICE_CODES = [
    'chart_dept_user_stat',
    'edu_plan_status_stat',
    'edu_plan_type_stat',
    'edu_desk_metrics',
    'edu_desk_todo'
]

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
        updates = ', '.join([f"`{c}` = VALUES(`{c}`)" for c in cols])
        stmt = f"INSERT INTO `{table_name}` ({cols_str}) VALUES ({vals_str}) ON DUPLICATE KEY UPDATE {updates};"
        statements.append(stmt)
    return statements

def main():
    conn = pymysql.connect(**LOCAL_DB)
    cursor = conn.cursor()

    sql_statements = [
        "SET NAMES utf8mb4;",
        "USE `db_fw80be`;",
        "-- 1. 确保 sys_menu.route_name 支持足够长度",
        "ALTER TABLE `sys_menu` MODIFY COLUMN `route_name` varchar(128) DEFAULT '' COMMENT '路由名称';"
    ]

    print(">>> 1. 导出 sys_visualization_template...")
    t_ids_str = ', '.join([f"'{tid}'" for tid in TEMPLATE_IDS])
    sql_statements.extend(dump_table_rows(conn, 'sys_visualization_template', f"id IN ({t_ids_str})"))

    print(">>> 2. 导出 sys_lc_data_service...")
    ds_codes_str = ', '.join([f"'{code}'" for code in DATA_SERVICE_CODES])
    sql_statements.extend(dump_table_rows(conn, 'sys_lc_data_service', f"code IN ({ds_codes_str})"))

    print(">>> 3. 导出 sys_menu 及 sys_role_menu...")
    # 菜单包含父级菜单 382084635275956224 及 4个页面对应的菜单
    paths = [
        '/dynamic/lc_annual_plan_pl/edu_annual_plan_portal',
        '/dynamic/lc_annual_plan_pl/edu_annual_plan_board',
        '/dynamic/lc_training_class_cl/edu_academic_affairs_board',
        '/dynamic/lc_review_meeting_pl/edu_review_meeting_board'
    ]
    paths_str = ', '.join([f"'{p}'" for p in paths])
    sql_statements.extend(dump_table_rows(conn, 'sys_menu', f"id = 382084635275956224 OR path IN ({paths_str})"))

    # 查询这些菜单的 id，以便同步 sys_role_menu
    cursor.execute(f"SELECT id FROM sys_menu WHERE id = 382084635275956224 OR path IN ({paths_str})")
    menu_ids = [r[0] for r in cursor.fetchall()]
    for mid in menu_ids:
        sql_statements.append(f"INSERT IGNORE INTO `sys_role_menu` (role_id, menu_id) VALUES (1, {mid});")

    print(">>> 4. 导出 sys_lc_page_source...")
    p_codes_str = ', '.join([f"'{c}'" for c in PAGE_CODES])
    sql_statements.extend(dump_table_rows(conn, 'sys_lc_page_source', f"page_code IN ({p_codes_str})"))

    print(">>> 5. 导出 sys_lc_page_registry...")
    sql_statements.extend(dump_table_rows(conn, 'sys_lc_page_registry', f"page_code IN ({p_codes_str})"))

    print(">>> 6. 导出 sys_lc_page_version...")
    sql_statements.extend(dump_table_rows(conn, 'sys_lc_page_version', f"page_code IN ({p_codes_str})"))

    conn.close()

    full_sql = '\n'.join(sql_statements) + '\n'
    sql_file = '/tmp/sync_visualization_to_119.sql'
    with open(sql_file, 'w', encoding='utf-8') as f:
        f.write(full_sql)

    print(f"[*] 生成完整同步 SQL 脚本: {sql_file} (包含 {len(sql_statements)} 条语句，大小 {len(full_sql)/1024:.2f} KB)")

    print(">>> 7. 通过 SSH 将 SQL 脚本传输并执行到 119 服务器的 db_fw80be 数据库...")
    scp_cmd = f"scp {sql_file} root@YOUR_SERVER_IP:/tmp/sync_visualization_to_119.sql"
    subprocess.check_call(scp_cmd, shell=True)

    remote_exec = "ssh root@YOUR_SERVER_IP 'mysql -uroot db_fw80be < /tmp/sync_visualization_to_119.sql'"
    subprocess.check_call(remote_exec, shell=True)

    print("[+] 数据库脚本执行成功！")

    print(">>> 8. 验证 119 服务器 db_fw80be 中的数据同步结果...")
    verify_cmd = """ssh root@YOUR_SERVER_IP "mysql -uroot db_fw80be -e '
    SELECT id, name, page_name, module_id FROM sys_visualization_template;
    SELECT page_code, page_name, current_version FROM sys_lc_page_registry WHERE page_code LIKE \\\"edu_%\\\";
    SELECT id, menu_name, path FROM sys_menu WHERE path LIKE \\\"%edu_%\\\";
    SELECT code, name FROM sys_lc_data_service WHERE code IN (\\\"chart_dept_user_stat\\\", \\\"edu_plan_status_stat\\\", \\\"edu_plan_type_stat\\\");
    '" """
    output = subprocess.check_output(verify_cmd, shell=True).decode('utf-8')
    print(output)

if __name__ == '__main__':
    main()
