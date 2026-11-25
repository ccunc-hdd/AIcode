<template>
  <div class="map-select">
    <el-input v-model="displayText" readonly :placeholder="placeholder">
      <template #append>
        <el-button :icon="Location" @click="openMap">
          {{ actionLabel }}
        </el-button>
      </template>
    </el-input>

    <el-dialog
      v-model="visible"
      :title="dialogTitle"
      width="1060px"
      append-to-body
      class="map-select-dialog"
      top="6vh"
    >
      <!-- 选点模式 (Picker) -->
      <div v-if="mode === 'picker'" class="picker-panel">
        <div class="map-dialog-hint-banner picker-hint">
          <span class="hint-icon">💡</span>
          <span class="hint-text">
            <strong>操作提示</strong>：支持在地图上<strong>鼠标右键点击</strong>快速选取坐标或直接确认选点；亦可在地图上左键点击选点。
          </span>
        </div>

        <div class="search-bar">
          <el-input
            v-model="searchKeyword"
            placeholder="输入地名/POI/详细地址搜索定位"
            clearable
            @keyup.enter="searchPoi"
          >
            <template #prepend>
              <el-icon><Search /></el-icon>
            </template>
            <template #append>
              <el-button type="primary" @click="searchPoi">搜索</el-button>
            </template>
          </el-input>
          <el-input
            v-if="allowManualCoordinate"
            v-model="manualCoordinate"
            placeholder="手动坐标：经度,纬度 (如 120.12,30.28)"
            clearable
            style="width: 320px;"
            @blur="applyManualCoordinate"
          />
        </div>

        <!-- 选点信息卡片 -->
        <div class="location-info-card" :class="{ active: !!pointValue }">
          <div class="info-icon">
            <el-icon :size="22" color="#409EFF"><LocationFilled /></el-icon>
          </div>
          <div class="info-body">
            <div class="info-title">
              <span class="label">地址详情：</span>
              <span class="name address-text">{{ selectedAddress || '尚未选点（请在地图上点击或搜索）' }}</span>
            </div>
            <div class="info-sub" v-if="selectedLocationName && selectedLocationName !== selectedAddress">
              <span class="addr-label">地点名称：</span>
              <span class="addr">{{ selectedLocationName }}</span>
            </div>
            <div class="info-coords-row" v-if="pointValue">
              <span class="coords-badge">
                坐标：{{ pointValue.lng.toFixed(6) }}, {{ pointValue.lat.toFixed(6) }}
              </span>
            </div>
          </div>
          <div v-if="pointValue" class="info-actions">
            <el-button size="small" type="primary" plain @click="copyAddress">复制地址</el-button>
            <el-button size="small" text @click="copyCoordinates">复制坐标</el-button>
            <el-button size="small" text type="danger" @click="clearPickedPoint">重置</el-button>
          </div>
        </div>
      </div>

      <!-- 路径模式 (Path) -->
      <div v-else-if="mode === 'path'" class="path-panel">
        <div v-if="pathSubMode === 'route'" class="map-dialog-hint-banner route-hint">
          <span class="hint-icon">💡</span>
          <span class="hint-text">
            <strong>操作提示</strong>：支持在地图上<strong>鼠标右键点击</strong>快速选择设为起点、终点或添加途经点；亦可直接拖拽标记微调。
          </span>
        </div>

        <div class="path-header-row">
          <el-radio-group v-model="pathSubMode" size="small" @change="onPathSubModeChange">
            <el-radio-button value="route">路线规划模式 (推荐)</el-radio-button>
            <el-radio-button value="free">自由折线/围栏模式</el-radio-button>
          </el-radio-group>

          <template v-if="pathSubMode === 'route'">
            <div class="route-transport-select">
              <span class="sub-label">出行方式：</span>
              <el-radio-group v-model="routeTransport" size="small" @change="recalculateRoute">
                <el-radio-button value="driving">驾车</el-radio-button>
                <el-radio-button value="riding">骑行</el-radio-button>
                <el-radio-button value="walking">步行</el-radio-button>
              </el-radio-group>
            </div>
            <el-button size="small" type="danger" plain @click="clearEntireRoute">清空路线</el-button>
          </template>

          <template v-else>
            <el-switch
              v-model="isPolygon"
              active-text="多边形围栏"
              inactive-text="折线路径"
            />
            <el-button
              v-if="enableRoadSnap"
              type="primary"
              size="small"
              plain
              @click="snapToRoad"
            >
              路径贴路纠偏
            </el-button>
            <el-button size="small" type="danger" plain @click="clearPath">清空路径</el-button>
          </template>
        </div>

        <!-- 路线规划设置面板 -->
        <div v-if="pathSubMode === 'route'" class="route-controls-card">
          <div class="route-points-form">
            <!-- 起始点 -->
            <div class="point-input-row start-row">
              <div class="point-badge start">起</div>
              <el-input
                v-model="routeStart.name"
                placeholder="请输入起点地名搜索或点击右侧选点"
                clearable
                @keyup.enter="searchRoutePoint('start')"
                @clear="clearRoutePoint('start')"
              >
                <template #append>
                  <el-button
                    :type="activePickSlot === 'start' ? 'primary' : 'default'"
                    @click="setPickSlot('start')"
                  >
                    {{ activePickSlot === 'start' ? '正在地图选点...' : '地图选起点' }}
                  </el-button>
                </template>
              </el-input>
              <div v-if="routeStart.lng != null" class="coord-tag">
                {{ routeStart.lng.toFixed(4) }}, {{ routeStart.lat.toFixed(4) }}
              </div>
            </div>

            <!-- 途径点列表 -->
            <div
              v-for="(waypoint, idx) in routeWaypoints"
              :key="waypoint.uid"
              class="point-input-row waypoint-row"
            >
              <div class="point-badge waypoint">途{{ idx + 1 }}</div>
              <el-input
                v-model="waypoint.name"
                :placeholder="`请输入途径点 ${idx + 1} 搜索或点击右侧选点`"
                clearable
                @keyup.enter="searchRoutePoint('waypoint', idx)"
                @clear="clearRoutePoint('waypoint', idx)"
              >
                <template #append>
                  <el-button
                    :type="activePickSlot === `waypoint_${idx}` ? 'primary' : 'default'"
                    @click="setPickSlot(`waypoint_${idx}`)"
                  >
                    {{ activePickSlot === `waypoint_${idx}` ? '正在地图选点...' : '地图选点' }}
                  </el-button>
                </template>
              </el-input>
              <div v-if="waypoint.lng != null" class="coord-tag">
                {{ waypoint.lng.toFixed(4) }}, {{ waypoint.lat.toFixed(4) }}
              </div>
              <div class="waypoint-actions">
                <el-button
                  :disabled="idx === 0"
                  link
                  type="primary"
                  @click="moveWaypoint(idx, -1)"
                >
                  ↑
                </el-button>
                <el-button
                  :disabled="idx === routeWaypoints.length - 1"
                  link
                  type="primary"
                  @click="moveWaypoint(idx, 1)"
                >
                  ↓
                </el-button>
                <el-button
                  link
                  type="danger"
                  @click="removeWaypoint(idx)"
                >
                  ✕
                </el-button>
              </div>
            </div>

            <!-- 终点 -->
            <div class="point-input-row end-row">
              <div class="point-badge end">终</div>
              <el-input
                v-model="routeEnd.name"
                placeholder="请输入终点地名搜索或点击右侧选点"
                clearable
                @keyup.enter="searchRoutePoint('end')"
                @clear="clearRoutePoint('end')"
              >
                <template #append>
                  <el-button
                    :type="activePickSlot === 'end' ? 'primary' : 'default'"
                    @click="setPickSlot('end')"
                  >
                    {{ activePickSlot === 'end' ? '正在地图选点...' : '地图选终点' }}
                  </el-button>
                </template>
              </el-input>
              <div v-if="routeEnd.lng != null" class="coord-tag">
                {{ routeEnd.lng.toFixed(4) }}, {{ routeEnd.lat.toFixed(4) }}
              </div>
            </div>
          </div>

          <div class="route-toolbar-bottom">
            <el-button
              size="small"
              type="primary"
              plain
              :disabled="routeWaypoints.length >= 10"
              @click="addWaypoint"
            >
              + 添加途径点
            </el-button>
            <div v-if="routeSummary.distanceText" class="route-result-summary">
              <el-tag type="success" effect="light" size="large">
                路线规划成功：全程约 <strong>{{ routeSummary.distanceText }}</strong>，耗时约 <strong>{{ routeSummary.durationText }}</strong>
              </el-tag>
            </div>
            <div v-else class="route-hint-text">
              💡 <strong>操作提示</strong>：在地图上<strong>鼠标右键点击</strong>可快速选择设为起点、终点或添加途经点；也可以左键依次点击选点，或直接拖拽标记点微调位置。
            </div>
          </div>
        </div>

        <!-- 自由折线模式信息 -->
        <div v-else class="free-path-info">
          <div class="path-points">
            <span class="path-count-label">已选路径节点 ({{ pathPoints.length }})：</span>
            <el-tag
              v-for="(point, index) in pathPoints"
              :key="`${point.lng}-${point.lat}-${index}`"
              closable
              size="small"
              @close="removePathPoint(index)"
            >
              {{ index + 1 }}. {{ point.lng.toFixed(5) }}, {{ point.lat.toFixed(5) }}
            </el-tag>
            <span v-if="!pathPoints.length" class="empty-path-hint">
              在地图上点击绘制节点，支持拖拽移动节点。
            </span>
          </div>
        </div>
      </div>

      <!-- 行政区划模式 (Area) -->
      <div v-else class="area-panel">
        <div class="search-bar">
          <el-input
            v-model="searchKeyword"
            placeholder="输入行政区名称或 adcode (如 北京市 或 110000)"
            clearable
            @keyup.enter="searchDistrict"
          >
            <template #append>
              <el-button type="primary" @click="searchDistrict">定位区划</el-button>
            </template>
          </el-input>
          <el-input v-model="selectedAddress" readonly placeholder="当前选中的行政区" style="width: 380px;" />
        </div>
      </div>

      <!-- 地图展示容器 -->
      <div class="map-wrapper" @contextmenu.prevent>
        <div :id="mapContainerId" class="amap-container" :style="{ height: mapHeight }"></div>

        <!-- 地图悬浮操作胶囊提示 -->
        <div class="map-floating-tip">
          <span class="pulse-dot"></span>
          <span v-if="mode === 'picker'">地图上<strong>鼠标右键</strong>：快速选取 / 确认选点</span>
          <span v-else-if="mode === 'path' && pathSubMode === 'route'">地图上<strong>鼠标右键</strong>：设起点 / 途经点 / 终点</span>
          <span v-else>在地图上点击绘制节点</span>
        </div>

        <div v-if="activePickSlot && mode === 'path' && pathSubMode === 'route'" class="pick-slot-banner">
          当前正在选择：<span class="slot-target">{{ getSlotLabel(activePickSlot) }}</span>，请在地图上点击目标位置
        </div>

        <!-- 选点模式右键快捷菜单 -->
        <div
          v-if="contextMenuVisible && mode === 'picker'"
          class="map-context-menu picker-context-menu"
          :style="{ left: `${contextMenuPos.x}px`, top: `${contextMenuPos.y}px` }"
          @click.stop
        >
          <div class="context-menu-title">
            <span>经纬度：{{ contextMenuPoint.lng.toFixed(6) }}, {{ contextMenuPoint.lat.toFixed(6) }}</span>
          </div>
          <div class="context-menu-item" @click="handlePickerContextMenuSelect('pick')">
            <span class="menu-icon pick-icon">📍</span>
            <span class="menu-text">选定此位置</span>
          </div>
          <div class="context-menu-item confirm-item" @click="handlePickerContextMenuSelect('confirm')">
            <span class="menu-icon confirm-icon">✓</span>
            <span class="menu-text">确认选点</span>
          </div>
        </div>

        <!-- 路线模式右键快捷菜单 -->
        <div
          v-if="contextMenuVisible && mode === 'path' && pathSubMode === 'route'"
          class="map-context-menu"
          :style="{ left: `${contextMenuPos.x}px`, top: `${contextMenuPos.y}px` }"
          @click.stop
        >
          <div class="context-menu-title">
            <span>经纬度：{{ contextMenuPoint.lng.toFixed(4) }}, {{ contextMenuPoint.lat.toFixed(4) }}</span>
          </div>
          <div class="context-menu-item" @click="handleContextMenuSelect('start')">
            <span class="menu-icon start-icon">起</span>
            <span class="menu-text">设为起点</span>
          </div>
          <div class="context-menu-item" @click="handleContextMenuSelect('waypoint')">
            <span class="menu-icon waypoint-icon">途</span>
            <span class="menu-text">添加为途经点</span>
          </div>
          <div class="context-menu-item" @click="handleContextMenuSelect('end')">
            <span class="menu-icon end-icon">终</span>
            <span class="menu-text">设为终点</span>
          </div>
        </div>
      </div>

      <template #footer>
        <div class="dialog-footer">
          <div class="footer-status-text">
            <span v-if="mode === 'picker' && pointValue">已选地址：{{ selectedAddress || selectedLocationName }}</span>
            <span v-else-if="mode === 'path' && pathSubMode === 'route' && routeSummary.distanceText">
              路线：{{ routeStart.name || '起点' }} ➔ {{ routeEnd.name || '终点' }} ({{ routeSummary.distanceText }})
            </span>
          </div>
          <div>
            <el-button @click="visible = false">取消</el-button>
            <el-button type="primary" @click="confirmSelection">确定</el-button>
          </div>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Location, LocationFilled, Search } from '@element-plus/icons-vue'
