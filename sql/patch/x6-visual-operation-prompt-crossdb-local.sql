-- =============================================================================
-- AntV X6 可视化操作能力 —— ai_prompt 提示词【增量】补丁
--
-- 用法（一次覆盖下列 9 个库：base-ry, db_fs5s5c, db_tutdrz, db_olx5va, mi_hdtest, nlqp2t, product, productw, qiyepeixun）：
--   mysql -uroot -p<密码> -D <库名> < x6-visual-operation-prompt-db.sql
--
-- 设计说明：
--   * 各环境/各库的提示词内容并不一致，因此**不使用**全文覆盖，而是在库内就地插入；
--   * 每条 UPDATE 均带 LIKE 锚点守卫 + NOT LIKE 'lc-x6-designer' 幂等守卫，
--     故可安全重复执行；锚点缺失的库会自动跳过该条（0 rows affected）。
--   * 覆盖入口：详情操作(127/305149983517184000/305151470142099456)、
--     前端开发(129 电脑端 / 115 手机端 / 314685957855121408 门户工作台)。
-- =============================================================================

SET NAMES utf8mb4;

-- ===================== base-ry =====================
-- 127：插入到「3、具体提问：」之前
UPDATE `base-ry`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('2.6 可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录；推荐时 belong 必须填写，不能为空。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。\n（6）推荐要求。对适合可视化操作的业务，推荐时必须说明：它关联的模块、画布上需要哪些节点类型（给节点的业务中文名）、节点之间连线的业务含义、保存后需要写入或更新该模块的哪些字段。', '\n'))
WHERE `id` = 127 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305149983517184000：插入到「3、具体提问：」之前
UPDATE `base-ry`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305149983517184000 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305151470142099456：插入到「3、具体提问：」之前
UPDATE `base-ry`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305151470142099456 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 129：插入到「## 9. SEO」之前
UPDATE `base-ry`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('## 9. SEO', `content`), 0, CONCAT('### 8.1 可视化操作页面（AntV X6，需求含拖拽/编排/拓扑时必读）\n- **技术栈**：本项目已引入 `@antv/x6@^3.1.8`；宿主应用已挂载 `window.X6`，产物可直接 import，编译服务会把它替换为宿主实例（不会重复打包）。\n- **允许的 import（只准用这些名字）**：`import { Graph, Selection, Snapline, History, Keyboard, Clipboard, Transform, Dnd, MiniMap } from ''@antv/x6''`。X6 3.x 已把插件统一进主包，**禁止**引用 `@antv/x6-plugin-*`（仍停在 2.x，peer 冲突）、`@antv/x6-vue-shape`、`@antv/x6/es/...` 等子路径；节点内容用 X6 内置 `rect` + `label`。\n- **首选平台组件**：`<lc-x6-designer>`（全局已注册，无需 import）内置节点面板拖拽、连线、撤销重做与缩略图，并自动把画布数据保存回关联模块表。必需属性：`table-name`（关联物理表名，必须来自附录 A 白名单）、`:id`（关联的模块表单数据 ID，为空表示新增）、`graph-field`（存图字段名，默认 `graph_json`）；节点类型用 `:node-types` 传入 `[{ type, label, color }]`。\n- **生命周期（CRITICAL）**：`new Graph({ container })` 必须在容器挂载后（`onMounted` + `nextTick`）；页签内的画布要在**页签激活后**再初始化；`onBeforeUnmount` 必须 `graph.dispose()` 并置空引用。\n- **数据关联与回写（CRITICAL）**：可视化操作结果必须写回它所属的模块表单数据，**禁止为图数据另建表**。读取用 `GET /lowCode/data/{tableName}/{id}` 后 `graph.fromJSON(...)`；保存时有 id 走 `PUT /lowCode/data/{tableName}/{id}`（更新）、无 id 走 `POST /lowCode/data/{tableName}`（新增），写入 `{ graph_json: JSON.stringify(graph.toJSON()) }`。`graph_json` 必须是关联表中已存在的长文本字段。\n- **自检**：需求含拖拽/编排/拓扑/流程图时，代码中必须出现 `<lc-x6-designer>` 或 `import ... from ''@antv/x6''` 的真实建图调用；只写一个画布容器 `div` 而无 X6 初始化 → 不合格。\n', '\n'))
WHERE `id` = 129 AND `content` LIKE '%## 9. SEO%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 115：追加到末尾
UPDATE `base-ry`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面仅在电脑端实现）需求中若出现"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，本手机版页面**不生成**拖拽建图区域，也不引入 lc-x6-designer 与 @antv/x6：改为展示该类数据的只读视图（列表或只读明细），并给出"请在电脑端进行可视化操作"的提示文案。')
WHERE `id` = 115 AND `content` NOT LIKE '%lc-x6-designer%';

-- 314685957855121408：追加到末尾
UPDATE `base-ry`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面）若页面设计说明要求"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，使用平台全局组件 <lc-x6-designer>（AntV X6 可视化操作设计器，已注册，直接用标签、无需 import）：用 table-name 关联模块物理表、:id 关联表单数据 ID，节点类型通过 :node-types 传入 [{ type, label, color }]，保存时组件自动把画布数据写入或更新该模块表单记录（有 id 走 PUT /lowCode/data/{tableName}/{id}，无 id 走 POST /lowCode/data/{tableName}）；@save 回传 { graph, recordId }。图数据存图字段默认 graph_json，必须是关联表中已存在的长文本字段，**禁止**为图数据另建表。')
WHERE `id` = 314685957855121408 AND `content` NOT LIKE '%lc-x6-designer%';

