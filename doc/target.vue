<template>
  <div class="questionnaire-design-page">
    <div class="design-layout">
      <div class="left-panel">
        <div class="search-area">
          <el-form :model="queryParams" label-width="80px" size="small">
            <el-form-item label="问卷名称">
              <el-input v-model="queryParams.name" placeholder="请输入问卷名称" clearable />
            </el-form-item>
            <el-form-item label="问卷状态">
              <el-select v-model="queryParams.status" placeholder="请选择" clearable>
                <el-option v-for="dict in statusOptions" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="创建日期">
              <el-date-picker v-model="queryParams.dateRange" type="daterange" range-separator="至"
                start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="small" @click="handleSearch">搜索</el-button>
              <el-button size="small" @click="handleReset">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <div class="questionnaire-list-header">
          <el-button type="primary" size="small" @click="addQuestionnaire">新增问卷</el-button>
        </div>
        <div class="questionnaire-list" v-loading="loadingList">
          <div v-for="item in questionnaireList" :key="item.id" class="list-item"
            :class="{ active: currentQuestionnaire && currentQuestionnaire.id === item.id }"
            @click="selectQuestionnaire(item)">
            <div class="item-name">{{ item.name }}</div>
            <div class="item-info">
              <DictTag :value="item.status" :options="statusOptions" />
              <span class="update-date">{{ item.update_date }}</span>
            </div>
            <div class="item-actions">
              <el-button link type="primary" size="small" @click.stop="editQuestionnaire(item)">编辑</el-button>
              <el-button link type="danger" size="small" @click.stop="deleteQuestionnaire(item)">删除</el-button>
            </div>
          </div>
          <Pagination :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize"
            @pagination="getList" />
        </div>
      </div>

      <div class="right-panel" v-if="currentQuestionnaire">
        <div class="toolbar">
          <el-button type="primary" size="small" @click="handleSave">保存</el-button>
          <el-button size="small" @click="handleEdit">修改</el-button>
          <el-button size="small" @click="handleCopy">复制</el-button>
          <el-button size="small" @click="handleDelete">删除</el-button>
          <el-button size="small" @click="handlePreview">预览</el-button>
          <el-button size="small" @click="handlePublish">发布</el-button>
          <el-button size="small" @click="handleStatistics">统计</el-button>
        </div>

        <el-tabs v-model="activeTab" @tab-click="handleTabClick">
          <el-tab-pane label="基本信息" name="basic">
            <div class="basic-form">
              <el-form :model="formData" label-width="120px" size="small" :disabled="!isEditMode">
                <el-row :gutter="20">
                  <el-col :span="12">
                    <el-form-item label="问卷名称" required>
                      <el-input v-model="formData.title" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="问卷编码">
                      <el-input v-model="formData.question_name" readonly />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="问卷类型">
                      <el-select v-model="formData.category_id" placeholder="请选择">
                        <el-option v-for="dict in questionnaireTypeOptions" :key="dict.value" :label="dict.label"
                          :value="dict.value" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="问卷状态">
                      <DictTag :value="formData.status" :options="statusOptions" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="24">
                    <el-form-item label="问卷描述">
                      <Editor v-model="formData.description" :disabled="!isEditMode" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="封面图片">
                      <ImageUpload v-model="formData.cover_img" :disabled="!isEditMode" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="图标">
                      <ImageUpload v-model="formData.icon" :disabled="!isEditMode" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="8">
                    <el-form-item label="浏览次数">
                      <el-input v-model="formData.view_cnt" readonly />
                    </el-form-item>
                  </el-col>
                  <el-col :span="8">
                    <el-form-item label="回答份数">
                      <el-input v-model="formData.response_cnt" readonly />
                    </el-form-item>
                  </el-col>
                  <el-col :span="8">
                    <el-form-item label="版本号">
                      <el-input v-model="formData.version" readonly />
                    </el-form-item>
                  </el-col>
                  <el-col :span="8">
                    <el-form-item label="创建日期">
                      <el-input v-model="formData.create_date" readonly />
                    </el-form-item>
                  </el-col>
                  <el-col :span="8">
                    <el-form-item label="更新日期">
                      <el-input v-model="formData.update_date" readonly />
                    </el-form-item>
                  </el-col>
                  <el-col :span="8">
                    <el-form-item label="问卷来源">
                      <DictTag :value="formData.source" :options="questionnaireSourceOptions" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="6">
                    <el-form-item label="排序号">
                      <el-input-number v-model="formData.sort_order" :disabled="!isEditMode" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="6">
                    <el-form-item label="是否置顶">
                      <el-switch v-model="formData.is_sticky" :disabled="!isEditMode" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="6">
                    <el-form-item label="是否匿名">
                      <el-switch v-model="formData.is_anonymous" :disabled="!isEditMode" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="6">
                    <el-form-item label="是否公开">
                      <el-switch v-model="formData.is_public" :disabled="!isEditMode" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="24">
                    <el-form-item label="标签">
                      <el-select v-model="formData.tags" multiple filterable allow-create default-first-option
                        placeholder="请选择或输入标签" :disabled="!isEditMode">
                        <el-option v-for="dict in tagOptions" :key="dict.value" :label="dict.label"
                          :value="dict.value" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <el-col :span="24">
                    <el-form-item label="题目分类">
                      <el-tree-select v-for="val in [formData.tmfl_ids]" :key="val" v-model="formData.tmfl_ids"
                        :data="categoryTree" check-strictly :props="{ label: 'name', value: 'id' }"
                        placeholder="请选择题目分类" :disabled="!isEditMode" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="24">
                    <el-form-item label="跳转逻辑">
                      <el-button type="text" @click="activeTab = 'logic'">查看跳转逻辑列表</el-button>
                    </el-form-item>
                  </el-col>
                  <el-col :span="24">
                    <el-form-item label="备注说明">
                      <el-input v-model="formData.summary" type="textarea" :rows="3" :disabled="!isEditMode" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="24">
                    <el-form-item label="附件资料">
                      <FileUpload v-model="formData.attachment" :disabled="!isEditMode" />
                    </el-form-item>
                  </el-col>
                </el-row>
              </el-form>
            </div>
          </el-tab-pane>

          <el-tab-pane label="试题管理" name="question">
            <div class="question-manage">
              <div class="big-question-area" v-loading="loadingBigQuestions">
                <div class="area-header">
                  <span><el-icon>
                      <List />
                    </el-icon> 大题列表</span>
                  <el-button type="primary" size="small" @click="addBigQuestion">新增大题</el-button>
                </div>
                <draggable v-model="bigQuestions" item-key="id" @end="handleBigQuestionDrag" class="big-question-list">
                  <template #item="{ element, index }">
                    <div class="big-question-item"
                      :class="{ active: currentBigQuestion && currentBigQuestion.id === element.id }"
                      @click="selectBigQuestion(element)">
                      <div class="item-header">
                        <el-icon>
                          <Rank />
                        </el-icon>
                        <span class="name">{{ element.title }}</span>
                        <div class="actions">
                          <el-button link type="primary" size="small"
                            @click.stop="editBigQuestion(element)">编辑</el-button>
                          <el-button link type="danger" size="small"
                            @click.stop="deleteBigQuestion(element)">删除</el-button>
                        </div>
                      </div>
                      <div class="description">{{ element.summary }}</div>
                    </div>
                  </template>
                </draggable>
              </div>
              <div class="question-area" v-loading="loadingQuestions">
                <div class="area-header">
                  <span><el-icon>
                      <EditPen />
                    </el-icon> 试题列表 (选中大题: {{ currentBigQuestion ? currentBigQuestion.title : '未选择' }})</span>
                  <el-button type="primary" size="small" @click="addQuestion"
                    :disabled="!currentBigQuestion">新增试题</el-button>
                </div>
                <draggable v-model="currentQuestions" item-key="id" @end="handleQuestionDrag" class="question-list">
                  <template #item="{ element, index }">
                    <div class="question-item">
                      <div class="question-header">
                        <el-icon>
                          <Rank />
                        </el-icon>
                        <span class="name">{{ element.title }}</span>
                        <div class="actions">
                          <el-button link type="primary" size="small" @click="editQuestion(element)">编辑</el-button>
                          <el-button link type="success" size="small" @click="copyQuestion(element)">复制</el-button>
                          <el-button link type="danger" size="small" @click="deleteQuestion(element)">删除</el-button>
                        </div>
                      </div>
                      <div class="question-info">
                        <DictTag :value="element.category_id" :options="questionTypeOptions" />
                        <span>分值: {{ element.score }}</span>
                        <span>排序: {{ element.sort_order }}</span>
                        <el-tag v-if="element.is_required === '1' || element.is_required === true" type="danger"
                          size="small">必答</el-tag>
                      </div>
                    </div>
                  </template>
                </draggable>
              </div>
            </div>
          </el-tab-pane>

          <el-tab-pane label="跳题逻辑" name="logic">
            <div class="logic-manage" v-loading="loadingLogic">
              <div class="logic-toolbar">
                <el-button type="primary" size="small" @click="addLogic">新增</el-button>
                <el-button type="danger" size="small" @click="batchDeleteLogic">批量删除</el-button>
              </div>
              <el-table :data="logicList" border stripe @selection-change="handleLogicSelectionChange">
                <el-table-column type="selection" width="55" />
                <el-table-column prop="title" label="规则名称" />
                <el-table-column prop="source_question_id" label="源题目" />
                <el-table-column prop="category_id" label="条件类型">
                  <template #default="{ row }">
                    <DictTag :value="row.category_id" :options="conditionTypeOptions" />
                  </template>
                </el-table-column>
                <el-table-column prop="condition_value" label="条件值" />
                <el-table-column prop="logic_type" label="逻辑类型">
                  <template #default="{ row }">
                    <DictTag :value="row.logic_type" :options="logicTypeOptions" />
                  </template>
                </el-table-column>
                <el-table-column prop="summary" label="备注" />
                <el-table-column label="操作" width="150">
                  <template #default="{ row }">
                    <el-button link type="primary" size="small" @click="editLogic(row)">编辑</el-button>
                    <el-button link type="danger" size="small" @click="deleteLogic(row)">删除</el-button>
                    <el-button link type="success" size="small" @click="copyLogic(row)">复制</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>

    <el-dialog v-model="questionnaireDialogVisible" :title="questionnaireDialogTitle" width="40%">
      <el-form :model="currentQuestionnaireForm" label-width="100px">
        <el-form-item label="问卷名称" required>
          <el-input v-model="currentQuestionnaireForm.title" />
        </el-form-item>
        <el-form-item label="问卷类型" required>
          <el-select v-model="currentQuestionnaireForm.category_id" placeholder="请选择">
            <el-option v-for="dict in questionnaireTypeOptions" :key="dict.value" :label="dict.label"
              :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="问卷状态" required>
          <el-select v-model="currentQuestionnaireForm.status">
            <el-option v-for="dict in statusOptions" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注说明">
          <el-input v-model="currentQuestionnaireForm.summary" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="questionnaireDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveQuestionnaire" :loading="submitLoading">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="questionDialogVisible" :title="questionDialogTitle" width="60%">
      <el-form :model="currentQuestion" label-width="120px" size="small">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="题目编码" required>
              <el-input v-model="currentQuestion.title" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="题型" required>
              <el-select v-model="currentQuestion.category_id" @change="handleQuestionTypeChange">
                <el-option v-for="dict in questionTypeOptions" :key="dict.value" :label="dict.label"
                  :value="dict.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="题目名称" required>
              <Editor v-model="currentQuestion.question_text" />
            </el-form-item>
          </el-col>
          <el-col :span="24"
            v-if="currentQuestion.category_id === 'single' || currentQuestion.category_id === 'multiple'">
            <el-form-item label="选项列表">
              <el-input v-model="currentQuestion.summary" type="textarea" :rows="3" placeholder="请输入选项，一行一个" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="正确答案">
              <el-input v-model="currentQuestion.correct_answer" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="分值">
              <el-input-number v-model="currentQuestion.score" :min="0" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序号">
              <el-input-number v-model="currentQuestion.sort_order" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否必答">
              <el-switch v-model="currentQuestion.is_required" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="最小长度">
              <el-input-number v-model="currentQuestion.min_length" :min="0" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="最大长度">
              <el-input-number v-model="currentQuestion.max_length" :min="0" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="提示文本">
              <el-input v-model="currentQuestion.placeholder" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="配图链接">
              <ImageUpload v-model="currentQuestion.image_url" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注说明">
              <el-input v-model="currentQuestion.remark" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="附件">
              <FileUpload v-model="currentQuestion.attachment" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="questionDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveQuestion" :loading="submitLoading">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="bigQuestionDialogVisible" :title="bigQuestionDialogTitle" width="40%">
      <el-form :model="currentBigQuestionForm" label-width="100px">
        <el-form-item label="分类名称" required>
          <el-input v-model="currentBigQuestionForm.title" />
        </el-form-item>
        <el-form-item label="分类编码">
          <el-input v-model="currentBigQuestionForm.category_code" />
        </el-form-item>
        <el-form-item label="分类描述">
          <el-input v-model="currentBigQuestionForm.summary" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="类别">
          <el-select v-model="currentBigQuestionForm.category_id">
            <el-option v-for="dict in categoryTypeOptions" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序号">
          <el-input-number v-model="currentBigQuestionForm.sort_order" />
        </el-form-item>
        <el-form-item label="附件">
          <FileUpload v-model="currentBigQuestionForm.attachment" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="bigQuestionDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveBigQuestion" :loading="submitLoading">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="logicDialogVisible" :title="logicDialogTitle" width="40%">
      <el-form :model="currentLogic" label-width="100px">
        <el-form-item label="规则名称" required>
          <el-input v-model="currentLogic.title" />
        </el-form-item>
        <el-form-item label="规则编码">
          <el-input v-model="currentLogic.rule_code" />
        </el-form-item>
        <el-form-item label="源题目" required>
          <el-select v-model="currentLogic.source_question_id" placeholder="请选择">
            <el-option v-for="q in allQuestions" :key="q.id" :label="q.title" :value="q.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="条件类型" required>
          <el-select v-model="currentLogic.category_id">
            <el-option v-for="dict in conditionTypeOptions" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="条件值" required>
          <el-input v-model="currentLogic.condition_value" />
        </el-form-item>
        <el-form-item label="逻辑类型" required>
          <el-select v-model="currentLogic.logic_type" @change="handleLogicTypeChange">
            <el-option v-for="dict in logicTypeOptions" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="附件">
          <FileUpload v-model="currentLogic.attachment" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="currentLogic.summary" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="排序号">
          <el-input-number v-model="currentLogic.sort_order" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="logicDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveLogic" :loading="submitLoading">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, getCurrentInstance } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { List, EditPen, Rank } from '@element-plus/icons-vue'
