<template>
  <div class="workbench-container" v-loading="loading">
    <meta charset="UTF-8">
    <title>问卷填报工作台 - 新疆审计厅问卷调查系统</title>
    
    <el-row :gutter="16" class="workbench-row">
      <el-col :span="6" class="left-panel">
        <div class="panel-content">
          <div class="search-area">
            <el-input
              v-model="queryParams.keyword"
              placeholder="搜索问卷名称"
              prefix-icon="Search"
              clearable
              size="default"
              @input="getQuestionnaireLists"
            />
            <el-tree-select
              v-model="queryParams.type"
              :data="categoryOptions"
              :props="{ label: 'name', value: 'id' }"
              placeholder="问卷类型"
              clearable
              size="default"
              @change="getQuestionnaireLists"
            />
          </div>

          <div class="questionnaire-list">
            <div class="list-group">
              <div class="group-title">
                <el-icon><Clock /></el-icon>
                <span>待填写 ({{ pendingList.length }})</span>
              </div>
              <div v-for="item in pendingList" :key="item.id" class="questionnaire-item">
                <div class="item-info">
                  <div class="item-title">
                    <el-icon v-if="item.distributeType === '链接'"><Link /></el-icon>
                    <el-icon v-else-if="item.distributeType === '二维码'"><QrCode /></el-icon>
                    <el-icon v-else><Message /></el-icon>
                    <span>{{ item.title }}</span>
                  </div>
                  <div class="item-meta">
                    <span class="deadline" v-if="item.endTime">
                      <el-icon><Timer /></el-icon>
                      截至: {{ item.endTime }}
                    </span>
                  </div>
                </div>
                <el-button type="primary" size="small" @click="startFill(item)">开始填写</el-button>
              </div>
            </div>

            <div class="list-group">
              <div class="group-title">
                <el-icon><CircleCheck /></el-icon>
                <span>已填写 ({{ completedList.length }})</span>
              </div>
              <div v-for="item in completedList" :key="item.id" class="questionnaire-item">
                <div class="item-info">
                  <div class="item-title">
                    <span>{{ item.title }}</span>
                  </div>
                </div>
                <el-button size="small" @click="viewResult(item)">查看结果</el-button>
              </div>
            </div>

            <div class="list-group" v-if="expiredList.length">
              <div class="group-title">
                <el-icon><Warning /></el-icon>
                <span>已过期 ({{ expiredList.length }})</span>
              </div>
              <div v-for="item in expiredList" :key="item.id" class="questionnaire-item expired">
                <div class="item-info">
                  <div class="item-title">
                    <span>{{ item.title }}</span>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div class="stats-cards">
            <div class="stat-card" style="background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);">
              <div class="stat-content">
                <div class="stat-value">{{ stats.total }}</div>
                <div class="stat-label">总收到问卷</div>
              </div>
              <el-icon class="stat-icon"><Document /></el-icon>
            </div>
            <div class="stat-card" style="background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);">
              <div class="stat-content">
                <div class="stat-value">{{ stats.completed }}</div>
                <div class="stat-label">已完成数</div>
              </div>
              <el-icon class="stat-icon"><CircleCheck /></el-icon>
            </div>
            <div class="stat-card" style="background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);">
              <div class="stat-content">
                <div class="stat-value">{{ stats.completionRate }}%</div>
                <div class="stat-label">完成率</div>
              </div>
              <el-icon class="stat-icon"><PieChart /></el-icon>
            </div>
            <div class="stat-card" style="background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%);">
              <div class="stat-content">
                <div class="stat-value">{{ stats.avgScore || 0 }}</div>
                <div class="stat-label">平均得分</div>
              </div>
              <el-icon class="stat-icon"><Star /></el-icon>
            </div>
          </div>
        </div>
      </el-col>

      <el-col :span="12" class="middle-panel">
        <div v-if="currentQuestionnaire" class="fill-area">
          <div class="fill-header">
            <div class="header-title">
              <el-icon><Edit /></el-icon>
              <span>{{ currentQuestionnaire.title }}</span>
            </div>
            <div class="progress-info">
              <span>进度: {{ answeredCount }}/{{ totalQuestions }}</span>
              <el-progress :percentage="progressPercent" :stroke-width="8" />
            </div>
            <div class="header-actions">
              <el-button size="small" @click="saveDraft">
                <el-icon><Document /></el-icon>
                保存草稿
              </el-button>
              <el-button type="primary" size="small" @click="submitAnswer">
                <el-icon><Promotion /></el-icon>
                提交
              </el-button>
            </div>
          </div>

          <div class="questions-area" ref="questionsArea">
            <div v-for="(question, idx) in currentQuestions" :key="question.id" class="question-card" :id="`q-${question.id}`">
              <div class="question-header">
                <div class="question-title">
                  <span class="q-number">{{ idx + 1 }}.</span>
                  <span class="q-name">{{ question.name }}</span>
                  <span v-if="question.required === 1" class="required-star">*</span>
                </div>
                <el-button link type="danger" size="small" @click="clearAnswer(question)">
                  <el-icon><Delete /></el-icon>
                  清除答案
                </el-button>
              </div>
              <div class="question-body">
                <template v-if="question.type === '单选'">
                  <el-radio-group v-model="question.answer">
                    <el-radio v-for="opt in question.parsedOptions" :key="opt.value" :value="opt.value">
                      {{ opt.label }}
                    </el-radio>
                  </el-radio-group>
                </template>

                <template v-if="question.type === '多选'">
                  <el-checkbox-group v-model="question.answer">
                    <el-checkbox v-for="opt in question.parsedOptions" :key="opt.value" :value="opt.value">
                      {{ opt.label }}
                    </el-checkbox>
                  </el-checkbox-group>
                </template>

                <template v-if="question.type === '文本'">
                  <el-input
                    v-model="question.answer"
                    type="textarea"
                    :rows="4"
                    show-word-limit
                    placeholder="请输入内容"
                  />
                </template>

                <template v-if="question.type === '数字'">
                  <el-rate v-model="question.answer" :colors="['#99A9BF', '#F7BA2A', '#FF9900']" />
                </template>
              </div>
            </div>
          </div>

          <div class="fill-footer">
            <el-button @click="prevPage" :disabled="currentPage === 1">
              <el-icon><ArrowLeft /></el-icon>
              上一页
            </el-button>
            <el-button type="primary" @click="nextPage" :disabled="currentPage === totalPages">
              下一页
              <el-icon><ArrowRight /></el-icon>
            </el-button>
          </div>
        </div>
        <div v-else class="empty-fill">
          <el-empty description="请从左侧选择问卷开始填写" />
        </div>
      </el-col>

      <el-col :span="6" class="right-panel">
        <div class="panel-content">
          <el-collapse v-model="activeCollapse">
            <el-collapse-item name="guide">
              <template #title>
                <div class="collapse-title">
                  <el-icon><InfoFilled /></el-icon>
                  <span>答题指引</span>
                </div>
              </template>
              <div class="guide-content">
                <p><strong>问卷说明：</strong>请根据实际情况如实填写</p>
                <p><strong>注意事项：</strong>所有标注红色星号的题目为必答题，请务必填写</p>
              </div>
            </el-collapse-item>

            <el-collapse-item name="nav">
              <template #title>
                <div class="collapse-title">
                  <el-icon><Grid /></el-icon>
                  <span>题目导航</span>
                </div>
              </template>
              <div class="nav-content">
                <div
                  v-for="(q, idx) in questionsData"
                  :key="q.id"
                  class="nav-item"
                  :class="{ answered: q.answer && q.answer.length !== 0, requiredMissing: q.required === 1 && (!q.answer || q.answer.length === 0) }"
                  @click="scrollToQuestion(q.id)"
                >
                  <div class="nav-status">
                    <el-icon v-if="q.answer && q.answer.length !== 0"><CircleCheckFilled /></el-icon>
                    <el-icon v-else-if="q.required === 1"><WarningFilled /></el-icon>
                    <span v-else class="dot"></span>
                  </div>
                  <span class="nav-text">{{ idx + 1 }}. {{ q.name }}</span>
                </div>
              </div>
            </el-collapse-item>

            <el-collapse-item name="attachment">
              <template #title>
                <div class="collapse-title">
                  <el-icon><Paperclip /></el-icon>
                  <span>附件上传区</span>
                </div>
              </template>
              <div class="attachment-content">
                <el-upload
                  class="upload-area"
                  drag
                  multiple
                  :action="`/lowCode/file/upload/lc_fjscjl`"
                  :on-success="handleUploadSuccess"
                  :show-file-list="false"
                >
                  <el-icon class="upload-icon"><UploadFilled /></el-icon>
                  <div class="upload-text">点击或拖拽文件上传</div>
                  <div class="upload-hint">支持文档、图片格式</div>
                </el-upload>
                
                <div class="file-list">
                  <div v-for="(file, idx) in attachmentList" :key="idx" class="file-item">
                    <el-icon><Document /></el-icon>
                    <span class="file-name">{{ file.name }}</span>
                    <el-button link type="danger" size="small" @click="deleteAttachment(idx, file)">
                      <el-icon><Delete /></el-icon>
                    </el-button>
                  </div>
                </div>
              </div>
            </el-collapse-item>
          </el-collapse>
        </div>
      </el-col>
    </el-row>

    <!-- 查看结果/预览对话框 -->
    <el-dialog 
      v-model="formOpen" 
      :title="formMode === 'add' ? '新填报' : (formMode === 'edit' ? '继续填写' : '问卷详情')" 
      width="1000px" 
      append-to-body 
      destroy-on-close
      class="dynamic-dialog"
    >
      <DynamicRenderer 
        v-if="formOpen" 
        :path="getRoutePath('/dynamic/lc_wjff/form')" 
        :mode="formMode" 
        :id="formId" 
        @success="handleFormSuccess" 
      />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import request from '@/utils/request'
