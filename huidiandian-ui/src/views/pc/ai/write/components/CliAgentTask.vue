<template>
  <div class="cli-agent-bar">
    <el-dropdown trigger="click" :disabled="running" @command="handleCommand">
      <el-button type="primary" plain icon="Cpu" :loading="running">
        CLI Agent
        <el-icon class="el-icon--right"><ArrowDown /></el-icon>
      </el-button>
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item command="STATIC_TO_DYNAMIC">CLI 静态转动态</el-dropdown-item>
          <el-dropdown-item command="ONE_CLICK_WRITE">CLI 一键编写</el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>
    <el-button v-if="running" type="danger" plain icon="CircleCloseFilled" @click="handleStopSubscribe">
      断开日志
    </el-button>

    <el-dialog
      :title="dialogTitle"
      v-model="dialogOpen"
      width="700px"
      append-to-body
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      :show-close="!running"
    >
      <div v-if="!started" class="cli-start-box">
        <el-alert
          type="info"
          show-icon
          :closable="false"
          style="margin-bottom: 16px;"
          :title="confirmAlert"
        />
        <div class="cli-meta">
          <div><span class="cli-meta-label">页面编码</span>{{ page?.pageCode || '-' }}</div>
          <div><span class="cli-meta-label">目标文件</span>{{ vuePathPreview }}</div>
          <div><span class="cli-meta-label">任务类型</span>{{ taskTypeLabel }}</div>
        </div>
        <el-alert
          type="warning"
          show-icon
          :closable="false"
          style="margin-top: 16px;"
          title="任务在服务器工作容器中执行，直接改仓库挂载目录中的 Vue/SQL；请确认目标文件路径正确"
        />
      </div>

      <div v-else class="cli-progress-container">
        <el-alert
          type="warning"
          show-icon
          :closable="false"
          style="margin-bottom: 12px;"
          title="请勿关闭进度窗；「断开日志」仅关闭本页订阅，后台任务仍会继续"
        />
        <el-progress
          :percentage="percentage"
          :status="progressStatus"
          :stroke-width="18"
          striped
          striped-flow
        />
        <div class="cli-status-text">{{ statusText }}</div>
        <div v-if="currentTaskId" class="cli-task-id">taskId: {{ currentTaskId }}</div>
        <div ref="logsBoxRef" class="cli-logs-box">
          <div
            v-for="(log, idx) in logs"
            :key="idx"
            class="cli-log-line"
            :style="{ color: logColor(log.type) }"
          >
            [{{ log.time }}] {{ log.text }}
          </div>
        </div>
      </div>

      <template #footer>
        <div class="dialog-footer">
          <el-button
            v-if="!started"
            type="primary"
            icon="VideoPlay"
            @click="handleStartExecute"
          >
            开始执行
          </el-button>
          <el-button v-if="running" type="warning" plain @click="handleStopSubscribe">
            断开日志
          </el-button>
          <el-button :disabled="running" type="primary" @click="dialogOpen = false">确 定</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { ArrowDown } from '@element-plus/icons-vue'
import { savePageSource } from '@/api/lowCode/dynamicPage'
import {
  submitAgentTask,
  getAgentTaskStatus,
  subscribeAgentTaskLogs
} from '@/api/ai/agentTask'

/**
 * CLI Agent 任务组件（服务器 Claude Code 容器）
 *
 * 流程：确认 → 保存页面 → POST /ai/agentTask/submit → GET SSE 日志 → done/status 兜底
 *
 * @props page 父级页面表单（须含 id/pageCode/terminalType/modelTableName|pageCategory）
 * @emits success 任务 SUCCESS 后触发，父级可刷新源码/数据服务
 */
const props = defineProps({
  page: {
    type: Object,
    required: true
  }
})
const emit = defineEmits(['success'])

const TASK_LABELS = {
  STATIC_TO_DYNAMIC: 'CLI 静态转动态',
  ONE_CLICK_WRITE: 'CLI 一键编写'
}

const running = ref(false)
const dialogOpen = ref(false)
const started = ref(false)
const pendingTaskType = ref('STATIC_TO_DYNAMIC')
const percentage = ref(0)
const progressStatus = ref('')
const statusText = ref('')
const logs = ref([])
const logsBoxRef = ref(null)
const currentTaskId = ref('')