-- ===================== db_fs5s5c =====================
-- 127：插入到「3、具体提问：」之前
UPDATE `db_fs5s5c`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('2.6 可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录；推荐时 belong 必须填写，不能为空。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。\n（6）推荐要求。对适合可视化操作的业务，推荐时必须说明：它关联的模块、画布上需要哪些节点类型（给节点的业务中文名）、节点之间连线的业务含义、保存后需要写入或更新该模块的哪些字段。', '\n'))
WHERE `id` = 127 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305149983517184000：插入到「3、具体提问：」之前
UPDATE `db_fs5s5c`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305149983517184000 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305151470142099456：插入到「3、具体提问：」之前
UPDATE `db_fs5s5c`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305151470142099456 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 129：插入到「## 9. SEO」之前
UPDATE `db_fs5s5c`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('## 9. SEO', `content`), 0, CONCAT('### 8.1 可视化操作页面（AntV X6，需求含拖拽/编排/拓扑时必读）\n- **技术栈**：本项目已引入 `@antv/x6@^3.1.8`；宿主应用已挂载 `window.X6`，产物可直接 import，编译服务会把它替换为宿主实例（不会重复打包）。\n- **允许的 import（只准用这些名字）**：`import { Graph, Selection, Snapline, History, Keyboard, Clipboard, Transform, Dnd, MiniMap } from ''@antv/x6''`。X6 3.x 已把插件统一进主包，**禁止**引用 `@antv/x6-plugin-*`（仍停在 2.x，peer 冲突）、`@antv/x6-vue-shape`、`@antv/x6/es/...` 等子路径；节点内容用 X6 内置 `rect` + `label`。\n- **首选平台组件**：`<lc-x6-designer>`（全局已注册，无需 import）内置节点面板拖拽、连线、撤销重做与缩略图，并自动把画布数据保存回关联模块表。必需属性：`table-name`（关联物理表名，必须来自附录 A 白名单）、`:id`（关联的模块表单数据 ID，为空表示新增）、`graph-field`（存图字段名，默认 `graph_json`）；节点类型用 `:node-types` 传入 `[{ type, label, color }]`。\n- **生命周期（CRITICAL）**：`new Graph({ container })` 必须在容器挂载后（`onMounted` + `nextTick`）；页签内的画布要在**页签激活后**再初始化；`onBeforeUnmount` 必须 `graph.dispose()` 并置空引用。\n- **数据关联与回写（CRITICAL）**：可视化操作结果必须写回它所属的模块表单数据，**禁止为图数据另建表**。读取用 `GET /lowCode/data/{tableName}/{id}` 后 `graph.fromJSON(...)`；保存时有 id 走 `PUT /lowCode/data/{tableName}/{id}`（更新）、无 id 走 `POST /lowCode/data/{tableName}`（新增），写入 `{ graph_json: JSON.stringify(graph.toJSON()) }`。`graph_json` 必须是关联表中已存在的长文本字段。\n- **自检**：需求含拖拽/编排/拓扑/流程图时，代码中必须出现 `<lc-x6-designer>` 或 `import ... from ''@antv/x6''` 的真实建图调用；只写一个画布容器 `div` 而无 X6 初始化 → 不合格。\n', '\n'))
WHERE `id` = 129 AND `content` LIKE '%## 9. SEO%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 115：追加到末尾
UPDATE `db_fs5s5c`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面仅在电脑端实现）需求中若出现"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，本手机版页面**不生成**拖拽建图区域，也不引入 lc-x6-designer 与 @antv/x6：改为展示该类数据的只读视图（列表或只读明细），并给出"请在电脑端进行可视化操作"的提示文案。')
WHERE `id` = 115 AND `content` NOT LIKE '%lc-x6-designer%';

-- 314685957855121408：追加到末尾
UPDATE `db_fs5s5c`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面）若页面设计说明要求"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，使用平台全局组件 <lc-x6-designer>（AntV X6 可视化操作设计器，已注册，直接用标签、无需 import）：用 table-name 关联模块物理表、:id 关联表单数据 ID，节点类型通过 :node-types 传入 [{ type, label, color }]，保存时组件自动把画布数据写入或更新该模块表单记录（有 id 走 PUT /lowCode/data/{tableName}/{id}，无 id 走 POST /lowCode/data/{tableName}）；@save 回传 { graph, recordId }。图数据存图字段默认 graph_json，必须是关联表中已存在的长文本字段，**禁止**为图数据另建表。')
WHERE `id` = 314685957855121408 AND `content` NOT LIKE '%lc-x6-designer%';

