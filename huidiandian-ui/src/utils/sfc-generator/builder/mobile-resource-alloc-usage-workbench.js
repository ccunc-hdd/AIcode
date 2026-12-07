/**
 * 资源使用工作台页面（手机版）SFC 生成器
 *
 * 形态遵循平台手机版规范（Vant 4）：顶部主模块信息 → 子模块切换（横向滚动）→
 * 当前子模块的简易内容字段（浅色渐变）→ 富内容区域（内部滚动，只显示内容不显示字段名）。
 * 行为与电脑版一致：进入时初始化子模块分配记录，切换子模块后每 30 秒回写
 * 使用时长 / 开始使用时间 / 最后使用时间 / 本次开始时间 / 本次结束时间。
 *
 * @param {Object} config 后端 /lowcode/resourceAlloc/pageConfigJson/{id} 返回的上下文
 * @returns {String} Vue SFC 源码
 */
export function buildMobileResourceAllocUsageWorkbenchSfc(config) {
    const ctx = config || {}
    const prefix = ctx.servicePrefix || ''
    const infoFields = ctx.infoFields || []
    const subBizFields = ctx.subBizFields || []
    // 顶部：主模块简易内容字段（前 2 个）
    const mainSimpleFields = (ctx.simpleFields || []).slice(0, 2)
    // 子模块前 5 个简易内容字段
    const subSimpleFields = ctx.subSimpleFields || []
    // 子模块富内容字段（多行文本 / 富文本 / 附件 / 音频 / 视频）
    const subRichFields = ctx.subRichFields || []
    const subModelName = escapeJs(ctx.subModelName || '子项')

    const mainCode = prefix + '_main_alloc_info'
    const subListCode = prefix + '_sub_alloc_list'
    const initCode = prefix + '_init_sub_alloc'
    const updateCode = prefix + '_update_progress'

    return `<template>
  <div class="ra-m-wb">
    <div class="ra-m-wb-header">
      <div class="ra-m-wb-title">{{ mainInfo[titleField] || '—' }}</div>
      <div class="ra-m-wb-meta">
        <span v-for="f in mainSimpleFields" :key="f.name" class="ra-m-wb-meta-item">
          <span class="ra-m-wb-meta-label">{{ f.label }}</span>
          <span class="ra-m-wb-meta-value">{{ displayValue(f, mainInfo[f.name]) }}</span>
        </span>
      </div>
    </div>

    <div class="ra-m-wb-tabs">
      <div v-for="(sub, idx) in subList" :key="sub.subId" class="ra-m-wb-tab"
        :class="{ active: currentSub && currentSub.subId === sub.subId }" @click="handleSelectSub(sub)">
        <span class="ra-m-wb-tab-idx">{{ idx + 1 }}</span>
        <span class="ra-m-wb-tab-title">{{ sub.subTitle || ('第 ' + (idx + 1) + ' 项') }}</span>
      </div>
      <van-empty v-if="!loading && subList.length === 0" description="暂无子项数据" image-size="80" />
    </div>

    <template v-if="currentSub">
      <div class="ra-m-wb-sub-title">
        <span>{{ currentSub.subTitle || '当前子项' }}</span>
        <van-tag :type="timing ? 'success' : 'default'">{{ timing ? '计时中 ' + currentDuration + 's' : '未开始' }}</van-tag>
      </div>

      <div class="ra-m-wb-sub-meta">
        <span v-for="f in subSimpleFields" :key="f.name" class="ra-m-wb-meta-item">
          <span class="ra-m-wb-meta-label">{{ f.label }}</span>
          <span class="ra-m-wb-meta-value">{{ displayValue(f, currentSub[f.name]) }}</span>
        </span>
      </div>

      <div class="ra-m-wb-content">
        <div v-for="f in subRichFields" :key="f.name" class="ra-m-wb-rich-block">
          <div v-if="isHtmlField(f)" class="ra-m-wb-rich-html" v-html="richContent(currentSub[f.name])"></div>
          <div v-else-if="f.componentType === 'audio'" class="ra-m-wb-rich-media">
            <audio v-if="currentSub[f.name]" :src="mediaUrl(currentSub[f.name])" controls />
            <span v-else class="ra-m-wb-rich-empty">—</span>
          </div>
          <div v-else-if="f.componentType === 'video'" class="ra-m-wb-rich-media">
            <video v-if="currentSub[f.name]" :src="mediaUrl(currentSub[f.name])" controls />
            <span v-else class="ra-m-wb-rich-empty">—</span>
          </div>
          <div v-else-if="isFileField(f)" class="ra-m-wb-rich-file">
            <a v-if="currentSub[f.name]" :href="mediaUrl(currentSub[f.name])" target="_blank"
              rel="noopener">{{ mediaName(currentSub[f.name]) }}</a>
            <span v-else class="ra-m-wb-rich-empty">—</span>
          </div>
          <div v-else class="ra-m-wb-rich-text">{{ formatValue(currentSub[f.name]) }}</div>
        </div>
        <van-empty v-if="!hasRichContent" description="暂无内容" image-size="80" />
      </div>
    </template>
    <van-empty v-else description="请选择上方子项开始使用" image-size="80" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { showToast } from 'vant'
import request from '@/utils/request'

const MAIN_CODE = '${mainCode}'
const SUB_LIST_CODE = '${subListCode}'
const INIT_CODE = '${initCode}'
const UPDATE_CODE = '${updateCode}'

const infoFields = ${JSON.stringify(infoFields)}
const subBizFields = ${JSON.stringify(subBizFields)}
const mainSimpleFields = ${JSON.stringify(mainSimpleFields)}
const subSimpleFields = ${JSON.stringify(subSimpleFields)}
const subRichFields = ${JSON.stringify(subRichFields)}

/** 上报间隔：30 秒；每次上报累加的时长（秒） */
const REPORT_INTERVAL = 30000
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

/** 简易内容字段的截断长度（字符） */
const TEXT_TRUNCATE_LIMIT = 12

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
  return String(value)
}

function isLongText(value) {
  return value !== null && value !== undefined && String(value).length > TEXT_TRUNCATE_LIMIT
}

function truncateText(value) {
  const text = value === null || value === undefined ? '' : String(value)
  return text.length > TEXT_TRUNCATE_LIMIT ? text.slice(0, TEXT_TRUNCATE_LIMIT) + '…' : text
}

/** 字段展示值：开关转是/否；滑块与评分按数字展示，超长内容截断 */
function displayValue(field, value) {
  const component = field && field.componentType ? String(field.componentType) : ''
  if (component === 'slider') {
    return sliderPercent(value) + '%'
  }
  if (component === 'rate') {
    return rateValue(value) + ' 星'
  }
  const text = formatFieldValue(field, value)
  return isLongText(text) ? truncateText(text) : text
}

function sliderPercent(value) {
  const num = Number(value)
  if (isNaN(num)) {
    return 0
  }
  return Math.max(0, Math.min(100, Math.round(num)))
}

function rateValue(value) {
  const num = Number(value)
  if (isNaN(num)) {
    return 0
  }
  return Math.max(0, Math.min(5, num))
}

function isHtmlField(field) {
  return !!field && field.componentType === 'editor'
}

function isFileField(field) {
  const component = field && field.componentType
  return component === 'upload' || component === 'image-upload'
}

function richContent(value) {
  return value === null || value === undefined ? '' : String(value)
}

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

function mediaName(value) {
  if (!value) {
    return ''
  }
  const first = String(value).split(',')[0].trim()
  const parts = first.split('/')
  return parts[parts.length - 1] || first
}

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

function call(code, params) {
  return request({ url: '/api/lc/data-service/' + code, method: 'post', data: params || {} })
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
    const ratio = subList.value.length > 0
      ? Math.min(100, Math.round((currentDuration.value / (subList.value.length * 600)) * 100)) : 0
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
    showToast('该子项尚未分配，请先加入分配')
    return
  }
  timing.value = true
  timer = setInterval(report, REPORT_INTERVAL)
}

onMounted(async () => {
  if (!resourceId.value) {
    showToast('未获取到资源数据ID，请从我的资源列表进入本页面')
    return
  }
  const info = await request({ url: '/getInfo', method: 'get' })
  userId.value = info && info.user ? (info.user.id ?? info.user.userId) : null
  if (!userId.value) {
    showToast('未获取到当前登录用户信息')
    return
  }
  loading.value = true
  try {
    const params = { userId: userId.value, resourceId: resourceId.value }
    const mainRows = unwrap(await call(MAIN_CODE, params))
    mainInfo.value = mainRows[0] || {}
    try {
      await call(INIT_CODE, params)
    } catch (e) {
      console.warn('初始化子项分配记录失败', e)
    }
    subList.value = unwrap(await call(SUB_LIST_CODE, params))
  } finally {
    loading.value = false
  }
})

onUnmounted(async () => {
  if (timing.value) {
    await report()
  }
  stopTimer()
})
</script>

<style scoped>
.ra-m-wb {
  min-height: 100vh;
  background: #f7f8fa;
  padding-bottom: 12px;
  box-sizing: border-box;
}
.ra-m-wb-header {
  background: #fff;
  padding: 14px 16px;
  border-bottom: 1px solid #ebedf0;
}
.ra-m-wb-title {
  font-size: 17px;
  font-weight: 600;
  color: #323233;
  word-break: break-all;
}
.ra-m-wb-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 8px;
  font-size: 12px;
}
.ra-m-wb-meta-label {
  color: #969799;
}
.ra-m-wb-meta-value {
  color: #323233;
}
.ra-m-wb-tabs {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  padding: 10px 12px;
  background: #fff;
  border-bottom: 1px solid #ebedf0;
}
.ra-m-wb-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
  max-width: 180px;
  padding: 6px 12px;
  border-radius: 16px;
  background: #f2f3f5;
  font-size: 13px;
  color: #646566;
}
.ra-m-wb-tab.active {
  background: #e8f3ff;
  color: #1989fa;
  font-weight: 600;
}
.ra-m-wb-tab-idx {
  width: 18px;
  height: 18px;
  line-height: 18px;
  text-align: center;
  border-radius: 50%;
  background: #fff;
  font-size: 11px;
}
.ra-m-wb-tab-title {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.ra-m-wb-sub-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 12px 16px 6px;
  font-size: 16px;
  font-weight: 600;
  color: #323233;
}
.ra-m-wb-sub-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  padding: 10px 16px;
  font-size: 12px;
  background: linear-gradient(90deg, #f5f9ff 0%, #eef5ff 55%, #ffffff 100%);
  border-top: 1px solid #ebedf0;
  border-bottom: 1px solid #ebedf0;
}
.ra-m-wb-content {
  padding: 12px 16px;
}
.ra-m-wb-rich-block + .ra-m-wb-rich-block {
  margin-top: 14px;
}
.ra-m-wb-rich-html {
  font-size: 14px;
  line-height: 1.8;
  color: #323233;
  word-break: break-word;
}
.ra-m-wb-rich-html :deep(img) {
  max-width: 100%;
}
.ra-m-wb-rich-text {
  font-size: 14px;
  line-height: 1.8;
  color: #323233;
  white-space: pre-wrap;
  word-break: break-word;
}
.ra-m-wb-rich-media audio,
.ra-m-wb-rich-media video {
  width: 100%;
}
.ra-m-wb-rich-file a {
  color: #1989fa;
  text-decoration: none;
  font-size: 14px;
}
.ra-m-wb-rich-empty {
  color: #c8c9cc;
}
</style>`
}

/**
 * 转义字符串，避免生成的 SFC 源码出现语法错误
 */
function escapeJs(value) {
    return String(value == null ? '' : value)
        .replace(/\\/g, '\\\\')
        .replace(/'/g, "\\'")
        .replace(/\r?\n/g, ' ')
}
