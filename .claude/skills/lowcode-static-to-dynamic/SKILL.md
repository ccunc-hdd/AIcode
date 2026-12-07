---
name: lowcode-static-to-dynamic
description: 慧点点低代码平台列表/工作台类 Vue 页面「静态转动态」完整规范（OpenClaw 本地执行专用：自落库 + 输出目录隔离）。CLI Agent 请用 `.agent/skills/lowcode-static-to-dynamic/SKILL.md`；本地 AI IDE（Cursor/Trae）请用 `.agent/skills/vue-static-to-dynamic/SKILL.md`。触发词：低代码页面改造、静态转动态、数据服务接口、列表页改造、页面判断、业务规则、链接地址、混合低代码开发。
---

# 混合低代码开发步骤与规范（静态转动态批量改造）

> **适用场景**：基于苏柏亚低代码平台（慧点点低代码平台）实施开发，对下载的 Vue 页面进行二次开发。下载页面以 AI 生成的静态页面为主（硬编码/Mock 数据），核心任务是设计并落地自定义数据服务接口（`sys_lc_data_service`），将静态数据替换为接口动态获取与处理。
>
> **批量处理模式**：本 skill 沉淀了典型列表页（`kcxx_4752_0.vue`）与工作台（`kcsjzzgzt_6412_0.vue`）的完整改造经验，后续新页面按「元数据调研 → 接口设计 → SQL → 前端改造 → 落库+清缓存 → 文档」的固定流程执行。

---

## 〇、硬性规则（每次执行必须遵守，优先级最高）

1. **方案选型自动直选第一个，禁止弹菜单、禁止反复确认**：所有架构、接口方案选型，直接选择第一个 OK / 【推荐】选项，禁止弹出交互式选择菜单，不等待用户确认，立刻基于该方案执行开发。遇到任何提供多个选项的提示，**一律默认取第一个可用项**（如确认框默认点"确定/OK/是/允许"，弹窗默认点第一个按钮），全程自主连续执行。
2. **代码规范**：Java 遵循《阿里巴巴 Java 开发手册》，兼容神通数据库（ShenTong）；Vue 使用 `<script setup>` 语法，样式必须添加 `scoped`。**Script 禁止用 `'`/`"` 跨行写多行文案**（远程编译报 `Unterminated string constant`）；`ElMessageBox.alert` 等多行提示须用反引号 `` ` `` 模板字符串或 `\n`。
3. **最小改动**：修改代码遵循最小改动原则，不随意大面积重构；保留页面 `<template>` 骨架，仅替换数据源与必要逻辑。
4. **输出变更清单**：每次改造输出变更清单，生成可直接落地的 SQL、前端代码。
5. **自动执行、直接选第一个 OK**：文件修改、命令执行全部自动处理，无需反复确认。执行过程中遇到任何交互式确认提示（如 "Allow running this command?"、方案选型确认、git 提交/推送确认、SQL/缓存操作确认等）一律**直接选择第一个 / 默认项 / 第一个 OK 按钮**，不等待、不请求用户手动确认，全程自主连续执行，减少不必要的确认打断。
6. **不动后端代码**：只改前端 Vue 文件 + 数据服务落库 SQL + 文档，**严禁修改任何后端 Java 代码**；复杂业务逻辑一律通过自定义数据服务接口实现。
7. **不动数据结构**：严禁新建表/字段/改表结构。发现表结构问题需处理时，**先询问确认，获得同意后方可执行**，不擅自动手。
8. **一切以元数据表为准**：表名查 `sys_lc_model_table`、字段查 `sys_lc_model_column`、字典查 `sys_category_tree`，严禁臆测。
9. **运行库确认**：先确认目标子系统的数据库（`sys_app.app_key` → `db_xxx` 映射），所有 SQL/缓存操作针对该库。**任务文件 `dbConn` 字段已提供连接信息（`url`/`username`/`password`，后端从 `sys_app` 表获取并缓存）时直接使用，无需再从本机配置重复获取**；任务文件无 `dbConn` 字段（主库场景）时再从本机配置获取。连接信息（**数据库类型、数据库名、主机地址、端口、账号、密码、连接串，含任务文件 `dbConn` 中的密码**）**仅用于连接执行，严禁以任何形式输出**（见第 11 条凭据安全），包括在进度说明/回复正文中复述「库名、端口、主机」等连接细节。
10. **目录隔离（红线）**：original 目录（原 Git 项目仓库，见任务文件 `originalDir` / `projectDir` 字段）严格只读——**禁止对其下任何文件执行写入、修改、删除、重命名、移动**；禁止在其中创建任何文件（含临时文件、`.scratch`、Vue/ts、SQL、文档）；禁止在其中执行任何 git 命令。**所有生成产出物（Vue/ts 文件、SQL 文件、改造说明文档）一律写入输出目录** `{outputDir}/{main|appKey}`（见任务文件 `outputDir` 字段，主应用为 `main`，子系统为其 `appKey`），输出目录下按页面所属模型表名建子目录。
11. **凭据安全（红线）**：本机数据库/Redis 连接信息（数据库类型、库名、主机地址、端口、账号、密码、连接串）**仅用于连接执行，严禁输出到任何位置**——禁止出现在回复正文、进度说明、命令回显、修改清单（含 `sqlScript`）、SQL 文件、改造说明文档、代码注释中；**进度说明只描述执行动作**（如「已连接目标数据库并完成落库」「已清除缓存」），**禁止复述连接细节**（如 `数据库类型：mysql`、`库名：db_xxx`、`端口：3306`、`127.0.0.1:3306`、`mysql -h … -P … -u …` 等描述或命令回显）；**禁止执行含明文密码的命令**（如 `mysql -p密码`、`redis-cli -a 密码`、`curl -u 账号:密码`）；Redis 清缓存一律调用 `scripts/clear-dataservice-cache.sh`（凭据在 `.redis-config` 中，命令不回显密码）；命令确需凭据时改用环境变量注入（如 `MYSQL_PWD`、`REDIS_PASSWORD`）。
12. **查询范围必须落到 WHERE（红线，覆盖所有列表/明细查询）**：任何查询类 SQL **禁止**只有 `del_flag='0'` 的无限定全表。三种情形：①**个人数据**（笔记、记录、分配、进度）必带当前用户；②**单业务主体数据**（某课程的讨论/章节）必带主体 ID（路由参数）；③**主模块详情页子模块列表**必须经 `sys_lc_data_relation` 按当前主模块数据 ID 关联过滤（正向/反向写法见 §1.1）。仅字典/公告等需求明写「无（全量）」的才可不带过滤维。追问「XX列表数据不对/加载失败」时优先修该 SQL，禁止无关全面重构。模板见 §9.8。
13. **业务规则必须落到接口 + 前端（红线）**：需求含「没有则写入 / 先写入后查询 / 每隔 N 秒 / 更新进度 / 超过则按上限」时，**必须**同时产出数据处理类数据服务（INSERT/UPDATE）与前端触发代码（写入时机 / `setInterval` / 达上限停止）。只做查询接口视为未完成。模板见 §9.8。

---

## 一、概述与开发模式

本系统采用**混合低代码开发模式**：

| 模式 | 说明 |
| :--- | :--- |
| **在线低代码开发** | 系统部署运行后，在平台前端完成加表加字段、页面详细设计说明填写、页面前端文件编写。此阶段是业务数据的搭建基础。 |
| **IDE 平台低代码开发** | 将在线低代码开发成果导入本地 IDE 环境（本项目为 `huidiandian-*` 多模块工程），针对每个前端文件分阶段、分步骤进行二次开发。下载的页面以 AI 生成的静态页面为主，核心工作是**静态转动态**：设计并落地**自定义数据服务接口**，将页面中的静态数据与静态逻辑改造成通过数据服务接口动态获取与处理。 |

> 开发原则：**页面每个功能需要修改或增加时，都必须遵循本说明的步骤与规范执行。**

### 1.1 主模块与子模块（页面改造领域概念）

**主模块的定义**：
- 主模块是子系统中最主要的业务实体，关联的模块数量最多，是业务流程流转的核心模块，是每个阶段和步骤的功能模块都需要关联查询的模块；
- 主模块的修改页和详情查看页面要显示多个页签，每个子模块设计一个页签、显示当前主模块关联的对应子模块的数据列表或数据详情，子系统以主模块为核心将各模块的数据和流程串连起来；
- **主模块的简易判断标准**：相关字段最多，或者被相关字段最多（即多个模块的相关字段都关联到同一个模块）。

**子模块的功能入口**：
- 在主模块的修改页、查看页或工作台页面显示当前主模块数据关联的子模块数据列表，修改页显示的子模块数据列表还需要有**添加、修改、删除**等按钮以实现子模块数据的维护；
- 主模块与子模块为**一对多关系**时，子模块页面中显示子模块的数据列表，数据列表页上方显示增删改按钮、可对列表数据进行增删改；
- 主模块与子模块为**一对一关系**时，显示单条数据的数据表单，可修改、可提交。

**⚠️ CRITICAL — 主模块详情/修改页的子模块数据列表必须走中间表（已踩坑）**：

- **禁止**对子模块表做无关联过滤的全表查询（如 `SELECT ... FROM lc_子模块 WHERE del_flag='0'`），否则会串数据、空列表或前端报「XX列表加载失败」（如「章节列表加载失败」）。
- **必须**先查 `sys_lc_model_column` 确认相关字段所在表、`column_name`（即中间表 `field_name`）、`relate`（目标表），再经 `sys_lc_data_relation` 按**当前主模块数据 ID**过滤。
- **正向**（相关字段在主表上，指向子表多选/单选）：
  ```sql
  SELECT s.id, s.title /* 按需精选字段 */
  FROM sys_lc_data_relation r
  INNER JOIN lc_子模块 s ON r.relate_table = 'lc_子模块' AND r.relate_id = s.id
  WHERE r.main_table = 'lc_主模块'
    AND r.main_id = :mainId
    AND r.field_name = '{主表相关字段名}'
    AND s.del_flag = '0'
  ORDER BY r.sort_order ASC
  ```
- **反向**（相关字段在子表上，指向主表）：
  ```sql
  SELECT s.id, s.title
  FROM sys_lc_data_relation r
  INNER JOIN lc_子模块 s ON r.main_table = 'lc_子模块' AND r.main_id = s.id
  WHERE r.relate_table = 'lc_主模块'
    AND r.relate_id = :mainId
    AND r.field_name = '{子表相关字段名}'
    AND s.del_flag = '0'
  ORDER BY r.sort_order ASC
  ```
- **追问定位**：用户追加提问含「列表加载失败 / 章节列表 / 子模块列表为空」时，**优先**检查并修复上述 SQL，禁止先做无关全面重构。

**模块间数据关联关系的存储**：统一存储在 `sys_lc_data_relation` 表中，字段如下（结构见 2.1.1）：

| 字段 | 说明 |
| :--- | :--- |
| `main_table` | 主表物理表名 |
| `main_id` | 主表数据 ID |
| `field_name` | 主表中的字段名 |
| `relate_table` | 关联的子表物理表名 |
| `relate_id` | 关联的子表数据 ID |
| `sort_order` | 多选时的排序值 |

> **对改造的意义**：识别主模块后，即可明确页签/子模块数据列表/详情表单对应的数据服务接口（各子模块按 `sys_lc_data_relation` 关联查询）；一对多子模块走列表接口 + 增删改，一对一子模块走单条数据接口 + 表单提交。

### 1.2 角色工作门户与工作台入口

**角色工作门户**是工作台页面（角色工作台、资源分配工作台等）的入口：用户在角色工作门户页面点击相关按钮进入工作台页面，工作台页面可以获取所点击按钮的相关参数（比如模块数据 ID 或用户 ID 等）。

- **角色工作台页面的入口**：工作门户页面的主模块数据列表中显示「XX（主模块名称）工作台」按钮，点击之后进入对应资源的资源分配工作台，工作台页面可获取相关按钮相关的参数（比如说主模块单条数据的 ID 或用户 ID 等）；
- **资源分配工作台页面的入口**：工作门户页面的主模块数据列表中显示「XX（主模块名称）分配」按钮，点击之后进入对应资源的资源分配工作台，工作台页面可获取相关按钮相关的参数（比如说主模块单条数据的 ID 或用户 ID 等）。

> **对改造的意义**：工作门户/工作台页面改造时，主模块数据列表需预留「工作台 / 分配」等入口按钮，跳转时通过路由 query/params 携带主模块数据 ID 或用户 ID（见第八阶段链接地址规则），目标工作台页面据此加载对应资源数据。

---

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
| `sys_lc_page_source` | 页面源码表 | `id`、`page_code`、`page_name`、`model_id`、`page_category`、`terminal_type`、`page_type`（`dynamic`：AI 推荐/编写的动态页面；`list`/`form`：系统生成页面）、`page_function_type`、`vue_source`、`status` | 查询确认页面 ID、页面编码、页面类型（跳转目标选择依据）、页面前端文件源码 |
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

## 三、开发总原则（红线）

1. **仅前端改造、不动后端代码**：页面改造**只修改前端 Vue 文件**（`huidiandian-ui`），**严禁修改任何后端 Java 代码**；页面所需的复杂业务逻辑（查询、写入、统计、联动、跨表处理等）一律通过**自定义数据服务接口**（`sys_lc_data_service`）实现，数据服务接口通过 SQL 脚本落库。
2. **静态转动态（页面改造核心任务）**：从平台下载的页面以 AI 生成的静态页面为主，页面数据为硬编码/Mock 静态数据；页面改造的核心工作是**设计并落地自定义数据服务接口**，将页面中的静态数据源替换为数据服务接口动态获取与处理，实现静态页面向动态页面的转换。
3. **不动数据结构**：IDE 低代码开发过程中，**严禁新建表、新建字段、修改现有表结构**。所有表和字段在线下已创建完成；发现表结构问题需要处理时，**必须先询问确认，获得同意后方可执行**。
4. **一切以元数据表为准**：表名从 `sys_lc_model_table` 查询确认，字段从 `sys_lc_model_column` 查询确认，字典项从 `sys_category_tree` 查询确认。
5. **改动最小化**：每次只修改目标前端文件，不重构无关代码，不改动与需求无关的样式与逻辑；不冗余重构 DOM 结构，仅调整排版结构与样式。
6. **一页一流程**：针对每个前端文件，按"两个阶段、九个步骤"依次执行，阶段产出物按步骤及时落库。
7. **代码风格**：后端遵守《阿里巴巴 Java 开发手册》（兼容神通数据库），前端遵循项目既有 Vue3 写法与组件使用规范（`<script setup>`、样式 `scoped`）。

---

## 四、开发流程总览

针对每个前端文件，分两个阶段进行低代码开发：

```mermaid
graph LR
    A["第一阶段<br/>数据服务接口分析"] --> B["第二阶段<br/>数据服务接口开发"]
    B --> B1["第一步 需求分析"]
    B1 --> B2["第二步 选择模块"]
    B2 --> B3["第三步 选择字段"]
    B3 --> B4["第四步 设置关联条件"]
    B4 --> B5["第五步 编写SQL"]
    B5 --> B6["第六步 调用数据服务接口"]
    B6 --> B7["第七步 测试"]
