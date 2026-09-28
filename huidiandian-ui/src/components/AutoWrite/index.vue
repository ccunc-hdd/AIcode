<template>
  <div class="auto-write">
    <!-- 新增模式（无数据ID）不展示：自动编写依赖已保存数据作为上下文 -->
    <div class="auto-write-btns" v-if="!readOnly && dataId">
      <template v-if="mode === 'editor'">
        <el-button size="small" type="primary" plain :icon="MagicStick" :loading="running" @click="openConfirm('editor')">自动编写</el-button>
      </template>
      <template v-else>
        <el-button size="small" type="primary" plain :icon="MagicStick" :loading="running" @click="openConfirm('summary')">编写{{ subName }}概要</el-button>
        <el-button size="small" type="success" plain :icon="MagicStick" :loading="running" @click="openConfirm('content')">编写{{ subName }}内容</el-button>
      </template>
    </div>

    <el-drawer v-model="drawerVisible" :title="drawerTitle" size="45%" append-to-body :close-on-click-modal="false" @closed="onDrawerClosed">
      <div ref="logsBoxRef" class="aw-body">
        <!-- 待确认：提示词展示与修改（editor/summary 模式；批量内容模式逐条生成，不展示） -->
        <div v-if="showPromptEditor" class="aw-prompt-box">
          <div class="aw-prompt-head">
            <span class="aw-step">提示词（可修改）</span>
            <span class="aw-time">{{ loadingPrompt ? '加载中…' : '修改后点击【开始编写】执行' }}</span>
          </div>
          <el-input v-model="promptText" type="textarea" :rows="14" resize="vertical" :disabled="loadingPrompt" placeholder="正在加载提示词…" class="aw-prompt-input" />
        </div>
        <div v-for="log in logs" :key="log.id" class="aw-log" :class="'is-' + log.type">
          <div class="aw-log-head">
            <span class="aw-step">{{ log.step }}</span>
            <span class="aw-time">{{ log.time }}</span>
          </div>
          <pre class="aw-log-content">{{ log.content }}</pre>
        </div>
        <div v-if="streamText !== ''" class="aw-log is-stream">
          <div class="aw-log-head">
            <span class="aw-step">{{ streamLabel }}</span>
            <span class="aw-time">{{ running ? '生成中…' : '生成完毕' }}</span>
          </div>
          <pre class="aw-log-content aw-stream-content">{{ streamText }}</pre>
        </div>
      </div>
      <template #footer>
        <div class="aw-footer">
          <template v-if="pendingAction">
            <el-button type="primary" :icon="MagicStick" :disabled="loadingPrompt" @click="confirmRun">开始编写</el-button>
            <el-button @click="cancelConfirm">取 消</el-button>
          </template>
          <template v-else>
            <el-button v-if="running" type="danger" plain @click="handleAbort">中止执行</el-button>
            <el-button v-if="!running && (resultText || streamText)" @click="handleCopy">复制文本</el-button>
            <el-button v-if="mode === 'editor' && resultText && !running" type="primary" @click="applyEditorResult">应用结果</el-button>
            <el-button @click="drawerVisible = false">关 闭</el-button>
          </template>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, computed, nextTick, onMounted, onUnmounted, getCurrentInstance } from 'vue';
import { MagicStick } from '@element-plus/icons-vue';
import { getToken } from '@/utils/auth';
import request from '@/utils/request';
import { copyText } from '@/utils/huidiandian';
import { getRelateFields } from '@/api/lowCode/model';
import { addModelData, updateModelData } from '@/api/lowCode/data';

const { proxy } = getCurrentInstance();

const props = defineProps({
  /** 模式：editor-富文本自动编写；relate-相关字段批量编写 */
  mode: {
    type: String,
    default: 'editor'
  },
  /** 富文本字段内容（editor 模式双向绑定） */
  modelValue: {
    type: [String, Number, Array],
    default: null
  },
  /** 字段中文名称 */
  fieldComment: {
    type: String,
    default: ''
  },
  /** 提示词ID（ai_prompt.id） */
  promptId: {
    type: [String, Number],
    default: null
  },
  /** 字段ID（sys_lc_model_column.id） */
  columnId: {
    type: [String, Number],
    default: null
  },
  /** 当前模块ID（sys_lc_model_table.id） */
  moduleId: {
    type: [String, Number],
    default: null
  },
  /** 当前数据ID */
  dataId: {
    type: [String, Number],
    default: null
  },
  /** 主表名（物理表名） */
  tableName: {
    type: String,
    default: ''
  },
  /** 字段物理名 */
  columnName: {
    type: String,
    default: ''
  },
  /** 当前表单数据（用于拼装主模块上下文） */
  formData: {
    type: Object,
    default: () => ({})
  },
  /** 是否只读 */
  readOnly: {
    type: Boolean,
    default: false
  }
});

