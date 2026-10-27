<template>
  <div class="portal-root">
    <!-- ==================== 左栏 ==================== -->
    <div class="portal-left">
      <!-- 区块1：快捷入口（九宫格） -->
      <el-card class="section-card" shadow="never">
        <template #header><span class="card-title">快捷入口</span></template>
        <div class="quick-grid">
          <div
            v-for="entry in quickEntries"
            :key="entry.label"
            class="quick-item"
            @click="goPath(entry.path)"
          >
            <el-icon class="quick-icon"><component :is="entry.icon" /></el-icon>
            <span class="quick-label">{{ entry.label }}</span>
          </div>
        </div>
      </el-card>

      <!-- 区块2/3：消息提醒 / 通知公告 页签 -->
      <el-card class="section-card" shadow="never">
        <el-tabs v-model="leftActiveTab" class="left-tabs">
          <el-tab-pane label="消息提醒" name="message">
            <div class="msg-list">
              <div
                v-for="msg in messageList"
                :key="msg.id"
                class="list-item clickable"
                @click="openMessage(msg)"
              >
                <div class="item-title">{{ msg.subject || msg.title || '--' }}</div>
                <div class="item-meta">
                  <el-tag size="small">{{ msg.message_type || '--' }}</el-tag>
                  <el-tag size="small" type="warning">{{ msg.priority || '--' }}</el-tag>
                  <span class="item-time">{{ formatTime(msg.create_time || msg.send_time) }}</span>
                </div>
              </div>
              <el-empty v-if="!messageList.length" description="暂无消息" :image-size="60" />
            </div>
          </el-tab-pane>

          <el-tab-pane label="通知公告" name="notice">
            <div class="notice-list">
              <div
                v-for="n in noticeList"
                :key="n.id"
                class="list-item clickable"
                @click="openNotice(n)"
              >
                <div class="item-title">{{ n.title || '--' }}</div>
                <div class="item-meta">
                  <el-tag size="small" type="danger">{{ n.urgencyName || n.urgency || '--' }}</el-tag>
                  <span class="item-time">{{ n.source_deptName || n.source_dept || '--' }}</span>
                  <span class="item-time">{{ formatDate(n.create_time) }}</span>
                </div>
              </div>
              <el-empty v-if="!noticeList.length" description="暂无公告" :image-size="60" />
            </div>
          </el-tab-pane>
        </el-tabs>
      </el-card>
    </div>

    <!-- ==================== 右栏 ==================== -->
    <div class="portal-right">
      <!-- 区块4：指标卡片 -->
      <div class="stats-row">
        <div
          v-for="card in statCards"
          :key="card.key"
          class="stat-card clickable"
          @click="goPath(card.path)"
        >
          <div class="stat-value">{{ card.value }}</div>
          <div class="stat-label">{{ card.label }}</div>
        </div>
      </div>

      <!-- 区块5/6/7：课程 / 培训班 / 考场 页签 -->
      <el-card class="section-card resource-card" shadow="never">
        <el-tabs v-model="rightActiveTab" class="right-tabs">
          <!-- 课程资源 -->
          <el-tab-pane label="课程资源" name="course">
            <div class="resource-list">
              <div
                v-for="c in courseList"
                :key="c.id"
                class="resource-item clickable"
                @click="openCourse(c)"
              >
                <div class="resource-head">
                  <span class="item-title">{{ c.title || '--' }}</span>
                  <el-button size="small" type="primary" text @click.stop="openCourse(c)">课程详情</el-button>
                </div>
                <div class="item-meta">
                  <span>分类：{{ c.category_idName || '--' }}</span>
                  <span>时长：{{ c.duration || '--' }}</span>
                  <span>负责人：{{ c.principal || '--' }}</span>
                </div>
                <div class="item-tags">
                  <el-tag size="small">{{ c.statusName || c.status || '--' }}</el-tag>
                  <el-tag size="small" type="info">{{ c.audit_stateName || c.audit_state || '--' }}</el-tag>
                </div>
              </div>
              <el-empty v-if="!courseList.length" description="暂无课程" :image-size="60" />
            </div>
            <el-pagination
              v-if="courseTotal > 10"
              v-model:current-page="coursePage"
              :page-size="10"
              layout="total, prev, pager, next"
              :total="courseTotal"
              @current-change="loadCourse"
            />
          </el-tab-pane>

          <!-- 培训班资源 -->
          <el-tab-pane label="培训班资源" name="train">
            <div class="resource-list">
              <div
                v-for="t in trainList"
                :key="t.id"
                class="resource-item clickable"
                @click="openTrain(t)"
              >
                <div class="resource-head">
                  <span class="item-title">{{ t.title || '--' }}</span>
                  <el-button size="small" type="primary" text @click.stop="openTrain(t)">培训班详情</el-button>
                </div>
                <div class="item-meta">
                  <span>分类：{{ t.category_idName || '--' }}</span>
                  <span>开始：{{ formatDate(t.pxb_start_date) }}</span>
                  <span>结束：{{ formatDate(t.pxb_end_date) }}</span>
                </div>
                <div class="item-tags">
                  <el-tag size="small">{{ t.pxb_modeName || t.pxb_mode || '--' }}</el-tag>
                  <el-tag size="small" type="info">{{ t.pxb_audit_stateName || t.pxb_audit_state || '--' }}</el-tag>
                </div>
              </div>
              <el-empty v-if="!trainList.length" description="暂无培训班" :image-size="60" />
            </div>
            <el-pagination
              v-if="trainTotal > 10"
              v-model:current-page="trainPage"
              :page-size="10"
              layout="total, prev, pager, next"
              :total="trainTotal"
              @current-change="loadTrain"
            />
          </el-tab-pane>

          <!-- 考场资源 -->
          <el-tab-pane label="考场资源" name="exam">
            <div class="resource-list">
              <div
                v-for="e in examList"
                :key="e.id"
                class="resource-item clickable"
                @click="openExam(e)"
              >
                <div class="resource-head">
                  <span class="item-title">{{ e.title || '--' }}</span>
                  <el-button size="small" type="primary" text @click.stop="openExam(e)">考场详情</el-button>
                </div>
                <div class="item-meta">
                  <span>类型：{{ e.category_idName || '--' }}</span>
                  <span>开始：{{ formatTime(e.kssj) }}</span>
                  <span>结束：{{ formatTime(e.jssj) }}</span>
                </div>
                <div class="item-tags">
                  <span class="item-time">监考：{{ e.jkryName || e.jkry || '--' }}</span>
                  <el-tag size="small" :type="e.sfqy === '1' ? 'success' : 'info'">
                    {{ e.sfqy === '1' ? '已启用' : '未启用' }}
                  </el-tag>
                </div>
              </div>
              <el-empty v-if="!examList.length" description="暂无考场" :image-size="60" />
            </div>
            <el-pagination
              v-if="examTotal > 10"
              v-model:current-page="examPage"
              :page-size="10"
              layout="total, prev, pager, next"
              :total="examTotal"
              @current-change="loadExam"
            />
          </el-tab-pane>
        </el-tabs>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Reading, User, Monitor, Share, Connection, Files } from '@element-plus/icons-vue'
