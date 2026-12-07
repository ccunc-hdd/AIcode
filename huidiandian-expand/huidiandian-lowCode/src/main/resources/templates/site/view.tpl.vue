<template>
  <div class="site-view-page"
    :style="{ '--site-primary': THEME_COLOR, '--site-primary-rgb': primaryRgb, '--el-color-primary': THEME_COLOR }">
    <!-- 返回行：返回列表 + 模块名（结构参考游客端表单页） -->
    <div class="view-toolbar">
      <el-button text class="back-btn" @click="goBack">&lt; 返回列表</el-button>
      <span class="view-crumb">{{ MODULE_NAME }}</span>
    </div>

    <div v-if="loading" class="view-empty">
      <el-icon class="is-loading"><Loading /></el-icon> 数据加载中...
    </div>
    <el-empty v-else-if="!detail" description="未找到相关数据">
      <el-button type="primary" @click="goBack">返回列表</el-button>
    </el-empty>

    <main v-else class="view-card">
      <!-- 标题区：标题 + 副标题 + 上区信息行 -->
      <h1 class="view-title">{{ titleText }}</h1>
      <p v-if="subtitleText" class="view-subtitle">{{ subtitleText }}</p>
      <div v-if="metaItems.length" class="view-meta">
        <span v-for="m in metaItems" :key="m.key" class="view-meta-item">
          <em class="view-meta-label">{{ m.label }}</em>
          <span class="view-meta-text">{{ m.text }}</span>
        </span>
      </div>

      <div class="view-rule"></div>

      <!-- 多行文本（不展示字段标签） -->
      <div v-for="f in textareaFields" :key="'ta-' + f.name" class="view-sec">
        <p class="view-pre">{{ detail[f.name] }}</p>
      </div>

      <!-- 其余字段：两列信息网格 -->
      <div v-if="simpleFields.length" class="view-sec">
        <div class="view-info-grid">
          <div v-for="f in simpleFields" :key="'s-' + f.name" class="view-info-item">
            <span class="view-info-label">{{ f.label }}</span>
            <span class="view-info-value">
              <a v-if="isLinkValue(f)" :href="String(detail[f.name])" target="_blank" rel="noopener"
                class="view-link">{{ detail[f.name] }}</a>
              <template v-else>{{ formatValue(f) }}</template>
            </span>
          </div>
        </div>
      </div>

      <!-- 视频 -->
      <div v-for="f in videoFields" :key="'v-' + f.name" class="view-sec">
        <h3 class="view-sec-title">{{ f.label }}</h3>
        <video v-if="mediaUrlOf(detail[f.name])" :src="mediaUrlOf(detail[f.name])" controls
          class="view-player"></video>
        <p v-else class="view-pre">{{ detail[f.name] }}</p>
      </div>

      <!-- 音频 -->
      <div v-for="f in audioFields" :key="'a-' + f.name" class="view-sec">
        <h3 class="view-sec-title">{{ f.label }}</h3>
        <audio v-if="mediaUrlOf(detail[f.name])" :src="mediaUrlOf(detail[f.name])" controls
          class="view-player view-audio"></audio>
        <p v-else class="view-pre">{{ detail[f.name] }}</p>
      </div>

      <!-- 图片：单图直接展示，多图轮播（结构与游客端表单页一致） -->
      <div v-for="f in imageFields" :key="'i-' + f.name" class="view-sec view-gallery">
        <h3 v-if="imageFields.length > 1" class="view-sec-title">{{ f.label }}</h3>
        <el-carousel v-if="urlsOf(detail[f.name]).length > 1" :interval="4000" arrow="hover"
          indicator-position="outside" height="380px">
          <el-carousel-item v-for="(u, ui) in urlsOf(detail[f.name])" :key="ui">
            <el-image :src="u" fit="cover" :preview-src-list="urlsOf(detail[f.name])" :initial-index="ui"
              preview-teleported class="view-carousel-img" />
          </el-carousel-item>
        </el-carousel>
        <div v-else class="view-single-img-wrap">
          <el-image :src="urlsOf(detail[f.name])[0]" fit="contain" :preview-src-list="urlsOf(detail[f.name])"
            preview-teleported class="view-single-img" />
        </div>
      </div>

      <!-- 正文详情 -->
      <div v-for="f in editorFields" :key="'e-' + f.name" class="view-sec">
        <div class="view-rich" v-html="detail[f.name]"></div>
      </div>

      <!-- 附件资料：文件名/大小联查 sys_file，支持在线预览与下载 -->
      <div v-if="attachGroups.length" class="view-sec view-attach-sec">
        <h3 class="view-sec-title">附件资料</h3>
        <div v-for="g in attachGroups" :key="'f-' + g.name" class="view-attach-group">
          <div v-for="(fl, fi) in g.files" :key="fi" class="view-file-item">
            <span class="view-file-badge">{{ extOf(fl.name) }}</span>
            <span class="view-file-info">
              <span class="view-file-name">{{ fl.name }}</span>
              <span v-if="fmtSize(fl.size)" class="view-file-size">{{ fmtSize(fl.size) }}</span>
            </span>
            <button v-if="fl.id && fileKindOf(fl.name)" type="button" class="view-file-btn"
              @click.stop="previewFile(fl)">预览</button>
            <button v-if="fl.id" type="button" class="view-file-btn view-file-btn-primary"
              @click.stop="downloadFile(fl)">下载</button>
            <a v-else-if="fl.url" :href="fl.url" target="_blank" rel="noopener"
              class="view-file-btn view-file-btn-primary">下载</a>
          </div>
        </div>
      </div>
    </main>

    <!-- 附件在线预览弹层（Blob 预览，避免直接打开媒体流地址乱码） -->
    <el-dialog v-model="previewVisible" :title="previewState.name || '文件预览'" width="90%" top="6vh" append-to-body
      class="view-preview-dialog" @closed="closePreview">
      <img v-if="previewState.kind === 'image'" :src="previewState.url" class="view-preview-media" alt="" />
      <video v-else-if="previewState.kind === 'video'" :src="previewState.url" controls class="view-preview-media"></video>
      <audio v-else-if="previewState.kind === 'audio'" :src="previewState.url" controls class="view-preview-audio"></audio>
      <iframe v-else-if="previewState.kind === 'iframe'" :src="previewState.url" class="view-preview-frame"
        title="文件预览"></iframe>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Loading } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

