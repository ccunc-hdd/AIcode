#### 3.5 数据服务 SQL 开发五步法（优先级低于约束 2 已有接口清单）

> **仅当约束 2 清单与提示词 url 都覆盖不到时**，才使用 `sys_lc_data_service` 编写自定义 SQL。清单内能力（模型 CRUD、用户/部门、待办/消息只读、分类树等）**禁止**走本五步法。五步必须按序执行，不得跳步。

**第一步：需求分析**
- 明确接口类型：查询类（`SELECT`）或数据处理类（`INSERT / UPDATE / DELETE`）。
- 明确功能目标：解决页面上哪个静态数据点或业务诉求。
- 明确入参：前端传递哪些条件参数（如 `main_id`、状态、时间范围）。
- 产出：接口名称（`name`）、服务编码（`service_code`，如 `api_stats_xxx` / `api_chart_xxx` / `api_native_xxx`）、备注（`remark`）。

**第二步：确认模块（表名）**
- 从 `sys_lc_model_table` 查询确认接口涉及的数据表 `table_name`。
- 主表 + 关联子表结构时，确认 `sys_lc_data_relation` 中间表使用方式。
- **禁止使用未在 `sys_lc_model_table` 中查到的表名**。

**第三步：确认字段（G3 字段审计）**
- 从白名单（`sys_lc_model_column` 或已注入元数据）确认相关表字段，**禁止 `SELECT *`**，按需精选字段。
- **落盘前**：列出拟用物理列清单并逐一勾选「在白名单中」，未勾选的列禁止写入 `custom_sql`。
- 需要显示字典名称的字段，联表查询 `sys_category_tree` 取 `node_name`，别名固定为 `字段名 + Name`（如 `category_idName`）；**ON 必须同时约束 `category_type=表名_字段名`**：
  ```sql
  LEFT JOIN sys_category_tree cat ON cat.id = t.status_id AND cat.category_type = 'lc_表名_status_id'
  SELECT cat.node_name AS status_idName
  ```

**第四步：设置关联条件与查询范围**
- 明确表间关联字段（外键、`relate_id`、`main_id`、字典 id 等）与关联类型（`LEFT JOIN / INNER JOIN`）。
- 中间表关联条件固定写法：
  ```sql
  WHERE r.main_table = 'lc_xxx' AND r.main_id = :mainId AND r.field_name = 'yyy'
  ```
- **[CRITICAL — 查询范围]**：每条查询类 SQL 都要能回答「限定到谁 / 限定到哪条业务主体」。个人数据（笔记、记录、分配、进度）必带 `user_id = :userId`；单主体数据（某课程的讨论/章节）必带主体 ID（如 `kc_id = :kcId`）；两者都无、只剩 `del_flag='0'` 的**全表查询一律视为错误**，除非需求明写「无（全量）」。入参须同步进 `req_params_json`，前端参数缺失时不发请求。
- **[CRITICAL — 主模块详情页子模块列表]**：页签内子模块数据列表**禁止** `SELECT ... FROM lc_子模块 WHERE del_flag='0'` 全表查询。**必须**先核对元数据相关字段方向，再经 `sys_lc_data_relation` 过滤：
  - 相关字段在主表 → `r.main_table='主表' AND r.main_id=:mainId AND r.field_name='字段' AND r.relate_table='子表'`，再 `JOIN 子表 s ON r.relate_id=s.id`
  - 相关字段在子表 → `r.relate_table='主表' AND r.relate_id=:mainId AND r.field_name='子表字段'`，再 `JOIN 子表 s ON r.main_id=s.id`
  - 追问「XX列表加载失败」时优先修该 SQL，禁止无关全面分析

**第五步：编写 SQL（规范红线）**
- **主键 ID 规范**：新增 `sys_lc_data_service` 记录的 `INSERT` 语句中，主键 `id` 写任意 18-19 位数字占位（例如直接用 `page_id`），**落库前由平台统一覆盖为服务端雪花 id**；禁止使用 1、2 等自增小整数值，也禁止为「避免主键冲突」查库看已占用 id 或 `SELECT UUID_SHORT()` 取号。
- **[CRITICAL — type 字段非默认值]** `sys_lc_data_service.type` 字段定义（见 `SysLcDataService.java`）：**`'1'` = 基于模型配置，`'2'` = 自定义 SQL 查询**。一键编写生成的数据服务全部为自定义 SQL 查询，**`type` 必须填 `'2'`，严禁盲目使用默认值 `'1'`**。
- **[CRITICAL — page_id 必填]** 新增 `sys_lc_data_service` 记录时，**`page_id` 字段必须填入当前页面的 `sys_lc_page_source.id`**（通过 `SELECT id FROM sys_lc_page_source WHERE page_code = '<page_code>' AND terminal_type = 'pc'` 查询获取）。**`page_id` 为 NULL 的数据服务将无法在页面中正常调用**。
- **[CRITICAL — custom_sql 与 req_params_json 必须完整]**：
  - `custom_sql` 必须写入**完整业务 SQL 正文**，禁止空串、占位符、`SELECT 1`。
  - `req_params_json` 必须为 JSON 数组，格式 `[{"name":"...","type":"...","required":true/false,"description":"..."}]`；`custom_sql` 中每个 `:参数名` **必须**在数组中有对应项。
  - 无入参时才允许 `'[]'`，并注释说明「本服务无入参」。
  - 完整列清单与模板见 **约束 6.2**。
