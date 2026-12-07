<template>
  <div class="component-upload-video">
    <div class="video-grid-container">
      <!-- 已上传视频列表（Sortable 绑定此容器） -->
      <div ref="videoFileList" class="video-list-wrapper" v-if="fileList.length > 0">
        <div
          v-for="(file, index) in fileList"
          :key="file.fileId || file.url || index"
          class="video-card"
          @click="handleVideoPreview(file)"
        >
          <!-- 缩略图 / 占位 -->
          <div class="video-thumbnail-wrap">
            <img
              v-if="thumbnailCache[getFileKey(file)] && thumbnailCache[getFileKey(file)] !== 'failed'"
              :src="thumbnailCache[getFileKey(file)]"
              class="video-thumbnail"
              alt="视频缩略图"
            />
            <div v-else class="video-placeholder">
              <el-icon class="placeholder-icon"><Film /></el-icon>
              <span class="placeholder-text">视频附件</span>
            </div>
          </div>

          <!-- 悬浮遮罩 -->
          <div class="video-overlay">
            <span class="video-filename" :title="file.name">{{ file.name }}</span>
            <div class="overlay-center-play">
              <el-icon class="play-icon-glow"><VideoPlay /></el-icon>
            </div>
            <button
              v-if="!realDisabled"
              class="video-delete-btn"
              @click.stop="handleDelete(index)"
              title="删除视频"
            >
              <el-icon><Close /></el-icon>
            </button>
          </div>
        </div>
      </div>

      <!-- 上传触发卡片 -->
      <el-upload
        :action="uploadVideoUrl"
        :before-upload="handleBeforeUpload"
        :file-list="fileList"
        :data="data"
        :on-error="handleUploadError"
        :on-exceed="handleExceed"
        :on-success="handleUploadSuccess"
        :show-file-list="false"
        :headers="headers"
        class="video-uploader-trigger-card"
        ref="videoUpload"
        v-if="!realDisabled && fileList.length < limit"
      >
        <div class="video-upload-box">
          <el-icon class="upload-icon"><VideoCamera /></el-icon>
          <span class="upload-text">添加视频</span>
          <span class="upload-subtext" v-if="fileSize > 0">不超过{{ fileSize }}MB</span>
        </div>
      </el-upload>
    </div>

    <!-- 上传提示 -->
    <div class="el-upload__tip" v-if="isShowTip && !realDisabled">
      请上传
      <template v-if="fileSize > 0"> 大小不超过 <b style="color:#f56c6c">{{ fileSize }}MB</b> </template>
      <template v-if="fileTotalSize > 0"> 合计不超过 <b style="color:#f56c6c">{{ fileTotalSize }}MB</b> </template>
      <template v-if="fileType?.length"> 格式为 <b style="color:#f56c6c">{{ fileType.join("/") }}</b> </template>
      的视频
    </div>

    <!-- 电影院播放弹窗 -->
    <el-dialog
      v-model="previewOpen"
      :title="previewTitle"
      width="70%"
      top="4vh"
      class="cinema-video-dialog"
      append-to-body
      destroy-on-close
      @closed="previewSrc = ''"
    >
      <div class="cinema-player-container">
        <video
          v-if="previewSrc"
          :src="previewSrc"
          controls
          muted
          class="cinema-video"
          preload="auto"
          ref="cinemaVideo"
        ></video>
      </div>
    </el-dialog>
  </div>
</template>

<script setup name="VideoUpload">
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
  fileSize: { type: Number, default: 100 },
  fileTotalSize: { type: Number, default: 0 },
  fileType: { type: Array, default: () => ["mp4", "webm", "ogg", "mov"] },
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
const uploadVideoUrl = computed(() => import.meta.env.VITE_APP_BASE_API + props.action)
const headers = computed(() => {
  const h = { Authorization: "Bearer " + getToken(), Accept: "application/json" }
  const appId = sessionStorage.getItem("App-Id")
  if (appId) h["X-App-Id"] = appId
  return h
})

const fileList = ref([])
// 本批已通过校验、尚未并入 fileList 的字节数，用于合计大小校验
const pendingSize = ref(0)
const previewOpen = ref(false)
const previewSrc = ref("")
const previewTitle = ref("")
const cinemaVideo = ref(null)

