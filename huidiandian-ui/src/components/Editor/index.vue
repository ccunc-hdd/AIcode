<template>
  <div>
    <el-upload
      :action="uploadUrl"
      :before-upload="handleBeforeUpload"
      :on-success="handleUploadSuccess"
      :on-error="handleUploadError"
      name="file"
      multiple
      accept="image/*"
      :show-file-list="false"
      :headers="headers"
      class="editor-img-uploader"
      v-if="type == 'url'"
    >
      <i ref="uploadRef" class="editor-img-uploader"></i>
    </el-upload>
  </div>
  <div class="editor">
    <quill-editor
      ref="quillEditorRef"
      v-model:content="content"
      contentType="html"
      @textChange="handleTextChange"
      :options="options"
      :style="styles"
    />
  </div>
  <!-- 图片尺寸调整浮层：Teleport 到 body，避免污染编辑器内容与被容器裁剪 -->
  <Teleport to="body">
    <div
      v-if="resizeFrame.visible"
      ref="resizeLayerRef"
      class="editor-img-resize-layer"
      :style="resizeFrame.style"
    >
      <span class="editor-img-resize-size">{{ resizeFrame.width }}px</span>
      <span
        v-for="dir in RESIZE_DIRS"
        :key="dir"
        :class="['editor-img-resize-handle', 'is-' + dir]"
        @pointerdown.stop.prevent="startResize($event, dir)"
      ></span>
    </div>
  </Teleport>
</template>

<script setup>
import axios from 'axios'
import { QuillEditor, Quill } from "@vueup/vue-quill"
import "@vueup/vue-quill/dist/vue-quill.snow.css"
import { getToken } from "@/utils/auth"
import { computed, watch, reactive, ref, nextTick, onMounted, onBeforeUnmount, toRaw } from 'vue'
import { useFormItem } from 'element-plus'

// 注册字体白名单（Quill 默认仅 serif、monospace），供工具栏字体下拉使用
const Font = Quill.import("formats/font")
Font.whitelist = ["songti", "fangsong", "kaiti", "heiti", "yahei", "serif", "monospace"]
Quill.register(Font, true)

// 公众号图片为 mmbiz.qpic.cn 直链且校验 Referer，未声明 referrerpolicy 时只返回占位提示图。
// Quill 原生 image blot 只保留 alt/height/width，这里扩展该属性并在创建节点时注入，保证粘贴与回填都能正常显示。
const ImageBlot = Quill.import("formats/image")
class WxImageBlot extends ImageBlot {
  static create(value) {
    const node = super.create(value)
    if (typeof value === "string" && value.indexOf("qpic.cn") > -1) {
      node.setAttribute("referrerpolicy", "no-referrer")
    }
    return node
  }

  static formats(domNode) {
    const formats = super.formats(domNode) || {}
    const policy = domNode.getAttribute("referrerpolicy")
    if (policy) {
      formats.referrerpolicy = policy
    } else if ((domNode.getAttribute("src") || "").indexOf("qpic.cn") > -1) {
      // 粘贴/转换时原始节点尚未携带属性，这里补默认值，重建 DOM 时会通过 format 写入
      formats.referrerpolicy = "no-referrer"
    }
    return formats
  }

  format(name, value) {
    if (name === "referrerpolicy") {
      if (value) {
        this.domNode.setAttribute(name, value)
      } else {
        this.domNode.removeAttribute(name)
      }
      return
    }
    super.format(name, value)
  }
}
Quill.register(WxImageBlot, true)