-- ===================== db_tutdrz =====================
-- 127：插入到「3、具体提问：」之前
UPDATE `db_tutdrz`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('2.6 可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录；推荐时 belong 必须填写，不能为空。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。\n（6）推荐要求。对适合可视化操作的业务，推荐时必须说明：它关联的模块、画布上需要哪些节点类型（给节点的业务中文名）、节点之间连线的业务含义、保存后需要写入或更新该模块的哪些字段。', '\n'))
WHERE `id` = 127 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305149983517184000：插入到「3、具体提问：」之前
UPDATE `db_tutdrz`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305149983517184000 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305151470142099456：插入到「3、具体提问：」之前
UPDATE `db_tutdrz`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305151470142099456 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 129：插入到「## 9. SEO」之前
UPDATE `db_tutdrz`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('## 9. SEO', `content`), 0, CONCAT('### 8.1 可视化操作页面（AntV X6，需求含拖拽/编排/拓扑时必读）\n- **技术栈**：本项目已引入 `@antv/x6@^3.1.8`；宿主应用已挂载 `window.X6`，产物可直接 import，编译服务会把它替换为宿主实例（不会重复打包）。\n- **允许的 import（只准用这些名字）**：`import { Graph, Selection, Snapline, History, Keyboard, Clipboard, Transform, Dnd, MiniMap } from ''@antv/x6''`。X6 3.x 已把插件统一进主包，**禁止**引用 `@antv/x6-plugin-*`（仍停在 2.x，peer 冲突）、`@antv/x6-vue-shape`、`@antv/x6/es/...` 等子路径；节点内容用 X6 内置 `rect` + `label`。\n- **首选平台组件**：`<lc-x6-designer>`（全局已注册，无需 import）内置节点面板拖拽、连线、撤销重做与缩略图，并自动把画布数据保存回关联模块表。必需属性：`table-name`（关联物理表名，必须来自附录 A 白名单）、`:id`（关联的模块表单数据 ID，为空表示新增）、`graph-field`（存图字段名，默认 `graph_json`）；节点类型用 `:node-types` 传入 `[{ type, label, color }]`。\n- **生命周期（CRITICAL）**：`new Graph({ container })` 必须在容器挂载后（`onMounted` + `nextTick`）；页签内的画布要在**页签激活后**再初始化；`onBeforeUnmount` 必须 `graph.dispose()` 并置空引用。\n- **数据关联与回写（CRITICAL）**：可视化操作结果必须写回它所属的模块表单数据，**禁止为图数据另建表**。读取用 `GET /lowCode/data/{tableName}/{id}` 后 `graph.fromJSON(...)`；保存时有 id 走 `PUT /lowCode/data/{tableName}/{id}`（更新）、无 id 走 `POST /lowCode/data/{tableName}`（新增），写入 `{ graph_json: JSON.stringify(graph.toJSON()) }`。`graph_json` 必须是关联表中已存在的长文本字段。\n- **自检**：需求含拖拽/编排/拓扑/流程图时，代码中必须出现 `<lc-x6-designer>` 或 `import ... from ''@antv/x6''` 的真实建图调用；只写一个画布容器 `div` 而无 X6 初始化 → 不合格。\n', '\n'))
WHERE `id` = 129 AND `content` LIKE '%## 9. SEO%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 115：追加到末尾
UPDATE `db_tutdrz`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面仅在电脑端实现）需求中若出现"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，本手机版页面**不生成**拖拽建图区域，也不引入 lc-x6-designer 与 @antv/x6：改为展示该类数据的只读视图（列表或只读明细），并给出"请在电脑端进行可视化操作"的提示文案。')
WHERE `id` = 115 AND `content` NOT LIKE '%lc-x6-designer%';

-- 314685957855121408：追加到末尾
UPDATE `db_tutdrz`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面）若页面设计说明要求"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，使用平台全局组件 <lc-x6-designer>（AntV X6 可视化操作设计器，已注册，直接用标签、无需 import）：用 table-name 关联模块物理表、:id 关联表单数据 ID，节点类型通过 :node-types 传入 [{ type, label, color }]，保存时组件自动把画布数据写入或更新该模块表单记录（有 id 走 PUT /lowCode/data/{tableName}/{id}，无 id 走 POST /lowCode/data/{tableName}）；@save 回传 { graph, recordId }。图数据存图字段默认 graph_json，必须是关联表中已存在的长文本字段，**禁止**为图数据另建表。')
WHERE `id` = 314685957855121408 AND `content` NOT LIKE '%lc-x6-designer%';

