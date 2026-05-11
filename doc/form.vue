<template>
  <div class="knowledge-detail-container">
    <!-- 页面元信息 -->
    <Helmet>
      <title>通用知识库详情 - 知识库管理系统</title>
      <meta name="keywords" content="通用知识库,知识库详情,知识管理,招商引资">
      <meta name="description" content="通用知识库详情操作页面，支持知识维护、关联模块管理、知识使用效果分析等功能">
    </Helmet>

    <!-- 主体内容 - 左右两栏布局 -->
    <el-row :gutter="20" class="main-content">
      <!-- 左侧区域：数据维护表单 -->
      <el-col :span="12" class="left-section">
        <el-tabs v-model="activeTab" class="form-tabs">
          <!-- 基本信息页签 -->
          <el-tab-pane label="基本信息" name="basic">
            <el-form :model="formData" label-width="100px" class="basic-form">
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="知识标题">
                    <el-input v-model="formData.knowledgeTitle" placeholder="请输入知识标题" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="知识类型">
                    <el-select v-model="formData.knowledgeType" placeholder="请选择知识类型" style="width: 100%">
                      <el-option label="政策法规" value="政策法规" />
                      <el-option label="通知公告" value="通知公告" />
                      <el-option label="使用帮助" value="使用帮助" />
                      <el-option label="材料指南" value="材料指南" />
                      <el-option label="常见问题" value="常见问题" />
                      <el-option label="通用知识" value="通用知识" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="24">
                  <el-form-item label="摘要">
                    <el-input v-model="formData.summary" placeholder="请输入摘要" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="附件">
                    <FileUpload v-model="formData.attachment" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="知识编码">
                    <el-input v-model="formData.knowledgeCode" placeholder="请输入知识编码" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="来源出处">
                    <el-input v-model="formData.source" placeholder="请输入来源出处" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="标签">
                    <el-select v-model="formData.tags" multiple placeholder="请选择标签" style="width: 100%">
                      <el-option label="政策解读" value="政策解读" />
                      <el-option label="项目申报" value="项目申报" />
                      <el-option label="投资指南" value="投资指南" />
                      <el-option label="法律法规" value="法律法规" />
                      <el-option label="通知公告" value="通知公告" />
                      <el-option label="常见问题" value="常见问题" />
                      <el-option label="材料模板" value="材料模板" />
                      <el-option label="使用帮助" value="使用帮助" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="使用次数">
                    <el-input-number v-model="formData.useCount" :min="0" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="最后使用">
                    <el-date-picker v-model="formData.lastUse" type="date" placeholder="请选择日期" format="yyyy-MM-dd" value-format="yyyy-MM-dd" style="width: 100%" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="启用状态">
                    <el-switch v-model="formData.enableStatus" active-text="启用" inactive-text="禁用" />
                  </el-form-item>
                </el-col>
              </el-row>
            </el-form>
          </el-tab-pane>

          <!-- 正文内容页签 -->
          <el-tab-pane label="正文内容" name="content">
            <Editor v-model="formData.content" height="400px" />
          </el-tab-pane>
        </el-tabs>
      </el-col>

      <!-- 右侧区域：关联功能与业务可视化 -->
      <el-col :span="12" class="right-section">
        <!-- 关联模块数据维护区块 -->
        <div class="block-section">
          <div class="block-header">
            <i class="el-icon-link"></i>
            <span class="block-title">关联模块数据维护</span>
            <span class="block-more"></span>
          </div>
          <div class="block-content">
            <!-- 常见问题列表 -->
            <div class="sub-block">
              <div class="sub-header">
                <span>引用此知识的常见问题</span>
                <el-button type="primary" size="small" @click="openQuestionDialog">添加常见问题</el-button>
              </div>
              <el-table :data="relatedQuestions" border stripe size="small">
                <el-table-column prop="questionName" label="问题名称" />
                <el-table-column prop="useCount" label="使用次数" width="100" />
              </el-table>
            </div>
            <!-- 关联政策列表 -->
            <div class="sub-block">
              <div class="sub-header">
                <span>关联的政策知识库</span>
                <el-button type="primary" size="small" @click="openPolicyDialog">选择政策</el-button>
              </div>
              <el-table :data="relatedPolicies" border stripe size="small">
                <el-table-column prop="policyName" label="政策名称" />
                <el-table-column prop="policyLevel" label="政策级别" width="120" />
              </el-table>
            </div>
          </div>
        </div>

        <!-- 知识使用效果分析区块 -->
        <div class="block-section">
          <div class="block-header">
            <i class="el-icon-data-analysis"></i>
            <span class="block-title">知识使用效果分析</span>
            <span class="block-more"></span>
          </div>
          <div class="block-content">
            <el-button type="primary" @click="startAnalysis" :loading="analysisRunning">
              {{ analysisRunning ? '分析中...' : '开始分析' }}
            </el-button>
            <el-button v-if="analysisRunning" @click="stopAnalysis" type="warning">手动停止</el-button>
            <el-button v-if="analysisCompleted" @click="resetAnalysis" type="info">重新执行</el-button>

            <!-- 进度条 -->
            <div v-if="analysisRunning" class="analysis-progress">
              <el-progress :percentage="analysisProgress" :color="progressColor" />
              <div class="progress-status">{{ progressStatus }}</div>
            </div>

            <!-- 分析结果图表 -->
            <div v-if="analysisCompleted" class="chart-container">
              <div ref="lineChart" class="chart-item"></div>
              <div ref="pieChart" class="chart-item"></div>
              <div ref="barChart" class="chart-item"></div>
            </div>
          </div>
        </div>

        <!-- 详细使用日志区块 -->
        <div class="block-section">
          <div class="block-header">
            <i class="el-icon-document"></i>
            <span class="block-title">详细使用日志（最近10条）</span>
            <span class="block-more">
              <el-button type="text" @click="exportLogs">导出日志</el-button>
            </span>
          </div>
          <div class="block-content">
            <el-table :data="usageLogs" border stripe size="small">
              <el-table-column prop="user" label="用户" />
              <el-table-column prop="useTime" label="使用时间" width="160" />
              <el-table-column prop="source" label="来源问答" />
            </el-table>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 常见问题添加对话框 -->
    <el-dialog title="添加常见问题" v-model="questionDialogVisible" width="600px">
      <el-form :model="newQuestion" label-width="100px">
        <el-form-item label="问题名称">
          <el-input v-model="newQuestion.questionName" />
        </el-form-item>
        <el-form-item label="问题分类">
          <el-select v-model="newQuestion.category" placeholder="请选择问题分类">
            <el-option label="政策咨询" value="政策咨询" />
            <el-option label="项目申报" value="项目申报" />
            <el-option label="投资环境" value="投资环境" />
            <el-option label="法律法规" value="法律法规" />
          </el-select>
        </el-form-item>
        <el-form-item label="答案">
          <el-input type="textarea" v-model="newQuestion.answer" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="questionDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="addQuestion">确认</el-button>
      </template>
    </el-dialog>

    <!-- 政策选择对话框 -->
    <el-dialog title="选择政策知识库" v-model="policyDialogVisible" width="800px">
      <el-table :data="availablePolicies" @selection-change="handlePolicySelectionChange" row-key="id">
        <el-table-column type="selection" width="55" />
        <el-table-column prop="policyName" label="政策名称" />
        <el-table-column prop="policyLevel" label="政策级别" width="120" />
        <el-table-column prop="issueDate" label="发布日期" width="120" />
      </el-table>
      <template #footer>
        <el-button @click="policyDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmPolicySelection">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed, watch, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import * as echarts from 'echarts'
