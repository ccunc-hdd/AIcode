---
name: lowcode-static-to-dynamic
description: CLI 在线「静态转动态」：对已存在 Vue 页面做增量改造。G0 优先 task-prompt「需求理解拆分」（空则回退需求分析）；禁止 pageList.md。Mock→数据服务/已有接口；平台代落库。G1→G0→G2→G3→G4→G5。本地 AI IDE 请用 vue-static-to-dynamic。细则见 SKILL-reference.md 与 vue-one-click-write-online/SKILL-reference.md。
---

# CLI 在线静态转动态（core / 快速模式）

本文件是 **CLI Agent** 执行入口。**启动后须与 `task-prompt.md`、`metadata-injected.md` 一并 Read**（二者同为权威来源，禁止只读其一）。

**共用**在线约定见 [vue-one-click-write-online/SKILL-reference.md](../vue-one-click-write-online/SKILL-reference.md)；静态转动态专有细则已按章节拆到 `reference/`，导航见 [SKILL-reference.md](SKILL-reference.md)（索引，约 60 行）。**只 Read 当前需要的那一个分节文件**，禁止通读。

**与其它变体差异**：

| 变体 | 路径 | 适用 |
|---|---|---|
| **本 skill（CLI 在线）** | `.agent/skills/lowcode-static-to-dynamic/` | 平台落库 + vue_source 回灌 |
| **本地 AI IDE** | [../vue-static-to-dynamic/SKILL.md](../vue-static-to-dynamic/SKILL.md) | Cursor/Trae：自落库 + 清缓存 + 浏览器验证 |
| **OpenClaw** | `.claude/skills/lowcode-static-to-dynamic/SKILL.md` | 输出目录隔离 + 自落库 |

**与 CLI 一键编写（`vue-one-click-write-online`）的边界（禁止混淆）**：

| 维度 | CLI 一键编写 | CLI 静态转动态（本 skill） |
|---|---|---|
| 前提 | 可无 vue_source，按需求**全量重写** | **必须**已有库中 `vue_source`（静态源码） |
| 改动范围 | 从零写整页 | **最小改动**，只替换 Mock→动态 |
| 源码输入 | 无（禁止读旧 vue_source） | **仅** `sys_lc_page_source.vue_source`；**仓库无本页 .vue 文件** |
| 工作区文件 | 任务内新建并落盘 | 平台将 vue_source **种子写入** metadata `vue_path`，改完后覆盖写回 |
| 典型上游 | 无（或覆盖旧页） | 代码编辑器保存的静态 vue_source |

## vue_source 与 vue_path（必读）

> **[CRITICAL]** CLI 静态转动态**只提供库中 `vue_source` 文本**，Git 仓库里**不存在**该页面的 `.vue` 文件。
>
> - **输入**：`sys_lc_page_source.vue_source`（平台注入 + 写入工作区）
> - **编辑落盘**：metadata 中的 `vue_path`（如 `huidiandian-ui/src/views/pc/dynamic/<folder>/<page_code>.vue`）
> - **禁止**在 `huidiandian-ui/` 下 find/grep 寻找「已有页面文件」；**禁止**参考仓库中其它 `.vue`
> - `vue_path` 无文件 → **立即 `[STOP]`**（说明 vue_source 未种子成功）

## 需求理解拆分（G0 — 最高优先级）

> **[CRITICAL]** 静态转动态**不是**通读 vue_source 猜需求，**必须优先**从平台注入的需求文本理解各区块数据点与链接。

**需求来源优先级（固定，禁止跳级）**：

| 优先级 | 来源 | 说明 |
|---|---|---|
| 1 | task-prompt `【需求理解拆分】` | task-prompt 含 `【G0 需求来源】…需求理解拆分` 时，**以此段落为唯一功能权威** |
| 2 | task-prompt `【需求分析】` | 仅当需求理解拆分为空、平台已标注「已回退」时使用 |
| 3 | 预置 `vue_source` | 仅当 task-prompt **未提供**任何需求说明时，从 metadata `vue_path`（vue_source 种子文件）反推 Mock 数据点 |
| — | `metadata-injected.md` | **字段/路由/环境/已有 data_services** 权威；文末「字段白名单快照」来自需求理解拆分中的「相关数据表」 |
| ✗ | `pageList.md` | **绝对禁止**读取或依赖 |

