-- =============================================================================
-- 可视化操作能力（AntV X6）组件元数据
-- 组件：LcX6Designer（可视化操作设计器）
-- 说明：本脚本可重复执行；已存在同 component_code 时只更新文档与描述，不重复插入。
-- 依赖：huidiandian-ui 已引入 @antv/x6（见 package.json），并在 main.js 挂载 window.X6。
-- =============================================================================

-- 1) 组件元数据（供「一键编写 / 前端开发」提示词注入组件文档）
INSERT INTO `sys_lc_component`
  (`component_name`, `component_code`, `category`, `icon`, `description`, `doc_content`, `status`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `backend_type`, `owner_app`, `is_market`)
VALUES
  ('可视化操作设计器', 'LcX6Designer', 'data', 'Share', '基于 AntV X6 的拖拉拽可视化操作设计器。支持从左侧节点面板拖拽建图、连线、撤销重做与缩略图，并将画布数据保存回关联的模块表单记录，实现可视化操作与表单数据的关联。', '# 🧩 LcX6Designer 可视化操作设计器（AntV X6）\n\n## 1. 介绍\n`LcX6Designer` 基于 AntV X6 图编辑引擎封装，用于在低代码页面中提供**拖拉拽的可视化操作区**：从左侧节点面板拖拽节点到画布、连线、移动与缩放、撤销重做，并把画布数据**保存回关联的模块表单记录**。\n适用场景：流程编排、工艺路线设计、网络/设备拓扑配置、组织与关系维护、审批链路配置等「先画图、再落数据」的业务场景。\n\n## 2. 核心属性 (Props)\n| 属性名 | 类型 | 默认值 | 必填 | 说明 |\n| :--- | :--- | :--- | :--- | :--- |\n| tableName | String | \'\' | 是 | 关联的模块物理表名，图数据写入该表 |\n| id | String/Number | - | 否 | 关联的模块表单数据 ID；有值按「更新」写回，无值按「新增」创建记录 |\n| graphField | String | \'graph_json\' | 否 | 图数据存储字段名（物理表中需存在长文本字段） |\n| nodeTypes | Array | [] | 是 | 左侧可拖拽节点类型：[{ type, label, color, width, height }] |\n| title | String | \'\' | 否 | 组件标题 |\n| height | String | \'560px\' | 否 | 画布高度 |\n| mode | String | \'edit\' | 否 | edit 可编辑 / view 只读 |\n| showSave | Boolean | true | 否 | 是否显示保存按钮 |\n| minimap | Boolean | false | 否 | 是否显示缩略图 |\n| extraData | Object | {} | 否 | 保存时附加写入的其它业务字段 |\n\n## 3. 事件\n| 事件名 | 参数 | 说明 |\n| :--- | :--- | :--- |\n| save | { graph, recordId } | 保存成功后触发，graph 为画布 JSON |\n| success | recordId | 保存成功后触发，便于父页面刷新 |\n| node-click | nodeData | 点击节点 |\n| change | graphJson | 图结构变化 |\n\n## 4. 数据关联与回写机制（关键）\n- 挂载时若传入 `id`，组件执行 `GET /lowCode/data/{tableName}/{id}`，读取该记录并把 `graphField` 字段的值渲染为画布；\n- 点击保存时：有 `id` → `PUT /lowCode/data/{tableName}/{id}`（更新）；无 `id` → `POST /lowCode/data/{tableName}`（新增）；\n- 写入内容：`{ [graphField]: JSON.stringify(graph.toJSON()), ...extraData }`；\n- 因此**可视化操作结果与模块表单数据是同一条记录**，表单页修改同一字段即可联动。\n\n## 5. 使用前置条件\n1. 关联物理表需有一个长文本字段用于存图（默认 `graph_json`，类型 `longtext`/`text`）；\n2. `table-name` 必须是字段白名单（附录 A）中的真实表名，禁止臆造。\n\n## 6. 示例代码\n```html\n<lc-x6-designer\n  table-name="lc_gylx"\n  :id="form.id"\n  graph-field="graph_json"\n  title="工艺路线编排"\n  height="600px"\n  :node-types="[\n    { type: \'cut\', label: \'下料\', color: \'#409eff\' },\n    { type: \'weld\', label: \'焊接\', color: \'#67c23a\' },\n    { type: \'paint\', label: \'喷涂\', color: \'#e6a23c\' }\n  ]"\n  @save="onGraphSave"\n  @success="loadDetail"\n/>\n```\n', '0', 15, 'admin', NOW(), 'admin', NOW(), '可视化操作设计器', 'NONE', 'main', '0')
ON DUPLICATE KEY UPDATE
  component_name = VALUES(component_name),
  category = VALUES(category),
  icon = VALUES(icon),
  description = VALUES(description),
  doc_content = VALUES(doc_content),
  status = VALUES(status),
  remark = VALUES(remark),
  update_by = VALUES(update_by),
  update_time = NOW();

-- 2) 关联物理表需提供存图字段（按业务模块实际表名调整后执行）
-- ALTER TABLE `lc_xxx` ADD COLUMN `graph_json` LONGTEXT NULL COMMENT '可视化操作图数据(JSON)';

-- 3) 若线上库未同步 doc_content 列（旧版本 DDL），先补列：
-- ALTER TABLE `sys_lc_component` ADD COLUMN `doc_content` TEXT NULL COMMENT '组件使用详细说明 (Markdown格式)' AFTER `description`;
-- ALTER TABLE `sys_lc_component` ADD COLUMN `order_num` INT NULL DEFAULT 0 COMMENT '排序' AFTER `status`;

-- 4) 清理组件文档缓存（服务端按 Redis 键缓存，执行后由管理端或重启自动刷新）
-- DEL 低代码平台 Redis：lowcode:component:doc:lcx6designer、lowcode:component:doc:write_pipeline、lowcode:component:doc:all
