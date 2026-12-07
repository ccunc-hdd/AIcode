<template>
  <div class="component-upload-audio">
    <!-- 上传区域 -->
    <el-upload
      :action="uploadAudioUrl"
      :before-upload="handleBeforeUpload"
      :file-list="fileList"
      :data="data"
      :on-error="handleUploadError"
      :on-exceed="handleExceed"
      :on-success="handleUploadSuccess"
      :show-file-list="false"
      :headers="headers"
      class="upload-audio-uploader"
      ref="audioUpload"
      v-if="!realDisabled && fileList.length < limit"
    >
      <div class="audio-upload-trigger">
        <el-icon class="upload-icon"><Microphone /></el-icon>
        <div class="upload-text">点击上传音频文件</div>
        <div class="upload-subtext" v-if="fileSize > 0 || fileType?.length || fileTotalSize > 0">
          <template v-if="fileType?.length">支持 <span class="highlight">{{ fileType.join('/') }}</span> 格式</template>
          <template v-if="fileSize > 0"><span v-if="fileType?.length">，</span>大小不超过 <span class="highlight">{{ fileSize }}MB</span></template>
          <template v-if="fileTotalSize > 0"><span v-if="fileSize > 0 || fileType?.length">，</span>合计不超过 <span class="highlight">{{ fileTotalSize }}MB</span></template>
        </div>
      </div>
    </el-upload>

    <!-- 已达上限提示 -->
    <div class="el-upload__tip" v-if="!realDisabled && fileList.length >= limit">
      已达到上传数量上限 ({{ limit }} 个)
    </div>

    <!-- 音频列表 -->
    <div ref="audioFileList" class="audio-list" v-if="fileList.length > 0">
      <div
        v-for="(file, index) in fileList"
        :key="file.fileId || file.url || index"
        class="audio-item"
        :class="{ 'is-playing': getState(file).playing }"
      >
        <!-- 隐藏的音频元素 -->
        <audio
          :ref="el => setAudioRef(el, file)"
          :src="file.url"
          @timeupdate="onTimeUpdate($event, file)"
          @loadedmetadata="onLoadedMetadata($event, file)"
          @ended="onAudioEnded(file)"
          preload="metadata"
        ></audio>

        <!-- 左侧图标 + 文件名 -->
        <div class="audio-info" @click="togglePlay(file)">
          <div class="audio-icon-wrap">
            <div v-if="getState(file).playing" class="wave-animation">
              <span></span><span></span><span></span><span></span>
            </div>
            <el-icon v-else class="audio-icon"><Headset /></el-icon>
          </div>
          <div class="audio-name-wrap">
            <span class="audio-name" :title="file.name">{{ file.name }}</span>
          </div>
        </div>

        <!-- 迷你播放器 -->
        <div class="audio-player-controls">
          <el-button circle type="primary" size="small" class="play-btn" @click.stop="togglePlay(file)">
            <el-icon>
              <video-pause v-if="getState(file).playing" />
              <video-play v-else />
            </el-icon>
          </el-button>

          <span class="time-display">
            {{ formatTime(getState(file).currentTime) }} / {{ formatTime(getState(file).duration) }}
          </span>

          <el-slider
            :model-value="getState(file).currentTime"
            :max="getState(file).duration || 100"
            :format-tooltip="formatTime"
            @input="onSliderInput($event, file)"
            @change="onSliderChange($event, file)"
            @mousedown.stop
            class="audio-progress"
            size="small"
          />
        </div>

        <!-- 右侧操作 -->
        <div class="audio-actions">
          <el-icon v-if="drag && !realDisabled && fileList.length > 1" class="drag-handle"><Rank /></el-icon>
          <el-button type="primary" link class="download-btn" title="下载音频" @click.stop="handleDownload(file)">
            <el-icon><Download /></el-icon>
          </el-button>
          <el-button v-if="!realDisabled" type="danger" link class="delete-btn" @click.stop="handleDelete(index)">
            <el-icon><Delete /></el-icon>
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup name="AudioUpload">
import { ref, reactive, computed, watch, nextTick, onMounted, onUnmounted, getCurrentInstance } from "vue"
import { getToken } from "@/utils/auth"
import { isBlacklisted } from '@/utils/uploadConfig'
import Sortable from "sortablejs"
import { useFormItem } from "element-plus"