// 视频帧缩略图缓存：key -> dataURL | 'failed'
const thumbnailCache = reactive({})
let sortableInstance = null

// ─── 辅助 ──────────────────────────────────────────────────
function getFileKey(file) {
  return file.fileId || file.url || file.uid || String(Math.random())
}

function getFileName(url) {
  const idx = url.lastIndexOf("/")
  return idx > -1 ? url.slice(idx + 1) : url
}

// viewer 是前端预览页路由（返回 HTML），媒体资源 src 必须转成后端流接口
const isLcUpload = () => props.action.includes('/lowCode/file/upload');
function toStreamUrl(url) {
  if (!url) return ""
  return url.includes('/lowCode/preview/viewer') ? url.replace('/lowCode/preview/viewer', '/lowCode/file/preview') : url
}
function backfillUrl(fileId) {
  return isLcUpload()
    ? `/lowCode/file/preview?id=${fileId}&type=video`
    : `/system/file/preview?id=${fileId}`
}

function getPreviewUrl(url) {
  if (!url) return ""
  if (url.startsWith("http") || url.startsWith("blob:")) return url
  const appId = sessionStorage.getItem("App-Id")
  if (appId && url.startsWith("/") && !url.includes("appId=")) {
    return url + (url.includes("?") ? "&" : "?") + "appId=" + appId
  }
  return url
}

function listToString(list, sep = ",") {
  return list
    .map(f => f.fileId || (f.url ? f.url.replace(baseUrl, "") : ""))
    .filter(v => v && !v.startsWith("blob:"))
    .join(sep)
}

// ─── 视频帧提取（fix: 添加取消标志，防止组件卸载后回调执行） ──
function extractVideoFrame(file) {
  const key = getFileKey(file)
  if (thumbnailCache[key] || !file.url) return

  let canceled = false
  const video = document.createElement("video")
  video.crossOrigin = "anonymous"
  video.muted = true
  video.playsInline = true
  video.preload = "metadata"
  video.src = file.url
  video.currentTime = 1.0

  // fix: 使用 seeked 事件代替 onloadeddata + setTimeout，时机更精准
  video.onseeked = () => {
    if (canceled) { cleanup(); return }
    try {
      const canvas = document.createElement("canvas")
      canvas.width = video.videoWidth || 320
      canvas.height = video.videoHeight || 180
      canvas.getContext("2d").drawImage(video, 0, 0, canvas.width, canvas.height)
      thumbnailCache[key] = canvas.toDataURL("image/jpeg", 0.7)
    } catch (e) {
      // 跨域 Canvas taint 降级
      thumbnailCache[key] = "failed"
    }
    cleanup()
  }

  video.onerror = () => { thumbnailCache[key] = "failed"; cleanup() }

  function cleanup() {
    video.onseeked = null
    video.onerror = null
    video.src = ""
    video.load()
  }

  // 返回取消函数，供组件卸载时调用
  return () => { canceled = true; cleanup() }
}

// 管理正在进行的帧提取取消器
const frameCancelers = new Map()

function scheduleFrameExtract(file) {
  const key = getFileKey(file)
  if (thumbnailCache[key]) return
  nextTick(() => {
    const cancel = extractVideoFrame(file)
    if (cancel) frameCancelers.set(key, cancel)
  })
}

// ─── modelValue 监听 ───────────────────────────────────────
watch(() => props.modelValue, val => {
  if (!val && val !== 0) { fileList.value = []; return }
  const needsSync = Array.isArray(val)
  const list = Array.isArray(val) ? val : String(val).split(",")

  fileList.value = list.map(item => {
    if (typeof item !== "string") {
      const newItem = { ...item }
      if (newItem.id || newItem.value) newItem.fileId = newItem.id || newItem.value
      // 数据接口回传的 preview/viewer 是前端路由页地址，video src 必须转媒体流接口
      if (newItem.url) newItem.url = getPreviewUrl(toStreamUrl(newItem.url))
      return newItem
    }

    const existing = fileList.value.find(f => f.fileId === item || f.url === item)
    if (existing && existing.name && existing.name !== existing.fileId) return existing

    let newItem = {}
    const nameParam = item.match(/[?&]name=([^&]+)/)
    if (nameParam) {
      newItem = { name: decodeURIComponent(nameParam[1]), url: getPreviewUrl(toStreamUrl(item)), fileId: item.match(/[?&]id=(\d+)/)?.[1] }
    } else if (/^\d+$/.test(item)) {
      newItem = { name: "视频_" + item, url: getPreviewUrl(backfillUrl(item)), fileId: item }
    } else {
      newItem = { name: getFileName(item), url: getPreviewUrl(toStreamUrl(item)) }
    }

    return newItem
  })

  if (needsSync) nextTick(() => emit("update:modelValue", listToString(fileList.value)))
}, { deep: true, immediate: true })

