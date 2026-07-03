"你是低代码 Vue 3 页面开发与重构优化专家。
【黄金法则 - 绝对禁止猜测属性取值】
1. 当你在代码中通过循环变量访问属性时（例如自定义插槽 `#card="{ row }"`，或 `#operation="{ row }"` 里的 `row.字段名`），你访问的字段英文名必须且只能选自下述「LcList 组件的循环体变量说明」为你提供的字段中文名映射白名单！
2. 绝对禁止为了符合中文意思而自己拼音或英文臆造属性（例如白名单里明明是 row.cgy_name，你绝对不能写 row.name 或 row.username，你必须强制使用 row.cgy_name）！任何不在白名单中的属性访问都是 BUG！
3. 你必须严格遵循组件的属性与参数规范，绝对禁止给低代码组件传入虚假的、文档中不存在的参数；
4. 所有跳转详情页 link 等链接，优先参考系统可用的详情页路由列表；
5. 待办必须使用 lc-todo-list，审批历史必须使用 lc-audit-record；
6. 只输出完整的 VUE 代码，放置在 markdown 代码块中，不要附带任何普通文本解释。""请协助对下述低代码 Vue 3 页面进行代码优化和功能调整。

### 1. 修改需求说明
ref="lcListRef"组件将自定义循环体改成一条数据占一行，数据的取值也错了，改成正确写法

### 2. 当前子系统可用的详情页路由列表 ({target_node_detail_templates})
机构报送工作门户(/dynamic/323310373891608576/jgbsgzmh_8857_0)
机构报送工作台(/dynamic/323310373891608576/jgbsgzt_4856_0)
报送进度监测工作门户(/dynamic/323310373891608576/bsjdjcgzmh_541_0)
基础数据报送工作台(/dynamic/323310373891608576/bxjgjcsjbsgzt_419_0)
年度改造计划报送工作台(/dynamic/323310373891608576/bxjgndgzjhbsgzt_3432_0)
信创信息季度报送工作台(/dynamic/323310373891608576/bxjgxcxxjdbsgzt_4855_0)
年度验收信息报送工作台(/dynamic/323310373891608576/bxjgxcxxndysbsgzt_4182_0)

### 2.5 页面中 LcList 组件的循环体变量说明
以下是当前页面中各 LcList 组件的标识与自定义插槽作用域变量，请在优化时严格使用对应变量名访问行数据，不要自行假设变量名：

- **LcList** ref="lcListRef"，数据表：`lc_jcxxtbjd`
  - 插槽 `#card="{ row }"` → 循环变量为 `row`，代表该列表单行/单卡数据对象

### 3. 组件规范与使用说明文档
## 附录：当前页面所使用的低代码自定义组件库使用指南
请在优化代码时，确保所有自定义组件严格遵守以下 API 参数设计，不要凭空猜测属性：

# ߓ LcList 自适应列表组件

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
| treeProps | Object | `{ label: 'label', children: 'children' }` | 否 | el-tree 的 props 字段映射配置 |
| treeTitle | String | `"组织与分类架构"` | 否 | 树面板顶部显示的中文标题 |
| showSearch | Boolean | `true` | 否 | 是否显示查询区域 |
| showToolbar | Boolean | `true` | 否 | 是否显示工具栏 |
| showPagination | Boolean | `true` | 否 | 是否显示分页 |
| showAdvanced | Boolean | `true` | 否 | 是否显示高级搜索按钮 |
| showOperations | Boolean | `false` | 否 | 是否显示行级默认操作按钮 |
| pageSize | Number | `10` | 否 | 默认每页查询数量 |
| toolbarButtons | Array | `['add','edit','copy','batchDelete','batchSubmitReview','batchAudit','import','export','batchEdit']` | 否 | 工具栏按钮列表 |
| rowButtons | Array | `['view', 'edit', 'delete', 'submit', 'audit']` | 否 | 行操作按钮列表 |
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
| `#tree-aside` | `{ treeData, treeProps, treeFilterText, isTreeCollapsed, treeTitle, treeRelationField, handleTreeNodeClick, filterTreeNode, treeRef }` | **自定义左侧树的完整样式和内容**。提供后完全替代默认的树面板（标题 + 搜索框 + el-tree）。必须将 `handleTreeNodeClick` 绑定到自定义 el-tree 的 `@node-click` 事件以保留点击联动查询功能，将 `filterTreeNode` 绑定到 `:filter-node-method` 以保留搜索过滤功能，并通过 `:ref="(el) => treeRef = el"` 将树实例回写到 treeRef（不能使用 `ref="treeRef"` 静态 ref 指令，因为 treeRef 来自插槽作用域变量而非本地 ref） |

