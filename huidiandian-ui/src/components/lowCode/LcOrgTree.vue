<template>
  <div class="lc-org-tree">
    <lc-graph
      ref="lcGraphRef"
      :data="graphData"
      :options="graphOptions"
      :height="height"
      :title="title"
      :loading="loading"
      @node:click="handleNodeClick"
      @node:contextmenu="handleNodeContextMenu"
    >
      <template #toolbar-extra>
        <el-input
          v-model="searchKeyword"
          placeholder="搜索机构/人员/节点"
          size="small"
          clearable
          style="width: 180px; margin-right: 8px;"
          @keyup.enter="handleSearch"
          @clear="handleClearSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>

        <el-radio-group v-model="currentDirection" size="small" style="margin-right: 8px;" @change="handleDirectionChange">
          <el-radio-button value="TB">从上到下</el-radio-button>
          <el-radio-button value="LR">从左到右</el-radio-button>
        </el-radio-group>
      </template>
    </lc-graph>
  </div>
</template>

<script setup name="LcOrgTree">
import { ref, computed, watch, nextTick, onMounted } from 'vue'
import { Search } from '@element-plus/icons-vue'
import request from '@/utils/request'
import LcGraph from './LcGraph.vue'

const props = defineProps({
  /** 树数据源（支持树形嵌套对象、平铺列表 [ { id, parent_id, name } ] 或图结构 { nodes, edges }） */
  data: {
    type: [Object, Array],
    default: () => null
  },
  /** 动态数据服务编码（传入后将自动从 /api/lc/data-service/{serviceCode} 加载数据） */
  serviceCode: {
    type: String,
    default: ''
  },
  /** 数据服务查询参数 */
  params: {
    type: Object,
    default: () => ({})
  },
  /** 标题 */
  title: {
    type: String,
    default: '组织架构与层级分解图'
  },
  /** 布局方向：'TB' (从上到下) | 'LR' (从左到右) */
  direction: {
    type: String,
    default: 'TB'
  },
  /** 高度 */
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

const emit = defineEmits(['node:click', 'node:contextmenu'])

const lcGraphRef = ref(null)
const currentDirection = ref(props.direction || 'TB')
const searchKeyword = ref('')

/** 将带有 children 的树形数据平铺为 G6 标准的 nodes 与 edges */
function flattenTreeData(tree) {
  if (!tree) return { nodes: [], edges: [] }
  const nodes = []
  const edges = []

  function traverse(item, parentId = null, depth = 0) {
    if (!item || !item.id) return
    const id = String(item.id)
    const label = item.name || item.label || item.title || id
    const subtitle = item.subtitle || item.deptName || (item.count ? `${item.count}人` : '')

    // 配色层级梯度
    const colorThemes = ['#409eff', '#67c23a', '#e6a23c', '#909399']
    const themeColor = colorThemes[depth % colorThemes.length]

    nodes.push({
      id,
      data: {
        ...item,
        label,
        subtitle,
        depth
      },
      style: {
        labelPlacement: 'center',
        labelText: subtitle ? `${label}\n${subtitle}` : label,
        labelFontSize: depth === 0 ? 14 : 12,
        labelFontWeight: depth === 0 ? 'bold' : 'normal',
        labelFill: '#303133',
        fill: '#ffffff',
        stroke: themeColor,
        lineWidth: 2,
        radius: 8,
        size: [170, 56],
        badges: item.badge
          ? [{ text: String(item.badge), placement: 'right-top', fill: '#f56c6c', color: '#fff' }]
          : undefined
      }
    })

    if (parentId) {
      edges.push({
        source: parentId,
        target: id,
        style: {
          stroke: '#c0c4cc',
          lineWidth: 1.5,
          endArrow: true
        }
      })
    }

    if (Array.isArray(item.children)) {
      item.children.forEach((child) => traverse(child, id, depth + 1))
    }
  }

  if (Array.isArray(tree)) {
    // 智能识别：如果是包含 parent_id/parentId/pid 的数据库扁平 SQL 记录列表，自动构建拓扑
    const isFlatSqlList = tree.some(item => 'parent_id' in item || 'parentId' in item || 'pid' in item)
    if (isFlatSqlList) {
      tree.forEach((item, idx) => {
        const id = String(item.id ?? idx)
        const label = item.name || item.deptName || item.label || item.title || id
        const subtitle = item.subtitle || item.leader || (item.count ? `${item.count}人` : '')
        nodes.push({
          id,
          data: { ...item, label, subtitle },
          style: {
            labelPlacement: 'center',
            labelText: subtitle ? `${label}\n${subtitle}` : label,
            labelFontSize: 12,
            labelFill: '#303133',
            fill: '#ffffff',
            stroke: '#409eff',
            lineWidth: 2,
            radius: 8,
            size: [170, 56]
          }
        })
        const pId = item.parent_id ?? item.parentId ?? item.pid
        if (pId != null && String(pId) !== '0' && String(pId) !== '' && String(pId) !== id) {
          edges.push({
            source: String(pId),
            target: id,
            style: { stroke: '#c0c4cc', lineWidth: 1.5, endArrow: true }
          })
        }
      })
      return { nodes, edges }
    }
    tree.forEach((root) => traverse(root))
  } else if (tree.nodes && tree.edges) {
    return tree
  } else {
    traverse(tree)
  }

  return { nodes, edges }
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
      data: props.params || {}
    })
    if (res.code === 200 && res.data) {
      serviceData.value = res.data
    }
  } catch (e) {
    console.error('[LcOrgTree] 加载数据服务失败:', e)
  } finally {
    serviceLoading.value = false
  }
}

