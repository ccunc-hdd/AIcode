## 七、第二阶段：数据服务接口开发

针对第一阶段识别出的**每个**数据服务接口，依次执行以下步骤。

### 第一步：需求分析

**任务**：对该数据服务接口的类型、功能目标和功能要点进行分析。

**操作要点**：
1. 明确接口类型（查询类 / 数据处理类）；
2. 明确功能目标：接口要解决页面上哪个静态数据点；
3. 明确功能要点：入参是什么、要查/要改哪些内容、结果如何被页面使用。

**产出结果**：更新数据服务接口表中对应接口的**"功能需求说明"**字段（`requirement_desc`）。

### 第二步：选择模块

**任务**：根据页面详细设计说明、页面前端文件代码和本接口的功能需求说明，分析该接口涉及的相关数据表。

**操作要点**：
1. 从 `sys_lc_model_table` 中查询并确认涉及的物理表名及表说明；
2. 涉及"主表 + 关联子表"结构的，需同时确认中间表 `sys_lc_data_relation` 的使用方式；
3. 关联字段（`relate`）指向的表名从 `sys_lc_model_column.relate` 中确认。

**⚠️ 注意**：**不要动数据结构、不要新建表、新建字段、修改现有表结构**——所有表和字段都已创建好；如发现表结构有问题需要处理，**先询问，获得同意后再执行**。

**产出结果**：更新数据服务接口表中对应接口的**"相关模块"**字段。

### 第三步：选择字段

**任务**：根据前两步的分析结果，确定本接口需要查询/处理的字段。

**操作要点**：
1. 从 `sys_lc_model_column` 查询相关表的字段名、字段说明、字段类型；
2. 页面展示哪些字段就查询哪些字段，**不要 SELECT \***；
3. 需要显示字典名称的字段（如 `category_id`），需联表查询 `sys_category_tree` 并取 `node_name` 作为 `别名 + Name`（如 `category_idName`）；
4. 数据处理类接口，明确需要写入/更新的字段集合。

**⚠️ 关键坑（已踩）**：低代码业务表的字典字段（如 `kc_train_type`、`kc_position`、`resource_type`、`audit_state` 等）实际存储的是**字典节点ID**（`sys_category_tree.id`），多选为逗号分隔ID串。**不是中文值、不是 1/2/3 数字**。改造前必须查表内实际数据确认存储格式：

```sql
-- 查实际存储格式
SELECT id, kc_train_type, kc_position FROM lc_kcxx WHERE del_flag='0' LIMIT 5;
```

**产出结果**：更新数据服务接口表中对应接口的**"相关字段"**字段。

### 第四步：设置关联条件

**任务**：涉及多表关联查询时，分析当前接口的关联条件。

**操作要点**：
1. 明确表间关联字段（外键、`relate_id`、`main_id`、字典 `id` 等）；
2. 明确关联类型（`LEFT JOIN` / `INNER JOIN`）；
3. 涉及 `sys_lc_data_relation` 中间表时，关联条件固定为 `main_table` + `main_id` + `field_name` + `relate_id`。

**⚠️ 关键机制（已踩）**：`component_type` 为 `input-relate`（如 `certificateTemplateId`/`examRoomId`）或 `relate-user`（如 `kc_teacher`）的字段是**相关字段**，其关联关系**全部保存在数据关联中间表 `sys_lc_data_relation`**（结构见 2.1.1，唯一存储位置）。后端 `updateData` 会：
1. 把这些字段在主表**清空为 NULL**
2. 将关联关系写入 `sys_lc_data_relation` 中间表（`main_table`/`main_id`/`field_name`/`relate_table`/`relate_id`/`sort_order`）

因此：
- **查询**关联字段必须从中间表子查询，**不能 JOIN 主表字段**（主表字段恒 NULL）
- **绑定/解绑**可通过通用 CRUD（传字段值，后端写中间表）或 `POST /lowCode/data/relations/bind` / `unbind`；自定义数据处理类接口也可直接 `INSERT`/`DELETE` 中间表（须带齐 `main_table`/`main_id`/`field_name`/`relate_table`/`relate_id`）
- **主模块详情页子模块列表**：禁止查子模块全表；必须经中间表按当前主模块 `:mainId` 过滤（正向/反向标准 SQL 见 `02-overview.md` §1.1 CRITICAL）；追问「XX列表加载失败」时优先修该 SQL

