# 页面优化功能 IDE 级重构方案

> 版本: v1.3  
> 日期: 2026-07-17  
> 作者: AI 辅助设计  

### v1.3 变更摘要

- §3.2.4 统一 Accept / Reject / 结束对话 的暂存区清理规则，消除与 §1c 多轮迭代的矛盾
- 新增 §4.5「第一期已知限制」：Reject 暂不回滚数据服务，并给出用户提示文案
- 新增 §4.6「多轮 session 备份边界」：session 级 vs 轮次级备份及 Reject 回退口径
- §4.3 状态模型补充 `sessionRound`、`lastRequirement`、`sessionBackup*` 字段
- §6.2 标注为简化示意，实现以 §6.3 为准；章节编号 6.3–6.5 顺延修正
- §6.5 修复代码块内 markdown 语法错误；ADD 回滚依赖冲突说明移出代码_fence
- §7.4 修正第二期验证章节编号（原重复 §7.2）

### v1.2 变更摘要

- 新增 §二.4「前置工作」：弹窗逻辑抽离为 composable，降低后续改动风险
- 第一期拆分为 1a（纯编辑器升级）、1b（Diff + 侧栏 + 多轮迭代）、1c（Accept/Reject 闭环）
- 新增 §1c「轻量多轮迭代」：Accept 后保留 session 上下文，支持连续改 2-3 轮
- 新增 §6.5「Monaco 普通模式与 Diff 模式的实例切换策略」
- §4.4 增强为「数据服务回滚逐条确认弹窗」，降低竞态覆盖风险
- 第一期工时预估从 2-3 天调整为 4-5 天
- 风险评估新增「Monaco 实例管理」和「多轮对话上下文累积」条目

**v1.2 追加**：
- §6.5 `exitDiffMode` 增加 try-catch 防护，防止 Diff Editor 创建失败时 model dispose 连锁报错
- §1c 多轮迭代改为**纯前端伪 session**，不依赖后端 `LowcodeAgentSessionManager`，降低跨团队协调成本

---

## 一、背景与目标

### 1.1 现状分析

当前低代码平台的"页面优化"功能存在以下体验瓶颈：

| 维度 | 当前实现 | 本地 IDE 体验 |
|------|---------|-------------|
| 代码编辑器 | `<el-input type="textarea">` 纯文本框，无语法高亮、行号 | Monaco Editor / CodeMirror，语法高亮、智能折叠 |
| 需求输入 | 弹窗 Dialog 填写需求，提交后关闭弹窗 | 内嵌侧栏，编辑器与需求面板同屏可见 |
| 优化结果展示 | 进度弹窗 + 文字日志，完成后直接覆盖源码 | Diff 对比视图，红绿高亮显示新增/删除行 |
| 变更确认 | 无确认步骤，AI 结果直接回填 | Accept / Reject 确认机制 |
| 数据服务变更 | 后端静默写入数据库，用户不可见 | 变更看板，SQL Diff 对比，可在线测试 |
| 出错回滚 | 无回滚能力，需手动恢复 | 一键放弃，全部还原 |

### 1.2 目标

将"代码编写"步骤（Step 2）重构为 **IDE 级全栈协同工作台**：

1. **代码编辑器升级**：Monaco Editor 替代纯文本框
2. **Diff 对比审阅**：优化结果以 Diff 视图呈现，用户确认后才采纳
3. **全栈变更透明**：AI 对页面代码和数据服务的所有改动可见、可测、可撤销
4. **Bug 修复闭环**：报错信息一键送入 AI 修复

---

## 二、技术基础

### 2.1 已有依赖

项目 `package.json` 中已包含以下关键依赖，无需额外安装：

```json
{
  "monaco-editor": "^0.55.1",
  "splitpanes": "4.0.4",
  "vite-plugin-monaco-editor": "^1.1.0"
}
```

### 2.2 已有组件

| 组件 | 路径 | 说明 |
|------|------|------|
| `MonacoEditor.vue` | `src/components/lowCode/MonacoEditor.vue` | 基础 Monaco 封装，支持 v-model 双向绑定、语法/主题切换 |
| `ApiTestDialog.vue` | `src/components/lowCode/ApiTestDialog.vue` | 数据服务接口测试弹窗，已支持 GET/POST 请求与参数配置 |
| `DataServiceDialog.vue` | `src/components/lowCode/DataServiceDialog.vue` | 数据服务编辑/新增弹窗 |

### 2.3 后端接口现状

页面优化 API `POST /ai/page/optimize`（SSE 流式）：

```
┌──────────────────────────────────────────────────────┐
│  PageOptimizeController.optimizePage()                │
│                                                      │
│  1. 获取页面源码 (SysLcPageSource)                    │
│  2. 扩写用户需求 → 结构化修改清单                      │
│  3. 调用 AI 生成 SEARCH/REPLACE 增量补丁               │
│  4. dataServicePersister.persistFromAiOutput()        │
│     ├── 解析 AI 输出中的 ```json``` 数据服务配置       │
│     ├── 新增：直接 INSERT 入 sys_lc_data_service       │
│     └── 修改：按 code 查询后 merge UPDATE              │
│  5. 应用 SEARCH/REPLACE 补丁到 Vue 源码                │
│  6. Vite 语法校验 → 自动修复 → 回填                    │
│                                                      │
│  SSE 事件类型:                                        │
│  - progress: 进度日志                                 │
│  - success:  优化后的完整 Vue 源码                     │
│  - error:    错误信息                                 │
│  - warning:  警告信息                                 │
└──────────────────────────────────────────────────────┘
```

