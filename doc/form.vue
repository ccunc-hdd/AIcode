<template>
  <div class="content-audit-workbench">
    <div class="workbench-container">
      <!-- 左侧面板 -->
      <aside class="left-panel">
        <!-- 业务流程阶段页签 -->
        <div class="stage-tabs">
          <div
            v-for="(tab, index) in stageTabs"
            :key="index"
            :class="['stage-tab', { active: activeStageTab === tab.key }]"
            @click="switchStageTab(tab.key)"
          >
            {{ tab.label }}
          </div>
        </div>

        <!-- 阶段内容区 -->
        <div class="stage-content">
          <!-- 待审核内容 -->
          <div v-if="activeStageTab === 'pending'" class="tab-pane">
            <!-- LC_BLOCK: left-tab-0 -->
            <lc-list
              ref="pendingListRef"
              table-name="lc_nrfb"
              form-path="/dynamic/lc_nrfb/nrfbxqy_2707_1"
              form-open-type="dialog"
              :show-tree="false"
              view-type="card"
              layout-mode="compact"
              :default-query-params="{ nrfb_shenhe_zhuangtai: '待审核' }"
            />
            <!-- /LC_BLOCK -->
          </div>

          <!-- 已审核内容 -->
          <div v-if="activeStageTab === 'reviewed'" class="tab-pane">
            <!-- LC_BLOCK: left-tab-1 -->
            <lc-list
              ref="reviewedListRef"
              table-name="lc_nrfb"
              form-path="/dynamic/lc_nrfb/nrfbxqy_2707_1"
              form-open-type="dialog"
              :show-tree="false"
              view-type="card"
              layout-mode="compact"
              :default-query-params="{ nrfb_shenhe_zhuangtai: ['已通过', '已驳回'] }"
            />
            <!-- /LC_BLOCK -->
          </div>

          <!-- 内容统计分析 -->
          <div v-if="activeStageTab === 'stats'" class="tab-pane">
            <!-- LC_BLOCK: left-tab-2 -->
            <lc-stats
              service-code="api_stats_nrfb_audit"
              layout="grid"
              title="审核统计指标"
              :cols="4"
              :labels-map="{
                pending_count: '待审核数量',
                avg_duration: '平均审核时长',
                pass_rate: '通过率',
                reject_rate: '驳回率'
              }"
            />
            <!-- /LC_BLOCK -->

            <!-- LC_BLOCK: left-tab-2 -->
            <lc-chart
              service-code="api_chart_nrfb_efficiency"
              chart-type="line"
              chart-title="审核效率趋势"
              :labels-map="{ date: '日期', count: '审核数量' }"
              height="280px"
            />
            <!-- /LC_BLOCK -->

            <!-- LC_BLOCK: left-tab-2 -->
            <lc-chart
              service-code="api_chart_nrfb_column_dist"
              chart-type="pie"
              chart-title="各栏目审核分布"
              :labels-map="{ column: '栏目', count: '数量' }"
              height="280px"
            />
            <!-- /LC_BLOCK -->
          </div>
        </div>

        <!-- 待办通知与消息提醒 -->
        <div class="notification-section">
          <div class="notification-tabs">
            <div
              :class="['notify-tab', { active: activeNotifyTab === 'todo' }]"
              @click="activeNotifyTab = 'todo'"
            >
              待办通知
            </div>
            <div
              :class="['notify-tab', { active: activeNotifyTab === 'message' }]"
              @click="activeNotifyTab = 'message'"
            >
              消息提醒
            </div>
          </div>
          <div class="notify-content">
            <div v-if="activeNotifyTab === 'todo'">
              <!-- LC_BLOCK: left-notification -->
              <lc-list
                table-name="lc_nrfb"
                form-path="/dynamic/lc_nrfb/nrfbxqy_2707_1"
                form-open-type="dialog"
                :show-tree="false"
                view-type="table"
                layout-mode="compact"
                :default-query-params="{ nrfb_shenhe_zhuangtai: '待审核' }"
              />
              <!-- /LC_BLOCK -->
            </div>
            <div v-if="activeNotifyTab === 'message'">
              <!-- LC_BLOCK: left-message -->
              <lc-list
                table-name="lc_nrfb"
                form-path="/dynamic/lc_nrfb/nrfbxqy_2707_1"
                form-open-type="dialog"
                :show-tree="false"
                view-type="table"
                layout-mode="compact"
                :default-query-params="{ nrfb_shenhe_zhuangtai: ['已通过', '已驳回'] }"
              />
              <!-- /LC_BLOCK -->
            </div>
          </div>
        </div>
      </aside>

      <!-- 右侧面板 -->
      <main class="right-panel">
        <!-- 待审核内容阶段 -->
        <div v-if="activeStageTab === 'pending'" class="right-stage">
          <div class="right-section">
            <h3 class="section-title">明细变更记录</h3>
            <!-- LC_BLOCK: right-detail-changes -->
            <lc-list
              table-name="lc_nrmx"
              form-path="/dynamic/lc_nrmx/nrmxxqy_4931_1"
              form-open-type="dialog"
              :show-tree="false"
              view-type="table"
              layout-mode="compact"
              parent-key="related_nrmx"
            />
            <!-- /LC_BLOCK -->
          </div>
        </div>

        <!-- 已审核内容阶段 -->
        <div v-if="activeStageTab === 'reviewed'" class="right-stage">
          <div class="right-section">
            <h3 class="section-title">访问量统计</h3>
            <!-- LC_BLOCK: right-access-stats -->
            <lc-list
              table-name="lc_nrfb"
              form-path="/dynamic/lc_nrfb/nrfbxqy_2707_1"
              form-open-type="dialog"
              :show-tree="false"
              view-type="table"
              layout-mode="compact"
            />
            <!-- /LC_BLOCK -->
          </div>
        </div>

        <!-- 统计分析阶段 -->
        <div v-if="activeStageTab === 'stats'" class="right-stage">
          <div class="right-section">
            <h3 class="section-title">详细图表</h3>
            <div class="chart-links">
              <el-button type="primary" link @click="openChartModal('audit-detail')">
                审核员工作量排名
              </el-button>
              <el-button type="primary" link @click="openChartModal('column-compare')">
                内容栏目通过率对比
              </el-button>
            </div>
          </div>
        </div>
      </main>
    </div>

    <!-- 模态：审核页面 -->
    <el-dialog
      v-model="auditModalVisible"
      title="内容审核"
      width="700px"
      :close-on-click-modal="false"
    >
      <!-- LC_BLOCK: modal-audit -->
      <lc-form
        v-if="auditModalVisible"
        :table-name="'lc_nrfb'"
        :id="auditRecordId"
        mode="edit"
        layout-mode="compact"
        @success="onAuditSuccess"
        @cancel="auditModalVisible = false"
      />
      <!-- /LC_BLOCK -->
    </el-dialog>

    <!-- 模态：明细查看 -->
    <el-dialog
      v-model="detailModalVisible"
      title="内容明细"
      width="800px"
      :close-on-click-modal="false"
    >
      <!-- LC_BLOCK: modal-detail-view -->
      <lc-list
        v-if="detailModalVisible"
        table-name="lc_nrmx"
        form-path="/dynamic/lc_nrmx/nrmxxqy_4931_1"
        form-open-type="dialog"
        :show-tree="false"
        view-type="table"
        layout-mode="compact"
        parent-key="related_nrmx"
      />
      <!-- /LC_BLOCK -->
    </el-dialog>

    <!-- 模态：统计图表 - 审核员工作量排名 -->
    <el-dialog
      v-model="chartAuditDetailVisible"
      title="审核员工作量排名"
      width="700px"
      :close-on-click-modal="false"
    >
      <!-- LC_BLOCK: modal-chart-audit-detail -->
      <lc-chart
        v-if="chartAuditDetailVisible"
        service-code="api_chart_nrfb_audit_detail"
        chart-type="line"
        chart-title="审核员工作量排名"
        :labels-map="{ auditor: '审核员', count: '审核数量' }"
        height="400px"
      />
      <!-- /LC_BLOCK -->
    </el-dialog>

    <!-- 模态：统计图表 - 内容栏目通过率对比 -->
    <el-dialog
      v-model="chartColumnCompareVisible"
      title="内容栏目通过率对比"
      width="700px"
      :close-on-click-modal="false"
    >
      <!-- LC_BLOCK: modal-chart-column-compare -->
      <lc-chart
        v-if="chartColumnCompareVisible"
        service-code="api_chart_nrfb_column_compare"
        chart-type="bar"
        chart-title="内容栏目通过率对比"
        :labels-map="{ column: '栏目', pass_rate: '通过率' }"
        height="400px"
      />
      <!-- /LC_BLOCK -->
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue';

