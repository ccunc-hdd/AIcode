---
name: vue-static-to-dynamic
description: 用于本地 AI IDE「静态转动态」模式（与 vue-one-click-write 共用门禁/校验/产出，仅改造策略不同）。当用户打开 huidiandian-ui/src/views/pc/dynamic/.../*.vue 并提问「静态转动态」「Mock 转接口」，或 @vue-static-to-dynamic 时触发。【绝对首步 — 数据库确认优先】：收到指令后第一个动作必须是 G1 目标数据库确认（检测 sys_app；存在则列库并等待用户明确确认）。用户未确认目标库前禁止读 pageList、禁止需求拆解、禁止查元数据、禁止改 Vue/写 SQL、禁止落盘与执行。确认后顺序：G1→G0→G0b→G2→G3→G4→G5。G0 必须读 pageList.md「功能需求说明」（缺失则中断）；G0b 必须将需求整理为区块化「需求拆解」后再改造。与一键编写的核心差异：目标 .vue 必须已存在；保留页面布局与样式不变，只把 Mock/硬编码改成系统接口或 SysLcDataService SQL。校验与产出同一键编写：dataServiceSql/<page_code>.sql（完整 vue_source UPDATE + type='2' + page_id + custom_sql + req_params_json）自动执行入库、lowCodeComponents/<page_code>_components_plan.md、browser_subagent 按 G1 拼接 URL 做 T1–T5。落库后须清 Redis 数据服务缓存。细则共用见 vue-one-click-write/SKILL.md；CLI 在线请用 lowcode-static-to-dynamic。
---

# 原生 Vue 静态转动态 Skill 指引 (vue-static-to-dynamic)

本 Skill 是 [`vue-one-click-write`](../vue-one-click-write/SKILL.md) 的**静态转动态变体**：

| | `vue-one-click-write` | **本 skill** |
|---|---|---|
| 目标 | **从零开发**整页 | **已有静态页**：Mock → 数据服务 / 系统接口 |
| 布局 / 样式 | 按 pageList 需求独立设计 | **保持不变**（保留 `<template>` 与 `<style scoped>`） |
| 文件 | 不存在可按路径创建 | **必须已存在**，否则中断 |
| 需求处理 | pageList「功能需求说明」直接指导编写 | pageList → **G0b 需求拆解** → 按拆解逐块改造 |
| 门禁 / SQL 校验 / 产出 / 浏览器测试 | 见左 | **完全相同**（见下「共用约定」） |

> **[CRITICAL]** 除本文「差异约定」外，**一律遵守** [`vue-one-click-write/SKILL.md`](../vue-one-click-write/SKILL.md) 的 Hard Constraints、SQL 6.1/6.2、异步/表单/分类树/`getLabel`/权限/跳转/浏览器 T1–T5 与 Checklist。  
> 执行本 skill 时：**先按差异执行；共用细则按需 Read 一键编写 SKILL，禁止另起一套校验标准。**

CLI 在线静态转动态用 [`lowcode-static-to-dynamic`](../lowcode-static-to-dynamic/SKILL.md)（平台代落库）；OpenClaw 用 `.claude/skills/lowcode-static-to-dynamic`。

---

## 共用约定（与 vue-one-click-write 一致 — 不得削弱）

以下与一键编写**完全相同**，缺一不可：

1. **G1** 检测 `sys_app`、多库等用户确认；未确认禁止后续。
2. **G0** 必须读 **`pageList.md`**「功能需求说明」；缺失则中断。
3. 路径仅限 `huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue`；`folder_name` / 表模型校验规则同一键编写。
4. 元数据白名单：`sys_lc_model_table` / `sys_lc_model_column`；表不存在阻断；禁止臆造字段。
5. 接口优先级：系统自带 API → 自定义 `SysLcDataService`（可多 SQL）。
6. **禁止新增 `lc-*`**；分类树 `label`/`id`；列表选项列 `getLabel`；模块权限 default-deny；跳转查 `route_path`；消息/待办只读。
7. **产出（G4）**：
   - 覆盖写回目标 `.vue`
   - `dataServiceSql/<page_code>.sql`（幂等 DELETE+INSERT；`type='2'`；真实 `page_id`；**完整** `custom_sql` / `req_params_json`；**完整可执行** `UPDATE vue_source`）
   - **自动执行** SQL 入库
   - `lowCodeComponents/<page_code>_components_plan.md`（仅思路）
8. **G5** `browser_subagent`：按 G1 拼 URL（子应用 `/app/{appKey}/dynamic/...`），T1–T5 全通过才算完成。
9. SQL 完整性自检、残缺交付禁令 → **直接套用**一键编写约束 **6.1 / 6.2** 与反模式「禁止交付残缺 SQL」。

**本 skill 额外**：SQL 落库后须清除 Redis `lcDataServiceCode`（脚本  
`bash .agent/skills/lowcode-static-to-dynamic/scripts/clear-dataservice-cache.sh {appKey} {codes…}`，禁止明文密码）。

---

## 🚨 门禁（在一键编写门禁上插入 G0b）

> 顺序铁律：**G1 → G0 → G0b → G2 → G3 → G4 → G5**。

| 门禁 | 相对一键编写 | 强制动作 | 未通过 |
|---|---|---|---|
| **G1** | **相同** | 检测 `sys_app`；有表则列库并**等待用户确认**；记录 `app_key` | 未确认禁止后续 |
| **G0** | **相同 + 加严** | 读 `pageList.md` 提取「功能需求说明」；校验路径；**确认 `.vue` 已存在** | pageList 缺失 / 需求空 / **文件不存在** → STOP |
| **G0b** | **本 skill 独有** | 将「功能需求说明」整理为区块化**需求拆解**（本步不写代码）；对话完整输出；推荐落盘 `requirementSplit/<page_code>_understanding.md` | 未拆解 / 漏块 / 缺字段 → 禁止进 G2 |
| **G2** | **相同意图，依据改为拆解** | 目标库查元数据；按**需求拆解逐块**出「区块→Mock→查询范围→业务规则→接口方案」对照表 | 未出表禁止写代码；**禁止推翻 template/样式** |
| **G3** | **相同** | 表白名单；`type='2'`；`page_id`；完整 `custom_sql`+`req_params_json`；查询对齐块内「查询范围」 | 同左 |
| **G4** | **相同 + 清缓存** | SQL 自检（6.1/6.2）→ 自动执行 → **清 Redis** → `lowCodeComponents/` → 按拆解核销 Mock | SQL 未入库 / 缓存未清 / 未核销 → 禁止完成 |
| **G5** | **相同** | 浏览器 T1–T5 全通过 | 同左 |

### 关键反模式（在一键编写反模式之上追加）

1. **❌ 跳过需求拆解**：禁止读完 pageList 后直接扫 vue 猜 Mock 开工。
2. **❌ 从零重写 / 改布局改样式**：禁止推翻 `<template>`、禁止重写 `<style scoped>`、禁止「新建页样式优化」（一键编写约束 11 对本 skill **不适用且反向禁止**）。
3. **❌ 用 vue 覆盖拆解**：拆解已写明的表/范围/链接/规则为权威；本页 `.vue` 只用于对齐 Mock 落点。
4. **❌ 参考其它业务页**：可且仅可读写**当前目标页**；禁止参考其它 `.vue` 布局。
5. 其余（未确认库、乱序、残缺 SQL）同一键编写。

---

## 差异约定（仅本 skill；其余照抄一键编写）

### D1. 前提：已有静态页

* 目标 `.vue` **必须已存在**。
* 不存在 → **[STOP]**：「⚠️ 静态转动态要求页面已存在。从零开发请用 `@vue-one-click-write`。」

### D2. G0b 需求拆解（写代码前强制）

将 pageList「功能需求说明」整理为与平台「需求理解拆分」同构的清单（口径见 `doc/form.vue`）。**只拆解、不写代码。**

每个区块固定 6 项（无则写「无」）：区块名称、显示内容、相关数据表、查询范围、页面链接说明、业务规则。

```text
页面：<page_code>
用途：（约 50 字）

===区块开始===
区块序号：1
区块名称：
显示内容：
相关数据表：
查询范围：
页面链接说明：
业务规则：
===区块结束===

===跨区块说明开始===
区块间联动：（无则写「无」）
全局业务规则：（无则写「无」）
===跨区块说明结束===
```

* 「相关数据表」≠「无」时，「查询范围」不得为裸「无」（须「维度=来源」或「无（全量：原因）」）。
* 含「先写后查 / 每隔 N 秒 / 封顶」须在业务规则展开；改造时必须配套写接口 + 前端触发（同一键编写/静态转动态 §9.8 模板，见 `../lowcode-static-to-dynamic/reference/10-frontend.md`）。
* **改造权威顺序**：需求拆解 > 元数据白名单 > 本页 `.vue`（仅 Mock/DOM 落点）。

### D3. 增量改造（布局样式不变）

* **保留** `<template>` 结构、组件骨架、`<style scoped>` 与既有交互骨架。
* **只改**：`<script>` 中 Mock/硬编码数据源、必要的请求与业务规则触发代码；为接接口所必需的最小 template 绑定调整（如 `v-loading`）允许。
* **禁止**：整页重写、换布局、美化改版、新增 `lc-*`、引入无关大重构。
* 主模块详情子列表必须走 `sys_lc_data_relation`（禁止子表全表查）。

### D4. 按拆解逐块落地

G2 对照表须**一行一块、不得漏块**：

| 区块序号 | 区块名称 | Mock/S点 | 相关表 | 查询范围 | 业务规则动作 | 方案（已有接口/新建 code） |

然后按块：够用的系统接口/已有 data_service → 复用；不够 → 写 SQL（规范同一键编写 G3/约束 6）→ 替换前端数据源。

---

## 执行步骤（与一键编写同序，差异已标注）

### 第一步：G1 目标库确认 — **同一键编写**

### 第二步：G0 读 pageList + 确认已有 `.vue` — **同一键编写，文件必须存在**

### 第二步-b：G0b 需求拆解 — **本 skill 独有**（见 D2）

### 第三步：查元数据 — **同一键编写**；表字段以拆解「相关数据表」为线索

### 第四步：G2/G3 实现 — **按 D3/D4 增量改造**；SQL/前端规范 Read 一键编写第四步（3.1–3.6）

### 第五步：G4 落盘 — **同一键编写产出** + **清 Redis** + 按拆解核销 Mock

### 第六步：G5 浏览器 — **同一键编写 T1–T5 与 URL 规则**

---

## 检查清单

### 门禁
- [ ] **G1** 同 `vue-one-click-write`
- [ ] **G0** 已读 pageList「功能需求说明」；目标 `.vue` **已存在**
- [ ] **G0b** 需求拆解完整（每块 6 字段）；未跳过拆解
- [ ] **G2** 按拆解逐块方案表已出；**未**改布局/样式、未推翻 template
- [ ] **G3** 同左：白名单、`type='2'`、`page_id`、完整 SQL/参数、查询范围落地
- [ ] **G4** SQL 已执行 + Redis 已清 + `lowCodeComponents/` 已生成 + Mock/区块已核销；**6.1/6.2 自检通过**
- [ ] **G5** T1–T5 通过；子应用 URL 含 `/app/{appKey}`

### 与一键编写对齐的产出/规范
- [ ] `dataServiceSql/<page_code>.sql` 含完整 `vue_source` UPDATE 与完整数据服务 INSERT
- [ ] 雪花 id、幂等 DELETE、`type='2'`、`page_id` 非空
- [ ] 分类树 label/id；列表选项 getLabel；权限；跳转查库；禁 lc-*；禁臆造字段
- [ ] （本 skill）布局样式保持不变；仅 Mock→接口/SQL

更细的表单控件映射、API 模板、SQL 模板、浏览器步骤 → **以** [`../vue-one-click-write/SKILL.md`](../vue-one-click-write/SKILL.md) **为准**，勿在本文件重复维护第二套。
