<template>
  <div class="jsgzmh-portal">
    <el-row :gutter="16" class="portal-row">
      <!-- ============ 左栏 ============ -->
      <el-col :span="8">
        <!-- 九宫格快捷入口 -->
        <el-card class="block-card" shadow="never">
          <div class="quick-grid">
            <div
              v-for="item in quickEntries"
              :key="item.label"
              class="quick-item"
              @click="goList(item.path)"
            >
              <el-icon :size="26" class="quick-icon">
                <component :is="item.icon" />
              </el-icon>
              <span class="quick-label">{{ item.label }}</span>
            </div>
          </div>
        </el-card>

        <!-- 左栏页签：消息提醒 / 通知公告 -->
        <el-card class="block-card" shadow="never">
          <el-tabs v-model="leftTab">
            <el-tab-pane label="消息提醒" name="message">
              <div v-if="messages.length" class="feed-list">
                <div
                  v-for="m in messages"
                  :key="m.id || m.msgId"
                  class="feed-item"
                  @click="openMessage(m)"
                >
                  <div class="feed-title">{{ m.subject || m.title || m.content || '消息' }}</div>
                  <div class="feed-time">{{ formatTime(m.createTime || m.create_time) }}</div>
                </div>
              </div>
              <el-empty v-else description="暂无消息" :image-size="60" />
            </el-tab-pane>

            <el-tab-pane label="通知公告" name="notice">
              <div v-if="notices.length" class="feed-list">
                <div
                  v-for="n in notices"
                  :key="n.id"
                  class="feed-item"
                  @click="goDetail('/dynamic/lc_tzgg/tzggxqy_1626_1', n.id)"
                >
                  <div class="feed-title">{{ n.title }}</div>
                  <div class="feed-meta">
                    <el-tag
                      v-if="n.urgency"
                      size="small"
                      :type="urgencyType(n.urgency)"
                      class="feed-tag"
                    >{{ n.urgency }}</el-tag>
                    <span class="feed-dept">{{ n.source_dept_name || n.source_dept || '' }}</span>
                    <span class="feed-time">{{ formatTime(n.create_time) }}</span>
                  </div>
                </div>
              </div>
              <el-empty v-else description="暂无公告" :image-size="60" />
            </el-tab-pane>
          </el-tabs>
        </el-card>
      </el-col>

      <!-- ============ 右栏 ============ -->
      <el-col :span="16">
        <!-- 指标卡片 -->
        <div class="stat-grid">
          <div
            v-for="s in statCards"
            :key="s.key"
            class="stat-card"
            @click="goList(s.path)"
          >
            <div class="stat-value">{{ s.value }}</div>
            <div class="stat-label">{{ s.label }}</div>
          </div>
        </div>

        <!-- 右栏页签：待阅卷 / 我负责的课程 / 我管理的考场 -->
        <el-card class="block-card" shadow="never">
          <el-tabs v-model="rightTab">
            <!-- 待阅卷 -->
            <el-tab-pane label="待阅卷" name="grading">
              <div v-if="gradingList.length" class="data-list">
                <el-card
                  v-for="g in gradingList"
                  :key="g.id"
                  class="data-card"
                  shadow="hover"
                >
                  <div class="data-card-body" @click="goDetail('/dynamic/lc_djjl/djjlxqy_7524_0', g.id)">
                    <div class="data-card-title">{{ g.student_name || '考生' }}</div>
                    <div class="data-card-row">考场：{{ g.kcgl_title || '-' }}</div>
                    <div class="data-card-row">交卷时间：{{ formatTime(g.jjsj) }}</div>
                    <div class="data-card-row">总分：{{ displayScore(g) }}</div>
                    <div class="data-card-row">阅卷状态：{{ g.yjzt || '-' }}</div>
                  </div>
                  <div class="data-card-footer">
                    <el-button type="primary" size="small" @click="goDetail('/dynamic/lc_djjl/djjlxqy_7524_0', g.id)">
                      阅卷
                    </el-button>
                  </div>
                </el-card>
              </div>
              <el-empty v-else description="暂无待阅卷" :image-size="60" />
            </el-tab-pane>

            <!-- 我负责的课程 -->
            <el-tab-pane label="我负责的课程" name="course">
              <div v-if="courseList.length" class="data-list">
                <el-card
                  v-for="c in courseList"
                  :key="c.id"
                  class="data-card"
                  shadow="hover"
                >
                  <div class="data-card-body" @click="goDetail('/dynamic/lc_kc/kcglxqy_6926_1', c.id)">
                    <div class="data-card-title">{{ c.title }}</div>
                    <div class="data-card-row">课程分类：{{ getLabel('lc_kc_category_id', c.category_id) }}</div>
                    <div class="data-card-row">分配人数：{{ c.assign_count != null ? c.assign_count : 0 }}</div>
                    <div class="data-card-row">课程状态：{{ getLabel('lc_kc_status', c.status) }}</div>
                  </div>
                  <div class="data-card-footer">
                    <el-button type="primary" size="small" @click="goDetail('/dynamic/lc_kc/kcglxqy_6926_1', c.id)">
                      课程详情
                    </el-button>
                  </div>
                </el-card>
              </div>
              <el-empty v-else description="暂无负责的课程" :image-size="60" />
            </el-tab-pane>

            <!-- 我管理的考场 -->
            <el-tab-pane label="我管理的考场" name="exam">
              <div v-if="examList.length" class="data-list">
                <el-card
                  v-for="e in examList"
                  :key="e.id"
                  class="data-card"
                  shadow="hover"
                >
                  <div class="data-card-body" @click="goDetail('/dynamic/lc_kcgl/zxkskcglxqy_2725_1', e.id)">
                    <div class="data-card-title">{{ e.title }}</div>
                    <div class="data-card-row">考试时间：{{ formatTime(e.kssj) }} ~ {{ formatTime(e.jssj) }}</div>
                    <div class="data-card-row">考试类型：{{ e.category_id || '-' }}</div>
                    <div class="data-card-row">监考人员：{{ e.jkry_names || e.jkry || '-' }}</div>
                    <div class="data-card-row">是否启用：{{ e.sfqy === '1' ? '启用' : '禁用' }}</div>
                  </div>
                  <div class="data-card-footer">
                    <el-button type="primary" size="small" @click="goDetail('/dynamic/lc_kcgl/zxkskcglxqy_2725_1', e.id)">
                      考场详情
                    </el-button>
                  </div>
                </el-card>
              </div>
              <el-empty v-else description="暂无管理的考场" :image-size="60" />
            </el-tab-pane>
          </el-tabs>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/utils/request'
