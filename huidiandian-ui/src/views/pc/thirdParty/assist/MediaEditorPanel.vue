<template>
  <el-dialog
    v-model="visible"
    title="AI 音视频编辑工坊"
    fullscreen
    :show-close="false"
    class="media-editor-dialog"
    destroy-on-close
  >
    <template #header="{ close }">
      <div class="editor-header">
        <div class="header-left">
          <div class="brand-logo">
            <el-icon><Film /></el-icon> AI 智剪工坊
          </div>
          <el-divider direction="vertical" />
          <div class="project-info">
            <span class="project-name">{{ projectName }}</span>
            <el-tag size="small" type="success" effect="dark" class="status-tag">自动保存已开启</el-tag>
          </div>
        </div>
        <div class="header-right">
          <el-button type="primary" plain @click="handleAiAssist"><el-icon><MagicStick /></el-icon> AI 一键成片</el-button>
          <el-button type="primary" @click="handleExport"><el-icon><Download /></el-icon> 导出高清视频</el-button>
          <el-button @click="closeEditor" circle icon="Close"></el-button>
        </div>
      </div>
    </template>

    <div class="editor-container">
      <!-- 上半部分：素材与预览 -->
      <div class="editor-top">
        <!-- 左侧：素材库 -->
        <div class="assets-panel">
          <div class="panel-title">项目素材库</div>
          <el-tabs v-model="activeAssetTab" class="asset-tabs">
            <el-tab-pane label="本地素材" name="local">
              <div class="asset-grid">
                <div v-for="i in 6" :key="i" class="asset-item" draggable="true" @dragstart="onDragStart($event, i)">
                  <div class="asset-thumb">
                    <el-icon><VideoCamera /></el-icon>
                    <span class="duration">00:{{ 10 + i }}</span>
                  </div>
                  <div class="asset-name">片段_{{ i }}.mp4</div>
                </div>
                <div class="asset-add">
                  <el-icon><Plus /></el-icon>
                  <div>导入素材</div>
                </div>
              </div>
            </el-tab-pane>
            <el-tab-pane label="AI 提取" name="ai">
              <div class="empty-state">
                <el-icon><Aim /></el-icon>
                <p>暂无提取的精彩片段</p>
                <el-button size="small" plain>从原片提取</el-button>
              </div>
            </el-tab-pane>
          </el-tabs>
        </div>

        <!-- 中间：预览区 -->
        <div class="preview-panel">
          <div class="player-wrapper">
            <div class="player-screen">
              <div class="player-placeholder">
                <el-icon><CaretRight /></el-icon>
                <span>预览区</span>
              </div>
              <div class="player-subtitle" v-if="currentSubtitle">{{ currentSubtitle }}</div>
            </div>
            <div class="player-controls">
              <div class="time-display">{{ currentTime }} / {{ totalTime }}</div>
              <div class="control-btns">
                <el-button link icon="VideoPause" v-if="isPlaying" @click="isPlaying = false" />
                <el-button link icon="VideoPlay" v-else @click="isPlaying = true" />
              </div>
              <div class="zoom-controls">
                <el-icon><Monitor /></el-icon>
              </div>
            </div>
          </div>
        </div>

        <!-- 右侧：属性面板 / AI 助手 -->
        <div class="property-panel">
          <div class="panel-title">属性与 AI 处理</div>
          <el-collapse v-model="activePropTab">
            <el-collapse-item title="智能字幕生成" name="1">
              <p class="prop-desc">一键将音频转换为精准字幕，并支持中英双语同步翻译。</p>
              <el-button type="primary" class="full-width-btn" @click="generateSubtitle" :loading="subLoading">
                开始识别生成
              </el-button>
            </el-collapse-item>
            <el-collapse-item title="智能去口水音" name="2">
              <p class="prop-desc">自动检测并剔除视频中的停顿、嗯啊等冗余语气词。</p>
              <el-button type="success" plain class="full-width-btn">一键净化</el-button>
            </el-collapse-item>
            <el-collapse-item title="视觉与特效" name="3">
              <div class="prop-row">
                <span>画面滤镜</span>
                <el-select size="small" style="width: 120px">
                  <el-option label="原画" value="0" />
                  <el-option label="电影感" value="1" />
                  <el-option label="清晰增强" value="2" />
                </el-select>
              </div>
            </el-collapse-item>
          </el-collapse>
        </div>
      </div>

      <!-- 下半部分：多轨时间线 -->
      <div class="editor-bottom">
        <div class="timeline-toolbar">
          <div class="tb-left">
            <el-button link icon="Scissor">分割</el-button>
            <el-button link icon="Delete">删除</el-button>
            <el-button link icon="CopyDocument">复制</el-button>
          </div>
          <div class="tb-right">
            <span>时间轴缩放</span>
            <el-slider v-model="scale" :min="1" :max="100" style="width: 100px; margin-left: 10px;" />
          </div>
        </div>
        
        <div class="timeline-area">
          <div class="track-headers">
            <div class="track-header" v-for="(track, idx) in tracks" :key="idx">
              <el-icon v-if="track.type === 'video'"><VideoCamera /></el-icon>
              <el-icon v-if="track.type === 'audio'"><Microphone /></el-icon>
              <el-icon v-if="track.type === 'text'"><ChatDotSquare /></el-icon>
              <span>{{ track.name }}</span>
            </div>
          </div>
          <div class="track-content" @dragover.prevent @drop="onDrop">
            <!-- 时间标尺 -->
            <div class="ruler">
              <div class="ruler-mark" v-for="n in 20" :key="n" :style="{ left: `${n * 50}px` }">
                {{ n * 5 }}s
              </div>
              <div class="playhead" :style="{ left: playheadPos + 'px' }"></div>
            </div>
            
            <!-- 轨道片段 -->
            <div class="track" v-for="(track, idx) in tracks" :key="idx">
              <div 
                v-for="(clip, cIdx) in track.clips" 
                :key="cIdx"
                class="clip"
                :class="track.type"
                :style="{ left: clip.start + 'px', width: clip.duration + 'px' }"
              >
                {{ clip.name }}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { ref, defineProps, defineEmits, watch, onMounted } from 'vue'
