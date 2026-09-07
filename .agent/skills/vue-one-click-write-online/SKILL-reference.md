# vue-one-click-write-online 细则（按需 Read）

> **执行顺序、快速模式、落盘路径以 [SKILL.md](SKILL.md) 为准。**  
> 本文件只在需要时打开：已有接口全表、`pc-element.js` 控件映射、分类树取值、`getLabel`、数据服务 SQL 模板、CRUD 调用样例。  
> **快速模式（默认）**：禁止写 `lowCodeComponents/`；禁止新建页样式重写；禁止在 SQL 中写 `vue_source` UPDATE（由 Java 后处理）。

本 Skill 是 `vue-one-click-write` 的**在线变体**，指导 AI 在已连接在线/多库环境下完成原生 Vue 一键编写。

**与本地版的两个强制差异（最高优先级）**：
1. **目标库由提示词声明**：用户在触发指令中直接写明要切换到哪个数据库（库名 / `app_key` / 连接标识）。AI **按提示词切换**，**禁止**再检测 `sys_app` 后列库等待用户选择；若提示词未声明目标库，**仅允许询问一次**并等待明确答复，未确认前禁止一切开发动作。
2. **不读取 `pageList.md`**：**绝对禁止**检索、打开或依赖 `pageList.md`。页面功能需求的**唯一权威来源是用户提示词中的需求说明**（可同时给出 `page_code`、Vue 路径、访问 URL）。

确认目标库与需求后，**优先使用提示词【元数据已注入】**（有则可跳过重复查库拉白名单，**写 SQL/Vue 前仍须做字段审计**），按 `pc-element.js` 映射控件，按**约束 2 已有接口清单**直接 `request({ url })` 调用（能覆盖则禁止写数据服务），仅清单与提示词都覆盖不到时才编写 `SysLcDataService` 自定义 SQL，使用 Vue 3 + Element Plus（禁用 `lc-*`）实现页面；落盘 `.vue`，有自定义 SQL 才写 `dataServiceSql/<page_code>.sql`（**不含 vue_source**，由 Java 后处理）。**禁止** `lowCodeComponents/`、新建页样式重写；G5 用 curl（须验响应体）。

**在线版额外约束**：`vue_source` 经 `lowcode-build-service` 远程联邦编译发布，**禁止** `import` 自 `@/api/*`、`@/store/*`，统一使用 `import request from '@/utils/request'` + `request({ url, method })`（详见 SKILL 约束 18 / 3.1.0）。

---

## 🚨 流程强制执行门禁（Mandatory Gates — 最高优先级，必须逐项通过）

> **[CRITICAL]** 以下门禁是**强制检查点**，AI **在进入每个步骤前必须先自检门禁是否通过，未通过则禁止进入下一阶段**。任何 IDE 工具（包括但不限于 Trae、Cursor、Copilot 等）必须严格按序执行，不得跳过。

| 门禁编号 | 触发时机 | 强制执行动作 | 未通过的阻断措施 |
|---|---|---|---|
| **G1** | **流程启动后的绝对第一步（先于一切）** | ① **从用户提示词解析目标数据库**（库名 / `app_key` / 连接标识等）；② 提示词已声明 → **立即切换到该库**并记录 `app_key`/连接信息；③ 提示词未声明 → **仅询问一次**「请在提示词中说明要切换到哪个数据库」并等待明确答复；④ **禁止**检测 `sys_app` 后列库等人选 | **[STOP]** 目标库未从提示词确认前，**禁止**任何元数据查询、写 Vue、写 SQL、落盘、执行脚本 |
| **G0** | G1 通过后 | ① **禁止读取 `pageList.md`**；② 从**用户提示词**提取功能需求、页面路径/`page_code`/`folder_name`；③ 提示词无需求说明时询问一次并等待 | **[STOP]** 提示词无可用需求且用户未补充时终止，提示："⚠️ 请在提示词中说明页面功能需求（本 Skill 不读取 pageList.md）" |
| **G2** | 编写 Vue 代码前 | ① **G1 已通过**且已从**用户提示词**提取需求；② 字段白名单来自提示词【元数据已注入】（有则可跳过重复拉白名单；**拟用字段必须 ⊆ 白名单**，缺项才补查一次）；③ 页面涉及的链接/跳转须来自元数据 `routes`/`form_nav`/`route_path` 或补查 `sys_lc_page_source`+`sys_lc_page_registry`，**禁止臆造路径**；④ **约束 18 / 3.1.0 远程 import 自检通过**（无 `@/api/*`、`@/store/*`） | **[STOP]** 禁止在未确认数据库或未取得提示词需求前编写任何代码；**严禁参考、模仿或复制任何已有 Vue 页面结构**；**严禁** `import` 宿主 `@/api/*`；无真实 `route_path` 时**严禁**写臆造链接 |
| **G3** | 生成 SQL 前 | ① 若本页仅调用约束 2 已有接口、无需数据服务 → **不写 SQL 文件**；② 若需要数据服务：**先做字段审计**——列出 `custom_sql` 拟用的全部表名/物理列名，逐一对照白名单（已注入元数据或 `sys_lc_model_table`/`sys_lc_model_column`），**全部命中才允许落盘**；③ 主键为 18-19 位雪花 ID；**`type` 为 `'2'`**；**完整 `custom_sql` 与完整 `req_params_json`** | **[STOP]** 禁止对清单已覆盖的能力再写数据服务；**禁止使用未在白名单中确认的表名/字段名（含臆造列）**；禁止 type 默认 `'1'`；禁止 `req_params_json` 为空数组却存在命名参数 |
| **G4** | 页面落盘后 | ① 已落盘 `.vue`；② **仅当本页有自定义数据服务时** 写 `dataServiceSql` 并通过 6.2；③ **每条 `custom_sql` 在目标库 mysql 干跑通过**（`EXPLAIN` 或等价 `LIMIT 0`；`:参数` 先替换占位字面量；不看行数据；**禁止**执行整段 `INSERT INTO sys_lc_data_service`）；④ **禁止** SQL 内 `vue_source` UPDATE（Java 后处理）；⑤ **禁止** `lowCodeComponents/` | **[STOP]** 无 `.vue` 禁止宣告完成；有数据服务时禁止缺 `custom_sql` / `req_params_json`；干跑失败禁止宣告完成（须改 SQL 再测） |
| **G5** | 宣告完成前 | ① 容器内用 `curl` 带 `X-App-Id` 验证列表/已有接口；② **须检查响应体**：业务成功且无 `Unknown column` /「字段不存在」；禁止只认 HTTP 200；③ **新写数据服务尚未平台落库，不得以 curl 数据服务代替 G4 干跑**；④ 失败先修再测 | **[STOP]** 禁止在接口验证未通过前宣告"编写完成" |

> **[ORDER LOCK — 执行顺序铁律]** 门禁顺序固定为：**G1 → G0 → G2 → G3 → G4 → G5**。  
> **收到「在线一键编写」指令后的第一个动作必须是 G1：解析提示词中的目标库并切换**；目标库未确认前，禁止进入 G0 及之后任何步骤。**全程禁止读取 `pageList.md`。**

### 🔑 关键反模式（Anti-Patterns）— 以下行为绝对禁止

> **[CRITICAL — 最高优先级禁令]**

1. **❌ 禁止参考/模仿已有页面结构**：编写页面时，**严禁**读取、参考、模仿或复制项目中任何已有 Vue 页面的 DOM 结构、布局方案和 CSS 样式。**用户提示词中的功能需求说明是本页面唯一的 UI 布局与功能需求权威来源**。AI 必须从零开始独立设计，不得以"参考类似页面"为由照搬。

2. **❌ 禁止在数据库未确认时做任何后续步骤**：必须先完成 G1（从提示词解析并切换目标库）。未确认前禁止：查询元数据、编写 Vue、生成/执行 SQL、落盘、浏览器测试。**禁止**用「检测 `sys_app` 列库等人选」替代提示词声明；**禁止**读取 `pageList.md`。

3. **❌ 禁止跳过门禁 / 乱序执行**：门禁顺序固定 **G1 → G0 → G2 → G3 → G4 → G5**，禁止颠倒。**禁止读取或依赖 `pageList.md`（即使用户仓库里存在该文件也一律忽略）。**

4. **❌ 禁止交付残缺 SQL**：
   - 禁止在 SQL 中写任何 `UPDATE ... vue_source`（含空串、占位符、注释掉的 UPDATE）。
   - 禁止 `INSERT INTO sys_lc_data_service` 缺少 `custom_sql` / `req_params_json` / `page_id` / `type`。
   - 禁止 `req_params_json = '[]'` 或 `NULL`，而 `custom_sql` 中仍存在 `:参数名`。
   - 禁止只写 DELETE/占位 INSERT、把关键字段留空指望默认值。

5. **❌ 禁止上传 action 双重前缀**：`image-upload` / `file-upload` / `audio-upload` / `video-upload` 的 `getUploadAction` **只返回** `/lowCode/file/upload/${tName}`；**禁止** `${window.__HC_BASE_API__||''}/lowCode/file/upload/...`（组件内已拼 base，再拼会 404）。

6. **❌ 禁止换行正则 `/\r?\n/` / `/\n/`**：管道二次转义会把 `\r`/`\n` 解成真实换行，Vite 报 `Unterminated regular expression`。按行拆分请写 `text.split(/\u000d?\u000a/)`。

---

## 核心固定约定（Hard Constraints）

1. **自定义组件抽离分析（快速模式禁止）**：
   * **[FAST MODE]** **禁止**生成 `lowCodeComponents/<page_code>_components_plan.md` 或任何组件思路文档。功能写完即止。