const props = defineProps({
  modelValue: [String, Object, Array],
  action: { type: String, default: "/common/upload" },
  data: { type: Object },
  limit: { type: Number, default: 5 },
  fileSize: { type: Number, default: 20 },
  fileTotalSize: { type: Number, default: 0 },
  fileType: { type: Array, default: () => ["mp3", "wav", "ogg", "m4a", "aac"] },
  isShowTip: { type: Boolean, default: true },
  disabled: { type: Boolean, default: false },
  drag: { type: Boolean, default: true }
})

const { proxy } = getCurrentInstance()
const { form } = useFormItem()
const realDisabled = computed(() => props.disabled || form?.disabled)
const emit = defineEmits(["update:modelValue"])

const number = ref(0)
const uploadList = ref([])
const baseUrl = import.meta.env.VITE_APP_BASE_API
const uploadAudioUrl = computed(() => import.meta.env.VITE_APP_BASE_API + props.action)
const headers = computed(() => {
  const h = { Authorization: "Bearer " + getToken(), Accept: "application/json" }
  const appId = sessionStorage.getItem("App-Id")
  if (appId) h["X-App-Id"] = appId
  return h
})

const fileList = ref([])
// 本批已通过校验、尚未并入 fileList 的字节数，用于合计大小校验
const pendingSize = ref(0)

// 音频播放器 DOM 引用（key -> HTMLAudioElement）
const audioPlayers = new Map()
// 每个音频的播放状态（key -> { playing, currentTime, duration }）
const audioStates = reactive({})
const currentPlayingKey = ref(null)
let sortableInstance = null

// ─── 辅助：唯一 key ────────────────────────────────────────
function getFileKey(file) {
  return file.fileId || file.url || file.uid || String(Math.random())
}

// 优化：模板中多次读取同一 file 状态时，调用此方法统一返回，避免重复求 key
function getState(file) {
  const key = getFileKey(file)
  if (!audioStates[key]) {
    audioStates[key] = { playing: false, currentTime: 0, duration: 0 }
  }
  return audioStates[key]
}

function setAudioRef(el, file) {
  const key = getFileKey(file)
  if (el) {
    audioPlayers.set(key, el)
  } else {
    audioPlayers.delete(key)
  }
}

// viewer 是前端预览页路由（返回 HTML），媒体资源 src 必须转成后端流接口
const isLcUpload = () => props.action.includes('/lowCode/file/upload');
function toStreamUrl(url) {
  if (!url) return ""
  return url.includes('/lowCode/preview/viewer') ? url.replace('/lowCode/preview/viewer', '/lowCode/file/preview') : url
}
function backfillUrl(fileId) {
  return isLcUpload()
    ? `/lowCode/file/preview?id=${fileId}&type=audio`
    : `/system/file/preview?id=${fileId}`
}

// ─── URL 处理 ─────────────────────────────────────────────
function getPreviewUrl(url) {
  if (!url) return ""
  if (url.startsWith("http") || url.startsWith("blob:")) return url
  const appId = sessionStorage.getItem("App-Id")
  if (appId && url.startsWith("/") && !url.includes("appId=")) {
    return url + (url.includes("?") ? "&" : "?") + "appId=" + appId
  }
  return url
}

function getFileName(url) {
  const idx = url.lastIndexOf("/")
  return idx > -1 ? url.slice(idx + 1) : url
}

