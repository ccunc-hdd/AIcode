<template>
  <div class="lc-gantt-container" :class="customClass" :style="customStyle" v-loading="loading">
    <!-- 顶部工具栏 -->
    <div v-if="showToolbar" class="gantt-toolbar">
      <div class="toolbar-left">
        <el-button-group>
          <el-button size="small" @click="prevMonth">
            <el-icon><ArrowLeft /></el-icon>
          </el-button>
          <el-button size="small" disabled class="period-label">
            {{ periodLabel }}
          </el-button>
          <el-button size="small" @click="nextMonth">
            <el-icon><ArrowRight /></el-icon>
          </el-button>
        </el-button-group>
        <el-button size="small" plain type="primary" @click="goToday">回到今天</el-button>
        <el-input
          v-if="showSearch"
          v-model="searchText"
          placeholder="搜索任务名称..."
          clearable
          prefix-icon="Search"
          size="small"
          style="width: 200px; margin-left: 12px;"
          @input="onSearch"
        />
      </div>
    </div>

    <!-- 甘特图画布 -->
    <div ref="ganttContainer" class="gantt-chart-dom"></div>

    <!-- 内置表单弹窗（查看详情） -->
    <el-dialog
      v-if="formOpenType === 'dialog'"
      v-model="formDialog.open"
      :title="formDialog.title"
      width="800px"
      append-to-body
      destroy-on-close
      class="lc-form-dialog"
    >
      <DynamicRenderer
        v-if="formDialog.open"
        :path="formDialog.path"
        :mode="formDialog.mode"
        :id="formDialog.id"
        @success="formDialog.open = false"
      />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/utils/request'
import DynamicRenderer from './DynamicRenderer.vue'

/**
 * 低代码甘特图自定义组件 LcGantt
 *
 * 以甘特图形式展示任务/项目的时间线，点击任务可查看详情，支持按时间段自动加载数据。
 *
 * Props:
 * @property {String} tableName 物理主表名
 * @property {String} serviceCode 自定义 SQL 数据服务接口编码
 * @property {String} formPath 表单操作关联的页面路径
 * @property {String} formOpenType 表单打开方式：'dialog'(默认)、'router'、'_blank'
 * @property {String} taskNameField 任务名称字段名（默认 'taskName'）
 * @property {String} startDateField 开始日期字段名（默认 'startDate'）
 * @property {String} endDateField 结束日期字段名（默认 'endDate'）
 * @property {String} progressField 进度字段名（默认 'progress'，0-100 百分比）
 * @property {Boolean} showToolbar 是否显示工具栏（默认 true）
 * @property {Boolean} showSearch 是否显示搜索框（默认 true）
 * @property {Object} defaultQueryParams 默认附带的后台查询过滤条件
 *
 * Events:
 * @event task-click 点击甘特图任务时触发，payload: { task, allTasks }
 */
const props = defineProps({
  customClass: { type: String, default: '' },
  customStyle: { type: [String, Object], default: '' },
  tableName: { type: String, default: '' },
  serviceCode: { type: String, default: '' },
  formPath: { type: String, default: '' },
  formOpenType: { type: String, default: 'dialog' },
  taskNameField: { type: String, default: 'taskName' },
  startDateField: { type: String, default: 'startDate' },
  endDateField: { type: String, default: 'endDate' },
  progressField: { type: String, default: 'progress' },
  showToolbar: { type: Boolean, default: true },
  showSearch: { type: Boolean, default: true },
  defaultQueryParams: { type: Object, default: () => ({}) }
})

const emit = defineEmits(['task-click'])

const router = useRouter()
const gantt = window.__HC_GANTT__

// --- 状态 ---
const loading = ref(false)
const ganttContainer = ref(null)
const allTasks = ref([])
let ganttInitialized = false

// --- 日期范围（默认前后各推一个月，覆盖更宽的时间窗） ---
const offsetMonths = ref(-1)
const toMonths = ref(2)

