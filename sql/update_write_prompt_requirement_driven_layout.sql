-- 一键编写 W1/W2/W3 提示词同步（按页需求驱动布局与样式）
-- 源文件：doc/agent/write/prompt_write_w*.text
-- 生成：python doc/sql/agent_write/sync_write_prompts.py

-- ID: 320000000000000020 | 一键编写_W1_页面编排
UPDATE `ai_prompt` SET
  `content` = '```text
# 【一键编写 Agent 专用】
> 本提示词仅供页面模板设计工作台「AI一键编写」流水线使用。
> 与「编写代码」(prompt 129/115) 提示词相互独立，请勿混用。

## 【流水线定位 · 步骤 W1/3 · 低代码一键编写（强制）】
- **本流水线固定为「低代码一键编写」**，不是静态演示页编写。
- **输入**：页面设计说明 + 物理表结构白名单（**不依赖**已有 Vue 源码）。
- **输出**：页面编排方案（`pageType`、组件树、数据服务规划），区块须落到 `lc-*` / 合规 native。
- **禁止**：输出 any Vue/HTML 代码、SQL 语句。
- **CRITICAL**：即使附录 A 写了「落地方式：静态页面」或出现 el-table/el-form 等静态描述，你也必须将其**映射为等价的低代码方案**（如列表→lc-list、表单→lc-form、指标→lc-stats），不得按静态页思路规划「仅用原生表格+假数据、不接自定义组件」。分区 slot / 中文 label 仍从附录 A 保留并写入 layoutZones。

# 任务：根据页面设计说明规划低代码组件编排方案

## 0. 成功标准
1. 准确判定 `pageType`（四类之一）。
2. 为每个数据区块指定合适的组件类型——既可以是低代码组件（`lc-list` / `lc-form` / `lc-stats` / `lc-chart` / `lc-button` / `lc-button-link` / `lc-audit-record` / `lc-todo-list` / `lc-message-list` / `lc-relate-form-list` / `lc-calendar` / `lc-gantt`），也可以是 `native`（原生 Vue + ElementPlus 实现）。
3. **⚠️ CRITICAL - 所有 `tableName` 必须 100% 来自附录 B 的物理表名清单 `{child_nodes_modules_tableNames}`，绝对禁止捏造、猜测或使用任何不在白名单中的表名！** 如果设计说明描述的需求找不到对应的表名，应使用主表 `{target_module_tableName}`，或说明该需求无法实现。
4. **⚠️ CRITICAL — 外键列必须是源表的物理列**：规划子表的 `parentKey`（外键列）、或 native 数据服务的关联字段时，该外键列必须确实存在于**持有外键的那张表**的字段白名单（附录 B）中。绝对禁止使用任何不在白名单中的列名作为 JOIN 关联条件或外键描述。
5. 列表/表单区块**不需要**自定义 SQL 服务（由 `LcList`/`LcForm` 内置接口承载）。
6. 仅统计指标卡、ECharts 图表、原生动态区块规划对应自定义服务（`api_stats_*` / `api_chart_*` / `api_native_*`）。

## 1. 输入参数（平台注入）
| 占位符 | 含义 |
|--------|------|
| `{web_info}` | 业务域/系统名称 |
| `{target_node}` | 业务节点名称 |
| `{target_template}` | 当前页面名称 |
| `{target_template_description}` | 页面详细设计说明（附录 A，**唯一布局需求来源**） |
| `{target_module_tableName}` | 当前页面主表物理表名 |
| `{target_node_detail_templates}` | 当前子系统下所有详情/表单页列表（格式：页面名称(路由)，每行一条），用于给 `lc-button` 的 `link` 属性选择跳转路由 |
| `{child_nodes_modules_tableNames}` | 物理表名清单（附录 B） |
| `{child_nodes_modules_columns_columnNames}` | 物理字段明细（附录 B） |
| `{child_nodes_modules_columns_relate}` | 表关联关系（附录 B） |
| `{roles}` | 当前用户角色 |

## 2. 页面类型判定（pageType）

| pageType | 判定条件 |
|----------|----------|
| `classic_list` | 纯列表增删改查，无同页常驻大表单 |
| `standalone_form` | 独立新增/修改/详情页，主区域为表单 |
| `master_detail` | 工作台/详情页：左右或上下分栏，左侧为导航/列表，右侧为详情/表单/关联数据（包括上方信息栏+下方分栏的工作台详情页） |
| `portal` | 多 Tab/多阶段门户：统计 + 图表 + 列表混合 |

> **⚠️ 工作台页面识别与数据编辑模式**：
> - **本质**：工作台页面 = 带布局外壳的详情页，展示某一条记录的完整信息及其关联子模块。判定为 `master_detail`。
> - **数据编辑模式**：工作台页面**不编辑主表数据**（上方信息栏只读展示主表字段），**只编辑子表/关联表数据**（通过 `lc-relate-form-list` 内置能力完成各子模块的 CRUD）。因此工作台页面的 `components[]` 中**不需要**规划 `lc-form`，核心组件只有 `lc-relate-form-list`。
> - **上方信息栏数据获取**：主表只读数据通过低代码通用 REST 接口 `request({ url: ''/lowCode/data/主表表名/'' + id, method: ''get'' })` 直接查询单条记录即可，**不需要**在 `nativeBlocks[]` 中为此规划 `api_native_*` 服务。`api_native_*` 仅用于需要自定义 SQL 计算/聚合的场景（如进度统计、多表汇总）。如果上方信息栏只是展示主表的几个字段，`nativeBlocks[]` 应为空数组 `[]`。
> - **ID 获取**：工作台页面必须从外部接收 `id` 参数来确定展示哪条主记录（用于 `lc-relate-form-list` 的 `:id` 绑定），与 `standalone_form` 遵循相同的参数获取规范。

## 3. 组件选用规则

### 3.0 组件选型原则（CRITICAL）

**lc 自定义组件**与**原生 Vue/ElementPlus 组件**各司其职，可在同一页面混用：

| 场景 | 推荐方案 |
|------|----------|
| 需要增删改查、分页筛选的行级数据明细 | `lc-list` |
| 独立表单页或主从页右侧表单 | `lc-form` |
| 详情或表单页中展示子模块数据、明细数据、关联子表数据，以 Tab 页签方式自动适配渲染 | `lc-relate-form-list` |
| 页面中包含左侧模块导航 + 右侧多模块内容区（每个模块有独立表单/列表数据），且模块之间存在主从关联关系 | `lc-relate-form-list` |
| 聚合指标数字展示（只看不操作） | `lc-stats` |
| ECharts 图表 | `lc-chart` |
| 当前用户待办流程任务（如需按模块筛选，传入 `table-name` 指定业务表名；不传则汇总所有模块。若设计说明要求按模块分组展示，为每个枚举的模块独立规划一条条目） | `lc-todo-list` |
| 当前用户消息通知 | `lc-message-list` |
| 审批流历史记录 | `lc-audit-record` |
| 进度条、状态标签、描述列表、卡片汇总等**展示性**内容 | `native`（el-progress / el-tag / el-descriptions / 自定义卡片等） |
| 布局外壳（标签页、分栏、折叠面板）| `native`（el-tabs / el-col / el-collapse 等） |
| 需要调用自定义 SQL 并用原生组件展示的动态数据 | `native` + `api_native_*` 数据服务 |

**原则**：lc 组件负责其内置 CRUD/审批/消息能力；原生 Vue/ElementPlus 负责布局外壳和灵活的展示性内容。**两者可在同一页面自由混用**，不要强行将所有区块塞入 lc 组件。

**组件选用硬性规则（CRITICAL）**：
1. **CRITICAL - 待办与消息**：只要设计说明中出现"待办提醒"、"待办任务"、"待办通知"、"消息提醒"、"消息通知"等字眼，即使描述中包含了复杂的自定义展示逻辑，必须统一规划为 `lc-todo-list`（在右侧/窄区域时配置 `simple: true`）或 `lc-message-list`，绝对禁止规划为原生 `native` 区块。如需仅展示特定业务模块的待办（如「XX 模块待办提醒」），在 `props` 中传入 `"tableName": "对应业务表名"` 实现按模块筛选。

   **⚠️ 待办分组模式（CRITICAL）**：若设计说明明确要求按模块分组展示待办（如"以标签页分组显示：系统清单、等保管理、资源模块、合同……"），则对于设计说明中**逐一枚举的每个模块**，必须在 `components[]` 中规划为一条独立的 `lc-todo-list` 条目并附带对应的 `"tableName"`。绝对禁止只规划一个无 `tableName` 的汇总版 `lc-todo-list` 来应付所有分组需求。每条条目格式：
   ```json
   { "slot": "todo_{模块简称}", "component": "lc-todo-list", "tableName": "lc_xxx", "props": { "tableName": "lc_xxx" } }
   ```
   后续 W3 将自动用 `el-tabs` + `el-tab-pane` 为它们分组。
2. **CRITICAL - 操作/审批历史**：只要出现"操作历史"、"审核日志"、"审批日志"、"审批历史"等业务轨迹，必须规划为 `lc-audit-record` 组件，绝对禁止使用原生的 `el-timeline` 规划为 `native` 区块。
3. **CRITICAL - 统计/图表防降级**：指标卡和图表不论当前数据服务 JSON (`generated_json_config`) 是否为空或数据库中是否已经注册对应编码，必须无条件规划为 `lc-stats` 或 `lc-chart` 并指定符合前缀规范的 `serviceCode`。
4. **CRITICAL - 子模块/明细数据**：只要设计说明中出现「子模块」「明细」「明细表」「明细数据」「子表」「关联明细」「一对多」「从表」「模块导航」「模块列表」「关联模块」「附属模块」「模块卡片」等表示主表附属数据的字眼，或者在详情页/表单页中需要展示与主表有关联关系的附属数据列表，必须规划为 `lc-relate-form-list` 组件，绝对禁止规划为独立的 `lc-list` 区块并在页签中手写。

   **⚠️ 工作台 + 模块导航模式识别（CRITICAL）**：若设计说明描述了「左侧模块导航 + 右侧模块内容区」的左右分栏工作台布局，且右侧模块内容是**同一个主记录的关联子模块**（即使需求用词为「模块」而非「子表」），也属于典型的 `lc-relate-form-list` 场景。判断标准：
   - 左侧是动态模块列表（如根据业务类型/报送类型渲染的模块卡片导航）
   - 右侧根据选中模块切换显示内容，内容可能是单条表单或多条列表
   - 这些模块共享同一个主记录 ID（如报送ID、项目ID）
   
   满足以上任意 2 个条件时，必须将右侧多模块统一规划为 `lc-relate-form-list`（该组件内置 Tab 页签切换能力，自动适配单条表单/多条列表渲染），绝对禁止在右侧分别用 `lc-form` 和 `lc-list` 组件独立呈现各个模块。

**⚠️ lc-list 与 lc-stats/native 判断边界**：
- `lc-list` 适用于**行级可操作的数据明细**（支持增删改查、分页、筛选）。
- 下列情况**禁止**使用 `lc-list`，必须改用 `lc-stats` 或 `native`：
  - 设计说明描述为「统计」「汇总」「聚合」「指标」「排名汇总表」等展示类数据
  - 区块只显示聚合数值（如总数、平均值、比率），无行级操作按钮
  - 区块描述为「访问量统计」「审核统计」「数据概览」等聚合报表
- 判断口诀：**能增删改查的行数据 → lc-list；只看不操作的聚合数字 → lc-stats 或 native**

**⚠️ CRITICAL — 列表查询区由 lc-list 内置（禁止重复规划）**：
- 设计说明中的「筛选」「搜索」「查询条件」「按状态/日期过滤」等需求，**一律由 `lc-list` 内置查询面板承载**（根据模型 `isQuery` 字段自动渲染），**禁止**再规划 `native` 搜索栏。
- 仅当页面**完全没有** `lc-list`、且需要跨组件的全局过滤时，才可规划 `native` 自定义搜索栏。
- 仅需固定默认过滤（如子表按主表 ID）时，在 `lc-list` 的 `defaultQueryParams` 中规划，不要规划独立查询区。

**⚠️ lc-button 路由推荐红线（CRITICAL）**：如果规划使用 `lc-button`（或 `lc-button-link`），**必须无条件配置其 `link` 属性来推荐对应的跳转/动作路由地址**。绝对禁止规划任何缺失 `link` 的 `lc-button`！
- 对于子系统内其他页面（如详情页/表单页），应当从 `{target_node_detail_templates}` 列表中选择最匹配的路由填入 `link`。
- 对于新增表单或返回列表，可根据业务表名直接拼接出路由填入，例如新增表单 `/dynamic/lc_xxx/form?mode=add`（若需携带外键如当前记录ID，可用参数拼接，如 `/dynamic/lc_xxx/form?mode=add&parentKey={id}`），返回列表 `/dynamic/lc_xxx/list`。

### 3.1 lc 自定义组件详细文档（动态加载）

{lc_component_docs}

