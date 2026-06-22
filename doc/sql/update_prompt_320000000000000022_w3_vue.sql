-- 更新W3提示词：加强classic_list规范，禁止拆分成多个组件
-- ID: 320000000000000022 | 一键编写_W3_Vue组件原生

UPDATE `ai_prompt` 
SET `content` = '```text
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
| `{target_node_detail_templates}` | 详情页路由 |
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
| `form-path` | 详情页路由 `{target_node_detail_templates}` |
| `form-open-type` | 默认使用 `dialog`。仅当该列表需要联动当前页面的其他表单（如左侧列表点击，右侧 lc-form 回显/编辑）时，才配置为 `custom`；如果页面上没有承载该列表联动编辑的 `lc-form`，则**必须**使用 `dialog`（以启用内置弹窗表单编辑/查看）。 |
| `show-tree` / `tree-table-name` / `tree-relation-field` / `tree-title` | 左树配置 |
| `view-type` | `table`（默认）或 `card` |
| `:default-query-params` | 子表：`{ 外键列名: recordId或form.id }` |
| `:toolbar-buttons` / `:row-buttons` / `:show-advanced` | 混合页必须裁剪。对于需要编辑和查看的列表，行操作按钮 `:row-buttons` 默认**必须**包含 `'view'`（查看）、`'edit'`（编辑）、`'delete'`（删除），配置为 `['view', 'edit', 'delete']`。 |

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
```'
WHERE `id` = 320000000000000022;