import { fetchMapConfig, loadMapSdk } from '@/utils/mapConfig'

const props = defineProps({
  modelValue: {
    type: [String, Object, Array],
    default: ''
  },
  mode: {
    type: String,
    default: 'picker' // picker | path | area
  },
  placeholder: {
    type: String,
    default: '点击按钮选择'
  },
  amapKey: {
    type: String,
    default: ''
  },
  mapHeight: {
    type: String,
    default: '480px'
  },
  allowManualCoordinate: {
    type: Boolean,
    default: true
  },
  valueFormat: {
    type: String,
    default: 'auto' // auto | object | string
  },
  enableRoadSnap: {
    type: Boolean,
    default: true
  },
  roadSnapMode: {
    type: String,
    default: 'driving' // driving | riding | walking
  }
})

const emit = defineEmits(['update:modelValue', 'change'])

const visible = ref(false)
const displayText = ref('')
const searchKeyword = ref('')
const manualCoordinate = ref('')

// 选点模式 (Picker) 状态
const pointValue = ref(null)
const selectedLocationName = ref('')
const selectedAddress = ref('')
const markerRef = ref(null)

// 路径模式 (Path) 状态
const pathSubMode = ref('route') // 'route' | 'free'
const routeTransport = ref('driving') // 'driving' | 'riding' | 'walking'
const activePickSlot = ref('') // 'start' | 'end' | 'waypoint_${idx}'
const routeStart = ref({ name: '', address: '', lng: null, lat: null })
const routeEnd = ref({ name: '', address: '', lng: null, lat: null })
const routeWaypoints = ref([])
const routeSummary = ref({ distance: 0, duration: 0, distanceText: '', durationText: '' })
const routeCoordinates = ref([])

// 路径地图图层引用
const routeMarkerRefs = {
  start: null,
  end: null,
  waypoints: []
}
let currentRoutePolyline = null

// 自由路径与围栏状态
const pathPoints = ref([])
const isPolygon = ref(false)
const polylineRef = ref(null)
const polygonRef = ref(null)
const freeMarkerList = ref([])

// 行政区划模式状态
const selectedAdcode = ref('')
const districtOverlays = ref([])

// 地图实例与核心服务
const mapContainerId = `amap-container-${Math.random().toString(36).slice(2, 10)}`
let map = null
let geocoder = null
let placeSearch = null
let districtSearch = null
let drivingService = null
let ridingService = null
let walkingService = null
let clickListener = null
let rightClickListener = null
let moveStartListener = null
let zoomStartListener = null

// 路线模式右键快捷菜单状态
const contextMenuVisible = ref(false)
const contextMenuPos = ref({ x: 0, y: 0 })
const contextMenuPoint = ref({ lng: 0, lat: 0 })

const actionLabel = computed(() => {
  if (props.mode === 'path') return '地图选路线'
  if (props.mode === 'area') return '地图选区划'
  return '地图选点'
})

const dialogTitle = computed(() => {
  if (props.mode === 'path') return '路径与路线设计器'
  if (props.mode === 'area') return '行政区划联动选择'
  return '地图选点定位器'
})

