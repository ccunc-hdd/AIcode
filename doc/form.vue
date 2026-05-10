<template>
  <div class="pm-overview-mobile">
    <!-- SEO 信息 -->
    <Helmet>
      <title>项目经理项目全景视图 - 惠点点智能开发平台</title>
      <meta name="keywords" content="项目协同,任务看板,资源负荷,风险管理,项目全景" />
      <meta name="description" content="项目经理一站式项目管控中心，支持项目概览、任务看板、资源负荷分析及风险雷达监控。" />
    </Helmet>

    <!-- 左中右三栏整体布局 -->
    <div class="three-column-layout">
      <!-- 左栏：项目导航与筛选区 -->
      <div class="left-nav" :class="{ collapsed: leftCollapsed }">
        <div class="nav-header">
          <span>我的项目</span>
          <van-icon :name="leftCollapsed ? 'arrow-right' : 'arrow-left'" @click="toggleLeftNav" />
        </div>
        <div class="filter-section">
          <van-dropdown-menu>
            <van-dropdown-item v-model="projectStatus" :options="statusOptions" title="状态" />
          </van-dropdown-menu>
        </div>
        <van-scroll-view scroll-y class="project-tree">
          <div v-for="proj in filteredProjects" :key="proj.id" 
               class="project-node" 
               :class="{ active: currentProject?.id === proj.id }"
               @click="selectProject(proj)">
            <van-icon :name="proj.status === '进行中' ? 'play-circle-o' : (proj.status === '已立项' ? 'clock-o' : 'checked')" />
            <span>{{ proj.name }}</span>
            <van-badge :content="proj.taskCount" />
          </div>
        </van-scroll-view>
      </div>

      <!-- 中栏：核心工作区 -->
      <div class="center-workzone">
        <van-tabs v-model:active="activeTab" swipeable animated @click="onTabChange">
          <!-- 项目概览页签 -->
          <van-tab title="项目概览">
            <div class="tab-content">
              <!-- 指标卡片区（不超过5个） -->
              <div class="metrics-grid">
                <div class="metric-card" style="background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);">
                  <div class="metric-info">
                    <div class="metric-value">{{ metrics.projectTotal }}</div>
                    <div class="metric-label">项目总数</div>
                  </div>
                  <van-icon name="folder-o" class="metric-icon" />
                </div>
                <div class="metric-card" style="background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);">
                  <div class="metric-info">
                    <div class="metric-value">{{ metrics.delayedTasks }}</div>
                    <div class="metric-label">延期任务数</div>
                  </div>
                  <van-icon name="warning-o" class="metric-icon" />
                </div>
                <div class="metric-card" style="background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);">
                  <div class="metric-info">
                    <div class="metric-value">{{ metrics.budgetConsumption }}%</div>
                    <div class="metric-label">总预算消耗率</div>
                  </div>
                  <van-icon name="gold-coin-o" class="metric-icon" />
                </div>
                <div class="metric-card" style="background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%);">
                  <div class="metric-info">
                    <div class="metric-value">{{ metrics.healthScore }}</div>
                    <div class="metric-label">整体健康度</div>
                  </div>
                  <van-icon name="smile-o" class="metric-icon" />
                </div>
              </div>
              <!-- 概览图表 -->
              <div class="chart-container">
                <div class="section-title">项目进度分布</div>
                <div ref="projectChartRef" class="chart-box"></div>
              </div>
              <div class="recent-activities">
                <div class="section-title">近期里程碑</div>
                <div v-for="ms in milestones" :key="ms.id" class="activity-item">
                  <van-icon name="flag-o" />
                  <span>{{ ms.name }} - {{ ms.date }}</span>
                </div>
              </div>
            </div>
          </van-tab>

          <!-- 任务看板页签 -->
          <van-tab title="任务看板">
            <div class="tab-content">
              <div class="kanban-filters">
                <van-field v-model="kanbanFilters.project" readonly is-link placeholder="按项目筛选" @click="showProjectPicker=true" />
                <van-field v-model="kanbanFilters.assignee" readonly is-link placeholder="按执行人" @click="showMemberPicker=true" />
                <van-field v-model="kanbanFilters.priority" readonly is-link placeholder="优先级" @click="showPriorityPicker=true" />
              </div>
              <div class="kanban-board">
                <div v-for="status in taskStatuses" :key="status" class="kanban-column">
                  <div class="column-header">{{ status }}</div>
                  <draggable :list="getTasksByStatus(status)" group="tasks" item-key="id" class="task-list" @end="onTaskDragEnd">
                    <template #item="{ element }">
                      <div class="task-card" @click="viewTaskDetail(element)">
                        <div class="task-title">{{ element.name }}</div>
                        <div class="task-meta">
                          <van-tag :type="getPriorityType(element.priority)" size="small">{{ element.priority }}</van-tag>
                          <span>{{ element.assignee }}</span>
                        </div>
                      </div>
                    </template>
                  </draggable>
                </div>
              </div>
            </div>
          </van-tab>

          <!-- 资源负荷页签 -->
          <van-tab title="资源负荷">
            <div class="tab-content resource-load">
              <div class="section-title">成员负荷甘特图</div>
              <div ref="ganttChartRef" class="gantt-container"></div>
              <div class="resource-calendar">
                <div class="section-title">资源日历</div>
                <div v-for="member in resourceMembers" :key="member.id" class="member-load">
                  <div class="member-name">{{ member.name }}</div>
                  <div class="load-bar">
                    <div class="load-fill" :style="{ width: member.loadPercent + '%', background: member.loadPercent > 80 ? '#ee0a24' : '#07c160' }"></div>
                    <span class="load-value">{{ member.loadPercent }}%</span>
                  </div>
                  <div class="project-tags">
                    <van-tag v-for="p in member.projects" :key="p" size="small">{{ p }}</van-tag>
                  </div>
                </div>
              </div>
            </div>
          </van-tab>

          <!-- 风险雷达页签 -->
          <van-tab title="风险雷达">
            <div class="tab-content risk-radar">
              <div class="section-title">高风险趋势</div>
              <div ref="riskTrendChartRef" class="chart-box-small"></div>
              <div class="risk-list">
                <div class="section-title">高优先级风险/问题</div>
                <div v-for="risk in highRisks" :key="risk.id" class="risk-item">
                  <van-icon name="warning" :color="risk.level === '高' ? '#ee0a24' : '#ff976a'" />
                  <div class="risk-content">
                    <div class="risk-title">{{ risk.title }}</div>
                    <div class="risk-desc">{{ risk.desc }}</div>
                  </div>
                  <van-button size="mini" plain @click="viewRiskDetail(risk)">详情</van-button>
                </div>
              </div>
            </div>
          </van-tab>
        </van-tabs>
      </div>

      <!-- 右栏：即时通讯与动态区 -->
      <div class="right-communication" :class="{ collapsed: rightCollapsed }">
        <div class="comm-header">
          <span>团队动态</span>
          <van-icon :name="rightCollapsed ? 'arrow-left' : 'arrow-right'" @click="toggleRightNav" />
        </div>
        <div class="comm-tools">
          <van-button icon="chat-o" size="small" type="primary" block @click="openChat">即时通讯</van-button>
        </div>
        <van-scroll-view scroll-y class="timeline">
          <div v-for="event in dynamicEvents" :key="event.id" class="timeline-item">
            <div class="time">{{ event.time }}</div>
            <div class="event-content">
              <van-icon :name="event.icon" />
              <span v-html="event.content"></span>
            </div>
          </div>
        </van-scroll-view>
      </div>
    </div>

    <!-- 弹出层组件 -->
    <van-popup v-model:show="projectPickerShow" position="bottom">
      <van-picker :columns="projectNames" @confirm="onProjectConfirm" @cancel="projectPickerShow=false" />
    </van-popup>
    <van-popup v-model:show="memberPickerShow" position="bottom">
      <van-picker :columns="memberNames" @confirm="onMemberConfirm" @cancel="memberPickerShow=false" />
    </van-popup>
    <van-popup v-model:show="priorityPickerShow" position="bottom">
      <van-picker :columns="priorityOptions" @confirm="onPriorityConfirm" @cancel="priorityPickerShow=false" />
    </van-popup>

    <!-- 任务详情弹窗模拟 -->
    <van-dialog v-model:show="taskDetailShow" title="任务详情" show-cancel-button>
      <div class="task-detail-content">
        <p><strong>任务名称：</strong>{{ currentTask?.name }}</p>
        <p><strong>执行人：</strong>{{ currentTask?.assignee }}</p>
        <p><strong>优先级：</strong>{{ currentTask?.priority }}</p>
        <p><strong>状态：</strong>{{ currentTask?.status }}</p>
      </div>
    </van-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch, nextTick, computed } from 'vue'
