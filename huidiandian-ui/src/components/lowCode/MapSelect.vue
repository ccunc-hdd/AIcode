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
      width="980px"
      append-to-body
      class="map-select-dialog"
    >
      <div class="map-toolbar">
        <template v-if="mode === 'picker'">
          <el-input
            v-model="searchKeyword"
            placeholder="输入地址/POI 进行定位"
            clearable
            @keyup.enter="searchPoi"
          >
            <template #append>
              <el-button @click="searchPoi">搜索</el-button>
            </template>
          </el-input>
          <el-input
            v-if="allowManualCoordinate"
            v-model="manualCoordinate"
            placeholder="手动输入坐标：lng,lat"
            clearable
            @blur="applyManualCoordinate"
          />
          <el-input v-model="selectedAddress" placeholder="点击地图后自动回填地址" readonly />
        </template>

        <template v-else-if="mode === 'path'">
          <div class="path-toolbar-row">
            <el-alert
              type="info"
              :closable="false"
              show-icon
              :title="pathHintText"
            />
            <el-switch
              v-model="isPolygon"
              active-text="区域模式(多边形)"
              inactive-text="路径模式(折线)"
            />
            <el-button
              v-if="enableRoadSnap"
              type="primary"
              plain
              @click="snapToRoad"
            >
              路径纠偏
            </el-button>
            <el-button @click="clearPath">清空路径</el-button>
          </div>
          <div class="path-points">
            <el-tag
              v-for="(point, index) in pathPoints"
              :key="`${point.lng}-${point.lat}-${index}`"
              closable
              @close="removePathPoint(index)"
            >
              {{ index + 1 }}. {{ point.lng.toFixed(6) }}, {{ point.lat.toFixed(6) }}
            </el-tag>
          </div>
        </template>

        <template v-else>
          <el-input
            v-model="searchKeyword"
            placeholder="输入行政区名称或 adcode"
            clearable
            @keyup.enter="searchDistrict"
          >
            <template #append>
              <el-button @click="searchDistrict">定位区划</el-button>
            </template>
          </el-input>
          <el-input v-model="selectedAddress" readonly placeholder="当前选中行政区信息" />
        </template>
      </div>

      <div :id="mapContainerId" class="amap-container" :style="{ height: mapHeight }"></div>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="visible = false">取消</el-button>
          <el-button type="primary" @click="confirmSelection">确定</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Location } from '@element-plus/icons-vue'
import { lazyAMapApiLoaderInstance } from '@vuemap/vue-amap'

/**
 * MapSelect 组件配置项说明（低代码平台可直接映射这些字段）：
 * - modelValue: 当前值
 *   - picker 模式：支持 { lng, lat } 或 "lng,lat"
 *   - path 模式：支持 Array<{ lng, lat }>
 *   - area 模式：支持行政区 adcode（string）
 * - mode: 组件模式
 *   - picker: 坐标拾取器（选点）
 *   - path: 路径/围栏设计器（选路径或区域）
 *   - area: 行政区划选择器（选 adcode）
 * - placeholder: 输入框占位文案
 * - amapKey: 高德地图 Key（不传时自动读取 window.__AMAP_KEY__ / window.AMAP_KEY）
 * - mapHeight: 地图容器高度，例如 "460px"
 * - allowManualCoordinate: picker 模式下是否允许手动输入坐标
 * - valueFormat: picker 模式输出格式
 *   - auto: 跟随传入类型（传入是 string 则输出 string，否则输出 object）
 *   - object: 强制输出 { lng, lat }
 *   - string: 强制输出 "lng,lat"
 * - enableRoadSnap: path 模式下是否启用“路径纠偏”按钮
 * - roadSnapMode: path 模式纠偏类型
 *   - driving: 驾车纠偏
 *   - riding: 骑行纠偏
 */
