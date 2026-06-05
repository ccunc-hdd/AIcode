-- ID: 320000000000000001 | Title: 页面静态转动态_分析
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (320000000000000001, '页面静态转动态_分析', 'general', '0', '分析静态页面与物理表结构，生成字段映射分析报告', '```text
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

### 2.1 扫描静态页面数据区域
仔细扫描 `{target_template_html}`，找出所有展现数据、接受数据输入或拥有交互的区块，例如：
1. **指标卡/统计块**：展示的 Mock 数字、文本、小图标。
2. **列表/表格**：列名、每行中展现的数据字段。
3. **图表 (ECharts)**：统计维度 (X 轴) 与测量值 (Y 轴/数值)。
4. **表单输入域**：输入框、单选/复选、下拉选择等字段。
5. **树形组件/左侧分类树**：作为联动过滤的层级节点数据。

### 2.2 物理表与物理列对齐 (CRITICAL)
- 找出上述数据区块对应的**真实物理表名**和**真实物理列名**（必须来源于附录 B，严禁凭空想象任何表名与列名）。
- **概念语义映射原则（表名白名单）**：静态 Vue 页面中可能会包含硬编码的 Mock 表名（如 `lc_cg`, `lc_cglx`, `lc_sssb` 等）。**绝对禁止**直接在分析和 SQL 中使用这些 Mock 表名，除非它们也存在于附录 B 中！你必须根据业务含义，将页面的各个概念板块语义映射到附录 B 中真实存在的物理表。例如，将“场馆类型”映射到“项目类型 [lc_xmlx]”，将“场馆”映射到“项目建设 [lc_xmjs]”，将“设施设备”映射到“阶段进展 [lc_jdgz]”等。
- **字段存在性核对原则（对齐附录 B）**：对于扫描出的每一个 Mock 变量（如 `row.creator`）：
  - 检查附录 B 中是否存在同义的物理列名（通常是下划线命名，如 `create_by`）。
  - **如果找不到对应物理列**：必须在映射表的【备注/校验状态】中明确标记为：`✖ 物理字段不存在 (后续在 SQL 中将用 NULL 填充或直接丢弃列，绝对禁止凭空捏造物理列)`。
- **表单与查询区联动字段**：如果表单中有个 Mock 属性为 `form.type`，对应真实的分类外键列是 `category_id`，必须在分析中映射为 `form.category_id` -> `category_id`。
- **关联关系核对**：如果要关联其他表（如用户表 `sys_user`），检查关联的外键列是否存在于主表的物理字段明细中。如果附录 B 中找不到外键关联列，**禁止在后续设计该联合服务**，必须在分析中指出。

### 2.3 决定数据服务接口类型
根据以下规则，将各个页面区块的数据加载设计为“通用 CRUD”或“自定义 SQL 服务”：
- **单表无关联常规列表/查询/分页**：统一使用通用列表接口（`GET /lowCode/data/${tableName}/list`），通过 `request` 直接调用，**无需设计自定义数据服务**。
- **多表联合/复杂跨表列表/查询/分页**：必须通过编写并调用自定义数据服务接口实现（如 `api_get_combined_xxx`），**绝对不要使用通用列表接口**。
- **表单初始化/查看/修改详情回显**：统一使用通用详情接口（`GET /lowCode/data/${tableName}/${id}`），通过 `request` 直接调用，**绝对禁止使用自定义服务**。
- **ECharts 统计图表/指标卡**：通常需要聚合统计（如 `GROUP BY`, `COUNT`, `SUM`），必须设计为自定义服务，命名如 `api_chart_xxx` 或 `api_stats_xxx`。
- **树形/下拉选项数据**：如果有分类树或常量选择，强制调用系统统一分类接口 `/system/categoryTree/tree`。并在分析报告的映射表中，明确备注其关联的物理列名（如 `category_id` 或 `jxjb`）。后续代码生成中，选项 options 的 value 属性一律绑定通用树节点的 `id`（数字 ID），绝对不需要绑定或引入 any `node_value`。**绝对禁止设计任何自定义 SQL 服务，也绝对禁止调用 `/system/dict/data/type/{type}` 等字典接口。**
- **数据写入、操作及导入导出操作（新增、修改表单提交、删除、数据导入导出等）**：一律直接由平台的内置通用接口和通用功能直接处理，**绝对禁止为其设计任何自定义 SQL 服务**（例如：新增/修改提交、批量删除、数据导入 `api_import_xxx` 等，均无需设计自定义服务，应在方案规划清单中标记是否需要自定义服务为“否”）。自定义 SQL 服务仅允许用于**只读的多表联合列表查询、图表统计、指标卡计算等复杂查询场景**。

## 3. 输出结构 (必须且只能遵循以下格式)
请以 `<analysis>` 围栏输出，不要输出 any JSON、Vue 代码或其它 Markdown 解释。

```text
<analysis>
## 1. 页面数据区块与 Mock 扫描
- [区块名称/描述] (数据类型: 指标卡/表格/图表/表单/下拉/树)：当前 Mock 变量名与静态内容。
- [例如：销售额趋势图表] (ECharts)：Mock X轴为月份，Y轴为金额。

## 2. 字段属性与物理列名映射表
| 页面区块/变量路径 | Mock 字段 | 映射物理列名 | 所属物理表 | 备注/校验状态 |
| :--- | :--- | :--- | :--- | :--- |
| 查询条件：`queryParams.name` | `name` | `customer_name` | `lc_customer` | ✓ 字段存在 |
| 表单字段：`form.category` | `category` | `category_id` | `lc_customer` | ✓ 分类外键存在 |
| 列表列：`row.user` | `user` | `nick_name` | `sys_user` | ✓ 通过 u.nick_name 关联展现 |

## 3. 关联关系与外键闭环校验
- [物理表A] -> [物理表B]：关联外键列是否存在？外键列名是否在附录 B 中真实存在？
  - 例如：`lc_customer.create_by` 关联 `sys_user.id` ✓ 外键及主键皆存在。
  - 例如：`lc_order` 与 `lc_item` 关联，ON 条件使用 `lc_item.order_id` -> 检查附录 B `lc_item` 中是否有 `order_id` 字段。若无，请标记 [红线拦截]，并说明必须通过前端做分段加载。

## 4. 接口方案规划清单
| 数据区域描述 | 加载接口方案 | 是否需要自定义服务 | 服务编码设计 (api_xxx_随机数) |
| :--- | :--- | :--- | :--- |
| 客户表格列表 | 通用接口 `GET /lowCode/data/lc_customer/list` | 否 | — |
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
- 业务�### 3.5 绝对零物理字段与物理表捏造防幻觉红线（最高优先级红线）
- **绝对物理表白名单原则**：你在 SQL 中作为物理表使用的每一个表名（如 `FROM lc_xxx`），**必须且只能**存在于附录 B 的业务表名清单中！静态 Vue 页面中可能包含硬编码的 Mock 表名（如 `lc_cg`, `lc_cglx`），如果它们不在附录 B 中，你**绝对禁止**在 SQL 中查询它们。你必须使用步骤 1.1 语义映射出来的真实物理表名（如 `lc_xmjs`, `lc_xmlx`, `lc_jdgz` 等）！
- **物理列白名单原则**：你在 SQL 中作为物理列使用的每一个字段（如 `t.column_name`），**必须且只能**存在于附录 B 的物理列明细表中。
- **严禁根据 Mock 属性猜测物理字段**：如果前端页面中展示了某项数据（如 `row.creator` 或 `row.phone`），但你在附录 B 对应的表字段明细中**找不到**对应的下划线物理列，你**绝对不能**在 SQL 中编写 `t.creator` 或 `t.phone` 等臆造字段！
- **对于物理缺失字段的替代方案**：如果前端有数据请求，但物理表结构中确实没有提供该列：
  - **在 SELECT 中**：你可以直接在 SQL 中选择 `NULL AS creator` 或 `'''' AS phone`，或者**直接在 SELECT 中删掉这列**，绝对允许前端展示为空，也坚决不允许在 SQL 中编造字段。
  - **在 WHERE/ON/GROUP BY/ORDER BY 中**：如果过滤条件对应的字段在物理表中不存在，**必须彻底删掉该过滤条件**，绝对禁止将其写入 SQL 语句中，否则会导致数据库直接报错崩溃！
  - **字段大小写规范**：表中的物理列名均为**下划线命名**（如 `create_time`）。任何在 SQL 物理字段位置出现驼峰拼写字段名（如 `WHERE t.createTime = ...`）的行为，或者将别名写到了 WHERE 中的行为，均属严重违规！页面 VUE 文件代码开始—————————
{target_template_html}
———————{target_template} 页面 VUE 文件代码结束—————————
```

**开始进行数据分析与字段映射：**
```
', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `description` = VALUES(`description`),
  `content` = VALUES(`content`),
  `status` = VALUES(`status`),
  `del_flag` = VALUES(`del_flag`),
  `prompt_mode` = VALUES(`prompt_mode`);

-- ID: 320000000000000002 | Title: 页面静态转动态_编写SQL
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (320000000000000002, '页面静态转动态_编写SQL', 'general', '0', '根据字段映射分析结果，编写业务数据库SQL语句', '# 任务：根据字段映射分析结果，编写业务数据库 SQL 语句 (步骤 1.2)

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
- [ ] 所有的 SQL 输出字段别名使用**小驼峰（camelCase）**。
- [ ] SQL 中 SELECT、WHERE、ON、GROUP BY 所使用的所有列名，必须在步骤 1.1 的映射表以及附录 B 中明确定义。严禁臆造不存在的字段。

## 3. SQL 编写硬性红线

### 3.1 敏感词屏蔽（红线一）
**绝对禁止**在 SQL 中（包括注释）出现以下 11 个独立单词（不区分大小写）：
`delete`, `drop`, `alter`, `truncate`, `create`, `rollback`, `rename`, `comment`, `grant`, `revoke`, `commit`。
- *例*：物理字段为 `delete_time`，别名改写为 `AS delTime` 或 `AS delDate`，绝对不允许直接出现 `delete` 单词作为物理列或别名的一部分写入 SQL。

### 3.2 表别名与 Ambiguous 防御（红线二）
- 多表联合查询**仅允许 `LEFT JOIN`**，绝对禁止 `INNER JOIN` / `RIGHT JOIN`。
- 所有查询列（SELECT 内）和过滤条件（WHERE/ON 内）**必须带表别名前缀**（例如 `t.id`, `u.user_name`），严禁裸写字段名以防止数据库抛出 Ambiguous Column 报错。
- `WHERE` 条件中引用的所有别名表，必须在 `FROM` 或 `LEFT JOIN` 中已声明。

### 3.3 过滤条件与参数绑定规范（红线三）
- WHERE 过滤字段物理列名必须 100% 对齐，且参数占位符必须命名正确。
- 日期/数字过滤推荐模板：
  - 精确：`( :paramName IS NULL OR :paramName = '''' OR t.field = :paramName )`
  - 模糊：`( :paramName IS NULL OR :paramName = '''' OR t.field LIKE CONCAT(''%'', :paramName, ''%'') )`
- **禁止使用 CAST 函数**：直接使用 `t.col = :paramName` 即可，不需要做 `CAST(:paramName AS ...)` 转换。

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
  - 物理删除或逻辑删除数据（`DELETE ...` 或单个 `UPDATE del_flag = ''''1''''`）
  - 数据导入操作（`api_import_xxx` 或 `INSERT` 循环插入）
  - 数据导出操作（`api_export_xxx` 或 `SELECT` 全量导出）
- 这些常规操作一律直接使用低代码平台内置的通用 CRUD 接口和导入导出功能处理，绝对不需要也不能设计自定义 SQL。自定义 SQL 只允许用于**只读的多表联合列表查询、图表统计、指标卡计算等复杂查询场景**。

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
', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `description` = VALUES(`description`),
  `content` = VALUES(`content`),
  `status` = VALUES(`status`),
  `del_flag` = VALUES(`del_flag`),
  `prompt_mode` = VALUES(`prompt_mode`);

-- ID: 114 | Title: 页面静态数据转动态_生成json
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (114, '页面静态数据转动态_生成json', 'general', '0', '根据SQL设计结果，生成数据服务JSON配置', '# 任务：根据 SQL 设计结果，生成低代码数据服务 JSON 数组配置 (步骤 1.3)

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
- [ ] SQL 中冒号入参占位符 (如 `:customerId`) 必须与 `reqParamsJson` 中的入参键名完全一致，区分大小写。
- [ ] SELECT 输出列别名使用小驼峰 (如 `AS customerName`)，必须与 `resParamsJson` 中的字段完全一致。
- [ ] SQL 语句中的换行、引号转义（例如在 `LIKE CONCAT(''%'', :title, ''%'')` 中的单双引号）必须完全符合 JSON 字符串的要求。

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
', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `description` = VALUES(`description`),
  `content` = VALUES(`content`),
  `status` = VALUES(`status`),
  `del_flag` = VALUES(`del_flag`),
  `prompt_mode` = VALUES(`prompt_mode`);

-- ID: 320000000000000003 | Title: 页面静态转动态_生成Vue基础脚本
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (320000000000000003, '页面静态转动态_生成Vue基础脚本', 'general', '0', '生成Vue 3 Script Setup基础逻辑与标准CRUD代码', '# 任务：生成 Vue 3 Script Setup 基础逻辑与标准 CRUD 代码 (步骤 2.1)

## 0. 你的角色与交付物
- 角色：前端全栈逻辑架构师。
- 交付物：**仅一个完整的 `<script setup> ... </script>` 代码块**（用 ```vue 围栏）。
- **绝对禁止输出任何 ECharts 图表初始化、选项加载（如 categoryTree/tree、deptTree 等异步下拉框加载逻辑）和自定义数据服务调用方法。这些将在下一步（步骤 2.2）中补全。**
- **不输出任何分析、解释、Markdown 说明**。

## 1. 成功标准（代码生成前自检）
- [ ] 代码可直接放入 Vue SFC 运行，定义了所有基础变量与 CRUD 方法，无 mock 字段残留。
- [ ] 包含标准组件/API 的引入：`ref`, `reactive`, `computed`, `watch`, `onMounted`, `getCurrentInstance` (从 ''vue'')，`useRoute`, `useRouter` (从 ''vue-router'')，`request` (从 ''@/utils/request'')，`ElMessage`, `ElMessageBox` (从 ''element-plus'')。
- [ ] 表单 `form`、查询 `queryParams`、所有的 `v-model` 必须全部且 100% 使用**物理下划线列名**，无 mock 残留。
- [ ] 弹窗跳转统一走 `formPagePath`，符合“专属路由优先 + 通用兜底”。
- [ ] 统一使用 `formMode` 作为计算属性，并将传入的模式（edit/add/view/copy）映射为统一标准。

## 2. 输入参数
| 占位符 | 含义 | 来源 |
|--------|------|------|
| `{target_node_detail_templates}` | 详情页路由清单（可能为空） | 附录 A |
| `{generated_json_config}` | 步骤 1.3 的数据服务 JSON | 附录 B |
| 上轮上下文 | 静态 Vue 源码 + 表结构 | 已在对话历史 |

## 3. 基础逻辑框架（请按如下模版生成，不要遗漏）

### 3.1 引入与定义
```js
import { ref, reactive, computed, watch, onMounted, getCurrentInstance } from ''vue'';
import { useRoute, useRouter } from ''vue-router'';
import { ElMessage, ElMessageBox } from ''element-plus'';
import request from ''@/utils/request'';

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const loading = ref(false);
const total = ref(0);
const dataList = ref([]);

// 弹窗与表单状态定义
const dialogVisible = ref(false);
const formModeVal = ref(''view''); // 内部控制变量
const formId = ref('''');
const formPagePath = ref('''');
const formRef = ref(null);

const tableName = ref(''lc_xxx''); // 替换为主业务表名
const form = reactive({
  id: undefined,
  // 按照物理字段初始化属性，值全部设为空字符串或 null
});

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  // 按照物理字段定义查询参数
});

const rules = reactive({
  // 基础校验规则
});
```

### 3.2 Props & Route 双兼容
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
```

### 3.3 标准 CRUD 方法（getList / getDetail / submitForm / handleDelete 等）
请参照低代码规范编写这几个核心方法：
- `getList()`：发起 `GET /lowCode/data/${tableName.value}/list` 请求。
- `getDetail()`：发起 `GET /lowCode/data/${tableName.value}/${id}` 请求，回填至 `form`。
- `submitForm()`：根据 `formMode.value` 进行通用新增（`post`）或修改（`put`）。
- `handleDelete(row)`：根据主键删除数据。
- `handleBatchDelete()`：批量删除。
- `handleExport()` 和 `handleImportUpload()`：按照匿名 GET 和 FormData POST 模板实现。
- `getRoutePath(path)`：路由拼接前缀逻辑。
- `openDialog(mode, row)`：设置弹窗状态打开表单弹窗。具体逻辑为：`formModeVal.value = mode; formId.value = (row && row.id) ? row.id : ''''; dialogVisible.value = true;` 绝对不要使用 router.push 离开当前页面。
- `handleFormSuccess()`：子组件保存成功后的回调。

## 4. 输出契约（唯一）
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

**开始生成 Vue 脚本基础逻辑：**
', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `description` = VALUES(`description`),
  `content` = VALUES(`content`),
  `status` = VALUES(`status`),
  `del_flag` = VALUES(`del_flag`),
  `prompt_mode` = VALUES(`prompt_mode`);

-- ID: 318622790901174272 | Title: 页面静态数据转动态_script
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (318622790901174272, '页面静态数据转动态_script', 'general', '0', '补全高级逻辑与ECharts渲染，输出完整Vue 3 Script Setup', '# 任务：补全高级逻辑与 ECharts 渲染，输出完整 Vue 3 Script Setup (步骤 2.2)

## 0. 你的角色与交付物
- 角色：前端全栈开发与图表可视化专家。
- 交付物：**仅一个完整的 `<script setup> ... </script>` 代码块**（用 ```vue 围栏）。
- **你必须以上游生成的 `Base Script` 为基础进行功能合并与补充，禁止丢弃已实现的基础 CRUD 逻辑。**
- **不输出任何分析、解释、Markdown 说明**。

## 1. 补全开发任务自检清单
- [ ] **引用库扩展**：若需要图表渲染，引入 `* as echarts from ''echarts''`。若需要生命周期钩子，引入 `onUnmounted` 等（从 ''vue''）。
- [ ] **字典/分类选项定义与加载**：
  - 为所有分类树和字典下拉定义 `xxxOptions` ref 变量（命名必须是物理字段小驼峰 + Options，如 `category_id` 对应 `categoryIdOptions`）。
  - 编写异步加载方法 `loadXxxOptions`，调用标准分类树接口 `/system/categoryTree/tree`（参数为 ``categoryType: `${tableName.value}_物理列名```）。
  - 在 `onMounted` 中按序 `await` 触发这些加载逻辑。
  - 对于部门树，调用 `/system/user/deptTree`。
- [ ] **自定义数据服务获取**：
  - 针对附录 B 中的每个服务（`api_chart_xxx`、`api_stats_xxx` 等），声明 reactive/ref 变量（如 `const statsData = ref({ val: 0 })`）。
  - 编写异步请求方法，调用 `/api/lc/data-service/服务编码` 接口并将结果赋给对应变量。
  - 在 `onMounted` 中执行调用。
- [ ] **ECharts 图表渲染逻辑**：
  - 检测静态页面中的图表容器，声明 ref 变量绑定（如 `const salesChartRef = ref(null)`）。
  - 编写图表渲染初始化方法，如 `initChart()`，在 `nextTick` 或数据加载完成后执行 `echarts.init()`。
  - 使用 `watch` 监听图表数据源的变化，数据改变时执行 `chart.setOption()` 重绘。
  - 增加 `window.addEventListener(''resize'')` 自适应防抖重绘，并在 `onUnmounted` 中注销监听和销毁 `chart.dispose()`。

## 2. 输入参数
| 占位符 | 含义 | 来源 |
|--------|------|------|
| `{generated_base_script}` | 步骤 2.1 生成的 Vue 基础脚本 | 附录 A (核心合并基础) |
| `{generated_json_config}` | 步骤 1.3 生成的数据服务 JSON | 附录 B (数据来源对齐) |
| `{target_template_html}` | 静态 Vue 源文件完整内容 | 附录 C (图表容器和事件检测) |

## 3. 合并与补全规范
- 请将 `Base Script` (附录 A) 的内容原封不动保留，仅在适当的位置插入高级属性、方法和生命周期逻辑。
- 确保没有漏定义变量，且所有方法的命名、入参与 `Base Script` 及 `HTML 模板` 完全一致。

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

**开始进行脚本高级逻辑的合并与补全：**
', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `description` = VALUES(`description`),
  `content` = VALUES(`content`),
  `status` = VALUES(`status`),
  `del_flag` = VALUES(`del_flag`),
  `prompt_mode` = VALUES(`prompt_mode`);

-- ID: 154 | Title: 页面静态数据转动态_生成vue
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (154, '页面静态数据转动态_生成vue', 'general', '0', '重写Vue页面HTML模板，实现动态数据绑定', '# 任务：重写 Vue 页面 HTML 模板，实现动态数据绑定 (步骤 3)

## 0. 你的角色与交付物
- 角色：前端开发专家。
- 交付物：**仅一个完整的 `<template> ... </template>` 代码块**（用 ```vue 围栏）。
- **绝对禁止输出任何 `<script>` 或者是 `<style>` 标签，也不要输出任何解释、分析、Markdown 说明。**

## 1. 成功标准（交付前自检）
- [ ] 所有静态 Mock 数据（数字、文本、卡片、表格行、选项、ECharts 图表绑定的容器等）已替换为 ref 变量或表达式绑定。
- [ ] 所有表单和查询区的 `prop`、`v-model`、表格 `el-table-column prop` 以及树联动筛选全部使用**下划线物理列名**。
- [ ] 日期/时间格式全部使用大写的 **`YYYY`** 与 **`DD`**，如 `YYYY-MM-DD HH:mm:ss`，禁止使用小写的 `yyyy` 或 `dd`。
- [ ] view 模式置灰：所有输入控件（`el-input`, `el-select`, `el-tree-select`, `el-radio-group`, `el-date-picker` 等）都必须添加 `:disabled="formMode === ''view''"` 绑定。
- [ ] 按钮显隐控制：提交、新增、保存、删除等操作类按钮添加 `v-if="formMode !== ''view''"`。关闭、导出、打印按钮不隐藏。
- [ ] 弹窗重构：所有原有弹窗的 `el-dialog` 中的内容（如 `<iframe>` 等）统一替换为 `<dynamic-renderer>`。
- [ ] **物理边界标记完整性**：必须 100% 完整保留静态 HTML 模板中原有的 `<!-- LC_DYNAMIC_START: ... -->` 与 `<!-- LC_DYNAMIC_END -->` 注释以及所有的 `data-lc-*` 自定义属性，绝对禁止删除或修改。

## 2. 输入参数 (由平台注入)
| 占位符 | 含义 |
|--------|------|
| `{generated_script_setup}` | 步骤 2.2 生成的完整 Script Setup 代码（附录 A） |
| 上轮上下文 | 静态 Vue 源码与表结构 |

**读取优先级**：先阅读附录 A 确定所有 ref/函数名，再参考静态 HTML，保留原有 CSS 类名和页面布局结构，仅替换数据展示与交互。

## 3. UI 模板转换核心规范

### 3.1 弹窗使用 `<dynamic-renderer>` 重构 [CRITICAL]
- 弹窗内只能放置包裹着 `<dynamic-renderer>` 的容器，**绝对禁止使用 `<iframe>`**。
- 弹窗的 Footer 中不要放置确定/取消等保存按钮（这些按钮由 dynamic-renderer 加载的内容页自行提供）。
- 弹窗重构模板：
```html
<el-dialog v-model="dialogVisible" width="80%" top="5vh" destroy-on-close>
  <div class="iframe-container">
    <dynamic-renderer
      v-if="dialogVisible"
      :path="getRoutePath(formPagePath)"
      :mode="formMode"
      :id="formId"
      @success="handleFormSuccess"
    />
  </div>
</el-dialog>
```

### 3.2 表单/表格/查询条件的物理列名映射
- **表单项 (el-form-item & v-model)**：
  ```html
  <el-form-item label="客户名称" prop="customer_name">
    <el-input v-model="form.customer_name" :disabled="formMode === ''view''" />
  </el-form-item>
  ```
- **下拉选择 (el-option)**：`:value` 必须绑定物理主键 `item.id`，`:label` 绑定 `item.name`。
  ```html
  <el-select v-model="form.category_id" :disabled="formMode === ''view''">
    <el-option v-for="item in categoryIdOptions" :key="item.id" :label="item.name" :value="item.id" />
  </el-select>
  ```
- **表格数据列 (el-table-column)**：`prop` 必须使用物理下划线字段名。
  ```html
  <el-table-column prop="customer_name" label="客户名称" />
  ```
- **部门树绑定 props**：必须显式映射 `{ value: ''id'', label: ''deptName'', children: ''children'' }`。

### 3.3 ECharts 容器
- 必须确保 ECharts 的 `div` 容器具有确定的 `id` 或使用 `ref`，宽度 100%，高度符合原样式，其 Mock 渲染逻辑由脚本实现。

### 3.4 缺失物理表时的警告提示
- 如果 1.1 的分析中标识了某些 Mock 区块缺少真实的物理表，替换该区块的 HTML 内容为：
  ```html
  <div style="color: #f56c6c; padding: 24px; text-align: center; border: 1px dashed #f56c6c; border-radius: 4px; background-color: #fef0f0;">
    【系统提示：相关的表 [表名] 不存在，请及时建表后再进行转换】
  </div>
  ```

### 3.5 保留低代码数据边界预标记 [CRITICAL]
- 静态 Vue 源文件中的所有 `<!-- LC_DYNAMIC_START: ... -->` 和 `<!-- LC_DYNAMIC_END -->` 注释，以及所有 DOM 元素上的 `data-lc-*` 属性（如 `data-lc-type`, `data-lc-table` 等），是低代码平台识别和绑定数据的唯一依据。
- 在重写 HTML 模板时，**必须 100% 完整保留这些注释和 data-lc-* 属性**，绝对禁止以任何形式删除或修改它们！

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

**开始重写 `<template>` 模板：**
', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `description` = VALUES(`description`),
  `content` = VALUES(`content`),
  `status` = VALUES(`status`),
  `del_flag` = VALUES(`del_flag`),
  `prompt_mode` = VALUES(`prompt_mode`);
