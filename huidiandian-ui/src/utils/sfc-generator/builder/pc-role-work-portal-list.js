/**
 * 角色工作门户「主要模块」列表：按模块 listDisplayType 生成精简展示（对齐 pc-list-display，无查询区/工具栏）。
 */

/** 模块列表区模板（置于 el-tab-pane 内） */
export function genRolePortalModuleListHtml() {
  return `
          <!-- 常规表格 -->
          <el-table
            v-if="displayTypeOf(mod) === 'table'"
            :data="moduleData[mod.id] || []"
            stripe
            style="width: 100%"
            @row-click="(row) => openForm(mod, row)"
          >
            <el-table-column
              v-for="f in (mod.listFields || [])"
              :key="f.columnName"
              :label="f.columnComment || f.columnName"
              :prop="f.columnName"
              min-width="120"
              show-overflow-tooltip
            >
              <template #default="{ row }">
                <span>{{ formatFieldValue(row, f, mod.tableName) }}</span>
              </template>
            </el-table-column>
            <template #empty><el-empty description="暂无数据" /></template>
          </el-table>

          <!-- 图文 -->
          <div v-else-if="displayTypeOf(mod) === 'image-text'" class="rwp-display image-text-list">
            <div
              v-for="row in (moduleData[mod.id] || [])"
              :key="row.id"
              class="image-text-card"
              @click="openForm(mod, row)"
            >
              <div class="image-text-card-inner">
                <div class="image-text-thumb">
                  <el-image v-if="getImages(row, mod).length" :src="getImages(row, mod)[0]" fit="cover" class="image-text-thumb-img" lazy>
                    <template #error>
                      <div class="image-text-thumb-ph" :style="{ background: thumbGradient(row, mod) }">
                        <i :class="thumbIcon(row, mod)" class="image-text-thumb-ph-icon"></i>
                      </div>
                    </template>
                  </el-image>
                  <div v-else class="image-text-thumb-ph" :style="{ background: thumbGradient(row, mod) }">
                    <i :class="thumbIcon(row, mod)" class="image-text-thumb-ph-icon"></i>
                  </div>
                </div>
                <div class="image-text-main">
                  <div class="image-text-title-row">
                    <div class="image-text-title">{{ getTitle(row, mod) }}</div>
                    <i class="fa-solid fa-angle-right image-text-title-arrow"></i>
                  </div>
                  <div class="image-text-summary">{{ getContent(row, mod) }}</div>
                </div>
              </div>
              <div class="image-text-divider"></div>
            </div>
            <el-empty v-if="!(moduleData[mod.id] || []).length" description="暂无数据" />
          </div>

          <!-- 题文 -->
          <div v-else-if="displayTypeOf(mod) === 'text-only'" class="rwp-display text-only-list">
            <div
              v-for="row in (moduleData[mod.id] || [])"
              :key="row.id"
              class="text-only-item"
              @click="openForm(mod, row)"
            >
              <div class="display-text">
                <div class="display-title">{{ getTitle(row, mod) }}</div>
                <div class="display-content">{{ getContent(row, mod) }}</div>
              </div>
              <el-icon class="text-only-arrow"><ArrowRight /></el-icon>
            </div>
            <el-empty v-if="!(moduleData[mod.id] || []).length" description="暂无数据" />
          </div>

          <!-- 画廊 -->
          <div v-else-if="displayTypeOf(mod) === 'gallery'" class="rwp-display gallery-list">
            <div
              v-for="row in (moduleData[mod.id] || [])"
              :key="row.id"
              class="gallery-item"
              @click="openForm(mod, row)"
            >
              <div class="gallery-cover">
                <el-image v-if="getImages(row, mod).length" :src="getImages(row, mod)[0]" fit="cover" class="gallery-cover-img" lazy>
                  <template #error>
                    <div class="gallery-cover-ph" :style="{ background: thumbGradient(row, mod) }">
                      <i :class="thumbIcon(row, mod)" class="gallery-cover-ph-icon"></i>
                    </div>
                  </template>
                </el-image>
                <div v-else class="gallery-cover-ph" :style="{ background: thumbGradient(row, mod) }">
                  <i :class="thumbIcon(row, mod)" class="gallery-cover-ph-icon"></i>
                </div>
                <span v-if="getImages(row, mod).length > 1" class="img-count-badge">{{ getImages(row, mod).length }}图</span>
              </div>
              <div class="gallery-body">
                <div class="display-title">{{ getTitle(row, mod) }}</div>
                <div class="display-content">{{ getContent(row, mod) }}</div>
              </div>
            </div>
            <el-empty v-if="!(moduleData[mod.id] || []).length" description="暂无数据" style="grid-column:1/-1;" />
          </div>

          <!-- 卡片 -->
          <div v-else-if="displayTypeOf(mod) === 'card'" class="rwp-display card-grid">
            <div
              v-for="row in (moduleData[mod.id] || [])"
              :key="row.id"
              class="card-item"
              @click="openForm(mod, row)"
            >
              <div v-if="mod.displayImageField" class="card-image-area">
                <template v-if="isVideoField(mod)">
                  <video
                    v-if="getImages(row, mod).length"
                    :src="getImages(row, mod)[0]"
                    muted
                    playsinline
                    preload="metadata"
                    class="card-media"
                  ></video>
                  <div v-else class="card-media-ph">暂无视频</div>
                </template>
                <template v-else>
                  <el-image v-if="getImages(row, mod).length" :src="getImages(row, mod)[0]" fit="cover" class="card-media" lazy>
                    <template #error><div class="card-media-ph">暂无图片</div></template>
                  </el-image>
                  <div v-else class="card-media-ph">暂无图片</div>
                </template>
              </div>
              <div class="card-body">
                <div class="display-title">{{ getTitle(row, mod) }}</div>
                <div class="display-content">{{ getContent(row, mod) }}</div>
              </div>
            </div>
            <el-empty v-if="!(moduleData[mod.id] || []).length" description="暂无数据" style="grid-column:1/-1;" />
          </div>

          <!-- 折叠面板 -->
          <div v-else-if="displayTypeOf(mod) === 'collapse'" class="rwp-display collapse-list">
            <el-collapse v-if="(moduleData[mod.id] || []).length" accordion>
              <el-collapse-item
                v-for="row in (moduleData[mod.id] || [])"
                :key="row.id"
                :name="String(row.id)"
              >
                <template #title>
                  <div class="collapse-title" @click.stop="openForm(mod, row)">
                    <div v-if="mod.displayImageField" class="collapse-thumb">
                      <video
                        v-if="isVideoField(mod) && getImages(row, mod).length"
                        :src="getImages(row, mod)[0]"
                        muted
                        playsinline
                        preload="metadata"
                      ></video>
                      <el-image
                        v-else-if="!isVideoField(mod) && getImages(row, mod).length"
                        :src="getImages(row, mod)[0]"
                        fit="cover"
                        lazy
                      />
                      <div v-else class="collapse-thumb-ph">无</div>
                    </div>
                    <div class="collapse-title-text">
                      <div class="display-title">{{ getTitle(row, mod) }}</div>
                      <div class="display-content one-line">{{ getContent(row, mod) }}</div>
                    </div>
                  </div>
                </template>
                <div class="collapse-body">
                  <div v-for="f in (mod.listFields || [])" :key="f.columnName" class="collapse-field">
                    <span class="collapse-field-label">{{ f.columnComment || f.columnName }}：</span>
                    <span>{{ formatFieldValue(row, f, mod.tableName) }}</span>
                  </div>
                </div>
              </el-collapse-item>
            </el-collapse>
            <el-empty v-else description="暂无数据" />
          </div>

          <!-- 时间轴 -->
          <div v-else-if="displayTypeOf(mod) === 'timeline'" class="rwp-display timeline-list">
            <el-timeline v-if="(moduleData[mod.id] || []).length">
              <el-timeline-item
                v-for="row in (moduleData[mod.id] || [])"
                :key="row.id"
                :timestamp="getDate(row, mod)"
                placement="top"
              >
                <div class="timeline-row" @click="openForm(mod, row)">
                  <div v-if="imageFieldOf(mod)" class="timeline-thumb">
                    <el-image v-if="getImages(row, mod).length" :src="getImages(row, mod)[0]" fit="cover" lazy />
                    <div v-else class="timeline-thumb-ph">暂无</div>
                  </div>
                  <div class="display-text">
                    <div class="display-title">{{ getTitle(row, mod) }}</div>
                    <div class="display-content">{{ getContent(row, mod) }}</div>
                  </div>
                </div>
              </el-timeline-item>
            </el-timeline>
            <el-empty v-else description="暂无数据" />
          </div>

          <!-- 日历 -->
          <div v-else-if="displayTypeOf(mod) === 'calendar'" class="rwp-display calendar-view">
            <FullCalendar
              v-if="(moduleData[mod.id] || []).length"
              :options="calendarOptionsFor(mod)"
              :key="'fc-' + mod.id + '-' + (moduleData[mod.id] || []).length"
            />
            <el-empty v-else description="暂无数据" />
          </div>

          <!-- 甘特图 -->
          <div v-else-if="displayTypeOf(mod) === 'gantt'" class="rwp-display gantt-view">
            <div
              v-if="(moduleData[mod.id] || []).length"
              :ref="(el) => setGanttRef(mod.id, el)"
              class="gantt-box"
            ></div>
            <el-empty v-else description="暂无数据" />
          </div>

          <!-- 兜底：字段卡片（兼容未知类型） -->
          <div v-else class="card-list">
            <div
              v-for="row in (moduleData[mod.id] || [])"
              :key="row.id"
              class="info-card"
              @click="openForm(mod, row)"
            >
              <div class="card-title">{{ getTitle(row, mod) }}</div>
              <div v-for="f in cardBodyFields(mod)" :key="f.columnName" class="card-row">
                <span class="card-label">{{ f.columnComment || f.columnName }}：</span>
                <span>{{ formatFieldValue(row, f, mod.tableName) }}</span>
              </div>
            </div>
            <el-empty v-if="!(moduleData[mod.id] || []).length" description="暂无数据" />
          </div>`
}

