---
name: vue-static-to-data-service
description: 专门用于将 Vue 页面中的静态 Mock 数据自动识别并替换为异步数据服务 API 调用（SysLcDataService & SysLcDataApiController）。当用户提出“静态转动态”、“静态数据转动态”，或者提供 Vue 页面文件和相对文件路径（例如 lc_test/page.vue 或 1223131/page.vue）时触发。能比对替换静态数据为实际表结构，并自动为用户生成 SysLcDataService 的新接口初始化 SQL INSERT 语句（使用雪花 ID）以及针对 sys_lc_page_source 的页面更新 SQL UPDATE 语句。
---

# Vue 静态数据转换为低代码数据服务指引

本 Skill 旨在指导 AI 如何将包含静态数据（Mock 数据）的 Vue 页面源码，快速重构为调用低代码通用接口或自定义数据服务接口的动态页面，并生成所需要的后台数据服务初始化 SQL（含雪花 ID）与页面持久化更新 SQL。

---

## 核心工作流步骤

### 第一步：提取与分析上下文
1. **解析文件路径**：
   * **识别终端类型 (terminal_type)**：
     * 如果路径中包含 `/pc/`，则 `terminal_type` 为 `'pc'`。
     * 如果路径中包含 `/mobile/`，则 `terminal_type` 为 `'mobile'`。
   * **提取模型编码与页面编码**：
     * 如果相对路径格式为 `.../dynamic/<model_code_or_table_name>/<page_code>.vue`（例如 `huidiandian-ui/src/views/pc/dynamic/lc_test/workbench.vue`）：
       * 模型编码 / 表名提取为：`lc_test`。
       * 页面编码（page_code）提取为：`workbench`。
       * 终端类型为：`pc`。
     * 如果相对路径格式为 `.../dynamic/<subsystem_id>/<page_code>.vue`（例如 `huidiandian-ui/src/views/mobile/dynamic/1223131/workbench.vue`）：
       * 子系统 ID / 子应用 ID（即 `page_category`）提取为：`1223131`。
       * 页面编码（page_code）提取为：`workbench`。
       * 终端类型为：`mobile`。
2. **定位表结构与模型字段**：
   * **先读取并参考项目 README.md**：在开始定位和比对数据库表之前，**必须首先读取项目根目录下的 `README.md`**，了解整个平台的架构、各核心模块的职责分工与设计范畴，以便对要处理的页面建立扎实的系统背景认知。
   * **[FORBIDDEN] 绝对禁止在本地寻找物理表结构对应的 .sql、Java 实体类或 XML 映射文件**：
     * **原因说明**：低代码模块中的页面和模型是**在线通过接口动态配置与生成的**，这意味着在本地代码库中**绝对不存在**对应的 Java 实体类（Entity）、MyBatis XML 映射文件或数据库物理建表 `.sql` 脚本。
     * 后端底层的模型表结构、列定义以及字段类型，**唯一且必须**通过查询数据库（低代码平台的元数据表）获取，或者在数据库无法连接时向用户直接询问获取。
     * 严禁在工作区使用 grep 或文件搜索来寻找对应模型的类或 SQL 文件，因为它们在本地根本不存在。
   * **[REQUIRED] 必须通过低代码平台数据库元数据表查询**：
     * **步骤 A：查询模型表 ID 与分类**：根据提取的物理表名（模型编码，如 `lc_test`），查询数据库 `sys_lc_model_table` 表，查出其模型主键 `id` 以及所属的 `category_id`。
     * **步骤 B：查询关联列定义**：通过查出的模型 `id`，查询 `sys_lc_model_column` 表，获取关联的字段和字段类别（列名、类型、注释等）。
     * **步骤 C：同分类模型比对**：还需要查出与当前表具有相同 `category_id` 的其他模型，分析并比对它们是否更能匹配 Vue 页面中的静态 Mock 数据结构。
     * **[EXCEPTION] 数据库不可访问时的降级方案**：如果当前会话环境下数据库无法连接，或者由于工具限制无法查询数据库表，**必须直接向用户提问**，请用户提供该物理表/模型的字段结构（或提供 `sys_lc_model_column` 表的列定义），绝对不可为了贪图方便而擅自去搜寻和解析本地的旧 SQL 备份文件，因为本地 SQL 文件可能已过时、不准确，且容易引发错误。
   * 对比 Vue 页面中定义的静态数组或 Mock 数据结构（例如 `ref([ { title: 'xx', value: '12' } ])`），找出页面字段与实际数据库表列（或最匹配的模型列）的一一映射关系（必要时由驼峰转换为下划线，或者根据物理表物理列重命名字段名）。
   * **业务需求与语境理解**：如果在转换和比对时，**不理解某些静态 Mock 区域数据或字段代表的业务含义，必须去读取或根据项目上下文关联查找 `sys_lc_page_source` 表中该页面的 `page_description`（页面需求描述）字段内容**。以此页面功能描述作为理解输入依据，确保设计出符合真实业务逻辑的字段及服务名称。
   * **[REQUIRED] 静态预设/交互模板卡片（Presets）的处理规范**：
      * 如果 Vue 页面中包含专门用于点击选用并填充表单的“预设/经典模板卡片”（如基于某种算法/策略的经典预设数据），在检索元数据表及后端 Java 实体类后（确认该表并非动态用户配置实体），**应当将其保留为前端静态交互预设（Local Presets）**。
      * 当用户点击选用时，直接将预设参数回填进表单对应的响应式变量（如 `basicForm`），最终提交仍通过主物理表的通用 CUD 接口持久化。
      * 严禁为了强制动态化而凭空伪造不存在的数据库实体与数据服务，这有助于保持系统高效、符合设计说明且免除不必要的接口开销。