import {
  Reading,
  Collection,
  Tickets,
  Document,
  SetUp,
  Monitor,
  EditPen,
  ChatDotRound
} from '@element-plus/icons-vue'

const router = useRouter()

// 当前教师信息
const userId = ref('')
const userName = ref('')

// 页签
const leftTab = ref('message')
const rightTab = ref('grading')

// 九宫格快捷入口（跳转对应数据管理列表页）
const quickEntries = [
  { label: '课程管理', icon: Reading, path: '/dynamic/lc_kc/kcglgl_6926_0' },
  { label: '课程章节', icon: Collection, path: '/dynamic/lc_zj/kczjgl_8212_0' },
  { label: '试题管理', icon: Tickets, path: '/dynamic/lc_stgl/stglgl_6371_0' },
  { label: '试卷管理', icon: Document, path: '/dynamic/lc_sjgl/sjglgl_7888_0' },
  { label: '组卷策略管理', icon: SetUp, path: '/dynamic/lc_zjclgl/zjclglgl_917_0' },
  { label: '在线考试考场管理', icon: Monitor, path: '/dynamic/lc_kcgl/zxkskcglgl_2725_0' },
  { label: '阅卷管理', icon: EditPen, path: '/dynamic/lc_djjl/djjlgl_5154_0' },
  { label: '学习讨论', icon: ChatDotRound, path: '/dynamic/lc_xxtl/xxtlgl_5636_0' }
]