/** 注入到角色门户 script 中的列表展示辅助函数（不含 import） */
export function genRolePortalModuleListHelpers() {
  return `
const DISPLAY_MODES = ['table','image-text','text-only','gallery','card','collapse','timeline','calendar','gantt']
const EXPLICIT_IMAGE_MODES = ['card', 'collapse']
const GRADIENTS = [
  'linear-gradient(135deg, #1a3a6c, #2d5fa8)', 'linear-gradient(135deg, #0f766e, #14b8a6)',
  'linear-gradient(135deg, #9a3412, #ea580c)', 'linear-gradient(135deg, #6b21a8, #9333ea)',
  'linear-gradient(135deg, #166534, #22c55e)', 'linear-gradient(135deg, #831843, #ec4899)',
  'linear-gradient(135deg, #1e3a5f, #0ea5e9)', 'linear-gradient(135deg, #713f12, #f59e0b)'
]
const THUMB_ICONS = [
  'fa-solid fa-newspaper', 'fa-solid fa-file-lines', 'fa-solid fa-scroll', 'fa-solid fa-book-open',
  'fa-solid fa-bullhorn', 'fa-solid fa-landmark', 'fa-solid fa-star', 'fa-solid fa-folder-open'
]
const ganttRefs = reactive({})
const ganttInited = reactive({})
let ganttClickMod = null
let ganttClickRows = []
let ganttClickBound = false

function displayTypeOf(mod) {
  const t = String(mod?.listDisplayType || 'table').trim()
  return DISPLAY_MODES.includes(t) ? t : 'table'
}
function imageFieldOf(mod) {
  if (mod?.displayImageField) return mod.displayImageField
  const type = displayTypeOf(mod)
  if (EXPLICIT_IMAGE_MODES.includes(type)) return ''
  const fields = mod?.listFields || []
  const img = fields.find(f => f.componentType === 'image-upload' || f.componentType === 'video')
  return img?.columnName || ''
}
function isVideoField(mod) {
  return String(mod?.displayImageComponentType || '') === 'video'
}
function hashIdx(str) {
  let h = 0
  const s = String(str == null ? '' : str)
  for (let i = 0; i < s.length; i++) h = (h * 31 + s.charCodeAt(i)) >>> 0
  return h % GRADIENTS.length
}
function thumbGradient(row, mod) {
  return GRADIENTS[hashIdx(getTitle(row, mod) || row?.id)]
}
function thumbIcon(row, mod) {
  return THUMB_ICONS[hashIdx(getTitle(row, mod) || row?.id) % THUMB_ICONS.length]
}
function getTitle(row, mod) {
  const fields = mod?.listFields || []
  if (fields.length) return formatFieldValue(row, fields[0], mod.tableName)
  return row?.title || row?.name || row?.id || '—'
}
function getContent(row, mod) {
  const fields = (mod?.listFields || []).slice(1)
  if (!fields.length) return ''
  const parts = []
  for (const f of fields.slice(0, 5)) {
    const v = formatFieldValue(row, f, mod.tableName)
    if (v != null && v !== '' && v !== '—') {
      parts.push((f.columnComment || f.columnName) + '：' + v)
    }
  }
  return parts.join('；') || '暂无描述'
}
function parseMediaUrls(val) {
  if (val == null || val === '') return []
  function getUrl(v) {
    if (typeof v === 'string') {
      const s = v.trim()
      if (/^\\d+$/.test(s)) return '/lowCode/file/preview?id=' + s
      return s
    }
    if (typeof v === 'number') return '/lowCode/file/preview?id=' + v
    if (typeof v === 'object') {
      const fileId = v.id || v.value
      if (fileId) return '/lowCode/file/preview?id=' + fileId
      return v.url || v.src || ''
    }
    return ''
  }
  if (Array.isArray(val)) return val.map(getUrl).filter(Boolean)
  if (typeof val === 'string') {
    try {
      const parsed = JSON.parse(val)
      if (Array.isArray(parsed)) return parsed.map(getUrl).filter(Boolean)
      if (typeof parsed === 'object') {
        const url = getUrl(parsed)
        return url ? [url] : []
      }
      return [val]
    } catch (e) {
      return val.split(',').map(s => s.trim()).filter(Boolean).map(getUrl)
    }
  }
  return []
}
function getImages(row, mod) {
  const col = imageFieldOf(mod)
  if (!col || !row) return []
  return parseMediaUrls(row[col])
}
function getDate(row, mod) {
  const col = mod?.displayTimeField
  if (!col || !row) return ''
  const v = row[col]
  return v == null ? '' : String(v)
}
function nextDayStr(s) {
  if (!s) return ''
  const d = new Date(String(s).substring(0, 10))
  if (isNaN(d.getTime())) return ''
  d.setDate(d.getDate() + 1)
  return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0')
}
function calendarOptionsFor(mod) {
  const rows = moduleData[mod.id] || []
  const dateCol = mod.displayTimeField || ''
  const endCol = mod.displayEndTimeField || ''
  const events = rows.map(row => {
    const start = dateCol && row[dateCol] ? String(row[dateCol]).substring(0, 10) : ''
    const end = endCol && row[endCol] ? String(row[endCol]).substring(0, 10) : ''
    return {
      id: row.id,
      title: getTitle(row, mod) || '(无标题)',
      start: start || undefined,
      end: end && end > start ? nextDayStr(end) : undefined,
      allDay: true,
      backgroundColor: '#409eff',
      borderColor: '#409eff',
      textColor: '#fff',
      extendedProps: { modId: mod.id, row }
    }
  }).filter(e => e.start)
  return {
    plugins: [
      window?.FullCalendarPlugins?.dayGridPlugin,
      window?.FullCalendarPlugins?.timeGridPlugin,
      window?.FullCalendarPlugins?.interactionPlugin
    ].filter(Boolean),
    initialView: 'dayGridMonth',
    locale: 'zh-cn',
    headerToolbar: { left: 'prev,next today', center: 'title', right: 'dayGridMonth,timeGridWeek' },
    height: 420,
    events,
    eventClick: (info) => {
      const row = info.event.extendedProps?.row
      if (row) openForm(mod, row)
    }
  }
}
function setGanttRef(modId, el) {
  if (el) ganttRefs[modId] = el
}
function renderGantt(mod) {
  const gantt = window.gantt
  const el = ganttRefs[mod.id]
  if (!gantt || !el) return
  const dateCol = mod.displayTimeField || ''
  const endCol = mod.displayEndTimeField || ''
  const rows = moduleData[mod.id] || []
  const tasks = {
    data: rows.map((row, idx) => {
      const start = dateCol && row[dateCol] ? String(row[dateCol]).substring(0, 10) : ''
      const end = endCol && row[endCol] ? String(row[endCol]).substring(0, 10) : ''
      const task = {
        id: row.id || idx + 1,
        text: getTitle(row, mod) || '(无标题)',
        start_date: start || undefined,
        progress: 0
      }
      if (end && end > start) { task.end_date = nextDayStr(end) } else { task.duration = 1 }
      return task
    }).filter(t => t.start_date)
  }
  // dhtmlx-gantt 为全局单例，切换页签时按当前容器重绑
  try { gantt.clearAll() } catch (e) {}
  gantt.i18n.setLocale('cn')
  // 只读展示：禁止拖动/拉伸任务条（时间编辑通过表单进行）
  gantt.config.drag_move = false
  gantt.config.drag_resize = false
  gantt.config.drag_progress = false
  gantt.config.drag_links = false
  gantt.config.columns = [
    { name: 'text', label: '名称', tree: true, width: '*' },
    { name: 'start_date', label: '开始', align: 'center', width: 90 },
    { name: 'duration', label: '天', align: 'center', width: 44 }
  ]
  ganttClickMod = mod
  ganttClickRows = rows
  if (!ganttClickBound) {
    gantt.attachEvent('onTaskClick', (id) => {
      const row = ganttClickRows.find(r => String(r.id) === String(id))
      if (row && ganttClickMod) openForm(ganttClickMod, row)
      return true
    })
    ganttClickBound = true
  }
  gantt.init(el)
  gantt.parse(tasks)
  ganttInited[mod.id] = true
}
`
}