**关键发现**：AI 生成结果并非流式输出代码，而是后端调用 `agentLlmClient.generate()` **同步等待** AI 完整返回后，一次性通过 SSE `success` 事件发送最终的 Vue 源码。因此"逐行流式 Diff"不可行，应改为**一次性 Diff 切换**。

### 2.4 前置工作：弹窗逻辑抽离

当前页面优化弹窗包含三个高价值功能，改侧栏布局时不应破坏：

1. **区块标签**：`collectPageLevelLcBlocks` / `collectRelateTabModules` / `collectSectionCommentBlocks` / `collectLayoutClassBlocks`
2. **数据服务标签**：`loadOptimizeDataServices` / `getMentionedOptimizeDataServices`
3. **需求+报错输入**：`optimizeDialog.requirement` / `optimizeDialog.errorContext`

这些逻辑当前耦合在 `index.vue` 中，如果一期同时做「textarea → Monaco」和「弹窗 → 侧栏」，改动面过大、回归风险高。

**建议在一期开始前先抽离**：

```
src/composables/usePageOptimize.ts
  ├── optimizeStaging          @State  暂存区状态
  ├── useBlockTags()           @Logic  区块标签采集
  ├── useDataServiceTags()     @Logic  数据服务列表加载
  └── useOptimizeSubmit()      @Logic  SSE 请求 + 状态管理
```

> 抽离目的是 **功能与布局解耦**。之后「弹窗 → 侧栏」改动只涉及模板和布局样式，业务逻辑不必重写。

---

## 三、交互设计

### 3.1 步骤 2 "代码编写" 布局重构

重构前：
```
┌─────────────────────────────────────────────────┐
│  [上一步] [保存] [编写代码] [AI一键编写] [页面优化] [下一步]  │
├─────────────────────────────────────────────────┤
│                                                 │
│    ┌─────────────────────────────────────────┐   │
│    │  <el-input type="textarea">             │   │
│    │  纯文本代码编辑区                         │   │
│    │  无语法高亮、无行号、无折叠               │   │
│    └─────────────────────────────────────────┘   │
│                                                 │
└─────────────────────────────────────────────────┘
```

重构后：
```
┌─────────────────────────────────────────────────┐
│  [上一步] [保存] [编写代码] [AI一键编写] [页面优化] [下一步]  │
├─────────────────────────────────────────────────┤
│                                                 │
│    ┌─────────────────────────────────────────┐   │
│    │  Monaco Editor (VS Code 级代码编辑器)    │   │
│    │  ✅ 语法高亮 (Vue/HTML/JS/CSS)           │   │
│    │  ✅ 行号、代码折叠、minimap               │   │
│    │  ✅ 搜索替换 (Ctrl+F / Ctrl+H)           │   │
│    │  ✅ 自动缩进与括号匹配                    │   │
│    └─────────────────────────────────────────┘   │
│                                                 │
└─────────────────────────────────────────────────┘
```

### 3.2 页面优化交互流程 (核心改造)

#### 3.2.1 点击"页面优化"按钮

不再弹出 Dialog，而是在编辑器右侧展开一个 **AI 助手侧栏**（使用 `el-drawer` 或 `splitpanes` 实现）：

```
┌──────────────────────────────┬──────────────────┐
│                              │  AI 智能助手      │
│   Monaco Editor              │                  │
│   (正常编辑模式)              │  [主要区块] [数据服务]  │
│                              │  ┌────────────┐  │
│                              │  │ 点击标签插入 │  │
│                              │  │ 区块代码     │  │
│                              │  └────────────┘  │
│                              │                  │
│                              │  修改需求:        │
│                              │  ┌────────────┐  │
│                              │  │ textarea    │  │
│                              │  └────────────┘  │
│                              │  报错信息(可选):   │
│                              │  ┌────────────┐  │
│                              │  │ textarea    │  │
│                              │  └────────────┘  │
│                              │                  │
│                              │  [开始优化]       │
└──────────────────────────────┴──────────────────┘
```

#### 3.2.2 点击"开始优化"

1. **备份当前状态**（暂存区）：
   - **session 首次**：`sessionBackupVueSource` = 当前 Monaco 代码；`sessionBackupDataServices` = `listDataService()`（第二期启用）
   - **每轮开始**：`backupVueSource` = 当前 Monaco 代码（本轮 Diff 的 Reject 基准）

2. **发起 SSE 请求**，右侧侧栏切换为**进度日志视图**：

