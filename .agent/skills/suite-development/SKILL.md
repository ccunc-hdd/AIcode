---
name: suite-development
description: 用于"套件开发"模式（支持全栈套件功能开发，后端数据查询优先使用 SysLcDataService SQL 数据服务，复杂业务逻辑则使用 Groovy 脚本实现）。当用户提出"套件开发"、"进行套件开发"或在对话中涉及模块/页面的完整前后端套件构建时触发。【绝对首步 — 数据库确认优先】：收到指令后第一个动作必须是 G1 目标数据库确认（检测 sys_app；若存在则列出库供用户选择并等待明确确认）。用户未确认目标库前，禁止读取 pageList 开工、禁止查元数据、禁止写 Vue/Groovy/SQL、禁止落盘与执行。确认通过后顺序执行 G0→G2→G3→G4→G5。本技能参考 vue-one-click-write 规范，后端技术选型遵循"简单优先"原则：简单的数据查询/统计/列表展示 → 使用 SysLcDataService SQL 数据服务（轻量、无需编译、声明式）；当 SQL 数据服务无法满足需求（多表写操作、事务控制、复杂计算、条件分支逻辑）时，AI 可自由且规范地编写 Groovy 后端脚本（利用 GroovyScriptExecutor 引擎动态编译执行，通过 SpringUtils 注入 JDBC 及各类 Service Bean 实现数据库操作与业务逻辑），Groovy 脚本开发需遵守安全沙箱白名单约束。同时支持单页与批量构建（解析 pageList.md），前端界面落盘（无自定义组件限制，可自由使用 Element Plus 及各类自定义组件包含 lc-* 组件；分类树取值用 label/id，列表选项列必须 getLabel 转文本），SQL 脚本必须完整可执行（vue_source 含完整页面内容、INSERT 含完整 custom_sql 与 req_params_json）并自动执行落库，以及生成 lowCodeComponents/ 目录下的组件抽离思路文档。
---

# 套件开发 Skill 指引 (suite-development)

本 Skill 指导 AI 在套件开发环境下，进行**全栈套件功能编写与集成**。后端技术选型遵循**"简单优先"原则**：简单的数据查询/统计/列表展示**优先使用低代码数据服务（`SysLcDataService`）**，仅当数据服务 SQL 无法满足需求（多表写操作、事务控制、复杂计算、条件分支逻辑）时，才编写 **Groovy 后端脚本**（通过平台 `GroovyScriptExecutor` 引擎动态编译执行，利用 `SpringUtils.getBean()` 获取 `JdbcTemplate`、`SysLcDataServiceService` 等 Spring Bean 完成数据库操作与业务逻辑）。

---

## 🚨 流程强制执行门禁（Mandatory Gates — 最高优先级，必须逐项通过）

> **[CRITICAL]** 以下门禁是**强制检查点**，AI **在进入每个步骤前必须先自检门禁是否通过，未通过则禁止进入下一阶段**。任何 IDE 工具必须严格按序执行，不得跳过。

| 门禁编号 | 触发时机 | 强制执行动作 | 未通过的阻断措施 |
|---|---|---|---|
| **G1** | **流程启动后的绝对第一步（先于一切）** | ① 无条件检测是否存在 `sys_app` 表（**绝对禁止根据 folder_name 格式自主跳过**）；② 未检测到则确认在当前库执行；③ 检测到则连接主应用库查询 `sys_app` 列出可选库/子应用；④ **等待用户明确选择/确认目标数据库后才继续** | **[STOP]** 用户未确认数据库前，**禁止**进入 G0 及之后任何步骤（含读需求开工、查元数据、写 Vue/Groovy、写 SQL、落盘、执行） |
| **G0** | G1 通过后 | ① 检查并读取 `pageList.md`；② 提取目标页面的**功能需求描述段落**（`功能需求说明`列内容） | **[STOP]** 立即终止并提示："⚠️ 未检测到 `pageList.md`！请先在项目根目录创建该文件" |
| **G2** | 编写代码前 | ① **G1 已通过**且已从 `pageList.md` 提取需求；② 已在**用户确认的目标库**中查询元数据白名单（及物理表双重校验） | **[STOP]** 禁止在未确认数据库或未读取 pageList.md 需求前编写任何代码；**严禁参考、模仿或复制任何已有 Vue 页面结构** |
| **G3** | 生成 SQL 前 | ① 所有涉及的表名已通过 `sys_lc_model_table` 确认；② 所有字段名已通过 `sys_lc_model_column`/物理表确认；③ 数据服务主键已生成为 18-19 位雪花 ID；④ **`type` 设为 `'2'`**；⑤ **已准备完整 `custom_sql` 与完整 `req_params_json`（与 SQL 中全部 `:参数` 一一对应）** | **[STOP]** 禁止使用未确认的表名/字段名；禁止 type 默认 `'1'`；禁止 `req_params_json` 为空却存在命名参数 |
| **G4** | 页面落盘后 | ① 数据服务 SQL / Groovy 入库已自动执行；② `lowCodeComponents/` 思路文档已生成；③ **SQL 文件已通过完整性自检：`vue_source` 含完整页面源码、`backend_script` 含完整 Groovy 源码、`custom_sql` 与 `req_params_json` 完整（见约束 7.1 / 7.2 / 7.3）** | **[STOP]** 禁止在 SQL 未入库前宣告"编写完成"；禁止交付残缺 SQL 文件（含占位符 / 外部文件引用 / 空内容） |
| **G5** | 宣告完成前 | ① 已使用浏览器打开页面；② 测试全部通过（有失败项必须先修复再重测） | **[STOP]** 禁止在测试未全部通过前宣告"编写完成"或进入下一个页面 |

> **[ORDER LOCK — 执行顺序铁律]** 门禁顺序固定为：**G1 → G0 → G2 → G3 → G4 → G5**。  
> **收到「套件开发」指令后的第一个动作必须是 G1 数据库确认**；在用户明确确认目标库之前，禁止进入 G0 及之后任何步骤。

### 🔑 关键反模式（Anti-Patterns）— 以下行为绝对禁止

> **[CRITICAL — 最高优先级禁令]**

1. **❌ 禁止参考/模仿已有页面结构**：编写页面时，**严禁**读取、参考、模仿或复制项目中任何已有 Vue 页面（如工作门户、列表页、仪表板等）的 DOM 结构、布局方案和 CSS 样式。**`pageList.md` 中的 `功能需求说明` 列是本页面唯一的 UI 布局与功能需求的权威来源**。

2. **❌ 禁止在数据库未确认时做任何后续步骤**：收到套件开发指令后，**必须先完成 G1 数据库确认**。用户未明确选择/确认目标库前，禁止：读取 `pageList.md` 并开始编码、查询元数据、编写 Vue/Groovy、生成/执行 SQL、落盘文件、浏览器测试。绝对禁止以 `folder_name` 格式或「非子应用」为由跳过！

3. **❌ 禁止跳过门禁 / 乱序执行**：门禁顺序固定 **G1 → G0 → G2 → G3 → G4 → G5**，禁止颠倒（尤其禁止先写代码再确认数据库）。

4. **❌ 禁止交付残缺 SQL**：
   - 禁止 `UPDATE ... SET vue_source = ''`、占位符、注释掉的 UPDATE、或用 `...` 省略正文。
   - 禁止 `INSERT INTO sys_lc_component` 的 `backend_script` 为占位符（`'-- 完整 Groovy 脚本源码见外部文件'`）或空内容。
   - 禁止 SQL 文件中出现「见外部文件」「通过 Python 写入」「仅作记录参考」等描述——**SQL 文件必须是唯一的、自包含的、可直接执行的完整交付物**。
   - 禁止 `INSERT INTO sys_lc_data_service` 缺少 `custom_sql` / `req_params_json` / `page_id` / `type`。
   - 禁止 `req_params_json = '[]'` 或 `NULL`，而 `custom_sql` 中仍存在 `:参数名`。

---

## 核心固定约定（Hard Constraints）

> **[GROOVY SANDBOX COMPLIANCE — 全程贯穿]** 本 Skill 下的所有 Groovy 后端脚本**必须在平台安全沙箱白名单约束内编写**。Groovy 脚本通过 `GroovyScriptExecutor` 引擎动态编译执行，受 `GroovySandboxConfig` 安全沙箱管控（白名单类、禁止反射/命令执行、30s 超时熔断）。可导入的白名单类包括：`java.lang.*`（基础类型）、`java.util.*`（集合类）、`com.huidiandian.common.utils.SpringUtils`（Spring Bean 获取）、`com.huidiandian.common.core.domain.AjaxResult`（响应封装）。**凡涉及 Groovy 脚本，即视为强制安全合规约束，不可选择性遵守。**

1. **后端技术选型：简单优先，数据服务 SQL 先行 (CRITICAL — 与 vue-one-click-write 的核心区别)**：
   * **简单查询 → SysLcDataService SQL 数据服务**：对于简单的数据查询、统计聚合、列表展示等场景，**优先使用低代码数据服务（`SysLcDataService`）**。这是一种轻量、声明式的方式，无需编译，直接编写 SQL 即可。
   * **复杂逻辑 → Groovy 后端脚本**：仅当数据服务 SQL 无法满足需求时——如多表联动写操作、事务控制、复杂计算与条件分支、三方对接、特殊算法——**AI 才编写 Groovy 后端脚本**（通过 `SpringUtils.getBean()` 获取 `JdbcTemplate`、`SysLcDataServiceService`、各类 Mapper 等 Spring Bean，在脚本中直接编写业务逻辑与数据库操作）。
   * **安全沙箱合规**：所有 Groovy 脚本必须遵守平台 `GroovySandboxConfig` 定义的安全沙箱白名单约束。禁止在脚本中使用 `System.`、`Runtime`、`ProcessBuilder`、`Class.forName`、`ClassLoader`、`java.lang.reflect`、`.getClass(`、`Class.class`、`shell`、`eval`、`GroovyShell` 等敏感关键字。
   * **脚本命名规范**：Groovy 脚本方法名使用 lowerCamelCase（如 `queryOrderList`、`createOrder`、`updateStatus`），变量名清晰见名知意，使用 `def` 声明变量。

