import re
import pymysql

conn = pymysql.connect(host='127.0.0.1', port=3306, user='root', password='root', database='base-ry', charset='utf8mb4')
cursor = conn.cursor()

with open('dataServiceSql/all_visualization_components_services.sql', 'r', encoding='utf-8') as f:
    sql_text = f.read()

stmts = re.split(r';\s*\n', sql_text)

success_count = 0
for stmt in stmts:
    clean = re.sub(r'--[^\n]*\n', '', stmt).strip()
    if not clean:
        continue
    try:
        cursor.execute(clean)
        success_count += 1
    except Exception as e:
        print(f'Error executing statement: {e}\nSQL:\n{clean}')

conn.commit()
print(f'Successfully executed {success_count} statements.')

cursor.execute("SELECT code, name FROM sys_lc_data_service WHERE code LIKE 'chart_%' OR code LIKE 'flow_%' OR code LIKE 'graph_%' ORDER BY id ASC")
rows = cursor.fetchall()
print(f'Total visualization data services in DB: {len(rows)}')
for r in rows:
    print(f' - {r[0]}: {r[1]}')

conn.close()
