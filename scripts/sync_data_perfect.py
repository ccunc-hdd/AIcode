# 【占位符说明】本文件中的服务器地址、密钥、Token 与密码均为模拟占位值，非真实可用凭据，部署时请自行配置
import pymysql

LOCAL_DB = {'host':'127.0.0.1','port':3306,'user':'root','password':'root','database':'base-ry','charset':'utf8mb4'}
REMOTE_DB = {'host':'YOUR_SERVER_IP','port':3306,'user':'root','password':'CHANGE_ME_DB_PASSWORD','database':'base-ry','charset':'utf8mb4'}

loc = pymysql.connect(**LOCAL_DB)
rem = pymysql.connect(**REMOTE_DB)
l_cur = loc.cursor(pymysql.cursors.DictCursor)
r_cur = rem.cursor()

def sync_table(table_name, where_clause="1=1", has_pk=True):
    l_cur.execute(f"SELECT * FROM `{table_name}` WHERE {where_clause}")
    rows = l_cur.fetchall()
    print(f"同步表 {table_name}: {len(rows)} 行")
    for row in rows:
        cols = list(row.keys())
        cols_str = ', '.join([f"`{c}`" for c in cols])
        placeholders = ', '.join(['%s'] * len(cols))
        if has_pk:
            update_str = ', '.join([f"`{c}`=VALUES(`{c}`)" for c in cols if c != 'id'])
            sql = f"INSERT INTO `{table_name}` ({cols_str}) VALUES ({placeholders}) ON DUPLICATE KEY UPDATE {update_str}"
        else:
            sql = f"INSERT INTO `{table_name}` ({cols_str}) VALUES ({placeholders})"
        r_cur.execute(sql, list(row.values()))

# 1. lc_test 表结构与测试数据
l_cur.execute("SHOW CREATE TABLE `lc_test`")
create_sql = l_cur.fetchone()['Create Table']
r_cur.execute(create_sql.replace('CREATE TABLE', 'CREATE TABLE IF NOT EXISTS'))
sync_table('lc_test', "1=1")

# 2. sys_visualization_template
sync_table('sys_visualization_template', "id IN ('vis_star_evaluation_list', 'vis_star_evaluation_form')")

# 3. sys_lc_data_service
sync_table('sys_lc_data_service', "code = 'ds_star_evaluation_list'")

# 4. sys_lc_page_source
sync_table('sys_lc_page_source', "page_code IN ('v_star_list', 'v_star_form')")

# 5. sys_lc_page_registry
sync_table('sys_lc_page_registry', "page_code IN ('v_star_list', 'v_star_form')")

rem.commit()
loc.close()
rem.close()
print(">>> [✔] 119 服务器数据库全部同步完成！")
