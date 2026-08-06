# 项目级通用规范

> yubao 自动加载。请阅读后再开始工作。

## 背景

- yubao init 在项目根生成 `.claude/rules/base.md` + `.claude/rules/arch/<id>.md`
- 本文件是 **跨语言通用原则**；具体语言的命名 / 格式 / 工具链见 `arch/<id>.md`

## 接到新需求后必做的 3 件事

实战项目日常，**别上来就写代码**：

1. **跑前必读**：先看 `.claude/CLAUDE.md` 工作流（6 步）+ `arch/<id>.md` 当前架构规范
2. **认范围**：`yubao task claim <branch> --files "<glob>"` 声明要改的文件范围（避免与他人冲突）
3. **完前自查**：合并前调 `superpowers:verification-before-completion`（Stop hook 强制执行）

## 通用代码原则（适用于所有语言）

- **方法 / 函数职责单一**：一个函数做一件事，不超过 50 行为参考上限
- **不写超长方法**：超过 100 行的函数应拆分
- **不做过度抽象**：不为只有一个调用方的代码抽公共
- **不使用魔法值**：常量、配置、错误码全部命名
- **命名自解释**：函数 / 变量名说明"做什么"而非"怎么实现"
- **注释解释 why 而非 what**：代码读得懂就不写；写的是设计意图、约束、历史原因
- **错误处理不吞**：catch / except / if err != nil 块要么 rethrow、要么 log + 明确处理、要么加注释说明为何静默
- **commit 信息遵循 Conventional Commits**：`type(scope): subject`，**subject 20 字以内（中文）**，说明"为什么这次改"而非"做了什么"。前缀 `type(scope):` 保留英文不变；subject 部分用中文描述

## 后端分层（适用于所有服务端项目）

- **入口层**（handler / controller）：参数解析、调用业务层、返回响应
- **业务层**（service / use case）：核心业务逻辑、跨实体编排
- **数据访问层**（repository / dao / store）：ORM / SQL / 缓存，只与本服务 / 表对应
- 入口层**不直接**访问数据层；业务层不感知 HTTP / RPC 框架
- 框架特化（Spring / Gin / Express ...）的分层细节见 `arch/<id>.md`

## 安全默认值（适用于所有项目）

- 危险操作前必须有**显式确认**（如：删文件前问用户；执行 DDL / DROP 前问）
- 敏感文件（.env / secrets/ / *.key / *.pem / id_rsa）**禁止读取 / 修改 / 提交**
- SQL 拼接字符串 = SQL 注入风险 = **禁止**（用 ORM 参数化或 prepared statement）
- 外部输入 = 不可信：长度、类型、字符白名单必须校验
- 序列化 / 反序列化不可信数据：选明确 schema 校验（不要直接 `eval` / `Function` / `pickle.loads` 不可信源）
- 日志：禁止记录密码、token、密钥、PII

## 数据库（适用于所有使用 DB 的项目）

- 永远用参数化查询或 ORM（详见各语言 arch 模板）
- 迁移文件**写**迁移**和**回滚，CI 必跑
- 生产数据库**禁止**手动 DDL；只能走迁移
- 大表 DELETE / UPDATE 必须带 WHERE 并 LIMIT 分批
- 连接池：超时、空闲、生命周期 必设
- 涉及状态流转必须校验当前状态；涉及金额必须避免精度问题

## Git 工作流（适用于所有项目）

- 主分支（main / master）**禁止**直接 push；只能 PR / MR 合并
- feature 分支命名：`<type>/<scope>-<desc>`（例：`feat/user-auth`、`fix/login-redirect`）
- 单个 PR / MR 聚焦单一目的；大改动拆分
- commit 信息参考 Conventional Commits（`type(scope): subject`）
- 合并前 rebase 或 squash（按项目约定）

## 开发循环（红 → 绿 → 重构 → 自查）

每改一处业务逻辑，**完整跑这 4 步**：

1. **红**：先写一个失败的测试（按 `arch/<id>.md` 指定的测试框架）
2. **绿**：写最少代码让测试通过
3. **重构**：去重、改名、提公共方法
4. **自查**：跑 `yubao test` + 工具链 lint；合并前调 `superpowers:verification-before-completion`

测试要求：
- 每个测试可单独跑，不依赖其他测试或外部状态
- 同一份代码 + 同一份测试，多次跑结果一致
- 集成测试用 test database / mock 外部服务，不污染生产数据
- 修复 Bug 必须加回归测试；不允许删除测试来规避失败

## 代码 review 必查清单

review 别人代码时按这个清单查，自己合并前先自查一遍：

- [ ] 业务逻辑被测试覆盖（核心路径 + 边界条件）
- [ ] 无 N+1 查询、无未限定的 `findAll()` / `select *`
- [ ] 无魔法值（常量、配置、错误码全部命名）
- [ ] 无吞异常（catch 后要么 rethrow 要么显式处理）
- [ ] 无敏感信息（密码 / token / PII）出现在日志或返回值
- [ ] 改动有 Conventional Commit 信息（`type(scope): subject`）
- [ ] 改动有对应测试（如适用）；bug 修复必有回归测试
- [ ] 无未使用 import / 死代码 / 调试 print
- [ ] 无新增绕过权限校验 / 参数校验的捷径
- [ ] 公共 API 改动更新了对应文档（README / CHANGELOG）

## yubao 协同协议

yubao 框架特有协议（5 trigger / 汇报义务 / worktree 划分）见 `.claude/rules/yubao.md`（SessionStart hook 自动加载）。**本文件只放跨项目通用原则**。

## 关键命令速查

- `yubao --help`                            命令清单
- `yubao doctor`                            自检
- `yubao worktree new <branch>`             隔离任务
- `yubao task claim <branch> --files "<glob>"`  声明任务范围
- `yubao test`                              跑测试（按 arch 模板指定的命令）
- `yubao merge <branch>`                    合并回主分支
- `yubao skill invoked <full-skill> <branch>`  调完 superpowers skill 后写汇报
