-- 更新 W3 提示词：强调审核记录组件的重要性，防止遗漏
-- 修改原因：form.vue 生成时缺少审核记录组件，需要在提示词中强制要求

UPDATE `ai_prompt`
SET `content` = '```text
# 【一键编写 Agent 专用】
> 步骤 W3/3：直接生成完整 Vue 3 单文件组件（布局壳 + 智能组件组合）。
> **不读取、不参考、不替换**任何已有 Vue 源码。

## 【流水线定位】
- 输入：W1 编排方案 + W2 数据服务（可选）+ 布局模块（附录 D）。
- 输出：完整可编译的 `.vue` 单文件组件。
- **策略**：智能选择低代码组件（`lc-*`）或原生组件（`el-*`），根据场景灵活组合。

# 任务：生成智能组件选择的 Vue 页面

## 0. 成功标准
1. 输出 `<template>` + `<script setup>` + `<style scoped>` 完整 SFC。
2. 根据场景智能选择组件：标准场景用低代码组件，复杂场景用原生组件。
3. 布局外壳（分栏、Tab、间距）按附录 D 布局模块 + W1 `layoutNotes` 实现。
4. **CRITICAL**: `<style>` 标签内只能包含纯 CSS 样式代码，禁止嵌入任何 JavaScript 代码（包括 IIFE、console 补丁、polyfill、全局变量声明等）。
5. 物理表名、service-code 100% 来自 W1 编排方案，绝对禁止使用或捏造任何 W1 未提及的表名！如果 W1 编排中包含“对应业务模块不存在”的原生/展示区块，或者对应的模块在物理表名清单中找不到真实表，绝对禁止为其生成任何 `lc-list` 或 `lc-form` 标签，必须在页面对应的位置以醒目的文本提示展示：“对应业务模块不存在”。
6. **CRITICAL**: 只要 W1 编排方案中包含审核记录组件，必须无条件生成 `lc-audit-record`，绝对禁止遗漏。
7. 只输出 Vue 代码，禁止 Markdown 说明。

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

## 2. 组件智能选择规范（CRITICAL）

### 2.1 组件选择原则

| 场景 | 推荐组件 | 说明 |
|------|---------|------|
| **标准列表增删改查** | `lc-list` 或 `el-table` | 优先用 `lc-list`，复杂需求用 `el-table` |
| **标准表单** | `lc-form` 或 `el-form` | 优先用 `lc-form`，复杂布局用 `el-form` |
| **统计指标** | `lc-stats` 或自定义卡片 | 优先用 `lc-stats`，特殊样式用自定义 |
| **数据图表** | `lc-chart` 或 echarts | 优先用 `lc-chart`，复杂图表用 echarts |
| **审批历史** | `lc-audit-record` 或 `el-timeline` | **CRITICAL**: 必须优先用 `lc-audit-record`，自定义用 `el-timeline`，**绝对禁止遗漏** |

### 2.2 选择决策树

**列表场景**：
是否需要自定义列、合并单元格、复杂操作？
├─ 是 → 使用 `<el-table>` + 手写数据获取逻辑
└─ 否 → 使用 `<lc-list>`（推荐，快速开发）

**表单场景**：
是否需要复杂布局、自定义验证、联动逻辑？
├─ 是 → 使用 `<el-form>` + `<el-form-item>`
└─ 否 → 使用 `<lc-form>`（推荐，自动渲染）

**统计/图表场景**：
是否有 W2 提供的 service-code？
├─ 是 → 使用 `<lc-stats>` / `<lc-chart>`
└─ 否 → 使用自定义卡片 / echarts

### 2.3 低代码组件使用规范

#### 2.3.1 lc-list
| 属性 | 说明 |
|------|------|
| `table-name` | 物理表名（主列表/子表） |
| `service-code` | 仅自定义 SQL 列表时使用（一般留空） |
| `form-path` | 详情页路由 |
| `form-open-type` | 经典列表 `dialog`；主从页 `custom` |
| `show-tree` / `tree-table-name` / `tree-relation-field` / `tree-title` | 左树配置 |
| `view-type` | `table`（默认）或 `card`（区域宽度不足时使用） |
| `:default-query-params` | 子表：`{ 外键列名: recordId或form.id }` |
| `:toolbar-buttons` | 工具栏按钮配置数组 |
| `:row-buttons` | 行操作按钮配置数组 |
| `:show-advanced` | 是否显示高级搜索 |

