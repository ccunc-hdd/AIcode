<template>
  <div class="app-container task-dashboard-wrapper">
    <!-- 顶部监控仪表盘 -->
    <div class="dashboard-metrics animate__animated animate__fadeInDown">
      <div class="metric-card active">
        <div class="metric-label">活跃渲染任务</div>
        <div class="metric-value">{{ activeTaskCount }}</div>
      </div>
      <div class="metric-card success">
        <div class="metric-label">今日已交付</div>
        <div class="metric-value">{{ completedTodayCount }}</div>
      </div>
      <div class="metric-card info">
        <div class="metric-label">算力队列排队</div>
        <div class="metric-value">{{ pendingTaskCount }}</div>
      </div>
      <div class="metric-card danger">
        <div class="metric-label">异常终止</div>
        <div class="metric-value">{{ errorTaskCount }}</div>
      </div>
    </div>

    <!-- 任务中心主体 -->
    <div class="task-main-panel glass-panel animate__animated animate__fadeIn">
      <div class="panel-header">
        <div class="title"><el-icon class="pulse-icon"><Monitor /></el-icon> 全量任务监控中心</div>
        <div class="filter-actions">
          <el-radio-group v-model="queryParams.status" size="small" @change="getTasks">
            <el-radio-button label="">全部</el-radio-button>
            <el-radio-button label="RUNNING">执行中</el-radio-button>
            <el-radio-button label="SUCCESS">已完成</el-radio-button>
          </el-radio-group>
          <el-button icon="Refresh" circle @click="getTasks" :loading="loading" class="refresh-trigger" />
        </div>
      </div>

      <el-table :data="taskList" class="industrial-table" v-loading="loading">
        <el-table-column label="任务流水号" prop="id" width="180"><template #default="scope"><span class="id-tag">#{{ scope.row.id }}</span></template></el-table-column>
        <el-table-column label="所属工程" min-width="150">
          <template #default="scope">
            <span>{{ scope.row.taskName || ('工程 #' + scope.row.bizId) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="作业进度" min-width="200">
          <template #default="scope">
            <el-progress :percentage="scope.row.progress || 0" :status="scope.row.status === 'FAILED' ? 'exception' : (scope.row.status === 'SUCCESS' ? 'success' : '')" />
          </template>
        </el-table-column>
        <el-table-column label="当前状态" width="120">
          <template #default="scope">
            <div class="status-cell">
              <span class="status-dot" :class="statusClass(scope.row.status)"></span>
              <span class="status-text">{{ statusText(scope.row.status) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" prop="createTime" width="160" />
        <el-table-column label="操作" width="150" align="right">
          <template #default="scope">
            <el-button link type="primary" icon="Refresh" @click="handleSync(scope.row)" v-if="scope.row.status === 'RUNNING'">同步</el-button>
            <el-button link type="primary" icon="View" @click="showDetail(scope.row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-drawer v-model="drawerOpen" title="任务追踪详情" size="500px">
      <div v-if="currentTask" class="drawer-content">
        <div class="detail-section">
          <div class="label">任务产出预览</div>
          <div class="preview-box">
            <video v-if="isAudioVideo(currentTask.outputResult)" :src="currentTask.outputResult" controls class="res-video" />
            <div v-else-if="currentTask.outputResult" class="res-text">{{ currentTask.outputResult }}</div>
            <el-empty v-else :description="currentTask.status === 'FAILED' ? '任务失败: ' + currentTask.errorMsg : '执行中...'" />
          </div>
        </div>
        <div class="detail-section mt30">
          <div class="label">运行日志</div>
          <div class="log-console">
            <div class="log-line">[INFO] 环境就绪</div>
            <div class="log-line" v-if="currentTask.status === 'SUCCESS'">[SUCCESS] 处理完成</div>
            <div class="log-line error" v-if="currentTask.status === 'FAILED'">[ERROR] {{ currentTask.errorMsg }}</div>
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Monitor, Refresh, View } from '@element-plus/icons-vue'
import request from '@/utils/request'

const loading = ref(false); const taskList = ref([]); const drawerOpen = ref(false); const currentTask = ref(null);
const queryParams = ref({ status: "" }); let timer = null

const activeTaskCount = computed(() => taskList.value.filter(t => t.status === 'RUNNING').length)
const errorTaskCount = computed(() => taskList.value.filter(t => t.status === 'FAILED').length)
const pendingTaskCount = computed(() => taskList.value.filter(t => t.status === 'PENDING').length)
const completedTodayCount = computed(() => {
  const today = new Date().toISOString().split('T')[0]
  return taskList.value.filter(t => t.status === 'SUCCESS' && t.createTime && t.createTime.startsWith(today)).length
})

function getTasks() {
  loading.value = true
  request.get('/ai/jobs', { params: queryParams.value }).then(res => { taskList.value = res.rows || []; loading.value = false; })
}

function handleSync(row) {
  request.get(`/ai/job/${row.id}/sync`).then(res => { ElMessage.success("状态已同步"); getTasks(); })
}

function showDetail(row) { currentTask.value = row; drawerOpen.value = true; }
function statusText(s) { return { 'PENDING': '排队中', 'RUNNING': '执行中', 'SUCCESS': '已完成', 'FAILED': '失败' }[s] || s }
function statusClass(s) { return { 'RUNNING': 'is-running', 'SUCCESS': 'is-done', 'FAILED': 'is-error' }[s] || 'is-wait' }
function isAudioVideo(url) {
  if (!url) return false
  return url.includes('.mp4') || url.includes('.mp3') || url.includes('aliyuncs.com')
}

onMounted(() => { getTasks(); timer = setInterval(getTasks, 5000) })
onUnmounted(() => { if (timer) clearInterval(timer) })
</script>

<style scoped>
.task-dashboard-wrapper { background: #f4f7f9; min-height: calc(100vh - 84px); padding: 24px; }
.dashboard-metrics { display: grid; grid-template-columns: repeat(4, 1fr); gap: 20px; margin-bottom: 24px; }
.metric-card { background: #fff; padding: 24px; border-radius: 16px; border-left: 4px solid #cbd5e1; }
.metric-card.active { border-left-color: #3b82f6; }
.metric-card.success { border-left-color: #10b981; }
.glass-panel { background: #fff; border-radius: 20px; padding: 24px; box-shadow: 0 4px 6px rgba(0,0,0,0.05); }
.panel-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.status-dot { width: 8px; height: 8px; border-radius: 50%; display: inline-block; margin-right: 8px; }
.status-dot.is-running { background: #3b82f6; animation: pulse 1.5s infinite; }
.status-dot.is-done { background: #10b981; }
.refresh-trigger {
  margin-left: 12px;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  border: 1px solid #e2e8f0;
  box-shadow: 0 2px 4px rgba(0,0,0,0.05);
}
.refresh-trigger:hover {
  transform: rotate(30deg) scale(1.1);
  background: #f8fafc;
  border-color: #3b82f6;
  color: #3b82f6;
  box-shadow: 0 4px 12px rgba(59, 130, 246, 0.15);
}
.refresh-trigger:active {
  transform: scale(0.95);
}
.refresh-trigger :deep(.el-icon) {
  font-size: 16px;
}
.log-console { background: #1e293b; color: #cbd5e1; padding: 16px; border-radius: 12px; font-family: monospace; font-size: 12px; }
.log-line.error { color: #f87171; }
.res-video { width: 100%; border-radius: 8px; }
.res-text { background: #f8fafc; padding: 12px; border-radius: 8px; font-family: monospace; white-space: pre-wrap; word-break: break-all; border: 1px solid #e2e8f0; font-size: 13px; }
@keyframes pulse { 0% { opacity: 1; } 50% { opacity: 0.5; } 100% { opacity: 1; } }
.mt30 { margin-top: 30px; }
</style>
