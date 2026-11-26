<template>
  <div class="lc-l7-flyline-wrapper" :style="{ height: height }">
    <div class="l7-map-top-bar" v-if="title || showToolbar">
      <div class="bar-title">{{ title }}</div>
      <div class="bar-extra">
        <el-tag size="small" type="success" effect="dark">L7 地理飞线动效</el-tag>
      </div>
    </div>
    <div :id="containerId" class="l7-container" v-loading="loading"></div>
  </div>
</template>

<script setup name="LcL7Flyline">
import { ref, onMounted, onBeforeUnmount, watch, computed } from 'vue'
import { Scene, LineLayer, PointLayer } from '@antv/l7'
import { GaodeMap } from '@antv/l7-maps'
import { fetchMapConfig } from '@/utils/mapConfig'
import request from '@/utils/request'

const props = defineProps({
  /** 飞线数据：{ lines: [{ from: [lng,lat], to: [lng,lat], fromName, toName, value }], points: [{ lng, lat, name }] } */
  data: {
    type: Object,
    default: () => null
  },
  serviceCode: {
    type: String,
    default: ''
  },
  params: {
    type: Object,
    default: () => ({})
  },
  height: {
    type: String,
    default: '540px'
  },
  title: {
    type: String,
    default: '全国物流供应链干线调度飞线图'
  },
  showToolbar: {
    type: Boolean,
    default: true
  }
})

const containerId = `l7-flyline-${Math.random().toString(36).substring(2, 9)}`
const loading = ref(false)
const remoteData = ref(null)
let scene = null

const activeData = computed(() => {
  if (props.serviceCode && remoteData.value) {
    return remoteData.value
  }
  return props.data || defaultSampleData
})

const initMap = async () => {
  if (scene) {
    scene.destroy()
    scene = null
  }

  const container = document.getElementById(containerId)
  if (!container) return

  loading.value = true
  try {
    const config = await fetchMapConfig().catch(() => ({}))
    const amapKey = config?.amap?.key || '7bb06e408ecbbefea00ff96b1b51e9fe'

    scene = new Scene({
      id: containerId,
      map: new GaodeMap({
        pitch: 35,
        center: [116.397428, 38.0],
        zoom: 4.5,
        style: 'dark',
        token: amapKey
      })
    })

    scene.on('loaded', () => {
      renderLayers()
      loading.value = false
    })
  } catch (err) {
    console.warn('[LcL7Flyline] init failed:', err)
    loading.value = false
  }
}

const renderLayers = () => {
  if (!scene) return

  const raw = activeData.value
  const lines = (raw.lines || []).map(l => ({
    coord: [l.from, l.to],
    fromName: l.fromName,
    toName: l.toName,
    value: l.value || 1
  }))

  const points = (raw.points || []).map(p => ({
    lng: p.lng,
    lat: p.lat,
    name: p.name
  }))

  // 1. 弧线底色轨道
  const baseLine = new LineLayer({ blend: 'normal' })
    .source(lines, {
      parser: {
        type: 'json',
        coordinates: 'coord'
      }
    })
    .size(1.5)
    .shape('arc3d')
    .color('#0284c7')
    .style({
      opacity: 0.35
    })

  // 2. 动效流光飞线
  const flyLine = new LineLayer({ blend: 'normal' })
    .source(lines, {
      parser: {
        type: 'json',
        coordinates: 'coord'
      }
    })
    .size(2.5)
    .shape('arc3d')
    .color('#38bdf8')
    .animate({
      interval: 1.5,
      trailLength: 0.35,
      duration: 2.5
    })
    .style({
      opacity: 0.95
    })

  // 3. 起止点城市波纹圈
  const pointLayer = new PointLayer()
    .source(points, {
      parser: {
        type: 'json',
        x: 'lng',
        y: 'lat'
      }
    })
    .shape('circle')
    .size(8)
    .color('#38bdf8')
    .active(true)
    .style({
      opacity: 0.9,
      strokeWidth: 2,
      stroke: '#0284c7'
    })

  // 4. 起止点城市文字
  const textLayer = new PointLayer()
    .source(points, {
      parser: {
        type: 'json',
        x: 'lng',
        y: 'lat'
      }
    })
    .shape('name', 'text')
    .size(11)
    .color('#ffffff')
    .style({
      textAnchor: 'center',
      textOffset: [0, -18],
      spacing: 1,
      stroke: '#0f172a',
      strokeWidth: 2
    })

  scene.addLayer(baseLine)
  scene.addLayer(flyLine)
  scene.addLayer(pointLayer)
  scene.addLayer(textLayer)
}

