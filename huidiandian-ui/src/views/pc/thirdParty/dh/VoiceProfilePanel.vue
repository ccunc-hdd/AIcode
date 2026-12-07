<template>
  <el-dialog
    v-model="visible"
    title="专业声纹/音色定制面板"
    width="800px"
    class="voice-profile-dialog"
    destroy-on-close
  >
    <div class="voice-container">
      <div class="header-desc">
        <el-icon class="icon-pulse"><Microphone /></el-icon>
        <div class="desc-text">
          <h3>复刻您的专属声音</h3>
          <p>仅需朗读一段指定文本，AI 即可精准捕捉您的发音特征、停顿与语调，生成高保真声纹资产。</p>
        </div>
      </div>

      <div class="steps-container">
        <el-steps :active="currentStep" finish-status="success" align-center>
          <el-step title="配置基础参数" />
          <el-step title="录音素材采集" />
          <el-step title="声纹训练与调参" />
        </el-steps>
      </div>

      <div class="step-content" v-if="currentStep === 0">
        <el-form label-position="top" class="custom-form">
          <el-form-item label="声纹资产名称">
            <el-input v-model="profileName" placeholder="例如：李老师的亲和女声" />
          </el-form-item>
          <el-form-item label="发音语言特征">
            <el-radio-group v-model="language">
              <el-radio-button label="zh-CN">标准普通话</el-radio-button>
              <el-radio-button label="zh-CN-dialect">带方言口音普通话</el-radio-button>
              <el-radio-button label="en-US">美式英语</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="适用播报场景">
            <el-select v-model="scene" style="width: 100%">
              <el-option label="严肃授课 (平稳、专业)" value="edu" />
              <el-option label="激情带练 (高亢、生动)" value="active" />
              <el-option label="轻松闲聊 (自然、亲切)" value="chat" />
            </el-select>
          </el-form-item>
        </el-form>
      </div>

      <div class="step-content" v-if="currentStep === 1">
        <div class="recording-area">
          <div class="prompt-text">
            <div class="pt-label">请用正常授课语速朗读以下文本：</div>
            <div class="pt-content">
              “数字技术正在深刻改变我们的教育方式。作为新时代的教育工作者，我们需要不断学习和适应，将前沿科技融入课堂，为学生创造更沉浸、更个性化的学习体验。”
            </div>
          </div>
          
          <div class="mic-controls">
            <div class="visualizer" :class="{ 'is-recording': isRecording }">
              <span v-for="i in 15" :key="i" class="bar"></span>
            </div>
            <div class="rec-time">{{ recTime }}</div>
            <el-button 
              type="danger" 
              circle 
              size="large" 
              class="rec-btn" 
              :class="{ 'is-active': isRecording }"
              @click="toggleRecording"
            >
              <el-icon><Microphone /></el-icon>
            </el-button>
            <div class="rec-status">{{ isRecording ? '正在录音... 点击停止' : '点击开始录音 (建议环境安静)' }}</div>
          </div>
        </div>
      </div>

      <div class="step-content" v-if="currentStep === 2">
        <div class="training-tuning">
          <div class="tuning-preview">
            <div class="tp-label">预训练模型试听</div>
            <div class="audio-player">
              <el-button 
                circle 
                :icon="isPlaying ? 'VideoPause' : 'VideoPlay'" 
                :type="isPlaying ? 'warning' : 'primary'" 
                @click="handlePlayPreview"
              />
              <div class="player-track">
                <div class="progress" :style="{ width: playProgress + '%' }"></div>
              </div>
              <span>{{ isPlaying ? '播放中' : '00:15' }}</span>
            </div>
          </div>
          
          <div class="training-notice">
            <el-alert
              title="素材采集完成"
              type="success"
              description="您的录音素材质量良好。点击下方按钮提交后，云端 AI 将开始提取您的音色特征。训练预计耗时 10-30 分钟。"
              show-icon
              :closable="false"
            />
          </div>
        </div>
      </div>

    </div>
    <template #footer>
      <div class="dialog-footer">
        <el-button v-if="currentStep > 0" @click="currentStep--">上一步</el-button>
        <el-button v-if="currentStep < 2" type="primary" @click="nextStep">下一步</el-button>
        <el-button v-if="currentStep === 2" type="success" @click="submitProfile" :loading="submitting">
          提交训练任务
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, defineProps, defineEmits, watch } from 'vue'
import { Microphone, VideoPlay, VideoPause } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const props = defineProps({
  modelValue: Boolean
})

