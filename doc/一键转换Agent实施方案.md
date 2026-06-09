# 低代码一键转换 Agent 实施方案

> 文档版本：v1.0  
> 更新日期：2026-06-08  
> 适用范围：`huidiandian-ai` 静态转动态 Agent、`huidiandian-ui` 页面模板设计工作台

---

## 1. 背景与目标

### 1.1 背景

页面模板设计工作台当前存在两条独立链路：

| 链路 | 入口 | 产出 |
|------|------|------|
| **编写初始化页面** | 「编写代码」→ prompt 129/115 | 带 Mock 数据、`LC_DYNAMIC_*` 标记的静态 Vue |
| **一键转换 Agent** | 「AI一键转换」→ `/ai/agent/staticToDynamic` | 动态接口绑定 + 数据服务 + Vite 编译 |

原一键转换假设输入为**合格静态页**，通过 6 步 LLM + 代码注入完成 Mock→动态改造。实践中常见问题：

- 静态页字段名不规范（Mock 英文名 vs 物理列名）
- 缺少 `data-lc-type` / `LC_DYNAMIC_START` 标记
- 详情页多表格（主表 + 弹窗选择器）导致字段校验误报
- 表格列 prop 与数据服务 SELECT 别名不一致
- 静态页质量差时，1.1 逆向映射误差大

### 1.2 目标

1. **提高转换成功率**：减少字段错配、校验误报、编译失败
2. **统一入口体验**：一键转换与「编写代码」并列，Agent 进度独立展示
3. **分场景策略**：合格静态页走「转动态」；低质量/空页走「API 优先生成」
4. **可观测**：SSE 7 步进度清晰，软错误提示、硬错误可重试

### 1.3 非目标

- 不在本方案内改造低代码运行时引擎
- 不替换手动「动态接口开发」向导（保留 copy-paste 分步调试能力）
- 不在步骤 0 一次性合并全部 7 步为单次 LLM 调用（风险过高）

---

## 2. 总体架构

### 2.1 七步流水线（当前已实现）

```
┌─────────────────────────────────────────────────────────────────────────┐
│ 前置：准入控制 + 静默保存 + 加载 SysLcPageSource                          │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
┌──────────────┐    预检通过      ┌──────────────────────────────────────┐
│ [0/7] 静态页  │ ──────────────► │ 跳过，使用现有 vueSource               │
│ 预检/初始化   │                 └──────────────────────────────────────┘
└──────────────┘    预检未通过                    │
        │              │                          │
        │              ▼                          │
        │     prompt 129/115 生成静态页            │
        │     保存 + SSE staticPage               │
        └──────────────┬──────────────────────────┘
                       ▼
              [1/7] 字段映射分析 (prompt 320…001)
                       ▼
              [2/7] SQL 设计 + Dry-run (prompt 320…002, 最多重试 3 次)
                       ▼
              [3/7] 数据服务 JSON (prompt 114 + SQL 解析兜底)
                       ▼
              [4/7] Vue 基础 Script (prompt 320…003)
                       ▼
              [5/7] 高级 Script 补全 (prompt 318…272)
                       ▼
              [6/7] Template 重写 (prompt 154)
                       ▼
              [7/7] 合并 + 静态校验 + Vite 编译 (最多重试 3 次)
                       ▼
              注册数据服务 + success
```

### 2.2 双模式策略（规划）

| 模式 | 触发条件 | 路径 |
|------|----------|------|
| **模式 B：静态转动态** | 预检通过 | 跳过步骤 0 → [1/7]～[7/7] |
| **模式 A：API 优先** | 预检未通过 | [0a]分析→[0b]SQL→[0c]JSON→[0d]动态 Vue → 简化后续步骤 |

---

## 3. 各步骤任务与兜底（已实现）

### 步骤 0 `[0/7]`：静态页预检与初始化

**任务**

- `LowcodeStaticPageQualityChecker` 检查：源码长度、template/script、LC 标记、常见 Mock 英文字段
- 通过：info 提示，继续
- 未通过：**模式 A** — prompt 0a～0d 生成 API 优先动态页，跳过 [1/7]～[3/7]

**兜底**

| 情况 | 处理 |
|------|------|
| 预检通过 | 不调 LLM |
| 需求分析为空 | warning，仍尝试生成 |
| AI 无有效 Vue | **终止流程** |
| 重试 | 无 |

**代码位置**

- `LowcodeStaticPageQualityChecker.java`
- `LowcodeAgentServiceImpl.runStep0IfNeeded()`

