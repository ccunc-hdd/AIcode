## 背景与目标

本方案面向平台功能「AI 一键编写」（下称“一键编写”）自身的质量提升，而非泛泛的“如何用 AI 写代码”。目标是让一键编写从“一次提示词直接吐代码”，升级为**可控的工程化流水线**：输入可校验、输出可校验、失败可回灌、产物可追踪、风险可拦截。

### 质量目标（可验收）

- **正确性**：生成的页面/服务可编译、可运行，调用的表名/字段名/服务码均来自平台白名单，不凭空捏造。
- **一致性**：遵循项目既定规范（低代码组件边界、`request` vs `getLcData` 边界、路由声明式跳转等），避免风格漂移。
- **可维护性**：输出结构稳定，可被自动程序解析与落库；失败有明确原因与可重试策略。
- **安全性**：SQL/接口调用遵守白名单、权限与注入防护规则；禁止输出敏感信息与危险模式。

---

## 现状梳理（以现有 W1/W3 提示词为准）

目前一键编写在 `doc/agent/write/` 下已形成三段式思路（其中 W2 通常为数据服务 SQL 生成，W1/W3 文档中已有清晰约束）：

- **W1/3：编排方案**（`prompt_write_w1_plan.text`）
  - 输入：页面设计说明 + 物理表/字段白名单（不依赖已有 Vue 源码）
  - 输出：`mapping_json`（pageType、组件树、nativeBlocks、services 等）
  - 强约束：tableName/列名必须来自白名单；禁止输出 Vue/HTML/SQL
- **W2/3：数据服务**（平台已有 optimize/unpack-optimize 等提示词资源，或其他服务生成链路）
  - 输入：W1 规划的 services/nativeBlocks + 表结构白名单
  - 输出：`api_stats_* / api_chart_* / api_native_*` 等服务 SQL/JSON 配置
- **W3/3：生成 Vue SFC**（`prompt_write_w3_vue.text`）
  - 输入：W1 编排 + W2 数据服务 JSON + 布局模块
  - 输出：完整可编译 `.vue` 单文件组件
  - 强约束：表名/服务码只能来自 W1/W2；禁止 mock 业务数据；按钮用 `lc-button` 且声明式 `link`；明确 `request` vs `getLcData` 边界

**问题**：当前链路“约束在提示词里”，但**缺少平台侧的强校验与自动回灌**，导致：

- AI 输出格式偏离时，平台难以稳定解析/落地；
- 白名单违规（表名/字段/服务码）只能靠人肉发现；
- 生成代码编译失败、lint 失败后无法自动定位并修复；
- 失败不可观测：无法快速判断失败发生在 W1/W2/W3 的哪类错误。

---

## 总体方案：把一键编写做成可控流水线

### 流水线结构（建议）

```mermaid
flowchart TD
  A[W0 输入规范化/补全] --> B[W1 编排方案: mapping_json]
  B --> C{W1 校验}
  C -- 通过 --> D[W2 数据服务生成: api_*]
  C -- 拒绝/回灌 --> B
  D --> E{W2 校验}
  E -- 通过 --> F[W3 生成 Vue SFC]
  E -- 拒绝/回灌 --> D
  F --> G{W3 校验: 编译/lint/规则}
  G -- 通过 --> H[落库/提交/预览]
  G -- 自动修复回灌 --> F
```

> 说明：W1/W3 你们已经有强提示词约束；本方案新增的关键是 **W0 输入结构化** 与 **W1/W2/W3 平台侧校验 + 回灌修复**。

---

## W0：输入规范化（平台侧，不交给模型猜）

### 输入协议（建议最小化字段）

前端提交“一键编写”请求时，不要只传一段自然语言，至少传结构化字段：

- **pageMeta**：系统/节点/页面名、pageType（可空）、布局偏好（可空）
- **designDescription**：设计说明（原文）
- **constraints**：
  - **tableWhitelist**：可用物理表名清单（附录 B 的 `{child_nodes_modules_tableNames}`）
  - **columnWhitelist**：字段清单（附录 B 的 `{child_nodes_modules_columns_columnNames}`）
  - **serviceCodeWhitelist**：若已有服务，传已有 serviceCode 清单
  - **routeWhitelist**：`{target_node_detail_templates}`（用于 `lc-button.link` 选择）
- **acceptance**：验收点（至少 5 条，支持平台自动补全默认模板）

### 平台补全规则（示例）

- 若用户未提供验收点，平台自动插入默认验收清单（编译通过/无 mock/白名单校验通过等）。
- 若用户未提供 pageType，允许 W1 判定，但要求 W1 输出必须带判定依据（已有 W1 analysis 格式即可）。

---

## W1：编排方案（保持提示词强约束 + 增加平台硬校验）

### 输出协议（平台强制）

W1 必须输出：

- 人类可读 `<analysis>`（你们已有固定格式）
- 机器可读 `<mapping_json>` JSON（你们已有固定格式）

平台侧只解析 `<mapping_json>` 区块，避免模型多说话导致解析不稳。

### 平台侧硬校验（必须做，不依赖提示词自觉）

对 `<mapping_json>` 做以下校验，失败直接打回 W1 重试（带错误摘要）：

