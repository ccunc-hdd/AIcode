# 静态转动态 · 数据绑定链路与新接口契约

> **本文档定位**：从「接口契约 + 四步数据绑定链路」视角定义静态转动态能力，明确**新建接口**与现有「一键编写」的边界。
> SQL 生成、准确率、Vue 三段生成等**实现细节不在此重复**，统一引用 `doc/static_to_dynamic_oneclick_plan.md`（下称 *oneclick_plan*）。
> 本文回答的是「**接口长什么样、节点如何识别、数据源如何选、binding/schema 产出什么结构**」。
>
> **与 *oneclick_plan* 的统一口径**：「一键转换」= **人工确认映射后**自动跑完 S2–S7（无需复制粘贴）。**不是**跳过映射确认的全自动直冲。

---

## 1. 背景与定位

平台已有两条链路：

| 链路 | 入口 | 输入 | 目标 |
|------|------|------|------|
| AI 一键编写（已落地） | `POST /ai/agent/staticToDynamic` | 页面设计说明，**不读**已有 Vue | 从零生成 `lc-*` 页面 |
| 静态转动态（本文档，新建） | `POST /ai/agent/staticToDynamicConvert` | **读取**已有静态 `vueSource` + 模型元数据 | 把静态/Mock 页改成 binding 动态页 |

**核心诉求**：把一张已有静态页（含 `ref([...])` / 硬编码 Mock）按下述链路转为数据驱动页面：

```
静态 Vue / Mock
  → ① 识别可绑定节点（系统扫描 + 建议）
  → ②【人工闸门】确认映射关系 + 选数据源 / 新建数据服务意图
  → ③ 生成 binding + schema + 组件替换清单
  → ④ 写回页面 + 草稿 accept + 快照
```

**人工确认（强制）**：② 为硬闸门，**不做全自动直冲**。系统只产出建议；**必须经人工确认后**才进入 ③④。未确认则挂起；取消 / 超时则整次转换终止，不改页、不落正式服务。

两条链路**独立并存**，共享 Helper，但**不共用主流程编排**，避免互相改坏。同 `templateId` 在编写与转换之间互斥（共用模板锁）。

---

## 2. 与「一键编写」的边界（强制）

| 维度 | 一键编写（保留，勿动语义） | 静态转动态（新建） |
|------|--------------------------|-------------------|
| 接口 | `POST /ai/agent/staticToDynamic` | `POST /ai/agent/staticToDynamicConvert` |
| 流水线 | `LowcodeWritePipeline`（W1/W2/W3） | `StaticToDynamicPipeline`（S1–S7） |
| 上下文 | `LowcodeConversionContext` | `StaticToDynamicContext` |
| 是否读 vueSource | 否 | **是** |
| 确认接口 | `POST /ai/agent/confirmMapping`（`mode` 缺省/`write`） | 同路径，`mode=convert` + **独立载荷字段** |
| 会话主键 | `sessionId` | **同样强制 `sessionId`** |
| 确认超时 | 默认 30 分钟（现网可配） | **convert 专用 10 分钟**（独立配置项） |

> **红线**：禁止把转换逻辑塞进 `staticToDynamic`。现有 `/staticToDynamic` 命名虽含 "staticToDynamic" 字样，实为「一键编写」，语义不得更改。

---

## 3. 四步数据绑定链路

链路映射到 *oneclick_plan* 的 S1–S7；本文档只描述**每步的输入/产物契约**。算法细节见 *oneclick_plan* 标题「S1 — 分析页面映射」「S2 — 编写业务 SQL」等（**不用章节编号引用**）。

| 本文四步 | 对应 oneclick S 步 | 产物（契约） | 人工？ |
|----------|-------------------|-------------|--------|
| ① 识别可绑定节点 | S1 | `BindableNode[]` + 建议映射（§5.1） | 系统自动 |
| ② 确认映射 + 选数据源 | S1 闸门 → 确认后进 S2/S3 | `ConvertFieldMapping[]` + `DataSourceDecision[]`（§5.2） | **强制人工** |
| ③ 生成 binding + schema + 组件替换清单 | S3 + S4/S5 | `binding_json.fieldMappings` + 服务 schema + `FormFieldComponentOverride[]`（§5.3/§5.4） | 系统自动 |
| ④ 写回页面 + 落库 | S6 + S7 | 新 `vueSource` + 草稿 accept + `SysLcPageVersion` 快照 | 系统自动 |