---

### 步骤 1 `[1/7]`：字段映射分析

**任务**：扫描静态页，产出 Mock→物理列映射、categoryType、列表 alias 对照表。

**兜底**：无 LLM 重试；下游 `fieldMappingHelper` 解析；步骤 7 校验暴露问题。

**Prompt ID**：`320000000000000001`

---

### 步骤 2 `[2/7]`：SQL 设计

**任务**：设计 `<sqls>` 自定义查询，Dry-run 校验。

**兜底**

- AI 声明「无需 SQL」→ 放行
- 校验失败 → **最多 3 次** LLM 自纠错
- 3 次失败 → **终止**

**Prompt ID**：`320000000000000002`

---

### 步骤 3 `[3/7]`：数据服务 JSON

**任务**：SQL → `SysLcDataService[]` JSON。

**兜底**

- AI JSON 解析失败 → `buildDataServicesFromSqlDesign(step12)` 从 SQL 文档构建
- 仍为空 → `[]`，走通用 CRUD

**Prompt ID**：`114`

---

### 步骤 4 `[4/7]`：Vue 基础 Script

**任务**：CRUD、getList、分页、弹窗跳转等基础逻辑（不含 ECharts/树）。

**兜底**：步骤 7 `LowcodeVueScriptFixer` 修正列表解析、参数名、recordId 等。

**Prompt ID**：`320000000000000003`

---

### 步骤 5 `[5/7]`：高级 Script

**任务**：ECharts、分类树、部门树、上传等。

**兜底**

- `LowcodeVueTreeLoaderInjector` 自动注入树加载
- `LowcodeVueDataMappingInjector` 自动注入 `mapListRowFields`
- 步骤 7 失败 → 与步骤 6 一起 **最多重试 3 次**

**Prompt ID**：`318622790901174272`

---

### 步骤 6 `[6/7]`：Template 重写

**任务**：动态绑定 template，保留 LC 标记。

**兜底**

- `LowcodeVueTemplateProcessor` 规范化
- `LowcodeVueComponentReplacer` 替换 RelatedField/FileUpload 等
- `ensureDynamicRendererDialog` 注入/还原弹窗

**Prompt ID**：`154`

---

### 步骤 7 `[7/7]`：合并、校验、编译

**任务**

1. `LowcodeVueCodeAssembler.assembleFinalVueCode`
2. `LowcodeVueCodeValidator.validateGeneratedVue`（硬校验）
3. `detectDataServiceFieldMismatchHint`（**软提示，不阻断**）
4. `publishVersion(test)` Vite 编译
5. `persistDataServices` 注册数据服务

**兜底**

| 类型 | 处理 |
|------|------|
| 硬校验失败 / Vite 失败 | 重试 5+6+7，最多 3 次 |
| 字段映射 hint | SSE warning，继续编译 |
| 3 次仍失败 | 回滚 vueSource，error |
| 多表格误报 | 只校验 `data-lc-type="table"` 或 API 绑定的主列表 |

**代码位置**

- `LowcodeVueCodeValidator.extractListBoundTableProps()`
- `LowcodeVueCodeAssembler.java`

---

## 4. 前端改造（已实现）

### 4.1 按钮位置

- 「AI一键转换」移至步骤 2「编写代码」旁（`currentStep === 2`）
- 从「动态接口开发」向导 dialog 中移除 Agent 按钮

### 4.2 Agent 事件处理

- `processAgentEvent` **仅写日志**，不再回填 wizard 各步 textarea
- 成功：`loadData` + `handleServiceQuery`
- `staticPage` 事件：更新 `form.vueSource`
- 进度条适配 `[0/7]`～`[7/7]`

### 4.3 启动前静默保存

- `handleRunAgent` 先 `savePageSource`，避免编辑器未保存

**文件**：`huidiandian-ui/src/views/pc/ai/write/index.vue`

---

## 5. 模式 A（API 优先步骤 0）— 已实施

### 5.1 动机

步骤 0 若只生成 Mock 静态页，仍需 1.1 逆向映射 → 字段错配风险仍在。  
**预检失败场景**（空页、无 LC 标记、Mock 字段）更适合直接走 API 优先，让 prop 与 SQL alias 同源设计。

### 5.2 子流程设计

预检未通过时，**替换**原 Mock 静态页生成为 API 优先生成：

