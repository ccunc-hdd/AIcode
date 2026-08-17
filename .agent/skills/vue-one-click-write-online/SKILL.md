---
name: vue-one-click-write-online
description: 用于「在线一键编写原生 Vue 页面」模式。当用户 @vue-one-click-write-online 或提问「在线一键编写」时触发。【核心差异 vs vue-one-click-write】① 目标数据库必须在用户提示词中直接声明（库名/app_key/连接标识），AI 按提示词切换目标库，禁止「检测 sys_app → 列库等人选」；提示词缺库时仅问一次并等待。② 不读取、不依赖 pageList.md；需求唯一来源是用户提示词。确认库与需求后执行 G0→G2→G3→G4→G5。路径固定 huidiandian-ui/src/views/pc/dynamic/；查目标库元数据白名单；按 pc-element.js 绑控件；系统 API 优先否则 SysLcDataService；禁用 lc-*；落盘 Vue 与 dataServiceSql/<page_code>.sql（须完整 vue_source/custom_sql/req_params_json）并自动执行；写 lowCodeComponents/ 思路；按提示词 appKey + 路径拼接 URL，browser_subagent 完成 T1-T5 后才算完成。
---

# 原生 Vue AI一键编写 Skill 指引 (vue-one-click-write-online)

本 Skill 是 `vue-one-click-write` 的**在线变体**，指导 AI 在已连接在线/多库环境下完成原生 Vue 一键编写。

**与本地版的两个强制差异（最高优先级）**：
1. **目标库由提示词声明**：用户在触发指令中直接写明要切换到哪个数据库（库名 / `app_key` / 连接标识）。AI **按提示词切换**，**禁止**再检测 `sys_app` 后列库等待用户选择；若提示词未声明目标库，**仅允许询问一次**并等待明确答复，未确认前禁止一切开发动作。
2. **不读取 `pageList.md`**：**绝对禁止**检索、打开或依赖 `pageList.md`。页面功能需求的**唯一权威来源是用户提示词中的需求说明**（可同时给出 `page_code`、Vue 路径、访问 URL）。

确认目标库与需求后，在**已切换的目标库**查询元数据白名单，按 `pc-element.js` 映射控件，优先系统自带接口否则编写 `SysLcDataService` 自定义 SQL，使用 Vue 3 + Element Plus（禁用 `lc-*`）实现页面；落盘 Vue 与 `dataServiceSql/<page_code>.sql` 并自动执行入库；生成 `lowCodeComponents/` 思路文档；最后用浏览器按提示词中的 `appKey` 与路径拼接 URL 完成 T1–T5 测试。

---

## 🚨 流程强制执行门禁（Mandatory Gates — 最高优先级，必须逐项通过）

> **[CRITICAL]** 以下门禁是**强制检查点**，AI **在进入每个步骤前必须先自检门禁是否通过，未通过则禁止进入下一阶段**。任何 IDE 工具（包括但不限于 Trae、Cursor、Copilot 等）必须严格按序执行，不得跳过。

| 门禁编号 | 触发时机 | 强制执行动作 | 未通过的阻断措施 |
|---|---|---|---|
| **G1** | **流程启动后的绝对第一步（先于一切）** | ① **从用户提示词解析目标数据库**（库名 / `app_key` / 连接标识等）；② 提示词已声明 → **立即切换到该库**并记录 `app_key`/连接信息；③ 提示词未声明 → **仅询问一次**「请在提示词中说明要切换到哪个数据库」并等待明确答复；④ **禁止**检测 `sys_app` 后列库等人选 | **[STOP]** 目标库未从提示词确认前，**禁止**任何元数据查询、写 Vue、写 SQL、落盘、执行脚本 |
| **G0** | G1 通过后 | ① **禁止读取 `pageList.md`**；② 从**用户提示词**提取功能需求、页面路径/`page_code`/`folder_name`；③ 提示词无需求说明时询问一次并等待 | **[STOP]** 提示词无可用需求且用户未补充时终止，提示："⚠️ 请在提示词中说明页面功能需求（本 Skill 不读取 pageList.md）" |
| **G2** | 编写 Vue 代码前 | ① **G1 已通过**且已从**用户提示词**提取需求；② 已在**提示词指定的目标库**中查询 `sys_lc_model_table` / `sys_lc_model_column` 白名单 | **[STOP]** 禁止在未确认数据库或未取得提示词需求前编写任何代码；**严禁参考、模仿或复制任何已有 Vue 页面结构** |
| **G3** | 生成 SQL 前 | ① 所有涉及的表名已通过 `sys_lc_model_table` 确认；② 所有字段名已通过 `sys_lc_model_column` 确认；③ 数据服务主键已生成为 18-19 位雪花 ID；④ **数据服务 `type` 字段已设为 `'2'`（自定义 SQL 查询，严禁 `'1'`）**；⑤ **已准备完整 `custom_sql` 与完整 `req_params_json`（与 SQL 中全部 `:参数` 一一对应）** | **[STOP]** 禁止使用未在元数据白名单中确认的表名/字段名；禁止 type 使用默认值 `'1'`；禁止 `req_params_json` 为空数组却存在命名参数 |
| **G4** | 页面落盘后 | ① 数据服务 SQL 已自动执行写入数据库；② `lowCodeComponents/` 组件抽取思路 md 文档已生成；③ **`dataServiceSql/<page_code>.sql` 已通过完整性自检（见约束 6.1 / 6.2）** | **[STOP]** 禁止在 SQL 未入库前宣告"编写完成"；禁止交付残缺 SQL（缺 vue_source 正文 / 缺 custom_sql / 缺 req_params_json） |
| **G5** | 宣告完成前 | ① 已使用浏览器打开页面；② T1-T5 测试**全部通过**（有失败项必须先修复再重测） | **[STOP]** 禁止在测试未全部通过前宣告"编写完成"或进入下一个页面 |

> **[ORDER LOCK — 执行顺序铁律]** 门禁顺序固定为：**G1 → G0 → G2 → G3 → G4 → G5**。  
> **收到「在线一键编写」指令后的第一个动作必须是 G1：解析提示词中的目标库并切换**；目标库未确认前，禁止进入 G0 及之后任何步骤。**全程禁止读取 `pageList.md`。**

### 🔑 关键反模式（Anti-Patterns）— 以下行为绝对禁止

> **[CRITICAL — 最高优先级禁令]**

1. **❌ 禁止参考/模仿已有页面结构**：编写页面时，**严禁**读取、参考、模仿或复制项目中任何已有 Vue 页面的 DOM 结构、布局方案和 CSS 样式。**用户提示词中的功能需求说明是本页面唯一的 UI 布局与功能需求权威来源**。AI 必须从零开始独立设计，不得以"参考类似页面"为由照搬。

2. **❌ 禁止在数据库未确认时做任何后续步骤**：必须先完成 G1（从提示词解析并切换目标库）。未确认前禁止：查询元数据、编写 Vue、生成/执行 SQL、落盘、浏览器测试。**禁止**用「检测 `sys_app` 列库等人选」替代提示词声明；**禁止**读取 `pageList.md`。

3. **❌ 禁止跳过门禁 / 乱序执行**：门禁顺序固定 **G1 → G0 → G2 → G3 → G4 → G5**，禁止颠倒。**禁止读取或依赖 `pageList.md`（即使用户仓库里存在该文件也一律忽略）。**

4. **❌ 禁止交付残缺 SQL**：
   - 禁止 `UPDATE ... SET vue_source = ''`、占位符（如 `'<完整Vue源码>'` / `'TODO'`）、注释掉的 UPDATE、或用 `...` 省略正文。
   - 禁止 `INSERT INTO sys_lc_data_service` 缺少 `custom_sql` / `req_params_json` / `page_id` / `type`。
   - 禁止 `req_params_json = '[]'` 或 `NULL`，而 `custom_sql` 中仍存在 `:参数名`。
   - 禁止只写 DELETE/占位 INSERT、把关键字段留空指望默认值。

---

## 核心固定约定（Hard Constraints）

1. **自定义组件抽离分析与 md 文档落盘（CRITICAL — 用于后续解耦规划）**：
   * **触发时机**：单个页面编写完成或多页编写完成后。
   * **分析与汇总**：AI 自动审查刚生成的原生 Vue 页面代码，识别哪些独立 UI 区块或交互逻辑具有高通用复用价值（如统计卡片、自定义轴、高级筛选器等），适合在未来抽取封装为低代码平台的自定义组件。
   * **文件生成约定**：在项目根目录下的 **`lowCodeComponents/`** 文件夹中生成 Markdown 文档，文件命名格式为 **`lowCodeComponents/<page_code>_components_plan.md`**（多页时可为每页各一份或输出汇总文档）。
   * **文档内容结构**：
     - **建议抽离的组件名称**（如 `lc-custom-stats-card`）
     - **功能定位与应用场景**
     - **输入 Props 接口设计**（属性名、数据类型、默认值）
     - **事件 Events & 插槽 Slots 设计**
     - **解耦实现思路**（说明如何将当前手写 Element Plus 原生代码抽取拆分）
   * **[NOTE] 仅生成思路文档**：**此 md 文档仅作为后续组件化演进的方案设计参考，AI 不需要直接去代码库中实现这些自定义组件**。