---

## 平台基础模块数据获取规范

在开始重构 Vue 组件前，必须严格遵守以下平台底层系统服务的交互规范：

### 1. 当前登录人信息获取 (`useUserStore`)
* **[CRITICAL] 强导入约束**：必须引入 `import useUserStore from '@/store/modules/user';`（必须为默认导出导入，绝对禁止写成 `{ useUserStore } from '@/stores/user'` 或其他非默认路径）。
* **[CRITICAL] 读取账号属性**：获取当前登录用户的登录名/账号/工号时，**必须且只能通过第一层属性 `userStore.name` 获取**！系统内部没有 `user` 属性，账号名直接映射在 `name` 属性中（绝对禁止写为 `userStore.user?.user_name` 或 `userStore.userName`）。获取用户姓名/昵称使用 `userStore.nickName`，头像使用 `userStore.avatar`。
  ```javascript
  import useUserStore from '@/store/modules/user';
  const userStore = useUserStore();
  const loginName = userStore.name; // 正确！
  const nickName = userStore.nickName; // 获取中文名
  ```

### 2. 标准分类树和字典获取 (`/system/categoryTree/tree`)
* **[FORBIDDEN] 禁用旧版及静态字典**：表单中的选择选项（下拉选择、单选、复选、级联、树选择）或页面分类 Tab，**绝对禁止写死静态选项或使用旧版 `proxy.useDict`**！所有分类选项均需使用统一接口 `/system/categoryTree/tree`。
* **[REQUIRED] 前端调用标准接口（绝对禁止 `proxy.$request`）**：网络请求必须全部使用 `@/utils/request` 导入的 `request(...)`。绝对禁止使用 `proxy.$request`（全局未挂载此方法）。
  * 请求参数：`{ categoryType: '表名_字段名' }`
  * 数据映射：接口返回结构为 `{ id, name, children }`，对于非树形组件，必须提取 `res.data?.[0]?.children || res.data || []` 作为实际选项数组，且组件显式指定展示字段为 `name`，绑定值为 `id`。
* **[EXCEPTION] 统计计数除外**：若左侧分类树或分类 Tab 需要动态展示“分类名(记录数量)”（如“日常任务(12)”），**必须且只能为其单独编写一个自定义统计计数 SQL 服务**（功能类型为 `count`，服务编码规范如 `api_${tableName}_count_${field}`），通过 `GROUP BY` 进行计数。
  * **[CRITICAL WARNING] 优先保证树形结构与下级节点正常加载**：在编写任何为左侧分类树统计数量的逻辑时，**严禁在自定义 SQL 中直接通过 `LEFT JOIN` 物理业务表去查询并返回整棵分类树**！因为这样会在业务表无数据时将没有数据的分类节点过滤掉，导致左侧分类树结构缺失。
  * **[REQUIRED] 正确的分类树带数量加载方案**：
    1. 前端必须首先通过标准接口 `/system/categoryTree/tree` 获取包含所有下级节点的完整分类树结构本身，确保分类树 100% 完整加载。
    2. 调用自定义的统计计数服务 `api_${tableName}_count_${field}` 仅获取各分类 ID 及其对应的记录数量。
    3. 在前端 JS 中将统计数量动态合并/回填到已加载的完整树形节点中（若某个分类节点没有统计到数量，则默认其数量为 0，且父级节点可累加子级节点数量）。

### 3. 组织架构/部门获取 (`/system/dept/list`)
* 用于获取组织架构、所属部门等需求时，统一调用接口：`GET /system/dept/list`。
* **[CRITICAL] 扁平树转换与映射展示规范**：
  1. 接口返回扁平列表数据，数据存储在 `res.data` 中。
  2. 前端必须在 Script 中使用通用工具函数 `proxy.handleTree(res.data, "id", "parentId")` 自行转换并构建成树形结构。
  3. 在绑定数据到 UI 组件（如 `el-tree-select`）时，**必须显式指定 props 属性映射**：
     - **主键值映射绑定为 `id`**（即 `value` 绑定为 `id`）。
     - **展示文本映射绑定为 `deptName`**（即 `label` 绑定为 `deptName`。**绝对禁止**误写为 `label` 或 `name`，否则会导致界面显示 ID 码或显示空白）。
     - 子级节点映射绑定为 `children`。
     ```javascript
     const deptOptions = ref([]);
     const getDeptTree = () => {
       request({ url: '/system/dept/list', method: 'get' }).then(res => {
         deptOptions.value = proxy.handleTree(res.data, "id", "parentId");
       });
     };
     ```

