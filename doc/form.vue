<template>
<div class="workbench-page">
    <!-- NATIVE_BLOCK: top -->
    <div class="top-info-bar" @click="openGzjhDetail">
      <div class="info-left">
        <span class="plan-name">{{ gzjhInfo.title || '未选择工作计划' }}</span>
        <el-tag
          v-if="gzjhInfo.category_id"
          :type="getPriorityTagType(gzjhInfo.category_id)"
          size="small"
          class="priority-tag"
        >
          {{ getPriorityLabel(gzjhInfo.category_id) }}
        </el-tag>
        <span class="info-item">{{ gzjhInfo.zzbm || '-' }}</span>
        <span class="info-item">{{ gzjhInfo.zrr || '-' }}</span>
        <el-progress
          :percentage="Number(gzjhInfo.wcjd) || 0"
          :stroke-width="8"
          class="progress-bar"
        />
        <span class="date-range">{{ gzjhInfo.kssj || '-' }} 至 {{ gzjhInfo.jssj || '-' }}</span>
      </div>
      <div class="info-right">
        <el-tag :type="getAuditStatusTagType(gzjhInfo.shzt)" size="small">
          {{ getAuditStatusLabel(gzjhInfo.shzt) }}
        </el-tag>
      </div>
    </div>
    <!-- /NATIVE_BLOCK -->

    <div class="workbench-layout">
      <!-- 左侧面板 -->
      <div class="left-panel">
        <div class="panel-header">
          <span class="panel-title">计划事项</span>
          <lc-button type="primary" size="small" icon="Plus" @click="handleAddJhsx">新增事项</lc-button>
        </div>
        <!-- LC_BLOCK: left -->
        <lc-list
          ref="lcJhsxListRef"
          table-name="lc_jhsx"
          form-open-type="custom"
          view-type="card"
          layout-mode="compact"
          :default-query-params="{ gzlc: activeGzjhId }"
          :toolbar-buttons="[]"
          :row-buttons="['edit', 'delete']"
          :show-advanced="false"
          @row-click="handleJhsxRowClick"
          @edit="handleJhsxEdit"
          @delete="handleJhsxDelete"
          @add="handleAddJhsx"
        />
        <!-- /LC_BLOCK -->
      </div>

      <!-- 右侧面板 -->
      <div class="right-panel">
        <div class="panel-header">
          <span class="panel-title">
            事项任务 - {{ activeJhsxTitle || '请选择计划事项' }}
          </span>
          <lc-button
            type="primary"
            size="small"
            icon="Plus"
            :disabled="!activeJhsxId"
            :link="`/dynamic/lc_sxrw/form?mode=add&ljjhsx=${activeJhsxId}`"
          >
            新增任务
          </lc-button>
        </div>
        <!-- LC_BLOCK: right -->
        <lc-list
          v-if="activeJhsxId"
          ref="lcSxrwListRef"
          table-name="lc_sxrw"
          form-open-type="custom"
          view-type="table"
          layout-mode="standard"
          :default-query-params="{ ljjhsx: activeJhsxId }"
          :toolbar-buttons="[]"
          :row-buttons="['edit', 'delete']"
          :show-advanced="false"
          @edit="handleSxrwEdit"
          @delete="handleSxrwDelete"
        />
        <div v-else class="empty-placeholder">请在左侧选择计划事项</div>
        <!-- /LC_BLOCK -->
      </div>
    </div>

    <!-- 右下角悬浮待办 -->
    <div class="floating-todo-card">
      <el-scrollbar max-height="240px">
        <lc-todo-list :simple="true" />
      </el-scrollbar>
    </div>

    <!-- 工作计划详情模态框 -->
    <el-dialog
      v-model="gzjhDetailVisible"
      title="工作计划详情"
      width="800px"
      destroy-on-close
    >
      <lc-form v-if="gzjhDetailVisible" ref="lcGzjhFormRef" table-name="lc_gzjh" :id="recordId" :mode="formMode" @success="handleGzjhFormSuccess" @cancel="gzjhDetailVisible = false" />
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


// ==================== 工作计划基本信息 ====================
const gzjhInfo = ref({});
const activeGzjhId = ref(null);

const fetchGzjhInfo = async () => {
  if (!activeGzjhId.value) {
    gzjhInfo.value = {};
    return;
  }
  try {
    const res = await getLcData('api_native_gzjh_info', { id: activeGzjhId.value });
    if (res.code === 200 && res.data) {
      gzjhInfo.value = Array.isArray(res.data) ? res.data[0] : res.data;
    }
  } catch (e) {
    console.error('获取工作计划信息失败', e);
  }
};

