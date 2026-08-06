<template>
  <div class="skill-convert-bar">
    <el-tooltip effect="dark" placement="top">
      <template #content>
        <div>
          按 lowcode-static-to-dynamic 技能点调用 DeepSeek，逐步完善当前页面：静态数据点分析 → 数据服务设计 → SQL 生成与校验 → 前端改造 → 落库清缓存。
          执行过程实时展示，可随时「结束执行」终止。
        </div>
      </template>
      <el-button type="success" icon="MagicStick" :loading="running" @click="handleRun">
        AI 静态转动态
      </el-button>
    </el-tooltip>
    <el-button v-if="running" type="danger" plain icon="CircleCloseFilled" @click="handleCancel">结束执行</el-button>

    <!-- 技能执行进度弹窗 -->
    <el-dialog :title="started ? 'AI 静态转动态（技能点执行进度）' : 'AI 静态转动态'" v-model="dialogOpen" width="650px" append-to-body
      :close-on-click-modal="false" :close-on-press-escape="false" :show-close="!running">
      <!-- 待开始确认：点击「开始执行」后进入执行流程 -->
      <div v-if="!started" class="skill-start-box">
        <el-alert type="info" show-icon :closable="false" style="margin-bottom: 16px;"
          title="即将按 lowcode-static-to-dynamic 技能点调用 DeepSeek，逐步完善当前页面，确认后点击「开始执行」" />
        <div class="skill-start-title">执行流程</div>
        <div class="skill-start-steps">
          <div v-for="(step, idx) in startSteps" :key="idx" class="skill-start-step">
            <el-icon class="skill-start-icon">
              <CircleCheck />
            </el-icon>
            <span>{{ idx + 1 }}、{{ step }}</span>
          </div>
        </div>
        <el-alert type="warning" show-icon :closable="false" style="margin-top: 16px;"
          title="执行过程将实时展示进度，可随时点击「结束执行」终止" />
      </div>
      <div v-else class="skill-progress-container">
        <el-alert type="warning" show-icon :closable="false" style="margin-bottom: 12px;"
          title="请勿关闭进度窗；如需终止请点击「结束执行」" />
        <el-progress :percentage="percentage" :status="progressStatus" :stroke-width="18" striped striped-flow />
        <div class="skill-status-text">{{ statusText }}</div>
        <div class="skill-logs-box">
          <div v-for="(log, idx) in logs" :key="idx" class="skill-log-line"
            :style="{ color: log.type === 'error' ? '#f56c6c' : (log.type === 'warning' ? '#e6a23c' : (log.type === 'success' ? '#67c23a' : '#abb2bf')) }">
            [{{ log.time }}] {{ log.text }}
          </div>
        </div>
        <div v-if="artifactsVisible" class="skill-artifacts-box">
          <el-collapse>
            <el-collapse-item title="数据服务落库 SQL（SKILL.md 产出物）" name="sql">
              <el-input type="textarea" :rows="8" readonly :value="artifactsSql" class="skill-sql-input" />
            </el-collapse-item>
            <el-collapse-item title="数据服务接口清单" name="services">
              <div v-for="(svc, idx) in artifactServices" :key="idx" class="skill-svc-line">
                <div class="skill-svc-code">{{ svc.code }}（{{ svc.name }}）</div>
                <div class="skill-svc-sql">{{ svc.customSql }}</div>
              </div>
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
 * 技能点执行组件（SKILL.md 独立实现 /ai/skill/run）
 *
 * 点击「AI 静态转动态」→ 先保存当前页面 → POST /ai/skill/run（SSE 流式）
 * 逐步执行：静态数据点分析 → 数据服务设计 → SQL 生成与校验 → 前端改造 → 落库保存。
 * 全程在组件内弹窗实时展示进度，可手动「结束执行」。
 *
 * @props page  父级页面表单对象（须含 id/modelId/pageCategory/vueSource），保存时整体提交
 * @emits success  技能执行成功（数据服务已落库、页面源码已更新），父级据此刷新列表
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
  '静态数据点分析：扫描当前页面静态数据来源',
  '数据服务设计：设计接口与自定义 SQL',
  'SQL 生成与校验：生成并校验落库脚本',
  '前端改造：将静态数据绑定为动态接口',
  '落库清缓存：保存数据服务并清理缓存'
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
/** 产出物（SKILL.md 十二：落库 SQL + 服务清单） */
const artifactsVisible = ref(false);
const artifactsSql = ref('');
const artifactServices = ref([]);

function addLog(text, type = 'info') {
  logs.value.push({ time: new Date().toLocaleTimeString(), text, type });
  nextTick(() => {
    const el = document.querySelector('.skill-logs-box');
    if (el) {
      el.scrollTop = el.scrollHeight;
    }
  });
}

/** 点击「AI 静态转动态」：先弹出确认框，点击「开始执行」后才真正启动 */
function handleRun() {
  const page = props.page;
  if (!page || !page.id) {
    ElMessage.warning('请先保存页面后再执行技能');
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
  statusText.value = '正在启动技能执行（按 SKILL.md 逐步完善页面）...';
  logs.value = [];

  addLog('正在连接技能执行接口 /ai/skill/run...', 'info');

  try {
    const response = await fetch(import.meta.env.VITE_APP_BASE_API + '/ai/skill/run', {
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
          console.error('技能执行 SSE 解析失败:', e, jsonStr.slice(0, 200));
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
  // 通知后端终止后台任务（释放页面锁）
  try {
    const request = (await import('@/utils/request')).default;
    await request({
      url: '/ai/skill/cancel',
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
    addLog(message || '静态转动态完成', 'success');
    // 展示 SKILL.md 十二产出物（数据服务落库 SQL + 接口清单）
    if (payload && payload.artifacts) {
      artifactsSql.value = payload.artifacts.sqlScript || '';
      artifactServices.value = Array.isArray(payload.artifacts.services) ? payload.artifacts.services : [];
      artifactsVisible.value = !!(artifactsSql.value || artifactServices.value.length);
    }
    emit('success');
    return;
  }
}
</script>

<style scoped>
.skill-convert-bar {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}

.skill-start-box {
  padding: 4px 0;
}

.skill-start-title {
  font-weight: bold;
  color: #303133;
  margin-bottom: 10px;
}

.skill-start-steps {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 4px 0;
}

.skill-start-step {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #606266;
  font-size: 14px;
}

.skill-start-icon {
  color: #67c23a;
  font-size: 16px;
}

.skill-status-text {
  margin-top: 15px;
  font-weight: bold;
  color: #303133;
  font-size: 15px;
}

.skill-logs-box {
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

.skill-log-line {
  margin-bottom: 4px;
}

.skill-artifacts-box {
  margin-top: 14px;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  padding: 4px 12px;
  background: #fff;
}

.skill-sql-input textarea {
  font-family: 'Consolas', 'Courier New', monospace;
  font-size: 12px;
}

.skill-svc-line {
  padding: 6px 0;
  border-bottom: 1px dashed #ebeef5;
  font-size: 12px;
}

.skill-svc-line:last-child {
  border-bottom: none;
}

.skill-svc-code {
  font-weight: bold;
  color: #303133;
  margin-bottom: 2px;
}

.skill-svc-sql {
  color: #909399;
  word-break: break-all;
  font-family: 'Consolas', 'Courier New', monospace;
}
</style>
