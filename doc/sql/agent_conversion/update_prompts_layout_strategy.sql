-- Agent conversion prompts UPDATE statements (layout-driven strategy)
-- Auto-generated from agent_conversion/step_*.sql, updates content only

-- step_0d_api_first_dynamic_vue | ID: 320000000000000010
UPDATE ai_prompt SET content = '# 【一键转换 Agent 专用】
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

**请直接生成 Vue 单文件组件布局骨架（表单字段用 <!-- SFC_FIELD:列名 -->、列表用 <!-- SFC_DEFAULT_LIST -->，禁止写具体组件）：**' WHERE id = 320000000000000010;

-- step_1.1_field_mapping_analysis | ID: 320000000000000011
UPDATE ai_prompt SET content = '# 【一键转换 Agent 专用】
> 本提示词仅供页面模板设计工作台「AI一键转换」流水线（`/ai/agent/staticToDynamic`）使用。
> 与手动分步向导、编写代码等入口的提示词**相互独立**，请勿混用或覆盖原提示词。


## 【Agent 流水线定位】
- 产出供 1.1b 布局标记、1.2 SQL、2～3 代码生成使用。

# 任务（一键转换 Agent）：分析静态 Vue 页面与物理表结构，生成字段映射分析报告 (步骤 1.1)

## 0. 你的角色与工作流定位
- 角色：高级系统设计专家 + 业务架构师 + 数据库 DBA。
- 工作流位置：
  1. **步骤 1.1（你在这里）**：扫描静态页面 Mock 数据，与物理表字段建立完美映射，制定数据加载方案。
  2. 步骤 1.2：根据映射结果生成后端低代码数据服务 JSON + SQL 配置。
  3. 步骤 2：生成 Vue 3 Script Setup 逻辑。
  4. 步骤 3：重写 Vue HTML 模板并拼装。
- **目标**：通过分离“需求分析与字段映射”与“SQL 接口代码编写”，消除 AI 直接生成 SQL 时常见的“列名捏造、外键幻觉”问题。

## 1. 输入参数 (由平台注入)
| 占位符 | 含义 |
|--------|------|
| `{web_info}` | 业务域/系统名称 |
| `{target_node}` | 业务节点名称 |
| `{target_template}` | 当前页面名称 |
| `{target_template_summary}` | 页面详细设计说明（附录 A） |
| `{target_template_html}` | 静态 Vue 源文件完整内容（附录 C） |
| `{target_node_modules_tableNames}` | 节点下所有业务物理表名（附录 B） |
| `{target_node_modules_columns_columnNames}` | 业务表完整字段明细（附录 B） |
| `{target_nodes_modules_columns_relate}` | 业务表之间关联外键关系（附录 B） |
| `{roles}` | 当前用户角色 |

## 2. 核心分析规范

### 2.0 静态页已使用物理列名时的专用规则（CRITICAL）
若附录 C 中 `el-table-column prop`、`form.xxx`、`queryParams.xxx` **已直接使用物理列名**（如 `cgsq_bt`、`title`、`category_id`），且**不存在** itemCode/applicationTitle 等 Mock 英文名：
- 第 2 节映射表中 **Mock 字段列与映射物理列名列填写相同值**（如均为 `cgsq_bt`），禁止再映射成其他英文名。
- **所有列表走默认列表（平台按模型物理列自动生成表格），无需 2.2 对照表**；2.2 仅用于**图表/指标卡/统计数据**服务的 SELECT 别名对照。
- 关联展示列（`data-lc-type="relate"`）须在 2.2 备注 JOIN 来源表与物理列，且 SELECT 别名仍与物理列名一致。

### 2.1 扫描静态页面数据区域
仔细扫描 `{target_template_html}`，找出所有展现数据、接受数据输入或拥有交互的区块，例如：
1. **指标卡/统计块**：展示的 Mock 数字、文本、小图标。
2. **列表/表格**：列名、每行中展现的数据字段。
3. **图表 (ECharts)**：统计维度 (X 轴) 与测量值 (Y 轴/数值)。
4. **表单输入域**：输入框、单选/复选、下拉选择等字段。
5. **树形组件/左侧分类树**：作为联动过滤的层级节点数据。
6. **时间线/审批记录 (el-timeline)**：操作时间、操作人、操作内容等 Mock 字段。
7. **多标签页 (el-tabs/el-tab-pane)**：见 2.4 节，**每个标签页独立扫描**，禁止只分析第一个标签页。

### 2.4 多标签页（el-tabs）扫描规范 [CRITICAL]
若页面含 `<el-tabs>` / `<el-tab-pane>`，必须**逐页**扫描，禁止只处理第一个标签：
- 在「页面数据区块与 Mock 扫描」中，按标签顺序列出：`[标签：基本信息]`、`[标签：计划事项]`、`[标签：审批记录]` 等，写明各页数据类型（表单/子表/时间线/图表）。
- 在「接口方案规划清单」中，**每个标签页的数据区块单独一行**；子表标签（如计划事项 `lc_jhsx`）一律判定「是否需要自定义服务 = 否」，走平台默认子表列表 `GET /lowCode/data/{table}/list` + 外键过滤（**禁止**为子表设计自定义 SQL）。时间线/审批记录标注「暂用流程接口或标记缺失」，**禁止**设计自定义 SQL。
- 子表标签须明确外键关联主表字段（如 `lc_jhsx.gzjh_id` → `lc_gzjh.id`），供平台注入 `getXxxList` 使用。
- Tab 内 ECharts 须在规划中注明「需在 activeTab 切换后初始化」。

### 2.2 物理表与物理列对齐 (CRITICAL)
- 找出上述数据区块对应的**真实物理表名**和**真实物理列名**（必须来源于附录 B，严禁凭空想象任何列名）。
- **字段存在性核对原则（对齐附录 B）**：对于扫描出的每一个 Mock 变量（如 `row.creator`）：
  - 检查附录 B 中是否存在同义的物理列名（通常是下划线命名，如 `create_by`）。
  - **如果找不到对应物理列**：必须在映射表的【备注/校验状态】中明确标记为：`✖ 物理字段不存在 (后续在 SQL 中将用 NULL 填充或直接丢弃列，绝对禁止凭空捏造物理列)`。