- **[CRITICAL — 表/子查询别名命名避坑规则]**：**绝对禁止使用以字母 `t` 结尾的单词作为表别名或子查询别名**（如严禁使用 `latest`、`result`、`list` 等）。因为低代码引擎 `normalizeDataServiceSql` 的正则在匹配 `t.列名 ... :参数` 时，会将以 `t` 结尾的别名（如 `latest.max_id` 中的 `lates` + `t.`）误判定为 `t.` 匹配，从而导致前端传递的入参名（如 `:nickName`）被引擎误改写为 `:max_id` 致使筛选参数失效！**推荐使用 `agg_row`、`sub_q`、`tbl` 等绝不以 `t` 结尾的别名**。
- 入参使用 **`:参数名`** 命名参数写法（禁止 `#{param}`、禁止 `${}` 拼接），并同步写入 `req_params_json`。
- 固定已知的表名、字段名**直接在 SQL 中硬编码**，禁止动态参数传表名/字段名（防 BadSqlGrammarException）。
- `ORDER BY` / `WHERE` / `SELECT` 只使用白名单已确认存在的字段；**禁止**默认加 `create_time`、`del_flag` 等「常见列」——白名单没有就不要写。
- 业务表查询加 `del_flag = '0'` 条件——**仅当该表白名单含 `del_flag` 时**；白名单无此列则禁止写该条件。
- 查询 SQL **不写分页语句**（引擎自动追加 `LIMIT / OFFSET`）。
- 示例结构：
  ```sql
  -- 服务编码: api_stats_overview
  -- 入参: :deptId (Long, 非必填, 部门ID过滤)
  SELECT
    t.field_a,
    t.field_b,
    cat.node_name AS status_idName
  FROM lc_xxx t
  LEFT JOIN sys_category_tree cat ON cat.id = t.status_id AND cat.category_type = 'lc_xxx_status_id'
  WHERE t.del_flag = '0'
    AND (:deptId IS NULL OR t.dept_id = :deptId)
  ORDER BY t.sort_order ASC
  ```
  对应 `req_params_json`：
  ```json
  [{"name":"deptId","type":"Long","required":false,"description":"部门ID过滤，可空"}]
  ```

#### 3.5.1 查询范围与业务规则模板（照抄，勿自创）

治两类高频错误：查询漏过滤维（列表串数据）、业务规则只做查询不做写入。字段名以白名单为准，下列为占位。

**① 个人 / 单主体列表**

```sql
SELECT t.id, t.title, t.content
FROM lc_xxbj t
WHERE t.del_flag = '0'
  AND t.user_id = :userId
  AND t.kc_id = :kcId
ORDER BY t.create_time DESC
```

`userId` 取 `/getInfo` 的 `res.user.userId`，`kcId` 取 `route.query.id`；两者缺一不发请求。只限主体不限人时去掉 `user_id`，但不得两个都去掉。

**② 先写后查（「没有则写入」）**：写入类数据服务用 `INSERT ... SELECT ... WHERE NOT EXISTS` 保证幂等，前端顺序为「先调写入、成功后再调列表」。

```sql
INSERT INTO lc_zjfp (id, kc_id, zj_id, user_id, jd, del_flag, create_time)
SELECT UUID_SHORT(), z.kc_id, z.id, :userId, 0, '0', NOW()
FROM lc_kczj z
WHERE z.kc_id = :kcId AND z.del_flag = '0'
  AND NOT EXISTS (SELECT 1 FROM lc_zjfp f WHERE f.zj_id = z.id AND f.user_id = :userId AND f.del_flag = '0')
```

**③ 定时更新 + 封顶**：SQL 用 `LEAST` 兜底，前端定时器达上限即停。

```sql
UPDATE lc_zjfp SET jd = LEAST(100, IFNULL(jd, 0) + :step), update_time = NOW()
WHERE id = :id AND user_id = :userId AND del_flag = '0'
```

```javascript
let timer = null;
function startProgressTimer() {
  if (progress.value >= 100) { return; }
  timer = setInterval(async () => {
    const step = 0.5 / Number(chapterDuration.value || 1);
    await request({ url: '/api/lc/data-service/zjfp_progress_update', method: 'post', data: { id: fpId.value, userId, step } });
    progress.value = Math.min(100, progress.value + step);
    if (progress.value >= 100) { clearInterval(timer); timer = null; }
  }, 30000);
}
onUnmounted(() => { if (timer) { clearInterval(timer); } });
```

间隔、公式、上限、停止条件四项缺一不可。
