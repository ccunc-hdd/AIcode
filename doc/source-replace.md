# 路线A：组件源码副本替换（Source-Replace）方案

## 1. 背景与目标

现状：一键编写使用 `lc-*` 自定义业务组件后，**功能点可用**，但由于组件内部封装导致：

- **无法自定义布局**（改 DOM 结构、区块顺序、插入自定义区域）
- **无法自定义渲染**（改列模板、插按钮区、改交互与加载逻辑）
- **样式改动受限**（只能外围覆盖，无法直接改组件 scoped 样式与结构耦合样式）

因此需要一种方式：在不破坏功能正确性的前提下，让页面获得**可编辑源码**。

### 1.1 路线A核心思想

将“解包”从 **AST 平铺单文件** 改为 **生成页面私有的组件源码副本**：

- 宿主页面 `Page.vue` 保留页面编排（布局、区块组合、props 传参）。
- 将平台公共组件（如 `LcList.vue`）**复制**为该页面私有副本 `components/LcList_1.vue`。
- 宿主通过相对路径 `import` 使用副本：`import LcList_1 from './components/LcList_1.vue'`。
- 二次开发时直接修改 `components/LcList_1.vue` 的 template/script/style，实现 **DOM/逻辑/样式** 全量自定义。

### 1.2 相比 AST 平铺（unpack）的正确性优势

对照现有 `lowcode-build-service/unpack.js`，副本方案天然规避两类高风险改写：

- **事件不丢**：`unpack.js` 会把组件内 `emit(...)` 整体替换为 `undefined` + `TODO` 注释（事件链断裂，需手工在宿主接回）。副本保留 `defineEmits/emit`，`@xxx` 事件原生可用。
- **样式天然隔离**：`unpack.js` 用 postcss 给选择器加类型 wrapper 前缀并展开 `:deep()`（逻辑复杂、易错）。副本作为真实子组件，`<style scoped>` 原生生效，无需任何选择器改写。
- **无作用域重命名风险**：副本不做 `props→ref/computed`、Babel `scope.rename` 等语义改写，运行时行为与平台组件完全一致。

## 2. 设计原则

1. **功能优先稳定**：避免 AST 级重命名、props→ref 等语义改写带来的运行时风险。
2. **页面私有可编辑**：副本只对当前页生效，不影响平台全局公共组件。
3. **可回退**：未替换/无副本的旧页面仍按单文件 `vue_source` 逻辑运行。
4. **构建可编译**：副本文件必须在 build workspace 中落盘，Vite 真实解析相对路径。
5. **安全**：限制 companion 文件路径，仅允许写入 `components/*.vue`，禁止路径穿越。

## 3. 现状约束（需要改造点）

### 3.1 存储只有单文件

`SysLcPageSource` 仅有 `vueSource`：

- `huidiandian-expand/huidiandian-lowCode/src/main/java/com/huidiandian/lowcode/domain/SysLcPageSource.java`
- `huidiandian-expand/huidiandian-lowCode/src/main/java/com/huidiandian/lowcode/domain/SysLcPageVersion.java`

因此路线A必须新增“附属文件（companion files）”存储。

### 3.2 构建只写 Page.vue

`lowcode-build-service/build.js` 的 `buildPage` 当前只落盘：

- `workspace/{pageCode}_{version}/Page.vue`
- `workspace/{pageCode}_{version}/main.js`

需要支持将 `components/*.vue` 一并写入 workspace。

### 3.3 Java 侧存在相对 import 改写风险

`LowcodeVueTextUtil.rewriteRelativeVueComponentImports` 会把 `./Xxx.vue` 改写成 `@/components/lowCode/Xxx.vue`：

- `huidiandian-expand/huidiandian-ai/src/main/java/com/huidiandian/ai/service/lowcode/helper/LowcodeVueTextUtil.java`

路线A必须确保：**宿主对 `./components/...` 的相对 import 不会被改写**，否则副本会被“指回”公共组件。

注意：`rewriteRelativeVueComponentImports` 在流水线中被调用 **两次**（`LowcodeWriteVueBuildService` 第 215、230 行），source-copy 分支必须对宿主 `Page.vue` **整体不调用**该方法，而非仅排除 `./components/`。

