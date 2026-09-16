<template>
  <div class="xygzmh-portal">
    <!-- 左栏 -->
    <div class="portal-left">
      <div class="quick-panel">
        <div class="panel-title">快捷入口</div>
        <div class="quick-grid">
          <div v-for="entry in quickEntries" :key="entry.label" class="quick-item" @click="go(entry.path)">
            <el-icon class="quick-icon"><component :is="entry.icon" /></el-icon>
            <span class="quick-label">{{ entry.label }}</span>
          </div>
        </div>
      </div>

      <el-tabs v-model="leftTab" class="left-tabs">
        <el-tab-pane label="消息提醒" name="message">
          <div class="msg-list">
            <div v-for="m in messageList" :key="m.id" class="msg-item" @click="openMessage(m)">
              <div class="msg-subject">{{ m.subject }}</div>
              <div class="msg-meta">
                <el-tag size="small" type="info">{{ messageTypeLabel(m) }}</el-tag>
                <span class="msg-meta-item">{{ m.sender_name || '' }}</span>
                <span class="msg-meta-item">{{ m.create_time || '' }}</span>
              </div>
              <div class="msg-summary">{{ m.summary || '' }}</div>
            </div>
            <el-empty v-if="!messageList.length" description="暂无消息" :image-size="60" />
          </div>
          <el-pagination
            v-if="messageTotal > messageQuery.pageSize"
            layout="prev, pager, next, total"
            :total="messageTotal"
            :page-size="messageQuery.pageSize"
            :current-page="messageQuery.pageNum"
            small
            @current-change="onMessagePage"
          />
        </el-tab-pane>

        <el-tab-pane label="通知公告" name="notice">
          <div class="notice-list">
            <div v-for="n in noticeList" :key="n.id" class="notice-item" @click="go('/dynamic/lc_tzgg/form?id=' + n.id)">
              <div class="notice-title">{{ n.title }}</div>
              <div class="notice-meta">
                <el-tag size="small">{{ label('lc_tzgg_urgency', n.urgency) }}</el-tag>
                <span class="notice-meta-item">{{ n.source_dept || '' }}</span>
                <span class="notice-meta-item">{{ n.create_time || '' }}</span>
              </div>
            </div>
            <el-empty v-if="!noticeList.length" description="暂无公告" :image-size="60" />
          </div>
          <el-pagination
            v-if="noticeTotal > noticeQuery.pageSize"
            layout="prev, pager, next, total"
            :total="noticeTotal"
            :page-size="noticeQuery.pageSize"
            :current-page="noticeQuery.pageNum"
            small
            @current-change="onNoticePage"
          />
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 右栏 -->
    <div class="portal-right">
      <div class="indicator-row">
        <div v-for="card in indicatorCards" :key="card.key" class="indicator-card" @click="go(card.path)">
          <div class="indicator-value">{{ indicator[card.key] }}</div>
          <div class="indicator-name">{{ card.name }}</div>
        </div>
      </div>

      <el-tabs v-model="rightTab" class="right-tabs">
        <el-tab-pane label="我的课程" name="course">
          <div class="card-list">
            <div v-for="c in courseList" :key="c.fp_id" class="info-card">
              <div class="card-title">{{ c.course_title }}</div>
              <el-progress :percentage="pct(c.learn_progress)" :stroke-width="8" />
              <div class="card-row">已学 {{ c.learned_duration || 0 }} / 课程 {{ c.course_duration || 0 }}</div>
              <div class="card-row">上次学习：{{ c.last_study_time || '—' }}</div>
              <div class="card-row">状态：{{ label('lc_kcfp_category_id', c.category_id) }}</div>
              <div class="card-actions">
                <el-button type="primary" size="small" @click="go('/dynamic/347962374252269568/xyzxxxym_1847_0?id=' + c.course_id)">进入学习</el-button>
                <el-button size="small" @click="go('/dynamic/lc_zjfp/list?course_id=' + c.course_id + '&title=' + userId)">章节列表</el-button>
              </div>
            </div>
            <el-empty v-if="!courseList.length" description="暂无课程" />
          </div>
          <el-pagination
            v-if="courseTotal > courseQuery.pageSize"
            layout="prev, pager, next, total"
            :total="courseTotal"
            :page-size="courseQuery.pageSize"
            :current-page="courseQuery.pageNum"
            @current-change="onCoursePage"
          />
        </el-tab-pane>

        <el-tab-pane label="我的培训" name="train">
          <div class="card-list">
            <div v-for="t in trainList" :key="t.pf_id" class="info-card">
              <div class="card-title">{{ t.train_title }}</div>
              <el-progress :percentage="pct(t.finish_progress)" :stroke-width="8" />
              <div class="card-row">培训时间：{{ t.pxb_start_date || '—' }} ~ {{ t.pxb_end_date || '—' }}</div>
              <div class="card-row">分配方式：{{ label('lc_pxbfp_assign_type', t.assign_type) }}</div>
              <div class="card-row">状态：{{ label('lc_pxbfp_category_id', t.category_id) }}</div>
              <div class="card-actions">
                <el-button type="primary" size="small" @click="go('/dynamic/lc_pxb/form?id=' + t.train_id)">培训详情</el-button>
              </div>
            </div>
            <el-empty v-if="!trainList.length" description="暂无培训" />
          </div>
          <el-pagination
            v-if="trainTotal > trainQuery.pageSize"
            layout="prev, pager, next, total"
            :total="trainTotal"
            :page-size="trainQuery.pageSize"
            :current-page="trainQuery.pageNum"
            @current-change="onTrainPage"
          />
        </el-tab-pane>

        <el-tab-pane label="我的考试" name="exam">
          <div class="card-list">
            <div v-for="e in examList" :key="e.ke_id" class="info-card">
              <div class="card-title">{{ e.room_title }}</div>
              <div class="card-row">考试时间：{{ e.start_time || '—' }} ~ {{ e.end_time || '—' }}</div>
              <div class="card-row">状态：{{ label('lc_kskcfp_category_id', e.category_id) }}</div>
              <div class="card-row">是否交卷：{{ flagTrue(e.submit_flag) ? '已交卷' : '未交卷' }}</div>
              <div class="card-row">成绩：{{ e.score ?? '—' }}</div>
              <div class="card-actions">
                <el-button type="primary" size="small" @click="go('/dynamic/lc_kcgl/form?id=' + e.room_id)">考场详情</el-button>
                <el-button v-if="flagTrue(e.submit_flag)" size="small" @click="go('/dynamic/lc_djjl/list?ksid=' + userId)">答卷记录</el-button>
              </div>
            </div>
            <el-empty v-if="!examList.length" description="暂无考试" />
          </div>
          <el-pagination
            v-if="examTotal > examQuery.pageSize"
            layout="prev, pager, next, total"
            :total="examTotal"
            :page-size="examQuery.pageSize"
            :current-page="examQuery.pageNum"
            @current-change="onExamPage"
          />
        </el-tab-pane>

        <el-tab-pane label="统计分析" name="stats">
          <div class="charts-grid">
            <div v-for="(meta, i) in chartMeta" :key="meta.code" class="chart-box">
              <div class="chart-title">{{ meta.title }}</div>
              <div :ref="el => setChartRef(i, el)" class="chart-canvas"></div>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onBeforeUnmount, nextTick, watch } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import {
  Reading, EditPen, Tickets, CircleCheck, Notebook,
  ChatDotRound, Document, Files, AlarmClock
} from '@element-plus/icons-vue'
import request from '@/utils/request'

