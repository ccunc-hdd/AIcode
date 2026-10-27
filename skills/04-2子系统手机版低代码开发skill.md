# 子系统手机版低代码开发工作步骤与规范 · SKILL

> **一句话**：本 SKILL 规定「**子系统手机版低代码开发**」这一步怎么做——
> 在 **PC 版已经开发完成**（《子系统PC版低代码开发skill.md》的六阶段全绿）的前提下，把**同一套配置的手机端那一端**产出来：
> **① 手机版页面记录就绪 → ② 原型落到 `vue_source`（删帧 + 换缝）→ ③ 移动端适配与调试 → ④ 手机版菜单与权限 → ⑤ 编译发布与版本回滚 → ⑥ 自检与移交**。
>
> **两端的关系只有一句话**：**手机版不是另一个文件，是同一 `page_code` 的另一条 `sys_lc_page_source` 记录**（`terminal_type='mobile'`），它复用 PC 版的字段、字段属性、数据服务与菜单，只把**页面形态**换成手机端。
>
> **前置依赖**：① 表单与字段组件、② 零代码成果就绪、③ 在线页面、④ 数据服务、⑤ 菜单与权限，**五项全部已在 04-1 做完**。本 SKILL **不重建**这五项中的任何一项。
>
> **本 SKILL 只做手机版**。只需要 PC 版的项目，做完 `04-1` 即可停下——两个步骤**分开交付**。
>
> **适用对象**：用本平台开发一个子系统（零代码 + 低代码）的开发人员、编写资产的 AI（本机编码 AI 与平台内 AI 员工）。

> ## ★ 数据库铁律：**只连「当前工作区绑定的那一个库」**（一句话版，细则在 04-1）
>
> 本 SKILL 的开发动作要连数据库（读元数据、核对页面记录、必要时写回 `vue_source`），但**只能连当前工作区绑定的那一个应用库 `db_{appKey}`**：
> 不得连同一台 MySQL 上其它应用的库，不得连平台自身的 `base-ry`，不得 `SHOW DATABASES`。
>
> **完整规则、三处交叉核对「绑定库」的方法、以及为什么这条不可例外，全部见《子系统PC版低代码开发skill.md》§1.3.1**——本 SKILL **不再重述**，且**不与之矛盾**。
> 一句话记法：**有平台接口的动作优先走接口；没有接口、或要批量扫描 / 干跑时，直连绑定库执行 SQL 是允许且正当的。**

---

## 目录

| 章节 | 内容 |
|---|---|
| 一 | 本 SKILL 的定位与上下游（含**与 04-1 的分工表**、只开发不打包的边界） |
| 二 | 术语与手机版的核心口径（**同一 `page_code` 的另一条记录**、终端判定链路、写作黑名单） |
| 三 | 六阶段总览与阶段门禁（含 **§3.2 平台真实操作入口与操作顺序**） |
| 四 | 输入物：从 04-1 成果与 03-2 原型里取什么 |
| 五 | 阶段一 手机版页面记录就绪（生成页面的手机版 / 在线页面的手机版） |
| 六 | 阶段二 **原型落到 `vue_source`**（★ 本 SKILL 的核心工序：删帧 + 换缝 + 落库） |
| 七 | 阶段三 移动端适配与调试（含"当前平台有什么/没什么"） |
| 八 | 阶段四 **手机版菜单与权限**（★ 与上一代平台口径完全不同的一节） |
| 九 | 阶段五 编译发布与版本回滚 |
| 十 | 阶段六 开发完成自检与移交 |
| 十一 | 常见错误与排查 |
| 附录 A | 一页纸检查表 |
| 附录 B | 接口与表速查（手机版） |
| 附录 C | 与 04-1 的对应关系 |
| 附录 D | 当前平台**不存在**的入口（写作黑名单） |
| 附录 E | 本次核验记录、**对《03-2》§16.4 五条修订要点的落实**、**未能核验项** |

---

## 一、本 SKILL 的定位与上下游

### 1.1 在六步作业中的位置

| 阶段 | 规范文档 | 产出物 | 与本 SKILL 的关系 |
|---|---|---|---|
| ① 系统需求分析 | `01系统需求分析skill.md` | 《系统需求分析说明书》+ 四张表 | 间接输入 |
| ② 系统详细设计 | `02系统详细设计skill.md` | 七份设计文件（**§6.7 终端适配**给出手机版口径） | 手机版形态设计的口径来源 |
| ③-1 电脑版原型 | `03-1PC版系统原型开发skill.md` | PC 版 `pages/*.vue` + `subpages/*.vue` | 手机版原型的结构基线 |
| ③-2 手机版原型 | `03-2手机版系统原型开发skill.md` | **`03-前端页面代码/mobile/pages|subpages/{pageCode}.vue`**（每页自带手机版主框架 + Mock + 四个缝 + 三处 `LC_FRAME` 标记） | **本 SKILL 的直接输入** |
| ④-1 子系统 PC 版低代码开发 | `04-1子系统PC版低代码开发skill.md` | 平台资产：模型 / 字段 / 生成页面 / 在线页面（`terminal_type='pc'`）/ 数据服务 / 菜单 / 权限 | **本 SKILL 的前置产物**：手机版全部复用 |
| **④-2 子系统手机版低代码开发** | **本 SKILL** | **同一套资产的手机端那一端**：`terminal_type='mobile'` 的页面记录（生成页面 + 在线页面）、手机版路由、手机版观感 | **本 SKILL 的范围** |
| ⑤ 子系统功能测试 | `05子系统功能测试skill.md` | 测试报告 | 按手机版原型逐页比对观感与交互 |

### 1.2 与 PC 版（04-1）的分工：★ 哪些直接沿用、哪些手机版另定

**这张表是本 SKILL 的省读表**：左列的事**一律去 04-1 做，本文件不重复维护第二套**；只有右列才写在本文件里。

| 主题 | 04-1（PC 版） | 本 SKILL（手机版） |
|---|---|---|
| 数据库铁律 | **04-1 §1.3.1**（完整规则） | **同一份规则**，本文件只在文首给一句话 + 指路，**不重述** |
| 子系统 / 模型 / 字段 / 字段属性 | 04-1 §五、附录 C | **完全相同**，不重建；`sys_lc_model_column` 的列就是两端共用的配置 |
| 「生成默认页面」的真实机制（前端 SFC 生成器、非 REST） | **04-1 §6.4** | **同一机制**，手机版只是把「终端类型」勾成 `mobile`（§5.1） |
| 在线页面的技术形态（Vue SFC、import 白名单、无沙箱、无 `lc.*`） | **04-1 §7.1、§7.5** | **同一纪律**，但手机版组件库是 **Vant 4**（`van-*`），不是 Element Plus。手机端技术口径见《03-2》§3 |
| 数据服务（在线数据接口） | 04-1 §八、附录 E | **两端共用同一套 `sys_lc_data_service`、同一套字段名与 `code`**，手机版**不新建接口** |
| 页面发布 / 版本 / 回滚端点 | **04-1 §7.3、§10.3** | **同一套端点**，手机版只是 `terminalType='mobile'`（§九） |
| 菜单的生成机制（发布链路自动建菜单） | **04-1 §9.1** | ⚠️ **手机版不同**：`autoCreateMenu` **只对 PC 页面生效**，手机版页面**不生成菜单**（§8.1） |
| 权限码规则（`lowcode:page:{modelId}:{pageCode}`） | **04-1 §9.2** | **相同**；手机版不另建权限点 |
| 移动端适配口径（单列 / 卡片列表 / 树抽屉 / 九宫格 / 触控 ≥44px） | ❌ 不适用 | **本 SKILL 独有**，口径来自《02》§6.7 与《03-2》§7、§12（§7.1） |
| 原型主框架（帧·资源段 + 帧·界面段）的处理 | PC 版删 `.lcf` 三处 | **手机版删 `.lcm` 三处**，标记名逐字相同、位置不同（§6.2） |
| 手机版专用基础样式表 | ❌ 不共用 | **《03-2》附录 H《手机版原型基础样式表》**（`:deep(.van-*)`），**不得抄电脑版附录 H** |
| 手机屏走查（两档窄屏） | ❌ 不适用 | **本 SKILL 独有**（§7.2） |

> **写作纪律**：本 SKILL 里凡是"与 04-1 相同"的地方，只写**指路**（`见 04-1 §x.y`），不复制正文。
> 判据：**同一件事若在 04-1 已经写清，本文件再抄一遍就是维护负债。**

### 1.3 "只开发不打包"的边界

与 04-1 完全一致：**不做打包、申请上架、审核、下架、升级、卸载**，也不导出套件包。打包按 `docs/子系统套件开发工作步骤和规范说明SKILL.md` §四执行。

**本 SKILL 允许做的动作**

- 生成 / 派生 `terminal_type='mobile'` 的页面记录；
- 写、改手机版页面的 `vue_source`；
- 编译发布手机版页面、查版本、回滚；
- 处理手机端导航相关配置（`sys_menu.is_mobile`）；
- **直连绑定库 `db_{appKey}`**：核对页面记录、必要时 `UPDATE sys_lc_page_source.vue_source`（§1.3.1 允许；改前必须备份原文）。

**本 SKILL 明确不做**

| 不做 | 原因 / 去哪里做 |
|---|---|
| 建 / 改模型、字段、字段属性、数据服务 | 04-1 的范围；手机版两端共用，**改这里等于同时改两端** |
| 建 / 改 PC 版页面 | 04-1 的范围 |
| 改平台引擎源码、写后端 Java | 本方案要求纯低代码开发 |
| 连绑定库以外的任何库 | 见 04-1 §1.3.1 |
| 套件打包 / 上架 / 分发 | 套件 SKILL §四 |

### 1.4 什么时候加载本 SKILL

任务出现下列任一意图时加载：

- 生成 / 派生手机版页面，写或改手机版页面代码；
- 把《03-2》的手机版原型落到平台（删帧、换缝、落库、发布）；
- 手机版页面的移动端适配、手机屏走查、观感比对；
- 手机端菜单与路由的配置与排查。

> **不加载本 SKILL 的情形**：
> 任务要建模型 / 字段 / 集中配置 / 数据服务 / PC 页面 → 加载 `04-1`；
> 任务还在"画手机版原型、写 `.vue` 文件、留缝" → 加载 `03-2`；
> 任务要写需求或详细设计 → 加载 `01` / `02`。

### 1.5 与其它文档 / 技能的关系

| 文档 / 资产 | 职责 | 与本 SKILL 的边界 |
|---|---|---|
| **本 SKILL** | 手机版落地阶段：记录怎么建、原型怎么落库、菜单怎么走、怎么发布与自检 | — |
| **`04-1子系统PC版低代码开发skill.md`** | PC 版开发；**本 SKILL 的结构基线** | 凡与 PC 版相同的规则**一律指向它**（§1.2） |
| **`03-2手机版系统原型开发skill.md`** | 手机版原型；**本 SKILL 的直接上游** | 消费它的 `mobile/*.vue`、四个缝、帧标记、附录 H 样式表；**其 §16.4 是写本 SKILL 的修订清单**（落实见附录 E.2） |
| `02系统详细设计skill.md` | **§6.7 终端适配**是手机版形态设计的权威口径 | 不重新设计页面 |
| `智能低开发平台页面生成引擎使用说明.md` | 生成引擎的真实口径（终端类型多选、编码规则、生成/发布顺序） | 平台侧权威，与本文冲突时**以平台实现为准** |
| `智能低开发平台页面设计引擎使用说明.md` | 工作台六个步骤、终端差异、"复制页面到另一终端" | 同上；其 §2.4 与常见问题表**已把 `{template_detail_page}` 列为已知残留**（§6.3） |
| `手机版前端技术栈参考文件.txt`（＝`ai_prompt` id **115**《自动编写页面手机版》提示词模板） | 手机版依赖清单、Vant 调用规范、五条编译红线 | 与仓库冲突时**以仓库为准**；**它的四(3)2) 要求的 `{template_detail_page}` 是坏占位符，本 SKILL 禁用**（§6.3） |
| `附录B-接口映射-当前平台.md` | 端点与表映射 | 已核验：`/page/design/*` 14 个端点整块不存在、数据服务无发布概念 |
| 平台自带低代码技能（`.agent/skills/`） | 代码编写与落库 | ⚠️ **两个本机技能当前不支持手机版路径**，见 §6.5 |

> **入口写法**：本文所有入口一律写成 `/app/{appKey}/...` 模板。文中实机例子 `http://localhost:81/app/fs5s5c/...` 是**示例应用与示例端口**，随部署而变，照抄到别的环境打不开。

---

## 二、术语与手机版的核心口径

### 2.1 一句话：手机版是同一 `page_code` 的另一条记录

| 项 | 手机版口径 | 上一代平台（**已作废**） |
|---|---|---|
| 页面记录 | `sys_lc_page_source` 里 **`terminal_type='mobile'` 的独立一行**，`page_code` 与 PC 版**完全相同** | 页面编码加 `.h5` 后缀 |
| 唯一键 | **`(page_code, terminal_type, model_id)`** | —— |
| 两端关系 | **由 `terminal_type` 区分即构成关联**，不需要额外关联字段 | `linkPageId` 双向关联 |
| 页面类型 `page_type` | `list` / `form` / `workbench` / `dynamic`，**与 PC 版同一个值** | 页面类型 `MOBILE` |
| 落盘路径 | `huidiandian-ui/src/views/mobile/dynamic/{模型表名或 page_category}/{page_code}.vue` | —— |
| 运行路由 | `/mobile/dynamic/{模型表名或 page_category}/{pageCode}`（`sys_lc_page_registry.route_path`） | —— |
| 产品态地址 | `/app/{appKey}` + `route_path` | —— |