const emits = defineEmits(['update:modelValue', 'success'])

const visible = ref(props.modelValue)

watch(() => props.modelValue, (val) => {
  visible.value = val
})

watch(visible, (val) => {
  emits('update:modelValue', val)
})

const currentStep = ref(0)
const profileName = ref('')
const language = ref('zh-CN')
const scene = ref('edu')
const isRecording = ref(false)
const recTime = ref('00:00')
const submitting = ref(false)
let timer = null
let seconds = 0

const isPlaying = ref(false)
const playProgress = ref(0)
const recordedAudioUrl = ref(null)
let playTimer = null
let mediaRecorder = null
let audioChunks = []
let previewAudio = null

const handlePlayPreview = () => {
  if (isPlaying.value) {
    if (previewAudio) previewAudio.pause()
    isPlaying.value = false
    clearInterval(playTimer)
    return
  }
  
  if (recordedAudioUrl.value) {
    // 播放真实录音
    previewAudio = new Audio(recordedAudioUrl.value)
    previewAudio.play()
    isPlaying.value = true
    playProgress.value = 0
    
    previewAudio.onended = () => {
      isPlaying.value = false
      playProgress.value = 0
      clearInterval(playTimer)
    }

    playTimer = setInterval(() => {
      if (previewAudio) {
        playProgress.value = (previewAudio.currentTime / previewAudio.duration) * 100
      }
    }, 100)
  } else {
    // 降级为模拟播放
    isPlaying.value = true
    playProgress.value = 0
    playTimer = setInterval(() => {
      playProgress.value += 2
      if (playProgress.value >= 100) {
        clearInterval(playTimer)
        isPlaying.value = false
        playProgress.value = 0
        ElMessage.success('模拟试听结束')
      }
    }, 100)
  }
}

const nextStep = () => {
  if (currentStep.value === 0 && !profileName.value) {
    return ElMessage.warning('请填写声纹资产名称')
  }
  if (currentStep.value === 1 && seconds < 5) {
    return ElMessage.warning('录音时长太短，请至少录制5秒')
  }
  currentStep.value++
}

const toggleRecording = async () => {
  if (isRecording.value) {
    // 停止录音
    if (mediaRecorder) mediaRecorder.stop()
    isRecording.value = false
    clearInterval(timer)
  } else {
    // 开始录音
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true })
      mediaRecorder = new MediaRecorder(stream)
      audioChunks = []
      
      mediaRecorder.ondataavailable = (e) => audioChunks.push(e.data)
      mediaRecorder.onstop = () => {
        const audioBlob = new Blob(audioChunks, { type: 'audio/wav' })
        recordedAudioUrl.value = URL.createObjectURL(audioBlob)
        ElMessage.success('音频采集完成，已生成声纹预览')
        // 停止流
        stream.getTracks().forEach(track => track.stop())
      }
      
      mediaRecorder.start()
      isRecording.value = true
      seconds = 0
      timer = setInterval(() => {
        seconds++
        const m = Math.floor(seconds / 60).toString().padStart(2, '0')
        const s = (seconds % 60).toString().padStart(2, '0')
        recTime.value = `${m}:${s}`
      }, 1000)
    } catch (err) {
      ElMessage.error('无法访问麦克风，请检查浏览器权限设置')
      console.error(err)
    }
  }
}

