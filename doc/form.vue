<template>
  <div class="platform-admin-portal">
    <!-- 左侧栏 -->
    <div class="left-sidebar">
      <!-- NATIVE_BLOCK: left_top -->
      <div class="nav-section">
        <div class="section-title">平台管理</div>
        <div class="nav-buttons">
          <lc-button name="租户管理" type="primary" icon="el-icon-office-building" class="nav-btn" />
          <lc-button name="系统参数设置" type="default" icon="el-icon-setting" class="nav-btn" />
          <lc-button name="许可证管理" type="default" icon="el-icon-document" class="nav-btn" />
          <lc-button name="系统升级" type="default" icon="el-icon-upload" class="nav-btn" />
          <lc-button name="数据备份与恢复" type="default" icon="el-icon-folder-opened" class="nav-btn" />
        </div>
      </div>
      <!-- /NATIVE_BLOCK -->

      <!-- NATIVE_BLOCK: left_bottom -->
      <div class="service-status-section">
        <div class="section-title">平台服务状态</div>
        <div v-if="serviceStatusList && serviceStatusList.length" class="status-list">
          <div v-for="item in serviceStatusList" :key="item.serviceName" class="status-item">
            <div class="status-header">
              <span class="service-name">{{ item.serviceName }}</span>
              <el-tag :type="item.status === '正常' ? 'success' : 'danger'" size="small">
                {{ item.status }}
              </el-tag>
            </div>
            <div class="service-type">{{ item.type }}</div>
          </div>
        </div>
        <div v-else class="empty-status">暂无服务状态数据</div>
      </div>
      <!-- /NATIVE_BLOCK -->
    </div>

    <!-- 右侧内容区 -->
    <div class="right-content">
      <!-- LC_BLOCK: right_top -->
      <div class="stats-section">
        <lc-stats
          service-code="api_stats_platform_overview"
          layout="grid"
          title="平台概览"
          :cols="4"
          :labels-map="{
            tenantCount: '租户总数',
            systemVersion: '系统版本',
            lastBackupTime: '上次备份时间',
            availableStorage: '可用存储空间'
          }"
          theme="glass"
        />
      </div>
      <!-- /LC_BLOCK -->

      <!-- 中部区域：公告列表 + 子系统状态卡片 -->
      <el-row :gutter="20" class="middle-row">
        <!-- LC_BLOCK: right_middle_left -->
        <el-col :span="12">
          <el-card class="notice-card" shadow="hover">
            <template #header>
              <span class="card-header-title">平台公告</span>
            </template>
            <lc-list
              ref="noticeListRef"
              table-name="lc_nrfb"
              form-path=""
              form-open-type="dialog"
              :show-tree="false"
              view-type="table"
              layout-mode="compact"
            />
          </el-card>
        </el-col>
        <!-- /LC_BLOCK -->

        <!-- NATIVE_BLOCK: right_middle_right -->
        <el-col :span="12">
          <el-card class="subsystem-card" shadow="hover">
            <template #header>
              <span class="card-header-title">子系统运行状态</span>
            </template>
            <div v-if="subsystemList && subsystemList.length" class="subsystem-list">
              <div v-for="sub in subsystemList" :key="sub.subsystemName" class="subsystem-item">
                <div class="subsystem-info">
                  <span class="subsystem-name">{{ sub.subsystemName }}</span>
                  <el-tag :type="sub.status === '正常' ? 'success' : 'danger'" size="small">
                    {{ sub.status }}
                  </el-tag>
                </div>
                <div class="subsystem-response">响应时间：{{ sub.responseTime }}</div>
              </div>
            </div>
            <div v-else class="empty-status">暂无子系统数据</div>
          </el-card>
        </el-col>
        <!-- /NATIVE_BLOCK -->
      </el-row>

      <!-- LC_BLOCK: right_bottom -->
      <div class="chart-section">
        <lc-chart
          service-code="api_chart_resource_trend"
          chart-type="line"
          chart-title="系统资源使用趋势（近7天）"
          height="400px"
          :labels-map="{
            cpu: 'CPU',
            memory: '内存',
            network: '网络流量'
          }"
        />
      </div>
      <!-- /LC_BLOCK -->

      <!-- LC_BLOCK: right_bottom_below -->
      <div class="task-list-section">
        <el-card shadow="hover">
          <template #header>
            <span class="card-header-title">待处理平台任务</span>
          </template>
          <lc-list
            ref="taskListRef"
            table-name="lc_gzrw"
            form-path=""
            form-open-type="dialog"
            :show-tree="false"
            view-type="table"
            layout-mode="compact"
          />
        </el-card>
      </div>
      <!-- /LC_BLOCK -->
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { getLcData } from '@/api/lc/dataService';

