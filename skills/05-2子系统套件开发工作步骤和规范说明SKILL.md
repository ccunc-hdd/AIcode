# 子系统套件开发工作步骤与规范说明 · SKILL

> **一句话**：本 SKILL 规定「**模型与字段组件设计 → 系统页面设计 → 套件打包上架**」三段怎么做，
> 写清本平台（慧点点 / hddiandian，`sys_lc_*` + `sys_suite*` 体系）的**真实菜单入口、真实接口、真实表与字段、真实状态机**，
> 以及**不通过不得进入下一段的门禁**。
>
> **适用对象**：用本平台开发一个子系统套件（**纯低代码**，不写 Java、不改平台源码）的开发人员、
> 编写套件资产的 AI（本机编码 AI 与平台内 AI 员工）、把套件上架并分发到其它子应用的实施人员。
>
> **术语约定（全文统一，与平台代码一致）**
>
> | 本 SKILL 用词 | 平台实体 | 说明 |
> |---|---|---|
> | 子系统 | `sys_lc_subsystem`（另有模块分组 `sys_category_tree.category_type='module_type'`） | 一个子系统 = 一个**可打包的套件边界** |
> | 模块 | `sys_lc_model_table` | 一个模块 = 一张业务物理表（`lc_*`） |
> | 字段组件 | `sys_lc_model_column` | 组件类型取自 `sys_lc_component`（字典 `lc_component_to_mysql_type`） |
> | 平台生成页面 | `sys_lc_page_source`（`page_code` = `list` / `form`） | 由字段属性驱动生成，不写前端代码 |
> | 在线页面 | `sys_lc_page_source`（`page_type` = `workbench` / `dynamic`） | Vue 单文件组件，编译发布即生效 |
> | 数据服务 | `sys_lc_data_service` | 在线数据接口（`custom_sql` / `execute_sql`） |
> | 主模块 / 子模块 | 关联字段（`input-relate`）的「一」端 / 「多」端 | 由「相关字段」的关联方向确定 |
> | 套件 | `sys_suite`（**位于主应用库**） | 一个子系统的全部要素的可分发包；套件库全平台共享一份 |
> | 套件版本 | `sys_suite_version`（**位于主应用库**） | **每次打包一行**，存元数据大 JSON 与建表 DDL 的路径 |
> | 套件安装记录 | `sys_suite_sub_app`（**位于主应用库**） | 某个子应用装了什么套件、装到哪个版本 |
> | 套件编码 | `suiteCode` | **决定套件内物理表名的命名空间**（见 §4.3），不是装饰性字段 |
>
> **与其它文档的关系**
>
> | 文档 | 职责 |
> |---|---|
> | **本 SKILL** | **子系统套件开发与打包上架**的作业规范：三段步骤、配置口径、门禁与验收清单 |
> | `01系统需求分析skill.md` | 需求分析阶段的作业规范（角色 / 子系统 / 模块 / 业务流程） |
> | `02系统详细设计skill.md` | 详细设计阶段的作业规范（模型与字段组件 / 系统页面设计 / 数据服务清单）——**本文 §二、§三 的权威口径来源** |
> | `03系统原型开发SKILL.md`、`03-1`、`03-2` | 原型阶段（PC / 手机版静态原型站点） |
> | `04-1子系统PC版低代码开发skill.md`、`04-2子系统手机版低代码开发skill.md` | 开发落地阶段（把设计变成平台资产）——**本文 §三 的落地口径来源** |
> | `05子系统功能测试skill.md` | 子系统功能测试 |
> | 平台内置文档 `huidiandian-ui/public/docs/lowcode_suite_operation_manual.html` | 套件功能的**用户视角**操作说明（菜单入口、打包、审核、安装、升级、卸载、表名替换），本文 §四 与之对齐 |
> | `.agent/skills/suite-development/SKILL.md` | **全栈套件开发**（AI 写 Java 后端 + Vue 前端）——与本文的**纯低代码套件**不是同一条路线，交付前要分清 |

---

## 一、三段流程总览

| 阶段 | 产出物 | 平台落点 | 门禁（不通过不得进入下一阶段） |
|---|---|---|---|
| **① 模型与字段组件设计** | 子系统、模块（模型）、全部字段组件与**相关字段**、模块主/子关系 | `sys_lc_subsystem` / `sys_lc_model_table` / `sys_lc_model_column` / `sys_lc_data_relation` | 模块齐全、主模块排第一、主/子关系已标、主模块的「相关字段」已加、**没有空模块** |
| **② 系统页面设计** | 字段属性配置 + 平台生成页面（`list` / `form`）+ 在线页面 + 主模块工作台 / 角色工作门户 + 数据服务 | `sys_lc_page_source` / `sys_lc_page_registry` / `sys_lc_data_service` / `sys_menu` | 四类页面生成且**发布**成功；在线页面编译发布成功；调用的 `code` 已存在；菜单可点开 |
| **③ 套件打包上架** | 套件记录 + 版本记录 + 元数据大 JSON + 物理建表 DDL + 安装记录 | `sys_suite` / `sys_suite_version` / `sys_suite_sub_app` / `sys_suite_allowed_apps`（**均在主应用库**） | **工作总结并请用户确认功能测试** → **拿到用户明确许可** → 打包前自检全绿 → 打包 → 审核发布 → 安装验收 |

> ①②③ **必须按顺序做**：字段没定完不配字段属性，字段属性没保存不生成页面，页面没发布不打套件。
> **打包上架是不可逆的对外动作**（一旦发布，所有子应用都能在市场看到），所以只在**主应用**、并只在**用户明确许可**后执行（见 §4.5）。

---

## 二、第一阶段：模型与字段组件设计

> 本阶段权威口径见 `02系统详细设计skill.md` §五（第一阶段 模型与字段组件设计）与 `04-1` §五。
> 本节只列**本阶段必须定死的结论**与**门禁**，不重复上游文档的写法细则。

### 2.1 模型（模块）设计

1. 每个模块对应**一张业务物理表**（`table_name` 以 `lc_` 开头）；模块名称末尾不出现「表」「模块」字样；
2. 子系统的模块要**齐全**，覆盖需求里的全部业务动作；
3. 模块顺序按**业务流程执行的先后顺序**排，**主模块排第一**；
4. 不重复设计平台底座已有的模块（用户、部门、角色、权限、日志、审核流程、数据字典、表单管理、模板管理）。

**主模块判定口径（三条，命中任一即是主模块）**：① **一对多关系中的「一」端**；② **多级串联关系的起始模块**；③ **两级关联的集中模块**。
一个子系统**可能有多个主模块**，要按需求与行业最佳实践确定并**显式标注**。