const stageTabs = [
  { key: 'pending', label: '待审核内容' },
  { key: 'reviewed', label: '已审核内容' },
  { key: 'stats', label: '内容统计分析' }
];

const activeStageTab = ref('pending');
const activeNotifyTab = ref('todo');

const auditModalVisible = ref(false);
const auditRecordId = ref('');
const detailModalVisible = ref(false);
const chartAuditDetailVisible = ref(false);
const chartColumnCompareVisible = ref(false);

const switchStageTab = (key) => {
  activeStageTab.value = key;
};

const openAuditModal = (recordId) => {
  auditRecordId.value = recordId;
  auditModalVisible.value = true;
};

const onAuditSuccess = () => {
  auditModalVisible.value = false;
};

const openDetailModal = () => {
  detailModalVisible.value = true;
};

const openChartModal = (type) => {
  if (type === 'audit-detail') {
    chartAuditDetailVisible.value = true;
  } else if (type === 'column-compare') {
    chartColumnCompareVisible.value = true;
  }
};
</script>

<style scoped>
.content-audit-workbench {
  height: calc(100vh - 84px);
  overflow: hidden;
}

.workbench-container {
  display: flex;
  height: 100%;
  gap: 0;
}

.left-panel {
  width: 25%;
  min-width: 320px;
  border-right: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
  background: #fafafa;
  overflow: hidden;
}

