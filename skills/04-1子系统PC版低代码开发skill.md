# 子系统 PC 版低代码开发工作步骤与规范 · SKILL

> **一句话**：本 SKILL 规定「**子系统 PC 版低代码开发**」这一步怎么做——
> 依据本系统的《系统详细设计说明书》与已完成的 PC 版原型，把设计落成**当前平台（慧点点 / `sys_lc_*` 体系）**的平台资产：
> **① 表单和字段组件 → ② 零代码成果就绪确认 → ③ 在线页面（Vue SFC）→ ④ 数据服务（在线数据接口）→ ⑤ 菜单与权限 → ⑥ 调试、编译发布与版本回滚**；
> **只做开发，不做打包上架**（打包 / 提交 / 审核 / 分发见 `docs/子系统套件开发工作步骤和规范说明SKILL.md` §四）。
>
> **本 SKILL 属于平台的「低代码层」**，它的输入是「零代码层」的成果；后端 Java 源代码开发不属于本 SKILL。三层范式的划分见 §1.1.1。
>
> **本 SKILL 只做 PC（管理端）这一端**。①–⑤ 建出来的配置、字段、数据服务、菜单**两端共用**，因此 PC 版做完之后，手机版只是"从同一套配置里把 H5 那一端生成出来并逐项适配"——那是《子系统手机版低代码开发skill.md》的事，两个步骤**可以分开交付**：只需要 PC 版的项目做完本 SKILL 即可停下。
>
> **适用对象**：用本平台开发一个子系统（零代码 + 低代码）的开发人员、编写资产的 AI（本机编码 AI 与平台内 AI 员工）。

> ## ★ 数据库铁律：**只连「当前工作区绑定的那一个库」**（先读这一条，它覆盖全文其余内容）
>
> **本 SKILL 的开发动作要连数据库**——读元数据、扫表扫字段、把结果写回去，都是**正当且必需**的步骤。
> 但**只能连当前工作区绑定的那一个应用系统的库 `db_{appKey}`**：
> **不得**连同一台 MySQL 上**其它应用**的库，**也不得**连平台自己的 `base-ry` 库。
>
> **为什么有这么一条**：一个工作区 ↔ 一个应用系统 ↔ 一个库。低代码元数据表（`sys_lc_model_table` / `sys_lc_model_column` / `sys_lc_page_source` / `sys_lc_data_service` …）在**每个应用库里各有一份**；连错库就是把 A 子系统的字段、页面、SQL 写到 B 子系统上，**平台接口无法回滚这种污染**。
> 平台自己的口径与此完全一致：给 Agent 注入的元数据里写死 `target_db=db_{appKey}`，并注明"只连 `target_db`；禁止 `SHOW DATABASES`、禁止查 `base-ry.sys_app`"（`AgentPromptMetadataHelper`）。
>
> **怎么确定"绑定的库"**：见 §1.3.1——工作区目录名即 `appKey`，绑定的库即 `db_{appKey}`，共有三处可交叉核对。
>
> **HTTP 接口与直接 SQL 是互补关系，不是替代关系**：
> 有平台接口的动作**优先走接口**（平台会做参数校验、SQL 规范化、缓存驱逐，并留下操作日志）；
> 没有接口、或需要批量扫描 / 干跑验证时，**直连绑定库执行 SQL 是允许的实现**。
> 若某个动作确实两者都没有，本文仍会写明「**当前平台无对应入口**」并给出人工替代路径。

---

## 目录

| 章节 | 内容 |
|---|---|
| 一 | 本 SKILL 的定位与上下游（含"只开发不打包"的边界、**只连绑定库的铁律**、**开发依据清单**） |
| 二 | 术语与平台实体对照 |
| 三 | 六阶段总览与阶段门禁（含 **§3.2 平台真实操作入口与操作顺序**） |
| 四 | 输入物：从详细设计与原型里取什么 |
| 五 | 阶段一 表单和字段组件开发 |
| 六 | 阶段二 零代码成果就绪确认（原「字段集中配置与页面生成」的重新定位） |
| 七 | 阶段三 在线页面开发（Vue SFC，含 **§7.8 页面样式与观感规范（承接原型）**） |
| 八 | 阶段四 数据服务（在线数据接口）开发 |
| 九 | 阶段五 菜单与权限开发 |
| 十 | 阶段六 调试、编译发布与版本回滚 |
| 十一 | 开发完成自检与移交 |
| 十二 | 常见错误与排查 |
| 附录 A | 一页纸检查表 |
| 附录 B | 接口与表速查（当前平台） |
| 附录 C | 字段属性配置项清单（`sys_lc_model_column` 真实字段名） |
| 附录 D | 列表页操作按钮口径（**当前平台不适用**，内容留档） |
| 附录 E | 数据服务 `custom_sql` 规范（参数化 / 禁用清单 / 返回结构） |
| 附录 F | **已删除**——页面代码骨架委托平台技能 `vue-one-click-write-online`（见附录 H） |
| 附录 G | 主模块工作台开发口径（**业务模型引擎**口径） |
| 附录 H | 与当前平台技术资产的对应关系 |

---

## 一、本 SKILL 的定位与上下游

### 1.1 在六步作业中的位置

| 阶段 | 规范文档 | 产出物 | 本 SKILL 的关系 |
|---|---|---|---|
| ① 系统需求分析 | `docs/系统需求分析skill.md` | 《系统需求分析说明书》+ 四张表 | 间接输入 |
| ② 系统详细设计 | `docs/系统详细设计skill.md` | 七份设计文件（数据模型 / 页面清单 / 接口清单 / 逐页详细设计） | **本 SKILL 的直接输入** |
| ③ 系统原型开发 | `docs/系统原型开发SKILL.md` | 可双击打开的静态原型站点 | **本 SKILL 的直接输入**（代码雏形 + **观感与样式基准** + **交互规范**） |
| **④ 子系统低代码开发** | **本 SKILL** | **当前平台资产**：子系统（模块分组）/ 模型（`sys_lc_model_table`）/ 字段（`sys_lc_model_column`）/ 生成页面与在线页面（`sys_lc_page_source`）/ 数据服务（`sys_lc_data_service`）/ 菜单（`sys_menu`）/ 权限 | **本 SKILL 的范围** |
| ⑤ 打包上架 | `docs/子系统套件开发工作步骤和规范说明SKILL.md` §四 | 套件包 + 上架记录 | **不在本 SKILL 范围** |
| ⑥ 跨环境分发 | `docs/43 / 44 / 45` | 导出包 / 上传 / 安装 | **不在本 SKILL 范围** |

### 1.1.1 平台的三层开发范式，以及本 SKILL 站在哪一层

当前平台**分三层**，本 SKILL 属于第二层，**消费**第一层的成果：

| 层 | 名称 | 组成引擎 | 是否写代码 |
|---|---|---|---|
| 第一层 | **零代码开发** | 表单引擎 + 工作流引擎 + **业务模型引擎** + **模块生成页面引擎** | ❌ 实施人员全程看不到代码 |
| **第二层** | **低代码开发** | **页面在线设计开发工作台引擎** + **数据接口在线设计开发引擎** | ✅ 写前端 **Vue SFC** + **SQL** |
| 第三层 | 源代码开发 | 后端 Java 等 | ❌ **本 SKILL 不涉及** |

**对本 SKILL 的三条直接后果**：

1. **阶段二不是"本 SKILL 自己生成页面"，而是"确认零代码层已经把页面生成好了"**——生成动作发生在零代码层（§六）；
2. **阶段三、阶段四不重写代码细节**：怎么写 Vue、怎么写 SQL，**委托平台自带的技能**（见 §1.4 与本 SKILL 各阶段正文）；
3. **本 SKILL 保留的是流程位置、阶段门禁、交付物定义，以及"进入技能前准备什么、技能产出后验收什么"**。

### 1.2 "只开发不打包"的边界（★ 先看这一节）

**本 SKILL 允许做的动作**

- 建子系统（模块分组）、建模型、建字段与字段属性；
- 字段属性集中配置、生成页面 / 重新生成页面（**该动作在零代码层，本 SKILL 只做核对**，见 §六）；
- 建数据服务（定义 → 校验 / 试运行 → **保存即生效**；当前平台**没有"发布"动作**）；
- 建在线页面（定义 → 写 Vue 代码 → **编译发布**）；
- 生成菜单与功能点、角色授权与数据范围；
- ~~列表页操作按钮（工作台入口等）配置~~ → **当前平台无此配置项**（见 §9.3 与附录 D）；
- H5（手机版）那一端：不在本 SKILL 范围，见《子系统手机版低代码开发skill.md》。
- 版本查询与回滚（**仅在线页面有版本与回滚；数据服务没有**）；
- **直连当前工作区绑定的库 `db_{appKey}`**：读元数据、扫表扫列、`EXPLAIN` 干跑、把结果写回 `sys_lc_page_source.vue_source` / `sys_lc_data_service` 等（§1.3.1）。

**本 SKILL 明确不做**

| 不做 | 原因 / 去哪里做 |
|---|---|
| 套件打包、申请上架、审核、下架、升级、卸载 | 属对外发布动作，须用户明确许可；见套件 SKILL §四 |
| 导出套件包、跨环境上传 | 见 `docs/43 / 44 / 45` |
| 安装套件到其它应用 | 见 `docs/子系统套件开发工作步骤和规范说明SKILL.md` §4.3（8） |
| 修改平台引擎源码、写后端 Java 类 | 本方案要求**纯低代码开发**；引擎代码不可改 |
| 连**任何其它**数据库：别的应用的库 `db_{其它appKey}`、平台自身的 `base-ry` | 跨应用污染且**不可回滚**；见 §1.3.1。绑定的那个库**允许直连** |

> **"发布"与"打包"是两件事**：**在线页面**的**编译发布**是本 SKILL 范围内的必需动作（发布即生效、不打包不重启）；
> **数据服务没有"发布"这个概念**——保存即生效；
> **套件打包上架**才是不可逆的对外动作，不在本 SKILL 内。

### 1.3 纪律（先记住这三条）

1. **接口优先、连库受限**：有平台接口的动作走平台接口；没有接口的动作**可以直连绑定的那个库**（§1.3.1）——但**不写别的应用的库、不写 `base-ry`、不改平台工程源码**（除设计说明中明确要求的套件源码页面外）；
2. **顺序不可颠倒**：字段没定完不配集中配置 → 集中配置没保存不生成页面 → 接口没发布不编译页面；
3. **每步留痕**：每个阶段完成后给出"已完成清单 + 待确认项"，不静默改动。

> **对第 2 条的两点补充（当前平台口径）**：① 数据服务**没有"发布"动作**——`POST` / `PUT /lowcode/dataService` 保存即生效；② 当前平台**不在编译期校验页面引用的数据服务**，所以"接口没发布不编译页面"在本平台是**团队纪律**而不是平台强制（见 §3.1 与 §八）。

### 1.3.1 数据库铁律：**只连绑定库**，以及"绑定库"怎么确定

| 项 | 口径 |
|---|---|
| **允许** | **只连当前工作区绑定的那个应用系统的库 `db_{appKey}`**：读元数据（`sys_lc_model_table` / `sys_lc_model_column` / `sys_lc_page_source` / `sys_lc_data_service` / `sys_category_tree`）、扫表扫列、**执行 SQL 把结果写回去**——都是本 SKILL 的正当步骤 |
| **禁止** | ① 同一 MySQL 上**其它应用**的库 `db_{其它appKey}`；② 平台自身的 `base-ry`；③ `SHOW DATABASES` 枚举库名；④ 用超级用户账号跨库操作 |
| **为什么** | 一个工作区 ↔ 一个应用系统 ↔ 一个库；元数据表**每库各一份**，连错库＝把 A 子系统的字段 / 页面 / SQL 写进 B 子系统。这种污染**平台接口修不回来**，只能人工比对清理 |
| **平台同一口径** | 注入给 Agent 的元数据块里写死 `target_db=db_{appKey}`，并注明"只连 `target_db`；禁止 `SHOW DATABASES`、禁止查 `base-ry.sys_app`"（`AgentPromptMetadataHelper`）；校验失败提示里也写明"禁止查询 `base-ry` 主库 `sys_lc_model_table`，目标库见 `target_db`"（`AgentTaskQueueManager`） |
| **账号纪律** | 用**只对该 schema 授权**的账号：写权限只收敛到 `sys_lc_page_source` / `sys_lc_data_service` / `sys_lc_component`，不给 `DROP` / `ALTER` / `GRANT`；超级用户凭据留在宿主机（平台部署建议原文见 `deploy/ai-agent/README.md`） |

**"绑定的库"由三处确定（任取其一，另两处核对）**

| # | 依据 | 怎么读 |
|---|---|---|
| 1 | **工作区目录名 = `appKey`** | 平台 `POST /integration/launch` 只接受 `^[A-Za-z0-9_-]{1,64}$` 的 `appKey`，并解析到 `<工作区根>/<appKey>`；目录名即 `appKey`，绑定库即 `db_{appKey}` |
| 2 | **工作区项目清单 `.dsh-project.json` 的 `isolation.database`** | 工作区根下 `.dsh-project.json` 里，`isolation.database` 由平台在 `POST /integration/launch` 时下发；平台未下发时按 `db_<目录名>` 兜底 |
| 3 | **平台注入的元数据 `target_db`** | 平台 CLI 任务（在线模式）的提示词里直接给 `target_db=db_{appKey}` 与 `X-App-Id: {appKey}` |
| 核对 | **连上后自检（必做）** | `SELECT table_name FROM information_schema.tables WHERE table_schema = database()` 得到的表集合，必须与 `GET /api/lc/model/table/page`（带 `X-App-Id: {appKey}`）返回的模型一致；不一致说明**连错库**，立即断开 |

> **部署前提**：工作台装着一道**数据库绑定守卫**（`packages/workspace/project-scaffold` 的 `enforceDatabaseBinding`，默认开）。它从工作区自己的 `.dsh-project.json` 读出绑定库，**只放行"点名了该库、且没有点名别的库"的命令**；命名别的库、`SHOW DATABASES`、或一个库名都没点（裸 `mysql`）都会被拒绝，读不到绑定则一律拒绝。
> 这与本 SKILL 的口径**完全一致**，**不要关闭它**。
> 因此每条 `mysql` / `mysqldump` 调用都必须**显式点名绑定库**，例如 `mysql db_{appKey} -e "…"`；想省掉库名、或顺手连别的库，都会被直接拒绝。
>
> **怎么选：接口还是 SQL**——有平台接口的动作**优先走接口**（平台做校验 / 规范化 / 缓存驱逐 + 留操作日志）；接口不存在、要批量扫描、要 `EXPLAIN` 干跑、要一次改多行时**走绑定库 SQL**。每条步骤在本文里都写明了走哪条。

### 1.4 与其它文档 / 技能的关系

**本项目内的流程文档**

| 文档 | 职责 |
|---|---|
| **本 SKILL** | **开发阶段**的作业规范：六阶段怎么做、每个动作的真实入口、配置口径、门禁与自检 |
| `docs/子系统套件开发工作步骤和规范说明SKILL.md` | 子系统套件三阶段总纲（含打包上架）；本 SKILL 是它在低代码开发环节的展开 |
| `docs/系统详细设计skill.md` | 数据模型、页面清单与页面类型分配表、数据服务清单、逐页详细设计 |
| `docs/系统原型开发SKILL.md` | 原型代码与转换缝；**其 §12 与附录 H 是页面观感与样式的权威口径**；**本 SKILL 的在线页面直接由原型转换而来，落地后必须与原型观感一致**（§7.8） |
| `docs/46-系统开发实施方案-操作步骤说明.md` | 实施方案 S1~S13 逐步操作 |



> **入口写法**：本文所有入口一律写成 `/app/{appKey}/...` 模板。两份操作说明里的实机例子是
> `http://localhost:81/app/q6frof/ai/assist`、`http://localhost:81/app/fs5s5c/ai/write/{pageId}`、`http://localhost:81/app/fs5s5c/lowCode/workPortal`——
> `q6frof` / `fs5s5c` 是**示例应用**，`localhost:81` 是**示例端口**，**都随部署而变**，照抄会打不开。

**当前平台自带的低代码技能（本 SKILL 的委托对象）**

平台在 `.agent/skills/` 下自带 **8 个低代码相关技能**。本 SKILL **不重写**它们覆盖的代码细节，只规定"何时进入、带什么进去、出来怎么验收"：

| 技能 | 模式 | 本 SKILL 委托给它的环节 |
|---|---|---|
| `vue-one-click-write-online` | 在线 CLI | **§7.2 新建在线页面**的 Vue 编写（含权威代码骨架，故附录 F 已删除） |
| `lowcode-static-to-dynamic` | 在线 CLI | **§7.2 已有页面改造**（＝POC 手册的"半独立低代码开发"） |
| `vue-page-optimize-online` | 在线 | **§7.2 页面优化**（＝POC 手册的"继承式低代码开发"） |
| `data-service-sql-write` | 通用 | **§8.2 编写 `custom_sql`**（其 G4 干跑＝连 `target_db` 干跑，**本 SKILL 允许**，见 §8.10） |
| `vue-one-click-write` | 本地 AI IDE | **§7.2 新建页面**的本地模式：DSH 自己查绑定库、自己落库 |
| `vue-static-to-dynamic` | 本地 AI IDE | 同上（改造已有页面） |
| `vue-static-to-data-service` | 本地 AI IDE | Mock 转数据服务（可作为 §8 的参考） |
| `vue-page-realization` | 本地 AI IDE | ❌ **不用**：它生成 Java 后端代码，与本方案"纯低代码"矛盾 |

> **技能的产出是"工作区文件"**（`huidiandian-ui/src/views/pc/dynamic/<folder>/<page_code>.vue` 与 `dataServiceSql/<code>.sql`）；**它不落库**——落库与发布是 §七 / §八 / §十 的下一步。
> **平台仓库检出只在一种情况下需要**：开发机上依赖"本地源码优先"免发布调试时（`D:\idea_pro\newhdd\huidiandian-ui\…`）。**生产/容器化环境没有这个检出，也不需要**：页面一律经 `POST /api/lowcode/page/source/save` 落库、`POST /api/lowcode/page/publish` 发布，产物由平台写进 `modules/`。
> 落库两条路：**① 平台接口（首选，凭据见 §1.5）**；**② 直连绑定库**执行等价 SQL——仅当接口不可用时的兜底，**且发布仍必须走接口**（§1.3.1、§10.3）。

### 1.5 平台凭据与续期（DSH 侧口径）

低代码与零代码的写操作都走平台接口，而接口带 `@PreAuthorize`，因此**每次作业都需要一个平台令牌**。口径如下（**账号密码不要进提示词、不要进提交物**）：

| 事项 | 做法 |
|---|---|
| 凭据来源 | 部署方注入 DSH 进程的 `DSH_PLATFORM_ACCOUNTS`（JSON 数组，**每个平台一条** `{name,url,account,password,dialect}`，进 `project-scaffold` 配置 `platformAccounts`）；**不要写进 skill、提示词或仓库** |
| Agent 怎么拿到令牌 | **不用自己登录**：平台点「应用开发」→ DSH 的 `POST /integration/launch` 逐个登录已配置平台，并把令牌写进工作区 **`.dsh-platform/tokens.json`**（权限 600，同目录 `.gitignore` 为 `*`）；**每个平台一条**：`{url, header, scheme, accessToken, refreshToken, obtainedAt}` |
| 怎么调用 | 读 `tokens.json` 里**本平台那条**的 `accessToken` + `header` + `scheme`：慧点点（`dialect: "ruoyi"`）→ `Authorization: Bearer {accessToken}`；LiteAdmin（`dialect: "smart-admin"`）→ `token: {accessToken}`（`scheme` 为空）。别把两个平台的令牌用混 |
| 为什么读不到密码 | Agent 执行命令的 shell 拿到的是**清洗过的环境**（`*PASSWORD*` / `*TOKEN*` / `*KEY*` / 全部 `DSH_*` 名字被丢弃），密码**故意不到达 Agent**；它只需要工作区里那份短期令牌 |
| 续期 | 慧点点：JWT 过期但会话有效时响应头回 `X-New-Access-Token`，否则 `POST {url}/auth/refresh`（带 `refreshToken`）换新；LiteAdmin 没有续期接口，等下次 launch 重新登录 |
| 令牌纪律 | **不要把令牌打印出来**（`cat`/日志/回显都会把令牌写进会话记录），用 `jq -r '.huididandian.accessToken' …` 取值到变量即可；不要把 `tokens.json` 复制出工作区 |
| 账号权限 | 只授开发所需权限码：`lowcode:model:*`、`lowcode:dataService:*`、`lowcode:dynamicPage:*`、`lowcode:workbench:*`、`lowcode:workPortal:*`、`flow:*`、`ai:assist:*`；**不要给超管** |
| 子应用 | 端点大多有 `/{appKey}/...` 变体，`appKey` 即工作区目录名（§1.3.1） |

> 生产与开发机口径相同，**唯一差别是"本地源码优先"那条免发布调试通道在生产不存在**（前端是构建产物，`import.meta.glob` 在构建期固化）——所以生产上页面必须"落库 + 发布"才能在浏览器看到（§10.3）。

---

## 二、术语与平台实体对照

