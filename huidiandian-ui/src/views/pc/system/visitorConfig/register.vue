<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="lc-query-form">
      <el-form-item prop="configName">
        <el-input v-model="queryParams.configName" placeholder="名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item prop="pageCode">
        <el-input v-model="queryParams.pageCode" placeholder="页面英文名" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item prop="status">
        <el-select v-model="queryParams.status" placeholder="状态" clearable>
          <el-option label="正常" value="0" />
          <el-option label="停用" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <div class="lc-operation-toolbar mb8">
      <el-button type="primary" plain icon="Plus" @click="handleAdd">添加</el-button>
      <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete">删除</el-button>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </div>

    <el-table v-loading="loading" :data="dataList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="left" />
      <el-table-column label="名称" prop="configName" min-width="140" show-overflow-tooltip>
        <template #default="{ row }">
          <el-button link type="primary" @click="handleUpdate(row)">{{ row.configName }}</el-button>
        </template>
      </el-table-column>
      <el-table-column label="页面英文名" prop="pageCode" min-width="140" show-overflow-tooltip />
      <el-table-column label="访问路径" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">
          <span>/register/{{ row.pageCode }}</span>
        </template>
      </el-table-column>
      <el-table-column label="部门" prop="deptName" width="120" show-overflow-tooltip />
      <el-table-column label="资源模块" prop="modelName" width="140" show-overflow-tooltip />
      <el-table-column label="状态" prop="status" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === '0' ? 'success' : 'danger'" size="small">
            {{ row.status === '0' ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(row)">修改</el-button>
          <el-button link type="primary" icon="View" :disabled="!row.pageId" @click="handlePreview(row)">预览</el-button>
          <el-dropdown style="margin: 0 10px; vertical-align: middle;">
            <el-button link type="primary" icon="DArrowRight">更多</el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item icon="DocumentAdd" @click="handleGenerate(row)">生成</el-dropdown-item>
                <el-dropdown-item icon="EditPen" :disabled="!row.pageId" @click="handleGoWrite(row)">代码编写</el-dropdown-item>
                <el-dropdown-item icon="Delete" style="color: #f56c6c;" @click="handleDelete(row)">删除</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize" @pagination="getList" />

    <el-dialog :title="title" v-model="open" width="960px" top="4vh" append-to-body destroy-on-close
      class="visitor-register-dialog">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="108px" class="register-form-body">
        <!-- 基本信息 -->
        <div class="form-section">
          <div class="form-section-title">基本信息</div>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="名称" prop="configName">
                <el-input v-model="form.configName" maxlength="100" show-word-limit placeholder="请输入名称" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="状态" prop="status">
                <el-radio-group v-model="form.status">
                  <el-radio-button value="0">正常</el-radio-button>
                  <el-radio-button value="1">停用</el-radio-button>
                </el-radio-group>
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="页面英文名" prop="pageCode">
                <el-input v-model="form.pageCode" maxlength="64" placeholder="如 partner_apply"
                  :disabled="!!form.id" @blur="onPageCodeBlur" style="max-width: 360px" />
                <div class="cfg-tip">
                  唯一标识，小写字母开头，仅含小写字母/数字/下划线；保存后点「生成页面」，访问
                  <code>/register/{{ form.pageCode || 'xxx' }}</code>
                </div>
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 注册校验 -->
        <div class="form-section">
          <div class="form-section-title">注册校验</div>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="用户审核" prop="needAudit">
                <el-radio-group v-model="form.needAudit">
                  <el-radio-button value="1">需要</el-radio-button>
                  <el-radio-button value="0">不需要</el-radio-button>
                </el-radio-group>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="手机验证码" prop="smsEnabled">
                <el-radio-group v-model="form.smsEnabled" @change="onSmsEnabledChange">
                  <el-radio-button value="1">启用</el-radio-button>
                  <el-radio-button value="0">不启用</el-radio-button>
                </el-radio-group>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="图形验证码" prop="captchaEnabled">
                <el-radio-group v-model="form.captchaEnabled">
                  <el-radio-button value="1">启用</el-radio-button>
                  <el-radio-button value="0">不启用</el-radio-button>
                </el-radio-group>
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 组织与权限 -->
        <div class="form-section">
          <div class="form-section-title">组织与权限</div>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="部门" prop="deptId">
                <el-tree-select v-model="form.deptId" :data="deptOptions"
                  :props="{ value: 'id', label: 'label', children: 'children' }" value-key="id"
                  placeholder="请选择部门" check-strictly clearable style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="角色" prop="roleIdList">
                <el-select v-model="form.roleIdList" multiple filterable collapse-tags collapse-tags-tooltip
                  placeholder="请选择角色（不含超管）" style="width: 100%">
                  <el-option v-for="r in roleOptions" :key="String(r.id)" :label="r.roleName" :value="String(r.id)" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 注册协议 -->
        <div class="form-section">
          <div class="form-section-title">用户注册协议</div>
          <el-form-item label-width="0" prop="agreementText" class="full-width-item">
            <editor v-model="form.agreementText" :min-height="200" />
          </el-form-item>
        </div>

        <!-- 业务关联（折叠面板，默认收缩） -->
        <el-collapse v-model="bizCollapseActive" class="form-section form-section-collapse">
          <el-collapse-item name="biz">
            <template #title>
              <div class="form-section-title form-section-title-collapse">
                <span>业务关联</span>
                <span class="form-section-extra">可选；不选资源模块则仅写入用户表，选择后同时写入业务表</span>
              </div>
            </template>
            <el-form-item label="资源模块" class="block-item">
              <div class="block-panel">
                <div class="module-toolbar">
                  <el-button type="primary" link icon="Plus" @click="openModelPicker" :disabled="!!form.modelId">添加模块</el-button>
                  <span class="cfg-tip inline">仅允许关联 1 个业务主表</span>
                </div>
                <el-table v-if="modelRows.length" :data="modelRows" border size="small" class="inner-table">
                  <el-table-column label="名称" prop="modelName" min-width="140" show-overflow-tooltip />
                  <el-table-column label="表名" prop="tableName" min-width="140" show-overflow-tooltip />
                  <el-table-column label="操作" width="80" align="center">
                    <template #default>
                      <el-button link type="danger" @click="clearModel">移除</el-button>
                    </template>
                  </el-table-column>
                </el-table>
                <el-empty v-else description="未关联资源模块" :image-size="48" />
              </div>
            </el-form-item>

            <el-form-item label="字段映射" class="block-item">
              <div class="block-panel">
                <div class="module-toolbar">
                  <el-button type="primary" link icon="Plus" @click="addMappingRow">添加映射</el-button>
                  <el-button link icon="Refresh" @click="remapFromModel" :disabled="!form.modelId || !bizColumns.length">重新自动映射</el-button>
                  <el-button link @click="addDefaultMappings" v-if="!form.modelId && mappingRows.length === 0">填充默认账号字段</el-button>
                </div>
                <el-table :data="mappingRows" border size="small" class="inner-table" max-height="320">
                  <el-table-column label="表单字段" min-width="120">
                    <template #default="{ row }">
                      <el-input v-model="row.formKey" placeholder="formKey" />
                    </template>
                  </el-table-column>
                  <el-table-column label="用户字段" min-width="130">
                    <template #default="{ row }">
                      <el-select v-model="row.userField" clearable placeholder="可选" style="width: 100%">
                        <el-option v-for="f in userFieldOptions" :key="f.value" :label="f.label" :value="f.value" />
                      </el-select>
                    </template>
                  </el-table-column>
                  <el-table-column label="业务表字段" min-width="130">
                    <template #default="{ row }">
                      <el-select v-model="row.bizColumn" clearable filterable allow-create placeholder="可选"
                        style="width: 100%" :disabled="!form.modelId">
                        <el-option v-for="c in bizColumns" :key="c.columnName" :label="c.columnComment || c.columnName"
                          :value="c.columnName" />
                      </el-select>
                    </template>
                  </el-table-column>
                  <el-table-column label="注册写入" width="88" align="center">
                    <template #default="{ row }">
                      <el-switch v-model="row.writeOnRegister" />
                    </template>
                  </el-table-column>
                  <el-table-column label="业务回写" width="88" align="center">
                    <template #default="{ row }">
                      <el-switch v-model="row.syncOnBizUpdate"
                        :disabled="row.userField === 'userName' || row.userField === 'password'" />
                    </template>
                  </el-table-column>
                  <el-table-column label="操作" width="64" align="center" fixed="right">
                    <template #default="{ $index }">
                      <el-button link type="danger" @click="mappingRows.splice($index, 1)">删</el-button>
                    </template>
                  </el-table-column>
                </el-table>
                <div class="cfg-tip">不选资源模块：注册只写入用户表。业务回写仅在关联模块后生效（登录账号 / 密码禁止回写）</div>
              </div>
            </el-form-item>
          </el-collapse-item>
        </el-collapse>
      </el-form>
      <template #footer>
        <el-button @click="open = false">取 消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">确 定</el-button>
      </template>
    </el-dialog>

    <el-dialog title="选择资源模块" v-model="modelPickerOpen" width="720px" append-to-body>
      <el-form :inline="true" class="lc-query-form">
        <el-form-item>
          <el-input v-model="modelQuery.tableName" placeholder="表名" clearable @keyup.enter="loadModels" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="loadModels">查询</el-button>
        </el-form-item>
      </el-form>
      <el-table :data="modelList" v-loading="modelLoading" highlight-current-row @current-change="onModelPick">
        <el-table-column label="模块" prop="moduleName" width="120" show-overflow-tooltip />
        <el-table-column label="表名" prop="tableName" min-width="140" show-overflow-tooltip />
      </el-table>
      <pagination v-show="modelTotal > 0" :total="modelTotal" v-model:page="modelQuery.page"
        v-model:limit="modelQuery.size" @pagination="loadModels" />
      <template #footer>
        <el-button type="primary" :disabled="!pickedModel" @click="confirmModel">确定</el-button>
        <el-button @click="modelPickerOpen = false">取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import {
  listVisitorRegister, getVisitorRegister, addVisitorRegister, updateVisitorRegister,
  delVisitorRegister, checkVisitorRegisterPageCode, getVisitorRegisterConfigJson, generateVisitorRegister
} from '@/api/system/visitorRegister'
import { listModelTable, listModelColumnWithParam } from '@/api/lowCode/model'
import { deptTreeSelect } from '@/api/system/user'
import { listRole } from '@/api/system/role'
import { buildVisitorRegisterSfcTemplate, isFullRow } from '@/utils/sfcGenerator'
import { getAppPath } from '@/utils/huidiandian'

const { proxy } = getCurrentInstance()
const router = useRouter()

const loading = ref(true)
const saving = ref(false)
const generating = ref(false)
const showSearch = ref(true)
const dataList = ref([])
const total = ref(0)
const open = ref(false)
const title = ref('')
const ids = ref([])
const multiple = ref(true)
const deptOptions = ref([])
const roleOptions = ref([])
const bizColumns = ref([])
const mappingRows = ref([])
const modelPickerOpen = ref(false)
const modelLoading = ref(false)
const modelList = ref([])
const modelTotal = ref(0)
const pickedModel = ref(null)
/** 业务关联折叠面板；空数组表示默认收缩 */
const bizCollapseActive = ref([])

const userFieldOptions = [
  { value: 'userName', label: '登录账号 userName' },
  { value: 'nickName', label: '昵称 nickName' },
  { value: 'password', label: '密码 password' },
  { value: 'phonenumber', label: '手机号 phonenumber' },
  { value: 'email', label: '邮箱 email' },
  { value: 'sex', label: '性别 sex' },
  { value: 'avatar', label: '头像 avatar' }
]

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  configName: undefined,
  pageCode: undefined,
  status: undefined
})