### 2.2 字段组件设计

1. 每个字段都能在组件字典里找到对应的 `component_type`（不得凭空造组件）；
2. 物理列名**无 `f_` 前缀**、不是保留字、不重复平台建表模板自带的基础列；
3. 字段顺序、必填/唯一/列表/查询等属性按 `02系统详细设计skill.md` §6.1 逐项定死。

### 2.3 相关字段（关联字段）★

**只在主模块加「相关字段」（`component_type='input-relate'`），子模块不加**——两端各加会让同一批数据在两处重复显示。

| 属性（本平台字段名） | 取值口径 |
|---|---|
| 「关联模型」`relate` | 填目标模型的**表名**；多模块用逗号分隔 |
| 「选择类别」`relate_type` | `select`（选择他表数据）/ `insert`（添加他表数据）/ `part_fill` / `multi_module` / `quick_add`；**他表字段 > 5 个或有大字段（多行文本 / 富文本 / 上传）→ `insert`**，否则 `select` |
| 「数量限制」`select_limit` | **一对一 = `1`**；一对多按业务上限填（常用 `9999`） |
| 「选项卡显示」`tab_display` | 单条主数据关联的他表数据**可能超过 8 条 → `'1'`**，否则 `'0'`；开启后**选项卡名 = 字段中文名** |
| 「搜索条件」`relate_search` | `key=value,key2=value2`，用于限定关联弹窗的可选范围 |

> **两条红线**：① **主模块详情页各页签的子模块列表必须走 `sys_lc_data_relation`**（`main_table` / `main_id` / `relate_table` / `relate_id` / `field_name` / `sort_order`），不得查子模块全表；
> ② **关联字段会同时产生一个物理列**（平台对每个字段都执行 `ADD COLUMN`，含 `input-relate`，**无例外**）——统计与查询要么用该列，要么 `JOIN sys_lc_data_relation`，设计文件里要写明用哪条。

### 2.4 第一阶段门禁

- [ ] 子系统下的模块齐全，**主模块排第一**且已显式标注，主/子关系（一对一 / 一对多）写清；
- [ ] **没有空模块**（每个模型都有字段）；
- [ ] **主模块已加「相关字段」、子模块未加**；`relate` / `relate_type` / `select_limit` / `tab_display` / `relate_search` 逐项写明；
- [ ] 主模块详情页页签的子模块列表写明**走 `sys_lc_data_relation`**；
- [ ] 每个字段都能找到对应 `component_type`，物理列名合规。

---

## 三、第二阶段：系统页面设计

> 本阶段权威口径见 `02系统详细设计skill.md` §六、§七、§八与 `04-1` / `04-2`。
> 本节只列**与套件打包直接相关**的结论与门禁。

### 3.1 页面类型只分两类（外加一种不得已的承载形态）

| 页面类型 | 判定 | 产生方式 |
|---|---|---|
| **平台生成页面** | 标准列表 / 添加 / 修改 / 查看 | 由**字段组件 + 字段属性**生成，不手写前端代码 |
| **在线页面** | 统计看板、跨表明细、自由布局、聚合工作台、门户页、复杂交互填报页 | **在线写 Vue SFC + 在线开发数据服务**并调用 |
| 工程源码页面 | 需改平台前端工程源码 | **当前平台无对应入口**，需单独决策（纯低代码套件不允许） |

**标准主 / 子表增删改查不要做成在线页面**——那是平台生成页面的职责。

### 3.2 必须做出来的重点页面

| 页面 | 归属 | 口径要点 |
|---|---|---|
| **角色工作门户** | 每个**业务角色**一个（系统角色不需要） | 由业务模型引擎按角色生成；聚合本角色的数据指标、功能按钮导航、待办事项与统计图表 |
| **子系统工作台** | 每个子系统**最重要的业务角色**一个 | 一个页面解决该角色在当前子系统的大部分功能/数据/业务处理需求；**设计说明 ≥300 字**（布局 / 每个布局显示的内容 / 每个布局的主要功能） |
| **主模块工作台** | 每个主模块（按需） | 围绕**一条主模块数据**聚合其子模块与孙模块；上方 100px 信息条 + 左侧页签/分组 + 右侧一对一/一对多分流 |
| **主模块详情 / 修改页页签** | 每个主模块 | 页签在整个页面左侧，首个页签「XXX（主模块名称）详情」；**超过 7 个按业务流程阶段分组且全展开**；子模块自身的详情 / 修改页**不用页签** |

### 3.3 字段属性与页面生成

1. 生成页面前**必须**完成字段属性配置（`is_required` / `is_unique` / `is_list` / `is_query` / `is_insert` / `is_edit` / `is_detail` / `is_export` / `is_import` / `is_tree` / `tab_display` / 选项来源）；
2. **生成 ≠ 发布**：`list` 与 `form` 要**分别发布**；
3. 在线页面落盘 → 落库（`sys_lc_page_source.vue_source`）→ 编译发布（写入 `sys_lc_page_registry`，生成路由 `route_path`）；
4. **改了字段属性要重新生成页面**，不要手改生成出来的页面代码。

### 3.4 第二阶段门禁

- [ ] 每个子系统下每个模型都有**列表 + 添加 + 修改 + 查看**四类页面，且**已发布**；
- [ ] 每个在线页面**编译发布成功**，`sys_lc_page_registry.route_path` 可访问；
- [ ] 在线页面调用的每个数据服务 `code` 都在 `sys_lc_data_service` 里**存在且已发布**；
- [ ] 菜单已生成，登录后**能点开**每一个页面（这是套件安装后"点进去白屏"的根因所在）；
- [ ] `is_customized` 未被误置为 `'1'`（置 1 的页面在套件升级时会被**跳过不覆盖**，见 §4.6）。

---

## 四、第三阶段：套件打包上架 ★★（本 SKILL 的重点）

### 4.1 阶段入口与前置条件

**菜单入口**（平台内置手册 `lowcode_suite_operation_manual.html` 的口径）

| 菜单 | 组件路径 | 默认权限标识 | 打开位置 | 使用方 |
|---|---|---|---|---|
| **套件管理** | `lowCode/suite/manage/index` | `lowcode:suite:manage` | **主应用**（`/lowCode/suiteManage`，路径里**没有** `/app/{appKey}`） | 研发端 / 平台管理端：打包上架申请、版本追踪、审核发布、下线 |
| **套件市场** | `lowCode/suite/market/index` | `lowcode:suite:market` | 目标**子应用**（在该应用的菜单里） | 各子应用租户：冲突校验、下载安装、版本升级、卸载 |

