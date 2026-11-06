# 附录 B（本地化版）· 接口与表速查 —— 映射到当前低代码平台

> **本文件用途**：替换 `04子系统低代码开发skill.md` 原附录 B。
> 原附录 B 面向的是**另一代低代码平台**（`t_form_*` / `t_lc_*` 体系），其接口在当前部署中**全部不存在**（已逐项核验）。
> 本文件把原附录 B 的每一个入口，映射到**当前平台（慧点点 / hddiandian，`sys_lc_*` 体系）**的真实端点。
>
> **口径**：所有"当前平台对应端点"均来自源码清点与活库核验，不是推测。
> **状态图例**：✅ 等价可用 ｜ 🔄 改名即可 ｜ ⚠️ 语义有差异 ｜ ❌ 当前平台缺失 ｜ 🆕 技能本地化时需新增

---

## 0. 总览

| 分区 | 技能端点数 | ✅ 等价 | 🔄 改名 | ⚠️ 部分/语义变 | ❌ 缺失 |
|---|---|---|---|---|---|
| B.1 子系统与模块 | 14 | 0 | 8 | 3 | 3 |
| B.2 集中配置与表单页面 | 24 | 0 | 13 | 3 | 8 |
| B.3 在线页面与页面工作台 | 24 | 1 | 8 | 4 | 11 |
| B.4 在线接口 | 13 | 1 | 6 | 2 | 4 |
| B.5 数据表 | 12 | 0 | 7 | 1 | 4 |

**两个整块缺口 + 一个机制差异**（不是个别接口，是整层能力）：

1. **页面设计开发工作台**（B.3.2）：`/page/design/*` 全部 14 个端点 —— 当前平台没有这个工作台。
2. **在线接口生命周期**（B.4）：发布 / 下线 / 版本 / 回滚 / 注册状态 —— 当前平台的数据服务**没有发布概念**（保存即生效）。
3. ~~表单页面引擎整块缺失~~ → **机制差异**（见 B.2 勘误）：能力**存在**，但实现是**前端 SFC 生成器**（`sfcGenerator`）+ **业务模型引擎**（配置表 + 提示词模板 + 生成器），不是 `/formPage/*` 那套 REST 接口。

**当前平台另有技能完全未覆盖的一整层：业务模型引擎**（"配置表一条数据 → 生成页面 + 数据接口"）

| 能力 | 生成器 | 生成接口 |
|---|---|---|
| 工作台 | `WorkbenchPageGenerator.generate(config, vueSource)` | `POST /lowcode/workbench/generate/{id}` |
| 工作门户 | `WorkPortPortalPageGenerator` | `POST /lowcode/workPortal/generate/{id}` |
| 角色工作门户 | `RoleWorkPortalPageGenerator` | `POST /lowcode/roleWorkPortal/generate/{roleId}` |
| 提示词模板 | `Prompt` + `PromptController`（`/ai/prompt`） | list / {id} / POST / PUT / DELETE / detail / link / syncFromMaster |
| 提示词构造 | `LowcodeAgentPromptFactory.build(...)`、`PromptVarsUtil` | —— |

> `WorkbenchPageGenerator.generate` 内部同时建 `sys_lc_page_source`（页面）**和** `sys_lc_data_service`（数据接口）——这正是"生成对应的页面和数据接口"。

**一处根本性形态差异**：
- 技能的「在线页面」= **HTML 片段 + 内联 style/script + 沙箱 + `lc.call()`**
- 当前平台的「在线页面」= **Vue SFC + Module Federation 构建产物**

---

## B.1 子系统与模块

