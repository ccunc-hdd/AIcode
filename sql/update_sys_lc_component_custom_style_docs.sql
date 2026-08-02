-- ============================================================
-- AI低代码平台：更新 sys_lc_component 自定义组件文档
-- 规范新增：
-- 1. 还原插槽入口：还原 card, default, toolbar, operation, action, footer 等核心插槽入口与作用域参数
-- 2. 原生样式透传：支持直接在组件上挂载 class / style
-- 3. 显式属性支持：支持 custom-class / custom-style (或 customClass/customStyle)
-- 4. CSS 深度穿透：支持在父页面 scoped style 中使用 :deep(.lc-xxx-container) 修改内部与外壳样式
-- ============================================================

-- 1. LcList (低代码列表组件)
UPDATE `sys_lc_component` SET `doc_content` = '### LcList（低代码列表组件）
- 编码：`LcList`
- 分类：数据列表
- 描述：支持海量数据呈现的高性能低代码数据表格/卡片容器。集成搜索过滤面板、标准分页栏、左侧分类架构树、自定义行/工具栏按钮等。

#### 插槽 (Slots)
- `card` / `default` (作用域参数 `:row="row"`, `:columns="columns"`)：自定义列表项/卡片渲染插槽，可完整覆盖默认的卡片渲染内容。
- `toolbar` (作用域参数 `:selectedRows="selectedRows"`)：顶部工具栏动作扩展插槽。
- `operation` / `action` (作用域参数 `:row="row"`)：卡片/数据行操作按钮插槽。

#### 样式与父页面定制规范
- **父页面修改样式**：组件为单根节点封装，支持直接挂载 `class` 与 `style`；同时支持传递 `:custom-class` 与 `:custom-style`。
- **CSS 深度穿透**：根容器类名为 `.lc-list-container`，父页面可在 `<style scoped>` 中通过 `:deep(.lc-list-container)` 穿透覆盖布局与高度。

#### Props

| 属性名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| `table-name` | String | 条件必填 | - | 绑定的物理表名 |
| `service-code` | String | 条件必填 | - | 自定义数据服务编码 |
| `custom-class` | String | 否 | \'\' | 自定义 Class 类名 |
| `custom-style` | String/Object | 否 | \'\' | 自定义 Style 样式 |
| `show-tree` | Boolean | 否 | false | 是否显示左侧分类树 |
| `tree-table-name` | String | 否 | \'\' | 左侧分类树物理表名 |
| `tree-relation-field` | String | 否 | \'categoryId\' | 关联外键列名 |
| `tree-title` | String | 否 | \'组织与分类架构\' | 分类树标题 |
| `default-query-params` | Object | 否 | {} | 默认查询参数（支持物理列名+后缀，如 `status_ne: \'0\'`） |
| `toolbar-buttons` | Array | 否 | [\'add\',\'edit\',\'copy\',\'batchDelete\'] | 工具栏按钮配置 |
| `row-buttons` | Array | 否 | [\'view\', \'edit\', \'delete\'] | 行操作按钮配置 |
', `update_time` = NOW() WHERE `component_code` = 'LcList';

-- 2. LcForm (低代码表单组件)
UPDATE `sys_lc_component` SET `doc_content` = '### LcForm（低代码表单组件）
- 编码：`LcForm`
- 分类：表单/详情
- 描述：用于根据实体模型元数据自动渲染并绑定表单字段，支持自适应栅格排版、输入控件自动路由与必填项校验。

#### 插槽 (Slots)
- `default` (作用域参数 `:form="form"`, `:mode="mode"`)：自定义表单项扩展插槽。
- `footer` / `action` (作用域参数 `:form="form"`, `:mode="mode"`, `:submit="submit"`)：底部保存与按钮操作控制插槽。

#### 样式与父页面定制规范
- **父页面修改样式**：组件为单根节点封装，支持直接挂载 `class` 与 `style`；同时支持传递 `:custom-class` 与 `:custom-style`。
- **CSS 深度穿透**：根容器类名为 `.lc-form-wrapper`，父页面可在 `<style scoped>` 中通过 `:deep(.lc-form-wrapper)` 穿透覆盖表单排版样式。

#### Props

| 属性名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| `table-name` | String | 是 | - | 绑定的物理表名 |
| `id` | String/Number | 否 | null | 记录主键 ID（编辑/查看模式） |
| `mode` | String | 否 | \'add\' | 表单模式：`add` / `edit` / `view` |
| `custom-class` | String | 否 | \'\' | 自定义 Class 类名 |
| `custom-style` | String/Object | 否 | \'\' | 自定义 Style 样式 |
| `layout-mode` | String | 否 | \'standard\' | 布局密度模式：`standard` / `compact` |
| `extra-data` | Object | 否 | {} | 传递给表单的额外参数对象 |
', `update_time` = NOW() WHERE `component_code` = 'LcForm';

-- 3. LcStats (统计指标卡片组件)
UPDATE `sys_lc_component` SET `doc_content` = '### LcStats（统计指标卡片组件）
- 编码：`LcStats`
- 分类：数据展示
- 描述：快速拉取 SQL 数据服务并渲染聚合指标卡片。支持简单单值大字与多卡片网格布局，内置炫彩、亮白、暗色等多种视觉主题。

#### 插槽 (Slots)
- `item` / `default` (作用域参数 `:item="item"`, `:index="index"`)：自定义单项指标卡片渲染插槽。

#### 样式与父页面定制规范
- **父页面修改样式**：支持直接挂载 `class`、`style` 以及传递 `:custom-class` 与 `:custom-style`。
- **CSS 深度穿透**：根容器类名为 `.lc-stats`，父页面可在 `<style scoped>` 中通过 `:deep(.lc-stats)` 覆盖内衬与卡片间距。

#### Props

| 属性名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| `service-code` | String | 是 | - | 数据服务编码（SQL 执行标识） |
| `params` | Object | 否 | {} | 数据服务请求参数 |
| `layout` | String | 否 | \'grid\' | 布局模式：`simple` (单值) / `grid` (网格) |
| `cols` | Number | 否 | 4 | 网格平分列数 (1, 2, 3, 4, 6) |
| `custom-class` | String | 否 | \'\' | 自定义 Class 类名 |
| `custom-style` | String/Object | 否 | \'\' | 自定义 Style 样式 |
', `update_time` = NOW() WHERE `component_code` = 'LcStats';
