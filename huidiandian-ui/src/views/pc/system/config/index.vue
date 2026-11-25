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
         <el-tab-pane label="地图配置" name="mapConfig">
            <div v-loading="mapLoading" style="margin-top: 15px; max-width: 1000px;">
               <el-alert
                  title="系统支持接入高德地图、百度地图、天地图、超图（SuperMap）四大平台。可在下方分别配置各平台的接入密钥与服务地址，并单选启用其中一个平台，或选择全部关闭。"
                  type="info"
                  :closable="false"
                  show-icon
                  style="margin-bottom: 20px;"
               />

               <el-form ref="mapConfigRef" :model="mapConfigForm" label-width="140px">
                  <el-card shadow="never" style="margin-bottom: 20px; border-radius: 8px;">
                     <template #header>
                        <div style="display: flex; align-items: center; justify-content: space-between;">
                           <span style="font-weight: 600; font-size: 15px;">当前启用地图平台</span>
                           <el-tag :type="mapConfigForm.activeProvider === 'none' ? 'info' : 'success'" effect="dark">
                              {{ getProviderLabel(mapConfigForm.activeProvider) }}
                           </el-tag>
                        </div>
                     </template>
                     <el-form-item label="启用选择" prop="activeProvider">
                        <el-radio-group v-model="mapConfigForm.activeProvider" size="large">
                           <el-radio-button value="none">全部关闭</el-radio-button>
                           <el-radio-button value="amap">高德地图</el-radio-button>
                           <el-radio-button value="baidu">百度地图</el-radio-button>
                           <el-radio-button value="tianditu">天地图</el-radio-button>
                           <el-radio-button value="supermap">超图 (SuperMap)</el-radio-button>
                        </el-radio-group>
                        <div style="color: #909399; font-size: 13px; margin-top: 8px;">
                           {{ getProviderDesc(mapConfigForm.activeProvider) }}
                        </div>
                     </el-form-item>
                  </el-card>

                  <!-- 全部关闭提示卡片 -->
                  <el-card v-show="mapConfigForm.activeProvider === 'none'" shadow="never" style="margin-bottom: 20px; border-radius: 8px; text-align: center; padding: 24px 0; color: #909399;">
                     <el-icon size="40" color="#909399"><CircleClose /></el-icon>
                     <div style="margin-top: 10px; font-size: 14px;">当前已选择【全部关闭】，保存后系统将停用所有地图展示与选点组件</div>
                  </el-card>

                  <!-- 高德地图卡片 -->
                  <el-card v-show="mapConfigForm.activeProvider === 'amap'" shadow="never" style="margin-bottom: 20px; border-radius: 8px; border-color: #409EFF;">
                     <template #header>
                        <div style="display: flex; align-items: center; justify-content: space-between;">
                           <span style="font-weight: 600;">高德地图配置 (AMap)</span>
                           <el-tag type="success" size="small">当前已启用</el-tag>
                        </div>
                     </template>
                     <el-form-item label="Web端 Key" prop="amap.key">
                        <el-input v-model="mapConfigForm.amap.key" placeholder="高德开放平台申请的 Web 端 (JS API) Key" clearable style="width: 500px" />
                     </el-form-item>
                     <el-form-item label="安全密钥 (Code)" prop="amap.securityJsCode">
                        <el-input v-model="mapConfigForm.amap.securityJsCode" placeholder="高德 Web 端安全密钥 securityJsCode（若申请时配置了安全密钥必填）" clearable style="width: 500px" />
                     </el-form-item>
                  </el-card>

                  <!-- 百度地图卡片 -->
                  <el-card v-show="mapConfigForm.activeProvider === 'baidu'" shadow="never" style="margin-bottom: 20px; border-radius: 8px; border-color: #409EFF;">
                     <template #header>
                        <div style="display: flex; align-items: center; justify-content: space-between;">
                           <span style="font-weight: 600;">百度地图配置 (Baidu Map)</span>
                           <el-tag type="success" size="small">当前已启用</el-tag>
                        </div>
                     </template>
                     <el-form-item label="开发者 AK" prop="baidu.ak">
                        <el-input v-model="mapConfigForm.baidu.ak" placeholder="百度地图开放平台申请的浏览器端 Access Key (AK)" clearable style="width: 500px" />
                     </el-form-item>
                  </el-card>

                  <!-- 天地图卡片 -->
                  <el-card v-show="mapConfigForm.activeProvider === 'tianditu'" shadow="never" style="margin-bottom: 20px; border-radius: 8px; border-color: #409EFF;">
                     <template #header>
                        <div style="display: flex; align-items: center; justify-content: space-between;">
                           <span style="font-weight: 600;">天地图配置 (Tianditu)</span>
                           <el-tag type="success" size="small">当前已启用</el-tag>
                        </div>
                     </template>
                     <el-form-item label="服务密钥 (tk)" prop="tianditu.tk">
                        <el-input v-model="mapConfigForm.tianditu.tk" placeholder="国家地理信息公共服务平台 (天地图) 浏览器端 token 密钥" clearable style="width: 500px" />
                     </el-form-item>
                  </el-card>

                  <!-- 超图 (SuperMap) 卡片 -->
                  <el-card v-show="mapConfigForm.activeProvider === 'supermap'" shadow="never" style="margin-bottom: 20px; border-radius: 8px; border-color: #409EFF;">
                     <template #header>
                        <div style="display: flex; align-items: center; justify-content: space-between;">
                           <span style="font-weight: 600;">超图配置 (SuperMap)</span>
                           <el-tag type="success" size="small">当前已启用</el-tag>
                        </div>
                     </template>
                     <el-form-item label="服务地址 (URL)" prop="supermap.serverUrl">
                        <el-input v-model="mapConfigForm.supermap.serverUrl" placeholder="SuperMap iServer REST 地图服务地址，如 http://localhost:8090/iserver/services/map-world/rest/maps/World" clearable style="width: 500px" />
                     </el-form-item>
                     <el-form-item label="访问密钥 (Token)" prop="supermap.token">
                        <el-input v-model="mapConfigForm.supermap.token" placeholder="可选，如开启了安全认证请填写访问 Token" clearable style="width: 500px" />
                     </el-form-item>
                  </el-card>

                  <el-form-item>
                     <el-button type="primary" :loading="mapSaving" @click="saveMapConfig">保存地图配置</el-button>
                     <el-button @click="loadMapConfig">重新加载</el-button>
                     <el-button type="info" plain @click="openMapPreview">测试/预览地图</el-button>
                  </el-form-item>
               </el-form>
            </div>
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

      <!-- 地图预览测试弹窗 -->
      <el-dialog title="地图服务预览测试" v-model="previewVisible" width="750px" append-to-body destroy-on-close @opened="handlePreviewOpened" @closed="handlePreviewClosed">
         <div v-if="mapConfigForm.activeProvider === 'none'" style="text-align: center; padding: 40px 0; color: #909399;">
            <el-icon size="48" color="#909399"><CircleClose /></el-icon>
            <div style="margin-top: 15px; font-size: 16px;">当前系统已设置为【全部关闭】，地图服务已停用</div>
         </div>
         <div v-else>
            <div style="margin-bottom: 10px; display: flex; align-items: center; justify-content: space-between;">
               <span>当前预览平台：<el-tag type="success">{{ getProviderLabel(mapConfigForm.activeProvider) }}</el-tag></span>
               <span style="font-size: 12px; color: #909399;">若地图未能成功渲染，请检查对应平台的密钥与地址配置</span>
            </div>
            <div style="width: 100%; height: 420px; border: 1px solid #dcdfe6; border-radius: 6px; position: relative; overflow: hidden;">
               <div id="config-map-preview-container" style="width: 100%; height: 100%;"></div>
               <div v-if="previewLoading" style="position: absolute; top: 0; left: 0; right: 0; bottom: 0; display: flex; align-items: center; justify-content: center; background: rgba(255,255,255,0.7); z-index: 10;">
                  <span>地图加载中...</span>
               </div>
            </div>
         </div>
         <template #footer>
            <div class="dialog-footer">
               <el-button @click="closeMapPreview">关 闭</el-button>
            </div>
         </template>
      </el-dialog>
   </div>