### 3.4 构建 transform 会把相对 `.vue` 打成 window 桩（关键）

`lowcode-build-service/build.js` 的 `transformVueSource` 有 **三处** 正则会把相对 `.vue` import 降级为 `window.$1` 全局桩（第 56-59、60-66、563-567 行）。它们会同时误伤：

- 宿主 `import LcList_1 from './components/LcList_1.vue'` → 打成桩，方案整体失效；
- 副本内 `import DynamicRenderer from './DynamicRenderer.vue'` → 打成桩，“依赖可编辑”失效。

### 3.5 副本携带大量平台传递依赖（关键）

平台组件（如 `LcList.vue`）import 了 `@/utils/request`、`@/api/lowCode/*`、`@/store/modules/*`、`element-plus`、`vue-router` 等。这些在 build workspace 中无真实模块，必须经 `transformVueSource` 现有的 `window.__HC_*` mock 规则处理（build.js 第 425-545 行，本为 unpack 场景所建，副本依赖集合与之一致，可直接复用）。但该 transform 目前**只作用于 `Page.vue`**（build.js 第 732 行），副本文件不会被处理。

## 4. 目标产物形态

### 4.1 工作区目录（build workspace）

```text
workspace/{pageCode}_{version}/
  Page.vue
  main.js
  components/
    LcList_1.vue
    LcForm_1.vue
    DynamicRenderer.vue   # 如副本内部存在相对依赖，按需一起复制
```

### 4.2 宿主页面引用方式

```vue
<script setup>
import LcList_1 from './components/LcList_1.vue'
</script>

<template>
  <LcList_1 table-name="lc_xxx" :show-tree="true" :custom-columns="customCols" />
</template>
```

### 4.3 二次开发方式

- **改列/改 DOM/改逻辑/改样式**：编辑 `components/LcList_1.vue`
- **改页面编排**：编辑 `Page.vue`
- **不修改**：平台公共 `huidiandian-ui/src/components/lowCode/LcList.vue`

## 5. 数据模型与存储方案（推荐）

在 `sys_lc_page_source` 与 `sys_lc_page_version` 各新增字段：

- `companion_files` LONGTEXT NULL  
  JSON 字典：`{ "components/LcList_1.vue": "<完整SFC文本>", ... }`

说明：

- `vue_source` 仍保存宿主 `Page.vue`。
- `companion_files` 仅存页面私有文件，路径统一以 `components/` 开头。
- 套件导出/安装（如大 JSON 元数据）需透传 `companion_files`。

## 6. Source-Replace 引擎（Node Build Service 新增能力）

### 6.1 新增接口

在 `lowcode-build-service/server.js` 增加：

- `POST /source-replace-components`
  - 入参：`{ vueSource: string }`
  - 出参：`{ success, replaced, count, vueSource, companionFiles }`

鉴权同 `/unpack-components`（沿用 `x-build-token`）。

### 6.2 引擎逻辑（不做 AST 平铺）

新增 `lowcode-build-service/source-replace.js`（或并入 `unpack.js` 作为另一种 mode）。**引擎很小，应尽量复用 `unpack.js` 已有能力**：`findTopLevelLcTags`（定位 + v-for 内保留策略）、`COMPONENT_MAP`、`loadComponentSfc`。副本方案不做 script/style 的 AST 改写，因此不需要 Babel/postcss 那套逻辑。核心步骤：

1. 复用 `findTopLevelLcTags` 定位宿主 `Page.vue` `<template>` 的顶层 `lc-*` 标签。
2. 对每个命中实例（**按实例复制**），生成页面私有副本文件：
   - `lc-list` 第 1 个实例 → `components/LcList_1.vue`（从平台 `huidiandian-ui/src/components/lowCode/LcList.vue` 读取整份 SFC）
   - `lc-list` 第 2 个实例 → `components/LcList_2.vue`；`lc-form` → `components/LcForm_1.vue`
   - 同页多个同类实例产生多份内容相同的副本，以支持各实例独立二次开发。