import useUserStore from '@/store/modules/user'
import { ElMessage, ElMessageBox } from 'element-plus'

const userStore = useUserStore()
const loading = ref(false)

// 数据集
const pendingList = ref([])
const completedList = ref([])
const expiredList = ref([])
const queryParams = ref({ keyword: '', type: '' })
const categoryOptions = ref([]) // 远程类别数据源
const stats = ref({ total: 0, completed: 0, completionRate: 0, avgScore: 0 })

// 问卷及题目状态
const currentQuestionnaire = ref(null)
const questionsData = ref([])
const currentPage = ref(1)
const pageSize = 10
const activeCollapse = ref(['guide', 'nav', 'attachment'])
const attachmentList = ref([])

// 动态详情页控制 (新增)
const formOpen = ref(false)
const formMode = ref('view')
const formId = ref(null)

const handleOpenForm = (mode, id = null) => {
  formMode.value = mode
  formId.value = id
  formOpen.value = true
}

const handleFormSuccess = () => {
  formOpen.value = false
  getQuestionnaireLists()
  getStats()
}

// 路径辅助方法 (支持多应用前缀)
const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id')
  return appId ? `/app/${appId}${path}` : path
}

onMounted(async () => {
  await getCategoryOptions()
  getStats()
  getQuestionnaireLists()
})