const modelQuery = reactive({
  page: 1,
  size: 10,
  tableName: undefined
})

const form = ref(resetForm())
const rules = {
  configName: [{ required: true, message: '名称不能为空', trigger: 'blur' }],
  pageCode: [
    { required: true, message: '页面英文名不能为空', trigger: 'blur' },
    { pattern: /^[a-z][a-z0-9_]{1,63}$/, message: '须以小写字母开头，仅含小写字母/数字/下划线', trigger: 'blur' }
  ],
  deptId: [{ required: true, message: '部门不能为空', trigger: 'change' }],
  roleIdList: [{ required: true, type: 'array', min: 1, message: '至少选择一个角色', trigger: 'change' }]
}

const modelRows = computed(() => {
  if (!form.value.modelId) return []
  return [{
    modelName: form.value.modelName || form.value.tableName,
    tableName: form.value.tableName
  }]
})

function resetForm() {
  return {
    id: undefined,
    configName: '',
    pageCode: '',
    needAudit: '0',
    smsEnabled: '0',
    captchaEnabled: '0',
    agreementText: '',
    deptId: undefined,
    roleIdList: [],
    modelId: undefined,
    modelName: '',
    tableName: '',
    pageId: undefined,
    status: '0',
    userLinkColumn: 'user_id'
  }
}