const getSlotLabel = (slot) => {
  if (slot === 'start') return '起始点'
  if (slot === 'end') return '终点'
  if (slot.startsWith('waypoint_')) {
    const idx = Number(slot.replace('waypoint_', ''))
    return `途径点 ${idx + 1}`
  }
  return ''
}

// 坐标解析辅助
const parseCoordinateString = (value) => {
  if (!value || typeof value !== 'string') return null
  const segments = value.split(',').map((item) => Number(item.trim()))
  if (segments.length !== 2 || Number.isNaN(segments[0]) || Number.isNaN(segments[1])) return null
  return { lng: segments[0], lat: segments[1] }
}

const parsePointValue = (value) => {
  if (!value) return null
  if (typeof value === 'object' && !Array.isArray(value) && value.lng !== undefined && value.lat !== undefined) {
    return { lng: Number(value.lng), lat: Number(value.lat), name: value.name, address: value.address }
  }
  if (typeof value === 'string') {
    const str = value.trim()
    if (str.startsWith('{') && str.endsWith('}')) {
      try {
        const obj = JSON.parse(str)
        if (obj && obj.lng !== undefined && obj.lat !== undefined) {
          return { lng: Number(obj.lng), lat: Number(obj.lat), name: obj.name, address: obj.address }
        }
      } catch (e) {}
    }
    return parseCoordinateString(str)
  }
  return null
}

/** 格式化显示文本：优先显示详细地址，绝不带纯数字经纬度坐标 */
const getDisplayAddress = (name, address) => {
  if (address) {
    if (name && address !== name && !address.includes(name)) {
      return `${address} (${name})`
    }
    return address
  }
  if (name && !parseCoordinateString(name)) {
    return name
  }
  return ''
}

/** 针对只有经纬度的值，异步逆地理编码解析出详细地址并回显 */
const resolveAddressFromCoords = async (lng, lat) => {
  try {
    const AMap = await loadAmapSdkInstance()
    if (!geocoder && AMap?.Geocoder) {
      geocoder = new AMap.Geocoder({ extensions: 'all' })
    }
    if (!geocoder) {
      return
    }
    geocoder.getAddress([lng, lat], (status, result) => {
      if (status === 'complete' && result?.regeocode) {
        const reg = result.regeocode
        const formatted = reg.formattedAddress || ''
        let name = ''
        if (reg.pois && reg.pois.length > 0) name = reg.pois[0].name
        else if (reg.aois && reg.aois.length > 0) name = reg.aois[0].name
        else name = formatted

        selectedLocationName.value = name || formatted
        selectedAddress.value = formatted || name
        displayText.value = getDisplayAddress(selectedLocationName.value, selectedAddress.value)
      }
    })
  } catch (e) {
    console.warn('[MapSelect] resolveAddressFromCoords warning:', e)
  }
}

// 数据同步回显
const syncFromModel = (value) => {
  if (props.mode === 'picker') {
    const point = parsePointValue(value)
    if (!point) {
      // 检查是否本身就是纯文本地址
      if (typeof value === 'string' && value.trim() && !parseCoordinateString(value)) {
        selectedAddress.value = value.trim()
        selectedLocationName.value = value.trim()
        displayText.value = value.trim()
      } else {
        displayText.value = ''
        selectedLocationName.value = ''
        selectedAddress.value = ''
        pointValue.value = null
        manualCoordinate.value = ''
      }
      return
    }

    pointValue.value = { lng: point.lng, lat: point.lat }
    manualCoordinate.value = `${point.lng},${point.lat}`
    if (point.address) {
      selectedAddress.value = point.address
      selectedLocationName.value = point.name || point.address
      displayText.value = getDisplayAddress(selectedLocationName.value, selectedAddress.value)
    } else if (point.name && !parseCoordinateString(point.name)) {
      selectedLocationName.value = point.name
      selectedAddress.value = point.name
      displayText.value = point.name
    } else {
      // 仅有经纬度：优先异步逆地理编码解析详细地址，不生硬展示纯坐标
      displayText.value = ''
      resolveAddressFromCoords(point.lng, point.lat)
    }
  } else if (props.mode === 'path') {
    let pathVal = value
    if (typeof pathVal === 'string' && pathVal.trim().startsWith('{')) {
      try {
        pathVal = JSON.parse(pathVal)
      } catch (e) {
        // ignore
      }
    }
    if (pathVal && typeof pathVal === 'object' && !Array.isArray(pathVal) && (pathVal.start || pathVal.origin)) {
      pathSubMode.value = 'route'
      const start = pathVal.start || pathVal.origin || {}
      const end = pathVal.end || pathVal.destination || {}
      routeStart.value = {
        name: start.name || '',
        address: start.address || '',
        lng: start.lng != null ? Number(start.lng) : null,
        lat: start.lat != null ? Number(start.lat) : null
      }
      routeEnd.value = {
        name: end.name || '',
        address: end.address || '',
        lng: end.lng != null ? Number(end.lng) : null,
        lat: end.lat != null ? Number(end.lat) : null
      }
      const ways = Array.isArray(pathVal.waypoints) ? pathVal.waypoints : []
      routeWaypoints.value = ways.map((w, idx) => ({
        uid: Date.now() + Math.random() + idx,
        name: w.name || '',
        address: w.address || '',
        lng: w.lng != null ? Number(w.lng) : null,
        lat: w.lat != null ? Number(w.lat) : null
      }))
      routeSummary.value.distanceText = pathVal.distanceText || (pathVal.distance ? formatDistance(pathVal.distance) : '')
      routeSummary.value.durationText = pathVal.durationText || (pathVal.duration ? formatDuration(pathVal.duration) : '')
      displayText.value = routeStart.value.name && routeEnd.value.name
        ? `${routeStart.value.name} ➔ ${routeEnd.value.name}${routeSummary.value.distanceText ? ' (' + routeSummary.value.distanceText + ')' : ''}`
        : '已配置路线'
    } else if (Array.isArray(value)) {
      if (value.length >= 2 && value[0]?.type === 'start') {
        pathSubMode.value = 'route'
        const start = value[0]
        const end = value[value.length - 1]
        routeStart.value = { name: start.name || '', address: start.address || '', lng: start.lng, lat: start.lat }
        routeEnd.value = { name: end.name || '', address: end.address || '', lng: end.lng, lat: end.lat }
        routeWaypoints.value = value.slice(1, -1).map((w, idx) => ({
          uid: Date.now() + Math.random() + idx,
          name: w.name || '',
          address: w.address || '',
          lng: w.lng,
          lat: w.lat
        }))
        displayText.value = `${routeStart.value.name || '起点'} ➔ ${routeEnd.value.name || '终点'}`
      } else {
        pathSubMode.value = 'free'
        pathPoints.value = value
          .map((item) => ({ lng: Number(item?.lng), lat: Number(item?.lat) }))
          .filter((item) => !Number.isNaN(item.lng) && !Number.isNaN(item.lat))
        displayText.value = pathPoints.value.length ? `已选 ${pathPoints.value.length} 个路径点` : ''
      }
    } else {
      displayText.value = ''
    }
  } else {
    selectedAdcode.value = value ? String(value) : ''
    displayText.value = selectedAdcode.value
  }
}

watch(
  () => props.modelValue,
  (value) => {
    syncFromModel(value)
  },
  { immediate: true, deep: true }
)

const openMap = async () => {
  try {
    // 打开地图前，优先拉取系统参数配置中的最新地图配置
    const cfg = await fetchMapConfig()
    if (cfg && cfg.activeProvider === 'none') {
      ElMessage.warning('当前系统已关闭地图服务，如需使用请前往【系统管理 - 参数设置 - 地图配置】开启')
      return
    }
  } catch (err) {
    console.warn('[MapSelect] fetchMapConfig warning:', err)
  }
  visible.value = true
  await nextTick()
  setTimeout(() => {
    initMap()
  }, 100)
}

const loadAmapSdkInstance = async () => {
  if (window.AMap) return window.AMap

  // 1. 若传了自定义 amapKey 则优先使用，否则完全读取参数配置中的 key
  if (props.amapKey) {
    return loadMapSdk('amap')
  }

  // 2. 复用系统参数配置驱动的 loadMapSdk
  return loadMapSdk('amap')
}