2. **接口选用优先级与多 SQL 搭配原则（CRITICAL）**：
   * **优先复用系统自带接口**：通用 CRUD `/lowCode/data/${tableName}/list`、字典分类 `/system/categoryTree/tree`、部门 `/system/dept/list`、用户 store、附件上传等。
   * **无自带接口时编写自定义 SQL 数据服务 (`SysLcDataService`)**：服务编码如 `api_stats_*` / `api_chart_*` / `api_native_*`，前端调用 `/lowCode/dataApi/${serviceCode}`。
   * **支持多 SQL 搭配实现复杂功能**：允许且鼓励编写多个独立的数据服务 SQL 脚本，前端并发/链式装配渲染。

3. **前端文件路径与文件夹名称识别规则（CRITICAL）**：
   * 本 Skill **仅且仅支持位于 `huidiandian-ui/src/views/pc/dynamic/` 路径下的 Vue 页面文件**（格式：`huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue`）。
   * **`<folder_name>` 判定逻辑**：
     * **普通表名格式（如 `lc_test`）**：`<folder_name>` 直接为物理主表名，按表名查该模型及关联列。
     * **系统节点 ID 格式（纯数字 ID，如 `1223131` / `317975196424343552`）**：`<folder_name>` 为系统业务节点/子系统分类 ID。此时**优先查询 `sys_lc_model_table` 中 `category_id = '<folder_name>'` 的所有模型物理表及其字段白名单**。
   * **[EXCEPTION INTERRUPT] 路径不符时的中断提醒**：若文件路径不符合 `huidiandian-ui/src/views/pc/dynamic/`，**必须立即终止流程**并提示："⚠️ 不支持当前文件路径！仅支持 `huidiandian-ui/src/views/pc/dynamic/` 路径下的低代码 Vue 页面文件。"

4. **表模型校验与不存在时的中断提醒（CRITICAL）**：
   * **后备全表校验（`sys_lc_model_table`）**：如果在 `category_id` 下没找到需求描述中提及的表，但该表在全库 `sys_lc_model_table` 中通过 `table_name` 查到了，**视作合规放行**，AI 允许直接读取该表的字段白名单并使用。
   * **[EXCEPTION INTERRUPT] 表不存在时的提醒逻辑**：如果需求描述中提到的物理表在 `sys_lc_model_table` 中**完全查不到/不存在**，**必须立即终止一键编写流程，并向用户友好输出提示**："⚠️ 模型数据表不存在！请先创建该模型表"。

5. **需求描述唯一来自用户提示词，禁止读取 `pageList.md`（CRITICAL）**：
   * **本 Skill 不使用、不读取、不依赖 `pageList.md`**。即使工作区存在该文件，也**必须忽略**。
   * **需求权威来源**：用户触发指令 / 对话提示词中的功能需求说明（可同时给出页面中文名、`page_code`、Vue 相对路径、访问 URL）。
   * **路径与 page_code 解析优先级**：
     1. 提示词中的显式路径（`huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue`）；
     2. 当前活动编辑器中的 Vue 文件路径（须符合上述前缀）；
     3. 提示词中的访问 URL（从 `/dynamic/{categoryId}/{pageCode}` 或 `/app/{appKey}/dynamic/...` 反解）。
   * **[EXCEPTION INTERRUPT]** 提示词中**没有**可用的功能需求说明时，询问一次；仍无则终止并提示："⚠️ 请在提示词中说明页面功能需求（本 Skill 不读取 pageList.md）"。

6. **数据服务 SQL 保存路径固定为 `dataServiceSql/<page_code>.sql` 与幂等落库规则**：
   * 生成或修改数据服务 SQL（`sys_lc_data_service` 记录）及页面配置（`sys_lc_page_source` 记录）时，**必须统一写回至 `dataServiceSql/<page_code>.sql`**。
   * **[CRITICAL — SQL 幂等性与主键生成]** 脚本必须具备重复执行能力：新增 `sys_lc_data_service` 数据服务记录时，**主键 `id` 必须生成 18-19 位 64 位数字雪花 ID (Snowflake ID)**，严禁自增 ID（如 1, 2, 3）；编写 `sys_lc_data_service` 记录前先添加预置清除语句，**必须同时通过 `id` 和 `code` 双重匹配进行安全删除**（如 `DELETE FROM sys_lc_data_service WHERE id = '<snowflake_id>' AND code = '<service_code>';`）；对 `sys_lc_page_source` 源码及配置使用 `UPDATE` 或 `INSERT ... ON DUPLICATE KEY UPDATE`。
   * **[CRITICAL — 数据服务 type 字段强制使用 '2']** `sys_lc_data_service.type` 字段定义（`SysLcDataService.java` 注释）：**`'1'` = 基于模型配置，`'2'` = 自定义 SQL 查询**。一键编写流程生成的全部是自定义 SQL 数据服务，**`type` 必须无条件填 `'2'`**。`'1'` 是数据库表的默认值，**绝对禁止不指定 type 字段依赖默认值插入**，这会导致数据服务类型识别错误、API 调用失败。
   * **[CRITICAL — 数据服务必须绑定 page_id]** 新增 `sys_lc_data_service` 记录时，**`page_id` 字段为必填项**，必须设置为当前页面在 `sys_lc_page_source` 表中对应记录的 `id` 值（根据 `page_code` 和 `terminal_type = 'pc'` 查询获取）。**严禁 `page_id` 为 NULL 或填入错误的无关页面 ID**。此字段是数据服务与页面的唯一关联纽带，缺失会导致数据服务无法在前端正确调用和权限校验。
   * **[CRITICAL — 必须包含取消注释的完整 vue_source UPDATE 语句]**：绝对禁止用 SQL 注释（如 `-- UPDATE sys_lc_page_source ...`）替代真实的更新！必须在 `.sql` 脚本中写入**可直接执行的页面源码 UPDATE 语句**，将最新 Vue 代码放入 `vue_source` 字段并执行（详见 **6.1**）。
   * **[CRITICAL — SQL 语句必须完整可执行，禁止残缺交付]**：见下方 **6.1 / 6.2**，写文件前必须自检通过，否则禁止进入 G4 执行与宣告完成。

#### 6.1 页面源码 UPDATE 必须含完整 vue_source（CRITICAL — 零省略）

> **[FORBIDDEN]** 以下均视为交付失败，必须重写后再落盘：
> - `vue_source = ''` / `NULL` / 仅空白
> - `vue_source = '<完整Vue源码>'` / `'TODO'` / `'...'` 等占位符
> - 用 `-- UPDATE ...` 注释掉真实语句
> - 只写 `SET is_customized='1'` 却不更新 `vue_source`
> - 用 `...` / `/* 省略 */` 截断 Vue 正文（缺少 `</template>` / `</script>` / `</style>` 任一段）

**强制模板（`vue_source` 必须是与本地 `.vue` 文件逐字一致的完整源码，单引号转义为 `''`）**：

```sql
UPDATE sys_lc_page_source
SET vue_source = '<与本地 .vue 文件完全一致的完整源码，单引号写成两个单引号>',
    is_customized = '1',
    update_time = NOW()
WHERE page_code = '<page_code>'
  AND terminal_type = 'pc'
  AND page_category = '<folder_name/category_id>';
```

**写文件后自检（全部通过才算完成）**：
1. 文件内存在**未注释**的 `UPDATE sys_lc_page_source`；
2. `SET` 子句含 `vue_source = '...'`，且引号内长度明显大于占位符（应包含 `<template`、`<script`、`<style`）；
3. 与本地 `huidiandian-ui/.../<page_code>.vue` 内容一致（仅 SQL 单引号转义差异）；
4. `WHERE` 含正确的 `page_code` + `terminal_type` +（`page_category` 或 `model_id`）。

#### 6.2 数据服务 INSERT 必须字段齐全且参数声明完整（CRITICAL）

> **[FORBIDDEN]** `INSERT INTO sys_lc_data_service` 缺少下列任一必填列，或 `custom_sql` / `req_params_json` 为空/占位，均视为失败。

**强制完整 INSERT 列清单（缺一不可）**：

| 列名 | 强制值规则 |
|---|---|
| `id` | 18-19 位雪花 ID |
| `name` | 中文服务名称，非空 |
| `code` | 全局唯一服务编码，与前端调用路径一致 |
| `type` | 固定 `'2'` |
| `page_id` | 当前页 `sys_lc_page_source.id`，非 NULL |
| `custom_sql` | **完整可执行 SQL 正文**（非空、非 `'TODO'`、非 `'SELECT 1'` 占位）；含全部业务逻辑 |
| `req_params_json` | **完整参数定义 JSON 数组**（见下）；`custom_sql` 中每个 `:参数名` 必须有对应项 |
| `res_params_json` | 可写 `'[]'` |
| `status` | `'0'` |
| `is_cache` | 建议 `'0'` |
| `is_limit` | 建议 `'0'` |
| `del_flag` | `'0'` |
| `create_by` | 如 `'admin'` |
| `create_time` | `NOW()` |
| `remark` | 一句话功能说明，建议非空 |

