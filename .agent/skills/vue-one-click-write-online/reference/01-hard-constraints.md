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
   * **[CRITICAL — SQL 幂等性与主键生成]** 脚本必须具备重复执行能力：新增 `sys_lc_data_service` 数据服务记录时，主键 `id` 写任意 18-19 位数字占位（可直接用 `page_id`），**平台落库前会统一覆盖为服务端雪花 id**，严禁自增 ID（如 1, 2, 3），也禁止为避免主键冲突查库取号；**禁止** `DELETE FROM sys_lc_data_service ...` 预删；必须改为按 `code` 幂等：`INSERT ... SELECT <snowflake_id> ... WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code = '<service_code>')`，随后 `UPDATE sys_lc_data_service ... WHERE code = '<service_code>'`。
   * **[CRITICAL — 数据服务 type 字段强制使用 '2']** `sys_lc_data_service.type` 字段定义（`SysLcDataService.java` 注释）：**`'1'` = 基于模型配置，`'2'` = 自定义 SQL 查询**。一键编写流程生成的全部是自定义 SQL 数据服务，**`type` 必须无条件填 `'2'`**。`'1'` 是数据库表的默认值，**绝对禁止不指定 type 字段依赖默认值插入**，这会导致数据服务类型识别错误、API 调用失败。
   * **[CRITICAL — 数据服务必须绑定 page_id]** 新增 `sys_lc_data_service` 记录时，**`page_id` 字段为必填项**，必须设置为当前页面在 `sys_lc_page_source` 表中对应记录的 `id` 值（根据 `page_code` 和 `terminal_type = 'pc'` 查询获取）。**严禁 `page_id` 为 NULL 或填入错误的无关页面 ID**。此字段是数据服务与页面的唯一关联纽带，缺失会导致数据服务无法在前端正确调用和权限校验。
   * **[CRITICAL — vue_source 由平台后处理]** Agent **禁止**在 SQL 中写 `UPDATE sys_lc_page_source SET vue_source`；只落盘 `.vue`。
   * **[CRITICAL — SQL 仅在需要数据服务时交付]**：见 **6.2**。无自定义 SQL 时可以不写 `dataServiceSql` 文件。