// 模块与数据服务（由「站点管理-一键生成」固化）
const MODULE_NAME = '@@MODULE_NAME@@'
const SITE_CODE = '@@SITE_CODE@@'
const SITE_DISPLAY_NAME = @@SITE_DISPLAY_NAME_JSON@@
const THEME_COLOR = @@THEME_COLOR_JSON@@
const TABLE_NAME = '@@TABLE_NAME@@'
const LIST_PAGE_CODE = '@@LIST_PAGE_CODE@@'
const DETAIL_SERVICE = '@@DETAIL_SERVICE@@'
const FILE_SERVICE = '@@FILE_SERVICE@@'
const DETAIL_FIELDS = @@DETAIL_FIELDS_JSON@@
const LIST_FIELDS = @@LIST_FIELDS_JSON@@
const TITLE_FIELD = '@@TITLE_FIELD@@'
const DATE_FIELD = '@@DATE_FIELD@@'

const appId = (() => {
  const m = route.path.match(/^\/app\/([^/]+)/)
  return m ? decodeURIComponent(m[1]) : ''
})()
const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path)
const pageRoot = computed(() => (appId ? '/app/' + appId : '') + '/portal/site/' + SITE_CODE)

/* ---------- 主题色 ---------- */
function hexToRgbText(hex) {
  let s = String(hex || '#1677ff').replace('#', '')
  if (s.length === 3) s = s.split('').map(c => c + c).join('')
  const n = parseInt(s, 16)
  if (isNaN(n)) return '22, 119, 255'
  return [(n >> 16) & 255, (n >> 8) & 255, n & 255].join(', ')
}
const primaryRgb = hexToRgbText(THEME_COLOR)

const detail = ref(null)
const loading = ref(false)

