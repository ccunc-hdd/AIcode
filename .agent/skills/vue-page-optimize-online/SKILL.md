---
name: vue-page-optimize-online
description: 用于「在线优化已编写的原生 Vue 页面」。触发词：@vue-page-optimize-online、在线优化页面、继续优化页面。提示词含【轻量优化】时只改工作区 Vue（样式/前端小修），禁止查库、禁止写 SQL、禁止 curl、禁止读 SKILL-reference。完整模式才允许改数据服务。目标库写在提示词中；不读 pageList.md。落盘 Vue，vue_source 由平台后处理。
---

# 在线优化页面

本文件用于**已成功编写后的增量优化**。先看提示词有没有 `【轻量优化】`，再决定走哪条路径。

## 路径 A：轻量优化（样式 / 前端小修）

**判定**：提示词含 `【轻量优化】`。

**只做这 3 步，做完立刻结束：**

1. 优先读 `.agent/task-prompt.md`（超长任务时平台把完整提示词写在这里，含【本次优化需求】与【当前页面源码】）；否则用当前提示词。禁止 `find`/`grep` 全仓，禁止读 `page.js` / `public/modules` / `lowcode-build-service`，禁止查 `sys_lc_page_source`
2. 按「本次优化需求」做最小修改（CSS、布局、文案、明显前端 bug）
3. 覆盖写回提示词中的 `vue_path`（同一 `.vue`）

**禁止：**

- 切库、列 `sys_app`、查模型表/字段、查数据服务
- 读取 `SKILL-reference.md` 及 `reference/` 下任何分节文件、`pageList.md`、其它页面 Vue
- 新建或修改 `dataServiceSql/`
- `curl` 验证接口
- 整页重写、无关重构、新增自定义组件

**进度**：只输出 `[[STAGE:4/6]]`（改 Vue）一次即可，不要走 2/3/5。

无 `.vue` 禁止宣告完成。改完即可结束，不要再验证接口。

## 路径 B：完整优化（功能 / 数据服务 / 接口）

**判定**：提示词**不含** `【轻量优化】`。

控件映射、接口全表、SQL 模板见 [../vue-one-click-write-online/SKILL-reference.md](../vue-one-click-write-online/SKILL-reference.md)（索引），**只 Read 其中当前需要的那一个 `reference/` 分节文件**。

- 基于当前最新页面源码做增量修改，**禁止**整页重写
- G1 已由提示词声明切库；G0 以本次优化需求为准
- 仅当现有接口覆盖不到时才写 `dataServiceSql/<page_code>.sql`（不含 vue_source）
- 必须落盘 `.vue`；平台收尾回写 vue_source 并执行 SQL
- G5：容器内无浏览器时，用 `curl` 带 `X-App-Id` 验证**本次改动相关**接口 200

## Import 约束（两条路径都要遵守）

**允许**：`vue`、`vue-router`、`echarts`、`element-plus`、`@element-plus/icons-vue`、`@/utils/request`  
**禁止**：`@/api/*`、`@/store/*`、`@/components/*`（可用全局 `LcAuditRecord` / `LcFlowChart`）

## 反模式

禁止把优化当成重新一键编写；轻量模式禁止查库和写 SQL；完整模式禁止无关大重构。
