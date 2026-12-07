<template>
  <div class="done-page">
    <mobile-page-header title="已办任务" />

    <div class="page-body">
      <van-search v-model="queryParams.nodeName" placeholder="搜索任务名称" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <!-- 流程状态筛选入口：选择类条件（11 项）不常驻，点击后从左侧抽屉展开 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: flowStatusFiltered }" @click="flowStatusDrawerVisible = true">
          {{ flowStatusFilterLabel }}
          <van-icon name="arrow-down" size="12" />
        </span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="done-list">
          <div v-for="task in taskList" :key="task.id" class="done-card">
            <div class="done-head">
              <span class="done-flow">{{ task.flowName }}</span>
              <van-tag :type="getStatusType(task.flowStatus)">
                {{ getFlowStatusLabel(task.flowStatus) }}
              </van-tag>
            </div>
            <div class="done-name">{{ task.nodeName }}</div>
            <div class="done-meta">
              <span v-if="task.approver" class="meta-item"><van-icon name="user-o" /> {{ task.approver }}</span>
              <span class="meta-item"><van-icon name="clock-o" /> {{ formatTime(task.createTime) }}</span>
            </div>
            <div class="done-actions">
              <van-button v-hasPermi="['flow:execute:doneList']" size="small" round type="primary" class="op-btn"
                @click="showDoneList(task)">审批记录</van-button>
              <van-button size="small" round class="op-btn" @click="toFlowImage(task.instanceId)">流程图</van-button>
              <van-button v-if="task.ext" size="small" round class="op-btn" @click="handleView(task)">查看</van-button>
            </div>
          </div>
          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && taskList.length === 0" description="暂无已办任务" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && taskList.length > 0" class="list-end">共 {{ total }} 条数据</div>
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

    <!-- 审批记录（流程历史记录） -->
    <van-popup v-model:show="historyVisible" position="bottom" round :style="{ height: '88%' }">
      <div class="panel">
        <div class="panel-header">
          <h3 class="panel-title">审批记录</h3>
          <span class="panel-action" @click="historyVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="panel-body">
          <div class="history-sub">{{ historyTitle }}</div>
          <div v-for="(item, index) in historyList" :key="item.id || index" class="history-item">
            <div class="history-head">
              <span class="history-node">{{ item.nodeName }}</span>
              <van-tag :type="getStatusType(item.flowStatus)" plain>
                {{ getFlowStatusLabel(item.flowStatus) }}
              </van-tag>
            </div>
            <div v-if="item.targetNodeName" class="history-row">
              <span class="row-label">结束节点</span>
              <span class="row-value">{{ item.targetNodeName }}</span>
            </div>
            <div class="history-row">
              <span class="row-label">审批人</span>
              <span class="row-value">{{ item.approver || '无' }}</span>
            </div>
            <div class="history-row">
              <span class="row-label">协作类型</span>
              <span class="row-value">{{ getCooperateLabel(item.cooperateType) }}</span>
            </div>
            <div v-if="item.collaborator" class="history-row">
              <span class="row-label">协作人</span>
              <span class="row-value">{{ item.collaborator }}</span>
            </div>
            <div class="history-row">
              <span class="row-label">创建时间</span>
              <span class="row-value">{{ formatTime(item.createTime) }}</span>
            </div>
            <div v-if="item.message" class="history-message">{{ item.message }}</div>
          </div>
          <van-loading v-if="historyLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!historyLoading && historyList.length === 0" description="暂无审批记录" />
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="historyVisible = false">关 闭</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 流程图 -->
    <van-popup v-model:show="flowChartVisible" position="bottom" round :style="{ height: '85%' }" class="flow-chart-popup"
      @closed="onChartClosed">
      <div class="chart-panel">
        <div class="chart-header">
          <h3 class="chart-title">流程图</h3>
          <span class="panel-action" @click="flowChartVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="chart-body">
          <warm-chart :ins-id="insId" />
        </div>
        <div class="chart-bar">
          <van-button size="small" round block class="bar-btn" @click="flowChartVisible = false">关 闭</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 业务详情 -->
    <van-popup v-model:show="detailVisible" position="bottom" round :style="{ height: '80%' }">
      <div class="panel">
        <div class="panel-header">
          <h3 class="panel-title">业务详情</h3>
          <span class="panel-action" @click="detailVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="panel-body">
          <div v-for="row in detailRows" :key="row.label" class="field-row">
            <span class="field-label">{{ row.label }}</span>
            <span class="field-value">{{ row.value }}</span>
          </div>
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="detailVisible = false">关 闭</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { donePage, doneList } from '@/api/flow/execute'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'
import WarmChart from '@/views/pc/flow/definition/warm_chart.vue'

const { proxy } = getCurrentInstance()
const { flow_status, cooperate_type } = proxy.useDict('flow_status', 'cooperate_type')

const loading = ref(true)
const refreshing = ref(false)
const taskList = ref([])
const total = ref(0)
const pageSize = 10

// 审批记录
const historyVisible = ref(false)
const historyLoading = ref(false)
const historyList = ref([])
const historyTitle = ref('')

// 流程图
const insId = ref(null)
const flowChartVisible = ref(false)

// 业务详情
const detailVisible = ref(false)
const detailRows = ref([])

const queryParams = reactive({
  pageNum: 1,
  pageSize,
  nodeName: undefined,
  flowStatus: undefined,
  createBy: undefined,
  createTime: undefined
})

/** 流程状态筛选抽屉 */
const flowStatusDrawerVisible = ref(false)

const flowStatusOptions = computed(() => [
  { text: '全部', value: '' },
  ...flow_status.value.map(d => ({ text: d.label, value: d.value }))
])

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