import { showToast, showDialog } from 'vant'
import * as echarts from 'echarts'
import draggable from 'vuedraggable'
import Helmet from '@/components/Helmet'

// ---------- 模拟数据 ----------
// 项目列表
const projects = ref([
  { id: 1, name: '智慧园区平台', status: '进行中', taskCount: 23, healthScore: 85, budgetConsumption: 42 },
  { id: 2, name: '招商引资系统', status: '已立项', taskCount: 12, healthScore: 92, budgetConsumption: 18 },
  { id: 3, name: '数据中台建设', status: '进行中', taskCount: 31, healthScore: 68, budgetConsumption: 75 },
  { id: 4, name: '移动办公APP', status: '已结项', taskCount: 5, healthScore: 100, budgetConsumption: 100 }
])

const projectStatus = ref('全部')
const statusOptions = [
  { text: '全部', value: '全部' },
  { text: '进行中', value: '进行中' },
  { text: '已立项', value: '已立项' },
  { text: '已结项', value: '已结项' }
]

const currentProject = ref(projects.value[0])
const leftCollapsed = ref(false)
const rightCollapsed = ref(false)
const activeTab = ref(0)

// 指标数据
const metrics = reactive({
  projectTotal: 4,
  delayedTasks: 7,
  budgetConsumption: 48,
  healthScore: 86
})

