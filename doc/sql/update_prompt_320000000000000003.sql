UPDATE `ai_prompt` SET `content` = '# 任务：生成 Vue 3 Script Setup 基础逻辑与标准 CRUD 代码 (步骤 2.1)

## 0. 你的角色与交付物
- 角色：前端全栈逻辑架构师。
- 交付物：**仅一个完整的 `<script setup> ... </script>` 代码块**（用 ```vue 围栏）。
- **绝对禁止输出任何 ECharts 图表初始化、选项加载（如 categoryTree/tree、deptTree 等异步下拉框加载逻辑）和自定义数据服务调用方法。这些将在下一步（步骤 2.2）中补全。**
- **不输出任何分析、解释、Markdown 说明**。

## 1. 成功标准（代码生成前自检）
- [ ] 代码可直接放入 Vue SFC 运行，定义了所有基础变量与 CRUD 方法，无 mock 字段残留。
- [ ] 包含标准组件/API 的引入：`ref`, `reactive`, `computed`, `watch`, `onMounted`, `getCurrentInstance` (从 ''vue'')，`useRoute`, `useRouter` (从 ''vue-router'')，`request` (从 ''@/utils/request'')，`ElMessage`, `ElMessageBox` (从 ''element-plus'')。
- [ ] 表单 `form`、查询 `queryParams`、所有的 `v-model` 必须全部且 100% 使用**物理下划线列名**，无 mock 残留。
- [ ] 弹窗跳转统一走 `formPagePath`，符合“专属路由优先 + 通用兜底”。
- [ ] 统一使用 `formMode` 作为计算属性，并将传入的模式（edit/add/view/copy）映射为统一标准。

## 2. 输入参数
| 占位符 | 含义 | 来源 |
|--------|------|------|
| `{target_node_detail_templates}` | 详情页路由清单（可能为空） | 附录 A |
| `{generated_json_config}` | 步骤 1.3 的数据服务 JSON | 附录 B |
| 上轮上下文 | 静态 Vue 源码 + 表结构 | 已在对话历史 |

## 3. 基础逻辑框架（请按如下模版生成，不要遗漏）

### 3.1 引入与定义
```js
import { ref, reactive, computed, watch, onMounted, getCurrentInstance } from ''vue'';
import { useRoute, useRouter } from ''vue-router'';
import { ElMessage, ElMessageBox } from ''element-plus'';
import request from ''@/utils/request'';

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const loading = ref(false);
const total = ref(0);
const dataList = ref([]);

// 弹窗与表单状态定义
const dialogVisible = ref(false);
const formModeVal = ref(''view''); // 内部控制变量
const formId = ref('''');
const formPagePath = ref('''');
const formRef = ref(null);

const tableName = ref(''lc_xxx''); // 替换为主业务表名
const form = reactive({
  id: undefined,
  // 按照物理字段初始化属性，值全部设为空字符串或 null
});

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  // 按照物理字段定义查询参数
});

const rules = reactive({
  // 基础校验规则
});
```

### 3.2 Props & Route 双兼容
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
```

### 3.3 标准 CRUD 方法（getList / getDetail / submitForm / handleDelete 等）
请参照低代码规范编写这几个核心方法：
- `getList()`：发起 `GET /lowCode/data/${tableName.value}/list` 请求。
- `getDetail()`：发起 `GET /lowCode/data/${tableName.value}/${id}` 请求，回填至 `form`。
- `submitForm()`：根据 `formMode.value` 进行通用新增（`post`）或修改（`put`）。
- `handleDelete(row)`：根据主键删除数据。
- `handleBatchDelete()`：批量删除。
- `handleExport()` 和 `handleImportUpload()`：按照匿名 GET 和 FormData POST 模板实现。
- `getRoutePath(path)`：路由拼接前缀逻辑。
- `openDialog(mode, row)`：设置弹窗状态打开表单弹窗。具体逻辑为：`formModeVal.value = mode; formId.value = (row && row.id) ? row.id : ''''; dialogVisible.value = true;` 绝对不要使用 router.push 离开当前页面。
- `handleFormSuccess()`：子组件保存成功后的回调。

## 4. 输出契约（唯一）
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

**开始生成 Vue 脚本基础逻辑：**
' WHERE `id` = 320000000000000003;