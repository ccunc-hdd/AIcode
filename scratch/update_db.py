import pymysql

file_path = r"c:\projects\base-ry\huidiandian-ui\src\views\pc\dynamic\lc_rwfpgzpz\rwfpgzpzgzt_4404_0.vue"
with open(file_path, "r", encoding="utf-8") as f:
    code = f.read()

connection = pymysql.connect(
    host='localhost',
    user='root',
    password='root',
    database='base-ry',
    cursorclass=pymysql.cursors.DictCursor
)

try:
    with connection.cursor() as cursor:
        cursor.execute(
            "UPDATE sys_lc_page_source SET vue_source = %s WHERE page_code = 'rwfpgzpzgzt_4404_0' AND terminal_type = 'pc'",
            (code,)
        )
        connection.commit()
        affected = cursor.rowcount
        print(f"Database updated successfully! Affected rows: {affected}")
except Exception as e:
    print("Error:", e)
finally:
    connection.close()
