# 当前低代码平台的引擎全景 与 DSH 接入位

> **本文件用途**：固定当前平台（慧点点 / hddiandian）的引擎清单、入口页面与 **DSH 的精确接入位**，供 `04-本地化改写指引`、`附录B-接口映射`、`04-替换段落` 三份文件引用。
> 所有入口 URL、接口与技能名均来自源码与平台自带说明文档。

---

## 一、平台引擎全景（7 个引擎 + 1 个通用组件）

平台自带 **7 份引擎使用说明**（`D:\idea_pro\newhdd\智能低开发平台*引擎使用说明.md`），这是**权威来源**，本地化时优先引用而非另写：

| # | 引擎 | 说明文档 | 所属层 |
|---|---|---|---|
| 1 | 表单引擎 | `智能低开发平台表单引擎使用说明.md` | 零代码 |
| 2 | 工作流引擎 | `智能低开发平台工作流引擎使用说明.md` | 零代码 |
| 3 | 页面生成引擎 | `智能低开发平台页面生成引擎使用说明.md` | 零代码 |
| 4 | 业务模型引擎 | （见本文 §三） | 零代码 |
| 5 | 页面设计引擎 | `智能低开发平台页面设计引擎使用说明.md` | 低代码 |
| 6 | 页面功能开发引擎 | `智能低开发平台页面功能开发引擎使用说明.md` | 低代码 |
| 7 | 页面源代码开发引擎 | `智能低开发平台页面源代码开发引擎使用说明.md` | 低代码 |
| — | **AI 助手**（通用组件） | 见 §四 | 贯穿各引擎 |

---

## 二、表单引擎（入口已核实）

| 功能 | 入口页面 |
|---|---|
| 表单管理（模型列表） | `/app/{appKey}/lowCode/modelList` |
| 表单字段组件配置 | `/app/{appKey}/columns/model/visualColumn/{modelId}` |
| 表单字段集中配置 | `/app/{appKey}/columns/model/column/{modelId}` |
| **根据表单生成页面** | `/app/{appKey}/lowcode/dynamicPage?modelId={modelId}` 的「**生成默认页面**」按钮 |

> 示例：`/app/q6frof/lowcode/dynamicPage?modelId=362108767896211456`

**实现要点**：「生成默认页面」是**前端 SFC 生成器**（`huidiandian-ui/src/utils/sfcGenerator`，见 `dynamicPage/index.vue:763`），不是后端 REST API。产出：该模块的**列表页面 + 表单详情页面**（详情页含添加 / 修改 / 查看）。

---

## 三、业务模型引擎

**机制**：配置表中的**单条数据** → 生成对应的**页面和数据接口**，并可根据生成的页面**再生成菜单**。

| 配置表 | 生成器 | 生成接口 |
|---|---|---|
| `sys_lc_workbench_config`（工作台） | `WorkbenchPageGenerator.generate(config, vueSource)` | `POST /lowcode/workbench/generate/{id}` |
| `sys_lc_work_portal_config`（工作门户） | `WorkPortPortalPageGenerator` | `POST /lowcode/workPortal/generate/{id}` |
| `sys_lc_role_work_portal`（角色工作门户） | `RoleWorkPortalPageGenerator` | `POST /lowcode/roleWorkPortal/generate/{roleId}` |

`WorkbenchPageGenerator.generate`（`WorkbenchPageGenerator.java:75`）内部同时创建 `sys_lc_page_source`（页面）与 `sys_lc_data_service`（数据接口）。

> 这三个模块**与第三方低代码平台的工作台/工作门户/角色工作门户不同**——本平台是**配置驱动的生成**，不是手工搭页面。

**角色工作门户的实际流程**：① `/app/{appKey}/system/role` 每个角色操作列「配置权限」→ 提示词模板 → AI → 设置该角色功能权限；② 点「工作门户」→ 配置表写入一条数据 → 修改页点「自动配置」→ 提示词模板 → AI → 补充完善配置；③ 点生成 → 该角色的工作门户页面 + 数据接口。

---

## 四、AI 助手（通用功能组件）—— 贯穿所有引擎

**定义**：点击按钮 → **调用对应的提示词模板生成提示词** → 提交 AI 大模型 → 获取返回内容 → **在当前系统的相关模块和数据表中写入数据**。

| 实现件 | 说明 |
|---|---|
| **提示词模板库管理页面** | `/app/{appKey}/ai/prompt` |
| `Prompt` 实体 + `PromptController`（`/ai/prompt`） | 提示词模板的存储与管理（list / {id} / POST / PUT / DELETE / detail / link / syncFromMaster） |
| `LowcodeAgentPromptFactory.build(promptId, vo, source)` | 提示词请求构造 |
| `PromptVarsUtil` / `AgentPromptMetadataHelper` | 变量填充与元数据注入 |

