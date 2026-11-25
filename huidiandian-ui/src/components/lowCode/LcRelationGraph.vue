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
          <el-tag size="small" type="primary" effect="plain">力导向实体关联网络</el-tag>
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

const activeData = computed(() => {
  if (props.serviceCode && remoteData.value) {
    return remoteData.value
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

  const nodes = (raw.nodes || []).map((n) => {
    const typeConf = TYPE_COLORS[n.type] || TYPE_COLORS.default
    const nodeColor = n.color || typeConf.bg
    const nodeBorder = n.border || typeConf.border
    const nodeSize = n.size || 38

    return {
      id: String(n.id),
      data: n,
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

  const edges = (raw.edges || []).map((e, idx) => {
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
  layout: {
    type: 'force',
    linkDistance: 130,
    nodeStrength: -280,
    edgeStrength: 0.2,
    damping: 0.9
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
      url: `/lowcode/dataService/execute/${props.serviceCode}`,
      method: 'post',
      data: props.params
    })
    const payload = res?.data || res?.rows || res
    if (payload && payload.nodes) {
      remoteData.value = payload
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

// 默认演示数据：企业法人、股东与核心知识产权关联网络
const defaultSampleData = {
  nodes: [
    { id: 'c1', label: '未来数字科技公司', type: 'company', size: 52 },
    { id: 'p1', label: '张总 (法定代表人)', type: 'person', size: 42 },
    { id: 'p2', label: '李董事 (大股东)', type: 'person', size: 38 },
    { id: 'p3', label: '王监事 (技术高管)', type: 'person', size: 36 },
    { id: 'c2', label: '智链区块链创新公司', type: 'company', size: 40 },
    { id: 'a1', label: '低代码引擎核心专利', type: 'asset', size: 36 },
    { id: 'a2', label: '工业物联网软件著作权', type: 'asset', size: 34 }
  ],
  edges: [
    { source: 'p1', target: 'c1', label: '法人/实际控制', weight: 3 },
    { source: 'p2', target: 'c1', label: '持股 42%', weight: 2.5 },
    { source: 'p3', target: 'c1', label: '持股 18%', weight: 1.5 },
    { source: 'c1', target: 'c2', label: '控股子企业 65%', weight: 2 },
    { source: 'c1', target: 'a1', label: '专利持有者', weight: 1 },
    { source: 'c2', target: 'a2', label: '软著持有者', weight: 1 }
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