### ② 人工确认范围（强制闸门）

系统推送 `bindingPlan`（含 `sessionId`）后挂起；前端展示确认面板，用户确认后调用 `confirmMapping`。确认内容至少包括：

| 确认项 | 说明 | 未确认则 |
|--------|------|----------|
| **节点动作** | 每个节点 `action=bind \| keep_mock \| skip` | 禁止进入 ③ |
| **字段映射** | Mock/UI 字段 ↔ 物理表列（仅 `action=bind`） | 禁止进入 ③ |
| **数据源策略** | `builtin_list` / `builtin_crud` / `custom_sql` / `mock` / `option` | 禁止进入 ③ |
| **新建服务意图**（仅 `custom_sql` + `newService`） | 涉及表清单 + 用途说明；SQL 正文仍由系统生成 | 禁止进入 S2 |

> 人工确认的是**映射关系与选源决策**，不是手写完整 SQL。

### 数据源路由铁律（确认后由系统执行）

沿用 *oneclick_plan*「S1 取数路由（单表 / 多表）」：

| 区块判定 | 数据源 | 产物 |
|---------|--------|------|
| 业务表 ≤ 1（系统表 JOIN 不计） | `builtin_list` / `builtin_crud` | binding 指向表，**不写** SQL |
| 业务表 ≥ 2（JOIN / 跨表聚合） | `custom_sql` → 数据服务草稿 → accept | SQL 落库前 `validateSql` |
| 装饰 / 预设卡片 | `mock`（`action=keep_mock`） | **不造假表** |
| 下拉 / 分类选项 | `option`（`optionType=remote\|text`） | 分类树或本地 options，非区块级数据源 |

**`stats` / `chart` 不是无条件 `custom_sql`**：同样先按**业务表数量**裁决。单业务表统计/图表 → 内置 list + 前端聚合（或后续产品化单表聚合 API）；仅跨表才允许 `custom_sql`。

---

## 4. 新接口契约

### 4.0 前置 DDL（P0 必做）

```sql
-- 乐观锁整数版本（与 SysLcPageVersion.version_num 发布号不同概念）
ALTER TABLE sys_lc_page_source
  ADD COLUMN version INT NOT NULL DEFAULT 1 COMMENT '乐观锁版本，写回 vue_source 时 CAS +1';

-- 设计器/引擎用的绑定契约（可与 vueSource 内注入逻辑并存）
ALTER TABLE sys_lc_page_source
  ADD COLUMN binding_json LONGTEXT NULL COMMENT '静态转动态 binding 契约 JSON';
```

- **快照备份**：复用现有 `sys_lc_page_version`（`SysLcPageVersion`），**不新建** `sys_lc_page_source_history`。
- S7 写回前：将旧 `vueSource` 写入一版 `SysLcPageVersion`（`version_num` 可用 `convert-{yyyyMMddHHmmss}` 或自增策略，实现时与发布流水约定前缀避免冲突）。

### 4.1 启动转换（SSE）

```
POST /ai/agent/staticToDynamicConvert
Accept: text/event-stream
Body: AgentConvertReqVo {
  templateId,      // sys_lc_page_source 主键
  modelId,         // 主模型（可空，S1 可回填）
  pageCategory,    // 子系统/分类
  allowNative      // 是否允许 api_native_* 逃生舱，默认 false
}
```

**握手失败（不开 SSE 流，直接 HTTP JSON）**：

| 条件 | HTTP | code |
|------|------|------|
| 同 `templateId` 已有编写或转换活跃会话 | 409 | `DUPLICATE_SESSION` |
| 当前用户挂起确认会话 ≥ 3 | 429 | `TOO_MANY_PENDING` |
| 模板不存在 / 无权限 | 404 / 403 | 沿用现网 |

**成功开流后**：

- 首包或早期进度事件携带 `sessionId`（后续 `confirmMapping` **必填**）。
- **映射确认固定为强制闸门**：无 `confirmMode=none`。
- 复用 `@RateLimiter`、`LowcodeAgentAdmissionService`（模板锁）、SSE 超时配置。
- 取消：`POST /ai/agent/cancel`，Body 带 `templateId`；会话需记录 `pipelineType=convert|write`，cancel 释放对应挂起确认。
- **挂起超时**：convert 专用配置，默认 **10 分钟**（与一键编写 30 分钟分离）。超时 SSE `error(code=CONFIRM_TIMEOUT)`，不落库、不改页。
- **挂起会话上限**：按**用户**计，最多 3 个 `PENDING_CONFIRM`；在启动握手时检查（见上表）。