**系统资产开发和管理页面**：`/app/{appKey}/ai/assist`——平台各 AI 能力的统一入口：

| 按钮 | 作用 |
|---|---|
| 推荐子系统 | 打开子系统资产列表；点「重新推荐子系统」→ AI 助手 → 写入**子系统和模块** |
| 模块 | 打开子系统和模块清单；点「智能调整模块」→ AI 助手 → 为当前子系统**添加模块** |
| 推荐字段 | 打开模块清单与字段清单；点「请生成某某模块的字段」→ AI 助手 → **写入字段、配置数据字典项及其他属性** |
| 推荐页面 | 打开子系统和模块清单；点模块节点按钮 → 为当前子系统**推荐并写入页面**；点模块下方按钮 → 为当前模块写入页面；点顶部「工作门户 / 工作台」→ 为当前系统写入页面 |

> **这是 DSH 的第二类接入位**（第一类见 §五）：这些按钮本质都是"提示词模板 → 大模型 → 回填"，DSH 可作为其模型后端。

---

## 五、★ DSH 的精确接入位（已核实到前后端全链路）

### 5.1 页面功能开发引擎 = 两个在线引擎 + 三个 CLI 技能

入口：`/app/{appKey}/ai/write/{页面ID}`（示例 `/app/q6frof/ai/write/362109462602977280`）。

| 组成 | 作用 |
|---|---|
| **页面在线设计开发工作台引擎** | 在工作台在线查看/编辑页面源码（Monaco）、发起 AI 开发任务、实时日志、编译预览 |
| **数据接口在线设计开发引擎** | 在线编写 SQL 保存为数据服务（`sys_lc_data_service`），页面渲染时按编码调用 |
| **CLI 一键编写** | 技能 `vue-one-click-write-online` |
| **CLI 静态转动态** | 技能 `lowcode-static-to-dynamic` |
| **CLI 优化页面** | 技能 `vue-page-optimize-online` |

### 5.2 四个开发模式 ↔ 三个技能（平台文档口径）

| 模式 | 对应技能 | 适用 |
|---|---|---|
| 广义前端开发 | 工作台引擎 + 数据接口引擎 | 对零代码成果继续做前端改造 |
| **继承式低代码开发** | **CLI 优化页面** | 对**页面生成引擎**生成的页面做二次开发（这类页面没有完整需求说明） |
| **独立低代码开发** | **CLI 一键编写** | 对**页面设计引擎**生成的页面做开发（需求文档完整） |
| **半独立低代码开发** | **CLI 静态转动态** | 先出静态页确认观感，再做增量改造 |

### 5.3 前后端全链路（这就是 DSH 要替换的位置）

```
[浏览器] /ai/write/{pageId}
   └─ CliAgentTask.vue（CLI Agent 多轮任务面板）
        ├─ 提示词由前端按固定模板组装（G1/G0/G5 门禁、缓存清理、单项边界、
        │  组件边界、STAGE 协议、续轮先读库）
        └─ @/api/ai/agentTask
             ├─ submitAgentTask        提交任务
             ├─ followupAgentTask      追问微调（复用 sessionId）
             ├─ replyAgentQuestion     回答智能体的提问
             ├─ getAgentTaskStatus     查状态
             ├─ cancelAgentTask        取消
             └─ subscribeAgentTaskEvents  SSE 事件流
                                          log / progress / question / heartbeat / done
                 ↓
[后端] huidiandian-ai 的 Agent 任务队列
   └─ AgentTaskQueueManager
        ├─ 工作区准备 AgentWorkspaceHelper.prepare(...)
        ├─ 元数据注入 AgentPromptMetadataHelper
        ├─ 快照 AgentSnapshotHelper.capture(...)
        ├─ ★ buildClaudeCommand:1007-1039  →  docker run ... claude --session-id ...
        ├─ 结果落库 AgentSqlApplyHelper.applyRequired(...)
        └─ 失败回滚 snapshotHelper.restore(...)
                 ↓
[执行层] 容器内 CLI 智能体（按 .agent/skills/* 执行）
```

**结论：DSH 的接入点就是 `AgentTaskQueueManager.buildClaudeCommand()` 这一处**——把它从"起 Claude Code 容器"改为"起 DSH 会话"。

### 5.4 为什么这是最优接入位