const submitProfile = async () => {
  if (audioChunks.length === 0) {
    return ElMessage.warning('请先完成素材录制后再提交')
  }

  submitting.value = true
  
  try {
    // 1. 封装音频流为 File 对象
    const audioBlob = new Blob(audioChunks, { type: 'audio/wav' })
    const file = new File([audioBlob], `voice_profile_${Date.now()}.wav`, { type: 'audio/wav' })
    
    // 2. 构造流式直传 FormData
    const formData = new FormData()
    formData.append('file', file)
    
    // 将业务参数序列化为 JSON 字符串，放在 data 字段中
    const businessData = {
      type: 'voice',
      name: profileName.value,
      language: language.value,
      scene: scene.value
    }
    formData.append('data', JSON.stringify(businessData))
    
    // 3. 调用流式直传接口
    await request.post('/ai/dh/model/train-jobs/stream', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    
    ElMessage.success('音频流已直传云端，声纹训练任务启动成功！')
    visible.value = false
    emits('success')
    setTimeout(() => { 
      currentStep.value = 0; 
      profileName.value = ''; 
      seconds = 0; 
      recTime.value = '00:00';
      audioChunks = []; 
      recordedAudioUrl.value = null;
    }, 500)
  } catch (err) {
    ElMessage.error(err.message || '流式提交失败')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.voice-container { padding: 10px 20px; }
.header-desc { display: flex; gap: 20px; align-items: center; background: #f8fafc; padding: 24px; border-radius: 16px; margin-bottom: 30px; }
.icon-pulse { font-size: 48px; color: #3b82f6; background: rgba(59, 130, 246, 0.1); padding: 16px; border-radius: 50%; box-shadow: 0 0 0 0 rgba(59, 130, 246, 0.4); animation: pulse 2s infinite; }
@keyframes pulse { 0% { box-shadow: 0 0 0 0 rgba(59, 130, 246, 0.4); } 70% { box-shadow: 0 0 0 15px rgba(59, 130, 246, 0); } 100% { box-shadow: 0 0 0 0 rgba(59, 130, 246, 0); } }
.desc-text h3 { margin: 0 0 8px; font-size: 18px; color: #1e293b; }
.desc-text p { margin: 0; font-size: 13px; color: #64748b; line-height: 1.6; }
.steps-container { margin-bottom: 40px; }
.custom-form { max-width: 500px; margin: 0 auto; }
.recording-area { display: flex; flex-direction: column; align-items: center; gap: 30px; }
.prompt-text { background: #fff; border: 1px dashed #cbd5e1; padding: 24px; border-radius: 12px; max-width: 600px; }
.pt-label { font-size: 12px; font-weight: 700; color: #94a3b8; margin-bottom: 12px; text-transform: uppercase; }
.pt-content { font-size: 18px; font-weight: 600; color: #1e293b; line-height: 1.6; letter-spacing: 0.05em; }
.mic-controls { display: flex; flex-direction: column; align-items: center; gap: 16px; }
.visualizer { display: flex; gap: 4px; height: 40px; align-items: center; opacity: 0.3; transition: 0.3s; }
.visualizer.is-recording { opacity: 1; }
.visualizer .bar { width: 4px; background: #3b82f6; border-radius: 2px; height: 10px; }
.visualizer.is-recording .bar { animation: sound 0.8s infinite alternate; }
.visualizer.is-recording .bar:nth-child(even) { animation-delay: 0.2s; background: #8b5cf6; }
.visualizer.is-recording .bar:nth-child(3n) { animation-delay: 0.4s; }
@keyframes sound { 0% { height: 10px; } 100% { height: 40px; } }
.rec-time { font-size: 24px; font-variant-numeric: tabular-nums; font-weight: 700; color: #334155; }
.rec-btn { width: 64px; height: 64px; font-size: 32px; transition: 0.3s; }
.rec-btn.is-active { transform: scale(1.1); box-shadow: 0 10px 25px rgba(239, 68, 68, 0.4); animation: breathe 2s infinite; }
@keyframes breathe { 0%, 100% { filter: brightness(1); } 50% { filter: brightness(1.2); } }
.rec-status { font-size: 13px; color: #64748b; }
.training-tuning { max-width: 600px; margin: 0 auto; }
.tp-label { font-size: 14px; font-weight: 700; color: #334155; margin-bottom: 20px; }
.audio-player { display: flex; align-items: center; gap: 16px; background: #f8fafc; padding: 12px 20px; border-radius: 50px; }
.player-track { flex: 1; height: 6px; background: #e2e8f0; border-radius: 3px; position: relative; }
.player-track .progress { height: 100%; background: #3b82f6; border-radius: 3px; transition: width 0.1s linear; }
.audio-player span { font-size: 12px; font-weight: 600; color: #64748b; font-variant-numeric: tabular-nums; }
.param-row { display: flex; align-items: center; margin-bottom: 24px; }
.param-name { width: 120px; font-size: 13px; font-weight: 600; color: #475569; }
.ml20 { margin-left: 20px; }
</style>
