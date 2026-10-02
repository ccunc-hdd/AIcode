<template>
  <div class="notice-flow-page">
    <mobile-page-header title="抄送任务" />

    <div class="page-body">
      <van-search v-model="queryParams.nodeName" placeholder="搜索任务名称" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <!-- 流程状态筛选入口：选择类条件不常驻，点击后从左侧抽屉展开 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: flowStatusFiltered }" @click="flowStatusDrawerVisible = true">
          {{ flowStatusFilterLabel }}
          <van-icon name="arrow-down" size="12" />
        </span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="notice-list">
          <div v-for="item in instanceList" :key="item.id" class="notice-card">
            <div class="notice-head">
              <span class="notice-flow">{{ item.flowName }}</span>
              <van-tag :type="getStatusType(item.flowStatus)">
                {{ getFlowStatusLabel(item.flowStatus) }}
              </van-tag>
            </div>
            <div class="notice-name">{{ item.nodeName }}</div>
            <div class="notice-meta">
              <span v-if="item.approver" class="meta-item"><van-icon name="user-o" /> {{ item.approver }}</span>
              <span class="meta-item"><van-icon name="clock-o" /> {{ formatTime(item.createTime) }}</span>
            </div>
            <div class="notice-actions">
              <van-button size="small" round type="primary" class="op-btn" @click="toFlowImage(item.id)">流程图</van-button>
            </div>
          </div>
          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && instanceList.length === 0" description="暂无抄送任务" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && instanceList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 流程状态筛选抽屉（选择类条件：侧边弹出） -->
    <van-popup v-model:show="flowStatusDrawerVisible" position="left" :style="{ width: '78%' }">
      <div class="status-panel">
        <div class="status-header">
          <h3>流程状态</h3>
          <van-icon name="cross" size="18" @click="flowStatusDrawerVisible = false" />
        </div>
        <div class="status-body">
          <div v-for="item in flowStatusOptions" :key="item.text" class="status-item"
            :class="{ active: isFlowStatusActive(item.value) }" @click="selectFlowStatus(item.value)">
            <span class="status-label">{{ item.text }}</span>
            <van-icon v-if="isFlowStatusActive(item.value)" name="success" size="16" color="#3B82F6" />
          </div>
        </div>
      </div>
    </van-popup>

    <!-- 流程图 -->
    <van-popup v-model:show="flowChartVisible" position="bottom" round :style="{ height: '85%' }" class="flow-chart-popup"
      @closed="onChartClosed">
      <div class="chart-panel">
        <div class="chart-header">
          <h3 class="chart-title">流程图</h3>
          <van-icon name="cross" size="18" @click="flowChartVisible = false" />
        </div>
        <div class="chart-body">
          <warm-chart :ins-id="insId" />
        </div>
        <div class="chart-bar">
          <van-button size="small" round block class="bar-btn" @click="flowChartVisible = false">关闭</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { copyPage } from '@/api/flow/execute'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'
import WarmChart from '@/views/pc/flow/definition/warm_chart.vue'

const { proxy } = getCurrentInstance()
const { flow_status } = proxy.useDict('flow_status')

const loading = ref(true)
const refreshing = ref(false)
const instanceList = ref([])
const total = ref(0)
const pageSize = 10

// 流程图
const insId = ref(null)
const flowChartVisible = ref(false)

const queryParams = reactive({
  pageNum: 1,
  pageSize,
  nodeName: undefined,
  flowStatus: undefined,
  nodeType: undefined,
  approver: undefined,
  flowName: undefined,
  createTime: undefined
})

const flowStatusOptions = computed(() => [
  { text: '全部', value: '' },
  ...flow_status.value.map(d => ({ text: d.label, value: d.value }))
])

/** 流程状态筛选抽屉 */
const flowStatusDrawerVisible = ref(false)

/** 已选中状态的字符串形式：未选时为空串 */
const flowStatusValue = computed(() =>
  queryParams.flowStatus === undefined || queryParams.flowStatus === null ? '' : String(queryParams.flowStatus)
)

