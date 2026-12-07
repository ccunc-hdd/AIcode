<template>
  <div class="app-container assist-pro-wrapper">
    <div class="assist-layout animate__animated animate__fadeIn">
      <!-- 左侧：指令库与历史 (探索面板) -->
      <aside class="explore-sidebar">
        <div class="sidebar-header">
          <div class="brand">AI Workshop</div>
          <el-button type="primary" icon="Plus" circle @click="clearHistory" />
        </div>

        <el-scrollbar class="sidebar-content">
          <div class="sidebar-section">
            <div class="section-label">教学灵感库</div>
            <div class="prompt-grid">
              <div 
                v-for="(p, i) in promptList" 
                :key="i" 
                class="prompt-mini-card"
                @click="usePrompt(p)"
              >
                <div class="p-icon"><el-icon><MagicStick /></el-icon></div>
                <div class="p-text">
                  <div class="p-t">{{ p.title }}</div>
                  <div class="p-d">{{ p.desc }}</div>
                </div>
              </div>
            </div>
          </div>

          <div class="sidebar-section">
            <div class="section-label">课程小助手</div>
            <div class="tool-list">
              <div class="tool-list-item" @click="handleTool('LESSON_PLAN')">
                <el-icon><Notebook /></el-icon> 智能教案优化
              </div>
              <div class="tool-list-item" @click="handleTool('EXAM_GEN')">
                <el-icon><EditPen /></el-icon> 随堂测验命题
              </div>
              <div class="tool-list-item" @click="handleTool('KNOWLEDGE_EXTRACT')">
                <el-icon><Aim /></el-icon> 核心考点提炼
              </div>
            </div>
          </div>

          <div class="sidebar-section">
            <div class="section-label">音视频智能处理</div>
            <div class="tool-list">
              <div class="tool-list-item" @click="handleTool('VOICE_TRANS')">
                <el-icon><Microphone /></el-icon> 语音转写翻译
              </div>
              <div class="tool-list-item" @click="handleTool('SMART_TAGS')">
                <el-icon><CollectionTag /></el-icon> 智能标签提取
              </div>
              <div class="tool-list-item" @click="handleTool('VIDEO_ANNOTATION')">
                <el-icon><VideoCamera /></el-icon> 视频知识点标注
              </div>
              <div class="tool-list-item" @click="handleTool('SMART_CUT')">
                <el-icon><Scissor /></el-icon> 智能剪切
              </div>
              <div class="tool-list-item" @click="handleTool('SMART_SUBTITLES')">
                <el-icon><ChatDotSquare /></el-icon> 智能字幕生成
              </div>
              <div class="tool-list-item" @click="handleTool('PPT_PARSE')">
                <el-icon><Document /></el-icon> 演示文稿(PPT)智能解析转制
              </div>
              <div class="tool-list-item" @click="handleTool('MEDIA_EDIT')">
                <el-icon><Film /></el-icon> 音视频编辑工坊
              </div>
            </div>
          </div>
        </el-scrollbar>
      </aside>

      <!-- 右侧：沉浸式对话区 -->
      <main class="chat-main">
        <div class="chat-header">
          <div class="status-indicator">
            <span class="pulse-dot"></span>
            <span class="status-text">AI 导师已就绪</span>
          </div>
          <div class="model-badge">GPT-4 Turbo Pro</div>
        </div>

        <div class="chat-scroller" ref="chatRef">
          <div v-for="(msg, index) in chatHistory" :key="index" :class="['msg-group', msg.role]">
            <div class="msg-avatar">
              <el-avatar :size="40" :src="msg.role === 'user' ? userAvatar : assistantAvatar">
                {{ msg.role === 'user' ? 'ME' : 'AI' }}
              </el-avatar>
            </div>
            <div class="msg-body">
              <div class="msg-meta">{{ msg.role === 'user' ? '我的提问' : 'AI 教学建议' }} · {{ msg.time }}</div>
              <div class="msg-bubble shadow-sm">
                <div class="markdown-body" v-html="renderMarkdown(msg.content)"></div>
                <div class="msg-actions" v-if="msg.role === 'assistant'">
                  <el-button link icon="CopyDocument" @click="copyText(msg.content)">复制内容</el-button>
                  <el-button link icon="RefreshRight" @click="resend(msg)">重新生成</el-button>
                </div>
              </div>
            </div>
          </div>
          
          <!-- 打字加载状态 -->
          <div v-if="chatLoading" class="msg-group assistant">
            <div class="msg-avatar ai-pulse">
              <el-avatar :size="40">AI</el-avatar>
            </div>
            <div class="msg-body">
              <div class="msg-bubble loading-state">
                <span class="typing-dot"></span>
                <span class="typing-dot"></span>
                <span class="typing-dot"></span>
              </div>
            </div>
          </div>
        </div>

        <!-- 输入区域：悬浮式设计 -->
        <div class="input-container">
          <div class="input-box-wrapper glass-effect">
            <el-input
              v-model="inputMsg"
              type="textarea"
              :rows="1"
              autosize
              placeholder="描述您的教学场景或粘贴教学内容..."
              class="premium-input"
              @keyup.ctrl.enter="handleSend"
            />
            <div class="input-actions">
              <el-tooltip content="Ctrl + Enter 快捷发送">
                <el-button 
                  type="primary" 
                  :disabled="!inputMsg.trim() || chatLoading"
                  icon="Promotion" 
                  circle 
                  class="send-trigger" 
                  @click="handleSend" 
                />
              </el-tooltip>
            </div>
          </div>
          <div class="input-tips">支持 Markdown 语法，AI 已针对教学设计领域进行深度调优</div>
        </div>
      </main>
    </div>
    <MediaEditorPanel v-model="showEditor" :project-id="currentEditorProjectId" :project-name="currentEditorProject" />
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import MediaEditorPanel from './MediaEditorPanel.vue'
import { ElMessage } from 'element-plus'
import { Plus, MagicStick, Notebook, EditPen, Aim, Promotion, CopyDocument, RefreshRight, Microphone, CollectionTag, VideoCamera, Scissor, ChatDotSquare, Film, Document } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { marked } from 'marked'

