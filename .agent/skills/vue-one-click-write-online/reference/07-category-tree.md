#### 3.1.2 分类树接口取值格式（CRITICAL — 必须严格按此格式绑定）

> 权威来源：后端 `CategoryNode` VO（`SysCategoryTreeController.tree`）。**展示字段是 `label`，绑定值是 `id`**。禁止使用 `name`、`node_name`、`nodeName` 作为 label（这些字段在接口返回中不存在或不可靠）。

**请求**

```javascript
const res = await request({
  url: '/system/categoryTree/tree',
  method: 'get',
  params: { categoryType: `${tableName}_${columnName}` } // 固定格式：表名_字段名
});
```

**响应结构**

```json
{
  "code": 200,
  "data": [
    {
      "id": 317975196424343552,
      "label": "选项名称",
      "value": "可选的业务值(node_value)",
      "parentId": 0,
      "type": "lc_xxx_status",
      "sort": 10,
      "children": []
    }
  ]
}
```

| 字段 | 类型 | 用途 | 前端绑定 |
|---|---|---|---|
| `id` | Long | 节点主键 | **选项 value / 表单存库值**（`:value="item.id"`） |
| `label` | String | 节点显示名（来自 `node_name`） | **选项展示文本**（`:label="item.label"`） |
| `value` | String | 业务附加值（`node_value`） | 一般不用于选项 value；勿与 `id` 混淆 |
| `parentId` | Long | 上级节点 ID | 树构建/过滤时用 |
| `type` | String | 类别标识（即 `categoryType`） | 一般不绑 UI |
| `sort` | Integer | 排序号 | 一般不绑 UI |
| `children` | Array | 子节点（同结构） | 树/级联组件用 |

**后端行为说明**：当树仅有一个根节点且存在 `children` 时，接口会**直接返回该根的 children**（已剥掉根节点），此时 `res.data` 本身就是可用的选项数组。

**前端取值（按组件类型）**

```javascript
// 扁平选项（select / radio / checkbox / checkbox-group / transfer）
// 防御性写法：兼容「已剥根」与「仍带根节点」两种返回
const options = (res.data?.[0]?.children) ? res.data[0].children : (res.data || []);

// 树形选项（cascader / tree-select / 左侧分类树）
// 直接使用 data（已是树或扁平可挂 children 的节点列表）
const treeOptions = res.data || [];
```

**组件绑定模板（必须与 `pc-element.js` 一致）**

```html
<!-- el-select -->
<el-option v-for="item in xxxOptions" :key="item.id" :label="item.label" :value="item.id" />

<!-- el-radio / el-checkbox-group -->
<el-radio v-for="item in xxxOptions" :key="item.id" :label="item.id">{{ item.label }}</el-radio>

<!-- el-cascader / el-tree-select -->
:props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
```

**完整加载示例**

```javascript
const statusOptions = ref([]);

const loadStatusOptions = async () => {
  const res = await request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: `${tableName}_status` }
  });
  if (res.code === 200) {
    statusOptions.value = (res.data?.[0]?.children) ? res.data[0].children : (res.data || []);
  }
};

onMounted(() => {
  loadStatusOptions(); // 先加载字典
  getList();           // 再加载主数据
});
```

**常见错误（禁止）**

| 错误写法 | 正确写法 |
|---|---|
| `:label="item.name"` / `item.node_name` | `:label="item.label"` |
| `:value="item.value"` | `:value="item.id"`（业务字段存的是分类节点 id） |
| `props: { label: 'name', value: 'value' }` | `props: { label: 'label', value: 'id', children: 'children' }` |
| 直接 `xxxOptions = res.data[0]`（单个根对象） | 取数组：`res.data` 或 `res.data[0].children` |