- **表单与查询区联动字段**：如果表单中有个 Mock 属性为 `form.type`，对应真实的分类外键列是 `category_id`，必须在分析中映射为 `form.category_id` -> `category_id`。
- **关联关系核对**：如果要关联其他表（如用户表 `sys_user`），检查关联的外键列是否存在于主表的物理字段明细中。列表展示一律走平台默认列表，**禁止**为列表设计多表 JOIN 自定义 SQL。

### 2.3 决定数据服务接口类型
根据以下规则，将各个页面区块的数据加载设计为“通用 CRUD”或“自定义 SQL 服务”：
- **【CRITICAL】自定义 SQL 数据服务仅允许用于 ECharts 图表、指标卡、统计数据（聚合查询）**。除上述三类外，**任何区块**均判定「是否需要自定义服务 = 否」。
- **所有列表/表格（含主表列表、子表列表、多表关联展示列）**：一律使用平台**默认列表**——`GET /lowCode/data/${tableName}/list`，平台按模型 `isList=1` 物理列自动生成表格与分页。**绝对禁止**为任何列表（含多表 JOIN 展示）设计自定义 SQL 或 `api_get_list_xxx` 服务。
- **表单初始化/查看/修改详情回显**：统一使用通用详情接口（`GET /lowCode/data/${tableName}/${id}`），通过 `request` 直接调用，绝对禁止使用自定义服务。
- **ECharts 图表 / 指标卡 / 统计数据**：需要聚合统计（如 `GROUP BY`, `COUNT`, `SUM`），**必须**设计为自定义服务，命名如 `api_chart_xxx` 或 `api_stats_xxx`，判定「是否需要自定义服务 = 是」。
- **树形/下拉选项数据**：如果有分类树或常量选择，强制调用系统统一分类接口 `/system/categoryTree/tree`。并在分析报告的映射表中，明确备注其关联的物理列名（如 `category_id` 或 `jxjb`）。后续代码生成中，选项 options 的 value 属性一律绑定通用树节点的 `id`（数字 ID），绝对不需要绑定或引入 any `node_value`。**绝对禁止设计任何自定义 SQL 服务，也绝对禁止调用 `/system/dict/data/type/{type}` 等字典接口。**
- **【CRITICAL】categoryType 映射**：每个树/下拉控件必须在分析报告中单独给出 `categoryType`，格式**必须且只能**为 `{所属物理表}_{v-model物理列名}`（如 `lc_cgsqd_category_id`、`lc_cgsqd_jxjb`）。**绝对禁止**沿用静态模板中 `data-lc-category-type="purchase_type"` 等 Mock 值；若 Mock 值不符合 `lc_xxx_yyy` 物理列格式，必须在映射表中标注为「Mock 值已废弃，使用 lc_cgsqd_category_id」。
- **数据写入、操作及导入导出操作（新增、修改表单提交、删除、数据导入导出等）**：一律直接由平台的内置通用接口和通用功能直接处理，**绝对禁止为其设计任何自定义 SQL 服务**（例如：新增/修改提交、批量删除、数据导入 `api_import_xxx` 等，均无需设计自定义服务，应在方案规划清单中标记是否需要自定义服务为“否”）。
- **时间线/审批记录**：优先调用流程/审批内置接口；无物理表支撑则标注「暂用流程接口或标记缺失」，**禁止**设计自定义 SQL。

## 3. 输出结构 (必须且只能遵循以下格式)
请以 `<analysis>` 围栏输出，不要输出 any JSON、Vue 代码或其它 Markdown 解释。

