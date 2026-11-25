<template>
  <div class="lc-map-cell" :class="{ 'is-map': parsed.isMap }">
    <!-- 1. 路线规划模式 (Route) -->
    <template v-if="parsed.isMap && parsed.type === 'route'">
      <el-popover
        placement="top"
        :width="360"
        trigger="hover"
        popper-class="lc-map-cell-popover"
      >
        <template #reference>
          <div class="map-cell-badge route-badge" @click.stop="openPreviewDialog">
            <el-icon class="badge-icon"><Guide /></el-icon>
            <span class="route-names">
              <span class="start-txt" :title="parsed.route.start.name">{{ parsed.route.start.name }}</span>
              <span class="arrow-txt">➔</span>
              <span class="end-txt" :title="parsed.route.end.name">{{ parsed.route.end.name }}</span>
            </span>
            <span v-if="parsed.route.distanceText" class="distance-badge">{{ parsed.route.distanceText }}</span>
            <el-tag
              v-if="parsed.route.waypoints.length"
              size="small"
              type="warning"
              effect="plain"
              class="waypoint-count-tag"
            >
              +{{ parsed.route.waypoints.length }}
            </el-tag>
          </div>
        </template>

        <!-- 悬浮路线明细卡片 -->
        <div class="route-popover-content">
          <div class="popover-header">
            <div class="header-left">
              <el-icon color="#67C23A"><Guide /></el-icon>
              <span class="header-title">路线规划详情</span>
            </div>
            <el-tag size="small" type="success" effect="light">{{ parsed.route.transportLabel }}</el-tag>
          </div>

          <div class="route-steps-mini">
            <div class="mini-step-item start">
              <div class="step-dot start-dot">起</div>
              <div class="step-info">
                <div class="step-name">{{ parsed.route.start.name }}</div>
                <div v-if="parsed.route.start.address" class="step-addr">{{ parsed.route.start.address }}</div>
              </div>
            </div>

            <div
              v-for="(wp, idx) in parsed.route.waypoints"
              :key="idx"
              class="mini-step-item waypoint"
            >
              <div class="step-dot wp-dot">{{ idx + 1 }}</div>
              <div class="step-info">
                <div class="step-name">{{ wp.name || `途经点 ${idx + 1}` }}</div>
                <div v-if="wp.address" class="step-addr">{{ wp.address }}</div>
              </div>
            </div>

            <div class="mini-step-item end">
              <div class="step-dot end-dot">终</div>
              <div class="step-info">
                <div class="step-name">{{ parsed.route.end.name }}</div>
                <div v-if="parsed.route.end.address" class="step-addr">{{ parsed.route.end.address }}</div>
              </div>
            </div>
          </div>

          <div class="popover-metrics">
            <span v-if="parsed.route.distanceText" class="metric-item">
              <span class="metric-lbl">里程：</span>
              <strong class="metric-val">{{ parsed.route.distanceText }}</strong>
            </span>
            <span v-if="parsed.route.durationText" class="metric-item">
              <span class="metric-lbl">预估用时：</span>
              <strong class="metric-val">{{ parsed.route.durationText }}</strong>
            </span>
          </div>

          <div class="popover-action">
            <el-button size="small" type="primary" plain class="full-btn" @click="openPreviewDialog">
              在完整地图中查看
            </el-button>
          </div>
        </div>
      </el-popover>
    </template>

    <!-- 2. 单点定位模式 (Point / Coords) -->
    <template v-else-if="parsed.isMap && (parsed.type === 'point' || parsed.type === 'coords')">
      <el-popover
        placement="top"
        :width="320"
        trigger="hover"
        popper-class="lc-map-cell-popover"
      >
        <template #reference>
          <div class="map-cell-badge point-badge" @click.stop="openPreviewDialog">
            <el-icon class="badge-icon"><Location /></el-icon>
            <span class="point-txt" :title="parsed.displayText">{{ parsed.displayText.replace(/^📍\s*/, '') }}</span>
          </div>
        </template>

        <!-- 悬浮选点明细卡片 -->
        <div class="point-popover-content">
          <div class="popover-header">
            <div class="header-left">
              <el-icon color="#409EFF"><Location /></el-icon>
              <span class="header-title">位置详情</span>
            </div>
          </div>
          <div class="point-details">
            <div v-if="parsed.point.name" class="detail-line">
              <span class="d-lbl">地点：</span>
              <span class="d-val">{{ parsed.point.name }}</span>
            </div>
            <div v-if="parsed.point.address" class="detail-line">
              <span class="d-lbl">地址：</span>
              <span class="d-val">{{ parsed.point.address }}</span>
            </div>
            <div v-if="parsed.point.lng != null" class="detail-line">
              <span class="d-lbl">坐标：</span>
              <span class="d-val code">{{ parsed.point.lng.toFixed(6) }}, {{ parsed.point.lat.toFixed(6) }}</span>
            </div>
          </div>
          <div class="popover-action">
            <el-button size="small" type="primary" plain class="full-btn" @click="openPreviewDialog">
              在完整地图中查看
            </el-button>
          </div>
        </div>
      </el-popover>
    </template>

    <!-- 3. 自由折线 / 围栏模式 (Path / Polygon) -->
    <template v-else-if="parsed.isMap && (parsed.type === 'path' || parsed.type === 'polygon')">
      <div class="map-cell-badge path-badge" @click.stop="openPreviewDialog">
        <el-icon class="badge-icon"><Share /></el-icon>
        <span class="path-txt">{{ parsed.displayText }}</span>
      </div>
    </template>

    <!-- 4. 普通非地图数据或空值 -->
    <template v-else>
      <span class="plain-cell-val">{{ displayFallback }}</span>
    </template>

    <!-- 地图查看弹窗 -->
    <el-dialog
      v-model="previewVisible"
      :title="previewTitle"
      width="920px"
      append-to-body
      destroy-on-close
      class="lc-map-cell-dialog"
      top="8vh"
    >
      <div class="dialog-map-wrap" v-loading="mapLoading">
        <div :id="mapDomId" class="cell-preview-map-container"></div>
        <div v-if="mapError" class="map-error-overlay">
          <el-alert :title="mapError" type="warning" show-icon :closable="false" />
        </div>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <div class="footer-desc">
            <span v-if="parsed.type === 'route'">
              🚩 {{ parsed.route.start.name }} ➔ 🏁 {{ parsed.route.end.name }}
              <template v-if="parsed.route.distanceText">（约 {{ parsed.route.distanceText }} / {{ parsed.route.durationText }}）</template>
            </span>
            <span v-else-if="parsed.type === 'point'">
              📍 {{ parsed.point.address || parsed.point.name }} ({{ parsed.point.lng?.toFixed(6) }}, {{ parsed.point.lat?.toFixed(6) }})
            </span>
          </div>
          <el-button type="primary" @click="previewVisible = false">关闭</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { Guide, Location, Share } from '@element-plus/icons-vue'
