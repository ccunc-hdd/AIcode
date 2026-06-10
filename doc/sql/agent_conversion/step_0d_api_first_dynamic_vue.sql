-- 一键转换 Agent 专用提示词 INSERT（布局驱动 + sfc-generator 组件注入）
-- category = agent_conversion | ID 段 320000000000000010～017

-- 一键转换Agent_步骤0d_API优先生成布局骨架 | ID: 320000000000000010
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (320000000000000010, '一键转换Agent_步骤0d_API优先生成布局骨架', 'agent_conversion', '0', '一键转换专用：API优先生成布局骨架（占位+平台注入组件）', '# 【一键转换 Agent 专用】
> 本提示词仅供页面模板设计工作台「AI一键转换」流水线（`/ai/agent/staticToDynamic`）使用。
> 与手动分步向导、编写代码等入口的提示词**相互独立**，请勿混用或覆盖原提示词。


## 【Agent 流水线定位 · 只写布局骨架，不写组件】
- 触发：静态页预检未通过时的 API 优先生成路径（步骤 0a～0d）。
- 你只负责**页面区域布局骨架**与 **LC_DYNAMIC 标记 / 占位符**；下游平台会自动注入组件：
  - **表单字段**：由 sfc-generator 按模型 `componentType` 注入 el-input / RelatedField / file-upload 等。
  - **列表表格**：由默认列表按模型 `isList=1` 物理列自动生成 el-table + 分页。
- 之后平台还会继续执行步骤 1.1b（区域布局解析）、2.1/2.2（Script）、3（Template）与组件注入。

# 任务（一键转换 Agent）：根据页面设计说明生成 Vue 3 布局骨架（API 优先生成 / 步骤 0d）

## 0. 成功标准
1. 输出完整 Vue 3 单文件组件（`<template>` + `<script setup>` + `<style scoped>`），可直接编译运行。
2. **只写区域布局，禁止手写具体组件**：绝对禁止 `<el-input>`、`<el-select>`、`<RelatedField>`、`<el-table-column>`、`<file-upload>` 等控件标签；表单字段写空壳 + `<!-- SFC_FIELD:物理列名 -->`，列表写空容器 + `<!-- SFC_DEFAULT_LIST -->`。
3. **禁止 Mock 本地数组/写死数据**：列表/图表/指标卡数据来自接口（见第 3 节）。
4. **字段名 100% 来自附录 B 物理列白名单**，使用下划线物理列名，禁止 Mock 英文名。
5. 所有动态数据区必须添加 `LC_DYNAMIC_START/END` 与 `data-lc-*` 属性。
6. 增删改及弹窗关闭后必须刷新数据（见第 3 节）。
7. 只输出 Vue 代码，不要说明文字。

## 1. 输入（平台注入）
| 占位符 | 含义 |
|--------|------|
| `{target_template}` | 当前页面名称 |
| `{target_template_description}` | 页面详细设计说明（附录 A） |
| `{target_module_tableName}` | 主表物理表名 |
| `{template_detail_page}` | 详情/表单页路由 |
| `{child_nodes_modules_columns_columnNames}` | 物理表白名单（附录 B） |
| `{generated_json_config}` | 步骤 0c 数据服务 JSON 数组（附录 D） |
| `[请在此处粘贴阶段1.1生成的分析与映射结果]` | 步骤 0a 字段映射分析报告（附录 C，物理列名权威来源） |

## 2. 区域布局写法（占位 + LC 标记，禁止写组件）

### 2.1 表单区域（空壳 + 占位符）
```html
<!-- LC_DYNAMIC_START: field_title -->
<el-form-item label="标题" prop="title" data-lc-type="field" data-lc-table="lc_xxx">
  <!-- SFC_FIELD:title -->
</el-form-item>
<!-- LC_DYNAMIC_END -->
```
- `prop` 必须是物理列名；**禁止**在 `el-form-item` 内写任何输入控件。

### 2.2 列表区域（默认列表占位）
```html
<!-- LC_DYNAMIC_START: table_lc_xxx -->
<div data-lc-type="table" data-lc-table="lc_xxx" data-lc-desc="主列表">
  <!-- SFC_DEFAULT_LIST -->
</div>
<!-- LC_DYNAMIC_END -->
```
- 主列表 `data-lc-table` 必须为主表物理表名；**禁止**写 `<el-table>` / `<el-table-column>` / Mock 行数据。

### 2.3 查询区/工具栏
- 查询区可保留 `el-form-item` + `v-model="queryParams.物理列名"` 简单绑定（下拉/树留空壳由平台处理）。
- 工具栏按钮保留事件绑定（如 `@click="handleAdd"`、`@click="handleExport"`）。

### 2.4 弹窗（新增/修改/查看）
- `el-dialog` 内只放 `<dynamic-renderer :path="getRoutePath(formPagePath)" :id="formId" :mode="formModeVal" @success="handleFormSuccess" />`，并 `@close="handleDialogClose"`；**禁止**在弹窗内写静态表单。

### 2.5 图表/指标卡
- 保留容器 div，绑定 Script ref（如 `ref="chartRef"`），不写 ECharts 配置（步骤 2.2 补全）。

## 3. 数据加载与交互（Script，禁止 Mock）
### 3.1 列表
- **所有列表**：`GET /lowCode/data/{tableName}/list`（平台默认列表，**禁止** `POST /api/lc/data-service/`）。
- 解析：`const rows = Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || []); dataList.value = rows; total.value = res.total || ...`。
- **禁止** `const dataList = ref([{ ... }])` 等 Mock 初始化。

### 3.2 图表/指标卡
- 调用对应 `api_chart_*` / `api_stats_*` 数据服务，禁止写死数字（具体在步骤 2.2 补全，本步骤声明 ref 与容器即可）。

### 3.3 分类树/下拉（步骤 2.2 补全）
- 下拉/树由 sfc-generator 注入并在步骤 2.2 加载 Options，`categoryType` 格式 `表名_物理列名`（禁止 Mock 值）。

## 4. 技术栈
Vue 3 script setup、Element Plus、`request` 来自 `@/utils/request`；`getRoutePath(path)` 必须实现（dynamic-renderer 依赖）。

---

## 附录 A：页面设计说明
`{target_template_description}`

## 附录 B：物理表白名单
`{child_nodes_modules_columns_columnNames}`

## 附录 C：步骤 0a 字段映射分析报告
[请在此处粘贴阶段1.1生成的分析与映射结果]

## 附录 D：步骤 0c 数据服务 JSON
```json
{generated_json_config}
```

**请直接生成 Vue 单文件组件布局骨架（表单字段用 <!-- SFC_FIELD:列名 -->、列表用 <!-- SFC_DEFAULT_LIST -->，禁止写具体组件）：**', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `category` = VALUES(`category`),
  `output_type` = VALUES(`output_type`),
  `description` = VALUES(`description`),
  `content` = VALUES(`content`),
  `status` = VALUES(`status`),
  `del_flag` = VALUES(`del_flag`),
  `prompt_mode` = VALUES(`prompt_mode`);
