<template>
  <div class="admin-portal">
    <el-row :gutter="16">
      <el-col :span="8" class="left-col">
        <div class="quick-entry">
          <el-row :gutter="12">
            <el-col :span="8" v-for="btn in quickBtns" :key="btn.key">
              <div class="quick-btn" @click="openList(btn)">
                <i :class="btn.icon"></i>
                <span>{{ btn.label }}</span>
              </div>
            </el-col>
          </el-row>
        </div>
        <el-card class="left-tabs-card" shadow="never">
          <el-tabs v-model="leftTab" stretch>
            <el-tab-pane label="消息提醒" name="msg">
              <div class="msg-list scroll-thin" v-loading="msgLoading">
                <el-empty v-if="!messages.length && !msgLoading" description="暂无消息" :image-size="60" />
                <div v-for="msg in messages" :key="msg.id" class="msg-item" @click="openMessage(msg)">
                  <div class="msg-subject">{{ msg.subject }}</div>
                  <div class="msg-meta">
                    <el-tag size="small">{{ msg.messageType }}</el-tag>
                    <el-tag size="small" :type="priorityTagType(msg.priority)">{{ msg.priority }}</el-tag>
                    <span class="meta-time">{{ formatTime(msg.createTime) }}</span>
                  </div>
                </div>
              </div>
            </el-tab-pane>
            <el-tab-pane label="通知公告" name="notice">
              <div class="notice-list scroll-thin" v-loading="noticeLoading">
                <el-empty v-if="!notices.length && !noticeLoading" description="暂无公告" :image-size="60" />
                <div v-for="notice in notices" :key="notice.id" class="notice-item" @click="openNotice(notice)">
                  <div class="notice-title">{{ notice.title }}</div>
                  <div class="notice-meta">
                    <el-tag size="small" :type="urgencyTagType(notice.urgencyName)">{{ notice.urgencyName || notice.urgency || '--' }}</el-tag>
                    <span>{{ notice.source_deptName || '--' }}</span>
                    <span class="meta-time">{{ formatDate(notice.create_time) }}</span>
                  </div>
                </div>
              </div>
            </el-tab-pane>
          </el-tabs>
        </el-card>
      </el-col>
      <el-col :span="16" class="right-col">
        <div class="indicator-grid">
          <div
            v-for="card in indicatorCards"
            :key="card.key"
            class="indicator-card"
            :style="{ background: card.bg }"
            @click="openListFromCard(card)"
          >
            <div class="indicator-info">
              <div class="indicator-value">{{ card.value }}</div>
              <div class="indicator-label">{{ card.label }}</div>
            </div>
            <i :class="card.icon" class="indicator-icon"></i>
          </div>
        </div>
        <el-card class="resource-card" shadow="never" v-loading="resLoading">
          <div class="resource-body">
            <el-tabs v-model="resourceTab" @tab-change="handleResourceTabChange">
              <el-tab-pane label="课程资源" name="course">
                <div class="resource-list scroll-thin">
                  <el-empty v-if="!pagedCourse.length && !resLoading" description="暂无课程" :image-size="60" />
                  <div v-for="item in pagedCourse" :key="item.id" class="resource-item">
                    <div class="resource-item-header">
                      <span class="resource-name" @click="openDetail('course', item)">{{ item.title }}</span>
                      <el-button type="primary" size="small" @click="openDetail('course', item)">课程详情</el-button>
                    </div>
                    <div class="resource-item-body">
                      <span>分类：{{ item.category_idName || '--' }}</span>
                      <span>时长：{{ item.duration || '--' }}</span>
                      <span>负责人：{{ item.principal || '--' }}</span>
                      <span>状态：{{ item.statusName || '--' }}</span>
                      <span>审核：{{ item.audit_stateName || '--' }}</span>
                    </div>
                  </div>
                </div>
                <div class="pagination-wrap">
                  <el-pagination
                    background
                    layout="prev, pager, next"
                    :total="courseResources.length"
                    :page-size="coursePageSize"
                    v-model:current-page="coursePage"
                  />
                </div>
              </el-tab-pane>
              <el-tab-pane label="培训班资源" name="train">
                <div class="resource-list scroll-thin">
                  <el-empty v-if="!pagedTrain.length && !resLoading" description="暂无培训班" :image-size="60" />
                  <div v-for="item in pagedTrain" :key="item.id" class="resource-item">
                    <div class="resource-item-header">
                      <span class="resource-name" @click="openDetail('train', item)">{{ item.title }}</span>
                      <el-button type="primary" size="small" @click="openDetail('train', item)">培训班详情</el-button>
                    </div>
                    <div class="resource-item-body">
                      <span>分类：{{ item.category_idName || '--' }}</span>
                      <span>开始：{{ formatDate(item.pxb_start_date) }}</span>
                      <span>结束：{{ formatDate(item.pxb_end_date) }}</span>
                      <span>方式：{{ item.pxb_modeName || '--' }}</span>
                      <span>状态：{{ item.pxb_audit_stateName || '--' }}</span>
                    </div>
                  </div>
                </div>
                <div class="pagination-wrap">
                  <el-pagination
                    background
                    layout="prev, pager, next"
                    :total="trainResources.length"
                    :page-size="trainPageSize"
                    v-model:current-page="trainPage"
                  />
                </div>
              </el-tab-pane>
              <el-tab-pane label="考场资源" name="exam">
                <div class="resource-list scroll-thin">
                  <el-empty v-if="!pagedExam.length && !resLoading" description="暂无考场" :image-size="60" />
                  <div v-for="item in pagedExam" :key="item.id" class="resource-item">
                    <div class="resource-item-header">
                      <span class="resource-name" @click="openDetail('exam', item)">{{ item.title }}</span>
                      <el-button type="primary" size="small" @click="openDetail('exam', item)">考场详情</el-button>
                    </div>
                    <div class="resource-item-body">
                      <span>考试类型：{{ item.category_idName || '--' }}</span>
                      <span>开始：{{ formatTime(item.kssj) }}</span>
                      <span>结束：{{ formatTime(item.jssj) }}</span>
                      <span>监考：{{ item.jkryName || item.jkry || '--' }}</span>
                      <span>启用：{{ enabledText(item.sfqy) }}</span>
                    </div>
                  </div>
                </div>
                <div class="pagination-wrap">
                  <el-pagination
                    background
                    layout="prev, pager, next"
                    :total="examResources.length"
                    :page-size="examPageSize"
                    v-model:current-page="examPage"
                  />
                </div>
              </el-tab-pane>
            </el-tabs>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/utils/request'