import { parseMapValue } from '@/utils/mapFormatter'
import { fetchMapConfig, loadMapSdk } from '@/utils/mapConfig'

const props = defineProps({
  value: {
    type: [String, Object, Array, Number],
    default: ''
  },
  fallback: {
    type: String,
    default: '-'
  }
})

const parsed = computed(() => parseMapValue(props.value))

const displayFallback = computed(() => {
  if (props.value === null || props.value === undefined || props.value === '') {
    return props.fallback
  }
  return typeof props.value === 'object' ? JSON.stringify(props.value) : String(props.value)
})

const previewVisible = ref(false)
const mapLoading = ref(false)
const mapError = ref('')
const mapDomId = `map-cell-preview-${Math.random().toString(36).substring(2, 9)}`
let mapInstance = null

const previewTitle = computed(() => {
  if (parsed.value.type === 'route') return '路线规划预览'
  if (parsed.value.type === 'point' || parsed.value.type === 'coords') return '位置坐标预览'
  if (parsed.value.type === 'polygon') return '电子围栏区域预览'
  if (parsed.value.type === 'path') return '折线路径预览'
  return '地图数据预览'
})

const openPreviewDialog = () => {
  if (!parsed.value.isMap) return
  previewVisible.value = true
  nextTick(() => {
    initPreviewMap()
  })
}

