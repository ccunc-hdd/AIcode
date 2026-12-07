<template>
  <div class="lc-fishbone-container">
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
        <div class="fishbone-tag-info">
          <el-tag size="small" type="danger" effect="plain">因果根因追溯 (5M1E/石川图)</el-tag>
        </div>
      </template>
    </lc-graph>
  </div>
</template>

<script setup name="LcFishbone">
import { ref, computed, watch, onMounted } from 'vue'
import LcGraph from './LcGraph.vue'
import request from '@/utils/request'

const props = defineProps({
  /** 鱼骨图数据：{ problem: '核心问题', causes: [{ category: '人(Man)', items: ['经验不足', ...] }] } */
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
    default: '质量与事故因果鱼骨分析图'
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

// 将鱼骨数据转换为 G6 图谱结构（定制鱼骨坐标与分枝连线）
const computedGraphData = computed(() => {
  const raw = activeData.value
  if (!raw) return { nodes: [], edges: [] }

  const problem = raw.problem || '目标核心问题'
  const causes = Array.isArray(raw.causes) ? raw.causes : []

  const nodes = []
  const edges = []

  // 1. 鱼头（核心问题，位于右侧中部）
  nodes.push({
    id: 'root',
    data: { label: problem, type: 'head' },
    style: {
      type: 'rect',
      labelText: problem,
      labelPlacement: 'center',
      labelFontSize: 13,
      labelFontWeight: 600,
      labelFill: '#ffffff',
      fill: '#f43f5e',
      stroke: '#e11d48',
      lineWidth: 2,
      radius: 6,
      size: [160, 48]
    }
  })

  // 2. 主脊梁骨虚拟起点（位于左侧中部，连接至鱼头）
  nodes.push({
    id: 'tail',
    data: { label: '', type: 'tail' },
    style: {
      type: 'circle',
      size: 10,
      fill: '#cbd5e1',
      stroke: '#94a3b8'
    }
  })

  edges.push({
    id: 'spine',
    source: 'tail',
    target: 'root',
    style: {
      lineWidth: 4,
      stroke: '#475569',
      endArrow: true
    }
  })

  // 3. 上下大骨（大类）与次级细骨
  const CATEGORY_COLORS = ['#3b82f6', '#10b981', '#f59e0b', '#8b5cf6', '#ec4899', '#06b6d4']

  causes.forEach((cat, cIdx) => {
    const isTop = cIdx % 2 === 0 // 偶数在上，奇数在下
    const catId = `cat-${cIdx}`
    const color = CATEGORY_COLORS[cIdx % CATEGORY_COLORS.length]
    const spineAnchorId = `spine-pt-${cIdx}`

    // 脊椎骨上的交汇分叉点
    nodes.push({
      id: spineAnchorId,
      data: { type: 'joint' },
      style: {
        type: 'circle',
        size: 8,
        fill: '#475569'
      }
    })

    edges.push({
      id: `e-tail-${spineAnchorId}`,
      source: 'tail',
      target: spineAnchorId,
      style: { lineWidth: 3, stroke: '#64748b' }
    })
    edges.push({
      id: `e-${spineAnchorId}-root`,
      source: spineAnchorId,
      target: 'root',
      style: { lineWidth: 3, stroke: '#64748b' }
    })

    // 大骨末端类别标题
    nodes.push({
      id: catId,
      data: { label: cat.category, type: 'category' },
      style: {
        type: 'rect',
        labelText: cat.category,
        labelPlacement: 'center',
        labelFontSize: 12,
        labelFontWeight: 600,
        labelFill: '#ffffff',
        fill: color,
        stroke: color,
        radius: 4,
        size: [120, 32]
      }
    })

    // 斜向大骨边（由类别指向脊椎锚点）
    edges.push({
      id: `e-bone-${cIdx}`,
      source: catId,
      target: spineAnchorId,
      style: {
        lineWidth: 2.5,
        stroke: color
      }
    })

    // 细支小骨（次级原因）
    const items = Array.isArray(cat.items) ? cat.items : []
    items.forEach((item, iIdx) => {
      const subId = `sub-${cIdx}-${iIdx}`
      const itemText = typeof item === 'object' ? (item.name || item.label) : String(item)
      nodes.push({
        id: subId,
        data: { label: itemText, type: 'sub' },
        style: {
          type: 'rect',
          labelText: itemText,
          labelPlacement: 'center',
          labelFontSize: 11,
          labelFill: '#334155',
          fill: '#f8fafc',
          stroke: '#cbd5e1',
          radius: 3,
          size: [110, 24]
        }
      })

      // 细骨连接到所属大类别
      edges.push({
        id: `e-sub-${cIdx}-${iIdx}`,
        source: subId,
        target: catId,
        style: {
          lineWidth: 1.5,
          stroke: '#94a3b8',
          strokeOpacity: 0.85
        }
      })
    })
  })

  return { nodes, edges }
})

const graphOptions = computed(() => ({
  autoFit: 'view',
  padding: [30, 40, 30, 40],
  node: {
    type: 'rect'
  },
  layout: {
    type: 'dagre',
    rankdir: 'LR',
    align: 'DL',
    nodesep: 24,
    ranksep: 90
  },
  behaviors: [
    'drag-canvas',
    'zoom-canvas',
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
    if (payload && (payload.problem || payload.causes)) {
      remoteData.value = payload
    } else if (Array.isArray(payload)) {
      const problem = payload[0]?.problem || '核心质量与事故致因分析'
      const catMap = new Map()
      payload.forEach((row) => {
        const cat = row.category || row.type || row.bone || '其他'
        const item = row.cause_item || row.item || row.title || row.name || ''
        if (!catMap.has(cat)) catMap.set(cat, [])
        if (item) catMap.get(cat).push(item)
      })
      remoteData.value = {
        problem,
        causes: Array.from(catMap.entries()).map(([category, items]) => ({ category, items }))
      }
    }
  } catch (err) {
    console.warn('[LcFishbone] fetch failed:', err)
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

// 默认演示数据：系统性能与服务可用性事故复盘 5M1E 鱼骨
const defaultSampleData = {
  problem: '系统接口响应延迟突增',
  causes: [
    {
      category: '人员 (Man)',
      items: ['新人压测配置参数过大', '慢SQL审核流程遗漏']
    },
    {
      category: '方法 (Method)',
      items: ['缺乏多级缓存预热策略', '数据库锁粒度过粗']
    },
    {
      category: '机器 (Machine)',
      items: ['从库磁盘 IOPS 达到上限', 'JVM GC 停顿时间过长']
    },
    {
      category: '物料 (Material)',
      items: ['上游数据批量导入过频', '单包报文体积超标']
    },
    {
      category: '环境 (Environment)',
      items: ['跨可用区专线出现网络抖动', '突发高并发流量峰值']
    },
    {
      category: '度量 (Measurement)',
      items: ['APM 告警阈值设定不敏感', '全链路追踪打点缺失']
    }
  ]
}
</script>

<style scoped>
.lc-fishbone-container {
  width: 100%;
  height: 100%;
}
.fishbone-tag-info {
  display: inline-flex;
  margin-right: 12px;
}
</style>
