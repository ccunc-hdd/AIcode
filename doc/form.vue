<template>
  <div class="content-publish-workbench h-full overflow-hidden">
    <div class="workbench-layout">
      <!-- 左侧面板 -->
      <div class="left-panel">
        <div class="stage-tabs">
          <div
            v-for="tab in leftTabs"
            :key="tab.value"
            class="stage-item"
            :class="{ active: leftActiveStage === tab.value }"
            @click="switchLeftStage(tab.value)"
          >
            <span>{{ tab.label }}</span>
          </div>
        </div>

        <!-- LC_BLOCK: left-tab-1 -->
        <div v-if="leftActiveStage === 'list'" class="tab-content">
          <lc-list
            ref="lcListRef"
            table-name="lc_nrfb"
            form-open-type="custom"
            view-type="table"
            :toolbar-buttons="[{ type: 'add', label: '新建内容' }]"
            :row-buttons="[{ type: 'view', label: '查看' }, { type: 'edit', label: '编辑' }, { type: 'delete', label: '删除', confirm: true }]"
            :show-advanced="false"
            @row-click="handleRowClick"
            @view="handleView"
            @edit="handleEdit"
            @add="handleAdd"
            @selection-change="handleSelectionChange"
          />
        </div>
        <!-- /LC_BLOCK -->

        <!-- LC_BLOCK: left-tab-2 -->
        <div v-if="leftActiveStage === 'stats'" class="tab-content">
          <lc-stats
            service-code="api_stats_nrfb_overview"
            layout="grid"
            theme="gradient"
            :cols="2"
            title="内容发布统计概览"
            :labels-map="{
              totalPublish: '总发布量',
              totalViews: '总浏览量',
              topCount: '置顶内容数量',
              recommendCount: '推荐内容数量',
              pendingCount: '待审核',
              approvedCount: '通过',
              rejectedCount: '驳回'
            }"
          />
        </div>
        <!-- /LC_BLOCK -->

        <!-- LC_BLOCK: left-tab-3 -->
        <div v-if="leftActiveStage === 'actions'" class="tab-content quick-actions">
          <div class="action-group">
            <el-button type="primary" icon="Check" @click="handleBatchAction('audit')">批量审核</el-button>
            <p class="action-tip">选择多条内容后可进行批量操作</p>
          </div>
          <div class="action-group">
            <el-button type="default" icon="Top" @click="handleBatchAction('top')">批量置顶</el-button>
            <p class="action-tip">选择多条内容后可进行批量操作</p>
          </div>
          <div class="action-group">
            <el-button type="default" icon="Star" @click="handleBatchAction('recommend')">批量推荐</el-button>
            <p class="action-tip">选择多条内容后可进行批量操作</p>
          </div>
          <div class="action-group">
            <el-button type="danger" icon="Delete" @click="handleBatchAction('delete')">批量删除</el-button>
            <p class="action-tip">选择多条内容后可进行批量操作</p>
          </div>
        </div>
        <!-- /LC_BLOCK -->
      </div>

      <!-- 右侧面板 -->
      <div class="right-panel">
        <div class="stage-tabs">
          <div
            v-for="tab in rightTabs"
            :key="tab.value"
            class="stage-item"
            :class="{ active: rightActiveStage === tab.value }"
            @click="switchRightStage(tab.value)"
          >
            <span>{{ tab.label }}</span>
          </div>
        </div>

        <!-- LC_BLOCK: right-tab-1 -->
        <div v-if="rightActiveStage === 'edit'" class="tab-content">
          <lc-form
            ref="lcFormRef"
            table-name="lc_nrfb"
            :id="activeId"
            :mode="activeMode"
            @success="handleFormSuccess"
            @cancel="handleFormCancel"
          />
          <!-- LC_BLOCK: right-tab-1-sub -->
          <div class="sub-table-section" v-if="activeId">
            <h4 class="sub-table-title">关联内容明细</h4>
            <lc-list
              ref="lcSubListRef"
              table-name="lc_nrmx"
              form-open-type="custom"
              view-type="card"
              :default-query-params="{ nrfb_id: activeId }"
              :toolbar-buttons="[{ type: 'add', label: '新增明细' }]"
              :row-buttons="[{ type: 'edit', label: '编辑' }, { type: 'delete', label: '删除', confirm: true }]"
              :show-advanced="false"
            />
          </div>
          <!-- /LC_BLOCK -->
        </div>
        <!-- /LC_BLOCK -->

        <!-- LC_BLOCK: right-tab-2 -->
        <div v-if="rightActiveStage === 'audit'" class="tab-content">
          <lc-audit-record :instance-id="activeId" />
        </div>
        <!-- /LC_BLOCK -->

        <!-- LC_BLOCK: right-tab-3 -->
        <div v-if="rightActiveStage === 'preview'" class="tab-content">
          <lc-form
            table-name="lc_nrfb"
            :id="activeId"
            mode="view"
          />
        </div>
        <!-- /LC_BLOCK -->
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue';