2. **自定义组件抽离分析与 md 文档落盘（用于后续解耦规划）**：
   * **触发时机**：单个套件页面/功能编写完成或批量套件构建完成后。
   * **分析与汇总**：AI 自动审查生成的 Vue 页面代码，识别高通用复用价值的 UI 区块或交互逻辑。
   * **落盘路径**：**`lowCodeComponents/<page_code>_components_plan.md`**（仅生成思路设计 Markdown 文档，供后续演进参考，无需直接在代码库中实现自定义组件）。

3. **接口选用优先级与后端拓展原则**：
   * **优先级 1：系统自带 API / 既有后端接口**（如通用 CRUD `/lowCode/data/...`、字典、部门、附件等）。
   * **优先级 2：SysLcDataService SQL 数据服务**（简单统计、列表查询、单表视图 — 首选方案，轻量声明式，无需编译）。
   * **优先级 3：Groovy 后端脚本**（仅当 SQL 数据服务无法满足时使用：多表写操作、事务控制、复杂计算、条件分支逻辑、三方对接），通过 `SpringUtils.getBean()` 获取 Spring Bean 编写业务逻辑，由 `GroovyScriptExecutor` 引擎动态编译执行。

4. **前端文件路径与文件夹名称识别规则**：
   * 仅支持位于 `huidiandian-ui/src/views/pc/dynamic/` 路径下的 Vue 页面文件（格式：`huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue`）。
   * `<folder_name>` 识别逻辑同 `vue-one-click-write`：普通表名直接为物理主表名；纯数字 ID 优先按 `category_id` 查 `sys_lc_model_table` 模型表。
   * 路径不符时中断提示："⚠️ 不支持当前文件路径！仅支持 `huidiandian-ui/src/views/pc/dynamic/` 路径下的低代码 Vue 页面文件。"

5. **表模型与字段校验及建表支持**：
   * 优先查库校验 `sys_lc_model_table` 和 `sys_lc_model_column` 字段白名单，禁止凭空臆想表名与字段名。
   * **后端扩展建表**：由于支持后端功能开发，若需要新增物理表，允许编写建表 SQL 并在数据库中创建，或更新 `sys_lc_model_table`/`sys_lc_model_column`。若全库不存在且未规划建表，则按规阻断并提示。

6. **需求描述文件 `pageList.md`**：
   * 默认检索读取项目根目录或工作区的 `pageList.md` 获取页面与套件需求段落；未检测到且未指定时中断提示。

7. **数据服务 SQL 及数据库同步自动执行（CRITICAL — 必须完整可执行）**：
   * 若使用了 `SysLcDataService` 或 Groovy 脚本配置，保存至 `dataServiceSql/<page_code>.sql`。
   * **[CRITICAL — SQL 文件是唯一交付物]** `dataServiceSql/<page_code>.sql` **必须是自包含、可直接在 MySQL 中执行的完整 SQL 文件**。禁止出现占位符、外部文件引用（如「见 xxx 文件」「通过 Python 写入」「仅作记录参考」）、注释掉的 SQL 语句、空内容。`vue_source` 和 `backend_script` 字段必须包含**与本地源文件完全一致的完整源码**（单引号转义为 `''`）。
   * SQL 中 `sys_lc_data_service` 主键 `id` 必须生成 18-19 位 64 位数字雪花 ID (Snowflake ID)，预置 idempotent 清除（`DELETE ... WHERE id = ... AND code = ...`）。
   * **[CRITICAL — 数据服务 type 字段强制使用 '2']** `sys_lc_data_service.type`：**`'1'` = 基于模型配置，`'2'` = 自定义 SQL 查询**。套件开发生成的自定义 SQL 数据服务，**`type` 必须无条件填 `'2'`**，严禁依赖默认值 `'1'`。
   * **[CRITICAL — 数据服务必须绑定 page_id]** `page_id` 必填，必须为当前页 `sys_lc_page_source.id`，严禁 NULL 或错误 ID。
   * **[CRITICAL — 表/子查询别名命名避坑规则]**：绝对禁止使用以字母 `t` 结尾的单词作为表别名或子查询别名（如严禁 `latest`、`result`、`list`），推荐 `agg_row`、`sub_q`、`tbl`。
   * 生成 SQL 后**必须由 AI 自动连接数据库执行**，无需用户手动复制；**执行前必须通过 7.1 / 7.2 / 7.3 自检**。

#### 7.1 页面源码 UPDATE 必须含完整 vue_source（CRITICAL — 零省略）

> **[FORBIDDEN]**：`vue_source = ''` / 占位符（`'TODO'` / `'<完整Vue源码>'`）/ 注释掉 UPDATE / 用 `...` 截断正文 / 只改 `is_customized` 不写源码。

```sql
UPDATE sys_lc_page_source
SET vue_source = '<与本地 .vue 完全一致的完整源码，单引号写成两个单引号>',
    is_customized = '1',
    update_time = NOW()
WHERE page_code = '<page_code>' AND terminal_type = 'pc'
  AND page_category = '<folder_name>';
```

- 引号内必须含完整 `<template>` / `<script>` / `<style>`，与本地 `.vue` 一致。
- 大体积（>10KB）可用 Python pymysql 直接 UPDATE（同样必须写入完整源码，禁止空内容）。

#### 7.2 数据服务 INSERT 必须字段齐全且参数声明完整（CRITICAL）

**强制完整 INSERT 列**：`id, name, code, type, page_id, custom_sql, req_params_json, res_params_json, status, is_cache, is_limit, del_flag, create_by, create_time, remark`

| 列名 | 强制值规则 |
|---|---|
| `custom_sql` | **完整业务 SQL**，禁止空串 / TODO / `SELECT 1` 占位 |
| `req_params_json` | JSON 数组；`custom_sql` 中每个 `:参数名` 必须有对应项 |
| `type` | 固定 `'2'` |
| `page_id` | 真实数字，非 `<page_id>` 占位 |

**`req_params_json` 格式**：
```json
[{"name":"status","type":"String","required":false,"description":"状态筛选，可空"}]
```
- 有 `:参数` 却写 `'[]'` / `NULL` → **不合格**。
- 确实无入参才允许 `'[]'`，并注释「本服务无入参」。

```sql
DELETE FROM sys_lc_data_service WHERE id = 317975196424343552 AND code = 'api_stats_xxx';

INSERT INTO sys_lc_data_service (
  id, name, code, type, page_id,
  custom_sql, req_params_json, res_params_json,
  status, is_cache, is_limit, del_flag, create_by, create_time, remark
) VALUES (
  317975196424343552, '统计概览', 'api_stats_xxx', '2', 317980000000000001,
  'SELECT t.field_a FROM lc_xxx t WHERE t.del_flag = ''0'' AND (IFNULL(:status, '''') = '''' OR t.status = :status)',
  '[{"name":"status","type":"String","required":false,"description":"状态筛选，可空"}]',
  '[]', '0', '0', '0', '0', 'admin', NOW(), '统计卡片'
);
```

#### 7.3 Groovy 组件 INSERT 必须含完整 backend_script（CRITICAL — 零省略）

> **[FORBIDDEN]**：`backend_script = ''` / 占位符（`'-- 完整Groovy脚本源码见 groovyScripts/xxx.groovy'`）/ 注释掉 INSERT / 用 `...` 截断正文 / 外部文件引用。

```sql
DELETE FROM sys_lc_component WHERE component_code = '<page_code>';

INSERT INTO sys_lc_component (
  id, component_code, component_name, category, backend_type, backend_script, owner_app, status, order_num, create_time
) VALUES (
  <雪花ID>, '<page_code>', '<组件名称>', 'data', 'GROOVY',
  '<与本地 .groovy 完全一致的完整源码，单引号写成两个单引号>',
  '<app_key>', '0', 0, NOW()
);
```

- 引号内必须含完整 Groovy 类定义及所有方法，与本地 `groovyScripts/<page_code>.groovy` 一致。
- 单引号转义规则：`'` → `''`（SQL 标准转义）。
- 大体积（>10KB）可用 Python 脚本辅助生成 SQL 文件（同样必须写入完整源码，禁止空内容或外部文件引用）。

