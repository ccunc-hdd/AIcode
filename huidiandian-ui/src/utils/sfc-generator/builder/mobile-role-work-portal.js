/**
 * 角色工作门户页面生成器（手机版）。
 *
 * 与电脑版 pc-role-work-portal.js 功能相同，形态按平台手机版规范（Vant 4 + 附录 H 基础样式表）：
 * - 快捷菜单：九宫格入口（.lc-grid），按 menu 路径跳转
 * - 消息提醒 / 通知公告：顶部页签 + 列表卡片
 * - 指标卡：一行两个（.lc-stat-row / .lc-stat）
 * - 主要模块：顶部横向滚动页签 + 列表卡片（点击整页跳转对应表单页）
 * - 统计分析：卡片内 ECharts 图表（.lc-chart），柱状 / 折线 / 饼图
 */

const STATS_GRADIENTS = [
  'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
  'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)',
  'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)',
  'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)'
]

const QUICK_PALETTE = [
  { bg: '#e0f2fe', iconBg: '#0ea5e9' },
  { bg: '#dcfce7', iconBg: '#22c55e' },
  { bg: '#fef3c7', iconBg: '#f59e0b' },
  { bg: '#fce7f3', iconBg: '#ec4899' },
  { bg: '#ede9fe', iconBg: '#8b5cf6' },
  { bg: '#cffafe', iconBg: '#06b6d4' },
  { bg: '#ffedd5', iconBg: '#f97316' },
  { bg: '#e0e7ff', iconBg: '#6366f1' },
  { bg: '#f1f5f9', iconBg: '#64748b' }
]

/** 快捷菜单图标：平台菜单图标名不是 Vant 图标名，按序轮换 Vant 内置图标 */
const QUICK_ICONS = [
  'apps-o', 'todo-list-o', 'friends-o', 'records', 'chart-trending-o',
  'orders-o', 'shopping-cart-o', 'gem-o', 'home-o'
]

const SELECT_COMPONENT_TYPES = [
  'select', 'cascader', 'checkbox', 'radio', 'tree-select',
  'transfer', 'checkbox-group', 'dept', 'select-multiple'
]