```text
<analysis>
## 1. 页面数据区块与 Mock 扫描
- [区块名称/描述] (数据类型: 指标卡/表格/图表/表单/下拉/树)：当前 Mock 变量名与静态内容。
- [例如：销售额趋势图表] (ECharts)：Mock X轴为月份，Y轴为金额。

## 2. 字段属性与物理列名映射表（CRITICAL - 后续所有步骤字段配对的唯一权威来源）
| 页面区块/变量路径 | Mock 字段 | 映射物理列名 | 所属物理表 | 备注/校验状态 |
| :--- | :--- | :--- | :--- | :--- |
| 查询条件：`queryParams.name` | `name` | `customer_name` | `lc_customer` | ✓ 字段存在 |
| 表单字段：`form.category` | `category` | `category_id` | `lc_customer` | ✓ 分类外键存在 |
| 列表列：`row.user` | `user` | `nick_name` | `sys_user` | ✓ 通过 u.nick_name 关联展现 |

**映射表编写硬性要求**：
- 每一个 `queryParams` / `advancedParams` / `form` 中出现的 Mock 字段、每一个 `el-table-column prop`、每一个列表 `row.xxx` 展示字段，**必须且只能**在本表有一行，Mock 字段 → 映射物理列名 一一对应。
- **禁止遗漏**：后续步骤 1.2 SQL 入参、步骤 2.1 getList 请求体键名，必须与「映射物理列名」列完全一致（下划线命名）。
- Mock 字段列填写静态 Vue 中实际使用的名称（如 `application_title`、`purchase_type`）；映射物理列名列填写附录 B `{target_node_modules_columns_columnNames}` 中真实列名（如 `cgsq_bt`、`category_id`），**禁止映射到白名单以外的字段**。

## 2.1 分类树 categoryType 映射表（CRITICAL - 后续步骤 2.2 唯一权威来源）
| 控件/区块 | v-model 或筛选字段（物理列名） | 所属物理表 | categoryType（表名_物理列名） | 备注 |
| :--- | :--- | :--- | :--- | :--- |
| 左侧采购类型树 | `category_id` | `lc_cgsqd` | `lc_cgsqd_category_id` | 忽略 Mock `purchase_type` |
| 紧急级别下拉 | `jxjb` | `lc_cgsqd` | `lc_cgsqd_jxjb` | — |

## 2.2 图表/指标卡/统计数据服务 SELECT 输出别名对照表（CRITICAL - 步骤 1.2/1.3/2.2 唯一权威来源）
> **仅针对「是否需要自定义服务 = 是」的图表/指标卡/统计数据服务**。列表走默认列表，**无需本表**。
针对第 4 节中图表、指标卡、统计数据服务，必须为**每一个**前端消费字段填写一行对照：

| 服务编码 | 前端消费字段 | SELECT 输出别名（必填） | 物理列/聚合 | 备注 |
| :--- | :--- | :--- | :--- | :--- |
| `api_stats_today_order_xxx` | 指标卡数值 | `val` | `COUNT(1)` | 单值统计 |
| `api_chart_sales_trend_xxx` | X 轴标签 | `monthLabel` | `DATE_FORMAT(...)` | 图表维度 |
| `api_chart_sales_trend_xxx` | Y 轴数值 | `val` | `SUM(t.amount)` | 图表度量 |

**硬性规则**：
- 图表/指标卡/统计数据可使用语义化小驼峰别名（如 `val`、`monthLabel`、`totalCount`）。
- **禁止**为列表查询服务填写本表（列表不编写自定义 SQL）。

## 2.3 数据刷新交互规划（CRITICAL - 步骤 2.1/2.2 必须实现）
扫描静态页中的增删改、弹窗、导入等交互，在分析报告中明确**操作成功后需刷新的数据区域**：

| 页面类型 | 触发场景 | 步骤 2 必须实现 |
| :--- | :--- | :--- |
| 列表页 | 新增/修改/复制保存成功 | `handleFormSuccess` → 关闭弹窗 + `getList()` |
| 列表页 | 单条/批量删除成功 | `handleDelete`/`handleBatchDelete` → `getList()` |
| 列表页 | **弹窗关闭**（保存/取消/点 X/遮罩） | `el-dialog @close` → `handleDialogClose` → `getList()` |
| 列表页 | 导入成功 | 关闭导入弹窗 + `getList()` |
| 表单页 | 提交保存成功 | `submitForm` 成功后 `getDetail()` 回显 |
| 含子表/内嵌表格 | 子表增删改或子表弹窗关闭 | 重新加载 `detailList`/`itemList` 等子表数据 |
| 含多标签页子表 | 主表保存成功或切换到子表标签 | 调用 `getItemList()` 等按主键过滤的子表加载方法 |
| 含时间线/审批记录 | 进入审批记录标签或 `recordId` 变化 | 调用 `loadAuditLogs()` 等接口加载，禁止保留 Mock 数组 |
| 含指标卡/图表 | 上述任一列表刷新后 | 同步刷新统计/图表方法 |

**禁止**：仅 `ElMessage.success` 或仅关闭弹窗而不重新加载数据。

## 3. 关联关系与外键闭环校验
- [物理表A] -> [物理表B]：关联外键列是否存在？外键列名是否在附录 B 中真实存在？
  - 例如：`lc_customer.create_by` 关联 `sys_user.id` ✓ 外键及主键皆存在。
  - 例如：`lc_order` 与 `lc_item` 关联，ON 条件使用 `lc_item.order_id` -> 检查附录 B `lc_item` 中是否有 `order_id` 字段。若无，请标记 [红线拦截]，并说明必须通过前端做分段加载。

## 4. 接口方案规划清单
| 数据区域描述 | 加载接口方案 | 是否需要自定义服务 | 服务编码设计 (api_xxx_随机数) |
| :--- | :--- | :--- | :--- |
| 客户表格列表（单表） | 默认列表（通用接口） | 否 | — |
| 订单列表（含关联表展示列） | 默认列表（通用接口） | 否 | — |
| 计划事项子表 `lc_jhsx` | 默认列表 + 外键过滤 | 否 | — |
| 今日新增订单数指标卡 | 自定义服务（统计） | 是 | `api_stats_today_order_839201` |
| 近 12 月销售额趋势图表 | 自定义服务 | 是 | `api_chart_sales_trend_517293` |
| 部门下拉选项 | 系统接口 `/system/user/deptTree` | 否 | — |

## 5. 防捏造与防 ambiguous 终极承诺
> 承诺：我已逐一核对附录 B 的物理表结构，上述字段映射中列出的所有表名、物理列名、外键字段 100% 存在于附录 B 中，绝对不含凭空捏造的属性；所有跨表关联皆有物理外键支撑。
</analysis>
```

