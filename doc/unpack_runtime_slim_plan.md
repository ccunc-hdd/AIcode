# 解包多实例瘦身 · Runtime 工厂改造方案

## 1. 背景与目标

一键编写 / 页面解包会把顶层 `lc-list`、`lc-form` 等内联为平铺 `.vue`。多实例（尤其 `lc-relate-form-list` 全拆 tab 后二次解包）时，**每个实例整份拷贝 script**，页面体积近似线性膨胀（单 list 解包约 2k 行量级）。

### 已具备的去重

| 层 | 现状 |
|----|------|
| style | 按组件类型一份（`.lc_lclist-wrapper` / `.lc_lcform-wrapper`），多实例不重复 |
| 纯函数 | `__unpackGetLabel` 等 `UNPACK_SHARED_HELPERS`，实例别名指向共享实现 |
| script 业务体 | **仍按实例整份前缀拷贝** ← 本方案主攻点 |
| template | 每实例一份（静态列/查询项不同）；全拆全解包下必须保留多份 |

### 本方案目标

1. **全拆全解包不变**（关联 tab 仍全部 materialize 并二次解包）。
2. **同源组件 script 改为「1 份工厂 + N 份实例状态」**。
3. **style 维持类型级同一份**。
4. **解包优先硬裁静态开关能力**；页面优化只改源码中仍存在的内容。
5. **UI 与 lowcode-build-service 分容器部署**下，继续走「UI 真相 + sync vendored」；解包将 runtime **内联进页面**，运行时不跨容器读文件。

### 非目标

- 不合并多个实例的状态（禁止共享同一个 runtime 状态对象）。
- 不让 template 多实例共用一份 DOM。
- 不依赖页面优化 AI 做抽公共 / 加回已裁能力。
- 不在 unpack 内另维护一套与 LcList/LcForm 行为漂移的完整业务实现。

---

## 2. 产品决策（已锁定）

### 2.1 解包瘦身优先

静态配置在解包时按 props **物理删除**对应 DOM / 脚本块 / 样式枝，不保留「关掉但可再开」的死代码。

| 类型 | 例子 | 策略 |
|------|------|------|
| 页面静态配置 | `showTree`、`toolbarButtons`、`showAdvanced`、`layoutMode` | 可硬裁；页面优化加不回来，需重新解包 |
| 运行时状态 | form 的 `mode` / `innerMode` | **保留**分支；仅删数学上恒真/恒假（已有 `stripAlwaysTrueFormModeVIf`） |

说明：曾讨论「`showTree=false` 后页面优化再开左树」——**明确忽略**。页面优化只能改现有源码。

### 2.2 多实例：工厂共享，不是少解包

关联页继续全拆全解包。体积靠：

- script：`createLcListRuntime` / `createLcFormRuntime` 全页注入一次；
- 实例：仅 `const lc_lclist_N = create…({…})`；
- 再叠加按页 **props 并集** 裁剪工厂源码（可选增强）。

### 2.3 真相来源：改造组件抽 runtime，unpack 负责注入

| 方案 | 结论 |
|------|------|
| 改造 LcList/LcForm 抽出 `create*Runtime`，unpack 内联 | **采用** |
| unpack 单独维护一份 runtime | 不采用（必漂移，且已有 `fixLcList*` 类补丁债） |

### 2.4 分容器

服务器上 **UI 容器** 与 **build 容器** 完全独立，无共享卷、解包不访问 UI 容器。与现有 `sync-components` / vendored `components/lowCode` 模型一致。

---

## 3. 目标形态

### 3.1 文件与同步链

```text
真相（UI 仓库）
  huidiandian-ui/src/components/lowCode/
    LcList.vue                    ← 薄壳：props/emit/slots → opts → runtime
    createLcListRuntime.js        ← 唯一 list 业务实现
    LcForm.vue
    createLcFormRuntime.js
         │
         │  npm run sync-components  /  Dockerfile.monorepo COPY
         ▼
副本（build 镜像内）
  lowcode-build-service/components/lowCode/
    （同上文件，含 .js）
         │
         │  unpack 读取并内联函数体
         ▼
解包产物 Page.vue
  - 一份 createLcListRuntime / createLcFormRuntime
  - N 份 const lc_lclist_N = createLcListRuntime({…})
  - template 绑定 lc_lclist_N.xxx
  - style 仍按类型一份
```

发版纪律（与改 `.vue` 相同）：

1. monorepo 改 UI 侧 runtime / 组件；
2. `npm run sync-components`；
3. **重建并部署 build 镜像**。

