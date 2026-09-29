<template>
  <div class="cli-agent-bar">
    <el-dropdown trigger="click" :disabled="running" @command="handleCommand">
      <el-button type="primary" plain icon="Cpu" :loading="running">
        CLI Agent
        <el-icon class="el-icon--right"><ArrowDown /></el-icon>
      </el-button>
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item v-for="(skill, code) in SKILLS" :key="code" :command="code">
            {{ skill.label }}
          </el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>
    <el-button v-if="!running && recoverable" type="warning" plain icon="Refresh" @click="handleRecover">
      恢复上次任务
    </el-button>
    <el-button v-if="!running && recoverable" type="danger" plain icon="Delete" @click="handleAbandonStaleTask">
      放弃卡住任务
    </el-button>
    <el-button v-if="running" type="danger" plain icon="CircleCloseFilled" @click="handleStopSubscribe">
      断开日志
    </el-button>

    <el-dialog
      :title="dialogTitle"
      v-model="dialogOpen"
      width="900px"
      append-to-body
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      :show-close="!running"
    >
      <div v-if="!started" class="cli-start-box">
        <div class="cli-meta">
          <div class="cli-meta-item">
            <span class="cli-meta-label">页面编码</span>
            <span class="cli-meta-value">{{ page?.pageCode || '-' }}</span>
          </div>
          <div class="cli-meta-item">
            <span class="cli-meta-label">需求来源</span>
            <span class="cli-meta-value">{{ requirementSourceText }}</span>
          </div>
        </div>

        <div
          v-if="showUsageHelp"
          class="cli-usage-help-banner"
          role="button"
          tabindex="0"
          @click="openUsageHelp"
          @keyup.enter="openUsageHelp"
        >
          <el-icon class="cli-usage-help-banner__icon"><QuestionFilled /></el-icon>
          <div class="cli-usage-help-banner__text">
            <strong>使用帮助：AI页面功能开发</strong>
            <span>任务失败、页面链接、业务规则、条件判断、工作流、消息发送、子模块列表与相关字段中间表等说明</span>
          </div>
          <el-button type="warning" round @click.stop="openUsageHelp">查看帮助</el-button>
        </div>

        <div v-if="requiresOptimizeInput" class="cli-optimize-box">
          <div class="cli-section">
            <div class="cli-section-head">
              <span class="cli-section-title">优化范围</span>
              <span class="cli-section-desc">按改动大小选择，影响耗时与执行深度</span>
            </div>
            <el-radio-group v-model="optimizeMode" class="cli-optimize-mode">
              <div
                class="cli-mode-option"
                :class="{ 'is-active': optimizeMode === 'light' }"
                @click="optimizeMode = 'light'"
              >
                <el-radio value="light">
                  <span class="cli-mode-main">
                    <span class="cli-mode-name">轻量优化</span>
                    <el-tag size="small" type="success" effect="plain">推荐 · 更快</el-tag>
                  </span>
                  <span class="cli-mode-sub">改样式 / 修前端 bug · 不查库、不写数据服务</span>
                </el-radio>
              </div>
              <div
                class="cli-mode-option"
                :class="{ 'is-active': optimizeMode === 'full' }"
                @click="optimizeMode = 'full'"
              >
                <el-radio value="full">
                  <span class="cli-mode-main">
                    <span class="cli-mode-name">完整优化</span>
                    <el-tag size="small" type="warning" effect="plain">耗时更长</el-tag>
                  </span>
                  <span class="cli-mode-sub">改功能 / 数据服务 / 接口 · 会注入元数据并校验</span>
                </el-radio>
              </div>
            </el-radio-group>
          </div>

          <div class="cli-section">
            <div class="cli-section-head">
              <span class="cli-section-title">本次优化需求</span>
              <span class="cli-section-desc">说清楚要改什么即可，尽量具体</span>
            </div>
            <div class="cli-route-pick">
              <span class="cli-route-pick-label">路由选择</span>
              <el-tree-select
                v-model="selectedRouteKey"
                class="cli-route-pick-select"
                :data="routeTree"
                filterable
                clearable
                check-strictly
                :loading="routeOptionsLoading"
                :props="{ label: 'label', children: 'children', disabled: 'disabled', value: 'value' }"
                node-key="value"
                placeholder="按分类选择页面路由，写入下方需求"
                :render-after-expand="false"
                @change="handleRouteSelect"
              />
            </div>
            <el-input
              v-model="optimizeRequirement"
              type="textarea"
              :rows="5"
              maxlength="2000"
              show-word-limit
              resize="none"
              class="cli-optimize-input"
              :placeholder="optimizeMode === 'light'
                ? '例如：标题加粗、卡片间距调大、修复按钮错位、去掉多余边框'
                : '例如：列表增加状态筛选、查询区域改成两列、金额列增加千分位格式化'"
            />
            <el-alert
              class="cli-optimize-alert"
              :type="optimizeMode === 'light' ? 'success' : 'warning'"
              show-icon
              :closable="false"
              :title="optimizeMode === 'light'
                ? '轻量模式只改当前页面 Vue，适合样式和前端小修。'
                : '完整模式会注入表字段元数据，允许按需改数据服务和接口。'"
            />
          </div>
        </div>
      </div>

      <div v-else class="cli-progress-container">
       
        <el-progress
          class="cli-progress-bar"
          :percentage="percentage"
          :status="progressStatus"
          :stroke-width="12"
          striped
          striped-flow
        />
        <div class="cli-status-text">{{ statusText }}</div>
        <div class="cli-task-id">
          taskId: {{ currentTaskId || '-' }} ｜ sessionId: {{ currentSessionId || '-' }}
        </div>

        <div v-if="currentQuestion" class="cli-question-box">
          <div class="cli-question-header">
            <el-icon color="#e6a23c"><QuestionFilled /></el-icon>
            <span>AI 需要您确认：{{ currentQuestion.question }}</span>
          </div>
          <el-radio-group
            v-if="currentQuestion.type === 'select' || currentQuestion.type === 'confirm'"
            v-model="userAnswer"
          >
            <el-radio v-for="opt in questionOptions" :key="opt" :value="opt">{{ opt }}</el-radio>
          </el-radio-group>
          <el-checkbox-group v-else-if="currentQuestion.type === 'multi_select'" v-model="userMultiAnswer">
            <el-checkbox v-for="opt in questionOptions" :key="opt" :value="opt">{{ opt }}</el-checkbox>
          </el-checkbox-group>
          <el-input
            v-else
            v-model="userAnswer"
            size="small"
            placeholder="请输入答复内容"
            @keyup.enter="submitAnswer"
          />
          <div class="cli-question-footer">
            <el-button type="primary" size="small" :disabled="!answerValid" :loading="answerSubmitting" @click="submitAnswer">
              提交答复并继续
            </el-button>
          </div>
        </div>

        <div ref="logsBoxRef" class="cli-logs-box">
          <div v-for="(log, idx) in logs" :key="idx" class="cli-log-line" :class="`cli-log-${log.type}`">
            [{{ log.time }}] {{ log.text }}
          </div>
        </div>

        <div class="cli-followup-box">
          <el-input
            v-model="followupInput"
            size="small"
            :disabled="!followupEnabled"
            :placeholder="followupPlaceholder"
            @keyup.enter="sendFollowup"
          >
            <template #append>
              <el-button :disabled="!followupEnabled" type="primary" @click="sendFollowup">继续修改</el-button>
            </template>
          </el-input>
          <el-button
            v-if="showUsageHelp"
            class="cli-usage-help-btn"
            type="warning"
            :icon="QuestionFilled"
            @click="openUsageHelp"
          >
            使用帮助
          </el-button>
        </div>
      </div>

      <el-dialog
        v-model="helpDialogOpen"
        title="使用帮助：AI页面功能开发"
        width="720px"
        append-to-body
        @open="loadUsageHelp"
      >
        <div v-loading="helpLoading" class="cli-help-body markdown-body" v-html="usageHelpHtml" />
        <template #footer>
          <el-button type="primary" @click="helpDialogOpen = false">知道了</el-button>
        </template>
      </el-dialog>

      <template #footer>
        <div class="dialog-footer">
          <el-button
            v-if="showUsageHelp && !started"
            class="cli-usage-help-btn cli-usage-help-btn--footer"
            type="warning"
            plain
            :icon="QuestionFilled"
            @click="openUsageHelp"
          >
            使用帮助
          </el-button>
          <el-button v-if="!started" type="primary" icon="VideoPlay" @click="handleStartExecute">
            {{ requiresOptimizeInput ? '开始优化' : '开始执行' }}
          </el-button>
          <el-button v-if="running" type="danger" plain :loading="cancelling" @click="handleCancelTask">取消任务</el-button>
          <el-button v-if="running" type="warning" plain @click="handleStopSubscribe">断开日志</el-button>
          <el-button v-if="previewAvailable" type="success" icon="View" :loading="previewing" @click="handlePreview">预 览</el-button>
          <el-button :disabled="running" type="primary" @click="dialogOpen = false">关 闭</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, nextTick, onBeforeUnmount, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown, QuestionFilled, View } from '@element-plus/icons-vue'