### 4. 附件/上传组件获取 (`sys_file`)
* 获取文件详情调用 `/lowCode/data/sys_file/${id}`。
* **[REQUIRED] 关联查询原始文件名**：在 SQL 中若附件字段存放的是附件ID，且需显示原始文件名，必须 `LEFT JOIN sys_file ON sys_file.id = t.file_field`，在 `SELECT` 中映射为非敏感别名（如 `sys_file.original_name AS originalName` 或 `AS name`）。
* 上传组件的 `:action` 地址统一为 `/lowCode/file/upload/${tableName}`。

### 5. 流程流转状态与审批历史记录 (`flow_instance`, `flow_his_task`)
* 获取某记录的流程审批历史列表、审核详情等，必须基于业务数据 ID 过滤并关联 `flow_instance` 与 `flow_his_task`。
* **通用工作流审核交互接口**：
  * **提交审核 (提审)**：`POST /api/lc/flow/submit`，传参为 `{ modelId, recordId }`。提审成功后，系统会自动更新物理表的审核状态为 `"1"` (审核中)。
  * **审批同意**：`POST /api/lc/flow/approve`，传参为 `{ modelId, recordId, taskId, message, data: {} }`。流转至结束节点时系统自动将审核状态更新为 `"2"` (已通过)。
  * **审批驳回**：`POST /api/lc/flow/reject`，传参为 `{ modelId, recordId, taskId, message, data: {} }`。驳回退回初始节点时系统自动将审核状态更新为 `"3"` (已驳回)。

---

## 第二步：重构 Vue 源码中的数据获取与表单交互逻辑

### 1. 替换静态数据定义与 Props/路由双重兼容
* 将组件中写死的静态 Mock 数据/列表数组重构为空数组，例如 `const list = ref([])` 或 `const stats = reactive({ ... })`。
* **[REQUIRED] defineProps 强约束**：为了让生成的页面组件不仅能作为独立路由页面打开，还能作为弹窗子组件通过 `<dynamic-renderer>` 成功调用，**必须在 `script setup` 头部显式使用 `defineProps` 接收 `id` 和 `mode`**：
  ```javascript
  const props = defineProps({
    id: {
      type: [String, Number],
      default: ''
    },
    mode: {
      type: String,
      default: 'view' // 值包括：add/update/view
    }
  });
  ```
* **[REQUIRED] 计算属性双重兼容（防误触只读）**：读取页面所需的记录主键 ID 和功能模式（mode）时，**必须使用计算属性进行智能的双重兼容处理**（若无显式指定的模式，必须根据主键是否存在动态判断默认模式，无主键时自动兜底为 `'update'` 或 `'add'` 保证可编辑性，而不是无脑兜底只读的 `'view'`）：
  ```javascript
  const recordId = computed(() => props.id || route.query.id || route.params.id || '');
  const formMode = computed(() => {
    if (route.query.mode || route.params.mode) {
      return route.query.mode || route.params.mode;
    }
    if (props.mode && props.mode !== 'view') {
      return props.mode;
    }
    return recordId.value ? 'view' : 'update';
  });
  ```

### 2. 引入请求依赖与配置
* 确认或引入项目中通用的 `request` 工具及 UI 提示工具，并获取当前组件实例的 proxy 上下文（**绝对禁止 `proxy.$request` 与 `proxy.$refs.formRef`**）：
  ```javascript
  import { ref, reactive, computed, onMounted, watch, getCurrentInstance } from 'vue'
  import request from '@/utils/request'
  import { ElMessage, ElMessageBox } from 'element-plus'
  
  const { proxy } = getCurrentInstance();
  const formRef = ref(null); // 在 script setup 中显式定义 ref
  ```

### 3. 编写表单项的字段名替换与数据绑定（CUD表单类）
* **比对定位实际列名**：分析 Vue 页面中定义的表单对象。根据第一步在 `sys_lc_model_column` 中查询到的实际物理表字段列名（如 `rwmc`, `rwlx`, `rwms` 等），将表单对象里的键名全量替换为真实的表结构字段名：
  ```javascript
  // 重构前的 Mock 表单定义
  const form = reactive({
    title: '',
    description: '',
    priority: 'normal'
  })
  
  // 重构后（对齐实际物理表列名）
  const form = reactive({
    rwmc: '', // 任务名称
    rwms: '', // 任务描述
    yxj: 'normal'  // 优先级
  })
  ```
* **同步替换 Template 中的 v-model 绑定**：将 HTML 模板中 `v-model` 绑定的字段同步替换为实际的物理字段名。例如：
  ```html
  <!-- 重构前 -->
  <el-form-item label="任务名称" prop="title">
    <el-input v-model="form.title" placeholder="请输入任务名称" />
  </el-form-item>
  
  <!-- 重构后 -->
  <el-form-item label="任务名称" prop="rwmc">
    <el-input v-model="form.rwmc" placeholder="请输入任务名称" />
  </el-form-item>
  ```