import useUserStore from '@/store/modules/user'

const router = useRouter()
const userStore = useUserStore()

const leftTab = ref('msg')
const resourceTab = ref('course')
const msgLoading = ref(false)
const noticeLoading = ref(false)
const resLoading = ref(false)

const messages = ref([])
const notices = ref([])
const courseResources = ref([])
const trainResources = ref([])
const examResources = ref([])

const coursePage = ref(1)
const trainPage = ref(1)
const examPage = ref(1)
const coursePageSize = 10
const trainPageSize = 10
const examPageSize = 10

const quickBtns = [
  { key: 'user', label: '用户信息', icon: 'fa fa-user', table: 'sys_user' },
  { key: 'course', label: '课程管理', icon: 'fa fa-book', table: 'lc_kc' },
  { key: 'train', label: '培训班管理', icon: 'fa fa-users', table: 'lc_pxb' },
  { key: 'exam', label: '在线考试考场管理', icon: 'fa fa-calendar', table: 'lc_kcgl' },
  { key: 'courseAssign', label: '课程分配', icon: 'fa fa-share-alt', table: 'lc_kcfp' },
  { key: 'trainAssign', label: '培训班分配', icon: 'fa fa-address-book', table: 'lc_pxbfp' }
]

const indicatorCards = ref([
  { key: 'course', label: '课程资源总数', value: 0, icon: 'fa fa-book', bg: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)', table: 'lc_kc' },
  { key: 'train', label: '培训班资源总数', value: 0, icon: 'fa fa-users', bg: 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)', table: 'lc_pxb' },
  { key: 'exam', label: '考场资源总数', value: 0, icon: 'fa fa-calendar', bg: 'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)', table: 'lc_kcgl' },
  { key: 'courseAssign', label: '课程分配总数', value: 0, icon: 'fa fa-share-alt', bg: 'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)', table: 'lc_kcfp' }
])