**`req_params_json` 强制规则**：
1. 格式必须为 JSON 数组，每项至少含：`name`、`type`、`required`、`description`。
2. 从 `custom_sql` 中提取全部 `:参数名`（如 `:main_id`、`:status`），**每个参数都必须声明**，禁止遗漏。
3. 若 SQL **确实无任何命名参数**，才允许 `req_params_json = '[]'`，并在注释中写明「本服务无入参」。
4. **严禁**：`req_params_json` 为 `NULL`、空字符串、`'{}'`、或 `'[]'` 却 SQL 里仍有 `:xxx`。

**参数定义示例**：
```json
[
  {"name": "main_id", "type": "Long", "required": true, "description": "主记录ID"},
  {"name": "status", "type": "String", "required": false, "description": "状态筛选，可空"}
]
```

**强制完整 INSERT 模板**：

```sql
-- 幂等清除
DELETE FROM sys_lc_data_service WHERE id = 317975196424343552 AND code = 'api_stats_xxx';

INSERT INTO sys_lc_data_service (
  id, name, code, type, page_id,
  custom_sql, req_params_json, res_params_json,
  status, is_cache, is_limit, del_flag, create_by, create_time, remark
) VALUES (
  317975196424343552,
  '统计概览',
  'api_stats_xxx',
  '2',
  317980000000000001,  -- 必须为真实 page_id
  'SELECT t.field_a, t.field_b
   FROM lc_xxx t
   WHERE t.del_flag = ''0''
     AND (IFNULL(:status, '''') = '''' OR t.status = :status)
   ORDER BY t.id DESC',
  '[{"name":"status","type":"String","required":false,"description":"状态筛选，可空"}]',
  '[]',
  '0', '0', '0', '0', 'admin', NOW(),
  '页面统计卡片数据'
);
```

**写文件后自检（全部通过才算完成）**：
1. 每个前端调用的 `/api/lc/data-service/{code}` 都有对应 INSERT（或幂等 UPDATE）；
2. `custom_sql` 非空且包含真实 `SELECT`/`INSERT`/`UPDATE`/`DELETE` 业务语句；
3. `req_params_json` 中的 `name` 集合 **⊇** `custom_sql` 中全部 `:参数名`；
4. `type='2'` 且 `page_id` 为数字（非占位符 `<page_id>`，执行前必须已替换）；
5. SQL 字符串内单引号已按 `''` 转义，脚本可直接执行。

7. **数据服务 SQL 自动执行写入数据库（CRITICAL — 零人工干预）**：
   * **[REQUIRED] 必须自动执行 SQL**：在生成完 `dataServiceSql/<page_code>.sql` 增量 SQL 后，**AI 必须直接通过数据库连接或终端命令行自动将该 SQL 脚本执行进数据库中**。绝对禁止要求用户手动复制。
   * **[PLATFORM-MANAGED EXCEPTION]** 若任务提示词明确声明“G4 平台落库”，则只需生成并自检完整、幂等的 SQL 文件，禁止自行连接数据库；平台会在 Agent 退出后统一执行该文件。此模式下，文件成功生成并通过自检即视为 Agent 侧 G4 完成。
   * **[REQUIRED] 执行前必须通过 6.1 / 6.2 自检**：若 `vue_source` 正文缺失或 `req_params_json` 与 `:参数` 不一致，**禁止执行**，先修复 SQL 文件。

8. **支持使用除 `lc-*` 以外的自定义组件（仅禁用 `lc-*` 低代码自定义组件）**：
   * 页面 UI 控件可使用标准 Element Plus 组件及项目中除 `lc-*` 前缀以外的其他自定义组件。**绝对禁止引入或引用 `lc-*` 自定义低代码组件**。

9. **强制使用数据库实际表名与字段名，禁止臆想（CRITICAL — 最高优先级）**：
   * **核心原则**：所有表名来源于 `sys_lc_model_table.table_name`，所有字段名来源于 `sys_lc_model_column.column_name`。**AI 必须先查库，后写代码，不得基于需求描述或常识推测任何表名或字段名**。
   * **表单项（el-form）**：每一个 `el-form-item` 的 `prop`、`v-model` 绑定字段名，必须逐一与 `sys_lc_model_column` 查询结果核对，字段名零容差。
   * **列表列（el-table-column）**：每一个 `prop` 字段名必须出现在 `sys_lc_model_column` 查询结果中，禁止写驼峰映射或别名猜测。**选项类字段（select / radio / checkbox-group / cascader / tree-select）禁止直接展示存库 id，必须通过 `getLabel` 转成 `label` 文本（见 3.1.2）**。
   * **数据服务 SQL**：SQL 中 `SELECT`、`WHERE`、`ORDER BY` 涉及的所有列名和表名，必须来自已查到的 `sys_lc_model_table` / `sys_lc_model_column` 记录，禁止凭经验拼写列名。
   * **[EXCEPTION INTERRUPT] 字段无法确认时**：若某需求描述中提到的字段在 `sys_lc_model_column` 中完全查不到对应记录，**必须停止该字段的编写，并在对话中提示用户**："⚠️ 字段 `xxx` 在模型列白名单中不存在，请确认字段名或在模型管理中补充该字段配置"，不得用猜测字段名替代。

10. **目标数据库由提示词直接声明（CRITICAL — G1 关卡，流程绝对首步）**：
    * **[MANDATORY HARD STOP — 收到指令后的第一个动作]**：AI **必须先从用户提示词解析目标数据库并完成切换**，再进行需求提取、元数据查询、写代码等后续步骤。
    * **[提示词声明优先]**：用户须在指令中写明目标库，例如：
      - `@vue-one-click-write-online，切换到数据库 xxx / app_key=cfuqr1，一键编写 kcsjzzgzt_6412_0 页面：……需求……`
      - 或明确给出 JDBC/连接名、库名、子应用标识中的任一可唯一定位信息。
    * **处理分支**：
      - **提示词已声明目标库**：记录库名/`app_key`/连接信息，**立即切换**到该库，日志：`[G1 关卡] 按提示词切换到目标库：…`，进入 G0。
      - **提示词未声明**：输出「`[G1 BLOCKING] 请在提示词中说明要切换到哪个数据库（库名或 app_key）`」，**仅问一次并等待**；未答复前禁止后续步骤。
    * **[FORBIDDEN]** **禁止**检测 `sys_app` 后列出数据库清单让用户再选（本 Skill 用提示词替代该交互）。**禁止**在未切换到提示词指定库时查询元数据或执行 SQL。

11. **新建页面专属样式优化重写规则（仅新建页面执行）**：
    * 当页面所有业务功能（CRUD 接口交互、表单、数据服务等）完全编写完成后，**仅针对新建页面（即生成前代码库中不存在该 Vue 文件）**，AI 必须结合页面需求说明，对前端样式进行精细化优化重写与视觉美化（使用现代高级 UI 布局、优雅配色与流畅交互组件样式）。
    * **[CRITICAL — 已有页面禁改样式]** 对于**已存在的旧页面（生成前文件已存在）**，在功能编写完成后，**绝对禁止重写或大幅改动原有样式**，仅针对本次需求新增的功能节点补充最小必要的 CSS，严格保留已有页面的原始样式风格，避免破坏已有布局。

12. **页面编写完成判定与浏览器模拟操作测试规则（CRITICAL — 完成标志 G5）**：
    * **必须打开页面模拟操作**：在完成一个页面的 Vue 源码落盘与 SQL 脚本自动执行后，**严禁直接宣告完成**。AI 必须使用 `browser_subagent` 打开该页面并进行真实用户模拟操作（包含菜单导航、列表渲染、查询过滤、表单新增/编辑/保存、删除确认、自定义 SQL 接口与图表验证等）。
    * **功能点全通过才算完成**：必须对需求说明中涉及的所有功能点逐一测试验证，所有功能点模拟使用均成功通过后，该页面的编写工作才算正式完成。若测试中发现报错、白屏或交互异常，必须立即定位并修复代码，重新运行模拟操作测试，直到完全通过为止。

13. **表单字段控件映射与组件选择规范（CRITICAL — 参考 pc-element.js）**：
    * 编写表单项 (`el-form-item`) 时，AI 必须查阅 `sys_lc_model_column` 表中字段的 `component_type` (控件类型) 或字段物理类型，严格按照 `huidiandian-ui/src/utils/sfc-generator/mapping/pc-element.js` 中的策略规则匹配相应的 Element Plus 组件或项目自定义组件（如 `input`, `textarea`, `input-number`, `select`, `cascader`, `tree-select`, `radio`, `checkbox`, `checkbox-group`, `switch`, `date-picker`, `time-picker`, `time-select`, `rate`, `slider`, `color-picker`, `transfer`, `editor`, `code-editor`, `input-relate`, `image-upload`, `audio`, `video`, `upload`, `city-select`, `relate-dept`, `relate-user`, `map`, `remark` 等）。