function getList() {
  loading.value = true
  listVisitorRegister(queryParams).then(res => {
    dataList.value = res.rows || []
    total.value = res.total || 0
  }).finally(() => { loading.value = false })
}

function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

function resetQuery() {
  proxy.resetForm('queryRef')
  handleQuery()
}

function handleSelectionChange(selection) {
  ids.value = selection.map(i => i.id)
  multiple.value = !selection.length
}

function handleAdd() {
  form.value = resetForm()
  mappingRows.value = []
  bizColumns.value = []
  bizCollapseActive.value = []
  addDefaultMappings()
  title.value = '添加自定义注册'
  open.value = true
}

function handleUpdate(row) {
  getVisitorRegister(row.id).then(res => {
    const data = res.data || {}
    form.value = {
      ...resetForm(),
      ...data,
      roleIdList: parseRoleIdList(data.roleIds),
      userLinkColumn: 'user_id'
    }
    const mapping = parseJsonObject(data.fieldMapping)
    form.value.userLinkColumn = mapping.userLinkColumn || 'user_id'
    mappingRows.value = (mapping.mappings || []).map(m => ({
      formKey: m.formKey || '',
      userField: m.userField || '',
      bizColumn: m.bizColumn || '',
      writeOnRegister: m.writeOnRegister !== false,
      syncOnBizUpdate: !!m.syncOnBizUpdate
    }))
    if (form.value.modelId) {
      loadBizColumns(form.value.modelId)
    }
    bizCollapseActive.value = []
    title.value = '修改自定义注册'
    open.value = true
  })
}

