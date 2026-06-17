-- 一键编写 Agent 提示词（category=agent_write）
-- 生成命令: python3 doc/sql/agent_write/gen_insert_sql.py

-- ID: 320000000000000020 | 一键编写_W1_页面编排
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (320000000000000020, '一键编写_W1_页面编排', 'agent_write', '0', '一键编写流水线专用', '```text
# 【一键编写 Agent 专用】
> 本提示词仅供页面模板设计工作台「AI一键编写」流水线使用。
> 与「编写代码」(prompt 129/115) 提示词相互独立，请勿混用。

## 【流水线定位 · 步骤 W1/3】
- **输入**：页面设计说明 + 物理表结构白名单（**不依赖**已有 Vue 源码）。
- **输出**：页面编排方案（`pageType`、组件树、数据服务规划）。
- **禁止**：输出任何 Vue/HTML 代码、SQL 语句。

# 任务：根据页面设计说明规划低代码组件编排方案

## 0. 成功标准
1. 准确判定 `pageType`（四类之一）。
2. 为每个数据区块指定唯一的低代码组件类型（`lc-list` / `lc-form` / `lc-stats` / `lc-chart` / `lc-button-link` / `lc-audit-record`）。
3. 所有 `tableName`、外键列名、物理列名 100% 来自附录 B 白名单。
4. 列表/表单区块**不需要**自定义 SQL 服务（由 `LcList`/`LcForm` 内置接口承载）。
5. 仅统计指标卡、ECharts 图表区块规划 `api_stats_*` / `api_chart_*` 自定义服务。

## 1. 输入参数（平台注入）
| 占位符 | 含义 |
|--------|------|
| `{web_info}` | 业务域/系统名称 |
| `{target_node}` | 业务节点名称 |
| `{target_template}` | 当前页面名称 |
| `{target_template_description}` | 页面详细设计说明（附录 A，**唯一布局需求来源**） |
| `{target_module_tableName}` | 当前页面主表物理表名 |
| `{template_detail_page}` | 详情/表单页路由 |
| `{child_nodes_modules_tableNames}` | 物理表名清单（附录 B） |
| `{child_nodes_modules_columns_columnNames}` | 物理字段明细（附录 B） |
| `{child_nodes_modules_columns_relate}` | 表关联关系（附录 B） |
| `{roles}` | 当前用户角色 |

## 2. 页面类型判定（pageType）

### ⚠️ 关键判定优先级
1. **优先判定 `classic_list`**：只要右侧是数据列表（包含查询、分页），即使有左树，也是 `classic_list` + `showTree: true`
2. **`master_detail` 仅用于**：右侧是同页内嵌的表单，且是单条记录编辑工作台

| pageType | 判定条件（严格按此判断） |
|----------|--------------------------|
| `classic_list` | ✅ **优先判断此项**<br>- 纯列表增删改查<br>- 右侧区域是：查询条件 + 数据列表 + 分页<br>- 表单通过**弹窗**打开（`formOpenType: "dialog"`）<br>- 有左侧树用于筛选时：设置 `showTree: true` + 树配置，**仍为 `classic_list`** |
| `standalone_form` | 独立新增/修改/详情页，主区域为表单 |
| `master_detail` | ✅ **必须同时满足以下全部条件**<br>- 左右/上下分栏布局<br>- 左侧是列表/树用于选择记录<br>- **右侧是同页内嵌的表单**（非弹窗）<br>- 用途是：单条记录的连续编辑工作台 |
| `portal` | 多 Tab/多阶段门户：统计 + 图表 + 列表混合 |

### 📌 判定示例
- ❌ 错误：左侧树 + 右侧数据列表 → 判定为 `master_detail`
- ✅ 正确：左侧树 + 右侧数据列表 → `classic_list` + `showTree: true`
- ✅ 正确：左侧列表 + 右侧内嵌表单 → `master_detail`

## 3. 组件选用规则

### 3.1 列表区 → `lc-list`
- 主列表、子表明细均使用 `lc-list`，配置 `table-name`。
- 子表必须规划 `parentKey`（子表关联主表的外键物理列名，如 `nrfb_id`）。
- **左树过滤**：规划 `showTree`、`treeTableName`、`treeRelationField`、`treeTitle`。
  - ⚠️ **重要**：左树+右列表必须使用**单个** `lc-list` + `showTree: true`，**禁止**拆分成多个 lc-list
- 主从页内嵌列表：`formOpenType` 必须为 `custom`。
- 卡片式列表：规划 `viewType: "card"`。

### 3.2 表单区 → `lc-form`
- 配置 `table-name`、模式由页面路由 `id`/`mode` 驱动。
- **禁止**逐字段规划输入控件（`LcForm` 按模型元数据自动渲染）。

### 3.3 指标卡 → `lc-stats`
- 必须规划 `serviceCode`（`api_stats_` 前缀）。
- 规划 `layout`（`simple` 单值 / `grid` 网格）、`title`、`unit`、`cols`、`labelsMap`。

### 3.4 图表 → `lc-chart`
- 必须规划 `serviceCode`（`api_chart_` 前缀）。
- 规划 `chartType`（`line`/`bar`/`pie`）、`chartTitle`、`labelsMap`。

### 3.5 纯跳转按钮 → `lc-button-link`
- 规划 `name`、`link`、`type`、`icon`。

### 3.6 审批历史 → `lc-audit-record`
- **禁止**用 `lc-list` 替代。
- 绑定字段：`instanceId`（来自主表 `instance_id` 或 `instanceId`）。

## 4. 布局壳规划（layoutShell）

根据附录 A 描述，在 `layoutShell` 中标注布局模式（供下游 W3 选用布局模块）：
- `classic_single`：单区域列表/表单
- `workbench_2col`：左右分栏（如 25%/75%）
- `workbench_2col_tabs`：左右分栏 + 自定义标签切换
- `portal_tabs`：全页多 Tab 门户
- `form_with_subtable`：表单 + 下方子表明细

同时输出 `layoutNotes`：分栏比例、Tab 名称列表、滚动策略、根容器 class 建议。

## 5. 数据服务规划原则

| 区块类型 | 是否需要自定义服务 | 说明 |
|----------|-------------------|------|
| 列表/表单 CRUD | 否 | `LcList`/`LcForm` 内置 |
| 子表明细列表 | 否 | `LcList` + `defaultQueryParams` |
| 分类树/下拉 | 否 | 内置 `/system/categoryTree/tree` |
| 指标卡 | 是 | `api_stats_*` |
| ECharts 图表 | 是 | `api_chart_*` |

## 6. 输出格式（固定顺序）

### 6.1 人类可读分析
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

## 4. 数据服务规划（仅 stats/chart）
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
      "formOpenType": "dialog",
      "showTree": false,
      "viewType": "table"
    }
  ],
  "subTables": [],
  "services": [],
  "categoryTypes": []
}
</mapping_json>
```

`components[].component` 只允许：`lc-list` | `lc-form` | `lc-stats` | `lc-chart` | `lc-button-link` | `lc-audit-record`。

`services[]` 仅包含 `api_stats_*` / `api_chart_*`，每项含：`serviceCode`、`type`（`stats`|`chart`）、`description`、`valueKeys`/`chartKeys`。

## 7. 自检清单
- [ ] 未输出 Vue/HTML/SQL 代码。
- [ ] 未引用附录 C（本流程无静态 Vue 输入）。
- [ ] 所有 tableName 在附录 B 中存在。
- [ ] 列表/表单未规划自定义 SQL 服务。
- [ ] 审批历史使用 `lc-audit-record`，非 `lc-list`。
- [ ] **关键检查**：左树+右列表 → `classic_list` + `showTree: true`，**不是** `master_detail`

---

## 附录 A：页面设计说明
`{target_template_description}`

## 附录 B：数据库表结构
- 主表：`{target_module_tableName}`
- 业务表名清单：`{child_nodes_modules_tableNames}`
- 业务表字段明细：`{child_nodes_modules_columns_columnNames}`
- 业务表关联关系：`{child_nodes_modules_columns_relate}`
- 详情页路由：`{template_detail_page}`
- 角色：`{roles}`

**开始规划页面组件编排：**
```', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = '一键编写_W1_页面编排',
  `category` = 'agent_write',
  `description` = '一键编写流水线专用',
  `content` = '```text
