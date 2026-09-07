## 二、核心元数据表说明

IDE 低代码开发过程中，所有表、字段、字典信息均来自以下元数据表，**必须从这些表中查询确认，严禁臆测**。

**模块分类**：该系统的模块分为两类：
1. **系统管理类模块**：如用户管理、部门管理、角色管理、角色权限、数据字典等；
2. **业务模块**：用户根据核心业务子系统的业务场景和需求添加的模块。

**业务模块基础字段**：每个业务模块数据表都有以下基础字段：

| 字段 | 说明 |
| :--- | :--- |
| `id` | 主键 |
| `user_id` | 创建者 id |
| `dept_id` | 创建者所在部门 id |
| `unit_id` | 创建者所在单位 id |
| `create_time` | 创建时间 |
| `update_time` | 修改时间 |
| `audit_status` | 数据审核状态 |
| `del_flag` | 逻辑删除标识 |

| 表名 | 名称 | 关键字段 | 用途 |
| :--- | :--- | :--- | :--- |
| `sys_lc_model_table` | 模块管理表 | `id`、`table_name`（物理表名）、`module_name`（业务模块名）、`table_comment`（表说明）、`table_category`（system/business）、`del_flag` | 查询确认各模块对应的数据表名 |
| `sys_lc_model_column` | 字段管理表 | `id`、`table_id`、`column_name`（物理字段名）、`column_comment`（字段说明）、`column_type`、`component_type`、`is_list`、`is_query`、`relate`（关联表名）、`relate_type`、`option_type`、`is_tree`、`tab_display`、`sort_order`、`del_flag` | 查询确认各数据表的字段及字段说明 |
| `sys_category_tree` | 分类树（数据字典）表 | `id`、`node_name`、`category_type`、`parent_id`、`order_num` 等 | 查询确认选择类字段的数据字典选项 |
| `sys_lc_page_source` | 页面源码表 | `id`、`page_code`、`page_name`、`model_id`、`vue_source`、`is_customized`、`status` | 查询确认页面 ID、页面前端文件源码 |
| `sys_lc_data_service` | **数据服务接口表** | 见 2.1 字段说明 | 数据服务接口的注册与配置 |
| `sys_lc_data_relation` | 数据关联中间表 | `main_table`、`main_id`、`field_name`、`relate_table`、`relate_id`、`sort_order` | 记录多表关联关系（如主表关联子表记录） |

### 2.1 数据服务接口表（`sys_lc_data_service`）字段说明

本表存储数据服务接口的完整配置，每条数据服务接口对应一条记录。核心字段如下（不同版本可能存在新旧两套列命名，以实际数据库为准）：

| 文档化字段 | 主要物理字段 | 说明 |
| :--- | :--- | :--- |
| 数据服务接口名称 | `name`（新结构 `service_name`） | 接口的中文名称 |
| 服务编码 | `code`（新结构 `service_code`） | 接口唯一编码，用于前端 API 路径 |
| 服务类型 | `type`（新结构 `service_type`） | `1`：基于模型配置；`2`：自定义 SQL；查询类/数据处理类见服务编码后缀 |
| SQL 语句 | `custom_sql`（新结构 `sql_text`） | 接口执行的完整 SQL（type=2 时必填） |
| 请求参数定义 | `req_params_json`（新结构 `param_config`） | JSON 数组，声明入参名称、类型、是否必填、说明 |
| 响应参数定义 | `res_params_json`（新结构 `result_config`） | JSON 数组，声明出参，缺省可留空自动映射 |
| 功能说明 | `remark` | 接口功能的一句话说明 |
| 功能需求说明 | `requirement_desc` | 接口的详细需求分析说明（需求分析、相关模块、相关字段、关联条件等分析结论建议统一记录于此，保持开发过程可追溯） |
| 关联页面 | `page_id` | 接口所属页面 ID（对应 `sys_lc_page_source.id`） |
| 关联模型 | `model_id` | 接口关联的低代码模型表 ID（type=1 时必填） |
| 状态 | `status` | `0` 正常，`1` 停用 |

### 2.1.1 数据关联中间表（`sys_lc_data_relation`）——相关字段的唯一存储位置

**核心机制**：页面/模块中的「相关字段」（`component_type` 为 `input-relate`、`relate-user`、`relate-list` 等的字段）**所有关联关系都只保存在本中间表**，主表物理字段**恒为 NULL、不存任何值**。任何涉及相关字段的查询/绑定/解绑都必须以本表为准，**严禁**假设关联值存在主表字段中。

**表结构（建表 DDL，字段语义与读写约定如下）**：