**G0 通过条件**（进入 G2 前必须自检）：

1. 已 Read task-prompt，确认当前走的是「需求理解拆分」还是「需求分析」回退
2. 已从需求正文提取：**页面用途** + 各 `===区块开始===` … `===区块结束===` 内的 **显示内容 / 相关数据表 / 查询范围 / 页面链接说明 / 业务规则**
3. 已 Read `metadata-injected.md`，字段白名单与 `page_id`/`page_category`/`routes`/`form_nav` 就绪
4. **禁止**用 `pageDescription`、其它页面、或 vue_source 中的注释**覆盖**需求理解拆分已写明的内容

**按区块改造（CRITICAL）**：`[[STAGE:2/6]]` 方案扫描须输出「区块序号 → Mock 数据点 → 查询范围（过滤维+入参）→ 业务规则动作（只读/写入/定时更新）→ 接口/数据服务方案」对照表，**逐块**对齐需求理解拆分，不得漏块或合并区块。**任一行「查询范围」或「业务规则动作」留空 → 禁止进入 G3 写 SQL**，先回 G0 补齐。

## 快速模式（默认，不可关闭）

- **禁止**生成 `lowCodeComponents/<page_code>_components_plan.md`
- **禁止**新建页「样式优化重写」
- **禁止**在 SQL 中写 `UPDATE ... vue_source`；只写 `.vue`，由 Java 后处理入库
- **禁止**自行执行 `INSERT`/`UPDATE`/`DELETE` 写入 `sys_lc_data_service` / `sys_lc_page_source`
- G4：`custom_sql` 须 `EXPLAIN`/`LIMIT 0` 干跑；**禁止**执行整段落库 INSERT
- **分类树 JOIN（CRITICAL）**：`ON cat.id = t.field AND cat.category_type = '表名_字段名'`
- **字典脏数据**：展示用 `COALESCE(cat.node_name, t.field)` 回退
- **查询范围（CRITICAL，覆盖所有列表/明细查询）**：任何查询类 SQL **禁止**只有 `del_flag='0'` 的无限定全表；必须按需求「查询范围」落成 `WHERE` 条件 + `req_params_json` 入参。三种情形：①**个人数据**（笔记、记录、分配、进度）→ 必带当前用户；②**单业务主体数据**（某课程的讨论/章节）→ 必带主体 ID（路由参数）；③**主模块详情页子模块列表** → 必须经 `sys_lc_data_relation` 按当前主模块 `:mainId` 关联过滤后再 JOIN 子表（先核对元数据 `field_name`/`main_table`/`relate_table`，细则见 `reference/02-overview.md` §1.1 与 `reference/03-metadata-tables.md` §2.1.1）。仅字典/公告等需求明写「无（全量）」的才可不带过滤维。追问「XX列表数据不对/加载失败」时优先修该 SQL，禁止无关全面重构
- **业务规则必须落到接口+前端（CRITICAL）**：需求「业务规则」含「没有则写入 / 先写入后查询 / 每隔 N 秒 / 更新进度 / 超过则按上限」时，**必须**同时产出：数据处理类数据服务（INSERT/UPDATE）+ 前端触发代码（写入时机 / `setInterval` / 达上限停止）。只做查询接口 = 未完成，**禁止**进入 G5。模板见 `reference/10-frontend.md` §9.8
- G5：`curl` + `X-App-Id`；新数据服务以 G4 干跑为准
- **编写阶段零查库**；G3 字段审计对照 metadata 白名单；G4 失败或平台回灌失败才补查

## 增量改造（静态转动态默认）

