-- ID: 320000000000000001 | Title: 步骤1.1_页面静态转动态_分析
UPDATE `ai_prompt` SET `content` = '```text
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
- **绝对禁止**使用与 prop 无关的语义化英文名（如 prop=`title` 却写 `AS itemCode`，prop=`wpmc` 却写 `AS itemName`，prop=`ggxh` 却写 `AS specification`），否则 Vue 静态校验将报「表格列与数据服务返回字段不匹配（缺少 mapListRowFields 或 rows.map 转换）」。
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
| 含子表/内嵌表格 | 子表增删改或子表弹窗关闭 | 重新加载 `detailList` 等子表数据 |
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
', `description` = '分析静态页面与物理表结构，生成字段映射分析报告', `title` = '步骤1.1_页面静态转动态_分析' WHERE `id` = 320000000000000001;
