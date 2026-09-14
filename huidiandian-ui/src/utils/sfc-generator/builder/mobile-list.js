import { REMOTE_DATA_COMPONENTS, isTextOptionType, buildTextOptionsAssign } from '../config';

function genTemplate(table, columns, bizListCols, mainCol, labelCols, queryCol) {
  const isFlow = table.isWorkflowEnabled === '1';

  const labelHtml = labelCols.map(col => {
    if (REMOTE_DATA_COMPONENTS.includes(col.componentType)) {
      return `            <div class="custom-label">${col.columnComment}: {{ getLabel(${col.columnName}Options, item.${col.columnName}) || '无' }}</div>`;
    } else if (col.componentType === 'image-upload') {
      return `            <div class="custom-label">
              <div style="display:flex; align-items:center;">
                <span style="margin-right:8px">${col.columnComment}:</span>
                <div v-if="item.${col.columnName}">
                  <van-image v-for="(file, idx) in parseFiles(item.${col.columnName})" :key="idx" :src="getPreviewUrl(file)" width="35" height="35" radius="4" style="margin-right: 5px;" />
                </div>
                <span v-else>无</span>
              </div>
            </div>`;
    } else if (col.componentType === 'upload') {
      return `            <div class="custom-label">
              ${col.columnComment}: 
              <template v-if="item.${col.columnName}">
                <span v-for="(file, idx) in parseFiles(item.${col.columnName})" :key="idx" style="margin-right:8px; font-size:12px; color:#1989fa;">{{ file.name || '附件' }}</span>
              </template>
              <span v-else>无</span>
            </div>`;
    } else if (col.componentType === 'city-select' || col.componentType === 'input-relate') {
      return `            <div class="custom-label">${col.columnComment}: {{ item.${col.columnName} || '无' }}</div>`;
    } else if (col.componentType === 'switch') {
      return `            <div class="custom-label">${col.columnComment}: {{ item.${col.columnName} ? '是' : '否' }}</div>`;
    } else {
      return `            <div class="custom-label">${col.columnComment}: {{ item.${col.columnName} || '无' }}</div>`;
    }
  }).join('\n');

  const fallbackLabel = labelCols.length === 0 ? `            <div class="custom-label">ID: {{ item.id }}</div>\n` : '';

  const flowButtonHtml = isFlow 
    ? `              <van-button v-if="modelPerm.canEdit === 1 && (item.audit_status == '0' || !item.audit_status)" size="mini" type="success" plain @click="handleSubmit(item)">提交审核</van-button>\n`
    : '';

  return `<template>
  <div class="mobile-list-container">
    <van-search v-model="queryParams.${queryCol.columnName}" placeholder="请输入${queryCol.columnComment}" @search="onSearch" />
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list v-model:loading="loading" :finished="finished" finished-text="没有更多了" @load="onLoad">
        <van-cell v-for="item in dataList" :key="item.id" class="list-item" @click="handleView(item)">
          <template #title>
            <span class="custom-title">{{ item.${mainCol.columnName} || '业务单据' }}</span>
          </template>
          <template #label>
${labelHtml}
${fallbackLabel}          </template>
          <template #value>
            <div class="item-ops" @click.stop>
              <van-button v-if="modelPerm.canEdit === 1" size="mini" type="primary" plain @click="handleUpdate(item)">修改</van-button>
              <van-button v-if="modelPerm.canDelete === 1" size="mini" type="danger" plain @click="handleDelete(item)">删除</van-button>
${flowButtonHtml}            </div>
          </template>
        </van-cell>
      </van-list>
    </van-pull-refresh>
    
    <van-button v-if="modelPerm.canAdd === 1" icon="plus" type="primary" round class="add-btn" @click="handleAdd" />

    <!-- 侧边栏表单 -->
    <van-popup v-model:show="showDetail" position="right" closeable :style="{ width: '100%', height: '100%' }">
      <dynamic-renderer v-if="showDetail" :path="getFormPath()" :id="currentId" :mode="formMode" @success="handleSuccess" @cancel="showDetail = false" />
    </van-popup>
    <!-- 确认弹窗 -->
    <van-dialog 
      v-model:show="confirmVisible" 
      title="提示" 
      :message="confirmMsg" 
      show-cancel-button 
      @confirm="onConfirmAction" 
    />
  </div>
</template>`;
}

