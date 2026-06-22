<template>
<div class="workbench-root">
    <!-- NATIVE_BLOCK: top_info -->
    <div class="top-info-card" @click="openGzjhDetail">
      <div class="top-info-content" v-if="gzjhInfo">
        <div class="info-left">
          <span class="info-title">{{ gzjhInfo.title || '未命名计划' }}</span>
          <el-tag :type="getPriorityTagType(gzjhInfo.category_id)" size="small" class="info-tag">
            {{ getPriorityLabel(gzjhInfo.category_id) }}
          </el-tag>
          <span class="info-dept">{{ gzjhInfo.zzbm || '-' }}</span>
          <span class="info-person">{{ gzjhInfo.zrr || '-' }}</span>
          <el-progress
            :percentage="Number(gzjhInfo.wcjd) || 0"
            :stroke-width="8"
            class="info-progress"
          />
          <span class="info-date">{{ gzjhInfo.kssj || '-' }} 至 {{ gzjhInfo.jssj || '-' }}</span>
        </div>
        <div class="info-right">
          <el-tag :type="getAuditStatusTagType(gzjhInfo.shzt)" effect="dark" size="small">
            {{ getAuditStatusLabel(gzjhInfo.shzt) }}
          </el-tag>
        </div>
      </div>
      <div v-else class="top-info-empty">暂无工作计划数据，请先创建</div>
    </div>
    <!-- /NATIVE_BLOCK -->

    <div class="workbench-layout">
      <!-- 左侧面板 -->
      <div class="left-panel">
        <div class="panel-header">
          <span class="panel-title">计划事项</span>
          <lc-button type="primary" size="small" icon="Plus" @click="handleAddJhsx">新增事项</lc-button>
        </div>
        <!-- LC_BLOCK: left_list -->
        <lc-list
          ref="leftListRef"
          table-name="lc_jhsx"
          form-open-type="dialog"
          view-type="card"
          layout-mode="compact"
          :default-query-params="leftQueryParams"
          :toolbar-buttons="[]"
          :row-buttons="['view', 'edit', 'delete']"
          :show-advanced="false"
          @row-click="handleJhsxRowClick"
          @delete="handleJhsxDelete"
          @add="handleAddJhsx"
        />
        <!-- /LC_BLOCK -->
      </div>

      <!-- 右侧面板 -->
      <div class="right-panel">
        <div class="panel-header">
          <span class="panel-title">
            事项任务
            <template v-if="selectedJhsxName"> - {{ selectedJhsxName }}</template>
          </span>
          <lc-button type="primary" size="small" icon="Plus" @click="handleAddSxrw">新增任务</lc-button>
        </div>
        <!-- LC_BLOCK: right_list -->
        <lc-list
          ref="rightListRef"
          table-name="lc_sxrw"
          form-open-type="dialog"
          view-type="table"
          layout-mode="standard"
          :default-query-params="rightQueryParams"
          :toolbar-buttons="[]"
          :row-buttons="['view', 'edit', 'delete']"
          :show-advanced="false"
          @delete="handleSxrwDelete"
          @add="handleAddSxrw"
        />
        <!-- /LC_BLOCK -->
      </div>
    </div>

    <!-- LC_BLOCK: floating_todo -->
    <div class="floating-todo-card">
      <div class="floating-todo-header">待办事项</div>
      <el-scrollbar max-height="240px">
        <lc-todo-list :simple="true" />
      </el-scrollbar>
    </div>
    <!-- /LC_BLOCK -->

    <!-- 工作计划详情模态框 -->
    <el-dialog
      v-model="gzjhDetailVisible"
      title="工作计划详情"
      width="800px"
      destroy-on-close
      :close-on-click-modal="false"
    >
      <lc-form v-if="gzjhDetailVisible" ref="gzjhFormRef" table-name="lc_gzjh" :id="recordId" :mode="formMode" layout-:mode="formMode" @success="handleGzjhFormSuccess" @cancel="gzjhDetailVisible = false" />
    </el-dialog>
  </div>
</template>

<script setup>
import { useRouter, useRoute } from 'vue-router';
import { ref, computed, onMounted } from 'vue';
import { getLcData } from '@/api/lc/dataService';
import { ElMessage, ElMessageBox } from 'element-plus';
const props = defineProps({
  id: { type: [String, Number], default: undefined },
  mode: { type: String, default: undefined }
});
const emit = defineEmits(['success', 'cancel']);
const route = useRoute();
const router = useRouter();





const recordId = computed(() => props.id || route.query.id || route.params.id || '');

const formMode = computed(() => {
  let m = (props.mode || route.query.mode || route.params.mode || '').toString().toLowerCase().trim();
  if (['edit', 'update', 'modify'].includes(m)) return 'update';
  if (['add', 'create', 'new'].includes(m)) return 'add';
  if (['view', 'detail', 'read'].includes(m)) return 'view';
  return recordId.value ? 'view' : 'add';
});


// ---------- 顶部工作计划信息 ----------
const gzjhInfo = ref(null);
const currentGzjhId = ref(null);
const gzjhDetailVisible = ref(false);
const gzjhFormMode = ref('edit');
const gzjhFormRef = ref(null);

const fetchGzjhInfo = async () => {
  try {
    const res = await getLcData('api_native_gzjh_info');
    if (res.code === 200 && res.data) {
      const data = Array.isArray(res.data) ? res.data[0] : res.data;
      gzjhInfo.value = data;
      currentGzjhId.value = data.id;
    } else {
      gzjhInfo.value = null;
      currentGzjhId.value = null;
    }
  } catch (e) {
    console.error('获取工作计划信息失败', e);
    gzjhInfo.value = null;
    currentGzjhId.value = null;
  }
};