/** 筛选入口文案：未选时显示条件名称，选中后显示选中项文本 */
const flowStatusFilterLabel = computed(() => getFlowStatusLabel(queryParams.flowStatus, '流程状态'))

/** 是否已按流程状态筛选（控制入口高亮） */
const flowStatusFiltered = computed(() => flowStatusValue.value !== '')

/** 抽屉选项是否为当前选中项 */
function isFlowStatusActive(value) {
  return flowStatusValue.value === String(value)
}

/** 流程状态选中：回填、关闭抽屉并触发查询；选「全部」即清空该条件 */
function selectFlowStatus(value) {
  queryParams.flowStatus = value
  flowStatusDrawerVisible.value = false
  handleQuery()
}

const hasMore = computed(() => instanceList.value.length < total.value)

/** 查询抄送任务列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  const params = { ...queryParams }
  if (params.nodeName === '') params.nodeName = undefined
  if (params.flowStatus === '' || params.flowStatus === null) params.flowStatus = undefined
  copyPage(params).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    instanceList.value = reset ? rows : [...instanceList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

function handleQuery() {
  getList(true)
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  getList(true)
}

function getFlowStatusLabel(value, fallback = '未知') {
  const dict = flow_status.value.find(d => String(d.value) === String(value))
  return dict ? dict.label : fallback
}

function getStatusType(value) {
  const dict = flow_status.value.find(d => String(d.value) === String(value))
  const label = dict ? dict.label : ''
  // 根据常见状态语义着色：完成/通过为绿，终止/撤销/退回为红，进行/审批/待办为蓝，其他为灰
  if (/完成|通过/.test(label)) return 'success'
  if (/终止|撤销|退回|驳回|作废/.test(label)) return 'danger'
  if (/进行|审批|待/.test(label)) return 'primary'
  return 'default'
}

function formatTime(time) {
  return time ? proxy.parseTime(time) : ''
}

function toFlowImage(instanceId) {
  insId.value = instanceId
  flowChartVisible.value = true
}

/** 关闭流程图后刷新背后数据 */
function onChartClosed() {
  insId.value = null
  getList(true)
}

onMounted(() => {
  getList(true)
})
</script>

<style lang="scss" scoped>
.notice-flow-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
}

.page-body {
  padding: 12px;
}

/* 选择类条件入口：不常驻选项，点击唤起左侧抽屉 */
.filter-chips {
  display: flex;
  align-items: center;
  margin-bottom: 12px;

  .chip {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    max-width: 100%;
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

/* 流程状态筛选抽屉 */
.status-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .status-header {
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

  .status-body {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 10px;

    .status-item {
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

      .status-label {
        flex: 1;
        min-width: 0;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }
  }
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 10px;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.notice-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;

  .notice-head {
    display: flex;
    align-items: center;
    gap: 8px;

    .notice-flow {
      flex: 1;
      min-width: 0;
      font-size: 12px;
      color: #64748B;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .notice-name {
    margin-top: 6px;
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
    word-break: break-all;
  }

  .notice-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #94A3B8;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
    }
  }

  .notice-actions {
    display: flex;
    flex-wrap: nowrap;
    justify-content: flex-end;
    gap: 6px;
    margin-top: 12px;

    .op-btn {
      min-height: 36px;
      padding: 0 8px;
      font-size: 12px;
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

.chart-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 16px;
  padding-bottom: calc(16px + env(safe-area-inset-bottom));

  .chart-header {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-shrink: 0;
    padding-bottom: 10px;

    .chart-title {
      flex: 1;
      margin: 0;
      font-size: 16px;
      font-weight: 700;
      color: #0F172A;
    }
  }

  .chart-body {
    flex: 1;
    min-height: 0;
    overflow: hidden;
    border-radius: 12px;
    background: #F1F5F9;
  }

  .chart-bar {
    flex-shrink: 0;
    padding-top: 12px;

    .bar-btn {
      min-height: 44px;
      font-size: 14px;
    }
  }
}
</style>