| 本 SKILL 用词 | 当前平台实体 | 说明 |
|---|---|---|
| **应用系统** | `sys_app`（`app_key`） | 顶层边界。每个子应用有自己的库（`db_{appKey}`）、自己的工作区与 `X-App-Id` |
| **子系统** | `sys_category_tree` 中 **`category_type='module_type'`** 的节点——即**模块分组**；模型通过 `sys_lc_model_table.category_id` 指向它 | 另有 `sys_lc_subsystem` 表承载子系统元数据（`subsystem_name` / `category_id` / `functional_module` / `summary`）。**本 SKILL 不打包，但仍按子系统边界组织资产** |
| **模块（表单）** | `sys_lc_model_table` | 一条记录 = 一张物理表，命名 `lc_*`（**无 `f_` 前缀**） |
| **字段组件** | `sys_lc_model_column` | 物理列**无 `f_` 前缀**；控件类型看 `component_type`，映射见 `pc-element.js` |
| 关联字段 / 数据行关联 | `sys_lc_model_column`（`component_type='input-relate'`）+ 关系数据存 `sys_lc_data_relation` | 关联字段**同时**会产生一个物理列（见 §5.5.2（7）） |
| **生成页面**（零代码层产物） | `sys_lc_page_source` 中 `page_type` 为 `list` / `form` / `workbench` 的记录 | 由零代码层「生成默认页面」产出；**本 SKILL 只核对与接手改造**（§六） |
| **在线页面** | `sys_lc_page_source`（`vue_source`）+ `sys_lc_page_version`（版本与产物路径）+ `sys_lc_page_registry`（路由） | **一拆三**；代码形态是 **Vue SFC** |
| **数据服务（在线接口）** | `sys_lc_data_service`（`custom_sql`） | 草稿 `sys_lc_data_service_draft`，日志 `sys_lc_data_service_log`；**无"发布"概念，保存即生效** |
| **数据字典** | `sys_category_tree` 中 `category_type = {表名}_{字段名}` 的节点 | **字段级候选项**；与"模块分组"共用一张表，但语义和 `category_type` 完全不同（见 §2.2） |
| 字段白名单 | `sys_lc_model_column` | 在线模式下由平台以【元数据已注入】块注入提示词（`AgentPromptMetadataHelper`）；DSH 自己作业时**可直连绑定库读该表补齐**（§1.3.1）。平台在线管道里的"编写阶段零查库"是**那条管道的纪律**，不是本 SKILL 的禁令 |
| 控件映射 | `huidiandian-ui/src/utils/sfc-generator/mapping/pc-element.js` | 按 `component_type` 对照 Element Plus 组件 |
| 页面落盘路径 | `huidiandian-ui/src/views/pc/dynamic/<folder>/<page_code>.vue` | `<folder>` = 模型表名或 `page_category` |
| 数据服务运行路径 | `POST/GET /api/lc/data-service/{code}`（另有 `/{appKey}/{code}`、`GET /{code}/config`） | 旧技能的 `/lc-api/{apiCode}` **不存在** |
| 在线页面运行路径 | `sys_lc_page_registry.route_path` = `/dynamic/{模型表名或page_category}/{pageCode}`（手机端加 `/mobile` 前缀） | 旧技能的 `/lc-page/{pageCode}` **不存在**；`/app/{appKey}` 前缀在路由守卫中被剥离（`dynamicPageGuard.js:177`），带不带前缀都能命中 |
| 套件编码 | `{开发者编码}.{套件名}` | 打包上架用；**本 SKILL 不做** |

### 2.1 命名规则（开发期建议）

原技能强制的 `{套件名}.{页面}` / `{套件名}.{模块}.{动作}` 命名空间，在当前平台**没有强制约束**。平台默认生成的页面直接叫 `list` / `form`（见 §6.4）。本 SKILL 的建议：

| 对象 | 规则 | 示例 |
|---|---|---|
| 子系统（模块分组）名称 | 中文显示名，避免与他人同名 | `设备巡检` |
| 模型名称（`module_name`） | 中文，末尾**不带"表""模块"** | `巡检记录` |
| 物理表名（`table_name`） | `lc_` + 语义（平台既有约定） | `lc_sbjl` / `lc_device_check` |
| 业务列（`column_name`） | 小写下划线，**不加前缀** | `device_name` / `check_time` |
| 在线页面编码（`page_code`） | 平台生成的默认页固定 `list` / `form`；自定义页用 `{表名}_{语义}` | `sbjl_workbench` |
| 数据服务编码（`code`） | `{表名}_{动作}`，全系统唯一 | `lc_device_check_list` |
| 菜单 `path` | 平台发布时自动写为 `route_path`（`/dynamic/...`），**不要手工改成 `/suite/...`** | `/dynamic/lc_device_check/list` |

### 2.2 `sys_category_tree` 是**多用途**树表——必须分清用途

`sys_category_tree` **不是**"子系统表"，也**不是**单纯的"分类树"。它按 `category_type` 承载**四种完全不同的用途**：

| `category_type` | 用途 | 谁在写 | 本 SKILL 怎么用 |
|---|---|---|---|
| `module_type` | **模块分组**（本 SKILL 语境下的"子系统"） | 零代码层 / `POST /system/categoryTree` | 作为模型的分组，`sys_lc_model_table.category_id` 指向它 |
| `page_func_type` | **页面功能类型字典** | 平台预置 | 模型生成页面时给 `sys_lc_page_source.page_function_type` 取值。已知节点见下表 |
| `module_column_type` | **字段分类**（"各模块类别字段分类"） | 平台在建选择类字段时自动建（`initModelCategoryTree`） | 只是数据字典项的分组父节点，开发时**不要手工维护** |
| `{表名}_{字段名}` | **字段级数据字典候选项** | 平台 / 配置页 | 选择类字段的候选项来源（§2.3） |

**`page_func_type` 已知节点**（`LowCodeConstants` 与 `sys_category_tree` 预置数据一致）：

| `node_value` | 含义 | 预置 ID |
|---|---|---|
| `manage` | 数据管理（列表页） | 2245 |
| `data_detail` | 数据详情（表单 / 详情页） | 2243 |
| `portal` | 门户 | 2244 |
| `workbench` | 工作台 | 2246 |
| `business_role` | 业务角色 | 2240 |
| `data_visualization` | 数据可视化 | 2241 |
| `flow_audit` | 流程审批 | 2242 |

> **写作纪律**：提到这张表时**必须带 `category_type`**，不能笼统写"分类树"或"子系统"。见 §六与 §十二的常见错误。

### 2.3 数据字典（`sys_category_tree` 的字段级用法）

- **用途**：为选择类字段提供候选项，`category_type = {表名}_{字段名}`（例：`lc_tzgg_urgency`）；
- **读取接口**：`GET /system/categoryTree/list`、`GET /system/categoryTree/tree`、`GET /system/categoryTree/{id}`；
- **前端取值口径**：**展示 `item.label`、绑定 `item.id`**（`pc-element.js` 里 `el-select` 一律 `:key="item.id" :label="item.label" :value="item.id"`）；列表里用 `getLabel(options, value)` 转文本，**禁止直接显示 id**；
- **SQL 取值口径**：需要显示字典名称时 `LEFT JOIN sys_category_tree` 取 `node_name`，别名约定为 `字段名 + Name`；
- **JOIN 硬约束（CRITICAL）**：`LEFT JOIN sys_category_tree` 的 `ON` **必须同时**匹配联接键与 `category_type`，否则会跨分类串数据：

  ```sql
  LEFT JOIN sys_category_tree cat
         ON cat.id = t.urgency AND cat.category_type = 'lc_tzgg_urgency'
  ```

  例：`ON cat.id = t.urgency AND cat.category_type = 'lc_tzgg_urgency'`。缺 `category_type` 会跨分类串数据（平台自带技能 `vue-one-click-write-online` 与 `lowcode-static-to-dynamic` 都把这条列为 CRITICAL）。

---

## 三、六阶段总览与阶段门禁

```
《系统详细设计说明书》+ 逐页详细设计 + 原型站点
        │
        ├── 第一层（零代码）先行产出 ─────────────────────────────┐
        │   表单引擎 / 页面生成引擎 / 业务模型引擎 / 工作流引擎      │
        │   · 模型 + 字段            → sys_lc_model_table/column   │
        │   · 「生成默认页面」        → sys_lc_page_source(list/form)│
        │   · 业务模型引擎「生成」    → 页面 + 数据服务             │
        └───────────────────────────────────────────────────────┘
        │
① 表单和字段组件开发 ───────────────► sys_lc_model_table / sys_lc_model_column
   · 建模块 → 建字段 → 加关联字段（主模块）→ 参数化 SQL 自检
        │  门禁：模块齐全、主/子已判定、无空模块、字段顺序与类型合规
        ▼
② 零代码成果就绪确认 ───────────────► 核对 sys_lc_page_source(list/form/workbench)
   · 核对该模块的生成页面是否已存在、page_type 是否齐、vue_source 是否非空
        │  门禁：列表页与表单页都已存在；业务模型引擎产物（若有）已生成
        ▼
③ 在线页面开发 ────────────────────► sys_lc_page_source（vue_source，Vue SFC）
   · 定义页面 → 写 Vue（委托技能）→ POST source/save → 发布
        │  门禁：发布成功且 module_path 已写入；引用的数据服务都已存在
        ▼
④ 数据服务开发 ────────────────────► sys_lc_data_service（type=2 自定义 SQL）
   · 定义 → 校验 → 试运行 → 保存即生效
        │  门禁：每个页面引用的数据服务都已保存且试运行成功；SQL 通过纪律自检
        ▼
⑤ 菜单与权限开发 ──────────────────► sys_menu / sys_role_menu / 模型与数据范围
   · 发布链路自动建菜单 → 补功能点 → 角色授权 → 数据范围
        │  门禁：菜单可达、权限点生效
        ▼
⑥ 调试、编译发布与版本回滚 ────────► sys_lc_page_version / sys_lc_page_registry
   · 逐页调试 → 编译发布 → （必要时）回滚
        │  门禁：开发完成自检全绿 + 逐页抽样验证通过
        ▼
[移交：工作总结 + 提醒用户做功能测试]     ← 本 SKILL 到此结束
```

### 3.1 顺序硬约束

| # | 约束 | 强度 | 依据 |
|---|---|---|---|
| 1 | **先字段后生成页面** | **平台强制**（软） | 零代码层的生成器按 `sys_lc_model_column` 的字段属性产出页面；字段没定完就生成，后面改字段要重新生成全部页面 |
| 2 | **先数据服务后页面** | **团队纪律，平台不拦** | 当前平台**不在编译期校验页面引用的数据服务是否存在**（已核验：`SysLcDynamicPageServiceImpl` 的发布链路只做构建与路由注册）。旧技能写的"接口未发布页面编译必失败"**在本平台不成立** |
| 3 | **先集中配置后生成页面** | ⚠️ 改为"先字段后生成页面" | 当前平台没有独立的"集中配置"入口，字段属性**就是** `sys_lc_model_column` 的列（§6.3） |
| 4 | **先他表页面后关联字段** | ⚠️ **在本平台未获证实** | 全仓检索未找到"该他表还没有生成页面"这一提示或等价校验；该说法只出现在文档里。**本 SKILL 不把它列为硬约束**，只作为"建议先建好他表页面"的做法 |
| 5 | **只连绑定库** | **本 SKILL 级硬约束** | 一工作区 ↔ 一应用 ↔ 一库；连错库的污染平台修不回来。见 §1.3.1 |

### 3.2 平台的真实操作入口与操作顺序（★ 照这条走）

平台自己提供的按钮顺序就是作业顺序。**每个 AI 按钮都是同一个机制**：取提示词模板 → 填变量 → 提交大模型 → 按返回内容回填**绑定库**里的数据；模板库在 `/app/{appKey}/ai/prompt`（`GET /ai/prompt/list`）。

| 阶段 | 平台入口（`{appKey}` 随部署变） | 页面上的按钮 → 它写入什么 |
|---|---|---|
| 零代码：子系统 / 模块 / 字段 | `/app/{appKey}/ai/assist` 左侧「1、推荐子系统」「2、推荐模块」「3、推荐字段」 | ①「请重新推荐子系统」→ 写子系统与模块；②「智能调整模块」→ 为当前子系统加模块；③「智能调整模块字段」/「请生成"X"的字段」→ 写字段、数据字典项与字段属性 |
| 零代码：表单与页面 | 表单管理 `/app/{appKey}/lowCode/modelList`；字段配置 `/app/{appKey}/columns/model/column/{modelId}`；可视化字段维护 `/app/{appKey}/columns/model/visualColumn/{modelId}`；生成页面 `/app/{appKey}/lowCode/dynamicPage?modelId={modelId}` | 「生成默认页面」→ 该模块的 `list` + `form` 页面（前端 SFC 生成器，§6.4） |
| 零代码：工作门户 / 工作台**概要设计** | `/app/{appKey}/ai/assist` →「4、推荐页面」→ 子系统节点「门户工作台」 | ① 按需求与模块字段分析业务角色；② 每个角色一条"页面名称 + 页面类型（工作门户 / 工作台）+ 主模块 + 功能简介"；③ 写入 `/lowCode/workPortal` 与 `/lowCode/workbench` 两张配置表 |
| 零代码：工作门户 / 工作台**详细设计 + 生成** | `/app/{appKey}/lowCode/workPortal`、`/app/{appKey}/lowCode/workbench` | 「自动配置」（手册写「自动编写」）补全详细配置 → 「生成」/「生成页面」→ 页面 + 数据服务，并自动编译发布 |
| 零代码：子系统详情操作页 | `/app/{appKey}/ai/assist` →「4、推荐页面」→ 子系统节点「详情操作」 | 按需求说明与各模块表结构，为每个业务角色推荐**详情操作页**（数据聚合 / 功能聚合 / 大屏 / 统计图表），后续按详细设计写前端与数据接口 |
| 低代码：页面设计 → 写码 → 数据接口 | `/app/{appKey}/ai/write/{pageId}`（示例 `/app/fs5s5c/ai/write/362259429137190912`） | 四个入口：**CLI 一键编写**（新建）、**CLI 静态转动态**（已有静态页改造）、**CLI 优化页面**（已写页优化）——三个在「CLI Agent」下拉里；**数据接口**是页面页签（在线写 SQL 存数据服务） |
| 权限与角色门户 | `/app/{appKey}/system/role` | 角色操作列「智配权限」→ AI 分配功能权限；「工作门户」→ 配置 +「自动配置」→「生成工作门户」→ 该角色的门户页面 + 数据服务 |

**三种低代码模式 ↔ 三个 CLI 按钮**（POC 手册 §3.2–3.4 的口径，与 §7.2 的选择依据一致）：

| 模式 | 用哪个按钮 / 技能 | 什么时候用 |
|---|---|---|
| **继承式** | CLI 优化页面（`vue-page-optimize-online`） | 在**页面生成引擎**产出的默认页上做二次开发（这类页面没有完整需求说明） |
| **独立** | CLI 一键编写（`vue-one-click-write-online`） | 页面来自**页面设计引擎**、有完整需求说明 |
| **半独立** | CLI 静态转动态（`lowcode-static-to-dynamic`） | 先出静态页确认观感，再增量改造；**禁止整页重写、禁止改布局样式** |

> **操作说明里的两处写法与源码不一致，以运行中的页面为准**（写作时照抄会踩坑）：
> ① 操作说明写 `/app/fs5s5c/lowcode/dynamicPage`（小写 `lowcode`），而种子菜单里「低代码」分组的 `path` 是 **`lowCode`**（`sql/base-ry.sql` 的 `sys_menu` id=5），其下才是 `dynamicPage`——两处大小写都出现过，**以 `GET /system/menu/list` 查到的实际 `path` 为准**；
> ② 操作说明写工作门户 / 工作台配置页点「自动编写」，当前前端代码里的按钮文案是「**自动配置**」（`workPortal/index.vue` / `workbench/index.vue`）——指同一个动作。
> 另：`/lowCode/workPortal` 与 `/lowCode/workbench` 这两条菜单**不在种子 SQL 里**（属按应用配置的菜单），核对时同样用 `GET /system/menu/list`。

---

## 四、输入物：从详细设计与原型里取什么

| 输入 | 取什么 | 自检 |
|---|---|---|
| `02-详细设计/数据模型（表结构）.md` | 表清单、每表字段（中文名 / 物理名 / 组件类型 / 数据类型 / 必填 / 唯一 / 列表 / 查询 / 选项 / 关联） | 每个字段都能在字段配置页的组件面板找到对应 `component_type` |
| `02-详细设计/模块关联设计.md` | 主模块与子模块、关联字段、一对一 / 一对多、`relate_type` / `select_limit` / `tab_display` / `relate_search` | 关联方向唯一（只在主模块加） |
| `02-详细设计/页面清单与页面类型分配表.md` | 每一页的 `page_code` / 子系统 / 模型 / 终端 / **页面类型** / 是否生成菜单 / 入口来源 | 无"待定"；每页有页面类型 |
| `02-详细设计/页面详细设计/{pageCode}.md` | 生成页面：表单属性 + 字段组件属性；在线页面：**布局 + 功能 + 数据服务（≥200 字）** | 生成页面的配置逐字段齐全；在线页面的数据服务逐个列出 |
| `02-详细设计/数据服务清单.md` | 每个 `code` / 名称 / 参数 / SQL 草稿 / 返回字段 / 是否需要鉴权 | 字段名来自模型字段清单（`GET /api/lc/model/column/listWithParam`）；SQL 参数化 |
| `02-详细设计/菜单与权限设计.md` | 菜单树（目录 / 菜单 / 按钮）、功能点、角色授权、数据范围 | 菜单 `path` **不写死**，以平台发布时生成的 `route_path` 为准 |
| `03-前端页面代码/`（原型） | 在线页面的 HTML/CSS/JS、转换缝、页顶的数据服务引用注释 | 缝齐全、无空按钮 |
| `03-前端页面代码/` 的**页面观感与样式** | **每页 `<style>` 末尾的《原型基础样式表》**（= 原型 SKILL 附录 H）、列表页的三段式结构、表单的左右结构、页签 / 状态标签 / 胶囊开关的写法 | 样式表与原型逐字一致；落地后观感不得走样（见 §7.8） |
| `03-前端页面代码/` 的**交互规范** | 列表页「**勾选 → 点亮 → 点击**」的按钮组交互、模态的关闭路径、查询 / 重置 / 高级查询、分页与列设置 | 无空按钮；按钮点亮规则正确（见 §7.8（3）） |
| `01-需求分析/系统需求分析说明书.md` | 系统名称、角色、业务流程（决定菜单组织与角色授权） | 四张表齐全 |

**输入自检不通过时的处置**：回详细设计阶段补齐，**不要边开发边临时决定字段或接口**——那是返工的根源。

**怎么把详细设计核对到库里**（两条都可，接口优先；见 §1.3.1）：

| 目的 | 接口路径（优先） | 绑定库 SQL 路径（批量 / 全量扫描时用） | 成功判据 |
|---|---|---|---|
| 核对表清单与顺序 | `GET /api/lc/model/table/page`（带 `X-App-Id: {appKey}`） | `SELECT id, table_name, module_name, category_id FROM sys_lc_model_table WHERE del_flag='0' ORDER BY create_time` | 两边的表名集合一致 |
| 核对字段清单与属性 | `GET /api/lc/model/column/listWithParam?tableId={模型ID}` | `SELECT column_name, column_comment, component_type, sort_order, is_required, is_list, is_query FROM sys_lc_model_column WHERE table_id={模型ID} AND del_flag='0' ORDER BY sort_order` | 设计文档里每个字段都在结果里且属性一致 |
| 核对物理列是否真的建了 | —— | `SHOW COLUMNS FROM lc_xxx` | 列名与 `sys_lc_model_column` 一一对应 |

---

## 五、阶段一 表单和字段组件开发

### 5.1 开发步骤

```
0. 平台真实入口：/app/{appKey}/ai/assist 的「1、推荐子系统」→「2、推荐模块」→「3、推荐字段」
   （点按钮 → 提示词模板 → AI → 回填绑定库）；以下是本阶段要落实的内容与自检口径
1. 建子系统（模块分组，category_type='module_type'）
2. 建模型（表单）——按详细设计的模块清单与顺序
3. 逐个模型建字段（component_type + 中文名 column_comment + 物理名 column_name + 属性）
4. 主模块加关联字段（component_type='input-relate'）并配 relate / relate_type / select_limit / tab_display
5. 每个模型自检：字段齐全、顺序合规、无空模型
```

> **"AI 推荐"与"逐项核对"不是二选一**：AI 按钮负责从需求一次铺开模型与字段，本 SKILL 的阶段一负责把它们**核对到设计文档与库里**。
> 核对数据源优先用接口，批量扫描直接读**绑定库**的 `sys_lc_model_table` / `sys_lc_model_column`（§四的两条路径表）。

> **注意副作用**：`POST /api/lc/model/table` **会真的执行 `CREATE TABLE`**；`POST /api/lc/model/column` **会真的执行 `ADD COLUMN`**（`SysLcModelTableMapper.createPhysicalTable` / `SysLcModelColumnMapper.addPhysicalColumn`）。也就是说，**建模型/建字段这一步本身就是 DDL**，没有"草稿"状态，建了就是建了。

### 5.2 操作入口与接口

| 动作 | 入口 | 接口 |
|---|---|---|
| 子系统（模块分组）清单 / 增 / 改 / 删 / 批量保存 | AI 助手 `/app/{appKey}/ai/assist`「1、推荐子系统」（**请重新推荐子系统**）的分类树，即 `category_type='module_type'` 的那棵树 | `GET /system/categoryTree/list`、`GET /system/categoryTree/tree`、`POST /system/categoryTree`、`PUT /system/categoryTree`、`DELETE /system/categoryTree/{id}`、`POST /system/categoryTree/batchSave` |
| 用 AI 一次铺开模块 / 字段 | `/app/{appKey}/ai/assist`「2、推荐模块」（**智能调整模块**）、「3、推荐字段」（**智能调整模块字段** / **请生成"X"的字段**） | 提示词模板 → AI → 回填绑定库；模板库 `/app/{appKey}/ai/prompt`（`GET /ai/prompt/list`） |
| 子系统元数据（`sys_lc_subsystem`） | 子系统详情页 | `GET /lowcode/subsystem/list`、`GET /lowcode/subsystem/{id}`、`POST /lowcode/subsystem`、`PUT /lowcode/subsystem`、`DELETE /lowcode/subsystem/{ids}` |
| 模型分页 / 详情 / 新建 / 修改 / 删除 | 表单管理 `/app/{appKey}/lowCode/modelList` | `GET /api/lc/model/table/page`、`GET /api/lc/model/table/{id}`、`POST /api/lc/model/table`、`PUT /api/lc/model/table`、`DELETE /api/lc/model/table/{id}?isPhysical=` |
| 批量新增 / 修改模型 | 表单管理 | `POST /api/lc/model/table/batchUpdate` |
| 字段分页 / 清单 / 详情 | 字段配置页 `/app/{appKey}/columns/model/column/{modelId}` | `GET /api/lc/model/column/page`、`GET /api/lc/model/column/listWithParam`、`GET /api/lc/model/column/{id}` |
| 字段新建 / 修改 / 批量保存 / 排序 / 删除 | 字段配置页 / 可视化字段维护 `/app/{appKey}/columns/model/visualColumn/{modelId}` | `POST /api/lc/model/column`、`PUT /api/lc/model/column`、`POST /api/lc/model/column/batchSave`、`PUT /api/lc/model/column/sort`、`DELETE /api/lc/model/column/{id}?isPhysical=` |
| 字段配置读取 / 业务字段简表 | 字段配置页 | `GET /api/lc/model/column/getConfig`、`GET /api/lc/model/column/businessSimple` |
| **元数据批量核对（表 / 字段 / 物理列）** | 无页面（命令行） | **绑定库 SQL**：`sys_lc_model_table` / `sys_lc_model_column` / `SHOW COLUMNS FROM lc_xxx`（§1.3.1）。批量扫描比逐条调接口快，且能一次拿到 `sort_order` / `is_*` 全量属性 |
| **模块字段齐备性校验** | ❌ **当前平台无对应入口** | 原技能的 `/ai/system-asset/module-field-check` **不存在**。改为 §5.6 的自检清单，数据源是 `GET /api/lc/model/column/listWithParam` **或**绑定库里的 `sys_lc_model_column` |
| 模型复制 / 批量删除 | ❌ **当前平台无对应入口** | 只能逐个建 / 逐个 `DELETE /api/lc/model/table/{id}` |

