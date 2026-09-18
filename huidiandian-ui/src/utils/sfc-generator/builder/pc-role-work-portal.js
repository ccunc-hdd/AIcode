/**
 * 角色工作门户页面生成器（前端版）。
 * 布局对齐 doc/target.vue：左栏快捷菜单+消息/公告，右栏指标+主要模块卡片+统计分析。
 * 页面模板由本文件生成，后端只接收 vueSource 落库发布。
 *
 * - 主要模块卡片点击：dialog + dynamic-renderer 打开对应 form
 * - 列表选择类字段：按 optionType 解析文本选项或分类树为显示文本
 */

const SELECT_COMPONENT_TYPES = [
  'select', 'cascader', 'checkbox', 'radio', 'tree-select',
  'transfer', 'checkbox-group', 'dept', 'select-multiple'
]

function genTemplate() {
  return `<template>
  <div class="rwp-portal">
    <div class="portal-left">
      <div class="quick-panel">
        <div class="panel-title">快捷菜单</div>
        <div class="quick-grid" :class="'cols-' + quickCols">
          <div
            v-for="(entry, idx) in quickMenus"
            :key="entry.id"
            class="quick-item"
            :style="quickItemStyle(idx)"
            @click="go(entry.path)"
          >
            <span class="quick-icon-wrap" :style="quickIconStyle(idx)">
              <svg-icon :icon-class="entry.icon && entry.icon !== '#' ? entry.icon : 'list'" class="quick-icon" />
            </span>
            <span class="quick-label">{{ entry.label }}</span>
          </div>
        </div>
      </div>
      <el-tabs v-model="leftTab" class="left-tabs">
        <el-tab-pane label="消息提醒" name="message">
          <div class="msg-list">
            <div v-for="m in messageList" :key="m.id" class="msg-item" @click="openMessage(m)">
              <div class="msg-subject">{{ m.subject || m.title || '' }}</div>
              <div class="msg-meta">
                <span class="msg-meta-item">{{ m.sender_name || m.createBy || '' }}</span>
                <span class="msg-meta-item">{{ m.create_time || m.createTime || '' }}</span>
              </div>
              <div class="msg-summary">{{ m.summary || m.content || '' }}</div>
            </div>
            <el-empty v-if="!messageList.length" description="暂无消息" :image-size="60" />
          </div>
        </el-tab-pane>
        <el-tab-pane label="通知公告" name="notice">
          <div class="notice-list">
            <div v-for="n in noticeList" :key="n.noticeId || n.id" class="notice-item" @click="openNotice(n)">
              <div class="notice-title">{{ n.noticeTitle || n.title || '' }}</div>
              <div class="notice-meta">
                <span class="notice-meta-item">{{ n.createBy || '' }}</span>
                <span class="notice-meta-item">{{ n.createTime || '' }}</span>
              </div>
            </div>
            <el-empty v-if="!noticeList.length" description="暂无公告" :image-size="60" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
    <div class="portal-right">
      <div class="indicator-row">
        <div
          v-for="(card, idx) in indicatorCards"
          :key="card.key"
          class="indicator-card"
          :style="indicatorCardStyle(idx)"
        >
          <div class="indicator-value">{{ card.value }}</div>
          <div class="indicator-name">{{ card.name }}</div>
        </div>
      </div>
      <el-tabs v-model="rightTab" class="right-tabs">
        <el-tab-pane v-for="mod in mainModels" :key="mod.id" :label="mod.moduleName" :name="'m_' + mod.id">
          <div class="card-list">
            <div v-for="row in (moduleData[mod.id] || [])" :key="row.id" class="info-card" @click="openForm(mod, row)">
              <div class="card-title">{{ rowTitle(row, mod) }}</div>
              <div v-for="f in cardBodyFields(mod)" :key="f.columnName" class="card-row">
                <span class="card-label">{{ f.columnComment || f.columnName }}：</span>
                <span>{{ formatFieldValue(row, f, mod.tableName) }}</span>
              </div>
            </div>
            <el-empty v-if="!(moduleData[mod.id] || []).length" description="暂无数据" />
          </div>
          <el-pagination
            v-if="(moduleTotal[mod.id] || 0) > 6"
            layout="prev, pager, next, total"
            :total="moduleTotal[mod.id] || 0"
            :page-size="6"
            :current-page="modulePage[mod.id] || 1"
            @current-change="(p) => onModulePage(mod, p)"
          />
        </el-tab-pane>
        <el-tab-pane label="统计分析" name="stats">
          <div class="chart-grid">
            <div v-for="(c, idx) in chartMeta" :key="c.code" class="chart-item">
              <div class="chart-title">{{ c.title }}</div>
              <div :ref="(el) => setChartRef(el, idx)" class="chart-box"></div>
            </div>
            <el-empty v-if="!chartMeta.length" description="暂无统计配置" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog
      v-model="formOpen"
      :title="formTitle"
      width="80%"
      align-center
      draggable
      append-to-body
      destroy-on-close
      class="rwp-form-dialog"
      :show-close="false"
      @close="formOpen = false"
    >
      <dynamic-renderer
        v-if="formOpen"
        :path="formPath"
        :mode="formMode"
        :id="formId"
        @success="handleFormSuccess"
        @switch-mode="(m) => formMode = m"
      />
    </el-dialog>
  </div>
</template>`
}

