<template>
  <div class="app-page">
    <mobile-page-header title="全部应用">
      <template #right>
        <span v-hasPermi="['system:app:add']" class="header-action" @click="handleAdd">
          <van-icon name="plus" size="18" />
        </span>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <van-search v-model="queryParams.appName" placeholder="请输入应用名称" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <!-- 查询条件：输入类条件平铺，选择类条件点击后侧边弹出 -->
      <div class="filter-box">
        <van-field v-model="queryParams.appKey" placeholder="请输入应用标识" clearable class="filter-field" />
        <van-field v-model="queryParams.ownerName" placeholder="用户姓名" clearable class="filter-field" />
        <div class="dept-filter" :class="{ active: filterDeptIds.length > 0 }" @click="openDeptDrawer">
          <van-icon name="apps-o" />
          <span class="dept-filter-text">{{ deptFilterText }}</span>
          <van-icon name="arrow" />
        </div>
        <div class="industry-filter" :class="{ active: !!queryParams.industryField }" @click="openIndustryDrawer">
          <van-icon name="apps-o" />
          <span class="industry-filter-text">{{ industryFilterLabel }}</span>
          <van-icon name="arrow-down" />
        </div>
        <div class="filter-actions">
          <van-button type="primary" round size="small" class="filter-btn" @click="handleQuery">查询</van-button>
          <van-button round size="small" class="filter-btn" @click="resetQuery">重置</van-button>
        </div>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="app-list">
          <div v-for="app in appList" :key="app.appId" class="app-card">
            <div class="app-head">
              <span class="app-name" :class="{ link: app.status === '1' }" @click="handleEnter(app)">
                {{ app.appName }}
              </span>
              <van-tag plain :type="getStatusTagType(app.status)">{{ getStatusLabel(app.status) }}</van-tag>
            </div>
            <div class="app-meta">
              <span class="meta-item"><van-icon name="idcard" /> {{ app.appKey || '-' }}</span>
              <span class="meta-item"><van-icon name="label-o" /> {{ getIndustryLabel(app.industryField) }}</span>
            </div>
            <div class="app-meta">
              <span class="meta-item"><van-icon name="user-o" /> 所有者 {{ app.ownerName || '未指定' }}</span>
            </div>
            <div class="app-meta">
              <span class="meta-item"><van-icon name="friends-o" /> 负责人 {{ app.managerNames || '未指定' }}</span>
            </div>
            <div class="app-actions">
              <van-button size="small" round class="op-btn" @click="handleEnter(app)"
                :disabled="app.status !== '1'">进入应用</van-button>
              <van-button v-hasPermi="['system:app:edit']" size="small" round class="op-btn"
                @click="handleUpdate(app)">修改</van-button>
              <van-button v-hasPermi="['system:app:remove']" size="small" round class="op-btn danger"
                @click="handleDelete(app)">删除</van-button>
              <van-popover v-if="getMoreActions(app).length" :show="moreAppId === app.appId"
                :actions="getMoreActions(app)" placement="top-end"
                @update:show="(value) => (moreAppId = value ? app.appId : null)"
                @select="(action) => handleMoreSelect(action, app)">
                <template #reference>
                  <van-button size="small" round class="op-btn">
                    更多操作<van-icon name="arrow-down" size="12" />
                  </van-button>
                </template>
              </van-popover>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && appList.length === 0" description="暂无应用数据" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && appList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 用户部门筛选抽屉 -->
    <van-popup v-model:show="deptDrawerVisible" position="left" :style="{ width: '78%' }">
      <div class="dept-panel">
        <div class="dept-header">
          <h3>用户部门</h3>
          <van-icon name="cross" size="18" @click="deptDrawerVisible = false" />
        </div>
        <div class="dept-search">
          <van-field v-model="deptKeyword" placeholder="请输入部门名称" clearable class="search-field" />
        </div>
        <div class="dept-body">
          <div class="dept-item" :class="{ active: filterDeptIds.length === 0 }" @click="clearDeptFilter">
            全部部门
          </div>
          <div v-for="node in deptRows" :key="node.id" class="dept-item"
            :class="{ active: isDeptChecked(node.id) }" :style="{ paddingLeft: 12 + node.depth * 14 + 'px' }"
            @click="toggleDeptNode(node.id)">
            <van-icon :name="isDeptChecked(node.id) ? 'checked' : 'circle'" size="16"
              :color="isDeptChecked(node.id) ? '#3B82F6' : '#CBD5E1'" />
            <span class="dept-label">{{ node.label }}</span>
          </div>
          <van-loading v-if="deptLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-else-if="deptRows.length === 0" description="暂无部门数据" />
        </div>
        <div class="dept-footer">
          <van-button round block plain class="footer-btn" @click="deptDrawerVisible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="confirmDeptFilter">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 行业领域筛选抽屉（选择类条件：侧边弹出） -->
    <van-popup v-model:show="industryDrawerVisible" position="left" :style="{ width: '78%' }">
      <div class="dept-panel">
        <div class="dept-header">
          <h3>行业领域</h3>
          <van-icon name="cross" size="18" @click="industryDrawerVisible = false" />
        </div>
        <div class="dept-body">
          <div v-for="item in industryFilterOptions" :key="item.text" class="dept-item"
            :class="{ active: queryParams.industryField === item.value }" @click="setIndustry(item.value)">
            <span class="dept-label">{{ item.text }}</span>
            <van-icon v-if="queryParams.industryField === item.value" name="success" size="16" color="#3B82F6" />
          </div>
        </div>
      </div>
    </van-popup>

    <!-- 添加 / 修改微应用 -->
    <van-popup v-model:show="open" position="bottom" round :style="{ height: '90%' }" @closed="reset">
      <div class="form-panel">
        <div class="panel-header">
          <span class="drag-indicator"></span>
          <h3>{{ title }}</h3>
          <van-icon name="cross" size="18" @click="cancel" />
        </div>

        <div class="panel-body">
          <van-form ref="appRef" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="form.appName" label="应用名称" placeholder="请输入应用名称" maxlength="100" required
                :rules="[{ required: true, message: '应用名称不能为空' }]" />
              <van-field readonly is-link label="行业领域" :model-value="industryLabel" placeholder="请选择行业领域"
                required :rules="[{ required: true, message: '行业领域不能为空' }]" @click="openIndustryPicker" />
              <van-field label="独立提示词">
                <template #input>
                  <van-radio-group v-model="form.isIndependentPrompt" direction="horizontal" class="status-group">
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
          <van-button round block plain class="footer-btn" @click="cancel">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 行业领域选择 -->
    <van-popup v-model:show="industryPickerVisible" position="bottom" round>
      <van-picker :columns="industryColumns" @confirm="handleIndustryConfirm"
        @cancel="industryPickerVisible = false" />
    </van-popup>

    <!-- 复制应用 -->
    <van-popup v-model:show="openCopy" position="bottom" round :style="{ height: '90%' }" @closed="resetCopy">
      <div class="form-panel">
        <div class="panel-header">
          <span class="drag-indicator"></span>
          <h3>复制应用</h3>
          <van-icon name="cross" size="18" @click="openCopy = false" />
        </div>

        <div class="panel-body">
          <div class="notice-box">
            将复制源应用的数据库、配额和已发布前端页面。数据量较大时需要较长时间。
          </div>
          <van-form ref="copyRef" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field :model-value="copyForm.sourceAppName" label="源应用" readonly />
              <van-field v-model="copyForm.appName" label="新应用名称" placeholder="请输入新应用名称" maxlength="100"
                required :rules="[{ required: true, message: '新应用名称不能为空' }]" />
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
    <van-popup v-model:show="openQuota" position="bottom" round :style="{ height: '90%' }" @closed="resetQuota">
      <div class="form-panel">
        <div class="panel-header">
          <span class="drag-indicator"></span>
          <h3>管理应用配额</h3>
          <van-icon name="cross" size="18" @click="openQuota = false" />
        </div>

        <div class="panel-body">
          <div class="notice-box warn">注意：配额修改将即时影响该租户的资源限制。</div>
          <van-form :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field label="最大数据表数">
                <template #input>
                  <van-stepper v-model="quotaForm.maxTables" :min="1" :max="500" integer input-width="56px"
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
                  <van-stepper v-model="quotaForm.maxUsers" :min="1" integer input-width="56px" button-size="28px" />
                </template>
              </van-field>
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="openQuota = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitQuota">
            保存
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 只读从库配置 -->
    <van-popup v-model:show="openSlave" position="bottom" round :style="{ height: '90%' }" @closed="resetSlave">
      <div class="form-panel">
        <div class="panel-header">
          <span class="drag-indicator"></span>
          <h3>只读从库配置 (读写分离)</h3>
          <van-icon name="cross" size="18" @click="openSlave = false" />
        </div>

        <div class="panel-body">
          <div class="notice-box info">
            配置只读从库后，低代码模块的纯查询请求将自动切流到从库运行。如果不启用，请清空 URL 后保存。
          </div>
          <van-form :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="slaveForm.dbSlaveUrl" label="从库 JDBC URL" placeholder="请输入从库 JDBC URL"
                clearable />
              <van-field v-model="slaveForm.dbSlaveUsername" label="从库用户名" placeholder="为空则默认复用主库"
                clearable />
              <van-field v-model="slaveForm.dbSlavePassword" type="password" label="从库密码"
                placeholder="留空默认不修改密码" clearable />
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="openSlave = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitSlave">
            确定
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 修改所有者 -->
    <app-user-picker v-model="ownerPickerOpen" title="修改所有者" :multiple="false"
      :model-users="ownerPickerUsers" @confirm="submitChangeOwner" />
    <!-- 修改负责人 -->
    <app-user-picker v-model="managerPickerOpen" title="修改负责人" :multiple="true"
      :model-users="managerPickerUsers" @confirm="submitChangeManager" />
  </div>