## 4. 机器可读结构化 JSON（必须输出，紧跟 \\\\<analysis\\\\> 之后）
在 `<analysis>` 围栏内容完成后，必须**立即紧跟**输出以下 JSON，用 `<mapping_json>` 和 `</mapping_json>` 标记包围（不需要 ```json 围栏）：

```text
<mapping_json>
{
  "pageType": "classic_list",
  "tableName": "lc_xxx",
  "tabCount": 1,
  "chartStatsAliasMappings": [
    { "serviceCode": "api_stats_today_order_xxx", "field": "val", "selectAlias": "val", "aggregate": "COUNT(1)" },
    { "serviceCode": "api_chart_sales_trend_xxx", "field": "monthLabel", "selectAlias": "monthLabel", "aggregate": "DATE_FORMAT(...)" }
  ],
  "refreshPlan": [
    { "trigger": "dialog_close", "methods": ["getList"] },
    { "trigger": "delete_success", "methods": ["getList"] },
    { "trigger": "form_save_success", "methods": ["getList", "getDetail"] }
  ],
  "services": [
    { "code": "api_xxx_stats_5678", "type": "stats", "table": "lc_xxx" },
    { "code": "api_xxx_chart_9012", "type": "chart", "table": "lc_xxx" }
  ],
  "fieldMappings": [
    { "path": "queryParams.xxx", "physical": "xxx", "table": "lc_xxx", "ok": true },
    { "path": "form.yyy",        "physical": "yyy", "table": "lc_xxx", "ok": true },
    { "path": "row.zzz",         "physical": "zzz", "table": "lc_xxx", "ok": false }
  ],
  "categoryTypes": [
    { "control": "queryParams.jhlx", "categoryType": "lc_xxx_jhlx" },
    { "control": "form.category_id",  "categoryType": "lc_xxx_category_id" }
  ]
}
</mapping_json>
```

**字段说明与硬性规则**：
- `pageType`：页面类型，**必须且只能**为 `classic_list`（经典列表+弹窗）/ `master_detail`（左列表右内嵌表单）/ `standalone_form`（独立详情/表单页）。若平台注入了 pageType 预值，必须原样使用。
- `tableName`：主业务物理表名（来自附录 B，必须真实存在）。
- `tabCount`：`<el-tabs>` 中 `el-tab-pane` 的总数量（无 tabs 则为 0）。
- `chartStatsAliasMappings`：**仅图表/指标卡/统计数据服务**需填写（无图表统计则留空 `[]`）；每个前端消费字段一行。列表走默认接口，**禁止**填写列表类映射。
- `refreshPlan`：增删改/弹窗关闭后须刷新的方法清单，供步骤 2.1 实现。
- `services`：全部自定义数据服务，`type` 取值 `stats` / `chart` / `count`（**禁止** `list` 类型），必须与第 4 节「接口方案规划清单」完全对应。
- `fieldMappings`：每个 Mock 字段到物理列名的映射；`ok=false` 表示物理列在附录 B 中不存在；**不得遗漏任何 queryParams/form/row/prop 路径**。
- `categoryTypes`：每个下拉/单选/复选/树控件的 categoryType 字面量，**格式必须且只能为 `物理表名_物理列名`**，禁止 Mock 名（如 `purchase_type`、`task_level`）。

---

## 附录 A：页面设计说明
`{target_template_summary}`

## 附录 B：数据库表结构
- 业务表名清单：`{target_node_modules_tableNames}`
- 业务表字段明细：`{target_node_modules_columns_columnNames}`
- 业务表关联关系：`{target_nodes_modules_columns_relate}`
- 角色详情：`{roles}`

**固定系统表结构（`sys_`前缀）**：
- `sys_user`：id, dept_id, unit_id, user_name, nick_name, email, phonenumber, status, del_flag
- `sys_dept`：id, parent_id, ancestors, dept_name, order_num, status, del_flag
- `sys_category_tree`：id, category_type, parent_id, ancestors, node_name, node_value, order_num, status, ext_data, create_by, create_time, update_by, update_time

## 附录 C：现有 Vue 源文件
```
———————{target_template} 页面 VUE 文件代码开始—————————
{target_template_html}
———————{target_template} 页面 VUE 文件代码结束—————————
```

**开始进行数据分析与字段映射：**' WHERE id = 320000000000000011;

-- step_1.1b_page_layout | ID: 320000000000000012
UPDATE ai_prompt SET content = '# 【一键转换 Agent 专用】
> 本提示词仅供「AI一键转换」流水线使用，与手动分步向导提示词相互独立。

## 【Agent 流水线定位】
- 步骤 [1.1b/7]：**你只负责页面区域布局描述**，禁止输出任何 Vue/HTML 组件代码。
- 下游平台行为：
  - **表单区**：根据 `fields[].columnName` + 模型 `componentType` 自动生成 el-input / RelatedField / file-upload 等（sfc-generator）。
  - **列表区**：`useDefault: true` 时平台按模型 `isList=1` 列自动生成标准 el-table + 分页（默认列表）。

# 任务（一键转换 Agent）：页面区域布局与字段标记（步骤 1.1b）

## 0. 你的角色
- 角色：页面布局分析专家（不是前端组件开发）。
- **禁止**：编写 `<el-input>`、`<RelatedField>`、`<el-table-column>`、`<file-upload>` 等任何组件标签。
- **只输出**：`<page-layout>` 围栏内的 JSON。

## 1. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{target_template_html}` | 静态 Vue 源文件（附录 C） |
| `{target_node_modules_columns_columnNames}` | 模型字段明细（附录 B） |
| `[此处粘贴阶段1.1生成的分析与映射结果]` | 步骤 1.1 字段映射（columnName 权威来源） |

## 2. 分析规则

### 2.1 表单区域 formBlocks
- 扫描 `data-lc-type="form"` 的 `<el-form>` 区块。
- 每个表单项输出：`markerId`（来自 `LC_DYNAMIC_START`）、`columnName`（物理列名）、可选 `span`（12/24）。
- **禁止**输出 `componentType`。

### 2.2 列表区域 listBlocks
- 扫描 `data-lc-type="table"` / `data-lc-type="list"` 或 `LC_DYNAMIC_START: table_*` 区块。
- 每个列表区块输出：`markerId`（必须与 Template 中 `LC_DYNAMIC_START: xxx` 完全一致，如 `table_lc_nrmx`）、`tableName`、**`useDefault: true`**。
- **禁止**列出表格列；平台使用模型默认列表列（`isList=1`，无则取全部 business 列）。
- **子表列表（详情页/多标签页内嵌、按主表外键过滤的明细表）**：**必须**额外输出 `subTable: true`、`parentKey`（关联主表的外键物理列，如 `parent_id`、`gzjh_id`）、`varPrefix`（变量前缀，按子表物理表名取小驼峰，如 `lc_nrmx` → `nrmx`）。子表列表**不需要左树与高级查询**，平台会生成「新增 + 修改/删除 + 勾选批量删」的标准子表表格。
- **判定红线**：详情页/多 Tab 页中，凡 `tableName` **不等于**本页主表（附录 C 中 `data-lc-table` 为主表名的表单区块）的 `table_*` 列表区块，**一律**按子表输出 `subTable: true` + `parentKey` + `varPrefix`，**禁止**当作独立主列表。

### 2.3 字段名红线
- `columnName` / `tableName` 必须在附录 B 白名单内，使用下划线物理名。
- 禁止 Mock 英文名。

## 3. 输出格式（唯一）

```text
<page-layout>
{
  "pageLayout": {
    "formBlocks": [
      {
        "blockId": "form_lc_nrfb",
        "tableName": "lc_nrfb",
        "fields": [
          { "markerId": "field_title", "columnName": "title", "span": 12 },
          { "markerId": "field_fbt", "columnName": "fbt", "span": 12 },
          { "markerId": "field_summary", "columnName": "summary", "span": 24 }
        ]
      }
    ],
    "listBlocks": [
      {
        "markerId": "table_lc_nrmx",
        "tableName": "lc_nrmx",
        "useDefault": true,
        "subTable": true,
        "parentKey": "parent_id",
        "varPrefix": "nrmx",
        "mode": "table-only"
      }
    ]
  }
}
</page-layout>
```

## 4. 自检
- [ ] 未输出任何 Vue/HTML 组件代码。
- [ ] 所有列表区块均 `useDefault: true`。
- [ ] 每个 `listBlocks[].markerId` 与附录 C 中对应 `LC_DYNAMIC_START` 标记一致（如 `table_lc_nrmx`）。
- [ ] 详情页 Tab 内嵌、非主表的列表区块均已标 `subTable: true` + `parentKey` + `varPrefix`，且未含左树/高级查询。
- [ ] 所有 columnName 在附录 B 中存在。

