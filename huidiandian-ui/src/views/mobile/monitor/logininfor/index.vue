<template>
  <div class="logininfor-page">
    <mobile-page-header title="登录日志">
      <template #right>
        <span class="header-action" v-hasPermi="['monitor:logininfor:export']" @click="handleExport">
          <van-icon name="down" size="18" />
        </span>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <van-search v-model="queryParams.userName" placeholder="搜索用户名称" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <div class="result-bar">
        <span class="result-text">共 {{ total }} 条登录日志</span>
        <span class="filter-entry" @click="openFilter">
          <van-icon name="filter-o" /> 筛选
        </span>
      </div>

      <!-- 登录状态筛选 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: queryParams.status === undefined }"
          @click="setStatus(undefined)">全部</span>
        <span v-for="dict in sys_common_status" :key="dict.value" class="chip"
          :class="{ active: queryParams.status === dict.value }" @click="setStatus(dict.value)">{{ dict.label }}</span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="log-list">
          <div v-for="item in logininforList" :key="item.id" class="log-card" @click="openDetail(item)">
            <div class="log-head">
              <span class="log-user">{{ item.userName }}</span>
              <van-tag plain :type="item.status === '0' ? 'success' : 'danger'">
                {{ getStatusLabel(item.status) }}
              </van-tag>
            </div>

            <div class="log-meta">
              <span class="meta-item"><van-icon name="location-o" /> {{ item.ipaddr }}</span>
            </div>
            <div class="log-meta" v-if="item.loginLocation">
              <span class="meta-item ellipsis">{{ item.loginLocation }}</span>
            </div>
            <div class="log-meta" v-if="item.status !== '0' && item.msg">
              <span class="meta-item ellipsis msg">{{ item.msg }}</span>
            </div>

            <div class="log-foot">
              <span class="log-time"><van-icon name="clock-o" /> {{ formatTime(item.loginTime) }}</span>
              <span class="log-del" v-hasPermi="['monitor:logininfor:remove']" @click.stop="handleDelete(item)">
                <van-icon name="delete-o" />
              </span>
            </div>
          </div>
          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && logininforList.length === 0" description="暂无登录日志" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
        </div>
      </van-pull-refresh>

      <div class="bottom-bar">
        <van-button plain type="danger" block round @click="handleClean"
          v-hasPermi="['monitor:logininfor:remove']">清空日志</van-button>
      </div>
    </div>

    <!-- 登录日志详情 -->
    <van-popup v-model:show="detailVisible" position="bottom" round :style="{ height: '85%' }" @closed="getList()">
      <div class="detail-panel">
        <div class="detail-header">
          <h3 class="detail-title">{{ detailData.userName }}</h3>
          <span class="close-btn" @click="detailVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="detail-body">
          <div class="detail-row">
            <span class="detail-label">访问编号</span>
            <span class="detail-value">{{ detailData.id }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">用户名称</span>
            <span class="detail-value">{{ detailData.userName }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">登录状态</span>
            <span class="detail-value">
              <van-tag plain :type="detailData.status === '0' ? 'success' : 'danger'">
                {{ getStatusLabel(detailData.status) }}
              </van-tag>
            </span>
          </div>
          <div class="detail-row">
            <span class="detail-label">登录地址</span>
            <span class="detail-value">{{ detailData.ipaddr }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">登录地点</span>
            <span class="detail-value">{{ detailData.loginLocation }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">浏览器</span>
            <span class="detail-value">{{ detailData.browser }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">操作系统</span>
            <span class="detail-value">{{ detailData.os }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">描述</span>
            <span class="detail-value">{{ detailData.msg }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">访问时间</span>
            <span class="detail-value">{{ proxy.parseTime(detailData.loginTime) }}</span>
          </div>
        </div>

        <div class="popup-actions">
          <van-button block round plain @click="detailVisible = false">取消</van-button>
          <van-button v-if="detailData.status !== '0'" block round type="warning" :loading="unlockLoading"
            v-hasPermi="['monitor:logininfor:unlock']" @click="handleUnlock">解锁</van-button>
          <van-button block round type="danger" v-hasPermi="['monitor:logininfor:remove']"
            @click="handleDelete(detailData)">删除</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 查询条件 -->
    <van-popup v-model:show="filterVisible" position="bottom" round :style="{ height: '70%' }"
      @closed="handleFilterClosed">
      <div class="form-panel">
        <div class="form-header">
          <h3 class="form-title">查询条件</h3>
          <span class="close-btn" @click="filterVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="form-body">
          <van-cell-group inset>
            <van-field v-model="filterForm.ipaddr" label="登录地址" placeholder="请输入登录地址" clearable />
            <van-field :model-value="filterForm.beginDate" label="开始日期" placeholder="请选择开始日期" readonly is-link
              @click="openDatePicker(0)" />
            <van-field :model-value="filterForm.endDate" label="结束日期" placeholder="请选择结束日期" readonly is-link
              @click="openDatePicker(1)" />
          </van-cell-group>
        </div>

        <div class="popup-actions">
          <van-button block round plain @click="handleReset">重置</van-button>
          <van-button block round type="primary" @click="handleFilterConfirm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 访问日期选择 -->
    <van-popup v-model:show="dateVisible" position="bottom" round>
      <van-date-picker v-model="dateValue" :title="dateTitle" :min-date="minDate" :max-date="maxDate"
        @confirm="confirmDate" @cancel="dateVisible = false" />
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { list, delLogininfor, cleanLogininfor, unlockLogininfor } from '@/api/monitor/logininfor'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()
const { sys_common_status } = proxy.useDict('sys_common_status')

const loading = ref(true)
const refreshing = ref(false)
const logininforList = ref([])
const total = ref(0)
const pageSize = 15

// 详情
const detailVisible = ref(false)
const detailData = ref({})
const unlockLoading = ref(false)

// 查询条件
const filterVisible = ref(false)
const filterForm = reactive({
  ipaddr: undefined,
  beginDate: undefined,
  endDate: undefined
})

// 日期选择
const dateVisible = ref(false)
const dateValue = ref([])
const dateField = ref(0)
const minDate = new Date(2020, 0, 1)
const maxDate = new Date()

const queryParams = reactive({
  pageNum: 1,
  pageSize,
  ipaddr: undefined,
  userName: undefined,
  status: undefined,
  orderByColumn: undefined,
  isAsc: undefined
})

const dateRange = ref([])

/** 点击「确定」时暂存的条件，弹层关闭后统一生效 */
let pendingQuery = null

const hasMore = computed(() => logininforList.value.length < total.value)
const dateTitle = computed(() => (dateField.value === 0 ? '选择开始日期' : '选择结束日期'))

/** 查询登录日志列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  list(proxy.addDateRange(queryParams, dateRange.value)).then(response => {
    const rows = response.rows || []
    total.value = response.total || 0
    logininforList.value = reset ? rows : [...logininforList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  getList(true)
}

/** 登录状态筛选 */
function setStatus(status) {
  queryParams.status = status
  getList(true)
}

/** 打开查询条件 */
function openFilter() {
  filterForm.ipaddr = queryParams.ipaddr
  filterForm.beginDate = dateRange.value[0]
  filterForm.endDate = dateRange.value[1]
  filterVisible.value = true
}

/** 查询条件确认 */
function handleFilterConfirm() {
  if (!checkDateOrder(filterForm.beginDate, filterForm.endDate)) {
    showToast('开始日期不能晚于结束日期')
    return
  }
  pendingQuery = 'query'
  filterVisible.value = false
}

/** 查询条件重置 */
function handleReset() {
  filterForm.ipaddr = undefined
  filterForm.beginDate = undefined
  filterForm.endDate = undefined
  queryParams.ipaddr = undefined
  queryParams.userName = undefined
  queryParams.status = undefined
  dateRange.value = []
  pendingQuery = null
  filterVisible.value = false
  getList(true)
}

/** 查询条件弹层关闭后刷新列表 */
function handleFilterClosed() {
  if (pendingQuery) {
    queryParams.ipaddr = filterForm.ipaddr || undefined
    if (filterForm.beginDate) {
      dateRange.value = [filterForm.beginDate, filterForm.endDate || endOfDay(filterForm.beginDate)]
    } else {
      dateRange.value = []
    }
    pendingQuery = null
    getList(true)
  }
}

/** 打开日期选择 */
function openDatePicker(index) {
  dateField.value = index
  const current = index === 0 ? filterForm.beginDate : filterForm.endDate
  if (current) {
    dateValue.value = current.substring(0, 10).split('-')
  } else {
    const now = new Date()
    dateValue.value = [
      String(now.getFullYear()),
      String(now.getMonth() + 1).padStart(2, '0'),
      String(now.getDate()).padStart(2, '0')
    ]
  }
  dateVisible.value = true
}

/** 确认日期选择 */
function confirmDate() {
  const value = dateValue.value.join('-')
  if (dateField.value === 0) {
    filterForm.beginDate = beginOfDay(value)
  } else {
    filterForm.endDate = endOfDay(value)
  }
  dateVisible.value = false
}

function beginOfDay(date) {
  return date + ' 00:00:00'
}

function endOfDay(date) {
  return date + ' 23:59:59'
}

function checkDateOrder(beginDate, endDate) {
  if (!beginDate || !endDate) return true
  return beginDate <= endDate
}

/** 加载更多 */
function loadMore() {
  queryParams.pageNum++
  getList()
}

/** 下拉刷新 */
function onRefresh() {
  refreshing.value = true
  getList(true)
}

/** 查看详情 */
function openDetail(item) {
  detailData.value = { ...item }
  detailVisible.value = true
}

/** 解锁按钮操作 */
function handleUnlock() {
  const userName = detailData.value.userName
  showConfirmDialog({
    title: '解锁确认',
    message: '是否确认解锁用户"' + userName + '"数据项?'
  }).then(() => {
    return unlockLogininfor(userName)
  }).then(() => {
    showSuccessToast('用户' + userName + '解锁成功')
    detailVisible.value = false
    getList()
  }).catch(() => {})
}

/** 删除按钮操作 */
function handleDelete(row) {
  const infoIds = row.id
  if (!infoIds) {
    showToast('未获取到访问编号')
    return
  }
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除访问编号为"' + infoIds + '"的数据项?'
  }).then(() => {
    return delLogininfor(infoIds)
  }).then(() => {
    showSuccessToast('删除成功')
    detailVisible.value = false
    getList()
  }).catch(() => {})
}

/** 清空按钮操作 */
function handleClean() {
  showConfirmDialog({
    title: '清空确认',
    message: '是否确认清空所有登录日志数据项?'
  }).then(() => {
    return cleanLogininfor()
  }).then(() => {
    showSuccessToast('清空成功')
    getList(true)
  }).catch(() => {})
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download('monitor/logininfor/export', {
    ...queryParams
  }, `logininfor_${new Date().getTime()}.xlsx`)
}

/** 登录状态回显 */
function getStatusLabel(value) {
  const dict = sys_common_status.value.find(d => d.value === value)
  return dict ? dict.label : value
}

/** 访问时间格式化 */
function formatTime(time) {
  return time ? proxy.parseTime(time) : ''
}

getList(true)
</script>

<style lang="scss" scoped>
.logininfor-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
}

.page-body {
  padding: 12px;
}

.header-action {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  color: #fff;
}

.result-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 2px 10px;

  .result-text {
    font-size: 12px;
    color: #94A3B8;
  }

  .filter-entry {
    display: flex;
    align-items: center;
    gap: 4px;
    min-height: 44px;
    padding: 0 4px;
    font-size: 13px;
    color: #3B82F6;
  }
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

.log-list {
  display: flex;
  flex-direction: column;
  gap: 10px;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.log-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;

  .log-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .log-user {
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

  .log-meta {
    display: flex;
    align-items: center;
    margin-top: 6px;
    font-size: 12px;
    color: #94A3B8;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
      color: #64748B;
    }

    .ellipsis {
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .msg {
      color: #EF4444;
    }
  }

  .log-foot {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-top: 8px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;

    .log-time {
      flex: 1;
      min-width: 0;
      display: inline-flex;
      align-items: center;
      gap: 3px;
      font-size: 12px;
      color: #94A3B8;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .log-del {
      flex-shrink: 0;
      width: 44px;
      height: 44px;
      margin: -10px -12px -10px 0;
      display: flex;
      align-items: center;
      justify-content: center;
      color: #EF4444;
      font-size: 18px;
    }
  }
}

.load-more {
  text-align: center;
  padding: 12px 0;
  color: #3B82F6;
  font-size: 13px;
}

.bottom-bar {
  margin-top: 16px;

  .van-button {
    height: 44px;
  }
}

.close-btn {
  flex-shrink: 0;
  width: 44px;
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  color: #94A3B8;
}

.detail-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 16px;
  padding-bottom: calc(16px + env(safe-area-inset-bottom));
  box-sizing: border-box;

  .detail-header {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-shrink: 0;

    .detail-title {
      flex: 1;
      min-width: 0;
      margin: 0;
      font-size: 17px;
      font-weight: 800;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .detail-body {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    margin-top: 8px;

    .detail-row {
      display: flex;
      align-items: flex-start;
      gap: 12px;
      padding: 12px;
      margin-bottom: 8px;
      background: #F8FAFC;
      border-radius: 12px;

      .detail-label {
        width: 72px;
        flex-shrink: 0;
        font-size: 12px;
        color: #94A3B8;
        line-height: 20px;
      }

      .detail-value {
        flex: 1;
        min-width: 0;
        font-size: 13px;
        color: #0F172A;
        line-height: 20px;
        word-break: break-all;
      }
    }
  }
}

.form-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: #F8FAFC;
  box-sizing: border-box;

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
    padding-top: 4px;
  }
}

.popup-actions {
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
</style>