### 4. 编写通用的数据详情加载、提交与修改方法（CUD交互类）
* **[CRITICAL] 通用详情接口强约定**：在任何详情页、表单编辑页中获取单条记录的详细信息时，**必须且强制调用通用 CRUD 接口 `GET /lowCode/data/${tableName}/${recordId}`**！绝对禁止为了获取详情或表单数据而去调用自定义数据服务。该接口返回单一的对象（非数组），成功返回的数据存放在 `res.data` 中。
* **[REQUIRED] 初始化与监听加载**：编辑表单或查看详情页（即 `formMode.value !== 'add'` 且 `recordId.value` 有值）时，**必须在 `onMounted` 钩子中，以及通过 `watch` 监听 `recordId` 的变化**，以自动触发详情接口请求加载数据，并将获取的数据完整回填到表单中。
  ```javascript
  // 初始化触发
  onMounted(async () => {
    // 先加载其他选项数据...
    if (formMode.value !== 'add' && recordId.value) {
      await loadDetailData();
    }
  });

  // 监听主键变化（防止组件被复用时数据不更新）
  watch(() => recordId.value, (newId) => {
    if (newId && formMode.value !== 'add') {
      loadDetailData();
    } else {
      resetFormData();
    }
  });

  // 获取详情数据核心方法
  const loadDetailData = async () => {
    try {
      const res = await request({
        url: `/lowCode/data/${tableName.value}/${recordId.value}`,
        method: 'get'
      });
      if (res.code === 200 && res.data) {
        Object.assign(form, res.data);
      }
    } catch (error) {
      console.error('获取详情数据失败:', error);
      ElMessage.error('加载详情数据失败');
    }
  };
  ```
* **通用提交表单（新增）与修改表单（编辑）接口**：
  * 新增为 `POST /lowCode/data/${tableName}`。
  * 修改/更新（必须在 URL 尾部拼接当前数据记录主键 `recordId.value`）：`PUT /lowCode/data/${tableName}/${recordId.value}`。
  ```javascript
  const submitForm = async () => {
    formRef.value?.validate(async (valid) => {
      if (valid) {
        try {
          const isEdit = formMode.value !== 'add' && recordId.value;
          const url = isEdit ? `/lowCode/data/${tableName.value}/${recordId.value}` : `/lowCode/data/${tableName.value}`;
          const method = isEdit ? 'put' : 'post';
          
          const res = await request({
            url: url,
            method: method,
            data: form
          });
          if (res.code === 200) {
            ElMessage.success(isEdit ? '修改成功' : '新增成功');
            emit('success');
          }
        } catch (error) {
          console.error('保存表单失败:', error);
        }
      }
    });
  };
  ```

### 5. 物理表通用数据列表加载与 CUD 接口约定
* **[CRITICAL] 物理表列表通用接口强约定**：对于页面中常规物理表的数据列表或表格展示，**必须且强制使用内置通用列表接口：`GET /lowCode/data/${tableName}/list`**！绝对不需要、也严禁为通用的列表/表格展示去编写自定义 SQL 数据服务。
* **[CRITICAL] 返回数据映射**：通用列表接口返回结构中，**列表数据存放在 `res.rows` 中，总数据条数存放在 `res.total` 中**！赋值必须严格写为如下形式：
  ```javascript
  const dataList = ref([]);
  const total = ref(0);
  const loading = ref(false);

  const getList = () => {
    loading.value = true;
    request({
      url: `/lowCode/data/${tableName.value}/list`,
      method: 'get',
      params: queryParams
    }).then(res => {
      dataList.value = res.rows || [];
      total.value = res.total || 0;
      loading.value = false;
    }).catch(() => {
      loading.value = false;
    });
  };
  ```
* **批量操作与删除**：
  * 删除：调用 `DELETE /lowCode/data/${tableName}/${ids}`，支持以逗号拼接的多个 ID。
  * 批量新增：`POST /lowCode/data/${tableName}/batch`，body 为对象数组。
  * 批量修改：`PUT /lowCode/data/${tableName}/batch`，body 为对象数组。
  * 批量逻辑删除：`POST /lowCode/data/${tableName}/batchDelete`，body 为 ID 数组。

### 6. 复杂统计/图表类异步获取数据服务逻辑
* 单独的复杂统计、非单表聚合、图表等场景，调用自定义数据服务接口 `/api/lc/data-service/{serviceCode}`，该接口统一采用 `POST`，返回列表结果存放在 `res.data` 中。

---

## 界面渲染与功能控制规范 [Template]

### 1. [CRITICAL] 查看只读模式（`formMode.value === 'view'`）的全覆盖禁用与只读规则
在生成的 Vue 页面模板中，**必须无条件对 `view` 模式进行全局禁用和只读控制**：
1. **所有输入/选择控件设为只读或禁用**：表单内的所有 `el-input`、`el-select`、`el-tree-select`、`el-radio`、`el-checkbox`、`el-date-picker`、`el-cascader`、`el-switch` 等输入与选择组件，**必须**统一绑定 `:disabled="formMode === 'view'"`（或者 `:readonly="formMode === 'view'"`），确保查看模式下用户无法修改任何数据。
2. **禁用或隐藏所有交互与点击功能**：对于页面上的“保存”、“提交”、“重置”、“上传文件”、“删除”、“新增行”等任何具备修改、写入、操作属性的按钮或可点击元素，当 `formMode === 'view'` 时，**必须通过 `v-if="formMode !== 'view'"` 予以彻底隐藏，或绑定 `:disabled="formMode === 'view'"` 予以禁用置灰**。

