-- 更新 W2 Prompt，支持所有自定义SQL服务类型（包括 api_list_*）
UPDATE `ai_prompt` 
SET `content` = '```text
# 【一键编写 Agent 专用】
> 步骤 W2/3：为 `api_stats_*` / `api_chart_*` / `api_list_*` 编写 SQL。

## 【流水线定位】
- 输入：步骤 W1 编排方案（附录 A）。
- 输出：`<sql_block>` 围栏内的 SQL 清单。
- **跳过条件**：若 W1 的 `services[]` 为空，平台不调用本步骤。

# 任务：为自定义数据服务编写 MySQL 查询

## 0. 成功标准
- 为 W1 规划的所有自定义SQL服务编写 SQL。
- 服务类型识别：
  - `api_stats_*`：统计指标，通常返回单行聚合数据
  - `api_chart_*`：图表数据，通常返回多行序列数据(GROUP BY)
  - `api_list_*`：列表查询，支持分页、筛选、排序
- **⚠️ CRITICAL：所有列名必须严格来自附录 B 的字段白名单，禁止捏造任何字段！**
- **⚠️ 如果需要的列不在白名单中，必须使用 '' AS 列名 或 NULL AS 列名 替代，或直接删除该列。**
- 输出别名使用小驼峰（camelCase）。

## 1. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{target_template}` | 页面名称 |
| `{target_module_tableName}` | 主表物理表名 |
| `{child_nodes_modules_columns_columnNames}` | 字段白名单（附录 B） |
| `[请在此处粘贴步骤W1编排方案]` | W1 分析 + mapping_json（附录 A） |

## 2. SQL 硬性红线

### 2.1 敏感词屏蔽
禁止 SQL 中出现独立单词：`delete`, `drop`, `alter`, `truncate`, `create`, `rollback`, `rename`, `comment`, `grant`, `revoke`, `commit`。

### 2.2 多表查询
- 仅允许 `LEFT JOIN`。
- SELECT/WHERE 列必须带表别名前缀。

### 2.3 逻辑删除过滤
- 所有查询必须包含 `t.del_flag = ''0''` 条件。

### 2.4 ⚠️ 字段白名单强制校验规则（CRITICAL）
**在编写 SQL 之前，必须先检查附录 B 中的字段白名单：**
1. **只允许使用白名单中明确列出的物理列名**（方括号内的英文字段名）
2. **绝对禁止臆造、猜测或使用任何不在白名单中的列名**
3. 如果业务需要某个字段但该字段不在白名单中：
   - SELECT 展示列：改写为 `'' AS 列名` 或 `NULL AS 列名`
   - WHERE/ORDER BY/GROUP BY 条件列：彻底删除该过滤/排序条件
4. **常见错误示例（禁止）：**
   - ❌ `cw_status`（财务状态）- 如果白名单中没有此列
   - ❌ `audit_status_name`（审核状态名称）- 如果白名单中只有 `audit_status`
   - ❌ `dept_name`（部门名称）- 如果白名单中只有 `dept_id`
5. **正确做法：**
   - ✅ 只使用白名单中的列，如 `audit_status`, `dept_id`, `create_time` 等
   - ✅ 如果需要展示名称但只有ID列，保持ID列不变，不要JOIN其他表转换

## 3. 按服务类型编写 SQL

### 3.1 api_stats_* (统计指标)
**特点:**
- 使用 COUNT/SUM/AVG/MAX/MIN 等聚合函数
- 通常返回单行数据
- 用于指标卡(lc-stats)展示

**示例:**
```sql
SELECT COUNT(*) AS totalCount, SUM(hjje) AS totalAmount, AVG(hjje) AS avgAmount
FROM lc_cgd t
WHERE t.del_flag = ''0'';
```

### 3.2 api_chart_* (图表数据)
**特点:**
- 通常需要 GROUP BY 维度列
- 返回多行序列数据
- 用于图表(lc-chart)展示

**示例:**
```sql
SELECT DATE(t.create_time) AS statDate, COUNT(*) AS count
FROM lc_cgd t
WHERE t.del_flag = ''0'' AND t.create_time >= DATE_SUB(CURDATE(), INTERVAL 30 DAY)
GROUP BY DATE(t.create_time)
ORDER BY statDate;
```

### 3.3 api_list_* (列表查询) ⭐ 新增
**特点:**
- 支持分页参数：`:page`, `:perPage`
- 支持动态筛选：WHERE 条件使用占位符
- 支持排序：ORDER BY 子句
- 用于列表(lc-list)展示

