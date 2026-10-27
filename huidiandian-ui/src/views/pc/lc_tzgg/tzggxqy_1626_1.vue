<template>
  <div class="tzggxqy-container">
    <el-tabs v-model="activeTab" :class="{ 'no-tabs-header': !showViewTabs }" class="tzgg-tabs">
      <!-- 基础信息 tab：表单内容 -->
      <el-tab-pane label="基础信息" name="basic">
        <el-form ref="formRef" :model="form" :rules="rules" label-width="120px" :disabled="isReadOnly">
          <!-- 基本信息分组 -->
          <el-card class="group-card" shadow="never">
            <template #header>
              <span class="group-title">基本信息</span>
            </template>
            <el-row :gutter="24">
              <el-col :span="16">
                <el-form-item label="公告标题" prop="title">
                  <el-input v-model="form.title" placeholder="请输入公告标题" maxlength="200" show-word-limit />
                </el-form-item>
                <el-form-item label="公告文号" prop="notice_code">
                  <el-input v-model="form.notice_code" placeholder="请输入公告文号" maxlength="100" />
                </el-form-item>
                <el-form-item label="公告类别" prop="category_id">
                  <el-select v-model="form.category_id" placeholder="请选择公告类别" style="width: 100%">
                    <el-option v-for="item in categoryOptions" :key="item.id" :label="item.label" :value="item.id" />
                  </el-select>
                </el-form-item>
                <el-form-item label="紧急程度" prop="urgency">
                  <el-select v-model="form.urgency" placeholder="请选择紧急程度" clearable style="width: 100%">
                    <el-option v-for="item in urgencyOptions" :key="item.id" :label="item.label" :value="item.id" />
                  </el-select>
                </el-form-item>
                <el-form-item label="发布范围" prop="publish_scope">
                  <el-select v-model="form.publish_scope" placeholder="请选择发布范围" style="width: 100%">
                    <el-option v-for="item in publishScopeOptions" :key="item.id" :label="item.label" :value="item.id" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="封面图片" prop="cover_image" label-width="80px">
                  <el-upload
                    v-model:file-list="coverFileList"
                    :action="uploadAction"
                    :headers="uploadHeaders"
                    list-type="picture-card"
                    :limit="1"
                    accept="image/*"
                    :disabled="isReadOnly"
                    :on-success="onCoverSuccess"
                    :on-remove="onCoverRemove"
                    :on-preview="onCoverPreview"
                  >
                    <el-icon><Plus /></el-icon>
                  </el-upload>
                </el-form-item>
              </el-col>
            </el-row>
          </el-card>

          <!-- 发布与审核信息分组 -->
          <el-card class="group-card" shadow="never">
            <template #header>
              <span class="group-title">发布与审核信息</span>
            </template>
            <el-row :gutter="24">
              <el-col :span="12">
                <el-form-item label="来源部门" prop="source_dept">
                  <el-tree-select
                    v-model="form.source_dept"
                    :data="deptTreeOptions"
                    :props="{ label: 'label', value: 'id', children: 'children' }"
                    check-strictly
                    :render-after-expand="false"
                    placeholder="请选择来源部门"
                    clearable
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="发布人" prop="publisher">
                  <el-input v-model="publisherName" placeholder="请选择发布人" readonly @click="openUserDialog">
                    <template #append>
                      <el-button :disabled="isReadOnly" @click="openUserDialog">选择</el-button>
                    </template>
                  </el-input>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="是否置顶" prop="is_top">
                  <el-switch v-model="form.is_top" active-value="1" inactive-value="0" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="是否弹窗" prop="is_popup">
                  <el-switch v-model="form.is_popup" active-value="1" inactive-value="0" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="有效期" prop="valid_period">
                  <el-date-picker
                    v-model="form.valid_period"
                    type="datetime"
                    value-format="YYYY-MM-DD HH:mm:ss"
                    placeholder="请选择有效期"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="数据审核状态" prop="audit_status">
                  <el-input :model-value="auditStatusText" disabled />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="24">
              <el-col :span="8">
                <el-form-item label="创建者">
                  <el-input :model-value="creatorName" disabled />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="创建者所在部门">
                  <el-input :model-value="deptName" disabled />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="创建者所在单位">
                  <el-input :model-value="unitName" disabled />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="24">
              <el-col :span="8">
                <el-form-item label="创建时间">
                  <el-input :model-value="form.create_time" disabled />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="修改时间">
                  <el-input :model-value="form.update_time" disabled />
                </el-form-item>
              </el-col>
            </el-row>
          </el-card>

          <!-- 正文内容与附件分组 -->
          <el-card class="group-card" shadow="never">
            <template #header>
              <span class="group-title">正文内容与附件</span>
            </template>
            <el-form-item label="摘要" prop="summary">
              <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="请输入摘要" maxlength="500" show-word-limit />
            </el-form-item>
            <el-form-item label="正文内容" prop="notice_content">
              <div v-if="isReadOnly" class="editor-content editor-view" v-html="form.notice_content"></div>
              <div v-else class="rich-editor">
                <div class="editor-toolbar">
                  <el-button size="small" @click.prevent="exec('bold')">加粗</el-button>
                  <el-button size="small" @click.prevent="exec('italic')">斜体</el-button>
                  <el-button size="small" @click.prevent="exec('underline')">下划线</el-button>
                  <el-button size="small" @click.prevent="exec('insertUnorderedList')">无序列表</el-button>
                  <el-button size="small" @click.prevent="exec('insertOrderedList')">有序列表</el-button>
                  <el-button size="small" @click.prevent="exec('formatBlock', 'H3')">标题</el-button>
                  <el-button size="small" @click.prevent="insertImage">插入图片</el-button>
                  <el-button size="small" @click.prevent="insertLink">插入链接</el-button>
                  <el-button size="small" @click.prevent="insertVideo">插入视频</el-button>
                  <el-button size="small" @click.prevent="exec('removeFormat')">清除格式</el-button>
                </div>
                <div ref="editorRef" class="editor-content" contenteditable="true" @input="onEditorInput"></div>
              </div>
            </el-form-item>
            <el-form-item label="附件" prop="attachment">
              <el-upload
                v-model:file-list="attachmentFileList"
                :action="uploadAction"
                :headers="uploadHeaders"
                multiple
                :disabled="isReadOnly"
                :on-success="onAttachmentSuccess"
                :on-remove="onAttachmentRemove"
                :on-preview="onAttachmentPreview"
              >
                <el-button type="primary" :disabled="isReadOnly">
                  <el-icon style="margin-right: 4px"><Plus /></el-icon>上传附件
                </el-button>
              </el-upload>
            </el-form-item>
          </el-card>
        </el-form>
      </el-tab-pane>

      <!-- 审核记录 tab -->
      <el-tab-pane v-if="showViewTabs" label="审核记录" name="audit" lazy>
        <LcAuditRecord :instance-id="instanceId" />
      </el-tab-pane>

      <!-- 流程图 tab -->
      <el-tab-pane v-if="showViewTabs" label="流程图" name="flow" lazy>
        <LcFlowChart :instance-id="instanceId" />
      </el-tab-pane>
    </el-tabs>

    <!-- 审批面板（查看态/审核态且当前用户有待办时） -->
    <el-card v-if="isReadOnly && taskId" class="group-card" shadow="never">
      <template #header>
        <span class="group-title">审批处理</span>
      </template>
      <el-form label-width="80px">
        <el-form-item label="审批意见">
          <el-input v-model="auditMessage" type="textarea" :rows="3" placeholder="请输入审批意见" />
        </el-form-item>
      </el-form>
      <div class="audit-actions">
        <el-button type="danger" :loading="auditLoading" @click="handleReject">驳回</el-button>
        <el-button type="success" :loading="auditLoading" @click="handleApprove">审批通过</el-button>
      </div>
    </el-card>

    <!-- 底部操作栏 -->
    <div class="footer-actions">
      <template v-if="isView">
        <el-button v-if="canSubmit" type="primary" :loading="submitLoading" @click="handleSubmitReview">提交审核</el-button>
        <el-button v-if="canEdit" @click="handleEdit">修改</el-button>
      </template>
      <template v-else-if="!isReadOnly">
        <el-button type="primary" :loading="saveLoading" @click="onSave(false)">保存</el-button>
        <el-button type="success" :loading="submitLoading" @click="onSave(true)">提交</el-button>
      </template>
    </div>

    <!-- 发布人选择弹窗 -->
    <el-dialog v-model="userDialogVisible" title="选择发布人" width="640px" append-to-body>
      <div class="user-dialog-search">
        <el-input v-model="userQuery.userName" placeholder="请输入用户名或昵称搜索" clearable @keyup.enter="loadUserList" style="width: 260px" />
        <el-button type="primary" @click="loadUserList">搜索</el-button>
      </div>
      <el-table :data="userList" highlight-current-row height="360" @row-click="selectUser">
        <el-table-column prop="nickName" label="昵称" min-width="120" />
        <el-table-column prop="userName" label="用户名" min-width="120" />
        <el-table-column label="部门" min-width="140">
          <template #default="scope">
            <span>{{ scope.row.dept ? scope.row.dept.deptName : '' }}</span>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <!-- 封面预览弹窗 -->
    <el-dialog v-model="previewVisible" title="封面图片预览" width="520px" append-to-body>
      <div style="text-align: center">
        <img :src="previewUrl" style="max-width: 100%" alt="封面图片" />
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import request from '@/utils/request'