const initMap = async () => {
  const container = document.getElementById(mapContainerId)
  if (!container) {
    if (visible.value) {
      setTimeout(initMap, 150)
    }
    return
  }
  if (map) {
    prepareMode()
    return
  }
  try {
    const AMap = await loadAmapSdkInstance()
    map = new AMap.Map(mapContainerId, {
      zoom: 12,
      center: [116.397428, 39.90923]
    })
    geocoder = AMap.Geocoder ? new AMap.Geocoder({ extensions: 'all' }) : null
    placeSearch = AMap.PlaceSearch ? new AMap.PlaceSearch({ map }) : null
    districtSearch = AMap.DistrictSearch ? new AMap.DistrictSearch({ extensions: 'all', subdistrict: 1 }) : null
    drivingService = AMap.Driving ? new AMap.Driving({ map, showTraffic: false }) : null
    ridingService = AMap.Riding ? new AMap.Riding({ map }) : null
    walkingService = AMap.Walking ? new AMap.Walking({ map }) : null

    prepareMode()
  } catch (error) {
    console.error('[MapSelect] init error:', error)
    ElMessage.error(error.message || '地图初始化失败')
  }
}

const closeContextMenu = () => {
  contextMenuVisible.value = false
}

const clearMapEvent = () => {
  if (map && clickListener) {
    map.off('click', clickListener)
    clickListener = null
  }
  if (map && rightClickListener) {
    map.off('rightclick', rightClickListener)
    rightClickListener = null
  }
  if (map && moveStartListener) {
    map.off('movestart', moveStartListener)
    moveStartListener = null
  }
  if (map && zoomStartListener) {
    map.off('zoomstart', zoomStartListener)
    zoomStartListener = null
  }
  closeContextMenu()
}

const prepareMode = () => {
  if (!map) return
  clearMapEvent()
  if (props.mode === 'picker') {
    preparePickerMode()
  } else if (props.mode === 'path') {
    preparePathMode()
  } else {
    prepareAreaMode()
  }
}

// ==========================================
// 1. 选点模式 (Picker) 逻辑与位置名称展示
// ==========================================
const preparePickerMode = () => {
  restorePointToMap()
  clickListener = (event) => {
    closeContextMenu()
    const lng = Number(event.lnglat.lng)
    const lat = Number(event.lnglat.lat)
    pointValue.value = { lng, lat }
    manualCoordinate.value = `${lng},${lat}`
    updatePickerPoint(pointValue.value)
  }
  rightClickListener = (event) => {
    handlePickerMapRightClick(event)
  }
  moveStartListener = () => closeContextMenu()
  zoomStartListener = () => closeContextMenu()

  map.on('click', clickListener)
  map.on('rightclick', rightClickListener)
  map.on('movestart', moveStartListener)
  map.on('zoomstart', zoomStartListener)
}

/** 选点模式地图右键点击：弹出快捷菜单支持右键选点与确认选点 */
const handlePickerMapRightClick = (event) => {
  if (props.mode !== 'picker') return
  const lng = Number(event.lnglat.lng)
  const lat = Number(event.lnglat.lat)
  contextMenuPoint.value = { lng, lat }

  let px = event.pixel ? event.pixel.x : 0
  let py = event.pixel ? event.pixel.y : 0

  const container = document.getElementById(mapContainerId)
  if (container) {
    const cWidth = container.clientWidth || 800
    const cHeight = container.clientHeight || 480
    if (px + 175 > cWidth) px = Math.max(10, px - 175)
    if (py + 160 > cHeight) py = Math.max(10, py - 160)
  }

  contextMenuPos.value = { x: px, y: py }
  contextMenuVisible.value = true
}

/** 逆地理编码 Promise 封装 */
const resolveAddressPromise = (lng, lat) => {
  return new Promise((resolve) => {
    if (!geocoder) {
      resolve({ name: '', address: '' })
      return
    }
    geocoder.getAddress([lng, lat], (status, result) => {
      if (status === 'complete' && result?.regeocode) {
        const reg = result.regeocode
        const formatted = reg.formattedAddress || ''
        let name = ''
        if (reg.pois && reg.pois.length > 0) {
          name = reg.pois[0].name
        } else if (reg.aois && reg.aois.length > 0) {
          name = reg.aois[0].name
        } else {
          name = formatted
        }
        resolve({ name: name || formatted, address: formatted || name })
      } else {
        resolve({ name: '', address: '' })
      }
    })
  })
}

/** 选点模式右键菜单项选择处理 */
const handlePickerContextMenuSelect = async (action) => {
  const point = { ...contextMenuPoint.value }
  closeContextMenu()
  pointValue.value = point
  manualCoordinate.value = `${point.lng},${point.lat}`
  placePointMarker(point)

  if (action === 'confirm') {
    const { name, address } = await resolveAddressPromise(point.lng, point.lat)
    if (address || name) {
      selectedLocationName.value = name || address
      selectedAddress.value = address || name
      updateMarkerLabel(markerRef.value, selectedLocationName.value, selectedAddress.value)
    }
    ElMessage.success('已右键确认选点')
    confirmSelection()
  } else {
    updatePickerPoint(point)
    ElMessage.success('已选定该位置')
  }
}

const escapeHtml = (str) => {
  if (!str) return ''
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#039;')
}

const updateMarkerLabel = (marker, name, address) => {
  if (!marker || !window.AMap) return
  const AMap = window.AMap
  const safeName = escapeHtml(name || '未知位置')
  const safeAddress = escapeHtml(address || '')
  const content = `
    <div class="custom-marker-label">
      <div class="label-name">${safeName}</div>
      ${safeAddress && safeAddress !== safeName ? `<div class="label-addr">${safeAddress}</div>` : ''}
    </div>
  `
  marker.setLabel({
    direction: 'top',
    offset: new AMap.Pixel(0, -6),
    content
  })
}

const placePointMarker = (point) => {
  if (!map || !window.AMap || !point) return
  const AMap = window.AMap
  if (!markerRef.value) {
    markerRef.value = new AMap.Marker({
      position: [point.lng, point.lat],
      draggable: true
    })
    markerRef.value.on('dragend', (event) => {
      pointValue.value = { lng: Number(event.lnglat.lng), lat: Number(event.lnglat.lat) }
      manualCoordinate.value = `${pointValue.value.lng},${pointValue.value.lat}`
      updatePickerPoint(pointValue.value)
    })
    map.add(markerRef.value)
  } else {
    markerRef.value.setPosition([point.lng, point.lat])
  }
  map.setCenter([point.lng, point.lat])
}

const updatePickerPoint = (point, explicitName, explicitAddress) => {
  placePointMarker(point)
  if (explicitName || explicitAddress) {
    selectedLocationName.value = explicitName || explicitAddress || ''
    selectedAddress.value = explicitAddress || explicitName || ''
    updateMarkerLabel(markerRef.value, selectedLocationName.value, selectedAddress.value)
    return
  }
  if (!geocoder) return
  geocoder.getAddress([point.lng, point.lat], (status, result) => {
    if (status === 'complete' && result?.regeocode) {
      const reg = result.regeocode
      const formatted = reg.formattedAddress || ''
      let name = ''
      if (reg.pois && reg.pois.length > 0) {
        name = reg.pois[0].name
      } else if (reg.aois && reg.aois.length > 0) {
        name = reg.aois[0].name
      } else {
        name = formatted
      }
      selectedLocationName.value = name || formatted
      selectedAddress.value = formatted || name
      updateMarkerLabel(markerRef.value, selectedLocationName.value, selectedAddress.value)
    } else {
      selectedLocationName.value = '已选位置'
      selectedAddress.value = '详细地址解析中或未获取到详细地址'
      updateMarkerLabel(markerRef.value, selectedLocationName.value, '')
    }
  })
}

const restorePointToMap = () => {
  if (!pointValue.value) return
  updatePickerPoint(pointValue.value, selectedLocationName.value, selectedAddress.value)
}

const searchPoi = () => {
  if (!searchKeyword.value || !placeSearch) return
  placeSearch.search(searchKeyword.value, (status, result) => {
    if (status !== 'complete' || !result?.poiList?.pois?.length) {
      ElMessage.warning('未搜索到匹配地点，请尝试输入更详细的关键词')
      return
    }
    const poi = result.poiList.pois[0]
    const point = { lng: Number(poi.location.lng), lat: Number(poi.location.lat) }
    pointValue.value = point
    manualCoordinate.value = `${point.lng},${point.lat}`
    const name = poi.name || ''
    // 拼接完整的详细地址（省+市+区+地址详情）
    let fullAddr = ''
    if (poi.pname) fullAddr += poi.pname
    if (poi.cityname && poi.cityname !== poi.pname) fullAddr += poi.cityname
    if (poi.adname) fullAddr += poi.adname
    if (poi.address) fullAddr += poi.address
    if (!fullAddr) fullAddr = poi.address || name
    updatePickerPoint(point, name, fullAddr)
  })
}

