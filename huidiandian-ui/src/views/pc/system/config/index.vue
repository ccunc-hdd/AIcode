<template>
   <div class="app-container">
      <el-tabs v-model="activeTab">
         <el-tab-pane label="参数列表" name="list">
            <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="lc-query-form">
               <el-form-item prop="configName">
                  <el-input v-model="queryParams.configName" placeholder="请输入参数名称" clearable
                     @keyup.enter="handleQuery" />
               </el-form-item>
               <el-form-item prop="configKey">
                  <el-input v-model="queryParams.configKey" placeholder="请输入参数键名" clearable
                     @keyup.enter="handleQuery" />
               </el-form-item>
               <el-form-item prop="configType">
                  <el-select v-model="queryParams.configType" placeholder="请选择系统内置" clearable>
                     <el-option label="全部" value="" />
                     <el-option v-for="dict in sys_yes_no" :key="dict.value" :label="dict.label" :value="dict.value" />
                  </el-select>
               </el-form-item>
               <el-form-item class="is-range">
                  <el-date-picker v-model="dateRange" value-format="YYYY-MM-DD" type="daterange" range-separator="-"
                     start-placeholder="开始日期" end-placeholder="结束日期"></el-date-picker>
               </el-form-item>
            </el-form>

            <div class="lc-operation-toolbar mb8">
               <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
               <el-button icon="Refresh" @click="resetQuery">重置</el-button>
               <el-button type="primary" plain icon="Plus" @click="handleAdd"
                  v-hasPermi="['system:config:add']">添加</el-button>
               <el-button type="success" plain icon="Edit" :disabled="single" @click="handleUpdate"
                  v-hasPermi="['system:config:edit']">修改</el-button>
               <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete"
                  v-hasPermi="['system:config:remove']">删除</el-button>
               <el-button type="warning" plain icon="Download" @click="handleExport"
                  v-hasPermi="['system:config:export']">导出</el-button>
               <el-button type="danger" plain icon="Refresh" @click="handleRefreshCache"
                  v-hasPermi="['system:config:remove']">刷新缓存</el-button>
               <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
            </div>

            <el-table ref="rowSelectionTableRef" v-loading="loading" :data="configList" style="width: 100%"
               @selection-change="handleSelectionChange" @row-click="handleTableRowClick">
               <el-table-column type="selection" width="55" align="left" />
               <el-table-column type="index" label="序号" width="70" align="left" />
               <el-table-column label="参数名称" align="left" prop="configName" :show-overflow-tooltip="true">
                  <template #default="scope">
                     <el-button link type="primary" @click="handleUpdate(scope.row)">{{ scope.row.configName
                     }}</el-button>
                  </template>
               </el-table-column>
               <el-table-column label="参数键名" align="left" prop="configKey" width="260"
                  :show-overflow-tooltip="true" />
               <el-table-column label="系统内置" align="left" prop="configType" width="100">
                  <template #default="scope">
                     <dict-tag :options="sys_yes_no" :value="scope.row.configType" />
                  </template>
               </el-table-column>
               <el-table-column label="创建时间" align="left" prop="createTime" width="180">
                  <template #default="scope">
                     <span>{{ parseTime(scope.row.createTime) }}</span>
                  </template>
               </el-table-column>
            </el-table>

            <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
               v-model:limit="queryParams.pageSize" @pagination="getList" />
         </el-tab-pane>
         <el-tab-pane label="页签配置" name="tabConfig">
            <el-form ref="tabConfigRef" :model="tabConfigForm" label-width="120px" style="margin-top: 20px;">
               <el-form-item label="登录跳转" prop="loginJump">
                  <el-radio-group v-model="tabConfigForm.loginJump">
                     <el-radio value="启用">启用</el-radio>
                     <el-radio value="不启用">不启用</el-radio>
                  </el-radio-group>
                  <div style="color: #909399; font-size: 12px; margin-top: 4px;">
                     根据"登录跳转"的配置，登录后跳转到指定网址
                  </div>
               </el-form-item>
               <el-form-item label="首页页签" prop="homeTab">
                  <el-radio-group v-model="tabConfigForm.homeTab">
                     <el-radio value="显示">显示</el-radio>
                     <el-radio value="不显示">不显示</el-radio>
                  </el-radio-group>
                  <div style="color: #909399; font-size: 12px; margin-top: 4px;">
                     是否展示首页页签
                  </div>
               </el-form-item>
               <el-form-item label="跳转网址" prop="jumpUrl" v-if="tabConfigForm.loginJump === '启用'">
                  <el-input v-model="tabConfigForm.jumpUrl" placeholder="登录后跳转的网址，为空则跳转默认首页" clearable style="width: 400px" />
                  <div style="color: #909399; font-size: 12px; margin-top: 4px;">
                     登录跳转启用时生效，填写完整网址（如 https://example.com）
                  </div>
               </el-form-item>
               <el-form-item>
                  <el-button type="primary" @click="saveTabConfig">保存配置</el-button>
               </el-form-item>
            </el-form>
         </el-tab-pane>
         <el-tab-pane label="短信配置" name="smsConfig">
            <el-form ref="smsConfigRef" :model="smsConfigForm" :rules="smsConfigRules" label-width="120px" style="margin-top: 20px;" v-loading="smsLoading">
               <el-form-item label="API 账号" prop="username">
                  <el-input v-model="smsConfigForm.username" placeholder="创蓝云智 API 账号" clearable style="width: 400px" />
               </el-form-item>
               <el-form-item label="API 密码" prop="password">
                  <el-input v-model="smsConfigForm.password" type="password" show-password placeholder="创蓝云智 API 密码" clearable style="width: 400px" />
               </el-form-item>
               <el-form-item label="默认模板 ID" prop="templateId">
                  <el-input v-model="smsConfigForm.templateId" placeholder="默认短信模板 ID" clearable style="width: 400px" />
                  <div style="color: #909399; font-size: 12px; margin-top: 4px;">
                     发送短信时未指定模板则使用此默认模板
                  </div>
               </el-form-item>
               <el-form-item label="短信签名" prop="signature">
                  <el-input v-model="smsConfigForm.signature" placeholder="如：北京苏柏亚科技有限公司（可空）" clearable style="width: 400px" />
               </el-form-item>
               <el-form-item label="接口地址" prop="apiUrl">
                  <el-input v-model="smsConfigForm.apiUrl" placeholder="可空，默认创蓝模板短信接口" clearable style="width: 400px" />
                  <div style="color: #909399; font-size: 12px; margin-top: 4px;">
                     默认：https://smssh.253.com/msg/sms/v2/tpl/send
                  </div>
               </el-form-item>
               <el-form-item>
                  <el-button type="primary" :loading="smsSaving" @click="saveSmsConfig">保存配置</el-button>
                  <el-button @click="loadSmsConfig">重新加载</el-button>
               </el-form-item>
            </el-form>
         </el-tab-pane>
      </el-tabs>

      <!-- 添加或修改参数配置对话框 -->
      <el-dialog :title="title" v-model="open" width="500px" append-to-body>
         <el-form ref="configRef" :model="form" :rules="rules" label-width="80px">
            <el-form-item label="参数名称" prop="configName">
               <el-input v-model="form.configName" placeholder="请输入参数名称" />
            </el-form-item>
            <el-form-item label="参数键名" prop="configKey">
               <el-input v-model="form.configKey" placeholder="请输入参数键名" />
            </el-form-item>
            <el-form-item label="参数键值" prop="configValue">
               <el-input v-model="form.configValue" type="textarea" placeholder="请输入参数键值" />
            </el-form-item>
            <el-form-item label="系统内置" prop="configType">
               <el-radio-group v-model="form.configType">
                  <el-radio v-for="dict in sys_yes_no" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
               </el-radio-group>
            </el-form-item>
            <el-form-item label="备注" prop="remark">
               <el-input v-model="form.remark" type="textarea" placeholder="请输入内容" />
            </el-form-item>
         </el-form>
         <template #footer>
            <div class="dialog-footer">
               <el-button type="primary" @click="submitForm">确 定</el-button>
               <el-button @click="cancel">取 消</el-button>
            </div>
         </template>
      </el-dialog>
   </div>
