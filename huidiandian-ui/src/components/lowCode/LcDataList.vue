<template>
  <div class="lc-data-list" :class="[customClass, `style-${listStyle}`]" :style="customStyle" v-loading="loading">
    <div v-if="title" class="lc-data-list__title">{{ title }}</div>

    <el-empty v-if="!loading && !hasService && !rows.length" description="请绑定数据服务接口" :image-size="72" />

    <!-- 表格 -->
    <template v-else-if="listStyle === 'table'">
      <el-table
        :data="pagedRows"
        border
        stripe
        style="width: 100%"
        :height="tableHeight"
        @row-click="openDetail"
      >
        <el-table-column
          v-for="col in resolvedColumns"
          :key="col.field"
          :prop="col.field"
          :label="col.label"
          :min-width="col.width || 130"
          show-overflow-tooltip
        >
          <template #default="{ row }">
            <template v-if="col.field === 'star_level' || col.type === 'rate'">
              <el-rate :model-value="Number(fieldVal(row, col.field) || 5)" disabled />
            </template>
            <template v-else>
              <lc-map-cell :value="fieldVal(row, col.field)" />
            </template>
          </template>
        </el-table-column>
        <el-table-column v-if="showActions" label="操作" width="170" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click.stop="handleEditRecord(row)">编辑</el-button>
            <el-button link type="info" size="small" @click.stop="handleViewRecord(row)">查看</el-button>
            <el-button link type="danger" size="small" @click.stop="handleDeleteRecord(row)">删除</el-button>
          </template>
        </el-table-column>
        <el-table-column v-if="!resolvedColumns.length" label="数据" min-width="200">
          <template #default="{ row }">{{ summarizeRow(row) }}</template>
        </el-table-column>
      </el-table>
      <div v-if="rows.length > pageSize" class="lc-data-list__pager">
        <el-pagination
          v-model:current-page="pageNum"
          :page-size="pageSize"
          layout="total, prev, pager, next"
          :total="rows.length"
          small
          background
        />
      </div>
    </template>

    <!-- 卡片 -->
    <template v-else-if="listStyle === 'card'">
      <el-row :gutter="16" class="card-grid">
        <el-col v-for="(row, idx) in rows" :key="rowKey(row, idx)" :xs="24" :sm="12" :md="8" :lg="6">
          <el-card shadow="hover" class="data-card" @click="openDetail(row)">
            <div class="data-card__title">{{ formatMapText(fieldVal(row, titleField)) || `记录 ${idx + 1}` }}</div>
            <div v-if="subtitleField" class="data-card__sub">{{ formatMapText(fieldVal(row, subtitleField)) }}</div>
            <div class="data-card__fields">
              <div v-for="col in cardExtraFields" :key="col.field" class="data-card__line">
                <span class="lbl">{{ col.label }}：</span>
                <span class="val">
                  <lc-map-cell :value="fieldVal(row, col.field)" />
                </span>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>
      <el-empty v-if="!rows.length" description="暂无数据" :image-size="64" />
    </template>

    <!-- 折叠面板 -->
    <template v-else-if="listStyle === 'collapse'">
      <el-collapse v-if="collapseGroups.length" accordion>
        <el-collapse-item
          v-for="group in collapseGroups"
          :key="group.name"
          :title="`${group.name}（${group.items.length}）`"
          :name="group.name"
        >
          <div
            v-for="(row, idx) in group.items"
            :key="rowKey(row, idx)"
            class="collapse-row"
            @click="openDetail(row)"
          >
            <span class="collapse-row__title">{{ formatMapText(fieldVal(row, titleField)) || summarizeRow(row) }}</span>
            <span v-if="subtitleField" class="collapse-row__sub">{{ formatMapText(fieldVal(row, subtitleField)) }}</span>
          </div>
        </el-collapse-item>
      </el-collapse>
      <el-empty v-else description="暂无数据" :image-size="64" />
    </template>

    <!-- 图文 -->
    <template v-else-if="listStyle === 'imageText'">
      <div class="image-text-list">
        <div
          v-for="(row, idx) in rows"
          :key="rowKey(row, idx)"
          class="image-text-item"
          @click="openDetail(row)"
        >
          <div class="image-text-item__cover">
            <img v-if="resolveImage(row)" :src="resolveImage(row)" alt="" />
            <div v-else class="image-text-item__placeholder">无图</div>
          </div>
          <div class="image-text-item__body">
            <div class="image-text-item__title">{{ fieldVal(row, titleField) || `记录 ${idx + 1}` }}</div>
            <div v-if="subtitleField" class="image-text-item__sub">{{ fieldVal(row, subtitleField) }}</div>
            <div class="image-text-item__content">{{ fieldVal(row, contentField) }}</div>
          </div>
        </div>
      </div>
      <el-empty v-if="!rows.length" description="暂无数据" :image-size="64" />
    </template>

    <!-- 日历 -->
    <template v-else-if="listStyle === 'calendar'">
      <el-calendar v-model="calendarDate">
        <template #date-cell="{ data }">
          <div
            class="cal-cell"
            :class="{ 'has-data': dayRecords(data.day).length > 0 }"
            @click.stop="openDayList(data.day)"
          >
            <span class="cal-day">{{ data.day.split('-').pop()?.replace(/^0/, '') }}</span>
            <span v-if="dayRecords(data.day).length" class="cal-badge">{{ dayRecords(data.day).length }}</span>
          </div>
        </template>
      </el-calendar>
      <el-dialog v-model="dayDialogVisible" :title="`${dayDialogDate} 数据`" width="560px" append-to-body destroy-on-close>
        <div v-if="!dayDialogRows.length" class="empty-day">该日期暂无数据</div>
        <div
          v-for="(row, idx) in dayDialogRows"
          :key="rowKey(row, idx)"
          class="day-row"
          @click="openDetail(row)"
        >
          <span class="day-row__idx">{{ idx + 1 }}</span>
          <span class="day-row__text">{{ fieldVal(row, titleField) || summarizeRow(row) }}</span>
        </div>
      </el-dialog>
    </template>

    <!-- 甘特图（轻量 CSS） -->
    <template v-else-if="listStyle === 'gantt'">
      <div class="gantt-wrap" :style="{ height: height }">
        <div class="gantt-header">
          <div class="gantt-label-col">任务</div>
          <div class="gantt-axis">
            <span v-for="tick in ganttTicks" :key="tick.key" class="gantt-tick" :style="{ left: tick.left + '%' }">
              {{ tick.label }}
            </span>
          </div>
        </div>
        <div class="gantt-body">
          <div
            v-for="(row, idx) in ganttRows"
            :key="rowKey(row, idx)"
            class="gantt-row"
            @click="openDetail(row)"
          >
            <div class="gantt-label-col" :title="fieldVal(row, taskNameField)">
              {{ fieldVal(row, taskNameField) || `任务 ${idx + 1}` }}
            </div>
            <div class="gantt-track">
              <div
                v-if="ganttBar(row)"
                class="gantt-bar"
                :style="ganttBar(row)"
                :title="`${fieldVal(row, startDateField)} ~ ${fieldVal(row, endDateField)}`"
              >
                <span class="gantt-bar__progress" :style="{ width: ganttProgress(row) + '%' }" />
              </div>
            </div>
          </div>
          <el-empty v-if="!ganttRows.length" description="暂无甘特数据" :image-size="64" />
        </div>
      </div>
    </template>

    <!-- 画廊 -->
    <template v-else-if="listStyle === 'gallery'">
      <div class="gallery-grid">
        <div
          v-for="(row, idx) in rows"
          :key="rowKey(row, idx)"
          class="gallery-item"
          @click="openDetail(row)"
        >
          <div class="gallery-item__img">
            <img v-if="resolveImage(row)" :src="resolveImage(row)" alt="" />
            <div v-else class="gallery-item__ph">无图</div>
          </div>
          <div class="gallery-item__cap">{{ fieldVal(row, titleField) || `图片 ${idx + 1}` }}</div>
        </div>
      </div>
      <el-empty v-if="!rows.length" description="暂无数据" :image-size="64" />
    </template>

    <!-- 地图 -->
    <template v-else-if="listStyle === 'map'">
      <div :id="mapContainerId" class="map-container" :style="{ height: height }" />
      <div v-if="mapError" class="map-error">{{ mapError }}</div>
    </template>

    <!-- 统一详情抽屉 -->
    <el-drawer
      v-model="detailVisible"
      :title="detailTitle"
      direction="rtl"
      size="420px"
      append-to-body
      destroy-on-close
    >
      <el-descriptions v-if="detailRow" :column="1" border>
        <el-descriptions-item
          v-for="item in detailDisplayFields"
          :key="item.field"
          :label="item.label"
        >
          <lc-map-cell :value="fieldVal(detailRow, item.field)" />
        </el-descriptions-item>
      </el-descriptions>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { lazyAMapApiLoaderInstance } from '@vuemap/vue-amap'
