<template>
  <div class="app-container" style="padding:20px">
    <el-row :gutter="20">
      <!-- 左侧树 -->
      <el-col :span="showTree ? 4 : 0" :xs="24" v-if="showTree" class="tree-column">
        <div class="head-container">
          <el-input v-model="filterText" placeholder="搜索内容" clearable prefix-icon="Search" style="margin-bottom: 20px" />
        </div>
        <div class="head-container">
          <el-tree :data="category_idOptions" :props="{ children: 'children' }" :expand-on-click-node="false" :filter-node-method="filterNode" ref="treeRef" node-key="id" highlight-current default-expand-all @node-click="handleNodeClick" />
        </div>
      </el-col>
      <el-col :span="showTree ? 20 : 24" :xs="24" style="position: relative">
        <div class="toggle-tree" @click="showTree = !showTree" :style="{ left: showTree ? '-7px' : '0' }">
           <el-icon><component :is="showTree ? 'ArrowLeft' : 'ArrowRight'" /></el-icon>
        </div>
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="query-form">
          <el-form-item prop="title">
            <el-input v-model="queryParams.title" placeholder="请输入内容标题" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="subtitle">
            <el-input v-model="queryParams.subtitle" placeholder="请输入副标题" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="category_id">
            <el-select v-model="queryParams.category_id" placeholder="请选择所属栏目" clearable style="width:200px">
              <el-option label="全部" value="" />
              <el-option v-for="opt in category_idOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
            </el-select>
          </el-form-item>
          <el-form-item prop="source">
            <el-input v-model="queryParams.source" placeholder="请输入来源" clearable @keyup.enter="handleQuery" />
          </el-form-item>
        </el-form>

        <div class="operation-toolbar mb8">
          <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
          <el-button icon="Operation" @click="openAdvancedQuery">高级查询</el-button>
          <el-button v-if="modelPerm.canAdd === 1" type="primary" plain icon="Plus" @click="handleAdd">添加</el-button>
          <el-button v-if="modelPerm.canEdit === 1" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">修改</el-button>
          <el-button v-if="modelPerm.canDelete === 1" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete">删除</el-button>
          <el-button v-if="modelPerm.canAdd === 1" type="info" plain icon="CopyDocument" :disabled="single" @click="handleCopy()">复制</el-button>

          <el-button v-if="modelPerm.canImport === 1" type="info" plain icon="Upload" @click="handleImport">导入</el-button>
          <el-dropdown v-if="modelPerm.canExport === 1" @command="handleExport">
            <el-button type="warning" plain icon="Download">
              导出<el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="selected" :disabled="multiple">导出所选</el-dropdown-item>
                <el-dropdown-item command="all">导出全部</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <el-button v-if="modelPerm.canEdit === 1" type="primary" plain icon="Operation" @click="showBatchDialog = true">批量操作</el-button>
          <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </div>

        <el-table ref="rowSelectionTableRef" v-loading="loading" :data="dataList" width="100%" style="width: 100%" @selection-change="handleSelectionChange" @row-click="handleTableRowClick">
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column type="index" label="序号" width="70" align="center" />
          <el-table-column label="内容标题" align="left" class-name="list-title-col" prop="title">
            <template #default="scope">
              <el-button link type="primary" @click="handleView(scope.row)">{{ scope.row.title }}</el-button>
            </template>
          </el-table-column>
          <el-table-column label="所属栏目" align="center" width="160">
            <template #default="scope">
              <span>{{ getLabel(category_idOptions, scope.row.category_id) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="内容类型" align="center" width="160">
            <template #default="scope">
              <span>{{ getLabel(content_typeOptions, scope.row.content_type) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="来源" align="center" prop="source" width="160" :show-overflow-tooltip="true" />
          <el-table-column label="作者" align="center" prop="author" width="160" :show-overflow-tooltip="true" />
          <el-table-column label="发布日期" align="center" prop="publish_date" width="160" :show-overflow-tooltip="true" />


        </el-table>

        <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

      </el-col>
    </el-row>
    <el-dialog v-model="formOpen" :title="formTitle" width="80%" align-center draggable append-to-body destroy-on-close class="form-dialog" :show-close="false" @close="handleDialogClose">
       <dynamic-renderer v-if="formOpen" :path="getFormPath()" :mode="formMode" :id="formId" @success="handleFormSuccess" @switch-mode="handleSwitchMode" />
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog v-model="importDialogVisible" title="数据导入" width="500px" append-to-body destroy-on-close @close="handleDialogClose">
      <div class="import-area">
        <el-button icon="Download" @click="downloadTemplate" style="margin-bottom:15px">下载模板</el-button>
        <el-upload
          ref="uploadRef"
          :action="importUploadUrl"
          :auto-upload="false"
          :on-change="handleImportFileChange"
          :limit="1"
          accept=".xlsx,.xls,.csv"
          drag
        >
          <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
          <div class="el-upload__text">拖拽文件到此处，或<em>点击上传</em></div>
          <template #tip>
            <div class="el-upload__tip text-center">支持 .xlsx .xls .csv 格式</div>
          </template>
        </el-upload>
      </div>
      <template #footer>
        <el-button @click="importDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleImportSubmit" :loading="importLoading">确认导入</el-button>
      </template>
    </el-dialog>

    <!-- 批量操作弹窗 -->
    <el-dialog v-model="showBatchDialog" title="批量操作" width="500px" append-to-body destroy-on-close>
      <el-form :model="batchForm" label-width="110px">
        <el-form-item label="选择字段">
          <el-select v-model="batchForm.field" placeholder="请选择要批量修改的字段" style="width:100%">
            <el-option label="所属栏目" value="category_id" />
            <el-option label="内容类型" value="content_type" />
            <el-option label="审核状态" value="audit_state" />
          </el-select>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-radio-group v-model="batchForm.scope">
            <el-radio value="selected">所选数据</el-radio>
            <el-radio value="all">全部数据</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="设置值" v-if="batchForm.field">
          <el-select v-if="batchForm.field === 'category_id'" v-model="batchForm.value" placeholder="请选择" style="width:100%">
            <el-option v-for="opt in category_idOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
          </el-select>
          <el-select v-if="batchForm.field === 'content_type'" v-model="batchForm.value" placeholder="请选择" style="width:100%">
            <el-option v-for="opt in content_typeOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
          </el-select>
          <el-select v-if="batchForm.field === 'audit_state'" v-model="batchForm.value" placeholder="请选择" style="width:100%">
            <el-option v-for="opt in audit_stateOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showBatchDialog = false">取消</el-button>
        <el-button type="primary" @click="handleBatchSubmit" :loading="batchSubmitting">确认更新</el-button>
      </template>
    </el-dialog>


    <!-- 高级查询抽屉 -->
    <el-drawer v-model="showAdvancedQuery" title="高级查询" direction="rtl" size="420px" destroy-on-close>
      <el-form :model="advancedParams" label-width="100px">
        <el-form-item label="内容标题" prop="title">
            <el-input v-model="advancedParams.title" placeholder="请输入内容标题" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="副标题" prop="subtitle">
            <el-input v-model="advancedParams.subtitle" placeholder="请输入副标题" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="所属栏目" prop="category_id">
            <el-select v-model="advancedParams.category_id" placeholder="请选择所属栏目" clearable style="width:100%">
              <el-option label="全部" value="" />
              <el-option v-for="opt in category_idOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
            </el-select>
        </el-form-item>
        <el-form-item label="来源" prop="source">
            <el-input v-model="advancedParams.source" placeholder="请输入来源" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="作者" prop="author">
            <el-input v-model="advancedParams.author" placeholder="请输入作者" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="是否置顶" prop="is_top">
            <el-input v-model="advancedParams.is_top" placeholder="请输入是否置顶" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="是否推荐" prop="is_recommend">
            <el-input v-model="advancedParams.is_recommend" placeholder="请输入是否推荐" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="外链地址" prop="link_url">
            <el-input v-model="advancedParams.link_url" placeholder="请输入外链地址" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="资源链接" prop="resource_url">
            <el-input v-model="advancedParams.resource_url" placeholder="请输入资源链接" clearable @keyup.enter="handleQuery" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleAdvancedReset">重置</el-button>
        <el-button type="primary" @click="handleAdvancedQuery">查询</el-button>
      </template>
    </el-drawer>

    <!-- 预览对话框 -->
    <el-dialog v-model="previewOpen" :title="previewTitle" width="90%" top="2vh" class="preview-dialog" append-to-body destroy-on-close>
      <div class="preview-container" style="height: 85vh">
        <iframe v-if="previewSrc" :src="previewSrc" frameborder="0" width="100%" height="100%"></iframe>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, toRefs, onMounted, watch, computed } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { useRouter } from 'vue-router';
import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';

const metadataStore = useMetadataStore();

const router = useRouter();
const rowSelectionTableRef = ref();
const handleTableRowClick = (row, column, event) => {
  if (event && event.target && event.target.closest && event.target.closest('button,a,input,textarea,select,.el-checkbox,.el-switch,.el-button,.el-link,.el-dropdown,.el-select,.el-table__expand-icon,.drag-handle')) {
    return;
  }
  if (rowSelectionTableRef.value) rowSelectionTableRef.value.toggleRowSelection(row);
};
const loading = ref(true);
const showSearch = ref(true);
const showTree = ref(true);
const ids = ref([]);
const selectedRows = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const dataList = ref([]);
const filterText = ref('');
const treeRef = ref(null);

// 表单对话框状态
const formOpen = ref(false);
const formId = ref(null);
const formMode = ref('add');
const formTitle = ref('');

// 导入状态
const importDialogVisible = ref(false);
const importLoading = ref(false);
const uploadRef = ref(null);
const importFile = ref(null);

// 批量操作状态
const showBatchDialog = ref(false);
const batchSubmitting = ref(false);
const batchForm = reactive({ field: 'category_id', scope: 'selected', value: '' });

// 预览状态
const previewOpen = ref(false);
const previewSrc = ref("");
const previewTitle = ref("");

const modelId = ref('349110370654359552');
const tableName = ref('lc_nrfb');
const appId = ref(sessionStorage.getItem('App-Id'));
// 默认无权，权限接口返回后再显示对应按钮
const modelPerm = reactive({
  loaded: false,
  canList: 0,
  canView: 0,
  canAdd: 0,
  canEdit: 0,
  canDelete: 0,
  canImport: 0,
  canExport: 0
});
const loadModelPermission = async () => {
  try {
    const res = await request({
      url: '/lowCode/modelRole/currentUserInfo/' + modelId.value,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      Object.keys(modelPerm).forEach((key) => {
        if (key === 'loaded') return;
        if (res.data[key] !== undefined && res.data[key] !== null) {
          modelPerm[key] = Number(res.data[key]) === 1 ? 1 : 0;
        }
      });
      if (res.data.canList == null) {
        modelPerm.canList = Number(res.data.canView) === 1 ? 1 : 0;
      }
    }
  } catch (e) {
    console.error('加载模块权限失败:', e);
  } finally {
    modelPerm.loaded = true;
  }
};

const importUploadUrl = computed(() => {
  const path = `/lowCode/data/${tableName.value}/import`;
  if (typeof window.__HC_API_URL__ === 'function') return window.__HC_API_URL__(path);
  return (import.meta.env.VITE_APP_BASE_API || '') + path;
});

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    title: undefined,
    subtitle: undefined,
    category_id: undefined,
    source: undefined,
    author: undefined,
    is_top: undefined,
    is_recommend: undefined,
    link_url: undefined,
    resource_url: undefined,


  }
});
const { queryParams } = toRefs(data);

const category_idOptions = ref([]);
const content_typeOptions = ref([]);
const audit_stateOptions = ref([]);

onMounted(async () => {
  loadOptions();
  await loadModelPermission();
  getList();
});

watch(filterText, (val) => {
  treeRef.value?.filter(val);
});

function filterNode(value, data) {
  if (!value) return true;
  return data.label.indexOf(value) !== -1;
}

function handleNodeClick(data) {
  queryParams.value.category_id = data.id;
  handleQuery();
}

const loadOptions = async () => {
  category_idOptions.value = [{"id":"通知公告","label":"通知公告","name":"通知公告"},{"id":"行业资讯","label":"行业资讯","name":"行业资讯"},{"id":"解决方案","label":"解决方案","name":"解决方案"},{"id":"产品发布","label":"产品发布","name":"产品发布"},{"id":"政策文件","label":"政策文件","name":"政策文件"},{"id":"资料下载","label":"资料下载","name":"资料下载"},{"id":"学习交流","label":"学习交流","name":"学习交流"},{"id":"使用帮助","label":"使用帮助","name":"使用帮助"},{"id":"关于我们","label":"关于我们","name":"关于我们"}];
  content_typeOptions.value = [{"id":"网络课程","label":"网络课程","name":"网络课程"},{"id":"网络培训班","label":"网络培训班","name":"网络培训班"},{"id":"在线试卷","label":"在线试卷","name":"在线试卷"},{"id":"在线考场","label":"在线考场","name":"在线考场"},{"id":"图文资讯","label":"图文资讯","name":"图文资讯"},{"id":"通知公告","label":"通知公告","name":"通知公告"}];
  audit_stateOptions.value = [{"id":"待审核","label":"待审核","name":"待审核"},{"id":"审核通过","label":"审核通过","name":"审核通过"},{"id":"审核不通过","label":"审核不通过","name":"审核不通过"}];
};

const normalizeRangeQueryParams = () => {
  // no range query fields
};

const getList = () => {
  normalizeRangeQueryParams();
  loading.value = true;
  request({
    url: `/lowCode/data/${tableName.value}/list`,
    method: 'get',
    params: queryParams.value
  }).then(res => {
    dataList.value = res.rows;
    total.value = res.total;
    loading.value = false;
  });
};

const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};