// 数据
const stats = ref({})
const messages = ref([])
const notices = ref([])
const gradingList = ref([])
const courseList = ref([])
const examList = ref([])

// 字典映射 { categoryType: { id: label } }
const dictMap = ref({})

const statCards = computed(() => [
  { key: 'course', label: '我负责课程数', value: stats.value.course_count != null ? stats.value.course_count : 0, path: '/dynamic/lc_kc/kcglgl_6926_0' },
  { key: 'question', label: '我创建试题数', value: stats.value.question_count != null ? stats.value.question_count : 0, path: '/dynamic/lc_stgl/stglgl_6371_0' },
  { key: 'paper', label: '我管理试卷数', value: stats.value.paper_count != null ? stats.value.paper_count : 0, path: '/dynamic/lc_sjgl/sjglgl_7888_0' },
  { key: 'exam', label: '我管理考场数', value: stats.value.exam_count != null ? stats.value.exam_count : 0, path: '/dynamic/lc_kcgl/zxkskcglgl_2725_0' },
  { key: 'grading', label: '待阅卷数', value: stats.value.grading_count != null ? stats.value.grading_count : 0, path: '/dynamic/lc_djjl/djjlgl_5154_0' },
  { key: 'discuss', label: '待回复讨论数', value: stats.value.discuss_count != null ? stats.value.discuss_count : 0, path: '/dynamic/lc_xxtl/xxtlgl_5636_0' }
])

function getLabel(categoryType, id) {
  if (id == null || id === '') return ''
  const map = dictMap.value[categoryType] || {}
  return map[id] || ''
}

function displayScore(g) {
  if (g.zdf != null && g.zdf !== '') return g.zdf
  if (g.dqfz != null && g.dqfz !== '') return g.dqfz
  return '-'
}

function urgencyType(v) {
  if (v === '加急') return 'danger'
  if (v === '紧急') return 'warning'
  return 'info'
}

function formatTime(v) {
  if (!v) return '-'
  const s = String(v)
  return s.length > 16 ? s.slice(0, 16) : s
}

function goList(path) {
  router.push({ path })
}

function goDetail(path, id) {
  router.push({ path, query: id != null ? { id } : {} })
}

function openMessage(m) {
  const bizType = String(m.bizType || m.biz_type || '')
  const bizData = m.bizData || m.biz_data || ''
  let path = ''
  if (/阅卷|答卷|grade|mark/i.test(bizType)) {
    path = '/dynamic/lc_djjl/djjlxqy_7524_0'
  } else if (/监考|考场|exam/i.test(bizType)) {
    path = '/dynamic/lc_kcgl/zxkskcglxqy_2725_1'
  } else if (/讨论|回复|discuss|reply/i.test(bizType)) {
    path = '/dynamic/lc_xxtl/xxtlxqy_5636_1'
  } else if (/课程|审核|course/i.test(bizType)) {
    path = '/dynamic/lc_kc/kcglxqy_6926_1'
  }
  if (path) {
    router.push({ path, query: bizData ? { id: bizData } : {} })
  }
}

async function getCurrentUser() {
  try {
    const res = await request({ url: '/getInfo', method: 'get' })
    const u = (res && res.user) || {}
    userId.value = u.id != null ? u.id : (u.userId != null ? u.userId : '')
    userName.value = u.nickName || u.userName || ''
  } catch (e) {
    // 获取用户失败时保持空值，数据服务按空参数返回空结果
  }
}

async function loadDict(categoryType) {
  try {
    const res = await request({
      url: '/system/categoryTree/tree',
      method: 'get',
      params: { categoryType }
    })
    const data = (res && res.data) || []
    const map = {}
    data.forEach((it) => {
      if (it.id != null) map[it.id] = it.label
    })
    dictMap.value = { ...dictMap.value, [categoryType]: map }
  } catch (e) {
    // 字典加载失败时 getLabel 返回空，展示原始值
  }
}