**执行时序**：

```
客户端 POST staticToDynamicConvert
  →（握手校验 409/429）→ 开 SSE，下发 sessionId
  → S1 扫描 → SSE bindingPlan（建议 + expectedVersion）→ 状态 PENDING_CONFIRM
  → 用户确认
  → POST confirmMapping(sessionId, mode=convert, approved, …)
  → 校验通过 → mappingConfirmed → S2…S7 → success / error
```

### 4.1.1 会话与 SSE 生命周期（修正可恢复性）

现网 `LowcodeAgentSessionManager`：**SSE 断开即 cancel**。若不改，刷新后无法恢复。

**P0 约定（可落地）**：

1. convert 进入 `PENDING_CONFIRM` 后：**SSE 断开只标记 `sseDetached`，不 cancel 会话、不释放模板锁**（直到确认超时 / 用户 cancel / 确认后流水线结束）。
2. P0 **不做**「刷新后无感续跑」；刷新后引导用户：`GET .../session` 取回 `bindingPlan`，再 **重新 POST Convert 会 409**——因此 P0 前端应提示「请勿关闭进度窗；若断开请 cancel 后重开」。
3. **P1**：`GET /ai/agent/staticToDynamicConvert/session?templateId=` 返回 `PENDING_CONFIRM` + 缓存的 `bindingPlan` + `sessionId`；前端用同一 `sessionId` 调 `confirmMapping`，无需重扫。可选：提供「重挂 SSE」仅用于听后续进度（确认后阶段）。

```
GET /ai/agent/staticToDynamicConvert/session?templateId={templateId}
```

| 结果 | HTTP | Body |
|------|------|------|
| 挂起中 | 200 | `status=PENDING_CONFIRM`, `sessionId`, `bindingPlan`, `expectedVersion`, `expiresAt` |
| 无 / 已超时 | 404 | `code=SESSION_NOT_FOUND` |

> P0 可实现该 GET（读内存会话），但产品文案按「弱恢复」；P1 再做 UI 恢复流。

### 4.2 映射关系确认（② 强制闸门）

```
POST /ai/agent/confirmMapping
Body: AgentConfirmReqVo {
  sessionId,                              // 强制；与现网一键编写一致
  templateId,                             // 与会话校验一致
  mode: "convert",                        // 缺省/"write" → 现有编写逻辑，字段语义不变
  approved: true|false,                   // false = 拒绝并终止（对齐现网）
  convertFieldMappings: ConvertFieldMapping[],  // 勿复用 fieldMappings 字段名
  decisions: DataSourceDecision[],
  additionalNodes: AdditionalBindableNode[]     // 可选
}
```

**为何不用同名 `fieldMappings`**：现网 `AgentConfirmReqVo.fieldMappings` 已是 `SqlFieldMappingItem`（`serviceCode/alias/physicalColumn`），前端一键编写已绑定。convert 使用 **`convertFieldMappings`**，避免破坏编写链路。

**`mode` 路由**：

| mode | 路由 |
|------|------|
| 缺省 / `"write"` | 现有 `LowcodeWritePipeline` 确认（`stage`/`zones`/`fieldMappings`/`sqlResult` 不变） |
| `"convert"` | 本契约校验；忽略编写专用字段 |

**校验规则**：

