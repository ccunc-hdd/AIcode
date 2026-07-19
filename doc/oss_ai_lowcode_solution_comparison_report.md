# AI 一键编写与页面优化开源方案源码对比报告

> 版本：v1.7  
> 日期：2026-07-19  
> 文档类型：开源方案调研与技术选型报告  
> 评估对象：VTJ、AI Code Mother、Aider、Dataherald、Dify、OpenHands  
> 适用读者：研发负责人、架构评审人员、低代码平台研发团队

## 1. 报告目的

本报告对以下公开项目进行源码级或机制级分析：

1. [VTJ](https://github.com/ChenXiaohui99/vtj)：AI 驱动的 Vue 3 低代码开发平台；
2. [AI Code Mother](https://github.com/vasc-language/ai-code-mother)：基于 Spring Boot 与 Vue 3 的 AI 代码生成平台；
3. [Aider](https://github.com/Aider-AI/aider)：基于 SEARCH/REPLACE 块的代码编辑与 Git 撤销；
4. [Dataherald](https://github.com/Dataherald/dataherald)：面向数据库 Schema 的 Text-to-SQL 管线；
5. [Dify](https://github.com/langgenius/dify)：工作流变量池、节点状态和流式事件；
6. [OpenHands](https://github.com/All-Hands-AI/OpenHands)：Action/Observation 事件流与错误分类。

分析重点不是判断哪个项目“功能更多”，而是回答：

- 哪些能力与平台现有“AI 一键编写”方案相似；
- 哪些能力可用于“页面优化”IDE 交互与质量闭环；
- 哪些代码或设计可以直接复用、参考实现或仅借鉴思想；
- 是否有必要引入完整项目或核心运行时；
- 如何以最小改动吸收有效能力并保持现有领域约束。

本报告与以下现有方案配套阅读：

- [AI 一键编写质量提升方案](./ai_oneclick_write_quality_plan.md)
- [页面优化功能 IDE 级重构方案](./page_optimize_ide_upgrade_plan.md)
- [Pi 与页面优化、一键编写方案整合对比报告](./pi_integration_comparison_report.md)

## 2. 评估范围与方法

### 2.1 源码快照

VTJ 与 AI Code Mother 的深入分析基于 2026-07-18 拉取的默认分支浅克隆：

| 项目 | 分支 | 检查提交 | 提交日期 | GitHub 许可状态 |
|---|---|---|---|---|
| AI Code Mother | `main` | `422c64f` | 2026-02-06 | 未声明许可证 |
| VTJ | `master` | `78bea5b` | 2025-10-15 | MIT |

> GitHub Star、活跃度和仓库结构会继续变化，本报告结论以以上源码快照为准。

Aider、Dataherald、Dify 和 OpenHands 用于机制对照，分析依据为其官方仓库、官方文档及对应实现文件。该部分不主张引入其运行时，也不对项目全部功能进行完整审计。

### 2.2 评估维度

- AI 生成控制流是否确定；
- 是否存在结构化中间表示；
- 是否具备 Vue 解析、生成和构建校验；
- 是否具备领域白名单、SQL 和接口契约校验；
- 是否支持错误回灌、自动修复和有界重试；
- 是否支持 Diff、Accept/Reject、暂存和回滚；
- 与现有 Spring Boot + Vue 低代码平台的集成成本；
- 许可证、维护性和生产安全风险。

## 3. 结论摘要

**一句话决策：** 六个对标项目均不作为生产运行时引入；继续以现有 Java W0/W1/W2/W3 与页面优化 IDE 方案为主线，只吸收公开机制并在平台内独立实现。

**质量相关代码（2026-07-19 已落地）：** W1/W2/W3 步骤质量遥测；产物输入指纹与依赖失效；默认关闭的模板出码对照实验基建；**质量看板与模板实验控制台前端**。  
**仍依赖真实运营/实验数据：** Golden 样本积累与线上质量对比；模板出码真实 10 页对照（达标前不接生产）。  
**已延后（不直接提高 AI 成功率/正确率）：** 页面优化 SSE 统一 `traceId`/`seq`、断线重放；构建产物 `retryPendingCleanups` 定时调度。

### 3.1 实施状态（2026-07-19）

状态说明：✅ 已完成；🟡 部分完成；⬜ 未开始或仍待实施。

- ✅ 阶段 1a：`StepResult<T>`、`MappingPlan`、结构化校验问题、W1 表/字段/组件/服务数量硬校验及有界回灌；
- ✅ 阶段 1b：`ArtifactStore`、W0/W1/W2/W3 类型化产物、带 `traceId` 和单调序号的结构化 SSE，前端按 `stepId` 驱动进度；
- ✅ 阶段二：W3 静态规则、确定性 AutoFix、构建错误压缩、最多两轮 AI 修复、失败候选保留及 SEARCH 最近似片段诊断；
- ✅ 阶段三：W2 服务码、SQL、返回字段契约硬校验；按 `serviceCode` 隔离校验、重试和成功产物复用；按需 Schema linking；数据服务草稿表与 Accept/Reject API；一键编写生成阶段只写草稿、门禁通过后自动 Accept；草稿多版本 / Diff 看板（`batch_id`/`version_no`/`base_json`）已落地（单测 + 真实 MySQL 并发集成测试）；
- ✅ 阶段四：前端 Monaco Diff / Vue 暂存 / Accept/Reject 已落地；Accept 联合事务（Vue 落库 + 草稿合并同一事务）已收口；编译错误一键带入下一轮修复与逐 Patch 应用状态看板已落地；
- 🟡 阶段五：确定性模板出码 PoC + **默认关闭**的对照实验基建已完成（锚点填充、五项阈值门禁、不触发 finalCommit）；真实 10 页对照与人工验收待运行，达标前不接生产 W3；
- 🟡 Golden SQL：核心闭环已完成（审核字段/指纹绑定、accepted 检索、脱敏 few-shot 注入当前 W2）；日志列表查看 API/UI 已完成；不提供页面内采纳/拒绝操作，审核走 Service/DB；真实样本积累与线上指标对比待运行。报告旧文「S2 注入」指尚未落地的独立静态转动态流水线，**不是**当前 W2 漏接；
- ✅ 质量遥测：`ai_lowcode_step_quality_log`；W1/W2/W3 写入 first_pass/final_pass/attempt_count/token/耗时/model/prompt_version；LLM `generateMeasured` 解析 usage；
- ✅ 依赖失效：`LowcodeArtifactFingerprintHelper`；MappingPlan/SqlArtifact/VueArtifact 输入指纹；W2 按服务指纹复用；用户 SQL 确认后重校验回写；W3 输入不变可跳过 LLM 仍重跑门禁；
- ✅ 生产加固（2026-07-19）：页面优化 session-owner 资源级鉴权；草稿 `owner_user_id` + Accept `FOR UPDATE` / `updatePendingById`；真实 MySQL 并发集成测试；不可变构建 `artifactId`/`sourceHash` + 事务回滚精确 DELETE 与补偿表。

### 3.2 尚未完成事项

以下事项仍需通过真实运行数据验证，或已明确延后；不引入六个对标项目运行时、多模型、通用 Agent 和通用 DSL 属于当前决策边界。

**质量相关（代码已具备，待运营/实验）：**

1. **Golden SQL 真实运营**
   - 真实样本积累与人工审核（Service/DB）尚未运行；
   - 尚未完成线上质量指标对比（可结合 `ai_lowcode_step_quality_log` 按 model/prompt_version 聚合），不能宣称已有质量收益。
2. **质量基线真实采集**
   - 采集能力已落地；需在目标库执行 `sql/ai_lowcode_solution_all_in_one.sql` 的质量遥测建表段后按真实流量积累，形成可比较回归结果。
3. **确定性模板出码真实对照**
   - 实验基建默认 `enabled=false`，不接生产；
   - 尚未采集同组约 10 页 pure_model 基线，也未跑 template_assisted 对照与人工盲审；
   - §11 五项阈值全部达标前不得接入生产 W3。

**已延后（不直接提高 AI 成功率/正确率）：**

4. **事件可靠性**
   - 页面优化普通进度事件与 `patch_apply_status` 尚未统一携带 `traceId` 和单调 `seq`；
   - SSE 事件尚未持久化，断线重放未实现。
5. **构建产物补偿运营**
   - 不可变 artifact 与回滚 DELETE 已落地；`retryPendingCleanups` 尚未挂定时任务。

### 3.3 本轮生产加固完成摘要

| 项 | 状态 | 落点 |
|---|---|---|
| session-owner 资源级鉴权 | ✅ | `sys_lc_page_optimize_session` + `PageOptimizeAccessService`；Diff/Accept/Reject/optimize-result |
| 草稿 owner 条件 | ✅ | `owner_user_id`；状态更新/Diff 可选过滤 |
| upsert/accept 竞态 | ✅ | `updatePendingById`；Accept `FOR UPDATE`；终态后拒绝同 batch upsert |
| 真实 MySQL 并发测试 | ✅ | `SysLcDataServiceDraftServiceMySqlTest`（Testcontainers） |
| 不可变构建产物 | ✅ | build-service `artifactId`/`sourceHash`；GET/DELETE `/artifacts` |
| 回滚精确清理 | ✅ | `afterCompletion` DELETE + `sys_lc_build_artifact_cleanup` |
| 加载读 module_path | ✅ | `SysLcDynamicPageController` 优先版本表路径 |
建议继续采用现有方案作为生产主线，按“引擎级 + 机制级”两类吸收局部设计：

1. **不完整引入 VTJ 或 AI Code Mother。** 前者是低代码内核迁移风险，后者是通用网站生成体系，均不能替代表/字段/服务码/SQL/契约硬校验。
2. **引擎级借鉴（VTJ / AI Code Mother）。** 借鉴 Java 步骤控制、构建结果、错误压缩；借鉴 DSL↔Vue 思想、组件白名单、确定性 AutoFix 和 Apply 前门禁。
3. **机制级借鉴（Aider / Dataherald / Dify / OpenHands）。** 借鉴补丁诊断与撤销边界、按需 Schema linking、类型化产物仓与步骤事件、错误分类与最小工作单元隔离；均不引入其运行时。
4. **页面优化核心能力仍按现有方案实施。** 六个项目均未提供可直接复用的 Monaco Diff、逐块 Accept/Reject、Vue 与数据服务联合暂存事务。
5. **许可证边界。** AI Code Mother 未声明许可证；其余项目复制代码或引入依赖前须复核许可条款。本报告只建议独立实现公开机制。

推荐组合：

> 现有 W0/W1/W2/W3 固定流水线  
> \+ AI Code Mother 的步骤控制与构建门禁思想  
> \+ VTJ 的结构化校验与确定性修复思想  
> \+ Aider 的补丁诊断与编辑批次边界  
> \+ Dataherald 的 Schema linking 组织方式  
> \+ Dify 的类型化产物与步骤事件模型  
> \+ OpenHands 的错误分类与工作单元隔离  
> \+ 现有 Monaco / Diff / 暂存方案

## 4. 目标能力基线

### 4.1 AI 一键编写

平台目标不是生成任意 Vue 项目，而是生成符合低代码领域协议的受控产物：

1. W0：结构化输入和白名单注入；
2. W1：生成 `mapping_json` 并校验表、字段、组件和服务数量；
3. W2：生成数据服务并校验服务码、SQL 和返回契约；
4. W3：生成 Vue SFC，并执行静态规则、编译门禁和自动修复；
5. 全链路保存 traceId、模型版本、提示词版本、校验结果和重试记录。

### 4.2 页面优化

平台目标是建立可审阅、可回滚的人机协作闭环：

- Monaco Editor 编辑；
- AI 修改前后 Diff；
- Accept/Reject 后才正式采纳；
- session 级与轮次级备份；
- 编译错误一键回灌；
- 目标态下 Vue 与数据服务组成同一变更批次。

以上领域能力是评价全部对标项目的基准，而不是以通用代码生成或开放式 Agent 能力代替。

## 5. AI Code Mother 源码分析

### 5.1 总体结构

AI Code Mother 采用 Spring Boot 后端和 Vue 前端，包含：

- LangChain4j 模型与工具调用；
- LangGraph4j 工作流；
- HTML、多文件和 Vue 工程生成；
- SSE 进度输出；
- ESLint 工具和 Vue 构建器；
- 应用版本保存与回滚；
- 模型配置、监控、积分和用户体系。

其技术栈与现有平台接近，但业务目标是“一句话生成通用网站”，不是生成受低代码元数据和数据服务约束的页面。

### 5.2 可参考模块

#### 5.2.1 计划与生成分离

源码位置：

- `src/main/java/com/spring/aicodemother/service/AiPlanningService.java`

实现特点：

- 使用较轻量模型生成开发计划；
- 规划阶段不注册写文件工具；
- 输出需求分析、技术选型、目录结构和开发步骤；
- 用户确认后再进入代码生成阶段。

可借鉴点：

- W0/W1 可采用“低成本规划模型 + 明确确认点”；
- 规划阶段只能输出结构化候选，不应拥有落库或写数据服务权限；
- 生成阶段必须消费确认后的稳定结构，而不是重新猜测用户意图。

限制：

- 该项目主要通过自然语言提示和确认语句驱动状态；
- 现有平台应使用显式状态枚举和协议字段，不能依赖“请确认”“是否可以”等关键词判断。

#### 5.2.2 固定工作流和条件回路

源码位置：

- `src/main/java/com/spring/aicodemother/langgraph4j/CodeGenWorkflow.java`

工作流大致为：

```text
收集素材 → 增强提示词 → 类型路由 → 生成代码 → 质量检查
                                              │
                                不通过 ────────┘
                                通过 → 构建或结束
```

可借鉴点：

- 每个步骤使用独立输入输出；
- 质检失败回到生成步骤；
- SSE 输出步骤完成事件；
- 工作流状态集中保存。

不建议直接引入 LangGraph4j。现有 W1/W2/W3 顺序固定，使用普通 Java `StepService`、状态枚举和显式重试计数即可，依赖更少且更容易处理事务。

#### 5.2.3 Vue 构建结果与超时控制

源码位置：

- `src/main/java/com/spring/aicodemother/core/build/VueProjectBuilder.java`
- `src/main/java/com/spring/aicodemother/core/build/BuildResult.java`

实现特点：

- 执行 `npm install` 和 `npm run build`；
- 分别收集 stdout、stderr 和退出码；
- 设置安装、构建超时；
- 超时后强制结束进程；
- 验证 `dist` 是否生成。

可借鉴点：

- 为 `lowcode-build-service` 定义统一的结构化返回值；
- 区分环境失败、依赖安装失败、语法失败和超时；
- 只将错误摘要、文件位置和相关片段回灌给模型；
- 把构建结果作为硬门禁，而不是日志提示。

需要改进之处：

- 生产环境不应为每次生成执行不受约束的 `npm install`；
- 应使用预置依赖、锁文件、缓存和隔离容器；
- 命令执行权限、资源配额和网络访问必须受控。

#### 5.2.4 ESLint 错误压缩

源码位置：

- `src/main/java/com/spring/aicodemother/ai/tools/CodeValidationTool.java`

实现特点：

- 执行 ESLint JSON 输出；
- 只保留 error 级别；
- 格式化为“相对路径:行:列 - 消息（规则）”；
- 最多向模型展示 10 条错误。

可借鉴点：

- 错误回灌必须有数量和长度上限；
- 错误需要机器可读路径和位置；
- 应优先回灌直接阻塞编译的错误。

需要改进之处：

- 该工具可能动态修改 `package.json` 并安装 ESLint，不适合生产生成主链路；
- 是否调用工具可能由模型决定，不能作为确定性的质量门禁；
- 现有平台应由 Java 流水线强制调用构建服务。

#### 5.2.5 应用版本保存与回滚

源码位置：

- `src/main/java/com/spring/aicodemother/service/impl/AppVersionServiceImpl.java`

实现特点：

- 将代码目录递归打包为 JSON；
- 优先保存到对象存储，失败时可回退到数据库；
- 按应用维护递增版本号；
- 回滚时恢复整个代码目录。

适用价值：

- 可参考应用发布版本和长期历史快照；
- 可参考对象存储与数据库元数据分离。

不适合直接用于页面优化暂存：

- 整目录快照粒度过大；
- 不包含数据服务事务；
- 没有轮次级 Accept/Reject；
- 不解决并发更新和乐观锁问题。

### 5.3 不应照搬的实现

1. `GenerationValidationServiceImpl` 使用自然语言短语推测“是否等待确认”，协议不稳定；
2. `CodeQualityCheckNode` 主要调用模型评价代码质量，异常时可直接视为通过，不应成为生产硬门禁；
3. `RetryOutputGuardrail` 只检查空响应、长度和敏感词，不能替代领域校验器；
4. 开放式工具调用可能改变执行顺序或遗漏校验步骤；
5. 仓库未声明许可证，不能直接复制实现。

## 6. VTJ 源码分析

### 6.1 总体结构

VTJ 是由多个 TypeScript 包组成的 Vue 3 低代码平台，核心模块包括：

- `@vtj/core`：项目、页面、区块和物料模型；
- `@vtj/parser`：Vue SFC 到 DSL 的解析及校验；
- `@vtj/coder`：DSL 到 Vue 代码的生成；
- `@vtj/renderer`：DSL 运行时渲染；
- `@vtj/designer`：设计器、AI 侧栏和应用动作；
- `@vtj/materials`：物料描述和组件集合。

VTJ 最有价值的部分不是模型接入，而是结构化中间表示、双向转换和确定性校验。

### 6.2 可参考模块

#### 6.2.1 DSL 到 Vue 的确定性生成

源码位置：

- `packages/coder/src/generator.ts`
- `packages/coder/src/collecter.ts`
- `packages/coder/src/parser/`
- `packages/coder/src/templates.ts`

处理流程：

```text
DSL → Collecter 预处理 → Parser 提取 token → 模板编译 → 格式化 → Vue SFC
```

可借鉴点：

- 将结构化规划和代码生成分离；
- 能由规则生成的代码不再交给模型自由发挥；
- 物料、依赖、模板和格式化器显式参与生成；
- 生成失败可定位到 DSL、物料或模板阶段。

对现有平台的长期启示：

- W1 的 `mapping_json` 可以逐步成为稳定中间表示；
- W3 可优先使用模板生成标准页面骨架；
- 模型只补充复杂业务片段或受限表达式；
- 这样能降低格式漂移、无关改动和 Token 消耗。

不建议直接使用 `@vtj/coder`，因为 VTJ 的 BlockSchema、组件物料和 setup 模板与现有 `lc-*` 组件协议不同。

#### 6.2.2 Vue 到 DSL 的解析

源码位置：

- `packages/parser/src/vue/`
- `packages/parser/src/shared/`

可借鉴点：

- 使用 AST/SFC 解析器理解 Vue，而不是只使用正则；
- 将 template、script、style 分别解析；
- 解析错误返回结构化错误集合；
- 可用于校验 AI 输出是否仍可映射回平台结构。

适用边界：

- 不是所有手写 Vue 都能无损转换为低代码 DSL；
- 现有平台应先定义“可转换子集”，而不是承诺任意 SFC 双向无损；
- 原生代码块应保留逃生舱机制。

#### 6.2.3 组件校验器

源码位置：

- `packages/parser/src/tools/validator.ts`

校验内容包括：

- Vue SFC 是否完整；
- script 是否能解析；
- setup 是否符合模板结构；
- 是否存在省略代码的注释；
- 图标是否来自白名单。

可借鉴点：

- 统一返回 `valid + errors[] + 非法项集合`；
- 组件白名单必须在平台代码中执行；
- 校验器应明确区分语法错误、结构错误和领域错误；
- W1、W2、W3 可以共用统一 `StepResult<T>` 外壳。

#### 6.2.4 确定性自动修复

源码位置：

- `packages/parser/src/tools/fixer.ts`

实现特点：

- 非法图标替换为默认合法图标；
- 修正状态变量前缀；
- 使用 AST 修改 import 和 setup 返回值；
- 不需要再次调用模型。

可借鉴点：

- 简单、确定、无歧义的问题优先规则修复；
- 规则修复后重新执行校验；
- 只有规则无法解决时才进入 AI 回灌；
- 每次修复应记录修改项，避免静默改变语义。

现有平台可优先自动修复：

- 非法或废弃组件名；
- 可确定替换的 import；
- 固定格式的服务码调用；
- 缺失的标准属性或空结构；
- 代码格式和部分模板约束。

SQL、字段映射和业务查询语义不应自动猜测修复。

#### 6.2.5 AI 生成、校验和应用闭环

源码位置：

- `packages/designer/src/components/hooks/useAI.ts`
- `packages/designer/src/components/widgets/ai/detail.vue`

处理流程：

1. 收集当前项目 DSL、页面 DSL 和 Vue 源码；
2. 通过 SSE 接收模型输出；
3. 从 Markdown 中提取 Vue SFC；
4. 调用 Vue→DSL 解析；
5. 解析失败时保存错误并提供修复入口；
6. 只有存在合法 DSL 时才执行 `engine.applyAI()`。

可借鉴点：

- AI 结果先形成候选，不直接写入正式页面；
- Apply 前必须经过机器校验；
- 校验错误可以一键填入下一轮需求；
- Vue 和 DSL 可并列展示，便于定位模型输出问题；
- 会话状态与页面文件绑定。

### 6.3 与页面优化方案的差距

VTJ 的 `applyAI()` 是整体应用候选 DSL，不等于现有方案要求的变更审阅：

- 未发现 Monaco Diff Editor 集成；
- 未发现逐 hunk Accept/Reject；
- 未提供 Vue 与数据服务联合暂存；
- 未提供数据库写入的事务回滚；
- 未解决数据服务并发覆盖和乐观锁。

因此，VTJ 适合作为“生成结果解析和 Apply 门禁”参考，不是页面优化 IDE 方案的替代实现。

## 7. 其他机制级对标项目

### 7.1 总体判断

四个项目均有可借鉴点，但现有平台已经实现了其中部分核心机制：

| 项目 | 主要对标能力 | 现有基础 | 真正增量 |
|---|---|---|---|
| Aider | SEARCH/REPLACE、Diff、Undo | `PageOptimizePatchApplier` 已支持多格式解析和三级匹配 | 最近似片段诊断、编辑批次和可撤销记录 |
| Dataherald | Schema linking、SQL 校验、错误恢复 | `LowcodeSqlHelper` 已具备白名单、AutoFix 和 EXPLAIN | 按需 Schema 检索、Golden SQL、单服务隔离 |
| Dify | 变量池、节点事件、SSE | 已有 `LowcodeConversionContext` 和文本进度事件 | 类型化中间产物、结构化步骤事件、事件可靠性 |
| OpenHands | Action/Observation、错误分类 | 各 StepService 已有步骤内重试 | 可恢复/致命错误分层、最小工作单元隔离 |

因此应采用“对照现有实现补缺口”，而不是复制四套框架。

### 7.2 Aider：补丁容错与撤销边界

Aider 的 diff edit format 使用带文件路径的 SEARCH/REPLACE 块，只返回发生变化的局部内容。其 `editblock_coder.py` 中 `replace_most_similar_chunk()` 按“精确或空白差异匹配、去除模型多写的首个空行、省略号处理”等顺序尝试应用。

现有 `PageOptimizePatchApplier` 已覆盖：

- 标准、分行、宽松和尾部四类定界符；
- HTML 转义、全角字符、Markdown 围栏和换行归一化；
- 正则失败后的锚点切分；
- 精确匹配、统一换行匹配、忽略行尾空白匹配；
- 多补丁逐条应用，单块失败不回滚已成功块；
- 解析失败的分阶段诊断。

需要纠正一个容易误读的点：Aider 源码中保留了编辑距离近似匹配函数，但在检查到的实现中，相关调用位于提前 `return` 之后，测试也标注 fuzzy logic disabled。不能把“自动模糊替换”描述为当前稳定主路径。

推荐只增加以下能力：

1. **最近似片段仅用于诊断。** SEARCH 未命中时，计算源码中最接近的候选片段，把相似度和上下文回灌给模型；不得直接自动替换，避免误改相似区块。
2. **补丁身份信息。** 每个补丁记录 `patchId`、文件、原文摘要、应用顺序、匹配模式和结果。
3. **编辑批次撤销。** Aider 通过每次编辑生成 Git 提交并用 `/undo` 回退。平台服务端不必直接操作 Git，可将同一思想映射为 session/轮次快照和变更批次。
4. **文件级 Diff 聚合。** 多个补丁先应用到候选源码，再生成一次文件级 Diff；Accept 前不写正式源码。

不建议：

- 以低阈值模糊匹配自动修改源码；
- 为页面在线编辑引入服务器 Git 仓库；
- 将“部分补丁应用成功”直接等同于整个页面优化成功，仍需经过编译和规则门禁。

### 7.3 Dataherald：Schema linking 与 SQL 恢复管线

Dataherald 将数据库连接、Schema 扫描、上下文检索、SQL 生成、执行验证和错误恢复组合为 Text-to-SQL 管线，并通过 `AGENT_MAX_ITERATIONS`、执行超时和返回行数上限控制开放式迭代。其发布记录还体现了中间步骤流、Golden SQL 和无效 SQL 拒绝。

现有 `LowcodeSqlHelper` 已具备更贴合业务的能力：

- 从低代码模型注册表加载物理表和字段；
- 自动纠正臆造表名和部分确定性错误；
- 校验表、列、占位符、危险语句、时间函数和括号；
- 使用 `EXPLAIN` 做 dry-run；
- 将数据库原始错误和字段候选压缩为可操作反馈；
- 在 `LowcodeWriteSqlStepService` 内执行有界回灌重试。

真正值得补充的是：

1. **按需 Schema linking。** 从 W1 已确认的表、页面主表、关联外键和用户需求中选出最相关表列，避免把全量附录 B 注入每次请求。检索结果仍必须是注册白名单的子集。
2. **Golden SQL 样本库（核心闭环已完成，运营积累待启动）。** 保存人工确认且校验通过的 SQL，按主表 + 方言 + Schema 指纹精确匹配后检索少量样本注入 W2。
   - **已完成：** `ai_sql_gen_log` 扩展 `review_status` / `review_by` / `review_time` / `db_dialect` / `schema_fingerprint`；W2 写入默认 `pending` 并填充方言与稳定指纹；仅 `review_status=accepted` 且 `final_pass=1`、`retry_count<=1`、指纹非空可检索；Java 侧 SQL 归一化去重后最多 2 条；脱敏与防提示注入后追加只读参考节；查询失败静默降级。
   - **审核模型：** 不把 `final_pass=1` 自动当 Golden。研发通过 Service `updateReviewStatus`（或 DB）将候选标为 `accepted`/`rejected`；页面仅提供日志查看，不提供采纳/拒绝操作接口。
   - **稳定运行后仍待：** 真实样本积累、线上质量指标对比；勿虚报已有真实样本或质量提升。报告旧文「S2 注入」指独立静态转动态流水线（尚未立项落地），当前活跃 W2 已完成 Golden 注入，不必为该条目单独开工。
   - **边界约束：** 必须脱敏，并绑定数据库方言与 Schema 指纹；Golden 仅为示例，仍须过白名单/契约/EXPLAIN。
3. **单服务工作单元。** 将每个 `serviceCode` 的 SQL 生成、AutoFix、校验、重试和结果独立记录，避免一个统计服务失败后重跑全部 W2。
4. **中间产物可观测。** 记录 schema 候选、最终选中表列、原始 SQL、AutoFix 变更、EXPLAIN 结果和重试原因。

边界：

- Schema 检索只缩小提示词上下文，不能替代白名单硬校验；
- Golden SQL 必须脱敏并绑定数据库方言和 Schema 指纹；
- Golden SQL 核心检索/注入已落地，但样本审核与线上指标仍待运行，勿虚报质量收益；
- Dataherald 最近公开发行版集中在 2024 年，应视为设计参考，不作为新增生产运行时；
- 不能把通用 Agent 的多轮执行替代现有确定性 `validateSql()`。

### 7.4 Dify：类型化变量池与结构化步骤事件

Dify 工作流通过 VariablePool 保存节点输入、输出、系统变量和环境变量，下游节点通过变量选择器读取中间产物；流式接口发送 `workflow_started`、`node_started`、`node_finished` 等事件，并携带节点输入输出、状态、耗时和 Token 等元数据。

现有平台已有 SSE 和 `LowcodeConversionContext`，但部分步骤仍以长字符串传递产物，例如 W1 结果整体替换进 W2 Prompt。建议补充：

1. **类型化产物仓。**

```text
ArtifactStore
  ├─ W0Input
  ├─ MappingPlan
  ├─ Map<serviceCode, SqlArtifact>
  ├─ VueArtifact
  └─ ValidationReport
```

2. **统一步骤结果。**

```text
StepResult<T>
  ├─ stepId / status / attempt
  ├─ output
  ├─ errors / warnings
  ├─ startedAt / finishedAt
  └─ model / promptVersion / tokenUsage
```

3. **结构化 SSE 事件。** 使用 `pipeline_started`、`step_started`、`step_retrying`、`step_succeeded`、`step_failed`、`pipeline_finished`，并携带 `traceId`、`stepId`、`attempt`、`elapsedMs` 和可展示摘要。
4. **前端状态由事件字段驱动。** 进度文本只用于展示，不能作为状态判断依据。

Dify 也提供了反向教训：工作进程通过 Redis Pub/Sub 发布事件时，订阅建立前的事件可能丢失。现有平台若仍由同一请求直接写 `SseEmitter`，无需复制其分布式架构；如未来拆分异步 Worker，应使用带序号、可重放的持久事件或 Redis Streams，而不是只依赖易丢失的 Pub/Sub。

不建议引入 Dify 的 Python 工作流运行时。W0/W1/W2/W3 是固定领域流程，Java 类型化上下文已足够。

### 7.5 OpenHands：错误分类与最小工作单元隔离

“OpenHands 按任务粒度独立重试”需要更准确地表述。其关键模式是 Action→Observation 事件流：

- Agent 行为错误或不支持的动作可转换为 `ErrorObservation`，反馈给 Agent 后继续；
- 环境或运行时致命问题抛出异常并停止循环；
- 部分运行时断连场景可限定次数恢复，并在成功后重置计数；
- 工作区状态尽量保留，使恢复不必从零开始。

可借鉴的是错误分类和进度保留，而不是开放式 Agent Loop：

1. **错误类型。** 至少区分 `VALIDATION_ERROR`、`RETRYABLE_MODEL_ERROR`、`RETRYABLE_RUNTIME_ERROR`、`USER_ACTION_REQUIRED`、`FATAL_ERROR`。
2. **最小工作单元。** 页面优化以单个 Patch 为执行单元，W2 以单个 `serviceCode` 为执行单元，W3 以单次候选版本为执行单元。
3. **成功结果复用。** 重试时复用已通过且输入摘要未变化的产物；输入依赖发生变化时必须使下游缓存失效。
4. **有限降级。** 非核心统计区块失败时可以保留其他候选并提示用户；主页面、关键数据服务或契约失败时不得静默降级。
5. **致命错误快速失败。** 鉴权、配额、构建环境不可用和数据库连接失败不应反复调用模型。

现有各 StepService 已实现步骤内重试，单 `serviceCode` 和单 Patch 的错误隔离也已落地；下一步仅需补充并验证跨服务输入变化后的依赖失效规则。

### 7.6 机制吸收优先级

| 优先级 | 机制 | 原因 |
|---|---|---|
| P0 | Dify 式 `StepResult<T>`、ArtifactStore、结构化步骤事件 | 同时解决产物传递、状态管理和审计 |
| P0 | OpenHands 式错误分类、单服务/单补丁隔离 | 避免无效全批重跑，提高失败可诊断性 |
| P1 | Aider 式最近似片段诊断和编辑批次撤销 | 提升补丁修复率和页面优化可控性 |
| P1 | Dataherald 式按需 Schema linking | 白名单较大时降低 Token 和噪声 |
| P0（剩余项） | Golden SQL 样本运营与质量基线 | 🟡 机制与遥测已完成；待真实样本积累与按 model/prompt_version 聚合对比 |
| P1（代码已完成） | 产物输入指纹与依赖失效 | ✅ 按服务指纹复用；确认后重校验；W3 缓存命中仍重跑门禁 |
| P1（实验基建已完成） | 确定性模板出码对照 | 🟡 默认关闭实验服务已落地；真实 10 页对照达标前不接生产 |

## 8. 能力匹配对比

> **读表说明：** 本表只做 **引擎级** 对比（AI Code Mother / VTJ）。Aider、Dataherald、Dify、OpenHands 的机制级对照见 §7；表末四行仅标注“现有方案应采用的实现”，不表示这两列引擎具备对等能力。

| 目标能力 | AI Code Mother | VTJ | 现有方案应采用的实现 |
|---|---|---|---|
| Spring Boot 固定流水线 | 有工作流参考 | 无 | 保留 Java W0/W1/W2/W3 |
| 结构化中间表示 | 较弱 | 强，BlockSchema/DSL | 强化现有 `mapping_json` |
| Vue→DSL | 无完整低代码转换 | 有 | 借鉴 AST 思想，按现有协议独立实现 |
| DSL→Vue | 通用模型生成 | 有确定性生成器 | 长期引入模板化出码 |
| 组件白名单 | 弱 | 有 | 平台领域校验器 |
| 表/字段白名单 | 无 | 无 | 平台领域校验器 |
| SQL 与接口契约校验 | 无 | 无 | 平台 W2 硬门禁 |
| ESLint/构建 | 有 | 有语法校验与工程工具链 | 使用 `lowcode-build-service` |
| 确定性 AutoFix | 弱 | 有 | 规则修复优先，AI 修复兜底 |
| 有界回灌重试 | 有循环思想，边界需补强 | 前端可再次修复 | Java 显式重试计数 |
| SSE 进度 | 有 | 有 | 保留现有 SSE，增加步骤事件 |
| 版本回滚 | 整项目版本 | 设计器历史能力 | 页面 session/轮次备份 + 发布版本 |
| Monaco Diff | 无 | 无 | 按现有 IDE 方案实现 |
| Accept/Reject | 无逐块审阅 | 仅整体 Apply | Monaco Diff + 暂存区 |
| 数据服务事务 | 无 | 无 | 服务端草稿/变更批次 |
| 补丁容错与撤销 | 无 | 无 | 保留现有实现，借鉴 Aider 的诊断和编辑批次 |
| Schema linking | 无 | 无 | 保留白名单硬校验，借鉴 Dataherald 的按需检索 |
| 类型化产物传递 | 较弱 | DSL 较强 | 借鉴 Dify VariablePool，使用 Java ArtifactStore |
| 错误分类与隔离 | 较弱 | 前端错误状态 | 借鉴 OpenHands，细化到服务/补丁工作单元 |

## 9. 推荐目标架构

```mermaid
flowchart TD
  UI[Web IDE<br/>Monaco + Diff + AI 侧栏] --> API[Spring Boot AI API]

  API --> EVENT[结构化步骤事件<br/>traceId + stepId + attempt]
  API --> STORE[类型化产物仓<br/>ArtifactStore]
  API --> W0[W0 输入规范化]
  W0 --> W1[W1 mapping_json]
  W1 --> V1[Schema/表/字段/组件白名单]
  V1 -->|失败，结构化回灌| W1

  V1 -->|通过| W2[W2 按 serviceCode 生成 SQL]
  W2 --> V2[Schema linking + AutoFix<br/>服务码/SQL/返回契约]
  V2 -->|单服务失败，结构化回灌| W2

  V2 -->|通过| W3[W3 Vue SFC]
  W3 --> PATCH[SEARCH/REPLACE 候选<br/>补丁诊断与批次]
  PATCH --> FIX[确定性规则修复]
  FIX --> BUILD[静态规则 + 编译门禁]
  BUILD -->|可修复且未超限| W3
  BUILD -->|通过| STAGE[Vue + 数据服务变更批次]

  STAGE --> REVIEW[Diff 审阅]
  REVIEW -->|Accept| COMMIT[事务提交]
  REVIEW -->|Reject| DISCARD[丢弃候选并恢复]
```

架构原则：

1. 控制流由 Java 决定，模型不能跳过 W1/W2/W3；
2. 硬校验由平台代码执行，不依赖提示词自觉；
3. 确定性修复优先，模型修复有次数上限；
4. 候选产物进入暂存区后才允许用户审阅；
5. Accept 前不应产生不可回滚的正式数据服务写入；
6. 所有步骤通过 `StepResult<T>` 记录 traceId、输入摘要、模型、提示词、耗时、Token、校验和重试信息；
7. 重试粒度优先细化到单服务和单补丁，复用未受影响的成功产物；
8. 结构化事件必须带顺序号；异步化后应支持断线重放。

## 10. 可复用性分级

### 10.1 可直接参考接口形态

- `BuildResult`：成功状态、退出码、stdout、stderr、错误分类；
- `ValidationResult`：`valid`、错误集合、非法项集合；
- SSE 步骤事件：开始、完成、失败、重试；
- AI 候选解析失败后不执行 Apply；
- 确定性修复后重新校验。
- Aider 的 SEARCH/REPLACE edit format 和 Git 撤销边界；
- Dataherald 的 Schema linking 与 Golden SQL 组织方式；
- Dify 的 VariablePool 和节点事件字段；
- OpenHands 的 ErrorObservation/致命异常分类。

“直接参考”指接口设计和行为模式，不代表复制源码。

### 10.2 应独立实现

- `StepResult<T>` 和步骤状态机；
- `mapping_json` Schema 校验；
- 表、字段、组件、路由和服务码白名单；
- SQL AST 安全检查；
- W1/W2 返回契约一致性；
- `lc-*` 组件和平台调用边界规则；
- Vue 与数据服务统一变更批次；
- Monaco Diff 与 Accept/Reject。
- `ArtifactStore`、结构化 SSE 事件和事件序号；
- 单 `serviceCode`、单 Patch 工作单元及依赖失效规则；
- 最近似源码片段诊断。

### 10.3 不建议引入

- 完整 VTJ DSL、渲染器和设计器；
- AI Code Mother 的积分、用户、部署和通用网站生成体系；
- LangGraph4j 作为固定流水线的必要依赖；
- 模型自主决定是否调用校验工具；
- 基于自然语言关键词的流程状态识别；
- 每次生成动态安装 npm 依赖。
- Aider 的 Git 运行模式；
- Dataherald 的通用 SQL Agent 运行时；
- Dify 的 Python 图工作流与分布式任务基础设施；
- OpenHands 的自主 Agent Loop 和沙箱运行时。

## 11. 分阶段实施建议

### 阶段一：结构化校验闭环（分两拍）

#### 阶段 1a：W1 硬校验与 `StepResult`（1—2 天）✅ 已完成

目标：

- [x] 完成 W1 `<mapping_json>` 解析；
- [x] 完成必填结构、表、字段、组件白名单及服务数量校验；
- [x] 返回统一 `StepResult<MappingPlan>`；
- [x] 校验失败生成结构化回灌信息；
- [x] 设置 W1 最大重试次数。

> 实施说明：当前采用 Java 领域规则完成必填结构和白名单硬校验，尚未引入独立 JSON Schema 引擎。

借鉴来源：

- VTJ `ComponentValidator` 的返回结构；
- AI Code Mother 的错误数量压缩思路。

#### 阶段 1b：产物仓与结构化 SSE（可与 1a 并行，约 1—2 天）✅ 已完成

目标：

- [x] 增加 Java `ArtifactStore`，按类型保存 W0/W1/W2/W3 产物；
- [x] SSE 改为结构化步骤事件并加入事件序号；
- [x] 前端进度改为由事件字段驱动，文本仅作展示。

借鉴来源：

- Dify VariablePool 和节点事件模型。

> 说明：不要把 1a 与 1b 强行压进同一“1—2 天”里程碑。1a 是质量门禁主路径，优先合入；1b 可并行，但不阻塞 W1 硬校验上线。

### 阶段二：W3 规则修复与构建门禁（2—4 天）✅ 已完成

目标：

- [x] 新增 W3 静态规则扫描；
- [x] 对无歧义问题进行确定性 AutoFix；
- [x] 接入 `lowcode-build-service`；
- [x] 将编译错误压缩为文件、行列和摘要；
- [x] 最多执行两轮 AI 修复；
- [x] 超限后保留候选和完整错误供人工处理；
- [x] SEARCH 未命中时返回最近似片段诊断，但不自动模糊替换。

借鉴来源：

- VTJ `AutoFixer`；
- AI Code Mother `VueProjectBuilder`、`BuildResult` 和 ESLint 错误格式；
- Aider 的 edit block 解析和编辑批次边界。

### 阶段三：W2 SQL 与契约门禁（4—7 天）✅ 已完成

目标：

- [x] 服务码与 W1 规划完全一致；
- [x] SQL 表和字段必须来自白名单；
- [x] 禁止危险语句；
- [x] 返回字段满足 W1 页面数据契约；
- [x] 按 `serviceCode` 独立校验、重试并复用未受影响的成功产物；
- [x] 白名单较大时按需选择相关 Schema；
- [x] 数据服务先保存为草稿，不直接进入正式表。

> 实施说明：W2 已通过 `SqlArtifact` 接入 `ArtifactStore`；失败回灌仅针对未通过的 `serviceCode`。W2 Prompt 在 `schemaLinkingEnabled=true`（默认）时按 W1 mapping 表集合缩小附录 B。页面优化路径写入 `sys_lc_data_service_draft`，经用户 Accept 合并正式表。一键编写路径已对齐：W2 生成阶段只写草稿，W0–W3 全部门禁通过后由服务层自动 Accept（非人工审阅）合并正式表；任一步失败/取消清理 pending 草稿。

#### 数据服务草稿技术债说明

**现状**：页面优化与一键编写均先写草稿表 `sys_lc_data_service_draft`，不再在生成阶段直写正式表。

| 路径 | 生成阶段 | 提交时点 | 语义 |
|------|---------|---------|------|
| **页面优化** | `saveDraftsFromAiOutput(..., batchId)` 写 pending | 用户 `POST /ai/page/optimize/accept`（必带 `batchId`） | 人工审阅；Vue + 当前批次草稿同一事务；Diff 看板 `GET .../draft-diffs` |
| **一键编写** | `saveDrafts`（insertOnly，`batchId=sessionId`）写 pending；任一非合法跳过项失败则整批失败 | W0–W3 门禁全部通过后 `LowcodeWriteFinalCommitService.commit`（显式 batch Accept） | **自动接受**（非人工审阅）；Vue 保存 + 草稿 Accept + 测试版本数据库记录同一事务，失败发 error，不发 success |

| 阶段 | 数据服务写入行为 | 用户可感知 |
|------|---------------|-----------|
| ~~第一期过渡~~ | ~~直接写正式表~~ | ~~存在脏数据窗口~~ |
| **阶段三（已落地）** | AI 生成结果写入草稿表；Accept 后合并正式表；Reject 标记 rejected（保留历史） | 无脏数据 |
| **阶段四** | Accept 同一事务保存 Vue + 合并草稿；编译错误一键带入；逐 Patch 状态看板 | Vue 与草稿原子提交；审阅可观测 |
| **一键编写对齐（已落地）** | W2 只写草稿；成功后自动 Accept；失败/取消将 pending 标 rejected；任意应写项失败、非空候选零写入或待提交草稿零提交均硬失败（全量正式表已存在除外） | 无正式脏数据；提交失败不显示成功 |
| **草稿多版本 / Diff 看板（已落地）** | `batch_id` 批次隔离；同 session+page+code 递增 `version_no`；同 session+page+batch+code 重试幂等；`base_json`/`draft_json` 稳定 Diff（modify 缺 `base_json`/`customSql` 时回退 `origin_sql`）；`GET /ai/page/optimize/draft-diffs`；前端侧栏读草稿 Diff；**仅 DS 变更可审阅**（Vue 未变但已写 pending 草稿时后端仍发 `success`+`vueUnchanged`） | Accept/Reject **常规必带 batchId**；结束会话可显式 `rejectAllPending=true` |
| 完整态残余 | 远端 HTTP 构建已改为不可变 artifact + 事务回滚精确 DELETE（失败入补偿表）；草稿并发有唯一约束 + `updatePendingById` + 真实 MySQL 测试；Diff/Accept/Reject 已做 session-owner 资源级鉴权 | 本地数据库可整单回滚；补偿清理需调用 `retryPendingCleanups` |

**草稿表 Schema**：见 [`sql/sys_lc_data_service_draft.sql`](../sql/sys_lc_data_service_draft.sql)（含 `batch_id` / `version_no` / `base_json` / `draft_json` / 生成列 `pending_uniq=session#page#batch#code`）。增量：[`sql/sys_lc_data_service_draft_alter_multiversion.sql`](../sql/sys_lc_data_service_draft_alter_multiversion.sql)；若已装旧版 `batch#code` 唯一键，再执行 [`sql/sys_lc_data_service_draft_alter_pending_scope.sql`](../sql/sys_lc_data_service_draft_alter_pending_scope.sql)（**MySQL 8.0+**）。

**方案 SQL 汇总**：部署请优先使用 [`sql/ai_lowcode_solution_all_in_one.sql`](../sql/ai_lowcode_solution_all_in_one.sql)（含 Golden/质量遥测/草稿/会话归属/构建补偿清理及菜单；全新安装执行「一」段，存量按「二」段按需升级）。

**迁移说明**：
- 页面优化：每轮 submit 稳定 `batchId`（重试用、下轮新建）→ `saveDraftsFromAiOutput(..., batchId)` → Accept/Reject **常规必带 `batchId`**（缺省拒绝，防误操作其他轮次；结束会话显式 `rejectAllPending=true` 例外）；Diff before 优先 `base_json`，必要时 `origin_sql` 回退；不再用正式表当 before。
- 一键编写：显式 `batchId = sessionId` → `saveDraftsFromServices(..., insertOnly=true)` → W3 只产出通过最终 dry-run 的 `VueArtifact`，不落库 → `LowcodeWriteFinalCommitService.commit` 按 `saveSource`、`acceptDrafts(sessionId as batchId)`、`publishVersion` 顺序提交。三者数据库写入加入同一外层事务；`publishVersion` 内同步 HTTP 构建不可回滚。失败/取消经 `rejectDrafts` 标记 rejected。同 session+page+batch+code 经 `upsertPending` 幂等（唯一索引 `uk_draft_pending_scope`）；重试耗尽抛异常。
- 共用能力抽在 `PageOptimizeDataServicePersister.saveDraftsFromServices` / `acceptDrafts` / `rejectDrafts` / `listDraftDiffs`（类名暂未改，保持页面优化兼容）。
### 阶段四：页面优化审阅闭环（4—5 天起）✅ 已完成

目标与进度：

- [x] Monaco 普通编辑与 Diff 模式互斥（前端已落地）；
- [x] AI 结果只进入 Vue 暂存区（前端已落地）；
- [x] 支持 Accept/Reject 和多轮 session（前端已落地）；
- [x] Accept 与数据服务草稿统一提交（`POST /ai/page/optimize/accept` 携带 `vueSource`，后端单一事务）；
- [x] 编译错误一键带入下一轮修复（`sendErrorToFix` / `sendErrorAndResubmit` 将 `compileCheck.error` 写入 `errorContext` 并随 `/ai/page/optimize` 提交；后端 `PageOptimizePromptHelper.appendErrorContext` 注入提示词）；
- [x] 每个 Patch 记录应用状态看板（结构化 `patch_apply_status` 展示 apply 层；前端用最终 `success`/`error` 更新候选门禁状态 `candidateStatus`；失败不清除已通过候选的 apply 语义）。

实施说明（本轮）：

1. **结构化事件** `type=patch_apply_status`（常量 `PageOptimizePatchApplier.EVENT_PATCH_APPLY_STATUS`），在 TDZ/Vite/语法门禁之前、由 `PageOptimizeController` 通过现有 `LowcodeAgentSseHelper.sendEvent` 推送一次。该事件**当前契约不含** `seq` / `traceId`（页面优化主路径仍以 `progress`/`success`/`error` 文本事件为主；W0–W3 一键编写流水线才有带 `traceId` 与单调序号的结构化步骤事件）。
2. **payload 字段（apply 层）**：`mode`（`patch` | `full_page`）、`total`、`successCount`、`failCount`、`patches[]`（`index` 本轮 1-based、`success`、`searchSummary`、`replaceSummary`、可选 `reason`）；解析失败时可选 `parseError`。摘要经 `safeSummary` 截断，不携带完整源码。
3. **候选门禁层（前端）**：收到 `patch_apply_status` 后 `candidateStatus=pending`；最终 `type=success` → `ready`；最终 `type=error` → `rejected`。两层分离：已应用的 Patch **不会**因门禁失败改判为 apply 失败。UI 分别展示「已应用/未应用」与「待门禁/已通过/被拒绝」。
4. **整页降级**：`mode=full_page` 且 `patches` 为空；判定收紧为 `LowcodeVueTextUtil.looksLikeVueSfc`（围栏清理后须以 `<template` 起始并具备完整闭合，且含完整 script/style 或合法纯 template），避免解释文本误判。
5. **生命周期**：新一轮提交清空；`error` 后保留诊断；Accept 成功 / Reject 完成 / `sessionRound==0` 关闭抽屉时清空；不影响 history diff。
6. **编译错误闭环**：`sendErrorToFix` / `sendErrorAndResubmit` → `errorContext` → 提示词注入，已完整。

VTJ 可参考“合法候选才 Apply”和错误回填，Aider 可参考编辑批次和撤销边界。

### 阶段五：确定性出码 PoC 🟡 实验基建已完成 / 真实对照实验待执行

目标仍是：对标准列表页、带查询条件列表页、单表统计卡片页，用确定性模板生成大部分骨架，模型只补无法模板化的局部，再与纯模型 W3 做量化对照。

#### 已实现（隔离 PoC + 默认关闭实验跑道，未接生产 W3）

- Java 包 `com.huidiandian.ai.service.lowcode.poc.templatecodegen` 及 `experiment` 子包：
  - 消费 W1 `MappingPlan.mappingJson`；**页面种类由 mapping 可证明结构推断**（仅 `lc-list` → 列表；仅 `lc-stats` → 统计；有 `overlay.queryFields` → 带查询列表）；
  - 严格 `checkEligibility`：不合格返回明确原因；INELIGIBLE 不静默回退计入模板组；
  - `stats_interaction` 已拆为 template/script 唯一锚点；局部填充拒绝未知锚点与改动 LC_BLOCK/表名/serviceCode；
  - `TemplateCodegenExperimentService`：同一冻结输入跑 pure_model 与 template_assisted；复用静态校验 + 现有 `/validate`；**不调用 finalCommit**；
  - 五项阈值门禁计算器与报告阈值一致；配置 `huidiandian.agent.template-codegen-experiment.enabled` 默认 `false`。
- 测试：fixture + eligibility + 锚点填充 + 阈值门禁 + 实验服务不触发提交。

#### 未完成（阻塞真实量化结论）

- 未接生产 W3；未采集同组约 10 页纯模型 W3 基线；
- 未跑真实 template_assisted 对照与人工盲审；
- 当前 `/validate` 非完整 Vite build；真实「首轮编译通过率」口径需与实验约定一致后再出结论。

#### PoC 量化终止条件（阈值不改）

只有以下**全部指标**同时满足，才继续扩大模板化范围；**任意一项不满足，停止推进并评审原因**：

| 指标 | 阈值（继续推进需达到） | 对照基准 | 当前状态 |
|------|-----------------------|----------|----------|
| W3 首轮编译通过率 | ≥ 纯模型 W3 **+15 个百分点** | 同组 10 个页面的纯模型生成结果 | 待真实实验 |
| 平均输入 Token | ≤ 纯模型 W3 的 **70%** | 同上 | 待真实实验 |
| 无关代码改动行数 | ≤ 纯模型 W3 的 **50%** | 与基准版本 Git diff 统计 | 待真实实验（PoC 仅有 `lineMultisetDistance` 工具能力） |
| 端到端 P95 耗时 | 不超过纯模型 W3 **+10 秒** | 防止模板编译抵消速度收益 | 待真实实验 |
| 人工验收通过率 | ≥ **80%**（研发验收，不需改动可直接使用） | 同一批 10 个页面样本 | 待真实实验 |

**样本选取要求**：须覆盖三类页面各至少 3 个。现有 9 fixture 仅服务确定性回归，**不得**当作量化对照基线。

**未达标的处置**：记录差距并归档，不强行上线；可降级为 W3 辅助锚点而非完整替代模型出码。

## 12. 验收指标

### 12.1 功能验收

- [x] W1 所有表、字段和组件均通过平台白名单；
- [x] W2 服务码、SQL 和返回字段契约一致；
- [x] W3 在写入/发布前通过静态规则和编译门禁；
- [x] 自动修复和 AI 回灌均有明确次数上限；
- [x] Reject 不改变正式 Vue 源码；
- [x] 目标态下 Reject 同时丢弃数据服务草稿；
- [x] Accept 时 Vue 源码与数据服务草稿同一事务提交（失败整单回滚）；
- [x] W0–W3 一键编写流水线结构化步骤事件携带 `traceId`（持久化回放仍待事件存储支持）；页面优化路径的普通 `progress` 事件当前不含 `seq`/`traceId`；
- [x] W2 单服务失败不会重跑输入未变化且已通过的其他服务；
- [x] SEARCH 失败能返回最近似候选片段，但不会自动模糊应用；
- [x] W0–W3 SSE 步骤事件含单调递增序号，前端按结构化 `stepId`/状态更新；页面优化 Patch 看板按 `patch_apply_status` + 最终 `success`/`error` 的 `type` 更新，不依赖中文 `message`。

### 12.2 质量指标

- W1 JSON 首轮解析通过率；
- W1/W2 白名单违规率；
- W3 首轮和最终编译通过率；
- 平均规则修复次数；
- 平均 AI 回灌次数；
- P50/P95 端到端耗时；
- 平均输入/输出 Token；
- 无关代码改动行数；
- Reject 后残留正式写入数量；
- 按模型和提示词版本统计的回归结果。
- W2 因单服务失败导致的重复生成数量；
- 补丁首次匹配率、诊断后重试匹配率；
- SSE 缺失、重复和乱序事件数量；
- Schema 注入 Token 降幅与 SQL 首轮通过率变化。

## 13. 风险与约束

### 13.1 许可证风险

- VTJ 使用 MIT 许可证，可在遵守许可证和保留版权声明的前提下复用；
- AI Code Mother 的 GitHub 仓库在检查时未声明许可证；
- “源码公开”不等于获得复制、修改和再分发授权；
- 对 AI Code Mother 应仅研究设计，生产代码需独立实现或先获得明确授权。
- Aider、Dataherald、Dify 和 OpenHands 的代码许可、商标及不同版本附加条款必须在实际复制代码或引入依赖前逐项复核；本报告只建议独立实现其公开机制。

### 13.2 技术耦合风险

- 引入 VTJ 核心包会把现有页面模型绑定到其 BlockSchema 和物料系统；
- 引入 LangGraph4j 会增加固定工作流不需要的抽象和运行时依赖；
- 动态 npm 安装会带来供应链、网络、时延和可重复构建问题。
- 引入通用 Agent、图工作流或沙箱运行时会扩大部署、权限和故障面；
- 分布式 SSE 若使用非持久 Pub/Sub，可能发生首事件丢失和前端状态卡死。

### 13.3 质量错觉

- ESLint 通过不代表业务正确；
- Vue 编译通过不代表服务码、SQL 和返回字段正确；
- 模型自评“质量通过”不能替代机器校验；
- 双向转换不能默认覆盖任意手写 Vue，必须定义受支持子集。
- Schema 相似度高不代表表列业务语义正确；
- 单工作单元失败隔离不代表可以忽略跨服务依赖；
- 最近似代码片段只能辅助诊断，不能替代精确匹配门禁。

## 14. 最终决策建议

推荐采用“局部吸收、独立实现、领域门禁优先”的路线：

> 不引入六个对标项目作为生产主链路。AI 一键编写继续使用 Java W0/W1/W2/W3 固定流水线，吸收 AI Code Mother 的步骤控制与构建结果、VTJ 的结构化校验与确定性 AutoFix、Aider 的补丁诊断与撤销边界、Dataherald 的 Schema linking、Dify 的类型化变量池与步骤事件、OpenHands 的错误分类与最小工作单元隔离。页面优化继续按 Monaco Diff、Accept/Reject 和服务端草稿机制实施。

优先级排序：

1. ✅ `StepResult<T>` 与 W1 硬校验（阶段 1a）；
2. ✅ W2 领域硬校验及单服务错误隔离；
3. ✅ ArtifactStore 与结构化步骤事件（阶段 1b，可并行）；
4. ✅ W3 构建门禁和有界回灌；
5. ✅ 页面优化补丁最近似诊断；Vue 暂存与 Diff 审阅（前端已落地）；
6. ✅ 数据服务草稿和 Accept/Reject API（页面优化路径）；
7. ✅ 按需 Schema linking（W2）；
8. ✅ Accept 联合事务（Vue 落库 + 草稿合并原子提交）；
9. ✅ 编译错误一键带入下一轮；逐 Patch 应用状态看板；
10. 🟡 **运营：Golden SQL 样本积累与质量基线对比**（代码与遥测已完成；待真实流量）；
11. 🟡 **实验：确定性模板出码真实对照**（基建默认关闭已完成；达标前不接生产 W3）；
12. ✅ 依赖失效与产物输入指纹；✅ 一键编写草稿对齐；✅ 草稿多版本 + Diff；✅ 资源级鉴权；✅ 不可变构建产物；⬜ 已延后：SSE 重放、`retryPendingCleanups` 定时调度、多模型/Agent/通用 DSL。

决定生成质量的核心仍是平台领域协议和硬校验，而不是更换 Agent 框架或引入完整低代码引擎。

## 15. 参考资料

- [VTJ GitHub 仓库](https://github.com/ChenXiaohui99/vtj)
- [VTJ 官方文档](https://vtj.pro)
- [AI Code Mother GitHub 仓库](https://github.com/vasc-language/ai-code-mother)
- [Aider GitHub 仓库](https://github.com/Aider-AI/aider)
- [Aider Edit formats](https://aider.chat/docs/more/edit-formats.html)
- [Aider Git integration](https://aider.chat/docs/git.html)
- [Dataherald GitHub 仓库](https://github.com/Dataherald/dataherald)
- [Dify GitHub 仓库](https://github.com/langgenius/dify)
- [OpenHands GitHub 仓库](https://github.com/All-Hands-AI/OpenHands)
- [AI 一键编写质量提升方案](./ai_oneclick_write_quality_plan.md)
- [页面优化功能 IDE 级重构方案](./page_optimize_ide_upgrade_plan.md)
- [Pi 与页面优化、一键编写方案整合对比报告](./pi_integration_comparison_report.md)
