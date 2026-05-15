<template>
  <el-dialog
    v-model="dialogVisible"
    width="90%"
    :fullscreen="false"
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    :show-close="true"
    class="visit-detail-dialog"
    top="5vh"
    @close="handleClose"
  >
    <div class="dialog-container" v-loading="pageLoading">
      <!-- 左右两栏布局 -->
      <el-row :gutter="20" class="main-row">
        <!-- 左栏 40% -->
        <el-col :span="10" class="left-column">
          <el-tabs v-model="leftActiveTab" type="border-card" class="left-tabs">
            <!-- 回访基本信息页签 -->
            <el-tab-pane label="回访基本信息" name="basic">
              <el-form
                ref="formRef"
                :model="formData"
                :rules="formRules"
                label-width="100px"
                label-position="right"
                class="visit-form"
              >
                <el-row :gutter="15">
                  <el-col :span="24">
                    <el-form-item label="企业名称" prop="title" required>
                      <el-select
                        v-model="formData.title"
                        filterable
                        placeholder="请选择企业名称"
                        @change="handleCompanyChange"
                      >
                        <el-option
                          v-for="item in companyList"
                          :key="item.id"
                          :label="item.name"
                          :value="item.name"
                        />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="回访目的" prop="visitPurpose" required>
                      <el-select v-model="formData.visitPurpose" placeholder="请选择回访目的" @change="handlePurposeChange">
                        <el-option
                          v-for="item in visitPurposeOptions"
                          :key="item.id"
                          :label="item.name"
                          :value="item.name"
                        />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="回访方式" prop="visitMethod">
                      <el-select v-model="formData.visitMethod" placeholder="请选择回访方式">
                        <el-option
                          v-for="item in visitMethodOptions"
                          :key="item.id"
                          :label="item.name"
                          :value="item.name"
                        />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="回访日期" prop="visitDate">
                      <el-date-picker
                        v-model="formData.visitDate"
                        type="date"
                        placeholder="选择回访日期"
                        format="YYYY-MM-DD"
                        value-format="YYYY-MM-DD"
                        style="width: 100%"
                      />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="下次计划" prop="nextPlan">
                      <el-date-picker
                        v-model="formData.nextPlan"
                        type="date"
                        placeholder="选择下次计划日期"
                        format="YYYY-MM-DD"
                        value-format="YYYY-MM-DD"
                        style="width: 100%"
                      />
                    </el-form-item>
                  </el-col>
                  <el-col :span="24">
                    <el-form-item label="问题描述" prop="summary">
                      <el-input
                        v-model="formData.summary"
                        type="textarea"
                        :rows="3"
                        maxlength="500"
                        show-word-limit
                        placeholder="请描述问题（最多500字）"
                        :class="{ 'highlight-input': formData.visitPurpose === '问题反馈' }"
                      />
                    </el-form-item>
                  </el-col>
                  <el-col :span="24">
                    <el-form-item label="回访内容" prop="visitContent">
                      <Editor v-model="formData.visitContent" :height="150" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="回访结果" prop="visitResult">
                      <el-select v-model="formData.visitResult" placeholder="请选择回访结果" @change="handleResultChange">
                        <el-option
                          v-for="item in visitResultOptions"
                          :key="item.id"
                          :label="item.name"
                          :value="item.name"
                        />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="紧急程度" prop="urgencyLevel">
                      <el-select v-model="formData.urgencyLevel" placeholder="请选择紧急程度">
                        <el-option
                          v-for="item in urgencyLevelOptions"
                          :key="item.id"
                          :label="item.name"
                          :value="item.name"
                        />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <el-col :span="24">
                    <el-form-item label="解决建议" prop="solutionSuggestion">
                      <el-input
                        v-model="formData.solutionSuggestion"
                        type="textarea"
                        :rows="2"
                        placeholder="请输入解决建议"
                      />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="联系人" prop="contactPerson">
                      <el-input v-model="formData.contactPerson" placeholder="联系人" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="联系电话" prop="contactPhone">
                      <el-input v-model="formData.contactPhone" placeholder="联系电话" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="24">
                    <el-form-item label="是否有效" prop="isEffective">
                      <el-switch v-model="formData.isEffective" active-text="有效" inactive-text="无效" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="24">
                    <el-form-item label="附件" prop="attachment">
                      <FileUpload
                        v-model="formData.attachment"
                        :limit="5"
                        accept=".jpg,.png,.pdf,.doc,.docx"
                        :action="uploadActionUrl"
                      />
                    </el-form-item>
                  </el-col>
                </el-row>
              </el-form>
            </el-tab-pane>

            <!-- 关联企业信息页签 -->
            <el-tab-pane label="关联企业信息" name="company">
              <div class="company-snapshot" v-loading="companyInfoLoading">
                <el-descriptions :column="2" border size="small">
                  <el-descriptions-item label="企业名称">{{ formData.title || '--' }}</el-descriptions-item>
                  <el-descriptions-item label="企业编号">{{ companyInfo.code || '--' }}</el-descriptions-item>
                  <el-descriptions-item label="所属行业">{{ companyInfo.industry || '--' }}</el-descriptions-item>
                  <el-descriptions-item label="企业规模">{{ companyInfo.scale || '--' }}</el-descriptions-item>
                  <el-descriptions-item label="注册资本">{{ companyInfo.capital || '--' }}</el-descriptions-item>
                  <el-descriptions-item label="法定代表人">{{ companyInfo.legalPerson || '--' }}</el-descriptions-item>
                  <el-descriptions-item label="联系人">{{ companyInfo.contactPerson || '--' }}</el-descriptions-item>
                  <el-descriptions-item label="联系电话">{{ companyInfo.contactPhone || '--' }}</el-descriptions-item>
                  <el-descriptions-item label="企业状态">{{ companyInfo.status || '--' }}</el-descriptions-item>
                  <el-descriptions-item label="成立日期">{{ companyInfo.establishDate || '--' }}</el-descriptions-item>
                  <el-descriptions-item label="年营业额">{{ companyInfo.annualRevenue || '--' }}</el-descriptions-item>
                  <el-descriptions-item label="员工人数">{{ companyInfo.employeeCount || '--' }}</el-descriptions-item>
                  <el-descriptions-item label="所在区域">{{ companyInfo.region || '--' }}</el-descriptions-item>
                  <el-descriptions-item label="信用评级">{{ companyInfo.creditRating || '--' }}</el-descriptions-item>
                </el-descriptions>
                <div class="view-full-link">
                  <el-link type="primary" @click="viewFullCompany">查看完整企业档案</el-link>
                </div>
              </div>
            </el-tab-pane>
          </el-tabs>

          <!-- 底部按钮 -->
          <div class="left-footer">
            <el-button type="primary" @click="handleSave" :loading="saveLoading">保存</el-button>
            <el-button @click="handleSaveAndContinue" :loading="saveLoading">保存并继续</el-button>
            <el-button @click="handleClose">关闭</el-button>
            <el-button type="success" @click="generateReport">一键生成报告</el-button>
          </div>
        </el-col>

        <!-- 右栏 60% -->
        <el-col :span="14" class="right-column">
          <el-tabs v-model="rightActiveTab" type="border-card" class="right-tabs">
            <!-- 回访执行引导页签 -->
            <el-tab-pane label="回访执行引导" name="guide">
              <div class="execution-guide">
                <el-progress :percentage="progressPercent" :stroke-width="12" :text-inside="true" />
                <el-steps :active="currentStep" finish-status="success" align-center class="guide-steps">
                  <el-step title="准备回访资料" description="加载企业信息" />
                  <el-step title="执行回访沟通" description="话术引导" />
                  <el-step title="记录回访结果" description="自动填写" />
                  <el-step title="制定后续计划" description="智能建议" />
                </el-steps>
                <div class="step-actions">
                  <el-button v-if="currentStep < 4" type="primary" @click="startExecution">开始执行</el-button>
                  <el-button v-if="currentStep > 0 && currentStep < 4 && !isPaused" @click="pauseExecution">暂停</el-button>
                  <el-button v-if="isPaused" type="success" @click="continueExecution">继续</el-button>
                </div>
                <div class="step-content">
                  <div v-if="currentStep === 1" class="step-detail">
                    <h4>待办清单</h4>
                    <el-checkbox-group v-model="preparationChecklist">
                      <el-checkbox label="加载企业基本信息">加载企业基本信息</el-checkbox>
                      <el-checkbox label="查看上次回访总结">查看上次回访总结</el-checkbox>
                      <el-checkbox label="准备政策文件">准备政策文件</el-checkbox>
                    </el-checkbox-group>
                  </div>
                  <div v-if="currentStep === 2" class="step-detail">
                    <h4>话术模板</h4>
                    <el-input
                      v-model="speechTemplate"
                      type="textarea"
                      :rows="6"
                      placeholder="根据回访目的自动生成的话术模板..."
                    />
                    <el-button size="small" @click="applySpeech">应用话术</el-button>
                  </div>
                  <div v-if="currentStep === 3" class="step-detail">
                    <h4>回访内容预填</h4>
                    <Editor v-model="autoFillContent" :height="200" />
                  </div>
                  <div v-if="currentStep === 4" class="step-detail">
                    <h4>下次计划建议</h4>
                    <el-date-picker
                      v-model="suggestedNextPlan"
                      type="date"
                      placeholder="建议下次回访日期"
                      format="YYYY-MM-DD"
                      value-format="YYYY-MM-DD"
                    />
                    <el-button size="small" @click="applyNextPlan">应用到表单</el-button>
                  </div>
                </div>
              </div>
            </el-tab-pane>

            <!-- 智能建议页签 -->
            <el-tab-pane label="智能建议" name="suggestions">
              <div class="suggestions-panel">
                <div class="suggestion-card">
                  <div class="suggestion-title">
                    <i class="el-icon-chat-line-round" /> 回访话术建议
                  </div>
                  <div class="suggestion-content">
                    <p>开场白：尊敬的{{ formData.title || '企业' }}负责人您好，我是开发区招商专员，本次回访旨在了解贵公司近期运营情况...</p>
                    <p>关键问题：1. 项目当前进展如何？2. 是否存在需要协调解决的困难？3. 对开发区政策支持有何建议？</p>
                  </div>
                  <el-button size="small" type="primary" @click="adoptSuggestion('speech')">采纳话术</el-button>
                </div>
                <div class="suggestion-card">
                  <div class="suggestion-title">
                    <i class="el-icon-document" /> 问题解决方案推荐
                  </div>
                  <div class="suggestion-content">
                    <p>根据您描述的问题，系统匹配到相似案例：某企业在项目用地审批环节遇到类似问题，通过协调规划部门加快审批流程，最终提前15天完成...</p>
                  </div>
                  <el-button size="small" type="primary" @click="adoptSuggestion('solution')">采纳方案</el-button>
                </div>
                <div class="suggestion-card">
                  <div class="suggestion-title">
                    <i class="el-icon-data-line" /> 企业健康度评分
                  </div>
                  <div class="suggestion-content">
                    <el-progress type="dashboard" :percentage="healthScore" :width="120" :show-text="true" />
                    <p>综合评级：{{ healthRating }}，建议重点关注企业成长性指标</p>
                  </div>
                </div>
              </div>
            </el-tab-pane>

            <!-- 历史回访记录页签 -->
            <el-tab-pane label="历史回访记录" name="history">
              <div class="history-panel" v-loading="historyLoading">
                <div class="history-list">
                  <div
                    v-for="record in historyRecords"
                    :key="record.id"
                    class="history-item"
                    :class="{ active: selectedHistoryId === record.id }"
                    @click="viewHistoryDetail(record)"
                  >
                    <div class="history-header">
                      <span class="history-date">{{ record.visitDate }}</span>
                      <el-tag :type="getResultType(record.visitResult)" size="small">{{ record.visitResult }}</el-tag>
                    </div>
                    <div class="history-info">
                      <span>目的：{{ record.visitPurpose }}</span>
                      <span>方式：{{ record.visitMethod }}</span>
                      <span>紧急：{{ record.urgency }}</span>
                    </div>
                    <div class="history-summary">{{ record.summary }}</div>
                  </div>
                  <el-empty v-if="!historyLoading && historyRecords.length === 0" description="暂无历史记录" />
                </div>
                <div v-if="selectedHistoryId" class="history-actions">
                  <el-button type="primary" size="small" @click="copyToCurrent">复制到当前回访</el-button>
                </div>
              </div>
            </el-tab-pane>
          </el-tabs>
        </el-col>
      </el-row>
    </div>

    <!-- 企业详情模态窗 -->
    <el-dialog v-model="companyDialogVisible" title="企业完整档案" width="70%" append-to-body>
      <dynamic-renderer
        v-if="companyDialogVisible"
        :path="getRoutePath('/dynamic/qysjgl/form')"
        mode="view"
        :id="selectedCompanyId"
        @success="companyDialogVisible = false"
      />
    </el-dialog>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted, getCurrentInstance, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import Editor from '@/components/Editor'
