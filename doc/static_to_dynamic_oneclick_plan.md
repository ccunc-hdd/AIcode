# 静态转动态 · AI 一键转换方案

## 1. 背景与目标

平台「代码编写」页（`huidiandian-ui/src/views/pc/ai/write/index.vue`）已有 **「静态转动态」7 步向导**：

1. 分析页面映射  
2. 编写业务 SQL  
3. 生成 JSON 配置  
4. 生成 Vue 基础脚本  
5. 补全高级脚本  
6. 重写 HTML 模板  
7. SQL 确认与集成  

当前执行方式是：**后端下发提示词 → 人复制到外部 AI → 粘贴回向导**。最大痛点是第 2 步产出的自定义 SQL 经常报错，校验又偏晚、易误报，导致演示中断。

### 本方案目标

为该 7 步向导增加 **AI 一键转换**：服务端自动串联 7 步，读取已有静态 Vue，完成「静态数据 → 动态接口 / 单表 API / 单表 list」与「特殊组件 → 项目自定义组件」的转换，且 **SQL 在落库前可校验、可重试**。

**数据取数铁律（全流程强制）**：

| 场景 | 必须走 | 禁止 |
|------|--------|------|
| **单表**查询 / 列表 / 详情 / CRUD | 平台内置 API：`/lowCode/data/{table}/list`、`get`、增删改 | 编写自定义数据服务 SQL |
| **多表**关联 / 跨表聚合统计 / 复杂图表 | 自定义数据服务 SQL（`api_stats_*` / `api_chart_*` / 必要时 `api_native_*`） | 用单表内置 API 硬凑多表结果 |

判断口径（S1 映射阶段落地）：**业务表**只需一张（含该表上的过滤、排序、分页、单表聚合；`sys_dept`/`sys_user` 等系统表 JOIN 默认不计）→ `builtin_*`；需要 **JOIN / 子查询引用 ≥2 张业务表** → 才允许 `custom_sql`。

### 与「AI 一键编写」的边界

| 维度 | AI 一键编写（已有） | 静态转动态一键转换（本方案） |
|------|-------------------|---------------------------|
| 入口 | `POST /ai/agent/staticToDynamic` | 新建 `POST /ai/agent/staticToDynamicConvert` |
| 流水线 | `LowcodeWritePipeline`（W1/W2/W3） | 新建 `StaticToDynamicPipeline`（S1–S7） |
| 输入 | 页面设计说明，**不读**已有 Vue | **读取**已有静态 `vueSource` + 模型元数据 |
| 提示词 | `320…020/021/022`（agent_write） | 复用向导提示词 `001/002/114/003/…` |
| 目标 | 从零生成 lc-\* 页面 | 把静态页改成动态页 |

两条链路**独立并存**，避免互相改坏。

---

## 2. 现状问题（针对 7 步向导）

### 2.1 流程形态

本质是人肉驱动的 **Agentic Workflow（Prompt Chaining）**：步骤顺序正确，但执行依赖人工复制粘贴，无统一编排、无步骤内闭环。

### 2.2 SQL 报错根因

| 问题 | 说明 |
|------|------|
| 生成过晚校验 | 第 2 步 AI 吐自由文本 SQL 后无即时校验，到第 3 步才调用 `/lowcode/dataService/validate` |
| 校验方式易误报 | `/validate` 对自定义 SQL 做 **真实执行且参数全填 null**，易出现 `col = NULL` 等假失败 |
| 无自动纠错 | 失败后需人退回第 2 步重生成，演示现场易卡死 |
| 动作空间过大 | LLM 一次写出完整 SQL，易臆造表/列、截断、括号不平衡 |

对比：一键编写的 W2 已具备 `LowcodeSqlHelper.validateSql`（EXPLAIN + 白名单 + autoFix + 最多 5 次重试），**同一类能力未复用到 7 步向导**。

### 2.3 相关代码锚点

- 向导 UI / 步骤名：`huidiandian-ui/src/views/pc/ai/write/index.vue`（`wizardSteps`）
- 向导提示词 ID：`320000000000000001`（映射）、`320000000000000002`（SQL）、`114`（JSON）、`320000000000000003`（基础脚本）、`318622790901174272`（高级脚本）、`154`（HTML）
- 校验接口：`SysLcDataServiceController.validate` → `DataServiceExecutionEngine.execute`（真执行）
- 可复用校验：`LowcodeSqlHelper.validateSql` / `autoFixSql`
- 可复用落库：`LowcodeAgentDataServiceStep`、`LowcodeDataServiceHelper`

---

## 3. 总体方案

**范式**：继续使用 **Agentic Workflow**（控制流由代码写死），不要改成全自主 Agent Loop 作为主流程。

**核心杠杆**：

1. **单表强制内置 API，仅多表才写数据服务 SQL**——从需求侧砍掉大部分易错 SQL。  
2. 剩余多表 SQL：生成前裁剪上下文 → 生成后按 service 校验重试 →（P1）DSL 编译 + preview。