-- ===================== db_olx5va =====================
-- 127：插入到「3、具体提问：」之前
UPDATE `db_olx5va`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('2.6 可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录；推荐时 belong 必须填写，不能为空。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。\n（6）推荐要求。对适合可视化操作的业务，推荐时必须说明：它关联的模块、画布上需要哪些节点类型（给节点的业务中文名）、节点之间连线的业务含义、保存后需要写入或更新该模块的哪些字段。', '\n'))
WHERE `id` = 127 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305149983517184000：插入到「3、具体提问：」之前
UPDATE `db_olx5va`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305149983517184000 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305151470142099456：插入到「3、具体提问：」之前
UPDATE `db_olx5va`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305151470142099456 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 129：插入到「## 9. SEO」之前
UPDATE `db_olx5va`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('## 9. SEO', `content`), 0, CONCAT('### 8.1 可视化操作页面（AntV X6，需求含拖拽/编排/拓扑时必读）\n- **技术栈**：本项目已引入 `@antv/x6@^3.1.8`；宿主应用已挂载 `window.X6`，产物可直接 import，编译服务会把它替换为宿主实例（不会重复打包）。\n- **允许的 import（只准用这些名字）**：`import { Graph, Selection, Snapline, History, Keyboard, Clipboard, Transform, Dnd, MiniMap } from ''@antv/x6''`。X6 3.x 已把插件统一进主包，**禁止**引用 `@antv/x6-plugin-*`（仍停在 2.x，peer 冲突）、`@antv/x6-vue-shape`、`@antv/x6/es/...` 等子路径；节点内容用 X6 内置 `rect` + `label`。\n- **首选平台组件**：`<lc-x6-designer>`（全局已注册，无需 import）内置节点面板拖拽、连线、撤销重做与缩略图，并自动把画布数据保存回关联模块表。必需属性：`table-name`（关联物理表名，必须来自附录 A 白名单）、`:id`（关联的模块表单数据 ID，为空表示新增）、`graph-field`（存图字段名，默认 `graph_json`）；节点类型用 `:node-types` 传入 `[{ type, label, color }]`。\n- **生命周期（CRITICAL）**：`new Graph({ container })` 必须在容器挂载后（`onMounted` + `nextTick`）；页签内的画布要在**页签激活后**再初始化；`onBeforeUnmount` 必须 `graph.dispose()` 并置空引用。\n- **数据关联与回写（CRITICAL）**：可视化操作结果必须写回它所属的模块表单数据，**禁止为图数据另建表**。读取用 `GET /lowCode/data/{tableName}/{id}` 后 `graph.fromJSON(...)`；保存时有 id 走 `PUT /lowCode/data/{tableName}/{id}`（更新）、无 id 走 `POST /lowCode/data/{tableName}`（新增），写入 `{ graph_json: JSON.stringify(graph.toJSON()) }`。`graph_json` 必须是关联表中已存在的长文本字段。\n- **自检**：需求含拖拽/编排/拓扑/流程图时，代码中必须出现 `<lc-x6-designer>` 或 `import ... from ''@antv/x6''` 的真实建图调用；只写一个画布容器 `div` 而无 X6 初始化 → 不合格。\n', '\n'))
WHERE `id` = 129 AND `content` LIKE '%## 9. SEO%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 115：追加到末尾
UPDATE `db_olx5va`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面仅在电脑端实现）需求中若出现"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，本手机版页面**不生成**拖拽建图区域，也不引入 lc-x6-designer 与 @antv/x6：改为展示该类数据的只读视图（列表或只读明细），并给出"请在电脑端进行可视化操作"的提示文案。')
WHERE `id` = 115 AND `content` NOT LIKE '%lc-x6-designer%';

-- 314685957855121408：追加到末尾
UPDATE `db_olx5va`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面）若页面设计说明要求"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，使用平台全局组件 <lc-x6-designer>（AntV X6 可视化操作设计器，已注册，直接用标签、无需 import）：用 table-name 关联模块物理表、:id 关联表单数据 ID，节点类型通过 :node-types 传入 [{ type, label, color }]，保存时组件自动把画布数据写入或更新该模块表单记录（有 id 走 PUT /lowCode/data/{tableName}/{id}，无 id 走 POST /lowCode/data/{tableName}）；@save 回传 { graph, recordId }。图数据存图字段默认 graph_json，必须是关联表中已存在的长文本字段，**禁止**为图数据另建表。')
WHERE `id` = 314685957855121408 AND `content` NOT LIKE '%lc-x6-designer%';

-- ===================== mi_hdtest =====================
-- 127：插入到「3、具体提问：」之前
UPDATE `mi_hdtest`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('2.6 可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录；推荐时 belong 必须填写，不能为空。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。\n（6）推荐要求。对适合可视化操作的业务，推荐时必须说明：它关联的模块、画布上需要哪些节点类型（给节点的业务中文名）、节点之间连线的业务含义、保存后需要写入或更新该模块的哪些字段。', '\n'))
WHERE `id` = 127 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305149983517184000：插入到「3、具体提问：」之前
UPDATE `mi_hdtest`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305149983517184000 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305151470142099456：插入到「3、具体提问：」之前
UPDATE `mi_hdtest`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305151470142099456 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 129：插入到「## 9. SEO」之前
UPDATE `mi_hdtest`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('## 9. SEO', `content`), 0, CONCAT('### 8.1 可视化操作页面（AntV X6，需求含拖拽/编排/拓扑时必读）\n- **技术栈**：本项目已引入 `@antv/x6@^3.1.8`；宿主应用已挂载 `window.X6`，产物可直接 import，编译服务会把它替换为宿主实例（不会重复打包）。\n- **允许的 import（只准用这些名字）**：`import { Graph, Selection, Snapline, History, Keyboard, Clipboard, Transform, Dnd, MiniMap } from ''@antv/x6''`。X6 3.x 已把插件统一进主包，**禁止**引用 `@antv/x6-plugin-*`（仍停在 2.x，peer 冲突）、`@antv/x6-vue-shape`、`@antv/x6/es/...` 等子路径；节点内容用 X6 内置 `rect` + `label`。\n- **首选平台组件**：`<lc-x6-designer>`（全局已注册，无需 import）内置节点面板拖拽、连线、撤销重做与缩略图，并自动把画布数据保存回关联模块表。必需属性：`table-name`（关联物理表名，必须来自附录 A 白名单）、`:id`（关联的模块表单数据 ID，为空表示新增）、`graph-field`（存图字段名，默认 `graph_json`）；节点类型用 `:node-types` 传入 `[{ type, label, color }]`。\n- **生命周期（CRITICAL）**：`new Graph({ container })` 必须在容器挂载后（`onMounted` + `nextTick`）；页签内的画布要在**页签激活后**再初始化；`onBeforeUnmount` 必须 `graph.dispose()` 并置空引用。\n- **数据关联与回写（CRITICAL）**：可视化操作结果必须写回它所属的模块表单数据，**禁止为图数据另建表**。读取用 `GET /lowCode/data/{tableName}/{id}` 后 `graph.fromJSON(...)`；保存时有 id 走 `PUT /lowCode/data/{tableName}/{id}`（更新）、无 id 走 `POST /lowCode/data/{tableName}`（新增），写入 `{ graph_json: JSON.stringify(graph.toJSON()) }`。`graph_json` 必须是关联表中已存在的长文本字段。\n- **自检**：需求含拖拽/编排/拓扑/流程图时，代码中必须出现 `<lc-x6-designer>` 或 `import ... from ''@antv/x6''` 的真实建图调用；只写一个画布容器 `div` 而无 X6 初始化 → 不合格。\n', '\n'))
WHERE `id` = 129 AND `content` LIKE '%## 9. SEO%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 115：追加到末尾
UPDATE `mi_hdtest`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面仅在电脑端实现）需求中若出现"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，本手机版页面**不生成**拖拽建图区域，也不引入 lc-x6-designer 与 @antv/x6：改为展示该类数据的只读视图（列表或只读明细），并给出"请在电脑端进行可视化操作"的提示文案。')
WHERE `id` = 115 AND `content` NOT LIKE '%lc-x6-designer%';