// 里程碑
const milestones = ref([
  { id: 1, name: '需求评审完成', date: '2026-05-15' },
  { id: 2, name: '原型设计交付', date: '2026-05-20' }
])

// 任务看板数据
const taskStatuses = ref(['待处理', '进行中', '已完成', '已延期'])
const allTasks = ref([
  { id: 1, name: '数据库设计', status: '进行中', assignee: '张三', priority: '高', projectId: 1 },
  { id: 2, name: 'API接口开发', status: '待处理', assignee: '李四', priority: '中', projectId: 1 },
  { id: 3, name: 'UI改版', status: '已完成', assignee: '王五', priority: '低', projectId: 2 },
  { id: 4, name: '测试用例编写', status: '已延期', assignee: '赵六', priority: '高', projectId: 3 },
  { id: 5, name: '部署文档', status: '待处理', assignee: '张三', priority: '中', projectId: 1 },
])

const kanbanFilters = reactive({ project: '', assignee: '', priority: '' })
const projectPickerShow = ref(false)
const memberPickerShow = ref(false)
const priorityPickerShow = ref(false)
const projectNames = ref(projects.value.map(p => p.name))
const memberNames = ref(['张三', '李四', '王五', '赵六'])
const priorityOptions = ref(['高', '中', '低'])

const getTasksByStatus = (status) => {
  let tasks = allTasks.value.filter(t => t.status === status)
  if (kanbanFilters.project) tasks = tasks.filter(t => t.projectId === projects.value.find(p => p.name === kanbanFilters.project)?.id)
  if (kanbanFilters.assignee) tasks = tasks.filter(t => t.assignee === kanbanFilters.assignee)
  if (kanbanFilters.priority) tasks = tasks.filter(t => t.priority === kanbanFilters.priority)
  return tasks
}

const getPriorityType = (priority) => {
  if (priority === '高') return 'danger'
  if (priority === '中') return 'warning'
  return 'primary'
}

const onTaskDragEnd = () => {
  showToast('任务状态已更新（模拟）')
}

// 资源负荷数据
const resourceMembers = ref([
  { id: 1, name: '张三', loadPercent: 85, projects: ['智慧园区', '数据中台'] },
  { id: 2, name: '李四', loadPercent: 60, projects: ['招商引资系统'] },
  { id: 3, name: '王五', loadPercent: 95, projects: ['智慧园区', '移动办公'] },
  { id: 4, name: '赵六', loadPercent: 40, projects: ['数据中台'] }
])

// 风险数据
const highRisks = ref([
  { id: 1, title: '数据中台延迟交付', desc: '核心开发人员请假可能导致里程碑延期', level: '高' },
  { id: 2, title: '预算超支风险', desc: '当前预算消耗已达75%，剩余任务较多', level: '高' },
  { id: 3, title: 'API兼容性问题', desc: '第三方接口变更可能影响集成', level: '中' }
])

// 动态流数据
const dynamicEvents = ref([
  { id: 1, time: '10:30', icon: 'task', content: '张三 完成了 <strong>数据库设计</strong> 任务' },
  { id: 2, time: '09:15', icon: 'edit', content: '李四 更新了 <strong>需求文档</strong>' },
  { id: 3, time: '昨天', icon: 'warning', content: '新增高风险: 数据中台延迟交付' }
])

// 图表refs
const projectChartRef = ref(null)
const ganttChartRef = ref(null)
const riskTrendChartRef = ref(null)
let projectChart, ganttChart, riskChart

