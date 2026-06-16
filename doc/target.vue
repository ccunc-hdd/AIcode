<template>
<div class="audit-workbench">
    <!-- 左侧面板 -->
    <div class="left-panel">
      <!-- 业务流程阶段页签 -->
      <div class="stage-tabs">
        <div class="tab-container">
          <div class="tab-item" :class="{ active: activeStage === 'pending' }" @click="switchStage('pending')">
            <span>待审核内容</span>
          </div>
          <div class="tab-item" :class="{ active: activeStage === 'audited' }" @click="switchStage('audited')">
            <span>已审核内容</span>
          </div>
          <div class="tab-item" :class="{ active: activeStage === 'statistics' }" @click="switchStage('statistics')">
            <span>内容统计分析</span>
          </div>
        </div>
      </div>

      <!-- 待办通知 -->
      <div class="notification-section">
        <lc-stats
          service-code="api_pending_notification"
          title="待办通知"
          layout="simple"
          theme="glass"
          icon="el-icon-bell"
          unit="条"
        />
      </div>

      <!-- 消息提醒 -->
      <div class="message-section">
        <lc-list form-path="/dynamic/tableName/form"
          ref="msgListRef"
          table-name="lc_nrfb"
          :show-search="false"
          :show-toolbar="false"
          :show-pagination="false"
          :show-advanced="false"
          :toolbar-buttons="[]"
          :row-buttons="[]"
        />
      </div>
    </div>

    <!-- 右侧面板 -->
    <div class="right-panel">
      <!-- 待审核内容阶段 -->
      <div v-if="activeStage === 'pending'" class="stage-content">
        <div class="card-list-section">
          <!-- LC_DYNAMIC_START: table_lc_nrfb_pending -->
          <lc-list form-path="/dynamic/tableName/form"
            ref="pendingListRef"
            table-name="lc_nrfb"
            form-open-type="custom"
            :toolbar-buttons="['add']"
            :row-buttons="['edit', 'view']"
            :show-advanced="false"
            @row-click="handleRowClick"
            @view="handleView"
            @edit="handleEdit"
            @add="handleAdd"
            @selection-change="handleSelectionChange"
          />
          <!-- LC_DYNAMIC_END -->
        </div>
        <div class="detail-changes-section">
          <lc-list form-path="/dynamic/tableName/form"
            ref="detailChangesListRef"
            table-name="lc_nrmx"
            :show-search="false"
            :show-toolbar="false"
            :show-pagination="false"
            :show-advanced="false"
            :toolbar-buttons="[]"
            :row-buttons="[]"
          />
        </div>
      </div>

      <!-- 已审核内容阶段 -->
      <div v-if="activeStage === 'audited'" class="stage-content">
        <div class="tab-container">
          <div class="tab-item" :class="{ active: auditedSubTab === 'passed' }" @click="auditedSubTab = 'passed'">
            <span>已通过</span>
          </div>
          <div class="tab-item" :class="{ active: auditedSubTab === 'rejected' }" @click="auditedSubTab = 'rejected'">
            <span>已驳回</span>
          </div>
        </div>
        <div class="card-list-section">
          <!-- LC_DYNAMIC_START: table_lc_nrfb_audited -->
          <lc-list form-path="/dynamic/tableName/form"
            ref="auditedListRef"
            table-name="lc_nrfb"
            form-open-type="custom"
            :toolbar-buttons="['add']"
            :row-buttons="['edit', 'view']"
            :show-advanced="false"
            @row-click="handleRowClick"
            @view="handleView"
            @edit="handleEdit"
            @add="handleAdd"
            @selection-change="handleSelectionChange"
          />
          <!-- LC_DYNAMIC_END -->
        </div>
        <div class="visit-stats-section">
          <lc-list form-path="/dynamic/tableName/form"
            ref="visitStatsListRef"
            table-name="lc_nrfb"
            :show-search="false"
            :show-toolbar="false"
            :show-pagination="false"
            :show-advanced="false"
            :toolbar-buttons="[]"
            :row-buttons="[]"
          />
        </div>
      </div>

      <!-- 统计分析阶段 -->
      <div v-if="activeStage === 'statistics'" class="stage-content">
        <div class="stats-cards">
          <lc-stats
            service-code="api_audit_statistics"
            title="审核指标"
            theme="glass"
            :cols="4"
            unit="个"
            :labels-map="{ pendingCount: '待审核数量', avgDuration: '平均审核时长', passRate: '通过率', rejectRate: '驳回率' }"
          />
        </div>
        <div class="chart-links">
          <lc-chart
            service-code="api_audit_efficiency_trend"
            chart-type="line"
            chart-title="审核效率趋势"
            height="350px"
          />
          <lc-chart
            service-code="api_column_audit_distribution"
            chart-type="pie"
            chart-title="各栏目审核分布"
            height="350px"
          />
          <lc-chart
            service-code="api_auditor_workload_ranking"
            chart-type="bar"
            chart-title="审核员工作量排名"
            height="350px"
          />
          <lc-chart
            service-code="api_column_pass_rate_comparison"
            chart-type="bar"
            chart-title="内容栏目通过率对比"
            height="350px"
          />
        </div>
      </div>
    </div>

    <!-- 审核模态 -->
    <el-dialog
      v-model="auditDialogVisible"
      title="审核内容"
      width="800px"
    >
      <!-- LC_DYNAMIC_START: form_lc_nrfb_audit -->
      <lc-form
        ref="auditFormRef"
        table-name="lc_nrfb"
        :id="currentAuditId"
        :mode="'edit'"
        @success="handleAuditFormSuccess"
        @cancel="auditDialogVisible = false"
      />
      <!-- LC_DYNAMIC_END -->
      <lc-list form-path="/dynamic/tableName/form"
        ref="auditDetailListRef"
        table-name="lc_nrmx"
        :default-query-params="{ nrfb_id: currentAuditId }"
        :show-search="false"
        :show-toolbar="false"
        :show-pagination="false"
        :show-advanced="false"
        :toolbar-buttons="[]"
        :row-buttons="[]"
      />
    </el-dialog>

    <!-- 明细查看模态 -->
    <el-dialog
      v-model="detailDialogVisible"
      title="明细查看"
      width="800px"
    >
      <lc-list form-path="/dynamic/tableName/form"
        ref="detailViewListRef"
        table-name="lc_nrmx"
        :default-query-params="{ id: currentDetailId }"
        :show-search="false"
        :show-toolbar="false"
        :show-pagination="false"
        :show-advanced="false"
        :toolbar-buttons="[]"
        :row-buttons="[]"
      />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue';