import draggable from 'vuedraggable'
import request from '@/utils/request'
import Pagination from "@/components/Pagination"
import DictTag from "@/components/DictTag"
import FileUpload from "@/components/FileUpload"
import ImageUpload from "@/components/ImageUpload"
import Editor from "@/components/Editor"
import useUserStore from '@/store/modules/user'

const { proxy } = getCurrentInstance()
const userStore = useUserStore()

// 查询参数
const queryParams = reactive({
  name: '',
  status: '',
  dateRange: [],
  pageNum: 1,
  pageSize: 10
})

const loadingList = ref(false)
const loadingBigQuestions = ref(false)
const loadingQuestions = ref(false)
const loadingLogic = ref(false)
const submitLoading = ref(false)

const total = ref(0)
const questionnaireList = ref([])
const currentQuestionnaire = ref(null)
const activeTab = ref('basic')
const isEditMode = ref(false)

// 通用树选型数据
const statusOptions = ref([])
const questionnaireTypeOptions = ref([])
const questionnaireSourceOptions = ref([])
const categoryTypeOptions = ref([])
const questionTypeOptions = ref([])
const conditionTypeOptions = ref([])
const logicTypeOptions = ref([])
const tagOptions = ref([])
const categoryTree = ref([])

// 获取树结构转换后的选型列表
const getTreeOptions = async (categoryType) => {
  try {
    const res = await request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType } })
    // 如果有根节点且包含 children，取其 children，否则平铺处理
    const data = (res.data && res.data.length > 0 && res.data[0].children) ? res.data[0].children : (res.data || [])
    return data.map(item => ({
      label: item.name,
      value: item.id || item.code // 兼容处理，优先取 ID
    }))
  } catch (err) {
    console.error(`加载分类树 ${categoryType} 失败:`, err)
    return []
  }
}