const periodLabel = computed(() => {
  const now = new Date()
  const from = new Date(now.getFullYear(), now.getMonth() + offsetMonths.value, 1)
  const to = new Date(now.getFullYear(), now.getMonth() + toMonths.value, 0)
  const fmt = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
  return `${fmt(from)} ~ ${fmt(to)}`
})

const dateRange = computed(() => {
  const now = new Date()
  const from = new Date(now.getFullYear(), now.getMonth() + offsetMonths.value, 1)
  const to = new Date(now.getFullYear(), now.getMonth() + toMonths.value, 0)
  const fmt = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
  return { start: fmt(from), end: fmt(to) }
})

const searchText = ref('')

// --- 搜索过滤 ---
const onSearch = () => {
  if (!ganttInitialized) return
  const val = searchText.value.toLowerCase()
  gantt.eachTask((task) => {
    if (!val || (task.text || '').toLowerCase().includes(val)) {
      gantt.showTask(task.id)
    } else {
      gantt.hideTask(task.id)
    }
  })
}

// --- 路由 ---
const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id')
  return appId ? `/app/${appId}${path}` : path
}

// --- 打开表单 ---
const openForm = (mode, rowId = null) => {
  let path = props.formPath
  if (!path && props.tableName) {
    path = `/dynamic/${props.tableName}/form`
  }
  if (!path) return
  if (!path.includes('/')) {
    path = `/dynamic/${path}/form`
  }
  const query = rowId ? `?mode=${mode}&id=${rowId}` : `?mode=${mode}`
  const fullPath = path + query
  const rendererPath = path

  if (props.formOpenType === 'dialog') {
    const titles = { add: '新增数据', view: '数据详情' }
    formDialog.title = titles[mode] || '数据详情'
    formDialog.path = rendererPath
    formDialog.mode = mode
    formDialog.id = rowId
    formDialog.open = true
  } else if (props.formOpenType === 'router') {
    router.push(getRoutePath(fullPath))
  } else if (props.formOpenType === '_blank') {
    const resolved = router.resolve(getRoutePath(fullPath))
    window.open(resolved.href, '_blank')
  }
}

// --- 表单弹窗 ---
const formDialog = reactive({
  open: false,
  title: '数据详情',
  path: '',
  mode: 'view',
  id: null
})

// --- 行数据映射为甘特图任务 ---
const mapToGanttTask = (row) => {
  const start = row[props.startDateField] || row.start_date || row.startDate
  const end = row[props.endDateField] || row.end_date || row.endDate
  const progressRaw = row[props.progressField] ?? row.progress ?? 0
  const progress = (Number(progressRaw) || 0) / (progressRaw > 1 ? 100 : 1)

  return {
    id: row.id,
    text: row[props.taskNameField] || row.task_name || row.taskName || `任务 ${row.id}`,
    start_date: formatDate(start),
    end_date: formatDate(end) || formatDate(start),
    progress: Math.min(1, Math.max(0, progress)),
    _raw: row
  }
}