const router = useRouter()

const leftTab = ref('message')
const rightTab = ref('course')
const userId = ref(null)

const quickEntries = [
  { label: '我的课程', path: '/dynamic/lc_kcfp/list', icon: Reading },
  { label: '我的培训', path: '/dynamic/lc_pxbfp/list', icon: EditPen },
  { label: '我的考试', path: '/dynamic/lc_kskcfp/list', icon: Tickets },
  { label: '错题本', path: '/dynamic/lc_ctgl/list', icon: CircleCheck },
  { label: '学习笔记', path: '/dynamic/lc_xxbj/list', icon: Notebook },
  { label: '学习讨论', path: '/dynamic/lc_xxtl/list', icon: ChatDotRound },
  { label: '课程申请', path: '/dynamic/lc_kcsq/list', icon: Document },
  { label: '培训班申请', path: '/dynamic/lc_pxbsq/list', icon: Files },
  { label: '考场申请', path: '/dynamic/lc_zxkskcsq/list', icon: AlarmClock }
]

const indicator = reactive({ course_count: 0, train_count: 0, exam_count: 0, credit: 0 })
const indicatorCards = [
  { key: 'course_count', name: '我的课程数', path: '/dynamic/lc_kcfp/list' },
  { key: 'train_count', name: '我的培训班数', path: '/dynamic/lc_pxbfp/list' },
  { key: 'exam_count', name: '待考试数', path: '/dynamic/lc_kskcfp/list' },
  { key: 'credit', name: '已获学分', path: '/dynamic/lc_pxbfp/list' }
]