14. **待办事项与消息提醒特别说明（CRITICAL）**：
    * 当页面需求涉及"待办事项"或"消息提醒"功能时，AI 必须从系统消息表 **`sys_message`** 中查询相关数据，以数据列表形式在页面上展示。列表中的每条消息点击后，跳转至对应业务模块的业务数据表单页面。
    * **[CRITICAL — 仅查询展示，禁做业务操作]** 该功能的实现**仅限于数据查询与列表展示**，**绝对禁止**在页面中实现以下任何功能：
      - 消息的"已读/未读"状态标记或变更
      - 消息的"处理"、"办理"、"审批"等业务流程操作
      - 消息的删除、归档、撤回等数据变更操作
      - 任何与消息处理相关的状态流转逻辑
    * 其本质是一个**只读的消息数据汇总入口**，用户点击某条消息后，系统仅做路由跳转至对应业务表单页面，具体业务处理在目标页面中完成。

15. **页面间跳转地址必须从数据库获取（CRITICAL）**：
    * 当页面中需要实现跳转到其他页面时（如点击列表行跳转详情、消息点击跳转业务表单、按钮跳转关联页等），**绝对禁止硬编码猜测路径**，也**禁止自行拼接** `/dynamic/{表名}/{pageCode}` 后直接使用。
    * **[REQUIRED — 两步查库]** 跳转地址必须按下列顺序从数据库取得：
      1. **先查 `sys_lc_page_source` 定位目标页**：按 `terminal_type`（与当前页一致，通常 `pc`）匹配真实存在的页面；优先级为：
         - 同 `page_category`（同一目录/folder）下的其他页面；
         - `page_code` / `page_name` 含关联关键词（目标模型表名、业务模块名）的页面；
         - 表单/详情页：带 `_form`、`_detail` 后缀或名称含「表单」「详情」的页面。
      2. **再查 `sys_lc_page_registry.route_path` 取真实路由**：用上一步得到的 `page_code` + `terminal_type` +（`model_id` 或 `page_category`）查询注册表，**`route_path` 才是最终写入 `router.push` / `getRoutePath` / `link` 的地址**。
    * **[REQUIRED — 跳转写法]** 前端统一使用 `router.push(getRoutePath(routePath + '?id=' + id + '&mode=view'))` 等形式；子应用前缀由 `getRoutePath`/`getAppPath` 自动补全，**禁止**把 `/app/{appKey}` 写进注册表路径或硬编码进源码。
    * **[EXCEPTION INTERRUPT]** 若 `sys_lc_page_source` 匹配不到目标页，或匹配到了但 `sys_lc_page_registry` 无对应 `route_path`（页面未发布），**必须中断并提示用户**：「⚠️ 未找到合适的目标跳转页面 / 目标页尚未发布注册路由，请确认目标页面是否已创建并发布。」**绝对禁止**退而求其次使用推测路径。

16. **功能按钮权限必须按模型 id 查询角色模块权限（CRITICAL）**：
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

17. **禁止参考已有页面结构编写新页面（CRITICAL — 唯一需求来源原则）**：
    * **[核心禁令]** 编写新页面或改造已有页面时，**绝对禁止读取、参考、模仿或复制项目中任何已有 Vue 页面**（包括但不限于：工作门户、列表页模板、仪表板、表单页等任何 `.vue` 文件）的 DOM 结构、布局方案、组件排列方式或 CSS 样式。
    * **[唯一合法需求来源]** 页面布局和功能的**唯一权威来源是用户提示词中的功能需求说明**（本 Skill **不读** `pageList.md`）。AI 必须严格按提示词中的功能点、布局与交互说明从零设计。
    * **[正确做法]** 在编写页面代码时，AI 应该：
      - 逐条阅读用户提示词中的功能需求说明
      - 根据需求描述中的关键词（如"列表"、"表单"、"统计卡片"、"图表"等）独立设计 `<template>` 结构
      - 使用 Element Plus 标准组件和项目自定义组件（除 `lc-*` 外）组装 UI
      - 自行设计 CSS 样式，不照搬任何已有页面的样式方案
    * **[违规识别]** 以下行为均属违规，必须严格避免：
      - 在编写代码前读取其他 `.vue` 文件"作为参考"
      - 复制已有页面的 `<template>` 结构只修改字段名
      - 照搬已有页面的布局骨架（如侧边栏+主内容区比例、卡片排列方式等）
      - 参考已有工作门户的统计卡片样式来设计新页面

---

### 第一步：按提示词切换目标数据库（🚨 门禁 G1 — 绝对首步，先于一切）

> **[G1 GATE — BLOCKING]** 收到「在线一键编写」指令后，**本步骤是唯一允许的第一个动作**。  
> **在提示词目标库未确认/未切换之前，禁止进入第二步及之后任何步骤**（含查元数据、写 Vue、写 SQL、落盘、测试）。**禁止读取 pageList.md。禁止列库等人选。**

0. **从提示词解析并切换目标库**：
   * **解析**：在用户指令中查找库名、`app_key`、连接名/JDBC 标识等可唯一定位目标库的信息。
   * **已声明**：立即切换数据源/连接至该库，输出「`[G1 关卡] 按提示词切换到目标库：{标识}`」，记录 `app_key`（若有）与连接信息后进入第二步。
   * **未声明**：输出「`[G1 BLOCKING] 请在提示词中说明要切换到哪个数据库（库名或 app_key）`」，**仅询问一次并等待**；得到明确答复并完成切换后才进入第二步。
   * **[G1 PASS — 记录 appKey]** 后续所有元数据查询、SQL 执行、浏览器测试 URL 均基于提示词确认的目标库 / `app_key`。
   * **[FORBIDDEN]** 不得查询 `sys_app` 列表后让用户再选；不得在默认库上直接开工。

---

### 第二步：从提示词定位页面并提取需求（🚨 门禁 G0 — 不读 pageList）

> **[G0 GATE]** **仅在 G1 通过后**执行。通过 G0 后方可进入第三步。  
> **[CRITICAL]** **禁止打开、检索或解析 `pageList.md`**。

1. **定位页面路径与 `page_code`**：
   * 优先使用提示词中的 Vue 路径或访问 URL 反解出 `<folder_name>` 与 `page_code`。
   * 其次使用当前活动文档路径（须符合 `huidiandian-ui/src/views/pc/dynamic/`）。
   * 校验路径前缀；不合规则终止并提示仅支持该路径。
   * 若用户在同一提示词中列出多个页面（路径或 page_code 清单），按清单逐个处理；**不得**为此去读 `pageList.md`。

2. **从提示词提取功能需求（G0 核心检查项）**：
   * 提取用户指令中的功能需求说明段落，作为后续编码的**唯一需求依据**。
   * **[G0 FAIL → STOP]** 提示词无需求说明且补充询问后仍无 → 终止并提示："⚠️ 请在提示词中说明页面功能需求（本 Skill 不读取 pageList.md）"。
   * **[G0 PASS]** 已拿到明确需求文本；**即使存在 `pageList.md` 也一律忽略**。

---

### 第三步：在已确认的目标库中查询元数据与表匹配/容错校验

> **前置条件**：G1（已按提示词切换目标库）+ G0（已从提示词提取需求，未读 pageList）均已通过。  
> 本步骤的所有查询**必须连接 G1 按提示词切换后的目标数据库**，禁止连错库。

1. **查询页面配置 (`sys_lc_page_source`)**：
   * 根据 `page_code` 查询 `sys_lc_page_source` 表，获取基础字段（含页面 `id`，供数据服务 `page_id` 使用）。

2. **智能查询模型表与列定义（关联优先 + 全表容错 + 不存在阻断）**：
   * **按 category_id 检索**：若 `<folder_name>` 是节点 ID，查询 `WHERE category_id = '<folder_name>'`。
   * **全表兜底放行**：对于未能匹配上的表，在 `sys_lc_model_table` 中通过 `table_name` 检索，找到则视作放行。
   * **不存在阻断**：全表均查不到的表，立即中断并弹窗提示"表不存在"。
   * **加载字段白名单**：从 `sys_lc_model_column` 批量查出物理列名白名单。

---

### 第四步：原生 Vue 代码实现与 API / SQL 数据服务整合（🚨 门禁 G2/G3）

> **[G2 GATE]** 编写 Vue 代码前，必须已通过 G1+G0（需求来自提示词），且元数据白名单已在提示词指定目标库查询完成。
> **[G3 GATE]** 编写 SQL 前，必须已通过 G3（所有表名/字段名已在白名单中确认）。

#### 3.1 异步数据加载规范

* 统一导入 API 请求工具 `import request from '@/utils/request';`。
* 页面数据加载**必须在 `onMounted` 中发起**，顺序为：先加载字典/下拉依赖数据（如 `/system/categoryTree/tree`），后加载主列表/主表单数据。
* **[CRITICAL — 下拉框动态绑定]**：对于分类/字典类型字段（如 `status`、`category_id`），必须在 `onMounted` 中请求 `/system/categoryTree/tree` 获取选项数组并赋给 `ref([])`，在 `<el-select>` 中通过 `v-for` 渲染。**严禁在 template 中硬编码静态 `<el-option>` 选项**。
* 所有异步请求必须包裹 `loading` 状态，使用 `ref(false)` 控制 `v-loading` 或 `ElLoading`，请求结束（含异常）时统一关闭。
* 错误处理统一使用 `ElMessage.error(err.message || '操作失败')` 弹出提示，**禁止** `console.error` 替代用户提示。

#### 3.1.1 分类树接口取值格式（CRITICAL — 必须严格按此格式绑定）

