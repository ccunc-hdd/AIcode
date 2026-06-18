import re

with open('agent_write/insert_prompts_agent_write.sql', 'r', encoding='utf-8') as f:
    content = f.read()

# 更新 :row-buttons 参数规范
old_row_buttons_spec = '''**⚠️ :row-buttons 参数规范（CRITICAL）**：

根据业务需求智能判断需要哪些行操作按钮：

| 业务场景 | 推荐按钮 |
|---------|---------|
| 只读查看 | `[{ type: ''view'', label: ''查看'' }]` |
| 可编辑 | `[{ type: ''view'', label: ''查看'' }, { type: ''edit'', label: ''编辑'' }]` |
| 可删除 | `[{ type: ''view'', label: ''查看'' }, { type: ''edit'', label: ''编辑'' }, { type: ''delete'', label: ''删除'' }]` |
| 审批流程 | `[{ type: ''view'', label: ''查看'' }, { type: ''audit'', label: ''审批'' }]` |
| 自定义操作 | `[{ type: ''custom'', label: ''操作名'', action: ''handleCustom'' }]` |

**按钮配置参数**：
```javascript
{
  type: ''view'' | ''edit'' | ''delete'' | ''audit'' | ''custom'',
  label: ''按钮显示文字'',
  action: ''方法名'',
  confirm: true,
  permission: ''xxx''
}
```

**完整示例**：
```html
<!-- 标准列表：可查看、编辑、删除 -->
<lc-list
  table-name="lc_xxx"
  view-type="table"
  :row-buttons="[{ type: ''view'', label: ''查看'' }, { type: ''edit'', label: ''编辑'' }, { type: ''delete'', label: ''删除'', confirm: true }]"
/>

<!-- 窄区域列表：卡片样式 + 精简按钮 -->
<lc-list
  table-name="lc_xxx"
  view-type="card"
  :row-buttons="[{ type: ''view'', label: ''查看'' }]"
/>

<!-- 审批列表：审批按钮 -->
<lc-list
  table-name="lc_xxx"
  :row-buttons="[{ type: ''view'', label: ''查看'' }, { type: ''audit'', label: ''审批'' }]"
/>
```'''

new_row_buttons_spec = '''**⚠️ :row-buttons 参数规范（CRITICAL）**：

支持两种格式：
1. 简单字符串数组格式：`[''view'', ''edit'', ''delete'']`
2. 对象数组格式：`[{ type: ''view'', label: ''查看'' }, { type: ''edit'', label: ''编辑'' }]`

根据业务需求智能判断需要哪些行操作按钮：

| 业务场景 | 推荐按钮 |
|---------|---------|
| 只读查看 | `[{ type: ''view'', label: ''查看'' }]` 或 `[''view'']` |
| 可编辑 | `[{ type: ''view'', label: ''查看'' }, { type: ''edit'', label: ''编辑'' }]` 或 `[''view'', ''edit'']` |
| 可删除 | `[{ type: ''view'', label: ''查看'' }, { type: ''edit'', label: ''编辑'' }, { type: ''delete'', label: ''删除'' }]` 或 `[''view'', ''edit'', ''delete'']` |
| 审批流程 | `[{ type: ''view'', label: ''查看'' }, { type: ''audit'', label: ''审批'' }]` 或 `[''view'', ''audit'']` |
| 自定义操作 | `[{ type: ''custom'', label: ''操作名'', action: ''handleCustom'' }]` |

**按钮配置参数（对象格式）**：
```javascript
{
  type: ''view'' | ''edit'' | ''delete'' | ''submit'' | ''audit'' | ''custom'',
  label: ''按钮显示文字'',
  action: ''方法名'',
  confirm: true,
  permission: ''xxx''
}
```

**完整示例**：
```html
<!-- 标准列表：可查看、编辑、删除（对象格式） -->
<lc-list
  table-name="lc_xxx"
  view-type="table"
  :row-buttons="[{ type: ''view'', label: ''查看'' }, { type: ''edit'', label: ''编辑'' }, { type: ''delete'', label: ''删除'', confirm: true }]"
/>

<!-- 标准列表：可查看、编辑、删除（简单字符串格式） -->
<lc-list
  table-name="lc_xxx"
  view-type="table"
  :row-buttons="[''view'', ''edit'', ''delete'']"
/>

<!-- 窄区域列表：卡片样式 + 精简按钮 -->
<lc-list
  table-name="lc_xxx"
  view-type="card"
  :row-buttons="[{ type: ''view'', label: ''查看'' }]"
/>

<!-- 审批列表：审批按钮 -->
<lc-list
  table-name="lc_xxx"
  :row-buttons="[{ type: ''view'', label: ''查看'' }, { type: ''audit'', label: ''审批'' }]"
/>
```'''