对应前端页面：`huidiandian-ui/src/views/pc/lowCode/suite/manage/index.vue`、`.../suite/market/index.vue`。

> **★ 打包与上架全平台只有主应用这一个入口**：套件从「套件管理」上架进**全平台统一的套件库**；子应用侧**看不到**「套件管理」，只能从「套件市场」安装。
> 这正是"套件表只存在于主应用库"的根本原因——**套件库全平台共享一份，子应用不存套件**。

**硬前提（缺一条就做不下去）**

1. **审核发布只能在主应用**：套件的**审核发布**只能在主应用（平台管理后台）进行，子应用租户**无权审批**；只有主应用发布通过（状态变"已发布"）后，子应用才能在套件市场看到并安装。
2. **源子应用不能自己装自己**：后端红线——**不能在研发套件的源子应用中安装或校验该套件**（`SuiteInstaller` 直接抛错）。要验证安装，请新建一个子应用。
3. **来源资产齐全**：至少包含**一个低代码模型**（否则打包直接被拒）；页面齐全便于安装后可用。
4. **套件编码非空且与表名命名空间一致**：`suiteCode` 不能为空（`SuitePacker` 直接拒绝）。**先定 `suiteCode`，再按 §4.3 的规范命名物理表**——注意**只有 `{名称}_{suiteCode}` 后缀式才能完全避免自动重命名**，`lc_{suiteCode}` 仍会被追加一次后缀（实测，见 §4.3）。
5. **环境前提（已实测，见 §八）**：本功能依赖 `sys_suite` / `sys_suite_version` / `sys_suite_sub_app` / `sys_suite_allowed_apps` 四张表与 `lowcode:suite:*` 权限点。
   - **★ 这四张表只存在于主应用库（全平台统一的套件库），子应用库（`db_{appKey}`）不需要、也不应创建它们。**
     套件的打包与上架统一走主应用入口「低代码 → **套件管理**」（`/lowCode/suiteManage`），套件库全平台共享一份；
     打包上架时平台会做**表名重名校验**，命中重名则由平台对**表名与数据接口**做映射改写（即 §4.3 的自动重命名机制）。
   - **建表与菜单权限点**：幂等脚本 → **`doc/sql/suite_module_init.sql`**（可重复执行，**只在主应用库执行一次**）。建表语句的权威来源是 `sql/base-ry.sql`（第 16636~16725 行，**注意 `sql/init.sql` 不含这四张表**）。
   - **菜单不等于可见**：`sys_menu` 里有 `lowcode:suite:manage` / `market`（本库 id 280、281）**不等于**菜单会出现——**左侧菜单树是按 `sys_role_menu` 查的**。本库实测：菜单 10 条齐全、**授权 0 条**，执行脚本授权 10 条后菜单才可见。
   - **主库口径要认准**：本机同时存在多个库（后端实际主库由 `huidiandian-admin/src/main/resources/application-druid.yml` 的 `master.url` 决定，实测为 **`base-ry`**；同实例下还有 `nlqp2t` 与 `db_*` 子应用库）。**建表、菜单、授权只做在后端实际连接的主应用库上**——**不要做在子应用库（`db_{appKey}`）里**；做错库会出现"接口能查、你查库却是空"的诡异现象。
   - **套件包落盘路径**：由 `huidiandian.profile`（`application.yml`）+ `sys_config.suite.frontend.root.path` 共同决定，见 §八 与附录 B。

### 4.2 套件要素（打包什么）

打包以**指定的低代码模型表为核心**，由后端**自动级联提取**，不需手工逐项关联：

| 要素 | 来源 | 说明 |
|---|---|---|
| **模型与字段** | `sys_lc_model_table` / `sys_lc_model_column` | 提取主表及其列定义，并**递归抓取通过 `relate` 关联的其它低代码模型表**（自动过滤 `sys_`、`gen_`、`ry_config` 等系统级表） |
| **页面源码** | `sys_lc_page_source` | 与模型关联的页面源文件（含 `vue_source`） |
| **页面注册** | `sys_lc_page_registry` | 页面路由注册信息（`route_path`） |
| **数据服务** | `sys_lc_data_service` | 与模型、页面绑定的低代码数据服务（`custom_sql` / `execute_sql`） |
| **分类树** | `sys_category_tree` | 与模型绑定的通用分类树节点 |
| **菜单** | `sys_menu` | 与页面绑定的菜单，并**递归抓取其所有上级父菜单**，确保安装后层级导航无缝还原 |
| **自定义组件** | `sys_lc_component`（+ `sys_lc_component_sub_app`） | 套件内用到的自定义组件及其脚本（`backend_script` / `vue_content` / `ddl_script`） |
| **资源分配业务模型** | `sys_lc_resource_alloc_config` + 分配表 | 所选模型命中资源分配配置时**自动携带**，不需额外勾选：配置行、配置引用的主/子模块、生成的四个页面（`zyfp_gzt_{配置ID}` / `zyfp_my_{配置ID}` / `zyfp_sygk_{配置ID}` / `zyfp_sygzt_{配置ID}`，含手机版记录）、`api_ra_{配置ID}_*` 数据接口，以及分配表的**建表 DDL**（**不含**已分配关系、使用时长等业务数据行） |
| **物理建表 DDL** | 源库 `SHOW CREATE TABLE` | 生成 `*_db.sql`，建表语句自动加 `CREATE TABLE IF NOT EXISTS` 保底 |

**产出**：服务器 `/profile/suite/` 目录下两份物理文件——**元数据大 JSON**（`*_metadata.json`）与**物理建表 DDL**（`*_db.sql`）。

### 4.3 表名命名空间与自动重命名映射 ★（本平台最独特的机制）

**为什么需要它**：套件库是**全平台共享一份**（在主应用库），同一个套件会被安装到**多个子应用**。
若某张逻辑表在目标子应用里已存在同名物理表，直接建表就会冲突（`preCheck` 会拦下并报"物理表名已存在，不可被覆盖"）。
平台的做法是：**打包上架时校验表名重名，命中重名则按套件编码建立映射，对表名与数据接口做改写**，从而在多个子应用之间形成命名空间隔离。

**规范**：套件内业务物理表名必须携带**套件编码命名空间**。

**★ 两处判定不一致，必须知道（实测踩坑）★**