// 筛选后的项目
const filteredProjects = computed(() => {
  if (projectStatus.value === '全部') return projects.value
  return projects.value.filter(p => p.status === projectStatus.value)
})

const selectProject = (proj) => {
  currentProject.value = proj
  showToast(`切换到项目: ${proj.name}`)
}

// 页签切换时重新渲染图表
const onTabChange = (tabIndex) => {
  nextTick(() => {
    if (tabIndex === 0) initProjectChart()
    if (tabIndex === 2) initGanttChart()
    if (tabIndex === 3) initRiskChart()
  })
}

// 项目概览图表：项目进度分布饼图
const initProjectChart = () => {
  if (!projectChartRef.value) return
  if (projectChart) projectChart.dispose()
  projectChart = echarts.init(projectChartRef.value)
  projectChart.setOption({
    tooltip: { trigger: 'item' },
    series: [{
      type: 'pie',
      radius: '55%',
      data: projects.value.map(p => ({ name: p.name, value: p.budgetConsumption })),
      label: { show: true, formatter: '{b}' }
    }]
  })
  projectChart.resize()
}

// 甘特图模拟（使用echarts模拟简易甘特图）
const initGanttChart = () => {
  if (!ganttChartRef.value) return
  if (ganttChart) ganttChart.dispose()
  ganttChart = echarts.init(ganttChartRef.value)
  const tasks = [
    { name: '张三', start: 0, end: 5, project: '智慧园区' },
    { name: '李四', start: 2, end: 7, project: '招商引资' },
    { name: '王五', start: 1, end: 6, project: '数据中台' },
    { name: '赵六', start: 3, end: 8, project: '移动办公' }
  ]
  const yAxisData = tasks.map(t => t.name)
  const seriesData = tasks.map(t => ({ name: t.name, value: [t.start, t.end], itemStyle: { color: '#3f8cff' } }))
  ganttChart.setOption({
    tooltip: { formatter: (params) => `${params.name}: ${params.value[0]} - ${params.value[1]} 天` },
    xAxis: { type: 'value', name: '天数' },
    yAxis: { type: 'category', data: yAxisData },
    series: [{ type: 'custom', renderItem: (params, api) => {
      const categoryIndex = api.value(0)
      const start = api.coord([api.value(1), categoryIndex])
      const end = api.coord([api.value(2), categoryIndex])
      const width = end[0] - start[0]
      return {
        type: 'rect',
        shape: { x: start[0], y: start[1] - 12, width: width, height: 24 },
        style: { fill: '#3f8cff' }
      }
    }, data: seriesData }]
  })
  ganttChart.resize()
}

// 风险趋势图
const initRiskChart = () => {
  if (!riskTrendChartRef.value) return
  if (riskChart) riskChart.dispose()
  riskChart = echarts.init(riskTrendChartRef.value)
  riskChart.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: ['W1', 'W2', 'W3', 'W4'] },
    yAxis: { type: 'value', name: '风险数量' },
    series: [{ type: 'line', data: [5, 7, 6, 8], smooth: true, lineStyle: { color: '#ee0a24' }, areaStyle: { opacity: 0.2 } }]
  })
  riskChart.resize()
}

// 筛选回调
const onProjectConfirm = ({ selectedOptions }) => {
  kanbanFilters.project = selectedOptions[0].text
  projectPickerShow.value = false
}
const onMemberConfirm = ({ selectedOptions }) => {
  kanbanFilters.assignee = selectedOptions[0].text
  memberPickerShow.value = false
}
const onPriorityConfirm = ({ selectedOptions }) => {
  kanbanFilters.priority = selectedOptions[0].text
  priorityPickerShow.value = false
}

// 任务详情
const taskDetailShow = ref(false)
const currentTask = ref(null)
const viewTaskDetail = (task) => {
  currentTask.value = task
  taskDetailShow.value = true
}
const viewRiskDetail = (risk) => {
  showDialog({ title: '风险详情', message: `风险: ${risk.title}\n描述: ${risk.desc}\n等级: ${risk.level}`, showCancelButton: false })
}
const openChat = () => {
  showToast('权限不足，请联系管理员')
}
const toggleLeftNav = () => { leftCollapsed.value = !leftCollapsed.value }
const toggleRightNav = () => { rightCollapsed.value = !rightCollapsed.value }

onMounted(() => {
  initProjectChart()
  initGanttChart()
  initRiskChart()
})
</script>