```mermaid
flowchart TD
  UI["前端：静态转动态对话框<br/>一键转换 / 逐步手动"] --> API["POST /ai/agent/staticToDynamicConvert"]
  API --> Pipe["StaticToDynamicPipeline"]
  Pipe --> S1["S1 扫描建议：单表 builtin / 多表 custom_sql"]
  S1 --> Gate["SSE bindingPlan<br/>强制人工 confirmMapping"]
  Gate -->|取消/超时| Abort["不改页、不落正式服务"]
  Gate -->|确认通过| S2{"有多表 custom_sql?"}
  S2 -->|否| S4["S4+S5 合并生成 script"]
  S2 -->|是| S2p["S2 P0：LLM SQL + enhance + validateSql<br/>P1：DSL → Compiler → EXPLAIN → preview"]
  S2p --> S3["S3 数据服务 JSON（先草稿）"]
  S3 --> S4
  S4 --> S6["S6 HTML 模板 + 组件替换"]
  S6 --> S7["S7 快照 + CAS 写页 + accept 草稿"]
  S2p -.->|按 service 失败| RetryS2["仅重试失败服务 ≤ max-retry"]
  S6 -.->|Vite 失败| RetryVue["回喂错误重写失败段"]
```

> **「一键」口径**（与 `doc/static_to_dynamic_binding_api_plan.md` 一致）：用户点一次发起转换 → 系统扫出建议 → **人工确认映射/选源** → 之后 S2–S7 自动跑完（无需复制粘贴）。**不是**跳过确认的静默全自动。接口与 DTO 细节以 binding 契约文档为准。

---

## 4. 七步自动化设计

### 4.0 流水线上下文 DTO（`StaticToDynamicContext`）

各步骤之间通过统一的上下文 DTO 传递产物，避免字段名拼写不一致与 NPE。

```java
// huidiandian-expand/huidiandian-ai/.../lowcode/StaticToDynamicContext.java
public class StaticToDynamicContext {
    String sessionId;
    String pipelineType; // "convert"
    /** 原始静态 vueSource */
    String vueSource;
    /** 转换前快照，供对照；落库快照走 SysLcPageVersion */
    String vueSnapshot;
    /** S1 读页时的乐观锁版本，随 bindingPlan 下发，S7 CAS 使用 */
    Integer expectedVersion;
    /** S1 建议；人工确认前不得当作最终决策 */
    BindingPlan bindingPlan;
    /** ② confirmMapping(mode=convert) 确认结果；未确认不得进 S2+ */
    List<ConvertFieldMapping> confirmedFieldMappings;
    List<DataSourceDecision> confirmedDecisions;
    List<AdditionalBindableNode> additionalNodes;
    /** S1/S3 产物：区块映射 + 组件替换清单 */
    MappingJson mappingJson;
    List<FormFieldComponentOverride> formFieldOverrides;
    /** S2 产物：已通过校验的 SQL 文本（P0）或编译结果；P1 另有 sqlDslList */
    Map<String, String> passedSqlByCode;
    List<SqlDsl> sqlDslList;
    /** S3：待 accept 的服务草稿（禁止先写正式表） */
    List<SysLcDataService> serviceDrafts;
    String scriptSetup;
    String template;
    List<String> warnings;
    List<DegradedNode> degradedNodes;
    Long templateId;
    Long modelId;
}
```

> 每个 StepService 只读 / 写自己关心的字段，禁止跨步骤直接互相调用。

---

### 4.1 S1 — 分析页面映射（对应向导第 1 步）

| 项 | 内容 |
|----|------|
| 输入 | 已有 `vueSource`、附录 B（`sys_lc_model_table` / `sys_lc_model_column`）、页面类型 / 终端 |
| 提示词 | `320000000000000001` |
| 产出 | `<analysis>` + 建议的 `<mapping_json>`（区块类型、数据策略、组件替换清单、涉及表清单） |
| 数据策略枚举 | `builtin_list` / `builtin_crud` / `custom_sql` |
| 区块类型 | `list` / `form` / `stats` / `chart` / `native` |
| 门禁 | 见下方「部分降级」策略；**单表强制 builtin，多表才允许 custom_sql** |

#### S1 取数路由（单表 / 多表）

`mapping_json` 每个区块必须带 `tables: string[]`（附录 B 物理表名）：

```
业务表计数（见下方系统表规则）<= 1
  → 强制 dataStrategy = builtin_list | builtin_crud
  → 禁止进入 S2 编写数据服务 SQL

业务表计数 >= 2（JOIN / 跨表子查询 / 多表 UNION）
  → 允许 dataStrategy = custom_sql
  → 才进入 S2 生成数据服务 SQL
```

**系统表不计「多表」门槛（默认可配置）**：`sys_dept` / `sys_user` / `sys_category_tree` 等平台表仅作名称回填 JOIN 时，**不计入**业务表数量。例：`lc_order` + `LEFT JOIN sys_dept` → 仍视为单表，走 builtin。

**单表统计边界（避免一刀切踩坑）**：

| 场景 | 做法 |
|------|------|
| 演示页 / 数据量小的 count、分组 | 内置 list 拉数 + 前端聚合，或平台已有单表统计能力 |
| 大数据量单表聚合（万级行以上 count/sum） | **仍禁止自定义 SQL**；优先用内置 list 的服务端分页/条件查询展示明细，角标类需求可产品侧后续扩展「单表聚合 API」；P0 不做单表 SQL 例外开关 |
| 必须跨表才出的指标 | 才走 `custom_sql` |

S1 门禁程序校验：若 LLM 对单表区块输出了 `custom_sql`，**自动改写为 builtin_*** 并写入 `warnings`，不进入 S2。

#### S1 门禁：部分降级而非硬中断

