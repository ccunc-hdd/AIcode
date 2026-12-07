<template>
  <div class="lc-calendar-container" :class="customClass" :style="customStyle" v-loading="loading">
    <!-- 顶部当前月份与导航 -->
    <div class="calendar-header">
      <el-button-group>
        <el-button size="small" @click="prevMonth">
          <el-icon><ArrowLeft /></el-icon>
        </el-button>
        <el-button size="small" disabled class="month-label">
          {{ currentYear }}年 {{ currentMonth }}月
        </el-button>
        <el-button size="small" @click="nextMonth">
          <el-icon><ArrowRight /></el-icon>
        </el-button>
      </el-button-group>
      <el-button size="small" plain type="primary" @click="today">回到今天</el-button>
    </div>

    <!-- 日历主体 -->
    <el-calendar ref="calendarRef" v-model="calendarDate">
      <template #date-cell="{ data }">
        <div
          class="calendar-day-cell"
          :class="{ 'has-data': getDayRecords(data.day).length > 0 }"
          @click="handleDayClick(data)"
        >
          <span class="day-number">{{ data.day.split('-').pop()?.replace(/^0/, '') }}</span>
          <span v-if="getDayRecords(data.day).length > 0" class="day-badge">
            {{ getDayRecords(data.day).length }}
          </span>
        </div>
      </template>
    </el-calendar>

    <!-- 日期详情弹窗（查看模式） -->
    <el-dialog
      v-model="dayDialogVisible"
      :title="`${dialogDate} 数据列表`"
      width="650px"
      append-to-body
      destroy-on-close
    >
      <div v-if="currentDayRecords.length === 0" class="empty-day">
        <el-empty description="该日期暂无数据">
          <el-button type="primary" @click="handleAddWithDate(dialogDate)">新增一条</el-button>
        </el-empty>
      </div>
      <div v-else class="day-record-list">
        <div
          v-for="(record, idx) in currentDayRecords"
          :key="record.id"
          class="day-record-item"
          @click="handleViewRecord(record)"
        >
          <span class="record-index">{{ idx + 1 }}</span>
          <div class="record-info">
            <template v-for="col in listColumns.slice(0, 3)" :key="col.columnName">
              <span class="record-field">
                <span class="field-label">{{ col.columnComment || col.columnName }}：</span>
                <span class="field-value">{{ getFieldValue(record, col) }}</span>
              </span>
            </template>
          </div>
          <el-icon class="record-arrow"><ArrowRight /></el-icon>
        </div>
        <el-button type="primary" plain style="width:100%;margin-top:12px;" @click="handleAddWithDate(dialogDate)">
          新增一条
        </el-button>
      </div>
    </el-dialog>

    <!-- 内置表单弹窗（新增/查看） -->
    <el-dialog
      v-if="formOpenType === 'dialog'"
      v-model="formDialog.open"
      :title="formDialog.title"
      width="800px"
      append-to-body
      destroy-on-close
      class="lc-form-dialog"
      @close="loadMonthData"
    >
      <DynamicRenderer
        v-if="formDialog.open"
        :path="formDialog.path"
        :mode="formDialog.mode"
        :id="formDialog.id"
        @success="handleFormSuccess"
      />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/utils/request'
import useMetadataStore from '@/store/modules/metadata'
import DynamicRenderer from './DynamicRenderer.vue'

/**
 * 低代码日历自定义组件 LcCalendar
 *
 * 切换月份自动加载当月每一天的数据，点击日期无数据弹出新增页，有数据弹出查看页，一天支持多条数据。
 *
 * Props:
 * @property {String} tableName 物理主表名
 * @property {String} serviceCode 自定义 SQL 数据服务接口编码
 * @property {String} formPath 表单操作关联的页面路径（如 /dynamic/lc_calendar_event/form）
 * @property {String} formOpenType 表单打开方式：'dialog'(默认弹窗)、'router'、'_blank'
 * @property {String} dateFieldName 日期字段名（默认 'recordDate'）
 * @property {Object} defaultQueryParams 默认附带的后台查询过滤条件
 *
 * Events:
 * @event date-click 点击日期时触发，payload: { date(String), records(Array), monthDataMap(Object) }
 */
const props = defineProps({
  customClass: { type: String, default: '' },
  customStyle: { type: [String, Object], default: '' },
  tableName: { type: String, default: '' },
  serviceCode: { type: String, default: '' },
  formPath: { type: String, default: '' },
  formOpenType: { type: String, default: 'dialog' },
  dateFieldName: { type: String, default: 'recordDate' },
  defaultQueryParams: { type: Object, default: () => ({}) }
})

const emit = defineEmits(['date-click'])

