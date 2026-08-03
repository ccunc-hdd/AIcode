---
name: lowcode-static-to-dynamic
description: 慧点点低代码平台列表/工作台类 Vue 页面「静态转动态」批量改造的完整流程与避坑规范。涵盖元数据调研、自定义数据服务接口设计、SQL 编写规范、前端静态转动态改造要点、Redis 缓存清理、产出物清单。用于对从在线低代码平台下载的 Vue 页面进行二次开发（静态转动态），批量处理多个页面时直接复用本 skill 的标准流程。触发词：低代码页面改造、静态转动态、数据服务接口、lc-list 改造。
---

# 低代码页面「静态转动态」批量改造规范

> **适用场景**：对慧点点低代码平台（苏柏亚低代码平台）下载的 Vue 页面进行二次开发。下载页面以 AI 生成的静态页面为主（硬编码/Mock 数据），核心任务是设计并落地自定义数据服务接口（`sys_lc_data_service`），将静态数据替换为接口动态获取与处理。
>
> **批量处理模式**：本 skill 沉淀了两个典型页面（`kcxx_4752_0.vue` 列表页 + `kcsjzzgzt_6412_0.vue` 工作台）的完整改造经验，后续新页面按"元数据调研 → 接口设计 → SQL → 前端改造 → 落库+清缓存 → 文档"的固定流程执行。

---

## 〇、硬性规则（每次执行必须遵守）

1. **不动后端代码**：只改前端 Vue 文件 + 数据服务落库 SQL + 文档，**严禁修改任何后端 Java 代码**。
2. **不动数据结构**：严禁新建表/字段/改表结构。发现表结构问题先询问确认，不擅自动手。
3. **一切以元数据表为准**：表名查 `sys_lc_model_table`、字段查 `sys_lc_model_column`、字典查 `sys_category_tree`，严禁臆测。
4. **改动最小化**：保留页面 `<template>` 骨架，不重构无关代码；仅替换数据源与必要逻辑。
5. **方案选型直接采用【推荐】项**，不弹交互式选择菜单、不等待确认。
6. **运行库确认**：先确认目标子系统的数据库（`sys_app.app_key` → `db_xxx` 映射），所有 SQL/缓存操作针对该库。

---

## 一、第一阶段：元数据调研（静态转动态分析）

### 1.1 确认页面与子系统

```sql
-- 页面信息（页面ID/编码/模型表）
SELECT id, page_code, page_name, model_id, page_category, terminal_type
FROM sys_lc_page_source WHERE page_code = '{页面编码}';

-- 子系统 → 数据库映射（关键！决定后续操作哪个库）
SELECT app_key, app_name, db_url FROM sys_app;
-- 例：app_key='cfuqr1' → db_cfuqr1
```

### 1.2 确认模型表与字段

```sql
-- 模型表
SELECT id, table_name, module_name, table_comment FROM sys_lc_model_table
WHERE table_name LIKE '%{表名}%' OR table_comment LIKE '%{业务名}%';

-- 字段（含 component_type/relate 关联）
SELECT column_name, column_comment, column_type, component_type,
       is_list, is_query, relate, relate_type, option_type, sort_order
FROM sys_lc_model_column WHERE table_id = {模块表ID} AND del_flag='0'
ORDER BY sort_order;
```

### 1.3 确认字典与存储格式（⚠️ 必做避坑）

```sql
-- 字典选项（注意 node_value 可能为 NULL，value 用 id）
SELECT category_type, id, node_name, parent_id, order_num
FROM sys_category_tree WHERE category_type = '{lc_表_字段}' AND status='0'
ORDER BY order_num;
```

**⚠️ 关键坑（已踩）**：低代码业务表的字典字段（如 `kc_train_type`、`kc_position`、`resource_type`、`audit_state` 等）实际存储的是**字典节点ID**（`sys_category_tree.id`），多选为逗号分隔ID串。**不是中文值、不是 1/2/3 数字**。改造前必须查表内实际数据确认存储格式。