import FileUpload from '@/components/FileUpload'
import Editor from '@/components/Editor'

const route = useRoute()

// 表单数据
const formData = reactive({
  knowledgeTitle: '招商引资政策解读示例',
  summary: '本知识库详细解读了最新的招商引资优惠政策，涵盖产业扶持、税收优惠等多个方面',
  knowledgeType: '政策法规',
  attachment: [],
  knowledgeCode: 'KNOW-2024-001',
  source: '政府官网',
  tags: ['政策解读'],
  useCount: 1258,
  lastUse: '2024-12-10',
  enableStatus: true,
  content: '<p>招商引资政策详细解读内容：为促进区域经济发展，优化营商环境，特制定以下优惠政策...</p>'
})

// 页签控制
const activeTab = ref('basic')

// 关联数据
const relatedQuestions = ref([
  { questionName: '如何申请产业扶持资金？', useCount: 45 },
  { questionName: '招商引资有哪些税收优惠？', useCount: 38 },
  { questionName: '项目申报需要哪些材料？', useCount: 42 }
])

const relatedPolicies = ref([
  { policyName: 'XX市产业扶持资金管理办法', policyLevel: '市级' },
  { policyName: '高新技术企业税收优惠政策', policyLevel: '国家级' }
])

// 使用日志
const usageLogs = ref([
  { user: 'admin', useTime: '2024-12-10 14:23:15', source: '政策咨询' },
  { user: 'zhangsan', useTime: '2024-12-10 11:05:32', source: '项目申报' },
  { user: 'lisi', useTime: '2024-12-09 16:48:21', source: '投资环境' },
  { user: 'wangwu', useTime: '2024-12-09 09:12:04', source: '法律法规' },
  { user: 'zhaoliu', useTime: '2024-12-08 15:33:47', source: '政策咨询' },
  { user: 'sunqi', useTime: '2024-12-08 10:22:19', source: '材料要求' },
  { user: 'zhouba', useTime: '2024-12-07 14:56:33', source: '操作指南' },
  { user: 'wujiu', useTime: '2024-12-07 09:45:22', source: '政策咨询' },
  { user: 'zhengshi', useTime: '2024-12-06 17:30:15', source: '项目申报' },
  { user: 'chengshi', useTime: '2024-12-06 11:18:42', source: '投资环境' }
])