</template>

<script setup name="Config">
import { listConfig, getConfig, delConfig, addConfig, updateConfig, refreshCache, getConfigKey, updateConfigByKey } from "@/api/system/config"
import { useTableRowSelection } from "@/utils/tableRowSelection"

const { rowSelectionTableRef, handleTableRowClick } = useTableRowSelection()
const { proxy } = getCurrentInstance()
const { sys_yes_no } = proxy.useDict("sys_yes_no")

const configList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")
const dateRange = ref([])

// 页签配置
const activeTab = ref('list')
const tabConfigForm = ref({
  loginJump: '启用',
  homeTab: '显示',
  jumpUrl: ''
})

// 短信配置（sys.sms.account JSON）
const SMS_CONFIG_KEY = 'sys.sms.account'
const SMS_DEFAULT_API_URL = 'https://smssh.253.com/msg/sms/v2/tpl/send'
const smsLoading = ref(false)
const smsSaving = ref(false)
const smsConfigForm = ref({
  username: '',
  password: '',
  templateId: '',
  signature: '',
  apiUrl: SMS_DEFAULT_API_URL
})
const smsConfigRules = {
  username: [{ required: true, message: 'API 账号不能为空', trigger: 'blur' }],
  password: [{ required: true, message: 'API 密码不能为空', trigger: 'blur' }]
}

const data = reactive({
   form: {},
   queryParams: {
      pageNum: 1,
      pageSize: 10,
      configName: undefined,
      configKey: undefined,
      configType: undefined
   },
   rules: {
      configName: [{ required: true, message: "参数名称不能为空", trigger: "blur" }],
      configKey: [{ required: true, message: "参数键名不能为空", trigger: "blur" }],
      configValue: [{ required: true, message: "参数键值不能为空", trigger: "blur" }]
   }
})