</template>

<script setup name="Config">
import { listConfig, getConfig, delConfig, addConfig, updateConfig, refreshCache, getConfigKey, updateConfigByKey } from "@/api/system/config"
import { useTableRowSelection } from "@/utils/tableRowSelection"
import {
  MAP_CONFIG_KEY,
  DEFAULT_MAP_CONFIG,
  MAP_PROVIDERS,
  loadMapSdk,
  syncGlobalMapConfig
} from "@/utils/mapConfig"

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

// 地图配置相关
const mapLoading = ref(false)
const mapSaving = ref(false)
const previewVisible = ref(false)
const previewLoading = ref(false)
const mapConfigForm = ref({
  activeProvider: 'amap',
  amap: {
    key: DEFAULT_MAP_CONFIG.amap.key,
    securityJsCode: DEFAULT_MAP_CONFIG.amap.securityJsCode
  },
  baidu: {
    ak: ''
  },
  tianditu: {
    tk: ''
  },
  supermap: {
    serverUrl: '',
    token: ''
  }
})

function getProviderLabel(val) {
  const item = MAP_PROVIDERS.find(p => p.value === val)
  return item ? item.label : (val === 'none' ? '全部关闭' : val)
}

function getProviderDesc(val) {
  const item = MAP_PROVIDERS.find(p => p.value === val)
  return item ? item.desc : ''
}

