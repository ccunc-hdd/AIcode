```text
# 任务：生成一个可直接编译运行的 Vue 3 文件。

## 0. 成功标准（交付前必须自检）
1. 代码复制到项目中**零报错**，可直接运行。
2. **所有数据展示区**（指标卡/表格/图表/表单/下拉/查询区/树形控件等）必须被 `<!-- LC_DYNAMIC_START: ... -->` 和 `<!-- LC_DYNAMIC_END -->` 包裹，并添加 `data-lc-*` 属性（见第6节）。
3. **【最高优先级】表名与字段名 100% 来自附录 A 白名单**（见第 1.1 节）：`form`/`queryParams`/`el-table-column prop`/`v-model`/`rules` 键名必须与方括号 `[]` 内的物理列名完全一致，**禁止**使用白名单以外的表或字段。
4. **所有按钮都有响应**：弹窗、路由跳转或执行方法（至少一种）。
5. **无占位符**（如 `// TODO`）、无多余解释，所有交互都有最小实现。
6. **每个区块都填充丰富模拟数据**，保证演示效果。
7. **交付前逐字段核对**：每个 `prop`/`v-model` 都能在附录 A 中找到对应的 `[列名,类型]`，否则视为不合格。
8. **增删改及弹窗关闭后必须刷新数据**：新增、修改、删除、批量删除、导入、弹窗表单保存成功后，以及**任意 `el-dialog` 关闭后**（保存成功、取消、点 X、遮罩关闭），必须重新加载列表/详情/统计等相关数据，禁止仅提示成功或仅关闭弹窗却不刷新界面。
9. **【CRITICAL】专用可视化必须调用真实组件/库，禁止用 Vue/CSS 假实现**：设计说明出现图表、日历、甘特、地图、流程图等专用可视化时，必须按第 2.1 节映射表调用对应库或平台组件（ECharts / FullCalendar / dhtmlx-gantt·LcGantt / VueAMap / VueFlow 等），**禁止**用 `div`/`el-progress`/`el-slider`/`el-table`/`el-timeline`/纯 CSS 条形或格子**模拟**其外观与交互。
10. **【CRITICAL】工作流开关**：若 `{module_comment}` 含「是否已启用工作流：已启用」，必须按第 2.2 节使用平台工作流组件（`LcAuditRecord` / `LcFlowChart`）并接入 `audit_status`；**禁止**用假时间线/假审批记录冒充。未启用则**禁止**强行塞入工作流 UI。

## 1. 输入参数（调用方注入，运行时替换占位符）
| 占位符 | 含义 | 类型 | 缺省处理 |
|---|---|---|---|
| `{web_info}` | 业务域/系统名 | 字符串 | 用页面名兜底 |
| `{target_node}` | 菜单/业务节点名 | 字符串 | 必填 |
| `{target_node_modules}` | 该节点下所有模块名 | 字符串数组 | 必填 |
| `{target_module}` | 当前页面所属模块名 | 字符串 | 有则必填 |
| `{target_module_tableName}` | 当前页面主表物理表名 | 字符串 | 有则必填，表单/列表默认主表 |
| `{module_comment}` | 模型描述；末尾含「是否已启用工作流：已启用/未启用」 | 字符串 | 无则视为未启用工作流 |
| `{target_template}` | 当前页面名 | 字符串 | 必填 |
| `{target_template_description}` | 页面详细设计说明 | Markdown | 必填 |
| `{template_detail_page}` | 详情操作页的路由 | 字符串 | 必填（作为跳转目标） |

> **表/字段白名单只注入一次**：物理表白名单、表名清单、关联说明分别见文末附录 A/B/C（`child_nodes_modules_columns_columnNames` / `child_nodes_modules_tableNames` / `child_nodes_modules_columns_relate`）。正文勿再写同语义的 `{target_node_modules_*}` 注入槽，否则替换后内容重复。

### 1.1 物理表白名单红线（CRITICAL - 为后续「一键转动态」字段匹配做准备）

**唯一权威来源**：附录 A 
格式示例：
`- **采购申请单(lc_cgsqd)**：申请标题[cgsq_bt,文本]、采购类型[category_id,级联选择器]、紧急级别[jxjb,选项]、...`

**解析规则**：
- 括号 `()` 内为**物理表名**（如 `lc_cgsqd`），仅允许使用附录 A/B 中出现的表名。
- 方括号 `[]` 内第一个逗号前为**物理列名**（如 `cgsq_bt`、`category_id`、`title`），这是 `v-model`/`prop`/`queryParams`/`form` 键名的**唯一合法取值**。
- 方括号内类型说明（如「级联选择器」「相关字段」）决定控件选型，**不得据此发明新的英文字段名**。

