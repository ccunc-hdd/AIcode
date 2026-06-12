<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="模板名称" prop="configName">
        <el-input
          v-model="queryParams.configName"
          placeholder="请输入模板名称"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="消息类型" prop="messageType">
        <el-select v-model="queryParams.messageType" placeholder="请选择消息类型" clearable>
          <el-option label="系统通知" value="system" />
          <el-option label="工作消息" value="work" />
          <el-option label="个人消息" value="personal" />
        </el-select>
      </el-form-item>
      <el-form-item label="优先级" prop="priority">
        <el-select v-model="queryParams.priority" placeholder="请选择优先级" clearable>
          <el-option label="普通" value="normal" />
          <el-option label="重要" value="important" />
          <el-option label="紧急" value="urgent" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option label="启用" value="0" />
          <el-option label="禁用" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="Plus"
          @click="handleAdd"
          v-hasPermi="['system:message:template:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="Edit"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['system:message:template:edit']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['system:message:template:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="Download"
          @click="handleExport"
          v-hasPermi="['system:message:template:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="templateList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="模板ID" align="center" prop="id" width="180" />
      <el-table-column label="模板名称" align="center" prop="configName" :show-overflow-tooltip="true" />
      <el-table-column label="主题" align="center" prop="configValue" :show-overflow-tooltip="true" />
      <el-table-column label="消息类型" align="center" prop="messageType" width="120">
        <template #default="scope">
          <el-tag :type="getMessageTypeTag(scope.row.messageType)">
            {{ getMessageTypeText(scope.row.messageType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="优先级" align="center" prop="priority" width="100">
        <template #default="scope">
          <el-tag :type="getPriorityTag(scope.row.priority)">
            {{ getPriorityText(scope.row.priority) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="100">
        <template #default="scope">
          <el-switch
            v-model="scope.row.status"
            active-value="0"
            inactive-value="1"
            @change="handleStatusChange(scope.row)"
          ></el-switch>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="240">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="handleView(scope.row)" v-hasPermi="['system:message:template:query']">查看</el-button>
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['system:message:template:edit']">修改</el-button>
          <el-button link type="primary" icon="CopyDocument" @click="handleCopy(scope.row)" v-hasPermi="['system:message:template:add']">复制</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['system:message:template:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 添加或修改消息模板对话框 -->
    <el-dialog :title="title" v-model="open" width="800px" append-to-body>
      <el-form ref="templateRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="模板名称" prop="configName">
              <el-input v-model="form.configName" placeholder="请输入模板名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="消息类型" prop="messageType">
              <el-select v-model="form.messageType" placeholder="请选择消息类型">
                <el-option label="系统通知" value="system" />
                <el-option label="工作消息" value="work" />
                <el-option label="个人消息" value="personal" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="优先级" prop="priority">
              <el-select v-model="form.priority" placeholder="请选择优先级">
                <el-option label="普通" value="normal" />
                <el-option label="重要" value="important" />
                <el-option label="紧急" value="urgent" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio label="0">启用</el-radio>
                <el-radio label="1">禁用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="默认主题" prop="configValue">
          <el-input v-model="form.configValue" placeholder="请输入默认主题，使用模板时将自动填充" />
        </el-form-item>
        <el-form-item label="模板内容" prop="templateContent">
          <el-input
            v-model="form.templateContent"
            type="textarea"
            :rows="10"
            placeholder="请输入模板内容，支持变量占位符如 {userName}、{deptName} 等"
          />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入备注信息" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 查看模板详情对话框 -->
    <el-dialog title="模板详情" v-model="viewOpen" width="700px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="模板ID">{{ viewForm.id }}</el-descriptions-item>
        <el-descriptions-item label="模板名称">{{ viewForm.configName }}</el-descriptions-item>
        <el-descriptions-item label="消息类型">
          <el-tag :type="getMessageTypeTag(viewForm.messageType)">
            {{ getMessageTypeText(viewForm.messageType) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="优先级">
          <el-tag :type="getPriorityTag(viewForm.priority)">
            {{ getPriorityText(viewForm.priority) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="viewForm.status === '0' ? 'success' : 'danger'">
            {{ viewForm.status === '0' ? '启用' : '禁用' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ parseTime(viewForm.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="默认主题" :span="2">{{ viewForm.configValue || '-' }}</el-descriptions-item>
        <el-descriptions-item label="模板内容" :span="2">
          <div style="white-space: pre-wrap; padding: 10px; background: #f5f7fa; border-radius: 4px;">
            {{ viewForm.templateContent || '-' }}
          </div>
        </el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ viewForm.remark || '-' }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="viewOpen = false">关 闭</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="MessageTemplate">
import { listMessageTemplates, getMessageTemplate, addMessageTemplate, updateMessageTemplate, deleteMessageTemplate, copyMessageTemplate, toggleMessageTemplateStatus } from "@/api/system/message"

const { proxy } = getCurrentInstance()

const templateList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")
const viewOpen = ref(false)

const data = reactive({
  form: {},
  viewForm: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    configName: undefined,
    messageType: undefined,
    priority: undefined,
    status: undefined
  },
  rules: {
    configName: [
      { required: true, message: "模板名称不能为空", trigger: "blur" }
    ],
    messageType: [
      { required: true, message: "消息类型不能为空", trigger: "change" }
    ],
    priority: [
      { required: true, message: "优先级不能为空", trigger: "change" }
    ],
    templateContent: [
      { required: true, message: "模板内容不能为空", trigger: "blur" }
    ]
  }
})

const { queryParams, form, viewForm, rules } = toRefs(data)

/** 查询消息模板列表 */
function getList() {
  loading.value = true
  listMessageTemplates(queryParams.value).then(response => {
    templateList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 表单重置 */
function reset() {
  form.value = {
    id: undefined,
    configName: undefined,
    configValue: undefined,
    templateContent: undefined,
    messageType: 'work',
    priority: 'normal',
    status: '0',
    remark: undefined
  }
  proxy.resetForm("templateRef")
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  handleQuery()
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加消息模板"
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const id = row.id || ids.value[0]
  getMessageTemplate(id).then(response => {
    form.value = response.data
    open.value = true
    title.value = "修改消息模板"
  })
}

/** 查看按钮操作 */
function handleView(row) {
  viewForm.value = { ...row }
  viewOpen.value = true
}

/** 复制按钮操作 */
function handleCopy(row) {
  proxy.$modal.confirm('确认要复制模板"' + row.configName + '"吗？').then(() => {
    return copyMessageTemplate(row.id)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("复制成功")
  }).catch(() => {})
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["templateRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateMessageTemplate(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功")
          open.value = false
          getList()
        })
      } else {
        addMessageTemplate(form.value).then(response => {
          proxy.$modal.msgSuccess("新增成功")
          open.value = false
          getList()
        })
      }
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const templateIds = row.id || ids.value
  proxy.$modal.confirm('是否确认删除选中的模板数据项？').then(function() {
    return deleteMessageTemplate(templateIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

/** 状态修改 */
function handleStatusChange(row) {
  let text = row.status === "0" ? "启用" : "禁用"
  proxy.$modal.confirm('确认要"' + text + '""' + row.configName + '"模板吗？').then(function() {
    return toggleMessageTemplateStatus(row.id, row.status)
  }).then(() => {
    proxy.$modal.msgSuccess(text + "成功")
  }).catch(function() {
    row.status = row.status === "0" ? "1" : "0"
  })
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download('system/message/template/export', {
    ...queryParams.value
  }, `message_template_${new Date().getTime()}.xlsx`)
}

/** 获取消息类型文本 */
function getMessageTypeText(type) {
  const map = {
    'system': '系统通知',
    'work': '工作消息',
    'personal': '个人消息'
  }
  return map[type] || type
}

/** 获取消息类型标签 */
function getMessageTypeTag(type) {
  const map = {
    'system': 'info',
    'work': 'primary',
    'personal': 'success'
  }
  return map[type] || ''
}

/** 获取优先级文本 */
function getPriorityText(priority) {
  const map = {
    'normal': '普通',
    'important': '重要',
    'urgent': '紧急'
  }
  return map[priority] || priority
}

/** 获取优先级标签 */
function getPriorityTag(priority) {
  const map = {
    'normal': 'success',
    'important': 'warning',
    'urgent': 'danger'
  }
  return map[priority] || ''
}

getList()
</script>