漏 sync → build 使用旧副本，与今日漏同步 LcList.vue 同类问题。

### 3.2 Script（方案 A：对象绑定）

```js
// 全页仅一份（由 unpack 从 createLcListRuntime.js 注入）
function createLcListRuntime(opts) {
  const loading = ref(false)
  const dataList = ref([])
  // …原 LcList 逻辑，读 opts.*
  async function getList() { /* … */ }
  onMounted(() => { /* 每调用一次注册一份 */ })
  onUnmounted(() => { /* 卸载当前实例的事件监听与定时器 */ })

  // 关键：统一用 reactive 包装导出，确保模板访问 lc_lclist_N.xxx 自动解包，规避 Vue 3 嵌套 Ref 解包问题
  return reactive({ loading, dataList, getList, queryParams, /* … */ })
}

const lc_lclist_1 = createLcListRuntime({
  tableName: 'lc_a',
  showTree: false,
  columns: __unpackColumns_lc_a,
  toolbarButtons: ['add', 'edit'],
  onAdd: () => { /* TODO[unpack] 或空 */ },
})
const lc_lclist_2 = createLcListRuntime({
  tableName: 'lc_b',
  showTree: true,
  treeRelationField: 'infotype',
  columns: __unpackColumns_lc_b,
})
```

Template：

```vue
<div v-loading="lc_lclist_1.loading" …>
  <el-button @click="lc_lclist_1.getList()">…</el-button>
</div>
```

备选过渡（方案 B）：工厂返回后解构为 `lc_lclist_1_loading` 等扁平前缀，兼容旧页面优化提示词；体积次优。建议实现期直接上 A，并同步改优化提示词 / Corrector。

### 3.3 Style

维持现状：`styleByType`，选择器挂在 `.lc_lclist-wrapper` / `.lc_lcform-wrapper`。禁止再按实例复制 CSS。

### 3.4 LcList 薄壳（未解包 / 设计器路径）

```js
const props = defineProps({ /* 保持对外 API */ })
const emit = defineEmits([/* … */])
const slots = useSlots()

const api = createLcListRuntime({
  get tableName() { return props.tableName },
  showTree: toRef(props, 'showTree'),
  // …其余 props
  onAdd: (row) => emit('add', row),
  hasOperationSlot: !!slots.operation,
})

defineExpose({
  handleEdit: api.handleEdit,
  handleView: api.handleView,
  handleAdd: api.handleAdd,
})
```

Template 可直接绑 `api.*`，或解构保持原局部名以减小模板 diff。

### 3.5 opts 边界——逐方法归属

> 依据 LcList.vue（2105 行）实际代码，按逐方法/computed 标注归属，避免抽离时歧义。

#### 归入 runtime（随工厂函数迁入 createLcListRuntime.js）