function handleDelete(row) {
  const delIds = row?.id ? [row.id] : ids.value
  proxy.$modal.confirm('是否确认删除选中的自定义注册配置？').then(() => {
    return delVisitorRegister(delIds.join(','))
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess('删除成功')
  }).catch(() => {})
}

function doGenerate(id, pageCodeHint) {
  generating.value = true
  return getVisitorRegisterConfigJson(id).then(res => {
    const configJson = res.data
    const vueSource = buildVisitorRegisterSfcTemplate(configJson)
    return generateVisitorRegister(id, vueSource).then(genRes => ({ configJson, genRes }))
  }).then(({ configJson, genRes }) => {
    const code = pageCodeHint || configJson?.pageCode || form.value.pageCode || ''
    const newPageId = genRes?.data
    if (newPageId && form.value.id === id) {
      form.value.pageId = newPageId
    }
    proxy.$modal.msgSuccess('生成注册页成功，编译完成后可访问 /register/' + code)
    getList()
  }).finally(() => {
    generating.value = false
  })
}

function handlePreview(row) {
  if (!row?.pageId) {
    proxy.$modal.msgWarning('请先生成注册页后再预览')
    return
  }
  if (!row.pageCode) {
    proxy.$modal.msgWarning('页面英文名缺失，无法预览')
    return
  }
  const routePath = getAppPath('/register/' + row.pageCode)
  window.open(window.location.origin + routePath, '_blank')
}

function handleGoWrite(row) {
  if (!row?.pageId) {
    proxy.$modal.msgWarning('请先生成注册页后再进行代码编写')
    return
  }
  if (open.value) {
    open.value = false
  }
  router.push(getAppPath(`/ai/write/${row.pageId}`))
}

function handleGenerate(row) {
  if (!row?.id) return
  proxy.$modal.confirm('将根据当前配置生成并发布注册页，是否继续？').then(() => {
    return doGenerate(row.id, row.pageCode)
  }).catch(() => {})
}

function submitForm() {
  proxy.$refs.formRef.validate(valid => {
    if (!valid) return
    saving.value = true
    const payload = buildPayload()
    const req = form.value.id ? updateVisitorRegister(payload) : addVisitorRegister(payload)
    req.then(() => {
      proxy.$modal.msgSuccess('保存成功')
      open.value = false
      getList()
    }).finally(() => { saving.value = false })
  })
}

