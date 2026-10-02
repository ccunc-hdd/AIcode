<template>
  <div class="ai-step-quality-page">
    <mobile-page-header title="AI 质量看板">
      <template #right>
        <span class="header-action" @click="openAdvanced">
          <van-icon name="filter-o" size="18" />
        </span>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <div class="page-hint">对比各模型与提示词版本在 W1/W2/W3 步骤的首轮通过率、最终通过率、Token 与耗时。</div>

      <van-search v-model="queryParams.model" placeholder="搜索模型名" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <!-- 时间范围 -->
      <div class="range-row">
        <van-icon name="clock-o" class="range-icon" />
        <span class="range-text">{{ rangeText }}</span>
        <span class="range-action" @click="openCalendar('page')">选择</span>
      </div>

      <!-- 步骤筛选 -->
      <div class="filter-row">
        <span class="filter-label">步骤</span>
        <div class="filter-chips">
          <span class="chip" :class="{ active: queryParams.stepId === undefined }"
            @click="setStepId(undefined)">全部</span>
          <span v-for="item in stepOptions" :key="item.value" class="chip"
            :class="{ active: queryParams.stepId === item.value }" @click="setStepId(item.value)">{{ item.text }}</span>
        </div>
      </div>

      <!-- 首轮通过筛选 -->
      <div class="filter-row">
        <span class="filter-label">首轮通过</span>
        <div class="filter-chips">
          <span class="chip" :class="{ active: queryParams.firstPass === undefined }"
            @click="setFirstPass(undefined)">全部</span>
          <span v-for="item in passOptions" :key="item.value" class="chip"
            :class="{ active: queryParams.firstPass === item.value }"
            @click="setFirstPass(item.value)">{{ item.text }}</span>
        </div>
      </div>

      <!-- 最终通过筛选 -->
      <div class="filter-row">
        <span class="filter-label">最终通过</span>
        <div class="filter-chips">
          <span class="chip" :class="{ active: queryParams.finalPass === undefined }"
            @click="setFinalPass(undefined)">全部</span>
          <span v-for="item in passOptions" :key="item.value" class="chip"
            :class="{ active: queryParams.finalPass === item.value }"
            @click="setFinalPass(item.value)">{{ item.text }}</span>
        </div>
      </div>

      <div class="tool-row">
        <van-button class="tool-btn" size="small" round plain @click="resetQuery">重置筛选</van-button>
        <van-button class="tool-btn" size="small" round plain type="primary" @click="loadAggregate">刷新聚合</van-button>
      </div>

      <!-- 指标卡：一行两个 -->
      <div class="metric-grid">
        <div v-for="item in metrics" :key="item.key" class="metric-card">
          <div class="metric-label">{{ item.label }}</div>
          <div class="metric-value">{{ item.value }}</div>
        </div>
      </div>

      <van-tabs v-model:active="activeTab" class="list-tabs" color="#3B82F6" title-active-color="#3B82F6"
        background="#fff">
        <van-tab title="聚合看板" name="aggregate" />
        <van-tab title="明细日志" name="log" />
      </van-tabs>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="data-list">
          <!-- 聚合看板卡片 -->
          <template v-if="activeTab === 'aggregate'">
            <div v-for="row in aggregateRows" :key="row.stepId + '-' + row.model + '-' + row.promptVersion"
              class="data-card" @click="openAggregateDetail(row)">
              <div class="card-head">
                <span class="card-title">{{ row.stepId || '-' }} · {{ row.model || '-' }}</span>
                <van-icon name="arrow" class="card-arrow" />
              </div>
              <div class="card-sub">{{ row.promptVersion || '未记录提示词版本' }}</div>
              <div class="card-grid">
                <div class="grid-item">
                  <span class="grid-label">样本数</span>
                  <span class="grid-value">{{ row.totalCount == null ? '-' : row.totalCount }}</span>
                </div>
                <div class="grid-item">
                  <span class="grid-label">首轮通过率</span>
                  <span class="grid-value">{{ formatRate(row.firstPassRate) }}</span>
                </div>
                <div class="grid-item">
                  <span class="grid-label">最终通过率</span>
                  <span class="grid-value">{{ formatRate(row.finalPassRate) }}</span>
                </div>
                <div class="grid-item">
                  <span class="grid-label">均总Token</span>
                  <span class="grid-value">{{ formatNum(row.avgTotalTokens) }}</span>
                </div>
              </div>
            </div>
          </template>

          <!-- 明细日志卡片 -->
          <template v-else>
            <div v-for="row in rows" :key="row.id" class="data-card" @click="openLogDetail(row)">
              <div class="card-head">
                <span class="card-title">{{ row.model || '-' }}</span>
                <van-icon name="arrow" class="card-arrow" />
              </div>
              <div class="card-sub">
                <van-tag plain>{{ row.stepId || '-' }}</van-tag>
                <van-tag plain :type="row.firstPass === 1 ? 'success' : 'danger'">
                  首轮 {{ row.firstPass === 1 ? '是' : '否' }}
                </van-tag>
                <van-tag plain :type="row.finalPass === 1 ? 'success' : 'danger'">
                  最终 {{ row.finalPass === 1 ? '是' : '否' }}
                </van-tag>
              </div>
              <div class="card-grid">
                <div class="grid-item">
                  <span class="grid-label">尝试</span>
                  <span class="grid-value">{{ row.attemptCount == null ? '-' : row.attemptCount }}</span>
                </div>
                <div class="grid-item">
                  <span class="grid-label">总Token</span>
                  <span class="grid-value">{{ row.totalTokens == null ? '-' : row.totalTokens }}</span>
                </div>
                <div class="grid-item">
                  <span class="grid-label">步骤耗时ms</span>
                  <span class="grid-value">{{ row.stepElapsedMs == null ? '-' : row.stepElapsedMs }}</span>
                </div>
                <div class="grid-item">
                  <span class="grid-label">时间</span>
                  <span class="grid-value">{{ parseTime(row.createTime) }}</span>
                </div>
              </div>
            </div>
          </template>

          <van-loading v-if="listLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!listLoading && currentCount === 0"
            :description="activeTab === 'aggregate' ? '暂无聚合数据' : '暂无明细日志'" />
          <div v-if="hasMore && !listLoading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !listLoading && currentCount > 0" class="list-end">
            {{ activeTab === 'aggregate' ? '共 ' + currentCount + ' 组聚合数据' : '共 ' + total + ' 条数据' }}
          </div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 高级查询 -->
    <van-popup v-model:show="advancedOpen" position="bottom" round :style="popupStyle('advanced', '76%')"
      @closed="onAdvancedClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'advanced')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">高级查询</h3>
          <span class="panel-action" @click="advancedOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-cell-group :border="false" class="form-group">
            <van-field :model-value="optionLabel(stepPickerColumns, advancedForm.stepId)" label="步骤" placeholder="请选择步骤"
              readonly is-link @click="openPicker('stepId')" />
            <van-field v-model="advancedForm.model" label="模型" placeholder="请输入模型名" clearable />
            <van-field :model-value="optionLabel(passPickerColumns, advancedForm.firstPass)" label="首轮通过"
              placeholder="请选择首轮通过" readonly is-link @click="openPicker('firstPass')" />
            <van-field :model-value="optionLabel(passPickerColumns, advancedForm.finalPass)" label="最终通过"
              placeholder="请选择最终通过" readonly is-link @click="openPicker('finalPass')" />
            <van-field :model-value="advancedRangeText" label="时间范围" placeholder="请选择时间范围" readonly is-link
              @click="openCalendar('advanced')" />
          </van-cell-group>
          <div class="form-tip">聚合看板按所选时间范围统计，未选时间范围时无法刷新聚合。</div>
        </div>

        <div class="panel-footer">
          <van-button class="footer-btn" round block plain @click="advancedOpen = false">取消</van-button>
          <van-button class="footer-btn" round block type="primary" @click="handleAdvancedQuery">查询</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 时间范围选择 -->
    <van-popup v-model:show="calendarOpen" position="bottom" round :style="popupStyle('calendar', '68%')"
      @closed="onCalendarClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'calendar')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">选择时间范围</h3>
          <span class="panel-action" @click="calendarOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body calendar-body">
          <van-calendar :key="calendarKey" class="range-calendar" :poppable="false" :show-confirm="false" type="range"
            :min-date="calendarMinDate" :max-date="calendarMaxDate" :default-date="calendarDefaultDate"
            :allow-same-day="true" color="#3B82F6" @confirm="onCalendarConfirm" />
        </div>

        <div class="panel-footer">
          <van-button class="footer-btn" round block plain @click="calendarOpen = false">取消</van-button>
          <van-button class="footer-btn" round block type="primary" @click="confirmCalendar">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 高级查询选项选择 -->
    <van-popup v-model:show="pickerVisible" position="bottom" round>
      <van-picker :title="pickerTitle" :columns="pickerColumns" :model-value="pickerValue"
        @confirm="handlePickerConfirm" @cancel="pickerVisible = false" />
    </van-popup>

    <!-- 聚合明细 -->
    <van-popup v-model:show="aggregateDetailOpen" position="bottom" round
      :style="popupStyle('aggregateDetail', '82%')" @closed="onAggregateDetailClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'aggregateDetail')"
          @touchmove.passive="onDragMove" @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">聚合明细</h3>
          <span class="panel-action" @click="aggregateDetailOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <div class="detail-row">
            <span class="detail-label">步骤</span>
            <span class="detail-value">{{ aggregateDetail.stepId || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">模型</span>
            <span class="detail-value">{{ aggregateDetail.model || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">提示词版本</span>
            <span class="detail-value">{{ aggregateDetail.promptVersion || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">样本数</span>
            <span class="detail-value">{{ aggregateDetail.totalCount == null ? '-' : aggregateDetail.totalCount }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">首轮通过率</span>
            <span class="detail-value">{{ formatRate(aggregateDetail.firstPassRate) }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">最终通过率</span>
            <span class="detail-value">{{ formatRate(aggregateDetail.finalPassRate) }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">均输入Token</span>
            <span class="detail-value">{{ formatNum(aggregateDetail.avgInputTokens) }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">均总Token</span>
            <span class="detail-value">{{ formatNum(aggregateDetail.avgTotalTokens) }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">均尝试</span>
            <span class="detail-value">{{ formatNum(aggregateDetail.avgAttemptCount) }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">P50耗时ms</span>
            <span class="detail-value">{{ aggregateDetail.p50StepElapsedMs == null ? '-' :
              aggregateDetail.p50StepElapsedMs }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">P95耗时ms</span>
            <span class="detail-value">{{ aggregateDetail.p95StepElapsedMs == null ? '-' :
              aggregateDetail.p95StepElapsedMs }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">均Golden数</span>
            <span class="detail-value">{{ formatNum(aggregateDetail.avgGoldenSampleCount) }}</span>
          </div>
        </div>

        <div class="panel-footer">
          <van-button class="footer-btn" round block plain @click="aggregateDetailOpen = false">关闭</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 日志明细 -->
    <van-popup v-model:show="logDetailOpen" position="bottom" round :style="popupStyle('logDetail', '88%')"
      @closed="onLogDetailClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'logDetail')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">日志明细</h3>
          <span class="panel-action" @click="logDetailOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <div class="detail-row">
            <span class="detail-label">步骤</span>
            <span class="detail-value">{{ logDetail.stepId || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">模型</span>
            <span class="detail-value">{{ logDetail.model || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">提示词版本</span>
            <span class="detail-value">{{ logDetail.promptVersion || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">首轮通过</span>
            <span class="detail-value">{{ logDetail.firstPass === 1 ? '是' : '否' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">最终通过</span>
            <span class="detail-value">{{ logDetail.finalPass === 1 ? '是' : '否' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">尝试</span>
            <span class="detail-value">{{ logDetail.attemptCount == null ? '-' : logDetail.attemptCount }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">输入Token</span>
            <span class="detail-value">{{ logDetail.inputTokens == null ? '-' : logDetail.inputTokens }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">总Token</span>
            <span class="detail-value">{{ logDetail.totalTokens == null ? '-' : logDetail.totalTokens }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">步骤耗时ms</span>
            <span class="detail-value">{{ logDetail.stepElapsedMs == null ? '-' : logDetail.stepElapsedMs }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">Golden</span>
            <span class="detail-value">{{ logDetail.goldenSampleCount == null ? '-' : logDetail.goldenSampleCount }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">错误类型</span>
            <span class="detail-value">{{ logDetail.errorType || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">traceId</span>
            <span class="detail-value">{{ logDetail.traceId || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">时间</span>
            <span class="detail-value">{{ parseTime(logDetail.createTime) }}</span>
          </div>
        </div>

        <div class="panel-footer">
          <van-button class="footer-btn" round block plain @click="logDetailOpen = false">关闭</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobileAiStepQuality">
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { showToast } from 'vant'
import { listAiStepQuality, aggregateAiStepQuality } from '@/api/lowCode/aiStepQuality'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()

const stepOptions = [
  { text: 'W1', value: 'W1' },
  { text: 'W2', value: 'W2' },
  { text: 'W3', value: 'W3' }
]

const passOptions = [
  { text: '是', value: 1 },
  { text: '否', value: 0 }
]

const stepPickerColumns = [{ text: '全部', value: '' }, ...stepOptions]
const passPickerColumns = [{ text: '全部', value: '' }, ...passOptions]

const loading = ref(true)
const aggregateLoading = ref(true)
const refreshing = ref(false)
const rows = ref([])
const aggregateRows = ref([])
const total = ref(0)
const activeTab = ref('aggregate')
const dateRange = ref([])

const queryParams = reactive({
  pageNum: 1,
  pageSize: 15,
  stepId: undefined,
  model: undefined,
  firstPass: undefined,
  finalPass: undefined,
  beginTime: undefined,
  endTime: undefined
})

// 高级查询
const advancedOpen = ref(false)
const advancedForm = reactive({
  stepId: undefined,
  model: undefined,
  firstPass: undefined,
  finalPass: undefined,
  dateRange: []
})

// 时间范围选择
const calendarOpen = ref(false)
const calendarFrom = ref('page')
const calendarKey = ref(0)
const tempRange = ref([])
const calendarMaxDate = new Date()
const calendarMinDate = new Date(new Date().getFullYear() - 1, new Date().getMonth(), new Date().getDate())

// 选项选择器
const pickerVisible = ref(false)
const pickerTitle = ref('')
const pickerField = ref('')
const pickerColumns = ref([])
const pickerValue = ref([])

// 详情
const aggregateDetailOpen = ref(false)
const aggregateDetail = ref({})
const logDetailOpen = ref(false)
const logDetail = ref({})

const listLoading = computed(() => (activeTab.value === 'aggregate' ? aggregateLoading.value : loading.value))
const currentCount = computed(() => (activeTab.value === 'aggregate' ? aggregateRows.value.length : rows.value.length))
const hasMore = computed(() => activeTab.value === 'log' && rows.value.length < total.value)

/** 时间范围文案 */
const rangeText = computed(() => formatRangeText(dateRange.value))

/** 高级查询弹层中的时间范围文案 */
const advancedRangeText = computed(() => formatRangeText(advancedForm.dateRange))

/** 指标卡：由聚合数据加权计算，一行两个 */
const metrics = computed(() => {
  const list = aggregateRows.value || []
  let totalCount = 0
  let firstPassSum = 0
  let finalPassSum = 0
  let totalTokenSum = 0
  let tokenWeight = 0
  list.forEach(row => {
    const count = Number(row.totalCount) || 0
    totalCount += count
    if (row.firstPassRate != null) {
      firstPassSum += Number(row.firstPassRate) * count
    }
    if (row.finalPassRate != null) {
      finalPassSum += Number(row.finalPassRate) * count
    }
    if (row.avgTotalTokens != null) {
      totalTokenSum += Number(row.avgTotalTokens) * count
      tokenWeight += count
    }
  })
  return [
    { key: 'totalCount', label: '样本数', value: list.length === 0 ? '-' : String(totalCount) },
    { key: 'firstPassRate', label: '首轮通过率', value: totalCount > 0 ? formatRate(firstPassSum / totalCount) : '-' },
    { key: 'finalPassRate', label: '最终通过率', value: totalCount > 0 ? formatRate(finalPassSum / totalCount) : '-' },
    { key: 'avgTotalTokens', label: '均总Token', value: tokenWeight > 0 ? formatNum(totalTokenSum / tokenWeight) : '-' }
  ]
})

/** 默认时间范围：最近 7 天 */
function defaultRange() {
  const end = new Date()
  const begin = new Date(end.getTime() - 7 * 24 * 3600 * 1000)
  const fmt = (d) => proxy.parseTime(d, '{y}-{m}-{d} {h}:{i}:{s}')
  dateRange.value = [fmt(begin), fmt(end)]
}

/** 时间范围同步到查询条件 */
function applyDateRange() {
  if (dateRange.value && dateRange.value.length === 2) {
    queryParams.beginTime = dateRange.value[0]
    queryParams.endTime = dateRange.value[1]
  } else {
    queryParams.beginTime = undefined
    queryParams.endTime = undefined
  }
}

/** 查询明细日志列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  applyDateRange()
  loading.value = true
  listAiStepQuality(queryParams).then(response => {
    const list = response.rows || []
    total.value = response.total || 0
    rows.value = queryParams.pageNum === 1 ? list : [...rows.value, ...list]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 查询聚合看板 */
function loadAggregate() {
  applyDateRange()
  if (!queryParams.beginTime || !queryParams.endTime) {
    showToast('请先选择时间范围')
    return
  }
  aggregateLoading.value = true
  aggregateAiStepQuality({
    beginTime: queryParams.beginTime,
    endTime: queryParams.endTime,
    stepId: queryParams.stepId,
    model: queryParams.model
  }).then(response => {
    aggregateRows.value = response.data || []
    aggregateLoading.value = false
    refreshing.value = false
  }).catch(() => {
    aggregateLoading.value = false
    refreshing.value = false
  })
}

/** 查询按钮操作 */
function handleQuery() {
  queryParams.pageNum = 1
  getList(true)
  loadAggregate()
}

/** 重置按钮操作 */
function resetQuery() {
  queryParams.model = undefined
  queryParams.stepId = undefined
  queryParams.firstPass = undefined
  queryParams.finalPass = undefined
  defaultRange()
  handleQuery()
}

function setStepId(stepId) {
  queryParams.stepId = stepId
  handleQuery()
}

function setFirstPass(firstPass) {
  queryParams.firstPass = firstPass
  handleQuery()
}

function setFinalPass(finalPass) {
  queryParams.finalPass = finalPass
  handleQuery()
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  getList(true)
  loadAggregate()
}

/** 通过率格式化 */
function formatRate(value) {
  if (value == null || Number.isNaN(Number(value))) {
    return '-'
  }
  return (Number(value) * 100).toFixed(1) + '%'
}

/** 数值格式化 */
function formatNum(value) {
  if (value == null || Number.isNaN(Number(value))) {
    return '-'
  }
  return Number(value).toFixed(1)
}

function formatRangeText(range) {
  if (!range || range.length !== 2) {
    return '未选择时间范围'
  }
  return range[0].substring(0, 16) + ' 至 ' + range[1].substring(0, 16)
}

/** 打开高级查询 */
function openAdvanced() {
  advancedForm.stepId = queryParams.stepId
  advancedForm.model = queryParams.model
  advancedForm.firstPass = queryParams.firstPass
  advancedForm.finalPass = queryParams.finalPass
  advancedForm.dateRange = dateRange.value ? dateRange.value.slice() : []
  advancedOpen.value = true
}

/** 高级查询提交 */
function handleAdvancedQuery() {
  queryParams.stepId = advancedForm.stepId
  queryParams.model = advancedForm.model
  queryParams.firstPass = advancedForm.firstPass
  queryParams.finalPass = advancedForm.finalPass
  if (advancedForm.dateRange && advancedForm.dateRange.length === 2) {
    dateRange.value = advancedForm.dateRange.slice()
  }
  advancedOpen.value = false
}

/** 高级查询弹层关闭后刷新背后数据 */
function onAdvancedClosed() {
  handleQuery()
}

/** 打开时间范围选择 */
function openCalendar(from) {
  calendarFrom.value = from
  tempRange.value = from === 'advanced' ? advancedForm.dateRange.slice() : dateRange.value.slice()
  calendarKey.value++
  calendarOpen.value = true
}

const calendarDefaultDate = computed(() => {
  const range = tempRange.value
  if (range && range.length === 2) {
    return [new Date(range[0].replace(/-/g, '/')), new Date(range[1].replace(/-/g, '/'))]
  }
  return [calendarMinDate, calendarMaxDate]
})

/** 日历选中范围 */
function onCalendarConfirm(value) {
  const list = Array.isArray(value) ? value : [value]
  if (list.length !== 2) {
    return
  }
  const fmt = (d) => proxy.parseTime(d, '{y}-{m}-{d}')
  tempRange.value = [fmt(list[0]) + ' 00:00:00', fmt(list[1]) + ' 23:59:59']
}

/** 确认时间范围 */
function confirmCalendar() {
  if (!tempRange.value || tempRange.value.length !== 2) {
    showToast('请选择时间范围')
    return
  }
  if (calendarFrom.value === 'advanced') {
    advancedForm.dateRange = tempRange.value.slice()
  } else {
    dateRange.value = tempRange.value.slice()
  }
  calendarOpen.value = false
}

/** 时间范围弹层关闭后刷新背后数据 */
function onCalendarClosed() {
  if (calendarFrom.value === 'page') {
    handleQuery()
  }
}

/** 选项文案 */
function optionLabel(options, value) {
  const target = value === undefined || value === null ? '' : value
  const item = options.find(option => option.value === target)
  return item ? item.text : ''
}

/** 打开选项选择器 */
function openPicker(field) {
  const config = {
    stepId: { title: '选择步骤', options: stepPickerColumns },
    firstPass: { title: '选择首轮通过', options: passPickerColumns },
    finalPass: { title: '选择最终通过', options: passPickerColumns }
  }[field]
  const current = advancedForm[field]
  pickerField.value = field
  pickerTitle.value = config.title
  pickerColumns.value = config.options
  pickerValue.value = [current === undefined || current === null ? '' : current]
  pickerVisible.value = true
}

/** 选项确认 */
function handlePickerConfirm({ selectedOptions }) {
  const value = selectedOptions[0] ? selectedOptions[0].value : ''
  advancedForm[pickerField.value] = value === '' ? undefined : value
  pickerVisible.value = false
}

/** 打开聚合明细 */
function openAggregateDetail(row) {
  aggregateDetail.value = row
  aggregateDetailOpen.value = true
}

/** 聚合明细关闭后刷新背后数据 */
function onAggregateDetailClosed() {
  loadAggregate()
}

/** 打开日志明细 */
function openLogDetail(row) {
  logDetail.value = row
  logDetailOpen.value = true
}

/** 日志明细关闭后刷新背后数据 */
function onLogDetailClosed() {
  getList(true)
}

/** 手势下拉关闭：拖动距离记录 */
const dragTarget = ref('')
const dragOffset = ref(0)
let dragStartY = 0

/** 弹层样式：拖动时跟随手指下移 */
function popupStyle(target, height) {
  const style = { height }
  if (dragTarget.value === target && dragOffset.value > 0) {
    style.transform = `translate3d(0, ${dragOffset.value}px, 0)`
    style.transition = 'none'
  }
  return style
}

function onDragStart(event, target) {
  dragStartY = event.touches[0].clientY
  dragTarget.value = target
  dragOffset.value = 0
}

function onDragMove(event) {
  if (!dragTarget.value) return
  const delta = event.touches[0].clientY - dragStartY
  dragOffset.value = delta > 0 ? delta : 0
}

function onDragEnd() {
  if (!dragTarget.value) return
  const target = dragTarget.value
  const closedByDrag = dragOffset.value > 80
  dragTarget.value = ''
  dragOffset.value = 0
  if (!closedByDrag) return
  if (target === 'advanced') {
    advancedOpen.value = false
  } else if (target === 'calendar') {
    calendarOpen.value = false
  } else if (target === 'aggregateDetail') {
    aggregateDetailOpen.value = false
  } else if (target === 'logDetail') {
    logDetailOpen.value = false
  }
}

onMounted(() => {
  defaultRange()
  handleQuery()
})
</script>

<style lang="scss" scoped>
.ai-step-quality-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
}

.page-body {
  padding: 12px;
}

/* 头部筛选按钮保持 44px 触控区 */
:deep(.header-inner .header-right) {
  width: auto;
  min-width: 56px;
}

.header-action {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  color: #fff;
}

.page-hint {
  padding: 10px 12px;
  border-radius: 12px;
  background: #EFF6FF;
  font-size: 12px;
  line-height: 1.6;
  color: #2563EB;
}

.range-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 10px;
  padding: 0 12px;
  min-height: 44px;
  border-radius: 12px;
  background: #fff;
  min-width: 0;

  .range-icon {
    flex-shrink: 0;
    font-size: 14px;
    color: #94A3B8;
  }

  .range-text {
    flex: 1;
    min-width: 0;
    font-size: 12px;
    color: #334155;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .range-action {
    flex-shrink: 0;
    display: flex;
    align-items: center;
    justify-content: flex-end;
    min-height: 44px;
    padding: 0 4px;
    font-size: 13px;
    font-weight: 600;
    color: #3B82F6;
  }
}

.filter-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-top: 10px;
  min-width: 0;

  .filter-label {
    flex-shrink: 0;
    padding-top: 7px;
    font-size: 12px;
    color: #64748B;
  }
}

.filter-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  flex: 1;
  min-width: 0;

  .chip {
    position: relative;
    display: inline-flex;
    align-items: center;
    min-height: 34px;
    padding: 0 14px;
    border-radius: 17px;
    background: #fff;
    color: #64748B;
    font-size: 13px;

    /* 视觉保持 34px，触控区补到 44px */
    &::before {
      content: '';
      position: absolute;
      top: -5px;
      right: 0;
      bottom: -5px;
      left: 0;
    }

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

.tool-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 12px;

  .tool-btn {
    flex: 1;
    min-width: 0;
    height: 44px;
    font-size: 13px;
  }
}

.metric-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 12px;

  .metric-card {
    flex: 1 1 calc(50% - 5px);
    min-width: 0;
    padding: 12px 14px;
    border-radius: 16px;
    background: #fff;

    .metric-label {
      font-size: 12px;
      color: #94A3B8;
    }

    .metric-value {
      margin-top: 6px;
      font-size: 20px;
      font-weight: 700;
      color: #0F172A;
      word-break: break-all;
    }
  }
}

.list-tabs {
  margin-top: 12px;
  border-radius: 16px 16px 0 0;
  overflow: hidden;

  :deep(.van-tabs__wrap) {
    height: 44px;
  }

  :deep(.van-tabs__nav) {
    padding-bottom: 0;
  }

  :deep(.van-tab) {
    font-size: 14px;
  }

  /* 列表在选项卡外渲染，隐藏空内容区 */
  :deep(.van-tabs__content) {
    display: none;
  }
}

.data-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding-top: 10px;
  min-width: 0;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.data-card {
  padding: 14px 16px;
  border-radius: 16px;
  background: #fff;
  min-width: 0;

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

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

    .card-arrow {
      flex-shrink: 0;
      font-size: 14px;
      color: #94A3B8;
    }
  }

  .card-sub {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 6px;
    margin-top: 8px;
    font-size: 12px;
    color: #94A3B8;
    word-break: break-all;
  }

  .card-grid {
    display: flex;
    flex-wrap: wrap;
    gap: 8px 12px;
    margin-top: 10px;

    .grid-item {
      flex: 1 1 calc(50% - 6px);
      min-width: 0;
      display: flex;
      align-items: baseline;
      gap: 6px;

      .grid-label {
        flex-shrink: 0;
        font-size: 12px;
        color: #94A3B8;
      }

      .grid-value {
        flex: 1;
        min-width: 0;
        font-size: 12px;
        color: #334155;
        word-break: break-all;
      }
    }
  }
}

.load-more {
  text-align: center;
  padding: 14px 0;
  min-height: 44px;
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
  height: 52px;
  padding: 0 16px;
  background: #fff;
  border-bottom: 1px solid #F1F5F9;
  touch-action: none;

  .panel-title {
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

  .panel-action {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 44px;
    height: 44px;
    margin-right: -12px;
    flex-shrink: 0;
    color: #94A3B8;
  }
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 0;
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
    min-width: 0;
    min-height: 44px;
    font-size: 15px;
  }
}

/* 高级查询表单 */
.form-group {
  :deep(.van-field__label) {
    width: 84px;
    font-size: 13px;
  }

  :deep(.van-field__control) {
    font-size: 13px;
    min-width: 0;
  }
}

.form-tip {
  padding: 12px 16px;
  font-size: 12px;
  line-height: 1.6;
  color: #94A3B8;
}

/* 时间范围选择 */
.calendar-body {
  padding: 0;

  .range-calendar {
    height: 100%;

    :deep(.van-calendar__header) {
      box-shadow: none;
    }
  }
}

/* 详情字段：一行一个，只读浅灰底 */
.detail-row {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin: 0 12px 6px;
  padding: 8px 10px;
  border-radius: 10px;
  background: #F1F5F9;
  min-width: 0;

  .detail-label {
    flex-shrink: 0;
    width: 5.5em;
    font-size: 12px;
    line-height: 20px;
    color: #94A3B8;
  }

  .detail-value {
    flex: 1;
    min-width: 0;
    font-size: 13px;
    line-height: 20px;
    color: #334155;
    word-break: break-all;
  }
}
</style>