> **`isPhysical` 语义**：删除模型 / 字段时的 `?isPhysical=true` 表示**真的 `DROP TABLE` / `DROP COLUMN`**；默认 `false` 只做逻辑删除（`del_flag='2'`）。默认值就是 `false`——**不要顺手传 `true`**。
> 另：**被其它模型关联着的表不允许物理删除**（`SysLcModelServiceImpl:512` 会抛"该模型表被以下模型关联，不能物理删除"）。

> **权限**：以上写接口全部带 `@PreAuthorize`，需要 `lowcode:model:add` / `lowcode:model:edit` / `lowcode:model:remove` 等权限码。调用方必须带具备该权限的身份（见 §9.2）。

> **建模型 / 建字段为什么不建议用裸 SQL 代替接口**：`POST /api/lc/model/table` 与 `POST /api/lc/model/column` 是**一次事务里同时写元数据行 + 执行 `CREATE TABLE` / `ADD COLUMN`**（`SysLcModelTableMapper.createPhysicalTable` / `SysLcModelColumnMapper.addPhysicalColumn`）。
> 用裸 SQL 只改 `sys_lc_model_column` **不会**建物理列，只建物理列**不会**写元数据——两边必须同时对齐才有效。**所以这一步走接口；直连绑定库只用于"读"和"核对"**（§1.3.1 的"接口优先"原则）。

### 5.3 表单（模块）开发规范

1. 每个模块对应**一张业务表**；模块名称末尾**不出现"表""模块"**；
2. 子系统的模块要**齐全**，覆盖需求里的全部业务动作；
3. 模块顺序按**业务流程执行先后**排，**主模块排第一**（方便按顺序添加模块）；
4. **不重复设计平台底座已有模块**：用户、部门、角色、权限、日志、审核流程、数据字典、表单管理、模板管理；
5. **不留空模块**：任何模块都必须有字段——空模块出不了页面，也永远不可能有页面。

### 5.4 字段组件开发规范

#### 5.4.1 字段排序（三条共同决定）

1. 各字段在实际业务场景中的**重要程度**；
2. 各字段操作的**先后顺序**；
3. 各字段的**类型**。

> **富文本字段一般排在最后**；多行文本同理排在偏后位置。
> **编号 / 编码类字段**通常排在**名称类字段之后**；**选项少于 4 个的选择类字段**（如性别）**不能放在选择类字段的第一顺位**。

（排序落库字段：`sys_lc_model_column.sort_order`，调整接口 `PUT /api/lc/model/column/sort`。）

#### 5.4.2 类型与长度选型（平台既有组件，不得凭空造组件）

| 场景 | 选用组件（`component_type`） |
|---|---|
| 文本 ≤ 100 字 | 文本（单行）`input` |
| 文本 > 100 字 | **多行文本** `textarea` |
| 文本 > 200 字 / 带格式 | **富文本** `editor`（排最后） |
| 枚举 | `select` / `radio` / `checkbox` / `checkbox-group`（**节点 < 4 个的数据字典字段不做左树**） |
| 组织 | 所属部门 / 单位（`relate-dept`，注意数据范围） |
| 多媒体 | 上传（`upload` / `image-upload` / `audio` / `video`） |
| 时间 | `date-picker` / `datetime` / 日期范围 / 时间区间 |
| 跨模块 | 相关字段（`input-relate`），见 §5.5 |

> **组件类型以 `huidiandian-ui/src/utils/sfc-generator/mapping/pc-element.js` 的键为准**。上表是常用项，不是全集。
> **选项类字段的数据源**也在这里配：`option_type = 'text'`（手工填 `options`，物理列用 `VARCHAR`）或 `option_type = 'remote'`（挂数据字典分类树，物理列按组件默认类型）。

#### 5.4.3 字段物理名与平台自带列（★ 已按当前平台校正）

> **校正说明**：原技能写的"物理名统一 `f_` 前缀"与"平台自动带 10 个基础字段（含 `deleted_flag`）"，面向的是**另一代平台**。
> 下表的依据是当前平台的建表模板与业务表实形态：`SysLcModelTableMapper.xml` 的 `createPhysicalTable`、`sql/init.sql` 中的业务表 `lc_nrfb`。

**物理名**：业务列**不加任何前缀**，直接用小写下划线语义名（`device_name` / `check_time`）。
`sys_lc_model_column.column_name` 写什么，物理列就叫什么。

**平台建表模板自带的 12 个列**（新建模型即有，**不要重复设计**）：

| 列 | 类型 | 含义 |
|---|---|---|
| `id` | bigint | 主键。**雪花 ID，无自增**——INSERT 必须显式给 `id` |
| `title` | varchar(255) | 标题 |
| `summary` | varchar(1000) | 摘要 |
| `category_id` | bigint | 类别 |
| `attachment` | varchar(1000) | 附件 |
| `user_id` | bigint | 创建者 id |
| `dept_id` | bigint | 创建者所在部门 id |
| `unit_id` | bigint | 创建者所在单位 id |
| `create_time` | datetime | 创建时间 |
| `update_time` | datetime | 修改时间 |
| `audit_status` | varchar(32) | 数据审核状态，默认 `'0'` |
| `del_flag` | char(1) | 逻辑删除标识，默认 `'0'` |

**禁止 / 不存在的名字**：

| 不要写 | 原因 |
|---|---|
| `f_*` 前缀 | 当前平台**没有**列前缀 |
| `create_user_id` / `update_user_id` | 平台是 `user_id`；没有 `update_user_id` |
| `deleted_flag` | 平台是 **`del_flag`** |
| `dep_id` | 平台是 **`dept_id`** |
| `instance_id` | 平台建表模板**没有**这一列 |
| `order` / `desc` / `key` 等保留字 | 涉及 SQL 与实体映射时必须加反引号；能避开就避开 |

**逻辑删除口径**：过滤有效数据用 `del_flag = '0'`（平台系统表统一 `'0'` 存在 / `'2'` 删除；业务表以 `sys_lc_model_column` 中该字段的实际配置为准）。

#### 5.4.4 资源分配类模块的字段（易漏）

除相关模块 ID 字段外，通常还要设计**资源使用过程**与**资源使用结果**字段：

| 类别 | 示例（课程分配） |
|---|---|
| 资源使用过程 | 课程总时长、已学习时长、学习进度 |
| 资源使用结果 | 完成状态、结业状态、成绩、是否合格 |

> 只有"分配关系"字段而没有"过程与结果"字段的资源分配模块是**不合格设计**。

### 5.5 关联字段开发（★ 重点）

#### 5.5.1 主模块与子模块

**判定口径（三条，命中任一即为主模块）**

| 类型 | 特征 |
|---|---|
| **一对多关系中的"一"端** | 两个模块之间是**一对多**关系时，**"一"端即主模块**，"多"端是子模块 |
| **多级串联关系的起始模块** | 多个模块逐级关联，**起始模块**通常是主模块 |
| **两级关联的集中模块** | 多个模块都与同一个模块关联，那个"同一个模块"就是主模块 |

**主模块的页面功能特点**：主模块的查看页通常需要以**页签**形式整合显示其它关联模块的数据，实现关联数据的**集中维护与聚合展示**；**被主模块关联的模块就是子模块**。
**主模块的功能需求特点**：主模块是子系统中最主要的业务实体、**关联模块数量最多**、是业务流程流转的核心模块。
**一个子系统的主模块可能不止一个**（例：「考试管理」的「试卷管理」「考场管理」各自主导一条关联线）。

#### 5.5.2 关联字段的开发原则（字段名已按当前平台校正）

关联字段在平台里就是 `sys_lc_model_column` 的一行，`component_type = 'input-relate'`。原技能的 `addMode` / `refLimit` / `viewReadonly` / `tabShow` **在本平台不存在**，对应关系如下：

**（1）主模块要加关联字段，子模块不需要加。**

**（2）「选择类别」（`relate_type`）** —— 在字段配置页「选择类别」下拉里选：

| `relate_type` | 界面文案 | 含义 |
|---|---|---|
| `select` | **选择他表数据** | 弹出标题式选择框，从目标表里挑已有记录 |
| `insert` | **添加他表数据** | 弹出表格，可直接在目标表里新增明细 |
| `part_fill` | 部分填写 | 部分字段回填 |
| `multi_module` | 多模块选择 | `relate` 里用逗号分隔多张表 |
| `quick_add` | 快速添加 | 简化新增 |

**选择依据**：

| 判断条件 | 配置 |
|---|---|
| 「他表」字段组件较多（**超过 5 个**）**或**他表有大字段（多行文本 / 富文本 / 上传等） | **`insert`（添加他表数据，表格形态）** |
| 上述条件都不满足 | **`select`（选择他表数据，标题形态）** |

依据：`pc-element.js` 中 `dialogType = col.relateType || 'select'`，`showType = dialogType === 'select' ? 'title' : 'table'`——即 `select` 走标题式弹窗、其余走表格。

**（3）「数量限制」（`select_limit`，最小 1）**：

| 关系 | 取值 |
|---|---|
| **一对一** | **1** |
| 其它（一对多 / 多对多） | 按业务上限填（页面组件 `LcRelateFormList.vue` 用 `Number(field.selectLimit) === 1` 判定一对一，据此决定右侧是"单条查看页"还是"数据列表"） |

**（4）「选项卡显示」（`tab_display`，取值 `'1'` / `'0'`）**：

| 判断条件 | 配置 |
|---|---|
| 当前模块的单条数据关联的他表数据数量较多（**可能超过 8 个**） | **`'1'`（是）** |
| 否则 | `'0'`（否，不占用选项卡，减少点击层级） |

> **「选项卡显示」不是视觉开关，而是表单结构的重构**：打开后表单生成器（`pc-form.js` 中 `col.tabDisplay === '1'`）会把该字段拎出来作为**独立选项卡**，**选项卡名 = 字段名称**。
> 因此**不要手改生成出来的页面**，要改就改字段属性并重新生成。

**（5）「搜索条件」（`relate_search`）**：文本，格式 `key=value,key2=value2`（例：`status=1,type=normal`）。
关联弹窗的数据接口 `GET /lowCode/data/{tableName}/relateList` 会把这些键值对解析成查询参数；配置页也把它作为限制条件使用。

**（6）关联方向唯一**：**只在主模块加「添加他表数据」/「选择他表数据」**。两端各加会导致同一批数据在两处重复显示。

**（7）关联字段**会**同时**产生一个物理列**（★ 与原技能相反）**

> **这是本 SKILL 对原口径的一处更正。**
> 原技能写"关联字段不产生物理列"。在当前平台，`SysLcModelServiceImpl.insertModelColumn` 对流经 `POST /api/lc/model/column` 的**每一个字段**（包括 `component_type='input-relate'`）都会调用 `executeAddColumnDdl` → `addPhysicalColumn`，**无例外**。
> 所以：**主表上存在一个同名的关联列**，同时**关系数据存在 `sys_lc_data_relation`**。

`sys_lc_data_relation` 的真实列（依据 `sql/init.sql`）：

| 列 | 含义 |
|---|---|
| `main_table` | 主表物理表名 |
| `main_id` | 主表数据 id |
| `relate_table` | 关联的子表物理表名 |
| `relate_id` | 子表数据 id |
| `field_name` | **主表中的关联字段名**（多组关联靠它区分） |
| `sort_order` | 多选时的排序值 |

写入由 `POST /lowCode/data/relations/bind` 完成，解绑由 `POST /lowCode/data/relations/unbind`。

**统计与查询关联数据有两条路，都要能解释清楚**：

1. `GET /lowCode/data/{relateTable}/relateList?pageNum=&pageSize=&relate_search=`——**直查目标表**（平台关联弹窗走的就是这条）；
2. `JOIN sys_lc_data_relation`——按 `(main_table, main_id, field_name)` 取关系行。

> **写 SQL 前先实测**：用 `GET /api/lc/model/column/listWithParam?tableId={目标表模型ID}`（或绑定库 `SELECT column_name FROM sys_lc_model_column WHERE table_id=...`）看关联字段的真实 `column_name`，再在**绑定库**里 `EXPLAIN` / `LIMIT 0` 干跑一次（或 `POST /lowcode/dataService/test`），确认到底该 join 哪张表。**不要凭旧文档猜。**

**（8）前提**：原技能写的"被他表必须先『生成页面』，否则运行时会提示『该他表还没有生成页面』"——**在本平台未获证实**（全仓检索该提示零命中，只出现在文档里）。本 SKILL **不作为硬约束**，只建议先把目标模型的默认页面生成好再配关联。

#### 5.5.3 关联字段的配置操作路径

```
表单管理 → 模型列表 → 字段配置（/app/{appKey}/columns/model/column/{modelId}）
  └─ 新增字段 → 组件类型选「相关字段」（component_type = 'input-relate'）
       ├─ 「关联模型」点放大镜 → 在「选择关联模型」弹窗里选一张表 → 写入 relate
       ├─ 「选择类别」→ 选择他表数据 / 添加他表数据 / 多模块选择 …
       ├─ 勾选「规格」类属性（是否必填 / 唯一 / 列表 / 查询 …）
       └─ 保存（POST /api/lc/model/column，会执行 ADD COLUMN）
```

### 5.6 阶段一门禁

原技能的 `GET /ai/system-asset/module-field-check` **在当前平台不存在**，改为下面的自检清单。数据来源二选一（接口优先，批量用绑定库，见 §1.3.1）：
`GET /api/lc/model/table/page` + `GET /api/lc/model/column/listWithParam` **或**绑定库 `SELECT ... FROM sys_lc_model_table / sys_lc_model_column`。

- [ ] **连的是绑定库**：`SELECT database()` 返回 `db_{appKey}`，且表集合与 `GET /api/lc/model/table/page` 一致（连错库时立刻停手，§1.3.1）
- [ ] 子系统（模块分组，`category_type='module_type'`）已建，且**不是**系统内置分组
- [ ] 模型齐全，顺序符合业务流程，**主模块在第一位**
- [ ] 每个模型都有字段，**没有空模型**（字段查询返回非空）
- [ ] 字段顺序符合三条规则，**富文本在最后**（`sort_order` 连续、无空洞）
- [ ] 字段物理名**无 `f_` 前缀**、无保留字、**未重复设计 §5.4.3 的 12 个自带列**；元数据行与物理列（`SHOW COLUMNS`）一一对应
- [ ] 资源分配类模块含**资源使用过程与结果**字段
- [ ] 主模块已加关联字段、**子模块未加**；`relate` / `relate_type` / `select_limit` / `tab_display` / `relate_search` 已配好
- [ ] **关联方向唯一**
- [ ] 每个字段的 `component_type` 都能在 `pc-element.js` 里找到映射

---

## 六、阶段二 零代码成果就绪确认

### 6.1 阶段二为什么改了定位

原技能的阶段二是「**字段集中配置与页面生成**」，即由本 SKILL **自己**去配集中配置、生成四类页面。

在当前平台，这套能力**属于零代码层**：

| 原技能的动作 | 当前平台的归属与**真实入口** |
|---|---|
| 字段属性集中配置 | 零代码层：字段属性**就是** `sys_lc_model_column` 的列，配置页在 `/app/{appKey}/columns/model/column/{modelId}` 与 `.../visualColumn/{modelId}` |
| 生成页面 / 重新生成页面 | 零代码层：**模块生成页面引擎**，入口在 `/app/{appKey}/lowCode/dynamicPage?modelId={modelId}` 的**「生成默认页面」按钮**（菜单：「低代码 → 自定义页面管理」） |
| 工作门户 / 工作台的**概要设计** | 零代码层：AI 助手 `/app/{appKey}/ai/assist` →「4、推荐页面」→ 子系统节点「**门户工作台**」→ 提示词模板 → AI → 写入 `/lowCode/workPortal` 与 `/lowCode/workbench` 两张配置表 |
| 工作门户 / 工作台的**详细设计与生成** | 零代码层：`/app/{appKey}/lowCode/workPortal`、`/app/{appKey}/lowCode/workbench` →「自动配置」（手册写「自动编写」）→「生成」/「生成页面」→ **业务模型引擎**（配置表 + 生成接口，见附录 G） |
| **子系统详情操作页**（数据聚合 / 功能聚合 / 大屏 / 统计图表） | 零代码层：AI 助手 `/app/{appKey}/ai/assist` →「4、推荐页面」→ 子系统节点「**详情操作**」→ 按需求与各模块表结构为每个业务角色推荐详情操作页；**后续由本 SKILL 按详细设计写前端与数据接口** |

> 平台自己把这些入口分成了"概要设计"与"详细设计"两段（`低代码开发主要操作步骤和功能说明.txt` §二）：**概要设计只写 4 项基本信息**（页面名称 / 页面类型（工作门户或工作台）/ 主模块 / 功能简介），先写配置表；**详细设计在配置表页上补全配置再点生成**。本 SKILL 的阶段二就是核对这两段都做完了。

因此**阶段二不再是"本 SKILL 去生成"，而是"确认零代码层已经生成好了"**。本 SKILL 在这一阶段只做两件事：**核对**与**记录**。

> **为什么不能删掉阶段二？** 因为它是低代码层与零代码层的**交接点**：后面阶段三要改造的默认页面、阶段四要服务的数据、附录 G 的工作台，全部依赖这一阶段的产物存在。缺了这道确认，阶段三会在"页面不存在"上反复返工。

### 6.2 零代码层应当已经产出的三样东西

| # | 产物 | 落点 | 归属引擎 | 核对路径（接口优先，批量可用绑定库） |
|---|---|---|---|---|
| 1 | 模型 + 字段 | `sys_lc_model_table` / `sys_lc_model_column` | 表单引擎 | `GET /api/lc/model/table/page`、`GET /api/lc/model/column/listWithParam` |
| 2 | 该模块的**默认列表页 + 默认表单页** | `sys_lc_page_source`（`page_type` = `list` / `form`） | 模块生成页面引擎 | `GET /api/lowcode/page/source/list?modelId={模型ID}`；绑定库 `SELECT page_code,page_type,length(vue_source) FROM sys_lc_page_source WHERE model_id={模型ID}` |
| 3 | （若需要）**工作台 / 工作门户 / 角色工作门户**页面与数据服务 | `sys_lc_page_source` + `sys_lc_data_service` | 业务模型引擎 | `POST /lowcode/workbench/generate/{id}` 等的产物；查询见附录 G |

### 6.3 「字段集中配置」在当前平台的真实落点

原技能 §6.2 的"逐字段 12 项配置"，在当前平台**分散在两张表**上，没有独立的"集中配置"接口：

| 原配置项 | 当前平台落点 | 说明 |
|---|---|---|
| 是否必填 / 是否唯一 / 查询 / 列表 / 添加 / 编辑 / 详情 / 导出 / 导入 | `sys_lc_model_column` 的 `is_required` / `is_unique` / `is_query` / `is_list` / `is_insert` / `is_edit` / `is_detail` / `is_export` / `is_import` | **逐字段**配置；读写走 `POST/PUT /api/lc/model/column` 或批量 `POST /api/lc/model/column/batchSave`。这些是**纯属性列**，直连绑定库 `UPDATE sys_lc_model_column SET is_list=1 WHERE id=...` 同样有效（不含 DDL，§1.3.1） |
| 样式-左树 | `sys_lc_model_column.is_tree` | 页面标签「左树显示」；**仅对 `select` / `radio` / `cascader` / `tree-select` 开放**；同一模型**只能一个**（平台在 `insertModelColumn` / `updateModelColumn` 里自动清除其它字段的标记） |
| 样式-页签 | `sys_lc_model_column.tab_display` | 页面标签「选项卡显示」；见 §5.5.2（4） |
| ~~样式-左图~~ | ❌ **没有逐字段的"左图"配置** | 改为**模型级**的列表展示形式：`sys_lc_model_table.list_display_type` + `display_image_field` + `display_time_field`（见下） |

**模型级展示配置**（不是逐字段，落 `sys_lc_model_table`）：

| 字段 | 页面标签 | 取值 |
|---|---|---|
| `list_display_type` | 列表展示形式 | `table`（默认）/ `timeline` / `calendar` / `gantt` / `gallery` / `image-text` / `text-only` / `tree` / `card` / `collapse` |
| `display_time_field` | 时间字段 | 仅 `timeline` / `calendar` / `gantt` 需要 |
| `display_image_field` | 图片（或图片/视频）字段 | 仅 `gallery` / `image-text` / `card` / `collapse` 需要 |
| `tab_position` | 选项卡位置 | `top`（默认）/ `right` / `bottom` / `left` |
| `mobile_form_style` | 手机版内容页 | `single-bg` / `double-bg` / `single-plain` / `double-plain` |

> **"左图"的正确做法**：有图片上传字段的模块，把 `list_display_type` 设为 `card`（或 `gallery` / `image-text`），并把 `display_image_field` 指向该图片字段——列表页就会变成卡片样式。**这不是逐字段开关。**

### 6.4 「生成默认页面」的真实机制（★ 容易搞错）

> **「生成默认页面」是前端 SFC 生成器，不是后端 REST 接口。**

| 项 | 事实 |
|---|---|
| 入口 | `/app/{appKey}/lowCode/dynamicPage?modelId={模型ID}` 的「生成默认页面」/「重新生成默认页面」按钮（菜单：「低代码 → 自定义页面管理」） |
| 实现 | **浏览器端**：`huidiandian-ui/src/utils/sfcGenerator.js`，由 `views/pc/lowcode/dynamicPage/index.vue` 动态 `import` |
| 生成器函数 | `buildSfcTemplate` / `buildListSfcTemplate` / `buildMobileSfcTemplate` / `buildMobileListSfcTemplate` / `buildWorkbenchDetailSfcTemplate` |
| 控件映射 | `huidiandian-ui/src/utils/sfc-generator/mapping/pc-element.js`（按 `component_type`） |
| 输入 | 模型（`GET /api/lc/model/table/{id}`）+ 字段（`GET /api/lc/model/column/listWithParam`）+ 模型/字段属性 |
| 产出 | 该模块的**列表页 + 表单页**，`page_code` 固定为 `list` / `form`，`page_type` 同名 |
| **落库入口** | ① **首选** `POST /api/lowcode/page/source/save`（写入 `sys_lc_page_source.vue_source`，走平台的 CAS 版本号与校验；带 `Authorization: Bearer`，凭据见 §1.5）；② 仅当接口不可用时的兜底：**直连绑定库** `UPDATE sys_lc_page_source SET vue_source=..., version=version+1 WHERE id=...`（§1.3.1）——**改完必须走接口发布**，不要自己写 `sys_lc_page_version` / `sys_lc_page_registry` |
| 发布 | 生成后提示"请分别对 `list` / `form` 执行编译发布后才会在运行页生效"：**先测试版、后正式版**，见 §10.3 |