**硬性禁止（常见导致一键转换字段匹配失败）**：
| 禁止行为 | 错误示例 | 正确示例（须在附录 A 中存在） |
|---|---|---|
| 臆造语义化英文字段 | `applicationTitle`、`purchaseType`、`itemCode` | `cgsq_bt`、`category_id`、`title` |
| 臆造不存在的表 | `lc_purchase`、`lc_order_item` | `lc_cgsqd`、`lc_wpmx` |
| 用中文注释代替列名 | `v-model="form.申请标题"` | `v-model="form.cgsq_bt"` |
| 字段转驼峰 | `cgsqBt`、`categoryId` | `cgsq_bt`、`category_id` |
| Mock 分类编码 | `data-lc-category-type="purchase_type"` | `data-lc-category-type="lc_cgsqd_category_id"` |

**主表与关联表**：
- 列表页/表单页的主数据表优先使用 `{target_module_tableName}`（附录 A 中必须存在）。
- 仅当附录 A 中某字段类型为「相关字段」或附录 C 明确列出时，才可在 `data-lc-table` 中引用关联表（如 `sys_user`、`lc_wpmx`）。
- 跨表展示列仍必须使用**该表在附录 A 中声明的物理列名**，禁止自造关联展示字段。

> 若附录 A 中列名为下划线格式（如 `cgsq_bt`），**严格使用下划线，禁止转驼峰**。若列名为短拼音列名（如 `title`、`wpmc`），**原样使用，禁止替换为 itemCode/itemName 等英文名**。

## 2. 技术栈（只允许以下依赖）
- Vue 3 `<script setup>` 组合式 API
- Element Plus
- ECharts（折线/柱状/饼图等；可用平台 `<LcChart>`）
- `@fullcalendar/vue3` / 平台 `<LcCalendar>`（日历）
- `dhtmlx-gantt` / 平台 `<LcGantt>`（甘特图）
- `@vuemap/vue-amap`（地图）
- `@vue-flow/core` + `@vue-flow/background` / `controls` / `minimap`（流程/拓扑图）
- Font Awesome（区块标题）、Element Plus 图标（`el-icon-xxx`）

### 2.1 专用可视化强制映射（CRITICAL — 需求命中即必须用真库）

设计说明 `{target_template_description}` 出现下表「触发词」时，**必须**使用「强制实现」列，禁止 CSS/HTML 假实现。

| 类型 | 触发词（命中任一） | 强制实现（二选一优先平台组件） | 禁止的假实现 |
|---|---|---|---|
| 图表 | 图表、ECharts、折线图、柱状图、饼图、趋势图、统计图 | `echarts.init` 或 `<LcChart>` | 纯 `div`/`el-progress` 拼「图」、假 SVG 手绘 |
| 日历 | 日历、日程、排期日历、FullCalendar、月视图/周视图日历 | `<FullCalendar>` 或 `<LcCalendar>` | `el-calendar` 外再叠一堆假事件格子冒充完整日历应用；纯 CSS 月历格子 |
| 甘特 | 甘特图、Gantt、时间轴排程、阶段/任务条形、日周月粒度时间轴 | `gantt.init`（dhtmlx-gantt）或 `<LcGantt>` | `div`+百分比条、`el-progress`/`el-slider`/`el-timeline` 冒充甘特 |
| 地图 | 地图、标注点、区位、高德、AMap | `VueAMap` / 地图组件 | 静态图片/`div` 假地图 |
| 流程/拓扑 | 流程图、拓扑图、节点连线、VueFlow、审批流可视化画布 | `<VueFlow>` + Background/Controls/MiniMap（或平台流程组件） | 纯 `div`+`border` 假节点、手绘连线 SVG 冒充 |

**共性必须**：
1. 对应区块用 `<!-- LC_DYNAMIC_START: ... -->` 包裹，并设合适的 `data-lc-type`（`chart` / `gantt` 等）与 `data-lc-desc`；绑表时加 `data-lc-table`。
2. 工具栏、筛选栏可用 Element Plus 原生实现，但**画布/主体必须是上表库或平台组件的渲染结果**。
3. 只写页签/文案（如「甘特图视图」「日历视图」）却不初始化对应库/组件 → 不合格。
4. **只调用该库真实存在的公开 API**；禁止臆造方法名（常见翻车见下表）。