</template>

<script setup name="MobileAppAll">
import { ref, reactive, computed, getCurrentInstance, onMounted, onUnmounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import {
  listAllApp, getApp, delApp, addApp, copyApp, updateApp,
  changeAppOwner, changeAppManager
} from '@/api/system/app'
import { getQuota, updateQuota } from '@/api/system/quota'
import { deptTreeSelect } from '@/api/system/user'
import request from '@/utils/request'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'
import AppUserPicker from '@/views/mobile/system/app/AppUserPicker.vue'
import { checkPermi } from '@/utils/permission'
import { launchAppDevWorkbench } from '@/utils/dshLaunch'

const { proxy } = getCurrentInstance()
const { sys_app_industry } = proxy.useDict('sys_app_industry')

const appList = ref([])
const open = ref(false)
const openCopy = ref(false)
const openQuota = ref(false)
const openSlave = ref(false)
const ownerPickerOpen = ref(false)
const managerPickerOpen = ref(false)
const ownerPickerUsers = ref([])
const managerPickerUsers = ref([])
const copySubmitting = ref(false)
const saving = ref(false)
const loading = ref(true)
const refreshing = ref(false)
const total = ref(0)
const title = ref('')
const industryPickerVisible = ref(false)
const deptDrawerVisible = ref(false)
const deptLoading = ref(false)
const deptKeyword = ref('')
const deptOptions = ref([])
const industryDrawerVisible = ref(false)
const filterDeptIds = ref([])
const draftDeptIds = ref([])
const currentAppId = ref(null)
const moreAppId = ref(null)
const appRef = ref(null)
const copyRef = ref(null)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  appName: undefined,
  appKey: undefined,
  industryField: undefined,
  ownerName: undefined
})