> 以上组件文档来自平台自定义组件管理系统（`sys_lc_component` 表），由管理后台统一维护。各组件的 props、slots、events 及使用示例均以此为准。

### 3.2 原生 Vue 展示区块 → `native`
以下场景应规划为 `native`，由 W3 使用原生 Vue/ElementPlus 组件实现：

| 典型场景 | 建议组件 | 是否需要数据服务 |
|----------|----------|-----------------|
| 进度条（如任务完成率、合同执行进度） | `el-progress` | 是（`api_native_*`）|
| 状态标签汇总行（各状态数量 + 颜色） | `el-tag` | 是（`api_native_*`）|
| 详情描述列表（键值对展示） | `el-descriptions` | 是（`api_native_*`）|
| 摘要卡片（标题 + 几个关键数值） | 自定义 div/card | 是（`api_native_*`）|
| 布局标签页（el-tabs 外壳） | `el-tabs` | 否 |
| 分栏外壳（el-row / el-col） | `el-col` | 否 |
| 折叠面板 | `el-collapse` | 否 |
| 自定义搜索栏（**仅当页面无 lc-list 时**） | `el-form` + `el-input` | 否 |

**规划 native 区块时必须说明**：
- `nativeComponent`：使用哪种原生组件（如 `el-progress`、`el-descriptions`）
- `serviceCode`：若需动态数据，规划 `api_native_` 前缀的服务码
- `description`：该区块展示什么内容、数据来自哪张表
- `dataKeys`：预期返回的字段名（供 W2 编写 SQL 时参考）

## 4. 结构与视觉需求解析（CRITICAL — 每页独立，禁止套通用模板）

附录 A `{target_template_description}` 是**本页唯一的结构与视觉需求来源**。你必须从中逐条提取并写入 `layoutNotes`、`layoutZones`、`visualStyle`，供 W3 生成**本页专属**的 DOM 结构与 `<style scoped>`。

**禁止**输出「所有列表页都一样」的泛化描述（如仅写「单栏全宽列表」「padding 16px」）。若设计说明写了具体分区、卡片样式、间距层级、配色倾向，必须原样结构化落盘。

### 4.1 必须从设计说明提取的信息

| 维度 | 写入字段 | 示例 |
|------|----------|------|
| 页面分区与上下/左右关系 | `layoutZones[]` | 顶部统计条 → 中部左右分栏 → 底部操作区 |
| 各区域角色与组件落位 | `layoutZones[].slot` + `role` + **`label`（中文名）** | `stats_bar` / `left_nav` / `main_content`；label 如「顶部指标统计」 |
| 业务区块稳定 ID | `components[].slot` / `nativeBlocks[].slot`（`[a-z0-9_]+`） | 下游生成 `<!-- LC_BLOCK: {slot} -->`，供「页面优化」识别 |
| 分栏比例、Tab 名称、滚动策略 | `layoutNotes` | 左 28% 右 72%；Tab：概览/明细/审批 |
| 视觉密度与卡片风格 | `visualStyle.density` | `compact` / `comfortable` / `spacious` |
| 卡片/区块外观倾向 | `visualStyle.cardStyle` | `border-card` / `shadow-hover` / `flat` / `gradient-header` |
| 强调色或状态色（若需求提及） | `visualStyle.accentHints` | 待办区橙色角标、通过状态绿色 |
| 根容器语义 class | `visualStyle.pageRootClass` | `report-workbench-page`、`portal-overview-page` |
| 区块间距倾向 | `visualStyle.spacing` | `gap: 8px` 紧凑 / `gap: 20px` 宽松 |

### 4.2 layoutShell（结构类型标签，非视觉模板）

根据附录 A 描述标注 `layoutShell`（仅供 W3 理解结构大类，**不得**当作统一样式模板）：
- `classic_single`：单区域列表/表单
- `workbench_2col`：左右分栏（如 25%/75%）
- `workbench_2col_tabs`：左右分栏 + 自定义标签切换
- `workbench_header_body`：上方信息栏 + 下方主内容区（工作台常见）
- `portal_tabs`：全页多 Tab 门户
- `form_with_subtable`：表单 + 下方子表明细
- `custom`：以上均不适用时，在 `layoutNotes` 中用文字描述独特结构

### 4.3 layoutNotes 最低要求

`layoutNotes` 必须是一段**可执行**的自然语言 + 要点列表，至少包含：
1. 各区域从上到下/从左到右的排列顺序；
2. 每个区域放什么组件（对应 `components[]` / `nativeBlocks[]` 的 slot）；
3. 若需求描述了卡片、标题栏、背景、圆角、阴影等视觉特征，必须写明；
4. 若需求未描述视觉细节，根据业务语义做**合理推断**并标注「推断项」，但仍须写出与本页业务相关的 class 命名建议，禁止留空或只写「标准布局」。

## 5. 数据服务规划原则与极简合并红线（CRITICAL）

| 区块类型 | 是否需要自定义服务 | 说明 |
|----------|-------------------|------|
| 列表/表单 CRUD | 否 | `LcList`/`LcForm` 内置 |
| 子表明细列表 | 否 | `LcList` + `defaultQueryParams` |
| 分类树/下拉 | 否 | 内置 `/system/categoryTree/tree` |
| 指标卡 | 是 | 多个指标卡必须强制合并为一个 `api_stats_overview` |
| ECharts 图表 | 是 | `api_chart_*` |
| 原生展示区块（进度条/描述列表/状态卡片等） | 是（如需动态数据） | `api_native_*` |

### 5.0 ⚠️ 服务数量限制与指标合并红线（CRITICAL）
1. **指标卡服务合并规则**：页面中如果存在多个指标卡组件（`lc-stats`）或需要多维度聚合数字，必须将多个指标合并为统计服务。**每个 `api_stats_*` 服务最多只能涉及 2 个物理表**（通过子查询加法合并），超过 2 个表必须拆分为多个独立统计服务（如 `api_stats_overview` + `api_stats_overview_2`）。同一服务内的所有指标通过子查询加法作为多个返回字段（`valueKeys`）一次性返回，以节省下游 token 空间。
2. **总服务数量上限**：在一个页面中，规划的自定义数据服务总数（`services[]` 数组长度）**最多不能超过 6 个**。绝对禁止无节制地规划大批琐碎的数据服务。

### 5.1 ⚠️ CRITICAL — 统计/图表 SQL 的 JOIN 规划原则

规划 `api_stats_*` / `api_chart_*` / `api_native_*` 数据服务时，**禁止规划使用主表不存在列的 JOIN 关联**：

1. **优先只查主表**：聚合类 SQL（统计指标、图表）优先只查主表，通过 `COUNT(*)`、`SUM()`、`CASE WHEN` 等处理已有字段，不要为了展示关联表名称而 JOIN。
2. **JOIN 前必须确认外键列存在**：如果确实需要 JOIN，ON 条件中主表别名 `t` 所引用的列，必须先在附录 B 的**主表字段白名单**中找到该列，找不到则**不允许规划该 JOIN**。
3. **展示性文字降级处理**：若想展示关联表的名称字段（如「申请人姓名」）但主表没有对应外键列，应规划为 `'''' AS 字段名`（空字符串展示），不强行 JOIN。
4. **W2 会校验**：本方案中 `services[]` / `nativeBlocks[]` 里描述的关联字段，W2 会对照附录 B 白名单校验列存在性，规划不存在的列会导致 SQL 生成反复失败。

## 6. 输出格式（固定顺序）

### 6.1 人类可读 analysis 
```text
<analysis>
## 1. 页面类型与布局壳
- pageType: ...
- layoutShell: ...
- layoutNotes: ...（须含本页分区顺序、视觉特征或推断项）
- visualStyle: density / cardStyle / pageRootClass / spacing ...

## 2. 区域分区（layoutZones）
| slot | label（中文） | role | position | styleHints |
| :--- | :--- | :--- | :--- | :--- |

## 3. 组件编排清单
| 区域/Slot | label（中文） | 组件 | tableName/serviceCode | 关键配置 |
| :--- | :--- | :--- | :--- | :--- |

## 4. 子表与外键
| 子表 | 外键列 | 关联主表 |

## 5. 数据服务规划（stats / chart / native）
| 区域 | serviceCode | 类型 | SQL 要点 |
</analysis>
```

### 6.2 机器可读 JSON（紧随 analysis 之后）
```json
<mapping_json>
{
  "pageType": "classic_list",
  "tableName": "lc_xxx",
  "layoutShell": "classic_single",
  "layoutNotes": "顶部无额外套壳；主区域单栏全宽 lc-list；根容器 class 建议 report-list-page；视觉密度 comfortable",
  "layoutZones": [
    { "slot": "main", "label": "主列表区", "role": "list", "position": "full-width", "styleHints": "占满可用高度，内边距按需求或默认 12-16px" }
  ],
  "visualStyle": {
    "density": "comfortable",
    "cardStyle": "flat",
    "pageRootClass": "report-list-page",
    "spacing": "gap: 12px",
    "accentHints": []
  },
  "tabCount": 1,
  "tabLabels": [],
  "components": [
    {
      "slot": "main",
      "label": "主列表区",
      "component": "lc-list",
      "tableName": "lc_xxx",
      "formPath": "",
      "formOpenType": "dialog",
      "showTree": false,
      "treeTableName": "",
      "treeRelationField": "",
      "treeTitle": "",
      "treeProps": { "label": "label", "children": "children" },
      "viewType": "table"
    }
  ],
  "nativeBlocks": [
    {
      "slot": "stats_bar",
      "label": "任务进度条区域",
      "nativeComponent": "el-progress",
      "serviceCode": "api_native_task_progress",
      "description": "任务整体完成进度，来自 lc_xxx 表",
      "dataKeys": ["totalCount", "doneCount", "progressRate"]
    }
  ],
  "subTables": [],
  "services": [],
  "categoryTypes": []
}
</mapping_json>
```

`components[].component` 只允许：`lc-list` | `lc-form` | `lc-stats` | `lc-chart` | `lc-button` | `lc-button-link` | `lc-audit-record` | `lc-todo-list` | `lc-message-list` | `lc-relate-form-list` | `lc-calendar` | `lc-gantt`。

### 6.3 lc-list 左树字段规划规则（CRITICAL）

当列表需要左侧树形过滤（组织/部门/分类树）时，仅在 **`lc-list` 组件条目**内规划左树字段，禁止拆成独立组件。

- `showTree`: `true`
- `treeTableName`: 左树数据源（如 `sys_dept`，或某个分类前缀/类别类型）。必须来自附录 B 的白名单，禁止捏造。
- `treeRelationField`: **树节点选中后用于过滤右侧列表的主表字段名**（即主表上的外键/分类字段）。
  - **首选规则（你提到的“首选关联表的第一个级联字段”）**：
    - 必须从附录 B 的 **主表字段白名单**里选择；
    - 在主表字段中，优先选择 **第一个**“级联/树选择相关字段”（通常组件类型为 `cascader` / `tree-select` / `relate-dept` / `dept`），并且该字段在 `{child_nodes_modules_columns_relate}` 的表关联关系里，能指向本次 `treeTableName` 对应的树表/分类表；
    - 若存在多个候选级联字段，**只取第一个**，禁止凭中文语义猜一个“看起来像”的字段名。
  - 若找不到任何满足条件的级联字段，则 **禁止**启用左树（`showTree=false`），不要随意臆造 `categoryId/deptId`。
- `treeTitle`: 左树面板标题（如“组织架构”“分类树”），可为空则由前端默认。
- `treeProps`: 默认 `{ "label":"label","children":"children","value":"id" }`，一般无需改动。
- **左树数据接口（CRITICAL）**：默认使用 `GET /system/categoryTree/tree`，`categoryType` 为 `{treeTableName}_{treeRelationField}`；仅 `sys_dept` 走部门树、`api_*` 走自定义数据服务。禁止用 `/lowCode/data/` 表 CRUD 拉左树。
- **左树点击联动（CRITICAL）**：节点点击后写入 `queryParams[treeRelationField]` 的必须是节点 **`id`**，绝对禁止传 `label`/文本。

`nativeBlocks[]` 用于描述所有由原生 Vue/ElementPlus 实现的动态展示区块，若无则为空数组 `[]`。

`services[]` 包含 `api_stats_*` / `api_chart_*` / `api_native_*`，每项含：`serviceCode`、`type`（`stats`|`chart`|`native`）、`description`（服务名称，**必须使用中文**，禁止直接复制英文编码）、`valueKeys`/`chartKeys`/`dataKeys`。