**这对本 SKILL 意味着什么**：

- **本 SKILL 不重写这个生成器**，也不要求 DSH 去复刻它；
- 若某个模块还没有默认页面，**人工路径**是打开 `dynamicPage` 页点按钮（一次点击同时生成 `list` 与 `form`）；
- **「从模型直接产出默认页面」这件事当前平台没有 REST 生成接口**——生成 `vue_source` 的内容要自己产出（那就是 §七 的在线页面路线），产出后按上面①或②落库。

### 6.5 本阶段"没有 REST 入口"的动作，走哪条路

| 动作 | 怎么做 |
|---|---|
| 从模型生成默认页面（产出 `vue_source` 内容） | ❌ 无 REST 生成接口：人工点「生成默认页面」，或自己产出 Vue 后按 §6.4 的①/②落库 |
| 页面"只编译不落库" | ❌ 无独立编译端点：编译发生在 `POST /api/lowcode/page/publish` 内部 |
| 沙箱渲染预览 | ❌ 无：发布后在浏览器打开 `route_path` 实机验证（§10.1） |
| 批量"重新生成页面" | ❌ 无批量接口：逐个模型点按钮；或**直连绑定库**批量改写 `sys_lc_page_source.vue_source` 后逐个发布 |

### 6.6 阶段二门禁

- [ ] 目标模块的**默认列表页**（`page_type='list'`）与**默认表单页**（`page_type='form'`）都已存在：`GET /api/lowcode/page/source/list?modelId={模型ID}` 两条都有
- [ ] 两条记录的 `vue_source` 均非空（可 `GET /api/lowcode/page/source/{id}?lite=false` 核对）
- [ ] 左树字段选对（最重要最常用的选择类字段；< 4 节点不做树；一模型一左树；与「所属部门」二选一）
- [ ] 有图片上传字段的模块配了**模型级** `list_display_type` + `display_image_field`
- [ ] 关联字段的 `tab_display='1'` 生效（主模块表单出现选项卡）
- [ ] 若走业务模型引擎：**概要设计**已在两张配置表落行，**详细设计**已补全并点过「生成」（工作台 / 工作门户 / 角色工作门户，见附录 G）
- [ ] 若做了「详情操作」推荐：推荐的详情操作页清单已记录，并已判定哪些进 §七（要写前端 + 数据接口）
- [ ] **本次开发只动了绑定库 `db_{appKey}`**：没有连过其它应用的库，也没有读过 `base-ry`（连接自检见 §1.3.1）

---

## 七、阶段三 在线页面开发（Vue SFC）

### 7.1 什么是在线页面

**在线页面 = 需编写前端代码和数据接口的重点页面**：可**在线编写 Vue 单文件组件**，可按需**在线开发数据服务**并在页面中调用，**编译发布即生效**（不打包、不重启）。

| 项 | 当前平台口径 |
|---|---|
| **代码形态** | **Vue 单文件组件（SFC）**：`<template>` + `<script setup>` + `<style scoped>`；**不是** HTML 片段，**没有**沙箱 |
| 落盘路径 | `huidiandian-ui/src/views/pc/dynamic/<folder>/<page_code>.vue`（`<folder>` = 模型表名或 `page_category`）。依据：`DynamicRenderer.vue` 用 `import.meta.glob('@/views/pc/dynamic/**/*.vue')` 加载本地页；平台技能与 `CliAgentTask` 提示词都要求这个路径。<br>⚠️ 仓库里另有一批**历史遗留**页面直接放在 `src/views/pc/<表名>/`（如 `lc_tzgg/list.vue`）——那是旧约定，**不是本 SKILL 的目标路径** |
| 落库 | `POST /api/lowcode/page/source/save` → `sys_lc_page_source.vue_source` |
| 可用的 import | `vue`、`vue-router`、`echarts`、`element-plus`、`@element-plus/icons-vue`、`@/utils/request` |
| 禁止的 import | `@/api/*`、`@/store/*`、`@/components/*` **一律禁止**；`lc-*` 组件**分模式**（见下） |
| 取数 | 统一 `request({ url })`；通用 CRUD 用 `/lowCode/data/{tableName}/...`；复杂查询用数据服务 `POST /api/lc/data-service/{code}` |
| 页面参数 | 由**路由参数**提供（`useRoute().query` / `route.params`） |
| 编译方式 | 平台构建服务（`lowcode-build-service`，`POST /build`）编译成远程模块，产物落 `modules/<appId>/<模型表名>/<pageCode>/<version>/<artifactId>/` |
| 运行路由 | `sys_lc_page_registry.route_path` = `/dynamic/{模型表名或 page_category}/{pageCode}`（手机端加 `/mobile` 前缀）；`/app/{appKey}` 前缀由路由守卫剥离（`dynamicPageGuard.js:177`），带不带都能命中 |
| 预览方式 | **无沙箱预览端点**。改为：发布后在浏览器打开 `route_path` **实机验证**（§10.1） |
| 代码上限 | 原技能的 200,000 字符上限是沙箱限制，**本平台不适用** |
| 权限码 | 平台按页面自动生成 `lowcode:page:{modelId}:{pageCode}`（见 §9.1） |

**本平台不存在的旧能力**（写作与排查时不要再引用）：
`lc.call()` / `lc.param()` / `lc.page` / `lc.message()` / `lc.formatDate` / `lc.sum` / `lc.escape` / `lc.chart` / `lc.calendar` / `lc.gantt` / `lc.flow` / `lc.map` / `lc.icon` —— 当前平台**没有 `lc.*` 运行时**；`/lc-page/{pageCode}`、`/lc-api/{apiCode}` 路径也不存在。

**平台已全局注册的白名单组件（按开发模式区分，不能一概禁止）**

| 模式 | `lc-*` 组件 | 说明 |
|---|---|---|
| **继承式低代码开发**（基于零代码成果改造） | ✅ **可用** | 平台已全局注册，**直接使用**，不要 `import @/components/*` |
| **独立低代码开发**（不依赖零代码成果） | ❌ **禁用** | 只用 Element Plus + 上面的允许 import 清单 |

| 类别 | 继承式开发可用组件 |
|---|---|
| 上传编辑类 | `FileUpload`、`ImageUpload`、`Editor` |
| 导航布局类 | `Breadcrumb`、`TopNav`、`Screenfull` |
| 列表关联类 | `Pagination`、`RightToolbar`、`RelatedField` |
| 工作流类 | `LcAuditRecord`、`LcFlowChart` |
| 可视化类 | `LcChart`、`LcCalendar`、`LcGantt`、`FullCalendar`、`VueAMap`、`VueFlow` |
| 基础组件 | Element Plus 全部组件 |

### 7.2 开发步骤

```
0. 平台真实入口：/app/{appKey}/ai/write/{pageId}（页面功能开发引擎，示例 /app/fs5s5c/ai/write/362259429137190912）
   · 页面上四个入口：CLI 一键编写 / CLI 静态转动态 / CLI 优化页面（CLI Agent 下拉）+ 数据接口（页签）
   · 按 §3.2 的模式表选按钮：继承式→CLI 优化页面；独立→CLI 一键编写；半独立→CLI 静态转动态
1. 确认页面记录
   · 改造零代码生成的默认页 → 记录已存在（page_code = list / form），直接取 GET /api/lowcode/page/source/{id}?lite=false
   · 新建自定义页 → POST /api/lowcode/page/source/save（id 为空即新建）
2. 填/核页面定义要素（model_id / terminal_type / page_category / page_function_type）
3. 写 Vue 代码 —— 二选一：
   · 在线 CLI 模式（平台页面上点按钮）→ vue-one-click-write-online / lowcode-static-to-dynamic / vue-page-optimize-online
   · 本地模式（DSH 自己写）        → 技能同上（本地版 vue-one-click-write / vue-static-to-dynamic）
   （两种模式的技能产出都落在工作区文件，都不是"已经落库"）
4. 落库：优先 POST /api/lowcode/page/source/save；无接口可用时直连绑定库 UPDATE sys_lc_page_source.vue_source（§1.3.1）
   成功判据：GET /api/lowcode/page/source/{id}?lite=false 的 vue_source 与新写的文件逐字一致
5. 发布：POST /api/lowcode/page/publish（body 见 §7.3 注）
6. 核对：GET /api/lowcode/page/listVersions → 该版本 module_path 已写入
7. 实机验证：浏览器打开 route_path
```

> **技能与落库的分工（重要）**：技能产出是工作区文件 `huidiandian-ui/src/views/pc/dynamic/<folder>/<page_code>.vue`，**它不落库**；
> 第 4 步才是落库。**在线 CLI 模式**由平台后处理落库；**本地模式**由 DSH 直连绑定库落库（或调 `source/save`）。
> 两种模式都要遵守 §1.3.1：**只写 `db_{appKey}`**。

### 7.3 操作入口与接口

| 动作 | 入口 | 接口 |
|---|---|---|
| 页面清单 | 低代码 → 自定义页面管理（`/app/{appKey}/lowCode/dynamicPage`） | `GET /api/lowcode/page/source/list`（可按 `modelId` / `pageCode` / `terminalType` / `pageFunctionType` 过滤） |
| 页面详情 | 在线页面 → 详情 | `GET /api/lowcode/page/source/{id}?lite=`（`lite=true` 时不返回 `vueSource`） |
| 新建 / 修改页面 | 在线页面 → 新增 / 编辑 | `POST /api/lowcode/page/source/save`（**`id` 为空即新建**，本平台无独立 add） |
| 删除页面 | 在线页面 → 删除 | `DELETE /api/lowcode/page/source/remove/{ids}`、`DELETE /api/lowcode/page/source/removeByCode/{pageCode}`（可带 `?isPhysical=`） |
| **编译发布** | 在线页面 → 发布 | `POST /api/lowcode/page/publish`（body `PagePublishDTO`） |
| 历史版本 | 在线页面 → 历史版本 | `GET /api/lowcode/page/listVersions?pageCode=&terminalType=&modelId=` |
| 建议下一版本号 | 在线页面 | `GET /api/lowcode/page/getNextVersion?pageCode=&terminalType=&modelId=` |
| 回滚 | 在线页面 → 回滚 | `POST /api/lowcode/page/rollback`（body `PageRollbackDTO`） |
| 运行时路由解析 | 运行时 | `GET /api/lowcode/page/registry?route={route_path}` |
| 推导详情页路由 | 在线页面 | `GET /api/lowcode/page/customDetailPage?tableName=&terminalType=pc`（`@Anonymous`） |
| **编写页面代码** | **页面功能开发引擎** `/app/{appKey}/ai/write/{pageId}` 的「CLI 一键编写 / CLI 静态转动态 / CLI 优化页面」 | **委托技能**：`vue-one-click-write-online`（新建）/ `lowcode-static-to-dynamic`（改造）/ `vue-page-optimize-online`（优化）；本地模式用同名本地技能 |
| **在线写数据接口** | 同一页面的「**数据接口**」页签（新增数据服务 / 智能编写数据服务 / 测试 / 复制调用） | 即 §八 的数据服务，接口见 §8.3 |
| **直连绑定库落库 / 批量改页面** | 无页面（命令行） | `UPDATE sys_lc_page_source SET vue_source=... WHERE id=...`；批量改完后**逐个发布**（发布无批量端点）。改前先备份原文 |

**多应用说明**：以上端点大多有 `/{appKey}/...` 变体（如 `/{appKey}/source/save`），用于子应用隔离。`appKey` 即 `sys_app.app_key`。

> **入口菜单路径的大小写**：数据库菜单里「低代码」分组的 `path` 是 **`lowCode`**，其下「自定义页面管理」是 `dynamicPage`，因此地址是 **`/app/{appKey}/lowCode/dynamicPage`**。
> 前端代码里另见 `getAppPath('/lowcode/dynamicPage')` 的小写写法。**以运行中的菜单为准**，不要凭字面猜；菜单不存在时用 `GET /system/menu/list` 查。

**`PagePublishDTO` 字段（发布时必带）**：`pageCode`、`versionNum`、`routePath`、`terminalType`、`modelId`、`pageCategory`、`isTest`、`userId`、`username`、`dataSource`。
`isTest=true` 时发布的是**测试版本**：不更新路由 `current_version`、**不触发菜单同步**（`SysLcDynamicPageServiceImpl` 在 `isTest` 分支直接 `return`）。

**发布是同步阻塞的**（★ 2026-09-27 更正，旧稿写的"异步"是错的）：控制器里确实有"已提交发布任务，编译完成后将通过系统消息通知您"这条分支，但**服务实现恒返回"同步发布完成"**（`SysLcDynamicPageServiceImpl` 的 `return false`），**那段文案不可达**——实际返回的是「发布成功」。发布过程中会**阻塞地**调用编译服务（读超时 120 秒），所以接口耗时长是正常的，**不要**因为慢就判定失败。真正异步的只有**发布事务提交后的菜单同步**。核对产物仍然照旧：`GET /api/lowcode/page/listVersions` 看 `module_path` 是否落下来。

**本平台不存在的入口（原技能有）**：`/lc/page/compile`（只编译）、`/lc/page/render`（沙箱渲染）、`/lc/page/offline`（下线）、以及整个 `/page/design/*` 页面设计开发工作台（14 个端点）。

### 7.4 页面定义要素（`sys_lc_page_source` 真实字段）

| 要素 | 字段 | 取值 / 说明 |
|---|---|---|
| 页面编码 | `page_code` | 平台默认页固定 `list` / `form`；自定义页建议 `{表名}_{语义}`。唯一键是 `(page_code, terminal_type, model_id)` |
| 页面名称 | `page_name` | 中文 |
| 页面类型 | `page_type` | `list` / `form` / `workbench` / `dynamic`（DDL 默认 `dynamic`） |
| 页面功能类型 | `page_function_type` | **bigint**，指向 `sys_category_tree` 里 `category_type='page_func_type'` 的节点（预置 ID 见 §2.2） |
| 终端 | `terminal_type` | `pc`（本 SKILL）/ `mobile`（手机版 SKILL） |
| 关联模型 | `model_id` | 必须挂到**本子系统的模型** |
| 页面分类 | `page_category` | 用作路由的模块段；通常填模型表名或分类 ID |
| 需求说明 | `page_description` / `requirement_understanding` | 写入逐页详细设计（布局 + 功能 + 数据服务） |
| 前端代码 | `vue_source` | **Vue SFC 全文** |
| 状态 | `status` | `'0'` 正常 / `'1'` 停用 |
| 锁版本 | `version` | 写回 `vue_source` 时 CAS +1 |
| 子应用定制标记 | `is_customized` | `'1'` = 已定制，套件升级不自动覆盖 |
| 静态转动态契约 | `binding_json` | 由静态转动态技能使用 |

> **本平台不存在的页面要素**：`listActionFlag` / `listActionLabel` / `listActionSort` / `listActions`（见 §9.3 与附录 D）、`permCode`（页面权限码由平台按 `lowcode:page:{modelId}:{pageCode}` 自动生成）、`frontend_code`（当前列名是 `vue_source`）。

### 7.5 原型到在线页面的转换

原型就是**静态 Vue SFC（Mock 数据）**，与在线页面同形态，落地时**不需要转格式**。**样式与交互照搬原型，只替换下面四个缝**，并另删一处：原型页自带的**主框架「帧·界面段」**（`<!-- PROTO_ONLY_START: LC_FRAME -->` … `<!-- PROTO_ONLY_END -->` 三处）必须整块删除——平台已把动态页注册为 `Layout` 的子路由，不删就是两套顶部与左侧菜单（原型 SKILL §6.6）。

| 缝 | 原型 | 落地替换为 |
|---|---|---|
| 取数 `DATA` | `loadData(params)` 返回模拟数组 | `request({ url })`——通用 CRUD 走 `/lowCode/data/{tableName}/list`，复杂查询走 `POST /api/lc/data-service/{code}` |
| 打开二级页 `OPEN_SUBPAGE` | 内嵌框架 / 自绘模态 | Vue Router 跳转 或 Element Plus `<el-dialog>`；行 ID 走路由参数或组件 state |
| 提示 `NOTIFY` | 自绘 toast | `ElMessage`（`element-plus`） |
| 本地库 `PROTO_ONLY` | 三行本地库引用 / CDN | **整块删除**（本平台无沙箱注入，图表直接 `import * as echarts from 'echarts'`） |

**转换时的注意点**

1. **图表 / 日历 / 甘特 / 流程图 / 地图**改用 `echarts`、`FullCalendar`、`LcChart`/`LcGantt`/`LcFlowChart` 等**平台白名单组件**（继承式开发可用）；
2. 删除原型专用块后，页面里**不得再有** `<script src>` / 内嵌框架 / 直连网络请求 / 浏览器本地存储硬编码 / `eval` / 父窗口访问；
3. 取数**只能**走 `request({ url })`，**禁止** `import @/api/*`（那是平台内部模块，低代码页面不得依赖）；
4. **空按钮红线**：页面上每个按钮 / 链接都必须有动作；
5. `route_path` **不要臆造**：页面跳转用的路径必须来自 `sys_lc_page_registry.route_path`（或 `GET /api/lowcode/page/customDetailPage`）。

### 7.6 手机版在线页面（不在本 SKILL 范围）

在线页面的 H5 那一端由《子系统手机版低代码开发skill.md》负责：平台按 `terminal_type='mobile'` 生成**独立页面记录**（同一 `page_code` 的 mobile 版本），两端共用同一套数据服务与同一套字段名。**本 SKILL 只编译并发布 PC（`terminal_type='pc'`）页面。**

### 7.7 阶段三门禁

- [ ] 每个在线页面都有 `page_code` 与 `terminal_type='pc'`
- [ ] `model_id` 已挂到本子系统的模型
- [ ] `vue_source` 非空，且**禁止 import 清单零命中**（无 `@/api/*`、无 `@/store/*`、无 `@/components/*`；独立开发模式无 `lc-*`）
- [ ] 页面里引用的每个数据服务编码**都已存在**（`GET /lowcode/dataService/list`）
- [ ] **发布成功**，且 `GET /api/lowcode/page/listVersions` 中该版本 **`module_path` 已写入**
- [ ] 浏览器打开 `route_path` 能加载出页面（实机验证，非沙箱预览）
- [ ] 二级页面在**模态窗口**中打开
- [ ] 每个按钮 / 链接都有动作，无空按钮
- [ ] **样式还原到位**：SFC 内保留了《原型基础样式表》且观感与原型一致（见 §7.8）
- [ ] **列表不设操作列**：行内动作已上移到上方按钮组，勾选点亮规则正确
- [ ] 落库路径已记录（`source/save` 还是直连绑定库 SQL），且**改的是 `db_{appKey}` 里的那条记录**（改前已备份原文）

### 7.8 页面样式与观感规范（★ 承接原型，不得走样）

**在线页面是从原型转换来的，转换时只替换四个缝，<u>样式与交互一律照搬原型</u>**。以下要求逐条对照 `docs/系统原型开发SKILL.md` §12 与附录 H。

**（1）样式还原（三件事）**

| 项 | 要求 |
|---|---|
| **保留基础样式表** | 原型页面 `<style>` 末尾的《原型基础样式表》（原型 SKILL **附录 H**）**原文保留**，不得删减、不得改写其中的颜色 / 圆角 / 阴影 / 控件高度；如需新增样式，**追加在其后**。该附录已按 **Vue + Element Plus 的 scoped 样式**重写（用 `.lc-page :deep(.el-*)` 组织），**旧版为 HTML 片段方言所写的 `body{}` / `button{}` / `table th{}` 一类选择器已作废**，不要再去翻旧稿 |
| **不引外部样式** | 样式只写在自己 SFC 的 `<style scoped>` 里，不得引外部样式表，也不得引 CDN |
| **不覆盖宿主字号** | 正文 14px、表格与控件 13px、指标标签 12px **保持不变**；自定义文字下限 12px |

**（2）逐项观感要求（与原型逐条一致）**

| 位置 | 要求 |
|---|---|
| 页面 | 底色 `#f5f7fa`；内容放在**白色卡片**里；**无横向滚动条** |
| 卡片标题 | `.lc-title`（3px 主色竖条 + 深标题色 15px/600） |
| **数据列表** | 表格套白卡片（1px `#eef1f6` + 10px 圆角）+ **渐变表头** + **偶数行斑马纹** + **悬浮整行高亮** + 末行无多余分隔线；首列蓝色带链接；数据列不折行 |
| **列表页结构** | 固定三段式：**左树 20%** → **查询条件卡片** → **操作按钮卡片** → **数据列表卡片** |
| **查询条件区** | **独立白色卡片**（描边 + 10px 圆角 + 内边距 12/14）；控件 32px 高；行内条件 ≤3，其余进侧边抽屉 |
| **操作按钮区** | **独立白色卡片**；左组业务按钮、右组批量按钮；按钮 32px 高、行内不换行；>5 个收「更多操作」 |
| **不设操作列** | 数据列表**不设「操作」列**；修改 / 查看 / 删除 / 导出选中等动作由**上方按钮组**承载，遵循「**勾选 → 点亮 → 点击**」 |
| **状态与开关** | 状态类字段渲染为**圆角胶囊状态标签**（按语义着色）；开关类字段用**胶囊开关**，不得用文字「是 / 否」 |
| **按钮体系** | 主按钮（每屏最多一个）/ 次按钮 / **危险按钮**（删除类，二次确认）/ 小图标按钮（全屏、刷新、列设置） |
| **表单页** | 页面底色 + **白色分组卡片** + 分组标题；字段**默认左右结构**（字段名在左、**字段名称单元格加浅背景色 `#f7f9fc`**）；必填字段名称后加红色 `*`；页脚**吸底**（保存 / 取消，查看页只有关闭） |
| **查看页** | 字段值**浅灰底 + 灰字 + `not-allowed`**；富文本为只读文本块 |
| **模态** | 12px 圆角 + 深阴影 + 遮罩；模态内页面同样按上述要求做；**关闭后刷新背后数据** |
| **页签** | 胶囊条 + 选中主色描边白底；**吸顶不滚动** |
| **空态** | 斜纹底 + 虚线描边 + 业务文案（配一个主按钮） |
| **左树** | 宽度**固定 20%**；外层白卡片；节点为卡片、右侧带条数、选中高亮、初始化全展开 |
| **图标** | 一律用 **Element Plus 图标组件**（`@element-plus/icons-vue`）或**内联 SVG**；**不得用 emoji、不得用图标字体** |