watch(
  () => [props.serviceCode, props.params],
  () => {
    fetchServiceData()
  },
  { deep: true }
)

onMounted(() => {
  if (props.serviceCode) {
    fetchServiceData()
  }
})

const graphData = computed(() => {
  const source = serviceData.value || props.data
  return flattenTreeData(source)
})

const graphOptions = computed(() => {
  return {
    node: {
      type: 'rect'
    },
    edge: {
      type: 'polyline',
      style: {
        radius: 6
      }
    },
    layout: {
      type: 'antv-dagre',
      rankdir: currentDirection.value,
      nodesep: 25,
      ranksep: 45
    },
    behaviors: ['drag-canvas', 'zoom-canvas', 'drag-element']
  }
})

function handleDirectionChange() {
  nextTick(() => {
    if (lcGraphRef.value) {
      const graph = lcGraphRef.value.getGraph()
      if (graph) {
        graph.setLayout({
          type: 'antv-dagre',
          rankdir: currentDirection.value,
          nodesep: 25,
          ranksep: 45
        })
        graph.render().then(() => {
          graph.fitView()
        })
      }
    }
  })
}

function handleSearch() {
  const kw = searchKeyword.value.trim()
  if (!kw || !lcGraphRef.value) return
  const graph = lcGraphRef.value.getGraph()
  if (!graph) return

  const targetNode = graphData.value.nodes.find((n) => {
    const label = n.data?.label || ''
    const subtitle = n.data?.subtitle || ''
    return label.includes(kw) || subtitle.includes(kw)
  })

  if (targetNode) {
    graph.focusElement(targetNode.id)
    graph.setElementState(targetNode.id, 'selected')
  }
}

function handleClearSearch() {
  if (lcGraphRef.value) {
    const graph = lcGraphRef.value.getGraph()
    if (graph) {
      graph.fitView()
    }
  }
}

function handleNodeClick(e) {
  emit('node:click', e)
}

function handleNodeContextMenu(e) {
  emit('node:contextmenu', e)
}

defineExpose({
  getGraph: () => lcGraphRef.value?.getGraph(),
  fitView: () => lcGraphRef.value?.fitView()
})
</script>

<style scoped>
.lc-org-tree {
  width: 100%;
}
</style>
