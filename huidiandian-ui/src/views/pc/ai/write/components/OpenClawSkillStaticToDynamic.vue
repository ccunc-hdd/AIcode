<template>
  <div class="openclaw-convert-bar">
    <el-tooltip effect="dark" placement="top">
      <template #content>
        <div>在前端开发的基础上，根据需求分析和系统设计继续进行后端开发，使用多智能体集群进行全面分析和分工协助，最终实现全部前后端功能的开发。</div>
      </template>
      <el-dropdown split-button type="success" plain icon="MagicStick" :loading="running" :disabled="running"
        trigger="click" @click="handleRun" @command="handleDropdownCommand">
        智能动态开发
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="continue" :disabled="running">
              <div class="openclaw-menu-item">
                <span class="openclaw-menu-title">继续优化</span>
                <span class="openclaw-menu-desc">基于上次优化上下文（数据服务清单 + 页面改造点）继续完善页面</span>
              </div>
            </el-dropdown-item>
            <el-dropdown-item command="info" :disabled="running" divided>
              <div class="openclaw-menu-item">
                <span class="openclaw-menu-title">获取全部改造信息</span>
                <span class="openclaw-menu-desc">查看该页面上次优化的完整改造信息（数据服务清单 + 页面改造点 + 落库 SQL）</span>
              </div>
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </el-tooltip>
    <el-button v-if="running" type="danger" plain icon="CircleCloseFilled" @click="handleCancel">结束执行</el-button>

    <!-- 技能执行进度弹窗 -->
    <el-dialog :title="dialogTitle" v-model="dialogOpen" width="700px" append-to-body
      :close-on-click-modal="false" :close-on-press-escape="false" :show-close="!running">
      <!-- 待开始确认：点击「开始执行」后进入执行流程 -->
      <div v-if="!started" class="openclaw-start-box">
        <template v-if="mode === 'run'">
          <el-alert type="info" show-icon :closable="false" style="margin-bottom: 16px;"
            title="即将调用本机 OpenClaw（龙虾）按 lowcode-static-to-dynamic SKILL.md 执行：静态转动态，完成后返回调整后的页面源码与修改清单，确认后点击「开始执行」" />
          <div class="openclaw-start-title">执行流程</div>
          <div class="openclaw-start-steps">
            <div v-for="(step, idx) in startSteps" :key="idx" class="openclaw-start-step">
              <el-icon class="openclaw-start-icon">
                <CircleCheck />
              </el-icon>
              <span>{{ idx + 1 }}、{{ step }}</span>
            </div>
          </div>
        </template>
        <template v-else>
          <el-alert type="info" show-icon :closable="false" style="margin-bottom: 12px;"
            title="将基于上次优化上下文（数据服务清单 + 页面改造点）按 lowcode-static-to-dynamic SKILL.md 继续完善页面：自动落库、清缓存、验证，完成后返回调整后的页面源码与本次修改清单" />
          <div class="openclaw-start-title">请输入本次需要优化的需求</div>
          <el-input v-model="optimizeReq" type="textarea" :rows="4" maxlength="2000" show-word-limit
            placeholder="例如：列表增加按状态筛选、金额列增加千分位格式化、表格增加序号列、调整查询表单…" />
          <template v-if="lastCtxInfo">
            <div class="openclaw-start-title" style="margin-top: 14px;">上次优化上下文（已保存于后端输出目录，将随任务提供给 AI）</div>
            <div class="openclaw-lastctx-box">
              <div class="openclaw-lastctx-item">优化时间：{{ lastCtxInfo.time }}（taskId: {{ lastCtxInfo.taskId || '-' }}）</div>
              <div v-if="lastCtxInfo.services && lastCtxInfo.services.length" class="openclaw-lastctx-item">
                已生成数据服务：
                <span v-for="(s, i) in lastCtxInfo.services" :key="i" class="openclaw-lastctx-tag">{{ s.code }}{{ s.name ? '（' + s.name + '）' : '' }}</span>
              </div>
              <div v-if="lastCtxInfo.changes && lastCtxInfo.changes.length" class="openclaw-lastctx-item">
                上次页面改造点：
                <div v-for="(c, i) in lastCtxInfo.changes" :key="'c' + i" class="openclaw-lastctx-change">{{ c }}</div>
              </div>
            </div>
          </template>
        </template>
        <el-alert type="warning" show-icon :closable="false" style="margin-top: 16px;"
          title="执行过程将实时展示进度，可随时点击「结束执行」终止" />
      </div>
      <div v-else class="openclaw-progress-container">
        <el-alert type="warning" show-icon :closable="false" style="margin-bottom: 12px;"
          title="请勿关闭进度窗；如需终止请点击「结束执行」" />
        <el-progress :percentage="percentage" :status="progressStatus" :stroke-width="18" striped striped-flow />
        <div class="openclaw-status-text">{{ statusText }}</div>
        <div class="openclaw-logs-box">
          <div v-for="(log, idx) in logs" :key="idx" class="openclaw-log-line"
            :style="{ color: log.type === 'error' ? '#f56c6c' : (log.type === 'warning' ? '#e6a23c' : (log.type === 'success' ? '#67c23a' : '#abb2bf')) }">
            [{{ log.time }}] {{ log.text }}
          </div>
        </div>
        <div v-if="artifactsVisible" class="openclaw-artifacts-box">
          <el-collapse>
            <el-collapse-item title="执行摘要" name="artifacts">
              <el-input type="textarea" :rows="4" readonly :value="artifactsSummary" class="openclaw-artifacts-input" />
            </el-collapse-item>
            <el-collapse-item title="修改清单（数据服务 + 页面改造点 + 落库 SQL）" name="changeList" v-if="changeVisible">
              <el-alert type="success" show-icon :closable="false" style="margin: 8px 0;"
                :title="'落库目标数据库：' + (changeDbName || '—') + '，数据服务绑定当前页面（pageId=' + changePageId + '），落库 SQL 已由 OpenClaw 自动执行并清理缓存'" />
              <div v-for="(svc, idx) in changeServices" :key="idx" class="openclaw-svc-line">
                <div class="openclaw-svc-code">{{ svc.code }}（{{ svc.name }}）[{{ svc.type }}]</div>
                <div class="openclaw-svc-purpose">{{ svc.purpose }}</div>
                <div class="openclaw-svc-sql">{{ svc.sql }}</div>
              </div>
              <div v-for="(chg, idx) in changeItems" :key="'c' + idx" class="openclaw-svc-purpose">
                {{ chg }}
              </div>
              <el-input v-if="changeSqlScript" type="textarea" :rows="4" readonly :value="changeSqlScript"
                class="openclaw-artifacts-input" placeholder="落库 SQL 摘要" />
            </el-collapse-item>
          </el-collapse>
        </div>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button v-if="!started" type="success" icon="VideoPlay" @click="handleStartExecute">{{ mode === 'continue' ? '开始优化' : '开始执行' }}</el-button>
          <el-button v-if="running" type="warning" plain @click="handleCancel">结束执行</el-button>
          <el-button :disabled="running" type="primary" @click="dialogOpen = false">确 定</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 改造信息弹窗：查看该页面历次成功优化的全部改造信息（数据服务清单 + 页面改造点 + 落库 SQL，支持按轮次切换） -->
    <el-dialog title="改造信息" v-model="infoDialogOpen" width="700px" append-to-body>
      <template v-if="infoData">
        <el-select v-if="infoData.rounds.length > 1" v-model="infoSelectedIdx" style="width: 100%; margin-bottom: 12px;"
          placeholder="选择要查看的优化轮次">
          <el-option v-for="(r, i) in infoData.rounds" :key="i" :value="i"
            :label="(i === 0 ? '最近一次' : '第 ' + (infoData.rounds.length - i) + ' 轮') + '：' + (r.time || '-') + '（taskId: ' + (r.taskId || '-') + '）'" />
        </el-select>
        <el-alert v-else type="info" show-icon :closable="false" style="margin-bottom: 12px;"
          :title="'优化时间：' + ((infoData.rounds[0] && infoData.rounds[0].time) || '-') + '，taskId：' + ((infoData.rounds[0] && infoData.rounds[0].taskId) || '-')" />
        <el-empty v-if="currentRound && !currentRound.services.length && !currentRound.changes.length && !currentRound.sqlScript"
          description="该轮暂无改造信息" />
        <el-collapse v-else-if="currentRound">
          <el-collapse-item v-if="currentRound.services.length" title="数据服务清单" name="services">
            <div v-for="(svc, idx) in currentRound.services" :key="idx" class="openclaw-svc-line">
              <div class="openclaw-svc-code">{{ svc.code }}（{{ svc.name || '-' }}）[{{ svc.type || '-' }}]</div>
              <div class="openclaw-svc-purpose">{{ svc.purpose }}</div>
              <div class="openclaw-svc-sql">{{ svc.sql }}</div>
            </div>
          </el-collapse-item>
          <el-collapse-item v-if="currentRound.changes.length" title="页面改造点" name="changes">
            <div v-for="(c, i) in currentRound.changes" :key="'c' + i" class="openclaw-lastctx-change">{{ c }}</div>
          </el-collapse-item>
          <el-collapse-item v-if="currentRound.sqlScript" title="落库 SQL" name="sql">
            <el-input type="textarea" :rows="6" readonly :value="currentRound.sqlScript" class="openclaw-artifacts-input" />
          </el-collapse-item>
        </el-collapse>
      </template>
      <template #footer>
        <el-button type="primary" @click="infoDialogOpen = false">确 定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, nextTick } from 'vue';
