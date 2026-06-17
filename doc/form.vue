<template>
  <div class="platform-workbench">
    <div class="workbench-left">
      <div class="left-top">
        <el-tabs v-model="activeWorkStage" class="work-stage-tabs">
          <el-tab-pane label="平台监控" name="platform-monitor"></el-tab-pane>
          <el-tab-pane label="租户管理" name="tenant-manage"></el-tab-pane>
          <el-tab-pane label="运维管理" name="ops-manage"></el-tab-pane>
          <el-tab-pane label="统计分析" name="statistics-analysis"></el-tab-pane>
        </el-tabs>
      </div>
      <div class="left-bottom">
        <el-tabs v-model="activeNoticeTab" class="notice-tabs">
          <el-tab-pane label="待办通知" name="todo-notice">
            <div class="notice-list">
              <div class="notice-item">
                <el-icon><Bell /></el-icon>
                <span>待审批租户申请</span>
              </div>
              <div class="notice-item">
                <el-icon><Bell /></el-icon>
                <span>待处理运维任务</span>
              </div>
              <div class="notice-item">
                <el-icon><Bell /></el-icon>
                <span>待确认服务状态</span>
              </div>
            </div>
          </el-tab-pane>
          <el-tab-pane label="消息提醒" name="message-remind">
            <div class="notice-list">
              <div class="notice-item">
                <el-icon><Warning /></el-icon>
                <span>服务异常通知</span>
              </div>
              <div class="notice-item">
                <el-icon><Warning /></el-icon>
                <span>许可证到期提醒</span>
              </div>
              <div class="notice-item">
                <el-icon><Warning /></el-icon>
                <span>备份状态变更</span>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>
    <div class="workbench-right">
      <div v-if="activeWorkStage === 'platform-monitor'" class="tab-pane">
        <!-- LC_BLOCK: right-tab-1 -->
        <lc-stats
          service-code="api_stats_platform_health"
          layout="grid"
          theme="gradient"
          title="平台健康状态"
          :cols="4"
          :labels-map="{
            serviceName: '服务名称',
            status: '状态',
            responseTime: '响应时间',
            runDuration: '运行时长'
          }"
        />
        <!-- /LC_BLOCK -->
        <!-- LC_BLOCK: right-tab-1 -->
        <lc-list
          service-code="api_list_db_pool_status"
          view-type="table"
          :toolbar-buttons="[]"
          :row-buttons="[{ type: 'view', label: '查看' }]"
        />
        <!-- /LC_BLOCK -->
      </div>
      <div v-if="activeWorkStage === 'tenant-manage'" class="tab-pane">
        <!-- LC_BLOCK: right-tab-2 -->
        <lc-list
          service-code="api_list_tenant"
          view-type="card"
          :toolbar-buttons="[]"
          :row-buttons="[{ type: 'view', label: '查看' }, { type: 'edit', label: '资源调整' }, { type: 'custom', label: '续期', action: 'handleRenew' }]"
        />
        <!-- /LC_BLOCK -->
        <!-- LC_BLOCK: right-tab-2 -->
        <lc-list
          service-code="api_list_tenant_quota"
          view-type="table"
          :toolbar-buttons="[]"
          :row-buttons="[{ type: 'view', label: '查看' }]"
        />
        <!-- /LC_BLOCK -->
      </div>
      <div v-if="activeWorkStage === 'ops-manage'" class="tab-pane">
        <!-- LC_BLOCK: right-tab-3 -->
        <lc-list
          service-code="api_list_ops_task"
          view-type="card"
          :toolbar-buttons="[]"
          :row-buttons="[{ type: 'view', label: '查看' }, { type: 'custom', label: '执行', action: 'handleExecute' }, { type: 'custom', label: '取消', action: 'handleCancel' }]"
        />
        <!-- /LC_BLOCK -->
        <!-- LC_BLOCK: right-tab-3 -->
        <lc-list
          service-code="api_list_backup_record"
          view-type="table"
          :toolbar-buttons="[]"
          :row-buttons="[{ type: 'view', label: '查看' }]"
        />
        <!-- /LC_BLOCK -->
      </div>
      <div v-if="activeWorkStage === 'statistics-analysis'" class="tab-pane">
        <!-- LC_BLOCK: right-tab-4 -->
        <lc-stats
          service-code="api_stats_analysis"
          layout="grid"
          theme="gradient"
          title="统计分析"
          :cols="4"
          :labels-map="{
            totalTenants: '租户总数',
            serviceAvailability: '服务可用率',
            dailyRequests: '日均请求量',
            storageUsage: '存储使用量'
          }"
        />
        <!-- /LC_BLOCK -->
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue';
import { Bell, Warning } from '@element-plus/icons-vue';

const activeWorkStage = ref('platform-monitor');
const activeNoticeTab = ref('todo-notice');
</script>

<style scoped>
.platform-workbench {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

.workbench-left {
  width: 22%;
  height: 100%;
  display: flex;
  flex-direction: column;
  border-right: 1px solid #e4e7ed;
  background: #f5f7fa;
}

.left-top {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
}

.left-bottom {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
  border-top: 1px solid #e4e7ed;
}

.workbench-right {
  width: 78%;
  height: 100%;
  overflow-y: auto;
  padding: 16px;
  background: #ffffff;
}

.tab-pane {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.notice-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px;
  border-radius: 4px;
  background: #ffffff;
  cursor: pointer;
  transition: background 0.2s;
}

.notice-item:hover {
  background: #ecf5ff;
}

:deep(.el-tabs__header) {
  margin-bottom: 0;
}

:deep(.el-tabs__nav-wrap::after) {
  height: 1px;
}
</style>