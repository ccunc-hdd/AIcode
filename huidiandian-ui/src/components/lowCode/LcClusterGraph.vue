<template>
  <div class="lc-cluster-graph-container">
    <lc-graph
      ref="graphWrapperRef"
      :options="graphOptions"
      :data="computedGraphData"
      :height="height"
      :title="title"
      :loading="loading"
      @node:click="handleNodeClick"
      @edge:click="handleEdgeClick"
    >
      <template #toolbar-extra>
        <div class="cluster-legend">
          <span class="legend-item" v-for="g in groupLegend" :key="g.id">
            <span class="legend-dot" :style="{ background: g.color }"></span>
            <span class="legend-text">{{ g.label }}</span>
          </span>
        </div>
      </template>
    </lc-graph>
  </div>
</template>

<script setup name="LcClusterGraph">
import { ref, computed, watch, onMounted } from 'vue'
import LcGraph from './LcGraph.vue'
import request from '@/utils/request'

const props = defineProps({
  /** 图谱数据：{ nodes: [{ id, label, cluster, isCore }], edges: [{ source, target, label, percent }] } */
  data: {
    type: Object,
    default: () => null
  },
  /** 动态数据服务编码 */
  serviceCode: {
    type: String,
    default: ''
  },
  /** 请求参数 */
  params: {
    type: Object,
    default: () => ({})
  },
  /** 高度 */
  height: {
    type: String,
    default: '540px'
  },
  /** 标题 */
  title: {
    type: String,
    default: '集团企业股权穿透与实体聚类图谱'
  }
})

const emit = defineEmits(['node:click', 'edge:click'])

const graphWrapperRef = ref(null)
const loading = ref(false)
const remoteData = ref(null)

const activeData = computed(() => {
  if (props.serviceCode && remoteData.value) {
    return remoteData.value
  }
  return props.data || defaultSampleData
})

const CLUSTER_COLORS = {
  head: { bg: '#2563eb', stroke: '#1d4ed8', label: '集团总部/母公司' },
  finance: { bg: '#059669', stroke: '#047857', label: '金融/创投板块' },
  industry: { bg: '#d97706', stroke: '#b45309', label: '智能制造与实体' },
  technology: { bg: '#7c3aed', stroke: '#6d28d9', label: '云计算与软件研发' },
  overseas: { bg: '#db2777', stroke: '#be185d', label: '海外与跨境贸易' }
}

const groupLegend = computed(() => {
  return Object.keys(CLUSTER_COLORS).map(k => ({
    id: k,
    color: CLUSTER_COLORS[k].bg,
    label: CLUSTER_COLORS[k].label
  }))
})

const computedGraphData = computed(() => {
  const raw = activeData.value
  if (!raw || !raw.nodes) return { nodes: [], edges: [], combos: [] }

  const nodes = (raw.nodes || []).map((n) => {
    const cluster = n.cluster || 'head'
    const colorConf = CLUSTER_COLORS[cluster] || CLUSTER_COLORS.head
    const isCore = n.isCore || cluster === 'head'

    return {
      id: String(n.id),
      combo: cluster,
      data: n,
      style: {
        type: 'rect',
        size: isCore ? [140, 42] : [110, 34],
        fill: colorConf.bg,
        stroke: colorConf.stroke,
        lineWidth: isCore ? 3 : 1.5,
        radius: 6,
        labelText: n.label || n.name || n.id,
        labelPlacement: 'center',
        labelFontSize: isCore ? 12 : 11,
        labelFontWeight: isCore ? 600 : 500,
        labelFill: '#ffffff'
      }
    }
  })

  const edges = (raw.edges || []).map((e, idx) => {
    return {
      id: `e-${e.source}-${e.target}-${idx}`,
      source: String(e.source),
      target: String(e.target),
      data: e,
      style: {
        type: 'line',
        lineWidth: 1.5,
        stroke: '#94a3b8',
        endArrow: true,
        labelText: e.label || (e.percent ? `持股 ${e.percent}%` : ''),
        labelFontSize: 10,
        labelFill: '#475569',
        labelBackground: true,
        labelBackgroundFill: '#ffffff',
        labelBackgroundOpacity: 0.9,
        labelBackgroundRadius: 4,
        labelPadding: [2, 4]
      }
    }
  })

  // 聚类分组
  const combos = (raw.combos || Object.keys(CLUSTER_COLORS)).map(k => ({
    id: k,
    style: {
      type: 'rect',
      labelText: CLUSTER_COLORS[k]?.label || k,
      labelPlacement: 'top',
      labelFontSize: 12,
      labelFontWeight: 600,
      labelFill: CLUSTER_COLORS[k]?.stroke || '#64748b',
      fill: CLUSTER_COLORS[k]?.bg || '#f1f5f9',
      fillOpacity: 0.08,
      stroke: CLUSTER_COLORS[k]?.stroke || '#cbd5e1',
      strokeOpacity: 0.6,
      lineWidth: 1.5,
      lineDash: [4, 4],
      radius: 8,
      padding: [24, 20, 20, 20]
    }
  }))

  return { nodes, edges, combos }
})

