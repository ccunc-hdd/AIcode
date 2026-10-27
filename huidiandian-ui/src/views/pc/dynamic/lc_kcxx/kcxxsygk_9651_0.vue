<template>
  <div class="ra-uo">
    <div class="ra-uo-banner">
      <div class="ra-uo-banner-left">
        <div class="ra-uo-title">{{ mainInfo[titleField] || '—' }}</div>
        <div class="ra-uo-meta">
          <span v-for="f in infoFields" :key="f.name" class="ra-uo-meta-item">
            {{ f.label }}：
            <el-tooltip v-if="isLongText(formatFieldValue(f, mainInfo[f.name]))"
              :content="String(formatFieldValue(f, mainInfo[f.name]))" placement="top" effect="dark">
              <span class="ra-ellipsis">{{ truncateText(formatFieldValue(f, mainInfo[f.name])) }}</span>
            </el-tooltip>
            <span v-else>{{ formatFieldValue(f, mainInfo[f.name]) }}</span>
          </span>
        </div>
        <div class="ra-uo-meta ra-uo-biz">
          <span v-for="f in businessFields" :key="f.name" class="ra-uo-meta-item">
            {{ f.label }}：{{ formatValue(mainInfo[f.name]) }}
          </span>
        </div>
      </div>
      <div class="ra-uo-banner-right">
        <div class="ra-uo-stat">
          <div class="ra-uo-stat-value">{{ stat.finishedCount || 0 }}</div>
          <div class="ra-uo-stat-label">已完成课程章节</div>
        </div>
        <div class="ra-uo-stat">
          <div class="ra-uo-stat-value ra-uo-stat-warn">{{ stat.unfinishedCount || 0 }}</div>
          <div class="ra-uo-stat-label">未完成课程章节</div>
        </div>
        <div class="ra-uo-stat">
          <div class="ra-uo-stat-value ra-uo-stat-ok">{{ stat.totalDuration || 0 }}</div>
          <div class="ra-uo-stat-label">累计学习时长</div>
        </div>
      </div>
    </div>

    <div v-loading="loading" class="ra-uo-body">
      <div class="ra-uo-progress">
        <span class="ra-uo-progress-label">总体完成进度</span>
        <el-progress :percentage="progressPercent" :stroke-width="14" style="flex: 1" />
      </div>

      <el-card shadow="never" class="ra-uo-card">
        <template #header>
          <span class="ra-uo-card-title">课程章节完成情况</span>
        </template>
        <el-table :data="subList" border stripe>
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column v-for="f in subInfoFields" :key="f.name" :label="f.label" :prop="f.name"
            min-width="140" show-overflow-tooltip />
          <el-table-column v-for="f in subBizFields" :key="f.name" :label="f.label" :prop="f.name"
            min-width="120" show-overflow-tooltip />
          <el-table-column label="使用状态" width="110" align="center">
            <template #default="scope">
              <el-tag :type="scope.row.subAllocId ? 'success' : 'info'" size="small">
                {{ scope.row.subAllocId ? '已分配' : '未分配' }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!loading && subList.length === 0" description="暂无子项数据" />
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const MAIN_CODE = 'api_ra_365693207935324160_main_alloc_info'
const STAT_CODE = 'api_ra_365693207935324160_usage_stat'
const SUB_LIST_CODE = 'api_ra_365693207935324160_sub_alloc_list'

const infoFields = [{"name":"title","label":"课程编号","componentType":"input"},{"name":"category_id","label":"课程类型","componentType":"cascader"},{"name":"kczt","label":"课程状态","componentType":"select"},{"name":"kcmc","label":"课程名称","componentType":"input"},{"name":"kczl","label":"课程总时长","componentType":"input-number"},{"name":"sfmf","label":"是否免费","componentType":"switch"},{"name":"xf","label":"学分","componentType":"input-number"},{"name":"jf","label":"积分","componentType":"input-number"}]
const businessFields = [{"name":"xxsc","label":"学习时长"},{"name":"xxjd","label":"学习进度"},{"name":"wczt","label":"完成状态"},{"name":"jyzt","label":"结业状态"},{"name":"ksxxsj","label":"开始学习时间"},{"name":"zhxxsj","label":"最后学习时间"},{"name":"sqkssj","label":"授权开始时间"},{"name":"sqjssj","label":"授权结束时间"},{"name":"use_duration","label":"使用时长(秒)"},{"name":"use_start_time","label":"开始使用时间"},{"name":"use_last_time","label":"最后使用时间"}]
const subInfoFields = [{"name":"title","label":"章节名称","componentType":"input"},{"name":"category_id","label":"章节类型","componentType":"cascader"},{"name":"zjzt","label":"章节状态","componentType":"select"},{"name":"zjbh","label":"章节编号","componentType":"input"},{"name":"sfmf","label":"是否免费","componentType":"switch"},{"name":"sfks","label":"是否考试","componentType":"switch"},{"name":"sfxx","label":"是否必修","componentType":"switch"},{"name":"zdsx","label":"章节顺序","componentType":"input-number"}]
const subBizFields = [{"name":"xxsc","label":"学习时长"},{"name":"xxjd","label":"学习进度"},{"name":"wczt","label":"完成状态"},{"name":"jyzt","label":"结业状态"},{"name":"ksxxsj","label":"开始学习时间"},{"name":"zhxxsj","label":"最后学习时间"},{"name":"sqkssj","label":"授权开始时间"},{"name":"sqjssj","label":"授权结束时间"},{"name":"use_duration","label":"使用时长(秒)"},{"name":"use_start_time","label":"开始使用时间"},{"name":"use_last_time","label":"最后使用时间"},{"name":"session_start_time","label":"本次开始时间"},{"name":"session_end_time","label":"本次结束时间"}]

const route = useRoute()
const resourceId = ref(route.query.id || route.query.resourceId || null)
const userId = ref(null)

const mainInfo = ref({})
const stat = ref({})
const subList = ref([])
const loading = ref(false)

const titleField = infoFields.length > 0 ? infoFields[0].name : 'title'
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

/** 内容是否超过截断长度（超出时悬停以气泡展示完整内容） */
function isLongText(value) {
  return value !== null && value !== undefined && String(value).length > TEXT_TRUNCATE_LIMIT
}

/** 截断内容：超过部分以省略号隐藏 */
function truncateText(value) {
  const text = value === null || value === undefined ? '' : String(value)
  return text.length > TEXT_TRUNCATE_LIMIT ? text.slice(0, TEXT_TRUNCATE_LIMIT) + '…' : text
}

function call(code, params) {
  return request({ url: '/api/lc/data-service/' + code, method: 'post', data: params || {} })
}

async function loadAll() {
  loading.value = true
  try {
    const info = await request({ url: '/getInfo', method: 'get' })
    userId.value = info && info.user ? (info.user.id ?? info.user.userId) : null
    if (!userId.value || !resourceId.value) {
      ElMessage.warning('缺少当前用户或资源数据信息')
      return
    }
    const params = { userId: userId.value, resourceId: resourceId.value }
    const [mainRes, statRes, listRes] = await Promise.all([
      call(MAIN_CODE, params),
      call(STAT_CODE, params),
      call(SUB_LIST_CODE, params)
    ])
    mainInfo.value = unwrap(mainRes)[0] || {}
    stat.value = unwrap(statRes)[0] || {}
    subList.value = unwrap(listRes)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadAll()
})
</script>

<style scoped>
.ra-uo {
  padding: 12px;
  background: #f0f2f5;
  min-height: calc(100vh - 120px);
  box-sizing: border-box;
}
/* 简易内容字段：超过 12 字截断，悬停气泡展示完整内容 */
.ra-ellipsis {
  cursor: pointer;
}
.ra-uo-banner {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 24px;
  background: #fff;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  border-left: 4px solid #409eff;
  padding: 18px 24px;
}
.ra-uo-title {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 10px;
}
.ra-uo-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  font-size: 13px;
  color: #606266;
  margin-top: 6px;
}
.ra-uo-biz {
  color: #e6a23c;
}
.ra-uo-banner-right {
  display: flex;
  gap: 30px;
  flex-shrink: 0;
}
.ra-uo-stat {
  text-align: center;
  min-width: 92px;
}
.ra-uo-stat-value {
  font-size: 26px;
  font-weight: 700;
  color: #409eff;
}
.ra-uo-stat-warn {
  color: #e6a23c;
}
.ra-uo-stat-ok {
  color: #67c23a;
}
.ra-uo-stat-label {
  font-size: 13px;
  color: #909399;
  margin-top: 4px;
}
.ra-uo-body {
  margin-top: 12px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.ra-uo-progress {
  display: flex;
  align-items: center;
  gap: 16px;
  background: #fff;
  border-radius: 6px;
  padding: 16px 24px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
}
.ra-uo-progress-label {
  font-size: 14px;
  color: #606266;
  flex-shrink: 0;
}
.ra-uo-card {
  border-radius: 6px;
}
.ra-uo-card-title {
  font-weight: 600;
  color: #303133;
}
</style>