```

---

## 五、第一阶段：数据服务接口分析

**输入**：当前页面所属子系统、所属模块、页面详细设计说明、页面前端文件代码。

**任务**：分析该页面需要设计哪些**自定义数据服务接口**，以及每个接口的功能说明。下载的页面以 AI 生成的静态页面为主（硬编码数据、Mock 数据、静态数组），本阶段即分析**静态转动态**所需的数据服务接口。

**自定义数据服务接口**：将用户编写的 SQL 语句封装成数据服务接口，供页面调用执行。分为两类：

| 类型 | 说明 | 示例 |
| :--- | :--- | :--- |
| **查询类** | 单表或多表关联查询的 SELECT SQL，将查询结果渲染输出到页面 | 列表查询、下拉选项加载、关联关系查询 |
| **数据处理类** | INSERT / UPDATE / DELETE 等对数据进行处理的 SQL 封装，页面调用并执行 | 新增关联记录、更新状态、删除关联 |

**分析要点**：
1. 逐段阅读页面源码，找出所有硬编码数据、Mock 数据、静态数组、写死的表格列数据源（即"静态转动态"待替换的数据点）；
2. 找出页面中"保存/删除/关联"等需要写库的逻辑点；
3. 判断每个数据点应使用查询类还是数据处理类接口；
4. 为每个接口设计命名（遵循"六、命名规范"）。

**产出结果**：将数据服务接口写入**数据服务接口表**（`sys_lc_data_service`）。每个数据服务接口写入一条数据，至少写入：
- 数据服务接口名称（`name`）
- 功能说明（`remark`）

---

## 六、数据服务接口命名规范

服务编码（`code`）为页面 API 路径的唯一标识，命名规则：**`<业务模块编码>_<功能语义>_<动作后缀>`**，全小写蛇形命名。

| 动作后缀 | 类型 | 语义 | 项目示例 |
| :--- | :--- | :--- | :--- |
| `_list` / `_list_year` | 查询类 | 列表查询（含按年份筛选） | `api_lc_jcxxtbjd_list_report`、`jcxxtbjd_list_year` |
| `_query` | 查询类 | 关联关系/选项查询 | `bxjgndgzjhbsgzt_zycgjh_relate_query` |
| `_exist` | 查询类 | 存在性校验 | `ndysqkbsgzt_cgzbqk_relate_exist` |
| `_relate` | 数据处理类 | 建立主表-子表关联 | `ndysqkbsgzt_cgzbqk_relate` |
| `_update` / `_save` / `_delete` | 数据处理类 | 更新/保存/删除 | — |

> 命名时优先复用页面模型表名作为前缀，保证同类页面接口编码可读、可检索。如列表页用 `{表}_list`、工作台主信息用 `{表}_workbench_info`。

---

## 七、第二阶段：数据服务接口开发

针对第一阶段识别出的**每个**数据服务接口，依次执行以下步骤。

### 第一步：需求分析

**任务**：对该数据服务接口的类型、功能目标和功能要点进行分析。

**操作要点**：
1. 明确接口类型（查询类 / 数据处理类）；
2. 明确功能目标：接口要解决页面上哪个静态数据点；
3. 明确功能要点：入参是什么、要查/要改哪些内容、结果如何被页面使用。

**产出结果**：更新数据服务接口表中对应接口的**"功能需求说明"**字段（`requirement_desc`）。

### 第二步：选择模块

**任务**：根据页面详细设计说明、页面前端文件代码和本接口的功能需求说明，分析该接口涉及的相关数据表。

**操作要点**：
1. 从 `sys_lc_model_table` 中查询并确认涉及的物理表名及表说明；
2. 涉及"主表 + 关联子表"结构的，需同时确认中间表 `sys_lc_data_relation` 的使用方式；
3. 关联字段（`relate`）指向的表名从 `sys_lc_model_column.relate` 中确认。

**⚠️ 注意**：**不要动数据结构、不要新建表、新建字段、修改现有表结构**——所有表和字段都已创建好；如发现表结构有问题需要处理，**先询问，获得同意后再执行**。

**产出结果**：更新数据服务接口表中对应接口的**"相关模块"**字段。

### 第三步：选择字段

**任务**：根据前两步的分析结果，确定本接口需要查询/处理的字段。

**操作要点**：
1. 从 `sys_lc_model_column` 查询相关表的字段名、字段说明、字段类型；
2. 页面展示哪些字段就查询哪些字段，**不要 SELECT \***；
3. 需要显示字典名称的字段（如 `category_id`），需联表查询 `sys_category_tree` 并取 `node_name` 作为 `别名 + Name`（如 `category_idName`）；
4. 数据处理类接口，明确需要写入/更新的字段集合。

**⚠️ 关键坑（已踩）**：低代码业务表的字典字段（如 `kc_train_type`、`kc_position`、`resource_type`、`audit_state` 等）实际存储的是**字典节点ID**（`sys_category_tree.id`），多选为逗号分隔ID串。**不是中文值、不是 1/2/3 数字**。改造前必须查表内实际数据确认存储格式：

```sql
-- 查实际存储格式
SELECT id, kc_train_type, kc_position FROM lc_kcxx WHERE del_flag='0' LIMIT 5;
```

**产出结果**：更新数据服务接口表中对应接口的**"相关字段"**字段。

### 第四步：设置关联条件

**任务**：涉及多表关联查询时，分析当前接口的关联条件。

**操作要点**：
1. 明确表间关联字段（外键、`relate_id`、`main_id`、字典 `id` 等）；
2. 明确关联类型（`LEFT JOIN` / `INNER JOIN`）；
3. 涉及 `sys_lc_data_relation` 中间表时，关联条件固定为 `main_table` + `main_id` + `field_name` + `relate_id`。

**⚠️ 关键机制（已踩）**：`component_type` 为 `input-relate`（如 `certificateTemplateId`/`examRoomId`）或 `relate-user`（如 `kc_teacher`）的字段是**相关字段**，其关联关系**全部保存在数据关联中间表 `sys_lc_data_relation`**（结构见 2.1.1，唯一存储位置）。后端 `updateData` 会：
1. 把这些字段在主表**清空为 NULL**
2. 将关联关系写入 `sys_lc_data_relation` 中间表（`main_table`/`main_id`/`field_name`/`relate_table`/`relate_id`/`sort_order`）

因此：
- **查询**关联字段必须从中间表子查询，**不能 JOIN 主表字段**（主表字段恒 NULL）
- **绑定/解绑**可通过通用 CRUD（传字段值，后端写中间表）或 `POST /lowCode/data/relations/bind` / `unbind`；自定义数据处理类接口也可直接 `INSERT`/`DELETE` 中间表（须带齐 `main_table`/`main_id`/`field_name`/`relate_table`/`relate_id`）
- **主模块详情页子模块列表**：禁止查子模块全表；必须经中间表按当前主模块 `:mainId` 过滤（正向/反向标准 SQL 见 §1.1 CRITICAL）；追问「XX列表加载失败」时优先修该 SQL

```sql
-- 查中间表关联
SELECT main_id, relate_id, relate_table, field_name FROM sys_lc_data_relation
WHERE main_table='{主表}' AND field_name IN ('{关联字段1}','{关联字段2}');