/* ---------- 通用工具 ---------- */
function fmtDate(v) {
  if (v == null || v === '') return '--'
  const s = String(v)
  return s.length > 10 ? s.slice(0, 10) : s
}
function fmtSwitch(v) {
  const sv = String(v == null ? '' : v).toLowerCase()
  if (sv === '1' || sv === 'true') return '是'
  if (sv === '0' || sv === 'false' || sv === '') return '否'
  return String(v)
}
function fmtSize(bytes) {
  const n = Number(bytes)
  if (bytes == null || bytes === '' || isNaN(n) || n <= 0) return ''
  if (n < 1024) return n + ' B'
  if (n < 1024 * 1024) return (n / 1024).toFixed(1) + ' KB'
  if (n < 1024 * 1024 * 1024) return (n / (1024 * 1024)).toFixed(1) + ' MB'
  return (n / (1024 * 1024 * 1024)).toFixed(2) + ' GB'
}
function hasMediaVal(val) {
  if (val == null) return false
  const s = String(val).trim()
  return s !== '' && s !== '[]' && s !== '{}' && s !== 'null' && s !== 'undefined'
}
function looksUrl(u) {
  return /^(https?:)?\/\//.test(u) || /^data:/.test(u) || /^\/(profile|common|lowCode)\//.test(u)
}
function parseItems(val) {
  if (val == null || val === '') return []
  const s = String(val).trim()
  if (s.startsWith('[')) {
    try {
      const arr = JSON.parse(s)
      return Array.isArray(arr) ? arr : []
    } catch (e) { return [] }
  }
  if (s.startsWith('{')) {
    try { return [JSON.parse(s)] } catch (e) { return [] }
  }
  return []
}
function toMediaUrl(id) {
  return '/lowCode/file/preview?id=' + id + '&appId=' + appId
}
function urlsOf(val) {
  if (val == null) return []
  const s = String(val).trim()
  if (looksUrl(s)) return [s]
  // 纯文件 ID（业务表存 sys_file 雪花 ID）：映射为流接口地址
  if (/^\d+$/.test(s)) return [toMediaUrl(s)]
  // 平台上传组件多值格式：逗号分隔的 ID/URL 串（多图）
  if (s.indexOf(',') > -1) {
    return s.split(',').map(t => t.trim()).filter(Boolean)
      .map(t => (looksUrl(t) ? t : (/^\d+$/.test(t) ? toMediaUrl(t) : ''))).filter(Boolean)
  }
  return parseItems(val).map(it => {
    if (it == null) return ''
    if (typeof it === 'string') {
      const t = it.trim()
      return looksUrl(t) ? t : (/^\d+$/.test(t) ? toMediaUrl(t) : '')
    }
    if (typeof it === 'number') return toMediaUrl(String(it))
    return it.url || it.src || it.fileUrl || ''
  }).filter(Boolean)
}
function mediaUrlOf(val) {
  const arr = urlsOf(val)
  return arr.length > 0 ? arr[0] : ''
}
function extOf(name) {
  const ext = String((name || '').split('.').pop() || '').toLowerCase()
  return ext && ext !== String(name || '').toLowerCase() ? ext.slice(0, 4) : 'file'
}

/* ---------- 字段分类 ---------- */
const compOf = (f) => String((f && f.componentType) || '').toLowerCase()
const IMAGE_COMPS = ['image-upload', 'image', 'upload-image']
const FILE_COMPS = ['upload', 'upload-file', 'file']
const EDITOR_COMPS = ['editor', 'code-editor']
const SELECT_COMPS = ['select', 'radio', 'cascader', 'tree-select', 'transfer', 'checkbox', 'checkbox-group', 'dept', 'city-select']
const DATE_COMPS = ['date-picker', 'time-picker', 'time-select', 'datetime']
const isImageField = (f) => IMAGE_COMPS.includes(compOf(f))
const isFileField = (f) => FILE_COMPS.includes(compOf(f))
const isVideoField = (f) => compOf(f) === 'video'
const isAudioField = (f) => compOf(f) === 'audio'
const isEditorField = (f) => EDITOR_COMPS.includes(compOf(f))
const isTextareaField = (f) => compOf(f) === 'textarea'
const isMediaField = (f) => isImageField(f) || isFileField(f) || isVideoField(f) || isAudioField(f)

const subtitleField = DETAIL_FIELDS.find(f => f.name === 'subtitle' && !isMediaField(f)) || null

const filledFields = computed(() => {
  if (!detail.value) return []
  return DETAIL_FIELDS.filter(f => hasMediaVal(detail.value[f.name]))
})

function cellText(f) {
  const raw = detail.value[f.name]
  if (raw == null || raw === '') return ''
  const comp = compOf(f)
  if (comp === 'switch') return fmtSwitch(raw)
  if (SELECT_COMPS.includes(comp)) {
    const nameVal = detail.value[f.name + 'Name']
    if (nameVal != null && nameVal !== '') return String(nameVal)
    const s = String(raw)
    // 无名称映射的纯数字选项值展示意义有限，信息行跳过
    return /^\d+$/.test(s) ? '' : s
  }
  if (DATE_COMPS.includes(comp) || /date|time/.test(comp)) return fmtDate(raw)
  const s = String(raw)
  return s.length > 40 ? s.slice(0, 40) + '...' : s
}

/* 上区信息行：日期 + 列表显示字段（含标题/日期/媒体/大文本的字段剔除） */
const dateMeta = computed(() => {
  if (!DATE_FIELD || !detail.value) return null
  const raw = detail.value[DATE_FIELD]
  if (raw == null || raw === '') return null
  const f = DETAIL_FIELDS.find(x => x.name === DATE_FIELD)
  return { key: DATE_FIELD, label: f ? f.label : '日期', text: fmtDate(raw) }
})
const metaItems = computed(() => {
  if (!detail.value) return []
  const items = []
  if (dateMeta.value) items.push(dateMeta.value)
  const exclude = new Set([TITLE_FIELD, DATE_FIELD, subtitleField ? subtitleField.name : ''])
  for (const f of LIST_FIELDS) {
    if (items.length >= 5) break
    if (exclude.has(f.name)) continue
    if (isMediaField(f) || isTextareaField(f) || isEditorField(f)) continue
    const text = cellText(f)
    if (!text) continue
    items.push({ key: f.name, label: f.label, text })
  }
  return items
})