import { ElMessage } from 'element-plus';
import { getToken } from '@/utils/auth';
import { savePageSource } from '@/api/lowCode/dynamicPage';

/**
 * 本机 OpenClaw（龙虾）技能点执行组件（独立实现 /ai/openclaw/run）
 *
 * 点击「AI 静态转动态（OpenClaw）」→ 先保存当前页面 → POST /ai/openclaw/run（SSE 流式）
 * 后端请求本机 OpenClaw 智能体，在项目中按 lowcode-static-to-dynamic SKILL.md
 * 执行静态转动态改造，完成后返回调整后的 Vue 页面源码与修改清单
 * （数据服务编码清单 + 页面改造点 + 落库 SQL 摘要），不生成任何代码文件。
 * 全程在组件内弹窗实时展示进度，可手动「结束执行」。
 *
 * @props page  父级页面表单对象（须含 id/modelId/pageCategory/vueSource），保存时整体提交
 * @emits success  执行成功且源码已自动保存落库，父级据此刷新列表
 */
const props = defineProps({
  page: {
    type: Object,
    required: true
  }
});
const emit = defineEmits(['success']);

/** 是否执行中 */
const running = ref(false);
/** 执行模式：run=静态转动态（首次），continue=继续优化（手动输入需求 + 上次优化上下文） */
const mode = ref('run');
/** 继续优化模式：用户手动输入的本次优化需求 */
const optimizeReq = ref('');
/** 继续优化模式：上次优化上下文（后端落盘在输出目录，从接口查询展示，随任务由后端直接读取） */
const lastCtxInfo = ref(null);
/** 改造信息弹窗：该页面历次成功优化的改造信息（数据服务清单 + 页面改造点 + 落库 SQL，支持按轮次切换） */
const infoDialogOpen = ref(false);
const infoData = ref(null);
/** 改造信息弹窗：当前选中的轮次索引（0=最近一次） */
const infoSelectedIdx = ref(0);
/** 改造信息弹窗：当前选中轮次的改造信息 */
const currentRound = computed(() => {
  const rounds = infoData.value ? infoData.value.rounds : [];
  return rounds[infoSelectedIdx.value] || null;
});
/** 弹窗标题（区分执行模式与进度阶段） */
const dialogTitle = computed(() => {
  const base = mode.value === 'continue' ? 'AI 继续优化（OpenClaw）' : 'AI 静态转动态（OpenClaw）';
  return started.value ? base + ' 执行进度' : base;
});
/** 进度弹窗 */
const dialogOpen = ref(false);
/** 是否已点击「开始执行」（false 表示弹窗等待确认） */
const started = ref(false);
/** 待开始确认界面的执行流程说明 */
const startSteps = [
  '任务准备：保存页面并生成 OpenClaw 任务文件（含目标数据库连接信息）',
  'OpenClaw 按 SKILL.md 分析页面静态数据点',
  '数据服务设计：设计接口与自定义 SQL',
  '前端改造：将静态数据绑定为动态接口',
  '自动落库：OpenClaw 直接执行数据服务落库 SQL 并清理缓存',
  '返回调整后的页面源码与修改清单'
];
const percentage = ref(0);
const progressStatus = ref('');
const statusText = ref('');
const logs = ref([]);
/** SSE 流控制 */
let abortController = null;
let streamReader = null;
/** 是否由用户主动结束 */
let userCancelled = false;
/** 是否已收到最终事件（success/error）：用于流被提前断开（超时/代理中断）时明确提示 */
let receivedFinal = false;
/** 当前任务 ID（SSE taskCreated 事件下发；结束执行/重连时回传精确定位） */
const currentTaskId = ref('');
/** 产出物（执行摘要 + 修改清单） */
const artifactsVisible = ref(false);
const artifactsSummary = ref('');
/** 修改清单：数据服务清单 / 页面改造点 / 落库 SQL 摘要 */
const changeVisible = ref(false);
const changeServices = ref([]);
const changeItems = ref([]);
const changeSqlScript = ref('');
/** 数据服务归属页面 ID（生成的数据服务将绑定当前页面） */
const changePageId = ref('');
/** 落库目标数据库（OpenClaw 已在该库自动执行落库 SQL） */
const changeDbName = ref('');