const chatLoading = ref(false)
const inputMsg = ref("")
const chatRef = ref(null)
const showEditor = ref(false)
const currentEditorProject = ref('AI 智能课程编排')
const currentEditorProjectId = ref(null)
const userAvatar = 'https://api.dicebear.com/7.x/avataaars/svg?seed=Felix'
const assistantAvatar = 'https://api.dicebear.com/7.x/bottts/svg?seed=Aneka'

const chatHistory = ref([
  { 
    role: 'assistant', 
    content: '欢迎来到 AI 教学工坊！我是您的数字化导师。你可以直接输入问题，或者点击左侧的快捷工具。', 
    time: new Date().toLocaleTimeString() 
  }
])

const promptList = ref([])

function getPrompts() {
  request.get('/ai/prompt/list', { params: { status: '0' } }).then(res => {
    promptList.value = res.rows.map(item => ({
      title: item.title,
      desc: item.description,
      content: item.content
    }))
  })
}

function renderMarkdown(text) { return marked(text) }

function handleSend() {
  if (!inputMsg.value.trim() || chatLoading.value) return
  const msg = inputMsg.value; const time = new Date().toLocaleTimeString()
  chatHistory.value.push({ role: 'user', content: msg, time })
  inputMsg.value = ""; chatLoading.value = true; scrollToBottom()
  
  // 默认调用图谱问答，如果没有上下文，则作为普通问答
  request.post('/ai/assist/graph/qa', { question: msg }).then(res => {
    chatHistory.value.push({ role: 'assistant', content: res.data, time: new Date().toLocaleTimeString() })
    chatLoading.value = false; scrollToBottom()
  }).catch(() => { chatLoading.value = false })
}

