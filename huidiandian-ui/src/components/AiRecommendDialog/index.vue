<template>
  <el-dialog :title="title" :model-value="modelValue" @update:model-value="$emit('update:modelValue', $event)"
    width="600px" :fullscreen="isFullscreen" append-to-body @open="handleOpen" @closed="isFullscreen = false">
    <el-alert v-if="alertConfig" :title="alertConfig.title" :type="alertConfig.type || 'info'"
      :description="alertConfig.description" :closable="false" show-icon style="margin-bottom: 15px" />
    <el-form label-position="top">
      <el-form-item>
        <template #label>
          <div style="display:flex;align-items:center;justify-content:space-between;width:100%">
            <span>提问内容</span>
            <div style="display:flex;align-items:center;gap:4px">
              <el-button link type="primary" :icon="CopyDocument"
                @click="copyToClipboard(dialogState.question)">复制</el-button>
              <el-button link type="primary" :icon="isFullscreen ? Close : FullScreen"
                @click="isFullscreen = !isFullscreen">{{ isFullscreen ? '退出全屏' : '全屏' }}</el-button>
            </div>
          </div>
        </template>
        <el-input v-model="dialogState.question" type="textarea" :rows="isFullscreen ? 16 : 8" placeholder="正在加载提问内容..."   />
      </el-form-item>
      <el-form-item v-if="showResult" label="返回结果">
        <el-input ref="resultInputRef" v-model="dialogState.result" type="textarea" :rows="isFullscreen ? 16 : 8" placeholder="等待推荐结果..." />
      </el-form-item>
    </el-form>
    <template #footer>
      <div class="dialog-footer">
        <el-button type="warning" v-if="showResult && !dialogState.loading && dialogState.result"
          @click="handleContinueGenerate">继续编写</el-button>
        <el-button type="primary" v-if="showResult" :loading="dialogState.loading"
          @click="handleExecuteRecommend">开始编写</el-button>
        <el-button type="success" :disabled="dialogState.loading" @click="handleConfirm">确定应用</el-button>
        <el-button @click="handleCancel">取 消</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { reactive, getCurrentInstance, ref, watch, nextTick } from 'vue';
import { CopyDocument, FullScreen, Close } from '@element-plus/icons-vue';
import { getToken } from "@/utils/auth";
import request from '@/utils/request';
import { copyText } from '@/utils/huidiandian';

const { proxy } = getCurrentInstance();

const isFullscreen = ref(false);

const props = defineProps({
  modelValue: Boolean,
  title: {
    type: String,
    default: 'AI 智能推荐'
  },
  promptParams: {
    type: Object,
    default: () => ({})
  },
  showResult: {
    type: Boolean,
    default: true
  },
  alertConfig: {
    type: Object,
    default: null
  }
});

const emit = defineEmits(['update:modelValue', 'confirm']);

const dialogState = reactive({
  question: '',
  result: '',
  loading: false,
  taskId: '' // 任务ID，用于重连恢复
});

const resultInputRef = ref(null);

/** 自动滚动到底部 */
function scrollToBottom() {
  nextTick(() => {
    if (resultInputRef.value) {
      // Element Plus 的 el-input (textarea) 内部元素
      const textarea = resultInputRef.value.ref || resultInputRef.value.$el.querySelector('textarea');
      if (textarea) {
        textarea.scrollTop = textarea.scrollHeight;
      }
    }
  });
}

// 监听结果变化，自动滚动
watch(() => dialogState.result, () => {
  if (dialogState.loading) {
    scrollToBottom();
  }
});

// 用于中断流式请求的控制对象
let abortController = null;

/** 弹窗打开时初始化 */
function handleOpen() {
  isFullscreen.value = false;
  dialogState.question = '';
  dialogState.result = '';
  dialogState.loading = false;
  dialogState.taskId = ''; // 重置任务ID

  if (props.promptParams && props.promptParams.id) {
    request({
      url: '/ai/prompt/detail',
      method: 'get',
      params: props.promptParams
    }).then(res => {
      dialogState.question = res.content;
    }).catch(() => {
      proxy.$modal.msgError('获取提示词失败');
    });
  }
}

