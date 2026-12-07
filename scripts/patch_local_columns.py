import pymysql

conn = pymysql.connect(host='127.0.0.1', port=3306, user='root', password='root', database='base-ry')
cur = conn.cursor()

cols_to_add = [
    ('ai_agent_info', 'octop_agent_slug', 'VARCHAR(64) DEFAULT NULL'),
    ('ai_agent_build', 'octop_agent_slug', 'VARCHAR(64) DEFAULT NULL'),
    ('ai_agent_monitor', 'octop_agent_slug', 'VARCHAR(64) DEFAULT NULL'),
]

for table, col, col_type in cols_to_add:
    try:
        cur.execute(f"ALTER TABLE `{table}` ADD COLUMN `{col}` {col_type};")
        print(f"[+] 成功增加列: {table}.{col}")
    except Exception as e:
        print(f"[*] 提示 {table}.{col}: {e}")

conn.commit()
conn.close()
print("本地缺失列补齐完毕！")