// 1. 获取远程树类别 (对应检索问卷类型)
const getCategoryOptions = async () => {
  const res = await request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'lc_wjff_category_id' }
  })
  categoryOptions.value = (res.data && res.data.length > 0 && res.data[0].children) ? res.data[0].children : res.data
}

// 2. 统计指标查询
const getStats = async () => {
  const res = await request({
    url: '/api/lc/data-service/api_lc_wjff_count_overview',
    method: 'post',
    data: { userId: userStore.user?.id }
  })
  if (res.data && res.data.length > 0) {
    stats.value = res.data[0]
  }
}

// 3. 问卷列表查询
const getQuestionnaireLists = async () => {
  loading.value = true
  try {
    const res = await request({
      url: '/api/lc/data-service/api_lc_wjff_list_by_status',
      method: 'post',
      data: { 
        userId: userStore.user?.id,
        keyword: queryParams.value.keyword,
        type: queryParams.value.type
      }
    })
    
    // 按动态状态分组
    pendingList.value = res.data.filter(i => i.runningStatus === 'running')
    completedList.value = res.data.filter(i => i.runningStatus === 'ended')
    expiredList.value = res.data.filter(i => i.runningStatus === 'expired')
  } finally {
    loading.value = false
  }
}

// 4. 开始填写 & 获取题目明细
const startFill = async (item) => {
  currentQuestionnaire.value = item
  currentPage.value = 1
  loading.value = true
  
  try {
    const res = await request({
      url: '/api/lc/data-service/api_lc_djmxjl_list_by_wj',
      method: 'post',
      data: { wjId: item.id }
    })
    
    questionsData.value = res.data.map(q => {
      let parsedOptions = []
      if (q.options_json) {
        try {
          parsedOptions = JSON.parse(q.options_json)
          if (!Array.isArray(parsedOptions)) {
            // 如果解析出来不是数组，强制按逗号分隔处理
            throw new Error('Not an array')
          }
        } catch (e) {
          // 解析失败或不是数组，说明是纯字符串或逗号分隔格式
          parsedOptions = String(q.options_json).split(',').map(opt => ({ label: opt, value: opt }))
        }
      }
      return {
        ...q,
        answer: q.type === '多选' ? [] : '',
        parsedOptions
      }
    })
    
    loadDraft() // 尝试加载草稿
  } finally {
    loading.value = false
  }
}