import { marked } from 'marked'
import { savePageSource, publishPageVersion, listPageSource } from '@/api/lowCode/dynamicPage'
import { buildDynamicPageRoutePath } from '@/utils/dynamicPageRoute'
import { getPrompt } from '@/api/ai/prompt'
import request from '@/utils/request'
import {
  submitAgentTask,
  followupAgentTask,
  replyAgentQuestion,
  getAgentTaskStatus,
  cancelAgentTask,
  subscribeAgentTaskEvents
} from '@/api/ai/agentTask'

/**
 * CLI Agent 多轮任务面板（服务器 Claude Code 一次性容器）
 *
 * 提示词由本组件按部署方案第六章固定模板组装（G1/G0/G5 门禁、缓存清理、单页边界、
 * 组件边界、STAGE 协议、续轮先读库），后端只做校验、留痕与调度。
 *
 * 流程：选择技能后直接执行 → 保存页面 → submit → SSE(log/progress/question/heartbeat/done)
 *      → question 交互答复 → done 终态 → 复用 sessionId 追问微调（一键编写除外，每次均新任务）。
 *
 * @props page 父级页面表单（须含 id/pageCode/terminalType/pageDescription/requirementUnderstanding）
 * @emits success 任务 SUCCESS 后触发，父级可刷新源码/数据服务
 */
const props = defineProps({
  page: {
    type: Object,
    required: true
  },
  /** 静态转动态前拉取库中 vue_source（父级 ensureVueSourceLoaded） */
  ensureVueSource: {
    type: Function,
    default: null
  }
})
const emit = defineEmits(['success'])

const SKILLS = {
  'lowcode-static-to-dynamic': {
    label: 'CLI 静态转动态',
    task: '静态转动态',
    skillPath: '.agent/skills/lowcode-static-to-dynamic/SKILL.md',
    supportsComponentCodes: true
  },
  'vue-one-click-write-online': {
    label: 'CLI 一键编写',
    task: '一键编写',
    skillPath: '.agent/skills/vue-one-click-write-online/SKILL.md',
    supportsComponentCodes: false
  },
  'vue-page-optimize-online': {
    label: 'CLI 优化页面',
    task: '优化页面',
    skillPath: '.agent/skills/vue-page-optimize-online/SKILL.md',
    supportsComponentCodes: false,
    requiresOptimizeInput: true
  }
}


/** 需求说明进入提示词的长度上限，避免整体超出后端 20000 字符限制 */
const MAX_REQUIREMENT_LENGTH = 8000
const SNAPSHOT_BEGIN = '===字段白名单快照开始==='
const SNAPSHOT_END = '===字段白名单快照结束==='
const MAX_PROMPT_LENGTH = 20000
const MAX_LOG_LINES = 3000
const COMPONENT_CODE_PATTERN = /^[A-Za-z][A-Za-z0-9_-]{0,127}$/
const ACTIVE_STATUS = ['PENDING', 'RUNNING', 'WAITING_USER_INPUT']
/** 使用帮助正文见 doc/agent_write_usage_help.md，库表 ai_prompt.id */
const USAGE_HELP_PROMPT_ID = '351886214099505153'

const running = ref(false)
const dialogOpen = ref(false)
const helpDialogOpen = ref(false)
const helpLoading = ref(false)
const usageHelpHtml = ref('')
const usageHelpLoaded = ref(false)
const started = ref(false)
const pendingSkill = ref('lowcode-static-to-dynamic')
const componentCodesInput = ref('')
const percentage = ref(0)
const currentStage = ref(1)
const progressStatus = ref('')
const statusText = ref('')
const logs = ref([])
const logsBoxRef = ref(null)
const currentTaskId = ref('')
const currentSessionId = ref('')
const currentQuestion = ref(null)
const userAnswer = ref('')
const userMultiAnswer = ref([])
const answerSubmitting = ref(false)
const cancelling = ref(false)
const optimizeRequirement = ref('')
const optimizeMode = ref('light')
const routeTree = ref([])
const routePageMap = ref({})
const routeOptionsLoading = ref(false)
const selectedRouteKey = ref('')
const followupInput = ref('')
const recoverable = ref(null)
const previewing = ref(false)

let abortController = null
let userStopped = false
let questionTimer = null

const appKey = computed(() => resolveAppKey())
const supportsComponentCodes = computed(
  () => SKILLS[pendingSkill.value]?.supportsComponentCodes === true
)
const requiresOptimizeInput = computed(
  () => SKILLS[pendingSkill.value]?.requiresOptimizeInput === true
)
const showUsageHelp = computed(() => (
  pendingSkill.value === 'lowcode-static-to-dynamic'
  || pendingSkill.value === 'vue-one-click-write-online'
  || pendingSkill.value === 'vue-page-optimize-online'
))

const dialogTitle = computed(() => {
  const label = SKILLS[pendingSkill.value]?.label || 'CLI Agent'
  return started.value ? `${label}` : label
})

/** 优先「需求理解拆分」，为空则回退「需求分析」 */
const requirementText = computed(() => {
  const understanding = String(props.page?.requirementUnderstanding || '').trim()
  if (understanding) {
    return understanding
  }
  return String(props.page?.pageDescription || '').trim()
})

const requirementSourceKind = computed(() => {
  if (String(props.page?.requirementUnderstanding || '').trim()) {
    return 'understanding'
  }
  if (String(props.page?.pageDescription || '').trim()) {
    return 'analysis'
  }
  return 'none'
})

const requirementSourceText = computed(() => {
  if (requirementSourceKind.value === 'understanding') {
    return `需求理解拆分（${requirementText.value.length} 字）`
  }
  if (requirementSourceKind.value === 'analysis') {
    return `需求分析（${requirementText.value.length} 字，需求理解拆分为空已回退）`
  }
  return '未填写需求说明，将以数据库中当前页面源码为准'
})

const questionOptions = computed(() => {
  const options = currentQuestion.value?.options
  return Array.isArray(options) ? options.map((opt) => String(opt)) : []
})

const answerValid = computed(() => {
  if (!currentQuestion.value) return false
  if (currentQuestion.value.type === 'multi_select') return userMultiAnswer.value.length > 0
  return !!String(userAnswer.value || '').trim()
})

const followupEnabled = computed(() => !running.value && !!currentSessionId.value)

const followupPlaceholder = computed(() => {
  if (running.value) return 'AI 执行中，任务结束后可继续追问微调'
  if (!currentSessionId.value) return '首轮任务成功建立会话后才能追问'
  return '输入追问或微调指令（如：把手机号字段设为必填）'
})

const previewAvailable = computed(() => !running.value && started.value && progressStatus.value === 'success')

const stepFinishStatus = computed(() => (progressStatus.value === 'exception' ? 'error' : 'success'))

function resolveAppKey() {
  const appId = sessionStorage.getItem('App-Id')
  if (!appId || appId === '_MAIN_' || appId === 'master') {
    return 'main'
  }
  return appId
}

/** 页面是否已有可用 Vue 源码（有 template 即视为已存在，不区分第几轮） */
function hasPageVueCode(page) {
  const src = String(page?.vueSource || '').trim()
  return src.length > 0 && src.includes('<template')
}

/** 静态转动态：须先加载并确认库中已有 vue_source */
async function ensureStaticToDynamicReady() {
  if (props.ensureVueSource) {
    await props.ensureVueSource()
  }
  if (!hasPageVueCode(props.page)) {
    ElMessage.warning('静态转动态需要库中已有静态页面源码，请先在代码编辑器编写并保存（勿与「CLI 一键编写」混淆）')
    return false
  }
  return true
}

/**
 * 已有源码时弹出确认；空白页直接放行。
 * @returns {Promise<boolean>} 是否继续执行
 */
async function confirmIfPageHasCode(skillCode) {
  if (!hasPageVueCode(props.page)) {
    return true
  }
  const isFullRewrite = skillCode === 'vue-one-click-write-online'
  const message = isFullRewrite
    ? '当前页面已有源码，继续执行将按需求全量重写并覆盖落库。是否继续？'
    : '当前页面已有源码，继续执行将由 AI 在现有代码基础上修改并落库。是否继续？'
  try {
    await ElMessageBox.confirm(
      message,
      '提示',
      {
        type: 'warning',
        confirmButtonText: '继续执行',
        cancelButtonText: '取消',
        distinguishCancelAndClose: true
      }
    )
    return true
  } catch {
    return false
  }
}