const { queryParams, form, rules } = toRefs(data)

/** 查询参数列表 */
function getList() {
   loading.value = true
   listConfig(proxy.addDateRange(queryParams.value, dateRange.value)).then(response => {
      configList.value = response.rows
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
      configKey: undefined,
      configValue: undefined,
      configType: "Y",
      remark: undefined
   }
   proxy.resetForm("configRef")
}

/** 搜索按钮操作 */
function handleQuery() {
   queryParams.value.pageNum = 1
   getList()
}

/** 重置按钮操作 */
function resetQuery() {
   dateRange.value = []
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
   title.value = "添加参数"
}

/** 修改按钮操作 */
function handleUpdate(row) {
   reset()
   const configId = row.id || ids.value
   getConfig(configId).then(response => {
      form.value = response.data
      open.value = true
      title.value = "修改参数"
   })
}

/** 提交按钮 */
function submitForm() {
   proxy.$refs["configRef"].validate(valid => {
      if (valid) {
         if (form.value.id != undefined) {
            updateConfig(form.value).then(response => {
               proxy.$modal.msgSuccess("修改成功")
               open.value = false
               getList()
            })
         } else {
            addConfig(form.value).then(response => {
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
   const deleteIds = row.id || ids.value
   proxy.$modal.confirm('是否确认删除参数编号为"' + deleteIds + '"的数据项？').then(function () {
      return delConfig(deleteIds)
   }).then(() => {
      getList()
      proxy.$modal.msgSuccess("删除成功")
   }).catch(() => { })
}

/** 导出按钮操作 */
function handleExport() {
   proxy.download("system/config/export", {
      ...queryParams.value
   }, `config_${new Date().getTime()}.xlsx`)
}

/** 刷新缓存按钮操作 */
function handleRefreshCache() {
   refreshCache().then(() => {
      proxy.$modal.msgSuccess("刷新缓存成功")
   })
}

/** 加载页签配置 */
function loadTabConfig() {
  getConfigKey('sys.login.jump').then(res => {
    if (res.msg) {
      tabConfigForm.value.loginJump = res.msg
    }
  })
  getConfigKey('sys.home.tab').then(res => {
    if (res.msg) {
      tabConfigForm.value.homeTab = res.msg
    }
  })
  getConfigKey('sys.login.jump.url').then(res => {
    if (res.msg) {
      tabConfigForm.value.jumpUrl = res.msg
    }
  })
}

/** 保存页签配置 */
function saveTabConfig() {
  updateConfigByKey({ configKey: 'sys.login.jump', configValue: tabConfigForm.value.loginJump }).then(() => {
    updateConfigByKey({ configKey: 'sys.home.tab', configValue: tabConfigForm.value.homeTab }).then(() => {
      updateConfigByKey({ configKey: 'sys.login.jump.url', configValue: tabConfigForm.value.jumpUrl }).then(() => {
        proxy.$modal.msgSuccess("保存成功")
      })
    })
  })
}

/** 加载短信配置 */
function loadSmsConfig() {
  smsLoading.value = true
  getConfigKey(SMS_CONFIG_KEY).then(res => {
    const raw = res.msg || ''
    if (!raw) {
      return
    }
    try {
      const parsed = JSON.parse(raw)
      smsConfigForm.value = {
        username: parsed.username || parsed.account || '',
        password: parsed.password || '',
        templateId: parsed.templateId || '',
        signature: parsed.signature || '',
        apiUrl: parsed.apiUrl || SMS_DEFAULT_API_URL
      }
    } catch (e) {
      proxy.$modal.msgError('短信配置不是合法 JSON，请检查参数列表中的 sys.sms.account')
    }
  }).finally(() => {
    smsLoading.value = false
  })
}

/** 保存短信配置 */
function saveSmsConfig() {
  proxy.$refs['smsConfigRef'].validate(valid => {
    if (!valid) {
      return
    }
    const payload = {
      username: (smsConfigForm.value.username || '').trim(),
      password: smsConfigForm.value.password || '',
      templateId: (smsConfigForm.value.templateId || '').trim(),
      signature: (smsConfigForm.value.signature || '').trim(),
      apiUrl: (smsConfigForm.value.apiUrl || '').trim() || SMS_DEFAULT_API_URL
    }
    smsSaving.value = true
    updateConfigByKey({
      configKey: SMS_CONFIG_KEY,
      configValue: JSON.stringify(payload)
    }).then(() => {
      proxy.$modal.msgSuccess('保存成功')
      smsConfigForm.value.apiUrl = payload.apiUrl
    }).finally(() => {
      smsSaving.value = false
    })
  })
}

getList()
loadTabConfig()
loadSmsConfig()
</script>
