<template>
    <!-- 右侧动态内容执行日志弹窗 -->
    <el-dialog 
        v-model="batchDialogVisible" 
        title="批量执行进度" 
        width="50%" 
        append-to-body
        :modal="false"
        class="batch-exec-log-dialog" 
        :draggable="false" 
        @closed="clearExecuteLog()"
    >
        <!-- 滚动容器添加ref，方便JS获取DOM -->
        <div ref="logContainer" class="execute-log-container" style="max-height: 75vh; overflow-y: auto; padding: 10px;">
            <!-- 多个独立流式输入框：每次请求生成一个 -->
            <div v-for="(item, idx) in aiStreamList" :key="idx" style="margin-bottom: 16px; padding: 12px; background: #f7f8fa; border: 1px solid #dcdfe6; border-radius: 6px;">
                <label style="font-weight: 600; font-size: 14px; color: #303133; display: block; margin-bottom: 8px;">
                    {{ item.title }}
                </label>
                <el-input type="textarea" :rows="12" v-model="item.content" readonly style="font-size: 13px; font-family: monospace;"></el-input>
            </div>
            <div class="exec-log-unified-list" style="padding: 0;">
                <div v-for="(item, index) in execLogList" :key="index" class="log-item"
                        :class="{
      'step-item': item.type === 'step',
      'content-item': item.type === 'content',
      'success': item.status === 'success' || item.contentType === 'success',
      'error': item.status === 'error' || item.contentType === 'error',
      'running': item.status === 'running'
    }"
                        style="margin: 6px 0; padding: 8px; border-radius: 4px;"
                >
                    <!-- 步骤项渲染 -->
                    <div v-if="item.type === 'step'" style="display: flex; align-items: center;">
      <span class="step-icon mr-2">
        <i v-if="item.status === 'success'" class="el-icon-success" style="color: #67c23a;"></i>
        <i v-if="item.status === 'error'" class="el-icon-error" style="color: #f56c6c;"></i>
        <i v-if="item.status === 'running'" class="el-icon-loading" style="color: #409eff;"></i>
        <span v-if="!item.status">-</span>
      </span>
                        <span class="step-text" style="font-size: 14px;">{{ item.text }}</span>
                    </div>

                    <!-- 内容项渲染 -->
                    <div v-if="item.type === 'content'" style="margin-left: 20px;">
                        <label style="font-weight: 600; font-size: 14px; color: #303133; display: block; margin-bottom: 4px;">{{ item.label }}：</label>
                        <div v-if="item.content.length <= 100 && item.contentType !== 'json'" style="padding: 6px; background: #f8f9fa; border-radius: 4px; font-size: 14px;">
                            {{ item.content }}
                        </div>
                        <el-input
                                v-else
                                type="textarea"
                                :rows="Math.min(Math.ceil(item.content.length / 50), 10)"
                                v-model="item.content"
                                readonly
                                style="margin: 0; font-size: 14px;"
                                :class="{ 'error-textarea': item.contentType === 'error' }"
                        ></el-input>
                    </div>
                </div>
            </div>
        </div>
        <!-- 弹窗底部按钮 -->
        <template #footer>
            <div class="dialog-footer">
                <el-button @click="batchDialogVisible = false">关闭</el-button>
                <el-button @click="clearExecuteLog()">清空日志</el-button>
            </div>
        </template>
    </el-dialog>
</template>

<script setup>
import { ref, getCurrentInstance } from 'vue';
import { getToken } from "@/utils/auth";
import request from '@/utils/request';

const { proxy } = getCurrentInstance();

// 批量执行相关状态
const batchDialogVisible = ref(false);
const execLogList = ref([]);
const streamContentTimer = ref(null);
const eventSource = ref(null);
const processedContent = ref('');
const executeText = ref('');
const aiStreamList = ref([]);
const batchTaskStatus = ref('idle');
const batchCurrentIndex = ref(0);
const batchTaskList = ref([]);