import { Film, MagicStick, Download, Close, VideoCamera, Aim, Plus, CaretRight, Monitor, Microphone, ChatDotSquare, Scissor, Delete, CopyDocument } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const props = defineProps({
  modelValue: Boolean,
  projectId: { type: [String, Number], default: null },
  projectName: { type: String, default: '未命名工程' }
})

const emits = defineEmits(['update:modelValue'])

const visible = ref(props.modelValue)

watch(() => props.modelValue, (val) => {
  visible.value = val
})

watch(visible, (val) => {
  emits('update:modelValue', val)
})

const closeEditor = () => {
  visible.value = false
}

const activeAssetTab = ref('local')
const activePropTab = ref(['1'])
const isPlaying = ref(false)
const currentTime = ref('00:00:00')
const totalTime = ref('00:05:30')
const currentSubtitle = ref('')
const scale = ref(50)
const playheadPos = ref(120)
const subLoading = ref(false)

const tracks = ref([
  { type: 'video', name: '视频轨1', clips: [] },
  { type: 'video', name: '视频轨2', clips: [] },
  { type: 'audio', name: '主音频轨', clips: [] },
  { type: 'audio', name: '背景音乐轨', clips: [] },
  { type: 'text', name: '主字幕轨', clips: [] },
  { type: 'text', name: '副字幕轨', clips: [] }
])

const loadProject = () => {
  if (!props.projectId) {
    tracks.value = [
      { type: 'video', name: '主视频轨', clips: [{ name: '片段_1.mp4', start: 0, duration: 200, clipType: 'video' }] },
      { type: 'audio', name: '背景音乐', clips: [{ name: 'bgm.mp3', start: 0, duration: 400, clipType: 'audio' }] },
      { type: 'text', name: '智能字幕', clips: [{ name: '各位同学大家好...', start: 10, duration: 80, clipType: 'text' }] }
    ]
    return
  }
  request.get(`/ai/assist/editor/projects/${props.projectId}`).then(res => {
    if (res.data && res.data.tracks && res.data.tracks.length > 0) {
      tracks.value = res.data.tracks.map(t => ({
        type: t.trackType,
        name: t.trackName || (t.trackType === 'video' ? '视频轨' : t.trackType === 'audio' ? '音频轨' : '字幕轨'),
        clips: (t.clips || []).map(c => ({
          name: c.clipName || '片段',
          start: c.startTime || 0,
          duration: c.duration || 100,
          clipType: c.clipType
        }))
      }))
    }
  })
}

watch(visible, (val) => {
  if(val) loadProject()
  emits('update:modelValue', val)
})

const handleAiAssist = () => {
  ElMessage.success('已触发 AI 智能成片引擎，正在分析您的素材...')
}