/** 附录 H《手机版原型基础样式表》（原文照抄，落到页面 <style scoped> 末尾） */
const MOBILE_BASE_STYLE = `/* ================= 手机版原型基础样式表 ================= */
.lc-page { min-height: 100vh; background: #f5f7fa; color: #1f2937; font-size: 14px;
  -webkit-text-size-adjust: 100%; -webkit-tap-highlight-color: transparent; overflow-x: hidden; }
.lc-page * { box-sizing: border-box; }
.lcm-main { padding: 10px 12px 16px; }
.lc-card { background: #fff; border-radius: 10px; margin-bottom: 10px; overflow: hidden;
  box-shadow: 0 1px 4px rgba(15,23,42,.05); padding: 10px 12px; }
.lc-title { display: flex; align-items: center; gap: 6px; margin: -10px -12px 10px; padding: 9px 12px;
  font-size: 14px; font-weight: 600; color: #1f2937;
  background: linear-gradient(90deg, #eef4ff 0%, #f8fbff 100%); }
.lc-muted { color: #8a94a6; font-size: 12px; }
.lc-stat-row { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; margin-bottom: 10px; }
.lc-stat { display: flex; align-items: center; justify-content: space-between; min-height: 62px;
  padding: 8px 10px; border-radius: 10px; overflow: hidden; box-shadow: 0 1px 4px rgba(15,23,42,.05); }
.lc-stat > div { min-width: 0; }
.lc-stat .value { font-size: 18px; font-weight: 700; line-height: 1.25; white-space: nowrap; overflow: hidden; }
.lc-stat .label { font-size: 11px; color: #5b6b82; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.lc-stat .lc-stat-icon { font-size: 26px; opacity: .35; margin-left: 4px; flex: 0 0 auto; }
.lc-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px 4px; padding: 10px 4px;
  background: #fff; border-radius: 10px; box-shadow: 0 1px 4px rgba(15,23,42,.05); margin-bottom: 10px; }
.lc-grid-item { display: flex; flex-direction: column; align-items: center; justify-content: center;
  gap: 4px; min-height: 44px; }
.lc-grid-icon { width: 38px; height: 38px; border-radius: 10px; display: flex; align-items: center;
  justify-content: center; }
.lc-grid-name { font-size: 11px; color: #4b5563; max-width: 100%; overflow: hidden;
  white-space: nowrap; text-overflow: ellipsis; }
.lc-tabbar-scroll { display: flex; gap: 6px; margin: 0 0 10px; overflow-x: auto; overflow-y: hidden;
  scrollbar-width: thin; -webkit-overflow-scrolling: touch; padding-bottom: 2px; }
.lc-tabbar-scroll::-webkit-scrollbar { height: 3px; }
.lc-tabbar-scroll::-webkit-scrollbar-thumb { background: #d7dfea; border-radius: 3px; }
.lc-tab { flex: 0 0 auto; padding: 6px 12px; font-size: 13px; color: #5b6b82; background: #fff;
  border-radius: 16px; white-space: nowrap; }
.lc-tab.is-active { background: linear-gradient(135deg, #3b82f6 0%, #6366f1 100%); color: #fff; font-weight: 600; }
.lc-list { background: #fff; border-radius: 10px; overflow: hidden; margin-bottom: 10px;
  box-shadow: 0 1px 4px rgba(15,23,42,.05); }
.lc-list-item { display: flex; align-items: center; gap: 8px; padding: 12px; min-height: 44px;
  border-bottom: 1px solid #f2f3f5; }
.lc-list-item:last-child { border-bottom: 0; }
.lc-list-main { flex: 1 1 auto; min-width: 0; }
.lc-list-title { font-size: 14px; font-weight: 600; color: #1f2937; overflow: hidden;
  text-overflow: ellipsis; white-space: nowrap; }
.lc-list-sub { margin-top: 4px; font-size: 12px; color: #7c8a9e; overflow: hidden;
  text-overflow: ellipsis; white-space: nowrap; }
.lc-list-arrow { color: #c0c8d4; flex: 0 0 auto; }
.lc-fields { display: flex; flex-direction: column; }
.lc-field-row { display: flex; gap: 10px; padding: 9px 0; border-bottom: 1px solid #f2f3f5; font-size: 13px; }
.lc-field-row:last-child { border-bottom: 0; }
.lc-field-row .k { flex: 0 0 88px; color: #7c8a9e; }
.lc-field-row .v { flex: 1 1 auto; min-width: 0; color: #1f2937; word-break: break-all; }
.lc-required::after { content: '*'; color: #ee0a24; margin-left: 3px; }
.lc-tag { display: inline-block; padding: 1px 8px; border-radius: 999px; font-size: 11px;
  line-height: 18px; background: #f0f4fa; color: #4b5563; }
.lc-tag.is-ok { background: #eaf7ee; color: #07c160; }
.lc-tag.is-warn { background: #fff7e6; color: #ff976a; }
.lc-tag.is-danger { background: #fff1f0; color: #ee0a24; }
.lc-action-bar { position: sticky; bottom: 0; z-index: 5; display: flex; gap: 8px; margin-top: 10px;
  padding: 8px 12px; background: #fff; border-top: 1px solid #f0f2f5; border-radius: 10px; }
.lc-action-bar .van-button { flex: 1 1 0; }
.lc-chart { width: 100%; height: 240px; }
.lc-sheet { display: flex; flex-direction: column; height: 100%; }
.lc-sheet-head { flex: 0 0 auto; display: flex; align-items: center; justify-content: space-between;
  padding: 14px 12px 10px; font-size: 15px; font-weight: 600; color: #1f2937; }
.lc-sheet-body { flex: 1 1 auto; min-height: 0; overflow-y: auto; padding: 0 12px 12px; }
.lc-empty { padding: 32px 0; text-align: center; color: #98a2b3; font-size: 13px; }
.lc-page :deep(.van-cell) { font-size: 14px; }
.lc-page :deep(.van-field__label) { width: 84px; color: #5b6b82; font-size: 13px; }
.lc-page :deep(.van-button) { border-radius: 8px; }
.lc-page :deep(.van-button--small) { height: 32px; }
.lc-page :deep(.van-button--normal) { height: 44px; }
.lc-page :deep(.van-popup--bottom) { border-top-left-radius: 16px; border-top-right-radius: 16px; }
.lc-page :deep(.van-cell-group--inset) { margin: 0; }
.lc-page ::-webkit-scrollbar { width: 4px; height: 4px; }
.lc-page ::-webkit-scrollbar-thumb { background: #d7dfea; border-radius: 2px; }
/* ================= 手机版原型基础样式表 END ================= */`

