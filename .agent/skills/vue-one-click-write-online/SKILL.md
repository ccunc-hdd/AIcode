---
name: vue-one-click-write-online
description: 用于「在线一键编写原生 Vue 页面」。触发词：@vue-one-click-write-online、在线一键编写。目标库必须写在提示词中（库名/app_key）；不读 pageList.md；默认快速模式。禁止 @/api/*、@/store/*，统一 request({ url })。页面链接/跳转须来自元数据或 sys_lc_page_registry.route_path，禁止臆造路径。表名/字段名须 ⊆ 白名单，写 custom_sql 前强制 G3 字段审计，禁止臆造列。确认库与需求后 G1→G0→G2→G3→G4→G5（G4 有 custom_sql 须 mysql EXPLAIN/LIMIT0 干跑；G5 须验响应体）。路径 huidiandian-ui/src/views/pc/dynamic/；元数据以提示词【元数据已注入】为准；已有接口优先否则 SysLcDataService；落盘 Vue 与 dataServiceSql（仅数据服务，vue_source 由平台后处理）。细则见 SKILL-reference.md。
---

# 在线一键编写（core / 快速模式）

本文件是执行入口（约 150 行）。控件映射、接口全表、SQL 模板等细则已按章节拆到 `reference/`，导航见 [SKILL-reference.md](SKILL-reference.md)（索引，约 50 行）。**只 Read 当前需要的那一个分节文件**，不要一上来通读。

**与本地版差异**：① 目标库由提示词声明，禁止列 `sys_app` 等人选；② 禁止读取 `pageList.md`。

## 快速模式（默认，不可关闭）

- **禁止**生成 `lowCodeComponents/<page_code>_components_plan.md`
- **禁止**新建页「样式优化重写」（原约束 11）
- **禁止**在 SQL 中写 `UPDATE ... vue_source`；只写 `.vue`，由 Java 后处理入库
- **按行拆分**：推荐直接写 `text.split(/\u000d?\u000a/)`。若管道二次转义把 `\r`/`\n` 打穿成真实换行，**平台落库前会自动改写为 `\u000d`/`\u000a` 等价形式**（`LowcodeVueTextUtil`，覆盖裸 LF / CRLF / 单独 CR）。**禁止**为此做字节级自检（`cat -A`、`repr`、逐字节替换）或反复重写整个 `.vue`——落盘一次即可，交给平台兜底
- G4：有 `custom_sql` 时，落盘后必须在目标库 `EXPLAIN`/`LIMIT 0` 干跑（`:参数` 换占位；不看行数据；禁止执行整段落库 INSERT）；失败改 SQL 再测
- **分类树 JOIN（CRITICAL）**：`LEFT JOIN sys_category_tree` 的 ON **必须**同时匹配联接键与 `category_type`（格式 `表名_字段名`，如 `lc_tzgg_urgency`）。例：`ON cat.id = t.urgency AND cat.category_type = 'lc_tzgg_urgency'`。缺 `category_type` 会跨分类串数据；平台落库校验失败时会回灌本错误，须改 SQL 后再干跑
- **查询范围（CRITICAL，覆盖所有列表/明细查询）**：任何查询类 SQL **禁止**只有 `del_flag='0'` 的无限定全表；必须按需求「查询范围」落成 `WHERE` 条件 + `req_params_json` 入参。三种情形：①**个人数据**（笔记、记录、分配、进度）→ 必带当前用户（`/getInfo` 取 userId）；②**单业务主体数据**（某课程的讨论/章节）→ 必带主体 ID（路由参数）；③**主模块详情页子模块列表**（章节、成员等）→ **必须**经 `sys_lc_data_relation` 按当前主模块数据 ID 关联过滤后再 JOIN 子表（先从元数据确认相关字段在哪张表、`field_name`、目标表）。仅字典/公告等需求明写「无（全量）」的才可不带过滤维。追问「XX列表数据不对/加载失败」时优先修该 SQL，禁止无关全面分析。标准写法见 [reference/10-dataservice-sql.md](reference/10-dataservice-sql.md)（SQL 五步法第四步与「查询范围与业务规则模板」）
- **业务规则必须落到接口+前端（CRITICAL）**：需求含「没有则写入 / 先写入后查询 / 每隔 N 秒 / 更新进度 / 超过则按上限」时，**必须**同时产出数据处理类数据服务（INSERT/UPDATE）与前端触发代码（写入时机 / `setInterval` / 达上限停止）。只做查询接口 = 未完成，禁止宣告完成
- G5：容器内无浏览器时，用 `curl` 带 `X-App-Id` 验证列表/已有接口；须同时看 **HTTP 状态与响应体**；**新写数据服务以 G4 干跑为准**，不得用未落库 curl 代替
- 提示词含 `.agent/metadata-injected.md` 或【元数据已注入】时，**编写阶段零查库**；写 Vue/`custom_sql` 前仍须做 **G3 字段审计**（拟用列名 ⊆ 白名单）。**仅当 G4 custom_sql 干跑失败或平台回灌校验失败**时，才允许针对失败项补查字段，禁止编写前探路查库

## 全量重写（在线一键编写默认）

- 每次按需求**从零编写** Vue，覆盖 `vue_path`；**禁止**读取/参考库中 `vue_source`、禁止 mysql 导出旧源码
- 工作区**不预置**旧 `.vue`；禁止抄袭其它页面
- 已有 `data_services` 清单时，Vue 继续 `POST /api/lc/data-service/${code}`；`dataServiceSql` 按 code 幂等 upsert
- **已有数据服务能力判定（CRITICAL）**：以元数据 `data_services` 摘要为准（`tables` / `params` / `uses_relation_middle_table` / `sql_preview`），**禁止查库读 custom_sql 正文**。每个需求数据点独立判定：
  1. 系统已有接口清单能覆盖 → 只调 url，不写数据服务
  2. 摘要四项均满足当前数据点（含所需表、入参、子模块列表须 `uses_relation_middle_table=yes`、预览字段够用）→ **只复用该 code**，禁止再为该点写/改 SQL
  3. 缺表 / 缺参 / 子模块列表未走中间表 / 字段不足 → **不够**：换新 `code` 新建，或同 `code` 幂等 upsert（会覆盖旧 SQL）

## 门禁 G1 → G0 → G2 → G3 → G4 → G5

| 门禁 | 动作 | 阻断 |
|---|---|---|
| **G1** 首步 | 从提示词解析并切换目标库/`app_key`；未声明则只问一次 | 未切库禁止一切后续 |
| **G0** | 从提示词提取需求与 `page_code`/路径；需求为区块化「需求理解拆分」时，逐块提取 **显示内容 / 相关数据表 / 查询范围 / 页面链接说明 / 业务规则**；**不读 pageList.md** | 无需求则停；区块「查询范围」「业务规则」未提取 → 禁止写 SQL |
| **G2** | 字段白名单来自提示词【元数据已注入】（含 `【环境已就绪】`/`data_services`/`routes`/`form_nav`）；**编写阶段禁止一切 mysql**（含 SHOW DATABASES、枚举表、读 custom_sql）；import 自检无 `@/api` `@/store` | 编写阶段查库 → **[STOP]**；无白名单禁止写 Vue；禁止参考已有 Vue；跳转用 form_nav/default_* 与需求中的 `/dynamic/` 链接 |
| **G3** | 仅清单与已有 data_services 摘要覆盖不到的能力才写数据服务；写 `custom_sql` 前做 **字段审计**：列出拟用表名/列名，逐一对照白名单；通过后才写：`type='2'`、`id` 占位（平台覆盖）、完整 `custom_sql`+`req_params_json`、真实 `page_id` | 禁止用数据服务重写已有系统接口；摘要判定够用禁止再改该 code；**拟用列不在白名单 → 禁止落盘 SQL**（禁止猜字段；G4 失败后再补查） |
| **G4** | 落盘 `.vue`；有自定义 SQL 才写 `dataServiceSql/<page_code>.sql`（**不含 vue_source**）；**每条 `custom_sql` 须在目标库 mysql 干跑通过**（`EXPLAIN` 或 `SELECT … LIMIT 0`） | 无 `.vue` 禁止宣告完成；干跑失败 → **仅针对失败项补查字段** → 改 SQL 再测 |
| **G5** | curl 验证列表/已有接口：HTTP 成功且响应体业务成功、无「字段不存在」类错误；失败先修再测。**新写的数据服务尚未平台落库，不得以 curl 数据服务代替 G4 干跑** | 未通过禁止宣告完成 |

## 落盘路径

- Vue：`huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue`
- SQL（可选）：`dataServiceSql/<page_code>.sql` — 仅 `INSERT ... WHERE NOT EXISTS(code)` + `UPDATE ... WHERE code`
- `<folder_name>`：提示词元数据中的 `page_category`（数字节点 ID 或表名）

## Import 约束（联邦编译）

**允许**：`vue`、`vue-router`、`echarts`、`@antv/x6`、`element-plus`、`@element-plus/icons-vue`、`@/utils/request`  
**禁止**：`@/api/*`、`@/store/*`、`@/components/*`、`lc-*` 组件  

```js
import request from '@/utils/request'
await request({ url: '/getInfo', method: 'get' })
await request({ url: `/lowCode/modelRole/currentUserInfo/${modelId}`, method: 'get' })
await request({ url: `/lowCode/data/${tableName}/list`, method: 'get', params: queryParams })
```

落盘前：`vue_source` / `.vue` 中 `from '@/api/`、`from '@/store/` 出现次数必须为 0。

**Script 字符串（CRITICAL）**：禁止用 `'` 或 `"` **跨行**写多行文案（远程编译报 `Unterminated string constant`）。`ElMessageBox.alert` / 自动演示完成提示等多行文本须用 **反引号模板字符串** 或 `\n`：

```js
ElMessageBox.alert(
  `本次 AI 托管操作已完成：
· 快捷入口 6 项已完成巡检
AI托管处理完成，简单指令、无限精彩`,
  '提示'
)
```

## 可视化操作页面（AntV X6）

需求含「拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图」时，用 **AntV X6** 在页面内建图。本项目已引入 `@antv/x6@^3.1.8`，宿主应用已挂载 `window.X6`，产物可直接 `import`，编译服务会把该 import 替换为宿主实例（不重复打包）。

```js
import { Graph, Selection, Snapline, History, Keyboard, Clipboard, Transform, Dnd, MiniMap } from '@antv/x6'
```

- **只允许 import 上面列出的名字**。X6 3.x 已把插件统一进主包，**禁止**安装或引用 `@antv/x6-plugin-*`（这些包停留在 2.x，peer 冲突），也**禁止** import `@antv/x6-vue-shape` 或 `@antv/x6/es/...` 等子路径。节点内容用 X6 内置 `rect` + `label`。
- **生命周期（CRITICAL）**：`new Graph({ container })` 必须在容器挂载后（`onMounted` + `nextTick`）；页签内的画布要在**页签激活后**再初始化；`onBeforeUnmount` 必须 `graph.dispose()` 并置空引用。
- **数据关联与回写（CRITICAL）**：可视化操作结果必须写回它所属的模块表单数据，**禁止为图数据另建表**。
  - 读取：`GET /lowCode/data/{tableName}/{id}` 取记录，把长文本字段（默认 `graph_json`）解析后 `graph.fromJSON(...)`；
  - 保存：有主键 → `PUT /lowCode/data/{tableName}/{id}`（更新）；无主键 → `POST /lowCode/data/{tableName}`（新增），写入 `{ graph_json: JSON.stringify(graph.toJSON()) }`；
  - `tableName` 必须是字段白名单中的真实表名，`graph_json` 必须是该表**已存在**的长文本字段；字段不存在时按平台既有方式补建字段，不得臆造。

## 接口优先级

1. 提示词【元数据已注入】与 [reference/01-hard-constraints.md](reference/01-hard-constraints.md) **已有接口清单**能覆盖 → **只调用**，禁止写数据服务
2. 提示词给出的 url → 按 url 调用
3. 都没有（跨表统计/图表/复杂 JOIN）→ `POST /api/lc/data-service/${code}`，`type='2'`

常用已有接口：`/lowCode/data/${tableName}/list|{id}` CRUD、`/api/lowcode/page/customDetailPage`（数据详情路由）、`/system/categoryTree/tree`、`/system/dept/tree/list`、`/system/user/list`、`/getInfo`、`/lowCode/file/upload/${tableName}`、待办 `/flow/execute/toDoPage`、消息 `/system/message/inbox`（只读，禁止 markRead/approve）。全表与调用样例见 reference。

## 字段与控件

- 表名/字段名**只用来自白名单**（提示词【元数据已注入】），**禁止臆想 / 凭常识拼写**；编写阶段禁止为核对白名单而查库
- **写数据服务前强制字段审计（CRITICAL）**：起草 `custom_sql` 时，先列出 `SELECT`/`WHERE`/`JOIN`/`ORDER BY`/`GROUP BY` 中每一个物理列名（不含 SQL 别名、不含 `:参数`），确认每个列名都出现在对应表的白名单中；缺一列则禁止写入该列。**G4 干跑报 Unknown column 后**，才允许针对该表补查白名单。审计未通过禁止落盘 `dataServiceSql`
- 选项字段 `categoryType=表名_字段名`，展示 `item.label`、绑定 `item.id`；列表用 `getLabel`，禁止直接显示 id
- 控件类型按 `component_type` 对照 `pc-element.js`（Read reference 或该文件）
- **富文本查看态（CRITICAL）**：`component_type=editor`，或需求/字段注释含「富文本」、编辑态使用 `<Editor>` 的字段，**查看/只读态必须**用 `<div v-html="form.colName" class="editor-content-view"></div>` 解析 HTML；**禁止** `{{ form.colName }}` / `<span>{{ form.colName }}</span>`（会原样露出 `<p>`/`<br>` 等标签）。编辑态用全局组件 `<Editor v-model="form.colName" :min-height="500" />`（`main.js` 已注册，禁止 `import '@/components/*'`）。对齐 `pc-element.js` 的 `editor` 映射
- **自动编写（CRITICAL）**：白名单行/字段快照带 `[自动编写(prompt-id=…,column-id=…)]` 标记的 `editor` / `input-relate` 字段，编辑态须在对应控件**前**放置全局组件 `<AutoWrite>`（`main.js` 已注册，禁止 `import '@/components/*'`）：editor 用 `mode="editor"`；input-relate 用 `mode="relate"` 并加 `table-name`（主表物理名）、`column-name`。`prompt-id`、`column-id` 必须写成静态字符串属性（雪花ID超出 JS 安全整数范围，禁止数字字面量/数字绑定），`:module-id="modelId"`、`:data-id="currentId"`（`route.query.id` 或 `form.id`，新增态为空时按钮自动隐藏）。模板见 reference/09-form-components.md
- **上传 action（CRITICAL）**：`image-upload` / `file-upload` / `audio-upload` / `video-upload` 的 `:action` **只传相对路径** `getUploadAction(t) => \`/lowCode/file/upload/\${t}\``；组件内部已拼 `VITE_APP_BASE_API`。**禁止**再拼 `window.__HC_BASE_API__` / `__HC_API_URL__` / `import.meta.env.VITE_APP_BASE_API`（会双重前缀导致上传 404）。仅裸用 `el-upload` 时才加 `__HC_BASE_API__`
- **链接 / 跳转（CRITICAL — 禁止臆造）**：页面上**所有**链接与跳转目标（`router.push` / `router-link` / `href` / 菜单入口 / 列表行点击 / 按钮跳转 / 消息·待办点进业务页等）**必须**来自数据库或提示词【元数据已注入】中的真实路由，**禁止**凭命名习惯臆造、硬编码路径。权威来源优先级：① 元数据 `routes` / `form_nav`（`data_detail`/`data_list`/`default_form`/`default_list`）/ `route_path`；② 补查 `sys_lc_page_source` 后再取 `sys_lc_page_registry.route_path`；③ **本模块表单/列表有系统兜底**——表单无 `data_detail` 时用 `default_form=/dynamic/${tableName}/form`，列表无 `data_list` 时用 `default_list=/dynamic/${tableName}/list`（均为平台系统生成页，**不得中断**）。其它非本模块跳转查不到则**中断提示**，不得猜路径。细则见 reference 约束 15
- **添加 / 修改 / 查看**：`router.push` 到该模块**数据详情页**（元数据 `form_nav.data_detail`）；找不到则用系统默认 form（`form_nav.default_form` = `/dynamic/${tableName}/form`）。**禁止**再写独立 form dialog / 弹窗表单。当前页本身就是数据详情页时，表单写在本页，仍禁止 dialog。细则见 reference 约束 15
- **返回列表 / 跳转列表**：优先 `form_nav.data_list`（`page_function_type=manage` 的 `route_path`）；找不到则用系统默认 list（`form_nav.default_list` = `/dynamic/${tableName}/list`）
- 按钮权限：`GET /lowCode/modelRole/currentUserInfo/{modelId}` + `v-if`

## 工作流（Warm-Flow）

**判定**：提示词【元数据已注入】中 `module_comment` 含「是否已启用工作流：已启用」，或 `sys_lc_model_table.is_workflow_enabled = '1'` → 本模块**必须**接入审批流 UI。

**权威参考**：`huidiandian-ui/src/utils/sfc-generator/builder/pc-form.js`（详情页）、`pc-list.js`（列表页）。细则见 [reference/03-warmflow.md](reference/03-warmflow.md)。

**要点（CRITICAL）**：

- 使用平台全局组件 **`LcAuditRecord`**、**`LcFlowChart`**（`main.js` 已注册），**禁止** `import '@/components/*'`，**禁止** `<lc-form>` / 其他 `lc-*`
- 详情页查看态：`el-tabs`（基础信息 / 审核记录 / 流程图）+ 底部「提交审核 / 修改」+ 有待办时「审批通过 / 驳回」
- 列表页：`audit_status` 列 + 查询筛选项 + 行内/批量提审与审核跳转（`mode=audit`）
- **禁止** `el-timeline`、硬编码假审批记录冒充工作流
- 模块**未**启用工作流时，**禁止**强行加入上述 UI

## 数据服务 SQL（仅需要时）

幂等：按 `code` 落库，先 `INSERT ... SELECT 雪花ID ... WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code=?)`，再 `UPDATE sys_lc_data_service ... WHERE code=?`；**禁止** `DELETE + 固定 id INSERT`。  
必填：`id`、`name`、`code`、`type='2'`、`page_id`、完整 `custom_sql`、覆盖全部 `:参数` 的 `req_params_json`。  
**`id` 由平台接管**：落库前平台会把每条数据服务 INSERT 的 `id` 统一覆盖为服务端雪花 id。写任意 18-19 位数字占位即可（直接用 `page_id` 最省事），**禁止**为「避免主键冲突」查库看已占用 id、禁止 `SELECT UUID_SHORT()` 取号。  
别名禁止以 `t` 结尾（勿用 `latest`/`result`/`list`）。业务表加 `del_flag='0'`（**仅当白名单含 `del_flag` 时**），查询不写分页。完整模板见 reference。  
**落盘前**：G3 字段审计已通过（拟用列 ⊆ `sys_lc_model_column` / 已注入白名单）。  
**落盘后、宣告完成前（G4 干跑，CRITICAL）**：对每条 `custom_sql` 在**目标库**执行一次干跑——优先 `EXPLAIN <sql>`，查询类也可用把正文包成子查询再 `LIMIT 0`；`:paramName` **必须**先替换为占位字面量（时间类用 `'2000-01-01 00:00:00'`，其余用 `0` / `''`）；**只要能执行、无 `Unknown column`/语法错即通过，不看返回行**。失败 → 改 `custom_sql` → 重跑干跑，禁止跳过。细则与示例见 reference。

## ⚡ 执行效率规则（减少 mysql 连接与探查轮次）

1. **【元数据已注入】→ 编写阶段零查库**：禁止 `SHOW DATABASES`、禁止查 `sys_app`、禁止枚举表、禁止读 `custom_sql`、禁止双库探查、禁止试探 `X-App-Id`；`X-App-Id` 直接用提示词 `app_key`。**允许查库的唯一时机**：① G4 每条 `custom_sql` 干跑（EXPLAIN/LIMIT 0）；② 干跑报 Unknown column/语法错时，**仅针对失败项**补查 `sys_lc_model_column`；③ 平台回灌校验失败后的修复轮次。
2. **G1 通过后锁定目标库**：补查时 mysql **只连 `target_db`**，禁止 `for db in base-ry db_xxx` 双库探查。
3. **后端地址直接取环境变量**：`JAVA_BACKEND_URL` 已注入，禁止探测端口、扫描配置文件。G5 curl 直接用 `$JAVA_BACKEND_URL` 与提示词 `X-App-Id`。
4. **元数据收集完毕后立即写代码**：禁止环境探针、禁止 TaskCreate/TaskUpdate、禁止「复验别名」等中间步骤。**例外（不可跳过）**：G3 字段审计（对照已注入白名单，不查库）；G4 每条 custom_sql 干跑。
5. **Vue 和 dataServiceSql 连续落盘**：构思完毕后先写 `dataServiceSql`（若有）并 G4 干跑，再写 `.vue`；禁止先通读 `reference/` 下的分节文件。
6. **G5 精简**：新数据服务以 G4 为准；curl 只验 **1 个** `/lowCode/data/{表}/list` 代表接口 + 本次 `dataServiceSql` 涉及的 code（平台落库前 curl 数据服务可能 404，属正常）。

## 反模式

禁止参考已有 Vue；禁止未切库开工；禁止乱序门禁；禁止读 pageList.md；**编写阶段查库（含 SHOW DATABASES、枚举表、读 custom_sql）**；禁止用数据服务重写已有接口；禁止 SQL 内嵌完整 `vue_source`；模块已启用工作流时禁止假审批 UI / 禁止漏接 `LcAuditRecord`+`LcFlowChart`；禁止为添加/修改/查看自写 form dialog（须跳转数据详情页或系统默认 form）；**禁止富文本查看态用文本插值**（须 `v-html` + `editor-content-view`，禁止 `{{ form.xxx }}` 显示 HTML 源码）；**禁止上传组件 action 再拼 `__HC_BASE_API__`**（须相对路径 `/lowCode/file/upload/${t}`）；**禁止臆造页面链接/跳转路径**（须来自元数据或 `sys_lc_page_registry.route_path`；本模块表单/列表无自定义页时须用系统 `default_form`/`default_list` 兜底，不得猜其它路径）；**禁止臆造 SQL/表单/列表字段名**（须 ⊆ 白名单；审计未通过禁止落盘）；**禁止跳过 G4 custom_sql 干跑**（禁止未 EXPLAIN/`LIMIT 0` 就宣告完成；禁止用执行整段落库 INSERT 代替干跑）；**禁止无查询范围的全表查询**（个人数据缺当前用户、主体数据缺主体 ID、子模块列表未走 `sys_lc_data_relation` 关联过滤）；**禁止把「先写后查 / 定时更新」只做成查询接口**（缺写入或更新接口、缺前端定时器与停止条件）。