### 2. [CRITICAL] 表单与详情弹窗（`dynamic-renderer`）及自适应滚动规范
* **添加、修改、查看功能页面跳转/渲染统一性**：无论新增、修改还是查看，弹窗或跳转的目标页面**默认为同一个高定页面**（从可用专属高定路由中精准选取匹配，而不是用默认的 form 路由）。
* **跳转时参数透传**：
  * 跳转新增：`router.push(getRoutePath('/dynamic/模块/详情页编码?mode=add'))`
  * 跳转修改：`router.push(getRoutePath('/dynamic/模块/详情页编码?mode=update&id=' + id))`
  * 跳转查看：`router.push(getRoutePath('/dynamic/模块/详情页编码?mode=view&id=' + id))`
* **弹窗渲染（动态渲染组件调用）**：弹窗内**只能且唯一**放置 `<dynamic-renderer>`。**禁止**在弹窗中额外添加“确定”、“取消”等按钮。
  ```html
  <el-dialog v-model="dialogVisible" :title="formMode === 'add' ? '新增数据' : (formMode === 'update' ? '编辑数据' : '查看详情')" width="70%">
    <div class="iframe-container">
      <dynamic-renderer v-if="dialogVisible" :path="getRoutePath(formPagePath)" :mode="formMode" :id="formId" @success="handleFormSuccess" />
    </div>
  </el-dialog>
  ```
* **[CRITICAL] 弹窗加载与自适应高度滚动**：
  * 包裹 `<dynamic-renderer>` 的外部容器（如 `.iframe-container`）**绝对禁止**使用 `v-loading` 遮罩（防止体验冲突）。
  * 外部包裹容器**必须**具备自适应高度和超高垂直滚动功能。在 CSS 中将其高度设为 `height: auto`，并通过 `max-height: 70vh` 限制其最大高度，同时配置垂直滚动 `overflow-y: auto`。
    ```css
    .iframe-container {
      width: 100%;
      height: auto;
      max-height: 70vh;
      overflow-y: auto;
    }
    ```

---

## 第三步：生成低代码数据服务 (SysLcDataService) 初始化 SQL

### [FORBIDDEN] 数据服务敏感词安全拦截机制与规避拦截黄金法则
后端服务会在保存或更新数据服务配置时对自定义 SQL 进行极度严格的安全拦截。后端使用不区分大小写的正则表达式单词边界匹配模式 `(?s).*\bkeyword\b.*` 对以下 11 个高危敏感词进行拦截校验。一旦自定义 SQL 中作为独立单词包含这些关键词中的任意一个，系统将立即拒绝保存并抛出异常。
* **11 个严禁的高危敏感词**：`delete`, `drop`, `alter`, `truncate`, `create`, `rollback`, `rename`, `comment`, `grant`, `revoke`, `commit`。
* **规避黄金法则**：
  1. **严禁编写任何 CUD 操作**：绝对禁止通过自定义 SQL 实现任何删除（`DELETE`）、更新（`UPDATE`）、新增（`INSERT`）或数据库结构修改（`ALTER`, `DROP`）逻辑。若需逻辑删除过滤，表结构中如果有 `del_flag` 或 `status` 字段，且表结构说明明确指明包含逻辑删除标识，可以在 `WHERE` 条件中编写 `WHERE del_flag = '0'`。
  2. **绝对禁止在自定义 SQL 的任何地方（包含别名、占位符、甚至 SQL 注释）写入 `delete` 等单词本身**！
     - 别名映射：如果前端 Vue 页面中存在类似 `deleteTime`、`deleteBy` 等变量，物理列映射为 `AS delTime`、`AS delBy`。
     - 参数占位符：禁止在 SQL 的占位符中使用敏感词，应当用缩写形式如 `:delTime`、`:delReason` 代替。
     - 注释：自定义 SQL 中的任何地方（包括普通 SQL 注释 `--` 或 `/* ... */`）都绝对禁止出现任何敏感词。

若页面重构时调用了任何通过 `/api/lc/data-service/` 调用的自定义数据服务接口，**必须无一遗漏**地为每个被引用的 `code` 生成对应的 `INSERT INTO sys_lc_data_service` 语句。**绝对不允许以任何理由跳过或省略此步骤**。
1. **唯一性与关联性要求**：
   * **`code` 的唯一性**：由于表中的 `code` 是唯一的，生成的服务编码（如 `api_lc_test_list_summary`）必须具备全局唯一性，且末尾添加 4-6 位随机数，避免与现有服务冲突。
   * **`page_id` 页面绑定**：必须绑定 `page_id` 字段，该字段的值**必须对应为目标页面在 `sys_lc_page_source` 表中的主键 `id`**（如果可以从数据库查询到已有记录的 `id` 则直接填入；若尚未确认，使用占位符 `<page_id>` 并在注释中说明）。