const categoryMaps = reactive({})
const CATEGORY_TYPES = [
  'lc_tzgg_urgency', 'lc_kcfp_category_id', 'lc_kc_category_id',
  'lc_pxbfp_category_id', 'lc_pxbfp_assign_type', 'lc_kskcfp_category_id',
  'lc_pxb_category_id', 'lc_stgl_category_id'
]

const messageList = ref([])
const messageTotal = ref(0)
const messageQuery = reactive({ pageNum: 1, pageSize: 10 })

const noticeList = ref([])
const noticeTotal = ref(0)
const noticeQuery = reactive({ pageNum: 1, pageSize: 10 })

const courseList = ref([])
const courseTotal = ref(0)
const courseQuery = reactive({ pageNum: 1, pageSize: 6 })

const trainList = ref([])
const trainTotal = ref(0)
const trainQuery = reactive({ pageNum: 1, pageSize: 6 })

const examList = ref([])
const examTotal = ref(0)
const examQuery = reactive({ pageNum: 1, pageSize: 6 })

const chartRefs = []
const chartInstances = []
let statsLoaded = false

const chartMeta = [
  { code: 'api_xygzmh_chart_course_status', type: 'bar', title: '我的课程状态分布', mapper: rows => mapCategoryRows(rows, 'lc_kcfp_category_id') },
  { code: 'api_xygzmh_chart_course_duration_trend', type: 'line', title: '近12个月课程学习时长趋势', mapper: mapTrendRows },
  { code: 'api_xygzmh_chart_course_category', type: 'pie', title: '我的课程分类占比', mapper: rows => mapCategoryRows(rows, 'lc_kc_category_id') },
  { code: 'api_xygzmh_chart_train_progress', type: 'bar', title: '我的培训完成进度分布', mapper: rows => mapNamedRows(rows, 'progress_range') },
  { code: 'api_xygzmh_chart_train_trend', type: 'line', title: '近12个月培训完成数趋势', mapper: mapTrendRows },
  { code: 'api_xygzmh_chart_train_category', type: 'pie', title: '我的培训分类占比', mapper: rows => mapCategoryRows(rows, 'lc_pxb_category_id') },
  { code: 'api_xygzmh_chart_exam_status', type: 'bar', title: '我的考试状态分布', mapper: rows => mapNamedRows(rows, 'status_name') },
  { code: 'api_xygzmh_chart_exam_score', type: 'line', title: '近12个月考试成绩趋势', mapper: mapTrendRows },
  { code: 'api_xygzmh_chart_wrong_category', type: 'pie', title: '错题分类占比', mapper: rows => mapCategoryRows(rows, 'lc_stgl_category_id') },
  { code: 'api_xygzmh_chart_overview', type: 'bar', title: '我的学习数据量概览', mapper: mapOverviewRows }
]