| 环节 | 判定规则（源码实证） | 对 `lc_{suiteCode}` 的态度 |
|---|---|---|
| **打包前校验**（`SuitePackValidator`） | `lc_{suiteCode}_*` **或** `lc_{suiteCode}` **或** `*_{suiteCode}` 都算合规 | **通过**（不报错） |
| **打包/安装时的重命名**（`SuitePacker`-`SuiteInstaller`） | 以 **`_{suiteCode}` 后缀**为准 | **仍会重命名** |

> **实测**：`suiteCode = test`、源表名 `lc_test`（= `lc_{suiteCode}`，打包校验通过）→ 安装到子应用后物理表变成 **`lc_test_test`**，
> 同时 `sys_lc_model_table.table_name`、菜单 `path`（`/main/dynamic/lc_test_test/list`）等全部被改写。
> **结论：只有 `{名称}_{suiteCode}` 这种"后缀式"命名能完全避免自动重命名**；`lc_{suiteCode}` / `lc_{suiteCode}_{名称}` 会被**再追加一次后缀**。
> 如果表名被其它代码硬编码引用，请把该模型的 `table_category` 设为 `'system'`（系统表不参与重命名）。

```
{名称}_{suiteCode}         // ✅ 唯一能完全避免自动重命名的写法：leave_attendance
lc_{suiteCode}_{名称}      // ⚠️ 打包校验通过，但安装时会被改名为 lc_{suiteCode}_{名称}_{suiteCode}
lc_{suiteCode}            // ⚠️ 同上：实测 lc_test → lc_test_test
```

**不符合规范会怎样**：打包与安装组件（`SuitePacker` / `SuiteInstaller`）会在**内存与文件生成阶段自动执行全局重命名映射**——例：原表 `t_leave` → `t_leave_attendance`，并把**下列 9 类位置**里的老表名全部替换为新表名（`SuiteNameHelper.replaceMetadataTableNames` 实证）：

| # | 位置 | 替换的字段 |
|---|---|---|
| 1 | `sys_lc_model_table` | `table_name`、`category_type` |
| 2 | `sys_lc_model_column` | `table_name` |
| 3 | `sys_lc_page_source` | `vue_source`、`model_table_name` |
| 4 | `sys_lc_data_service` | `execute_sql`、`custom_sql` |
| 5 | `sys_lc_page_registry` | `route_path` |
| 6 | `sys_menu` | 菜单路径属性 |
| 7 | `sys_category_tree` | `category_type`、`node_value`、`ext_data` |
| 8 | `sys_lc_component` | `backend_script`、`vue_content`、`ddl_script` |
| 9 | `sys_lc_resource_alloc_config` | `main_alloc_table`、`sub_alloc_table`（分配表名由模型表名派生，且 DDL 中同名表按同一口径改写，三者替换后必须一致） |

**两类表会被跳过重命名**：
- **系统模块**：模型的 `table_category = 'system'` 时，**打包与安装都不参与表名重命名**（源码明确判断）；
- **系统级表**：`sys_` / `gen_` / `ry_config` 开头的表**完全忽略**。

**避坑红线（违反会"装出来不好用"）**

1. **先定 `suiteCode`，再按它命名表**——命名合规就**永远不会触发**自动重命名；依赖自动替换是**兜底**，不是常规路径。
2. **避免硬编码表名**：页面 `<script>` 里不要用字符串拼接 SQL 或接口 URL，优先用平台提供的模型变量绑定。
3. **自定义表若被后端 / 前端代码直接按表名查询**，必须把该模型的 `table_category` 改为 `'system'`，否则安装时被重命名、代码里的表名就对不上了。
4. **表名必须与前后字符用空格正常分隔**（如 `FROM lc_a_leave`），**不要**写 `"FROM"+"table"` 这类拼接——重命名靠词边界正则（`(?i)\b[a-zA-Z0-9_]*{表名}[a-zA-Z0-9_]*\b`）匹配，拼不出词边界就**静默不改**。
5. **跨套件引用必须在"依赖套件列表"里声明**：字段 `relate` 或数据服务 SQL 里用到别的套件的表时，打包前必须填入所依赖套件的 `suiteCode`，否则**打包校验直接失败**（见 §4.5（3））。
6. **自定义模型表名严禁以 `sys_` / `gen_` 开头**——会被判定为系统框架表而**被完全忽略**。

### 4.4 主键与 ID 口径（★ 本平台为雪花 ID，**未做 UUID 改造**）

| 项 | 本平台口径 |
|---|---|
| **主键形态** | **`bigint`**，**不是 UUID**。细分为两类（库中实测）：<br>· **业务数据行**（`lc_*`）与**套件表**（`sys_suite*`）：**雪花 ID**（`IdUtils.getSnowflakeId()`）<br>· **低代码元数据表**（`sys_lc_model_table` 等）：**`auto_increment` 自增** |
| **是否 UUID 化** | **否**，全平台未做 UUID 改造（业务表、元数据表、套件表的 `id` 均为 `bigint`） |
| **前端传参** | 雪花 ID 是 **19 位数字，超过 JS 安全整数（`2^53-1`）**，前后端与页面间**一律按字符串传递**，禁止在 JS 里做数值比较或运算 |
| **安装时是否重分配 ID** | **不重分配**：元数据导入走 **`REPLACE INTO`**（`SuiteSqlHelper` 实证），**保留源库原 ID**；本平台**没有** idMap 重映射机制 |
| **跨子应用隔离靠什么** | 靠**表名命名空间**（§4.3）+ **物理表冲突检测**（§4.5（6）），而不是靠 ID 重映射 |
| **排序** | 不要依赖 ID 大小表示业务先后（雪花 ID 仅趋势递增）；业务次序用显式的排序字段 |

> ⚠️ **不要照抄其它平台的 UUID 口径**：同类平台的套件方案里可能有"全平台主键 `char(32)` UUID / 安装侧重映射 idMap"的规范，
> **本平台不适用**。按 UUID 写会让 SQL 引号、参数类型、正则匹配、长度校验全部对不上。

### 4.5 工作步骤

**（0）功能测试确认 —— 打包前的第一道门**

1. 套件开发完成后，**进行工作总结**，并**提醒用户进行功能测试确认**；
2. 总结里写清：本子系统包含哪些模块、哪些页面、哪些数据服务与在线页面、哪些菜单与权限点、**已知限制**。

**（1）套件功能优化**

按用户反馈处理问题；处理完成后**提醒用户**：是否完成完整功能测试、**是否可以打包**。

**（2）获得明确许可**

