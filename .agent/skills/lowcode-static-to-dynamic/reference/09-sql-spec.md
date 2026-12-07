## 八、SQL 编写规范（强制）

1. **命名参数**：入参使用 `:参数名` 命名参数写法（非 `#{param}`、非 `${}` 拼接），并在请求参数定义（`req_params_json` / `param_config`）中声明参数名称、类型、是否必填与说明。参数定义格式：
   ```json
   [{"name": "main_id", "type": "Long", "required": true, "description": "报送进度ID（lc_jcxxtbjd.id）"}]
   ```
2. **判空必须 `IFNULL(:param, '') = ''`**（⚠️ 关键坑）：引擎 `fillMissingParams` 会把未传参数补为 NULL，直接 `:param=''` 会得 NULL，`NULL OR ...` 导致空查询返回 0 行。
3. **查询 SQL 不写自带 LIMIT**（⚠️ 关键坑）：引擎检测 `page`+`perPage` 自动追加 `LIMIT :_limit OFFSET :_offset`；SQL 自带 LIMIT 会冲突，`LIMIT NULL` 直接报错。
4. **ORDER BY 用确定物理列**：避免引用不存在的列（如 `create_time`）导致 `BadSqlGrammarException`。优先使用确定存在的字段排序（如 `update_time`），或使用中间表（如 `sys_lc_data_relation.sort_order`）的确定字段排序。前端携带分页参数时引擎会自动追加 `LIMIT/OFFSET`，若 ORDER BY 引用不存在列，报错更隐蔽。
5. **逻辑删除过滤**：业务表查询统一加 `del_flag = '0'` 条件。
6. **字典翻译**：需要展示字典名称时使用 `LEFT JOIN sys_category_tree cat ON t.xxx_id = cat.id AND cat.category_type='lc_表_字段'`，并 `AS xxx_idName`。
7. **多选字典翻译**：子查询 `GROUP_CONCAT(c.node_name ORDER BY c.order_num SEPARATOR ',')` + `FIND_IN_SET(c.id, t.多选字段)`。
8. **关联字段查中间表**（相关字段关联关系唯一存于 `sys_lc_data_relation`，见 2.1.1）：子查询 `SELECT relate_id FROM sys_lc_data_relation WHERE main_table='{主表}' AND main_id=t.id AND field_name='{字段}' LIMIT 1`；关联名称再 JOIN 目标表。多选关联用 `GROUP_CONCAT` 汇总（关联名称可按 `sort_order` 排序）；**不能 JOIN 主表字段**（相关字段在主表恒 NULL）。
9. **布尔转换**：VARCHAR `'1'`/`'0'` 转布尔用 `t.字段 = '1' AS 字段`（MySQL 返回整型，前端需兼容字符串）。
10. **硬编码固定信息**：当关联的主表名、字段名固定已知时（如 `main_table='lc_jcxxtbjd'`、`field_name='xttdqk_ids'`），**直接在 SQL 中硬编码**，避免使用动态参数传表名/字段名，防止参数传递失败或类型推断导致 `BadSqlGrammarException`。
11. **SQL 结构**：保持表名与前后字符正常空格分隔，不使用特殊拼接，便于套件打包时表名映射识别。
12. **禁止以字母 t 结尾的别名 + 表名以 t 结尾必须加别名**（⚠️ 关键坑，两规则叠加）：
    - **任何别名（表/子查询/派生表）最后一个字符禁止为 `t`**：如 `latest`、`result`、`list`、`report`、`chart`、`main_t`、`latest_t`、`result_t` 均禁止；
    - **物理表名最后一个字符为 `t` 的，禁止裸用 `表名.列`，必须起一个不以 t 结尾的别名**：如 `lc_report`、`lc_chart`、`lc_course` 等表名结尾为 `t` 时，必须 `FROM lc_report mr` 后以 `mr.` 引用；
    - **原因**：引擎 `normalizeDataServiceSql` 的正则 `t\.[a-zA-Z_]\w*\b[^:]*:` 会匹配「以 t 结尾的标识符 + `.` + 列名 + 冒号参数」片段，将后面跟随的 `:参数` 误重命名为物理列名，导致入参失效、SQL 报错；
    - **推荐别名**：主表 `t`（默认）、`agg_row`、`sub_q`、`tbl`、`main_tbl`、`u`、`cat`、`c`、`r` 等，确保最后一个字符非 `t`；

### 查询类 SQL 示例（多表关联 + 字典翻译）

```sql
SELECT
  t.id,
  t.title,
  t.reportyear,
  t.jgmc,
  t.contactperson,
  t.contactphone,
  t.submit_time,
  t.category_id,
  cat.node_name AS category_idName,
  (SELECT GROUP_CONCAT(c.node_name ORDER BY c.order_num SEPARATOR ',')
     FROM sys_category_tree c WHERE FIND_IN_SET(c.id, t.多选字段) > 0
      AND c.category_type='lc_表_多选字段') AS 多选字段Name,
  IFNULL(u.nick_name, u.user_name) AS 关联用户Name,
  (SELECT r.relate_id FROM sys_lc_data_relation r
    WHERE r.main_table='{主表}' AND r.main_id=t.id AND r.field_name='{关联字段}' LIMIT 1) AS 关联字段,
  (SELECT kg.title FROM sys_lc_data_relation r JOIN lc_kcgl kg ON r.relate_table='lc_kcgl' AND r.relate_id=kg.id
    WHERE r.main_table='{主表}' AND r.main_id=t.id AND r.field_name='{关联字段}' LIMIT 1) AS 关联字段Name
FROM 主表 t
LEFT JOIN sys_category_tree cat ON t.category_id = cat.id AND cat.category_type='lc_表_字典字段'
WHERE t.del_flag = '0'
  AND t.reportyear = :reportYear
  AND (IFNULL(:查询字段, '') = '' OR t.查询字段 = :查询字段)
  AND (IFNULL(:模糊字段, '') = '' OR t.模糊字段 LIKE CONCAT('%', :模糊字段, '%'))
ORDER BY t.update_time DESC
```

### 数据处理类 SQL 示例（中间表插入关联关系）

```sql
INSERT INTO sys_lc_data_relation (main_table, main_id, field_name, relate_table, relate_id, sort_order)
VALUES ('lc_jcxxtbjd', :main_id, 'xttdqk_ids', 'lc_xttdqk', :relate_id, :sortOrder)
```

---