function genScript(table, columns, queryCol) {
  const isFlow = table.isWorkflowEnabled === '1';

  const optionsInit = columns
    .filter(col => REMOTE_DATA_COMPONENTS.includes(col.componentType))
    .map(col => `const ${col.columnName}Options = ref([]);`)
    .join('\n');

  const optionsLoad = columns
    .filter(col => REMOTE_DATA_COMPONENTS.includes(col.componentType))
    .map(col => {
      if (isTextOptionType(col)) {
        return buildTextOptionsAssign(col);
      }
      return `  metadataStore.getCategoryTree(tableName + '_${col.columnName}', appId).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group'].includes('${col.componentType}')) {
      ${col.columnName}Options.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      ${col.columnName}Options.value = data || [];
    }
  });`;
    })
    .join('\n');

  const flowFinishedCheck = isFlow
    ? `      if (dataList.value.length >= res.total) finished.value = true;`
    : `      if (dataList.value.length >= (res.total || 0)) finished.value = true;`;

  const flowSubmitLogic = isFlow
    ? `const handleSubmit = (item) => {
  confirmMsg.value = '确认提交审核吗？';
  confirmAction.value = async () => {
    const res = await request({ url: '/api/lc/flow/submit', method: 'post', data: { modelId: ${table.id}, recordId: item.id } });
    if (res.code === 200) {
      const success = vant.showSuccessToast || vant.showToast || (vant.Toast ? vant.Toast.success : null);
      if (success) success('提交成功');
      onRefresh();
    }
  };
  confirmVisible.value = true;
};` : '';

  return `<script setup>
import { ref, reactive, onMounted, watch } from 'vue';
import * as vant from 'vant';
import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';
import { getToken } from '@/utils/auth';
import DynamicRenderer from '@/components/lowCode/DynamicRenderer';

const metadataStore = useMetadataStore();
const dataList = ref([]);
const loading = ref(false);
const finished = ref(false);
const refreshing = ref(false);
const queryParams = reactive({ ${queryCol.columnName}: '', pageNum: 1, pageSize: 20 });

${optionsInit}

const showDetail = ref(false);
const currentId = ref(null);
const formMode = ref('view');

const tableName = '${table.tableName}';
const modelId = '${table.id}';
// 默认无权，权限加载完成后再显示按钮
const modelPerm = reactive({
  loaded: false,
  canList: 0,
  canView: 0,
  canAdd: 0,
  canEdit: 0,
  canDelete: 0
});
const loadModelPermission = async () => {
  try {
    const res = await request({
      url: '/lowCode/modelRole/currentUserInfo/' + modelId,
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

const confirmVisible = ref(false);
const confirmMsg = ref('');
const confirmAction = ref(null);

onMounted(async () => {
  const appId = sessionStorage.getItem('App-Id');
${optionsLoad}
  await loadModelPermission();
  onRefresh();
});

const onLoad = async () => {
  if (loading.value && queryParams.pageNum !== 1) return;
  loading.value = true;
  if (queryParams.pageNum === 1) {
    dataList.value = [];
    refreshing.value = false;
  }
  try {
    const res = await request({ url: \`/lowCode/data/\${tableName}/list\`, method: 'get', params: queryParams });
    if (res.code === 200) {
      dataList.value.push(...res.rows);
${flowFinishedCheck}
      queryParams.pageNum++;
    }
  } finally {
    loading.value = false;
  }
};

const onSearch = () => {
  onRefresh();
};

const onRefresh = () => {
  queryParams.pageNum = 1;
  finished.value = false;
  loading.value = true;
  onLoad();
};

const handleAdd = () => {
  if (!modelPerm.loaded || modelPerm.canAdd !== 1) {
    vant.showToast('没有新增权限');
    return;
  }
  currentId.value = null;
  formMode.value = 'add';
  showDetail.value = true;
};

const handleView = (item) => {
  if (!modelPerm.loaded || modelPerm.canView !== 1) {
    vant.showToast('没有查看详情权限');
    return;
  }
  currentId.value = item.id;
  formMode.value = 'view';
  showDetail.value = true;
};

const handleUpdate = (item) => {
  if (!modelPerm.loaded || modelPerm.canEdit !== 1) {
    vant.showToast('没有修改权限');
    return;
  }
  currentId.value = item.id;
  formMode.value = 'edit';
  showDetail.value = true;
};

const handleDelete = (item) => {
  if (!modelPerm.loaded || modelPerm.canDelete !== 1) {
    vant.showToast('没有删除权限');
    return;
  }
  confirmMsg.value = '确定要删除该数据吗？';
  confirmAction.value = async () => {
    const res = await request({ url: \`/lowCode/data/\${tableName}/\${item.id}\`, method: 'delete' });
    if (res.code === 200) {
      const success = vant.showSuccessToast || vant.showToast || (vant.Toast ? vant.Toast.success : null);
      if (success) success('删除成功');
      onRefresh();
    }
  };
  confirmVisible.value = true;
};

${flowSubmitLogic}

const onConfirmAction = () => {
  if (confirmAction.value) confirmAction.value();
};

const handleSuccess = () => {
  showDetail.value = false;
  onRefresh();
};

const getFormPath = () => {
  const path = \`/dynamic/\${tableName}/form\`;
  const appId = sessionStorage.getItem('App-Id');
  const base = appId ? \`/app/\${appId}\` : '';
  return \`\${base}/mobile\${path}\`;
};

const getLabel = (options, value) => {
  if (!options || !Array.isArray(options) || value === undefined || value === null) return value;
  const findItem = (list, val) => {
    for (const item of list) {
      if (String(item.id) === String(val)) return item;
      if (item.children && item.children.length > 0) {
        const found = findItem(item.children, val);
        if (found) return found;
      }
    }
    return null;
  };
  const item = findItem(options, value);
  return item ? item.name : value;
};

const getPreviewUrl = (file) => {
  if (!file) return '';
  const id = file.id || (typeof file === 'string' ? file : null);
  if (file.url && file.url.startsWith('http')) return file.url;
  let url = file.url || (id ? \`/lowCode/file/preview?id=\${id}\` : '');
  if (url.startsWith('/')) {
    url = (import.meta.env.VITE_APP_BASE_API || '') + url;
  }
  return url;
};

const parseFiles = (val) => {
  if (!val) return [];
  let list = [];
  if (typeof val === 'string') {
    if (val.startsWith('[')) {
      try { list = JSON.parse(val); } catch (e) { list = []; }
    } else {
      list = val.split(',').filter(Boolean).map(i => ({ id: i }));
    }
  } else {
    list = Array.isArray(val) ? val : [val];
  }
  return list.map(i => (typeof i === 'object' ? i : { id: i }));
};
</script>`;
}

