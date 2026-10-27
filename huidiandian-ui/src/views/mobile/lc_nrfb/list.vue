<template>
  <div class="mobile-list-container">
    <van-search v-model="queryParams.title" placeholder="请输入内容标题" @search="onSearch" />
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list v-model:loading="loading" :finished="finished" finished-text="没有更多了" @load="onLoad">
        <van-cell v-for="item in dataList" :key="item.id" class="list-item" @click="handleView(item)">
          <template #title>
            <span class="custom-title">{{ item.title || '业务单据' }}</span>
          </template>
          <template #label>
            <div class="custom-label">所属栏目: {{ getLabel(category_idOptions, item.category_id) || '无' }}</div>
            <div class="custom-label">内容类型: {{ getLabel(content_typeOptions, item.content_type) || '无' }}</div>
            <div class="custom-label">来源: {{ item.source || '无' }}</div>
          </template>
          <template #value>
            <div class="item-ops" @click.stop>
              <van-button v-if="modelPerm.canEdit === 1" size="mini" type="primary" plain @click="handleUpdate(item)">修改</van-button>
              <van-button v-if="modelPerm.canDelete === 1" size="mini" type="danger" plain @click="handleDelete(item)">删除</van-button>
            </div>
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
</template>

<script setup>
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
const queryParams = reactive({ title: '', pageNum: 1, pageSize: 20 });

const category_idOptions = ref([]);
const content_typeOptions = ref([]);
const audit_stateOptions = ref([]);

const showDetail = ref(false);
const currentId = ref(null);
const formMode = ref('view');

const tableName = 'lc_nrfb';
const modelId = '349110370654359552';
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
  category_idOptions.value = [{"id":"通知公告","label":"通知公告","name":"通知公告"},{"id":"行业资讯","label":"行业资讯","name":"行业资讯"},{"id":"解决方案","label":"解决方案","name":"解决方案"},{"id":"产品发布","label":"产品发布","name":"产品发布"},{"id":"政策文件","label":"政策文件","name":"政策文件"},{"id":"资料下载","label":"资料下载","name":"资料下载"},{"id":"学习交流","label":"学习交流","name":"学习交流"},{"id":"使用帮助","label":"使用帮助","name":"使用帮助"},{"id":"关于我们","label":"关于我们","name":"关于我们"}];
  content_typeOptions.value = [{"id":"网络课程","label":"网络课程","name":"网络课程"},{"id":"网络培训班","label":"网络培训班","name":"网络培训班"},{"id":"在线试卷","label":"在线试卷","name":"在线试卷"},{"id":"在线考场","label":"在线考场","name":"在线考场"},{"id":"图文资讯","label":"图文资讯","name":"图文资讯"},{"id":"通知公告","label":"通知公告","name":"通知公告"}];
  audit_stateOptions.value = [{"id":"待审核","label":"待审核","name":"待审核"},{"id":"审核通过","label":"审核通过","name":"审核通过"},{"id":"审核不通过","label":"审核不通过","name":"审核不通过"}];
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
    const res = await request({ url: `/lowCode/data/${tableName}/list`, method: 'get', params: queryParams });
    if (res.code === 200) {
      dataList.value.push(...res.rows);
      if (dataList.value.length >= (res.total || 0)) finished.value = true;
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
    const res = await request({ url: `/lowCode/data/${tableName}/${item.id}`, method: 'delete' });
    if (res.code === 200) {
      const success = vant.showSuccessToast || vant.showToast || (vant.Toast ? vant.Toast.success : null);
      if (success) success('删除成功');
      onRefresh();
    }
  };
  confirmVisible.value = true;
};



const onConfirmAction = () => {
  if (confirmAction.value) confirmAction.value();
};

const handleSuccess = () => {
  showDetail.value = false;
  onRefresh();
};

const getFormPath = () => {
  const path = `/dynamic/${tableName}/form`;
  const appId = sessionStorage.getItem('App-Id');
  const base = appId ? `/app/${appId}` : '';
  return `${base}/mobile${path}`;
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
  let url = file.url || (id ? `/lowCode/file/preview?id=${id}` : '');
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
</script>

<style scoped>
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
</style>