// 表单数据
const formData = reactive({
  title: '',
  summary: '',
  category_id: '',
  attachment: [],
  question_name: '',
  description: '',
  cover_img: '',
  icon: '',
  view_cnt: 0,
  response_cnt: 0,
  create_date: '',
  update_date: '',
  sort_order: 0,
  is_sticky: false,
  tags: [],
  status: 'draft',
  is_anonymous: false,
  version: '',
  source: 'new',
  is_public: true,
  tmfl_ids: null,
  tmtzlj_ids: null
})


// 试题管理数据
const bigQuestions = ref([])
const currentBigQuestion = ref(null)
const currentQuestions = ref([])
// 由于可能需要供跳转逻辑选择全部题目，这里假设大题内的 currentQuestions 暂时替代全集，
// 或单独加载所属问卷的全部题目（为简单起见复用 currentQuestions 或做相应拓展）。
const allQuestions = computed(() => currentQuestions.value)

// 跳转逻辑数据
const logicList = ref([])
const logicSelection = ref([])

// 弹窗控制
const questionnaireDialogVisible = ref(false)
const questionnaireDialogTitle = ref('')
const currentQuestionnaireForm = ref({})
const questionDialogVisible = ref(false)
const questionDialogTitle = ref('')
const currentQuestion = ref({})
const bigQuestionDialogVisible = ref(false)
const bigQuestionDialogTitle = ref('')
const currentBigQuestionForm = ref({})
const logicDialogVisible = ref(false)
const logicDialogTitle = ref('')
const currentLogic = ref({})

