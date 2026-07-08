# 📋 lc 自定义组件解构平铺（Unpack）方案 v4

## 1. 背景与目标

平台提供 **12 个 `lc-*` 前缀的低代码业务组件**（如 `lc-list`、`lc-form`、`lc-stats` 等），源码封装在 `huidiandian-ui/src/components/lowCode/` 目录下。

这些组件被高度封装后，页面里只能写标签和 props，**无法直接修改内部 template 结构、script 逻辑和 scoped 样式**。实施人员及 AI 一键编写若只产出 `<lc-xxx>` 标签页面，二次开发空间非常有限。

### 1.1 解包要解决什么

| 需求类型 | lc 组件模式 | 解包后 |
|----------|-------------|--------|
| 调整 DOM 结构（列顺序、区块布局） | ❌ 只能用 slot，能力有限 | ✅ 直接改 template |
| 修改数据加载、校验、交互逻辑 | ❌ 逻辑封在组件内 | ✅ 直接改 script |
| 自定义样式（颜色、间距、布局） | ❌ scoped 样式不可见 | ✅ 直接改 style |
| 合并/拆分组件区域 | ❌ 做不到 | ✅ 自由重组 |
| 插入自定义业务逻辑 | ❌ 只能外围包裹 | ✅ 在任意位置插入 |

**结论**：解包的目标是将页面从「配置式 lc 标签页」转换为「可完全编辑的 Vue 单文件源码」，支持 **结构、逻辑、样式** 的全量二次开发。

### 1.2 设计原则

1. **AI 生成阶段仍使用 lc 组件标签** — 保证生成质量、可校验性、提示词稳定性。
2. **一键编写完成后自动解包** — 默认输出可编辑源码，无需用户额外操作。
3. **仅解包 12 个 `lc-*` 业务组件** — 不含 `city-select`、`dynamic-renderer` 等非 lc 组件。
4. **保留手动解包按钮** — 用于历史页面、手写页面、自动解包失败后的补救。
5. **自动解包失败不降级** — 失败后报错，不回退到 lc 标签版本，用户可改用手动解包。
6. **解包后默认再走一轮 AI 优化（W4）** — 将解包产物与 W1 页面编排需求一并交给 AI，做结构整理、交互落地与 `TODO[unpack]` 收尾，再返回最终可编辑源码。

---

## 2. 解包范围

### 2.1 解包（12 个 lc-* 组件）

| 组件标签 | 源文件 | 备注 |
|----------|--------|------|
| `lc-list` | LcList.vue | |
| `lc-form` | LcForm.vue | |
| `lc-relate-form-list` | LcRelateFormList.vue | 已改造为无插槽扁平结构，见第 6 节 |
| `lc-stats` | LcStats.vue | |
| `lc-chart` | LcChart.vue | |
| `lc-button` | LcButton.vue | |
| `lc-button-link` | LcButtonLink.vue | |
| `lc-audit-record` | LcAuditRecord.vue | |
| `lc-todo-list` | LcTodoList.vue | |
| `lc-message-list` | LcMessageList.vue | |
| `lc-calendar` | LcCalendar.vue | |
| `lc-gantt` | LcGantt.vue | |

### 2.2 不解包

| 组件 | 原因 |
|------|------|
| `city-select` | 通用选择器，非 lc 业务组件 |
| `dynamic-renderer` | 动态渲染器，解包无意义 |
| 原生 `el-*` / 手写 HTML | 本来就在页面内，无需解包 |
| `v-for` 内的 `lc-*` | 运行时动态实例数，无法静态展开，保留标签 |

### 2.3 识别规则

标签名必须**同时满足**：
1. 以 `lc-` 开头（大小写不敏感）
2. 在 `COMPONENT_MAP` 白名单内（12 个）

---

## 3. 整体流程

### 3.1 一键编写流水线（主路径，默认自动解包）

```
W1 页面编排
    ↓
W2 统计/图表 SQL + 数据服务（可选）
    ↓
W3 AI 生成 lc 组件页面
    ↓
解包前校验：静态校验（lc 标签 props 完备性）+ Vite dry-run
    ↓
自动解包：将 12 个 lc-* 组件内联到页面
    ↓
解包后校验：Vite dry-run（确认内联代码可编译）
    ↓
W4 解包后 AI 优化：解包源码 + W1 页面需求 → 按需求整理/优化页面
    ↓
优化后校验：Vite dry-run（确认优化后仍可编译；不跑 lc 标签静态校验）
    ↓
保存源码 + 发布
    ↓
用户获得经需求落地的可完全编辑 Vue 单文件
```

### 3.2 手动解包（补充路径）

在页面模板设计工作台「代码编写」步骤，点击 **「解包 lc 组件」** 按钮，调用 `POST /ai/page/unpack`，将解包结果回填编辑器。