const initPreviewMap = async () => {
  mapLoading.value = true
  mapError.value = ''
  try {
    const config = await fetchMapConfig()
    const provider = config?.activeProvider || 'amap'
    if (provider !== 'amap') {
      mapError.value = '当前仅支持高德地图预览'
      mapLoading.value = false
      return
    }

    const AMap = await loadMapSdk('amap')
    const container = document.getElementById(mapDomId)
    if (!container) return

    if (mapInstance) {
      mapInstance.destroy()
      mapInstance = null
    }

    mapInstance = new AMap.Map(mapDomId, {
      zoom: 13,
      resizeEnable: true
    })

    const markers = []
    const type = parsed.value.type

    if (type === 'route') {
      const r = parsed.value.route
      // 1. 起点标记
      if (r.start && r.start.lng != null && r.start.lat != null) {
        const startMarker = new AMap.Marker({
          position: [r.start.lng, r.start.lat],
          title: `起点: ${r.start.name}`,
          label: {
            content: `<div style="background:#67C23A;color:#fff;padding:2px 8px;border-radius:12px;font-size:12px;box-shadow:0 2px 4px rgba(0,0,0,0.2);">起: ${r.start.name}</div>`,
            direction: 'top',
            offset: new AMap.Pixel(0, -6)
          }
        })
        markers.push(startMarker)
      }

      // 2. 途经点标记
      if (Array.isArray(r.waypoints)) {
        r.waypoints.forEach((wp, idx) => {
          if (wp.lng != null && wp.lat != null) {
            const wpMarker = new AMap.Marker({
              position: [wp.lng, wp.lat],
              title: `途经点 ${idx + 1}: ${wp.name}`,
              label: {
                content: `<div style="background:#E6A23C;color:#fff;padding:2px 6px;border-radius:12px;font-size:11px;">途${idx + 1}: ${wp.name}</div>`,
                direction: 'top',
                offset: new AMap.Pixel(0, -6)
              }
            })
            markers.push(wpMarker)
          }
        })
      }

      // 3. 终点标记
      if (r.end && r.end.lng != null && r.end.lat != null) {
        const endMarker = new AMap.Marker({
          position: [r.end.lng, r.end.lat],
          title: `终点: ${r.end.name}`,
          label: {
            content: `<div style="background:#F56C6C;color:#fff;padding:2px 8px;border-radius:12px;font-size:12px;box-shadow:0 2px 4px rgba(0,0,0,0.2);">终: ${r.end.name}</div>`,
            direction: 'top',
            offset: new AMap.Pixel(0, -6)
          }
        })
        markers.push(endMarker)
      }

      // 4. 路线折线
      if (Array.isArray(r.polyline) && r.polyline.length) {
        const pathCoords = r.polyline.map((p) => [p.lng, p.lat])
        const polyline = new AMap.Polyline({
          path: pathCoords,
          strokeColor: '#409EFF',
          strokeWeight: 6,
          strokeOpacity: 0.85,
          showDir: true
        })
        mapInstance.add(polyline)
      }

      if (markers.length) {
        mapInstance.add(markers)
        mapInstance.setFitView(markers, false, [60, 60, 60, 60])
      }
    } else if (type === 'point' || type === 'coords') {
      const p = parsed.value.point
      if (p.lng != null && p.lat != null) {
        const marker = new AMap.Marker({
          position: [p.lng, p.lat],
          title: p.name || p.address || '目标位置',
          label: {
            content: `<div style="background:#409EFF;color:#fff;padding:4px 10px;border-radius:12px;font-size:12px;box-shadow:0 2px 6px rgba(0,0,0,0.2);">📍 ${p.name || p.address || '目标位置'}</div>`,
            direction: 'top',
            offset: new AMap.Pixel(0, -6)
          }
        })
        mapInstance.add(marker)
        mapInstance.setCenter([p.lng, p.lat])
        mapInstance.setZoom(15)
      }
    } else if (type === 'path' || type === 'polygon') {
      const pts = parsed.value.path?.points || []
      const pathCoords = pts.map((pt) => [pt.lng || pt[0], pt.lat || pt[1]])
      if (type === 'polygon') {
        const polygon = new AMap.Polygon({
          path: pathCoords,
          strokeColor: '#9C27B0',
          strokeWeight: 3,
          strokeOpacity: 0.9,
          fillColor: '#9C27B0',
          fillOpacity: 0.25
        })
        mapInstance.add(polygon)
      } else {
        const polyline = new AMap.Polyline({
          path: pathCoords,
          strokeColor: '#9C27B0',
          strokeWeight: 5,
          strokeOpacity: 0.9,
          showDir: true
        })
        mapInstance.add(polyline)
      }
      mapInstance.setFitView(null, false, [60, 60, 60, 60])
    }
  } catch (err) {
    console.warn('[LcMapCell] initPreviewMap warning:', err)
    mapError.value = err.message || '地图组件初始化异常'
  } finally {
    mapLoading.value = false
  }
}

