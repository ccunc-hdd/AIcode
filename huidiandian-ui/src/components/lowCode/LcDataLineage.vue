<template>
  <div class="lc-data-lineage">
    <!-- 顶部状态与影响面高亮提示 -->
    <div v-if="selectedNodeInfo" class="lineage-impact-banner">
      <div class="impact-title">
        <el-tag :type="getTagType(selectedNodeInfo.type)" size="small" effect="dark">
          {{ getCategoryLabel(selectedNodeInfo.type) }}
        </el-tag>
        <span class="impact-name">{{ selectedNodeInfo.label }}</span>
      </div>
      <div class="impact-stat">
        <span>上游依赖：<strong>{{ upstreamCount }}</strong> 项</span>
        <span style="margin-left: 14px;">下游受影响：<strong>{{ downstreamCount }}</strong> 项</span>
      </div>
      <el-button size="small" text type="primary" @click="resetHighlight">清除高亮</el-button>
    </div>

    <lc-graph
      ref="lcGraphRef"
      :data="filteredGraphData"
      :options="graphOptions"
      :height="height"
      :title="title"
      :loading="loading"
      @node:click="handleNodeClick"
      @canvas:click="resetHighlight"
    >
      <template #toolbar-extra>
        <div class="legend-group">
          <span class="legend-item"><i class="legend-dot dot-table"></i>物理表</span>
          <span class="legend-item"><i class="legend-dot dot-model"></i>业务模型</span>
          <span class="legend-item"><i class="legend-dot dot-service"></i>SQL数据服务</span>
          <span class="legend-item"><i class="legend-dot dot-page"></i>动态页面</span>
          <span class="legend-item"><i class="legend-dot dot-menu"></i>菜单路由</span>
        </div>
      </template>
    </lc-graph>
  </div>
</template>

<script setup name="LcDataLineage">
import { ref, computed, watch, nextTick, onMounted } from 'vue'
import request from '@/utils/request'
import LcGraph from './LcGraph.vue'