const resetQuery = () => {
  queryParams.value.pageNum = 1;
  queryParams.value.pageSize = 10;
  queryParams.value.title = undefined;
  queryParams.value.subtitle = undefined;
  queryParams.value.category_id = undefined;
  queryParams.value.source = undefined;
  queryParams.value.author = undefined;
  queryParams.value.is_top = undefined;
  queryParams.value.is_recommend = undefined;
  queryParams.value.link_url = undefined;
  queryParams.value.resource_url = undefined;
  advancedParams.title = undefined;
  advancedParams.subtitle = undefined;
  advancedParams.category_id = undefined;
  advancedParams.source = undefined;
  advancedParams.author = undefined;
  advancedParams.is_top = undefined;
  advancedParams.is_recommend = undefined;
  advancedParams.link_url = undefined;
  advancedParams.resource_url = undefined;
  if (treeRef.value) treeRef.value.setCurrentKey(null);
  handleQuery();
};

const showAdvancedQuery = ref(false);
const advancedParams = reactive({
    title: undefined,
    subtitle: undefined,
    category_id: undefined,
    source: undefined,
    author: undefined,
    is_top: undefined,
    is_recommend: undefined,
    link_url: undefined,
    resource_url: undefined,

});

const openAdvancedQuery = () => {
  advancedParams.title = queryParams.value.title;
  advancedParams.subtitle = queryParams.value.subtitle;
  advancedParams.category_id = queryParams.value.category_id;
  advancedParams.source = queryParams.value.source;
  advancedParams.author = queryParams.value.author;
  advancedParams.is_top = queryParams.value.is_top;
  advancedParams.is_recommend = queryParams.value.is_recommend;
  advancedParams.link_url = queryParams.value.link_url;
  advancedParams.resource_url = queryParams.value.resource_url;
  showAdvancedQuery.value = true;
};

