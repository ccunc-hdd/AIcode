<template>
  <div class="app-container" style="padding:20px">
    <el-row :gutter="20">
      <!-- 左侧树 -->
      <el-col :span="showTree ? 4 : 0" :xs="24" v-if="showTree" class="tree-column">
        <div class="head-container">
          <el-input v-model="filterText" placeholder="搜索内容" clearable prefix-icon="Search" style="margin-bottom: 20px" />
        </div>
        <div class="head-container">
          <el-tree :data="category_idOptions" :props="{ label: 'name', children: 'children' }" expand-on-click-node :filter-node-method="filterNode" ref="treeRef" node-key="id" highlight-current default-expand-all @node-click="handleNodeClick" />
        </div>
      </el-col>
      <el-col :span="showTree ? 20 : 24" :xs="24" style="position: relative">
        <div class="toggle-tree" @click="showTree = !showTree" :style="{ left: showTree ? '-7px' : '0' }">
           <el-icon><component :is="showTree ? 'ArrowLeft' : 'ArrowRight'" /></el-icon>
        </div>
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="query-form">
          <el-form-item prop="title">
            <el-input v-model="queryParams.title" placeholder="标题" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_input">
            <el-input v-model="queryParams.test_input" placeholder="单行文本" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_textarea">
            <el-input v-model="queryParams.test_textarea" placeholder="多行文本" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_number">
            <el-input v-model="queryParams.test_number" placeholder="数字框" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <template v-if="searchExpanded">
          <el-form-item prop="test_password">
            <el-input v-model="queryParams.test_password" placeholder="密码框" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_select">
            <el-select v-model="queryParams.test_select" placeholder="下拉选择" clearable>
              <el-option v-for="opt in test_selectOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
            </el-select>
          </el-form-item>
          <el-form-item prop="test_radio">
            <el-select v-model="queryParams.test_radio" placeholder="单选框" clearable>
              <el-option v-for="opt in test_radioOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
            </el-select>
          </el-form-item>
          <el-form-item prop="test_checkbox_single">
            <el-select v-model="queryParams.test_checkbox_single" placeholder="单个勾选" clearable>
              <el-option v-for="opt in test_checkbox_singleOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
            </el-select>
          </el-form-item>
          <el-form-item prop="test_checkbox_group">
            <el-select v-model="queryParams.test_checkbox_group" placeholder="复选框组" clearable>
              <el-option v-for="opt in test_checkbox_groupOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
            </el-select>
          </el-form-item>
          <el-form-item prop="test_switch">
            <el-input v-model="queryParams.test_switch" placeholder="开关" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_cascader">
            <el-select v-model="queryParams.test_cascader" placeholder="级联选择" clearable>
              <el-option v-for="opt in test_cascaderOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
            </el-select>
          </el-form-item>
          <el-form-item prop="test_tree_select">
            <el-select v-model="queryParams.test_tree_select" placeholder="树选择" clearable>
              <el-option v-for="opt in test_tree_selectOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
            </el-select>
          </el-form-item>
          <el-form-item prop="test_transfer">
            <el-select v-model="queryParams.test_transfer" placeholder="穿梭框" clearable>
              <el-option v-for="opt in test_transferOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
            </el-select>
          </el-form-item>
          <el-form-item prop="test_date">
            <el-input v-model="queryParams.test_date" placeholder="日期选择" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_time_picker">
            <el-input v-model="queryParams.test_time_picker" placeholder="时间选择" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_time_select">
            <el-input v-model="queryParams.test_time_select" placeholder="时间点选择" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_rate">
            <el-input v-model="queryParams.test_rate" placeholder="评分" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_slider">
            <el-input v-model="queryParams.test_slider" placeholder="滑块" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_color">
            <el-input v-model="queryParams.test_color" placeholder="颜色选择" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_editor">
            <el-input v-model="queryParams.test_editor" placeholder="富文本编辑器" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_code">
            <el-input v-model="queryParams.test_code" placeholder="代码编辑器" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_image">
            <el-input v-model="queryParams.test_image" placeholder="图片上传" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_file">
            <el-input v-model="queryParams.test_file" placeholder="文件上传" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_city">
            <el-input v-model="queryParams.test_city" placeholder="城市选择" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_map">
            <el-input v-model="queryParams.test_map" placeholder="坐标拾取" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="test_relate">
            <el-input v-model="queryParams.test_relate" placeholder="相关字段(选人)" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="audit_status">
            <el-select v-model="queryParams.audit_status" placeholder="审核状态" clearable>
              <el-option label="待提交" value="0" />
              <el-option label="审核中" value="1" />
              <el-option label="已通过" value="2" />
              <el-option label="已驳回" value="3" />
            </el-select>
          </el-form-item>
          </template>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            <el-button link type="primary" @click="searchExpanded = !searchExpanded">
              {{ searchExpanded ? '收起' : '展开' }}
              <el-icon class="el-icon--right"><component :is="searchExpanded ? 'ArrowUp' : 'ArrowDown'" /></el-icon>
            </el-button>
          </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5">
            <el-button type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete">删除</el-button>
          </el-col>
          <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </el-row>

        <el-table v-loading="loading" :data="dataList" @selection-change="handleSelectionChange">
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column label="快速添加" align="center" prop="kstj">
            <template #default="scope">
              <div @click="handleView(scope.row)" style="cursor: pointer;">
                <RelatedField v-model="scope.row.kstj" table-name="lc_cs" column-name="kstj" dialog-type="quick_add" show-type="title" :disabled="true" />
              </div>
            </template>
          </el-table-column>
          <el-table-column label="标题" align="center" prop="title" :show-overflow-tooltip="true" />
          <el-table-column label="多模块选择" align="center" min-width="150">
            <template #default="scope">
              <RelatedField v-model="scope.row.dmkxz" table-name="lc_cs" column-name="dmkxz" dialog-type="multi_module" show-type="title" :disabled="true" />
            </template>
          </el-table-column>
          <el-table-column label="部分填写" align="center" min-width="150">
            <template #default="scope">
              <RelatedField v-model="scope.row.bftx" table-name="lc_cs" column-name="bftx" dialog-type="partial_fill" show-type="title" :disabled="true" />
            </template>
          </el-table-column>
          <el-table-column label="子表单" align="center" min-width="150">
            <template #default="scope">
              <RelatedField v-model="scope.row.zbd" table-name="lc_cs" column-name="zbd" dialog-type="insert" show-type="title" :disabled="true" />
            </template>
          </el-table-column>
          <el-table-column label="类别" align="center">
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
          <el-table-column label="复选框组" align="center">
            <template #default="scope">
              <span>{{ getLabel(test_checkbox_groupOptions, scope.row.test_checkbox_group) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="级联选择" align="center">
            <template #default="scope">
              <span>{{ getLabel(test_cascaderOptions, scope.row.test_cascader) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="图片上传" align="center" width="120">
            <template #default="scope">
              <image-upload v-model="scope.row.test_image" :disabled="true" />
            </template>
          </el-table-column>
          <el-table-column label="城市选择" align="center" width="180">
            <template #default="scope">
              <city-select v-model="scope.row.test_city" :disabled="true" />
            </template>
          </el-table-column>
          <el-table-column label="相关字段(选人)" align="center" min-width="150">
            <template #default="scope">
              <RelatedField v-model="scope.row.test_relate" table-name="lc_cs" column-name="test_relate" dialog-type="select" show-type="title" :disabled="true" />
            </template>
          </el-table-column>
          <el-table-column label="审核状态" align="center" prop="audit_status">
            <template #default="scope">
              <el-tag v-if="scope.row.audit_status == '0' || !scope.row.audit_status" type="info">待提交</el-tag>
              <el-tag v-else-if="scope.row.audit_status == '1'" type="warning">审核中</el-tag>
              <el-tag v-else-if="scope.row.audit_status == '2'" type="success">已通过</el-tag>
              <el-tag v-else-if="scope.row.audit_status == '3'" type="danger">已驳回</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" fixed="right" align="center" class-name="small-padding fixed-width" width="200">
            <template #default="scope">
              <el-button link type="primary" icon="View" @click="handleView(scope.row)">查看</el-button>
              <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-if="!['1', '2'].includes(scope.row.audit_status)">修改</el-button>
              <template v-if="true">
                <el-button link type="success" icon="Promotion" @click="handleSubmit(scope.row)" v-if="scope.row.audit_status == '0' || !scope.row.audit_status">提交审核</el-button>
              </template>
              <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-if="!['1', '2'].includes(scope.row.audit_status)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />
      </el-col>
    </el-row>
    <el-dialog v-model="formOpen" width="1120px" append-to-body destroy-on-close class="form-dialog" :show-close="false">
       <dynamic-renderer v-if="formOpen" :path="`/dynamic/${tableName}/form`" :mode="formMode" :id="formId" @success="handleFormSuccess" @switch-mode="handleSwitchMode" />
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
import { ref, reactive, toRefs, onMounted, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { useRouter } from 'vue-router';
import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';

const metadataStore = useMetadataStore();
const router = useRouter();
const loading = ref(true);
const showSearch = ref(true);
const searchExpanded = ref(false);
const showTree = ref(true);
const ids = ref([]);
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

// 预览状态
const previewOpen = ref(false);
const previewSrc = ref("");
const previewTitle = ref("");

const modelId = ref(11);
const tableName = ref('lc_cs');

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    title: undefined,
    test_input: undefined,
    test_textarea: undefined,
    test_number: undefined,
    test_password: undefined,
    test_select: undefined,
    test_radio: undefined,
    test_checkbox_single: undefined,
    test_checkbox_group: undefined,
    test_switch: undefined,
    test_cascader: undefined,
    test_tree_select: undefined,
    test_transfer: undefined,
    test_date: undefined,
    test_time_picker: undefined,
    test_time_select: undefined,
    test_rate: undefined,
    test_slider: undefined,
    test_color: undefined,
    test_editor: undefined,
    test_code: undefined,
    test_image: undefined,
    test_file: undefined,
    test_city: undefined,
    test_map: undefined,
    test_relate: undefined,
    category_id: undefined,
    audit_status: undefined
  }
});
const { queryParams } = toRefs(data);

const category_idOptions = ref([]);
const test_selectOptions = ref([]);
const test_radioOptions = ref([]);
const test_checkbox_singleOptions = ref([]);
const test_checkbox_groupOptions = ref([]);
const test_cascaderOptions = ref([]);
const test_tree_selectOptions = ref([]);
const test_transferOptions = ref([]);

onMounted(() => {
  loadOptions();
  getList();
});

watch(filterText, (val) => {
  treeRef.value?.filter(val);
});

function filterNode(value, data) {
  if (!value) return true;
  return data.name.indexOf(value) !== -1;
}

function handleNodeClick(data) {
  queryParams.value.category_id = data.id;
  handleQuery();
}

const loadOptions = async () => {
  metadataStore.getCategoryTree(`${tableName.value}_category_id`).then(data => {
    category_idOptions.value = data || [];
  });
  metadataStore.getCategoryTree(`${tableName.value}_test_select`).then(data => {
    test_selectOptions.value = data || [];
  });
  metadataStore.getCategoryTree(`${tableName.value}_test_radio`).then(data => {
    test_radioOptions.value = data || [];
  });
  metadataStore.getCategoryTree(`${tableName.value}_test_checkbox_single`).then(data => {
    test_checkbox_singleOptions.value = data || [];
  });
  metadataStore.getCategoryTree(`${tableName.value}_test_checkbox_group`).then(data => {
    test_checkbox_groupOptions.value = data || [];
  });
  metadataStore.getCategoryTree(`${tableName.value}_test_cascader`).then(data => {
    test_cascaderOptions.value = data || [];
  });
  metadataStore.getCategoryTree(`${tableName.value}_test_tree_select`).then(data => {
    test_tree_selectOptions.value = data || [];
  });
  metadataStore.getCategoryTree(`${tableName.value}_test_transfer`).then(data => {
    test_transferOptions.value = data || [];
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

const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};

const resetQuery = () => {
  queryParams.value = { pageNum: 1, pageSize: 10 };
  handleQuery();
};

const handleSelectionChange = (selection) => {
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

const handleSwitchMode = (mode, id) => {
  formMode.value = mode;
  if (id) formId.value = id;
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
  const name = file.name || '';
  const ext = name.split('.').pop().toLowerCase();
  let type = 'file';
  if (['jpg', 'jpeg', 'png', 'gif', 'bmp'].includes(ext)) type = 'image';
  else if (['mp4', 'avi', 'mov', 'wmv'].includes(ext)) type = 'video';
  else if (['doc', 'docx', 'pdf', 'txt', 'xls', 'xlsx', 'ppt', 'pptx'].includes(ext)) type = 'doc';
  else if (['zip', 'rar', '7z', 'tar', 'gz'].includes(ext)) type = 'zip';
  if (url.includes('/lowCode/file/preview') && !url.includes('type=')) {
    url += (url.includes('?') ? '&' : '?') + 'type=' + type;
  }
  previewTitle.value = name;
  previewSrc.value = url;
  previewOpen.value = true;
};

const handleAdd = () => {
  openForm('add', null, '新增');
};

const handleUpdate = (row) => {
  openForm('edit', row?.id, '修改');
};

const handleView = (row) => {
  openForm('view', row?.id, '查看');
};

const handleSubmit = (row) => {
  ElMessageBox.confirm('确认提交审核吗？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }).then(() => {
    return request({ url: '/api/lc/flow/submit', method: 'post', data: { modelId: modelId.value, recordId: row.id } });
  }).then(() => {
    ElMessage.success('提交成功');
    getList();
  }).catch(() => {});
};

const handleAudit = (row) => {
  openForm('audit', row.id, '流程审核');
};

const handleDelete = (row) => {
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
  margin-bottom: 15px;
  background: #fff;
  padding: 15px 15px 0 15px;
  border-radius: 4px;
}
.form-dialog :deep(.el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
  display: none;
}
.form-dialog :deep(.el-dialog__body) {
  padding: 0 !important;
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