```sql
-- 查实际存储格式
SELECT id, kc_train_type, kc_position FROM lc_kcxx WHERE del_flag='0' LIMIT 5;
```

### 1.4 识别关联字段（相关字段走中间表！）

**⚠️ 关键机制（已踩）**：`component_type` 为 `input-relate`（如 `certificateTemplateId`/`examRoomId`）或 `relate-user`（如 `kc_teacher`）的字段是**相关字段**。后端 `updateData` 会：
1. 把这些字段在主表**清空为 NULL**
2. 将关联关系写入 `sys_lc_data_relation` 中间表（`main_table`/`main_id`/`field_name`/`relate_table`/`relate_id`/`sort_order`）

因此：
- **查询**关联字段必须从中间表子查询，**不能 JOIN 主表字段**（主表字段恒 NULL）
- **绑定/解绑**可通过通用 CRUD（传字段值，后端写中间表）或 `POST /lowCode/data/relations/bind` / `unbind`

```sql
-- 查中间表关联
SELECT main_id, relate_id, relate_table, field_name FROM sys_lc_data_relation
WHERE main_table='{主表}' AND field_name IN ('{关联字段1}','{关联字段2}');
```

### 1.5 页面功能点清单

通读页面源码与详细设计说明，找出所有静态数据点（硬编码数据、Mock 数组、写死的下拉选项）与写库逻辑点，逐一映射到数据服务接口。

---

## 二、第二阶段：数据服务接口设计

### 2.1 类型与命名

| 类型 | 说明 | 动作后缀 |
| :--- | :--- | :--- |
| 查询类 | SELECT，结果渲染到页面 | `_list`/`_query`/`_exist` |
| 数据处理类 | INSERT/UPDATE/DELETE | `_relate`/`_save`/`_delete` |

命名规则：**`<模型表名>_<功能语义>_<动作后缀>`**，全小写蛇形。如 `kcxx_list`、`kcxx_workbench_info`、`kcxx_cert_list`。

### 2.2 页面改造模式（【推荐】按页面类型选用）

**A. 列表页**（如 `kcxx_4752_0.vue`）：
- `lc-list` 组件绑定 `service-code="{表}_list"`，`custom-columns`/`custom-query-columns`/`labels-map` 显式控制列
- 左树 `tree-relation-field` 指向字典字段，节点ID传给接口过滤
- 字典选项从 `categoryTree/tree` 加载（value=节点ID）

**B. 工作台/详情页**（如 `kcsjzzgzt_6412_0.vue`）：
- 主信息查询接口（含字典翻译+关联名称），顶部信息栏+表单回显
- 子列表查询接口（章节/明细等）
- 选择列表接口（证书/考场/下拉数据源）
- 写操作复用通用 CRUD，不新增数据处理类接口（除非复杂跨表）

### 2.3 接口清单规划

| 接口编码 | 类型 | 用途 | 入参 |
| :--- | :--- | :--- | :--- |
| `{表}_list` | 查询 | 列表数据+字典翻译 | page/perPage+查询条件 |
| `{表}_workbench_info` | 查询 | 详情/工作台主信息 | id |
| `{表}_cert_list` | 查询 | 证书选择列表 | keyword |
| `{表}_examroom_list` | 查询 | 考场选择列表 | keyword |

---

## 三、SQL 编写规范（强制）