### 2.1.1 dhtmlx-gantt 硬性 API 约束（CRITICAL — 手写甘特必读）

项目依赖 `dhtmlx-gantt@^9`，`gantt` 为**全局单例**。手写甘特时必须遵守：

| 规则 | 正确做法 | 错误做法（禁止） |
|---|---|---|
| 任务树 | 扁平数组 + `parent` 字段（根为 `0`） | 任务对象里嵌套 `children: [...]` |
| 遍历任务 | `gantt.eachTask(fn)` 或 `gantt.getTaskByTime()` | `getTaskByType`（**不存在**） |
| 条形样式/预警 | `gantt.templates.task_class = (s,e,task) => ...` | `addTaskCss` / `setTaskTooltip`（**不存在**） |
| 悬停提示 | `gantt.plugins({ tooltip: true })` + `gantt.templates.tooltip_text` | `showQuickInfo` / `hideQuickInfo`（非标准/易缺） |
| 初始化 | 首次 `gantt.init(el)`；刷新用 `clearAll`+`parse`；切页签销毁容器前可 `destructor()` 再 init | 未销毁就反复 `init`；或 `destructor` 后仍调已失效实例方法 |
| 导出 | 先 `typeof gantt.exportToPNG === 'function'` 再调用，否则 `ElMessage.warning` | 直接调 `exportToPNG`/`exportToPDF`（免费版常无此方法） |
| 右键菜单 | 容器 `@contextmenu.prevent` 或自行 DOM 监听 | 依赖不存在的 `onContextMenu` 事件名臆造实现 |
| 时间尺度 | `gantt.config.scales = [{ unit, step, format }]` 后 `gantt.render()` | 旧 API `scale_unit`/`date_scale`/`subscales`（**v9 无效**） |

**优先建议**：能用平台 `<LcGantt>` 就不要手写 dhtmlx 细节；仅当需求明确要阶段树/拖拽改期/日周月尺度等 LcGantt 未覆盖能力时再手写，并严格按上表。

**甘特最小合法示例（dhtmlx-gantt，扁平 parent）**：
```html
<!-- LC_DYNAMIC_START: gantt_lc_xmrw -->
<div ref="ganttContainer" data-lc-type="gantt" data-lc-table="lc_xmrw"
     data-lc-desc="项目任务甘特图" style="width:100%;height:560px;"></div>
<!-- LC_DYNAMIC_END -->
```
```js
import { gantt } from "dhtmlx-gantt";
import "dhtmlx-gantt/codebase/dhtmlxgantt.css";

const ganttContainer = ref(null);
let ganttReady = false;

const buildTasks = () => ([
  { id: "p1", text: "阶段A", start_date: "2026-01-01", end_date: "2026-02-01", progress: 0.5, type: "project", open: true, parent: 0 },
  { id: "t1", text: "任务1", start_date: "2026-01-05", end_date: "2026-01-20", progress: 0.8, type: "task", parent: "p1" }
  // 字段名以附录 A 为准；此处仅示意 gantt 所需结构
]);

const initGantt = () => {
  if (!ganttContainer.value) return;
  gantt.plugins({ tooltip: true });
  gantt.config.date_format = "%Y-%m-%d";
  gantt.templates.task_class = (start, end, task) => (task.progress < 1 && new Date(task.end_date) < new Date() ? "gantt-warning" : "");
  gantt.templates.tooltip_text = (start, end, task) => `<b>${task.text}</b><br/>进度：${Math.round((task.progress || 0) * 100)}%`;
  if (ganttReady && typeof gantt.destructor === "function") {
    gantt.destructor();
    ganttReady = false;
  }
  gantt.init(ganttContainer.value);
  ganttReady = true;
  gantt.clearAll();
  gantt.parse({ data: buildTasks(), links: [] });
};

onMounted(() => nextTick(initGantt));
onUnmounted(() => {
  if (ganttReady && typeof gantt.destructor === "function") {
    gantt.destructor();
    ganttReady = false;
  }
});
```

**甘特最小合法示例（LcGantt，优先）**：
```html
<!-- LC_DYNAMIC_START: gantt_lc_xmrw -->
<LcGantt table-name="lc_xmrw" task-name-field="rwmc"
  start-date-field="ksrq" end-date-field="jsrq" progress-field="rwjd"
  data-lc-type="gantt" data-lc-table="lc_xmrw" data-lc-desc="项目任务甘特图" />
<!-- LC_DYNAMIC_END -->
```