function addLog(text, type = 'info') {
  logs.value.push({ time: new Date().toLocaleTimeString(), text, type });
  nextTick(() => {
    const el = document.querySelector('.openclaw-logs-box');
    if (el) {
      el.scrollTop = el.scrollHeight;
    }
  });
}

/** 点击「AI 静态转动态（OpenClaw）」：先检测该页面是否有进行中的任务（页面刷新后场景），有则直接恢复进度 */
async function handleRun() {
  const page = props.page;
  if (!page || !page.id) {
    ElMessage.warning('请先保存页面后再执行');
    return;
  }
  if (running.value) {
    ElMessage.warning('技能执行进行中，请先结束或等待完成');
    return;
  }
  // 页面刷新后前端状态已丢失，但后端互斥锁与任务仍在：先探测是否有进行中任务，有则恢复进度而非重复启动
  try {
    const request = (await import('@/utils/request')).default;
    const st = await request({
      url: '/ai/openclaw/task-status',
      method: 'get',
      params: { templateId: page.id }
    });
    if (st.code === 200 && st.data && st.data.running) {
      currentTaskId.value = st.data.taskId || '';
      enterResumeMode(st.data);
      return;
    }
  } catch (e) {
    console.warn('检测进行中任务失败，按新任务处理:', e);
  }
  mode.value = 'run';
  started.value = false;
  dialogOpen.value = true;
}