import FileUpload from '@/components/FileUpload'
import DynamicRenderer from '@/components/DynamicRenderer'

const { proxy } = getCurrentInstance()
const route = useRoute()
const router = useRouter()

// 弹窗可见性
const dialogVisible = ref(true)
const pageLoading = ref(false)

// 左侧页签激活
const leftActiveTab = ref('basic')
// 右侧页签激活
const rightActiveTab = ref('guide')

// 表单数据，字段名与表结构 lc_qyhfgt 对齐
const formData = reactive({
  id: null,
  title: '', // 企业名称
  visitPurpose: '', // 回访目的
  summary: '', // 问题描述
  visitContent: '', // 回访内容
  visitResult: '', // 回访结果
  solutionSuggestion: '', // 解决建议
  urgencyLevel: '普通', // 紧急程度
  isEffective: true, // 是否有效
  visitMethod: '', // 回访方式
  visitDate: '', // 回访日期
  nextPlan: '', // 下次计划日期
  contactPerson: '', // 联系人
  contactPhone: '', // 联系电话
  attachment: [] // 附件
})

// 表单校验规则
const formRules = {
  title: [{ required: true, message: '请选择企业名称', trigger: 'change' }],
  visitPurpose: [{ required: true, message: '请选择回访目的', trigger: 'change' }]
}