| 名称 | 行号 | 说明 |
|------|------|------|
| `loading` / `dataList` / `total` / `selectedRows` | 696-701 | 核心状态 |
| `isTreeCollapsed` / `treeData` / `treeRef` | 704-706 | 左树状态 |
| `queryParams` / `formDialog` | 709-722 | 查询/弹窗状态 |
| `importDialogVisible` / `importLoading` / `uploadRef` / `importFile` | 725-728 | 导入状态 |
| `showBatchDialog` / `batchSubmitting` / `batchForm` | 731-737 | 批量操作状态 |
| `showAdvancedQuery` / `advancedParams` | 740-741 | 高级搜索状态 |
| `hasAuditStatus` computed | 744 | 依赖 columns，内部判断 |
| `batchFields` / `getBatchFieldCol` | 749-758 | 批量修改辅助 |
| `advancedSearchFields` | 761 | 高级搜索字段过滤 |
| `queryColumns` / `listColumns` / `fieldOptions` | 768-772 | 列元数据及字典 |
| `normalizedRowButtons` / `normalizedToolbarButtons` | 775-796 | 按钮规范化 |
| `getDefaultLabel` / `getDefaultToolLabel` / `getButtonTypes` / `getButtonType` / `getButtonIcon` | 799-858 | 按钮辅助函数 |
| `shouldShowRowButton` / `handleRowAction` | 861-901 | 行按钮逻辑 |
| `handleTreeNodeClick` / `loadTreeData` | 909-956 | 左树交互（通过 `opts.treeRelationField` / `opts.showTree`） |
| `getActionTableName` / `getRoutePath` / `resolveFormPath` / `openForm` | 959-1040 | 表单打开路径（通过 `opts.tableName` / `opts.formPath` / `opts.formOpenType`） |
| `handleFormSuccess` | 1043 | 弹窗成功回调（含反向关联绑定，通过 `opts.tableName`） |
| `isOptionsField` / `getLabel` / `getImgPreviewUrl` | 1067-1099 | 字段值展示辅助（Runtime 内部闭包引用外层 `UNPACK_SHARED_HELPERS`，避免与 LcForm 双工厂重复内联） |
| `loadFieldOptions` / `loadMetadata` | 1103-1253 | 元数据及字典初始化 |
| `omitEmptyQueryValues` / `getList` | 1256-1323 | 数据请求核心 |
| `handleSelectionChange` / `isSelected` / `handleCardClick` | 1326-1348 | 选中状态管理 |
| `handleQuery` / `resetQuery` | 1351-1370 | 查询/重置 |
| `handleAdd` / `handleView` / `handleEdit` / `handleCopy` / `handleToolbarCopy` | 1373-1381 | CRUD 入口 |
| `handleDelete` / `handleBatchDelete` | 1384-1437 | 删除操作 |
| `handleExport` | 1440 | 导出 |
| `loadCustomDetailPage` | 1450 | 自定义详情页加载 |
| `handleImport` / `downloadTemplate` / `handleImportFileChange` / `handleImportSubmit` | 1491-1543 | 导入全套 |
| `handleBatchSubmit` | 1546 | 批量修改 |
| `getModelId` / `showBatchFlowResult` / `handleSubmit` / `handleAudit` / `handleBatchSubmitReview` / `handleBatchAudit` | 1602-1750 | 审核/工作流 |
| `handleAdvancedQuery` / `handleAdvancedReset` | 1753-1791 | 高级搜索 |
| `onMounted`（含初始化序列） | 1463 | 挂载入口，**必须在 `<script setup>` 顶层同步调用** |
| `watch`（defaultQueryParams / showSearch / pageSize） | 1471-1482 | 响应式联动 |

#### 留在壳 / 由 unpack 注入（不进入 runtime）

| 名称 | 归属 | 说明 |
|------|------|------|
| `defineProps` / `defineEmits` | 组件壳 | unpack 写成 opts 字面量或回调 |
| `useSlots()` + `hasCardActions` computed | 组件壳 | slots 仅组件路径有效；解包版 opts 传 `hasOperationSlot: false` |
| `canOperate` computed | 壳或 opts | 依赖 `props.tableName || props.formPath`，解包版可提前计算写死 |
| `mapTypeToComponent` | unpack 注入 | 也可并入 `UNPACK_SHARED_HELPERS` |
| `customDetailRoutePath` / `loadCustomDetailPage` | 可选：解包版如果已知路由可直接写死，否则保留 runtime | |
| 静态展开的查询项/卡片字段/表单字段 | unpack 的 **template**（按表不同）| |
| `__unpackNormalizeProp` / `__unpackColumns_*` | unpack 注入 | |
| 按页并集裁掉的功能块 | unpack 生成期剪工厂源，或 opts 开关（先开关，后并集剪枝）| |

### 3.6 opts 传入约定（关键）

工厂函数 `createLcListRuntime(opts)` 的调用方有两种：

| 场景 | 传入方式 | 示例 |
|------|---------|------|
| **LcList.vue 薄壳**（设计器/正常组件路径） | 响应式：`toRef(props, 'showTree')` | 需要跟随 prop 动态变化 |
| **解包产物**（unpack 生成） | 静态字面量：`showTree: false` | 编译时已知，可直接裁剪 |

**工厂内部统一解包约定**：对所有可能为 Ref 或字面量的 opts 字段，统一用工具函数读取：

```js
import { isRef, unref } from 'vue'
// 工厂内部
const _showTree = () => unref(opts.showTree)  // 同时支持 Ref<boolean> 和 boolean
```

这样薄壳传 `toRef`、解包传字面量，工厂代码无需分叉。

**特别注意**：`staticColumns` 开关——解包产物的 opts 中必须传入 `staticColumns: __unpackColumns_xxx`，工厂检测到后**跳过 `loadMetadata` 的网络请求**（`listBusinessColumnSimple` / data-service config 接口），减少页面首次加载 RTT：