// 左侧服务状态数据
const serviceStatusList = ref([]);
onMounted(async () => {
  try {
    const res = await getLcData('api_native_service_status');
    if (res.code === 200 && res.data) {
      serviceStatusList.value = Array.isArray(res.data) ? res.data : [res.data];
    }
  } catch (e) {
    console.error('获取服务状态失败', e);
  }
});

// 右侧子系统状态数据
const subsystemList = ref([]);
onMounted(async () => {
  try {
    const res = await getLcData('api_native_subsystem_status');
    if (res.code === 200 && res.data) {
      subsystemList.value = Array.isArray(res.data) ? res.data : [res.data];
    }
  } catch (e) {
    console.error('获取子系统状态失败', e);
  }
});

// lc-list refs
const noticeListRef = ref(null);
const taskListRef = ref(null);
</script>

<style scoped>
.platform-admin-portal {
  display: flex;
  height: calc(100vh - 84px);
  background-color: #f5f7fa;
}

/* 左侧栏 */
.left-sidebar {
  width: 22%;
  height: 100%;
  background: #ffffff;
  border-right: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
  overflow-y: auto;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  padding: 16px 20px 12px;
  border-bottom: 1px solid #ebeef5;
}

.nav-section {
  flex-shrink: 0;
}

.nav-buttons {
  padding: 12px 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.nav-btn {
  width: 100%;
  justify-content: flex-start;
}

.service-status-section {
  flex: 1;
  overflow-y: auto;
  margin-top: 8px;
}

.status-list {
  padding: 8px 16px;
}

.status-item {
  padding: 10px 0;
  border-bottom: 1px solid #f2f2f2;
}

.status-item:last-child {
  border-bottom: none;
}

.status-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.service-name {
  font-size: 14px;
  color: #303133;
  font-weight: 500;
}

.service-type {
  font-size: 12px;
  color: #909399;
}

.empty-status {
  padding: 20px;
  text-align: center;
  color: #c0c4cc;
  font-size: 14px;
}

/* 右侧内容区 */
.right-content {
  width: 78%;
  height: 100%;
  overflow-y: auto;
  padding: 20px;
  box-sizing: border-box;
}

.stats-section {
  margin-bottom: 20px;
}

.middle-row {
  margin-bottom: 20px;
}

.notice-card,
.subsystem-card {
  height: 100%;
}

.card-header-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.subsystem-list {
  max-height: 400px;
  overflow-y: auto;
}

.subsystem-item {
  padding: 12px 0;
  border-bottom: 1px solid #f2f2f2;
}

.subsystem-item:last-child {
  border-bottom: none;
}

.subsystem-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.subsystem-name {
  font-size: 14px;
  color: #303133;
  font-weight: 500;
}

.subsystem-response {
  font-size: 12px;
  color: #909399;
}

.chart-section {
  margin-bottom: 20px;
}

.task-list-section {
  margin-bottom: 20px;
}

/* 深度选择器调整 lc-list 在卡片内的样式 */
:deep(.notice-card .el-card__body),
:deep(.subsystem-card .el-card__body),
:deep(.task-list-section .el-card__body) {
  padding: 0;
}

:deep(.notice-card .lc-list-container),
:deep(.task-list-section .lc-list-container) {
  border: none;
  box-shadow: none;
}
</style>