1. `sessionId` 必填；会话不存在 / 非挂起确认 → `404 SESSION_NOT_FOUND`。
2. `mode` 与会话 `pipelineType` 必须匹配 → 否则 `400 MODE_PIPELINE_MISMATCH`。
3. `approved=false`：终止流水线，不落库、不改页；返回成功受理即可。
4. **乐观锁预检（早早告警 / 算力保护）**：在收到 `approved=true` 时，服务端首先读取数据库当前 `sys_lc_page_source.version` 与会话 Context 中的 `expectedVersion` 比对。若已被并发修改，直接返回 `409 VERSION_CONFLICT` 并终止会话，**避免无效消耗后续 S2–S6 的大模型生成算力**。
5. `approved=true`：`decisions` 必须覆盖 S1 全部非 `decorative` 节点 + `additionalNodes`；每个节点须有 `action`。缺项 → `400 MISSING_MAPPING`（列出 `nodePath`）。
6. `action=bind` 时：该节点相关 `convertFieldMappings` 完整；`source=builtin_*` 必有 `table`；`source=custom_sql` 必有已有 `serviceCode` **或** `newService`。
7. `newService.purpose`：非空且长度 ≥ 5。P0 **只做长度校验**；意图词模糊仅 `warning`，不 `400 INVALID_PURPOSE`。
8. 同一 `sessionId` 重复确认 → `409 CONFIRM_ALREADY_SUBMITTED`。
9. 确认受理后：服务端为每个 `newService` **分配** `serviceCode`（`api_stats_*` / `api_chart_*` 规则见 *oneclick_plan*），在 SSE `mappingConfirmed` 中带回 `{ nodePath, serviceCode }`；**禁止客户端自造编码**。

### 4.3 SSE 事件约定

| type | 含义 | 关键字段 |
|------|------|---------|
| `session` | 开流后下发 | `sessionId`, `pipelineType=convert` |
| `progress` / `info` | 步骤进度 | `step: 1..7`, `total`, `estimatedRemainSecs` |
| `bindingPlan` | ①完成，等待确认 | `nodes`, `suggestedConvertFieldMappings`, `suggestedDecisions`, `expectedVersion` |
| `mappingConfirmed` | ②已受理 | `allocatedServiceCodes[]` |
| `warning` | 可降级 / 提醒 | `nodePath`, `reason`, `code?` |
| `dataServiceSaved` | 正式服务已 accept | `code`, `id` |
| `error` | **不可恢复**失败 | `message`, `code` |
| `success` | 完成（可含部分降级） | `services[]`, `warnings[]`, `degradedNodes[]`, `pageVersion`, `bindingJsonVersion` |

- `pageVersion`：写回后的 `sys_lc_page_source.version`（整数乐观锁）。
- `degradedNodes[]`：`{ nodePath, reason }`，最终未成功绑定的节点。
- **SQL 重试耗尽**：默认 **不**发 `error`；发 `warning(code=SQL_VALIDATE_FAILED)` 并将该节点记入 `degradedNodes`（保留 mock）。仅当配置 `strict=true` 时整页 `error(SQL_VALIDATE_FAILED)`。
- **Vite 失败无法修复**：`error(VUE_BUILD_FAILED)`；丢弃未 accept 的草稿；不写 `vueSource`（页保持原样；内存 `vueSnapshot` 仅用于对照）。

### 4.4 错误码枚举

| code | HTTP / 通道 | 含义 | 前端建议 |
|------|-------------|------|----------|
| `DUPLICATE_SESSION` | 409 握手 | 页面已有编写/转换 | 等待或先 cancel |
| `TOO_MANY_PENDING` | 429 握手 | 用户挂起确认 ≥ 3 | 先完成或取消 |
| `CONFIRM_TIMEOUT` | SSE error | convert 挂起超 10 分钟 | 重新发起 |
| `SESSION_NOT_FOUND` | 404 | 无会话 / 已过期 | 重新发起 |
| `MISSING_MAPPING` | 400 | 确认载荷缺节点/字段 | 补全面板 |
| `INVALID_SOURCE_DECISION` | 400 | 选源字段不完整 | 修正面板 |
| `MODE_PIPELINE_MISMATCH` | 400 | mode 与会话类型不符 | 检查参数 |
| `CONFIRM_ALREADY_SUBMITTED` | 409 | 重复确认 | 忽略或看进度 |
| `SQL_VALIDATE_FAILED` | SSE warning（默认）或 error（strict） | SQL 重试耗尽 | 查看 degradedNodes |
| `VUE_BUILD_FAILED` | SSE error | Vite 失败 | 人工修页后重试 |
| `VERSION_CONFLICT` | 409 (confirm) / SSE error (S7) | 乐观锁冲突（confirm 阶段预检拦截或 S7 CAS 写回冲突） | 提示用户页面已被修改，请刷新后重试 |
| `COMMIT_FAILED` | SSE error | 页写成功但草稿 accept 失败（见 §5.3 补偿） | 按提示重试 commit / 联系管理员 |

---

## 5. 核心数据结构

### 5.1 可绑定节点 `BindableNode`（① 产物）