function buildPayload() {
  ensureAccountMappings()
  const colByName = {}
  ;(bizColumns.value || []).forEach(c => {
    if (c?.columnName) colByName[c.columnName] = c
  })
  const formFields = []
  const seen = new Set()
  mappingRows.value.forEach(m => {
    if (m.formKey && !seen.has(m.formKey)) {
      seen.add(m.formKey)
      const col = colByName[m.bizColumn] || colByName[m.formKey] || {}
      const componentType = m.componentType || col.componentType || null
      const accountLabel = formFieldLabel(m.formKey, m.userField)
      // 与 pc-form 一致：业务字段用 columnComment 文本，不用字段名
      const label = accountLabel || resolveColumnLabel(col, m.formKey) || m.formKey
      // 仅登录账号/密码/手机号始终必填；昵称/邮箱等跟模型 isRequired
      const required = isAlwaysRequiredAccount(m.formKey, m.userField)
        || col.isRequired === 1 || col.isRequired === '1' || col.isRequired === true
      formFields.push({
        key: m.formKey,
        label,
        columnComment: col.columnComment || label,
        component: (m.userField === 'password' || m.formKey === 'confirmPassword' || m.formKey === 'password')
          ? 'password'
          : (componentType === 'textarea' ? 'textarea' : 'input'),
        componentType: componentType,
        span: resolveFieldSpan(col, m.span),
        relate: col.relate || null,
        relateType: col.relateType || null,
        options: col.options || null,
        optionType: col.optionType || null,
        userField: m.userField || null,
        required: !!required,
        showOnForm: true
      })
    }
  })
  return {
    id: form.value.id,
    configName: form.value.configName,
    pageCode: form.value.pageCode,
    needAudit: form.value.needAudit,
    smsEnabled: form.value.smsEnabled,
    captchaEnabled: form.value.captchaEnabled,
    agreementText: form.value.agreementText,
    deptId: form.value.deptId,
    roleIds: JSON.stringify(form.value.roleIdList || []),
    modelId: form.value.modelId || null,
    tableName: form.value.tableName || null,
    status: form.value.status,
    fieldMapping: JSON.stringify({
      userLinkColumn: form.value.userLinkColumn || 'user_id',
      formFields,
      mappings: mappingRows.value.map(m => {
        const col = colByName[m.bizColumn] || colByName[m.formKey] || {}
        return {
          formKey: m.formKey,
          userField: m.userField || null,
          bizColumn: m.bizColumn || null,
          label: formFieldLabel(m.formKey, m.userField) || resolveColumnLabel(col, m.formKey) || m.formKey,
          componentType: m.componentType || col.componentType || null,
          span: resolveFieldSpan(col, m.span),
          options: col.options || null,
          optionType: col.optionType || null,
          isRequired: col.isRequired != null ? col.isRequired : null,
          writeOnRegister: !!m.writeOnRegister,
          syncOnBizUpdate: !!m.syncOnBizUpdate
        }
      })
    })
  }
}

function onPageCodeBlur() {
  const code = form.value.pageCode
  if (!code || !/^[a-z][a-z0-9_]{1,63}$/.test(code)) return
  checkVisitorRegisterPageCode(code, form.value.id).then(res => {
    if (res.data === false) {
      proxy.$modal.msgError('页面英文名已存在')
    }
  })
}

function addMappingRow() {
  mappingRows.value.push({
    formKey: '',
    userField: '',
    bizColumn: '',
    writeOnRegister: true,
    syncOnBizUpdate: false
  })
}

function addDefaultMappings() {
  const rows = [
    { formKey: 'username', userField: 'userName', bizColumn: '', writeOnRegister: true, syncOnBizUpdate: false },
    { formKey: 'password', userField: 'password', bizColumn: '', writeOnRegister: true, syncOnBizUpdate: false },
    { formKey: 'confirmPassword', userField: '', bizColumn: '', writeOnRegister: false, syncOnBizUpdate: false }
  ]
  if (form.value.smsEnabled === '1') {
    rows.push({ formKey: 'phonenumber', userField: 'phonenumber', bizColumn: '', writeOnRegister: true, syncOnBizUpdate: false })
  }
  mappingRows.value = rows
}

