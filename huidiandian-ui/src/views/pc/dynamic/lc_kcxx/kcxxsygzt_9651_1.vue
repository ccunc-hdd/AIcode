<template>
  <div class="ra-wb">
    <div class="ra-wb-body">
      <!-- 左侧：上下结构 -->
      <div class="ra-wb-left">
        <!-- 左上：主模块标题 + 两个简易内容字段 -->
        <div class="ra-wb-main">
          <div class="ra-wb-title">{{ mainInfo[titleField] || '—' }}</div>
          <div class="ra-wb-main-meta">
            <span v-for="f in mainSimpleFields" :key="f.name" class="ra-wb-meta-item">
              <span class="ra-wb-meta-label">{{ f.label }}</span>
              <span v-if="isSliderField(f)" class="ra-wb-slider">
                <span class="ra-wb-slider-bar">
                  <span class="ra-wb-slider-fill" :style="{ width: sliderPercent(mainInfo[f.name]) + '%' }"></span>
                </span>
                <span class="ra-wb-slider-text">{{ sliderPercent(mainInfo[f.name]) }}%</span>
              </span>
              <el-rate v-else-if="isRateField(f)" :model-value="rateValue(mainInfo[f.name])" disabled size="small" />
              <el-tooltip v-else-if="isLongText(formatFieldValue(f, mainInfo[f.name]))"
                :content="String(formatFieldValue(f, mainInfo[f.name]))" placement="top" effect="dark">
                <span class="ra-wb-meta-value">{{ truncateText(formatFieldValue(f, mainInfo[f.name])) }}</span>
              </el-tooltip>
              <span v-else class="ra-wb-meta-value">{{ formatFieldValue(f, mainInfo[f.name]) }}</span>
            </span>
          </div>
        </div>

        <!-- 左下：子模块列表 -->
        <div class="ra-wb-list-panel">
          <div class="ra-wb-left-header">课程章节列表（共 {{ subList.length }} 项）</div>
          <div v-loading="loading" class="ra-wb-sub-list">
            <div v-for="(sub, idx) in subList" :key="sub.subId" class="ra-wb-sub-item"
              :class="{ active: currentSub && currentSub.subId === sub.subId }" @click="handleSelectSub(sub)">
              <div class="ra-wb-sub-order">{{ idx + 1 }}</div>
              <div class="ra-wb-sub-main">
                <div class="ra-wb-sub-title">{{ sub.subTitle || ('第 ' + (idx + 1) + ' 项') }}</div>
                <div class="ra-wb-sub-info">
                  <span v-if="durationField">{{ durationLabel }}：{{ formatValue(sub[durationField]) }}</span>
                  <span v-if="progressField">{{ progressLabel }}：{{ formatValue(sub[progressField]) }}</span>
                </div>
              </div>
              <el-tag :type="subStatusTagType(sub)" size="small">{{ subStatusText(sub) }}</el-tag>
            </div>
            <el-empty v-if="!loading && subList.length === 0" description="暂无子项数据" />
          </div>
        </div>
      </div>

      <!-- 右侧：三行结构 -->
      <div class="ra-wb-right">
        <template v-if="currentSub">
          <!-- 第一行：子模块数据标题 -->
          <div class="ra-wb-right-title-row">
            <span class="ra-wb-right-title">{{ currentSub.subTitle || '当前子项' }}</span>
            <div class="ra-wb-right-actions">
              <span class="ra-wb-duration">本次使用 {{ currentDuration }} 秒</span>
              <el-tag :type="timing ? 'success' : 'info'" size="small">{{ timing ? '计时中' : '未开始' }}</el-tag>
            </div>
          </div>

          <!-- 第二行：子模块前 5 个简易内容字段（浅色渐变背景） -->
          <div class="ra-wb-right-meta">
            <span v-for="f in subSimpleFields" :key="f.name" class="ra-wb-meta-item">
              <span class="ra-wb-meta-label">{{ f.label }}</span>
              <span v-if="isSliderField(f)" class="ra-wb-slider">
                <span class="ra-wb-slider-bar">
                  <span class="ra-wb-slider-fill" :style="{ width: sliderPercent(currentSub[f.name]) + '%' }"></span>
                </span>
                <span class="ra-wb-slider-text">{{ sliderPercent(currentSub[f.name]) }}%</span>
              </span>
              <el-rate v-else-if="isRateField(f)" :model-value="rateValue(currentSub[f.name])" disabled size="small" />
              <el-tooltip v-else-if="isLongText(formatFieldValue(f, currentSub[f.name]))"
                :content="String(formatFieldValue(f, currentSub[f.name]))" placement="top" effect="dark">
                <span class="ra-wb-meta-value">{{ truncateText(formatFieldValue(f, currentSub[f.name])) }}</span>
              </el-tooltip>
              <span v-else class="ra-wb-meta-value">{{ formatFieldValue(f, currentSub[f.name]) }}</span>
            </span>
          </div>

          <!-- 第三行：主体区域（占剩余高度，内部垂直滚动，只显示字段内容不显示字段名） -->
          <div class="ra-wb-content">
            <div v-for="f in subRichFields" :key="f.name" class="ra-wb-rich-block">
              <div v-if="isHtmlField(f)" class="ra-wb-rich-html" v-html="richContent(currentSub[f.name])"></div>
              <div v-else-if="f.componentType === 'audio'" class="ra-wb-rich-media">
                <audio v-if="currentSub[f.name]" :src="mediaUrl(currentSub[f.name])" controls />
                <span v-else class="ra-wb-rich-empty">—</span>
              </div>
              <div v-else-if="f.componentType === 'video'" class="ra-wb-rich-media">
                <video v-if="currentSub[f.name]" :src="mediaUrl(currentSub[f.name])" controls />
                <span v-else class="ra-wb-rich-empty">—</span>
              </div>
              <div v-else-if="isFileField(f)" class="ra-wb-rich-file">
                <a v-if="currentSub[f.name]" :href="mediaUrl(currentSub[f.name])" target="_blank"
                  rel="noopener">{{ mediaName(currentSub[f.name]) }}</a>
                <span v-else class="ra-wb-rich-empty">—</span>
              </div>
              <div v-else class="ra-wb-rich-text">{{ formatValue(currentSub[f.name]) }}</div>
            </div>
            <el-empty v-if="!hasRichContent" description="暂无内容" />
          </div>
        </template>
        <el-empty v-else description="请从左侧选择要使用的子项" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const MAIN_CODE = 'api_ra_365693207935324160_main_alloc_info'