2. **雪花 ID 规范**：必须随机生成或占位一个 18 位数字的长整型主键 ID（例如：`303100000000000001`）。
3. **防报错 SQL 编写准则**：
   * **多表关联别名前缀强约束（防 ambiguous 歧义）**：多表关联（`LEFT JOIN`）时，`SELECT`、`WHERE`、`ORDER BY` 等所有子句中引用的物理列名，**必须强制带上表别名前缀**（如主表 `t.id`、`t.status`；关联表 `c.node_name`），绝对禁止编写无别名前缀的裸列名。
   * **动态过滤条件写法**：必须使用 `( CAST(:paramName AS CHAR) IS NULL OR :paramName = '' OR field = :paramName )` 这种写法，以规避 JDBC 无法推断参数类型报错。左侧列名必须真实存在，否则舍弃 AND 条件。
4. **SQL 示例**：
   ```sql
   INSERT INTO sys_lc_data_service (id, name, code, type, model_id, page_id, status, is_cache, is_limit, del_flag, create_by, create_time)
   VALUES (303112345678901234, '查询测试列表', 'api_lc_test_list_summary_8372', '1', 301760433042362368, <page_id>, '0', '1', '0', '0', 'admin', NOW());
   ```

### 第四步：生成页面源码 (sys_lc_page_source) 更新 SQL
**[MANDATORY]** 无论页面是否引入了数据服务，此步骤都**必须执行**，用于将重构好的 Vue 页面源码持久化回低代码系统。根据第一步解析出来的 `page_code`、`terminal_type` 以及 `model_id` 或 `page_category` 精准定位：
```sql
-- 模型路径定位更新示例（PC 端）
UPDATE sys_lc_page_source
SET vue_source = '<重构后的完整Vue源代码>'
WHERE page_code = 'workbench' AND terminal_type = 'pc' AND model_id = 301760433042362368;

-- 子应用路径定位更新示例（移动端）
UPDATE sys_lc_page_source
SET vue_source = '<重构后的完整Vue源代码>'
WHERE page_code = 'workbench' AND terminal_type = 'mobile' AND page_category = '1223131';
```

### 第五步：【强制最终交付清单】任务完成前必须完整输出以下所有内容

> **[CRITICAL] 这是任务终止前的强制核查门控。在输出任何"完成"、"已完成转换"等结束性话语之前，AI 必须按照以下清单逐项检查并输出，缺少任意一项视为任务未完成，必须补充完整。**

任务结束时，必须以清晰的格式依次输出以下**全部四项内容**，不得跳过或省略任何一项：

**【交付物 1】重构后的完整 Vue 页面代码**
- 必须包含完整的 `<template>`、`<script setup>`、`<style scoped>` 三部分。
- 不得使用 `// ... 保持不变` 等省略注释，所有逻辑必须完整写出。

**【交付物 2】数据服务初始化 SQL（INSERT 语句）**
- 对页面中每一个通过 `/api/lc/data-service/{code}` 调用的自定义服务，**必须一一对应**地输出 `INSERT INTO sys_lc_data_service` 语句。
- 如果本次重构没有引入任何自定义数据服务（页面仅使用了通用 CRUD 接口），则必须在此处明确写出：`-- 本页面无需新增数据服务，直接使用通用 CRUD 接口，无需执行此步骤。`
- **绝对禁止沉默跳过此项**。

**【交付物 3】页面源码更新 SQL（UPDATE 语句）**
- 必须输出精确定位当前页面的 `UPDATE sys_lc_page_source SET vue_source = '...' WHERE ...` 语句。
- WHERE 条件必须包含从第一步提取的 `page_code`、`terminal_type` 以及 `model_id` 或 `page_category`。
- **绝对禁止沉默跳过此项**。

**【交付物 4】本地 SQL 成果物文件（.sql 文件保存约束）**
- **[CRITICAL] 强约束：除了在聊天中完整输出 SQL 以外，必须且强制在项目根目录下的 `doc/sql/` 文件夹中自动创建或更新对应的 `.sql` 文件，保存本次任务的所有 INSERT 与 UPDATE SQL 语句！**
  * 物理文件路径约定为：`doc/sql/dynamic_page_init.sql`（如果 `doc/sql/` 目录不存在，需使用写文件工具自动创建父级目录）。
  * 写入规范：多条 SQL 需要做换行拼接合并写入，并进行安全转义，以确保该文件直接可在数据库客户端无缝执行。
  * 交付时必须提供对应的 markdown 链接，例如 `[dynamic_page_init.sql](file:///c:/projects/base-ry/doc/sql/dynamic_page_init.sql)` 供用户一键点击访问。

**【交付物 5】使用说明摘要**
- 用简洁的 1-3 句话说明本次重构做了什么、调用了哪些接口，方便用户快速确认。

> **自检：在输出完成前，请逐一核对以上五项是否已全部输出。如果发现有任何遗漏，必须立即补充，不得结束会话。**

---

## 具体重构与转换示例

