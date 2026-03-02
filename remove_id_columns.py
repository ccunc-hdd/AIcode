import os
import re

views_dir = '/Volumes/XU/projects/base-ry/huidiandian-ui/src/views'

# Match lines containing <el-table-column and label with 编号, ID, Id, id or 主键
pattern1 = re.compile(r'^[ \t]*<el-table-column[^>]*?label="[^"]*(编号|id|主键)[^"]*"[^>]*?/>\n?', re.MULTILINE | re.IGNORECASE)

# Match prop ending with id and label containing 序号 in any order
pattern2 = re.compile(r'^[ \t]*<el-table-column(?=.*prop="[a-zA-Z]*id")(?=.*label="序号")[^>]*?/>\n?', re.MULTILINE | re.IGNORECASE)

modified_files = []

for root, _, files in os.walk(views_dir):
    for f in files:
        if f.endswith('.vue'):
            path = os.path.join(root, f)
            with open(path, 'r', encoding='utf-8') as file:
                content = file.read()
            
            new_content = pattern1.sub('', content)
            new_content = pattern2.sub('', new_content)
            
            if new_content != content:
                with open(path, 'w', encoding='utf-8') as file:
                    file.write(new_content)
                modified_files.append(path)

print("Modified files pass 3:")
for f in modified_files:
    print(f)