/**
 * 从后端查询上次优化上下文（修改清单 + 时间，后端落盘在输出目录按页面隔离），供继续优化时展示
 */
async function loadLastContext(pageId) {
  try {
    const request = (await import('@/utils/request')).default;
    const resp = await request({
      url: '/ai/openclaw/last-context',
      method: 'get',
      params: { templateId: pageId }
    });
    if (resp.code === 200 && resp.data && resp.data.exists) {
      return resp.data;
    }
    return null;
  } catch (e) {
    console.warn('读取上次优化上下文失败:', e);
    return null;
  }
}

/** 下拉菜单命令处理：continue=继续优化，info=获取全部改造信息 */
function handleDropdownCommand(command) {
  if (command === 'continue') {
    handleContinue();
  } else if (command === 'info') {
    handleViewInfo();
  }
}

/**
 * 点击「继续优化」：读取上次优化上下文并进入继续优化弹窗（手动输入需求），
 * 同样先检测该页面是否有进行中的任务（页面刷新后场景），有则直接恢复进度
 */
async function handleContinue() {
  const page = props.page;
  if (!page || !page.id) {
    ElMessage.warning('请先保存页面后再执行');
    return;
  }
  if (running.value) {
    ElMessage.warning('技能执行进行中，请先结束或等待完成');
    return;
  }
  // 读取上次优化上下文（后端落盘在输出目录，按页面隔离）：无记录时提示先执行一次静态转动态
  const ctx = await loadLastContext(page.id);
  if (!ctx || !ctx.changeList) {
    ElMessage.warning('未找到该页面上次优化的上下文，请先执行一次「AI 静态转动态（OpenClaw）」');
    return;
  }
  lastCtxInfo.value = {
    time: ctx.time || '',
    taskId: ctx.taskId || '',
    services: Array.isArray(ctx.changeList.services) ? ctx.changeList.services : [],
    changes: Array.isArray(ctx.changeList.changes) ? ctx.changeList.changes : []
  };
  // 页面刷新后前端状态已丢失，但后端互斥锁与任务仍在：先探测是否有进行中任务，有则恢复进度而非重复启动
  try {
    const request = (await import('@/utils/request')).default;
    const st = await request({
      url: '/ai/openclaw/task-status',
      method: 'get',
      params: { templateId: page.id }
    });
    if (st.code === 200 && st.data && st.data.running) {
      currentTaskId.value = st.data.taskId || '';
      enterResumeMode(st.data);
      return;
    }
  } catch (e) {
    console.warn('检测进行中任务失败，按新任务处理:', e);
  }
  mode.value = 'continue';
  optimizeReq.value = '';
  started.value = false;
  dialogOpen.value = true;
}