2. **接口选用优先级与已有接口复用（CRITICAL — 能调用则禁止写数据服务）**：
   * **决策顺序（每个数据点独立判定，缺一不可）**：
     1. 需求能被下方「已有接口清单」覆盖 → **只调用该 url**，禁止再写 `SysLcDataService` 重实现；
     2. 提示词已给出明确 url/method → 按提示词调用；
     3. 元数据 `data_services` 摘要（`tables`/`params`/`uses_relation_middle_table`/`sql_preview`）判定**够用** → **只调已有 code**，禁止再为该点写/改 SQL；**禁止查库读 custom_sql 正文**；
     4. 以上都没有或摘要判定不够（跨表统计、图表聚合、复杂 JOIN、子模块列表缺中间表、无现成 Controller）→ 才编写自定义 SQL 数据服务（新建 code 或同 code 幂等覆盖）。
   * **调用写法**：一律 `import request from '@/utils/request'` + `request({ url, method, params|data })`。**禁止** `import` 自 `@/api/*`（联邦编译会注释掉，见约束 18）。
   * **数据服务路径**：仅在步骤 4 才使用，前端固定 `POST /api/lc/data-service/${code}`（**不是** `/lowCode/dataApi/`）。编码如 `api_stats_*` / `api_chart_*` / `api_native_*`。
   * **支持多 SQL 搭配**：仅对「清单与摘要覆盖不到」的区块写多个数据服务；已被已有接口或够用 code 覆盖的功能点 **不得** 再 INSERT/UPDATE 对应数据服务。
   * **[FORBIDDEN]** 用数据服务重写清单内能力（例如用 `api_native_todo` 代替 `/flow/execute/toDoPage`，用自定义 SQL 查 `sys_user` 代替 `/system/user/list`）。找不到清单项且提示词未给 url、摘要也不够时，询问一次或中断，禁止默默造数据服务。
   * **够用判定清单**：所需业务表 ∈ `tables`；前端入参 ⊆ `params`；主模块详情页子模块列表须 `uses_relation_middle_table=yes`；`sql_preview` 可见字段能覆盖展示列。任一项不满足即不够。

   **已有接口清单（按场景；`${tableName}` 必须来自 `sys_lc_model_table.table_name`）**：

   | 场景 | Method | url | 入参/说明 |
   |---|---|---|---|
   | **模型 CRUD — 分页列表** | GET | `/lowCode/data/${tableName}/list` | `pageNum`/`pageSize` + 业务字段；多表用逗号拼接 tableName |
   | **自定义详情页路由** | GET | `/api/lowcode/page/customDetailPage` | `tableName` + `terminalType=pc`；有则返回数据详情 `route_path`，无则 `data` 为空，前端回落 `/dynamic/${tableName}/form`（系统生成 form） |
   | **模型 CRUD — 关联字段弹窗列表** | GET | `/lowCode/data/${tableName}/relateList` | 可带 `relate_search=k=v,k2=v2` |
   | **模型 CRUD — 详情** | GET | `/lowCode/data/${tableName}/{id}` | 路径 id |
   | **模型 CRUD — 按条件取一条** | GET | `/lowCode/data/${tableName}/getInfoByParams` | query 条件 |
   | **模型 CRUD — 新增** | POST | `/lowCode/data/${tableName}` | body 无 id（有 id 则按更新处理） |
   | **模型 CRUD — 修改** | PUT | `/lowCode/data/${tableName}/{id}` | body |
   | **模型 CRUD — 删除** | DELETE | `/lowCode/data/${tableName}/{ids}` | ids 逗号分隔 |
   | **模型 CRUD — 批量新增** | POST | `/lowCode/data/${tableName}/batch` | body 数组 |
   | **模型 CRUD — 批量修改** | PUT | `/lowCode/data/${tableName}/batch` | body 数组（含 id） |
   | **模型 CRUD — 批量删除** | POST | `/lowCode/data/${tableName}/batchDelete` | body id 数组 |
   | **模型 CRUD — 导出** | GET | `/lowCode/data/${tableName}/export` | 与列表相同的 query；文件流 |
   | **模型 CRUD — 导入模板** | GET | `/lowCode/data/${tableName}/importTemplate` | 文件流 |
   | **模型 CRUD — 导入** | POST | `/lowCode/data/${tableName}/import` | `multipart` file |
   | **关联字段 — 可关联列** | GET | `/lowCode/data/${tableName}/relate-fields` | 供 input-relate |
   | **关联字段 — 已绑关系** | GET | `/lowCode/data/${tableName}/{id}/relations/{columnName}` | |
   | **关联字段 — 批量已绑关系** | GET | `/lowCode/data/${tableName}/{id}/relations/batch` | `fieldNames` |
   | **关联字段 — 绑定** | POST | `/lowCode/data/relations/bind` | `mainTable/mainId/fieldName/relateTable/relateIds` |
   | **关联字段 — 解绑** | POST | `/lowCode/data/relations/unbind` | 同上结构 |
   | **附件上传** | POST | `/lowCode/file/upload/${tableName}` | **CRITICAL**：`image-upload`/`file-upload`/`audio-upload`/`video-upload` 的 `getUploadAction` **只返回相对路径**（组件内已拼 `VITE_APP_BASE_API`）；**禁止**再拼 `__HC_BASE_API__`。仅裸 `el-upload` 才加 `__HC_BASE_API__` |
   | **附件预览** | GET | `/lowCode/file/preview?id=` | |
   | **附件下载** | GET | `/lowCode/file/download?id=` | |
   | **通用上传（非模型附件）** | POST | `/common/upload` | 富文本插图等 |
   | **模型按钮权限** | GET | `/lowCode/modelRole/currentUserInfo/{modelId}` | 返回 `canAdd/canEdit/canView/canDelete/canDownload/canPreview/canImport/canExport`；见约束 16 |
   | **当前登录用户** | GET | `/getInfo` | `res.user`；门户过滤用 `user.unitId \|\| user.deptId` |
   | **分类树 / 字段选项** | GET | `/system/categoryTree/tree` | `categoryType=表名_字段名`；展示 `label`、绑定 `id`；见 3.1.2 |
   | **分类树平铺列表** | GET | `/system/categoryTree/list` | 管理/检索用，下拉选项优先 `/tree` |
   | **系统字典（dict_type）** | GET | `/system/dict/data/type/${dictType}` | 仅 `sys_dict_data` 场景；低代码选项字段走分类树 |
   | **部门列表** | GET | `/system/dept/list` | |
   | **部门树** | GET | `/system/dept/tree/list` | `relate-dept` / 部门筛选 |
   | **用户部门树（选人）** | GET | `/system/user/deptTree` | |
   | **用户列表** | GET | `/system/user/list` | `relate-user`、选人弹窗；禁止自写查 `sys_user` 的数据服务 |
   | **用户详情** | GET | `/system/user/{id}` | |
   | **角色下拉** | GET | `/system/role/optionselect` | |
   | **岗位列表** | GET | `/system/post/list` | |
   | **参数配置** | GET | `/system/config/configKey/${configKey}` | |
   | **通知公告列表** | GET | `/system/notice/list` | 只读展示可用 `listTop` |
   | **通知公告置顶** | GET | `/system/notice/listTop` | |
   | **消息收件箱（只读）** | GET | `/system/message/inbox` | 消息提醒列表；**禁止** markRead/delete/trash 等写接口，见约束 14 |
   | **消息统计（只读）** | GET | `/system/message/stats` | |
   | **消息详情（只读）** | GET | `/system/message/{id}` | 点击后跳转业务页，不在本页办理 |
   | **流程待办（只读）** | GET | `/flow/execute/toDoPage` | 待办事项；禁止在本页 approve/reject |
   | **流程已办（只读）** | GET | `/flow/execute/donePage` | |
   | **流程抄送（只读）** | GET | `/flow/execute/copyPage` | |
   | **工作流 — 实例 ID** | GET | `/api/lc/flow/instanceId` | `tableName`、`recordId`；详情页加载后调用 |
   | **工作流 — 提交审核** | POST | `/api/lc/flow/submit` | `{ modelId, recordId }` |
   | **工作流 — 批量提审** | POST | `/api/lc/flow/batchSubmit` | `{ modelId, recordIds: [] }` |
   | **工作流 — 审批通过** | POST | `/api/lc/flow/approve` | `{ taskId, modelId, recordId, message, data? }` |
   | **工作流 — 审批驳回** | POST | `/api/lc/flow/reject` | `{ taskId, modelId, recordId, message }` |
   | **自定义 SQL 数据服务** | POST | `/api/lc/data-service/${code}` | **仅清单与提示词都覆盖不到时** |

   **发现已有接口的合法途径（禁止靠翻已有 Vue 页面）**：本清单 → 提示词给出的 url → 工作区 `huidiandian-ui/src/api/**/*.js` 中的 `url:`（只摘路径，禁止把该模块 import 进 `vue_source`）。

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
   * 仅当本页需要自定义数据服务时，把 `sys_lc_data_service` 的幂等落库 SQL 写到 `dataServiceSql/<page_code>.sql`：`INSERT ... WHERE NOT EXISTS(code)` + `UPDATE ... WHERE code`。**禁止**写 `sys_lc_page_source.vue_source`。
   * 无自定义 SQL 时**不要**创建该文件。
   * **[CRITICAL — SQL 幂等性与主键生成]** 脚本必须具备重复执行能力：新增 `sys_lc_data_service` 数据服务记录时，**主键 `id` 必须生成 18-19 位 64 位数字雪花 ID (Snowflake ID)**，严禁自增 ID（如 1, 2, 3）；**禁止** `DELETE FROM sys_lc_data_service ...` 预删；必须改为按 `code` 幂等：`INSERT ... SELECT <snowflake_id> ... WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code = '<service_code>')`，随后 `UPDATE sys_lc_data_service ... WHERE code = '<service_code>'`。
   * **[CRITICAL — 数据服务 type 字段强制使用 '2']** `sys_lc_data_service.type` 字段定义（`SysLcDataService.java` 注释）：**`'1'` = 基于模型配置，`'2'` = 自定义 SQL 查询**。一键编写流程生成的全部是自定义 SQL 数据服务，**`type` 必须无条件填 `'2'`**。`'1'` 是数据库表的默认值，**绝对禁止不指定 type 字段依赖默认值插入**，这会导致数据服务类型识别错误、API 调用失败。
   * **[CRITICAL — 数据服务必须绑定 page_id]** 新增 `sys_lc_data_service` 记录时，**`page_id` 字段为必填项**，必须设置为当前页面在 `sys_lc_page_source` 表中对应记录的 `id` 值（根据 `page_code` 和 `terminal_type = 'pc'` 查询获取）。**严禁 `page_id` 为 NULL 或填入错误的无关页面 ID**。此字段是数据服务与页面的唯一关联纽带，缺失会导致数据服务无法在前端正确调用和权限校验。
   * **[CRITICAL — vue_source 由平台后处理]** Agent **禁止**在 SQL 中写 `UPDATE sys_lc_page_source SET vue_source`；只落盘 `.vue`。
   * **[CRITICAL — SQL 仅在需要数据服务时交付]**：见 **6.2**。无自定义 SQL 时可以不写 `dataServiceSql` 文件。

