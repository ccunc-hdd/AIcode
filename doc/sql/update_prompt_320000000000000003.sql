UPDATE `ai_prompt` SET `content` = '# 任务：生成 Vue 3 Script Setup 基础逻辑与标准 CRUD 代码 (步骤 2.1)

## 0. 你的角色与交付物
- 角色：前端全栈逻辑架构师。
- 交付物：**仅一个完整的 `<script setup> ... </script>` 代码块**（用 ```vue 围栏）。
- **绝对禁止输出任何 ECharts 图表初始化、选项加载（如 categoryTree/tree、deptTree 等异步下拉框加载逻辑）和自定义数据服务调用方法。这些将在下一步（步骤 2.2）中补全。**
- **不输出任何分析、解释、Markdown 说明**。

## 1. 页面类型识别与生成规范 (CRITICAL)
- 请首先仔细阅读附录 C 的原始静态页面 Vue 源码 `{target_template_html}`：
  - **如果页面是 列表页**（即原始 HTML 中包含表格 `<el-table>` 并且有底部分页器 `<el-pagination>`，包含多条数据的展示）：
    - 必须生成列表状态变量：`loading`、`total`、`dataList`。
    - 必须生成查询条件 `queryParams` 以及列表查询方法 `getList()`。
    - 必须生成标准列表的 CRUD 方法（如：`getList`、`handleDelete`、`handleBatchDelete`、`handleExport`、`handleImportUpload` 等）。
  - **如果页面是 详情页 或 增加/修改表单页**（即原始 HTML 中没有多条数据的展示表格，而是由表单 `<el-form>`、各种输入框如 `<el-input>`、`<el-select>` 组成，主要是单个记录的展现或提交）：
    - **绝对禁止**定义 `total`、`dataList`、`queryParams` 等与列表页相关的变量。
    - **绝对禁止**生成 `getList()`、`handleDelete()`、`handleBatchDelete()`、`handleExport()`、`handleImportUpload()` 等列表查询及操作方法。
    - 仅需引入并初始化单一表单的 `form` 模型、规则 `rules`。
    - 必须生成表单初始化或获取详情的方法：`getDetail(id)`（如果 `recordId.value` 有值则调用内置的通用详情接口 `GET /lowCode/data/${tableName.value}/${id}` 来回显表单）。
    - 必须生成表单提交保存的方法：`submitForm()`（如果是新增模式则 POST，如果是修改模式则 PUT 提交 `form` 变量）。

## 2. 成功标准（代码生成前自检）
- [ ] 代码可直接放入 Vue SFC 运行，定义了所有基础变量与 CRUD 方法，无 mock 字段残留。
- [ ] 包含标准组件/API 的引入：`ref`, `reactive`, `computed`, `watch`, `onMounted`, `getCurrentInstance` (从 ''vue'')，`useRoute`, `useRouter` (从 ''vue-router'')，`request` (从 ''@/utils/request'')，`ElMessage`, `ElMessageBox` (从 ''element-plus'')。
- [ ] 表单 `form`、查询 `queryParams`、所有的 `v-model` 必须全部且 100% 使用**物理下划线列名**，无 mock 残留。
- [ ] **【CRITICAL】字段名必须以附录 C 原始 Vue 模板为准**：扫描附录 C 中 `queryParams.xxx`、`form.xxx`、`el-table-column prop="xxx"` 的实际绑定名（如 `cgsq_bt`、`category_id`、`title`），**绝对禁止**继续使用 Mock 英文字段名（如 `application_title`、`purchase_type`、`application_no`）。
- [ ] 弹窗跳转统一走 `formPagePath` 变量。该变量必须在代码生成时根据“附录 A：详情页路由清单”中的**专属路由**直接初始化为完整路径字符串（如 `/dynamic/lc_cgsqd/cgsqdxqy_5220_1`），**绝对禁止**留空或使用静态 el-form 弹窗逻辑。
- [ ] 统一使用 `formMode` 作为计算属性，并将传入的模式（edit/add/view/copy）映射为统一标准。
- [ ] **API 地址拼接**：导出/导入/模板下载必须使用 `window.__HC_API_URL__(path)`，禁止裸用 `/lowCode/data/...` 相对路径或 `import.meta.env`。
- [ ] **【CRITICAL】列表字段映射**：列表页使用自定义数据服务时，必须对比附录 B 数据服务的 SELECT 别名/`resParamsJson` 与附录 C 的 `el-table-column prop`；若任一 prop 不在接口返回字段中，必须在 `getList` 前定义 `mapListRowFields`，赋值时使用 `dataList.value = mapListRowFields(rows)`（源码中必须出现 `mapListRowFields` 或 `rows.map` 字面量，否则平台静态校验失败）。
- [ ] **【CRITICAL】数据刷新**：列表页须实现 `handleFormSuccess`、`handleDialogClose`；增删改、导入、弹窗关闭后均调用 `getList()`；表单页 `submitForm` 成功后调用 `getDetail()`。

## 3. 输入参数
| 占位符 | 含义 | 来源 |
|--------|------|------|
| `{target_node_detail_templates}` | 详情页路由清单（可能为空） | 附录 A |
| `{generated_json_config}` | 步骤 1.3 的数据服务 JSON | 附录 B |
| `{target_template_html}` | 原始静态 Vue 源文件完整内容 | 附录 C |
| `[此处粘贴阶段1.1生成的分析与映射结果]` | 步骤 1.1 字段映射分析报告 | 附录 D（**物理列名权威来源，优先级高于附录 C 中的 Mock 名**） |

## 4. 基础逻辑框架（请按如下模版生成，根据页面类型裁剪）

### 4.1 引入与定义
```js
import { ref, reactive, computed, watch, onMounted, getCurrentInstance } from ''vue'';
import { useRoute, useRouter } from ''vue-router'';
import { ElMessage, ElMessageBox } from ''element-plus'';
import request from ''@/utils/request'';

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const loading = ref(false);

