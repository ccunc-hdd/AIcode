<template>
  <div class="enterprise-portal">
    <!-- 左侧边栏 -->
    <aside class="portal-sidebar">
      <div class="sidebar-section">
        <h3 class="section-title">快捷操作</h3>
        <div class="quick-edit-entry" @click="goToPage('qyzl')">
          <el-icon><Edit /></el-icon>
          <span>企业信息快捷编辑</span>
        </div>
      </div>
      <div class="sidebar-section">
        <h3 class="section-title">核心业务快捷创建</h3>
        <div class="quick-buttons">
          <el-button type="primary" icon="Plus" @click="goToPage('course')" class="quick-btn">新建课程</el-button>
          <el-button type="success" icon="Plus" @click="goToPage('training')" class="quick-btn">新建培训班</el-button>
          <el-button type="warning" icon="Plus" @click="goToPage('exam')" class="quick-btn">新建考场</el-button>
          <el-button type="info" icon="Plus" @click="goToPage('certificate')" class="quick-btn">设计证书</el-button>
        </div>
      </div>
    </aside>

    <!-- 右侧主内容区 -->
    <main class="portal-main">
      <!-- 顶部统计卡片 -->
      <section class="stat-cards">
        <el-card shadow="hover" class="stat-card stat-card-primary" @click="goToPage('courseList')">
          <div class="stat-content">
            <div class="stat-icon">
              <el-icon :size="36"><Reading /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-label">本企业课程总数</div>
              <div class="stat-value">
                <span class="count-number">{{ statData.courseCount ?? '--' }}</span>
                <span class="trend-arrow up">↑</span>
              </div>
            </div>
          </div>
        </el-card>
        <el-card shadow="hover" class="stat-card stat-card-success" @click="goToPage('trainingList')">
          <div class="stat-content">
            <div class="stat-icon">
              <el-icon :size="36"><DataBoard /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-label">本企业培训班总数</div>
              <div class="stat-value">
                <span class="count-number">{{ statData.trainingCount ?? '--' }}</span>
                <span class="trend-arrow up">↑</span>
              </div>
            </div>
          </div>
        </el-card>
        <el-card shadow="hover" class="stat-card stat-card-warning" @click="goToPage('studentList')">
          <div class="stat-content">
            <div class="stat-icon">
              <el-icon :size="36"><UserFilled /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-label">本企业学员总数</div>
              <div class="stat-value">
                <span class="count-number">{{ statData.studentCount ?? '--' }}</span>
                <span class="trend-arrow up">↑</span>
              </div>
            </div>
          </div>
        </el-card>
        <el-card shadow="hover" class="stat-card stat-card-danger" @click="goToPage('studentList')">
          <div class="stat-content">
            <div class="stat-icon">
              <el-icon :size="36"><User /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-label">本月新增学员数</div>
              <div class="stat-value">
                <span class="count-number">{{ statData.newStudentThisMonth ?? '--' }}</span>
                <span class="trend-arrow up">↑</span>
              </div>
            </div>
          </div>
        </el-card>
      </section>

      <!-- 中部区域：待办事项 + 通知公告 -->
      <section class="middle-section">
        <el-card shadow="hover" class="middle-card todo-card">
          <template #header>
            <div class="card-header">
              <span class="card-title"><el-icon><Clock /></el-icon> 待办事项</span>
            </div>
          </template>

          <el-tabs v-model="activeTodoTab" class="todo-tabs">
            <!-- 课程申请审核 -->
            <el-tab-pane label="课程申请" name="course">
              <div v-if="todoData.courseApplications?.length" class="todo-list">
                <div v-for="item in todoData.courseApplications" :key="'course-' + item.id" class="todo-item">
                  <div class="todo-info">
                    <div class="todo-title">{{ item.apply_title || item.sqn || '课程申请' }}</div>
                    <div class="todo-meta">
                      <span class="todo-user">提交人: {{ item.user_id }}</span>
                      <span class="todo-time">{{ item.create_time }}</span>
                    </div>
                  </div>
                  <div class="todo-actions">
                    <el-button type="success" size="small" @click="handleApprove('course', item.id, 'approve')">通过</el-button>
                    <el-button type="danger" size="small" @click="handleApprove('course', item.id, 'reject')">驳回</el-button>
                  </div>
                </div>
              </div>
              <el-empty v-else description="暂无待审核课程申请" :image-size="60" />
            </el-tab-pane>

            <!-- 培训班申请审核 -->
            <el-tab-pane label="培训班申请" name="training">
              <div v-if="todoData.trainingApplications?.length" class="todo-list">
                <div v-for="item in todoData.trainingApplications" :key="'training-' + item.id" class="todo-item">
                  <div class="todo-info">
                    <div class="todo-title">{{ item.apply_title || '培训班申请' }}</div>
                    <div class="todo-meta">
                      <span class="todo-user">提交人: {{ item.user_id }}</span>
                      <span class="todo-time">{{ item.create_time }}</span>
                    </div>
                  </div>
                  <div class="todo-actions">
                    <el-button type="success" size="small" @click="handleApprove('training', item.id, 'approve')">通过</el-button>
                    <el-button type="danger" size="small" @click="handleApprove('training', item.id, 'reject')">驳回</el-button>
                  </div>
                </div>
              </div>
              <el-empty v-else description="暂无待审核培训班申请" :image-size="60" />
            </el-tab-pane>

            <!-- 考场申请审核 -->
            <el-tab-pane label="考场申请" name="exam">
              <div v-if="todoData.examApplications?.length" class="todo-list">
                <div v-for="item in todoData.examApplications" :key="'exam-' + item.id" class="todo-item">
                  <div class="todo-info">
                    <div class="todo-title">{{ item.kc_name || '考场申请' }}</div>
                    <div class="todo-meta">
                      <span class="todo-user">申请人: {{ item.apply_user }}</span>
                      <span class="todo-time">{{ item.create_time }}</span>
                    </div>
                  </div>
                  <div class="todo-actions">
                    <el-button type="success" size="small" @click="handleApprove('exam', item.id, 'approve')">通过</el-button>
                    <el-button type="danger" size="small" @click="handleApprove('exam', item.id, 'reject')">驳回</el-button>
                  </div>
                </div>
              </div>
              <el-empty v-else description="暂无待审核考场申请" :image-size="60" />
            </el-tab-pane>
          </el-tabs>
        </el-card>

        <el-card shadow="hover" class="middle-card notice-card">
          <template #header>
            <div class="card-header">
              <span class="card-title"><el-icon><Bell /></el-icon> 通知公告</span>
              <el-badge :value="unreadCount" :hidden="!unreadCount" class="unread-badge">
                <el-button size="small" type="text" @click="goToPage('message')">消息中心</el-button>
              </el-badge>
            </div>
          </template>
          <div v-if="announcements.length" class="notice-list">
            <div v-for="item in announcements" :key="item.id" class="notice-item" @click="showAnnouncementDetail(item)">
              <div class="notice-title">{{ item.title }}</div>
              <div class="notice-meta">
                <span>{{ item.publishTime }}</span>
                <span>{{ item.author }}</span>
              </div>
            </div>
          </div>
          <el-empty v-else description="暂无公告" :image-size="60" />
        </el-card>
      </section>

      <!-- 底部区域：最新培训班 + 趋势图 -->
      <section class="bottom-section">
        <el-card shadow="hover" class="bottom-card">
          <template #header>
            <div class="card-header">
              <span class="card-title"><el-icon><List /></el-icon> 最新培训班</span>
              <el-button size="small" type="primary" text @click="goToPage('trainingList')">查看全部</el-button>
            </div>
          </template>
          <el-table :data="latestTrainingClasses" stripe style="width: 100%" v-loading="tableLoading" size="small">
            <el-table-column prop="training_theme" label="培训主题" min-width="140" show-overflow-tooltip />
            <el-table-column prop="training_period" label="培训起止时间" min-width="160" show-overflow-tooltip />
            <el-table-column prop="training_code" label="培训班编号" min-width="120" />
            <el-table-column label="操作" width="80" align="center">
              <template #default="{ row }">
                <el-button size="small" type="primary" text @click="goToTrainingDetail(row)">详情</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <el-card shadow="hover" class="bottom-card">
          <template #header>
            <div class="card-header">
              <span class="card-title"><el-icon><TrendCharts /></el-icon> 培训完成率趋势（近6个月）</span>
            </div>
          </template>
          <div ref="trendChartRef" class="trend-chart" v-loading="chartLoading"></div>
        </el-card>
      </section>
    </main>

    <!-- 公告详情弹窗 -->
    <el-dialog v-model="announcementDialogVisible" :title="currentAnnouncement?.title" width="600px" destroy-on-close>
      <div class="announcement-detail">
        <div class="announcement-meta">
          <span>发布者: {{ currentAnnouncement?.author }}</span>
          <span>发布时间: {{ currentAnnouncement?.publishTime }}</span>
          <span>来源: {{ currentAnnouncement?.source }}</span>
        </div>
        <div class="announcement-body" v-html="currentAnnouncement?.content"></div>
      </div>
    </el-dialog>

    <!-- 审批意见弹窗 -->
    <el-dialog v-model="approveDialogVisible" title="审核意见" width="450px" destroy-on-close>
      <el-form :model="approveForm" label-width="80px">
        <el-form-item label="审核意见">
          <el-input v-model="approveForm.opinion" type="textarea" :rows="3" placeholder="请输入审核意见（选填）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="approveDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmApprove" :loading="approveSubmitting">确认提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Edit, Reading, DataBoard, UserFilled, User, Clock, Bell, List, TrendCharts } from '@element-plus/icons-vue'