// 历史数据未带属性，回填前先注入，避免浏览器带 Referer 请求后拿到占位图；
// 公众号粘贴的图片常为懒加载占位图，真实地址在 data-src，一并提升为 src
function withWxImgPolicy(html) {
  if (!html || html.indexOf("qpic.cn") === -1) return html
  return html.replace(/<img\b[^>]*>/gi, (match) => {
    let out = match
    const dataSrc = out.match(/\bdata-src="([^"]+)"/i)
    if (dataSrc && dataSrc[1].indexOf("qpic.cn") > -1) {
      out = out.replace(/\ssrc="[^"]*"/i, ` src="${dataSrc[1]}"`)
    }
    if (out.indexOf("qpic.cn") > -1 && out.indexOf("referrerpolicy") === -1) {
      out = out.replace(/^<img/i, '<img referrerpolicy="no-referrer"')
    }
    return out
  })
}

const { proxy } = getCurrentInstance()

const quillEditorRef = ref()
const uploadUrl = ref(import.meta.env.VITE_APP_BASE_API + "/common/upload") // 上传的图片服务器地址
const headers = ref({
  Authorization: "Bearer " + getToken()
})

const props = defineProps({
  /* 编辑器的内容 */
  modelValue: {
    type: String,
  },
  /* 高度 */
  height: {
    type: Number,
    default: null,
  },
  /* 最小高度 */
  minHeight: {
    type: Number,
    default: null,
  },
  /* 最大高度（内容超出时编辑器内部滚动） */
  maxHeight: {
    type: Number,
    default: null,
  },
  /* 只读 */
  readOnly: {
    type: Boolean,
    default: false,
  },
  /* 上传文件大小限制(MB) */
  fileSize: {
    type: Number,
    default: 5,
  },
  /* 类型（base64格式、url格式） */
  type: {
    type: String,
    default: "url",
  },
  /* 图片是否可拖拽调整尺寸 */
  imageResizable: {
    type: Boolean,
    default: true,
  }
})

const emit = defineEmits(['update:modelValue'])

// 获取 elForm / elFormItem 状态
const { form, formItem } = useFormItem();

// 综合判断是否只读
const isReadOnly = computed(() => {
  return props.readOnly || form?.disabled || formItem?.disabled;
});

const options = ref({
  theme: "snow",
  bounds: document.body,
  debug: "warn",
  modules: {
    // 工具栏配置
    toolbar: [
      ["bold", "italic", "underline", "strike"],      // 加粗 斜体 下划线 删除线
      ["blockquote", "code-block"],                   // 引用  代码块
      [{ list: "ordered" }, { list: "bullet" }],      // 有序、无序列表
      [{ indent: "-1" }, { indent: "+1" }],           // 缩进
      [{ font: ["songti", "fangsong", "kaiti", "heiti", "yahei", "serif", "monospace"] }],  // 字体
      [{ size: ["small", false, "large", "huge"] }],  // 字体大小
      [{ header: [1, 2, 3, 4, 5, 6, false] }],        // 标题
      [{ color: [] }, { background: [] }],            // 字体颜色、字体背景颜色
      [{ align: [] }],                                // 对齐方式
      ["clean"],                                      // 清除文本格式
      ["link", "image", "video"]                      // 链接、图片、视频
    ],
  },
  placeholder: "请输入内容",
  readOnly: isReadOnly.value
})

// 监听只读状态变化
watch(isReadOnly, (val) => {
  options.value.readOnly = val;
  if (val) hideResizeFrame()
})

const styles = computed(() => {
  let style = {}
  if (props.minHeight) {
    style.minHeight = `${props.minHeight}px`
  }
  if (props.maxHeight) {
    style.maxHeight = `${props.maxHeight}px`
  }
  if (props.height) {
    style.height = `${props.height}px`
  }
  return style
})

const content = ref("")
watch(() => props.modelValue, (v) => {
  if (v !== content.value) {
    content.value = v == undefined ? "<p></p>" : withWxImgPolicy(v)
  }
  nextTick(updateResizeFrame)
}, { immediate: true })

