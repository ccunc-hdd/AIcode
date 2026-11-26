<template>
  <div class="lc-l7-heatmap-wrapper" :style="{ height: height }">
    <div class="l7-map-top-bar" v-if="title || showToolbar">
      <div class="bar-title">{{ title }}</div>
      <div class="bar-extra">
        <el-tag size="small" type="warning" effect="dark">L7 空间热力密度</el-tag>
      </div>
    </div>
    <div :id="containerId" class="l7-container" v-loading="loading"></div>
  </div>
</template>

<script setup name="LcL7Heatmap">
import { ref, onMounted, onBeforeUnmount, watch, computed } from 'vue'
import { Scene, HeatmapLayer } from '@antv/l7'
import { GaodeMap } from '@antv/l7-maps'
import { fetchMapConfig } from '@/utils/mapConfig'
import request from '@/utils/request'

const props = defineProps({
  /** 热力点位数据：[{ lng, lat, count }] */
  data: {
    type: Array,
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
    default: '城市空间订单与业务热力密度图'
  },
  showToolbar: {
    type: Boolean,
    default: true
  }
})

const containerId = `l7-heatmap-${Math.random().toString(36).substring(2, 9)}`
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
        pitch: 20,
        center: [116.397428, 39.90923],
        zoom: 10.5,
        style: 'dark',
        token: amapKey
      })
    })

    scene.on('loaded', () => {
      renderLayers()
      loading.value = false
    })
  } catch (err) {
    console.warn('[LcL7Heatmap] init failed:', err)
    loading.value = false
  }
}

const renderLayers = () => {
  if (!scene) return
  const points = Array.isArray(activeData.value) ? activeData.value : []

  const heatmapLayer = new HeatmapLayer({})
    .source(points, {
      parser: {
        type: 'json',
        x: 'lng',
        y: 'lat'
      }
    })
    .shape('heatmap')
    .size('count', [0, 1.0])
    .style({
      intensity: 3,
      radius: 35,
      opacity: 0.88,
      rampColors: {
        colors: [
          'rgba(33,102,172,0)',
          'rgb(103,169,207)',
          'rgb(209,229,240)',
          'rgb(253,219,199)',
          'rgb(239,138,98)',
          'rgb(178,24,43)'
        ],
        positions: [0, 0.2, 0.4, 0.6, 0.8, 1.0]
      }
    })

  scene.addLayer(heatmapLayer)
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
    if (Array.isArray(payload)) {
      remoteData.value = payload.map((row) => ({
        lng: Number(row.lng ?? row.longitude ?? 0),
        lat: Number(row.lat ?? row.latitude ?? 0),
        count: Number(row.count ?? row.value ?? row.val ?? 1)
      }))
      if (scene) {
        renderLayers()
      }
    }
  } catch (err) {
    console.warn('[LcL7Heatmap] fetch failed:', err)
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

// 默认演示数据：北京各区商圈热度分布
const defaultSampleData = [
  { lng: 116.3974, lat: 39.9092, count: 95 },
  { lng: 116.4174, lat: 39.9192, count: 88 },
  { lng: 116.3874, lat: 39.9292, count: 76 },
  { lng: 116.4674, lat: 39.9142, count: 120 }, // 国贸CBD
  { lng: 116.4714, lat: 39.9182, count: 110 },
  { lng: 116.4614, lat: 39.9102, count: 105 },
  { lng: 116.3104, lat: 39.9822, count: 135 }, // 中关村
  { lng: 116.3154, lat: 39.9862, count: 128 },
  { lng: 116.3054, lat: 39.9782, count: 115 },
  { lng: 116.4864, lat: 39.9982, count: 125 }, // 望京
  { lng: 116.4914, lat: 40.0022, count: 118 },
  { lng: 116.4814, lat: 39.9942, count: 108 },
  { lng: 116.3724, lat: 39.8652, count: 90 },  // 北京南站
  { lng: 116.3214, lat: 39.8952, count: 85 }   // 北京西站
]
</script>

<style scoped>
.lc-l7-heatmap-wrapper {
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