// 初始化：加载第一个工作计划
const loadFirstGzjh = async () => {
  try {
    const res = await getLcData('api_native_gzjh_info');
    if (res.code === 200 && res.data) {
      const list = Array.isArray(res.data) ? res.data : [res.data];
      if (list.length > 0) {
        activeGzjhId.value = list[0].id;
        await fetchGzjhInfo();
      }
    }
  } catch (e) {
    console.error('加载工作计划列表失败', e);
  }
};

onMounted(() => {
  loadFirstGzjh();
});

// 工作计划详情模态框
const gzjhDetailVisible = ref(false);
const gzjhFormMode = ref('edit');
const lcGzjhFormRef = ref(null);

const openGzjhDetail = () => {
  if (!activeGzjhId.value) {
    ElMessage.warning('请先选择工作计划');
    return;
  }
  gzjhFormMode.value = 'edit';
  gzjhDetailVisible.value = true;
};

const handleGzjhFormSuccess = () => {
  gzjhDetailVisible.value = false;
  fetchGzjhInfo();
};

// ==================== 计划事项（左侧） ====================
const lcJhsxListRef = ref(null);
const activeJhsxId = ref(null);
const activeJhsxTitle = ref('');

const handleJhsxRowClick = (row) => {
  activeJhsxId.value = row.id;
  activeJhsxTitle.value = row.title || row.name || '';
};

const handleJhsxEdit = (row) => {
  activeJhsxId.value = row?.id ?? activeJhsxId.value;
  // lc-list 内置 dialog 编辑，无需额外处理
};

const handleJhsxDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确认删除该计划事项吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    // lc-list 内置删除逻辑，此处仅做联动处理
    if (activeJhsxId.value === row.id) {
      activeJhsxId.value = null;
      activeJhsxTitle.value = '';
    }
    lcJhsxListRef.value?.refresh?.();
  } catch {
    // 取消删除
  }
};

const handleAddJhsx = () => {
  // lc-list 内置新增弹窗
  lcJhsxListRef.value?.handleAdd?.();
};

// ==================== 事项任务（右侧） ====================
const lcSxrwListRef = ref(null);

const handleSxrwEdit = (row) => {
  // lc-list 内置 dialog 编辑
};

const handleSxrwDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确认删除该事项任务吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    lcSxrwListRef.value?.refresh?.();
  } catch {
    // 取消删除
  }
};

// ==================== 工具函数 ====================
const getPriorityTagType = (priority) => {
  const map = { '高': 'danger', '中': 'warning', '低': 'info' };
  return map[priority] || 'info';
};

const getPriorityLabel = (priority) => {
  return priority || '-';
};

const getAuditStatusTagType = (status) => {
  const map = { '0': 'info', '1': 'warning', '2': 'success', '3': 'danger' };
  return map[status] || 'info';
};

const getAuditStatusLabel = (status) => {
  const map = { '0': '草稿', '1': '待审核', '2': '审核通过', '3': '审核不通过' };
  return map[status] || '未知';
};
</script>

<style scoped>
.workbench-page {
  height: calc(100vh - 84px);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: #f5f7fa;
}

/* 顶部信息栏 */
.top-info-bar {
  height: 80px;
  background: #f0f2f5;
  padding: 8px 16px;
  border-bottom: 1px solid #dcdfe6;
  display: flex;
  align-items: center;
  justify-content: space-between;
  cursor: pointer;
  flex-shrink: 0;
}

.info-left {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  flex: 1;
}

.plan-name {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.priority-tag {
  margin-left: 4px;
}

.info-item {
  font-size: 13px;
  color: #606266;
}

.progress-bar {
  width: 160px;
}

.date-range {
  font-size: 12px;
  color: #909399;
}

.info-right {
  flex-shrink: 0;
}

/* 工作台布局 */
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
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  border-bottom: 1px solid #ebeef5;
  flex-shrink: 0;
}

.panel-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.empty-placeholder {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  font-size: 14px;
}

/* 左侧列表滚动 */
.left-panel :deep(.lc-list-container) {
  height: 100%;
  padding: 12px;
}

.left-panel :deep(.lc-list-layout) {
  height: 100%;
  display: flex;
  flex-direction: row;
}

.left-panel :deep(.lc-list-main) {
  height: 100%;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.left-panel :deep(.data-view-wrapper) {
  flex: 1;
  overflow-y: auto;
  min-height: 0;
}

/* 右侧列表滚动 */
.right-panel :deep(.lc-list-container) {
  height: 100%;
  padding: 12px;
}

.right-panel :deep(.lc-list-layout) {
  height: 100%;
  display: flex;
  flex-direction: row;
}

.right-panel :deep(.lc-list-main) {
  height: 100%;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.right-panel :deep(.data-view-wrapper) {
  flex: 1;
  overflow-y: auto;
  min-height: 0;
}

/* 悬浮待办卡片 */
.floating-todo-card {
  position: fixed;
  bottom: 24px;
  right: 24px;
  width: 260px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
  z-index: 1000;
  padding: 8px;
}
</style>
