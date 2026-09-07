#### 3.1.3 列表页选项字段必须将 id 转成文本（CRITICAL）

> **[CRITICAL]** 列表 `el-table` 中，凡 `component_type` 为 **单选 (`radio`)、下拉 (`select`/`options`)、复选 (`checkbox-group`)、级联 (`cascader`)、树选择 (`tree-select`)** 的列，**禁止直接展示存库的 id**，必须转成选项 `label` 文本后再显示。

**适用控件类型**

| `component_type` | 存库值形态 | 列表展示要求 |
|---|---|---|
| `select` / `options` / `radio` | 单个 id | 显示对应 `label` |
| `checkbox-group` | id 数组或 JSON 字符串（如 `"[1,2]"`） | 多个 `label` 用逗号拼接 |
| `cascader` / `tree-select` | 单个 id（叶子或节点） | 在树中递归查找后显示 `label` |

**推荐方案（与低代码 Runtime `getLabel` 一致）：前端选项反查**

1. `onMounted` 中先按 3.1.2 加载各选项字段的分类树数据到 `xxxOptions`。
2. 列表列使用自定义插槽，调用 `getLabel(options, row.field)`，**禁止** `<el-table-column prop="status" />` 直接绑原始 id。

```javascript
/** 选项类字段判定 */
const isOptionsField = (componentType) =>
  ['select', 'options', 'cascader', 'tree-select', 'radio', 'checkbox-group'].includes(componentType);

/** id → 文本（支持树节点、多选数组、JSON 字符串） */
const getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = JSON.parse(value); } catch { valArr = value; }
  }
  const resolve = (val) => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id !== undefined ? node.id : node.value) === String(val)) {
        return node.label; // CategoryNode 展示字段固定为 label
      }
      if (node.children?.length) stack.push(...node.children);
    }
    return val; // 未匹配时回退原值，避免空白
  };
  if (Array.isArray(valArr)) return valArr.map(v => resolve(v)).join(', ');
  return resolve(valArr);
};
```

```html
<!-- 普通文本列：可直接 prop -->
<el-table-column prop="title" label="标题" />

<!-- 选项列：必须用插槽 + getLabel，禁止直接展示 id -->
<el-table-column prop="status" label="状态">
  <template #default="{ row }">
    {{ getLabel(statusOptions, row.status) }}
  </template>
</el-table-column>

<el-table-column prop="tags" label="标签">
  <template #default="{ row }">
    {{ getLabel(tagsOptions, row.tags) }}
  </template>
</el-table-column>

<el-table-column prop="category_id" label="分类">
  <template #default="{ row }">
    {{ getLabel(categoryIdOptions, row.category_id) }}
  </template>
</el-table-column>
```

**备选方案（自定义 SQL 列表）**：若列表走 `SysLcDataService`，可在 SQL 中 `LEFT JOIN sys_category_tree` 取 `node_name`，别名固定为 `字段名 + Name`（如 `statusName`），列直接绑 `prop="statusName"`。此时前端仍可不写 `getLabel`，但**同一列表禁止混用两种方案导致重复或漏转**。

**常见错误（禁止）**

| 错误 | 正确 |
|---|---|
| `<el-table-column prop="status" />` 直接显示数字 id | `#default` 中 `getLabel(statusOptions, row.status)` |
| 只加载了筛选项、列表列未转文本 | 筛选项与列表列共用同一份 Options，列表必须 `getLabel` |
| 多选只显示第一个 id | `getLabel` 对数组做 `join(', ')` |
| 级联未递归 `children` | `getLabel` 必须 DFS/栈遍历整棵树 |

* **是否分页根据需求描述决定**：需求中明确提到"列表"、"查询"、"表格"且数据量不确定时，默认启用分页；明确是"工作台"、"统计大屏"、"图表"等聚合展示场景时，不使用分页直接加载全量数据。
* 启用分页时，统一使用如下参数结构：
  ```javascript
  const queryParams = reactive({ pageNum: 1, pageSize: 20, /* 业务查询字段 */ });
  ```
  分页组件统一使用 `<el-pagination layout="total, sizes, prev, pager, next" ... />`。
* CRUD 列表接口统一走 `/lowCode/data/${tableName}/list`，参数透传 `queryParams`。