/** 按是否已有源码注入提示（不区分第几轮） */
function buildExistingCodeHint(skillCode, page) {
  if (skillCode === 'vue-one-click-write-online') {
    return '【全量重写】每次一键编写均按需求从零编写 Vue 并覆盖 vue_path；禁止读取或参考库中/工作区旧 vue_source。'
  }
  if (hasPageVueCode(page)) {
    let tip = '【已有源码】当前页面已有 vue_source，请基于现有实现做最小必要修改，禁止整页推倒重写。'
    if (skillCode === 'lowcode-static-to-dynamic') {
      tip += '保留 template 骨架，将硬编码/Mock 改为数据服务动态获取；平台落库，禁止自行执行 INSERT/UPDATE sys_lc_data_service。'
    } else if (skillCode === 'vue-page-optimize-online') {
      tip += '按【本次优化需求】增量修改，保持已有数据服务与页面结构稳定。'
    }
    return tip
  }
  if (skillCode === 'lowcode-static-to-dynamic') {
    return '【前置缺失】静态转动态须库中已有静态页 vue_source（含 Mock/硬编码）；请先在代码编辑器保存静态页后再执行。'
      + '与「CLI 一键编写」无关：一键编写为全量重写，不能替代本任务。'
  }
  return '【空白页面】当前页面源码为空，可按需求直接生成并落盘。'
}

/** 恢复记录按页面隔离，只存 id 类信息，不缓存日志 */
function recoverKey() {
  return `lc-agent-task:${props.page?.pageCode || ''}`
}

function saveRecoverRecord() {
  if (!props.page?.pageCode || !currentTaskId.value) return
  sessionStorage.setItem(recoverKey(), JSON.stringify({
    taskId: currentTaskId.value,
    sessionId: currentSessionId.value,
    skillCode: pendingSkill.value,
    optimizeMode: optimizeMode.value
  }))
}

function clearRecoverRecord() {
  if (props.page?.pageCode) {
    sessionStorage.removeItem(recoverKey())
  }
  recoverable.value = null
}

function parseBlockingTaskId(message) {
  const matched = String(message || '').match(/blockingTaskId=([0-9a-f-]{36})/i)
  return matched ? matched[1] : ''
}

function loadRecoverRecord() {
  const raw = sessionStorage.getItem(recoverKey())
  if (!raw) {
    return null
  }
  try {
    return JSON.parse(raw)
  } catch (e) {
    return null
  }
}

/** SSE 断线或页面锁冲突时，若后台任务仍活跃则引导「恢复上次任务」而非误报失败 */
async function activateRecoverIfTaskStillRunning(taskId, reason) {
  let record = loadRecoverRecord()
  const resolvedTaskId = taskId || record?.taskId || ''
  if (!resolvedTaskId) {
    return false
  }
  const { status } = await pollFinalStatus(resolvedTaskId)
  const normalized = String(status || 'UNKNOWN').toUpperCase()
  if (!isUnresolved(normalized)) {
    if (normalized === 'SUCCESS' || normalized === 'FAILED'
      || normalized === 'CANCELLED' || normalized === 'TIMEOUT') {
      clearRecoverRecord()
    }
    return false
  }
  record = {
    ...(record || {}),
    taskId: resolvedTaskId,
    sessionId: record?.sessionId || currentSessionId.value || '',
    skillCode: record?.skillCode || pendingSkill.value,
    optimizeMode: record?.optimizeMode || optimizeMode.value
  }
  recoverable.value = record
  currentTaskId.value = resolvedTaskId
  currentSessionId.value = record.sessionId || currentSessionId.value
  pendingSkill.value = record.skillCode || pendingSkill.value
  if (record.optimizeMode === 'full' || record.optimizeMode === 'light') {
    optimizeMode.value = record.optimizeMode
  }
  started.value = true
  progressStatus.value = 'warning'
  statusText.value = reason || '任务仍在后台执行，请点击「恢复上次任务」'
  addLog(statusText.value, 'warning')
  ElMessage.warning(statusText.value)
  return true
}

async function ensureNoActiveTaskBeforeSubmit() {
  const record = loadRecoverRecord()
  if (!record?.taskId) {
    return true
  }
  let statusRes = await getAgentTaskStatus(record.taskId)
  let normalized = String(statusRes?.data?.status || 'UNKNOWN').toUpperCase()
  if (!isUnresolved(normalized)) {
    if (normalized !== 'SUCCESS' || record.skillCode === 'vue-one-click-write-online') {
      clearRecoverRecord()
    }
    return true
  }
  if (isTruthyFlag(statusRes?.data?.cancelRequested)) {
    await tryAbandonStaleTask(record.taskId, false)
    statusRes = await getAgentTaskStatus(record.taskId)
    normalized = String(statusRes?.data?.status || 'UNKNOWN').toUpperCase()
    if (!isUnresolved(normalized)) {
      clearRecoverRecord()
      return true
    }
  }
  await activateRecoverIfTaskStillRunning(
    record.taskId,
    '检测到未完成的 CLI 任务，请先点击「恢复上次任务」重连日志，或点「放弃卡住任务」后再提交'
  )
  running.value = false
  return false
}

function isTruthyFlag(value) {
  return value === true || value === 'true' || value === '1'
}

/** 取消并收口 Redis 中无执行实例的孤儿任务（如后端重启后） */
async function tryAbandonStaleTask(taskId, showToast = true) {
  const resolvedTaskId = taskId || loadRecoverRecord()?.taskId || recoverable.value?.taskId
  if (!resolvedTaskId) {
    return false
  }
  try {
    await cancelAgentTask(resolvedTaskId)
  } catch (e) {
    // 任务可能已被服务端收口
  }
  const { status } = await pollFinalStatus(resolvedTaskId)
  const normalized = String(status || 'UNKNOWN').toUpperCase()
  if (!isUnresolved(normalized)) {
    clearRecoverRecord()
    recoverable.value = null
    currentTaskId.value = ''
    running.value = false
    if (showToast) {
      ElMessage.success('已放弃卡住的任务，可以重新提交')
    }
    return true
  }
  if (showToast) {
    ElMessage.warning('任务仍无法释放，请稍候再试')
  }
  return false
}

async function handleAbandonStaleTask() {
  await tryAbandonStaleTask(null, true)
}