function genTemplate() {
  return `<template>
  <div class="lc-page lc-role-portal">
    <!-- 快捷菜单 -->
    <div v-if="quickMenus.length" class="lc-grid">
      <div
        v-for="(entry, idx) in quickMenus"
        :key="entry.id"
        class="lc-grid-item"
        @click="go(entry.path)"
      >
        <div class="lc-grid-icon" :style="{ background: quickIconBg(idx) }">
          <van-icon :name="quickIcon(idx)" color="#fff" size="18" />
        </div>
        <div class="lc-grid-name">{{ entry.label }}</div>
      </div>
    </div>

    <!-- 指标卡：一行两个 -->
    <div v-if="indicatorCards.length" class="lc-stat-row">
      <div
        v-for="(card, idx) in indicatorCards"
        :key="card.key"
        class="lc-stat"
        :style="{ background: statGradient(idx) }"
      >
        <div>
          <div class="value" style="color:#fff">{{ card.value }}</div>
          <div class="label" style="color:rgba(255,255,255,.9)">{{ card.name }}</div>
        </div>
        <van-icon name="chart-trending-o" class="lc-stat-icon" color="#fff" />
      </div>
    </div>

    <!-- 消息提醒 / 通知公告 -->
    <div class="lc-tabbar-scroll">
      <div :class="['lc-tab', { 'is-active': leftTab === 'message' }]" @click="leftTab = 'message'">消息提醒</div>
      <div :class="['lc-tab', { 'is-active': leftTab === 'notice' }]" @click="leftTab = 'notice'">通知公告</div>
    </div>

    <div v-show="leftTab === 'message'" class="lc-list">
      <div v-for="m in messageList" :key="m.id" class="lc-list-item" @click="openMessage(m)">
        <div class="lc-list-main">
          <div class="lc-list-title">{{ m.subject || m.title || '' }}</div>
          <div class="lc-list-sub">{{ (m.sender_name || m.createBy || '') + '  ' + (m.create_time || m.createTime || '') }}</div>
          <div class="lc-list-sub">{{ m.summary || m.content || '' }}</div>
        </div>
        <van-icon name="arrow" class="lc-list-arrow" />
      </div>
      <div v-if="!messageList.length" class="lc-empty">暂无消息</div>
    </div>

    <div v-show="leftTab === 'notice'" class="lc-list">
      <div v-for="n in noticeList" :key="n.noticeId || n.id" class="lc-list-item" @click="openNotice(n)">
        <div class="lc-list-main">
          <div class="lc-list-title">{{ n.noticeTitle || n.title || '' }}</div>
          <div class="lc-list-sub">{{ (n.createBy || '') + '  ' + (n.createTime || '') }}</div>
        </div>
        <van-icon name="arrow" class="lc-list-arrow" />
      </div>
      <div v-if="!noticeList.length" class="lc-empty">暂无公告</div>
    </div>

    <!-- 主要模块 / 统计分析 -->
    <div class="lc-tabbar-scroll">
      <div
        v-for="mod in mainModels"
        :key="mod.id"
        :class="['lc-tab', { 'is-active': rightTab === 'm_' + mod.id }]"
        @click="switchRightTab('m_' + mod.id)"
      >{{ mod.moduleName }}</div>
      <div
        v-if="chartMeta.length"
        :class="['lc-tab', { 'is-active': rightTab === 'stats' }]"
        @click="switchRightTab('stats')"
      >统计分析</div>
    </div>

    <template v-for="mod in mainModels" :key="'mod-' + mod.id">
      <div v-show="rightTab === 'm_' + mod.id">
        <div class="lc-list">
          <div
            v-for="row in (moduleData[mod.id] || [])"
            :key="row.id"
            class="lc-list-item"
            @click="openForm(mod, row)"
          >
            <div class="lc-list-main">
              <div class="lc-list-title">{{ formatFieldValue(row, (mod.listFields || [])[0], mod.tableName) }}</div>
              <div
                v-for="f in cardBodyFields(mod)"
                :key="f.columnName"
                class="lc-list-sub"
              >{{ f.columnComment }}：{{ formatFieldValue(row, f, mod.tableName) }}</div>
            </div>
            <van-icon name="arrow" class="lc-list-arrow" />
          </div>
          <div v-if="!(moduleData[mod.id] || []).length" class="lc-empty">暂无数据</div>
        </div>
        <div v-if="(moduleTotal[mod.id] || 0) > 6" class="rp-more">
          <van-button
            size="small"
            plain
            type="primary"
            :disabled="(modulePage[mod.id] || 1) >= totalPages(mod)"
            @click="onModulePage(mod, (modulePage[mod.id] || 1) + 1)"
          >加载更多（{{ modulePage[mod.id] || 1 }}/{{ totalPages(mod) }}）</van-button>
        </div>
      </div>
    </template>

    <div v-show="rightTab === 'stats'">
      <div v-for="(c, idx) in chartMeta" :key="c.code" class="lc-card">
        <div class="lc-title">
          <van-icon name="bar-chart-o" color="#3b82f6" />
          <span>{{ c.title }}</span>
        </div>
        <div :ref="(el) => setChartRef(el, idx)" class="lc-chart"></div>
      </div>
      <div v-if="!chartMeta.length" class="lc-empty">暂无统计配置</div>
    </div>
  </div>
</template>`
}