async function loadStats() {
  const res = await request({
    url: '/api/lc/data-service/api_jsgzmh_stats',
    method: 'post',
    data: { userId: userId.value, userName: userName.value }
  })
  const rows = (res && res.data) || []
  stats.value = rows[0] || {}
}

async function loadMessages() {
  const res = await request({
    url: '/system/message/inbox',
    method: 'get',
    params: { pageNum: 1, pageSize: 50 }
  })
  messages.value = (res && (res.rows || res.data)) || []
}

async function loadNotices() {
  const res = await request({
    url: '/api/lc/data-service/api_jsgzmh_notice',
    method: 'post',
    data: {}
  })
  notices.value = (res && res.data) || []
}

async function loadGrading() {
  const res = await request({
    url: '/api/lc/data-service/api_jsgzmh_grading',
    method: 'post',
    data: { userId: userId.value }
  })
  gradingList.value = (res && res.data) || []
}

async function loadCourse() {
  const res = await request({
    url: '/api/lc/data-service/api_jsgzmh_course',
    method: 'post',
    data: { userName: userName.value }
  })
  courseList.value = (res && res.data) || []
}

async function loadExam() {
  const res = await request({
    url: '/api/lc/data-service/api_jsgzmh_exam',
    method: 'post',
    data: { userId: userId.value }
  })
  examList.value = (res && res.data) || []
}

onMounted(async () => {
  await getCurrentUser()
  await Promise.all([
    loadDict('lc_kc_category_id'),
    loadDict('lc_kc_status')
  ])
  loadStats()
  loadMessages()
  loadNotices()
  loadGrading()
  loadCourse()
  loadExam()
})
</script>

<style scoped>
.jsgzmh-portal {
  padding: 16px;
  background: #f5f7fa;
  min-height: 100vh;
  box-sizing: border-box;
}
.portal-row {
  align-items: flex-start;
}
.block-card {
  border-radius: 8px;
  margin-bottom: 16px;
}
.block-card :deep(.el-card__body) {
  padding: 16px;
}

/* 九宫格 */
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
  padding: 16px 4px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;
}
.quick-item:hover {
  background: #ecf5ff;
}
.quick-icon {
  color: #409eff;
  margin-bottom: 6px;
}
.quick-label {
  font-size: 13px;
  color: #333;
  text-align: center;
  line-height: 1.3;
}

/* 左栏 feed 列表 */
.feed-list {
  max-height: 460px;
  overflow-y: auto;
}
.feed-item {
  padding: 10px 8px;
  border-bottom: 1px solid #f0f0f0;
  cursor: pointer;
}
.feed-item:hover {
  background: #fafafa;
}
.feed-item:last-child {
  border-bottom: none;
}
.feed-title {
  font-size: 14px;
  color: #333;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.feed-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #999;
}
.feed-tag {
  flex-shrink: 0;
}
.feed-dept {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.feed-time {
  flex-shrink: 0;
}

/* 指标卡 */
.stat-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-bottom: 16px;
}
.stat-card {
  background: #fff;
  border-radius: 8px;
  padding: 18px 12px;
  text-align: center;
  cursor: pointer;
  transition: box-shadow 0.2s;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}
.stat-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
}
.stat-value {
  font-size: 28px;
  font-weight: 600;
  color: #409eff;
  line-height: 1.2;
}
.stat-label {
  margin-top: 6px;
  font-size: 13px;
  color: #666;
}

/* 右栏卡片列表 */
.data-list {
  max-height: 560px;
  overflow-y: auto;
}
.data-card {
  border-radius: 8px;
  margin-bottom: 12px;
}
.data-card-body {
  cursor: pointer;
}
.data-card-title {
  font-size: 15px;
  font-weight: 600;
  color: #333;
  margin-bottom: 8px;
}
.data-card-row {
  font-size: 13px;
  color: #666;
  line-height: 1.8;
}
.data-card-footer {
  margin-top: 8px;
  text-align: right;
}
</style>