1. **命名参数**：`:` 参数（非 `#{}`/`${}`），在 `req_params_json` 声明。
2. **判空必须 `IFNULL(:param, '') = ''`**（⚠️ 关键坑）：引擎 `fillMissingParams` 会把未传参数补为 NULL，直接 `:param=''` 会得 NULL，`NULL OR ...` 导致空查询返回 0 行。
3. **查询 SQL 不写自带 LIMIT**（⚠️ 关键坑）：引擎检测 `page`+`perPage` 自动追加 `LIMIT :_limit OFFSET :_offset`；SQL 自带 LIMIT 会冲突，`LIMIT NULL` 直接报错。
4. **ORDER BY 用确定物理列**：避免引用不存在的列（如 `create_time`）导致 `BadSqlGrammarException`。用 `update_time` 或中间表 `sort_order`。
5. **逻辑删除**：统一 `del_flag = '0'`。
6. **字典翻译**：`LEFT JOIN sys_category_tree x ON t.字段 = x.id AND x.category_type='lc_表_字段'`，`AS 字段Name`。
7. **多选字典翻译**：子查询 `GROUP_CONCAT(c.node_name ORDER BY c.order_num SEPARATOR ',')` + `FIND_IN_SET(c.id, t.多选字段)`。
8. **关联字段查中间表**：子查询 `SELECT relate_id FROM sys_lc_data_relation WHERE main_table='{主表}' AND main_id=t.id AND field_name='{字段}' LIMIT 1`；关联名称再 JOIN 目标表。
9. **布尔转换**：VARCHAR `'1'`/`'0'` 转布尔用 `t.字段 = '1' AS 字段`（MySQL 返回整型，前端需兼容字符串）。
10. **硬编码固定信息**：固定表名/字段名直接写死，不动态传表名/字段名。

### 查询类 SQL 模板

```sql
SELECT
  t.id,
  t.业务字段,
  dict1.node_name AS 字典字段Name,
  (SELECT GROUP_CONCAT(c.node_name ORDER BY c.order_num SEPARATOR ',')
     FROM sys_category_tree c WHERE FIND_IN_SET(c.id, t.多选字段) > 0
      AND c.category_type='lc_表_多选字段') AS 多选字段Name,
  IFNULL(u.nick_name, u.user_name) AS 关联用户Name,
  (SELECT r.relate_id FROM sys_lc_data_relation r
    WHERE r.main_table='{主表}' AND r.main_id=t.id AND r.field_name='{关联字段}' LIMIT 1) AS 关联字段,
  (SELECT kg.title FROM sys_lc_data_relation r JOIN lc_kcgl kg ON r.relate_table='lc_kcgl' AND r.relate_id=kg.id
    WHERE r.main_table='{主表}' AND r.main_id=t.id AND r.field_name='{关联字段}' LIMIT 1) AS 关联字段Name
FROM 主表 t
LEFT JOIN sys_category_tree dict1 ON t.字典字段 = dict1.id AND dict1.category_type='lc_表_字典字段'
WHERE t.del_flag='0'
  AND (IFNULL(:查询字段, '') = '' OR t.查询字段 = :查询字段)
  AND (IFNULL(:模糊字段, '') = '' OR t.模糊字段 LIKE CONCAT('%', :模糊字段, '%'))
ORDER BY t.update_time DESC
```

---

## 四、前端静态转动态改造要点

### 4.1 列表页（lc-list 数据服务驱动）

```html
<lc-list
  ref="lcListRef"
  service-code="{表}_list"
  table-name="{表}"
  :custom-columns="customColumns"
  :custom-query-columns="customQueryColumns"
  :labels-map="labelsMap"
  :show-tree="true"
  tree-table-name="{表}"
  tree-relation-field="{字典字段}"
  tree-title="{树标题}"
  :tree-props="{ label: 'label', children: 'children' }"
  :toolbar-buttons="['add','edit','view','import','export','batchEdit']"
  :row-buttons="[]"
  form-open-type="dialog"
/>
```

- `custom-columns`：只列翻译列/业务列，避免暴露字典节点ID
- `custom-query-columns`：显式声明查询列，避免 `page`/`perPage` 渲染为查询项；下拉列 `componentType:'select'` 选项自动从 `categoryTree/tree?categoryType={表}_{字段}` 加载
- `labels-map`：返回列 → 中文名映射

### 4.2 字典选项动态化（value=节点ID）

