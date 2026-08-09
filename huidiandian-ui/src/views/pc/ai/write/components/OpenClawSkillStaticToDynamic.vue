<template>
  <div class="openclaw-convert-bar">
    <el-tooltip effect="dark" placement="top">
      <template #content>
        <div>
          调用本机 OpenClaw（龙虾）按 lowcode-static-to-dynamic SKILL.md 执行静态转动态，
          自动连接当前页面所属数据库执行数据服务落库 SQL 并清缓存，
          返回调整后的页面源码与修改清单（数据服务编码 + 页面改造点 + 落库 SQL 记录）。
          执行过程实时展示，可随时「结束执行」终止。
        </div>
      </template>
      <el-button type="success" plain icon="MagicStick" :loading="running" @click="handleRun">
        AI 静态转动态（OpenClaw）
      </el-button>
    </el-tooltip>
    <el-button v-if="running" type="danger" plain icon="CircleCloseFilled" @click="handleCancel">结束执行</el-button>

    <!-- 技能执行进度弹窗 -->
    <el-dialog :title="started ? 'AI 静态转动态（OpenClaw 执行进度）' : 'AI 静态转动态（OpenClaw）'" v-model="dialogOpen" width="700px" append-to-body
      :close-on-click-modal="false" :close-on-press-escape="false" :show-close="!running">
      <!-- 待开始确认：点击「开始执行」后进入执行流程 -->
      <div v-if="!started" class="openclaw-start-box">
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
          <el-button v-if="!started" type="success" icon="VideoPlay" @click="handleStartExecute">开始执行</el-button>
          <el-button v-if="running" type="warning" plain @click="handleCancel">结束执行</el-button>
          <el-button :disabled="running" type="primary" @click="dialogOpen = false">确 定</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, nextTick } from 'vue';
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

/** 点击「AI 静态转动态（OpenClaw）」：先弹出确认框，点击「开始执行」后才真正启动 */
function handleRun() {
  const page = props.page;
  if (!page || !page.id) {
    ElMessage.warning('请先保存页面后再执行');
    return;
  }
  if (running.value) {
    ElMessage.warning('技能执行进行中，请先结束或等待完成');
    return;
  }
  started.value = false;
  dialogOpen.value = true;
}

/** 点击「开始执行」：保存页面并启动技能执行（SSE 流式） */
async function handleStartExecute() {
  const page = props.page;
  if (running.value) return;
  try {
    await savePageSource(page);
  } catch (e) {
    ElMessage.error('保存页面失败，无法启动技能执行');
    return;
  }

  started.value = true;
  abortController = new AbortController();
  streamReader = null;
  userCancelled = false;
  running.value = true;
  dialogOpen.value = true;
  percentage.value = 5;
  progressStatus.value = '';
  statusText.value = '正在启动 OpenClaw 技能执行（按 SKILL.md 执行静态转动态）...';
  logs.value = [];

  addLog('正在连接本机 OpenClaw 执行接口 /ai/openclaw/run...', 'info');

  try {
    const response = await fetch(import.meta.env.VITE_APP_BASE_API + '/ai/openclaw/run', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Accept': 'text/event-stream',
        'Authorization': 'Bearer ' + getToken()
      },
      body: JSON.stringify({
        templateId: page.id,
        modelId: page.modelId || '',
        pageCategory: page.pageCategory || '',
        vueSource: page.vueSource || ''
      }),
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
      data: { templateId: props.page.id }
    });
  } catch (e) {
    console.warn('请求结束技能执行失败:', e);
  }
}

/** 处理技能执行 SSE 事件 */
function processSkillEvent(data) {
  const { type, message, payload = {} } = data;
  if (type === 'ping') return;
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
    statusText.value = message || '技能执行失败';
    addLog(payload.message || message || '失败', 'error');
    progressStatus.value = 'exception';
    return;
  }
  if (type === 'success') {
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