# 【一键编写 Agent 专用】
> 本提示词仅供页面模板设计工作台「AI一键编写」流水线使用。
> 与「编写代码」(prompt 129/115) 提示词相互独立，请勿混用。

## 【流水线定位 · 步骤 W1/3】
- **输入**：页面设计说明 + 物理表结构白名单（**不依赖**已有 Vue 源码）。
- **输出**：页面编排方案（`pageType`、组件树、数据服务规划）。
- **禁止**：输出任何 Vue/HTML 代码、SQL 语句。

# 任务：根据页面设计说明规划低代码组件编排方案

## 0. 成功标准
1. 准确判定 `pageType`（四类之一）。
2. 为每个数据区块指定唯一的低代码组件类型（`lc-list` / `lc-form` / `lc-stats` / `lc-chart` / `lc-button-link` / `lc-audit-record`）。
3. 所有 `tableName`、外键列名、物理列名 100% 来自附录 B 白名单。
4. 列表/表单区块**不需要**自定义 SQL 服务（由 `LcList`/`LcForm` 内置接口承载）。
5. 仅统计指标卡、ECharts 图表区块规划 `api_stats_*` / `api_chart_*` 自定义服务。

## 1. 输入参数（平台注入）
| 占位符 | 含义 |
|--------|------|
| `{web_info}` | 业务域/系统名称 |
| `{target_node}` | 业务节点名称 |
| `{target_template}` | 当前页面名称 |
| `{target_template_description}` | 页面详细设计说明（附录 A，**唯一布局需求来源**） |
| `{target_module_tableName}` | 当前页面主表物理表名 |
| `{template_detail_page}` | 详情/表单页路由 |
| `{child_nodes_modules_tableNames}` | 物理表名清单（附录 B） |
| `{child_nodes_modules_columns_columnNames}` | 物理字段明细（附录 B） |
| `{child_nodes_modules_columns_relate}` | 表关联关系（附录 B） |
| `{roles}` | 当前用户角色 |