import request from '@/utils/request';

/* __LC_CUSTOM_START__ */
const handleSelectionChange = (selection) => {
  selectedRows.value = selection || [];
};

const handleRowClick = (row) => {
  activeId.value = row.id;
  activeMode.value = 'view';
};

const handleView = (row) => {
  activeId.value = row.id;
  activeMode.value = 'view';
};

const handleEdit = (row) => {
  activeId.value = row.id;
  activeMode.value = 'edit';
};

const handleAdd = () => {
  activeId.value = null;
  activeMode.value = 'add';
};


/* __LC_CUSTOM_START__ */
/* __LC_CUSTOM_END__ */

// 本页面所有图表与统计均使用高阶组件 <lc-stats> 和 <lc-chart>，它们已内置 serviceCode 属性并自动 fetch 和渲染
// 根据规则，禁止为这些组件编写任何重复的 ref、fetch、initChart、watch、resize/dispose 等冗余脚本
// 因此 CUSTOM 块内无需任何图表/统计数据服务相关代码
/* __LC_CUSTOM_END__ */
</script>

<style scoped>
.audit-workbench {
  display: flex;
  height: 100%;
}
.left-panel {
  width: 25%;
  border-right: 1px solid #e4e7ed;
  padding: 16px;
  overflow-y: auto;
}
.right-panel {
  width: 75%;
  padding: 16px;
  overflow-y: auto;
}
.stage-content {
  height: 100%;
}
.card-list-section {
  margin-bottom: 16px;
}
.detail-changes-section,
.visit-stats-section {
  margin-top: 16px;
}
.stats-cards {
  margin-bottom: 16px;
}
.chart-links {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}
.notification-section,
.message-section {
  margin-top: 24px;
}
</style>

<style scoped>
.iframe-container {
  max-height: 70vh;
  overflow-y: auto;
}
</style>