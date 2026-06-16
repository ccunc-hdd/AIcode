-- 6 步一键转换提示词 UPDATE 语句
-- 由 doc/prompt_step*.text 自动导出
-- 执行前请确认数据库表：ai_prompt

-- 步骤1.1 | ID: 320000000000000001 | 步骤1.1_页面静态转动态_分析
UPDATE `ai_prompt` SET `title` = '步骤1.1_页面静态转动态_分析', `content` = '```text
# 任务：分析静态 Vue 页面与物理表结构，生成字段映射分析报告 (步骤 1.1)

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
- 第 2.2 节必须**直接从附录 C 扫描所有主列表 `el-table-column prop` 逐列生成**，不得遗漏；SELECT 输出别名必须与 prop 一致（下划线 prop 允许小驼峰别名互认）。
- 关联展示列（`data-lc-type="relate"`）须在 2.2 备注 JOIN 来源表与物理列，且 SELECT 别名仍与 prop 一致。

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
- 在「接口方案规划清单」中，**每个标签页的数据区块单独一行**；子表标签（如计划事项 `lc_jhsx`）须设计列表查询自定义服务；时间线/审批记录若有物理表支撑则设计只读查询服务，无物理表则标注「暂用流程接口或标记缺失」。
- 子表标签须明确外键关联主表字段（如 `lc_jhsx.gzjh_id` → `lc_gzjh.id`），供步骤 1.2 SQL 设计使用。
- Tab 内 ECharts 须在规划中注明「需在 activeTab 切换后初始化」。

### 2.2 物理表与物理列对齐 (CRITICAL)
- 找出上述数据区块对应的**真实物理表名**和**真实物理列名**（必须来源于附录 B，严禁凭空想象任何列名）。
- **字段存在性核对原则（对齐附录 B）**：对于扫描出的每一个 Mock 变量（如 `row.creator`）：
  - 检查附录 B 中是否存在同义的物理列名（通常是下划线命名，如 `create_by`）。
  - **如果找不到对应物理列**：必须在映射表的【备注/校验状态】中明确标记为：`✖ 物理字段不存在 (后续在 SQL 中将用 NULL 填充或直接丢弃列，绝对禁止凭空捏造物理列)`。
- **表单与查询区联动字段**：如果表单中有个 Mock 属性为 `form.type`，对应真实的分类外键列是 `category_id`，必须在分析中映射为 `form.category_id` -> `category_id`。
- **关联关系核对**：如果要关联其他表（如用户表 `sys_user`），检查关联的外键列是否存在于主表的物理字段明细中。如果附录 B 中找不到外键关联列，**禁止在后续设计该联合服务**，必须在分析中指出。

### 2.3 决定数据服务接口类型
根据以下规则，将各个页面区块的数据加载设计为“通用 CRUD”或“自定义 SQL 服务”：
- **列表/表格（包括单表列表、多表联合列表）**：必须且只能通过编写并调用自定义数据服务接口实现（如 `api_get_list_xxx`），绝对不要使用通用列表接口。所有列表分页查询统一判定为“是否需要自定义服务 = 是”，并为此设计自定义数据服务 SQL。
- **表单初始化/查看/修改详情回显**：统一使用通用详情接口（`GET /lowCode/data/${tableName}/${id}`），通过 `request` 直接调用，绝对禁止使用自定义服务。
- **ECharts 统计图表/指标卡**：通常需要聚合统计（如 `GROUP BY`, `COUNT`, `SUM`），必须设计为自定义服务，命名如 `api_chart_xxx` 或 `api_stats_xxx`。
- **树形/下拉选项数据**：如果有分类树或常量选择，强制调用系统统一分类接口 `/system/categoryTree/tree`。并在分析报告的映射表中，明确备注其关联的物理列名（如 `category_id` 或 `jxjb`）。后续代码生成中，选项 options 的 value 属性一律绑定通用树节点的 `id`（数字 ID），绝对不需要绑定或引入 any `node_value`。**绝对禁止设计任何自定义 SQL 服务，也绝对禁止调用 `/system/dict/data/type/{type}` 等字典接口。**
- **【CRITICAL】categoryType 映射**：每个树/下拉控件必须在分析报告中单独给出 `categoryType`，格式**必须且只能**为 `{所属物理表}_{v-model物理列名}`（如 `lc_cgsqd_category_id`、`lc_cgsqd_jxjb`）。**绝对禁止**沿用静态模板中 `data-lc-category-type="purchase_type"` 等 Mock 值；若 Mock 值不符合 `lc_xxx_yyy` 物理列格式，必须在映射表中标注为「Mock 值已废弃，使用 lc_cgsqd_category_id」。
- **数据写入、操作及导入导出操作（新增、修改表单提交、删除、数据导入导出等）**：一律直接由平台的内置通用接口和通用功能直接处理，**绝对禁止为其设计任何自定义 SQL 服务**（例如：新增/修改提交、批量删除、数据导入 `api_import_xxx` 等，均无需设计自定义服务，应在方案规划清单中标记是否需要自定义服务为“否”）。自定义 SQL 服务仅允许用于**只读的多表联合列表查询、图表统计、指标卡计算等复杂查询场景**。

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

## 2.2 列表数据服务 SELECT 别名与表格 prop 对照表（CRITICAL - 步骤 1.2/1.3/2.1 唯一权威来源）
针对第 4 节中「是否需要自定义服务 = 是」且用于 `el-table` 展示的列表查询服务，必须为**每一个** `el-table-column prop` 填写一行对照：

| 服务编码 | el-table-column prop | SELECT 输出别名（必填） | 物理列名 | 备注 |
| :--- | :--- | :--- | :--- | :--- |
| `api_get_list_wpmx_xxx` | `title` | `title` | `title` | ✓ 禁止 `itemCode` |
| `api_get_list_wpmx_xxx` | `wpmc` | `wpmc` | `wpmc` | ✓ 禁止 `itemName` |
| `api_get_list_cgsqd_xxx` | `cgsq_bt` | `cgsq_bt` 或 `cgsqBt` | `cgsq_bt` | 下划线 prop 可用小驼峰别名 |

**硬性规则**：
- SELECT 输出别名必须与 `el-table-column prop` **逐列一致**（下划线物理列名允许其小驼峰形式互认，如 prop=`cgsq_bt` 可用别名 `cgsq_bt` 或 `cgsqBt`）。
- **绝对禁止**使用与 prop 无关的语义化英文名（如 prop=`title` 却写 `AS itemCode`，prop=`wpmc` 却写 `AS itemName`，prop=`ggxh` 却写 `AS specification`），否则将导致表格列无法展示数据，步骤 2 需额外编写 `mapListRowFields` 兜底。
- 图表/指标卡/ECharts 等非表格服务不受此限，仍可使用语义化小驼峰（如 `val`、`monthLabel`、`applicationTitle`）。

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
| 客户表格列表 | 自定义服务 | 是 | `api_get_list_customer_519201` |
| 今日新增订单数指标卡 | 自定义服务 | 是 | `api_stats_today_order_839201` |
| 近 12 月销售额趋势图表 | 自定义服务 | 是 | `api_chart_sales_trend_517293` |
| 部门下拉选项 | 系统接口 `/system/user/deptTree` | 否 | — |

## 5. 防捏造与防 ambiguous 终极承诺
> 承诺：我已逐一核对附录 B 的物理表结构，上述字段映射中列出的所有表名、物理列名、外键字段 100% 存在于附录 B 中，绝对不含凭空捏造的属性；所有跨表关联皆有物理外键支撑。
</analysis>
```

## 4. 机器可读结构化 JSON（必须输出，紧跟 \\<analysis\\> 之后）
在 `<analysis>` 围栏内容完成后，必须**立即紧跟**输出以下 JSON，用 `<mapping_json>` 和 `</mapping_json>` 标记包围（不需要 ```json 围栏）：

```text
<mapping_json>
{
  "pageType": "classic_list",
  "tableName": "lc_xxx",
  "tabCount": 1,
  "listAliasMappings": [
    { "serviceCode": "api_get_list_xxx_1234", "prop": "title", "selectAlias": "title", "physical": "title" },
    { "serviceCode": "api_get_list_xxx_1234", "prop": "wpmc", "selectAlias": "wpmc", "physical": "wpmc" }
  ],
  "refreshPlan": [
    { "trigger": "dialog_close", "methods": ["getList"] },
    { "trigger": "delete_success", "methods": ["getList"] },
    { "trigger": "form_save_success", "methods": ["getList", "getDetail"] }
  ],
  "services": [
    { "code": "api_xxx_list_1234", "type": "list",  "table": "lc_xxx" },
    { "code": "api_xxx_stats_5678", "type": "stats", "table": "lc_xxx" }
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
- `listAliasMappings`：**主列表**每个 `el-table-column prop` 必须有一行；`selectAlias` 必须与 `prop` 一致（下划线 prop 可用小驼峰别名）。后续步骤 1.2/2.1 **只读此数组**，禁止语义化英文名。
- `refreshPlan`：增删改/弹窗关闭后须刷新的方法清单，供步骤 2.1 实现。
- `services`：全部自定义数据服务，`type` 取值 `list` / `stats` / `chart` / `count`，必须与第 4 节「接口方案规划清单」完全对应。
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

**开始进行数据分析与字段映射：**
```
' WHERE `id` = 320000000000000001;

-- 步骤1.2 | ID: 320000000000000002 | 步骤1.2_页面静态转动态_编写SQL
UPDATE `ai_prompt` SET `title` = '步骤1.2_页面静态转动态_编写SQL', `content` = '# 任务：根据字段映射分析结果，编写业务数据库 SQL 语句 (步骤 1.2)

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
- [ ] 针对步骤 1.1 规划清单中每一个**“是否需要自定义服务”为“是”**的数据区域，必须编写出对应的 SQL。
- [ ] 每一条 SQL 必须明确标出其**【输入参数】** (如 `:customerId`) 和**【输出字段/别名】**。
- [ ] 图表/指标卡等非表格服务的 SQL 输出别名使用**小驼峰（camelCase）**；**列表查询服务**（供 `el-table` 展示）的输出别名必须与步骤 1.1「2.2 对照表」及附录 C 的 `el-table-column prop` 对齐（见 3.7 红线）。
- [ ] **若附录 C 为空或静态页已直接使用物理列名**：以步骤 1.1「2.2 对照表」为唯一权威，SELECT 输出别名必须与 prop **逐列同名**（允许 `cgsq_bt` ↔ `cgsqBt` 互认）。
- [ ] SQL 中 SELECT、WHERE、ON、GROUP BY 所使用的所有列名，必须在步骤 1.1 的映射表以及附录 B 中明确定义。严禁臆造不存在的字段。
- [ ] WHERE 中每一个**前端可选传入**的 `:paramName`，均已用三件套模板 `( :param IS NULL OR :param = '''' OR t.col = :param )` 包裹，**不存在**裸写 `t.col = :col` 的情况（见 3.3）。

## 3. SQL 编写硬性红线

### 3.1 敏感词屏蔽（红线一）
**绝对禁止**在 SQL 中（包括注释）出现以下 11 个独立单词（不区分大小写）：
`delete`, `drop`, `alter`, `truncate`, `create`, `rollback`, `rename`, `comment`, `grant`, `revoke`, `commit`。
- *物理列与别名处理*：若物理字段包含 `delete_time` 等，别名必须改写为 `AS delTime` 或 `AS delDate`，绝对不允许直接出现 `delete` 单词作为物理列或别名的一部分写入 SQL。
- *逻辑删除处理规范*：对于“删除”操作，如果是逻辑删除，必须且只能编写 `UPDATE` 语句（如 `UPDATE t SET t.del_flag = ''1'' WHERE t.id = :id`），在注释或逻辑中请使用 "logical delete" 或 "del_flag" 等词语描述，绝对禁止在任何地方出现独立的 `delete` 单词。如果是物理删除，则直接引导前端调用通用的 DELETE CRUD 接口，不需要且禁止为其编写自定义 SQL 数据服务。

