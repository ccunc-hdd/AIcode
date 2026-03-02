import os
import re

views_dir = '/Volumes/XU/projects/base-ry/huidiandian-ui/src/views'

modified_files = []

for root, _, files in os.walk(views_dir):
    for f in files:
        if not f.endswith('.vue'): continue
        path = os.path.join(root, f)
        with open(path, 'r', encoding='utf-8') as file:
            content = file.read()
        
        new_content = ""
        last_idx = 0
        while True:
            start_idx = content.find('<el-table-column', last_idx)
            if start_idx == -1:
                new_content += content[last_idx:]
                break
            
            end_idx = content.find('>', start_idx)
            if end_idx == -1:
                new_content += content[last_idx:]
                break
                
            tag_content = content[start_idx:end_idx+1]
            is_id_column = False
            
            if 'type="index"' in tag_content:
                is_id_column = True
            elif 'label="序号"' in tag_content or 'label="序号"' in tag_content.replace(' ', ''):
                is_id_column = True
            elif re.search(r'label="[^"]*(编号|id|主键|Id|ID)[^"]*"', tag_content) and re.search(r'prop="[^"]*id[^"]*"', tag_content, re.IGNORECASE):
                is_id_column = True
                
            if is_id_column:
                # Need to handle inner content if it's not self-closing
                if tag_content.endswith('/>') or tag_content.endswith('/ >'):
                    # Skip it
                    new_content += content[last_idx:start_idx]
                    
                    last_idx = end_idx + 1
                    while last_idx < len(content) and content[last_idx] in [' ', '\t']:
                        last_idx += 1
                    if last_idx < len(content) and content[last_idx] == '\n':
                        last_idx += 1
                else:
                    # Look for </el-table-column>
                    close_tag = '</el-table-column>'
                    close_idx = content.find(close_tag, end_idx)
                    
                    if close_idx != -1:
                        new_content += content[last_idx:start_idx]
                        last_idx = close_idx + len(close_tag)
                        
                        while last_idx < len(content) and content[last_idx] in [' ', '\t']:
                            last_idx += 1
                        if last_idx < len(content) and content[last_idx] == '\n':
                            last_idx += 1
                    else:
                        new_content += content[last_idx:end_idx+1]
                        last_idx = end_idx + 1
            else:
                new_content += content[last_idx:end_idx+1]
                last_idx = end_idx + 1

        if content != new_content:
            with open(path, 'w', encoding='utf-8') as file:
                file.write(new_content)
            modified_files.append(path)

print("Modified files pass 4 (safe version):")
for f in modified_files:
    print(f)