// 详情页路由（经 sys_lc_page_source 确认的真实 route_path）
const DETAIL_ROUTES = {
  lc_kc: '/dynamic/lc_kc/kcglxqy_6926_1',
  lc_pxb: '/dynamic/lc_pxb/pxbxqy_4134_1',
  lc_kcgl: '/dynamic/lc_kcgl/zxkskcglxqy_2725_1',
  lc_kcfp: '/dynamic/lc_kcfp/kcfpxqy_6403_1',
  lc_pxbfp: '/dynamic/lc_pxbfp/pxbfpxqy_3786_1',
  lc_tzgg: '/dynamic/lc_tzgg/tzggxqy_1626_1',
  lc_zxkskcsq: '/dynamic/lc_zxkskcsq/kcsqxqy_7233_1',
  lc_nrfb: '/dynamic/lc_nrfb/nrfbxqy_2585_1'
}

// 列表页路由（sys_menu 确认：/dynamic/{表}/list 通用数据管理列表页；
// sys_user 走系统用户管理页 /system/user；lc_pxbfp 走培训班分配管理页）
const LIST_ROUTES = {
  sys_user: '/system/user',
  lc_kc: '/dynamic/lc_kc/list',
  lc_pxb: '/dynamic/lc_pxb/list',
  lc_kcgl: '/dynamic/lc_kcgl/list',
  lc_kcfp: '/dynamic/lc_kcfp/list',
  lc_pxbfp: '/dynamic/lc_pxbfp/pxbfpgl_3786_0'
}

const pagedCourse = computed(() => {
  const start = (coursePage.value - 1) * coursePageSize
  return courseResources.value.slice(start, start + coursePageSize)
})

const pagedTrain = computed(() => {
  const start = (trainPage.value - 1) * trainPageSize
  return trainResources.value.slice(start, start + trainPageSize)
})

const pagedExam = computed(() => {
  const start = (examPage.value - 1) * examPageSize
  return examResources.value.slice(start, start + examPageSize)
})

const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id')
  if (appId && !path.startsWith('/app/')) return `/app/${appId}${path}`
  return path
}

const openList = (btn) => {
  const routePath = LIST_ROUTES[btn.table]
  if (!routePath) return
  router.push(getRoutePath(routePath + '?noLayout=1'))
}

const openListFromCard = (card) => {
  const routePath = LIST_ROUTES[card.table]
  if (!routePath) return
  router.push(getRoutePath(routePath + '?noLayout=1'))
}

const openDetail = (type, row) => {
  const tableMap = { course: 'lc_kc', train: 'lc_pxb', exam: 'lc_kcgl' }
  const tableName = tableMap[type]
  const routePath = DETAIL_ROUTES[tableName]
  if (!routePath) return
  router.push(getRoutePath(routePath + `?id=${row.id}&mode=view`))
}

const openNotice = (notice) => {
  router.push(getRoutePath(DETAIL_ROUTES.lc_tzgg + `?id=${notice.id}&mode=view`))
}

const openMessage = (msg) => {
  const bizType = (msg.bizType || '').toString()
  const subject = (msg.subject || '').toString()
  const bizData = msg.bizData || {}
  const id = (bizData && (bizData.id || bizData.bizId)) || msg.bizId || ''

  const text = (subject + ' ' + bizType).toLowerCase()
  let tableName = 'lc_kc'
  if (/培训|pxb|train/i.test(text)) tableName = 'lc_pxb'
  else if (/考场申请|考场|考试申请|zxkskcsq/i.test(text)) tableName = 'lc_zxkskcsq'
  else if (/内容|发布|nrfb|publish/i.test(text)) tableName = 'lc_nrfb'

  const routePath = DETAIL_ROUTES[tableName] || DETAIL_ROUTES.lc_kc
  const q = id ? `?id=${id}&mode=view` : '?mode=view'
  router.push(getRoutePath(routePath + q))
}