```
┌──────────────────────────────┬──────────────────┐
│                              │  AI 执行进度      │
│   Monaco Editor              │                  │
│   (正常编辑模式, 只读)        │  ━━━━━━━ 60%     │
│                              │  正在调用 AI...   │
│                              │                  │
│                              │  [15:46:01] 正在  │
│                              │  理解并扩写修改需  │
│                              │  求...            │
│                              │  [15:46:05] 正在  │
│                              │  调用 AI 生成增量  │
│                              │  补丁...          │
│                              │                  │
└──────────────────────────────┴──────────────────┘
```

#### 3.2.3 AI 返回成功结果

Monaco 编辑器切换为 **Diff 对比模式**，顶部出现**采纳控制条**：

```
┌─────────────────────────────────────────────────┐
│  ⚡ AI 优化完成 — 3处页面代码变更, 1个数据服务新增  │
│  [✅ 采纳修改]  [❌ 放弃修改]                      │
├──────────────────────┬──────────────────────────┤
│  原始代码 (只读)      │  优化后代码 (只读)        │
│                      │                          │
│  <template>          │  <template>              │
│    <div class="app"> │    <div class="app">     │
│      <h1>标题</h1>    │      <h1>标题</h1>        │
│                      │ +    <el-skeleton        │
│                      │ +      v-if="loading"    │
│                      │ +      :rows="5" />      │
│      <div class="..  │      <div class="..      │
│                      │                          │
└──────────────────────┴──────────────────────────┘
```

#### 3.2.4 用户操作

- **点击「✅ 采纳修改」**：
  1. 将 AI 生成的新代码写入 Monaco 编辑器
  2. 自动保存页面
  3. 退出 Diff 模式，回到正常编辑模式
  4. **保留 session**：更新 `lastRequirement = 当前轮需求`，`sessionRound += 1`；侧栏显示「继续优化」「结束对话」；**不清空** `sessionBackup*` 与侧栏输入态
  5. 仅清空**本轮 Diff 暂存**：`backupVueSource` / `newVueSource` / `phase` 回到 `idle`

- **点击「❌ 放弃修改」**（本轮 Diff 审阅阶段）：
  1. 恢复**本轮** `backupVueSource` 到 Monaco 编辑器（回到本轮「开始优化」前的代码）
  2. 退出 Diff 模式，回到正常编辑模式
  3. **保留 session**：侧栏不关闭，可修改需求后重试；**不清空** `sessionBackup*`
  4. 数据服务：**第一期仅提示**（见 §4.5），不回滚；第二期接入 §6.5 逐条确认回滚

- **点击「结束对话」**（多轮 session 收尾）：
  1. 关闭侧栏，清空 `lastRequirement` / `sessionRound`
  2. 清空全部暂存区（`sessionBackup*`、`backup*`、`dataServiceChanges`）
  3. **不自动回滚** session 期间已入库的数据服务（第二期可选提供「放弃全部并回滚至 session 起点」）

> **规则摘要**：Accept = 采纳本轮 + 保留 session；Reject = 撤销本轮 Vue + 保留 session；结束对话 = 关闭 session（Vue 以最后一轮 Accept 结果为准）。

---

## 四、全栈暂存与回滚机制

### 4.1 设计原则

- **纯前端事务控制（Vue 代码）**：页面源码的备份 / Diff / Accept / Reject 在前端完成，第一期不改后端 Java
- **数据服务为已知缺口**：后端在 AI 返回前已将数据服务写入 DB（见 §4.5），第一期 Reject 仅还原 Vue
- **最小化脏数据窗口**：备份 → 优化 → 对比 → 确认；Vue 在用户 Accept 前不写入 editor

### 4.2 数据服务回滚流程

```
                    点击"开始优化"
                         │
           ┌─────────────┴─────────────┐
           ▼                           ▼
    备份页面代码               调用 listDataService()
    sessionBackupVueSource     获取 session 起点快照
                               sessionBackupDataServices
           │                           │
           └─────────────┬─────────────┘
                         ▼
                每轮开始：backupVueSource = 当前 editor
                         │
                         ▼
                发送 /ai/page/optimize
                后端执行 AI 并直接入库
                         │
                         ▼
                AI 返回成功后，
                再次 listDataService()
                         │
                         ▼
             对比前后数据服务列表，识别：
             • 新增接口：backup 中没有的 ID
             • 修改接口：SQL 内容发生变化
                         │
           ┌─────────────┴─────────────┐
           ▼                           ▼
    点击"采纳修改"              点击"放弃修改"（本轮）
    • 确认 Vue 变更生效          • 还原 backupVueSource（本轮基准）
    • 保留 session              • 数据服务：第一期仅提示（§4.5）
    • 清空本轮 Diff 暂存         • 第二期：§6.5 逐条回滚 DS
```

### 4.3 前端状态模型