-- 数据处理类接口：直接写入中间表建立关联（幂等：先 DELETE 该字段旧关联再 INSERT，避免重复）
DELETE FROM sys_lc_data_relation WHERE main_table='{主表}' AND main_id=:main_id AND field_name='{字段}';
INSERT INTO sys_lc_data_relation (id, main_table, main_id, field_name, relate_table, relate_id, sort_order)
VALUES (:id, '{主表}', :main_id, '{字段}', '{关联子表}', :relate_id, :sort_order);
```

**产出结果**：更新数据服务接口表中对应接口的**"关联条件"**字段。

### 第五步：编写 SQL

**任务**：根据前四步的分析结果，编写本接口的完整 SQL 语句（具体规范详见"八、SQL 编写规范（强制）"）。

**产出结果**：更新数据服务接口表中对应接口的**"SQL 语句"**字段（`custom_sql` / `sql_text`）。

### 第六步：调用数据服务接口

**任务**：将页面上的相关静态代码内容改为调用数据服务接口的代码，包括修改页面上的 HTML 和 JS 代码（具体改造要点详见"九、前端静态转动态改造要点"）。

**调用方式**：前端通过 HTTP 请求调用，统一路径为 `/api/lc/data-service/{服务编码}`。

**查询类接口调用示例**（页面 JS 中）：

```javascript
const res = await request({
  url: '/api/lc/data-service/bxjgxcxxjdbsgzt_xttdqk_list',
  method: 'post',
  data: { main_id: recordId.value }
});
if (res.code === 200 && Array.isArray(res.data)) {
  list.value = res.data;
}
```

**数据处理类接口调用示例**：

```javascript
await request({
  url: '/api/lc/data-service/ndysqkbsgzt_cgzbqk_relate',
  method: 'post',
  data: { main_id: recordId.value, relate_id: newId }
});
```

**静态转动态改造要点**：
1. 识别并删除页面中写死的 Mock 数据、静态数组、硬编码数据，替换为数据服务接口返回的数据；
2. 表格/列表数据源改为接口返回值，并处理空数组场景；
3. 页面中的保存/删除/关联等操作逻辑改为调用数据处理类接口；
4. 低代码组件（`lc-form`、`lc-stats`、`lc-chart` 等）通过 `service-code` 属性绑定数据服务编码，由组件内部自动调用 `/api/lc/data-service/{serviceCode}`；
5. 页面已有的交互逻辑（如有）保持不变，仅替换数据来源；
6. **复杂业务通过数据服务实现**：统计汇总、联动计算、跨表处理等复杂业务一律在数据服务 SQL 中实现，不在前端 JS 或后端 Java 代码中新增实现。

### 第七步：测试

**任务**：重新编译该前端文件，自动测试页面上该数据服务接口的功能是否正常；有 bug 就进行修复并重新测试。

**测试检查点**：

| 检查项 | 通过标准 |
| :--- | :--- |
| 编译发布 | 前端文件重新编译无语法错误，页面可正常渲染 |
| 查询类接口 | 页面加载时正确请求 `/api/lc/data-service/{code}`，返回 200 且数据结构符合预期 |
| 数据处理类接口 | 保存/删除/关联操作后，数据库对应记录正确变更 |
| 关联数据 | 主表-子表关联记录正确写入 `sys_lc_data_relation`，再次进入页面能正确回显 |
| 边界场景 | 空数据、无主记录、重复提交等场景不报错、不产生脏数据 |
| 回归验证 | 接口错误时页面有兜底提示，不影响页面其他功能 |

**测试方法**：
1. 浏览器开发者工具 Network 面板观察请求与响应；
2. 数据服务管理后台可执行"接口测试"（`executeDataService(code, method, params)`）；
3. 数据库验证（新增记录后查询中间表确认关联关系正确）。

---

## 八、SQL 编写规范（强制）

1. **命名参数**：入参使用 `:参数名` 命名参数写法（非 `#{param}`、非 `${}` 拼接），并在请求参数定义（`req_params_json` / `param_config`）中声明参数名称、类型、是否必填与说明。参数定义格式：
   ```json
   [{"name": "main_id", "type": "Long", "required": true, "description": "报送进度ID（lc_jcxxtbjd.id）"}]
   ```
2. **判空必须 `IFNULL(:param, '') = ''`**（⚠️ 关键坑）：引擎 `fillMissingParams` 会把未传参数补为 NULL，直接 `:param=''` 会得 NULL，`NULL OR ...` 导致空查询返回 0 行。
3. **查询 SQL 不写自带 LIMIT**（⚠️ 关键坑）：引擎检测 `page`+`perPage` 自动追加 `LIMIT :_limit OFFSET :_offset`；SQL 自带 LIMIT 会冲突，`LIMIT NULL` 直接报错。
4. **ORDER BY 用确定物理列**：避免引用不存在的列（如 `create_time`）导致 `BadSqlGrammarException`。优先使用确定存在的字段排序（如 `update_time`），或使用中间表（如 `sys_lc_data_relation.sort_order`）的确定字段排序。前端携带分页参数时引擎会自动追加 `LIMIT/OFFSET`，若 ORDER BY 引用不存在列，报错更隐蔽。
5. **逻辑删除过滤**：业务表查询统一加 `del_flag = '0'` 条件。
6. **字典翻译**：需要展示字典名称时使用 `LEFT JOIN sys_category_tree cat ON t.xxx_id = cat.id AND cat.category_type='lc_表_字段'`，并 `AS xxx_idName`。
7. **多选字典翻译**：子查询 `GROUP_CONCAT(c.node_name ORDER BY c.order_num SEPARATOR ',')` + `FIND_IN_SET(c.id, t.多选字段)`。
8. **关联字段查中间表**（相关字段关联关系唯一存于 `sys_lc_data_relation`，见 2.1.1）：子查询 `SELECT relate_id FROM sys_lc_data_relation WHERE main_table='{主表}' AND main_id=t.id AND field_name='{字段}' LIMIT 1`；关联名称再 JOIN 目标表。多选关联用 `GROUP_CONCAT` 汇总（关联名称可按 `sort_order` 排序）；**不能 JOIN 主表字段**（相关字段在主表恒 NULL）。
9. **布尔转换**：VARCHAR `'1'`/`'0'` 转布尔用 `t.字段 = '1' AS 字段`（MySQL 返回整型，前端需兼容字符串）。
10. **硬编码固定信息**：当关联的主表名、字段名固定已知时（如 `main_table='lc_jcxxtbjd'`、`field_name='xttdqk_ids'`），**直接在 SQL 中硬编码**，避免使用动态参数传表名/字段名，防止参数传递失败或类型推断导致 `BadSqlGrammarException`。
11. **SQL 结构**：保持表名与前后字符正常空格分隔，不使用特殊拼接，便于套件打包时表名映射识别。
12. **禁止以字母 t 结尾的别名 + 表名以 t 结尾必须加别名**（⚠️ 关键坑，两规则叠加）：
    - **任何别名（表/子查询/派生表）最后一个字符禁止为 `t`**：如 `latest`、`result`、`list`、`report`、`chart`、`main_t`、`latest_t`、`result_t` 均禁止；
    - **物理表名最后一个字符为 `t` 的，禁止裸用 `表名.列`，必须起一个不以 t 结尾的别名**：如 `lc_report`、`lc_chart`、`lc_course` 等表名结尾为 `t` 时，必须 `FROM lc_report mr` 后以 `mr.` 引用；
    - **原因**：引擎 `normalizeDataServiceSql` 的正则 `t\.[a-zA-Z_]\w*\b[^:]*:` 会匹配「以 t 结尾的标识符 + `.` + 列名 + 冒号参数」片段，将后面跟随的 `:参数` 误重命名为物理列名，导致入参失效、SQL 报错；
    - **推荐别名**：主表 `t`（默认）、`agg_row`、`sub_q`、`tbl`、`main_tbl`、`u`、`cat`、`c`、`r` 等，确保最后一个字符非 `t`；

### 查询类 SQL 示例（多表关联 + 字典翻译）

```sql
SELECT
  t.id,
  t.title,
  t.reportyear,
  t.jgmc,
  t.contactperson,
  t.contactphone,
  t.submit_time,
  t.category_id,
  cat.node_name AS category_idName,
  (SELECT GROUP_CONCAT(c.node_name ORDER BY c.order_num SEPARATOR ',')
     FROM sys_category_tree c WHERE FIND_IN_SET(c.id, t.多选字段) > 0
      AND c.category_type='lc_表_多选字段') AS 多选字段Name,
  IFNULL(u.nick_name, u.user_name) AS 关联用户Name,
  (SELECT r.relate_id FROM sys_lc_data_relation r
    WHERE r.main_table='{主表}' AND r.main_id=t.id AND r.field_name='{关联字段}' LIMIT 1) AS 关联字段,
  (SELECT kg.title FROM sys_lc_data_relation r JOIN lc_kcgl kg ON r.relate_table='lc_kcgl' AND r.relate_id=kg.id
    WHERE r.main_table='{主表}' AND r.main_id=t.id AND r.field_name='{关联字段}' LIMIT 1) AS 关联字段Name
FROM 主表 t
LEFT JOIN sys_category_tree cat ON t.category_id = cat.id AND cat.category_type='lc_表_字典字段'
WHERE t.del_flag = '0'
  AND t.reportyear = :reportYear
  AND (IFNULL(:查询字段, '') = '' OR t.查询字段 = :查询字段)
  AND (IFNULL(:模糊字段, '') = '' OR t.模糊字段 LIKE CONCAT('%', :模糊字段, '%'))
ORDER BY t.update_time DESC
```

### 数据处理类 SQL 示例（中间表插入关联关系）

```sql
INSERT INTO sys_lc_data_relation (main_table, main_id, field_name, relate_table, relate_id, sort_order)
VALUES ('lc_jcxxtbjd', :main_id, 'xttdqk_ids', 'lc_xttdqk', :relate_id, :sortOrder)
```

---

## 九、前端静态转动态改造要点

### 9.0 静态数据点判定标准与识别清单（防遗漏）

**判定标准**：页面中一切**展示或承载「业务数据值」的位置**（记录内容、统计数字、下拉选项、状态/进度、人名/单位/时间/数量等数据值）都属于静态数据点，必须由数据服务接口或通用接口动态获取；仅 **UI 固定文案**（页面标题、按钮文字、表头 label、表单项 label、提示语、占位符、图标）允许保留静态。

**静态数据点形态清单**（识别时逐项对照，防止遗漏）：
1. 表格/卡片/树形/统计列表的**行数据源**（含 v-for 遍历脚本内常量数组渲染的列表）；
2. 统计数字、汇总卡片、角标计数、进度百分比等数值展示；
3. 下拉/级联/复选的**选项数据**（写死的 options 数组、静态字典映射）；
4. 图表数据（series.data、legend、坐标轴分类等写死配置）；
5. tab 标签、步骤条/流程节点、公告/消息/待办/通知等**非表格数据区**；
6. 详情弹窗/抽屉/描述列表（el-descriptions）与只读回显中的**字段值**；
7. 模板插值 `{{ }}`、静态文本中写死的业务值（人名、单位、日期、数量、状态、地址等）。

**常见遗漏点（重点排查）**：弹窗/抽屉内只读区、页脚/侧栏信息条、图表旁的图例值、卡片副标题中拼接的数据、`v-for` 遍历 `const xxx = [...]` 常量数组渲染的标签/选项/列表。

### 9.1 列表页静态转动态（不使用 lc-list，保留静态代码）

**核心原则**：列表页改造**不引入、不替换为 `lc-list` 组件**，页面下载后的静态代码（`<template>` 表格/列表骨架、`<style scoped>` 样式、既有交互逻辑）**全部保留不动**，只执行**静态转动态**操作：将页面 `<script>` 中的硬编码数据、Mock 数组、静态表格数据源替换为调用自定义数据服务接口动态获取。

**改造步骤**：
1. **定位静态数据源**：按 9.0 形态清单，在 `<script>` 与 `<template>` 中找出写死的表格数据数组、Mock 数据、静态常量（如 `const list = [...]`、`tableData` 直接赋值的硬编码数组）、v-for 遍历常量数组渲染的列表/选项、写死的下拉选项与图表数据等；
2. **设计数据服务接口**：按第五、七章流程设计查询类接口（如 `{表}_list`），SQL 遵循第八章规范；
3. **替换数据来源**：将静态数组替换为接口调用，页面 `<template>` 中的表格/列表渲染代码**保持不变**，仅将数据绑定变量的赋值来源改为接口返回：

```javascript
const tableData = ref([]);

async function loadList() {
  const res = await request({
    url: '/api/lc/data-service/{表}_list',
    method: 'post',
    data: queryParams.value
  });
  if (res.code === 200) {
    tableData.value = Array.isArray(res.data) ? res.data : (res.data?.rows || []);
  }
}
```

4. **查询/分页/筛选**：保留页面原有查询表单与分页交互代码，仅将提交/加载逻辑改为调用上述接口（原静态过滤条件映射为接口 `req_params_json` 声明参数）；
5. **字典下拉等静态选项**：按 9.2 动态化加载；
6. **保存/删除/关联等写操作**：按 9.5 通用 CRUD 或数据处理类接口替换（页面已有对应逻辑则保持原样）。