3. **递归复制传递依赖**：若副本存在相对依赖（`from './DynamicRenderer.vue'`，`LcList.vue` 第 516 行确实存在），在平台目录找到并复制到 `components/`；被复制文件需再次扫描其相对依赖，**递归处理**直至闭包完整。
   - `.vue` 相对依赖：复制并保留相对 import。
   - **非 `.vue` 相对依赖**（如 `./utils.js`）：一并复制，或确认其能被 `@/` mock 覆盖（二选一，需在 Phase 1 明确）。
   - `@/` 别名依赖（request/api/store 等）：不复制，交由 build.js transform 的 `window.__HC_*` mock。
4. 修改宿主 `Page.vue`（纯文本替换，无需 Babel）：
   - `<lc-list .../>` 替换为 `<LcList_1 .../>`（属性、事件、插槽原样保留，不做 props 语义改写；开闭标签均按 node.loc 区间替换）
   - 在 `<script setup>` 顶部注入 `import LcList_1 from './components/LcList_1.vue'`

输出：

```json
{
  "success": true,
  "replaced": true,
  "count": 1,
  "vueSource": "<修改后的Page.vue>",
  "companionFiles": {
    "components/LcList_1.vue": "<完整SFC>",
    "components/DynamicRenderer.vue": "<完整SFC>"
  }
}
```

## 7. 构建服务改造（多文件落盘）

### 7.1 build 接口扩展

`POST /build` 与 `buildPage(pageCode, version, vueSource, ...)` 增加可选字段：

- `companionFiles: { [path: string]: string }`

### 7.2 落盘规则

`lowcode-build-service/build.js` 在写 `Page.vue` 后：

- 创建 `workDir/components/`
- 遍历 `companionFiles`：
  - 路径必须满足：`^components/[a-zA-Z0-9_./-]+\\.vue$` 且不含 `..`；并对 `path.resolve(workDir, p)` 做 `startsWith(workDir/components)` 校验，防路径穿越
  - **每个副本内容必须先经 `transformVueSource` 处理再落盘**（否则 `@/utils/request`、`element-plus`、`vue-router` 等无法解析，编译失败）
  - `Page.vue` 同样经 transform 后落盘（与现状一致）

### 7.3 transform 规则调整（相对 `.vue` import）

3.4 指出的三处相对 `.vue` mock 正则需统一改为 **“存在即放行”**，而非按 `./components/` 路径前缀白名单：

- 对每个相对 `.vue` import，解析其相对 workDir 的目标路径；**若该文件已在 workspace 落盘（`fs.existsSync`）则原样保留**，交 Vite 真实解析。
- 仅当目标文件不存在时，才降级为 `window.$1` 全局桩（保留旧解包遗留的兜底）。

该规则一条同时覆盖：宿主 `→ ./components/LcList_1.vue`、副本 `→ ./DynamicRenderer.vue` 两种链路，且不依赖固定目录名。前提是 companion 文件在 transform 前已全部落盘。

## 8. Java 服务与流水线改造

### 8.1 build-service client

`LowcodeBuildServiceClient` 增加：

- `sourceReplaceComponents(vueSource)` → 返回 `{ vueSource, companionFiles }`
- `buildPage(...)` / `validateVueSource(...)` 支持携带 companionFiles（或新增 validateWithFiles）

### 8.2 一键编写流水线

`LowcodeWriteVueBuildService` 调整：

1. W3 生成（lc 标签页）
2. Vite 校验通过
3. 调用 `/source-replace-components`
4. 多文件 Vite 校验通过
5. 保存 `vue_source` + `companion_files`

同时新增配置项（建议）：

```yaml
huidiandian:
  agent:
    write:
      unpack-mode: source-copy   # source-copy | flatten | off
```

默认：`source-copy`。

### 8.3 修复相对 import 改写工具

`LowcodeVueTextUtil.rewriteRelativeVueComponentImports`（在流水线第 215、230 行被调用两次）调整为：

