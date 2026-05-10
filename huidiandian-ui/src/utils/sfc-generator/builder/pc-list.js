import { REMOTE_DATA_COMPONENTS } from '../config';

function genTemplate(table, columns, treeCol, queryCols, isFlow, listCols) {
  const treeHtml = treeCol ? `    <el-row :gutter="20">
      <!-- 左侧树 -->
      <el-col :span="showTree ? 4 : 0" :xs="24" v-if="showTree" class="tree-column">
        <div class="head-container">
          <el-input v-model="filterText" placeholder="搜索内容" clearable prefix-icon="Search" style="margin-bottom: 20px" />
        </div>
        <div class="head-container">
          <el-tree :data="${treeCol.columnName}Options" :props="{ label: 'name', children: 'children' }" expand-on-click-node :filter-node-method="filterNode" ref="treeRef" node-key="id" highlight-current default-expand-all @node-click="handleNodeClick" />
        </div>
      </el-col>
      <el-col :span="showTree ? 20 : 24" :xs="24" style="position: relative">
        <div class="toggle-tree" @click="showTree = !showTree" :style="{ left: showTree ? '-7px' : '0' }">
           <el-icon><component :is="showTree ? 'ArrowLeft' : 'ArrowRight'" /></el-icon>
        </div>` : '';

  const allQueryParams = [...queryCols.map(c => ({
    type: 'column',
    label: c.columnComment,
    prop: c.columnName,
    comp: c.componentType
  }))];

  if (isFlow) {
    allQueryParams.push({ type: 'flow', label: '审核状态', prop: 'audit_status' });
  }

  const overflow = allQueryParams.length > 4;

  const queryItemsHtml = allQueryParams.map((item, i) => {
    const isHidden = overflow && i >= 4;
    let html = '';
    if (isHidden && i === 4) html += `          <template v-if="searchExpanded">\n`;
    html += `          <el-form-item prop="${item.prop}">\n`;
    if (item.type === 'flow') {
      html += `            <el-select v-model="queryParams.audit_status" placeholder="审核状态" clearable>
              <el-option label="待提交" value="0" />
              <el-option label="审核中" value="1" />
              <el-option label="已通过" value="2" />
              <el-option label="已驳回" value="3" />
            </el-select>\n`;
    } else if (REMOTE_DATA_COMPONENTS.includes(item.comp)) {
      html += `            <el-select v-model="queryParams.${item.prop}" placeholder="${item.label}" clearable>
              <el-option v-for="opt in ${item.prop}Options" :key="opt.id" :label="opt.name" :value="opt.id" />
            </el-select>\n`;
    } else {
      html += `            <el-input v-model="queryParams.${item.prop}" placeholder="${item.label}" clearable @keyup.enter="handleQuery" />\n`;
    }
    html += `          </el-form-item>`;
    if (isHidden && i === allQueryParams.length - 1) html += `\n          </template>`;
    return html;
  }).join('\n');

  const expandButtonHtml = overflow ? `            <el-button link type="primary" @click="searchExpanded = !searchExpanded">
              {{ searchExpanded ? '收起' : '展开' }}
              <el-icon class="el-icon--right"><component :is="searchExpanded ? 'ArrowUp' : 'ArrowDown'" /></el-icon>
            </el-button>` : '';

  let tableColumnsHtml = '';
  if (listCols.length > 0) {
    const firstCol = listCols[0];
    const dialogType = firstCol.relateType || 'select';
    const firstColHtml = firstCol.componentType === 'input-relate' 
      ? `              <div @click="handleView(scope.row)" style="cursor: pointer;">
                <RelatedField v-model="scope.row.${firstCol.columnName}" table-name="${table.tableName}" column-name="${firstCol.columnName}" dialog-type="${dialogType}" show-type="title" :disabled="true" />
              </div>`
      : `              <el-button link type="primary" @click="handleView(scope.row)">{{ scope.row.${firstCol.columnName} }}</el-button>`;

    tableColumnsHtml += `          <el-table-column label="${firstCol.columnComment}" align="center" prop="${firstCol.columnName}">
            <template #default="scope">
${firstColHtml}
            </template>
          </el-table-column>\n`;

    for (let i = 1; i < listCols.length; i++) {
      const col = listCols[i];
      let innerHtml = '';
      let widthAttr = '';
      if (REMOTE_DATA_COMPONENTS.includes(col.componentType)) {
        innerHtml = `              <span>{{ getLabel(${col.columnName}Options, scope.row.${col.columnName}) }}</span>`;
      } else if (col.componentType === 'city-select') {
        widthAttr = ' width="180"';
        innerHtml = `              <city-select v-model="scope.row.${col.columnName}" :disabled="true" />`;
      } else if (col.componentType === 'image-upload') {
        widthAttr = ' width="120"';
        innerHtml = `              <image-upload v-model="scope.row.${col.columnName}" :disabled="true" />`;
      } else if (col.componentType === 'upload') {
        widthAttr = ' width="150"';
        innerHtml = `              <div v-if="scope.row.${col.columnName}">
                <template v-if="Array.isArray(scope.row.${col.columnName})">
                  <div v-for="(file, idx) in scope.row.${col.columnName}" :key="idx" style="margin-bottom: 5px;">
                    <template v-if="file.url && (file.url.includes('type=image') || /\\.(jpg|jpeg|png|gif|bmp)$/.test(file.name))">
                      <image-preview :src="file.url" :width="40" :height="40" style="display:inline-block" />
                    </template>
                    <el-button v-else link type="primary" @click="handleFilePreview(file)">{{ file.name }}</el-button>
                  </div>
                </template>
                <span v-else>{{ scope.row.${col.columnName} }}</span>
              </div>`;
      } else if (col.componentType === 'input-relate') {
        const dType = col.relateType || 'select';
        widthAttr = ' min-width="150"';
        innerHtml = `              <RelatedField v-model="scope.row.${col.columnName}" table-name="${table.tableName}" column-name="${col.columnName}" dialog-type="${dType}" show-type="title" :disabled="true" />`;
      } else {
        tableColumnsHtml += `          <el-table-column label="${col.columnComment}" align="center" prop="${col.columnName}" :show-overflow-tooltip="true" />\n`;
        continue;
      }
      tableColumnsHtml += `          <el-table-column label="${col.columnComment}" align="center"${widthAttr}>
            <template #default="scope">
${innerHtml}
            </template>
          </el-table-column>\n`;
    }
  }

  const flowColumnHtml = isFlow ? `          <el-table-column label="审核状态" align="center" prop="audit_status">
            <template #default="scope">
              <el-tag v-if="scope.row.audit_status == '0' || !scope.row.audit_status" type="info">待提交</el-tag>
              <el-tag v-else-if="scope.row.audit_status == '1'" type="warning">审核中</el-tag>
              <el-tag v-else-if="scope.row.audit_status == '2'" type="success">已通过</el-tag>
              <el-tag v-else-if="scope.row.audit_status == '3'" type="danger">已驳回</el-tag>
            </template>
          </el-table-column>` : '';

  const opsButtonsHtml = isFlow 
    ? `              <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-if="!['1', '2'].includes(scope.row.audit_status)">修改</el-button>
              <template v-if="true">
                <el-button link type="success" icon="Promotion" @click="handleSubmit(scope.row)" v-if="scope.row.audit_status == '0' || !scope.row.audit_status">提交审核</el-button>
              </template>
              <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-if="!['1', '2'].includes(scope.row.audit_status)">删除</el-button>`
    : `              <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)">修改</el-button>
              <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)">删除</el-button>`;

  const endTreeHtml = treeCol ? `      </el-col>\n    </el-row>` : '';

  return `<template>
  <div class="app-container" style="padding:20px">
${treeHtml}
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="query-form">
${queryItemsHtml}
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
${expandButtonHtml}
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
${tableColumnsHtml}
${flowColumnHtml}
          <el-table-column label="操作" fixed="right" align="center" class-name="small-padding fixed-width" width="200">
            <template #default="scope">
              <el-button link type="primary" icon="View" @click="handleView(scope.row)">查看</el-button>
${opsButtonsHtml}
            </template>
          </el-table-column>
        </el-table>

        <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

${endTreeHtml}
    <el-dialog v-model="formOpen" width="1120px" append-to-body destroy-on-close class="form-dialog" :show-close="false">
       <dynamic-renderer v-if="formOpen" :path="getFormPath()" :mode="formMode" :id="formId" @success="handleFormSuccess" @switch-mode="handleSwitchMode" />
    </el-dialog>

    <!-- 预览对话框 -->
    <el-dialog v-model="previewOpen" :title="previewTitle" width="90%" top="2vh" class="preview-dialog" append-to-body destroy-on-close>
      <div class="preview-container" style="height: 85vh">
        <iframe v-if="previewSrc" :src="previewSrc" frameborder="0" width="100%" height="100%"></iframe>
      </div>
    </el-dialog>
  </div>
</template>`;
}