```

8. **前端自定义组件无限制 (CRITICAL)**：
   * 前端组件使用没有任何限制，可自由选用 Element Plus、项目通用组件以及低代码 `lc-*` 自定义组件等任何组件。

8.1 **分类树取值格式与列表选项列 id→文本（CRITICAL — 与 vue-one-click-write 对齐）**：
   * 字典/分类选项统一请求 `GET /system/categoryTree/tree?categoryType=表名_字段名`。
   * 返回节点字段为 `CategoryNode`：**展示用 `label`，绑定值用 `id`**（禁止 `name` / `node_name`）。
   * 取值：扁平选项用 `(res.data?.[0]?.children) ? res.data[0].children : (res.data || [])`；树/级联用 `res.data || []`。
   * 模板：`<el-option :label="item.label" :value="item.id" />`；级联 props `{ label: 'label', value: 'id', children: 'children' }`。
   * **列表页**：`select` / `radio` / `checkbox-group` / `cascader` / `tree-select` 列**禁止直接展示存库 id**，必须用 `getLabel(options, row.field)` 转成 `label`（支持树递归、多选数组、JSON 字符串）。备选：SQL 联表 `node_name AS 字段名Name`。

9. **目标数据库确认规则（CRITICAL — G1 关卡，流程绝对首步，严禁跳过）**：
    * **[MANDATORY HARD STOP — 收到指令后的第一个动作]**：AI **必须先完成 G1 数据库确认**，再进行 `pageList.md` 读取、元数据查询、写 Vue/Groovy/SQL 等任何后续步骤。
    * **无条件检测 `sys_app`**：绝对禁止以「非子应用」「folder_name 是表名」等理由跳过。
    * **执行步骤**：
      1. 连接数据库检测 `sys_app` 是否存在（必要时读 `application.yml` 连主库）。
      2. 未检测到 → 确认在当前库执行，记录后进入 G0。
      3. 检测到 → 查询 `sys_app`，**完整展示**子应用名称、`app_key`、库类型、库名、host 等，提示用户选择。
      4. **等待用户明确文字确认**；未确认前不得执行任何下一步。
    * **[STOP GATE]** 只有用户明确确认目标库后，才能使用该库连接执行后续操作。**严禁假设、猜测或使用默认数据库**。
    * 记录所选 `app_key`，供浏览器测试 URL 拼接与数据源路由使用。
10. **新建页面专属样式优化重写规则（仅新建页面执行）**：
    * 当页面所有业务功能（CRUD 接口交互、Groovy 脚本后端、表单、数据服务等）完全编写完成后，**仅针对新建页面（即生成前代码库中不存在该 Vue 文件）**，AI 必须结合页面需求说明，对前端样式进行精细化优化重写与视觉美化。
    * **[CRITICAL — 已有页面禁改样式]** 对于**已存在的旧页面（生成前文件已存在）**，在功能编写完成后，**绝对禁止重写或大幅改动原有样式**，保留已有页面的原始样式风格，避免破坏已有布局。

11. **待办事项与消息提醒特别说明（CRITICAL）**：
    * 当页面需求涉及"待办事项"或"消息提醒"功能时，AI 必须从系统消息表 **`sys_message`** 中查询相关数据，以数据列表形式在页面上展示。列表中的每条消息点击后，跳转至对应业务模块的业务数据表单页面。
    * **[CRITICAL — 仅查询展示，禁做业务操作]** 该功能的实现**仅限于数据查询与列表展示**，**绝对禁止**在页面中实现以下任何功能：
      - 消息的"已读/未读"状态标记或变更
      - 消息的"处理"、"办理"、"审批"等业务流程操作
      - 消息的删除、归档、撤回等数据变更操作
      - 任何与消息处理相关的状态流转逻辑
    * 其本质是一个**只读的消息数据汇总入口**，用户点击某条消息后，系统仅做路由跳转至对应业务表单页面，具体业务处理在目标页面中完成。

12. **页面间跳转地址必须从数据库获取（CRITICAL）**：
    * 当页面中需要实现跳转到其他页面时（如点击列表行跳转详情、消息点击跳转业务表单、按钮跳转关联页等），**绝对禁止硬编码猜测路径**，也**禁止自行拼接** `/dynamic/{表名}/{pageCode}` 后直接使用。
    * **[REQUIRED — 两步查库]** 跳转地址必须按下列顺序从数据库取得：
      1. **先查 `sys_lc_page_source` 定位目标页**：按 `terminal_type`（与当前页一致，通常 `pc`）匹配真实存在的页面；优先级为：
         - 同 `page_category`（同一目录/folder）下的其他页面；
         - `page_code` / `page_name` 含关联关键词（目标模型表名、业务模块名）的页面；
         - 表单/详情页：带 `_form`、`_detail` 后缀或名称含「表单」「详情」的页面。
      2. **再查 `sys_lc_page_registry.route_path` 取真实路由**：用上一步得到的 `page_code` + `terminal_type` +（`model_id` 或 `page_category`）查询注册表，**`route_path` 才是最终写入 `router.push` / `getRoutePath` / `link` 的地址**。
    * **[REQUIRED — 跳转写法]** 前端统一使用 `router.push(getRoutePath(routePath + '?id=' + id + '&mode=view'))` 等形式；子应用前缀由 `getRoutePath`/`getAppPath` 自动补全，**禁止**把 `/app/{appKey}` 写进注册表路径或硬编码进源码。
    * **[EXCEPTION INTERRUPT]** 若 `sys_lc_page_source` 匹配不到目标页，或匹配到了但 `sys_lc_page_registry` 无对应 `route_path`（页面未发布），**必须中断并提示用户**：「⚠️ 未找到合适的目标跳转页面 / 目标页尚未发布注册路由，请确认目标页面是否已创建并发布。」**绝对禁止**退而求其次使用推测路径。

13. **功能按钮权限必须按模型 id 查询角色模块权限（CRITICAL）**：
    * 页面上的新增 / 修改 / 删除 / 查看 / 导入 / 导出 / 下载 / 预览等功能按钮，**必须**按当前业务模块的 `model_id` 控制显隐，**绝对禁止**省略权限控制，也**禁止**用 `v-hasPermi` + `sys_menu.perms`（菜单权限）代替模块权限。
    * **[REQUIRED — 查角色模块权限，不查菜单]** 低代码业务按钮权限存储在 **`sys_lc_model_role`**（角色 × 模型），字段为：`can_add` / `can_edit` / `can_view` / `can_delete` / `can_download` / `can_preview` / `can_import` / `can_export`（1 有权 / 0 无权）。前端标准取法：
      1. 从当前页 `sys_lc_page_source.model_id`（或关联 `sys_lc_model_table.id`）取得 `modelId`；
      2. 调用接口：`GET /lowCode/modelRole/currentUserInfo/{modelId}`（封装：`getCurrentUserPermission(modelId)`，来自 `@/api/lowCode/modelRole`）；
      3. 该接口会合并当前用户所有角色在该模型上的权限并返回 `canAdd` / `canEdit` / `canView` / `canDelete` / `canDownload` / `canPreview` / `canImport` / `canExport`。
    * **[REQUIRED — 写入 Vue]** 在 `onMounted`（或进入页时）拉取权限到 `ref`，按钮用 `v-if` 控制，例如：
      ```js
      import { getCurrentUserPermission } from '@/api/lowCode/modelRole'
      const modelPerm = ref({})
      const modelId = <来自页面 model_id，禁止手写猜测>
      onMounted(async () => {
        const res = await getCurrentUserPermission(modelId)
        modelPerm.value = res.data || {}
      })
      ```
      ```html
      <el-button v-if="modelPerm.canAdd === 1" @click="handleAdd">新增</el-button>
      <el-button v-if="modelPerm.canEdit === 1" @click="handleEdit">修改</el-button>
      <el-button v-if="modelPerm.canDelete === 1" @click="handleDelete">删除</el-button>
      ```
    * **[EXCEPTION]** 当前页无 `model_id`（纯门户/独立页、不绑定模型）时，可不拉模块权限；一旦页面操作具体业务模型数据，就必须按该模型的 `modelId` 拉取并控制按钮。
    * **[EXCEPTION INTERRUPT]** 若缺少 `modelId` 却需要增删改按钮，或接口返回异常导致无法判定权限，**必须暂停并提示用户**，**禁止**擅自放开全部按钮或改查 `sys_menu`。

14. **低代码模型表 INSERT 必须显式提供雪花 ID（CRITICAL）**：
    * 低代码平台所有模型表（即 `sys_lc_model_table` 中注册的表）的 `id` 列均为 `BIGINT` 类型，**不具有 `AUTO_INCREMENT` 属性**。每次执行 INSERT 时**必须显式提供 `id` 列的值**。
    * Groovy 脚本中直接使用 `IdUtils` 静态方法生成 ID（**注意：`IdUtils` 是纯工具类，不是 Spring Bean，不能通过 `SpringUtils.getBean()` 获取**）：
      ```groovy
      import com.huidiandian.common.utils.uuid.IdUtils
      
      def snowflakeId = IdUtils.getSnowflakeId()
      ```
    * **[CRITICAL — 漏写 id 必炸]** 若 INSERT 语句遗漏 `id` 列，MySQL 将抛出 `Field 'id' doesn't have a default value` 错误。这是实际开发中最容易踩的坑。
    * **不仅是 `sys_lc_data_service`**，所有对低代码模型表的 INSERT 操作（包括 `lc_*` 用户业务表的 Groovy JdbcTemplate INSERT）都需按此规则。
    * 示例：
      ```groovy
      def insertSql = "INSERT INTO lc_xxx (id, column1, column2, ...) VALUES (?, ?, ?, ...)"
      jdbcTemplate.update(insertSql, IdUtils.getSnowflakeId(), value1, value2, ...)
      ```

15. **物理表列名双重校验规则（CRITICAL — 元数据 ≠ 物理表）**：
    * **[REQUIRED] `sys_lc_model_column` 作为第一道校验**：先查询模型元数据中的 `column_name`、`column_comment`、`component_type` 了解字段的业务语义与前端展示意图。
    * **[REQUIRED] `SHOW FULL COLUMNS FROM <table>` 作为第二道校验**：模型元数据中的列名可能与物理表实际情况存在差异（如特殊字符列名 `course!`、VARCHAR 存储的关联字段 `student` 等），在编写 Groovy 脚本中的 JdbcTemplate SQL 或建表 DDL 之前，**必须用 `SHOW FULL COLUMNS` 或查询 `information_schema.COLUMNS` 确认物理表真实列名**。
    * **[CRITICAL — 禁止仅凭元数据写 SQL]** 绝对禁止仅凭 `sys_lc_model_column.column_name` 就编写 JdbcTemplate SQL 语句。物理表可能有模型元数据中不存在或命名不一致的列（如外键关联列 `category_id` 实际作为 `chapter_id` 使用），必须双重校验。
    * 使用 Python `pymysql` 脚本批量获取物理列名的高效模式：
      ```python
      import pymysql
      conn = pymysql.connect(host='...', port=3306, user='root', password='root', database='db_xxx', charset='utf8mb4')
      cur = conn.cursor()
      for tbl in ['lc_table1', 'lc_table2']:
          cur.execute(f'SHOW FULL COLUMNS FROM {tbl}')
          for row in cur.fetchall():
              print(f'{tbl}.{row[0]:30s} Type={row[1]:20s} Comment={row[8] or ""}')
      conn.close()
      ```
    * **[编码注意事项]** 在 Windows PowerShell 中执行 Python `pymysql` 查询中文注释时可能出现编码乱码。对于关键信息（如列名是否含特殊字符），应使用 `HEX(COLUMN_NAME)` 确认无误。

