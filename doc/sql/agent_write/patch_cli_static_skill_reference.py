# -*- coding: utf-8 -*-
"""一次性脚本（已完成使命，勿再执行）：从 OpenClaw 版 SKILL 生成 CLI 专用 SKILL-reference.md。

CLI 版细则此后已拆分为 `reference/*.md` 分节文件 + SKILL-reference.md 索引，
且相对 OpenClaw 版做了大量 CLI 专属改写。重跑本脚本会把索引覆盖回单文件、
连带丢掉分节结构与 core 中指向分节的引用，故加了守卫直接拒绝执行。
仅保留脚本用于追溯当初的迁移改写规则。
"""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
src = ROOT / ".claude/skills/lowcode-static-to-dynamic/SKILL.md"
dst = ROOT / ".agent/skills/lowcode-static-to-dynamic/SKILL-reference.md"

if (dst.parent / "reference").is_dir():
    raise SystemExit(
        "拒绝执行：CLI 细则已拆分为 "
        f"{dst.parent.name}/reference/*.md 分节文件，SKILL-reference.md 现为索引。\n"
        "重跑本脚本会覆盖索引并丢失分节结构。如确需从 OpenClaw 版重新生成，"
        "请先删除 reference/ 目录并同步更新 SKILL.md 中指向分节文件的引用。"
    )

text = src.read_text(encoding="utf-8")
text = text.replace(
    ".claude/skills/lowcode-static-to-dynamic",
    ".agent/skills/lowcode-static-to-dynamic",
)

old_desc_start = "description: 慧点点低代码平台"
old_desc_end = "混合低代码开发。"
idx = text.find(old_desc_start)
if idx == -1:
    raise SystemExit("description block not found")
end = text.find(old_desc_end, idx) + len(old_desc_end)
text = (
    text[:idx]
    + "description: CLI 在线静态转动态细则（按需 Read）。需求优先「需求理解拆分」；完整流程见 SKILL.md。"
    + text[end:]
)

intro_old = (
    "# 混合低代码开发步骤与规范（静态转动态 — CLI 细则）\n\n"
    "> **CLI 在线版细则**：本文件供 `.agent/skills/lowcode-static-to-dynamic/SKILL.md` 按需 Read，"
    "不要通读。OpenClaw 本地执行请用 `.claude/skills/lowcode-static-to-dynamic/SKILL.md`"
    "（自落库 + 输出目录隔离）。"
)
intro_new = (
    "# CLI 在线静态转动态 — 细则（按需 Read）\n\n"
    "> **执行顺序、G0 需求来源、快速模式以 [SKILL.md](SKILL.md) 为准。**\n"
    "> **共用在线约定**（接口全表、import、G3/G4/G5、SQL 模板、链接规则）→ "
    "[vue-one-click-write-online/SKILL-reference.md](../vue-one-click-write-online/SKILL-reference.md)。\n"
    "> **本文件**补充静态转动态专有流程（分区域九阶段等）。OpenClaw 用 `.claude/skills/lowcode-static-to-dynamic/SKILL.md`。\n\n"
    "## 需求理解拆分（G0 权威 — CRITICAL）\n\n"
    "1. **第一优先**：task-prompt 中 `【需求理解拆分】` 段落（平台已做 G0 标注时以此为准）。\n"
    "2. **回退**：需求理解拆分为空时，task-prompt 的 `【需求分析】` 段落。\n"
    "3. **再回退**：两者皆无则按预置 `vue_source` 静态结构自行梳理。\n"
    "4. **字段白名单**：`metadata-injected.md` 中 `【字段白名单快照 — 来自需求理解拆分】`（或表字段清单）与需求内 `相关数据表` 行共同约束 G3；**禁止**读 `pageList.md`。\n"
    "5. **按区块改造**：每个 `===区块开始===` … `===区块结束===` 含「显示内容 / 相关数据表 / 页面链接说明 / 业务规则」——静态转动态须**逐区块**识别 Mock 并绑定接口或数据服务。\n"
)
text = text.replace(
    "# 混合低代码开发步骤与规范（静态转动态批量改造）",
    intro_new,
    1,
)
if intro_old in text:
    text = text.replace(intro_old, intro_new, 1)