const titleText = computed(() => {
  if (detail.value && TITLE_FIELD && detail.value[TITLE_FIELD] != null && detail.value[TITLE_FIELD] !== '') {
    return String(detail.value[TITLE_FIELD])
  }
  const first = filledFields.value.find(f => !isMediaField(f) && !isTextareaField(f) && !isEditorField(f))
  return first ? String(detail.value[first.name]) : MODULE_NAME
})
const subtitleText = computed(() => {
  if (!detail.value || !subtitleField) return ''
  const v = detail.value[subtitleField.name]
  return v == null || v === '' ? '' : String(v)
})

const textareaFields = computed(() => filledFields.value.filter(isTextareaField))
const simpleFields = computed(() => {
  const exclude = new Set([TITLE_FIELD, DATE_FIELD, ...metaItems.value.map(m => m.key),
    subtitleField ? subtitleField.name : ''])
  return filledFields.value.filter(f =>
    !exclude.has(f.name) && !isMediaField(f) && !isTextareaField(f) && !isEditorField(f))
})
const videoFields = computed(() => filledFields.value.filter(f => isVideoField(f) && hasMediaVal(detail.value[f.name])))
const audioFields = computed(() => filledFields.value.filter(f => isAudioField(f) && hasMediaVal(detail.value[f.name])))
const imageFields = computed(() => filledFields.value.filter(f => isImageField(f) && urlsOf(detail.value[f.name]).length > 0))
const editorFields = computed(() => filledFields.value.filter(f => isEditorField(f) && hasMediaVal(detail.value[f.name])))

function formatValue(f) {
  const raw = detail.value[f.name]
  if (raw == null || raw === '') return '-'
  const comp = compOf(f)
  if (comp === 'switch') return fmtSwitch(raw)
  if (SELECT_COMPS.includes(comp)) {
    const nameVal = detail.value[f.name + 'Name']
    return nameVal != null && nameVal !== '' ? String(nameVal) : String(raw)
  }
  if (DATE_COMPS.includes(comp)) return fmtDate(raw)
  return String(raw)
}
const isLinkValue = (f) => /^(https?:)?\/\//.test(String((detail.value && detail.value[f.name]) || ''))

/* ---------- 附件 ---------- */
const fileFields = computed(() => DETAIL_FIELDS.filter(f => isFileField(f) && detail.value && hasMediaVal(detail.value[f.name])))
function filesOf(row, col) {
  if (!row) return []
  const val = row[col]
  // 附件 ID/文件名/大小由 loadAttachNames 异步回填（|| 分隔、与业务存储同序）
  const idsArr = (row[col + 'Ids'] ? String(row[col + 'Ids']).split('||') : []).map(s => s.trim()).filter(Boolean)
  const names = (row[col + 'Names'] ? String(row[col + 'Names']).split('||') : []).map(n => n.trim()).filter(Boolean)
  const sizesArr = row[col + 'Sizes'] != null && row[col + 'Sizes'] !== '' ? String(row[col + 'Sizes']).split('||') : []
  const sizeOf = (i) => {
    const t = sizesArr[i]
    return t != null && t !== '' && !isNaN(Number(t)) ? Number(t) : null
  }
  const s = String(val == null ? '' : val).trim()
  if (!s) return []
  const arr = parseItems(val)
  if (arr.length === 0) {
    if (looksUrl(s)) return [{ name: decodeURIComponent(s.split('/').pop() || s), url: s }]
    // 纯文件 ID 或逗号分隔多 ID（平台上传组件保存格式）：与联表文件名配对展示
    if (/^\d+(\s*,\s*\d+)*$/.test(s)) {
      const parts = s.split(',').map(t => t.trim()).filter(Boolean)
      return parts.map((id, i) => ({ id: id, name: names[i] || ('附件' + (i + 1)), size: sizeOf(i) }))
    }
    return [{ name: s }]
  }
  return arr.map((it, i) => {
    if (it == null) return null
    if (typeof it === 'string' || typeof it === 'number') {
      const t = String(it).trim()
      if (/^\d+$/.test(t)) return { id: t, name: names[i] || ('附件' + (i + 1)), size: sizeOf(i) }
      const u = looksUrl(t) ? t : ''
      return { name: u ? decodeURIComponent(u.split('/').pop() || u) : t, url: u, size: sizeOf(i) }
    }
    const u = it.url || it.src || it.fileUrl || ''
    const fid = it.id != null ? String(it.id) : ''
    return { id: fid, name: it.name || it.fileName || names[i] || ('附件' + (i + 1)), url: u, size: sizeOf(i) }
  }).filter(Boolean)
}
const attachGroups = computed(() =>
  fileFields.value.map(f => ({ name: f.name, files: filesOf(detail.value, f.name) })).filter(g => g.files.length))