import request from '@/utils/request'
import { formatMapDisplayText } from '@/utils/mapFormatter'
import LcMapCell from './LcMapCell.vue'

const router = useRouter()
const emit = defineEmits(['edit', 'delete', 'row-click'])

const props = defineProps({
  customClass: { type: String, default: '' },
  customStyle: { type: [String, Object], default: '' },
  serviceCode: { type: String, default: '' },
  params: { type: Object, default: () => ({}) },
  listStyle: { type: String, default: 'table' },
  title: { type: String, default: '' },
  height: { type: String, default: '420px' },
  titleField: { type: String, default: 'title' },
  subtitleField: { type: String, default: '' },
  imageField: { type: String, default: 'image' },
  contentField: { type: String, default: 'content' },
  groupField: { type: String, default: '' },
  dateField: { type: String, default: 'date' },
  taskNameField: { type: String, default: 'taskName' },
  startDateField: { type: String, default: 'startDate' },
  endDateField: { type: String, default: 'endDate' },
  progressField: { type: String, default: 'progress' },
  lngField: { type: String, default: 'lng' },
  latField: { type: String, default: 'lat' },
  iconField: { type: String, default: 'icon' },
  iconMap: { type: Object, default: () => ({}) },
  detailFields: { type: Array, default: () => [] },
  columns: { type: Array, default: () => [] },
  pageSize: { type: Number, default: 10 },
  /** 设计态未绑服务时的演示数据 */
  mockData: { type: Array, default: () => [] },
  /** 是否显示操作列（增删改查交互） */
  showActions: { type: Boolean, default: false },
  /** 编辑跳转路由 */
  editRoute: { type: String, default: '' },
  /** 对应物理表名 */
  tableName: { type: String, default: '' }
})

