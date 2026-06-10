-- 一键转换 Agent 专用提示词 INSERT（布局驱动 + sfc-generator 组件注入）
-- category = agent_conversion | ID 段 320000000000000010～017

-- 一键转换Agent_步骤1.2_编写SQL | ID: 320000000000000013
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (320000000000000013, '一键转换Agent_步骤1.2_编写SQL', 'agent_conversion', '0', '一键转换专用：SQL设计与Dry-run', '# 【一键转换 Agent 专用】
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

**开始设计业务 SQL 语句：**', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `category` = VALUES(`category`),
  `output_type` = VALUES(`output_type`),
  `description` = VALUES(`description`),
  `content` = VALUES(`content`),
  `status` = VALUES(`status`),
  `del_flag` = VALUES(`del_flag`),
  `prompt_mode` = VALUES(`prompt_mode`);