import request from '@/utils/request'
import * as echarts from 'echarts'

const router = useRouter()

// 当前企业ID - 从 store 获取
const enterpriseId = ref(null)

// 统计数据
const statData = reactive({
  courseCount: 0,
  trainingCount: 0,
  studentCount: 0,
  newStudentThisMonth: 0
})

// 待办数据
const todoData = reactive({
  courseApplications: [],
  trainingApplications: [],
  examApplications: []
})
const activeTodoTab = ref('course')

// 通知公告
const announcements = ref([])
const unreadCount = ref(0)
const announcementDialogVisible = ref(false)
const currentAnnouncement = ref(null)

// 最新培训班
const latestTrainingClasses = ref([])
const tableLoading = ref(false)

// 趋势图
const trendChartRef = ref(null)
const chartLoading = ref(false)
let trendChartInstance = null

// 审批
const approveDialogVisible = ref(false)
const approveSubmitting = ref(false)
const approveForm = reactive({ opinion: '' })
const pendingApprove = reactive({ type: '', id: null, action: '' })

// 页面跳转配置
const PAGE_URLS = {
  qyzl: '/app/cfuqr1/dynamic/337954541414780928/qyzlws_1961_0',
  course: '/app/cfuqr1/dynamic/337954541469306880/form',
  training: '/app/cfuqr1/dynamic/337954541486084096/form',
  exam: '/app/cfuqr1/dynamic/337954541502861312/form',
  certificate: '/app/cfuqr1/dynamic/337954541456723968/zssj_9858_0',
  courseList: '/app/cfuqr1/dynamic/337954541469306880/list',
  trainingList: '/app/cfuqr1/dynamic/337954541486084096/list',
  studentList: '/app/cfuqr1/dynamic/337954541439946752/list',
  trainingDetail: (id) => `/app/cfuqr1/dynamic/337954541486084096/pxbxxxqy_5039_1?id=${id}`,
  message: '/app/cfuqr1/dynamic/337954541515444224/nrfb_8384_0'
}