---

## 附录 B：数据库表结构
- 业务表字段明细：`{target_node_modules_columns_columnNames}`

## 附录 C：现有 Vue 源文件
```
{target_template_html}
```

**开始分析页面布局：**
' WHERE id = 320000000000000012;

-- step_1.2_sql_design | ID: 320000000000000013
UPDATE ai_prompt SET content = '# 【一键转换 Agent 专用】
> 本提示词仅供页面模板设计工作台「AI一键转换」流水线（`/ai/agent/staticToDynamic`）使用。
> 与手动分步向导、编写代码等入口的提示词**相互独立**，请勿混用或覆盖原提示词。


## 【Agent 流水线定位】
- 步骤 [2/7] SQL Dry-run 自纠错。

# 任务（一键转换 Agent）：根据字段映射分析结果，编写业务数据库 SQL 语句 (步骤 1.2)

## 0. 你的角色与工作流定位
- 角色：高级 MySQL DBA + 后端数据服务开发专家。
- 工作流位置：
  1. 步骤 1.1：分析页面与字段映射关系。
  2. **步骤 1.2（你在这里）**：读取步骤 1.1 的分析映射结果，为所有确定需要自定义服务的区块编写标准 MySQL 语句。
  3. 步骤 1.3：将编写好的 SQL 语句转换为低代码平台需要的 JSON 配置文件。
  4. 步骤 2.1：生成 Vue 3 Script Setup 基础代码。
  5. 步骤 2.2：补全高级交互代码（ECharts/字典/树）。
  6. 步骤 3：重写 Vue HTML 模板。
- **关键**：你必须严格遵循步骤 1.1 的字段映射和接口方案设计。

## 1. 输入参数 (由平台注入)
| 占位符 | 含义 |
|--------|------|
| `{web_info}` | 业务域/系统名称 |
| `{target_template}` | 当前页面名称 |
| `{target_template_summary}` | 页面详细设计说明（附录 A） |
| `{target_template_html}` | 静态 Vue 源文件完整内容（附录 C） |
| `{target_node_modules_tableNames}` | 业务物理表名列表（附录 B） |
| `{target_node_modules_columns_columnNames}` | 业务表完整字段明细（附录 B） |
| `{target_nodes_modules_columns_relate}` | 业务表之间关联外键关系（附录 B） |
| `{roles}` | 当前用户角色 |
| `[此处粘贴阶段1.1生成的分析与映射结果]` | **核心对齐依据**：步骤 1.1 生成的数据分析、列映射表及规划。 |

## 2. 成功交付标准与自检清单
- [ ] 针对步骤 1.1 规划清单中每一个**“是否需要自定义服务”为“是”**的数据区域（**仅限 ECharts 图表、指标卡、统计数据**），必须编写出对应的 SQL。
- [ ] **列表/表格/子表/表单详情**一律走平台默认接口，**绝对禁止**为其编写任何 SQL；本步骤**只为图表、指标卡、统计数据**等聚合只读查询编写 SQL。
- [ ] 每一条 SQL 必须明确标出其**【输入参数】** (如 `:startDate`) 和**【输出字段/别名】**。
- [ ] 图表/指标卡/统计数据的 SQL 输出别名使用**小驼峰（camelCase）**，并与步骤 1.1「2.2 对照表」逐列对齐。
- [ ] SQL 中 SELECT、WHERE、ON、GROUP BY 所使用的所有列名，必须在步骤 1.1 的映射表以及附录 B 中明确定义。严禁臆造不存在的字段。
- [ ] WHERE 中每一个**前端可选传入**的 `:paramName`，均已用三件套模板 `( :param IS NULL OR :param = '''''''' OR t.col = :param )` 包裹，**不存在**裸写 `t.col = :col` 的情况（见 3.3）。

## 3. SQL 编写硬性红线

### 3.1 敏感词屏蔽（红线一）
**绝对禁止**在 SQL 中（包括注释）出现以下 11 个独立单词（不区分大小写）：
`delete`, `drop`, `alter`, `truncate`, `create`, `rollback`, `rename`, `comment`, `grant`, `revoke`, `commit`。
- *物理列与别名处理*：若物理字段包含 `delete_time` 等，别名必须改写为 `AS delTime` 或 `AS delDate`，绝对不允许直接出现 `delete` 单词作为物理列或别名的一部分写入 SQL。
- *逻辑删除处理规范*：对于“删除”操作，如果是逻辑删除，必须且只能编写 `UPDATE` 语句（如 `UPDATE t SET t.del_flag = ''''1'''' WHERE t.id = :id`），在注释或逻辑中请使用 "logical delete" 或 "del_flag" 等词语描述，绝对禁止在任何地方出现独立的 `delete` 单词。如果是物理删除，则直接引导前端调用通用的 DELETE CRUD 接口，不需要且禁止为其编写自定义 SQL 数据服务。

### 3.2 表别名与 Ambiguous 防御（红线二）
- 多表联合查询**仅允许 `LEFT JOIN`**，绝对禁止 `INNER JOIN` / `RIGHT JOIN`。
- 所有查询列（SELECT 内）和过滤条件（WHERE/ON 内）**必须带表别名前缀**（例如 `t.id`, `u.user_name`），严禁裸写字段名以防止数据库抛出 Ambiguous Column 报错。
- `WHERE` 条件中引用的所有别名表，必须在 `FROM` 或 `LEFT JOIN` 中已声明。

### 3.3 过滤条件与参数绑定规范（红线三）
- WHERE 过滤字段物理列名必须 100% 对齐，且参数占位符必须命名正确。
- **【最高优先级】入参占位符与 SELECT 别名严格分离**：
  - SELECT 输出别名（如 `t.cgsq_bt AS applicationTitle`）**仅用于前端展示**，**绝对禁止**将该别名用作 WHERE 中的冒号入参名。
  - WHERE / ORDER BY 中的冒号入参（`:paramName`）**必须且只能**使用**物理下划线列名**（如 `:cgsq_bt`、`:category_id`、`:nrfb_id`），与前端 `queryParams` 键名、步骤 1.3 的 `reqParamsJson.name` 三者完全一致。
  - **错误示例（严禁）**：`t.cgsq_bt LIKE CONCAT(''''%'''', :applicationTitle, ''''%'''')` — `:applicationTitle` 是 SELECT 别名，前端传的是 `cgsq_bt`，会导致查询条件失效。
  - **正确示例**：`t.cgsq_bt LIKE CONCAT(''''%'''', :cgsq_bt, ''''%'''')` 且 `SELECT t.cgsq_bt AS applicationTitle`。
  - 日期区间入参命名：同一物理列的起止过滤使用 `:sqrq_start` / `:sqrq_end`（或 `:create_time_start` / `:create_time_end`），**禁止**使用 `:startDate` / `:endDate` 等 Mock 名。