/**
 * 点击「获取全部改造信息」：从后端读取该页面历次成功优化的完整修改清单
 * （数据服务清单 + 页面改造点 + 落库 SQL），弹窗按轮次展示
 */
async function handleViewInfo() {
  const page = props.page;
  if (!page || !page.id) {
    ElMessage.warning('请先保存页面后再操作');
    return;
  }
  const ctx = await loadLastContext(page.id);
  if (!ctx || !ctx.changeList) {
    ElMessage.warning('未找到该页面上次优化的改造信息，请先执行一次「AI 静态转动态（OpenClaw）」');
    return;
  }
  // 历史轮次（后端 history[0] 为最近一次）；旧版文件无 history 时回退为仅最新一轮
  const history = Array.isArray(ctx.history) && ctx.history.length
    ? ctx.history
    : [{ taskId: ctx.taskId || '', time: ctx.time || '', changeList: ctx.changeList }];
  infoData.value = {
    rounds: history.map((r) => {
      const cl = r && r.changeList;
      return {
        time: (r && r.time) || '',
        taskId: (r && r.taskId) || '',
        services: Array.isArray(cl && cl.services) ? cl.services : [],
        changes: Array.isArray(cl && cl.changes) ? cl.changes : [],
        sqlScript: (cl && cl.sqlScript) || ''
      };
    })
  };
  infoSelectedIdx.value = 0;
  infoDialogOpen.value = true;
}