> **平台仓库根（本机固定）：`D:\idea_pro\newhdd\`**——本文所有 `huidiandian-ui/…` 的相对路径都相对它解析：手机版页面落 `D:\idea_pro\newhdd\huidiandian-ui\src\views\mobile\dynamic\{模型表名或 page_category}\{page_code}.vue`。工作区（`<工作区根>/<appKey>`，如 `E:\AI\deepseek\AI开发\fs5s5c`）里**没有** `huidiandian-ui/`，不要在它下面另建一份。

**活库佐证（`db_fs5s5c`，本次核验）**：`page_code='kcxxgzt_8344_0'` 在 `sys_lc_page_source` 里恰好**两行**——

| id | terminal_type | 代码长度 | page_type | model_id | page_category | status | version |
|---|---|---|---|---|---|---|---|
| `362279392887574528` | **mobile** | 62,130 | `dynamic` | 362251738587205632 | 362251737995808768 | 0 | 1 |
| `362259429137190912` | `pc` | 76,475 | `dynamic` | 362251738587205632 | 362251737995808768 | 0 | 1 |

两行的 `page_code` / `model_id` / `page_category` / `page_type` / `status` / `version` 全部相同，**只有 `id`、`terminal_type` 与代码内容不同**。唯一键与建表脚本 `sql/init.sql` 的 `(page_code, terminal_type, model_id)` 一致（活库 DDL 里该唯一约束被重复定义了两个索引名 `idx_page_unique_key` / `idx_code_terminal_model`，属建表脚本冗余，**不影响语义**，不要去"修"）。

> **硬约束 · 原因**：
> **写手机版 `vue_source` 时，`id` 必须是 `terminal_type='mobile'` 的那一行。**
> 两行的 `page_code` 一模一样，**工作台地址只差最后一段 id**；写错 id 就是把手机版代码写进 PC 版页面，而且**平台不会报错**，只会在打开 PC 页面时发现样式全乱。
> 动手前先记下两个 id，改完后用 `GET /api/lowcode/page/source/{id}?lite=false` **回查一次 `terminalType` 与 `vueSource`**。

### 2.2 终端判定链路：平台怎么决定"这个 URL 返回手机版"

**结论：不是 URL 自己决定的，是"设备判定 + 守卫改写 + 外层外壳选择"三段链路决定的。**（《03-2》§4.4 已逐行核验；本轮修订**未重跑**，沿用该结论。）

| 环节 | 位置 | 行为 |
|---|---|---|
| ① 设备判定 | `huidiandian-ui/src/utils/device.js:4-10` | `isMobile()` = UA 命中或 **`window.innerWidth < 992`** |
| ② 设备状态 | `store/modules/app.js:17` | `device: isMobile() ? 'mobile' : 'desktop'`；**在 store 初始化时定一次** |
| ③ 路径改写 | `router/guards/dynamicPageGuard.js:32-38` | `isMobile()` 为真且路径含 `/dynamic/` 但不含 `/mobile/dynamic/` 时，**自动改写成 `/mobile/dynamic/` 并 `replace` 跳转** |
| ④ 外壳选择 | `dynamicPageGuard.js:101` | 外层 = `isMobileDevice ? MobileLayout : Layout`（门户端另有 `views/mobile/portal.vue`） |
| ⑤ 页面来源 | `dynamicPageGuard.js:15-16 / 71-91` | 本地文件优先（`import.meta.glob('../../views/mobile/dynamic/**/*.vue')`），否则查注册表拿远程产物 |
| ⑥ 平台外壳隐藏 | `layout/MobileLayout.vue:81-88` | `route.query.noLayout === '1'` **或**页面在 iframe 内 → 隐藏底部 `van-tabbar` |

**对本 SKILL 的三条直接后果**

1. **手机用户点电脑版菜单也能进手机版页面**——因为第 ③ 步会改写路径。这正是"两端共用一套菜单"的实现方式（§8.2），**不存在"把菜单指向手机版路由"这个动作**。
2. **桌面浏览器打开同一路由会套 PC 的 `Layout`**——这是**预期行为**，不是 bug；验收手机版必须开设备模拟（§7.2）。
3. **`?noLayout=1` 只用于原型预览**；产品态不带它，底部导航由平台 `MobileLayout` 提供。

### 2.3 命名与路径

| 对象 | 规则 | 示例 |
|---|---|---|
| 手机版页面 `page_code` | **与 PC 版完全相同**（生成页固定 `list` / `form` / `workbench`；在线页面沿用其编码） | `kcxxgzt_8344_0` |
| 手机版页面 `page_name` | 建议在 PC 版名称后加「（手机版）」便于在页面清单里区分（**平台派生时不会自动加**，需手工改） | `课程信息工作台（手机版）` |
| 落地文件 | `huidiandian-ui/src/views/mobile/dynamic/{模型表名}/{page_code}.vue` | `.../mobile/dynamic/lc_kcxx/kcxxgzt_8344_0.vue` |
| `route_path` | `/mobile/dynamic/{模型表名或 page_category}/{pageCode}` | `/mobile/dynamic/lc_kcxx/kcxxgzt_8344_0` |
| 页面 title（页内 SEO） | `页面名称手机版_模块名称_子系统名称_系统名称` | `课程信息工作台手机版_课程信息_课程资源管理子系统_企业内部学习系统` |
| 编译产物 | `module_path` 比 PC 版**多一个 `mobile/` 段** | `/modules/fs5s5c/mobile/lc_kcxx/kcxxgzt_8344_0/v1.0.1/362280581758849024/remoteEntry.js` |

> **`route_path` 不要臆造**：只能来自 `sys_lc_page_registry.route_path`，或由 `GET /api/lowcode/page/customDetailPage?tableName=&terminalType=mobile` 推导。

### 2.4 写作黑名单：上一代平台的手机版写法（**一个都不许出现**）

```text
页面编码后缀：{pageCode}.h5   {pageCode}.h5.html
页面类型：MOBILE
关联字段：linkPageId
端点：POST /page/design/**（14 个）、POST /page/design/mobile、GET /page/design/versions、
      POST /page/design/rollback、POST /formPage/**、GET /formPage/syncMobileMenu、
      POST /formPage/regenerate、GET /formPage/compile、POST /lc/api/publish/**
运行时：lc.*（lc.call / lc.param / lc.page / lc.message / lc.chart / lc.calendar / lc.gantt / lc.flow / lc.map / lc.icon）
      「同一个沙箱」、lc-sandbox.js、单页 20 万字符上限
资产：lite-admin/lite-admin-front/**、src/views/dynamic/form-page-list-h5.vue、
      form-page-form-modal-h5.vue、public/lc-libs/**（ECharts 5.4.3 / FullCalendar 6.1.15 本地副本）、
      tools/init-sandbox-libs.mjs、LcPageMobileMenuService、LowCodeCodeRuntime.vue
概念：「手机版开关」、「手机版菜单同步」、「发布时自动把菜单指向手机版路由」
```

**核验结论**：上述名字在**当前平台源码与活库中均不存在**（本轮在仓库全量检索，命中全部落在旧版技能文档里，`huidiandian-ui` / `huidiandian-*` Java 模块内**零命中**）。

---

## 三、六阶段总览与阶段门禁

```
04-1 已完成：模型 + 字段 + 生成页面(pc) + 在线页面(pc) + 数据服务 + 菜单 + 权限
03-2 已完成：prototype/{appKey}/03-前端页面代码/mobile/pages|subpages/{pageCode}.vue
        │
① 手机版页面记录就绪 ────────────────► sys_lc_page_source（terminal_type='mobile'）
   · 生成页面：动态页面管理 →「生成默认页面」→ 终端类型勾「移动端」
   · 在线页面：PC 页面工作台 → 右上角「移动端」→ 派生记录
        │  门禁：每个需要手机版的 PC 页面都有一条 mobile 记录；page_code 与 PC 版相同
        ▼
② 原型落到 vue_source ──────────────► sys_lc_page_source.vue_source（mobile 那一行）
   · 删帧·界面段（3 处 LC_FRAME）→ 换 3 个缝 → 落库 → 成功判据：回查逐字一致
        │  门禁：无 LC_FRAME 残留、无 {template_detail_page}、字段名与 PC 版逐字一致
        ▼
③ 移动端适配与调试 ─────────────────► 浏览器两档窄屏走查
   · 单列 / 题文·图文列表 / 树抽屉 / 九宫格 / 底部操作条 / 触控 ≥44px / 无左右滚动条
        │  门禁：两档窄屏逐页过；控制台无报错；无空按钮
        ▼
④ 手机版菜单与权限 ─────────────────► sys_menu（沿用 PC 菜单）+ 角色授权
   · 手机版页面不生成菜单；手机用户经设备改写链路进入（§8.2）
        │  门禁：手机模拟下点 PC 菜单能落到 mobile 路由；权限与数据范围生效
        ▼
⑤ 编译发布与版本回滚 ───────────────► sys_lc_page_version / sys_lc_page_registry
   · POST /api/lowcode/page/publish → 核对 module_path（含 mobile 段）与 route_path
        │  门禁：registry 里 mobile 行 route_path 正确；实机能打开
        ▼
⑥ 开发完成自检与移交 ───────────────► 工作总结 + 提醒用户做功能测试
        │  门禁：§10.1 逐页抽样验证全绿 + 与手机版原型并排比对通过
        ▼
[移交：本 SKILL 到此结束]
```

### 3.1 顺序硬约束

| # | 约束 | 强度 | 依据 |
|---|---|---|---|
| 1 | **先有 PC 版页面，再有手机版记录** | **平台强制** | 唯一键含 `model_id`；手机版表单一端没有独立业务含义 |
| 2 | **先有手机版记录（拿到 mobile 行 id），再写 `vue_source`** | **本 SKILL 级硬约束** | 两条记录 `page_code` 相同，**没有 id 就无法保证写对行**（§2.1） |
| 3 | **先删帧·界面段，再落库** | **本 SKILL 级硬约束** | `MobileLayout` 已渲染 `van-tabbar`，不删就是两条底栏（§6.2） |
| 4 | **先落库，再发布** | **平台强制** | 发布取的是 `sys_lc_page_source` 里的源码，不是本地文件 |
| 5 | **生成 ≠ 发布**：生成 / 派生只写 `vue_source`，运行页不更新 | **平台强制** | 《页面生成引擎使用说明》§3.2 提示原文："生成完成后页面尚未生效" |
| 6 | **测试版发布会跳过菜单同步与路由更新** | **平台强制** | `SysLcDynamicPageServiceImpl` 在 `isTest` 分支直接 `return`（§9.1） |
| 7 | **只连绑定库** | **04-1 §1.3.1 级硬约束** | 一工作区 ↔ 一应用 ↔ 一库 |

### 3.2 平台的真实操作入口与操作顺序（★ 照这条走）

| 阶段 | 平台入口（`{appKey}` 随部署变） | 页面上的按钮 → 它写入什么 |
|---|---|---|
| ① 生成页面的手机版 | 表单管理 → 模型管理 → 动态页面管理 `/app/{appKey}/lowCode/dynamicPage?modelId={模型ID}` | 「生成默认页面」→ 弹窗里**生成类型**勾 `form`/`list`、**终端类型**勾「**移动端（mobile）**」→ 按所选终端逐端生成，写入 `sys_lc_page_source`（`page_code` 固定 `list` / `form`） |
| ① 在线页面的手机版 | PC 页面工作台 `/app/{appKey}/ai/write/{pcPageId}` | 右上角「**移动端**」按钮 → 以当前页面为模板**新建 `terminal_type='mobile'` 的记录**（含已加载的 `vueSource`）→ 跳转到新记录的工作台 |
| ② 写手机版代码 | 手机版记录的工作台 `/app/{appKey}/ai/write/{mobilePageId}` → 步骤 3「代码编写」 | Monaco 编辑器粘贴 → **点「保存」**（**平台不自动保存**；AI 回填 ≠ 保存） |
| ② 手工新建页面 | 动态页面管理 → 「新增页面」 | 填页面编码 / 名称 / 分类 / 功能类型 / **终端类型 = 移动端** / Vue 源码 / 状态 |
| ② 源码编辑 | 动态页面管理 → 勾选 1 条 →「源码编辑」 | 弹窗 Monaco 直接改 `vue_source` |
| ⑤ 编译发布 | 动态页面管理 → 行内「编译」 / 工作台顶部「编译测试版」「正式编译发布」 | 弹出发布对话框（自动带出页面编码、建议版本号、绑定路由）→ 调 `POST /api/lowcode/page/publish` |
| ⑤ 历史版本 / 回退 | 动态页面管理 → 勾选 1 条 →「历史版本」/ 工作台「历史版本」 | 查看版本号、产物路径、发布时间 →「回退到此版本」 |
| ④ 手机端导航 | 系统设置 → 菜单管理 `/app/{appKey}/system/menu` | 编辑菜单项的「**手机端**」开关（`is_mobile`）；**这是唯一与手机端导航相关的配置项** |

> **两处操作说明与源码不一致，以运行中的页面为准**：
> ① 操作说明写 `/app/fs5s5c/lowcode/dynamicPage`（小写 `lowcode`），种子菜单里的 `path` 是 **`lowCode`**——以 `GET /system/menu/list` 查到的实际 `path` 为准；
> ② 工作台右上角按钮文案是「**移动端**」/「**电脑端**」（`views/pc/ai/write/index.vue:29-32`），不是操作说明里的「手机版」。

---

## 四、输入物

### 4.1 从哪取什么

| 输入 | 路径 | 取什么 | 自检 |
|---|---|---|---|
| **手机版原型页面** | `prototype/{appKey}/03-前端页面代码/mobile/pages|subpages/{pageCode}.vue` | 页面正文（区块 / 列表形态 / 指标卡 / 抽屉 / 底部操作条）+ 已留好的四个缝 | 每页 `DATA` / `NOTIFY` 齐；有二级页的加 `OPEN_SUBPAGE`；**恰好 3 处** `PROTO_ONLY_START: LC_FRAME` |
| **帧·资源段** | 同上，`FRAME_ASSETS_START` … `FRAME_ASSETS_END` | `vue` / `vue-router` / `vant` 的 import 行 | **落地保留**，一行 `'vue'`、一行 `'vue-router'` |
| **手机版基础样式表** | 《03-2》**附录 H** | `.lc-page :deep(.van-*)` 那段 CSS | 已在每页 `<style scoped>` 末尾；**不得抄电脑版附录 H** |
| **差异台账** | 《03-2》§9.1 | 该页相对电脑版收敛了什么、替代路径写在哪 | 收敛处页面里必须有替代路径说明，**不许功能静默消失** |
| **逐页详细设计** | `02-详细设计/页面详细设计/{pageCode}.md` | 布局 / 功能 / 数据服务 + **手机版差异**小节 | 无差异描述时，按《02》§6.7 + §7.1 通用规范适配并在交付说明里写明 |
| **页面清单与页面类型分配表** | `02-详细设计/页面清单与页面类型分配表.md` | 每页的 `page_code` / **终端** / 页面类型 / 是否生成菜单 / 入口来源 | 无"待定"；**手机版行的 `page_code` 必须与 PC 版一致** |
| **数据模型（表结构）** | `02-详细设计/数据模型（表结构）.md` | 字段物理名（**无 `f_` 前缀**） | 页面里 `v-model` / `prop` / Mock 键名逐字来自白名单 |
| **数据服务清单** | `02-详细设计/数据服务清单.md` | `code` / 参数 / 返回字段 | **两端共用**，手机版不新建 |
| **PC 版页面记录** | 活库 `sys_lc_page_source`（`terminal_type='pc'`） | `id` / `page_code` / `model_id` / `page_category` / `page_function_type` | 手机版记录的这五项与它**逐一对应** |
| **PC 版路由** | 活库 `sys_lc_page_registry`（`terminal_type='pc'`） | `route_path`（`/dynamic/...`） | 手机版路由 = `/mobile` + PC 路由 |

### 4.2 输入自检不通过时的处置

| 现象 | 处置 |
|---|---|
| 手机版原型缺缝 / 帧标记不足 3 处 | **回 `03-2` 补齐**，不要在落地时临时补 —— 缝是"零改写落地"的前提 |
| 详细设计里没有手机版差异 | 按通用规范适配，并在该页交付说明里写明"该页无手机版差异描述，按通用规范适配" |
| 手机版原型的字段名与数据模型对不上 | **回 `02` 核对**；字段名不一致 = 落地后取数必错，属返工根源 |
| PC 版页面还没发布 | **回 `04-1` 完成阶段五**；手机版依赖 PC 版的 `route_path` 与菜单 |

---

## 五、阶段一 手机版页面记录就绪

### 5.0 本步的四要素

| 项 | 内容 |
|---|---|
| **输入** | 《02》页面清单与页面类型分配表（终端列）、PC 版页面清单、活库 `sys_lc_page_source`（pc 行） |
| **工具 / 入口** | 动态页面管理 `/app/{appKey}/lowCode/dynamicPage?modelId={模型ID}`；PC 页面工作台 `/app/{appKey}/ai/write/{pcPageId}` |
| **产物** | `sys_lc_page_source` 中 `terminal_type='mobile'` 的记录（每个需要手机版的 PC 页面一条） |
| **成功判据** | `GET /api/lowcode/page/source/list?modelId={模型ID}&terminalType=mobile` 返回的 `page_code` 集合 = PC 版需要手机版的页面集合；每条记录的 `model_id` / `page_category` / `page_function_type` 与 PC 版相同 |

### 5.1 生成页面的手机版：**集中配置一次生成两端**

> **这一条 04-1 已经做对了，本步不重做**：`list` / `form` 两类生成页面由**页面生成引擎**按字段元数据产出；生成对话框里**终端类型可多选**（电脑端 / 移动端），**按所选终端逐端生成**。

| 动作 | 入口 | 机制 |
|---|---|---|
| 生成两端页面 | 动态页面管理 →「生成默认页面」 | 弹窗：生成类型（`form` / `list`，可多选）+ **终端类型（电脑端 / 移动端，可多选）** + 详情页样式（仅 PC）+ 功能范围（管理端固定，游客端可选、用户端不生成页面） |
| 实现 | —— | **前端** `huidiandian-ui/src/utils/sfc-generator/builder/mobile-list.js` / `mobile-form.js`，控件映射 `mapping/mobile-vant.js`；产出后调 **`POST /api/lowcode/page/source/save`** 落库 |
| 生成结果的编码 | —— | 管理端固定 `list` / `form`；**两端同一个 `page_code`**，靠 `terminal_type` 区分 |

**本步要做的是"核对 + 补缺"**，不是重生成：

1. 用 `GET /api/lowcode/page/source/list?modelId={模型ID}&terminalType=mobile` 取该模型已有的手机版记录；
2. 与《02》页面清单的**终端列**逐一对照：PC 版有的生成页面，手机版**必须有对应的一条**；
3. 缺失的按上面的入口补生成（**不要手写生成页的 `vue_source`**）；
4. **不达标怎么办**：生成页面的观感差异**回到字段元数据**（`sys_lc_model_column` 的 `is_list` / `is_query` / `is_insert` / `is_edit` / `is_detail` / `is_tree` / `tab_display`）与**模型级**展示配置（`list_display_type` / `display_image_field` / `mobile_form_style`）调整，然后**重新生成**（生成 → 编译，两步都做）。

> **硬约束 · 原因**：**不改生成页面的源码。**
> 生成页面的源码是生成器的产物，**「重新生成」会整段覆盖 `vue_source`**（《页面生成引擎使用说明》§3.3 行内「生成」按钮："仅重新生成页面源码（覆盖 `vue_source`），不编译"）。
> 手机版要调形态 → 改**字段元数据 / 模型级展示配置**；只有**在线页面**才允许改代码（它本来就是手写的）。
> 万一确实手工改过生成页：先把 `is_customized` 置 `'1'`（`'1'` = 已定制，套件升级不自动覆盖），并在交付说明里写明改了哪一处——**它仍然会被「重新生成」覆盖，`is_customized` 只保护套件升级**。

### 5.2 在线页面的手机版：工作台「移动端」按钮派生记录

**这是当前平台"从 PC 在线页面得到手机版页面"的官方动作**，机制是**复制当前页面到另一终端**（《页面设计引擎使用说明》§2.3 / §2.4 原文："终端切换采用'复制页面到另一终端'的方式"）。

1. 打开 PC 在线页面的工作台：`/app/{appKey}/ai/write/{pcPageId}`；
2. 点右上角「**移动端**」按钮（`handleTerminalSwitch`；按钮文案见 `views/pc/ai/write/index.vue:29-32`，处理逻辑 `:1255-1301`）；
3. 平台以**当前页面为模板**新建一条记录：`{ ...form, id: undefined, terminalType: 'mobile' }`——**包含已加载的 `vueSource`**（`:1262` 的 `ensureVueSourceLoaded()` 先取源码，`:686` 写入 `form.vueSource`）；
4. 提交 **`POST /api/lowcode/page/source/save`**（前端 `src/api/lowCode/dynamicPage.js:22-28`，后端 `SysLcDynamicPageController` 的 `/source/save`）；
5. 成功后 `router.push(getAppPath('/ai/write/' + 新id))`，**自动跳到新记录的工作台**（`:1300`）。

| 项 | 口径 |
|---|---|
| 新记录的 `page_code` | **与 PC 版相同**（平台不追加后缀） |
| 新记录的 `page_name` | **与 PC 版相同**（平台不追加"手机版"）→ **建议手工改成 `xxx（手机版）`** |
| 新记录的 `page_type` / `page_function_type` / `page_category` / `model_id` | 与 PC 版相同 |
| 新记录的 `vue_source` | **PC 版源码的副本**——它还不是手机版形态，**必须走阶段二** |
| `is_customized` | 复制过来后**核对一次**；确定要手工维护源码时置 `'1'` |

> ⚠️ **未实测声明**：上述行为来自**源码核验**（工作台按钮与该函数逐行读过），**本轮修订未在运行中的平台上实际点过这个按钮**。
> 第一次使用本步骤时，点完按钮**先回页面清单确认新记录的 `terminal_type` 是 `mobile`、`page_code` 与 PC 版相同**，再继续。
> 若按钮不存在或行为不符，**人工替代路径**：在动态页面管理页点「**新增页面**」，手工填 `page_code`（与 PC 版相同）、`page_type`、`page_function_type`、`page_category`、`model_id`、**终端类型 = 移动端**、以及 Vue 源码——**当前平台无对应入口时这就是唯一可行路径**。

### 5.3 三条创建路径对比

| 路径 | 适用 | 入口 | `vue_source` 初值 | 备注 |
|---|---|---|---|---|
| **A. 生成默认页面** | 生成页面（`list` / `form` / `workbench`） | 动态页面管理「生成默认页面」，终端类型勾移动端 | 前端生成器产出 | **推荐**；字段元数据变了要重新生成 |
| **B. 工作台「移动端」派生** | 在线页面（`dynamic`） | PC 页面工作台右上角「移动端」 | PC 版源码副本 | **推荐**；随后必须在阶段二改成手机版形态 |
| **C. 手工新增** | 兜底 / 平台入口不可用时 | 动态页面管理「新增页面」 | 自己粘贴 | 当前平台**无 REST 级"从模型生成页面"接口**（04-1 §6.4） |

### 5.4 阶段一门禁

- [ ] 每个需要手机版的 PC 页面，都有一条 `terminal_type='mobile'` 的记录
- [ ] 手机版记录的 `page_code` 与对应 PC 版**完全相同**（没有 `.h5` 之类后缀）
- [ ] 手机版记录的 `model_id` / `page_category` / `page_function_type` / `page_type` 与 PC 版**逐项相同**
- [ ] 已记录**手机版行的 id**（后续所有写操作只认这个 id）
- [ ] 生成页面的手机版**没有手改过源码**；不达标项已回到字段元数据 / 模型级展示配置

---

## 六、阶段二 原型落到 `vue_source`（★ 本 SKILL 的核心工序）

### 6.0 本步的四要素

| 项 | 内容 |
|---|---|
| **输入** | 《03-2》产出的 `mobile/pages|subpages/{pageCode}.vue`（含四个缝与三处 `LC_FRAME`）、阶段一拿到的 **mobile 行 id** |
| **工具 / 入口** | 手机版记录的工作台 `/app/{appKey}/ai/write/{mobilePageId}`（步骤 3「代码编写」） |
| **产物** | `sys_lc_page_source.vue_source`（**mobile 那一行**）= 删帧 + 换缝后的 Vue SFC 全文 |
| **成功判据** | `GET /api/lowcode/page/source/{mobilePageId}?lite=false` 的 `vueSource` 与本地文件**逐字一致**，且 `terminalType='mobile'` |

### 6.1 四步作业顺序

```text
0. 先拿到 mobile 行 id（阶段一的门禁产物）
1. 删帧：把 <template> / <script setup> / <style scoped> 里三处
        <!-- PROTO_ONLY_START: LC_FRAME --> … <!-- PROTO_ONLY_END -->
        整块删除；★★ FRAME_ASSETS_START / END 资源段保留 ★★
2. 换缝：DATA → request；OPEN_SUBPAGE → 手机版真实路由；NOTIFY 保留
3. 落库：工作台 Monaco 粘贴 + 点「保存」（或 POST source/save，或直连绑定库 UPDATE）
4. 回查：GET /api/lowcode/page/source/{id}?lite=false  → vueSource 逐字一致
```

### 6.2 删帧·界面段（硬约束）

**删什么**：《03-2》附录 F.2 / F.3 / F.4 那三段，各自被 `<!-- PROTO_ONLY_START: LC_FRAME -->` … `<!-- PROTO_ONLY_END -->` 包住，分别位于 `<template>` 最外层、`<script setup>`、`<style scoped>`——**共 3 处，整块删除**。

**留什么**：`<script setup>` 最前面的 **`FRAME_ASSETS_START` … `FRAME_ASSETS_END` 资源段**（`vue` / `vue-router` / `vant` 的 import 行）——**平台本来就允许这些 import**，删了页面起不来。

> **硬约束 · 原因**：**不删就是两条底部栏。**
> 手机设备上，动态页是 `MobileLayout` 的子路由（`dynamicPageGuard.js:101 / 140-149`），而 `MobileLayout` **已经渲染了 `van-tabbar`**（首页 / 我的 / 退出，`layout/MobileLayout.vue:14-25`）。
> 页面自带的 `.lcm-tabbar` 与它叠加 → 视觉上两条底栏，正文被压两次。
> 《03-2》§4.5 的反向验证 A 就是专门证明这一条的：同一 URL **带** `?noLayout=1` 时只有一条底栏（平台外壳被隐藏），**去掉** `?noLayout=1` 时出现两条。

**删完之后的页面形态**

| 项 | 要求 |
|---|---|
| 页面根元素 | 仍是 `<div class="lc-page …">`（`lc-page` 类**必须存在**，否则手机版基础样式表的 `:deep(.van-*)` 覆盖全部失效） |
| 正文内边距 | 由平台 `.mobile-main`（`min-height: calc(100vh - 70px); padding-bottom: 70px`）承接；正文自带的左右内边距与区块外边距仍须成立 |
| 残留标记 | 页面里**不得再出现** `PROTO_ONLY_START` / `PROTO_ONLY_END` |
| 资源段 | `FRAME_ASSETS_START` / `FRAME_ASSETS_END` 可保留（不影响编译），也可只留 import 行本身 |

**交付前扫描（结果必须为空）**

```powershell
$base = 'prototype\{appKey}\03-前端页面代码\mobile'
Select-String -Path "$base\pages\*.vue","$base\subpages\*.vue" -Pattern 'PROTO_ONLY_START|PROTO_ONLY_END'
```

### 6.3 换三个缝

标记与《03-1》§11.1 逐字相同（同一套下游工具复用），**手机版的落地目标不同**：

| 缝 | 手机版落地怎么写 |
|---|---|
| **取数 `DATA`** | `await request({ url: '/lowCode/data/{tableName}/list', params })`（通用 CRUD）或 `await request({ url: '/api/lc/data-service/{code}', method: 'post', data: params })`（复杂查询）。返回结构按 **04-1 附录 E.4** 区分（`TableDataInfo` / 纯数组 / 整数），**不要照搬 `res.affectedRows`** |
| **打开二级页 `OPEN_SUBPAGE`** | `router.push('/app/' + APP_KEY + '/mobile/dynamic/{模型表名}/' + pageCode + '?noLayout=1')`；或沿用页面内的抽屉 / 全屏 `van-popup` 承载。**路由必须来自 `sys_lc_page_registry.route_path`**（§6.3.1） |
| **提示 `NOTIFY`** | **无需改**：`showToast` / `showDialog` / `showConfirmDialog`（从 `vant` 具名 import）两端都能用；缝保留只为统一口径 |

#### 6.3.1 ★ `{template_detail_page}` 是坏占位符——**禁用**，并给出替代

**问题**：手机版提示词模板（`ai_prompt` id 115）四(3)2) 要求"当前模块的详情操作页面的网址是：`{template_detail_page}`"，但**后端没有任何替换实现**，它会以**字面量**留在生成的代码里：

```js
/* 活库 db_fs5s5c：mobile 行 id=362279392887574528，vue_source 内字符偏移约 42,868 */
formUrl.value = '{template_detail_page}?noLayout=1&module=' + encodeURIComponent(name);
```

| 证据 | 内容 |
|---|---|
| 平台自己的文档 | 《页面设计引擎使用说明》**§2.4 与常见问题表**把它列为已知残留，处置是"在提示词管理中删除或替换该占位符后重新生成" |
| 全仓检索 | Java 侧 **0 命中**（无替换实现）；前端 4 处**全是字面量残留**，其中 `views/pc/lc_pxb/pxbgl_4134_0.vue:501` 的 `'{template_detail_page}' \|\| '/training/detail'` 恒真，回退分支永不生效（真实缺陷） |
| 活库 | 全表 `SUM(vue_source LIKE '%{template_detail_page}%') = 1`——**正好就是这一条手机版页面** |

> **硬约束 · 原因**：写进去 = 详情页永远打不开，且**不报错**（它被当成普通字符串拼进 URL）。
> **本 SKILL 禁止在任何页面（原型与落地）里出现 `{template_detail_page}`。**

**可用的替代（两条，按优先级）**

1. **查注册表拿真实路由**（首选，最稳）：
   ```sql
   SELECT route_path FROM sys_lc_page_registry
    WHERE page_code = '{详情页page_code}' AND terminal_type = 'mobile';
   ```
   或走接口 `GET /api/lowcode/page/registry?route={route_path}` 做运行时解析。
2. **推导详情页路由**（不知道 `page_code` 时）：
   ```
   GET /api/lowcode/page/customDetailPage?tableName={主表名}&terminalType=mobile
   ```
   该端点是 `@Anonymous`，按"数据详情"功能类型 + `terminal_type` 查页面记录，**并自动拼出带 `/mobile` 前缀的 `route_path`**；若注册表里已有该路由，**优先返回注册表里的值**（`SysLcDynamicPageController:256-292`）。

**两条都取不到目标页时**：**不得中断，也不得自写弹窗表单**。按详细设计给出的替代路径处理（例如"该模块无详情操作页，改为在列表页抽屉内完成"），并在页面上写明。

#### 6.3.2 手机版不写 `LC_DYNAMIC_*` / `data-lc-*`（当前平台行为）

| 项 | 事实 |
|---|---|
| 手机版提示词模板（id 115） | 字符串检查：**不含** `LC_DYNAMIC`、**不含** `data-lc-` |
| 活库手机版页面 | `LC_DYNAMIC` **0** 处、`data-lc-` **0** 处 |
| 活库同页 PC 版 | `LC_DYNAMIC` **520** 处、`data-lc-` **70** 处（本次按子串计数实测） |
| 手机版 SFC 生成器 | `sfc-generator/builder/mobile-list.js` / `mobile-form.js` **不产出**该标记 |

**下游到底有没有人消费？——本次已核验，分两类：**

| 消费方 | 是否消费 | 位置 |
|---|---|---|
| **后端 AI 链路**（生成 / 优化提示词时解析页面结构） | ✅ **消费** | `LowcodePageFieldHelper`、`PageOptimizePromptHelper`、`LowcodeTabContextHelper`、`LowcodeWriteBlockMarkerHelper`、`LowcodeVueTextUtil`、`LowcodePageContextHelper`（`huidiandian-ai` 模块） |
| **前端编写工作台**（解析 `LC_DYNAMIC_START` / `LC_BLOCK` / `NATIVE_BLOCK` / `BLOCK` 注释块） | ✅ 消费 | `src/composables/useBlockTags.js:84,371-372` |
| **运行时（浏览器渲染页面时）** | ❌ **不消费** | `src` 下 `data-lc-` **0 命中**；`components/lowCode/DynamicRenderer.vue` 无 `data-lc-` / `querySelector` / `innerHTML` |

> **本 SKILL 的口径**：**手机版页面不写这两类标记。**
> 理由：① 手机版提示词模板与手机版生成器都不产出它；② 运行时不消费；③ 硬加只会增加维护噪声，且与「与电脑版逐字对齐」的纪律冲突。
> **若要启用**，属**平台侧决策**——应先改手机版提示词模板（`ai_prompt` id 115）与手机版生成器，**不要在单个项目里手工加**。
> **仍然存在的风险**：后端 AI 链路（如"代码优化"类 CLI 技能）在解析页面结构时会**参考**这类标记。手机版页面没有标记时，这些技能的解析结果可能不完整——**本轮未验证**该影响的实际大小（附录 E.3）。

### 6.4 落库：三条路

| # | 路径 | 怎么做 | 何时用 |
|---|---|---|---|
| 1 | **工作台手工粘贴**（推荐） | `/app/{appKey}/ai/write/{mobilePageId}` → 步骤 3「代码编写」的 Monaco 编辑器 → 粘贴整份 SFC → **点「保存」** | 单页、逐页核对时 |
| 2 | **平台接口** | `POST /api/lowcode/page/source/save`，body 为 `SysLcPageSource`（带 `id` = mobile 行 id，`vueSource` 为全文） | 由 DSH / 脚本批量落库时 |
| 3 | **直连绑定库** | `UPDATE sys_lc_page_source SET vue_source = '…', version = version + 1 WHERE id = {mobilePageId} AND terminal_type = 'mobile'` | 接口不可用、要批量改多行时（04-1 §1.3.1 允许） |

> **硬约束 · 原因**：
> ① **`WHERE` 必须同时限定 `id` 与 `terminal_type='mobile'`**——两行 `page_code` 相同，只按 `page_code` 更新会写错行；
> ② **改前必须把原文备份到工作区文件**（`vue_source` 是长文本，改错只能靠备份回滚；页面有版本表但**直连库改的不会进版本记录**）；
> ③ 直连库改完，**该页必须重新发布**（发布没有批量端点，要逐页发）。

**成功判据（必做）**

```text
GET /api/lowcode/page/source/{mobilePageId}?lite=false
  → terminalType == 'mobile'
  → vueSource 与本地文件逐字一致（diff 为空）