**打包上架之前必须拿到用户明确许可。**
「明确许可」= 用户在对话里明确同意打包上架（如「可以打包」「上架吧」）。
**用户没有明确许可时，不得调用任何打包 / 发布接口，也不得以"先打包看看"为由先行打包。**

**（3）打包前自检（后端强校验，`SuitePackValidator`）**

打包接口**内置**强校验，不符合直接抛 `ServiceException`（`【应用套件打包校验失败】`），逐条列出：

| 校验项 | 触发条件 |
|---|---|
| **模型表命名空间非法** | 表名不以 `lc_` 开头，**或**是系统公共表（`sys_` / `gen_` / `ry_config`） |
| **未声明的外部依赖（字段）** | 字段的 `relate` 指向的表既不是本套件表、也不符合本套件命名空间，且**未在依赖列表里声明** |
| **未声明的外部依赖（数据服务）** | 数据服务的 `custom_sql` 里引用到的外部表未声明依赖（用 **Druid AST 解析**；动态 SQL 退化为去 XML 标签后的分词匹配） |
| **资源分配表** | **不会**被误判为外部依赖：套件内命中的配置行的 `main_alloc_table` / `sub_alloc_table` 会被**自动声明为套件自有表**，其数据服务 SQL 直接放行 |
| **套件编码为空** | `suiteCode` 为空 |
| **不含任何低代码模型** | 打包范围里一个模型表都没有 |

**依赖声明口径**：`dependencies` 里填 `kq` 时，表名 `lc_kq`、`lc_kq_*`、`*_kq` 都视为**已声明**。

**（4）打包上架申请**

`POST /lowcode/suite/applyUpload`（权限 `lowcode:suite:add`）

| 入参 | 说明 |
|---|---|
| `suiteCode` | 套件编码，**决定表名命名空间** |
| `suiteName` / `description` / `icon` | 名称 / 说明 / 图标 |
| `dependencies` | **依赖套件编码列表** |
| `versionNum` / `releaseNote` | 版本号 / 更新日志 |
| `modelTableIds` | 打包范围内的**低代码模型表 ID 列表**（核心，其余要素由它级联） |
| `pageIds` | 包含的页面源码 ID 列表（可用 `GET /lowcode/suite/relatedPages?modelIds=` 先查出来） |

**结果**：在**主应用库的套件库**里新增 `sys_suite` 一行（套件）+ `sys_suite_version` 一行（版本，状态为**待审核**），并在磁盘生成元数据大 JSON 与建表 DDL（子应用库**不写任何套件表**）。

**（5）审核发布（主应用）**

`PUT /lowcode/suite/publish/{suiteId}`（权限 `lowcode:suite:publish`）
发布后 `sys_suite.status` 由 `'0'`（草稿 / 待审核）变为 **`'1'`（已发布）**，正式对白名单或公开的子应用可见。
**套件需要更新时，重新打包后版本状态会重置为待审核**——每次发布都要经过确认。

**（6）安装前自检**

`POST /lowcode/suite/preCheck`（权限 `lowcode:suite:install`）

- **表名冲突检测**：目标子数据源中若存在**同名且并非由本套件安装**的物理表，抛错 **`物理冲突！物理表名 [xxx] 在子数据源中已存在，不可被覆盖！`**（模型表与套件携带的**资源分配表**一视同仁）；
- **前置依赖检测**：按 `dependencies` 依次校验子应用是否已安装依赖，未上架 → `缺失依赖！当前系统尚未上架所依赖的 [xxx] 套件！`；已上架未安装 → `依赖未满足！请先安装所依赖的 [xxx] 套件！`；
- **升级场景自动识别**：`sys_suite_sub_app` 里已有该套件的安装记录时，**自动视为升级场景并跳过表冲突检测**。

**（7）安装 / 升级**

`POST /lowcode/suite/install`（权限 `lowcode:suite:install`）/ `POST /lowcode/suite/upgrade`（权限 `lowcode:suite:upgrade`）

安装流水线：
1. **切至子应用数据源**，运行 DDL 建表（含套件携带的资源分配表，只建表结构）；
2. **`REPLACE INTO` 导入元数据**（模型、列、页面源码、数据服务、分类树、菜单、组件、资源分配配置行）；
   导入按**原主键**写入，配置行的 `main_model_id` / `sub_model_id` 与四个页面 ID 安装后仍指向套件内的记录；
3. **保底回滚**：元数据导入若发生异常，自动逆序 `DROP TABLE IF EXISTS` 清理已建物理表（3 次重试），防止数据库污染；
4. **编译发布**：安装成功后自动调用动态页面编译发布服务，生成编译后的 Vue 视图并渲染菜单。

**（8）安装后验证**

按套件里的模块逐项抽验：**菜单出现** → **列表有数据** → **详情/修改能打开** → **子表非空** → **在线页面能渲染** → **数据服务能跑** → **工作台入口按钮能打开** → **权限点生效**。

### 4.6 升级覆盖、卸载与页面定制保护

**升级**：跳过表冲突检测，允许对已安装的模型表做结构覆盖或字段追加；升级后**自动二次编译发布**。

**页面定制化保护（核心）**：租户安装后对某页面做了本地定制（系统会把 `sys_lc_page_source.is_customized` 置 `'1'`），
**升级执行元数据覆盖时会自动过滤并跳过已定制的页面**——只更新没有定制的通用页面，租户改过的代码与样式不会被冲掉。

**卸载**（`POST /lowcode/suite/uninstall`，权限 `lowcode:suite:uninstall`，入参含 `isHard`）

| 模式 | 行为 | 数据 |
|---|---|---|
| **软卸载**（默认 / 推荐） | 套件内模型表标 `del_flag='2'`；页面源码 `status='1'`（停用）并**物理删除页面注册路由**；停用套件菜单 | **不 drop 物理表、不清业务数据**，重装后数据仍在 |
| **硬卸载** | `DROP TABLE IF EXISTS` 物理删除套件业务表（含资源分配表）；物理删除列信息、页面源码、数据服务、分类树、路由注册、资源分配配置行；清理绑定的菜单权限 | **表内数据永久丢失**，仅建议测试调试阶段使用 |

### 4.7 第三阶段门禁