const fetchDataService = async () => {
  if (!props.serviceCode) return
  loading.value = true
  try {
    const res = await request({
      url: `/api/lc/data-service/${props.serviceCode}`,
      method: 'post',
      data: props.params || {}
    })
    let payload = res?.data || res?.rows || res
    if (typeof payload === 'string') {
      try { payload = JSON.parse(payload) } catch (_) {}
    }
    if (payload && (payload.lines || payload.points)) {
      remoteData.value = payload
      if (scene) {
        renderLayers()
      }
    } else if (Array.isArray(payload) && payload.length > 0) {
      // 兼容扁平路线 SQL 记录列表
      const points = []
      const lines = []
      const pointMap = new Map()
      payload.forEach((row) => {
        const fName = row.from_name || row.fromName || '起点'
        const tName = row.to_name || row.toName || '终点'
        const fLng = Number(row.from_lng || row.fromLng)
        const fLat = Number(row.from_lat || row.fromLat)
        const tLng = Number(row.to_lng || row.toLng)
        const tLat = Number(row.to_lat || row.toLat)
        const val = Number(row.value || row.count || 50)
        if (fLng && fLat && tLng && tLat) {
          if (!pointMap.has(fName)) {
            pointMap.set(fName, { name: fName, lng: fLng, lat: fLat })
          }
          if (!pointMap.has(tName)) {
            pointMap.set(tName, { name: tName, lng: tLng, lat: tLat })
          }
          lines.push({
            fromName: fName,
            toName: tName,
            from: [fLng, fLat],
            to: [tLng, tLat],
            value: val
          })
        }
      })
      remoteData.value = { points: Array.from(pointMap.values()), lines }
      if (scene) {
        renderLayers()
      }
    }
  } catch (err) {
    console.warn('[LcL7Flyline] fetch failed:', err)
  } finally {
    loading.value = false
  }
}

watch(() => props.serviceCode, () => fetchDataService())
watch(() => props.params, () => fetchDataService(), { deep: true })

onMounted(() => {
  initMap()
})

onBeforeUnmount(() => {
  if (scene) {
    scene.destroy()
    scene = null
  }
})

// 默认演示数据：全国物资调度干线
const defaultSampleData = {
  points: [
    { name: '北京总部枢纽', lng: 116.4074, lat: 39.9042 },
    { name: '上海中心仓', lng: 121.4737, lat: 31.2304 },
    { name: '深圳湾集散中心', lng: 114.0579, lat: 22.5431 },
    { name: '成都西南基地', lng: 104.0668, lat: 30.5728 },
    { name: '西安丝路分拨中心', lng: 108.9402, lat: 34.3416 },
    { name: '武汉长江枢纽', lng: 114.3054, lat: 30.5928 }
  ],
  lines: [
    { fromName: '北京', toName: '上海', from: [116.4074, 39.9042], to: [121.4737, 31.2304], value: 120 },
    { fromName: '北京', toName: '深圳', from: [116.4074, 39.9042], to: [114.0579, 22.5431], value: 95 },
    { fromName: '北京', toName: '成都', from: [116.4074, 39.9042], to: [104.0668, 30.5728], value: 80 },
    { fromName: '北京', toName: '西安', from: [116.4074, 39.9042], to: [108.9402, 34.3416], value: 70 },
    { fromName: '武汉', toName: '上海', from: [114.3054, 30.5928], to: [121.4737, 31.2304], value: 85 },
    { fromName: '深圳', toName: '成都', from: [114.0579, 22.5431], to: [104.0668, 30.5728], value: 65 }
  ]
}
</script>

<style scoped>
.lc-l7-flyline-wrapper {
  width: 100%;
  position: relative;
  border-radius: 8px;
  overflow: hidden;
  background: #0f172a;
}
.l7-map-top-bar {
  position: absolute;
  top: 12px;
  left: 16px;
  right: 16px;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: space-between;
  pointer-events: none;
}
.bar-title {
  font-size: 14px;
  font-weight: 600;
  color: #f8fafc;
  background: rgba(15, 23, 42, 0.75);
  padding: 4px 12px;
  border-radius: 6px;
  backdrop-filter: blur(4px);
  border: 1px solid rgba(255, 255, 255, 0.1);
}
.bar-extra {
  pointer-events: auto;
}
.l7-container {
  width: 100%;
  height: 100%;
}
</style>