const openGzjhDetail = () => {
  if (!currentGzjhId.value) {
    ElMessage.warning('暂无工作计划可查看');
    return;
  }
  gzjhFormMode.value = 'edit';
  gzjhDetailVisible.value = true;
};

const handleGzjhFormSuccess = () => {
  gzjhDetailVisible.value = false;
  fetchGzjhInfo();
};

// ---------- 左侧计划事项 ----------
const leftListRef = ref(null);
const selectedJhsxId = ref(null);
const selectedJhsxName = ref('');

const leftQueryParams = computed(() => ({
}));

const handleJhsxRowClick = (row) => {
  selectedJhsxId.value = row.id;
  selectedJhsxName.value = row.title || row.name || '';
};


const handleJhsxDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确认删除该计划事项吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    // 调用通用删除接口
    const res = await fetch(`/lowCode/data/lc_jhsx/${row.id}`, { method: 'DELETE' });
    if (res.ok) {
      ElMessage.success('删除成功');
      if (selectedJhsxId.value === row.id) {
        selectedJhsxId.value = null;
        selectedJhsxName.value = '';
      }
      leftListRef.value?.refresh?.();
    } else {
      ElMessage.error('删除失败');
    }
  } catch (e) {
    if (e !== 'cancel') {
      console.error('删除计划事项失败', e);
    }
  }
};

const handleAddJhsx = () => {
  // 触发左侧列表的新增事件，由 lc-list 内置 dialog 处理
  leftListRef.value?.handleAdd?.();
};

// ---------- 右侧事项任务 ----------
const rightListRef = ref(null);

const rightQueryParams = computed(() => ({
}));


const handleSxrwDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确认删除该事项任务吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    const res = await fetch(`/lowCode/data/lc_sxrw/${row.id}`, { method: 'DELETE' });
    if (res.ok) {
      ElMessage.success('删除成功');
      rightListRef.value?.refresh?.();
    } else {
      ElMessage.error('删除失败');
    }
  } catch (e) {
    if (e !== 'cancel') {
      console.error('删除事项任务失败', e);
    }
  }
};

const handleAddSxrw = () => {
  rightListRef.value?.handleAdd?.();
};

// ---------- 工具函数 ----------
const getPriorityTagType = (categoryId) => {
  const map = { '1': 'danger', '2': 'warning', '3': 'info' };
  return map[categoryId] || 'info';
};

const getPriorityLabel = (categoryId) => {
  const map = { '1': '高', '2': '中', '3': '低' };
  return map[categoryId] || '未知';
};

const getAuditStatusTagType = (shzt) => {
  const map = { '0': 'info', '1': 'warning', '2': 'success', '3': 'danger' };
  return map[shzt] || 'info';
};

const getAuditStatusLabel = (shzt) => {
  const map = { '0': '草稿', '1': '待审核', '2': '审核通过', '3': '审核不通过' };
  return map[shzt] || '未知';
};

// ---------- 初始化 ----------
onMounted(() => {
  fetchGzjhInfo();
});
</script>

<style scoped>
.workbench-root {
  height: calc(100vh - 84px);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

/* 顶部信息卡片 */
.top-info-card {
  height: 80px;
  background-color: #f5f7fa;
  padding: 8px 16px;
  border-bottom: 1px solid #e4e7ed;
  cursor: pointer;
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

.top-info-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
}

.info-left {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.info-title {
  font-weight: 600;
  font-size: 16px;
  color: #303133;
}

.info-tag {
  margin-left: 4px;
}

.info-dept,
.info-person {
  font-size: 13px;
  color: #606266;
}

.info-progress {
  width: 160px;
}

.info-date {
  font-size: 12px;
  color: #909399;
}

.info-right {
  flex-shrink: 0;
}

.top-info-empty {
  width: 100%;
  text-align: center;
  color: #909399;
  font-size: 14px;
}

/* 下方主体布局 */
.workbench-layout {
  display: flex;
  flex: 1;
  overflow: hidden;
}

.left-panel {
  width: 30%;
  border-right: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
  background: #fff;
}

.right-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #fff;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  border-bottom: 1px solid #ebeef5;
  flex-shrink: 0;
}

.panel-title {
  font-weight: 600;
  font-size: 15px;
  color: #303133;
}

/* 悬浮待办 */
.floating-todo-card {
  position: fixed;
  right: 24px;
  bottom: 24px;
  width: 260px;
  background-color: #ffffff;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
  z-index: 1000;
  overflow: hidden;
}

.floating-todo-header {
  padding: 10px 14px;
  background-color: #f5f7fa;
  border-bottom: 1px solid #e4e7ed;
  font-weight: 600;
  font-size: 13px;
  color: #303133;
}

/* 左右面板内的低代码列表高度自适应与垂直滚动 */
.left-panel :deep(.lc-list-container),
.right-panel :deep(.lc-list-container) {
  height: 100%;
  padding: 12px;
}

.left-panel :deep(.lc-list-layout),
.right-panel :deep(.lc-list-layout) {
  height: 100%;
  display: flex;
  flex-direction: row;
}

.left-panel :deep(.lc-list-main),
.right-panel :deep(.lc-list-main) {
  height: 100%;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.left-panel :deep(.data-view-wrapper),
.right-panel :deep(.data-view-wrapper) {
  flex: 1;
  overflow-y: auto;
  min-height: 0;
}
</style>