const TABLE_NAME = 'lc_tzgg'
// 模型 ID（工作流提交/审批必填），来自元数据 model_id
const MODEL_ID = '349147784772980736'
const DATA_DETAIL_PATH = '/dynamic/lc_tzgg/tzggxqy_1626_1'

const props = defineProps({
  id: { type: [String, Number], default: '' },
  mode: { type: String, default: '' }
})

const route = useRoute()
const router = useRouter()

// 记录 ID 与页面模式（优先取路由参数，其次取 props）
const recordId = ref(String(route.query.id || props.id || ''))
const pageMode = ref(String(route.query.mode || props.mode || ''))
const isView = computed(() => pageMode.value === 'view')
const isAudit = computed(() => pageMode.value === 'audit')
// 查看态 / 审核态均为只读
const isReadOnly = computed(() => isView.value || isAudit.value)
const isEdit = computed(() => !!recordId.value && !isReadOnly.value)

// 上传配置
const baseApi = window.__HC_BASE_API__ || ''
const uploadAction = baseApi + '/lowCode/file/upload/' + TABLE_NAME
const uploadHeaders = { 'X-App-Id': sessionStorage.getItem('App-Id') || '' }

// 表单
const formRef = ref(null)
const form = reactive({
  id: '',
  title: '',
  notice_code: '',
  category_id: '',
  urgency: '',
  publish_scope: '',
  cover_image: '',
  source_dept: '',
  publisher: '',
  is_top: '0',
  is_popup: '0',
  valid_period: '',
  audit_status: '0',
  user_id: '',
  dept_id: '',
  unit_id: '',
  create_time: '',
  update_time: '',
  summary: '',
  notice_content: '',
  attachment: ''
})