/** 加载地图配置 */
function loadMapConfig() {
  mapLoading.value = true
  getConfigKey(MAP_CONFIG_KEY).then(res => {
    const raw = res.msg || ''
    if (!raw) return
    try {
      const parsed = JSON.parse(raw)
      mapConfigForm.value = {
        activeProvider: parsed.activeProvider || 'none',
        amap: {
          key: parsed.amap?.key || DEFAULT_MAP_CONFIG.amap.key,
          securityJsCode: parsed.amap?.securityJsCode || DEFAULT_MAP_CONFIG.amap.securityJsCode
        },
        baidu: {
          ak: parsed.baidu?.ak || ''
        },
        tianditu: {
          tk: parsed.tianditu?.tk || ''
        },
        supermap: {
          serverUrl: parsed.supermap?.serverUrl || '',
          token: parsed.supermap?.token || ''
        }
      }
      syncGlobalMapConfig(mapConfigForm.value)
    } catch (e) {
      proxy.$modal.msgError('地图配置格式解析异常，请检查 sys.map.config')
    }
  }).finally(() => {
    mapLoading.value = false
  })
}

/** 保存地图配置 */
function saveMapConfig() {
  const payload = {
    activeProvider: mapConfigForm.value.activeProvider || 'none',
    amap: {
      key: (mapConfigForm.value.amap?.key || '').trim(),
      securityJsCode: (mapConfigForm.value.amap?.securityJsCode || '').trim()
    },
    baidu: {
      ak: (mapConfigForm.value.baidu?.ak || '').trim()
    },
    tianditu: {
      tk: (mapConfigForm.value.tianditu?.tk || '').trim()
    },
    supermap: {
      serverUrl: (mapConfigForm.value.supermap?.serverUrl || '').trim(),
      token: (mapConfigForm.value.supermap?.token || '').trim()
    }
  }

  // 基础校验
  if (payload.activeProvider === 'amap' && !payload.amap.key) {
    return proxy.$modal.msgWarning('启用高德地图时，必须填写 Web 端 Key')
  }
  if (payload.activeProvider === 'baidu' && !payload.baidu.ak) {
    return proxy.$modal.msgWarning('启用百度地图时，必须填写开发者 AK')
  }
  if (payload.activeProvider === 'tianditu' && !payload.tianditu.tk) {
    return proxy.$modal.msgWarning('启用天地图时，必须填写服务密钥 tk')
  }
  if (payload.activeProvider === 'supermap' && !payload.supermap.serverUrl) {
    return proxy.$modal.msgWarning('启用超图时，必须填写服务地址 URL')
  }

  mapSaving.value = true
  updateConfigByKey({
    configKey: MAP_CONFIG_KEY,
    configValue: JSON.stringify(payload)
  }).then(() => {
    proxy.$modal.msgSuccess('地图配置保存成功')
    syncGlobalMapConfig(payload)
  }).finally(() => {
    mapSaving.value = false
  })
}