-- 314685957855121408：追加到末尾
UPDATE `mi_hdtest`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面）若页面设计说明要求"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，使用平台全局组件 <lc-x6-designer>（AntV X6 可视化操作设计器，已注册，直接用标签、无需 import）：用 table-name 关联模块物理表、:id 关联表单数据 ID，节点类型通过 :node-types 传入 [{ type, label, color }]，保存时组件自动把画布数据写入或更新该模块表单记录（有 id 走 PUT /lowCode/data/{tableName}/{id}，无 id 走 POST /lowCode/data/{tableName}）；@save 回传 { graph, recordId }。图数据存图字段默认 graph_json，必须是关联表中已存在的长文本字段，**禁止**为图数据另建表。')
WHERE `id` = 314685957855121408 AND `content` NOT LIKE '%lc-x6-designer%';

-- ===================== nlqp2t =====================
-- 127：插入到「3、具体提问：」之前
UPDATE `nlqp2t`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('2.6 可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录；推荐时 belong 必须填写，不能为空。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。\n（6）推荐要求。对适合可视化操作的业务，推荐时必须说明：它关联的模块、画布上需要哪些节点类型（给节点的业务中文名）、节点之间连线的业务含义、保存后需要写入或更新该模块的哪些字段。', '\n'))
WHERE `id` = 127 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305149983517184000：插入到「3、具体提问：」之前
UPDATE `nlqp2t`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305149983517184000 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305151470142099456：插入到「3、具体提问：」之前
UPDATE `nlqp2t`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305151470142099456 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 129：插入到「## 9. SEO」之前
UPDATE `nlqp2t`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('## 9. SEO', `content`), 0, CONCAT('### 8.1 可视化操作页面（AntV X6，需求含拖拽/编排/拓扑时必读）\n- **技术栈**：本项目已引入 `@antv/x6@^3.1.8`；宿主应用已挂载 `window.X6`，产物可直接 import，编译服务会把它替换为宿主实例（不会重复打包）。\n- **允许的 import（只准用这些名字）**：`import { Graph, Selection, Snapline, History, Keyboard, Clipboard, Transform, Dnd, MiniMap } from ''@antv/x6''`。X6 3.x 已把插件统一进主包，**禁止**引用 `@antv/x6-plugin-*`（仍停在 2.x，peer 冲突）、`@antv/x6-vue-shape`、`@antv/x6/es/...` 等子路径；节点内容用 X6 内置 `rect` + `label`。\n- **首选平台组件**：`<lc-x6-designer>`（全局已注册，无需 import）内置节点面板拖拽、连线、撤销重做与缩略图，并自动把画布数据保存回关联模块表。必需属性：`table-name`（关联物理表名，必须来自附录 A 白名单）、`:id`（关联的模块表单数据 ID，为空表示新增）、`graph-field`（存图字段名，默认 `graph_json`）；节点类型用 `:node-types` 传入 `[{ type, label, color }]`。\n- **生命周期（CRITICAL）**：`new Graph({ container })` 必须在容器挂载后（`onMounted` + `nextTick`）；页签内的画布要在**页签激活后**再初始化；`onBeforeUnmount` 必须 `graph.dispose()` 并置空引用。\n- **数据关联与回写（CRITICAL）**：可视化操作结果必须写回它所属的模块表单数据，**禁止为图数据另建表**。读取用 `GET /lowCode/data/{tableName}/{id}` 后 `graph.fromJSON(...)`；保存时有 id 走 `PUT /lowCode/data/{tableName}/{id}`（更新）、无 id 走 `POST /lowCode/data/{tableName}`（新增），写入 `{ graph_json: JSON.stringify(graph.toJSON()) }`。`graph_json` 必须是关联表中已存在的长文本字段。\n- **自检**：需求含拖拽/编排/拓扑/流程图时，代码中必须出现 `<lc-x6-designer>` 或 `import ... from ''@antv/x6''` 的真实建图调用；只写一个画布容器 `div` 而无 X6 初始化 → 不合格。\n', '\n'))
WHERE `id` = 129 AND `content` LIKE '%## 9. SEO%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 115：追加到末尾
UPDATE `nlqp2t`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面仅在电脑端实现）需求中若出现"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，本手机版页面**不生成**拖拽建图区域，也不引入 lc-x6-designer 与 @antv/x6：改为展示该类数据的只读视图（列表或只读明细），并给出"请在电脑端进行可视化操作"的提示文案。')
WHERE `id` = 115 AND `content` NOT LIKE '%lc-x6-designer%';