#### 6.1 页面源码 UPDATE 已改由 Java 后处理（Agent 禁止再写）

> **[FORBIDDEN]** Agent **不得**在 `dataServiceSql/<page_code>.sql` 中写入 `UPDATE sys_lc_page_source SET vue_source`。  
> 只落盘本地 `.vue`；平台在任务收尾时读取该文件生成并执行 UPDATE。

#### 6.2 数据服务 INSERT 必须字段齐全且参数声明完整（CRITICAL）

> **[EXCEPTION]** 若本页全部数据点已由约束 2 已有接口覆盖、前端**未**调用 `/api/lc/data-service/`，则 **禁止** 为凑数而 INSERT 空/占位数据服务，也**不必**生成 SQL 文件。
>
> **[FORBIDDEN]** 一旦需要数据服务，`INSERT INTO sys_lc_data_service` 缺少下列任一必填列，或 `custom_sql` / `req_params_json` 为空/占位，均视为失败。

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

**强制完整 INSERT + UPDATE 模板**：

```sql
INSERT INTO sys_lc_data_service (
  id, name, code, type, page_id,
  custom_sql, req_params_json, res_params_json,
  status, is_cache, is_limit, del_flag, create_by, create_time, remark
) SELECT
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
WHERE NOT EXISTS (
  SELECT 1 FROM sys_lc_data_service WHERE code = 'api_stats_xxx'
);

UPDATE sys_lc_data_service
SET
  name = '统计概览',
  type = '2',
  page_id = 317980000000000001,
  custom_sql = 'SELECT t.field_a, t.field_b
   FROM lc_xxx t
   WHERE t.del_flag = ''0''
     AND (IFNULL(:status, '''') = '''' OR t.status = :status)
   ORDER BY t.id DESC',
  req_params_json = '[{"name":"status","type":"String","required":false,"description":"状态筛选，可空"}]',
  res_params_json = '[]',
  status = '0',
  is_cache = '0',
  is_limit = '0',
  del_flag = '0',
  create_by = 'admin',
  remark = '页面统计卡片数据'
WHERE code = 'api_stats_xxx';
```

**写文件后自检（全部通过才算完成）**：
1. 每个前端调用的 `/api/lc/data-service/{code}` 都有对应 `INSERT ... WHERE NOT EXISTS(code)` + `UPDATE ... WHERE code`；
2. `custom_sql` 非空且包含真实 `SELECT`/`INSERT`/`UPDATE`/`DELETE` 业务语句；
3. `req_params_json` 中的 `name` 集合 **⊇** `custom_sql` 中全部 `:参数名`；
4. `type='2'` 且 `page_id` 为数字（非占位符 `<page_id>`，执行前必须已替换）；
5. SQL 字符串内单引号已按 `''` 转义，脚本可直接执行。

7. **数据服务 SQL 由平台落库（Agent 禁止自行执行落库脚本）**：
   * 任务提示词含「G4 平台落库」时，只生成并自检幂等 SQL 文件，**禁止自行执行** `INSERT`/`UPDATE`/`DELETE` **写入** `sys_lc_data_service` / `sys_lc_page_source`。平台在 Agent 退出后执行该文件，并从 `.vue` 回写 `vue_source`。
   * **[EXCEPTION — G4 custom_sql 干跑强制]**：落盘 `dataServiceSql` 后、宣告完成前，**必须**对每条 `custom_sql` **正文**在目标库做只读干跑（`EXPLAIN` / `LIMIT 0`），用于发现 `Unknown column` 等错误；**这不等于执行落库脚本**。
   * 无数据服务则不写 SQL 文件，G4 以落盘 `.vue` 为准。
   * 有数据服务时执行前必须通过 **6.2** 自检与 **G4 干跑**；`req_params_json` 与 `:参数` 不一致则先修复。

8. **支持使用除 `lc-*` 以外的自定义组件（仅禁用 `lc-*` 低代码自定义组件）**：
   * 页面 UI 控件可使用标准 Element Plus 组件及项目中除 `lc-*` 前缀以外的其他自定义组件。**绝对禁止引入或引用 `lc-*` 自定义低代码组件**。

9. **强制使用数据库实际表名与字段名，禁止臆想（CRITICAL — 最高优先级）**：
   * **核心原则**：所有表名来源于 `sys_lc_model_table.table_name`，所有字段名来源于 `sys_lc_model_column.column_name`（或提示词【元数据已注入】中的同名白名单）。**有已注入白名单时可跳过重复查库**；但**不得**因「已注入」而跳过对照审计，更不得基于需求描述或常识推测任何表名或字段名。
   * **[MANDATORY — G3 字段审计，写 custom_sql 前不可跳过]**：
     1. 起草 SQL 时先列出拟用表名集合、拟用物理列名集合（来自 `SELECT`/`WHERE`/`JOIN ON`/`ORDER BY`/`GROUP BY`/`HAVING`；**排除**查询结果别名、`AS` 后名称、`:命名参数`、聚合函数本身）。
     2. 对每一列确认：存在于**对应表**的白名单 `column_name` 中（多表 JOIN 时按所属表分别核对）。
     3. 任一项未命中 → **禁止落盘该 SQL**；缺项允许补查一次 `sys_lc_model_column`；仍无则中断并提示用户，**禁止用猜测列名顶替**。
     4. 常见臆造反例（白名单没有就绝对不能写）：`create_by`/`update_by`/`create_time`/`update_time`/`del_flag`/`status`/`tenant_id` 等「系统字段常识」——**一律以白名单为准**，有则用、无则不用。
   * **表单项（el-form）**：每一个 `el-form-item` 的 `prop`、`v-model` 绑定字段名，必须逐一与 `sys_lc_model_column` 查询结果核对，字段名零容差。
   * **列表列（el-table-column）**：每一个 `prop` 字段名必须出现在 `sys_lc_model_column` 查询结果中，禁止写驼峰映射或别名猜测。**选项类字段（select / radio / checkbox-group / cascader / tree-select）禁止直接展示存库 id，必须通过 `getLabel` 转成 `label` 文本（见 3.1.3）**。
   * **数据服务 SQL**：SQL 中涉及的所有物理列名和表名，必须来自已查到的 / 已注入的白名单记录，禁止凭经验拼写列名。
   * **[EXCEPTION INTERRUPT] 字段无法确认时**：若某需求描述中提到的字段在 `sys_lc_model_column`（或已注入白名单）中完全查不到对应记录，**必须停止该字段的编写，并在对话中提示用户**："⚠️ 字段 `xxx` 在模型列白名单中不存在，请确认字段名或在模型管理中补充该字段配置"，不得用猜测字段名替代。

10. **目标数据库由提示词直接声明（CRITICAL — G1 关卡，流程绝对首步）**：
    * **[MANDATORY HARD STOP — 收到指令后的第一个动作]**：AI **必须先从用户提示词解析目标数据库并完成切换**，再进行需求提取、元数据查询、写代码等后续步骤。
    * **[提示词声明优先]**：用户须在指令中写明目标库，例如：
      - `@vue-one-click-write-online，切换到数据库 xxx / app_key=cfuqr1，一键编写 kcsjzzgzt_6412_0 页面：……需求……`
      - 或明确给出 JDBC/连接名、库名、子应用标识中的任一可唯一定位信息。
    * **处理分支**：
      - **提示词已声明目标库**：记录库名/`app_key`/连接信息，**立即切换**到该库，日志：`[G1 关卡] 按提示词切换到目标库：…`，进入 G0。
      - **提示词未声明**：输出「`[G1 BLOCKING] 请在提示词中说明要切换到哪个数据库（库名或 app_key）`」，**仅问一次并等待**；未答复前禁止后续步骤。
    * **[FORBIDDEN]** **禁止**检测 `sys_app` 后列出数据库清单让用户再选（本 Skill 用提示词替代该交互）。**禁止**在未切换到提示词指定库时查询元数据或执行 SQL。

11. **新建页面样式优化重写（快速模式禁止）**：
    * **[FAST MODE]** **禁止**对新建页做「样式优化重写」。功能写完即止，用 Element Plus 默认观感即可。
    * 已有页面修改时同样禁止大幅改样式，仅对本次新增节点补最小必要 CSS。

12. **页面编写完成判定与接口验证（CRITICAL — G4 干跑 + G5）**：
    * **[G4 — custom_sql 干跑，有数据服务时强制]**：落盘后对每条 `custom_sql` 在目标库 `EXPLAIN`（或 `LIMIT 0`），`:参数` 先换占位字面量；能执行且无字段/语法错误即过；失败改 SQL 再测。**不得跳过**。
    * 容器内无浏览器时，用 `curl` 带 `X-App-Id` 验证列表/已有接口（G5）。
    * **须同时检查响应体**（禁止 `curl -o /dev/null` 只看 HTTP 码）：业务成功（如 `code == 200` / 约定成功码），且正文**不含** `Unknown column`、`不存在`、`bad SQL grammar` 等字段/SQL 错误。
    * **新写的数据服务尚未由平台落库**：G5 **不要**指望 curl `/api/lc/data-service/{新code}` 能验到刚写的 SQL；字段正确性以 **G4 干跑**为准。
    * HTTP 200 但响应体报字段不存在 → **视为 G5 失败**：回到白名单做字段审计，修正后重测。
    * **严禁**在 G4 干跑或 G5 验证失败时宣告完成；失败必须先修再测。