// ─── modelValue 监听 ───────────────────────────────────────
watch(() => props.modelValue, val => {
  if (!val && val !== 0) {
    fileList.value = []
    return
  }
  const needsSync = Array.isArray(val)
  const list = Array.isArray(val) ? val : String(val).split(",")

  fileList.value = list.map(item => {
    if (typeof item !== "string") {
      const newItem = { ...item }
      if (newItem.id || newItem.value) newItem.fileId = newItem.id || newItem.value
      // 数据接口回传的 preview/viewer 是前端路由页地址，audio src 必须转媒体流接口
      if (newItem.url) newItem.url = getPreviewUrl(toStreamUrl(newItem.url))
      return newItem
    }

    // 尝试复用已有对象，保留已解析的信息（如 name）
    const existing = fileList.value.find(f => f.fileId === item || f.url === item)
    if (existing && existing.name && existing.name !== existing.fileId) return existing

    let newItem = {}
    const nameParam = item.match(/[?&]name=([^&]+)/)
    if (nameParam) {
      newItem = { name: decodeURIComponent(nameParam[1]), url: getPreviewUrl(toStreamUrl(item)), fileId: item.match(/[?&]id=(\d+)/)?.[1] }
    } else if (/^\d+$/.test(item)) {
      newItem = { name: "音频_" + item, url: getPreviewUrl(backfillUrl(item)), fileId: item }
    } else {
      newItem = { name: getFileName(item), url: getPreviewUrl(toStreamUrl(item)) }
    }

    // 初始化状态条目（避免二次 watch 触发时丢失）
    const key = getFileKey(newItem)
    if (!audioStates[key]) audioStates[key] = { playing: false, currentTime: 0, duration: 0 }

    return newItem
  })

  if (needsSync) {
    nextTick(() => emit("update:modelValue", listToString(fileList.value)))
  }
}, { deep: true, immediate: true })

// ─── 上传逻辑 ──────────────────────────────────────────────
async function handleBeforeUpload(file) {
  // 黑名单校验（系统全局禁止上传的扩展名）
  if (await isBlacklisted(file.name)) {
    proxy.$modal.msgError(`该文件格式已被系统禁止上传!`)
    return false
  }
  // 剩余可上传数量检查（fix: 去掉了 multiple，但 before-upload 仍做二次防护）
  if (fileList.value.length >= props.limit) {
    proxy.$modal.msgError(`最多允许上传 ${props.limit} 个音频文件!`)
    return false
  }

  let fileExtension = ""
  if (file.name.lastIndexOf(".") > -1) {
    fileExtension = file.name.slice(file.name.lastIndexOf(".") + 1).toLowerCase()
  }

  const isAudio = props.fileType.length
    ? props.fileType.some(t => file.type.includes(t) || fileExtension === t.toLowerCase())
    : file.type.includes("audio")

  if (!isAudio) {
    proxy.$modal.msgError(`文件格式不正确，请上传 ${props.fileType.join("/")} 格式音频文件!`)
    return false
  }
  if (file.name.includes(",")) {
    proxy.$modal.msgError("文件名中不能包含英文逗号!")
    return false
  }
  if (props.fileSize && file.size / 1024 / 1024 >= props.fileSize) {
    proxy.$modal.msgError(`上传音频文件大小不能超过 ${props.fileSize} MB!`)
    return false
  }
  // 校检所有文件合计大小
  if (props.fileTotalSize > 0) {
    const existingSize = fileList.value.reduce((sum, f) => sum + (f.size || 0), 0)
    if ((existingSize + pendingSize.value + file.size) / 1024 / 1024 > props.fileTotalSize) {
      proxy.$modal.msgError(`上传文件合计大小不能超过 ${props.fileTotalSize} MB!`)
      return false
    }
    pendingSize.value += file.size
  }

  proxy.$modal.loading("正在上传音频，请稍候...")
  number.value++
  return true
}