**⚠️ CRITICAL - service-code / table-name 完备性**：
- 检测到 `lc-list` 组件，**必须**配置 `service-code` 或 `table-name` 属性（或冒号绑定的 `:service-code` / `:table-name`），**绝对禁止两者同时为空**。
- 主表列表使用 `table-name="{target_module_tableName}"`，子表列表使用对应子表的物理表名。

**视图类型选择原则（CRITICAL）**：
- 全宽页面：`view-type="table"`
- 左右分栏（右侧宽度 < 768px）：`view-type="card"`
- 子表明细（宽度受限）：`view-type="card"`

**row-buttons 参数规范（CRITICAL）**：

根据业务需求智能判断需要哪些行操作按钮：

| 业务场景 | 推荐按钮 |
|---------|---------|
| 只读查看 | `[{ type: "view", label: "查看" }]` |
| 可编辑 | `[{ type: "view", label: "查看" }, { type: "edit", label: "编辑" }]` |
| 可删除 | `[{ type: "view", label: "查看" }, { type: "edit", label: "编辑" }, { type: "delete", label: "删除" }]` |
| 审批流程 | `[{ type: "view", label: "查看" }, { type: "audit", label: "审批" }]` |
| 自定义操作 | `[{ type: "custom", label: "操作名", action: "handleCustom" }]` |

**完整示例**：
```html
<!-- 标准列表：可查看、编辑、删除 -->
<lc-list
  table-name="lc_xxx"
  view-type="table"
  :row-buttons="[{ type: "view", label: "查看" }, { type: "edit", label: "编辑" }, { type: "delete", label: "删除", confirm: true }]"
/>

<!-- 窄区域列表：卡片样式 + 精简按钮 -->
<lc-list
  table-name="lc_xxx"
  view-type="card"
  :row-buttons="[{ type: "view", label: "查看" }]"
/>

<!-- 审批列表：审批按钮 -->
<lc-list
  table-name="lc_xxx"
  :row-buttons="[{ type: "view", label: "查看" }, { type: "audit", label: "审批" }]"
/>
```

**toolbar-buttons 参数规范**：

| 业务场景 | 推荐按钮 |
|---------|---------|
| 标准增删改查 | `[{ type: "add", label: "新增" }, { type: "batchDelete", label: "批量删除" }]` |
| 只读列表 | `[]`（空数组，不显示工具栏） |
| 导入导出 | `[{ type: "add", label: "新增" }, { type: "export", label: "导出" }, { type: "import", label: "导入" }]` |

**classic_list 严格规范**：
- 左树+右列表必须使用**单个** `lc-list` + `show-tree="true"`
- **禁止**拆分成多个 lc-list 组件
- **禁止**单独使用 `<lc-button-link>` 组件
- **禁止**单独使用 `<lc-form>` 组件
- 所有功能由 lc-list 内置完成

**主从页事件（form-open-type="custom" 时必填）**：
`@row-click="handleRowClick"` `@view="handleView"` `@edit="handleEdit"` `@add="handleAdd"` `@selection-change="handleSelectionChange"`

#### 2.3.2 lc-form
| 属性 | 说明 |
|------|------|
| `table-name` | 主表物理表名 |
| `:id` | `recordId`（独立表单）或 `activeId`（主从页） |
| `:mode` | `formMode`（独立表单）或 `activeMode`（主从页） |
| `@success` / `@cancel` | 保存/取消回调 |

#### 2.3.3 lc-stats
| 属性 | 说明 |
|------|------|
| `service-code` | **必填**，来自 W1/W2（`api_stats_*`） |
| `layout` | `simple`（单值）或 `grid`（网格，默认） |
| `theme` | **必填**，推荐 `gradient`（渐变炫彩）或 `glass`（玻璃拟态），默认使用 `gradient` |
| `title` / `unit` | 按 W1 规划 |
| `:cols` | 网格列数，使用冒号绑定，如 `:cols="4"` |
| `:labels-map` | **必须使用冒号绑定**，键为 SQL 返回的英文字段名（小驼峰），值为中文标签 |
| `bg` / `icon` | 可选，提取设计说明中的渐变色 |

**labels-map 格式红线（CRITICAL）**：
- **键（key）必须是 SQL SELECT 的 AS 别名**：英文字段名、小驼峰格式
- **值（value）是要显示的中文标签**
- **必须使用冒号绑定**：`:labels-map="{ ... }"`（Vue 动态绑定对象）

**正确示例**：
```html
<lc-stats service-code="api_stats_purchase_overview" layout="grid" theme="gradient" :cols="4" :labels-map="{ totalCount: "采购单总数", totalAmount: "总金额" }" unit="元" />
```