const priorityTagType = (priority) => {
  const p = (priority || '').toString()
  if (/紧急|高|urgent|high/i.test(p)) return 'danger'
  if (/中|普通|normal|medium/i.test(p)) return 'warning'
  return 'info'
}

const urgencyTagType = (urgency) => {
  const u = (urgency || '').toString()
  if (/加急|紧急|urgent|emergent/i.test(u)) return 'danger'
  return 'info'
}

const enabledText = (val) => (val === '1' || val === 1 ? '是' : '否')

const formatTime = (val) => {
  if (!val) return '--'
  const s = val.toString().replace('T', ' ')
  return s.length >= 16 ? s.slice(0, 16) : s
}

const formatDate = (val) => {
  if (!val) return '--'
  const s = val.toString().replace('T', ' ')
  return s.length >= 10 ? s.slice(0, 10) : s
}

const normalizeMessage = (m) => {
  let bizData = m.bizData || m.biz_data
  if (typeof bizData === 'string' && bizData) {
    try {
      bizData = JSON.parse(bizData)
    } catch (e) {
      bizData = {}
    }
  }
  return {
    id: m.id || m.messageId,
    subject: m.subject,
    messageType: m.messageType || m.message_type,
    priority: m.priority,
    createTime: m.createTime || m.create_time || m.sendTime || m.send_time,
    bizType: m.bizType || m.biz_type,
    bizData: bizData || {}
  }
}

const loadStats = async () => {
  try {
    const res = await request({ url: '/api/lc/data-service/api_ptglygzmh_stats', method: 'post', data: {} })
    const row = (res.data && res.data[0]) || {}
    indicatorCards.value[0].value = row.course_count || 0
    indicatorCards.value[1].value = row.train_count || 0
    indicatorCards.value[2].value = row.exam_count || 0
    indicatorCards.value[3].value = row.assign_count || 0
  } catch (e) {
    // 指标卡加载失败不阻断其余区块
  }
}

const loadMessages = async () => {
  msgLoading.value = true
  try {
    const res = await request({
      url: '/api/lc/data-service/api_ptglygzmh_message',
      method: 'post',
      data: { user_id: userStore.id || '' }
    })
    const rows = res.data || []
    messages.value = (Array.isArray(rows) ? rows : []).map(normalizeMessage)
  } catch (e) {
    messages.value = []
  } finally {
    msgLoading.value = false
  }
}

const loadNotices = async () => {
  noticeLoading.value = true
  try {
    const res = await request({ url: '/api/lc/data-service/api_ptglygzmh_notice', method: 'post', data: {} })
    const rows = res.data || []
    notices.value = Array.isArray(rows) ? rows : []
  } catch (e) {
    notices.value = []
  } finally {
    noticeLoading.value = false
  }
}

const loadResources = async () => {
  resLoading.value = true
  try {
    const [courseRes, trainRes, examRes] = await Promise.all([
      request({ url: '/api/lc/data-service/api_ptglygzmh_course', method: 'post', data: {} }),
      request({ url: '/api/lc/data-service/api_ptglygzmh_train', method: 'post', data: {} }),
      request({ url: '/api/lc/data-service/api_ptglygzmh_exam', method: 'post', data: {} })
    ])
    courseResources.value = Array.isArray(courseRes.data) ? courseRes.data : []
    trainResources.value = Array.isArray(trainRes.data) ? trainRes.data : []
    examResources.value = Array.isArray(examRes.data) ? examRes.data : []
  } catch (e) {
    courseResources.value = []
    trainResources.value = []
    examResources.value = []
  } finally {
    resLoading.value = false
  }
}

const handleResourceTabChange = () => {
  if (resourceTab.value === 'course') coursePage.value = 1
  if (resourceTab.value === 'train') trainPage.value = 1
  if (resourceTab.value === 'exam') examPage.value = 1
}