// 分析相关
const analysisRunning = ref(false)
const analysisCompleted = ref(false)
const analysisProgress = ref(0)
const progressStatus = ref('')
const analysisTimer = ref(null)

// 图表实例
const lineChart = ref(null)
const pieChart = ref(null)
const barChart = ref(null)

// 对话框控制
const questionDialogVisible = ref(false)
const policyDialogVisible = ref(false)
const newQuestion = reactive({ questionName: '', category: '', answer: '' })
const selectedPolicies = ref([])

const availablePolicies = ref([
  { id: 1, policyName: '国家级产业园区招商引资政策', policyLevel: '国家级', issueDate: '2024-01-15' },
  { id: 2, policyName: '省级高新技术产业发展专项资金管理办法', policyLevel: '省级', issueDate: '2024-03-20' },
  { id: 3, policyName: '市级人才引进激励政策实施细则', policyLevel: '市级', issueDate: '2024-06-10' }
])

// 进度条颜色
const progressColor = computed(() => {
  if (analysisProgress.value < 30) return '#409EFF'
  if (analysisProgress.value < 70) return '#E6A23C'
  return '#67C23A'
})

// 开始分析
const startAnalysis = () => {
  analysisRunning.value = true
  analysisCompleted.value = false
  analysisProgress.value = 0
  
  // 模拟分析步骤
  const steps = [
    { progress: 20, status: '统计使用次数...', tab: 'basic', highlight: 'useCount' },
    { progress: 40, status: '分析最后使用时间趋势...', tab: 'basic', highlight: 'lastUse' },
    { progress: 60, status: '计算启用状态占比...', tab: 'content' },
    { progress: 80, status: '生成建议报告...', tab: 'content' },
    { progress: 100, status: '分析完成！', tab: '', highlight: '' }
  ]
  
  let stepIndex = 0
  
  const runStep = () => {
    if (stepIndex >= steps.length) {
      analysisRunning.value = false
      analysisCompleted.value = true
      // 激活图表页签前先加载图表
      nextTick(() => {
        renderCharts()
      })
      return
    }
    
    const step = steps[stepIndex]
    analysisProgress.value = step.progress
    progressStatus.value = step.status
    
    // 切换页签
    if (step.tab) {
      activeTab.value = step.tab
      if (step.highlight) {
        // 高亮对应字段
        const element = document.querySelector(`.el-form-item__label[for="${step.highlight}"]`)
        if (element) {
          element.style.backgroundColor = '#f0f9ff'
          element.style.border = '1px solid #409EFF'
        }
      }
    }
    
    stepIndex++
    if (stepIndex < steps.length) {
      analysisTimer.value = setTimeout(runStep, 1000)
    } else {
      setTimeout(runStep, 500)
    }
  }
  
  runStep()
}

// 停止分析
const stopAnalysis = () => {
  if (analysisTimer.value) {
    clearTimeout(analysisTimer.value)
  }
  analysisRunning.value = false
  progressStatus.value = '分析已停止'
}

// 重置分析
const resetAnalysis = () => {
  analysisCompleted.value = false
  analysisProgress.value = 0
  progressStatus.value = ''
}

// 渲染图表
const renderCharts = () => {
  // 折线图 - 使用次数趋势
  if (lineChart.value) {
    const chart = echarts.init(lineChart.value)
    chart.setOption({
      title: { text: '使用次数趋势', left: 'center', textStyle: { fontSize: 12 } },
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: ['1月', '2月', '3月', '4月', '5月', '6月', '7月', '8月', '9月', '10月', '11月', '12月'] },
      yAxis: { type: 'value', name: '使用次数' },
      series: [{ data: [85, 92, 108, 125, 142, 168, 195, 210, 228, 245, 268, 290], type: 'line', smooth: true, areaStyle: { opacity: 0.3 } }]
    })
  }
  
  // 饼图 - 知识类型分布
  if (pieChart.value) {
    const chart = echarts.init(pieChart.value)
    chart.setOption({
      title: { text: '知识类型分布', left: 'center', textStyle: { fontSize: 12 } },
      tooltip: { trigger: 'item' },
      series: [{
        type: 'pie',
        radius: '55%',
        data: [
          { name: '政策法规', value: 35 },
          { name: '通知公告', value: 20 },
          { name: '使用帮助', value: 25 },
          { name: '材料指南', value: 15 },
          { name: '常见问题', value: 5 }
        ],
        emphasis: { scale: true }
      }]
    })
  }
  
  // 柱状图 - 启用状态比例
  if (barChart.value) {
    const chart = echarts.init(barChart.value)
    chart.setOption({
      title: { text: '启用状态比例', left: 'center', textStyle: { fontSize: 12 } },
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      xAxis: { type: 'category', data: ['启用', '禁用'] },
      yAxis: { type: 'value', name: '知识数量' },
      series: [{
        type: 'bar',
        data: [245, 55],
        itemStyle: {
          borderRadius: [5, 5, 0, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#83bff6' },
            { offset: 1, color: '#188df0' }
          ])
        }
      }]
    })
  }
}