const handleExport = () => {
  if (!props.projectId) {
    ElMessage.warning('草稿工程无法合成，请先保存工程。')
    return
  }
  request.post(`/ai/assist/editor/projects/${props.projectId}/render-jobs`, {}).then(() => {
    ElMessage.success('合成任务已提交后端集群，请稍后在任务中心查看产物')
  })
}

const generateSubtitle = () => {
  subLoading.value = true
  // Mock url for demo
  request.post('/ai/assist/media/smart-subtitles', { videoUrl: 'https://example.com/demo.mp4' }).then(res => {
    subLoading.value = false
    let textTrack = tracks.value.find(t => t.type === 'text')
    if (!textTrack) {
        textTrack = { type: 'text', name: '智能字幕', clips: [] }
        tracks.value.push(textTrack)
    }
    textTrack.clips.push({ name: '自动生成字幕片段', start: 0, duration: 300, clipType: 'text' })
    ElMessage.success('智能字幕生成成功！已加入时间线')
  }).catch(() => {
    subLoading.value = false
  })
}

const onDragStart = (e, id) => {
  e.dataTransfer.setData('text/plain', id)
}

const onDrop = (e) => {
  const id = e.dataTransfer.getData('text')
  if (id) {
    tracks.value[0].clips.push({ name: `片段_${id}.mp4`, start: e.offsetX, duration: 150 })
    ElMessage.success('素材已加入时间线')
  }
}
</script>

<style scoped>
/* 弹窗全屏覆盖暗黑主题 */
:deep(.media-editor-dialog) {
  background: #18181b !important;
  margin: 0 !important;
  display: flex;
  flex-direction: column;
}
:deep(.media-editor-dialog .el-dialog__header) {
  padding: 0;
  margin: 0;
  border-bottom: 1px solid #27272a;
}
:deep(.media-editor-dialog .el-dialog__body) {
  padding: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  color: #e4e4e7;
}