16. **Groovy 脚本中操作低代码动态表的标准模式**：
    * 当 Groovy 脚本需要操作低代码模型表（`lc_*` 业务表）时，**通过 `SpringUtils.getBean("jdbcTemplate")` 获取 `JdbcTemplate` 直接编写 SQL**，不必为每张动态表创建 MyBatis Mapper 接口和 XML 映射。
    * **[CRITICAL — 推荐方法内懒加载]** 为避免字段初始化时 `SpringUtils.getBean()` 失败导致整个类实例化崩溃，**强烈推荐在每个方法内部懒加载获取 `JdbcTemplate`**，而非在类字段初始化时获取：
      ```groovy
      import com.huidiandian.common.utils.spring.SpringUtils
      
      class xxxScript {
          // ✅ 推荐：每个方法内部懒加载，实例化安全
          def queryList(Map params) {
              def jdbc = SpringUtils.getBean("jdbcTemplate")
              // ...
          }
      }
      ```
    * 如果需要多个方法共享同一个 `JdbcTemplate`，可以使用私有 getter 方法：
      ```groovy
      import com.huidiandian.common.utils.spring.SpringUtils
      
      class xxxScript {
          // 私有 getter，首次调用时懒加载
          private def getJdbc() {
              return SpringUtils.getBean("jdbcTemplate")
          }
          
          def queryList(Map params) {
              def rows = getJdbc().queryForList("SELECT * FROM lc_xxx")
              // ...
          }
      }
      ```
    * **数据源自动切换**：得益于 `DynamicAppDataSourceInterceptor`，前端请求中的 `X-App-Id` Header 会自动切换到对应子应用数据库，Groovy 脚本中获取的 `JdbcTemplate` 无需手动使用 `DynamicDataSourceContextHolder.push()` 即可操作正确的子应用库。
    * **手动切换（仅跨库操作时需要）**：若需要同时操作主库和子应用库，使用 push/poll 模式：
      ```groovy
      import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder
      
      DynamicDataSourceContextHolder.push("MASTER") // 或子应用 appKey
      try {
          // 操作主库...
      } finally {
          DynamicDataSourceContextHolder.poll()
      }
      ```
    * **查询模式**：`jdbcTemplate.queryForList(sql, params...)` 返回 `List<Map<String, Object>>`（列表查询）、`jdbcTemplate.queryForObject(sql, Long.class, params...)` 返回标量值（聚合查询）。
    * **更新模式**：`jdbcTemplate.update(sql, params...)` 返回影响行数 `int`。
    * **类型转换**：低代码模型表的大多数字段存储为 `VARCHAR` 类型（包括 numeric 字段如 `totalDuration`、`completionPercent`），使用 `CAST(xxx AS SIGNED)` 在 SQL 中转换，或在 Groovy 层用 `(map["xxx"] as String).toInteger()` 安全转换。

17. **Groovy 脚本管理约定**：
    * 套件开发中编写的 Groovy 脚本统一落盘至 **`groovyScripts/<page_code>.groovy`** 目录下，便于后续维护与复用。
    * 每个 Groovy 脚本文件对应一个业务模块的完整后端逻辑，文件内按方法（action）组织（如 `queryList`、`saveRecord`、`deleteRecord` 等），与前端调用的 action 名称一一对应。
    * 前端通过平台现有的 `/lowCode/component/execute` 接口或低代码页面配置中的远程方法调用 Groovy 脚本执行引擎。
    * 若接口需允许匿名访问（学员端页面），在低代码页面配置中将对应 API 标记为匿名访问。

18. **临时文件清理规则**：
    * 开发过程中创建的临时 Python 脚本（如 `check_columns.py`、`check_cols2.py`）、临时 dump 文件（如 `temp_vue_source.vue`）在任务完成后**必须立即删除**，避免污染代码仓库。

18. **低代码模块权限控制（CRITICAL — 按钮默认无权 + 数据范围分离）**：
    * **两套权限必须分开理解，禁止混用**：
      | 类型 | 配置表 / 入口 | 作用 | 前端消费方式 |
      |---|---|---|---|
      | **按钮/操作权限** | `sys_lc_model_role`（角色管理 → 模型权限） | 控制能否看列表、看详情、增删改、导入导出 | `GET /lowCode/modelRole/currentUserInfo/{modelId}` |
      | **数据范围权限** | `sys_lc_model_data_scope`（角色管理 → 模型数据范围） | 控制列表/详情能看到哪些行（`ALL`/`UNIT`/`DEPT`/`SELF`） | 后端按 `user_id`/`dept_id`/`unit_id` 自动过滤，前端无需再拼范围条件 |
    * **操作权限字段含义（1=有，0=无）**：
      | 字段 | 含义 | 典型按钮/行为 |
      |---|---|---|
      | `canList` | 列表权限 | 能否进入/加载列表页数据 |
      | `canView` | 详情权限 | 查看、行点击进详情（**不等于**列表权限） |
      | `canAdd` | 新增权限 | 新增、复制 |
      | `canEdit` | 修改权限 | 修改、批量操作、提审/审核类按钮 |
      | `canDelete` | 删除权限 | 单删、批删 |
      | `canImport` / `canExport` | 导入/导出 | 导入、导出按钮 |
    * **`canList` ≠ `canView`（CRITICAL）**：普通角色可配置「仅看本单位列表摘要、不可进详情」——即 `canList=1, canView=0`。列表标题/行点击/查看按钮必须单独判断 `canView`，禁止用 `canView` 代替列表准入。
    * **默认无权（default-deny）**：页面初始化时所有 `can*` 置 `0`；权限接口返回后再显示按钮。`!loaded` 时禁止放行任何增删改查详情操作。
    * **推荐实现（优先 composable）**：
      ```javascript
      import { useModelPermission } from '@/composables/useModelPermission'
      const { permission: modelPerm, loadPermission, hasAction } = useModelPermission({ modelId, tableName })
      // onMounted: await loadPermission() 后再 getList()
      // template: v-if="hasAction('add')" / v-if="modelPerm.canEdit === 1"
      ```
      若未引入 composable，必须内联等价逻辑：`modelPerm` 默认全 0 → 请求 `currentUserInfo/{modelId}` → 再渲染按钮；事件处理函数内二次校验并提示。
    * **列表/表单按钮必须包权限判断**：新增/修改/删除/复制/导入/导出/批量操作/查看详情/保存提交，一律 `v-if`（或等价）绑定对应 `can*`；表单「编辑」「提交」分别看 `canEdit` / `canAdd`。
    * **Groovy / 自定义 SQL 注意**：走 `/lowCode/data/{tableName}/...` 时，操作权限与数据范围由平台拦截；若 Groovy/`SysLcDataService` **绕过**通用数据接口自行查写，必须自行校验当前用户模块权限与数据范围，禁止仅靠前端藏按钮。
    * **角色配置参考（业务约定，非硬编码 roleKey）**：领导通常仅查看（`canList/canView=1`，无增删改）；员工可增删改且数据范围多为本人；普通角色可仅列表（`canList=1, canView=0`）且单位范围；超管全权限。具体以库中配置为准。

---

## Groovy 后端脚本开发规范

> **[MANDATORY]** 以下所有规范为 Groovy 脚本开发的强制要求。AI 编写或修改任何 Groovy 脚本时，**必须逐条对照执行，不允许选择性忽略**。所有 Groovy 脚本运行在平台 `GroovyScriptExecutor` 安全沙箱中，受 `GroovySandboxConfig` 白名单约束。

当进行后端功能扩展时，严格执行以下标准：

### 1. 脚本结构与组织规范
* **脚本落盘**：每个业务模块一个 Groovy 脚本文件（落盘至 `groovyScripts/<page_code>.groovy`），通过 SQL 写入 `sys_lc_component.backend_script` 字段后由引擎加载执行。
* **类名约定**：Groovy 脚本顶层定义类，类名推荐 `<componentCode>Script`（如 `learning_centerScript`），编译后引擎通过 `invokeMethod(actionName, params)` 调用。
* **方法签名约定**：每个 action 方法接受 `Map<String, Object> params` 参数（前端 POST body 传参），返回值可为 `Map`、`List<Map>` 或 `AjaxResult`。
* **入口方法规范**：前端调用时 URL 中的 `{actionName}` 对应脚本中的方法名。方法命名使用 lowerCamelCase（如 `queryList`、`saveRecord`、`updateStatus`、`deleteRecord`）。
* **前端调用方式**：
  ```js
  // POST /api/lc/component/execute/{componentCode}/{actionName}
  import request from '@/utils/request'

  // 查询列表
  request({ url: '/api/lc/component/execute/learning_center/queryList', method: 'post', data: { pageNum: 1, pageSize: 10 } })

  // 保存记录
  request({ url: '/api/lc/component/execute/learning_center/saveRecord', method: 'post', data: { id: null, name: 'xxx' } })

  // 删除记录
  request({ url: '/api/lc/component/execute/learning_center/deleteRecord', method: 'post', data: { id: 123 } })
  ```
* **脚本模板示例**：
  ```groovy
      import com.huidiandian.common.utils.spring.SpringUtils
      import com.huidiandian.common.utils.uuid.IdUtils
      import com.huidiandian.common.core.domain.AjaxResult

      class learning_centerScript {

          // ✅ 推荐：私有 getter 懒加载，避免字段初始化时 Bean 获取失败导致实例化崩溃
          private def getJdbc() {
              return SpringUtils.getBean("jdbcTemplate")
          }

          /**
           * 查询分页列表
           * @param params.pageNum  页码（默认1）
           * @param params.pageSize 每页条数（默认10）
           * @param params.keyword  搜索关键词（可选）
           * @return Map { total: Long, rows: List<Map> }
           */
          def queryList(Map<String, Object> params) {
              def jdbc = getJdbc()
              def keyword = params.keyword ? "%${params.keyword}%" : null
              def pageNum = (params.pageNum as Integer) ?: 1
              def pageSize = (params.pageSize as Integer) ?: 10
              def offset = (pageNum - 1) * pageSize

              def countSql = "SELECT COUNT(*) FROM lc_xxx WHERE 1=1"
              def dataSql = "SELECT * FROM lc_xxx WHERE 1=1"
              def countArgs = []
              def dataArgs = []

              if (keyword) {
                  countSql += " AND name LIKE ?"
                  dataSql += " AND name LIKE ?"
                  countArgs << keyword
                  dataArgs << keyword
              }

              def total = jdbc.queryForObject(countSql, Long, countArgs as Object[])
              dataSql += " ORDER BY create_time DESC LIMIT ${offset}, ${pageSize}"
              def rows = jdbc.queryForList(dataSql, dataArgs as Object[])

              return [total: total, rows: rows]
          }

          /**
           * 保存记录（新增或更新）
           * @param params.id   记录ID（更新时传入）
           * @param params.name 名称
           * @param params.xxx  其他字段...
           * @return Map { success: true, msg: "创建成功" }
           */
          def saveRecord(Map<String, Object> params) {
              def jdbc = getJdbc()
              if (params.id) {
                  def sql = "UPDATE lc_xxx SET name = ?, update_time = NOW() WHERE id = ?"
                  jdbc.update(sql, params.name, params.id as Long)
                  return [success: true, msg: "更新成功"]
              } else {
                  def sql = "INSERT INTO lc_xxx (id, name, create_time) VALUES (?, ?, NOW())"
                  jdbc.update(sql, IdUtils.getSnowflakeId(), params.name)
                  return [success: true, msg: "创建成功"]
              }
          }

          /**
           * 删除记录
           * @param params.id 记录ID
           * @return Map { success: true, msg: "删除成功" }
           */
          def deleteRecord(Map<String, Object> params) {
              def jdbc = getJdbc()
              def sql = "DELETE FROM lc_xxx WHERE id = ?"
              jdbc.update(sql, params.id as Long)
              return [success: true, msg: "删除成功"]
          }
      }
      ```