```javascript
async function loadCategoryOptions(categoryType, target) {
  const res = await request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType } });
  if (res.code === 200 && res.data) {
    const data = Array.isArray(res.data) ? res.data : [res.data];
    const root = data.find(item => !item.parentId || item.parentId === 0);
    target.value = (root && Array.isArray(root.children) ? root.children : data) || [];
  }
}
```

### 4.3 详情/工作台页

- 课程 ID 从路由读取：`route.query.id || route.params.id || ''`
- 主信息加载后 `Object.assign(basicForm, row)` 回显
- **关联字段回显必须无条件重置**（⚠️ 关键坑）：有值赋值，无值 `boundXxx.value = null`，否则清除绑定后界面不刷新

```javascript
if (row.examRoomId) { boundExamRoom.value = {...}; } else { boundExamRoom.value = null; }
```

### 4.4 布尔字段显示（⚠️ 关键坑）

MySQL 无布尔类型，`t.字段 = '1'` 返回整型 `0`/`1`，JSON 序列化为 `"0"`/`"1"` 字符串。模板判断必须用兼容函数：

```javascript
function isTrue(val) { return val === true || val === 1 || val === '1'; }
```

### 4.5 通用 CRUD（写操作）

| 操作 | 调用 |
| :--- | :--- |
| 保存/新增 | `POST /lowCode/data/{表}` |
| 编辑 | `PUT /lowCode/data/{表}/{id}` |
| 删除 | `DELETE /lowCode/data/{表}/{ids}` |
| 批量删除 | `POST /lowCode/data/{表}/batchDelete` |
| 关联绑定/解绑 | `POST /lowCode/data/relations/bind` / `unbind` |

### 4.6 lc-list 保存后刷新

```javascript
if (lcListRef.value && lcListRef.value.refresh) { lcListRef.value.refresh(); }
```

---

## 五、落库 + 缓存清理（⚠️ 最容易踩的坑）

### 5.1 数据服务落库

```sql
INSERT INTO sys_lc_data_service (id, name, code, type, page_id, custom_sql,
  req_params_json, res_params_json, status, is_cache, cache_time, is_limit,
  limit_count, limit_time, del_flag, create_by, create_time, requirement_desc, remark)
SELECT {雪花ID}, '{名称}', '{编码}', '2', {页面ID}, '{SQL}', '{req_params_json}',
  '[]', '0', '0', 60, '0', 100, 60, '0', 'admin', NOW(), '{需求说明}', '{说明}'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code='{编码}');

UPDATE sys_lc_data_service SET custom_sql='{SQL}', req_params_json='{req_params_json}',
  requirement_desc='{需求说明}' WHERE code='{编码}';
```

### 5.2 ⚠️ 清除 Redis 数据服务缓存（已踩大坑！）

**直接 SQL 落库/UPDATE 不会清除 Spring Cache**。`@Cacheable(value="lcDataServiceCode")` 缓存了 `SysLcDataService` 对象（含 custom_sql），引擎一直执行**缓存的旧 SQL**，导致修改不生效、关联字段查不到。

**必须手动清除缓存**：

```bash
# key 格式：{appKey}:{appKey}:lcDataServiceCode::{服务编码}
redis-cli -h 127.0.0.1 -p 6379 del "cfuqr1:cfuqr1:lcDataServiceCode::kcxx_workbench_info"
```

批量清理脚本：
```bash
RC="Z:/SSD_Work/DB/Redis-x64-5.0.14/redis-cli.exe"
for code in {接口编码列表}; do
  "$RC" -h 127.0.0.1 -p 6379 del "cfuqr1:cfuqr1:lcDataServiceCode::$code"
done
```

**排查方法**（改了 SQL 不生效时）：
1. `redis-cli keys "*{appKey}*{code}*"` 看是否存在缓存
2. 新建一个测试服务对比（无缓存时返回正确）
3. 清除缓存后重新调用验证

### 5.3 验证数据服务接口

