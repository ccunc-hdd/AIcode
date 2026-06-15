<template>
<div class="nrfb-workbench" data-lc-dynamic="master_detail">
    <!-- 左侧区域 35% -->
    <div class="left-panel" style="width: 35%">
      <el-tabs v-model="leftActiveTab" class="left-tabs">
        <!-- 页签一：内容列表 -->
        <el-tab-pane label="内容列表" name="list">
          <div class="tab-content">
            <!-- LC_DYNAMIC_START: table_lc_nrfb -->
            <lc-list
              ref="lcListRef"
              table-name="lc_nrfb"
              form-open-type="custom"
              form-path="/dynamic/lc_nrfb/nrfbxqy_2707_1"
              @row-click="handleRowClick"
              @view="handleView"
              @edit="handleEdit"
              @add="handleAdd"
              @selection-change="handleSelectionChange"
            />
            <!-- LC_DYNAMIC_END -->
          </div>
        </el-tab-pane>

        <!-- 页签二：统计概览 -->
        <el-tab-pane label="统计概览" name="stats">
          <div class="tab-content">
            <!-- LC_DYNAMIC_START: stats_overview -->
            <div class="stats-container" data-lc-dynamic="stats_overview">
              <div ref="statsChartRef" class="stats-chart"></div>
            </div>
            <!-- LC_DYNAMIC_END -->
          </div>
        </el-tab-pane>

        <!-- 页签三：快捷操作 -->
        <el-tab-pane label="快捷操作" name="quickActions">
          <div class="tab-content">
            <!-- LC_DYNAMIC_START: quick_actions -->
            <div class="quick-actions" data-lc-dynamic="quick_actions">
              <el-button type="primary" @click="handleBatchAction('audit')">批量审核</el-button>
              <p class="action-hint">选择多条内容后可进行批量操作</p>
              <el-button type="success" @click="handleBatchAction('top')">批量置顶</el-button>
              <p class="action-hint">选择多条内容后可进行批量操作</p>
              <el-button type="warning" @click="handleBatchAction('recommend')">批量推荐</el-button>
              <p class="action-hint">选择多条内容后可进行批量操作</p>
              <el-button type="danger" @click="handleBatchAction('delete')">批量删除</el-button>
              <p class="action-hint">选择多条内容后可进行批量操作</p>
            </div>
            <!-- LC_DYNAMIC_END -->
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 右侧区域 65% -->
    <div class="right-panel" style="width: 65%">
      <el-tabs v-model="rightActiveTab" class="right-tabs">
        <!-- 页签一：内容编辑 -->
        <el-tab-pane label="内容编辑" name="edit">
          <div class="tab-content">
            <!-- LC_DYNAMIC_START: form_lc_nrfb -->
            <lc-form
              ref="lcFormRef"
              table-name="lc_nrfb"
              :id="activeId"
              :mode="activeMode"
              @success="handleFormSuccess"
              @cancel="handleFormCancel"
            />
            <!-- LC_DYNAMIC_END -->
          </div>
        </el-tab-pane>

        <!-- 页签二：审核记录 -->
        <el-tab-pane label="审核记录" name="auditRecords">
          <div class="tab-content">
            <!-- LC_DYNAMIC_START: table_lc_nrfb_audit -->
            <lc-list form-path="/dynamic/lc_nrfb/form"
              ref="auditListRef"
              table-name="lc_nrfb"
              :service-code="'api_audit_records'"
              :query-params="{ id: activeId }"
              :show-tree="false"
              form-open-type="custom"
            />
            <!-- LC_DYNAMIC_END -->
          </div>
        </el-tab-pane>

        <!-- 页签三：预览 -->
        <el-tab-pane label="预览" name="preview">
          <div class="tab-content">
            <!-- LC_DYNAMIC_START: preview -->
            <div class="preview-container" data-lc-dynamic="preview">
              <div class="preview-placeholder">
                <p>预览区域（基于右侧页签一内容自动生成）</p>
              </div>
            </div>
            <!-- LC_DYNAMIC_END -->
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import request from '@/utils/request';
const route = useRoute();
const router = useRouter();

/* __LC_CUSTOM_START__ */
const props = defineProps({
  id: { type: [String, Number], default: undefined },
  mode: { type: String, default: undefined }
});

const emit = defineEmits(['success', 'cancel']);


const lcListRef = ref(null);
const activeId = ref(null);
const activeMode = ref('view');
const leftActiveTab = ref('list');
const rightActiveTab = ref('edit');
const auditListRef = ref(null);
const selectedRows = ref([]);

const handleSelectionChange = (selection) => {
  selectedRows.value = selection || [];
};

const handleRowClick = (row) => {
  activeId.value = row.id;
  activeMode.value = 'view';
  rightActiveTab.value = 'edit';
};

const handleView = (row) => {
  activeId.value = row.id;
  activeMode.value = 'view';
};

const handleEdit = (row) => {
  activeId.value = row.id;
  activeMode.value = 'edit';
  rightActiveTab.value = 'edit';
};

const handleAdd = () => {
  activeId.value = null;
  activeMode.value = 'add';
  rightActiveTab.value = 'edit';
};

const handleFormSuccess = (data) => {
  const newId = data?.id || data;
  if (newId) {
    emit('success', newId);
    if (!props.id) {
      router.replace({ path: route.path, query: { ...route.query, id: newId } });
    }
  }
  activeId.value = null;
  activeMode.value = 'view';
  if (lcListRef.value) {
    lcListRef.value.getList();
  } else if (listRef.value) {
    listRef.value.getList();
  }
};

const handleFormCancel = () => {
  activeId.value = null;
  activeMode.value = 'view';
};


/* __LC_CUSTOM_START__ */
/* __LC_CUSTOM_END__ */

const statsData = ref({});
const loadStatsNrfbOverview = async () => {
  try {
    const res = await request.post('/api/lc/data-service/api_stats_nrfb_overview', {}, { headers: { repeatSubmit: false } });
    if (res.code === 200) {
      statsData.value = res.data ?? res;
    }
  } catch (e) {
    console.error('加载统计概览失败', e);
  }
};

watch(leftActiveTab, (val) => {
  if (val === 'stats') {
    nextTick(() => {
      loadStatsNrfbOverview();
    });
  }
});

onMounted(() => {
  if (leftActiveTab.value === 'stats') {
    loadStatsNrfbOverview();
  }
});
/* __LC_CUSTOM_END__ */
</script>

<style scoped>
.nrfb-workbench {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

.left-panel,
.right-panel {
  height: 100%;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.left-panel {
  border-right: 1px solid #e4e7ed;
}

.left-tabs,
.right-tabs {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.left-tabs :deep(.el-tabs__content),
.right-tabs :deep(.el-tabs__content) {
  flex: 1;
  overflow: hidden;
}

.tab-content {
  height: 100%;
  overflow-y: auto;
  padding: 16px;
}

.quick-actions {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 20px;
}

.action-hint {
  color: #909399;
  font-size: 12px;
  margin: 0 0 8px 0;
}

.preview-container {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.preview-placeholder {
  text-align: center;
  color: #909399;
  font-size: 14px;
}
</style>

<style scoped>
.iframe-container {
  max-height: 70vh;
  overflow-y: auto;
}
</style>