// 初始化所有选择类组件的数据
const initOptions = async () => {
  statusOptions.value = await getTreeOptions('lc_wjgl_status')
  questionnaireTypeOptions.value = await getTreeOptions('lc_wjgl_category_id')
  questionnaireSourceOptions.value = await getTreeOptions('lc_wjgl_source')
  categoryTypeOptions.value = await getTreeOptions('lc_tmfl_category_id')
  questionTypeOptions.value = await getTreeOptions('lc_tmgl_category_id')
  conditionTypeOptions.value = await getTreeOptions('lc_tmtzlj_category_id')
  logicTypeOptions.value = await getTreeOptions('lc_tmtzlj_logic_type')
  tagOptions.value = await getTreeOptions('lc_wjgl_tags')

  // 题目分类树（层级结构）
  const res = await request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType: 'lc_wjgl_tmfl_ids' } })
  categoryTree.value = (res.data && res.data.length > 0 && res.data[0].children) ? res.data[0].children : (res.data || [])
}

const getCategoryTree = async () => {
  await initOptions()
}

// 获取列表数据
const getList = async () => {
  loadingList.value = true
  try {
    const params = {
      name: queryParams.name || '',
      status: queryParams.status || '',
      startDate: queryParams.dateRange?.[0] || '',
      endDate: queryParams.dateRange?.[1] || '',
      _offset: (queryParams.pageNum - 1) * queryParams.pageSize,
      _limit: queryParams.pageSize
    }
    const res = await request({ url: `/api/lc/data-service/api_lc_wjgl_list_search`, method: 'post', data: params })
    questionnaireList.value = res.data || []

    const countRes = await request({ url: `/api/lc/data-service/api_lc_wjgl_count_search`, method: 'post', data: params })
    total.value = countRes.data?.[0]?.total || 0
  } finally {
    loadingList.value = false
  }
}

// 获取大题（题目分类）数据
const getBigQuestions = async (questionnaireId) => {
  loadingBigQuestions.value = true
  try {
    const res = await request({ url: `/api/lc/data-service/api_lc_tmfl_list_by_wj`, method: 'post', data: { questionnaireId } })
    bigQuestions.value = res.data || []
    if (bigQuestions.value.length > 0) {
      selectBigQuestion(bigQuestions.value[0])
    } else {
      currentBigQuestion.value = null
      currentQuestions.value = []
    }
  } finally {
    loadingBigQuestions.value = false
  }
}