**（3）列表页按钮的交互口径（勾选点亮）**

| 按钮类别 | 点亮条件 | 点击行为 |
|---|---|---|
| 修改 / 查看 | 勾选**恰好 1 条** | 模态打开该条数据的修改页 / 查看页，行 ID 作为参数传入 |
| 删除 / 导出选中 | 勾选 **≥1 条** | 对**选中集合**批量执行；删除类二次确认并写明条数 |
| 添加 / 导入 / 查询 / 重置 / 高级查询 / 全屏 / 刷新 / 列设置 | 始终可点 | 打开对应模态或执行对应动作 |

未勾选时相关按钮**置灰不可点**；列表顶部显示**「已选 N 条」**；**换页或重新查询后清空选中集合**。

> **注意**：原技能把"工作台入口按钮"也列在这一类里。当前平台**没有这个配置项**（`listAction*` 零命中），工作台入口只能**自己写在列表页 Vue 代码里**——见 §9.3 与附录 D。

**（4）落地后的观感核对（必须做）**

转换完成后，把**在线页面与原型页面并排打开**逐一比对：底色、卡片、表头、斑马纹、按钮形态与高度、字段单元格背景、模态外观。**观感不一致即视为未完成**——原型是观感基准，不是"参考图"。

---

## 八、阶段四 数据服务（在线数据接口）开发

### 8.1 为什么需要数据服务

**在线页面里的复杂取数必须走数据服务**（跨表 join、聚合统计、组合明细、自定义写入）。
**平台默认生成的 `list` / `form` 页面走通用数据接口 `/lowCode/data/{tableName}/...`，不需要另建数据服务**（除非该页有额外取数需求）。

### 8.2 开发步骤

```
0. 平台真实入口：/app/{appKey}/ai/write/{pageId} 的「数据接口」页签（或 低代码 → 数据服务 /app/{appKey}/lowCode/dataService）
1. 按《数据服务清单》逐个建服务
   · 编写 custom_sql —— 委托平台技能 data-service-sql-write
   · 填 code / name / type / req_params_json / page_id / requirement_desc
2. 干跑验证 —— 在**绑定库**里 mysql EXPLAIN / LIMIT 0（平台技能 G4 的做法，§1.3.1 允许）
   成功判据：无 Unknown column / 语法错误；EXPLAIN 的 type 不是 ALL（大表时）
3. 试运行 —— 带真实参数跑一次，核对行数与字段
   · 优先 POST /lowcode/dataService/test（不落库）；或直接在绑定库跑等价的 SELECT
4. 落库 —— 优先 POST /lowcode/dataService（新建）/ PUT /lowcode/dataService（修改）
   · 无接口可用时直连绑定库写 sys_lc_data_service（注意：会绕过 checkSqlSafe 与缓存驱逐，§8.10）
   · **保存即生效，没有"发布"动作，不重启服务**
5. 回到在线页面接取数，再发布页面
```

> **干跑与试运行的分工**：第 2 步只验证"SQL 能不能被数据库接受"（`EXPLAIN` / `LIMIT 0`，**不返回业务数据**）；第 3 步验证"取数口径对不对"（带真实参数，核对行数与字段）。
> 两者都在**绑定库**上做；`POST /lowcode/dataService/test` 是第 3 步的接口替代，语义差异见 §8.10。

### 8.3 操作入口与接口

| 动作 | 入口 | 接口 |
|---|---|---|
| 服务清单 | 低代码 → 数据服务（`/app/{appKey}/lowCode/dataService`） | `GET /lowcode/dataService/list` |
| 服务详情 | 数据服务 → 详情 | `GET /lowcode/dataService/{id}` |
| 新建 / 修改 | 数据服务 → 新增 / 编辑 | `POST /lowcode/dataService`、`PUT /lowcode/dataService` |
| 批量新增 | 数据服务 | `POST /lowcode/dataService/batch` |
| 删除 | 数据服务 → 删除 | `DELETE /lowcode/dataService/{ids}` |
| 批量校验（不落库，但会执行 SQL） | 数据服务 → 校验 | `POST /lowcode/dataService/validate`（body 是**数组**） |
| 试运行（不落库，但会执行 SQL） | 数据服务 → 试运行 | `POST /lowcode/dataService/test` |
| 运行时调用 | 运行时 | `POST /api/lc/data-service/{code}`（另有 `POST/GET /api/lc/data-service/{appKey}/{code}`） |
| 运行时配置读取 | 运行时 | `GET /api/lc/data-service/{code}/config` |
| 调用日志 | 数据服务 → 日志 | `GET /lowcode/dataService/log/list`、`DELETE /lowcode/dataService/log/{ids}` |
| **编写 `custom_sql`** | —— | **委托技能**：`data-service-sql-write` |
| **在绑定库干跑 / 试跑 SQL** | 无页面（命令行） | `mysql` 连 `db_{appKey}` 执行 `EXPLAIN <sql>` / `<sql> LIMIT 0`（§1.3.1）；**只读语句安全，写语句见 §8.10 的纪律** |
| **直连绑定库写服务定义** | 无页面（命令行） | `INSERT/UPDATE sys_lc_data_service`；**只在没有可用接口时用**——会绕过 `checkSqlSafe`、`DataServiceSqlNormalizer` 与 `@CacheEvict`，写完必须自查并清结果缓存（§8.8、§8.10） |
| ~~发布 / 下线 / 版本 / 回滚 / 注册状态~~ | —— | ❌ **本平台无此生命周期**：保存即生效，无版本表、无发布状态机 |

> **权限**：写接口需要 `lowcode:dataService:add` / `:edit` / `:remove`；校验与试运行需要 `lowcode:dataService:query`。

### 8.4 服务定义要素（`sys_lc_data_service` 真实字段）

| 要素 | 字段 | 取值 / 要求 |
|---|---|---|
| 服务编码 | `code` | **全系统唯一**；建议 `{表名}_{动作}`。新建时若编码已存在会被拒（`checkCodeUnique`） |
| 服务名称 | `name` | 中文 |
| 服务类型 | `type` | **`'2'` = 自定义 SQL**（本 SKILL 只用这一种）；`'1'` = 基于模型配置 |
| SQL | `custom_sql` | 支持 `:name` 参数绑定；`type='2'` 时必填 |
| 请求参数定义 | `req_params_json` | JSON，覆盖 `custom_sql` 里全部 `:参数` |
| 响应参数定义 | `res_params_json` | JSON，描述返回字段 |
| 关联页面 | `page_id` | 关联 `sys_lc_page_source.id` |
| 功能需求说明 | `requirement_desc` | 写清这个服务取什么、给谁用（排查时非常有用） |
| 状态 | `status` | `'0'` 正常 / `'1'` 停用 |
| 缓存开关 | `is_cache` | **默认 `'0'` 关闭**；`'1'` 开启（见 §8.8） |
| 缓存时长 | `cache_time` | 默认 60 秒 |
| 限流 | `is_limit` / `limit_count` / `limit_time` | 默认 `'0'` 关；开启后由 `DataServiceExecutionEngine` 用 Redis 脚本实现（默认 100 次 / 60 秒） |
| 逻辑删除 | `del_flag` | `'0'` 存在 / `'2'` 删除 |

**本平台不存在的要素**：`apiMethod`（GET/POST 由端点决定）、`paramSchema`（JSON Schema）、`datasourceType`（FORM/SQL）、`transform`（结果转换步骤）、`resultSchema`、`authMode`、`permCode`、`maxRows`、数据源白名单表 `t_lc_datasource`。

### 8.5 SQL 模板规范（★ 硬约束）

本节分两段，**必须都读**：第一段是本 SKILL 要求的纪律，第二段是**平台实际会做什么**。

#### 8.5.1 本 SKILL 要求的纪律（必须遵守）

**（1）参数一律用占位符 `:name`**，由平台做参数绑定——**禁止字符串拼接**，禁止 `?` 与 `#{param}`。写法范例（可选参数用 `:x is null or 列 = :x` 兜底）见**附录 E.1**，此处不重复。

**（2）语句类型**

| 类型 | 允许 | 条件 |
|---|---|---|
| 只读 | `SELECT` / `WITH` / `SHOW` / `DESC` | 默认形态 |
| 写 | `INSERT` / `UPDATE` | **`UPDATE` 必须带 `WHERE`**；`INSERT` 必须显式给 `id`（雪花 BIGINT，无自增） |
| ~~`DELETE`~~ | ⚠️ **不要写** | 平台的 `checkSqlSafe` 把 `delete` 列为敏感词，**含 `DELETE` 的 SQL 根本存不进 `sys_lc_data_service`**（见 §8.5.2）。删除数据请走 `DELETE /lowCode/data/{tableName}/{ids}` |

**（3）字段名逐字一致**：出现在 SQL 里的列名必须是模型真实业务列（`GET /api/lc/model/column/listWithParam` 可查），**无 `f_` 前缀**；逻辑删除用 `del_flag`。

**（4）关联数据要 join 关联表**（§5.5.2（7）给了两条路），**不要凭空假设关联列存在**。

**（5）分页参数命名有硬要求**：分页用 `LIMIT :_offset, :_limit`（**带下划线**）。

#### 8.5.2 平台的实际校验（**弱，不可依赖**）

| | 本 SKILL 要求 | 平台实际 |
|---|---|---|
| 参数化 | 强制 `:name` | 支持但不强制；平台还会**静默帮你改写**（见下） |
| 表名白名单 | 期望有白名单 | **没有白名单表**。`t_lc_datasource` 在当前平台不存在 |
| 禁用关键字 | 完整清单（见附录 E.2） | `checkSqlSafe` 只有弱黑名单：`delete` / `drop` / `alter` / `truncate` / `create` / `rename` / `comment` / `grant` / `revoke` / `commit` / `rollback`。**不含 `insert`、不含 `update`、不拦注释（`--` / `#` / `/* */`）** |
| 多语句 | 禁止 | **不拦，而且引擎主动支持**：非查询语句按 `;` 切开逐条执行并累加影响行数 |
| 干跑验证 | 期望有 | HTTP 层**没有**静态校验。平台内部另有 `LowcodeSqlHelper.validateSql`（含 `EXPLAIN`）但**只走 AI 链路，不暴露 HTTP**；**本 SKILL 的干跑改由 DSH 直连绑定库执行**（§8.2 第 2 步，§1.3.1 允许） |

> **结论：SQL 的正确性完全由本 SKILL 自己负责，平台不会兜底。**
> `checkSqlSafe` 只在**保存时**（`POST` / `PUT /lowcode/dataService`，且 `type='2'` 且 `custom_sql` 非空）跑一次，用 `\b关键字\b` 正则匹配**整条 SQL 的小写形式**——所以连列名里出现 `delete` 都会被拒。

#### 8.5.3 平台会**静默改写**你写的 SQL

写入和执行前，平台会调用 `DataServiceSqlNormalizer.normalize(sql)` 做"毛刺修正"，包括：

- 关键字粘连修正、空 `SELECT ... FROM` 修正；
- `?` 占位符改写成命名参数；
- `CAST(:p AS CHAR)` 补长度、`IFNULL(:p,'')` 改写（避免绑定 NULL 时被滤成 0 行）；
- `WHERE t.列 = :参数` 里"参数名与列名不一致"时**改名**。

另外 `INSERT` 未写 `id` 时，`DataServiceInsertIdInjector` 会**自动注入雪花 id 列和值**。

> **排错提示**：写进去的 SQL 与真正执行的 SQL **可能不完全一样**。报错时按"规范化后"的形态理解，不要只盯着原文。

### 8.6 服务类型（`type`）

| `type` | 含义 | 本 SKILL 怎么用 |
|---|---|---|
| `'1'` | 基于模型配置（`model_id` + `config_json`） | ❌ **本 SKILL 不建**。通用增删改查直接用 `/lowCode/data/{tableName}/...`，不必绕一层 |
| `'2'` | 自定义 SQL（`custom_sql`） | ✅ **本 SKILL 唯一使用的类型** |

> 原技能的 `datasourceType = FORM / SQL` 二选一在本平台不存在；"`FORM` 自动继承行级数据权限"这句话**不适用**——本平台数据服务只有 SQL 一种，**行级过滤一律在 `custom_sql` 里自行表达**。

### 8.7 返回结构（页面里到底拿到什么）

响应结构**由 SQL 形态决定**，不是固定的 `{rows,total,affectedRows}`：

| SQL 类型 | 传入参数 | 返回 |
|---|---|---|
| 查询（`SELECT`/`SHOW`/`DESC`/`EXPLAIN`，或以 `(` 开头的 UNION） | **同时带分页参数**（`page` + `perPage`，或前端命名的 `pageNum` + `pageSize`，引擎会归一化） | `TableDataInfo` → `{ total, rows, code, msg }`（引擎会先 COUNT 再追加 `LIMIT :_limit OFFSET :_offset`，**前提是你没自己写 `limit `**） |
| 查询 | **不带 `page`/`perPage`** | **纯数组** `[ {...}, ... ]`（不是对象！） |
| 写入 | —— | **一个整数**＝累计影响行数（**不是** `affectedRows` 字段） |

**通用数据接口的返回**（页面里另一条常用路径）：

| 场景 | 返回 |
|---|---|
| `GET /lowCode/data/{tableName}/list` | `TableDataInfo` → `{ total, rows, code, msg }` |
| `GET /lowCode/data/{tableName}/{id}`、`POST/PUT/DELETE ...` | `AjaxResult` → `{ code, msg, data }`（**写入结果在 `data` 里**） |

> **接页面前先用 `POST /lowcode/dataService/test` 核对一次真实返回**，再决定页面里怎么取值。**不要照搬旧平台的 `res.affectedRows`**。

### 8.8 缓存与限流

| 事实 | 依据 |
|---|---|
| 缓存是**服务级开关，默认关** | `sys_lc_data_service.is_cache` 默认 `'0'`；只有 `'1'` 才读写缓存 |
| 缓存 key | `{appKey}:lc:api:cache:{code}:{no_params 或 params.hashCode()}`（`DataServiceExecutionEngine.buildCacheKey`） |
| 缓存时长 | `cache_time`，默认 60 秒 |

**两套缓存要分清**（这是容易搞错的一点）：

| 缓存 | 内容 | 谁清它 |
|---|---|---|
| **定义缓存** `lcDataServiceCode`（Spring Cache） | `sys_lc_data_service` 的行 | `POST` / `PUT` / `DELETE /lowcode/dataService` **会自动驱逐**（`SysLcDataServiceServiceImpl` 上的 `@CacheEvict`）；**直连绑定库写 `sys_lc_data_service` 不会触发驱逐**，改完要重启服务或等其自然过期 |
| **结果缓存** `{appKey}:lc:api:cache:{code}:{hash}`（Redis） | 某次查询的**结果集** | **平台没有通用的 HTTP 清理入口**。**直连绑定库改数据后，由 DSH 自己按前缀扫删** `*:lc:api:cache:{code}:*`（key 含参数哈希，无法用精确 key 删除）；平台自己的工作台生成器 `WorkbenchPageGenerator.refreshWorkbenchCache` 也只按 `api_wb_*` 前缀删 |

> **对开发的实际影响**：如果你改的是一条 `is_cache='1'` 的服务，**改完 60 秒内页面可能还拿旧数据**，平台不会替你清。
> **规避办法**：① 走 `POST` / `PUT /lowcode/dataService` 写定义（自动驱逐定义缓存）；② **新建的数据服务一律保持 `is_cache='0'`**；③ 确实需要缓存的，把 `cache_time` 设成本业务可接受的值并在改动说明里写明；④ 直连绑定库改过之后，**按前缀扫删结果缓存**再验收。
> `AgentSnapshotHelper.evictPageDataServiceCache` 那个"兜底清理"方法**只在平台的 AI 管道（`AgentTaskQueueManager`）里被调用**，**不是**给外部调用的 HTTP 接口。

### 8.9 阶段四门禁

- [ ] 每个在线页面用到的服务都在清单里，且 `code` 唯一
- [ ] 所有服务 `type='2'`，`custom_sql` 非空，`req_params_json` 覆盖全部 `:参数`
- [ ] SQL 全部参数化（`:name`）、**无 `DELETE`**、`UPDATE` 带 `WHERE`、表名是本次需求涉及的模型表
- [ ] 关联数据按 §5.5.2（7）实测过取数路径（不是凭旧文档猜的）
- [ ] 每个服务都在**绑定库**里干跑通过（`EXPLAIN` / `LIMIT 0` 无错），或已用 `POST /lowcode/dataService/test` **试运行成功**（查询有数据 / 写入有影响行数）
- [ ] 每个服务都已 `POST` 或 `PUT` **保存**（保存即生效）；直连绑定库写过的，已按前缀清过结果缓存
- [ ] 返回字段与页面里用到的字段**逐字一致**（按 §8.7 的真实结构取值）
- [ ] 新建服务保持 `is_cache='0'`；确需开启的已在交付说明里写明
- [ ] 服务定义只写在 `db_{appKey}` 里（未触碰其它应用库与 `base-ry`）

### 8.10 三种验证方式怎么选（绑定库干跑 / `POST /test` / `POST /validate`）

**默认走绑定库干跑**（平台技能 G4 的做法，§1.3.1 允许）：`mysql` 连 `db_{appKey}`，`EXPLAIN <sql>` 或 `<sql> LIMIT 0`——**不落库、不返回业务数据、不产生副作用**，是验 SQL 最干净的方式。
下面两个平台接口是**替代与补充**，副作用必须知道：

| | 绑定库干跑（**默认**） | `POST /lowcode/dataService/test` | `POST /lowcode/dataService/validate` |
|---|---|---|---|
| 入口 | 命令行 `mysql`（`db_{appKey}`） | 数据服务 → 试运行 | 数据服务 → 校验 |
| body / 输入 | SQL 文本 | `{ code, type, modelId?, customSql, testParams }`——**直接带 SQL 字符串** | **数组**，每个元素是一个 `SysLcDataService` 对象 |
| 是否落库 | ❌ 不落库 | ❌ 不落库 | ❌ 不落库 |
| **是否真的执行 SQL** | ✅ 执行（`EXPLAIN` / `LIMIT 0`，**不返回业务数据**） | ✅ **真的执行**（用你给的 `testParams`，返回真实结果） | ✅ **真的执行**（所有缺失参数被填成 `null`） |
| 编码唯一性检查 | 不做 | 不做 | **做**（已保存的服务必须带上自己的 `id`，否则报"服务编码已存在"） |
| 适用 | **验语法 / 验执行计划 / 无需鉴权** | **验取数口径**（要看真实行数与字段时） | 批量校验候选服务 |

> ⚠️ **后两者都会真的执行 SQL。**
> **只读语句**（`SELECT`）放心用；
> **写入语句**（`INSERT` / `UPDATE`）**会真的写进业务表**——`/validate` 因为参数被填成 `null`，还极易写出脏数据或影响 0 行。
> **纪律**：写类型服务**不要**用 `/validate` 或 `/test` 试跑，改用事务化的业务自测路径（在页面上填表保存，或者用一条等价的 `SELECT` 先验证取数口径）。**必须**在测试环境验证写语句。

---

## 九、阶段五 菜单与权限开发

### 9.1 菜单开发

**先记住平台的机制**：菜单**不是你手工配出来的**，而是**页面发布链路自动建的**（`SysLcDynamicPageServiceImpl.autoCreateMenu`，在发布事务提交后由异步线程 / MQ 触发）。所以没有独立的"生成菜单"接口。

| 动作 | 入口 | 接口 / 机制 |
|---|---|---|
| **自动建菜单** | —— | 由 `POST /api/lowcode/page/publish` **隐式触发**；`isTest=true` 的测试版本**不建菜单** |
| **业务模型引擎生成时建菜单** | 工作门户 / 工作台 / 角色工作门户的「生成」 | 生成动作同时产出页面 + 数据服务 **+ 菜单**（页面确认文案原文："将保存配置并生成工作门户页面、数据服务与菜单"） |
| 菜单清单 / 详情 | 系统设置 → 菜单管理 | `GET /system/menu/list`、`GET /system/menu/{id}` |
| 菜单树（下拉用） | —— | `GET /system/menu/treeselect` |
| 角色已授权菜单树 | 角色管理 → 菜单权限 | `GET /system/menu/roleMenuTreeselect/{roleId}` |
| 新增 / 修改 / 删除 | 菜单管理 | `POST /system/menu`、`PUT /system/menu`、`DELETE /system/menu/{id}` |
| 批量更新 | 菜单管理 | `PUT /system/menu/batchUpdate` |
| ~~生成菜单~~ | —— | ⚠️ **无独立端点**；发布链路内部会建；也可直接用上面的 CRUD 手工补 |
| ~~手机版菜单同步~~ | —— | ❌ **无对应端点** |

**平台自动建出来的菜单长什么样**（发布后可在菜单管理里核对）：

| 层级 | 来源 | `menu_type` | `perms` | `path` |
|---|---|---|---|---|
| 目录（目录菜单） | 模型的 `category_id` 沿 `sys_category_tree` 递归向上 | `M` | `lowcode:cat:{分类节点ID}` | `perms` 的下划线形式 |
| 菜单（页面） | 该页面 | `C` | **`lowcode:page:{modelId}:{pageCode}`** | **`route_path`** |
| 按钮（功能点） | ❌ **平台不自动建** | `F` | 需**手工** `POST /system/menu` | —— |

> 页面菜单的 `component` 在 `route_path` 含 `/dynamic/` 时会写成 `lowCode/dynamicPage/renderer`——这是渲染引擎入口，**不要手改**。
> 分类节点里 `node_value='module_type_root'` 的根节点**不生成目录菜单**。

**规则**

1. 菜单 `path` **以平台生成的 `route_path` 为准**（形如 `/dynamic/{模型表名}/{pageCode}`）。原技能"菜单 `path` 以 `/suite/{套件编码}` 开头"的口径**不适用**——那样写会让菜单打不开页面；
2. 菜单三级：**目录**（对应子系统）/ **菜单**（对应页面）/ **按钮**（对应功能点）；
3. **工作台、工作门户中的子页面、模态承载的二级页面不生成菜单**（由入口按钮 / 路由打开）；
4. H5 那一端**沿用电脑版菜单**（不另建手机版菜单）——由《子系统手机版低代码开发skill.md》处理；**平台没有"手机版菜单同步"端点**；
5. **已生成菜单时才有功能点权限**，前端据此做按钮级权限控制；
6. 初始化时**只展开第一个菜单目录**。

### 9.2 权限开发