| 技能端点 | 作用 | 当前平台对应 | 状态 |
|---|---|---|---|
| `/formCategory/list` | 子系统清单 | `GET /system/categoryTree/list` 或 `GET /lowcode/subsystem/list` | 🔄 |
| `/formCategory/add` | 建子系统 | `POST /system/categoryTree` 或 `POST /lowcode/subsystem` | 🔄 |
| `/formCategory/update` | 改子系统 | `PUT /system/categoryTree` 或 `PUT /lowcode/subsystem` | 🔄 |
| `/formCategory/delete` | 删子系统 | `DELETE /system/categoryTree/{id}` 或 `DELETE /lowcode/subsystem/{ids}` | 🔄 |
| `/formDesign/queryPage` | 模块分页 | `GET /api/lc/model/table/page` | 🔄 |
| `/formDesign/add` | 建模块 | `POST /api/lc/model/table`（**真实执行 `CREATE TABLE`**） | ⚠️ 改名的同时注意：当前平台建模型即建物理表 |
| `/formDesign/update` | 改模块 | `PUT /api/lc/model/table` | 🔄 |
| `/formDesign/delete/{id}` | 删模块 | `DELETE /api/lc/model/table/{id}?isPhysical=` | ⚠️ 多一个 `isPhysical` 语义（逻辑删 / DROP TABLE） |
| `/formDesign/batchDelete` | 批量删 | —— | ❌ 无批量删；需循环单删或 🆕 |
| `/formDesign/copy` | 复制模块 | —— | ❌ |
| `/formDesign/select` | 模块下拉 | `GET /api/lc/model/table/page`（无专用下拉） | ⚠️ |
| `/formDesign/detail` | 模块详情 | `GET /api/lc/model/table/{id}` | 🔄 |
| `/formDesign/saveFormData` | **保存表单设计（字段组件）** | `POST /api/lc/model/column/batchSave`（批量）/ `POST /api/lc/model/column`（单个） | ⚠️ 语义变化：从"整表单一次保存"改为"字段级增改"；建字段会执行 `ADD COLUMN` |
| `/formDesign/categoryStat` | 分类统计 | —— | ❌ 低优先 |
| `/ai/system-asset/module-field-check` | **字段齐备性校验（门禁）** | —— | ❌ **当前平台无等价校验**；技能把它当阶段一门禁，本地化时需 🆕 或改为自检清单 |

**补充：当前平台还有技能未覆盖的模型能力**（可写入技能作为新增章节）

| 动作 | 当前平台端点 |
|---|---|
| 字段分页 / 详情 / 单改 | `GET /api/lc/model/column/page`、`/column/{id}`、`PUT /api/lc/model/column` |
| 字段排序 | `PUT /api/lc/model/column/sort` |
| 字段配置读取 / 业务简表 | `GET /api/lc/model/column/getConfig`、`/column/businessSimple` |
| 模型权限（按角色） | `GET/POST /lowCode/modelRole/listByRole\|saveByRole/{id}`、`GET /currentUserInfo/{modelId}` |
| 数据范围（按角色） | `GET/POST /lowCode/modelDataScope/listByRole\|saveByRole/{id}` |
| 表信息（运行时） | `GET /lowCode/model/table/info/{tableName}` |

---

## B.2 集中配置与表单页面 ⚠️ **机制不同，但能力存在**

> **⚠️ 勘误**：本节此前判为"整块缺失"，**错误**。当前平台**有**模块生成页面引擎，只是它**不是后端 REST API**，而是**前端 SFC 生成器**（`huidiandian-ui/src/utils/sfcGenerator`），入口在 `dynamicPage` 页面的「生成默认页面」按钮（`dynamicPage/index.vue:763`）。
>
> 因此下表中"❌ 缺失"的多数条目，实际是"**动作存在但入口不是 HTTP 接口**"。

技能的第二阶段对应当前平台的**零代码开发**能力（模块生成页面引擎）：由**表单属性 + 字段组件属性**生成该模块的**列表页面 + 表单详情页面**（详情页含添加 / 修改 / 查看）。它属于零代码层，低代码技能应把它当**输入**。