13. **表单字段控件映射与组件选择规范（CRITICAL — 参考 pc-element.js）**：
    * 编写表单项 (`el-form-item`) 时，AI 必须查阅 `sys_lc_model_column` 表中字段的 `component_type` (控件类型) 或字段物理类型，严格按照 `huidiandian-ui/src/utils/sfc-generator/mapping/pc-element.js` 中的策略规则匹配相应的 Element Plus 组件或项目自定义组件（如 `input`, `textarea`, `input-number`, `select`, `cascader`, `tree-select`, `radio`, `checkbox`, `checkbox-group`, `switch`, `date-picker`, `time-picker`, `time-select`, `rate`, `slider`, `color-picker`, `transfer`, `editor`, `code-editor`, `input-relate`, `image-upload`, `audio`, `video`, `upload`, `city-select`, `relate-dept`, `relate-user`, `map`, `remark` 等）。
    * **[CRITICAL — 富文本查看态]** `editor` / 富文本字段在查看/只读态**必须** `<div v-html="form.colName" class="editor-content-view"></div>`，**禁止** `{{ form.colName }}`（会原样显示 HTML 标签）。编辑态用全局 `<Editor>`（禁止 `import '@/components/*'`）。完整模板见 §3.4。

14. **待办事项与消息提醒特别说明（CRITICAL）**：
    * 当页面需求涉及「待办事项」或「消息提醒」时，**必须调用已有接口做只读列表**，**禁止**再写 `SysLcDataService` 查 `sys_message` / 流程表：
      - 消息提醒：`GET /system/message/inbox`（列表）、`GET /system/message/stats`（数量）、`GET /system/message/{id}`（详情只读）
      - 流程待办/已办/抄送：`GET /flow/execute/toDoPage`、`/flow/execute/donePage`、`/flow/execute/copyPage`
    * 列表中每条记录点击后，按约束 15 从注册表取 `route_path` 跳转到对应业务表单页。
    * **[CRITICAL — 仅查询展示，禁做业务操作]** 该功能**仅限于只读展示 + 跳转**，**绝对禁止**调用或实现：
      - `/system/message/markRead`、`markAllRead`、`delete`、`trash`、`star`、`task/{id}/complete` 等写接口
      - `/api/lc/flow/approve`、`/api/lc/flow/reject`、转办/加签等办理接口
      - 任何已读标记、审批、删除、归档、撤回、状态流转
    * 其本质是**只读汇总入口**，具体业务处理在目标页面中完成。

15. **页面涉及的链接必须从数据库获取，禁止臆造（CRITICAL）**：
    * **适用范围**：编写页面时，凡会出现在 UI 或脚本中的**链接 / 跳转目标**一律适用——含但不限于 `router.push`、`router.replace`、`<router-link>`、`a[href]`、菜单/快捷入口、`window.open`、列表行点击、按钮「去办理/查看详情」、消息·待办点进业务页、面包屑外链、「返回列表」等。
    * **权威来源（只许这几类）**：① 提示词【元数据已注入】中的 `routes`、`form_nav`（`data_detail` / `data_list` / `default_form` / `default_list`）、`route_path`；② 目标库补查 `sys_lc_page_source` 定位页面后，取 `sys_lc_page_registry.route_path`；③ **本模块表单/列表系统兜底**（平台系统生成页，**不得中断、不得臆造其它路径**）：
      - 表单：`form_nav.default_form` = `/dynamic/${tableName}/form`
      - 列表：`form_nav.default_list` = `/dynamic/${tableName}/list`
      **除此以外不得发明任何路径字符串。**
    * 当页面中需要实现跳转到其他页面时（如点击列表行跳转详情、消息点击跳转业务表单、按钮跳转关联页等），**绝对禁止硬编码猜测路径**，也**禁止自行拼接** `/dynamic/{表名}/{pageCode}`（或同类猜测路径）后直接使用；**禁止**用「看起来像真实路由」的臆造字符串充当链接。唯一合法的「拼接」仅限上述系统兜底 `.../form` 与 `.../list`。
    * **[REQUIRED — 添加 / 修改 / 查看必须进数据详情页，禁止 form dialog]** 需求涉及「添加页 / 修改页 / 查看页」时，**一律路由跳转**，**禁止**在当前页再写一套 `el-dialog` + `el-form`（或抽屉）充当添加/修改/查看。优先级：
      1. 提示词【元数据已注入】`form_nav` 中该表的 `data_detail`（模块 `page_function_type=数据详情` 的 `route_path`）；
      2. 清单没有时补查：`sys_lc_page_source` 中同 `model_id`、`page_function_type` 为数据详情（字典 id 通常为 `2243` / `data_detail`），再取 `sys_lc_page_registry.route_path`；也可运行时 `GET /api/lowcode/page/customDetailPage?tableName=${tableName}&terminalType=pc`（用 `request`，禁止 `@/api/*`）；
      3. **仍找不到则使用系统默认 form 页**：`/dynamic/${tableName}/form`（`form_nav.default_form`）。**禁止**因此中断，也**禁止**退而自写弹窗表单。
      - `add`：`?mode=add`（无 id）
      - `edit` / `copy` / `view` / `audit`：`?id=${id}&mode=...`
      - 子应用前缀用本地 `getRoutePath`（`sessionStorage App-Id` → `/app/${appId}`），**禁止**把 `/app/{appKey}` 写进源码常量。
      - **当前正在编写的页面本身就是该模块数据详情页**时：表单写在本页（全页 `el-form`），仍**禁止**再用 dialog 包一层。
    * **[REQUIRED — 列表页路径同样有系统兜底]** 「返回列表 / 跳转数据管理列表」优先级：
      1. 提示词【元数据已注入】`form_nav` 中该表的 `data_list`（模块 `page_function_type=数据管理/manage`，字典 id 通常为 `2245` 的 `route_path`）；
      2. 清单没有时补查：`sys_lc_page_source` 中同 `model_id`、`page_function_type=manage`，再取 `sys_lc_page_registry.route_path`；
      3. **仍找不到则使用系统默认 list 页**：`/dynamic/${tableName}/list`（`form_nav.default_list`）。**禁止**因此中断，也**禁止**臆造其它列表路径。
    * **[REQUIRED — 其它页面跳转的路由来源]** 跳转到工作台/关联页等非「本模块表单/列表」目标时，优先用提示词【元数据已注入】中的 `routes`；清单没有的目标页才按下列顺序补查：
      1. **先查 `sys_lc_page_source` 定位目标页**：按 `terminal_type`（与当前页一致，通常 `pc`）匹配真实存在的页面；优先级为：
         - 同 `page_category`（同一目录/folder）下的其他页面；
         - `page_code` / `page_name` 含关联关键词（目标模型表名、业务模块名）的页面；
         - 表单/详情页：带 `_form`、`_detail` 后缀或名称含「表单」「详情」的页面。
      2. **再查 `sys_lc_page_registry.route_path` 取真实路由**：用上一步得到的 `page_code` + `terminal_type` +（`model_id` 或 `page_category`）查询注册表，**`route_path` 才是最终写入 `router.push` / `getRoutePath` / `link` 的地址**。
    * **[REQUIRED — 跳转写法]** 前端统一使用 `router.push(getRoutePath(routePath + '?id=' + id + '&mode=view'))` 等形式；子应用前缀由 `getRoutePath`/`getAppPath` 自动补全，**禁止**把 `/app/{appKey}` 写进注册表路径或硬编码进源码。
    * **[EXCEPTION]** 本模块表单找不到 `data_detail` 时**必须**回落 `/dynamic/${tableName}/form`；本模块列表找不到 `data_list` 时**必须**回落 `/dynamic/${tableName}/list`；均不得中断。
    * **[EXCEPTION INTERRUPT]** 其它类型跳转（非本模块表单/列表）若 `sys_lc_page_source` 匹配不到目标页，或匹配到了但 `sys_lc_page_registry` 无对应 `route_path`（页面未发布），**必须中断并提示用户**：「⚠️ 未找到合适的目标跳转页面 / 目标页尚未发布注册路由，请确认目标页面是否已创建并发布。」**绝对禁止**退而求其次使用推测路径。

```js
import { useRouter } from 'vue-router'
const router = useRouter()
const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id')
  if (appId && !path.startsWith('/app/')) return `/app/${appId}${path}`
  return path
}
// dataDetailRoute 来自元数据 form_nav.data_detail；为（无）时用 default_form
const dataDetailRoute = '<form_nav.data_detail 或 default_form>'
// dataListRoute 来自元数据 form_nav.data_list；为（无）时用 default_list
const dataListRoute = '<form_nav.data_list 或 default_list>'
const openRecord = (mode, row) => {
  const q = mode === 'add' ? '?mode=add' : `?id=${row?.id}&mode=${mode}`
  router.push(getRoutePath(dataDetailRoute + q))
}
const backToList = () => {
  router.push(getRoutePath(dataListRoute))
}
```