* **脚本入库 SQL**（写入 `sys_lc_component` 表使其生效）：
  ```sql
  -- 幂等清理旧记录
  DELETE FROM sys_lc_component WHERE component_code = 'xxx_page_code';

  INSERT INTO sys_lc_component (id, component_code, component_name, backend_type, backend_script, owner_app, status, create_time)
  VALUES (
      雪花ID,
      'xxx_page_code',
      '页面中文名',
      'GROOVY',
      '-- 此处为完整 Groovy 脚本源码（注意转义单引号为两个单引号 ''）',
      'main',
      '0',
      NOW()
  );
  ```
  **注意**：`backend_script` 字段中 Groovy 源码的单引号需转义为 `''`（SQL 转义规则）。对于大体积脚本，推荐使用 Python pymysql 直接执行 UPDATE 避免 SQL 转义问题。

### 2. 安全沙箱约束与命名红线
* **白名单类导入限制**：Groovy 脚本只能导入 `GroovySandboxConfig` 中配置的白名单类，包括：
  - `java.lang.*`（Object、String、Integer、Long、Double、Float、Boolean、Byte、Character、Short、Exception、RuntimeException、Throwable）
  - `java.util.*`（Map、HashMap、List、ArrayList、Set、HashSet、Date、Collections、UUID）
  - `com.huidiandian.common.utils.SpringUtils`（Spring Bean 获取）
  - `com.huidiandian.common.core.domain.AjaxResult`（响应封装）
  - `com.huidiandian.common.utils.uuid.IdUtils`（雪花 ID 生成）
* **禁止使用的 Java 类**：不在白名单中的类无法导入，包括但不限于 `java.io.*`、`java.net.*`、`java.sql.*`、`javax.*`、`org.springframework.*`（除通过 `SpringUtils.getBean()` 获取实例外）。
* **[CRITICAL — 敏感关键字禁止]** 脚本中绝对禁止出现以下关键字（`preCheckScript` 会拦截）：`System.`、`Runtime`、`ProcessBuilder`、`Class.forName`、`ClassLoader`、`java.lang.reflect`、`.getClass(`、`Class.class`、`shell`、`eval`、`GroovyShell`。**触发任一关键字即被安全沙箱强行阻断**。
* **命名规范**：方法名 lowerCamelCase（如 `queryOrderList`、`saveRecord`），变量名 lowerCamelCase（如 `orderList`、`totalCount`），Groovy 内置关键字（`def`、`in`、`as`）释放使用。
* **注释规范**：每个方法前添加简要注释说明功能与参数，关键 SQL 前后添加行注释说明意图。

### 3. 关键 Spring Bean 与基础 API 速查

| Bean / 类 | import 路径 | 获取方式 | 用途 |
|---|---|---|---|
| `JdbcTemplate` | 无需 import（按名称获取，不在白名单中） | `SpringUtils.getBean("jdbcTemplate")` | 数据库操作（查询/更新） |
| `IdUtils` | `com.huidiandian.common.utils.uuid.IdUtils` | 静态方法直接调用 `IdUtils.getSnowflakeId()` | 雪花 ID 生成（**纯工具类，非 Spring Bean，禁止通过 `SpringUtils.getBean()` 获取**） |
| `AjaxResult` | `com.huidiandian.common.core.domain.AjaxResult` | 静态方法调用 | 响应封装 `.success()` / `.error()` |
| `DynamicDataSourceContextHolder` | `com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder` | 静态方法调用 | 数据源手动切换 `.push()` / `.poll()` |
| `SysLcDataServiceService` | `com.huidiandian.lowcode.service.ISysLcDataServiceService` | `SpringUtils.getBean("sysLcDataServiceService")` | 调用已有数据服务 SQL |
| 各类 Mapper | `com.huidiandian.*.mapper.XxxMapper` | `SpringUtils.getBean(XxxMapper)` | 调用系统固定表 Mapper |

### 4. Groovy 脚本编写避坑指南（CRITICAL — 基于实战踩坑总结）

> **[MANDATORY]** 以下注意事项来自实际开发中遇到的典型错误，AI 编写 Groovy 脚本前**必须逐条阅读并遵守**。

#### 4.1 `IdUtils` 是纯工具类，不是 Spring Bean

**❌ 错误写法：**
```groovy
def idUtils = SpringUtils.getBean("idUtils")   // 容器中不存在名为 "idUtils" 的 Bean
def idUtils = SpringUtils.getBean(IdUtils)     // IdUtils 不是 Spring Bean，无法按类型获取
```

**✅ 正确写法：**
```groovy
import com.huidiandian.common.utils.uuid.IdUtils

def snowflakeId = IdUtils.getSnowflakeId()     // 直接调用静态方法
```

**错误后果：** 在 Groovy 类字段初始化时调用 `SpringUtils.getBean("idUtils")`，会抛出 `NoSuchBeanDefinitionException`，被 `GroovyScriptExecutor` 捕获后显示为 **"实例化组件脚本失败: null"**（`e.getMessage()` 为 null）。

#### 4.2 字段初始化时慎用 `SpringUtils.getBean()` —— 推荐 getter 懒加载

Groovy 类的字段初始化代码在构造函数中执行。如果 `SpringUtils.getBean("xxx")` 获取的 Bean 不存在，**整个类实例化就会失败**，即使该字段在脚本中从未被使用。

**❌ 错误模式（字段初始化）：**
```groovy
class xxxScript {
    def jdbc = SpringUtils.getBean("jdbcTemplate")      // 虽有但风险高
    def someBean = SpringUtils.getBean("nonExistent")   // ❌ 不存在 → 实例化失败！
    // 即使 someBean 从未被使用，也会导致整个脚本不可用
}
```

**✅ 推荐模式（私有 getter 懒加载）：**
```groovy
class xxxScript {
    // 私有 getter，首次调用时懒加载，实例化安全
    private def getJdbc() {
        return SpringUtils.getBean("jdbcTemplate")
    }

    def queryList(Map params) {
        def jdbc = getJdbc()   // 方法内获取，按需加载
        // ...
    }
}
```

**规避原则：**
1. **禁止在字段初始化时调用 `SpringUtils.getBean()`**，一律使用私有 getter 懒加载
2. **只声明实际使用的字段**，不用的字段不要声明
3. 对不确定是否存在的 Bean，**在方法内部获取**而非字段初始化时获取

#### 4.3 白名单 import 限制

Groovy 脚本只能 `import` `GroovySandboxConfig` 白名单中配置的类。当前白名单包括：

| 类别 | 白名单类 |
|---|---|
| Java 基础 | `java.lang.*`、`java.util.*` |
| 平台工具 | `SpringUtils`、`AjaxResult`、`IdUtils` |

**不在白名单中的类无法 import**，包括 `org.springframework.jdbc.core.JdbcTemplate`。因此获取 `JdbcTemplate` 必须使用**按名称获取**的方式（`SpringUtils.getBean("jdbcTemplate")`），不能 import 类后按类型获取。

#### 4.4 常见"实例化组件脚本失败"错误排查清单

| 错误信息 | 常见原因 | 排查方向 |
|---|---|---|
| `实例化组件脚本失败: null` | 字段初始化时 `SpringUtils.getBean()` 获取不存在的 Bean | 检查脚本中所有 `def xxx = SpringUtils.getBean("...")` 字段，确认 Bean 名称存在 |
| `实例化组件脚本失败: null` | `IdUtils` 被当作 Spring Bean 使用 | 改为 `IdUtils.getSnowflakeId()` 静态调用 |
| `脚本编译失败: unable to resolve class ...` | import 的类不在白名单中 | 检查 `GroovySandboxConfig` 白名单，或改用按名称获取 |
| 脚本编译失败 | 使用了敏感关键字 | 检查是否误用了 `System.`、`Runtime`、`Class.forName` 等 |

---

## 核心工作流程

### 第零步（绝对首步）：目标数据库确认（🚨 门禁 G1）

> **[G1 GATE — BLOCKING]** 收到「套件开发」指令后，**本步骤是唯一允许的第一个动作**。用户未确认目标库前，禁止进入后续任何步骤。

1. 无条件检测 `sys_app`（禁止按 `folder_name` 跳过）。
2. 未检测到 → 确认当前库执行，进入第一步。
3. 检测到 → **立即暂停**，列出可选库/子应用（名称、`app_key`、库类型、库名、host），等待用户明确选择。
4. 记录所选 `app_key` 与目标库连接信息，后续全部操作基于该确认结果。

### 第一步：需求分析与架构选择（前后端分工）（🚨 门禁 G0）

> **仅在 G1 通过后执行。**