function addLog(text, type = 'info') {
  logs.value.push({ time: new Date().toLocaleTimeString(), text: String(text ?? ''), type })
  if (logs.value.length > MAX_LOG_LINES) {
    logs.value.splice(0, logs.value.length - MAX_LOG_LINES)
  }
  nextTick(() => {
    const el = logsBoxRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

function classifyLog(text) {
  if (text.startsWith('[错误]')) return 'error'
  if (text.startsWith('[工具]')) return 'tool'
  if (text.startsWith('[AI]')) return 'ai'
  if (text.startsWith('[用户') || text.startsWith('[系统]')) return 'user'
  return 'info'
}
 

function advancePercent(percent) {
  const next = Number(percent)
  if (Number.isFinite(next) && next > percentage.value) {
    percentage.value = Math.min(100, next)
  }
}

function parseComponentCodes() {
  if (!supportsComponentCodes.value) {
    return { codes: [], invalid: [] }
  }
  const codes = componentCodesInput.value
    .split(/[,，\s]+/)
    .map((code) => code.trim())
    .filter((code) => code.length > 0)
  const invalid = codes.filter((code) => !COMPONENT_CODE_PATTERN.test(code))
  return { codes, invalid }
}

function stripSnapshot(text) {
  if (!text) {
    return ''
  }
  const begin = text.indexOf(SNAPSHOT_BEGIN)
  if (begin < 0) {
    return text
  }
  return text.slice(0, begin).trimEnd()
}

/**
 * 按方案第六章模板组装提示词：门禁声明缺一项，Agent 就会卡在 skill 的 [STOP] 上空转。
 * 数据库名、需求说明等业务值只使用平台真实提供的数据，缺失时如实声明，不构造占位值。
 */
function buildPrompt(skillCode, componentCodes) {
  if (skillCode === 'vue-page-optimize-online' && optimizeMode.value === 'light') {
    return buildLightOptimizePrompt()
  }
  const page = props.page || {}
  const skill = SKILLS[skillCode] || {}
  const requirement = requirementText.value
  const humanRequirement = stripSnapshot(requirement)
  const truncated = humanRequirement.length > MAX_REQUIREMENT_LENGTH
  const platformPersist = skillCode === 'vue-one-click-write-online'
    || skillCode === 'vue-page-optimize-online'
    || skillCode === 'lowcode-static-to-dynamic'
  const lines = [
    `请对项目执行【${skill.task || skillCode}】任务。`,
    `目标页面编码：${page.pageCode || ''}`,
    `参考 skill：${skill.skillPath || `.agent/skills/${skillCode}/SKILL.md`}`,
    '',
    '【执行模式】本次为无人值守一次性执行；如需用户确认，只能通过 /opt/tools/ask_user.py 提问，禁止空等。',
    `【G1 已通过】按提示词切换到目标子系统 app_key=${appKey.value}，其数据库由平台按子系统路由并已确认；`
      + '禁止再检测/列出 sys_app 后等待用户文字确认。',
    requirement
      ? (requirementSourceKind.value === 'understanding'
        ? '【G0 需求来源】页面需求说明见下方「需求理解拆分」段落，以此为准；禁止读取 pageList.md。'
        : '【G0 需求来源】页面需求说明见下方「需求分析」段落（需求理解拆分为空已回退），以此为准；禁止读取 pageList.md。')
      : '【G0 需求来源】平台未提供页面需求说明，以数据库中该页面当前 sys_lc_page_source.vue_source '
        + '的静态结构为需求来源；禁止读取 pageList.md。',
    '【G5 降级】容器内无浏览器，改用 curl 带 X-App-Id 验证数据服务接口返回正确即视为通过。',
    '【快速模式】禁止生成 lowCodeComponents 思路文档；禁止新建页样式优化重写；禁止在 SQL 中写 vue_source UPDATE（只落盘 .vue，由平台后处理）。',
    '【零查库】编写阶段（G2/G3/落盘 .vue）禁止一切 mysql 探查（含 SHOW DATABASES、枚举表、核对白名单、读取 custom_sql）；'
      + '直接按 `.agent/metadata-injected.md` 白名单写 Vue 与 dataServiceSql。'
      + '仅当 ① G4 custom_sql 干跑报 Unknown column/语法错，或 ② 平台回灌校验失败时，才允许针对失败项补查字段，禁止探路查库。',
    '【元数据】`.agent/metadata-injected.md` 为字段/路由/环境/数据服务权威来源（与 task-prompt 一并 Read）；'
      + '细则已按章节拆到 skill 的 reference/ 目录，先看 SKILL-reference.md 索引再只 Read 需要的那一个分节文件，禁止通读。',
    platformPersist
      ? (skillCode === 'lowcode-static-to-dynamic'
        ? '【G4 平台落库】有自定义数据服务时生成幂等的 dataServiceSql/' + (page.pageCode || '') + '.sql（仅 INSERT/DELETE 数据服务，禁止 vue_source UPDATE）；'
          + '必须覆盖写回 metadata vue_path（由 vue_source 种子生成，非仓库既有文件）；平台收尾从 vue_path 回写 vue_source 并执行 SQL。'
          + '禁止只改提示词不落盘 vue_path。'
        : '【G4 平台落库】有自定义数据服务时生成幂等的 dataServiceSql/' + (page.pageCode || '') + '.sql（仅 INSERT/DELETE 数据服务，禁止 vue_source UPDATE）；'
          + '必须落盘 Vue 到 huidiandian-ui/src/views/pc/dynamic/；无需自行连库，平台收尾时从 .vue 回写 vue_source 并执行 SQL。'
          + '禁止只改提示词不落盘 Vue。')
      : '【G4 Agent 落库】按 skill 要求自行完成 SQL 落库；平台仅负责收尾清理缓存。',
    '【缓存清理】容器内无 redis-cli，落库后无需自行清缓存，由平台在任务收尾时统一清理。',
    `【数据服务归属】所有 sys_lc_data_service 记录的 page_id 必须为 ${page.id || ''}，禁止占位符。`,
    `【单页边界】本轮只能处理页面 ${page.pageCode || ''}，禁止读取 pageList.md 后批量修改其他页面。`,
    componentCodes.length
      ? `【组件边界】只允许新增或修改平台预声明的组件编码：${componentCodes.join(', ')}；不得临时生成范围外编码。`
      : '【组件边界】本轮未预声明任何组件编码，禁止新增自定义组件；确有必要时先用 ask_user.py 征求确认。',
    skillCode === 'vue-one-click-write-online'
      ? '【续轮一致性】任务工作区每轮重建；一键编写为全量重写，禁止读取 sys_lc_page_source.vue_source；数据服务以提示词 data_services 为准。'
      : '【续轮一致性】任务工作区每轮重建；每轮开始平台从库 vue_source 重新种子 vue_path，'
        + '并据关联数据服务重读当前状态，数据库内容优先于会话中记忆的旧代码。',
    '【远程编译 import 约束】vue_source 发布经 lowcode-build-service 联邦编译；只允许 import vue/vue-router/echarts/element-plus/@element-plus/icons-vue 与 @/utils/request；'
      + '禁止 @/api/*、@/store/*（会被注释导致 xxx is not defined）；获取当前用户用 request({ url: "/getInfo", method: "get" })，'
      + '禁止 import { getInfo } from "@/api/login"；模型权限用 request({ url: "/lowCode/modelRole/currentUserInfo/" + modelId, method: "get" })。'
      + 'Script 禁止用单/双引号跨行写多行文案（会触发 Unterminated string constant）；ElMessageBox.alert 等多行提示须用反引号 ` 模板字符串或 \\n。'
      + '落盘前自检：vue_source 中不得出现 from \'@/api/ 或 from \'@/store/。',
    '【自动编写】元数据白名单/快照中带 [自动编写(prompt-id=…,column-id=…)] 标记的 editor / input-relate 字段，编写编辑表单时须在对应控件前放置全局组件 <AutoWrite>（main.js 已注册，禁止 import @/components/*）：'
      + 'editor 用 mode="editor"；input-relate 用 mode="relate" 并加 table-name（主表物理名）、column-name。'
      + 'prompt-id、column-id 必须写成静态字符串属性（雪花ID超出 JS 安全整数范围，禁止数字字面量/数字绑定）；:module-id="modelId"、:data-id="currentId"（route.query.id 或 form.id，新增态为空时按钮自动隐藏）。'
      + '模板见 skill reference/09-form-components.md。',
    skillCode === 'vue-page-optimize-online'
      ? '【优化任务】基于当前页面现状做增量优化；禁止抛弃现有实现后整页重写。'
      : skillCode === 'lowcode-static-to-dynamic'
        ? '【静态转动态任务】输入仅为库 vue_source（仓库无本页 .vue）；平台已种子写入 metadata vue_path，须 Read vue_path 后增量改 Mock→动态；禁止整页重写、禁止 find 仓库找页；平台落库，禁止自行执行 INSERT/UPDATE sys_lc_data_service。'
        : skillCode === 'vue-one-click-write-online'
          ? '【编写任务】全量重写：按需求从零完成 Vue 与必要的数据服务，直接落盘 vue_path。'
          : '【编写任务】按需求完成页面 Vue 与必要的数据服务。',
    buildExistingCodeHint(skillCode, page),
    '【失败自愈】若平台回灌校验/落库错误，按错误最小修改 Vue 与 dataServiceSql 后结束本轮；JOIN sys_category_tree 必须带 category_type。',
    '【进度协议】开始扫描、构建数据服务、编写视图、落库验证时，分别单独输出',
    '[[STAGE:2/6]]',
    '[[STAGE:3/6]]',
    '[[STAGE:4/6]]',
    '[[STAGE:5/6]]',
    '不得输出其他 STAGE 标记；标记只表示当前阶段，不替代实际验证。',
    '【交互提问】需要用户决策时调用：python3 /opt/tools/ask_user.py --question "问题内容" '
      + '--type select --options \'["选项A","选项B"]\'；type 可选 select / multi_select / confirm / text。'
  ]
  if (requirement) {
    const reqTitle = requirementSourceKind.value === 'understanding' ? '【需求理解拆分】' : '【需求分析】'
    lines.push('', reqTitle, truncated ? humanRequirement.slice(0, MAX_REQUIREMENT_LENGTH) : humanRequirement)
    if (truncated) {
      lines.push('（需求正文过长已截断；字段白名单见 .agent/metadata-injected.md）')
    }
  }
  if (skillCode === 'vue-page-optimize-online') {
    lines.push(
      '',
      '【本次优化需求】',
      String(optimizeRequirement.value || '').trim(),
      '【优化要求】只修改满足本次需求所必需的部分；保持现有可用功能、已有数据服务和页面结构稳定，避免无关重构。'
    )
  }
  return lines.join('\n')
}

function buildLightOptimizePrompt() {
  const page = props.page || {}
  const folder = page.modelTableName || page.pageCategory || page.pageCode || ''
  return [
    '请对项目执行【优化页面】任务。',
    '【轻量优化】本次只改样式或修复前端小 bug，禁止当做成功能改造或重新一键编写。',
    `目标页面编码：${page.pageCode || ''}`,
    `参考 skill：.agent/skills/vue-page-optimize-online/SKILL.md`,
    `工作区 Vue：huidiandian-ui/src/views/pc/dynamic/${folder}/${page.pageCode || ''}.vue`,
    `【G1 已通过】app_key=${appKey.value}，轻量模式禁止再切库、禁止查 sys_app / 模型表 / 数据服务。`,
    '【执行模式】无人值守；平台会注入【当前页面源码】并写入工作区 vue_path。直接按【本次优化需求】改源码后覆盖写回，禁止 find/grep 全仓。',
    '【禁止】读 SKILL-reference.md 及 reference/ 分节文件、pageList.md、其它页面；禁止写 dataServiceSql；禁止 curl 验证接口；禁止整页重写。',
    '【G4 平台落库】必须落盘上述 .vue；无需自行连库，平台收尾从 .vue 回写 vue_source。',
    `【单页边界】本轮只能处理页面 ${page.pageCode || ''}。`,
    '【远程编译 import 约束】只允许 import vue/vue-router/echarts/element-plus/@element-plus/icons-vue 与 @/utils/request；禁止 @/api/*、@/store/*。',
    '【进度协议】只输出 [[STAGE:4/6]]，不要输出 2/3/5。',
    '',
    '【本次优化需求】',
    String(optimizeRequirement.value || '').trim()
  ].join('\n')
}

/** 续轮指令：工作区每轮重建，必须要求 Agent 先回读数据库最新产物 */
function buildFollowupMessage(message) {
  if (pendingSkill.value === 'vue-page-optimize-online' && optimizeMode.value === 'light') {
    return [
      '【轻量优化】续轮仍只改当前页面 Vue，禁止查库、禁止写 SQL、禁止 curl。',
      message,
      '【续轮工作区说明】工作区已重置；平台会再次注入【当前页面源码】。直接按本条追问改源码并落盘，禁止全仓搜索，不要查询 sys_lc_page_source。',
      `【单页边界】本轮只能处理页面 ${props.page?.pageCode || ''}。`,
      '【进度协议】只输出 [[STAGE:4/6]]。'
    ].join('\n')
  }
  return [
    message,
    pendingSkill.value === 'vue-one-click-write-online'
      ? '【续轮工作区说明】工作区已重置；全量重写，禁止查询 sys_lc_page_source.vue_source，按本条追问从零编写并落盘。'
      : '【续轮工作区说明】本轮工作区已重置，若需修改现有代码，请先查询 sys_lc_page_source 获取当前最新 '
        + 'vue_source 并落盘到对应目录后，再进行微调修改与落库。',
    `【单页边界】本轮只能处理页面 ${props.page?.pageCode || ''}，禁止批量修改其他页面。`,
    '【进度协议】仅输出 [[STAGE:2/6]] 至 [[STAGE:5/6]]，禁止跳步或回退。'
  ].join('\n')
}

function buildPreviewFixMessage(errorMessage) {
  const err = String(errorMessage || '未获取到具体错误信息')
  const lines = [
    '预览测试版编译失败，请直接修复这个 bug。',
    '【修复目标】先读取当前最新页面源码与相关数据服务，再修复导致测试版编译失败的问题，完成后重新落盘。',
    '【编译报错】',
    err
  ]
  if (/Unterminated string constant/i.test(err)) {
    lines.push(
      '【修复提示】禁止用单引号/双引号跨行写 ElMessageBox.alert 等多行文案；'
        + '请改为反引号模板字符串（`行1\\n行2`）或在同一行内使用 \\n。'
    )
  }
  return lines.join('\n')
}

function clearQuestionTimer() {
  if (questionTimer) {
    clearTimeout(questionTimer)
    questionTimer = null
  }
}

function applyQuestion(data) {
  if (!data || !data.questionId) return
  currentQuestion.value = data
  userAnswer.value = ''
  userMultiAnswer.value = []
  statusText.value = '等待用户确认...'
  clearQuestionTimer()
  const timeoutMs = Math.max(Number(data.timeoutSeconds) || 300, 1) * 1000
  questionTimer = setTimeout(() => {
    if (currentQuestion.value?.questionId === data.questionId) {
      currentQuestion.value = null
      statusText.value = '确认已超时，等待 AI 继续'
      addLog('[系统] 待答问题已超时', 'warning')
    }
  }, timeoutMs)
}

function clearCurrentQuestion(questionId) {
  if (!currentQuestion.value) return
  if (questionId && currentQuestion.value.questionId !== questionId) return
  currentQuestion.value = null
  clearQuestionTimer()
}

function resetRunState(detail) {
  currentStage.value = 1
  percentage.value = 0
  progressStatus.value = ''
  statusText.value = detail
  currentQuestion.value = null
  userAnswer.value = ''
  userMultiAnswer.value = []
  clearQuestionTimer()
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
  void beginSkill(command)
}

/**
 * 有源码时先只弹确认框；确认后再打开 CLI 面板。空白页直接打开并执行。
 */
async function beginSkill(command) {
  if (command === 'lowcode-static-to-dynamic') {
    if (!(await ensureStaticToDynamicReady())) {
      return
    }
  }
  if (command === 'vue-page-optimize-online') {
    if (!(await confirmIfPageHasCode(command))) {
      return
    }
    pendingSkill.value = command
    componentCodesInput.value = ''
    started.value = false
    currentTaskId.value = ''
    currentSessionId.value = ''
    logs.value = []
    optimizeRequirement.value = ''
    optimizeMode.value = 'light'
    selectedRouteKey.value = ''
    followupInput.value = ''
    resetRunState('')
    dialogOpen.value = true
    void loadRouteOptions()
    return
  }
  const prevSkillCode = pendingSkill.value
  // 已成功建立会话后，重复打开面板/再次选择同一技能时可复用 sessionId 追问微调。
  // 一键编写每次均为全量重写的新任务，不复用成功会话。
  const shouldReuseSuccessSession = command !== 'vue-one-click-write-online'
    && command === prevSkillCode
    && !!currentSessionId.value
    && progressStatus.value === 'success'

  pendingSkill.value = command
  componentCodesInput.value = ''
  optimizeRequirement.value = ''

  if (shouldReuseSuccessSession) {
    started.value = true
    dialogOpen.value = true
    statusText.value = '任务完成，可继续追问微调'
    recoverable.value = null
    return
  }

  // 有源码：只先提示；确认后再显示 CLI 面板并执行
  if (!(await confirmIfPageHasCode(command))) {
    return
  }

  started.value = false
  currentTaskId.value = ''
  currentSessionId.value = ''
  logs.value = []
  followupInput.value = ''
  resetRunState('')
  dialogOpen.value = true
  await handleStartExecute()
}

async function handleStartExecute() {
  if (running.value) return
  if (requiresOptimizeInput.value && !String(optimizeRequirement.value || '').trim()) {
    ElMessage.warning('请先填写本次优化需求')
    return
  }
  const { codes, invalid } = parseComponentCodes()
  if (invalid.length) {
    ElMessage.warning(`组件编码格式非法：${invalid.join(', ')}（须字母开头，仅含字母数字下划线中划线）`)
    return
  }

  if (pendingSkill.value === 'lowcode-static-to-dynamic') {
    if (!(await ensureStaticToDynamicReady())) {
      running.value = false
      progressStatus.value = 'exception'
      statusText.value = '缺少页面源码，无法执行静态转动态'
      return
    }
  }

  // 确认之后再打开/展示面板（避免与确认框叠在一起）
  dialogOpen.value = true
  started.value = true
  running.value = true
  logs.value = []
  resetRunState('正在保存页面并提交 CLI Agent 任务...')
  addLog(
    pendingSkill.value === 'vue-one-click-write-online'
      ? (hasPageVueCode(props.page) ? '检测到页面已有源码，将按需求全量重写' : '页面源码为空，将直接生成')
      : pendingSkill.value === 'lowcode-static-to-dynamic'
        ? '检测到页面已有源码，将按增量改造（Mock→动态）执行'
        : (hasPageVueCode(props.page) ? '检测到页面已有源码，将按增量修改执行' : '页面源码为空，将直接生成'),
    'info'
  )

  try {
    const saveRes = await savePageSource(props.page)
    if (saveRes?.data?.requirementUnderstanding) {
      props.page.requirementUnderstanding = saveRes.data.requirementUnderstanding
    }
  } catch (e) {
    running.value = false
    progressStatus.value = 'exception'
    statusText.value = '保存页面失败，无法启动 CLI Agent'
    addLog('保存页面失败，无法启动 CLI Agent', 'error')
    ElMessage.error('保存页面失败，无法启动 CLI Agent')
    return
  }

  const prompt = buildPrompt(pendingSkill.value, codes)
  if (prompt.length > MAX_PROMPT_LENGTH) {
    running.value = false
    progressStatus.value = 'exception'
    statusText.value = '提示词过长'
    ElMessage.error(`提示词长度 ${prompt.length} 超过后端 ${MAX_PROMPT_LENGTH} 字符限制，请精简需求说明`)
    return
  }
  addLog(`skill: ${pendingSkill.value}`, 'info')
  addLog(`页面编码: ${props.page.pageCode}｜子系统: ${appKey.value}`, 'info')
  if (supportsComponentCodes.value) {
    addLog(codes.length ? `预声明组件编码: ${codes.join(', ')}` : '未预声明组件编码（禁止新增组件）', 'info')
  }
  advancePercent(5)

  if (!(await ensureNoActiveTaskBeforeSubmit())) {
    return
  }

  let taskId = ''
  try {
    const res = await submitAgentTask({
      appKey: appKey.value,
      pageId: props.page.id,
      pageCode: props.page.pageCode,
      skillCode: pendingSkill.value,
      componentCodes: codes,
      prompt
    })
    taskId = res?.data?.taskId
    if (!taskId) {
      throw new Error(res?.msg || '未返回 taskId')
    }
    currentTaskId.value = taskId
    currentSessionId.value = res?.data?.sessionId || ''
    saveRecoverRecord()
    addLog(`任务已提交: ${taskId}`, 'user')
  } catch (err) {
    running.value = false
    const errMsg = err.message || String(err)
    if (errMsg.includes('当前页面正在执行')) {
      const blockingTaskId = parseBlockingTaskId(errMsg)
      const recovered = await activateRecoverIfTaskStillRunning(
        blockingTaskId,
        '该页面已有 CLI 任务在执行，请点击「恢复上次任务」重连日志'
      )
      if (recovered) {
        return
      }
    }
    progressStatus.value = 'exception'
    statusText.value = '任务提交失败'
    addLog(`任务提交失败: ${errMsg}`, 'error')
    return
  }
  await subscribe(taskId)
}

/** 订阅任务事件流；同一时刻只保留一条连接，退出时统一 abort 防泄漏 */
async function subscribe(taskId) {
  closeStream()
  running.value = true
  userStopped = false
  abortController = new AbortController()
  statusText.value = statusText.value || '正在订阅任务事件流...'

  try {
    await subscribeAgentTaskEvents(
      taskId,
      {
        onLog: (line) => {
          const text = String(line || '')
          if (!text) return
          addLog(text, classifyLog(text))
        },
        onProgress: (data) => {
          advancePercent(data.progressPercent)
          statusText.value = data.detail || data.stageName || statusText.value
        },
        onQuestion: (data) => {
          applyQuestion(data)
          addLog(`[系统] AI 提问：${data.question}`, 'user')
          ElMessage.warning('AI 任务需要您确认，请在面板中答复')
        },
        onQuestionCleared: (data) => {
          clearCurrentQuestion(data?.questionId)
        },
        onDone: async (data) => {
          if (userStopped) return
          if (data?.status) {
            applyFinalStatus(data.status, data.errorMessage)
            return
          }
          addLog('事件流结束但未收到终态，正在查询任务状态...', 'warning')
          const status = await pollFinalStatus(taskId)
          applyFinalStatus(status.status, status.errorMessage)
        },
        onError: (err) => {
          if (userStopped || err?.name === 'AbortError') return
          addLog(`事件流异常: ${err.message || err}`, 'error')
        }
      },
      abortController.signal
    )
  } catch (err) {
    if (err?.name === 'AbortError') {
      if (userStopped) {
        addLog('已断开事件流（后台任务仍在执行，可用「恢复上次任务」重连）', 'warning')
        statusText.value = '已断开事件流'
        progressStatus.value = 'warning'
        refreshRecoverable()
      }
    } else {
      const errMsg = err.message || String(err)
      const recovered = await activateRecoverIfTaskStillRunning(
        taskId,
        '事件流中断，后台任务可能仍在执行，请点击「恢复上次任务」'
      )
      if (!recovered) {
        progressStatus.value = 'exception'
        statusText.value = '事件流中断'
        addLog(`事件流中断: ${errMsg}`, 'error')
        ElMessage.error(errMsg || 'CLI Agent 事件流中断')
      }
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
      return { status: String(status), errorMessage: res?.data?.errorMessage }
    }
  } catch (e) {
    addLog(`状态查询失败: ${e.message || e}`, 'warning')
    return { status: 'QUERY_FAILED' }
  }
  // 查询成功但无状态字段：任务记录已过期（Redis 保留 24 小时）
  return { status: 'UNKNOWN' }
}

/** 终态未确认：任务可能仍在跑，或状态查询本身失败，两者都不能判定为失败 */
function isUnresolved(status) {
  return ACTIVE_STATUS.includes(status) || status === 'QUERY_FAILED'
}

function applyFinalStatus(status, errorMessage) {
  const normalized = String(status || 'UNKNOWN').toUpperCase()
  currentQuestion.value = null
  clearQuestionTimer()
  if (normalized === 'SUCCESS') {
    percentage.value = 100
    progressStatus.value = 'success'
    const isOneClickWrite = pendingSkill.value === 'vue-one-click-write-online'
    statusText.value = isOneClickWrite ? '一键编写完成' : '任务完成，可继续追问微调'
    addLog('CLI Agent 任务成功（页面源码与数据服务已落库）', 'user')
    ElMessage.success(isOneClickWrite ? '一键编写完成' : 'CLI Agent 任务完成，可继续追问微调')
    // 一键编写每次为新任务，不保留恢复记录；其它技能保留以便关闭面板后继续追问
    if (isOneClickWrite) {
      clearRecoverRecord()
    } else {
      recoverable.value = null
    }
    emit('success')
    return
  }
  if (isUnresolved(normalized)) {
    progressStatus.value = 'warning'
    statusText.value = `任务终态未确认（${normalized}），可稍后用「恢复上次任务」重连`
    addLog(`任务终态未确认: ${normalized}`, 'warning')
    refreshRecoverable()
    return
  }
  if (normalized === 'UNKNOWN') {
    progressStatus.value = 'warning'
    statusText.value = '任务终态未知：状态记录已过期，请到 Agent 监控中确认结果'
    addLog('任务终态未知：状态记录已过期', 'warning')
    clearRecoverRecord()
    return
  }
  progressStatus.value = 'exception'
  statusText.value = `任务结束（${normalized}）`
  addLog(`任务结束: ${normalized}${errorMessage ? '，原因: ' + errorMessage : ''}`, 'error')
  clearRecoverRecord()
}

async function submitAnswer() {
  if (!answerValid.value || answerSubmitting.value) return
  const question = currentQuestion.value
  const answer = question.type === 'multi_select'
    ? [...userMultiAnswer.value]
    : String(userAnswer.value).trim()
  answerSubmitting.value = true
  try {
    await replyAgentQuestion(currentTaskId.value, { questionId: question.questionId, answer })
    addLog(`[用户答复] ${Array.isArray(answer) ? answer.join(' / ') : answer}`, 'user')
    clearCurrentQuestion(question.questionId)
    statusText.value = '答复已提交，AI 继续执行'
    ElMessage.success('答复已提交，AI 继续执行')
  } catch (err) {
    const msg = err.message || err
    addLog(`答复提交失败: ${msg}`, 'error')
    ElMessage.error(String(msg))
    if (String(msg).includes('不存在或已过期')) {
      clearCurrentQuestion(question.questionId)
    }
  } finally {
    answerSubmitting.value = false
  }
}

async function sendFollowup() {
  const message = followupInput.value.trim()
  if (!message || !followupEnabled.value) return
  await submitFollowupMessage(message, `[用户微调指令] ${message}`, '追问任务已提交，等待调度...')
}

async function submitFollowupMessage(message, logText, pendingText) {
  const fullMessage = buildFollowupMessage(message)
  if (fullMessage.length > MAX_PROMPT_LENGTH) {
    ElMessage.error('追问指令过长，请精简后重试')
    return
  }
  followupInput.value = ''
  running.value = true
  resetRunState(pendingText || '追问任务已提交，等待调度...')
  addLog(logText || `[用户微调指令] ${message}`, 'user')

  let taskId = ''
  try {
    const res = await followupAgentTask({ sessionId: currentSessionId.value, message: fullMessage })
    taskId = res?.data?.taskId
    if (!taskId) {
      throw new Error(res?.msg || '未返回 taskId')
    }
    currentTaskId.value = taskId
    saveRecoverRecord()
    addLog(`追问任务已提交: ${taskId}`, 'user')
  } catch (err) {
    running.value = false
    progressStatus.value = 'exception'
    statusText.value = '追问任务提交失败'
    addLog(`追问任务提交失败: ${err.message || err}`, 'error')
    return
  }
  await subscribe(taskId)
}

function applyQuickMessage(text) {
  if (followupEnabled.value) {
    followupInput.value = text
  }
}

/** 与预览/发布一致：角色门户固定 /dynamic/role_portal/{pageCode} */
function buildPageRoutePath(row) {
  return buildDynamicPageRoutePath(row || {})
}

function formatRouteInsertText(item) {
  return `${item.pageName} ${item.routePath}`
}

function appendRouteText(item) {
  if (!item?.routePath) return
  const insert = formatRouteInsertText(item)
  const current = String(optimizeRequirement.value || '')
  if (!current.trim()) {
    optimizeRequirement.value = insert
    return
  }
  const sep = current.endsWith('\n') ? '' : '\n'
  const next = `${current}${sep}${insert}`
  optimizeRequirement.value = next.length > 2000 ? next.slice(0, 2000) : next
}

function handleRouteSelect(key) {
  if (!key) return
  const item = routePageMap.value[key]
  if (item) {
    appendRouteText(item)
  }
  nextTick(() => {
    selectedRouteKey.value = ''
  })
}

function findCategoryNodeById(list, id) {
  if (id == null || id === '' || !Array.isArray(list)) return null
  const target = String(id)
  for (const node of list) {
    if (String(node.id) === target) return node
    if (node.children?.length) {
      const found = findCategoryNodeById(node.children, id)
      if (found) return found
    }
  }
  return null
}

function collectCategoryIds(node, out = []) {
  if (!node) return out
  if (node.id != null) out.push(node.id)
  if (Array.isArray(node.children)) {
    for (const child of node.children) {
      collectCategoryIds(child, out)
    }
  }
  return out
}

function groupPagesByCategory(list) {
  const map = new Map()
  for (const row of list) {
    if (!row?.pageCode || row.pageCategory == null) continue
    const catKey = String(row.pageCategory)
    if (!map.has(catKey)) map.set(catKey, [])
    map.get(catKey).push(row)
  }
  return map
}

/**
 * 分类树 + 页面叶子；分类节点不可选，仅页面可选。
 * 空分类（无页面且无子节点页面）会被裁剪。
 */
function buildRouteTreeNodes(categoryNodes, pagesByCategory, pageMap) {
  if (!Array.isArray(categoryNodes) || !categoryNodes.length) return []
  const result = []
  for (const cat of categoryNodes) {
    const childCats = buildRouteTreeNodes(cat.children || [], pagesByCategory, pageMap)
    const pages = pagesByCategory.get(String(cat.id)) || []
    const pageLeaves = []
    for (const row of pages) {
      const routePath = buildPageRoutePath(row)
      const value = `page:${row.id || row.pageCode}:${routePath}`
      const pageName = String(row.pageName || row.pageCode).trim() || row.pageCode
      pageMap[value] = { pageName, routePath, pageCode: row.pageCode }
      pageLeaves.push({
        value,
        label: `${pageName}  ${routePath}`,
        disabled: false
      })
    }
    const children = [...childCats, ...pageLeaves]
    if (!children.length) continue
    result.push({
      value: `cat:${cat.id}`,
      label: cat.label || cat.nodeName || String(cat.id),
      disabled: true,
      children
    })
  }
  return result
}

async function fetchCategoryTree() {
  const res = await request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'module_type' }
  })
  return Array.isArray(res.data) ? res.data : []
}