function genScript(portalConfig) {
  const configJson = JSON.stringify(portalConfig || {})
  const selectTypesJson = JSON.stringify(SELECT_COMPONENT_TYPES)
  return `<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick, watch } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import request from '@/utils/request'
import useMetadataStore from '@/store/modules/metadata'

const router = useRouter()
const metadataStore = useMetadataStore()
const appId = ref(sessionStorage.getItem('App-Id'))
const portalConfig = ${configJson}
const SELECT_TYPES = ${selectTypesJson}
const quickMenus = portalConfig.quickMenus || []
const mainModels = portalConfig.mainModels || []
const statsConfig = portalConfig.stats || []
const QUICK_PALETTE = [
  { bg: '#e0f2fe', iconBg: '#0ea5e9', iconColor: '#fff' },
  { bg: '#dcfce7', iconBg: '#22c55e', iconColor: '#fff' },
  { bg: '#fef3c7', iconBg: '#f59e0b', iconColor: '#fff' },
  { bg: '#fce7f3', iconBg: '#ec4899', iconColor: '#fff' },
  { bg: '#ede9fe', iconBg: '#8b5cf6', iconColor: '#fff' },
  { bg: '#cffafe', iconBg: '#06b6d4', iconColor: '#fff' },
  { bg: '#ffedd5', iconBg: '#f97316', iconColor: '#fff' },
  { bg: '#e0e7ff', iconBg: '#6366f1', iconColor: '#fff' },
  { bg: '#f1f5f9', iconBg: '#64748b', iconColor: '#fff' }
]
const INDICATOR_GRADIENTS = [
  'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
  'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)',
  'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)',
  'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)'
]
function quickItemStyle(idx) {
  const p = QUICK_PALETTE[idx % QUICK_PALETTE.length]
  return { background: p.bg }
}
function quickIconStyle(idx) {
  const p = QUICK_PALETTE[idx % QUICK_PALETTE.length]
  return { background: p.iconBg, color: p.iconColor }
}
function indicatorCardStyle(idx) {
  return { background: INDICATOR_GRADIENTS[idx % INDICATOR_GRADIENTS.length] }
}
const quickCount = Number(portalConfig.quickCount || quickMenus.length || 0)
const quickCols = computed(() => {
  if (quickCount === 9) return 3
  if (quickCount === 8 || quickCount === 6) return 4
  if (quickCount === 4 || quickCount === 3) return quickCount
  return Math.min(3, Math.max(1, quickCount || 3))
})
const leftTab = ref('message')
const rightTab = ref(mainModels.length ? ('m_' + mainModels[0].id) : 'stats')
const messageList = ref([])
const noticeList = ref([])
const indicatorCards = ref([])
const moduleData = reactive({})
const moduleTotal = reactive({})
const modulePage = reactive({})
const fieldOptions = reactive({})
const formOpen = ref(false)
const formTitle = ref('')
const formPath = ref('')
const formMode = ref('view')
const formId = ref(undefined)
const chartMeta = (statsConfig || []).slice(0, 10).map((s, idx) => ({
  code: s.chartCode,
  title: s.name || ('统计' + (idx + 1)),
  type: s.chartType || (['bar','line','pie'][idx % 3]),
  statType: s.statType,
  tableName: s.tableName,
  columnName: s.columnName,
  componentType: s.componentType,
  optionType: s.optionType,
  options: s.options
}))
const chartRefs = []
const chartInstances = []
let statsLoaded = false

function go(path) {
  if (!path) return
  if (path.startsWith('http://') || path.startsWith('https://') || path.startsWith('//')) {
    window.open(path, '_blank')
    return
  }
  let target = path
  const aid = sessionStorage.getItem('App-Id')
  if (aid && target.startsWith('/') && !target.startsWith('/app/')) {
    target = '/app/' + aid + target
  }
  router.push(target)
}
function setChartRef(el, idx) {
  if (el) chartRefs[idx] = el
}
function isSelectField(f) {
  return SELECT_TYPES.includes(f?.componentType)
}
function optionsKey(tableName, columnName) {
  return String(tableName || '') + '.' + String(columnName || '')
}
function parseTextOptions(text) {
  if (text == null) return []
  const raw = String(text).trim()
  if (!raw || raw === '[]') return []
  try {
    const parsed = JSON.parse(raw)
    if (Array.isArray(parsed)) {
      return parsed.map(item => {
        if (item == null) return null
        if (typeof item !== 'object') {
          const id = String(item)
          return { id, label: id, name: id }
        }
        const id = item.id ?? item.value ?? ''
        const label = item.label || item.name || String(id)
        const node = { id, label, name: item.name || label }
        if (Array.isArray(item.children) && item.children.length) {
          node.children = parseTextOptions(JSON.stringify(item.children))
        }
        return node
      }).filter(Boolean)
    }
  } catch (e) { /* ignore */ }
  return String(raw).split(',').map(item => {
    const parts = item.split(':')
    const id = (parts[0] || '').trim()
    const label = (parts.length > 1 ? parts.slice(1).join(':') : parts[0] || '').trim()
    return { id, label, name: label }
  }).filter(o => o.id !== '' || o.label !== '')
}
function getLabel(options, value) {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value
  let valArr = value
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = JSON.parse(value) } catch (e) { valArr = value }
  }
  const getValueLabel = (val) => {
    const stack = [...options]
    while (stack.length > 0) {
      const node = stack.pop()
      if (!node || typeof node !== 'object') continue
      if (String(node.id ?? node.value) === String(val)) return node.name || node.label
      if (Array.isArray(node.children) && node.children.length > 0) {
        for (const child of node.children) {
          if (child != null) stack.push(child)
        }
      }
    }
    return val
  }
  if (Array.isArray(valArr)) return valArr.map(v => getValueLabel(v)).join(', ')
  return getValueLabel(valArr)
}
function formatFieldValue(row, field, tableName) {
  if (!row || !field?.columnName) return '—'
  const raw = row[field.columnName]
  if (raw === null || raw === undefined || raw === '') return '—'
  const nameVal = row[field.columnName + 'Name']
  if (nameVal !== null && nameVal !== undefined && nameVal !== '') return nameVal
  if (!isSelectField(field)) return raw
  const label = getLabel(fieldOptions[optionsKey(tableName, field.columnName)] || [], raw)
  return label === null || label === undefined || label === '' ? String(raw) : label
}
function rowTitle(row, mod) {
  const fields = mod.listFields || []
  if (fields.length) {
    return formatFieldValue(row, fields[0], mod.tableName)
  }
  return row.title || row.name || row.id || '—'
}
function cardBodyFields(mod) {
  const fields = mod.listFields || []
  if (!fields.length) return []
  return fields.slice(1)
}
function openForm(mod, row) {
  if (!mod?.formPath || !row?.id) return
  formTitle.value = (mod.moduleName || '详情')
  formPath.value = mod.formPath
  formMode.value = 'view'
  formId.value = row.id
  formOpen.value = true
}
function handleFormSuccess() {
  formOpen.value = false
  const tab = rightTab.value
  const mod = mainModels.find(m => ('m_' + m.id) === tab)
  if (mod) loadModule(mod, modulePage[mod.id] || 1)
}
async function ensureFieldOptions(tableName, field) {
  if (!isSelectField(field) || !field?.columnName) return
  const key = optionsKey(tableName, field.columnName)
  if (Object.prototype.hasOwnProperty.call(fieldOptions, key)) return
  const optionType = String(field.optionType || '').trim().toLowerCase()
  if (optionType === 'text') {
    fieldOptions[key] = parseTextOptions(field.options || '')
    return
  }
  try {
    const data = await metadataStore.getCategoryTree(String(tableName || '') + '_' + field.columnName, appId.value)
    const ct = field.componentType || ''
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes(ct)) {
      // 仅当根节点确有子级时取 children；空数组不能当真（否则会丢掉同级多个分类）
      const children = (data && data.length > 0) ? data[0].children : null
      fieldOptions[key] = (Array.isArray(children) && children.length > 0) ? children : (data || [])
    } else {
      fieldOptions[key] = data || []
    }
  } catch (e) {
    fieldOptions[key] = []
  }
}
async function loadFieldOptions() {
  for (const mod of mainModels) {
    for (const f of (mod.listFields || [])) {
      await ensureFieldOptions(mod.tableName, f)
    }
  }
  for (const s of (statsConfig || [])) {
    if (s.statType === 'number' || !s.columnName) continue
    await ensureFieldOptions(s.tableName, {
      columnName: s.columnName,
      // 无组件类型时按 cascader 拉完整分类树，便于 ID→文本
      componentType: s.componentType || 'cascader',
      optionType: s.optionType,
      options: s.options
    })
  }
}
function resolveChartName(meta, rawName) {
  if (rawName === null || rawName === undefined || rawName === '') return ''
  if (meta.statType === 'number') return String(rawName)
  const opts = fieldOptions[optionsKey(meta.tableName, meta.columnName)] || []
  if (!opts.length) return String(rawName)
  const label = getLabel(opts, rawName)
  if (label === null || label === undefined || label === '') return String(rawName)
  return String(label)
}
/** 图表分类轴：取选项第一层（与选择器可见分类一致） */
function listChartCategories(options) {
  let list = options || []
  // 仅一个根节点且含 children 时，分类取子级（否则整棵树会被当成 1 个分类）
  if (list.length === 1 && Array.isArray(list[0]?.children) && list[0].children.length > 0) {
    list = list[0].children
  }
  return list.map(n => {
    if (!n || typeof n !== 'object') return null
    const id = n.id ?? n.value
    if (id === undefined || id === null || id === '') return null
    return { id: String(id), label: n.name || n.label || String(id) }
  }).filter(Boolean)
}
/** 将数据值归并到第一层分类（叶子值向上归属到所属一级分类） */
function resolveTopCategoryId(options, valueId) {
  let list = options || []
  if (list.length === 1 && Array.isArray(list[0]?.children) && list[0].children.length > 0) {
    list = list[0].children
  }
  const target = String(valueId)
  for (const top of list) {
    if (!top || typeof top !== 'object') continue
    const topId = String(top.id ?? top.value ?? '')
    if (topId && topId === target) return topId
    const stack = Array.isArray(top.children) ? [...top.children] : []
    while (stack.length) {
      const node = stack.pop()
      if (!node || typeof node !== 'object') continue
      if (String(node.id ?? node.value ?? '') === target) return topId
      if (Array.isArray(node.children) && node.children.length) {
        stack.push(...node.children)
      }
    }
  }
  return target
}
/**
 * 分类统计：按选择类字段的「各个分类」出图。
 * 以选项全集为 X 轴；SQL 分组结果写入对应计数，无数据为 0。
 */
function buildCategoryChartSeries(meta, rows) {
  const opts = fieldOptions[optionsKey(meta.tableName, meta.columnName)] || []
  const categories = listChartCategories(opts)
  const countMap = {}
  for (const r of (rows || [])) {
    const raw = r.name ?? r.NAME
    if (raw === null || raw === undefined || raw === '') continue
    const key = categories.length ? resolveTopCategoryId(opts, raw) : String(raw)
    countMap[key] = (countMap[key] || 0) + Number(r.value ?? r.VALUE ?? 0)
  }
  if (categories.length) {
    return categories.map(c => ({
      name: c.label,
      value: countMap[c.id] || 0
    }))
  }
  return (rows || []).map(r => ({
    name: resolveChartName(meta, r.name ?? r.NAME ?? ''),
    value: Number(r.value ?? r.VALUE ?? 0)
  }))
}
async function ds(code, params) {
  const res = await request({ url: '/api/lc/data-service/' + code, method: 'post', data: params || {} })
  if (res && res.code === 200) {
    const data = res.data
    if (Array.isArray(data)) return data
    if (data && Array.isArray(data.rows)) return data.rows
    if (Array.isArray(res.rows)) return res.rows
    return data ? [data] : []
  }
  return []
}
async function dsList(code, params) {
  const res = await request({ url: '/api/lc/data-service/' + code, method: 'post', data: params || {} })
  let rows = [], total = 0
  if (res && res.code === 200) {
    const data = res.data
    if (Array.isArray(data)) { rows = data; total = data.length }
    else if (data && Array.isArray(data.rows)) { rows = data.rows; total = Number(data.total || 0) }
    else if (Array.isArray(res.rows)) { rows = res.rows; total = Number(res.total || 0) }
  }
  return { rows, total }
}
async function loadMessages() {
  try {
    const res = await request({ url: '/system/message/inbox', method: 'get', params: { pageNum: 1, pageSize: 10, readStatus: '0' } })
    messageList.value = (res && (res.rows || (res.data && res.data.rows))) || []
  } catch (e) { messageList.value = [] }
}
async function loadNotices() {
  try {
    const res = await request({ url: '/system/notice/list', method: 'get', params: { pageNum: 1, pageSize: 10 } })
    noticeList.value = (res && res.rows) || []
  } catch (e) { noticeList.value = [] }
}
function openMessage(m) {
  if (!m || !m.id) return
  go('/system/messageCenter?id=' + m.id)
}
function openNotice(n) {
  const id = n.noticeId || n.id
  if (!id) return
  go('/system/notice?id=' + id)
}
async function loadIndicators() {
  const cards = []
  for (const s of (statsConfig || []).slice(0, 4)) {
    let value = 0
    try {
      const rows = await ds(s.indicatorCode)
      if (rows && rows[0]) value = Number(rows[0].value ?? rows[0].VALUE ?? 0)
    } catch (e) {}
    cards.push({ key: s.indicatorCode, name: s.name, value })
  }
  indicatorCards.value = cards
}
async function loadModule(mod, pageNum) {
  const page = pageNum || 1
  modulePage[mod.id] = page
  const { rows, total } = await dsList(mod.serviceCode, { pageNum: page, pageSize: 6 })
  moduleData[mod.id] = rows
  moduleTotal[mod.id] = total
}
function onModulePage(mod, p) { loadModule(mod, p) }
async function loadCharts() {
  await nextTick()
  for (let i = 0; i < chartMeta.length; i++) {
    const meta = chartMeta[i]
    const el = chartRefs[i]
    if (!el) continue
    if (meta.statType !== 'number' && meta.columnName) {
      await ensureFieldOptions(meta.tableName, {
        columnName: meta.columnName,
        componentType: meta.componentType || 'cascader',
        optionType: meta.optionType,
        options: meta.options
      })
    }
    let rows = []
    try { rows = await ds(meta.code) } catch (e) {}
    let series
    if (meta.statType === 'number') {
      series = (rows || []).map(r => ({
        name: String(r.name ?? r.NAME ?? ''),
        value: Number(r.value ?? r.VALUE ?? 0)
      }))
    } else {
      series = buildCategoryChartSeries(meta, rows)
    }
    const names = series.map(s => s.name)
    const values = series.map(s => s.value)
    if (chartInstances[i]) chartInstances[i].dispose()
    const chart = echarts.init(el)
    chartInstances[i] = chart
    if (meta.type === 'pie') {
      chart.setOption({
        tooltip: { trigger: 'item' },
        series: [{ type: 'pie', radius: '60%', data: series }]
      })
    } else {
      chart.setOption({
        tooltip: { trigger: 'axis' },
        xAxis: { type: 'category', data: names, axisLabel: { interval: 0, rotate: names.length > 4 ? 20 : 0 } },
        yAxis: { type: 'value' },
        series: [{ type: meta.type === 'line' ? 'line' : 'bar', data: values }]
      })
    }
  }
}
watch(rightTab, (v) => { if (v === 'stats' && !statsLoaded) { statsLoaded = true; loadCharts() } })
onMounted(async () => {
  await loadFieldOptions()
  await Promise.all([loadMessages(), loadNotices(), loadIndicators()])
  for (const mod of mainModels) { await loadModule(mod, 1) }
})
onBeforeUnmount(() => { chartInstances.forEach(c => c && c.dispose()) })
</script>`
}