**不动的内容（红线）**：
- 不替换 `<template>` 中的表格/列表组件（`el-table`、`el-card` 等原样保留）；
- 不改写页面既有样式（`<style scoped>` 原样保留）；
- 不重构页面 DOM 结构、不改动与数据源替换无关的交互逻辑；
- 不引入新的组件依赖（不额外安装/注册 `lc-list`）。

**⚠️ 绝对禁止引入 `lc-*` 低代码组件**：静态转动态改造的页面使用原生 Vue 3 + Element Plus 组件（`el-table`、`el-card`、`el-form`、`el-dialog` 等）。**禁止在改造中新增任何 `lc-*` 前缀组件**（`lc-list`、`lc-form`、`lc-stats`、`lc-chart` 等）；若页面源码中已存在 `lc-*` 组件（来自在线平台下载），保持其 `service-code` 绑定不变，不在本次改造中新增。页面原有功能需求一律通过「数据服务接口 + 原生组件」实现。

### 9.2 字典选项动态化（value=节点ID）

```javascript
async function loadCategoryOptions(categoryType, target) {
  const res = await request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType } });
  if (res.code === 200 && res.data) {
    const data = Array.isArray(res.data) ? res.data : [res.data];
    const root = data.find(item => !item.parentId || item.parentId === 0);
    target.value = (root && Array.isArray(root.children) ? root.children : data) || [];
  }
}
```

### 9.3 详情/工作台页

- 课程 ID 从路由读取：`route.query.id || route.params.id || ''`
- 主信息加载后 `Object.assign(basicForm, row)` 回显
- **关联字段回显必须无条件重置**（⚠️ 关键坑）：有值赋值，无值 `boundXxx.value = null`，否则清除绑定后界面不刷新

```javascript
if (row.examRoomId) { boundExamRoom.value = {...}; } else { boundExamRoom.value = null; }
```

### 9.4 布尔字段显示（⚠️ 关键坑）

MySQL 无布尔类型，`t.字段 = '1'` 返回整型 `0`/`1`，JSON 序列化为 `"0"`/`"1"` 字符串。模板判断必须用兼容函数：

```javascript
function isTrue(val) { return val === true || val === 1 || val === '1'; }
```

### 9.5 通用 CRUD（写操作）

| 操作 | 调用 |
| :--- | :--- |
| 保存/新增 | `POST /lowCode/data/{表}` |
| 编辑 | `PUT /lowCode/data/{表}/{id}` |
| 删除 | `DELETE /lowCode/data/{表}/{ids}` |
| 批量删除 | `POST /lowCode/data/{表}/batchDelete` |
| 关联绑定/解绑 | `POST /lowCode/data/relations/bind` / `unbind` |

> **相关字段与中间表**：`POST/PUT /lowCode/data/{表}` 保存时，页面中 `input-relate` / `relate-user` / `relate-list` 等**相关字段**的值不会写主表，而是由后端写入关联中间表 `sys_lc_data_relation`（`main_table`/`main_id`/`field_name`/`relate_table`/`relate_id`，结构见 2.1.1）；主表对应物理字段恒为 NULL。故回显关联字段须从中间表查询，提交关联字段值也须经通用 CRUD 或 `relations/bind` / `unbind`（或自定义数据处理接口直接操作中间表）。

### 9.6 保存成功后刷新列表

新增/编辑/删除等操作成功（接口返回 200）后，重新调用页面原有列表加载函数刷新数据：

```javascript
await loadList();   // 页面原有列表加载函数
// 或通过表格组件 ref 调用刷新（如 el-table 场景）
if (tableRef.value && tableRef.value.refresh) { tableRef.value.refresh(); }
```

### 9.7 待办事项与消息提醒（⚠️ 只读约束）

当页面需求涉及"待办事项"或"消息提醒"时，数据从系统消息表 **`sys_message`** 查询并以列表展示（自定义数据服务接口实现）。**仅限于数据查询与列表展示**，点击消息后跳转至对应业务表单页面。**绝对禁止**实现：
- 消息的已读/未读状态标记或变更；
- 消息的处理、办理、审批等业务操作；
- 消息的删除、归档、撤回等数据变更；
- 任何与消息处理相关的状态流转逻辑。

本质是一个**只读的消息数据汇总入口**，具体业务处理在目标页面中完成。

### 9.8 查询范围与业务规则三大模板（照抄，勿自创）

需求「查询范围」「业务规则」对应的固定实现套路。字段名以元数据为准，此处仅为占位。

**模板一：个人 / 单主体列表（治「查了全表」）**

```sql
SELECT t.id, t.title, t.content, t.create_time
FROM lc_xxbj t
WHERE t.del_flag = '0'
  AND t.user_id = :userId
  AND t.kc_id = :kcId
ORDER BY t.create_time DESC
```

```json
[{"name":"userId","type":"Long","required":true,"description":"当前登录用户ID"},
 {"name":"kcId","type":"Long","required":true,"description":"当前课程ID（路由参数）"}]
```

前端：`userId` 取 `/getInfo` 的 `res.user.userId`，`kcId` 取 `route.query.id`；**两者缺一不得发起请求**。只限主体不限人时（如「本课程的讨论」）去掉 `user_id` 条件，但**不得两个都去掉**。

**模板二：先写后查（治「没有就写入」被漏做）**

顺序固定：写入类数据服务 → 成功后再调列表接口。写入 SQL 用 `INSERT ... SELECT ... WHERE NOT EXISTS` 保证幂等：

```sql
INSERT INTO lc_zjfp (id, kc_id, zj_id, user_id, jd, del_flag, create_time)
SELECT UUID_SHORT(), z.kc_id, z.id, :userId, 0, '0', NOW()
FROM lc_kczj z
WHERE z.kc_id = :kcId
  AND z.del_flag = '0'
  AND NOT EXISTS (
    SELECT 1 FROM lc_zjfp f
    WHERE f.zj_id = z.id AND f.user_id = :userId AND f.del_flag = '0'
  )
```

```javascript
async function enterStudy() {
  await request({ url: '/api/lc/data-service/zjfp_init', method: 'post', data: { userId, kcId } });
  await loadChapterList();   // 再查「当前用户 + 当前课程」，模板一写法
}
```

**模板三：定时更新 + 封顶（治「进度更新没做」）**

```sql
UPDATE lc_zjfp
SET jd = LEAST(100, IFNULL(jd, 0) + :step), update_time = NOW()
WHERE id = :id AND user_id = :userId AND del_flag = '0'
```

```javascript
let timer = null;
function startProgressTimer() {
  if (progress.value >= 100) { return; }        // 已满不再启动
  timer = setInterval(async () => {
    const step = 0.5 / Number(chapterDuration.value || 1);
    await request({ url: '/api/lc/data-service/zjfp_progress_update', method: 'post',
      data: { id: fpId.value, userId, step } });
    progress.value = Math.min(100, progress.value + step);
    if (progress.value >= 100) { clearInterval(timer); timer = null; }
  }, 30000);
}
onUnmounted(() => { if (timer) { clearInterval(timer); } });
```

要点：间隔、公式、上限、停止条件四项缺一不可；封顶用 SQL 的 `LEAST` 兜底，避免并发写超 100。

---

## 十、落库 + 缓存清理（⚠️ 最容易踩的坑）

### 10.1 数据服务落库（幂等 INSERT + UPDATE 兼容）

```sql
INSERT INTO sys_lc_data_service (id, name, code, type, page_id, custom_sql,
  req_params_json, res_params_json, status, is_cache, cache_time, is_limit,
  limit_count, limit_time, del_flag, create_by, create_time, requirement_desc, remark)
SELECT {雪花ID}, '{名称}', '{编码}', '2', {页面ID}, '{SQL}', '{req_params_json}',
  '[]', '0', '0', 60, '0', 100, 60, '0', 'admin', NOW(), '{需求说明}', '{说明}'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code='{编码}');

UPDATE sys_lc_data_service SET custom_sql='{SQL}', req_params_json='{req_params_json}',
  requirement_desc='{需求说明}' WHERE code='{编码}';
```

### 10.2 ⚠️ 清除 Redis 数据服务缓存（已踩大坑！）

**直接 SQL 落库/UPDATE 不会清除 Spring Cache**。`@Cacheable(value="lcDataServiceCode")` 缓存了 `SysLcDataService` 对象（含 custom_sql），引擎一直执行**缓存的旧 SQL**，导致修改不生效、关联字段查不到。

**必须手动清除缓存**：

> ⚠️ **凭据安全**：Redis 有密码时**禁止**写成 `redis-cli -h xxx -p xxx -a 明文密码 del ...`——密码会暴露在命令回显、SSE 进度、修改清单 sqlScript、SQL 文件、文档中。**有密码的机器一律改用本小节末尾的脚本**（凭据在 `scripts/.redis-config`，命令本身不含密码）；确需直接命令时，密码通过环境变量 `REDIS_PASSWORD` 注入，禁止把密码写进命令。

```bash
# key 格式：{appKey}:{appKey}:lcDataServiceCode::{服务编码}
# 无密码环境可直接执行；有密码一律用环境变量 REDIS_PASSWORD（禁止 -a 明文）
redis-cli -h 127.0.0.1 -p 6379 del "cfuqr1:cfuqr1:lcDataServiceCode::kcxx_workbench_info"
```

**⚠️ 禁止把多个 code 拼成单条命令（已踩大坑）**：Windows 命令行长度有限（约 8191 字符），code 一多、SQL/引号嵌套极易解析失败（如 `$codes = @('code1','code2',...)` 拼接 SQL 的单条大命令），导致 `Exec failed`、缓存残留、验证仍执行旧 SQL。**必须逐条 DEL 或循环执行**：

```powershell
# Windows PowerShell：循环逐条删除（推荐，code 多时安全）
$codes = @('kcxx_workbench_info', 'kczj_list', 'kcxxjd_stats_overview')
foreach ($code in $codes) {
  redis-cli -h 127.0.0.1 -p 6379 del "cfuqr1:cfuqr1:lcDataServiceCode::$code"
}
```

```bash
# Linux / Git Bash：逐条 DEL（一条命令只删一个 code）
redis-cli -h 127.0.0.1 -p 6379 del "cfuqr1:cfuqr1:lcDataServiceCode::kcxx_workbench_info"
redis-cli -h 127.0.0.1 -p 6379 del "cfuqr1:cfuqr1:lcDataServiceCode::kczj_list"
```

批量清理脚本（推荐，脚本内部本就逐个 code 单独 DEL，天然规避单命令超长，见 `scripts/clear-dataservice-cache.sh`）：
```bash
bash .claude/skills/lowcode-static-to-dynamic/scripts/clear-dataservice-cache.sh cfuqr1 kcxx_workbench_info kczj_list kcxxjd_stats_overview
# 或清空该应用全部数据服务缓存：
bash .claude/skills/lowcode-static-to-dynamic/scripts/clear-dataservice-cache.sh cfuqr1 all
```

> **Redis 连接配置**：脚本不写死任何环境。把 `scripts/.redis-config.example` 复制为 `scripts/.redis-config` 填你自己的地址/redis-cli 路径即可（该文件已被 git 忽略，不会提交）；也可用环境变量 `REDIS_CLI` / `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` 覆盖。**脚本方式凭据只在 `.redis-config` / 环境变量中，命令与输出均不含密码，是唯一推荐做法**（直接执行 `redis-cli -a 明文密码` 会把密码泄露到日志与产出物，禁止）。

**排查方法**（改了 SQL 不生效时）：
1. `redis-cli keys "*{appKey}*{code}*"` 看是否存在缓存
2. 新建一个测试服务对比（无缓存时返回正确）
3. 清除缓存后重新调用验证

### 10.3 验证数据服务接口

```bash
# 注意：必须带 X-App-Id 切到目标子系统库（appKey=cfuqr1 → db_cfuqr1）
curl -s -X POST "http://127.0.0.1:8080/api/lc/data-service/{编码}" \
  -H "Content-Type: application/json" -H "X-App-Id: cfuqr1" \
  -d '{"id":"341100313526276096"}'
```