<style scoped lang="scss">
.pm-overview-mobile {
  width: 100%;
  height: 100vh;
  background: #f5f7fa;
  overflow: hidden;
}
.three-column-layout {
  display: flex;
  height: 100%;
  width: 100%;
}
// 左栏样式
.left-nav {
  width: 140px;
  background: white;
  border-right: 1px solid #ebedf0;
  display: flex;
  flex-direction: column;
  transition: width 0.3s;
  &.collapsed { width: 50px; overflow: hidden; }
  .nav-header { padding: 12px; display: flex; justify-content: space-between; font-weight: bold; }
  .filter-section { padding: 8px; }
  .project-tree { flex: 1; overflow-y: auto; }
  .project-node {
    display: flex;
    align-items: center;
    padding: 12px;
    gap: 8px;
    cursor: pointer;
    border-bottom: 1px solid #f0f0f0;
    &.active { background: #e6f7ff; color: #1677ff; }
    span { flex: 1; font-size: 13px; }
  }
}
// 中栏核心区
.center-workzone {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: #f5f7fa;
  :deep(.van-tabs__content) { height: calc(100% - 44px); overflow-y: auto; }
  .tab-content { padding: 12px; }
  .metrics-grid {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: 12px;
    margin-bottom: 20px;
    .metric-card {
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      border-radius: 16px;
      padding: 16px;
      display: flex;
      justify-content: space-between;
      align-items: center;
      color: white;
      .metric-value { font-size: 28px; font-weight: bold; }
      .metric-label { font-size: 12px; opacity: 0.9; }
      .metric-icon { font-size: 32px; opacity: 0.8; }
    }
  }
  .chart-container, .gantt-container, .chart-box-small {
    background: white;
    border-radius: 16px;
    padding: 12px;
    margin-bottom: 16px;
    .chart-box { height: 200px; width: 100%; }
  }
  .gantt-container { height: 250px; width: 100%; }
  .chart-box-small { height: 180px; }
  .section-title {
    font-weight: bold;
    margin: 12px 0 8px;
    padding-left: 8px;
    border-left: 4px solid #1677ff;
  }
  // 看板样式
  .kanban-board {
    display: flex;
    overflow-x: auto;
    gap: 12px;
    padding-bottom: 12px;
    .kanban-column {
      min-width: 140px;
      background: #f0f2f6;
      border-radius: 12px;
      padding: 8px;
      .column-header { font-weight: bold; text-align: center; margin-bottom: 8px; }
      .task-list { min-height: 300px; }
      .task-card {
        background: white;
        padding: 8px;
        margin-bottom: 8px;
        border-radius: 8px;
        box-shadow: 0 1px 2px rgba(0,0,0,0.05);
        cursor: pointer;
        .task-title { font-size: 13px; font-weight: 500; }
        .task-meta { display: flex; justify-content: space-between; margin-top: 6px; font-size: 11px; }
      }
    }
  }
  .resource-load {
    .member-load {
      background: white;
      border-radius: 12px;
      padding: 12px;
      margin-bottom: 10px;
      .member-name { font-weight: bold; margin-bottom: 6px; }
      .load-bar {
        background: #e9ecef;
        border-radius: 20px;
        height: 10px;
        position: relative;
        .load-fill { height: 100%; border-radius: 20px; width: 0%; }
        .load-value { position: absolute; right: 0; top: -18px; font-size: 11px; }
      }
      .project-tags { margin-top: 8px; display: flex; gap: 6px; flex-wrap: wrap; }
    }
  }
  .risk-item {
    display: flex;
    align-items: center;
    gap: 12px;
    background: white;
    padding: 12px;
    border-radius: 12px;
    margin-bottom: 8px;
    .risk-content { flex: 1; }
    .risk-title { font-weight: bold; font-size: 14px; }
    .risk-desc { font-size: 12px; color: #666; }
  }
}
// 右栏动态区
.right-communication {
  width: 140px;
  background: white;
  border-left: 1px solid #ebedf0;
  display: flex;
  flex-direction: column;
  transition: width 0.3s;
  &.collapsed { width: 50px; overflow: hidden; }
  .comm-header { padding: 12px; display: flex; justify-content: space-between; font-weight: bold; }
  .comm-tools { padding: 8px; }
  .timeline { flex: 1; overflow-y: auto; padding: 8px; }
  .timeline-item {
    margin-bottom: 16px;
    .time { font-size: 10px; color: #999; margin-bottom: 4px; }
    .event-content { display: flex; gap: 6px; font-size: 12px; background: #f8f9fa; padding: 6px; border-radius: 8px; }
  }
}
.task-detail-content { padding: 16px; }
</style>