```sql
-- 查中间表关联
SELECT main_id, relate_id, relate_table, field_name FROM sys_lc_data_relation
WHERE main_table='{主表}' AND field_name IN ('{关联字段1}','{关联字段2}');

-- 数据处理类接口：直接写入中间表建立关联（幂等：先 DELETE 该字段旧关联再 INSERT，避免重复）
DELETE FROM sys_lc_data_relation WHERE main_table='{主表}' AND main_id=:main_id AND field_name='{字段}';
INSERT INTO sys_lc_data_relation (id, main_table, main_id, field_name, relate_table, relate_id, sort_order)
VALUES (:id, '{主表}', :main_id, '{字段}', '{关联子表}', :relate_id, :sort_order);
```

**产出结果**：更新数据服务接口表中对应接口的**"关联条件"**字段。

### 第五步：编写 SQL

**任务**：根据前四步的分析结果，编写本接口的完整 SQL 语句（具体规范详见"八、SQL 编写规范（强制）"）。

**产出结果**：更新数据服务接口表中对应接口的**"SQL 语句"**字段（`custom_sql` / `sql_text`）。

### 第六步：调用数据服务接口

**任务**：将页面上的相关静态代码内容改为调用数据服务接口的代码，包括修改页面上的 HTML 和 JS 代码（具体改造要点详见"九、前端静态转动态改造要点"）。

**调用方式**：前端通过 HTTP 请求调用，统一路径为 `/api/lc/data-service/{服务编码}`。

**查询类接口调用示例**（页面 JS 中）：

```javascript
const res = await request({
  url: '/api/lc/data-service/bxjgxcxxjdbsgzt_xttdqk_list',
  method: 'post',
  data: { main_id: recordId.value }
});
if (res.code === 200 && Array.isArray(res.data)) {
  list.value = res.data;
}
```

**数据处理类接口调用示例**：

```javascript
await request({
  url: '/api/lc/data-service/ndysqkbsgzt_cgzbqk_relate',
  method: 'post',
  data: { main_id: recordId.value, relate_id: newId }
});
```

**静态转动态改造要点**：
1. 识别并删除页面中写死的 Mock 数据、静态数组、硬编码数据，替换为数据服务接口返回的数据；
2. 表格/列表数据源改为接口返回值，并处理空数组场景；
3. 页面中的保存/删除/关联等操作逻辑改为调用数据处理类接口；
4. 低代码组件（`lc-form`、`lc-stats`、`lc-chart` 等）通过 `service-code` 属性绑定数据服务编码，由组件内部自动调用 `/api/lc/data-service/{serviceCode}`；
5. 页面已有的交互逻辑（如有）保持不变，仅替换数据来源；
6. **复杂业务通过数据服务实现**：统计汇总、联动计算、跨表处理等复杂业务一律在数据服务 SQL 中实现，不在前端 JS 或后端 Java 代码中新增实现。

### 第七步：测试

**任务**：重新编译该前端文件，自动测试页面上该数据服务接口的功能是否正常；有 bug 就进行修复并重新测试。

**测试检查点**：

| 检查项 | 通过标准 |
| :--- | :--- |
| 编译发布 | 前端文件重新编译无语法错误，页面可正常渲染 |
| 查询类接口 | 页面加载时正确请求 `/api/lc/data-service/{code}`，返回 200 且数据结构符合预期 |
| 数据处理类接口 | 保存/删除/关联操作后，数据库对应记录正确变更 |
| 关联数据 | 主表-子表关联记录正确写入 `sys_lc_data_relation`，再次进入页面能正确回显 |
| 边界场景 | 空数据、无主记录、重复提交等场景不报错、不产生脏数据 |
| 回归验证 | 接口错误时页面有兜底提示，不影响页面其他功能 |

**测试方法**：
1. 浏览器开发者工具 Network 面板观察请求与响应；
2. 数据服务管理后台可执行"接口测试"（`executeDataService(code, method, params)`）；
3. 数据库验证（新增记录后查询中间表确认关联关系正确）。

---