适用场景：
- 一键编写前的历史页面
- 用户手动编写含 lc 标签的页面
- 自动解包失败后的手动重试

### 3.3 页面优化（optimize，手动增量）

**不自动解包，也不替代 W4**。工作台「页面优化」是在**编辑器当前源码**上按用户输入的增量需求修改，适用于：

- 一键编写完成后的二次微调（W4 之后或跳过 W4 时）
- 历史页面、手写页面的局部改版
- 解包后用户补充的新需求

与 W4 的差异见 3.4.5。

### 3.4 解包后 AI 优化（W4，一键编写默认自动执行）

解包是**机械内联**，产物往往冗长：实例前缀变量、`TODO[unpack]` 占位、未串联的 emit、与 W1 编排意图未完全对齐的布局。W4 在解包校验通过后，将**解包源码**与**页面需求**再次发给 AI，按需求优化后再返回。

#### 3.4.1 触发与配置

- **一键编写主路径**：解包后 Vite 通过 → 自动进入 W4（默认开启，见第 10 节 `post-unpack-optimize`）。
- **手动解包路径**：默认**不自动** W4；用户可在编辑器用「页面优化」并输入需求，等价于对解包结果做一次手动 W4。
- **关闭 W4**：配置 `post-unpack-optimize: false` 时，解包校验通过后直接保存，跳过 AI 优化。

#### 3.4.2 输入组装

| 输入项 | 来源 | 用途 |
|--------|------|------|
| `{source_code}` | 解包引擎输出（已通过 Vite） | 待优化的完整 `.vue` 单文件 |
| `{requirement}` | W1 页面编排结果（布局、区块、交互、字段展示意图） | 优化目标与业务需求 |
| `{field_mapping}` | W1 字段映射 JSON | 约束字段名、中文标签 |
| `{detail_templates}` | 系统详情页路由列表 | 跳转链接、详情入口 |
| `{model_columns}` | 主表/关联表元数据摘要 | 防止 AI 臆造字段 |
| `{unpack_context}` | 解包元信息（实例前缀表、保留的 v-for 内 lc 标签、TODO 清单） | 约束 AI 不破坏隔离机制 |

**不再加载** lc 组件使用文档（`component_docs`）：此时页面已是平铺源码，继续喂 lc 标签规范反而可能诱导 AI 回退为 `<lc-*>` 标签。

#### 3.4.3 AI 优化目标（按 W1 需求）

W4 允许 AI 在**保持可编译**前提下做需求导向的整理，典型包括：

1. **布局与结构**：按 W1 编排调整区块顺序、分栏、卡片/弹窗结构、合并或拆分区域。
2. **交互落地**：将 `TODO[unpack]` 的 emit 占位接入页面级方法（保存后刷新列表、关闭弹窗、路由跳转等）。
3. **逻辑整理**：提取可复用的纯函数；合并重复的 `onMounted` 初始化（需注意多实例状态仍隔离）。
4. **样式微调**：在类型级 wrapper 下调整间距、配色、响应式，满足 W1 视觉意图。
5. **proxy / dialog 收尾**：按 5.6 将取消/返回等 DOM 查找改为 wrapper 定位。

#### 3.4.4 AI 硬性约束（Prompt 必须写明）

| 约束 | 说明 |
|------|------|
| **禁止回退 lc 标签** | 顶层不得重新引入 12 个 `lc-*` 业务组件标签；`v-for` 内原本保留的 lc 标签不得删除或静态展开 |
| **保留实例隔离** | 不得随意重命名/合并 `lc_lcform_1_*` 等实例前缀变量；若 W1 明确要求合并同类型区块，须同步改 template 绑定与 script |
| **保留类型级样式挂载** | 不得删除 `lc_lcform-wrapper` 等类型级 wrapper 类；同类 style 仍复用一份 |
| **字段白名单** | `row.xxx`、表单字段名必须来自 `{field_mapping}` / 元数据，禁止臆造 |
| **输出格式** | 完整 `.vue` 单文件，无 Markdown 说明文字 |

#### 3.4.5 W4 与手动页面优化对比

| 维度 | W4 解包后优化 | 手动 `/ai/page/optimize` |
|------|---------------|--------------------------|
| 触发 | 一键编写流水线自动 | 用户在工作台点击「页面优化」 |
| 时机 | 解包后、保存前 | 任意时刻 |
| 需求来源 | W1 编排结果（系统注入） | 用户对话框输入 |
| 输入代码 | 刚解包的平铺源码 | 编辑器当前源码（可能未解包） |
| 组件文档 | 不加载 lc 组件文档 | 仍加载全部组件文档 |
| 解包 | 不再解包 | 不自动解包 |
| 校验 | Vite dry-run | 当前无强制 Vite（可后续对齐） |

#### 3.4.6 失败与重试