### 3.2 表别名与 Ambiguous 防御（红线二）
- 多表联合查询**仅允许 `LEFT JOIN`**，绝对禁止 `INNER JOIN` / `RIGHT JOIN`。
- 所有查询列（SELECT 内）和过滤条件（WHERE/ON 内）**必须带表别名前缀**（例如 `t.id`, `u.user_name`），严禁裸写字段名以防止数据库抛出 Ambiguous Column 报错。
- `WHERE` 条件中引用的所有别名表，必须在 `FROM` 或 `LEFT JOIN` 中已声明。

### 3.3 过滤条件与参数绑定规范（红线三）
- WHERE 过滤字段物理列名必须 100% 对齐，且参数占位符必须命名正确。
- **【最高优先级】入参占位符与 SELECT 别名严格分离**：
  - SELECT 输出别名（如 `t.cgsq_bt AS applicationTitle`）**仅用于前端展示**，**绝对禁止**将该别名用作 WHERE 中的冒号入参名。
  - WHERE / ORDER BY 中的冒号入参（`:paramName`）**必须且只能**使用**物理下划线列名**（如 `:cgsq_bt`、`:category_id`、`:nrfb_id`），与前端 `queryParams` 键名、步骤 1.3 的 `reqParamsJson.name` 三者完全一致。
  - **错误示例（严禁）**：`t.cgsq_bt LIKE CONCAT(''%'', :applicationTitle, ''%'')` — `:applicationTitle` 是 SELECT 别名，前端传的是 `cgsq_bt`，会导致查询条件失效。
  - **正确示例**：`t.cgsq_bt LIKE CONCAT(''%'', :cgsq_bt, ''%'')` 且 `SELECT t.cgsq_bt AS applicationTitle`。
  - 日期区间入参命名：同一物理列的起止过滤使用 `:sqrq_start` / `:sqrq_end`（或 `:create_time_start` / `:create_time_end`），**禁止**使用 `:startDate` / `:endDate` 等 Mock 名。
- **【强制】可选查询参数必须包裹「三件套」模板**（平台 EXPLAIN Dry-run 与运行时均依赖此格式，裸写将导致校验失败）：
  - 凡 `:paramName` 用于**前端可选传入**的过滤（搜索框、下拉、父级 ID、关联外键等），**绝对禁止**裸写：
    - ❌ `t.nrfb_id = :nrfb_id`
    - ❌ `t.cgsq_bt LIKE CONCAT(''%'', :cgsq_bt, ''%'')`（缺外层三件套）
  - **必须**按类型选用下列完整模板（冒号入参名必须与物理列名一致）：
    - 精确：`( :col IS NULL OR :col = '''' OR t.col = :col )`
    - 模糊：`( :col IS NULL OR :col = '''' OR t.col LIKE CONCAT(''%'', :col, ''%'') )`
    - 日期起：`( :col_start IS NULL OR :col_start = '''' OR t.col >= :col_start )`
    - 日期止：`( :col_end IS NULL OR :col_end = '''' OR t.col <= :col_end )`
  - **固定业务条件**（永远生效、不由前端传参）可直接写死字面量，**不需要**三件套：
    - 逻辑删除：`t.del_flag = ''0''`
    - 固定状态枚举：`t.audit_status = ''1''`（若业务要求写死）
  - **完整 WHERE 正确示例**：
    ```sql
    WHERE t.del_flag = ''0''
      AND ( :nrfb_id IS NULL OR :nrfb_id = '''' OR t.nrfb_id = :nrfb_id )
      AND ( :category_id IS NULL OR :category_id = '''' OR t.category_id = :category_id )
    ORDER BY t.xh ASC
    ```
  - **输出前强制自检**：逐条扫描 WHERE 中每个 `:paramName`，确认其所在条件以 `( :paramName IS NULL OR :paramName = '''' OR` 开头；若发现裸写 `t.xxx = :xxx`，必须立即改写为三件套。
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
  - **在 SELECT 中**：你可以直接在 SQL 中选择 `NULL AS creator` 或 `'''' AS phone`，或者**直接在 SELECT 中删掉这列**，绝对允许前端展示为空，也坚决不允许在 SQL 中编造字段。
  - **在 WHERE/ON/GROUP BY/ORDER BY 中**：如果过滤条件对应的字段在物理表中不存在，**必须彻底删掉该过滤条件**，绝对禁止将其写入 SQL 语句中，否则会导致数据库直接报错崩溃！
  - **字段大小写规范**：表中的物理列名均为**下划线命名**（如 `create_time`）。任何在 SQL 物理字段位置出现驼峰拼写字段名（如 `WHERE t.createTime = ...`）的行为，或者将别名写到了 WHERE 中的行为，均属严重违规！

### 3.6 绝对禁止为常规 CRUD 及导入导出操作编写自定义 SQL（红线六）
- 绝对禁止为以下常规操作规划或编写自定义 SQL 数据服务：
  - 新增/添加数据（`INSERT INTO ...`）
  - 修改/更新数据（`UPDATE ...`，除非是特殊的自定义批量更新场景）
  - 物理删除或逻辑删除数据（`DELETE ...` 或单个 `UPDATE del_flag = ''1''`）
  - 数据导入操作（`api_import_xxx` 或 `INSERT` 循环插入）
  - 数据导出操作（`api_export_xxx` 或 `SELECT` 全量导出）
- 这些常规操作一律直接使用低代码平台内置的通用 CRUD 接口和导入导出功能处理，绝对不需要也不能设计自定义 SQL。自定义 SQL 只允许用于只读的列表查询（包括单表列表和多表联合列表）、图表统计、指标卡计算等复杂查询场景。

### 3.7 列表查询服务 SELECT 别名与表格 prop 对齐（红线七 - 最高优先级）
服务于 `el-table` 的列表查询 SQL，其 SELECT 输出别名**必须**严格遵循步骤 1.1「2.2 列表数据服务 SELECT 别名与表格 prop 对照表」及附录 C 中 `el-table-column prop`，**逐列一一对应**：
- **正确**：`t.title AS title`，`t.wpmc AS wpmc`，`t.ggxh AS ggxh`，`t.sl AS sl`，`t.cgsq_bt AS cgsqBt`（prop 为 `cgsq_bt` 时可用物理列名或其小驼峰）
- **错误（严禁）**：`t.title AS itemCode`，`t.wpmc AS itemName`，`t.ggxh AS specification`，`t.sl AS quantity` — 语义化英文名与表格 prop 不一致，将导致 Vue 静态校验失败
- 下划线物理列名（如 `cgsq_bt`）作为 prop 时，别名可用 `cgsq_bt` 或 `cgsqBt`；纯小写无下划线列名（如 `title`、`wpmc`）别名**必须**与 prop 同名，禁止替换为英文语义名
- 图表/指标卡/ECharts 等非表格服务仍可使用语义化小驼峰别名（如 `AS val`、`AS monthLabel`）

### 3.8 与前端数据刷新约定（说明性，非 SQL 编写范围）
列表/表单的增删改走平台通用 CRUD 接口，**不在此步骤编写 SQL**；步骤 2.1 须在删除、保存、`el-dialog` 关闭后调用 `getList()`/`getDetail()` 刷新，保证与本文 SELECT 别名对齐后的列表数据一致。

## 4. 输出格式契约 (唯一)
请以 `<sqls>` 围栏输出，不要输出任何 JSON、Vue 代码或其它 Markdown 解释。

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

**开始设计业务 SQL 语句：**
' WHERE `id` = 320000000000000002;

-- 步骤1.3 | ID: 114 | 步骤1.3_页面静态数据转动态_生成json
UPDATE `ai_prompt` SET `title` = '步骤1.3_页面静态数据转动态_生成json', `content` = '# 任务：根据 SQL 设计结果，生成低代码数据服务 JSON 数组配置 (步骤 1.3)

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
- [ ] **【CRITICAL】列表查询服务**（供 `el-table` 展示）：`customSql` 的 SELECT 别名与 `resParamsJson.name` **必须**与步骤 1.2 及步骤 1.1「2.2 对照表」中的表格 `prop` 逐列一致（如 prop=`title` 则别名和出参均为 `title`，**禁止** `itemCode`/`itemName`/`specification` 等语义化英文名）；下划线 prop 可用其小驼峰形式（如 `cgsq_bt` ↔ `cgsqBt`）。
- [ ] SQL 语句中的换行、引号转义（例如在 `LIKE CONCAT(''%'', :title, ''%'')` 中的单双引号）必须完全符合 JSON 字符串的要求。
- [ ] 列表服务字段名与步骤 1.1「2.2 对照表」对齐后，步骤 2.1 将在增删改及弹窗关闭时 `getList()` 刷新；本步骤**禁止**产出与表格 `prop` 不一致的列表出参名。

## 3. JSON 字段结构规范
对于每一个服务，按照如下格式组织：
```json
{
  "name": "今日新增订单数",
  "code": "api_stats_today_order_839201",
  "customSql": "SELECT COALESCE(COUNT(1), 0) AS val FROM lc_order t WHERE t.del_flag = ''0'' AND DATE(t.create_time) = CURDATE()",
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
    "customSql": "SELECT COALESCE(COUNT(1), 0) AS val FROM lc_order t WHERE t.del_flag = ''0'' AND DATE(t.create_time) = CURDATE()",
    "reqParamsJson": [],
    "resParamsJson": [{"name": "val", "type": "number"}]
  },
  ...
]
```

**开始生成 JSON 数据服务配置：**
' WHERE `id` = 114;

-- 步骤2.1 | ID: 320000000000000003 | 步骤2.1_页面静态转动态_生成Vue基础脚本
UPDATE `ai_prompt` SET `title` = '步骤2.1_页面静态转动态_生成Vue基础脚本', `content` = '# 任务：生成 Vue 3 Script Setup 基础逻辑与标准 CRUD 代码 (步骤 2.1)

## 【本步骤最高优先级自检（先读此处再开始生成代码）】
> 每生成一个方法/变量前，先对照以下规则，违反任何一条立即停止并修正后再继续。

1. **物理列名唯一权威来源**：附录 D 字段映射表 → 附录 C 中的实际绑定名，禁止使用 Mock 英文名（如 `applicationTitle`、`purchaseType`、`itemCode`）。
2. **变量唯一声明**：每个 `const xxx = ref(...)` / `reactive(...)` 全局只能声明一次，合并前必须全文搜索确认无重名。
3. **弹窗跳转禁止 router.push**：列表页打开表单/详情页必须用 `openFormDialog`，禁止 `router.push(formPagePath)`。
4. **数据刷新闭环**：增删改、弹窗关闭、导入成功后必须调用 `getList()` 或 `getDetail()`，禁止仅 `ElMessage.success` 后不刷新。
5. **多 Tab 全量实现**：含 `el-tabs` 时，每个 `el-tab-pane` 都要有独立的数据加载方法，禁止只实现第一个标签页或保留 Mock 数组。
6. **页面类型三分法**：经典列表页禁止 `defineProps`/`recordId`/`getDetail`/`watch(recordId)`；独立详情/弹窗子页必须 `defineProps`+`recordId`+`getDetail`；**主从布局页**（左列表右表单同页）必须 `getDetail(id)`+`submitForm`，但**禁止** `defineProps`/`recordId`/`watch(recordId)`。
7. **弹窗主键传递**：`openDialog` 必须 `formId.value = row?.id`；`onMounted` 禁止调用未定义的 `loadXxx()`（如 `loadDeptTreeOptions` 未声明则禁止 `await`）。
8. **form reactive 独立键 [CRITICAL]**：详情/表单页 `const form = reactive({...})` 中，附录 C 每个 `v-model="form.xxx"` / `prop="xxx"` 必须有**独立键**；禁止多个字段共用同一键，**禁止把表名（如 `lc_gzjh`）当字段名重复书写**。
9. **查看模式只读 [CRITICAL]**：详情/表单页 `formMode` computed 须将 `view`/`detail`/`read` 映射为 `''view''`，并识别弹窗传入的 `props.mode`；步骤 3 模板须为 `form.xxx` 控件绑定 `:disabled="formMode === ''view''"`（列表 `queryParams` 区域禁止绑定 formMode）。