// 获取大题（分类）下的题目
const getQuestions = async () => {
  if (!currentBigQuestion.value || !currentBigQuestion.value.tmgl_ids) {
    currentQuestions.value = []
    return
  }

  loadingQuestions.value = true
  try {
    const res = await request({
      url: `/api/lc/data-service/api_lc_tmgl_list_by_ids`,
      method: 'post',
      data: { ids: currentBigQuestion.value.tmgl_ids }
    })
    currentQuestions.value = (res.data || []).map(item => ({
      ...item,
      // summary 作为多行文本存储选项列表
      is_required: item.is_required === '1' || item.is_required === true,
      attachment: item.attachment ? item.attachment.split(',') : []
    }))
  } finally {
    loadingQuestions.value = false
  }
}

// 获取跳转逻辑列表
const getLogicList = async (questionnaireId) => {
  loadingLogic.value = true
  try {
    const res = await request({ url: `/api/lc/data-service/api_lc_tmtzlj_list_by_wj`, method: 'post', data: { questionnaireId } })
    logicList.value = res.data || []
  } finally {
    loadingLogic.value = false
  }
}
const selectQuestionnaire = async (item) => {
  currentQuestionnaire.value = item
  isEditMode.value = false

  // 查询详情补充 formData
  try {
    const res = await request({ url: `/lowCode/data/lc_wjgl/${item.id}`, method: 'get' })
    if (res.code === 200 && res.data) {
      Object.assign(formData, {
        title: res.data.title || '',
        question_name: res.data.question_name || '',
        category_id: res.data.category_id || '',
        status: res.data.status || 'draft',
        description: res.data.description || '',
        cover_img: res.data.cover_img || '',
        icon: res.data.icon || '',
        view_cnt: res.data.view_cnt || 0,
        response_cnt: res.data.response_cnt || 0,
        version: res.data.version || '',
        create_date: res.data.create_date || '',
        update_date: res.data.update_date || '',
        source: res.data.source || 'new',
        sort_order: res.data.sort_order || 0,
        is_sticky: res.data.is_sticky === '1',
        is_anonymous: res.data.is_anonymous === '1',
        is_public: res.data.is_public === '1',
        tags: res.data.tags ? res.data.tags.split(',') : [],
        tmfl_ids: res.data.tmfl_ids || null,
        summary: res.data.summary || '',
        attachment: res.data.attachment ? res.data.attachment.split(',') : []
      })
    }
  } catch (e) {
    console.error("加载问卷明细失败", e)
  }

  getBigQuestions(item.id)
  getLogicList(item.id)
}

const handleSearch = () => {
  queryParams.pageNum = 1
  getList()
}

const handleReset = () => {
  queryParams.name = ''
  queryParams.status = ''
  queryParams.dateRange = []
  handleSearch()
}

// 问卷新增、编辑、删除
const addQuestionnaire = () => {
  currentQuestionnaireForm.value = { id: null, title: '', category_id: 'satisfaction', status: 'draft', summary: '' }
  questionnaireDialogTitle.value = '新增问卷'
  questionnaireDialogVisible.value = true
}

const editQuestionnaire = (item) => {
  currentQuestionnaireForm.value = { ...item, title: item.name }
  questionnaireDialogTitle.value = '编辑问卷'
  questionnaireDialogVisible.value = true
}

const deleteQuestionnaire = (item) => {
  ElMessageBox.confirm(`确定删除问卷"${item.name}"吗？`, '提示', { type: 'warning' }).then(async () => {
    await request({ url: `/lowCode/data/lc_wjgl/${item.id}`, method: 'delete' })
    ElMessage.success('删除成功')
    if (currentQuestionnaire.value?.id === item.id) {
      currentQuestionnaire.value = null
    }
    getList()
  })
}

const saveQuestionnaire = async () => {
  submitLoading.value = true
  try {
    const payload = {
      title: currentQuestionnaireForm.value.title,
      category_id: currentQuestionnaireForm.value.category_id,
      status: currentQuestionnaireForm.value.status,
      summary: currentQuestionnaireForm.value.summary
    }
    if (currentQuestionnaireForm.value.id) {
      await request({ url: `/lowCode/data/lc_wjgl/${currentQuestionnaireForm.value.id}`, method: 'put', data: payload })
      ElMessage.success('编辑成功')
    } else {
      await request({ url: `/lowCode/data/lc_wjgl`, method: 'post', data: payload })
      ElMessage.success('新增成功')
    }
    questionnaireDialogVisible.value = false
    getList()
  } finally {
    submitLoading.value = false
  }
}

