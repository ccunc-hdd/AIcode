<template>
  <div class="lc-radial-tree-container">
    <lc-graph
      ref="graphWrapperRef"
      :options="graphOptions"
      :data="computedGraphData"
      :height="height"
      :title="title"
      :loading="loading"
      @node:click="handleNodeClick"
    >
      <template #toolbar-extra>
        <div class="radial-badge-extra">
          <el-tag size="small" type="primary" effect="plain">360° 实体画像与同心圆辐射</el-tag>
        </div>
      </template>
    </lc-graph>
  </div>
</template>

<script setup name="LcRadialTree">
import { ref, computed, watch, onMounted } from 'vue'
import LcGraph from './LcGraph.vue'
import request from '@/utils/request'

const props = defineProps({
  /** 树形结构数据：{ id, name, type, children: [...] } */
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
    default: '560px'
  },
  /** 标题 */
  title: {
    type: String,
    default: '360° 核心资产与客户画像同心圆图'
  }
})

const emit = defineEmits(['node:click'])

const graphWrapperRef = ref(null)
const loading = ref(false)
const remoteData = ref(null)

const activeData = computed(() => {
  if (props.serviceCode && remoteData.value) {
    return remoteData.value
  }
  return props.data || defaultSampleData
})

const LEVEL_COLORS = {
  0: { bg: '#2563eb', border: '#1d4ed8', text: '#ffffff', size: 52 },
  1: { bg: '#0284c7', border: '#0369a1', text: '#ffffff', size: 40 },
  2: { bg: '#0d9488', border: '#0f766e', text: '#ffffff', size: 32 },
  3: { bg: '#e0f2fe', border: '#7dd3fc', text: '#0369a1', size: 24 }
}

// 扁平化树形数据并转换为 G6 格式
function flattenTree(node, depth = 0, nodes = [], edges = []) {
  if (!node) return { nodes, edges }
  const id = String(node.id || node.name)
  const conf = LEVEL_COLORS[Math.min(depth, 3)]

  nodes.push({
    id,
    data: { ...node, depth },
    style: {
      type: 'circle',
      size: conf.size,
      fill: node.color || conf.bg,
      stroke: conf.border,
      lineWidth: depth === 0 ? 3 : 1.5,
      labelText: node.name || node.label || id,
      labelPlacement: depth === 0 ? 'center' : 'bottom',
      labelFontSize: depth === 0 ? 12 : 11,
      labelFill: depth === 0 ? '#ffffff' : '#334155',
      labelFontWeight: depth <= 1 ? 600 : 400
    }
  })

  if (Array.isArray(node.children)) {
    node.children.forEach(child => {
      const childId = String(child.id || child.name)
      edges.push({
        id: `e-${id}-${childId}`,
        source: id,
        target: childId,
        style: {
          lineWidth: Math.max(1, 3 - depth * 0.8),
          stroke: '#94a3b8',
          strokeOpacity: 0.6
        }
      })
      flattenTree(child, depth + 1, nodes, edges)
    })
  }

  return { nodes, edges }
}

const computedGraphData = computed(() => {
  return flattenTree(activeData.value)
})

const graphOptions = computed(() => ({
  autoFit: 'view',
  padding: [30, 30, 30, 30],
  layout: {
    type: 'radial',
    unitRadius: 100,
    linkDistance: 90,
    preventOverlap: true,
    nodeSize: 40,
    strictRadial: false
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
    if (payload && (payload.id || payload.name) && !Array.isArray(payload)) {
      remoteData.value = payload
    } else if (Array.isArray(payload) && payload.length > 0) {
      // 检查平铺列表：是否有 parent_id 或 category
      const rootId = 'root'
      const rootNode = { id: rootId, name: payload[0]?.root_name || '核心实体全景画像', children: [] }
      const dimMap = new Map()
      payload.forEach((row, idx) => {
        const id = String(row.id || `node_${idx}`)
        const name = row.name || row.label || row.title || id
        const dim = row.category || row.dim || row.type || '关联维度'
        if (!dimMap.has(dim)) {
          dimMap.set(dim, { id: `dim_${dim}`, name: dim, children: [] })
        }
        dimMap.get(dim).children.push({ id, name })
      })
      rootNode.children = Array.from(dimMap.values())
      remoteData.value = rootNode
    }
  } catch (err) {
    console.warn('[LcRadialTree] fetch failed:', err)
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

// 默认演示数据：某核心大客户的 360° 资产与业务图谱
const defaultSampleData = {
  id: 'root',
  name: '核心大客户 (中国航天科技)',
  children: [
    {
      id: 'c1',
      name: '战略合作协议',
      children: [
        { id: 'c1-1', name: '2026年年度框架' },
        { id: 'c1-2', name: '智慧园区二期' },
        { id: 'c1-3', name: '数字化供应链协同' }
      ]
    },
    {
      id: 'c2',
      name: '在建交付项目',
      children: [
        { id: 'c2-1', name: '总装车间数字孪生' },
        { id: 'c2-2', name: '仓储自动化调度' }
      ]
    },
    {
      id: 'c3',
      name: '财务与开票信息',
      children: [
        { id: 'c3-1', name: '已回款 4,800 万' },
        { id: 'c3-2', name: '应收账款 1,200 万' },
        { id: 'c3-3', name: 'AAA 级授信评级' }
      ]
    },
    {
      id: 'c4',
      name: '关键决策干系人',
      children: [
        { id: 'c4-1', name: '张副总裁 (决策者)' },
        { id: 'c4-2', name: '李总工 (技术选型)' },
        { id: 'c4-3', name: '王采购总监 (商务谈判)' }
      ]
    },
    {
      id: 'c5',
      name: '售后维保工单',
      children: [
        { id: 'c5-1', name: '服务满意度 99.2%' },
        { id: 'c5-2', name: '无未解决紧急事件' }
      ]
    }
  ]
}
</script>

<style scoped>
.lc-radial-tree-container {
  width: 100%;
  height: 100%;
}
.radial-badge-extra {
  display: inline-flex;
  margin-right: 12px;
}
</style>