function openMapPreview() {
  previewVisible.value = true
}

function closeMapPreview() {
  previewVisible.value = false
}

let previewMapInstance = null

function destroyPreviewMap() {
  if (previewMapInstance) {
    try {
      if (typeof previewMapInstance.destroy === 'function') {
        previewMapInstance.destroy()
      } else if (typeof previewMapInstance.remove === 'function') {
        previewMapInstance.remove()
      }
    } catch (e) {
      console.warn('[MapConfig] 销毁预览地图失败', e)
    }
    previewMapInstance = null
  }
  const container = document.getElementById('config-map-preview-container')
  if (container) {
    container.innerHTML = ''
  }
}

function handlePreviewClosed() {
  destroyPreviewMap()
  previewLoading.value = false
}

function handlePreviewOpened() {
  if (mapConfigForm.value.activeProvider === 'none') {
    return
  }
  destroyPreviewMap()
  previewLoading.value = true

  // 同步当前表单参数以供 loadMapSdk 读取
  syncGlobalMapConfig(mapConfigForm.value)

  loadMapSdk(mapConfigForm.value.activeProvider).then(sdk => {
    previewLoading.value = false
    try {
      const container = document.getElementById('config-map-preview-container')
      if (!container || !previewVisible.value) {
        return
      }
      if (mapConfigForm.value.activeProvider === 'amap') {
        previewMapInstance = new sdk.Map('config-map-preview-container', {
          zoom: 11,
          center: [116.397428, 39.90923]
        })
      } else if (mapConfigForm.value.activeProvider === 'baidu') {
        const BMapClass = window.BMapGL || window.BMap
        previewMapInstance = new BMapClass.Map('config-map-preview-container')
        const pt = new BMapClass.Point(116.404, 39.915)
        previewMapInstance.centerAndZoom(pt, 12)
        previewMapInstance.enableScrollWheelZoom(true)
      } else if (mapConfigForm.value.activeProvider === 'tianditu') {
        previewMapInstance = new sdk.Map('config-map-preview-container')
        previewMapInstance.centerAndZoom(new sdk.LngLat(116.40769, 39.89945), 12)
      } else if (mapConfigForm.value.activeProvider === 'supermap') {
        const L = sdk.L
        const SuperMap = sdk.SuperMap
        if (L && SuperMap) {
          previewMapInstance = L.map('config-map-preview-container', {
            center: [39.9, 116.4],
            maxZoom: 18,
            zoom: 11
          })
          new SuperMap.TiledMapLayer(sdk.serverUrl).addTo(previewMapInstance)
        }
      }
    } catch (err) {
      proxy.$modal.msgError('地图实例渲染失败: ' + err.message)
    }
  }).catch(err => {
    previewLoading.value = false
    proxy.$modal.msgError(err.message || '地图 SDK 加载失败')
  })
}

getList()
loadTabConfig()
loadSmsConfig()
loadMapConfig()
</script>