old9_10 = (
    "9. **运行库确认**：先确认目标子系统的数据库（`sys_app.app_key` → `db_xxx` 映射），"
    "所有 SQL/缓存操作针对该库。**任务文件 `dbConn` 字段已提供连接信息（`url`/`username`/`password`，"
    "后端从 `sys_app` 表获取并缓存）时直接使用，无需再从本机配置重复获取**；"
    "任务文件无 `dbConn` 字段（主库场景）时再从本机配置获取。"
    "连接信息（**数据库类型、数据库名、主机地址、端口、账号、密码、连接串，含任务文件 `dbConn` 中的密码**）"
    "**仅用于连接执行，严禁以任何形式输出**（见第 11 条凭据安全），"
    "包括在进度说明/回复正文中复述「库名、端口、主机」等连接细节。\n"
    "10. **目录隔离（红线）**：original 目录（原 Git 项目仓库，见任务文件 `originalDir` / `projectDir` 字段）"
    "严格只读——**禁止对其下任何文件执行写入、修改、删除、重命名、移动**；"
    "禁止在其中创建任何文件（含临时文件、`.scratch`、Vue/ts、SQL、文档）；"
    "禁止在其中执行任何 git 命令。**所有生成产出物（Vue/ts 文件、SQL 文件、改造说明文档）"
    "一律写入输出目录** `{outputDir}/{main|appKey}`（见任务文件 `outputDir` 字段，"
    "主应用为 `main`，子系统为其 `appKey`），输出目录下按页面所属模型表名建子目录。"
)
new9_10 = (
    "9. **运行库确认**：目标库由 task-prompt **G1** 声明（`app_key` → `db_xxx`），切换后锁定。"
    "**【元数据已注入】时编写阶段零查库**（含 SHOW DATABASES、枚举表、读 custom_sql）；"
    "**仅当** G4 `custom_sql` 干跑报 Unknown column/语法错，或平台回灌校验失败时，"
    "才允许针对失败项补查字段。G4 干跑与修复轮次中的 mysql **只连目标库**。连接凭据仅用于执行，严禁输出（见第 11 条）。\n"
    "10. **落盘路径（CLI）**：Vue 落盘 `huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue`；"
    "数据服务 SQL 落盘 `dataServiceSql/<page_code>.sql`（**禁止** SQL 内 `vue_source` UPDATE，由 Java 后处理）。"
    "`<folder_name>` 来自提示词元数据 `page_category`（门户页可为 `page_code`）。"
    "工作区已预置当前页面 `.vue`（若有），**基于现有 vue_source 最小改动**，"
    "保留 `<template>` 骨架；禁止参考/模仿其它已有 Vue 页面结构。"
)
if old9_10 not in text:
    raise SystemExit("rules 9-10 block not found")
text = text.replace(old9_10, new9_10, 1)

old10 = "## 十、落库 + 缓存清理（⚠️ 最容易踩的坑）\n\n### 10.1 数据服务落库（幂等 INSERT + UPDATE 兼容）"
new10 = (
    "## 十、落库 + 缓存清理（⚠️ 最容易踩的坑）\n\n"
    "> **CLI Agent（配套 SKILL.md）**：Agent **只生成** `dataServiceSql/<page_code>.sql`，"
    "**禁止自行执行** `INSERT`/`UPDATE`/`DELETE` 写入 `sys_lc_data_service` / `sys_lc_page_source`；"
    "平台在 Agent 退出后统一落库、清 Redis 缓存、从 `.vue` 回写 `vue_source`。"
    "G4 须对每条 `custom_sql` 在目标库干跑（EXPLAIN/LIMIT 0）通过后再宣告完成。"
    "容器内无 redis-cli，**无需自行清缓存**。\n\n"
    "### 10.1 数据服务落库（幂等 INSERT + UPDATE 兼容）"
)
text = text.replace(old10, new10, 1)

old112 = (
    "### 11.2 第二步：放置 Vue 文件\n\n"
    "**工作内容**：\n"
    "- 目标目录：任务文件 `outputDir` 字段指定的输出目录（`{output-dir}/{main|appKey}`，"
    "主应用为 `main`，子系统为其 `appKey`），**不再使用** `huidiandian-ui\\src\\views\\pc\\dynamic\\`；"
    "**禁止写入 original（原 Git 仓库）目录**；\n"
    "- 组织方式：在输出目录下按页面所属模型（业务表）建子目录，"
    "目录名与模型表名一致（如 `lc_jgjcxx\\`、`lc_ndrwzbwcqk\\`），"
    "文件名为页面编码（如 `bxjgjcsjbsgzt_jgjcxx.vue`）；\n"
    "- 子目录不存在时新建（仅在输出目录内新建，禁止在 original 目录内新建），"
    "同一页面的关联文件（弹窗组件等）放置于同一目录。"
)
new112 = (
    "### 11.2 第二步：放置 Vue 文件\n\n"
    "**工作内容**：\n"
    "- 目标目录：`huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue`"
    "（CLI 工作区落盘路径；`<folder_name>` 见提示词 `page_category`）；\n"
    "- 组织方式：按 `page_category` 建子目录（门户页 folder 可为 `page_code`），文件名为页面编码；\n"
    "- 工作区已预置库中 `vue_source` 时，**在其基础上最小改动**，"
    "禁止从零重写、禁止参考其它页面结构。"
)
if old112 not in text:
    raise SystemExit("section 11.2 block not found")
text = text.replace(old112, new112, 1)

dst.write_text(text, encoding="utf-8")
print("OK ->", dst)