const SUB_LIST_CODE = 'api_ra_365693207935324160_sub_alloc_list'
const INIT_CODE = 'api_ra_365693207935324160_init_sub_alloc'
const UPDATE_CODE = 'api_ra_365693207935324160_update_progress'

const infoFields = [{"name":"title","label":"课程编号","componentType":"input"},{"name":"category_id","label":"课程类型","componentType":"cascader"},{"name":"kczt","label":"课程状态","componentType":"select"},{"name":"kcmc","label":"课程名称","componentType":"input"},{"name":"kczl","label":"课程总时长","componentType":"input-number"},{"name":"sfmf","label":"是否免费","componentType":"switch"},{"name":"xf","label":"学分","componentType":"input-number"},{"name":"jf","label":"积分","componentType":"input-number"}]
const subBizFields = [{"name":"xxsc","label":"学习时长"},{"name":"xxjd","label":"学习进度"},{"name":"wczt","label":"完成状态"},{"name":"jyzt","label":"结业状态"},{"name":"ksxxsj","label":"开始学习时间"},{"name":"zhxxsj","label":"最后学习时间"},{"name":"sqkssj","label":"授权开始时间"},{"name":"sqjssj","label":"授权结束时间"},{"name":"use_duration","label":"使用时长(秒)"},{"name":"use_start_time","label":"开始使用时间"},{"name":"use_last_time","label":"最后使用时间"},{"name":"session_start_time","label":"本次开始时间"},{"name":"session_end_time","label":"本次结束时间"}]
const mainSimpleFields = [{"name":"kcmc","label":"课程名称","componentType":"input"},{"name":"kczl","label":"课程总时长","componentType":"input-number"}]
const subSimpleFields = [{"name":"zjbh","label":"章节编号","componentType":"input"},{"name":"sfmf","label":"是否免费","componentType":"switch"},{"name":"sfks","label":"是否考试","componentType":"switch"},{"name":"sfxx","label":"是否必修","componentType":"switch"},{"name":"zdsx","label":"章节顺序","componentType":"input-number"}]
const subRichFields = [{"name":"summary","label":"章节描述","componentType":"textarea"},{"name":"attachment","label":"附件","componentType":"upload"},{"name":"zjnr","label":"章节内容","componentType":"editor"},{"name":"zjyp","label":"章节音频","componentType":"audio"},{"name":"zjsp","label":"章节视频","componentType":"video"}]