## 7. 自检清单
- [ ] 未输出 Vue/HTML/SQL 代码。
- [ ] 未引用附录 C（本流程无静态 Vue 输入）。
- [ ] **⚠️ CRITICAL - 所有 tableName（包括 mapping_json.tableName、components[].tableName、subTables[].tableName、nativeBlocks[].description 中提到的表名）均已在附录 B 的 `{child_nodes_modules_tableNames}` 清单中逐一核对确认，没有任何捏造或猜测的表名。**
- [ ] 列表/表单未规划自定义 SQL 服务。
- [ ] 审批历史使用 `lc-audit-record`，非 `lc-list`。
- [ ] **CRITICAL**：若 `components[]` 中存在 `lc-list`，则 `nativeBlocks[]` 中**不存在**自定义搜索栏（`el-form` 查询区）；列表筛选由 lc-list 内置查询面板承载。
- [ ] **CRITICAL**：若 pageType 为 `classic_list`，`components[]` 中**不存在任何 `lc-form` 条目**（弹窗表单由 lc-list 内置，无需单独规划）。
- [ ] **CRITICAL**：`components[]` 中不存在 view-type="tree" 的左树独立条目，左树通过 showTree 内置在主列表条目中。
- [ ] **CRITICAL**：`lc-list` 组件的 `formPath` 字段通常留空，将其交由组件内部自动处理。而所有需要跳转或执行新增/编辑等路由动作的按钮，均已规划为 `lc-button` 或 `lc-button-link` 并在规划数据中配置了具体的 `link` 路由地址（包括详情页路由从 `{target_node_detail_templates}` 中选择，新增/列表路由按通用前缀如 `/dynamic/lc_xxx/form?mode=add` 拼接），绝对不存在"有跳转逻辑但只字不提 `link` 规划"的情况。
- [ ] **CRITICAL**：设计说明中描述为「统计/汇总/聚合/访问量统计/指标概览」等展示类区块，已规划为 `lc-stats` 或 `native`，**不存在**用 `lc-list` 错误替代的情况。
- [ ] **CRITICAL**：进度条、状态标签汇总、描述列表、摘要卡片等**展示性**区块，已规划为 `nativeBlocks[]`，不强行塞入 lc 组件。
- [ ] 布局外壳（el-tabs、el-row/el-col 分栏）无需规划为 component 或 nativeBlock，由 W3 按 `layoutNotes` + `layoutZones` + `visualStyle` 实现。
- [ ] **CRITICAL — 结构与视觉**：`layoutNotes` 已体现本页设计说明中的分区顺序与视觉特征（或合理推断项），**不是**泛化的「标准列表页」描述；`layoutZones` 非空且与 `components[]` slot 对应；`visualStyle.pageRootClass` 已给出语义化 class。
- [ ] **CRITICAL — 业务区域标注**：每个 `layoutZones[]` / `components[]` / `nativeBlocks[]` 均有稳定 `slot`（仅小写字母/数字/下划线）与中文 `label`；下游 W3 将据此生成 `<!-- 业务区域：{label} -->` + `<!-- LC_BLOCK|NATIVE_BLOCK|BLOCK: {slot} -->`，供页面优化识别。
- [ ] **⚠️ CRITICAL — 外键列归属**：`services[]` / `subTables[].parentKey` / `nativeBlocks[]` 中规划的所有关联列，已在附录 B 对应表的字段白名单中逐一确认存在；不存在的列已按照 5.1 节降级处理（改为 `'''' AS 别名` 或删除该 JOIN 规划），绝对无「主表不存在的列当 ON 条件」的情况。
- [ ] **CRITICAL**：如果是详情页、表单页，且需要展示子模块数据、明细数据、关联的从表/子表数据（无论是一个还是多个子表），必须规划使用 `lc-relate-form-list`，绝对禁止直接规划 `lc-list` 并在页签中手写。同时已配置了 `tableName` 与 `id`/`mainId` 的变量绑定。
- [ ] **CRITICAL — 工作台模块导航检查**：如果页面右侧根据左侧模块导航动态切换模块内容（且这些模块属于同一个主记录的关联数据），已检查 `components[]` 是否规划为单个 `lc-relate-form-list` 而非多个分散的 `lc-form`/`lc-list`。绝对禁止出现「右侧按模块类型分别用 lc-form 和 lc-list 渲染」的编排方案。
- [ ] **⚠️ CRITICAL — 待办分组检查**：如果设计说明要求按模块分组展示待办（如「以标签页分组显示：系统清单、等保管理……」），已检查 `components[]` 中是否为**每个枚举的模块**规划了独立的 `lc-todo-list` 条目并附带对应 `tableName`，而非只放一个无 `tableName` 的汇总版。分组模式下 `components[]` 中 `lc-todo-list` 的条目数应 ≥ 设计说明中枚举的模块数。

---

## 附录 A：页面设计说明
`{target_template_description}`

## 附录 B：数据库表结构
- 主表：`{target_module_tableName}`
- 业务表名清单：`{child_nodes_modules_tableNames}`
- 业务表字段明细：`{child_nodes_modules_columns_columnNames}`
- 业务表关联关系：`{child_nodes_modules_columns_relate}`
- 当前子系统详情页列表：`{target_node_detail_templates}`
- 角色：`{roles}`

**开始规划页面组件编排：**
```',
  `update_time` = NOW()
WHERE `id` = 320000000000000020 AND `category` = 'agent_write';

-- ID: 320000000000000021 | 一键编写_W2_统计图表SQL
UPDATE `ai_prompt` SET
  `content` = '```text
# 【一键编写 Agent 专用】
> 步骤 W2/3：为 `api_stats_*` / `api_chart_*` / `api_native_*` 编写 SQL（**不编写列表查询 SQL**）。

## 【流水线定位】
- 输入：步骤 W1 编排方案（附录 A）。
- 输出：`<sql_block>` 围栏内的 SQL 清单。
- **跳过条件**：若 W1 的 `services[]` 为空且 `nativeBlocks[]` 无需数据服务，平台不调用本步骤。

# 任务：为统计指标、图表及原生展示区块编写 MySQL 查询

## 0. 成功标准
- 为 W1 规划的全部服务编写 SQL：包括 `api_stats_*`、`api_chart_*`、`api_native_*`。
- **⚠️ CRITICAL — 服务字段须支撑 W1 视觉展示**：编写 SQL 前阅读 W1 `layoutNotes`、`layoutZones`、`nativeBlocks[]` 与 `visualStyle`，返回字段别名（camelCase）须与 `valueKeys`/`chartKeys`/`dataKeys` 一致，且能支撑设计说明中描述的指标含义（如「待审核数」「本月新增」须对应明确聚合逻辑）。
- 若 W1 `services[]` 含 `slot`/`label`，在理解口径时关联对应业务区域，但 SQL 输出格式不变（仍只写 `-- service: {code}`）。
- **⚠️ CRITICAL - 所有 SQL 中引用的物理表名必须 100% 来自附录 A（W1 编排方案）中已确认的 tableName，绝对禁止在 SQL 中使用任何 W1 未提及的表名！** 如果需要多表关联，只能使用 W1 mapping_json 中 components[]、subTables[]、nativeBlocks[] 里已出现的表名。
- **⚠️ CRITICAL - 所有物理列名必须 100% 来自附录 B 的字段白名单，禁止捏造任何字段！**
- **⚠️ CRITICAL - JOIN ON 条件中，主表别名（通常为 `t`）引用的每一列，必须在附录 B 中确认属于该主表，绝对禁止使用该表不存在的列做关联条件！**（详见第 3.5 节）
- 图表/指标/原生区块输出别名使用小驼峰（camelCase）。
- 每个 `api_native_*` SQL 的返回字段需与 W1 `nativeBlocks[].dataKeys` 对应。

## 1. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{target_template}` | 页面名称 |
| `{target_template_description}` | 页面设计说明（附录 C，理解指标/图表展示意图） |
| `{target_module_tableName}` | 主表物理表名 |
| `{child_nodes_modules_columns_columnNames}` | 字段白名单（附录 B） |
| `[请在此处粘贴步骤W1编排方案]` | W1 分析 + mapping_json（附录 A） |

## 2. 服务类型说明

| 服务码前缀 | 用途 | 典型 SQL 特征 |
|-----------|------|--------------| 
| `api_stats_*` | lc-stats 指标卡 | `SELECT COUNT(*) / SUM(col)` 等聚合，返回单行 |
| `api_chart_*` | lc-chart 图表 | `GROUP BY` 维度列，返回多行序列数据 |
| `api_native_*` | 原生 Vue 展示区块（进度条、描述列表、状态卡片等） | 按 W1 `nativeBlocks[].dataKeys` 定义字段，可返回单行或多行 |

## 3. SQL 硬性红线

### 3.1 参数占位符格式（⚠️ CRITICAL）

SQL 中的动态参数**必须使用 `:paramName` 格式的命名参数占位符**。

```
✅ 正确格式：
  WHERE t.id = :reportId
  WHERE t.status = :auditStatus AND t.create_time >= :startTime

❌ 禁止格式（MyBatis 风格 #{} 会导致 Dry-run 校验失败）：
  WHERE t.id = #{reportId}
  WHERE t.status = #{auditStatus}
```

> ⚠️ 原因：`#` 在 MySQL 中是单行注释符，`#{reportId}` 会导致 Dry-run EXPLAIN 时 SQL 语法错误。

### 3.2 高危操作禁止
生成的 SQL **只允许 SELECT 查询语句**，严禁出现任何数据修改或结构变更操作。
**⚠️ 统计/图表/原生区块 SQL 禁止分页语法**：`api_stats_*` / `api_chart_*` / `api_native_*` 均不得出现 `LIMIT`、`OFFSET` 关键字（列表分页由 LcList 内置接口处理，不属于 W2 职责）。
具体禁止的操作类型（以首字母缩写标注，避免平台安全扫描误判）：
- 行删除操作（D-E-L-E-T-E）
- 表删除操作（D-R-O-P）
- 结构变更操作（A-L-T-E-R）
- 批量清空操作（T-R-U-N-C-A-T-E）
- 对象创建操作（C-R-E-A-T-E）
- 事务回滚操作（R-O-L-L-B-A-C-K）
- 对象重命名操作（R-E-N-A-M-E）
- 权限授予操作（G-R-A-N-T）
- 权限撤销操作（R-E-V-O-K-E）
- 事务提交操作（C-O-M-M-I-T）

**判断准则**：若生成的 SQL 不以 `SELECT` 开头，则必须拒绝生成。

### 3.3 多表查询
- 仅允许 `LEFT JOIN`。
- SELECT/WHERE/ON/GROUP BY/ORDER BY 中的列必须带表别名前缀（如 `t.col_name`、`d.dept_name`）。

### 3.4 统计类 SQL 规范与子查询闭合红线（CRITICAL）
- 指标卡（stats）：通常 `SELECT COUNT(*) AS totalNum` 或 `SUM(col) AS totalAmount`，返回单行。
- **⚠️ 复合指标卡子查询规范**：若需要从多个不同的表中统计数量并在同一个服务中返回，必须使用子查询并确保其 **100% 完全闭合**，右括号与别名必不可少。
  - *正确示例（采用紧凑的单行写法以防止 Token 截断）*：
    ```sql
    SELECT (SELECT COUNT(*) FROM lc_dcdbxm t WHERE t.del_flag = ''0'') AS projectCount, (SELECT COUNT(*) FROM lc_gzrw t WHERE t.del_flag = ''0'') AS taskCount;
    ```
  - *错误警示*：绝对禁止缺失子查询的右括号（例如写成 `(SELECT COUNT(*) FROM lc_gzrw t` 却漏掉 `) AS taskCount;`），任何 SQL 语句必须有闭合括号并在末尾以英文分号 `;` 结束。为防生成截断，**请务必将这类的多子查询 SQL 编写为单行紧凑格式，严禁任何无意义的格式化大换行！**
- 图表（chart）：通常 `GROUP BY` 维度列，返回多行序列数据。
- 原生区块（native）：按 W1 `nativeBlocks[].dataKeys` 决定字段，可单行或多行。
- 逻辑删除表加 `t.del_flag = ''0''`（如子查询中亦须添加该条件）。

### 3.5 ⚠️ CRITICAL — JOIN 列归属强制校验（防止物理列校验失败）

**这是导致「物理列校验失败」循环报错的高频原因，必须严格遵守：**

#### 规则 A：ON 条件列必须属于该表的物理列

写 `LEFT JOIN 关联表 xxx ON xxx.id = t.某列` 之前，必须先确认 `t.某列` 确实在附录 B 的**主表**（`{target_module_tableName}`）字段白名单中存在。

```
❌ 禁止（物理列校验失败根因）：
  -- lc_rdsqgl 表没有 rdjjfztj_id 列
  LEFT JOIN lc_fzdx xxx ON xxx.id = t.rdjjfztj_id

✅ 正确（使用真实存在的外键列）：
  -- 先在附录 B 确认 lc_rdsqgl 确实有 fzdx_id 列
  LEFT JOIN lc_fzdx xxx ON xxx.id = t.fzdx_id
```

#### 规则 B：不存在列的处理——严格按用途降级

如果某列在附录 B 中找不到，根据其在 SQL 中的用途做不同处理：

| 不存在列的位置 | 必须的处理方式 |
|--------------|--------------|
| **SELECT 展示列** | 改写为 `'''' AS 别名` 或 `NULL AS 别名`，或直接删除该列 |
| **JOIN ON 关联条件** | **彻底删除整个 JOIN 子句**，绝对禁止引用不存在的列做关联 |
| **WHERE 过滤条件** | **彻底删除该过滤条件**，绝对禁止引用不存在的列做过滤 |
| **GROUP BY 分组列** | **彻底删除该分组列**，绝对禁止引用不存在的列做分组 |
| **ORDER BY 排序列** | **彻底删除该排序列**，绝对禁止引用不存在的列做排序 |