import request from '@/utils/request'

const router = useRouter()

const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id')
  if (appId && !path.startsWith('/app/')) return `/app/${appId}${path}`
  return path
}

const goPath = (path) => {
  router.push(getRoutePath(path))
}

// 快捷入口（区块1）
const quickEntries = [
  { label: '课程管理', path: '/dynamic/lc_kc/list', icon: Reading },
  { label: '培训班管理', path: '/dynamic/lc_pxb/list', icon: User },
  { label: '在线考试考场管理', path: '/dynamic/lc_kcgl/list', icon: Monitor },
  { label: '课程分配', path: '/dynamic/lc_kcfp/list', icon: Share },
  { label: '培训班分配', path: '/dynamic/lc_pxbfp/list', icon: Connection },
  { label: '考场分配', path: '/dynamic/lc_kskcfp/list', icon: Files }
]

// 指标卡片（区块4）
const statCards = ref([])

// 左栏页签（消息/通知）
const leftActiveTab = ref('message')
const messageList = ref([])
const noticeList = ref([])

// 右栏页签（课程/培训班/考场）
const rightActiveTab = ref('course')
const courseList = ref([])
const coursePage = ref(1)
const courseTotal = ref(0)
const trainList = ref([])
const trainPage = ref(1)
const trainTotal = ref(0)
const examList = ref([])
const examPage = ref(1)
const examTotal = ref(0)

const formatTime = (val) => {
  if (!val) return '--'
  return String(val).replace('T', ' ').slice(0, 16)
}

const formatDate = (val) => {
  if (!val) return '--'
  return String(val).replace('T', ' ').slice(0, 10)
}

const loadStats = async () => {
  const res = await request({ url: '/api/lc/data-service/api_qyglygzmh_stats', method: 'post', data: {} })
  if (res.code === 200 && Array.isArray(res.data) && res.data.length) {
    const s = res.data[0]
    statCards.value = [
      { key: 'course', label: '课程资源总数', value: s.course_count || 0, path: '/dynamic/lc_kc/list' },
      { key: 'train', label: '培训班资源总数', value: s.train_count || 0, path: '/dynamic/lc_pxb/list' },
      { key: 'exam', label: '考场资源总数', value: s.exam_count || 0, path: '/dynamic/lc_kcgl/list' },
      { key: 'assign', label: '课程分配总数', value: s.assign_count || 0, path: '/dynamic/lc_kcfp/list' }
    ]
  }
}