```

### 6.5 ★ 两个下游落库技能的当前限制（必须知道）

平台自带技能 `.agent/skills/` 里，**两个最常用的落库技能当前不支持手机版路径**。本 SKILL 的做法是**绕开它们用平台入口**，不是改技能。

| 技能 | 路径约束 | `terminal_type` | 手机版能不能用 |
|---|---|---|---|
| **`vue-one-click-write`**（本机 AI IDE） | **硬限制** `huidiandian-ui/src/views/pc/dynamic/<folder>/<page_code>.vue`，不符即 `[EXCEPTION INTERRUPT]` 终止（`SKILL.md:66`、`:70`、`:909`） | **写死 `'pc'`**（`SKILL.md:90`、`:111`、`:675`） | ❌ **不能** |
| **`vue-static-to-dynamic`**（本机 AI IDE） | **硬限制** `views/pc/dynamic/`（`SKILL.md:31`），并**按引用继承** `vue-one-click-write` 的 Hard Constraints（`SKILL.md:18`，含那条 `[EXCEPTION INTERRUPT]`） | 该技能**全文无 `terminal_type`** | ❌ **不能** |
| **`lowcode-static-to-dynamic`**（CLI 在线） | **不是硬前缀门**：编辑目标取自元数据 `vue_path`（`SKILL.md:35`、`:99-100`），`views/pc/dynamic/` 只是示例；唯一的 STOP 是 `vue_path` 文件缺失 | `terminal_type` 只在一条 `SELECT` 列清单里出现（`reference/03-metadata-tables.md:91`），**没有把 `'pc'` 写死**；但也**没有 `'mobile'` 分支** | ⚠️ **理论上可以**（把元数据 `vue_path` 指向 mobile 目录即可）。其 `reference/16-nine-stages.md:167` 已写明移动端路由 `/mobile/dynamic/{模型表名}/{页面编码}`；但**没有 `terminal_type='mobile'` 的 SQL 口径**，落库环节仍需人工确认 |
| **`vue-one-click-write-online`**（CLI 在线） | 同样硬限制 `views/pc/dynamic/` 并带同款中断提示（`reference/01-hard-constraints.md:76,80`） | 写死 `terminal_type = 'pc'`（`reference/10-dataservice-sql.md:40`） | ❌ **不能** |
| **`vue-static-to-data-service`** | **支持手机版**：`SKILL.md:18` "如果路径中包含 `/mobile/`，则 `terminal_type` 为 `'mobile'`"；`:24` 举例 `views/mobile/dynamic/1223131/workbench.vue`；`:27` 终端类型 `mobile` | ✅ 有 `'mobile'` 分支 | ✅ **可以**（但它解决的是"Mock 转数据服务"，不是页面落库） |
| `data-service-sql-write` | 与页面路径无关 | 无 | ✅ 可用于共用数据服务的 SQL（04-1 §8） |

> **手机版这一步必须做什么**（本 SKILL 的规定，不是建议）：
> 1. **不要**把手机版页面文件放到 `views/pc/dynamic/` 去"骗过"那两个本机技能——那会同时违反路径约定与终端语义，落地后页面会被当成 PC 页面处理；
> 2. **手机版落库走平台入口**：工作台 Monaco 粘贴 + 保存（§6.4 路径 1），或 `POST /api/lowcode/page/source/save`（路径 2），或直连绑定库（路径 3）；
> 3. **想要技能级支持就得改技能**：需要在 `vue-one-click-write` / `vue-static-to-dynamic` 里补一条"`views/mobile/dynamic/` + `terminal_type='mobile'`"的放行规则，并在 SQL 模板里按路径推导终端。**这属于平台/技能侧的改动，不在本 SKILL 范围内**——本 SKILL 只记录现状并给出绕行路径。
> 4. 若项目决定用 CLI 在线技能，**先确认元数据里的 `vue_path` 指向 `views/mobile/dynamic/…`**，落库后按 §6.4 的成功判据回查一次。

### 6.6 阶段二门禁

- [ ] 页面里**无** `PROTO_ONLY_START` / `PROTO_ONLY_END` 残留
- [ ] `FRAME_ASSETS_START` / `FRAME_ASSETS_END` 资源段已保留（或 import 行本身在）
- [ ] 页面根元素带 **`lc-page`** 类
- [ ] 页面里**无** `{template_detail_page}`（以及任何 `{xxx}` 形式的残留占位符）
- [ ] 三个缝已按 §6.3 处理；`OPEN_SUBPAGE` 的目标路由**来自注册表或 `customDetailPage`**，不是臆造
- [ ] 字段名、表名与 `sys_lc_model_column` **逐字一致**（**无 `f_` 前缀**、无驼峰、无中文键名）
- [ ] 页面里**无** `import '@/api/*'` / `'@/store/*'` / `'@/components/*'`、无 `lc.*`、无 `<script src>` / `<iframe>` / CDN、无 `lang="scss"`
- [ ] **`vueSource` 已回查且与本地文件逐字一致**，`terminalType == 'mobile'`
- [ ] 原文备份已落到工作区文件（**走路径 3 时必做**）
- [ ] **没有**把手机版文件放到 `views/pc/dynamic/` 下

---

## 七、阶段三 移动端适配与调试

### 7.0 本步的四要素

| 项 | 内容 |
|---|---|
| **输入** | 已落库的手机版页面、手机版原型（观感基准）、《02》§6.7 |
| **工具 / 入口** | 浏览器开发者工具的设备模拟（**先开设备模拟，再刷新**）+ 平台页面路由 |
| **产物** | 逐页走查记录；不达标项的修改（**回字段元数据或改手机版在线页面源码**） |
| **成功判据** | §7.1 的逐项表两档窄屏全过；控制台无报错 |

### 7.1 逐项移动端适配口径

**口径来源**：《02》**§6.7 终端适配**（设计口径）、**《03-2》§7 与 §12**（原型的实现口径与视觉基准）、**《03-2》附录 H**（手机版基础样式表）。**本文不重抄这三处**，只列核对条目。

| 项 | 核对要点 | 不达标改哪里 |
|---|---|---|
| 页面顶部 | 只保留返回、页面名称与必要操作；名称与位置导航**从框架菜单继承**，页面内不重复显示 | 手机版在线页面源码 |
| 页面高度 / 横向滚动 | 占满屏幕；内容区纵向滚动；**任何宽度下都不出现左右滚动条** | 源码（查固定像素宽 `width: \d{3,}px`） |
| 指标卡 | **2 个或 4 个**，一行两个、每卡占半屏；不同柔和渐变 + 右侧小图标；需求没有则不显示 | 源码（生成页面：改字段元数据后重新生成） |
| 查询区域 | 一行内依次：**一个查询条件、查询按钮、高级查询按钮**；高级查询从**侧边抽屉**弹出（`van-popup position="right"` 宽 86%）；条件不显示名称；选择类第一项「全部」 | 生成页面：`is_query`；在线页面：源码 |
| 列表 | **标题行 / 题文 / 图文列表**（行尾右箭头）或**卡片**（一行一卡、字段 ≤6、首行加粗）；**下拉刷新 + 加载更多**（`van-pull-refresh` 包 `van-list`） | 生成页面：`list_display_type` + `display_image_field`；在线页面：源码 |
| 勾选与批量 | 多选模式；勾选集合与「修改 / 删除 / 导出选中」**共用同一份**；批量操作条固定底部 | 源码 |
| 树结构 | 不常驻；点按钮从**侧边弹出树抽屉**（`van-popup position="left"` 宽 78%）；选中后关闭并按真实字段名过滤 | 生成页面：`is_tree`；在线页面：源码 |
| 统计图表 | **一行一个图表卡片**，卡片渲染完成后按**卡片实际宽度** `resize()`；**不得写死像素宽** | 源码 |
| 功能入口 | **九宫格**（图标 + 名称）；触控 ≥ **44px** | 源码 |
| 表单 | **字段单列**；底部固定操作条；必填字段仍有红色 `*`；内容页风格取模型级 `mobile_form_style` | 生成页面：`is_insert` / `is_edit` + `mobile_form_style` |
| 模态 | **全屏或底部抽屉**；**四条关闭路径**（关闭按钮、取消按钮、点遮罩、手势）都要能关；**关闭后刷新背后数据** | 源码 |
| 选择类 / 日期类 | 从**底部弹出面板**（`van-field` readonly + `van-popup position="bottom"` + `van-picker` / `van-date-picker` / `van-cascader`） | 源码 |
| 查看页 | 字段**一行一个**；只读字段浅灰底 + 灰字 + `not-allowed` | 生成页面：`is_detail`；在线页面：源码 |
| 页签 | 电脑版左侧页签 → **顶部横向滚动页签**，不换行 | 源码 / 模型级 `tab_position` |
| 提示 | `showToast` / `showDialog` / `showConfirmDialog`；**无原生 `alert` / `confirm`** | 源码 |
| 字号 / 触控 | 正文 ≥ **12px**、触控区 ≥ **44px**；**不覆盖平台默认字号** | 源码 |
| 文案 | 页面可见文案**无**"原型 / 演示 / 模拟 / 示例"字样；图标用 `van-icon`，**无 emoji** | 源码 |
| 数据 | **取到真实数据**，字段名与 PC 版**逐字一致**，调用的是**同一套数据服务 `code`** | 04-1 §八 |

> **硬约束 · 原因**：**手机版"改版式、改交互形态、收敛入口"，不能改业务。**
> 允许收敛（例如批量操作折叠进口底部操作条），但**收敛处必须在页面上写明替代路径**（"批量操作：先点『多选』"）。
> 手机版与 PC 版是**同一份详细设计的两端表达**，落地后共用同一套数据服务与字段名；任一端跑偏，另一端的数据服务就接不上。

**样式基线**：手机版页面的 `<style scoped>` 末尾**原文保留《03-2》附录 H《手机版原型基础样式表》**（按 `.lc-page :deep(.van-*)` 组织）。
**不得**改用电脑版的基础样式表（它按 `.lc-page :deep(.el-*)` 组织，是 Element Plus 专用）——**上一代平台"两端共用一套基础样式表"的口径已作废**。

### 7.2 调试手段：当前平台有什么、没有什么

| 手段 | 当前平台做法 |
|---|---|
| ~~在线编译（返回问题清单）~~ | ⚠️ **无独立编译端点**——编译发生在发布链路内部。改为：发布后核对 `module_path` 是否写入（§9.2） |
| ~~编译预览（沙箱渲染）~~ | ❌ **无沙箱、无渲染端点**。改为：发布后用**实机 / 设备模拟**打开 `route_path` |
| **本地源码优先（免发布调试）** | ✅ 把页面源码放到 **`huidiandian-ui/src/views/mobile/dynamic/{模型表名}/{page_code}.vue`**，运行时**优先渲染本地源码并支持热更新**，不用每次编译发布（《页面生成引擎使用说明》§4.6；守卫 `dynamicPageGuard.js:15-16` 的 `import.meta.glob`）。**调完记得把同一份源码落库** |
| **手机屏走查（必做）** | 开发者工具设备模拟，**先切设备档再 F5 刷新**（`appStore.device` 在 store 初始化时定一次）。**两档窄屏各走一遍**：《02》§6.7 与旧稿写 375×667 / 414×896；《03-2》§4.5 建议 iPhone 12 Pro 390×844 / Galaxy S20 360×800。**任选两档即可**，验收只要求"窄屏两档" |
| **反向验证（必做）** | ① 去掉 `?noLayout=1` → 应出现**两条底栏**（证明帧·界面段确实删了/没删）；② 关掉设备模拟拉到桌面宽度（>992）→ 应套 **PC `Layout`**（证明返回手机版靠设备判定，不是 URL）。**产品态页面里绝不能带 `?noLayout=1`** |
| 取数对照 | 先在数据服务里试运行（04-1 §8.10），确认参数与返回字段，再回页面接 |
| 控制台 | 用**浏览器开发者工具**看 Console 与 Network（平台无 `lc.message` 之类的宿主回传通道） |
| 路由排查 | 页面打不开时先 `GET /api/lowcode/page/registry?route={route_path}`：返回"未找到路由注册信息"= **没发布成功**或 `route_path` 不对 |
| 编译日志 | 编译服务控制台与 `lowcode-build-service/build_service.log`；失败时源码快照落在 `.validate-failures`（保留最近 20 份） |
| 指定版本访问 | 路由上可加 `_version` 参数指定要加载的版本，便于对比测试版与正式版 |

### 7.3 阶段三门禁

- [ ] 页面在**两档窄屏**下逐页打开：无左右滚动条、内容不溢出
- [ ] **只有一条底部栏**（平台 `MobileLayout` 的）；页面自身无第二套外壳
- [ ] 指标卡（若有）一行两个、数量为 2 或 4
- [ ] 列表为题文 / 图文 / 卡片 + 行尾箭头；下拉刷新与加载更多可用
- [ ] 筛选：一行一个条件 + 高级查询抽屉；分类树为侧边抽屉
- [ ] 表单字段单列 + 底部固定操作条；保存成功后列表与树计数已刷新
- [ ] 查看页字段级只读、灰化不可操作、无保存按钮
- [ ] 模态**四条关闭路径**都能关，且关闭后背后数据已刷新
- [ ] 图表 / 日历 / 甘特**取到真实数据**（不是假 UI），图表按卡片宽度自适应
- [ ] 触控 ≥ 44px；正文 ≥ 12px；**无 emoji**；**无"原型 / 演示 / 模拟 / 示例"字样**
- [ ] 控制台无报错；**无空按钮**（每个按钮 / 链接都有动作）
- [ ] 与《03-2》手机版原型**并排比对**：底色、卡片、表头、按钮形态与高度、字段布局、模态外观——**不一致即视为未完成**

---

## 八、阶段四 手机版菜单与权限

> **这一节与上一代平台的口径完全不同，务必读完再动手。**
> 上一代平台有"手机版开关 + `syncMobileMenu` + 发布时把菜单指向手机版路由"三步；**当前平台这三件事一件都不存在**，实际机制是另外一套（下面三小节）。

### 8.0 本步的四要素

| 项 | 内容 |
|---|---|
| **输入** | 已发布的手机版页面（`route_path`）、PC 版菜单、角色与数据范围设计 |
| **工具 / 入口** | 系统设置 → 菜单管理 `/app/{appKey}/system/menu`；角色管理 `/app/{appKey}/system/role` |
| **产物** | 手机端可达的导航（沿用 PC 菜单 + 设备改写链路）；必要时给菜单打 `is_mobile='0'` |
| **成功判据** | 手机模拟下点 PC 菜单能落到 `/mobile/dynamic/...` 并渲染出手机版页面；无权限角色看不到菜单、点不动按钮 |

### 8.1 手机版页面**不会**生成菜单（★ 已核验）

**平台的菜单是页面发布链路自动建的**（机制见 **04-1 §9.1**），但**只对 PC 页面生效**：

| 事实 | 证据 |
|---|---|
| `autoCreateMenu` 开头就 **只处理 PC 端**：非 `terminal_type='pc'` 直接 `return` | `SysLcDynamicPageServiceImpl:784-790`——注释原文"// 1. 仅 PC 端自动创建菜单"；`if (source == null \|\| !LowCodeConstants.TERMINAL_PC.equals(source.getTerminalType())) { return; }` |
| 发布手机版页面**不会**得到菜单 | 同上；调用点在 `:488-522`（事务提交后的线程）→ `:543/:550` |
| 自动建出来的菜单 `path` = 该页面的 `routePath`，**PC 路径，没有 `/mobile` 前缀** | `:979 menu.setPath(routePath)`（PC 发布时传入的是 `/dynamic/...`） |
| 自动建菜单**从不设置 `isMobile`**，新菜单保持实体默认 `isMobile="1"`（非手机端） | 全仓 `setIsMobile` 只出现在**读**菜单转 meta 的地方（`SysMenuServiceImpl` / `MetaVo` / `SysMenu` 定义），**无写菜单的调用** |

> **结论（写作纪律）**：
> ❌ 不要说"发布手机版页面后菜单会出现"，也 ❌ 不要说"发布时平台自动把菜单指向手机版路由"——**两件事在当前平台都不会发生**。
> ✅ 正确表述是下一条。

### 8.2 那手机用户怎么进手机版页面？——设备改写链路

**机制只有一条**，且**不需要任何菜单配置**：

```text
手机浏览器 / 窄屏（innerWidth < 992）
    │
    ├─ 用户点 PC 菜单项 → 路径 /app/{appKey}/dynamic/{模型表名}/{pageCode}
    │
    ├─ dynamicPageGuard.js:32-38
    │     检测到 isMobile() 且路径含 /dynamic/ 但不含 /mobile/dynamic/
    │     → 自动改写为 /mobile/dynamic/{模型表名}/{pageCode} 并 replace 跳转
    │
    └─ dynamicPageGuard.js:101 → 外层套 MobileLayout（底部 van-tabbar）
           → 渲染 terminal_type='mobile' 那条记录的编译产物