const applyManualCoordinate = () => {
  const point = parseCoordinateString(manualCoordinate.value)
  if (!point) {
    if (manualCoordinate.value) ElMessage.warning('坐标格式错误，请输入：经度,纬度')
    return
  }
  pointValue.value = point
  updatePickerPoint(point)
}

const copyCoordinates = () => {
  if (!pointValue.value) return
  const text = `${pointValue.value.lng},${pointValue.value.lat}`
  if (navigator?.clipboard?.writeText) {
    navigator.clipboard.writeText(text).then(() => {
      ElMessage.success(`坐标已复制到剪贴板：${text}`)
    })
  } else {
    ElMessage.success(`坐标：${text}`)
  }
}

const copyAddress = () => {
  const text = selectedAddress.value || selectedLocationName.value || ''
  if (!text) {
    ElMessage.warning('暂无详细地址可复制')
    return
  }
  if (navigator?.clipboard?.writeText) {
    navigator.clipboard.writeText(text).then(() => {
      ElMessage.success(`地址已复制到剪贴板：${text}`)
    }).catch(() => {
      ElMessage.success(`地址：${text}`)
    })
  } else {
    ElMessage.success(`地址：${text}`)
  }
}

const clearPickedPoint = () => {
  pointValue.value = null
  selectedLocationName.value = ''
  selectedAddress.value = ''
  manualCoordinate.value = ''
  if (markerRef.value && map) {
    map.remove(markerRef.value)
    markerRef.value = null
  }
}

// ==========================================
// 2. 路径规划模式 (Path - Route)
// ==========================================
const onPathSubModeChange = () => {
  clearAllPathGraphics()
  if (pathSubMode.value === 'route') {
    renderRoutePlanning()
  } else {
    renderFreePath()
  }
}

const preparePathMode = () => {
  clearMapEvent()
  if (pathSubMode.value === 'route') {
    renderRoutePlanning()
    clickListener = (event) => {
      closeContextMenu()
      const lng = Number(event.lnglat.lng)
      const lat = Number(event.lnglat.lat)
      handleRouteMapClick({ lng, lat })
    }
    rightClickListener = (event) => {
      handleRouteMapRightClick(event)
    }
    moveStartListener = () => closeContextMenu()
    zoomStartListener = () => closeContextMenu()

    map.on('click', clickListener)
    map.on('rightclick', rightClickListener)
    map.on('movestart', moveStartListener)
    map.on('zoomstart', zoomStartListener)
  } else {
    renderFreePath()
    clickListener = (event) => {
      pathPoints.value.push({ lng: Number(event.lnglat.lng), lat: Number(event.lnglat.lat) })
      renderFreePath()
    }
    map.on('click', clickListener)
  }
}

/** 路线模式地图右键点击：弹出快捷菜单选择起点/终点/途径点 */
const handleRouteMapRightClick = (event) => {
  if (props.mode !== 'path' || pathSubMode.value !== 'route') return
  const lng = Number(event.lnglat.lng)
  const lat = Number(event.lnglat.lat)
  contextMenuPoint.value = { lng, lat }

  let px = event.pixel ? event.pixel.x : 0
  let py = event.pixel ? event.pixel.y : 0

  const container = document.getElementById(mapContainerId)
  if (container) {
    const cWidth = container.clientWidth || 800
    const cHeight = container.clientHeight || 480
    if (px + 175 > cWidth) px = Math.max(10, px - 175)
    if (py + 160 > cHeight) py = Math.max(10, py - 160)
  }

  contextMenuPos.value = { x: px, y: py }
  contextMenuVisible.value = true
}

/** 右键菜单项选择处理 */
const handleContextMenuSelect = (type) => {
  const point = { ...contextMenuPoint.value }
  closeContextMenu()
  if (type === 'start') {
    assignRoutePoint('start', point)
    ElMessage.success('已设为路线起点')
  } else if (type === 'end') {
    assignRoutePoint('end', point)
    ElMessage.success('已设为路线终点')
  } else if (type === 'waypoint') {
    if (routeWaypoints.value.length >= 10) {
      ElMessage.warning('最多只能添加 10 个途经点')
      return
    }
    const nextIdx = routeWaypoints.value.length
    routeWaypoints.value.push({
      uid: Date.now() + Math.random(),
      name: '途径点解析中...',
      address: '',
      lng: point.lng,
      lat: point.lat
    })
    assignRoutePoint('waypoint', point, nextIdx)
    ElMessage.success(`已添加为途经点 ${nextIdx + 1}`)
  }
}

const setPickSlot = (slot) => {
  if (activePickSlot.value === slot) {
    activePickSlot.value = ''
  } else {
    activePickSlot.value = slot
    ElMessage.info(`请在地图上点击选择【${getSlotLabel(slot)}】`)
  }
}

const handleRouteMapClick = (point) => {
  if (activePickSlot.value === 'start') {
    assignRoutePoint('start', point)
    activePickSlot.value = ''
  } else if (activePickSlot.value === 'end') {
    assignRoutePoint('end', point)
    activePickSlot.value = ''
  } else if (activePickSlot.value.startsWith('waypoint_')) {
    const idx = Number(activePickSlot.value.replace('waypoint_', ''))
    assignRoutePoint('waypoint', point, idx)
    activePickSlot.value = ''
  } else {
    // 智能顺序填入：无起点填起点 -> 无终点填终点 -> 都已有则新增为途径点
    if (routeStart.value.lng == null) {
      assignRoutePoint('start', point)
    } else if (routeEnd.value.lng == null) {
      assignRoutePoint('end', point)
    } else {
      const nextIdx = routeWaypoints.value.length
      routeWaypoints.value.push({
        uid: Date.now() + Math.random(),
        name: '途径点解析中...',
        address: '',
        lng: point.lng,
        lat: point.lat
      })
      assignRoutePoint('waypoint', point, nextIdx)
    }
  }
}

const assignRoutePoint = (type, point, index) => {
  if (!geocoder) return
  geocoder.getAddress([point.lng, point.lat], (status, result) => {
    let name = `${point.lng.toFixed(5)}, ${point.lat.toFixed(5)}`
    let address = ''
    if (status === 'complete' && result?.regeocode) {
      const reg = result.regeocode
      address = reg.formattedAddress || ''
      if (reg.pois && reg.pois.length > 0) name = reg.pois[0].name
      else if (reg.aois && reg.aois.length > 0) name = reg.aois[0].name
      else name = address || name
    }
    if (type === 'start') {
      routeStart.value = { name, address, lng: point.lng, lat: point.lat }
    } else if (type === 'end') {
      routeEnd.value = { name, address, lng: point.lng, lat: point.lat }
    } else if (type === 'waypoint') {
      if (routeWaypoints.value[index]) {
        routeWaypoints.value[index].name = name
        routeWaypoints.value[index].address = address
        routeWaypoints.value[index].lng = point.lng
        routeWaypoints.value[index].lat = point.lat
      }
    }
    renderRoutePlanning()
  })
}

const searchRoutePoint = (type, index) => {
  let kw = ''
  if (type === 'start') kw = routeStart.value.name
  else if (type === 'end') kw = routeEnd.value.name
  else if (type === 'waypoint') kw = routeWaypoints.value[index]?.name

  if (!kw || !placeSearch) return
  placeSearch.search(kw, (status, result) => {
    if (status !== 'complete' || !result?.poiList?.pois?.length) {
      ElMessage.warning('未搜索到该地点')
      return
    }
    const poi = result.poiList.pois[0]
    const point = { lng: Number(poi.location.lng), lat: Number(poi.location.lat) }
    const name = poi.name || poi.address
    const address = poi.address || poi.name
    if (type === 'start') routeStart.value = { name, address, lng: point.lng, lat: point.lat }
    else if (type === 'end') routeEnd.value = { name, address, lng: point.lng, lat: point.lat }
    else if (type === 'waypoint' && routeWaypoints.value[index]) {
      routeWaypoints.value[index].name = name
      routeWaypoints.value[index].address = address
      routeWaypoints.value[index].lng = point.lng
      routeWaypoints.value[index].lat = point.lat
    }
    renderRoutePlanning()
  })
}