- source-copy 分支对宿主 `Page.vue` **整体不调用** 该方法（副本链路的相对路径统一交由 Node 引擎与 build.js 处理）。
- 若需保留旧解包分支的调用，则该方法排除 `./components/` 与 `../components/`，仅改写非 components 目录的相对 `.vue`（旧解包遗留兜底）。

## 9. 前端工作台编辑器改造（MVP）

目前 `ai/write/index.vue` 只有一个 `form.vueSource` 文本框。路线A需要：

- 新增 `form.companionFiles`（对象）
- 提供文件切换 UI（最小：tabs）
  - `Page.vue`
  - `components/*.vue`
- 保存与发布 API 同步携带 `companionFiles`
- 新增按钮「替换为组件源码」调用后端 `/ai/page/source-replace`（对应 Java Controller）

## 10. 分阶段交付

### Phase 1：Node 引擎 + 构建（本地可验证）

- **[前置验证闸]** 枚举 12 个可复制组件（`COMPONENT_MAP`）的全部传递依赖：`@/` 别名（request/api/store/utils）、相对 `.vue`/`.js`、第三方包。逐一确认 build.js 现有 `window.__HC_*` mock 是否覆盖；缺口补齐（例如 `@/api/lowCode/model` 的 `listBusinessColumnSimple` 需确认）。**此闸不过，任一未覆盖依赖都会让副本编译失败。**
- 新增 `source-replace-components` 接口与引擎实现（复用 `findTopLevelLcTags`/`COMPONENT_MAP`/`loadComponentSfc`）
- build 支持 companionFiles 落盘，且**每个副本落盘前经 `transformVueSource`**
- 调整 3.4 三处相对 `.vue` mock 为“存在即放行”
- 加回归测试：替换后能 `npm run build` / validate 通过；含带 `./DynamicRenderer.vue` 依赖的组件（LcList）

### Phase 2：DB + Java 流水线

- DDL：新增 `companion_files`
- 实体/Mapper/Service 读写透传
- 一键编写主路径切到 `source-copy`
- 修复 `rewriteRelativeVueComponentImports` 放行 `./components`

### Phase 3：工作台编辑器

- 多文件 tabs
- 保存/发布/导出 zip 透传 companionFiles

### Phase 4：套件导出安装透传

- 大 JSON 元数据写入/回写 `companion_files`
- 安装时落库/落盘保持一致

## 11. 验收清单（关键可测）

1. 替换后 `Page.vue` 顶层不再出现 `<lc-list>`，而是 `<LcList_1>`。
2. companionFiles 中存在 `components/LcList_1.vue`，且内容等于平台组件源码副本（可带少量标识注释）。
3. build workspace 落盘 `components/LcList_1.vue` 后，Vite 构建成功。
4. 修改 `components/LcList_1.vue` 的某个列渲染/DOM 文案，发布后页面变化生效。
5. `rewriteRelativeVueComponentImports` 不会把 `./components/LcList_1.vue` 改写为 `@/components/lowCode/...`。
6. 副本内 `@/utils/request`、`@/api/*`、`element-plus` 等经 transform 后落盘，workspace 构建无“模块未找到 / already been declared”类错误。
7. `<lc-list @some-event="...">` 替换后事件仍能触发（副本保留 `emit`），区别于 unpack 的 `emit→undefined`。

## 12. 风险与缓解

| 风险 | 影响 | 缓解 |
|------|------|------|
| 副本体积大 | `LcList` 可能上千行 | 可接受；以“可编辑”为核心目标 |
| 公共组件升级不同步 | 已替换页面不自动升级 | 文档说明；提供“一键重替换”重新生成副本 |
| 依赖相对组件链 | 副本引用 `./DynamicRenderer.vue` 等 | 引擎递归复制相对依赖到 `components/` |
| 传递依赖未被 mock 覆盖 | 副本 workspace 编译失败 | Phase 1 前置验证闸枚举并补齐 `window.__HC_*` mock |
| 副本未过 transform | `@/`/第三方 import 无法解析 | build.js 对每个 companion 文件先 transform 再落盘 |
| 编辑器复杂度上升 | 需要多文件编辑体验 | MVP 先 tabs；后续再做文件树与搜索 |