const data = reactive({
  form: {},
  copyForm: {},
  quotaForm: {},
  slaveForm: {}
})

const { form, copyForm, quotaForm, slaveForm } = data

const industryColumns = computed(() => (sys_app_industry.value || []).map(item => ({
  text: item.label,
  value: item.value
})))

const industryLabel = computed(() => {
  const dict = (sys_app_industry.value || []).find(item => item.value === form.industryField)
  return dict ? dict.label : ''
})

const hasMore = computed(() => appList.value.length < total.value)

/** 行业领域筛选可选项：第一项固定「全部」 */
const industryFilterOptions = computed(() => [
  { text: '全部', value: undefined },
  ...(sys_app_industry.value || []).map(item => ({ text: item.label, value: item.value }))
])

/** 行业领域入口文案：未选择时显示条件名称 */
const industryFilterLabel = computed(() => {
  const dict = (sys_app_industry.value || []).find(item => item.value === queryParams.industryField)
  return dict ? dict.label : '行业领域'
})

const deptFilterText = computed(() => {
  if (filterDeptIds.value.length === 0) return '用户部门'
  const names = filterDeptIds.value.map(id => findDeptLabel(deptOptions.value, id)).filter(Boolean)
  return names.length > 0 ? names.join('、') : '已选部门'
})