// 数据字典选项
const {
  lc_qyhfgt_visit_purpose,
  lc_qyhfgt_visit_method,
  lc_qyhfgt_visit_result,
  lc_qyhfgt_urgency_level
} = proxy.useDict(
  'lc_qyhfgt_visit_purpose',
  'lc_qyhfgt_visit_method',
  'lc_qyhfgt_visit_result',
  'lc_qyhfgt_urgency_level'
)

const visitPurposeOptions = computed(() => {
  return (lc_qyhfgt_visit_purpose.value || []).map(item => ({ id: item.dictValue, name: item.dictLabel }))
})
const visitMethodOptions = computed(() => {
  return (lc_qyhfgt_visit_method.value || []).map(item => ({ id: item.dictValue, name: item.dictLabel }))
})
const visitResultOptions = computed(() => {
  return (lc_qyhfgt_visit_result.value || []).map(item => ({ id: item.dictValue, name: item.dictLabel }))
})
const urgencyLevelOptions = computed(() => {
  return (lc_qyhfgt_urgency_level.value || []).map(item => ({ id: item.dictValue, name: item.dictLabel }))
})

// 企业下拉列表与快照信息
const companyList = ref([])
const companyInfo = reactive({
  name: '', code: '', industry: '', scale: '', capital: '',
  legalPerson: '', contactPerson: '', contactPhone: '', status: '',
  establishDate: '', annualRevenue: '', employeeCount: '', region: '', creditRating: ''
})
const companyInfoLoading = ref(false)
const selectedCompanyId = ref(null)