const props = defineProps({
  // v-model 值，格式随 mode 变化（见上方注释）
  modelValue: {
    type: [String, Object, Array],
    default: ''
  },
  // 组件工作模式：picker | path | area
  mode: {
    type: String,
    default: 'picker' // picker | path | area
  },
  // 输入框占位符文案
  placeholder: {
    type: String,
    default: '点击按钮选择'
  },
  // 高德地图 Key，优先级低于传参，高于 window 默认值
  amapKey: {
    type: String,
    default: ''
  },
  // 地图显示高度（字符串，带单位）
  mapHeight: {
    type: String,
    default: '460px'
  },
  // picker 模式：是否允许手动输入坐标
  allowManualCoordinate: {
    type: Boolean,
    default: true
  },
  // picker 输出格式：auto | object | string
  valueFormat: {
    type: String,
    default: 'auto' // auto | object | string
  },
  // path 模式：是否显示路径纠偏按钮
  enableRoadSnap: {
    type: Boolean,
    default: true
  },
  // 路径纠偏模式：driving | riding
  roadSnapMode: {
    type: String,
    default: 'driving' // driving | riding
  }
})

const emit = defineEmits(['update:modelValue', 'change'])

const visible = ref(false)
const displayText = ref('')
const selectedAddress = ref('')
const searchKeyword = ref('')
const manualCoordinate = ref('')

const pointValue = ref(null)
const pathPoints = ref([])
const selectedAdcode = ref('')
const districtOverlays = ref([])
const markerList = ref([])
const markerRef = ref(null)
const polylineRef = ref(null)
const polygonRef = ref(null)
const isPolygon = ref(false)

const mapContainerId = `amap-container-${Math.random().toString(36).slice(2, 10)}`

let map = null
let geocoder = null
let placeSearch = null
let districtSearch = null
let pathRouter = null
let clickListener = null

const actionLabel = computed(() => {
  if (props.mode === 'path') return '地图选路径'
  if (props.mode === 'area') return '地图选区划'
  return '地图选点'
})

const dialogTitle = computed(() => {
  if (props.mode === 'path') return '路径/围栏设计器'
  if (props.mode === 'area') return '行政区划联动选择'
  return '坐标拾取器'
})

const pathHintText = computed(() => {
  return isPolygon.value
    ? '请在地图依次点击绘制区域顶点，支持拖拽和删除节点。'
    : '请在地图依次点击绘制路径点，支持拖拽和删除节点。'
})

const parseCoordinateString = (value) => {
  if (!value || typeof value !== 'string') return null
  const segments = value.split(',').map((item) => Number(item.trim()))
  if (segments.length !== 2 || Number.isNaN(segments[0]) || Number.isNaN(segments[1])) return null
  return { lng: segments[0], lat: segments[1] }
}

const parsePointValue = (value) => {
  if (!value) return null
  if (typeof value === 'string') return parseCoordinateString(value)
  if (typeof value === 'object' && !Array.isArray(value) && value.lng !== undefined && value.lat !== undefined) {
    return { lng: Number(value.lng), lat: Number(value.lat) }
  }
  return null
}

