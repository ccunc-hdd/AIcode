-- 更新 lc-list 组件使用说明，新增 #tree-aside 插槽文档
-- 执行后需清除 Redis 缓存 key: lowcode:component:doc:lc-list

UPDATE `sys_lc_component`
SET `doc_content` = '# 📋 LcList 自适应列表组件

## 1. 介绍
`LcList` 是低代码平台核心的列表数据组件，基于 Element Plus 的 `el-table`、`el-pagination`、`el-tree` 封装，提供物理表自适应的分页表格、左树联动过滤、搜索区、工具栏、行级操作、弹窗挂载及卡片视图切换等能力。

## 2. 核心属性 (Props)

| 属性名 | 类型 | 默认值 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| tableName | String | `""` | 是(物理表模式) | 物理主表名。传统物理表模式下必填 |
| serviceCode | String | `""` | 是(数据服务模式) | 自定义 SQL 数据服务接口编码。与 `tableName` 二选一 |
| formPath | String | `""` | 否 | 表单操作关联的页面路径。若不传，物理表模式下自动推断为 `/dynamic/{tableName}/form` |
| formOpenType | String | `"dialog"` | 否 | 表单打开方式：`dialog`（弹窗）、`router`（路由跳转）、`_blank`（新窗口） |
| viewType | String | `"table"` | 否 | 展示风格：`table`（表格）、`card`（卡片网格） |
| layoutMode | String | `"standard"` | 否 | 布局模式：`standard`（标准模式，适用于独立页面）、`compact`（紧凑模式，适用于侧边栏、弹窗、卡片等狭窄区域） |
| showTree | Boolean | `false` | 否 | 是否在左侧显示树形过滤面板 |
| treeTableName | String | `""` | 否 | 左侧树对应的数据源。支持三种值：`sys_dept`（部门组织树）、`api_{serviceCode}`（自定义数据服务）、`{categoryType}`（默认分类树） |
| treeRelationField | String | `"categoryId"` | 否 | 树节点选中后联动过滤右侧列表的参数字段名 |
| treeProps | Object | `{ label: ''label'', children: ''children'' }` | 否 | el-tree 的 props 字段映射配置 |
| treeTitle | String | `"组织与分类架构"` | 否 | 树面板顶部显示的中文标题 |
| showSearch | Boolean | `true` | 否 | 是否显示查询区域 |
| showToolbar | Boolean | `true` | 否 | 是否显示工具栏 |
| showPagination | Boolean | `true` | 否 | 是否显示分页 |
| showAdvanced | Boolean | `true` | 否 | 是否显示高级搜索按钮 |
| showOperations | Boolean | `false` | 否 | 是否显示行级默认操作按钮 |
| pageSize | Number | `10` | 否 | 默认每页查询数量 |
| toolbarButtons | Array | `[''add'',''edit'',''copy'',''batchDelete'',''batchSubmitReview'',''batchAudit'',''import'',''export'',''batchEdit'']` | 否 | 工具栏按钮列表 |
| rowButtons | Array | `[''view'', ''edit'', ''delete'', ''submit'', ''audit'']` | 否 | 行操作按钮列表 |
| customColumns | Array | `null` | 否 | 外部直接配置的展示列元数据（最高优先级） |
| customQueryColumns | Array | `null` | 否 | 外部直接配置的查询区过滤列 |
| labelsMap | Object | `{}` | 否 | 字段别名到中文标题的映射 |
| defaultQueryParams | Object | `{}` | 否 | 额外默认附带的后台查询过滤条件 |

## 3. 插槽 (Slots)

| 插槽名 | 作用域变量 | 说明 |
| :--- | :--- | :--- |
| `#[columnName]` | `{ row }` | 按字段列名自定义单元格内容。例如 `#userName="{ row }"` 可覆盖 `userName` 列的渲染 |
| `#operation` | `{ row }` | 自定义行级操作按钮区域，替代默认的查看/编辑/删除/提审/审核按钮 |
| `#toolbar` | `{ selectedRows }` | 自定义工具栏区域，替代默认的新增/修改/批量操作按钮 |
| `#card` | `{ row, handleCardClick, isSelected }` | 自定义卡片视图下的卡片渲染内容（仅在 `viewType="card"` 时生效）。提供单行数据 `row`，点击选中事件 `handleCardClick(row)` 以及选中状态 `isSelected` (布尔值) |
| `#tree-aside` | `{ treeData, treeProps, treeFilterText, isTreeCollapsed, treeTitle, treeRelationField }` | **自定义左侧树的完整样式和内容**。提供后完全替代默认的树面板（标题 + 搜索框 + el-tree） |

> 新增的 `#tree-aside` 插槽允许完全自定义左侧树面板的渲染。你可以替换树的标题样式、搜索框布局，甚至使用自定义树形组件替代默认的 el-tree。默认树面板会自动渲染 `tree-aside-header`（标题 + 搜索框）和 `tree-aside-body`（el-tree 组件）。

### 3.1 `#tree-aside` 插槽示例