function handleTool(type) {
  chatLoading.value = true
  let promise;
  const mockVideoUrl = "https://example.com/mock-video.mp4"
  const mockAudioUrl = "https://example.com/mock-audio.mp3"

  if(type === 'LESSON_PLAN') promise = request.get('/ai/assist/lesson-plan/1') // 默认节点 1
  else if(type === 'EXAM_GEN') promise = request.post('/ai/assist/exercise/generate', { nodeId: 1, count: 3 })
  else if(type === 'KNOWLEDGE_EXTRACT') promise = request.post('/ai/assist/graph/qa', { question: "请帮我提炼以下内容的考点：" })
  else if(type === 'VOICE_TRANS') promise = request.post('/ai/assist/media/voice-translate', { audioUrl: mockAudioUrl })
  else if(type === 'SMART_TAGS') promise = request.post('/ai/assist/media/smart-tags', { mediaUrl: mockVideoUrl })
  else if(type === 'VIDEO_ANNOTATION') promise = request.post('/ai/assist/media/knowledge-annotation', { videoUrl: mockVideoUrl })
  else if(type === 'SMART_CUT') promise = request.post('/ai/assist/media/smart-cut', { videoUrl: mockVideoUrl, rules: "remove silence" })
  else if(type === 'SMART_SUBTITLES') promise = request.post('/ai/assist/media/smart-subtitles', { videoUrl: mockVideoUrl })
  else if(type === 'PPT_PARSE') promise = request.post('/ai/assist/media/parse-ppt', { pptUrl: "https://example.com/mock-lesson.pptx" })
  else if(type === 'MEDIA_EDIT') {
    promise = request.post('/ai/assist/editor/projects', { projectName: '智能生成的编辑工程' }).then(res => {
      currentEditorProjectId.value = res.data.id
      currentEditorProject.value = res.data.projectName
      showEditor.value = true
      return { data: "音视频编辑工坊已为您准备就绪。请在全屏工作台中进行多轨编辑、转场添加及高清导出等操作。" }
    })
  }

  promise.then(res => {
    let reply = res.data || res.msg || '任务已提交'
    // 检查是否返回了JSON且包含任务信息
    try {
      if (typeof reply === 'string' && reply.startsWith('{')) {
        const obj = JSON.parse(reply)
        reply = obj.message + (obj.taskId ? ` (任务ID: ${obj.taskId})` : '')
      }
    } catch (e) {}
    chatHistory.value.push({ role: 'assistant', content: reply, time: new Date().toLocaleTimeString() })
    chatLoading.value = false; scrollToBottom()
  }).catch(() => { chatLoading.value = false })
}

function usePrompt(p) { inputMsg.value = p.content }
function clearHistory() { chatHistory.value = [chatHistory.value[0]]; ElMessage.info("对话已重置") }
function scrollToBottom() { nextTick(() => { if (chatRef.value) { chatRef.value.scrollTop = chatRef.value.scrollHeight } }) }
function copyText(text) { navigator.clipboard.writeText(text).then(() => ElMessage.success("内容已复制")) }
function resend(msg) { inputMsg.value = "请基于上一次的回答，提供一个更详细的版本。"; handleSend() }

onMounted(() => { 
  getPrompts()
  scrollToBottom() 
})
</script>

