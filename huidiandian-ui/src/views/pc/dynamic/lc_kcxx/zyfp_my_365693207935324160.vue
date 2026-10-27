<template>
  <div class="ra-my">
    <div class="ra-my-header">
      <span class="ra-my-title">我的课程信息</span>
      <span class="ra-my-sub">共 {{ list.length }} 条已分配资源</span>
    </div>

    <div v-loading="loading" class="ra-my-body">
      <el-empty v-if="!loading && list.length === 0" description="暂无已分配的资源" />
      <div v-for="item in list" :key="item.allocId" class="ra-card">
        <div class="ra-card-img">
          <img v-if="imageField && item[imageField]" :src="resolveImage(item[imageField])" alt="" />
          <div v-else class="ra-card-img-placeholder">
            <el-icon :size="34"><Files /></el-icon>
          </div>
        </div>
        <div class="ra-card-main">
          <div class="ra-card-title">{{ item[titleField] || item.title || '—' }}</div>
          <div class="ra-card-info">
            <span v-for="f in infoFields" :key="f.name" class="ra-card-info-item">
              {{ f.label }}：
              <el-tooltip v-if="isLongText(formatFieldValue(f, item[f.name]))"
                :content="String(formatFieldValue(f, item[f.name]))" placement="top" effect="dark">
                <span class="ra-ellipsis">{{ truncateText(formatFieldValue(f, item[f.name])) }}</span>
              </el-tooltip>
              <span v-else>{{ formatFieldValue(f, item[f.name]) }}</span>
            </span>
          </div>
          <div v-if="businessFields.length" class="ra-card-biz">
            <span v-for="f in businessFields" :key="f.name" class="ra-card-biz-item">
              {{ f.label }}：{{ formatValue(item[f.name]) }}
            </span>
          </div>
          <div class="ra-card-time">分配时间：{{ formatValue(item.allocTime) }}</div>
        </div>
        <div class="ra-card-actions">
          <el-button type="primary" plain size="small" @click="goDetail(item)">查看详情</el-button>
          <el-button type="success" size="small" @click="goUsage(item)">开始学习</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Files } from '@element-plus/icons-vue'
import request from '@/utils/request'

const MY_LIST_CODE = 'api_ra_365693207935324160_my_list'

const infoFields = [{"name":"title","label":"课程编号","componentType":"input"},{"name":"category_id","label":"课程类型","componentType":"cascader"},{"name":"kczt","label":"课程状态","componentType":"select"},{"name":"kcmc","label":"课程名称","componentType":"input"},{"name":"kczl","label":"课程总时长","componentType":"input-number"},{"name":"sfmf","label":"是否免费","componentType":"switch"},{"name":"xf","label":"学分","componentType":"input-number"},{"name":"jf","label":"积分","componentType":"input-number"}]
const imageField = ''
const detailPageRoute = '/dynamic/lc_kcxx/kcxxsygk_9651_0'
const usagePageRoute = '/dynamic/lc_kcxx/kcxxsygzt_9651_1'

/** 分配表业务字段（排除主模块字段与分配基础字段） */
const businessFields = [{"name":"xxsc","label":"学习时长"},{"name":"xxjd","label":"学习进度"},{"name":"wczt","label":"完成状态"},{"name":"jyzt","label":"结业状态"},{"name":"ksxxsj","label":"开始学习时间"},{"name":"zhxxsj","label":"最后学习时间"},{"name":"sqkssj","label":"授权开始时间"},{"name":"sqjssj","label":"授权结束时间"},{"name":"use_duration","label":"使用时长(秒)"},{"name":"use_start_time","label":"开始使用时间"},{"name":"use_last_time","label":"最后使用时间"}]

const route = useRoute()
const router = useRouter()

const list = ref([])
const loading = ref(false)
const titleField = infoFields.length > 0 ? infoFields[0].name : 'title'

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

function resolveImage(value) {
  if (!value) {
    return ''
  }
  const text = String(value)
  if (text.indexOf('http') === 0) {
    return text
  }
  const first = text.split(',')[0]
  return first.indexOf('/') === 0 ? first : '/profile/' + first
}

async function loadList() {
  loading.value = true
  try {
    const info = await request({ url: '/getInfo', method: 'get' })
    const userId = info && info.user ? (info.user.id ?? info.user.userId) : null
    if (!userId) {
      ElMessage.warning('未获取到当前登录用户信息')
      return
    }
    const res = await request({ url: '/api/lc/data-service/' + MY_LIST_CODE, method: 'post', data: { userId } })
    list.value = unwrap(res)
  } finally {
    loading.value = false
  }
}

function goPage(path, item) {
  if (!path) {
    ElMessage.warning('尚未配置对应页面，请先在资源分配工作台配置中选择')
    return
  }
  const appId = sessionStorage.getItem('App-Id')
  const target = appId ? '/app/' + appId + path : path
  router.push({ path: target, query: { id: item.resourceId } })
}

function goDetail(item) {
  goPage(detailPageRoute, item)
}

function goUsage(item) {
  goPage(usagePageRoute, item)
}

onMounted(() => {
  loadList()
})
</script>

<style scoped>
.ra-my {
  padding: 16px;
  min-height: calc(100vh - 120px);
  background: #f0f2f5;
  box-sizing: border-box;
}
/* 简易内容字段：超过 12 字截断，悬停气泡展示完整内容 */
.ra-ellipsis {
  cursor: pointer;
}
.ra-my-header {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 14px;
  padding: 14px 20px;
  background: #fff;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  border-left: 4px solid #409eff;
}
.ra-my-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}
.ra-my-sub {
  font-size: 13px;
  color: #909399;
}
.ra-my-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.ra-card {
  display: flex;
  gap: 16px;
  background: #fff;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  padding: 16px;
  transition: box-shadow 0.2s;
}
.ra-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
}
.ra-card-img {
  width: 150px;
  height: 106px;
  flex-shrink: 0;
  border-radius: 4px;
  overflow: hidden;
  background: #f5f7fa;
  display: flex;
  align-items: center;
  justify-content: center;
}
.ra-card-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.ra-card-img-placeholder {
  color: #c0c4cc;
}
.ra-card-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.ra-card-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.ra-card-info,
.ra-card-biz {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  font-size: 13px;
  color: #606266;
}
.ra-card-biz {
  color: #e6a23c;
}
.ra-card-time {
  font-size: 12px;
  color: #909399;
}
.ra-card-actions {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 10px;
  flex-shrink: 0;
}
</style>