- **前置硬门槛**：库中须已有 `vue_source`（含 `<template>`）；平台种子写入 `vue_path` 后方可编辑
- **输入仅有 vue_source**：仓库无本页 `.vue`；须 Read metadata `vue_path` 后在原骨架上改 Mock→动态
- **禁止**在仓库 find 其它页面；**禁止**从零重写
- 需求区块「页面链接说明」已给路由 → **直接** `router.push`（加子应用前缀）；「相关数据表：无」→ 纯前端或已有接口
- **禁止**读 `pageList.md`

## 门禁 G1 → G0 → G2 → G3 → G4 → G5

| 门禁 | 动作 | 阻断 |
|---|---|---|
| **G1** 首步 | task-prompt 切换目标库/`app_key`；**禁止**列 `sys_app` | 未切库禁止后续 |
| **G0** | **优先 Read `【需求理解拆分】`**（见上节）；空则 `【需求分析】`；再空则 vue_source；**禁止 pageList.md** | 未确认需求来源禁止写代码 |
| **G2** | 白名单来自 metadata；**编写阶段禁止 mysql**；链接优先需求「页面链接说明」→ metadata `routes`/`form_nav` | 编写阶段查库 → **[STOP]** |
| **G3** | 已有接口优先；按 `data_services` 摘要判定够用则只复用 code；不够才写 SQL；字段审计；`type='2'`、真实 `page_id`、完整 `req_params_json` | 禁止重写已有系统接口；禁止查库读 custom_sql；够用禁止再改该 code |
| **G4** | 先 `dataServiceSql` 干跑，再改 `.vue` 落盘 | 干跑失败禁止完成 |
| **G5** | curl 验已有接口/路由 | 404 须修复 |

进度：`[[STAGE:2/6]]` 按区块扫描 → `[[STAGE:3/6]]` SQL → `[[STAGE:4/6]]` Vue → `[[STAGE:5/6]]` 自检。

## 落盘路径

- **编辑**：metadata `vue_path`（由 vue_source 种子生成，非仓库既有文件）
- **输出**：覆盖写回同一 `vue_path`；平台收尾从该文件回灌 `vue_source`
- SQL：`dataServiceSql/<page_code>.sql`（幂等 INSERT + UPDATE，无 vue_source UPDATE）

## Import 约束（联邦编译）

**允许**：`vue`、`vue-router`、`echarts`、`@antv/x6`、`element-plus`、`@element-plus/icons-vue`、`@/utils/request`  
**禁止**：`@/api/*`、`@/store/*`、`@/components/*`、`lc-*`

落盘前：`from '@/api/`、`from '@/store/` 必须为 0。**Script 跨行字符串**须用反引号或 `\n`。

## 可视化操作页面（AntV X6）

需求含「拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图」时，用 **AntV X6** 在页面内建图（静态页源码里若已有交互式画布，改造后必须仍可编辑并保存）。本项目已引入 `@antv/x6@^3.1.8`，宿主应用已挂载 `window.X6`，产物可直接 `import`，编译服务会把该 import 替换为宿主实例（不重复打包）。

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

1. metadata + `../vue-one-click-write-online/reference/01-hard-constraints.md` **已有接口清单**
2. **需求理解拆分**「页面链接说明」/ 元数据 `routes` → 按给定 url 调用
3. 元数据 `data_services` 摘要判定**够用** → 只调已有 `code`（禁止再写/改该点 SQL）
4. 跨表统计/复杂 JOIN/摘要判定不够 → `POST /api/lc/data-service/${code}`（新建或同 code 覆盖）

**已有数据服务够用判定**：对照 `tables`/`params`/`uses_relation_middle_table`/`sql_preview`；主模块详情页子模块列表必须 `uses_relation_middle_table=yes`。禁止查库读 `custom_sql` 正文。

**高频**：消息 `GET /system/message/inbox`（只读，禁写数据服务）；待办 `GET /flow/execute/toDoPage`（只读）。

## 字段与控件