const syncFromModel = (value) => {
  if (props.mode === 'picker') {
    const point = parsePointValue(value)
    pointValue.value = point
    manualCoordinate.value = point ? `${point.lng},${point.lat}` : ''
    displayText.value = point ? `${point.lng}, ${point.lat}` : ''
  } else if (props.mode === 'path') {
    pathPoints.value = Array.isArray(value)
      ? value
        .map((item) => ({
          lng: Number(item?.lng),
          lat: Number(item?.lat)
        }))
        .filter((item) => !Number.isNaN(item.lng) && !Number.isNaN(item.lat))
      : []
    displayText.value = pathPoints.value.length
      ? `已选 ${pathPoints.value.length} 个路径点`
      : ''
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

watch(
  () => props.mode,
  () => {
    if (map && visible.value) prepareMode()
  }
)

watch(
  () => isPolygon.value,
  () => {
    if (props.mode === 'path' && map && visible.value) renderPath()
  }
)

const openMap = async () => {
  visible.value = true
  await nextTick()
  await initMap()
}

const loadAmapSdk = async () => {
  if (window.AMap) return window.AMap

  // 优先复用 Vue-AMap 已初始化的 Loader，避免重复注入 SDK script
  if (lazyAMapApiLoaderInstance && typeof lazyAMapApiLoaderInstance.then === 'function') {
    await lazyAMapApiLoaderInstance
    if (window.AMap) return window.AMap
  }

  const key = props.amapKey || window.__AMAP_KEY__ || window.AMAP_KEY || ''
  if (!key) {
    throw new Error('未配置高德地图 Key，请通过 amapKey 传入或挂载到 window.__AMAP_KEY__')
  }

  return new Promise((resolve, reject) => {
    const existingScript = document.querySelector('script[src*="webapi.amap.com/maps"]')
    if (existingScript) {
      const onReady = () => {
        if (window.AMap) {
          resolve(window.AMap)
        } else {
          reject(new Error('高德地图 SDK 加载失败'))
        }
      }
      existingScript.addEventListener('load', onReady, { once: true })
      existingScript.addEventListener('error', () => reject(new Error('高德地图 SDK 加载失败')), { once: true })
      return
    }

    const script = document.createElement('script')
    script.src = `https://webapi.amap.com/maps?v=2.0&key=${key}&plugin=AMap.PlaceSearch,AMap.AutoComplete,AMap.Geocoder,AMap.DistrictSearch,AMap.Driving,AMap.Riding`
    script.async = true
    script.onload = () => resolve(window.AMap)
    script.onerror = () => reject(new Error('高德地图 SDK 加载失败'))
    document.head.appendChild(script)
  })
}

const initMap = async () => {
  if (map) {
    prepareMode()
    return
  }
  try {
    const AMap = await loadAmapSdk()
    map = new AMap.Map(mapContainerId, {
      zoom: 11,
      center: [116.397428, 39.90923]
    })
    geocoder = new AMap.Geocoder({})
    placeSearch = new AMap.PlaceSearch({ map })
    districtSearch = new AMap.DistrictSearch({
      extensions: 'all',
      subdistrict: 1
    })
    pathRouter = props.roadSnapMode === 'riding'
      ? new AMap.Riding({ map })
      : new AMap.Driving({ map })
    prepareMode()
  } catch (error) {
    console.log(error)
    ElMessage.error(error.message || '地图初始化失败')
  }
}

const clearMapEvent = () => {
  if (map && clickListener) {
    map.off('click', clickListener)
    clickListener = null
  }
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

const preparePickerMode = () => {
  restorePointToMap()
  clickListener = (event) => {
    const lng = Number(event.lnglat.lng)
    const lat = Number(event.lnglat.lat)
    pointValue.value = { lng, lat }
    manualCoordinate.value = `${lng},${lat}`
    placePointMarker(pointValue.value)
    reverseGeocode(pointValue.value)
  }
  map.on('click', clickListener)
}

const preparePathMode = () => {
  restorePathToMap()
  clickListener = (event) => {
    const point = {
      lng: Number(event.lnglat.lng),
      lat: Number(event.lnglat.lat)
    }
    pathPoints.value.push(point)
    renderPath()
  }
  map.on('click', clickListener)
}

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
      reverseGeocode(pointValue.value)
    })
    map.add(markerRef.value)
  } else {
    markerRef.value.setPosition([point.lng, point.lat])
  }
  map.setCenter([point.lng, point.lat])
}

const reverseGeocode = (point) => {
  if (!geocoder || !point) return
  geocoder.getAddress([point.lng, point.lat], (status, result) => {
    if (status === 'complete') {
      selectedAddress.value = result?.regeocode?.formattedAddress || `${point.lng},${point.lat}`
      displayText.value = `${selectedAddress.value} (${point.lng},${point.lat})`
    } else {
      selectedAddress.value = `${point.lng},${point.lat}`
      displayText.value = selectedAddress.value
    }
  })
}

const restorePointToMap = () => {
  if (!pointValue.value) return
  placePointMarker(pointValue.value)
  reverseGeocode(pointValue.value)
}

const searchPoi = () => {
  if (!searchKeyword.value || !placeSearch) return
  placeSearch.search(searchKeyword.value, (status, result) => {
    if (status !== 'complete' || !result?.poiList?.pois?.length) {
      ElMessage.warning('未搜索到匹配地点')
      return
    }
    const poi = result.poiList.pois[0]
    const point = {
      lng: Number(poi.location.lng),
      lat: Number(poi.location.lat)
    }
    pointValue.value = point
    manualCoordinate.value = `${point.lng},${point.lat}`
    selectedAddress.value = poi.address || poi.name || ''
    placePointMarker(point)
    reverseGeocode(point)
  })
}

const applyManualCoordinate = () => {
  const point = parseCoordinateString(manualCoordinate.value)
  if (!point) {
    if (manualCoordinate.value) ElMessage.warning('坐标格式错误，请输入 lng,lat')
    return
  }
  pointValue.value = point
  placePointMarker(point)
  reverseGeocode(point)
}