const rules = {
  title: [{ required: true, message: '请输入公告标题', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择公告类别', trigger: 'change' }]
}

// 字典选项
const categoryOptions = ref([])
const urgencyOptions = ref([])
const publishScopeOptions = ref([])

const loadDict = async (categoryType, optionsRef) => {
  const res = await request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType } })
  if (res.code === 200) {
    const data = res.data || []
    optionsRef.value = (data[0] && data[0].children) ? data[0].children : data
  }
}

// 部门树
const deptTreeOptions = ref([])
const normalizeDeptTree = (nodes) => {
  if (!Array.isArray(nodes)) return []
  return nodes.map(n => ({
    id: String(n.id !== undefined ? n.id : n.deptId),
    label: n.label !== undefined ? n.label : n.deptName,
    children: n.children ? normalizeDeptTree(n.children) : []
  }))
}
const loadDeptTree = async () => {
  const res = await request({ url: '/system/dept/tree/list', method: 'get' })
  if (res.code === 200) {
    deptTreeOptions.value = normalizeDeptTree(res.data || [])
  }
}

// 在部门树中按 id 查找节点名称（用于创建者所在部门/单位只读展示）
const findDeptName = (nodes, id) => {
  if (!nodes || !Array.isArray(nodes) || id === null || id === undefined || id === '') return ''
  for (const n of nodes) {
    if (String(n.id) === String(id)) return n.label
    const found = findDeptName(n.children, id)
    if (found) return found
  }
  return ''
}
const deptName = computed(() => findDeptName(deptTreeOptions.value, form.dept_id))
const unitName = computed(() => findDeptName(deptTreeOptions.value, form.unit_id))