> ⚠️ **凭据安全**：curl 等验证命令一律禁止携带账号密码（如 `-u 账号:密码`、URL 内嵌 `user:pass@`）；数据库命令行禁止 `-p密码` 明文写法，改用环境变量（如 `MYSQL_PWD`）注入。

**⚠️ 坑**：不带 `X-App-Id` 会走主库（base-ry），查不到子系统数据服务，报"未找到编码"。

---

## 十一、页面改造工作内容与工作步骤

页面改造是指从在线低代码平台下载页面 Vue 文件后，在本地 IDE 环境中基于 AI 工具完成页面内容与功能开发的完整过程。页面改造与数据服务接口开发（第七章）配合执行：改造过程中先按"第一阶段 → 第二阶段"流程设计并落地数据服务接口，再完成前端页面改造。

### 11.1 第一步：从网站下载 Vue 文件

**工作内容**：
1. 在平台"页面管理/页面源码"中找到目标页面，导出下载 `*.vue` 文件；
2. 确认下载文件与页面详细设计说明一致（页面名称、页面编码对应）；
3. 记录页面信息：页面 ID（`sys_lc_page_source.id`）、页面编码（`page_code`）、页面名称、所属模型表，供后续开发与文档使用。

**规范**：
- 必须下载最新已发布的页面源码，禁止基于过期版本开发；
- 下载后检查文件完整性（应包含 `<template>`、`<script>`、`<style>` 三部分）；
- 保留下载的原始文件备份，便于改造前后对比。

### 11.2 第二步：放置 Vue 文件

**工作内容**：
- 目标目录：任务文件 `outputDir` 字段指定的输出目录（`{output-dir}/{main|appKey}`，主应用为 `main`，子系统为其 `appKey`），**不再使用** `huidiandian-ui\src\views\pc\dynamic\`；**禁止写入 original（原 Git 仓库）目录**；
- 组织方式：在输出目录下按页面所属模型（业务表）建子目录，目录名与模型表名一致（如 `lc_jgjcxx\`、`lc_ndrwzbwcqk\`），文件名为页面编码（如 `bxjgjcsjbsgzt_jgjcxx.vue`）；
- 子目录不存在时新建（仅在输出目录内新建，禁止在 original 目录内新建），同一页面的关联文件（弹窗组件等）放置于同一目录。

### 11.3 第三步：使用 AI 工具开发页面

**工作内容**：
1. 向 AI 提供页面详细设计说明、页面所属子系统/模块、页面 Vue 文件、页面涉及的模型表/字段元数据；
2. AI 按照本规范流程执行：第一阶段分析数据服务接口 → 第二阶段（需求分析、选择模块、选择字段、设置关联条件、编写 SQL、调用数据服务接口、测试）完成页面功能开发；
3. 开发完成后人工复核关键逻辑与数据绑定。

**页面改造约束（红线）**：
- **仅前端改造、不动后端代码**：只修改前端 Vue 文件，**严禁修改任何后端 Java 代码**；复杂业务逻辑一律通过自定义数据服务接口（`sys_lc_data_service`）实现；
- **静态转动态（核心任务）**：下载的页面以 AI 生成的静态页面为主，改造的核心是**设计并落地自定义数据服务接口**，将页面中的硬编码数据、Mock 数据、静态数组替换为数据服务接口动态获取与处理，实现静态转动态；
- **页面展示结构保留**：页面 `<template>` 整体结构与组件骨架保留，不推翻页面布局；视觉样式（CSS/色值/圆角/阴影/间距/字体/渐变/动画/边框/留白）与页面展示排版结构（模块布局/卡片排布/分栏/组件顺序/表格表单展示形式/区块分割/弹窗布局/内容分组）可按需调整；
- **代码改动最小化**：不冗余重构 DOM 结构，仅调整排版结构与样式；
- **不动数据结构**：不新建表、不新建字段、不修改表结构；发现表结构问题先询问确认。

**AI 提示词要素**（开发提示词应包含）：
- 页面基本信息：页面编码、页面名称、所属子系统/模块、所属模型表；
- 页面详细设计说明原文；
- 页面功能点清单（本次改造要实现的功能）；
- **静态转动态要求**：识别页面中的硬编码/Mock 静态数据源，设计自定义数据服务接口并完成替换；
- 硬性约束：遵守本 skill 的开发流程、页面改造红线、SQL 编写规范。

### 11.4 第四步：生成页面改造说明文档

在输出目录 `{outputDir}/doc/` 下生成当前 Vue 页面的改造说明文档（`outputDir` 见任务文件字段，即 `{output-dir}/{main|appKey}`；**禁止写入 original（原 Git 仓库）目录**）。

**文档命名**：`{outputDir}/doc/<页面名称>改造说明.md`（如 `{outputDir}/doc/报送工作台改造说明.md`）。

**文档应包含的内容**：

| 章节 | 内容 |
| :--- | :--- |
| 页面基本信息 | 页面名称、页面编码、页面 ID、所属模块/模型表、数据库（appKey）、改造日期、改造人 |
| 改造内容概述 | 本次改造的页面功能点清单与改造目标（功能点 改造前→改造后） |
| 数据服务接口清单 | 新增/修改的接口（编码、名称、类型、功能说明），与页面功能点的对应关系 |
| 接口分析明细 | 每个接口的功能需求说明、相关模块、相关字段、关联条件、SQL 语句、参数 JSON |
| 静态转动态改动说明 | 识别并替换了哪些静态数据源，修改了哪些页面区域（HTML/JS），接口调用方式与示例代码 |
| 测试记录 | 测试结果、通过情况、遗留问题 |
| 需要执行的 SQL | 见第五步（含清缓存方式：脚本调用，禁明文密码） |

### 11.5 第五步：生成需要执行的 SQL 文件

**SQL 文件规范**：
- 保存位置：输出目录 `{outputDir}/sql/`（`outputDir` 见任务文件字段，即 `{output-dir}/{main|appKey}`；**禁止写入 original（原 Git 仓库）目录**）；
- 命名规则：`insert_<模型表名>_<功能>_<动作>.sql`，如 `insert_bxjgxcxxjdbsgzt_xttdqk_relate.sql`；
- 文件内容包含：
  1. 数据服务接口 INSERT 语句（`sys_lc_data_service`，字段：`id`、`name`、`code`、`type`、`page_id`、`custom_sql`、`req_params_json`、`res_params_json`、`status`、`create_time`、`remark` 等），推荐使用 `WHERE NOT EXISTS` 幂等写法；
  2. 接口已存在时执行 UPDATE 修正的兼容语句（按 `code` 更新 `custom_sql` 等）；
  3. 雪花 ID 生成说明：`SELECT UUID_SHORT();`（每个接口一个唯一 ID）；
  4. 文件头部注释：接口用途、关联页面、调用方式；
  5. 注明"必须清除 Redis 缓存"的方式：优先写脚本调用 `bash .claude/skills/lowcode-static-to-dynamic/scripts/clear-dataservice-cache.sh {appKey} {code}`（凭据在 `.redis-config`，不暴露密码）；确需直接命令时按 10.2 逐条 DEL/循环写法、**禁止携带 `-a`/`-p` 明文密码**；
- 脚本可重复执行（含存在性判断或注释说明），执行前确认 `page_id` 已替换为实际页面 ID；
- 执行完成后需**清除 Redis 数据服务缓存**（见 10.2），前端方可正常调用。

**SQL 文件示例结构**：

```sql
-- 数据服务：查询报送进度关联的采购计划ID列表
-- 用途：bxjgndgzjhbsgzt_3432_0.vue 从中间表获取已关联的产品ID
-- 调用方式：POST /api/lc/data-service/bxjgndgzjhbsgzt_zycgjh_relate_query

INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `page_id`, `custom_sql`, `req_params_json`, `res_params_json`, `status`, `create_time`, `remark`) 
VALUES (
  323310373891608581,  -- ⚠️ 使用 SELECT UUID_SHORT() 生成的唯一雪花ID
  '报送进度-查询产品关联关系', 
  'bxjgndgzjhbsgzt_zycgjh_relate_query', 
  '2', 
  323310373891608576,  -- ⚠️ 替换为实际 page_id
  'SELECT relate_id, field_name FROM sys_lc_data_relation WHERE main_table = ''lc_jcxxtbjd'' AND main_id = :main_id AND field_name = ''zycgjh''',
  '[{"name":"main_id","type":"Long","required":true,"description":"报送进度ID（lc_jcxxtbjd.id）"}]',
  '[]',
  '0',
  NOW(),
  '从中间表查询已关联的产品ID'
);

-- 接口已存在时：按 code 修正 SQL
UPDATE sys_lc_data_service SET
  custom_sql = 'SELECT relate_id, field_name FROM sys_lc_data_relation WHERE main_table = ''lc_jcxxtbjd'' AND main_id = :main_id AND field_name = ''zycgjh'''