```
[0a/7] 轻量字段/区块分析（复用 1.1 prompt，输入：pageDescription + 模块元数据，无 vueSource）
         ↓
[0b/7] SQL 设计 + Dry-run（复用 1.2，最多 3 次重试）
         ↓
[0c/7] JSON 配置 + 临时注册数据服务（复用 1.3 + buildDataServicesFromSqlDesign）
         ↓
[0d/7] 生成「已接 API」Vue（新 prompt，禁止 Mock，getList 直接调 /api/lc/data-service/{code}）
         ↓
跳过 [1/7]～[3/7]（或做结果复用），进入 [4/7]～[7/7]
```

预检通过时：**不变**，仍走现有 [1/7]～[7/7]。

### 5.3 新增 Prompt 需求（0d）

基于 `doc/prompt.TEXT` 改造，关键差异：

| 项 | Mock 静态页 (129) | API 优先动态页 (新 prompt) |
|----|-------------------|---------------------------|
| 数据来源 | Mock 数组 | `/api/lc/data-service/{code}` |
| 列表赋值 | 本地 ref 模拟 | `Array.isArray(res.data) ? …` 标准写法 |
| 字段名 | 附录 A 物理列 | 与步骤 0b SQL SELECT 别名一致 |
| LC 标记 | 必须 | 必须 |
| 图表/统计 | Mock 数字 | 对应 chart/stats 数据服务 |

**建议 Prompt ID**：新建 `320000000000000004`（或配置表录入）

### 5.4 后端改造清单

| 序号 | 任务 | 文件/类 |
|------|------|---------|
| 1 | `runStep0IfNeeded` 分支：Mock vs API 优先 | `LowcodeAgentServiceImpl` |
| 2 | 抽取 `runStep11AnalysisForDescription()`（无 vueSource 输入） | 同上 |
| 3 | 步骤 0 内复用 `runStep12SqlDesign` / `runStep13DataServices` | 同上 |
| 4 | 新增 `runStep0dDynamicVueGeneration(services, analysis)` | 同上 |
| 5 | 主流程判断：若 0 已产出 analysis/sql/services，跳过 1～3 或传入已有结果 | `executeConversionPipeline` |
| 6 | 步骤 0c 可选「预注册」数据服务（或延迟到最终 persist） | `persistDataServices` 拆分 |
| 7 | SSE 事件扩展：`step0Analysis` / `step0Sql` 等（optional） | `LowcodeAgentSseHelper` |

### 5.5 前端适配

- 进度文案区分「Mock 初始化」vs「API 优先生成」
- `staticPage` 事件改为 `dynamicPage` 或复用并标注来源

### 5.6 验收标准（模式 A）

- [ ] 空 vueSource 页面一键转换成功率 ≥ 现有 +20%（字段类 error 下降）
- [ ] 生成页 `el-table-column prop` 与数据服务 SELECT 别名 100% 可在对照表追溯
- [ ] 无 Mock 英文字段（itemCode 等）残留
- [ ] Vite 编译通过，列表可正常加载
- [ ] 已有合格静态页（form.vue 类）行为与改造前一致

---

## 6. 实施阶段与排期建议

### 阶段一：已完成 ✅

| 项 | 状态 |
|----|------|
| 7 步 SSE 标识 [0/7]～[7/7] | ✅ |
| 静态页预检 + Mock 初始化（步骤 0） | ✅ |
| 表格校验按主列表作用域 | ✅ |
| 字段不匹配改软提示 | ✅ |
| 前端按钮迁移 + Agent 不回填 wizard | ✅ |

### 阶段二：模式 A 核心 ✅

1. 新建 API 优先 prompt（0d）— `320000000000000004`
2. `runStep0IfNeeded` 分支重构
3. 主流程跳过重复 1～3 步
4. 联调 3～5 个典型页面（列表页、详情+子表、纯表单）

### 阶段三：优化与观测（建议 1 周）

1. 转换成功率 / 各步失败率埋点
2. 步骤 0 预检规则可配置化
3. prompt 版本管理与 A/B 对比
4. 用户可选「强制 Mock 初始化 / 强制 API 优先」开关

---

## 6.1 常见失败模式与提示词/校验防护（2026-06-09）

一键转换后若出现运行时问题，优先通过**重新转换**验证，而非手改 `page.js`。以下模式已写入步骤 4/5/6 提示词、`LowcodeAgentServiceImpl` 系统指令及 `LowcodeVueCodeValidator` 自动重试规则：