async function fetchTerminalPages(terminalType) {
  const res = await listPageSource({
    terminalType: terminalType || 'pc',
    pageNum: 1,
    pageSize: 500
  })
  return res.rows || res.data?.records || res.data || []
}

/**
 * 工作门户节点：全量分类 + 全量路由；
 * 其他节点：仅当前节点及其子树下的路由。
 */
async function loadRouteOptions() {
  const page = props.page
  routeTree.value = []
  routePageMap.value = {}
  selectedRouteKey.value = ''
  if (!page) return

  routeOptionsLoading.value = true
  try {
    const [categoryTree, allPages] = await Promise.all([
      fetchCategoryTree(),
      fetchTerminalPages(page.terminalType)
    ])

    const currentNode = findCategoryNodeById(categoryTree, page.pageCategory)
    const isWorkPortal = !!(currentNode && currentNode.value === 'work_portal')

    let scopeRoots = categoryTree
    let allowedCategoryIds = null
    if (!isWorkPortal) {
      if (!currentNode) {
        routeTree.value = []
        return
      }
      scopeRoots = [currentNode]
      allowedCategoryIds = new Set(collectCategoryIds(currentNode).map((id) => String(id)))
    }

    const scopedPages = allowedCategoryIds
      ? allPages.filter((row) => row?.pageCategory != null && allowedCategoryIds.has(String(row.pageCategory)))
      : allPages

    const pageMap = {}
    const tree = buildRouteTreeNodes(scopeRoots, groupPagesByCategory(scopedPages), pageMap)
    routePageMap.value = pageMap
    routeTree.value = tree
  } catch (err) {
    console.error(err)
    routeTree.value = []
    routePageMap.value = {}
  } finally {
    routeOptionsLoading.value = false
  }
}