const props = defineProps({
  /** 血缘图谱数据源 { nodes: [...], edges: [...] } 或 扁平SQL流向列表 [ { source_id, target_id, ... } ] */
  data: {
    type: [Object, Array],
    default: () => ({ nodes: [], edges: [] })
  },
  /** 动态数据服务编码 */
  serviceCode: {
    type: String,
    default: ''
  },
  /** 数据服务参数 */
  params: {
    type: Object,
    default: () => ({})
  },
  /** 标题 */
  title: {
    type: String,
    default: '低代码元数据与数据血缘影响面追溯'
  },
  /** 画布高度 */
  height: {
    type: String,
    default: '580px'
  },
  /** 加载中 */
  loading: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['node:click', 'impact:change'])

const lcGraphRef = ref(null)
const selectedNodeInfo = ref(null)
const upstreamCount = ref(0)
const downstreamCount = ref(0)

// 节点分类配色
const categoryThemes = {
  table: { fill: '#e6f7ff', stroke: '#1890ff', tag: 'primary', label: '物理表' },
  model: { fill: '#f0f5ff', stroke: '#2f54eb', tag: 'info', label: '业务模型' },
  service: { fill: '#fff7e6', stroke: '#fa8c16', tag: 'warning', label: 'SQL数据服务' },
  page: { fill: '#f6ffed', stroke: '#52c41a', tag: 'success', label: '动态页面' },
  menu: { fill: '#f9f0ff', stroke: '#722ed1', tag: 'danger', label: '菜单路由' }
}

function getCategoryLabel(type) {
  return categoryThemes[type]?.label || '元数据'
}

function getTagType(type) {
  return categoryThemes[type]?.tag || 'info'
}

const serviceData = ref(null)
const serviceLoading = ref(false)

async function fetchServiceData() {
  if (!props.serviceCode) return
  serviceLoading.value = true
  try {
    const res = await request({
      url: `/api/lc/data-service/${props.serviceCode}`,
      method: 'post',
      headers: { repeatSubmit: false },
      data: props.params || {}
    })
    if (res.code === 200 && res.data) {
      serviceData.value = res.data
    }
  } catch (e) {
    console.error('[LcDataLineage] 加载数据服务失败:', e)
  } finally {
    serviceLoading.value = false
  }
}

watch(() => [props.serviceCode, props.params], () => fetchServiceData(), { deep: true })
onMounted(() => { if (props.serviceCode) fetchServiceData() })

/** 包装转换图节点与连线 */
const filteredGraphData = computed(() => {
  const source = serviceData.value || props.data
  let rawNodes = []
  let rawEdges = []

  if (Array.isArray(source)) {
    // 扁平关系表自动提取 nodes 和 edges
    const nodeMap = new Map()
    source.forEach(row => {
      const sId = String(row.source_id || row.sourceId || row.from_id || row.source || '')
      const sName = String(row.source_name || row.sourceName || row.from_name || sId)
      const sType = String(row.source_type || row.sourceType || 'table')
      const tId = String(row.target_id || row.targetId || row.to_id || row.target || '')
      const tName = String(row.target_name || row.targetName || row.to_name || tId)
      const tType = String(row.target_type || row.targetType || 'model')
      const rel = String(row.relation_label || row.relationLabel || row.label || '')

      if (sId && !nodeMap.has(sId)) {
        nodeMap.set(sId, { id: sId, label: sName, type: sType })
      }
      if (tId && !nodeMap.has(tId)) {
        nodeMap.set(tId, { id: tId, label: tName, type: tType })
      }
      if (sId && tId) {
        rawEdges.push({ source: sId, target: tId, label: rel })
      }
    })
    rawNodes = Array.from(nodeMap.values())
  } else if (source && typeof source === 'object') {
    rawNodes = source.nodes || []
    rawEdges = source.edges || []
  }

  const validNodeIds = new Set(rawNodes.map(n => String(n.id)))

  const nodes = rawNodes.map((n) => {
    const type = n.type || 'model'
    const theme = categoryThemes[type] || categoryThemes.model
    const sub = n.subTitle || ''
    const displayText = sub ? `[${theme.label}]\n${n.label}\n(${sub})` : `[${theme.label}]\n${n.label}`

    return {
      id: String(n.id),
      data: { ...n },
      style: {
        labelPlacement: 'center',
        labelText: displayText,
        labelFontSize: 12,
        labelLineHeight: 16,
        labelFill: '#303133',
        fill: theme.fill,
        stroke: theme.stroke,
        lineWidth: 2,
        radius: 8,
        size: [175, 62]
      }
    }
  })

  // 严格过滤掉 source 或 target 不在合法节点集合内的残缺边，避免 G6 报 Node not found for id
  const edges = rawEdges
    .filter(e => validNodeIds.has(String(e.source)) && validNodeIds.has(String(e.target)))
    .map((e) => ({
      source: String(e.source),
      target: String(e.target),
      style: {
        stroke: '#bfbfbf',
        lineWidth: 1.5,
        endArrow: true,
        labelText: e.label || '',
        labelFontSize: 10,
        labelFill: '#8c8c8c'
      }
    }))

  return { nodes, edges }
})

const graphOptions = computed(() => {
  return {
    node: {
      type: 'rect'
    },
    edge: {
      type: 'polyline',
      style: {
        radius: 8
      }
    },
    layout: {
      type: 'antv-dagre',
      rankdir: 'LR',
      nodesep: 25,
      ranksep: 60
    },
    behaviors: ['drag-canvas', 'zoom-canvas', 'drag-element']
  }
})

/** 点击节点高亮血缘上下游链路 */
function handleNodeClick(e) {
  const nodeId = e.target?.id || e.itemId || e.id
  if (!nodeId || !lcGraphRef.value) return
  const graph = lcGraphRef.value.getGraph()
  if (!graph) return

  const nodeItem = filteredGraphData.value.nodes.find((n) => n.id === nodeId)
  if (!nodeItem) return

  selectedNodeInfo.value = nodeItem.data

  // 递归寻找上游 (Upstream) 与 下游 (Downstream)
  const upNodes = new Set()
  const downNodes = new Set()
  const upEdges = new Set()
  const downEdges = new Set()

  function findUpstream(currId) {
    filteredGraphData.value.edges.forEach((edge) => {
      if (edge.target === currId && !upNodes.has(edge.source)) {
        upNodes.add(edge.source)
        upEdges.add(`${edge.source}->${edge.target}`)
        findUpstream(edge.source)
      }
    })
  }

  function findDownstream(currId) {
    filteredGraphData.value.edges.forEach((edge) => {
      if (edge.source === currId && !downNodes.has(edge.target)) {
        downNodes.add(edge.target)
        downEdges.add(`${edge.source}->${edge.target}`)
        findDownstream(edge.target)
      }
    })
  }

  findUpstream(nodeId)
  findDownstream(nodeId)

  upstreamCount.value = upNodes.size
  downstreamCount.value = downNodes.size

  const relatedNodes = new Set([nodeId, ...upNodes, ...downNodes])

  // 通过更新状态或样式进行高亮与置灰
  filteredGraphData.value.nodes.forEach((n) => {
    const isRelated = relatedNodes.has(n.id)
    graph.setElementState(n.id, isRelated ? 'selected' : 'disabled')
  })

  emit('node:click', {
    node: nodeItem.data,
    upstream: Array.from(upNodes),
    downstream: Array.from(downNodes)
  })
}

function resetHighlight() {
  selectedNodeInfo.value = null
  upstreamCount.value = 0
  downstreamCount.value = 0
  if (!lcGraphRef.value) return
  const graph = lcGraphRef.value.getGraph()
  if (!graph) return

  filteredGraphData.value.nodes.forEach((n) => {
    graph.setElementState(n.id, [])
  })
}

defineExpose({
  getGraph: () => lcGraphRef.value?.getGraph(),
  resetHighlight
})
</script>

<style scoped>
.lc-data-lineage {
  width: 100%;
}

.lineage-impact-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 16px;
  background: #f0f7ff;
  border: 1px solid #bae0ff;
  border-radius: 6px;
  margin-bottom: 10px;
  font-size: 13px;
  color: #303133;
}

.impact-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.impact-name {
  font-weight: 600;
  color: #1890ff;
}

.impact-stat strong {
  color: #f5222d;
}

.legend-group {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 12px;
  color: #606266;
  margin-right: 12px;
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
  display: inline-block;
}

.dot-table { background: #1890ff; }
.dot-model { background: #2f54eb; }
.dot-service { background: #fa8c16; }
.dot-page { background: #52c41a; }
.dot-menu { background: #722ed1; }
</style>