## 2. 页面类型判定（pageType）

### ⚠️ 关键判定优先级
1. **优先判定 `classic_list`**：只要右侧是数据列表（包含查询、分页），即使有左树，也是 `classic_list` + `showTree: true`
2. **`master_detail` 仅用于**：右侧是同页内嵌的表单，且是单条记录编辑工作台

| pageType | 判定条件（严格按此判断） |
|----------|--------------------------|
| `classic_list` | ✅ **优先判断此项**<br>- 纯列表增删改查<br>- 右侧区域是：查询条件 + 数据列表 + 分页<br>- 表单通过**弹窗**打开（`formOpenType: "dialog"`）<br>- 有左侧树用于筛选时：设置 `showTree: true` + 树配置，**仍为 `classic_list`** |
| `standalone_form` | 独立新增/修改/详情页，主区域为表单 |
| `master_detail` | ✅ **必须同时满足以下全部条件**<br>- 左右/上下分栏布局<br>- 左侧是列表/树用于选择记录<br>- **右侧是同页内嵌的表单**（非弹窗）<br>- 用途是：单条记录的连续编辑工作台 |
| `portal` | 多 Tab/多阶段门户：统计 + 图表 + 列表混合 |

### 📌 判定示例
- ❌ 错误：左侧树 + 右侧数据列表 → 判定为 `master_detail`
- ✅ 正确：左侧树 + 右侧数据列表 → `classic_list` + `showTree: true`
- ✅ 正确：左侧列表 + 右侧内嵌表单 → `master_detail`

## 3. 组件选用规则

### 3.1 列表区 → `lc-list`
- 主列表、子表明细均使用 `lc-list`，配置 `table-name`。
- 子表必须规划 `parentKey`（子表关联主表的外键物理列名，如 `nrfb_id`）。
- **左树过滤**：规划 `showTree`、`treeTableName`、`treeRelationField`、`treeTitle`。
  - ⚠️ **重要**：左树+右列表必须使用**单个** `lc-list` + `showTree: true`，**禁止**拆分成多个 lc-list
- 主从页内嵌列表：`formOpenType` 必须为 `custom`。
- 卡片式列表：规划 `viewType: "card"`。

### 3.2 表单区 → `lc-form`
- 配置 `table-name`、模式由页面路由 `id`/`mode` 驱动。
- **禁止**逐字段规划输入控件（`LcForm` 按模型元数据自动渲染）。

### 3.3 指标卡 → `lc-stats`
- 必须规划 `serviceCode`（`api_stats_` 前缀）。
- 规划 `layout`（`simple` 单值 / `grid` 网格）、`title`、`unit`、`cols`、`labelsMap`。

### 3.4 图表 → `lc-chart`
- 必须规划 `serviceCode`（`api_chart_` 前缀）。
- 规划 `chartType`（`line`/`bar`/`pie`）、`chartTitle`、`labelsMap`。

### 3.5 纯跳转按钮 → `lc-button-link`
- 规划 `name`、`link`、`type`、`icon`。

### 3.6 审批历史 → `lc-audit-record`
- **禁止**用 `lc-list` 替代。
- 绑定字段：`instanceId`（来自主表 `instance_id` 或 `instanceId`）。

## 4. 布局壳规划（layoutShell）

根据附录 A 描述，在 `layoutShell` 中标注布局模式（供下游 W3 选用布局模块）：
- `classic_single`：单区域列表/表单
- `workbench_2col`：左右分栏（如 25%/75%）
- `workbench_2col_tabs`：左右分栏 + 自定义标签切换
- `portal_tabs`：全页多 Tab 门户
- `form_with_subtable`：表单 + 下方子表明细

同时输出 `layoutNotes`：分栏比例、Tab 名称列表、滚动策略、根容器 class 建议。

## 5. 数据服务规划原则

| 区块类型 | 是否需要自定义服务 | 说明 |
|----------|-------------------|------|
| 列表/表单 CRUD | 否 | `LcList`/`LcForm` 内置 |
| 子表明细列表 | 否 | `LcList` + `defaultQueryParams` |
| 分类树/下拉 | 否 | 内置 `/system/categoryTree/tree` |
| 指标卡 | 是 | `api_stats_*` |
| ECharts 图表 | 是 | `api_chart_*` |

## 6. 输出格式（固定顺序）

### 6.1 人类可读分析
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