```javascript
// 暂存区 (Staging Area)
const optimizeStaging = reactive({
  active: false,                    // 是否正在优化流程中
  phase: 'idle',                    // idle | running | diffReview

  // —— session 级（第一次「开始优化」时写入，「结束对话」时清空）——
  sessionBackupVueSource: '',       // 整个 session 起点页面代码
  sessionBackupDataServices: [],    // 整个 session 起点数据服务快照
  sessionRound: 0,                  // 已完成 Accept 的轮数（0 = 尚未 Accept）
  lastRequirement: '',              // 上一轮已采纳的需求文本（供多轮上下文拼接）
  maxRounds: 3,                     // 连续优化上限

  // —— 轮次级（每轮「开始优化」前写入，本轮 Reject 时恢复）——
  backupVueSource: '',              // 本轮开始前页面代码
  newVueSource: '',                 // AI 返回的新页面代码

  // —— 数据服务变更（第二期 Diff 看板用）——
  dataServiceChanges: [],
  // [{ action: 'add'|'modify', code, name, oldSql, newSql, id }]
})
```

### 4.4 竞态风险与缓解

| 风险场景 | 影响 | 缓解策略 |
|---------|------|---------|
| 优化期间用户从另一标签页修改了同一数据服务 | 回滚时覆盖用户手动修改 | 放弃修改时弹出逐条确认弹窗（见 §6.5），列出每条变更的 before/after，用户逐项决定是否回滚 |
| 网络断开导致回滚请求部分失败 | 部分数据服务未还原 | 逐条回滚并记录失败项，提示用户手动处理 |
| 同一页面被多人同时优化 | 数据服务被多次写入 | 依赖后端已有的 merge 逻辑（按 code 去重覆盖） |
| Diff 审阅时间过长（用户长时间未操作） | 回滚窗口内中间变更被覆盖 | 逐条确认弹窗让用户自己判断是否仍有回滚必要；超过 30 分钟提示"期间可能有其他操作" |

### 4.5 第一期已知限制（数据服务）

**问题**：`POST /ai/page/optimize` 在 SSE 返回 `success` **之前**，后端已通过 `dataServicePersister.persistFromAiOutput()` 将 AI 生成的数据服务 **直接 INSERT/UPDATE 入库**。用户此时仍在 Diff 审阅阶段，数据库可能已产生脏数据。

| 用户操作 | Vue 代码 | 数据服务（第一期） |
|---------|---------|------------------|
| ✅ 采纳修改 | 写入 editor + 保存 | 保持 DB 现状（符合预期） |
| ❌ 放弃修改（本轮） | 恢复 `backupVueSource` | **不回滚**；弹窗提示用户 |
| 结束对话 | 以最后一轮 Accept 为准 | **不回滚** session 期间写入项 |

**第一期 Reject 提示文案**（`ElMessageBox.alert` 或侧栏 warning）：

> 页面代码已还原至优化前版本。  
> 若本次优化涉及**新建或修改数据服务**，相关变更可能已写入数据库，请前往「数据服务管理」手动检查。  
> （完整的数据服务 Diff 与一键回滚将在第二期提供。）

**为何第一期可接受**：多数页面优化仅改 Vue 模板/脚本，不涉及数据服务；涉及 SQL 的场景在第二期补齐看板与回滚即可 demo。

### 4.6 多轮 session 备份边界

多轮迭代时存在 **session 级** 与 **轮次级** 两层备份，Reject 回退口径必须明确：

```
第一次「开始优化」（sessionRound === 0）
  → sessionBackupVueSource = 当前 editor
  → sessionBackupDataServices = listDataService()   // 第二期启用
  → backupVueSource = 当前 editor                   // 本轮基准

第 N 轮「开始优化」（继续优化）
  → backupVueSource = 当前 editor（= 第 N-1 轮 Accept 后的代码）
  → 不刷新 sessionBackup*（session 起点不变）

本轮「❌ 放弃修改」
  → 恢复 backupVueSource（本轮开始前）
  → 不恢复 sessionBackupVueSource

「结束对话」
  → 关闭侧栏；Vue 以最后一轮 Accept 结果为准
  → 清空 sessionBackup* / lastRequirement / sessionRound
```

**数据服务在多轮下的行为（第二期）**：

- `sessionBackupDataServices` 仅在 session **第一次**「开始优化」时快照
- 任一轮 Reject 只还原 Vue，**不**按轮次回滚 DS
- 「放弃全部并回滚至 session 起点」（第二期可选按钮）：同时恢复 `sessionBackupVueSource` + 对 `sessionBackupDataServices` 做 §6.5 逐条回滚

**多轮上限**：`sessionRound >= maxRounds`（默认 3）时，「继续优化」置灰并提示「请先结束当前对话，再开启新优化」。

---

## 五、分期实施计划

### 第零期（前置）：弹窗逻辑抽离

**目标**：在布局改动前，把页面优化弹窗的区块标签/数据服务标签/SSE 请求逻辑抽离为独立 composable，降低一期改动面。

| # | 任务 | 涉及文件 | 说明 |
|---|------|---------|------|
| 0a | 创建 `usePageOptimize.ts` | 新建 composable | 从 `index.vue` 中迁移 `optimizeDialog` reactive、`handlePageOptimize`、`submitPageOptimize`、`loadOptimizeDataServices` 等函数 |
| 0b | 创建 `useBlockTags.ts` | 新建 composable | 迁移 `collectPageLevelLcBlocks` / `collectRelateTabModules` / `collectSectionCommentBlocks` / `collectLayoutClassBlocks` 等 | 
| 0c | `index.vue` 适配 composable | `index.vue` | import 替换，保证功能无回归，原弹窗交互不变 |