-- 314685957855121408：追加到末尾
UPDATE `nlqp2t`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面）若页面设计说明要求"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，使用平台全局组件 <lc-x6-designer>（AntV X6 可视化操作设计器，已注册，直接用标签、无需 import）：用 table-name 关联模块物理表、:id 关联表单数据 ID，节点类型通过 :node-types 传入 [{ type, label, color }]，保存时组件自动把画布数据写入或更新该模块表单记录（有 id 走 PUT /lowCode/data/{tableName}/{id}，无 id 走 POST /lowCode/data/{tableName}）；@save 回传 { graph, recordId }。图数据存图字段默认 graph_json，必须是关联表中已存在的长文本字段，**禁止**为图数据另建表。')
WHERE `id` = 314685957855121408 AND `content` NOT LIKE '%lc-x6-designer%';

-- ===================== product =====================
-- 127：插入到「3、具体提问：」之前
UPDATE `product`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('2.6 可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录；推荐时 belong 必须填写，不能为空。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。\n（6）推荐要求。对适合可视化操作的业务，推荐时必须说明：它关联的模块、画布上需要哪些节点类型（给节点的业务中文名）、节点之间连线的业务含义、保存后需要写入或更新该模块的哪些字段。', '\n'))
WHERE `id` = 127 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305149983517184000：插入到「3、具体提问：」之前
UPDATE `product`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305149983517184000 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305151470142099456：插入到「3、具体提问：」之前
UPDATE `product`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305151470142099456 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 129：插入到「## 9. SEO」之前
UPDATE `product`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('## 9. SEO', `content`), 0, CONCAT('### 8.1 可视化操作页面（AntV X6，需求含拖拽/编排/拓扑时必读）\n- **技术栈**：本项目已引入 `@antv/x6@^3.1.8`；宿主应用已挂载 `window.X6`，产物可直接 import，编译服务会把它替换为宿主实例（不会重复打包）。\n- **允许的 import（只准用这些名字）**：`import { Graph, Selection, Snapline, History, Keyboard, Clipboard, Transform, Dnd, MiniMap } from ''@antv/x6''`。X6 3.x 已把插件统一进主包，**禁止**引用 `@antv/x6-plugin-*`（仍停在 2.x，peer 冲突）、`@antv/x6-vue-shape`、`@antv/x6/es/...` 等子路径；节点内容用 X6 内置 `rect` + `label`。\n- **首选平台组件**：`<lc-x6-designer>`（全局已注册，无需 import）内置节点面板拖拽、连线、撤销重做与缩略图，并自动把画布数据保存回关联模块表。必需属性：`table-name`（关联物理表名，必须来自附录 A 白名单）、`:id`（关联的模块表单数据 ID，为空表示新增）、`graph-field`（存图字段名，默认 `graph_json`）；节点类型用 `:node-types` 传入 `[{ type, label, color }]`。\n- **生命周期（CRITICAL）**：`new Graph({ container })` 必须在容器挂载后（`onMounted` + `nextTick`）；页签内的画布要在**页签激活后**再初始化；`onBeforeUnmount` 必须 `graph.dispose()` 并置空引用。\n- **数据关联与回写（CRITICAL）**：可视化操作结果必须写回它所属的模块表单数据，**禁止为图数据另建表**。读取用 `GET /lowCode/data/{tableName}/{id}` 后 `graph.fromJSON(...)`；保存时有 id 走 `PUT /lowCode/data/{tableName}/{id}`（更新）、无 id 走 `POST /lowCode/data/{tableName}`（新增），写入 `{ graph_json: JSON.stringify(graph.toJSON()) }`。`graph_json` 必须是关联表中已存在的长文本字段。\n- **自检**：需求含拖拽/编排/拓扑/流程图时，代码中必须出现 `<lc-x6-designer>` 或 `import ... from ''@antv/x6''` 的真实建图调用；只写一个画布容器 `div` 而无 X6 初始化 → 不合格。\n', '\n'))
WHERE `id` = 129 AND `content` LIKE '%## 9. SEO%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 115：追加到末尾
UPDATE `product`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面仅在电脑端实现）需求中若出现"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，本手机版页面**不生成**拖拽建图区域，也不引入 lc-x6-designer 与 @antv/x6：改为展示该类数据的只读视图（列表或只读明细），并给出"请在电脑端进行可视化操作"的提示文案。')
WHERE `id` = 115 AND `content` NOT LIKE '%lc-x6-designer%';

-- 314685957855121408：追加到末尾
UPDATE `product`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面）若页面设计说明要求"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，使用平台全局组件 <lc-x6-designer>（AntV X6 可视化操作设计器，已注册，直接用标签、无需 import）：用 table-name 关联模块物理表、:id 关联表单数据 ID，节点类型通过 :node-types 传入 [{ type, label, color }]，保存时组件自动把画布数据写入或更新该模块表单记录（有 id 走 PUT /lowCode/data/{tableName}/{id}，无 id 走 POST /lowCode/data/{tableName}）；@save 回传 { graph, recordId }。图数据存图字段默认 graph_json，必须是关联表中已存在的长文本字段，**禁止**为图数据另建表。')
WHERE `id` = 314685957855121408 AND `content` NOT LIKE '%lc-x6-designer%';

