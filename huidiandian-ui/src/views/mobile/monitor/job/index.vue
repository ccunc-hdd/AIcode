<template>
  <div class="job-page">
    <mobile-page-header title="定时任务">
      <template #right>
        <div class="header-actions">
          <span v-hasPermi="['monitor:job:add']" class="header-action" @click="handleAdd">
            <van-icon name="plus" size="18" />
          </span>
          <span v-hasPermi="['monitor:job:export']" class="header-action" @click="handleExport">
            <van-icon name="down" size="18" />
          </span>
        </div>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <van-search v-model="queryParams.jobName" placeholder="搜索任务名称" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <!-- 任务组名筛选 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: queryParams.jobGroup === undefined }"
          @click="setJobGroup(undefined)">全部组名</span>
        <span v-for="dict in sys_job_group" :key="dict.value" class="chip"
          :class="{ active: queryParams.jobGroup === dict.value }" @click="setJobGroup(dict.value)">{{ dict.label }}</span>
      </div>

      <!-- 任务状态筛选 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: queryParams.status === undefined }"
          @click="setStatus(undefined)">全部状态</span>
        <span v-for="dict in sys_job_status" :key="dict.value" class="chip"
          :class="{ active: queryParams.status === dict.value }" @click="setStatus(dict.value)">{{ dict.label }}</span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="job-list">
          <div v-for="job in jobList" :key="job.jobId" class="job-card">
            <div class="job-head">
              <span class="job-name">{{ job.jobName }}</span>
              <van-switch v-model="job.status" class="job-switch" size="22" active-value="0" inactive-value="1"
                @change="handleStatusChange(job)" />
            </div>
            <div class="job-meta">
              <van-tag plain type="primary">{{ jobGroupFormat(job) }}</van-tag>
              <span class="meta-item"><van-icon name="clock-o" /> {{ job.cronExpression }}</span>
            </div>
            <div class="job-target">
              <span class="target-label">调用目标</span>
              <span class="target-value">{{ job.invokeTarget }}</span>
            </div>
            <div class="job-actions">
              <van-button v-hasPermi="['monitor:job:edit']" class="job-btn" size="small" round plain type="primary"
                @click="handleUpdate(job)">修改</van-button>
              <van-button v-hasPermi="['monitor:job:changeStatus']" class="job-btn" size="small" round plain
                type="primary" @click="handleRun(job)">执行一次</van-button>
              <van-button v-hasPermi="['monitor:job:remove']" class="job-btn danger" size="small" round plain
                type="danger" @click="handleDelete(job)">删除</van-button>
              <van-popover v-if="getMoreActions(job).length" :show="moreJobId === job.jobId"
                :actions="getMoreActions(job)" placement="top-end"
                @update:show="(v) => (moreJobId = v ? job.jobId : null)"
                @select="(action) => handleMoreSelect(action, job)">
                <template #reference>
                  <van-button class="job-btn" size="small" round plain type="primary">
                    更多操作<van-icon name="arrow-down" size="12" />
                  </van-button>
                </template>
              </van-popover>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && jobList.length === 0" description="暂无定时任务" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && jobList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 添加 / 修改定时任务 -->
    <van-popup v-model:show="open" position="bottom" round :style="popupStyle('form', '90%')" @closed="onFormClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'form')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">{{ title }}</h3>
          <span class="panel-action" @click="open = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-form ref="jobFormRef" class="job-form" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="form.jobName" label="任务名称" placeholder="请输入任务名称" required
                :rules="[{ required: true, message: '任务名称不能为空' }]" />
              <van-field :model-value="jobGroupLabel(form.jobGroup)" label="任务分组" placeholder="请选择任务分组" readonly
                is-link required :rules="[{ required: true, message: '任务分组不能为空' }]"
                @click="jobGroupPickerVisible = true" />
              <van-field v-model="form.invokeTarget" label="调用方法" placeholder="请输入调用目标字符串" required
                :rules="[{ required: true, message: '调用目标字符串不能为空' }]" />
              <div class="field-hint">
                <p>Bean调用格式：ryTask.ryParams('ry')</p>
                <p>Class类调用格式：com.huidiandian.quartz.task.RyTask.ryParams('ry')</p>
                <p>参数说明：支持字符串，布尔类型，长整型，浮点型，整型</p>
              </div>
              <van-field v-model="form.cronExpression" label="cron表达式" placeholder="请输入cron执行表达式" required
                :rules="[{ required: true, message: 'cron执行表达式不能为空' }]">
                <template #button>
                  <van-button class="cron-btn" size="small" round type="primary" @click="handleShowCron">生成表达式</van-button>
                </template>
              </van-field>
              <van-field v-if="form.jobId !== undefined" label="状态">
                <template #input>
                  <van-radio-group v-model="form.status" direction="horizontal" class="radio-group">
                    <van-radio v-for="dict in sys_job_status" :key="dict.value" :name="dict.value">{{ dict.label
                      }}</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field label="执行策略">
                <template #input>
                  <van-radio-group v-model="form.misfirePolicy" direction="horizontal" class="radio-group">
                    <van-radio name="1">立即执行</van-radio>
                    <van-radio name="2">执行一次</van-radio>
                    <van-radio name="3">放弃执行</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field label="是否并发">
                <template #input>
                  <van-radio-group v-model="form.concurrent" direction="horizontal" class="radio-group">
                    <van-radio name="0">允许</van-radio>
                    <van-radio name="1">禁止</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="open = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 任务分组选择 -->
    <van-popup v-model:show="jobGroupPickerVisible" position="bottom" round>
      <van-picker :columns="jobGroupColumns" :model-value="jobGroupPickerValue" @confirm="handleJobGroupConfirm"
        @cancel="jobGroupPickerVisible = false" />
    </van-popup>

    <!-- Cron表达式生成器 -->
    <van-popup v-model:show="cronVisible" position="bottom" round :style="popupStyle('cron', '85%')">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'cron')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">Cron表达式生成器</h3>
          <span class="panel-action" @click="cronVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <div class="cron-presets">
            <span v-for="item in cronPresets" :key="item.value" class="chip"
              @click="applyCronPreset(item)">{{ item.label }}</span>
          </div>

          <van-cell-group :border="false">
            <van-field v-for="seg in cronSegments" :key="seg.key" :model-value="cronValue[seg.key]" :label="seg.label"
              readonly is-link @click="openSegmentPicker(seg)" />
          </van-cell-group>

          <div class="cron-preview">
            <span class="preview-label">表达式</span>
            <span class="preview-value">{{ cronPreview }}</span>
          </div>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="cronVisible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="confirmCron">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 表达式分段选择 -->
    <van-popup v-model:show="segmentPickerVisible" position="bottom" round>
      <van-picker :columns="segmentColumns" :model-value="segmentPickerValue" @confirm="handleSegmentConfirm"
        @cancel="segmentPickerVisible = false" />
    </van-popup>

    <!-- 任务详细 -->
    <van-popup v-model:show="openView" position="bottom" round :style="popupStyle('view', '82%')" @closed="onDetailClosed">
      <div class="detail-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'view')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">任务详细</h3>
          <span class="panel-action" @click="openView = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="detail-body">
          <div class="field-row">
            <span class="field-label">任务编号</span>
            <span class="field-value">{{ detailData.jobId }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">任务名称</span>
            <span class="field-value">{{ detailData.jobName }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">任务分组</span>
            <span class="field-value">{{ jobGroupFormat(detailData) }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">创建时间</span>
            <span class="field-value">{{ detailData.createTime }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">cron表达式</span>
            <span class="field-value">{{ detailData.cronExpression }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">下次执行</span>
            <span class="field-value">{{ parseTime(detailData.nextValidTime) }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">调用目标</span>
            <span class="field-value">{{ detailData.invokeTarget }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">任务状态</span>
            <span class="field-value">{{ statusLabel(detailData.status) }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">是否并发</span>
            <span class="field-value">{{ concurrentLabel(detailData.concurrent) }}</span>
          </div>
          <div class="field-row">
            <span class="field-label">执行策略</span>
            <span class="field-value">{{ misfireLabel(detailData.misfirePolicy) }}</span>
          </div>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="openView = false">关 闭</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobileJob">
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { listJob, getJob, delJob, addJob, updateJob, runJob, changeJobStatus } from '@/api/monitor/job'
import { getAppPath } from '@/utils/huidiandian'
import { checkPermi } from '@/utils/permission'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const router = useRouter()
const { proxy } = getCurrentInstance()
const { sys_job_group, sys_job_status } = proxy.useDict('sys_job_group', 'sys_job_status')

const jobList = ref([])
const total = ref(0)
const loading = ref(true)
const refreshing = ref(false)
const jobFormRef = ref(null)

const open = ref(false)
const saving = ref(false)
const title = ref('')
const submitted = ref(false)

const openView = ref(false)
const detailData = ref({})

const jobGroupPickerVisible = ref(false)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  jobName: undefined,
  jobGroup: undefined,
  status: undefined
})

const form = ref({})

const hasMore = computed(() => jobList.value.length < total.value)

const jobGroupColumns = computed(() => sys_job_group.value.map(dict => ({ text: dict.label, value: dict.value })))

const jobGroupPickerValue = computed(() => [form.value.jobGroup === undefined ? '' : form.value.jobGroup])

/** 查询定时任务列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  listJob(queryParams).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    jobList.value = queryParams.pageNum === 1 ? rows : [...jobList.value, ...rows]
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

/** 任务组名筛选 */
function setJobGroup(jobGroup) {
  queryParams.jobGroup = jobGroup
  getList(true)
}

/** 任务状态筛选 */
function setStatus(status) {
  queryParams.status = status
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

/** 任务组名字典翻译 */
function jobGroupFormat(row) {
  return proxy.selectDictLabel(sys_job_group.value, row.jobGroup)
}

/** 任务组名文案（表单回显） */
function jobGroupLabel(value) {
  return proxy.selectDictLabel(sys_job_group.value, value)
}

/** 任务状态文案 */
function statusLabel(value) {
  return proxy.selectDictLabel(sys_job_status.value, value)
}

/** 是否并发文案 */
function concurrentLabel(value) {
  if (value === '0') return '允许'
  if (value === '1') return '禁止'
  return ''
}

/** 执行策略文案 */
function misfireLabel(value) {
  if (value === '0' || value === 0) return '默认策略'
  if (value === '1') return '立即执行'
  if (value === '2') return '执行一次'
  if (value === '3') return '放弃执行'
  return ''
}

/** 表单重置 */
function reset() {
  form.value = {
    jobId: undefined,
    jobName: undefined,
    jobGroup: undefined,
    invokeTarget: undefined,
    cronExpression: undefined,
    misfirePolicy: '1',
    concurrent: '1',
    status: '0'
  }
  jobFormRef.value && jobFormRef.value.resetValidation()
}

/** 任务状态修改 */
function handleStatusChange(row) {
  const text = row.status === '0' ? '启用' : '停用'
  showConfirmDialog({
    title: '状态确认',
    message: '确认要"' + text + '""' + row.jobName + '"任务吗?'
  }).then(() => {
    return changeJobStatus(row.jobId, row.status)
  }).then(() => {
    showSuccessToast(text + '成功')
  }).catch(() => {
    row.status = row.status === '0' ? '1' : '0'
  })
}

/** 立即执行一次 */
function handleRun(row) {
  showConfirmDialog({
    title: '执行确认',
    message: '确认要立即执行一次"' + row.jobName + '"任务吗?'
  }).then(() => {
    return runJob(row.jobId, row.jobGroup)
  }).then(() => {
    showSuccessToast('执行成功')
  }).catch(() => {})
}

/** 任务详细信息 */
function handleView(row) {
  getJob(row.jobId).then(res => {
    detailData.value = res.data || {}
    openView.value = true
  }).catch(() => {
    showToast('任务数据加载失败')
  })
}

/** 详情弹层关闭后刷新列表 */
function onDetailClosed() {
  getList()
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
  if (target === 'form') {
    open.value = false
  } else if (target === 'cron') {
    cronVisible.value = false
  } else if (target === 'view') {
    openView.value = false
  }
}

/**
 * 当前展开「更多操作」下拉的任务 id（同时只展开一个）
 * 按钮区规范：一行内最多三个直接展示的按钮，其余收进「更多操作」下拉。
 */
const moreJobId = ref(null)

/** 「更多操作」下拉项：按权限码动态生成，权限码与 PC 版逐字一致 */
function getMoreActions(job) {
  const actions = []
  if (checkPermi(['monitor:job:query'])) {
    actions.push({ text: '详细', key: 'view' })
    actions.push({ text: '调度日志', key: 'jobLog' })
  }
  return actions
}

/** 「更多操作」选中处理 */
function handleMoreSelect(action, job) {
  moreJobId.value = null
  const handlers = {
    view: handleView,
    jobLog: handleJobLog
  }
  const handler = handlers[action.key]
  if (typeof handler === 'function') {
    handler(job)
  }
}

/** 任务日志列表查询 */
function handleJobLog(row) {
  const jobId = row.jobId || 0
  router.push(getAppPath('/monitor/job-log/index/' + jobId))
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  title.value = '添加任务'
  open.value = true
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  getJob(row.jobId).then(res => {
    form.value = res.data || {}
    title.value = '修改任务'
    open.value = true
  }).catch(() => {
    showToast('任务数据加载失败')
  })
}

/** 表单弹层关闭后刷新列表 */
function onFormClosed() {
  if (submitted.value) {
    submitted.value = false
    getList(true)
  } else {
    getList()
  }
}

/** 提交按钮 */
function submitForm() {
  jobFormRef.value.validate().then(() => {
    saving.value = true
    const isUpdate = form.value.jobId != undefined
    const request = isUpdate ? updateJob(form.value) : addJob(form.value)
    request.then(() => {
      showSuccessToast(isUpdate ? '修改成功' : '新增成功')
      submitted.value = true
      saving.value = false
      open.value = false
    }).catch(() => {
      saving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const jobIds = row.jobId
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除定时任务编号为"' + jobIds + '"的数据项?'
  }).then(() => {
    return delJob(jobIds)
  }).then(() => {
    showSuccessToast('删除成功')
    getList()
  }).catch(() => {})
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download('monitor/job/export', {
    ...queryParams
  }, `job_${new Date().getTime()}.xlsx`)
}

/** 任务分组确认 */
function handleJobGroupConfirm({ selectedOptions }) {
  if (selectedOptions[0]) {
    form.value.jobGroup = selectedOptions[0].value
  }
  jobGroupPickerVisible.value = false
}

/** cron 表达式分段定义 */
const cronSegments = [
  { key: 'second', label: '秒', wildcard: '*', min: 0, max: 59, steps: [5, 10, 15, 20, 30] },
  { key: 'min', label: '分钟', wildcard: '*', min: 0, max: 59, steps: [2, 5, 10, 15, 30] },
  { key: 'hour', label: '小时', wildcard: '*', min: 0, max: 23, steps: [2, 3, 4, 6, 8, 12] },
  { key: 'day', label: '日', wildcard: '*', min: 1, max: 31, steps: [2, 3, 5, 10, 15] },
  { key: 'month', label: '月', wildcard: '*', min: 1, max: 12, steps: [2, 3, 4, 6] },
  { key: 'week', label: '周', wildcard: '?', min: 1, max: 7, steps: [2, 3] },
  { key: 'year', label: '年', wildcard: '', min: new Date().getFullYear(), max: new Date().getFullYear() + 9, steps: [] }
]

const cronDefault = {
  second: '*',
  min: '*',
  hour: '*',
  day: '*',
  month: '*',
  week: '?',
  year: ''
}

const cronPresets = [
  { label: '每分钟', value: '* * * * * ?' },
  { label: '每小时', value: '0 0 * * * ?' },
  { label: '每天凌晨2点', value: '0 0 2 * * ?' },
  { label: '每周一8点', value: '0 0 8 ? * 1' },
  { label: '每月1号0点', value: '0 0 0 1 * ?' }
]

const cronVisible = ref(false)
const cronValue = reactive({ ...cronDefault })

const segmentPickerVisible = ref(false)
const segmentColumns = ref([])
const segmentPickerValue = ref([])
const activeSegment = ref(null)

const cronPreview = computed(() => {
  return cronSegments
    .map(seg => cronValue[seg.key])
    .filter(value => value !== '' && value !== undefined && value !== null)
    .join(' ')
})

/** 分段选择列：通配符 + 具体值 + 步长 */
function buildSegmentColumns(seg) {
  const columns = [{ text: seg.wildcard === '' ? '不指定' : '每 ' + seg.wildcard, value: seg.wildcard }]
  for (let value = seg.min; value <= seg.max; value++) {
    columns.push({ text: seg.key === 'week' ? '周' + value : String(value), value: String(value) })
  }
  seg.steps.forEach(step => {
    columns.push({ text: `${seg.min}/${step}（每隔${step}）`, value: `${seg.min}/${step}` })
  })
  return columns
}

/** cron表达式按钮操作 */
function handleShowCron() {
  const parts = (form.value.cronExpression || '').trim().split(/\s+/).filter(Boolean)
  cronSegments.forEach((seg, index) => {
    cronValue[seg.key] = parts[index] !== undefined ? parts[index] : cronDefault[seg.key]
  })
  cronVisible.value = true
}

/** 打开分段选择 */
function openSegmentPicker(seg) {
  activeSegment.value = seg
  segmentColumns.value = buildSegmentColumns(seg)
  segmentPickerValue.value = [cronValue[seg.key]]
  segmentPickerVisible.value = true
}

/** 分段确认 */
function handleSegmentConfirm({ selectedOptions }) {
  if (activeSegment.value && selectedOptions[0]) {
    cronValue[activeSegment.value.key] = selectedOptions[0].value
  }
  segmentPickerVisible.value = false
}

/** 常用表达式 */
function applyCronPreset(item) {
  const parts = item.value.split(' ')
  cronSegments.forEach((seg, index) => {
    if (parts[index] !== undefined) {
      cronValue[seg.key] = parts[index]
    }
  })
}

/** 确定后回传值 */
function confirmCron() {
  form.value.cronExpression = cronPreview.value
  cronVisible.value = false
}

onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.job-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.page-body {
  padding: 12px;
}

/* 头部两个操作按钮需要 44px 触控宽度 */
:deep(.header-inner .header-right) {
  width: auto;
  min-width: 56px;
}

.header-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;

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
  flex-wrap: wrap;
  gap: 10px;
  padding: 0 0 12px;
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

.job-list {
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

.job-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .job-head {
    display: flex;
    align-items: center;
    gap: 8px;

    .job-name {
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

  /* 开关本体较小，用伪元素把触控区补到 44px */
  .job-switch {
    position: relative;
    flex-shrink: 0;

    &::before {
      content: '';
      position: absolute;
      top: -11px;
      right: -12px;
      bottom: -11px;
      left: -12px;
    }
  }

  .job-meta {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-top: 8px;
    font-size: 12px;
    color: #64748B;
    min-width: 0;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      flex: 1;
      min-width: 0;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .job-target {
    display: flex;
    gap: 8px;
    margin-top: 6px;
    font-size: 12px;
    min-width: 0;

    .target-label {
      flex-shrink: 0;
      color: #94A3B8;
    }

    .target-value {
      flex: 1;
      min-width: 0;
      color: #334155;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .job-actions {
    display: flex;
    align-items: center;
    /* 按钮区固定一行；超过三个按钮时收进「更多操作」下拉 */
    flex-wrap: nowrap;
    gap: 6px;
    margin-top: 12px;
    padding-top: 10px;
    border-top: 1px solid #F1F5F9;

    .job-btn {
      /* 允许收缩，保证 320px 窄屏一行放下且不产生横向滚动 */
      flex: 0 1 auto;
      min-width: 0;
      min-height: 36px;
      margin: 0;
      padding: 0 8px;
      font-size: 12px;
      white-space: nowrap;

      &.danger {
        color: #EF4444;
        border-color: #FECACA;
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
.panel-header {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  padding: 8px 16px;
  background: #fff;
  border-bottom: 1px solid #F1F5F9;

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
    justify-content: flex-end;
    width: 44px;
    height: 44px;
    flex-shrink: 0;
    color: #64748B;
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
    min-width: 0;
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

  .panel-body {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 12px 0;

    .job-form {
      :deep(.van-field__label) {
        width: 76px;
      }

      :deep(.van-field__body) {
        min-width: 0;
      }
    }

    .radio-group {
      display: flex;
      flex-wrap: wrap;
      gap: 4px 16px;
    }

    .field-hint {
      padding: 8px 16px 4px;
      font-size: 12px;
      line-height: 1.7;
      color: #94A3B8;

      p {
        margin: 0;
        word-break: break-all;
      }
    }

    .cron-btn {
      height: 44px;
      padding: 0 12px;
      font-size: 12px;
    }
  }
}

/* radio 触控区 */
:deep(.van-radio) {
  min-height: 44px;
}

/* Cron 生成器 */
.cron-presets {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  padding: 0 0 12px;

  .chip {
    position: relative;
    display: inline-flex;
    align-items: center;
    min-height: 34px;
    padding: 0 14px;
    border-radius: 17px;
    background: #fff;
    color: #3B82F6;
    font-size: 12px;

    /* 视觉保持 34px，触控区补到 44px */
    &::before {
      content: '';
      position: absolute;
      top: -5px;
      right: 0;
      bottom: -5px;
      left: 0;
    }
  }
}

.cron-preview {
  display: flex;
  gap: 8px;
  margin: 12px 16px;
  padding: 12px;
  border-radius: 12px;
  background: #EFF6FF;
  font-size: 12px;
  min-width: 0;

  .preview-label {
    flex-shrink: 0;
    color: #94A3B8;
  }

  .preview-value {
    flex: 1;
    min-width: 0;
    color: #1D4ED8;
    font-weight: 600;
    word-break: break-all;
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
    padding: 12px 16px;

    .field-row {
      display: flex;
      gap: 10px;
      padding: 10px 12px;
      margin-bottom: 8px;
      border-radius: 12px;
      background: #F1F5F9;
      font-size: 12px;
      min-width: 0;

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
  }
}
</style>
