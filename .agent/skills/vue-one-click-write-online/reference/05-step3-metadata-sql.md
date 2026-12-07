### 第三步：在已确认的目标库中查询元数据与表匹配/容错校验

> **前置条件**：G1（已按提示词切换目标库）+ G0（已从提示词提取需求，未读 pageList）均已通过。  
> 本步骤的所有查询**必须连接 G1 按提示词切换后的目标数据库**，禁止连错库。  
> **⚡ 效率要求**：本步骤最多发起 **3 条 mysql 命令**，禁止逐表单查、逐字段单查。G1 锁定的目标库即唯一连接库，禁止双库循环。

#### SQL-A：页面配置 + 模型表 + 字段白名单（1 条 mysql 命令，多条 SELECT）

```sql
-- 1) 页面配置（取 id 作为 page_id）
SELECT id, page_code, page_name, page_description, page_category, model_id,
       terminal_type, LENGTH(vue_source) AS vlen
FROM sys_lc_page_source WHERE page_code = ':page_code';

-- 2) 模型表清单（按 category_id 或全表）
SELECT id, table_name, module_name, table_comment, table_category
FROM sys_lc_model_table
WHERE (category_id = ':folder_name' OR table_name IN (':需求涉及表名列表'))
  AND del_flag = '0';

-- 3) 字段白名单（批量，一次查完所有表）
SELECT c.table_id, t.table_name, c.column_name, c.column_comment, c.column_type,
       c.component_type, c.relate, c.relate_type, c.options, c.option_type,
       c.is_list, c.is_query
FROM sys_lc_model_column c
JOIN sys_lc_model_table t ON c.table_id = t.id
WHERE t.table_name IN (':需求涉及表名列表') AND c.del_flag = '0'
ORDER BY t.table_name, c.id;
```

#### SQL-B：选项枚举分类树（1 条）

```sql
SELECT category_type, id, node_name, node_value, parent_id
FROM sys_category_tree
WHERE category_type IN (':表名_字段名列表')
ORDER BY category_type, order_num;
```

> 一次性把所有需要的 `category_type` 列出，禁止逐字段分别查询。

#### SQL-C（可选）：物理列结构 + 样例数据

仅在需要核实物理列与模型列差异时使用，用 UNION ALL 合并多表：

```sql
-- 物理列（多表合并）
SELECT ':table1' AS tbl, COLUMN_NAME, COLUMN_TYPE, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = ':db_name' AND TABLE_NAME = ':table1'
UNION ALL
SELECT ':table2', COLUMN_NAME, COLUMN_TYPE, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = ':db_name' AND TABLE_NAME = ':table2';

-- 样例数据（多表各取几行）
SELECT ':table1' AS tbl, id, title FROM :table1 WHERE del_flag='0' LIMIT 3;
SELECT ':table2' AS tbl, id, title FROM :table2 WHERE del_flag='0' LIMIT 3;
```

#### 校验逻辑（不再单独发 SQL）

* **按 category_id 检索**：若 `<folder_name>` 是节点 ID，SQL-A 第 2 段已覆盖。
* **全表兜底放行**：SQL-A 第 2 段 `OR table_name IN (...)` 已覆盖。
* **不存在阻断**：SQL-A 结果中缺失的表，立即中断并弹窗提示"表不存在"。
* **字段白名单**：SQL-A 第 3 段结果（或提示词【元数据已注入】）即白名单；写 Vue/`custom_sql` 时所有物理列必须 ⊆ 该白名单。
* **G3 字段审计**：写数据服务前对照白名单做列名审计（见约束 9），**不可因效率规则跳过**；审计对照已有结果即可，无需额外 mysql（除非白名单缺项需补查一次）。

---