const loading = ref(false)
const rows = ref([])
const pageNum = ref(1)
const calendarDate = ref(new Date())
const dayDialogVisible = ref(false)
const dayDialogDate = ref('')
const dayDialogRows = ref([])
const detailVisible = ref(false)
const detailRow = ref(null)
const mapError = ref('')
const mapContainerId = `lc-datalist-map-${Math.random().toString(36).slice(2, 10)}`

let map = null
let markers = []

const hasService = computed(() => !!(props.serviceCode && String(props.serviceCode).trim()))

const tableHeight = computed(() => {
  const h = parseInt(String(props.height).replace('px', ''), 10)
  return Number.isFinite(h) && h > 120 ? h - 48 : 360
})

const resolvedColumns = computed(() => {
  if (Array.isArray(props.columns) && props.columns.length) {
    return props.columns.map((c) => ({
      field: c.field || c.prop || c.columnName,
      label: c.label || c.columnComment || c.field || c.prop || c.columnName,
      width: c.width
    })).filter((c) => c.field)
  }
  if (!rows.value.length) return []
  return Object.keys(rows.value[0]).slice(0, 8).map((k) => ({ field: k, label: k }))
})

const cardExtraFields = computed(() => {
  return resolvedColumns.value
    .filter((c) => c.field !== props.titleField && c.field !== props.subtitleField)
    .slice(0, 4)
})

const pagedRows = computed(() => {
  const start = (pageNum.value - 1) * props.pageSize
  return rows.value.slice(start, start + props.pageSize)
})