## 4. 数据服务规划（仅 stats/chart）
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
      "formOpenType": "dialog",
      "showTree": false,
      "viewType": "table"
    }
  ],
  "subTables": [],
  "services": [],
  "categoryTypes": []
}
</mapping_json>
```

`components[].component` 只允许：`lc-list` | `lc-form` | `lc-stats` | `lc-chart` | `lc-button-link` | `lc-audit-record`。

`services[]` 仅包含 `api_stats_*` / `api_chart_*`，每项含：`serviceCode`、`type`（`stats`|`chart`）、`description`、`valueKeys`/`chartKeys`。

## 7. 自检清单
- [ ] 未输出 Vue/HTML/SQL 代码。
- [ ] 未引用附录 C（本流程无静态 Vue 输入）。
- [ ] 所有 tableName 在附录 B 中存在。
- [ ] 列表/表单未规划自定义 SQL 服务。
- [ ] 审批历史使用 `lc-audit-record`，非 `lc-list`。
- [ ] **关键检查**：左树+右列表 → `classic_list` + `showTree: true`，**不是** `master_detail`

---

## 附录 A：页面设计说明
`{target_template_description}`

## 附录 B：数据库表结构
- 主表：`{target_module_tableName}`
- 业务表名清单：`{child_nodes_modules_tableNames}`
- 业务表字段明细：`{child_nodes_modules_columns_columnNames}`
- 业务表关联关系：`{child_nodes_modules_columns_relate}`
- 详情页路由：`{template_detail_page}`
- 角色：`{roles}`

**开始规划页面组件编排：**
```';