由**新建** `BindableNodeScanService` 产出（可**复用** `LowcodeFieldMappingScanUtil` 的 path / UI-only 规则，但 Util **本身不产出** `BindableNode`）。

可选增强：对难解析页用 *oneclick_plan* 提示词 `001` 做 LLM 辅助识别，结果仍须程序门禁（表名白名单、单表禁 SQL）。

```jsonc
{
  "nodePath": "workbench.taskList",     // 稳定节点 ID（与 binding 合并键一致）
  "sourcePath": "taskList",             // 源码中变量/定位提示（可与 nodePath 相同）
  "kind": "list",                       // list | form | stats | chart | native | option | decorative
  "mockSample": [{ "title": "示例", "value": "12" }],
  "inferredFields": ["title", "value"],
  "suggestTables": ["lc_task"],
  "suggestBusinessTableCount": 1,       // 建议路由用
  "confidence": 0.82
}
```

**`kind` 判定（`BindableNodeScanService`）**：

| kind | 判定条件（优先级从高到低） | 默认建议 `source` |
|------|--------------------------|-------------------|
| `decorative` | 无绑定；纯静态；且不在 `el-form`/`el-table` 内 | `mock` + `action=keep_mock` |
| `option` | `el-select` / `el-radio-group` 等选项数组 | `option` |
| `form` | `el-form` 内对象 `v-model` | `builtin_crud`（单表） |
| `list` | `el-table` / `v-for` 对象数组 | `builtin_list`（单表）/ `custom_sql`（多表） |
| `stats` | 聚合关键词对象/数值 | **先数业务表**再建议 builtin 或 custom_sql |
| `chart` | echarts / 图表 option | 同上 |
| `native` | 仅 `allowNative=true` | `api_native_*` |

> `confidence < 0.7`：前端高亮，要求用户确认 kind / 映射。

> **扫描局限**：动态组件、`v-if` 隐藏分支等可能漏扫 → `additionalNodes`（§5.5）。

### 5.2 人工确认载荷（② 必填）

#### 字段映射 `ConvertFieldMapping`

```jsonc
{
  "nodePath": "workbench.taskList",
  "uiField": "title",
  "table": "lc_task",
  "column": "task_name",
  "fieldType": "text",              // 逻辑类型；见下表（由 componentType/columnType/relate/optionType 推断）
  "componentOverride": null,        // 非 null：强制模板组件名（平台已有组件，如 image-upload）
  "componentProps": {},
  "skip": false                     // 字段级：跳过该字段绑定
}
```

`fieldType` 推断（对齐现网 `SysLcModelColumn`，**禁止**使用不存在的 `field_type` / `related_table` / `option_source` 列名）：

| fieldType | 推断依据 |
|-----------|----------|
| `text` | 默认；`componentType` 为 `input-text`/`input` 或 varchar |
| `textarea` | `componentType=textarea`，或列名含 remark/desc/content，或 text/longtext |
| `number` | `input-number` 或数值列类型 |
| `date` / `datetime` | `date`/`datetime` 类 componentType 或列类型 |
| `image` | `componentType` ∈ `upload-image`/`image`/`image-upload` |
| `file` | `upload-file`/`file`/`upload` |
| `audio` | `audio` |
| `video` | `video` |
| `related` | `relate` 非空，或 `componentType` ∈ `related`/`input-relate`/`relate-user` |
| `select` | `select`/`options`；`optionType=text` → 本地 options |
| `category` | `optionType=remote`，或 cascader/tree-select 且关联分类树 |
| `dept` | `relate-dept`/`dept` |

#### 数据源决策 `DataSourceDecision`

```jsonc
{
  "nodePath": "workbench.taskList",
  "action": "bind",                     // bind | keep_mock | skip
  "source": "builtin_list",             // bind 时有效：builtin_list | builtin_crud | custom_sql | mock | option
  "table": "lc_task",                   // builtin_* 必填
  "serviceCode": null,                  // 已有服务；与 newService 二选一
  "newService": {                       // 需新建时；确认后服务端分配 serviceCode
    "tables": ["lc_task", "lc_task_item"],
    "purpose": "按类型统计任务数"
  }
}
```

| action | 含义 |
|--------|------|
| `bind` | 参与 ③④，按 `source` 接线 |
| `keep_mock` | 保留前端静态；等价 `source=mock`；写入 binding 标记便于以后再转 |
| `skip` | 本轮完全忽略该节点（不改模板中该区块） |