/** 恢复进行中的任务进度：回放历史日志并继续接收实时进度 */
async function enterResumeMode(statusInfo) {
  started.value = true;
  running.value = true;
  dialogOpen.value = true;
  percentage.value = 5;
  progressStatus.value = '';
  statusText.value = '检测到该页面存在进行中的任务，正在恢复执行进度...';
  logs.value = [];
  userCancelled = false;
  receivedFinal = false;
  addLog(`检测到进行中的任务（taskId=${currentTaskId.value || '-'}），正在恢复执行进度...`, 'warning');
  if (statusInfo && statusInfo.lastLog) {
    addLog(`[历史] 最近进度：${statusInfo.lastLog}`, 'info');
  }
  await connectAndListen('/ai/openclaw/reconnect', {
    templateId: props.page.id,
    taskId: currentTaskId.value
  });
}

/** 点击「开始执行」：保存页面并启动技能执行（SSE 流式） */
async function handleStartExecute() {
  const page = props.page;
  if (running.value) return;
  // 继续优化模式：必须输入本次优化需求
  if (mode.value === 'continue' && !optimizeReq.value.trim()) {
    ElMessage.warning('请输入本次需要优化的需求');
    return;
  }
  try {
    await savePageSource(page);
  } catch (e) {
    ElMessage.error('保存页面失败，无法启动技能执行');
    return;
  }

  started.value = true;
  running.value = true;
  dialogOpen.value = true;
  percentage.value = 5;
  progressStatus.value = '';
  statusText.value = mode.value === 'continue'
    ? '正在启动 OpenClaw 继续优化（基于上次改造结果与本次需求完善页面）...'
    : '正在启动 OpenClaw 技能执行（按 SKILL.md 执行静态转动态）...';
  logs.value = [];
  userCancelled = false;
  receivedFinal = false;

  addLog('正在连接本机 OpenClaw 执行接口 /ai/openclaw/run...', 'info');
  const payload = {
    templateId: page.id,
    modelId: page.modelId || '',
    pageCategory: page.pageCategory || '',
    vueSource: page.vueSource || ''
  };
  // 继续优化模式：回传手动输入的需求（上次优化上下文由后端从输出目录直接读取，无需前端回传）
  if (mode.value === 'continue') {
    payload.optimizeReq = optimizeReq.value.trim();
  }
  await connectAndListen('/ai/openclaw/run', payload);
}

/**
 * 建立 SSE 连接并监听事件流（新任务 /ai/openclaw/run 与刷新恢复 /ai/openclaw/reconnect 共用）
 */
async function connectAndListen(url, payload) {
  abortController = new AbortController();
  streamReader = null;
  try {
    const response = await fetch(import.meta.env.VITE_APP_BASE_API + url, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Accept': 'text/event-stream',
        'Authorization': 'Bearer ' + getToken()
      },
      body: JSON.stringify(payload),
      signal: abortController.signal
    });

    if (!response.ok) {
      let msg = `HTTP ${response.status}`;
      try {
        const json = await response.json();
        msg = json.msg || json.message || msg;
      } catch (e) { /* ignore */ }
      throw new Error(msg);
    }

    streamReader = response.body.getReader();
    const decoder = new TextDecoder('utf-8');
    let buffer = '';

    while (true) {
      const { value, done } = await streamReader.read();
      if (done) break;
      buffer += decoder.decode(value, { stream: true });
      buffer = buffer.replace(/\r\n/g, '\n').replace(/\r/g, '\n');
      let sep;
      while ((sep = buffer.indexOf('\n\n')) >= 0) {
        const rawEvent = buffer.slice(0, sep);
        buffer = buffer.slice(sep + 2);
        const dataLines = [];
        for (const line of rawEvent.split('\n')) {
          if (line.startsWith('data:')) {
            dataLines.push(line.slice(5).replace(/^ /, ''));
          }
        }
        if (!dataLines.length) continue;
        const jsonStr = dataLines.join('\n').trim();
        if (!jsonStr) continue;
        try {
          processSkillEvent(JSON.parse(jsonStr));
        } catch (e) {
          console.error('OpenClaw 技能执行 SSE 解析失败:', e, jsonStr);
        }
      }
    }
    // 流结束但未收到最终事件：连接被提前断开（SSE 超时/代理层中断），明确提示避免“静默卡住”
    if (!receivedFinal && !userCancelled) {
      addLog('连接已断开，未收到最终执行结果（可能执行超时或服务端中断），请查看 OpenClaw 日志确认实际结果', 'warning');
      progressStatus.value = 'warning';
      statusText.value = '连接已断开，执行结果未知';
    }
  } catch (err) {
    if (err.name === 'AbortError') {
      if (userCancelled) {
        addLog('用户已结束技能执行', 'warning');
        statusText.value = '技能执行已结束';
        progressStatus.value = 'warning';
      }
    } else {
      addLog(`技能执行异常: ${err.message}`, 'error');
      progressStatus.value = 'exception';
      statusText.value = '技能执行失败';
    }
  } finally {
    running.value = false;
    abortController = null;
    streamReader = null;
  }
}