const applyAdvancedSearch = () => {
  queryParams.value.title = advancedParams.title || undefined;
  queryParams.value.subtitle = advancedParams.subtitle || undefined;
  queryParams.value.category_id = advancedParams.category_id || undefined;
  queryParams.value.source = advancedParams.source || undefined;
  queryParams.value.author = advancedParams.author || undefined;
  queryParams.value.is_top = advancedParams.is_top || undefined;
  queryParams.value.is_recommend = advancedParams.is_recommend || undefined;
  queryParams.value.link_url = advancedParams.link_url || undefined;
  queryParams.value.resource_url = advancedParams.resource_url || undefined;
};

const handleAdvancedQuery = () => {
  applyAdvancedSearch();
  showAdvancedQuery.value = false;
  queryParams.value.pageNum = 1;
  normalizeRangeQueryParams();
  getList();
};

const handleAdvancedReset = () => {
  advancedParams.title = undefined;
  advancedParams.subtitle = undefined;
  advancedParams.category_id = undefined;
  advancedParams.source = undefined;
  advancedParams.author = undefined;
  advancedParams.is_top = undefined;
  advancedParams.is_recommend = undefined;
  advancedParams.link_url = undefined;
  advancedParams.resource_url = undefined;
};

const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
  ids.value = selection.map(item => item.id);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};