/** 滚动到底部 */
function scrollToBottom() {
    setTimeout(() => {
        const container = document.querySelector('.execute-log-container');
        if (container) {
            container.scrollTo({
                top: container.scrollHeight,
                behavior: 'smooth'
            });
        }
    }, 100);
}

/** 清空日志 */
function clearExecuteLog() {
    execLogList.value = [];
    aiStreamList.value = [];
    if (streamContentTimer.value) {
        clearInterval(streamContentTimer.value);
        streamContentTimer.value = null;
    }
}

/** 添加执行步骤 */
function addExecuteStep(text, status = '') {
    execLogList.value.push({
        type: 'step',
        text: text,
        status: status
    });
    scrollToBottom();
}

/** 添加/更新动态内容项 */
function addOrUpdateDynamicContent(label, content, contentType = 'normal') {
    const existingIndex = execLogList.value.findIndex(item => item.type === 'content' && item.label === label);
    if (existingIndex > -1) {
        execLogList.value[existingIndex].content = content || '无数据';
        execLogList.value[existingIndex].contentType = contentType;
    } else {
        execLogList.value.push({
            type: 'content',
            label: label,
            content: content || '无数据',
            contentType: contentType
        });
    }
    scrollToBottom();
}

/** 模拟流式内容 */
async function simulateStreamContent(label, fullContent) {
    addOrUpdateDynamicContent(label, '', 'json');
    let currentContent = '';
    let index = 0;
    const stepLength = 20;
    if (streamContentTimer.value) clearInterval(streamContentTimer.value);
    
    return new Promise((resolve) => {
        streamContentTimer.value = setInterval(() => {
            if (index >= fullContent.length) {
                clearInterval(streamContentTimer.value);
                streamContentTimer.value = null;
                addExecuteStep(label + `加载完成`, 'success');
                resolve();
                return;
            }
            currentContent += fullContent.substring(index, index + stepLength);
            index += stepLength;
            addOrUpdateDynamicContent(label, currentContent, 'json');
        }, 100);
    });
}

/** 初始化SSE流式请求（已废弃，保留兼容） */
async function initEmit(type, content) {
    // 此方法已不再使用，统一使用 chatgptMsg 方法
    console.warn('initEmit 已废弃，请使用 chatgptMsg');
    return await chatgptMsg(content);
}