const formatDate = (val) => {
  if (!val) return null
  const d = new Date(val)
  if (isNaN(d.getTime())) {
    const s = String(val).substring(0, 10)
    const fallback = new Date(s)
    return isNaN(fallback.getTime()) ? s : s
  }
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

// --- 加载数据 ---
const loadData = async () => {
  loading.value = true
  const { start, end } = dateRange.value

  try {
    let rows = []

    if (props.serviceCode) {
      const res = await request({
        url: `/api/lc/data-service/${props.serviceCode}`,
        method: 'post',
        data: {
          page: 1,
          perPage: 1000,
          ...props.defaultQueryParams,
          dateStart: start,
          dateEnd: end
        }
      })
      if (res.code === 200) {
        rows = Array.isArray(res.data) ? res.data : (res.rows || (res.data?.records || res.data?.list) || [])
      }
    } else if (props.tableName) {
      const res = await request({
        url: `/lowCode/data/${props.tableName}/list`,
        method: 'get',
        params: {
          pageNum: 1,
          pageSize: 1000,
          ...props.defaultQueryParams,
          dateStart: start,
          dateEnd: end
        }
      })
      if (res.code === 200) {
        rows = Array.isArray(res.data) ? res.data : (res.rows || (res.data?.records || res.data?.list) || [])
      }
    }

    allTasks.value = rows
    renderGantt(rows)
  } catch (e) {
    console.error('加载甘特图数据失败:', e)
  } finally {
    loading.value = false
  }
}

// --- 渲染甘特图 ---
const renderGantt = (rows) => {
  if (!ganttContainer.value || !gantt) return

  const tasks = rows.map(mapToGanttTask)

  if (!ganttInitialized) {
    gantt.init(ganttContainer.value)
    ganttInitialized = true

    // 行高与自适应
    gantt.config.row_height = 36
    gantt.config.bar_height = 20
    gantt.config.autofit = true
    gantt.config.autosize = true

    // 列配置：任务名 + 开始日期 + 结束日期 + 进度
    gantt.config.columns = [
      { name: 'text', label: '任务名称', tree: false, width: 200 },
      { name: 'start_date', label: '开始日期', width: 110, align: 'center' },
      { name: 'end_date', label: '结束日期', width: 110, align: 'center' },
      { name: 'progress', label: '进度', width: 80, align: 'center', template: (task) => Math.round((task.progress || 0) * 100) + '%' }
    ]

    // 任务点击 → emit + 查看详情
    gantt.attachEvent('onTaskClick', (id) => {
      const task = gantt.getTask(id)
      if (task && task._raw) {
        emit('task-click', { task: task._raw, allTasks: allTasks.value })
        openForm('view', task._raw.id)
      }
      return true
    })

    // 自适应高度
    gantt.attachEvent('onGanttReady', () => {
      autoHeight()
    })
  }

  gantt.clearAll()
  gantt.parse({ data: tasks })

  nextTick(() => {
    autoHeight()
    if (searchText.value) onSearch()
  })
}

const autoHeight = () => {
  if (!ganttContainer.value) return
  const taskCount = allTasks.value.length || 1
  const minHeight = 300
  const h = Math.max(minHeight, taskCount * gantt.config.row_height + 80)
  ganttContainer.value.style.height = h + 'px'
  gantt.setSizes()
}

// --- 月份切换 ---
const prevMonth = () => {
  offsetMonths.value--
  toMonths.value--
}

const nextMonth = () => {
  offsetMonths.value++
  toMonths.value++
}

const goToday = () => {
  const now = new Date()
  const m = now.getMonth()
  offsetMonths.value = -1
  toMonths.value = 2
}

// --- 监听日期范围变化 ---
watch([offsetMonths, toMonths], () => {
  loadData()
})

// --- 监听窗口大小 ---
let resizeTimer = null
const onResize = () => {
  clearTimeout(resizeTimer)
  resizeTimer = setTimeout(() => {
    if (ganttInitialized) {
      gantt.setSizes()
    }
  }, 200)
}

onMounted(() => {
  window.addEventListener('resize', onResize)
  loadData()
})

onUnmounted(() => {
  window.removeEventListener('resize', onResize)
  if (ganttInitialized && gantt) {
    gantt.clearAll()
  }
})
</script>

<style scoped>
.lc-gantt-container {
  width: 100%;
  background: var(--el-bg-color);
  border-radius: 8px;
  padding: 16px;
  box-sizing: border-box;
}

.gantt-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
  flex-wrap: wrap;
  gap: 8px;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.period-label {
  font-weight: 600;
  font-size: 14px;
  min-width: 200px;
  text-align: center;
  cursor: default !important;
}

.gantt-chart-dom {
  width: 100%;
  border: 1px solid var(--el-border-color-light);
  border-radius: 6px;
  overflow: hidden;
}

:deep(.lc-form-dialog) {
  display: flex;
  flex-direction: column;
  max-height: 80vh;
}

:deep(.lc-form-dialog .el-dialog__body) {
  flex: 1;
  overflow-y: auto;
}
</style>