const clearPathOverlays = () => {
  if (polylineRef.value) {
    map.remove(polylineRef.value)
    polylineRef.value = null
  }
  if (polygonRef.value) {
    map.remove(polygonRef.value)
    polygonRef.value = null
  }
  if (markerList.value.length) {
    map.remove(markerList.value)
    markerList.value = []
  }
}

const renderPath = () => {
  if (!map || !window.AMap) return
  clearPathOverlays()
  const AMap = window.AMap
  if (!pathPoints.value.length) return

  markerList.value = pathPoints.value.map((point, index) => {
    const marker = new AMap.Marker({
      position: [point.lng, point.lat],
      draggable: true,
      title: `点 ${index + 1}`
    })
    marker.on('dragend', (event) => {
      pathPoints.value[index] = {
        lng: Number(event.lnglat.lng),
        lat: Number(event.lnglat.lat)
      }
      renderPath()
    })
    return marker
  })
  map.add(markerList.value)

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
    map.setFitView([polygonRef.value, ...markerList.value])
  } else if (path.length >= 2) {
    polylineRef.value = new AMap.Polyline({
      path,
      strokeColor: '#67C23A',
      strokeWeight: 4
    })
    map.add(polylineRef.value)
    map.setFitView([polylineRef.value, ...markerList.value])
  } else {
    map.setCenter(path[0])
  }
}

const restorePathToMap = () => {
  renderPath()
}

const removePathPoint = (index) => {
  pathPoints.value.splice(index, 1)
  renderPath()
}

const clearPath = () => {
  pathPoints.value = []
  clearPathOverlays()
}

const normalizeRoutePath = (routeResult) => {
  const route = routeResult?.routes?.[0]
  if (!route || !route.steps?.length) return null
  const newPath = []
  route.steps.forEach((step) => {
    if (!step.path?.length) return
    step.path.forEach((point) => {
      newPath.push({
        lng: Number(point.lng),
        lat: Number(point.lat)
      })
    })
  })
  return newPath.length ? newPath : null
}

const snapToRoad = () => {
  if (!pathRouter) return
  if (pathPoints.value.length < 2) {
    ElMessage.warning('至少需要两个路径点才能纠偏')
    return
  }
  const AMap = window.AMap
  const points = pathPoints.value.map((item) => new AMap.LngLat(item.lng, item.lat))
  const origin = points[0]
  const destination = points[points.length - 1]
  const waypoints = points.slice(1, -1)
  const callback = (status, result) => {
    if (status !== 'complete') {
      ElMessage.warning('路径纠偏失败，请尝试调整路径点')
      return
    }
    const normalized = normalizeRoutePath(result)
    if (!normalized) {
      ElMessage.warning('未获取到可用路网路径')
      return
    }
    pathPoints.value = normalized
    renderPath()
    ElMessage.success('路径纠偏完成')
  }

  if (props.roadSnapMode === 'riding') {
    pathRouter.search(origin, destination, callback)
  } else {
    pathRouter.search(origin, destination, { waypoints }, callback)
  }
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

const formatPointOutput = (point) => {
  if (!point) return ''
  if (props.valueFormat === 'object') return { lng: point.lng, lat: point.lat }
  if (props.valueFormat === 'string') return `${point.lng},${point.lat}`
  if (typeof props.modelValue === 'string') return `${point.lng},${point.lat}`
  return { lng: point.lng, lat: point.lat }
}

const confirmSelection = () => {
  if (props.mode === 'picker') {
    if (!pointValue.value) {
      ElMessage.warning('请先选择坐标点')
      return
    }
    const value = formatPointOutput(pointValue.value)
    emit('update:modelValue', value)
    emit('change', value)
  } else if (props.mode === 'path') {
    if (!pathPoints.value.length) {
      ElMessage.warning('请先绘制路径/区域')
      return
    }
    const value = pathPoints.value.map((item) => ({ lng: item.lng, lat: item.lat }))
    displayText.value = `已选 ${value.length} 个路径点`
    emit('update:modelValue', value)
    emit('change', value)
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

.map-toolbar {
  margin-bottom: 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.path-toolbar-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.path-points {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.amap-container {
  width: 100%;
  border-radius: 6px;
  overflow: hidden;
}
</style>