```
全量解析失败 → SSE error 中断（原有行为，仅用于完全无法识别的情况）

某区块解析失败 / 需多表 SQL 却无可用表
  → 默认标记为 skip（不生成该区块数据服务）
  → 仅当配置 allowNative=true 时才降级为 native（自由 SQL 逃生舱）
  → 写入 context.warnings，继续推进其余区块
  → 最终 success 事件附带 partialWarnings，UI 高亮展示哪些区块未完全转换
```

这样演示时单个区块失败不会整页中断，其余区块仍可正常转换。

### 4.2 S2 — 编写业务 SQL（痛点核心，对应第 2 步）

**前置过滤**：仅处理 S1 判定为 `custom_sql` 且 **业务表计数 ≥ 2** 的区块。单表区块在此步骤 **零 SQL 产出**。

**禁止**：LLM 直接产出可落库的自由 SQL 作为主路径（P0 过渡期允许多表自由 SQL，但仍须 `validateSql`；P1 主路径改为 DSL）。

拆成三子步（**P1 完整形态**；P0 见下方路径对照表）：

| 子步 | 执行者 | 产出 |
|------|--------|------|
| S2a | LLM | 查询意图 DSL（JSON）（P0：直接产出 SQL 文本） |
| S2b | 纯代码 `StatsQueryCompiler` | 合法 SQL + `:param` 占位符（P0：跳过） |
| S2c | `LowcodeSqlHelper.validateSql` + 可选 preview | EXPLAIN + 白名单（内含 autoFix）；P1 可选真查行数 |

#### DSL 最小契约（覆盖多表 stats/chart）

```json
{
  "services": [
    {
      "code": "api_stats_xxx",
      "name": "跨表统计xxx",
      "tables": ["主表", "关联表"],
      "joins": [
        { "type": "left", "from": "主表", "to": "关联表", "on": ["主表.fk_id", "关联表.id"] }
      ],
      "metrics": [{ "agg": "count", "field": "*", "as": "total" }],
      "dimensions": [{ "table": "主表", "field": "zt", "as": "status" }],
      "filters": [
        { "table": "主表", "field": "del_flag", "op": "eq", "value": "0" },
        { "table": "主表", "field": "create_time", "op": "between", "param": "dateRange" }
      ],
      "orderBy": [{ "field": "total", "dir": "desc" }],
      "limit": 10
    }
  ]
}
```

> 单表 DSL（仅 `table` 无 `joins`）在编译器入口直接拒绝，提示应改用内置 API。

#### 硬规则

- **单表禁止自定义 SQL**；S2 入口再次校验 **业务表计数 ≥ 2**（系统表不计），否则丢弃该服务并 warning。
- `table` / `field` / `joins.on` 列必须 ∈ 模型白名单；非法字段编译期拒绝或丢弃，并回退 S2a（**按失败 service 粒度重试**，非整批重跑）。
- `agg` ∈ `{count,sum,avg,max,min}`；`op` ∈ `{eq,ne,gt,gte,lt,lte,like,in,between,is_null}`。
- 列表 / 表单 / 单表统计：**不进 S2**，强制走 `/lowCode/data/{table}/list` 与 CRUD。
- 仅多表 `api_stats_*` / `api_chart_*` 走 DSL；确有必要的 `api_native_*` 作逃生舱（自由 SQL + 同一套 `validateSql` + 重试；演示默认 `allowNative=false`）。
- 失败只回退 S2a，最多 `huidiandian.agent.llm.max-retry`（默认 5）。
- 通过后可另生成与向导兼容的 `<sql_block>` 文本，便于人工回看与 S3 规则解析。
- **显示文本必须关联系统表取名称**（见下方专节），禁止把部门/分类/用户的 ID 直接当展示文案输出。

#### 显示文本关联规范（编写数据服务 SQL 注意事项 · P0 强制）

页面上部门、分类、人员等字段，业务表里往往只存 **外键 ID**；展示需要的是 **文本名称**。写自定义 SQL 时必须按列真实语义处理，不能一律 `SELECT t.xxx_id`。

| 列语义（对照附录 B / 模型字段配置） | 正确做法 | 错误做法 |
|--------------------------------------|----------|----------|
| 外键指向部门（如 `dept_id`、`ssbm_id`） | `LEFT JOIN sys_dept d ON d.dept_id = t.dept_id`，`SELECT d.dept_name AS xxx` | `SELECT t.dept_id` 当部门名；或臆造 `t.dept_name` |
| 外键指向分类树（如 `category_id`、类型/区划类 `_id`） | `LEFT JOIN sys_category_tree c ON c.id = t.category_id`（以模型实际关联键为准），`SELECT c.name`（或平台约定名称列）`AS xxx` | 直接输出分类 ID；臆造业务表上的分类名称列 |
| 外键指向用户（如 `user_id`、`fzr_id`） | `LEFT JOIN sys_user u ON u.user_id = t.user_id`，`SELECT u.nick_name AS xxx` | `SELECT t.user_id` 当姓名；臆造 `t.nick_name` |
| 业务表**物理列已存文本**（如部分子表 `fzbmmc`/`fzr` 直接存名称） | `SELECT t.fzbmmc`，**禁止**再 JOIN `sys_dept`/`sys_user` 做名称转换 | 对已是文本的列再 JOIN，导致关联条件用错列 |

**与「单表 / 多表」路由的关系**：

