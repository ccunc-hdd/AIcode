# vue-one-click-write-online 细则索引

> **执行顺序、快速模式、落盘路径以 [SKILL.md](SKILL.md) 为准。**  
> 细则已按章节拆到 `reference/`。**本文件只是索引：只 Read 你当前需要的那一个分节文件**，禁止逐个通读。  
> **快速模式（默认）**：禁止写 `lowCodeComponents/`；禁止新建页样式重写；禁止在 SQL 中写 `vue_source` UPDATE（由 Java 后处理）。

本 Skill 是 `vue-one-click-write` 的**在线变体**，指导 AI 在已连接在线/多库环境下完成原生 Vue 一键编写。

**与本地版的两个强制差异（最高优先级）**：
1. **目标库由提示词声明**：用户在触发指令中直接写明要切换到哪个数据库（库名 / `app_key` / 连接标识）。AI **按提示词切换**，**禁止**再检测 `sys_app` 后列库等待用户选择；若提示词未声明目标库，**仅允许询问一次**并等待明确答复，未确认前禁止一切开发动作。
2. **不读取 `pageList.md`**：**绝对禁止**检索、打开或依赖 `pageList.md`。页面功能需求的**唯一权威来源是用户提示词中的需求说明**（可同时给出 `page_code`、Vue 路径、访问 URL）。

确认目标库与需求后，**优先使用提示词【元数据已注入】**（有则可跳过重复查库拉白名单，**写 SQL/Vue 前仍须做字段审计**），按 `pc-element.js` 映射控件，按**约束 2 已有接口清单**直接 `request({ url })` 调用（能覆盖则禁止写数据服务），仅清单与提示词都覆盖不到时才编写 `SysLcDataService` 自定义 SQL，使用 Vue 3 + Element Plus（禁用 `lc-*`）实现页面；落盘 `.vue`，有自定义 SQL 才写 `dataServiceSql/<page_code>.sql`（**不含 vue_source**，由 Java 后处理）。**禁止** `lowCodeComponents/`、新建页样式重写；G5 用 curl（须验响应体）。

**在线版额外约束**：`vue_source` 经 `lowcode-build-service` 远程联邦编译发布，**禁止** `import` 自 `@/api/*`、`@/store/*`，统一使用 `import request from '@/utils/request'` + `request({ url, method })`（详见约束 18 / §3.1.0，见 `reference/06-step4-async-import.md`）。

---

## 分节文件导航

| 文件 | 章节 | 何时 Read |
|---|---|---|
| [reference/00-gates.md](reference/00-gates.md) | 流程强制执行门禁 + 关键反模式 | 开工前：六道门禁与绝对禁止项 |
| [reference/01-hard-constraints.md](reference/01-hard-constraints.md) | 核心固定约定（Hard Constraints） | G2/G3：**已有接口清单**在这里（能覆盖则禁止写数据服务） |
| [reference/02-dataservice-insert.md](reference/02-dataservice-insert.md) | **§6.1 §6.2** 数据服务写入规范 | G3/G4：INSERT 字段齐全与参数声明、干跑细则 |
| [reference/03-warmflow.md](reference/03-warmflow.md) | 工作流（Warm-Flow 审批流） | 仅当页面启用审批流 |
| [reference/04-step1-2-db-requirement.md](reference/04-step1-2-db-requirement.md) | 第一步 G1 切库、第二步 G0 提取需求 | 流程起点 |
| [reference/05-step3-metadata-sql.md](reference/05-step3-metadata-sql.md) | 第三步：元数据查询 SQL-A/B/C | 需查库拉白名单时（已注入元数据可跳过） |
| [reference/06-step4-async-import.md](reference/06-step4-async-import.md) | 第四步起：**§3.1 §3.1.0 §3.1.1** | 写 Vue 前：联邦 import 白名单、异步加载 |
| [reference/07-category-tree.md](reference/07-category-tree.md) | **§3.1.2** 分类树接口取值格式 | 绑定分类树/字典选项 |
| [reference/08-list-option-text.md](reference/08-list-option-text.md) | **§3.1.3** 列表页选项字段 id 转文本 | 列表页展示选项字段 |
| [reference/09-form-components.md](reference/09-form-components.md) | **§3.3 §3.4** 表单校验与控件映射 | 写 `el-form-item`（配合 `pc-element.js`） |
| [reference/10-dataservice-sql.md](reference/10-dataservice-sql.md) | **§3.5 §3.5.1** SQL 五步法 + 查询范围/业务规则模板 | 确认已有接口覆盖不到、需自写 SQL 时 |
| [reference/11-api-templates.md](reference/11-api-templates.md) | **§3.6** 通用接口代码参考 | 前端 CRUD 调用模板 |
| [reference/12-step5-6-dryrun-verify.md](reference/12-step5-6-dryrun-verify.md) | 第五步 G4 落盘干跑、第六步 G5 接口验证 | 收尾前 |
| [reference/13-checklist.md](reference/13-checklist.md) | 检查清单（门禁检查 + 功能检查） | 交付自检 |

## § 编号速查

| 引用 | 所在文件 |
|---|---|
| §6.1 / §6.2 数据服务写入与干跑 | `reference/02-dataservice-insert.md` |
| §3.1 / §3.1.0 import 白名单 / §3.1.1 异步加载 | `reference/06-step4-async-import.md` |
| §3.1.2 分类树取值 | `reference/07-category-tree.md` |
| §3.1.3 列表选项 id 转文本 | `reference/08-list-option-text.md` |
| §3.3 表单校验 / §3.4 控件映射 | `reference/09-form-components.md` |
| §3.5 SQL 五步法 / §3.5.1 查询范围与业务规则模板 | `reference/10-dataservice-sql.md` |
| §3.6 通用接口代码 | `reference/11-api-templates.md` |
| 已有接口清单（约束 2） | `reference/01-hard-constraints.md` |