const openForm = (mode, id, title) => {
  formMode.value = mode;
  formId.value = id;
  formTitle.value = title;
  formOpen.value = true;
};

const handleFormSuccess = () => {
  formOpen.value = false;
  getList();
};

const handleDialogClose = () => {
  getList();
};

const handleSwitchMode = (mode, id) => {
  formMode.value = mode;
  if (id) formId.value = id;
};

const getFormPath = () => {
  const path = `/dynamic/${tableName.value}/form`;
  const appId = sessionStorage.getItem('App-Id');
  if (appId) return `/app/${appId}${path}`;
  return path;
};

const safeJsonParse = (str) => {
  if (!str) return [];
  try {
    const trimmed = str.trim();
    if (trimmed.startsWith('[') || trimmed.startsWith('{')) {
      const processedStr = trimmed
        .replace(/:\s*(-?\d{15,})(?=\s*[,}\]])/g, ': "$1"')
        .replace(/([\[,]\s*)(-?\d{15,})(?=\s*[,}\]])/g, '$1"$2"');
      return JSON.parse(processedStr);
    }
    return trimmed;
  } catch (e) {
    try {
      return JSON.parse(str);
    } catch (err) {
      return [];
    }
  }
};

const getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = safeJsonParse(value); } catch (e) { valArr = value; }
  }
  const getValueLabel = (val) => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id || node.value) === String(val)) return node.name || node.label;
      if (node.children && node.children.length > 0) stack.push(...node.children);
    }
    return val;
  };
  if (Array.isArray(valArr)) {
    return valArr.map(v => getValueLabel(v)).join(', ');
  }
  return getValueLabel(valArr);
};