- 仅因「要把 dept_id 显示成部门名」→ **不构成**多表 `custom_sql` 理由；单表列表/表单继续走内置 API + 前端 `RelatedField` / 关联组件回填名称。
- 已因 **≥2 张业务表** 进入 S2 写数据服务 SQL 时 → 凡展示用的部门/分类/用户字段，**必须在 SQL 内 JOIN 系统表取文本**（或确认物理列本身已是文本），保证接口返回可直接绑定到页面文案。
- 系统表 JOIN **仍不计**业务表数量门槛；允许出现在白名单裁剪注入块中。

**提示词强制句（P0 写入 S2 system / enhance）**：

```
展示字段若为部门/分类/用户外键：必须 LEFT JOIN sys_dept / sys_category_tree / sys_user 取名称列，
禁止 SELECT 裸 ID 作为展示别名；禁止在业务表上臆造 dept_name、category_name、nick_name。
若附录 B 显示该列本身为 varchar 文本名称（非 _id 外键），则直接 SELECT t.列名，禁止多余 JOIN。
```

**DSL（P1）扩展提示**：`dimensions` / 投影字段可标注 `displayFrom: "sys_dept.dept_name"`，由 `StatsQueryCompiler` 自动生成 JOIN，避免 LLM 漏关联。

#### 提高数据服务 SQL 准确率（专节）

措施分三层。**P0 只做「必做」子集**，避免第一期范围膨胀；加分项与 P1/P2 见各条标注。

| 编号 | 措施 | 阶段 | P0 优先级 |
|------|------|------|-----------|
| L1-A | 单表禁 SQL / 仅多表进 S2 | P0 | **必做** |
| L1-B | 按服务裁剪表列注入（含系统表展示列） | P0 | **必做** |
| L1-C | 挂载 `enhanceSqlPrompt*` | P0 | **必做** |
| L1-E | 部门/分类/用户展示文本 JOIN 规范 | P0 | **必做**（写入 S2 提示词硬约束） |
| L2-A | 按 service 独立校验重试 | P0 | **必做** |
| L2-C | 走 `validateSql`（内含 autoFix） | P0 | **必做** |
| L2-B | 结构化错误回传 | P0.5 | 加分（可与 L2-A 同迭代） |
| L1-D | few-shot 反例（含分类树/误 JOIN） | P1 | — |
| L2-D | `preview_query` | P1 | — |
| DSL | `StatsQueryCompiler` | P1 | — |
| L3 | 生成日志 + 正负样本反哺 | P2 | — |

---

##### 层 1：生成前 — 降低 LLM 首次出错率

**L1-A 单表强制内置 API，禁止写 SQL（P0 必做）**

准确率提升最大的单项措施。S1 保证业务表 ≤1 的区块跳过 S2。预期可将自定义 SQL 生成量压掉大部分（经验估计 60–80%，以实测为准），剩余才是真正跨表 SQL。

**L1-B 按实际涉及表精确裁剪列注入（P0 必做）**

现状：提示词常笼统写「对照附录 B」，附录含整模型列，LLM 易臆造无关列。

措施：S2 调 LLM 前，按该服务 `tables[]` 只加载 2–3 张相关表，用 `LowcodeModelTableRegistry.loadTableColumnsByName` 拼接：

```
【本服务可用表结构（仅此可用，禁止引用其他列）】
主表 lc_xxx（别名 t）：id, name, zt, dept_id, category_id, fzr_id, create_time, del_flag
子表 lc_xxx_item：id, xxx_id, item_name, amount, create_time
系统表（可 JOIN 取展示文本，不计多表门槛）：
  sys_dept(dept_id, dept_name)
  sys_user(user_id, nick_name, user_name)
  sys_category_tree({实际关联键}, {实际名称列}, parent_id)   ← 列名由代码动态加载，见下方说明
【展示规则】dept_id/category_id/user_id 类外键禁止裸出 ID；须 JOIN 上表取名称列。
若列本身已是名称文本（非外键），直接 SELECT t.列，禁止多余 JOIN。
```

> ⚠️ **`sys_category_tree` 列名必须动态加载**：`sys_dept`/`sys_user` 列相对稳定可硬编码，但 `sys_category_tree` 的实际主键列名和名称列因环境/版本不同可能有差异（如 `id`/`category_id`、`name`/`category_name`）。
> 实现时应与业务表一样走 `LowcodeModelTableRegistry.loadTableColumnsByName("sys_category_tree")` 动态拉取，不得在提示词里写死列名。若该表未在注册表中，回退到平台约定的默认列名（`id`, `name`）并在 warning 中注明。

**L1-C 挂载已有 prompt 增强方法（P0 必做，薄封装）**

`LowcodePageFieldHelper` 已有下列方法，**代码存在但 `LowcodeWriteSqlStepService`（一键编写 W2）当前未调用**（已用 Grep 核对）。静态转动态 S2 **必须挂载**；一键编写 W2 建议同期补挂，避免两套能力分裂。

| 方法 | 作用 |
|------|------|
| `enhanceSqlPromptForPhysicalTables` | 注入物理表-列清单 |
| `enhanceSqlPromptForSubTableBlocks` | 子表区块外键过滤约束 |
| `enhanceSqlPromptForListProps` | 前端 prop 字段勿重复查 |
| `enhanceSqlPromptForPortalWorkbench` | 工作门户角标子查询防臆造 |

