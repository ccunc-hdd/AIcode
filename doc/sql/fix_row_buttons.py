import re

with open('agent_write/insert_prompts_agent_write.sql', 'r', encoding='utf-8') as f:
    content = f.read()

# 修复 lc-list 组件 row-buttons 和 toolbar-buttons 格式问题
# 把转义的双引号 '' 变回正确的单引号 '

# 我们需要替换的模式
patterns = [
    # 修复 row-buttons 中的 ''
    (r"type: ''view''", "type: 'view'"),
    (r"type: ''edit''", "type: 'edit'"),
    (r"type: ''delete''", "type: 'delete'"),
    (r"type: ''audit''", "type: 'audit'"),
    (r"type: ''custom''", "type: 'custom'"),
    (r"type: ''add''", "type: 'add'"),
    (r"type: ''batchDelete''", "type: 'batchDelete'"),
    (r"type: ''export''", "type: 'export'"),
    (r"type: ''import''", "type: 'import'"),
    (r"label: ''查看''", "label: '查看'"),
    (r"label: ''编辑''", "label: '编辑'"),
    (r"label: ''删除''", "label: '删除'"),
    (r"label: ''审批''", "label: '审批'"),
    (r"label: ''操作名''", "label: '操作名'"),
    (r"label: ''新增''", "label: '新增'"),
    (r"label: ''批量删除''", "label: '批量删除'"),
    (r"label: ''导出''", "label: '导出'"),
    (r"label: ''导入''", "label: '导入'"),
    (r"action: ''handleCustom''", "action: 'handleCustom'"),
    (r"permission: ''xxx''", "permission: 'xxx'"),
    
    # 修复其他组件的 ''
    (r"mode: \{\.mode\}, default: ''add''", "mode: { mode }, default: 'add'"),
    (r"from ''@/api/xxx''", "from '@/api/xxx'"),
    (r"name: ''", "name: '"),
]

updated_content = content
for old, new in patterns:
    updated_content = updated_content.replace(old, new)

# 保存修复后的文件
with open('agent_write/insert_prompts_agent_write.sql', 'w', encoding='utf-8') as f:
    f.write(updated_content)

print("已修复 lc-list 组件 row-buttons 和 toolbar-buttons 的格式问题！")
print("\n修复内容包括：")
print("- 将 '' 格式的引号修正为 ' 格式")
print("- 修复了 row-buttons 的配置示例")
print("- 修复了 toolbar-buttons 的配置示例")
print("- 修复了其他相关组件的引号格式")