function handleExceed() {
  proxy.$modal.msgError(`最多允许上传 ${props.limit} 个音频文件!`)
}

function handleUploadError(err, file) {
  pendingSize.value = Math.max(0, pendingSize.value - (file?.size || 0))
  number.value--
  proxy.$modal.msgError("上传音频文件失败")
  proxy.$modal.closeLoading()
}

async function handleUploadSuccess(res, file) {
  if (res.code === 200) {
    const data = res.data || res
    const fileId = data.id || data.value || data.fileName || data.url
    const url = getPreviewUrl(toStreamUrl(data.url) || data.fileName || backfillUrl(fileId))
    const fileName = data.originalFilename || data.fileName || file.name
    pendingSize.value = Math.max(0, pendingSize.value - (file.size || 0))
    const item = { name: fileName, url, fileId, size: file.size }

    uploadList.value.push(item)
    uploadedSuccessfully()
  } else {
    pendingSize.value = Math.max(0, pendingSize.value - (file.size || 0))
    number.value--
    proxy.$modal.closeLoading()
    proxy.$modal.msgError(res.msg)
    proxy.$refs.audioUpload?.handleRemove(file)
    uploadedSuccessfully()
  }
}

function uploadedSuccessfully() {
  if (number.value > 0 && uploadList.value.length === number.value) {
    fileList.value = fileList.value.filter(f => f.url !== undefined).concat(uploadList.value)
    uploadList.value = []
    number.value = 0
    emit("update:modelValue", listToString(fileList.value))
    proxy.$modal.closeLoading()
  }
}

// ─── 下载 ─────────────────────────────────────────────────
function handleDownload(file) {
  const fileId = file.fileId || file.url?.match(/[?&]id=(\d+)/)?.[1]
  if (!fileId) {
    proxy.$modal.msgWarning("文件ID丢失，无法下载")
    return
  }
  const name = file.name || "download"
  const api = isLcUpload() ? "/lowCode/file/download" : "/system/file/download"
  let url = `${baseUrl}${api}?id=${fileId}&fileName=${encodeURIComponent(name)}`
  const appId = sessionStorage.getItem("App-Id")
  if (appId && !url.includes("appId=")) {
    url += `&appId=${appId}`
  }
  const link = document.createElement("a")
  link.href = url
  link.download = name
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
}

// ─── 删除 ─────────────────────────────────────────────────
function handleDelete(index) {
  if (realDisabled.value) return
  const file = fileList.value[index]
  const key = getFileKey(file)

  if (currentPlayingKey.value === key) {
    audioPlayers.get(key)?.pause()
    currentPlayingKey.value = null
  }

  fileList.value.splice(index, 1)
  audioPlayers.delete(key)
  delete audioStates[key]
  emit("update:modelValue", listToString(fileList.value))
}

// ─── 播放控制 ──────────────────────────────────────────────
function togglePlay(file) {
  const key = getFileKey(file)
  const player = audioPlayers.get(key)
  const state = audioStates[key]
  if (!player || !state) return

  if (state.playing) {
    player.pause()
    state.playing = false
    if (currentPlayingKey.value === key) currentPlayingKey.value = null
  } else {
    // 互斥：暂停其他正在播放的音频
    if (currentPlayingKey.value && currentPlayingKey.value !== key) {
      audioPlayers.get(currentPlayingKey.value)?.pause()
      const prevState = audioStates[currentPlayingKey.value]
      if (prevState) prevState.playing = false
    }
    player.play().then(() => {
      state.playing = true
      currentPlayingKey.value = key
    }).catch(err => console.error("音频播放失败", err))
  }
}

// ─── 进度事件 ─────────────────────────────────────────────
// 拖动进度条的 key 集合：拖动期间屏蔽 timeupdate 回写，否则滑块会被播放进度不断拉回
const seekingKeys = reactive({})

function onSliderInput(val, file) {
  const key = getFileKey(file)
  seekingKeys[key] = true
  const state = audioStates[key]
  if (state) state.currentTime = val
}