# 更新 :toolbar-buttons 参数规范
old_toolbar_spec = '''**⚠️ :toolbar-buttons 参数规范**：

根据业务需求智能判断工具栏按钮：

| 业务场景 | 推荐按钮 |
|---------|---------|
| 标准增删改查 | `[{ type: ''add'', label: ''新增'' }, { type: ''batchDelete'', label: ''批量删除'' }]` |
| 只读列表 | `[]`（空数组，不显示工具栏） |
| 导入导出 | `[{ type: ''add'', label: ''新增'' }, { type: ''export'', label: ''导出'' }, { type: ''import'', label: ''导入'' }]` |

**完整示例**：
```html
<!-- 标准列表：新增 + 批量删除 -->
<lc-list
  table-name="lc_xxx"
  :toolbar-buttons="[{ type: ''add'', label: ''新增'' }, { type: ''batchDelete'', label: ''批量删除'' }]"
/>

<!-- 只读列表：无工具栏 -->
<lc-list
  table-name="lc_xxx"
  :toolbar-buttons="[]"
/>
```'''

new_toolbar_spec = '''**⚠️ :toolbar-buttons 参数规范**：

支持两种格式：
1. 简单字符串数组格式：`[''add'', ''batchDelete'']`
2. 对象数组格式：`[{ type: ''add'', label: ''新增'' }, { type: ''batchDelete'', label: ''批量删除'' }]`

根据业务需求智能判断工具栏按钮：

| 业务场景 | 推荐按钮 |
|---------|---------|
| 标准增删改查 | `[{ type: ''add'', label: ''新增'' }, { type: ''batchDelete'', label: ''批量删除'' }]` 或 `[''add'', ''batchDelete'']` |
| 只读列表 | `[]`（空数组，不显示工具栏） |
| 导入导出 | `[{ type: ''add'', label: ''新增'' }, { type: ''export'', label: ''导出'' }, { type: ''import'', label: ''导入'' }]` 或 `[''add'', ''export'', ''import'']` |

**完整示例**：
```html
<!-- 标准列表：新增 + 批量删除（对象格式） -->
<lc-list
  table-name="lc_xxx"
  :toolbar-buttons="[{ type: ''add'', label: ''新增'' }, { type: ''batchDelete'', label: ''批量删除'' }]"
/>

<!-- 标准列表：新增 + 批量删除（简单字符串格式） -->
<lc-list
  table-name="lc_xxx"
  :toolbar-buttons="[''add'', ''batchDelete'']"
/>

<!-- 只读列表：无工具栏 -->
<lc-list
  table-name="lc_xxx"
  :toolbar-buttons="[]"
/>
```'''

updated_content = content.replace(old_row_buttons_spec, new_row_buttons_spec)
updated_content = updated_content.replace(old_toolbar_spec, new_toolbar_spec)

# 保存
with open('agent_write/insert_prompts_agent_write.sql', 'w', encoding='utf-8') as f:
    f.write(updated_content)

print("提示词文档已更新，说明两种格式都支持！")