function ensureAccountMappings() {
  const rows = [...mappingRows.value]
  const has = (pred) => rows.some(pred)
  if (!has(m => m.userField === 'userName' || m.formKey === 'username')) {
    rows.unshift({ formKey: 'username', userField: 'userName', bizColumn: '', writeOnRegister: true, syncOnBizUpdate: false })
  }
  if (!has(m => m.userField === 'password' || m.formKey === 'password')) {
    const idx = rows.findIndex(m => m.userField === 'userName' || m.formKey === 'username')
    rows.splice(idx >= 0 ? idx + 1 : 0, 0, {
      formKey: 'password', userField: 'password', bizColumn: '', writeOnRegister: true, syncOnBizUpdate: false
    })
  }
  if (!has(m => m.formKey === 'confirmPassword')) {
    const idx = rows.findIndex(m => m.userField === 'password' || m.formKey === 'password')
    rows.splice(idx >= 0 ? idx + 1 : rows.length, 0, {
      formKey: 'confirmPassword', userField: '', bizColumn: '', writeOnRegister: false, syncOnBizUpdate: false
    })
  }
  if (form.value.smsEnabled === '1' && !has(m => m.userField === 'phonenumber')) {
    rows.push({ formKey: 'phonenumber', userField: 'phonenumber', bizColumn: '', writeOnRegister: true, syncOnBizUpdate: false })
  }
  mappingRows.value = rows
}

function formFieldLabel(formKey, userField) {
  const map = {
    username: '用户名', password: '密码', confirmPassword: '确认密码',
    nickname: '昵称', phonenumber: '手机号', phone: '手机号',
    email: '邮箱', sex: '性别', avatar: '头像'
  }
  // 未知账号字段返回空，交给业务列 columnComment（与 pc-form 一致用文本注释）
  return map[formKey] || map[userField] || ''
}

/** 注册页始终必填的账号字段（不含昵称/邮箱等可选项） */
function isAlwaysRequiredAccount(formKey, userField) {
  if (formKey === 'confirmPassword' || formKey === 'username' || formKey === 'password') return true
  if (formKey === 'phonenumber' || formKey === 'phone') return true
  return userField === 'userName' || userField === 'password' || userField === 'phonenumber'
}

/** 解析业务列展示名：优先注释文本，不用字段名 */
function resolveColumnLabel(col, formKey) {
  const comment = col && String(col.columnComment || '').trim()
  if (comment) return comment
  return formKey || ''
}

/** 与 pc-form resolveFormItemSpan 一致 */
function resolveFieldSpan(col, spanOverride) {
  const meta = col || {}
  const t = meta.componentType || ''
  if (['input-relate', 'related', 'relate-user', 'relate-dept'].includes(t)) return 24
  if (meta.relate && String(meta.relate).trim()) return 24
  if (isFullRow(t)) return 24
  const raw = spanOverride != null && spanOverride !== '' ? spanOverride : meta.span
  if (raw != null && raw !== '') {
    const n = Number(raw)
    if (!Number.isNaN(n) && n > 0) return Math.min(24, Math.max(1, n))
  }
  return 12
}

function onSmsEnabledChange() {
  ensureAccountMappings()
}

function remapFromModel() {
  if (!bizColumns.value.length) {
    proxy.$modal.msgWarning('暂无业务字段，请先选择资源模块')
    return
  }
  proxy.$modal.confirm('将按模块字段重新生成映射，当前手动调整会被覆盖，是否继续？').then(() => {
    autoMapFromColumns(bizColumns.value)
    proxy.$modal.msgSuccess('已重新自动映射')
  }).catch(() => {})
}

function openModelPicker() {
  pickedModel.value = null
  modelQuery.page = 1
  modelPickerOpen.value = true
  loadModels()
}

function loadModels() {
  modelLoading.value = true
  listModelTable(modelQuery).then(res => {
    const data = res.data || res
    modelList.value = data.records || data.rows || []
    modelTotal.value = Number(data.total || 0)
  }).finally(() => { modelLoading.value = false })
}

function onModelPick(row) {
  pickedModel.value = row
}

function confirmModel() {
  if (!pickedModel.value) return
  form.value.modelId = pickedModel.value.id
  form.value.tableName = pickedModel.value.tableName
  form.value.modelName = pickedModel.value.moduleName
  modelPickerOpen.value = false
  // 选完模块后先自动映射，再由用户手动调整
  loadBizColumns(form.value.modelId, true)
}