```

**活库佐证**：`sys_lc_page_registry` 里 `kcxxgzt_8344_0` 有两行，`route_path` 分别是 `/mobile/dynamic/lc_kcxx/kcxxgzt_8344_0`（`terminal_type='mobile'`）与 `/dynamic/lc_kcxx/kcxxgzt_8344_0`（`terminal_type='pc'`），`current_version` 都是 `v1.0.1`。

**因此本阶段的菜单动作只有两条**

| # | 动作 | 说明 |
|---|---|---|
| 1 | **不新建手机版菜单** | 手机版沿用 PC 版菜单，靠上面的链路抵达 |
| 2 | **什么都不用同步** | **当前平台没有"手机版菜单同步"端点**（`syncMobileMenu` / `LcPageMobileMenuService` 全仓零命中）——这不是"没找到入口"，是**这个能力不存在** |

> **硬约束 · 原因**：**PC 菜单项的 `path` 不要手工改成 `/mobile/...`。**
> 一是平台发布时会用 `route_path` 覆盖它；二是改成 `/mobile/...` 后，**桌面浏览器打开该菜单会绕过守卫的设备判定**（守卫只在"含 `/dynamic/` 但不含 `/mobile/dynamic/`"时才改写），结果是 PC 用户也进了手机版页面——**两端体验同时坏掉**。

### 8.3 `sys_menu.is_mobile` 是**另一条**路（独立于上面的改写链路）

| 项 | 口径 | 证据 |
|---|---|---|
| 字段语义 | `char(1)`，默认 `'1'`，注释 **"手机端（0是 1否）"** | `sql/init.sql:6929` |
| 后端注入 | `metaVo.setIsMobile(menu.getIsMobile())` | `SysMenuServiceImpl:229,245,252,262`；`MetaVo.java:35`；`SysMenu.java:72` |
| 前端消费 | 手机端首页按 **`meta.isMobile === '0'`** 过滤菜单，以**底部弹层「功能导航」**呈现 | `src/views/mobile/index.vue:316-337`（`filterMobileRouters` / `menuGroups`） |
| 编辑入口 | 菜单管理 →「手机端」开关 | `src/views/pc/system/menu/index.vue:61-63,269` |
| **活库现状** | `sys_menu` **223 行**，`is_mobile='1'`（非手机端）**223 行**，`is_mobile='0'`（手机端）**0 行** | 本次核验 `db_fs5s5c` |

**两条路的分工**

| 路径 | 触发 | 表现 |
|---|---|---|
| **改写链路**（§8.2） | 手机用户点**任意** PC 菜单项 | 自动落 `/mobile/dynamic/...`；**不需要 `is_mobile`** |
| **`is_mobile='0'` 导航** | 手机端首页的「功能导航」底部弹层 | 只列出被标为手机端的菜单项；适合"手机端只暴露少数入口"的产品 |

> **本 SKILL 的默认口径**：**两种都可用，但要显式选一个并写进交付说明。**
> 默认走**改写链路**（零配置、与 PC 菜单完全一致）；只有产品明确要求"手机端只显示部分功能"时，才去菜单管理给对应菜单项打开「手机端」开关，并**逐个核对**——活库现状是**一条都没开**，意味着手机端首页的「功能导航」当前是空的。

### 8.4 权限与数据范围

**与 PC 版共用同一套，不另建**：

| 项 | 口径 |
|---|---|
| 页面级权限码 | 平台按页面自动生成 `lowcode:page:{modelId}:{pageCode}`（**与终端无关**；`modelId` 为空时退化为 `lowcode:page:{pageCode}`）——见 **04-1 §9.2** |
| 目录级权限码 | `lowcode:cat:{分类节点ID}` |
| 业务功能点 | 需**手工建按钮菜单**（`menu_type='F'`）再给角色授权——**两端共用同一批功能点**，手机版**不另建** |
| 角色授权 / 数据范围 | `GET /system/role/list`、`PUT /system/role`、`PUT /system/role/dataScope`、`GET /system/menu/roleMenuTreeselect/{roleId}` |
| 模型权限 / 模型数据范围 | `/lowcode/modelRole/*`、`/lowcode/modelDataScope/*`（04-1 §9.2） |
| 行级过滤 | 本平台数据服务只有 SQL 一种，**行级过滤一律在 `custom_sql` 里自行表达**（04-1 §9.2 末注） |

> **新增手机版页面时的核对动作（只需一次）**：新页面复用了 PC 版已有的功能点与权限码，**通常不需要重新授权**；
> 但如果该手机版页面的 `page_code` 是**新建的**（PC 版没有这个编码），平台会生成一个新的页面权限码 `lowcode:page:{modelId}:{pageCode}`——此时**要回角色管理核对一次**该角色有没有这个权限点。
> ⚠️ 权限集合随登录态缓存在 Redis（`LoginUser`，见 `TokenService` / `SysPermissionService`），**改完授权，已登录用户必须重新登录才生效**。

### 8.5 阶段四门禁

- [ ] 手机模拟下，从 PC 菜单项进入该页面，**落地 URL 是 `/mobile/dynamic/...`** 且渲染的是手机版
- [ ] PC 菜单项的 `path` **没有被手工改成 `/mobile/...`**
- [ ] **没有**声称做过"手机版菜单同步"（当前平台无此能力）
- [ ] `is_mobile` 的策略已**显式选定**（默认走改写链路），并在交付说明里写明
- [ ] 若用了 `is_mobile='0'`：逐个核对被标记的菜单项，且「功能导航」弹层里能看到它们
- [ ] 无权限的角色在手机端**看不到菜单**；有权限的能看到；部分权限的按钮**置灰不可点**
- [ ] 数据范围在手机端同样生效（本人 / 本部门 / 本单位 / 全部各验一次）
- [ ] 新增 `page_code` 的页面已回角色管理核对权限点

---

## 九、阶段五 编译发布与版本回滚

### 9.0 本步的四要素

| 项 | 内容 |
|---|---|
| **输入** | 已落库的手机版页面（`vue_source`） |
| **工具 / 入口** | 动态页面管理行内「编译」或工作台「编译测试版」/「正式编译发布」 |
| **产物** | `sys_lc_page_version`（含 `module_path`）+ `sys_lc_page_registry`（含 `/mobile/dynamic/...` 的 `route_path`）+ 编译产物 |
| **成功判据** | `GET /api/lowcode/page/listVersions?pageCode=&terminalType=mobile&modelId=` 里该版本 `module_path` 已写入且**含 `mobile/` 段**；注册表里 mobile 行 `route_path` 正确；实机能打开 |

### 9.1 发布

**端点与 04-1 §7.3 同一套，手机版只多 `terminalType='mobile'` 这一个维度**

```
GET  /api/lowcode/page/source/list?modelId=&pageCode=&terminalType=mobile
GET  /api/lowcode/page/source/{id}?lite=false        ← 取 vue_source（lite=true 不返回代码）
POST /api/lowcode/page/source/save                   ← id 为空即新建（本平台无独立 add）
POST /api/lowcode/page/publish                       ← body PagePublishDTO
GET  /api/lowcode/page/listVersions?pageCode=&terminalType=mobile&modelId=
GET  /api/lowcode/page/getNextVersion?pageCode=&terminalType=mobile&modelId=
POST /api/lowcode/page/rollback                      ← body PageRollbackDTO
GET  /api/lowcode/page/registry?route=/mobile/dynamic/{模型表名}/{pageCode}
GET  /api/lowcode/page/customDetailPage?tableName=&terminalType=mobile
```

**`PagePublishDTO` 字段**（`lowcode/dto/PagePublishDTO.java:12-39`）：
`pageCode`、`versionNum`、`routePath`、`terminalType`、`modelId`、`pageCategory`、`isTest`、`userId`、`username`、`dataSource`。

**发布链路做了什么**（`SysLcDynamicPageServiceImpl`）

| 步骤 | 行为 | 位置 |
|---|---|---|
| 1 | 取源码 → 算产物目录 → 生成 `artifactId` / `sourceHash` | —— |
| 2 | **同步**调用编译服务 `POST /build`（`lowcode-build-service/server.js:153`），**HTTP 读超时 120 秒** | `:318-341` |
| 3 | 写版本记录 `sys_lc_page_version.module_path` | `:415-418` |
| 4 | 更新路由注册表 `sys_lc_page_registry.route_path` / `current_version` | `:442-481` |
| 5 | **事务提交后**用新线程 / MQ 做**菜单同步**（`autoCreateMenu`，**只对 PC 页面生效**，§8.1） | `:495-522`、`:531-554` |
| 6 | **返回 `false`（同步完成）** | `:161-179`，注释"// 4. 返回 false，表示同步发布完成" |

**手机版路由是怎么加 `/mobile` 前缀的**（两处同源，都要信）

| 位置 | 代码 |
|---|---|
| 后端 | `SysLcDynamicPageServiceImpl:216` `String termPart = LowCodeConstants.TERMINAL_MOBILE.equals(terminalType) ? "/mobile" : "";` → `:223` `routePath = termPart + "/dynamic/" + subCat + "/" + pageCode;` |
| 前端 | `src/utils/dynamicPageRoute.js:26-28` `if (page.terminalType === 'mobile') { routePath = \`/mobile${routePath}\` }`（由 `handlePublish` 传入） |
| 产物目录 | `:300` `String category = appBase + termPart + "/" + subCat;` → 编译服务 `artifact.js:24-29` `/modules/${cat}/${pageCode}/${version}/${artifactId}/remoteEntry.js` |

> #### ⚠️ 发布**是同步的**——本 SKILL 与 04-1 §7.3 的口径不同，以本节为准
>
> 04-1 §7.3 写「发布是异步的：接口可能返回"已提交发布任务，编译完成后将通过系统消息通知您"」。**本轮核验结论：那句话在当前实现下不可达。**
>
> | 事实 | 证据 |
> |---|---|
> | 控制器确有异步分支 | `SysLcDynamicPageController:301-314` `boolean isAsync = …publishVersion(publishDTO); if (isAsync) return AjaxResult.success("已提交发布任务，编译完成后将通过系统消息通知您", …); return AjaxResult.success("发布成功", …);` |
> | 但实现**恒返回 false** | `SysLcDynamicPageServiceImpl:161-179`：先 `executePublish(publishDTO);`，随后 `// 4. 返回 false，表示同步发布完成` `return false;` |
> | 编译是**阻塞 HTTP** | `:318-341`：`buildGate.acquire()`、`conn.setReadTimeout(120000)`、POST 编译服务 |
> | 真正异步的只有**菜单同步** | `:495-522` 事务提交后 `new Thread(...)` |
>
> **本 SKILL 的口径**：
> ① 发布接口**当场返回「发布成功」或失败**，不会返回"已提交发布任务"；
> ② `POST /api/lowcode/page/publish` 可能**阻塞到 120 秒**（编译是重操作，平台对构建有并发闸门，默认 2 并发，见《页面生成引擎使用说明》§4.7）——**调用方要把超时设够**；
> ③ **仍然要回查 `module_path`**（超时 ≠ 失败，编译可能已在后台完成）；
> ④ **04-1 §7.3 的这一句需要在下次修订时同步更正**（本 SKILL 不改 04-1）。

**`isTest=true`（「编译测试版」）的确切行为**

| 项 | 行为 | 位置 |
|---|---|---|
| 版本号 | **强制 `versionNum = "test"`** | `:163-165` |
| 重复版本校验 | **跳过** | `:247` |
| 状态 | 置 `status = "9"` | `:419` |
| 菜单同步 | **直接 `return`，不建菜单** | `:483-486` |
| 新建注册表时 | `setCurrentVersion("")`（**不接管现有版本**） | `:461` |
| 已有注册表时 | **不更新** `route_path` / `currentVersion` | `:470` |
| 已有注册表时 | → 测试版**不改变当前生效版本、不建菜单**，风险最低 | 《页面生成引擎使用说明》§4.5 第 2 条 |

**发布纪律**

1. **生成 ≠ 发布**：生成 / 派生只写 `vue_source`；**每个页面（`list` / `form` 要分别）都必须单独编译发布**，运行页才更新；
2. **改了字段元数据 → 先「生成」再「编译」两步都做**（只编译不会带上新字段，只生成不会生效）；
3. **先「编译测试版」验证，确认无误再「正式编译发布」**；
4. **手机版与 PC 版各自发布**：一次发布会只处理一个 `terminal_type`；改了两端就发两次；
5. **只编译不落库、沙箱渲染、下线**：当前平台**均无对应入口**（附录 D）；
6. **落库与发布一律走接口**（`POST /api/lowcode/page/source/save` → `POST /api/lowcode/page/publish`，带 `Authorization: Bearer`，凭据见《04-1》§1.5）；直连绑定库只作"D 接口不可用"时的兜底，且**发布仍须走接口**；
7. **生产口径**：生产前端是构建产物，"本地源码优先"（把 `.vue` 放进平台工程 `src/views/mobile/dynamic/`）**不可用**——手机版原型的浏览器预览与改造中途预览**统一用测试版发布**（该页没有正式版本时运行时会自动回退到 `test` 版本）。

### 9.2 发布后核对（三条，全做）

```text
1) 版本与产物
   GET /api/lowcode/page/listVersions?pageCode={pageCode}&terminalType=mobile&modelId={modelId}
   → 该版本 module_path 已写入，且形如
     /modules/{appKey}/mobile/{模型表名}/{pageCode}/{version}/{artifactId}/remoteEntry.js
     ★ 手机版比 PC 版多一个 mobile/ 段；没有 mobile 段 = 发错终端了

2) 路由注册
   GET /api/lowcode/page/registry?route=/mobile/dynamic/{模型表名}/{pageCode}
   → 返回注册信息（含 current_version）；返回"未找到路由注册信息" = 没发成功或 route_path 不对

3) 实机验证
   设备模拟（先开再刷新）打开  /app/{appKey}/mobile/dynamic/{模型表名}/{pageCode}
   → 页面渲染出来、底部只有一条 tabbar、无控制台报错
   ★ 产品态 URL 不带 ?noLayout=1
```

### 9.3 回滚

| 对象 | 发布 | 回滚 |
|---|---|---|
| 手机版页面 | `POST /api/lowcode/page/publish`（`terminalType='mobile'`） | `POST /api/lowcode/page/rollback`；版本查 `GET /api/lowcode/page/listVersions` |
| 回滚的副作用 | —— | **回退不重新编译、不删除其它产物**，把注册表当前版本切回该版本并把该版本源码回写页面；**因此历史产物必须仍存在**才能正常访问 |
| 数据服务 | **无发布概念，保存即生效** | ❌ **无版本、无回滚**（04-1 §10.3） |

**回滚前必做**：确认目标版本的**产物目录仍在**（平台没有"保留多份产物"的强制策略，产物可能已被清理）。

### 9.4 阶段五门禁

- [ ] 手机版页面**已正式发布**（不是只有测试版），且 `module_path` 已写入并**含 `mobile/` 段**
- [ ] `GET /api/lowcode/page/registry?route=/mobile/dynamic/...` 能返回注册信息
- [ ] 设备模拟打开 `/app/{appKey}/mobile/dynamic/...` 能渲染，**没有带 `?noLayout=1`**
- [ ] **PC 版页面也已发布**（两端各发一次）
- [ ] 页面版本记录可查，**回滚路径已验证一次**，且目标版本产物仍在
- [ ] 若有直连绑定库改过 `vue_source` 的页面：**已逐页重新发布**（发布没有批量端点）
- [ ] 发布说明 / 时间点已记录（含"编译是同步阻塞、最长 120 秒"这一条）

---

## 十、阶段六 开发完成自检与移交

### 10.1 逐页抽样验证（必须逐项做实）

**结构与可达性**

- [ ] 手机模拟下，从 PC 菜单进入每个页面，**落地 URL 是 `/mobile/dynamic/...`**
- [ ] 每个页面**只有一条底部栏**（平台 `MobileLayout` 的）
- [ ] 桌面浏览器打开同一路由会套 PC `Layout`——**这是预期行为**，不算失败

**页面功能**

- [ ] 列表有数据、下拉刷新与加载更多可用、分类与筛选抽屉可用
- [ ] 筛选一行一个条件 + 高级查询抽屉；分类 / 部门树为侧边抽屉，选中后关闭并按真实字段名过滤
- [ ] 新增 / 修改保存成功，**模态关闭后列表与树计数已刷新**；四条关闭路径都能关
- [ ] 查看页**字段级只读**、灰化不可操作、无保存按钮
- [ ] 在线页面能渲染，图表 / 日历 / 甘特正常且**取到真实数据**（不是假 UI）
- [ ] 指标卡一行两个（数量为 2 或 4）
- [ ] 表单字段单列、底部固定操作条；必填字段有红色 `*`
- [ ] 无空按钮：每个按钮 / 链接都有动作

**移动端观感（★ 与手机版原型并排比对）**

- [ ] 观感按 **§7.1 的逐项表**执行（底色 / 卡片 / 列表形态 / 查询与抽屉 / 表单单列 / 查看页 / 模态 / 页签 / 九宫格）
- [ ] **`<style scoped>` 末尾原文保留了《03-2》附录 H 的手机版基础样式表**，**没有混入电脑版附录 H**
- [ ] 触控 ≥ 44px；正文 ≥ 12px；**无左右滚动条**（两档窄屏各验）
- [ ] 页面无"原型 / 演示 / 模拟 / 示例"字样；控制台无报错
- [ ] **判据：与原型并排打开，任何一处不一致即视为该项未完成**——原型是观感基准，不是"参考图"

**权限与数据**

- [ ] 无权限的角色在手机端看不到菜单、点不动按钮
- [ ] 数据范围生效（本人 / 本部门 / 本单位 / 全部各验一次）
- [ ] 字段名与 `code` 与 PC 版**完全一致**；**没有新建手机版数据服务**

### 10.2 资产清点（移交清单）

| 资产 | 平台落点 | 数量 | 状态 |
|---|---|---|---|
| 手机版页面（生成页面） | `sys_lc_page_source`（`terminal_type='mobile'`） | | 全部已发布，`module_path` 含 `mobile/` 段 |
| 手机版页面（在线页面） | 同上 | | 同上 |
| 手机版路由 | `sys_lc_page_registry`（`/mobile/dynamic/...`） | | 全部已注册且 `current_version` 与期望一致 |
| 手机版页面版本 | `sys_lc_page_version` | | 可查、回滚路径已验 |
| 手机端导航策略 | `sys_menu`（`is_mobile`） | | **已显式选定**（默认走设备改写链路，未改 `is_mobile`） |
| 数据服务 | `sys_lc_data_service` | —— | **两端共用，未新增**（04-1 交付） |
| `vue_source` 原文备份 | 工作区文件 | | 直连绑定库改过的页面**已备份** |
| 直连绑定库的改动记录（改了哪些行、原值是什么） | 工作区文件 | | 已记录（平台版本表里没有这些改动） |
| ~~手机版菜单~~ | —— | —— | **当前平台不生成手机版菜单，不列入交付** |
| ~~手机版菜单同步~~ | —— | —— | **当前平台无此能力，不列入交付** |

### 10.3 移交与下一步

1. **做工作总结**：本子系统手机版包含哪些页面（按 `page_code` 列）、各自走的是"生成页面"还是"在线页面"、手机版路由是什么、**已知限制**——至少写明：
   - ① **手机版页面不生成菜单**，手机用户靠设备改写链路从 PC 菜单进入（§8.2）；
   - ② `sys_menu.is_mobile` 现状（本库 223 条全为"非手机端"），若产品要手机端独立导航需另行开启；
   - ③ **发布是同步阻塞的，最长 120 秒**（§9.1）；
   - ④ **数据服务不可回滚**，改 `custom_sql` 前必须备份（04-1 §10.2）；
   - ⑤ **两个本机落库技能不支持手机版路径**，手机版落库只能走平台入口（§6.5）；
   - ⑥ 手机版页面**没有** `LC_DYNAMIC_*` / `data-lc-*` 标记，后端 AI 链路解析结构时可能不完整（**影响大小未验证**，§6.3.2）；
   - ⑦ 直连绑定库做过的改动**不在平台操作日志 / 版本表里**，只有工作区备份可追溯。
2. **提醒用户进行功能测试确认**：开发阶段交付的门是"用户做完功能测试确认可用"（`05子系统功能测试skill.md`）；
3. 遗留问题按用户反馈修复，修复后重新走**受影响的阶段门禁**（改字段元数据 → 生成 + 编译；改手机版源码 → 落库 + 重新发布）；
4. **打包上架不在本 SKILL 范围**：按 `docs/子系统套件开发工作步骤和规范说明SKILL.md` §四执行。

---

## 十一、常见错误与排查

| 现象 | 根因 | 处置 |
|---|---|---|
| 手机版代码写进了电脑版页面（打开 PC 页样式全乱） | 两条记录 `page_code` 相同，**用错了 id** | 先 `GET /api/lowcode/page/source/list?pageCode={code}` 确认 `terminalType` 再改；回查 `GET /api/lowcode/page/source/{id}?lite=false` 的 `terminalType`（§2.1） |
| 手机上打开是电脑版样式 | ① 没做移动端适配；② 页面不是 `terminal_type='mobile'` 那条记录 | 先确认记录；再做 §7.1 的逐项适配。**不要在电脑版页面上直接改** |
| 手机版出现**两条底部栏** | 帧·界面段没删干净 | 删掉三处 `PROTO_ONLY_START: LC_FRAME` … `PROTO_ONLY_END`（§6.2）；`FRAME_ASSETS` 资源段**要保留** |
| 页面删帧后样式全失效（Vant 组件没有观感） | 根元素缺 `lc-page` 类 | 根元素补回 `class="lc-page …"`（基础样式表按 `.lc-page :deep(.van-*)` 组织，§6.2） |
| 详情页永远打不开、URL 里出现花括号 | 用了 `{template_detail_page}` | **删除该字面量**；改查 `sys_lc_page_registry.route_path` 或调 `customDetailPage?terminalType=mobile`（§6.3.1） |
| 页面里还有 `{xxx}` 形式的占位符 | 提示词模板用了后端未实现的占位符 | 手工替换掉；**根因在提示词模板**，应到提示词管理里删除该占位符（平台文档 §4.6 同口径） |
| 页面出现左右滚动条 | 元素写死像素宽 / 未做移动端适配 | 字段单列、列表改卡片、树改抽屉；查 `width: \d{3,}px` 与 `min-width: [3-9]\d{2,}px` |
| 底部操作条遮住最后一行 / 压住平台底栏 | 页面没有为固定条留底部内边距 | 内容区加 `padding-bottom`；**平台 `.mobile-main` 已留 70px**，不要再叠加写死整页高度 |
| 图表被裁切或宽度不对 | 图表容器写死像素宽 | 容器宽度交给卡片；在 `onMounted` **或页签切换后**初始化并调 `resize()` |
| 发布接口卡住十几秒到两分钟 | **发布是同步的**，内含阻塞式编译调用（读超时 120s） | 属正常；调用方超时设够。**不要**当失败重试（§9.1） |
| 一直在等"已提交发布任务"的提示 | 该分支**不可达** | 现在返回的是「发布成功」；以 `module_path` 是否写入为准（§9.1） |
| 点了「编译测试版」但路由没变 | `isTest=true` 时**不更新注册表 `route_path` / `currentVersion`**，也不建菜单 | 这是预期行为；要生效必须走「正式编译发布」（§9.1） |
| 生成了手机版页面但运行页没变化 | **生成 ≠ 发布** | 对该页面单独执行「编译」发布；`list` 与 `form` 要**分别**发布 |
| 改了字段但页面没变 | 只编译没重新生成（或反之） | 依次执行「生成」→「编译」，两步都做 |
| 手机版页面**没有菜单** | **平台 `autoCreateMenu` 只对 PC 页面生效** | 这是设计如此（§8.1）；手机用户从 **PC 菜单**经设备改写链路进入（§8.2）。**不要**去找"手机版菜单同步"——**没有这个端点** |
| 手机端首页的「功能导航」是空的 | `sys_menu.is_mobile` 全是 `'1'`（非手机端） | 这是活库现状（本库 223 条全为 `'1'`）。要用就把目标菜单项的手机端开关打开（§8.3） |
| PC 用户也被带到了手机版页面 | 菜单 `path` 被手工改成了 `/mobile/...` | 恢复为平台生成的 `route_path`（`/dynamic/...`）——设备判定由守卫做，不由 URL 做（§8.2） |
| 手机上点菜单进了电脑版 | 该页没有 `terminal_type='mobile'` 的记录；守卫回退到 `pc` 目录 / 远程产物 | 建手机版记录并发布（§5、§九） |
| `GET /api/lowcode/page/registry` 返回"未找到路由注册信息" | 页面没发布 / `route_path` 不对 | `POST /api/lowcode/page/publish`；核对 `listVersions` 与 `sys_lc_page_registry.route_path` |
| mobie 行的 `module_path` 里没有 `mobile/` 段 | 发布时 `terminalType` 传成了 `pc` | 用 `terminalType='mobile'` 重发；核对 §9.1 的两处前缀拼装 |
| 用本机技能（`vue-one-click-write` / `vue-static-to-dynamic`）处理手机版页面时报"不支持当前文件路径" | **这两个技能的路径硬限制为 `views/pc/dynamic/`** | 按 §6.5 走平台入口落库；**不要**把手机版文件放进 `views/pc/dynamic/` |
| 用 CLI 技能落库后终端不对 | 元数据 `vue_path` 指向了 pc 目录 / SQL 按 `'pc'` 查询 | 确认 `vue_path` 为 `views/mobile/dynamic/...`；落库后按 §6.4 成功判据回查（§6.5） |
| 手工改了生成页，下次「重新生成」就没了 | 生成页面源码会被整段覆盖 | 生成页面的差异一律回**字段元数据 / 模型级展示配置**；只有在线页面才改代码（§5.1） |
| 两端字段名 / 数据服务不一致 | 手机版重写时改了字段名或 `code` | 以 PC 版与《数据模型（表结构）》为准**逐字对齐**；手机版**不新建**数据服务 |
| 提交后选项卡里的数据丢了 | 字段没有 `tab_display='1'` | 改字段属性 `tab_display='1'` 并**重新生成**；不要手改生成页面（04-1 §5.5.2） |
| 保存了但页面读到的还是旧代码 | 工作台**不自动保存**；或改的是本地文件、库里的还是旧源码 | 点「保存」；用 `GET …?lite=false` 回查 `vueSource` 是否与本地一致（§6.4） |
| 本地调试生效、发布后没变 | 平台**本地源码优先**：`views/mobile/dynamic/**` 有同名文件时渲染本地文件 | 调试完把**同一份源码落库**再发布（§7.2） |
| 回滚后页面 404 | 目标版本的**产物已被清理** | 回滚前确认产物目录仍在；必要时重新编译该版本（§9.3） |
| **连库类 / 鉴权类报错**（`mysql` 命令被拒、连上却查不到元数据、写接口 401 / 403） | 与终端无关，属平台通用问题 | **见 04-1 §1.3.1 与 04-1 §12**——本文件不重复 |

---

## 附录 A 一页纸检查表

**总则**

0. **只连绑定库 `db_{appKey}`**（细则见 **04-1 §1.3.1**，本 SKILL 不重述）；有平台接口的动作优先走接口，其余可直连绑定库执行 SQL。

**记录与口径（阶段一）**

1. 手机版是**同一 `page_code` 的另一条 `sys_lc_page_source` 记录**（`terminal_type='mobile'`），**不是 `.h5` 后缀**；唯一键 `(page_code, terminal_type, model_id)`。
2. 生成页面（`list` / `form`）的移动端由**「生成默认页面」弹窗里勾「移动端」**一次产出；本步只**核对与补缺**，不重生成。
3. 在线页面的移动端由**PC 页面工作台右上角「移动端」按钮**派生（复制页面到另一终端）。
4. **写代码前先记下 mobile 行 id**；改完回查 `?lite=false` 的 `terminalType` 与 `vueSource`。
5. 生成页面的差异回**字段元数据 / 模型级展示配置**；**不改生成页源码**。

**落地（阶段二）**

6. **删掉三处 `PROTO_ONLY_START: LC_FRAME` … `PROTO_ONLY_END`**（`<template>` / `<script setup>` / `<style scoped>`）；**保留 `FRAME_ASSETS` 资源段**。
7. 根元素带 **`lc-page`** 类；页面里**无** `PROTO_ONLY_*` 残留。
8. 三个缝已换：`DATA` → `request`；`OPEN_SUBPAGE` → **注册表里的手机版路由**（或 `customDetailPage?terminalType=mobile`）；`NOTIFY` 保留。
9. **禁止 `{template_detail_page}`**（后端无替换实现，会以字面量残留）；也禁止任何 `{xxx}` 占位符。
10. **不写 `LC_DYNAMIC_*` / `data-lc-*`**（手机版提示词与生成器都不产出；运行时不消费）。
11. 落库三条路：工作台 Monaco+保存 / `POST /api/lowcode/page/source/save` / 直连绑定库 `UPDATE`（**带 `terminal_type='mobile'`**，**改前备份**）。
12. **不要把手机版文件放进 `views/pc/dynamic/`**——两个本机技能在那里会按 PC 处理（§6.5）。

**适配与观感（阶段三）**

13. 指标卡一行两个（2 或 4 个）；查询一行一个 + 高级查询抽屉；列表题文 / 图文 / 卡片 + 行尾箭头。
14. 树改侧边抽屉；图表一行一个且按卡片宽度自适应；表单字段单列 + 底部固定操作条；模态全屏或底部抽屉，**四条关闭路径都刷新数据**。
15. 触控 ≥ 44px；正文 ≥ 12px；**两档窄屏都无左右滚动条**；**只有一条底部栏**。
16. `<style scoped>` 末尾保留**《03-2》附录 H 手机版基础样式表**（**不抄电脑版附录 H**）。
17. 与**手机版原型并排比对**：底色 / 卡片 / 表头 / 按钮形态与高度 / 字段布局 / 模态外观——**不一致即未完成**。

**菜单与权限（阶段四）**

18. **手机版页面不生成菜单**（`autoCreateMenu` 只处理 PC）；手机用户经**设备改写链路**从 PC 菜单进入 `/mobile/dynamic/...`。
19. **没有**"手机版菜单同步"这回事——当前平台**无此端点**。
20. PC 菜单 `path` **不得**改成 `/mobile/...`。
21. `is_mobile` 策略**显式选定**并写进交付说明（活库现状：全部为"非手机端"）。
22. 权限与数据范围**沿用 PC 版**；新增 `page_code` 时回角色管理核对一次权限点。

**发布（阶段五）**

23. **生成 ≠ 发布**；`list` 与 `form` **分别**发布；两端**各发一次**。
24. 发布**同步阻塞，最长 120 秒**；返回「发布成功」；以 `module_path` **含 `mobile/` 段**为准。
25. `GET /api/lowcode/page/registry?route=/mobile/dynamic/...` 能返回注册信息；实机（设备模拟）能打开，**URL 不带 `?noLayout=1`**。
26. 「编译测试版」不更新路由、不建菜单；正式发布才生效。回滚前确认目标版本产物仍在。

**收尾（阶段六）**

27. 逐页抽样验证全过（可达性 / 列表 / 筛选 / 表单 / 树 / 图表 / 权限 / 数据范围 / 观感）。
28. 资产清点齐备；**做工作总结并提醒用户做功能测试**。
29. **本 SKILL 不做打包上架**——打包按套件 SKILL §四执行。

---

## 附录 B 接口与表速查（手机版）

> 端点与表名来自当前平台源码、建表脚本与**本次活库核验**（见附录 E）。
> 图例：✅ 等价可用 ｜ ⚠️ 语义有差异 ｜ ❌ 当前平台不存在
> **凡标 ❌ 的动作，先看 04-1 §1.3.1**：若它是"没有 HTTP 入口"而不是"平台做不了"，**允许直连绑定库 `db_{appKey}` 用 SQL 完成**。

### B.1 手机版页面记录

| 动作 | 接口 |
|---|---|
| 页面清单（按终端过滤） | `GET /api/lowcode/page/source/list?modelId=&pageCode=&terminalType=mobile&pageFunctionType=` |
| 页面详情 / 取源码 | `GET /api/lowcode/page/source/{id}?lite=false`（`lite=true` 不返回 `vueSource`） |
| 新建 / 修改 | `POST /api/lowcode/page/source/save`（**`id` 为空即新建**，本平台无独立 add） |
| 删除 | `DELETE /api/lowcode/page/source/remove/{ids}`、`DELETE /api/lowcode/page/source/removeByCode/{pageCode}`（可带 `?isPhysical=`） |
| **派生手机版记录** | **无 REST 端点**——工作台右上角「移动端」按钮触发前端 `handleTerminalSwitch`，内部调 `source/save` |
| **生成页面的移动端** | **无 REST 端点**——前端 SFC 生成器（`sfc-generator/builder/mobile-list.js` / `mobile-form.js`），入口为「生成默认页面」对话框的终端类型多选 |
| 多应用变体 | 上述端点大多有 `/{appKey}/...` 形式 |

### B.2 发布 / 路由 / 版本 / 回滚

| 动作 | 接口 |
|---|---|
| 编译发布 | `POST /api/lowcode/page/publish`（body `PagePublishDTO`；**同步阻塞，最长 120 秒**，返回「发布成功」） |
| 版本列表 | `GET /api/lowcode/page/listVersions?pageCode=&terminalType=mobile&modelId=` |
| 建议下一版本号 | `GET /api/lowcode/page/getNextVersion?pageCode=&terminalType=mobile&modelId=` |
| 回滚 | `POST /api/lowcode/page/rollback`（body `PageRollbackDTO`；**不重新编译、不删其它产物**） |
| 运行时路由解析 | `GET /api/lowcode/page/registry?route=/mobile/dynamic/{模型表名}/{pageCode}`（`@Anonymous`） |
| 推导详情页路由 | `GET /api/lowcode/page/customDetailPage?tableName=&terminalType=mobile`（`@Anonymous`，自动拼 `/mobile` 前缀） |
| 只编译不落库 / 沙箱渲染 / 下线 | ❌ **均不存在** |
| `/page/design/*`（14 个端点） | ❌ **整块不存在** |
| 异步发布通知（"已提交发布任务…"） | ⚠️ **分支不可达**——实现在 `SysLcDynamicPageServiceImpl` 恒返回 `false` |

### B.3 数据服务（两端共用，手机版不新建）

| 动作 | 接口 |
|---|---|
| 清单 / 详情 / 增 / 改 / 批量增 / 删 | `GET /lowcode/dataService/list`、`GET /lowcode/dataService/{id}`、`POST /lowcode/dataService`、`PUT /lowcode/dataService`、`POST /lowcode/dataService/batch`、`DELETE /lowcode/dataService/{ids}` |
| 批量校验（**会执行 SQL**） | `POST /lowcode/dataService/validate`（body 为数组） |
| 试运行（**会执行 SQL**） | `POST /lowcode/dataService/test` |
| 运行时调用 / 配置读取 | `POST /api/lc/data-service/{code}`（另有 `POST/GET /{appKey}/{code}`）、`GET /api/lc/data-service/{code}/config` |
| 调用日志 | `GET /lowcode/dataService/log/list`、`DELETE /lowcode/dataService/log/{ids}` |
| 发布 / 下线 / 版本 / 回滚 | ❌ **全部不存在**（保存即生效）——详见 04-1 §八、附录 E |

### B.4 运行时业务数据（两端共用）

`GET /lowCode/data/{tableName}/list`、`GET /lowCode/data/{tableName}/relateList`、`GET /lowCode/data/{tableName}/{id}`、`POST|PUT /lowCode/data/{tableName}`、`DELETE /lowCode/data/{tableName}/{ids}`、`POST /lowCode/data/{tableName}/import`、`GET /lowCode/data/{tableName}/export` —— 完整清单见 **04-1 附录 B.4**，手机版**不新增**。

### B.5 菜单与权限

| 动作 | 接口 / 机制 |
|---|---|
| 菜单清单 / 详情 / 树 / 增 / 改 / 删 | `GET /system/menu/list`、`GET /system/menu/{id}`、`GET /system/menu/treeselect`、`POST /system/menu`、`PUT /system/menu`、`DELETE /system/menu/{id}` |
| 手机端标记 | `sys_menu.is_mobile`（`'0'` 是手机端 / `'1'` 否，**默认 `'1'`**），菜单管理页的「手机端」开关 |
| **自动建菜单** | ⚠️ **只对 PC 页面生效**——`autoCreateMenu` 对非 `terminal_type='pc'` 直接 `return` |
| **手机版菜单同步** | ❌ **不存在**（`syncMobileMenu` / `LcPageMobileMenuService` 全仓零命中） |
| 角色 / 授权 / 数据范围 | `GET /system/role/list`、`PUT /system/role`、`PUT /system/role/dataScope`、`GET /system/menu/roleMenuTreeselect/{roleId}` |
| 模型权限 / 模型数据范围 | `GET|POST /lowcode/modelRole/*`、`GET|POST /lowcode/modelDataScope/*`（04-1 §9.2） |

### B.6 关键数据表（手机版相关列）

| 内容 | 表 / 关键列 |
|---|---|
| 页面源码 | `sys_lc_page_source`（`vue_source`、**`terminal_type`**、`page_code`、`page_type`、`page_function_type`、`model_id`、`page_category`、`version`（乐观锁 CAS）、`is_customized`、`binding_json`） |
| **唯一键** | `UNIQUE KEY (page_code, terminal_type, model_id)`（活库 DDL 里该约束被重复定义了两个索引名，属冗余） |
| 页面版本与产物 | `sys_lc_page_version`（`module_path`、`version_num`） |
| 页面路由注册 | `sys_lc_page_registry`（`route_path`、`current_version`、`terminal_type`）；`UNIQUE KEY (route_path)` + 三组重复的 `(page_code, terminal_type, model_id)` |
| 菜单 | `sys_menu`（`is_mobile`、`path`、`perms`、`menu_type`） |
| 模型与字段 | `sys_lc_model_table`、`sys_lc_model_column`（两端共用） |
| 数据服务 | `sys_lc_data_service`（两端共用） |
| 展示配置（影响手机版生成） | `sys_lc_model_table.mobile_form_style`（`single-bg` / `double-bg` / `single-plain` / `double-plain`） |

### B.7 运行路径速查

| 对象 | 路径 |
|---|---|
| 手机版页面落盘 | `huidiandian-ui/src/views/mobile/dynamic/{模型表名或 page_category}/{page_code}.vue` |
| 手机版路由 | `sys_lc_page_registry.route_path` = `/mobile/dynamic/{模型表名或 page_category}/{pageCode}` |
| 产品态地址 | `/app/{appKey}` + `route_path`（**不带 `?noLayout=1`**） |
| 原型预览地址 | 同上 + `?noLayout=1`（隐藏平台 `MobileLayout` 的底栏） |
| 页面工作台 | `/app/{appKey}/ai/write/{pageId}`（`pageId` = `sys_lc_page_source.id`；权限码 `ai:assist:query`） |
| 页面管理 | `/app/{appKey}/lowCode/dynamicPage?modelId={模型ID}` |
| 编译产物 | `/modules/{appKey}/mobile/{模型表名或 default}/{pageCode}/{version}/{artifactId}/remoteEntry.js` |
| 编译服务 | `lowcode-build-service`，默认 3000 端口，`POST /build`；未启动时编译报"编译服务网络调用异常" |

---

## 附录 C 与 04-1 的对应关系

| 04-1 的环节 | 手机版这一端怎么做 |
|---|---|
| §1.3.1 数据库铁律 | **完全沿用**；本文件只在文首给一句话 + 指路 |
| 阶段一 表单和字段组件 | **完全共用**，不在本 SKILL 重复 |
| 阶段二 零代码成果就绪确认 | **共用配置**；手机版在这一步多一个动作：生成对话框里勾「移动端」 |
| 阶段三 在线页面开发 | 本 SKILL 用**工作台「移动端」按钮**派生记录，再按 §6 改成手机版形态；技术栈换成 **Vant 4**（见《03-2》§3） |
| 阶段四 数据服务 | **完全共用**，手机版不新建接口 |
| 阶段五 菜单与权限 | ⚠️ **不同**：手机版页面**不生成菜单**；沿用 PC 菜单 + 设备改写链路（§八） |
| 阶段六 调试、编译发布与版本回滚 | **同一套端点**；本 SKILL 更正了"发布异步"的说法（§9.1），并增加**手机屏两档走查**与**反向验证** |
| 附录 B 接口与表 | 手机版端点 = 04-1 附录 B.2 加 `terminalType=mobile` 维度；本文件附录 B 只列差异 |
| 附录 E 数据服务 `custom_sql` 规范 | **完全沿用**（两端共用同一套数据服务） |
| 附录 H 平台技术资产 | 手机版另见《03-2》附录 B / C |

---

## 附录 D 当前平台**不存在**的入口（写作黑名单）

```text
页面编码后缀与页面类型：{pageCode}.h5   {pageCode}.h5.html   页面类型 MOBILE   linkPageId
端点：POST /page/design/**（14 个，含 /page/design/mobile）、GET /formPage/**（含 syncMobileMenu）、
      POST /formPage/regenerate、GET /formPage/compile、
      /lc/page/compile、/lc/page/render、/lc/page/offline、/lc/api/**、/lc-page/{pageCode}、/lc-api/{apiCode}
生命周期：数据服务的发布 / 下线 / 版本 / 回滚；页面的"只编译不落库"
运行时：lc.*（lc.call / lc.param / lc.page / lc.message / lc.formatDate / lc.sum / lc.escape /
        lc.chart / lc.calendar / lc.gantt / lc.flow / lc.map / lc.icon / lc.libs）、
        「同一个沙箱」、lc-sandbox.js、单页 20 万字符上限、在线编译的禁用 API 扫描
资产：lite-admin/lite-admin-front/**、public/lc-libs/**、tools/init-sandbox-libs.mjs、
      src/views/dynamic/form-page-list-h5.vue、LcPageMobileMenuService
概念：「手机版开关 + syncMobileMenu + 发布时把菜单指向手机版路由」这三步整体作废；
      「手机版菜单同步」不存在；「手机版页面发布后自动建菜单」不成立
占位符：{template_detail_page}（后端**无替换实现**，会以字面量残留）
```

> **凡引用到上面任何一个名字，都说明稿子还停在上一代平台。**
> **"当前平台无对应入口"时，本 SKILL 一律给出人工替代路径**（§6.3.1、§6.5、§8.2、§9.1），不写"根据需要配置""平台会自动校验"这类无法验证的表述。

---

## 附录 E 本次核验记录、对《03-2》§16.4 的落实、与未能核验项

### E.1 本次核验记录（可追溯）

| # | 结论 | 证据 |
|---|---|---|
| 1 | 手机版是同一 `page_code` 的另一条 `terminal_type='mobile'` 记录 | 活库 `db_fs5s5c.sys_lc_page_source`：`kcxxgzt_8344_0` 两行（mobile `362279392887574528` / 62,130 字符；pc `362259429137190912` / 76,475 字符），五项元数据相同 |
| 2 | 唯一键 | 活库 `SHOW CREATE TABLE sys_lc_page_source`：`UNIQUE KEY idx_page_unique_key (page_code,terminal_type,model_id)` 与重复的 `idx_code_terminal_model`（同列） |
| 3 | 手机版路由 | 活库 `sys_lc_page_registry`：mobile 行 `route_path='/mobile/dynamic/lc_kcxx/kcxxgzt_8344_0'`、`current_version='v1.0.1'`；pc 行为 `/dynamic/lc_kcxx/kcxxgzt_8344_0`，同版本 |
| 4 | 手机版编译产物带 `mobile` 段 | 活库 `sys_lc_page_version`：mobile `/modules/fs5s5c/mobile/lc_kcxx/kcxxgzt_8344_0/v1.0.1/362280581758849024/remoteEntry.js`；pc 无 `mobile` 段 |
| 5 | 手机版**无** `LC_DYNAMIC` / `data-lc-` | 活库：mobile 行 0 / 0；pc 行 **520 / 70**（本次按子串计数；与上一轮审计记的 52 不一致，以本次计数方式为准并已注明） |
| 6 | `{template_detail_page}` 是字面量残留 | 活库 mobile 行 `LOCATE` 偏移 42868，上下文为 `openForm(name)` 拼 URL；**全表仅此 1 行命中**。Java 侧检索 **0 命中**（无替换实现）；平台《页面设计引擎使用说明》§2.4 与常见问题表把它列为已知残留 |
| 7 | 终端切换按钮 | `huidiandian-ui/src/views/pc/ai/write/index.vue:29-32` 按钮文案「移动端」/「电脑端」；`:1255-1301` `{...form.value, id: undefined, terminalType: targetTerminal}`（含 `vueSource`，`:1262` 的 `ensureVueSourceLoaded()` → `:686`）；调 `POST /api/lowcode/page/source/save`；`:1300` 跳 `/ai/write/{新id}` |
| 8 | 工作台路由 | `src/router/index.js:325-341`：`path:'write/:id'`、父级 `/ai`、权限码 `ai:assist:query` |
| 9 | **发布是同步的** | `SysLcDynamicPageController:301-314` 的异步分支存在，但 `SysLcDynamicPageServiceImpl:161-179` 恒 `return false`；编译是阻塞 HTTP（`:318-341`，读超时 120s）；真正异步的只有菜单同步（`:495-522`） |
| 10 | 手机版路由前缀的两处实现 | 后端 `SysLcDynamicPageServiceImpl:216/223`；前端 `src/utils/dynamicPageRoute.js:26-28`；产物目录 `:300` + `lowcode-build-service/artifact.js:24-29` |
| 11 | `isTest` 行为 | `:163-165` 版本号强制 `test`；`:247` 跳过重复校验；`:419` `status='9'`；`:483-486` **不建菜单**；`:461/:470` **不更新路由** |
| 12 | **`autoCreateMenu` 只对 PC 页面生效** | `SysLcDynamicPageServiceImpl:784-790` 注释"// 1. 仅 PC 端自动创建菜单" + 非 `TERMINAL_PC` 直接 `return`；`:979` `menu.setPath(routePath)`；全仓 `setIsMobile` 无写入菜单的调用 |
| 13 | `syncMobileMenu` / `LcPageMobileMenuService` 不存在 | 全仓检索零命中（命中只落在旧版技能文档里） |
| 14 | `sys_menu.is_mobile` 语义与现状 | DDL `sql/init.sql:6929` `DEFAULT '1' COMMENT '手机端（0是 1否）'`；前端过滤 `src/views/mobile/index.vue:316-337`；**活库 223 行全部 `'1'`，`'0'` 0 行** |
| 15 | `customDetailPage` 支持 mobile | `SysLcDynamicPageController:256-292`：`terminalType` 默认 `pc`，mobile 时拼 `/mobile` 前缀，且**优先返回注册表里的 `routePath`** |
| 16 | `data-lc-*` / `LC_DYNAMIC_*` 的消费方 | 后端 AI 链路（`LowcodePageFieldHelper`、`PageOptimizePromptHelper`、`LowcodeTabContextHelper`、`LowcodeWriteBlockMarkerHelper`、`LowcodeVueTextUtil`、`LowcodePageContextHelper`）与前端编写工作台（`src/composables/useBlockTags.js:84,371-372`）**消费**；**运行时不消费**（`src` 下 `data-lc-` 0 命中，`DynamicRenderer.vue` 无相关解析） |
| 17 | 手机版**不写**这两类标记 | 手机版提示词（`ai_prompt` id 115）不含；手机版生成器 `sfc-generator/builder/mobile-list.js` / `mobile-form.js` 不产出；活库手机版 0 命中 |
| 18 | 两个本机技能不支持手机版路径 | `vue-one-click-write/SKILL.md:66,70,909`（硬限制 `views/pc/dynamic/` + `[EXCEPTION INTERRUPT]`）、`:90,111,675`（`terminal_type='pc'` 写死）；`vue-static-to-dynamic/SKILL.md:31`（同限制）+ `:18`（继承前者 Hard Constraints）、全文无 `terminal_type` |
| 19 | CLI 技能的实际情况 | `lowcode-static-to-dynamic` 用元数据 `vue_path`（`SKILL.md:35,99-100`），**无硬前缀门**，`terminal_type` 仅在一条 SELECT 列清单出现（`reference/03-metadata-tables.md:91`），无 `'mobile'` 分支；`reference/16-nine-stages.md:167` 已写移动端路由。`vue-one-click-write-online` 仍硬限制 pc 路径且 `terminal_type='pc'`（`reference/01-hard-constraints.md:76,80`、`reference/10-dataservice-sql.md:40`）。`vue-static-to-data-service` **支持手机版**（`SKILL.md:18,24,27`） |
| 20 | 平台自带的手机端生成与设计口径 | `智能低开发平台页面生成引擎使用说明.md` §1.2（`terminal_type` 概念）、§2.1（生成能力矩阵含 `buildMobileSfcTemplate` / `buildMobileListSfcTemplate`）、§3.2（**终端类型可多选，按所选终端逐端生成**）、§4.6（本地源码优先）；`智能低开发平台页面设计引擎使用说明.md` §2.3（终端切换＝复制页面到另一终端）、§4.4 第 4 条（移动端跳过需求理解拆分） |
| 21 | 两份操作说明都没有手机版内容 | `低代码开发主要操作步骤和功能说明.txt`、`智能开发平台POC操作手册.txt` 中「手机 / 移动 / mobile / H5」**零命中**——手机版的操作路径**只能从平台引擎说明与源码得出** |

### E.2 对《03-2》§16.4 五条修订要点的落实

| # | 《03-2》§16.4 的要求 | 本文件怎么落实 |
|---|---|---|
| 1 | 删除"`.h5` 后缀 + `linkPageId` + 页面类型 `MOBILE`"，改为"同一 `page_code` 的 `terminal_type='mobile'` 独立记录" | **§2.1** 用三列对照表（当前口径 / 已作废口径）正面写清；**§2.4** 与 **附录 D** 把 `.h5` / `linkPageId` / `MOBILE` 列入黑名单并给出核验结论 |
| 2 | 删除 `/page/design/mobile`、`syncMobileMenu`、`/formPage/regenerate`、`/formPage/compile` 等不存在的端点，改为「工作台右上角『移动端』按钮派生记录」+ `POST /api/lowcode/page/source/save` | **§5.2** 逐行写清派生动作（按钮文案、复制内容、调用的端点、跳转）；**§5.3** 给出三条创建路径对比；**附录 B.1** 端点表标明"**无 REST 端点**，由前端按钮触发"；**附录 D** 列出全部不存在的端点 |
| 3 | 删除沙箱与 `public/lc-libs/`，改为"Vue 3 SFC + Vant 4，平台构建服务编译" | **§1.2** 分工表的技术形态一行指向《03-2》§3 与 04-1 §7.1；**§9.1** 写明编译走 `lowcode-build-service` 的 `POST /build`；**§2.4 / 附录 D** 把沙箱、`lc.*`、`lc-libs` 列入黑名单 |
| 4 | 把页面形态描述与接口表按《03-2》附录 B / 附录 C 重写 | **§7.1** 的逐项适配表按《02》§6.7 与《03-2》§7/§12 组织，并**明确指向**（不重抄）；**§7.2** 写清"当前平台有什么 / 没什么"；**附录 B** 整表重写为当前平台端点 |
| 5 | "生成页面 H5 那一端"由"本步再生成"改为"集中配置一次生成两端，本步只验收"（旧稿已写对，保留） | **§5.1** 保留并强化：把"生成默认页面"弹窗的**终端类型多选**写成平台机制，本步只做**核对 + 补缺**，并给出不达标时的正确回改点（字段元数据 / 模型级展示配置，**不改生成页源码**） |

**另外新增的两条（《03-2》§16.4 提到但未展开）**

| 主题 | 本文件的处理 |
|---|---|
| **两个下游技能阻碍** | **§6.5** 单列一节：逐个给出路径约束与 `terminal_type` 的**证据行号**，给出"手机版这一步必须做什么"的 4 条硬性规定（不放进 `views/pc/dynamic/`、走平台入口、要技能支持就得改技能） |
| **`LC_DYNAMIC_*` / `data-lc-*` 是否有下游消费** | **§6.3.2** 单列一张"消费方分三类"的表：后端 AI 链路**消费**、前端编写工作台**消费**、运行时**不消费**；并写明本 SKILL 的口径与残余风险（附录 E.3 第 4 条） |

### E.3 本次**未能核验**的事项（正文已就地标注）

| # | 未能核验的事 | 现状与影响 |
|---|---|---|
| 1 | 工作台「移动端」按钮的**实际点击效果** | 只读了源码（`views/pc/ai/write/index.vue:29-32` / `:1255-1301`）与 `source/save` 的前后端链路，**本轮未在运行中的平台实际执行**。§5.2 已就地标注"源码核验、未实测"，并给了人工替代路径（动态页面管理 →「新增页面」） |
| 2 | 真机（非模拟器）上的完整表现 | 本次**没有打开任何浏览器、没有真机测试**；§7.2 的两档窄屏走查是从源码（`device.js` / `dynamicPageGuard.js` / `MobileLayout.vue`）与《03-2》§4.5 推导的可执行流程，**未实际跑通** |
| 3 | 平台在 `db_fs5s5c` 之外的手机版数据形态 | 本次只读了 `db_fs5s5c`（8 条页面记录：mobile 4 / pc 4；mobile 另 3 条是 `visitor_header_m01` / `visitor_footer_m01` / `visitor_home_m01`）。**多应用 / 多库下的表现未核验** |
| 4 | 手机版页面缺 `LC_DYNAMIC_*` 时后端 AI 链路的**实际影响大小** | 已确认后端 AI 链路会解析这些标记（E.1 第 16 条），但**没有量化**"没有标记时解析结果会缺什么、是否会导致生成质量下降"。本 SKILL 的处置：**不写**；若要启用应先改手机版提示词模板与生成器（平台侧决策） |
| 5 | `lowcode-static-to-dynamic` 能否**真的**跑通手机版落库 | 该技能用元数据 `vue_path`，理论上可以，其参考文档也写了移动端路由；但**它的 SQL 口径里没有 `terminal_type='mobile'` 分支**，落库环节的终端是否正确**未验证**。§6.5 已标注为"⚠️ 理论上可以" |
| 6 | 平台手机端是否存在"左侧菜单"导航 | `MobileLayout` 只有底部 `van-tabbar`；原型里的左侧菜单区是**页面自带外壳**，落地即删（《03-2》§6.2/§6.7）。若后续平台补了手机端左侧导航，需同步《03-2》与本文件的 §6.2 |
| 7 | 375×667 / 414×896 与 390×844 / 360×800 的取舍 | 《02》§6.7 与旧稿写 375/414 两档；《03-2》§4.5 建议 390/360。**两档任选均可**，验收只要求"窄屏两档" |
| 8 | 平台对手机版页面 `page_name` 的处理 | 源码显示派生时**原样复制**，不加"手机版"后缀；本文件把"建议手工加（手机版）"写成**建议**而非平台行为 |
| 9 | `sys_menu.is_mobile` 打开后的实际表现 | 只在活库确认了列语义与"223 行全为 `'1'`"这一现状；**未实际把某条菜单打开并验证手机端「功能导航」弹层的呈现** |

### E.4 本次没有创建或修改任何平台资源

- **没有创建任何账号**，因此也没有账号需要删除；
- 数据库只做**只读查询**（`SELECT` / `SHOW`），**未执行任何写操作**；
- 除目标文档 `04-2子系统手机版低代码开发skill.md` 外，**未修改仓库中的任何文件**。

---

> ## 本 SKILL 的维护要求
>
> 1. **平台实现变化时必须同步更新本文与附录 B / D / E**，重点是：`sys_lc_page_source` 的字段与唯一键、`SysLcDynamicPageServiceImpl` 的**发布同步/异步**语义与 `autoCreateMenu` 的终端范围、`sys_menu.is_mobile` 的语义、`dynamicPageGuard.js` 的设备改写与外壳选择、`MobileLayout.vue` 的底栏与 `noLayout` 判定、`sfc-generator/builder/mobile-*.js` 与 `mapping/mobile-vant.js`、`lowcode-build-service` 的产物路径模板、`views/pc/ai/write/index.vue` 的终端切换按钮、以及 `.agent/skills/` 下各技能对 `views/mobile/dynamic/` 与 `terminal_type='mobile'` 的支持情况。
> 2. **与 `01` / `02` / `03-1` / `03-2` / `04-1` / `05` 的术语、路径、表头保持一致**：页面类型统一写「平台生成页面 / 在线页面」，页面编码统一用 `page_code`，终端统一用 `terminal_type`（`pc` / `mobile`），落地路由统一以 `sys_lc_page_registry.route_path` 为准，落库统一走 `POST /api/lowcode/page/source/save`，发布统一走 `POST /api/lowcode/page/publish`。
> 3. **与《04-1》完全相同的规则一律指向它，不在本文件重复维护第二套**（§1.2 是这张分工表的汇总）；**只有手机版不同或手机版独有的规则**（终端记录、删帧、`{template_detail_page}` 替代、手机端菜单链路、移动端适配与两档走查、下游技能限制）才写进本文件。
> 4. **能力写法纪律**：任何"平台入口 / 按钮 / 端点"都必须可追溯到源码或活库；做不到就写「**当前平台无对应入口**」并给人工替代路径（附录 D 与附录 E.3 就是这两张表的汇总）。**不许写"发布是异步的""手机版菜单会自动同步""平台会自动校验"这类无法验证的表述。**
> 5. **铁律不变（只连绑定库）**：任何步骤都只能连**当前工作区绑定的 `db_{appKey}`**；细则与"怎么确定绑定库"见 **04-1 §1.3.1**。
> 6. **与 04-1 的一处已知口径分歧**：04-1 §7.3 写「发布是异步的」，本文 §9.1 已按源码核验更正为**同步**。**04-1 下次修订时应同步更正这一句**——两份文档不得长期并存两种说法。