| 现象 | 根因 | 防护 |
|------|------|------|
| 附件上传 401 | 原生 `el-upload` 缺 `uploadHeaders` | 提示词要求 `getUploadAction`+`uploadHeaders`；校验拦截 |
| 部门树/多接口全挂 | `onMounted` 调用未定义的 `loadDeptTreeOptions()` | 提示词禁止；校验拦截；注入层清理 |
| 部门树接口成功但无数据 | 结果只写缓存未赋 `deptTree` | 步骤 5 要求 `getDeptTree` 写模板变量 |
| 列表页 `recordId is not defined` | 列表页误注入详情页 `watch(recordId)` | 步骤 4 列表禁止 recordId；校验拦截 |
| 高级查询字段串绑 | 多控件共用 `advancedParams.xxx` | 步骤 3/5 每字段唯一 v-model；校验拦截 |
| 查看/修改弹窗无数据 | `data-id` 而非 `:id="formId"`；详情页未读 `props.id` | 步骤 3 禁止 data-id；步骤 4 要求 recordId；详情注入 |

**同步数据库提示词**：修改 `doc/prompt_step*.text` 后执行 `python doc/sql/update_prompts.py --export-update` 生成 `doc/sql/update_prompts_6_steps_update.sql`，或在有 DB 环境时 `python doc/sql/update_prompts.py` 直接同步 `ai_prompt` 表。

---

## 7. 风险与对策

| 风险 | 对策 |
|------|------|
| 步骤 0 API 优先耗时长（多 3 次 LLM） | 仅预检失败触发；预检通过零开销 |
| 一步生成动态 Vue 质量不稳定 | 仍走 4～7 补全 + 校验 + Vite |
| 数据服务预注册后转换失败留下脏数据 | persist 仍放在最终成功路径；或 0c 用内存不落库 |
| 详情页多数据源（主表+选择器） | 校验器已排除弹窗表；API 优先生成时需 prompt 明确「选择器用独立服务或 RelateSelect」 |
| LLM 成本高 | Admission 限流已有；可考虑步骤 4/5 合并为单次调用（长期） |

---

## 8. 关键代码索引

| 模块 | 路径 |
|------|------|
| 流程编排 | `huidiandian-ai/.../LowcodeAgentServiceImpl.java` |
| 静态页预检 | `huidiandian-ai/.../LowcodeStaticPageQualityChecker.java` |
| Vue 校验 | `huidiandian-ai/.../LowcodeVueCodeValidator.java` |
| 代码合并 | `huidiandian-ai/.../LowcodeVueCodeAssembler.java` |
| Script 修正/注入 | `huidiandian-ai/.../LowcodeVueScriptFixer.java` 等 |
| SQL/JSON 兜底 | `huidiandian-ai/.../LowcodeDataServiceHelper.java` |
| 前端入口 | `huidiandian-ui/src/views/pc/ai/write/index.vue` |
| 初始化页 Prompt | `doc/prompt.TEXT`（对应 prompt 129） |
| 分析/转换 Prompt | `doc/prompt_step1_analysis.text` 等 |

---

## 9. 附录：Prompt ID 对照

| 步骤 | Prompt ID | 说明 |
|------|-----------|------|
| 0 Mock 初始化 | 129 (PC) / 115 (mobile) | 编写初始化页面 |
| 0d API 优先 | 320000000000000004 | 直接接数据服务的 Vue |
| 1 字段分析 | 320000000000000001 | 步骤 1.1 |
| 2 SQL 设计 | 320000000000000002 | 步骤 1.2 |
| 3 JSON 配置 | 114 | 步骤 1.3 |
| 4 基础 Script | 320000000000000003 | 步骤 2.1 |
| 5 高级 Script | 318622790901174272 | 步骤 2.2 |
| 6 Template | 154 | 步骤 3 |

---

## 10. 决策记录

| 日期 | 决策 | 理由 |
|------|------|------|
| 2026-06-08 | 一键转换扩展为 7 步，增加步骤 0 预检 | 提高低质量静态页转换成功率 |
| 2026-06-08 | 表格字段不匹配改为软提示 | 避免无意义 LLM 重试；弹窗表误报 |
| 2026-06-08 | Agent 与动态接口开发向导解耦 | 向导保留手动调试；Agent 独立进度 |
| 2026-06-08 | 模式 A 仅在预检失败时实施 | 平衡准确率与耗时；不破坏已有合格静态页 |

---

*本文档随实现进度更新，阶段二完成后请补充模式 A 的实际 Prompt ID 与接口变更说明。*