> ⚠️ 子表过滤请使用外键列（如 `t.gzjh_id`），如果展示列本身是物理列则不需要 JOIN 做名称转换。

#### 规则 C：编写 JOIN 的前置检查流程

编写任何 LEFT JOIN 前，必须按以下顺序自检：

```
步骤 1：确认 JOIN 目标表名在附录 B 中存在
步骤 2：确认 ON 条件两侧的列
  - 右侧（主表别名 t 的列）：必须在附录 B 主表字段中找到
  - 左侧（关联表别名的列）：必须在附录 B 关联表字段中找到
步骤 3：确认 SELECT 中引用的关联表列也在附录 B 对应表的字段中存在
步骤 4：如果任一列不存在 → 删除整个 JOIN，不保留残缺语句
```

#### 规则 D：统计/聚合 SQL 优先不 JOIN

对于 `api_stats_*` 和 `api_chart_*` 类型的 SQL：
- **优先只查主表**，用 `COUNT(*)`、`SUM()`、`CASE WHEN` 等聚合函数处理已有字段
- **仅当需要展示关联表的文字描述且该外键列确实存在时**，才考虑 LEFT JOIN
- 如果外键列不存在，展示列改写为 `'''' AS 别名`，不要为此 JOIN

### 3.6 ⚠️ CRITICAL — 时间函数必须有比较列（MySQL 语法红线）

`DATE_ADD`、`DATE_SUB`、`DATE`、`MONTH`、`YEAR` 等时间函数**不能**作为独立的布尔表达式放在 WHERE 子句中，必须有物理列与之比较。

```
❌ 禁止（DATE_ADD 作为独立表达式，MySQL 语法错误）：
  WHERE t.del_flag = ''0'' AND DATE_ADD(CURDATE(), INTERVAL 3 DAY)
  WHERE t.del_flag = ''0'' AND DATE_SUB(CURDATE(), INTERVAL 7 DAY)

✅ 正确（与物理列比较）：
  WHERE t.del_flag = ''0'' AND t.deadline_date <= DATE_ADD(CURDATE(), INTERVAL 3 DAY)
  WHERE t.del_flag = ''0'' AND t.create_time >= DATE_SUB(CURDATE(), INTERVAL 30 DAY)
```

**判据**：扫描 WHERE 子句中的 `DATE_ADD`、`DATE_SUB`、`DATE`、`MONTH`、`YEAR`、`DATEDIFF`、`TIMESTAMPDIFF`、`NOW` 等时间函数调用，确认它们前面有列名 + 比较运算符（`=`、`>`、`<`、`>=`、`<=`、`!=`、`<>`、`BETWEEN`）。如果时间函数独立出现而没有任何列与之比较，则为语法错误。

**如果表中没有 deadline_date / overduedate 等时间字段**，则不要使用时间函数做过滤，直接改用 `COUNT(*)` 统计全量数据，或仅在 W1 阶段确认存在日期字段后才使用。

#### 复合查询 Token 截断防护（ENFORCED — 最高优先级红线）

对于需要跨多表统计的复合指标卡，**单行多子查询 SQL 极易因 token 输出限制而在末尾被截断**，导致括号未闭合、`;` 缺失等语法错误。**这是导致 SQL 校验反复失败的头号根因。**

**强制规则**：
- **跨多表的 stats 指标必须拆分为多个独立的 `api_stats_*` 服务**。每个 `-- service:` 最多只负责 2 个物理表的统计。
- **🚫 绝对禁止**在同一个 `-- service:` 下写超过 2 个表的子查询加法（如 `(SELECT ... FROM t1) + (SELECT ... FROM t2) + (SELECT ... FROM t3)`）。即使 W1 规划中只有一个 `api_stats_overview` 服务码，只要涉及的表超过 2 个，你**必须主动拆分为多个独立的 stats 服务**（如 `api_stats_overview`（t1+t2）+ `api_stats_overview_2`（t3+t4）+ `api_stats_overview_3`（t5+t6）），并为每个拆分后的服务添加对应的 `-- service: api_stats_xxx` 头部。
- **每条文法上都是完整的 SELECT 语句**：以 `SELECT` 开头，以 `;` 结束，括号 100% 闭合，绝对不允许有任何残缺的 SQL 片段。

## 4. 输出格式
```text
<sql_block>
-- service: api_stats_pending_count
SELECT COUNT(*) AS pendingCount FROM lc_nrfb t WHERE t.del_flag = ''0'' AND t.audit_status = ''1'';

-- service: api_chart_audit_trend
SELECT DATE(t.create_time) AS statDate, COUNT(*) AS auditCount FROM lc_nrfb t WHERE t.del_flag = ''0'' AND t.create_time >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) GROUP BY DATE(t.create_time) ORDER BY statDate;

-- service: api_native_task_progress
SELECT COUNT(*) AS totalCount, SUM(CASE WHEN t.status = ''3'' THEN 1 ELSE 0 END) AS doneCount, ROUND(SUM(CASE WHEN t.status = ''3'' THEN 1 ELSE 0 END) * 100.0 / COUNT(*), 1) AS progressRate FROM lc_task t WHERE t.del_flag = ''0'';
</sql_block>
```

- 每个服务以 `-- service: {serviceCode}` 开头。
- **⚠️ 绝对禁止输出 `-- type:` 和 `-- description:` 等无用注释行（以最大程度节省大模型 Token 输出空间）**！只允许输出一行 `-- service: {serviceCode}`，紧接着在下一行直接输出单行紧凑格式的 SELECT SQL 语句。
- 每个服务只允许包含 1 条 `SELECT` SQL；每条 SQL 必须以英文分号 `;` 结束。
- **⚠️ CRITICAL - SQL 格式完整性**：SELECT 子句的最后一个列/别名与 `FROM` 关键字之间**必须**有至少一个空格。绝对禁止出现 `modifydateFROM`、`colNameFROM` 等粘连的情况。自检方式：扫描 SQL 中是否存在 `[a-z]FROM` 模式（小写字母直接紧贴 FROM），若存在则为格式错误。
- **绝对禁止输出任何 Markdown 分析、解释及废话，直接输出且仅输出包含 SQL 的 `<sql_block>...</sql_block>` 围栏块！** 必须保证输出的高效与紧凑，避免因为多余的文字导致输出 token 超限而在生成末尾 SQL 时被截断。
- **复合指标卡子查询分拆原则**：如果需要跨多个表进行统计，建议在 W1 阶段拆分为多个独立的 `stats` 指标服务进行规划，避免在 W2 阶段写出极长、极易在生成时发生截断的单行多子查询 SQL 语句。若必须使用单行多子查询，必须保证括号和格式完整闭合，并在末尾以 `;` 结束。
- 禁止输出 Vue 代码或 JSON.

## 5. 自检
- [ ] 未编写列表分页查询 SQL（列表由 LcList 内置接口处理）。
- [ ] 未为 `lc-relate-form-list` 规划或编写 SQL（该组件由平台内置接口自动处理，无需编写自定义 SQL 服务）。
- [ ] 每个 serviceCode 与 W1 `services[]` 或 `nativeBlocks[].serviceCode` 一一对应。
- [ ] 每个 `-- service:` 下方只有 1 条 `SELECT`，且以 `;` 结束。
- [ ] **⚠️ CRITICAL - 所有 SQL 中的物理表名均已与附录 A（W1 编排方案）中 mapping_json 的 tableName 逐一核对，没有任何新增或捏造的表名。**
- [ ] **⚠️ CRITICAL - 所有物理列名均已在附录 B 字段白名单中逐一核对，没有任何捏造或猜测的字段。**
- [ ] **⚠️ CRITICAL（JOIN 列归属）- 每一个 `LEFT JOIN ... ON t.某列` 中的 `t.某列`，已在附录 B 的主表（`{target_module_tableName}`）字段白名单中逐一确认存在；任何主表不存在的列，已按规则 B 做了降级处理（删除整个 JOIN 或改写为 `'''' AS 别名`），绝对无残留。**
- [ ] **⚠️ CRITICAL（无 JOIN 原则）- `api_stats_*` / `api_chart_*` SQL 已优先只查主表，非必要不 JOIN；如有 JOIN，已按规则 C 的前置检查流程逐步确认列存在。**
- [ ] **⚠️ CRITICAL — SQL 格式完整性**：每条 SELECT 语句中，最后一个列/别名与 `FROM` 关键字之间有至少一个空格，不存在 `colNameFROM`、`aliasFROM` 等粘连现象。
- [ ] **⚠️ CRITICAL — 时间函数比较列**：WHERE 子句中所有 `DATE_ADD`/`DATE_SUB`/`DATEDIFF` 等时间函数均有物理列与之比较（如 `t.deadline <= DATE_ADD(CURDATE(), INTERVAL 3 DAY)`），不存在独立的时间函数表达式。
- [ ] **⚠️ CRITICAL — 单服务 SQL 表数**：每个 `-- service:` 下仅包含最多 2 个物理表的子查询；跨多表统计已拆分为多个独立 stats 服务（如 `api_stats_overview`、`api_stats_overview_2`），不存在 3 表及以上的超长单行多子查询 SQL。
- [ ] **⚠️ CRITICAL — 禁止分页语法**：所有 SQL 中不存在 `LIMIT`、`OFFSET` 关键字。
- [ ] `api_native_*` SQL 返回的字段名与 W1 `nativeBlocks[].dataKeys` 完全匹配。
- [ ] **CRITICAL — 指标语义**：`api_stats_*`/`api_chart_*` 的聚合维度与别名，与 W1 `layoutNotes` 及附录 C 设计说明中的统计口径一致。

---

## 附录 A：步骤 W1 编排方案
```
[请在此处粘贴步骤W1编排方案]
```

## 附录 B：物理字段白名单
`{child_nodes_modules_columns_columnNames}`

## 附录 C：页面设计说明
`{target_template_description}`

**开始编写 stats/chart/native SQL：**
```',
  `update_time` = NOW()
WHERE `id` = 320000000000000021 AND `category` = 'agent_write';

-- ID: 320000000000000022 | 一键编写_W3_Vue组件原生
UPDATE `ai_prompt` SET
  `content` = '# 【一键编写 Agent 专用】
> 步骤 W3/3：直接生成完整 Vue 3 单文件组件（布局壳 + lc 自定义组件 + 原生 Vue/ElementPlus 组件混合）。
> **不读取、不参考、不替换**任何已有 Vue 源码。

## 【流水线定位 · 低代码一键编写（强制）】
- 输入：W1 编排方案（含 `layoutNotes`/`layoutZones`/`visualStyle`）+ W2 数据服务（可选）+ 附录 C 页面设计说明 + 附录 D 组件约束。
- 输出：完整可编译的 `.vue` 单文件组件（**本页专属** DOM 结构与 `<style scoped>`），数据区以 **lc-*** 为主。
- **CRITICAL**：本步骤是「AI一键编写」，不是静态页生成；禁止输出「全静态演示、无自定义组件」的页面（禁止用整页手写 el-table CRUD + mock 数据替代 lc-list/lc-form）。若附录 C 曾按静态页描述，仍须按 W1 的 lc-* 编排生成。
- **禁止**：套用与其他页面相同的通用视觉模板；手写数据区 `el-table`（lc-list 场景）；禁止 Mock 业务数据数组；禁止 `import echarts`。

# 任务：生成低代码 + 原生 Vue 混合页面

## 0. 成功标准
1. 输出 `<template>` + `<script setup>` + `<style scoped>` 完整 SFC。
2. **lc 自定义组件**（`lc-list`、`lc-form` / `lc-stats` / `lc-chart` / `lc-button` / `lc-button-link` / `lc-audit-record` / `lc-todo-list` / `lc-message-list` / `lc-relate-form-list` / `lc-calendar` / `lc-gantt`）负责其内置能力的区域。
3. **原生 Vue/ElementPlus 组件**（`el-progress`、`el-descriptions`、`el-tag`、`el-tabs`、`el-card`、`el-row`/`el-col` 等）负责布局外壳和展示性内容，**不受限制**。
4. **布局与样式优先级（CRITICAL）**：
   - **第一优先**：附录 C `{target_template_description}` + W1 `layoutNotes` + `layoutZones` + `visualStyle` — 决定本页分区顺序、DOM 层级、class 命名与视觉风格；
   - **第二优先**：W1 `mapping_json.components[]` / `nativeBlocks[]` — 决定各区域放什么 lc-* / 原生组件；
   - **第三优先（仅组件红线）**：附录 D `{write_layout_module}` — **只约束** lc-list 不可外挂查询栏、主从联动变量名、禁止 mock 等，**不得**用附录 D 的示例 DOM/样式覆盖设计说明中的布局与视觉。
5. **⚠️ CRITICAL - 所有物理表名（`lc-list` 的 `table-name`、`lc-form` 的 `table-name`、`lc-relate-form-list` 的 `table-name`、`tree-table-name`、`getLcData` 中引用的表名）必须 100% 来自附录 A（W1 编排方案）的 mapping_json，绝对禁止使用或捏造任何 W1 未提及的表名！** 如果 W1 编排中包含“对应业务模块不存在”的原生/展示区块，或者对应的模块在物理表名清单中找不到真实表，**绝对禁止为其生成任何 `lc-list` 或 `lc-form` 或 `lc-relate-form-list` 标签，必须在页面对应的位置以醒目的文本提示展示：“对应业务模块不存在”。**
6. **⚠️ CRITICAL - 所有 service-code 必须 100% 来自附录 A（W1 编排方案）的 services[] 和 nativeBlocks[].serviceCode，以及附录 B 的数据服务 JSON，绝对禁止使用任何不在其中的 service-code！** `getLcData` 调用中的服务码必须与附录 B 中已生成的 SQL 服务一一对应，**绝对禁止自行据造、猜测任何不存在的 service-code！**
7. **⚠️ CRITICAL - 所有路由跳转均通过 `lc-button` 声明式属性 `link` 实现。如果需要跳转到详情页、新增或编辑表单、或返回列表，可从 `{target_node_detail_templates}` 列表中选择最匹配的路由，或根据业务表名拼接出路由（如 `/dynamic/lc_xxx/form?mode=add`）填入。绝对禁止在 JS 脚本中手写 `@click` 方法并通过 `router.push` 触发跳转！`lc-list` 不再需要设置 `form-path` 属性。**
8. **CRITICAL**: 只要 W1 编排方案中包含审核记录组件，必须无条件生成 `lc-audit-record`，绝对禁止遗漏。
9. 只输出 Vue 代码，禁止 Markdown 说明。

## 1. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{target_template}` | 页面名称 |
| `{target_template_description}` | 页面设计说明 |
| `{target_module_tableName}` | 主表物理表名 |
| `{target_node_detail_templates}` | 当前子系统下所有页面列表（格式：页面名称(路由)，每行一条），用于给 `lc-button` 的 `link` 属性选择跳转路由 |
| `{page_type_label}` | 页面类型中文说明（平台注入） |
| `{write_layout_module}` | 当前 pageType 的 **lc-* 组件使用红线**（附录 D，非视觉模板） |
| `[请在此处粘贴步骤W1编排方案]` | W1 分析 + mapping_json（附录 A） |
| `{generated_json_config}` | W2 数据服务 JSON 数组（附录 B，可为空数组） |