let abortController = null
let userStopped = false

const dialogTitle = computed(() => {
  const label = TASK_LABELS[pendingTaskType.value] || 'CLI Agent'
  return started.value ? `${label}（执行进度）` : label
})

const confirmAlert = computed(() => {
  if (pendingTaskType.value === 'ONE_CLICK_WRITE') {
    return '即将通过 Claude Code CLI 在服务器上执行【一键编写】，确认后点击「开始执行」'
  }
  return '即将通过 Claude Code CLI 在服务器上执行【静态转动态】，确认后点击「开始执行」'
})

const taskTypeLabel = computed(() => TASK_LABELS[pendingTaskType.value] || pendingTaskType.value)

const vuePathPreview = computed(() => buildVuePath(props.page) || '-')

function logColor(type) {
  if (type === 'error') return '#f56c6c'
  if (type === 'warning') return '#e6a23c'
  if (type === 'success') return '#67c23a'
  return '#abb2bf'
}

function addLog(text, type = 'info') {
  logs.value.push({ time: new Date().toLocaleTimeString(), text, type })
  nextTick(() => {
    const el = logsBoxRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

/** 与导出 Vue 一致的仓库相对路径（相对 base-ry 根） */
function buildVuePath(page) {
  if (!page?.pageCode) return ''
  const moduleName = page.modelTableName || page.pageCategory || 'default'
  const isMobile = page.terminalType === 'mobile'
  const base = isMobile
    ? 'huidiandian-ui/src/views/mobile/dynamic'
    : 'huidiandian-ui/src/views/pc/dynamic'
  return `${base}/${moduleName}/${page.pageCode}.vue`
}

function resolveAppKey() {
  const appId = sessionStorage.getItem('App-Id')
  if (!appId || appId === '_MAIN_' || appId === 'master') {
    return 'main'
  }
  return appId
}

function handleCommand(command) {
  const page = props.page
  if (!page || !page.id) {
    ElMessage.warning('请先保存页面后再执行 CLI Agent')
    return
  }
  if (!page.pageCode) {
    ElMessage.warning('页面编码为空，无法提交任务')
    return
  }
  if (running.value) {
    ElMessage.warning('CLI Agent 任务进行中，请先等待或断开日志')
    return
  }
  pendingTaskType.value = command
  started.value = false
  currentTaskId.value = ''
  logs.value = []
  percentage.value = 0
  progressStatus.value = ''
  statusText.value = ''
  dialogOpen.value = true
}

async function handleStartExecute() {
  const page = props.page
  if (running.value) return

  const vuePath = buildVuePath(page)
  if (!vuePath) {
    ElMessage.warning('无法推导目标 Vue 路径')
    return
  }

  try {
    await savePageSource(page)
  } catch (e) {
    ElMessage.error('保存页面失败，无法启动 CLI Agent')
    return
  }

  started.value = true
  running.value = true
  userStopped = false
  abortController = new AbortController()
  percentage.value = 8
  progressStatus.value = ''
  statusText.value = '正在提交 CLI Agent 任务...'
  logs.value = []
  currentTaskId.value = ''

  addLog(`目标文件: ${vuePath}`, 'info')
  addLog(`任务类型: ${pendingTaskType.value}`, 'info')

  try {
    const res = await submitAgentTask({
      appKey: resolveAppKey(),
      pageCode: page.pageCode,
      vuePath,
      taskType: pendingTaskType.value
    })
    const taskId = res?.data?.taskId
    if (!taskId) {
      throw new Error(res?.msg || '未返回 taskId')
    }
    currentTaskId.value = taskId
    addLog(`任务已提交: ${taskId}`, 'success')
    statusText.value = '任务已提交，正在订阅实时日志...'
    percentage.value = 15

    await subscribeAgentTaskLogs(
      taskId,
      {
        onLog: (line) => {
          const text = line || ''
          let type = 'info'
          if (text.startsWith('[错误]') || text.includes('失败')) type = 'error'
          else if (text.startsWith('[工具]')) type = 'warning'
          else if (text.startsWith('[AI]')) type = 'info'
          addLog(text, type)
          if (percentage.value < 90) {
            percentage.value = Math.min(90, percentage.value + 1)
          }
          statusText.value = 'CLI Agent 执行中...'
        },
        onDone: async (finalStatus) => {
          if (userStopped) return
          let status = finalStatus
          if (!status) {
            addLog('日志流结束，正在查询任务状态...', 'warning')
            status = await pollFinalStatus(taskId)
          }
          applyFinalStatus(status)
        },
        onError: (err) => {
          if (userStopped || err?.name === 'AbortError') return
          addLog(`日志订阅异常: ${err.message || err}`, 'error')
        }
      },
      abortController.signal
    )
  } catch (err) {
    if (err?.name === 'AbortError') {
      if (userStopped) {
        addLog('已断开日志订阅（后台任务可能仍在执行）', 'warning')
        statusText.value = '已断开日志'
        progressStatus.value = 'warning'
      }
    } else {
      addLog(`CLI Agent 异常: ${err.message || err}`, 'error')
      progressStatus.value = 'exception'
      statusText.value = '任务失败'
      ElMessage.error(err.message || 'CLI Agent 启动失败')
    }
  } finally {
    running.value = false
    abortController = null
  }
}

async function pollFinalStatus(taskId) {
  try {
    const res = await getAgentTaskStatus(taskId)
    const status = res?.data?.status
    if (status) {
      addLog(`状态查询结果: ${status}`, 'info')
      return String(status)
    }
  } catch (e) {
    addLog(`状态查询失败: ${e.message || e}`, 'warning')
  }
  return 'UNKNOWN'
}

function applyFinalStatus(status) {
  const normalized = String(status || 'UNKNOWN').toUpperCase()
  if (normalized === 'SUCCESS') {
    percentage.value = 100
    progressStatus.value = 'success'
    statusText.value = '任务完成'
    addLog('CLI Agent 任务成功（文件已写入服务器挂载目录）', 'success')
    ElMessage.success('CLI Agent 任务完成')
    emit('success')
    return
  }
  if (normalized === 'FAILED' || normalized === 'TIMEOUT') {
    progressStatus.value = 'exception'
    statusText.value = normalized === 'TIMEOUT' ? '任务超时' : '任务失败'
    addLog(`任务结束: ${normalized}`, 'error')
    return
  }
  if (normalized === 'RUNNING' || normalized === 'PENDING') {
    progressStatus.value = 'warning'
    statusText.value = `任务仍在进行（${normalized}），可稍后刷新或重新打开日志`
    addLog(`任务尚未结束: ${normalized}`, 'warning')
    return
  }
  progressStatus.value = 'warning'
  statusText.value = `任务结束（${normalized}）`
  addLog(`任务结束: ${normalized}`, 'warning')
}

/** 仅断开本页 SSE；后端任务与页面锁由服务端自行收尾 */
function handleStopSubscribe() {
  if (!running.value) return
  userStopped = true
  abortController?.abort()
  addLog('用户断开日志订阅', 'warning')
}
</script>

<style scoped>
.cli-agent-bar {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}

.cli-start-box {
  padding: 4px 0;
}

.cli-meta {
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 14px;
  color: #606266;
  padding: 4px 0;
}

.cli-meta-label {
  display: inline-block;
  width: 72px;
  color: #909399;
}

.cli-status-text {
  margin-top: 15px;
  font-weight: bold;
  color: #303133;
  font-size: 15px;
}

.cli-task-id {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
  font-family: 'Consolas', 'Courier New', monospace;
}

.cli-logs-box {
  margin-top: 15px;
  background-color: #1e1e1e;
  color: #f5f7fa;
  padding: 15px;
  border-radius: 6px;
  height: 320px;
  overflow-y: auto;
  font-family: 'Consolas', 'Courier New', monospace;
  font-size: 12px;
  line-height: 1.6;
  border: 1px solid #333;
}

.cli-log-line {
  margin-bottom: 4px;
  white-space: pre-wrap;
  word-break: break-word;
}
</style>