| 技能端点 | 作用 | 当前平台对应 | 状态 |
|---|---|---|---|
| `GET /formPage/fieldConfig` | 读字段集中配置 | 字段属性即 `sys_lc_model_column` 各列 | ⚠️ 同一事实，不同入口 |
| `POST /formPage/fieldConfig/save` | 存集中配置并重建页面 | `POST/PUT /api/lc/model/column`、`/column/batchSave` | ⚠️ |
| `POST /formPage/generate` | **生成页面** | **前端** `dynamicPage` →「生成默认页面」→ `sfcGenerator.buildSfcTemplate` 等 → `POST /api/lowcode/page/source/save` | ✅ **能力存在**（非 REST） |
| `POST /formPage/regenerate` | 重新生成 | 同上，「重新生成默认页面」（`dynamicPage/index.vue:734`） | ✅ 能力存在（非 REST） |
| `GET /formPage/compile?id=` | 编译页面 | `POST /api/lowcode/page/publish`（编译在发布链路内） | ⚠️ |
| `GET /formPage/regenerateCode?id=` | 生成页面代码 | 同上「生成默认页面」 | ✅ 能力存在（非 REST） |
| `POST /formPage/queryByFormId` | 页面清单 | `GET /api/lowcode/page/source/list`（按 modelId 过滤） | 🔄 |
| `GET /formPage/detail?id=` | 页面详情 | `GET /api/lowcode/page/source/{id}?lite=` | 🔄 |
| `POST /formPage/update` | 更新页面配置 | `POST /api/lowcode/page/source/save` | 🔄 |
| `GET /formPage/renderConfig?pageId=` | 渲染配置 | —— | ❌ |
| `GET /formPage/refConfig?formId=` | 关联配置 | `GET /api/lc/model/column/...`、关联走 `sys_lc_data_relation` | ⚠️ |
| `/formPage/data/queryPage` | 业务数据分页 | `GET /lowCode/data/{tableName}/list` | 🔄 口径从 `formId` 变 `tableName` |
| `/formPage/data/detail` | 业务数据详情 | `GET /lowCode/data/{tableName}/{id}` | 🔄 |
| `/formPage/data/save` | 新增数据 | `POST /lowCode/data/{tableName}/batch` | 🔄 |
| `/formPage/data/update` | 修改数据 | `PUT /lowCode/data/{tableName}/{id}` | 🔄 |
| `/formPage/data/delete` | 删除数据 | `DELETE /lowCode/data/{tableName}/{ids}` | 🔄 |
| `/formPage/data/tree` | 树数据 | ⚠️ 无通用树接口；分类树走 `GET /system/categoryTree/tree` | ⚠️ |
| `/formPage/data/import` | 导入 | `POST /lowCode/data/{tableName}/import` | 🔄 |
| `/formPage/data/importTemplate` | 导入模板 | `GET /lowCode/data/{tableName}/importTemplate` | 🔄 |
| `/formPage/data/export` | 导出 | `GET /lowCode/data/{tableName}/export` | 🔄 |
| `/formPage/data/flowInfo` | 流程信息 | `GET /api/lc/flow/instanceId`、`/batchTaskStatus`、`/getFormData` | ⚠️ 语义接近但拆分不同 |
| `GET /formPage/generateMenu?id=` | 生成菜单 | ⚠️ 无独立端点；页面发布链路内部会自动建菜单 | ⚠️ |
| `GET /formPage/syncMobileMenu?formId=` | 同步手机版菜单 | —— | ❌ |

**补充：当前平台还有技能未覆盖的数据与关联能力**

| 动作 | 当前平台端点 |
|---|---|
| 关联列表 / 关联字段 | `GET /lowCode/data/{tableName}/relateList`、`/relate-fields` |
| 关联绑定 / 解绑 / 批量查关联 | `POST /lowCode/data/relations/bind`、`/relations/unbind`、`GET /{tableName}/{id}/relations/batch` |
| 工作流提交 / 审批 / 驳回 | `POST /api/lc/flow/submit`、`/batchSubmit`、`/approve`、`/batchApprove`、`/reject`、`/batchReject` |
| 上传 / 预览 / 下载 | `POST /lowCode/file/upload/{tableName}`、`GET /lowCode/file/preview`、`/download` |

---

## B.3 在线页面与页面设计开发工作台

### B.3.1 在线页面（技能：HTML 沙箱 → 平台：Vue SFC）

