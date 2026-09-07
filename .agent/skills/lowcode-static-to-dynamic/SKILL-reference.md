---
name: lowcode-static-to-dynamic
description: CLI 在线静态转动态细则索引（按需 Read 单个分节文件，禁止通读全部）。需求优先「需求理解拆分」；完整流程见 SKILL.md。
---

# CLI 在线静态转动态 — 细则索引

> **执行顺序、G0 需求来源、快速模式以 [SKILL.md](SKILL.md) 为准。**
> **共用在线约定**（接口全表、import、G3/G4/G5、SQL 模板、链接规则）→ [vue-one-click-write-online/SKILL-reference.md](../vue-one-click-write-online/SKILL-reference.md)（同为索引，按需取其分节文件）。
> **本地 AI IDE** 请用 [../vue-static-to-dynamic/SKILL.md](../vue-static-to-dynamic/SKILL.md)；OpenClaw 请用 `.claude/skills/lowcode-static-to-dynamic/SKILL.md`。
> **本文件**只是索引：细则已按章节拆到 `reference/`，**只 Read 你当前需要的那一个文件**，禁止逐个通读。

> **适用场景**：基于苏柏亚低代码平台（慧点点低代码平台）实施开发，对下载的 Vue 页面进行二次开发。下载页面以 AI 生成的静态页面为主（硬编码/Mock 数据），核心任务是设计并落地自定义数据服务接口（`sys_lc_data_service`），将静态数据替换为接口动态获取与处理。
>
> **批量处理模式**：本 skill 沉淀了典型列表页（`kcxx_4752_0.vue`）与工作台（`kcsjzzgzt_6412_0.vue`）的完整改造经验，后续新页面按「元数据调研 → 接口设计 → SQL → 前端改造 → 落库+清缓存 → 文档」的固定流程执行。

## 分节文件导航

| 文件 | 章节 | 何时 Read |
|---|---|---|
| [reference/00-g0-requirement.md](reference/00-g0-requirement.md) | 需求理解拆分（G0 权威） | G0：确认需求来源与区块拆分口径 |
| [reference/01-hard-rules.md](reference/01-hard-rules.md) | 〇、硬性规则 | 开工前一次性确认红线 |
| [reference/02-overview.md](reference/02-overview.md) | 一、概述与开发模式（**§1.1 §1.2**） | 判定主/子模块、工作门户入口 |
| [reference/03-metadata-tables.md](reference/03-metadata-tables.md) | 二、核心元数据表（**§2.1 §2.1.1 §2.2**） | 查 `sys_lc_data_service` / `sys_lc_data_relation` 字段含义 |
| [reference/04-principles.md](reference/04-principles.md) | 三、开发总原则（红线） | 方案有疑义时复核 |
| [reference/05-flow-overview.md](reference/05-flow-overview.md) | 四、开发流程总览 | 需要全局流程图时 |
| [reference/06-stage1-analysis.md](reference/06-stage1-analysis.md) | 五、第一阶段：数据服务接口分析 | 第一阶段 |
| [reference/07-naming.md](reference/07-naming.md) | 六、数据服务接口命名规范 | 给新数据服务起 `code` |
| [reference/08-stage2-dataservice.md](reference/08-stage2-dataservice.md) | 七、第二阶段：数据服务接口开发 | 第二阶段（五步法） |
| [reference/09-sql-spec.md](reference/09-sql-spec.md) | 八、SQL 编写规范（强制） | G3 写 `custom_sql` 前 |
| [reference/10-frontend.md](reference/10-frontend.md) | 九、前端改造要点（**§9.1–§9.8**） | G4 改 Vue；**§9.8** = 查询范围与业务规则三大模板 |
| [reference/11-persist-cache.md](reference/11-persist-cache.md) | 十、落库 + 缓存清理（**§10.1–§10.3**） | 落库脚本与 Redis 缓存 |
| [reference/12-workflow.md](reference/12-workflow.md) | 十一、页面改造工作内容与步骤（**§11.1–§11.5**） | 产出文档与 SQL 文件 |
| [reference/13-deliverables.md](reference/13-deliverables.md) | 十二、产出物清单 | 收尾自检 |
| [reference/14-faq.md](reference/14-faq.md) | 十三、常见问题与避坑指南 | 报错/数据不对时**优先查这里** |
| [reference/15-batch.md](reference/15-batch.md) | 十四、批量处理执行清单 | 多页面连续改造 |
| [reference/16-nine-stages.md](reference/16-nine-stages.md) | 十五、分区域执行流程（九阶段） | 需要九阶段逐步细则时 |

## § 编号速查

| 引用 | 所在文件 |
|---|---|
| §1.1 主模块与子模块 / §1.2 工作门户 | `reference/02-overview.md` |
| §2.1 数据服务表 / §2.1.1 数据关联中间表 / §2.2 元数据查询 SQL | `reference/03-metadata-tables.md` |
| §9.1–§9.8（含 §9.4.1 富文本、§9.4.2 上传 action、§9.8 三大模板） | `reference/10-frontend.md` |
| §10.1–§10.3 落库与缓存 | `reference/11-persist-cache.md` |
| §11.1–§11.5 改造步骤 | `reference/12-workflow.md` |