/** 上报间隔：30 秒 */
const REPORT_INTERVAL = 30000
/** 每次上报累加的时长（秒） */
const STEP_SECONDS = 30

const route = useRoute()
const resourceId = ref(route.query.id || route.query.resourceId || null)
const userId = ref(null)

const mainInfo = ref({})
const subList = ref([])
const currentSub = ref(null)
const currentDuration = ref(0)
const timing = ref(false)
const loading = ref(false)

let timer = null

const titleField = infoFields.length > 0 ? infoFields[0].name : 'title'
const durationField = pickField(subBizFields, ['时长'])
const progressField = pickField(subBizFields, ['进度'])
const statusField = pickField(subBizFields, ['完成状态', '结业状态'])
const durationLabel = labelOf(subBizFields, durationField) || '使用时长'
const progressLabel = labelOf(subBizFields, progressField) || '使用进度'

function pickField(fields, keywords) {
  for (const f of fields) {
    for (const kw of keywords) {
      if ((f.label || '').indexOf(kw) >= 0) {
        return f.name
      }
    }
  }
  return null
}

function labelOf(fields, name) {
  const hit = fields.find(f => f.name === name)
  return hit ? hit.label : null
}

function unwrap(res) {
  if (!res || res.code !== 200) {
    return []
  }
  if (Array.isArray(res.data)) {
    return res.data
  }
  if (res.data && Array.isArray(res.data.rows)) {
    return res.data.rows
  }
  if (Array.isArray(res.rows)) {
    return res.rows
  }
  return []
}

function formatValue(value) {
  if (value === null || value === undefined || value === '') {
    return '—'
  }
  return value
}

/** 按组件类型格式化字段值：开关类显示「是/否」 */
function formatFieldValue(field, value) {
  if (value === null || value === undefined || value === '') {
    return '—'
  }
  const component = field && field.componentType ? String(field.componentType) : ''
  if (component === 'switch') {
    const text = String(value).trim().toLowerCase()
    return (text === '1' || text === 'true' || text === 'y' || text === 'yes') ? '是' : '否'
  }
  return value
}

/** 滑块字段（显示为进度条） */
function isSliderField(field) {
  return !!field && field.componentType === 'slider'
}

/** 评分字段（显示为星标） */
function isRateField(field) {
  return !!field && field.componentType === 'rate'
}

/** 滑块百分比：0-100，非法值按 0 处理 */
function sliderPercent(value) {
  const num = Number(value)
  if (isNaN(num)) {
    return 0
  }
  return Math.max(0, Math.min(100, Math.round(num)))
}

/** 评分星标数：0-5，非法值按 0 处理 */
function rateValue(value) {
  const num = Number(value)
  if (isNaN(num)) {
    return 0
  }
  return Math.max(0, Math.min(5, num))
}

/** 简易内容字段的截断长度（字符） */
const TEXT_TRUNCATE_LIMIT = 12

/** 内容是否超过截断长度（超出时悬停以气泡展示完整内容） */
function isLongText(value) {
  return value !== null && value !== undefined && String(value).length > TEXT_TRUNCATE_LIMIT
}

/** 截断内容：超过部分以省略号隐藏 */
function truncateText(value) {
  const text = value === null || value === undefined ? '' : String(value)
  return text.length > TEXT_TRUNCATE_LIMIT ? text.slice(0, TEXT_TRUNCATE_LIMIT) + '…' : text
}

/** 富文本字段 */
function isHtmlField(field) {
  return !!field && field.componentType === 'editor'
}

/** 附件/图片字段 */
function isFileField(field) {
  const component = field && field.componentType
  return component === 'upload' || component === 'image-upload'
}

/** 富文本内容（HTML 原样渲染） */
function richContent(value) {
  return value === null || value === undefined ? '' : String(value)
}