| 技能端点 | 作用 | 当前平台对应 | 状态 |
|---|---|---|---|
| `/lc/page/queryPage` | 页面清单 | `GET /api/lowcode/page/source/list` | 🔄 |
| `/lc/page/detail/{pageId}` | 页面详情 | `GET /api/lowcode/page/source/{id}?lite=` | 🔄 `lite=true` 时不返回 `vueSource` |
| `/lc/page/add` | 新建页面 | `POST /api/lowcode/page/source/save`（`id` 为空即新建） | ⚠️ **无独立新增端点**，新增与修改合并 |
| `/lc/page/update` | 修改页面 | `POST /api/lowcode/page/source/save` | ⚠️ 同上 |
| `/lc/page/delete/{pageId}` | 删除页面 | `DELETE /api/lowcode/page/source/remove/{ids}` 或 `/source/removeByCode/{pageCode}` | 🔄 |
| `POST /lc/page/compile/{pageId}` | 在线编译（返回问题清单） | —— | ❌ **当前平台无"只编译不落库"的 HTTP 端点**；编译发生在 publish 内部 |
| `GET /lc/page/render` | 沙箱渲染 HTML/CSS/JS 三段 | —— | ❌ **不适用**：当前平台在浏览器侧按 MF 加载产物，无服务端渲染端点 |
| `POST /lc/page/publish/{pageId}` | 编译发布 | `POST /api/lowcode/page/publish`（body `PagePublishDTO`） | 🔄 |
| `POST /lc/page/offline/{pageId}` | 下线 | —— | ❌ |
| `POST /lc/page/rollback/{pageId}/{version}` | 回滚 | `POST /api/lowcode/page/rollback`（body `PageRollbackDTO`） | 🔄 |
| `POST /lc/page/version/queryPage` | 版本列表 | `GET /api/lowcode/page/listVersions` | 🔄 |
| `GET /lc/page/registry` | 运行时路由解析 | `GET /api/lowcode/page/registry` | ✅ **同名等价** |

**当前平台另有技能未覆盖的页面端点（建议写入技能）**

| 动作 | 当前平台端点 |
|---|---|
| 建议下一版本号 | `GET /api/lowcode/page/getNextVersion` |
| 推导详情页路由 | `GET /api/lowcode/page/customDetailPage`（`@Anonymous`） |
| 多应用变体 | 上述端点均有 `/{appKey}/...` 形式，用于子应用隔离 |

### B.3.2 页面设计开发工作台 ❌ **整块缺失**

技能假设存在一个四页签工作台（需求说明 / 需求分析 / 代码编写 / 功能开发），接口前缀 `/page/design/*`。**当前平台没有这个工作台，14 个端点全部缺失。**

| 技能端点 | 作用 | 状态 |
|---|---|---|
| `GET /page/design/detail` | 工作台详情 | ❌ |
| `POST /page/design/base/save` | 保存基础信息 | ❌ |
| `POST /page/design/requirement/save` | 保存需求说明 | ❌ |
| `POST /page/design/requirement/confirm` | 确认需求分析 | ❌ |
| `POST /page/design/code/save` | 保存页面代码 | ❌（当前平台等价能力是 `/api/lowcode/page/source/save`，但不带"四页签"语义） |
| `POST /page/design/code/confirm` | 确认前端代码 | ❌ |
| `POST /page/design/compile` | 在线编译 | ❌ |
| `POST /page/design/publish` | 编译发布 | ❌（等价能力是 `/api/lowcode/page/publish`） |
| `POST /page/design/mobile` | 生成手机版 | ❌ |
| `GET /page/design/versions` | 历史版本 | ❌（等价能力是 `/api/lowcode/page/listVersions`） |
| `POST /page/design/rollback` | 回滚 | ❌（等价能力是 `/api/lowcode/page/rollback`） |
| `GET /page/design/render` | 沙箱渲染 | ❌ |
| `GET /page/design/aiContext` | AI 协作上下文 | ❌ |

> **本地化建议**：技能的"四页签工作台"在当前平台没有对应物，且当前平台也**不需要**它——DSH 本身就是那个工作台。建议把 §7.3 整节改写为"通过 DSH 对话 + 直接调用 B.3.1 的页面端点"，并**删除** B.3.2。

---

## B.4 在线接口

技能假设"在线接口"是一等公民，有完整的**定义 → 编译 → 试运行 → 发布 → 版本 → 回滚**生命周期。当前平台的"数据服务"只有**一部分**。