const handleSave = async () => {
  if (!currentQuestionnaire.value) return
  try {
    const payload = {
      title: formData.title,
      category_id: formData.category_id,
      status: formData.status,
      description: formData.description,
      cover_img: formData.cover_img,
      icon: formData.icon,
      sort_order: formData.sort_order,
      is_sticky: formData.is_sticky ? '1' : '0',
      is_anonymous: formData.is_anonymous ? '1' : '0',
      is_public: formData.is_public ? '1' : '0',
      tags: formData.tags.join(','),
      tmfl_ids: formData.tmfl_ids,
      summary: formData.summary,
      attachment: Array.isArray(formData.attachment) ? formData.attachment.join(',') : formData.attachment
    }
    await request({ url: `/lowCode/data/lc_wjgl/${currentQuestionnaire.value.id}`, method: 'put', data: payload })
    ElMessage.success('保存成功')
    isEditMode.value = false
    getList()
  } catch (err) {
    console.error(err)
    ElMessage.error('保存失败')
  }
}

const handleEdit = () => {
  isEditMode.value = true
  ElMessage.success('已进入编辑模式')
}

const handleCopy = async () => {
  try {
    const payload = {
      title: `${formData.title}(复制)`,
      category_id: formData.category_id,
      status: 'draft',
      summary: formData.summary,
      source: 'copy'
    }
    await request({ url: `/lowCode/data/lc_wjgl`, method: 'post', data: payload })
    ElMessage.success('复制成功')
    getList()
  } catch (err) {
    console.error(err)
  }
}

const handleDelete = () => {
  if (currentQuestionnaire.value) {
    deleteQuestionnaire(currentQuestionnaire.value)
  }
}

const handlePreview = () => {
  window.open(`/preview/${currentQuestionnaire.value.id}`, '_blank')
}

const handlePublish = async () => {
  if (currentQuestionnaire.value) {
    try {
      await request({ url: `/lowCode/data/lc_wjgl/${currentQuestionnaire.value.id}`, method: 'put', data: { status: 'published' } })
      formData.status = 'published'
      currentQuestionnaire.value.status = 'published'
      ElMessage.success('发布成功')
    } catch (err) {
      console.error(err)
    }
  }
}

const handleStatistics = () => {
  ElMessage.success('跳转至统计页面')
}

const handleTabClick = (tab) => {
}

// ---------------- 题目分类（大题）管理 ----------------
const selectBigQuestion = (item) => {
  currentBigQuestion.value = item
  getQuestions()
}

const addBigQuestion = () => {
  currentBigQuestionForm.value = { id: null, title: '', summary: '', sort_order: bigQuestions.value.length + 1 }
  bigQuestionDialogTitle.value = '新增大题'
  bigQuestionDialogVisible.value = true
}

const editBigQuestion = (item) => {
  currentBigQuestionForm.value = { ...item }
  bigQuestionDialogTitle.value = '编辑大题'
  bigQuestionDialogVisible.value = true
}

const saveBigQuestion = async () => {
  submitLoading.value = true
  try {
    const payload = {
      title: currentBigQuestionForm.value.title,
      summary: currentBigQuestionForm.value.summary,
      category_id: currentBigQuestionForm.value.category_id,
      category_code: currentBigQuestionForm.value.category_code,
      sort_order: currentBigQuestionForm.value.sort_order,
      attachment: Array.isArray(currentBigQuestionForm.value.attachment) ? currentBigQuestionForm.value.attachment.join(',') : currentBigQuestionForm.value.attachment,
      questionnaire_id: currentQuestionnaire.value.id
    }
    if (currentBigQuestionForm.value.id) {
      await request({ url: `/lowCode/data/lc_tmfl/${currentBigQuestionForm.value.id}`, method: 'put', data: payload })
      ElMessage.success('操作成功')
    } else {
      await request({ url: `/lowCode/data/lc_tmfl`, method: 'post', data: payload })
      ElMessage.success('操作成功')
    }
    bigQuestionDialogVisible.value = false
    getBigQuestions(currentQuestionnaire.value.id)
  } finally {
    submitLoading.value = false
  }
}

const deleteBigQuestion = (item) => {
  ElMessageBox.confirm('确定删除该大题吗？', '提示', { type: 'warning' }).then(async () => {
    await request({ url: `/lowCode/data/lc_tmfl/${item.id}`, method: 'delete' })
    ElMessage.success('删除成功')
    getBigQuestions(currentQuestionnaire.value.id)
  })
}

const handleBigQuestionDrag = () => {
  // 遍历 bigQuestions 并依次调接口更新排序（实际应有批量排序接口）
  ElMessage.success('大题排序已更新（需实现批量更新逻辑）')
}

// ---------------- 试题管理 ----------------
const addQuestion = () => {
  currentQuestion.value = { id: null, title: '', question_text: '', category_id: '', score: 0, sort_order: currentQuestions.value.length + 1, is_required: false, summary: '', correct_answer: '', min_length: 0, max_length: 0, placeholder: '', image_url: '', remark: '', attachment: [] }
  questionDialogTitle.value = '新增试题'
  questionDialogVisible.value = true
}

const editQuestion = (item) => {
  currentQuestion.value = { ...item, is_required: item.is_required === '1' || item.is_required === true }
  questionDialogTitle.value = '编辑试题'
  questionDialogVisible.value = true
}