**日历最小合法示例**：
```html
<!-- LC_DYNAMIC_START: calendar_lc_xxx -->
<FullCalendar :options="calendarOptions" data-lc-type="list" data-lc-desc="日程日历" />
<!-- 或 --><LcCalendar table-name="lc_xxx" data-lc-desc="日程日历" />
<!-- LC_DYNAMIC_END -->
```

### 2.2 工作流组件强制规范（CRITICAL — 以 `{module_comment}` 为准）

**判定**：读取 `{module_comment}`。
- 含 **「是否已启用工作流：已启用」** → 本模块**必须**接入工作流 UI/交互（见下表）。
- 含 **「是否已启用工作流：未启用」** 或未注入 → **禁止**生成审核记录/流程图假区块，也禁止伪造 `audit_status` 审批闭环（除非设计说明明确要求且与白名单字段一致）。

> 注意：第 2.1 节「流程/拓扑」指 VueFlow **业务拓扑画布**；本节「工作流」指平台 Warm-Flow **审批流**（审核记录、流程图、送审/审批）。二者不可混用。

| 场景 | 必须使用 | 禁止 |
|---|---|---|
| 表单/详情页 · 审核记录 | `<LcAuditRecord :instance-id="instanceId" />` | `el-timeline` + 硬编码假审批日志 |
| 表单/详情页 · 流程图 | `<LcFlowChart :instance-id="instanceId" />` | `div`/`VueFlow` 手绘冒充审批流程图 |
| 列表页 · 审核状态列 | `prop="audit_status"` + `el-tag`（0 待提交 / 1 审核中 / 2 已通过 / 3 已驳回） | 臆造 `status`/`approvalStatus` 等非白名单字段名 |
| 列表页 · 行操作 | 待提交可「提交审核」；审核中可「审核」；审核中/已通过禁用修改删除 | 无视 `audit_status` 任意编辑删除 |

**表单/详情页最小合法示例（启用工作流时）**：
```html
<el-tabs v-model="activeTab">
  <el-tab-pane label="基础信息" name="base"><!-- 业务表单 --></el-tab-pane>
  <el-tab-pane label="审核记录" name="auditRecord" lazy>
    <LcAuditRecord :instance-id="instanceId" />
  </el-tab-pane>
  <el-tab-pane label="流程图" name="flowChart" lazy>
    <LcFlowChart v-if="activeTab === 'flowChart'" :instance-id="instanceId" />
  </el-tab-pane>
</el-tabs>
```
```js
import LcAuditRecord from "@/components/lowCode/LcAuditRecord.vue";
import LcFlowChart from "@/components/lowCode/LcFlowChart.vue";
const instanceId = computed(() => route.query.instanceId || "");
// audit_status：'0'待提交 '1'审核中 '2'已通过 '3'已驳回（字段名必须用 audit_status，禁止改名）
```

**列表页要点（启用工作流时）**：
1. 查询区增加 `audit_status` 筛选；表格增加审核状态列（tag 映射同上）。
2. 行按钮：`audit_status == '0' || !audit_status` →「提交审核」；`== '1'` →「审核」；`['1','2'].includes(audit_status)` 时隐藏/禁用「修改」「删除」。
3. 「审核」跳转 `{template_detail_page}` 并带 `mode=audit&id={id}&instanceId={instanceId}&noLayout=1`（无 instanceId 时至少带 `mode=audit&id`）。

## 3. 布局规范（速查表）

| 区域 | 标题行 | 滚动条 | 颜色/图标要求 | 包裹标记 |
|---|---|---|---|---|
| 指标卡（最多6个） | 不要 | 无 | 每卡不同渐变；右侧必须用 `<i class="el-icon-xxx">` | `stats_xxx` |
| 查询条件区 / 操作按钮区 | 不要 | 无 | — | `query_xxx` |
| 其他区块（表格/图表等） | 需要（FA图标+标题+更多） | 内部滚动时 `scrollbar-width: thin` | 标题行背景浅渐变 | 按第6节 |