async function handlePreview() {
  const page = props.page
  if (!page || !page.pageCode) return
  previewing.value = true
  addLog('正在编译测试版并准备预览...', 'info')
  try {
    const routePath = buildDynamicPageRoutePath(page)
    const res = await publishPageVersion({
      pageCode: page.pageCode,
      terminalType: page.terminalType,
      modelId: page.modelId,
      pageCategory: page.pageCategory,
      routePath: routePath,
      isTest: true
    })
    if (res.code === 200) {
      const testVersion = res.data
      addLog(`测试版编译成功: ${testVersion}`, 'user')
      let previewPath = routePath
      const appId = sessionStorage.getItem('App-Id')
      if (appId) {
        previewPath = `/app/${appId}${previewPath}`
      }
      previewPath += `?_version=${testVersion}`
      window.open(window.location.origin + previewPath, '_blank')
    } else {
      const errorMessage = res?.msg || res?.error || '未知错误'
      addLog(`测试版编译失败: ${errorMessage}`, 'error')
      await triggerPreviewAutoFix(errorMessage)
    }
  } catch (err) {
    const errorMessage = err?.message || String(err)
    addLog(`预览失败: ${errorMessage}`, 'error')
    await triggerPreviewAutoFix(errorMessage)
  } finally {
    previewing.value = false
  }
}