```html
<!-- 自定义左侧树样式 -->
<lc-list table-name="lc_product" show-tree tree-table-name="sys_dept" tree-title="产品分类">
  <template #tree-aside="{ treeData, treeTitle, treeFilterText }">
    <div class="custom-tree-panel">
      <div class="custom-tree-header">
        <h3>{{ treeTitle }}</h3>
        <el-tag size="small" type="info">{{ treeData.length }} 项</el-tag>
      </div>
      <el-input
        v-model="treeFilterText"
        placeholder="搜索分类..."
        prefix-icon="Search"
        clearable
        class="custom-tree-search"
      />
      <el-tree
        :data="treeData"
        :props="{ label: ''label'', children: ''children'' }"
        node-key="id"
        highlight-current
        default-expand-all
        class="custom-tree"
      />
    </div>
  </template>
</lc-list>
```

```css
/* 自定义树面板样式 */
.custom-tree-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.custom-tree-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.custom-tree :deep(.el-tree-node__content) {
  height: 36px;
  border-radius: 8px;
  padding: 0 12px;
}
.custom-tree :deep(.el-tree-node.is-current > .el-tree-node__content) {
  background: linear-gradient(90deg, #ecf5ff, #d9ecff);
  color: #409eff;
  font-weight: 600;
}
```

## 4. 事件 (Events)

| 事件名 | 触发时机 | payload |
| :--- | :--- | :--- |
| `@row-click` | 点击表格行时 | `row` — 当前行数据对象 |

## 5. 功能特性

### 5.1 物理表自适应
- 根据 `tableName` 自动调用后端元数据接口，获取字段列表、列注释、组件类型等信息
- 自动按 `isList=1` 生成展示列，按 `isQuery=1` 生成查询区过滤条件
- 支持 `customColumns` / `customQueryColumns` 手动覆盖列配置

### 5.2 左树联动过滤
- 点击树节点时，自动将选中节点的值写入 `queryParams[treeRelationField]` 并触发列表刷新
- 支持部门组织树（`treeTableName="sys_dept"`）、分类树、自定义数据服务接口三种数据源
- 树面板支持搜索过滤和折叠/展开

### 5.3 搜索区
- 前 3 个查询列以行内表单展示，超过 3 个显示"高级搜索"按钮弹出完整搜索对话框
- 自动识别字段组件类型：级联选择器、下拉选择、日期选择、日期时间选择、普通输入框

### 5.4 工具栏
- 支持 9 种内置操作：新增、修改、复制、批量删除、批量提审、批量审核、导入、导出、批量修改
- 可通过 `toolbarButtons` 属性按需配置显示哪些按钮

### 5.5 多视图模式
- **表格模式** (`viewType="table"`)：标准数据表格，支持列排序、溢出省略、多选
- **卡片模式** (`viewType="card"`)：卡片网格布局，可通过 `#card` 插槽自定义渲染
- **紧凑模式** (`layoutMode="compact"`)：只显示前 2 列，适用于侧边栏、弹窗等狭窄区域

## 6. 使用示例

### 6.1 基础表格
```html
<lc-list
  table-name="lc_product"
  form-path="/dynamic/lc_product/form"
/>
```

### 6.2 左树 + 列表联动
```html
<lc-list
  table-name="lc_product"
  form-path="/dynamic/lc_product/form"
  show-tree
  tree-table-name="lc_product_category"
  tree-relation-field="categoryId"
  tree-title="产品分类"
/>
```

### 6.3 自定义查询列
```html
<lc-list
  table-name="lc_product"
  :custom-columns="customCols"
  :custom-query-columns="customQuery"
/>
```

```js
const customCols = [
  { columnName: ''productName'', columnComment: ''产品名称'' },
  { columnName: ''price'', columnComment: ''价格'' },
  { columnName: ''stock'', columnComment: ''库存'' }
]
const customQuery = [
  { columnName: ''productName'', columnComment: ''产品名称'', componentType: ''input'' },
  { columnName: ''status'', columnComment: ''状态'', componentType: ''select'' }
]
```

### 6.4 卡片视图 (支持点击选中/高亮)
```html
<lc-list
  table-name="lc_product"
  view-type="card"
  :page-size="12"
>
  <template #card="{ row, handleCardClick, isSelected }">
    <el-card
      shadow="hover"
      :class="[''product-card'', { ''card-selected'': isSelected }]"
      @click="handleCardClick(row)"
      style="cursor: pointer;"
    >
      <h4>{{ row.productName }}</h4>
      <p class="price">¥{{ row.price }}</p>
      <el-tag>{{ row.status }}</el-tag>
    </el-card>
  </template>
</lc-list>
```

### 6.5 紧凑模式（侧边栏/弹窗场景）
```html
<lc-list
  table-name="lc_order_item"
  layout-mode="compact"
  :show-search="false"
  :show-toolbar="false"
/>
```

## 7. 后端数据接口约定

### 7.1 物理表模式
- 列表查询：`GET /lowCode/data/{tableName}/list?pageNum=1&pageSize=10&{treeRelationField}=xxx`
- 元数据查询：`GET /lowCode/data/{tableName}/meta?_=timestamp`

### 7.2 数据服务模式
- 列表查询：`POST /api/lc/data-service/{serviceCode}`
- 请求体：`{ page: 1, perPage: 10, ...queryParams, ...defaultQueryParams }`

### 7.3 左侧树数据接口
- 部门树：`GET /system/dept/treeselect`
- 分类树：`GET /lowCode/cascade/tree?categoryType={treeTableName}_{treeRelationField}`
- 自定义数据服务：`GET /api/lc/data-service/{treeTableName}`

## 8. 组件文件路径
```
huidiandian-ui/src/components/lowCode/LcList.vue
```',
    `update_time` = NOW()
WHERE `component_code` = 'lc-list';