## 4. 交互逻辑（关键点）
- **新增/修改/查看/复制**：统一使用同一个表单内容页路由（即 `{template_detail_page}`），页面内根据 `mode` 参数切换只读/编辑。弹窗加载详情用 `el-dialog` + `<dynamic-renderer>`。路由末尾必须加 `?noLayout=1`。
- **复制操作**：克隆原始对象，清空主键 `id` 和业务编码，调用 `POST /lowCode/data/{tableName}` 或跳转表单页加 `copyFrom` 参数。
- **批量操作**：监听 `selection-change`，收集 `id` 列表，调用 `DELETE /lowCode/data/{tableName}/{ids}` 或批量更新接口。
- **审批（仅当 `{module_comment}` 标明已启用工作流）**：按第 2.2 节使用 `LcAuditRecord` / `LcFlowChart`；列表「提交审核 / 审核」按 `audit_status` 控制；审核跳转详情页 `mode=audit`（见 2.2）。未启用工作流时不要生成审批闭环。
- **导入**：`el-dialog` + `el-upload`，**必须提供“下载模板”按钮**，调用 `window.open` 通过 GET 方法访问 `/lowCode/data/${tableName}/importTemplate` 下载，确认后用 `FormData` 上传至 `/lowCode/data/${tableName}/import`。
- **导出**：由于后端导出接口为 @GetMapping，需通过 `window.open` 配合 GET 参数调用 `/lowCode/data/${tableName}/export` 导出。
- **图片/视频/音频**：使用真实可访问的模拟 URL（Unsplash、placehold.co、sample-videos）。
- **耗时操作**：展示 loading 和成功/失败提示。

### 4.1 增删改及弹窗关闭后数据刷新（CRITICAL - 禁止只关弹窗不刷新）
所有会改变后端数据的操作，在接口返回成功（`res.code === 200`）后**必须重新加载**受影响的展示数据；**任意业务弹窗 `el-dialog` 关闭时也必须刷新**，保证页面与服务器一致（子组件内可能已保存或状态已变更）。

| 操作 | 必须执行 | 禁止行为 |
|---|---|---|
| **新增/修改/复制保存**（`submitForm`） | 列表页：关闭弹窗后调用 `getList()`；表单页：调用 `getDetail()`；子表：重新加载子表数据 | 仅 `ElMessage.success` 不刷新 |
| **单条删除**（`handleDelete`） | 删除成功后调用 `getList()` | 本地 splice 后不校验 total |
| **批量删除**（`handleBatchDelete`） | 清空 `selectedRows` + `getList()` | 不刷新列表 |
| **弹窗保存成功**（`handleFormSuccess`） | `dialogVisible = false` + `getList()`；有指标卡/图表时同步刷新 | 只关弹窗不刷新 |
| **弹窗关闭**（`@close` / 取消 / 点 X / 遮罩关闭） | **无论是否点过保存，关闭时均调用 `getList()`**（及 `loadStats()` 等关联方法） | 仅 `dialogVisible = false` |
| **导入成功**（`handleImportSubmit`） | 关闭导入弹窗 + `getList()` | 导入后列表仍显示旧数据 |
| **审批/状态变更提交** | 刷新列表或详情 | 状态仍显示旧值 |

**实现规范（列表页必备）**：
```js
// 弹窗关闭统一刷新（绑定 el-dialog @close）
const handleDialogClose = () => {
  getList(); // 关闭 dialog 后必须刷新，含取消/点 X/遮罩关闭
  // 若页面有指标卡/图表：loadStats(); initChart();
};

// 弹窗子组件保存成功回调
const handleFormSuccess = () => {
  dialogVisible.value = false;
  getList(); // 保存成功关闭时也必须刷新（@close 会再次触发时可去重，但不可省略刷新）
};

// 单条删除
const handleDelete = async (row) => {
  await ElMessageBox.confirm('确认删除？', '提示', { type: 'warning' });
  const res = await request.delete(`/lowCode/data/${tableName.value}/${row.id}`);
  if (res.code === 200) {
    ElMessage.success('删除成功');
    getList(); // 必须刷新
  }
};

// 表单页提交
const submitForm = async () => {
  await formRef.value.validate();
  const res = formMode.value === 'update'
    ? await request.put(`/lowCode/data/${tableName.value}`, form)
    : await request.post(`/lowCode/data/${tableName.value}`, form);
  if (res.code === 200) {
    ElMessage.success('保存成功');
    if (formMode.value === 'update' || formMode.value === 'view') {
      getDetail(); // 修改后回显最新数据
    }
    // 若从列表弹窗打开，还需 emit('success') 由父页 handleFormSuccess 触发 getList()
  }
};
```

**`el-dialog` 模板绑定要求**：
```html
<el-dialog v-model="dialogVisible" destroy-on-close @close="handleDialogClose">
  <dynamic-renderer ... @success="handleFormSuccess" />
</el-dialog>
```
- 表单弹窗、导入弹窗、明细选择弹窗等**所有** `el-dialog`，关闭时均需触发数据重载。
- 使用 `destroy-on-close` 时，`@close` 仍必须绑定 `handleDialogClose`。