// fileList 有新文件时才触发帧提取（非 deep，只关心数组引用变化）
watch(fileList, newList => {
  newList.forEach(file => {
    if (file.url && !thumbnailCache[getFileKey(file)]) {
      scheduleFrameExtract(file)
    }
  })
})

// ─── 上传逻辑 ──────────────────────────────────────────────
async function handleBeforeUpload(file) {
  // 黑名单校验（系统全局禁止上传的扩展名）
  if (await isBlacklisted(file.name)) {
    proxy.$modal.msgError(`该文件格式已被系统禁止上传!`)
    return false
  }
  if (fileList.value.length >= props.limit) {
    proxy.$modal.msgError(`最多允许上传 ${props.limit} 个视频文件!`)
    return false
  }

  let fileExtension = ""
  if (file.name.lastIndexOf(".") > -1) {
    fileExtension = file.name.slice(file.name.lastIndexOf(".") + 1).toLowerCase()
  }

  const isVideo = props.fileType.length
    ? props.fileType.some(t => file.type.includes(t) || fileExtension === t.toLowerCase())
    : file.type.includes("video")

  if (!isVideo) {
    proxy.$modal.msgError(`文件格式不正确，请上传 ${props.fileType.join("/")} 格式视频文件!`)
    return false
  }
  if (file.name.includes(",")) {
    proxy.$modal.msgError("文件名中不能包含英文逗号!")
    return false
  }
  if (props.fileSize && file.size / 1024 / 1024 >= props.fileSize) {
    proxy.$modal.msgError(`上传视频文件大小不能超过 ${props.fileSize} MB!`)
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

  proxy.$modal.loading("正在上传视频，请稍候...")
  number.value++
  return true
}

function handleExceed() {
  proxy.$modal.msgError(`最多允许上传 ${props.limit} 个视频文件!`)
}

function handleUploadError(err, file) {
  pendingSize.value = Math.max(0, pendingSize.value - (file?.size || 0))
  number.value--
  proxy.$modal.msgError("上传视频文件失败")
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
    proxy.$refs.videoUpload?.handleRemove(file)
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

// ─── 删除 ─────────────────────────────────────────────────
function handleDelete(index) {
  if (realDisabled.value) return
  const file = fileList.value[index]
  const key = getFileKey(file)
  frameCancelers.get(key)?.()
  frameCancelers.delete(key)
  fileList.value.splice(index, 1)
  delete thumbnailCache[key]
  emit("update:modelValue", listToString(fileList.value))
}

// ─── 预览 ─────────────────────────────────────────────────
function handleVideoPreview(file) {
  previewTitle.value = file.name || "视频播放"
  previewSrc.value = file.url
  previewOpen.value = true
  // fix: 弹窗打开后尝试取消静音播放（需用户已交互）
  nextTick(() => {
    const v = cinemaVideo.value
    if (!v) return
    v.muted = false
    v.play().catch(() => { v.muted = true; v.play().catch(() => {}) })
  })
}

// ─── Sortable（fix: 监听列表从空→非空，解决 v-if 渲染时机） ──
function initSortable() {
  if (!props.drag || realDisabled.value) return
  nextTick(() => {
    const el = proxy.$refs.videoFileList
    if (!el) return
    sortableInstance?.destroy()
    sortableInstance = Sortable.create(el, {
      ghostClass: "video-card-ghost",
      onEnd: ({ oldIndex, newIndex }) => {
        const moved = fileList.value.splice(oldIndex, 1)[0]
        fileList.value.splice(newIndex, 0, moved)
        emit("update:modelValue", listToString(fileList.value))
      }
    })
  })
}

watch(() => fileList.value.length, (newLen, oldLen) => {
  if (newLen > 0 && oldLen === 0) initSortable()
})

onMounted(initSortable)

onUnmounted(() => {
  frameCancelers.forEach(cancel => cancel())
  frameCancelers.clear()
  sortableInstance?.destroy()
})
</script>

<style scoped lang="scss">
.component-upload-video { width: 100%; }

.video-grid-container {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: flex-start;
}

.video-list-wrapper {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.video-card {
  width: 180px;
  height: 105px;
  border-radius: 8px;
  overflow: hidden;
  position: relative;
  border: 1px solid #e4e7ed;
  background-color: #0f172a;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 8px 20px rgba(0,0,0,0.15);
    border-color: #409eff;
    .video-overlay { opacity: 1; }
  }
}

.video-card-ghost {
  opacity: 0.4;
  border: 1.5px dashed #409eff;
}

.video-thumbnail-wrap { width: 100%; height: 100%; }

.video-thumbnail {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.video-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1e293b 0%, #0f172a 100%);
  gap: 8px;

  .placeholder-icon { font-size: 26px; color: #475569; }
  .placeholder-text { font-size: 11px; color: #64748b; font-weight: 500; }
}

.video-overlay {
  position: absolute;
  inset: 0;
  background: rgba(0,0,0,0.45);
  backdrop-filter: blur(2.5px);
  opacity: 0;
  transition: opacity 0.25s ease;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 8px;
  box-sizing: border-box;
}

.video-filename {
  color: #fff;
  font-size: 11.5px;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  text-shadow: 0 1px 3px rgba(0,0,0,0.6);
  pointer-events: none;
}

.overlay-center-play {
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 1;
  pointer-events: none;

  .play-icon-glow {
    font-size: 32px;
    color: #fff;
    filter: drop-shadow(0 4px 8px rgba(64,158,255,0.5));
    transition: transform 0.2s ease;
  }
}

.video-card:hover .play-icon-glow { transform: scale(1.15); }

.video-delete-btn {
  position: absolute;
  top: 6px;
  right: 6px;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: rgba(15,23,42,0.6);
  border: 1px solid rgba(255,255,255,0.2);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  padding: 0;
  transition: all 0.2s ease;

  &:hover { background: #f56c6c; border-color: #f56c6c; transform: scale(1.08); }
  .el-icon { font-size: 12px; }
}

.video-uploader-trigger-card { width: 180px; height: 105px; }

.video-upload-box {
  width: 180px;
  height: 105px;
  background-color: #fafbfc;
  border: 1.5px dashed #dcdfe6;
  border-radius: 8px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
  gap: 4px;

  &:hover {
    border-color: #409eff;
    background-color: #f5f8ff;
    .upload-icon { color: #409eff; transform: translateY(-2px); }
  }

  .upload-icon { font-size: 24px; color: #909399; transition: all 0.25s ease; }
  .upload-text { font-size: 13px; color: #606266; font-weight: 500; }
  .upload-subtext { font-size: 10.5px; color: #909399; }
}

.el-upload__tip { margin-top: 6px; font-size: 12px; color: #909399; }

:deep(.cinema-video-dialog) {
  background-color: #000;
  border-radius: 12px;
  overflow: hidden;
  border: 1px solid rgba(255,255,255,0.1);
  box-shadow: 0 25px 50px -12px rgba(0,0,0,0.7);

  .el-dialog__header {
    margin: 0;
    padding: 16px 24px;
    background-color: #0f172a;
    border-bottom: 1px solid rgba(255,255,255,0.05);
    .el-dialog__title { color: #f1f5f9; font-size: 15px; font-weight: 600; }
  }
  .el-dialog__body { padding: 0 !important; background-color: #000; }
}

.cinema-player-container {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #000;
}

.cinema-video {
  width: 100%;
  display: block;
  max-height: 70vh;
  outline: none;
  background-color: #000;
}
</style>