// ===== 图片尺寸拖拽 =====
const RESIZE_DIRS = ['nw', 'n', 'ne', 'e', 'se', 's', 'sw', 'w']
const resizeLayerRef = ref(null)
const resizeFrame = reactive({ visible: false, width: 0, style: {} })
let activeImg = null
let dragState = null
// 多图上传时记录插入锚点，保证同一批图片按上传完成顺序连续插入
let pendingInsertIndex = null
let pendingInsertedCount = 0

function getQuill() {
  if (!quillEditorRef.value) return null
  return toRaw(quillEditorRef.value).getQuill()
}

function handleTextChange() {
  emit('update:modelValue', content.value)
  updateResizeFrame()
}

// 浮层跟随图片位置（fixed + Teleport，滚动/缩放时时重算）
function updateResizeFrame() {
  if (!resizeFrame.visible) return
  if (!activeImg || !activeImg.isConnected || isReadOnly.value || !props.imageResizable) {
    hideResizeFrame()
    return
  }
  const rect = activeImg.getBoundingClientRect()
  resizeFrame.width = Math.round(rect.width)
  resizeFrame.style = {
    left: `${rect.left}px`,
    top: `${rect.top}px`,
    width: `${rect.width}px`,
    height: `${rect.height}px`
  }
}

function hideResizeFrame() {
  resizeFrame.visible = false
  activeImg = null
}

function handleRootClick(e) {
  if (isReadOnly.value || !props.imageResizable) return
  if (e.target && e.target.tagName === 'IMG') {
    activeImg = e.target
    resizeFrame.visible = true
    updateResizeFrame()
  }
}

function handleDocumentPointerDown(e) {
  if (!resizeFrame.visible) return
  const target = e.target
  // 点击图片（含切换到另一张图）交由 click 处理，其余区域关闭浮层
  if (target && target.tagName === 'IMG') return
  if (resizeLayerRef.value && resizeLayerRef.value.contains(target)) return
  hideResizeFrame()
}

function startResize(e, dir) {
  if (!activeImg || isReadOnly.value) return
  const rect = activeImg.getBoundingClientRect()
  if (!rect.width || !rect.height) return
  dragState = {
    dir,
    startX: e.clientX,
    startY: e.clientY,
    startW: rect.width,
    ratio: rect.width / rect.height
  }
  document.body.classList.add('editor-img-resizing')
  window.addEventListener('pointermove', handleResizeMove)
  window.addEventListener('pointerup', handleResizeEnd, { once: true })
}

function handleResizeMove(e) {
  if (!dragState || !activeImg) return
  const { dir, startX, startY, startW, ratio } = dragState
  const dx = e.clientX - startX
  const dy = e.clientY - startY
  let deltaW = 0
  if (dir === 'e') {
    deltaW = dx
  } else if (dir === 'w') {
    deltaW = -dx
  } else if (dir === 's') {
    deltaW = dy * ratio
  } else if (dir === 'n') {
    deltaW = -dy * ratio
  } else {
    // 四角：横向与纵向拖动幅度取大者，等比缩放不变形
    const horizontal = dir.indexOf('e') > -1 ? dx : -dx
    const vertical = (dir.indexOf('s') > -1 ? dy : -dy) * ratio
    deltaW = Math.abs(horizontal) >= Math.abs(vertical) ? horizontal : vertical
  }
  const quill = getQuill()
  const maxWidth = Math.max(120, quill ? quill.root.clientWidth : startW)
  const nextW = Math.round(Math.min(maxWidth, Math.max(40, startW + deltaW)))
  // 只保留 width 属性，高度自适应，Quill 2 的 image blot 会保留 width 属性
  activeImg.setAttribute('width', nextW)
  activeImg.removeAttribute('height')
  updateResizeFrame()
}

function handleResizeEnd() {
  window.removeEventListener('pointermove', handleResizeMove)
  document.body.classList.remove('editor-img-resizing')
  const img = activeImg
  dragState = null
  if (img) commitImageWidth(img)
  updateResizeFrame()
}

