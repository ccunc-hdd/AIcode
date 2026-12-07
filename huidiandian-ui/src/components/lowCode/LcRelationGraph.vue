<template>
  <div class="lc-relation-graph-container">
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
        <div class="relation-badge-extra">
          <el-radio-group v-model="layoutMode" size="small">
            <el-radio-button value="dagre">分层结构</el-radio-button>
            <el-radio-button value="force">环形网络</el-radio-button>
          </el-radio-group>
        </div>
      </template>
    </lc-graph>
  </div>
</template>

<script setup name="LcRelationGraph">
import { ref, computed, watch, onMounted } from 'vue'
import LcGraph from './LcGraph.vue'
import request from '@/utils/request'

const props = defineProps({
  /** 图数据：{ nodes: [{ id, label, type, size, color }], edges: [{ source, target, label, weight }] } */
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
    default: '500px'
  },
  title: {
    type: String,
    default: '实体关联网络与穿透分析'
  }
})

const emit = defineEmits(['node:click', 'edge:click'])

const graphWrapperRef = ref(null)
const loading = ref(false)
const remoteData = ref(null)
const layoutMode = ref('dagre')

const activeData = computed(() => {
  if (props.serviceCode) {
    // 绑定数据服务时，仅在请求成功后渲染真实数据，杜绝默认演示数据中旧节点导致 G6 diff 抛出 Node not found
    return remoteData.value || { nodes: [], edges: [] }
  }
  return props.data || defaultSampleData
})

const TYPE_COLORS = {
  person: { bg: '#3b82f6', border: '#2563eb', label: '人员' },
  company: { bg: '#10b981', border: '#059669', label: '企业' },
  asset: { bg: '#f59e0b', border: '#d97706', label: '资产' },
  event: { bg: '#ef4444', border: '#dc2626', label: '事件' },
  default: { bg: '#8b5cf6', border: '#7c3aed', label: '实体' }
}

const computedGraphData = computed(() => {
  const raw = activeData.value
  if (!raw || !raw.nodes) return { nodes: [], edges: [] }

  const total = (raw.nodes || []).length || 1
  const validNodeIds = new Set(raw.nodes.map(n => String(n.id)))

  const nodes = (raw.nodes || []).map((n, idx) => {
    const typeConf = TYPE_COLORS[n.type] || TYPE_COLORS.default
    const nodeColor = n.color || typeConf.bg
    const nodeBorder = n.border || typeConf.border
    const nodeSize = n.size || 38
    // 分散环形初始坐标，避免力导向第 0 帧节点集中在原点导致缩放比例失真
    const angle = (idx / total) * 2 * Math.PI
    const initX = 300 + Math.cos(angle) * 150
    const initY = 220 + Math.sin(angle) * 130

    return {
      id: String(n.id),
      data: n,
      x: initX,
      y: initY,
      style: {
        type: 'circle',
        size: nodeSize,
        fill: nodeColor,
        stroke: nodeBorder,
        lineWidth: 2,
        labelText: n.label || n.name || n.id,
        labelPlacement: 'bottom',
        labelFontSize: 11,
        labelFill: '#334155',
        labelFontWeight: 500
      }
    }
  })

  // 严格过滤掉 source 或 target 不在合法节点集合内的残缺边，避免 G6 报 Node not found for id
  const edges = (raw.edges || [])
    .filter(e => validNodeIds.has(String(e.source)) && validNodeIds.has(String(e.target)))
    .map((e, idx) => {
      return {
        id: `e-${e.source}-${e.target}-${idx}`,
        source: String(e.source),
        target: String(e.target),
        data: e,
        style: {
          type: 'line',
          lineWidth: Math.max(1, Math.min(6, (e.weight || 1) * 1.5)),
          stroke: '#94a3b8',
          strokeOpacity: 0.7,
          endArrow: true,
          labelText: e.label || '',
          labelFontSize: 10,
          labelFill: '#64748b',
          labelBackground: true,
          labelBackgroundFill: '#ffffff',
          labelBackgroundOpacity: 0.9,
          labelBackgroundRadius: 4,
          labelPadding: [2, 4]
        }
      }
    })

  return { nodes, edges }
})

const graphOptions = computed(() => ({
  autoFit: 'view',
  padding: [30, 30, 30, 30],
  layout: layoutMode.value === 'dagre' ? {
    type: 'antv-dagre',
    rankdir: 'LR',
    nodesep: 45,
    ranksep: 90
  } : {
    type: 'circular',
    radius: 120,
    startAngle: 0,
    endAngle: 2 * Math.PI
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
      headers: { repeatSubmit: false },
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
        const s = String(row.source || row.from || row.from_id || '')
        const t = String(row.target || row.to || row.to_id || '')
        const sLabel = String(row.source_name || row.from_name || s)
        const tLabel = String(row.target_name || row.to_name || t)
        if (s && !nodeMap.has(s)) {
          nodeMap.set(s, { id: s, label: sLabel, type: row.source_type || 'entity' })
        }
        if (t && !nodeMap.has(t)) {
          nodeMap.set(t, { id: t, label: tLabel, type: row.target_type || 'entity' })
        }
        if (s && t) {
          edges.push({
            source: s,
            target: t,
            label: row.label || row.relation || row.rel_name || ''
          })
        }
      })
      if (nodeMap.size > 0) {
        remoteData.value = { nodes: Array.from(nodeMap.values()), edges }
      }
    }
  } catch (err) {
    console.warn('[LcRelationGraph] fetch failed:', err)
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

// 默认演示数据：企业法人、控股股东与关键业务实体关联网络
const defaultSampleData = {
  nodes: [
    { id: 'c1', label: '惠点点集团', type: 'company', size: 48 },
    { id: 'p1', label: '张总 (董事长)', type: 'person', size: 40 },
    { id: 'p2', label: '李总 (CTO)', type: 'person', size: 38 },
    { id: 'c2', label: '智造工业机器人', type: 'company', size: 38 },
    { id: 'c3', label: 'AI与数字技术实验室', type: 'company', size: 38 }
  ],
  edges: [
    { source: 'p1', target: 'c1', label: '法人代表', weight: 2 },
    { source: 'c1', target: 'c2', label: '全资控股', weight: 2 },
    { source: 'c1', target: 'c3', label: '实际控制', weight: 2 },
    { source: 'p2', target: 'c3', label: '首席科学家', weight: 1.5 }
  ]
}
</script>

<style scoped>
.lc-relation-graph-container {
  width: 100%;
  height: 100%;
}
.relation-badge-extra {
  display: inline-flex;
  margin-right: 12px;
}
</style>
