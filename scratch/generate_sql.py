import re

file_path = r"c:\projects\base-ry\huidiandian-ui\src\views\pc\dynamic\lc_rwfpgzpz\rwfpgzpzgzt_4404_0.vue"
with open(file_path, "r", encoding="utf-8") as f:
    code = f.read()

# Escape single quotes for MySQL
escaped_code = code.replace("'", "''")

sql = f"""-- 4. 页面源码更新 SQL (UPDATE 语句)
UPDATE sys_lc_page_source
SET vue_source = '{escaped_code}'
WHERE page_code = 'rwfpgzpzgzt_4404_0' AND terminal_type = 'pc' AND id = 318204163278376960;
"""

output_path = r"c:\projects\base-ry\scratch\update_page_source.sql"
with open(output_path, "w", encoding="utf-8") as f:
    f.write(sql)

print("SQL statement generated and saved successfully!")