const handleFilePreview = (file) => {
  let url = file.url || '';
  if (url && url.startsWith('/lowCode/file/preview') && !url.includes(import.meta.env.VITE_APP_BASE_API)) {
    url = (import.meta.env.VITE_APP_BASE_API || '') + url;
  }
  const name = file.name || '';
  const ext = name.split('.').pop().toLowerCase();
  let type = 'file';
  if (['jpg', 'jpeg', 'png', 'gif', 'bmp'].includes(ext)) type = 'image';
  else if (['mp4', 'avi', 'mov', 'wmv'].includes(ext)) type = 'video';
  else if (['doc', 'docx', 'pdf', 'txt', 'xls', 'xlsx', 'ppt', 'pptx'].includes(ext)) type = 'doc';
  else if (['zip', 'rar', '7z', 'tar', 'gz'].includes(ext)) type = 'zip';
  if (url.includes('/lowCode/preview/viewer')) {
    if (!url.includes('type=')) url += (url.includes('?') ? '&' : '?') + 'type=' + type;
    if (!url.includes('appId=') && appId.value) url += (url.includes('?') ? '&' : '?') + 'appId=' + appId.value;
  }
  previewTitle.value = name;
  previewSrc.value = url;
  previewOpen.value = true;
};

const handleAdd = () => {
  if (!modelPerm.loaded || modelPerm.canAdd !== 1) {
    ElMessage.warning('没有新增权限');
    return;
  }
  openForm('add', null, '新增');
};