// 打开常见问题对话框
const openQuestionDialog = () => {
  newQuestion.questionName = ''
  newQuestion.category = ''
  newQuestion.answer = ''
  questionDialogVisible.value = true
}

// 添加常见问题
const addQuestion = () => {
  if (newQuestion.questionName) {
    relatedQuestions.value.push({
      questionName: newQuestion.questionName,
      useCount: 0
    })
    questionDialogVisible.value = false
  }
}

// 打开政策对话框
const openPolicyDialog = () => {
  policyDialogVisible.value = true
}

// 处理政策选择
const handlePolicySelectionChange = (val) => {
  selectedPolicies.value = val
}

// 确认政策选择
const confirmPolicySelection = () => {
  selectedPolicies.value.forEach(policy => {
    if (!relatedPolicies.value.find(p => p.policyName === policy.policyName)) {
      relatedPolicies.value.push({
        policyName: policy.policyName,
        policyLevel: policy.policyLevel
      })
    }
  })
  policyDialogVisible.value = false
}

// 导出日志
const exportLogs = () => {
  const content = usageLogs.value.map(log => `${log.user},${log.useTime},${log.source}`).join('\n')
  const blob = new Blob(['用户,使用时间,来源问答\n' + content], { type: 'text/csv' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = 'usage_logs.csv'
  a.click()
  URL.revokeObjectURL(url)
}

// 获取表单路径
const getFormPath = () => {
  const path = `/dynamic/${tableName.value}/form`
  const appId = sessionStorage.getItem('App-Id')
  if (appId) {
    const routePrefix = route.path.split('/')[1] || 'main'
    return `/${routePrefix}/${appId}${path}`
  }
  return `/main${path}`
}

// 清理定时器
onUnmounted(() => {
  if (analysisTimer.value) {
    clearTimeout(analysisTimer.value)
  }
})
</script>

<style scoped>
.knowledge-detail-container {
  padding: 20px;
  background: #f5f7fa;
  min-height: 100vh;
  scrollbar-width: thin;
}

.main-content {
  margin: 0;
}

.left-section,
.right-section {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  overflow: auto;
  scrollbar-width: thin;
}

.form-tabs {
  height: 100%;
}

.basic-form {
  max-height: 600px;
  overflow-y: auto;
  scrollbar-width: thin;
}

.block-section {
  margin-bottom: 20px;
  border: 1px solid #e8eef4;
  border-radius: 8px;
  overflow: hidden;
}

.block-section:last-child {
  margin-bottom: 0;
}

.block-header {
  background: linear-gradient(135deg, #f0f5fa 0%, #e8edf3 100%);
  padding: 12px 16px;
  border-bottom: 1px solid #e4e7ed;
  display: flex;
  align-items: center;
  font-weight: 500;
}

.block-header i {
  font-size: 18px;
  color: #409eff;
  margin-right: 8px;
}

.block-title {
  flex: 1;
  font-size: 15px;
  color: #303133;
}

.block-more {
  color: #909399;
  font-size: 12px;
}

.block-content {
  padding: 16px;
}

.sub-block {
  margin-bottom: 20px;
}

.sub-block:last-child {
  margin-bottom: 0;
}

.sub-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  font-weight: 500;
  font-size: 14px;
  color: #606266;
}

.analysis-progress {
  margin-top: 20px;
}

.progress-status {
  margin-top: 8px;
  text-align: center;
  font-size: 14px;
  color: #606266;
}

.chart-container {
  margin-top: 20px;
}

.chart-item {
  height: 200px;
  margin-bottom: 20px;
}

.chart-item:last-child {
  margin-bottom: 0;
}

:deep(.el-tabs__header) {
  margin-bottom: 20px;
}

:deep(.el-form-item) {
  margin-bottom: 18px;
}

:deep(.el-table) {
  font-size: 12px;
}

:deep(.el-table th) {
  background-color: #f5f7fa;
}
</style>