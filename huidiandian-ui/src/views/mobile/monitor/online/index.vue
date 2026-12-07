<template>
  <div class="online-page">
    <mobile-page-header title="在线用户">
      <template #right>
        <van-icon name="search" size="18" @click="openForm" />
      </template>
    </mobile-page-header>

    <div class="page-body">
      <!-- 所属应用筛选（应用内不显示） -->
      <div v-if="!currentAppId" class="filter-chips">
        <span class="chip" :class="{ active: queryParams.appId === '' }" @click="setApp('')">平台管理</span>
        <span v-for="item in appList" :key="item.appKey" class="chip"
          :class="{ active: queryParams.appId === item.appKey }" @click="setApp(item.appKey)">{{ item.appName }}</span>
      </div>

      <div class="result-bar">
        <span class="result-text">共 {{ total }} 个在线用户</span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="online-list">
          <div v-for="item in onlineRows" :key="item.tokenId" class="online-card">
            <div class="card-head">
              <span class="card-title">{{ item.userName }}</span>
              <span class="card-dept">{{ item.deptName }}</span>
            </div>

            <div v-if="!currentAppId && item.appName" class="card-tag-row">
              <van-tag plain type="primary">{{ item.appName }}</van-tag>
            </div>

            <div class="card-field">
              <span class="field-label">主机</span>
              <span class="field-value">{{ item.ipaddr }}</span>
            </div>
            <div class="card-field">
              <span class="field-label">登录地点</span>
              <span class="field-value">{{ item.loginLocation }}</span>
            </div>
            <div class="card-field">
              <span class="field-label">操作系统</span>
              <span class="field-value">{{ item.os }}</span>
            </div>
            <div class="card-field">
              <span class="field-label">浏览器</span>
              <span class="field-value">{{ item.browser }}</span>
            </div>
            <div class="card-field">
              <span class="field-label">登录时间</span>
              <span class="field-value">{{ formatTime(item.loginTime) }}</span>
            </div>

            <div class="card-actions">
              <van-button size="small" round plain type="danger" v-hasPermi="['monitor:online:forceLogout']"
                @click="handleForceLogout(item)">强退</van-button>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && onlineRows.length === 0" description="暂无在线用户" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 查询条件表单 -->
    <van-popup v-model:show="formVisible" position="bottom" round :style="{ height: '80%' }" @closed="handleFormClosed">
      <div class="form-panel">
        <div class="form-header">
          <h3 class="form-title">查询条件</h3>
          <van-icon name="cross" size="18" @click="formVisible = false" />
        </div>

        <div class="form-body">
          <van-form @submit="handleQuery">
            <van-cell-group inset>
              <van-field v-model="form.ipaddr" label="登录地址" placeholder="请输入登录地址" clearable />
              <van-field v-model="form.userName" label="用户名称" placeholder="请输入用户名称" clearable />
              <van-field v-if="!currentAppId" :model-value="selectedAppName" label="所属应用" placeholder="请选择应用"
                readonly is-link @click="appPickerVisible = true" />
            </van-cell-group>
          </van-form>
        </div>

        <div class="form-action-bar">
          <van-button round block plain type="primary" @click="handleReset">重置</van-button>
          <van-button round block type="primary" @click="handleQuery">搜索</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 应用选择 -->
    <van-popup v-model:show="appPickerVisible" position="bottom" round>
      <van-picker :columns="appColumns" @confirm="handleAppConfirm" @cancel="appPickerVisible = false" />
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { showSuccessToast, showConfirmDialog } from 'vant'
import { forceLogout, list as initData } from '@/api/monitor/online'
import { listApp } from '@/api/system/app'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const currentAppId = sessionStorage.getItem('App-Id')

const onlineList = ref([])
const appList = ref([])
const loading = ref(true)
const refreshing = ref(false)
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const formVisible = ref(false)
const appPickerVisible = ref(false)

const queryParams = ref({
  ipaddr: undefined,
  userName: undefined,
  appId: undefined
})

const form = reactive({
  ipaddr: '',
  userName: ''
})

/** 点击「搜索」时暂存的条件，弹层关闭后统一生效 */
let pendingQuery = null

const appColumns = computed(() => [
  { text: '平台管理', value: ' ' },
  ...appList.value.map(item => ({ text: item.appName, value: item.appKey }))
])

const selectedAppName = computed(() => {
  const value = queryParams.value.appId
  if (value === undefined || value === null || value === '') return ''
  if (value === ' ') return '平台管理'
  const app = appList.value.find(item => item.appKey === value)
  return app ? app.appName : ''
})