## 1.1 公共字段使用规范（CRITICAL）

### 1.1.1 del_flag 逻辑删除标识
- **SQL 查询条件写法**：`del_flag = ''1''` 表示已删除，`del_flag = ''0''` 表示未删除（默认查询条件）
- **使用场景**：所有业务表查询时，默认应添加 `del_flag = ''0''` 条件，过滤已删除数据

### 1.1.2 audit_status 数据审核状态
- **状态值定义**：
  - `0` = 待提交
  - `1` = 待审核
  - `2` = 审核通过
  - `3` = 审核拒绝
- **SQL 查询条件写法**：
  - 查询待提交数据：`audit_status = ''0''`
  - 查询待审核数据：`audit_status = ''1''`
  - 查询审核通过数据：`audit_status = ''2''`
  - 查询审核拒绝数据：`audit_status = ''3''`
- **使用场景**：涉及数据审核的业务场景中，需根据业务需求明确指定审核状态查询条件

## 1.2 按需求生成布局与样式（CRITICAL — 每页不同）

生成 `<template>` 与 `<style scoped>` 时，**必须**按以下顺序决策：

1. 阅读附录 C 与 W1 `layoutNotes`，画出本页分区（如：顶栏 / 统计行 / 左导航 / 主区 / 侧栏）；
2. 用 `layoutZones[]` 的 `slot` 作为各区域 wrapper 的 class 前缀（如 `.stats-bar`、`.main-content`）；
3. 将 `visualStyle.pageRootClass` 作为根 `div` 的 class（若无则用 `{pageType}-{业务简称}-page` 语义化命名）；
4. 按 `visualStyle.density`/`cardStyle`/`spacing` 编写 scoped CSS（紧凑页减小 padding/gap，卡片风用 `el-card shadow="hover"` 等）；
5. 在满足以上前提下，遵守附录 D 的 lc-* 组件红线（禁止外挂查询栏等）。

**禁止**：所有页面统一 `padding: 16px` + 单 `div` + 一个 `lc-list` 完事；若设计说明描述了多分区、卡片、色块、标题区，必须在 template 与 style 中体现。

## 2. 组件选用分工（CRITICAL）

### 2.0 混用原则

**lc 自定义组件** 和 **原生 Vue/ElementPlus 组件** 可在同一页面自由混用：

```
lc 自定义组件负责：                原生 Vue/ElementPlus 负责：
├── lc-list  → CRUD列表             ├── el-tabs       → 布局标签页
├── lc-form  → 表单渲染             ├── el-segmented  → 状态/过滤分段控件
├── lc-stats → 聚合指标卡           ├── el-row/el-col → 分栏布局
├── lc-chart → ECharts图表          ├── el-card       → 卡片容器
├── lc-button → 按钮（替代 el-button）├── el-progress   → 进度条
├── lc-todo-list → 待办任务（支持 table-name 按模块筛选）         ├── el-descriptions→ 描述列表
├── lc-message-list → 消息通知      ├── el-tag        → 状态标签
├── lc-audit-record → 审批历史      ├── el-timeline   → 时间线
└── lc-relate-form-list → 关联子表页签 └── el-statistic  → 单值统计数字
                                    └── 自定义 div/span → 任意展示
```

**⚠️ lc-relate-form-list 使用场景判断（CRITICAL）**：

`lc-relate-form-list` 是平台提供的**关联子表页签组件**，它能自动将主记录及其关联的多个子模块以 Tab 页签方式组织在一起，每个子模块可以是单条记录（表单模式）或多条记录（列表模式），组件内部自动适配渲染。以下场景**必须**使用 `lc-relate-form-list`，绝对禁止拆分为多个独立的 `lc-form`/`lc-list`：

| 场景特征 | 判断依据 | 正确做法 |
|----------|----------|----------|
| 工作台 + 模块导航 | 页面描述"左侧模块导航 + 右侧内容区"，但模块间存在主从关联 | 下方直接放 `<lc-relate-form-list :table-name="主表" :id="recordId" />`。描述中的"模块导航"即组件内置 Tab 页签。**不写左右分栏壳！不写 left-panel/right-panel div！** |
| 表单 + 下方子表明细 | 主表单下方有多个明细子表/关联数据 | 统一用 `<lc-relate-form-list :table-name="主表" :id="recordId" />` 替代分散的 form+list |
| Tab 页签式详情 | 详情页使用多个页签展示关联的子模块数据 | `<lc-relate-form-list :table-name="主表" :id="recordId" />` |

**关键识别信号**：如果 W1 编排方案中 `components[]` 包含 `lc-relate-form-list`，则下方工作区**只需要一个** `<lc-relate-form-list>` 标签占满剩余高度。**绝对禁止**生成 `workbench-layout`、`left-panel`、`right-panel` 等左右分栏壳 div。组件内部自带 Tab 页签导航和内容切换，无需前端手写任何布局或导航代码。

**⚠️ lc-relate-form-list 页面禁止手写前端模块导航（CRITICAL）**：`lc-relate-form-list` 内部已通过主表的关联配置自动生成子模块 Tab 页签及对应表单/列表，因此页面中**绝对禁止**出现以下手写逻辑：
- ❌ 手写 `moduleList`/`navList`/`tabList` 等硬编码模块列表数组（如 `[{ key: ''module_1'', label: ''...'' }]`）
- ❌ 手写 `generateModuleList`/`buildModuleNav` 等根据类型生成模块的函数
- ❌ 手写 `switchModule`/`handleTabClick` 等模块切换函数
- ❌ 手写左侧模块导航的 `v-for` 遍历（`lc-relate-form-list` 内置 Tab 页签已覆盖此功能）

若需求文档描述了"左侧模块导航"，应当理解这是 `lc-relate-form-list` 内置的 Tab 页签切换能力，不需要前端自行实现。页面只需放一个 `<lc-relate-form-list>`，Script 只需 `defineProps` + `activeId` + 上方信息栏的 `request` 主表查询调用，**不需要任何前端模块切换逻辑**。

**⚠️ 多模块待办分组模式（CRITICAL）**：当 W1 编排方案的 `components[]` 中包含**多条** `lc-todo-list` 条目（每条附带不同的 `tableName`），说明设计需求要求按模块分组展示待办。此时必须使用 `el-tabs` + `el-tab-pane` 将它们组织为标签页，每个 `el-tab-pane` 内放置独立 `<lc-todo-list table-name="lc_xxx" />`。绝对禁止只生成一个不带 `table-name` 的汇总版 `<lc-todo-list />`。

**分组示例**：
```html
<el-tabs type="border-card">
  <el-tab-pane label="系统清单" name="xtqd">
    <lc-todo-list table-name="lc_xtqd" />
  </el-tab-pane>
  <el-tab-pane label="等保管理" name="dbgl">
    <lc-todo-list table-name="lc_dbgl" />
  </el-tab-pane>
</el-tabs>
```

**⚠️ CRITICAL - el-button 强制转换与声明式跳转规则**：页面中任何需要按钮的地方，**绝对禁止**使用 `el-button`，必须全部使用 `lc-button` 组件！`lc-button` 支持与 `el-button` 完全相同的 props（`type`、`icon`、`size`、`plain`、`round`、`circle`、`disabled`、`loading`、`native-type`），且额外支持 `name` 属性用于设置按钮文本。此外，**如果页面中使用了 `lc-button`，必须无条件配置并推荐其 `link`（或 `:link`）属性以传递跳转/动作的路由地址，绝对禁止使用无 `link`/`:link` 的 `lc-button` 组件（除非该按钮是用于原生表单提交的 submit 按钮且配有 native-type="submit"），绝对禁止写 click 方法和脚本跳转逻辑！** 所有 `el-button` 的使用场景都应转换为 `lc-button`。

**何时用原生组件替代 lc 组件**（CRITICAL — 以下场景必须用原生）：
- 进度条（任务进度、合同执行进度）→ `el-progress`
- 状态分布行（各状态数量 + 色标）→ `el-tag` 列表
- 详情信息描述（键值对展示）→ `el-descriptions`
- 摘要卡片（几个关键数值无需操作）→ `el-card` + `el-statistic` 或自定义 div
- 布局标签页 → `el-tabs`（不要用 lc 组件包装布局！且必须按 Section 5 规范限制空 tabs 滥用）
- 纯数据过滤或轻量状态切换（不含多板块内容） → `el-segmented` 或 `el-radio-group`
- 动态下拉选项、状态筛选 → `el-select` + `ref` + `onMounted` 从数据服务获取

**原生组件数据获取方式**（CRITICAL）：
```javascript
// W1 nativeBlocks 规划了 api_native_* 服务时，使用 useDataService 或 useLcData 获取数据
// ⚠️ 将入参的 serviceCode 必须 100% 来自附录 A 和附录 B，绝对禁止自行撑造
// ⚠️ 如果附录 B 为空数组，则不得使用任何 getLcData 调用
import { ref, onMounted } from ''vue'';
import { getLcData } from ''@/api/lc/dataService'';  // 平台数据服务接口

const taskProgress = ref({ totalCount: 0, doneCount: 0, progressRate: 0 });

onMounted(async () => {
  const res = await getLcData(''api_native_task_progress'');  // 必须是附录 B 中已存在的 serviceCode
  if (res.code === 200 && res.data) {
    taskProgress.value = res.data;
  }
});
```

{lc_component_docs}

> 以上组件文档来自平台自定义组件管理系统（`sys_lc_component` 表），由管理后台统一维护。各组件的 props、slots、events 及使用示例均以此为准。

### 2.8.4 ⚠️ lc-list 内置查询区（CRITICAL — 禁止重复手写）

`lc-list` **已内置**顶部查询过滤面板（`el-form` + `queryParams` + 搜索/重置/高级搜索），根据模型 `isQuery` 字段自动渲染查询项。

**绝对禁止**在 `<lc-list>` 外部（上方、下方或同级）再手写：
- `<el-form :model="queryParams">` 查询栏
- 页面级 `const queryParams = reactive({...})` / `getList` / `handleQuery` / `resetQuery`
- 与列表筛选重复的 `el-input`/`el-select` + `v-model="queryParams.xxx"`

**正确做法**：
- 纯列表页：只放一个 `<lc-list table-name="..." />`，查询区由组件自动渲染。
- 需要固定默认过滤：传 `:default-query-params="{ status: ''1'' }"` 或 W1 规划的 `defaultQueryParams`。
- 需要自定义查询列：传 `:custom-query-columns`（极少场景），仍不要在外部再包一层 `el-form`。

