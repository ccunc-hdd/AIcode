# 借鉴 Appsmith / ToolJet：低代码能力增强方案

> 版本: v1.0  
> 日期: 2026-07-24  
> 状态: 草案  
> 关联文档: `application_suite_design_final.md`、`static_to_dynamic_oneclick_plan.md`、`page_optimize_ide_upgrade_plan.md`

---

## 一、背景与结论

### 1.1 对标对象

| 项目 | 定位 | 核心抽象 |
|------|------|----------|
| [Appsmith](https://github.com/appsmithorg/appsmith) | 内部工具 / 管理后台 / Dashboard | Datasource → Query → Widget 绑定 + JS 表达式 |
| [ToolJet](https://github.com/ToolJet/ToolJet) | 内部工具 + Workflow + AI Agent | Query Panel + 插件连接器 + 多人协作 |

### 1.2 与慧点点的本质差异

| 维度 | Appsmith / ToolJet | 慧点点 (base-ry) |
|------|-------------------|------------------|
| 核心抽象 | Query + Widget 画布 | Model + DataService + Vue SFC / 元数据 |
| 页面产物 | Widget JSON 运行时渲染 | 动态页元数据 / Vue 源码包 |
| 数据边界 | 任意 DB/API，运行时代理 | 物理 Schema 隔离 + MyBatis XML 固化 |
| 分发模型 | 应用部署 / GitSync | 混合套件市场（上架 → 审核 → 安装） |
| 工作流 | 自建 Workflow / Agent | Warm-Flow + 审批模型 |

**结论**：不照搬画布式低代码，不 fork 其代码（ToolJet 为 AGPL）。只借鉴「Query 编排、表达式绑定、连接器契约、环境隔离、细粒度动作权限」五类产品能力，嫁接到现有模型 / 数据服务 / 套件体系上。

### 1.3 本方案要解决的问题

当前短板（相对对标产品）：

1. **DataService 是「单次 HTTP 调用」**，缺少页面内触发链、依赖图、参数绑定声明。
2. **页面状态与组件属性缺少统一表达式层**，显隐/禁用/入参多靠手写 Vue。
3. **外部系统集成偏散**（sync 模块存在，但无统一「连接器」契约）。
4. **套件有版本，缺「试装环境」产品化路径**。
5. **权限偏菜单 / 模型数据范围**，未下沉到按钮动作 / 单条 Query。

---

## 二、目标与非目标

### 2.1 目标

1. 将 DataService 升级为可编排的 **LcQuery**（兼容现有 `sys_lc_data_service`）。
2. 引入页面级 **轻量表达式引擎**（非完整 JS 沙箱）。
3. 定义 **外部连接器（Connector）** 插件契约，补齐 HTTP/SaaS 集成。
4. 套件生命周期对齐 **试装环境 / 版本回滚** 体验。
5. 权限下沉到 **页面动作 + Query 调用**。

### 2.2 非目标（明确不做）

- 不做全页拖拽 Widget 画布替代 Vue SFC。
- 不开放运行时任意改表名 / 改固化 MyBatis XML。
- 不以「连接器数量」为 KPI；业务库仍走模型 + DataService。
- 不引入 ToolJet Database 式「内置业务库」作为主路径（沙箱原型可另议）。
- 不直接拷贝 Appsmith / ToolJet 源码。

### 2.3 成功标准

| 阶段 | 可验证标准 |
|------|-----------|
| P0 | 动态页内可声明 Query 触发链；筛选项变更可自动重跑依赖 Query；表达式控制字段显隐 |
| P1 | 套件支持试装 Schema；HTTP Connector 可配置并被 Query 调用 |
| P2 | 按钮 / Query 级权限生效；页面动作编排可配置（无需改 Vue） |

---

## 三、总体架构

### 3.1 能力分层

```text
┌─────────────────────────────────────────────────────────────┐
│  页面层 Page Runtime                                          │
│  DynamicRenderer / LcList / LcForm / 自定义 Vue SFC            │
│  · PageState  · Expression  · ActionChain                     │
└─────────────────────────────┬───────────────────────────────┘
                              │
┌─────────────────────────────▼───────────────────────────────┐
│  查询编排层 LcQuery Orchestrator（前端为主）                    │
│  · trigger  · dependsOn  · params binding  · loading/error   │
└─────────────────────────────┬───────────────────────────────┘
                              │ HTTP
┌─────────────────────────────▼───────────────────────────────┐
│  执行层（后端已有，扩展）                                       │
│  DataServiceExecutionEngine  · ConnectorExecutor（新增）       │
│  · 限流/缓存/日志  · SQL 固化校验  · 数据源路由                  │
└─────────────────────────────┬───────────────────────────────┘
                              │
┌─────────────────────────────▼───────────────────────────────┐
│  数据与分发                                                    │
│  Model / Schema隔离 / Suite版本 / 试装环境 / 权限               │
└─────────────────────────────────────────────────────────────┘
```

### 3.2 与现有模块映射

| 新能力 | 落点（已有） | 改动性质 |
|--------|-------------|---------|
| LcQuery | `sys_lc_data_service` + `DataServiceExecutionEngine` | 扩展元数据，不推翻执行引擎 |
| Expression | `DynamicRenderer` / `LcList` / `LcForm` | 前端新增 `lcExpression` 工具 |
| ActionChain | 动态页元数据 / 按钮配置 | 前端编排 + 可选落库 |
| Connector | `huidiandian-sync` | 抽契约，HTTP 先落地 |
| 试装环境 | `sys_suite_version` + 多数据源 | 安装流程增强 |
| 动作权限 | 模型角色 / 菜单权限 | 扩展权限点编码 |

---

## 四、P0：LcQuery 编排 + 轻量表达式

> 优先级最高，直接提升动态页与 DataService 的「组装效率」，且不破坏 XML 固化约束。

### 4.1 LcQuery 模型（页面侧声明）

在动态页元数据（或页面附属 JSON）中增加 `queries` 段。**后端 DataService 仍是原子执行单元**；编排发生在页面运行时。

```json
{
  "queries": [
    {
      "id": "q_list",
      "name": "考勤列表",
      "dataServiceCode": "kq_record_list",
      "trigger": "onPageLoad",
      "dependsOn": [],
      "params": {
        "status": "{{ filters.status }}",
        "deptId": "{{ filters.deptId }}",
        "pageNum": "{{ pagination.pageNum }}",
        "pageSize": "{{ pagination.pageSize }}"
      },
      "onSuccess": ["q_stats"],
      "onError": "toast"
    },
    {
      "id": "q_stats",
      "name": "角标统计",
      "dataServiceCode": "kq_record_stats",
      "trigger": "manual",
      "dependsOn": ["q_list"],
      "params": {
        "status": "{{ filters.status }}"
      }
    }
  ],
  "filters": {
    "status": null,
    "deptId": null
  },
  "pagination": {
    "pageNum": 1,
    "pageSize": 10
  }
}
```

#### 触发类型（P0 只做这 4 种）

| trigger | 含义 |
|---------|------|
| `onPageLoad` | 页面挂载后执行 |
| `onChange` | 监听 `dependsOn` 对应 PageState 路径变化（如 `filters.*`） |
| `manual` | 仅由 Action / 其它 Query 的 `onSuccess` 触发 |
| `onInterval` | P1 再做；P0 不做定时 |

#### 运行时状态（每个 Query）

```ts
interface LcQueryRuntime {
  id: string
  status: 'idle' | 'loading' | 'success' | 'error'
  data: unknown
  error?: string
  lastRunAt?: number
}
```

组件通过 `queries.q_list.data` / `queries.q_list.status` 消费，对齐 Appsmith 的 `QueryName.data` 心智。

### 4.2 编排器职责（前端）

新增 `huidiandian-ui/src/composables/useLcQueryOrchestrator.js`（名称可微调）：

1. 解析页面 `queries` 声明。
2. 维护 PageState + QueryRuntime。
3. 按 `dependsOn` / `onSuccess` 拓扑执行（检测环依赖并报错）。
4. 调用现有 `executeDataService(code, method, params)`。
5. 统一 loading / error / 空数据降级（与 `static_to_dynamic_oneclick_plan` 一致：禁止整页白屏）。

**约束**：

- 编排器只传参、不改 SQL。
- SQL / 模型执行仍走 `DataServiceExecutionEngine`。
- 参数求值失败 → 该次 Query 标记 error，不阻塞无关 Query。

### 4.3 轻量表达式引擎

#### 设计原则

- **不是**完整 JS 沙箱（避免 `eval` 任意代码、CSP 与安全面失控）。
- 仅支持：路径读取、简单比较、三元、逻辑与或、字面量、少量内置函数。
- 语法形态兼容 `{{ ... }}`，便于从 Appsmith 心智迁移。

#### 允许的表达式（P0）

```text
{{ filters.status }}
{{ filters.status == '1' }}
{{ filters.status == '1' && user.roles.includes('admin') }}
{{ queries.q_list.data?.total || 0 }}
{{ pagination.pageNum > 1 }}
{{ empty(filters.keyword) ? '暂无' : filters.keyword }}
```

#### 内置函数白名单（P0）

| 函数 | 说明 |
|------|------|
| `empty(v)` | null / undefined / '' / [] |
| `notEmpty(v)` | 取反 |
| `len(v)` | 字符串或数组长度 |
| `includes(arr, v)` | 数组包含 |

#### 禁止（P0）

- 任意函数调用、`new`、赋值、循环、`import`、访问 `window` / `document`。
- 服务端执行用户表达式（表达式只在前端求值）。

#### 落地位置

| 场景 | 配置字段示例 |
|------|-------------|
| 字段/区块显隐 | `visibleWhen: "{{ filters.type == 'A' }}"` |
| 控件禁用 | `disabledWhen: "{{ queries.q_save.status == 'loading' }}"` |
| Query 入参 | `params.status: "{{ filters.status }}"` |
| 按钮可用 | `enableWhen: "{{ notEmpty(selection) }}"` |

实现建议：`huidiandian-ui/src/utils/lcExpression.js` + 单测覆盖解析 / 求值 / 非法语法拒绝。

### 4.4 与现有组件对接

| 组件 | 对接方式 |
|------|---------|
| `DynamicRenderer.vue` | 注入 Orchestrator；模板插槽可读 `queries.*` |
| `LcList.vue` | 列表数据可改为绑定 `queries.q_list`；筛选变更触发 `onChange` |
| `LcForm.vue` | 提交 Action → `runQuery('q_save')` → `onSuccess` 刷新列表 |
| `LcStats` / `LcChart` | 数据源改为 Query 引用，失败降级「暂无数据」 |
| 手写 Vue SFC | 可选：通过 `provide/inject` 暴露 `runQuery` / `pageState`（P0 后半） |

### 4.5 后端改动（P0 尽量小）

P0 **不强制**改 `sys_lc_data_service` 表结构。页面编排 JSON 存于：

- 动态页配置表现有 JSON 字段；或
- 页面附属 `page_runtime_json`（若字段过长再走 OSS，对齐套件 `metadata_path` 思路）。

可选增强（非阻塞）：

- DataService 日志增加 `pageId` / `queryId` 透传，便于排查编排链路。
- 接口测试弹窗支持「从页面 Query 声明一键带入参数」。

### 4.6 P0 验收清单

- [ ] 页面加载自动跑 `onPageLoad` Query
- [ ] 修改筛选条件后，依赖 Query 自动重跑且无环依赖误执行
- [ ] `visibleWhen` / `disabledWhen` 表达式生效
- [ ] Query 失败时列表/图表降级，不白屏
- [ ] 表达式非法语法在配置期或运行期有明确报错
- [ ] 现有无 `queries` 声明的页面行为不变（向后兼容）

---

## 五、P1：试装环境 + HTTP Connector

### 5.1 套件试装环境

对齐 ToolJet / Appsmith 的 multi-env，但映射到你们「物理多数据源」：

```text
研发子应用 Schema ──打包──▶ 套件版本
                              │
                    ┌─────────┴─────────┐
                    ▼                   ▼
              试装 Schema           正式 Schema
           （可反复安装/卸载）     （冲突预检通过后）
```

#### 产品规则

1. 订阅安装默认先进 **试装**（可配置开关：小租户可跳过）。
2. 试装成功后「晋升正式」：再跑冲突预检 → DDL → 元数据 → 前端包覆盖。
3. 试装失败可一键卸载试装 Schema 中的套件对象，不影响正式库。
4. 与 `application_suite_design_final.md` 的冲突预检、XML 固化原则兼容：试装同样禁止运行时改 XML。

#### 数据模型建议（增量）

在 `sys_suite_install`（或等价安装记录表）增加：

| 字段 | 说明 |
|------|------|
| `env_type` | `trial` / `prod` |
| `trial_datasource` | 试装数据源标识 |
| `promoted_at` | 晋升正式时间 |
| `rollback_version` | 可回滚的上一正式版本 |

### 5.2 HTTP Connector（连接器契约）

#### 为何先做 HTTP

- 业务库已有 Model + DataService，不必再造 DB 插件市场。
- 外部 SaaS / 开放 API 是当前缺口；HTTP 覆盖 80% 场景。
- `huidiandian-sync` 已有同步基础，可抽统一执行器。

#### 连接器配置（示意）

```json
{
  "connectorCode": "http_oa",
  "type": "http",
  "baseUrl": "https://oa.example.com",
  "auth": {
    "type": "bearer",
    "tokenRef": "secret:oa_token"
  },
  "timeoutMs": 15000
}
```

#### Query 引用连接器

```json
{
  "id": "q_oa_user",
  "type": "connector",
  "connectorCode": "http_oa",
  "request": {
    "method": "GET",
    "path": "/api/users/{{ filters.userId }}",
    "headers": {},
    "body": null
  },
  "trigger": "manual"
}
```

#### 安全约束

- 密钥只存服务端（或密钥引用），前端永不下发明文。
- 出站请求必须服务端代理（对齐 ToolJet「proxy-only data flow」思路）。
- URL / Host 白名单；禁止访问内网敏感段（可配置）。
- 与 DataService 一样写调用日志。

#### 明确不做（P1）

- 不做 80+ 数据源市场。
- 不做用户自定义 Java 插件热加载（CLI 插件形态放 P2+ 评估）。

### 5.3 P1 验收清单

- [ ] 套件可安装到试装环境并在试装数据源验证页面
- [ ] 试装 → 正式晋升流程与冲突预检打通
- [ ] HTTP Connector 可配置、可被 Query 调用
- [ ] 密钥不落前端；非法 Host 被拒绝
- [ ] Connector 调用可在日志中审计

---

## 六、P2：动作编排 + 细粒度权限

### 6.1 ActionChain（页面动作）

对齐 Appsmith「按钮 onClick 串联 Query」：

```json
{
  "actions": {
    "btn_approve": [
      { "type": "runQuery", "queryId": "q_approve" },
      { "type": "runQuery", "queryId": "q_list" },
      { "type": "toast", "message": "审批成功" },
      { "type": "navigate", "path": "/lowcode/page/xxx" }
    ]
  }
}
```

P2 动作类型：`runQuery` / `setState` / `toast` / `navigate` / `confirm` / `openDrawer`。  
复杂审批流仍走 Warm-Flow，不在 ActionChain 里重做工作流引擎。

### 6.2 细粒度权限

权限点编码建议：

```text
lc:page:{pageCode}:view
lc:page:{pageCode}:action:{actionCode}
lc:query:{dataServiceCode}:execute
```

- 前端：无权限则隐藏/禁用按钮，不注册对应 Action。
- 后端：DataService / Connector 执行入口强制鉴权（前端隐藏不可信）。
- 与现有模型数据范围（行级）叠加：先鉴权动作，再套数据范围。

### 6.3 P2 验收清单

- [ ] 按钮可配置 ActionChain，无需改 Vue 即可串联刷新
- [ ] 无权限用户调用 Query 接口返回 403
- [ ] 与菜单权限、模型数据范围无冲突

---

## 七、AI 协同（贯穿各期，不单独立项推翻）

对标 ToolJet AI Query Builder / Appsmith Agents，但沿用现有「AI + 强校验」路线：

| 能力 | 现状 | 增强方式 |
|------|------|----------|
| AI 写 SQL | 已有 + Normalizer / 校验 | 生成结果可直接填入 Query 声明的 `dataServiceCode` |
| 静态转动态 | `static_to_dynamic_oneclick_plan` | S1 映射可输出 `queries[]` 骨架 |
| 页面优化 IDE | `page_optimize_ide_upgrade_plan` | Diff 审阅时同时展示 Query / 表达式变更 |

原则：**AI 只产草稿，校验器与人工 Accept 决定落库**。不引入无约束的自然语言整页生成作为默认路径。

---

## 八、实施计划与工作量

### 8.1 分期

| 阶段 | 内容 | 预估 | 依赖 |
|------|------|------|------|
| P0a | `lcExpression` + 单测 | 1–2 人日 | 无 |
| P0b | `useLcQueryOrchestrator` + DynamicRenderer 接入 | 3–5 人日 | P0a |
| P0c | LcList / LcForm / Stats 试点改造 1–2 个样板页 | 2–3 人日 | P0b |
| P1a | 套件试装环境与晋升 | 5–8 人日 | 套件安装现网稳定 |
| P1b | HTTP Connector + 代理执行 + 审计 | 4–6 人日 | 密钥管理方案确认 |
| P2a | ActionChain | 3–4 人日 | P0 完成 |
| P2b | Query/动作级权限 | 3–5 人日 | 权限模型评审 |

### 8.2 建议推进顺序

```text
P0a → P0b → P0c（样板验证）→ 评审是否开 P1
                ↘ 并行可启动 P1b 契约设计（不写死实现）
P1a / P1b 完成后 → P2
```

### 8.3 样板场景（P0 必选）

选一个已有动态页（含列表 + 筛选 + 统计角标），改造为：

1. `q_list` onChange 依赖 `filters.*`
2. `q_stats` 在 `q_list` onSuccess 后刷新
3. 某字段 `visibleWhen` 随筛选变化

验证通过后再铺开，避免一次性改所有 `Lc*` 组件。

---

## 九、风险与缓解

| 风险 | 等级 | 缓解 |
|------|------|------|
| 表达式被滥用为完整脚本 | 高 | 白名单语法 + 禁止 `eval`；配置期校验 |
| 编排环依赖导致死循环 | 中 | 拓扑检测；同一 tick 同一 Query 最多执行一次 |
| 与手写 Vue 双轨分裂 | 中 | Orchestrator 可 inject；SFC 逐步可选接入 |
| 试装/正式数据漂移 | 高 | 晋升前强制冲突预检；试装卸载脚本可重入 |
| Connector SSRF | 高 | 服务端代理 + Host 白名单 + 禁内网 |
| 范围膨胀成「第二个 Appsmith」 | 高 | 严守非目标；每期只验收文档内清单 |

---

## 十、开放问题（需产品 / 架构拍板）

1. **动态页元数据存放**：编排 JSON 内嵌页面表 vs 独立 OSS 文件？
2. **试装是否默认强制**：全租户强制 vs 按套件/租户开关？
3. **表达式是否允许访问当前用户**：`user.userId` / `user.roles` 是否进入 PageState 只读区？
4. **Connector 密钥**：沿用现有配置中心 / 环境变量 / 独立密钥表？
5. **P0 是否改 LcList 默认数据加载路径**：兼容模式（旧 props）与 Query 模式并存多久？

---

## 十一、附录

### A. 术语对照

| 对标术语 | 慧点点用语 |
|----------|-----------|
| Datasource | 动态数据源 / Connector |
| Query | LcQuery（页面编排）+ DataService（原子执行） |
| Widget | Lc* 组件 / 动态页区块 / Vue SFC |
| JS Object / binding | lcExpression + PageState |
| Environment | 试装 Schema / 正式 Schema |
| App release | 套件版本 `sys_suite_version` |

### B. 关键现有代码锚点

| 锚点 | 路径 |
|------|------|
| DataService 领域对象 | `huidiandian-lowCode/.../domain/SysLcDataService.java` |
| 执行引擎 | `.../engine/DataServiceExecutionEngine.java` |
| 前端执行 API | `huidiandian-ui/src/api/lowCode/dataService.js` |
| 列表组件 | `huidiandian-ui/src/components/lowCode/LcList.vue` |
| 动态渲染 | `huidiandian-ui/src/components/lowCode/DynamicRenderer.vue` |
| 套件设计 | `doc/application_suite_design_final.md` |

### C. 修订记录

| 版本 | 日期 | 说明 |
|------|------|------|
| v1.0 | 2026-07-24 | 初稿：对标结论、P0/P1/P2 范围、验收与风险 |