function clearModel() {
  form.value.modelId = undefined
  form.value.tableName = ''
  form.value.modelName = ''
  bizColumns.value = []
  form.value.userLinkColumn = 'user_id'
  // 移除模块后仅写用户表，恢复默认账号字段映射
  addDefaultMappings()
}

/** 平台内置列，不参与自动映射 */
const SKIP_BIZ_COLS = new Set([
  'id', 'user_id', 'create_by', 'create_time', 'update_by', 'update_time',
  'del_flag', 'remark', 'dept_id', 'unit_id', 'tenant_id', 'version'
])

/**
 * 根据业务表字段自动生成映射：账号必备字段 + 可识别的业务列。
 * 标题类字段默认：初始化 userName（不回写）+ nickName（可回写）。
 */
function autoMapFromColumns(columns) {
  const cols = (columns || []).filter(c => c?.columnName && !SKIP_BIZ_COLS.has(String(c.columnName).toLowerCase()))
  const byName = (aliases) => {
    const set = aliases.map(a => a.toLowerCase())
    return cols.find(c => set.includes(String(c.columnName).toLowerCase()))
      || cols.find(c => {
        const comment = String(c.columnComment || '')
        return aliases.some(a => comment.includes(a))
      })
  }
  const titleCol = byName(['title', 'name', 'user_name', 'username', 'nick_name', 'nickname', '名称', '标题', '姓名'])
  const phoneCol = byName(['phonenumber', 'phone', 'mobile', 'tel', '手机', '电话'])
  const emailCol = byName(['email', 'mail', '邮箱'])
  const sexCol = byName(['sex', 'gender', '性别'])
  const avatarCol = byName(['avatar', '头像'])

  const rows = []
  const usedBiz = new Set()

  if (titleCol) {
    usedBiz.add(titleCol.columnName)
    rows.push({
      formKey: titleCol.columnName,
      userField: 'userName',
      bizColumn: titleCol.columnName,
      writeOnRegister: true,
      syncOnBizUpdate: false
    })
    rows.push({
      formKey: titleCol.columnName,
      userField: 'nickName',
      bizColumn: titleCol.columnName,
      writeOnRegister: true,
      syncOnBizUpdate: true
    })
  } else {
    rows.push({
      formKey: 'username',
      userField: 'userName',
      bizColumn: '',
      writeOnRegister: true,
      syncOnBizUpdate: false
    })
    rows.push({
      formKey: 'nickname',
      userField: 'nickName',
      bizColumn: '',
      writeOnRegister: true,
      syncOnBizUpdate: false
    })
  }

  rows.push({
    formKey: 'password',
    userField: 'password',
    bizColumn: '',
    writeOnRegister: true,
    syncOnBizUpdate: false
  })
  rows.push({
    formKey: 'confirmPassword',
    userField: '',
    bizColumn: '',
    writeOnRegister: false,
    syncOnBizUpdate: false
  })

  if (phoneCol) {
    usedBiz.add(phoneCol.columnName)
    rows.push({
      formKey: phoneCol.columnName,
      userField: 'phonenumber',
      bizColumn: phoneCol.columnName,
      writeOnRegister: true,
      syncOnBizUpdate: true
    })
  } else if (form.value.smsEnabled === '1') {
    rows.push({
      formKey: 'phonenumber',
      userField: 'phonenumber',
      bizColumn: '',
      writeOnRegister: true,
      syncOnBizUpdate: false
    })
  }
  if (emailCol) {
    usedBiz.add(emailCol.columnName)
    rows.push({
      formKey: emailCol.columnName,
      userField: 'email',
      bizColumn: emailCol.columnName,
      writeOnRegister: true,
      syncOnBizUpdate: true
    })
  }
  if (sexCol) {
    usedBiz.add(sexCol.columnName)
    rows.push({
      formKey: sexCol.columnName,
      userField: 'sex',
      bizColumn: sexCol.columnName,
      writeOnRegister: true,
      syncOnBizUpdate: true
    })
  }
  if (avatarCol) {
    usedBiz.add(avatarCol.columnName)
    rows.push({
      formKey: avatarCol.columnName,
      userField: 'avatar',
      bizColumn: avatarCol.columnName,
      writeOnRegister: true,
      syncOnBizUpdate: true
    })
  }

  // 其余业务列：仅写业务表，不绑用户字段，便于再手动挂映射
  cols.forEach(c => {
    if (usedBiz.has(c.columnName)) return
    rows.push({
      formKey: c.columnName,
      userField: '',
      bizColumn: c.columnName,
      writeOnRegister: true,
      syncOnBizUpdate: false
    })
  })

  // 关联列：业务表有 user_id 则沿用
  const link = (columns || []).find(c => String(c.columnName).toLowerCase() === 'user_id')
  form.value.userLinkColumn = link ? link.columnName : 'user_id'
  mappingRows.value = rows
}