async function triggerPreviewAutoFix(errorMessage) {
  if (!currentSessionId.value) {
    ElMessage.error(errorMessage || '测试版编译失败')
    return
  }
  const fixMessage = buildPreviewFixMessage(errorMessage)
  addLog('测试版编译失败，已自动提交给 CLI 继续修复', 'warning')
  ElMessage.warning('测试版编译失败，已自动提交给 CLI 修复')
  await submitFollowupMessage(
    fixMessage,
    `[系统] 预览编译失败，自动发起修复：${String(errorMessage || '未知错误')}`,
    '预览编译失败，已自动提交 CLI 修复...'
  )
}

async function handleCancelTask() {
  if (!currentTaskId.value || cancelling.value) return
  cancelling.value = true
  try {
    await cancelAgentTask(currentTaskId.value)
    addLog('[系统] 已请求取消任务，等待后端终止容器并补偿回写', 'warning')
    statusText.value = '已请求取消任务...'
    await tryAbandonStaleTask(currentTaskId.value, false)
  } catch (err) {
    addLog(`取消任务失败: ${err.message || err}`, 'error')
  } finally {
    cancelling.value = false
  }
}

/** 仅断开本页事件流；后端任务与页面锁由服务端自行收尾 */
function handleStopSubscribe() {
  if (!running.value) return
  userStopped = true
  closeStream()
  addLog('用户断开事件流订阅', 'warning')
}

function closeStream() {
  abortController?.abort()
  abortController = null
}

/** 刷新/断线后按 taskId 重连：后端会回放事件缓冲并在终态时补发 done */
async function handleRecover() {
  const record = recoverable.value
  if (!record || running.value) return
  pendingSkill.value = record.skillCode || pendingSkill.value
  currentTaskId.value = record.taskId
  currentSessionId.value = record.sessionId || ''
  if (record.optimizeMode === 'full' || record.optimizeMode === 'light') {
    optimizeMode.value = record.optimizeMode
  }
  started.value = true
  dialogOpen.value = true
  logs.value = []
  resetRunState('正在重连任务事件流...')
  addLog(`重连任务: ${record.taskId}`, 'user')
  try {
    const res = await getAgentTaskStatus(record.taskId)
    const pending = res?.data?.pendingQuestion
    if (res?.data?.status === 'WAITING_USER_INPUT' && pending) {
      const parsed = typeof pending === 'string' ? JSON.parse(pending) : pending
      applyQuestion(parsed)
    }
  } catch (e) {
    addLog(`恢复待答问题时查询状态失败: ${e.message || e}`, 'warning')
  }
  await subscribe(record.taskId)
}