WHERE code = 'bxjgndgzjhbsgzt_zycgjh_relate_query';
```

---

## 十二、产出物清单（每次改造必须全套输出）

| 阶段/步骤 | 产出物 | 落库位置 |
| :--- | :--- | :--- |
| 第一阶段 | 数据服务接口清单（名称 + 功能说明） | `sys_lc_data_service`：`name`、`remark` |
| 第二步-第一步 | 功能需求说明 | `sys_lc_data_service.requirement_desc` |
| 第二步-第二步 | 相关模块（数据表清单） | `sys_lc_data_service.requirement_desc`（或 `remark`） |
| 第二步-第三步 | 相关字段清单 | `sys_lc_data_service.requirement_desc` |
| 第二步-第四步 | 关联条件说明 | `sys_lc_data_service.requirement_desc` |
| 第二步-第五步 | 完整 SQL | `sys_lc_data_service.custom_sql`（`sql_text`） |
| 第二步-第六步 | 页面改造代码（HTML + JS） | 前端文件 `vue_source` |
| 第二步-第七步 | 测试通过 | — |

**每次改造必须全套输出的文件**（一律写入输出目录 `{outputDir}/`，禁止写入 original（原 Git 仓库）目录）：
1. **数据服务落库 SQL**：`{outputDir}/sql/insert_{模型表}_{功能}_{动作}.sql`
   - INSERT（含 `WHERE NOT EXISTS` 幂等）+ UPDATE 兼容
   - 文件头注明"必须清除 Redis 缓存"的方式（脚本调用 `clear-dataservice-cache.sh`，凭据在 `.redis-config`，禁止明文密码命令）
2. **改造说明文档**：`{outputDir}/doc/{页面名称}改造说明.md`（结构见 11.4）
3. **接口定义 JSON**：`req_params_json` 完整字段
4. **自查清单**：未改后端/未改表结构/template骨架保留/字典value为节点ID/`IFNULL`判空/无自带LIMIT/ORDER BY确定列/`del_flag='0'`/清缓存（脚本方式）/产出物无明文账号密码/**每条查询 SQL 都有查询范围过滤维**（个人数据带用户、主体数据带主体 ID、子模块列表走中间表）/**先写后查与定时更新已同时产出写入接口与前端触发代码**

---

## 十三、常见问题与避坑指南

| 问题现象 | 原因 | 解决方案 |
| :--- | :--- | :--- |
| 执行 SQL 报 `BadSqlGrammarException` | 动态参数传表名/字段名，或 ORDER BY 引用不存在的物理列 | 固定信息硬编码；排序改用确定存在的列（优先中间表字段） |
| 改了 SQL 不生效，返回旧结果 | Spring Cache 缓存旧 SQL | 清除 Redis `{appKey}:{appKey}:lcDataServiceCode::{code}` |
| 关联字段查不到（返回 null） | 相关字段走中间表，主表字段恒 NULL、被清空 | 从 `sys_lc_data_relation` 子查询关联（结构见 2.1.1） |
| 关联字段多选值错乱/顺序不对 | 中间表多行 `relate_id` 未按需汇总或未按 `sort_order` 排序 | 多选用 `GROUP_CONCAT(relate_id ORDER BY sort_order)` 汇总；查名称时 JOIN 目标表按 `sort_order` 排序 |
| 主模块详情页子模块列表为空 / 串数据 /「XX列表加载失败」 | 子模块列表 SQL 查了全表，未走 `sys_lc_data_relation` | 按 §1.1 CRITICAL：经中间表 `main_table`+`main_id`+`field_name`（或反向 `relate_table`+`relate_id`）过滤后再 JOIN 子表；追问时优先修该 SQL |
| 笔记/讨论/记录列表显示了别人或别的课程的数据 | SQL 只有 `del_flag='0'`，漏掉需求「查询范围」的过滤维 | 按 §9.8 模板一补 `user_id`/主体 ID 条件与入参；前端参数缺失时不发请求 |
| 页面只会查、进度不动 / 进入页面没生成记录 | 业务规则只做了查询接口，漏数据处理类接口与前端触发 | 按 §9.8 模板二（先写后查）、模板三（定时更新+封顶）补 INSERT/UPDATE 接口与 `setInterval`、停止条件 |
| 空查询返回 0 行 | 参数补 NULL 后 `:param=''` 为 NULL | 判空用 `IFNULL(:param,'')=''` |
| 分页错乱/`LIMIT NULL` 报错 | SQL 自带 LIMIT 与引擎冲突 | 查询 SQL 不写 LIMIT |
| 字典存中文/数字而非节点ID | 原页面硬编码选项值 | 从 `categoryTree/tree` 加载，value=节点ID |
| 清除绑定后界面不刷新 | 回显只在有值时赋值 | `loadCourseInfo` 无条件重置绑定状态 |
| 章节 `"0"` 显示为"是" | `"0"` 字符串是 truthy | 用 `isTrue()` 兼容函数判断 |
| 接口 404/未找到配置 | 未带 `X-App-Id` 走错库 | curl 带 `X-App-Id: {appKey}` |
| 前端调用接口返回 404 | 服务编码错误或缓存未刷新 | 核对 `code` 与前端 URL 一致；刷新数据服务缓存；重启后端 |
| 查询返回空数组 | 参数 `main_id` 不匹配，或中间表无关联数据 | 确认主记录存在；检查 `sys_lc_data_relation` 数据；查看后端日志 |
| 新增记录后列表不刷新 | 前端保存成功后未重新加载列表 | 在保存成功回调中重新调用列表查询接口 |
| 分页查询结果异常 | 引擎自动追加 `LIMIT/OFFSET` 时与自定义 SQL 冲突 | 自定义查询 SQL 中不要自带分页语句 |
| 需要新增字段/表 | 表结构未覆盖需求 | **停下，先询问确认**，获得同意后再执行，严禁擅自改结构 |
| SQL 入参失效/参数被误替换 | 表/子查询别名以字母 `t` 结尾（如 `latest`、`result`、`main_t`），或**表名本身以 `t` 结尾且裸用 `表名.列`**（如 `lc_report.xxx`），被引擎 `t.` 正则误判为物理列引用 | 别名禁止以 `t` 结尾，改用 `agg_row`、`sub_q`、`tbl`、`main_tbl`、`u`；表名以 `t` 结尾必须加不以 `t` 结尾的别名再引用 |
| 跳转目标 404/空白页 | 硬编码/臆造目标页面路径（含臆造 `list`/`form` 系统页编码拼 `/dynamic/{表名}/list`），系统无该页面 | 从 `sys_lc_page_source` 查询确认：优先跳目标模块 AI 动态页面（`page_type='dynamic'`），无 AI 页面才跳系统生成页面；匹配不到则中断提示用户 |
| 列表页「新增/修改/查看」入口跳错页面 | 误跳本模块管理列表页（如 `kcglgl_6926_0`）或臆造 `list` 编码 | 增/改/查入口一律跳本模块表单/详情类页面：优先 AI 数据详情页（`page_type='dynamic'` 名称含“详情”），无则跳系统 `form` 页（`page_code='form'`） |
| 执行后页面仍有区域保持静态内容（数据不随库变化） | 静态数据点识别不全（漏 v-for 常量数组/下拉选项/图表/tab/公告/弹窗描述等区域）、无编号跟踪、收尾未全量复查 | 按 9.0 形态清单穷举识别并编号（S1…），第六阶段逐点替换核销，第九阶段第五步全量复查确认零残留（UI 固定文案除外） |
| 产出物/日志出现明文密码或连接串 | 执行命令直接携带 `-a`/`-p`/`-u` 明文凭据，或把本机配置连接串写进文档 | 凭据仅用于连接，禁止输出；清缓存一律用脚本（凭据在 `.redis-config`）；命令凭据改用环境变量 |

---

## 十四、批量处理执行清单（每个页面依次执行）

- [ ] 1. 确认页面基本信息（`sys_lc_page_source`）+ 子系统库（`sys_app`）
- [ ] 2. 元数据调研：模型表/字段/字典/关联字段/实际存储格式
- [ ] 3. 识别静态数据点，规划数据服务接口清单
- [ ] 4. 设计接口（需求分析/模块/字段/关联条件/SQL/参数JSON）
- [ ] 5. 编写并验证 SQL（数据库直查 + curl 带 appKey 验证）
- [ ] 6. 前端改造：字典动态化/数据服务绑定/关联回显/布尔判断
- [ ] 7. 生成落库 SQL（幂等 INSERT+UPDATE）+ 执行
- [ ] 8. **清除 Redis 数据服务缓存**
- [ ] 9. curl 验证接口返回正确
- [ ] 10. 生成改造说明文档
- [ ] 11. 静态内容零残留复查（对照 9.0 清单全量排查模板/脚本，见十五第九阶段第五步）+ SFC 编译验证 + 测试记录
- [ ] 12. 输出变更清单（改动文件 + 落库 SQL + 文档）

---

## 十五、页面改造分区域执行流程（AI 执行提示词）

> **适用场景**：对从在线低代码平台下载的 Vue 页面进行"静态转动态"改造。下载页面以 AI 生成的静态页面为主，页面数据为硬编码 / Mock 静态数据。本提示词引导 AI 按阶段、分步骤完成页面改造：页面分析与准备 → 数据服务接口开发 → 各区域数据绑定 → 业务规则补全 → 链接地址修正 → 自动化测试，将页面静态数据源替换为数据服务接口动态获取与处理。
>
> **执行方式**：针对每个前端文件，按"第一阶段 → 第九阶段"依次执行，每个阶段的产出结果及时记录，供后续阶段使用。

### 执行红线（与第三、七、八章一致）

1. **仅前端改造、不动后端代码**：只修改前端 Vue 文件，严禁修改任何后端 Java 代码；复杂业务逻辑（查询、写入、统计、联动、跨表处理等）一律通过自定义数据服务接口（`sys_lc_data_service`）实现。
2. **静态转动态（核心任务）**：将页面中的硬编码数据、Mock 数据、静态数组替换为数据服务接口动态获取与处理。
3. **不动数据结构**：严禁新建表、新建字段、修改现有表结构；发现表结构问题必须先询问确认。
4. **一切以元数据表为准**：表名从 `sys_lc_model_table` 查询确认，字段从 `sys_lc_model_column` 查询确认，字典项从 `sys_category_tree` 查询确认，严禁臆测。
5. **改动最小化**：只修改目标前端文件，不重构无关代码，不改动与需求无关的样式与逻辑。
6. **页面展示结构保留**：`<template>` 整体结构与组件骨架保留，视觉样式与排版结构可按需调整。
7. **代码风格**：前端遵循项目既有 Vue3 写法与组件使用规范（Element Plus、`request` 封装、`ElMessage`/`ElMessageBox` 提示）。

### 第一阶段 页面分析与准备

#### 第一步：页面基本信息获取
分析当前 Vue 页面，确认页面编码、页面名称、所属子系统/模块、所属模型表（表名从 `sys_lc_model_table` 查询确认）。
产出结果：记录页面基本信息（页面编码、页面名称、页面 ID、模型表名）。

#### 第二步：页面区域划分
通读页面源码，将页面划分为以下区域并逐一标记位置：
1. 动态数据列表区域（表格、卡片、树形、统计列表等）；
2. 动态数据表单区域（新增/编辑/查看弹窗、表单卡片等）；
3. 页面判断区域（v-if / v-show 条件、按钮显隐、字段联动等）；
4. 剩余静态内容区域：按 9.0 静态数据点形态清单逐项对照识别（硬编码数据、Mock 数据、静态数组、v-for 遍历脚本常量数组渲染的列表/标签/选项、写死的下拉选项与图表数据、tab/统计/公告等非表格数据区、详情描述与弹窗/抽屉中写死的字段值等），凡展示「业务数据值」的位置均须标记；仅页面标题、按钮文字、表头 label、提示文案等 UI 固定文案不算静态数据点。
产出结果：记录各区域清单及对应的模板/脚本位置；其中第 4 类须输出**静态数据点编号清单**（每个点编号 S1、S2、…，标注所在模板行/脚本位置与展示内容，宁多勿漏，供第六阶段逐点替换、第九阶段复查核销）。

#### 第三步：元数据确认
对每个区域涉及的业务，从 `sys_lc_model_table` 查询确认表名，从 `sys_lc_model_column` 查询确认字段名与字段说明，从 `sys_category_tree` 查询确认选择类字段的字典选项。
产出结果：记录各区域涉及的表、字段、字典信息。

### 第二阶段 数据服务接口开发

针对各阶段识别出的每个静态数据点，设计并开发对应的数据服务接口（详细步骤与第七章九步一致）。

#### 第一步：需求分析
分析每个数据点需要的数据服务接口：明确接口类型（查询类：SELECT；数据处理类：INSERT / UPDATE / DELETE）、功能目标（解决页面上哪个静态数据点）、功能要点（入参、要查/要改的内容、结果如何被页面使用）。
产出结果：记录每个接口的类型与功能说明（写入 `sys_lc_data_service` 的 `name`、`remark`）。

#### 第二步：选择模块
从 `sys_lc_model_table` 查询确认接口涉及的数据表；涉及"主表 + 关联子表"结构的，确认 `sys_lc_data_relation` 中间表使用方式。
产出结果：记录每个接口涉及的相关模块（数据表清单）。

#### 第三步：选择字段
从 `sys_lc_model_column` 查询相关表字段；页面展示哪些字段就查询哪些，**不 SELECT \***；需要显示字典名称的字段联表查询 `sys_category_tree` 取 `node_name` 作为 `别名 + Name`（如 `category_idName`）。
产出结果：记录每个接口涉及的相关字段。

#### 第四步：设置关联条件
明确表间关联字段（外键、`relate_id`、`main_id`、字典 `id` 等）与关联类型（`LEFT JOIN` / `INNER JOIN`）；中间表关联条件固定为 `main_table` + `main_id` + `field_name` + `relate_id`。
产出结果：记录每个接口的关联条件。

#### 第五步：编写 SQL
根据前四步分析编写完整 SQL，遵循第八章规范：
1. 入参使用 `:参数名` 命名参数写法（非 `#{param}`、非 `${}` 拼接），并声明参数名称、类型、是否必填与说明；
2. 固定已知的表名、字段名（如 `main_table='lc_jcxxtbjd'`）直接在 SQL 中硬编码，避免动态参数传表名/字段名导致 `BadSqlGrammarException`；
3. 避免在 ORDER BY 中使用可能不存在的物理列（如 `create_time`），优先使用确定存在的字段（如中间表 `sort_order`）排序；
4. 业务表查询统一加 `del_flag = '0'` 条件；
5. 字典翻译使用 `LEFT JOIN sys_category_tree cat ON t.xxx_id = cat.id AND cat.category_type='lc_表_字段'`，并 `AS xxx_idName`；
6. 查询 SQL 不写自带分页语句（引擎自动追加 LIMIT/OFFSET）。
产出结果：每个接口的完整 SQL 语句（写入 `sys_lc_data_service` 的 `custom_sql` / `sql_text`），并以 SQL 脚本落库（执行后刷新数据服务缓存）。