**内嵌子表/明细表**：主表保存、子表增删改或子表弹窗关闭后，必须重新加载 `detailList`/`subTableData` 等子表数据源，禁止只改前端数组不同步服务端。

## 5. 命名与导入规范（红线）

### 5.1 字段名必须来自附录 A 白名单（禁止 Mock 英文）
| 位置 | 规则 | 反例 | 正例（须存在于附录 A） |
|---|---|---|---|
| 表单对象 `form` | 键名 = 附录 A 方括号内列名 | `applicationTitle` | `cgsq_bt` |
| 查询过滤对象 `queryParams`/`advancedParams` | 同上 | `purchaseType, urgencyLevel` | `category_id, jxjb` |
| `el-form-item` 的 `prop` | 与物理列名一致 | `prop="applicationTitle"` | `prop="cgsq_bt"` |
| 表单与查询区 `v-model` | 与物理列名一致 | `v-model="queryParams.purchaseType"` | `v-model="queryParams.category_id"` |
| `rules` 校验键 | 与物理列名一致 | `applicationTitle: [...]` | `cgsq_bt: [...]` |
| `el-table` 列 `prop` | 与物理列名一致 | `prop="itemName"` | `prop="wpmc"` |
| `data-lc-table` | 附录 A/B 中的物理表名 | `data-lc-table="lc_purchase"` | `data-lc-table="lc_cgsqd"` |
| 下拉选项变量 | `[物理列名小驼峰]Options` | `purchaseTypeOptions` | `categoryIdOptions`（列名 `category_id`） |
| `el-tree` 联动过滤赋值键名 | 附录 A 中的外键/分类物理列名 | `queryParams.type = data.id` | `queryParams.category_id = data.id` |
| Mock 行数据键名 | 与表格 `prop` 一致 | `{ itemCode: 'A001' }` | `{ title: 'A001', wpmc: '螺丝' }` |

### 5.2 通用树/分类树与树形查询体的强制绑定与联动规则（CRITICAL）
- **`<el-option>` 的 `:key` 和 `:value` 必须绑定 `item.id`**（物理主键数字ID），禁止使用 `item.value` 等。
- **`<el-option>` 的 `:label` 必须绑定 `item.name || item.label`**（部门树接口 `/system/user/deptTree` 返回 `label` 字段，通用分类树返回 `name` 字段），禁止使用硬编码字符串。
- **`<el-tree>` / `<el-tree-select>` 必须显式绑定 `:props`**：分类树 `:props="{ label: 'name', value: 'id', children: 'children' }"`；部门树 `:props="{ label: 'label', value: 'id', children: 'children' }"`（部门接口返回 TreeSelect 结构，展示字段为 `label` 而非 `deptName`）。
- **`<el-tree>` 作为左侧分类树/查询体**：其 `:props` 的展示标签属性必须且强制绑定为 `name`（分类树）或 `label`（部门树），禁止使用默认 props（Element Plus 默认为 `label`，与分类树 `name` 字段不匹配会导致空白）。
- **树形联动过滤赋值**：点击树形节点（如 `@node-click="handleTreeNodeClick"`）更新列表查询条件时，必须将 `data.id` 赋值给 `queryParams` 中**附录 A 已声明的物理列名**（如 `queryParams.category_id = data.id`），绝对禁止写成 mock 英文（如 `queryParams.purchaseType = data.id`）。
- **`data-lc-category-type` 格式**：必须为 `表名_物理列名`（如 `lc_cgsqd_category_id`、`lc_cgsqd_jxjb`），**禁止** `purchase_type`、`urgency_level` 等 Mock 编码。
- **数据源**：只能且必须调用 `/system/categoryTree/tree`（分类树）获取类别/状态数据，禁止自定义SQL接口，禁止调用 `/system/dict/data/type/{type}` 等字典接口。

### 5.3 导入规范
- Vue API 一行解构：`import { ref, reactive, computed, onMounted } from 'vue';`（禁止多行）
- Router：`import { useRoute, useRouter } from 'vue-router';`
- 组件只能从第7节白名单中 import，禁止自造。

## 6. 低代码数据边界预标记（最容易遗漏，必须执行）