.stage-tabs {
  display: flex;
  border-bottom: 1px solid #e4e7ed;
  background: #fff;
  flex-shrink: 0;
}

.stage-tab {
  flex: 1;
  text-align: center;
  padding: 12px 8px;
  cursor: pointer;
  font-size: 14px;
  color: #606266;
  border-bottom: 2px solid transparent;
  transition: all 0.3s;
  white-space: nowrap;
}

.stage-tab:hover {
  color: #409eff;
}

.stage-tab.active {
  color: #409eff;
  border-bottom-color: #409eff;
  font-weight: 600;
}

.stage-content {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
}

.tab-pane {
  height: 100%;
}

.notification-section {
  flex-shrink: 0;
  border-top: 1px solid #e4e7ed;
  background: #fff;
  max-height: 35%;
  display: flex;
  flex-direction: column;
}

.notification-tabs {
  display: flex;
  border-bottom: 1px solid #e4e7ed;
  flex-shrink: 0;
}

.notify-tab {
  flex: 1;
  text-align: center;
  padding: 10px 8px;
  cursor: pointer;
  font-size: 13px;
  color: #606266;
  border-bottom: 2px solid transparent;
  transition: all 0.3s;
}

.notify-tab:hover {
  color: #409eff;
}

.notify-tab.active {
  color: #409eff;
  border-bottom-color: #409eff;
  font-weight: 600;
}

.notify-content {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}

.right-panel {
  width: 75%;
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background: #fff;
}

.right-stage {
  height: 100%;
}

.right-section {
  margin-bottom: 24px;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 16px 0;
  padding-bottom: 8px;
  border-bottom: 1px solid #ebeef5;
}

.chart-links {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
}

:deep(.lc-stats) {
  margin-bottom: 20px;
}

:deep(.lc-chart) {
  margin-bottom: 20px;
}
</style>