/** 手动结束技能执行 */
async function handleCancel() {
  if (!running.value) return;
  userCancelled = true;
  abortController?.abort();
  streamReader?.cancel().catch(() => {});
  // 通知后端终止任务（关闭与 OpenClaw 的上游连接，释放页面锁）
  try {
    const request = (await import('@/utils/request')).default;
    await request({
      url: '/ai/openclaw/cancel',
      method: 'post',
      data: { templateId: props.page.id, taskId: currentTaskId.value }
    });
  } catch (e) {
    console.warn('请求结束技能执行失败:', e);
  }
}

/** 处理技能执行 SSE 事件 */
function processSkillEvent(data) {
  const { type, message, payload = {} } = data;
  if (type === 'ping') return;
  if (type === 'taskCreated') {
    currentTaskId.value = payload.taskId || '';
    return;
  }
  if (type === 'progress' || type === 'info') {
    statusText.value = message || '';
    addLog(message || '', 'info');
    const m = (message || '').match(/S(\d)/i);
    if (m) {
      percentage.value = Math.min(95, Math.round((Number(m[1]) / 6) * 100));
    }
    return;
  }
  if (type === 'dataServiceSaved') {
    addLog(message || '数据服务已保存', 'success');
    return;
  }
  if (type === 'warning') {
    addLog(message || payload.reason || '警告', 'warning');
    return;
  }
  if (type === 'error') {
    receivedFinal = true;
    statusText.value = message || '技能执行失败';
    addLog(payload.message || message || '失败', 'error');
    progressStatus.value = 'exception';
    return;
  }
  if (type === 'success') {
    receivedFinal = true;
    percentage.value = 100;
    progressStatus.value = 'success';
    statusText.value = message || '技能执行完成';
    addLog(message || 'OpenClaw 静态转动态完成', 'success');
    // 展示修改清单（数据服务编码清单 + 页面改造点 + 落库 SQL 摘要）
    const changeList = payload.changeList || {};
    changeServices.value = Array.isArray(changeList.services) ? changeList.services : [];
    changeItems.value = Array.isArray(changeList.changes) ? changeList.changes : [];
    changeSqlScript.value = changeList.sqlScript || '';
    changePageId.value = payload.pageId || changeList.pageId || '';
    changeDbName.value = (changeList.dbName ? changeList.dbName + '（' + (changeList.dbAppKey || '') + '）' : changeList.dbAppKey || '');
    changeVisible.value = !!(changeServices.value.length || changeItems.value.length || changeSqlScript.value);
    // 展示执行摘要
    if (payload && payload.artifacts) {
      artifactsSummary.value = payload.artifacts.summary || '';
      artifactsVisible.value = !!artifactsSummary.value;
    }
    // 上次优化上下文由后端在成功时落盘到输出目录（按页面隔离），供下次「继续优化」直接读取
    if (payload && payload.changeList) {
      // 无需前端缓存：后端已持久化（OpenClawSkillService.saveLastContext）
    }
    // 回填调整后的页面源码并自动保存（OpenClaw 不落库，由前端保存落库；保存成功后再通知父级刷新）
    if (payload.vueSource) {
      props.page.vueSource = payload.vueSource;
      autoSaveVueSource();
    } else {
      emit('success');
    }
    return;
  }
}