**预估工作量**：~1 天

---

### 第一期：核心体验提升

**目标**：编辑器升级 + Diff 对比 + Accept/Reject + 轻量多轮迭代

#### 1a：编辑器升级（纯替换，独立验证）

| # | 任务 | 涉及文件 | 说明 |
|---|------|---------|------|
| 1 | 步骤 2 的 textarea 替换为 MonacoEditor | `index.vue` | 引用已有 `MonacoEditor.vue`，设置 `language="html"`, `height="100%"` |
| 2 | 手动编辑/保存/发布流程回归验证 | `index.vue` | 确保 Monaco 替换后所有现有编辑功能正常（AI 一键编写、静态转动态向导等） |

> **不涉及 Diff、不涉及侧栏**，仅升级编辑器组件。完成后即可验证 Monaco 在大页面（3000+ 行）上的性能表现。

**预估工作量**：~0.5-1 天

#### 1b：Diff 对比 + 侧栏 + 多轮迭代（核心交互）

| # | 任务 | 涉及文件 | 说明 |
|---|------|---------|------|
| 3 | 新增 Monaco Diff Editor 容器 | `index.vue` | 在同级容器内用 `ref="diffContainer"` 挂载，通过 `v-show` 切换显示（详见 §6.3） |
| 4 | 实现 Diff 模式切换逻辑 | `index.vue` | `createDiffEditor()` / `disposeDiffEditor()` 封装，含普通模式与 Diff 模式实例互斥管理 |
| 5 | 顶部采纳控制条 UI | `index.vue` | 浮动 bar，包含 Accept / Reject 按钮及变更统计文字 |
| 6 | 页面优化需求输入从弹窗改为内嵌侧栏 | `index.vue` | 使用 `el-drawer` 替代 `el-dialog`，利用 0b 抽离的 composable 实现同屏 |

**预估工作量**：~2-3 天

#### 1c：Accept/Reject 闭环 + 轻量多轮迭代

| # | 任务 | 涉及文件 | 说明 |
|---|------|---------|------|
| 7 | Accept 逻辑 | `index.vue` | 新代码写入 editor + 保存 + 退出 Diff + 保留 session（§3.2.4） |
| 8 | Reject 逻辑 | `index.vue` | 恢复本轮 `backupVueSource` + 退出 Diff + 数据服务提示（§4.5）；不清空 session |
| 9 | 优化 SSE 处理逻辑 | `index.vue` | `success` 事件驱动 Diff 而非直接回填 |
| 10 | **轻量多轮迭代** | `index.vue` | Accept 后保留侧栏；继续优化时拼接 `lastRequirement`；遵守 §4.6 备份边界与 3 轮上限 |

> **轻量多轮迭代**是体感差距最大的功能：不同于本地 IDE 的完整对话历史面板，只需支持「连续改 2-3 轮」，每次 Accept 后保留上下文，直到用户点「结束对话」才清理。  
> **纯前端伪 session**：不依赖后端 session 管理，每轮提交时在 `requirement` 字段前拼接上一轮的需求文本作为上下文：
>
> ```javascript
> // 前端拼接上下文，无需后端改动
> const contextPrefix = lastRequirement
>   ? `<上一轮修改需求>${lastRequirement}</上一轮修改需求>\n\n`
>   : ''
> const finalRequirement = contextPrefix + currentRequirement
> ```
>
> 后端 `/ai/page/optimize` 接口无需任何改动，直接接收拼接后的 requirement 即可。这样 1c 全部在前端完成，零后端依赖。
> 
> **[v1.2 建议补强] 多轮会话限制**：
> - 限制连续优化最多 3 轮，超过 3 轮强制提示“结束当前对话，采纳并开启新优化”，防止上下文过度膨胀。
> - 每次拼接只保留“上一轮”的需求作为上下文，而非累加所有历史轮次。

**预估工作量**：~1-1.5 天

---

**第一期合计预估**：**4-5 天**（含第零期 1 天）

> 原 v1.0 方案估 2-3 天偏乐观，综合考虑 1a 验证、1b 实例切换细节、1c 多轮上下文传递和边缘状态处理（连续多次优化不残留、异常恢复），4-5 天更贴近实际。

### 第二期：全栈变更看板（独立迭代）

**目标**：数据服务变更可见 + SQL Diff + 在线测试 + 全栈回滚