/** 部门树按层级拍平，便于窄屏展示 */
const deptRows = computed(() => {
  const rows = []
  const keyword = (deptKeyword.value || '').trim()
  const walk = (nodes, depth) => {
    ;(nodes || []).forEach(node => {
      const label = node.label || node.deptName || ''
      if (!keyword || label.indexOf(keyword) > -1 || hasMatch(node.children, keyword)) {
        rows.push({ id: node.id, label, depth })
      }
      walk(node.children, depth + 1)
    })
  }
  walk(deptOptions.value, 0)
  return rows
})

let intervalId = null

function hasMatch(nodes, keyword) {
  if (!keyword) return true
  return (nodes || []).some(node => {
    const label = node.label || node.deptName || ''
    return label.indexOf(keyword) > -1 || hasMatch(node.children, keyword)
  })
}

function findDeptLabel(nodes, id) {
  for (const node of nodes || []) {
    if (node.id === id) {
      return node.label || node.deptName || ''
    }
    const matched = findDeptLabel(node.children, id)
    if (matched) return matched
  }
  return ''
}

/** 查询参数与 PC 版一致：deptIdList 转为 ownerDeptIds */
function buildQueryParams() {
  const params = { ...queryParams }
  params.ownerDeptIds = filterDeptIds.value.length ? filterDeptIds.value.join(',') : undefined
  return params
}