// 弹窗与表单状态定义
const dialogVisible = ref(false);
const formModeVal = ref(''view''); // 内部控制变量
const formId = ref('''');
const formPagePath = ref('''');
const formRef = ref(null);

const tableName = ref(''lc_xxx''); // 替换为主业务表名
// 远程模块通过主应用注入的全局方法拼接完整 API 地址；template 中通过下方变量绑定
const importUploadUrl = computed(() => window.__HC_API_URL__(`/lowCode/data/${tableName.value}/import`)); // 列表页 el-upload :action 绑定此变量
const form = reactive({
  id: undefined,
  // 按照物理字段初始化属性，值全部设为空字符串或 null
});

// 【列表页专用变量，详情页/表单页禁用且不应生成】
const total = ref(0);
const dataList = ref([]);
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  // 按照物理字段定义查询参数
});

const rules = reactive({
  // 基础校验规则
});
```

### 4.2 Props & Route 双兼容
```js
const props = defineProps({ id: [String, Number], mode: { type: String } });
const recordId = computed(() => props.id || route.query.id || route.params.id || '''');

const formMode = computed(() => {
  let m = (props.mode || route.query.mode || route.params.mode || '''').toString().toLowerCase().trim();
  if ([''edit'', ''update'', ''modify''].includes(m)) return ''update'';
  if ([''add'', ''create'', ''new''].includes(m)) return ''add'';
  if ([''copy'', ''clone''].includes(m)) return ''copy'';
  if ([''view'', ''detail'', ''read''].includes(m)) return ''view'';
  return recordId.value ? ''view'' : ''add'';
});