| # | 任务 | 涉及文件 | 说明 |
|---|------|---------|------|
| 9 | session 首次备份数据服务快照 | `index.vue` | 第一次「开始优化」时 `listDataService` → `sessionBackupDataServices` |
| 10 | 优化后对比检测变更 | `index.vue` | 再次拉取数据服务列表，与备份逐条比对 |
| 11 | 右侧面板数据服务变更卡片列表 | `index.vue` | 展示新增/修改标签，点击弹出 SQL Diff 对比 |
| 12 | SQL Diff 对比弹窗 | `index.vue` (或新组件) | 使用 Monaco Diff Editor 显示旧 SQL vs 新 SQL |
| 13 | 数据服务在线测试 | `index.vue` | 复用 `ApiTestDialog.vue`，从变更卡片直接唤起测试 |
| 14 | Reject / 放弃全部时数据服务回滚 | `index.vue` | §6.5 逐条确认；对比基准为 `sessionBackupDataServices` |
| 15 | 采纳控制条文案增强 | `index.vue` | 显示"N 处代码变更 + M 个数据服务改动" |

**预估工作量**：~2-3 天

### 第三期：智能 Bug 修复闭环（体验打磨）

| # | 任务 | 说明 |
|---|------|------|
| 16 | 编译异常自动检测面板 | Diff 采纳后如果编译失败，自动展示错误信息 |
| 17 | 一键送入修复 | 将错误信息自动填充到需求输入框，一键重新提交 |
| 18 | 历史优化记录 | 记录每次优化的 before/after 快照，支持多级回滚 |

**预估工作量**：~1-2 天

---

## 六、关键技术实现要点

### 6.1 Monaco Diff Editor 创建

```javascript
import * as monaco from 'monaco-editor'

// 创建 Diff Editor
function createDiffView(container, originalCode, modifiedCode) {
  const diffEditor = monaco.editor.createDiffEditor(container, {
    automaticLayout: true,
    readOnly: true,
    renderSideBySide: true,       // 左右双栏对比
    originalEditable: false,
    fontSize: 14,
    minimap: { enabled: false },
    scrollBeyondLastLine: false,
  })

  diffEditor.setModel({
    original: monaco.editor.createModel(originalCode, 'html'),
    modified: monaco.editor.createModel(modifiedCode, 'html'),
  })

  return diffEditor
}
```

### 6.2 编辑器模式切换（简化示意）

> **实现以 §6.3 为准**。本节仅说明状态变量；`exitDiffMode` 须含 model dispose、try-catch 及 `diffActive` 双容器切换，见 §6.3。

```javascript
const editorMode = ref('normal')  // 'normal' | 'diff'

// 切换到 Diff 模式 — 完整实现见 §6.3 enterDiffMode()
function enterDiffMode(originalCode, newCode) {
  editorMode.value = 'diff'
  optimizeStaging.backupVueSource = originalCode
  optimizeStaging.newVueSource = newCode
  nextTick(() => {
    diffEditor = createDiffView(diffContainer.value, originalCode, newCode)
  })
}

// 退出 Diff 模式 — 完整实现见 §6.3 exitDiffMode()
function exitDiffMode() {
  if (diffEditor) {
    diffEditor.dispose()
    diffEditor = null
  }
  editorMode.value = 'normal'
}
```

### 6.3 普通编辑与 Diff 模式的实例切换策略

**核心约束**：Monaco `createEditor` 和 `createDiffEditor` 返回不同类型的编辑器实例，不能在同一个 DOM 容器内共存。两者互斥，必须用 `dispose` → `v-show` 切换。

**[v1.2 建议补强] 双栏与单栏 (Inline) 视图动态切换**：
- 默认采用双栏对比 (`renderSideBySide: true`)。
- 在顶部采纳控制条中提供一个“切换上下/左右对比”按钮，支持调用 `diffEditor.updateOptions({ renderSideBySide: !isInlineMode })` 动态切换，以适配窄屏或低配设备。

**[v1.2 建议补强] SSE 中断与组件销毁的状态兜底**：
- 在 SSE 发生 `error` 或组件 `onBeforeUnmount`/`onUnmounted` 时，必须确保调用 `exitDiffMode()` 并重置只读状态，防止编辑器意外锁死。

```
┌───────────────────────────────────────────────────────┐
│  #editor-wrapper                                       │
│                                                       │
│  ┌──────────────────────┐ ┌──────────────────────────┐│
│  │ #normal-editor       │ │ #diff-editor              ││
│  │ v-show="!diffActive" │ │ v-show="diffActive"      ││
│  │                      │ │                          ││
│  │ MonacoEditor.vue     │ │ raw DOM ref              ││
│  │ (已有 v-model 双向)   │ │ createDiffEditor() 挂载  ││
│  │                      │ │                          ││
│  └──────────────────────┘ └──────────────────────────┘│
│                                                       │
└───────────────────────────────────────────────────────┘
```

**切换流程（关键：先 destroy 再挂载）**：