const loadMessage = async () => {
  const res = await request({ url: '/system/message/inbox', method: 'get', params: { pageNum: 1, pageSize: 10 } })
  if (res.code === 200) {
    messageList.value = res.rows || res.data || []
  }
}

const loadNotice = async () => {
  const res = await request({ url: '/api/lc/data-service/api_qyglygzmh_notice', method: 'post', data: {} })
  if (res.code === 200 && Array.isArray(res.data)) {
    noticeList.value = res.data
  }
}

const loadCourse = async () => {
  const res = await request({
    url: '/api/lc/data-service/api_qyglygzmh_course',
    method: 'post',
    data: { pageNum: coursePage.value, pageSize: 10 }
  })
  if (res.code === 200) {
    const data = res.data || {}
    courseList.value = data.rows || []
    courseTotal.value = data.total || 0
  }
}

const loadTrain = async () => {
  const res = await request({
    url: '/api/lc/data-service/api_qyglygzmh_train',
    method: 'post',
    data: { pageNum: trainPage.value, pageSize: 10 }
  })
  if (res.code === 200) {
    const data = res.data || {}
    trainList.value = data.rows || []
    trainTotal.value = data.total || 0
  }
}

const loadExam = async () => {
  const res = await request({
    url: '/api/lc/data-service/api_qyglygzmh_exam',
    method: 'post',
    data: { pageNum: examPage.value, pageSize: 10 }
  })
  if (res.code === 200) {
    const data = res.data || {}
    examList.value = data.rows || []
    examTotal.value = data.total || 0
  }
}

// 消息跳转：按 biz_type / 主题关键词路由到对应业务页
const openMessage = (row) => {
  const text = `${row.biz_type || ''} ${row.subject || ''} ${row.title || ''}`
  let path = ''
  if (text.includes('课程申请')) path = '/dynamic/lc_kcsq/form'
  else if (text.includes('培训班申请') || text.includes('培训申请')) path = '/dynamic/lc_pxbsq/form'
  else if (text.includes('考场申请') || text.includes('考试申请')) path = '/dynamic/lc_zxkskcsq/form'
  else if (text.includes('学习进度')) path = '/dynamic/lc_kcfp/form'
  if (path) goPath(path)
}

const openNotice = (row) => {
  goPath(`/dynamic/lc_tzgg/form?id=${row.id}&mode=view`)
}

const openCourse = (row) => {
  goPath(`/dynamic/lc_kc/form?id=${row.id}&mode=view`)
}

const openTrain = (row) => {
  goPath(`/dynamic/lc_pxb/form?id=${row.id}&mode=view`)
}

const openExam = (row) => {
  goPath(`/dynamic/lc_kcgl/form?id=${row.id}&mode=view`)
}

// 右栏页签懒加载
watch(rightActiveTab, (val) => {
  if (val === 'train' && !trainList.value.length) loadTrain()
  if (val === 'exam' && !examList.value.length) loadExam()
})

onMounted(() => {
  loadStats()
  loadMessage()
  loadNotice()
  loadCourse()
})
</script>

<style scoped>
.portal-root {
  display: flex;
  gap: 16px;
  padding: 16px;
  min-height: 100%;
  box-sizing: border-box;
}

.portal-left {
  flex: 0 0 30%;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.portal-right {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.section-card {
  border-radius: 6px;
}

.card-title {
  font-weight: 600;
}

/* 九宫格快捷入口 */
.quick-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 14px 4px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s;
}

.quick-item:hover {
  border-color: #409eff;
  color: #409eff;
}

.quick-icon {
  font-size: 24px;
  margin-bottom: 6px;
}

.quick-label {
  font-size: 13px;
}

/* 指标卡片 */
.stats-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.stat-card {
  padding: 20px 16px;
  border-radius: 6px;
  background: linear-gradient(135deg, #409eff, #66b1ff);
  color: #fff;
  text-align: center;
}

.stat-value {
  font-size: 30px;
  font-weight: 700;
}

.stat-label {
  margin-top: 6px;
  font-size: 13px;
  opacity: 0.9;
}

/* 列表 */
.msg-list,
.notice-list,
.resource-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.list-item,
.resource-item {
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 10px 12px;
}

.resource-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.resource-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.item-title {
  font-weight: 600;
  font-size: 14px;
  color: #303133;
}

.item-meta,
.item-tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: #909399;
}

.item-time {
  font-size: 12px;
  color: #909399;
}

.clickable {
  cursor: pointer;
}

.clickable:hover {
  border-color: #409eff;
}

.el-pagination {
  margin-top: 12px;
  justify-content: flex-end;
}
</style>