> 权威来源：后端 `CategoryNode` VO（`SysCategoryTreeController.tree`）。**展示字段是 `label`，绑定值是 `id`**。禁止使用 `name`、`node_name`、`nodeName` 作为 label（这些字段在接口返回中不存在或不可靠）。

**请求**

```javascript
const res = await request({
  url: '/system/categoryTree/tree',
  method: 'get',
  params: { categoryType: `${tableName}_${columnName}` } // 固定格式：表名_字段名
});
```

**响应结构**

```json
{
  "code": 200,
  "data": [
    {
      "id": 317975196424343552,
      "label": "选项名称",
      "value": "可选的业务值(node_value)",
      "parentId": 0,
      "type": "lc_xxx_status",
      "sort": 10,
      "children": []
    }
  ]
}
```

| 字段 | 类型 | 用途 | 前端绑定 |
|---|---|---|---|
| `id` | Long | 节点主键 | **选项 value / 表单存库值**（`:value="item.id"`） |
| `label` | String | 节点显示名（来自 `node_name`） | **选项展示文本**（`:label="item.label"`） |
| `value` | String | 业务附加值（`node_value`） | 一般不用于选项 value；勿与 `id` 混淆 |
| `parentId` | Long | 上级节点 ID | 树构建/过滤时用 |
| `type` | String | 类别标识（即 `categoryType`） | 一般不绑 UI |
| `sort` | Integer | 排序号 | 一般不绑 UI |
| `children` | Array | 子节点（同结构） | 树/级联组件用 |

**后端行为说明**：当树仅有一个根节点且存在 `children` 时，接口会**直接返回该根的 children**（已剥掉根节点），此时 `res.data` 本身就是可用的选项数组。

**前端取值（按组件类型）**

```javascript
// 扁平选项（select / radio / checkbox / checkbox-group / transfer）
// 防御性写法：兼容「已剥根」与「仍带根节点」两种返回
const options = (res.data?.[0]?.children) ? res.data[0].children : (res.data || []);

// 树形选项（cascader / tree-select / 左侧分类树）
// 直接使用 data（已是树或扁平可挂 children 的节点列表）
const treeOptions = res.data || [];
```

**组件绑定模板（必须与 `pc-element.js` 一致）**

```html
<!-- el-select -->
<el-option v-for="item in xxxOptions" :key="item.id" :label="item.label" :value="item.id" />

<!-- el-radio / el-checkbox-group -->
<el-radio v-for="item in xxxOptions" :key="item.id" :label="item.id">{{ item.label }}</el-radio>

<!-- el-cascader / el-tree-select -->
:props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
```

**完整加载示例**

```javascript
const statusOptions = ref([]);

const loadStatusOptions = async () => {
  const res = await request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: `${tableName}_status` }
  });
  if (res.code === 200) {
    statusOptions.value = (res.data?.[0]?.children) ? res.data[0].children : (res.data || []);
  }
};

onMounted(() => {
  loadStatusOptions(); // 先加载字典
  getList();           // 再加载主数据
});
```

**常见错误（禁止）**

| 错误写法 | 正确写法 |
|---|---|
| `:label="item.name"` / `item.node_name` | `:label="item.label"` |
| `:value="item.value"` | `:value="item.id"`（业务字段存的是分类节点 id） |
| `props: { label: 'name', value: 'value' }` | `props: { label: 'label', value: 'id', children: 'children' }` |
| 直接 `xxxOptions = res.data[0]`（单个根对象） | 取数组：`res.data` 或 `res.data[0].children` |

#### 3.1.2 列表页选项字段必须将 id 转成文本（CRITICAL）

> **[CRITICAL]** 列表 `el-table` 中，凡 `component_type` 为 **单选 (`radio`)、下拉 (`select`/`options`)、复选 (`checkbox-group`)、级联 (`cascader`)、树选择 (`tree-select`)** 的列，**禁止直接展示存库的 id**，必须转成选项 `label` 文本后再显示。

**适用控件类型**

| `component_type` | 存库值形态 | 列表展示要求 |
|---|---|---|
| `select` / `options` / `radio` | 单个 id | 显示对应 `label` |
| `checkbox-group` | id 数组或 JSON 字符串（如 `"[1,2]"`） | 多个 `label` 用逗号拼接 |
| `cascader` / `tree-select` | 单个 id（叶子或节点） | 在树中递归查找后显示 `label` |

**推荐方案（与低代码 Runtime `getLabel` 一致）：前端选项反查**

1. `onMounted` 中先按 3.1.1 加载各选项字段的分类树数据到 `xxxOptions`。
2. 列表列使用自定义插槽，调用 `getLabel(options, row.field)`，**禁止** `<el-table-column prop="status" />` 直接绑原始 id。

```javascript
/** 选项类字段判定 */
const isOptionsField = (componentType) =>
  ['select', 'options', 'cascader', 'tree-select', 'radio', 'checkbox-group'].includes(componentType);

/** id → 文本（支持树节点、多选数组、JSON 字符串） */
const getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = JSON.parse(value); } catch { valArr = value; }
  }
  const resolve = (val) => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id !== undefined ? node.id : node.value) === String(val)) {
        return node.label; // CategoryNode 展示字段固定为 label
      }
      if (node.children?.length) stack.push(...node.children);
    }
    return val; // 未匹配时回退原值，避免空白
  };
  if (Array.isArray(valArr)) return valArr.map(v => resolve(v)).join(', ');
  return resolve(valArr);
};
```

```html
<!-- 普通文本列：可直接 prop -->
<el-table-column prop="title" label="标题" />

<!-- 选项列：必须用插槽 + getLabel，禁止直接展示 id -->
<el-table-column prop="status" label="状态">
  <template #default="{ row }">
    {{ getLabel(statusOptions, row.status) }}
  </template>
</el-table-column>

<el-table-column prop="tags" label="标签">
  <template #default="{ row }">
    {{ getLabel(tagsOptions, row.tags) }}
  </template>
</el-table-column>

<el-table-column prop="category_id" label="分类">
  <template #default="{ row }">
    {{ getLabel(categoryIdOptions, row.category_id) }}
  </template>
</el-table-column>
```

**备选方案（自定义 SQL 列表）**：若列表走 `SysLcDataService`，可在 SQL 中 `LEFT JOIN sys_category_tree` 取 `node_name`，别名固定为 `字段名 + Name`（如 `statusName`），列直接绑 `prop="statusName"`。此时前端仍可不写 `getLabel`，但**同一列表禁止混用两种方案导致重复或漏转**。

**常见错误（禁止）**

| 错误 | 正确 |
|---|---|
| `<el-table-column prop="status" />` 直接显示数字 id | `#default` 中 `getLabel(statusOptions, row.status)` |
| 只加载了筛选项、列表列未转文本 | 筛选项与列表列共用同一份 Options，列表必须 `getLabel` |
| 多选只显示第一个 id | `getLabel` 对数组做 `join(', ')` |
| 级联未递归 `children` | `getLabel` 必须 DFS/栈遍历整棵树 |

* **是否分页根据需求描述决定**：需求中明确提到"列表"、"查询"、"表格"且数据量不确定时，默认启用分页；明确是"工作台"、"统计大屏"、"图表"等聚合展示场景时，不使用分页直接加载全量数据。
* 启用分页时，统一使用如下参数结构：
  ```javascript
  const queryParams = reactive({ pageNum: 1, pageSize: 20, /* 业务查询字段 */ });
  ```
  分页组件统一使用 `<el-pagination layout="total, sizes, prev, pager, next" ... />`。
* CRUD 列表接口统一走 `/lowCode/data/${tableName}/list`，参数透传 `queryParams`。

#### 3.3 表单校验规范

* 所有表单使用 `el-form :model="form" :rules="rules" ref="formRef"` 声明，提交前执行 `formRef.value.validate()`。
* **校验规则生成策略**（优先级从高到低）：
  1. 需求描述中**明确提及"必填"、"不能为空"等**的字段，设置 `required: true`。
  2. 需求描述**未详细描述**校验规则时，**默认将 `sys_lc_model_column` 中第一个字段设置为必填**，其余字段不强制。
  3. 字段类型为数字（`int`/`decimal`）时，附加 `type: 'number'` 校验；邮箱字段附加 `type: 'email'`；手机号字段附加对应正则。

#### 3.4 表单字段组件匹配与选择规范（参考 pc-element.js）

编写 `<el-form>` 中的 `<el-form-item>` 时，AI 必须读取 `sys_lc_model_column` 表中字段的 `component_type` (控件类型) 或依据字段物理类型，严格参照 `huidiandian-ui/src/utils/sfc-generator/mapping/pc-element.js` 策略映射表选择对应的 Element Plus 或自定义 UI 组件：