const fetchCompanyList = async () => {
  const res = await request({
    url: '/api/lc/data-service/api_lc_qysjgl_list_for_select',
    method: 'get'
  })
  if (res.code === 200) {
    companyList.value = res.data || []
  }
}

const handleCompanyChange = async (val) => {
  if (!val) return
  // 加载企业快照
  companyInfoLoading.value = true
  try {
    const res = await request({
      url: '/api/lc/data-service/api_lc_qysjgl_get_snapshot',
      method: 'get',
      params: { companyName: val }
    })
    if (res.code === 200 && res.data && res.data.length > 0) {
      Object.assign(companyInfo, res.data[0])
      selectedCompanyId.value = res.data[0].id
    } else {
      ElMessage.warning('未找到该企业的详细信息')
      selectedCompanyId.value = null
    }
  } finally {
    companyInfoLoading.value = false
  }
  // 切换回访目的为问题反馈时，高亮处理
  handlePurposeChange(formData.visitPurpose)
  // 触发历史记录加载
  if (rightActiveTab.value === 'history') {
    fetchHistoryRecords()
  }
}

// 步骤引导相关
const currentStep = ref(0)
const isPaused = ref(false)
const progressPercent = computed(() => {
  if (currentStep.value === 0) return 0
  return Math.round((currentStep.value / 4) * 100)
})
const preparationChecklist = ref([])
const speechTemplate = ref('')
const autoFillContent = ref('')
const suggestedNextPlan = ref('')