/** 回填源码后自动保存页面：保存成功再 emit('success') 让父级刷新；失败则保留回填源码由用户手动保存 */
async function autoSaveVueSource() {
  addLog('已获取调整后的页面源码，正在自动保存...', 'info');
  try {
    await savePageSource(props.page);
    addLog('调整后的页面已自动保存成功', 'success');
    statusText.value = '执行完成，页面已自动保存';
    emit('success');
  } catch (e) {
    addLog(`自动保存失败，请手动点击「保存」: ${e.message || e}`, 'error');
    statusText.value = '执行完成，但自动保存失败（请手动保存）';
    progressStatus.value = 'warning';
  }
}
</script>

<style scoped>
.openclaw-convert-bar {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}

.openclaw-menu-item {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  line-height: 1.5;
}

.openclaw-menu-title {
  font-size: 14px;
  color: #303133;
}

.openclaw-menu-desc {
  font-size: 12px;
  color: #909399;
}

.openclaw-start-box {
  padding: 4px 0;
}

.openclaw-start-title {
  font-weight: bold;
  color: #303133;
  margin-bottom: 10px;
}

.openclaw-start-steps {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 4px 0;
}

.openclaw-start-step {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #606266;
  font-size: 14px;
}

.openclaw-start-icon {
  color: #67c23a;
  font-size: 16px;
}

.openclaw-lastctx-box {
  background: #f5f7fa;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 10px 12px;
  font-size: 12px;
  color: #606266;
  margin-top: 8px;
}

.openclaw-lastctx-item {
  margin-bottom: 6px;
  word-break: break-all;
}

.openclaw-lastctx-tag {
  display: inline-block;
  margin: 2px 6px 2px 0;
  padding: 1px 8px;
  background: #ecf5ff;
  color: #409eff;
  border-radius: 3px;
  font-family: 'Consolas', 'Courier New', monospace;
  font-size: 12px;
}

.openclaw-lastctx-change {
  padding-left: 12px;
  color: #909399;
  margin-top: 2px;
}

.openclaw-status-text {
  margin-top: 15px;
  font-weight: bold;
  color: #303133;
  font-size: 15px;
}

.openclaw-logs-box {
  margin-top: 15px;
  background-color: #1e1e1e;
  color: #f5f7fa;
  padding: 15px;
  border-radius: 6px;
  height: 300px;
  overflow-y: auto;
  font-family: 'Consolas', 'Courier New', monospace;
  font-size: 12px;
  line-height: 1.6;
  border: 1px solid #333;
}

.openclaw-log-line {
  margin-bottom: 4px;
  white-space: pre-wrap;
  word-break: break-all;
}

.openclaw-artifacts-box {
  margin-top: 14px;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  padding: 4px 12px;
  background: #fff;
}

.openclaw-artifacts-input textarea {
  font-family: 'Consolas', 'Courier New', monospace;
  font-size: 12px;
}

.openclaw-svc-line {
  padding: 6px 0;
  border-bottom: 1px dashed #ebeef5;
  font-size: 12px;
}

.openclaw-svc-line:last-child {
  border-bottom: none;
}

.openclaw-svc-code {
  font-weight: bold;
  color: #303133;
  margin-bottom: 2px;
}

.openclaw-svc-purpose {
  color: #606266;
  margin-bottom: 2px;
  word-break: break-all;
}

.openclaw-svc-sql {
  color: #909399;
  word-break: break-all;
  font-family: 'Consolas', 'Courier New', monospace;
  white-space: pre-wrap;
}
</style>