/** 执行推荐逻辑 */
async function handleExecuteRecommend() {
  if (!dialogState.question) {
    proxy.$modal.msgWarning('提问内容不能为空');
    return;
  }

  // 如果没有任务ID，说明是第一次启动
  if (!dialogState.taskId) {
    dialogState.taskId = 'task_' + Date.now() + '_' + Math.random().toString(36).substring(2, 9);
    dialogState.result = '';
  }

  await performStreamRequest(dialogState.question, dialogState.taskId);
}

/** 继续生成逻辑 */
async function handleContinueGenerate() {
  if (!dialogState.result) return;

  // 生成新的 taskId
  const newTaskId = 'task_cont_' + Date.now() + '_' + Math.random().toString(36).substring(2, 9);

  // 提取末尾 500 字符作为上下文
  const lastPart = dialogState.result.slice(-500);
  const continuationPrompt = `请接着下面的内容继续写，不要重复已有的内容：\n\n[...省略前面内容...]\n${lastPart}`;

  proxy.$modal.msgSuccess('正在请求继续生成...');
  await performStreamRequest(continuationPrompt, newTaskId, true);
}

/**
 * 从 SSE data 行提取文本片段。
 * 后端按纯文本分片推送（如 ["、国有企业、","），不能把 JSON 字符串解包：
 * JSON.parse('","') 会得到逗号，导致数组项被拼成一条。
 */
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

/** 统一的流式请求方法 */
async function performStreamRequest(content, taskId, isAppend = false) {
  dialogState.loading = true;
  const originalResult = isAppend ? dialogState.result : '';

  // 每次发起新请求前，先尝试中断上一个可能存在的请求并初始化新的控制器
  if (abortController) abortController.abort();
  abortController = new AbortController();

  try {
    const response = await fetch(`${import.meta.env.VITE_APP_BASE_API}/ai/chat/stream`, {
      method: 'POST',
      headers: {
        'Authorization': 'Bearer ' + getToken(),
        'Content-Type': 'application/json',
        'Accept': 'text/event-stream'
      },
      signal: abortController.signal,
      body: JSON.stringify({
        content: content,
        taskId: taskId
      })
    });

    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`);
    }

    const contentType = response.headers.get('content-type') || '';
    if (contentType.includes('application/json')) {
      const errJson = await response.json().catch(() => ({}));
      proxy.$modal.msgError(errJson.msg || '推荐执行失败');
      return;
    }

    const reader = response.body.getReader();
    const decoder = new TextDecoder();
    let buffer = '';
    let fullText = '';

    try {
      while (true) {
        const { value, done } = await reader.read();
        if (value) {
          const chunk = decoder.decode(value, { stream: true });
          buffer += chunk;
        }

        let lineBreakIdx;
        while ((lineBreakIdx = buffer.indexOf('\n')) >= 0) {
          const line = buffer.slice(0, lineBreakIdx).replace(/\r$/, '');
          buffer = buffer.slice(lineBreakIdx + 1);

          if (line.startsWith('data:')) {
            const content = line.slice(5);
            if (content === '[DONE]') {
              proxy.$modal.msgSuccess(isAppend ? '已继续生成完成' : '推荐已完成');
              dialogState.loading = false;
              return;
            }
            if (content !== '') {
              const chunkText = extractStreamChunkText(content);
              if (chunkText) {
                fullText += chunkText;
                dialogState.result = originalResult + fullText;
              }
            }
          }
        }

        if (done) break;
      }
    } finally {
      reader.releaseLock();
    }
  } catch (err) {
    // 如果是用户主动取消，则不抛出异常提示
    if (err.name === 'AbortError') {
      console.log('用户中止了 AI 推荐请求');
      return;
    }
    console.error('流式对话失败', err);
    if (!isAppend) {
      proxy.$modal.msgWarning('连接中断，正在尝试自动恢复...');
      setTimeout(() => performStreamRequest(content, taskId, isAppend), 1000);
    } else {
      proxy.$modal.msgError('继续生成失败');
      dialogState.loading = false;
    }
  }
}

/** 取消推荐 */
function handleCancel() {
  if (abortController) {
    abortController.abort();
    abortController = null;
  }
  dialogState.loading = false;
  emit('update:modelValue', false);
}

/** 确认结果 */
function handleConfirm() {
  if (!dialogState.result) {
    proxy.$modal.msgWarning('暂无推荐结果可确认');
    return;
  }
  emit('confirm', dialogState.result);
  emit('update:modelValue', false);
}

/** 复制文本 */
async function copyToClipboard(text) {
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
</script>