const leftTabs = [
  { label: '内容列表', value: 'list' },
  { label: '统计概览', value: 'stats' },
  { label: '快捷操作', value: 'actions' }
];
const rightTabs = [
  { label: '内容编辑', value: 'edit' },
  { label: '审核记录', value: 'audit' },
  { label: '预览', value: 'preview' }
];

const leftActiveStage = ref('list');
const rightActiveStage = ref('edit');
const activeId = ref(null);
const activeMode = ref('view');
const lcListRef = ref(null);
const lcFormRef = ref(null);
const lcSubListRef = ref(null);
const selectedRows = ref([]);

const switchLeftStage = (stage) => {
  leftActiveStage.value = stage;
};

const switchRightStage = (stage) => {
  rightActiveStage.value = stage;
};

const handleRowClick = (row) => {
  activeId.value = row.id;
  activeMode.value = 'view';
  rightActiveStage.value = 'edit';
};

const handleEdit = (row) => {
  activeId.value = row?.id ?? activeId.value
  activeMode.value = 'edit'
  rightActiveStage.value = 'edit'
}

const handleView = (row) => {
  activeId.value = row?.id ?? activeId.value
  activeMode.value = 'view'
  rightActiveStage.value = 'edit'
}

const handleAdd = () => {
  activeId.value = null;
  activeMode.value = 'add';
  rightActiveStage.value = 'edit';
};

const handleSelectionChange = (rows) => {
  selectedRows.value = rows;
};

const handleBatchAction = (type) => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请先在内容列表中选择需要操作的内容');
    return;
  }
  console.log(`批量操作：${type}`, selectedRows.value);
};

const handleFormSuccess = () => {
  lcListRef.value?.refresh?.();
  lcSubListRef.value?.refresh?.();
  activeMode.value = 'view';
};

const handleFormCancel = () => {
  activeMode.value = 'view';
};
</script>

<style scoped>
.content-publish-workbench {
  height: calc(100vh - 84px);
}

.workbench-layout {
  display: flex;
  height: 100%;
  gap: 16px;
}

.left-panel {
  width: 35%;
  display: flex;
  flex-direction: column;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.right-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.stage-tabs {
  display: flex;
  border-bottom: 1px solid #ebeef5;
  padding: 0 16px;
  flex-shrink: 0;
}

.stage-item {
  padding: 12px 20px;
  cursor: pointer;
  color: #606266;
  font-size: 14px;
  border-bottom: 2px solid transparent;
  transition: all 0.3s;
  white-space: nowrap;
}

.stage-item:hover {
  color: #409eff;
}

.stage-item.active {
  color: #409eff;
  border-bottom-color: #409eff;
  font-weight: 500;
}

.tab-content {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
}

.quick-actions {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.action-group {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
}

.action-tip {
  margin: 0;
  font-size: 12px;
  color: #909399;
  padding-left: 4px;
}

.sub-table-section {
  margin-top: 24px;
  border-top: 1px solid #ebeef5;
  padding-top: 16px;
}

.sub-table-title {
  margin: 0 0 12px 0;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
</style>