```javascript
const diffActive = ref(false)
let diffEditor = null

async function enterDiffMode(originalCode, newCode) {
  // 1. 先标记 diff 模式，隐藏普通编辑器
  diffActive.value = true
  // 2. 等 DOM 更新后，挂载 Diff Editor
  await nextTick()
  const container = document.getElementById('diff-editor')
  if (!container) return
  diffEditor = monaco.editor.createDiffEditor(container, {
    automaticLayout: true,
    readOnly: true,
    renderSideBySide: true,
    originalEditable: false,
    minimap: { enabled: false },
    scrollBeyondLastLine: false,
  })
  diffEditor.setModel({
    original: monaco.editor.createModel(originalCode, 'html'),
    modified: monaco.editor.createModel(newCode, 'html'),
  })
}

function exitDiffMode() {
  // 1. 先 destroy Diff Editor 实例
  if (diffEditor) {
    try {
      // model dispose 需要 try-catch：如果 createDiffEditor 失败
      // （如 DOM 未挂载），getModel() 可能返回 null 导致连锁报错
      const model = diffEditor.getModel()
      model?.original?.dispose()
      model?.modified?.dispose()
    } catch (e) {
      console.warn('Diff model dispose 异常（已忽略）:', e)
    }
    try {
      diffEditor.dispose()
    } catch (e) {
      console.warn('Diff editor dispose 异常（已忽略）:', e)
    }
    diffEditor = null
  }
  // 2. 再切换回普通模式
  diffActive.value = false
}
```

> **为什么不复用同一个 DOM 容器**：`MonacoEditor.vue` 内部维护了 `monaco.editor.create()` 实例与 `v-model` 绑定，如果直接在同一 `#normal-editor` 内创建 Diff Editor，会破坏原有实例的引用，导致 `dispose` 后无法恢复编辑状态。

### 6.4 数据服务变更检测

```javascript
async function detectDataServiceChanges() {
  const currentList = await listDataService({
    pageId: form.value.id, type: '2', pageNum: 1, pageSize: 200
  })
  const currentServices = currentList.rows || []
  const backupMap = new Map(
    optimizeStaging.sessionBackupDataServices.map(s => [s.id, s])
  )

  const changes = []
  for (const service of currentServices) {
    const backup = backupMap.get(service.id)
    if (!backup) {
      // 新增的数据服务
      changes.push({
        action: 'add', id: service.id, code: service.code,
        name: service.name, oldSql: null, newSql: service.customSql
      })
    } else if (backup.customSql !== service.customSql) {
      // 修改的数据服务
      changes.push({
        action: 'modify', id: service.id, code: service.code,
        name: service.name, oldSql: backup.customSql, newSql: service.customSql
      })
    }
  }
  return changes
}
```

### 6.5 数据服务回滚（含逐条确认）

**ADD 类型回滚的依赖冲突**：删除物理新增的数据服务时，可能因其他页面引用触发外键约束。`executeRollback` 须对单条 `delDataService` 使用 try-catch，失败项提示「可能存在其他页面引用，请手动检查」。

**关键风险**：从「备份快照」到「用户点放弃」之间可能隔了很长时间（用户在看 Diff 评估），期间如果其他操作改了同一数据服务，直接回滚会覆盖掉中间的有效变更。因此需要在执行回滚之前做**逐条确认**。

**流程**：

```
用户点击「放弃修改」或「放弃全部并回滚至 session 起点」（第二期）
  → showRollbackConfirmDialog(changes)
  → 弹窗逐条展示：
    [✗] 新增: api_xxx_list (ID=123) → 将被删除
    [✓] 修改: api_yyy_stats (ID=456)  SQL: SELECT ... → 还原为 SELECT ...
  → 用户可逐条勾选是否回滚（默认全选）
  → 点击「确认回滚」执行
```

```javascript
// 展示回滚确认弹窗，返回用户确认的回滚项
async function confirmRollback(changes) {
  const items = changes.map(c => ({
    ...c,
    checked: true,
    actionLabel: c.action === 'add' ? '新增 → 将被删除' : `修改 → 还原 SQL`
  }))

  // 使用 ElMessageBox 或自定义弹窗展示
  // 此处为伪代码，实际需用 h() 渲染表格 + el-checkbox
  const confirmed = items.filter(i => i.checked)
  if (confirmed.length === 0) return

  await executeRollback(confirmed)
}

async function executeRollback(confirmedChanges) {
  const failures = []
  for (const change of confirmedChanges) {
    try {
      if (change.action === 'add') {
        await delDataService(change.id)
      } else if (change.action === 'modify') {
        const backup = optimizeStaging.sessionBackupDataServices.find(
          s => s.id === change.id
        )
        if (backup) {
          await updateDataService(backup)
        }
      }
    } catch (e) {
      failures.push(`${change.code}(${change.action})`)
      console.error(`回滚数据服务 [${change.code}] 失败:`, e)
    }
  }
  if (failures.length > 0) {
    proxy.$modal.msgWarning(
      `以下数据服务回滚失败（可能存在其他页面引用），请手动处理：${failures.join('、')}`
    )
  }
}
```

> **注意**：用户未勾选回滚的项视作「确认采纳」，保留当前的数据库状态不变。只删/还原用户勾选的部分。

---

## 七、验证清单

### 7.0 第零期验证（弹窗抽离）

- [ ] `usePageOptimize.ts` / `useBlockTags.ts` 独立可 import
- [ ] 原有弹窗功能无回归：区块标签、数据服务标签、需求/报错输入均正常
- [ ] `index.vue` 中 import 自 composable，原有变量/函数引用全部生效

### 7.1 第一期 1a 验证（编辑器升级）