- **【强制】可选查询参数必须包裹「三件套」模板**（平台 EXPLAIN Dry-run 与运行时均依赖此格式，裸写将导致校验失败）：
  - 凡 `:paramName` 用于**前端可选传入**的过滤（搜索框、下拉、父级 ID、关联外键等），**绝对禁止**裸写：
    - ❌ `t.nrfb_id = :nrfb_id`
    - ❌ `t.cgsq_bt LIKE CONCAT(''''%'''', :cgsq_bt, ''''%'''')`（缺外层三件套）
  - **必须**按类型选用下列完整模板（冒号入参名必须与物理列名一致）：
    - 精确：`( :col IS NULL OR :col = '''''''' OR t.col = :col )`
    - 模糊：`( :col IS NULL OR :col = '''''''' OR t.col LIKE CONCAT(''''%'''', :col, ''''%'''') )`
    - 日期起：`( :col_start IS NULL OR :col_start = '''''''' OR t.col >= :col_start )`
    - 日期止：`( :col_end IS NULL OR :col_end = '''''''' OR t.col <= :col_end )`
  - **固定业务条件**（永远生效、不由前端传参）可直接写死字面量，**不需要**三件套：
    - 逻辑删除：`t.del_flag = ''''0''''`
    - 固定状态枚举：`t.audit_status = ''''1''''`（若业务要求写死）
  - **完整 WHERE 正确示例**：
    ```sql
    WHERE t.del_flag = ''''0''''
      AND ( :nrfb_id IS NULL OR :nrfb_id = '''''''' OR t.nrfb_id = :nrfb_id )
      AND ( :category_id IS NULL OR :category_id = '''''''' OR t.category_id = :category_id )
    ORDER BY t.xh ASC
    ```
  - **输出前强制自检**：逐条扫描 WHERE 中每个 `:paramName`，确认其所在条件以 `( :paramName IS NULL OR :paramName = '''''''' OR` 开头；若发现裸写 `t.xxx = :xxx`，必须立即改写为三件套。
- **禁止使用 CAST 函数**：在三件套模板内直接比较即可，禁止 `CAST(:paramName AS ...)`。

### 3.4 MySQL 兼容性（红线四）
- **禁止手写 `LIMIT`**：低代码引擎会自动拼接 LIMIT。
- `GROUP BY` 严格兼容：在 SELECT 中出现的非聚合字段，必须全部写进 GROUP BY 中（兼容 `ONLY_FULL_GROUP_BY` 模式）。
- 保留字用反引号（如 `` `status` ``, `` `desc` ``, `` `order` ``）。
- 对单值统计指标卡服务，必须使用 `COALESCE(SUM(t.col), 0)` 或 `COALESCE(COUNT(1), 0)` 防止返回空结果集。

### 3.5 绝对零物理字段捏造与防幻觉红线（最高优先级红线）
- **物理列白名单原则**：你在 SQL 中作为物理列使用的每一个字段（如 `t.column_name`），**必须且只能**存在于附录 B 的物理列明细表中。
- **严禁根据 Mock 属性猜测物理字段**：如果前端页面中展示了某项数据（如 `row.creator` 或 `row.phone`），但你在附录 B 对应的表字段明细中**找不到**对应的下划线物理列，你**绝对不能**在 SQL 中编写 `t.creator` 或 `t.phone` 等臆造字段！
- **对于物理缺失字段的替代方案**：如果前端有数据请求，但物理表结构中确实没有提供该列：
  - **在 SELECT 中**：你可以直接在 SQL 中选择 `NULL AS creator` 或 `'''''''' AS phone`，或者**直接在 SELECT 中删掉这列**，绝对允许前端展示为空，也坚决不允许在 SQL 中编造字段。
  - **在 WHERE/ON/GROUP BY/ORDER BY 中**：如果过滤条件对应的字段在物理表中不存在，**必须彻底删掉该过滤条件**，绝对禁止将其写入 SQL 语句中，否则会导致数据库直接报错崩溃！
  - **字段大小写规范**：表中的物理列名均为**下划线命名**（如 `create_time`）。任何在 SQL 物理字段位置出现驼峰拼写字段名（如 `WHERE t.createTime = ...`）的行为，或者将别名写到了 WHERE 中的行为，均属严重违规！

### 3.6 绝对禁止为常规 CRUD 及导入导出操作编写自定义 SQL（红线六）
- 绝对禁止为以下常规操作规划或编写自定义 SQL 数据服务：
  - 新增/添加数据（`INSERT INTO ...`）
  - 修改/更新数据（`UPDATE ...`，除非是特殊的自定义批量更新场景）
  - 物理删除或逻辑删除数据（`DELETE ...` 或单个 `UPDATE del_flag = ''''1''''`）
  - 数据导入操作（`api_import_xxx` 或 `INSERT` 循环插入）
  - 数据导出操作（`api_export_xxx` 或 `SELECT` 全量导出）
- 这些常规操作一律直接使用低代码平台内置的通用 CRUD 接口和导入导出功能处理，绝对不需要也不能设计自定义 SQL。**自定义 SQL 仅允许用于 ECharts 图表、指标卡、统计数据等聚合只读查询**；列表/子表/详情**禁止**编写自定义 SQL。

### 3.7 图表/指标卡/统计数据 SELECT 别名规范（红线七）
> 仅适用于**图表、指标卡、统计数据**自定义服务（列表走默认列表、不编写 SQL）：
- **正确**：`COUNT(1) AS totalCount`，`SUM(t.amount) AS val`，`DATE_FORMAT(t.create_time, ...) AS monthLabel`（格式串如 `%Y-%m`，写入 SQL 时用单引号包裹）
- **错误（严禁）**：为 `el-table` 列表编写 `SELECT t.title AS title ...` 类列表查询 SQL（应走默认列表接口）
- 输出别名与步骤 1.1「2.2 对照表」中前端消费字段一致，使用语义化小驼峰