async function refreshRecoverable() {
  if (!props.page?.pageCode) return
  const raw = sessionStorage.getItem(recoverKey())
  if (!raw) {
    recoverable.value = null
    return
  }
  let record
  try {
    record = JSON.parse(raw)
  } catch (e) {
    clearRecoverRecord()
    return
  }
  if (!record?.taskId) {
    clearRecoverRecord()
    return
  }
  const { status } = await pollFinalStatus(record.taskId)
  const normalized = String(status || 'UNKNOWN').toUpperCase()
  if (isUnresolved(normalized)) {
    recoverable.value = record
    return
  }

  // SUCCESS 时：一键编写不恢复（每次为新任务）；其它技能保留 session 以便继续追问微调
  if (normalized === 'SUCCESS') {
    if (record.skillCode === 'vue-one-click-write-online') {
      clearRecoverRecord()
      return
    }
    pendingSkill.value = record.skillCode || pendingSkill.value
    currentTaskId.value = record.taskId
    currentSessionId.value = record.sessionId || ''
    if (record.optimizeMode === 'full' || record.optimizeMode === 'light') {
      optimizeMode.value = record.optimizeMode
    }
    started.value = true
    progressStatus.value = 'success'
    statusText.value = '任务完成，可继续追问微调'
    recoverable.value = null
    return
  }

  clearRecoverRecord()
}

function openUsageHelp() {
  helpDialogOpen.value = true
}

async function loadUsageHelp() {
  if (usageHelpLoaded.value || helpLoading.value) {
    return
  }
  helpLoading.value = true
  try {
    const response = await getPrompt(USAGE_HELP_PROMPT_ID)
    const content = response?.data?.content
    if (!content) {
      usageHelpHtml.value = '<p>使用帮助内容暂未配置，请联系管理员。</p>'
      return
    }
    usageHelpHtml.value = marked.parse(content)
    usageHelpLoaded.value = true
  } catch (error) {
    usageHelpHtml.value = '<p>使用帮助加载失败，请稍后重试。</p>'
    console.error('loadUsageHelp failed', error)
  } finally {
    helpLoading.value = false
  }
}

onMounted(refreshRecoverable)

onBeforeUnmount(() => {
  userStopped = true
  closeStream()
})
</script>

<style scoped>
.cli-agent-bar {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}

.cli-start-box {
  padding: 2px 0 4px;
}

.cli-usage-help-banner {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 12px;
  padding: 12px 16px;
  border: 1px solid #f5dab1;
  border-radius: 8px;
  background: linear-gradient(90deg, #fdf6ec 0%, #fff9f0 100%);
  cursor: pointer;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.cli-usage-help-banner:hover,
.cli-usage-help-banner:focus-visible {
  border-color: #e6a23c;
  box-shadow: 0 2px 10px rgba(230, 162, 60, 0.22);
  outline: none;
}

.cli-usage-help-banner__icon {
  flex: none;
  font-size: 22px;
  color: #e6a23c;
}

.cli-usage-help-banner__text {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.cli-usage-help-banner__text strong {
  font-size: 14px;
  color: #303133;
}

.cli-usage-help-banner__text span {
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
}

.cli-usage-help-btn {
  flex: none;
  font-weight: 600;
}

.cli-usage-help-btn--footer {
  margin-right: auto;
}

.dialog-footer {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
}

.cli-meta {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px 16px;
  padding: 12px 14px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: #fafbfc;
}

.cli-meta-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  min-width: 0;
  font-size: 13px;
  line-height: 1.5;
}

.cli-meta-label {
  flex: none;
  color: #909399;
}

.cli-meta-value {
  color: #303133;
  word-break: break-all;
}

.cli-optimize-box {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.cli-section {
  padding: 14px 16px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: #fff;
}

.cli-section-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 12px;
}

.cli-section-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.cli-section-desc {
  font-size: 12px;
  color: #909399;
}

.cli-route-pick {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.cli-route-pick-label {
  flex: none;
  font-size: 13px;
  color: #606266;
}

.cli-route-pick-select {
  flex: 1;
  min-width: 0;
}

.cli-optimize-mode {
  display: flex;
  flex-direction: row;
  gap: 12px;
  width: 100%;
}

.cli-mode-option {
  flex: 1;
  min-width: 0;
  display: block;
  margin: 0;
  padding: 12px 14px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  background: #fafafa;
  cursor: pointer;
  transition: border-color 0.15s ease, background-color 0.15s ease, box-shadow 0.15s ease;
}

.cli-mode-option:hover {
  border-color: #c6e2ff;
  background: #f5f9ff;
}

.cli-mode-option.is-active {
  border-color: #409eff;
  background: #ecf5ff;
  box-shadow: inset 0 0 0 1px rgba(64, 158, 255, 0.18);
}

.cli-mode-option :deep(.el-radio) {
  width: 100%;
  height: auto;
  margin-right: 0;
  align-items: flex-start;
  white-space: normal;
}

.cli-mode-option :deep(.el-radio__label) {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding-left: 8px;
  line-height: 1.4;
}

.cli-mode-main {
  display: inline-flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.cli-mode-name {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.cli-mode-sub {
  font-size: 12px;
  color: #909399;
}

.cli-optimize-input :deep(.el-textarea__inner) {
  border-radius: 8px;
  padding: 12px;
  line-height: 1.6;
}

.cli-optimize-alert {
  margin-top: 12px;
}

.cli-progress-bar {
  margin-top: 16px;
}

.cli-status-text {
  margin-top: 10px;
  font-weight: bold;
  color: #303133;
  font-size: 14px;
}

.cli-task-id {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
  font-family: 'Consolas', 'Courier New', monospace;
  word-break: break-all;
}

.cli-question-box {
  margin-top: 12px;
  padding: 10px 12px;
  border: 1px solid #e6a23c;
  border-radius: 4px;
  background-color: #fdf6ec;
}

.cli-question-header {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: bold;
  color: #303133;
  margin-bottom: 8px;
}

.cli-question-footer {
  margin-top: 8px;
  text-align: right;
}

.cli-logs-box {
  margin-top: 12px;
  background-color: #1e1e1e;
  padding: 12px;
  border-radius: 4px;
  height: 300px;
  overflow-y: auto;
  font-family: 'Consolas', 'Courier New', monospace;
  font-size: 12px;
  line-height: 1.6;
  border: 1px solid #333;
}

.cli-log-line {
  margin-bottom: 2px;
  white-space: pre-wrap;
  word-break: break-word;
  color: #abb2bf;
}

.cli-log-ai {
  color: #61afef;
}

.cli-log-tool {
  color: #67c23a;
}

.cli-log-user {
  color: #e6a23c;
  font-weight: bold;
}

.cli-log-warning {
  color: #e6a23c;
}

.cli-log-error {
  color: #f56c6c;
}

.cli-followup-box {
  margin-top: 12px;
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 8px;
}

.cli-followup-box .el-input {
  flex: 1;
}

.cli-help-body {
  font-size: 14px;
  line-height: 1.7;
  color: #303133;
  max-height: 60vh;
  overflow-y: auto;
}

.cli-help-body :deep(h1),
.cli-help-body :deep(h2),
.cli-help-body :deep(h3) {
  margin: 16px 0 8px;
  line-height: 1.4;
}

.cli-help-body :deep(h1) {
  margin-top: 0;
  font-size: 18px;
}

.cli-help-body :deep(h2) {
  font-size: 16px;
}

.cli-help-body :deep(h3) {
  font-size: 15px;
}

.cli-help-body :deep(p),
.cli-help-body :deep(ul),
.cli-help-body :deep(ol) {
  margin: 0 0 10px;
}

.cli-help-body :deep(ul),
.cli-help-body :deep(ol) {
  padding-left: 20px;
}

.cli-help-body :deep(li) {
  margin-bottom: 6px;
}

.cli-help-body :deep(blockquote) {
  margin: 0 0 10px;
  padding: 8px 12px;
  border-left: 3px solid #dcdfe6;
  background: #f5f7fa;
  color: #606266;
}

.cli-quick-tags {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 12px;
  color: #909399;
}

.cli-tag-btn {
  cursor: pointer;
}

.cli-tag-btn:hover {
  color: #409eff;
  border-color: #c6e2ff;
}
</style>
