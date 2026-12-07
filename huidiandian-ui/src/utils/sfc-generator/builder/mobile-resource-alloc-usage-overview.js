/**
 * 资源使用概况页面（手机版）SFC 生成器
 *
 * 形态遵循平台手机版规范（Vant 4）：顶部资源信息 → 使用统计 → 总体进度 →
 * 子模块完成情况卡片列表。数据接口与电脑版共用（sys_lc_data_service）。
 *
 * @param {Object} config 后端 /lowcode/resourceAlloc/pageConfigJson/{id} 返回的上下文
 * @returns {String} Vue SFC 源码
 */
export function buildMobileResourceAllocUsageOverviewSfc(config) {
    const ctx = config || {}
    const prefix = ctx.servicePrefix || ''
    const infoFields = ctx.infoFields || []
    const subSimpleFields = ctx.subSimpleFields || []
    const mainModelName = escapeJs(ctx.mainModelName || '资源')
    const subModelName = escapeJs(ctx.subModelName || '子项')

    const mainCode = prefix + '_main_alloc_info'
    const statCode = prefix + '_usage_stat'
    const subListCode = prefix + '_sub_alloc_list'

    return `<template>
  <div class="ra-m-uo">
    <div class="ra-m-uo-header">
      <div class="ra-m-uo-title">{{ mainInfo[titleField] || '—' }}</div>
      <div class="ra-m-uo-meta">
        <span v-for="f in mainFields" :key="f.name" class="ra-m-uo-meta-item">
          <span class="ra-m-uo-meta-label">{{ f.label }}</span>
          <span class="ra-m-uo-meta-value">{{ displayValue(f, mainInfo[f.name]) }}</span>
        </span>
      </div>
    </div>

    <div class="ra-m-uo-stats">
      <div class="ra-m-uo-stat">
        <div class="ra-m-uo-stat-v">{{ stat.finishedCount || 0 }}</div>
        <div class="ra-m-uo-stat-l">已完成</div>
      </div>
      <div class="ra-m-uo-stat">
        <div class="ra-m-uo-stat-v ra-warn">{{ stat.unfinishedCount || 0 }}</div>
        <div class="ra-m-uo-stat-l">未完成</div>
      </div>
      <div class="ra-m-uo-stat">
        <div class="ra-m-uo-stat-v ra-ok">{{ stat.totalDuration || 0 }}</div>
        <div class="ra-m-uo-stat-l">累计时长(秒)</div>
      </div>
    </div>

    <div class="ra-m-uo-progress">
      <div class="ra-m-uo-progress-head">
        <span>总体完成进度</span>
        <span>{{ progressPercent }}%</span>
      </div>
      <van-progress :percentage="progressPercent" :show-pivot="false" stroke-width="8" />
    </div>

    <div class="ra-m-uo-list-title">${subModelName}完成情况（{{ subList.length }}）</div>
    <div v-loading="loading" class="ra-m-uo-list">
      <div v-for="(sub, idx) in subList" :key="sub.subId" class="ra-m-uo-item">
        <div class="ra-m-uo-item-head">
          <span class="ra-m-uo-item-idx">{{ idx + 1 }}</span>
          <span class="ra-m-uo-item-title">{{ sub.subTitle || ('第 ' + (idx + 1) + ' 项') }}</span>
          <van-tag :type="statusTagType(sub)">{{ statusText(sub) }}</van-tag>
        </div>
        <div class="ra-m-uo-item-info">
          <span v-for="f in subSimpleFields" :key="f.name" class="ra-m-uo-info-item">
            {{ f.label }}：{{ displayValue(f, sub[f.name]) }}
          </span>
        </div>
      </div>
      <van-empty v-if="!loading && subList.length === 0" description="暂无子项数据" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { showToast } from 'vant'
import request from '@/utils/request'

const MAIN_CODE = '${mainCode}'
const STAT_CODE = '${statCode}'
const SUB_LIST_CODE = '${subListCode}'

const infoFields = ${JSON.stringify(infoFields)}
const subSimpleFields = ${JSON.stringify(subSimpleFields)}

const route = useRoute()
const resourceId = ref(route.query.id || route.query.resourceId || null)
const userId = ref(null)

const mainInfo = ref({})
const stat = ref({})
const subList = ref([])
const loading = ref(false)

const titleField = infoFields.length > 0 ? infoFields[0].name : 'title'
/** 顶部展示：标题字段之外的简易内容字段（最多 2 个） */
const mainFields = computed(() => infoFields.slice(1, 3))

const progressPercent = computed(() => {
  const total = Number(stat.value.totalCount || 0)
  const finished = Number(stat.value.finishedCount || 0)
  if (total <= 0) {
    return 0
  }
  return Math.min(100, Math.round(finished * 100 / total))
})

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

/** 超过截断长度的内容以省略号隐藏（手机端无悬浮气泡，点击提示完整内容） */
function truncateText(value) {
  const text = value === null || value === undefined ? '' : String(value)
  return text.length > TEXT_TRUNCATE_LIMIT ? text.slice(0, TEXT_TRUNCATE_LIMIT) + '…' : text
}

function isLongText(value) {
  return value !== null && value !== undefined && String(value).length > TEXT_TRUNCATE_LIMIT
}

/** 字段展示值：开关转是/否，超长内容截断 */
function displayValue(field, value) {
  const text = formatFieldValue(field, value)
  return isLongText(text) ? truncateText(text) : text
}

function statusText(sub) {
  if (!sub.subAllocId) {
    return '未分配'
  }
  if (String(sub.wczt || '') === '1' || String(sub.jyzt || '') === '1') {
    return '已完成'
  }
  return '进行中'
}

function statusTagType(sub) {
  if (!sub.subAllocId) {
    return 'default'
  }
  const text = statusText(sub)
  if (text === '已完成') {
    return 'success'
  }
  return 'warning'
}

function call(code, params) {
  return request({ url: '/api/lc/data-service/' + code, method: 'post', data: params || {} })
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
    const [mainRows, statRows, subRows] = await Promise.all([
      call(MAIN_CODE, params).then(unwrap),
      call(STAT_CODE, params).then(unwrap),
      call(SUB_LIST_CODE, params).then(unwrap)
    ])
    mainInfo.value = mainRows[0] || {}
    stat.value = statRows[0] || {}
    subList.value = subRows
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.ra-m-uo {
  min-height: 100vh;
  background: #f7f8fa;
  padding-bottom: 12px;
  box-sizing: border-box;
}
.ra-m-uo-header {
  background: #fff;
  padding: 14px 16px;
  border-bottom: 1px solid #ebedf0;
}
.ra-m-uo-title {
  font-size: 17px;
  font-weight: 600;
  color: #323233;
  word-break: break-all;
}
.ra-m-uo-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 8px;
  font-size: 12px;
}
.ra-m-uo-meta-label {
  color: #969799;
}
.ra-m-uo-meta-value {
  color: #323233;
}
.ra-m-uo-stats {
  display: flex;
  background: #fff;
  padding: 12px 0;
  border-bottom: 1px solid #ebedf0;
}
.ra-m-uo-stat {
  flex: 1;
  text-align: center;
}
.ra-m-uo-stat-v {
  font-size: 20px;
  font-weight: 700;
  color: #1989fa;
}
.ra-m-uo-stat-v.ra-warn {
  color: #ff976a;
}
.ra-m-uo-stat-v.ra-ok {
  color: #07c160;
}
.ra-m-uo-stat-l {
  font-size: 12px;
  color: #969799;
  margin-top: 4px;
}
.ra-m-uo-progress {
  background: #fff;
  padding: 12px 16px;
  border-bottom: 1px solid #ebedf0;
}
.ra-m-uo-progress-head {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: #646566;
  margin-bottom: 8px;
}
.ra-m-uo-list-title {
  padding: 12px 16px 6px;
  font-size: 14px;
  font-weight: 600;
  color: #323233;
}
.ra-m-uo-list {
  padding: 0 12px;
  min-height: 100px;
}
.ra-m-uo-item {
  background: #fff;
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 8px;
}
.ra-m-uo-item-head {
  display: flex;
  align-items: center;
  gap: 8px;
}
.ra-m-uo-item-idx {
  width: 20px;
  height: 20px;
  line-height: 20px;
  text-align: center;
  border-radius: 50%;
  background: #f2f3f5;
  color: #646566;
  font-size: 12px;
  flex-shrink: 0;
}
.ra-m-uo-item-title {
  flex: 1;
  min-width: 0;
  font-size: 15px;
  color: #323233;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.ra-m-uo-item-info {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 8px;
  font-size: 12px;
  color: #969799;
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