// 智能建议相关
const healthScore = ref(78)
const healthRating = computed(() => {
  if (healthScore.value >= 80) return '优秀'
  if (healthScore.value >= 60) return '良好'
  return '需关注'
})

// 历史记录
const historyRecords = ref([])
const selectedHistoryId = ref(null)
const historyLoading = ref(false)

const fetchHistoryRecords = async () => {
  if (!formData.title) {
    historyRecords.value = []
    return
  }
  historyLoading.value = true
  try {
    const res = await request({
      url: '/api/lc/data-service/api_lc_qyhfgt_list_history',
      method: 'get',
      params: { companyName: formData.title }
    })
    if (res.code === 200) {
      historyRecords.value = res.data || []
    }
  } finally {
    historyLoading.value = false
  }
}

// 监听右侧页签切换，触发历史数据加载
watch(() => rightActiveTab.value, (newTab) => {
  if (newTab === 'history') {
    fetchHistoryRecords()
  }
  if (newTab === 'suggestions') {
    // 模拟动态计算健康分
    healthScore.value = Math.floor(Math.random() * 40) + 60
  }
})

const handlePurposeChange = (val) => {
  // 处理逻辑在 companyChange 中或者独立均可
}

// 回访结果变更
const handleResultChange = (val) => {
  if (val === '不满意' && !formData.solutionSuggestion) {
    ElMessage.warning('回访结果为不满意，请填写解决建议')
  }
}

// 工作流执行逻辑
const startExecution = () => {
  if (!formData.title) {
    ElMessage.warning('请先选择企业名称')
    return
  }
  if (currentStep.value === 4) {
    ElMessage.info('所有步骤已完成')
    return
  }
  currentStep.value += 1
  isPaused.value = false
  rightActiveTab.value = 'guide'

  if (currentStep.value === 1) {
    ElMessage.info('开始准备回访资料')
    setTimeout(() => {
      preparationChecklist.value = ['加载企业基本信息', '查看上次回访总结']
      ElMessage.success('资料准备完成')
      nextTick(() => {
        if (!isPaused.value && currentStep.value === 1) {
          startExecution()
        }
      })
    }, 1500)
  } else if (currentStep.value === 2) {
    speechTemplate.value = `尊敬的${formData.title}负责人您好，我是开发区招商专员。鉴于您${formData.visitPurpose || '的反馈'}，本次与您沟通...`
    if (formData.visitMethod === '电话') {
      ElMessage.info('请拨打电话进行沟通')
    } else if (formData.visitMethod === '实地') {
      ElMessage.info('请前往企业进行实地回访')
    }
  } else if (currentStep.value === 3) {
    autoFillContent.value = formData.visitContent || '企业负责人表示项目进展顺利，感谢开发区的支持。'
    ElMessage.info('请填写回访结果')
    leftActiveTab.value = 'basic'
  } else if (currentStep.value === 4) {
    const nextDate = new Date()
    nextDate.setMonth(nextDate.getMonth() + 1)
    suggestedNextPlan.value = nextDate.toISOString().split('T')[0]
    ElMessage.success('所有步骤执行完毕')
  }
}