const clearRoutePoint = (type, index) => {
  if (type === 'start') routeStart.value = { name: '', address: '', lng: null, lat: null }
  else if (type === 'end') routeEnd.value = { name: '', address: '', lng: null, lat: null }
  else if (type === 'waypoint') removeWaypoint(index)
  renderRoutePlanning()
}

const addWaypoint = () => {
  if (routeWaypoints.value.length >= 10) {
    ElMessage.warning('最多支持添加 10 个途径点')
    return
  }
  const idx = routeWaypoints.value.length
  routeWaypoints.value.push({
    uid: Date.now() + Math.random(),
    name: '',
    address: '',
    lng: null,
    lat: null
  })
  setPickSlot(`waypoint_${idx}`)
}

const removeWaypoint = (index) => {
  routeWaypoints.value.splice(index, 1)
  renderRoutePlanning()
}

const moveWaypoint = (index, delta) => {
  const target = index + delta
  if (target < 0 || target >= routeWaypoints.value.length) return
  const item = routeWaypoints.value.splice(index, 1)[0]
  routeWaypoints.value.splice(target, 0, item)
  renderRoutePlanning()
}

const clearEntireRoute = () => {
  routeStart.value = { name: '', address: '', lng: null, lat: null }
  routeEnd.value = { name: '', address: '', lng: null, lat: null }
  routeWaypoints.value = []
  routeSummary.value = { distance: 0, duration: 0, distanceText: '', durationText: '' }
  routeCoordinates.value = []
  clearAllPathGraphics()
}

const formatDistance = (meters) => {
  if (!meters) return '0 米'
  if (meters < 1000) return `${meters} 米`
  return `${(meters / 1000).toFixed(1)} 公里`
}

const formatDuration = (seconds) => {
  if (!seconds) return '0 分钟'
  const mins = Math.ceil(seconds / 60)
  if (mins < 60) return `${mins} 分钟`
  const hours = Math.floor(mins / 60)
  const remMins = mins % 60
  return `${hours} 小时 ${remMins} 分钟`
}

const clearAllPathGraphics = () => {
  if (!map) return
  // 清理规划线路
  if (drivingService) drivingService.clear()
  if (ridingService) ridingService.clear()
  if (walkingService) walkingService.clear()
  if (currentRoutePolyline) {
    map.remove(currentRoutePolyline)
    currentRoutePolyline = null
  }
  // 清理规划标注点
  if (routeMarkerRefs.start) {
    map.remove(routeMarkerRefs.start)
    routeMarkerRefs.start = null
  }
  if (routeMarkerRefs.end) {
    map.remove(routeMarkerRefs.end)
    routeMarkerRefs.end = null
  }
  if (routeMarkerRefs.waypoints.length) {
    map.remove(routeMarkerRefs.waypoints)
    routeMarkerRefs.waypoints = []
  }
  // 清理自由折线
  if (polylineRef.value) {
    map.remove(polylineRef.value)
    polylineRef.value = null
  }
  if (polygonRef.value) {
    map.remove(polygonRef.value)
    polygonRef.value = null
  }
  if (freeMarkerList.value.length) {
    map.remove(freeMarkerList.value)
    freeMarkerList.value = []
  }
}

const createPinIcon = (text, type) => {
  return `
    <div class="route-pin-badge ${type}">
      <span class="pin-text">${text}</span>
    </div>
  `
}

const renderRoutePlanning = () => {
  if (!map || !window.AMap) return
  clearAllPathGraphics()
  const AMap = window.AMap

  const hasStart = routeStart.value.lng != null && routeStart.value.lat != null
  const hasEnd = routeEnd.value.lng != null && routeEnd.value.lat != null

  // 1. 渲染起点 Marker
  if (hasStart) {
    const startPos = [routeStart.value.lng, routeStart.value.lat]
    routeMarkerRefs.start = new AMap.Marker({
      position: startPos,
      content: createPinIcon('起', 'start'),
      offset: new AMap.Pixel(-16, -32),
      draggable: true
    })
    updateMarkerLabel(routeMarkerRefs.start, `起点：${routeStart.value.name || '已选点'}`, routeStart.value.address)
    routeMarkerRefs.start.on('dragend', (e) => {
      assignRoutePoint('start', { lng: Number(e.lnglat.lng), lat: Number(e.lnglat.lat) })
    })
    map.add(routeMarkerRefs.start)
  }

  // 2. 渲染途经点 Marker
  routeWaypoints.value.forEach((w, idx) => {
    if (w.lng != null && w.lat != null) {
      const pos = [w.lng, w.lat]
      const marker = new AMap.Marker({
        position: pos,
        content: createPinIcon(`途${idx + 1}`, 'waypoint'),
        offset: new AMap.Pixel(-16, -32),
        draggable: true
      })
      updateMarkerLabel(marker, `途径点 ${idx + 1}：${w.name || '已选点'}`, w.address)
      marker.on('dragend', (e) => {
        assignRoutePoint('waypoint', { lng: Number(e.lnglat.lng), lat: Number(e.lnglat.lat) }, idx)
      })
      map.add(marker)
      routeMarkerRefs.waypoints.push(marker)
    }
  })

  // 3. 渲染终点 Marker
  if (hasEnd) {
    const endPos = [routeEnd.value.lng, routeEnd.value.lat]
    routeMarkerRefs.end = new AMap.Marker({
      position: endPos,
      content: createPinIcon('终', 'end'),
      offset: new AMap.Pixel(-16, -32),
      draggable: true
    })
    updateMarkerLabel(routeMarkerRefs.end, `终点：${routeEnd.value.name || '已选点'}`, routeEnd.value.address)
    routeMarkerRefs.end.on('dragend', (e) => {
      assignRoutePoint('end', { lng: Number(e.lnglat.lng), lat: Number(e.lnglat.lat) })
    })
    map.add(routeMarkerRefs.end)
  }

  // 若起终点齐备，调用服务规划路线
  if (hasStart && hasEnd) {
    const origin = new AMap.LngLat(routeStart.value.lng, routeStart.value.lat)
    const destination = new AMap.LngLat(routeEnd.value.lng, routeEnd.value.lat)
    const waypoints = routeWaypoints.value
      .filter((w) => w.lng != null && w.lat != null)
      .map((w) => new AMap.LngLat(w.lng, w.lat))

    const service = routeTransport.value === 'riding'
      ? ridingService
      : routeTransport.value === 'walking'
        ? walkingService
        : drivingService

    if (!service) return

    const searchCallback = (status, result) => {
      if (status === 'complete' && result.routes && result.routes.length) {
        const route = result.routes[0]
        const dist = route.distance || 0
        const dur = route.time || 0
        routeSummary.value = {
          distance: dist,
          duration: dur,
          distanceText: formatDistance(dist),
          durationText: formatDuration(dur)
        }

        // 提取完整路线经纬度坐标
        const coords = []
        if (route.steps && route.steps.length) {
          route.steps.forEach((step) => {
            if (step.path && step.path.length) {
              step.path.forEach((pt) => coords.push({ lng: Number(pt.lng), lat: Number(pt.lat) }))
            }
          })
        }
        routeCoordinates.value = coords

        // 调整视野以容纳所有标记和路线
        const allMarkers = [routeMarkerRefs.start, ...routeMarkerRefs.waypoints, routeMarkerRefs.end].filter(Boolean)
        map.setFitView(allMarkers)
      } else {
        routeSummary.value = { distance: 0, duration: 0, distanceText: '', durationText: '' }
        ElMessage.warning('路线规划未找到合适路径，已展示直线参考')
        // 降级使用直线折线连接
        const fallbackPath = [
          [routeStart.value.lng, routeStart.value.lat],
          ...waypoints.map((p) => [p.getLng(), p.getLat()]),
          [routeEnd.value.lng, routeEnd.value.lat]
        ]
        currentRoutePolyline = new AMap.Polyline({
          path: fallbackPath,
          strokeColor: '#409EFF',
          strokeWeight: 5,
          strokeOpacity: 0.85,
          strokeDasharray: [10, 5],
          strokeStyle: 'dashed'
        })
        map.add(currentRoutePolyline)
        map.setFitView([currentRoutePolyline])
      }
    }

    if (routeTransport.value === 'riding' || routeTransport.value === 'walking') {
      service.search(origin, destination, searchCallback)
    } else {
      service.search(origin, destination, { waypoints }, searchCallback)
    }
  } else if (hasStart) {
    map.setCenter([routeStart.value.lng, routeStart.value.lat])
  } else if (hasEnd) {
    map.setCenter([routeEnd.value.lng, routeEnd.value.lat])
  }
}