const graphOptions = computed(() => ({
  autoFit: 'view',
  padding: [30, 30, 30, 30],
  layout: {
    type: 'combo-combined',
    comboPadding: 24,
    nodeSpacing: 30,
    outerLayout: {
      type: 'force',
      linkDistance: 120,
      nodeStrength: -300
    }
  },
  behaviors: [
    'drag-canvas',
    'zoom-canvas',
    'drag-element',
    'hover-activate'
  ],
  animation: true
}))

const handleNodeClick = (e) => {
  emit('node:click', e)
}

const handleEdgeClick = (e) => {
  emit('edge:click', e)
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
    if (payload && payload.nodes) {
      remoteData.value = payload
    } else if (Array.isArray(payload)) {
      const nodeMap = new Map()
      const edges = []
      payload.forEach((row, idx) => {
        const id = String(row.id || row.code || `node_${idx}`)
        const label = row.label || row.name || row.title || id
        const cluster = row.cluster || row.type || row.group || 'head'
        const isCore = row.isCore ?? (idx === 0)
        if (!nodeMap.has(id)) {
          nodeMap.set(id, { id, label, cluster, isCore })
        }
        const s = row.source || row.parent_id || row.parentId
        const t = row.target
        if (s && t) {
          edges.push({
            source: String(s),
            target: String(t),
            label: row.edge_label || row.relation || (row.percent ? `持股 ${row.percent}%` : ''),
            percent: row.percent
          })
        } else if (s && String(s) !== '0' && String(s) !== id) {
          edges.push({
            source: String(s),
            target: id,
            label: row.edge_label || (row.percent ? `持股 ${row.percent}%` : '控股'),
            percent: row.percent
          })
        }
      })
      remoteData.value = { nodes: Array.from(nodeMap.values()), edges }
    }
  } catch (err) {
    console.warn('[LcClusterGraph] fetch failed:', err)
  } finally {
    loading.value = false
  }
}

watch(() => props.serviceCode, () => fetchDataService())
watch(() => props.params, () => fetchDataService(), { deep: true })

onMounted(() => {
  if (props.serviceCode) {
    fetchDataService()
  }
})

// 默认演示数据：某控股集团的 5 大业务板块与股权穿透
const defaultSampleData = {
  nodes: [
    { id: '1', label: '惠点点集团控股', cluster: 'head', isCore: true },
    { id: '2', label: '惠点点金控投资', cluster: 'finance' },
    { id: '3', label: '未来产业投资基金', cluster: 'finance' },
    { id: '4', label: '智造工业机器人', cluster: 'industry' },
    { id: '5', label: '高端数控机床装备', cluster: 'industry' },
    { id: '6', label: '云计算与AI实验室', cluster: 'technology' },
    { id: '7', label: '低代码PaaS研发中心', cluster: 'technology' },
    { id: '8', label: '新加坡离岸贸易中心', cluster: 'overseas' }
  ],
  edges: [
    { source: '1', target: '2', label: '全资控股', percent: 100 },
    { source: '2', target: '3', label: 'GP管理', percent: 65 },
    { source: '1', target: '4', label: '控股', percent: 72 },
    { source: '4', target: '5', label: '控股', percent: 51 },
    { source: '1', target: '6', label: '全资控股', percent: 100 },
    { source: '6', target: '7', label: '内部孵化', percent: 100 },
    { source: '1', target: '8', label: '全资跨境', percent: 100 }
  ]
}
</script>

<style scoped>
.lc-cluster-graph-container {
  width: 100%;
  height: 100%;
}
.cluster-legend {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  margin-right: 12px;
  background: #f8fafc;
  padding: 3px 10px;
  border-radius: 12px;
  font-size: 11px;
}
.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.legend-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
.legend-text {
  color: #475569;
}
</style>