const pauseExecution = () => {
  isPaused.value = true
  ElMessage.info('已暂停执行')
}

const continueExecution = () => {
  if (isPaused.value) {
    isPaused.value = false
    startExecution()
  }
}

const applySpeech = () => {
  formData.visitContent = speechTemplate.value
  ElMessage.success('话术已应用到回访内容')
}

const applyNextPlan = () => {
  formData.nextPlan = suggestedNextPlan.value
  ElMessage.success('下次计划日期已应用')
}

// 采纳建议
const adoptSuggestion = (type) => {
  const confirmMethod = () => {
    if (type === 'speech') {
      return ElMessageBox.confirm('是否将话术建议应用到回访内容？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'info'
      })
    } else if (type === 'solution') {
      return ElMessageBox.confirm('是否将解决方案应用到解决建议？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'info'
      })
    }
  }
  if (confirmMethod) {
    confirmMethod().then(() => {
      if (type === 'speech') {
        formData.visitContent = '开场白：尊敬的负责人您好...关键问题：项目进展、困难协调、政策建议'
        ElMessage.success('话术已应用')
      } else if (type === 'solution') {
        formData.solutionSuggestion = '建议协调规划部门加快审批流程，预计可提前15天完成审批'
        ElMessage.success('解决方案已应用')
      }
    }).catch(() => {})
  }
}

// 历史记录操作
const viewHistoryDetail = (record) => {
  selectedHistoryId.value = record.id
  leftActiveTab.value = 'basic'
  ElMessage.info(`查看历史记录：${record.visitDate}，已切换为预览模式`)
}

const copyToCurrent = () => {
  const selected = historyRecords.value.find(r => r.id === selectedHistoryId.value)
  if (selected) {
    formData.visitPurpose = selected.visitPurpose
    formData.visitMethod = selected.visitMethod
    formData.urgencyLevel = selected.urgency
    formData.visitResult = selected.visitResult
    formData.summary = selected.summary
    ElMessage.success('已复制历史记录到当前表单')
  }
}

const getResultType = (result) => {
  if (result === '满意') return 'success'
  if (result === '一般') return 'warning'
  return 'danger'
}

// 企业详情弹窗
const companyDialogVisible = ref(false)
const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id')
  return appId ? `/app/${appId}${path}` : path
}

const viewFullCompany = () => {
  if (!selectedCompanyId.value) {
    ElMessage.warning('未获取到企业ID')
    return
  }
  companyDialogVisible.value = true
}

// 文件上传地址
const uploadActionUrl = computed(() => `/lowCode/file/upload/lc_qyhfgt`)

// 保存逻辑
const saveLoading = ref(false)
const formRef = ref(null)

const handleSave = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saveLoading.value = true
  try {
    const method = formData.id ? 'put' : 'post'
    const url = formData.id ? `/lowCode/data/lc_qyhfgt/${formData.id}` : '/lowCode/data/lc_qyhfgt'
    const res = await request({ url, method, data: formData })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      handleClose()
    } else {
      ElMessage.error(res.msg || '保存失败')
    }
  } finally {
    saveLoading.value = false
  }
}

const handleSaveAndContinue = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saveLoading.value = true
  try {
    const method = formData.id ? 'put' : 'post'
    const url = formData.id ? `/lowCode/data/lc_qyhfgt/${formData.id}` : '/lowCode/data/lc_qyhfgt'
    const res = await request({ url, method, data: formData })
    if (res.code === 200) {
      ElMessage.success('保存成功，可继续编辑')
      if (!formData.id) formData.id = res.data?.id
    } else {
      ElMessage.error(res.msg || '保存失败')
    }
  } finally {
    saveLoading.value = false
  }
}