16. **功能按钮权限必须按模型 id 查询角色模块权限（CRITICAL）**：
    * 页面上的新增 / 修改 / 删除 / 查看 / 导入 / 导出 / 下载 / 预览等功能按钮，**必须**按当前业务模块的 `model_id` 控制显隐，**绝对禁止**省略权限控制，也**禁止**用 `v-hasPermi` + `sys_menu.perms`（菜单权限）代替模块权限。
    * **[REQUIRED — 查角色模块权限，不查菜单]** 低代码业务按钮权限存储在 **`sys_lc_model_role`**（角色 × 模型），字段为：`can_add` / `can_edit` / `can_view` / `can_delete` / `can_download` / `can_preview` / `can_import` / `can_export`（1 有权 / 0 无权）。前端标准取法：
      1. 从当前页 `sys_lc_page_source.model_id`（或关联 `sys_lc_model_table.id`）取得 `modelId`；
      2. 调用接口：`GET /lowCode/modelRole/currentUserInfo/{modelId}`（**禁止** `import` 自 `@/api/lowCode/modelRole`，须用 `request` 直接调用，见约束 18 / 3.1.0）；
      3. 该接口会合并当前用户所有角色在该模型上的权限并返回 `canAdd` / `canEdit` / `canView` / `canDelete` / `canDownload` / `canPreview` / `canImport` / `canExport`。
    * **[REQUIRED — 写入 Vue]** 在 `onMounted`（或进入页时）拉取权限到 `ref`，按钮用 `v-if` 控制，例如：
      ```js
      import request from '@/utils/request'
      const modelPerm = ref({})
      const modelId = <来自页面 model_id，禁止手写猜测>
      onMounted(async () => {
        const res = await request({ url: `/lowCode/modelRole/currentUserInfo/${modelId}`, method: 'get' })
        modelPerm.value = res.data || res || {}
      })
      ```
      ```html
      <el-button v-if="modelPerm.canAdd === 1" @click="handleAdd">新增</el-button>
      <el-button v-if="modelPerm.canEdit === 1" @click="handleEdit">修改</el-button>
      <el-button v-if="modelPerm.canDelete === 1" @click="handleDelete">删除</el-button>
      ```
    * **[EXCEPTION]** 当前页无 `model_id`（纯门户/独立页、不绑定模型）时，可不拉模块权限；一旦页面操作具体业务模型数据，就必须按该模型的 `modelId` 拉取并控制按钮。
    * **[EXCEPTION INTERRUPT]** 若缺少 `modelId` 却需要增删改按钮，或接口返回异常导致无法判定权限，**必须暂停并提示用户**，**禁止**擅自放开全部按钮或改查 `sys_menu`。

---

## 工作流（Warm-Flow 审批流）

> **与约束 14 的边界**：约束 14 针对「待办汇总 / 消息收件箱」类**只读入口页**，禁止在其上办理审批。本节针对**绑定业务模型的列表页 / 详情页**，模块已启用工作流时**必须**接入完整审批闭环。

### 何时启用

| 条件 | 动作 |
|---|---|
| 提示词 `module_comment` 含 **「是否已启用工作流：已启用」** | 必须接入 |
| 或 `sys_lc_model_table.is_workflow_enabled = '1'` | 必须接入 |
| 含 **「未启用」** 或未声明 | **禁止**生成审核记录/流程图/提审按钮 |

### 权威参考（编写前 Read）

- **详情 / 表单页**：`huidiandian-ui/src/utils/sfc-generator/builder/pc-form.js`  
  - 模板：`buildViewModeShell`（查看 Tabs）  
  - 脚本：`buildViewLayoutScriptBlock`（`showViewTabs`、`loadInstanceId`、`handleSubmitReview` 等）
- **列表页**：`huidiandian-ui/src/utils/sfc-generator/builder/pc-list.js`  
  - `audit_status` 列、查询筛选项、批量提审 / 审核跳转

> **注意**：第 2.1 节「流程/拓扑」指 VueFlow **业务画布**；本节指 Warm-Flow **审批流**，二者不可混用。

### 全局组件（禁止 import）

`LcAuditRecord`、`LcFlowChart` 已在 `main.js` 全局注册，模板中**直接使用标签名**，**禁止**：

```js
import LcAuditRecord from '@/components/...'  // ❌
<lc-form />                                   // ❌ 本 Skill 禁 lc-*
<el-timeline> 假审批记录                       // ❌
```

### 详情页最小结构（查看态 `mode=view` 且有 `id`）

1. **`showViewTabs`**：`isViewMode && currentId && isWorkflowEnabled`（有 `id` 无 `mode` 时 `currentMode` 默认 `view`，对齐 `pc-form.js`）
2. **Tabs**：基础信息 | 审核记录（`<LcAuditRecord :instance-id="instanceId" />`）| 流程图（`<LcFlowChart :instance-id="instanceId" />`，Tab 激活时再渲染）
3. **底部**：`audit_status` 为待提交时显示「提交审核」；未在审核中且有权时显示「修改」
4. **审批面板**：有待办 `taskId` 时显示意见框 + 通过 / 驳回
5. **`audit` 模式**：列表跳转 `?mode=audit&id=...&instanceId=...`；可复用审批面板，必要时在 Tabs 外保留审核记录区

**核心接口**（均 `request({ url, method, params|data })`）：

```js
// 加载实例
GET /api/lc/flow/instanceId  params: { tableName, recordId }
// 匹配当前用户待办（businessId = `${modelId}:${recordId}`）
GET /flow/execute/toDoPage   params: { pageNum: 1, pageSize: 999 }
// 提审 / 办理
POST /api/lc/flow/submit     data: { modelId, recordId }
POST /api/lc/flow/approve    data: { taskId, modelId, recordId, message }
POST /api/lc/flow/reject     data: { taskId, modelId, recordId, message }
```

**`audit_status` 语义**（列表列、按钮显隐共用）：

| 值 | 含义 | 常见 UI |
|---|---|---|
| `0` / 空 | 待提交 | 可编辑、可提审 |
| `1` | 审核中 | 只读；审核人可办理 |
| `2` | 已通过 | 只读；一般不可再改 |
| `3` | 已驳回 | 视权限可修改后重提 |

### 列表页要点（启用工作流时）

- 表格增加 **审核状态** 列（`el-tag` 映射上表）
- 查询区增加 **审核状态** 下拉（`queryParams.audit_status`）
- 工具栏：**批量提审**（勾选 `audit_status` 待提交）、**批量审核**（勾选审核中，跳转详情 `mode=audit`）
- 行操作：**提交审核** / **审核** 按 `audit_status` 与 `modelPerm.canEdit` 控制
- 跳转详情：`router.push(getRoutePath(routePath + '?id=' + row.id + '&mode=view'))`；审核：`mode=audit` 并带 `instanceId`（若有）

### 反模式

- ❌ 模块未启用工作流却生成 Tabs / 假 timeline  
- ❌ 用数据服务查流程表代替 `/api/lc/flow/*`  
- ❌ 待办汇总页调用 approve/reject（见约束 14）  
- ❌ 参考已有 Vue 抄工作流（须按 `pc-form.js` / `pc-list.js` 生成器逻辑手写）

---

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

18. **远程联邦编译 import 约束（CRITICAL — 动态页发布必遵守）**：
    * **背景**：`sys_lc_page_source.vue_source` 经 `lowcode-build-service` 远程编译为联邦模块（`remoteEntry.js` + `page.js`）后加载。**构建容器内不存在宿主 `@/api/*`、`@/store/*` 等路径**；未在白名单中的 `@/` import 会被编译器注释掉，运行时出现 `xxx is not defined`（如 `getInfo is not defined`）。
    * **[ALLOWED — 仅允许以下 import 写法]**：
      - `import { ref, computed, onMounted, ... } from 'vue'`
      - `import { useRouter, useRoute } from 'vue-router'`
      - `import * as echarts from 'echarts'`（或 `import echarts from 'echarts'`）
      - `import { ElMessage, ElMessageBox, ... } from 'element-plus'`
      - `import { User, Plus, ... } from '@element-plus/icons-vue'`
      - `import request from '@/utils/request'`（编译期映射为 `window.__HC_REQUEST__`）
    * **[FORBIDDEN — 绝对禁止]**：
      - `import ... from '@/api/*'`（含 `@/api/login`、`@/api/lowCode/*`、`@/api/system/*` 等）
      - `import ... from '@/store/*'`、`import ... from '@/stores/*'`
      - `import ... from '@/components/*'`（应使用全局组件 `window.FileUpload` 等，或 Element Plus 原生组件）
    * **[REQUIRED — 接口调用统一经 request]**：凡宿主 API 封装（原 `@/api/xxx.js`），一律改为：
      ```js
      const res = await request({ url: '/实际路径', method: 'get' | 'post', data, params })
      ```
      `request` 返回体已是 `{ code, msg, user, data, ... }`（与 axios 拦截器一致），**禁止**再 `.data.data` 除非接口本身嵌套。
    * **[REQUIRED — 获取当前登录用户]**（门户/按企业过滤等场景）：
      ```js
      // ✅ 推荐：直接调 getInfo（禁止 import @/api/login）
      const infoRes = await request({ url: '/getInfo', method: 'get' })
      const user = infoRes?.user || {}
      const userId = user.id
      const enterpriseId = user.unitId || user.deptId
      ```
      ```js
      // ✅ 备选：无需 import，使用宿主全局 store（仅读取，不写 store 逻辑）
      const userStore = window.useUserStore?.()
      if (userStore && !userStore.id) await userStore.getInfo()
      const userId = userStore?.id
      ```
      ```js
      // ❌ 禁止 — 远程编译后会注释 import，运行时报 getInfo is not defined
      import { getInfo } from '@/api/login'
      const infoRes = await getInfo()
      ```
    * **[REQUIRED — 模型按钮权限]**：见约束 16，使用 `request({ url: '/lowCode/modelRole/currentUserInfo/' + modelId, method: 'get' })`。
    * **[REQUIRED — 数据服务]**：`request({ url: '/api/lc/data-service/' + code, method: 'post', data: params })`。
    * **[SELF-CHECK]** 落盘 `vue_source` 前全文检索：`from '@/api/`、`from '@/store/` 出现次数必须为 **0**。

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
> **⚡ 效率要求**：本步骤最多发起 **3 条 mysql 命令**，禁止逐表单查、逐字段单查。G1 锁定的目标库即唯一连接库，禁止双库循环。

#### SQL-A：页面配置 + 模型表 + 字段白名单（1 条 mysql 命令，多条 SELECT）

```sql
-- 1) 页面配置（取 id 作为 page_id）
SELECT id, page_code, page_name, page_description, page_category, model_id,
       terminal_type, LENGTH(vue_source) AS vlen
FROM sys_lc_page_source WHERE page_code = ':page_code';

-- 2) 模型表清单（按 category_id 或全表）
SELECT id, table_name, module_name, table_comment, table_category
FROM sys_lc_model_table
WHERE (category_id = ':folder_name' OR table_name IN (':需求涉及表名列表'))
  AND del_flag = '0';

-- 3) 字段白名单（批量，一次查完所有表）
SELECT c.table_id, t.table_name, c.column_name, c.column_comment, c.column_type,
       c.component_type, c.relate, c.relate_type, c.options, c.option_type,
       c.is_list, c.is_query
FROM sys_lc_model_column c
JOIN sys_lc_model_table t ON c.table_id = t.id
WHERE t.table_name IN (':需求涉及表名列表') AND c.del_flag = '0'
ORDER BY t.table_name, c.id;
```