const handleUpdate = (row) => {
  if (!modelPerm.loaded || modelPerm.canEdit !== 1) {
    ElMessage.warning('没有修改权限');
    return;
  }
  const id = row?.id || (ids.value.length === 1 ? ids.value[0] : null);
  if (!id) {
    ElMessage.warning('请选择一条数据');
    return;
  }
  openForm('edit', id, '修改');
};

const handleCopy = (row) => {
  if (!modelPerm.loaded || modelPerm.canAdd !== 1) {
    ElMessage.warning('没有新增权限');
    return;
  }
  const id = row?.id || (ids.value.length === 1 ? ids.value[0] : null);
  if (!id) {
    ElMessage.warning('请选择一条数据');
    return;
  }
  openForm('copy', id, '复制');
};

const handleView = (row) => {
  if (!modelPerm.loaded || modelPerm.canView !== 1) {
    ElMessage.warning('没有查看详情权限');
    return;
  }
  openForm('view', row?.id, '查看');
};

const handleImport = () => {
  if (!modelPerm.loaded || modelPerm.canImport !== 1) {
    ElMessage.warning('没有导入权限');
    return;
  }
  importFile.value = null;
  uploadRef.value?.clearFiles?.();
  importDialogVisible.value = true;
};

const buildExportUrl = (mode) => {
  const params = new URLSearchParams();
  if (mode === 'selected') {
    params.set('ids', ids.value.join(','));
  }
  Object.entries(queryParams.value).forEach(([key, val]) => {
    if (['pageNum', 'pageSize'].includes(key)) return;
    if (val !== undefined && val !== null && val !== '') {
      params.set(key, val);
    }
  });
  const qs = params.toString();
  const path = `/lowCode/data/${tableName.value}/export${qs ? `?${qs}` : ''}`;
  return typeof window.__HC_API_URL__ === 'function'
    ? window.__HC_API_URL__(path)
    : (import.meta.env.VITE_APP_BASE_API || '') + path;
};

const handleExport = (mode) => {
  if (!modelPerm.loaded || modelPerm.canExport !== 1) {
    ElMessage.warning('没有导出权限');
    return;
  }
  if (mode === 'selected') {
    if (ids.value.length === 0) {
      ElMessage.warning('请先勾选要导出的数据');
      return;
    }
  }
  window.open(buildExportUrl(mode), '_blank');
};

const downloadTemplate = () => {
  const path = `/lowCode/data/${tableName.value}/importTemplate`;
  const url = typeof window.__HC_API_URL__ === 'function'
    ? window.__HC_API_URL__(path)
    : (import.meta.env.VITE_APP_BASE_API || '') + path;
  window.open(url, '_blank');
};

const handleImportFileChange = (file) => {
  importFile.value = file.raw;
};

const handleImportSubmit = async () => {
  if (!importFile.value) {
    ElMessage.warning('请选择文件');
    return;
  }
  importLoading.value = true;
  try {
    const formData = new FormData();
    formData.append('file', importFile.value);
    const res = await request({
      url: `/lowCode/data/${tableName.value}/import`,
      method: 'post',
      data: formData,
      headers: { 'Content-Type': 'multipart/form-data' }
    });
    if (res.code === 200) {
      ElMessage.success('导入成功');
      importDialogVisible.value = false;
      getList();
    } else {
      ElMessage.error(res.msg || '导入失败');
    }
  } catch (e) {
    ElMessage.error('导入失败');
  } finally {
    importLoading.value = false;
  }
};