const MIME_MAP = {
  png: 'image/png', jpg: 'image/jpeg', jpeg: 'image/jpeg', gif: 'image/gif', bmp: 'image/bmp', webp: 'image/webp', svg: 'image/svg+xml', ico: 'image/x-icon',
  mp3: 'audio/mpeg', wav: 'audio/wav', ogg: 'audio/ogg', m4a: 'audio/mp4', aac: 'audio/aac', flac: 'audio/flac',
  mp4: 'video/mp4', webm: 'video/webm', mov: 'video/quicktime', m4v: 'video/mp4', avi: 'video/x-msvideo', mkv: 'video/x-matroska',
  pdf: 'application/pdf', txt: 'text/plain', md: 'text/markdown', log: 'text/plain', json: 'application/json', xml: 'application/xml', csv: 'text/csv', html: 'text/html', htm: 'text/html',
  doc: 'application/msword', docx: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  xls: 'application/vnd.ms-excel', xlsx: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  ppt: 'application/vnd.ms-powerpoint', pptx: 'application/vnd.openxmlformats-officedocument.presentationml.presentation',
  zip: 'application/zip', rar: 'application/x-rar-compressed', '7z': 'application/x-7z-compressed', gz: 'application/gzip'
}
function mimeOf(ext) {
  return MIME_MAP[String(ext || '').toLowerCase()] || 'application/octet-stream'
}
const PREVIEW_KINDS = {
  image: ['png', 'jpg', 'jpeg', 'gif', 'bmp', 'webp', 'svg', 'ico'],
  video: ['mp4', 'webm', 'mov', 'm4v', 'avi', 'mkv'],
  audio: ['mp3', 'wav', 'ogg', 'm4a', 'aac', 'flac'],
  iframe: ['pdf', 'txt', 'md', 'log', 'json', 'xml', 'csv', 'html', 'htm']
}
function fileKindOf(name) {
  const ext = String((name || '').split('.').pop() || '').toLowerCase()
  const kinds = Object.keys(PREVIEW_KINDS)
  for (let i = 0; i < kinds.length; i++) {
    if (PREVIEW_KINDS[kinds[i]].indexOf(ext) >= 0) return kinds[i]
  }
  return ''
}
const previewVisible = ref(false)
const previewState = ref({ name: '', url: '', kind: '' })
const previewFile = async (fl) => {
  if (!fl || !fl.id) return
  const kind = fileKindOf(fl.name)
  if (!kind) return
  try {
    // 游客下载接口被权限拦截，改用匿名 preview 流 + Blob 前端组装
    const resp = await fetch(apiUrl(toMediaUrl(fl.id)))
    if (!resp.ok) return
    const buf = await resp.arrayBuffer()
    if (previewState.value.url) URL.revokeObjectURL(previewState.value.url)
    const blob = new Blob([buf], { type: mimeOf(String(fl.name).split('.').pop()) })
    previewState.value = { name: fl.name || '', url: URL.createObjectURL(blob), kind: kind }
    previewVisible.value = true
  } catch (e) {
    console.error('预览加载失败:', e)
  }
}
const closePreview = () => {
  previewVisible.value = false
  if (previewState.value.url) {
    URL.revokeObjectURL(previewState.value.url)
    previewState.value.url = ''
  }
}
const downloadFile = async (fl) => {
  if (!fl || !fl.id) return
  const name = fl.name || ('附件_' + fl.id)
  try {
    // 匿名 preview 流转 Blob 触发浏览器下载（download 接口对游客 403）
    const resp = await fetch(apiUrl(toMediaUrl(fl.id)))
    if (!resp.ok) return
    const blob = new Blob([await resp.arrayBuffer()], { type: mimeOf(String(name).split('.').pop()) })
    const objUrl = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = objUrl
    a.download = name
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    setTimeout(() => URL.revokeObjectURL(objUrl), 2000)
  } catch (e) {
    console.error('下载失败:', e)
  }
}

