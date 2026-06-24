### LcRelateFormList (低代码表单关联子表列表/详情页签组件)
- **作用**：常用于详情页。自动解析当前表下所有 `isDetail === 1` 且属于 `input-relate` 的关联字段，以 Tab 页签方式展示，根据关联的数据量自动渲染为 LcForm (单条数据) 或 LcList (多条数据)。
- **属性**：
  - `table-name` (String, 必填): 物理主表名（如 'lc_order'）。
  - `id` / `main-id` (Number/String, 必填): 关联的主表记录 ID（详情查看或编辑时必填）。
  - `v-model` (String): 新增模式时绑定临时记录数据值（通常留空即可）。