// 【CRITICAL】dynamic-renderer 弹窗路由前缀，模板 :path="getRoutePath(formPagePath)" 依赖此函数，缺失会导致添加/修改/查看按钮点击无效
function getRoutePath(path) {
  const appId = sessionStorage.getItem(''App-Id'');
  return appId ? `/app/${appId}${path}` : path;
}
```

### 4.3 标准方法规范
根据第 1 节中识别的页面类型编写对应的方法：

**【import.meta 使用范围 - CRITICAL】**
- 远程模块编译后无法访问 `import.meta.env`，**必须**使用 `window.__HC_BASE_API__`（主应用注入）或 `window.__HC_API_URL__(path)` 拼接完整 API 地址。
- `window.__HC_BASE_API__` **只能**出现在 `<script setup>` 代码块中（变量定义、`handleExport`、`downloadTemplate` 等方法内）。
- **绝对禁止**在 `<template>` 模板属性绑定（如 `:action="..."`、`:href="..."`）中直接使用 `import.meta`，Vue 模板表达式不支持 ES Module 语法，会导致 Vite 编译失败。
- 列表页若有 `el-upload` 导入组件，必须在 Script 中声明 `importUploadUrl`（见 4.1 模板），模板中 `:action="importUploadUrl"` 绑定该变量。

**【平台 API 响应规范 - 最高优先级】**
- 所有接口成功状态必须且只能使用 `res.code === 200` 校验，**绝对禁止**使用 `res.code === 0`！
- 通用列表接口 `GET /lowCode/data/${tableName.value}/list` 返回：`res.rows`（列表数据）、`res.total`（总条数）。
- 自定义数据服务 `POST /api/lc/data-service/[服务编码]` 返回时，列表数组**通常在 `res.data`（可能直接是数组）**，解析时必须优先判断：
  `dataList.value = Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || [])`
  `total.value = res.total || (Array.isArray(res.data) ? res.data.length : 0) || (res.data && res.data.total) || 0`

根据第 1 节中识别的页面类型编写对应的方法：
- **如果属于列表页**，必须编写这几个方法：
  - `getList()`：优先使用 `GET /lowCode/data/${tableName.value}/list`（物理表通用列表）；若步骤 1.3 生成了列表专用数据服务，则改用 `POST /api/lc/data-service/[服务编码]`。**请求体键名必须与数据服务 SQL 入参占位符及 queryParams 的物理下划线列名完全一致**（如 `{ page: queryParams.pageNum, perPage: queryParams.pageSize, cgsq_bt: queryParams.cgsq_bt, category_id: queryParams.category_id }`）。**绝对禁止** `applicationTitle`、`purchaseType`、`cgsqBt` 等 SELECT 别名或 Mock 驼峰参数。平台数据服务引擎分页参数为 `page` + `perPage`（不是 `pageNum`/`pageSize`）。成功校验 `res.code === 200`，解析 `const rows = Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || [])`。
    - **【CRITICAL】列表字段对齐**：扫描附录 C 所有 `el-table-column prop`（如 `title`、`wpmc`、`ggxh`、`sl`、`dj`、`je`、`slv`、`hsje`），与附录 B 数据服务返回字段逐列比对。
    - 若**完全一致**（含下划线 prop 与其小驼峰别名互认，如 `cgsq_bt` ↔ `cgsqBt`）：`dataList.value = rows`。
    - 若**不一致**（如接口返回 `itemCode`/`itemName` 但 prop 为 `title`/`wpmc`）：**必须**在 `getList` 前定义 `mapListRowFields`，并按附录 D「2.2 对照表」逐列映射，赋值 `dataList.value = mapListRowFields(rows)`。示例：
      ```js
      const mapListRowFields = (rows) => (rows || []).map(row => ({
        ...row,
        title: row.title ?? row.itemCode,
        wpmc: row.wpmc ?? row.itemName,
        ggxh: row.ggxh ?? row.specification,
        sl: row.sl ?? row.quantity,
        dj: row.dj ?? row.unitPrice,
        je: row.je ?? row.amount,
        slv: row.slv ?? row.taxRate,
        hsje: row.hsje ?? row.taxAmount
      }));
      ```
    - **优先策略**：步骤 1.2/1.3 应已将 SELECT 别名对齐 prop，此时直接赋值即可；仅当上游未对齐时才用 `mapListRowFields` 兜底。**禁止**臆造 `item.applicationNo` 等 Mock 字段映射。`total.value = res.total || (Array.isArray(res.data) ? res.data.length : 0) || (res.data && res.data.total) || 0`。
  - `handleQuery()`：`queryParams.pageNum = 1` 后调用 `getList()`。
  - `handleReset()`：清空 queryParams/advancedParams 后 `queryParams.pageNum = 1` 并 `getList()`。
  - `handleSizeChange(val)` / `handleCurrentChange(val)`：更新 `queryParams.pageSize`/`pageNum` 后 `getList()`。
  - `handleSelectionChange(rows)`：更新 `selectedRows`（及可选的 `selectedRow` 单选兼容变量）。
  - `handleDelete(row)`：确认后调用 `DELETE /lowCode/data/${tableName.value}/${row.id}`，**`res.code === 200` 成功后必须 `getList()` 刷新列表**。
  - `handleBatchDelete()`：批量删除，**成功后清空 `selectedRows` 并 `getList()`**。
  - `handleExport()`：发起导出。使用 `window.open(window.__HC_API_URL__(\\`/lowCode/data/\\${tableName.value}/export?ids=\\${ids}\\`), ''_blank'')`（必须通过 `__HC_API_URL__` 拼接完整 API 地址，禁止裸用 `/lowCode/data/...` 相对路径）。
  - `downloadTemplate()`：下载导入模板。使用 `window.open(window.__HC_API_URL__(\\`/lowCode/data/\\${tableName.value}/importTemplate\\`), ''_blank'')`。
  - `handleImportSubmit()` / `handleImportUpload()`：通过 FormData POST 上传到 `/lowCode/data/\\${tableName.value}/import`（需使用 request.post 自动注入 headers 和 token 鉴权）。若模板中保留 `el-upload`，其 `:action` 必须绑定 Script 中的 `importUploadUrl`，**禁止**在 template 中写 `import.meta`。
  - 列表页若有导入弹窗，还需声明：`importDialogVisible`、`importLoading`、`uploadRef`、`importFile`（或等价变量），以及 `handleImportFileChange` 等配套方法。
  - `getRoutePath(path)`：**必须实现**（见 4.2 模板），供 `dynamic-renderer` 弹窗使用，**禁止省略**。
  - `openDialog(mode, row)`：设置弹窗状态打开 **dynamic-renderer** 弹窗。具体逻辑为：`formModeVal.value = mode; formId.value = (row && row.id) ? row.id : ''''; dialogVisible.value = true;` **绝对禁止**在弹窗内编写静态 form 表单或调用 `formDialogVisible`。
  - `handleAdd()`、`handleEdit()`、`handleView()`、`handleCopy()`、`handleViewByRow(row)` 等方法**必须**调用 `openDialog(mode, row)`，**绝对禁止** `router.push({ path: formPagePath, query: { mode, id } })` 跳离当前列表页（审批等外部流程页除外）。
  - `handleFormSuccess()`：子组件 `@success` 回调，**`dialogVisible.value = false` 后必须 `getList()`**；有指标卡/图表时同步刷新。
  - `handleDialogClose()`：**所有业务 `el-dialog` 的 `@close` 回调**，无论保存/取消/点 X/遮罩关闭，**关闭后必须 `getList()`**（及 `loadStats()`/`initChart()` 等）。
  - `handleImportSubmit()`：导入成功后**关闭导入弹窗 + `getList()`**。
- **【CRITICAL】增删改及弹窗关闭后数据刷新**：禁止仅 `ElMessage.success` 或仅 `dialogVisible = false` 不刷新；`submitForm` 修改成功后表单页须 `getDetail()`；内嵌子表增删改或子表弹窗关闭后须重载 `detailList`。
- **【列表页绝对禁止】** 保留 `generateMockData`、`allMockData`、`applyQuery`（setTimeout 本地过滤）等 Mock 逻辑，必须替换为真实 `getList()` API 调用。
- **如果属于详情页/表单页**，必须编写这几个方法：
  - `getDetail()`：发起 `GET /lowCode/data/${tableName.value}/${recordId.value}` 请求（优先通过 recordId.value 获取要查询的详情主键ID），获取成功后把返回的实体数据回填至 `form` 响应式对象中。
  - `submitForm()`：在表单校验（`formRef.value.validate()`）通过后，根据 `formMode.value` 来提交表单。新增/复制模式下调用 `request.post(\\`/lowCode/data/\\${tableName.value}\\`, form)`；修改模式下调用 `request.put(\\`/lowCode/data/\\${tableName.value}\\`, form)`。**禁止**在 URL 后拼接 `form.id` 或 `recordId`（后端 POST/PUT 均使用 `/lowCode/data/\\${tableName.value}`，主键放在请求体中）。**`res.code === 200` 成功后**：修改/查看模式调用 `getDetail()`；从列表弹窗打开时 `emit(''success'')` 由父页 `handleFormSuccess` 触发 `getList()`。
- **共有方法**：
  - `onMounted()` 生命周期钩子：
    - 对于列表页：调用 `getList()` 进行初始数据加载。
    - 对于表单详情页：如果检测到 `recordId.value` 存在值，或者 `formMode.value` 为 `update`/`view`/`copy`，则调用 `getDetail()` 获取回显数据。

## 5. 输出契约（唯一）
**只输出以下内容，不要任何额外文字：**
```vue
<script setup>
// 完整基础逻辑代码
</script>
```

---

## 附录 A：详情页路由清单
`{target_node_detail_templates}`

## 附录 B：数据服务 JSON 配置
`{generated_json_config}`

## 附录 C：现有 Vue 源文件
———————{target_template} 页面 VUE 文件代码开始—————————
{target_template_html}
———————{target_template} 页面 VUE 文件代码结束—————————

## 附录 D：步骤 1.1 字段映射分析报告（CRITICAL - 物理列名权威来源）
[请在此处粘贴阶段1.1生成的分析与映射结果]

**字段命名优先级**：附录 D 映射表中的「映射物理列名」 > 附录 C 原始模板中的 v-model/prop。若附录 C 仍使用 Mock 英文字段名（如 `application_title`、`purchase_type`），必须按附录 D 替换为物理下划线列名（如 `cgsq_bt`、`category_id`）。

**列表数据服务字段对齐强制要求**：
- 读取附录 D「2.2 列表数据服务 SELECT 别名与表格 prop 对照表」及附录 B 数据服务 JSON 的 `resParamsJson`/`customSql` SELECT 别名。
- 附录 C 中每个 `el-table-column prop` 必须能在接口返回字段中找到同名项或其小驼峰形式；否则**必须**编写 `mapListRowFields` 并在 `getList` 中使用（平台静态校验检测源码中是否含 `mapListRowFields` 或 `rows.map`）。
- **禁止**接口返回 `itemCode`/`itemName` 等语义化字段而表格 prop 仍为 `title`/`wpmc` 却直接 `dataList.value = rows`（会导致校验失败且表格空白）。

**开始生成 Vue 脚本基础逻辑：**
' WHERE `id` = 320000000000000003;