S2：在组装 userPrompt 后依次调用上述方法（按页面类型可短路门户专用项）。

**L1-E 部门 / 分类树 / 用户展示文本 JOIN（P0 必做）**

写入 S2 system 与裁剪列注入块（见「显示文本关联规范」）。验收抽检：多表数据服务返回的展示字段不得为大段纯数字 ID（部门/分类/用户类）；外键列须能对应到 `sys_dept.dept_name` / `sys_category_tree` 名称列 / `sys_user.nick_name` 之一，或确认业务表物理列已是文本。

**L1-D few-shot 反例注入（P1）**

针对高频错误在 system 写反例（来源：`LowcodeSqlHelper` 规则 + 后期 `ai_sql_gen_log`）：

```
❌ 臆造列：t.dept_name（主表仅存 dept_id，名称在 sys_dept.dept_name）
   → 正确：LEFT JOIN sys_dept d ON d.dept_id = t.dept_id，SELECT d.dept_name

❌ 分类裸 ID：SELECT t.category_id AS categoryName
   → 正确：LEFT JOIN sys_category_tree c ON c.id = t.category_id，SELECT c.name AS categoryName

❌ 时间函数独立表达式：AND DATE_ADD(CURDATE(), INTERVAL 3 DAY)
   → 正确：AND t.deadline_date <= DATE_ADD(CURDATE(), INTERVAL 3 DAY)

❌ 单表强行写 SQL：SELECT COUNT(1) FROM lc_order t WHERE t.del_flag='0'
   → 正确：单表统计走内置 API，不进 S2

❌ #{} 占位符：WHERE t.status = #{status}
   → 正确：WHERE ( :status IS NULL OR :status = '' OR t.status = :status )

❌ 文本列误 JOIN：t.fzbmmc 已是部门名称物理列，却 JOIN sys_dept ON dept_id = t.fzbmmc
   → 正确：直接 SELECT t.fzbmmc
```

---

##### 层 2：生成后验证 — 提升修复命中率

**L2-A 按 service 粒度独立校验 + 独立重试（P0 必做）**

现状（`LowcodeWriteSqlStepService`）：任一条 SQL 失败 → 打断 → 全批错误回喂 → 全量重跑，易改坏已通过的 SQL。

```java
// 伪代码：按 service 隔离
Map<String, String> passedSqls = new LinkedHashMap<>();
Map<String, String> failedSqls = new LinkedHashMap<>();

for (String serviceCode : allServices.keySet()) {
    String sql = allServices.get(serviceCode);
    String result = sqlHelper.validateSql(sql, source); // 内含 autoFix + EXPLAIN
    if (SQL_VALIDATE_SUCCESS.equals(result)) {
        passedSqls.put(serviceCode, sql);
    } else {
        failedSqls.put(serviceCode, buildRetryHint(serviceCode, sql, result));
    }
}
// 重试 prompt 仅含 failedSqls；passedSqls 直接复用
```

**L2-B 结构化错误回传（P0.5 加分）**

P0 可先沿用 `validateSql` 返回的自然语言错误（已含可用列提示）。P0.5 再按 service 分块结构化，提高修中率：

```
【SQL 校验失败 - api_stats_order_type（第 2/3 条）】
错误类型：物理列不存在
未知列：order_type_name（该列不在 lc_order 中）
表 lc_order 可用列：order_type, order_status, create_time, dept_id, del_flag, ...
修正方向：
  - SELECT 展示列 → '' AS order_type_name 或删除
  - WHERE 过滤列 → 删除该条件
  - 需名称 → JOIN 关联表取 name 列
```

**L2-C 使用 `validateSql`，勿重复造 autoFix 管线（P0 必做）**

`LowcodeSqlHelper.validateSql` **内部已调用** `autoFixSql`（可选参数模板、未知列处理、多余 JOIN 消除、FROM 前空格等），再执行 EXPLAIN。

- S2 **统一走 `validateSql(sql, source)`**，不要再包一层「先 autoFix 再手写 EXPLAIN」，避免双路径行为不一致。
- 仅当绕开 `validateSql` 自建 dry-run 时，才须显式 `autoFixSql`。
- LLM 重试次数只统计「`validateSql` 仍失败」的轮次。

**L2-D `preview_query` 可选有数检验（P1）**

EXPLAIN 只保证语法；演示空结果仍尴尬。

```java
// validateSql 通过后可选：
String countSql = "SELECT COUNT(1) FROM (" + sql + ") tmp_preview";
Long count = jdbcTemplate.queryForObject(prepareExplainSql(countSql), Long.class);
if (count != null && count == 0) {
    // 写入 context.warnings；demo 模式可尝试放宽可选参数后重查
}
```

---

##### 层 3：历史数据学习（P2）

**L3-A 建立 SQL 生成日志表（含成功与失败）**

勿用「error_log」存成功样本。统一表名：

```sql
CREATE TABLE ai_sql_gen_log (
    id           bigint         NOT NULL COMMENT '雪花ID',
    template_id  bigint         COMMENT '页面模板ID',
    service_code varchar(64)    COMMENT '数据服务 code',
    table_name   varchar(64)    COMMENT '主业务表名',
    error_type   varchar(32)    COMMENT 'column_not_exist/table_not_exist/syntax/timeout/none',
    sql_text     text           COMMENT '当次 SQL（失败为失败稿，成功为定稿）',
    error_msg    text           COMMENT 'validateSql 错误信息，成功可空',
    fixed_sql    text           COMMENT 'autoFix 后的 SQL（如有）',
    retry_count  int            COMMENT '重试次数',
    final_pass   tinyint        NOT NULL COMMENT '1通过 0放弃',
    create_time  datetime       NOT NULL,
    PRIMARY KEY (id),
    KEY idx_table_pass (table_name, final_pass, create_time)
) ENGINE=InnoDB COMMENT='AI数据服务SQL生成日志（成功+失败）';
```