watch(previewVisible, (val) => {
  if (!val && mapInstance) {
    mapInstance.destroy()
    mapInstance = null
  }
})

onBeforeUnmount(() => {
  if (mapInstance) {
    mapInstance.destroy()
    mapInstance = null
  }
})
</script>

<style scoped>
.lc-map-cell {
  display: inline-flex;
  align-items: center;
  max-width: 100%;
  font-size: 13px;
  line-height: 1.4;
}

.map-cell-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 3px 8px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
  font-size: 12px;
  max-width: 100%;
  box-sizing: border-box;
}

/* 路线风格 */
.route-badge {
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
  color: #166534;
}
.route-badge:hover {
  background: #dcfce7;
  border-color: #86efac;
  box-shadow: 0 2px 6px rgba(22, 101, 52, 0.12);
}
.route-badge .badge-icon {
  color: #16a34a;
  font-size: 14px;
}

.route-names {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.route-names .start-txt,
.route-names .end-txt {
  max-width: 110px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 500;
}
.route-names .arrow-txt {
  color: #86efac;
  font-size: 11px;
}

.distance-badge {
  background: #dcfce7;
  color: #15803d;
  padding: 1px 6px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
  white-space: nowrap;
}

.waypoint-count-tag {
  height: 18px;
  padding: 0 4px;
  line-height: 16px;
  font-size: 10px;
}

/* 选点风格 */
.point-badge {
  background: #eff6ff;
  border: 1px solid #bfdbfe;
  color: #1e40af;
}
.point-badge:hover {
  background: #dbeafe;
  border-color: #93c5fd;
  box-shadow: 0 2px 6px rgba(30, 64, 175, 0.12);
}
.point-badge .badge-icon {
  color: #2563eb;
  font-size: 14px;
}
.point-badge .point-txt {
  max-width: 220px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 500;
}

/* 路径风格 */
.path-badge {
  background: #faf5ff;
  border: 1px solid #e9d5ff;
  color: #6b21a8;
}
.path-badge:hover {
  background: #f3e8ff;
  border-color: #d8b4fe;
}
.path-badge .badge-icon {
  color: #9333ea;
  font-size: 14px;
}

.plain-cell-val {
  color: #606266;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 弹出悬浮卡片样式 */
.route-popover-content,
.point-popover-content {
  padding: 4px;
}

.popover-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid #f1f5f9;
}
.header-left {
  display: flex;
  align-items: center;
  gap: 6px;
}
.header-title {
  font-weight: 600;
  font-size: 13px;
  color: #1e293b;
}

.route-steps-mini {
  display: flex;
  flex-direction: column;
  gap: 8px;
  position: relative;
  margin-bottom: 12px;
}
.mini-step-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}
.step-dot {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  font-size: 10px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  flex-shrink: 0;
  margin-top: 1px;
}
.start-dot { background: #67c23a; }
.wp-dot { background: #e6a23c; }
.end-dot { background: #f56c6c; }

.step-info {
  flex: 1;
  min-width: 0;
}
.step-name {
  font-size: 12px;
  font-weight: 600;
  color: #334155;
  line-height: 1.3;
}
.step-addr {
  font-size: 11px;
  color: #64748b;
  line-height: 1.3;
  margin-top: 2px;
}

.popover-metrics {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 8px 10px;
  background: #f8fafc;
  border-radius: 6px;
  margin-bottom: 12px;
  font-size: 12px;
}
.metric-lbl { color: #64748b; }
.metric-val { color: #0f172a; }

.point-details {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 12px;
  margin-bottom: 12px;
}
.detail-line {
  display: flex;
  align-items: baseline;
  gap: 4px;
}
.d-lbl { color: #64748b; flex-shrink: 0; }
.d-val { color: #1e293b; word-break: break-all; }
.d-val.code { font-family: monospace; color: #0284c7; }

.full-btn {
  width: 100%;
}

/* 弹窗地图 */
.dialog-map-wrap {
  width: 100%;
  height: 520px;
  position: relative;
  border-radius: 6px;
  overflow: hidden;
  border: 1px solid #e2e8f0;
}
.cell-preview-map-container {
  width: 100%;
  height: 100%;
}
.map-error-overlay {
  position: absolute;
  top: 16px;
  left: 16px;
  right: 16px;
  z-index: 100;
}

.dialog-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
}
.footer-desc {
  font-size: 13px;
  color: #475569;
  font-weight: 500;
  text-align: left;
}
</style>