/** 当前页展示数据（接口未返回分页总数时按客户端分页） */
const onlineRows = computed(() => {
  if (total.value > onlineList.value.length) return onlineList.value
  return onlineList.value.slice((pageNum.value - 1) * pageSize.value, pageNum.value * pageSize.value)
})

const hasMore = computed(() => onlineRows.value.length < total.value)

/** 查询在线用户列表 */
function getList() {
  loading.value = true
  initData(queryParams.value).then(response => {
    const rows = response.rows || []
    onlineList.value = rows
    total.value = response.total || rows.length
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 查询应用列表 */
function getAppList() {
  listApp().then(response => {
    appList.value = response.rows || []
  }).catch(() => {
    appList.value = []
  })
}

/** 打开查询条件表单 */
function openForm() {
  form.ipaddr = queryParams.value.ipaddr || ''
  form.userName = queryParams.value.userName || ''
  formVisible.value = true
}

/** 表单关闭后刷新列表 */
function handleFormClosed() {
  if (pendingQuery) {
    queryParams.value.ipaddr = form.ipaddr || undefined
    queryParams.value.userName = form.userName || undefined
    pendingQuery = null
  }
  pageNum.value = 1
  getList()
}

/** 搜索按钮操作 */
function handleQuery() {
  pendingQuery = 'query'
  formVisible.value = false
}

/** 重置按钮操作 */
function handleReset() {
  form.ipaddr = ''
  form.userName = ''
  queryParams.value.ipaddr = undefined
  queryParams.value.userName = undefined
  queryParams.value.appId = undefined
  formVisible.value = false
}

/** 应用选择确认 */
function handleAppConfirm({ selectedOptions }) {
  setApp(selectedOptions[0].value)
  appPickerVisible.value = false
}

/** 应用筛选 */
function setApp(appId) {
  queryParams.value.appId = appId
  pageNum.value = 1
  getList()
}

/** 加载更多 */
function loadMore() {
  pageNum.value++
}

/** 下拉刷新 */
function onRefresh() {
  refreshing.value = true
  pageNum.value = 1
  getList()
}

/** 登录时间格式化 */
function formatTime(time) {
  return time ? time.substring(0, 16) : ''
}

/** 强退按钮操作 */
function handleForceLogout(row) {
  showConfirmDialog({
    title: '强退确认',
    message: '是否确认强退名称为"' + row.userName + '"的用户?'
  }).then(() => {
    return forceLogout(row.tokenId)
  }).then(() => {
    showSuccessToast('强退成功')
    pageNum.value = 1
    getList()
  }).catch(() => {})
}

onMounted(() => {
  getList()
  if (!currentAppId) {
    getAppList()
  }
})
</script>

<style lang="scss" scoped>
.online-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
}

.page-body {
  padding: 12px;
}

.filter-chips {
  display: flex;
  flex-wrap: nowrap;
  overflow-x: auto;
  gap: 8px;
  padding: 4px 0 12px;
  -webkit-overflow-scrolling: touch;

  .chip {
    flex-shrink: 0;
    padding: 5px 14px;
    border-radius: 16px;
    background: #fff;
    color: #64748B;
    font-size: 13px;

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

.result-bar {
  padding-bottom: 10px;

  .result-text {
    font-size: 12px;
    color: #94A3B8;
  }
}

.online-list {
  display: flex;
  flex-direction: column;
  gap: 10px;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.online-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .card-title {
      flex-shrink: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
    }

    .card-dept {
      flex: 1;
      min-width: 0;
      font-size: 12px;
      color: #94A3B8;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .card-tag-row {
    margin-top: 8px;
  }

  .card-field {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    margin-top: 6px;
    font-size: 13px;

    .field-label {
      flex: 0 0 62px;
      min-width: 0;
      color: #94A3B8;
    }

    .field-value {
      flex: 1;
      min-width: 0;
      color: #334155;
      word-break: break-all;
    }
  }

  .card-actions {
    display: flex;
    justify-content: flex-end;
    margin-top: 10px;
    padding-top: 10px;
    border-top: 1px solid #F1F5F9;

    .van-button {
      min-width: 72px;
      height: 44px;
    }
  }
}

.load-more {
  text-align: center;
  padding: 12px 0;
  color: #3B82F6;
  font-size: 13px;
}

.form-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: #F8FAFC;

  .form-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 16px;
    flex-shrink: 0;

    .form-title {
      margin: 0;
      font-size: 16px;
      font-weight: 700;
      color: #0F172A;
    }
  }

  .form-body {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
  }

  .form-action-bar {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px 16px;
    padding-bottom: calc(12px + env(safe-area-inset-bottom));
    background: #fff;
    border-top: 1px solid #F1F5F9;
    flex-shrink: 0;

    .van-button {
      flex: 1;
      height: 44px;
    }
  }
}
</style>