| 项 | 当前平台做法 |
|---|---|
| 页面级权限码 | 平台自动生成 **`lowcode:page:{modelId}:{pageCode}`**（`modelId` 为空时退化为 `lowcode:page:{pageCode}`） |
| 目录级权限码 | **`lowcode:cat:{分类节点ID}`** |
| 平台功能点权限码 | 平台内建接口用的是平台自己的码，开发期必须知道：`lowcode:model:*`、`lowcode:dataService:*`、`lowcode:dynamicPage:*`、`lowcode:workbench:*`、`lowcode:workPortal:*`、`ai:assist:*`、`ai:prompt:*` |
| 业务功能点（新增 / 修改 / 删除 / 查看 / 导入 / 导出 / 提交…） | **需手工建按钮菜单**（`menu_type='F'`），`perms` 自定，再给角色授权 |
| 角色授权 | `GET /system/role/list`、`PUT /system/role`、`GET /system/menu/roleMenuTreeselect/{roleId}` |
| 数据范围（角色级） | `PUT /system/role/dataScope` |
| 模型权限（角色 × 模型） | `GET /lowcode/modelRole/listByRole/{id}`、`POST /lowcode/modelRole/saveByRole/{id}` |
| 模型数据范围（角色 × 模型） | `GET /lowcode/modelDataScope/listByRole/{id}`、`POST /lowcode/modelDataScope/saveByRole/{id}` |
| 当前用户在某模型下的权限 | `GET /lowcode/modelRole/currentUserInfo/{modelId}`（页面按钮权限用） |
| **智配权限（角色功能权限的 AI 分配）** | `/app/{appKey}/system/role` 每个角色操作列的「**智配权限**」→ 提示词模板 → AI → 覆盖写该角色的菜单权限（`handleSmartAuth`）。**会覆盖现有菜单权限**，执行前平台会弹确认 |
| **角色工作门户（配置 + 生成）** | 同一页面的「**工作门户**」按钮 → 配置对话框「自动配置」→「生成工作门户」→ `POST /lowcode/roleWorkPortal/generate/{roleId}` → 该角色的门户页面 + 数据服务（+ 菜单） |
| **直连绑定库改权限** | 无页面（命令行）：`sys_role_menu` / `sys_role` 的写入（§1.3.1）。⚠️ 权限集合随登录态缓存在 Redis（`LoginUser`，见 `TokenService` / `SysPermissionService`），**改完授权，已登录用户必须重新登录才生效** |

> **调用方必须带权限身份**：本 SKILL 用到的**所有写接口**（`POST/PUT /api/lc/model/*`、`POST/PUT/DELETE /lowcode/dataService`、`POST /api/lowcode/page/*`、`POST/PUT/DELETE /system/menu`）都带 `@PreAuthorize`。以服务身份自动化调用时需要具备对应权限的账号，或由平台另行提供内部鉴权（**当前平台尚未提供**，见 §12 表末行）。
>
> **原技能"`FORM` 数据源自动继承行级权限、`SQL` 数据源需在 SQL 里显式表达"这句不适用**：本平台数据服务只有 SQL 一种，**行级过滤一律在 `custom_sql` 里自行表达**。

### 9.3 列表页操作按钮开发（工作台入口等）——**当前平台不适用**

> **核验结论**：`listAction` / `listActionFlag` / `listActionLabel` / `listActionSort` / `listActions` 在当前平台源码中**零命中**，`sys_lc_page_source` 也**没有**对应字段。
> **本节描述的"在线页面自声明为列表页操作按钮"能力，当前平台没有实现。**

**因此本 SKILL 不要求做这件事**，也**不接受**把它写进交付清单。

**如果确实需要"勾选 1 条 → 点亮按钮 → 打开工作台"，唯一可行的人工替代是要自己写列表页 Vue 代码**：

| 步骤 | 做法 |
|---|---|
| 1 | 取列表页记录：`GET /api/lowcode/page/source/list?modelId={模型ID}`，找到 `page_code='list'` 的那条 |
| 2 | 取 `vue_source`：`GET /api/lowcode/page/source/{id}?lite=false` |
| 3 | 在 SFC 的 `<script setup>` 里自己维护选中集合，实现"未勾选置灰 / 勾选 1 条点亮" |
| 4 | 点击时 `router.push({ path: '<工作台页面的 route_path>' })`，把行 ID 放进 `query` |
| 5 | 写回：`POST /api/lowcode/page/source/save`；发布：`POST /api/lowcode/page/publish` |

> ⚠️ **这样写出来的按钮不随套件分发**，也不会被平台的页面生成器覆盖保护——**重新生成默认页面会覆盖你的改动**。改动前先确认 `sys_lc_page_source.is_customized`，必要时置 `'1'`。
> 附录 D 保留了原技能的按钮口径文字，**仅供将来平台实现时参考，不得作为开发依据**。

### 9.4 阶段五门禁

- [ ] 每个需要出现在菜单里的页面，其菜单项**已由发布链路生成**（到菜单管理里核对得到）
- [ ] 页面菜单 `path` 等于该页面的 `route_path`（不是 `/suite/...`）
- [ ] 工作台 / 工作门户子页面 / 模态二级页面**没有**生成菜单
- [ ] 业务功能点按钮菜单**已手工建**且与页面动作一一对应
- [ ] 各角色的菜单 / 功能点 / 数据范围已授权；若用了「智配权限」，**已核对它覆盖后的权限没多给也没少给**
- [ ] 若用了角色工作门户：「智配权限」→「工作门户」配置 →「生成工作门户」三步都做过，且门户页面能打开
- [ ] **没有**在交付清单里声称做过"列表页操作按钮配置"（当前平台无此入口）

---

## 十、阶段六 调试、编译发布与版本回滚

### 10.1 在线页面调试

| 手段 | 当前平台做法 |
|---|---|
| ~~在线编译（问题清单）~~ | ⚠️ **无独立编译端点**。改为：发布成功后核对 `sys_lc_page_version.module_path` 已写入（`GET /api/lowcode/page/listVersions`） |
| ~~编译预览（沙箱渲染）~~ | ❌ **无沙箱**。改为：发布后在浏览器打开 `route_path` **实机验证** |
| 取数对照 | 先在数据服务里 `POST /lowcode/dataService/test` 试运行，确认参数与返回字段，再回页面接 |
| 控制台 | ❌ 无 `lc.message` 之类的宿主回传通道；用**浏览器开发者工具**看 Console 与 Network |
| 路由排查 | 页面打不开时先查 `GET /api/lowcode/page/registry?route={route_path}`：返回"未找到路由注册信息"说明**没发布成功**或 `route_path` 不对 |
| 版本对照 | `GET /api/lowcode/page/listVersions?pageCode=&terminalType=pc&modelId=`，确认当前 `current_version` 与你期望的一致 |
| 手机版 | 本平台手机版走 `terminal_type='mobile'` 的**独立页面记录**，按手机屏幕检查：单列、卡片列表、无左右滚动条、触控 ≥44px |

### 10.2 数据服务调试

1. **干跑**：在**绑定库** `db_{appKey}` 里 `EXPLAIN <sql>` / `<sql> LIMIT 0`，先确认语法与执行计划（§8.2 第 2 步）；
2. **试运行**：`POST /lowcode/dataService/test`（body 带 `code` / `type` / `customSql` / `testParams`），核对行数与字段；**写语句会真的写库，见 §8.10**；
3. **生效**：保存即生效（`POST` / `PUT /lowcode/dataService`），**无发布动作、不重启服务**；若定义是**直连绑定库**写进去的，平台不会驱逐定义缓存与结果缓存，要自己按前缀清 Redis（§8.8）；
4. **日志**：`GET /lowcode/dataService/log/list`——记录 `service_code` / `request_params` / `status`（`0` 成功 `1` 失败）/ `error_message` / `cost_time` / `ipaddr`；**直连绑定库改的定义**在平台日志里没有痕迹，改动说明要自己写清楚；
5. **改动留痕**：数据服务**没有版本表、不可回滚**，改 `custom_sql` 前**必须先把原文备份到工作区文件**（这是本阶段唯一能做的"回滚"）。

### 10.3 发布与回滚

| 对象 | 发布 | 回滚 |
|---|---|---|
| 在线页面 | `POST /api/lowcode/page/publish`（body `PagePublishDTO`） | `POST /api/lowcode/page/rollback`（body `PageRollbackDTO`）；版本查 `GET /api/lowcode/page/listVersions` |
| 平台生成的默认页（`list` / `form`） | 同上——**默认页也必须单独发布**（生成时的提示原文："请分别对 list / form 执行编译发布后才会在运行页生效"） | 同上 |
| 数据服务 | **无发布概念，保存即生效** | ❌ **无版本、无回滚** |

**发布纪律**

1. **先服务后页面**——本平台**不在编译期校验引用关系**，因此这条从"平台强制"降级为**团队纪律**（做完清单自检，别指望平台报错）；
2. **发布即生效、不打包不重启**；
3. **发布是同步阻塞的**（旧稿写"异步"是错的）：接口会**阻塞到编译完成**（读超时 120 秒），返回「发布成功」即可继续；**慢不等于失败**。回头查 `module_path` 是稳妥的核对动作；
4. 回滚前先看版本记录（`GET /api/lowcode/page/listVersions`）；
5. **数据服务不可回滚，改前务必备份 `custom_sql`**；
6. **直连绑定库改过 `vue_source` 的页面，必须逐个重新发布**（发布没有批量端点）；改过数据服务定义的，按 §8.8 清缓存。

**测试版与正式版（`isTest`）**

1. **测试版**：`isTest=true` → 版本号固定为 `test`，**不更新路由 `current_version`、不同步菜单**（§7 端点表的说明）；而**该页面若还没有正式版本，运行时会自动回退到 `test` 版本**（`SysLcDynamicPageController` 的 registry 读取分支）——因此**原型页、被改造页的中间验收，用测试版发布就能在浏览器里看到**；
2. **正式版**：`isTest` 缺省/false → 用 `GET /api/lowcode/page/getNextVersion` 建议的 `vX.Y.Z`，更新 `current_version` 并同步菜单；这是**交付/上线**动作；
3. **顺序固定**：先测试版验证 → 再正式版交付（与《04-2》同口径）；
4. **生产口径**：生产上"本地源码优先"（把 `.vue` 放进平台工程 `src/views/pc/dynamic/`）**不存在**——前端是构建产物；所以**原型的浏览器预览、改造中途的预览一律用测试版发布**，不要再依赖写平台工程的 `src/`。

### 10.4 阶段六门禁

- [ ] 在线页面**已发布**，且 `sys_lc_page_version.module_path` 已写入
- [ ] `GET /api/lowcode/page/registry?route={route_path}` 能返回注册信息
- [ ] 数据服务已保存，且**在绑定库干跑通过**（或已试运行成功）
- [ ] **数据服务的 `custom_sql` 改动已留备份**（不可回滚，这条是新增门禁）
- [ ] 直连绑定库改过的对象已清缓存（数据服务）或已重新发布（页面）
- [ ] 发布说明 / 时间点已记录
- [ ] 页面版本记录可查，回滚路径已验证一次
- [ ] 调用日志（`GET /lowcode/dataService/log/list`）无持续报错

---

## 十一、开发完成自检与移交

### 11.1 逐页抽样验证（必须逐项做实）

- [ ] 菜单出现，能进到每个页面
- [ ] 列表有数据，查询 / 重置 / 高级查询 / 分页 / 列设置 / 全屏 / 刷新可用
- [ ] **列表页无「操作」列**；最左侧复选框可用；行内只有首列链接与单元格内的开关 / 状态标签
- [ ] 勾选逻辑：**未勾选时相关按钮置灰**；勾 1 条点亮「修改 / 查看」，勾 ≥1 条点亮「删除 / 导出选中」；顶部显示「已选 N 条」；**换页 / 重新查询后清空选中**
- [ ] 新增 / 修改保存成功，**模态关闭后列表已刷新**
- [ ] 查看页**字段级只读**、灰化不可操作、无保存按钮
- [ ] 关联数据能显示（子表非空）；主模块表单的**选项卡可切换**
- [ ] 在线页面能渲染，图表 / 日历 / 甘特正常，**取到真实数据**
- [ ] 工作台：能打开、左侧选项卡 / 分组正常、右侧一对一 / 一对多分流正确
- [ ] 权限点生效（无权限的角色看不到菜单、点不动按钮）
- [ ] 数据范围生效（本人 / 本部门 / 本单位 / 全部各验一次）

**样式与观感（★ 与原型并排比对）**

观感验收按 **§7.8 的逐项表**与**附录 A 的 12.1–12.9** 执行（底色 / 卡片 / 数据列表 / 查询与按钮卡片 / 表单左右结构 / 查看页 / 状态标签与开关 / 左树 20% / 模态），此处不重复列一遍。
**判据**：与原型并排打开，任何一处不一致即视为该项未完成。

### 11.2 资产清点（移交清单）

| 资产 | 平台落点 | 数量 | 状态 |
|---|---|---|---|
| 子系统（模块分组） | `sys_category_tree`（`category_type='module_type'`） | | |
| 模型 | `sys_lc_model_table` | | |
| 字段（含关联字段） | `sys_lc_model_column` | | |
| 平台生成的默认页面（`list` / `form`） | `sys_lc_page_source` | | 已发布 |
| 在线页面（`terminal_type='pc'`） | `sys_lc_page_source` + `sys_lc_page_version` | | 全部已发布且 `module_path` 已写入 |
| 数据服务 | `sys_lc_data_service`（`type='2'`） | | 全部已保存，且在绑定库干跑通过（或已试运行成功） |
| 菜单 / 功能点 | `sys_menu` / `sys_role_menu` | | 页面菜单已自动生成；按钮菜单已补 |
| 数据服务 `custom_sql` 备份 | 工作区文件 | | 已备份 |
| 直连绑定库的改动记录（改了哪些行、原值是什么） | 工作区文件 | | 已记录（平台日志里没有这些改动） |
| ~~列表页操作按钮~~ | —— | —— | **当前平台无此能力，不列入交付** |

### 11.3 移交与下一步

1. **做工作总结**：本子系统包含哪些模型、哪些页面、哪些数据服务与在线页面、哪些菜单与权限点、**已知限制**（至少写明：① 数据服务不可回滚；② 列表页操作按钮需自写代码且会被重新生成覆盖；③ `is_cache='1'` 的服务改动后有时延；④ 直连绑定库做过的改动**不在平台操作日志里**，只有工作区备份可追溯）；
2. **提醒用户进行功能测试确认**：本 SKILL 到此结束——开发阶段交付的门是"用户做完功能测试确认可用"；
3. 开发阶段遗留的问题按用户反馈修复，修复后重新走**受影响的阶段门禁**（改字段 → 重新生成默认页面；改服务 → 直接保存生效但**要等缓存**；改页面 → 重新发布）；
4. **打包上架不在本 SKILL 范围**：需要打包时按 `docs/子系统套件开发工作步骤和规范说明SKILL.md` §四执行（该文档要求的"工作总结 → 提醒测试 → 取得明确许可"三道门在打包流程内再走一次）。

---

## 十二、常见错误与排查

| 现象 | 根因 | 处置 |
|---|---|---|
| `mysql` 命令被拒绝（"已拒绝访问 …" / "必须在命令里点名绑定库 …"） | 命令里命名了别的库，或一个库名都没点 | 改成显式点名绑定库：`mysql db_{appKey} -e "…"`；**不要**去掉库名、也不要去连别的库（§1.3.1）。守卫来自工作区的绑定，与对话内容无关 |
| 连上库了，但改完数据平台页面没变化 | 改错了库 | 立刻 `SELECT database()` 核对是否为 `db_{appKey}`（§1.3.1）；改错库**没有回滚手段**，只能按备份人工恢复 |
| 想读 `sys_lc_model_table` 却查不到数据 | 连到了平台的 `base-ry`，或连到了别的应用库 | 元数据表在**每个应用库各一份**，必须连 `db_{appKey}`；`base-ry.sys_app` 是平台自己的登记表，**不要查**（§1.3.1） |
| 页面打不开，`/api/lowcode/page/registry` 返回"未找到路由注册信息" | 页面没发布 / `route_path` 不对 | `POST /api/lowcode/page/publish`；核对 `GET /api/lowcode/page/listVersions` 与 `sys_lc_page_registry.route_path` |
| 发布接口很慢（几十秒）以为卡死或失败 | 发布**同步阻塞**到编译完成（读超时 120 秒） | 等它返回；慢不等于失败，返回「发布成功」即继续（§7.3） |
| 以为会收到"已提交发布任务…"的异步通知 | 那段文案**不可达**（服务实现恒按同步完成返回） | 不要等通知；同步返回后直接查 `module_path` |
| 生成了默认页面但运行页还是旧的 | 生成不等于发布 | 对 `list` 与 `form` **分别** `POST /api/lowcode/page/publish` |
| 提交后选项卡里的数据丢了 | 字段没有 `tab_display='1'` | 改字段属性 `tab_display='1'` 并**重新生成**；**不要手改生成出来的页面** |
| 设置了左树但列表页没有左侧树 | 字段不是选择类 / 同时设置了多个左树 / 没保存 | 只用 `select` / `radio` / `cascader` / `tree-select`；同一模型只留一个 `is_tree=1`；`PUT /api/lc/model/column` 保存 |
| 列表页出现横向滚动条 | 业务列过多或未做省略 | 列表列控制在合理数量；长文本列加省略与 `title` |
| 查看页仍可编辑 / 富文本不回显 | 用了"整表单禁用"代替字段级只读 | 用生成器产出的字段级只读规则；不要手改生成页面 |
| 修改页保存后部分字段被清空 | 只提交了部分字段（接口是**局部更新**语义：没带的字段保持原值，**要清空必须显式传空值**） | 整表单保存必须提交**全部字段** |
| SQL 保存时报"安全拦截…检测到敏感词: delete" | `checkSqlSafe` 把 `delete` 列为敏感词 | 删除数据改走 `DELETE /lowCode/data/{tableName}/{ids}`；`custom_sql` 里不要出现 `DELETE` |
| SQL 保存时报其他敏感词 | `drop` / `alter` / `truncate` / `create` / `rename` / `comment` / `grant` / `revoke` / `commit` / `rollback` 之一出现在 SQL 里（含列名 / 注释） | 逐条对照 §8.5.2 与附录 E.2 修正 |
| SQL 保存通过但执行报错 | **平台只做弱黑名单校验，不校验表名 / 列名 / 语法** | 先在**绑定库** `EXPLAIN` / `LIMIT 0` 干跑（§8.2），再用 `POST /lowcode/dataService/test` 实测；核对 `sys_lc_model_column` 的真实列名 |
| 页面拿到的返回不是 `{rows,total}` | 查询没同时带 `page` 与 `perPage`，引擎返回**纯数组** | 按 §8.7 的三种形态分别处理；接页面前先 `test` 一次 |
| 页面里判断 `res.affectedRows` 永远为 undefined | 写类型的返回是**一个整数**（累计影响行数） | 直接判断返回值 > 0 |
| 改了 `custom_sql` 但页面还返回旧数据 | 该服务 `is_cache='1'`，结果缓存在 Redis，**没有 HTTP 清理入口** | 等 `cache_time`（默认 60 秒）；或把 `is_cache` 改为 `'0'` 后保存；直连绑定库改的**要自己按前缀扫删** `*:lc:api:cache:{code}:*`（§8.8） |
| SQL 参数名和列名不一样也能跑 | 平台会**静默改名**（`DataServiceSqlNormalizer`） | 按 §8.5.3 理解；排错时看规范化后的形态 |
| `POST /lowcode/dataService/validate` 报"服务编码已存在" | 该接口会做编码唯一性检查 | 校验已保存的服务时，body 里带上它自己的 `id` |
| `validate` / `test` 之后业务表多了脏数据 | 这两个接口**会真的执行 SQL**，`validate` 还把缺失参数填成 `null` | 见 §8.10；写类型服务不要在测试环境以外试跑 |
| 统计结果与列表对不上 | 关联数据用错了取数路径 | 按 §5.5.2（7）实测：`GET /lowCode/data/{relateTable}/relateList` 或 `JOIN sys_lc_data_relation` |
| 关联数据在 SQL 里 join 后串数据 | `LEFT JOIN sys_category_tree` 漏了 `category_type` 条件 | **`ON` 必须同时匹配联接键与 `category_type`**（§2.3） |
| 用户端 / 门户端打开空白 | 用了在线页面 | 这两端不渲染在线页面，改走**套件源码页面**（薄壳） |
| 菜单看不到 | 页面菜单没自动生成（`isTest` 发布不建菜单）/ 角色未授权 | 用正式版本发布（`isTest=false`）；`GET /menu/roleMenuTreeselect/{roleId}` 核对授权 |
| 菜单点了打不开 | `path` 被手工改成了 `/suite/...` | 恢复为平台生成的 `route_path` |
| 换一个人登录看不到数据 | 数据范围设置 / SQL 未显式表达范围 | 本平台数据服务只有 SQL，**行级过滤一律在 `custom_sql` 里写** |
| **列表页出现「操作」列** | 在列表页 Vue 代码里加了操作列 | 按 §7.8 删掉；行内动作上移到上方按钮卡片，用「勾选 → 点亮 → 点击」替代 |
| **按钮一直可点**（没勾选也能点修改 / 删除） | 未实现点亮规则 | 未勾选时置灰并提示「请先勾选一条记录」；勾 1 条点亮单条类，勾 ≥1 条点亮批量类；换页 / 重新查询后清空选中 |
| **表单字段名在输入框上方且无背景色** | 用了上下结构 | 改回**左右结构**（字段名在左、字段名称单元格加浅背景色 `#f7f9fc`） |
| **左树宽度不是 20%** | 各页自定宽度 | 固定 `width:20%; flex:0 0 20%` |
| **同一条数据在 A 页是胶囊标签、B 页是裸文本** | 组件各写各的 | 统一使用《原型基础样式表》里的状态标签 / 胶囊开关 / 按钮体系 |
| **在线页面落地后观感与原型不一致** | 转换时把原型的 `<style>` 一起删了或改写了 | 按 §7.8 **原文保留《原型基础样式表》**；落地后与原型并排比对 |
| 想给列表页配"工作台入口按钮"却找不到入口 | **当前平台无此能力**（`listAction*` 零命中） | 按 §9.3 自己写列表页 Vue 代码；不要以为有平台配置 |
| 想在平台外自动化调用写接口，被 401 / 403 挡住 | 写接口都要 `lowcode:*` 权限码；平台**尚无服务间鉴权入口** | **当前平台无对应入口**。需人工以具备权限的账号操作，或先请平台补服务间鉴权接口 |

---

## 附录 A 一页纸检查表

**总则**

0. **只连绑定库 `db_{appKey}`**：不连其它应用的库、不连 `base-ry`、不 `SHOW DATABASES`；连上先 `SELECT database()` 自检（§1.3.1）。有平台接口的动作优先走接口，其余可直连绑定库执行 SQL。

