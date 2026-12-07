# base-ry — 项目级规范入口

> 由 yubao init 自动生成（基于项目结构扫描）。**此文件由项目维护者自由编辑**——可加团队 / 业务特定规范。

## 与全局 `~/.claude/rules` 的关系

| 文档 | 作用 | 优先级 |
|---|---|---|
| **项目级**（本文件 + `.claude/rules/base.md` + `.claude/rules/arch/*.md`） | 项目架构 / 业务约定 / 当前架构模板 | **冲突时优先**（最贴近项目实际） |
| **全局**（`~/.claude/CLAUDE.md` + `~/.claude/rules/*.md`） | 个人编码习惯 / 通用原则 | 兜底（项目级未覆盖的通用规则） |

**实践约定**：
- 通用安全 / Git 工作流 / TDD 原则：项目级一般不重写，直接继承全局
- 项目特性（架构选型 / 业务约束 / 团队偏好）：项目级补充，全局不感知
- **冲突时**：项目级覆盖全局；如有疑义，**问项目维护者**而不是"按全局习惯来"

## 项目快照

- **架构**：`spring-boot`
- **关键依赖**：base-ry, spring-boot-dependencies, druid-spring-boot-3-starter, yauaa, pagehelper-spring-boot-starter, mybatis-spring-boot-starter, mysql-connector-j, jaxb-api
- **代码规模**：463402 行（1747 个文件）

# 慧点点智能开发平台 (HuiDianDian) - 现代化低代码与 AI 驱动管理平台

`base-ry` (慧点点智能开发平台) 是一个基于 Spring Boot + Vue.js 的现代化管理平台。项目深度集成了低代码生成、工作流引擎、AI 赋能及多业务拓展模块。

---

## 近期演进（git log -n 20）

feat: implement LowCode list runtime factory and UI component for dynamic data management
feat: support custom styles and classes for low-code components and improve LcList slot flexibility
feat: enhance low-code generation rules to allow empty sidebars, update UI components, and add validation tests for stage gates.
fix(related-field): 解决关联字段编辑后列表数据未及时刷新及表关联查询精度问题
feat: implement PageOptimizeResetCorrector and LowcodeSqlHelper to enable automated navigation tree state management and SQL normalization for low-code pages.
feat: implement low-code build service with LLM-powered generation, component synchronization, and page optimization agents
feat(lowCode): enhance LcRelateFormList component and form handling
Merge branch 'dev' of http://47.94.123.229:10101/r/base-ry into dev
feat(lowCode): enhance page optimization and form handling
fix(ai): 统一页面名称生成逻辑
feat(lowCode): add LcFlowChart component and enhance LcForm tabs
Merge branch 'dev' of http://47.94.123.229:10101/r/base-ry into dev
refactor(lowCode): enhance unpack optimization and layout handling
fix(engine): 修复SQL执行引擎中uuid_short函数的处理逻辑
refactor(lowCode): enhance unpack optimization logic and error handling
fix(lowCode): enhance SQL validation by temporarily disabling ONLY_FULL_GROUP_BY
feat(training): add enterprise training management system requirements document and update database character set guidelines
ai一键转换
fix(lowCode): update SQL handling and UI components for multi-application support
Merge branch 'dev' of http://47.94.123.229:10101/r/base-ry into dev

## 项目特定规范

> yubao init 自动填入 brainstorming 引导项；与 superpowers:brainstorming 对话后覆盖。

- **执行模式（subagent / inline / auto）**：[待补] 例：单文件 fix 走 inline，跨模块重构走 subagent
  - 当前配置见 `.claude/settings.json` 的 `yubao.execution.mode`
  - 改档命令：`yubao execution switch --mode <subagent|inline|auto>`
- **响应与思考过程输出语言**：[待补] 例：中文为主；代码 / 路径 / 命令名 / 外部引文保留原文
  - 覆盖范围：agent 可见回答 + 思考过程（thinking / chain-of-thought）— **不可用英文思考再翻译**
  - 全局 `~/.claude/CLAUDE.md` 已约束通用场景；本条为**项目级强化**，冲突时项目级优先
  - 例外：commit message / 代码注释 / 文档标题 / YAML key 仍可用英文（按团队约定）
- **领域术语 / 黑话**：[待补] 例：OT = order ticket，不是 overtime
- **业务规则 / 约束**：[待补] 例：电商业务金额以"分"为单位，存 bigint
- **团队偏好**：[待补] 例：commit message 用 Conventional Commits
- **命名规则 / 项目黑话**：[待补] 例：controller 必须用 `XxxResource`
- **架构特殊点**：[待补] 例：下单 → 库存 → 支付 → 通知
- **测试 / 质量约束**：[待补] 例：集成测试必须跑哪些场景

> 完整 brainstorming 提示见 `.claude/yubao-init-brief.md`。

## 接到新需求后的 6 步工作流

> base.md 必读清单中第 1 步会引用本节。**项目维护者可改写**——但**请保留 6 步结构**以便 base.md 引用稳定。

1. **读规范**：先看本文件 + `arch/<arch-id>.md` 当前架构规范（yubao SessionStart hook 已自动加载）
2. **认范围**：`yubao task claim <branch> --files "<glob>"` 声明要改的文件（避免与他人冲突）
3. **写测试**（TDD 红）：先写一个失败的测试，描述"这次要实现的最小行为"
4. **实现**（TDD 绿）：写最少代码让测试通过；不引入新依赖 / 不做无关重构
5. **重构 + 自测**：去重、改名、跑 `yubao test` + 工具链 lint 全绿
6. **完前自查**：合并前调 `superpowers:verification-before-completion`（Stop hook 强制执行）

跳过任何一步 = 给自己埋坑。

## yubao 提供的自动化

- SessionStart hook 自动加载 `.claude/rules/base.md` + `.claude/rules/arch/<arch-id>.md`
- yubao 5 trigger 写 stdout JSON，agent 看到调 superpowers skill
- 调完 superpowers:test-driven-development 后必须跑 `yubao skill invoked`（Stop hook 守门）
- 完整协议：见 yubao 仓库的 [README.md](https://github.com/zhuzc/yubao/blob/main/README.md)（yubao init 不复制到项目）

## 关键命令速查

- `yubao worktree new <branch>`                隔离任务
- `yubao task claim <branch> --files "<glob>"` 声明任务范围
- `yubao test`                                  跑测试（按 arch 模板指定的命令）
- `yubao merge <branch>`                        合并回主分支
- `yubao doctor`                                自检
- `yubao skill invoked <full-skill> <branch>`   调完 superpowers skill 后写汇报

## 修改本目录的注意

- `.claude/rules/*.md` 自由编辑（项目自己的规范）
- `.claude/settings.json`：hooks / mcpServers / permissions 段由 yubao init 管（agent 被 deny 改）；其他字段可自由编辑
- 改完跑 `yubao doctor` 自检
- 破坏后 yubao 行为可能异常，修复方法：`yubao init` 重新生成

<!-- yubao-generated sha256:dddef2af0071b0e213343541106da4de8c9672ae263abd715d255e7c37c653f9 -->