export function genRolePortalModuleListStyles() {
  return `
/* 模块列表多模式（对齐 pc-list-display 精简样式） */
.rwp-display { min-height: 120px; }
.display-title { font-size: 15px; font-weight: 600; color: #303133; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.display-content { font-size: 13px; color: #909399; margin-top: 4px; overflow: hidden; text-overflow: ellipsis; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.display-content.one-line { display: block; white-space: nowrap; -webkit-line-clamp: unset; }
.image-text-card { cursor: pointer; }
.image-text-card-inner { display: flex; gap: 12px; padding: 12px 4px; }
.image-text-thumb { width: 88px; height: 66px; flex-shrink: 0; border-radius: 6px; overflow: hidden; }
.image-text-thumb-img { width: 100%; height: 100%; }
.image-text-thumb-ph { width: 100%; height: 100%; display: flex; align-items: center; justify-content: center; }
.image-text-thumb-ph-icon { color: rgba(255,255,255,0.85); font-size: 22px; }
.image-text-main { flex: 1; min-width: 0; }
.image-text-title-row { display: flex; align-items: center; gap: 8px; }
.image-text-title { flex: 1; font-size: 15px; font-weight: 600; color: #303133; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.image-text-title-arrow { color: #c0c4cc; }
.image-text-summary { margin-top: 6px; font-size: 13px; color: #909399; overflow: hidden; text-overflow: ellipsis; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.image-text-divider { height: 1px; background: #ebeef5; }
.text-only-item { display: flex; align-items: center; padding: 14px 8px; border-bottom: 1px solid #ebeef5; cursor: pointer; }
.text-only-item .display-text { flex: 1; min-width: 0; }
.text-only-arrow { color: #c0c4cc; margin-left: 12px; }
.gallery-list { display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 12px; }
.gallery-item { background: #fff; border-radius: 8px; border: 1px solid #ebeef5; overflow: hidden; cursor: pointer; }
.gallery-cover { position: relative; height: 140px; background: #f5f7fa; }
.gallery-cover-img, .gallery-cover-ph { width: 100%; height: 100%; }
.gallery-cover-ph { display: flex; align-items: center; justify-content: center; }
.gallery-cover-ph-icon { color: rgba(255,255,255,0.85); font-size: 28px; }
.img-count-badge { position: absolute; right: 8px; bottom: 8px; background: rgba(0,0,0,0.55); color: #fff; font-size: 11px; padding: 2px 8px; border-radius: 10px; }
.gallery-body { padding: 10px 12px 12px; }
.card-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 12px; }
.card-item { background: #fff; border-radius: 10px; border: 1px solid #ebeef5; overflow: hidden; cursor: pointer; transition: box-shadow .2s; }
.card-item:hover { box-shadow: 0 4px 12px rgba(15,23,42,0.08); }
.card-image-area { height: 140px; background: #f5f7fa; }
.card-media { width: 100%; height: 100%; object-fit: cover; display: block; }
.card-media-ph { width: 100%; height: 100%; display: flex; align-items: center; justify-content: center; color: #c0c4cc; font-size: 13px; }
.card-body { padding: 12px; }
.collapse-title { display: flex; align-items: center; width: 100%; overflow: hidden; padding-right: 24px; cursor: pointer; }
.collapse-thumb { width: 50px; height: 50px; flex-shrink: 0; border-radius: 4px; overflow: hidden; background: #f5f7fa; }
.collapse-thumb video, .collapse-thumb .el-image, .collapse-thumb img { width: 100%; height: 100%; object-fit: cover; }
.collapse-thumb-ph { width: 100%; height: 100%; display: flex; align-items: center; justify-content: center; font-size: 12px; color: #c0c4cc; }
.collapse-title-text { flex: 1; min-width: 0; padding-left: 10px; }
.collapse-body { padding: 4px 0; }
.collapse-field { margin-bottom: 8px; font-size: 13px; color: #606266; }
.collapse-field-label { color: #909399; margin-right: 6px; }
.timeline-list { padding: 8px 0; }
.timeline-row { display: flex; gap: 12px; padding: 4px 0; cursor: pointer; }
.timeline-thumb { width: 60px; height: 60px; flex-shrink: 0; border-radius: 4px; overflow: hidden; background: #f5f7fa; }
.timeline-thumb .el-image, .timeline-thumb img { width: 100%; height: 100%; }
.timeline-thumb-ph { width: 100%; height: 100%; display: flex; align-items: center; justify-content: center; font-size: 12px; color: #c0c4cc; }
.calendar-view { min-height: 420px; }
.gantt-view .gantt-box { width: 100%; height: 360px; }
`
}