| 控件类型 (`component_type`) | 匹配组件模板 | 说明 / 只读态处理 |
| --- | --- | --- |
| `input` / 默认 `default` | `<el-input v-model="form.colName" placeholder="请输入..." />` | 只读态：`<span>{{ form.colName }}</span>` |
| `textarea` | `<el-input type="textarea" :rows="3" v-model="form.colName" placeholder="请输入..." />` | 只读态：`<div style="white-space: pre-wrap">{{ form.colName }}</div>` |
| `input-number` | `<el-input-number v-model="form.colName" placeholder="请输入..." />` | 只读态：`<span>{{ form.colName }}</span>` |
| `select` | `<el-select v-model="form.colName" placeholder="请选择..." style="width: 100%"><el-option v-for="item in colNameOptions" :key="item.id" :label="item.label" :value="item.id" /></el-select>` | 只读态：`<span>{{ getLabel(colNameOptions, form.colName) }}</span>` |
| `cascader` | `<el-cascader v-model="form.colName" :options="colNameOptions" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择..." style="width: 100%" />` | 级联选择组件 |
| `tree-select` | `<el-tree-select v-model="form.colName" :data="colNameOptions" :props="{ label: 'label', value: 'id', children: 'children' }" placeholder="请选择..." style="width: 100%" />` | 树形下拉选择组件 |
| `radio` | `<el-radio-group v-model="form.colName"><el-radio v-for="item in colNameOptions" :key="item.id" :label="item.id">{{ item.label }}</el-radio></el-radio-group>` | 单选框组 |
| `checkbox` | `<el-checkbox v-model="form.colName" label="说明文本" :disabled="isReadOnly" />` | 单个复选框 |
| `checkbox-group` | `<el-checkbox-group v-model="form.colName"><el-checkbox v-for="item in colNameOptions" :key="item.id" :label="item.id">{{ item.label }}</el-checkbox></el-checkbox-group>` | 复选框组 |
| `switch` | `<el-switch v-model="form.colName" :disabled="isReadOnly" />` | 开关组件 |
| `date-picker` | `<el-date-picker v-model="form.colName" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />` | 日期选择器 |
| `time-picker` | `<el-time-picker v-model="form.colName" value-format="HH:mm:ss" placeholder="选择时间" style="width: 100%" />` | 时间选择器 |
| `time-select` | `<el-time-select v-model="form.colName" value-format="HH:mm:ss" placeholder="选择时间" style="width: 100%" />` | 时间下拉选择器 |
| `rate` | `<el-rate v-model="form.colName" :disabled="isReadOnly" />` | 评分组件 |
| `slider` | `<el-slider v-model="form.colName" :disabled="isReadOnly" />` | 滑块组件 |
| `color-picker` | `<el-color-picker v-model="form.colName" :disabled="isReadOnly" />` | 颜色选择器 |
| `transfer` | `<el-transfer v-model="form.colName" :data="colNameOptions" :props="{ label: 'label', key: 'id' }" />` | 穿梭框 |
| `editor` | `<Editor v-model="form.colName" :min-height="500" />` | 富文本编辑器 (只读态：`<div v-html="form.colName" class="editor-content-view"></div>`) |
| `code-editor` | `<MonacoEditor v-model="form.colName" language="javascript" height="500px" :read-only="isReadOnly" />` | Monaco代码编辑器 |
| `input-relate` | `<RelatedField v-model="form.colName" table-name="tableName" column-name="colName" dialog-type="select" show-type="title" placeholder="请选择..." :disabled="isReadOnly" />` | 关联字段弹窗选择 |
| `image-upload` | `<image-upload v-model="form.colName" :action="getUploadAction('tableName')" :disabled="isReadOnly" />` | 图片上传组件 |
| `audio` | `<audio-upload v-model="form.colName" :action="getUploadAction('tableName')" :disabled="isReadOnly" />` | 音频上传组件 |
| `video` | `<video-upload v-model="form.colName" :action="getUploadAction('tableName')" :disabled="isReadOnly" />` | 视频上传组件 |
| `upload` | `<file-upload v-model="form.colName" :action="getUploadAction('tableName')" :disabled="isReadOnly" />` | 附件上传组件 |
| `city-select` | `<city-select v-model="form.colName" placeholder="请选择城市" :disabled="isReadOnly" />` | 城市选择组件 |
| `relate-dept` | `<el-cascader v-model="form.colName" :options="colNameOptions" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择部门" style="width: 100%" />` | 部门关联级联 |
| `relate-user` | `<RelatedField v-model="form.colName" table-name="tableName" column-name="colName" dialog-type="select" show-type="title" placeholder="请选择用户" :disabled="isReadOnly" />` | 用户关联选择器 |
| `map` | `<map-select v-model="form.colName" placeholder="请选择位置" :disabled="isReadOnly" />` | 地图选择组件 |
| `remark` | `<div class="remark-field" style="border-left: 3px solid #409eff; padding: 6px 0 6px 12px; margin-bottom: 4px;"><p style="margin: 0; color: #606266; font-size: 14px; line-height: 1.6;">{{ form.colName || '暂无说明' }}</p></div>` | 静态说明展示块 |

#### 3.5 数据服务 SQL 开发五步法（优先级低于系统自带 API）

> 当系统没有现成 API 时，使用 `sys_lc_data_service` 编写自定义 SQL 数据服务。**五步必须按序执行，不得跳步**。

**第一步：需求分析**
- 明确接口类型：查询类（`SELECT`）或数据处理类（`INSERT / UPDATE / DELETE`）。
- 明确功能目标：解决页面上哪个静态数据点或业务诉求。
- 明确入参：前端传递哪些条件参数（如 `main_id`、状态、时间范围）。
- 产出：接口名称（`name`）、服务编码（`service_code`，如 `api_stats_xxx` / `api_chart_xxx` / `api_native_xxx`）、备注（`remark`）。

**第二步：确认模块（表名）**
- 从 `sys_lc_model_table` 查询确认接口涉及的数据表 `table_name`。
- 主表 + 关联子表结构时，确认 `sys_lc_data_relation` 中间表使用方式。
- **禁止使用未在 `sys_lc_model_table` 中查到的表名**。

**第三步：确认字段**
- 从 `sys_lc_model_column` 查询相关表字段，**禁止 `SELECT *`**，按需精选字段。
- 需要显示字典名称的字段，联表查询 `sys_category_tree` 取 `node_name`，别名固定为 `字段名 + Name`（如 `category_idName`）：
  ```sql
  LEFT JOIN sys_category_tree cat ON t.status_id = cat.id
  SELECT cat.node_name AS status_idName
  ```

**第四步：设置关联条件**
- 明确表间关联字段（外键、`relate_id`、`main_id`、字典 id 等）与关联类型（`LEFT JOIN / INNER JOIN`）。
- 中间表关联条件固定写法：
  ```sql
  WHERE r.main_table = 'lc_xxx' AND r.main_id = :mainId AND r.field_name = 'yyy'
  ```

**第五步：编写 SQL（规范红线）**
- **主键 ID 规范**：新增 `sys_lc_data_service` 记录的 `INSERT` 语句中，主键 `id` 必须生成为 18-19 位数字雪花 ID（Snowflake ID），例如 `317975196424343552`，禁止使用 1、2 等自增小整数值。
- **[CRITICAL — type 字段非默认值]** `sys_lc_data_service.type` 字段定义（见 `SysLcDataService.java`）：**`'1'` = 基于模型配置，`'2'` = 自定义 SQL 查询**。一键编写生成的数据服务全部为自定义 SQL 查询，**`type` 必须填 `'2'`，严禁盲目使用默认值 `'1'`**。
- **[CRITICAL — page_id 必填]** 新增 `sys_lc_data_service` 记录时，**`page_id` 字段必须填入当前页面的 `sys_lc_page_source.id`**（通过 `SELECT id FROM sys_lc_page_source WHERE page_code = '<page_code>' AND terminal_type = 'pc'` 查询获取）。**`page_id` 为 NULL 的数据服务将无法在页面中正常调用**。
- **[CRITICAL — custom_sql 与 req_params_json 必须完整]**：
  - `custom_sql` 必须写入**完整业务 SQL 正文**，禁止空串、占位符、`SELECT 1`。
  - `req_params_json` 必须为 JSON 数组，格式 `[{"name":"...","type":"...","required":true/false,"description":"..."}]`；`custom_sql` 中每个 `:参数名` **必须**在数组中有对应项。
  - 无入参时才允许 `'[]'`，并注释说明「本服务无入参」。
  - 完整列清单与模板见 **约束 6.2**。
- **[CRITICAL — 表/子查询别名命名避坑规则]**：**绝对禁止使用以字母 `t` 结尾的单词作为表别名或子查询别名**（如严禁使用 `latest`、`result`、`list` 等）。因为低代码引擎 `normalizeDataServiceSql` 的正则在匹配 `t.列名 ... :参数` 时，会将以 `t` 结尾的别名（如 `latest.max_id` 中的 `lates` + `t.`）误判定为 `t.` 匹配，从而导致前端传递的入参名（如 `:nickName`）被引擎误改写为 `:max_id` 致使筛选参数失效！**推荐使用 `agg_row`、`sub_q`、`tbl` 等绝不以 `t` 结尾的别名**。
- 入参使用 **`:参数名`** 命名参数写法（禁止 `#{param}`、禁止 `${}` 拼接），并同步写入 `req_params_json`。
- 固定已知的表名、字段名**直接在 SQL 中硬编码**，禁止动态参数传表名/字段名（防 BadSqlGrammarException）。
- `ORDER BY` 只使用确认存在的字段，避免用 `create_time` 等不确定列。
- 业务表查询统一加 `del_flag = '0'` 条件。
- 查询 SQL **不写分页语句**（引擎自动追加 `LIMIT / OFFSET`）。
- 示例结构：
  ```sql
  -- 服务编码: api_stats_overview
  -- 入参: :deptId (Long, 非必填, 部门ID过滤)
  SELECT
    t.field_a,
    t.field_b,
    cat.node_name AS status_idName
  FROM lc_xxx t
  LEFT JOIN sys_category_tree cat ON t.status_id = cat.id
  WHERE t.del_flag = '0'
    AND (:deptId IS NULL OR t.dept_id = :deptId)
  ORDER BY t.sort_order ASC
  ```
  对应 `req_params_json`：
  ```json
  [{"name":"deptId","type":"Long","required":false,"description":"部门ID过滤，可空"}]
  ```