用途：
- `final_pass=0` 高频 `error_type` → 反哺 L1-D 反例  
- 臆造率高的 `table_name` → 针对性警示注入  
- 放弃记录 → 演示降级预案  

**L3-B 同表成功案例动态 few-shot**

从 `ai_sql_gen_log` 取 `final_pass=1`、同主表最近 1–2 条定稿 SQL 注入 system 作正样本（注意脱敏与长度上限）。

---

##### SQL 准确率验收口径

| 指标 | P0 目标 | P1 目标 |
|------|---------|---------|
| EXPLAIN 一次通过率 | ≥ 70% | ≥ 90% |
| EXPLAIN 重试后通过率 | ≥ 95% | ≥ 99% |
| 单表区块出现自定义 SQL | **0 条** | **0 条** |
| 多表 SQL 平均重试次数 | ≤ 2 次 | ≤ 1 次 |
| `preview_query` 有数率（演示库） | — | ≥ 80% |

#### 多区块批量策略

```
builtin_* / 单表区块              → 跳过 S2
custom_sql 多表区块               → 一次 LLM（P0 出 SQL 文本 / P1 出 DSL）
  token 预估超限（> 3000）        → 每批 ≤ 3 个服务，分批后合并
  校验与重试                      → 按单个 service 独立 validateSql / 重试 / 降级
```

#### P0 / P1 路径对照

| | P0（先跑通） | P1（根治） |
|--|-------------|-----------|
| S2 输入过滤 | 仅多表 `custom_sql` | 同左 |
| LLM 产出 | 自由 SQL 文本（`<sql_block>`） | DSL JSON |
| 编译 | 无（仅 autoFix via validateSql） | `StatsQueryCompiler` |
| 校验 | `validateSql` + 按 service 重试 | 同左 + `preview_query` |
| prompt | L1-B 裁剪列 + **L1-E JOIN 规范** + L1-C enhance* | + L1-D few-shot |

### 4.3 S3 — 生成 JSON 配置（对应第 3 步）

| 项 | 内容 |
|----|------|
| 主路径 | `LowcodeDataServiceHelper.buildDataServicesFromSqlDesign` 规则解析 |
| 降级 | 提示词 `114` 或 `PROMPT_ID_DATA_SERVICE_JSON`（`320…014`） |
| 校验 | **改用** `LowcodeSqlHelper.validateSql`（EXPLAIN + 智能占位符）；废弃「参数全 null 真执行」 |
| 落库前对象 | `List<SysLcDataService>`，`type = "2"` |

同步改造：`POST /lowcode/dataService/validate` 内部改为 EXPLAIN dry-run（或委托 `LowcodeSqlHelper`），避免手动向导继续被假报错误伤。

### 4.4 S4 / S5 / S6 — Vue 三段生成（对应第 4–6 步）

服务端串行调用 LLM，自动注入前序产物（映射、SQL/服务 JSON、脚本），**不再人肉粘贴**。

| 步骤 | 提示词 ID | 产出 |
|------|-----------|------|
| S4 | `320000000000000003` | Vue 基础 `<script setup>` |
| S5 | `318622790901174272` | 补全高级脚本（请求、分页、联动等） |
| S6 | `154` | 重写 `<template>`（含自定义组件替换） |

#### P0 建议：合并 S4 + S5 为单次 LLM 调用

S4 与 S5 高度耦合（S5 必须以 S4 为基础补全），拆成两次串行 LLM 调用会导致等待时间翻倍。  
P0 阶段建议将两段提示词合并为一次调用（system 注入合并指令），产出完整 `<script setup>`，写入 `context.scriptSetup`。  
P2 如需精细化（如单独校验基础/高级分层）再拆分回两步。

#### 生成约束（写入 system / 提示词）

- **单表**列表 / 表单 / 单表统计 → 内置 `/lowCode/data/{table}/list|get` 与 CRUD；**禁止** `request` 调数据服务。
- **多表** stats / chart → `request` 调用 `/api/lc/data-service/{code}`。
- 按 S1 组件替换清单改写标签与 props。
- 删除静态 mock 业务数据，改为接口赋值。
- 若脚本中出现单表却调用 `data-service`，静态校验阶段拦截并回喂重写。

#### 门禁

- S4+S5 后：静态规则校验（setup 结构、禁止明显非法 import 等）。
- S6 组装 `template + script + style` 后：`LowcodeBuildServiceClient.validateVueSource`（Vite dry-run）。
- 失败：错误信息 + 失败片段回喂，优先重写 S6，其次重写 S4+S5。

### 4.5 S7 — SQL 确认与集成（对应第 7 步）

> 映射确认已在 S1 后闸门完成（见 binding 契约文档）。此处「确认」指集成提交，不是再开一轮字段映射 UI。

提交顺序（**强制**，对齐一键编写 draft/accept，细节以 binding 契约为准）：