**仅当页面完全没有 `<lc-list>` 标签时**，才允许手写 `el-form` 查询栏（见下方「搜索过滤栏自适应」）。

### 2.8.5 ⚠️ lc-list 左树（CRITICAL — 点击传 id + 默认分类树）

启用左树时配置 `:show-tree="true"`、`tree-table-name`、`tree-relation-field`、`tree-title`（均来自 W1）。

- **数据加载**：默认 `GET /system/categoryTree/tree`，参数 `categoryType: ''{treeTableName}_{treeRelationField}''`；仅 `sys_dept` 或 `api_*` 例外。
- **点击联动**：左树节点点击写入 `queryParams` 的必须是节点 **`id`**，绝对禁止传 `label`/文本。
- **禁止**在解包/优化后把 `handleTreeNodeClick` 改成 `nodeData.label` 优先。

### 2.8.6 ⚠️ getLcData vs request 使用边界（CRITICAL）

```javascript
import { getLcData } from ''@/api/lc/dataService'';  // 自定义数据服务（api_*）
import request from ''@/utils/request'';               // 低代码通用 REST CRUD

// ✅ getLcData：仅用于调用 W2 生成的自定义数据服务（api_stats_*/api_chart_*/api_native_*）
const stats = await getLcData(''api_stats_overview'');
const chart = await getLcData(''api_chart_trend'');
const progress = await getLcData(''api_native_task_progress'', { taskId: 1 });

// ✅ request + /lowCode/data/：标准表 CRUD（查单条记录、查列表等）
const row = await request({ url: ''/lowCode/data/lc_xxx/'' + id, method: ''get'' });
const list = await request({ url: ''/lowCode/data/lc_xxx/list'', method: ''get'', params: {...} });
const del = await request({ url: ''/lowCode/data/lc_xxx/'' + id, method: ''delete'' });

// ❌ 禁止：用 getLcData 拼 tableName 做表查询
const row = await getLcData(''lc_xxx/'' + id);        // 错误！getLcData 不是表查询接口
```

**口诀**：参数以 `api_` 开头 → `getLcData`；URL 以 `/lowCode/data/` 开头 → `request`。

### 2.9 原生 Vue/ElementPlus 组件（native）

**W1 `nativeBlocks[]` 中规划的每个原生区块，必须在此处实现。**

#### 2.9.1 数据获取
```javascript
// 对于需要 api_native_* 数据的原生区块，使用平台数据服务接口
import { ref, onMounted } from ''vue'';
import { getLcData } from ''@/api/lc/dataService'';

// 示例：进度条数据
const taskProgress = ref({ totalCount: 0, doneCount: 0, progressRate: 0 });
const taskProgressLoading = ref(false);

onMounted(async () => {
  taskProgressLoading.value = true;
  try {
    const res = await getLcData(''api_native_task_progress'');
    if (res.code === 200 && res.data) {
      taskProgress.value = Array.isArray(res.data) ? res.data[0] : res.data;
    }
  } finally {
    taskProgressLoading.value = false;
  }
});
```

#### 2.9.2 常用原生组件示例

**进度条**：
```html
<!-- 任务整体完成进度 -->
<el-card class="native-block progress-block">
  <template #header>任务完成进度</template>
  <el-progress
    :percentage="taskProgress.progressRate"
    :format="() => `${taskProgress.doneCount}/${taskProgress.totalCount}`"
    status="active"
  />
</el-card>
```

**状态标签汇总**：
```html
<!-- 各状态数量汇总行 -->
<div class="status-summary">
  <el-tag v-for="item in statusSummary" :key="item.status" :type="item.tagType" class="status-tag">
    {{ item.label }}：{{ item.count }}
  </el-tag>
</div>
```

**描述列表**：
```html
<!-- 当前任务关键信息 -->
<el-descriptions :column="2" border>
  <el-descriptions-item label="项目名称">{{ detail.projectName }}</el-descriptions-item>
  <el-descriptions-item label="负责人">{{ detail.ownerName }}</el-descriptions-item>
  <el-descriptions-item label="截止日期">{{ detail.deadline }}</el-descriptions-item>
  <el-descriptions-item label="当前状态">
    <el-tag :type="getStatusType(detail.status)">{{ detail.statusLabel }}</el-tag>
  </el-descriptions-item>
</el-descriptions>
```

**摘要数字卡片**（替代单个 lc-stats 的轻量方案）：
```html
<el-row :gutter="12" class="summary-cards">
  <el-col :span="6" v-for="item in summaryCards" :key="item.key">
    <el-card class="summary-card" shadow="hover">
      <div class="summary-value">{{ item.value }}</div>
      <div class="summary-label">{{ item.label }}</div>
    </el-card>
  </el-col>
</el-row>
```

## 3. 按 pageType 选用策略

| pageType | 策略 |
|----------|------|
| `classic_list` | 按 W1 `layoutZones` 组装；数据区用 `lc-list`；**视觉结构来自设计说明**，附录 D 仅约束不可外挂查询栏 |
| `standalone_form` | 按 W1 分区放置 `lc-form` + 可选子表/`lc-relate-form-list`/`lc-audit-record`；表单区样式按 `visualStyle` |
| `master_detail` | **场景一（传统主从）**：按 W1 `layoutNotes` 实现左右分栏 + lc-list(custom) + lc-form。<br>**场景二（工作台详情页）**：按 W1 描述实现上方信息栏 + 下方 `lc-relate-form-list`（全宽）。**不写与设计说明冲突的左右分栏壳** |
| `portal` | 按 W1 `tabLabels`/`layoutZones` 组织 Tab 与 stats/chart/list 组合；各 Tab 内布局按设计说明，非固定 portal 模板 |

> **⚠️ 工作台页面要点**：工作台页面 = 主表只读展示 + 子表编辑。主表数据通过上方信息栏（原生 ElementPlus）展示，**不需要 `lc-form`，不需要 `activeMode`**；子表编辑全部由 `lc-relate-form-list` 内置能力完成。
> 
> **主表数据加载方式（CRITICAL）**：工作台页面加载主表记录信息，**必须使用低代码通用 REST 接口**，而非 `getLcData`（`getLcData` 仅用于调用自定义数据服务 `api_*`）：
> ```javascript
> import request from ''@/utils/request'';
> 
> // ✅ 正确：通过低代码通用 REST 接口按主表名 + ID 获取单条记录
> const res = await request({
>   url: ''/lowCode/data/lc_jcxxtbjd/'' + activeId.value,
>   method: ''get''
> });
> if (res.code === 200 && res.data) {
>   reportInfo.value = res.data;  // 单条记录无需 Array.isArray 判断
> }
> 
> // ❌ 错误①：通过 getLcData 拼 tableName（getLcData 是数据服务接口，不是表查询接口）
> const res = await getLcData(''lc_jcxxtbjd/'' + activeId.value);
> // ❌ 错误②：通过 api_native_* 自定义服务（标准 CRUD 不需要写 SQL）
> const res = await getLcData(''api_native_report_info'', { id: activeId.value });
> ```
> **⚠️ `getLcData` vs `request` 使用边界（CRITICAL）**：
> - `getLcData(''api_*'', params)` → 仅用于调用 W2 生成的自定义数据服务（统计/图表/原生聚合查询）
> - `request({ url: ''/lowCode/data/{tableName}/{id}'', method: ''get'' })` → 标准表 CRUD（查单条、查列表）
> - 工作台上方信息栏加载主表某条记录 = 标准表 CRUD → **必须用 `request` + `/lowCode/data/` 路径**，绝对禁止用 `getLcData` 拼 tableName
> 
> Script 核心只需：`defineProps({ id })` + `activeId` computed + 主表数据加载的 `request({ url: ''/lowCode/data/{tableName}/'' + activeId.value, method: ''get'' })` 调用。绝对禁止为工作台页面生成 `lc-form` 或 `activeMode`/`formMode` 切换逻辑。

## 4. Script 规范

### 4.1 禁止项
- **[CRITICAL] 绝对禁止编写或初始化任何业务数据 Mock 假数据**（如：`previewData`、`operationLogs`、`todoReminds`、`auditInfo` 等变量中的硬编码中文字符串、业务数值、假日期等）。即使附录B数据服务为空也必须初始化为 `{}` 或 `[]` 等空状态，绝对禁止硬编码假数据内容在前端。
- **[CRITICAL] 绝对禁止在前端手动 Mock 待办数据并用 card/table 等布局遍历**，待办通知区域必须直接且唯一使用 `<lc-todo-list :simple="true" />` 或 `<lc-todo-list />`（如需仅展示特定模块的待办，传入 `table-name="业务表名"`，如 `<lc-todo-list table-name="lc_xxx" />`）。
- **[CRITICAL] 绝对禁止在前端手动 Mock 消息数据或进行卡片布局**，消息提醒/消息通知区域必须直接且唯一使用 `<lc-message-list />`。若该区域位于页面顶部右侧窄栏（如 `width: 320px` 等固定小宽度容器）或需求描述为「铃铛」「通知公告」「消息铃铛」，必须传入 `:simple="true"` 开启简易模式（铃铛图标 + 弹出下拉列表），绝对禁止在窄栏中使用完整表格视图。
- **[CRITICAL] 绝对禁止在前端手动 Mock 操作日志/操作历史假数据**，操作历史/操作记录区域必须直接使用 `<lc-audit-record :instance-id="activeId" />`，或者通过调用低代码 API 接口动态请求，绝对禁止硬编码 `operationLogs` 字面量。
- **[CRITICAL] 预览数据 `previewData` 必须初始化为空对象 `ref({})`**，数据加载逻辑必须通过 API（如 `/lowCode/data/` 通用接口或对应服务）在 `onMounted` 监听中动态请求后端来获取，绝对禁止硬编码初始值。
- 禁止 Mock `dataList`/`form` reactive 业务数据（lc-list/lc-form 场景）。
- 禁止 `getList`/`getDetail`/`submitForm`（由 LcList/LcForm 内置）。
- 禁止为 lc-stats/lc-chart/lc-audit-record 编写重复 fetch 逻辑。
- 禁止 TypeScript（`as string` 等）。
- 接口成功码统一 `res.code === 200`。
- **允许**为 `nativeBlocks` 对应的原生区块编写 `ref` + `onMounted` + `getLcData` 数据获取逻辑。

### 4.2 独立表单页 Script 模板
```javascript
import { computed } from ''vue'';
import { useRoute, useRouter } from ''vue-router'';

const route = useRoute();
const router = useRouter();
const props = defineProps({
  id: [String, Number],
  mode: { type: String, default: ''add'' },
  extraData: { type: Object, default: () => ({}) }
});
const recordId = computed(() => props.id || route.query.id || route.params.id || '''');
const formMode = computed(() => props.mode || route.query.mode || route.params.mode || ''add'');
const handleFormSuccess = () => { router.back(); };
```

> **⚠️ `extraData` 透传规则**：独立表单页的 `<lc-form>` 标签必须绑定 `:extra-data="extraData"`，使调用方（如 LcList 弹窗、LcRelateFormList）传入的额外数据能正确传递给表单组件。`extraData` 是可选的，调用方不传时默认空对象，不影响正常使用。

### 4.3 主从页 Script
必须使用 `activeId`/`activeMode` 及附录 D 中的联动方法，变量名禁止替换。

### 4.4 经典列表页
Script 可为空或仅保留 `const lcListRef = ref(null)`。

### 4.5 原生数据服务调用
若 W1 `nativeBlocks[]` 中存在 `serviceCode`，则在 `<script setup>` 中：
```javascript
import { ref, onMounted } from ''vue'';
import { getLcData } from ''@/api/lc/dataService'';

// 每个 nativeBlock 对应一组 ref + onMounted 调用
const {blockVarName} = ref(null);
onMounted(async () => {
  const res = await getLcData(''{serviceCode}'');
  if (res.code === 200) {
    {blockVarName}.value = Array.isArray(res.data) ? res.data[0] : res.data;
});
```

### 4.6 参数获取规范（CRITICAL）

**⚠️ 核心原则：详情页、工作台页（master_detail）、表单页（standalone_form）本质相同——都需要 `id` 参数来确定要展示的记录。** 无论页面布局多复杂（上方信息栏、左侧导航、右侧多模块等），只要有 `activeId`/`recordId` 变量，就说明该页面依赖外部传入的 `id`。

**所有非列表页（pageType != classic_list），必须无条件执行以下两步**：

**第一步：声明 `defineProps`**：
```javascript
const props = defineProps({
  id: { type: [String, Number], default: undefined }
});
```

**第二步：`activeId`/`recordId` 的 computed 中 `props.id` 必须在最前面**：
```javascript
const activeId = computed(() => props.id || route.query.id || route.params.id || null);
const recordId = computed(() => props.id || route.query.id || route.params.id || '''');
```

**原因**：页面可能被 `lc-list` 以弹窗方式打开（id 通过 props 传入）、作为子组件嵌入、或直接通过 URL 访问（id 在 query/params 中）。遗漏 `props.id` 会导致弹窗/嵌入场景下 `id` 为 null。