const setMeta = () => {
  document.title = '平台管理员工作门户'
  let keywords = document.querySelector('meta[name="keywords"]')
  if (!keywords) {
    keywords = document.createElement('meta')
    keywords.name = 'keywords'
    document.head.appendChild(keywords)
  }
  keywords.content = '平台管理员,工作门户,课程,培训班,考场,通知公告'
  let description = document.querySelector('meta[name="description"]')
  if (!description) {
    description = document.createElement('meta')
    description.name = 'description'
    document.head.appendChild(description)
  }
  description.content = '平台管理员工作门户：快捷入口、消息提醒、通知公告、资源指标与课程/培训班/考场资源一览。'
}

onMounted(() => {
  setMeta()
  loadStats()
  loadMessages()
  loadNotices()
  loadResources()
})
</script>

<style scoped>
.admin-portal {
  padding: 16px;
  background-color: #f0f2f5;
  min-height: 100vh;
  box-sizing: border-box;
}

.left-col,
.right-col {
  padding: 0 8px;
}

.quick-entry {
  margin-bottom: 16px;
}

.quick-btn {
  background: #ffffff;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  padding: 14px 0;
  text-align: center;
  cursor: pointer;
  transition: all 0.2s;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 70px;
}

.quick-btn i {
  font-size: 22px;
  color: #409eff;
  margin-bottom: 6px;
}

.quick-btn span {
  font-size: 12px;
  color: #606266;
  line-height: 1.2;
  word-break: break-all;
}

.quick-btn:hover {
  background: #ecf5ff;
  border-color: #c6e2ff;
}

.left-tabs-card {
  background: #ffffff;
}

.scroll-thin {
  scrollbar-width: thin;
  overflow-y: auto;
}

.msg-list,
.notice-list {
  max-height: 420px;
}

.msg-item,
.notice-item {
  padding: 12px 12px;
  border-bottom: 1px dashed #ebeef5;
  cursor: pointer;
  transition: background 0.2s;
}

.msg-item:hover,
.notice-item:hover {
  background: #f5f7fa;
}

.msg-subject,
.notice-title {
  font-size: 13px;
  color: #303133;
  margin-bottom: 6px;
  line-height: 1.4;
}

.msg-meta,
.notice-meta {
  display: flex;
  gap: 8px;
  align-items: center;
  font-size: 12px;
  color: #909399;
}

.meta-time {
  margin-left: auto;
}

.indicator-grid {
  display: flex;
  flex-wrap: nowrap;
  gap: 12px;
  margin-bottom: 16px;
  overflow: hidden;
}

.indicator-card {
  position: relative;
  flex: 1 1 25%;
  min-width: 0;
  height: 76px;
  border-radius: 8px;
  color: #ffffff;
  padding: 12px 16px;
  box-sizing: border-box;
  cursor: pointer;
  overflow: hidden;
  transition: transform 0.2s, box-shadow 0.2s;
}

.indicator-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.indicator-info {
  display: flex;
  flex-direction: column;
  justify-content: center;
  height: 100%;
}

.indicator-value {
  font-size: 24px;
  font-weight: bold;
  line-height: 1.2;
}

.indicator-label {
  font-size: 12px;
  opacity: 0.9;
  margin-top: 2px;
}

.indicator-icon {
  position: absolute;
  right: 12px;
  bottom: 10px;
  font-size: 28px;
  opacity: 0.75;
}

.resource-card {
  background: #ffffff;
}

.resource-card :deep(.el-card__body) {
  padding: 0;
}

.resource-body {
  padding: 0;
}

.resource-list {
  max-height: 360px;
  overflow-y: auto;
  scrollbar-width: thin;
  padding: 0 16px;
}

.resource-item {
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 12px;
  margin-bottom: 10px;
  background: #ffffff;
  transition: box-shadow 0.2s;
}

.resource-item:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.resource-item-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.resource-name {
  font-size: 14px;
  color: #303133;
  font-weight: 500;
  cursor: pointer;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 70%;
}

.resource-name:hover {
  color: #409eff;
}

.resource-item-body {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 12px;
  color: #909399;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  padding: 0 16px 16px;
  margin-top: 8px;
}

@media (max-width: 1200px) {
  .indicator-card {
    flex: 1 1 50%;
  }
}
</style>