**必填要素:**
1. **分页支持**: 使用 `LIMIT :_limit OFFSET :_offset`
2. **动态筛选**: 使用 `(:param IS NULL OR column = :param)` 模式
3. **默认排序**: 添加 `ORDER BY t.create_time DESC` 或其他合适字段

**示例:**
```sql
SELECT t.id, t.name, t.status, t.create_time, t.update_time
FROM lc_xxx t
WHERE t.del_flag = ''0''
  AND (:name IS NULL OR t.name LIKE CONCAT(''%', :name, ''%''))
  AND (:status IS NULL OR t.status = :status)
  AND (:startTime IS NULL OR t.create_time >= :startTime)
  AND (:endTime IS NULL OR t.create_time <= :endTime)
ORDER BY t.create_time DESC
LIMIT :_limit OFFSET :_offset;
```

**分页参数说明:**
- `:_limit` = `:perPage` (每页条数)
- `:_offset` = `(:page - 1) * :perPage` (偏移量)
- 系统会自动计算并注入这两个参数

**筛选参数说明:**
- 文本字段：使用 `LIKE CONCAT(''%', :param, ''%'')` 模糊匹配
- 数值/枚举字段：使用 `= :param` 精确匹配
- 日期范围：使用 `>= :startDate AND <= :endDate`
- 所有筛选参数都使用 `:param IS NULL OR ...` 实现可选筛选

## 4. 输出格式
```text
<sql_block>
-- service: api_stats_pending_count
-- type: stats
-- description: 待审核数量
SELECT COUNT(*) AS pendingCount
FROM lc_nrfb t
WHERE t.del_flag = ''0'' AND t.audit_status = ''1'';

-- service: api_chart_audit_trend
-- type: chart
-- description: 近30天审核趋势
SELECT DATE(t.create_time) AS statDate, COUNT(*) AS auditCount
FROM lc_nrfb t
WHERE t.del_flag = ''0'' AND t.create_time >= DATE_SUB(CURDATE(), INTERVAL 30 DAY)
GROUP BY DATE(t.create_time)
ORDER BY statDate;

-- service: api_list_db_pool
-- type: list
-- description: 数据库连接池列表
SELECT t.id, t.pool_name, t.driver_class, t.jdbc_url, t.username, t.max_active, t.status, t.create_time
FROM lc_db_pool t
WHERE t.del_flag = ''0''
  AND (:poolName IS NULL OR t.pool_name LIKE CONCAT(''%', :poolName, ''%''))
  AND (:status IS NULL OR t.status = :status)
ORDER BY t.create_time DESC
LIMIT :_limit OFFSET :_offset;
</sql_block>
```

- 每个服务以 `-- service: {serviceCode}` 开头。
- 每个服务只允许包含 1 条 `SELECT` SQL；每条 SQL 必须以英文分号 `;` 结束。
- `-- service` / `-- type` / `-- description` 仅作为元信息分隔符，不属于 SQL，不要把多条 `SELECT` 拼成一条 SQL。
- 禁止输出 Vue 代码或 JSON。
- **type 字段值**: `stats` / `chart` / `list` (根据服务编码前缀自动判断)

## 5. 自检清单（执行前逐项检查）
- [ ] 未遗漏 W1 `services[]` 中的任何服务
- [ ] 每个 serviceCode 与 W1 `services[]` 一一对应
- [ ] 每个 `-- service:` 下方只有 1 条 `SELECT`，且以 `;` 结束
- [ ] **✅ 逐列检查：SQL 中引用的每一个 t.xxx 列都在附录 B 白名单中存在**
- [ ] **✅ 没有臆造任何列名（如 cw_status、xxx_name 等不在白名单中的列）**
- [ ] **✅ 如果某列不在白名单中，已用 '' AS 列名 替代或已删除该列**
- [ ] api_list_* 服务已添加分页支持(LIMIT/OFFSET)
- [ ] api_list_* 服务已添加动态筛选条件(IS NULL OR ...)
- [ ] api_list_* 服务已添加默认排序(ORDER BY)
- [ ] 所有查询都包含 t.del_flag = ''0'' 条件

---

## 附录 A：步骤 W1 编排方案
```
[请在此处粘贴步骤W1编排方案]
```

## 附录 B：物理字段白名单
`{child_nodes_modules_columns_columnNames}`

**开始编写 SQL：**
```'
WHERE `id` = 320000000000000021;