function go(path) {
  if (!path) return
  router.push(path)
}

function pct(v) {
  const n = Number(v)
  if (isNaN(n)) return 0
  return Math.min(100, Math.max(0, Math.round(n)))
}

function flagTrue(v) {
  return v === '1' || v === 1 || v === true
}

function label(categoryType, id) {
  if (id === null || id === undefined || id === '') return '—'
  const m = categoryMaps[categoryType] || {}
  return m[id] || id
}

async function loadCategoryMap(categoryType) {
  try {
    const res = await request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType } })
    const data = (res && res.data) || []
    let list = []
    if (Array.isArray(data)) {
      list = data[0] && Array.isArray(data[0].children) ? data[0].children : data
    }
    const map = {}
    ;(list || []).forEach(item => { map[item.id] = item.label })
    categoryMaps[categoryType] = map
  } catch (e) {
    categoryMaps[categoryType] = {}
  }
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
  let rows = []
  let total = 0
  if (res && res.code === 200) {
    const data = res.data
    if (Array.isArray(data)) {
      rows = data
      total = data.length
    } else if (data && Array.isArray(data.rows)) {
      rows = data.rows
      total = Number(data.total || 0)
    } else if (Array.isArray(res.rows)) {
      rows = res.rows
      total = Number(res.total || 0)
    }
  }
  return { rows, total }
}

function mapCategoryRows(rows, categoryType) {
  return (rows || []).map(r => ({ name: label(categoryType, r.category_id), value: Number(r.value ?? 0) }))
}

function mapNamedRows(rows, nameField) {
  return (rows || []).map(r => ({ name: r[nameField], value: Number(r.value ?? 0) }))
}

function mapTrendRows(rows) {
  return (rows || []).map(r => ({ name: r.month, value: Number(r.value ?? 0) }))
}

function mapOverviewRows(rows) {
  const r = (rows && rows[0]) || {}
  return [
    { name: '我的课程数', value: Number(r.course_count ?? 0) },
    { name: '我的培训班数', value: Number(r.train_count ?? 0) },
    { name: '我的考场分配数', value: Number(r.exam_count ?? 0) },
    { name: '我的错题数', value: Number(r.wrong_count ?? 0) },
    { name: '我的申请数', value: Number(r.apply_count ?? 0) }
  ]
}

function renderBar(dom, title, rows) {
  if (!dom) return
  const chart = echarts.init(dom)
  chart.setOption({
    title: { text: title, left: 'center', top: 0, textStyle: { fontSize: 13 } },
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 16, top: 36, bottom: 24 },
    xAxis: { type: 'category', data: rows.map(r => r.name), axisLabel: { interval: 0, rotate: rows.length > 4 ? 20 : 0 } },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{ type: 'bar', data: rows.map(r => r.value), barMaxWidth: 36, label: { show: true, position: 'top' } }]
  })
  chartInstances.push(chart)
}

function renderLine(dom, title, rows) {
  if (!dom) return
  const chart = echarts.init(dom)
  chart.setOption({
    title: { text: title, left: 'center', top: 0, textStyle: { fontSize: 13 } },
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 16, top: 36, bottom: 24 },
    xAxis: { type: 'category', data: rows.map(r => r.name), boundaryGap: false },
    yAxis: { type: 'value' },
    series: [{ type: 'line', data: rows.map(r => r.value), smooth: true, areaStyle: { opacity: 0.08 } }]
  })
  chartInstances.push(chart)
}

function renderPie(dom, title, rows) {
  if (!dom) return
  const chart = echarts.init(dom)
  chart.setOption({
    title: { text: title, left: 'center', top: 0, textStyle: { fontSize: 13 } },
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0, type: 'scroll' },
    series: [{ type: 'pie', radius: ['30%', '58%'], center: ['50%', '50%'], data: rows.map(r => ({ name: r.name, value: r.value })), label: { formatter: '{b}: {d}%' } }]
  })
  chartInstances.push(chart)
}

