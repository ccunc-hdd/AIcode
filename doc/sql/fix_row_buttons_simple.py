with open('agent_write/insert_prompts_agent_write.sql', 'r', encoding='utf-8') as f:
    content = f.read()

# 简单方法：直接把所有的 '' 替换成 '
# 但要小心处理 SQL 语句中的字符串

# 先修复 row-buttons 部分
# 找到 lc-list 的 row-buttons 部分并修复

# 简单粗暴但有效的方法
updated_content = content.replace("''", "'")

# 保存
with open('agent_write/insert_prompts_agent_write.sql', 'w', encoding='utf-8') as f:
    f.write(updated_content)

print("修复完成！已将所有 '' 替换为 '")