| 理由 | 说明 |
|---|---|
| **接口已经存在** | `submitAgentTask` / `followupAgentTask` / `replyAgentQuestion` / SSE 全套前端已实现，DSH 只需对齐后端契约 |
| **`question` 通道天然对应 DSH 的 `ask_user_question`** | SSE 事件里有 `question` 类型，正是"智能体向用户提问"；DSH 有现成的提问工具 |
| **`sessionId` 复用天然对应 DSH 的会话续跑** | 追问微调复用 sessionId；DSH 有 `--resume` 等价的会话恢复 |
| **技能契约已经对齐** | 三个 CLI 按钮的 `skillPath` 直接指向 `.agent/skills/*/SKILL.md`，正是 DSH 的 `skill-filesystem` 能加载的形态 |
| **平台已为 CLI 设计好任务边界** | 平台注入了 G1/G0/G5 门禁、缓存清理、单项边界、组件边界、STAGE 协议、续轮先读库——这些原本是给 Claude Code 的提示词，DSH 可直接承接 |

### 5.5 待定位的一环

`AgentTaskQueueManager` 当前**在本部署未启用**（后端无 docker socket、无 `ai-agent-net` 网络、无 `claude-code-worker` 镜像）。因此 DSH 接入需要同时决定：

1. **执行层如何替换**：DSH 是**常驻容器**（现已运行），不需要每次 `docker run`；因此可改为"平台直接调 DSH 的 HTTP 接口"，而不是"平台起 DSH 容器"。
2. **DSH 侧需要暴露的契约**：`submitTask` / `followup` / `reply` / `cancel` / `SSE` 五个动作，以及 `sessionId` 语义。
3. **产物回传路径**：DSH 按技能落盘 Vue + SQL 后，由谁落库——沿用平台既有的 `AgentSqlApplyHelper`（校验 + 单事务 + 快照回滚），还是 DSH 直接执行 SQL。

---

## 六、与两个 SKILL 目录的关系

| 目录 | 内容 | 用途 |
|---|---|---|
| `D:\idea_pro\newhdd\.agent\skills\` | 40+ 个技能，含三个 CLI 技能 | **平台当前实际使用**的技能；`CliAgentTask.vue` 的 `skillPath` 指向这里 |
| `D:\idea_pro\newhdd\skills\` | 9 个流程技能（01 需求分析 → 05 功能测试） | 面向 DSH 的**全流程方法论**，正由你本地化改造 |

**关系**：`.agent/skills` 是**单页/单任务的执行技能**；`skills/` 是**项目级全流程技能**。DSH 两者都要加载——前者对应"页面功能开发引擎"的三个按钮，后者对应"从需求分析到测试"的完整作业。

---

## 七、两种集成形态（本次采用"跳转式"）

平台与 DSH 有两条互不冲突的集成路径：

| | **跳转式（本次采用）** | 平台内 CLI 接入（备选，暂不采用） |
|---|---|---|
| 形态 | DSH 工作台作为**独立作业现场**，平台只负责"进入"与"返回" | DSH **替换** `AgentTaskQueueManager` 的容器执行器 |
| 用户路径 | 平台建应用 → 跳 DSH 工作台开发 → 跳回平台首页检查 | 全程留在平台 `/ai/write/{pageId}` 页面里 |
| 接入点 | DSH 新增 `POST /integration/workspaces` + `POST /integration/launch`；平台侧加一个按钮 | `AgentTaskQueueManager.buildClaudeCommand()`（`:1007-1039`） |
| DSH 侧工作量 | 小（集成端点 + 深链） | 大（要对齐 `submitAgentTask`/SSE/`sessionId` 契约） |
| 平台侧工作量 | 小 | 大 |
| 依赖 | 无（不依赖平台 AI 管道） | 依赖重启 `AgentTaskQueueManager`（当前部署该管道**未启用**） |

**采用跳转式的理由**：
1. DSH 的工作台**已经具备低代码开发步骤的引导功能**，直接作为作业现场即可，不必把 DSH 塞进平台的页面；
2. 平台内 AI 管道（`AgentTaskQueueManager`）在当前部署**未启用**（后端无 docker socket、无 `ai-agent-net`、无 `claude-code-worker` 镜像），走跳转式可完全绕开；
3. 用户可在 DSH 里**交互、干预、复验**，而不受平台任务契约（一次性容器 + SSE）的形态限制。

**两条路的关系**：跳转式先落地；平台内 CLI 接入保留为后续演进——若将来希望"用户在平台页面内不跳转就能用 DSH"，再按 §5.3 的链路替换执行器。

完整方案见 DSH 仓库 `design/lowcode-dsh-integration.md`（v2 · 跳转式集成）。