1. 读取 `pageList.md` 或用户给定的套件需求。
2. 校验前端文件路径 `huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue`。
3. **评估后端需求（简单优先）**：
   - 简单查询 / 统计聚合 / 列表展示 → 使用 `SysLcDataService` SQL 数据服务（首选，轻量声明式）。
   - 复杂业务 / 多表写操作 / 事务控制 / 条件分支 / 特殊算法 → 编写 Groovy 后端脚本（通过 `SpringUtils.getBean()` 获取 `JdbcTemplate` 等 Bean 编写业务逻辑，由 `GroovyScriptExecutor` 引擎执行）。

### 第二步：在已确认的目标库中做元数据与模型构建

> **前置**：G1 目标库已确认。所有查询必须连 G1 确认的库。

1. **元数据校验（第一道）**：校验 `sys_lc_model_table` 和 `sys_lc_model_column`（注意 `sys_lc_model_column.table_id` FK 关联 `sys_lc_model_table.id`，而非 `table_name` 列）。
2. **物理表校验（第二道 — CRITICAL）**：使用 `SHOW FULL COLUMNS FROM <table>` 或查询 `information_schema.COLUMNS` 确认物理表真实列名、类型与注释，与元数据交叉验证。**绝对禁止跳过此步骤直接编写 JdbcTemplate SQL**。详见规则 14。
3. 若涉及新增套件专属物理表，先确认建表语句并自动运行 SQL 脚本建立物理表及模型元数据。

### 第三步：Groovy 后端脚本编写（若有，遵守安全沙箱白名单约束）
1. 根据物理表列名与元数据语义，确认脚本 SQL 中的正确列名。
2. 编写 Groovy 脚本（落盘至 `groovyScripts/<page_code>.groovy`），按 action 组织方法（`queryList`、`saveRecord`、`updateStatus`、`deleteRecord` 等）。
   * 通过 `SpringUtils.getBean("jdbcTemplate")` 获取 `JdbcTemplate` 操作数据库（详见规则 15）。
   * **所有 INSERT 语句必须包含 `id` 列并调用 `IdUtils.getSnowflakeId()`**（详见规则 13）。
   * 写操作使用 Groovy `try-catch` 配合 `JdbcTemplate` 事务回调，或获取 `PlatformTransactionManager` 手动控制事务。
3. 若需要操作系统固定表（`sys_*`），通过 `SpringUtils.getBean(XxxMapper)` 获取对应 Mapper 实例调用其方法。
4. 若 Groovy 脚本需作为独立 API 端点暴露，在低代码页面配置或 `sys_lc_component` 中注册脚本，前端通过 `/lowCode/component/execute` 接口调用。
5. 脚本编写完成后，无需重启服务（`GroovyScriptExecutor` 通过 MD5 对比自动感知脚本变更并热加载）。
6. **[CRITICAL — Groovy 脚本 SQL 交叉验证]** 脚本入库前，**必须对脚本中所有 SQL 语句进行自动化交叉验证**，确保引用的表名和列名与目标数据库物理表完全一致。验证内容包括：
   * **表名存在性检查**：提取脚本中所有 `FROM`、`JOIN`、`UPDATE`、`INSERT INTO`、`DELETE FROM` 后的表名，逐表在目标库中执行 `SHOW TABLES LIKE '<table>'` 确认存在。
   * **列名一致性检查**：对每个引用表，提取脚本中 `SELECT`、`WHERE`、`SET`、`ON`、`ORDER BY`、`GROUP BY` 等子句中引用的列名（含表别名前缀），与目标库物理表 `SHOW FULL COLUMNS` 结果逐一比对，确保列名完全匹配。
   * **JOIN 条件跨表列名校验（重点）**：`ON` 子句中引用的列名分属不同表，**必须逐列确认其所属表的物理列名**。典型错误：`ON tl.user_id = u.user_id` 但 `sys_user` 表的主键实际列名为 `id`（非 `user_id`），正确的 JOIN 条件应为 `ON tl.user_id = u.id`。
   * **特殊字符列名检查**：检查物理表中是否存在含特殊字符的列名（如 `course!`），若存在则必须在 SQL 中使用反引号包裹（`` `course!` ``）。
   * **验证失败处理**：发现任何列名不匹配时，必须修正 Groovy 脚本并重新验证，**禁止跳过验证直接入库**。验证通过后方可进入步骤 7（脚本注册入库）。
   * **验证脚本模板**：
     ```python
     import pymysql, re

     conn = pymysql.connect(host='...', port=3306, user='root', password='root', database='db_xxx', charset='utf8mb4')
     cur = conn.cursor()

     # 1. 读取 Groovy 脚本
     with open('groovyScripts/xxx.groovy', 'r', encoding='utf-8') as f:
         script = f.read()

     # 2. 提取所有 SQL 中引用的表名
     table_pattern = re.compile(r'(?:FROM|JOIN|UPDATE|INSERT\s+INTO|DELETE\s+FROM)\s+(\w+)', re.IGNORECASE)
     tables = set(re.findall(table_pattern, script))

     # 3. 逐表获取物理列名
     table_columns = {}
     for tbl in tables:
         try:
             cur.execute(f"SHOW FULL COLUMNS FROM {tbl}")
             table_columns[tbl] = {r[0] for r in cur.fetchall()}
             print(f"  [{tbl}]: {sorted(table_columns[tbl])}")
         except Exception as e:
             print(f"  [{tbl}]: NOT FOUND - {e}")

     # 4. 提取 SQL 中引用的列名（含表别名.列名模式）
     col_pattern = re.compile(r'(?:SELECT|WHERE|SET|ON|ORDER\s+BY|GROUP\s+BY)\s+.*?(?:FROM|JOIN|$)', re.IGNORECASE | re.DOTALL)
     # 简化：提取所有 表别名.列名 模式
     alias_col_pattern = re.compile(r'(\w+)\.(\w+)')
     for match in alias_col_pattern.finditer(script):
         alias, col = match.group(1), match.group(2)
         print(f"  引用: {alias}.{col}")
         # 需要根据别名映射到实际表名进行校验

     conn.close()
     ```
   * **简化验证方案（推荐）**：对于中小规模脚本，直接在 Python 中提取所有 SQL 文本，替换参数占位符 `?` 后，用 `EXPLAIN` 测试每条 SQL 的可执行性（`EXPLAIN` 不会实际执行，但会检测列名/表名错误）：
     ```python
     # 对每条 SQL 执行 EXPLAIN 验证
     sqls = [sql.strip() for sql in re.findall(r'""".*?"""', script, re.DOTALL)]
     for sql in sqls:
         # 替换参数占位符为 NULL 以便 EXPLAIN 能解析
         test_sql = re.sub(r'\?', 'NULL', sql)
         test_sql = test_sql.replace('"""', '').strip()
         try:
             cur.execute(f"EXPLAIN {test_sql}")
             print(f"  OK: {test_sql[:80]}...")
         except Exception as e:
             print(f"  FAIL: {test_sql[:80]}...")
             print(f"    Error: {e}")
     ```
7. **Groovy 脚本注册入库**（使其可通过 `/api/lc/component/execute` 调用）：
   * 将 Groovy 脚本源码写入 `sys_lc_component` 表的 `backend_script` 字段，设置 `backend_type = 'GROOVY'`、`component_code = <page_code>`。
   * 脚本入库 SQL（幂等，写入子应用库）：
     ```sql
     -- 幂等清理旧记录
     DELETE FROM sys_lc_component WHERE component_code = 'xxx_page_code';

     INSERT INTO sys_lc_component (id, component_code, component_name, backend_type, backend_script, owner_app, status, create_time)
     VALUES (
         雪花ID,
         'xxx_page_code',
         '页面中文名',
         'GROOVY',
         '-- 此处为完整 Groovy 脚本源码（注意 SQL 中单引号需转义为 ''）',
         'main',
         '0',
         NOW()
     );
     ```
   * **大体积脚本替代方案**：对于 >10KB 的 Groovy 源码，使用 Python pymysql 脚本直接 UPDATE 避免 SQL 单引号转义问题：
     ```python
     import pymysql
     conn = pymysql.connect(host='...', port=3306, user='root', password='root', database='db_xxx', charset='utf8mb4')
     cur = conn.cursor()
     with open('groovyScripts/xxx_page_code.groovy', 'r', encoding='utf-8') as f:
         script = f.read()
     # 确保 component_code 已存在，否则先 INSERT
     cur.execute('UPDATE sys_lc_component SET backend_script = %s, backend_type = %s, update_time = NOW() WHERE component_code = %s',
         (script, 'GROOVY', 'xxx_page_code'))
     if cur.rowcount == 0:
         from cuid import SnowflakeIdGenerator  # 或使用 IdUtils 对应逻辑
         cur.execute('INSERT INTO sys_lc_component (id, component_code, component_name, backend_type, backend_script, owner_app, status, create_time) VALUES (?, ?, ?, ?, ?, ?, ?, NOW())',
             (雪花ID, 'xxx_page_code', '页面名', 'GROOVY', script, 'main', '0'))
     conn.commit()
     conn.close()
     ```

### 第四步：低代码数据服务 SQL 补充（若有）（🚨 门禁 G3）
1. 若使用轻量 SQL 数据服务，按规范编写 `sys_lc_data_service` 插入脚本（表/子查询别名绝不以字母 `t` 结尾，如使用 `agg_row`、`sub_q` 等）。
2. 统一落盘至 `dataServiceSql/<page_code>.sql`，主键使用雪花 ID，具备幂等 `DELETE` 预置语句。
3. **必须通过约束 7.1 / 7.2 完整性自检**：`vue_source` 完整正文；`custom_sql` 完整；`req_params_json` 覆盖全部 `:参数`；`type='2'`；`page_id` 真实。
4. 自动连接**G1 确认的目标库**执行 SQL 脚本。