```
解包后 Vite 失败 → 重试 W3（与现有一致），不回退 lc 标签
        ↓
W4 AI 优化失败 / 优化后 Vite 失败 → 仅重试 W4（携带上次错误与失败代码）
        ↓
W4 连续失败 → 降级保存「解包但未优化」版本，SSE 提示用户可手动页面优化
```

> W4 失败**可降级到解包版**（仍是可编辑平铺源码），与「解包失败不回退 lc 标签」策略不同：解包版已满足可编辑目标，缺的是需求落地与代码整理。

#### 3.4.7 接口与实现要点

- 后端新增 `LowcodeUnpackOptimizeService`（或 `LowcodeWritePostUnpackService`），由 `LowcodeWriteVueBuildService` 在解包成功后调用。
- Prompt 模板：`prompts/unpack-optimize/system-prompt.txt`、`user-prompt.txt`（可参考 `PageOptimizePromptHelper` 加载方式）。
- LLM 调用：`agentLlmClient.generate("write-w4-unpack-optimize", ...)`，temperature 建议 `0.3`（比 W3 低，减少结构性漂移）。
- 复用 `LowcodeVueTextUtil.cleanCodeBlock` 提取代码；优化后走 `buildServiceClient.validateVueSource`。
- SSE 进度文案示例：`正在按页面需求优化解包后的源码...` → `优化完成，正在进行 Vite 校验...`。

---

## 4. 多实例隔离机制

> 解包引擎基于 **AST** 处理，而非字符串/正则替换：SFC 用 `@vue/compiler-sfc` 拆分，`<script setup>` 用 Babel 做作用域感知改写，`<template>` 用 `@vue/compiler-dom` 遍历表达式节点，`<style>` 用 postcss 处理选择器。字符串正则无法区分标识符、成员访问、字符串字面量与 HTML 文本，是本方案早期版本的主要缺陷来源。

### 4.1 实例 ID 分配

解包引擎维护**按组件名分组的递增计数器**，扫描 template 时，为每个 `lc-xxx` 标签分配两级标识：

| 级别 | 形式 | 作用域 | 用途 |
|------|------|--------|------|
| **实例级前缀** | `lc_lcform_1_` | 每个实例唯一 | script 变量、template 表达式重命名（状态隔离） |
| **类型级 wrapper 类** | `lc_lcform-wrapper` | 同类型所有实例共享 | style 挂载点（一份样式覆盖全部同类实例） |
| **实例级 wrapper 类** | `lc_lcform_1-wrapper` | 每个实例唯一 | 仅供 JS DOM 定位（见 5.6） |

```
第 1 个 <lc-form>   → 实例前缀 lc_lcform_1_，wrapper 类 "lc_lcform-wrapper lc_lcform_1-wrapper"
第 2 个 <lc-form>   → 实例前缀 lc_lcform_2_，wrapper 类 "lc_lcform-wrapper lc_lcform_2-wrapper"
第 1 个 <lc-stats>  → 实例前缀 lc_lcstats_1_，wrapper 类 "lc_lcstats-wrapper lc_lcstats_1-wrapper"
```

组件 template 用**双类 wrapper div** 包裹（类型级 + 实例级），闭合 HTML 作用域：

```html
<div class="lc_lcform-wrapper lc_lcform_1-wrapper"> <!-- 原 LcForm template，实例 1 --> </div>
<div class="lc_lcform-wrapper lc_lcform_2-wrapper"> <!-- 原 LcForm template，实例 2 --> </div>
```

> **关键**：script/template 按实例隔离（每实例独立状态），但同类型组件的 scoped 样式内容逐字相同，可**合并为一份**挂在类型级 `lc_lcform-wrapper` 下，避免 CSS 随实例数线性膨胀。见第 6 节。

### 4.2 Template 表达式重命名

仅用 wrapper div 包裹**不足以**完成解包：组件 template 中对 `<script setup>` 顶层绑定的所有引用，必须与 script 重命名同步加前缀，否则解包后模板引用到不存在的变量，整段渲染失败。

用 `@vue/compiler-dom` 将 template 解析为 AST，遍历下列位置的表达式并对其中引用的**组件顶层绑定**加前缀（`v-for` / `v-slot` 的作用域局部变量不加）：

- 插值 `{{ ... }}`
- 指令值：`v-if` / `v-for` / `v-model` / `:prop` 动态绑定 / `@event`
- 动态 `:class` / `:style`
- 模板 ref 字符串 `ref="formRef"`（改为 `ref="lc_lcform_1_formRef"`）
- `props.xxx` 成员访问整体替换为局部变量名