- [ ] 已完成工作总结，并**提醒用户做功能测试确认**；用户反馈问题已处理；
- [ ] **拿到用户明确许可**后才打包上架；
- [ ] 打包前自检无错误（命名空间 / 依赖声明 / 编码 / 至少一个模型）；
- [ ] 套件编码 `suiteCode` 与套件内表名命名空间**一致**（或已知晓会自动重命名）；
- [ ] **版本号已递增**（同编码重复打包时）；
- [ ] 套件要素覆盖：模型 / 字段 / 页面源码 / 页面注册 / 数据服务 / 分类树 / 菜单 / 组件 / DDL（有资源分配模型时另含配置行、四个页面与分配表 DDL）；
- [ ] 状态流转正确：`0 待审核` → `1 已发布`；
- [ ] **不在源子应用里做安装验证**（新建子应用验证）；
- [ ] 安装后在目标子应用按 §4.5（8）**逐项验证通过**。

---

## 五、状态与命名速查

### 5.1 状态机

**套件状态**（`sys_suite.status`）

| 状态 | 含义 | 可执行动作 |
|---|---|---|
| `'0'` | **草稿 / 待审核**（刚提交打包申请；**发布编译失败也会回退到此值**） | 打包前自检 / 审核发布 / 重新打包 |
| `'1'` | **已发布** | 各子应用安装 / 升级 / 下线 |
| `'2'` | **已下线** | 重新发布 / 删除 |
| `'3'` | **AI 编译中**（★ 建表注释未记录，源码实测） | 等待；成功自动转 `'1'`，异常自动回退 `'0'` |

> **打包会重置套件状态**：实测对已发布套件（`status='1'`）重新打包 v2.0.0 后，`sys_suite.status` **立刻被重置为 `'0'`**（待审核）——即"每次发布都要重新审核"。
> **发布是异步编译**：`publish` 先把状态置 `'3'` 并发 `SuitePublishedEvent`，由 `SuiteAiCompileService`（`@Async`）逐页生成 `vue_source` 并回写元数据大 JSON、再触发在线编译；成功置 `'1'`，异常回退 `'0'`（实测本机 2 秒完成）。**看到 `'3'` 不要以为失败**，稍候再看。

**套件版本状态**（`sys_suite_version.status`）：重新打包后**重置为待审核**。

**安装状态**（`sys_suite_sub_app.install_status`）：`'2'` 表示**已安装**（安装前自检据此判定为升级场景）。

> 通用软删除口径：`del_flag = '2'` 表示已删除（`sys_suite`、套件内模型表同此口径）。

### 5.2 命名规则

| 对象 | 规则 | 说明 |
|---|---|---|
| 套件编码 `suiteCode` | 非空；**全小写字母 / 数字 / 下划线** | 它同时决定表名命名空间，**先定它** |
| 业务物理表名 | `lc_{suiteCode}` / `lc_{suiteCode}_{名称}` / `{名称}_{suiteCode}` | 不合规会触发自动重命名（§4.3） |
| 模型表 `table_name` | 以 `lc_` 开头；**严禁** `sys_` / `gen_` / `ry_config` | 系统表在打包中被忽略 |
| 字段物理列名 | 无 `f_` 前缀、非保留字、不与平台自带基础列重名 | — |
| 主键 / 引用列 | **`bigint` 雪花 ID（19 位数字）** | **不是 UUID**；前端按字符串传 |
| 菜单名称 `menu_name` | **最长 50 字符** | 平台在套件安装/发布时会**自动截断**（`SuiteNameHelper.truncateMenuName`），设计时就要控制长度 |
| 子系统工作台 / 门户页 | 命名与业务角色对应，如「XX管理员工作台」「XX角色工作门户」 | 见 §3.2 |

---

## 六、常见错误与排查

| 现象 | 根因 | 处置 |
|---|---|---|
| 打包被拒：`【应用套件打包校验失败】模型表 [xxx] 命名空间非法` | 表名不以 `lc_` 开头，或是 `sys_` / `gen_` / `ry_config` 系统表 | 改表名（`lc_{suiteCode}_*`）或把该模型移出打包范围 |
| 打包被拒：`字段 [...] 关联了外部表 [xxx]，但未在依赖列表中声明` | 跨套件引用未声明依赖 | 在「依赖套件列表」填入对方 `suiteCode` |
| 打包被拒：`数据服务 [...] SQL 关联了外部表 [xxx]，但未在依赖列表中声明` | 数据服务 SQL 跨套件取数未声明依赖 | 同上；并检查 SQL 是否为动态标签写法（会走宽松匹配） |
| 打包被拒：`打包套件必须包含至少一个低代码模型` | 没勾选模型表 | 至少选一个模型 |
| 安装报错：`物理冲突！物理表名 [xxx] 在子数据源中已存在，不可被覆盖！` | 目标库里已有同名表且非本套件安装 | 换子应用；或先确认该表归属后再决定是否清理 |
| 安装报错：`不能在研发套件的源子应用中安装或校验该套件` | 在源子应用里装自己的套件 | **新建子应用**做安装验证 |
| 安装报错：`缺失依赖！当前系统尚未上架所依赖的 [xxx] 套件！` / `依赖未满足！请先安装所依赖的 [xxx] 套件！` | 依赖套件未上架 / 未安装 | 先上架并安装依赖套件 |
| 安装报错：`元数据大 JSON 文件丢失，无法进行前置校验` | `/profile/suite/` 下的 `*_metadata.json` 缺失（磁盘被清、换机、换环境） | **重新打包**该版本（包文件与数据库记录是一对，不能只搬库不搬文件） |
| 装完菜单点进去**白屏 / 打不开** | 页面未编译发布、`route_path` 悬空，或菜单被停用 | 重跑编译发布；核对 `sys_lc_page_registry.route_path` 与菜单 `path` |
| 装完页面里表名**没被替换**、SQL 查不到表 | 表名前后字符没有词边界（如字符串拼接），正则匹配不到 | 改成正常空格分隔的 SQL；或把表名改为规范命名，避免依赖自动替换 |
| 自定义表被改名后**后端/前端代码查询失败** | 该表参与重命名但代码里硬编码了原表名 | 把模型 `table_category` 改为 `'system'`（系统表不参与重命名） |
| 升级后**自己改过的页面被覆盖** | `is_customized` 未置 `'1'` | 定制页面后置 `is_customized='1'`（平台会自动置，手工改库需自己确认） |
| 菜单名超长导致**安装 / 发布失败** | `sys_menu.menu_name` 上限 50 字符 | 缩短菜单名（平台会截断，但设计阶段就应控制） |
| 硬卸载后**数据没了** | 硬卸载 `DROP TABLE` | 生产环境一律用**软卸载**；硬卸载只在测试环境 |
| 页面/接口 500 且提示 `Field 'id' doesn't have a default value` | 自定义 SQL / JdbcTemplate 插入没写主键 | 主键必须显式赋值：**雪花 ID**（`IdUtils.getSnowflakeId()`），不是自增、也不是 UUID |