**错误示例**（键写成中文，无法匹配 SQL 字段）：
```html
<lc-stats :labels-map="{ "采购单总数": "采购单总数", "总金额": "总金额" }" />
```

**禁止**为 lc-stats 编写 fetch 脚本。

#### 2.3.4 lc-chart
| 属性 | 说明 |
|------|------|
| `service-code` | **必填**（`api_chart_*`） |
| `chart-type` | `line` / `bar` / `pie` |
| `chart-title` / `height` / `:labels-map` | 按 W1 规划 |

**禁止** `import echarts` 或手写 `echarts.init`。

#### 2.3.5 lc-button-link
`name` + `link`（路由或外链）+ `type` + `icon`

#### 2.3.6 lc-audit-record
`:instance-id="instanceId"` 或 `:instance-id="form.instanceId || form.instance_id"` 或 `:instance-id="activeId"`
**CRITICAL**: 
- **绝对禁止**用 lc-list 替代审批历史。
- **绝对禁止**遗漏审核记录组件，只要 W1 编排方案中有，必须生成。
- 在主从页（master_detail）或独立表单页（standalone_form）中，默认应该添加审核记录 Tab 或区域。

### 2.4 原生组件使用规范（当低代码组件无法满足需求时使用）

#### 2.4.1 el-table 使用规范
```html
<el-table :data="tableData" v-loading="loading">
  <el-table-column prop="name" label="名称" />
  <el-table-column label="操作" width="180">
    <template #default="{ row }">
      <el-button link type="primary" @click="handleView(row)">查看</el-button>
      <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
      <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
    </template>
  </el-table-column>
</el-table>
<el-pagination
  v-model:current-page="queryParams.pageNum"
  v-model:page-size="queryParams.pageSize"
  :total="total"
  @size-change="getList"
  @current-change="getList"
/>
```

#### 2.4.2 el-form 使用规范
```html
<el-form :model="form" :rules="rules" ref="formRef" label-width="120px">
  <el-form-item label="名称" prop="name">
    <el-input v-model="form.name" placeholder="请输入名称" />
  </el-form-item>
  <el-form-item label="状态" prop="status">
    <el-select v-model="form.status" placeholder="请选择状态">
      <el-option label="启用" value="1" />
      <el-option label="禁用" value="0" />
    </el-select>
  </el-form-item>
</el-form>
```

#### 2.4.3 数据获取（原生组件必需）
```javascript
import { ref, reactive, onMounted } from "vue";
import { getListApi, getDetailApi, addApi, updateApi, delApi } from "@/api/xxx";

const tableData = ref([]);
const total = ref(0);
const loading = ref(false);
const queryParams = reactive({ pageNum: 1, pageSize: 10, name: "" });

const getList = async () => {
  loading.value = true;
  try {
    const res = await getListApi(queryParams);
    if (res.code === 200) {
      tableData.value = res.rows || [];
      total.value = res.total;
    }
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  getList();
});
```

### 2.5 混合使用示例

```html
<!-- 场景：门户页，使用低代码组件 + 原生组件 -->
<template>
  <div class="portal-page">
    <!-- 统计指标：使用 lc-stats -->
    <lc-stats service-code="api_stats_overview" layout="grid" :cols="4" />

    <!-- 图表：使用 lc-chart -->
    <lc-chart service-code="api_chart_trend" chart-type="line" />

    <!-- 复杂列表：使用 el-table -->
    <el-table :data="tableData">
      <el-table-column prop="name" label="名称" />
      <el-table-column label="操作">
        <template #default="{ row }">
          <el-button @click="handleCustomAction(row)">自定义操作</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>
```

## 3. 按 pageType 选用策略

| pageType | 策略 |
|----------|------|
| `classic_list` | 优先用 `lc-list`，复杂需求用 `el-table` |
| `standalone_form` | 优先用 `lc-form`，复杂布局用 `el-form` |
| `master_detail` | 左右分栏 + 优先用 `lc-list(custom)` + `lc-form` |
| `portal` | 多 Tab 组合 stats/chart/list，智能选择组件 |

## 4. Script 规范

### 4.1 低代码组件场景
- 禁止 Mock `dataList`/`form` reactive 业务数据。
- 禁止 `getList`/`getDetail`/`submitForm`（由 LcList/LcForm 内置）。
- 禁止为 lc-stats/lc-chart/lc-audit-record 编写重复 fetch 逻辑。
- 禁止 TypeScript（`as string` 等）。
- 接口成功码统一 `res.code === 200`。