#### 3.6 通用接口代码参考（前端调用模板）

**分类树 / 字典选项（`/system/categoryTree/tree`）** — 详见 **3.1.1**
```javascript
const loadDictOptions = async (columnName, optionsRef) => {
  const res = await request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: `${tableName}_${columnName}` }
  });
  if (res.code === 200) {
    optionsRef.value = (res.data?.[0]?.children) ? res.data[0].children : (res.data || []);
  }
};
// 模板绑定：:label="item.label"  :value="item.id"
```

**列表（通用接口）**
```javascript
const getList = async () => {
  const res = await request({ url: `/lowCode/data/${tableName}/list`, method: 'get', params: queryParams });
  if (res.code === 200) { list.value = res.rows || []; total.value = res.total || 0; }
};
```

**数据服务调用（自定义 SQL）**
```javascript
const loadByService = async () => {
  const res = await request({ url: `/api/lc/data-service/${serviceCode}`, method: 'post', data: { main_id: recordId.value } });
  if (res.code === 200 && Array.isArray(res.data)) { list.value = res.data; }
};
```

**查看详情**
```javascript
const loadDetail = async () => {
  const res = await request({ url: `/lowCode/data/${tableName}/${currentId.value}`, method: 'get' });
  if (res.code === 200 && res.data) {
    const row = res.data;
    if (row.attachment && typeof row.attachment === 'string') {
      try { row.attachment = JSON.parse(row.attachment); } catch { row.attachment = []; }
    }
    Object.assign(form, row);
  }
};
```

**新增 / 编辑 / 复制提交**
```javascript
const onSubmit = async () => {
  await formRef.value.validate(async (valid) => {
    if (!valid) return;
    submitLoading.value = true;
    try {
      const postData = { ...form };
      if (Array.isArray(postData.attachment)) postData.attachment = JSON.stringify(postData.attachment);
      if (currentMode.value === 'copy') delete postData.id;
      const isEdit = currentMode.value === 'edit';
      const res = await request({
        url: isEdit ? `/lowCode/data/${tableName}/${currentId.value}` : `/lowCode/data/${tableName}`,
        method: isEdit ? 'put' : 'post',
        data: postData
      });
      if (res.code === 200) { ElMessage.success('保存成功'); getList(); }
      else ElMessage.error(res.msg || '提交失败');
    } finally { submitLoading.value = false; }
  });
};
```

**删除**
```javascript
const handleDelete = (row) => {
  const delIds = row?.id || ids.value.join(',');
  ElMessageBox.confirm('是否确认删除选中的数据项？', '提示', { type: 'warning' })
    .then(() => request({ url: `/lowCode/data/${tableName}/${delIds}`, method: 'delete' }))
    .then(() => { getList(); ElMessage.success('删除成功'); })
    .catch(() => {});
};
```

* Props 强解构与声明：`defineProps({ id, mode })`。

---


### 第五步：文件落盘、SQL 自动执行与自定义组件抽取分析（🚨 门禁 G4）

> **[G4 GATE]** 页面源码落盘后，必须确保 SQL 已自动执行入库且组件思路文档已生成，方可通过 G4 进入第五步。

0. **新建页面样式优化重写（仅限新建页面）**：
   * 页面功能逻辑与交互编写完毕后，若该页面为新建页面（生成前原文件不存在），AI 根据页面需求对 Vue 文件中的 `<style scoped>` 进行样式优化重写与视觉美化。
   * 若该页面为已有页面修改，跳过样式重写步骤，保留原有样式结构不变，避免破坏已有 UI。

1. **新建/更新本地 Vue 前端文件**：
   * 将原生 Vue 代码写回或自动按路径创建为 `huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue`。

2. **SQL 写入 `dataServiceSql/<page_code>.sql` 并自动连接数据库执行（G4 核心动作）**：
   * 使用工具写入 `dataServiceSql/<page_code>.sql`，必须确保包含可直接执行的真实 `UPDATE sys_lc_page_source SET vue_source = '...'` 语句（严禁写成 SQL 注释 `--`）。
   * **[G4 GATE — SQL 完整性强制自检]** 写文件后、执行前必须逐项核对 **约束 6.1 / 6.2**：
     - `vue_source` 含完整 Vue 正文（含 `<template` / `<script` / `<style`），非空、非占位；
     - 每条数据服务 INSERT 含完整 `custom_sql`；
     - `req_params_json` 覆盖 `custom_sql` 中全部 `:参数名`；
     - `type='2'`、`page_id` 为真实数字。
     任一不通过 → **STOP**，修复后再执行。
   * **[G4 GATE — REQUIRED]** 通过终端或数据库客户端**自动**将该 SQL 脚本执行进数据库中，完成 `sys_lc_data_service` 与 `sys_lc_page_source` 的持久化同步。**SQL 未落库前禁止宣告"编写完成"**。

3. **生成 `lowCodeComponents/` 自定义组件解构思路 Markdown 文档 [REQUIRED]**：
   * 使用 `write_to_file` 工具在 **`lowCodeComponents/`** 目录下创建实现思路文档 `lowCodeComponents/<page_code>_components_plan.md`（如果文件夹不存在会自动创建）：
     ```markdown
     # 页面 [<page_code>] 可抽取自定义组件实现思路设计

     ## 1. 可抽离组件清单汇总
     - **组件 1**：`lc-custom-xxx`（描述其功能与复用场景）
     - **组件 2**：`lc-custom-yyy`

     ## 2. 详细接口设计与解耦方案
     ### 2.1 组件 `lc-custom-xxx`
     - **Props**：`id`, `data-source-api`...
     - **Events/Slots**：`on-change`, `#header`
     - **实现思路**：如何从当前页面原生 Element Plus DOM 提取剥离...
     ```
   * **提醒**：仅作思路记录与设计落盘，不进行实际代码编写。


---

### 第六步：浏览器验证测试（🚨 门禁 G5 — BLOCKING，测试通过才可继续下一个页面）

> **[G5 GATE — REQUIRED]** 每个页面的 Vue 代码与数据服务 SQL 落盘执行完成后，**必须立即启动浏览器测试**。测试全部通过后才可进入下一个页面的编写流程。多页时每个页面单独测试，不得跳过。

使用 `browser_subagent` 工具打开页面并模拟真实操作。**前置准备**：测试前先检查浏览器 URL，若处于未登录状态或重定向到了 `/login`，先自动输入测试账号进行登录，获得 Token 鉴权后再打开目标页面展开测试。

#### 浏览器测试 URL 构造规则（CRITICAL — 必须正确拼接子应用路径）

> **[G1 联动]** URL **不从 `pageList.md` 读取**，一律由「提示词中的 `app_key`（若有）+ Vue 路径反解的 categoryId/pageCode」或提示词中的完整访问 URL 构造。

**情况 A：提示词未提供 `app_key`（主应用）**
- 格式：`http://localhost/dynamic/{categoryId}/{pageCode}`
- `{categoryId}` / `{pageCode}` 来自 Vue 路径或提示词 URL 反解。

**情况 B：提示词已提供 `app_key`（子应用）**
- 格式：`http://localhost/app/{appKey}/dynamic/{categoryId}/{pageCode}`
- 其中：
  - `{appKey}` = G1 从提示词解析到的 `app_key`（**严禁猜测**）
  - `{categoryId}` = 路径中的 `folder_name`
  - `{pageCode}` = Vue 文件名（无 `.vue`）
- **示例**：提示词声明 `app_key=cfuqr1`，路径 `337980452260417536/ptglygzmh_3025_0.vue` →
  ```
  http://localhost/app/cfuqr1/dynamic/337980452260417536/ptglygzmh_3025_0
  ```
- 若提示词已给出完整访问 URL，优先直接使用该 URL（仍须与 G1 目标库/`app_key` 一致）。

测试步骤如下：

**T1 页面可访问性（必测）**
- 打开上述构造的正确页面路由，确认页面**正常渲染，无白屏、无控制台报错**。
- 若页面有 `v-loading`，确认加载结束后 loading 状态正常消失。

**T2 列表数据加载（有列表时必测）**
- 确认页面加载后自动发起列表请求，数据正常渲染到 `el-table` 中。
- 切换分页，确认数据正确刷新；空数据时显示空状态不报错。

**T3 表单新增 / 编辑（有表单时必测）**
- 点击新增按钮，弹窗/页面正常打开；填写表单提交，接口返回 200 且列表刷新。
- 点击编辑某行，表单回显数据正确（含附件等特殊字段）。
- 留空必填字段提交，确认 el-form 校验提示正常，不发起请求。