function onTimeUpdate(e, file) {
  const key = getFileKey(file)
  if (seekingKeys[key]) return
  const state = audioStates[key]
  if (state) state.currentTime = e.target.currentTime
}

function onLoadedMetadata(e, file) {
  const state = audioStates[getFileKey(file)]
  if (state) state.duration = e.target.duration
}

function onAudioEnded(file) {
  const key = getFileKey(file)
  const state = audioStates[key]
  if (state) { state.playing = false; state.currentTime = 0 }
  if (currentPlayingKey.value === key) currentPlayingKey.value = null
}

function onSliderChange(val, file) {
  const key = getFileKey(file)
  const player = audioPlayers.get(key)
  const state = audioStates[key]
  if (state) state.currentTime = val
  if (player) {
    player.currentTime = val
  }
  // seek 完成后恢复 timeupdate 同步
  setTimeout(() => { seekingKeys[key] = false }, 250)
}

// ─── 辅助 ─────────────────────────────────────────────────
function formatTime(seconds) {
  if (!seconds || isNaN(seconds) || seconds === Infinity) return "00:00"
  const m = Math.floor(seconds / 60).toString().padStart(2, "0")
  const s = Math.floor(seconds % 60).toString().padStart(2, "0")
  return `${m}:${s}`
}

function listToString(list, sep = ",") {
  return list
    .map(f => f.fileId || (f.url ? f.url.replace(baseUrl, "") : ""))
    .filter(v => v && !v.startsWith("blob:"))
    .join(sep)
}

// ─── Sortable（fix: 监听 fileList 变化重建，解决 v-if 渲染时机问题）──
function initSortable() {
  if (!props.drag || realDisabled.value) return
  nextTick(() => {
    const el = proxy.$refs.audioFileList
    if (!el) return
    sortableInstance?.destroy()
    sortableInstance = Sortable.create(el, {
      handle: ".drag-handle",
      ghostClass: "audio-item-ghost",
      onEnd: ({ oldIndex, newIndex }) => {
        const moved = fileList.value.splice(oldIndex, 1)[0]
        fileList.value.splice(newIndex, 0, moved)
        emit("update:modelValue", listToString(fileList.value))
      }
    })
  })
}

// 当列表从空变非空时，v-if 使 DOM 重新渲染，需重新绑定 Sortable
watch(() => fileList.value.length, (newLen, oldLen) => {
  if (newLen > 0 && oldLen === 0) initSortable()
})

onMounted(initSortable)

onUnmounted(() => {
  audioPlayers.forEach(p => p.pause())
  audioPlayers.clear()
  sortableInstance?.destroy()
})
</script>

<style scoped lang="scss">
.component-upload-audio {
  width: 100%;
}