// 将拖拽结果写回编辑器内容（formatText 会触发 textChange，同步 v-model）
function commitImageWidth(img) {
  const quill = getQuill()
  if (!quill) return
  const width = img.getAttribute('width')
  if (!width) return
  const blot = Quill.find(img)
  if (blot) {
    try {
      const index = quill.getIndex(blot)
      quill.formatText(index, 1, { width }, 'user')
    } catch (err) {
      // 无法定位 blot 时走下方 HTML 同步兜底
    }
  }
  const html = quill.root.innerHTML
  if (html !== content.value) {
    content.value = html
    emit('update:modelValue', html)
  }
}

// 记录本次上传批次的插入锚点
function rememberInsertIndex(quill) {
  const range = quill.getSelection()
  pendingInsertIndex = range ? range.index : Math.max(0, quill.getLength() - 1)
  pendingInsertedCount = 0
}

function resolveInsertIndex(quill) {
  if (pendingInsertIndex == null) {
    const range = quill.getSelection()
    pendingInsertIndex = range ? range.index : Math.max(0, quill.getLength() - 1)
    pendingInsertedCount = 0
  }
  return Math.min(pendingInsertIndex + pendingInsertedCount, Math.max(0, quill.getLength() - 1))
}

// 如果设置了上传地址则自定义图片上传事件
onMounted(() => {
  const quill = getQuill()
  if (quill) {
    quill.root.addEventListener('click', handleRootClick)
    document.addEventListener('pointerdown', handleDocumentPointerDown, true)
    window.addEventListener('scroll', updateResizeFrame, true)
    window.addEventListener('resize', updateResizeFrame)
  }
  if (props.type == 'url' && quill) {
    let editorQuill = quill
    let toolbar = editorQuill.getModule("toolbar")
    toolbar.addHandler("image", (value) => {
      if (value) {
        rememberInsertIndex(editorQuill)
        proxy.$refs.uploadRef.click()
      } else {
        editorQuill.format("image", false)
      }
    })
    editorQuill.root.addEventListener('paste', handlePasteCapture, true)
  }
})

onBeforeUnmount(() => {
  const quill = getQuill()
  if (quill) {
    quill.root.removeEventListener('click', handleRootClick)
    quill.root.removeEventListener('paste', handlePasteCapture, true)
  }
  document.removeEventListener('pointerdown', handleDocumentPointerDown, true)
  window.removeEventListener('scroll', updateResizeFrame, true)
  window.removeEventListener('resize', updateResizeFrame)
  window.removeEventListener('pointermove', handleResizeMove)
  document.body.classList.remove('editor-img-resizing')
})

// 上传前校检格式和大小
function handleBeforeUpload(file) {
  const type = ["image/jpeg", "image/jpg", "image/png", "image/svg"]
  const isJPG = type.includes(file.type)
  //检验文件格式
  if (!isJPG) {
    proxy.$modal.msgError(`图片格式错误!`)
    return false
  }
  // 校检文件大小
  if (props.fileSize) {
    const isLt = file.size / 1024 / 1024 < props.fileSize
    if (!isLt) {
      proxy.$modal.msgError(`上传文件大小不能超过 ${props.fileSize} MB!`)
      return false
    }
  }
  return true
}

// 上传成功处理（支持一次选择多张：按上传完成顺序依次插入到锚点之后）
function handleUploadSuccess(res, file) {
  // 如果上传成功
  if (res.code == 200) {
    const quill = getQuill()
    if (!quill) return
    const length = resolveInsertIndex(quill)
    // 插入图片，res.fileName 为服务器返回的图片链接地址
    quill.insertEmbed(length, "image", import.meta.env.VITE_APP_BASE_API + res.fileName)
    pendingInsertedCount += 1
    // 调整光标到最后
    quill.setSelection(length + 1)
  } else {
    proxy.$modal.msgError("图片插入失败")
  }
}

// 上传失败处理
function handleUploadError() {
  proxy.$modal.msgError("图片插入失败")
}