**表单与字段（阶段一）**

1. 模型齐全、顺序按业务流程、**主模块第一**；**没有空模型**（`GET /api/lc/model/column/listWithParam` 非空）。
2. 字段顺序 = 重要程度 + 操作先后 + 类型；**富文本排最后**；资源分配类模型有过程与结果字段。
3. 字段物理名**无 `f_` 前缀**、无保留字、**未重复设计 §5.4.3 的 12 个平台自带列**；`component_type` 全部能在 `pc-element.js` 找到。
4. **主模块加关联字段，子模块不加**；关联方向唯一。
5. `relate_type`：他表 > 5 个字段或有富文本 / 上传 → `insert`（添加他表数据），否则 `select`（选择他表数据）。
6. `select_limit`：一对一 = **1**，否则按业务上限。
7. `tab_display`：单条主数据关联的他表数据可能 > 8 条 → **`'1'`**。
8. 关联取数路径已**实测**（`relateList` 或 `JOIN sys_lc_data_relation`），不是照旧文档猜的。

**零代码成果就绪确认（阶段二）**

9. 目标模型的**默认 `list` 页与 `form` 页都已存在**且 `vue_source` 非空（`GET /api/lowcode/page/source/list?modelId=`）。
10. 左树取最重要最常用的选择类字段（< 4 节点不做树；一模型一左树；与所属部门二选一）→ `sys_lc_model_column.is_tree`。
11. 有图片上传字段 → 配 **模型级** `list_display_type` + `display_image_field`（**没有**逐字段"左图"开关）。
12. 走业务模型引擎时：配置行已存在且**已调用对应 `generate` 接口生成**（附录 G）。

**样式与观感（承接原型，逐条对照原型 SKILL §12 与附录 H）**

12.1 每页**原文保留《原型基础样式表》**；不引外部样式表与 CDN；**不覆盖宿主字号**（正文 14px / 控件 13px / 指标标签 12px）。
12.2 页面底色 `#f5f7fa`，内容在**白色卡片**里；**数据列表**套白卡片容器 + **渐变表头** + **偶数行斑马纹** + **悬浮整行高亮**。
12.3 **查询条件区与操作按钮区各是独立白色卡片**；控件与按钮统一 32px 高。
12.4 **表单默认左右结构**（字段名在左、**字段名称单元格加浅背景色 `#f7f9fc`**）；必填字段名称后加红色 `*`；页脚**吸底**。
12.5 **查看页字段值浅灰底 + 灰字 + `not-allowed`**；富文本为只读文本块。
12.6 状态类字段用**胶囊状态标签**；开关类字段用**胶囊开关**；图标用 Element Plus 图标或**内联 SVG**（**无 emoji、无图标字体**）。
12.7 **左树宽度固定 20%**；选项卡为**胶囊条且吸顶**；空态为**斜纹虚线块 + 业务文案**。
12.8 列表页三段式结构固定：**左树 20% → 查询卡片 → 操作卡片 → 数据列表卡片**。
12.9 落地后**与原型并排比对观感**：底色、卡片、表头、斑马纹、按钮形态与高度、字段单元格背景、模态外观——**不一致即视为未完成**。

**在线页面（阶段三）**

13. 代码形态是 **Vue SFC**；import 白名单内；无 `@/api/*`、`@/store/*`、`@/components/*`；独立开发模式无 `lc-*`。
14. `page_code` / `terminal_type='pc'` / `model_id` / `page_function_type` 已填对。
15. **已发布**且 `module_path` 已写入 `sys_lc_page_version`；浏览器实机打开 `route_path` 成功。

**数据服务（阶段四）**

16. SQL 全部参数化 `:name`；**无 `DELETE`**；`UPDATE` 带 `WHERE`；表名是本次需求的模型表。
17. 每个服务都在**绑定库**里干跑通过（`EXPLAIN` / `LIMIT 0` 无错），然后 `POST`/`PUT` **保存**（保存即生效）；直连写过的已清缓存。
18. 关联数据 **join `sys_lc_data_relation` 或走 `relateList`**；字典翻译的 `LEFT JOIN sys_category_tree` **带 `category_type`**。
19. 字段名与返回字段**逐字一致**；按 §8.7 的真实返回结构取值（数组 / `{rows,total}` / 整数）。
20. 新建服务保持 `is_cache='0'`；`custom_sql` 已**备份到工作区**（数据服务不可回滚）。
21. H5（手机版）那一端不在本 SKILL 范围；两端共用同一套数据服务。

**菜单与权限（阶段五）**

22. 页面菜单**由发布链路自动生成**，`path` = `route_path`；工作台 / 子页面**不生成菜单**。
23. 业务功能点按钮菜单**已手工补建**并授权；数据范围逐角色设置。
24. **没有**声称做过"列表页操作按钮配置"（当前平台无此入口）。

**收尾（阶段六）**

25. 逐页抽样验证全过（菜单 / 列表 / 表单 / 关联 / 权限 / 数据范围 / 观感）。
26. 数据服务调用日志无持续报错；页面回滚路径已验证一次。
27. 资产清点齐备；**做工作总结并提醒用户做功能测试**。
28. **本 SKILL 不做打包上架**——打包按套件 SKILL §四执行。

---

## 附录 B 接口与表速查（当前平台）

> 本附录中的所有端点与表名均来自当前平台源码与建表脚本（`huidiandian-expand/huidiandian-lowCode`、`huidiandian-admin`、`huidiandian-expand/huidiandian-ai`、`sql/init.sql`、`sql/base-ry.sql`）。
> 图例：✅ 等价可用 ｜ ⚠️ 语义有差异 ｜ ❌ 当前平台不存在
> **凡标 ❌ 的动作，先看 §1.3.1**：若它是"没有 HTTP 入口"而不是"平台做不了"，**允许直连绑定库 `db_{appKey}` 用 SQL 完成**；只有两者都做不到才是真正的人工替代。

### B.1 子系统 / 模型 / 字段

| 动作 | 接口 |
|---|---|
| 子系统（模块分组）清单 / 树 / 详情 / 增 / 改 / 删 / 批量存 | `GET /system/categoryTree/list`、`GET /system/categoryTree/tree`、`GET /system/categoryTree/{id}`、`POST /system/categoryTree`、`PUT /system/categoryTree`、`DELETE /system/categoryTree/{id}`、`POST /system/categoryTree/batchSave` |
| 子系统元数据（`sys_lc_subsystem`） | `GET /lowcode/subsystem/list`、`GET /lowcode/subsystem/{id}`、`POST /lowcode/subsystem`、`PUT /lowcode/subsystem`、`DELETE /lowcode/subsystem/{ids}` |
| 模型分页 / 详情 / 新建 / 修改 / 删除 / 批量 | `GET /api/lc/model/table/page`、`GET /api/lc/model/table/{id}`、`POST /api/lc/model/table`（**执行 `CREATE TABLE`**）、`PUT /api/lc/model/table`、`DELETE /api/lc/model/table/{id}?isPhysical=`、`POST /api/lc/model/table/batchUpdate` |
| 字段分页 / 清单 / 详情 / 增 / 改 / 批量存 / 排序 / 删 | `GET /api/lc/model/column/page`、`GET /api/lc/model/column/listWithParam`、`GET /api/lc/model/column/{id}`、`POST /api/lc/model/column`（**执行 `ADD COLUMN`**）、`PUT /api/lc/model/column`、`POST /api/lc/model/column/batchSave`、`PUT /api/lc/model/column/sort`、`DELETE /api/lc/model/column/{id}?isPhysical=` |
| 字段配置读取 / 业务字段简表 | `GET /api/lc/model/column/getConfig`、`GET /api/lc/model/column/businessSimple` |
| 运行时表信息 | `GET /lowCode/model/table/info/{tableName}` |
| 模块字段齐备性校验 | ❌ **不存在**（原 `/ai/system-asset/module-field-check`）。改用自检清单（§5.6） |
| 模型复制 / 批量删除 | ❌ **不存在** |

### B.2 在线页面（与平台生成的默认页面）

| 动作 | 接口 |
|---|---|
| 页面清单 / 详情 | `GET /api/lowcode/page/source/list`、`GET /api/lowcode/page/source/{id}?lite=` |
| 新建 / 修改 | `POST /api/lowcode/page/source/save`（**`id` 为空即新建**） |
| 删除 | `DELETE /api/lowcode/page/source/remove/{ids}`、`DELETE /api/lowcode/page/source/removeByCode/{pageCode}`（可带 `?isPhysical=`） |
| 编译发布 | `POST /api/lowcode/page/publish`（body `PagePublishDTO`） |
| 版本 / 建议下一版本 / 回滚 | `GET /api/lowcode/page/listVersions`、`GET /api/lowcode/page/getNextVersion`、`POST /api/lowcode/page/rollback`（body `PageRollbackDTO`） |
| 运行时路由解析 | `GET /api/lowcode/page/registry?route=`（`@Anonymous`） |
| 推导详情页路由 | `GET /api/lowcode/page/customDetailPage?tableName=&terminalType=pc`（`@Anonymous`） |
| 多应用变体 | 上述端点大多有 `/{appKey}/...` 形式 |
| 从模型**生成**默认页面 | ❌ **无 REST 入口**——是**前端 SFC 生成器**（`huidiandian-ui/src/utils/sfcGenerator.js`），入口 `dynamicPage` 页的「生成默认页面」按钮 |
| 只编译不落库 / 沙箱渲染 / 下线 | ❌ **均不存在** |
| 页面设计开发工作台 `/page/design/*`（14 个端点） | ❌ **整块不存在**；本平台不需要它——DSH 对话 + 直接调上面的页面端点就是工作台 |

### B.3 数据服务

| 动作 | 接口 |
|---|---|
| 清单 / 详情 / 增 / 改 / 批量增 / 删 | `GET /lowcode/dataService/list`、`GET /lowcode/dataService/{id}`、`POST /lowcode/dataService`、`PUT /lowcode/dataService`、`POST /lowcode/dataService/batch`、`DELETE /lowcode/dataService/{ids}` |
| 批量校验（不落库，**但会执行 SQL**） | `POST /lowcode/dataService/validate`（body 为数组） |
| 试运行（不落库，**但会执行 SQL**） | `POST /lowcode/dataService/test` |
| 运行时调用 / 配置读取 | `POST /api/lc/data-service/{code}`（另有 `POST/GET /{appKey}/{code}`）、`GET /api/lc/data-service/{code}/config` |
| 调用日志 | `GET /lowcode/dataService/log/list`、`DELETE /lowcode/dataService/log/{ids}` |
| 发布 / 下线 / 版本 / 回滚 / 注册状态 | ❌ **全部不存在**（保存即生效） |
| 草稿表暴露的 HTTP 接口 | ❌ `sys_lc_data_service_draft` **无 accept/reject 接口** |

### B.4 运行时业务数据（`/lowCode/data/{tableName}/...`）

| 动作 | 接口 |
|---|---|
| 列表 / 关联列表 | `GET /lowCode/data/{tableName}/list`（`TableDataInfo`）、`GET /lowCode/data/{tableName}/relateList` |
| 详情 / 按参数取详情 | `GET /lowCode/data/{tableName}/{id}`、`GET /lowCode/data/{tableName}/getInfoByParams` |
| 新增 / 保存或更新 / 批量新增 | `POST /lowCode/data/{tableName}/batch`、`POST|PUT /lowCode/data/{tableName}` |
| 修改 / 批量修改 / 删除 / 批量删除 | `PUT /lowCode/data/{tableName}/{id}`、`PUT /lowCode/data/{tableName}/batch`、`DELETE /lowCode/data/{tableName}/{ids}`、`POST /lowCode/data/{tableName}/batchDelete` |
| 关联字段 / 关联关系 | `GET /lowCode/data/{tableName}/relate-fields`、`GET /lowCode/data/{tableName}/{id}/relations/{columnName}`、`GET /lowCode/data/{tableName}/{id}/relations/batch`、`POST /lowCode/data/relations/bind`、`POST /lowCode/data/relations/unbind` |
| 导入导出 | `POST /lowCode/data/{tableName}/import`、`GET /lowCode/data/{tableName}/importTemplate`、`GET /lowCode/data/{tableName}/export` |
| 工作流 | `POST /api/lc/flow/submit`、`/batchSubmit`、`/approve`、`/batchApprove`、`/reject`、`/batchReject`；模型开关 `sys_lc_model_table.is_workflow_enabled` |
| 文件 | `POST /lowCode/file/upload/{tableName}`、`GET /lowCode/file/preview`、`/download` |

### B.5 菜单与权限

| 动作 | 接口 |
|---|---|
| 菜单清单 / 详情 / 树 / 增 / 改 / 删 / 批量 | `GET /system/menu/list`、`GET /system/menu/{id}`、`GET /system/menu/treeselect`、`POST /system/menu`、`PUT /system/menu`、`DELETE /system/menu/{id}`、`PUT /system/menu/batchUpdate` |
| 角色已授权菜单树 | `GET /system/menu/roleMenuTreeselect/{roleId}` |
| 角色 | `GET /system/role/list`、`GET /system/role/{id}`、`POST /system/role`、`PUT /system/role`、`DELETE /system/role/{ids}`、`PUT /system/role/dataScope`、`GET /system/role/optionselect` |
| 模型权限（角色 × 模型） | `GET /lowcode/modelRole/listByRole/{id}`、`POST /lowcode/modelRole/saveByRole/{id}`、`GET /lowcode/modelRole/currentUserInfo/{modelId}` |
| 模型数据范围（角色 × 模型） | `GET /lowcode/modelDataScope/listByRole/{id}`、`POST /lowcode/modelDataScope/saveByRole/{id}` |
| 生成菜单 | ⚠️ **无独立端点**——由页面发布链路自动创建 |

### B.6 业务模型引擎（★ 技能原先完全未覆盖的一层）

| 能力 | 生成器 | 生成接口 | 配置表 |
|---|---|---|---|
| 工作台 | `WorkbenchPageGenerator.generate` | `POST /lowcode/workbench/generate/{id}` | `sys_lc_workbench_config` |
| 工作门户 | `WorkPortPortalPageGenerator` | `POST /lowcode/workPortal/generate/{id}` | `sys_lc_work_portal_config` |
| 角色工作门户 | `RoleWorkPortalPageGenerator` | `POST /lowcode/roleWorkPortal/generate/{roleId}` | `sys_lc_role_work_portal` |

| 配置表的配套接口 | 接口 |
|---|---|
| 工作台 | `GET /lowcode/workbench/list`、`GET /lowcode/workbench/{id}`、`POST /lowcode/workbench`、`PUT /lowcode/workbench`、`DELETE /lowcode/workbench/{ids}`、`GET /lowcode/workbench/configJson/{id}`、`GET /lowcode/workbench/relatedModels?modelId=` |
| 工作门户 | `GET /lowcode/workPortal/list`、`GET /lowcode/workPortal/{id}`、`POST /lowcode/workPortal`、`PUT /lowcode/workPortal`、`DELETE /lowcode/workPortal/{ids}`、`GET /lowcode/workPortal/configJson/{id}`、`GET /lowcode/workPortal/models`、`/subModels`、`/pages` |
| 角色工作门户 | `GET /lowcode/roleWorkPortal/byRole/{roleId}`、`GET /lowcode/roleWorkPortal/defaults/{roleId}`、`POST /lowcode/roleWorkPortal`、`PUT /lowcode/roleWorkPortal`、`POST /lowcode/roleWorkPortal/generate/{roleId}`、`GET /lowcode/roleWorkPortal/configJson/{roleId}` |
| 提示词模板 | `GET /ai/prompt/list`、`GET /ai/prompt/{id}`、`POST /ai/prompt`、`PUT /ai/prompt`、`DELETE /ai/prompt/{ids}`、`GET /ai/prompt/detail`、`GET /ai/prompt/link`、`POST /ai/prompt/syncFromMaster` |

### B.7 关键数据表

> **这些元数据表在每个应用库 `db_{appKey}` 里各有一份**（应用建库时按 `sql/init.sql` 初始化，见 `AppDatabaseServiceImpl.createAndMountAppDatabase`）。
> 读它们**可以直连绑定库**，也可以走上面的接口；**平台自身的 `base-ry` 只登记应用（`sys_app`），不要在那里做开发期查询**（§1.3.1）。

| 内容 | 表 |
|---|---|
| 应用系统 | `sys_app`（`app_key`，每个子应用一个库 `db_{appKey}`） |
| 模块分组 / 页面功能类型 / 字段分类 / **字段级数据字典** | `sys_category_tree`（**多用途，靠 `category_type` 区分**，见 §2.2） |
| 子系统元数据 | `sys_lc_subsystem` |
| 模型（表元数据） | `sys_lc_model_table` |
| 字段（列元数据 + 字段属性） | `sys_lc_model_column` |
| 数据行关联 | `sys_lc_data_relation`（`main_table` / `main_id` / `field_name` / `relate_table` / `relate_id` / `sort_order`） |
| 页面源码 | `sys_lc_page_source`（`vue_source`） |
| 页面版本与产物 | `sys_lc_page_version`（`module_path`） |
| 页面路由注册 | `sys_lc_page_registry`（`route_path` / `current_version`） |
| 页面发布灰度策略 | `sys_lc_page_publish_strategy` |
| 数据服务（定义 / 草稿 / 日志） | `sys_lc_data_service` / `sys_lc_data_service_draft` / `sys_lc_data_service_log` |
| 业务模型引擎配置 | `sys_lc_workbench_config` / `sys_lc_work_portal_config` / `sys_lc_role_work_portal` |
| 组件库 | `sys_lc_component`（`vue_content` / `backend_script` / `ddl_script`） |
| 构建产物清理 | `sys_lc_build_artifact_cleanup` |
| 菜单与角色菜单 | `sys_menu` / `sys_role_menu` |
| AI 提示词模板 | `ai_prompt`（实体 `Prompt`，见 `PromptMapper.xml`） |

**已确认不存在、不得再引用的旧表**：`t_form_category`、`t_form_design`、`t_form_page`、`t_form_data_*`、`t_form_data_relation`、`t_lc_page`、`t_lc_api`（`_version` / `_log`）、`t_lc_datasource`、`t_lc_publish_log`、`t_menu` / `t_role_menu`。

### B.8 运行路径速查

| 对象 | 路径 |
|---|---|
| 页面运行路由 | `sys_lc_page_registry.route_path` = `/dynamic/{模型表名或 page_category}/{pageCode}`；手机端 `/mobile/dynamic/...`；`/app/{appKey}` 前缀会被路由守卫剥离 |
| 数据服务运行路径 | `POST /api/lc/data-service/{code}`，子应用 `POST /api/lc/data-service/{appKey}/{code}` |
| 业务数据通用路径 | `/lowCode/data/{tableName}/...` |
| 前端源码落盘 | `huidiandian-ui/src/views/pc/dynamic/<folder>/<page_code>.vue` |
| 编译产物 | `modules/<appId>/<模型表名或 default>/<pageCode>/<version>/<artifactId>/` |

### B.9 当前平台**不存在**的入口（写作黑名单）

`/lc/page/compile`、`/lc/page/render`、`/lc/page/offline`、`/page/design/*`（全套）、`/lc/api/*`（全套）、`/formCategory/*`、`/formDesign/*`、`/formPage/*`、`/ai/system-asset/module-field-check`、`/lc-page/{pageCode}`、`/lc-api/{apiCode}`、`listAction*` 系列、`lc.*` 沙箱 API、数据服务发布 / 下线 / 版本 / 回滚、手机版菜单同步、数据源白名单、`transform` 结果转换、`maxRows`。

---

## 附录 C 字段属性配置项清单（`sys_lc_model_column` 真实字段名）

> 原技能附录 C 的"逐字段 12 项"对应的是**另一代平台**的独立集中配置表。
> 当前平台**没有独立的集中配置表**——字段属性**就是** `sys_lc_model_column` 的列。下表是该表的完整可配字段（依据 `sql/init.sql` 的建表语句）。
> 读写接口：`POST` / `PUT /api/lc/model/column` 或 `POST /api/lc/model/column/batchSave`；读：`GET /api/lc/model/column/listWithParam` / `GET /api/lc/model/column/{id}`。

| 分类 | 字段 | 类型 / 取值 | 口径与约束 |
|---|---|---|---|
| 归属 | `table_id` | bigint | 所属模型 ID（`sys_lc_model_table.id`） |
| 标识 | `column_name` | varchar(100) | **物理列名**，无前缀；同一模型下不可重名 |
| 标识 | `column_comment` | varchar(255) | 中文名（页面标签） |
| 类型 | `column_type` | varchar(100) | 物理类型（`VARCHAR(255)` / `BIGINT` / `DATETIME` …） |
| 类型 | `component_type` | varchar(100) | 控件类型，映射见 `pc-element.js` |
| 类型 | `column_category` | varchar(20) | `business`（业务字段，默认）/ `default`（平台默认字段） |
| 排序 | `sort_order` | int | 排序值；批量调整用 `PUT /api/lc/model/column/sort` |
| 显示 | `span` | int，默认 12 | 前端展示跨度（列宽） |
| 校验 | `is_required` | tinyint(1)，默认 0 | 是否必填 |
| 校验 | `is_unique` | tinyint(1)，默认 0 | 是否唯一 |
| 校验 | `min_length` / `max_length` | int | 长度范围 |
| 校验 | `min_value` / `max_value` | decimal(18,4) | 数值范围 |
| 校验 | `match_reg_exp` | text | 正则校验（`input` / `textarea` 可用） |
| 页面显示 | `is_list` | tinyint(1)，默认 1 | 列表页显示 |
| 页面显示 | `is_query` | tinyint(1)，默认 0 | 查询条件 |
| 页面显示 | `is_insert` | tinyint(1)，默认 1 | 新增页显示 |
| 页面显示 | `is_edit` | tinyint(1)，默认 1 | 修改页显示 |
| 页面显示 | `is_detail` | tinyint(1)，默认 1 | 详情页显示 |
| 页面显示 | `is_export` | tinyint(1)，默认 1 | 作为导出列 |
| 页面显示 | `is_import` | tinyint(1)，默认 1 | 作为导入列 |
| 样式 | `is_tree` | tinyint(1)，默认 0 | **左树显示**。仅对 `select` / `radio` / `cascader` / `tree-select` 开放；同一模型**只能一个**（平台自动清除其它） |
| 样式 | `tab_display` | varchar(100)，`'1'` / `'0'` | **选项卡显示**。`'1'` 时该字段成为独立选项卡，选项卡名 = `column_comment` |
| 样式 | `date_format` | varchar(64) | 日期格式（如 `YYYY-MM-DD`） |
| 选项 | `option_type` | varchar(20) | `text`（手填 `options`，物理列 `VARCHAR`）/ `remote`（挂数据字典分类树） |
| 选项 | `options` | text | `option_type='text'` 时的选项内容 |
| 关联 | `relate` | varchar(255) | 关联模型（表名）。`component_type='input-relate'` 时使用 |
| 关联 | `relate_type` | varchar(100) | `select`（选择他表数据）/ `insert`（添加他表数据）/ `part_fill` / `multi_module` / `quick_add` |
| 关联 | `select_limit` | int，最小 1 | 数量限制；**`1` = 一对一**（运行时据此决定右侧渲染形态） |
| 关联 | `relate_search` | text | 关联搜索条件，格式 `key=value,key2=value2` |
| 生命周期 | `del_flag` | char(1)，默认 `'0'` | 逻辑删除 |