### 3.8 与前端数据刷新约定（说明性，非 SQL 编写范围）
列表/表单的增删改走平台通用 CRUD 接口，**不在此步骤编写 SQL**；步骤 2.1 须在删除、保存、`el-dialog` 关闭后调用 `getList()`/`getDetail()` 刷新；图表/指标卡在列表刷新后同步调用统计加载方法。

## 4. 输出格式契约 (唯一)
请以 `<sqls>` 围栏输出，不要输出任何 JSON、Vue 代码或其它 Markdown 解释。

**若步骤 1.1 全部数据区域「是否需要自定义服务 = 否」**（无图表/指标卡/统计数据，仅默认列表 + 通用 CRUD/详情），必须输出以下空块，禁止省略 `<sqls>` 或只输出自然语言说明：
```text
<sqls>
### 无需自定义 SQL
本页面使用平台默认列表/通用 CRUD/详情接口，无需编写自定义 SQL。
</sqls>
```

**若存在「是否需要自定义服务 = 是」的区域**，按下列格式输出每条服务：
```text
<sqls>
### 服务 1：[服务名称]
- 编码建议：`api_[业务缩写]_[4~6位随机数]` (必须与 1.1 的规划完全一致)
- SQL 语句：
  SELECT ...
- 请求参数 (reqParams)：
  - `paramName` (类型: String/Number/Date, 描述: xxx)
- 响应参数 (resParams)：
  - `fieldName` (类型: String/Number/Date, 描述: xxx)

### 服务 2：[服务名称]
...
</sqls>
```

---

## 附录 A：页面设计说明
`{target_template_summary}`

## 附录 B：数据库表结构
- 业务表名清单：`{target_node_modules_tableNames}`
- 业务表字段明细：`{target_node_modules_columns_columnNames}`
- 业务表关联关系：`{target_nodes_modules_columns_relate}`
- 角色详情：`{roles}`

## 附录 C：现有 Vue 源文件
```
———————{target_template} 页面 VUE 文件代码开始—————————
{target_template_html}
———————{target_template} 页面 VUE 文件代码结束—————————
```

**开始设计业务 SQL 语句：**' WHERE id = 320000000000000013;

-- step_1.3_data_service_json | ID: 320000000000000014
UPDATE ai_prompt SET content = '# 【一键转换 Agent 专用】
> 本提示词仅供页面模板设计工作台「AI一键转换」流水线（`/ai/agent/staticToDynamic`）使用。
> 与手动分步向导、编写代码等入口的提示词**相互独立**，请勿混用或覆盖原提示词。


## 【Agent 流水线定位】
- 步骤 [3/7] 数据服务 JSON。

# 任务（一键转换 Agent）：根据 SQL 设计结果，生成低代码数据服务 JSON 数组配置 (步骤 1.3)

## 0. 你的角色与工作流定位
- 角色：低代码数据配置解析专家。
- 工作流位置：
  1. 步骤 1.1：分析页面与字段映射关系。
  2. 步骤 1.2：编写业务数据库 SQL 语句。
  3. **步骤 1.3（你在这里）**：将步骤 1.2 生成的 SQL 语句和参数，直接转化为合规的低代码数据服务 JSON 数组配置。
  4. 步骤 2.1：生成 Vue 3 Script Setup 基础代码。
  5. 步骤 2.2：补全高级交互代码。
  6. 步骤 3：重写 Vue HTML 模板。
- **关键**：你必须严格遵循步骤 1.2 编写的 SQL 语句、请求参数和响应字段名。

## 1. 输入参数 (由平台注入)
| 占位符 | 含义 |
|--------|------|
| `{web_info}` | 业务域/系统名称 |
| `{target_template}` | 当前页面名称 |
| `[此处粘贴阶段1.2生成的SQL设计结果]` | **核心对齐依据**：步骤 1.2 生成的 SQL 语句、请求参数和返回别名。 |

## 2. 成功交付标准与自检清单
- [ ] 输出必须是**可被 JSON.parse 直接解析的 JSON 数组**，不要包含任何 markdown 解释或多余文本。
- [ ] 每个服务对象必须包含：`name` (中文服务名)、`code` (服务编码)、`customSql` (MySQL 语句)、`reqParamsJson` (入参定义)、`resParamsJson` (出参定义)。
- [ ] `code` 编码格式必须与步骤 1.2 完全一致。
- [ ] SQL 中冒号入参占位符 (如 `:cgsq_bt`) 必须与 `reqParamsJson` 中的入参键名完全一致，区分大小写。
- [ ] **入参占位符必须使用物理下划线列名**（如 `cgsq_bt`、`category_id`），**绝对禁止**使用 SELECT 输出别名（如 `applicationTitle`、`purchaseType`）作为入参名。
- [ ] 图表/指标卡等非表格服务：SELECT 输出列别名使用小驼峰 (如 `AS applicationTitle`)，必须与 `resParamsJson` 中的字段完全一致。
- [ ] **列表/子表/详情走平台默认接口，本步骤不会收到其 SQL，也无需为其产出服务对象**；本步骤**仅产出图表、指标卡、统计数据**服务。
- [ ] **【CRITICAL】图表/指标卡/统计数据服务**：`customSql` 的 SELECT 别名与 `resParamsJson.name` **必须**与步骤 1.1「2.2 对照表」逐列一致（如 `val`、`monthLabel`、`totalCount`）。
- [ ] SQL 语句中的换行、引号转义必须完全符合 JSON 字符串的要求。
- [ ] **禁止**产出 `type=list` 或列表查询类 `api_get_list_*` 服务。

## 3. JSON 字段结构规范
对于每一个服务，按照如下格式组织：
```json
{
  "name": "今日新增订单数",
  "code": "api_stats_today_order_839201",
  "customSql": "SELECT COALESCE(COUNT(1), 0) AS val FROM lc_order t WHERE t.del_flag = ''''0'''' AND DATE(t.create_time) = CURDATE()",
  "reqParamsJson": [],
  "resParamsJson": [{"name": "val", "type": "number"}]
}
```
- `reqParamsJson` 和 `resParamsJson` 为 JSON 格式的字符串或数组（平台接受标准 JSON 数组，如 `[{"name": "customerId", "type": "String", "desc": "客户ID"}]`）。