const emit = defineEmits(['update:modelValue']);

const drawerVisible = ref(false);
const running = ref(false);
/** 待确认动作：editor/summary/content，非空时抽屉展示确认界面（不自动执行） */
const pendingAction = ref(null);
const logs = ref([]);
const streamText = ref('');
const streamLabel = ref('AI 输出');
const resultText = ref('');
const subName = ref('');
const logsBoxRef = ref(null);
const subMeta = ref(null);
/** 确认界面展示的提示词（editor/summary 模式可编辑） */
const promptText = ref('');
/** 提示词预加载中 */
const loadingPrompt = ref(false);
/** 待确认界面是否展示提示词编辑区（批量内容模式逐条生成，不展示） */
const showPromptEditor = computed(() => pendingAction.value === 'editor' || pendingAction.value === 'summary');

let logSeq = 0;
let abortController = null;
let promptReqSeq = 0;

const drawerTitle = computed(() => {
  const name = props.fieldComment || props.columnName || '自动编写';
  return props.mode === 'editor' ? `自动编写 - ${name}` : `自动编写 - ${name}（关联${subName.value}）`;
});

/** 当前时间文本 */
function nowText() {
  const d = new Date();
  const pad = n => String(n).padStart(2, '0');
  return `${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
}

/** 追加一条执行日志并滚动到底部 */
function appendLog(step, content, type = 'plain') {
  logs.value.push({
    id: ++logSeq,
    time: nowText(),
    step,
    content: String(content == null ? '' : content),
    type
  });
  scrollToBottom();
}

/** 日志区滚动到底部（滚动容器为抽屉 body） */
function scrollToBottom() {
  nextTick(() => {
    const box = logsBoxRef.value;
    if (!box) return;
    const scroller = box.closest('.el-drawer__body') || box;
    scroller.scrollTop = scroller.scrollHeight;
  });
}

/** 开始一次执行前重置状态并打开抽屉 */
function resetRun(title) {
  logs.value = [];
  streamText.value = '';
  streamLabel.value = 'AI 输出';
  resultText.value = '';
  running.value = true;
  drawerVisible.value = true;
  appendLog('开始', title, 'info');
}

/** 打开抽屉进入待确认状态：editor/summary 预加载提示词供修改，确认后才发起 AI 请求 */
async function openConfirm(action) {
  if (running.value) return;
  const name = props.fieldComment || props.columnName || '当前字段';
  if (action === 'editor' && !props.promptId) {
    proxy.$modal.msgWarning('未配置自动编写提示词，请到字段管理中点击【一键生成提示词模板】完成配置');
    return;
  }
  if (action === 'summary' && !props.promptId) {
    proxy.$modal.msgWarning('未配置【编写概要】提示词，请到字段管理中点击【一键生成提示词模板】完成配置');
    return;
  }
  pendingAction.value = action;
  logs.value = [];
  streamText.value = '';
  resultText.value = '';
  streamLabel.value = 'AI 输出';
  promptText.value = '';
  loadingPrompt.value = false;
  drawerVisible.value = true;
  const sub = subName.value || '子模块';
  if (action === 'editor') {
    appendLog('准备', `将对【${name}】执行 AI 自动编写，以当前表单其他字段内容作为上下文生成内容。`, 'info');
  } else if (action === 'summary') {
    appendLog('准备', `将为【${name}】编写【${sub}】概要数据（10 条）并自动关联到当前数据。`, 'info');
  } else {
    appendLog('准备', `将为【${name}】已关联的【${sub}】数据逐条编写富文本内容。`, 'info');
    appendLog('说明', `批量模式将逐条为每条${sub}数据生成各自的提示词后执行，无需在此预览修改。`, 'plain');
  }

  // editor/summary：预加载提示词供确认与修改；content 逐条独立生成，不预加载
  if (action === 'editor' || action === 'summary') {
    const seq = ++promptReqSeq;
    loadingPrompt.value = true;
    try {
      const text = await buildPrompt(props.promptId, props.moduleId, props.columnId, props.dataId);
      if (seq === promptReqSeq && pendingAction.value === action) {
        promptText.value = text;
        appendLog('提示词', `已加载提示词（${text.length} 字），可在提示词框中修改后执行。`, 'plain');
      }
    } catch (e) {
      if (seq === promptReqSeq && pendingAction.value === action) {
        appendLog('失败', `提示词加载失败：${(e && e.message) || '未知错误'}。点击【开始编写】将重新加载。`, 'error');
      }
    } finally {
      if (seq === promptReqSeq) {
        loadingPrompt.value = false;
      }
    }
  }
  appendLog('确认', '确认无误后，点击下方【开始编写】按钮开始执行。', 'plain');
}

/** 确认后执行对应流程（editor/summary 使用确认界面编辑后的提示词） */
function confirmRun() {
  const action = pendingAction.value;
  pendingAction.value = null;
  const providedPrompt = promptText.value;
  if (action === 'editor') handleEditorWrite(providedPrompt);
  else if (action === 'summary') handleRelateSummary(providedPrompt);
  else if (action === 'content') handleRelateContent();
}

/** 取消待确认 */
function cancelConfirm() {
  pendingAction.value = null;
  promptText.value = '';
  drawerVisible.value = false;
}

/** 抽屉关闭后清理待确认状态（执行中关闭不清理，保持运行状态） */
function onDrawerClosed() {
  if (!running.value) {
    pendingAction.value = null;
  }
  promptText.value = '';
}

/** 统一异常处理 */
function handleRunError(err) {
  if (err && err.name === 'AbortError') {
    appendLog('中止', '执行已被用户中止', 'warning');
    return;
  }
  const msg = (err && err.message) || '自动编写执行失败';
  appendLog('失败', msg, 'error');
  proxy.$modal.msgError(msg);
}

/** 中止当前执行 */
function handleAbort() {
  if (abortController) {
    abortController.abort();
    abortController = null;
  }
  running.value = false;
}

/** 复制结果文本 */
async function handleCopy() {
  const text = resultText.value || streamText.value;
  if (!text) {
    proxy.$modal.msgWarning('暂无内容可复制');
    return;
  }
  try {
    await copyText(text);
    proxy.$modal.msgSuccess('复制成功');
  } catch (e) {
    proxy.$modal.msgError('复制失败，请手动选中内容');
  }
}

/** 应用富文本生成结果 */
function applyEditorResult() {
  if (!resultText.value) return;
  emit('update:modelValue', resultText.value);
  proxy.$modal.msgSuccess('已应用生成结果，请检查后保存');
  drawerVisible.value = false;
}

/** 解析 v-model 中的子数据ID列表（兼容单值/数组/对象数组） */
function parseIds(val) {
  if (val === null || val === undefined || val === '') return [];
  const arr = Array.isArray(val) ? [...val] : String(val).split(',');
  return arr
    .map(item => (item && typeof item === 'object' ? item.id : item))
    .filter(item => item !== null && item !== undefined && item !== '');
}

/** 去除 AI 输出中的 markdown 代码围栏 */
function cleanAiText(text) {
  let t = String(text || '').trim();
  const fence = t.match(/^```[a-zA-Z]*\s*([\s\S]*?)\s*```$/);
  if (fence) {
    t = fence[1].trim();
  }
  return t;
}

/** 从 AI 输出中解析 JSON 数组（兼容对象包裹与前后缀说明文字） */
function parseJsonArray(text) {
  const t = cleanAiText(text);
  try {
    const parsed = JSON.parse(t);
    if (Array.isArray(parsed)) return parsed;
    if (parsed && typeof parsed === 'object') {
      const arr = parsed.list || parsed.data || parsed.items || parsed.records || parsed.rows;
      if (Array.isArray(arr)) return arr;
    }
  } catch (e) {
    // 继续尝试截取数组片段
  }
  const start = t.indexOf('[');
  const end = t.lastIndexOf(']');
  if (start >= 0 && end > start) {
    try {
      const arr = JSON.parse(t.slice(start, end + 1));
      if (Array.isArray(arr)) return arr;
    } catch (e) {
      // 解析失败
    }
  }
  return null;
}

/** 将 AI 返回对象的键归一到子模块字段物理名（物理名优先、中文注释兜底） */
function normalizeItemKeys(rawItem, allowedFields) {
  const result = {};
  if (!rawItem || typeof rawItem !== 'object') return result;
  const byName = {};
  const byComment = {};
  allowedFields.forEach(col => {
    byName[String(col.columnName).toLowerCase()] = col;
    if (col.columnComment) {
      byComment[String(col.columnComment).trim()] = col;
    }
  });
  Object.keys(rawItem).forEach(rawKey => {
    const key = String(rawKey).trim();
    const field = byName[key.toLowerCase()] || byComment[key];
    if (!field || field.columnName in result) return;
    const val = rawItem[rawKey];
    if (val === null || val === undefined || val === '') return;
    if (typeof val === 'object') {
      result[field.columnName] = Array.isArray(val)
        ? val.join(',')
        : (val.name || JSON.stringify(val));
    } else {
      result[field.columnName] = val;
    }
  });
  return result;
}

/** 将当前主模块表单字段内容拼装为提示词补充段（物理名=值） */
function buildMainContextText() {
  const form = props.formData || {};
  const lines = [];
  Object.keys(form).forEach(key => {
    const val = form[key];
    if (val === null || val === undefined || val === '') return;
    let text;
    if (Array.isArray(val)) {
      if (!val.length) return;
      text = val
        .map(item => (item && typeof item === 'object' ? (item.name || item.id || JSON.stringify(item)) : item))
        .join('、');
    } else if (typeof val === 'object') {
      text = val.name || JSON.stringify(val);
    } else {
      text = String(val);
    }
    if (text.trim().startsWith('<')) {
      text = text.replace(/<[^>]+>/g, ' ').replace(/\s+/g, ' ').trim();
    }
    if (!text) return;
    if (text.length > 500) {
      text = text.slice(0, 500) + '...';
    }
    lines.push(`${key}=${text}`);
  });
  if (!lines.length) return '';
  return `\n\n【当前主模块表单字段内容】\n${lines.join('\n')}`;
}

/** 获取提示词并替换上下文变量（可选追加主模块表单段） */
async function buildPrompt(promptId, moduleId, columnId, dataId) {
  const res = await request({
    url: '/ai/prompt/detail',
    method: 'get',
    params: { id: promptId, moduleId, columnId, dataId }
  });
  let prompt = res.content || '';
  if (!prompt) {
    throw new Error('提示词内容为空，请检查提示词配置');
  }
  prompt += buildMainContextText();
  return prompt;
}

/** 从 SSE data 行提取文本片段（与 AiRecommendDialog 保持一致） */
function extractStreamChunkText(rawContent) {
  const text = rawContent.trim();
  if (!text || text === '[DONE]') {
    return '';
  }
  try {
    const parsed = JSON.parse(text);
    if (parsed && typeof parsed === 'object') {
      if (parsed.content != null) {
        return String(parsed.content);
      }
      if (parsed.choices?.[0]?.delta?.content != null) {
        return String(parsed.choices[0].delta.content);
      }
      return '';
    }
  } catch (e) {
    // 非 JSON 对象，按原样追加
  }
  return text;
}

/** 流式对话请求，返回完整输出文本 */
async function streamChat(content, onChunk) {
  if (abortController) abortController.abort();
  abortController = new AbortController();
  const taskId = 'task_' + Date.now() + '_' + Math.random().toString(36).substring(2, 9);

  const response = await fetch(`${import.meta.env.VITE_APP_BASE_API}/ai/chat/stream`, {
    method: 'POST',
    headers: {
      'Authorization': 'Bearer ' + getToken(),
      'Content-Type': 'application/json',
      'Accept': 'text/event-stream'
    },
    signal: abortController.signal,
    body: JSON.stringify({ content, taskId })
  });

  if (!response.ok) {
    throw new Error(`AI 服务请求失败（HTTP ${response.status}）`);
  }
  const contentType = response.headers.get('content-type') || '';
  if (contentType.includes('application/json')) {
    const errJson = await response.json().catch(() => ({}));
    throw new Error(errJson.msg || 'AI 服务执行失败');
  }

  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = '';
  let fullText = '';
  try {
    while (true) {
      const { value, done } = await reader.read();
      if (value) {
        buffer += decoder.decode(value, { stream: true });
      }
      let lineBreakIdx;
      while ((lineBreakIdx = buffer.indexOf('\n')) >= 0) {
        const line = buffer.slice(0, lineBreakIdx).replace(/\r$/, '');
        buffer = buffer.slice(lineBreakIdx + 1);
        if (line.startsWith('data:')) {
          const raw = line.slice(5);
          if (raw === '[DONE]') {
            return fullText;
          }
          if (raw !== '') {
            const chunkText = extractStreamChunkText(raw);
            if (chunkText) {
              fullText += chunkText;
              if (onChunk) onChunk(chunkText, fullText);
            }
          }
        }
      }
      if (done) break;
    }
  } finally {
    try {
      reader.releaseLock();
    } catch (e) {
      // 忽略释放异常
    }
  }
  return fullText;
}

/** 加载子模块元数据（子表名、子模块名称、字段列表），带组件内缓存 */
async function loadSubMeta() {
  if (subMeta.value) return subMeta.value;
  const res = await getRelateFields(props.tableName);
  const list = (res && res.data) || [];
  const item = list.find(x => x.columnName === props.columnName);
  if (!item) {
    throw new Error(`未找到相关字段【${props.fieldComment || props.columnName}】的子模块配置`);
  }
  const subColumns = (item.subColumns || []).filter(c => c.columnName);
  const relateTable = String((item.fieldConfig && item.fieldConfig.relate) || item.relate || '')
    .split(',')[0]
    .trim();
  if (!relateTable) {
    throw new Error(`相关字段【${props.fieldComment || props.columnName}】未配置关联子表`);
  }
  subMeta.value = {
    subColumns,
    relateTable,
    subTableId: (item.fieldConfig && item.fieldConfig.relateTableId) || null,
    name: item.subModuleName || props.fieldComment || '子模块'
  };
  subName.value = subMeta.value.name;
  return subMeta.value;
}

/** 校验数据ID后返回 */
function requireDataId() {
  if (!props.dataId) {
    proxy.$modal.msgWarning('请先保存当前数据，再使用自动编写');
    return false;
  }
  return true;
}

/** 富文本自动编写：获取提示词 → 流式生成 → 应用结果 */
async function handleEditorWrite(providedPrompt) {
  if (running.value) return;
  if (!props.promptId) {
    proxy.$modal.msgWarning('未配置自动编写提示词，请到字段管理中点击【一键生成提示词模板】完成配置');
    return;
  }
  if (!requireDataId()) return;

  resetRun(`开始自动编写【${props.fieldComment || props.columnName}】`);
  try {
    let prompt = String(providedPrompt || '').trim();
    if (prompt) {
      appendLog('提示词', `使用确认后的提示词（${prompt.length} 字）：\n${prompt}`);
    } else {
      appendLog('提示词', '正在获取提示词模板并替换上下文变量...');
      prompt = await buildPrompt(props.promptId, props.moduleId, props.columnId, props.dataId);
      appendLog('提示词', `已生成提示词（${prompt.length} 字）：\n${prompt}`);
    }
    streamLabel.value = 'AI 输出';
    const text = await streamChat(prompt, chunk => {
      streamText.value += chunk;
      scrollToBottom();
    });
    resultText.value = cleanAiText(text);
    if (!resultText.value) {
      throw new Error('AI 输出内容为空，请重试');
    }
    appendLog('完成', `AI 已编写完成（${resultText.value.length} 字），点击下方【应用结果】写入字段。`, 'success');
  } catch (err) {
    handleRunError(err);
  } finally {
    running.value = false;
  }
}

/** 编写子模块概要：生成 N 条子模块数据（非富文本字段）并自动关联 */
async function handleRelateSummary(providedPrompt) {
  if (running.value) return;
  if (!props.promptId) {
    proxy.$modal.msgWarning('未配置【编写概要】提示词，请到字段管理中点击【一键生成提示词模板】完成配置');
    return;
  }
  if (!requireDataId()) return;

  resetRun(`开始编写【${props.fieldComment || props.columnName}】概要`);
  try {
    const meta = await loadSubMeta();
    appendLog('子模块', `关联子模块：${meta.name}（${meta.relateTable}），业务字段 ${meta.subColumns.length} 个`, 'info');

    const writableFields = meta.subColumns.filter(c => c.componentType !== 'editor');
    let prompt = String(providedPrompt || '').trim();
    if (prompt) {
      appendLog('提示词', `使用确认后的提示词（${prompt.length} 字）：\n${prompt}`);
    } else {
      appendLog('提示词', '正在获取"编写概要"提示词并替换上下文变量...');
      prompt = await buildPrompt(props.promptId, props.moduleId, props.columnId, props.dataId);
      appendLog('提示词', `已生成提示词（${prompt.length} 字）：\n${prompt}`);
    }

    streamLabel.value = 'AI 输出（概要 JSON）';
    const text = await streamChat(prompt, chunk => {
      streamText.value += chunk;
      scrollToBottom();
    });

    const arr = parseJsonArray(text);
    if (!arr || !arr.length) {
      throw new Error('未能从 AI 输出中解析出数据数组，请检查提示词输出要求或重试');
    }
    appendLog('解析', `成功解析 ${arr.length} 条数据，开始逐条写入...`, 'info');

    const newIds = [];
    for (let i = 0; i < arr.length; i++) {
      const item = normalizeItemKeys(arr[i], writableFields);
      if (!Object.keys(item).length) {
        appendLog(`写入 ${i + 1}/${arr.length}`, '未匹配到任何子模块字段，已跳过', 'warning');
        continue;
      }
      try {
        const res = await addModelData(meta.relateTable, item);
        const newId = res.data ? (res.data.id ?? res.data) : null;
        if (res.code === 200 && newId) {
          newIds.push(newId);
          appendLog(`写入 ${i + 1}/${arr.length}`, `成功，ID=${newId}\n字段：${Object.keys(item).join('、')}`, 'success');
        } else {
          appendLog(`写入 ${i + 1}/${arr.length}`, `失败：${res.msg || '未知错误'}`, 'error');
        }
      } catch (e) {
        appendLog(`写入 ${i + 1}/${arr.length}`, `失败：${e.message || '请求异常'}`, 'error');
      }
    }

    if (!newIds.length) {
      throw new Error('没有成功写入任何子模块数据');
    }

    appendLog('关联', `正在将 ${newIds.length} 条数据关联到当前主模块...`);
    const bindRes = await request({
      url: '/lowCode/data/relations/bind',
      method: 'post',
      data: {
        mainTable: props.tableName,
        mainId: props.dataId,
        fieldName: props.columnName,
        relateTable: meta.relateTable,
        relateIds: newIds
      }
    });
    if (bindRes.code !== 200) {
      throw new Error(bindRes.msg || '关联绑定失败');
    }

    const merged = [...new Set(parseIds(props.modelValue).concat(newIds).map(String))];
    emit('update:modelValue', merged);
    appendLog('完成', `已生成并关联 ${newIds.length} 条${meta.name}数据，当前共 ${merged.length} 条。`, 'success');
    proxy.$modal.msgSuccess(`已生成并关联 ${newIds.length} 条${meta.name}数据`);
  } catch (err) {
    handleRunError(err);
  } finally {
    running.value = false;
  }
}

/** 编写子模块内容：逐条为子模块数据的富文本字段执行自动编写 */
async function handleRelateContent() {
  if (running.value) return;
  if (!requireDataId()) return;

  resetRun(`开始为【${props.fieldComment || props.columnName}】的子模块数据批量编写内容`);
  try {
    const meta = await loadSubMeta();
    const editorField = meta.subColumns.find(
      c => c.componentType === 'editor' && Number(c.autoWrite) === 1 && c.autoWritePromptId
    );
    if (!editorField) {
      throw new Error(`子模块【${meta.name}】未配置启用【自动编写】的富文本字段，请先在其字段管理中配置`);
    }
    appendLog('子模块', `子模块：${meta.name}，自动编写字段：${editorField.columnComment}（${editorField.columnName}）`, 'info');

    const ids = parseIds(props.modelValue);
    if (!ids.length) {
      throw new Error(`当前主模块尚未关联${meta.name}数据，请先执行【编写${meta.name}概要】或手动关联`);
    }
    appendLog('数据', `待编写 ${ids.length} 条子模块数据`, 'info');

    let successCount = 0;
    for (let i = 0; i < ids.length; i++) {
      const subId = ids[i];
      const step = `第 ${i + 1}/${ids.length} 条`;
      appendLog(step, `正在为子数据 ID=${subId} 编写【${editorField.columnComment}】...`);
      try {
        if (!meta.subTableId) {
          appendLog(step, '子模块未找到模型ID，上下文变量可能不完整', 'warning');
        }
        const prompt = await buildPrompt(editorField.autoWritePromptId, meta.subTableId, editorField.id, subId);
        appendLog(step, `提示词已生成（${prompt.length} 字），开始 AI 编写...`);
        streamLabel.value = `${step} AI 输出`;
        streamText.value = '';
        const text = await streamChat(prompt, chunk => {
          streamText.value += chunk;
          scrollToBottom();
        });
        const fieldContent = cleanAiText(text);
        if (!fieldContent) {
          throw new Error('AI 输出内容为空');
        }
        const updRes = await updateModelData(meta.relateTable, subId, { [editorField.columnName]: fieldContent });
        if (updRes.code !== 200) {
          throw new Error(updRes.msg || '保存失败');
        }
        successCount++;
        appendLog(step, `编写成功（${fieldContent.length} 字），已保存到【${editorField.columnComment}】`, 'success');
      } catch (e) {
        if (e && e.name === 'AbortError') {
          appendLog(step, '已被用户中止', 'warning');
          throw e;
        }
        appendLog(step, `失败：${(e && e.message) || '请求异常'}`, 'error');
      }
    }

    appendLog('完成', `批量编写完成：成功 ${successCount}/${ids.length} 条`, successCount === ids.length ? 'success' : 'warning');
    if (successCount > 0) {
      window.dispatchEvent(new CustomEvent('lc-auto-write-updated', {
        detail: {
          tableName: props.tableName,
          columnName: props.columnName,
          relateTable: meta.relateTable
        }
      }));
      proxy.$modal.msgSuccess(`批量编写完成：成功 ${successCount}/${ids.length} 条`);
    }
  } catch (err) {
    handleRunError(err);
  } finally {
    running.value = false;
  }
}

onMounted(() => {
  if (props.mode === 'relate' && !props.readOnly && props.dataId) {
    loadSubMeta().catch(() => {
      // 加载失败时静默处理，点击按钮时再提示
    });
  }
});

onUnmounted(() => {
  if (abortController) {
    abortController.abort();
    abortController = null;
  }
});
</script>

<style scoped lang="scss">
.auto-write-btns {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.aw-prompt-box {
  border: 1px solid #d4e6fb;
  border-radius: 6px;
  background: #f8fbff;
  padding: 8px 10px;
}

.aw-prompt-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
  font-size: 12px;
}

.aw-prompt-input {
  :deep(.el-textarea__inner) {
    font-size: 12px;
    line-height: 1.6;
  }
}

.aw-body {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.aw-log {
  border: 1px solid #ebeef5;
  border-radius: 6px;
  background: #fafbfc;
  padding: 8px 10px;

  &.is-success {
    border-color: #d1f0d8;
    background: #f4fdf6;
  }

  &.is-error {
    border-color: #fbd3d3;
    background: #fef5f5;
  }

  &.is-warning {
    border-color: #fbe6c8;
    background: #fefaf3;
  }

  &.is-info {
    border-color: #d4e6fb;
    background: #f5faff;
  }

  &.is-stream {
    border-color: #d4e6fb;
    background: #f8fbff;
  }
}

.aw-log-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
  font-size: 12px;
}

.aw-step {
  font-weight: 600;
  color: #303133;
}

.aw-time {
  color: #a0a4ab;
}

.aw-log-content {
  margin: 0;
  font-size: 12px;
  line-height: 1.6;
  color: #606266;
  white-space: pre-wrap;
  word-break: break-all;
  font-family: inherit;
  max-height: 200px;
  overflow-y: auto;
}

.aw-stream-content {
  max-height: 320px;
  overflow-y: auto;
}

.aw-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>