const hasMore = computed(() => taskList.value.length < total.value)

/** 查询已办任务列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  const params = { ...queryParams }
  if (params.nodeName === '') params.nodeName = undefined
  if (params.flowStatus === '' || params.flowStatus === null) params.flowStatus = undefined
  donePage(params).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    taskList.value = reset ? rows : [...taskList.value, ...rows]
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

function getCooperateLabel(value) {
  const label = proxy.selectDictLabel(cooperate_type.value, value)
  return label || '无'
}

function formatTime(time) {
  return time ? proxy.parseTime(time) : ''
}

/** 审批记录 */
function showDoneList(task) {
  historyTitle.value = `${task.flowName || ''} ${task.nodeName || ''}`.trim()
  historyList.value = []
  historyVisible.value = true
  historyLoading.value = true
  doneList(task.instanceId).then(res => {
    historyList.value = Array.isArray(res.data) ? res.data : []
    historyLoading.value = false
  }).catch(() => {
    historyLoading.value = false
  })
}

/** 流程图 */
function toFlowImage(instanceId) {
  insId.value = instanceId
  flowChartVisible.value = true
}

/** 关闭流程图后刷新背后数据 */
function onChartClosed() {
  insId.value = null
  getList(true)
}

/** 业务详情：展示已办任务字段与 ext 中的业务表对象 */
function handleView(task) {
  const rows = [
    { label: '流程名称', value: task.flowName },
    { label: '任务名称', value: task.nodeName },
    { label: '流程实例id', value: task.instanceId },
    { label: '审批人', value: task.approver },
    { label: '协作类型', value: getCooperateLabel(task.cooperateType) },
    { label: '协作人', value: task.collaborator },
    { label: '流程状态', value: getFlowStatusLabel(task.flowStatus) },
    { label: '审批意见', value: task.message },
    { label: '审批时间', value: formatTime(task.createTime) },
    { label: '业务id', value: task.businessId }
  ]
  const ext = parseExt(task.ext)
  if (ext) {
    Object.keys(ext).forEach(key => {
      const value = ext[key]
      if (value === null || value === undefined || value === '') return
      rows.push({
        label: key,
        value: typeof value === 'object' ? JSON.stringify(value) : String(value)
      })
    })
  }
  detailRows.value = rows.filter(row => row.value !== null && row.value !== undefined && row.value !== '')
  detailVisible.value = true
}

/** 解析 ext 业务对象 JSON */
function parseExt(ext) {
  if (!ext) return null
  try {
    const parsed = JSON.parse(ext)
    return parsed && typeof parsed === 'object' ? parsed : null
  } catch (e) {
    return null
  }
}

onMounted(() => {
  getList(true)
})
</script>

<style lang="scss" scoped>
.done-page {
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

.done-list {
  display: flex;
  flex-direction: column;
  gap: 10px;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.done-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;

  .done-head {
    display: flex;
    align-items: center;
    gap: 8px;

    .done-flow {
      flex: 1;
      min-width: 0;
      font-size: 12px;
      color: #64748B;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .done-name {
    margin-top: 6px;
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
    word-break: break-all;
  }

  .done-meta {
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

  .done-actions {
    display: flex;
    flex-wrap: nowrap;
    align-items: center;
    justify-content: flex-end;
    gap: 6px;
    margin-top: 12px;

    .op-btn {
      flex-shrink: 0;
      min-width: 0;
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

/* 弹层公共结构 */
.panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.panel-header {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  padding: 8px 12px 8px 16px;

  .panel-title {
    flex: 1;
    min-width: 0;
    margin: 0;
    font-size: 17px;
    font-weight: 700;
    color: #0F172A;
  }

  .panel-action {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 44px;
    height: 44px;
    color: #64748B;
  }
}

.panel-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 0 16px 16px;
}

.panel-footer {
  flex-shrink: 0;
  padding: 12px 16px;
  padding-bottom: calc(12px + env(safe-area-inset-bottom));
  border-top: 1px solid #F1F5F9;
  background: #fff;

  .footer-btn {
    flex: 1;
    min-width: 0;
    min-height: 44px;
    font-size: 14px;
  }
}

/* 审批记录 */
.history-sub {
  margin-bottom: 10px;
  font-size: 12px;
  color: #64748B;
  word-break: break-all;
}

.history-item {
  padding: 12px;
  margin-bottom: 8px;
  border-radius: 12px;
  background: #fff;

  .history-head {
    display: flex;
    align-items: center;
    gap: 8px;

    .history-node {
      flex: 1;
      min-width: 0;
      font-size: 14px;
      font-weight: 700;
      color: #0F172A;
      word-break: break-all;
    }
  }

  .history-row {
    display: flex;
    gap: 10px;
    margin-top: 6px;
    font-size: 12px;

    .row-label {
      flex-shrink: 0;
      width: 60px;
      color: #94A3B8;
    }

    .row-value {
      flex: 1;
      min-width: 0;
      color: #334155;
      word-break: break-all;
    }
  }

  .history-message {
    margin-top: 8px;
    padding: 8px 10px;
    border-left: 3px solid #BFDBFE;
    border-radius: 0 8px 8px 0;
    background: #F1F5F9;
    font-size: 12px;
    line-height: 1.6;
    color: #334155;
    word-break: break-all;
  }
}

/* 业务详情 */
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
    width: 68px;
    color: #94A3B8;
  }

  .field-value {
    flex: 1;
    min-width: 0;
    color: #334155;
    word-break: break-all;
  }
}

/* 流程图 */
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
