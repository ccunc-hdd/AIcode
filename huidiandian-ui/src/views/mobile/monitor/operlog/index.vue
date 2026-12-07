<template>
  <div class="operlog-page">
    <mobile-page-header title="操作日志">
      <template #right>
        <div class="header-actions">
          <span v-hasPermi="['monitor:operlog:export']" class="header-action" @click="handleExport">
            <van-icon name="down" size="18" />
          </span>
          <span v-hasPermi="['monitor:operlog:remove']" class="header-action" @click="handleClean">
            <van-icon name="delete-o" size="18" />
          </span>
        </div>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <!-- 快速筛选 -->
      <div class="filter-chips">
        <span v-for="chip in quickChips" :key="chip.key" class="chip" :class="{ active: chip.active }"
          @click="setQuickFilter(chip.key)">{{ chip.label }}</span>
      </div>

      <!-- 列表操作 -->
      <div class="list-toolbar">
        <span class="toolbar-tip">已选 {{ selectedRows.length }} 条</span>
        <div class="toolbar-actions">
          <span class="toolbar-btn" @click="filterVisible = true"><van-icon name="filter-o" /> 筛选</span>
          <span v-hasPermi="['monitor:operlog:query']" class="toolbar-btn primary"
            :class="{ disabled: selectedRows.length !== 1 }" @click="handleView(selectedRows[0])">详细</span>
          <span v-hasPermi="['monitor:operlog:remove']" class="toolbar-btn danger"
            :class="{ disabled: selectedRows.length === 0 }" @click="handleDelete()">删除</span>
          <span v-if="selectedRows.length > 0" class="toolbar-btn" @click="clearSelection">取消选择</span>
        </div>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="operlog-list">
          <div v-for="item in operlogList" :key="item.operId" class="operlog-card"
            :class="{ selected: isSelected(item) }" @click="toggleSelect(item)">
            <div class="card-head">
              <span class="card-title">{{ item.title }}</span>
              <van-tag plain type="primary">{{ typeFormat(item) }}</van-tag>
            </div>
            <div class="card-meta">
              <span class="meta-item"><van-icon name="user-o" /> {{ item.operName }}</span>
              <span class="meta-item ip-item"><van-icon name="location-o" /> {{ item.operIp }}</span>
            </div>
            <div class="card-footer">
              <span class="meta-item"><van-icon name="clock-o" /> {{ parseTime(item.operTime) }}</span>
              <van-tag :type="item.status === 1 || item.status === '1' ? 'danger' : 'success'" plain>
                {{ statusLabel(item.status) }}
              </van-tag>
            </div>
          </div>
          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && operlogList.length === 0" description="暂无操作日志" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 操作日志详细 -->
    <van-popup v-model:show="detailVisible" position="bottom" round :style="{ height: '88%' }">
      <div class="detail-panel">
        <div class="panel-header">
          <h3 class="panel-title">操作日志详细</h3>
          <div class="panel-actions">
            <span v-hasPermi="['monitor:operlog:remove']" class="panel-action danger" @click="handleDelete(detailData)">
              <van-icon name="delete-o" size="18" />
            </span>
            <span class="panel-action" @click="detailVisible = false">
              <van-icon name="cross" size="18" />
            </span>
          </div>
        </div>
        <div class="detail-body">
          <div class="field-row">
            <span class="field-label">操作模块</span>
            <span class="field-value">{{ detailData.title }} / {{ typeFormat(detailData) }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">登录信息</span>
            <span class="field-value">{{ detailData.operName }} / {{ detailData.operIp }} / {{ detailData.operLocation }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">请求地址</span>
            <span class="field-value">{{ detailData.operUrl }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">请求方式</span>
            <span class="field-value">{{ detailData.requestMethod }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">操作方法</span>
            <span class="field-value">{{ detailData.method }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">请求参数</span>
            <span class="field-value block-value">{{ detailData.operParam }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">返回参数</span>
            <span class="field-value block-value">{{ detailData.jsonResult }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">操作状态</span>
            <span class="field-value">{{ statusLabel(detailData.status) }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">消耗时间</span>
            <span class="field-value">{{ detailData.costTime }}毫秒</span>
          </div>
          <div class="field-row">
            <span class="field-label">操作时间</span>
            <span class="field-value">{{ parseTime(detailData.operTime) }}</span>
          </div>
          <div v-if="detailData.status === 1 || detailData.status === '1'" class="field-row">
            <span class="field-label">异常信息</span>
            <span class="field-value block-value danger-value">{{ detailData.errorMsg }}</span>
          </div>
        </div>
        <div class="panel-footer">
          <van-button round block plain @click="detailVisible = false">关 闭</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 筛选 -->
    <van-popup v-model:show="filterVisible" position="bottom" round :style="{ height: '78%' }">
      <div class="filter-panel">
        <div class="panel-header">
          <h3 class="panel-title">筛选</h3>
          <div class="panel-actions">
            <span class="panel-action" @click="filterVisible = false">
              <van-icon name="cross" size="18" />
            </span>
          </div>
        </div>
        <div class="filter-body">
          <van-field v-model="queryParams.operIp" label="操作地址" placeholder="请输入操作地址" clearable />
          <van-field v-model="queryParams.title" label="系统模块" placeholder="请输入系统模块" clearable />
          <van-field v-model="queryParams.operName" label="操作人员" placeholder="请输入操作人员" clearable />
          <van-field readonly is-link label="操作类型" :model-value="typeLabel(queryParams.businessType)"
            placeholder="请选择操作类型" @click="typePickerVisible = true" />
          <van-field readonly is-link label="操作状态" :model-value="statusLabel(queryParams.status)"
            placeholder="请选择操作状态" @click="statusPickerVisible = true" />
          <div class="range-field">
            <span class="range-label">操作时间</span>
            <div class="range-inputs">
              <div class="range-cell" @click="openDatePicker('start')">{{ dateRange[0] || '开始日期' }}</div>
              <span class="range-separator">-</span>
              <div class="range-cell" @click="openDatePicker('end')">{{ dateRange[1] || '结束日期' }}</div>
            </div>
          </div>
        </div>
        <div class="panel-footer">
          <div class="footer-btns">
            <van-button round block plain @click="cancelFilter">取消</van-button>
            <van-button round block plain @click="resetFilter">重置</van-button>
            <van-button round block type="primary" @click="handleAdvancedQuery">查询</van-button>
          </div>
        </div>
      </div>
    </van-popup>

    <!-- 操作类型选择 -->
    <van-popup v-model:show="typePickerVisible" position="bottom" round>
      <van-picker :columns="typeColumns" :model-value="typePickerValue" @confirm="handleTypeConfirm"
        @cancel="typePickerVisible = false" />
    </van-popup>

    <!-- 操作状态选择 -->
    <van-popup v-model:show="statusPickerVisible" position="bottom" round>
      <van-picker :columns="statusColumns" :model-value="statusPickerValue" @confirm="handleStatusConfirm"
        @cancel="statusPickerVisible = false" />
    </van-popup>

    <!-- 操作时间选择 -->
    <van-popup v-model:show="datePickerVisible" position="bottom" round>
      <van-date-picker v-model="datePickerValue" :title="dateLabel" :min-date="minDate" :max-date="maxDate"
        @confirm="handleDateConfirm" @cancel="datePickerVisible = false" />
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { list, delOperlog, cleanOperlog } from '@/api/monitor/operlog'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()
const { sys_oper_type, sys_common_status } = proxy.useDict('sys_oper_type', 'sys_common_status')

const loading = ref(true)
const refreshing = ref(false)
const operlogList = ref([])
const total = ref(0)
const selectedRows = ref([])
const detailVisible = ref(false)
const detailData = ref({})
const filterVisible = ref(false)
const dateRange = ref([])

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  operIp: undefined,
  title: undefined,
  operName: undefined,
  businessType: undefined,
  status: undefined,
  orderByColumn: 'operTime',
  isAsc: 'descending'
})

const hasMore = computed(() => operlogList.value.length < total.value)
const selectedIds = computed(() => selectedRows.value.map(item => item.operId))

/** 操作类型选择列 */
const typeColumns = computed(() => [
  { text: '全部', value: '' },
  ...sys_oper_type.value.map(dict => ({ text: dict.label, value: dict.value }))
])

/** 操作状态选择列 */
const statusColumns = computed(() => [
  { text: '全部', value: '' },
  ...sys_common_status.value.map(dict => ({ text: dict.label, value: dict.value }))
])

const typePickerVisible = ref(false)
const statusPickerVisible = ref(false)

const typePickerValue = computed(() => [queryParams.businessType === undefined ? '' : queryParams.businessType])
const statusPickerValue = computed(() => [queryParams.status === undefined ? '' : queryParams.status])

/** 快速筛选标签 */
const quickChips = computed(() => [
  { key: 'all', label: '全部', active: queryParams.status === undefined && queryParams.businessType === undefined },
  { key: 'query', label: '查询', active: queryParams.businessType === '0' },
  { key: 'insert', label: '新增', active: queryParams.businessType === '1' },
  { key: 'update', label: '修改', active: queryParams.businessType === '2' },
  { key: 'delete', label: '删除', active: queryParams.businessType === '3' },
  { key: 'fail', label: '失败', active: queryParams.status === '1' }
])

/** 操作日志类型字典翻译 */
function typeFormat(row) {
  return proxy.selectDictLabel(sys_oper_type.value, row.businessType)
}

/** 操作状态文案 */
function statusLabel(value) {
  if (value === undefined || value === null || value === '') return '全部'
  return proxy.selectDictLabel(sys_common_status.value, value)
}

/** 操作类型文案 */
function typeLabel(value) {
  if (value === undefined || value === null || value === '') return '全部'
  return proxy.selectDictLabel(sys_oper_type.value, value)
}

/** 查询操作日志列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  list(proxy.addDateRange({ ...queryParams }, dateRange.value)).then(response => {
    const rows = response.rows || []
    total.value = response.total || 0
    operlogList.value = reset ? rows : [...operlogList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 快速筛选 */
function setQuickFilter(key) {
  if (key === 'all') {
    queryParams.businessType = undefined
    queryParams.status = undefined
  } else if (key === 'fail') {
    queryParams.status = '1'
  } else {
    queryParams.status = undefined
    queryParams.businessType = key === 'query' ? '0' : key === 'insert' ? '1' : key === 'update' ? '2' : '3'
  }
  getList(true)
}

/** 高级查询确认 */
function handleAdvancedQuery() {
  getList(true)
  filterVisible.value = false
}

/** 高级查询取消 */
function cancelFilter() {
  filterVisible.value = false
}

/** 重置按钮操作 */
function resetFilter() {
  dateRange.value = []
  queryParams.operIp = undefined
  queryParams.title = undefined
  queryParams.operName = undefined
  queryParams.businessType = undefined
  queryParams.status = undefined
  getList(true)
  filterVisible.value = false
}

const datePickerVisible = ref(false)
const dateType = ref('start')
const datePickerValue = ref(currentDateParts())
const minDate = new Date(2000, 0, 1)
const maxDate = new Date(2099, 11, 31)
const dateLabel = computed(() => (dateType.value === 'start' ? '选择开始日期' : '选择结束日期'))

/** 当前日期，用于日期选择器默认值 */
function currentDateParts() {
  const now = new Date()
  return [String(now.getFullYear()), String(now.getMonth() + 1).padStart(2, '0'), String(now.getDate()).padStart(2, '0')]
}

/** 取已选日期中的日期部分，喂给日期选择器 */
function dateParts(value) {
  if (!value) return currentDateParts()
  const parts = String(value).substring(0, 10).split('-')
  return parts.length === 3 ? parts : currentDateParts()
}

/** 打开日期选择器 */
function openDatePicker(type) {
  if (type === 'end' && !dateRange.value[0]) {
    showToast('请先选择开始日期')
    return
  }
  dateType.value = type
  datePickerValue.value = dateParts(dateRange.value[type === 'start' ? 0 : 1])
  datePickerVisible.value = true
}

/** 确认日期 */
function handleDateConfirm({ selectedValues }) {
  const value = selectedValues.join('-')
  if (dateType.value === 'start') {
    dateRange.value = [`${value} 00:00:00`, dateRange.value[1]]
  } else {
    dateRange.value = [dateRange.value[0], `${value} 23:59:59`]
  }
  datePickerVisible.value = false
}

/** 操作类型确认 */
function handleTypeConfirm({ selectedOptions }) {
  queryParams.businessType = selectedOptions[0].value === '' ? undefined : selectedOptions[0].value
  typePickerVisible.value = false
}

/** 操作状态确认 */
function handleStatusConfirm({ selectedOptions }) {
  queryParams.status = selectedOptions[0].value === '' ? undefined : selectedOptions[0].value
  statusPickerVisible.value = false
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  getList(true)
}

/** 是否已选中 */
function isSelected(row) {
  return selectedRows.value.some(item => item.operId === row.operId)
}

/** 点击卡片切换选中 */
function toggleSelect(row) {
  const index = selectedRows.value.findIndex(item => item.operId === row.operId)
  if (index > -1) {
    selectedRows.value.splice(index, 1)
  } else {
    selectedRows.value.push(row)
  }
}

function clearSelection() {
  selectedRows.value = []
}

/** 详细按钮操作 */
function handleView(row) {
  if (!row) {
    showToast('请先选择一条操作日志')
    return
  }
  detailData.value = row
  detailVisible.value = true
}

/** 删除按钮操作 */
function handleDelete(row) {
  const operIds = row && row.operId ? row.operId : selectedIds.value
  if (!operIds || operIds.length === 0) {
    showToast('请先选择要删除的操作日志')
    return
  }
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除日志编号为"' + operIds + '"的数据项?'
  }).then(() => {
    return delOperlog(operIds)
  }).then(() => {
    showSuccessToast('删除成功')
    clearSelection()
    detailVisible.value = false
    getList(true)
  }).catch(() => {})
}

/** 清空按钮操作 */
function handleClean() {
  showConfirmDialog({
    title: '清空确认',
    message: '是否确认清空所有操作日志数据项?'
  }).then(() => {
    return cleanOperlog()
  }).then(() => {
    showSuccessToast('清空成功')
    clearSelection()
    getList(true)
  }).catch(() => {})
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download('monitor/operlog/export', {
    ...proxy.addDateRange({ ...queryParams }, dateRange.value)
  }, `config_${new Date().getTime()}.xlsx`)
}

onMounted(() => {
  getList(true)
})
</script>

<style lang="scss" scoped>
.operlog-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
}

.page-body {
  padding: 12px;
}

.header-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;

  .header-action {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 44px;
    height: 44px;
    color: #fff;
  }
}

.filter-chips {
  display: flex;
  flex-wrap: nowrap;
  overflow-x: auto;
  gap: 8px;
  padding: 0 0 12px;
  -webkit-overflow-scrolling: touch;

  .chip {
    flex-shrink: 0;
    display: inline-flex;
    align-items: center;
    min-height: 34px;
    padding: 0 14px;
    border-radius: 17px;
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

.list-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
  font-size: 12px;
  color: #94A3B8;

  .toolbar-actions {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .toolbar-btn {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    min-height: 34px;
    padding: 0 12px;
    border-radius: 17px;
    background: #fff;
    color: #334155;
    font-size: 12px;

    &.primary {
      color: #3B82F6;
    }

    &.danger {
      color: #EF4444;
    }

    &.disabled {
      color: #CBD5E1;
    }
  }
}

.operlog-list {
  display: flex;
  flex-direction: column;
  gap: 10px;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.operlog-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  border: 1px solid transparent;

  &.selected {
    border-color: #3B82F6;
    background: #F8FAFC;
  }

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;

    .card-title {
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

  .card-meta {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #64748B;
  }

  .card-footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-top: 8px;
    font-size: 12px;
    color: #94A3B8;
  }

  .meta-item {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    min-width: 0;
  }

  .ip-item {
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.load-more {
  text-align: center;
  padding: 14px 0;
  min-height: 44px;
  color: #3B82F6;
  font-size: 13px;
}

/* 弹层公共结构 */
.panel-header {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  padding: 16px;

  .panel-title {
    flex: 1;
    min-width: 0;
    margin: 0;
    font-size: 17px;
    font-weight: 700;
    color: #0F172A;
  }

  .panel-actions {
    display: flex;
    align-items: center;
    gap: 10px;
  }

  .panel-action {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 44px;
    height: 44px;
    color: #64748B;

    &.danger {
      color: #EF4444;
    }
  }
}

.panel-footer {
  flex-shrink: 0;
  padding: 12px 16px;
  padding-bottom: calc(12px + env(safe-area-inset-bottom));
  border-top: 1px solid #F1F5F9;
  background: #fff;

  .footer-btns {
    display: flex;
    align-items: center;
    gap: 10px;

    .van-button {
      flex: 1;
      min-width: 0;
    }
  }
}

/* 详情弹层 */
.detail-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .detail-body {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 0 16px 16px;

    .field-row {
      display: flex;
      gap: 10px;
      padding: 10px 12px;
      margin-bottom: 8px;
      border-radius: 12px;
      background: #F1F5F9;
      font-size: 12px;

      .field-label {
        flex-shrink: 0;
        width: 62px;
        color: #94A3B8;
      }

      .field-value {
        flex: 1;
        min-width: 0;
        color: #334155;
        word-break: break-all;

        &.block-value {
          white-space: pre-wrap;
        }

        &.danger-value {
          color: #EF4444;
        }
      }
    }
  }
}

/* 筛选弹层 */
.filter-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .filter-body {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    background: #fff;

    :deep(.van-field__label) {
      width: 68px;
      color: #334155;
      font-size: 13px;
    }

    :deep(.van-field__control) {
      font-size: 13px;
    }
  }

  .range-field {
    display: flex;
    align-items: center;
    padding: 10px 16px;
    font-size: 13px;

    .range-label {
      flex-shrink: 0;
      width: 68px;
      color: #334155;
    }

    .range-inputs {
      flex: 1;
      min-width: 0;
      display: flex;
      align-items: center;
      gap: 6px;
    }

    .range-cell {
      flex: 1;
      min-width: 0;
      min-height: 44px;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 0 8px;
      border-radius: 10px;
      background: #F8FAFC;
      color: #334155;
      font-size: 12px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .range-separator {
      flex-shrink: 0;
      color: #94A3B8;
    }
  }
}
</style>