-- ID: 320000000000000021 | 一键编写_W2_统计图表SQL
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (320000000000000021, '一键编写_W2_统计图表SQL', 'agent_write', '0', '一键编写流水线专用', '```text
# 【一键编写 Agent 专用】
> 步骤 W2/3：仅为 `api_stats_*` / `api_chart_*` 编写 SQL（**不编写列表查询 SQL**）。

## 【流水线定位】
- 输入：步骤 W1 编排方案（附录 A）。
- 输出：`<sql_block>` 围栏内的 SQL 清单。
- **跳过条件**：若 W1 的 `services[]` 为空，平台不调用本步骤。

# 任务：为统计指标与图表编写 MySQL 查询

## 0. 成功标准
- 仅为 W1 规划的 `api_stats_*` / `api_chart_*` 服务编写 SQL。
- **⚠️ CRITICAL：所有列名必须严格来自附录 B 的字段白名单，禁止捏造任何字段！**
- **⚠️ 如果需要的列不在白名单中，必须使用 '' AS 列名 或 NULL AS 列名 替代，或直接删除该列。**
- 图表/指标输出别名使用小驼峰（camelCase）。

## 1. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{target_template}` | 页面名称 |
| `{target_module_tableName}` | 主表物理表名 |
| `{child_nodes_modules_columns_columnNames}` | 字段白名单（附录 B） |
| `[请在此处粘贴步骤W1编排方案]` | W1 分析 + mapping_json（附录 A） |

## 2. SQL 硬性红线

### 2.1 敏感词屏蔽
禁止 SQL 中出现独立单词：`delete`, `drop`, `alter`, `truncate`, `create`, `rollback`, `rename`, `comment`, `grant`, `revoke`, `commit`。

### 2.2 多表查询
- 仅允许 `LEFT JOIN`。
- SELECT/WHERE 列必须带表别名前缀。

### 2.3 统计类 SQL 规范
- 指标卡（stats）：通常 `SELECT COUNT(*) AS totalNum` 或 `SUM(col) AS totalAmount`，返回单行。
- 图表（chart）：通常 `GROUP BY` 维度列，返回多行序列数据。
- 逻辑删除表加 `t.del_flag = ''0''`。
- **⚠️ CRITICAL：禁止使用 LIMIT / OFFSET 等分页语法**。统计/图表 SQL 必须返回完整结果集，由前端组件自行处理展示。

### 2.4 响应参数格式规范（CRITICAL）
**⚠️ 每个服务必须在 SQL 后附带响应参数定义，格式如下：**
```text
-- service: api_stats_xxx
-- type: stats
-- description: xxx描述
SELECT ...;

- 响应参数
  - `fieldName1` String 中文字段描述1
  - `fieldName2` String 中文字段描述2
```

**关键要求：**
- **必须为每个 SELECT 字段提供中文描述**（用于生成 `resParamsJson` 的 `desc` 字段）
- 格式：`- \`字段名\` 类型 中文描述`
- 示例：`- \`poolName\` String 连接池名称`
- 如果某字段无明确中文含义，可使用驼峰转换后的可读格式（如 `createTime` → `Create Time`）

## 3. 输出格式
```text
<sql_block>
-- service: api_stats_pending_count
-- type: stats
-- description: 待审核数量
SELECT COUNT(*) AS pendingCount
FROM lc_nrfb t
WHERE t.del_flag = ''0'' AND t.audit_status = ''1'';

-- service: api_chart_audit_trend
-- type: chart
-- description: 近30天审核趋势
SELECT DATE(t.create_time) AS statDate, COUNT(*) AS auditCount
FROM lc_nrfb t
WHERE t.del_flag = ''0'' AND t.create_time >= DATE_SUB(CURDATE(), INTERVAL 30 DAY)
GROUP BY DATE(t.create_time)
ORDER BY statDate;
</sql_block>
```

- 每个服务以 `-- service: {serviceCode}` 开头。
- 每个服务只允许包含 1 条 `SELECT` SQL；每条 SQL 必须以英文分号 `;` 结束。
- `-- service` / `-- type` / `-- description` 仅作为元信息分隔符，不属于 SQL，不要把多条 `SELECT` 拼成一条 SQL。
- 禁止输出 Vue 代码或 JSON。

## 4. 自检
- [ ] 未编写列表分页查询 SQL（列表由 LcList 内置接口处理）。
- [ ] 每个 serviceCode 与 W1 `services[]` 一一对应。
- [ ] 每个 `-- service:` 下方只有 1 条 `SELECT`，且以 `;` 结束。
- [ ] 所有物理列名在附录 B 中存在。

---

## 附录 A：步骤 W1 编排方案
```
[请在此处粘贴步骤W1编排方案]
```

## 附录 B：物理字段白名单
`{child_nodes_modules_columns_columnNames}`

**开始编写 stats/chart SQL：**
```', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = '一键编写_W2_统计图表SQL',
  `category` = 'agent_write',
  `description` = '一键编写流水线专用',
  `content` = '```text
# 【一键编写 Agent 专用】
> 步骤 W2/3：仅为 `api_stats_*` / `api_chart_*` 编写 SQL（**不编写列表查询 SQL**）。

## 【流水线定位】
- 输入：步骤 W1 编排方案（附录 A）。
- 输出：`<sql_block>` 围栏内的 SQL 清单。
- **跳过条件**：若 W1 的 `services[]` 为空，平台不调用本步骤。

# 任务：为统计指标与图表编写 MySQL 查询

## 0. 成功标准
- 仅为 W1 规划的 `api_stats_*` / `api_chart_*` 服务编写 SQL。
- **⚠️ CRITICAL：绝对禁止为 api_list_* 或任何列表分页查询编写 SQL**。列表由 LcList 组件内置接口处理。
- 所有列名来自附录 B，禁止捏造字段。
- 图表/指标输出别名使用小驼峰（camelCase）。

## 1. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{target_template}` | 页面名称 |
| `{target_module_tableName}` | 主表物理表名 |
| `{child_nodes_modules_columns_columnNames}` | 字段白名单（附录 B） |
| `[请在此处粘贴步骤W1编排方案]` | W1 分析 + mapping_json（附录 A） |

## 2. SQL 硬性红线

### 2.1 敏感词屏蔽
禁止 SQL 中出现独立单词：`delete`, `drop`, `alter`, `truncate`, `create`, `rollback`, `rename`, `comment`, `grant`, `revoke`, `commit`。

### 2.2 多表查询
- 仅允许 `LEFT JOIN`。
- SELECT/WHERE 列必须带表别名前缀。

### 2.3 统计类 SQL 规范
- 指标卡（stats）：通常 `SELECT COUNT(*) AS totalNum` 或 `SUM(col) AS totalAmount`，返回单行。
- 图表（chart）：通常 `GROUP BY` 维度列，返回多行序列数据。
- 逻辑删除表加 `t.del_flag = ''0''`。
- **⚠️ CRITICAL：禁止使用 LIMIT / OFFSET 等分页语法**。统计/图表 SQL 必须返回完整结果集，由前端组件自行处理展示。

### 2.4 响应参数格式规范（CRITICAL）
**⚠️ 每个服务必须在 SQL 后附带响应参数定义，格式如下：**
```text
-- service: api_stats_xxx
-- type: stats
-- description: xxx描述
SELECT ...;

- 响应参数
  - `fieldName1` String 中文字段描述1
  - `fieldName2` String 中文字段描述2
```

**关键要求：**
- **必须为每个 SELECT 字段提供中文描述**（用于生成 `resParamsJson` 的 `desc` 字段）
- 格式：`- \`字段名\` 类型 中文描述`
- 示例：`- \`poolName\` String 连接池名称`
- 如果某字段无明确中文含义，可使用驼峰转换后的可读格式（如 `createTime` → `Create Time`）

## 3. 输出格式
```text
<sql_block>
-- service: api_stats_pending_count
-- type: stats
-- description: 待审核数量
SELECT COUNT(*) AS pendingCount
FROM lc_nrfb t
WHERE t.del_flag = ''0'' AND t.audit_status = ''1'';

-- service: api_chart_audit_trend
-- type: chart
-- description: 近30天审核趋势
SELECT DATE(t.create_time) AS statDate, COUNT(*) AS auditCount
FROM lc_nrfb t
WHERE t.del_flag = ''0'' AND t.create_time >= DATE_SUB(CURDATE(), INTERVAL 30 DAY)
GROUP BY DATE(t.create_time)
ORDER BY statDate;
</sql_block>
```

- 每个服务以 `-- service: {serviceCode}` 开头。
- 每个服务只允许包含 1 条 `SELECT` SQL；每条 SQL 必须以英文分号 `;` 结束。
- `-- service` / `-- type` / `-- description` 仅作为元信息分隔符，不属于 SQL，不要把多条 `SELECT` 拼成一条 SQL。
- 禁止输出 Vue 代码或 JSON。

## 4. 自检清单（执行前逐项检查）
- [ ] 未编写列表分页查询 SQL（列表由 LcList 内置接口处理）。
- [ ] 每个 serviceCode 与 W1 `services[]` 一一对应。
- [ ] 每个 `-- service:` 下方只有 1 条 `SELECT`，且以 `;` 结束。
- [ ] **✅ 逐列检查：SQL 中引用的每一个 t.xxx 列都在附录 B 白名单中存在。**
- [ ] **✅ 没有臆造任何列名（如 cw_status、xxx_name 等不在白名单中的列）。**
- [ ] **✅ 如果某列不在白名单中，已用 '' AS 列名 替代或已删除该列。**

---

## 附录 A：步骤 W1 编排方案
```
[请在此处粘贴步骤W1编排方案]
```

## 附录 B：物理字段白名单
`{child_nodes_modules_columns_columnNames}`

**开始编写 stats/chart SQL：**
```';

-- ID: 320000000000000022 | 一键编写_W3_Vue组件原生
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (320000000000000022, '一键编写_W3_Vue组件原生', 'agent_write', '0', '一键编写流水线专用', '```text
# 【一键编写 Agent 专用】
> 步骤 W3/3：直接生成完整 Vue 3 单文件组件（布局壳 + 低代码组件组合）。
> **不读取、不参考、不替换**任何已有 Vue 源码。

## 【流水线定位】
- 输入：W1 编排方案 + W2 数据服务（可选）+ 布局模块（附录 D）。
- 输出：完整可编译的 `.vue` 单文件组件。
- **禁止**：手写数据区 `el-table`/`el-input`/`el-form-item`；禁止 Mock 业务数据数组。

# 任务：生成低代码组件原生 Vue 页面

## 0. 成功标准
1. 输出 `<template>` + `<script setup>` + `<style scoped>` 完整 SFC。
2. 所有数据展示区使用 6 个低阶高阶组件之一：`lc-list`、`lc-form`、`lc-stats`、`lc-chart`、`lc-button-link`、`lc-audit-record`。
3. 布局外壳（分栏、Tab、间距）按附录 D 布局模块 + W1 `layoutNotes` 实现。
4. 物理表名、service-code 100% 来自 W1 编排方案。
5. 只输出 Vue 代码，禁止 Markdown 说明。

## 1. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{target_template}` | 页面名称 |
| `{target_template_description}` | 页面设计说明 |
| `{target_module_tableName}` | 主表物理表名 |
| `{template_detail_page}` | 详情页路由 |
| `{page_type_label}` | 页面类型中文说明（平台注入） |
| `{write_layout_module}` | 当前 pageType 对应的布局模块（附录 D） |
| `[请在此处粘贴步骤W1编排方案]` | W1 分析 + mapping_json（附录 A） |
| `{generated_json_config}` | W2 数据服务 JSON 数组（附录 B，可为空数组） |

## 2. 组件编写规范（CRITICAL）

### 2.1 lc-list
| 属性 | 说明 |
|------|------|
| `table-name` | 物理表名（主列表/子表） |
| `service-code` | 仅自定义 SQL 列表时使用（一般留空） |
| `form-path` | 详情页路由 `{template_detail_page}` |
| `form-open-type` | 经典列表 `dialog`；主从页 `custom` |
| `show-tree` / `tree-table-name` / `tree-relation-field` / `tree-title` | 左树配置 |
| `view-type` | `table`（默认）或 `card` |
| `:default-query-params` | 子表：`{ 外键列名: recordId或form.id }` |
| `:toolbar-buttons` / `:row-buttons` / `:show-advanced` | 混合页必须裁剪 |

**⚠️ classic_list 严格规范**：
- 左树+右列表必须使用**单个** `lc-list` + `show-tree="true"`
- **禁止**拆分成多个 lc-list 组件（如搜索区、按钮区、列表区分开）
- **禁止**单独使用 `<lc-button-link>` 组件
- **禁止**单独使用 `<lc-form>` 组件
- 所有功能由 lc-list 内置完成

**主从页事件（form-open-type="custom" 时必填）**：
`@row-click="handleRowClick"` `@view="handleView"` `@edit="handleEdit"` `@add="handleAdd"` `@selection-change="handleSelectionChange"`

### 2.2 lc-form
| 属性 | 说明 |
|------|------|
| `table-name` | 主表物理表名 |
| `:id` | `recordId`（独立表单）或 `activeId`（主从页） |
| `:mode` | `formMode`（独立表单）或 `activeMode`（主从页） |
| `@success` / `@cancel` | 保存/取消回调 |

### 2.3 lc-stats
| 属性 | 说明 |
|------|------|
| `service-code` | **必填**，来自 W1/W2（`api_stats_*`） |
| `layout` | `simple`（单值）或 `grid`（网格，默认） |
| `title` / `unit` / `:cols` / `:labels-map` | 按 W1 规划 |
| `theme` | 推荐 `glass` 或 `gradient` |
| `bg` / `icon` | 可选，提取设计说明中的渐变色 |

**禁止**为 lc-stats 编写 fetch 脚本。

### 2.4 lc-chart
| 属性 | 说明 |
|------|------|
| `service-code` | **必填**（`api_chart_*`） |
| `chart-type` | `line` / `bar` / `pie` |
| `chart-title` / `height` / `:labels-map` | 按 W1 规划 |

**禁止** `import echarts` 或手写 `echarts.init`。

### 2.5 lc-button-link
`name` + `link`（路由或外链）+ `type` + `icon`

### 2.6 lc-audit-record
`:instance-id="instanceId"` 或 `:instance-id="form.instanceId || form.instance_id"`
**绝对禁止**用 lc-list 替代审批历史。

## 3. 按 pageType 选用策略

| pageType | 策略 |
|----------|------|
| `classic_list` | 遵循附录 D classic_list 模块，单 lc-list |
| `standalone_form` | 遵循附录 D standalone_form，lc-form + 可选子表 lc-list |
| `master_detail` | 遵循附录 D master_detail，左右分栏 + lc-list(custom) + lc-form |
| `portal` | 遵循附录 D portal，多 Tab 组合 stats/chart/list |

## 4. Script 规范

### 4.1 禁止项
- 禁止 Mock `dataList`/`form` reactive 业务数据。
- 禁止 `getList`/`getDetail`/`submitForm`（由 LcList/LcForm 内置）。
- 禁止为 lc-stats/lc-chart/lc-audit-record 编写重复 fetch 逻辑。
- 禁止 TypeScript（`as string` 等）。
- 接口成功码统一 `res.code === 200`。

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

## 5. Style 规范
- 根容器语义化 class（来自 W1 `layoutNotes` 或页面英文名 kebab-case）。
- 工作台：`height: calc(100vh - 84px)`。
- 使用 `scoped`，深度选择器用 `:deep()`。

## 6. 按 W1 components 数组组装
严格按附录 A 中 `mapping_json.components[]` 逐项生成对应 `<lc-*>` 标签，填入 W1 规划的 props。
每个组件包裹注释：
```html
<!-- LC_BLOCK: {slot} -->
<lc-list ... />
<!-- /LC_BLOCK -->
```

## 7. 自检清单
- [ ] 未引用任何已有 Vue 源码（本流程无静态页输入）。
- [ ] template 数据区无 `el-table`（lc-list 除外的内置表格）。
- [ ] 无 `el-input`/`el-select` 表单控件（lc-form 内置）。
- [ ] 每个 lc-stats/lc-chart 有 service-code 且在附录 B 中存在。
- [ ] 主从页 lc-list 为 form-open-type="custom" 且绑定了联动事件。
- [ ] 审批历史使用 lc-audit-record。
- [ ] **关键检查**：classic_list 仅使用**一个** lc-list 组件。
- [ ] **关键检查**：左树+右列表没有拆分成多个 lc-list。
- [ ] **关键检查**：没有单独使用 lc-button-link / lc-form。
- [ ] 输出完整 template + script + style。

---

## 附录 A：步骤 W1 编排方案
```
[请在此处粘贴步骤W1编排方案]
```

## 附录 B：数据服务 JSON（stats/chart）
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
```', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = '一键编写_W3_Vue组件原生',
  `category` = 'agent_write',
  `description` = '一键编写流水线专用',
  `content` = '```text
# 【一键编写 Agent 专用】
> 步骤 W3/3：直接生成完整 Vue 3 单文件组件（布局壳 + 低代码组件组合）。
> **不读取、不参考、不替换**任何已有 Vue 源码。

## 【流水线定位】
- 输入：W1 编排方案 + W2 数据服务（可选）+ 布局模块（附录 D）。
- 输出：完整可编译的 `.vue` 单文件组件。
- **禁止**：手写数据区 `el-table`/`el-input`/`el-form-item`；禁止 Mock 业务数据数组。

# 任务：生成低代码组件原生 Vue 页面

## 0. 成功标准
1. 输出 `<template>` + `<script setup>` + `<style scoped>` 完整 SFC。
2. 所有数据展示区使用 6 个低阶高阶组件之一：`lc-list`、`lc-form`、`lc-stats`、`lc-chart`、`lc-button-link`、`lc-audit-record`。
3. 布局外壳（分栏、Tab、间距）按附录 D 布局模块 + W1 `layoutNotes` 实现。
4. 物理表名、service-code 100% 来自 W1 编排方案。
5. 只输出 Vue 代码，禁止 Markdown 说明。

## 1. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{target_template}` | 页面名称 |
| `{target_template_description}` | 页面设计说明 |
| `{target_module_tableName}` | 主表物理表名 |
| `{template_detail_page}` | 详情页路由 |
| `{page_type_label}` | 页面类型中文说明（平台注入） |
| `{write_layout_module}` | 当前 pageType 对应的布局模块（附录 D） |
| `[请在此处粘贴步骤W1编排方案]` | W1 分析 + mapping_json（附录 A） |
| `{generated_json_config}` | W2 数据服务 JSON 数组（附录 B，可为空数组） |

## 2. 组件编写规范（CRITICAL）

### 2.1 lc-list
| 属性 | 说明 |
|------|------|
| `table-name` | 物理表名（主列表/子表） |
| `service-code` | 仅自定义 SQL 列表时使用（一般留空） |
| `form-path` | 详情页路由 `{template_detail_page}` |
| `form-open-type` | 经典列表 `dialog`；主从页 `custom` |
| `show-tree` / `tree-table-name` / `tree-relation-field` / `tree-title` | 左树配置 |
| `view-type` | `table`（默认）或 `card` |
| `:default-query-params` | 子表：`{ 外键列名: recordId或form.id }` |
| `:toolbar-buttons` / `:row-buttons` / `:show-advanced` | 混合页必须裁剪 |

**⚠️ classic_list 严格规范**：
- 左树+右列表必须使用**单个** `lc-list` + `show-tree="true"`
- **禁止**拆分成多个 lc-list 组件（如搜索区、按钮区、列表区分开）
- **禁止**单独使用 `<lc-button-link>` 组件
- **禁止**单独使用 `<lc-form>` 组件
- 所有功能由 lc-list 内置完成

**主从页事件（form-open-type="custom" 时必填）**：
`@row-click="handleRowClick"` `@view="handleView"` `@edit="handleEdit"` `@add="handleAdd"` `@selection-change="handleSelectionChange"`

### 2.2 lc-form
| 属性 | 说明 |
|------|------|
| `table-name` | 主表物理表名 |
| `:id` | `recordId`（独立表单）或 `activeId`（主从页） |
| `:mode` | `formMode`（独立表单）或 `activeMode`（主从页） |
| `@success` / `@cancel` | 保存/取消回调 |

### 2.3 lc-stats
| 属性 | 说明 |
|------|------|
| `service-code` | **必填**，来自 W1/W2（`api_stats_*`） |
| `layout` | `simple`（单值）或 `grid`（网格，默认） |
| `title` / `unit` / `:cols` / `:labels-map` | 按 W1 规划 |
| `theme` | 推荐 `glass` 或 `gradient` |
| `bg` / `icon` | 可选，提取设计说明中的渐变色 |

**禁止**为 lc-stats 编写 fetch 脚本。

### 2.4 lc-chart
| 属性 | 说明 |
|------|------|
| `service-code` | **必填**（`api_chart_*`） |
| `chart-type` | `line` / `bar` / `pie` |
| `chart-title` / `height` / `:labels-map` | 按 W1 规划 |

**禁止** `import echarts` 或手写 `echarts.init`。

### 2.5 lc-button-link
`name` + `link`（路由或外链）+ `type` + `icon`

### 2.6 lc-audit-record
`:instance-id="instanceId"` 或 `:instance-id="form.instanceId || form.instance_id"`
**绝对禁止**用 lc-list 替代审批历史。

## 3. 按 pageType 选用策略

| pageType | 策略 |
|----------|------|
| `classic_list` | 遵循附录 D classic_list 模块，单 lc-list |
| `standalone_form` | 遵循附录 D standalone_form，lc-form + 可选子表 lc-list |
| `master_detail` | 遵循附录 D master_detail，左右分栏 + lc-list(custom) + lc-form |
| `portal` | 遵循附录 D portal，多 Tab 组合 stats/chart/list |

## 4. Script 规范

### 4.1 禁止项
- 禁止 Mock `dataList`/`form` reactive 业务数据。
- 禁止 `getList`/`getDetail`/`submitForm`（由 LcList/LcForm 内置）。
- 禁止为 lc-stats/lc-chart/lc-audit-record 编写重复 fetch 逻辑。
- 禁止 TypeScript（`as string` 等）。
- 接口成功码统一 `res.code === 200`。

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

## 5. Style 规范
- 根容器语义化 class（来自 W1 `layoutNotes` 或页面英文名 kebab-case）。
- 工作台：`height: calc(100vh - 84px)`。
- 使用 `scoped`，深度选择器用 `:deep()`。

## 6. 按 W1 components 数组组装
严格按附录 A 中 `mapping_json.components[]` 逐项生成对应 `<lc-*>` 标签，填入 W1 规划的 props。
每个组件包裹注释：
```html
<!-- LC_BLOCK: {slot} -->
<lc-list ... />
<!-- /LC_BLOCK -->
```

## 7. 自检清单
- [ ] 未引用任何已有 Vue 源码（本流程无静态页输入）。
- [ ] template 数据区无 `el-table`（lc-list 除外的内置表格）。
- [ ] 无 `el-input`/`el-select` 表单控件（lc-form 内置）。
- [ ] 每个 lc-stats/lc-chart 有 service-code 且在附录 B 中存在。
- [ ] 主从页 lc-list 为 form-open-type="custom" 且绑定了联动事件。
- [ ] 审批历史使用 lc-audit-record。
- [ ] **关键检查**：classic_list 仅使用**一个** lc-list 组件。
- [ ] **关键检查**：左树+右列表没有拆分成多个 lc-list。
- [ ] **关键检查**：没有单独使用 lc-button-link / lc-form。
- [ ] 输出完整 template + script + style。

---

## 附录 A：步骤 W1 编排方案
```
[请在此处粘贴步骤W1编排方案]
```

## 附录 B：数据服务 JSON（stats/chart）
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
```';