function setChartRef(i, el) {
  if (el) chartRefs[i] = el
}

async function loadStatsCharts() {
  if (statsLoaded) return
  if (!userId.value) return
  statsLoaded = true
  const params = { userId: userId.value }
  const all = await Promise.all(chartMeta.map(m => ds(m.code, params)))
  await nextTick()
  all.forEach((rows, i) => {
    const meta = chartMeta[i]
    const data = meta.mapper(rows)
    if (meta.type === 'bar') renderBar(chartRefs[i], meta.title, data)
    else if (meta.type === 'line') renderLine(chartRefs[i], meta.title, data)
    else renderPie(chartRefs[i], meta.title, data)
  })
}

function resolveBizType(bizType) {
  const bt = String(bizType || '')
  if (/exam|考试|考场|kcgl|kskcfp/i.test(bt)) return { label: '考试提醒', route: '/dynamic/lc_kcgl/form' }
  if (/score|成绩|djjl|cj/i.test(bt)) return { label: '成绩发布提醒', route: '/dynamic/lc_djjl/form' }
  if (/train|培训|pxb|pxbfp/i.test(bt)) return { label: '培训班开班提醒', route: '/dynamic/lc_pxb/form' }
  if (/course|课程|kcfp|kc/i.test(bt)) return { label: '课程分配提醒', route: '/dynamic/lc_kc/form' }
  return { label: '消息提醒', route: '' }
}

function messageTypeLabel(m) {
  return resolveBizType(m.biz_type || m.message_type).label
}

function openMessage(m) {
  const info = resolveBizType(m.biz_type)
  if (!info.route) return
  let id = ''
  try {
    if (m.biz_data) {
      const d = typeof m.biz_data === 'string' ? JSON.parse(m.biz_data) : m.biz_data
      id = d.id || d.businessId || d.main_id || d.room_id || d.course_id || d.train_id || d.kcid || ''
    }
  } catch (e) {
    id = ''
  }
  if (id) {
    router.push(info.route + '?id=' + id)
  } else {
    router.push(info.route)
  }
}

async function loadUser() {
  try {
    const res = await request({ url: '/getInfo', method: 'get' })
    const user = (res && (res.user || res.data)) || {}
    userId.value = user.id || null
    return !!userId.value
  } catch (e) {
    return false
  }
}

async function loadIndicator() {
  const rows = await ds('api_xygzmh_indicator', { userId: userId.value })
  const r = (rows && rows[0]) || {}
  indicator.course_count = Number(r.course_count ?? 0)
  indicator.train_count = Number(r.train_count ?? 0)
  indicator.exam_count = Number(r.exam_count ?? 0)
  indicator.credit = Number(r.credit ?? 0)
}

async function loadNotice() {
  const { rows, total } = await dsList('api_xygzmh_notice', { pageNum: noticeQuery.pageNum, pageSize: noticeQuery.pageSize })
  noticeList.value = rows
  noticeTotal.value = total
}

async function loadMessage() {
  try {
    const res = await request({ url: '/system/message/inbox', method: 'get', params: { pageNum: messageQuery.pageNum, pageSize: messageQuery.pageSize } })
    if (res && res.code === 200) {
      const data = res.data
      let rows = []
      let total = 0
      if (Array.isArray(data)) {
        rows = data
        total = data.length
      } else if (data && Array.isArray(data.rows)) {
        rows = data.rows
        total = Number(data.total || 0)
      } else if (Array.isArray(res.rows)) {
        rows = res.rows
        total = Number(res.total || 0)
      }
      messageList.value = rows
      messageTotal.value = total
    }
  } catch (e) {}
}