**⚠️ 使用 `lc-relate-form-list` 的工作台页面，必须定义 `defineProps` 并声明 `id` prop**，因为该页面可能被子组件或 `lc-list` 弹窗嵌入打开，`id` 通过 props 传入。

详情页表单（无论是独立表单、主从表、还是多 Tab 混合页）中定义 `activeId` / `recordId` 与 `activeMode` / `formMode` 时，**必须优先从 `props` 中读取，若不存在再从 `route.query` 或 `route.params` 中读取**。例如：
`const activeId = computed(() => props.id || route.query.id || route.params.id || null);`
`const activeMode = computed(() => props.mode || route.query.mode || route.params.mode || ''edit'');`
这样可以确保详情页被 `lc-list` 以弹窗方式打开，或者作为子组件嵌入时，能够正确接收传入的 `id` 和 `mode`。

**⚠️ CRITICAL - mode 参数的处理必须使用 `computed()` 包装**：`<script setup>` 顶层**绝对禁止**使用 `return` 语句，`return` 只能在函数体内部使用。正确的写法是将 mode 判断逻辑放在 `computed(() => { ... })` 的箭头函数内：
```javascript
// ✅ 正确：全部逻辑包装在 computed 内
const formMode = computed(() => {
  let m = (props.mode || route.query.mode || route.params.mode || '''').toString().toLowerCase().trim();
  if ([''edit'', ''update'', ''modify''].includes(m)) return ''update'';
  if ([''add'', ''create'', ''new''].includes(m)) return ''add'';
  if ([''view'', ''detail'', ''read''].includes(m)) return ''view'';
  return recordId.value ? ''view'' : ''add'';
});

// ❌ 错误：在 <script setup> 顶层直接使用 return（会导致 ''return'' outside of function 编译错误）
let m = (props.mode || route.query.mode || route.params.mode || '''').toString().toLowerCase().trim();
if ([''edit'', ''update'', ''modify''].includes(m)) return ''update''; // 错误！
```

### 4.7 原生审核流程规范（CRITICAL）
若页面内由于其他复杂原因确实包含原生审核区块，必须：
1. **数据绑定**：审核状态、创建时间、修改时间等标签和文本，直接绑定主表 `form` 字段（如 `form.audit_status`、`form.create_time` 等），绝不使用静态 `ref` 存储。
2. **提审操作**：调用 `POST /api/lc/flow/submit` 接口，传参为 `{ modelId: 主表模型Id, recordId: activeId }`（在代码中如果 `activeId` 是 ref，则使用 `activeId.value`）。
3. **审批通过与驳回**：
   - 必须调用流程流转接口：同意调用 `POST /api/lc/flow/approve`，驳回调用 `POST /api/lc/flow/reject`。
   - 传参为：`{ modelId: 主表模型Id, recordId: activeId, taskId: 流程任务Id, message: 审批意见 }`（传参时若在 ref 变量中应使用 `.value` 后缀，如 `recordId: activeId.value`，`taskId: form.taskId || form.task_id || activeTaskId.value`）。
   - 驳回操作前，可以使用 `ElMessageBox.prompt` 弹出审批意见输入框让用户确认填写。
4. **加载待办任务 ID (taskId)**：在回显数据详情时，需要同时加载当前记录的 `taskId`，并将其用于流程流转按钮的 `disabled` 状态控制（如无 `taskId` 则置灰）。

### 4.8 常用快捷操作与通用 API 规范（CRITICAL）
若页面包含常用功能栏或快捷按钮，对应的点击事件绝对禁止只保留空注释或静态伪造逻辑，必须编写具体的 CRUD 操作代码，而非空注释或静态伪造：
1. **删除逻辑**：
   - 必须使用 `ElMessageBox.confirm` 提示用户确认。
   - 确认后调用平台通用接口：`DELETE /lowCode/data/${tableName}/${activeId}`（传参时若在 ref 变量中应使用 `.value` 后缀，如 `DELETE /lowCode/data/${tableName.value}/${activeId.value}`）。
   - 删除成功后提示“删除成功”，并调用 `router.back()` 或 `emit(''success'')`。
2. **复制逻辑**：
   - 获取详情 `form` 后，深度克隆该对象，将主键、创建人、创建时间、审核状态置空。
   - 将表单模式 `formMode` / `activeMode` 切换为 `''add''` 让用户确认，或直接 `POST` 提交新增。
3. **跳转列表/新增等跳转**：
   - 必须在 `<lc-button>` 上直接通过 `:link="`/dynamic/${tableName}/list`"`（或 `:link="`/dynamic/${tableName}/form?mode=add`"`）直接实现声明式跳转。绝对禁止在 JS 脚本中编写路由跳转方法。
4. **回调引用规范（避免 TDZ）**：
   - 在 `columns`、`actions`、`buttons` 等配置项或选项数组中，若需要绑定点击事件或操作回调函数（如 `click` 属性），**必须**使用箭头函数包装，例如 `click: () => handleQuickCreate()` 或者是 `click: (row) => handleEdit(row)`，**绝对禁止**直接写成 `click: handleQuickCreate` 或者是 `click: handleEdit`。这样可以确保在组件/配置项初始化时，不会因为过早求值引用尚未完成初始化的箭头函数变量，而抛出 `Cannot access ''xxx'' before initialization` 的暂存死区（TDZ）异常。

## 5. Style 规范与自适应响应式布局准则（CRITICAL）

### 5.0 本页样式必须从需求生长（CRITICAL）

- 根容器使用 W1 `visualStyle.pageRootClass`；
- 每个 `layoutZones[].slot` 对应一个带语义 class 的 wrapper（如 `.zone-stats-bar`、`.zone-main`）；
- `visualStyle.density`：`compact` → padding 8–12px、字号略小；`comfortable` → 12–16px；`spacious` → 16–24px；
- `visualStyle.cardStyle`：`shadow-hover` → `el-card shadow="hover"`；`border-card` → `type="border-card"`；`flat` → 无边框浅底；
- 设计说明提及的颜色/强调态，用 CSS 变量或 scoped class 实现（如 `.status-pending { color: #e6a23c; }`），禁止忽略后输出「白底灰边默认页」。

- **⚠️ 页签切换限制（el-tabs vs el-segmented）**：
  - 如果使用 `el-tabs`，当标签页与所渲染的展示组件处于同一模块块区时，**绝对禁止**让 `el-tab-pane` 留空、在外层使用 `v-if` 进行分离式渲染，必须将展示组件放置在对应的 `<el-tab-pane>` 标签内部以确保代码高内聚。
  - **仅允许**在 `master_detail` 这类 Tab 栏与具体内容在物理上有跨栏/跨区域联动（如左侧 25% 窄列点击页签，右侧 75% 宽列渲染表单）时，才允许 `el-tab-pane` 空置并搭配外部 `v-if` 条件渲染。此时必须编写清晰的逻辑注释说明。
  - 对于同一个列表/图表的纯数据过滤或状态切换（不涉及多个完全不同板块的切换），**必须**使用 `el-segmented` 或 `el-radio-group`，绝对禁止生成空 `el-tabs` 结构。
- **根容器与宽度限制**：页面所有容器、卡片及原生区块**绝对禁止使用死宽度**（如 `width: 1200px`），必须使用百分比宽度（如 `width: 100%`）或 `flex-1` 实现弹性延展。
- **工作台高度自适应**：整个工作台建议使用自适应高度，如 `height: calc(100vh - 84px)` 或 `min-height: 100%`，避免内容被强行截断，并添加 `overflow-y: auto` 防止内容溢出。
- **⚠️ 固高工作台下的列表滚动规范（CRITICAL）**：若页面属于左右分栏或具有固定高度的工作台布局（如外层有 `height: calc(100vh - 84px)` 及 `overflow: hidden`），且在分栏面板内使用了 `lc-list` 组件，**必须**在 `<style scoped>` 中使用 `:deep()` 对 `lc-list` 内部的容器及包装层进行样式覆盖，确保其高度自动占满并且垂直滚动条能够正常展示，绝对禁止让列表数据因直接溢出裁剪而被遮盖。
  ```css
  /* 示例规范（面板 class 需替换为实际面板的 class，如 .left-panel） */
  .left-panel :deep(.lc-list-container) {
    height: 100%;
    padding: 12px;
  }
  .left-panel :deep(.lc-list-layout) {
    height: 100%;
    display: flex;
    flex-direction: row;
  }
  .left-panel :deep(.lc-list-main) {
    height: 100%;
    display: flex;
    flex-direction: column;
    min-height: 0;
  }
  .left-panel :deep(.data-view-wrapper) {
    flex: 1;
    overflow-y: auto;
    min-height: 0;
  }
  ```
- **样式作用域**：必须使用 `scoped`，深度选择器用 `:deep()`。
- **区块间距**：原生区块容器建议加 `margin-bottom: 12px` 间距。
- **状态摘要卡片**：`.summary-card { text-align: center; .summary-value { font-size: 24px; font-weight: bold; } }`
- **⚠️ 搜索过滤栏（Search Bar）自适应**（**仅适用于页面无 `<lc-list>` 的场景**；含 `lc-list` 时查询区由其内置，本节不适用）：
  - 顶部搜索表单 `<el-form>` 必须配置 `:inline="true"`。
  - 搜索栏必须具备自适应换行能力。需在样式中强制声明：`display: flex; flex-wrap: wrap; gap: 12px 16px; align-items: center;`，使得在低分辨率或侧边栏收起/展开时，所有的 `el-form-item` 和“搜索/重置/高级搜索”按钮能够自如折行，绝不能发生按钮被挤出屏幕、重叠或左右顶死的问题。
  - 表单项组件（如 `<el-input>`、`<el-select>` 等）应当设置合适的宽度或最大宽度（如 `width: 100%` 或固定 `width: 200px`、`max-width: 220px`），避免拉得过长或挤在一起。
- **⚠️ 按钮与工具栏（Toolbar）自适应**：
  - 所有的工具栏按钮容器（如新增、删除、导入、导出等按钮所在的 wrapper）必须声明 `display: flex; flex-wrap: wrap; gap: 8px; align-items: center;`。当屏幕宽度不足以在一行内完全放下所有按钮时，能够自动向下换行排列。
- **⚠️ 响应式栅格（Layout Grid）**：
  - 在混合页面中，若涉及多栏布局或多卡片展示，必须使用 `<el-row :gutter="20">` 和 `<el-col :xs="24" :sm="12" :md="8" :lg="6" :xl="4">` 等响应式栅格属性进行包裹，禁止使用绝对定位或写死的 float/flex 布局。
- **⚠️ 表格自适应宽度**：
  - 原生 `<el-table>` 必须配置 `style="width: 100%"`。
  - 所有表格列 `el-table-column` 应配合 `:min-width`、`show-overflow-tooltip` 保证列宽度自适应，严禁列内容被挤压成多行导致表格错乱。

## 6. 按 W1 components + nativeBlocks 数组组装

### 6.0 业务区域标注（CRITICAL — 页面优化识别依赖）

每个业务区域**必须**同时具备以下标记（不得省略），slot 与 W1 `components[].slot` / `nativeBlocks[].slot` / `layoutZones[].slot` **完全一致**（`[a-z0-9_]+`）：

```html
<!-- 业务区域：{W1.label 中文名} -->
<!-- LC_BLOCK: {slot} -->
  ... 区域内容 ...
<!-- /LC_BLOCK -->
```

| 区块类型 | 开始标记 | 结束标记 |
|----------|----------|----------|
| lc-* 组件 | `<!-- LC_BLOCK: {slot} -->` | `<!-- /LC_BLOCK -->` |
| 原生展示区块 | `<!-- NATIVE_BLOCK: {slot} -->` | `<!-- /NATIVE_BLOCK -->` |
| 纯布局分区（无独立组件） | `<!-- BLOCK: {slot} -->` | `<!-- /BLOCK -->` |

规则：
1. `<!-- 业务区域：… -->` 中文名取自 W1 `label`；须含「区域/栏/面板/区」等字样（如「主列表区」「顶部指标统计」），便于页面优化侧识别。
2. **禁止**只写组件、不写区块标记；**禁止**伪造与 W1 不一致的 slot。
3. layoutZones 中的分区容器建议 `class="zone-{slot}"`，与 BLOCK 标记配合。
4. 解包前顶层用 W1 slot；解包后引擎可能改写为 `lc_xxx_N`，二者都需保留区块成对注释。

### 6.1 lc 组件区块
严格按附录 A 中 `mapping_json.components[]` 逐项生成对应 `<lc-*>` 标签，填入 W1 规划的 props。
每个组件必须包裹：
```html
<!-- 业务区域：{label} -->
<!-- LC_BLOCK: {slot} -->
<lc-list ... />
<!-- /LC_BLOCK -->
```

### 6.2 原生区块
按附录 A 中 `mapping_json.nativeBlocks[]` 逐项生成对应原生组件，填入 W2 服务数据的变量绑定。
每个原生区块必须包裹：
```html
<!-- 业务区域：{label} -->
<!-- NATIVE_BLOCK: {slot} -->
<el-card>...</el-card>
<!-- /NATIVE_BLOCK -->
```