.editor-header {
  height: 56px;
  background: #09090b;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 24px;
  color: #fff;
}
.header-left { display: flex; align-items: center; gap: 16px; }
.brand-logo { font-size: 16px; font-weight: 700; display: flex; align-items: center; gap: 8px; color: #3b82f6; }
.project-info { display: flex; align-items: center; gap: 12px; }
.project-name { font-size: 14px; font-weight: 600; }
.header-right { display: flex; gap: 12px; align-items: center; }

.editor-container {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #18181b;
}

.editor-top {
  display: flex;
  flex: 1;
  border-bottom: 1px solid #27272a;
  min-height: 400px;
}

.panel-title {
  padding: 12px 16px;
  font-size: 13px;
  font-weight: 700;
  color: #a1a1aa;
  background: #1f1f22;
  border-bottom: 1px solid #27272a;
}

/* 左侧素材面板 */
.assets-panel {
  width: 320px;
  background: #18181b;
  border-right: 1px solid #27272a;
  display: flex;
  flex-direction: column;
}
:deep(.asset-tabs .el-tabs__item) { color: #a1a1aa; }
:deep(.asset-tabs .el-tabs__item.is-active) { color: #3b82f6; }
:deep(.asset-tabs .el-tabs__nav-wrap::after) { background-color: #27272a; }
.asset-grid { padding: 12px; display: grid; grid-template-columns: 1fr 1fr; gap: 12px; overflow-y: auto; }
.asset-item { background: #27272a; border-radius: 6px; cursor: grab; transition: 0.2s; border: 1px solid transparent; }
.asset-item:hover { border-color: #3b82f6; transform: translateY(-2px); }
.asset-thumb { height: 70px; background: #3f3f46; border-radius: 6px 6px 0 0; display: flex; align-items: center; justify-content: center; font-size: 24px; color: #71717a; position: relative; }
.duration { position: absolute; bottom: 4px; right: 4px; font-size: 10px; background: rgba(0,0,0,0.6); padding: 2px 4px; border-radius: 4px; color: #fff; }
.asset-name { padding: 8px; font-size: 12px; text-align: center; color: #d4d4d8; text-overflow: ellipsis; overflow: hidden; white-space: nowrap; }
.asset-add { background: #1f1f22; border: 1px dashed #3f3f46; border-radius: 6px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 8px; color: #71717a; cursor: pointer; height: 103px; }
.asset-add:hover { border-color: #3b82f6; color: #3b82f6; }
.empty-state { display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 40px 20px; color: #71717a; gap: 16px; }
.empty-state .el-icon { font-size: 48px; }

/* 中间预览区 */
.preview-panel {
  flex: 1;
  background: #09090b;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  position: relative;
}
.player-wrapper { width: 100%; max-width: 800px; aspect-ratio: 16/9; display: flex; flex-direction: column; background: #000; border-radius: 8px; overflow: hidden; box-shadow: 0 20px 25px -5px rgba(0,0,0,0.5); }
.player-screen { flex: 1; display: flex; align-items: center; justify-content: center; position: relative; }
.player-placeholder { display: flex; flex-direction: column; align-items: center; color: #3f3f46; font-size: 64px; gap: 16px; }
.player-placeholder span { font-size: 16px; }
.player-controls { height: 48px; background: #18181b; display: flex; align-items: center; justify-content: space-between; padding: 0 16px; }
.time-display { font-size: 13px; color: #a1a1aa; font-variant-numeric: tabular-nums; }
.control-btns .el-button { font-size: 24px; color: #e4e4e7; }
.zoom-controls { color: #a1a1aa; cursor: pointer; }
.zoom-controls:hover { color: #fff; }

/* 右侧属性区 */
.property-panel {
  width: 300px;
  background: #18181b;
  border-left: 1px solid #27272a;
}
:deep(.el-collapse) { border: none; }
:deep(.el-collapse-item__header) { background: #18181b; color: #e4e4e7; border-bottom: 1px solid #27272a; padding: 0 16px; font-weight: 600; }
:deep(.el-collapse-item__wrap) { background: #18181b; border-bottom: 1px solid #27272a; }
:deep(.el-collapse-item__content) { padding: 16px; color: #a1a1aa; }
.prop-desc { font-size: 12px; line-height: 1.6; margin-bottom: 12px; }
.full-width-btn { width: 100%; }
.prop-row { display: flex; justify-content: space-between; align-items: center; font-size: 13px; }

/* 底部多轨时间线 */
.editor-bottom {
  height: 300px;
  background: #18181b;
  display: flex;
  flex-direction: column;
}
.timeline-toolbar { height: 40px; border-bottom: 1px solid #27272a; display: flex; align-items: center; justify-content: space-between; padding: 0 16px; background: #1f1f22; }
.tb-left .el-button { color: #a1a1aa; font-size: 13px; }
.tb-left .el-button:hover { color: #fff; }
.tb-right { display: flex; align-items: center; font-size: 12px; color: #a1a1aa; }
.timeline-area { flex: 1; display: flex; overflow: hidden; }
.track-headers { width: 150px; background: #1f1f22; border-right: 1px solid #27272a; display: flex; flex-direction: column; z-index: 10; }
.track-header { height: 60px; padding: 0 12px; display: flex; align-items: center; gap: 8px; border-bottom: 1px solid #27272a; font-size: 12px; color: #a1a1aa; }
.track-content { flex: 1; background: #18181b; overflow-x: auto; position: relative; }
.ruler { height: 24px; background: #27272a; border-bottom: 1px solid #3f3f46; position: sticky; top: 0; z-index: 5; }
.ruler-mark { position: absolute; top: 4px; font-size: 10px; color: #71717a; border-left: 1px solid #71717a; padding-left: 4px; height: 16px; }
.playhead { position: absolute; top: 0; bottom: -300px; width: 2px; background: #ef4444; z-index: 20; pointer-events: none; }
.playhead::before { content: ''; position: absolute; top: 0; left: -5px; width: 12px; height: 12px; background: #ef4444; border-radius: 50%; }
.track { height: 60px; border-bottom: 1px solid #27272a; position: relative; background: repeating-linear-gradient(90deg, #18181b, #18181b 49px, #1f1f22 50px); }
.clip { position: absolute; top: 10px; height: 40px; border-radius: 4px; padding: 4px 8px; font-size: 12px; color: #fff; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; cursor: pointer; display: flex; align-items: center; box-shadow: 0 2px 4px rgba(0,0,0,0.2); }
.clip:hover { filter: brightness(1.1); }
.clip.video { background: linear-gradient(90deg, #3b82f6, #2563eb); border: 1px solid #60a5fa; }
.clip.audio { background: linear-gradient(90deg, #10b981, #059669); border: 1px solid #34d399; height: 30px; top: 15px; }
.clip.text { background: linear-gradient(90deg, #8b5cf6, #7c3aed); border: 1px solid #a78bfa; height: 24px; top: 18px; }
</style>
