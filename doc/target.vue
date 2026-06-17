<template>
  <div class="platform-workbench">
    <div class="workbench-left">
      <!-- 左侧上方：业务流程工作阶段页签 -->
      <div class="left-top-section">
        <el-tabs v-model="activeStageTab" class="stage-tabs" @tab-change="handleStageChange">
          <el-tab-pane label="平台监控" name="monitor"></el-tab-pane>
          <el-tab-pane label="租户管理" name="tenant"></el-tab-pane>
          <el-tab-pane label="运维管理" name="ops"></el-tab-pane>
          <el-tab-pane label="统计分析" name="stats"></el-tab-pane>
        </el-tabs>
      </div>

      <!-- 左侧下方：待办通知和消息提醒页签 -->
      <div class="left-bottom-section">
        <el-tabs v-model="activeNoticeTab" class="notice-tabs">
          <el-tab-pane label="待办通知" name="todo">
            <div class="notice-list">
              <div class="notice-item">
                <el-icon><Bell /></el-icon>
                <span>待审批租户申请 (3)</span>
              </div>
              <div class="notice-item">
                <el-icon><Bell /></el-icon>
                <span>待处理运维任务 (5)</span>
              </div>
              <div class="notice-item">
                <el-icon><Bell /></el-icon>
                <span>待确认服务状态 (2)</span>
              </div>
            </div>
          </el-tab-pane>
          <el-tab-pane label="消息提醒" name="message">
            <div class="notice-list">
              <div class="notice-item">
                <el-icon><Warning /></el-icon>
                <span>服务异常通知：微服务B响应超时</span>
              </div>
              <div class="notice-item">
                <el-icon><Warning /></el-icon>
                <span>许可证到期提醒：30天后到期</span>
              </div>
              <div class="notice-item">
                <el-icon><Warning /></el-icon>
                <span>备份状态变更：备份完成</span>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>

    <div class="workbench-right">
      <!-- 右侧内容区：根据左侧上方选中的阶段动态切换 -->
      <!-- 平台监控阶段 -->
      <div v-if="activeStageTab === 'monitor'" class="tab-content">
        <!-- LC_BLOCK: right-tab1-main -->
        <lc-list
          ref="monitorMainRef"
          service-code="api_chart_service_health"
          view-type="card"
          :toolbar-buttons="[]"
          :row-buttons="[{ type: 'view', label: '查看详情' }]"
        />
        <!-- /LC_BLOCK -->

        <!-- LC_BLOCK: right-tab1-sub -->
        <lc-list
          ref="monitorSubRef"
          service-code="api_list_db_pool"
          view-type="table"
          :toolbar-buttons="[]"
          :row-buttons="[{ type: 'view', label: '查看' }]"
        />
        <!-- /LC_BLOCK -->
      </div>

      <!-- 租户管理阶段 -->
      <div v-if="activeStageTab === 'tenant'" class="tab-content">
        <!-- LC_BLOCK: right-tab2-main -->
        <lc-list
          ref="tenantMainRef"
          service-code="api_list_tenant"
          view-type="card"
          :toolbar-buttons="[]"
          :row-buttons="[
            { type: 'view', label: '查看' },
            { type: 'custom', label: '资源调整', action: 'handleResourceAdjust' },
            { type: 'custom', label: '续期', action: 'handleRenew' }
          ]"
        />
        <!-- /LC_BLOCK -->

        <!-- LC_BLOCK: right-tab2-sub -->
        <lc-list
          ref="tenantSubRef"
          service-code="api_list_tenant_quota"
          view-type="table"
          :toolbar-buttons="[]"
          :row-buttons="[{ type: 'view', label: '查看' }]"
        />
        <!-- /LC_BLOCK -->
      </div>

      <!-- 运维管理阶段 -->
      <div v-if="activeStageTab === 'ops'" class="tab-content">
        <!-- LC_BLOCK: right-tab3-main -->
        <lc-list
          ref="opsMainRef"
          service-code="api_list_ops_task"
          view-type="card"
          :toolbar-buttons="[]"
          :row-buttons="[
            { type: 'view', label: '查看' },
            { type: 'custom', label: '执行', action: 'handleExecute' },
            { type: 'custom', label: '取消', action: 'handleCancel' }
          ]"
        />
        <!-- /LC_BLOCK -->

        <!-- LC_BLOCK: right-tab3-sub -->
        <lc-list
          ref="opsSubRef"
          service-code="api_list_backup_record"
          view-type="table"
          :toolbar-buttons="[]"
          :row-buttons="[{ type: 'view', label: '查看' }]"
        />
        <!-- /LC_BLOCK -->
      </div>

      <!-- 统计分析阶段 -->
      <div v-if="activeStageTab === 'stats'" class="tab-content">
        <!-- LC_BLOCK: right-tab4 -->
        <lc-stats
          service-code="api_stats_platform_overview"
          layout="grid"
          theme="gradient"
          :cols="4"
          :labels-map="{
            totalTenants: '租户总数',
            serviceAvailability: '服务可用率',
            dailyRequests: '日均请求量',
            storageUsage: '存储使用量'
          }"
          title="平台核心指标"
        />
        <!-- /LC_BLOCK -->
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue';
import { Bell, Warning } from '@element-plus/icons-vue';

const activeStageTab = ref('monitor');
const activeNoticeTab = ref('todo');

const handleStageChange = (tabName) => {
  activeStageTab.value = tabName;
};
</script>

<style scoped>
.platform-workbench {
  display: flex;
  height: calc(100vh - 84px);
  overflow: hidden;
}

.workbench-left {
  width: 22%;
  display: flex;
  flex-direction: column;
  border-right: 1px solid #e4e7ed;
  background: #fff;
}

.left-top-section {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
}

.left-bottom-section {
  height: 40%;
  border-top: 1px solid #e4e7ed;
  padding: 12px;
  overflow-y: auto;
}

.stage-tabs :deep(.el-tabs__nav-wrap::after) {
  height: 1px;
}

.notice-tabs :deep(.el-tabs__nav-wrap::after) {
  height: 1px;
}

.notice-list {
  padding: 8px 0;
}

.notice-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  margin-bottom: 6px;
  border-radius: 6px;
  background: #f5f7fa;
  cursor: pointer;
  transition: background 0.2s;
  font-size: 13px;
  color: #303133;
}

.notice-item:hover {
  background: #e6f0ff;
}

.notice-item .el-icon {
  color: #409eff;
  font-size: 16px;
}

.workbench-right {
  width: 78%;
  padding: 16px;
  overflow-y: auto;
  background: #f0f2f5;
}

.tab-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
</style>