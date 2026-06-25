-- 一键编写 Agent 提示词（category=agent_write）
-- 生成命令: python3 doc/sql/agent_write/gen_insert_sql.py

-- ID: 320000000000000020 | 一键编写_W1_页面编排
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (320000000000000020, '一键编写_W1_页面编排', 'agent_write', '0', '一键编写流水线专用', '```text
```text
# 【一键编写 Agent 专用】
> 本提示词仅供页面模板设计工作台「AI一键编写」流水线使用。
> 与「编写代码」(prompt 129/115) 提示词相互独立，请勿混用。

## 【流水线定位 · 步骤 W1/3】
- **输入**：页面设计说明 + 物理表结构白名单（**不依赖**已有 Vue 源码）。
- **输出**：页面编排方案（`pageType`、组件树、数据服务规划）。
- **禁止**：输出 any Vue/HTML 代码、SQL 语句。

# 任务：根据页面设计说明规划低代码组件编排方案

## 0. 成功标准
1. 准确判定 `pageType`（四类之一）。
2. 为每个数据区块指定合适的组件类型——既可以是低代码组件（`lc-list` / `lc-form` / `lc-stats` / `lc-chart` / `lc-button-link` / `lc-audit-record` / `lc-todo-list` / `lc-message-list` / `lc-relate-form-list`），也可以是 `native`（原生 Vue + ElementPlus 实现）。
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
| `master_detail` | 同页左右/上下分栏：列表选中 + 右侧/下方表单联动（工作台） |
| `portal` | 多 Tab/多阶段门户：统计 + 图表 + 列表混合 |

## 3. 组件选用规则

### 3.0 组件选型原则（CRITICAL）

**lc 自定义组件**与**原生 Vue/ElementPlus 组件**各司其职，可在同一页面混用：

| 场景 | 推荐方案 |
|------|----------|
| 需要增删改查、分页筛选的行级数据明细 | `lc-list` |
| 独立表单页或主从页右侧表单 | `lc-form` |
| 详情或表单页中展示关联子表数据，以 Tab 页签方式展示，自动适配渲染 | `lc-relate-form-list` |
| 聚合指标数字展示（只看不操作） | `lc-stats` |
| ECharts 图表 | `lc-chart` |
| 当前用户待办流程任务 | `lc-todo-list` |
| 当前用户消息通知 | `lc-message-list` |
| 审批流历史记录 | `lc-audit-record` |
| 进度条、状态标签、描述列表、卡片汇总等**展示性**内容 | `native`（el-progress / el-tag / el-descriptions / 自定义卡片等） |
| 布局外壳（标签页、分栏、折叠面板）| `native`（el-tabs / el-col / el-collapse 等） |
| 需要调用自定义 SQL 并用原生组件展示的动态数据 | `native` + `api_native_*` 数据服务 |

**原则**：lc 组件负责其内置 CRUD/审批/消息能力；原生 Vue/ElementPlus 负责布局外壳和灵活的展示性内容。**两者可在同一页面自由混用**，不要强行将所有区块塞入 lc 组件。

**组件选用硬性规则（CRITICAL）**：
1. **CRITICAL - 待办与消息**：只要设计说明中出现“待办提醒”、“待办任务”、“待办通知”、“消息提醒”、“消息通知”等字眼，即使描述中包含了复杂的自定义展示逻辑，必须统一规划为 `lc-todo-list`（在右侧/窄区域时配置 `simple: true`）或 `lc-message-list`，绝对禁止规划为原生 `native` 区块。
2. **CRITICAL - 操作/审批历史**：只要出现“操作历史”、“审核日志”、“审批日志”、“审批历史”等业务轨迹，必须规划为 `lc-audit-record` 组件，绝对禁止使用原生的 `el-timeline` 规划为 `native` 区块。
3. **CRITICAL - 统计/图表防降级**：指标卡和图表不论当前数据服务 JSON (`generated_json_config`) 是否为空或数据库中是否已经注册对应编码，必须无条件规划为 `lc-stats` 或 `lc-chart` 并指定符合前缀规范的 `serviceCode`。

### 3.1 列表区 → `lc-list`
- 仅主列表或独立全宽明细展示页使用 `lc-list`，配置 `table-name`。
- **⚠️ 关联子表明细规划（CRITICAL）**：如果页面是详情页（`standalone_form` 详情/查看模式）或表单页，且有从表/子表关联数据需要展示，**绝对禁止**将该从表/子表数据明细规划为独立的 `lc-list` 组件，必须按照 3.9 节规划为单个 `lc-relate-form-list` 组件。只有在不属于以关联子表页签形式展示的独立全宽列表，才允许在 components 中使用 `lc-list`。
- 子表如果确实需要独立全宽展示，必须规划 `parentKey`（子表关联主表的外键物理列名，如 `nrfb_id`）。
- 左树过滤：规划 `showTree`、`treeTableName`、`treeRelationField`、`treeTitle`。
  - **CRITICAL**：左树是 `lc-list` 的**内置**功能，不需要独立左树组件。`components[]` 中不得出现 any view-type="tree" 的 `lc-list` 条目，左树和主列表必须合并为一个 `lc-list`。
- 主从页内嵌列表：`formOpenType` 必须为 `custom`。
- 卡片式列表：规划 `viewType: "card"`。
- **formPath**（选填）：通常无需设置此属性，组件会在查看时自动查询并适配该模块关联的自定义详情页。
- **布局模式选择**（CRITICAL）：
  - `layoutMode: "standard"`（默认）：宽敞布局，如独立页面、主内容区、宽栏
  - `layoutMode: "compact"`：狭小区域，如侧边栏、弹窗内嵌、窄分栏、卡片内嵌

**⚠️ CRITICAL — lc-list 与 lc-stats 的判断边界**：
- `lc-list` 适用于**行级可操作的数据明细**（支持增删改查、分页、筛选）。
- 下列情况**禁止**使用 `lc-list`，必须改用 `lc-stats` 或 `native`：
  - 设计说明描述为「统计」「汇总」「聚合」「指标」「排名汇总表」等展示类数据
  - 区块只显示聚合数值（如总数、平均值、比率），无行级操作按钮
  - 区块描述为「访问量统计」「审核统计」「数据概览」等聚合报表
- 判断口诀：**能增删改查 the 行数据 → lc-list；只看不操作 the 聚合数字 → lc-stats 或 native**

### 3.2 表单区 → `lc-form`
- 配置 `table-name`、模式由页面路由 `id`/`mode` 驱动。
- **禁止**逐字段规划输入控件（`LcForm` 按模型元数据自动渲染）。
- **⚠️ CRITICAL：`classic_list` 页面禁止规划任何 `lc-form` 组件**。弹窗增删改表单由 `lc-list` 内置 dialog 承载，无需独立 component 条目。
- **布局模式选择**（CRITICAL）：
  - `layoutMode: "standard"`（默认）：宽敞布局，如独立表单页面
  - `layoutMode: "compact"`：狭窄区域，如弹窗、侧边栏、窄分栏

### 3.3 指标卡 → `lc-stats`
- 必须规划 `serviceCode`（`api_stats_*` 前缀）。
- 规划 `layout`（`simple` 单值 / `grid` 网格）、`title`、`unit`、`cols`、`labelsMap`。
- **触发关键词**：设计说明中出现「统计」「汇总」「指标」「访问量统计」「审核统计」「数据概览」「数量/比率/平均值展示」等，**优先**规划为 `lc-stats`，而非 `lc-list`。

### 3.4 图表 → `lc-chart`
- 必须规划 `serviceCode`（`api_chart_*` 前缀）。
- 规划 `chartType`（`line`/`bar`/`pie`）、`chartTitle`、`labelsMap`。
- **⚠️ CRITICAL - 统计/图表防降级**：指标卡和图表不论当前数据服务 JSON (`generated_json_config`) 是否为空或数据库中是否已经注册对应编码，必须无条件规划为 `lc-stats` 或 `lc-chart` 并指定符合前缀规范的 `serviceCode`。绝对禁止因为没有现成服务而降级为 `native` 区块。

### 3.5 跳转与动作按钮 → `lc-button`（或 `lc-button-link`）
- **规划属性**：`name`（按钮标签文本，如“新增”、“返回列表”、“查看详情”）、`link`（跳转的目标路由地址）、`type`、`icon`。
- **⚠️ 路由推荐红线（CRITICAL）**：如果规划使用 `lc-button`（或 `lc-button-link`），**必须无条件配置其 `link` 属性来推荐对应的跳转/动作路由地址**。绝对禁止规划任何缺失 `link` 的 `lc-button`！
  - 对于子系统内其他页面（如详情页/表单页），应当从 `{target_node_detail_templates}` 列表中选择最匹配的路由填入 `link`。
  - 对于新增表单或返回列表，可根据业务表名直接拼接出路由填入，例如新增表单 `/dynamic/lc_xxx/form?mode=add`（若需携带外键如当前记录ID，可用参数拼接，如 `/dynamic/lc_xxx/form?mode=add&parentKey={id}`），返回列表 `/dynamic/lc_xxx/list`。

### 3.6 审批历史与轨迹 → `lc-audit-record`
- **禁止**用 `lc-list` 替代。
- 绑定字段：`instanceId`（来自主表 `instance_id` 或 `instanceId`）。
- **⚠️ CRITICAL - 操作/审批历史**：只要页面设计说明中提到“操作历史”、“审核日志”、“审批日志”、“审批历史”、“审批轨迹”等以时间线或列表记录审批/操作过程的区块，必须且只能规划为 `lc-audit-record` 组件，绝对禁止使用原生的 `el-timeline` 规划为 `native` 区块。

### 3.8 待办提醒与消息通知 → `lc-todo-list` / `lc-message-list` (CRITICAL)
- **⚠️ CRITICAL - 待办与消息**：只要设计说明中出现“待办提醒”、“待办任务”、“待审核提醒”、“消息提醒”、“消息通知”、“通知公告”、“系统消息”、“待办通知”等需求：
  - 无论其设计描述如何细致（如要求显示数量、带有处理按钮、点击跳转交互等，即使描述中包含了复杂的自定义展示逻辑），必须且只能规划为 `lc-todo-list`（在右侧/窄区域时配置 `simple: true`）或 `lc-message-list`！
  - 如果该待办/消息区位于侧边栏、右侧栏或分栏中的窄区域，必须指定配置 `simple: true`。
  - 绝对禁止将此类通用待办/消息区块规划为原生 `native` 区块！

### 3.9 关联子表列表/详情页签组件 → `lc-relate-form-list`
- 常用于详情页、表单页。自动解析当前表下所有关联字段，以 Tab 页签方式展示，根据关联的数据量自动渲染为 `LcForm`（单条数据）或 `LcList`（多条数据）。
- **⚠️ 选用原则（CRITICAL）**：如果页面是详情页（即 `standalone_form` 的详情/查看模式）或表单页，且页面设计说明或表关系中提及需要展示子表/关联表/从表的数据明细（无论是一个还是多个从表数据，且无论该关联关系是否存放在中间关系表中），**必须唯一规划一个 `lc-relate-form-list` 组件**，该组件的 `tableName` 必须配置为**当前主表的物理表名**（例如 `lc_gzjh`），**绝对禁止**在此页面中规划任何用于展示子表数据的独立 `lc-list` 或 `lc-form` 组件，更绝对禁止手动在模板中编写 `el-tab-pane` 并放置独立的 `lc-list`。
- 必须规划属性：
  - `tableName`：物理主表名（⚠️ CRITICAL: 必须是主表的物理表名，而非从表/子表的表名！）。
  - `id` / `mainId`：关联的主表记录 ID 变量绑定（通常为 `recordId` 或 `activeId`）。
  - `relateFields`（可选）：指定仅展示的相关字段（如仅需显示部分关联子表）。支持以英文逗号分隔的字符串（例如 `"related_jhsx,related_other"`）或数组。若不配置，默认展示主表的所有关联子表。

### 3.7 原生 Vue 展示区块 → `native`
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
| 自定义搜索栏（非 lc-list 内置） | `el-form` + `el-input` | 否 |

**规划 native 区块时必须说明**：
- `nativeComponent`：使用哪种原生组件（如 `el-progress`、`el-descriptions`）
- `serviceCode`：若需动态数据，规划 `api_native_` 前缀的服务码
- `description`：该区块展示什么内容、数据来自哪张表
- `dataKeys`：预期返回的字段名（供 W2 编写 SQL 时参考）

## 4. 布局壳规划（layoutShell）

根据附录 A 描述，在 `layoutShell` 中标注布局模式（供下游 W3 选用布局模块）：
- `classic_single`：单区域列表/表单
- `workbench_2col`：左右分栏（如 25%/75%）
- `workbench_2col_tabs`：左右分栏 + 自定义标签切换
- `portal_tabs`：全页多 Tab 门户
- `form_with_subtable`：表单 + 下方子表明细

同时输出 `layoutNotes`：分栏比例、Tab 名称列表、滚动策略、根容器 class 建议。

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
1. **指标卡服务合并规则**：页面中如果存在多个指标卡组件（`lc-stats`）或需要多维度聚合数字，**绝对禁止**为每个指标卡单独规划一个 `api_stats_*` 服务！必须把所有需要统计的指标数量/总值，合并规划在同一个总览服务 `api_stats_overview` 中，作为该服务的多个返回字段（`valueKeys`）一次性返回，由下游 W2 编写一个多子查询的 SELECT 语句合并查出。这样能够大幅节省下游大模型的输出 token 空间，防止截断报错。
2. **总服务数量上限**：在一个页面中，规划的自定义数据服务总数（`services[]` 数组长度）**最多不能超过 4 个**。绝对禁止无节制地规划大批琐碎的数据服务。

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
- layoutNotes: ...

## 2. 组件编排清单
| 区域/Slot | 组件 | tableName/serviceCode | 关键配置 |
| :--- | :--- | :--- | :--- |

## 3. 子表与外键
| 子表 | 外键列 | 关联主表 |

## 4. 数据服务规划（stats / chart / native）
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
  "layoutNotes": "单栏全宽列表",
  "tabCount": 1,
  "tabLabels": [],
  "components": [
    {
      "slot": "main",
      "component": "lc-list",
      "tableName": "lc_xxx",
      "formPath": "",
      "formOpenType": "dialog",
      "showTree": false,
      "viewType": "table"
    }
  ],
  "nativeBlocks": [
    {
      "slot": "stats_bar",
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

`components[].component` 只允许：`lc-list` | `lc-form` | `lc-stats` | `lc-chart` | `lc-button-link` | `lc-button` | `lc-audit-record` | `lc-todo-list` | `lc-message-list` | `lc-relate-form-list`。

`nativeBlocks[]` 用于描述所有由原生 Vue/ElementPlus 实现的动态展示区块，若无则为空数组 `[]`。

`services[]` 包含 `api_stats_*` / `api_chart_*` / `api_native_*`，每项含：`serviceCode`、`type`（`stats`|`chart`|`native`）、`description`（服务名称，**必须使用中文**，禁止直接复制英文编码）、`valueKeys`/`chartKeys`/`dataKeys`。

## 7. 自检清单
- [ ] 未输出 Vue/HTML/SQL 代码。
- [ ] 未引用附录 C（本流程无静态 Vue 输入）。
- [ ] **⚠️ CRITICAL - 所有 tableName（包括 mapping_json.tableName、components[].tableName、subTables[].tableName、nativeBlocks[].description 中提到的表名）均已在附录 B 的 `{child_nodes_modules_tableNames}` 清单中逐一核对确认，没有任何捏造或猜测的表名。**
- [ ] 列表/表单未规划自定义 SQL 服务。
- [ ] 审批历史使用 `lc-audit-record`，非 `lc-list`。
- [ ] **CRITICAL**：若 pageType 为 `classic_list`，`components[]` 中**不存在任何 `lc-form` 条目**（弹窗表单由 lc-list 内置，无需单独规划）。
- [ ] **CRITICAL**：`components[]` 中不存在 view-type="tree" 的左树独立条目，左树通过 showTree 内置在主列表条目中。
- [ ] **CRITICAL**：`lc-list` 组件的 `formPath` 字段通常留空，将其交由组件内部自动处理。而所有需要跳转或执行新增/编辑等路由动作的按钮，均已规划为 `lc-button` 或 `lc-button-link` 并在规划数据中配置了具体的 `link` 路由地址（包括详情页路由从 `{target_node_detail_templates}` 中选择，新增/列表路由按通用前缀如 `/dynamic/lc_xxx/form?mode=add` 拼接），绝对不存在“有跳转逻辑但只字不提 `link` 规划”的情况。
- [ ] **CRITICAL**：设计说明中描述为「统计/汇总/聚合/访问量统计/指标概览」等展示类区块，已规划为 `lc-stats` 或 `native`，**不存在**用 `lc-list` 错误替代的情况。
- [ ] **CRITICAL**：进度条、状态标签汇总、描述列表、摘要卡片等**展示性**区块，已规划为 `nativeBlocks[]`，不强行塞入 lc 组件。
- [ ] 布局外壳（el-tabs、el-row/el-col 分栏）无需规划为 component 或 nativeBlock，由 W3 按 layoutShell 自动处理。
- [ ] **⚠️ CRITICAL — 外键列归属**：`services[]` / `subTables[].parentKey` / `nativeBlocks[]` 中规划的所有关联列，已在附录 B 对应表的字段白名单中逐一确认存在；不存在的列已按照 5.1 节降级处理（改为 `'''' AS 别名` 或删除该 JOIN 规划），绝对无「主表不存在的列当 ON 条件」的情况。
- [ ] **CRITICAL**：如果是详情页、表单页，且需要展示关联的从表/子表数据（无论是一个还是多个子表），必须规划使用 `lc-relate-form-list`，绝对禁止直接规划 `lc-list` 并在页签中手写。同时已配置了 `tableName` 与 `id`/`mainId` 的变量绑定。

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
```
```', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = '一键编写_W1_页面编排',
  `category` = 'agent_write',
  `description` = '一键编写流水线专用',
  `content` = '```text
```text
# 【一键编写 Agent 专用】
> 本提示词仅供页面模板设计工作台「AI一键编写」流水线使用。
> 与「编写代码」(prompt 129/115) 提示词相互独立，请勿混用。

## 【流水线定位 · 步骤 W1/3】
- **输入**：页面设计说明 + 物理表结构白名单（**不依赖**已有 Vue 源码）。
- **输出**：页面编排方案（`pageType`、组件树、数据服务规划）。
- **禁止**：输出 any Vue/HTML 代码、SQL 语句。

# 任务：根据页面设计说明规划低代码组件编排方案

## 0. 成功标准
1. 准确判定 `pageType`（四类之一）。
2. 为每个数据区块指定合适的组件类型——既可以是低代码组件（`lc-list` / `lc-form` / `lc-stats` / `lc-chart` / `lc-button-link` / `lc-audit-record` / `lc-todo-list` / `lc-message-list` / `lc-relate-form-list`），也可以是 `native`（原生 Vue + ElementPlus 实现）。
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
| `master_detail` | 同页左右/上下分栏：列表选中 + 右侧/下方表单联动（工作台） |
| `portal` | 多 Tab/多阶段门户：统计 + 图表 + 列表混合 |

## 3. 组件选用规则

### 3.0 组件选型原则（CRITICAL）

**lc 自定义组件**与**原生 Vue/ElementPlus 组件**各司其职，可在同一页面混用：

| 场景 | 推荐方案 |
|------|----------|
| 需要增删改查、分页筛选的行级数据明细 | `lc-list` |
| 独立表单页或主从页右侧表单 | `lc-form` |
| 详情或表单页中展示关联子表数据，以 Tab 页签方式展示，自动适配渲染 | `lc-relate-form-list` |
| 聚合指标数字展示（只看不操作） | `lc-stats` |
| ECharts 图表 | `lc-chart` |
| 当前用户待办流程任务 | `lc-todo-list` |
| 当前用户消息通知 | `lc-message-list` |
| 审批流历史记录 | `lc-audit-record` |
| 进度条、状态标签、描述列表、卡片汇总等**展示性**内容 | `native`（el-progress / el-tag / el-descriptions / 自定义卡片等） |
| 布局外壳（标签页、分栏、折叠面板）| `native`（el-tabs / el-col / el-collapse 等） |
| 需要调用自定义 SQL 并用原生组件展示的动态数据 | `native` + `api_native_*` 数据服务 |

**原则**：lc 组件负责其内置 CRUD/审批/消息能力；原生 Vue/ElementPlus 负责布局外壳和灵活的展示性内容。**两者可在同一页面自由混用**，不要强行将所有区块塞入 lc 组件。

**组件选用硬性规则（CRITICAL）**：
1. **CRITICAL - 待办与消息**：只要设计说明中出现“待办提醒”、“待办任务”、“待办通知”、“消息提醒”、“消息通知”等字眼，即使描述中包含了复杂的自定义展示逻辑，必须统一规划为 `lc-todo-list`（在右侧/窄区域时配置 `simple: true`）或 `lc-message-list`，绝对禁止规划为原生 `native` 区块。
2. **CRITICAL - 操作/审批历史**：只要出现“操作历史”、“审核日志”、“审批日志”、“审批历史”等业务轨迹，必须规划为 `lc-audit-record` 组件，绝对禁止使用原生的 `el-timeline` 规划为 `native` 区块。
3. **CRITICAL - 统计/图表防降级**：指标卡和图表不论当前数据服务 JSON (`generated_json_config`) 是否为空或数据库中是否已经注册对应编码，必须无条件规划为 `lc-stats` 或 `lc-chart` 并指定符合前缀规范的 `serviceCode`。

### 3.1 列表区 → `lc-list`
- 仅主列表或独立全宽明细展示页使用 `lc-list`，配置 `table-name`。
- **⚠️ 关联子表明细规划（CRITICAL）**：如果页面是详情页（`standalone_form` 详情/查看模式）或表单页，且有从表/子表关联数据需要展示，**绝对禁止**将该从表/子表数据明细规划为独立的 `lc-list` 组件，必须按照 3.9 节规划为单个 `lc-relate-form-list` 组件。只有在不属于以关联子表页签形式展示的独立全宽列表，才允许在 components 中使用 `lc-list`。
- 子表如果确实需要独立全宽展示，必须规划 `parentKey`（子表关联主表的外键物理列名，如 `nrfb_id`）。
- 左树过滤：规划 `showTree`、`treeTableName`、`treeRelationField`、`treeTitle`。
  - **CRITICAL**：左树是 `lc-list` 的**内置**功能，不需要独立左树组件。`components[]` 中不得出现 any view-type="tree" 的 `lc-list` 条目，左树和主列表必须合并为一个 `lc-list`。
- 主从页内嵌列表：`formOpenType` 必须为 `custom`。
- 卡片式列表：规划 `viewType: "card"`。
- **formPath**（选填）：通常无需设置此属性，组件会在查看时自动查询并适配该模块关联的自定义详情页。
- **布局模式选择**（CRITICAL）：
  - `layoutMode: "standard"`（默认）：宽敞布局，如独立页面、主内容区、宽栏
  - `layoutMode: "compact"`：狭小区域，如侧边栏、弹窗内嵌、窄分栏、卡片内嵌

**⚠️ CRITICAL — lc-list 与 lc-stats 的判断边界**：
- `lc-list` 适用于**行级可操作的数据明细**（支持增删改查、分页、筛选）。
- 下列情况**禁止**使用 `lc-list`，必须改用 `lc-stats` 或 `native`：
  - 设计说明描述为「统计」「汇总」「聚合」「指标」「排名汇总表」等展示类数据
  - 区块只显示聚合数值（如总数、平均值、比率），无行级操作按钮
  - 区块描述为「访问量统计」「审核统计」「数据概览」等聚合报表
- 判断口诀：**能增删改查 the 行数据 → lc-list；只看不操作 the 聚合数字 → lc-stats 或 native**

### 3.2 表单区 → `lc-form`
- 配置 `table-name`、模式由页面路由 `id`/`mode` 驱动。
- **禁止**逐字段规划输入控件（`LcForm` 按模型元数据自动渲染）。
- **⚠️ CRITICAL：`classic_list` 页面禁止规划任何 `lc-form` 组件**。弹窗增删改表单由 `lc-list` 内置 dialog 承载，无需独立 component 条目。
- **布局模式选择**（CRITICAL）：
  - `layoutMode: "standard"`（默认）：宽敞布局，如独立表单页面
  - `layoutMode: "compact"`：狭窄区域，如弹窗、侧边栏、窄分栏

### 3.3 指标卡 → `lc-stats`
- 必须规划 `serviceCode`（`api_stats_*` 前缀）。
- 规划 `layout`（`simple` 单值 / `grid` 网格）、`title`、`unit`、`cols`、`labelsMap`。
- **触发关键词**：设计说明中出现「统计」「汇总」「指标」「访问量统计」「审核统计」「数据概览」「数量/比率/平均值展示」等，**优先**规划为 `lc-stats`，而非 `lc-list`。

### 3.4 图表 → `lc-chart`
- 必须规划 `serviceCode`（`api_chart_*` 前缀）。
- 规划 `chartType`（`line`/`bar`/`pie`）、`chartTitle`、`labelsMap`。
- **⚠️ CRITICAL - 统计/图表防降级**：指标卡和图表不论当前数据服务 JSON (`generated_json_config`) 是否为空或数据库中是否已经注册对应编码，必须无条件规划为 `lc-stats` 或 `lc-chart` 并指定符合前缀规范的 `serviceCode`。绝对禁止因为没有现成服务而降级为 `native` 区块。

### 3.5 跳转与动作按钮 → `lc-button`（或 `lc-button-link`）
- **规划属性**：`name`（按钮标签文本，如“新增”、“返回列表”、“查看详情”）、`link`（跳转的目标路由地址）、`type`、`icon`。
- **⚠️ 路由推荐红线（CRITICAL）**：如果规划使用 `lc-button`（或 `lc-button-link`），**必须无条件配置其 `link` 属性来推荐对应的跳转/动作路由地址**。绝对禁止规划任何缺失 `link` 的 `lc-button`！
  - 对于子系统内其他页面（如详情页/表单页），应当从 `{target_node_detail_templates}` 列表中选择最匹配的路由填入 `link`。
  - 对于新增表单或返回列表，可根据业务表名直接拼接出路由填入，例如新增表单 `/dynamic/lc_xxx/form?mode=add`（若需携带外键如当前记录ID，可用参数拼接，如 `/dynamic/lc_xxx/form?mode=add&parentKey={id}`），返回列表 `/dynamic/lc_xxx/list`。

### 3.6 审批历史与轨迹 → `lc-audit-record`
- **禁止**用 `lc-list` 替代。
- 绑定字段：`instanceId`（来自主表 `instance_id` 或 `instanceId`）。
- **⚠️ CRITICAL - 操作/审批历史**：只要页面设计说明中提到“操作历史”、“审核日志”、“审批日志”、“审批历史”、“审批轨迹”等以时间线或列表记录审批/操作过程的区块，必须且只能规划为 `lc-audit-record` 组件，绝对禁止使用原生的 `el-timeline` 规划为 `native` 区块。

### 3.8 待办提醒与消息通知 → `lc-todo-list` / `lc-message-list` (CRITICAL)
- **⚠️ CRITICAL - 待办与消息**：只要设计说明中出现“待办提醒”、“待办任务”、“待审核提醒”、“消息提醒”、“消息通知”、“通知公告”、“系统消息”、“待办通知”等需求：
  - 无论其设计描述如何细致（如要求显示数量、带有处理按钮、点击跳转交互等，即使描述中包含了复杂的自定义展示逻辑），必须且只能规划为 `lc-todo-list`（在右侧/窄区域时配置 `simple: true`）或 `lc-message-list`！
  - 如果该待办/消息区位于侧边栏、右侧栏或分栏中的窄区域，必须指定配置 `simple: true`。
  - 绝对禁止将此类通用待办/消息区块规划为原生 `native` 区块！

### 3.9 关联子表列表/详情页签组件 → `lc-relate-form-list`
- 常用于详情页、表单页。自动解析当前表下所有关联字段，以 Tab 页签方式展示，根据关联的数据量自动渲染为 `LcForm`（单条数据）或 `LcList`（多条数据）。
- **⚠️ 选用原则（CRITICAL）**：如果页面是详情页（即 `standalone_form` 的详情/查看模式）或表单页，且页面设计说明或表关系中提及需要展示子表/关联表/从表的数据明细（无论是一个还是多个从表数据，且无论该关联关系是否存放在中间关系表中），**必须唯一规划一个 `lc-relate-form-list` 组件**，该组件的 `tableName` 必须配置为**当前主表的物理表名**（例如 `lc_gzjh`），**绝对禁止**在此页面中规划任何用于展示子表数据的独立 `lc-list` 或 `lc-form` 组件，更绝对禁止手动在模板中编写 `el-tab-pane` 并放置独立的 `lc-list`。
- 必须规划属性：
  - `tableName`：物理主表名（⚠️ CRITICAL: 必须是主表的物理表名，而非从表/子表的表名！）。
  - `id` / `mainId`：关联的主表记录 ID 变量绑定（通常为 `recordId` 或 `activeId`）。
  - `relateFields`（可选）：指定仅展示的相关字段（如仅需显示部分关联子表）。支持以英文逗号分隔的字符串（例如 `"related_jhsx,related_other"`）或数组。若不配置，默认展示主表的所有关联子表。

### 3.7 原生 Vue 展示区块 → `native`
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
| 自定义搜索栏（非 lc-list 内置） | `el-form` + `el-input` | 否 |

**规划 native 区块时必须说明**：
- `nativeComponent`：使用哪种原生组件（如 `el-progress`、`el-descriptions`）
- `serviceCode`：若需动态数据，规划 `api_native_` 前缀的服务码
- `description`：该区块展示什么内容、数据来自哪张表
- `dataKeys`：预期返回的字段名（供 W2 编写 SQL 时参考）

## 4. 布局壳规划（layoutShell）

根据附录 A 描述，在 `layoutShell` 中标注布局模式（供下游 W3 选用布局模块）：
- `classic_single`：单区域列表/表单
- `workbench_2col`：左右分栏（如 25%/75%）
- `workbench_2col_tabs`：左右分栏 + 自定义标签切换
- `portal_tabs`：全页多 Tab 门户
- `form_with_subtable`：表单 + 下方子表明细

同时输出 `layoutNotes`：分栏比例、Tab 名称列表、滚动策略、根容器 class 建议。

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
1. **指标卡服务合并规则**：页面中如果存在多个指标卡组件（`lc-stats`）或需要多维度聚合数字，**绝对禁止**为每个指标卡单独规划一个 `api_stats_*` 服务！必须把所有需要统计的指标数量/总值，合并规划在同一个总览服务 `api_stats_overview` 中，作为该服务的多个返回字段（`valueKeys`）一次性返回，由下游 W2 编写一个多子查询的 SELECT 语句合并查出。这样能够大幅节省下游大模型的输出 token 空间，防止截断报错。
2. **总服务数量上限**：在一个页面中，规划的自定义数据服务总数（`services[]` 数组长度）**最多不能超过 4 个**。绝对禁止无节制地规划大批琐碎的数据服务。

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
- layoutNotes: ...

## 2. 组件编排清单
| 区域/Slot | 组件 | tableName/serviceCode | 关键配置 |
| :--- | :--- | :--- | :--- |

## 3. 子表与外键
| 子表 | 外键列 | 关联主表 |

## 4. 数据服务规划（stats / chart / native）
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
  "layoutNotes": "单栏全宽列表",
  "tabCount": 1,
  "tabLabels": [],
  "components": [
    {
      "slot": "main",
      "component": "lc-list",
      "tableName": "lc_xxx",
      "formPath": "",
      "formOpenType": "dialog",
      "showTree": false,
      "viewType": "table"
    }
  ],
  "nativeBlocks": [
    {
      "slot": "stats_bar",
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

`components[].component` 只允许：`lc-list` | `lc-form` | `lc-stats` | `lc-chart` | `lc-button-link` | `lc-button` | `lc-audit-record` | `lc-todo-list` | `lc-message-list` | `lc-relate-form-list`。

`nativeBlocks[]` 用于描述所有由原生 Vue/ElementPlus 实现的动态展示区块，若无则为空数组 `[]`。

`services[]` 包含 `api_stats_*` / `api_chart_*` / `api_native_*`，每项含：`serviceCode`、`type`（`stats`|`chart`|`native`）、`description`（服务名称，**必须使用中文**，禁止直接复制英文编码）、`valueKeys`/`chartKeys`/`dataKeys`。

## 7. 自检清单
- [ ] 未输出 Vue/HTML/SQL 代码。
- [ ] 未引用附录 C（本流程无静态 Vue 输入）。
- [ ] **⚠️ CRITICAL - 所有 tableName（包括 mapping_json.tableName、components[].tableName、subTables[].tableName、nativeBlocks[].description 中提到的表名）均已在附录 B 的 `{child_nodes_modules_tableNames}` 清单中逐一核对确认，没有任何捏造或猜测的表名。**
- [ ] 列表/表单未规划自定义 SQL 服务。
- [ ] 审批历史使用 `lc-audit-record`，非 `lc-list`。
- [ ] **CRITICAL**：若 pageType 为 `classic_list`，`components[]` 中**不存在任何 `lc-form` 条目**（弹窗表单由 lc-list 内置，无需单独规划）。
- [ ] **CRITICAL**：`components[]` 中不存在 view-type="tree" 的左树独立条目，左树通过 showTree 内置在主列表条目中。
- [ ] **CRITICAL**：`lc-list` 组件的 `formPath` 字段通常留空，将其交由组件内部自动处理。而所有需要跳转或执行新增/编辑等路由动作的按钮，均已规划为 `lc-button` 或 `lc-button-link` 并在规划数据中配置了具体的 `link` 路由地址（包括详情页路由从 `{target_node_detail_templates}` 中选择，新增/列表路由按通用前缀如 `/dynamic/lc_xxx/form?mode=add` 拼接），绝对不存在“有跳转逻辑但只字不提 `link` 规划”的情况。
- [ ] **CRITICAL**：设计说明中描述为「统计/汇总/聚合/访问量统计/指标概览」等展示类区块，已规划为 `lc-stats` 或 `native`，**不存在**用 `lc-list` 错误替代的情况。
- [ ] **CRITICAL**：进度条、状态标签汇总、描述列表、摘要卡片等**展示性**区块，已规划为 `nativeBlocks[]`，不强行塞入 lc 组件。
- [ ] 布局外壳（el-tabs、el-row/el-col 分栏）无需规划为 component 或 nativeBlock，由 W3 按 layoutShell 自动处理。
- [ ] **⚠️ CRITICAL — 外键列归属**：`services[]` / `subTables[].parentKey` / `nativeBlocks[]` 中规划的所有关联列，已在附录 B 对应表的字段白名单中逐一确认存在；不存在的列已按照 5.1 节降级处理（改为 `'''' AS 别名` 或删除该 JOIN 规划），绝对无「主表不存在的列当 ON 条件」的情况。
- [ ] **CRITICAL**：如果是详情页、表单页，且需要展示关联的从表/子表数据（无论是一个还是多个子表），必须规划使用 `lc-relate-form-list`，绝对禁止直接规划 `lc-list` 并在页签中手写。同时已配置了 `tableName` 与 `id`/`mainId` 的变量绑定。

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
```
```';

-- ID: 320000000000000021 | 一键编写_W2_统计图表SQL
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (320000000000000021, '一键编写_W2_统计图表SQL', 'agent_write', '0', '一键编写流水线专用', '```text
```text
# 【一键编写 Agent 专用】
> 步骤 W2/3：为 `api_stats_*` / `api_chart_*` / `api_native_*` 编写 SQL（**不编写列表查询 SQL**）。

## 【流水线定位】
- 输入：步骤 W1 编排方案（附录 A）。
- 输出：`<sql_block>` 围栏内的 SQL 清单。
- **跳过条件**：若 W1 的 `services[]` 为空且 `nativeBlocks[]` 无需数据服务，平台不调用本步骤。

# 任务：为统计指标、图表及原生展示区块编写 MySQL 查询

## 0. 成功标准
- 为 W1 规划的全部服务编写 SQL：包括 `api_stats_*`、`api_chart_*`、`api_native_*`。
- **⚠️ CRITICAL - 所有 SQL 中引用的物理表名必须 100% 来自附录 A（W1 编排方案）中已确认的 tableName，绝对禁止在 SQL 中使用任何 W1 未提及的表名！** 如果需要多表关联，只能使用 W1 mapping_json 中 components[]、subTables[]、nativeBlocks[] 里已出现的表名。
- **⚠️ CRITICAL - 所有物理列名必须 100% 来自附录 B 的字段白名单，禁止捏造任何字段！**
- **⚠️ CRITICAL - JOIN ON 条件中，主表别名（通常为 `t`）引用的每一列，必须在附录 B 中确认属于该主表，绝对禁止使用该表不存在的列做关联条件！**（详见第 3.4 节）
- 图表/指标/原生区块输出别名使用小驼峰（camelCase）。
- 每个 `api_native_*` SQL 的返回字段需与 W1 `nativeBlocks[].dataKeys` 对应。

## 1. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{target_template}` | 页面名称 |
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

### 3.1 高危操作禁止
生成的 SQL **只允许 SELECT 查询语句**，严禁出现任何数据修改或结构变更操作。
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

### 3.2 多表查询
- 仅允许 `LEFT JOIN`。
- SELECT/WHERE/ON/GROUP BY/ORDER BY 中的列必须带表别名前缀（如 `t.col_name`、`d.dept_name`）。

### 3.3 统计类 SQL 规范与子查询闭合红线（CRITICAL）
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

### 3.4 ⚠️ CRITICAL — JOIN 列归属强制校验（防止物理列校验失败）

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
- [ ] `api_native_*` SQL 返回的字段名与 W1 `nativeBlocks[].dataKeys` 完全匹配。

---

## 附录 A：步骤 W1 编排方案
```
[请在此处粘贴步骤W1编排方案]
```

## 附录 B：物理字段白名单
`{child_nodes_modules_columns_columnNames}`

**开始编写 stats/chart/native SQL：**
```
```', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = '一键编写_W2_统计图表SQL',
  `category` = 'agent_write',
  `description` = '一键编写流水线专用',
  `content` = '```text
```text
# 【一键编写 Agent 专用】
> 步骤 W2/3：为 `api_stats_*` / `api_chart_*` / `api_native_*` 编写 SQL（**不编写列表查询 SQL**）。

## 【流水线定位】
- 输入：步骤 W1 编排方案（附录 A）。
- 输出：`<sql_block>` 围栏内的 SQL 清单。
- **跳过条件**：若 W1 的 `services[]` 为空且 `nativeBlocks[]` 无需数据服务，平台不调用本步骤。

# 任务：为统计指标、图表及原生展示区块编写 MySQL 查询

## 0. 成功标准
- 为 W1 规划的全部服务编写 SQL：包括 `api_stats_*`、`api_chart_*`、`api_native_*`。
- **⚠️ CRITICAL - 所有 SQL 中引用的物理表名必须 100% 来自附录 A（W1 编排方案）中已确认的 tableName，绝对禁止在 SQL 中使用任何 W1 未提及的表名！** 如果需要多表关联，只能使用 W1 mapping_json 中 components[]、subTables[]、nativeBlocks[] 里已出现的表名。
- **⚠️ CRITICAL - 所有物理列名必须 100% 来自附录 B 的字段白名单，禁止捏造任何字段！**
- **⚠️ CRITICAL - JOIN ON 条件中，主表别名（通常为 `t`）引用的每一列，必须在附录 B 中确认属于该主表，绝对禁止使用该表不存在的列做关联条件！**（详见第 3.4 节）
- 图表/指标/原生区块输出别名使用小驼峰（camelCase）。
- 每个 `api_native_*` SQL 的返回字段需与 W1 `nativeBlocks[].dataKeys` 对应。

## 1. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{target_template}` | 页面名称 |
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

### 3.1 高危操作禁止
生成的 SQL **只允许 SELECT 查询语句**，严禁出现任何数据修改或结构变更操作。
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

### 3.2 多表查询
- 仅允许 `LEFT JOIN`。
- SELECT/WHERE/ON/GROUP BY/ORDER BY 中的列必须带表别名前缀（如 `t.col_name`、`d.dept_name`）。

### 3.3 统计类 SQL 规范与子查询闭合红线（CRITICAL）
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

### 3.4 ⚠️ CRITICAL — JOIN 列归属强制校验（防止物理列校验失败）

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
- [ ] `api_native_*` SQL 返回的字段名与 W1 `nativeBlocks[].dataKeys` 完全匹配。

---

## 附录 A：步骤 W1 编排方案
```
[请在此处粘贴步骤W1编排方案]
```

## 附录 B：物理字段白名单
`{child_nodes_modules_columns_columnNames}`

**开始编写 stats/chart/native SQL：**
```
```';

-- ID: 320000000000000022 | 一键编写_W3_Vue组件原生
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (320000000000000022, '一键编写_W3_Vue组件原生', 'agent_write', '0', '一键编写流水线专用', '```text
# 【一键编写 Agent 专用】
> 步骤 W3/3：直接生成完整 Vue 3 单文件组件（布局壳 + lc 自定义组件 + 原生 Vue/ElementPlus 组件混合）。
> **不读取、不参考、不替换**任何已有 Vue 源码。

## 【流水线定位】
- 输入：W1 编排方案 + W2 数据服务（可选）+ 布局模块（附录 D）。
- 输出：完整可编译的 `.vue` 单文件组件。
- **禁止**：手写数据区 `el-table`（lc-list 场景）；禁止 Mock 业务数据数组；禁止 `import echarts`。

# 任务：生成低代码 + 原生 Vue 混合页面

## 0. 成功标准
1. 输出 `<template>` + `<script setup>` + `<style scoped>` 完整 SFC。
2. **lc 自定义组件**（`lc-list`、`lc-form` / `lc-stats` / `lc-chart` / `lc-button-link` / `lc-audit-record` / `lc-todo-list` / `lc-message-list` / `lc-relate-form-list`）负责其内置能力的区域。
3. **原生 Vue/ElementPlus 组件**（`el-progress`、`el-descriptions`、`el-tag`、`el-tabs`、`el-card`、`el-row`/`el-col` 等）负责布局外壳和展示性内容，**不受限制**。
4. 布局外壳（分栏、Tab、间距）按附录 D 布局模块 + W1 `layoutNotes` 实现，优先使用原生 ElementPlus 布局组件。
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
| `{write_layout_module}` | 当前 pageType 对应的布局模块（附录 D） |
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
├── lc-todo-list → 待办任务         ├── el-descriptions→ 描述列表
├── lc-message-list → 消息通知      ├── el-tag        → 状态标签
├── lc-audit-record → 审批历史      ├── el-timeline   → 时间线
└── lc-relate-form-list → 关联子表页签 └── el-statistic  → 单值统计数字
                                    └── 自定义 div/span → 任意展示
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

### 2.1 lc-list
| 属性 | 说明 |
|------|------|
| `table-name` | 物理表名（主列表/子表） |
| `service-code` | 仅自定义 SQL 列表时使用（一般留空） |
| `form-path` | **无需填写**：通常无需设置此属性，组件会自动根据对应模块获取关联的自定义详情页。 |
| `form-open-type` | 默认使用 `dialog`。仅当该列表需要联动当前页面的其他表单（如左侧列表点击，右侧 lc-form 回显/编辑）时，才配置为 `custom`；如果页面上没有承载该列表联动编辑的 `lc-form`，则**必须**使用 `dialog`（以启用内置弹窗表单编辑/查看）。 |
| `show-tree` / `tree-table-name` / `tree-relation-field` / `tree-title` | 左树配置（内置于 lc-list，**禁止**额外创建独立的左树组件） |
| `view-type` | `table`（默认）或 `card` |
| `layout-mode` | **CRITICAL**：`standard`（宽敞）或 `compact`（狭窄），根据布局场景选择 |
| `:default-query-params` | 子表：`{ 外键列名: recordId或form.id }` |
| `:toolbar-buttons` / `:row-buttons` / `:show-advanced` | 混合页必须裁剪。对于需要编辑和查看的列表，行操作按钮 `:row-buttons` 默认**必须**包含 `''view''`（查看）、`''edit''`（编辑）、`''delete''`（删除），配置为 `[''view'', ''edit'', ''delete'']`。 |

**⚠️ CRITICAL - service-code / table-name 完备性**：
- 检测到 `lc-list` 组件，**必须**配置 `service-code` 或 `table-name` 属性（或冒号绑定的 `:service-code` / `:table-name`），**绝对禁止两者同时为空**。
- 主表列表使用 `table-name="{target_module_tableName}"`，子表列表使用对应子表的物理表名。

**⚠️ CRITICAL — 左树属于 lc-list 内置功能（禁止拆分为两个组件）**：
```
❌ 错误写法（禁止）：
  <lc-list ... view-type="tree" />   ← 独立左树组件
  <lc-list ... />                    ← 独立列表组件

✅ 正确写法：
  <lc-list
    table-name="lc_xxx"
    :show-tree="true"
    tree-table-name="lc_xxx"
    tree-relation-field="xxx_column"
    tree-title="全部分类"
  />
```
只要 W1 规划了左树，**一律**用单个 `lc-list` 同时承载左树和主列表，两者通信由组件内部处理，**禁止**分开写成两个 `lc-list`。

**⚠️ CRITICAL — form-path 无需填写**：
- 列表组件的 `form-path` 属性无特殊需求时无需设置，交由组件内部自动处理。

| 属性 | 说明 |
|------|------|
| `:simple` | `true` = 简易模式（仅标题+时间，适合侧边栏/窄区域）；`false`（默认）= 完整表格+分页 |

```html
<!-- 侧边栏/窄区域：简易模式 -->
<lc-todo-list :simple="true" />

<!-- 独立页面/宽区域：完整模式 -->
<lc-todo-list />
```

**使用场景判断（CRITICAL）**：
- 只要页面设计说明中出现"待办通知"、"待办任务"、"待审核提醒"等，必须使用 `lc-todo-list`，**禁止**用 `lc-list` 替代。
- 侧边栏/窄区域用 `:simple="true"`；独立页面用默认完整模式。
- **[CRITICAL] 绝对禁止在前端脚本中手动编写 Mock 待办数据（如 `todoReminds` 数组）和卡片遍历布局来实现待办！组件内部已自动封装所有接口与办理逻辑，直接在模板中声明组件标签即可。**

### 2.8 lc-message-list（消息通知列表）
专用于显示当前用户收到的消息/通知，**绝对禁止**用 `lc-list` 替代。

```html
<lc-message-list />
```

无需传入任何 props，组件内部自动加载当前用户的未读消息。

**使用场景判断（CRITICAL）**：
- 只要页面设计说明中出现"消息提醒"、"消息通知"、"通知公告"、"系统消息"等，必须使用 `lc-message-list`，**禁止**用 `lc-list` 替代。
- **[CRITICAL] 绝对禁止在前端手动编写 Mock 消息数据或卡片布局，必须直接且唯一使用 `<lc-message-list />`。**

**⚠️ layout-mode 选择原则（CRITICAL）**：
```
lc-list 所在区域是否为狭窄空间？
├─ 是（如侧边栏、弹窗内嵌、窄分栏、卡片内嵌）→ layout-mode="compact"
└─ 否（如独立页面、主内容区、宽分栏）→ layout-mode="standard"（默认）
```

**判断依据**：
- 独立列表页面：`layout-mode="standard"`
- 左右分栏（右侧列表）：`layout-mode="compact"`
- 弹窗内嵌列表：`layout-mode="compact"`
- 侧边栏列表：`layout-mode="compact"`

**主从页事件（form-open-type="custom" 时必填）**：
`@row-click="handleRowClick"` `@view="handleView"` `@edit="handleEdit"` `@add="handleAdd"` `@selection-change="handleSelectionChange"`

**⚠️ CRITICAL — lc-list 与 lc-stats/native 的判断边界**：
- `lc-list` 只用于**行级可增删改查的数据明细**（支持分页、筛选、操作按钮）。
- 下列情况**绝对禁止**使用 `lc-list`，必须改用 `lc-stats` 或原生 Vue 组件：
  - W1 区块描述为「统计」「汇总」「访问量统计」「审核统计」「指标概览」等
  - 区块无"增删改查"行级操作，只展示聚合数值（总数/平均值/比率）
  - 进度条、状态标签、描述列表等展示性内容
- **判断口诀**：能增删改查的行数据 → lc-list；只看不操作的聚合/展示内容 → lc-stats 或原生 Vue

### 2.2 lc-form
| 属性 | 说明 |
|------|------|
| `table-name` | 主表物理表名 |
| `:id` | `recordId`（独立表单）或 `activeId`（主从页） |
| `:mode` | `formMode`（独立表单）或 `activeMode`（主从页） |
| `layout-mode` | **CRITICAL**：`standard`（宽敞）或 `compact`（狭窄），根据布局场景选择 |
| `@success` / `@cancel` | 保存/取消回调 |

**⚠️ layout-mode 选择原则（CRITICAL）**：
```
lc-form 所在区域是否为狭窄空间？
├─ 是（如侧边栏、弹窗、窄分栏）→ layout-mode="compact"
└─ 否（如独立表单页面、主内容区）→ layout-mode="standard"（默认）
```

**判断依据**：
- 独立表单页面：`layout-mode="standard"`
- 弹窗内嵌表单：`layout-mode="compact"`
- 主从页右侧表单：`layout-mode="compact"`

### 2.3 lc-stats
| 属性 | 说明 |
|------|------|
| `service-code` | **必填**，来自 W1/W2（`api_stats_*`） |
| `layout` | `simple`（单值）或 `grid`（网格，默认） |
| `title` / `unit` / `:cols` / `:labels-map` | 按 W1 规划 |
| `theme` | 推荐 `glass` 或 `gradient` |
| `bg` / `icon` | 可选，提取设计说明中的渐变色 |

**禁止**为 lc-stats 编写 fetch 脚本。

**触发关键词**： W1 components 中区块描述或 slot 名称包含「统计」「汇总」「访问量」「指标」「概览」等关键词时，必须生成 `lc-stats`，绝对禁止错用 `lc-list`。

**⚠️ CRITICAL - 统计/图表防原生降级**：绝对禁止因为附录 B（数据服务 JSON）为空或找不到对应的 `serviceCode`，而擅自将 `lc-stats`、`lc-chart` 在 `<template>` 中用原生卡片或静态 `--` / 占位符文字写死！必须严格渲染 `<lc-stats>` 和 `<lc-chart>` 标签并正确绑定其规划的 `service-code` 属性。

### 2.4 lc-chart
| 属性 | 说明 |
|------|------|
| `service-code` | **必填**（`api_chart_*`） |
| `chart-type` | `line` / `bar` / `pie` |
| `chart-title` / `height` / `:labels-map` | 按 W1 规划 |

**禁止** `import echarts` 或手写 `echarts.init`。

**⚠️ CRITICAL - 统计/图表防原生降级**：绝对禁止因为附录 B（数据服务 JSON）为空或找不到对应的 `serviceCode`，而擅自将 `lc-stats`、`lc-chart` 在 `<template>` 中用原生卡片或静态 `--` / 占位符文字写死！必须严格渲染 `<lc-stats>` 和 `<lc-chart>` 标签并正确绑定其规划的 `service-code` 属性。

### 2.5 lc-button-link
`name` + `link`（路由或外链）+ `type` + `icon`
- **CRITICAL**：`link` 可根据需求从 `{target_node_detail_templates}` 列表中选择任意合适的路由地址，不受“必须是详情页”的限制。

### 2.6 lc-audit-record
`:instance-id="instanceId"` 或 `:instance-id="form.instanceId || form.instance_id"` 或 `:instance-id="activeId"`
**CRITICAL**: 
- **绝对禁止**用 lc-list 替代审批历史。
- **绝对禁止**遗漏审核记录组件，只要 W1 编排方案中有，必须生成。
- 在主从页（master_detail）或独立表单页（standalone_form）中，默认应该添加审核记录 Tab 或区域。

### 2.7 lc-todo-list（待办列表）
专用于显示当前用户的待办流程任务，**绝对禁止**用 `lc-list` 替代。

| 属性 | 说明 |
|------|------|
| `:simple` | `true` = 简易模式（仅标题+时间，适合侧边栏/窄区域）；`false`（默认）= 完整表格+分页 |

```html
<!-- 侧边栏/窄区域：简易模式 -->
<lc-todo-list :simple="true" />

<!-- 独立页面/宽区域：完整模式 -->
<lc-todo-list />
```

**使用场景判断（CRITICAL）**：
- 只要页面设计说明中出现"待办通知"、"待办任务"、"待审核提醒"等，必须使用 `lc-todo-list`，**禁止**用 `lc-list` 替代。
- 侧边栏/窄区域用 `:simple="true"`；独立页面用默认完整模式。
- **⚠️ 悬浮待办样式规范（CRITICAL）**：如果需要在页面中使用悬浮形式展示简易待办任务（例如绑定了带有 `fixed` 或 `floating` 定位属性的容器），**绝对禁止**直接将 `<lc-todo-list :simple="true" />` 设置为固定定位。必须在外面嵌套一层固定定位的卡片容器（如 `.floating-todo-card`），显式为其配置圆角、背景色、固定宽度（如 `260px`）和投影，并使用 `<el-scrollbar max-height="240px">` 包裹待办组件限制其最大高度，防止组件内容无限向外延伸导致页面排版乱序文字交叠。

### 2.8 lc-message-list（消息通知列表）
专用于显示当前用户收到的消息/通知，**绝对禁止**用 `lc-list` 替代。

```html
<lc-message-list />
```

无需传入任何 props，组件内部自动加载当前用户的未读消息。

**使用场景判断（CRITICAL）**：
- 只要页面设计说明中出现"消息提醒"、"消息通知"、"通知公告"、"系统消息"等，必须使用 `lc-message-list`，**禁止**用 `lc-list` 替代。

### 2.10 lc-relate-form-list（低代码表单关联子表列表/详情页签组件）
专用于在详情页或表单页中以 Tab 页签的形式自动解析并展示所有关联子表的数据。组件会根据子表数据条数自动渲染为 `LcForm` 或者是 `LcList`。**使用时必须传递主表表名（table-name）和当前主表数据 ID（id 或 main-id）。**

**⚠️ 选用原则（CRITICAL）**：
- 如果在表单详情页、新增/修改/详情页等页面中，存在从表/子表数据展示（无论是一个还是多个子表，且无论该主子表关联数据是否保存在中间关系表中），**必须直接且唯一使用** `<lc-relate-form-list>` 组件，由其内部自动解析并渲染页签。**绝对禁止**手动在模板中编写 `<el-tab-pane>` 并放置独立的 `<lc-list>`。
- **中间表关联**：组件已完整封装了主子表存放在中间表中的关联关系查询、绑定与显示逻辑，开发者仅需正确传入主表的 `table-name`（例如 `lc_gzjh`）和主键 `id` 即可，**绝对禁止**为了多表关联或中间表查询而降级手写 `<lc-list>` 传入子表表名。

| 属性 | 说明 |
|------|------|
| `table-name` | **⚠️ 必须配置**，主表物理表名（例如 `lc_order`） |
| `id` 或 `main-id` | **⚠️ 必须配置**，关联的主表记录 ID 变量绑定（例如 `recordId` 或 `activeId` 等） |
| `relate-fields` | **可选配置**，指定仅展示的相关字段列表。当页面根据设计要求只需要显示部分关联子表（或屏蔽某些子表）时使用，属性值可以为逗号分隔的字符串（如 `"related_jhsx,related_other"`）或绑定的数组（如 `:relate-fields="[''related_jhsx'']"`）。若不配置，默认展示所有关联子表。 |
| `custom-class` | **可选配置**，自定义样式类名。 |
| `custom-style` | **可选配置**，自定义内联样式（支持 String 或 Object）。 |

插槽支持：
- `#list`：定制关联列表循环体。作用域插槽接收 `{ field }`，包含当前关联子表的配置。
- `#form`：定制单个关联表单渲染体。作用域插槽接收 `{ field }`。

示例代码：
```html
<!-- 默认使用 -->
<lc-relate-form-list
  table-name="lc_order"
  :id="recordId || activeId"
  relate-fields="related_jhsx"
/>

<!-- 带有插槽自定义循环体和样式的复杂使用 -->
<lc-relate-form-list
  table-name="lc_order"
  :id="recordId || activeId"
  custom-class="my-style-class"
  :custom-style="{ marginTop: ''15px'' }"
>
  <!-- 自定义渲染列表部分 -->
  <template #list="{ field }">
    <my-custom-list :table="field.relate" />
  </template>
  
  <!-- 自定义渲染表单部分 -->
  <template #form="{ field }">
    <my-custom-form :table="field.relate" />
  </template>
</lc-relate-form-list>
```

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
| `classic_list` | 遵循附录 D classic_list 模块，单 lc-list |
| `standalone_form` | 遵循附录 D standalone_form，lc-form + 可选子表 lc-list |
| `master_detail` | 遵循附录 D master_detail，左右分栏 + lc-list(custom) + lc-form |
| `portal` | 遵循附录 D portal，多 Tab 组合 stats/chart/list + 原生展示组件 |

> **⚠️ CRITICAL — classic_list 需特别注意**：
> `classic_list` 页面的弹窗表单由 `lc-list` 内置 dialog 承载，**绝对禁止独立写 `<lc-form>` 标签**。
> 即使 W1 `components[]` 中包含了 `lc-form` 条目，也必须忽略，不生成对应标签。

## 4. Script 规范

### 4.1 禁止项
- **[CRITICAL] 绝对禁止编写或初始化任何业务数据 Mock 假数据**（如：`previewData`、`operationLogs`、`todoReminds`、`auditInfo` 等变量中的硬编码中文字符串、业务数值、假日期等）。即使附录B数据服务为空也必须初始化为 `{}` 或 `[]` 等空状态，绝对禁止硬编码假数据内容在前端。
- **[CRITICAL] 绝对禁止在前端手动 Mock 待办数据并用 card/table 等布局遍历**，待办通知区域必须直接且唯一使用 `<lc-todo-list :simple="true" />` 或 `<lc-todo-list />`。
- **[CRITICAL] 绝对禁止在前端手动 Mock 消息数据或进行卡片布局**，消息提醒/消息通知区域必须直接且唯一使用 `<lc-message-list />`。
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
  mode: { type: String, default: ''add'' }
});
const recordId = computed(() => props.id || route.query.id || route.params.id || '''');
const formMode = computed(() => props.mode || route.query.mode || route.params.mode || ''add'');
const handleFormSuccess = () => { router.back(); };
```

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
详情页表单（无论是独立表单、主从表、还是多 Tab 混合页）中定义 `activeId` / `recordId` 与 `activeMode` / `formMode` 时，**必须优先从 `props` 中读取，若不存在再从 `route.query` 或 `route.params` 中读取**。例如：
`const activeId = computed(() => props.id || route.query.id || route.params.id || null);`
`const activeMode = computed(() => props.mode || route.query.mode || route.params.mode || ''edit'');`
这样可以确保详情页被 `lc-list` 以弹窗方式打开，或者作为子组件嵌入时，能够正确接收传入的 `id` 和 `mode`。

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
- **⚠️ 搜索过滤栏（Search Bar）自适应**：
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

### 6.1 lc 组件区块
严格按附录 A 中 `mapping_json.components[]` 逐项生成对应 `<lc-*>` 标签，填入 W1 规划的 props。
每个组件包裹注释：
```html
<!-- LC_BLOCK: {slot} -->
<lc-list ... />
<!-- /LC_BLOCK -->
```

### 6.2 原生区块
按附录 A 中 `mapping_json.nativeBlocks[]` 逐项生成对应原生组件，填入 W2 服务数据的变量绑定。
每个原生区块包裹注释：
```html
<!-- NATIVE_BLOCK: {slot} -->
<el-card>...</el-card>
<!-- /NATIVE_BLOCK -->
```

## 7. 自检清单
- [ ] 未引用任何已有 Vue 源码（本流程无静态页输入）。
- [ ] template 数据区：lc-list 场景无手写 `el-table`；lc-form 场景无手写 `el-form-item`。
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
- [ ] **CRITICAL**: 页面中"待办通知/待办任务"区域使用 `lc-todo-list`，狭窄区域已传入 `:simple="true"`，**未使用** `lc-list` 错误替代。
- [ ] **CRITICAL**: 页面中"消息提醒/消息通知"区域使用 `lc-message-list`，**未使用** `lc-list` 错误替代。
- [ ] **CRITICAL**: 如果是详情页、表单页，且有从表/子表数据展示（无论一个还是多个），**绝对禁止**手动编写 `<el-tab-pane>` 并放置独立的 `<lc-list>`，必须合并或唯一使用 `<lc-relate-form-list>` 组件，并正确绑定 `table-name` 和 `:id`（或 `:main-id`）属性。
- [ ] **CRITICAL**: W1 中标记为「统计/汇总/访问量/聚合指标」类型的区块，已生成为 `lc-stats`，**不存在**用 `lc-list` 错误替代的情况。
- [ ] **CRITICAL**: W1 `nativeBlocks[]` 中的每个展示性区块（进度条/描述列表/状态标签/摘要卡片）已用对应原生 ElementPlus 组件实现，**未被强行替换为 lc 组件**。
- [ ] **⚠️ CRITICAL — 避免空 tabs 滥用**：非跨区域物理隔离布局下使用 `el-tabs`，展示组件必须编写在对应的 `<el-tab-pane>` 内部，绝对不存在无意义的空 `el-tab-pane` 壳。
- [ ] **⚠️ CRITICAL — 数据过滤切换**：用于纯数据/状态过滤的切换，已使用 `el-segmented` 或 `el-radio-group` 实现，绝无滥用空壳 `el-tabs` 的情况。
- [ ] **⚠️ CRITICAL - template 中**不存在**任何 `<el-button>` 标签，所有按钮均已转换为 `<lc-button>` 组件。**
- [ ] **⚠️ CRITICAL - 页面中所有进行路由跳转（如跳转详情、新增表单、返回列表等）的按钮，均已直接通过 `lc-button` 的 `link`/`:link` 属性传递路由地址，绝对不存在任何手写 `@click` 和 JS 中调用 `router.push` 的冗余代码！**
- [ ] **⚠️ CRITICAL - 原生审核操作（提审、同意、驳回）和常用按钮（删除、复制、跳转列表）已生成具体的动态绑定及通用 API 交互代码，绝对不存在静态假数据、纯前端假状态修改或空注释！**
- [ ] **⚠️ CRITICAL - 转换后的页面中绝对不存在任何静态 Mock 假数据**（包含 `todoReminds`、`operationLogs`、`previewData` 等在 script 中的静态字面量声明，以及 onMounted 中的静态假数据赋值）。
- [ ] **⚠️ CRITICAL - 所有的 Mock 待办、消息、日志及预览逻辑已彻底替换为低代码组件（lc-*）或真正的通用 API 交互代码。**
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

## 附录 D：布局模块（平台按 pageType 注入）
```
{write_layout_module}
```

**页面类型**：`{page_type_label}`

**请直接生成完整 Vue 单文件组件：**
```
```', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = '一键编写_W3_Vue组件原生',
  `category` = 'agent_write',
  `description` = '一键编写流水线专用',
  `content` = '```text
# 【一键编写 Agent 专用】
> 步骤 W3/3：直接生成完整 Vue 3 单文件组件（布局壳 + lc 自定义组件 + 原生 Vue/ElementPlus 组件混合）。
> **不读取、不参考、不替换**任何已有 Vue 源码。

## 【流水线定位】
- 输入：W1 编排方案 + W2 数据服务（可选）+ 布局模块（附录 D）。
- 输出：完整可编译的 `.vue` 单文件组件。
- **禁止**：手写数据区 `el-table`（lc-list 场景）；禁止 Mock 业务数据数组；禁止 `import echarts`。

# 任务：生成低代码 + 原生 Vue 混合页面

## 0. 成功标准
1. 输出 `<template>` + `<script setup>` + `<style scoped>` 完整 SFC。
2. **lc 自定义组件**（`lc-list`、`lc-form` / `lc-stats` / `lc-chart` / `lc-button-link` / `lc-audit-record` / `lc-todo-list` / `lc-message-list` / `lc-relate-form-list`）负责其内置能力的区域。
3. **原生 Vue/ElementPlus 组件**（`el-progress`、`el-descriptions`、`el-tag`、`el-tabs`、`el-card`、`el-row`/`el-col` 等）负责布局外壳和展示性内容，**不受限制**。
4. 布局外壳（分栏、Tab、间距）按附录 D 布局模块 + W1 `layoutNotes` 实现，优先使用原生 ElementPlus 布局组件。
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
| `{write_layout_module}` | 当前 pageType 对应的布局模块（附录 D） |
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
├── lc-todo-list → 待办任务         ├── el-descriptions→ 描述列表
├── lc-message-list → 消息通知      ├── el-tag        → 状态标签
├── lc-audit-record → 审批历史      ├── el-timeline   → 时间线
└── lc-relate-form-list → 关联子表页签 └── el-statistic  → 单值统计数字
                                    └── 自定义 div/span → 任意展示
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

### 2.1 lc-list
| 属性 | 说明 |
|------|------|
| `table-name` | 物理表名（主列表/子表） |
| `service-code` | 仅自定义 SQL 列表时使用（一般留空） |
| `form-path` | **无需填写**：通常无需设置此属性，组件会自动根据对应模块获取关联的自定义详情页。 |
| `form-open-type` | 默认使用 `dialog`。仅当该列表需要联动当前页面的其他表单（如左侧列表点击，右侧 lc-form 回显/编辑）时，才配置为 `custom`；如果页面上没有承载该列表联动编辑的 `lc-form`，则**必须**使用 `dialog`（以启用内置弹窗表单编辑/查看）。 |
| `show-tree` / `tree-table-name` / `tree-relation-field` / `tree-title` | 左树配置（内置于 lc-list，**禁止**额外创建独立的左树组件） |
| `view-type` | `table`（默认）或 `card` |
| `layout-mode` | **CRITICAL**：`standard`（宽敞）或 `compact`（狭窄），根据布局场景选择 |
| `:default-query-params` | 子表：`{ 外键列名: recordId或form.id }` |
| `:toolbar-buttons` / `:row-buttons` / `:show-advanced` | 混合页必须裁剪。对于需要编辑和查看的列表，行操作按钮 `:row-buttons` 默认**必须**包含 `''view''`（查看）、`''edit''`（编辑）、`''delete''`（删除），配置为 `[''view'', ''edit'', ''delete'']`。 |

**⚠️ CRITICAL - service-code / table-name 完备性**：
- 检测到 `lc-list` 组件，**必须**配置 `service-code` 或 `table-name` 属性（或冒号绑定的 `:service-code` / `:table-name`），**绝对禁止两者同时为空**。
- 主表列表使用 `table-name="{target_module_tableName}"`，子表列表使用对应子表的物理表名。

**⚠️ CRITICAL — 左树属于 lc-list 内置功能（禁止拆分为两个组件）**：
```
❌ 错误写法（禁止）：
  <lc-list ... view-type="tree" />   ← 独立左树组件
  <lc-list ... />                    ← 独立列表组件

✅ 正确写法：
  <lc-list
    table-name="lc_xxx"
    :show-tree="true"
    tree-table-name="lc_xxx"
    tree-relation-field="xxx_column"
    tree-title="全部分类"
  />
```
只要 W1 规划了左树，**一律**用单个 `lc-list` 同时承载左树和主列表，两者通信由组件内部处理，**禁止**分开写成两个 `lc-list`。

**⚠️ CRITICAL — form-path 无需填写**：
- 列表组件的 `form-path` 属性无特殊需求时无需设置，交由组件内部自动处理。

| 属性 | 说明 |
|------|------|
| `:simple` | `true` = 简易模式（仅标题+时间，适合侧边栏/窄区域）；`false`（默认）= 完整表格+分页 |

```html
<!-- 侧边栏/窄区域：简易模式 -->
<lc-todo-list :simple="true" />

<!-- 独立页面/宽区域：完整模式 -->
<lc-todo-list />
```

**使用场景判断（CRITICAL）**：
- 只要页面设计说明中出现"待办通知"、"待办任务"、"待审核提醒"等，必须使用 `lc-todo-list`，**禁止**用 `lc-list` 替代。
- 侧边栏/窄区域用 `:simple="true"`；独立页面用默认完整模式。
- **[CRITICAL] 绝对禁止在前端脚本中手动编写 Mock 待办数据（如 `todoReminds` 数组）和卡片遍历布局来实现待办！组件内部已自动封装所有接口与办理逻辑，直接在模板中声明组件标签即可。**

### 2.8 lc-message-list（消息通知列表）
专用于显示当前用户收到的消息/通知，**绝对禁止**用 `lc-list` 替代。

```html
<lc-message-list />
```

无需传入任何 props，组件内部自动加载当前用户的未读消息。

**使用场景判断（CRITICAL）**：
- 只要页面设计说明中出现"消息提醒"、"消息通知"、"通知公告"、"系统消息"等，必须使用 `lc-message-list`，**禁止**用 `lc-list` 替代。
- **[CRITICAL] 绝对禁止在前端手动编写 Mock 消息数据或卡片布局，必须直接且唯一使用 `<lc-message-list />`。**

**⚠️ layout-mode 选择原则（CRITICAL）**：
```
lc-list 所在区域是否为狭窄空间？
├─ 是（如侧边栏、弹窗内嵌、窄分栏、卡片内嵌）→ layout-mode="compact"
└─ 否（如独立页面、主内容区、宽分栏）→ layout-mode="standard"（默认）
```

**判断依据**：
- 独立列表页面：`layout-mode="standard"`
- 左右分栏（右侧列表）：`layout-mode="compact"`
- 弹窗内嵌列表：`layout-mode="compact"`
- 侧边栏列表：`layout-mode="compact"`

**主从页事件（form-open-type="custom" 时必填）**：
`@row-click="handleRowClick"` `@view="handleView"` `@edit="handleEdit"` `@add="handleAdd"` `@selection-change="handleSelectionChange"`

**⚠️ CRITICAL — lc-list 与 lc-stats/native 的判断边界**：
- `lc-list` 只用于**行级可增删改查的数据明细**（支持分页、筛选、操作按钮）。
- 下列情况**绝对禁止**使用 `lc-list`，必须改用 `lc-stats` 或原生 Vue 组件：
  - W1 区块描述为「统计」「汇总」「访问量统计」「审核统计」「指标概览」等
  - 区块无"增删改查"行级操作，只展示聚合数值（总数/平均值/比率）
  - 进度条、状态标签、描述列表等展示性内容
- **判断口诀**：能增删改查的行数据 → lc-list；只看不操作的聚合/展示内容 → lc-stats 或原生 Vue

### 2.2 lc-form
| 属性 | 说明 |
|------|------|
| `table-name` | 主表物理表名 |
| `:id` | `recordId`（独立表单）或 `activeId`（主从页） |
| `:mode` | `formMode`（独立表单）或 `activeMode`（主从页） |
| `layout-mode` | **CRITICAL**：`standard`（宽敞）或 `compact`（狭窄），根据布局场景选择 |
| `@success` / `@cancel` | 保存/取消回调 |

**⚠️ layout-mode 选择原则（CRITICAL）**：
```
lc-form 所在区域是否为狭窄空间？
├─ 是（如侧边栏、弹窗、窄分栏）→ layout-mode="compact"
└─ 否（如独立表单页面、主内容区）→ layout-mode="standard"（默认）
```

**判断依据**：
- 独立表单页面：`layout-mode="standard"`
- 弹窗内嵌表单：`layout-mode="compact"`
- 主从页右侧表单：`layout-mode="compact"`

### 2.3 lc-stats
| 属性 | 说明 |
|------|------|
| `service-code` | **必填**，来自 W1/W2（`api_stats_*`） |
| `layout` | `simple`（单值）或 `grid`（网格，默认） |
| `title` / `unit` / `:cols` / `:labels-map` | 按 W1 规划 |
| `theme` | 推荐 `glass` 或 `gradient` |
| `bg` / `icon` | 可选，提取设计说明中的渐变色 |

**禁止**为 lc-stats 编写 fetch 脚本。

**触发关键词**： W1 components 中区块描述或 slot 名称包含「统计」「汇总」「访问量」「指标」「概览」等关键词时，必须生成 `lc-stats`，绝对禁止错用 `lc-list`。

**⚠️ CRITICAL - 统计/图表防原生降级**：绝对禁止因为附录 B（数据服务 JSON）为空或找不到对应的 `serviceCode`，而擅自将 `lc-stats`、`lc-chart` 在 `<template>` 中用原生卡片或静态 `--` / 占位符文字写死！必须严格渲染 `<lc-stats>` 和 `<lc-chart>` 标签并正确绑定其规划的 `service-code` 属性。

### 2.4 lc-chart
| 属性 | 说明 |
|------|------|
| `service-code` | **必填**（`api_chart_*`） |
| `chart-type` | `line` / `bar` / `pie` |
| `chart-title` / `height` / `:labels-map` | 按 W1 规划 |

**禁止** `import echarts` 或手写 `echarts.init`。

**⚠️ CRITICAL - 统计/图表防原生降级**：绝对禁止因为附录 B（数据服务 JSON）为空或找不到对应的 `serviceCode`，而擅自将 `lc-stats`、`lc-chart` 在 `<template>` 中用原生卡片或静态 `--` / 占位符文字写死！必须严格渲染 `<lc-stats>` 和 `<lc-chart>` 标签并正确绑定其规划的 `service-code` 属性。

### 2.5 lc-button-link
`name` + `link`（路由或外链）+ `type` + `icon`
- **CRITICAL**：`link` 可根据需求从 `{target_node_detail_templates}` 列表中选择任意合适的路由地址，不受“必须是详情页”的限制。

### 2.6 lc-audit-record
`:instance-id="instanceId"` 或 `:instance-id="form.instanceId || form.instance_id"` 或 `:instance-id="activeId"`
**CRITICAL**: 
- **绝对禁止**用 lc-list 替代审批历史。
- **绝对禁止**遗漏审核记录组件，只要 W1 编排方案中有，必须生成。
- 在主从页（master_detail）或独立表单页（standalone_form）中，默认应该添加审核记录 Tab 或区域。

### 2.7 lc-todo-list（待办列表）
专用于显示当前用户的待办流程任务，**绝对禁止**用 `lc-list` 替代。

| 属性 | 说明 |
|------|------|
| `:simple` | `true` = 简易模式（仅标题+时间，适合侧边栏/窄区域）；`false`（默认）= 完整表格+分页 |

```html
<!-- 侧边栏/窄区域：简易模式 -->
<lc-todo-list :simple="true" />

<!-- 独立页面/宽区域：完整模式 -->
<lc-todo-list />
```

**使用场景判断（CRITICAL）**：
- 只要页面设计说明中出现"待办通知"、"待办任务"、"待审核提醒"等，必须使用 `lc-todo-list`，**禁止**用 `lc-list` 替代。
- 侧边栏/窄区域用 `:simple="true"`；独立页面用默认完整模式。
- **⚠️ 悬浮待办样式规范（CRITICAL）**：如果需要在页面中使用悬浮形式展示简易待办任务（例如绑定了带有 `fixed` 或 `floating` 定位属性的容器），**绝对禁止**直接将 `<lc-todo-list :simple="true" />` 设置为固定定位。必须在外面嵌套一层固定定位的卡片容器（如 `.floating-todo-card`），显式为其配置圆角、背景色、固定宽度（如 `260px`）和投影，并使用 `<el-scrollbar max-height="240px">` 包裹待办组件限制其最大高度，防止组件内容无限向外延伸导致页面排版乱序文字交叠。

### 2.8 lc-message-list（消息通知列表）
专用于显示当前用户收到的消息/通知，**绝对禁止**用 `lc-list` 替代。

```html
<lc-message-list />
```

无需传入任何 props，组件内部自动加载当前用户的未读消息。

**使用场景判断（CRITICAL）**：
- 只要页面设计说明中出现"消息提醒"、"消息通知"、"通知公告"、"系统消息"等，必须使用 `lc-message-list`，**禁止**用 `lc-list` 替代。

### 2.10 lc-relate-form-list（低代码表单关联子表列表/详情页签组件）
专用于在详情页或表单页中以 Tab 页签的形式自动解析并展示所有关联子表的数据。组件会根据子表数据条数自动渲染为 `LcForm` 或者是 `LcList`。**使用时必须传递主表表名（table-name）和当前主表数据 ID（id 或 main-id）。**

**⚠️ 选用原则（CRITICAL）**：
- 如果在表单详情页、新增/修改/详情页等页面中，存在从表/子表数据展示（无论是一个还是多个子表，且无论该主子表关联数据是否保存在中间关系表中），**必须直接且唯一使用** `<lc-relate-form-list>` 组件，由其内部自动解析并渲染页签。**绝对禁止**手动在模板中编写 `<el-tab-pane>` 并放置独立的 `<lc-list>`。
- **中间表关联**：组件已完整封装了主子表存放在中间表中的关联关系查询、绑定与显示逻辑，开发者仅需正确传入主表的 `table-name`（例如 `lc_gzjh`）和主键 `id` 即可，**绝对禁止**为了多表关联或中间表查询而降级手写 `<lc-list>` 传入子表表名。

| 属性 | 说明 |
|------|------|
| `table-name` | **⚠️ 必须配置**，主表物理表名（例如 `lc_order`） |
| `id` 或 `main-id` | **⚠️ 必须配置**，关联的主表记录 ID 变量绑定（例如 `recordId` 或 `activeId` 等） |
| `relate-fields` | **可选配置**，指定仅展示的相关字段列表。当页面根据设计要求只需要显示部分关联子表（或屏蔽某些子表）时使用，属性值可以为逗号分隔的字符串（如 `"related_jhsx,related_other"`）或绑定的数组（如 `:relate-fields="[''related_jhsx'']"`）。若不配置，默认展示所有关联子表。 |
| `custom-class` | **可选配置**，自定义样式类名。 |
| `custom-style` | **可选配置**，自定义内联样式（支持 String 或 Object）。 |

插槽支持：
- `#list`：定制关联列表循环体。作用域插槽接收 `{ field }`，包含当前关联子表的配置。
- `#form`：定制单个关联表单渲染体。作用域插槽接收 `{ field }`。

示例代码：
```html
<!-- 默认使用 -->
<lc-relate-form-list
  table-name="lc_order"
  :id="recordId || activeId"
  relate-fields="related_jhsx"
/>

<!-- 带有插槽自定义循环体和样式的复杂使用 -->
<lc-relate-form-list
  table-name="lc_order"
  :id="recordId || activeId"
  custom-class="my-style-class"
  :custom-style="{ marginTop: ''15px'' }"
>
  <!-- 自定义渲染列表部分 -->
  <template #list="{ field }">
    <my-custom-list :table="field.relate" />
  </template>
  
  <!-- 自定义渲染表单部分 -->
  <template #form="{ field }">
    <my-custom-form :table="field.relate" />
  </template>
</lc-relate-form-list>
```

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
| `classic_list` | 遵循附录 D classic_list 模块，单 lc-list |
| `standalone_form` | 遵循附录 D standalone_form，lc-form + 可选子表 lc-list |
| `master_detail` | 遵循附录 D master_detail，左右分栏 + lc-list(custom) + lc-form |
| `portal` | 遵循附录 D portal，多 Tab 组合 stats/chart/list + 原生展示组件 |

> **⚠️ CRITICAL — classic_list 需特别注意**：
> `classic_list` 页面的弹窗表单由 `lc-list` 内置 dialog 承载，**绝对禁止独立写 `<lc-form>` 标签**。
> 即使 W1 `components[]` 中包含了 `lc-form` 条目，也必须忽略，不生成对应标签。

## 4. Script 规范

### 4.1 禁止项
- **[CRITICAL] 绝对禁止编写或初始化任何业务数据 Mock 假数据**（如：`previewData`、`operationLogs`、`todoReminds`、`auditInfo` 等变量中的硬编码中文字符串、业务数值、假日期等）。即使附录B数据服务为空也必须初始化为 `{}` 或 `[]` 等空状态，绝对禁止硬编码假数据内容在前端。
- **[CRITICAL] 绝对禁止在前端手动 Mock 待办数据并用 card/table 等布局遍历**，待办通知区域必须直接且唯一使用 `<lc-todo-list :simple="true" />` 或 `<lc-todo-list />`。
- **[CRITICAL] 绝对禁止在前端手动 Mock 消息数据或进行卡片布局**，消息提醒/消息通知区域必须直接且唯一使用 `<lc-message-list />`。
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
  mode: { type: String, default: ''add'' }
});
const recordId = computed(() => props.id || route.query.id || route.params.id || '''');
const formMode = computed(() => props.mode || route.query.mode || route.params.mode || ''add'');
const handleFormSuccess = () => { router.back(); };
```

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
详情页表单（无论是独立表单、主从表、还是多 Tab 混合页）中定义 `activeId` / `recordId` 与 `activeMode` / `formMode` 时，**必须优先从 `props` 中读取，若不存在再从 `route.query` 或 `route.params` 中读取**。例如：
`const activeId = computed(() => props.id || route.query.id || route.params.id || null);`
`const activeMode = computed(() => props.mode || route.query.mode || route.params.mode || ''edit'');`
这样可以确保详情页被 `lc-list` 以弹窗方式打开，或者作为子组件嵌入时，能够正确接收传入的 `id` 和 `mode`。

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
- **⚠️ 搜索过滤栏（Search Bar）自适应**：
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

### 6.1 lc 组件区块
严格按附录 A 中 `mapping_json.components[]` 逐项生成对应 `<lc-*>` 标签，填入 W1 规划的 props。
每个组件包裹注释：
```html
<!-- LC_BLOCK: {slot} -->
<lc-list ... />
<!-- /LC_BLOCK -->
```

### 6.2 原生区块
按附录 A 中 `mapping_json.nativeBlocks[]` 逐项生成对应原生组件，填入 W2 服务数据的变量绑定。
每个原生区块包裹注释：
```html
<!-- NATIVE_BLOCK: {slot} -->
<el-card>...</el-card>
<!-- /NATIVE_BLOCK -->
```

## 7. 自检清单
- [ ] 未引用任何已有 Vue 源码（本流程无静态页输入）。
- [ ] template 数据区：lc-list 场景无手写 `el-table`；lc-form 场景无手写 `el-form-item`。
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
- [ ] **CRITICAL**: 页面中"待办通知/待办任务"区域使用 `lc-todo-list`，狭窄区域已传入 `:simple="true"`，**未使用** `lc-list` 错误替代。
- [ ] **CRITICAL**: 页面中"消息提醒/消息通知"区域使用 `lc-message-list`，**未使用** `lc-list` 错误替代。
- [ ] **CRITICAL**: 如果是详情页、表单页，且有从表/子表数据展示（无论一个还是多个），**绝对禁止**手动编写 `<el-tab-pane>` 并放置独立的 `<lc-list>`，必须合并或唯一使用 `<lc-relate-form-list>` 组件，并正确绑定 `table-name` 和 `:id`（或 `:main-id`）属性。
- [ ] **CRITICAL**: W1 中标记为「统计/汇总/访问量/聚合指标」类型的区块，已生成为 `lc-stats`，**不存在**用 `lc-list` 错误替代的情况。
- [ ] **CRITICAL**: W1 `nativeBlocks[]` 中的每个展示性区块（进度条/描述列表/状态标签/摘要卡片）已用对应原生 ElementPlus 组件实现，**未被强行替换为 lc 组件**。
- [ ] **⚠️ CRITICAL — 避免空 tabs 滥用**：非跨区域物理隔离布局下使用 `el-tabs`，展示组件必须编写在对应的 `<el-tab-pane>` 内部，绝对不存在无意义的空 `el-tab-pane` 壳。
- [ ] **⚠️ CRITICAL — 数据过滤切换**：用于纯数据/状态过滤的切换，已使用 `el-segmented` 或 `el-radio-group` 实现，绝无滥用空壳 `el-tabs` 的情况。
- [ ] **⚠️ CRITICAL - template 中**不存在**任何 `<el-button>` 标签，所有按钮均已转换为 `<lc-button>` 组件。**
- [ ] **⚠️ CRITICAL - 页面中所有进行路由跳转（如跳转详情、新增表单、返回列表等）的按钮，均已直接通过 `lc-button` 的 `link`/`:link` 属性传递路由地址，绝对不存在任何手写 `@click` 和 JS 中调用 `router.push` 的冗余代码！**
- [ ] **⚠️ CRITICAL - 原生审核操作（提审、同意、驳回）和常用按钮（删除、复制、跳转列表）已生成具体的动态绑定及通用 API 交互代码，绝对不存在静态假数据、纯前端假状态修改或空注释！**
- [ ] **⚠️ CRITICAL - 转换后的页面中绝对不存在任何静态 Mock 假数据**（包含 `todoReminds`、`operationLogs`、`previewData` 等在 script 中的静态字面量声明，以及 onMounted 中的静态假数据赋值）。
- [ ] **⚠️ CRITICAL - 所有的 Mock 待办、消息、日志及预览逻辑已彻底替换为低代码组件（lc-*）或真正的通用 API 交互代码。**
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

## 附录 D：布局模块（平台按 pageType 注入）
```
{write_layout_module}
```

**页面类型**：`{page_type_label}`

**请直接生成完整 Vue 单文件组件：**
```
```';