**T4 删除操作（有删除按钮时必测）**
- 选中一条数据点击删除，确认弹出 ElMessageBox 确认框，确认后列表数据正确移除。

**T5 数据服务接口验证（有自定义 SQL 时必测）**
- 观察 Network 面板，确认 `/api/lc/data-service/{serviceCode}` 返回 200 且数据结构与页面绑定一致。
- 图表正常渲染；无数据时显示空提示而非报错。

**测试结果处理规则**

| 结果 | 处理方式 |
|---|---|
| 全部通过 | **[G5 PASS]** 记录"测试通过"，继续下一个页面 |
| 有失败项 | **[G5 FAIL]** **必须先修复再重测**，重新运行失败的测试步骤，直到通过为止 |
| 浏览器不可用 | 在对话中告知用户，记录"测试跳过（浏览器不可用）"，由用户决定是否继续 |

---

## 检查清单 (Checklist)

### 门禁检查（Mandatory Gates）
- [ ] **[G1 — 绝对首步]** 是否已从**用户提示词**解析目标库并完成切换？未声明时是否仅问一次并等待？是否**未**走 sys_app 列库人选？
- [ ] **[G0]** G1 通过后，是否已从**提示词**提取功能需求？是否**未**读取 `pageList.md`？
- [ ] **[G2]** 编写 Vue 代码前，是否已在**提示词指定目标库**查询元数据白名单？**是否未读取或参考任何已有 Vue 页面文件？**
- [ ] **[G3]** 生成 SQL 前，所有表名和字段名是否均已在元数据白名单中确认？
- [ ] **[G4]** 数据服务 SQL 是否已自动执行写入数据库？`lowCodeComponents/` 组件思路文档是否已生成？
- [ ] **[G5]** 是否已使用浏览器完成 T1-T5 全部测试且全部通过？

### 功能检查
- [ ] 是否在 **`lowCodeComponents/`** 目录下生成了 `<page_code>_components_plan.md` 自定义组件抽离思路文档？
- [ ] 是否遵循了系统自带 API 优先，无匹配时使用 `SysLcDataService` 编写自定义 SQL 的原则？
- [ ] 针对复杂功能，是否合理设计并编写了多个数据服务 SQL 并在前端进行了搭配组合调用？
- [ ] 若需求涉及的物理表未在 `category_id` 中找到，是否在全库 `sys_lc_model_table` 中进行了后备检索与放行？
- [ ] 如果物理表在全库 `sys_lc_model_table` 中也查不到，是否已及时向用户弹出"模型表不存在"提醒并终止流程？
- [ ] 是否已根据提示词/当前文件正确定位 `folder_name` 与 `page_code`？
- [ ] 若提示词列出多页，是否按清单处理且**未**读取 `pageList.md`？
- [ ] 所有 Vue 文件路径是否均符合 `huidiandian-ui/src/views/pc/dynamic/` 前缀？
- [ ] 是否确认**全程未读取** `pageList.md`？需求是否仅来自提示词？
- [ ] 数据服务 SQL 是否固定保存写入至 **`dataServiceSql/<page_code>.sql`**？
- [ ] **[自动执行 SQL]** 是否已自动执行该 SQL 脚本将其同步写入数据库中？（拒绝要求用户手动复制）
- [ ] **[数据服务主键 ID]** 新增 `sys_lc_data_service` 记录的 `id` 是否使用 18-19 位雪花 ID（如 `317975196424343552`）？
- [ ] **[数据服务 type 字段 — 严禁默认 '1']** 所有自定义 SQL 数据服务记录的 `type` 是否已设置为 `'2'`（自定义 SQL 查询）？严禁使用默认值 `'1'`（基于模型配置）。
- [ ] **[数据服务绑定 page_id — 必填]** 新增的每条 `sys_lc_data_service` 记录，`page_id` 是否已设置为当前页面在 `sys_lc_page_source` 表中的 `id` 值？是否确认为非 NULL 且非错误页面 ID？
- [ ] **[SQL 幂等性与页面同步]** SQL 脚本是否包含通过 `id` 和 `service_code` 双重匹配的 `DELETE FROM sys_lc_data_service WHERE id = ... AND code = ...` 预置清除语句？
- [ ] **[页面源码 SQL 同步 — 严禁注释]** `dataServiceSql/<page_code>.sql` 中是否包含**可直接执行的 `UPDATE sys_lc_page_source SET vue_source = '...'` 真实语句**（严禁用 `--` 注释掉）？
- [ ] **[vue_source 完整正文 — 零省略]** `vue_source` 是否为与本地 `.vue` 一致的完整源码（含 template/script/style），**未**使用空串、占位符或 `...` 截断？
- [ ] **[数据服务 custom_sql 完整]** 每条 INSERT 的 `custom_sql` 是否为完整业务 SQL（非空、非 TODO/SELECT 1 占位）？
- [ ] **[req_params_json 参数齐全]** `req_params_json` 是否为含 `name/type/required/description` 的 JSON 数组，且覆盖 `custom_sql` 中全部 `:参数名`？（无入参才允许 `'[]'`）
- [ ] **[SQL 别名避坑 — 严禁 t 结尾]** 所有数据服务 SQL 中的表/子查询别名是否均**未以字母 t 结尾**（如未出现 `latest`、`result`、`list` 等，已使用 `agg_row`、`sub_q` 等），避免触发引擎 `normalizeDataServiceSql` 正则误改写参数名？
- [ ] **[动态下拉框]** 所有 `el-select` 选项是否均通过 `v-for` 绑定 `onMounted` 动态请求的字典数据，无硬编码 `el-option`？
- [ ] **[分类树取值格式]** 调用 `/system/categoryTree/tree` 后，选项是否按 `res.data?.[0]?.children || res.data || []` 取值？展示字段是否为 `item.label`、绑定值是否为 `item.id`（未误用 `name`/`node_name`/`value`）？
- [ ] **[列表选项列 id→文本]** 列表中 select / radio / checkbox-group / cascader / tree-select 列是否均通过 `getLabel(options, row.field)`（或 SQL `字段名Name`）展示文本，**未直接显示原始 id**？
- [ ] **[表单组件精准映射]** 编写表单项时，是否已严格根据 `sys_lc_model_column.component_type` 参照 `pc-element.js` 策略映射表选取对应的 Element Plus 或自定义组件？
- [ ] **[禁止臆想 — 最高优先]** 代码中所有 `el-form-item prop`、`el-table-column prop`、SQL 列名是否**全部来自 `sys_lc_model_column` 查询结果**？有无任何凭猜测拼写的字段名？
- [ ] **[禁止臆想 — 最高优先]** SQL 中的表名是否**全部来自 `sys_lc_model_table.table_name`**？有无自行推测的表名？
- [ ] 若某字段在 `sys_lc_model_column` 中不存在，是否已暂停该字段编写并向用户发出提示？
- [ ] **[禁止参考已有页面 — 唯一需求来源]** 编写页面代码时，是否**未**读取、参考、模仿或复制任何已有 Vue 页面结构？所有 UI 布局是否严格基于**用户提示词**的功能需求独立设计？
- [ ] **[待办事项/消息提醒 — 仅查询]** 涉及待办事项或消息提醒功能时，是否仅从 `sys_message` 表查询数据并以列表形式展示？是否**未**添加任何读/未读标记、处理、办理、审批、删除、归档等业务操作功能？
- [ ] **[页面跳转 — 查库取 route_path]** 涉及跳转时，是否先查 `sys_lc_page_source` 匹配目标页，再查 `sys_lc_page_registry.route_path` 作为真实跳转地址？是否**未**硬编码/自行拼接猜测路径？未发布或找不到时是否已向用户提示？
- [ ] **[按钮权限 — 角色模块权限]** 功能按钮是否按 `modelId` 调用 `/lowCode/modelRole/currentUserInfo/{modelId}`（`getCurrentUserPermission`）取得 `canAdd/canEdit/...`，并用 `v-if` 控制？是否**未**改用 `v-hasPermi` / 查询 `sys_menu`？无 modelId 却需要增删改时是否已向用户提示？
- [ ] **[提示词切库 — G1 绝对首步]** 是否在任何其他步骤之前已按提示词切换目标库？有无先写代码再切库？有无违反禁令去读 `pageList.md` 或列 `sys_app` 等人选？
- [ ] **[新建页面样式优化]** 页面功能编写完成后，若为新建页面，是否已根据页面需求对样式进行了优化重写？（已有页面是否保留了原有样式未做破坏性重写？）
- [ ] **[浏览器测试 URL 拼接 — G1 联动]** 若提示词含 `app_key`，测试 URL 是否已拼接 `/app/{appKey}/dynamic/...`？`appKey` 是否与提示词一致（非猜测）？是否**未**从 `pageList.md` 取 URL？
- [ ] **[浏览器测试 — G5 BLOCKING]** 是否已使用 `browser_subagent` 完成 T1 到 T5 测试？
- [ ] **[浏览器测试 — G5 BLOCKING]** 测试中发现的 Bug 是否已修复并重新验证通过？
- [ ] **[浏览器测试 — G5 BLOCKING]** 确认测试通过后才继续下一个页面？