function genScript(portalConfig) {
  const configJson = JSON.stringify(portalConfig || {})
  return `<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick, watch } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import * as vant from 'vant'
import request from '@/utils/request'
import useMetadataStore from '@/store/modules/metadata'

const router = useRouter()
const metadataStore = useMetadataStore()
const appId = ref(sessionStorage.getItem('App-Id'))
const portalConfig = ${configJson}
const SELECT_TYPES = ${JSON.stringify(SELECT_COMPONENT_TYPES)}
const quickMenus = portalConfig.quickMenus || []
const mainModels = portalConfig.mainModels || []
const statsConfig = portalConfig.stats || []
const QUICK_PALETTE = ${JSON.stringify(QUICK_PALETTE)}
const QUICK_ICONS = ${JSON.stringify(QUICK_ICONS)}
const STATS_GRADIENTS = ${JSON.stringify(STATS_GRADIENTS)}
const PAGE_SIZE = 6

function quickIconBg(idx) {
  return QUICK_PALETTE[idx % QUICK_PALETTE.length].iconBg
}
function quickIcon(idx) {
  return QUICK_ICONS[idx % QUICK_ICONS.length]
}
function statGradient(idx) {
  return STATS_GRADIENTS[idx % STATS_GRADIENTS.length]
}

const leftTab = ref('message')
const rightTab = ref(mainModels.length ? ('m_' + mainModels[0].id) : 'stats')
const messageList = ref([])
const noticeList = ref([])
const indicatorCards = ref([])
const moduleData = reactive({})
const moduleTotal = reactive({})
const modulePage = reactive({})
const fieldOptions = reactive({})
const chartMeta = (statsConfig || []).slice(0, 10).map((s, idx) => ({
  code: s.chartCode,
  title: s.name || ('统计' + (idx + 1)),
  type: s.chartType || (['bar', 'line', 'pie'][idx % 3]),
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
function switchRightTab(name) {
  rightTab.value = name
}
function totalPages(mod) {
  return Math.max(1, Math.ceil((moduleTotal[mod.id] || 0) / PAGE_SIZE))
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
function cardBodyFields(mod) {
  const fields = mod.listFields || []
  if (!fields.length) return []
  return fields.slice(1, 4)
}
/** 模块卡片点击：手机版整页跳转对应表单页（电脑版为弹窗内嵌） */
function openForm(mod, row) {
  if (!mod?.formPath || !row?.id) return
  router.push({ path: mod.formPath, query: { id: row.id, mode: 'view' } })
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
function listChartCategories(options) {
  let list = options || []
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
      if (Array.isArray(node.children) && node.children.length) stack.push(...node.children)
    }
  }
  return target
}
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
    return categories.map(c => ({ name: c.label, value: countMap[c.id] || 0 }))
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
  go('/flow/messageCenter?id=' + m.id)
}
function openNotice(n) {
  const id = n.noticeId || n.id
  if (!id) return
  go('/flow/noticeList?id=' + id)
}
async function loadIndicators() {
  const cards = []
  for (const s of (statsConfig || []).slice(0, 4)) {
    let value = 0
    try {
      const rows = await ds(s.indicatorCode)
      if (rows && rows[0]) value = Number(rows[0].value ?? rows[0].VALUE ?? 0)
    } catch (e) { /* ignore */ }
    cards.push({ key: s.indicatorCode, name: s.name, value })
  }
  indicatorCards.value = cards
}
async function loadModule(mod, pageNum) {
  const page = pageNum || 1
  modulePage[mod.id] = page
  const { rows, total } = await dsList(mod.serviceCode, { pageNum: page, pageSize: PAGE_SIZE })
  moduleData[mod.id] = rows
  moduleTotal[mod.id] = total
}
function onModulePage(mod, page) {
  loadModule(mod, page)
}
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
    try { rows = await ds(meta.code) } catch (e) { /* ignore */ }
    const series = meta.statType === 'number'
      ? (rows || []).map(r => ({ name: String(r.name ?? r.NAME ?? ''), value: Number(r.value ?? r.VALUE ?? 0) }))
      : buildCategoryChartSeries(meta, rows)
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
        grid: { left: 40, right: 16, top: 24, bottom: 40 },
        tooltip: { trigger: 'axis' },
        xAxis: { type: 'category', data: names, axisLabel: { interval: 0, rotate: names.length > 4 ? 20 : 0, fontSize: 10 } },
        yAxis: { type: 'value', axisLabel: { fontSize: 10 } },
        series: [{ type: meta.type === 'line' ? 'line' : 'bar', data: values }]
      })
    }
  }
}
watch(rightTab, (v) => {
  if (v === 'stats' && !statsLoaded) { statsLoaded = true; loadCharts() }
})
onMounted(async () => {
  await loadFieldOptions()
  await Promise.all([loadMessages(), loadNotices(), loadIndicators()])
  for (const mod of mainModels) { await loadModule(mod, 1) }
  if (!mainModels.length && chartMeta.length) { statsLoaded = true; loadCharts() }
})
onBeforeUnmount(() => { chartInstances.forEach(c => c && c.dispose()) })
<\/script>`
}

function genStyle() {
  return `<style scoped>
.lc-role-portal {
  padding: 10px 12px 16px;
}

.rp-more {
  display: flex;
  justify-content: center;
  padding: 6px 0 10px;
}

${MOBILE_BASE_STYLE}
</style>`
}

/**
 * @param {object} portalConfig 角色工作门户配置 JSON（后端 configJson）
 */
export function buildMobileRoleWorkPortalSfcTemplate(portalConfig) {
  return [
    genTemplate(),
    genScript(portalConfig),
    genStyle()
  ].join('\n\n')
}