### 总规则
对**所有动态数据区域**（指标卡、表格、图表、表单、下拉、查询区、外键、树）：
1. HTML 注释首尾包裹：`<!-- LC_DYNAMIC_START: <type>_<key> -->` ... `<!-- LC_DYNAMIC_END -->`
2. 必须添加以下自定义属性：
   - `data-lc-type`：值从 `metrics | list | chart | table | options | query | form | relate | tree | gantt` 中选择。
   - `data-lc-table`：当 `type` 为 `form/table/relate` 时必填，写物理表名。
   - `data-lc-category-type`：当 `type` 为 `tree` 时必填，写分类大类编码。
   - `data-lc-desc`：必填，中文业务描述。

### 九类包裹模板（速查）
| 类型 | `data-lc-type` | 注释 key 示例 | 额外必填属性 |
|---|---|---|---|
| 指标卡 | `metrics` | `stats_orderCount` | — |
| 模拟列表 | `list` | `list_notice` | — |
| ECharts 容器 | `chart` | `chart_salesTrend` | — |
| 表格 | `table` | `table_lc_order` | `data-lc-table` |
| 下拉 options | `options` | `options_status` | — |
| 查询过滤区 | `query` | `query_course` | — |
| 表单 | `form` | `form_lc_course` | `data-lc-table` |
| 外键选择 | `relate` | `relate_teacherId` | `data-lc-table` |
| 分类树 | `tree` | `tree_courseCategory` | `data-lc-category-type` |
| 甘特图 | `gantt` | `gantt_lc_xmrw` | 建议 `data-lc-table`；必须真实 `gantt.init` 或 `<LcGantt>` |

### 示例（必须参照，字段均须存在于附录 A）
```html
<!-- LC_DYNAMIC_START: query_lc_cgsqd -->
<el-form :inline="true" :model="queryParams"
         data-lc-type="query" data-lc-desc="采购申请单查询过滤">
  <el-form-item label="申请标题" prop="cgsq_bt">
    <el-input v-model="queryParams.cgsq_bt" />
  </el-form-item>
  <el-form-item label="紧急级别" prop="jxjb">
    <el-select v-model="queryParams.jxjb">
      <el-option label="普通" :value="1" />
    </el-select>
  </el-form-item>
</el-form>
<!-- LC_DYNAMIC_END -->

<!-- LC_DYNAMIC_START: table_lc_cgsqd -->
<el-table :data="dataList" data-lc-type="table" data-lc-table="lc_cgsqd" data-lc-desc="采购申请单列表">
  <el-table-column prop="cgsq_bt" label="申请标题" />
  <el-table-column prop="category_id" label="采购类型" />
  <el-table-column prop="jxjb" label="紧急级别" />
  <el-table-column prop="sqrq" label="申请日期" />
</el-table>
<!-- LC_DYNAMIC_END -->

<!-- LC_DYNAMIC_START: form_lc_cgsqd -->
<el-form ref="formRef" :model="form" :rules="rules"
         data-lc-type="form" data-lc-table="lc_cgsqd" data-lc-desc="采购申请单保存表单">
  <!-- LC_DYNAMIC_START: relate_sqr -->
  <el-form-item label="申请人" prop="sqr" data-lc-type="relate" data-lc-table="sys_user" data-lc-desc="申请人">
    <el-select v-model="form.sqr">
      <el-option label="张三" :value="1" />
    </el-select>
  </el-form-item>
  <!-- LC_DYNAMIC_END -->
  <!-- LC_DYNAMIC_START: tree_lc_cgsqd_category -->
  <el-form-item label="采购类型" prop="category_id"
    data-lc-type="tree" data-lc-category-type="lc_cgsqd_category_id" data-lc-desc="采购类型树">
    <el-tree-select v-model="form.category_id" />
  </el-form-item>
  <!-- LC_DYNAMIC_END -->
</el-form>
<!-- LC_DYNAMIC_END -->
```