const collapseGroups = computed(() => {
  const gf = props.groupField || props.titleField || ''
  const map = new Map()
  rows.value.forEach((row) => {
    let name = gf ? String(fieldVal(row, gf) ?? '未分组') : '全部'
    if (!props.groupField && gf) {
      const raw = String(fieldVal(row, gf) ?? '')
      name = raw ? raw.charAt(0).toUpperCase() : '未分组'
    }
    if (!map.has(name)) map.set(name, [])
    map.get(name).push(row)
  })
  return Array.from(map.entries()).map(([name, items]) => ({ name, items }))
})

const ganttRows = computed(() => rows.value)

const ganttRange = computed(() => {
  let min = Infinity
  let max = -Infinity
  rows.value.forEach((row) => {
    const s = parseDate(fieldVal(row, props.startDateField))
    const e = parseDate(fieldVal(row, props.endDateField)) || s
    if (s) {
      min = Math.min(min, s.getTime())
      max = Math.max(max, (e || s).getTime())
    }
  })
  if (!Number.isFinite(min) || !Number.isFinite(max)) {
    const now = new Date()
    const start = new Date(now.getFullYear(), now.getMonth(), 1)
    const end = new Date(now.getFullYear(), now.getMonth() + 1, 0)
    return { start, end }
  }
  if (max <= min) max = min + 7 * 86400000
  return { start: new Date(min), end: new Date(max) }
})

const ganttTicks = computed(() => {
  const { start, end } = ganttRange.value
  const span = Math.max(1, end.getTime() - start.getTime())
  const ticks = []
  for (let i = 0; i <= 4; i++) {
    const t = new Date(start.getTime() + (span * i) / 4)
    ticks.push({
      key: i,
      left: (i / 4) * 100,
      label: `${t.getMonth() + 1}/${t.getDate()}`
    })
  }
  return ticks
})

const detailTitle = computed(() => {
  if (!detailRow.value) return '数据详情'
  const t = fieldVal(detailRow.value, props.titleField)
  return t ? String(t) : '数据详情'
})

const detailDisplayFields = computed(() => {
  if (Array.isArray(props.detailFields) && props.detailFields.length) {
    return props.detailFields.map((f) => ({
      field: f.field || f.prop || f.columnName,
      label: f.label || f.columnComment || f.field || f.prop || f.columnName
    })).filter((f) => f.field)
  }
  if (!detailRow.value) return []
  return Object.keys(detailRow.value).map((k) => ({ field: k, label: k }))
})

function fieldVal(row, field) {
  if (!row || !field) return ''
  if (row[field] !== undefined && row[field] !== null) return row[field]
  // 驼峰转蛇形
  const snake = String(field).replace(/[A-Z]/g, (m) => '_' + m.toLowerCase())
  if (row[snake] !== undefined && row[snake] !== null) return row[snake]
  // 蛇形转驼峰
  const camel = String(field).replace(/_([a-z])/g, (_, m) => m.toUpperCase())
  if (row[camel] !== undefined && row[camel] !== null) return row[camel]
  // 忽略下划线及大小写容错
  const cleanField = String(field).toLowerCase().replace(/_/g, '')
  for (const k of Object.keys(row)) {
    if (k.toLowerCase().replace(/_/g, '') === cleanField) {
      if (row[k] !== undefined && row[k] !== null) return row[k]
    }
  }
  return ''
}

function rowKey(row, idx) {
  return row?.id ?? row?.ID ?? `r-${idx}`
}

function summarizeRow(row) {
  if (!row) return ''
  const keys = Object.keys(row).slice(0, 3)
  return keys.map((k) => `${k}:${formatMapDisplayText(row[k])}`).join(' · ')
}

function formatMapText(val) {
  return formatMapDisplayText(val)
}

function resolveImage(row) {
  const raw = fieldVal(row, props.imageField)
  if (!raw) return ''
  if (typeof raw === 'string') {
    try {
      if (raw.startsWith('[')) {
        const arr = JSON.parse(raw)
        return arr[0]?.url || arr[0] || ''
      }
    } catch (_) { /* ignore */ }
    return raw
  }
  if (Array.isArray(raw)) return raw[0]?.url || raw[0] || ''
  if (typeof raw === 'object') return raw.url || ''
  return ''
}