const router = useRouter()
const metadataStore = useMetadataStore()

// --- 日历状态 ---
const loading = ref(false)
const calendarDate = ref(new Date())
const calendarRef = ref(null)
const currentYear = ref(new Date().getFullYear())
const currentMonth = ref(new Date().getMonth() + 1)
const monthDataMap = ref({})

// --- 日期详情弹窗 ---
const dayDialogVisible = ref(false)
const dialogDate = ref('')
const currentDayRecords = ref([])

// --- 表列元数据 ---
const columns = ref([])
const listColumns = ref([])

// --- 表单弹窗 ---
const formDialog = reactive({
  open: false,
  title: '表单详情',
  path: '',
  mode: 'add',
  id: null
})

// --- 计算属性：月份范围 ---
const monthRange = computed(() => {
  const year = currentYear.value
  const month = currentMonth.value
  const firstDay = `${year}-${String(month).padStart(2, '0')}-01`
  const lastDay = new Date(year, month, 0)
  const lastDayStr = `${year}-${String(month).padStart(2, '0')}-${String(lastDay.getDate()).padStart(2, '0')}`
  return { firstDay, lastDay: lastDayStr }
})

// --- 获取指定日期的记录列表 ---
const getDayRecords = (day) => {
  return monthDataMap.value[day] || []
}

// --- 获取字段展示值 ---
const getFieldValue = (record, col) => {
  const val = record[col.columnName]
  if (val === undefined || val === null) return '-'
  return val
}

// --- 自动补全路由前缀 ---
const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id')
  return appId ? `/app/${appId}${path}` : path
}

// --- 解析表单路径 ---
const resolveFormPath = (mode, extraParams = {}) => {
  let path = props.formPath
  if (!path && props.tableName) {
    path = `/dynamic/${props.tableName}/form`
  }
  if (!path) return ''
  if (!path.includes('/')) {
    path = `/dynamic/${path}/form`
  }

  const queryParts = []
  if (mode === 'add') {
    queryParts.push(`mode=add`)
  } else {
    queryParts.push(`mode=${mode}`)
  }
  Object.entries(extraParams).forEach(([k, v]) => {
    if (v !== undefined && v !== null) {
      queryParts.push(`${encodeURIComponent(k)}=${encodeURIComponent(v)}`)
    }
  })
  return path + '?' + queryParts.join('&')
}

// --- 打开表单 ---
const openForm = (mode, extraParams = {}, rowId = null) => {
  const path = resolveFormPath(mode, extraParams)
  if (!path) return

  const rendererPath = path.split('?')[0]
  if (props.formOpenType === 'dialog') {
    const titles = { add: '新增数据', edit: '修改数据', view: '数据详情' }
    formDialog.title = titles[mode] || '数据详情'
    formDialog.path = rendererPath
    formDialog.mode = mode
    formDialog.id = rowId
    formDialog.open = true
  } else if (props.formOpenType === 'router') {
    router.push(getRoutePath(path))
  } else if (props.formOpenType === '_blank') {
    const resolved = router.resolve(getRoutePath(path))
    window.open(resolved.href, '_blank')
  }
}

// --- 表单提交成功 ---
const handleFormSuccess = () => {
  formDialog.open = false
}

// --- 加载月度数据 ---
const loadMonthData = async () => {
  loading.value = true
  monthDataMap.value = {}

  const { firstDay, lastDay } = monthRange.value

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
          [props.dateFieldName + '_start']: firstDay,
          [props.dateFieldName + '_end']: lastDay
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
          [props.dateFieldName + '_start']: firstDay,
          [props.dateFieldName + '_end']: lastDay
        }
      })
      if (res.code === 200) {
        rows = Array.isArray(res.data) ? res.data : (res.rows || (res.data?.records || res.data?.list) || [])
      }
    }

    // 按日期分组
    const map = {}
    rows.forEach(row => {
      const dateVal = row[props.dateFieldName] || row.date || row.createTime || ''
      const day = String(dateVal).substring(0, 10)
      if (!map[day]) map[day] = []
      map[day].push(row)
    })
    monthDataMap.value = map

    // 兜底：从返回数据推导列配置
    if (listColumns.value.length === 0 && rows.length > 0) {
      const firstRow = rows[0]
      listColumns.value = Object.keys(firstRow)
        .filter(k => !['id', 'createTime', 'updateTime', 'delFlag'].includes(k))
        .map(k => ({ columnName: k, columnComment: k }))
    }
  } catch (e) {
    console.error('加载日历数据失败:', e)
  } finally {
    loading.value = false
  }
}