const copyQuestion = async (item) => {
  const payload = {
    title: `${item.title}_copy`,
    category_id: item.category_id,
    question_text: `${item.question_text}(复制)`,
    summary: item.summary,
    score: item.score,
    sort_order: currentQuestions.value.length + 1,
    correct_answer: item.correct_answer,
    is_required: item.is_required,
    placeholder: item.placeholder,
    min_length: item.min_length,
    max_length: item.max_length,
    image_url: item.image_url,
    remark: item.remark,
    attachment: Array.isArray(item.attachment) ? item.attachment.join(',') : item.attachment
  }
  const res = await request({ url: `/lowCode/data/lc_tmgl`, method: 'post', data: payload })
  const newId = res.data.id || res.data
  const newIds = currentBigQuestion.value.tmgl_ids ? `${currentBigQuestion.value.tmgl_ids},${newId}` : `${newId}`
  await request({ url: `/lowCode/data/lc_tmfl/${currentBigQuestion.value.id}`, method: 'put', data: { tmgl_ids: newIds } })
  // 重新赋值同步本地状态
  currentBigQuestion.value.tmgl_ids = newIds
  ElMessage.success('复制成功')
  getQuestions()
}

const deleteQuestion = (item) => {
  ElMessageBox.confirm('确定删除该试题吗？', '提示', { type: 'warning' }).then(async () => {
    await request({ url: `/lowCode/data/lc_tmgl/${item.id}`, method: 'delete' })

    // 从大题的列表中剥离该ID
    let qIds = currentBigQuestion.value.tmgl_ids.split(',')
    qIds = qIds.filter(id => String(id) !== String(item.id))
    const newIds = qIds.join(',')
    await request({ url: `/lowCode/data/lc_tmfl/${currentBigQuestion.value.id}`, method: 'put', data: { tmgl_ids: newIds } })
    currentBigQuestion.value.tmgl_ids = newIds

    ElMessage.success('删除成功')
    getQuestions()
  })
}

const saveQuestion = async () => {
  submitLoading.value = true
  try {
    const payload = {
      title: currentQuestion.value.title,
      category_id: currentQuestion.value.category_id,
      question_text: currentQuestion.value.question_text,
      summary: currentQuestion.value.summary,
      correct_answer: currentQuestion.value.correct_answer,
      score: currentQuestion.value.score,
      sort_order: currentQuestion.value.sort_order,
      is_required: currentQuestion.value.is_required ? '1' : '0',
      placeholder: currentQuestion.value.placeholder,
      min_length: currentQuestion.value.min_length,
      max_length: currentQuestion.value.max_length,
      image_url: currentQuestion.value.image_url,
      remark: currentQuestion.value.remark,
      attachment: Array.isArray(currentQuestion.value.attachment) ? currentQuestion.value.attachment.join(',') : currentQuestion.value.attachment
    }

    if (currentQuestion.value.id) {
      await request({ url: `/lowCode/data/lc_tmgl/${currentQuestion.value.id}`, method: 'put', data: payload })
      ElMessage.success('操作成功')
    } else {
      const res = await request({ url: `/lowCode/data/lc_tmgl`, method: 'post', data: payload })
      const newId = res.data.id || res.data
      const newIds = currentBigQuestion.value.tmgl_ids ? `${currentBigQuestion.value.tmgl_ids},${newId}` : `${newId}`
      await request({ url: `/lowCode/data/lc_tmfl/${currentBigQuestion.value.id}`, method: 'put', data: { tmgl_ids: newIds } })
      // 重新赋值给当前选中的大题对象，确保本地状态同步
      currentBigQuestion.value.tmgl_ids = newIds
      ElMessage.success('操作成功')
    }
    questionDialogVisible.value = false
    getQuestions()
  } finally {
    submitLoading.value = false
  }
}

const handleQuestionDrag = () => {
  ElMessage.success('题目排序更新')
}

const handleQuestionTypeChange = () => {
}

const addOption = () => {
}

const removeOption = (index) => {
}

// ---------------- 跳转逻辑管理 ----------------
const addLogic = () => {
  currentLogic.value = { id: null, title: '', summary: '', category_id: 'equal', attachment: [], rule_code: '', source_question_id: null, questionnaire_id: currentQuestionnaire.value.id, condition_value: '', logic_type: 'jump', sort_order: logicList.value.length + 1 }
  logicDialogTitle.value = '新增跳转逻辑'
  logicDialogVisible.value = true
}

const editLogic = (item) => {
  currentLogic.value = { ...item }
  logicDialogTitle.value = '编辑跳转逻辑'
  logicDialogVisible.value = true
}

const copyLogic = async (item) => {
  const payload = {
    title: `${item.title}(复制)`,
    summary: item.summary,
    category_id: item.category_id,
    attachment: Array.isArray(item.attachment) ? item.attachment.join(',') : item.attachment,
    rule_code: `${item.rule_code}_copy`,
    source_question_id: item.source_question_id,
    questionnaire_id: currentQuestionnaire.value.id,
    condition_value: item.condition_value,
    logic_type: item.logic_type,
    sort_order: logicList.value.length + 1
  }
  await request({ url: `/lowCode/data/lc_tmtzlj`, method: 'post', data: payload })
  ElMessage.success('复制成功')
  getLogicList(currentQuestionnaire.value.id)
}