/** 查询应用列表 */
function getList() {
  loading.value = true
  listAllApp(buildQueryParams()).then(response => {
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

function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

/** 重置查询条件 */
function resetQuery() {
  queryParams.appName = undefined
  queryParams.appKey = undefined
  queryParams.ownerName = undefined
  queryParams.industryField = undefined
  handleQuery()
}

/** 打开行业领域筛选抽屉 */
function openIndustryDrawer() {
  industryDrawerVisible.value = true
}

/** 行业领域选中：回填、关闭抽屉并触发查询 */
function setIndustry(value) {
  queryParams.industryField = value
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

/** 创建中的应用轮询刷新（与 PC 版一致） */
function checkPolling() {
  const hasCreating = appList.value.some(app => app.status === '0')
  if (hasCreating && !intervalId) {
    intervalId = setInterval(() => {
      listAllApp(buildQueryParams()).then(response => {
        appList.value = response.rows || []
        total.value = response.total || 0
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

function getStatusLabel(value) {
  if (value === '0') return '创建中...'
  if (value === '1') return '正常'
  if (value === '2') return '初始化失败'
  return '已停用'
}

function getStatusTagType(value) {
  if (value === '0') return 'warning'
  if (value === '1') return 'success'
  if (value === '2') return 'danger'
  return 'primary'
}

function getIndustryLabel(value) {
  const dict = (sys_app_industry.value || []).find(item => item.value === value)
  return dict ? dict.label : '-'
}

/** 加载部门树 */
function loadDeptTree() {
  if (deptOptions.value.length > 0) return
  deptLoading.value = true
  deptTreeSelect().then(res => {
    deptOptions.value = res.data || []
  }).catch(() => {
    deptOptions.value = []
  }).finally(() => {
    deptLoading.value = false
  })
}

function openDeptDrawer() {
  draftDeptIds.value = [...filterDeptIds.value]
  deptDrawerVisible.value = true
  loadDeptTree()
}

function isDeptChecked(id) {
  return draftDeptIds.value.indexOf(id) > -1
}

function toggleDeptNode(id) {
  draftDeptIds.value = isDeptChecked(id)
    ? draftDeptIds.value.filter(item => item !== id)
    : [...draftDeptIds.value, id]
}

function clearDeptFilter() {
  draftDeptIds.value = []
}

function confirmDeptFilter() {
  filterDeptIds.value = [...draftDeptIds.value]
  deptDrawerVisible.value = false
  handleQuery()
}

/** 添加微应用 */
function handleAdd() {
  reset()
  open.value = true
  title.value = '添加微应用'
}

function cancel() {
  open.value = false
}

/** 表单重置（与 PC 版字段一致） */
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
  saving.value = false
  appRef.value && appRef.value.resetValidation()
}

function openIndustryPicker() {
  industryPickerVisible.value = true
}

function handleIndustryConfirm({ selectedOptions }) {
  form.value.industryField = selectedOptions[0] ? selectedOptions[0].value : undefined
  industryPickerVisible.value = false
}

/** 修改微应用 */
function handleUpdate(row) {
  reset()
  getApp(row.appId).then(response => {
    form.value = response.data || {}
    open.value = true
    title.value = '修改微应用'
  }).catch(() => {
    showToast('应用数据加载失败')
  })
}

function submitForm() {
  appRef.value.validate().then(() => {
    saving.value = true
    if (form.value.appId != null) {
      updateApp(form.value).then(() => {
        showSuccessToast('修改成功')
        saving.value = false
        open.value = false
        getList()
      }).catch(() => {
        saving.value = false
      })
    } else {
      addApp(form.value).then(() => {
        showSuccessToast('创建申请已提交，系统正在初始化，请稍候...')
        saving.value = false
        open.value = false
        getList()
      }).catch(() => {
        saving.value = false
      })
    }
  }).catch(() => {
    showToast('请完善必填信息')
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

function resetCopy() {
  copySubmitting.value = false
  copyForm.value = {}
  copyRef.value && copyRef.value.resetValidation()
}

function submitCopy() {
  copyRef.value.validate().then(() => {
    copySubmitting.value = true
    copyApp(copyForm.value.sourceAppId, { appName: copyForm.value.appName }).then(() => {
      showSuccessToast('复制申请已提交，系统正在复制数据库和前端页面...')
      openCopy.value = false
      getList()
    }).finally(() => {
      copySubmitting.value = false
    })
  }).catch(() => {
    showToast('请填写新应用名称')
  })
}

/** 管理应用配额 */
function handleQuota(row) {
  currentAppId.value = row.appId
  getQuota(row.appId).then(response => {
    quotaForm.value = response.data || { appId: row.appId, maxTables: 50, maxRowsPerTable: 10000, maxUsers: 100 }
    openQuota.value = true
  }).catch(() => {
    quotaForm.value = { appId: row.appId, maxTables: 50, maxRowsPerTable: 10000, maxUsers: 100 }
    openQuota.value = true
  })
}

function resetQuota() {
  saving.value = false
  quotaForm.value = {}
}

function submitQuota() {
  saving.value = true
  updateQuota(quotaForm.value).then(() => {
    showSuccessToast('配额修改成功')
    saving.value = false
    openQuota.value = false
  }).catch(() => {
    saving.value = false
  })
}

/** 只读从库配置 */
function handleSlave(row) {
  currentAppId.value = row.appId
  getApp(row.appId).then(response => {
    const detail = response.data || {}
    slaveForm.value = {
      appId: detail.appId,
      dbSlaveUrl: detail.dbSlaveUrl,
      dbSlaveUsername: detail.dbSlaveUsername,
      dbSlavePassword: ''
    }
    openSlave.value = true
  }).catch(() => {
    showToast('应用数据加载失败')
  })
}

function resetSlave() {
  saving.value = false
  slaveForm.value = {}
}

function submitSlave() {
  const submitData = { ...slaveForm.value }
  if (!submitData.dbSlavePassword) {
    delete submitData.dbSlavePassword
  }
  saving.value = true
  updateApp(submitData).then(() => {
    showSuccessToast('只读从库配置更新成功')
    saving.value = false
    openSlave.value = false
    getList()
  }).catch(() => {
    saving.value = false
  })
}

/** 修改所有者 */
function handleChangeOwner(row) {
  currentAppId.value = row.appId
  ownerPickerUsers.value = row.ownerId
    ? [{ id: row.ownerId, nickName: row.ownerName, userName: row.ownerName }]
    : []
  ownerPickerOpen.value = true
}

function submitChangeOwner(users) {
  const user = users[0]
  if (!user) return
  changeAppOwner({ appId: currentAppId.value, ownerId: user.id }).then(() => {
    showSuccessToast('所有者修改成功')
    getList()
  })
}

/** 修改负责人 */
function handleChangeManager(row) {
  currentAppId.value = row.appId
  const ids = (row.managerIds || '').split(',').filter(Boolean)
  const names = (row.managerNames || '').split(',').filter(Boolean)
  managerPickerUsers.value = ids.map((id, index) => ({
    id,
    nickName: names[index] || String(id),
    userName: names[index] || String(id)
  }))
  managerPickerOpen.value = true
}

function submitChangeManager(users) {
  changeAppManager({
    appId: currentAppId.value,
    managerIds: users.map(user => user.id).join(',')
  }).then(() => {
    showSuccessToast('负责人修改成功')
    getList()
  })
}

/**
 * 当前展开「更多操作」下拉的应用 id（同时只展开一个）
 * 按钮区规范：一行内最多三个直接展示的按钮，其余收进「更多操作」下拉。
 */
function getMoreActions(app) {
  const actions = []
  if (checkPermi(['system:app:add']) && app.status === '1') {
    actions.push({ text: '复制应用', key: 'copy' })
  }
  if (checkPermi(['system:app:enter'])) {
    actions.push({ text: '应用开发', key: 'develop' })
  }
  if (checkPermi(['system:app:edit'])) {
    actions.push({ text: '配额配置', key: 'quota' })
    if (app.status === '1') {
      actions.push({ text: '从库配置', key: 'slave' })
    }
  }
  if (checkPermi(['system:app:changeOwner'])) {
    actions.push({ text: '修改所有者', key: 'owner' })
  }
  if (checkPermi(['system:app:changeManager'])) {
    actions.push({ text: '修改负责人', key: 'manager' })
  }
  return actions
}

function handleMoreSelect(action, app) {
  moreAppId.value = null
  const handlers = {
    copy: handleCopy,
    develop: handleDevelop,
    quota: handleQuota,
    slave: handleSlave,
    owner: handleChangeOwner,
    manager: handleChangeManager
  }
  const handler = handlers[action.key]
  if (typeof handler === 'function') {
    handler(app)
  }
}

/** 进入应用 */
function handleEnter(row) {
  if (!row || row.status !== '1') {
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
    window.location.href = url
  }).catch(() => {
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

/** 删除应用 */
function handleDelete(row) {
  showConfirmDialog({
    title: '删除确认',
    message: '确认删除应用名称为"' + row.appName + '"的数据项？ (物理库需要管理员手动清理)'
  }).then(() => {
    return delApp(row.appId)
  }).then(() => {
    showSuccessToast('删除成功')
    getList()
  }).catch(() => {})
}

onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.app-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
}

.page-body {
  padding: 0 12px 12px;
}

.header-action {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 44px;
  min-height: 44px;
}

/* 查询区：输入类条件平铺，选择类条件点击后侧边弹出 */
.filter-box {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 12px;

  .filter-field {
    padding: 8px 12px;
    background: #fff;
    border-radius: 12px;

    :deep(.van-field__control) {
      font-size: 14px;
      min-height: 24px;
    }
  }

  .dept-filter,
  .industry-filter {
    display: flex;
    align-items: center;
    gap: 6px;
    min-height: 44px;
    padding: 0 12px;
    border-radius: 12px;
    background: #fff;
    color: #64748B;
    font-size: 14px;

    &.active {
      color: #3B82F6;
    }

    .dept-filter-text,
    .industry-filter-text {
      flex: 1;
      min-width: 0;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .filter-actions {
    display: flex;
    flex-wrap: nowrap;
    align-items: center;
    gap: 10px;

    .filter-btn {
      flex: 1;
      min-width: 0;
      min-height: 44px;
      margin: 0;
      font-size: 14px;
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

      &.link {
        color: #3B82F6;
      }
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

  .app-actions {
    display: flex;
    align-items: center;
    /* 按钮区固定一行；超过三个按钮时收进「更多操作」下拉 */
    flex-wrap: nowrap;
    gap: 6px;
    margin-top: 10px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;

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
    flex: 1;
    min-width: 0;
    margin: 0;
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
  }
}

.panel-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 0;

  :deep(.van-field__label) {
    width: 96px;
  }

  :deep(.van-field__body) {
    min-width: 0;
  }

  :deep(.van-field__control) {
    word-break: break-all;
  }

  .status-group {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
  }

  .notice-box {
    margin: 0 12px 12px;
    padding: 10px 12px;
    border-radius: 12px;
    background: #FFFBEB;
    border: 1px solid #FDE68A;
    color: #B45309;
    font-size: 12px;
    line-height: 1.6;

    &.info {
      background: #EFF6FF;
      border-color: #BFDBFE;
      color: #1D4ED8;
    }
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

/* 部门抽屉 */
.dept-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .dept-header {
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

  .dept-search {
    flex-shrink: 0;
    padding: 10px 10px 0;

    .search-field {
      border-radius: 12px;
      background: #fff;
    }
  }

  .dept-body {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 10px;

    .dept-item {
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

      .dept-label {
        flex: 1;
        min-width: 0;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }

    .list-loading {
      display: flex;
      justify-content: center;
      padding: 20px 0;
    }
  }

  .dept-footer {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 10px 12px calc(10px + env(safe-area-inset-bottom));
    background: #fff;
    border-top: 1px solid #F1F5F9;
    flex-shrink: 0;

    .footer-btn {
      flex: 1;
      min-height: 44px;
    }
  }
}
</style>