---

## 七、与平台既有资产的对应关系

| 本 SKILL 的环节 | 平台既有资产 |
|---|---|
| 子系统 / 模块 / 字段建模 | 表单管理（`/app/{appKey}/lowCode/modelList`）、字段配置（`/app/{appKey}/columns/model/column/{modelId}`） |
| 页面生成与发布 | 动态页面管理（`/app/{appKey}/lowCode/dynamicPage`）、`POST /api/lowcode/page/source/save`、`POST /api/lowcode/page/publish` |
| 在线页面 / 数据服务 | 页面设计引擎、页面功能开发引擎、页面源代码开发引擎；`POST /api/lc/data-service/{code}` |
| 工作台 / 工作门户 | 业务模型引擎：`sys_lc_workbench_config`、`sys_lc_work_portal_config`、`sys_lc_role_work_portal` 及其生成接口 |
| AI 助手 | `/app/{appKey}/ai/assist`「推荐页面」（子系统级：门户工作台 / 详情操作） |
| 套件打包上架 | 套件管理（`lowCode/suite/manage/index`）、套件市场（`lowCode/suite/market/index`）、`/lowcode/suite/*` 接口族 |
| 套件实现类（排障时定位） | `SuitePacker`（打包）、`SuiteInstaller`（安装/升级/卸载）、`SuitePackValidator`（打包前强校验）、`SuiteNameHelper`（表名替换）、`SuiteSqlHelper`（DDL 执行 / 回滚 / `REPLACE INTO` 导入）、`SuiteFileHelper`、`SuiteCacheHelper` |
| 平台内置文档 | `huidiandian-ui/public/docs/`：`lowcode_suite_operation_manual.html`（套件操作）、`auto_write.html`、`vue_static_to_dynamic.html`、`lowcode_static_to_dynamic.html`、`suite_development.html` |

---

## 八、端到端实测记录（2026-09-29）

**实测环境**：本机（Windows）+ MySQL 8.0 @ 3368 + 后端 8080（**主库 `base-ry`**，套件表只在此库）+ 低代码构建服务 3000；
登录 `admin`；源模型 `lc_test`（id `300865563570343936`，4 个页面：PC/mobile × list/form）；套件编码 `test`。

**实测链路与结果**

| # | 环节 | 调用 | 实测结果 |
|---|---|---|---|
| 0 | 建表与菜单授权 | `doc/sql/suite_module_init.sql` | 幂等执行成功；菜单 10 条本已存在，**补授权 10 条**后菜单才可见 |
| 1 | 关联页面查询 | `GET /lowcode/suite/relatedPages?modelIds=…` | code=200，返回 4 个页面 |
| 2 | **打包** | `POST /lowcode/suite/applyUpload`（v2.0.0） | code=200；**复用已有 suite 记录**（suiteId 不变）、新增版本行；`status='0'`；产物 `test_v2.0.0_metadata.json`（62.5 KB）+ `test_v2.0.0_db.sql`（1.2 KB，`CREATE TABLE IF NOT EXISTS`） |
| 3 | 元数据要素核验 | 解包 metadata.json | 8 类：`sys_lc_model_table`(1) / `sys_lc_model_column`(12) / `sys_lc_page_source`(4) / `sys_lc_page_registry`(4) / `sys_menu`(3) / `sys_category_tree`(10) / `sys_lc_data_service`(0) / `components`(0) |
| 4 | **发布** | `PUT /lowcode/suite/publish/{suiteId}` | code=200；状态瞬时 `'3'`（AI 编译中）→ **约 2 秒后 `'1'`（已发布）** |
| 5 | 安装前自检（目标应用） | `POST /lowcode/suite/preCheck`（`X-App-Id: fs5s5c`） | code=200「冲突与依赖校验通过，可以安全安装」 |
| 6 | 安装前自检（**源应用**） | 同上，不带 `X-App-Id`（= `_MAIN_`） | **code=500「不能在研发套件的源子应用中安装或校验该套件」**（红线实测成立） |
| 7 | 安装（**结构不匹配**的子应用库） | `POST /lowcode/suite/install`（`X-App-Id: olx5va`） | **失败**：`REPLACE INTO sys_lc_model_table` 语法错——该库的元数据表**缺 5 列**（`tab_position`/`list_display_type`/`display_time_field`/`display_image_field`/`mobile_form_style`，14 列 vs 源库 19 列）；`install_status=3` + 错误信息落库；**回滚成功**：目标库既无 `lc_test` 物理表、元数据 0 条 |
| 8 | **安装（结构匹配的子应用库）** | `POST /lowcode/suite/install`（`X-App-Id: fs5s5c`） | **成功**，耗时 0.6 秒；`install_status=2`；元数据导入 `model`(1)/`column`(12)/`page_source`(4)/`page_registry`(4) |
| 9 | 表名重命名核验 | 查目标库 | 物理表 `lc_test` → **`lc_test_test`**；`sys_lc_model_table.table_name` 同步改写；菜单 path 变为 `/main/dynamic/lc_test_test/list` |
| 10 | **升级** | `POST /lowcode/suite/upgrade`（v2.0.1） | **成功**，耗时 0.6 秒；`current_version` 由 v2.0.0 → **v2.0.1**，`install_status` 保持 2 |
| 11 | **软卸载** | `POST /lowcode/suite/uninstall`（`isHard=false`） | code=200；**物理表 `lc_test_test` 保留**、模型 `del_flag='2'`、页面 `status='1'`（停用）、**页面注册路由清零**、安装记录 `install_status='0'` |

**三条最有价值的实测结论**

1. **`status` 有第 4 个取值 `'3'`（AI 编译中）**，建表注释里没有；发布是**异步编译**，不是简单翻状态。
2. **表名重命名比手册写的更"激进"**：`lc_{suiteCode}` 也躲不过，只有 `_{suiteCode}` 后缀才彻底不触发（§4.3）。
3. **安装失败会正确回滚**（物理表 + 元数据都不残留），失败原因与堆栈落在 `sys_suite_sub_app.error_message`，可直接排障。

**环境层面两个坑（本次一并发现）**