```sql
CREATE TABLE `sys_lc_data_relation` (
  `id` bigint NOT NULL COMMENT '主键',
  `main_table` varchar(64) NOT NULL COMMENT '主表物理表名',
  `main_id` bigint NOT NULL COMMENT '主表数据ID',
  `field_name` varchar(64) NOT NULL COMMENT '主表中的字段名（相关字段名）',
  `relate_table` varchar(64) NOT NULL COMMENT '关联的子表物理表名',
  `relate_id` bigint NOT NULL COMMENT '关联的子表数据ID',
  `sort_order` int DEFAULT '0' COMMENT '多选时的排序值',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_main_record` (`main_table`,`main_id`,`field_name`) USING BTREE,
  KEY `idx_relate_record` (`relate_table`,`relate_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='低代码数据关联中间表';
```

**字段与读写约定**：

| 字段 | 说明 | 读写约定 |
| :--- | :--- | :--- |
| `main_table` | 主表物理表名（关联关系的"这一端"） | 写：绑定/查询时必须指定；SQL 中固定已知时硬编码，禁止用动态参数传表名 |
| `main_id` | 主表数据 ID（`main_table` 主键值） | 写：绑定/查询的定位键；查询接口通常以 `:main_id` 入参 |
| `field_name` | 主表相关字段名（如 `examRoomId`、`kc_teacher`、`xttdqk_ids`） | 写：唯一标识该关联关系属于哪个相关字段；多选字段每行同 `main_id` 多条记录 |
| `relate_table` | 关联的子表物理表名 | 写：必须与字段所属组件配置的关联表一致 |
| `relate_id` | 关联的子表数据 ID | 写：子表记录主键；多选时每个被关联子记录一行 |
| `sort_order` | 多选时的排序值 | 写：多选时按选择顺序递增；单选可忽略 |

**关键结论（改造与查询时直接套用）**：
1. **单条记录 = 一个「主记录 × 一个相关字段 × 一个关联子记录」**：单选字段主记录下仅 1 行；多选字段 N 个关联子记录 = N 行（同 `main_table`+`main_id`+`field_name`，`relate_id` 不同）。
2. **查询相关字段值**：`SELECT relate_id FROM sys_lc_data_relation WHERE main_table='{主表}' AND main_id=t.id AND field_name='{字段}'`（多选用 `GROUP_CONCAT` 汇总成逗号串）；**不能 JOIN 主表字段**（恒 NULL）。
3. **绑定/解绑**：走通用 CRUD（传字段值，后端写中间表）或 `POST /lowCode/data/relations/bind` / `unbind`；直接对中间表 `INSERT`/`DELETE` 也可行（须带 `main_table`+`main_id`+`field_name`+`relate_table`+`relate_id`）。
4. **删除主记录**：中间表关联行由后端级联清理（如存在），业务 SQL 中如需自清理须显式 `DELETE FROM sys_lc_data_relation WHERE main_table='{主表}' AND main_id=:id`。

### 2.2 元数据查询参考 SQL

```sql
-- 页面信息（页面ID/编码/模型表）+ 子系统 → 数据库映射（关键！决定操作哪个库）
SELECT id, page_code, page_name, model_id, page_category, terminal_type
FROM sys_lc_page_source WHERE page_code = '{页面编码}';

SELECT app_key, app_name, db_url FROM sys_app;
-- 例：app_key='cfuqr1' → db_cfuqr1
-- 注：任务文件 dbConn 字段已提供连接信息（url/username/password）时直接使用，无需再执行本查询获取连接

-- 查询模块（数据表）：确认相关数据表名
SELECT id, table_name, module_name, table_comment, table_category
FROM sys_lc_model_table
WHERE del_flag = '0'
  AND (table_name LIKE '%jcxxtbjd%' OR table_comment LIKE '%报送进度%');

-- 查询字段：确认字段名、字段说明、组件类型、是否列表/查询字段
SELECT column_name, column_comment, column_type, component_type,
       is_list, is_query, relate, relate_type, option_type, is_tree, sort_order
FROM sys_lc_model_column
WHERE table_id = <模块表ID> AND del_flag = '0'
ORDER BY sort_order;

-- 查询数据字典（分类树）：确认选择类字段的选项
SELECT category_type, id, node_name, parent_id, order_num
FROM sys_category_tree WHERE category_type = '<字典类型编码>' AND del_flag = '0'
ORDER BY order_num;

-- 查询页面：确认页面 ID 与页面源码
SELECT id, page_code, page_name, model_id
FROM sys_lc_page_source
WHERE page_code LIKE '%xxx%' OR page_name LIKE '%xxx%';
```

---