### 场景一：物理表常规数据列表与分类统计（路径：`huidiandian-ui/src/views/pc/dynamic/lc_demo/demo.vue`）

#### 重构前的 Vue 静态代码
```vue
<template>
  <div class="demo-container">
    <div class="sidebar">
      <el-tree :data="treeData" @node-click="handleNodeClick" />
    </div>
    <div class="content">
      <el-table :data="demoList" v-loading="loading">
        <el-table-column prop="title" label="任务标题" />
        <el-table-column prop="statusName" label="任务状态" />
      </el-table>
      <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const treeData = ref([
  { id: 'all', name: '全部(10)', children: [
    { id: '1', name: '进行中(6)' },
    { id: '2', name: '已完成(4)' }
  ]}
])

const demoList = ref([
  { id: 1, title: '静态任务1', statusName: '进行中' },
  { id: 2, title: '静态任务2', statusName: '已完成' }
])
const total = ref(2)
const loading = ref(false)
const queryParams = ref({ pageNum: 1, pageSize: 10, rwzt: '' })
</script>
```

#### 转换后的 Vue 动态代码
```vue
<template>
  <div class="demo-container">
    <div class="sidebar">
      <el-tree :data="treeData" :props="{ label: 'name' }" @node-click="handleNodeClick" />
    </div>
    <div class="content">
      <!-- 列表与分页已完美绑定内置的通用 CRUD 接口 -->
      <el-table :data="demoList" v-loading="loading">
        <el-table-column prop="rwmc" label="任务标题" />
        <el-table-column prop="rwztName" label="任务状态" />
      </el-table>
      <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, getCurrentInstance } from 'vue'
import request from '@/utils/request'

const { proxy } = getCurrentInstance()
const tableName = ref('lc_demo_task')

const treeData = ref([])
const demoList = ref([])
const total = ref(0)
const loading = ref(false)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  rwzt: ''
})

const handleNodeClick = (data) => {
  queryParams.rwzt = data.id === 'all' ? '' : data.id
  queryParams.pageNum = 1
  getList()
}

// 通用物理表列表数据获取规范：使用通用接口，返回数据用 res.rows 赋值，总条数用 res.total 赋值
const getList = async () => {
  loading.value = true
  try {
    const res = await request({
      url: `/lowCode/data/${tableName.value}/list`,
      method: 'get',
      params: queryParams
    })
    demoList.value = res.rows || []
    total.value = res.total || 0
  } catch (error) {
    console.error('获取列表失败:', error)
  } finally {
    loading.value = false
  }
}

// 带数量统计的分类树动态加载方案
const fetchCategoryTree = async () => {
  try {
    // 1. 调用标准接口获取完整的树结构
    const resTree = await request({
      url: '/system/categoryTree/tree',
      method: 'get',
      params: { categoryType: 'lc_demo_task_rwzt' }
    })
    const children = resTree.data?.[0]?.children || resTree.data || []
    
    // 2. 调用自定义的统计计数服务获取每个分类下的记录数量
    const resCount = await request({
      url: '/api/lc/data-service/api_lc_demo_task_count_rwzt_9381',
      method: 'post',
      data: {}
    })
    const countList = resCount.data || []
    const countMap = {}
    let totalCount = 0
    countList.forEach(item => {
      countMap[item.rwzt] = item.count || 0
      totalCount += item.count || 0
    })
    
    // 3. 前端动态合并与回填，拼接 label
    const formattedChildren = children.map(item => ({
      id: item.id,
      name: `${item.name}(${countMap[item.id] || 0})`
    }))
    
    treeData.value = [{
      id: 'all',
      name: `全部(${totalCount})`,
      children: formattedChildren
    }]
  } catch (error) {
    console.error('加载分类树失败:', error)
  }
}

onMounted(() => {
  fetchCategoryTree()
  getList()
})
</script>
```

#### 生成的 SQL 成果物
```sql
-- 1. 为左侧分类树统计数量单独生成自定义 count 服务（严禁通过自定义 SQL 返回整棵分类树）
INSERT INTO sys_lc_data_service (id, name, code, type, model_id, page_id, status, is_cache, is_limit, del_flag, create_by, create_time)
VALUES (303100000000000099, '统计任务状态数量', 'api_lc_demo_task_count_rwzt_9381', '1', 301760433042362368, 3, '0', '1', '0', '0', 'admin', NOW());
```

---

### 场景二：表单提交与修改（路径：`huidiandian-ui/src/views/pc/dynamic/lc_demo/demo_form.vue`，主表：`lc_demo_task`）

#### 重构前的 Vue 静态代码
```vue
<template>
  <el-dialog :model-value="visible" title="编辑任务" width="500px" @close="handleClose">
    <el-form ref="formRef" :model="form" label-width="80px">
      <el-form-item label="任务名称" prop="title">
        <el-input v-model="form.title" placeholder="请输入任务名称" />
      </el-form-item>
      <el-form-item label="部门" prop="deptId">
        <el-select v-model="form.deptId" placeholder="请选择部门" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" @click="onSubmit">提交</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive } from 'vue'

const props = defineProps({
  visible: Boolean,
  id: [Number, String]
})

const emit = defineEmits(['update:visible', 'success'])

const form = reactive({
  title: '',
  deptId: ''
})

const onSubmit = () => {
  console.log('提交表单', form)
  emit('success')
  handleClose()
}

const handleClose = () => {
  emit('update:visible', false)
}
</script>
```