function loadBizColumns(modelId, autoMap = false) {
  return listModelColumnWithParam({ tableId: modelId }).then(res => {
    const data = res.data
    bizColumns.value = data?.records || data || res.rows || []
    if (autoMap) {
      autoMapFromColumns(bizColumns.value)
      proxy.$modal.msgSuccess('已根据模块字段自动生成映射，可继续手动调整')
    }
  })
}

function parseJsonArray(val) {
  if (!val) return []
  if (Array.isArray(val)) return val
  try {
    const arr = JSON.parse(val)
    return Array.isArray(arr) ? arr : []
  } catch (e) {
    return []
  }
}

/** 角色 ID 统一为字符串，与 Long→String 序列化后的 option value 对齐，避免回显成裸 ID */
function parseRoleIdList(val) {
  return parseJsonArray(val)
    .map(id => (id == null || id === '' ? '' : String(id)))
    .filter(id => id !== '')
}

function parseJsonObject(val) {
  if (!val) return {}
  if (typeof val === 'object') return val
  try {
    return JSON.parse(val) || {}
  } catch (e) {
    return {}
  }
}

function loadOptions() {
  deptTreeSelect().then(res => { deptOptions.value = res.data || [] })
  listRole({ pageNum: 1, pageSize: 200, status: '0' }).then(res => {
    // 注册默认角色不允许选择超管（id=1 或 roleKey=admin）
    roleOptions.value = (res.rows || []).filter(r => String(r.id) !== '1' && r.roleKey !== 'admin')
  })
}

loadOptions()
getList()
</script>

<style scoped>
.cfg-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
}
.cfg-tip.inline {
  margin-top: 0;
}
.cfg-tip code {
  padding: 0 4px;
  margin-left: 2px;
  border-radius: 3px;
  background: #f5f7fa;
  color: #606266;
  font-size: 12px;
}
.register-form-body {
  max-height: calc(92vh - 140px);
  overflow-y: auto;
  padding-right: 4px;
}
.form-section {
  margin-bottom: 16px;
  padding: 14px 16px 4px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  background: #fafbfc;
}
.form-section-title {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin: 0 0 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid #ebeef5;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.form-section-extra {
  font-size: 12px;
  font-weight: 400;
  color: #909399;
}
.form-section-collapse {
  padding-bottom: 0;
  border: 1px solid #ebeef5;
}
.form-section-collapse.el-collapse,
.form-section-collapse :deep(.el-collapse-item),
.form-section-collapse :deep(.el-collapse-item__wrap) {
  border: none;
}
.form-section-collapse :deep(.el-collapse-item__header) {
  height: auto;
  min-height: 40px;
  line-height: 1.4;
  background: transparent;
  border-bottom: none;
}
.form-section-collapse :deep(.el-collapse-item__wrap) {
  background: transparent;
}
.form-section-collapse :deep(.el-collapse-item__content) {
  padding-bottom: 4px;
}
.form-section-title-collapse {
  margin: 0;
  padding-bottom: 0;
  border-bottom: none;
  flex: 1;
  pointer-events: none;
}
.full-width-item :deep(.el-form-item__content) {
  display: block;
  width: 100%;
}
.block-item :deep(.el-form-item__content) {
  display: block;
  width: 100%;
}
.block-panel {
  width: 100%;
}
.module-toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px 12px;
  margin-bottom: 8px;
}
.inner-table {
  width: 100%;
  background: #fff;
}
</style>

<style>
/* dialog 内容区由内部表单滚动，避免双滚动条 */
.visitor-register-dialog .el-dialog__body {
  padding-top: 12px;
  padding-bottom: 8px;
}
</style>