#### SQL-B：选项枚举分类树（1 条）

```sql
SELECT category_type, id, node_name, node_value, parent_id
FROM sys_category_tree
WHERE category_type IN (':表名_字段名列表')
ORDER BY category_type, order_num;
```

> 一次性把所有需要的 `category_type` 列出，禁止逐字段分别查询。

#### SQL-C（可选）：物理列结构 + 样例数据

仅在需要核实物理列与模型列差异时使用，用 UNION ALL 合并多表：

```sql
-- 物理列（多表合并）
SELECT ':table1' AS tbl, COLUMN_NAME, COLUMN_TYPE, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = ':db_name' AND TABLE_NAME = ':table1'
UNION ALL
SELECT ':table2', COLUMN_NAME, COLUMN_TYPE, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = ':db_name' AND TABLE_NAME = ':table2';

-- 样例数据（多表各取几行）
SELECT ':table1' AS tbl, id, title FROM :table1 WHERE del_flag='0' LIMIT 3;
SELECT ':table2' AS tbl, id, title FROM :table2 WHERE del_flag='0' LIMIT 3;
```

#### 校验逻辑（不再单独发 SQL）

* **按 category_id 检索**：若 `<folder_name>` 是节点 ID，SQL-A 第 2 段已覆盖。
* **全表兜底放行**：SQL-A 第 2 段 `OR table_name IN (...)` 已覆盖。
* **不存在阻断**：SQL-A 结果中缺失的表，立即中断并弹窗提示"表不存在"。
* **字段白名单**：SQL-A 第 3 段结果（或提示词【元数据已注入】）即白名单；写 Vue/`custom_sql` 时所有物理列必须 ⊆ 该白名单。
* **G3 字段审计**：写数据服务前对照白名单做列名审计（见约束 9），**不可因效率规则跳过**；审计对照已有结果即可，无需额外 mysql（除非白名单缺项需补查一次）。

---

### 第四步：原生 Vue 代码实现与 API / SQL 数据服务整合（🚨 门禁 G2/G3）

> **[G2 GATE]** 编写 Vue 代码前，必须已通过 G1+G0（需求来自提示词），且元数据白名单已在提示词指定目标库查询完成（或已注入）。
> **[G3 GATE]** 编写 SQL 前，必须已通过 G3：**字段审计通过**（所有表名/物理列名已在白名单中确认），禁止臆造列。

#### 3.1 异步数据加载规范

#### 3.1.0 远程联邦编译 import 与白名单（CRITICAL — 先于一切编码）

> 动态页 `vue_source` 会经 `lowcode-build-service` 编译为联邦模块。**编写任何 `<script setup>` 前必须先遵守约束 18。**  
> 口诀：**只 import `vue` / `vue-router` / `echarts` / `element-plus` / `@element-plus/icons-vue` / `@/utils/request`；其余宿主能力一律 `request({ url })` 或 `window.xxx`。**

**常用映射（禁止再写 @/api 封装 import）**：

| 场景 | ✅ 正确写法 | ❌ 禁止写法 |
|------|------------|------------|
| HTTP 请求 | `import request from '@/utils/request'` | `import { xxx } from '@/api/...'` |
| 当前用户 | `await request({ url: '/getInfo', method: 'get' })` | `import { getInfo } from '@/api/login'` |
| 模型权限 | `request({ url: '/lowCode/modelRole/currentUserInfo/' + modelId, method: 'get' })` | `import { getCurrentUserPermission } from '@/api/lowCode/modelRole'` |
| 分类树 | `request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType } })` | `@/api/system/categoryTree` |
| 模型列表/详情/CRUD | `request({ url: '/lowCode/data/' + tableName + '/list', method: 'get', params })` | 自写查该表的数据服务 |
| 部门树 / 用户列表 | `'/system/dept/tree/list'`、`'/system/user/list'` | 自写查 `sys_dept`/`sys_user` 的数据服务 |
| 待办 / 消息（只读） | `'/flow/execute/toDoPage'`、`'/system/message/inbox'` | 自写 `api_native_todo` / 查 `sys_message` |
| 数据服务 | `request({ url: '/api/lc/data-service/' + code, method: 'post', data })` | `@/api/lc/dataService`；清单已覆盖时仍新建服务 |
| Pinia | `window.useUserStore?.()` / `window.__HC_STORES__?.user` | `import useUserStore from '@/store/...'` |

**落盘前自检命令（必须通过）**：

```bash
# vue_source 中不得出现以下模式（命中任一则 [STOP] 修复后再落盘）
grep -E "from '@/api/|from '@/store/|from '@/stores/" <vue文件>
```

#### 3.1.1 异步加载与 loading（原 3.1 细则）

* 统一导入 API 请求工具 `import request from '@/utils/request';`（**唯一允许的 `@/` 工具路径**）。
* 页面数据加载**必须在 `onMounted` 中发起**，顺序为：先加载字典/下拉依赖数据（如 `/system/categoryTree/tree`），后加载主列表/主表单数据。
* **[CRITICAL — 下拉框动态绑定]**：对于分类/字典类型字段（如 `status`、`category_id`），必须在 `onMounted` 中请求 `/system/categoryTree/tree` 获取选项数组并赋给 `ref([])`，在 `<el-select>` 中通过 `v-for` 渲染。**严禁在 template 中硬编码静态 `<el-option>` 选项**。
* 所有异步请求必须包裹 `loading` 状态，使用 `ref(false)` 控制 `v-loading` 或 `ElLoading`，请求结束（含异常）时统一关闭。
* 错误处理统一使用 `ElMessage.error(err.message || '操作失败')` 弹出提示，**禁止** `console.error` 替代用户提示。

#### 3.1.2 分类树接口取值格式（CRITICAL — 必须严格按此格式绑定）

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

#### 3.1.3 列表页选项字段必须将 id 转成文本（CRITICAL）

> **[CRITICAL]** 列表 `el-table` 中，凡 `component_type` 为 **单选 (`radio`)、下拉 (`select`/`options`)、复选 (`checkbox-group`)、级联 (`cascader`)、树选择 (`tree-select`)** 的列，**禁止直接展示存库的 id**，必须转成选项 `label` 文本后再显示。

**适用控件类型**

| `component_type` | 存库值形态 | 列表展示要求 |
|---|---|---|
| `select` / `options` / `radio` | 单个 id | 显示对应 `label` |
| `checkbox-group` | id 数组或 JSON 字符串（如 `"[1,2]"`） | 多个 `label` 用逗号拼接 |
| `cascader` / `tree-select` | 单个 id（叶子或节点） | 在树中递归查找后显示 `label` |

**推荐方案（与低代码 Runtime `getLabel` 一致）：前端选项反查**

1. `onMounted` 中先按 3.1.2 加载各选项字段的分类树数据到 `xxxOptions`。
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
| `editor` | 见下方 **富文本强制模板** | 富文本；查看态必须 `v-html`，禁止文本插值 |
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

> **[CRITICAL — 富文本查看态必须 HTML 解析]**
>
> 识别：`component_type=editor`；或需求/字段注释含「富文本」；或编辑态已写 `<Editor>`；或库中值为带标签的 HTML（如 `<p>`、`<br>`、`<strong>`）。
>
> **正确（对齐 `pc-element.js`）**：
>
> ```vue
> <el-form-item label="正文" prop="content" class="is-vertical">
>   <div v-if="isReadOnly" v-html="form.content" class="editor-content-view"></div>
>   <Editor v-else v-model="form.content" :min-height="500" />
> </el-form-item>
> ```
>
> **错误（禁止）**：查看态 `{{ form.content }}` / `<span>{{ form.content }}</span>` / `<el-input … disabled>` —— 会把 `<p>`、`<br>` 当纯文本显示。
>
> - `<Editor>` 为平台全局组件（`main.js` 已注册），**禁止** `import '@/components/Editor'`。
> - 建议附带样式（可与系统 form 对齐）：
>
> ```css
> .editor-content-view {
>   padding: 10px 15px;
>   min-height: 100px;
>   width: 100%;
>   box-sizing: border-box;
> }
> ```

#### 3.5 数据服务 SQL 开发五步法（优先级低于约束 2 已有接口清单）

> **仅当约束 2 清单与提示词 url 都覆盖不到时**，才使用 `sys_lc_data_service` 编写自定义 SQL。清单内能力（模型 CRUD、用户/部门、待办/消息只读、分类树等）**禁止**走本五步法。五步必须按序执行，不得跳步。

**第一步：需求分析**
- 明确接口类型：查询类（`SELECT`）或数据处理类（`INSERT / UPDATE / DELETE`）。
- 明确功能目标：解决页面上哪个静态数据点或业务诉求。
- 明确入参：前端传递哪些条件参数（如 `main_id`、状态、时间范围）。
- 产出：接口名称（`name`）、服务编码（`service_code`，如 `api_stats_xxx` / `api_chart_xxx` / `api_native_xxx`）、备注（`remark`）。

**第二步：确认模块（表名）**
- 从 `sys_lc_model_table` 查询确认接口涉及的数据表 `table_name`。
- 主表 + 关联子表结构时，确认 `sys_lc_data_relation` 中间表使用方式。
- **禁止使用未在 `sys_lc_model_table` 中查到的表名**。

**第三步：确认字段（G3 字段审计）**
- 从白名单（`sys_lc_model_column` 或已注入元数据）确认相关表字段，**禁止 `SELECT *`**，按需精选字段。
- **落盘前**：列出拟用物理列清单并逐一勾选「在白名单中」，未勾选的列禁止写入 `custom_sql`。
- 需要显示字典名称的字段，联表查询 `sys_category_tree` 取 `node_name`，别名固定为 `字段名 + Name`（如 `category_idName`）；**ON 必须同时约束 `category_type=表名_字段名`**：
  ```sql
  LEFT JOIN sys_category_tree cat ON cat.id = t.status_id AND cat.category_type = 'lc_表名_status_id'
  SELECT cat.node_name AS status_idName
  ```