// 发布人
const publisherName = ref('')
const creatorName = ref('')
const userDialogVisible = ref(false)
const userList = ref([])
const userQuery = reactive({ pageNum: 1, pageSize: 50, userName: '' })

const resolveUserName = async (userId) => {
  if (!userId) return ''
  try {
    const res = await request({ url: '/system/user/' + userId, method: 'get' })
    if (res.code === 200 && res.data) {
      return res.data.nickName || res.data.userName || ''
    }
  } catch (e) {
    return ''
  }
  return ''
}

const loadUserList = async () => {
  const res = await request({ url: '/system/user/list', method: 'get', params: userQuery })
  if (res.code === 200) {
    userList.value = res.rows || []
  }
}

const openUserDialog = () => {
  if (isReadOnly.value) return
  userQuery.userName = ''
  userDialogVisible.value = true
  loadUserList()
}

const selectUser = (row) => {
  form.publisher = row.userId || ''
  publisherName.value = row.nickName || row.userName || ''
  userDialogVisible.value = false
}

// 封面图片
const coverFileList = ref([])
const previewVisible = ref(false)
const previewUrl = ref('')

const onCoverSuccess = (response, uploadFile) => {
  const url = extractUrl(response)
  if (url) {
    uploadFile.url = url
    form.cover_image = url
  } else {
    ElMessage.error('封面上传失败')
  }
}
const onCoverRemove = () => {
  form.cover_image = ''
}
const onCoverPreview = (uploadFile) => {
  previewUrl.value = uploadFile.url || form.cover_image || ''
  previewVisible.value = true
}

// 附件
const attachmentFileList = ref([])

const onAttachmentSuccess = (response, uploadFile) => {
  const url = extractUrl(response)
  if (url) {
    uploadFile.url = url
    syncAttachment()
  } else {
    ElMessage.error('附件上传失败')
  }
}
const onAttachmentRemove = () => {
  syncAttachment()
}
const onAttachmentPreview = (uploadFile) => {
  const url = uploadFile.url || ''
  if (url) {
    window.open(url, '_blank')
  }
}
const syncAttachment = () => {
  form.attachment = attachmentFileList.value.length ? JSON.stringify(attachmentFileList.value) : ''
}

// 上传响应 URL 提取
const extractUrl = (res) => {
  if (!res) return ''
  if (typeof res === 'string') return res
  if (res.url) return res.url
  if (res.fileUrl) return res.fileUrl
  if (res.data) {
    if (typeof res.data === 'string') return res.data
    if (res.data.url) return res.data.url
    if (res.data.fileUrl) return res.data.fileUrl
  }
  return ''
}

// 数据审核状态文本映射（工作流语义：0待提交 / 1审核中 / 2已通过 / 3已驳回）
const auditStatusMap = { '0': '待提交', '1': '审核中', '2': '已通过', '3': '已驳回' }
const auditStatusText = computed(() => auditStatusMap[form.audit_status] || form.audit_status || '')

// 富文本编辑器
const editorRef = ref(null)

const exec = (command, value) => {
  if (!editorRef.value) return
  editorRef.value.focus()
  document.execCommand(command, false, value || null)
  onEditorInput()
}

const onEditorInput = () => {
  if (editorRef.value) {
    form.notice_content = editorRef.value.innerHTML || ''
  }
}

const insertImage = async () => {
  try {
    const { value } = await ElMessageBox.prompt('请输入图片链接地址', '插入图片', {
      inputValue: 'https://'
    })
    if (value && value.indexOf('http') === 0) exec('insertImage', value)
  } catch (e) {
    // 用户取消
  }
}

const insertLink = async () => {
  try {
    const { value } = await ElMessageBox.prompt('请输入链接地址', '插入链接', {
      inputValue: 'https://'
    })
    if (value && value.indexOf('http') === 0) exec('createLink', value)
  } catch (e) {
    // 用户取消
  }
}

const insertVideo = async () => {
  try {
    const { value } = await ElMessageBox.prompt('请输入视频链接地址', '插入视频', {
      inputValue: 'https://'
    })
    if (value) {
      const html = '<video src="' + value + '" controls style="max-width: 100%"></video>'
      exec('insertHTML', html)
    }
  } catch (e) {
    // 用户取消
  }
}