```bash
# 注意：必须带 X-App-Id 切到目标子系统库（appKey=cfuqr1 → db_cfuqr1）
curl -s -X POST "http://127.0.0.1:8080/api/lc/data-service/{编码}" \
  -H "Content-Type: application/json" -H "X-App-Id: cfuqr1" \
  -d '{"id":"341100313526276096"}'
```

**⚠️ 坑**：不带 `X-App-Id` 会走主库（base-ry），查不到子系统数据服务，报"未找到编码"。

---

## 六、产出物清单（每次改造必须全套输出）

1. **数据服务落库 SQL**：`doc/sql/insert_{模型表}_{功能}_{动作}.sql`
   - INSERT（含 `WHERE NOT EXISTS` 幂等）+ UPDATE 兼容
   - 文件头注明"必须清除 Redis 缓存"的命令
2. **改造说明文档**：`doc/{页面名称}改造说明.md`
   - 页面基本信息（编码/ID/模型表/库/文件路径/日期/人）
   - 改造内容概述（功能点 改造前→改造后）
   - 数据服务接口清单（编码/名称/类型/功能说明/对应功能点）
   - 接口分析明细（需求说明/相关模块/相关字段/关联条件/SQL/参数JSON）
   - 静态转动态改动说明
   - 测试记录
   - 需要执行的 SQL（含清缓存命令）
3. **接口定义 JSON**：`req_params_json` 完整字段
4. **自查清单**：未改后端/未改表结构/template骨架保留/字典value为节点ID/`IFNULL`判空/无自带LIMIT/ORDER BY确定列/`del_flag='0'`/清缓存

---

## 七、常见问题速查（已踩坑汇总）

| 现象 | 根因 | 解决 |
| :--- | :--- | :--- |
| 改了 SQL 不生效，返回旧结果 | Spring Cache 缓存旧 SQL | 清除 Redis `{appKey}:{appKey}:lcDataServiceCode::{code}` |
| 关联字段查不到（返回 null） | 相关字段走中间表，主表字段被清空 | 从 `sys_lc_data_relation` 子查询关联 |
| 空查询返回 0 行 | 参数补 NULL 后 `:param=''` 为 NULL | 判空用 `IFNULL(:param,'')=''` |
| 分页错乱/`LIMIT NULL` 报错 | SQL 自带 LIMIT 与引擎冲突 | 查询 SQL 不写 LIMIT |
| 字典存中文/数字而非节点ID | 原页面硬编码选项值 | 从 `categoryTree/tree` 加载，value=节点ID |
| 清除绑定后界面不刷新 | 回显只在有值时赋值 | `loadCourseInfo` 无条件重置绑定状态 |
| 章节 `"0"` 显示为"是" | `"0"` 字符串是 truthy | 用 `isTrue()` 兼容函数判断 |
| 接口 404/未找到配置 | 未带 `X-App-Id` 走错库 | curl 带 `X-App-Id: {appKey}` |
| 数据服务配置更新后需清缓存 | 直接 SQL UPDATE 不清缓存 | 落库后清 Redis 或走管理接口更新 |

---

## 八、批量处理执行清单（每个页面依次执行）

- [ ] 1. 确认页面基本信息（`sys_lc_page_source`）+ 子系统库（`sys_app`）
- [ ] 2. 元数据调研：模型表/字段/字典/关联字段/实际存储格式
- [ ] 3. 识别静态数据点，规划数据服务接口清单
- [ ] 4. 设计接口（需求分析/模块/字段/关联条件/SQL/参数JSON）
- [ ] 5. 编写并验证 SQL（数据库直查 + curl 带 appKey 验证）
- [ ] 6. 前端改造：字典动态化/数据服务绑定/关联回显/布尔判断
- [ ] 7. 生成落库 SQL（幂等 INSERT+UPDATE）+ 执行
- [ ] 8. **清除 Redis 数据服务缓存**
- [ ] 9. curl 验证接口返回正确
- [ ] 10. 生成改造说明文档
- [ ] 11. SFC 编译验证 + 测试记录