// 复制粘贴图片处理（支持一次粘贴多张）
function handlePasteCapture(e) {
  const clipboard = e.clipboardData || window.clipboardData
  if (!clipboard || !clipboard.items) return
  const images = []
  for (let i = 0; i < clipboard.items.length; i++) {
    const item = clipboard.items[i]
    if (item.type.indexOf('image') !== -1) {
      const file = item.getAsFile()
      if (file) images.push(file)
    }
  }
  if (!images.length) return
  e.preventDefault()
  // 粘贴位置作为本批次插入锚点，避免多张图片互相覆盖
  const quill = getQuill()
  if (quill) rememberInsertIndex(quill)
  images.forEach(file => insertImage(file))
}

function insertImage(file) {
  const formData = new FormData()
  formData.append("file", file)
  axios.post(uploadUrl.value, formData, { headers: { "Content-Type": "multipart/form-data", Authorization: headers.value.Authorization } }).then(res => {
    handleUploadSuccess(res.data)
  })
}
</script>

<style>
.editor-img-uploader {
  display: none;
}
.editor, .ql-toolbar {
  white-space: pre-wrap !important;
  line-height: normal !important;
}
.quill-img {
  display: none;
}
.ql-snow .ql-tooltip[data-mode="link"]::before {
  content: "请输入链接地址:";
}
.ql-snow .ql-tooltip.ql-editing a.ql-action::after {
  border-right: 0px;
  content: "保存";
  padding-right: 0px;
}
.ql-snow .ql-tooltip[data-mode="video"]::before {
  content: "请输入视频地址:";
}
.ql-snow .ql-picker.ql-size .ql-picker-label::before,
.ql-snow .ql-picker.ql-size .ql-picker-item::before {
  content: "14px";
}
.ql-snow .ql-picker.ql-size .ql-picker-label[data-value="small"]::before,
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value="small"]::before {
  content: "10px";
}
.ql-snow .ql-picker.ql-size .ql-picker-label[data-value="large"]::before,
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value="large"]::before {
  content: "18px";
}
.ql-snow .ql-picker.ql-size .ql-picker-label[data-value="huge"]::before,
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value="huge"]::before {
  content: "32px";
}
.ql-snow .ql-picker.ql-header .ql-picker-label::before,
.ql-snow .ql-picker.ql-header .ql-picker-item::before {
  content: "文本";
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="1"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="1"]::before {
  content: "标题1";
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="2"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="2"]::before {
  content: "标题2";
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="3"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="3"]::before {
  content: "标题3";
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="4"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="4"]::before {
  content: "标题4";
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="5"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="5"]::before {
  content: "标题5";
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="6"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="6"]::before {
  content: "标题6";
}
.ql-snow .ql-picker.ql-font .ql-picker-label::before,
.ql-snow .ql-picker.ql-font .ql-picker-item::before {
  content: "标准字体";
}
.ql-snow .ql-picker.ql-font .ql-picker-label[data-value="serif"]::before,
.ql-snow .ql-picker.ql-font .ql-picker-item[data-value="serif"]::before {
  content: "衬线字体";
}
.ql-snow .ql-picker.ql-font .ql-picker-label[data-value="monospace"]::before,
.ql-snow .ql-picker.ql-font .ql-picker-item[data-value="monospace"]::before {
  content: "等宽字体";
}
.ql-snow .ql-picker.ql-font .ql-picker-label[data-value="songti"]::before,
.ql-snow .ql-picker.ql-font .ql-picker-item[data-value="songti"]::before {
  content: "宋体";
  font-family: "SimSun", "宋体", "Songti SC", serif;
}
.ql-snow .ql-picker.ql-font .ql-picker-label[data-value="fangsong"]::before,
.ql-snow .ql-picker.ql-font .ql-picker-item[data-value="fangsong"]::before {
  content: "仿宋";
  font-family: "FangSong", "仿宋", "STFangsong", serif;
}
.ql-snow .ql-picker.ql-font .ql-picker-label[data-value="kaiti"]::before,
.ql-snow .ql-picker.ql-font .ql-picker-item[data-value="kaiti"]::before {
  content: "楷体";
  font-family: "KaiTi", "楷体", "STKaiti", serif;
}
.ql-snow .ql-picker.ql-font .ql-picker-label[data-value="heiti"]::before,
.ql-snow .ql-picker.ql-font .ql-picker-item[data-value="heiti"]::before {
  content: "黑体";
  font-family: "SimHei", "黑体", "Heiti SC", sans-serif;
}
.ql-snow .ql-picker.ql-font .ql-picker-label[data-value="yahei"]::before,
.ql-snow .ql-picker.ql-font .ql-picker-item[data-value="yahei"]::before {
  content: "微软雅黑";
  font-family: "Microsoft YaHei", "微软雅黑", "PingFang SC", sans-serif;
}
/* 编辑器内字体渲染（Quill 以 ql-font-xxx class 记录字体，需配套 CSS） */
.ql-editor .ql-font-songti { font-family: "SimSun", "宋体", "Songti SC", serif; }
.ql-editor .ql-font-fangsong { font-family: "FangSong", "仿宋", "STFangsong", serif; }
.ql-editor .ql-font-kaiti { font-family: "KaiTi", "楷体", "STKaiti", serif; }
.ql-editor .ql-font-heiti { font-family: "SimHei", "黑体", "Heiti SC", sans-serif; }
.ql-editor .ql-font-yahei { font-family: "Microsoft YaHei", "微软雅黑", "PingFang SC", sans-serif; }