async function loadCourse() {
  const { rows, total } = await dsList('api_xygzmh_course', { userId: userId.value, pageNum: courseQuery.pageNum, pageSize: courseQuery.pageSize })
  courseList.value = rows
  courseTotal.value = total
}

async function loadTrain() {
  const { rows, total } = await dsList('api_xygzmh_train', { userId: userId.value, pageNum: trainQuery.pageNum, pageSize: trainQuery.pageSize })
  trainList.value = rows
  trainTotal.value = total
}

async function loadExam() {
  const { rows, total } = await dsList('api_xygzmh_exam', { userId: userId.value, pageNum: examQuery.pageNum, pageSize: examQuery.pageSize })
  examList.value = rows
  examTotal.value = total
}

function onMessagePage(p) {
  messageQuery.pageNum = p
  loadMessage()
}

function onNoticePage(p) {
  noticeQuery.pageNum = p
  loadNotice()
}

function onCoursePage(p) {
  courseQuery.pageNum = p
  loadCourse()
}

function onTrainPage(p) {
  trainQuery.pageNum = p
  loadTrain()
}

function onExamPage(p) {
  examQuery.pageNum = p
  loadExam()
}

function resizeCharts() {
  chartInstances.forEach(c => c.resize())
}

watch(rightTab, (val) => {
  if (val === 'stats') {
    nextTick(() => loadStatsCharts())
  }
})

onMounted(async () => {
  CATEGORY_TYPES.forEach(t => loadCategoryMap(t))
  const ok = await loadUser()
  if (ok) {
    loadIndicator()
    loadNotice()
    loadMessage()
    loadCourse()
    loadTrain()
    loadExam()
    if (rightTab.value === 'stats') loadStatsCharts()
  }
  window.addEventListener('resize', resizeCharts)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  chartInstances.forEach(c => c.dispose())
})
</script>

<style scoped>
.xygzmh-portal {
  display: flex;
  gap: 16px;
  padding: 16px;
  min-height: 100vh;
  box-sizing: border-box;
  background: #f5f7fa;
}

.portal-left {
  width: 320px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.portal-right {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.quick-panel,
.left-tabs,
.right-tabs {
  background: #fff;
  border-radius: 8px;
  padding: 12px 16px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);
}

.panel-title {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 12px;
  color: #303133;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 10px 4px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;
}

.quick-item:hover {
  background: #ecf5ff;
}

.quick-icon {
  font-size: 22px;
  color: #409eff;
}

.quick-label {
  font-size: 12px;
  color: #606266;
}

.msg-list,
.notice-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.msg-item,
.notice-item {
  border-bottom: 1px solid #f0f0f0;
  padding-bottom: 10px;
  cursor: pointer;
}

.msg-item:hover .msg-subject,
.notice-item:hover .notice-title {
  color: #409eff;
}

.msg-subject,
.notice-title {
  font-size: 13px;
  color: #303133;
  font-weight: 500;
}

.msg-meta,
.notice-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
}

.msg-summary {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.indicator-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.indicator-card {
  background: #fff;
  border-radius: 8px;
  padding: 20px 16px;
  text-align: center;
  cursor: pointer;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);
  transition: transform 0.2s;
}

.indicator-card:hover {
  transform: translateY(-2px);
}

.indicator-value {
  font-size: 28px;
  font-weight: 700;
  color: #409eff;
}

.indicator-name {
  margin-top: 6px;
  font-size: 13px;
  color: #606266;
}

.card-list {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}

.info-card {
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 16px;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 10px;
}

.card-row {
  font-size: 13px;
  color: #606266;
  margin-top: 6px;
}

.card-actions {
  margin-top: 12px;
  display: flex;
  gap: 8px;
}

.charts-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}

.chart-box {
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 10px;
}

.chart-title {
  font-size: 13px;
  color: #303133;
  text-align: center;
  margin-bottom: 4px;
}

.chart-canvas {
  width: 100%;
  height: 260px;
}
</style>