/** 获取AI内容（使用系统现有接口） */
async function chatgptMsg(content) {
    addExecuteStep('开始调用AI接口', 'running');
    
    const taskId = "task-batch-" + Date.now() + "_" + Math.random().toString(36).substr(2, 8);
    
    try {
        // 使用fetch调用流式接口
        const baseURL = import.meta.env.VITE_APP_BASE_API || '';
        const response = await fetch(baseURL + '/ai/chat/stream', {
            method: 'POST',
            headers: {
                'Authorization': 'Bearer ' + getToken(),
                'Content-Type': 'application/json',
                'Accept': 'text/event-stream'
            },
            body: JSON.stringify({
                content: content,
                taskId: taskId
            })
        });
        
        if (!response.ok) {
            throw new Error(`HTTP error! status: ${response.status}`);
        }
        
        // 检查是否为JSON错误响应
        const cType = response.headers.get('content-type') || '';
        if (cType.includes('application/json')) {
            const errJson = await response.json().catch(() => ({}));
            throw new Error(errJson.msg || 'AI接口调用失败');
        }
        
        // 读取流式响应
        const reader = response.body.getReader();
        const decoder = new TextDecoder();
        let buffer = '';
        let fullText = '';
        
        while (true) {
            const { value, done } = await reader.read();
            if (value) {
                buffer += decoder.decode(value, { stream: true });
            }
            
            // 按SSE事件分隔符（\n\n）处理完整事件块
            let eventEndIdx;
            while ((eventEndIdx = buffer.indexOf('\n\n')) >= 0) {
                const eventBlock = buffer.slice(0, eventEndIdx);
                buffer = buffer.slice(eventEndIdx + 2);
                
                // 提取事件块的 data: 内容 - 累加所有data行
                const dataParts = [];
                const lines = eventBlock.split('\n');
                for (const line of lines) {
                    const trimmed = line.replace(/\r$/, '');
                    if (trimmed.startsWith('data:')) {
                        dataParts.push(trimmed.slice(5));
                    }
                }
                const eventData = dataParts.join('\n');
                
                if (eventData === '[DONE]') {
                    // 流式传输完成
                    addExecuteStep('AI接口调用完成', 'success');
                    addExecuteStep('开始处理AI返回内容', 'running');
                    
                    // 只清理 ``` 标记，保留换行符
                    const cleanedText = fullText.replace(/```[\w]*\n?/g, '').trim();
                    return cleanedText;
                }
                
                if (eventData !== '') {
                    try {
                        // 尝试解析JSON格式（当前系统格式）
                        const jsonObj = JSON.parse(eventData);
                        fullText += jsonObj.content || eventData;
                    } catch (e) {
                        // 如果不是JSON，尝试base64解码（旧系统格式）
                        try {
                            const decoded = decodeURIComponent(escape(atob(eventData)));
                            fullText += decoded.replace(/```/g, '');
                        } catch (e2) {
                            // 都不是，直接追加（保留换行符）
                            fullText += eventData;
                        }
                    }
                }
            }
            
            if (done) break;
        }
        
        // 如果没有[DONE]标记，直接返回累积的内容
        addExecuteStep('AI接口调用完成', 'success');
        addExecuteStep('开始处理AI返回内容', 'running');
        const cleanedText = fullText.replace(/```[\w]*\n?/g, '').trim();
        return cleanedText;
        
    } catch (error) {
        addExecuteStep(`接口调用失败: ${error.message}`, 'error');
        addOrUpdateDynamicContent('接口错误信息', error.message, 'error');
        console.error('AI接口调用失败:', error);
        return '';
    }
}

/** 暂停阻塞等待 */
async function waitIfPaused() {
    while (batchTaskStatus.value === 'paused') {
        await new Promise(r => setTimeout(r, 200));
    }
    if (batchTaskStatus.value === 'stopped') {
        throw new Error('任务已终止');
    }
}

// 导出给外部使用
defineExpose({
    batchDialogVisible,
    execLogList,
    aiStreamList,
    batchTaskStatus,
    batchCurrentIndex,
    batchTaskList,
    addExecuteStep,
    addOrUpdateDynamicContent,
    clearExecuteLog,
    scrollToBottom,
    initEmit,
    chatgptMsg,
    waitIfPaused,
    simulateStreamContent
});
</script>

<style scoped>
.batch-exec-log-dialog :deep(.el-dialog__wrapper) {
    z-index: 9999 !important;
}

.batch-exec-log-dialog :deep(.el-dialog) {
    margin: 0 !important;
    width: 100% !important;
}

.execute-log-container::-webkit-scrollbar {
    width: 6px;
}

.execute-log-container::-webkit-scrollbar-thumb {
    background-color: #ddd;
    border-radius: 3px;
}

.execute-log-container::-webkit-scrollbar-track {
    background-color: #f8f9fa;
}

.log-item.step-item.success {
    color: #67c23a;
    background-color: #f0f9eb;
}

.log-item.step-item.error {
    color: #f56c6c;
    background-color: #fef0f0;
}

.log-item.step-item.running {
    color: #409eff;
    background-color: #ecf5ff;
}

.log-item.content-item.error {
    background-color: #fef0f0;
}

.log-item.content-item.error :deep(.el-input__inner) {
    border-color: #f56c6c;
    background-color: #fef0f0;
    color: #f56c6c;
}
</style>