const recalculateRoute = () => {
  renderRoutePlanning()
}

// ==========================================
// 3. 自由折线 / 围栏模式 (Path - Free)
// ==========================================
const renderFreePath = () => {
  if (!map || !window.AMap) return
  clearAllPathGraphics()
  const AMap = window.AMap
  if (!pathPoints.value.length) return

  freeMarkerList.value = pathPoints.value.map((point, index) => {
    const marker = new AMap.Marker({
      position: [point.lng, point.lat],
      draggable: true,
      title: `节点 ${index + 1}`
    })
    marker.on('dragend', (event) => {
      pathPoints.value[index] = {
        lng: Number(event.lnglat.lng),
        lat: Number(event.lnglat.lat)
      }
      renderFreePath()
    })
    return marker
  })
  map.add(freeMarkerList.value)

  const path = pathPoints.value.map((point) => [point.lng, point.lat])
  if (isPolygon.value && path.length >= 3) {
    polygonRef.value = new AMap.Polygon({
      path,
      strokeColor: '#409EFF',
      strokeWeight: 3,
      fillColor: '#409EFF',
      fillOpacity: 0.25
    })
    map.add(polygonRef.value)
    map.setFitView([polygonRef.value, ...freeMarkerList.value])
  } else if (path.length >= 2) {
    polylineRef.value = new AMap.Polyline({
      path,
      strokeColor: '#67C23A',
      strokeWeight: 4
    })
    map.add(polylineRef.value)
    map.setFitView([polylineRef.value, ...freeMarkerList.value])
  } else {
    map.setCenter(path[0])
  }
}

const removePathPoint = (index) => {
  pathPoints.value.splice(index, 1)
  renderFreePath()
}

const clearPath = () => {
  pathPoints.value = []
  clearAllPathGraphics()
}

const snapToRoad = () => {
  if (!drivingService || pathPoints.value.length < 2) {
    ElMessage.warning('至少需要两个路径点才能贴路纠偏')
    return
  }
  const AMap = window.AMap
  const points = pathPoints.value.map((item) => new AMap.LngLat(item.lng, item.lat))
  const origin = points[0]
  const destination = points[points.length - 1]
  const waypoints = points.slice(1, -1)

  drivingService.search(origin, destination, { waypoints }, (status, result) => {
    if (status !== 'complete' || !result?.routes?.[0]?.steps?.length) {
      ElMessage.warning('路径贴路纠偏失败')
      return
    }
    const newCoords = []
    result.routes[0].steps.forEach((step) => {
      if (step.path) step.path.forEach((pt) => newCoords.push({ lng: Number(pt.lng), lat: Number(pt.lat) }))
    })
    if (newCoords.length) {
      pathPoints.value = newCoords
      renderFreePath()
      ElMessage.success('路径纠偏成功')
    }
  })
}

// ==========================================
// 4. 行政区划模式 (Area)
// ==========================================
const prepareAreaMode = () => {
  clearDistrictOverlays()
  restoreAreaToMap()
  clickListener = (event) => {
    const point = `${event.lnglat.lng},${event.lnglat.lat}`
    if (!geocoder) return
    geocoder.getAddress(point, (status, result) => {
      if (status === 'complete' && result?.regeocode?.addressComponent?.adcode) {
        const adcode = result.regeocode.addressComponent.adcode
        drawDistrictBoundary(adcode)
      }
    })
  }
  map.on('click', clickListener)
}

const clearDistrictOverlays = () => {
  if (!map || !districtOverlays.value.length) return
  map.remove(districtOverlays.value)
  districtOverlays.value = []
}

const drawDistrictBoundary = (adcodeOrName) => {
  if (!districtSearch || !map || !window.AMap) return
  districtSearch.search(adcodeOrName, (status, result) => {
    if (status !== 'complete' || !result?.districtList?.length) {
      ElMessage.warning('未找到行政区边界')
      return
    }
    clearDistrictOverlays()
    const AMap = window.AMap
    const district = result.districtList[0]
    const boundaries = district.boundaries || []
    boundaries.forEach((boundary) => {
      const polygon = new AMap.Polygon({
        path: boundary,
        strokeWeight: 2,
        strokeColor: '#F56C6C',
        fillColor: '#F56C6C',
        fillOpacity: 0.18
      })
      districtOverlays.value.push(polygon)
    })
    if (districtOverlays.value.length) {
      map.add(districtOverlays.value)
      map.setFitView(districtOverlays.value)
    }
    selectedAdcode.value = district.adcode || String(adcodeOrName)
    selectedAddress.value = `${district.name || ''} (${selectedAdcode.value})`
    displayText.value = selectedAddress.value
  })
}

const restoreAreaToMap = () => {
  if (!selectedAdcode.value) return
  drawDistrictBoundary(selectedAdcode.value)
}

const searchDistrict = () => {
  if (!searchKeyword.value) return
  drawDistrictBoundary(searchKeyword.value.trim())
}

// ==========================================
// 5. 确认提交与输出格式化
// ==========================================
const formatPointOutput = (point) => {
  if (!point) return ''
  const baseObj = {
    lng: point.lng,
    lat: point.lat,
    name: selectedLocationName.value || '',
    address: selectedAddress.value || ''
  }
  if (props.valueFormat === 'object') return baseObj
  if (props.valueFormat === 'string') return `${point.lng},${point.lat}`
  if (typeof props.modelValue === 'string') return `${point.lng},${point.lat}`
  if (typeof props.modelValue === 'object' && !Array.isArray(props.modelValue)) return baseObj
  return `${point.lng},${point.lat}`
}

const confirmSelection = () => {
  if (props.mode === 'picker') {
    if (!pointValue.value) {
      ElMessage.warning('请先在地图上选择目标位置')
      return
    }
    const val = formatPointOutput(pointValue.value)
    displayText.value = getDisplayAddress(selectedLocationName.value, selectedAddress.value) || '已选位置'
    emit('update:modelValue', val)
    emit('change', {
      value: val,
      lng: pointValue.value.lng,
      lat: pointValue.value.lat,
      name: selectedLocationName.value,
      address: selectedAddress.value
    })
  } else if (props.mode === 'path') {
    if (pathSubMode.value === 'route') {
      if (routeStart.value.lng == null || routeEnd.value.lng == null) {
        ElMessage.warning('请至少指定路线的起点和终点')
        return
      }
      const routeData = {
        mode: 'route',
        transport: routeTransport.value,
        start: { ...routeStart.value },
        end: { ...routeEnd.value },
        waypoints: routeWaypoints.value.map((w) => ({ name: w.name, address: w.address, lng: w.lng, lat: w.lat })),
        distance: routeSummary.value.distance,
        duration: routeSummary.value.duration,
        distanceText: routeSummary.value.distanceText,
        durationText: routeSummary.value.durationText,
        polyline: routeCoordinates.value
      }

      displayText.value = `${routeStart.value.name || '起点'} ➔ ${routeEnd.value.name || '终点'}${routeSummary.value.distanceText ? ' (' + routeSummary.value.distanceText + ')' : ''}`

      // 兼容 Array 类型的传入，字符串类型时统一转为 JSON 字符串
      let emitVal = routeData
      if (Array.isArray(props.modelValue)) {
        emitVal = [
          { type: 'start', ...routeStart.value },
          ...routeWaypoints.value.map((w) => ({ type: 'waypoint', ...w })),
          { type: 'end', ...routeEnd.value }
        ]
      } else if (typeof props.modelValue === 'string' || props.valueFormat === 'string' || !props.modelValue) {
        emitVal = JSON.stringify(routeData)
      }
      emit('update:modelValue', emitVal)
      emit('change', routeData)
    } else {
      if (!pathPoints.value.length) {
        ElMessage.warning('请先绘制路径节点')
        return
      }
      const val = pathPoints.value.map((item) => ({ lng: item.lng, lat: item.lat }))
      displayText.value = `已选 ${val.length} 个路径点`
      let emitVal = val
      if (typeof props.modelValue === 'string' || props.valueFormat === 'string') {
        emitVal = JSON.stringify(val)
      }
      emit('update:modelValue', emitVal)
      emit('change', val)
    }
  } else {
    if (!selectedAdcode.value) {
      ElMessage.warning('请先选择行政区')
      return
    }
    emit('update:modelValue', selectedAdcode.value)
    emit('change', selectedAdcode.value)
  }
  visible.value = false
}

