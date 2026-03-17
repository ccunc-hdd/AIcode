<template>
  <el-dialog :title="title" :model-value="modelValue" @update:model-value="$emit('update:modelValue', $event)" width="600px" append-to-body @open="handleOpen">
    <el-alert v-if="alertConfig" :title="alertConfig.title" :type="alertConfig.type || 'info'" :description="alertConfig.description" :closable="false" show-icon style="margin-bottom: 15px" />
    <el-form label-position="top">
      <el-form-item>
        <template #label>
          <div style="display:flex;align-items:center;justify-content:space-between;width:100%">
            <span>提问内容</span>
            <el-button link type="primary" :icon="CopyDocument" @click="copyToClipboard(dialogState.question)">复制</el-button>
          </div>
        </template>
        <el-input v-model="dialogState.question" type="textarea" :rows="8" placeholder="正在加载提问内容..." readonly />
      </el-form-item>
      <el-form-item v-if="showResult" label="返回结果">
        <el-input v-model="dialogState.result" type="textarea" :rows="8" placeholder="等待推荐结果..." />
      </el-form-item>
    </el-form>
    <template #footer>
      <div class="dialog-footer">
        <el-button type="primary" v-if="showResult" :loading="dialogState.loading" @click="handleExecuteRecommend">执行推荐</el-button>
        <el-button type="success" :disabled="dialogState.loading" @click="handleConfirm">确 定</el-button>
        <el-button @click="$emit('update:modelValue', false)">取 消</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { reactive, getCurrentInstance } from 'vue';
import { CopyDocument } from '@element-plus/icons-vue';
import { getToken } from "@/utils/auth";
import request from '@/utils/request';

const { proxy } = getCurrentInstance();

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
  loading: false
});

/** 弹窗打开时初始化 */
function handleOpen() {
  dialogState.question = '';
  dialogState.result = '';
  dialogState.loading = false;
  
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

  dialogState.result = '';
  dialogState.loading = true;
  proxy.$modal.msgSuccess('正在执行推荐...');

  try {
    const response = await fetch(`${import.meta.env.VITE_APP_BASE_API}/ai/chat/stream`, {
      method: 'POST',
      headers: {
        'Authorization': 'Bearer ' + getToken(),
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({ content: dialogState.question })
    });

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
          const line = buffer.slice(0, lineBreakIdx).trim();
          buffer = buffer.slice(lineBreakIdx + 1);

          if (line.startsWith('data:')) {
            const content = line.slice(5).trim();
            if (content === '[DONE]') {
              proxy.$modal.msgSuccess('推荐已完成，请点击确定进行解析');
              return;
            }
            if (content) {
              fullText += content;
              dialogState.result = fullText;
            }
          }
        }

        if (done) {
          if (buffer.startsWith('data:')) {
            const content = buffer.slice(5).trim();
            if (content && content !== '[DONE]') {
              fullText += content;
              dialogState.result = fullText;
            }
          }
          proxy.$modal.msgSuccess('推荐已完成，请点击确定进行解析');
          break;
        }
      }
    } finally {
      reader.releaseLock();
    }
  } catch (err) {
    console.error('流式对话失败', err);
    proxy.$modal.msgError(err.message || '推荐执行失败');
  } finally {
    dialogState.loading = false;
  }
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
    await navigator.clipboard.writeText(text);
    proxy.$modal.msgSuccess('复制成功');
  } catch (e) {
    proxy.$modal.msgError('复制失败，请手动选中内容');
  }
}
</script>