function genScript(table, treeCol, queryCols, isFlow, uniqueRemoteCols) {
  const queryDefaults = queryCols.map(c => `    ${c.columnName}: undefined,`).join('\n');
  const treeDefault = treeCol ? `    ${treeCol.columnName}: undefined,` : '';
  const flowDefault = isFlow ? `    audit_status: undefined` : '';

  const optionsInit = uniqueRemoteCols.map(c => `const ${c.columnName}Options = ref([]);`).join('\n');

  const treeWatchAndMethods = treeCol ? `watch(filterText, (val) => {
  treeRef.value?.filter(val);
});

function filterNode(value, data) {
  if (!value) return true;
  return data.name.indexOf(value) !== -1;
}

function handleNodeClick(data) {
  queryParams.value.${treeCol.columnName} = data.id;
  handleQuery();
}` : '';

  const optionsLoad = uniqueRemoteCols.map(c => `  metadataStore.getCategoryTree('${table.tableName}_${c.columnName}', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('${c.componentType}')) {
      ${c.columnName}Options.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      ${c.columnName}Options.value = data || [];
    }
  });`).join('\n');

  const flowSubmitLogic = isFlow ? `const handleSubmit = (row) => {
  ElMessageBox.confirm('确认提交审核吗？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }).then(() => {
    return request({ url: '/api/lc/flow/submit', method: 'post', data: { modelId: modelId.value, recordId: row.id } });
  }).then(() => {
    ElMessage.success('提交成功');
    getList();
  }).catch(() => {});
};

const handleAudit = (row) => {
  openForm('audit', row.id, '流程审核');
};` : '';

  return `<script setup>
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

const modelId = ref(${table.id});
const tableName = ref('${table.tableName}');
const appId = ref(sessionStorage.getItem('App-Id'));

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
${queryDefaults}
${treeDefault}
${flowDefault}
  }
});
const { queryParams } = toRefs(data);

${optionsInit}

onMounted(() => {
  loadOptions();
  getList();
});

${treeWatchAndMethods}

const loadOptions = async () => {
${optionsLoad}
};

const getList = () => {
  loading.value = true;
  request({
    url: \`/lowCode/data/\${tableName.value}/list\`,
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

const getFormPath = () => {
  const path = \`/dynamic/\${tableName.value}/form\`;
  const appId = sessionStorage.getItem('App-Id');
  if (appId) return \`/app/\${appId}\${path}\`;
  return \`/main\${path}\`;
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
  openForm('add', null, '新增');
};

const handleUpdate = (row) => {
  openForm('edit', row?.id, '修改');
};

const handleView = (row) => {
  openForm('view', row?.id, '查看');
};

${flowSubmitLogic}

const handleDelete = (row) => {
  const delIds = row?.id || ids.value.join(',');
  ElMessageBox.confirm('是否确认删除选中的数据项？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }).then(() => {
    return request({ url: \`/lowCode/data/\${tableName.value}/\${delIds}\`, method: 'delete' });
  }).then(() => {
    getList();
    ElMessage.success('删除成功');
  }).catch(() => {});
};
</script>`;
}

function genStyle() {
  return `<style scoped>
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
</style>`;
}

export function buildListSfcTemplate(table, columns) {
  const treeCol = columns.find(c => c.isQuery === 1 && ['cascader', 'select', 'radio'].includes(c.componentType));
  console.log(treeCol, 'treeCol');
  const queryCols = columns.filter(c => c.isQuery === 1 && c !== treeCol);
  const isFlow = table.isWorkflowEnabled === '1';
  const listCols = columns.filter(c => c.isList === 1);
  const remoteCols = columns.filter(c => (c.isQuery === 1 || c.isList === 1) && REMOTE_DATA_COMPONENTS.includes(c.componentType));
  const uniqueRemoteCols = Array.from(new Map(remoteCols.map(c => [c.columnName, c])).values());

  return [
    genTemplate(table, columns, treeCol, queryCols, isFlow, listCols),
    genScript(table, treeCol, queryCols, isFlow, uniqueRemoteCols),
    genStyle()
  ].join('\n\n');
}