**第四步：设置关联条件与查询范围**
- 明确表间关联字段（外键、`relate_id`、`main_id`、字典 id 等）与关联类型（`LEFT JOIN / INNER JOIN`）。
- 中间表关联条件固定写法：
  ```sql
  WHERE r.main_table = 'lc_xxx' AND r.main_id = :mainId AND r.field_name = 'yyy'
  ```
- **[CRITICAL — 查询范围]**：每条查询类 SQL 都要能回答「限定到谁 / 限定到哪条业务主体」。个人数据（笔记、记录、分配、进度）必带 `user_id = :userId`；单主体数据（某课程的讨论/章节）必带主体 ID（如 `kc_id = :kcId`）；两者都无、只剩 `del_flag='0'` 的**全表查询一律视为错误**，除非需求明写「无（全量）」。入参须同步进 `req_params_json`，前端参数缺失时不发请求。
- **[CRITICAL — 主模块详情页子模块列表]**：页签内子模块数据列表**禁止** `SELECT ... FROM lc_子模块 WHERE del_flag='0'` 全表查询。**必须**先核对元数据相关字段方向，再经 `sys_lc_data_relation` 过滤：
  - 相关字段在主表 → `r.main_table='主表' AND r.main_id=:mainId AND r.field_name='字段' AND r.relate_table='子表'`，再 `JOIN 子表 s ON r.relate_id=s.id`
  - 相关字段在子表 → `r.relate_table='主表' AND r.relate_id=:mainId AND r.field_name='子表字段'`，再 `JOIN 子表 s ON r.main_id=s.id`
  - 追问「XX列表加载失败」时优先修该 SQL，禁止无关全面分析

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
- `ORDER BY` / `WHERE` / `SELECT` 只使用白名单已确认存在的字段；**禁止**默认加 `create_time`、`del_flag` 等「常见列」——白名单没有就不要写。
- 业务表查询加 `del_flag = '0'` 条件——**仅当该表白名单含 `del_flag` 时**；白名单无此列则禁止写该条件。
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
  LEFT JOIN sys_category_tree cat ON cat.id = t.status_id AND cat.category_type = 'lc_xxx_status_id'
  WHERE t.del_flag = '0'
    AND (:deptId IS NULL OR t.dept_id = :deptId)
  ORDER BY t.sort_order ASC
  ```
  对应 `req_params_json`：
  ```json
  [{"name":"deptId","type":"Long","required":false,"description":"部门ID过滤，可空"}]
  ```

#### 3.5.1 查询范围与业务规则模板（照抄，勿自创）

治两类高频错误：查询漏过滤维（列表串数据）、业务规则只做查询不做写入。字段名以白名单为准，下列为占位。

**① 个人 / 单主体列表**

```sql
SELECT t.id, t.title, t.content
FROM lc_xxbj t
WHERE t.del_flag = '0'
  AND t.user_id = :userId
  AND t.kc_id = :kcId
ORDER BY t.create_time DESC
```

`userId` 取 `/getInfo` 的 `res.user.userId`，`kcId` 取 `route.query.id`；两者缺一不发请求。只限主体不限人时去掉 `user_id`，但不得两个都去掉。

**② 先写后查（「没有则写入」）**：写入类数据服务用 `INSERT ... SELECT ... WHERE NOT EXISTS` 保证幂等，前端顺序为「先调写入、成功后再调列表」。

```sql
INSERT INTO lc_zjfp (id, kc_id, zj_id, user_id, jd, del_flag, create_time)
SELECT UUID_SHORT(), z.kc_id, z.id, :userId, 0, '0', NOW()
FROM lc_kczj z
WHERE z.kc_id = :kcId AND z.del_flag = '0'
  AND NOT EXISTS (SELECT 1 FROM lc_zjfp f WHERE f.zj_id = z.id AND f.user_id = :userId AND f.del_flag = '0')
```

**③ 定时更新 + 封顶**：SQL 用 `LEAST` 兜底，前端定时器达上限即停。

```sql
UPDATE lc_zjfp SET jd = LEAST(100, IFNULL(jd, 0) + :step), update_time = NOW()
WHERE id = :id AND user_id = :userId AND del_flag = '0'
```

```javascript
let timer = null;
function startProgressTimer() {
  if (progress.value >= 100) { return; }
  timer = setInterval(async () => {
    const step = 0.5 / Number(chapterDuration.value || 1);
    await request({ url: '/api/lc/data-service/zjfp_progress_update', method: 'post', data: { id: fpId.value, userId, step } });
    progress.value = Math.min(100, progress.value + step);
    if (progress.value >= 100) { clearInterval(timer); timer = null; }
  }, 30000);
}
onUnmounted(() => { if (timer) { clearInterval(timer); } });
```

间隔、公式、上限、停止条件四项缺一不可。

#### 3.6 通用接口代码参考（前端调用模板）

**分类树 / 字典选项（`/system/categoryTree/tree`）** — 详见 **3.1.2**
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

**用户列表 / 部门树（选人、按企业筛选 — 禁止数据服务重写）**
```javascript
const userRes = await request({ url: '/system/user/list', method: 'get', params: { pageNum: 1, pageSize: 20 } })
const deptRes = await request({ url: '/system/dept/tree/list', method: 'get' })
```

**消息提醒 / 流程待办（只读 — 禁止 markRead / approve，禁止数据服务重写）**
```javascript
const inboxRes = await request({ url: '/system/message/inbox', method: 'get', params: { pageNum: 1, pageSize: 10 } })
const todoRes = await request({ url: '/flow/execute/toDoPage', method: 'get', params: { pageNum: 1, pageSize: 10 } })
```

**附件上传 action（CRITICAL — 禁止双重前缀）**
```javascript
// 正确：相对路径。image-upload / file-upload / audio-upload / video-upload 内部会拼 VITE_APP_BASE_API
const getUploadAction = (tName) => `/lowCode/file/upload/${tName}`

// 错误：再拼 __HC_BASE_API__ / VITE_APP_BASE_API → 实际请求变成 /dev-api/dev-api/lowCode/file/upload/...，上传失败
// const getUploadAction = (tName) => `${window.__HC_BASE_API__ || ''}/lowCode/file/upload/${tName}`
```

> 仅当**不**走上述上传组件、直接写裸 `<el-upload :action="...">` 时，才需要 `` `${window.__HC_BASE_API__ || ''}/lowCode/file/upload/${tName}` ``。

* Props 强解构与声明：`defineProps({ id, mode })`。

---


### 第五步：文件落盘与 custom_sql 干跑（🚨 门禁 G4）

> **[G4 GATE]** 必须落盘 `.vue`。有自定义数据服务才写 SQL（不含 `vue_source`）。**禁止**样式优化重写，**禁止** `lowCodeComponents/`。**禁止**执行整段落库 `INSERT INTO sys_lc_data_service`（平台落库）。
>
> **有 `custom_sql` 时强制干跑**：对每条正文在目标库执行 `EXPLAIN`（推荐）或等价只读探测；**不看返回行，只要能执行且无 `Unknown column`/语法错**。失败 → 改 SQL → 重跑，禁止宣告完成。

1. 将 Vue 写到 `huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue`。
2. 仅当需要数据服务时写 `dataServiceSql/<page_code>.sql`（`INSERT ... WHERE NOT EXISTS(code)` + `UPDATE ... WHERE code`），按 **6.2** 自检。
3. **`custom_sql` 干跑（每条必做）**：

```bash
# 从落盘文件取出 custom_sql 正文后：
# 1) 将每个 :paramName 换成占位字面量（时间/日期相关 → '2000-01-01 00:00:00'；其它 → 0 或 ''）
# 2) 在目标库执行（推荐 EXPLAIN；也可用 SELECT * FROM ( <sql> ) _dry LIMIT 0）
mysql -h"$MYSQL_HOST" -P"$MYSQL_PORT" -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$TARGET_DB" \
  -e "EXPLAIN SELECT t.id FROM lc_demo t WHERE t.id = 0 AND t.del_flag = '0'"
# 失败含 Unknown column / 语法错误 → 改 custom_sql 与 dataServiceSql 后重测
```

4. `vue_source` 由平台从 `.vue` 后处理回写。

---

### 第六步：接口验证（🚨 门禁 G5）

> **[G5 GATE]** 容器内无浏览器时，用 `curl` 带 `X-App-Id` 验证列表 / **已有**接口。须检查 **HTTP + 响应体**（业务成功、无 Unknown column）。失败先修再测。  
> **新写数据服务以 G4 干跑为准**；平台尚未落库前，curl `/api/lc/data-service/{新code}` **不能**代替 G4。  
> **⚡ 效率要求**：后端地址直接取 `$JAVA_BACKEND_URL` 环境变量（已注入，如 `http://host.docker.internal:8080`），禁止探测端口、扫描配置文件、curl 试多端口。

```bash
# 保存响应体，禁止只看 http_code（适用于列表/已有接口；非新写未落库的数据服务）
RESP=$(curl -sS -H "X-App-Id: <app_key>" -H "Content-Type: application/json" \
  -X POST -d '{}' \
  "${JAVA_BACKEND_URL}/api/lc/data-service/<code>")
echo "$RESP"
# 失败判定：含 Unknown column / 字段不存在 / bad SQL → 回到 G3/G4 改 SQL 后重测
```

---

## 检查清单 (Checklist)

### 门禁检查（Mandatory Gates）
- [ ] **[G1 — 绝对首步]** 是否已从**用户提示词**解析目标库并完成切换？未声明时是否仅问一次并等待？是否**未**走 sys_app 列库人选？
- [ ] **[G0]** G1 通过后，是否已从**提示词**提取功能需求？是否**未**读取 `pageList.md`？
- [ ] **[G2]** 编写 Vue 前是否取得白名单（已注入或查库）？拟用字段是否 ⊆ 白名单？**是否未读取或参考任何已有 Vue 页面文件？**
- [ ] **[G3 — 字段审计]** 若写 SQL：是否已列出拟用表/物理列并全部对照白名单命中？是否**未**臆造任何列名？无需数据服务时是否未凑数写 SQL？
- [ ] **[G4]** 是否已落盘 `.vue`？SQL 是否仅含数据服务（无 vue_source）？是否**未**生成 `lowCodeComponents/`？
- [ ] **[G4 — custom_sql 干跑]** 若有数据服务：每条 `custom_sql` 是否已在目标库 `EXPLAIN`/`LIMIT 0` 通过（`:参数` 已换占位）？失败是否已改后重测？是否**未**执行整段落库 INSERT？
- [ ] **[G5]** 是否已用 curl 验证列表/已有接口，且**响应体**业务成功、无 Unknown column？是否**未**用未落库的新数据服务 curl 冒充 G4 干跑？