#### 转换后的 Vue 动态代码
```vue
<template>
  <el-dialog :model-value="visible" :title="formMode === 'add' ? '新增任务' : (formMode === 'update' ? '编辑任务' : '查看详情')" width="500px" @close="handleClose">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
      <!-- 字段已被替换为实际表结构的字段名，且在只读模式下控件全部禁用 -->
      <el-form-item label="任务名称" prop="rwmc">
        <el-input v-model="form.rwmc" :disabled="formMode === 'view'" placeholder="请输入任务名称" />
      </el-form-item>
      <el-form-item label="部门" prop="deptId">
        <!-- 部门树展示：显式映射 value="id" 且 label="deptName" 防止显示 ID 或空白 -->
        <el-tree-select
          v-model="form.deptId"
          :data="deptOptions"
          :props="{ value: 'id', label: 'deptName', children: 'children' }"
          value-key="id"
          :disabled="formMode === 'view'"
          placeholder="请选择部门"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <!-- 🌟 只读查看模式下，必须隐藏所有提交/保存按钮 🌟 -->
      <el-button v-if="formMode !== 'view'" type="primary" @click="onSubmit">提交</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, watch, computed, nextTick, onMounted, getCurrentInstance } from 'vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const { proxy } = getCurrentInstance()

const props = defineProps({
  visible: Boolean,
  id: {
    type: [String, Number],
    default: ''
  },
  mode: {
    type: String,
    default: 'view'
  }
})

const emit = defineEmits(['update:visible', 'success'])

const tableName = ref('lc_demo_task')
const formRef = ref(null) // Composition API 显式定义 ref，绝对禁止通过 proxy.$refs.formRef 校验

// 路由与 props 双重兼容获取计算属性
const recordId = computed(() => props.id || '')
const formMode = computed(() => {
  if (props.mode && props.mode !== 'view') {
    return props.mode
  }
  return recordId.value ? 'view' : 'update'
})

// 对应表结构字段进行初始化映射
const form = reactive({
  id: null,
  rwmc: '',
  deptId: ''
})

const rules = {
  rwmc: [{ required: true, message: '任务名称不能为空', trigger: 'blur' }]
}

const deptOptions = ref([])

// 获取部门树列表，使用通用工具 proxy.handleTree 转换扁平结构为树结构
const getDeptTree = async () => {
  try {
    const res = await request({ url: '/system/dept/list', method: 'get' })
    deptOptions.value = proxy.handleTree(res.data, "id", "parentId")
  } catch (error) {
    console.error('加载部门树失败:', error)
  }
}

// 监听可见性，打开时加载详情或重置表单
watch(() => props.visible, (val) => {
  if (val) {
    if (formMode.value !== 'add' && recordId.value) {
      loadDetail(recordId.value)
    } else {
      resetForm()
    }
  }
})

// 加载表单详情（极重要：详情回显强制调用通用单条 CRUD 接口，数据存放于 res.data 中）
const loadDetail = async (id) => {
  try {
    const res = await request({
      url: `/lowCode/data/${tableName.value}/${id}`,
      method: 'get'
    })
    if (res.code === 200 && res.data) {
      Object.assign(form, res.data)
    }
  } catch (error) {
    console.error('加载任务详情失败:', error)
  }
}

// 提交或修改表单数据（新增：POST /lowCode/data/${tableName}，修改：PUT /lowCode/data/${tableName}/${id}）
const onSubmit = async () => {
  formRef.value?.validate(async (valid) => {
    if (valid) {
      try {
        const isEdit = formMode.value !== 'add' && recordId.value
        const url = isEdit ? `/lowCode/data/${tableName.value}/${recordId.value}` : `/lowCode/data/${tableName.value}`
        const method = isEdit ? 'put' : 'post'
        
        const res = await request({
          url,
          method,
          data: form
        })
        if (res.code === 200) {
          ElMessage.success(isEdit ? '修改成功' : '新增成功')
          emit('success')
          handleClose()
        }
      } catch (error) {
        console.error('提交表单失败:', error)
      }
    }
  })
}

const resetForm = () => {
  nextTick(() => {
    formRef.value?.resetFields()
    form.id = null
    form.rwmc = ''
    form.deptId = ''
  })
}

const handleClose = () => {
  emit('update:visible', false)
}

onMounted(() => {
  getDeptTree()
  if (formMode.value !== 'add' && recordId.value) {
    loadDetail(recordId.value)
  }
})
</script>
```

#### 生成的 SQL 成果物
```sql
-- 更新页面源码到 sys_lc_page_source 表（使用 terminal_type = 'pc' 确保精确定位）
UPDATE sys_lc_page_source
SET vue_source = '<重构后的完整Vue源代码>'
WHERE page_code = 'demo_form' AND terminal_type = 'pc' AND model_id = 301760433042362368;
```
