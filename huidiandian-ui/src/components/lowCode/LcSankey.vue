<template>
  <div class="lc-sankey-container">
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
        <div class="sankey-metric-summary" v-if="totalFlow > 0">
          <span class="metric-label">总流转量:</span>
          <span class="metric-val">{{ totalFlow.toLocaleString() }}</span>
        </div>
      </template>
    </lc-graph>
  </div>
</template>

<script setup name="LcSankey">
import { ref, computed, watch, onMounted } from 'vue'
import LcGraph from './LcGraph.vue'
import request from '@/utils/request'

const props = defineProps({
  /** 桑基图数据：{ nodes: [{ id, name, value, depth }], links: [{ source, target, value }] } */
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
    default: '520px'
  },
  /** 标题 */
  title: {
    type: String,
    default: '业务流向桑基分析图'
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

const totalFlow = computed(() => {
  const links = activeData.value?.links || []
  if (!links.length) return 0
  // 取源头节点的出流总和
  const targetIds = new Set(links.map(l => l.target))
  return links
    .filter(l => !targetIds.has(l.source))
    .reduce((sum, l) => sum + (Number(l.value) || 0), 0)
})

// 配色盘
const PALETTE = [
  '#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#9C27B0',
  '#00BCD4', '#009688', '#FF9800', '#3F51B5', '#E91E63'
]

// 将业务桑基数据转换为 G6 格式（包含层次排版坐标与带宽连线）
const computedGraphData = computed(() => {
  const raw = activeData.value
  if (!raw || !raw.nodes || !raw.nodes.length) {
    return { nodes: [], edges: [] }
  }

  const nodes = raw.nodes.map((n, idx) => {
    const color = n.color || PALETTE[idx % PALETTE.length]
    return {
      id: String(n.id),
      data: {
        ...n,
        label: n.name || n.label || n.id,
        color
      },
      style: {
        labelText: `${n.name || n.id}\n${n.value ? n.value.toLocaleString() : ''}`,
        labelPlacement: 'right',
        labelFontSize: 12,
        labelFill: '#334155',
        fill: color,
        stroke: color,
        lineWidth: 1,
        radius: 4,
        size: [24, Math.max(36, Math.min(120, (n.value || 40) * 1.2))]
      }
    }
  })

  const maxVal = Math.max(...(raw.links || []).map(l => Number(l.value) || 1), 1)

  const edges = (raw.links || []).map((l, idx) => {
    const val = Number(l.value) || 1
    const strokeWidth = Math.max(3, Math.min(32, (val / maxVal) * 28))
    const sourceNode = nodes.find(n => n.id === String(l.source))
    const linkColor = sourceNode?.data?.color || '#94a3b8'

    return {
      id: `e-${l.source}-${l.target}-${idx}`,
      source: String(l.source),
      target: String(l.target),
      data: l,
      style: {
        type: 'cubic-horizontal',
        lineWidth: strokeWidth,
        stroke: linkColor,
        strokeOpacity: 0.45,
        labelText: val ? String(val) : '',
        labelFontSize: 11,
        labelFill: '#64748b',
        labelBackground: true,
        labelBackgroundFill: '#ffffff',
        labelBackgroundOpacity: 0.85,
        labelBackgroundRadius: 4,
        labelPadding: [2, 4]
      }
    }
  })

  return { nodes, edges }
})

// G6 图选项：采用 Dagre 水平分层流动排版
const graphOptions = computed(() => ({
  autoFit: 'view',
  padding: [40, 80, 40, 60],
  layout: {
    type: 'dagre',
    rankdir: 'LR',
    align: 'DL',
    nodesep: 24,
    ranksep: 140
  },
  node: {
    type: 'rect'
  },
  edge: {
    type: 'cubic-horizontal'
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
    if (payload && payload.nodes && payload.links) {
      remoteData.value = payload
    } else if (Array.isArray(payload)) {
      const hasFlow = payload.some(item => ('source' in item || 'from' in item) && ('target' in item || 'to' in item))
      if (hasFlow) {
        const nodeSet = new Set()
        const links = []
        payload.forEach((item) => {
          const s = String(item.source || item.from || item.source_name || '')
          const t = String(item.target || item.to || item.target_name || '')
          const v = Number(item.value || item.amount || item.count || 1)
          if (s && t) {
            nodeSet.add(s)
            nodeSet.add(t)
            links.push({ source: s, target: t, value: v })
          }
        })
        const nodes = Array.from(nodeSet).map(id => ({ id, name: id }))
        remoteData.value = { nodes, links }
      } else {
        remoteData.value = { nodes: payload, links: [] }
      }
    }
  } catch (err) {
    console.warn('[LcSankey] fetch failed:', err)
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

// 默认演示数据：业务渠道与资金流转
const defaultSampleData = {
  nodes: [
    { id: '1', name: '总销售收入', value: 1200 },
    { id: '2', name: '线上电商', value: 700 },
    { id: '3', name: '线下门店', value: 350 },
    { id: '4', name: '大客户直供', value: 150 },
    { id: '5', name: '产品毛利', value: 680 },
    { id: '6', name: '渠道及供应链成本', value: 520 },
    { id: '7', name: '净利润', value: 360 },
    { id: '8', name: '运营与研发投入', value: 320 }
  ],
  links: [
    { source: '1', target: '2', value: 700 },
    { source: '1', target: '3', value: 350 },
    { source: '1', target: '4', value: 150 },
    { source: '2', target: '5', value: 420 },
    { source: '2', target: '6', value: 280 },
    { source: '3', target: '5', value: 180 },
    { source: '3', target: '6', value: 170 },
    { source: '4', target: '5', value: 80 },
    { source: '4', target: '6', value: 70 },
    { source: '5', target: '7', value: 360 },
    { source: '5', target: '8', value: 320 }
  ]
}
</script>

<style scoped>
.lc-sankey-container {
  width: 100%;
  height: 100%;
}
.sankey-metric-summary {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  background: #f1f5f9;
  padding: 2px 10px;
  border-radius: 12px;
  font-size: 12px;
  margin-right: 12px;
}
.metric-label {
  color: #64748b;
}
.metric-val {
  font-weight: 600;
  color: #0ea5e9;
}
</style>