> 已删除易混的节点级 `keep` 布尔；以 `action` 为准。字段级 `skip` 仅跳过单字段。

### 5.3 binding + schema（③ 产物）与 S7 事务

**页面侧 binding** —— 写入 `sys_lc_page_source.binding_json`：

```jsonc
{
  "fieldMappings": [
    { "nodePath": "workbench.taskList", "source": "builtin_list", "table": "lc_task", "action": "bind" },
    { "nodePath": "workbench.typeStat", "source": "custom_sql", "serviceCode": "api_stats_task_type", "action": "bind" },
    { "nodePath": "workbench.chartStat", "source": "mock", "action": "keep_mock", "degraded": true, "degradedReason": "SQL EXPLAIN 校验失败，已降级保留 Mock" }
  ]
}
```

> **可视化设计器联动**：若节点在 S2–S6 生成/校验阶段降级为 Mock（如 SQL 校验失败），S7 会在 `binding_json` 对应节点自动持久化 `"degraded": true` 及 `"degradedReason"`，以便低代码设计器在打开该页面时精确高亮标红并展示原因提示。

合并键统一为 **`nodePath`**（禁止再用裸 `path`）。

**S7 提交顺序（强制，对齐一键编写 draft/accept）**：

```
1. 内存保留 vueSnapshot；写入 SysLcPageVersion 快照（旧源码）
2. 自定义 SQL 服务 → LowcodeAgentDataServiceStep.saveDrafts（仅草稿，不写正式表）
3. CAS 写回：
   UPDATE sys_lc_page_source
   SET vue_source=?, binding_json=?, version=version+1
   WHERE id=? AND version=#{expectedVersion}
   → 影响行数 0 → error(VERSION_CONFLICT)；reject 本次草稿；结束
4. CAS 成功 → accept 草稿（正式 SysLcDataService）；SSE dataServiceSaved
5. accept 失败 → error(COMMIT_FAILED)；记录补偿（页已新、服务未正式）——实现须提供「仅重试 accept」或人工运维入口；P0 至少打错误日志 + 明确 code
6. success（含 degradedNodes）
```

> **禁止**：先正式 upsert 服务再写页（version 冲突会留下「服务已改、页未改」）。  
> **禁止**：宣称 version 冲突时「服务 upsert 不受影响」。

`expectedVersion`：S1 读页时写入 Context，并随 `bindingPlan` 下发；S7 CAS 使用该值。

**运行时**：S4/S5/S6 在 `<script setup>` / `onMounted` 注入取数逻辑，保证脱离设计器也能加载数据；`binding_json` 供设计器识别契约。

### 5.4 表单字段组件替换（`form` 节点）

产出 `FormFieldComponentOverride[]`，指导 S6 将表单项换成**现网已有**上传/关联组件（与 `LcForm.vue` 一致），**不引入文档虚构的 `lc-upload-image` 等标签名**。

| fieldType | 模板替换为 | 备注 |
|-----------|------------|------|
| `image` | `<image-upload>` | 对齐 `upload-image` |
| `file` | `<file-upload>` | |
| `audio` | `<audio-upload>` | |
| `video` | `<video-upload>` | |
| `related` | `<RelatedField>` / 项目既有关联组件写法 | props 带 table/column/relateType |
| `category` | `el-cascader` / `el-tree-select` + 分类数据源 | |
| `dept` | 部门级联（与 LcForm 一致） | |
| `text`/`textarea`/`number`/`date`/`datetime`/`select` | 标准 Element Plus | 无需专有替换 |

```jsonc
{
  "nodePath": "workbench.createForm",
  "uiField": "coverImage",
  "fieldType": "image",
  "component": "image-upload",
  "props": { "limit": 3 }
}
```

S6 规则：人工 `componentOverride` 优先；Vite 失败则该字段降级 `el-input` + `warning`，不阻断整页（除非整页无法修复 → `VUE_BUILD_FAILED`）。

### 5.5 人工补充节点 `AdditionalBindableNode`

```jsonc
{
  "nodePath": "workbench.hiddenPanel",
  "kind": "list",
  "table": "lc_audit_log",
  "fields": ["id", "action", "created_at"]
}
```

- 必须同时提供对应 `ConvertFieldMapping` + `DataSourceDecision`。
- P0 仅 `kind=list|form`；`chart`/`stats` 补节点 → P1。
- 源码找不到变量时：只在 script 追加 `ref` + 请求；**template 不强行插值**（P0 验收允许「补节点无 UI」）。