const handleBatchSubmit = async () => {
  if (!modelPerm.loaded || modelPerm.canEdit !== 1) {
    ElMessage.warning('没有修改权限');
    return;
  }
  if (!batchForm.field || batchForm.value === '' || batchForm.value === undefined) {
    ElMessage.warning('请选择字段和值');
    return;
  }
  let targetIds = [];
  if (batchForm.scope === 'selected') {
    targetIds = [...ids.value];
    if (targetIds.length === 0) {
      ElMessage.warning('请选择数据');
      return;
    }
  } else {
    targetIds = dataList.value.map(item => item.id);
    if (targetIds.length === 0) {
      ElMessage.warning('当前列表无数据');
      return;
    }
  }
  batchSubmitting.value = true;
  try {
    const payload = targetIds.map(id => ({ id, [batchForm.field]: batchForm.value }));
    const res = await request({
      url: `/lowCode/data/${tableName.value}/batch`,
      method: 'put',
      data: payload
    });
    if (res.code === 200) {
      ElMessage.success('批量更新成功');
      showBatchDialog.value = false;
      getList();
    } else {
      ElMessage.error(res.msg || '批量更新失败');
    }
  } finally {
    batchSubmitting.value = false;
  }
};



const handleDelete = (row) => {
  if (!modelPerm.loaded || modelPerm.canDelete !== 1) {
    ElMessage.warning('没有删除权限');
    return;
  }
  const delIds = row?.id || ids.value.join(',');
  ElMessageBox.confirm('是否确认删除选中的数据项？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }).then(() => {
    return request({ url: `/lowCode/data/${tableName.value}/${delIds}`, method: 'delete' });
  }).then(() => {
    getList();
    ElMessage.success('删除成功');
  }).catch(() => {});
};
</script>

<style scoped>
.tree-column {
  border-right: 1px solid #ebeef5;
  transition: width 0.3s;
}
.head-container {
  margin-bottom: 20px;
}
.toggle-tree {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 14px;
  height: 60px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  border-radius: 15px;
  border: 1px solid #409eff;
  z-index: 100;
  box-shadow: 0 0 4px rgba(0,0,0,0.1);
  color: #409eff;
  opacity: 0.6;
  transition: all 0.3s;
}
.toggle-tree:hover {
  opacity: 1;
  width: 18px;
  background: #f0f7ff;
}
.query-form {
  display: flex;
  flex-wrap: nowrap;
  gap: 12px;
  margin-bottom: 15px;
  background: #fff;
  padding: 15px 15px 0 15px;
  border-radius: 4px;
  overflow: hidden;
}
.query-form :deep(.el-form-item) {
  flex: 0 0 200px;
  margin-right: 0;
}
.operation-toolbar {
  display: flex;
  flex-wrap: nowrap;
  align-items: center;
  gap: 10px;
  overflow-x: auto;
}
.operation-toolbar :deep(.el-button + .el-button) {
  margin-left: 0;
}
.operation-toolbar :deep(.right-toolbar) {
  margin-left: auto;
  flex-shrink: 0;
}
.app-container :deep(.el-table .list-title-col .cell) {
  text-align: left;
  justify-content: flex-start;
  padding-left: 10px;
}
.form-dialog {
  display: flex;
  flex-direction: column;
  height: 90vh;
}
.form-dialog :deep(.el-dialog__header) {
  margin: 0 !important;
  padding: 15px 20px;
  border-bottom: 1px solid #f2f2f2;
  cursor: move;
}
.form-dialog :deep(.el-dialog__body) {
  padding: 0 !important;
  flex: 1;
  overflow: auto;
}
.form-dialog :deep(.app-container) {
  padding: 0 !important;
}
.form-dialog :deep(.el-card) {
  border: none;
}
.preview-dialog :deep(.el-dialog__body) {
  padding: 0 !important;
  overflow: hidden;
}
.preview-dialog :deep(.el-dialog__header) {
  margin: 0;
  padding: 15px 20px;
  border-bottom: 1px solid #f2f2f2;
}
</style>