<template>
  <div class="todo-page">
    <mobile-page-header title="待办任务" />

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
        <div class="todo-list">
          <div v-for="task in taskList" :key="task.id" class="todo-card">
            <div class="todo-head">
              <span class="todo-flow">{{ task.flowName }}</span>
              <van-tag :type="getStatusType(task.flowStatus)">
                {{ getFlowStatusLabel(task.flowStatus) }}
              </van-tag>
            </div>
            <div class="todo-name">{{ task.nodeName }}</div>
            <div class="todo-meta">
              <span v-if="task.approver" class="meta-item"><van-icon name="user-o" /> {{ task.approver }}</span>
              <span class="meta-item"><van-icon name="clock-o" /> {{ formatTime(task.createTime) }}</span>
            </div>
            <div class="todo-actions">
              <van-button size="small" round plain type="primary" v-hasPermi="['flow:execute:handle']"
                @click="transferShow(task)">转办</van-button>
              <van-button size="small" round type="primary" v-hasPermi="['flow:execute:handle']"
                @click="handleApprove(task)">办理</van-button>
            </div>
          </div>
          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && taskList.length === 0" description="暂无待办任务" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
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

    <!-- 办理面板 -->
    <flow-approve-popup v-model:show="approveVisible" :business-id="approveBusinessId" :task-id="approveTaskId"
      @refresh="onRefresh" />

    <!-- 转办选人 -->
    <user-select-popup v-model:show="transferVisible" title="选择转办人" mode="transfer" :task-id="transferTaskId"
      :selected-ids="transferSelectedIds" :multiple="false" @confirm="handleTransferConfirm" />
  </div>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { showSuccessToast, showFailToast, showToast } from 'vant'
import { toDoPage, getTaskById, interactiveType } from '@/api/flow/execute'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'
import FlowApprovePopup from '@/views/mobile/components/FlowApprovePopup.vue'
import UserSelectPopup from '@/views/mobile/components/UserSelectPopup.vue'

const { proxy } = getCurrentInstance()
const { flow_status } = proxy.useDict('flow_status')

const loading = ref(true)
const refreshing = ref(false)
const taskList = ref([])
const total = ref(0)
const pageSize = 10

// 办理面板
const approveVisible = ref(false)
const approveBusinessId = ref('')
const approveTaskId = ref('')

// 转办选人
const transferVisible = ref(false)
const transferTaskId = ref('')
const transferSelectedIds = ref([])

const queryParams = reactive({
  pageNum: 1,
  pageSize,
  nodeName: undefined,
  flowStatus: undefined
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

/** 查询待办列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  const params = { ...queryParams }
  if (params.nodeName === '') params.nodeName = undefined
  if (params.flowStatus === '' || params.flowStatus === null) params.flowStatus = undefined
  toDoPage(params).then(res => {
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
  // 根据常见状态语义着色：审批中/待办为蓝，完成为绿，终止/撤销/退回为红，其他为灰
  if (/完成|通过/.test(label)) return 'success'
  if (/终止|撤销|退回|驳回|作废/.test(label)) return 'danger'
  if (/进行|审批|待/.test(label)) return 'primary'
  return 'default'
}

function formatTime(time) {
  return time ? time.substring(0, 16) : ''
}

/** 办理 */
function handleApprove(task) {
  if (task.businessId && task.businessId.includes(':')) {
    approveBusinessId.value = task.businessId
    approveTaskId.value = task.id
    approveVisible.value = true
  } else {
    showToast('该类型流程表单请在电脑端办理')
  }
}

/** 转办 */
function transferShow(task) {
  transferTaskId.value = task.id
  transferSelectedIds.value = []
  transferVisible.value = true
  // 回显当前已指定的办理人
  getTaskById(task.id).then(res => {
    const data = res.data || {}
    transferSelectedIds.value = data.assigneePermission ? data.assigneePermission.split(',') : []
  }).catch(() => {})
}

function handleTransferConfirm(users) {
  if (!users.length) return
  const ids = users.map(u => u.id).join(',')
  interactiveType(transferTaskId.value, ids, '2').then(() => {
    showSuccessToast('转办成功')
    getList(true)
  }).catch(() => {
    showFailToast('转办失败')
  })
}

onMounted(() => {
  getList(true)
})
</script>

<style lang="scss" scoped>
.todo-page {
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

.todo-list {
  display: flex;
  flex-direction: column;
  gap: 10px;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.todo-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;

  .todo-head {
    display: flex;
    align-items: center;
    gap: 8px;

    .todo-flow {
      flex: 1;
      font-size: 12px;
      color: #64748B;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .todo-name {
    margin-top: 6px;
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
  }

  .todo-meta {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #94A3B8;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
    }
  }

  .todo-actions {
    display: flex;
    justify-content: flex-end;
    gap: 10px;
    margin-top: 12px;
  }
}

.load-more {
  text-align: center;
  padding: 12px 0;
  color: #3B82F6;
  font-size: 13px;
}
</style>