- **表名校验**：`tableName`、`components[].tableName`、`subTables[].tableName`、`nativeBlocks[].description` 中提及的表名，必须在 `tableWhitelist`。
- **字段校验**：若 W1 规划了外键列（如 `subTables[].parentKey` 或 services join 关键字段），必须存在于对应表字段白名单。
- **服务数量限制**：`services.length <= 6`（你们 W1 提示词已有；平台再兜底）。
- **组件枚举校验**：`components[].component` 仅允许固定集合（W1 已给出白名单）。

### W1 回灌提示（平台生成）

校验失败时，平台把错误压缩成结构化反馈（不要贴全量白名单）：

- `errorType`: TABLE_NOT_IN_WHITELIST / COLUMN_NOT_IN_WHITELIST / TOO_MANY_SERVICES / INVALID_COMPONENT
- `errorPath`: JSONPath（如 `components[2].tableName`）
- `expected`: 允许值摘要（如“必须来自 tableWhitelist”或候选的 5 个最相近表名）
- `fixInstruction`: “只修改 mapping_json 中相关字段，不要重写其它部分”

---

## W2：数据服务生成（把“可执行”变成质量门禁）

### W2 输入只来自 W1

W2 只允许根据 W1 的：

- `services[]`（`api_stats_* / api_chart_* / api_native_*`）
- `nativeBlocks[].serviceCode`

生成数据服务。禁止新增 serviceCode，禁止新增表名。

### W2 平台侧校验

- **serviceCode 校验**：输出的 serviceCode 必须完全覆盖 W1 规划的服务码，且不多不少（允许 W1 services 为空则 W2 输出空数组）。
- **SQL 白名单校验**（如果 W2 产出 SQL）：
  - FROM/JOIN 表必须在 `tableWhitelist`
  - ON 条件列必须在对应表字段白名单
  - 禁止危险语句：`DROP/ALTER/TRUNCATE` 等
- **接口契约校验**：返回字段必须匹配 W1 的 `dataKeys/valueKeys/chartKeys` 描述（字段缺失要打回）。

---

## W3：生成 Vue SFC（增加“编译+lint+规则”三层门禁）

### W3 平台侧静态规则校验（无需启动项目也能做）

在落库/发布前做字符串级规则检测（快速、便宜）：

- **禁止项**：`mock` 业务数组、`router.push` 跳转（应使用 `lc-button link`）、`import echarts`
- **边界规则**：`getLcData('lc_xxx/' + id)` 这类错误用法（W3 提示词已有，平台再兜底）
- **表名/服务码引用**：
  - `.vue` 中出现的 `table-name="..."` 必须来自 W1 mapping_json
  - 出现的 `getLcData('api_*')` 必须来自 W2 输出

### W3 平台侧可执行校验（推荐）

对生成产物做一次最小成本的“可执行性检查”：

- **前端**：在构建服务中做 `lint`/`typecheck`/`build`（视项目情况取其一或全做）
- **失败自动回灌修复**：
  - 只回灌“错误摘要 + 相关文件片段/行号范围”
  - 指令明确：“只修复这些错误，不改动无关代码”

> 你们已有 `lowcode-build-service`，非常适合承接这一步作为门禁与自动修复闭环的执行器。

---

## 可观测性与审计（上线必备）

为每次“一键编写”生成一个 traceId，并保存：

- 输入（W0 协议，脱敏）
- W1/W2/W3 原始输出（含模型版本、提示词版本、耗时、token）
- 平台校验结果（通过/失败原因）
- 回灌次数与最终产物摘要（文件列表、关键规则命中情况）

这样可以快速定位问题属于：提示词缺陷、白名单缺陷、模型不稳定、还是执行环境问题。

---

## 里程碑（建议按最短路径交付）

### M1（1-2 天）：平台侧 W1 JSON 解析 + 白名单硬校验 + 回灌重试

- 目标：解决“表名/字段/组件枚举乱写”和“输出格式漂移”。

### M2（2-4 天）：W3 规则校验 + 低成本编译门禁 + 自动修复回灌

- 目标：解决“生成代码不可编译/常见边界违规”。

### M3（4-7 天）：W2 SQL/契约校验 + 服务码闭环

- 目标：解决“服务码乱造、SQL 联表乱写、字段不匹配”等深层问题。

### M4（持续）：可观测性面板 + 提示词版本化发布

- 目标：持续迭代与回归控制。

---

## 验收清单（建议纳入默认 acceptance）

- [ ] W1 输出可被平台稳定解析到 `<mapping_json>`，且 JSON schema 校验通过
- [ ] W1 `<mapping_json>` 中所有 tableName/列名均通过白名单校验（平台侧）
- [ ] W2 输出 serviceCode 与 W1 规划完全一致，且 SQL 白名单校验通过（如涉及 SQL）
- [ ] W3 输出 `.vue` 通过静态规则校验（禁止项、边界项、表名/服务码引用一致性）
- [ ] 触发 lint/build 失败时可自动回灌修复，且修复次数有上限（例如 2 次）
- [ ] 全链路 traceId 可追踪（输入、提示词版本、输出、校验、回灌、最终产物）