```html
<!-- 原 LcForm template -->
<el-form ref="formRef" :model="form" :rules="rules">
  <el-col v-for="col in activeColumns" :key="col.columnName">
    <el-input v-model="form[col.columnName]" />
    <related-field :table-name="props.tableName" />
  </el-col>
</el-form>

<!-- 解包后实例 1 -->
<el-form ref="lc_lcform_1_formRef" :model="lc_lcform_1_form" :rules="lc_lcform_1_rules">
  <el-col v-for="col in lc_lcform_1_activeColumns" :key="col.columnName">  <!-- col 是循环局部变量，不加前缀 -->
    <el-input v-model="lc_lcform_1_form[col.columnName]" />
    <related-field :table-name="lc_lcform_1_tableName" />  <!-- props.tableName → 局部变量 -->
  </el-col>
</el-form>
```

**禁止用字符串替换处理 template**：会误伤 HTML 文本节点、静态属性值和占位符文案（如 `placeholder="请输入姓名"`）。

---

## 5. Script 合并算法

### 5.1 Import 去重提升

收集所有待解包组件的 import 语句，去重后统一合并到宿主页面 `<script setup>` 顶部，**不重复声明**：

```js
// 两个 LcForm 都有下列 import，合并后只保留一份
import { ref, reactive, onMounted, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
```

去重按 import 来源与类型分别处理：

- **具名导入**（`import { ref, watch } from 'vue'`）：按模块合并 specifier 集合，取并集。
- **默认导入**（`import request from '@/utils/request'`）：按模块路径去重；若不同组件对同一模块用了不同本地名（如 `request` vs `req`），保留其一并用 Babel rename 统一引用。
- **命名空间导入**（`import * as X from '...'`）：按模块 + 本地名去重。

### 5.2 Props 标签属性 → 前缀局部变量

根据标签上的属性值（静态或动态绑定）在页面 script 中声明对应变量：

```html
<!-- 标签 -->
<lc-form table-name="doc_order" mode="add" :id="recordId" />
```

```js
// 解包后生成
const lc_lcform_1_tableName = ref('doc_order')   // 静态 → ref()
const lc_lcform_1_mode = ref('add')
const lc_lcform_1_id = computed(() => recordId)   // 动态绑定 → computed
```

未传入的 prop 从组件 `defineProps` 的 `default` 中取值初始化。

补充规则：

- `props.xxx` 的成员访问：template 中改写为对应局部变量名（Vue 自动 unwrap）；**script 中改写为 `局部变量.value`**（否则会把 Ref 对象赋给 `listColumns` 等，或对 Ref 调用 `.startsWith`）。`props` 标识符本身随 `defineProps` 一并删除。
- template 中裸用的 prop 名（如 `v-if="showTree"`）同步改写为前缀局部变量；若存在同名顶层绑定则优先匹配顶层绑定。
- `default` 为工厂函数（`default: () => ({})`）时，用工厂函数的返回值初始化 ref。
- `required: true` 的 prop 若标签未传值，解包前静态校验应报错（缺参不放行）。
- prop 的 `validator` 在解包后失去意义，直接丢弃。

### 5.3 顶层声明重命名（Babel 作用域绑定）

用 Babel 解析 script AST，通过 `path.scope.rename(oldName, newName)` 对每个顶层绑定做**作用域感知**重命名，自动同步其全部引用。相比字符串/正则替换，AST 重命名能正确处理：

- 不误伤字符串字面量、注释、模板文本中的同名词。
- 正确区分 `props.tableName` 的成员访问与裸标识符。
- 遵守词法作用域：函数内部同名的局部变量、参数不会被误改。

```js
// 原 LcForm.vue
const loading = ref(false)
const form = reactive({})
async function handleSubmit() {
  if (!formRef.value) return
}

// 解包后实例 1（Babel rename，引用自动同步）
const lc_lcform_1_loading = ref(false)
const lc_lcform_1_form = reactive({})
async function lc_lcform_1_handleSubmit() {
  if (!lc_lcform_1_formRef.value) return
}
```

涵盖范围：`ref` / `reactive` / `computed` / `function` / 箭头函数 / `watch` / 顶层 `const`（如 `UPLOAD_COMPONENTS`）/ 顶层 helper 函数（如 `safeJsonParse`）。

### 5.4 编译宏处理（defineProps / defineEmits / defineExpose）

`<script setup>` 的编译宏在解包后无宿主组件语义，需删除或改写：

- `defineProps(...)` → 删除，其 props 已由 5.2 转为局部 ref/computed。
- `defineEmits(...)` → 删除，`emit` 调用按 5.5 处理。
- `defineExpose({...})` → 删除。解包后无父组件调用暴露成员；若宿主页面确需触发（如外部调用 `handleSubmit`），改为直接调用重命名后的局部函数。

### 5.5 emit 调用处理

组件内 `emit('success', data)` 解包后无父级监听，需按事件语义转换：

- 默认策略：转为**占位注释 + TODO**，保留调用参数，提示实施人员接入宿主页面逻辑。