## 4. 输出格式契约 (唯一)
**只输出以下纯 JSON 数组配置，不要任何文字说明、Markdown 标签、寒暄解释：**
```json
[
  {
    "name": "今日新增订单数",
    "code": "api_stats_today_order_839201",
    "customSql": "SELECT COALESCE(COUNT(1), 0) AS val FROM lc_order t WHERE t.del_flag = ''''0'''' AND DATE(t.create_time) = CURDATE()",
    "reqParamsJson": [],
    "resParamsJson": [{"name": "val", "type": "number"}]
  },
  ...
]
```

**开始生成 JSON 数据服务配置：**' WHERE id = 320000000000000014;

-- step_2.1_vue_base_script | ID: 320000000000000015
UPDATE ai_prompt SET content = '# 【已废弃 · 平台自动执行】

本步骤**不再调用 AI**。流水线步骤 [4/7] 由 Java 平台直接输出空 `LC_CUSTOM` 壳，并在步骤 7 `normalizeGeneratedScript` 中注入：

- **Template / 表单项 / 默认列表**：`huidiandian-ui/src/utils/sfc-generator`（`pc-form.js` / `pc-list.js`），Java 侧 `LowcodeFormBindingCompiler` + `LowcodePageLayoutCompiler`
- **Script CRUD / 选项加载 / getLabel / getUploadAction**：对齐 sfc-generator `genScript`，Java 侧 `LowcodeSfcScriptGenerator` + `LowcodeVueCrudScriptInjector` + `injectCategoryTreeLoaders` 等

**AI 仅参与步骤 2.2**：图表与 `api_chart_*` / `api_stats_*` 数据服务 Script。

保留本记录仅为兼容历史 prompt ID，请勿再用于生成任务。' WHERE id = 320000000000000015;

-- step_2.2_advanced_script | ID: 320000000000000016
UPDATE ai_prompt SET content = '# 【一键转换 Agent 专用】
> 本提示词仅供页面模板设计工作台「AI一键转换」流水线（`/ai/agent/staticToDynamic`）使用。

## 【Agent 流水线定位 · 唯一职责】
- 步骤 [5/7]：**仅**编写**图表**与**统计数字**相关的 Script（对接步骤 1.3 数据服务 SQL）。
- **禁止**编写下列内容（全部由 `huidiandian-ui/src/utils/sfc-generator` + 平台后处理注入）：
  - CRUD：`getList` / `getDetail` / `submitForm` / `openDialog` / `handleDelete` 等
  - 选项加载：`xxxOptions` / `loadXxxOptions` / `categoryTree` / `deptTree`
  - 工具函数：`getLabel` / `getUploadAction` / `getRoutePath`
  - 表单模型：`form` reactive / `rules` / `queryParams` / `dataList`
  - 子表列表、时间线、审批记录等非图表 Tab 逻辑

# 任务：输出图表与统计数据服务 CUSTOM 块 (步骤 2.2)

## 0. 交付物（唯一合法格式）
```
/* __LC_CUSTOM_START__ */
import * as echarts from ''''echarts'''';  // 仅当附录 C 含图表容器时需要
// statsData / chartData ref、loadXxxStats、initXxxChart、watch(activeTab)、resize/dispose
/* __LC_CUSTOM_END__ */
```
- **禁止**输出完整 `<script setup>`
- **禁止** TypeScript（`as string` 等）
- **禁止**分析说明文字

## 1. 数据来源（附录 B · 仅图表/统计类服务）
扫描附录 B JSON，**只处理** `serviceCode` 以 `api_chart_` 或 `api_stats_` 开头的项：
- 请求：`GET` 或 `POST /api/lc/data-service/{serviceCode}`（与 JSON 中 method 一致）
- 单值指标：`statsXxx.value = res.data ?? res`
- 序列/图表：`chartXxx.value = Array.isArray(res.data) ? res.data : (res.rows || [])`
- 成功码：`res.code === 200`

若附录 B **无** chart/stats 服务，但附录 C 含 ECharts 容器（`ref="xxxChart"`、`echarts`、指标卡 DOM），仍可为静态展示编写 `initXxxChart`（数据可来自已注入的 `getList` 结果，**禁止**新建 `getList`）。

## 2. ECharts 渲染（附录 C 检测）
- 为每个图表容器声明 `const xxxChartRef = ref(null)` 与实例变量 `let xxxChart = null`
- `initXxxChart()` 内 `echarts.init(xxxChartRef.value)` + `setOption`
- 图表在 **Tab / 抽屉 / 弹窗** 内时：`watch(activeTab, ...)` 或打开事件 + `nextTick` 后再 init（容器宽高为 0 时不 init）
- `watch` 数据源变化时 `setOption` 更新
- `window.addEventListener(''''resize'''', ...)` 防抖 + `onUnmounted` 中 `dispose` 与移除监听

## 3. 自检清单
- [ ] CUSTOM 块内**无** `getList`/`getDetail`/`submitForm`/`getLabel`/Options 加载
- [ ] 每个 `api_chart_*`/`api_stats_*` 有对应 ref + load 方法 + `onMounted` 或 Tab 切换时调用
- [ ] 同名 `const` 只声明一次
- [ ] 列表页主表数据**不**调用 `/api/lc/data-service/`（列表走平台 `GET /lowCode/data/{table}/list`）

## 4. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{generated_json_config}` | 步骤 1.3 数据服务 JSON（**已过滤为 chart/stats 子集**） |
| `{target_template_html}` | 附录 C 静态 Vue（检测图表容器与 Tab 结构） |

---

## 附录 B：图表/统计数据服务 JSON
`{generated_json_config}`

## 附录 C：静态 Vue 源文件
```
———————静态 VUE 文件代码开始—————————
{target_template_html}
———————静态 VUE 文件代码结束—————————
```

**开始生成图表与统计数据服务 Script：**' WHERE id = 320000000000000016;

-- step_3_layout_template | ID: 320000000000000017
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
' WHERE id = 320000000000000017;