## 0. 你的角色与交付物
- 角色：前端全栈逻辑架构师。
- 交付物：**仅一个完整的 `<script setup> ... </script>` 代码块**（用 ```vue 围栏）。
- **绝对禁止输出任何 ECharts 图表初始化、选项加载（如 categoryTree/tree、deptTree 等异步下拉框加载逻辑）和自定义数据服务调用方法。这些将在下一步（步骤 2.2）中补全。**
- **不输出任何分析、解释、Markdown 说明**。

## 1. 页面类型识别与生成规范 (CRITICAL)
- 请首先仔细阅读附录 C 的原始静态页面 Vue 源码 `{target_template_html}`，按以下**三种类型**识别（禁止简单二分为「有表格=列表页」）：

### 1.1 经典列表页
- **识别特征**：含 `<el-table>` + `<el-pagination>` + `queryParams` 查询区；表单通过 `dynamic-renderer`/`formPagePath` **弹窗**打开，**不是**同页右侧内嵌录入表单。
- **左树+右列表也算经典列表页**：左侧 `el-tree` 仅用于筛选（`handleTreeNodeClick` 写 `queryParams`），右侧仍是查询+表格+分页+弹窗表单（如 `left-tree-panel` + `right-content-panel` 内是表格而非 form 录入区）。
- **必须生成**：`loading`、`total`、`dataList`、`queryParams`、`getList()`、标准 CRUD、`openDialog`/`handleFormSuccess`/`handleDialogClose`。
- **【绝对禁止】**：`defineProps`、`recordId`、`getDetail()`、`loadDetail()`、`watch(recordId)`。

### 1.2 主从布局页（左列表/树 + 右内嵌表单）
- **识别特征**：同页左侧 `el-table`/`el-tree` 选中记录，**右侧内嵌** `v-model="form.xxx"` 录入表单；**没有** `dynamic-renderer`/`formPagePath` 弹窗表单；常见 `@row-click`/`@node-click`/`handleRowClick`/`selectedRow`。
- **必须生成**：
  - 左侧：`getList()`（或 `getTreeList()`）加载列表/树数据；`selectedRow`/`selectedId`/`currentRow` 管理选中项。
  - 右侧：`const form = reactive({...})`、`submitForm()`、`getDetail(id)`（或 `loadDetail(id)`，参数为选中行主键 `row.id`）。
  - 选中事件：`handleRowClick(row)` / `handleNodeClick(data)` 内调用 `getDetail(row.id)` 回填表单；`handleAdd()` 清空 form 进入新增模式。
  - 保存后：`submitForm` 成功 → `getList()` 刷新左侧 + 若有 id 则 `getDetail(form.id)` 回显。
- **【绝对禁止】**：`defineProps`、`recordId`、`watch(recordId)`（本页非弹窗子页，主键来自选中行而非 props）。
- **【禁止误判为经典列表页】**：虽有 `getList` 但右侧是内嵌 form 录入区时，仍按主从布局页生成，不得省略 `getDetail`。

### 1.3 独立详情/表单页
- **识别特征**：无顶层带分页的主列表；或由 `dynamic-renderer` 弹窗/路由打开的**单独**表单页；主要由 `v-model="form.xxx"` 录入控件组成。
- **必须生成**：`defineProps({ id, mode })` + `recordId = computed(() => props.id || route.query.id || route.params.id || '''')` + `watch(recordId)` + `getDetail()`（URL 使用 `recordId.value`）+ `submitForm()`。
- **【多标签页详情页 - CRITICAL】** 若含 `<el-tabs>`，须为每个标签页补全数据加载逻辑（见 4.4 节）。
- **禁止**定义顶层列表页的 `queryParams`/`getList()`/`handleExport()`（子表可用 `itemQueryParams`/`getItemList()`）。

- 旧版二分类说明（已废弃，以上三分法为准）：
  - ~~如果页面是列表页（有表格+分页）~~ → 见 1.1
  - ~~如果页面是详情页或表单页（无顶层分页表格）~~ → 见 1.3；**有表格不等于列表页**，须先排除 1.2 主从布局

## 2. 成功标准（代码生成前自检）
- [ ] 代码可直接放入 Vue SFC 运行，定义了所有基础变量与 CRUD 方法，无 mock 字段残留。
- [ ] 包含标准组件/API 的引入：`ref`, `reactive`, `computed`, `watch`, `onMounted`, `getCurrentInstance` (从 ''vue'')，`useRoute`, `useRouter` (从 ''vue-router'')，`request` (从 ''@/utils/request'')，`ElMessage`, `ElMessageBox` (从 ''element-plus'')。
- [ ] 表单 `form`、查询 `queryParams`、所有的 `v-model` 必须全部且 100% 使用**物理下划线列名**，无 mock 残留。
- [ ] **【CRITICAL】字段名必须以附录 C 原始 Vue 模板为准**：扫描附录 C 中 `queryParams.xxx`、`form.xxx`、`el-table-column prop="xxx"` 的实际绑定名（如 `cgsq_bt`、`category_id`、`title`），**绝对禁止**继续使用 Mock 英文字段名（如 `application_title`、`purchase_type`、`application_no`）。
- [ ] 弹窗跳转统一走 `formPagePath` 变量。该变量必须在代码生成时根据“附录 A：详情页路由清单”中的**专属路由**直接初始化为完整路径字符串（如 `/dynamic/lc_cgsqd/cgsqdxqy_5220_1`），**绝对禁止**留空或使用静态 el-form 弹窗逻辑。
- [ ] 统一使用 `formMode` 作为计算属性，并将传入的模式（edit/add/view/copy）映射为统一标准。
- [ ] **API 地址拼接**：导出/导入/模板下载必须使用 `window.__HC_API_URL__(path)`，禁止裸用 `/lowCode/data/...` 相对路径或 `import.meta.env`。
- [ ] **【CRITICAL】列表字段映射**：列表页/子表列表使用自定义数据服务时，对比附录 B 的 SELECT 别名与 `el-table-column prop`；若 prop 与接口字段不一致，在赋值前定义 `mapListRowFields` 并写 `dataList.value = mapListRowFields(rows)`（或子表等价变量），避免表格空白。
- [ ] **【CRITICAL】数据刷新**：列表页须实现 `handleFormSuccess`、`handleDialogClose`；增删改、导入、弹窗关闭后均调用 `getList()`；表单页 `submitForm` 成功后调用 `getDetail()`。
- [ ] **【CRITICAL】变量唯一声明**：每个 `const xxx = ref(...)` / `reactive(...)` **全局只能声明一次**，禁止重复声明同名变量（如 `zzbmOptions` 出现两次会导致 Vite 编译失败）。
- [ ] **【CRITICAL】上传 action**：模板含 `file-upload`/`image-upload`/`audio-upload`/`video-upload` 时，必须真实定义 `const getUploadAction = (tName) => \\`/lowCode/file/upload/\\${tName}\\`;`（非注释）。
- [ ] **【CRITICAL】form 键与模板一一对应**：`Object.keys(form)` 必须与附录 C 中 `form.xxx` / `prop` 绑定字段集合一致；禁止 form 内仅有一个键（如全写成 `lc_gzjh`）导致查看/修改时 `getDetail` 接口有数据但表单不回显。
- [ ] **【CRITICAL】查看只读**：详情/表单页 `formMode` computed 须识别 `props.mode === ''view''`；与步骤 3 联动，所有 `form.xxx` 控件须 `:disabled="formMode === ''view''"`，操作类按钮须 `v-if="formMode !== ''view''"`。

## 3. 输入参数
| 占位符 | 含义 | 来源 |
|--------|------|------|
| `{target_node_detail_templates}` | 详情页路由清单（可能为空） | 附录 A |
| `{generated_json_config}` | 步骤 1.3 的数据服务 JSON | 附录 B |
| `{target_template_html}` | 原始静态 Vue 源文件完整内容 | 附录 C |
| `[此处粘贴阶段1.1生成的分析与映射结果]` | 步骤 1.1 字段映射分析报告 | 附录 D（**物理列名权威来源，优先级高于附录 C 中的 Mock 名**） |

## 4. 基础逻辑框架（请按如下模版生成，根据页面类型裁剪）

### 4.1 引入与定义
```js
import { ref, reactive, computed, watch, onMounted, getCurrentInstance } from ''vue'';
import { useRoute, useRouter } from ''vue-router'';
import { ElMessage, ElMessageBox } from ''element-plus'';
import request from ''@/utils/request'';

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const loading = ref(false);

// 弹窗与表单状态定义
const dialogVisible = ref(false);
const formModeVal = ref(''view''); // 内部控制变量
const formId = ref('''');
const formPagePath = ref('''');
const formRef = ref(null);

const tableName = ref(''lc_xxx''); // 替换为主业务表名
// 远程模块通过主应用注入的全局方法拼接完整 API 地址；template 中通过下方变量绑定
const importUploadUrl = computed(() => window.__HC_API_URL__(`/lowCode/data/${tableName.value}/import`)); // 列表页 el-upload :action 绑定此变量
const form = reactive({
  id: '''',
  title: '''',
  category_id: '''',
  zzbm: '''',
  // 按附录 C 每个 form.xxx / prop 独立声明物理列名；禁止重复键、禁止用表名 lc_xxx 充当字段名
  create_by: '''',
  dept_name: '''',
  org_name: '''',
  create_time: '''',
  update_time: ''''
});

// 【列表页专用变量，详情页/表单页禁用且不应生成】
const total = ref(0);
const dataList = ref([]);
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  // 按照物理字段定义查询参数
});

const rules = reactive({
  // 基础校验规则
});
```

### 4.2 Props & Route 双兼容
```js
const props = defineProps({ id: [String, Number], mode: { type: String } });
const recordId = computed(() => props.id || route.query.id || route.params.id || '''');

const formMode = computed(() => {
  let m = (props.mode || route.query.mode || route.params.mode || '''').toString().toLowerCase().trim();
  if ([''edit'', ''update'', ''modify''].includes(m)) return ''update'';
  if ([''add'', ''create'', ''new''].includes(m)) return ''add'';
  if ([''copy'', ''clone''].includes(m)) return ''copy'';
  if ([''view'', ''detail'', ''read''].includes(m)) return ''view'';
  return recordId.value ? ''view'' : ''add'';
});