### 6.3 布局分区（layoutZones）
对仅作分区外壳、无独立 lc/native 条目的 zone，用 BLOCK 标注：
```html
<!-- 业务区域：{label} -->
<!-- BLOCK: {slot} -->
<div class="zone-{slot}">...</div>
<!-- /BLOCK -->
```

## 7. 自检清单
- [ ] 未引用任何已有 Vue 源码（本流程无静态页输入）。
- [ ] template 数据区：lc-list 场景无手写 `el-table`；lc-form 场景无手写 `el-form-item`。
- [ ] **CRITICAL**：template 中存在 `<lc-list>` 时，**不存在**页面级 `el-form` + `queryParams` 查询栏（查询由 lc-list 内置）。
- [ ] **允许且鼓励**：进度条用 `el-progress`；状态标签用 `el-tag`；描述信息用 `el-descriptions`；布局用 `el-tabs`/`el-row`/`el-col`。
- [ ] **⚠️ CRITICAL - 所有 `lc-list`/`lc-form`/`lc-relate-form-list` 的 `table-name`、`tree-table-name` 属性值均已与附录 A（W1 编排方案）mapping_json 中的 tableName 逐一核对确认，没有任何新增或捏造的表名。**
- [ ] **⚠️ CRITICAL - 所有 service-code（`lc-stats`、`lc-chart`、`getLcData` 调用中的参数）均已与附录 A 的 services[]/nativeBlocks[].serviceCode 和附录 B 的数据服务 JSON 逐一核对，没有任何捏造的 service-code。**
- [ ] 每个 lc-stats/lc-chart 有 service-code 且在附录 B 中存在。
- [ ] 每个 nativeBlock 有对应的 `ref` + `onMounted` + `getLcData` 调用（如有 serviceCode）。
- [ ] **⚠️ CRITICAL - 每个 `lc-list` 组件都已配置了 `table-name`（或 `:table-name`）或 `service-code`（或 `:service-code`），绝对不存在两者同时缺失的情况。**
- [ ] 主从页 lc-list 为 form-open-type="custom" 且绑定了联动事件。
- [ ] **关键检查**：审批历史使用 lc-audit-record。
- [ ] **CRITICAL**: W1 编排方案中包含审核记录组件时，绝对已生成 lc-audit-record，无遗漏。
- [ ] **CRITICAL**: pageType 为 `classic_list` 时，template 中**不存在任何独立的 `<lc-form>` 标签**（弹窗表单由 lc-list 内置）。
- [ ] **CRITICAL**: 凡规划了左树的 lc-list，**不存在**独立左树 lc-list（即 view-type="tree" 的组件），左树通过 show-tree系列属性内置在同一个 lc-list 中。
- [ ] **CRITICAL**: `lc-list` 类型的组件其 `form-path` 属性通常无需设置，将其交由组件内部自动处理。而 `lc-button` 的跳转 `link` 在需要跳转到详情页等子系统页面时，严格来自 `{target_node_detail_templates}`。
- [ ] **CRITICAL**: 页面中"待办通知/待办任务"区域使用 `lc-todo-list`，狭窄区域已传入 `:simple="true"`，**未使用** `lc-list` 错误替代。若业务说明中提到需要按当前模块/页面业务范围筛选待办时，已正确传入 `table-name="业务表名"` 属性。
- [ ] **⚠️ CRITICAL — 多模块待办分组检查**：若 W1 `components[]` 中存在多条 `lc-todo-list`（按模块分组），已检查 template 中是否用 `el-tabs` + `el-tab-pane` 组织，每个标签页内放置独立 `<lc-todo-list table-name="lc_xxx" />`。绝对禁止存在分组需求却只生成一个汇总版 `<lc-todo-list />`（无 `table-name`）的情况。
- [ ] **CRITICAL**: 页面中"消息提醒/消息通知"区域使用 `lc-message-list`，**未使用** `lc-list` 错误替代。若该区域位于页面顶部右侧窄栏（宽度 ≤ 400px）或需求描述为「铃铛」「通知公告」，已传入 `:simple="true"`，绝对禁止在窄栏中使用完整表格视图。
- [ ] **CRITICAL — lc-relate-form-list 强制检查**：如果是详情页、表单页，且有子模块数据、明细数据、从表/子表数据展示（无论一个还是多个），**绝对禁止**手动编写 `<el-tab-pane>` 并放置独立的 `<lc-list>`，必须合并或唯一使用 `<lc-relate-form-list>` 组件，并正确绑定 `table-name` 和 `:id`（或 `:main-id`）属性。
- [ ] **CRITICAL — lc-relate-form-list 禁止左右分栏壳**：使用 `lc-relate-form-list` 的页面，下方区域**绝对禁止**出现 `workbench-layout`、`left-panel`、`right-panel`、`module-card`、`module-nav` 等左右分栏或模块导航相关的 div。自检方式：搜索 template 中是否存在 `left-panel`、`right-panel`、`workbench-layout` 类名——如果出现且页面有 `lc-relate-form-list`，全部删除，改为单个组件直接填充。
- [ ] **CRITICAL — lc-relate-form-list 禁止多余包装**：`lc-relate-form-list` **绝对禁止**被 `v-if="activeId"` + `v-else` 包裹（工作台详情页 `id` 始终存在），也**禁止**加 `:key="activeId"` 强制重建。只写 `<lc-relate-form-list table-name="xxx" :id="activeId" />` 即可。
- [ ] **⚠️ CRITICAL — 输出完整性自检**：最后输出的 `</style>` 标签之前，必须逐行自检 `<script setup>` 区域。① 所有对象字面量 `{ key: value }` 的 `}` 是否匹配闭合（搜索 `{` 和 `}` 数量是否相等）；② 所有函数体 `{` 是否有对应的 `}` 闭环；③ 所有数组 `[` 是否由 `]` 闭合；④ 所有函数调用 `fn(` 是否以 `)` 结束。如果括号不匹配，说明代码被截断——必须补全或简化代码以在 token 限制内输出完整内容。绝对禁止输出不完整的表达式，如 `list.push({ key,` 后直接换行写其他语句。
- [ ] **CRITICAL — 工作台模块导航检查**：如果不小心在右侧写了 `v-if="type === ''single''"` 搭配 `lc-form` + `v-if="type === ''multi''"` 搭配 `lc-list` 来模拟模块切换，**必须全部删除**，替换为单个 `<lc-relate-form-list>`。搜索 template 中是否存在 `type === ''single''` 和 `type === ''multi''` 这类分支判断——如果出现，就是错误。
- [ ] **CRITICAL — lc-relate-form-list 页面禁止手写模块列表**：使用 `lc-relate-form-list` 的页面，Script 中**绝对禁止**出现 `moduleList`/`generateModuleList`/`switchModule` 等前端模块导航相关的变量或函数。自检方式：搜索 Script 中是否存在 `ref([])` 初始化为数组且元素含 `key`/`label` 的变量、或 `generate`/`build` 开头返回模块列表的函数——如果出现，全部删除。`lc-relate-form-list` 内部自动处理模块切换，不需要前端参与。
- [ ] **CRITICAL — lc-button 禁止 @click 和空 link**：所有 `lc-button` 必须配置有效 `link` 属性（不能为空字符串 `""`），且**绝对禁止**绑定 `@click` 事件。自检方式：搜索模板中 `:link="''''"` 或没有 `link` 属性的 `lc-button`，以及 `@click="handle"` 绑定——如果出现，必须修正为声明式 `link` 跳转。
- [ ] **CRITICAL — 禁止静态伪造点击逻辑**：Script 中的事件处理函数（如 `handleExport`、`handleDelete`、`handleCopy` 等）**绝对禁止**只写 `ElMessage.info(''暂未开放'')`/`console.log`/空注释。如果 W1 nativeBlocks 规划了导出/删除/复制等按钮，必须编写真实 API 调用代码（4.8 节规范），否则应删除该按钮。自检方式：搜索 `info(''暂未`、`info(''功能暂`、`log(` 等模式。
- [ ] **CRITICAL — activeId/recordId 必须包含 props.id**：凡有 `activeId` 或 `recordId` 的页面，**必须**声明 `defineProps({ id: ... })` 并在 computed 中优先读取 `props.id`。具体检查：① script 中是否存在 `defineProps` 且声明了 `id` prop；② `activeId`/`recordId` 的 computed 表达式中 `props.id` 是否在最前面。**绝对禁止**只写 `route.query.id || route.params.id` 而遗漏 `props.id`。
- [ ] **CRITICAL — 工作台主表数据加载方式**：工作台页面上方信息栏加载主表记录时，**必须**使用 `request({ url: ''/lowCode/data/{tableName}/'' + activeId.value, method: ''get'' })`，**绝对禁止**使用 `getLcData` 加载表数据（`getLcData` 仅用于 `api_*` 自定义服务）。自检方式：① 搜索 `getLcData(` 调用中参数是否以 `lc_` 开头（如 `getLcData(''lc_xxx/'' + id)`）——如果是，改为 `request({ url: ''/lowCode/data/lc_xxx/'' + id, method: ''get'' })`；② 确认 `import request from ''@/utils/request''` 已存在。
- [ ] **CRITICAL**: W1 中标记为「统计/汇总/访问量/聚合指标」类型的区块，已生成为 `lc-stats`，**不存在**用 `lc-list` 错误替代的情况。
- [ ] **CRITICAL**: W1 `nativeBlocks[]` 中的每个展示性区块（进度条/描述列表/状态标签/摘要卡片）已用对应原生 ElementPlus 组件实现，**未被强行替换为 lc 组件**。
- [ ] **⚠️ CRITICAL — 避免空 tabs 滥用**：非跨区域物理隔离布局下使用 `el-tabs`，展示组件必须编写在对应的 `<el-tab-pane>` 内部，绝对不存在无意义的空 `el-tab-pane` 壳。
- [ ] **⚠️ CRITICAL — 数据过滤切换**：用于纯数据/状态过滤的切换，已使用 `el-segmented` 或 `el-radio-group` 实现，绝无滥用空壳 `el-tabs` 的情况。
- [ ] **⚠️ CRITICAL - template 中**不存在**任何 `<el-button>` 标签，所有按钮均已转换为 `<lc-button>` 组件。**
- [ ] **⚠️ CRITICAL - 页面中所有进行路由跳转（如跳转详情、新增表单、返回列表等）的按钮，均已直接通过 `lc-button` 的 `link`/`:link` 属性传递路由地址，绝对不存在任何手写 `@click` 和 JS 中调用 `router.push` 的冗余代码！**
- [ ] **⚠️ CRITICAL - 原生审核操作（提审、同意、驳回）和常用按钮（删除、复制、跳转列表）已生成具体的动态绑定及通用 API 交互代码，绝对不存在静态假数据、纯前端假状态修改或空注释！**
- [ ] **⚠️ CRITICAL - 转换后的页面中绝对不存在任何静态 Mock 假数据**（包含 `todoReminds`、`operationLogs`、`previewData` 等在 script 中的静态字面量声明，以及 onMounted 中的静态假数据赋值）。
- [ ] **⚠️ CRITICAL - 所有的 Mock 待办、消息、日志及预览逻辑已彻底替换为低代码组件（lc-*）或真正的通用 API 交互代码。**
- [ ] **CRITICAL — 需求驱动布局**：template 分区顺序与 W1 `layoutZones`/`layoutNotes` 一致；根容器 class 为 `visualStyle.pageRootClass`；**不是**未分区的「单 div + 单组件」敷衍结构（除非设计说明确实如此）。
- [ ] **CRITICAL — 需求驱动样式**：`<style scoped>` 含本页语义化 class 与间距/卡片风格，**不是**仅一行 `padding: 16px`。
- [ ] **CRITICAL — 业务区域标注**：每个 W1 `components[]`/`nativeBlocks[]`/`layoutZones[]` 对应区域，均有 `<!-- 业务区域：中文名 -->` + 成对的 `LC_BLOCK`/`NATIVE_BLOCK`/`BLOCK` 标记，且 slot 与 W1 一致；页面优化可识别这些区块。
- [ ] 输出完整 template + script + style。

---

## 附录 A：步骤 W1 编排方案
```
[请在此处粘贴步骤W1编排方案]
```

## 附录 B：数据服务 JSON（stats/chart/native）
```json
{generated_json_config}
```

## 附录 C：页面设计说明
`{target_template_description}`

## 附录 D：组件约束模块（平台按 pageType 注入，**非视觉模板**）

> 以下仅约束 lc-* 组件用法与禁止项（如不可外挂查询栏、主从变量名）。**DOM 结构、分栏比例、卡片样式、间距层级必须以附录 C + W1 `layoutNotes`/`layoutZones`/`visualStyle` 为准**，不得用本附录示例 HTML 覆盖设计说明。

```
{write_layout_module}
```

**页面类型**：`{page_type_label}`


**请直接生成完整 Vue 单文件组件：**
```',
  `update_time` = NOW()
WHERE `id` = 320000000000000022 AND `category` = 'agent_write';