// Groovy API 基础路径
const API_BASE = '/api/lc/component/execute/qyglygzmh_3025_1'

// 页面跳转
function goToPage(key) {
  const url = PAGE_URLS[key]
  if (url) {
    window.open(url, '_blank')
  }
}

function goToTrainingDetail(row) {
  const url = PAGE_URLS.trainingDetail(row.id)
  window.open(url, '_blank')
}

// 获取企业ID
function getEnterpriseId() {
  // 从 Vuex/Pinia store 获取当前用户的 unit_id
  try {
    const store = router?.options?.history?.state?.store
    if (store) {
      return store.getters?.userInfo?.unit_id || store.getters?.unit_id
    }
  } catch (e) {
    // fallback
  }
  // 尝试从 localStorage 获取
  const userInfo = localStorage.getItem('userInfo')
  if (userInfo) {
    try {
      return JSON.parse(userInfo).unit_id
    } catch (e) {
      // ignore
    }
  }
  return null
}

// 获取统计数据
async function fetchStatCards() {
  try {
    const res = await request({
      url: `${API_BASE}/queryStatCards`,
      method: 'post',
      data: { enterpriseId: enterpriseId.value }
    })
    if (res.data) {
      Object.assign(statData, res.data)
    }
  } catch (e) {
    console.error('获取统计数据失败:', e)
  }
}

