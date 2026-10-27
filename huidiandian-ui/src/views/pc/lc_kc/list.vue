<template>
  <div class="app-container" style="padding:20px">
    <el-row :gutter="10" class="mb8">
      <el-col v-if="modelPerm.canAdd === 1" :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
      </el-col>
      <el-col v-if="modelPerm.canDelete === 1" :span="1.5">
        <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete">删除</el-button>
      </el-col>
      <right-toolbar @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table ref="rowSelectionTableRef" v-loading="loading" :data="dataList" @selection-change="handleSelectionChange" @row-click="handleTableRowClick">
      <el-table-column type="selection" width="55" align="center" />
          <el-table-column label="课程名称" align="center" prop="title" :show-overflow-tooltip="true" />
          <el-table-column label="学习目标" align="center" prop="summary" :show-overflow-tooltip="true" />
          <el-table-column label="课程分类" align="center">
            <template #default="scope">
              <span>{{ getLabel(category_idOptions, scope.row.category_id) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="附件" align="center" width="150">
            <template #default="scope">
              <div v-if="scope.row.attachment">
                <template v-if="Array.isArray(scope.row.attachment)">
                  <div v-for="(file, idx) in scope.row.attachment" :key="idx" style="margin-bottom: 5px;">
                    <template v-if="file.url && (file.url.includes('type=image') || /\.(jpg|jpeg|png|gif|bmp)$/.test(file.name))">
                      <image-preview :src="file.url" :width="40" :height="40" style="display:inline-block" />
                    </template>
                    <el-button v-else link type="primary" @click="handleFilePreview(file)">{{ file.name }}</el-button>
                  </div>
                </template>
                <span v-else>{{ scope.row.attachment }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="课程编号" align="center" prop="course_no" :show-overflow-tooltip="true" />
          <el-table-column label="讲师" align="center" prop="teacher" :show-overflow-tooltip="true" />
          <el-table-column label="负责人" align="center" prop="principal" :show-overflow-tooltip="true" />
          <el-table-column label="是否公开" align="center" prop="is_pub" :show-overflow-tooltip="true" />
          <el-table-column label="热度评分" align="center" prop="hot_score" :show-overflow-tooltip="true" />
          <el-table-column label="操作" fixed="right" align="center" class-name="small-padding fixed-width" width="160">
            <template #default="scope">
              <el-button v-if="modelPerm.canEdit === 1" link type="primary" icon="Edit" @click="handleUpdate(scope.row)">修改</el-button>
              <el-button v-if="modelPerm.canDelete === 1" link type="danger" icon="Delete" @click="handleDelete(scope.row)">删除</el-button>
            </template>
          </el-table-column>
    </el-table>

    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <el-dialog v-model="formOpen" :title="formMode === 'add' ? '新增' : '修改'" width="80%" align-center draggable append-to-body destroy-on-close class="form-dialog" :show-close="false" @close="handleDialogClose">
       <dynamic-renderer v-if="formOpen" :path="getFormPath()" :mode="formMode" :id="formId" @success="handleFormSuccess" @switch-mode="handleSwitchMode" />
    </el-dialog>

    <!-- 预览对话框 -->
    <el-dialog v-model="previewOpen" :title="previewTitle" width="90%" top="2vh" class="preview-dialog" append-to-body destroy-on-close>
      <div class="preview-container" style="height: 85vh">
        <iframe v-if="previewSrc" :src="previewSrc" frameborder="0" width="100%" height="100%"></iframe>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, toRefs, onMounted } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';

const metadataStore = useMetadataStore();

const rowSelectionTableRef = ref();
const handleTableRowClick = (row, column, event) => {
  if (event && event.target && event.target.closest && event.target.closest('button,a,input,textarea,select,.el-checkbox,.el-switch,.el-button,.el-link,.el-dropdown,.el-select,.el-table__expand-icon,.drag-handle')) {
    return;
  }
  if (rowSelectionTableRef.value) rowSelectionTableRef.value.toggleRowSelection(row);
};
const loading = ref(true);
const ids = ref([]);
const selectedRows = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const dataList = ref([]);

// 表单对话框状态
const formOpen = ref(false);
const formId = ref(null);
const formMode = ref('add');

const previewOpen = ref(false);
const previewSrc = ref("");
const previewTitle = ref("");

const modelId = ref('347964852737806336');
const tableName = ref('lc_kc');
const appId = ref(sessionStorage.getItem('App-Id'));
// 默认无权，权限接口返回后再显示对应按钮
const modelPerm = reactive({
  loaded: false,
  canList: 0,
  canAdd: 0,
  canEdit: 0,
  canDelete: 0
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

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10
  }
});
const { queryParams } = toRefs(data);

const category_idOptions = ref([]);

onMounted(async () => {
  loadOptions();
  await loadModelPermission();
  getList();
});

const loadOptions = async () => {
  metadataStore.getCategoryTree('lc_kc_category_id', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('cascader')) {
      category_idOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      category_idOptions.value = data || [];
    }
  });
};

const getList = () => {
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

const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
  ids.value = selection.map(item => item.id);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};

const openForm = (mode, id) => {
  formMode.value = mode;
  formId.value = id;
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

const getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = JSON.parse(value); } catch (e) { valArr = value; }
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
  openForm('add', null);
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
  openForm('edit', id);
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