### 功能检查
- [ ] **[快速模式]** 是否**未**生成 `lowCodeComponents/` 思路文档？是否**未**做新建页样式优化重写？
- [ ] **[已有接口优先]** 每个数据点是否先对照约束 2 清单（或提示词 url）调用现成接口？清单能覆盖的功能是否**未**再写数据服务？
- [ ] 是否遵循了系统自带 API 优先，无匹配时使用 `SysLcDataService` 编写自定义 SQL 的原则？
- [ ] 针对复杂功能，是否合理设计并编写了多个数据服务 SQL 并在前端进行了搭配组合调用？
- [ ] 若需求涉及的物理表未在 `category_id` 中找到，是否在全库 `sys_lc_model_table` 中进行了后备检索与放行？
- [ ] 如果物理表在全库 `sys_lc_model_table` 中也查不到，是否已及时向用户弹出"模型表不存在"提醒并终止流程？
- [ ] 是否已根据提示词/当前文件正确定位 `folder_name` 与 `page_code`？
- [ ] 若提示词列出多页，是否按清单处理且**未**读取 `pageList.md`？
- [ ] 所有 Vue 文件路径是否均符合 `huidiandian-ui/src/views/pc/dynamic/` 前缀？
- [ ] 是否确认**全程未读取** `pageList.md`？需求是否仅来自提示词？
- [ ] 数据服务 SQL 是否固定保存写入至 **`dataServiceSql/<page_code>.sql`**？
- [ ] **[平台落库]** 是否**未**自行执行落库 `INSERT`/`UPDATE` 写入 `sys_lc_data_service`？是否已对 `custom_sql` 做 G4 干跑？是否把 `.vue` 落盘交给平台回写 vue_source？
- [ ] **[数据服务主键 ID]** 新增 `sys_lc_data_service` 记录的 `id` 是否使用 18-19 位雪花 ID（如 `317975196424343552`）？
- [ ] **[数据服务 type 字段 — 严禁默认 '1']** 所有自定义 SQL 数据服务记录的 `type` 是否已设置为 `'2'`（自定义 SQL 查询）？严禁使用默认值 `'1'`（基于模型配置）。
- [ ] **[数据服务绑定 page_id — 必填]** 新增的每条 `sys_lc_data_service` 记录，`page_id` 是否已设置为当前页面在 `sys_lc_page_source` 表中的 `id` 值？是否确认为非 NULL 且非错误页面 ID？
- [ ] **[SQL 幂等性与页面同步]** SQL 脚本是否按 `code` 幂等：包含 `INSERT ... WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code = ...)`，并补有 `UPDATE sys_lc_data_service ... WHERE code = ...`？
- [ ] **[禁止 SQL 写 vue_source]** SQL 中是否**没有** `UPDATE sys_lc_page_source SET vue_source`？完整 Vue 是否已落盘 `.vue`？
- [ ] **[数据服务 custom_sql 完整]** 每条 INSERT 的 `custom_sql` 是否为完整业务 SQL（非空、非 TODO/SELECT 1 占位）？
- [ ] **[req_params_json 参数齐全]** `req_params_json` 是否为含 `name/type/required/description` 的 JSON 数组，且覆盖 `custom_sql` 中全部 `:参数名`？（无入参才允许 `'[]'`）
- [ ] **[SQL 别名避坑 — 严禁 t 结尾]** 所有数据服务 SQL 中的表/子查询别名是否均**未以字母 t 结尾**（如未出现 `latest`、`result`、`list` 等，已使用 `agg_row`、`sub_q` 等），避免触发引擎 `normalizeDataServiceSql` 正则误改写参数名？
- [ ] **[动态下拉框]** 所有 `el-select` 选项是否均通过 `v-for` 绑定 `onMounted` 动态请求的字典数据，无硬编码 `el-option`？
- [ ] **[分类树取值格式]** 调用 `/system/categoryTree/tree` 后，选项是否按 `res.data?.[0]?.children || res.data || []` 取值？展示字段是否为 `item.label`、绑定值是否为 `item.id`（未误用 `name`/`node_name`/`value`）？
- [ ] **[列表选项列 id→文本]** 列表中 select / radio / checkbox-group / cascader / tree-select 列是否均通过 `getLabel(options, row.field)`（或 SQL `字段名Name`）展示文本，**未直接显示原始 id**？
- [ ] **[表单组件精准映射]** 编写表单项时，是否已严格根据 `sys_lc_model_column.component_type` 参照 `pc-element.js` 策略映射表选取对应的 Element Plus 或自定义组件？
- [ ] **[富文本查看态 — v-html]** 凡 `editor` / 富文本字段，查看/只读态是否使用 `<div v-html="…" class="editor-content-view">`？是否**未**用 `{{ form.xxx }}` 导致 HTML 标签原样显示？编辑态是否用全局 `<Editor>`（未 import `@/components/*`）？
- [ ] **[上传 action — 禁止双重前缀]** `getUploadAction` / 上传组件 `:action` 是否仅为 `/lowCode/file/upload/${tableName}`？是否**未**再拼 `__HC_BASE_API__` / `VITE_APP_BASE_API` / `__HC_API_URL__`？
- [ ] **[禁止臆想 — 最高优先]** 代码中所有 `el-form-item prop`、`el-table-column prop`、SQL 物理列名是否**全部来自白名单**（`sys_lc_model_column` / 已注入元数据）？有无任何凭猜测拼写的字段名？写 SQL 前是否完成 G3 字段审计清单？
- [ ] **[禁止臆想 — 最高优先]** SQL 中的表名是否**全部来自 `sys_lc_model_table.table_name`**？有无自行推测的表名？
- [ ] 若某字段在白名单中不存在，是否已暂停该字段编写并向用户发出提示（而非臆造）？
- [ ] **[禁止参考已有页面 — 唯一需求来源]** 编写页面代码时，是否**未**读取、参考、模仿或复制任何已有 Vue 页面结构？所有 UI 布局是否严格基于**用户提示词**的功能需求独立设计？
- [ ] **[待办事项/消息提醒 — 只读已有接口]** 待办是否走 `/flow/execute/toDoPage`、消息是否走 `/system/message/inbox`？是否**未**用数据服务查 `sys_message`？是否**未**调用 markRead / approve / 删除等写接口？
- [ ] **[工作流 — 模块已启用]** 若 `is_workflow_enabled='1'` / `module_comment` 为已启用：详情页是否含 `LcAuditRecord` + `LcFlowChart` + 查看 Tabs？列表是否有 `audit_status` 列与提审/审核？是否**未** import `@/components/*`、**未**用假 timeline？未启用时是否**未**强行加入工作流 UI？
- [ ] **[链接/跳转 — 禁止臆造，须查库]** 页面上所有链接与跳转目标是否均来自【元数据已注入】`routes`/`form_nav`/`route_path`，或补查 `sys_lc_page_source` + `sys_lc_page_registry.route_path`？是否**未**臆造猜测路径？本模块表单/列表无自定义页时是否已回落 `default_form`/`default_list`？其它跳转查不到时是否已中断提示？
- [ ] **[添加/修改/查看 — 进数据详情页]** 添加、修改、查看是否 `router.push` 到 `form_nav.data_detail`（或运行时 customDetailPage）？找不到时是否回落 `/dynamic/${tableName}/form`？是否**未**自写 form dialog / 弹窗表单？
- [ ] **[列表路径 — 系统 list 兜底]** 返回列表/跳转数据管理列表是否优先 `form_nav.data_list`？找不到时是否回落 `/dynamic/${tableName}/list`？
- [ ] **[按钮权限 — 角色模块权限]** 功能按钮是否按 `modelId` 调用 `/lowCode/modelRole/currentUserInfo/{modelId}`（`getCurrentUserPermission`）取得 `canAdd/canEdit/...`，并用 `v-if` 控制？是否**未**改用 `v-hasPermi` / 查询 `sys_menu`？无 modelId 却需要增删改时是否已向用户提示？
- [ ] **[提示词切库 — G1 绝对首步]** 是否在任何其他步骤之前已按提示词切换目标库？有无先写代码再切库？有无违反禁令去读 `pageList.md` 或列 `sys_app` 等人选？
- [ ] **[快速模式 — 禁样式重写]** 是否未对新建页做样式优化重写？
- [ ] **[curl G5]** 是否已用 curl 带 `X-App-Id` 验证列表/已有接口，并检查**响应体**业务成功、无 Unknown column？失败项是否已修复并重测？是否**未**用未落库新数据服务 curl 代替 G4 干跑？
- [ ] **[G4 干跑]** 每条 `custom_sql` 是否已 `EXPLAIN`/`LIMIT 0` 通过（含 `:参数` 占位替换）？
- [ ] **[查询范围 — 禁止无限定全表]** 每条查询类 SQL 是否都带了需求「查询范围」对应的过滤维（个人数据带 `user_id`、单主体数据带主体 ID、子模块列表走 `sys_lc_data_relation`）？只剩 `del_flag='0'` 的全表查询是否都已改掉（需求明写「无（全量）」除外）？入参是否已进 `req_params_json`、前端参数缺失时不发请求？
- [ ] **[业务规则 — 接口与前端都要落]** 需求中的「没有则写入 / 先写入后查询 / 每隔 N 秒 / 更新进度 / 超过则按上限」是否都产出了数据处理类接口（INSERT/UPDATE）**并且**有前端触发代码（写入时机 / `setInterval` / 达上限停止）？有无只做查询接口就宣告完成？