// 分页逻辑
const currentQuestions = computed(() => {
  const start = (currentPage.value - 1) * pageSize
  return questionsData.value.slice(start, start + pageSize)
})
const totalPages = computed(() => Math.ceil(questionsData.value.length / pageSize))
const totalQuestions = computed(() => questionsData.value.length)

// 进度统计
const answeredCount = computed(() => {
  return questionsData.value.filter(q => q.answer && q.answer.length !== 0).length
})
const progressPercent = computed(() => totalQuestions.value === 0 ? 0 : Math.round((answeredCount.value / totalQuestions.value) * 100))

const prevPage = () => { if (currentPage.value > 1) currentPage.value-- }
const nextPage = () => { if (currentPage.value < totalPages.value) currentPage.value++ }

// 5. 交互与保存机制
const saveDraft = () => {
  if (!currentQuestionnaire.value) return
  const draftData = {}
  questionsData.value.forEach(q => { draftData[q.id] = q.answer })
  localStorage.setItem(`draft_wj_${currentQuestionnaire.value.id}`, JSON.stringify(draftData))
  ElMessage.success('草稿已保存至本地')
}

const loadDraft = () => {
  const draft = localStorage.getItem(`draft_wj_${currentQuestionnaire.value.id}`)
  if (draft) {
    const data = JSON.parse(draft)
    questionsData.value.forEach(q => {
      if (data[q.id] !== undefined) q.answer = data[q.id]
    })
    ElMessage.info('已加载上次保存的草稿')
  }
}

const clearAnswer = (question) => {
  question.answer = question.type === '多选' ? [] : ''
}

const scrollToQuestion = (id) => {
  const element = document.getElementById(`q-${id}`)
  if (element) element.scrollIntoView({ behavior: 'smooth', block: 'center' })
}

// 6. 提交总数据
const submitAnswer = () => {
  // 必填项校验
  const missing = questionsData.value.filter(q => q.required === 1 && (!q.answer || q.answer.length === 0))
  if (missing.length > 0) {
    ElMessage.warning(`还有 ${missing.length} 道必填项未完成，请检查导航区红点提示。`)
    return
  }

  ElMessageBox.confirm('确认提交问卷吗？提交后不可修改。', '提示').then(async () => {
    loading.value = true
    try {
      // 步骤1: 创建主填报记录
      const tbRes = await request({
        url: '/lowCode/data/lc_wjtbjl/' + currentQuestionnaire.value.id,
        method: 'put',
        data: {
          id: currentQuestionnaire.value.id,
          title: currentQuestionnaire.value.title,
          wj_id: currentQuestionnaire.value.id,
          user_id: userStore.user?.id,
          audit_status: '1'
        }
      })
      
      const tbjlId = tbRes.data.id

      // 步骤2: 插入所有答卷明细
      for (const q of questionsData.value) {
        await request({
          url: '/lowCode/data/lc_djmxjl',
          method: 'post',
          data: {
            tbjl_id: tbjlId,
            wj_id: currentQuestionnaire.value.id,
            title: q.id,
            tmmc: q.name,
            tmfs: q.type,
            summary: Array.isArray(q.answer) ? q.answer.join(',') : String(q.answer)
          }
        })
      }

      ElMessage.success('问卷提交成功！')
      localStorage.removeItem(`draft_wj_${currentQuestionnaire.value.id}`)
      currentQuestionnaire.value = null
      getQuestionnaireLists() // 刷新列表
      getStats()              // 刷新指标卡
    } finally {
      loading.value = false
    }
  }).catch(() => {})
}

// 7. 附件处理
const handleUploadSuccess = (response, file) => {
  attachmentList.value.push({
    name: file.name,
    url: response.url, // 假设接口返回了文件URL
    id: response.id
  })
  ElMessage.success('附件上传成功')
}

const deleteAttachment = (idx, file) => {
  attachmentList.value.splice(idx, 1)
  // 如果需要调用服务端删除，在这里发起 DELETE /lowCode/data/lc_fjscjl/${file.id}
  ElMessage.success('附件已移除')
}