/** 附件/媒体地址：支持多值（逗号分隔，取第一个） */
function mediaUrl(value) {
  if (!value) {
    return ''
  }
  const first = String(value).split(',')[0].trim()
  if (first.indexOf('http') === 0) {
    return first
  }
  return first.indexOf('/') === 0 ? first : '/profile/' + first
}

/** 附件显示名：取路径最后一段 */
function mediaName(value) {
  if (!value) {
    return ''
  }
  const first = String(value).split(',')[0].trim()
  const parts = first.split('/')
  return parts[parts.length - 1] || first
}

/** 当前子项是否存在富内容 */
const hasRichContent = computed(() => {
  const sub = currentSub.value
  if (!sub) {
    return false
  }
  return subRichFields.some(f => {
    const v = sub[f.name]
    return v !== null && v !== undefined && v !== ''
  })
})

function subStatusText(sub) {
  if (!sub.subAllocId) {
    return '未分配'
  }
  if (statusField && String(sub[statusField]) === '1') {
    return '已完成'
  }
  return '进行中'
}

function subStatusTagType(sub) {
  if (!sub.subAllocId) {
    return 'info'
  }
  if (statusField && String(sub[statusField]) === '1') {
    return 'success'
  }
  return 'warning'
}

function call(code, params) {
  return request({ url: '/api/lc/data-service/' + code, method: 'post', data: params || {} })
}

async function loadMain() {
  const rows = unwrap(await call(MAIN_CODE, { userId: userId.value, resourceId: resourceId.value }))
  mainInfo.value = rows[0] || {}
}

async function loadSubList() {
  loading.value = true
  try {
    const rows = unwrap(await call(SUB_LIST_CODE, { userId: userId.value, resourceId: resourceId.value }))
    subList.value = rows
    if (currentSub.value) {
      const hit = rows.find(r => String(r.subId) === String(currentSub.value.subId))
      currentSub.value = hit || null
      if (hit && durationField) {
        currentDuration.value = Number(hit[durationField] || 0)
      }
    }
  } finally {
    loading.value = false
  }
}

async function initSubAlloc() {
  try {
    await call(INIT_CODE, { userId: userId.value, resourceId: resourceId.value })
  } catch (e) {
    console.warn('初始化子项分配记录失败', e)
  }
}

function stopTimer() {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
  timing.value = false
}

async function report() {
  const sub = currentSub.value
  if (!sub || !sub.subAllocId) {
    return
  }
  currentDuration.value += STEP_SECONDS
  const payload = {
    subAllocId: sub.subAllocId,
    userId: userId.value,
    resourceId: resourceId.value
  }
  if (durationField) {
    payload.duration = currentDuration.value
    sub[durationField] = currentDuration.value
  }
  if (progressField) {
    const ratio = subList.value.length > 0 ? Math.min(100, Math.round((currentDuration.value / (subList.value.length * 600)) * 100)) : 0
    payload.progress = ratio
    sub[progressField] = ratio
  }
  try {
    await call(UPDATE_CODE, payload)
  } catch (e) {
    console.warn('回写使用进度失败', e)
  }
}

function handleSelectSub(sub) {
  currentSub.value = sub
  currentDuration.value = durationField ? Number(sub[durationField] || 0) : 0
  stopTimer()
  if (!sub.subAllocId) {
    ElMessage.warning('该子项尚未分配，请先加入分配')
    return
  }
  timing.value = true
  timer = setInterval(report, REPORT_INTERVAL)
}

onMounted(async () => {
  if (!resourceId.value) {
    ElMessage.warning('未获取到资源数据ID，请从我的资源列表进入本页面')
    return
  }
  const info = await request({ url: '/getInfo', method: 'get' })
  userId.value = info && info.user ? (info.user.id ?? info.user.userId) : null
  if (!userId.value) {
    ElMessage.warning('未获取到当前登录用户信息')
    return
  }
  await loadMain()
  await initSubAlloc()
  await loadSubList()
})

onUnmounted(async () => {
  if (timing.value) {
    await report()
  }
  stopTimer()
})
</script>