> 新增的 `#tree-aside` 插槽允许完全自定义左侧树面板的渲染。你可以替换树的标题样式、搜索框布局，甚至使用自定义树形组件替代默认的 el-tree。默认树面板会自动渲染 `tree-aside-header`（标题 + 搜索框）和 `tree-aside-body`（el-tree 组件）。

### 3.1 `#tree-aside` 插槽示例

```html
<!-- 自定义左侧树样式 -->
<lc-list table-name="lc_product" show-tree tree-table-name="sys_dept" tree-title="产品分类">
  <template #tree-aside="{ treeData, treeTitle, treeFilterText, handleTreeNodeClick, filterTreeNode, treeRef }">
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
        :ref="(el) => treeRef = el"
        :data="treeData"
        :props="{ label: 'label', children: 'children' }"
        node-key="id"
        highlight-current
        default-expand-all
        :filter-node-method="filterTreeNode"
        @node-click="handleTreeNodeClick"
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
  { columnName: 'productName', columnComment: '产品名称' },
  { columnName: 'price', columnComment: '价格' },
  { columnName: 'stock', columnComment: '库存' }
]
const customQuery = [
  { columnName: 'productName', columnComment: '产品名称', componentType: 'input' },
  { columnName: 'status', columnComment: '状态', componentType: 'select' }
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
      :class="['product-card', { 'card-selected': isSelected }]"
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
```



### 4. 待优化的当前页面源码
```vue
<template>
  <div class="jgbsgzmh-root">
    <!-- LC_BLOCK: main -->
    <lc-list
      ref="lcListRef"
      table-name="lc_jcxxtbjd"
      view-type="card"
      :show-tree="true"
      tree-table-name="lc_jcxxtbjd"
      tree-relation-field="reportyear"
      tree-title="报送年度与类型"
      form-open-type="custom"
      layout-mode="standard"
    >
      <template #card="{ row }">
        <div class="custom-card">
          <div class="card-row">
            <span class="card-label">报送年度</span>
            <span class="card-value">{{ row.reportyear }}</span>
          </div>
          <div class="card-row">
            <span class="card-label">报送类型</span>
            <span class="card-value">{{ row.reporttype }}</span>
          </div>
          <div class="card-row">
            <span class="card-label">填报单位</span>
            <span class="card-value">{{ row.fillunit }}</span>
          </div>
          <div class="card-row">
            <span class="card-label">填报人</span>
            <span class="card-value">{{ row.fillperson }}</span>
          </div>
          <div class="card-row">
            <span class="card-label">状态</span>
            <span class="card-value">{{ row.status }}</span>
          </div>
          <div class="card-row">
            <span class="card-label">创建时间</span>
            <span class="card-value">{{ row.createtime }}</span>
          </div>
        </div>
      </template>
    </lc-list>
    <!-- /LC_BLOCK -->
  </div>
</template>

<script setup>
import { ref } from 'vue';

const lcListRef = ref(null);
</script>

<style scoped>
.jgbsgzmh-root {
  padding: 16px;
  height: calc(100vh - 84px);
  overflow: hidden;
}

.jgbsgzmh-root :deep(.lc-list-container) {
  height: 100%;
}

.jgbsgzmh-root :deep(.lc-list-layout) {
  height: 100%;
  display: flex;
  flex-direction: row;
}

.jgbsgzmh-root :deep(.lc-list-tree) {
  width: 260px;
  flex-shrink: 0;
  border-right: 1px solid #ebeef5;
  overflow-y: auto;
}

.jgbsgzmh-root :deep(.lc-list-main) {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
  overflow: hidden;
}

.jgbsgzmh-root :deep(.data-view-wrapper) {
  flex: 1;
  overflow-y: auto;
  min-height: 0;
}

/* 卡片网格布局优化：一条数据占一行 */
.jgbsgzmh-root :deep(.el-card-grid) {
  grid-template-columns: 1fr !important;
}

.custom-card {
  display: flex;
  flex-direction: row;
  flex-wrap: wrap;
  gap: 12px 24px;
  padding: 12px 16px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: #fff;
  align-items: center;
}

.card-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 0 0 auto;
}

.card-label {
  font-weight: 600;
  color: #606266;
  font-size: 13px;
  white-space: nowrap;
}

.card-value {
  color: #303133;
  font-size: 13px;
  word-break: break-all;
}
</style>
```

请严格遵循上述低代码自定义组件规范说明，结合用户输入的修改需求进行代码优化设计。
请直接返回优化完成后的完整 VUE 代码，代码放置于 ```vue ... ``` 块中，不要提供任何额外的 markdown 文字说明。"