function parseDate(val) {
  if (!val) return null
  const d = new Date(val)
  if (!isNaN(d.getTime())) return d
  const s = String(val).substring(0, 10)
  const f = new Date(s)
  return isNaN(f.getTime()) ? null : f
}

function dayKey(val) {
  const d = parseDate(val)
  if (!d) return String(val || '').substring(0, 10)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

function dayRecords(day) {
  return rows.value.filter((row) => dayKey(fieldVal(row, props.dateField)) === day)
}

function openDayList(day) {
  dayDialogDate.value = day
  dayDialogRows.value = dayRecords(day)
  dayDialogVisible.value = true
}

function ganttBar(row) {
  const s = parseDate(fieldVal(row, props.startDateField))
  const e = parseDate(fieldVal(row, props.endDateField)) || s
  if (!s) return null
  const { start, end } = ganttRange.value
  const span = Math.max(1, end.getTime() - start.getTime())
  const left = ((s.getTime() - start.getTime()) / span) * 100
  const width = (Math.max(e.getTime() - s.getTime(), 86400000) / span) * 100
  return {
    left: Math.max(0, Math.min(100, left)) + '%',
    width: Math.max(1.5, Math.min(100 - left, width)) + '%'
  }
}

function ganttProgress(row) {
  const raw = Number(fieldVal(row, props.progressField) ?? 0)
  if (!Number.isFinite(raw)) return 0
  return raw > 1 ? Math.min(100, raw) : Math.min(100, raw * 100)
}

function openDetail(row) {
  detailRow.value = row
  detailVisible.value = true
}

function formatDetailValue(val) {
  if (val === null || val === undefined) return '-'
  if (typeof val === 'object') {
    try { return JSON.stringify(val) } catch (_) { return String(val) }
  }
  return String(val)
}

function normalizeList(payload) {
  if (Array.isArray(payload)) return payload
  if (!payload || typeof payload !== 'object') return []
  if (Array.isArray(payload.records)) return payload.records
  if (Array.isArray(payload.list)) return payload.list
  if (Array.isArray(payload.rows)) return payload.rows
  if (Array.isArray(payload.data)) return payload.data
  return []
}

async function fetchData() {
  pageNum.value = 1
  if (!hasService.value) {
    rows.value = Array.isArray(props.mockData) ? [...props.mockData] : []
    await nextTick()
    if (props.listStyle === 'map') await renderMap()
    return
  }
  loading.value = true
  try {
    const res = await request({
      url: `/api/lc/data-service/${props.serviceCode}`,
      method: 'post',
      headers: { repeatSubmit: false },
      data: props.params || {}
    })
    if (res.code === 200) {
      rows.value = normalizeList(res.data ?? res.rows)
    } else {
      rows.value = []
    }
  } catch (e) {
    console.error('LcDataList fetch failed:', e)
    rows.value = []
  } finally {
    loading.value = false
    await nextTick()
    if (props.listStyle === 'map') await renderMap()
  }
}

async function loadAmapSdk() {
  if (window.AMap) return window.AMap
  if (lazyAMapApiLoaderInstance && typeof lazyAMapApiLoaderInstance.then === 'function') {
    await lazyAMapApiLoaderInstance
    if (window.AMap) return window.AMap
  }
  const key = window.__AMAP_KEY__ || window.AMAP_KEY || ''
  if (!key) throw new Error('未配置高德地图 Key')
  return new Promise((resolve, reject) => {
    const existing = document.querySelector('script[src*="webapi.amap.com/maps"]')
    if (existing) {
      existing.addEventListener('load', () => (window.AMap ? resolve(window.AMap) : reject(new Error('SDK 加载失败'))), { once: true })
      existing.addEventListener('error', () => reject(new Error('SDK 加载失败')), { once: true })
      if (window.AMap) resolve(window.AMap)
      return
    }
    const script = document.createElement('script')
    script.src = `https://webapi.amap.com/maps?v=2.0&key=${key}`
    script.async = true
    script.onload = () => resolve(window.AMap)
    script.onerror = () => reject(new Error('高德地图 SDK 加载失败'))
    document.head.appendChild(script)
  })
}

function clearMarkers() {
  if (map && markers.length) {
    map.remove(markers)
  }
  markers = []
}

async function renderMap() {
  mapError.value = ''
  if (props.listStyle !== 'map') return
  try {
    const AMap = await loadAmapSdk()
    await nextTick()
    const el = document.getElementById(mapContainerId)
    if (!el) return
    if (!map) {
      map = new AMap.Map(mapContainerId, {
        zoom: 11,
        center: [116.397428, 39.90923]
      })
    }
    clearMarkers()
    const points = []
    rows.value.forEach((row, idx) => {
      const lng = Number(fieldVal(row, props.lngField))
      const lat = Number(fieldVal(row, props.latField))
      if (!Number.isFinite(lng) || !Number.isFinite(lat)) {
        console.warn('[LcDataList] skip map row without lng/lat', idx, row)
        return
      }
      const iconKey = String(fieldVal(row, props.iconField) || '')
      const iconUrl = (props.iconMap && (props.iconMap[iconKey] || props.iconMap[String(iconKey)])) || ''
      const opt = {
        position: [lng, lat],
        title: String(fieldVal(row, props.titleField) || '')
      }
      if (iconUrl) {
        opt.icon = new AMap.Icon({
          size: new AMap.Size(32, 32),
          image: iconUrl,
          imageSize: new AMap.Size(32, 32)
        })
      }
      const marker = new AMap.Marker(opt)
      marker.on('click', () => openDetail(row))
      markers.push(marker)
      points.push(marker)
    })
    if (markers.length) {
      map.add(markers)
      map.setFitView(markers, false, [40, 40, 40, 40])
    }
  } catch (e) {
    console.error(e)
    mapError.value = e.message || '地图初始化失败'
  }
}

function destroyMap() {
  clearMarkers()
  if (map) {
    map.destroy()
    map = null
  }
}

watch(
  () => [props.serviceCode, props.params, props.mockData, props.listStyle],
  () => { fetchData() },
  { deep: true }
)

watch(
  () => [props.lngField, props.latField, props.iconField, props.iconMap, rows.value],
  async () => {
    if (props.listStyle === 'map') {
      await nextTick()
      await renderMap()
    }
  },
  { deep: true }
)

onMounted(() => { fetchData() })

onUnmounted(() => { destroyMap() })

function handleEditRecord(row) {
  emit('edit', row)
  if (props.editRoute) {
    router.push({ path: props.editRoute, query: { id: row.id } })
  }
}

function handleViewRecord(row) {
  emit('view', row)
  if (props.editRoute) {
    router.push({ path: props.editRoute, query: { id: row.id, mode: 'view' } })
  } else {
    openDetail(row)
  }
}

async function handleDeleteRecord(row) {
  try {
    await ElMessageBox.confirm('确定要删除该条评审记录吗？此操作不可恢复。', '删除确认', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    const targetTable = props.tableName || 'lc_test'
    const res = await request({ url: `/lowCode/data/${targetTable}/${row.id}`, method: 'delete' })
    if (res && (res.code === 200 || res.code === 0)) {
      ElMessage.success('记录删除成功')
      emit('delete', row)
      fetchData()
    } else {
      ElMessage.error(res?.msg || '删除失败')
    }
  } catch (e) {
    if (e !== 'cancel') {
      console.error('删除异常:', e)
    }
  }
}

defineExpose({ refresh: fetchData, openDetail, handleEditRecord, handleDeleteRecord })
</script>

<style scoped>
.lc-data-list {
  width: 100%;
  box-sizing: border-box;
  background: #fff;
  border-radius: 8px;
  padding: 12px;
  border: 1px solid #e2e8f0;
}
.lc-data-list__title {
  font-weight: 600;
  font-size: 14px;
  color: #1e293b;
  margin-bottom: 10px;
}
.lc-data-list__pager {
  margin-top: 10px;
  display: flex;
  justify-content: flex-end;
}
.data-card {
  margin-bottom: 12px;
  cursor: pointer;
}
.data-card__title {
  font-weight: 600;
  font-size: 14px;
  color: #0f172a;
  margin-bottom: 4px;
}
.data-card__sub {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 8px;
}
.data-card__line {
  font-size: 12px;
  line-height: 1.7;
  color: #334155;
}
.data-card__line .lbl { color: #94a3b8; }
.collapse-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 4px;
  border-bottom: 1px dashed #e2e8f0;
  cursor: pointer;
}
.collapse-row:hover { background: #f8fafc; }
.collapse-row__title { font-size: 13px; color: #1e293b; }
.collapse-row__sub { font-size: 12px; color: #94a3b8; }
.image-text-list { display: flex; flex-direction: column; gap: 12px; }
.image-text-item {
  display: flex;
  gap: 12px;
  padding: 10px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  cursor: pointer;
}
.image-text-item:hover { border-color: #93c5fd; background: #f8fbff; }
.image-text-item__cover {
  width: 96px;
  height: 72px;
  border-radius: 6px;
  overflow: hidden;
  background: #f1f5f9;
  flex-shrink: 0;
}
.image-text-item__cover img { width: 100%; height: 100%; object-fit: cover; }
.image-text-item__placeholder,
.gallery-item__ph {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #94a3b8;
  font-size: 12px;
}
.image-text-item__title { font-weight: 600; font-size: 14px; color: #0f172a; }
.image-text-item__sub { font-size: 12px; color: #64748b; margin-top: 2px; }
.image-text-item__content {
  font-size: 12px;
  color: #475569;
  margin-top: 6px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.cal-cell {
  height: 100%;
  min-height: 48px;
  padding: 4px;
  position: relative;
  cursor: pointer;
}
.cal-cell.has-data { background: #eff6ff; border-radius: 4px; }
.cal-day { font-size: 13px; }
.cal-badge {
  position: absolute;
  right: 4px;
  top: 4px;
  background: #3b82f6;
  color: #fff;
  border-radius: 10px;
  font-size: 11px;
  padding: 0 5px;
  line-height: 16px;
}
.day-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 6px;
  border-bottom: 1px solid #f1f5f9;
  cursor: pointer;
}
.day-row:hover { background: #f8fafc; }
.day-row__idx {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: #e2e8f0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
}
.gantt-wrap { overflow: auto; border: 1px solid #e2e8f0; border-radius: 6px; }
.gantt-header, .gantt-row {
  display: grid;
  grid-template-columns: 160px 1fr;
  min-width: 640px;
}
.gantt-header {
  position: sticky;
  top: 0;
  background: #f8fafc;
  border-bottom: 1px solid #e2e8f0;
  z-index: 1;
  height: 36px;
}
.gantt-label-col {
  padding: 8px 10px;
  font-size: 12px;
  color: #334155;
  border-right: 1px solid #e2e8f0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.gantt-axis { position: relative; }
.gantt-tick {
  position: absolute;
  top: 8px;
  transform: translateX(-50%);
  font-size: 11px;
  color: #94a3b8;
}
.gantt-row {
  border-bottom: 1px solid #f1f5f9;
  cursor: pointer;
  min-height: 36px;
}
.gantt-row:hover { background: #f8fafc; }
.gantt-track { position: relative; }
.gantt-bar {
  position: absolute;
  top: 8px;
  height: 20px;
  border-radius: 4px;
  background: #bfdbfe;
  overflow: hidden;
}
.gantt-bar__progress {
  display: block;
  height: 100%;
  background: #3b82f6;
}
.gallery-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
  gap: 12px;
}
.gallery-item { cursor: pointer; }
.gallery-item__img {
  aspect-ratio: 1;
  border-radius: 8px;
  overflow: hidden;
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
}
.gallery-item__img img { width: 100%; height: 100%; object-fit: cover; }
.gallery-item__cap {
  margin-top: 6px;
  font-size: 12px;
  color: #334155;
  text-align: center;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.map-container {
  width: 100%;
  min-height: 280px;
  border-radius: 6px;
  overflow: hidden;
  border: 1px solid #e2e8f0;
}
.map-error {
  margin-top: 8px;
  color: #dc2626;
  font-size: 12px;
}
.empty-day { color: #94a3b8; text-align: center; padding: 24px 0; }
</style>
