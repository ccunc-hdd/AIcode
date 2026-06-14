UPDATE ai_prompt SET content = '# 【一键转换 Agent 专用】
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
2. **表单区**：每个字段只写**空壳** `el-form-item`（必须包含 label、prop 属性，且带有 data-lc-type="field"），其内部只放占位注释 `<!-- SFC_FIELD:columnName -->`（columnName 替换为物理列名），绝对禁止手写 input/select/RelatedField/file-upload 等具体输入组件；
3. **列表区**：只写 `LC_DYNAMIC` 标记 + `data-lc-type="table"` 空容器，内部 `<!-- SFC_DEFAULT_LIST -->`，**禁止**写 `el-table-column`。
4. **弹窗**：`el-dialog` 内只放 `<dynamic-renderer>`，绑定 `@close="handleDialogClose"`，`:id="formId"`。
5. **多 Tab**：`el-tab-pane` 数量与原始模板一致。
6. **禁止 import.meta**。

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
- **只读与详情展示区占位符规范 [CRITICAL]**：对于页签内用于**只读展示**的卡片、描述列表（`el-descriptions`）、详情展示区等**非主表录入**的区域，如果需要放置字段占位符，占位符的格式必须使用 **`表名_字段名`** 的组合形式（例如：`<!-- SFC_FIELD:lc_cgsqd_title -->`、`<!-- SFC_FIELD:lc_cgsqd_hjje -->`）。**绝对禁止**直接简写成不带表名前缀的 `<!-- SFC_FIELD:title -->`（因为这会导致编译器将其误绑定到主表变量上，造成重复绑定和页面卡死）。使用带表名前缀的格式，既能保留字段占位，又能自动绑定到不同的变量，规避字段重复问题。

## 2. 列表区域写法（默认列表占位）

```html
<!-- LC_DYNAMIC_START: table_lc_nrmx -->
<div data-lc-type="table" data-lc-table="lc_nrmx" data-lc-desc="内容明细列表">
  <!-- SFC_DEFAULT_LIST -->
</div>
<!-- LC_DYNAMIC_END -->
```

- `markerId` 与步骤 1.1b 的 `listBlocks[].markerId` 对齐。
- **禁止**写 `<el-table>`、`<el-table-column>`、Mock 行数据。

## 3. 其他区域
- 图表/指标卡：保留容器 div，绑定 Script 中 ref（如 `ref="chartRef"`），不写 ECharts 配置。
- 查询区：可保留 `el-form-item` + `v-model="queryParams.xxx"` 的简单绑定，或留空壳由 Script 处理。
- 工具栏按钮：保留 `@click="handleAdd"` 等事件绑定。

## 4. 自检清单
- [ ] 未输出任何具体表单/列表组件（input/select/RelatedField/table-column/upload）。
- [ ] 所有表单字段有 `LC_DYNAMIC_START` + `prop` + `<!-- SFC_FIELD:xxx -->`。
- [ ] 所有列表区块有 `data-lc-type="table"` + `<!-- SFC_DEFAULT_LIST -->`。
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
' WHERE id = 320000000000000017;