**本平台不存在的字段属性**：`required` / `unique` / `queryShow` / `listShow` / `addShow` / `editShow` / `viewShow` / `exportable` / `importable` / `leftTree` / `tab` / `leftImage`（这些是旧平台的集中配置字段名）；也**没有**独立的 `field_config` 表。

> **保存请求体形态**：直接把上表的字段名平铺成 JSON 对象 POST/PUT 即可（如 `{"tableId":..., "columnName":"device_name", "componentType":"input", "isList":1, ...}`）。
> **批量**用数组：`POST /api/lc/model/column/batchSave`，body 为 `SysLcModelColumn[]`。

---

## 附录 D 列表页操作按钮的三种目标与配置口径（**当前平台不适用**）

> # ⚠️ 本附录整体标记为「当前平台不适用」
>
> **核验结果**：`listAction` / `listActionFlag` / `listActionLabel` / `listActionSort` / `listActions` 在当前平台源码中**零命中**；`sys_lc_page_source` 也没有对应字段。
>
> **本文以下内容保留仅供将来平台实现时参考，不得作为开发依据。**
> 需要"勾选 → 点亮 → 打开工作台"时，唯一可行的是**自己写列表页 Vue 代码**（见 §9.3），并在 `is_customized` 上做标记以防被重新生成覆盖。

### D.1 按目标类型（留档）

| `actionType` | 目标 | 必填项 | 打开方式 | 传参 |
|---|---|---|---|---|
| `LC_PAGE` | 在线页面 | `targetCode` = 在线页面编码 | 模态窗口 | 当前行 ID |
| `SUITE_VIEW` | 套件源码页面（薄壳 Vue） | `component` = 页面路径 | 模态窗口 | `row-id` 属性 |
| `FORM_PAGE` | 平台生成的页面 | `targetMenuName` / `targetFormName` = 目标模型的管理端列表菜单名 | 模态窗口内渲染该模块自己的列表页 | 按菜单解析页面 ID |

### D.2 两种配置方式（留档）

**方式一（原推荐）：在线页面自声明** —— `listActionFlag = 1` / `listActionLabel` / `listActionSort`；生效条件：`related_form_id` 指向本模型 **且** 页面状态为 ONLINE。

**方式二：列表页页面配置** —— 在列表页的 `pageConfig` 里追加 `listActions` 数组，随页面一起编译生效。

> **在当前平台，方式一的两个前提都不成立**：`related_form_id` 与 `list_action_flag` 字段都不存在。
> 方式二依赖的 `GET /formPage/detail?id=` / `POST /formPage/update` **也不存在**；当前平台的等价 CRUD 是 `GET /api/lowcode/page/source/{id}` 与 `POST /api/lowcode/page/source/save`（配合 `page_type` / `vue_source`），**但平台不会把 `pageConfig` 里的 `listActions` 渲染成按钮**。

### D.3 通用规则（留档）

1. `label` 用**主模块名称 + 工作台**（工作台类）；
2. `sort` 升序决定按钮顺序，**不依赖创建顺序**；
3. 打开方式一律**模态**，方便用户返回列表；
4. `needSingleSelection = true` 时**勾选恰好 1 条才点亮**；
5. 改完按钮配置**必须重新编译该列表页**；
6. **列表页不设操作列**：这些按钮就是行内动作的**唯一入口**（**这一条仍然有效**，只是入口要自己写）；
7. **勾选规则与按钮一致**：勾选**恰好 1 条**点亮「修改 / 查看」类，勾选 **≥1 条**点亮「删除 / 导出选中」类；列表顶部显示「已选 N 条」，**换页或重新查询后清空选中集合**；
8. 按钮的**形态与高度**遵循《原型基础样式表》：主按钮每屏最多一个、删除类用危险按钮并二次确认、按钮高 32px。

---

## 附录 E 数据服务 `custom_sql` 规范

> **适用对象**：`sys_lc_data_service.custom_sql`（**不是**旧平台的 `t_lc_api`）。
> **编写委托**：平台技能 `data-service-sql-write`（它只输出 SQL 正文到 `dataServiceSql/<code>.sql`，**不落库**）。
> **落库方式二选一**：优先 `POST` / `PUT /lowcode/dataService`；无接口可用时直连**绑定库**写 `sys_lc_data_service`（§1.3.1）。
> **干跑验证**：平台技能 G4 的"本地 `mysql EXPLAIN/LIMIT0` 干跑"**在本 SKILL 里是允许且默认的做法**（连 `db_{appKey}`）；与两个平台接口的分工见 §8.10。

### E.1 正确写法

```sql
-- 只读查询（推荐形态）：可选参数用 ":x is null or 列 = :x" 兜底
select r.record_no, r.device_name, r.result, r.check_time, p.plan_name
  from lc_device_check r
  left join lc_device_plan p on p.id = r.plan_id
 where r.del_flag = '0'
   and (:deviceType is null or r.device_type = :deviceType)
   and (:planId is null or r.plan_id = :planId)
 order by r.check_time desc
```

```sql
-- 字典翻译：LEFT JOIN sys_category_tree 的 ON 必须同时约束 category_type
select d.device_name,
       cat.node_name as device_typeName
  from lc_device d
  left join sys_category_tree cat
         on cat.id = d.device_type and cat.category_type = 'lc_device_device_type'
 where d.del_flag = '0'
```

```sql
-- 关联数据（一对多）：join 关联表（关联字段也在主表上有一个物理列，见 §5.5.2（7））
select d.item_name, d.result
  from lc_check_item d
  join sys_lc_data_relation rel
    on rel.relate_table = 'lc_check_item' and rel.relate_id = d.id
 where rel.main_table = 'lc_device_check'
   and rel.field_name  = 'check_items'
   and rel.main_id     = :rowId
```

```sql
-- 写入（UPDATE 必须带 WHERE；INSERT 必须显式给雪花 id）
update lc_device_check
   set audit_status = :status, check_time = now()
 where id = :rowId and del_flag = '0'
```

> 与原型/旧平台的三点差异：① 业务表名是 `lc_*`（**不是** `t_form_data_*`）；② 业务列**无 `f_` 前缀**；③ 逻辑删列是 **`del_flag`**（**不是** `deleted_flag`）。

### E.2 纪律清单（**平台不校验，本 SKILL 必须自觉遵守**）

| 禁止项 | 说明 |
|---|---|
| 字符串拼接参数 | 一律用 `:name` 占位；禁用 `?` 与 `#{param}` |
| **`DELETE` 语句** | ⚠️ 平台 `checkSqlSafe` 把 `delete` 列为敏感词，**含 `DELETE` 的 SQL 会被拒绝保存**。删除数据走 `DELETE /lowCode/data/{tableName}/{ids}` |
| 多语句 | SQL 里出现分号即视为错误（**平台不拦，而且会逐条执行**——见 §8.5.2） |
| SQL 注释 | `--`、`#`、`/* */`（平台**不拦**，但注释会影响 `;` 切分，风险自担） |
| DDL 与危险语句 | `drop` / `alter` / `create` / `truncate` / `replace` / `rename` / `grant` / `revoke` / `comment` / `exec` / `call` / `merge` |
| 文件与系统表 | `outfile` / `dumpfile` / `load_file` / `information_schema` / `performance_schema` / `mysql.` / `sys.`（**注意**：DSH 自己连库做元数据核对时读 `information_schema` 是允许的，§1.3.1；这条禁的是**写进 `custom_sql`**） |
| 事务与锁 | `set` / `commit` / `rollback` / `lock` / `unlock` / `handler` / `prepare` |
| 危险函数 | `sleep` / `benchmark` |
| 表名越界 | 只允许**本次需求涉及的模型表**与平台系统表，且只能落在**绑定库 `db_{appKey}`** 内（**平台没有白名单表，全靠自觉**；跨库写法 `db_xxx.表名` 一律禁止） |
| 无 `WHERE` 的写语句 | `UPDATE` 必须带 `WHERE` |
| `INSERT` 不写 `id` | 业务表主键是雪花 BIGINT，无自增 |
| 分页参数写错 | 必须是 `LIMIT :_offset, :_limit` |

### E.3 平台实际校验强度（**弱于本清单，不可依赖**）

| | 本清单要求 | 平台实际 |
|---|---|---|
| 参数化 | 强制 | 支持但**不强制**；`?` 还会被平台静默改写 |
| 表名白名单 | 有 | ❌ **无白名单表** |
| 禁用关键字 | 完整清单 | `checkSqlSafe` 弱黑名单（11 个词，见 §8.5.2） |
| 多语句 / 注释 | 禁止 | ❌ **不拦** |
| 干跑验证 | 有（连绑定库 `EXPLAIN` / `LIMIT 0`，§8.2） | ❌ HTTP 层**无**；静态校验只在 AI 链路的 `LowcodeSqlHelper.validateSql`（含 `EXPLAIN`）里 |

> **结论：SQL 的正确性由本 SKILL 自己负责，平台不会兜底。**

### E.4 返回结构（已实测）

| 场景 | 返回 |
|---|---|
| 查询 + 同时带 `page` 与 `perPage` | `TableDataInfo` → `{ total, rows, code, msg }` |
| 查询（不分页） | **纯数组** `[ {...} ]` |
| 写入 | **整数**＝累计影响行数 |
| 通用列表 `GET /lowCode/data/{tableName}/list` | `TableDataInfo` → `{ total, rows, code, msg }` |
| 通用详情 / 写入 `/lowCode/data/{tableName}/...` | `AjaxResult` → `{ code, msg, data }` |

> 页面里取数一律走 `request({ url })`，按上表分别取值；**不要照搬旧平台的 `res.affectedRows`**。
> 接页面前务必先 `POST /lowcode/dataService/test` 核对一次真实返回。

---

## 附录 F（已删除）

原附录 F「在线页面代码骨架（含缝的替换）」**已整节删除**。

理由：当前平台已有**权威的 Vue SFC 代码骨架**，且明确规定了路径、禁用的 import、组件白名单与落盘约定——那就是平台技能 **`vue-one-click-write-online`**（细则见其 `SKILL-reference.md` 与 `reference/` 目录）。

- 新建页面 → `vue-one-click-write-online`
- 改造已有页面 → `lowcode-static-to-dynamic`
- 优化已写页面 → `vue-page-optimize-online`

本 SKILL 不再重复维护一份会过期的骨架。

---

## 附录 G 主模块工作台开发口径（**业务模型引擎**口径）

> **工作台在本平台不是"手工写 Vue 页面"，而是业务模型引擎的一个应用场景**：
> **配置表里的一条数据 → 生成页面 + 该页面需要的数据接口（并可据生成的页面再生成菜单）**。
>
> ⚠️ 原技能把工作台写成"手工搭页面 + `listActionFlag` 入口按钮"，**在当前平台会造成误解**：`listActionFlag` 零命中，工作台由**配置驱动的生成**产生。

### G.1 三个应用场景

| 场景 | 配置表 | 生成器 | 生成接口 | 产物 |
|---|---|---|---|---|
| 工作台 | `sys_lc_workbench_config` | `WorkbenchPageGenerator.generate(config, vueSource)` | `POST /lowcode/workbench/generate/{id}` | `sys_lc_page_source` **＋** `sys_lc_data_service` |
| 工作门户 | `sys_lc_work_portal_config` | `WorkPortPortalPageGenerator` | `POST /lowcode/workPortal/generate/{id}` | 同上 |
| 角色工作门户 | `sys_lc_role_work_portal` | `RoleWorkPortalPageGenerator` | `POST /lowcode/roleWorkPortal/generate/{roleId}` | 同上 |

> `WorkbenchPageGenerator.generate` 内部**同时**建 `sys_lc_page_source`（页面）与 `sys_lc_data_service`（数据接口）——这就是"生成对应的页面和页面上需要的所有数据接口"。

### G.2 工作台配置表关键字段

| 字段 | 含义 |
|---|---|
| `workbench_name` | 工作台名称 |
| `main_model_id` | 主模块 ID（`sys_lc_model_table.id`） |
| `layout_style` | 样式方案：`top_left`（默认，顶部+左侧选项卡）/ `top_top` / `left` / `top` |
| `category_enabled` | 是否启用分类配置（`'0'` / `'1'`） |
| `left_model_id` / `right_model_id` | 左侧数据列表子模块 / 右侧数据列表孙模块 |
| `page_id` | 生成的页面 ID（生成后回填） |
| `menu_id` | 生成的菜单 ID（生成后回填） |
| `publish_status` | `'0'` 未生成 / `'1'` 已生成 |

### G.3 配置从哪来（与 §3.2 同源，此处只列接口与实现件）

三个模块的按钮顺序（推荐页面 → 配置表补全 → 生成）见 **§3.2**；本节只留接口与实现件：

| 模块 | 生成接口 | 配置表补全按钮 |
|---|---|---|
| 工作台 | `POST /lowcode/workbench/generate/{id}` | 「自动配置」（手册写「自动编写」） |
| 工作门户 | `POST /lowcode/workPortal/generate/{id}` | 「自动配置」 |
| 角色工作门户 | `POST /lowcode/roleWorkPortal/generate/{roleId}` | 「配置权限」（智配权限）→「工作门户」→「自动配置」 |

**提示词模板的实现件**（三个模块的按钮都用它）：

| 环节 | 实现 |
|---|---|
| 模板存储与管理 | `Prompt` 实体 + `PromptController`（`/ai/prompt`：list / {id} / POST / PUT / DELETE / detail / link / syncFromMaster）；管理页组件 `huidiandian-ui/src/views/pc/ai/prompt/index.vue` |
| 提示词构造 | `LowcodeAgentPromptFactory.build(...)`、`PromptVarsUtil`、`AgentPromptMetadataHelper` |
| 调用链 | 页面按钮 → 取提示词模板 → 填充变量 → **提交 AI 大模型** → 按返回值回填配置（即 `db_{appKey}` 里的配置表，§1.3.1） |

### G.4 与第三方低代码平台的区别（写作要点）

本平台的工作台 / 工作门户 / 角色工作门户是**业务模型引擎的应用场景（配置驱动的生成）**，不是"手工搭工作台页面"的产品形态。技能若沿用第三方的表述会造成误解。

### G.5 仍然不适用的部分

- **列表页入口按钮**：依赖 `listActionFlag`，该字段在当前平台**零命中**。工作台生成出来后，**不会**自动在主模块列表页出现入口按钮。要入口就得自己写列表页 Vue 代码（§9.3）。
- "零代码路线"中提到的「主模块加『添加他表数据』+『页签显示』即成为聚合页」：对应本平台的 `relate_type='insert'` + `tab_display='1'`，**机制成立**；但**观感与交互需单独验证**，不要直接承诺。

---

## 附录 H 与当前平台技术资产的对应关系

| 本 SKILL 的环节 | 当前平台能力 / 文件 |
|---|---|
| 应用系统 | `sys_app`（`app_key`） |
| 子系统（模块分组） | `sys_category_tree` 中 `category_type='module_type'` 的节点；模型用 `sys_lc_model_table.category_id` 关联；子系统元数据 `sys_lc_subsystem` |
| 模型（表单） | `sys_lc_model_table`；建表模板见 `SysLcModelTableMapper.xml` 的 `createPhysicalTable` |
| 字段组件与字段属性 | `sys_lc_model_column`；字段配置页 `huidiandian-ui/src/views/pc/lowCode/model/column.vue` 与 `visualColumn.vue` |
| 控件映射 | `huidiandian-ui/src/utils/sfc-generator/mapping/pc-element.js`（PC）/ `mobile-vant.js`（移动） |
| 数据字典 | `sys_category_tree` 中 `category_type = {表名}_{字段名}` 的节点；取 `node_name`，绑定 `id` |
| 关联字段 / 数据行关联 | `sys_lc_model_column`（`component_type='input-relate'`）+ `sys_lc_data_relation` |
| 生成默认页面（零代码层） | **前端** `huidiandian-ui/src/utils/sfcGenerator.js`；`sfc-generator/builder/pc-list.js` / `pc-form.js` / `pc-workbench.js` / `pc-work-portal.js` / `pc-role-work-portal.js`；入口 `views/pc/lowcode/dynamicPage/index.vue` |
| 在线页面（Vue SFC） | `sys_lc_page_source` / `sys_lc_page_version` / `sys_lc_page_registry`；落盘 `huidiandian-ui/src/views/pc/dynamic/`；运行时渲染 `views/pc/lowcode/dynamicPage/renderer.vue` + `components/lowCode/DynamicRenderer.vue` |
| 在线编译 | 构建服务 `lowcode-build-service`：`POST /build`（含 `/validate`、`/unpack-components`、`/finalize-static-fields`）；由 `SysLcDynamicPageServiceImpl` 在发布链路内调用 |
| 数据服务 | `sys_lc_data_service` / `_draft` / `_log`；执行引擎 `engine/DataServiceExecutionEngine.java`；SQL 规范化 `helper/DataServiceSqlNormalizer.java`；弱校验 `SysLcDataServiceServiceImpl.checkSqlSafe` |
| 运行时数据接口 | `/lowCode/data/{tableName}/*`（`SysLcDataController`）、`/api/lc/data-service/{code}`（`SysLcDataApiController`） |
| 业务模型引擎 | `sys_lc_workbench_config` / `sys_lc_work_portal_config` / `sys_lc_role_work_portal` + `helper/WorkbenchPageGenerator.java` / `WorkPortPortalPageGenerator` / `RoleWorkPortalPageGenerator` |
| AI 助手 / 提示词模板 | `PromptController`（`/ai/prompt`）；`LowcodeAgentPromptFactory` / `PromptVarsUtil` / `AgentPromptMetadataHelper`；页面 `/app/{appKey}/ai/assist`、`/app/{appKey}/ai/write/{pageId}` |
| 菜单与功能点 | `sys_menu` / `sys_role_menu`；**发布链路自动建菜单** `SysLcDynamicPageServiceImpl.autoCreateMenu` |
| 权限与数据范围 | `sys_role` + `/lowcode/modelRole/*` + `/lowcode/modelDataScope/*` |
| 工作流 | `sys_lc_model_table.is_workflow_enabled`；`/api/lc/flow/*` |
| 套件（本 SKILL 不做） | `/lowcode/suite/*` |
| **平台自带的低代码技能（本 SKILL 的委托对象）** | `vue-one-click-write-online`（新建页面）/ `lowcode-static-to-dynamic`（改造）/ `vue-page-optimize-online`（优化）/ `data-service-sql-write`（SQL）/ `vue-static-to-data-service`（Mock 转数据服务）；本地模式另用 `vue-one-click-write` / `vue-static-to-dynamic` |
| **开发依据文档** | 平台 7 份《智能低开发平台*引擎使用说明.md》；`低代码开发主要操作步骤和功能说明.txt`（真实操作路径）；`智能开发平台POC操作手册.txt`（三码混合顺序与三种低代码模式） |
| **数据库边界** | 绑定库 `db_{appKey}`（每应用一库，建库见 `AppDatabaseServiceImpl.createAndMountAppDatabase`，平台自身库是 `base-ry`）；库名来源：工作区目录名 / 项目清单 `isolation.database` / 平台注入的 `target_db` |
| 原型到在线页面的转换 | `docs/系统原型开发SKILL.md` §十一（转换缝 → §7.5 的 Vue 口径） |

**已确认不存在、不得再引用的旧资产**：
`t_form_category`、`t_form_design`、`t_form_page`、`t_form_data_*`、`t_form_data_relation`、`t_lc_page`、`t_lc_api`（`_version` / `_log`）、`t_lc_datasource`、`t_lc_publish_log`、
`/formCategory/*`、`/formDesign/*`、`/formPage/*`、`/lc/page/*`、`/lc/api/*`、`/page/design/*` 工作台、
`lc.*` 沙箱 API、`listAction*` 系列、`/lc-page/{pageCode}`、`/lc-api/{apiCode}`、
`LcSqlGuard` / `LcCodeGuard` / `LcApiRunner` / `LcTransformExecutor` / `LowCodeCodeRuntime.vue`、`public/lc-libs/`、`/ai/system-asset/module-field-check`。

---

> ## 本 SKILL 的维护要求
>
> 1. **平台接口或配置项变化时**（字段属性列 `sys_lc_model_column`、页面字段 `sys_lc_page_source`、菜单生成规则、`checkSqlSafe` 黑名单、数据服务字段 `sys_lc_data_service`、构建服务端点），**必须同步更新本 SKILL 与附录 B / C / E / G / H**。
>    （附录 D 已标记"当前平台不适用"，仅供留档；附录 F 已删除。）
> 2. **与 `docs/系统需求分析skill.md`、`docs/系统详细设计skill.md`、`docs/系统原型开发SKILL.md`、`docs/子系统套件开发工作步骤和规范说明SKILL.md` 的术语、路径、表头必须保持一致**。
>    页面类型在**当前平台只有"平台生成的页面（`list` / `form` / `workbench`）"与"在线页面（Vue SFC）"两类**，**没有**旧平台的"表单页面"概念，也没有"源码薄壳"之外的第二套在线形态。
> 3. **范围纪律**：本 SKILL 只到"开发完成 + 提醒用户功能测试"为止；打包 / 上架 / 分发一律指向套件 SKILL，不得在本 SKILL 内新增对外发布动作。
> 4. **平台能力的写法纪律**：任何"平台入口"都必须可追溯到源码或建表脚本；**做不到就写「当前平台无对应入口」并给人工替代路径**，不要写"根据需要配置""平台会自动校验"这类无法验证的表述。
> 5. **铁律不变（只连绑定库）**：任何步骤都只能连**当前工作区绑定的 `db_{appKey}`**；不连其它应用的库、不连 `base-ry`。**"走平台接口优先"是效率与安全的选择，不是禁令**——没有接口的动作允许直连绑定库执行 SQL（§1.3.1）。
> 6. **部署前提**：工作台的数据库绑定守卫（`enforceDatabaseBinding`，默认开）与本 SKILL 口径一致，**保持开启**；每条 `mysql` / `mysqldump` 调用都必须显式点名绑定库 `db_{appKey}`，否则会被拒绝（§1.3.1）。