// 获取待办列表
async function fetchTodoList() {
  try {
    const res = await request({
      url: `${API_BASE}/queryTodoList`,
      method: 'post',
      data: { enterpriseId: enterpriseId.value }
    })
    if (res.data) {
      todoData.courseApplications = res.data.courseApplications || []
      todoData.trainingApplications = res.data.trainingApplications || []
      todoData.examApplications = res.data.examApplications || []
    }
  } catch (e) {
    console.error('获取待办列表失败:', e)
  }
}

// 获取公告
async function fetchAnnouncements() {
  try {
    const res = await request({
      url: `${API_BASE}/queryAnnouncements`,
      method: 'post',
      data: { enterpriseId: enterpriseId.value }
    })
    if (res.data) {
      announcements.value = Array.isArray(res.data) ? res.data : (res.data.rows || [])
    }
  } catch (e) {
    console.error('获取公告失败:', e)
  }
}

// 获取未读消息数
async function fetchUnreadCount() {
  try {
    const res = await request({
      url: `${API_BASE}/queryUnreadMessageCount`,
      method: 'post',
      data: { userId: enterpriseId.value }
    })
    if (res.data) {
      unreadCount.value = res.data.unreadCount || 0
    }
  } catch (e) {
    console.error('获取未读消息数失败:', e)
  }
}

// 获取最新培训班
async function fetchLatestTrainingClasses() {
  tableLoading.value = true
  try {
    const res = await request({
      url: `${API_BASE}/queryLatestTrainingClasses`,
      method: 'post',
      data: { enterpriseId: enterpriseId.value }
    })
    if (res.data) {
      latestTrainingClasses.value = Array.isArray(res.data) ? res.data : (res.data.rows || [])
    }
  } catch (e) {
    console.error('获取最新培训班失败:', e)
  } finally {
    tableLoading.value = false
  }
}

// 获取完成率趋势
async function fetchCompletionTrend() {
  chartLoading.value = true
  try {
    const res = await request({
      url: `${API_BASE}/queryCompletionTrend`,
      method: 'post',
      data: { enterpriseId: enterpriseId.value }
    })
    const data = Array.isArray(res.data) ? res.data : (res.data?.rows || [])
    await nextTick()
    renderTrendChart(data)
  } catch (e) {
    console.error('获取趋势数据失败:', e)
  } finally {
    chartLoading.value = false
  }
}