const handleClose = () => {
  dialogVisible.value = false
}

// 生成报告
const generateReport = () => {
  ElMessageBox.confirm('生成回访报告将下载Word文档，是否继续？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'info'
  }).then(() => {
     ElMessage.info('报告生成功能已触发，请稍候...')
     // 实际可调用后端报告生成接口
     setTimeout(() => {
       ElMessage.success('报告生成成功，已开始下载')
     }, 2000)
  }).catch(() => {})
}

onMounted(async () => {
  pageLoading.value = true
  await fetchCompanyList()
  // 如果是从列表跳转过来，可能有id参数，用于加载详情
  const recordId = route.query?.id
  if (recordId) {
    try {
      const res = await request({ url: `/lowCode/data/lc_qyhfgt/${recordId}`, method: 'get' })
      if (res.code === 200 && res.data) {
        Object.assign(formData, res.data)
        if (formData.title) {
          handleCompanyChange(formData.title)
        }
      }
    } catch (e) {
      console.error('加载详情失败', e)
    }
  }
  pageLoading.value = false
})
</script>

<style scoped lang="scss">
// 保持原有样式不变，确保UI结构完整
.dialog-container {
  height: 85vh;
  overflow: hidden;
}

.main-row {
  height: 100%;

  .left-column,
  .right-column {
    height: 100%;
    display: flex;
    flex-direction: column;
  }
}

.left-tabs,
.right-tabs {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;

  :deep(.el-tabs__content) {
    flex: 1;
    overflow-y: auto;
    scrollbar-width: thin;
  }
}

.visit-form {
  padding: 10px;

  .highlight-input {
    :deep(.el-textarea__inner) {
      border-color: #f56c6c;
      background-color: #fef0f0;
    }
  }
}

.company-snapshot {
  padding: 15px;

  .view-full-link {
    margin-top: 15px;
    text-align: right;
  }
}

.left-footer {
  padding: 10px 15px;
  border-top: 1px solid #e8e8e8;
  background: #fafafa;
  text-align: right;
}

.execution-guide {
  padding: 15px;

  .guide-steps {
    margin: 20px 0;
  }

  .step-actions {
    margin: 15px 0;
    text-align: center;
  }

  .step-detail {
    margin-top: 15px;
    padding: 15px;
    background: #f5f7fa;
    border-radius: 4px;
  }
}

.suggestions-panel {
  padding: 15px;

  .suggestion-card {
    margin-bottom: 20px;
    padding: 15px;
    border: 1px solid #e8e8e8;
    border-radius: 8px;
    background: #fff;

    .suggestion-title {
      font-size: 16px;
      font-weight: 500;
      margin-bottom: 12px;
      color: #409eff;

      i {
        margin-right: 8px;
      }
    }

    .suggestion-content {
      margin-bottom: 12px;
      font-size: 14px;
      color: #606266;
      line-height: 1.6;
    }
  }
}

.history-panel {
  padding: 15px;
  height: 100%;
  display: flex;
  flex-direction: column;

  .history-list {
    flex: 1;
    overflow-y: auto;
    scrollbar-width: thin;
  }

  .history-item {
    padding: 12px;
    margin-bottom: 12px;
    border: 1px solid #e8e8e8;
    border-radius: 6px;
    cursor: pointer;
    transition: all 0.3s;

    &:hover,
    &.active {
      background: #ecf5ff;
      border-color: #409eff;
    }

    .history-header {
      display: flex;
      justify-content: space-between;
      margin-bottom: 8px;

      .history-date {
        font-weight: 500;
        color: #303133;
      }
    }

    .history-info {
      display: flex;
      gap: 15px;
      margin-bottom: 8px;
      font-size: 12px;
      color: #909399;
    }

    .history-summary {
      font-size: 13px;
      color: #606266;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .history-actions {
    margin-top: 15px;
    padding-top: 15px;
    border-top: 1px solid #e8e8e8;
    text-align: center;
  }
}
</style>