### 第五步：前端页面编写与样式优化（🚨 门禁 G2）
1. 在 `huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue` 编写前端界面。
2. 对接后端 API（无论是 Groovy 脚本接口 `/lowCode/component/execute` 还是低代码数据服务 `/api/lc/data-service/...` 或 `/lowCode/data/...`）。
3. 统一使用 `import request from '@/utils/request';`，具备响应式 `loading`、表单校验与下拉框动态加载，无硬编码数据。
4. **模块权限（CRITICAL — 约束 18）**：`onMounted` 先 `loadPermission()`（`useModelPermission` 或内联请求 `/lowCode/modelRole/currentUserInfo/{modelId}`），默认 `can*=0`，返回后再显示按钮并拉列表；新增/改/删/复制/导入导出/查看/保存均 `v-if` + 事件二次校验；区分 `canList` 与 `canView`。
5. **分类树 / 字典**：按约束 8.1，`:label="item.label"`、`:value="item.id"`。
6. **列表选项列**：select/radio/复选/级联等必须 `getLabel` 将 id 转文本，禁止直接显示 id。
7. **新建页面样式优化重写（仅限新建页面）**：功能逻辑编写完毕后，若该页面为新建页面（原文件不存在），根据需求对 `<style scoped>` 进行样式优化重写美化；若为已有页面修改，跳过此步骤，保持原有样式。

### 第六步：页面源码同步入库（🚨 门禁 G4）
1. 将完成的 Vue 源码**完整**写入数据库 `sys_lc_page_source.vue_source` 字段，同时设置 `is_customized = '1'`（禁止空内容/占位符）。
2. 对于大体积源码（>10KB），使用 Python pymysql 脚本执行 UPDATE（同样必须写入完整文件内容）：
   ```python
   import pymysql
   conn = pymysql.connect(host='...', port=3306, user='root', password='root', database='db_xxx', charset='utf8mb4')
   cur = conn.cursor()
   with open('path/to/page.vue', 'r', encoding='utf-8') as f:
       vue_source = f.read()
   cur.execute('UPDATE sys_lc_page_source SET vue_source = %s, is_customized = %s, update_time = NOW() WHERE page_code = %s',
       (vue_source, '1', 'page_code'))
   conn.commit()
   conn.close()
   ```
### 第七步：自定义组件抽取分析 md 落盘
1. 在 **`lowCodeComponents/<page_code>_components_plan.md`** 输出组件化设计思路文档（仅设计思路，不实现代码）。内容应包含：
   - 各组件名称、功能说明、可复用场景
   - 组件的 Props / Events / Slots 设计
   - 组件层级关系图
   - 实施建议与优先级排序

### 第八步：临时文件清理
1. 删除开发过程中创建的临时 Python 脚本、dump 文件等（如 `check_columns.py`、`temp_vue_source.vue`）。

### 第九步：自动化测试与验证 (BLOCKING)

> **[G5 GATE — REQUIRED]** 每个页面的代码与 SQL 落盘执行完成后，**必须立即启动浏览器测试**。

#### 浏览器测试 URL 构造规则（CRITICAL — 必须正确拼接子应用路径）

**情况 A：主应用页面（未触发 G1）**
- URL 直接使用 `pageList.md` 中该页面的 `文件访问网址` 列值。
- 格式：`http://localhost/dynamic/{categoryId}/{pageCode}`

**情况 B：子应用页面（G1 已通过）**
- URL 必须拼接子应用前缀：`http://localhost/app/{appKey}/dynamic/{categoryId}/{pageCode}`
- `{appKey}` = G1 步骤中用户选择的子应用在 `sys_app` 表中的 `app_key` 字段值（**严禁猜测**）

1. 使用 `browser_subagent` 打开上述正确构造的 URL，验证前端渲染、后端接口响应与完整 CRUD 操作。
2. 确认无报错、无白屏、无 500/404 错误后方可结束。

### 第十步：开发过程修改同步（🚨 循环检查点 — 每次修改后必执行）

> **[CRITICAL — 防止"文件已改但备份未同步"问题]** 在开发过程中，当对 Groovy 脚本或 Vue 源码进行任何 Bug 修复、逻辑调整时，**必须同步完成以下三项操作**，确保本地文件、数据库和 SQL 备份文件的一致性。

#### 10.1 本地文件修改 → 数据库同步
每次修改 `groovyScripts/<page_code>.groovy` 或 `.vue` 文件后，**必须立即**将最新内容同步回数据库：
- **Groovy 脚本**：`UPDATE sys_lc_component SET backend_script = %s, update_time = NOW() WHERE component_code = %s`
- **Vue 源码**：`UPDATE sys_lc_page_source SET vue_source = %s, update_time = NOW() WHERE page_code = %s AND terminal_type = 'pc'`
- **使用 Python pymysql 执行**（避免 SQL 单引号转义问题）

#### 10.2 本地文件修改 → SQL 备份文件同步
每次修改源文件后，**必须重新生成** `dataServiceSql/<page_code>.sql`：
- 读取最新的 Groovy 脚本和 Vue 源码
- 重新拼装完整的 `INSERT sys_lc_component` + `UPDATE sys_lc_page_source` SQL
- 验证转义正确性（单引号 → 双单引号）
- **验证关键修复是否已包含**：检查 SQL 文件中是否仍存在已修复的问题模式（如 `u.user_id`、GString 未转 String 等）

#### 10.3 修改记录日志
每次同步完成后，在回复用户时明确说明：
- 修改了哪些文件
- 同步到了数据库的哪个表
- SQL 备份文件是否已更新

### 第十一步：套件打包与 Groovy 脚本包含
> 当套件需要作为独立包上传到套件市场或在其他子应用中安装时，Groovy 后端脚本必须随套件一起打包。

1. **Groovy 脚本已在 `sys_lc_component` 表中**：按照第三步第 6 条，Groovy 脚本已写入 `sys_lc_component` 表。套件打包时需将此表相关记录一并包含。
2. **套件打包 SQL 输出**：在 `dataServiceSql/<suite_code>_component.sql` 中输出 `sys_lc_component` 的幂等 INSERT 语句：
   ```sql
   -- 套件 Groovy 后端脚本注册
   DELETE FROM sys_lc_component WHERE component_code = 'xxx_page_code';

   INSERT INTO sys_lc_component (id, component_code, component_name, backend_type, backend_script, owner_app, status, create_time)
   VALUES (
       雪花ID,
       'xxx_page_code',
       '页面中文名',
       'GROOVY',
       '-- 完整 Groovy 脚本源码',
       'main',
       '0',
       NOW()
   );
   ```
3. **套件市场打包约定**：若套件需上传到套件市场（通过 `SysSuiteController` API 或手动打包）：
   * `sys_lc_component` 表记录包含在元数据大 JSON 的 `sys_lc_component` 字段中（需 SuitePacker 扩展支持，或通过独立 SQL 脚本携带）。
   * 当前若 SuitePacker 尚未原生支持 `sys_lc_component` 打包，需通过 **独立 SQL 脚本**（`<suite_code>_component.sql`）在安装时手动执行注册。
   * 套件安装后，Groovy 脚本通过 `/api/lc/component/execute/{componentCode}/{action}` 即可在目标子应用中正常调用。
4. **跨子应用数据源兼容**：得益于 `DynamicAppDataSourceInterceptor`，Groovy 脚本中通过 `SpringUtils.getBean("jdbcTemplate")` 获取的 `JdbcTemplate` 会自动路由到当前请求的子应用数据源，无需硬编码数据库连接信息。
5. **[CRITICAL — Groovy 脚本表名重命名]** 套件打包时 `SuitePacker` 会对表名追加 `_${suiteCode}` 后缀（如 `lc_course` → `lc_course_learning`）。`SuiteNameHelper.replaceMetadataTableNames()` 会替换元数据大 JSON 中 `vue_source`、`execute_sql`、`route_path` 等所有已知文本字段中的表名，**但 `sys_lc_component` 表不在元数据大 JSON 中**，因此 `backend_script` 字段中的表名**不会被自动替换**。
   * **开发阶段最佳实践**：编写 Groovy 脚本时，若所在子应用的表名已符合 `_${suiteCode}` 后缀规范，则脚本中直接使用完整表名即可，打包时无需额外处理。
   * **独立 SQL 方式**：通过 `<suite_code>_component.sql` 携带 Groovy 脚本时，AI 必须在生成 SQL 之前对脚本源码执行表名替换。使用与 `SuiteNameHelper.safeReplaceTableNames()` 相同的逻辑：按旧表名→新表名映射，对 Groovy 源码中的 SQL 字符串做全局替换。
     ```python
     # 生成 component SQL 前，对 Groovy 脚本做表名替换
     import re
     
     table_name_mapping = {
         "lc_course": "lc_course_learning",
         "lc_chapter": "lc_chapter_learning",
     }
     # 按 key 长度降序排序（防子串冲突）
     sorted_keys = sorted(table_name_mapping.keys(), key=len, reverse=True)
     
     with open('groovyScripts/xxx.groovy', 'r', encoding='utf-8') as f:
         script = f.read()
     
     for old_name in sorted_keys:
         new_name = table_name_mapping[old_name]
         # 只替换作为完整标识符出现的表名（被引号包围的 SQL 标识符）
         script = re.sub(r'(?i)\b' + re.escape(old_name) + r'\b', new_name, script)
     
     # 再将替换后的 script 写入 sys_lc_component INSERT SQL
     ```
   * **未来 SuitePacker 原生支持时**：若 `sys_lc_component` 被纳入元数据大 JSON，需在 `SuiteNameHelper.replaceMetadataTableNames()` 中新增对 `backend_script` 字段的 `safeReplaceTableNames()` 调用。AI 编写 Groovy 脚本时无需特殊处理，引擎会自动完成替换。
   * **数据库 ID 替换**：套件打包时 ID 字段的值（雪花 ID）在开发库和安装库中不同，但 Groovy 脚本中不应硬编码任何数据库 ID 值（所有 ID 应通过 `IdUtils.getSnowflakeId()` 动态生成或从前端入参获取），因此 ID 替换**不影响 Groovy 脚本**。

---

## 检查清单 (Checklist)

