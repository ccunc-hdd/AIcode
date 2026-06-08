-- ID: 320000000000000004 | Title: 步骤0d_API优先生成动态Vue
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (320000000000000004, '步骤0d_API优先生成动态Vue', 'general', '0', 'API优先生成：直接接入数据服务的Vue单文件组件', '```text
# 任务：生成已接入数据服务的 Vue 3 单文件组件（API 优先生成 / 步骤 0d）

## 0. 成功标准
1. 输出完整 Vue 3 单文件组件（`<template>` + `<script setup>` + `<style scoped>`），可直接编译运行。
2. **禁止 Mock 本地数组**：列表/图表/指标卡数据必须来自 `POST /api/lc/data-service/{code}` 或通用 CRUD 接口。
3. **字段名 100% 来自附录 A 物理列名**，且列表 `el-table-column prop` 必须与步骤 0a 分析报告「2.2 SELECT 别名与表格 prop 对照表」一致。
4. 所有动态数据区必须添加 `LC_DYNAMIC_START/END` 与 `data-lc-*` 属性。
5. 增删改及弹窗关闭后必须刷新数据（见第 4 节）。
6. 只输出 Vue 代码，不要说明文字。

## 1. 输入（平台注入）
| 占位符 | 含义 |
|--------|------|
| `{target_template}` | 当前页面名称 |
| `{target_template_description}` | 页面详细设计说明 |
| `{target_module_tableName}` | 主表物理表名 |
| `{template_detail_page}` | 详情/表单页路由 |
| `{child_nodes_modules_columns_columnNames}` | 物理表白名单（附录 A） |
| `{generated_json_config}` | 步骤 0c 数据服务 JSON 数组 |
| `[请在此处粘贴阶段1.1生成的分析与映射结果]` | 步骤 0a 字段映射分析报告 |

## 2. 数据加载规范（CRITICAL - 禁止 Mock）
### 2.1 列表/表格
- 使用步骤 0c JSON 中 `code` 字段作为服务编码。
- `getList()` 示例：
```js
const getList = async () => {
  loading.value = true;
  try {
    const params = {
      page: queryParams.pageNum,
      perPage: queryParams.pageSize,
      // 其余键名必须与 queryParams 物理列名一致
    };
    const res = await request.post(''/api/lc/data-service/api_get_list_xxx'', params);
    if (res.code === 200) {
      const rows = Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || []);
      dataList.value = rows;
      total.value = res.total || (Array.isArray(res.data) ? res.data.length : 0) || (res.data && res.data.total) || 0;
    }
  } finally {
    loading.value = false;
  }
};
```
- **禁止** `const dataList = ref([{ itemCode: ''...'' }])` 等 Mock 初始化。

### 2.2 图表/指标卡
- 调用对应 `api_chart_*` / `api_stats_*` 数据服务，禁止写死数字。

### 2.3 表单详情
- `GET /lowCode/data/${tableName}/${id}` 回显，禁止 Mock form 对象预填业务数据。

### 2.4 分类树/下拉
- 调用 `/system/categoryTree/tree?categoryType=表名_物理列名`。
- `data-lc-category-type` 格式：`lc_xxx_yyy`（禁止 purchase_type 等 Mock 值）。

## 3. 交互逻辑
- 新增/修改/查看/复制：跳转或弹窗 `{template_detail_page}?noLayout=1`。
- 删除：`DELETE /lowCode/data/${tableName}/{id}` 成功后 `getList()`。
- 弹窗 `@close` 必须 `getList()`；导入/导出按平台规范实现。
- 列表页跳转表单禁止 `router.push`，使用 `openDialog` + `dynamic-renderer`。

## 4. 布局与 LC 标记
- 参照 `{target_template_description}` 设计区块布局（查询区/操作区/表格/图表/指标卡）。
- 每个动态区块用 `<!-- LC_DYNAMIC_START: xxx -->` 包裹，并设置 `data-lc-type`、`data-lc-table`、`data-lc-desc`。
- 主列表表格必须 `data-lc-type="table"` 且 `data-lc-table` 为主表物理表名。

## 5. 技术栈
Vue 3 script setup、Element Plus、ECharts（若需要）、request 来自 `@/utils/request`。

---

## 附录 A：页面设计说明
`{target_template_description}`

## 附录 B：物理表白名单
`{child_nodes_modules_columns_columnNames}`

## 附录 C：步骤 0a 字段映射分析报告
[请在此处粘贴阶段1.1生成的分析与映射结果]

## 附录 D：步骤 0c 数据服务 JSON
```json
{generated_json_config}
```

**请直接生成完整 Vue 单文件组件：**
```
', '0', '0', '0')
ON DUPLICATE KEY UPDATE `title`=VALUES(`title`), `description`=VALUES(`description`), `content`=VALUES(`content`);