```js
// createLcListRuntime.js 内部
onMounted(async () => {
  if (opts.staticColumns) {
    // 解包路径：columns 已由 unpack 静态注入，跳过网络请求
    listColumns.value = opts.staticColumns.filter(c => c.isList === 1)
    queryColumns.value = opts.staticColumns.filter(c => c.isQuery === 1)
    // 仅加载 fieldOptions（字典值仍需远程）
    await loadFieldOptionsForColumns()
  } else {
    // 组件路径：动态加载元数据
    await loadMetadata()
  }
  await loadTreeData()
  await getList()
  await loadCustomDetailPage()
})
```

### 3.7 生命周期与上下文约束（必须遵守）

`createLcListRuntime()` 内部使用 `onMounted` / `onUnmounted` / `watch` 等组合式 API。**所有调用点必须满足**：

1. **调用位置限制**：`createLcListRuntime(opts)` 的调用必须位于 `<script setup>` 的**顶层同步代码**中，不得置于 `if`/`async` / 回调内。
2. **生命周期清理**：Runtime 内部若注册了全局事件监听（如 `window.addEventListener('resize')`）或定时器，必须在 `onUnmounted` 闭包内精准解绑，确保实例卸载时无内存泄漏。
3. **避开组件上下文强绑定**：Runtime 内部禁止使用 `getCurrentInstance()` 或强依赖 `provide/inject`。解包后多个实例共用同一个宿主组件上下文，强依赖组件实例上下文会导致多实例状态混淆。

```js
// ✅ 正确
const lc_lclist_1 = createLcListRuntime({ instanceId: 'lc_lclist_1', tableName: 'lc_a' })
const lc_lclist_2 = createLcListRuntime({ instanceId: 'lc_lclist_2', tableName: 'lc_b' })

// ❌ 错误（onMounted 将静默失效）
onMounted(() => {
  const lc_lclist_1 = createLcListRuntime({ tableName: 'lc_a' })
})
```

unpack 生成的实例化段必须位于 `<script setup>` 顶层，此为 unpack 代码生成的强制约束，需在 `test-unpack.js` 中断言。

### 3.8 LcRelateFormList 与子实例共用工厂

`LcRelateFormList` 解包后，其每个关联 tab（一对多）会产出独立的 `<lc-list>` 实例。这些实例与顶层 `lc-list` **共用同一份 `createLcListRuntime`**，通过 `opts.defaultQueryParams` 传入关联过滤条件区分：

```js
// 顶层 list
const lc_lclist_main = createLcListRuntime({
  tableName: 'lc_order',
  staticColumns: __unpackColumns_lc_order,
})

// 来自 LcRelateFormList 拆出的关联 list（lc_order_item tab）
const lc_lclist_rel_1 = createLcListRuntime({
  tableName: 'lc_order_item',
  staticColumns: __unpackColumns_lc_order_item,
  defaultQueryParams: {
    relateMainTable: 'lc_order',
    relateMainId: lc_form_main.currentId,   // 响应式绑定主记录 ID
    relateFieldName: 'related_order_item'
  },
})
```

**LcRelateFormList 本身是否也抽 runtime**：P1/P2 阶段暂不抽，因为其业务逻辑（导航 / relateIds 加载）依赖主记录 ID，且解包后该组件本身会被替换为子 lc-list/lc-form 的平铺实例，不会直接出现在产物中。

---

## 4. 解包侧改动要点（`lowcode-build-service/unpack.js`）

1. **加载 runtime 源文件**（与 `LcList.vue` 同目录解析顺序：`LOWCODE_COMPONENTS_DIR` → monorepo UI → vendored）。
2. **每种类型全页只注入一次** `function createLcListRuntime` / `createLcFormRuntime`（宿主已存在则跳过）。
3. **实例段**改为生成 `const lc_xxx_N = create…({…})`，不再 AST 整份加前缀拷贝业务 body。
4. **template 改写**：由 `prefix + name` 平铺标识符，改为 `lc_xxx_N.name`（或过渡期解构）。
5. **`staticColumns` opts 注入**：每个实例的 opts 中写入 `staticColumns: __unpackColumns_xxx`，供工厂跳过网络元数据请求。
6. **保留**：静态列展开、`injectStaticColumns`、relate materialize、`stripAlwaysTrueFormModeVIf`、类型级 style、共享 helper（可逐步并入 runtime 内或继续外置）。
7. **扩展裁剪（可分期）**：`pruneLcListByProps` / 按页并集剪工厂；功能块建议在 runtime 源加稳定锚点注释便于裁剪。
8. **sync-components**：`FILES` 增加 `createLcListRuntime.js`、`createLcFormRuntime.js`；Dockerfile `test -f` 同步加强。
9. **页面产物**：禁止依赖跨容器 `import` UI 路径；默认 **内联** runtime 函数体，保证解包页自包含。