/* ---------- 数据加载 ---------- */
async function requestService(code, body) {
  const resp = await fetch(apiUrl('/api/lc/data-service/' + code), {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'X-App-Id': appId },
    body: JSON.stringify(body || {})
  })
  const json = await resp.json()
  if (json && json.code !== 200) throw new Error((json && json.msg) || '接口异常')
  return json && (json.data !== undefined ? json.data : json)
}
function pickDetail(data) {
  if (data == null) return null
  if (Array.isArray(data)) return data[0] || null
  if (Array.isArray(data.rows)) return data.rows[0] || null
  if (Array.isArray(data.records)) return data.records[0] || null
  if (data.data !== undefined) return pickDetail(data.data)
  return data.id != null ? data : null
}
const fetchDetail = async () => {
  const id = route.query.id
  if (id == null || id === '') return
  loading.value = true
  try {
    const data = await requestService(DETAIL_SERVICE, { id: id })
    detail.value = pickDetail(data)
    if (detail.value) {
      document.title = titleText.value + ' - ' + SITE_DISPLAY_NAME
      loadAttachNames()
    }
  } catch (e) {
    console.error('站点详情数据加载失败:', e)
    detail.value = null
  } finally {
    loading.value = false
  }
}
const loadAttachNames = async () => {
  if (!FILE_SERVICE || !detail.value) return
  for (const f of fileFields.value) {
    const raw = detail.value[f.name]
    // 附件可能是单 ID、逗号串或 JSON 数组串，统一拆出 ID 列表
    const ids = String(raw).replace(/[\[\]"]/g, '').split(',').map(s => s.trim()).filter(t => /^\d+$/.test(t))
    if (!ids.length) continue
    try {
      const data = await requestService(FILE_SERVICE, { ids: ids.join(',') })
      const list = Array.isArray(data) ? data : ((data && data.rows) || [])
      const byId = {}
      list.forEach(it => {
        if (it && it.id != null) byId[String(it.id)] = { name: it.original_name || '', size: it.file_size != null ? it.file_size : '' }
      })
      const pairs = ids.map(id => (byId[id] ? { id: id, name: byId[id].name, size: byId[id].size } : null)).filter(Boolean)
      if (pairs.length && detail.value) {
        // 按业务存储顺序回填（filesOf 依赖 detail.<col>Ids / <col>Names / <col>Sizes）
        detail.value[f.name + 'Ids'] = pairs.map(p => p.id).join('||')
        detail.value[f.name + 'Names'] = pairs.map(p => p.name).join('||')
        detail.value[f.name + 'Sizes'] = pairs.map(p => (p.size == null ? '' : String(p.size))).join('||')
      }
    } catch (e) {
      console.warn('附件信息加载失败:', f.name, e)
    }
  }
}

/* ---------- 跳转 ---------- */
const goBack = () => {
  router.push(pageRoot.value + '/dynamic/' + TABLE_NAME + '/' + LIST_PAGE_CODE)
}

onMounted(() => {
  document.title = MODULE_NAME + ' - ' + SITE_DISPLAY_NAME
  fetchDetail()
})
</script>

<style scoped>
.site-view-page {
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px 20px 48px;
  min-height: 60vh;
}

.view-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.back-btn {
  color: #4a6a8a;
  font-size: 14px;
  padding: 0;
}

.back-btn:hover {
  color: var(--site-primary, #1677ff);
}

.view-crumb {
  color: #8a94a6;
  font-size: 13px;
}

.view-card {
  background: #fff;
  border-radius: 12px;
  padding: 32px 36px 40px;
  box-shadow: 0 4px 20px rgba(31, 45, 61, 0.08);
}

.view-title {
  margin: 0;
  font-size: 28px;
  font-weight: 800;
  line-height: 1.35;
  word-break: break-word;
  background: linear-gradient(135deg, #1f2d3d 0%, var(--site-primary, #1677ff) 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
}

.view-subtitle {
  margin: 12px 0 0;
  font-size: 15px;
  color: #8a94a6;
  line-height: 1.6;
}

.view-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 22px;
  margin-top: 16px;
  font-size: 13px;
  color: #6a7a8a;
}

.view-meta-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.view-meta-label {
  font-style: normal;
  font-size: 12px;
  line-height: 20px;
  color: var(--site-primary, #1677ff);
  background: rgba(var(--site-primary-rgb, 22, 119, 255), 0.08);
  border-radius: 4px;
  padding: 0 8px;
}

.view-rule {
  height: 2px;
  margin: 20px 0 0;
  border-radius: 2px;
  background: linear-gradient(90deg, transparent, var(--site-primary, #1677ff),
      rgba(var(--site-primary-rgb, 22, 119, 255), 0.35), transparent);
  box-shadow: 0 0 10px rgba(var(--site-primary-rgb, 22, 119, 255), 0.25);
}

.view-sec {
  margin-top: 22px;
}

.view-sec-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0 0 12px;
  font-size: 16px;
  font-weight: 700;
  color: #1f2d3d;
}

.view-sec-title::before {
  content: '';
  width: 4px;
  height: 16px;
  border-radius: 2px;
  background: var(--site-primary, #1677ff);
}

.view-pre {
  margin: 0;
  padding: 14px 16px;
  font-size: 14px;
  color: #4a5a6a;
  line-height: 1.9;
  white-space: pre-wrap;
  word-break: break-word;
  background: #f7f9fc;
  border-left: 3px solid var(--site-primary, #1677ff);
  border-radius: 8px;
}

.view-info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px 26px;
}

.view-info-item {
  display: flex;
  align-items: baseline;
  gap: 10px;
  min-width: 0;
  padding: 6px 0;
  border-bottom: 1px dashed #f0f2f5;
}

.view-info-label {
  flex-shrink: 0;
  min-width: 84px;
  font-size: 13px;
  color: #8a94a6;
}

.view-info-value {
  flex: 1;
  min-width: 0;
  font-size: 14px;
  color: #2d3a4a;
  word-break: break-all;
}

.view-link {
  color: var(--site-primary, #1677ff);
  text-decoration: none;
}

.view-link:hover {
  text-decoration: underline;
}

.view-player {
  width: 100%;
  max-height: 420px;
  border-radius: 10px;
  background: #000;
  outline: none;
}

.view-audio {
  max-height: 54px;
  border-radius: 8px;
  background: transparent;
}

.view-single-img-wrap {
  display: flex;
  justify-content: center;
  background: #f7f9fc;
  border-radius: 10px;
  padding: 12px;
}

.view-single-img {
  max-width: 100%;
  max-height: 460px;
}

.view-single-img :deep(img) {
  max-height: 460px;
  object-fit: contain;
}

.view-carousel-img {
  width: 100%;
  height: 100%;
  display: block;
  border-radius: 10px;
  overflow: hidden;
  cursor: zoom-in;
}

.view-carousel-img :deep(img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.view-attach-sec {
  margin-top: 30px;
  padding-top: 20px;
  border-top: 2px dashed #e0e6ee;
}

.view-attach-group + .view-attach-group {
  margin-top: 10px;
}

.view-file-item {
  display: flex;
  align-items: center;
  gap: 12px;
  background: #f8fafd;
  border: 1px solid #e8eef5;
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 10px;
  transition: background 0.2s, box-shadow 0.2s;
}

.view-file-item:hover {
  background: #eef4fa;
  box-shadow: 0 2px 8px rgba(31, 45, 61, 0.08);
}

.view-file-badge {
  width: 42px;
  height: 42px;
  border-radius: 8px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  color: var(--site-primary, #1677ff);
  background: rgba(var(--site-primary-rgb, 22, 119, 255), 0.1);
}

.view-file-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.view-file-name {
  font-size: 14px;
  font-weight: 600;
  color: #2d3a4a;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.view-file-size {
  font-size: 12px;
  color: #8a94a6;
}

.view-file-btn {
  flex-shrink: 0;
  padding: 6px 14px;
  border-radius: 14px;
  border: none;
  background: transparent;
  color: var(--site-primary, #1677ff);
  font-size: 12px;
  cursor: pointer;
  text-decoration: none;
  transition: background 0.2s;
}

.view-file-btn:hover {
  background: rgba(var(--site-primary-rgb, 22, 119, 255), 0.1);
}

.view-file-btn-primary {
  background: var(--site-primary, #1677ff);
  color: #fff;
}

.view-file-btn-primary:hover {
  background: var(--site-primary, #1677ff);
  box-shadow: 0 2px 10px rgba(var(--site-primary-rgb, 22, 119, 255), 0.4);
  opacity: 0.9;
}

.view-preview-dialog :deep(.el-dialog__body) {
  padding: 10px 16px 16px;
}

.view-preview-media {
  max-width: 100%;
  max-height: 72vh;
  display: block;
  margin: 0 auto;
}

.view-preview-audio {
  width: 100%;
  outline: none;
}

.view-preview-frame {
  width: 100%;
  height: 70vh;
  border: 0;
  border-radius: 4px;
  background: #fff;
}

.view-empty {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 40px 0;
  color: #8a94a6;
  justify-content: center;
}

@media (max-width: 900px) {
  .view-card {
    padding: 22px 18px 28px;
  }

  .view-title {
    font-size: 21px;
  }

  .view-info-grid {
    grid-template-columns: 1fr;
  }

  .view-carousel-img :deep(img) {
    object-fit: contain;
  }
}
</style>

<style>
/* 正文富文本增强（Quill 编辑器产物）：非 scoped，统一收敛在 .site-view-page .view-rich 下 */
.site-view-page .view-rich {
  font-size: 14px;
  color: #4a5a6a;
  line-height: 1.8;
  word-break: break-word;
}

.site-view-page .view-rich strong {
  color: #1f2d3d;
  font-weight: 700;
}

.site-view-page .view-rich img,
.site-view-page .view-rich video,
.site-view-page .view-rich iframe {
  max-width: 100%;
}

.site-view-page .view-rich a {
  color: var(--site-primary, #1677ff);
  text-decoration: underline;
}

.site-view-page .view-rich blockquote {
  border-left: 4px solid #ccc;
  margin: 5px 0;
  padding-left: 16px;
}

.site-view-page .view-rich pre {
  margin: 5px 0;
  padding: 5px 10px;
  background-color: #23241f;
  color: #f8f8f2;
  border-radius: 3px;
  font-family: Monaco, Courier New, monospace;
  font-size: 13px;
  white-space: pre-wrap;
  overflow-x: auto;
}

.site-view-page .view-rich .ql-size-small { font-size: 0.75em; }
.site-view-page .view-rich .ql-size-large { font-size: 1.5em; }
.site-view-page .view-rich .ql-size-huge { font-size: 2.5em; }
.site-view-page .view-rich .ql-font-serif { font-family: Georgia, Times New Roman, serif; }
.site-view-page .view-rich .ql-font-monospace { font-family: Monaco, Courier New, monospace; }
.site-view-page .view-rich .ql-font-songti { font-family: "SimSun", "宋体", "Songti SC", serif; }
.site-view-page .view-rich .ql-font-fangsong { font-family: "FangSong", "仿宋", "STFangsong", serif; }
.site-view-page .view-rich .ql-font-kaiti { font-family: "KaiTi", "楷体", "STKaiti", serif; }
.site-view-page .view-rich .ql-font-heiti { font-family: "SimHei", "黑体", "Heiti SC", sans-serif; }
.site-view-page .view-rich .ql-font-yahei { font-family: "Microsoft YaHei", "微软雅黑", "PingFang SC", sans-serif; }
.site-view-page .view-rich .ql-align-center { text-align: center; }
.site-view-page .view-rich .ql-align-right { text-align: right; }
.site-view-page .view-rich .ql-align-justify { text-align: justify; }

/* 列表（Quill 2：ol + li[data-list]，符号由 li 内 span.ql-ui 伪元素承载） */
.site-view-page .view-rich ol,
.site-view-page .view-rich ul {
  padding-left: 1.5em;
}

.site-view-page .view-rich li[data-list] {
  list-style-type: none;
  padding-left: 1.5em;
  position: relative;
}

.site-view-page .view-rich li[data-list] > .ql-ui::before {
  display: inline-block;
  margin-left: -1.5em;
  margin-right: 0.3em;
  text-align: right;
  white-space: nowrap;
  width: 1.2em;
}

.site-view-page .view-rich li[data-list="bullet"] > .ql-ui::before { content: '\2022'; }
.site-view-page .view-rich li[data-list="checked"] > .ql-ui::before { content: '\2611'; }
.site-view-page .view-rich li[data-list="unchecked"] > .ql-ui::before { content: '\2610'; }
.site-view-page .view-rich li[data-list="ordered"] { counter-increment: list-0; }
.site-view-page .view-rich li[data-list="ordered"] > .ql-ui::before { content: counter(list-0, decimal) '. '; }

/* 缩进 */
.site-view-page .view-rich .ql-indent-1 { padding-left: 3em; }
.site-view-page .view-rich .ql-indent-2 { padding-left: 6em; }
.site-view-page .view-rich .ql-indent-3 { padding-left: 9em; }
.site-view-page .view-rich .ql-indent-4 { padding-left: 12em; }
.site-view-page .view-rich li.ql-indent-1 { padding-left: 4.5em; }
.site-view-page .view-rich li.ql-indent-2 { padding-left: 7.5em; }
.site-view-page .view-rich li.ql-indent-3 { padding-left: 10.5em; }
.site-view-page .view-rich li.ql-indent-4 { padding-left: 13.5em; }

.site-view-page .view-rich .ql-color-red { color: #e60000; }
.site-view-page .view-rich .ql-color-orange { color: #f90; }
.site-view-page .view-rich .ql-color-green { color: #008a00; }
.site-view-page .view-rich .ql-color-blue { color: #06c; }
.site-view-page .view-rich .ql-color-purple { color: #93f; }
.site-view-page .view-rich .ql-bg-red { background-color: #e60000; }
.site-view-page .view-rich .ql-bg-orange { background-color: #f90; }
.site-view-page .view-rich .ql-bg-yellow { background-color: #ff0; }
.site-view-page .view-rich .ql-bg-green { background-color: #008a00; }
.site-view-page .view-rich .ql-bg-blue { background-color: #06c; }

.site-view-page .view-rich .ql-video { display: block; max-width: 100%; }
.site-view-page .view-rich .ql-video.ql-align-center { margin: 0 auto; }
.site-view-page .view-rich .ql-video.ql-align-right { margin: 0 0 0 auto; }

/* 代码块（Quill 2：div.ql-code-block-container 深色底） */
.site-view-page .view-rich .ql-code-block-container {
  margin: 5px 0;
  padding: 5px 10px;
  background-color: #23241f;
  color: #f8f8f2;
  border-radius: 3px;
  font-family: Monaco, Courier New, monospace;
  white-space: pre-wrap;
  overflow-x: auto;
}
</style>
