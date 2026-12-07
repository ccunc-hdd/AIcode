<template>
  <div class="lc-pipeline-graph-container">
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
        <div class="pipeline-summary-bar">
          <span class="p-badge success">● 成功: {{ stats.success }}</span>
          <span class="p-badge running">● 执行中: {{ stats.running }}</span>
          <span class="p-badge pending">● 等待: {{ stats.pending }}</span>
          <span class="p-badge failed" v-if="stats.failed > 0">● 失败: {{ stats.failed }}</span>
        </div>
      </template>
    </lc-graph>
  </div>
</template>

<script setup name="LcPipelineGraph">
import { ref, computed, watch, onMounted } from 'vue'
import LcGraph from './LcGraph.vue'
import request from '@/utils/request'

const props = defineProps({
  /** 流水线阶段数据：[{ id, stage, title, status: 'success'|'running'|'pending'|'failed', duration, user }] */
  data: {
    type: Array,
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
    default: '480px'
  },
  /** 标题 */
  title: {
    type: String,
    default: '业务推进与自动化交付流水线'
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

const STATUS_CONFIG = {
  success: { bg: '#ecfdf5', border: '#10b981', text: '#065f46', icon: '✔ 成功' },
  running: { bg: '#eff6ff', border: '#3b82f6', text: '#1e40af', icon: '⏳ 执行中' },
  pending: { bg: '#f8fafc', border: '#cbd5e1', text: '#64748b', icon: '⏸ 待触发' },
  failed: { bg: '#fef2f2', border: '#ef4444', text: '#991b1b', icon: '✕ 失败' }
}

const stats = computed(() => {
  const list = Array.isArray(activeData.value) ? activeData.value : []
  return {
    success: list.filter(i => i.status === 'success').length,
    running: list.filter(i => i.status === 'running').length,
    pending: list.filter(i => i.status === 'pending' || !i.status).length,
    failed: list.filter(i => i.status === 'failed').length
  }
})

const computedGraphData = computed(() => {
  const list = Array.isArray(activeData.value) ? activeData.value : []
  const nodes = []
  const edges = []

  list.forEach((step, idx) => {
    const id = String(step.id || `step-${idx}`)
    const status = step.status || 'pending'
    const conf = STATUS_CONFIG[status] || STATUS_CONFIG.pending

    nodes.push({
      id,
      data: step,
      style: {
        type: 'rect',
        size: [150, 68],
        fill: conf.bg,
        stroke: conf.border,
        lineWidth: status === 'running' ? 2.5 : 1.5,
        radius: 8,
        labelText: `${step.stage || `阶段 ${idx + 1}`}\n${step.title || ''}\n${conf.icon} · ${step.duration || '-'}`,
        labelPlacement: 'center',
        labelFontSize: 11,
        labelFill: conf.text,
        labelFontWeight: 500,
        labelLineHeight: 18
      }
    })

    if (idx > 0) {
      const prevId = String(list[idx - 1].id || `step-${idx - 1}`)
      const prevStatus = list[idx - 1].status
      const edgeColor = prevStatus === 'success' ? '#10b981' : (prevStatus === 'running' ? '#3b82f6' : '#cbd5e1')

      edges.push({
        id: `e-${prevId}-${id}`,
        source: prevId,
        target: id,
        style: {
          lineWidth: 2,
          stroke: edgeColor,
          endArrow: true,
          lineDash: prevStatus === 'pending' ? [4, 4] : undefined
        }
      })
    }
  })

  return { nodes, edges }
})

const graphOptions = computed(() => ({
  autoFit: 'view',
  padding: [40, 40, 40, 40],
  node: {
    type: 'rect'
  },
  layout: {
    type: 'dagre',
    rankdir: 'LR',
    align: 'DL',
    nodesep: 30,
    ranksep: 70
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
    if (Array.isArray(payload)) {
      remoteData.value = payload
    } else if (payload && typeof payload === 'object') {
      const arr = payload.steps || payload.records || payload.list || payload.data
      if (Array.isArray(arr)) {
        remoteData.value = arr
      }
    }
  } catch (err) {
    console.warn('[LcPipelineGraph] fetch failed:', err)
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

// 默认演示数据：某核心功能从代码提交到生产灰度的全套流水线
const defaultSampleData = [
  { id: '1', stage: '01. 源码检测', title: 'Sonar 代码质量门禁', status: 'success', duration: '45秒' },
  { id: '2', stage: '02. 单元测试', title: 'Maven 自动化回归测试', status: 'success', duration: '2分10秒' },
  { id: '3', stage: '03. 镜像构建', title: 'Docker 镜像打包上传', status: 'success', duration: '1分25秒' },
  { id: '4', stage: '04. 安全巡检', title: '依赖漏洞与容器扫描', status: 'running', duration: '运行中 30s' },
  { id: '5', stage: '05. 预发部署', title: 'K8s 准生产集群部署', status: 'pending', duration: '待执行' },
  { id: '6', stage: '06. 流量灰度', title: '10% 生产金丝雀切流', status: 'pending', duration: '待执行' }
]
</script>

<style scoped>
.lc-pipeline-graph-container {
  width: 100%;
  height: 100%;
}
.pipeline-summary-bar {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-right: 12px;
  font-size: 11px;
}
.p-badge {
  padding: 2px 8px;
  border-radius: 12px;
}
.p-badge.success { background: #ecfdf5; color: #047857; }
.p-badge.running { background: #eff6ff; color: #1d4ed8; }
.p-badge.pending { background: #f8fafc; color: #64748b; }
.p-badge.failed { background: #fef2f2; color: #b91c1c; }
</style>
