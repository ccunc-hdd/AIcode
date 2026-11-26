import pymysql
import json
import os

conn = pymysql.connect(host='127.0.0.1', port=3306, user='root', password='root', database='base-ry', charset='utf8mb4')
cursor = conn.cursor(pymysql.cursors.DictCursor)

sql_lines = [
    '-- ========================================================',
    '-- 网格人员一张图 全量同步脚本 (for app: bpr5sb / db_bpr5sb)',
    '-- 生成时间: 2026-11-26',
    '-- ========================================================',
    'SET NAMES utf8mb4;',
    ''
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

def dump_table_ddl_and_data(table_name):
    cursor.execute(f"SHOW CREATE TABLE `{table_name}`")
    res = cursor.fetchone()
    create_sql = res['Create Table']
    create_sql = create_sql.replace('CREATE TABLE', 'CREATE TABLE IF NOT EXISTS')
    sql_lines.append(f'-- 1. 表结构: {table_name}')
    sql_lines.append(create_sql + ';')
    sql_lines.append('')
    
    cursor.execute(f"SELECT * FROM `{table_name}`")
    rows = cursor.fetchall()
    if rows:
        sql_lines.append(f'-- 插入数据: {table_name} ({len(rows)} 条)')
        cols = list(rows[0].keys())
        cols_str = ', '.join([f"`{c}`" for c in cols])
        for row in rows:
            vals_str = ', '.join([escape_sql(row[c]) for c in cols])
            updates = ', '.join([f"`{c}` = VALUES(`{c}`)" for c in cols])
            sql_lines.append(f"INSERT INTO `{table_name}` ({cols_str}) VALUES ({vals_str}) ON DUPLICATE KEY UPDATE {updates};")
        sql_lines.append('')

print('Exporting physical tables...')
dump_table_ddl_and_data('test_staff_geo')
dump_table_ddl_and_data('test_staff_team')
dump_table_ddl_and_data('test_staff_event')

# 导出数据服务
print('Exporting data services...')
ds_codes = ['staff_geo_stat_summary', 'staff_geo_list', 'staff_geo_team_list', 'staff_geo_event_list', 'staff_geo_event_district_stat']
cursor.execute("SELECT * FROM sys_lc_data_service WHERE code IN %s", (tuple(ds_codes),))
ds_rows = cursor.fetchall()
if ds_rows:
    sql_lines.append(f'-- 2. 数据服务: sys_lc_data_service ({len(ds_rows)} 个)')
    cols = list(ds_rows[0].keys())
    cols_str = ', '.join([f"`{c}`" for c in cols])
    for row in ds_rows:
        vals_str = ', '.join([escape_sql(row[c]) for c in cols])
        updates = ', '.join([f"`{c}` = VALUES(`{c}`)" for c in cols])
        sql_lines.append(f"INSERT INTO `sys_lc_data_service` ({cols_str}) VALUES ({vals_str}) ON DUPLICATE KEY UPDATE {updates};")
    sql_lines.append('')

# 导出数据服务版本
cursor.execute("SELECT * FROM sys_lc_data_service_version WHERE service_code IN %s", (tuple(ds_codes),))
dsv_rows = cursor.fetchall()
if dsv_rows:
    sql_lines.append(f'-- 数据服务版本: sys_lc_data_service_version ({len(dsv_rows)} 条)')
    cols = list(dsv_rows[0].keys())
    cols_str = ', '.join([f"`{c}`" for c in cols])
    for row in dsv_rows:
        vals_str = ', '.join([escape_sql(row[c]) for c in cols])
        updates = ', '.join([f"`{c}` = VALUES(`{c}`)" for c in cols])
        sql_lines.append(f"INSERT INTO `sys_lc_data_service_version` ({cols_str}) VALUES ({vals_str}) ON DUPLICATE KEY UPDATE {updates};")
    sql_lines.append('')

# 导出低代码页面源码
print('Exporting lowcode page...')
cursor.execute("SELECT * FROM sys_lc_page_source WHERE page_code = %s", ('test_staff_map',))
ps_rows = cursor.fetchall()
if ps_rows:
    sql_lines.append('-- 3. 页面源码: sys_lc_page_source')
    cols = list(ps_rows[0].keys())
    cols_str = ', '.join([f"`{c}`" for c in cols])
    for row in ps_rows:
        vals_str = ', '.join([escape_sql(row[c]) for c in cols])
        updates = ', '.join([f"`{c}` = VALUES(`{c}`)" for c in cols])
        sql_lines.append(f"INSERT INTO `sys_lc_page_source` ({cols_str}) VALUES ({vals_str}) ON DUPLICATE KEY UPDATE {updates};")
    sql_lines.append('')

# 导出页面注册（兼顾主应用与子应用路由，全部指向 lc_grid_grev 模块）
cursor.execute("SELECT * FROM sys_lc_page_registry WHERE page_code = %s", ('test_staff_map',))
pr_rows = cursor.fetchall()
if pr_rows:
    sql_lines.append('-- 4. 页面注册: sys_lc_page_registry (包含主应用与子应用双路由)')
    cols = list(pr_rows[0].keys())
    cols_str = ', '.join([f"`{c}`" for c in cols])
    for row in pr_rows:
        row['route_path'] = '/dynamic/lc_grid_grev/test_staff_map'
        row['page_category'] = 'lc_grid_grev'
        vals_str = ', '.join([escape_sql(row[c]) for c in cols])
        updates = ', '.join([f"`{c}` = VALUES(`{c}`)" for c in cols])
        sql_lines.append(f"INSERT INTO `sys_lc_page_registry` ({cols_str}) VALUES ({vals_str}) ON DUPLICATE KEY UPDATE {updates};")
        
        # 兼容子应用前缀路由 /app/bpr5sb/dynamic/lc_grid_grev/test_staff_map
        row_sub = dict(row)
        row_sub['id'] = row['id'] + 1000
        row_sub['route_path'] = '/app/bpr5sb/dynamic/lc_grid_grev/test_staff_map'
        vals_sub_str = ', '.join([escape_sql(row_sub[c]) for c in cols])
        sql_lines.append(f"INSERT INTO `sys_lc_page_registry` ({cols_str}) VALUES ({vals_sub_str}) ON DUPLICATE KEY UPDATE {updates};")
    sql_lines.append('')

# 导出菜单及角色授权（包含 lc_grid_grev 模块目录与一张图页面菜单）
cursor.execute("SELECT * FROM sys_menu WHERE id IN (399100000000000010, 399100000000000011) ORDER BY parent_id ASC, order_num ASC")
menu_rows = cursor.fetchall()
if menu_rows:
    sql_lines.append('-- 5. 模块目录与页面菜单: sys_menu (网格治理 -> 网格人员一张图)')
    cols = list(menu_rows[0].keys())
    cols_str = ', '.join([f"`{c}`" for c in cols])
    for row in menu_rows:
        vals_str = ', '.join([escape_sql(row[c]) for c in cols])
        updates = ', '.join([f"`{c}` = VALUES(`{c}`)" for c in cols])
        sql_lines.append(f"INSERT INTO `sys_menu` ({cols_str}) VALUES ({vals_str}) ON DUPLICATE KEY UPDATE {updates};")
        mid = row['id']
        sql_lines.append(f"INSERT IGNORE INTO `sys_role_menu` (role_id, menu_id) VALUES (1, {mid});")
    sql_lines.append('')

full_sql = '\n'.join(sql_lines)
out_path = 'c:/projects/base-ry/dataServiceSql/sync_staff_map_to_bpr5sb.sql'
with open(out_path, 'w', encoding='utf-8') as out:
    out.write(full_sql)

print(f"Export completed! File: {out_path}, Size: {len(full_sql)/1024:.2f} KB")
conn.close()
