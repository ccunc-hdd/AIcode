---
name: data-service-sql-write
description: 专用于低代码「自定义 SQL 数据服务」单条 custom_sql 编写。触发词：数据服务 SQL 编写、AI 编写 SQL、custom_sql。平台已注入字段白名单；只输出可执行 SQL + ai_properties 注释块，禁止落库、禁止写 Vue。
---

# 数据服务 SQL 编写（CLI Agent）

本 Skill **仅**负责为 `sys_lc_data_service.custom_sql` 编写单条 SQL，供数据服务配置对话框「AI 重新编写」使用。

## 必读文件（首步）

1. `.agent/task-prompt.md` — 服务编码、功能需求、设计参数
2. `.agent/metadata-injected.md` — 字段白名单（**编写阶段零查库**）

## 产出路径（唯一）

将 **完整 custom_sql**（含末尾 `ai_properties` 注释块）写入：

```
dataServiceSql/<service_code>.sql
```

- `<service_code>` 与 task-prompt 中 `service_code` 一致（即数据服务编码）
- 文件内容 **只有 SQL 正文**，禁止 `INSERT INTO sys_lc_data_service`、禁止 `UPDATE sys_lc_page_source`
- 禁止 Markdown 代码围栏（\`\`\`sql）

## 门禁

| 门禁 | 要求 |
|------|------|
| **G1** | 目标库已由平台在 metadata 注入 `app_key` / `target_db`，禁止再列库等待用户确认 |
| **G2** | 拟用表名/列名必须 ⊆ metadata 白名单；写 SQL 前做字段审计 |
| **G3** | 按 task-prompt 判定 `functionType`（insert/delete/update/select/other）并遵守对应规则 |
| **G4** | 在 target_db 对 custom_sql 干跑：`EXPLAIN` 或 `SELECT … LIMIT 0`（INSERT/UPDATE/DELETE 用 EXPLAIN 或 LIMIT 0 变体）通过后再结束 |
| **G5** | 宣告完成前确认 `dataServiceSql/<service_code>.sql` 已落盘且 G4 通过 |

## SQL 规则（与平台一致）

1. 参数一律 `:paramName`，禁止 `?` 或 `#{param}`
2. 业务表 `id` 为雪花 BIGINT，INSERT 须显式 `id` 列且值为 `:id`
3. 「不存在则写入」：`INSERT … SELECT … FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM …)`，单条 SQL，`functionType=insert`
4. NOT EXISTS 子查询必须 `SELECT 1 FROM`；关键字间保留空格/换行
5. 分页：`LIMIT :_offset, :_limit`；禁止 `LIMIT :offset, :limit` 无下划线形式
6. 表/子查询别名 **禁止以字母 t 结尾**（如 `latest`、`result`），推荐 `agg_row`、`sub_q`
7. 单表简单过滤优先内置 list，勿滥写自定义 SELECT

## ai_properties 输出（文件末尾，每行 `-- ` 注释）

```sql
-- <ai_properties>
-- {
--   "functionType": "select",
--   "associatedTables": ["table_a"],
--   "queryOutput": "list",
--   "pageSize": 10,
--   "listSize": 10
-- }
-- </ai_properties>
```

## 禁止

- 禁止 mysql 探路查库（白名单外字段）；仅 G4 失败时可针对失败项补查
- 禁止写 Vue、禁止执行 INSERT/UPDATE 业务表数据
- 禁止自行 `INSERT`/`UPDATE` `sys_lc_data_service`
- 禁止 ask_user 以外的长时间等待

## 完成宣告

G4 通过后输出一行：`[[DATA_SERVICE_SQL_DONE]]`，然后结束本轮。