function genStyle() {
  return `<style scoped>
.mobile-list-container {
  min-height: 100vh;
  background: #f7f8fa;
  padding-bottom: 80px;
}
.list-item {
  position: relative;
  margin-bottom: 8px;
  /* 底部预留悬浮操作行，按钮浮于卡片右下角、不占内容横向空间 */
  padding-bottom: 44px;
  min-height: 92px;
}
.custom-title {
  display: block;
  font-weight: 500;
  font-size: 16px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
/* flex 子项默认 min-width:auto 会被 nowrap 标题撑破容器，置 0 使省略号生效 */
.list-item :deep(.van-cell__title) {
  min-width: 0;
}
.custom-label {
  color: #969799;
  font-size: 13px;
  margin-top: 4px;
}
/* 操作按钮悬浮于卡片右下角：脱离文档流、不占内容横向空间（原左右两栏布局标题仅剩半屏） */
.list-item :deep(.van-cell__value) {
  position: absolute;
  right: 12px;
  bottom: 6px;
  top: auto;
  min-width: 0;
}
.item-ops {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 8px;
}
.add-btn {
  position: fixed !important;
  right: 20px !important;
  left: auto !important;
  bottom: 100px !important;
  width: 56px !important;
  height: 56px !important;
  border-radius: 50% !important;
  padding: 0 !important;
  background: linear-gradient(135deg, #1989fa, #0570e1) !important;
  box-shadow: 0 4px 12px rgba(25, 137, 250, 0.4) !important;
  border: none !important;
  display: flex !important;
  align-items: center !important;
  justify-content: center !important;
  z-index: 2000 !important;
  cursor: pointer;
  transition: transform 0.2s cubic-bezier(0.18, 0.89, 0.32, 1.28);
}
.add-btn:active {
  transform: scale(0.9);
  opacity: 0.9;
}
.add-btn :deep(.van-icon),
.add-btn :deep(.van-button__icon) {
  font-size: 28px !important;
  color: #ffffff !important;
  font-weight: bold !important;
}
</style>`;
}

export function buildMobileListSfcTemplate(table, columns) {
  const bizListCols = columns.filter(c => c.isList === 1 && c.columnCategory === 'business');
  const mainCol = bizListCols[0] || columns[0];
  const labelCols = bizListCols.slice(1, 4);
  const queryCol = columns.find(c => c.isQuery === 1 && c.columnCategory === 'business') || mainCol;

  return [
    genTemplate(table, columns, bizListCols, mainCol, labelCols, queryCol),
    genScript(table, columns, queryCol),
    genStyle()
  ].join('\n\n');
}