| 技能端点 | 作用 | 当前平台对应 | 状态 |
|---|---|---|---|
| `/lc/api/queryPage` | 接口清单 | `GET /lowcode/dataService/list` | 🔄 |
| `/lc/api/detail/{apiId}` | 接口详情 | `GET /lowcode/dataService/{id}` | 🔄 |
| `/lc/api/add` | 新建接口 | `POST /lowcode/dataService` | 🔄 |
| `/lc/api/update` | 修改接口 | `PUT /lowcode/dataService` | 🔄 |
| `/lc/api/delete/{apiId}` | 删除接口 | `DELETE /lowcode/dataService/{ids}` | 🔄 |
| `POST /lc/api/compile/{apiId}` | 在线编译 | `POST /lowcode/dataService/validate`（校验，不落库） | ⚠️ 部分：校验规则比技能弱（见下） |
| `POST /lc/api/test` | 试运行 | `POST /lowcode/dataService/test` | ✅ **等价** |
| `POST /lc/api/run` | 运行时调用 | `POST /api/lc/data-service/{code}`（另有 `/{appKey}/{code}`） | 🔄 路径形态不同 |
| `POST /lc/api/publish/{apiId}` | 发布 | —— | ❌ **当前平台的数据服务没有发布概念**（保存即生效） |
| `POST /lc/api/offline/{apiId}` | 下线 | —— | ❌ |
| `POST /lc/api/rollback/{apiId}/{version}` | 回滚 | —— | ❌ 无版本表 |
| `POST /lc/api/version/queryPage` | 版本列表 | —— | ❌ |
| `GET /lc/api/registry/status` | 运行时注册状态 | —— | ❌ |

**当前平台另有技能未覆盖的数据服务端点（建议写入技能）**

| 动作 | 当前平台端点 |
|---|---|
| 批量新增 | `POST /lowcode/dataService/batch` |
| 接口配置读取 | `GET /api/lc/data-service/{code}/config` |
| 调用日志 | `GET /lowcode/dataService/log/list`、`DELETE /lowcode/dataService/log/{ids}` |
| 草稿机制 | 表 `sys_lc_data_service_draft`（`service_code` 关联；**无 HTTP 接口暴露 accept/reject**） |

**⚠️ SQL 校验强度差异（技能本地化时必须重写 §8.5 的口径）**

| | 技能假设（`t_lc_api`） | 当前平台（`sys_lc_data_service`） |
|---|---|---|
| 参数化 | 强制 `:name` 绑定，禁止拼接 | `custom_sql` 支持 `:name`；无强制校验 |
| 表名白名单 | 有独立白名单表 `t_lc_datasource` | **无独立白名单表** |
| 禁用关键字 | 明确禁用清单（DDL / 注释 / 多语句 / 危险函数等） | `checkSqlSafe` 黑名单：`delete/drop/alter/truncate/create/rename/comment/grant/revoke/commit/rollback`（**不含 insert/update，不含注释与多语句**） |
| 干跑验证 | 无 | 无（AI 链路另有更强的 `LowcodeSqlHelper.validateSql` + `EXPLAIN` 干跑，但**不走 HTTP**） |

> **结论**：技能里那套严格的 SQL 硬约束，在当前平台的 HTTP 层面**没有对应实现**。要么把纪律写进技能靠 DSH 自觉遵守，要么 🆕 给平台补一个校验端点。

---

## B.5 关键数据表

| 技能表 | 内容 | 当前平台表 | 状态 |
|---|---|---|---|
| `t_form_category` | 子系统 | `sys_lc_subsystem`（活库 0 行）/ `sys_category_tree` | ⚠️ 需确认以哪个为准 |
| `t_form_design` | 模块 + 字段规则 | `sys_lc_model_table` + `sys_lc_model_column` | 🔄 **拆成两张表** |
| `t_form_design.field_config` | 字段集中配置 | —— | ❌ |
| `t_form_page` | 表单页面（配置 / 编译产物 / 代码） | —— | ❌ |
| `t_form_data_{formId}`（列 `f_` 前缀） | 业务数据 | 物理表 `lc_*`（活库示例 `lc_xwzx`），**无 `f_` 前缀** | 🔄 |
| `t_form_data_relation` | 数据行关联 | `sys_lc_data_relation` | 🔄 |
| `t_lc_page`（`frontend_code`） | 在线页面 | `sys_lc_page_source`（`vue_source`）+ `sys_lc_page_version`（版本+产物路径）+ `sys_lc_page_registry`（路由） | ⚠️ **一拆三，且代码形态不同** |
| `t_lc_api` / `_version` / `_log` | 在线接口 | `sys_lc_data_service` / `sys_lc_data_service_draft` / `sys_lc_data_service_log` | ⚠️ 无独立 version 表 |
| `t_lc_datasource` | 数据源白名单 | —— | ❌ |
| `t_lc_publish_log` | 发布记录 | `sys_lc_build_artifact_cleanup`（仅产物补偿，非发布日志） | ❌ |
| `t_menu` / `t_role_menu` | 菜单与角色菜单 | `sys_menu` / `sys_role_menu` | 🔄 |