// 渲染趋势图
function renderTrendChart(data) {
  if (!trendChartRef.value) return

  if (trendChartInstance) {
    trendChartInstance.dispose()
  }

  trendChartInstance = echarts.init(trendChartRef.value)
  const months = data.map(d => d.stat_month)
  const rates = data.map(d => d.avg_rate)

  const option = {
    tooltip: {
      trigger: 'axis',
      formatter: (params) => {
        const p = params[0]
        return `${p.axisValue}<br/>平均完成率: ${p.value}%`
      }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      top: '10%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: months,
      axisLabel: {
        rotate: 30
      }
    },
    yAxis: {
      type: 'value',
      name: '完成率(%)',
      min: 0,
      max: 100,
      axisLabel: {
        formatter: '{value}%'
      }
    },
    series: [{
      name: '平均完成率',
      type: 'line',
      data: rates,
      smooth: true,
      symbol: 'circle',
      symbolSize: 8,
      lineStyle: { width: 3, color: '#409EFF' },
      itemStyle: { color: '#409EFF' },
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(64, 158, 255, 0.3)' },
          { offset: 1, color: 'rgba(64, 158, 255, 0.05)' }
        ])
      },
      markLine: {
        silent: true,
        data: [{ type: 'average', name: '平均值' }],
        lineStyle: { color: '#E6A23C', type: 'dashed' }
      }
    }]
  }

  trendChartInstance.setOption(option)
}

// 显示公告详情
function showAnnouncementDetail(item) {
  currentAnnouncement.value = item
  announcementDialogVisible.value = true
}

// 处理审批
function handleApprove(type, id, action) {
  pendingApprove.type = type
  pendingApprove.id = id
  pendingApprove.action = action
  approveForm.opinion = ''
  approveDialogVisible.value = true
}

// 确认审批
async function confirmApprove() {
  approveSubmitting.value = true
  try {
    const res = await request({
      url: `${API_BASE}/approveItem`,
      method: 'post',
      data: {
        itemType: pendingApprove.type,
        itemId: pendingApprove.id,
        action: pendingApprove.action,
        opinion: approveForm.opinion
      }
    })
    if (res.data?.success) {
      ElMessage.success(pendingApprove.action === 'approve' ? '审批通过' : '已驳回')
      approveDialogVisible.value = false
      fetchTodoList()
    } else {
      ElMessage.error(res.data?.msg || '操作失败')
    }
  } catch (e) {
    ElMessage.error('操作失败，请重试')
  } finally {
    approveSubmitting.value = false
  }
}

// 监听窗口大小变化，重绘图表
function handleResize() {
  trendChartInstance?.resize()
}

onMounted(() => {
  enterpriseId.value = getEnterpriseId()
  fetchStatCards()
  fetchTodoList()
  fetchAnnouncements()
  fetchUnreadCount()
  fetchLatestTrainingClasses()
  fetchCompletionTrend()
  window.addEventListener('resize', handleResize)
})
</script>

<style scoped>
.enterprise-portal {
  display: flex;
  min-height: calc(100vh - 84px);
  background: #f0f2f5;
  padding: 16px;
  gap: 16px;
}

