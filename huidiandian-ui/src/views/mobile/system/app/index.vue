<template>
  <div class="app-page">
    <mobile-page-header title="我的应用" />

    <div class="page-body">
      <van-search v-model="queryParams.appName" placeholder="请输入应用名称" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <div class="search-box">
        <van-field v-model="queryParams.appKey" placeholder="请输入应用标识" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <div class="search-actions">
          <van-button type="primary" round size="small" class="search-btn" @click="handleQuery">查询</van-button>
          <van-button round size="small" class="search-btn" @click="resetQuery">重置</van-button>
        </div>
      </div>

      <!-- 行业领域筛选：树/字典结构不常驻，从左侧抽屉展开 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: !queryParams.industryField }" @click="selectIndustry(undefined)">全部</span>
        <span class="chip" :class="{ active: !!queryParams.industryField }" @click="industryDrawerVisible = true">
          <van-icon name="apps-o" size="14" />{{ industryFilterLabel }}
          <van-icon name="arrow-down" size="12" />
        </span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="app-list">
          <div v-for="app in appList" :key="app.appId" class="app-card">
            <div class="app-head">
              <span class="app-name">{{ app.appName }}</span>
              <van-tag plain :type="getStatusTagType(app.status)">{{ getStatusLabel(app.status) }}</van-tag>
            </div>
            <div class="app-meta">
              <span class="meta-item"><van-icon name="idcard" /> {{ app.appKey }}</span>
              <span class="meta-item"><van-icon name="apps-o" /> {{ getIndustryLabel(app.industryField) }}</span>
              <span class="meta-item"><van-icon name="user-o" /> {{ app.ownerName || '-' }}</span>
            </div>
            <div v-if="hasRowActions(app)" class="app-foot">
              <div class="app-actions">
                <van-button v-hasPermi="['system:app:enter']" size="small" round class="op-btn"
                  :disabled="app.status !== '1'" @click="handleEnter(app)">进入应用</van-button>
                <van-button v-hasPermi="['system:app:edit']" size="small" round class="op-btn"
                  @click="handleUpdate(app)">修改</van-button>
                <van-button v-hasPermi="['system:app:remove']" size="small" round class="op-btn danger"
                  @click="handleDelete(app)">删除</van-button>
                <van-popover v-if="getMoreActions(app).length" :show="moreAppId === app.appId"
                  :actions="getMoreActions(app)" placement="top-end"
                  @update:show="(v) => (moreAppId = v ? app.appId : null)"
                  @select="(action) => handleMoreSelect(action, app)">
                  <template #reference>
                    <van-button size="small" round class="op-btn">
                      更多操作<van-icon name="arrow-down" size="12" />
                    </van-button>
                  </template>
                </van-popover>
              </div>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && appList.length === 0" description="暂无应用数据" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && appList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 行业领域筛选抽屉（选择类条件：侧边弹出） -->
    <van-popup v-model:show="industryDrawerVisible" position="left" :style="{ width: '78%' }">
      <div class="industry-panel">
        <div class="industry-header">
          <h3>行业领域</h3>
          <van-icon name="cross" size="18" @click="industryDrawerVisible = false" />
        </div>
        <div class="industry-body">
          <div v-for="item in industryOptions" :key="item.text" class="industry-item"
            :class="{ active: (queryParams.industryField || '') === item.value }" @click="selectIndustry(item.value)">
            <span class="industry-label">{{ item.text }}</span>
            <van-icon v-if="(queryParams.industryField || '') === item.value" name="success" size="16"
              color="#3B82F6" />
          </div>
        </div>
      </div>
    </van-popup>

    <!-- 底部操作条 -->
    <div class="action-bar">
      <van-button v-hasPermi="['system:app:add']" type="primary" size="small" round icon="plus" class="add-btn"
        @click="handleAdd">添加应用</van-button>
    </div>

    <!-- 添加或修改应用 -->
    <van-popup v-model:show="open" position="bottom" round :style="{ height: '90%' }" @closed="handleFormClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="startDragHandle"
          @touchend.passive="(e) => endDragHandle(e, () => (open = false))">
          <span class="drag-indicator"></span>
          <h3>{{ title }}</h3>
          <van-icon name="cross" size="18" @click="open = false" />
        </div>

        <div class="panel-body">
          <van-form ref="appFormRef" class="app-form" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="form.appName" label="应用名称" placeholder="请输入应用名称" required
                :rules="[{ required: true, message: '应用名称不能为空' }]" />
              <van-field label="行业领域" required is-link readonly :model-value="form.industryField"
                :rules="[{ required: true, message: '行业领域不能为空' }]" @click="openIndustryPicker">
                <template #input>
                  <span class="picker-value" :class="{ placeholder: !form.industryField }">
                    {{ getIndustryLabel(form.industryField, '请选择行业领域') }}
                  </span>
                </template>
              </van-field>
              <van-field label="独立提示词">
                <template #input>
                  <van-radio-group v-model="form.isIndependentPrompt" direction="horizontal" class="radio-group">
                    <van-radio name="1">启用</van-radio>
                    <van-radio name="0">禁用</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field v-model="form.remark" label="备注" type="textarea" rows="3" maxlength="500"
                placeholder="DSH 业务系统标识，如 huidiandian" />
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="open = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 复制应用 -->
    <van-popup v-model:show="openCopy" position="bottom" round :style="{ height: '56%' }" @closed="handleCopyClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="startDragHandle"
          @touchend.passive="(e) => endDragHandle(e, () => (openCopy = false))">
          <span class="drag-indicator"></span>
          <h3>复制应用</h3>
          <van-icon name="cross" size="18" @click="openCopy = false" />
        </div>

        <div class="panel-body">
          <div class="tip-block warning">将复制源应用的数据库、配额和已发布前端页面。数据量较大时需要较长时间。</div>
          <van-form ref="copyFormRef" class="app-form" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="copyForm.sourceAppName" label="源应用" placeholder="-" disabled />
              <van-field v-model="copyForm.appName" label="新应用名称" placeholder="请输入新应用名称" maxlength="100"
                show-word-limit required :rules="[{ required: true, message: '新应用名称不能为空' }]" />
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" :disabled="copySubmitting"
            @click="openCopy = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="copySubmitting" @click="submitCopy">
            确定
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 管理应用配额 -->
    <van-popup v-model:show="openQuota" position="bottom" round :style="{ height: '66%' }" @closed="handleQuotaClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="startDragHandle"
          @touchend.passive="(e) => endDragHandle(e, () => (openQuota = false))">
          <span class="drag-indicator"></span>
          <h3>管理应用配额</h3>
          <van-icon name="cross" size="18" @click="openQuota = false" />
        </div>

        <div class="panel-body">
          <div class="tip-block warning">注意：配额修改将即时影响该租户的资源限制。</div>
          <van-form class="app-form" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field label="最大数据表数">
                <template #input>
                  <van-stepper v-model="quotaForm.maxTables" :min="1" :max="500" integer input-width="52px"
                    button-size="28px" />
                </template>
              </van-field>
              <van-field label="每表最大行数">
                <template #input>
                  <van-stepper v-model="quotaForm.maxRowsPerTable" :min="100" :step="1000" integer input-width="72px"
                    button-size="28px" />
                </template>
              </van-field>
              <van-field label="最大用户数">
                <template #input>
                  <van-stepper v-model="quotaForm.maxUsers" :min="1" integer input-width="52px" button-size="28px" />
                </template>
              </van-field>
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="openQuota = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="quotaSaving" @click="submitQuota">
            保存
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 只读从库配置 (读写分离) -->
    <van-popup v-model:show="openSlave" position="bottom" round :style="{ height: '80%' }" @closed="handleSlaveClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="startDragHandle"
          @touchend.passive="(e) => endDragHandle(e, () => (openSlave = false))">
          <span class="drag-indicator"></span>
          <h3>只读从库配置 (读写分离)</h3>
          <van-icon name="cross" size="18" @click="openSlave = false" />
        </div>

        <div class="panel-body">
          <div class="tip-block info">
            配置只读从库后，低代码模块的纯查询请求将自动切流到从库运行。如果不启用，请清空 URL 后保存。
          </div>
          <van-form class="app-form" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="slaveForm.dbSlaveUrl" label="从库 JDBC URL" type="textarea" rows="2" clearable
                placeholder="请输入从库 JDBC URL，例如 jdbc:mysql://192.168.1.51:3306/db_xxx?..." />
              <van-field v-model="slaveForm.dbSlaveUsername" label="从库用户名" clearable
                placeholder="为空则默认复用主库" />
              <van-field v-model="slaveForm.dbSlavePassword" label="从库密码" type="password" clearable
                placeholder="留空默认不修改密码，首次配置为空则复用主库" />
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="openSlave = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="slaveSaving" @click="submitSlave">
            确定
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 行业领域选择（表单） -->
    <van-popup v-model:show="industryPickerVisible" position="bottom" round @closed="syncIndustryPicker">
      <van-picker title="选择行业领域" :columns="industryColumns" :model-value="industryPickerValue"
        @confirm="handleIndustryConfirm" @cancel="industryPickerVisible = false" />
    </van-popup>
  </div>
