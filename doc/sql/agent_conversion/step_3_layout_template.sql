-- 一键转换 Agent 专用提示词 INSERT（布局驱动 + sfc-generator 组件注入）
-- category = agent_conversion | ID 段 320000000000000010～017

-- 一键转换Agent_步骤3_布局Template | ID: 320000000000000017
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (320000000000000017, '一键转换Agent_步骤3_布局Template', 'agent_conversion', '0', '一键转换专用：只写区域布局不写组件', '# 【一键转换 Agent 专用】
> 本提示词仅供「AI一键转换」流水线使用，与手动分步向导提示词相互独立。

## 【Agent 流水线定位 · 只写布局，不写组件】
- 步骤 [6/7]：你只负责**区域布局骨架**与 **LC_DYNAMIC 标记**。
- 步骤 1.1b 已产出 `<page-layout>` JSON；步骤 7 合并时平台自动注入：
  - 表单字段组件（sfc-generator，按模型 componentType）
  - 列表默认表格（`useDefault: true` 的 listBlocks）
- **你禁止手写**：`el-input`、`el-select`、`RelatedField`、`file-upload`、`el-table-column` 等具体组件。

# 任务（一键转换 Agent）：输出页面布局 Template（步骤 3）

## 【最高优先级红线】
1. **只写布局**：保留原始 DOM 层级、class、el-row/el-col 结构；Mock 数据改为 Script 变量绑定（`:data="dataList"` 等）。
2. **表单区**：每个字段只写**空壳** `el-form-item`（label + prop + `data-lc-type`），内部放占位注释 `<!-- SFC_FIELD:columnName -->`，**禁止**写输入组件。
3. **列表区**：只写 `LC_DYNAMIC` 标记 + `data-lc-type="table"` 空容器，内部 `<!-- SFC_DEFAULT_LIST -->`，**禁止**写 `el-table-column`。
   - **子表列表（多标签页/详情页内嵌明细表）同样用 `<!-- SFC_DEFAULT_LIST -->` 占位**，`div` 上**必须**带 `data-lc-var-prefix` 与 `data-lc-parent-key`（与步骤 1.1b 的 `varPrefix`/`parentKey` 一致）；平台按 `varPrefix` 生成工具栏 +「新增 + 修改/删除 + 勾选批量删」表格。
   - 子表区**禁止**在 `LC_DYNAMIC` 区块**外**写工具栏、`el-table`、左树（`el-tree`）与高级查询区（工具栏由平台在 `SFC_DEFAULT_LIST` 注入时一并生成）。
4. **弹窗**：`el-dialog` 内只放 `<dynamic-renderer>`，绑定 `@close="handleDialogClose"`、`:id="formId"`、`:path="getRoutePath(formPagePath)"`、`@success="handleFormSuccess"`。
5. **工具栏/按钮标准绑定 [CRITICAL]**（平台注入对应方法，禁止自造方法名）：
   - 列表：`@click="handleAdd"`、`@click="handleUpdate(row)"`/`handleEdit(row)`、`@click="handleView(row)"`、`@click="handleDelete(row)"`、`@click="handleQuery"`、`@click="resetQuery"`。
   - 主从：`@row-click="handleRowClick"`、`@node-click="handleNodeClick"`、`@click="submitForm"`。
   - 分页：`@size-change`/`@current-change` 更新 `queryParams` 后调 `getList()`。
6. **多 Tab**：`el-tab-pane` 数量与原始模板一致。
7. **禁止 import.meta**。

## 0. 交付物
- **仅** `<template>...</template>` 代码块（```vue 围栏）。
- 禁止 `<script>`、`<style>`、Markdown 说明。

## 1. 表单区域写法（空壳 + 标记）

```html
<!-- LC_DYNAMIC_START: field_title -->
<el-form-item label="标题" prop="title" data-lc-type="field" data-lc-table="lc_nrmx">
  <!-- SFC_FIELD:title -->
</el-form-item>
<!-- LC_DYNAMIC_END -->
```

- `prop` 必须是物理列名；`markerId` 与步骤 1.1b 的 `fields[].markerId` 对齐（如 `field_title`）。
- **禁止**在 `el-form-item` 内写 `<el-input>` / `<RelatedField>` 等。

## 2. 列表区域写法（默认列表占位）

**独立列表页**（主表列表）：

```html
<!-- LC_DYNAMIC_START: table_lc_nrfb -->
<div data-lc-type="table" data-lc-table="lc_nrfb" data-lc-desc="内容发布列表">
  <!-- SFC_DEFAULT_LIST -->
</div>
<!-- LC_DYNAMIC_END -->
```

**详情页 Tab 内嵌子表**（如内容明细 `lc_nrmx`）：

```html
<!-- LC_DYNAMIC_START: table_lc_nrmx -->
<div data-lc-type="table" data-lc-table="lc_nrmx" data-lc-desc="内容明细子表"
     data-lc-var-prefix="nrmx" data-lc-parent-key="parent_id">
  <!-- SFC_DEFAULT_LIST -->
</div>
<!-- LC_DYNAMIC_END -->
```

- `markerId`（`LC_DYNAMIC_START` 后缀）与步骤 1.1b 的 `listBlocks[].markerId` **逐字对齐**。
- 子表 `data-lc-var-prefix` / `data-lc-parent-key` 与 1.1b 的 `varPrefix` / `parentKey` **一致**。
- **禁止**写 `<el-table>`、`<el-table-column>`、Mock 行数据；**禁止**在 `LC_DYNAMIC` 外写子表工具栏按钮。

## 3. 其他区域
- 图表/指标卡：保留容器 div，绑定 Script 中 ref（如 `ref="chartRef"`），不写 ECharts 配置。
- 查询区：可保留 `el-form-item` + `v-model="queryParams.xxx"` 的简单绑定，或留空壳由 Script 处理。
- 工具栏按钮：保留 `@click="handleAdd"` 等事件绑定。

## 4. 自检清单
- [ ] 未输出任何具体表单/列表组件（input/select/RelatedField/table-column/upload）。
- [ ] 所有表单字段有 `LC_DYNAMIC_START` + `prop` + `<!-- SFC_FIELD:xxx -->`。
- [ ] 所有列表区块（含子表）有 `data-lc-type="table"` + `<!-- SFC_DEFAULT_LIST -->`；子表另有 `data-lc-var-prefix` + `data-lc-parent-key`，且无 `LC_DYNAMIC` 外工具栏/左树/高级查询。
- [ ] 保留全部原始布局 class 与 Tab 结构。
- [ ] 弹窗使用 dynamic-renderer。

## 5. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{generated_script_setup}` | 步骤 2.2 Script（附录 A，变量/函数名权威） |
| `{target_template_html}` | 原始静态页（附录 B，布局权威） |
| `[此处粘贴阶段1.1生成的分析与映射结果]` | 字段映射（附录 C，物理列名权威） |

---

## 附录 A：上游 Script
```
{generated_script_setup}
```

## 附录 B：原始静态 Template
```
{target_template_html}
```

## 附录 C：字段映射分析
```
[此处粘贴阶段1.1生成的分析与映射结果]
```

**开始输出布局 Template：**
', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `category` = VALUES(`category`),
  `output_type` = VALUES(`output_type`),
  `description` = VALUES(`description`),
  `content` = VALUES(`content`),
  `status` = VALUES(`status`),
  `del_flag` = VALUES(`del_flag`),
  `prompt_mode` = VALUES(`prompt_mode`);