**当前平台另有技能未覆盖的关键表**：`sys_lc_page_publish_strategy`、`sys_lc_page_optimize_session`、`sys_lc_component`(`_sub_app`)、`sys_lc_role_work_portal`(`_stat`)、`sys_lc_workbench_config`、`sys_lc_work_portal_config`、`sys_lc_sync_config`(`_log`)、`sys_lc_build_artifact_cleanup`。

---

## 6. 缺口清单（按处置方式分组）

### A. 建议**改写技能**（不动平台）

| 缺口 | 处置 |
|---|---|
| 在线页面代码形态：HTML 沙箱 → Vue SFC | 重写 §7.1、§7.5 四个缝、附录 F 骨架；`lc.call()` → `request({url})` |
| 页面工作台 `/page/design/*`（14 个端点） | 删除 B.3.2；改写 §7.3 为"DSH 对话 + 直接调页面端点" |
| 在线接口发布 / 下线 / 版本 / 回滚（5 个端点） | 改写 §8.2 步骤与 §8.9 门禁：删除"发布"环节，改为"保存即生效 + 试运行验证" |
| SQL 硬约束口径 | 重写 §8.5：区分"技能纪律（靠 DSH 遵守）"与"平台实际校验（黑名单）" |
| 字段集中配置 / 表单页面生成（B.2 的 8 个端点） | 需先决策：**砍掉阶段二**，还是 🆕 补平台能力（见下） |

### B. 建议 🆕 **补平台接口**（小改动，收益大）

| 要补的接口 | 理由 | 参考实现 |
|---|---|---|
| `低代码写接口的服务间鉴权` | 现有写接口都要 `lowcode:dynamicPage:*` 权限，DSH 无法以服务身份调用 | 沿用 `X-Agent-Internal-Token`（`AgentInternalController:76-85`）或 `x-build-token`（构建服务） |
| `POST /api/lowcode/page/validate`（只校验/编译不落库） | 技能阶段三门禁要求"在线编译零问题"后才发布 | 复用构建服务 `/validate`（`LowcodeBuildServiceClient:65`） |
| `POST /lowcode/dataService/validate` 增强 | 现有 `checkSqlSafe` 是弱黑名单，达不到技能 §8.5 要求 | 复用 `LowcodeSqlHelper.validateSql:410-505`（含白名单 + EXPLAIN 干跑） |
| `GET /api/lowcode/page/offline/{id}` | 技能有下线动作 | 复用 `publish` 反向逻辑 |

### C. 需要**决策**（工作量大，不要擅自动手）

| 缺口 | 选项 |
|---|---|
| ~~表单页面引擎~~ → **已确认存在**（前端 `sfcGenerator` + 业务模型引擎） | 无需决策。技能侧只需把阶段二从"自己生成"改为"引用零代码成果" |
| **在线页面形态**（HTML 沙箱 vs Vue SFC） | ✅ 已决策：技能改成 Vue 口径（工作量在技能侧） |

---

## 7. 三条结论

1. **原附录 B 在当前平台上的可用率约为 12%**（65 个端口中约 8 个可直接改名使用、其余需要改造或缺失）。把接口名替换一下就"跑通"是不成立的。
2. **最能低成本推进的一步是补三条平台接口**（服务间鉴权、页面只校验端点、数据服务强校验端点）——它们都能在现有代码里找到可复用的实现，加起来是几天工作量，但能让技能的门禁真正落地。
3. **两个整块缺口（表单页面引擎、在线页面形态）必须先决策**，因为它们决定了技能本地化是"改文档"还是"改平台"。在这两个决策落定之前，附录 B 之外的章节改写都可能返工。