---

## 6. 后端类骨架

| 类 | 职责 | 复用/新建 |
|----|------|----------|
| `LowcodeAgentController` | 新增 Convert SSE、session GET；`confirmMapping` 按 `mode` 分支 | 改现有 |
| `StaticToDynamicPipeline` | S1–S7；①后挂起；PENDING_CONFIRM 时 SSE 断连不 cancel | 新建 |
| `StaticToDynamicContext` | 含 `sessionId`、`expectedVersion`、`confirmed*`、`additionalNodes`、草稿 ids | 新建 |
| `StaticToDynamicPlanStepService` | S1 建议 → `bindingPlan` | 新建 |
| `BindableNodeScanService` | 扫描 `BindableNode[]` | **新建**（可调用 Util） |
| `LowcodeFieldMappingScanUtil` | path / UI-only 辅助 | 复用（不夸大能力） |
| `LowcodeSqlHelper` | `validateSql` | 复用 |
| `LowcodeAgentDataServiceStep` | **saveDrafts**；正式表走 accept | 复用（对齐编写） |
| `LowcodeWriteFinalCommitService` 模式 | 页 CAS + accept 草稿（可抽公共或 convert 侧仿写） | 参考复用 |
| `LowcodeBuildServiceClient` | `validateVueSource` | 复用 |
| `LowcodeAgentSessionManager` | 扩展 `pipelineType`、`PENDING_CONFIRM` 断连策略、convert 超时、用户 pending 计数 | 改现有 |

---

## 7. 分阶段落地

| 阶段 | 内容 | 验收 |
|------|------|------|
| **P0** | DDL（`version`+`binding_json`）；Convert API + Pipeline；`BindableNodeScanService`；SSE + **最小确认 UI**（可用表格/JSON 编辑，但必须能提交 `confirmMapping`）；强制闸门；确认后 S2–S7；单表 0 自定义 SQL；草稿→CAS 写页→accept；`SysLcPageVersion` 快照；乐观锁；`additionalNodes` 仅 list/form | 未确认不改页/不 accept；冲突报 `VERSION_CONFLICT`；单表页可打开 |
| **P1** | 完整确认面板（对照表+选源+低置信高亮）；session 恢复 UX；`preview_query`；stats/chart 补节点 | 可视化确认；演示有数率 ≥80% |
| **P2** | 历史版本回滚 UI（基于 `SysLcPageVersion`）；`ai_sql_gen_log` 反哺 | 可回滚转换前快照 |

#### P1 `preview_query`（占位）

```
GET /ai/agent/staticToDynamicConvert/preview
Query: sessionId, nodePath, limit=20
```

- **仅** `mappingConfirmed` 之后可调（基于已确认 decision）。
- 返回 `{ rows, total, sql? }`；`limit` 上限 100；只读库 + EXPLAIN，预估扫描 >10 万拒绝。
- P0 不实现。

---

## 8. 不做清单（防范围膨胀）

- 不改 `LowcodeWritePipeline` 主流程（仅复用 Helper / 提交模式）。
- 不重复 SQL/Vue 细节 —— 见 *oneclick_plan*。
- **不做**跳过映射确认的全自动。
- P0 不做单表自定义 SQL 例外、默认不开 `api_native_*`、不做 Diff UI。
- 不新建 `sys_lc_page_source_history`；快照用 `SysLcPageVersion`。
- 不把现网 `fieldMappings`（SQL 别名映射）改成 convert 语义。
- 不为 decorative 造表造服务。
- 表单专有替换仅 `kind=form`；组件名对齐现网，不发明未实现的 `lc-*` 上传组件。
- 人工阶段不要求手写完整 SQL。
- P0 不做「SSE 断线后无感续跑生成阶段」。

---

## 9. 文档关系

- 实现细节：`doc/static_to_dynamic_oneclick_plan.md`（引用用**标题文字**，如「S1 取数路由（单表 / 多表）」「显示文本关联规范」）
- 一键编写质量：`doc/ai_oneclick_write_quality_plan.md`
- **本文档**：接口契约 + 四步绑定链路；与 *oneclick_plan* 冲突时，**以本文档「强制人工闸门 + 草稿/CAS 提交」为准**，并应回写 *oneclick_plan*