function genStyle() {
  return `<style scoped>
.rwp-portal { display: flex; gap: 16px; min-height: calc(100vh - 120px); padding: 12px; background: linear-gradient(160deg, #f5f7fb 0%, #eef3f8 45%, #f8fafc 100%); }
.portal-left { width: 32%; display: flex; flex-direction: column; gap: 12px; }
.portal-right { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 12px; }
.quick-panel, .left-tabs, .right-tabs, .info-card, .chart-item { background: rgba(255,255,255,0.92); border-radius: 10px; box-shadow: 0 1px 4px rgba(15,23,42,0.06); }
.panel-title { padding: 12px 14px 0; font-weight: 600; color: #1f2937; }
.quick-grid { display: grid; gap: 10px; padding: 12px 14px 14px; }
.quick-grid.cols-3 { grid-template-columns: repeat(3, 1fr); }
.quick-grid.cols-4 { grid-template-columns: repeat(4, 1fr); }
.quick-item { display: flex; flex-direction: column; align-items: center; gap: 8px; cursor: pointer; text-align: center; padding: 14px 8px; border-radius: 10px; color: #334155; transition: transform .2s, box-shadow .2s; }
.quick-item:hover { transform: translateY(-2px); box-shadow: 0 4px 12px rgba(15,23,42,0.1); }
.quick-icon-wrap { width: 40px; height: 40px; border-radius: 10px; display: inline-flex; align-items: center; justify-content: center; }
.quick-icon { font-size: 20px; width: 1em; height: 1em; }
.quick-label { font-size: 13px; line-height: 1.3; word-break: break-all; }
.left-tabs, .right-tabs { padding: 8px 12px 12px; flex: 1; }
.msg-item, .notice-item { padding: 10px 4px; border-bottom: 1px solid #eef2f7; cursor: pointer; }
.msg-subject, .notice-title { font-weight: 500; color: #111827; margin-bottom: 4px; }
.msg-meta, .notice-meta, .msg-summary, .card-row { color: #64748b; font-size: 12px; }
.indicator-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; }
.indicator-card { padding: 18px 14px; text-align: center; border-radius: 12px; color: #fff; box-shadow: 0 6px 16px rgba(15,23,42,0.12); transition: transform .2s; }
.indicator-card:hover { transform: translateY(-2px); }
.indicator-value { font-size: 28px; font-weight: 700; color: #fff; }
.indicator-name { margin-top: 6px; color: rgba(255,255,255,0.92); font-size: 13px; }
.card-list { display: flex; flex-direction: column; gap: 10px; }
.info-card { padding: 14px; cursor: pointer; }
.card-title { font-weight: 600; margin-bottom: 8px; color: #0f172a; }
.card-label { color: #94a3b8; }
.chart-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; }
.chart-item { padding: 12px; }
.chart-title { font-weight: 500; margin-bottom: 8px; }
.chart-box { height: 240px; }
@media (max-width: 1100px) { .rwp-portal { flex-direction: column; } .portal-left { width: 100%; } .indicator-row, .chart-grid { grid-template-columns: repeat(2, 1fr); } }
</style>

<style>
.rwp-form-dialog .el-dialog__header { display: none; }
.rwp-form-dialog .el-dialog__body { padding: 0; max-height: 85vh; overflow: auto; }
</style>`
}

/**
 * @param {object} portalConfig 角色工作门户配置 JSON（后端 configJson）
 */
export function buildRoleWorkPortalSfcTemplate(portalConfig) {
  return [
    genTemplate(),
    genScript(portalConfig),
    genStyle()
  ].join('\n\n')
}