```js
// 原：emit('success', res.data)
// TODO[unpack]: 原 lc-form 实例 1 的 success 事件，请在此接入宿主页面后续逻辑（参数: res.data）
```

- 若标签上原本绑定了事件处理器（`<lc-form @success="onSaved" />`），解包时将 `emit('success', x)` 直接替换为对宿主页面已声明方法的调用 `onSaved(x)`。

### 5.6 getCurrentInstance / proxy 处理

`const { proxy } = getCurrentInstance()` 解包后拿到的是**宿主页面实例**，`proxy.$el` 指向整页根节点而非组件区域，依赖它的逻辑（如 LcForm 取消按钮的 `.closest('.el-dialog')`）语义会漂移。

- 保留页面级 `getCurrentInstance()`（页面本就有实例），但对依赖 `proxy.$el` 的 DOM 查找，改为从 wrapper 元素起查：`document.querySelector('.lc_lcform_1-wrapper')?.closest('.el-dialog')`。
- `proxy.$tab` / `proxy.$router` 等全局属性在页面实例上同样可用，无需改写。
- 无法自动迁移的片段，标注 `TODO[unpack]` 而非静默注释，避免行为无声丢失。

### 5.7 生命周期钩子直接并入

Vue 3 的 `onMounted` 等生命周期 API 支持在同一 `<script setup>` 内**多次声明**，按顺序全部执行，无需合并逻辑：

```js
onMounted(async () => { await lc_lcform_1_loadModelColumns() })  // 实例 1
onMounted(async () => { await lc_lcform_2_loadModelColumns() })  // 实例 2 — 合法，均执行
```

### 5.8 最终合并位置

```
宿主页面 <script setup>:
  [原有逻辑]
  // --- 解包自 lc-form 实例 1 ---
  const lc_lcform_1_tableName = ref('doc_order')
  const lc_lcform_1_loading = ref(false)
  ...
  // --- 解包自 lc-form 实例 2 ---
  const lc_lcform_2_tableName = ref('doc_audit')
  ...
```

---

## 6. Style 合并算法

### 6.1 类型级 Wrapper 前缀（同类样式复用）

用 postcss + postcss-selector-parser 解析样式，遍历每条规则的选择器插入**类型级** wrapper 前缀（如 `.lc_lcform-wrapper`），**非实例级**（`.lc_lcform_1-wrapper`）。同类型组件的 scoped 样式内容逐字相同，**每种组件类型只生成并合并一份 CSS**，挂到类型级 wrapper 下，所有同类实例共享。

**类名字符串本身不重命名**（仅追加类型级前缀），因此 template 动态生成的同名类（如 `:class="\`layout-${layoutMode}\`"` 得到的 `layout-compact`）仍能命中对应 CSS 规则。实例级 wrapper 类（`.lc_lcform_1-wrapper`）**不参与 style 选择器**，仅供 JS DOM 定位（见 5.6）。

```css
/* 原 LcForm.vue <style scoped> */
.form-footer-actions { margin-top: 30px; }
.lc-form-wrapper { width: 100%; }

/* 解包后（lc-form 类型，一份覆盖全部实例） */
.lc_lcform-wrapper .form-footer-actions { margin-top: 30px; }
.lc_lcform-wrapper .lc-form-wrapper { width: 100%; }
```

### 6.2 多选择器、后代选择器正确处理

逗号分隔的多选择器，每个选择器各自加前缀：

```css
/* 原 */
h1, h2 { font-weight: bold; }
.card .title { color: blue; }

/* 解包后 */
.lc_lcform-wrapper h1,
.lc_lcform-wrapper h2 { font-weight: bold; }
.lc_lcform-wrapper .card .title { color: blue; }
```

### 6.3 `:deep()` 展开

```css
/* 原 */
:deep(.el-input__inner) { border: none; }

/* 解包后（展开 deep，改为类型级 wrapper 前缀穿透） */
.lc_lcform-wrapper .el-input__inner { border: none; }
```

`:deep()` 与外层选择器组合时，前缀加在最外层，`:deep()` 括号内内容原样保留穿透：

```css
/* 原 */
.layout-compact :deep(.el-form-item) { margin-bottom: 14px; }

/* 解包后 */
.lc_lcform-wrapper .layout-compact .el-form-item { margin-bottom: 14px; }
```

### 6.4 `@keyframes` 按类型重命名（同类复用一份）

同名动画按**组件类型**重命名一份即可（跨类型才需防冲突），同类多实例不重复生成：

```css
/* 解包后（lc-form 类型，一份） */
@keyframes lc_lcform_fadeIn {
  from { opacity: 0; transform: translateY(6px); }
  to   { opacity: 1; transform: translateY(0); }
}
.lc_lcform-wrapper .animate-fade-in {
  animation: lc_lcform_fadeIn 0.4s ease-out;
}

/* lc-stats 类型独立一份 */
@keyframes lc_lcstats_fadeIn { ... }
```