1. **快照旧源码**：`context.vueSnapshot` + 写入现有 `SysLcPageVersion`（**不**新建 `sys_lc_page_source_history`）。
2. `reconcileServicesFromScript` 补全脚本引用但未进草稿的服务。
3. `LowcodeAgentDataServiceStep.saveDrafts` —— **只写草稿表**。
4. CAS 写回 `SysLcPageSource`（`vue_source` + `binding_json` + `version=version+1 WHERE version=expectedVersion`）。
5. CAS 成功后再 **accept** 草稿到正式 `sys_lc_data_service`；失败发 `COMMIT_FAILED`。
6. SSE `success`（含 `warnings` / `degradedNodes` / `pageVersion`）。

#### S7 幂等策略

```
草稿：同 session + page + batch + code 幂等（复用现网 draft 约束）
正式表：仅 accept 成功后按 serviceCode 生效
页面：按 nodePath 合并 binding_json；vue_source 整体替换 + 整数 version CAS
```

无多表自定义 SQL 时：跳过 S2/S3，确认后只跑 S4–S6（组件替换 + 内置 API 接线）再进 S7。

---

## 5. 后端设计

### 5.1 新增入口

```
POST /ai/agent/staticToDynamicConvert
Accept: text/event-stream
Body: { templateId, modelId, pageCategory }
```

- 复用：SSE 超时、限流、`LowcodeAgentAdmissionService`、`LowcodeAgentSessionManager`、取消接口 `/ai/agent/cancel`。
- **不**改写现有 `/ai/agent/staticToDynamic`（一键编写）语义。

### 5.2 核心类（建议）

| 类 | 职责 |
|----|------|
| `StaticToDynamicPipeline` | 编排 S1–S7，进度 SSE，取消检查 |
| `StaticToDynamicPlanStepService` | S1 映射分析 |
| `StaticToDynamicSqlStepService` | S2（P0：SQL+校验；P1：DSL） |
| `StatsQueryCompiler` | S2b DSL → SQL（P1） |
| 复用 `LowcodeAgentDataServiceStep` | S3 / S7 解析与落库 |
| `StaticToDynamicVueStepService` | S4–S6 串行生成 + Vite 校验 |
| 复用 `LowcodeSqlHelper` | EXPLAIN / autoFix / 白名单 |
| 复用 `LowcodeBuildServiceClient` | Vue dry-run |

### 5.3 SSE 事件约定（与现有 Agent 对话框对齐）

完整字段与错误码见 `doc/static_to_dynamic_binding_api_plan.md`。摘要：

| type | 含义 |
|------|------|
| `session` | 下发 `sessionId` |
| `progress` / `info` | 步骤进度（`step` / `total` / `estimatedRemainSecs`） |
| `bindingPlan` | S1 建议完成，**强制等待** `confirmMapping(mode=convert)` |
| `mappingConfirmed` | 确认受理（含服务端分配的 `serviceCode`） |
| `warning` | 可降级项（如某区块 SQL 失败改占位） |
| `error` | 不可恢复失败 |
| `dataServiceSaved` | 正式数据服务已 accept |
| `success` | 全部完成（可含 `degradedNodes`） |

### 5.4 耗时预算与用户预期管理

7 步多次 LLM 调用，单次转换预计耗时 **30–90 秒**（取决于页面复杂度与模型响应速度）。

| 措施 | 说明 |
|------|------|
| SSE `progress` 附带 `step` / `total` / `estimatedRemainSecs` | 前端展示「第 N / 7 步，预计还需 XX 秒」 |
| 超过 120 s | 提示「后台继续运行，完成后通知」，用户可关闭对话框 |
| 可跳过步骤（无多表 custom_sql） | S2/S3 跳过时在进度条上明确标注「已跳过」，避免用户误以为卡顿 |
| 前端防重提交 | 调用期间禁用「一键转换」按钮，避免并发转换同一页面 |

---

## 6. 前端设计

静态转动态对话框增加双模式：

1. **一键转换（默认）**  
   - 复用现有 Agent 进度对话框（`agentLogs` / 百分比 / 暂停）。  
   - 步骤条与 `wizardSteps` 七步同源展示。  
   - 调用新接口 `staticToDynamicConvert`。  
   - **P0 必含最小映射确认 UI**（收到 `bindingPlan` 后提交 `confirmMapping`）；完整对照面板可在 P1 增强。

2. **逐步手动（现有）**  
   - 保留复制粘贴。  
   - 第 2 步增加「AI 生成并校验 SQL」按钮，可单独调用 S2 能力。

按钮文案区分：

- 「一键编写」→ 现有从零生成链路  
- 「静态转动态」→ 本方案一键转换 / 手动向导  

---

## 7. 失败与演示兜底

| 场景 | 策略 |
|------|------|
| S2 重试耗尽 | `strict`：该服务记入 warnings，可中断或继续（可配）；`demo`：占位 + 明确「生成失败」文案，继续后续步骤 |
| S6 Vite 失败 | 保留 `vueSnapshot`，支持一键回滚 |
| 运行时 SQL 报错 | 组件 catch → 「暂无数据」，禁止整页白屏 |
| 无多表 custom_sql | 跳过 S2/S3 |
| 占位服务 | 禁止静默 `WHERE 1=0` 无说明 |

---

## 8. 分阶段落地