- [ ] 步骤 2 编辑器有语法高亮、行号、代码折叠
- [ ] 手动编辑代码后，保存功能正常
- [ ] AI 一键编写、静态转动态向导等现有功能在 Monaco 下正常工作
- [ ] 3000+ 行大页面编辑无明显卡顿

### 7.2 第一期 1b 验证（Diff + 侧栏）

- [ ] 点击"页面优化"→ 侧栏展开，编辑器与需求面板同屏可见
- [ ] 点击标签可向需求框插入区块代码片段（区块/数据服务/报错均可用）
- [ ] 点击"开始优化"→ 侧栏切换为进度日志视图
- [ ] AI 返回后 → 编辑器切换为 Diff 对比模式，顶部出现采纳控制条
- [ ] Diff 模式下行号、语法高亮正常；左侧原始代码不可编辑
- [ ] 「退出 Diff」后普通编辑器恢复可编辑状态，无残留实例

### 7.3 第一期 1c 验证（Accept/Reject + 多轮）

- [ ] 点击"采纳修改"→ 新代码写入编辑器，保存成功，退出 Diff，侧栏保留
- [ ] 点击"放弃修改"→ 代码恢复至**本轮开始前**，退出 Diff，侧栏保留
- [ ] 放弃修改时若涉及数据服务，弹出 §4.5 提示文案（第一期不回滚 DS）
- [ ] 采纳后侧栏显示「继续优化」「结束对话」按钮
- [ ] 点击「继续优化」→ 需求框可编辑，再次提交后正常进入 Diff
- [ ] 连续 3 轮优化，每轮 Accept/Reject 均按 §4.6 回退口径
- [ ] 第 4 轮「继续优化」置灰并提示结束对话
- [ ] 点击「结束对话」→ 侧栏关闭，清理 session 暂存区
- [ ] 连续多次优化不会出现编辑器残留或状态混乱

### 7.4 第二期验证

- [ ] 优化涉及数据服务变更时，右侧面板显示变更卡片列表
- [ ] 点击变更卡片 → 弹出 SQL Diff 对比视图
- [ ] 点击"运行测试"→ 可直接填参测试 SQL 接口
- [ ] 点击"放弃修改"→ 新增的数据服务被删除或修改项还原（对比 `sessionBackupDataServices`）
- [ ] 「放弃全部并回滚至 session 起点」→ Vue + 数据服务均恢复 session 首次备份
- [ ] 点击"采纳修改"→ 数据服务变更正式生效

---

## 八、风险评估

| 风险 | 等级 | 应对措施 |
|------|------|---------|
| Monaco Editor 在低配设备上性能问题 | 低 | 项目已使用 Monaco，前置条件已验证通过 |
| Diff Editor 在超长 Vue 文件 (3000+ 行) 上渲染卡顿 | 中 | 关闭 minimap、限制 diff 计算超时；1a 阶段单独验证大页面性能；提供 Inline 对比切换降低开销 |
| 数据服务回滚竞态 | 中 | 回滚前逐条确认弹窗（见 §6.5），用户可逐项勾选；逐条执行 + 失败提示 |
| 第一期 Reject 不回滚已入库数据服务 | 中 | §4.5 明确限制 + Reject 时弹窗提示用户手动检查；第二期补齐看板与回滚 |
| 多轮对话上下文累积导致 prompt 过长 | 中 | 纯前端伪 session，每轮只在 requirement 前拼接「上一轮需求文本」，不累积完整历史；前端限制最多连续 3 轮，超过后提示「结束对话」 |
| Monaco 普通编辑与 Diff 实例切换泄漏 | 中 | 严格要求 exitDiffMode() 先 dispose 再切换 v-show（见 §6.3）；`onBeforeUnmount` 中兜底清理 |
| 后端 SSE 一次性返回全部代码 (非流式) | 无 | 已确认后端行为，方案按一次性 Diff 设计 |
| 步骤 2 同时显示 Monaco + 侧栏可能挤占空间 | 低 | 使用 el-drawer 覆盖层或 splitpanes 可调节宽度 |
| 原有弹窗功能回归（区块标签/数据服务标签） | 低 | 第零期先抽离为 composable，改侧栏时功能无需重写 |
| SSE 连接意外中断导致编辑器锁死在只读模式 | 低 | 在 SSE onError 及组件销毁钩子中强行执行 exitDiffMode() 进行兜底重置 |
| 新增数据服务回滚时因其他引用被外键锁死 | 低 | 捕获物理删除异常，提示用户“可能已被引用，请手动检查” |

---

## 九、未来演进方向

1. **内联 Ghost Text**：选中代码后右键"优化此处"，AI 生成的修改以灰色预览文本直接嵌入编辑器行间（类似 Cursor Tab 补全）
2. **多轮对话历史面板**：在轻量多轮基础上，右侧面板下方面板展示完整对话历史，每轮修改可独立查看/回滚
3. **实时协作标注**：团队成员可在 Diff 视图上添加 Code Review 评论
4. **自动化回归测试**：采纳修改后自动触发编译测试版并进行预览验证