### 6.5 `@media` 内选择器同样加前缀

```css
/* 原 */
@media (max-width: 768px) {
  .form-footer-actions { flex-direction: column; }
}

/* 解包后 */
@media (max-width: 768px) {
  .lc_lcform-wrapper .form-footer-actions { flex-direction: column; }
}
```

### 6.6 最终合并位置

每种组件类型的 CSS **只追加一份**到宿主页面 `<style scoped>` 块末尾。若用户解包后需对某个实例做差异化样式，可手动再写实例级选择器（`.lc_lcform_1-wrapper ...`）覆盖。

```css
/* 宿主页面原有样式 */
.page-container { padding: 20px; }

/* --- 解包自 lc-form 类型（一份，覆盖全部 lc-form 实例）--- */
.lc_lcform-wrapper .form-footer-actions { ... }
@keyframes lc_lcform_fadeIn { ... }

/* --- 解包自 lc-list 类型 --- */
.lc_lclist-wrapper .el-table { ... }
```

---

## 7. 解包后页面结构示例

```vue
<template>
  <div class="page-container">
    <!-- 原 <lc-list> 完整 template -->
    <div class="lc_lclist-wrapper lc_lclist_1-wrapper">...</div>
    <!-- 原 <lc-form> 完整 template -->
    <div class="lc_lcform-wrapper lc_lcform_2-wrapper">...</div>
  </div>
</template>

<script setup>
// 去重后的 import（所有组件共用）
import { ref, reactive, onMounted, computed } from 'vue'
import request from '@/utils/request'

// 页面级逻辑（W4 可能在此接入保存后刷新、路由跳转等）

// --- 解包自 lc-list 实例 1 ---
const lc_lclist_1_tableName = ref('doc_order')
const lc_lclist_1_loading = ref(false)
// ... 原 LcList.vue 全部逻辑
onMounted(async () => { await lc_lclist_1_loadData() })

// --- 解包自 lc-form 实例 2 ---
const lc_lcform_2_tableName = ref('doc_order')
const lc_lcform_2_form = reactive({})
// ... 原 LcForm.vue 全部逻辑
onMounted(async () => { await lc_lcform_2_loadModelColumns() })
</script>

<style scoped>
/* 页面样式 */
.page-container { padding: 20px; }

/* --- 解包自 lc-list 类型（一份，全部实例共享）--- */
.lc_lclist-wrapper .el-table { border-radius: 8px; }

/* --- 解包自 lc-form 类型 --- */
.lc_lcform-wrapper .form-footer-actions { margin-top: 30px; }
@keyframes lc_lcform_fadeIn { from { opacity: 0; } to { opacity: 1; } }
</style>
```

> W4 优化后：template 布局可能按 W1 重排，`TODO[unpack]` 被替换为页面级方法调用，script 可能提取公共 helper，但实例前缀变量与类型级 wrapper 类应保留（除非 W1 明确要求合并）。

---

## 8. LcRelateFormList 特殊处理

### 8.1 历史问题

原 `LcRelateFormList.vue` 存在以下阻碍解包的结构：

| 障碍 | 表现 |
|------|------|
| `useAttrs()` + `v-bind="tabAttrs"` | 动态收集父 attrs，解包后无父组件，行为静默丢失 |
| `$slots['add-icon']` 运行时检测 | 解包后 slot 不存在，模板判断恒为 `false` |
| template 三段重复（A/B/C 显示模式） | 解包后页面膨胀 ~600 行重复代码 |
| 6 处 `<slot>` 扩展点 | 解包后无父传内容，渲染 fallback |

### 8.2 已完成改造（v3 状态）