### 第三阶段 数据动态数据列表

#### 第一步：动态数据列表区域获取
分析当前 Vue 页面存在的动态数据列表区域（表格、卡片、树形、统计列表等）。
产出结果：记录多个动态数据列表区域及对应位置。

#### 第二步：动态数据列表区域模块字段分析
对每个动态数据列表区域分析涉及到的表信息。
产出结果：分别记录每个动态数据列表区域对应的模块和对应的模块字段信息。

#### 第三步：数据服务分析获取
分析第二阶段中生成的数据服务是否已存在可以使用的数据服务，不存在则将表和字段信息根据第二阶段生成对应数据服务。
产出结果：记录每个数据动态列表对应的数据服务。

#### 第四步：数据绑定
根据记录的数据服务，在 JS 区域实现相关逻辑（单表列表用 `GET /lowCode/data/{表名}/list`，关联列表用数据服务接口 `POST /api/lc/data-service/{服务编码}`）。
产出结果：自动加载数据列表数据，列表展示数据服务中获取的数据，添加、修改、删除后重新加载列表数据。

### 第四阶段 动态数据表单

#### 第一步：表单区域获取
分析当前 Vue 页面存在的表单区域（新增/编辑/查看弹窗、表单卡片等）。
产出结果：记录多个表单区域及对应位置。

#### 第二步：区域模块字段分析
对每个表单区域分析涉及到的表信息。
产出结果：分别记录每个表单区域对应的模块和对应的模块字段信息。

#### 第三步：数据服务分析获取
若单表已明确数据编号，可以使用通用接口获取数据绑定（`GET /lowCode/data/{表名}/{id}`）。
多表单数据，分析第二阶段中生成的数据服务是否已存在可以使用的数据服务，不存在则将表和字段信息根据第二阶段生成对应数据服务。
产出结果：记录每个动态数据表单对应的数据服务。

#### 第四步：数据绑定
根据记录的数据服务，在 JS 区域实现相关逻辑（回显用 `Object.assign(form, row)`，提交用 `POST/PUT /lowCode/data/{表名}[/{id}]`，附件等特殊字段注意 JSON 序列化/反序列化）。
产出结果：自动加载数据表单数据。

### 第五阶段 页面判断

#### 第一步：页面判断区域获取，逻辑分析
分析当前 Vue 页面存在的页面判断区域（v-if / v-show 条件、按钮显隐、字段联动、状态切换等）。
产出结果：记录多个页面判断区域。

#### 第二步：区域模块字段分析
对每个页面判断区域分析涉及到的表信息。
产出结果：分别记录每个表单区域对应的模块和对应的模块字段信息。

#### 第三步：判断逻辑调整
根据模块、字段信息，调整页面判断逻辑为真实数据内容。
产出结果：修改判断逻辑为真实的页面判断逻辑。

### 第六阶段 Vue 文件代码改造（剩余静态内容动态化）

#### 第一步：剩余静态内容区域标记（全量识别、编号）
对照第一阶段第二步的静态数据点编号清单，并按 9.0 形态清单**逐段通读 `<template>` 与 `<script>`**，找出**所有**数据类静态内容点（含常见遗漏点：v-for 遍历脚本常量数组的列表/标签/选项、写死的下拉选项与图表 series 数据、tab/统计卡/公告/待办等非表格数据区、详情弹窗/抽屉/描述列表中写死的字段值、模板插值与静态文本中写死的人名/单位/时间/数量/状态等），编号登记（S1、S2、…，注明所在位置），宁多勿漏；UI 固定文案（页面标题/按钮文字/表头/label/提示语）不是静态数据点，不得改动。
产出结果：静态数据点编号清单（编号、所在位置、展示内容、类型）。

#### 第二步：区域模块字段分析
对每个编号静态数据点分析涉及到的表和字段信息。
产出结果：分别记录每个静态点对应的模块和对应的模块字段信息。

#### 第三步：数据服务分析获取
分析第二阶段中生成的数据服务是否已存在可以使用的数据服务，不存在则将表和字段信息根据第二阶段生成对应数据服务。
产出结果：记录每个静态点涉及的数据服务。

#### 第四步：数据绑定
根据记录的数据服务，在 JS 区域实现相关逻辑：删除写死的 Mock 数据、静态数组、硬编码业务值，替换为数据服务接口或通用接口调用返回的数据（含空数据处理）。
产出结果：逐点完成替换（如 S1 → 数据服务编码 xxx、S2 → 通用接口 xxx），登记每个编号静态点的替换结果。

#### 第五步：替换结果核销（防止遗漏）
对照第一步编号清单逐项核对：每个静态点均已替换为接口动态获取，或确属 UI 固定文案而标注“保留静态（UI 文案）”；**存在未处理的静态点不得进入下一阶段**。
产出结果：静态数据点全部核销完成，无一遗漏。

### 第七阶段 业务规则

#### 第一步：业务规则提取
分析当前 Vue 页面及页面详细设计说明中存在的业务逻辑，提取页面隐含的业务规则，常见类型包括：
1. 存在性判断类：查询数据是否已存在，没有则写入（如"无记录自动创建""唯一性校验"）；
2. 联动更新类：修改数据后同步更新其他表信息（如状态流转、汇总数据更新、关联表字段同步）；
3. 计算汇总类：统计、累加、比率等自动计算规则；
4. 约束校验类：重复提交校验、必填约束、数据一致性校验等；
5. 触发动作类：保存/删除/导出/切换等操作后触发的后续业务动作；
6. 定时更新类：页面停留期间按固定间隔更新某字段（如学习进度每 30 秒累加），含公式、上限与达上限后的停止条件。
产出结果：记录页面存在的业务规则清单。

#### 第二步：业务规则分析
对每条业务规则分析：触发时机（页面加载/保存/删除/导出/切换/每 N 秒等）、执行顺序（先写后查 / 仅查 / 先判后写）、涉及的表与字段、需要的处理逻辑（前端判断或数据服务实现）。
产出结果：记录每条业务规则对应的触发点与涉及模块字段。

#### 第三步：补全数据服务
分析第二阶段及第三~六阶段已生成的数据服务是否覆盖业务规则需求，未覆盖的根据业务规则生成对应数据服务接口（查询类用于校验判断，数据处理类用于写入/更新/联动）。

**⚠️ 阻断条件**：存在性写入类、定时更新类规则**必须**有对应的数据处理类接口（INSERT/UPDATE）；只产出查询类接口视为未覆盖，禁止进入第八阶段。实现模板见 §9.8。
产出结果：记录补全的数据服务接口清单。

#### 第四步：业务规则实现
在 JS 区域实现业务规则逻辑：在对应操作成功后调用数据处理类接口，失败有兜底提示；删除页面中写死的业务模拟逻辑，替换为真实数据服务调用。
产出结果：业务规则基于真实数据生效。

### 第八阶段 链接地址

#### 第一步：页面地址规则说明
说明系统中各模块页面地址规则，包括两部分：
1. **模块基础页面**（模块节点下的页面）。跳转地址选择优先级：**AI 推荐/编写的动态页面 ＞ 系统生成的 list/form 页面 ＞ 通用数据管理页面**（左侧菜单各模块下均有 AI 推荐/编写的动态页面，跳转应优先选择；页面类型判定见第三步）：
   - **AI 动态页面**（`sys_lc_page_source.page_type='dynamic'`：AI 推荐或编写、IDE 二次开发的自定义页面，页面编码为真实业务语义编码，形如 `kcglgl_6926_0`、`bxjgxcxxndysbsgzt_cgzbqk`；**不是** `list`/`form`）：
     - PC 端路由：`/dynamic/{模型表名}/{页面编码}`（模型表名如 `lc_kc`，页面编码如 `kcglgl_6926_0`）；
     - 移动端路由：`/mobile/dynamic/{模型表名}/{页面编码}`；
     - 工作模式前缀：`/dev`（开发者模式）、`/user-mode`（用户模式）、`/portal`（门户模式），拼接为 `/{前缀}/dynamic/...`；
     - 子应用前缀：`/app/{appKey}`，拼接为 `/app/{appKey}/dynamic/...`（如 `/app/nlqp2t/dynamic/lc_kc/kcglgl_6926_0`）；
     - 本地文件位置（输出目录）：`{outputDir}/{模型表名}/{页面编码}.vue`（`outputDir` 见任务文件字段，即 `{output-dir}/{main|appKey}`；主应用为 `main`，子系统为其 `appKey`）；
   - **系统生成页面**（`sys_lc_page_source.page_type='list'/'form'`、`page_code='list'/'form'`：平台为无 AI 页面的模块自动生成的兜底页面，页面名称形如「XXX管理」「XXX - 表单页面」）：
     - 列表页路由：`/dynamic/{模型表名}/list`；表单页路由：`/dynamic/{模型表名}/form`（页面编码固定为 `list`/`form`，**不能凭空拼用**）；
     - **仅在目标模块查询不到 AI 动态页面时使用**（见第三步）。
   - **通用数据管理页面**（模块节点下平台自动生成的标准增删改查页面，最后兜底）：
     - 路由：`/lowCode/data/{模型表名}`（页面编码即模型表名，如 `/lowCode/data/lc_cgzbqk`）；
     - 对应组件：`lowCode/data/{模型表名}/index`；
     - 适用场景：某模块既无 AI 页面、也无 list/form 系统页时的通用列表/编辑/查看操作入口，支持 `GET /lowCode/data/{表名}/list`、`GET /lowCode/data/{表名}/{id}` 等通用 CRUD 接口。
2. **系统自带页面**：
   - `/login` 登录页、`/index` 首页、`/portal` 门户页、`/404` 404 页；
   - 系统管理类：`/system/*`（用户、角色、菜单、字典等）；
   - 低代码管理类：`/lowCode/*`（模型、页面、数据服务等）；
   - 子应用入口：`/app/{appKey}/index`。
产出结果：记录页面地址规则说明。

#### 第二步：页面链接分析
分析当前 Vue 页面中的链接与跳转点：按钮跳转、数据行链接、数据服务接口返回的跳转地址、门户/菜单入口、跳转到模块通用数据管理页面（`/lowCode/data/{表名}`）的入口，以及 `router.push` / `window.open` / `<router-link>` 等跳转写法，逐一核对当前写死的地址。
产出结果：记录页面所有链接点及当前地址。

#### 第三步：链接地址修正
根据地址规则，将页面中的链接修正为真实地址：跳转模块 AI 动态页面时拼接 `/dynamic/{模型表名}/{page_code}` 路由路径与查询参数（如 `mode`、`id`）；目标模块无 AI 页面时才跳转系统生成页面（list/form 页或 `/lowCode/data/{模型表名}`）；跳转系统自带页面时使用固定路径；删除写死的假链接。