.audio-upload-trigger {
  width: 100%;
  background-color: #fafbfc;
  border: 1.5px dashed #dcdfe6;
  border-radius: 8px;
  box-sizing: border-box;
  text-align: center;
  cursor: pointer;
  padding: 24px 16px;
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;

  &:hover {
    border-color: #409eff;
    background-color: #f5f8ff;
    .upload-icon { color: #409eff; transform: scale(1.08); }
  }

  .upload-icon {
    font-size: 28px;
    color: #909399;
    margin-bottom: 8px;
    transition: all 0.25s ease;
  }
  .upload-text {
    font-size: 14px;
    color: #606266;
    margin-bottom: 4px;
    font-weight: 500;
  }
  .upload-subtext {
    font-size: 12px;
    color: #909399;
    .highlight { color: #f56c6c; font-weight: 500; }
  }
}

.el-upload__tip {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
}

.audio-list {
  margin-top: 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.audio-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #f8fafc;
  border: 1px solid #eef1f6;
  border-radius: 8px;
  padding: 10px 16px;
  gap: 16px;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);

  &:hover {
    background: #f1f5fa;
    border-color: #d1e2ff;
    box-shadow: 0 4px 12px rgba(64, 158, 255, 0.08);
  }
  &.is-playing {
    background: #ecf5ff;
    border-color: #b3d8ff;
    box-shadow: 0 4px 16px rgba(64, 158, 255, 0.12);
  }
}

.audio-item-ghost {
  opacity: 0.4;
  border: 1px dashed #409eff;
  background: #ecf5ff !important;
}

.audio-info {
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
  flex: 0 1 240px;
  min-width: 140px;
}

.audio-icon-wrap {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: #fff;
  border: 1px solid #e2e8f0;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 6px rgba(0,0,0,0.03);
  flex-shrink: 0;

  .audio-icon {
    font-size: 16px;
    color: #7f8c8d;
    transition: color 0.2s ease;
  }
}

.audio-item:hover .audio-icon-wrap .audio-icon { color: #409eff; }

.audio-name-wrap {
  overflow: hidden;
  .audio-name {
    font-size: 13.5px;
    font-weight: 500;
    color: #2c3e50;
    white-space: nowrap;
    text-overflow: ellipsis;
    overflow: hidden;
    display: block;
  }
}

.audio-player-controls {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 1;
  background: #fff;
  border-radius: 20px;
  padding: 4px 14px 4px 8px;
  border: 1px solid #eef2f7;
  max-width: 480px;

  .play-btn {
    border: none;
    box-shadow: 0 2px 6px rgba(64, 158, 255, 0.25);
    background: linear-gradient(135deg, #409eff 0%, #1d82e6 100%) !important;
    color: #fff !important;
    transition: all 0.2s ease;
    &:hover { transform: scale(1.06); box-shadow: 0 4px 10px rgba(64, 158, 255, 0.35); }
  }

  .time-display {
    font-size: 11.5px;
    color: #7f8c8d;
    font-family: monospace;
    white-space: nowrap;
    user-select: none;
  }

  .audio-progress {
    flex: 1;
    margin-left: 4px;
    min-width: 80px;
    :deep(.el-slider__button) {
      width: 12px;
      height: 12px;
      border: 2px solid #409eff;
      box-shadow: 0 1px 4px rgba(0,0,0,0.15);
    }
    :deep(.el-slider__bar) {
      background: linear-gradient(90deg, #409eff 0%, #1d82e6 100%);
    }
  }
}

.audio-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;

  .drag-handle {
    font-size: 16px;
    color: #94a3b8;
    cursor: grab;
    transition: color 0.2s;
    &:hover { color: #64748b; }
    &:active { cursor: grabbing; }
  }

  .download-btn {
    color: #94a3b8 !important;
    font-size: 16px;
    padding: 4px;
    &:hover { color: #409eff !important; transform: scale(1.08); }
  }

  .delete-btn {
    color: #94a3b8 !important;
    font-size: 16px;
    padding: 4px;
    &:hover { color: #f56c6c !important; transform: scale(1.08); }
  }
}

.wave-animation {
  display: flex;
  align-items: flex-end;
  gap: 2.5px;
  width: 16px;
  height: 14px;
  user-select: none;

  span {
    display: block;
    width: 2px;
    border-radius: 1px;
    background: linear-gradient(180deg, #409eff 0%, #1d82e6 100%);
    animation: wave-bounce 0.8s infinite ease-in-out alternate;
    transform-origin: bottom;
  }
  span:nth-child(1) { height: 30%; animation-delay: 0.1s; }
  span:nth-child(2) { height: 80%; animation-delay: 0.3s; }
  span:nth-child(3) { height: 100%; animation-delay: 0.5s; }
  span:nth-child(4) { height: 50%; animation-delay: 0.2s; }
}

@keyframes wave-bounce {
  0%   { transform: scaleY(0.2); }
  100% { transform: scaleY(1.1); }
}
</style>