// --- 加载表列元数据 ---
const loadMetadata = async () => {
  if (!props.tableName) return
  try {
    const columnsData = await metadataStore.getBusinessColumns(props.tableName)
    if (columnsData) {
      columns.value = columnsData.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
      listColumns.value = columns.value.filter(col => col.isList === 1)
    }
  } catch (e) {
    console.error('获取列元数据失败:', e)
  }
}

// --- 月份切换 ---
const prevMonth = () => {
  if (currentMonth.value === 1) {
    currentYear.value--
    currentMonth.value = 12
  } else {
    currentMonth.value--
  }
  calendarDate.value = new Date(currentYear.value, currentMonth.value - 1, 1)
}

const nextMonth = () => {
  if (currentMonth.value === 12) {
    currentYear.value++
    currentMonth.value = 1
  } else {
    currentMonth.value++
  }
  calendarDate.value = new Date(currentYear.value, currentMonth.value - 1, 1)
}

const today = () => {
  const now = new Date()
  currentYear.value = now.getFullYear()
  currentMonth.value = now.getMonth() + 1
  calendarDate.value = now
}

// --- 监听 calendarDate 的变化（el-calendar 面板切换也会触发） ---
watch(calendarDate, (newVal) => {
  if (!newVal) return
  const y = newVal.getFullYear()
  const m = newVal.getMonth() + 1
  if (y !== currentYear.value || m !== currentMonth.value) {
    currentYear.value = y
    currentMonth.value = m
  }
})

// --- 监听月份变化自动加载数据 ---
watch([currentYear, currentMonth], () => {
  loadMonthData()
})

// --- 点击日期 ---
const handleDayClick = (data) => {
  const day = data.day
  dialogDate.value = day
  const records = getDayRecords(day)

  // 向父组件/其他组件传递日期点击数据
  emit('date-click', {
    date: day,
    records: records,
    monthDataMap: monthDataMap.value
  })

  if (records.length === 0) {
    // 无数据 → 直接打开新增表单，携带日期参数
    handleAddWithDate(day)
  } else {
    // 有数据 → 弹出列表查看
    currentDayRecords.value = records
    dayDialogVisible.value = true
  }
}

// --- 携带日期的快捷新增 ---
const handleAddWithDate = (day) => {
  dayDialogVisible.value = false
  openForm('add', { [props.dateFieldName]: day, defaultDate: day })
}

// --- 查看单条记录详情 ---
const handleViewRecord = (record) => {
  dayDialogVisible.value = false
  openForm('view', {}, record.id)
}

onMounted(async () => {
  await loadMetadata()
  loadMonthData()
})
</script>

<style scoped>
.lc-calendar-container {
  width: 100%;
  background: var(--el-bg-color);
  border-radius: 8px;
  padding: 16px;
  box-sizing: border-box;
}

.calendar-header {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  margin-bottom: 16px;
}

.month-label {
  font-weight: 600;
  font-size: 16px;
  min-width: 120px;
  text-align: center;
  cursor: default !important;
}

/* 日历单元格 */
:deep(.el-calendar-table .el-calendar-day) {
  height: auto;
  min-height: 80px;
  padding: 4px;
}

:deep(.el-calendar-table td.is-selected) {
  box-shadow: none;
}

.calendar-day-cell {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 4px;
  cursor: pointer;
  border-radius: 6px;
  transition: background 0.2s;
  min-height: 60px;
  height: 100%;
}

.calendar-day-cell:hover {
  background: var(--el-color-primary-light-9);
}

.calendar-day-cell.has-data {
  background: var(--el-color-primary-light-9);
}

.day-number {
  font-size: 14px;
  font-weight: 500;
  color: var(--el-text-color-regular);
}

.day-badge {
  margin-top: 6px;
  background: var(--el-color-primary);
  color: #fff;
  font-size: 12px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 10px;
  min-width: 20px;
  text-align: center;
}

/* 日期详情弹窗 */
.empty-day {
  padding: 30px 0;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.day-record-list {
  max-height: 450px;
  overflow-y: auto;
}

.day-record-item {
  display: flex;
  align-items: center;
  padding: 12px 14px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  cursor: pointer;
  transition: background 0.2s;
  gap: 12px;
}

.day-record-item:hover {
  background: var(--el-fill-color-light);
}

.record-index {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: var(--el-color-primary-light-9);
  color: var(--el-color-primary);
  font-size: 12px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.record-info {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  gap: 4px 16px;
  overflow: hidden;
}

.record-field {
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.field-label {
  color: var(--el-text-color-secondary);
}

.field-value {
  color: var(--el-text-color-primary);
}

.record-arrow {
  flex-shrink: 0;
  color: var(--el-text-color-placeholder);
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