const viewResult = (item) => {
  handleOpenForm('view', item.id)
}

// 定时自动保存
let autoSaveTimer = null
onMounted(() => {
  autoSaveTimer = setInterval(() => {
    if (currentQuestionnaire.value && questionsData.value.length > 0) saveDraft()
  }, 30000)
})

onBeforeUnmount(() => {
  if (autoSaveTimer) clearInterval(autoSaveTimer)
})
</script>

<style scoped>
.workbench-container {
  height: calc(100vh - 60px);
  padding: 16px;
  overflow: hidden;
}

.workbench-row {
  height: 100%;
}

.left-panel, .right-panel {
  height: 100%;
  overflow-y: auto;
  scrollbar-width: thin;
}

.middle-panel {
  height: 100%;
  overflow-y: auto;
  scrollbar-width: thin;
}

.panel-content {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  height: 100%;
  overflow-y: auto;
}

.search-area {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
}

.questionnaire-list {
  margin-bottom: 20px;
}

.list-group {
  margin-bottom: 20px;
}

.group-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  padding: 8px 0;
  border-bottom: 1px solid #e4e7ed;
  margin-bottom: 12px;
}

.questionnaire-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px;
  margin-bottom: 8px;
  background: #f5f7fa;
  border-radius: 6px;
  transition: all 0.3s;
}

.questionnaire-item:hover {
  background: #ecf5ff;
}

.questionnaire-item.expired {
  opacity: 0.6;
}

.item-info {
  flex: 1;
}

.item-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: 500;
  margin-bottom: 6px;
}

.item-meta {
  font-size: 12px;
  color: #909399;
}

.deadline {
  color: #e6a23c;
}

.stats-cards {
  display: flex;
  gap: 12px;
  margin-top: 20px;
  flex-wrap: nowrap;
  overflow-x: auto;
  scrollbar-width: thin;
}

.stat-card {
  flex: 1;
  min-width: 0;
  padding: 12px;
  border-radius: 8px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: #fff;
  cursor: pointer;
  transition: transform 0.2s;
}

.stat-card:hover {
  transform: translateY(-2px);
}

.stat-content {
  flex: 1;
}

.stat-value {
  font-size: 24px;
  font-weight: bold;
}

.stat-label {
  font-size: 12px;
  margin-top: 4px;
  opacity: 0.9;
}

.stat-icon {
  font-size: 32px;
  opacity: 0.8;
}

.fill-area {
  background: #fff;
  border-radius: 8px;
  height: 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.fill-header {
  padding: 16px;
  border-bottom: 1px solid #e4e7ed;
  background: linear-gradient(135deg, #f5f7fa 0%, #fff 100%);
}

.header-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 12px;
}

.progress-info {
  margin-bottom: 12px;
}

.header-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
}

.questions-area {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  scrollbar-width: thin;
}

.question-card {
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 16px;
  transition: all 0.3s;
}

.question-card:hover {
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.question-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 16px;
}

.question-title {
  display: flex;
  align-items: baseline;
  gap: 8px;
  flex-wrap: wrap;
}

.q-number {
  font-weight: 600;
  color: #409eff;
}

.q-name {
  font-weight: 500;
}

.required-star {
  color: #f56c6c;
  font-size: 16px;
}

.fill-footer {
  padding: 16px;
  border-top: 1px solid #e4e7ed;
  display: flex;
  justify-content: center;
  gap: 16px;
  background: #fff;
}

.empty-fill {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.collapse-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 500;
}

.guide-content, .nav-content, .attachment-content {
  padding: 12px;
}

.nav-content {
  max-height: 300px;
  overflow-y: auto;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px;
  cursor: pointer;
  border-radius: 4px;
  transition: background 0.2s;
}

.nav-item:hover {
  background: #f5f7fa;
}

.nav-item.answered .nav-status .el-icon {
  color: #67c23a;
}

.nav-item.requiredMissing .nav-status .el-icon {
  color: #f56c6c;
}

.nav-status {
  width: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #909399;
  display: inline-block;
}

.nav-text {
  flex: 1;
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.upload-area {
  margin-bottom: 16px;
}

.file-list {
  max-height: 200px;
  overflow-y: auto;
}

.file-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px;
  border-bottom: 1px solid #f0f0f0;
}

.file-name {
  flex: 1;
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>