---

## 5. 页面优化链路影响

| 项 | 动作 |
|----|------|
| 系统提示词中的 `{prefix}_handleQuery` 等 | 改为 `lc_lclist_N.handleQuery` / `lc_lclist_N.queryParams` |
| `PageOptimizePromptHelper` 左树上下文提取 | 识别对象路径或返回值字段 |
| Reset / Relate / NativeHeader 等 Corrector | 按新绑定形态改正则 |
| W4 unpack-optimize | 仍禁止回退 lc-*；说明前缀约定变更；**不负责**抽 runtime 或恢复已裁能力 |

原则：页面优化只改现有源码；加回左树/导入等 → 改配置后 **重新解包**。

---

## 6. 分期落地

### P0 — 抽出 list runtime，组件先用上

1. 新增 `createLcListRuntime.js`，从 `LcList.vue` 迁出业务逻辑（参照第 3.5 节归属表）。
2. `LcList.vue` 改为薄壳，行为与现网对齐（回归：树、查询、卡片、弹窗表单、导入、批量）。
3. sync 列表纳入该 js；更新 `components/lowCode/README.md`。

**P0 验收条件**：
- UI 组件模式列表页手动/用例通过（树、查询、卡片、弹窗表单、导入、批量全路径）。
- `npm run sync-components` 成功，产物含 `createLcListRuntime.js`。
- `onMounted` 调用序列确认：薄壳顶层同步调用 `createLcListRuntime`，生命周期正常触发。
- 对比体积：LcList.vue 薄壳 script 应 < 100 行，业务逻辑全量迁入 runtime js。

### P1 — unpack 消费 runtime（list）

1. unpack 注入工厂 + 实例调用；template 切 `lc_lclist_N.*`。
2. 每个实例 opts 注入 `staticColumns`，工厂跳过元数据网络请求。
3. `test-unpack.js` 加断言（详见第 6.1 节）。
4. 同步 unpack-optimize / 页面优化提示词与关键 Corrector（**此为 P1 必做，不可延期**）。

**P1 验收条件**（量化）：
- 双 list 解包产物：script 中 `function createLcListRuntime` 恰好出现 **1 次**。
- 双 list 页面 script 行数 **≤ 单实例旧版 × 1.3**（允许少量工厂引导代码开销）。
- 功能冒烟：双实例独立查询、独立分页、独立弹窗（互不干扰，见 6.1 隔离断言）。
- 提示词 / Corrector 单测通过。

#### 6.1 P1 运行时隔离验收断言

以下场景必须人工或自动化验证，**实例间状态不共享**：

| 断言 | 验证方式 |
|------|---------|
| 实例 1 的 `queryParams` 修改不影响实例 2 | 打断点或 console 对比两 reactive 对象引用 |
| 实例 1 翻页（`queryParams.pageNum++`）不触发实例 2 的 `getList` | Network 面板观察请求数 |
| 实例 1 打开弹窗（`formDialog.open = true`）不影响实例 2 弹窗状态 | UI 观察 |
| 实例 1 的 `handleFormSuccess` 回调只刷新实例 1 的列表 | Network 面板，仅 1 个 list 接口请求 |
| 实例 2 使用 `staticColumns`，不发起 `listBusinessColumnSimple` 网络请求 | Network 面板无该接口调用 |

### P2 — form 同等改造

1. `createLcFormRuntime.js` + `LcForm.vue` 薄壳。
2. unpack 对齐；**保留 `innerMode` 全部分支**，仅继续恒真 v-if 清理。
3. **P2 提前设计 opts 边界**（即使 P1 阶段不实现），确保 list runtime 的 opts 接口设计不因 form 需求在 P2 推倒重来。

**P2 验收条件**：同一 form 实例 add/edit/view/audit 切换正常；form runtime opts 与 list runtime opts 设计风格一致。

### P3 — 硬裁与并集剪枝

1. 实例级 / 页级并集：无树则工厂或实例 opts 不含树；无 import 则无导入块等。
2. 删 AI JSDoc、互斥 layout CSS 死枝等噪音。

**P3 验收条件**：`showTree=false` 产物无 `el-tree` 相关代码；`showTree=true` 仍完整。

### P4（可选）— 过渡兼容

若线上存在大量旧扁平前缀解包页：Corrector/提示词双轨一段时间，或提供一次性迁移正则；新解包只出对象绑定。

---

## 7. 风险与约束