onBeforeUnmount(() => {
  clearMapEvent()
  clearAllPathGraphics()
  if (map) {
    map.destroy()
    map = null
  }
})
</script>

<style scoped>
.map-select {
  width: 100%;
}

.picker-panel,
.path-panel,
.area-panel {
  margin-bottom: 12px;
}

.search-bar {
  display: flex;
  gap: 10px;
  align-items: center;
}

/* 选点信息卡片 */
.location-info-card {
  margin-top: 10px;
  background: #f8f9fa;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  padding: 10px 14px;
  display: flex;
  align-items: center;
  gap: 12px;
  transition: all 0.25s ease;
}

.location-info-card.active {
  background: #ecf5ff;
  border-color: #b3d8ff;
}

.info-icon {
  flex-shrink: 0;
}

.info-body {
  flex: 1;
  min-width: 0;
}

.info-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 4px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.info-title .name {
  color: #409EFF;
}

.info-title .address-text {
  color: #303133;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.4;
  word-break: break-all;
}

.info-coords-row {
  margin-top: 4px;
}

.info-sub {
  font-size: 12px;
  color: #606266;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.coords-badge {
  background: #e9e9eb;
  color: #909399;
  padding: 2px 6px;
  border-radius: 4px;
  font-family: monospace;
}

.location-info-card.active .coords-badge {
  background: #d9ecff;
  color: #409EFF;
}

.info-actions {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex-shrink: 0;
}

/* 路径模式面板 */
.path-header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 10px;
  padding-bottom: 8px;
  border-bottom: 1px dashed #e4e7ed;
}

.route-transport-select {
  display: flex;
  align-items: center;
  gap: 6px;
}

.sub-label {
  font-size: 13px;
  color: #606266;
}

.route-controls-card {
  background: #fdfdfd;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  padding: 10px 12px;
}

.route-points-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.point-input-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.point-badge {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: bold;
  color: #fff;
  flex-shrink: 0;
}

.point-badge.start {
  background-color: #67C23A;
}

.point-badge.waypoint {
  background-color: #409EFF;
  font-size: 11px;
}

.point-badge.end {
  background-color: #F56C6C;
}

.coord-tag {
  font-size: 11px;
  font-family: monospace;
  background: #f4f4f5;
  color: #909399;
  padding: 4px 6px;
  border-radius: 4px;
  white-space: nowrap;
}

.waypoint-actions {
  display: flex;
  gap: 2px;
  flex-shrink: 0;
}

.route-toolbar-bottom {
  margin-top: 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
}

.route-hint-text {
  font-size: 12px;
  color: #909399;
}

.free-path-info {
  background: #f8f9fa;
  padding: 8px 12px;
  border-radius: 4px;
  margin-bottom: 8px;
}

.path-points {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}

.path-count-label {
  font-size: 13px;
  color: #606266;
}

.empty-path-hint {
  font-size: 12px;
  color: #909399;
}

/* 地图容器与提示横幅 */
.map-wrapper {
  position: relative;
  border-radius: 6px;
  overflow: hidden;
  border: 1px solid #dcdfe6;
}

.amap-container {
  width: 100%;
}

.pick-slot-banner {
  position: absolute;
  top: 10px;
  left: 50%;
  transform: translateX(-50%);
  background: rgba(48, 49, 51, 0.88);
  color: #fff;
  padding: 6px 16px;
  border-radius: 20px;
  font-size: 13px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.2);
  z-index: 999;
  pointer-events: none;
}

.slot-target {
  color: #409EFF;
  font-weight: bold;
}

.dialog-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.footer-status-text {
  font-size: 13px;
  color: #606266;
}
</style>

<!-- 全局覆盖高德地图 Marker Label 与 自定义 Pin 样式 -->
<style>
.amap-marker-label {
  border: none !important;
  background-color: transparent !important;
  padding: 0 !important;
}

.custom-marker-label {
  background: rgba(255, 255, 255, 0.96);
  padding: 4px 10px;
  border-radius: 5px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.18);
  border: 1px solid #ebeef5;
  white-space: nowrap;
  pointer-events: none;
  text-align: center;
}

.custom-marker-label .label-name {
  font-weight: 600;
  font-size: 13px;
  color: #1f2f3d;
}

.custom-marker-label .label-addr {
  font-size: 11px;
  color: #909399;
  max-width: 220px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-top: 2px;
}

.route-pin-badge {
  width: 30px;
  height: 30px;
  border-radius: 50% 50% 50% 0;
  transform: rotate(-45deg);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.3);
  border: 2px solid #fff;
}

.route-pin-badge.start {
  background-color: #67C23A;
}

.route-pin-badge.waypoint {
  background-color: #409EFF;
}

.route-pin-badge.end {
  background-color: #F56C6C;
}

.route-pin-badge .pin-text {
  transform: rotate(45deg);
  color: #fff;
  font-size: 11px;
  font-weight: bold;
}

/* 路线模式右键快捷菜单 */
.map-context-menu {
  position: absolute;
  z-index: 1000;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 4px 18px rgba(0, 0, 0, 0.18), 0 0 0 1px rgba(0, 0, 0, 0.06);
  padding: 6px 0;
  min-width: 160px;
  font-size: 13px;
  color: #303133;
  user-select: none;
  animation: contextMenuFadeIn 0.15s ease-out;
}

@keyframes contextMenuFadeIn {
  from {
    opacity: 0;
    transform: scale(0.92);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

.context-menu-title {
  padding: 4px 14px 6px;
  font-size: 11px;
  color: #909399;
  border-bottom: 1px solid #f0f2f5;
  margin-bottom: 4px;
}

.context-menu-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 14px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.context-menu-item:hover {
  background-color: #ecf5ff;
  color: #409eff;
}

.menu-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  font-size: 11px;
  font-weight: bold;
  color: #fff;
  flex-shrink: 0;
}

.menu-icon.start-icon {
  background: #67c23a;
}

.menu-icon.waypoint-icon {
  background: #e6a23c;
}

.menu-icon.end-icon {
  background: #f56c6c;
}

.menu-icon.pick-icon {
  background: #409eff;
  font-size: 13px;
}

.menu-icon.confirm-icon {
  background: #67c23a;
  font-size: 13px;
}

.context-menu-item.confirm-item {
  color: #67c23a;
  border-top: 1px dashed #ebeef5;
  margin-top: 2px;
}

.context-menu-item.confirm-item:hover {
  background-color: #f0f9eb;
  color: #529b2e;
}

.menu-text {
  font-size: 13px;
  font-weight: 500;
}

/* 弹窗顶部操作提示条 */
.map-dialog-hint-banner {
  display: flex;
  align-items: center;
  gap: 8px;
  background-color: #edf5ff;
  border: 1px solid #d9ecff;
  border-radius: 6px;
  padding: 8px 14px;
  margin-bottom: 12px;
  font-size: 13px;
  color: #409eff;
  line-height: 1.5;
}

.map-dialog-hint-banner.route-hint {
  background-color: #fdf6ec;
  border-color: #faecd8;
  color: #e6a23c;
}

.map-dialog-hint-banner strong {
  color: #303133;
}

.map-dialog-hint-banner .hint-icon {
  font-size: 15px;
  flex-shrink: 0;
}

/* 地图悬浮小胶囊提示 */
.map-floating-tip {
  position: absolute;
  top: 12px;
  right: 14px;
  z-index: 999;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(4px);
  border: 1px solid rgba(64, 158, 255, 0.3);
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.08);
  border-radius: 20px;
  padding: 5px 14px;
  font-size: 12px;
  color: #303133;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  pointer-events: none;
  user-select: none;
}

.pulse-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #409eff;
  display: inline-block;
  box-shadow: 0 0 0 0 rgba(64, 158, 255, 0.7);
  animation: pulseDot 2s infinite;
}

@keyframes pulseDot {
  0% {
    transform: scale(0.95);
    box-shadow: 0 0 0 0 rgba(64, 158, 255, 0.7);
  }
  70% {
    transform: scale(1);
    box-shadow: 0 0 0 6px rgba(64, 158, 255, 0);
  }
  100% {
    transform: scale(0.95);
    box-shadow: 0 0 0 0 rgba(64, 158, 255, 0);
  }
}
</style>