const deleteLogic = (item) => {
  ElMessageBox.confirm('确定删除该跳转逻辑吗？', '提示', { type: 'warning' }).then(async () => {
    await request({ url: `/lowCode/data/lc_tmtzlj/${item.id}`, method: 'delete' })
    ElMessage.success('删除成功')
    getLogicList(currentQuestionnaire.value.id)
  })
}

const handleLogicSelectionChange = (selection) => {
  logicSelection.value = selection
}

const batchDeleteLogic = () => {
  if (logicSelection.value.length === 0) {
    ElMessage.warning('请先选择要删除的数据')
    return
  }
  const ids = logicSelection.value.map(item => item.id).join(',')
  ElMessageBox.confirm('确定批量删除所选逻辑吗？', '提示', { type: 'warning' }).then(async () => {
    await request({ url: `/lowCode/data/lc_tmtzlj/${ids}`, method: 'delete' })
    ElMessage.success('批量删除成功')
    getLogicList(currentQuestionnaire.value.id)
  })
}

const saveLogic = async () => {
  submitLoading.value = true
  try {
    const payload = {
      title: currentLogic.value.title,
      summary: currentLogic.value.summary,
      category_id: currentLogic.value.category_id,
      attachment: Array.isArray(currentLogic.value.attachment) ? currentLogic.value.attachment.join(',') : currentLogic.value.attachment,
      rule_code: currentLogic.value.rule_code,
      source_question_id: currentLogic.value.source_question_id,
      questionnaire_id: currentQuestionnaire.value.id,
      condition_value: currentLogic.value.condition_value,
      logic_type: currentLogic.value.logic_type,
      sort_order: currentLogic.value.sort_order
    }

    if (currentLogic.value.id) {
      await request({ url: `/lowCode/data/lc_tmtzlj/${currentLogic.value.id}`, method: 'put', data: payload })
      ElMessage.success('操作成功')
    } else {
      await request({ url: `/lowCode/data/lc_tmtzlj`, method: 'post', data: payload })
      ElMessage.success('操作成功')
    }
    logicDialogVisible.value = false
    getLogicList(currentQuestionnaire.value.id)
  } finally {
    submitLoading.value = false
  }
}

const handleLogicTypeChange = () => {
}

onMounted(() => {
  getCategoryTree()
  getList().then(() => {
    if (questionnaireList.value.length > 0) {
      selectQuestionnaire(questionnaireList.value[0])
    }
  })
})
</script>

<style scoped>
.questionnaire-design-page {
  height: 100%;
  overflow: hidden;
}

.design-layout {
  display: flex;
  height: 100%;
  gap: 20px;
}

.left-panel {
  width: 25%;
  background: #fff;
  border-radius: 8px;
  padding: 15px;
  overflow-y: auto;
  scrollbar-width: thin;
}

.search-area {
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px solid #eee;
}

.questionnaire-list-header {
  margin-bottom: 15px;
  text-align: right;
}

.questionnaire-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.list-item {
  padding: 12px;
  border-radius: 6px;
  background: #f5f7fa;
  cursor: pointer;
  transition: all 0.3s;
  position: relative;
}

.list-item:hover,
.list-item.active {
  background: #ecf5ff;
  border-left: 3px solid #409eff;
}

.item-name {
  font-size: 14px;
  font-weight: 500;
  margin-bottom: 8px;
  padding-right: 60px;
}

.item-info {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #909399;
}

.item-actions {
  position: absolute;
  top: 12px;
  right: 12px;
  display: none;
  gap: 5px;
}

.list-item:hover .item-actions {
  display: flex;
}

.right-panel {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  padding: 15px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px solid #eee;
}

.basic-form {
  overflow-y: auto;
  scrollbar-width: thin;
  max-height: calc(100vh - 200px);
}

.question-manage {
  display: flex;
  gap: 20px;
  height: 100%;
}

.big-question-area {
  width: 30%;
  border-right: 1px solid #eee;
  padding-right: 15px;
  overflow-y: auto;
  scrollbar-width: thin;
}

.question-area {
  flex: 1;
  overflow-y: auto;
  scrollbar-width: thin;
}

.area-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
  padding: 10px;
  background: linear-gradient(135deg, #f5f7fa 0%, #e9ecef 100%);
  border-radius: 6px;
}

.big-question-list,
.question-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.big-question-item,
.question-item {
  padding: 12px;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.3s;
}

.big-question-item:hover,
.question-item:hover {
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
}

.big-question-item.active {
  border-color: #409eff;
  background: #ecf5ff;
}

.item-header,
.question-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.name {
  flex: 1;
  font-weight: 500;
}

.actions {
  display: flex;
  gap: 5px;
}

.description {
  font-size: 12px;
  color: #909399;
  margin-left: 26px;
}

.question-info {
  display: flex;
  gap: 15px;
  font-size: 12px;
  color: #606266;
  margin-left: 26px;
}

.logic-manage {
  overflow-y: auto;
  scrollbar-width: thin;
  max-height: calc(100vh - 200px);
}

.logic-toolbar {
  margin-bottom: 15px;
}

.option-item {
  display: flex;
  gap: 10px;
  margin-bottom: 10px;
  align-items: center;
}
</style>