</template>

<script setup name="MobileApp">
import { ref, reactive, computed, getCurrentInstance, onMounted, onUnmounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { listApp, getApp, delApp, addApp, copyApp, updateApp } from '@/api/system/app'
import { launchAppDevWorkbench } from '@/utils/dshLaunch'
import { getQuota, updateQuota } from '@/api/system/quota'
import request from '@/utils/request'
import useUserStore from '@/store/modules/user'
import { checkPermi } from '@/utils/permission'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()
const { sys_app_industry } = proxy.useDict('sys_app_industry')
const userStore = useUserStore()

const appList = ref([])
const loading = ref(true)
const refreshing = ref(false)
const total = ref(0)
const saving = ref(false)

const open = ref(false)
const openCopy = ref(false)
const openQuota = ref(false)
const openSlave = ref(false)
const copySubmitting = ref(false)
const quotaSaving = ref(false)
const slaveSaving = ref(false)
const title = ref('')

const appFormRef = ref(null)
const copyFormRef = ref(null)

/** 行业领域选择器（表单） */
const industryPickerVisible = ref(false)
const industryPickerValue = ref([])

const queryParams = reactive({
  pageNum: 1,
  pageSize: 15,
  appName: '',
  appKey: '',
  industryField: undefined
})

const form = ref({})
const copyForm = ref({})
const quotaForm = ref({})
const slaveForm = ref({})

let intervalId = null

const hasMore = computed(() => appList.value.length < total.value)

const industryColumns = computed(() =>
  sys_app_industry.value.map(item => ({ text: item.label, value: item.value }))
)

/** 行业领域筛选抽屉 */
const industryDrawerVisible = ref(false)

/** 行业领域筛选项：第一项固定「全部」 */
const industryOptions = computed(() => [
  { text: '全部', value: '' },
  ...sys_app_industry.value.map(item => ({ text: item.label, value: String(item.value) }))
])

/** 筛选入口文案：未选行业时显示条件名称，选中后显示选中项文本 */
const industryFilterLabel = computed(() =>
  queryParams.industryField ? getIndustryLabel(queryParams.industryField, '行业领域') : '行业领域'
)

/** 查询应用列表 */
function getList() {
  loading.value = true
  const params = { ...queryParams, ownerId: userStore.id }
  listApp(params).then(response => {
    const rows = response.rows || []
    total.value = response.total || 0
    appList.value = queryParams.pageNum === 1 ? rows : [...appList.value, ...rows]
    loading.value = false
    refreshing.value = false
    checkPolling()
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 存在「创建中」的应用时轮询刷新状态 */
function checkPolling() {
  const hasCreating = appList.value.some(app => app.status === '0')
  if (hasCreating && !intervalId) {
    intervalId = setInterval(() => {
      const params = { ...queryParams, ownerId: userStore.id }
      listApp(params).then(response => {
        appList.value = response.rows || []
        if (!appList.value.some(app => app.status === '0')) {
          clearInterval(intervalId)
          intervalId = null
        }
      })
    }, 3000)
  } else if (!hasCreating && intervalId) {
    clearInterval(intervalId)
    intervalId = null
  }
}

onUnmounted(() => {
  if (intervalId) {
    clearInterval(intervalId)
    intervalId = null
  }
})

function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

function resetQuery() {
  queryParams.appName = ''
  queryParams.appKey = ''
  queryParams.industryField = undefined
  handleQuery()
}

/** 行业领域选中：回填、关闭抽屉并触发查询；选「全部」清空筛选 */
function selectIndustry(value) {
  queryParams.industryField = value === '' ? undefined : value
  industryDrawerVisible.value = false
  handleQuery()
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  queryParams.pageNum = 1
  getList()
}

/** 字典取值 */
function getIndustryLabel(value, fallback = '-') {
  if (!value) {
    return fallback
  }
  const dict = sys_app_industry.value.find(item => item.value === value)
  return dict ? dict.label : fallback
}

function getStatusLabel(status) {
  if (status === '0') return '创建中...'
  if (status === '1') return '正常'
  if (status === '2') return '初始化失败'
  return '已停用'
}

function getStatusTagType(status) {
  if (status === '0') return 'warning'
  if (status === '1') return 'success'
  if (status === '2') return 'danger'
  return 'default'
}

/** 表单重置 */
function reset() {
  form.value = {
    appId: undefined,
    appKey: undefined,
    appName: undefined,
    industryField: undefined,
    dbUrl: undefined,
    frontendUrl: undefined,
    status: '0',
    isIndependentPrompt: '0',
    remark: '按照行业最佳实践进行设计和开发'
  }
  appFormRef.value && appFormRef.value.resetValidation()
}

/** 复制表单重置 */
function resetCopy() {
  copySubmitting.value = false
  copyForm.value = {}
  copyFormRef.value && copyFormRef.value.resetValidation()
}

/** 添加应用 */
function handleAdd() {
  reset()
  title.value = '添加微应用'
  open.value = true
}

/** 修改应用 */
function handleUpdate(row) {
  if (!row || !row.appId) {
    showToast('请选择一条应用数据')
    return
  }
  reset()
  getApp(row.appId).then(response => {
    form.value = response.data || {}
    title.value = '修改微应用'
    open.value = true
  }).catch(() => {
    showToast('应用数据加载失败')
  })
}

/** 表单弹层关闭后：重置并刷新背后数据 */
function handleFormClosed() {
  saving.value = false
  reset()
  getList()
}

/** 提交新增 / 修改应用 */
function submitForm() {
  appFormRef.value.validate().then(() => {
    saving.value = true
    if (form.value.appId != null) {
      updateApp(form.value).then(() => {
        showSuccessToast('修改成功')
        open.value = false
      }).catch(() => {
        saving.value = false
      })
    } else {
      addApp(form.value).then(() => {
        showSuccessToast('创建申请已提交，系统正在初始化，请稍候...')
        open.value = false
      }).catch(() => {
        saving.value = false
      })
    }
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

/** 删除应用 */
function handleDelete(row) {
  const appIds = row.appId
  const names = row.appName
  showConfirmDialog({
    title: '删除确认',
    message: '确认删除应用名称为"' + names + '"的数据项？ (物理库需要管理员手动清理)'
  }).then(() => {
    return delApp(appIds)
  }).then(() => {
    showSuccessToast('删除成功')
    getList()
  }).catch(() => {})
}

/** 进入应用 */
function handleEnter(row) {
  if (!row || row.status !== '1') {
    showToast('该应用当前状态不可进入')
    return
  }
  Promise.all([
    request({ url: '/system/config/configKey/sys.login.jump', method: 'get', headers: { 'X-App-Id': row.appKey } }),
    request({ url: '/system/config/configKey/sys.home.tab', method: 'get', headers: { 'X-App-Id': row.appKey } }),
    request({ url: '/system/config/configKey/sys.login.jump.url', method: 'get', headers: { 'X-App-Id': row.appKey } })
  ]).then(([jumpRes, tabRes, urlRes]) => {
    const loginJump = jumpRes.msg || '启用'
    const homeTab = tabRes.msg || '显示'
    const jumpUrl = urlRes.msg || ''

    // 以作用域键存入 sessionStorage（按 App-Id 隔离主/子系统配置）
    sessionStorage.setItem(`sys_login_jump_${row.appKey}`, loginJump)
    sessionStorage.setItem(`sys_home_tab_${row.appKey}`, homeTab)
    sessionStorage.setItem(`sys_login_jump_url_${row.appKey}`, jumpUrl)

    let url
    if (loginJump === '启用' && jumpUrl) {
      url = jumpUrl.startsWith('/') && !jumpUrl.startsWith('/app/') && !jumpUrl.startsWith('http')
        ? `/app/${row.appKey}${jumpUrl}`
        : jumpUrl
    } else {
      url = `/app/${row.appKey}/index`
    }
    showSuccessToast('正在进入子应用：' + row.appName)
    window.location.href = url
  }).catch(() => {
    showSuccessToast('正在进入子应用：' + row.appName)
    window.location.href = `/app/${row.appKey}/index`
  })
}

/** 应用开发：打开 DSH SSO 适配器 */
function handleDevelop(row) {
  launchAppDevWorkbench(row).then(url => {
    window.location.href = url
  }).catch(err => {
    showToast(err?.message || '打开应用开发工作台失败')
  })
}

/** 复制应用 */
function handleCopy(row) {
  copyForm.value = {
    sourceAppId: row.appId,
    sourceAppName: row.appName,
    appName: row.appName + '_副本'
  }
  openCopy.value = true
}

/** 复制弹层关闭后：重置并刷新背后数据 */
function handleCopyClosed() {
  resetCopy()
  getList()
}

/** 提交复制应用 */
function submitCopy() {
  copyFormRef.value.validate().then(() => {
    copySubmitting.value = true
    copyApp(copyForm.value.sourceAppId, { appName: copyForm.value.appName }).then(() => {
      showSuccessToast('复制申请已提交，系统正在复制数据库和前端页面...')
      openCopy.value = false
    }).finally(() => {
      copySubmitting.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

/** 管理应用配额 */
function handleQuota(row) {
  getQuota(row.appId).then(response => {
    const data = response.data || { appId: row.appId, maxTables: 50, maxRowsPerTable: 10000, maxUsers: 100 }
    quotaForm.value = {
      ...data,
      maxTables: Number(data.maxTables ?? 50),
      maxRowsPerTable: Number(data.maxRowsPerTable ?? 10000),
      maxUsers: Number(data.maxUsers ?? 100)
    }
    openQuota.value = true
  })
}

/** 提交配额修改 */
function submitQuota() {
  quotaSaving.value = true
  updateQuota(quotaForm.value).then(() => {
    showSuccessToast('配额修改成功')
    openQuota.value = false
  }).catch(() => {
    quotaSaving.value = false
  })
}

/** 配额弹层关闭后：刷新背后数据 */
function handleQuotaClosed() {
  quotaSaving.value = false
  getList()
}

/** 只读从库配置 */
function handleSlave(row) {
  getApp(row.appId).then(response => {
    const data = response.data || {}
    slaveForm.value = {
      appId: data.appId,
      dbSlaveUrl: data.dbSlaveUrl,
      dbSlaveUsername: data.dbSlaveUsername,
      dbSlavePassword: '' // 密码默认隐藏以防泄露，留空表示不修改密码
    }
    openSlave.value = true
  })
}

/** 提交从库只读配置 */
function submitSlave() {
  const submitData = { ...slaveForm.value }
  if (!submitData.dbSlavePassword) {
    // 密码留空则不传递该字段，避免后端将原密码覆盖
    delete submitData.dbSlavePassword
  }
  slaveSaving.value = true
  updateApp(submitData).then(() => {
    showSuccessToast('只读从库配置更新成功，连接池已无缝热重载')
    openSlave.value = false
  }).catch(() => {
    slaveSaving.value = false
  })
}

/** 从库配置弹层关闭后：刷新背后数据 */
function handleSlaveClosed() {
  slaveSaving.value = false
  getList()
}

/** 打开行业领域选择器 */
function openIndustryPicker() {
  industryPickerValue.value = form.value.industryField ? [form.value.industryField] : []
  industryPickerVisible.value = true
}

/** 选择器关闭后回填当前值，避免下次打开显示旧选择 */
function syncIndustryPicker() {
  industryPickerValue.value = form.value.industryField ? [form.value.industryField] : []
}

/** 行业领域选择确认 */
function handleIndustryConfirm({ selectedOptions }) {
  form.value.industryField = selectedOptions[0] ? selectedOptions[0].value : undefined
  industryPickerVisible.value = false
}

/**
 * 当前展开「更多操作」下拉的应用 id（同时只展开一个）
 * 按钮区规范：一行内最多三个直接展示的按钮，其余收进「更多操作」下拉。
 */
const moreAppId = ref(null)

/** 「更多操作」下拉项：按权限码与应用动态生成，权限码与 PC 版逐字一致 */
function getMoreActions(app) {
  const actions = []
  if (checkPermi(['system:app:enter'])) {
    actions.push({ text: '应用开发', key: 'develop' })
  }
  if (checkPermi(['system:app:add'])) {
    actions.push({ text: '复制应用', key: 'copy', disabled: app.status !== '1' })
  }
  if (checkPermi(['system:app:edit'])) {
    actions.push({ text: '管理应用配额', key: 'quota' })
    actions.push({ text: '从库配置', key: 'slave' })
  }
  return actions
}

/** 「更多操作」选中处理 */
function handleMoreSelect(action, app) {
  moreAppId.value = null
  const handlers = {
    develop: handleDevelop,
    copy: handleCopy,
    quota: handleQuota,
    slave: handleSlave
  }
  const handler = handlers[action.key]
  if (typeof handler === 'function') {
    handler(app)
  }
}

/** 无任何应用操作权限时不渲染按钮区 */
function hasRowActions(app) {
  return checkPermi(['system:app:enter', 'system:app:edit', 'system:app:remove']) || getMoreActions(app).length > 0
}

/** 弹层顶部下拉手势关闭 */
const dragStartY = ref(0)

function startDragHandle(event) {
  dragStartY.value = event.touches[0].clientY
}

function endDragHandle(event, close) {
  if (event.changedTouches[0].clientY - dragStartY.value > 60) {
    close()
  }
}

onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.app-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.page-body {
  padding: 12px;
}

/* 查询区：输入类条件平铺 */
.search-box {
  background: #fff;
  border-radius: 16px;
  padding: 8px 12px 12px;
  margin-bottom: 10px;

  .search-field {
    padding: 8px 0;
    background: transparent;

    :deep(.van-field__control) {
      font-size: 14px;
    }
  }

  .search-actions {
    display: flex;
    flex-wrap: nowrap;
    align-items: center;
    gap: 10px;
    margin-top: 6px;

    .search-btn {
      flex: 1;
      min-width: 0;
      min-height: 44px;
      margin: 0;
    }
  }
}

/* 选择类条件入口：不常驻选项，点击唤起左侧抽屉 */
.filter-chips {
  display: flex;
  flex-wrap: nowrap;
  overflow-x: auto;
  gap: 8px;
  padding: 4px 0 12px;
  -webkit-overflow-scrolling: touch;

  .chip {
    flex-shrink: 0;
    display: inline-flex;
    align-items: center;
    gap: 4px;
    max-width: 60%;
    min-height: 44px;
    padding: 0 14px;
    border-radius: 18px;
    background: #fff;
    color: #64748B;
    font-size: 13px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

/* 行业领域筛选抽屉 */
.industry-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .industry-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 52px;
    padding: 0 14px;
    background: #fff;
    flex-shrink: 0;

    h3 {
      margin: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
    }

    .van-icon {
      min-width: 44px;
      min-height: 44px;
      display: flex;
      align-items: center;
      justify-content: flex-end;
      color: #64748B;
    }
  }

  .industry-body {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 10px;

    .industry-item {
      display: flex;
      align-items: center;
      gap: 6px;
      min-height: 44px;
      padding: 0 12px;
      margin-bottom: 6px;
      border-radius: 10px;
      background: #fff;
      color: #334155;
      font-size: 13px;

      &.active {
        background: #EFF6FF;
        color: #3B82F6;
        font-weight: 600;
      }

      .industry-label {
        flex: 1;
        min-width: 0;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }
  }
}

.app-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.app-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .app-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .app-name {
      flex: 1;
      min-width: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .app-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 10px;
    margin-top: 8px;
    font-size: 12px;
    color: #64748B;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
      max-width: 100%;
      word-break: break-all;
    }
  }

  .app-foot {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    margin-top: 10px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;

    .app-actions {
      display: flex;
      align-items: center;
      /* 按钮区固定一行；超过三个按钮时收进「更多操作」下拉 */
      flex-wrap: nowrap;
      gap: 6px;

      .op-btn {
        min-height: 36px;
        padding: 0 8px;
        font-size: 12px;
        color: #3B82F6;
        border-color: #BFDBFE;
        background: #EFF6FF;

        &.danger {
          color: #EF4444;
          border-color: #FECACA;
          background: #FEF2F2;
        }
      }
    }
  }
}

.load-more {
  text-align: center;
  padding: 12px 0;
  color: #3B82F6;
  font-size: 13px;
}

.list-end {
  text-align: center;
  padding: 12px 0;
  color: #94A3B8;
  font-size: 12px;
}

/* 底部操作条 */
.action-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px calc(10px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.96);
  border-top: 1px solid #F1F5F9;

  .add-btn {
    flex: 1;
    min-height: 44px;
    font-size: 15px;
  }
}

/* 表单弹层 */
.form-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.panel-header {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  height: 52px;
  padding: 0 16px;
  background: #fff;
  flex-shrink: 0;

  /* 顶部拖拽条：支持下滑手势关闭弹层 */
  .drag-indicator {
    position: absolute;
    top: 6px;
    left: 50%;
    transform: translateX(-50%);
    width: 36px;
    height: 4px;
    border-radius: 2px;
    background: #E2E8F0;
  }

  h3 {
    margin: 0;
    min-width: 0;
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .van-icon {
    min-width: 44px;
    min-height: 44px;
    display: flex;
    align-items: center;
    justify-content: flex-end;
    color: #64748B;
    flex-shrink: 0;
  }
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 0;

  .app-form {
    :deep(.van-field__label) {
      width: 84px;
    }

    :deep(.van-field__body) {
      min-width: 0;
    }

    :deep(.van-field__control) {
      word-break: break-all;
    }
  }

  .picker-value {
    flex: 1;
    min-width: 0;
    font-size: 14px;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;

    &.placeholder {
      color: #94A3B8;
    }
  }

  .radio-group {
    display: flex;
    flex-wrap: wrap;
    gap: 16px;
  }
}

.tip-block {
  margin: 0 12px 12px;
  padding: 10px 12px;
  border-radius: 12px;
  font-size: 12px;
  line-height: 1.6;
  word-break: break-all;

  &.warning {
    background: #FFFBEB;
    color: #B45309;
  }

  &.info {
    background: #EFF6FF;
    color: #1D4ED8;
  }
}

.panel-footer {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid #F1F5F9;
  flex-shrink: 0;

  .footer-btn {
    flex: 1;
    min-height: 44px;
    font-size: 15px;
  }
}
</style>