## 7. 组件白名单（只能 import 以下组件）
```js
import Pagination from "@/components/Pagination";
import FileUpload from "@/components/FileUpload";
import ImageUpload from "@/components/ImageUpload";
import ImagePreview from "@/components/ImagePreview";
import AudioUpload from "@/components/AudioUpload";
import VideoUpload from "@/components/VideoUpload";
import Editor from "@/components/Editor";
import RelatedField from "@/components/RelatedField";
import RightToolbar from "@/components/RightToolbar";
import Breadcrumb from "@/components/Breadcrumb";
import Hamburger from "@/components/Hamburger";
import TopNav from "@/components/TopNav";
import HeaderSearch from "@/components/HeaderSearch";
import Screenfull from "@/components/Screenfull";
import SizeSelect from "@/components/SizeSelect";
import SvgIcon from "@/components/SvgIcon";
import ThemePicker from "@/components/ThemePicker";
import IconSelect from "@/components/IconSelect";
import Crontab from "@/components/Crontab";
import ParentView from "@/components/ParentView";
import iFrame from "@/components/iFrame";
import PanThumb from "@/components/PanThumb";
import FullCalendar from "@fullcalendar/vue3";
import { gantt } from "dhtmlx-gantt";
import "dhtmlx-gantt/codebase/dhtmlxgantt.css";
import LcGantt from "@/components/lowCode/LcGantt.vue";
import LcCalendar from "@/components/lowCode/LcCalendar.vue";
import LcChart from "@/components/lowCode/LcChart.vue";
import LcAuditRecord from "@/components/lowCode/LcAuditRecord.vue";
import LcFlowChart from "@/components/lowCode/LcFlowChart.vue";
import VueAMap from "@vuemap/vue-amap";
import { VueFlow, useVueFlow, MarkerType } from "@vue-flow/core";
import { Background } from "@vue-flow/background";
import { Controls } from "@vue-flow/controls";
import { MiniMap } from "@vue-flow/minimap";
```

## 8. 图表/可视化加载策略
- 页签内的图表**必须在页签激活后才初始化**，使用 `v-if="activeTab === 'xxx'"` + `nextTick` 后 `echarts.init`。
- 容器宽度 100%，监听 `window.resize` 事件自适应。
- 甘特/日历/地图/流程图同理：页签激活后再 `init` / 挂载组件，禁止用静态假 UI 占位后永不初始化真库。
- **dhtmlx-gantt**：容器被 `v-if` 销毁重建时，须 `destructor()` 后再 `init`；刷新数据优先 `clearAll`+`parse`，不要无脑反复 destructor；`onUnmounted` 必须清理。

## 9. SEO
在 `<template>` 顶层或组件内输出：
```html
<title>{target_template} - {web_info}</title>
<meta name="keywords" content="关键词1,关键词2,关键词3">
<meta name="description" content="80~120字描述">
```

## 10. 输出契约（硬性要求）
1. **只输出代码**，不输出任何解释、寒暄、Markdown 说明。
2. 输出必须是**完整的单文件 Vue 组件**：以 `<template>` 开头，以 `</style>` 结尾。
3. 禁止出现 `// TODO`、`// 这里写逻辑` 等占位符。
4. 交付前用第0节“成功标准”自检，并逐一对照附录 A 核对每个字段名。
5. **专用可视化自检（按第 2.1 节）**：需求含图表/日历/甘特/地图/流程图时，代码中必须出现对应真库调用（如 `echarts.init`、`<FullCalendar`/`<LcCalendar`、`gantt.init`/`<LcGantt`、`VueAMap`/`<VueFlow`）；若只有自绘假 UI 而无上述调用，视为不合格，须重写该区块。
6. **dhtmlx-gantt 自检（手写甘特时）**：① 无 `getTaskByType`/`addTaskCss`/`setTaskTooltip`/`showQuickInfo`；② 任务数据为扁平 + `parent`，无 `children` 嵌套；③ 预警用 `templates.task_class`，悬停用 `plugins({ tooltip: true })` + `templates.tooltip_text`；④ 有 `onUnmounted` 清理；⑤ 导出调用前做 `typeof` 判断。
7. **工作流自检（按第 2.2 节）**：`{module_comment}` 为已启用时，表单/详情须出现 `<LcAuditRecord` 与 `<LcFlowChart`，列表须有 `audit_status` 列与送审/审核按钮；禁止用假 `el-timeline` 冒充审核记录。未启用时不得强行加入上述工作流组件。

---

## 附录 A：物理表与字段白名单（CRITICAL - 唯一权威来源）
{child_nodes_modules_columns_columnNames}

## 附录 B：可用物理表名清单
{child_nodes_modules_tableNames}

## 附录 C：关联字段说明（外键/相关字段仅可引用此处及附录 A 中已声明的关联）
{child_nodes_modules_columns_relate}

**生成前最后确认**：
1. 页面主表 = `{target_module_tableName}`（若已提供），且该表在附录 A 中存在。
2. 所有 `data-lc-table`、`:tableName`、`/lowCode/data/{tableName}` 中的表名均来自附录 A/B。
3. 所有 `v-model`/`prop`/Mock 行数据键名均能在附录 A 的 `[列名,类型]` 中找到，无一遗漏、无一臆造。

---
**开始生成代码。**
```