- 字段名 ⊆ metadata 白名单（含需求快照）；G4 Unknown column 后才补查
- **富文本查看态（CRITICAL）**：`component_type=editor`，或需求/注释含「富文本」、静态页已用 `<Editor>` / 存 HTML 的字段，查看/只读态**必须**改为 `<div v-html="…" class="editor-content-view"></div>`；**禁止**保留或写成 `{{ form.xxx }}`（会露出 `<p>`/`<br>` 标签）。编辑态用全局 `<Editor>`（禁止 `import '@/components/*'`）。细则对齐 vue-one-click-write-online reference 控件表 `editor` 行与 `pc-element.js`
- **自动编写（CRITICAL）**：白名单行/字段快照带 `[自动编写(prompt-id=…,column-id=…)]` 标记的 `editor` / `input-relate` 字段，编辑态须在对应控件**前**放置全局组件 `<AutoWrite>`（禁止 `import '@/components/*'`）：editor 用 `mode="editor"`；input-relate 用 `mode="relate"` 并加 `table-name`（主表物理名）、`column-name`。`prompt-id`、`column-id` 必须写成静态字符串属性（雪花ID超出 JS 安全整数范围，禁止数字字面量/数字绑定），`:module-id="modelId"`、`:data-id="currentId"`（新增态为空时按钮自动隐藏）。模板见 `../vue-one-click-write-online/reference/09-form-components.md`
- **上传 action（CRITICAL）**：`image-upload` / `file-upload` / `audio` / `video` 的 `:action` **只传** `/lowCode/file/upload/${tableName}`（可用 `getUploadAction`）；组件内部已拼 `VITE_APP_BASE_API`。**禁止** `${window.__HC_BASE_API__||''}/lowCode/file/upload/...` 等双重前缀。若预置 vue_source 已错误拼接，改造时必须改掉
- **链接**：需求「页面链接说明」> metadata `routes`/`form_nav` > 系统 default_form/list；**禁止臆造**
- 子应用前缀：沿用预置 vue_source 的 `getRoutePath` 写法

## 消息 / 待办（只读）

- 需求区块含消息/待办 → inbox / toDoPage，**禁止** sys_message 数据服务或写接口

## 静态转动态核心步骤

1. G0：Read task-prompt **需求理解拆分**（或回退需求分析）+ metadata
2. `[[STAGE:2/6]]`：逐 `===区块===` 列出 Mock → 方案（需求「相关数据表」「页面链接说明」为准）
3. G3 审计 → SQL → G4 干跑 → 改 `.vue`（保留 template）
4. 平台落库；回灌失败按错误最小修复

九阶段细则见 [reference/16-nine-stages.md](reference/16-nine-stages.md)。

## 数据服务 SQL（仅需要时）

幂等按 `code`；`id` 写 18-19 位数字占位（可直接用 `page_id`），**落库前平台统一覆盖为服务端雪花 id**，禁止查库避让已占用/软删 id；`del_flag='0'` 仅当白名单含该列。G4 干跑细则见 `../vue-one-click-write-online/reference/02-dataservice-insert.md` §6.2。

## ⚡ 执行效率

1. 编写阶段零查库；允许：G4 干跑、失败补查、回灌修复
2. **G0 完成后立即按区块写方案**，禁止先通读 vue_source 猜需求
3. 先 SQL 后 Vue；G5 精简

## 反模式

禁止跳过/不 Read **需求理解拆分**；禁止 pageList.md；禁止用 vue_source 覆盖需求正文；禁止参考其它 Vue；禁止探路查库；禁止 Agent 自落库；禁止 inbox 写数据服务；禁止臆造链接/字段；禁止跳过 G4；**禁止富文本查看态用 `{{ }}` 文本插值**（须 `v-html`）；**禁止上传 action 再拼 `__HC_BASE_API__`**；**禁止无查询范围的全表查询**（个人数据缺当前用户、主体数据缺主体 ID、子模块列表未走 `sys_lc_data_relation`）；**禁止把「先写后查 / 定时更新」只做成查询接口**（缺写入或更新接口、缺前端定时器与停止条件）。