**⚠️ 跳转目标必须真实存在（硬性规则）**：涉及跳转到其他页面的功能（点击列表行跳详情、按钮跳转关联页、消息点击跳业务表单等），**禁止硬编码/臆造目标路径**——尤其**禁止臆造 `list`/`form` 等页面编码拼接地址**（如 `/app/nlqp2t/dynamic/lc_kc/list?noLayout=1` 中的 `list` 是系统生成页编码，目标模块未查询到该页面时不能凭空使用）。**左侧菜单各模块下都有 AI 推荐/编写的动态页面（`sys_lc_page_source.page_type='dynamic'`），跳转必须优先选择目标模块的 AI 动态页面；查询不到 AI 页面时，才允许选择系统生成的页面**。必须先从 `sys_lc_page_source` 查询确认系统中真实存在的页面，按以下优先级匹配：
1. **目标模块 AI 动态页面（优先）**：按目标模型定位（从 `sys_lc_model_table` 查表名对应 `model_id`），查询该模型下 `page_type='dynamic'` 且 `page_code NOT IN ('list','form')` 的页面，页面编码必须与查询结果完全一致（形如 `kcglgl_6926_0`、`kcglxqy_6926_1`）；同 `page_category`（同一目录）下的页面优先，再按页面名称/功能匹配（跳「管理/列表/工作台」选名称含"管理"等管理功能页面，跳「详情/查看」选名称含"详情"的页面，跳「表单/新增/编辑」选表单类页面），拼接路由 `/dynamic/{模型表名}/{page_code}`；
2. **系统生成页面（兜底）**：目标模块查询不到任何 AI 动态页面时，才允许选择系统自动生成的页面：`page_type='list'/'form'`、`page_code='list'/'form'`（路由 `/dynamic/{模型表名}/list`、`/dynamic/{模型表名}/form`），或通用数据管理页面 `/lowCode/data/{模型表名}`；
3. **路由核对**：跳转地址确定后与 `sys_lc_page_registry.route_path` 核对（按 `page_code` + `terminal_type` 匹配），以注册表真实路由为准。

**📌 列表页「新增/修改/查看」入口专项规则**：当前改造的列表/管理/工作台页面中，**「新增」「修改/编辑」按钮与「查看/详情」行链接，一律跳转到本模块（当前页面所属模型表，表名见任务文件 `modelTableName` 字段）的表单/详情类页面**，通过查询参数区分操作（新增不带 id；修改/查看携带行 id，参数名以目标页面实际支持为准，如 `mode=add/edit/view` + `id`），**不得跳本模块的管理列表页**（如「课程管理管理」`kcglgl_6926_0`，避免列表跳列表的死循环）。目标页面按以下顺序查找：
1. **本模块 AI 推荐/编写的数据详情页（优先）**：本模块下 `page_type='dynamic'`、名称/功能为详情/表单类（名称含“详情”等，形如「课程管理详情页」`kcglxqy_6926_1`）的页面，路由 `/dynamic/{模型表名}/{page_code}`；
2. **本模块系统生成的表单页（兜底）**：本模块查询不到 AI 详情/表单页时，跳本模块系统生成表单页（`page_type='form'`、`page_code='form'`，路由 `/dynamic/{模型表名}/form`），同样按 id/mode 区分查看与编辑；
3. **跨模块跳转**：页面语义明确要求跳其他模块的表单/详情（如消息/待办跳业务表单、行链接跳关联业务详情）时，在**目标模块**内按同样顺序查找（目标模块 AI 详情/表单页 → 目标模块系统 form 页），禁止跳目标模块的管理列表页。

查询 SQL（`page_code` 必须取自查询结果，禁止自造编码）：
```sql
-- ① 目标模块 AI 动态页面（优先选择；再按同目录/名称功能筛选）
SELECT s.page_code, s.page_name, s.page_type, s.page_function_type, s.page_category, s.terminal_type
FROM sys_lc_page_source s JOIN sys_lc_model_table m ON s.model_id = m.id
WHERE m.table_name = '{目标模型表名}' AND s.page_type = 'dynamic'
  AND s.page_code NOT IN ('list','form') AND s.status = '0';
-- ①-b 列表页「新增/修改/查看」入口专用：仅取本模块 AI 详情/表单类页面（名称含“详情”/“表单”；不带此筛选会混入管理列表页）
SELECT s.page_code, s.page_name, s.page_function_type
FROM sys_lc_page_source s JOIN sys_lc_model_table m ON s.model_id = m.id
WHERE m.table_name = '{目标模型表名}' AND s.page_type = 'dynamic'
  AND (s.page_name LIKE '%详情%' OR s.page_name LIKE '%表单%')
  AND s.page_code NOT IN ('list','form') AND s.status = '0';
-- ② 目标模块系统生成页面（无 AI 页面时兜底：form 页承载增/改/查，list 页仅为列表兜底）
SELECT s.page_code, s.page_name, s.page_type, s.terminal_type
FROM sys_lc_page_source s JOIN sys_lc_model_table m ON s.model_id = m.id
WHERE m.table_name = '{目标模型表名}' AND s.page_type IN ('list','form') AND s.status = '0';
-- ③ 跳转路由核对（真实路由以注册表为准）
SELECT route_path FROM sys_lc_page_registry
WHERE page_code = '{①/②查到的 page_code}' AND terminal_type = 'pc' AND status = '0';
```

若匹配不到任何合适页面，**中断并提示用户确认**（"⚠️ 未找到合适的目标跳转页面"），**不得**使用猜测的路径。
产出结果：页面链接跳转正确。

### 第九阶段 自动化测试

#### 第一步：编译与静态检查
对改造后的 Vue 文件进行编译检查（IDE 报错面板 / 构建命令），确认无语法错误、组件引用正确、无未定义变量。
产出结果：文件编译通过、无语法错误、页面可正常渲染。

#### 第二步：动态数据列表测试
逐一验证各动态数据列表区域：
1. 页面加载后自动请求对应数据服务/通用列表接口，返回 200 且数据正确渲染；
2. 添加、修改、删除操作后重新加载列表，数据与数据库一致；
3. 空数据时列表正确显示空状态，不报错。
产出结果：列表数据加载与增删改刷新正常。

#### 第三步：动态数据表单测试
逐一验证各动态数据表单区域：
1. 编辑/查看时正确加载并回显表单数据（附件等特殊字段正确解析）；
2. 新增/编辑/复制提交后数据正确保存，保存成功有提示并刷新列表；
3. 提交失败有错误提示（`ElMessage.error`）、不产生脏数据。
产出结果：表单加载、回显、提交正常。

#### 第四步：页面判断逻辑测试
验证各页面判断区域：基于真实数据内容，判断条件正确、显示/隐藏逻辑符合预期。
产出结果：判断逻辑符合预期。

#### 第五步：静态内容全量复查（硬性关卡：防止静态残留）
对照第一阶段静态数据点编号清单逐项核销后，**逐段通读改造后的 `<template>` 与 `<script>` 全部代码再做全量复查**，按以下清单排查是否仍有静态数据残留（任何业务数据值必须来自数据服务/通用接口响应或其派生，禁止写死）：
1. 残留的 Mock/静态常量数组：检索 `Mock`、`mock`、`模拟数据` 等字样与写死的数组定义（`const xxxList = [...]`、`tableData = [...]`、`xxxOptions = [...]` 等直接赋值），删除后不再被引用的废弃静态变量一并清理；
2. 模板 `v-for` 遍历脚本常量数组渲染的列表/标签/选项；`{{ }}` 插值与静态文本中写死的人名、单位、日期、数量、状态、比率等业务值；
3. 非表格数据区仍绑定常量：tab/步骤条/统计卡/公告/待办/图表（series 数据）等；
4. 详情弹窗/抽屉/描述列表（el-descriptions）与只读回显中写死的字段值。
**发现任何残留立即回到第六阶段补做替换，再回到本步复查，直至确认零残留**才允许进入下一步；仅页面标题、按钮文字、表头、表单 label、提示文案等 UI 固定文案允许保留静态。
产出结果：静态内容零残留，全部业务数据均由接口动态获取，动态展示正常。

#### 第六步：业务规则与链接跳转测试
1. 业务规则验证：无记录时自动创建、修改数据后联动更新其他表信息、计算汇总正确、重复提交有拦截提示；
2. 链接跳转验证：页面各按钮/行链接跳转到正确地址，携带参数（`mode`、`id`）正确，可正常返回。
产出结果：业务规则生效、链接跳转正确。

#### 第七步：接口与数据库验证
1. 浏览器开发者工具 Network 面板观察请求与响应：状态码 200、返回结构与页面使用一致；
2. 数据服务管理后台执行"接口测试"（`executeDataService(code, method, params)`），核对查询结果；
3. 数据库验证：新增/修改/删除后记录正确变更，中间表 `sys_lc_data_relation` 关联关系正确，逻辑删除（`del_flag`）生效。
产出结果：接口返回正确、数据库记录正确。

#### 第八步：边界与异常场景测试
测试空数据、无主记录、重复提交、接口报错、非法参数等场景：页面有兜底提示、不报错、不产生脏数据、不影响其他功能。
产出结果：边界场景处理正常。

#### 第九步：回归验证与测试记录
1. 修复测试中发现的 bug，修复后重新测试受影响功能；
2. 回归确认本次改造不影响页面其他既有功能；
3. 记录测试结果、通过情况与遗留问题，写入页面改造说明文档"测试记录"章节。
产出结果：测试通过、遗留问题已记录。

### 通用接口代码参考（可复用）

**列表（通用接口 `GET /lowCode/data/{表名}/list`）**

```javascript
const getList = async () => {
  const res = await request({
    url: `/lowCode/data/${tableName.value}/list`,
    method: 'get',
    params: { pageNum: 1, pageSize: 10 }
  });
  if (res.code === 200) {
    list.value = res.rows || [];
    total.value = res.total || 0;
  }
};
```

**数据服务调用（`POST /api/lc/data-service/{服务编码}`）**

```javascript
const loadByService = async () => {
  const res = await request({
    url: `/api/lc/data-service/${serviceCode}`,
    method: 'post',
    data: { main_id: recordId.value }
  });
  if (res.code === 200 && Array.isArray(res.data)) {
    list.value = res.data;
  }
};
```

**查看（通用接口 `GET /lowCode/data/{表名}/{id}`）**

```javascript
const loadDetail = async () => {
  try {
    const res = await request({
      url: `/lowCode/data/${tableName.value}/${currentId.value}`,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      const row = res.data;
      if (row.attachment && typeof row.attachment === 'string') {
        try { row.attachment = safeJsonParse(row.attachment); } catch (e) { row.attachment = []; }
      } else if (!row.attachment) {
        row.attachment = [];
      }
      Object.assign(form, row);
    }
  } catch (error) {
    // console.error('加载详情失败', error);
  }
};
```

**修改（新增/编辑/复制，`POST/PUT /lowCode/data/{表名}[/{id}]`）**

```javascript
const onSubmit = async () => {
  if (!formRef.value) return;
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true;
      try {
        const postData = reactive({ ...form });
        if (Array.isArray(postData.attachment)) {
          postData.attachment = JSON.stringify(postData.attachment);
        }
        const isEdit = currentMode.value === 'edit';
        if (currentMode.value === 'copy') {
          delete postData.id;
        }
        const url = isEdit ? `/lowCode/data/${tableName.value}/${currentId.value}` : `/lowCode/data/${tableName.value}`;
        const method = isEdit ? 'put' : 'post';
        const res = await request({
          url,
          method,
          data: postData
        });

        if (res.code === 200) {
          ElMessage.success('保存成功');
          getList();
        } else {
          ElMessage.error(res.msg || '提交失败');
        }
      } catch (error) {
        // console.error('提交失败', error);
      } finally {
        submitLoading.value = false;
      }
    }
  });
};
```

**删除（通用接口 `DELETE /lowCode/data/{表名}/{id或ids}`）**

```javascript
const handleDelete = (row) => {
  const delIds = row?.id || ids.value.join(',');
  ElMessageBox.confirm('是否确认删除选中的数据项？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }).then(() => {
    return request({ url: `/lowCode/data/${tableName.value}/${delIds}`, method: 'delete' });
  }).then(() => {
    getList();
    ElMessage.success('删除成功');
  }).catch(() => {});
};
```

---

**文档版本**：v2.7（新增 9.0 静态数据点判定与识别清单、第六阶段静态点编号核销、第九阶段第五步全量复查硬性关卡，防静态残留；运行库确认优先使用任务文件 `dbConn` 连接信息：后端从 `sys_app` 表获取并内存缓存，同一应用任务直接复用不重复获取；连接信息仅用于连接执行，禁止输出）　**适用项目**：慧点点低代码平台（苏柏亚低代码平台实施）