| 风险 | 缓解 |
|------|------|
| 抽 runtime 时改坏现网 LcList | P0 先只改组件、解包仍旧路径；金样回归后再切 P1 |
| 漏 sync 导致 build 旧 runtime | Dockerfile `test -f`；README/发版清单写明 |
| 页面优化正则失效 | P1 同步改 Helper/Corrector，并加单测（P1 必做项） |
| 工厂过胖 | P3 并集剪枝；勿为「可逆」保留死代码 |
| `mode` 被误裁 | 规范：运行时 mode 禁止按解包瞬间值硬删 |
| 两容器独立 | 运行时无跨容器依赖；仅构建期 sync |
| Vue 3 嵌套 Ref 在模板中解包失败 | 工厂函数导出统一用 `reactive({...})` 包装 |
| 多实例内存泄漏 | 工厂内部统一在 `onUnmounted` 显式解绑全局事件与定时器 |
| 多实例上下文混淆 | 禁用于工厂内部调用 `getCurrentInstance()` 或强 `inject` |
| `onMounted` 调用位置错误 | unpack 代码生成约束 + `test-unpack.js` 断言实例化位于顶层 |
| opts 中 Ref vs 字面量混用 | 工厂内统一 `unref(opts.xxx)`；薄壳与解包双路径均可正确工作 |
| `staticColumns` 漏传导致多余网络请求 | `test-unpack.js` 断言每个实例 opts 含 `staticColumns` 与 `instanceId` |
| LcRelateFormList 子 list 与顶层 list 状态混淆 | 每个实例独立调用 `createLcListRuntime`，P1 隔离断言覆盖 |

---

## 8. 成功标准

1. 同页 N 个 list：script 中 `function createLcListRuntime` **恰好 1 次**，实例配置约 O(N) 短块。
2. style 中 list/form 类型样式仍各一份。
3. 全拆全解包、关联多 tab 行为与现网一致。
4. UI / build 分容器部署：解包页可独立加载，不请求另一容器源码。
5. `showTree=false` 等静态关闭能力在产物中物理消失；页面优化文档标明不可加回。
6. form 多 mode 切换不受损。
7. 双实例解包页首屏无多余 `listBusinessColumnSimple` 网络请求（`staticColumns` 生效）。
8. 同页多实例字典类型重合时无重复 HTTP 网络请求（字典去重缓存生效）。
9. 模板访问 `lc_lclist_N.xxx` 无嵌套 Ref 未自动解包异常（`reactive` 包装生效）。
10. P1 阶段实例隔离断言（6.1 节）全部通过。

---

## 9. 关键文件清单（预期）

| 路径 | 变更 |
|------|------|
| `huidiandian-ui/src/components/lowCode/createLcListRuntime.js` | 新增 |
| `huidiandian-ui/src/components/lowCode/createLcFormRuntime.js` | 新增 |
| `huidiandian-ui/src/components/lowCode/LcList.vue` | 薄壳化（script < 100 行） |
| `huidiandian-ui/src/components/lowCode/LcForm.vue` | 薄壳化 |
| `lowcode-build-service/scripts/sync-lowcode-components.js` | FILES 增加 js |
| `lowcode-build-service/components/lowCode/*` | sync 产物 |
| `lowcode-build-service/unpack.js` | 注入工厂、实例化（含 staticColumns）、template 绑定 |
| `lowcode-build-service/test-unpack.js` | 多实例 / 单工厂 / 顶层调用 / staticColumns 断言 |
| `lowcode-build-service/Dockerfile*` | 存在性检查 |
| `huidiandian-expand/.../prompts/optimize/*`、`unpack-optimize/*` | 前缀约定（P1 必做） |
| `huidiandian-expand/.../helper/PageOptimize*.java` | 正则适配（P1 必做） |

---

## 10. 结论摘要

- **style**：已共用，保持。
- **script**：UI 抽出 `create*Runtime` 为唯一实现；unpack 内联一份 + N 次调用；template 绑 `lc_*_N.*`。
- **分容器**：UI 真相 → sync → build 镜像；解包内联，运行时两容器零文件耦合。
- **瘦身**：静态 props 硬裁；`mode` 保留；`staticColumns` 消除首屏元数据请求；页面优化只改现存代码。
- **落地**：P0 组件抽离 → P1 unpack list（含提示词同步）→ P2 form → P3 裁剪。
- **关键约束**：工厂调用必须在 `<script setup>` 顶层；opts 统一 `unref` 读取；P1 优化链路改造不可延期。