/* 编辑器内图片默认不超出内容宽度，拖拽调整后的宽度以 width 属性记录 */
.editor .ql-editor img {
  max-width: 100%;
}

/* 编辑器最大高度：继承容器 max-height，内容超出时在编辑区内部滚动 */
.editor .ql-editor {
  max-height: inherit;
}

/* ===== 图片尺寸调整浮层（fixed + Teleport 渲染到 body） ===== */
.editor-img-resize-layer {
  position: fixed;
  z-index: 3000;
  border: 1px solid #409eff;
  box-sizing: border-box;
  pointer-events: none;
}
.editor-img-resize-size {
  position: absolute;
  left: 50%;
  top: -24px;
  transform: translateX(-50%);
  padding: 3px 6px;
  background: rgba(0, 0, 0, 0.7);
  color: #fff;
  font-size: 12px;
  line-height: 1;
  border-radius: 3px;
  white-space: nowrap;
}
.editor-img-resize-handle {
  position: absolute;
  width: 10px;
  height: 10px;
  background: #fff;
  border: 1px solid #409eff;
  border-radius: 2px;
  box-sizing: border-box;
  pointer-events: auto;
}
.editor-img-resize-handle.is-nw { left: -5px; top: -5px; cursor: nwse-resize; }
.editor-img-resize-handle.is-n { left: 50%; top: -5px; margin-left: -5px; cursor: ns-resize; }
.editor-img-resize-handle.is-ne { right: -5px; top: -5px; cursor: nesw-resize; }
.editor-img-resize-handle.is-e { right: -5px; top: 50%; margin-top: -5px; cursor: ew-resize; }
.editor-img-resize-handle.is-se { right: -5px; bottom: -5px; cursor: nwse-resize; }
.editor-img-resize-handle.is-s { left: 50%; bottom: -5px; margin-left: -5px; cursor: ns-resize; }
.editor-img-resize-handle.is-sw { left: -5px; bottom: -5px; cursor: nesw-resize; }
.editor-img-resize-handle.is-w { left: -5px; top: 50%; margin-top: -5px; cursor: ew-resize; }
body.editor-img-resizing {
  user-select: none;
}
</style>