**改造后文件**：[LcRelateFormList.vue](file:///c:/projects/base-ry/huidiandian-ui/src/components/lowCode/LcRelateFormList.vue)

- ✅ 删除 `useAttrs` import 及 `tabAttrs` computed，新增 `tabType` prop 显式传递
- ✅ 删除所有 6 处 `<slot>`（label / form / list / add-icon），改为直接渲染内容
- ✅ 删除 `$slots['add-icon']` 运行时检测块
- ✅ 三段 A/B/C 显示模式各自内联了 LcForm/LcList 的渲染逻辑（扁平结构）
- ✅ 移除 `customClass` / `customStyle` prop（解包后由宿主页面直接控制样式）

### 8.3 v-for 内的嵌套 lc 组件

`LcRelateFormList` 内部的 `lc-form` / `lc-list` 写在 `v-for` 循环内：

```html
<template v-if="isOneToOne(field)">
  <lc-form :table-name="field.relate" ... />  <!-- 循环体内，运行时 N 个实例 -->
</template>
```

**处理策略：保留 `v-for` 结构，不对循环体内的 lc 组件做静态解包**。
- Script 中无法为运行时动态数量的实例预先声明 N 份变量
- 循环体内的 `lc-form`/`lc-list` 由 Vue 组件系统自行管理，样式已由各组件 scoped 控制
- 解包结果仍是完整 Vue 源码，已可自由修改外层结构、tab/collapse 逻辑等

---

## 9. 校验策略

| 阶段 | 校验内容 | 说明 |
|------|----------|------|
| 解包前 | 静态校验 + Vite dry-run | 确保 AI 生成的 lc 组件页面合法 |
| 解包后 | 仅 Vite dry-run | 确认内联后语法、import、依赖正确 |
| W4 优化后 | 仅 Vite dry-run | 确认 AI 优化后仍可编译 |
| 解包后 / W4 后 | 不跑 lc 标签静态校验 | 标签已不存在，规则不适用 |
| W4 优化后（可选） | 解包约束静态检查 | 检测是否重新引入顶层 `lc-*`、是否破坏类型级 wrapper 类 |

### 失败处理

- 解包失败或解包后 Vite 失败 → 重试 W3 生成（与现有 retry 机制一致）。
- **解包失败不回退到未解包版本**，避免用户以为已是可编辑源码实际仍是 lc 标签。
- W4 失败或优化后 Vite 失败 → **仅重试 W4**（携带错误信息与上次代码）。
- W4 连续失败 → **降级保存解包版**（未优化但可编辑），SSE 提示用户可手动「页面优化」。
- 连续解包失败后报错，用户可尝试手动解包。

---

## 10. 配置项

```yaml
huidiandian:
  agent:
    write:
      auto-unpack-lc-components: true   # 一键编写后自动解包，默认 true
      post-unpack-optimize: true        # 解包后自动 W4 AI 优化，默认 true
```

- `auto-unpack-lc-components`：`true`（默认）一键编写输出内联可编辑源码；`false` 保持 lc 标签，用户手动点解包。
- `post-unpack-optimize`：`true`（默认）解包后将源码 + W1 需求送 AI 优化再保存；`false` 解包校验通过后直接保存。

---

## 11. 系统变更清单

### 11.1 编译服务层（Node.js Build Service）

| 文件 | 状态 | 说明 |
|------|------|------|
| `lowcode-build-service/unpack.js` | ✅ 已实现 | 解包引擎（AST 驱动）：compiler-sfc 拆包、Babel 作用域重命名、compiler-dom 定位重命名 template、postcss 前缀 style；含 COMPONENT_MAP 白名单、props→ref/computed、emit→TODO、编译宏删除 |
| `lowcode-build-service/server.js` | ✅ 已添加 | `POST /unpack-components` 接口（token 鉴权，复用 /validate 模式） |
| `lowcode-build-service/test-unpack.js` | ✅ 已新增 | 单/多实例 + v-for 保留 smoke test，解包后过 validateVueSource |

### 11.2 后端服务层（Java Spring Boot）

| 文件 | 状态 | 说明 |
|------|------|------|
| `LowcodeBuildServiceClient.java` | ✅ 已实现 | `unpackComponents(String)` 返回 `UnpackResult`；抽出公共 POST，新增 `/unpack-components` 端点调用 |
| `LowcodeWriteVueBuildService.java` | ✅ 已接入 | Vite 通过后：解包 → 解包后 Vite → W4 优化 → 保存；解包/Vite 失败重试 W3 |
| `LowcodeUnpackOptimizeService.java` | ✅ 已实现 | W4：组装 Prompt、temperature 0.3、自纠错重试、失败降级为解包版 |
| `UnpackOptimizePromptHelper.java` | ✅ 已新增 | 加载 `prompts/unpack-optimize/*.txt` |
| `LowcodeAgentProperties.java` | ✅ 已新增 | `huidiandian.agent.write.auto-unpack-lc-components`、`post-unpack-optimize` 配置项 |
| `PageOptimizeController.java` | ✅ 已实现 | `POST /ai/page/unpack` 手动解包；现有 `/ai/page/optimize` 保持不变 |

### 11.3 前端工作台（Vue UI）

| 文件 | 状态 | 说明 |
|------|------|------|
| `ai/write/index.vue` | ✅ 已实现 | 「解包 lc 组件」按钮 + `handleUnpackComponents`，调用 `/ai/page/unpack` 回填编辑器 |

### 11.4 已完成的组件改造

| 文件 | 状态 | 说明 |
|------|------|------|
| `LcRelateFormList.vue` | ✅ 已改造 | 删除所有插槽、useAttrs、$slots，扁平化结构 |
| `LcRelateFieldPane.vue` | ✅ 已创建 | （备用）单字段渲染单元，现已内联回主组件 |

### 11.5 Prompt 模板（W4）

| 文件 | 状态 | 说明 |
|------|------|------|
| `prompts/unpack-optimize/system-prompt.txt` | ✅ 已新增 | 平铺源码优化专家：禁止回退 lc 标签、保留实例前缀与类型级 wrapper |
| `prompts/unpack-optimize/user-prompt.txt` | ✅ 已新增 | 占位符：`{requirement}` `{source_code}` `{field_mapping}` `{unpack_context}` 等 |

---

## 12. 风险与限制

| 风险 | 影响 | 缓解 |
|------|------|------|
| **不可逆** | 解包后无法还原为 lc 标签 | 依赖版本历史 |
| **代码体积膨胀** | 单文件可能数千行 | W4 可做结构整理；可接受 |
| **组件升级不同步** | LcList 等升级不自动同步到已解包页面 | 新页面走自动解包 |
| **W4 破坏实例隔离** | AI 合并/重命名前缀变量导致多实例状态串扰 | Prompt 硬性约束 + 可选解包约束静态检查 |
| **W4 回退 lc 标签** | AI 重新引入 `<lc-form>` 等，抵消解包价值 | 优化后检测顶层 lc 标签，失败重试 W4 |
| **proxy / getCurrentInstance 语义漂移** | proxy.$el 变为整页根节点，取消按钮的 dialog 查找失准 | 见 5.6；W4 负责收尾 `TODO[unpack]` |
| **watch props 退化** | 静态 prop 转固定 ref 后不再响应外部变化 | 动态绑定（转 computed）保留 watch；W4 按需求补 watch |
| **v-for 内嵌 lc 组件** | 无法静态展开为多实例变量 | 保留 v-for 结构，不对内部 lc 组件二次解包 |
| **build-service 依赖** | 解包与校验需 lowcode-build-service 在线 | 与现有 Vite 校验同一依赖 |
| **W4 失败** | 页面停留在机械解包版，需求未完全落地 | 降级保存解包版 + 提示手动「页面优化」 |

---

## 13. 实施阶段

| 阶段 | 内容 | 验证 |
|------|------|------|
| **Phase 1（已完成）** | LcRelateFormList 改造：删除插槽/useAttrs/三段重复，扁平化结构 | 页面功能正常，无 console 报错 |
| **Phase 2（已完成）** | 实现 `unpack.js` 解包引擎：COMPONENT_MAP 白名单、多实例前缀、script/style 合并算法 | `test-unpack.js` 单/多实例通过，解包后过 validateVueSource |
| **Phase 3（已完成）** | 流水线接入：W3 → 解包 → 解包后 Vite；`auto-unpack-lc-components` 配置项 | 代码已接入，待端到端联调 |
| **Phase 4（已完成）** | W4 解包后 AI 优化：`LowcodeUnpackOptimizeService` + Prompt + 优化后 Vite；`post-unpack-optimize` 配置项 | 代码已接入，待端到端联调 |
| **Phase 5（已完成）** | 体验：解包按钮 + `/ai/page/unpack` 手动解包 | 前端可手动解包回填 |

---

## 14. 验证方案

### 14.1 自动测试

- 典型页面解包单测：list + form、stats + chart、同页多实例。
- 解包前后、W4 优化后 Vite dry-run 均通过。
- W4 单测：输入机械解包产物 + mock W1 需求，断言不引入顶层 `lc-*`、保留类型级 wrapper 类。

### 14.2 手动功能测试

1. 登录页面模板设计工作台，执行 **AI 一键编写**。
2. 编写完成后，检查编辑器代码：
   - `<template>` 中无顶层 `<lc-*>` 标签（`v-for` 内保留的除外），已平铺为原生 HTML。
   - `<script setup>` 顶部合并了组件 import，声明了 `lc_xxx_N_` 前缀变量。
   - `<style scoped>` 中同类组件样式按类型级 wrapper 复用一份。
   - `TODO[unpack]` 已被 W4 替换为页面级交互逻辑（或配置关闭 W4 时仍存在占位）。
3. 对照 W1 编排意图，确认布局区块、保存后刷新、跳转等行为符合需求。
4. 在编辑器中修改 template 结构、script 逻辑、style 样式，保存并预览，确认生效。
5. 对历史 lc 标签页面，点击「解包 lc 组件」手动解包，再用「页面优化」输入需求，确认等价于手动 W4。

---

## 15. 方案摘要

> **一键编写先用 lc 组件保证 AI 生成质量，再自动解包转为完整 Vue 源码，最后将解包产物与 W1 页面需求送 AI（W4）做需求落地与代码整理后返回。**
> 
> 解包引擎基于 AST（compiler-sfc / Babel / compiler-dom / postcss）：script/template 按实例前缀隔离，style 按类型级 wrapper 同类复用一份。W4 在 Vite 校验通过后按 W1 需求优化布局与交互、收尾 `TODO[unpack]`，且禁止回退 lc 标签。W4 失败可降级保存解包版，用户可手动「页面优化」补救。