/* ========== 左侧边栏 ========== */
.portal-sidebar {
  width: 240px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.sidebar-section {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 12px 0;
  padding-bottom: 8px;
  border-bottom: 1px solid #ebeef5;
}

.quick-edit-entry {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  border-radius: 6px;
  background: linear-gradient(135deg, #ecf5ff 0%, #d9ecff 100%);
  color: #409EFF;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.3s;
}

.quick-edit-entry:hover {
  background: linear-gradient(135deg, #d9ecff 0%, #b3d8ff 100%);
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.2);
}

.quick-buttons {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.quick-btn {
  width: 100%;
  justify-content: flex-start;
  font-size: 13px;
}

/* ========== 主内容区 ========== */
.portal-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

/* ========== 统计卡片 ========== */
.stat-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.stat-card {
  cursor: pointer;
  transition: all 0.3s;
  border-radius: 8px;
  border: none;
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
}

.stat-card :deep(.el-card__body) {
  padding: 20px;
}

.stat-content {
  display: flex;
  align-items: center;
  gap: 16px;
}

.stat-icon {
  width: 60px;
  height: 60px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  flex-shrink: 0;
}

.stat-card-primary .stat-icon {
  background: linear-gradient(135deg, #409EFF, #337ECC);
}

.stat-card-success .stat-icon {
  background: linear-gradient(135deg, #67C23A, #529B2E);
}

.stat-card-warning .stat-icon {
  background: linear-gradient(135deg, #E6A23C, #CF9236);
}

.stat-card-danger .stat-icon {
  background: linear-gradient(135deg, #F56C6C, #DA4A4A);
}

.stat-info {
  flex: 1;
  min-width: 0;
}

.stat-label {
  font-size: 13px;
  color: #909399;
  margin-bottom: 6px;
}

.stat-value {
  display: flex;
  align-items: baseline;
  gap: 6px;
}

.count-number {
  font-size: 28px;
  font-weight: 700;
  color: #303133;
  line-height: 1;
}

.trend-arrow {
  font-size: 14px;
  font-weight: 600;
}

.trend-arrow.up {
  color: #67C23A;
}

/* ========== 中部区域 ========== */
.middle-section {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.middle-card {
  border-radius: 8px;
  border: none;
}

.middle-card :deep(.el-card__header) {
  padding: 12px 16px;
  border-bottom: 1px solid #ebeef5;
}

.middle-card :deep(.el-card__body) {
  padding: 12px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  display: flex;
  align-items: center;
  gap: 6px;
}

.unread-badge {
  margin-left: auto;
}

/* 待办事项 */
.todo-tabs :deep(.el-tabs__header) {
  margin-bottom: 8px;
}

.todo-list {
  max-height: 320px;
  overflow-y: auto;
}

.todo-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  border-bottom: 1px solid #f5f5f5;
  transition: background 0.2s;
}

.todo-item:hover {
  background: #f5f7fa;
}

.todo-item:last-child {
  border-bottom: none;
}

.todo-info {
  flex: 1;
  min-width: 0;
}

.todo-title {
  font-size: 14px;
  color: #303133;
  font-weight: 500;
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.todo-meta {
  font-size: 12px;
  color: #909399;
  display: flex;
  gap: 12px;
}

.todo-actions {
  display: flex;
  gap: 6px;
  flex-shrink: 0;
  margin-left: 12px;
}

/* 通知公告 */
.notice-list {
  max-height: 320px;
  overflow-y: auto;
}

.notice-item {
  padding: 10px 12px;
  border-bottom: 1px solid #f5f5f5;
  cursor: pointer;
  transition: background 0.2s;
  border-radius: 4px;
}

.notice-item:hover {
  background: #f0f5ff;
}

.notice-item:last-child {
  border-bottom: none;
}

.notice-title {
  font-size: 14px;
  color: #303133;
  font-weight: 500;
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.notice-meta {
  font-size: 12px;
  color: #909399;
  display: flex;
  gap: 12px;
}

/* ========== 底部区域 ========== */
.bottom-section {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.bottom-card {
  border-radius: 8px;
  border: none;
}

.bottom-card :deep(.el-card__header) {
  padding: 12px 16px;
  border-bottom: 1px solid #ebeef5;
}

.bottom-card :deep(.el-card__body) {
  padding: 12px;
}

.trend-chart {
  width: 100%;
  height: 320px;
}

/* 公告详情弹窗 */
.announcement-detail {
  padding: 4px 0;
}

.announcement-meta {
  display: flex;
  gap: 16px;
  font-size: 13px;
  color: #909399;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid #ebeef5;
}

.announcement-body {
  font-size: 14px;
  color: #303133;
  line-height: 1.8;
}

.announcement-body :deep(img) {
  max-width: 100%;
}

/* 响应式 */
@media (max-width: 1400px) {
  .stat-cards {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 1024px) {
  .enterprise-portal {
    flex-direction: column;
  }

  .portal-sidebar {
    width: 100%;
    flex-direction: row;
    flex-wrap: wrap;
  }

  .sidebar-section {
    flex: 1;
    min-width: 200px;
  }

  .middle-section,
  .bottom-section {
    grid-template-columns: 1fr;
  }
}
</style>