-- ===================== productw =====================
-- 127：插入到「3、具体提问：」之前
UPDATE `productw`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('2.6 可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录；推荐时 belong 必须填写，不能为空。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。\n（6）推荐要求。对适合可视化操作的业务，推荐时必须说明：它关联的模块、画布上需要哪些节点类型（给节点的业务中文名）、节点之间连线的业务含义、保存后需要写入或更新该模块的哪些字段。', '\n'))
WHERE `id` = 127 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305149983517184000：插入到「3、具体提问：」之前
UPDATE `productw`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305149983517184000 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305151470142099456：插入到「3、具体提问：」之前
UPDATE `productw`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305151470142099456 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 129：插入到「## 9. SEO」之前
UPDATE `productw`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('## 9. SEO', `content`), 0, CONCAT('### 8.1 可视化操作页面（AntV X6，需求含拖拽/编排/拓扑时必读）\n- **技术栈**：本项目已引入 `@antv/x6@^3.1.8`；宿主应用已挂载 `window.X6`，产物可直接 import，编译服务会把它替换为宿主实例（不会重复打包）。\n- **允许的 import（只准用这些名字）**：`import { Graph, Selection, Snapline, History, Keyboard, Clipboard, Transform, Dnd, MiniMap } from ''@antv/x6''`。X6 3.x 已把插件统一进主包，**禁止**引用 `@antv/x6-plugin-*`（仍停在 2.x，peer 冲突）、`@antv/x6-vue-shape`、`@antv/x6/es/...` 等子路径；节点内容用 X6 内置 `rect` + `label`。\n- **首选平台组件**：`<lc-x6-designer>`（全局已注册，无需 import）内置节点面板拖拽、连线、撤销重做与缩略图，并自动把画布数据保存回关联模块表。必需属性：`table-name`（关联物理表名，必须来自附录 A 白名单）、`:id`（关联的模块表单数据 ID，为空表示新增）、`graph-field`（存图字段名，默认 `graph_json`）；节点类型用 `:node-types` 传入 `[{ type, label, color }]`。\n- **生命周期（CRITICAL）**：`new Graph({ container })` 必须在容器挂载后（`onMounted` + `nextTick`）；页签内的画布要在**页签激活后**再初始化；`onBeforeUnmount` 必须 `graph.dispose()` 并置空引用。\n- **数据关联与回写（CRITICAL）**：可视化操作结果必须写回它所属的模块表单数据，**禁止为图数据另建表**。读取用 `GET /lowCode/data/{tableName}/{id}` 后 `graph.fromJSON(...)`；保存时有 id 走 `PUT /lowCode/data/{tableName}/{id}`（更新）、无 id 走 `POST /lowCode/data/{tableName}`（新增），写入 `{ graph_json: JSON.stringify(graph.toJSON()) }`。`graph_json` 必须是关联表中已存在的长文本字段。\n- **自检**：需求含拖拽/编排/拓扑/流程图时，代码中必须出现 `<lc-x6-designer>` 或 `import ... from ''@antv/x6''` 的真实建图调用；只写一个画布容器 `div` 而无 X6 初始化 → 不合格。\n', '\n'))
WHERE `id` = 129 AND `content` LIKE '%## 9. SEO%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 115：追加到末尾
UPDATE `productw`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面仅在电脑端实现）需求中若出现"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，本手机版页面**不生成**拖拽建图区域，也不引入 lc-x6-designer 与 @antv/x6：改为展示该类数据的只读视图（列表或只读明细），并给出"请在电脑端进行可视化操作"的提示文案。')
WHERE `id` = 115 AND `content` NOT LIKE '%lc-x6-designer%';

-- 314685957855121408：追加到末尾
UPDATE `productw`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面）若页面设计说明要求"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，使用平台全局组件 <lc-x6-designer>（AntV X6 可视化操作设计器，已注册，直接用标签、无需 import）：用 table-name 关联模块物理表、:id 关联表单数据 ID，节点类型通过 :node-types 传入 [{ type, label, color }]，保存时组件自动把画布数据写入或更新该模块表单记录（有 id 走 PUT /lowCode/data/{tableName}/{id}，无 id 走 POST /lowCode/data/{tableName}）；@save 回传 { graph, recordId }。图数据存图字段默认 graph_json，必须是关联表中已存在的长文本字段，**禁止**为图数据另建表。')
WHERE `id` = 314685957855121408 AND `content` NOT LIKE '%lc-x6-designer%';