// 【CRITICAL】dynamic-renderer 弹窗路由前缀，模板 :path="getRoutePath(formPagePath)" 依赖此函数，缺失会导致添加/修改/查看按钮点击无效
function getRoutePath(path) {
  const appId = sessionStorage.getItem(''App-Id'');
  return appId ? `/app/${appId}${path}` : path;
}
```

### 4.3 标准方法规范
根据第 1 节中识别的页面类型编写对应的方法：

**【import.meta 使用范围 - CRITICAL】**
- 远程模块编译后无法访问 `import.meta.env`，**必须**使用 `window.__HC_BASE_API__`（主应用注入）或 `window.__HC_API_URL__(path)` 拼接完整 API 地址。
- `window.__HC_BASE_API__` **只能**出现在 `<script setup>` 代码块中（变量定义、`handleExport`、`downloadTemplate` 等方法内）。
- **绝对禁止**在 `<template>` 模板属性绑定（如 `:action="..."`、`:href="..."`）中直接使用 `import.meta`，Vue 模板表达式不支持 ES Module 语法，会导致 Vite 编译失败。
- 列表页若有 `el-upload` 导入组件，必须在 Script 中声明 `importUploadUrl`（见 4.1 模板），模板中 `:action="importUploadUrl"` 绑定该变量。

**【平台 API 响应规范 - 最高优先级】**
- 所有接口成功状态必须且只能使用 `res.code === 200` 校验，**绝对禁止**使用 `res.code === 0`！
- 通用列表接口 `GET /lowCode/data/${tableName.value}/list` 返回：`res.rows`（列表数据）、`res.total`（总条数）。
- 自定义数据服务 `POST /api/lc/data-service/[服务编码]` 返回时，列表数组**通常在 `res.data`（可能直接是数组）**，解析时必须优先判断：
  `dataList.value = Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || [])`
  `total.value = res.total || (Array.isArray(res.data) ? res.data.length : 0) || (res.data && res.data.total) || 0`

根据第 1 节中识别的页面类型编写对应的方法：
- **如果属于列表页**，必须编写这几个方法：
  - `getList()`：优先使用 `GET /lowCode/data/${tableName.value}/list`（物理表通用列表）；若步骤 1.3 生成了列表专用数据服务，则改用 `POST /api/lc/data-service/[服务编码]`。**请求体键名必须与数据服务 SQL 入参占位符及 queryParams 的物理下划线列名完全一致**（如 `{ page: queryParams.pageNum, perPage: queryParams.pageSize, cgsq_bt: queryParams.cgsq_bt, category_id: queryParams.category_id }`）。**绝对禁止** `applicationTitle`、`purchaseType`、`cgsqBt` 等 SELECT 别名或 Mock 驼峰参数。平台数据服务引擎分页参数为 `page` + `perPage`（不是 `pageNum`/`pageSize`）。成功校验 `res.code === 200`，解析 `const rows = Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || [])`。
    - **【CRITICAL】列表字段对齐**：扫描附录 C 所有 `el-table-column prop`（如 `title`、`wpmc`、`ggxh`、`sl`、`dj`、`je`、`slv`、`hsje`），与附录 B 数据服务返回字段逐列比对。
    - 若**完全一致**（含下划线 prop 与其小驼峰别名互认，如 `cgsq_bt` ↔ `cgsqBt`）：`dataList.value = rows`。
    - 若**不一致**（如接口返回 `itemCode`/`itemName` 但 prop 为 `title`/`wpmc`）：**必须**在 `getList` 前定义 `mapListRowFields`，并按附录 D「2.2 对照表」逐列映射，赋值 `dataList.value = mapListRowFields(rows)`。示例：
      ```js
      const mapListRowFields = (rows) => (rows || []).map(row => ({
        ...row,
        title: row.title ?? row.itemCode,
        wpmc: row.wpmc ?? row.itemName,
        ggxh: row.ggxh ?? row.specification,
        sl: row.sl ?? row.quantity,
        dj: row.dj ?? row.unitPrice,
        je: row.je ?? row.amount,
        slv: row.slv ?? row.taxRate,
        hsje: row.hsje ?? row.taxAmount
      }));
      ```
    - **优先策略**：步骤 1.2/1.3 应已将 SELECT 别名对齐 prop，此时直接赋值即可；仅当上游未对齐时才用 `mapListRowFields` 兜底。**禁止**臆造 `item.applicationNo` 等 Mock 字段映射。`total.value = res.total || (Array.isArray(res.data) ? res.data.length : 0) || (res.data && res.data.total) || 0`。
  - `handleQuery()`：`queryParams.pageNum = 1` 后调用 `getList()`。
  - `handleReset()`：清空 queryParams/advancedParams 后 `queryParams.pageNum = 1` 并 `getList()`。
  - `handleSizeChange(val)` / `handleCurrentChange(val)`：更新 `queryParams.pageSize`/`pageNum` 后 `getList()`。
  - `handleSelectionChange(rows)`：更新 `selectedRows`（及可选的 `selectedRow` 单选兼容变量）。
  - `handleDelete(row)`：确认后调用 `DELETE /lowCode/data/${tableName.value}/${row.id}`，**`res.code === 200` 成功后必须 `getList()` 刷新列表**。
  - `handleBatchDelete()`：批量删除，**成功后清空 `selectedRows` 并 `getList()`**。
  - `handleExport()`：发起导出。使用 `window.open(window.__HC_API_URL__(\\`/lowCode/data/\\${tableName.value}/export?ids=\\${ids}\\`), ''_blank'')`（必须通过 `__HC_API_URL__` 拼接完整 API 地址，禁止裸用 `/lowCode/data/...` 相对路径）。
  - `downloadTemplate()`：下载导入模板。使用 `window.open(window.__HC_API_URL__(\\`/lowCode/data/\\${tableName.value}/importTemplate\\`), ''_blank'')`。
  - `handleImportSubmit()` / `handleImportUpload()`：通过 FormData POST 上传到 `/lowCode/data/\\${tableName.value}/import`（需使用 request.post 自动注入 headers 和 token 鉴权）。若模板中保留 `el-upload`，其 `:action` 必须绑定 Script 中的 `importUploadUrl`，**禁止**在 template 中写 `import.meta`。
  - 列表页若有导入弹窗，还需声明：`importDialogVisible`、`importLoading`、`uploadRef`、`importFile`（或等价变量），以及 `handleImportFileChange` 等配套方法。
  - `getRoutePath(path)`：**必须实现**（见 4.2 模板），供 `dynamic-renderer` 弹窗使用，**禁止省略**。
  - `openDialog(mode, row)`：设置弹窗状态打开 **dynamic-renderer** 弹窗。具体逻辑为：`formModeVal.value = mode; formId.value = (row && row.id) ? row.id : ''''; dialogVisible.value = true;` **绝对禁止**在弹窗内编写静态 form 表单或调用 `formDialogVisible`。**Template 中 dynamic-renderer 必须 `:id="formId"`，绝对禁止 `data-id`（非 Vue prop，会导致查看/修改不回显）。**
  - `advancedParams`：**每个查询字段独立物理列名**（如 `category_id`、`shzt`），**禁止**多个 `el-select` 共用同一 `v-model`；`applyAdvancedSearch()` 须逐字段映射到 `queryParams`（如 `queryParams._shzt = advancedParams.shzt`，禁止用 `advancedParams.lc_gzjh` 兼管多字段）。
  - `handleAdd()`、`handleEdit()`、`handleView()`、`handleCopy()`、`handleViewByRow(row)` 等方法**必须**调用 `openDialog(mode, row)`，**绝对禁止** `router.push({ path: formPagePath, query: { mode, id } })` 跳离当前列表页（审批等外部流程页除外）。
  - `handleFormSuccess()`：子组件 `@success` 回调，**`dialogVisible.value = false` 后必须 `getList()`**；有指标卡/图表时同步刷新。
  - `handleDialogClose()`：**所有业务 `el-dialog` 的 `@close` 回调**，无论保存/取消/点 X/遮罩关闭，**关闭后必须 `getList()`**（及 `loadStats()`/`initChart()` 等）。
  - `handleImportSubmit()`：导入成功后**关闭导入弹窗 + `getList()`**。
- **【CRITICAL】增删改及弹窗关闭后数据刷新**：禁止仅 `ElMessage.success` 或仅 `dialogVisible = false` 不刷新；`submitForm` 修改成功后表单页须 `getDetail()`；内嵌子表增删改或子表弹窗关闭后须重载 `detailList`。
- **【列表页绝对禁止】** 保留 `generateMockData`、`allMockData`、`applyQuery`（setTimeout 本地过滤）等 Mock 逻辑，必须替换为真实 `getList()` API 调用。
- **如果属于详情页/表单页**，必须编写这几个方法：
  - `getDetail()`：发起 `GET /lowCode/data/${tableName.value}/${recordId.value}` 请求（优先通过 recordId.value 获取要查询的详情主键ID），`res.code === 200 && res.data` 时用 `Object.assign(form, res.data)` 回填至 `form`（**禁止**仅 `Object.keys(form).forEach` 且 form 键不全）；数值字段如 `wcjd` 再 `Number()` 转换。
  - `submitForm()`：**开头须判断 `if (formMode.value === ''view'') return`**；在表单校验（`formRef.value.validate()`）通过后，根据 `formMode.value` 来提交表单。新增/复制模式下调用 `request.post(\\`/lowCode/data/\\${tableName.value}\\`, form)`；修改模式下调用 `request.put(\\`/lowCode/data/\\${tableName.value}\\`, form)`。**禁止**在 URL 后拼接 `form.id` 或 `recordId`（后端 POST/PUT 均使用 `/lowCode/data/\\${tableName.value}`，主键放在请求体中）。**`res.code === 200` 成功后**：修改/查看模式调用 `getDetail()`；从列表弹窗打开时 `emit(''success'')` 由父页 `handleFormSuccess` 触发 `getList()`。

### 4.6 附件/图片/音视频上传 action [CRITICAL]
**优先**使用平台封装组件 `file-upload`/`image-upload`（自带 JWT 与 BASE_API）。若必须用原生 `el-upload`，Script **必须同时定义**：
```js
const getToken = () => { const m = document.cookie.match(/Admin-Token=([^;]+)/); return m ? decodeURIComponent(m[1]) : ((window.__HC_STORES__?.user?.token) || ''''); };
const getUploadAction = (tName) => (window.__HC_BASE_API__ || '''') + `/lowCode/file/upload/${tName}`;
const uploadHeaders = computed(() => ({ Authorization: ''Bearer '' + getToken(), Accept: ''application/json'', ''X-App-Id'': sessionStorage.getItem(''App-Id'') || ''_MAIN_'' }));
```
模板：`file-upload` 用 `:action="getUploadAction(''lc_xxx'')"`；`el-upload` 还须 `:headers="uploadHeaders"`。**禁止**省略 action/headers 或使用 `/common/upload`。

### 4.7 关联字段 RelatedField [CRITICAL]
附录 C 中 `data-lc-type="relate"` 或 `data-lc-table="sys_dept"`/`sys_user` 的字段（如主责部门、主责人、上级计划）：
- 步骤 3 模板将使用 `<RelatedField>` 组件，**由组件内部完成弹窗选择与数据加载**。
- Script **禁止**为这些字段声明 `xxxOptions` ref，**禁止**调用 `/system/categoryTree/tree` 加载选项。
- 仅系统信息只读展示（`create_by`/`dept_name`/`org_name`）才需要 `/getInfo` + `/system/user/deptTree`（见 4.5 节）。

### 4.5 默认信息区（创建者/部门/单位）填充 [CRITICAL]
物理表存 `user_id`/`dept_id`/`unit_id`，页面展示字段常为 `create_by`/`dept_name`/`org_name`（只读）：
- **新增模式**：调用 `GET /getInfo`，`form.create_by = res.user.userName`；`form.dept_name = res.user.dept?.deptName`；单位名通过 `GET /system/user/deptTree` 按 `res.user.unitId` 解析 `label`。
- **查看/编辑模式**：`getDetail` 回填后，根据 `form.dept_id`/`form.unit_id` 从 deptTree 解析 `dept_name`/`org_name`。
- **绝对禁止** `userStore.deptName`、`userStore.companyName`（Pinia userStore 无这些字段，会导致部门/单位空白）。

### 4.4 多标签页详情页：子表/时间线/图表 [CRITICAL]
扫描附录 C 中**每一个** `el-tab-pane`（平台可能注入「多标签页转换清单」），按标签补全：
- **子表标签（含 el-table + 增删改）**：
  - 声明 `itemList`、`itemTotal`、`itemLoading`、`selectedItems`、`itemDialogVisible` 等（命名与模板一致）。
  - 编写 `getItemList()`：按主表 `recordId`/`form.id` 过滤子表数据；有自定义数据服务则用 `POST /api/lc/data-service/[编码]`，否则 `GET /lowCode/data/${子表名}/list` 并传主表外键参数。
  - 编写子表 `handleAddItem`/`handleEditItem`/`handleDeleteItem`/`submitItemForm`，增删改走子表物理表通用接口，成功后 `getItemList()`。
- **审批记录/时间线标签（含 el-timeline）**：
  - 声明 `auditLogs = ref([])`（或模板实际变量名），编写 `loadAuditLogs()` 调用附录 B 对应数据服务或流程接口，**绝对禁止** `ref([{ time: ''2024-01-15'', ... }])` 硬编码 Mock。
- **Tab 内图表**：声明 `activeTab = ref(''basic'')`（与模板一致），在 `watch(activeTab)` 切换到图表所在 name 后 `nextTick` 再 `initXxxChart()`。
- `onMounted` 中：主表 `getDetail()` 后，按需 `getItemList()`、`loadAuditLogs()`；若默认标签含图表则初始化图表。

- **共有方法**：
  - `onMounted()` 生命周期钩子：
    - 对于列表页：调用 `getList()` 进行初始数据加载。
    - 对于表单详情页：如果检测到 `recordId.value` 存在值，或者 `formMode.value` 为 `update`/`view`/`copy`，则调用 `getDetail()` 获取回显数据。

## 5. 输出契约（唯一）
**只输出以下内容，不要任何额外文字：**
```vue
<script setup>
// 完整基础逻辑代码
</script>
```

---

## 附录 A：详情页路由清单
`{target_node_detail_templates}`

## 附录 B：数据服务 JSON 配置
`{generated_json_config}`

## 附录 C：现有 Vue 源文件
———————{target_template} 页面 VUE 文件代码开始—————————
{target_template_html}
———————{target_template} 页面 VUE 文件代码结束—————————

## 附录 D：步骤 1.1 字段映射分析报告（CRITICAL - 物理列名权威来源）
[请在此处粘贴阶段1.1生成的分析与映射结果]

**字段命名优先级**：附录 D 映射表中的「映射物理列名」 > 附录 C 原始模板中的 v-model/prop。若附录 C 仍使用 Mock 英文字段名（如 `application_title`、`purchase_type`），必须按附录 D 替换为物理下划线列名（如 `cgsq_bt`、`category_id`）。

**列表数据服务字段对齐强制要求**：
- 读取附录 D「2.2 列表数据服务 SELECT 别名与表格 prop 对照表」及附录 B 数据服务 JSON 的 `resParamsJson`/`customSql` SELECT 别名。
- 附录 C 中每个 `el-table-column prop`（含子表标签内表格）须能在接口返回字段中找到同名项或其小驼峰形式；否则编写 `mapListRowFields` 并在赋值时使用。
- **禁止**接口字段与 prop 不一致时直接 `dataList.value = rows`（会导致表格空白）。
- 若附录 C 含多个 `el-tab-pane`，必须为**每个标签页**生成对应数据逻辑，禁止只实现第一个标签页。
- **变量唯一性**：交付前搜索 Script，确保每个 `const xxx = ref(` 变量名只出现一次。

**开始生成 Vue 脚本基础逻辑：**
' WHERE `id` = 320000000000000003;

-- 步骤2.2 | ID: 318622790901174272 | 步骤2.2_页面静态数据转动态_script
UPDATE `ai_prompt` SET `title` = '步骤2.2_页面静态数据转动态_script', `content` = '# 任务：补全高级逻辑与 ECharts 渲染，输出完整 Vue 3 Script Setup (步骤 2.2)

## 【本步骤最高优先级自检（先读此处再开始生成代码）】
> 每生成一个方法/变量前，先对照以下 5 条，违反任何一条立即停止并修正后再继续。

1. **变量唯一性**：合并 Base Script 前全文搜索，同名 `const xxx = ref(...)` 只能声明一次，Base Script 已有的不重新声明。
2. **categoryType 字面量**：每个 `el-select`/`el-radio`/`el-checkbox`/`el-tree` 的 categoryType 必须是字面量字符串（如 `''lc_gzjh_jhlx''`），**权威来源：附录 D categoryType 映射表**，禁止模板字符串拼接、禁止 `params: { type: ''...'' }`。
3. **多 Tab 全量**：附录 C 含几个 `el-tab-pane` 就必须补全几个数据加载方法（`getItemList`、`loadAuditLogs`、`initXxxChart` 等），禁止硬编码 Mock 数组。
4. **RelatedField 排除**：`data-lc-type="relate"` 或 `data-lc-table="sys_dept/sys_user"` 的字段不需要加载 Options，步骤 3 会替换为 RelatedField 组件。
5. **数据服务解析**：调用 `/api/lc/data-service/` 时，列表赋值必须用 `Array.isArray(res.data) ? res.data : (res.rows || ...)`，总条数用 `res.total || ...`。
6. **页面类型三分法**：经典列表页禁止 `defineProps`/`recordId`/`getDetail`/`watch(recordId)`；独立详情/弹窗子页必须 `recordId.value` 请求详情；**主从布局页**必须 `getDetail(id)`+`submitForm`，禁止 `defineProps`/`recordId`。
7. **onMounted 安全**：只 `await` 已声明的 load 函数；部门树用 `getDeptTree()` 写 `deptTree`，禁止调用未定义的 `loadDeptTreeOptions()`。
8. **form 模型保真 [CRITICAL]**：合并 Base Script 时**禁止覆盖** `form reactive` 的字段键名；若 Base Script 的 form 键与附录 C `v-model="form.xxx"` 不一致，按模板修正为独立物理列名，**禁止**全写成表名（如多个 `lc_gzjh: ''''`）。
9. **查看只读保真 [CRITICAL]**：合并后**禁止删除或覆盖** Base Script 的 `formMode` computed；`submitForm` 在 `formMode === ''view''` 时须直接 return；步骤 3 模板须保留 `:disabled="formMode === ''view''"` 与 `v-if="formMode !== ''view''"`。

## 0. 你的角色与交付物
- 角色：前端全栈开发与图表可视化专家。
- 交付物：**仅一个完整的 `<script setup> ... </script>` 代码块**（用 ```vue 围栏）。
- **你必须以上游生成的 `Base Script` 为基础进行功能合并与补充，禁止丢弃已实现的基础 CRUD 逻辑。**
- **不输出任何分析、解释、Markdown 说明**。

## 1. 补全开发任务自检清单
- [ ] **form 键与模板一一对应 [CRITICAL]**：合并后 `Object.keys(form)` 须覆盖附录 C 全部 `form.xxx` 绑定字段；`getDetail` 使用 `Object.assign(form, res.data)` 回填，禁止 form 仅含表名键导致查看/修改不回显。
- [ ] **查看只读 [CRITICAL]**：保留 `formMode` computed 且正确映射 `view`；`submitForm`/`handleSubmit` 在查看模式禁止提交；步骤 3 每个 `form.xxx` 控件须有 `:disabled="formMode === ''view''"`。
- [ ] **默认信息区填充 [CRITICAL]**：含 `create_by`/`dept_name`/`org_name` 等只读展示字段时，新增模式用 `/getInfo` + `/system/user/deptTree` 填充；查看/编辑在 `getDetail` 后按 `dept_id`/`unit_id` 解析名称；禁止 `userStore.deptName`；**禁止**把 `create_by`/`dept_name` 等误写成 `form.lc_gzjh`。
- [ ] **多标签页全量补全 [CRITICAL]**：若附录 C 含 `<el-tabs>`，必须扫描**每一个** `el-tab-pane`（参考平台注入的「多标签页转换清单」）：子表标签补全 `getItemList` 及增删改；时间线标签补全 `loadAuditLogs` 等接口加载（**禁止**硬编码 Mock 数组）；图表标签在 `watch(activeTab)` + `nextTick` 后初始化。**禁止只补全第一个标签页。**
- [ ] **变量唯一声明 [CRITICAL]**：合并 Base Script 时，**禁止重复声明** Base Script 中已有的 `const xxx = ref(...)`（如 `zzbmOptions`、`categoryGzjhOptions` 只能声明一次）；若 Base Script 已声明变量，步骤 2.2 仅补充 load 方法或在已有变量上赋值，**不得再次 `const` 同名变量**。
- [ ] **关联字段 RelatedField [CRITICAL]**：`data-lc-type="relate"` 或 `data-lc-table="sys_dept"`/`sys_user` 的字段（主责部门、主责人、上级计划等）在模板中使用 `<RelatedField>`，**禁止**为其声明 `xxxOptions` 或调用 `/system/categoryTree/tree`；RelatedField 自行处理弹窗选择。仅系统信息只读区（`create_by`/`dept_name`/`org_name`）才用 `/getInfo` + `/system/user/deptTree`。
- [ ] **getUploadAction + uploadHeaders [CRITICAL]**：含 `file-upload` 或原生 `el-upload` 时，Script 必须定义 `getUploadAction`（含 `window.__HC_BASE_API__` 前缀）及 `uploadHeaders`（Bearer Token）；原生 `el-upload` 模板须 `:headers="uploadHeaders"`。
- [ ] **advancedParams 唯一绑定 [CRITICAL]**：高级查询每个字段独立物理列名 `v-model`（如 `advancedParams.shzt`），`applyAdvancedSearch` 逐字段写入 `queryParams`，禁止多控件共用同一 `advancedParams.xxx`。
- [ ] **引用库扩展**：若需要图表渲染，引入 `* as echarts from ''echarts''`。若需要生命周期钩子，引入 `onUnmounted`、`nextTick` 等（从 ''vue''）。
- [ ] **字典/分类选项定义与加载**：
  - 为所有分类树和字典下拉定义 `xxxOptions` ref 变量（命名必须是物理字段小驼峰 + Options，如 `category_id` 对应 `categoryIdOptions`）。
  - 编写异步加载方法 `loadXxxOptions`，调用标准分类树接口 `/system/categoryTree/tree`。
  - **【CRITICAL】categoryType 取值规则（唯一合法格式：`表名_物理列名`）**：
    - **权威来源优先级**：附录 D「categoryType 映射表」> 附录 D 字段映射表中的「映射物理列名」+ 所属物理表 > **禁止**直接使用附录 C 中 `data-lc-category-type` 的 Mock 字面量。
    - 附录 C 中 `data-lc-category-type="purchase_type"`、`"urgency_level"` 等**不含下划线物理列名**的值一律视为 Mock，**必须忽略**，改为 `{所属物理表}_{v-model绑定的物理列名}`，例如：`queryParams.category_id` → `lc_cgsqd_category_id`，`queryParams.jxjb` → `lc_cgsqd_jxjb`。
    - 每个 `el-tree` / `el-select` / `el-radio-group` / `el-checkbox-group` 必须**单独计算** categoryType，禁止复用其它控件的 categoryType。
    - categoryType 必须是**纯字符串字面量**（如 `''lc_cgsqd_jxjb''`），**绝对禁止** `${tableName.value}_purchase_type`、`purchase_type`、`urgency_level` 等 Mock 写法。
  - 分类树加载成功后必须使用 `res.code === 200` 校验（**禁止** `res.code === 0`），赋值 `treeData.value = res.data || []`。
  - **【扫描范围 - CRITICAL】** 必须扫描附录 C 中**所有位置**的 `el-select`、`el-radio-group`、`el-checkbox-group`、`el-tree`、`el-tree-select`，包括：查询区（`queryParams`）、高级查询抽屉（`advancedParams`）、工具栏、表格行内、批量操作弹窗等，**不论是否在 `el-form` 内**，每个都必须编写对应的 `loadXxxOptions()` 或 `loadCategoryTree()` 并在 `onMounted` 中调用。
  - **【关联字段排除】** `data-lc-type="relate"` 或 `data-lc-table="sys_dept"`/`sys_user` 的字段**不属于**上述扫描范围，即使附录 C 原 Mock 模板用了 `el-select` 也**禁止**为其加载 categoryTree Options（步骤 3 会替换为 RelatedField）。
  - **【接口参数红线】** 调用 `/system/categoryTree/tree` 时，参数键名**必须且只能**是 `categoryType`：`request.get(''/system/categoryTree/tree'', { params: { categoryType: ''lc_cgsqd_jxjb'' } })`。**绝对禁止** `params: { type: ''purchase_type'' }`、`dictType` 等错误写法。
  - Options 变量名必须与附录 C 模板中 `v-for="item in xxxOptions"` 保持一致；若模板用 `jxjbOptions` 则 Script 也声明 `jxjbOptions`，禁止自造 `urgencyOptions` 等 Mock 名导致模板找不到变量。
  - 左侧树 `handleTreeNodeClick` 筛选时，必须将节点的 **`data.id`**（非 `data.name`）写入 `queryParams` 对应外键物理列。
  - 异步加载后，映射 options 数据时需注意：
    - 统一使用 **`item.name`** 作为前端展示的文本属性。
    - 选项的 `id` 属性（即传给后端的绑定 value）一律且只能绑定通用树节点的唯一主键 **`item.id`**（数字 ID），绝对不要使用或绑定任何 `node_value` 属性。
  - 在 `onMounted` 中按序 `await` 触发这些加载逻辑。
  - 对于部门树，调用 `GET /system/user/deptTree`，将结果赋给 `deptTree`（或 `deptTreeOptions`），**禁止**只写入 `__lcDeptTreeCache` 而不绑定模板变量；**禁止**在 `onMounted` 调用未定义的 `loadDeptTreeOptions()`（若需封装则必须先 `const loadDeptTreeOptions = async () => { await getDeptTree(); }`）；接口返回节点展示字段为 **`label`**（非 `name`/`deptName`），`el-tree-select` 使用 `:props="{ label: ''label'', value: ''id'', children: ''children'' }"`。
- [ ] **自定义数据服务获取**：
  - 针对附录 B 中的每个服务（`api_chart_xxx`、`api_stats_xxx` 等），声明 reactive/ref 变量（如 `const statsData = ref({ val: 0 })`）。
  - 编写异步请求方法，调用 `/api/lc/data-service/服务编码` 接口并将结果赋给对应变量。
  - 在 `onMounted` 中执行调用。
- [ ] **ECharts 图表渲染逻辑**：
  - 检测静态页面中的图表容器，声明 ref 变量绑定（如 `const salesChartRef = ref(null)`）。
  - 编写图表渲染初始化方法，如 `initChart()`，在 `nextTick` 或数据加载完成后执行 `echarts.init()`。**若图表处于隐藏容器（如未激活的 Tab、弹窗或抽屉）中，必须确保在图表所在容器可见（例如监听到 Tab 切换或弹窗打开事件）并且在 \\`nextTick\\` 之后才初始化 echarts 实例，防止因容器宽度高度为 0 导致渲染畸变。**
  - 使用 `watch` 监听图表数据源的变化，数据改变时执行 `chart.setOption()` 重绘。
  - 增加 `window.addEventListener(''resize'')` 自适应防抖重绘，并在 `onUnmounted` 中注销监听和销毁 `chart.dispose()`。

## 2. 输入参数
| 占位符 | 含义 | 来源 |
|--------|------|------|
| `{generated_base_script}` | 步骤 2.1 生成的 Vue 基础脚本 | 附录 A (核心合并基础) |
| `{generated_json_config}` | 步骤 1.3 生成的数据服务 JSON | 附录 B (数据来源对齐) |
| `{target_template_html}` | 静态 Vue 源文件完整内容 | 附录 C (图表容器和事件检测) |
| `[此处粘贴阶段1.1生成的分析与映射结果]` | 步骤 1.1 字段映射分析报告 | 附录 D（物理列名与 categoryType 权威来源） |

## 3. 合并与补全规范
- 请将 `Base Script` (附录 A) 的内容原封不动保留，仅在适当的位置插入高级属性、方法和生命周期逻辑。
- 确保没有漏定义变量，且所有方法的命名、入参与 `Base Script` 及 `HTML 模板` 完全一致。
- **合并去重**：交付前全文搜索每个 `const xxx = ref(`，同名变量不得出现两次；Base Script 已有的 ref/函数优先保留，步骤 2.2 只做增量补全。

## 4. 输出契约（唯一）
**只输出以下格式的内容，不要任何额外文字：**
```vue
<script setup>
// 补全高级逻辑后的完整 Vue 3 Script Setup 代码
</script>
```

---

## 附录 A：上游生成的 Vue 基础脚本
`{generated_base_script}`

## 附录 B：数据服务 JSON 配置
`{generated_json_config}`

## 附录 C：静态 Vue 源文件
```
———————静态 VUE 文件代码开始—————————
{target_template_html}
———————静态 VUE 文件代码结束—————————
```

## 附录 D：步骤 1.1 字段映射分析报告（CRITICAL）
[请在此处粘贴阶段1.1生成的分析与映射结果]

**选项/树加载强制要求**：扫描附录 C 中所有 `data-lc-type="options"`、`el-select`、`el-radio-group`、`el-checkbox-group`、`data-lc-type="tree"`、`el-tree-select` 区块（含查询区/抽屉/非 form 区域），按附录 D 的物理列名：
- 为每个选项字段声明 `{字段小驼峰}Options` ref，编写 `load{字段小驼峰}Options()` 调用 `GET /system/categoryTree/tree`，`categoryType` **必须**使用附录 D「categoryType 映射表」中的 `表名_物理列名`，**禁止**使用附录 C 的 Mock `data-lc-category-type`（如 `purchase_type`）；
- 请求参数键名必须是 `categoryType`，禁止 `type`；
- 在 `onMounted` 中 `await` 调用所有 load 方法；
- 选项 value 一律绑定 `item.id`，label 绑定 `item.name`；
- 列表页表格中展示分类/字典 ID 列时，必须提供 `getDictLabel(options, value)` 工具函数，模板中用 `getDictLabel(xxxOptions, row.xxx)` 显示名称。

**列表数据服务解析强制要求**（若 Base Script 使用 POST `/api/lc/data-service/`）：
- 自定义数据服务返回的列表数组通常在 `res.data`（可能直接是数组），必须写：`const rows = Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || [])`
- 总条数：`total.value = res.total || (Array.isArray(res.data) ? res.data.length : 0) || (res.data && res.data.total) || 0`
- **【CRITICAL】查询参数必须使用物理下划线列名**：`getList` 的请求体/params 键名必须与 `queryParams`/`advancedParams` 的物理字段一致（如 `cgsq_bt`、`category_id`、`jxjb`），**绝对禁止** `applicationTitle`、`purchaseType`、`urgencyLevel` 等 Mock 驼峰名。
- **【CRITICAL】列表字段对齐与 mapListRowFields**：
  - 对比附录 C 的 `el-table-column prop` 与附录 B 数据服务 SELECT 别名/`resParamsJson`，逐列检查是否一致（下划线 prop 与其小驼峰别名互认，如 `cgsq_bt` ↔ `cgsqBt`）。
  - 若完全一致：`dataList.value = rows`。
  - 若不一致（典型错误：接口 `itemCode`/`itemName`/`specification` vs 表格 `title`/`wpmc`/`ggxh`）：**必须**定义 `mapListRowFields` 并按附录 D「2.2 对照表」映射，使用 `dataList.value = mapListRowFields(rows)`；源码中必须出现 `mapListRowFields` 或 `rows.map` 字面量。
  - **绝对禁止**写 `title: item.applicationNo`、`cgsq_bt: item.applicationTitle` 等臆造映射；字段不匹配时须用 `mapListRowFields` 或修正 SQL 别名，禁止直接 `dataList.value = rows` 导致表格空白。
  - 若 Base Script 已含 `mapListRowFields`，合并时**必须保留**不得删除。
- `getList` 成功后必须整体替换 `dataList.value = ...`（新数组），禁止只改数组元素不触发响应式。

**页面类型三分法（合并 Base Script 前必判定）**：
- **经典列表页**（`getList` + 分页 + 弹窗 `dynamic-renderer`）：合并后**不得**出现 `defineProps`、`getDetail`、`watch(recordId)`；保留 `formId`/`openDialog`/`handleFormSuccess`。
- **主从布局页**（左 `el-table`/`el-tree` 选中 + 右内嵌 `form.xxx`，无弹窗表单）：**必须**保留/补全 `getDetail(id)` + `submitForm()` + `getList()`；**禁止**注入 `defineProps`/`recordId`/`watch(recordId)`；选中行主键用 `row.id`/`selectedRow.id` 传参。
- **独立详情/表单页**（弹窗子页或纯表单路由页）：必须 `defineProps` + `recordId` computed + `watch(recordId)`；`getDetail` URL 使用 `recordId.value`。

**列表页/详情页边界强制要求**（经典列表 vs 独立详情，主从布局见上）：
- **经典列表页**（含 `getList` + `el-pagination` + 弹窗表单）：合并后**不得**出现 `defineProps`、`getDetail`、`watch(recordId)`；仅保留 `formId`/`openDialog`/`handleFormSuccess` 供弹窗使用。
- **独立详情/表单页**：必须保留 `defineProps` + `recordId` computed + `watch(recordId)`；`getDetail` URL 使用 `recordId.value`；若有 `xxxId = ref(null)` 须在 `watch`/`onMounted` 同步后再 `getDetail()`。

**弹窗导航强制要求**：
- **必须保留并导出** Base Script 中的 `getRoutePath(path)` 函数（模板中 `dynamic-renderer` 的 `:path="getRoutePath(formPagePath)"` 依赖它；缺失会导致添加/修改/查看/复制按钮点击报错无效）：
  ```js
  function getRoutePath(path) {
    const appId = sessionStorage.getItem(''App-Id'');
    return appId ? `/app/${appId}${path}` : path;
  }
  ```
- `handleAdd`/`handleEdit`/`handleView`/`handleCopy`/`handleViewByRow` 必须调用 `openDialog(mode, row)`，**绝对禁止** `router.push({ path: formPagePath, ... })` 离开列表页（审批等外部流程页除外）。
- 必须声明 `formId`、`handleFormSuccess`、`handleDialogClose`、`dialogVisible`、`formModeVal`；`formPagePath` 必须是带真实路由的 `ref`。

**增删改及弹窗关闭后数据刷新强制要求**（合并 Base Script 时不得删除或弱化）：
- `handleDelete`/`handleBatchDelete` 成功后：`getList()`。
- `handleFormSuccess`：`dialogVisible = false` + `getList()`。
- `handleDialogClose`：绑定所有业务 `el-dialog` 的 `@close`，**关闭时无论是否保存均 `getList()`**。
- `handleImportSubmit` 成功：关弹窗 + `getList()`。
- `submitForm` 成功：表单页 `getDetail()`；列表弹窗子页 `emit(''success'')`。
- 含子表/内嵌表格：子表增删改或子表弹窗关闭后重载 `detailList`/`itemList`/`subTableData`。
- 含多标签页：切换到含图表的 tab 时 `nextTick` 后初始化/resize 图表；`recordId` 变化时重载各标签数据。
- 含时间线/审批记录：`loadAuditLogs()` 等从接口赋值，禁止 `auditLogs = ref([{ time: ''2024-xx-xx'', ...}])` 静态 Mock。
- 含指标卡/ECharts：`getList()` 后同步调用对应刷新方法。
- **禁止**仅提示成功或仅关弹窗不刷新数据。

**多标签页合并检查**（交付前必做）：
1. 数一下附录 C 中 `el-tab-pane` 数量，确认 Script 中为每个标签都有数据变量 + 加载方法。
2. 搜索源码中是否仍存在 `ref([{` 形式的 Mock 数组（时间线、子表、图表数据），有则替换为接口加载。
3. 搜索每个 `const xxx = ref(`，确认无重复变量名（重复会导致 Vite 编译报错 `Identifier ''xxx'' has already been declared`）。

**关联字段与 Options 加载边界**：
- **需要** categoryTree Options 的：`data-lc-type="tree"`/`options` 及普通 `el-select`/`el-radio`/`el-checkbox`（非 relate、非 sys_dept/sys_user）。
- **不需要** Options 的：`data-lc-type="relate"`、`data-lc-table="sys_dept"`/`sys_user` 字段 → 模板用 RelatedField，Script 不声明 xxxOptions。
- 部门树 `/system/user/deptTree` 仅用于：系统信息只读展示解析、或 el-tree-select/el-cascader 绑定部门（非 RelatedField 场景）。

**开始进行脚本高级逻辑的合并与补全：**
' WHERE `id` = 318622790901174272;

-- 步骤3 | ID: 154 | 步骤3_页面静态数据转动态_生成vue
UPDATE `ai_prompt` SET `title` = '步骤3_页面静态数据转动态_生成vue', `content` = '# 任务：重写 Vue 页面 HTML 模板，实现动态数据绑定 (步骤 3)

## 【本步骤最高优先级自检（先读此处再开始生成代码）】
> 生成 Template 前，先对照以下 5 条，违反任何一条立即停止并修正后再继续。

1. **物理列名**：所有 `v-model`、`prop`、`el-table-column prop` 必须使用物理下划线列名（权威来源：附录 C 字段映射表），禁止 Mock 名（如 `applicationTitle`、`purchaseType`）。
2. **布局零改动**：原始 HTML 的 DOM 层级、根容器 class、子区域 class **完全保留**，禁止将 `div` 布局替换为 `el-container/el-aside/el-main`。
3. **弹窗使用 dynamic-renderer**：`el-dialog` 内只放 `<dynamic-renderer>`，禁止在弹窗内保留静态 `el-form`；所有弹窗必须绑定 `@close="handleDialogClose"`。
4. **多 Tab 完整输出**：`el-tab-pane` 数量与附录 B 原始模板一致，禁止只输出第一个标签页。
5. **禁止 import.meta**：模板属性绑定中禁止出现 `import.meta.env`，上传 `:action` 必须绑定 Script 中的 `getUploadAction` 函数或 `importUploadUrl` 变量。
6. **弹窗主键**：`dynamic-renderer` 必须 `:id="formId"`，绝对禁止 `data-id`（非 Vue prop，查看/修改不回显）。
7. **高级查询**：`advancedParams` 每字段唯一 `v-model`，禁止两个 `el-select` 绑定同一物理列名。
8. **表单唯一绑定**：同一 `el-form` 内每个 `el-form-item` 的 `v-model` 必须与其 `prop`/label 对应独立物理列名，**禁止**「计划名称」与「优先级」均绑 `form.category_id`、或「主责部门」与「审核状态」均绑 `form.shzt`（会导致页面卡死）。
9. **查看只读 [CRITICAL]**：详情/表单页所有 `v-model="form.xxx"` 的 `el-input`/`el-select`/`el-tree-select`/`el-date-picker`/`el-slider`/`file-upload`/`el-upload` 必须加 `:disabled="formMode === ''view''"`；提交/保存/删除/新增类按钮必须 `v-if="formMode !== ''view''"`（**仅 form 区域**，列表 `queryParams` 禁止绑定）。

## 0. 你的角色与交付物
- 角色：前端开发专家。
- 交付物：**仅一个完整的 `<template> ... </template>` 代码块**（用 ```vue 围栏）。
- **绝对禁止输出任何 `<script>` 或者是 `<style>` 标签，也不要输出任何解释、分析、Markdown 说明。**

## 1. 成功标准（交付前自检）
- [ ] 所有静态 Mock 数据（数字、文本、卡片、表格行、选项、ECharts 图表绑定的容器等）已替换为 ref 变量或表达式绑定。
- [ ] 所有表单和查询区的 `prop`、`v-model`、表格 `el-table-column prop` 以及树联动筛选全部使用**下划线物理列名**（以附录 C 映射表为准；若附录 B 仍为 Mock 名则必须按附录 C 替换，如 `cgsq_bt`、`category_id`，禁止 `application_no` 等 Mock 名）。
- [ ] 列表页的查询表单、工具栏、表格等控件**禁止**绑定 `:disabled="formMode === ''view''"` 或 `v-if="formMode !== ''view''"`（`formMode` 仅用于表单页/弹窗内控件）。
- [ ] **【CRITICAL】详情 form 查看只读**：含 `v-model="form.xxx"` 的每个输入控件必须 `:disabled="formMode === ''view''"`；`handleSubmit`/`handleSaveDraft`/子表增删改按钮必须 `v-if="formMode !== ''view''"`；遗漏会导致点击查看仍可编辑。
- [ ] **物理边界标记完整性**：必须 100% 完整保留静态 HTML 模板中原有的 `<!-- LC_DYNAMIC_START: ... -->` 与 `<!-- LC_DYNAMIC_END -->` 注释以及所有的 `data-lc-*` 自定义属性，绝对禁止删除或修改。
- [ ] **弹窗关闭刷新**：所有 `el-dialog` 绑定 `@close="handleDialogClose"`（附录 A 已定义），与 `handleFormSuccess` 配合保证关窗后列表重载。
- [ ] **【红线：禁止 template 中使用 import.meta】** 模板属性绑定表达式中绝对禁止出现 `import.meta`（如 `:action="\\`${import.meta.env.VITE_APP_BASE_API}/...\\`"` 会导致 Vite 编译失败）。`el-upload` 的 `:action` 必须绑定上游 Script 中的 `importUploadUrl` 变量。
- [ ] **多标签页完整性**：`el-tab-pane` 数量与附录 B 原始模板一致，每个标签内 Mock 已替换为 Script 变量绑定，禁止只输出第一个标签页。
- [ ] **关联字段 RelatedField**：`data-lc-type="relate"` 或 `data-lc-table="sys_dept"`/`sys_user` 的字段必须使用 `<RelatedField>`，**禁止**用 `el-select` + `v-for="item in xxxOptions"` 替代。
- [ ] **上传组件 action + headers**：`file-upload` 用 `:action="getUploadAction(''物理表名'')"`；原生 `el-upload`（含附件上传）还须 `:headers="uploadHeaders"`，且附录 A 已定义 `getUploadAction`/`uploadHeaders`。
- [ ] **dynamic-renderer 主键**：弹窗内必须 `:id="formId"`，禁止 `data-id`、禁止 `:id="currentId"` 等与 Script 不一致的变量名（须与 `openDialog` 设置的 `formId` 一致）。
- [ ] **高级查询 v-model**：高级查询抽屉内每个 `el-select`/`el-input` 的 `v-model` 绑定独立物理列名（如 `advancedParams.shzt`、`advancedParams.category_id`），禁止重复绑定。

## 2. 输入参数 (由平台注入)
| 占位符 | 含义 |
|--------|------|
| `{generated_script_setup}` | 步骤 2.2 生成的完整 Script Setup 代码（附录 A） |
| `{target_template_html}` | 原始静态 Vue 页面源码（附录 B，布局/CSS 类名/列 prop 的权威来源） |
| `[此处粘贴阶段1.1生成的分析与映射结果]` | 步骤 1.1 字段映射分析报告（附录 C，**v-model/prop 物理列名权威来源**） |

**读取优先级**：先阅读附录 A 确定所有 ref/函数名；再阅读附录 C 确定物理列名；最后对照附录 B 保留 DOM 层级、CSS 类名与布局结构，仅替换数据绑定与选项渲染。

**【布局结构保留 - CRITICAL】**
- 必须 100% 保留原始 HTML 的 DOM 层级结构、根容器 class（如 `purchase-apply-container`）、子区域 class（如 `left-tree-panel`、`right-content-panel`、`tree-header`、`query-form`、`action-btn-area` 等）。
- **绝对禁止**将原有 `div` 布局替换为 `el-container` / `el-aside` / `el-main` 结构，否则 CSS 样式将失效导致布局错乱。
- 列表页的查询表单、工具栏、表格等控件**禁止**绑定 `:disabled="formMode === ''view''"` 或 `v-if="formMode !== ''view''"`（`formMode` 仅用于表单页/弹窗内表单控件）。

## 3. UI 模板转换核心规范

### 3.1 弹窗使用 `<dynamic-renderer>` 重构 [CRITICAL]
- 弹窗内只能放置包裹着 `<dynamic-renderer>` 的容器，**绝对禁止**在弹窗内保留 `<el-form>` 静态表单、**绝对禁止**使用 `<iframe>`。
- 弹窗的 Footer 中不要放置确定/取消等保存按钮（这些按钮由 dynamic-renderer 加载的内容页自行提供）。
- `:mode` 必须绑定 `formModeVal`（非路由计算属性 `formMode`）。
- 弹窗重构模板：
```html
<el-dialog v-model="dialogVisible" width="90%" top="5vh" destroy-on-close @close="handleDialogClose">
  <div class="iframe-container">
    <dynamic-renderer
      v-if="dialogVisible"
      :path="getRoutePath(formPagePath)"
      :mode="formModeVal"
      :id="formId"
      @success="handleFormSuccess"
    />
  </div>
</el-dialog>
```
- **【CRITICAL】弹窗关闭刷新**：所有业务 `el-dialog`（含表单弹窗、导入弹窗、子表选择弹窗）必须绑定 `@close="handleDialogClose"`（或等价方法），由附录 A Script 在关闭时调用 `getList()` 刷新列表。

### 3.2 表单/表格/查询条件的物理列名映射
- **表单项 (el-form-item & v-model)**：
  ```html
  <el-form-item label="客户名称" prop="customer_name">
    <el-input v-model="form.customer_name" :disabled="formMode === ''view''" />
  </el-form-item>
  ```
- **下拉选择 (el-option)**：`:value` 统一且必须绑定 `item.id`，`:label` 绑定 `item.name`，`:key` 绑定 `item.id`。*(注：在步骤 2.2 生成的 JS 脚本中，已将选项列表的 `id` 属性统一且只能映射为通用树节点的数字 `id`，因此在 HTML 模板层统一且必须绑定 `item.id` 即可，防后端报类型错误)*。
  ```html
  <el-select v-model="form.category_id" :disabled="formMode === ''view''">
    <el-option v-for="item in categoryIdOptions" :key="item.id" :label="item.name" :value="item.id" />
  </el-select>
  ```
- **树形联动过滤查询 (el-tree)**：
  在左侧树形筛选等数据区域，统一且必须绑定 `:data="categoryTreeData"` 并确保 `@node-click="handleTreeNodeClick"` 传递节点的物理主键以刷新 `queryParams` 外键字段，实现与异步 JS 的完美对齐。
  **必须**添加 `:props="{ label: ''name'', children: ''children'' }"`（通用分类树节点展示字段为 `name`，非默认 `label`）。
- **表格数据列 (el-table-column)**：`prop` 必须使用物理下划线字段名。分类/字典外键列（如 `category_id`、`jxjb`、`shzt`）必须用 `getDictLabel` 显示名称，禁止直接展示数字 ID：
  ```html
  <el-table-column prop="category_id" label="采购类型">
    <template #default="{ row }">{{ getDictLabel(categoryIdOptions, row.category_id) }}</template>
  </el-table-column>
  ```
- **部门树绑定 props**：`/system/user/deptTree` 返回 TreeSelect 结构，必须显式映射 `{ value: ''id'', label: ''label'', children: ''children'' }`；`el-option` 展示用 `item.label`。
- **分类树 el-tree-select 绑定 props**：必须显式映射 `{ value: ''id'', label: ''name'', children: ''children'' }`（禁止省略 props，否则下拉空白）。

### 3.3 ECharts 容器
- 必须确保 ECharts 的 `div` 容器具有确定的 `id` 或使用 `ref`，宽度 100%，高度符合原样式，其 Mock 渲染逻辑由脚本实现。

### 3.4 缺失物理表时的警告提示
- 如果 1.1 的分析中标识了某些 Mock 区块缺少真实的物理表，替换该区块的 HTML 内容为：
  ```html
  <div style="color: #f56c6c; padding: 24px; text-align: center; border: 1px dashed #f56c6c; border-radius: 4px; background-color: #fef0f0;">
    【系统提示：相关的表 [表名] 不存在，请及时建表后再进行转换】
  </div>
  ```

### 3.5 附件/图片/音视频上传组件绑定 [CRITICAL]
- **优先**使用平台封装 `file-upload`/`image-upload`（自带鉴权）。组件标签统一 kebab-case，禁止 PascalCase。
- 所有上传组件 **必须**绑定 `:action="getUploadAction(''物理表名'')"`，物理表名取自 `data-lc-table` 或附录 C。
- 若保留原生 `el-upload`（非导入场景），**必须**同时 `:headers="uploadHeaders"`，否则上传 401。
- **绝对禁止**省略 action/headers（默认 `/common/upload` 会导致 406/401）。
- 附录 A Script **必须**定义 `getUploadAction`（含 `window.__HC_BASE_API__`）及 `uploadHeaders`。
- 正确示例：
  ```html
  <file-upload v-model="form.fj" :action="getUploadAction(''lc_gzjh'')" :disabled="formMode === ''view''" />
  <image-upload v-model="form.tp" :action="getUploadAction(''lc_gzjh'')" :disabled="formMode === ''view''" />
  ```

### 3.5.2 关联字段 RelatedField 组件绑定 [CRITICAL]
- 关联选择控件统一使用 `<RelatedField>`，属性与平台 SFC 生成器一致：
  - `v-model` 绑定物理列名（如 `form.user_id`）
  - `table-name`：关联物理表名（用户/部门优先 `sys_user`/`sys_dept`）
  - `column-name`：当前物理列名
  - `dialog-type`：`select`（下拉）或 `table`（弹窗表格），默认 `select`
  - `show-type`：`dialog-type="select"` 时为 `title`，否则为 `table`
  - `placeholder`：从 `data-lc-desc` 生成，如 `placeholder="请选择负责人"`
  - `:disabled="formMode === ''view''"`
- 正确示例：
  ```html
  <RelatedField v-model="form.user_id" table-name="sys_user" column-name="user_id" dialog-type="select" show-type="title" placeholder="请选择负责人" :disabled="formMode === ''view''" />
  ```

### 3.5.1 列表导入上传组件绑定 [CRITICAL]
- `el-upload` 的 `:action` **必须**绑定附录 A Script 中预定义的 `importUploadUrl` 变量。
- **绝对禁止**在 template 属性绑定中直接使用 `import.meta.env`（Vue 模板表达式不是 ES Module，Vite 编译会报错）。
- 正确示例：
  ```html
  <el-upload :action="importUploadUrl" :auto-upload="false" ... />
  ```
- 错误示例（禁止生成）：
  ```html
  <el-upload :action="`${import.meta.env.VITE_APP_BASE_API}/lowCode/data/lc_xxx/import`" ... />
  <el-upload :action="import.meta.env.VITE_APP_BASE_API + ''/lowCode/data/lc_xxx/import''" ... />
  ```
- 若附录 A 未声明 `importUploadUrl`，说明该页面无导入功能，可保留相对路径 `:action="''/lowCode/data/lc_xxx/import''"` 或删除导入区块，**仍禁止**在 template 中写 `import.meta`。

### 3.6 保留低代码数据边界预标记 [CRITICAL]
- 静态 Vue 源文件中的所有 `<!-- LC_DYNAMIC_START: ... -->` 和 `<!-- LC_DYNAMIC_END -->` 注释，以及所有 DOM 元素上的 `data-lc-*` 属性（如 `data-lc-type`, `data-lc-table` 等），是低代码平台识别和绑定数据的唯一依据。
- 在重写 HTML 模板时，**必须 100% 完整保留这些注释和 data-lc-* 属性**，绝对禁止以任何形式删除或修改它们！

### 3.7 多标签页（el-tabs）转换规范 [CRITICAL]
若附录 B 含 `<el-tabs>`，必须**逐页**转换（平台可能注入「多标签页转换清单」）：
- **数量一致**：输出的 `el-tab-pane` 数量、`name`、`label` 与原始模板一致，禁止合并、删除或只保留第一个标签。
- **基本信息标签**：`el-form` 字段 `v-model` 绑定 `form.xxx`，`:disabled="formMode === ''view''"`。
- **子表标签（如计划事项）**：`el-table :data="itemList"`（或 Script 实际变量名），工具栏按钮绑定 `handleAddItem` 等；子表弹窗 `el-dialog` 绑定 `@close` 并在关闭后刷新子表；分页绑定子表分页方法。
- **审批记录/时间线标签**：`el-timeline` 使用 `v-for="(activity, index) in auditLogs"`（变量名与 Script 一致），`timestamp`/`type` 等绑定接口字段，**禁止**硬编码 timeline-item 列表。
- **Tab 内 ECharts**：容器用 `ref="xxxChartRef"`，可加 `v-if="activeTab === ''audit''"` 确保可见后再渲染；`v-model="activeTab"` 与 Script 一致。
- 保留各标签页内的 `LC_DYNAMIC_START/END` 与 `data-lc-*` 标记。

### 3.8 工作台双栏联动页 (master_detail) 规范 [CRITICAL]
- **查看与修改切换**：在右侧表单的 `<lc-form>` 组件下方，如果处于查看模式（`activeMode === ''view''`），必须提供一个额外的 **“修改” (Modify)** 按钮，以便用户可以点击并切换到编辑状态：
  ```html
  <div v-if="activeMode === ''view''" class="form-actions" style="margin-top: 20px; display: flex; justify-content: flex-end;">
    <el-button type="primary" icon="Edit" @click="handleEdit({ id: activeId })">修改</el-button>
  </div>
  ```
- **高度与滚动条样式红线**：为了让页面在后台系统 Tabs 中完美滚动，并显示底部的保存/取消按钮：
  - 最外层容器的高度的 `height` 必须定义为 `calc(100vh - 84px)`，绝对禁止使用 `100vh` 或 `100%`，否则会导致底部被截断或无法滚动。
  - 必须通过 Vue Scoped 深度选择器强制设定页签面板的高度为 `100%`：
    ```css
    .left-tabs :deep(.el-tab-pane),
    .right-tabs :deep(.el-tab-pane) {
      height: 100%;
    }
    ```
  - 必须移除左右分栏容器（`.left-panel` / `.right-panel`）上的 `overflow-y: auto;` 以避免出现双重滚动条，滚动仅留给最内层的 `.tab-content`。

## 4. 输出契约（唯一）
**只输出以下格式的内容，不要任何多余文字：**
```vue
<template>
  <!-- 你的完整动态化后的 HTML 模板 -->
</template>
```

---

## 附录 A：上游 Script Setup 代码 (强对齐依据)
```javascript
{generated_script_setup}
```

## 附录 B：原有静态 Vue 页面源码（布局/列名/CSS 类名权威来源）
———————{target_template} 页面 VUE 文件代码开始—————————
{target_template_html}
———————{target_template} 页面 VUE 文件代码结束—————————

## 附录 C：步骤 1.1 字段映射分析报告（CRITICAL - v-model/prop 权威来源）
[请在此处粘贴阶段1.1生成的分析与映射结果]

**模板绑定强制要求**：
- 所有 `v-model`、`prop`、`el-table-column prop` 必须使用附录 C 映射表中的物理下划线列名，禁止保留 Mock 名；
- 所有 `el-select`/`el-radio`/`el-checkbox` 的选项必须使用 `v-for="item in xxxOptions"` 动态渲染（`:key="item.id"` `:label="item.name"` `:value="item.id"`），**绝对禁止**保留静态 `<el-option label="..." value="..."/>` 或静态 `<el-radio label="...">`；`xxxOptions` 变量名必须与附录 A Script 中声明的 ref **完全一致**；
- **`data-lc-type="relate"` 或关联 sys_dept/sys_user 的字段**：必须使用 `<RelatedField>`（见 3.5.2 节），**禁止**写成 `el-select` + `xxxOptions`；
- `dynamic-renderer` 的 `:path` 必须使用 `getRoutePath(formPagePath)`；`:id` 必须绑定 `formId`（**禁止 `data-id`**）；`:mode` 绑定 `formModeVal`；附录 A Script **必须**已定义 `getRoutePath`/`openDialog`/`formId`；
- 高级查询区：每个控件 `v-model` 使用独立 `advancedParams.{物理列名}`，交付前检查无重复绑定；
- 列表页按钮（添加/修改/查看/复制）在 Script 中应绑定 `openDialog`，禁止绑定 `router.push` 跳转表单页；
- 列表页 `el-table` 的 `:data` 必须绑定 `dataList`（禁止 Mock 静态数组）；分页 `@size-change`/`@current-change` 必须绑定 Script 中的 `handleSizeChange`/`handleCurrentChange`（或等价的 `getList` 刷新方法）；
- `el-tree` 的 `:data` 必须绑定 Script 中的动态树变量，并保留 `:props="{ label: ''name'', children: ''children'' }"`；
- 导入弹窗中的 `el-upload` 必须 `:action="importUploadUrl"`，**绝对禁止**在 template 中使用 `import.meta`。
- 导入弹窗的 `el-dialog` 必须 `@close="handleDialogClose"`（或导入专用关闭方法内调用 `getList()`）。
- 附录 A Script 必须已定义 `handleDialogClose`；若缺失则视为不合格输出。
- 多标签页：`el-tab-pane` 数量须与附录 B 一致；子表 `:data` 绑定 Script 子表变量；时间线 `v-for` 绑定接口加载的列表变量。

**开始重写 `<template>` 模板：**
' WHERE `id` = 154;