<style scoped>
.ra-wb {
  height: calc(100vh - 120px);
  display: flex;
  flex-direction: column;
  background: #f0f2f5;
  padding: 12px;
  box-sizing: border-box;
}
.ra-wb-body {
  flex: 1;
  display: flex;
  gap: 12px;
  min-height: 0;
  overflow: hidden;
}
/* ===== 左侧：上下结构 ===== */
.ra-wb-left {
  width: 340px;
  min-width: 280px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 0;
}
.ra-wb-main {
  flex-shrink: 0;
  background: #fff;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  border-left: 4px solid #409eff;
  padding: 14px 16px;
}
.ra-wb-title {
  font-size: 17px;
  font-weight: 600;
  color: #303133;
  word-break: break-all;
}
.ra-wb-main-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 8px;
  font-size: 13px;
}
.ra-wb-list-panel {
  flex: 1;
  min-height: 0;
  background: #fff;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.ra-wb-left-header {
  padding: 12px 16px;
  font-weight: 600;
  color: #303133;
  border-bottom: 1px solid #ebeef5;
  flex-shrink: 0;
}
.ra-wb-sub-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}
.ra-wb-sub-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  margin-bottom: 8px;
  cursor: pointer;
  transition: all 0.2s;
}
.ra-wb-sub-item:hover {
  border-color: #c6e2ff;
  background: #f5f9ff;
}
.ra-wb-sub-item.active {
  border-color: #409eff;
  background: #ecf5ff;
  box-shadow: 0 0 6px rgba(64, 158, 255, 0.25);
}
.ra-wb-sub-order {
  width: 24px;
  height: 24px;
  line-height: 24px;
  text-align: center;
  border-radius: 50%;
  background: #f0f2f5;
  color: #606266;
  font-size: 12px;
  flex-shrink: 0;
}
.ra-wb-sub-main {
  flex: 1;
  min-width: 0;
}
.ra-wb-sub-title {
  font-size: 14px;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.ra-wb-sub-info {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}
/* ===== 右侧：三行结构 ===== */
.ra-wb-right {
  flex: 1;
  min-width: 0;
  min-height: 0;
  background: #fff;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.ra-wb-right-title-row {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 18px;
  border-bottom: 1px solid #ebeef5;
}
.ra-wb-right-title {
  font-size: 17px;
  font-weight: 600;
  color: #303133;
  word-break: break-all;
}
.ra-wb-right-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}
.ra-wb-duration {
  font-size: 13px;
  color: #909399;
}
.ra-wb-right-meta {
  flex-shrink: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  padding: 12px 18px;
  font-size: 13px;
  background: linear-gradient(90deg, #f5f9ff 0%, #eef5ff 55%, #ffffff 100%);
  border-bottom: 1px solid #ebeef5;
}
.ra-wb-meta-item {
  display: inline-flex;
  align-items: baseline;
  gap: 6px;
}
.ra-wb-meta-label {
  color: #909399;
}
.ra-wb-meta-value {
  color: #303133;
  font-weight: 500;
  word-break: break-all;
}
/* 滑块字段：进度条（外层灰条 100%，内层彩条按字段值百分比） */
.ra-wb-slider {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}
.ra-wb-slider-bar {
  display: inline-block;
  width: 100px;
  height: 8px;
  border-radius: 4px;
  background: #ebeef5;
  overflow: hidden;
}
.ra-wb-slider-fill {
  display: block;
  height: 100%;
  border-radius: 4px;
  background: #409eff;
  transition: width 0.3s;
}
.ra-wb-slider-text {
  font-size: 12px;
  color: #606266;
  min-width: 34px;
}
.ra-wb-content {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 16px 18px;
}
.ra-wb-rich-block + .ra-wb-rich-block {
  margin-top: 14px;
}
.ra-wb-rich-html {
  font-size: 14px;
  line-height: 1.8;
  color: #303133;
  word-break: break-word;
}
.ra-wb-rich-html :deep(img) {
  max-width: 100%;
}
.ra-wb-rich-text {
  font-size: 14px;
  line-height: 1.8;
  color: #303133;
  white-space: pre-wrap;
  word-break: break-word;
}
.ra-wb-rich-media audio,
.ra-wb-rich-media video {
  width: 100%;
  max-width: 640px;
}
.ra-wb-rich-file a {
  color: #409eff;
  text-decoration: none;
  font-size: 14px;
}
.ra-wb-rich-file a:hover {
  text-decoration: underline;
}
.ra-wb-rich-empty {
  color: #c0c4cc;
}
</style>