<template>
  <div class="mobile-list-container">
    <van-search v-model="queryParams.title" placeholder="请输入任务名称" @search="onSearch" />
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list v-model:loading="loading" :finished="finished" finished-text="没有更多了" @load="onLoad">
        <van-cell v-for="item in dataList" :key="item.id" class="list-item" @click="handleView(item)">
          <template #title>
            <span class="custom-title">{{ item.title || '业务单据' }}</span>
          </template>
          <template #label>
            <div class="custom-label">任务描述: {{ item.summary || '无' }}</div>
            <div class="custom-label">
              <div style="display:flex; align-items:center;">
                <span style="margin-right:8px">无权额:</span>
                <div v-if="item.wq">
                  <van-image v-for="(file, idx) in parseFiles(item.wq)" :key="idx" :src="getPreviewUrl(file)" width="35" height="35" radius="4" style="margin-right: 5px;" />
                </div>
                <span v-else>无</span>
              </div>
            </div>
            <div class="custom-label">任务类型: {{ getLabel(category_idOptions, item.category_id) || '无' }}</div>
          </template>
          <template #value>
            <div class="item-ops" @click.stop>
              <van-button size="mini" type="primary" plain @click="handleUpdate(item)">修改</van-button>
              <van-button size="mini" type="danger" plain @click="handleDelete(item)">删除</van-button>
            </div>
          </template>
        </van-cell>
      </van-list>
    </van-pull-refresh>
    
    <van-button icon="plus" type="primary" round class="add-btn" @click="handleAdd" />

    <!-- 侧边栏表单 -->
    <van-popup v-model:show="showDetail" position="right" closeable :style="{ width: '100%', height: '100%' }">
      <dynamic-renderer v-if="showDetail" :path="getFormPath()" :id="currentId" :mode="formMode" @success="handleSuccess" @cancel="showDetail = false" />
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue';
import { showConfirmDialog, showSuccessToast } from 'vant';
import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';
import { getToken } from '@/utils/auth';
import DynamicRenderer from '@/components/DynamicRenderer';

const metadataStore = useMetadataStore();
const dataList = ref([]);
const loading = ref(false);
const finished = ref(false);
const refreshing = ref(false);
const queryParams = reactive({ title: '', pageNum: 1, pageSize: 20 });

const category_idOptions = ref([]);

const showDetail = ref(false);
const currentId = ref(null);
const formMode = ref('view');

const tableName = 'lc_rwfp';

onMounted(() => {
  const appId = sessionStorage.getItem('App-Id');
  metadataStore.getCategoryTree(tableName + '_category_id', appId).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group'].includes('select')) {
      category_idOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      category_idOptions.value = data || [];
    }
  });
  onRefresh();
});

const onLoad = async () => {
  if (refreshing.value) {
    dataList.value = [];
    refreshing.value = false;
  }
  const res = await request({ url: `/lowCode/data/${tableName}/list`, method: 'get', params: queryParams });
  if (res.code === 200) {
    dataList.value.push(...res.rows);
    loading.value = false;
    if (dataList.value.length >= (res.total || 0)) finished.value = true;
    queryParams.pageNum++;
  }
};

const onSearch = () => {
  onRefresh();
};

const onRefresh = () => {
  finished.value = false;
  queryParams.pageNum = 1;
  loading.value = true;
  onLoad();
};

const handleAdd = () => {
  currentId.value = null;
  formMode.value = 'add';
  showDetail.value = true;
};

const handleView = (item) => {
  currentId.value = item.id;
  formMode.value = 'view';
  showDetail.value = true;
};

const handleUpdate = (item) => {
  currentId.value = item.id;
  formMode.value = 'edit';
  showDetail.value = true;
};

const handleDelete = (item) => {
  showConfirmDialog({
    title: '提示',
    message: '确定要删除该数据吗？',
  }).then(async () => {
    const res = await request({ url: `/lowCode/data/${tableName}/${item.id}`, method: 'delete' });
    if (res.code === 200) {
      showSuccessToast('删除成功');
      onRefresh();
    }
  }).catch(() => {});
};

const handleSuccess = () => {
  showDetail.value = false;
  onRefresh();
};

const getFormPath = () => {
  const path = `/dynamic/${tableName}/form`;
  const appId = sessionStorage.getItem('App-Id');
  const base = appId ? `/app/${appId}` : '/main';
  return `${base}/mobile${path}`;
};

const getLabel = (options, value) => {
  if (!options || !Array.isArray(options)) return value;
  const item = options.find(o => String(o.id) === String(value));
  return item ? item.name : value;
};

const ticketMap = reactive({});
const getLcFileTicket = (id) => request({ url: '/lowCode/file/ticket/' + id, method: 'get' });

const getPreviewUrl = (file) => {
  if (!file) return '';
  const id = file.id || (typeof file === 'string' ? file : null);
  if (id && ticketMap[id] && ticketMap[id].includes('ticket=')) return ticketMap[id];

  if (file.url && file.url.startsWith('http')) return file.url;
  let url = file.url || (id ? `/lowCode/file/preview/${id}` : '');
  if (url.startsWith('/')) {
    url = (import.meta.env.VITE_APP_BASE_API || '') + url;
  }

  if (id && !ticketMap[id]) {
    ticketMap[id] = url; 
    getLcFileTicket(id).then(res => {
      if (res.code === 200 && res.data) {
        ticketMap[id] = (import.meta.env.VITE_APP_BASE_API || '') + '/lowCode/file/preview?ticket=' + res.data;
      }
    }).catch(() => {});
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
  margin-bottom: 8px;
}
.custom-title {
  font-weight: 500;
  font-size: 16px;
}
.custom-label {
  color: #969799;
  font-size: 13px;
  margin-top: 4px;
}
.list-item :deep(.van-cell__value) {
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  min-width: 140px;
}
.item-ops {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
/* 新增浮动按钮样式 */
.add-btn {
  position: fixed !important;
  right: 20px !important;
  bottom: 40px !important;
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