| 坑 | 现象 | 处置 |
|---|---|---|
| 套件包落盘路径是**作者机器路径** | `application.yml` 的 `huidiandian.profile` 为 `C:/projects/base-ry/uploadPath`，包被写到 `C:\projects\base-ry\uploadPath\upload\suite\`（真实磁盘位置 = `Config.getUploadPath()` + `metadata_path` 去掉 `/profile` 前缀）；库里存的 `/profile/suite/...` 只是**逻辑展示路径** | 把 `huidiandian.profile` 改成本机项目路径（如 `D:/idea_pro/newhdd/uploadPath`），否则换机器后 `preCheck`/`install` 会报"元数据大 JSON 文件丢失" |
| 子应用库结构版本不一致 | 同实例下 `db_olx5va` 的元数据表是**旧结构**（14 列），安装必然失败 | 安装前先比对目标库与主库的 `sys_lc_model_table` 列数；结构旧的目标库需先升级表结构，或换一个结构匹配的子应用 |

---

## 附录 A 一页纸检查表（贴在工位上）

**打包前**

- [ ] 模型齐全、主模块排第一、主/子关系已标、**无空模块**
- [ ] 主模块已加「相关字段」，子模块未加
- [ ] `suiteCode` 已定，且套件内表名都是 `lc_{suiteCode}_*` 形态
- [ ] 所有跨套件引用的表，其套件 `suiteCode` 已填进「依赖套件列表」
- [ ] 四类页面（列表 / 添加 / 修改 / 查看）都已**生成并发布**
- [ ] 在线页面编译发布成功、调用的数据服务都存在
- [ ] 菜单能逐个点开，无白屏
- [ ] 工作总结已发给用户，**用户已明确许可打包**
- [ ] 版本号已递增（非首次打包）

**打包后 / 安装后**

- [ ] `sys_suite.status` 已从 `'0'` 变 `'1'`（主应用发布）
- [ ] 在**新建的子应用**里安装（不在源子应用）
- [ ] 菜单出现、列表有数据、详情/修改能打开、子表非空
- [ ] 在线页面能渲染、数据服务能跑、工作台入口按钮能打开
- [ ] 权限点按角色生效

---

## 附录 B 关键落库位置速查

**接口（`SysSuiteController`，`@RequestMapping("/lowcode/suite")`）**

| 用途 | 方法与路径 | 权限 |
|---|---|---|
| 自研套件列表 | `GET /lowcode/suite/list` | `lowcode:suite:manage` |
| 套件市场列表 | `GET /lowcode/suite/marketList` | `lowcode:suite:market` |
| 历史版本 | `GET /lowcode/suite/versions/{suiteId}` | `manage` 或 `market` |
| 安装记录 | `GET /lowcode/suite/installs` / `GET /lowcode/suite/installs/all` | `lowcode:suite:market` |
| 关联页面查询 | `GET /lowcode/suite/relatedPages?modelIds=` | `lowcode:suite:add` |
| **打包上架申请** | `POST /lowcode/suite/applyUpload` | `lowcode:suite:add` |
| **审核发布** | `PUT /lowcode/suite/publish/{suiteId}` | `lowcode:suite:publish` |
| 安装前自检 | `POST /lowcode/suite/preCheck` | `lowcode:suite:install` |
| 安装 | `POST /lowcode/suite/install` | `lowcode:suite:install` |
| 升级 | `POST /lowcode/suite/upgrade` | `lowcode:suite:upgrade` |
| 卸载 | `POST /lowcode/suite/uninstall`（`isHard`） | `lowcode:suite:uninstall` |

> 子应用上下文由 `X-App-Id` 请求头（或 `appId` 参数）决定；未传时取当前登录用户的 `appId`，`_MAIN_` 视为主应用。

**表**

| 表 | 作用 | 关键字段 |
|---|---|---|
| `sys_suite` | 套件主表（**位于主应用库**） | `suite_code` / `suite_name` / `visibility` / `owner_sub_app` / **`status`** / `del_flag` |
| `sys_suite_version` | 套件版本 | `suite_id` / `version_num` / `metadata_path` / `db_script_path` / `suite_metadata` / `dependencies` / `release_note` / `status` |
| `sys_suite_sub_app` | 安装记录 | `sub_app_id` / `suite_id` / `current_version` / **`install_status`** / `error_message` |
| `sys_suite_allowed_apps` | 白名单 | `suite_id` / `sub_app_id` |

**磁盘产物（路径解析，实测）**

| 项 | 说明 |
|---|---|
| 库中存的路径 | `sys_suite_version.metadata_path` / `db_script_path` = `/profile/suite/metadata/*.json`、`/profile/suite/db/*.sql`——**这是逻辑展示路径，不是磁盘真实位置** |
| 真实落盘位置 | `Config.getUploadPath()` + （库中路径去掉 `/profile` 前缀）= `<huidiandian.profile>/upload/suite/metadata/*.json`、`.../suite/db/*.sql` |
| 目录前缀来源 | `huidiandian.profile`（`huidiandian-admin/src/main/resources/application.yml`）；另有 `sys_config.suite.frontend.root.path` 用于前端根路径（未配置时回落源码里的默认值） |
| 实测 | 本机 `huidiandian.profile=C:/projects/base-ry/uploadPath` → 包实际写在 `C:\projects\base-ry\uploadPath\upload\suite\` |
| 迁移提醒 | 换机器/换环境时**包文件与 `sys_suite_version` 记录必须成对迁移**，否则 `preCheck`/`install` 报"元数据大 JSON 文件丢失" |

---

## 附录 C 三段门禁卡（打印出来逐项打勾）

**① 模型与字段组件设计**

- [ ] 模块齐全、主模块第一、主/子关系已标、无空模块
- [ ] 主模块已加「相关字段」（`relate_type` / `select_limit` / `tab_display` / `relate_search` 逐项定死）
- [ ] 子模块未加关联字段；页签子模块列表走 `sys_lc_data_relation`
- [ ] 每个字段都能映射到 `component_type`

**② 系统页面设计**

- [ ] 四类平台生成页面齐全且**已发布**
- [ ] 重点页面（角色工作门户 / 子系统工作台 / 主模块工作台 / 主模块页签）已按 §3.2 设计
- [ ] 在线页面编译发布成功；数据服务 `code` 存在且已发布
- [ ] 菜单逐个点开可访问；`is_customized` 未被误置

**③ 套件打包上架**

- [ ] 工作总结 + 用户功能测试确认 + **用户明确许可**
- [ ] 打包前自检无错误；`suiteCode` 与表名命名空间一致；版本号已递增
- [ ] 主应用审核发布（`status` `'0'` → `'1'`）
- [ ] 在**新建子应用**安装并逐项验证通过（菜单 / 数据 / 页面 / 子表 / 在线页面 / 数据服务 / 工作台按钮 / 权限）
- [ ] 生产环境卸载一律用**软卸载**