-- ===================== qiyepeixun =====================
-- 127：插入到「3、具体提问：」之前
UPDATE `qiyepeixun`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('2.6 可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录；推荐时 belong 必须填写，不能为空。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。\n（6）推荐要求。对适合可视化操作的业务，推荐时必须说明：它关联的模块、画布上需要哪些节点类型（给节点的业务中文名）、节点之间连线的业务含义、保存后需要写入或更新该模块的哪些字段。', '\n'))
WHERE `id` = 127 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305149983517184000：插入到「3、具体提问：」之前
UPDATE `qiyepeixun`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305149983517184000 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 305151470142099456：插入到「3、具体提问：」之前
UPDATE `qiyepeixun`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('3、具体提问：', `content`), 0, CONCAT('可视化操作页面。\n可视化操作页面是指用户通过拖拽、连线等图形化操作完成数据处理与业务处理的页面：用户在画布上从左侧节点面板拖拽节点、把节点连成流程或拓扑，操作结果保存后写入（或更新）对应模块表单的数据。\n（1）适用场景。工艺流程编排、设备或网络拓扑配置、审批链路与组织关系配置、任务分解与排程，以及任何需要"先画图、再落数据"的业务。\n（2）与其它页面的区别。数据列表页只读展示、数据详情页修改单条字段；可视化操作页面以图形为操作载体，图本身就是业务数据，因此推荐时必须指明它关联的模块（belong 不能为空）。\n（3）数据关联。可视化操作页面必须与某个模块的表单数据关联：图数据与该模块的记录是同一条数据，保存图即写入或更新该记录。\n（4）实现组件。平台提供 lc-x6-designer（AntV X6 可视化操作设计器），内置节点面板拖拽、连线、撤销重做与缩略图，并通过 table-name / id 自动把画布数据保存回模块表。\n（5）页面类型。推荐这类页面时，type 字段统一写"可视化操作页"。', '\n'))
WHERE `id` = 305151470142099456 AND `content` LIKE '%3、具体提问：%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 129：插入到「## 9. SEO」之前
UPDATE `qiyepeixun`.`ai_prompt`
SET `content` = INSERT(`content`, LOCATE('## 9. SEO', `content`), 0, CONCAT('### 8.1 可视化操作页面（AntV X6，需求含拖拽/编排/拓扑时必读）\n- **技术栈**：本项目已引入 `@antv/x6@^3.1.8`；宿主应用已挂载 `window.X6`，产物可直接 import，编译服务会把它替换为宿主实例（不会重复打包）。\n- **允许的 import（只准用这些名字）**：`import { Graph, Selection, Snapline, History, Keyboard, Clipboard, Transform, Dnd, MiniMap } from ''@antv/x6''`。X6 3.x 已把插件统一进主包，**禁止**引用 `@antv/x6-plugin-*`（仍停在 2.x，peer 冲突）、`@antv/x6-vue-shape`、`@antv/x6/es/...` 等子路径；节点内容用 X6 内置 `rect` + `label`。\n- **首选平台组件**：`<lc-x6-designer>`（全局已注册，无需 import）内置节点面板拖拽、连线、撤销重做与缩略图，并自动把画布数据保存回关联模块表。必需属性：`table-name`（关联物理表名，必须来自附录 A 白名单）、`:id`（关联的模块表单数据 ID，为空表示新增）、`graph-field`（存图字段名，默认 `graph_json`）；节点类型用 `:node-types` 传入 `[{ type, label, color }]`。\n- **生命周期（CRITICAL）**：`new Graph({ container })` 必须在容器挂载后（`onMounted` + `nextTick`）；页签内的画布要在**页签激活后**再初始化；`onBeforeUnmount` 必须 `graph.dispose()` 并置空引用。\n- **数据关联与回写（CRITICAL）**：可视化操作结果必须写回它所属的模块表单数据，**禁止为图数据另建表**。读取用 `GET /lowCode/data/{tableName}/{id}` 后 `graph.fromJSON(...)`；保存时有 id 走 `PUT /lowCode/data/{tableName}/{id}`（更新）、无 id 走 `POST /lowCode/data/{tableName}`（新增），写入 `{ graph_json: JSON.stringify(graph.toJSON()) }`。`graph_json` 必须是关联表中已存在的长文本字段。\n- **自检**：需求含拖拽/编排/拓扑/流程图时，代码中必须出现 `<lc-x6-designer>` 或 `import ... from ''@antv/x6''` 的真实建图调用；只写一个画布容器 `div` 而无 X6 初始化 → 不合格。\n', '\n'))
WHERE `id` = 129 AND `content` LIKE '%## 9. SEO%' AND `content` NOT LIKE '%lc-x6-designer%';

-- 115：追加到末尾
UPDATE `qiyepeixun`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面仅在电脑端实现）需求中若出现"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，本手机版页面**不生成**拖拽建图区域，也不引入 lc-x6-designer 与 @antv/x6：改为展示该类数据的只读视图（列表或只读明细），并给出"请在电脑端进行可视化操作"的提示文案。')
WHERE `id` = 115 AND `content` NOT LIKE '%lc-x6-designer%';

-- 314685957855121408：追加到末尾
UPDATE `qiyepeixun`.`ai_prompt`
SET `content` = CONCAT(`content`, '\n', '（可视化操作页面）若页面设计说明要求"拖拽 / 可视化操作 / 节点编排 / 拓扑配置 / 画流程图"，使用平台全局组件 <lc-x6-designer>（AntV X6 可视化操作设计器，已注册，直接用标签、无需 import）：用 table-name 关联模块物理表、:id 关联表单数据 ID，节点类型通过 :node-types 传入 [{ type, label, color }]，保存时组件自动把画布数据写入或更新该模块表单记录（有 id 走 PUT /lowCode/data/{tableName}/{id}，无 id 走 POST /lowCode/data/{tableName}）；@save 回传 { graph, recordId }。图数据存图字段默认 graph_json，必须是关联表中已存在的长文本字段，**禁止**为图数据另建表。')
WHERE `id` = 314685957855121408 AND `content` NOT LIKE '%lc-x6-designer%';