| 阶段 | 内容 | 验收标准 |
|------|------|----------|
| **P0** | 流水线骨架 + SSE + 前端双模式 + **S1 后强制映射确认**；DDL（`version`/`binding_json`）；S1 单表/多表路由；S4+S5 合并；S2 **必做**：仅多表 + L1-B + L1-E + L1-C + L2-A + `validateSql`；S7：**草稿 → CAS 写页 → accept** + `SysLcPageVersion` 快照；耗时预估 | 确认前不改页；无需粘贴跑通；**单表 0 自定义 SQL**；多表 EXPLAIN ≥95%；展示字段不裸 ID；重复转换不重复正式服务 |
| **P0.5** | L2-B 结构化错误回传（可与 P0 同迭代） | 失败服务修中率上升、平均重试次数下降 |
| **P1** | 多表 DSL + `StatsQueryCompiler`；`preview_query`；L1-D few-shot；`allowNative` 默认关；中间产物回放 + S6 可编辑重入 S7 | 臆造列基本消失；演示库有数率 ≥80%；可单步微调 |
| **P2** | `ai_sql_gen_log` 反哺；运行时降级；strict/demo；Diff；历史版本 UI | 演示基本不中断；可回滚任意版本 |

---

## 9. 成功标准（可验收）

1. 用户点击「静态转动态 · 一键转换」→ 确认映射/选源 → 系统自动跑完后续步骤，无需在外部 AI 与向导间复制粘贴。  
2. **单表区块一律走内置 API，落库结果中不得出现单表自定义 SQL**；仅多表关联/跨表聚合才生成数据服务 SQL。  
3. 落库前每条自定义 SQL 均经 `validateSql`（EXPLAIN + 白名单）；按 service 粒度失败可重试；**部门/分类/用户类展示字段须 JOIN 系统表取名称（或确认已是文本列）**，禁止裸 ID 展示。  
4. 转换后页面可打开；stats/chart 无数据或 SQL 失败时组件降级，不白屏。  
5. 手动 7 步向导仍可用，作为调试与兜底。  
6. 「一键编写」与「静态转动态」两条链路互不影响。

---

## 10. 风险与取舍

| 风险 | 说明 | 应对 |
|------|------|------|
| 提示词为库表维护 | 向导提示词在 `ai_prompt` | 文档标注 ID；必要时补 `doc/sql` 种子脚本 |
| 单表被误判为多表 | 把部门/用户展示当第二业务表 | **默认**：系统表 JOIN 不计多表门槛（§4.1） |
| 大数据量单表聚合 | 前端 count 性能差 | §4.1 边界表：P0 仍禁单表 SQL；后续可产品化单表聚合 API |
| DSL 覆盖不足 | 复杂 SQL 表达不了 | `api_native_*` 默认关，显式 `allowNative` |
| 耗时与成本 | 多次 LLM | 无多表则跳过 S2/S3；P0 合并 S4+S5；进度条预期管理 |
| enhance* 两套链路分裂 | 只挂静态转动态、编写 W2 仍裸奔 | P0 建议同期补挂 `LowcodeWriteSqlStepService` |
| 与一键编写入口混淆 | 前端按钮打错 API | 拆分 API 与文案（强制） |

---

## 11. 推荐实施顺序（下一步）

**P0 冲刺（建议顺序）**

1. DDL：`sys_lc_page_source.version` + `binding_json`；会话扩展 `pipelineType` / PENDING_CONFIRM 断连策略。  
2. `StaticToDynamicPipeline` + `POST /ai/agent/staticToDynamicConvert` + SSE（含 `session`/`bindingPlan`）。  
3. `BindableNodeScanService` + S1 建议；**强制 `confirmMapping(mode=convert)`** + 最小确认 UI。  
4. S1 门禁：业务表计数 + 单表强制 builtin。  
5. S2：仅多表；L1-B / L1-E / L1-C / `validateSql` / L2-A。  
6. S4+S5 合并 + S6 Vite；S7：**草稿 → CAS 写页 → accept** + `SysLcPageVersion` 快照。  
7. 前端：一键转换走新接口；与「一键编写」按钮文案/API 拆分；手动向导保留。

**随后**

8. P0.5：L2-B 结构化错误。  
9. P1：确认面板增强、session 恢复 UX、DSL + Compiler + preview + few-shot。  
10. P2：`ai_sql_gen_log` 与反哺、Diff/回滚 UI。

---

## 12. 文档关系

- 一键编写质量方案：`doc/ai_oneclick_write_quality_plan.md`  
- 一键编写提示词：`doc/agent/write/`  
- **接口契约 / 强制闸门 / 会话与落库顺序**：`doc/static_to_dynamic_binding_api_plan.md`（与本文冲突时以该文档为准）  
- **本文档**：静态转动态 7 步向导的 AI 转换实现细节（SQL/Vue/准确率）

### 不做清单（防范围膨胀）

- 不改写 / 合并「一键编写」`LowcodeWritePipeline` 主流程（仅可复用 Helper；enhance* 允许薄补挂）。  
- P0 不做 Diff UI、不做全自主 Agent Loop 主控、不做 DSL、不做 `preview_query`、不做 `ai_sql_gen_log`。  
- P0 不对单表开放自定义 SQL 例外开关（演示也不开）。  
- 默认不启用 `api_native_*`，除非显式 `allowNative=true`。  
- P0 不强制 L2-B 结构化错误（可进 P0.5）。