// 工作流（Warm-Flow 审批流）
const isWorkflowEnabled = true
const activeTab = ref('basic')
const instanceId = ref('')
const taskId = ref('')
const auditMessage = ref('')
const auditLoading = ref(false)

// 查看态 / 审核态且有记录时展示「基础信息 / 审核记录 / 流程图」Tabs
const showViewTabs = computed(() => isReadOnly.value && !!recordId.value && isWorkflowEnabled)

// 待提交（0 或空）时可提交审核；审核中（1）不可修改
const canSubmit = computed(() => !form.audit_status || form.audit_status === '0')
const canEdit = computed(() => form.audit_status !== '1')

const loadInstanceId = async () => {
  try {
    const res = await request({ url: '/api/lc/flow/instanceId', method: 'get', params: { tableName: TABLE_NAME, recordId: recordId.value } })
    if (res.code === 200) {
      instanceId.value = res.data === null || res.data === undefined ? '' : String(res.data)
    }
  } catch (e) {
    instanceId.value = ''
  }
}

const loadTodo = async () => {
  try {
    const res = await request({ url: '/flow/execute/toDoPage', method: 'get', params: { pageNum: 1, pageSize: 999 } })
    if (res.code === 200) {
      const rows = res.rows || []
      const businessId = MODEL_ID + ':' + recordId.value
      const todo = rows.find(r => (r.businessId || r.business_id || '') === businessId)
      taskId.value = todo ? (todo.taskId || todo.task_id || '') : ''
    }
  } catch (e) {
    taskId.value = ''
  }
}

const handleSubmitReview = async () => {
  submitLoading.value = true
  try {
    const res = await request({ url: '/api/lc/flow/submit', method: 'post', data: { modelId: MODEL_ID, recordId: recordId.value } })
    if (res.code === 200) {
      ElMessage.success('提交审核成功')
      await loadDetail()
      await loadInstanceId()
      await loadTodo()
    } else {
      ElMessage.error(res.msg || '提交审核失败')
    }
  } finally {
    submitLoading.value = false
  }
}

const handleApprove = async () => {
  auditLoading.value = true
  try {
    const res = await request({ url: '/api/lc/flow/approve', method: 'post', data: { taskId: taskId.value, modelId: MODEL_ID, recordId: recordId.value, message: auditMessage.value } })
    if (res.code === 200) {
      ElMessage.success('审批通过')
      auditMessage.value = ''
      await loadDetail()
      await loadTodo()
    } else {
      ElMessage.error(res.msg || '审批失败')
    }
  } finally {
    auditLoading.value = false
  }
}

const handleReject = async () => {
  auditLoading.value = true
  try {
    const res = await request({ url: '/api/lc/flow/reject', method: 'post', data: { taskId: taskId.value, modelId: MODEL_ID, recordId: recordId.value, message: auditMessage.value } })
    if (res.code === 200) {
      ElMessage.success('已驳回')
      auditMessage.value = ''
      await loadDetail()
      await loadTodo()
    } else {
      ElMessage.error(res.msg || '驳回失败')
    }
  } finally {
    auditLoading.value = false
  }
}

const handleEdit = () => {
  router.push({ path: DATA_DETAIL_PATH, query: { id: recordId.value, mode: 'edit' } })
}