### 门禁检查（Mandatory Gates）
- [ ] **[G1 — 绝对首步]** 是否已先检测 `sys_app` 并完成目标数据库确认？用户未确认前是否**未**进入后续任何步骤？
- [ ] **[G0]** G1 通过后，是否成功读取 `pageList.md` 并提取了目标页面的 `功能需求说明` 列完整内容？
- [ ] **[G2]** 编写代码前，是否已在**已确认的目标库**完成元数据/物理表校验？**是否未读取或参考任何已有 Vue 页面文件？**
- [ ] **[G3]** 生成 SQL 前，表名/字段名是否已确认？`type` 是否为 `'2'`？`custom_sql` 与 `req_params_json` 是否完整对应？
- [ ] **[G4]** 数据服务 SQL / Groovy 是否已入库？`lowCodeComponents/` 是否已生成？SQL 完整性自检是否通过？
- [ ] **[G5]** 是否已完成浏览器测试且全部通过？

### 功能检查
- [ ] 是否正确理解"套件开发"模式：后端逻辑使用 Groovy 脚本实现，通过 `SpringUtils.getBean()` 获取 Spring Bean 编写业务逻辑？
- [ ] **[Groovy 安全沙箱合规 — 最高优先级]** 所有 Groovy 脚本是否遵守平台 `GroovySandboxConfig` 安全沙箱白名单约束？是否**未**使用任何禁止的敏感关键字（`System.`、`Runtime`、`ProcessBuilder`、`Class.forName`、`ClassLoader`、`java.lang.reflect`、`.getClass(`、`Class.class`、`shell`、`eval`、`GroovyShell`）？
- [ ] Groovy 脚本中是否使用 `SpringUtils.getBean()` 正确获取 Spring Bean（`JdbcTemplate`、`IdUtils` 等）？是否通过白名单类 `import` 而非全限定名引用？
- [ ] 前端路径是否符合 `huidiandian-ui/src/views/pc/dynamic/`？
- [ ] **[物理表双重校验]** 是否在编写 JdbcTemplate SQL 之前，不仅查询了 `sys_lc_model_column` 元数据，还用 `SHOW FULL COLUMNS` 确认了物理表的真实列名？（详见规则 14）
- [ ] **[INSERT 雪花 ID]** 所有对低代码模型表的 INSERT 语句是否都显式包含了 `id` 列并调用 `IdUtils.getSnowflakeId()`？（详见规则 13）
- [ ] **[JdbcTemplate 优先]** 对 `lc_*` 动态业务表的操作是否优先使用了 JdbcTemplate 而非创建专用 MyBatis Mapper？（详见规则 15）
- [ ] Groovy 脚本方法命名是否使用 lowerCamelCase？变量名是否见名知意？
- [ ] Groovy 脚本是否已落盘至 **`groovyScripts/<page_code>.groovy`**？（详见规则 16）
- [ ] **[Groovy SQL 交叉验证 — CRITICAL]** Groovy 脚本入库前，是否已对所有 SQL 语句进行自动化交叉验证？是否已逐表确认引用的列名与物理表列名完全一致？是否已重点检查 JOIN 条件中的跨表列名（如 `sys_user.id` vs `sys_user.user_id`）？是否已处理特殊字符列名的反引号包裹？验证失败时是否已修正并重新验证？
- [ ] **[Groovy 脚本入库]** Groovy 脚本是否已通过 SQL 写入 `sys_lc_component` 表（`backend_type = 'GROOVY'`），使其可通过 `/api/lc/component/execute/{componentCode}/{action}` 调用？大体积脚本是否使用了 Python pymysql 替代 SQL 单引号转义？
- [ ] **[套件打包含 Groovy]** 若需套件打包上传，是否已将 `sys_lc_component` 记录通过独立 SQL 脚本（`<suite_code>_component.sql`）包含在套件中？生成 SQL 前，是否已对 Groovy 脚本源码中的表名执行了重命名替换（匹配 `suiteCode` 追加的后缀）？
- [ ] **[Groovy 脚本数据源兼容]** Groovy 脚本中获取 `JdbcTemplate` 的方式是否正确（`SpringUtils.getBean("jdbcTemplate")`），无需手动切换数据源即可自动路由到目标子应用库？
- [ ] 是否在 **`lowCodeComponents/`** 目录下生成了 `<page_code>_components_plan.md` 自定义组件抽离思路文档？
- [ ] 针对使用到的 `SysLcDataService` SQL，是否落盘到 **`dataServiceSql/<page_code>.sql`** 并已自动执行入库？
- [ ] **[数据服务主键 ID]** 新增 `sys_lc_data_service` 记录的 `id` 是否使用 18-19 位雪花 ID？
- [ ] **[数据服务 type 字段 — 严禁默认 '1']** 所有自定义 SQL 数据服务记录的 `type` 是否已设置为 `'2'`？严禁使用默认值 `'1'`。
- [ ] **[数据服务绑定 page_id — 必填]** 新增的每条 `sys_lc_data_service` 记录，`page_id` 是否已设置为当前页面在 `sys_lc_page_source` 表中的 `id` 值？是否确认为非 NULL 且非错误页面 ID？
- [ ] **[页面源码 SQL 同步 — 严禁注释]** `dataServiceSql/<page_code>.sql` 中是否包含**可直接执行的 `UPDATE sys_lc_page_source SET vue_source = '...'` 真实语句**（严禁用 `--` 注释掉）？大体积源码是否使用了 Python pymysql 替代方案？
- [ ] **[vue_source 完整正文 — 零省略]** `vue_source` 是否为与本地 `.vue` 一致的完整源码（含 template/script/style），**未**使用空串、占位符或 `...` 截断？
- [ ] **[数据服务 custom_sql 完整]** 每条 INSERT 的 `custom_sql` 是否为完整业务 SQL（非空、非 TODO/SELECT 1 占位）？
- [ ] **[req_params_json 参数齐全]** `req_params_json` 是否覆盖 `custom_sql` 中全部 `:参数名`？（无入参才允许 `'[]'`）
- [ ] **[分类树取值格式]** `/system/categoryTree/tree` 选项是否用 `item.label` / `item.id`？取值是否按 `res.data?.[0]?.children || res.data`？
- [ ] **[列表选项列 id→文本]** 列表中 select/radio/复选/级联列是否用 `getLabel`（或 SQL `字段名Name`）展示文本，未直接显示 id？
- [ ] **[SQL 别名避坑 — 严禁 t 结尾]** 所有数据服务 SQL 中的表/子查询别名是否均**未以字母 t 结尾**，避免触发引擎 `normalizeDataServiceSql` 正则误改写参数名？
- [ ] **[禁止参考已有页面 — 唯一需求来源]** 编写页面代码时，是否**未**读取、参考、模仿或复制任何已有 Vue 页面结构？所有 UI 布局是否严格基于 `pageList.md` 的 `功能需求说明` 独立设计？
- [ ] **[目标数据库确认 — G1 绝对首步]** 是否在**任何其他步骤之前**已完成 `sys_app` 检测与目标库确认？有无先读 pageList/写代码再确认库？
- [ ] **[修改同步检查 — CRITICAL]** 每次修改 Groovy 脚本或 Vue 源码后，是否已执行第十步的三项同步操作？
  - ① 最新 Groovy 是否已 UPDATE 到 `sys_lc_component.backend_script`？
  - ② 最新 Vue 是否已 UPDATE 到 `sys_lc_page_source.vue_source`？
  - ③ `dataServiceSql/<page_code>.sql` 是否已重新生成并包含所有修复？
  - ④ SQL 备份文件中是否已验证**不包含**已修复的问题模式（如旧的 `u.user_id`、未加 `String.valueOf` 的 GString 等）？
- [ ] **[新建页面样式优化]** 页面功能编写完成后，若为新建页面，是否已根据页面需求对样式进行了优化重写？（已有页面是否保留了原有样式未做破坏性重写？）
- [ ] 字段名与表名是否均基于数据库真实结构或新增建表模型，无凭空臆想？
- [ ] **[待办事项/消息提醒 — 仅查询]** 涉及待办事项或消息提醒功能时，是否仅从 `sys_message` 表查询数据并以列表形式展示？是否**未**添加任何读/未读标记、处理、办理、审批、删除、归档等业务操作功能？
- [ ] **[页面跳转 — 查库取 route_path]** 涉及跳转时，是否先查 `sys_lc_page_source` 匹配目标页，再查 `sys_lc_page_registry.route_path` 作为真实跳转地址？是否**未**硬编码/自行拼接猜测路径？未发布或找不到时是否已向用户提示？
- [ ] **[按钮权限 — 角色模块权限]** 功能按钮是否按 `modelId` 调用 `/lowCode/modelRole/currentUserInfo/{modelId}`（`getCurrentUserPermission`）取得 `canAdd/canEdit/...`，并用 `v-if` 控制？是否**未**改用 `v-hasPermi` / 查询 `sys_menu`？无 modelId 却需要增删改时是否已向用户提示？
- [ ] 前端 UI 组件使用是否符合需求（无自定义组件限制，可自由使用 Element Plus 及包含 `lc-*` 的各类自定义组件）？
- [ ] **[临时文件清理]** 开发过程中产生的临时 Python 脚本、dump 文件是否已全部删除？
- [ ] **[浏览器测试 URL 拼接 — G1 联动]** 若为子应用页面，测试 URL 是否已拼接 `/app/{appKey}/dynamic/...` 前缀？`appKey` 是否与 G1 中 `sys_app` 查询结果一致？
- [ ] 是否已进行浏览器端及接口功能验证？
- [ ] **[模块权限 — 默认无权]** 列表/表单是否加载了 `/lowCode/modelRole/currentUserInfo/{modelId}`（或 `useModelPermission`）？初始化时 `can*` 是否默认为 0，权限返回前是否**不**显示增删改等按钮？
- [ ] **[模块权限 — 按钮判断]** 新增/修改/删除/复制/导入/导出/批量/查看详情/保存提交是否均用 `canAdd`/`canEdit`/`canDelete`/`canImport`/`canExport`/`canView`（或 `hasAction`）包裹？事件处理是否有二次校验？
- [ ] **[模块权限 — canList≠canView]** 是否区分了列表权限与详情权限？普通角色「只能看列表不能进详情」场景下，行点击/查看是否正确受 `canView` 控制？
- [ ] **[数据范围 — 不混用]** 通用 `/lowCode/data` 是否交给后端 `sys_lc_model_data_scope` 过滤？若 Groovy/自定义 SQL 绕过通用接口，是否自行校验操作权限与数据范围？