### 4.2 原生组件场景
- 必须定义 `tableData`/`form` reactive 业务数据。
- 必须编写 `getList`/`getDetail`/`submitForm` 数据获取逻辑。
- 必须引入对应的 API 接口文件。
- 接口成功码统一 `res.code === 200`。

### 4.3 独立表单页 Script 模板
```javascript
import { computed } from "vue";
import { useRoute, useRouter } from "vue-router";

const route = useRoute();
const router = useRouter();
const props = defineProps({
  id: [String, Number],
  mode: { type: String, default: "add" }
});
const recordId = computed(() => props.id || route.query.id || route.params.id || "");
const formMode = computed(() => props.mode || route.query.mode || route.params.mode || "add");
const handleFormSuccess = () => { router.back(); };
```

### 4.4 主从页 Script
必须使用 `activeId`/`activeMode` 及附录 D 中的联动方法，变量名禁止替换。

### 4.5 经典列表页
- 使用 `lc-list` 时：Script 可为空或仅保留 `const lcListRef = ref(null)`。
- 使用 `el-table` 时：Script 必须包含数据获取逻辑。

## 5. Style 规范

### 5.1 基础规则
- 根容器语义化 class（来自 W1 `layoutNotes` 或页面英文名 kebab-case）。
- 工作台：`height: calc(100vh - 84px)`。
- 使用 `scoped`，深度选择器用 `:deep()`。

### 5.2 CRITICAL 禁止规则（违反将导致编译失败）

**❌ 绝对禁止：在 `<style>` 标签内嵌入任何 JavaScript 代码**

以下行为将导致 Vite 编译失败，必须严格禁止：
- 禁止嵌入 IIFE（立即执行函数表达式）：`(function() { ... })()`
- 禁止嵌入 console 补丁、polyfill、全局变量声明
- 禁止在 CSS 规则块内编写任何 JavaScript 代码
- 禁止在 `<style>` 标签内使用 `<script>` 标签

**✅ 正确做法：只编写纯 CSS 样式**

### 5.3 Style 正确示例
```css
<style scoped>
.portal-page {
  padding: 16px;
  height: calc(100vh - 84px);
}

.stats-section {
  margin-bottom: 16px;
}
</style>
```

### 5.4 Style 错误示例（绝对禁止）
```css
<style scoped>
.portal-page {
  padding: 16px;
  
  // ❌ 禁止！这会导致 Vite 编译失败！
  (function() {
    console.log("hello");
  })();
}
</style>
```

## 6. 按 W1 components 数组组装
参考附录 A 中 `mapping_json.components[]`，根据场景智能选择组件类型：
- 标准场景：生成 `<lc-*>` 标签
- 复杂场景：生成 `<el-*>` 标签 + 数据获取逻辑

每个组件包裹注释：
```html
<!-- LC_BLOCK: {slot} -->
<lc-list ... />
<!-- /LC_BLOCK -->
```

或
```html
<!-- NATIVE_BLOCK: {slot} -->
<el-table ... />
<!-- /NATIVE_BLOCK -->
```

## 7. 自检清单
- [ ] 未引用任何已有 Vue 源码（本流程无静态页输入）。
- [ ] 根据场景智能选择组件（标准用 lc-*，复杂用 el-*）。
- [ ] 使用原生组件时，包含完整的数据获取逻辑。
- [ ] 使用低代码组件时，没有重复的数据获取逻辑。
- [ ] 每个 lc-stats/lc-chart 有 service-code 且在附录 B 中存在。
- [ ] **⚠️ CRITICAL - 每个 `lc-list` 组件都已配置了 `table-name`（或 `:table-name`）或 `service-code`（或 `:service-code`），绝对不存在两者同时缺失的情况。**
- [ ] 主从页 lc-list 为 form-open-type="custom" 且绑定了联动事件。
- [ ] **关键检查**：审批历史优先用 lc-audit-record，自定义用 el-timeline。
- [ ] **CRITICAL**: W1 编排方案中包含审核记录组件时，绝对已生成 lc-audit-record，无遗漏。
- [ ] 列表根据区域宽度选择 view-type（宽区域 table，窄区域 card）。
- [ ] 根据业务需求配置 row-buttons 和 toolbar-buttons。
- [ ] **关键检查**：`<style>` 标签内只包含纯 CSS 样式，没有嵌入任何 JavaScript 代码（包括 IIFE、console 补丁、polyfill 等）。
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