// 详情加载
const loadDetail = async () => {
  const res = await request({ url: '/lowCode/data/' + TABLE_NAME + '/' + recordId.value, method: 'get' })
  if (res.code === 200 && res.data) {
    const row = res.data
    form.id = row.id || ''
    form.title = row.title || ''
    form.notice_code = row.notice_code || ''
    form.category_id = row.category_id || ''
    form.urgency = row.urgency || ''
    form.publish_scope = row.publish_scope || ''
    form.cover_image = row.cover_image || ''
    const srcDept = row.source_dept
    form.source_dept = (srcDept === null || srcDept === undefined || srcDept === '') ? '' : String(srcDept)
    form.dept_id = row.dept_id || ''
    form.unit_id = row.unit_id || ''
    form.publisher = row.publisher || ''
    form.is_top = row.is_top === null || row.is_top === undefined ? '0' : row.is_top
    form.is_popup = row.is_popup === null || row.is_popup === undefined ? '0' : row.is_popup
    form.valid_period = row.valid_period || ''
    form.audit_status = row.audit_status === null || row.audit_status === undefined ? '0' : row.audit_status
    form.user_id = row.user_id || ''
    form.create_time = row.create_time || ''
    form.update_time = row.update_time || ''
    form.summary = row.summary || ''
    form.notice_content = row.notice_content || ''
    form.attachment = row.attachment || ''

    // 封面图片文件列表
    coverFileList.value = form.cover_image ? [{ name: '封面图片', url: form.cover_image }] : []

    // 附件文件列表
    if (typeof form.attachment === 'string' && form.attachment) {
      try {
        const parsed = JSON.parse(form.attachment)
        attachmentFileList.value = Array.isArray(parsed) ? parsed : []
      } catch (e) {
        attachmentFileList.value = []
      }
    } else {
      attachmentFileList.value = []
    }

    // 发布人 / 创建者名称
    if (form.publisher) {
      publisherName.value = await resolveUserName(form.publisher)
    }
    if (form.user_id) {
      creatorName.value = await resolveUserName(form.user_id)
    }

    // 富文本内容
    await nextTick()
    if (editorRef.value) {
      editorRef.value.innerHTML = form.notice_content || ''
    }
  }
}

// 保存 / 提交
const saveLoading = ref(false)
const submitLoading = ref(false)

const onSave = async (isSubmit) => {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  if (isSubmit) {
    submitLoading.value = true
  } else {
    saveLoading.value = true
  }
  try {
    const postData = { ...form }
    postData.attachment = attachmentFileList.value.length ? JSON.stringify(attachmentFileList.value) : ''
    postData.cover_image = coverFileList.value.length ? (coverFileList.value[0].url || '') : ''
    if (isSubmit) {
      postData.audit_status = '0'
    }
    const isEditMode = isEdit.value
    if (!isEditMode) {
      delete postData.id
    }
    const res = await request({
      url: isEditMode ? '/lowCode/data/' + TABLE_NAME + '/' + recordId.value : '/lowCode/data/' + TABLE_NAME,
      method: isEditMode ? 'put' : 'post',
      data: postData
    })
    if (res.code === 200) {
      ElMessage.success(isSubmit ? '提交成功' : '保存成功')
    } else {
      ElMessage.error(res.msg || '操作失败')
    }
  } finally {
    saveLoading.value = false
    submitLoading.value = false
  }
}

onMounted(async () => {
  // 先加载下拉/字典与部门树依赖数据，再加载主表单数据
  await Promise.all([
    loadDict('lc_tzgg_category_id', categoryOptions),
    loadDict('lc_tzgg_urgency', urgencyOptions),
    loadDict('lc_tzgg_publish_scope', publishScopeOptions),
    loadDeptTree()
  ])
  if (recordId.value) {
    await loadDetail()
    // 查看态 / 审核态且启用工作流时，加载流程实例与当前用户待办
    if (showViewTabs.value) {
      await Promise.all([loadInstanceId(), loadTodo()])
    }
  }
})
</script>

<style scoped>
.tzggxqy-container {
  padding: 16px;
}
.group-card {
  margin-bottom: 16px;
}
.group-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.footer-actions {
  padding: 16px 0;
  text-align: center;
}
.audit-actions {
  padding: 8px 0 0 80px;
  display: flex;
  gap: 12px;
}
/* 非查看态隐藏 Tabs 头部，仅渲染基础信息 pane */
.no-tabs-header :deep(.el-tabs__header) {
  display: none;
}
.rich-editor {
  width: 100%;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
}
.editor-toolbar {
  padding: 6px 8px;
  border-bottom: 1px solid #ebeef5;
  background: #fafafa;
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}
.editor-content {
  min-height: 600px;
  height: 600px;
  padding: 12px;
  overflow-y: auto;
  line-height: 1.6;
  resize: vertical;
}
.editor-content:focus {
  outline: none;
}
.editor-view {
  border: 1px solid #ebeef5;
  border-radius: 4px;
  background: #fafafa;
  resize: vertical;
}
.user-dialog-search {
  margin-bottom: 12px;
  display: flex;
  gap: 8px;
}
</style>