<style scoped>
.assist-pro-wrapper { background: #f0f2f5; height: calc(100vh - 84px); padding: 0; display: flex; overflow: hidden; }
.assist-layout { display: flex; flex: 1; width: 100%; }
.explore-sidebar { width: 320px; background: #fff; border-right: 1px solid #e5e7eb; display: flex; flex-direction: column; }
.sidebar-header { padding: 24px; display: flex; justify-content: space-between; align-items: center; }
.sidebar-header .brand { font-size: 20px; font-weight: 900; background: linear-gradient(135deg, #1e3a8a, #3b82f6); -webkit-background-clip: text; -webkit-text-fill-color: transparent; }
.sidebar-section { padding: 0 24px 30px; }
.section-label { font-size: 12px; font-weight: 700; color: #94a3b8; text-transform: uppercase; margin-bottom: 16px; letter-spacing: 0.1em; }
.prompt-grid { display: flex; flex-direction: column; gap: 12px; }
.prompt-mini-card { display: flex; gap: 12px; padding: 12px; background: #f8fafc; border: 1px solid #f1f5f9; border-radius: 12px; cursor: pointer; transition: all 0.2s; }
.prompt-mini-card:hover { border-color: #3b82f6; background: #fff; transform: translateX(5px); }
.p-icon { color: #3b82f6; font-size: 18px; }
.p-t { font-size: 13px; font-weight: 700; color: #1e293b; }
.p-d { font-size: 11px; color: #64748b; margin-top: 2px; }
.tool-list { display: flex; flex-direction: column; gap: 8px; }
.tool-list-item { padding: 12px 16px; background: #fff; border-radius: 10px; font-size: 13px; font-weight: 600; color: #475569; cursor: pointer; display: flex; align-items: center; gap: 10px; border: 1px solid transparent; }
.tool-list-item:hover { background: rgba(59, 130, 246, 0.05); color: #2563eb; border-color: rgba(59, 130, 246, 0.2); }
.chat-main { flex: 1; background: #f8fafc; display: flex; flex-direction: column; position: relative; }
.chat-header { height: 60px; padding: 0 30px; background: rgba(255, 255, 255, 0.8); backdrop-filter: blur(10px); border-bottom: 1px solid #e5e7eb; display: flex; justify-content: space-between; align-items: center; z-index: 10; }
.status-indicator { display: flex; align-items: center; gap: 8px; }
.pulse-dot { width: 8px; height: 8px; background: #10b981; border-radius: 50%; animation: pulse-anim 2s infinite; }
.status-text { font-size: 13px; font-weight: 600; color: #64748b; }
.model-badge { background: #1e293b; color: #fff; padding: 4px 10px; border-radius: 6px; font-size: 11px; font-weight: 800; }
.chat-scroller { flex: 1; overflow-y: auto; padding: 40px 15% 150px; scroll-behavior: smooth; }
.msg-group { display: flex; gap: 20px; margin-bottom: 32px; max-width: 900px; }
.msg-group.user { flex-direction: row-reverse; margin-left: auto; }
.msg-body { flex: 1; max-width: 80%; }
.msg-meta { font-size: 12px; color: #94a3b8; margin-bottom: 8px; }
.msg-group.user .msg-meta { text-align: right; }
.msg-bubble { background: #fff; padding: 16px 20px; border-radius: 18px; border-top-left-radius: 4px; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.05); font-size: 15px; line-height: 1.7; }
.msg-group.user .msg-bubble { background: #1e3a8a; color: #fff; border-top-left-radius: 18px; border-top-right-radius: 4px; }
.msg-actions { margin-top: 12px; padding-top: 12px; border-top: 1px solid #f1f5f9; display: flex; gap: 12px; }
.input-container { position: absolute; bottom: 0; left: 0; right: 0; padding: 30px 15% 40px; background: linear-gradient(to top, #f8fafc 80%, transparent); }
.input-box-wrapper { 
  background: rgba(255, 255, 255, 0.9); 
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-radius: 24px; 
  border: 1px solid rgba(255, 255, 255, 0.3); 
  padding: 8px 8px 8px 24px; 
  display: flex; 
  align-items: center; 
  box-shadow: 0 10px 25px -5px rgba(0,0,0,0.05), 0 8px 10px -6px rgba(0,0,0,0.05);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}
.input-box-wrapper:focus-within {
  background: #fff;
  box-shadow: 0 20px 25px -5px rgba(59, 130, 246, 0.1), 0 10px 10px -5px rgba(59, 130, 246, 0.04);
  border-color: rgba(59, 130, 246, 0.3);
}
.premium-input :deep(.el-textarea__inner) { 
  border: none !important; 
  background: transparent !important; 
  padding: 12px 0 !important; 
  font-size: 15px; 
  max-height: 200px; 
  box-shadow: none !important;
  resize: none;
  color: #1e293b;
}
.premium-input :deep(.el-textarea__inner::placeholder) {
  color: #94a3b8;
}
.send-trigger { 
  width: 48px; 
  height: 48px; 
  font-size: 22px; 
  border: none;
  background: linear-gradient(135deg, #3b82f6, #1d4ed8);
  box-shadow: 0 4px 12px rgba(59, 130, 246, 0.3);
  transition: all 0.3s; 
}
.send-trigger:hover:not(:disabled) { 
  transform: translateY(-2px) scale(1.05); 
  box-shadow: 0 6px 15px rgba(59, 130, 246, 0.4);
}
.send-trigger:active:not(:disabled) {
  transform: scale(0.95);
}
.input-tips { text-align: center; font-size: 11px; color: #94a3b8; margin-top: 12px; font-weight: 500; }
.loading-state { display: flex; gap: 6px; padding: 12px 20px; width: fit-content; }
.typing-dot { width: 6px; height: 6px; background: #cbd5e1; border-radius: 50%; animation: typing 1s infinite; }
.typing-dot:nth-child(2) { animation-delay: 0.2s; }
.typing-dot:nth-child(3) { animation-delay: 0.4s; }
@keyframes typing { 0%, 100% { transform: translateY(0); } 50% { transform: translateY(-4px); background: #3b82f6; } }
@keyframes pulse-anim { 0% { transform: scale(1); opacity: 1; box-shadow: 0 0 0 0 rgba(16, 185, 129, 0.4); } 70% { transform: scale(1.1); opacity: 0.8; box-shadow: 0 0 0 6px rgba(16, 185, 129, 0); } 100% { transform: scale(1); opacity: 1; } }
.ai-pulse { animation: ai-p 2s infinite ease-in-out; }
@keyframes ai-p { 0%, 100% { opacity: 1; } 50% { opacity: 0.6; } }
</style>
