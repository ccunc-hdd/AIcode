<template>
  <div ref="wrapperRef" class="lc-graph-wrapper" :class="{ 'is-fullscreen': isFullscreen }" :style="{ height: isFullscreen ? '100vh' : height }">
    <!-- 顶部工具栏 -->
    <div v-if="showToolbar" class="lc-graph-toolbar">
      <div class="toolbar-left">
        <slot name="title">
          <span v-if="title" class="graph-title">{{ title }}</span>
        </slot>
      </div>
      <div class="toolbar-right">
        <slot name="toolbar-extra"></slot>
        <el-button-group size="small">
          <el-tooltip content="放大" placement="top">
            <el-button :icon="ZoomIn" @click="handleZoomIn" />
          </el-tooltip>
          <el-tooltip content="缩小" placement="top">
            <el-button :icon="ZoomOut" @click="handleZoomOut" />
          </el-tooltip>
          <el-tooltip content="适应画布" placement="top">
            <el-button :icon="Aim" @click="handleFitView" />
          </el-tooltip>
          <el-tooltip content="实际大小" placement="top">
            <el-button :icon="Refresh" @click="handleResetZoom" />
          </el-tooltip>
        </el-button-group>

        <el-button-group size="small" style="margin-left: 8px;">
          <el-tooltip content="导出为图片" placement="top">
            <el-button :icon="Download" @click="handleExportImage" />
          </el-tooltip>
          <el-tooltip :content="isFullscreen ? '退出全屏' : '全屏展示'" placement="top">
            <el-button :icon="FullScreen" @click="toggleFullscreen" />
          </el-tooltip>
        </el-button-group>
      </div>
    </div>

    <!-- 图渲染画布容器 -->
    <div class="lc-graph-container" v-loading="loading">
      <div v-if="!loading && isEmpty" class="empty-placeholder">
        <el-empty description="暂无图谱数据" :image-size="100" />
      </div>
      <div v-show="!isEmpty" ref="containerRef" class="graph-canvas-host"></div>
    </div>
  </div>
</template>

<script setup name="LcGraph">
import { ref, shallowRef, onMounted, onBeforeUnmount, nextTick, watch, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { ZoomIn, ZoomOut, Aim, Refresh, Download, FullScreen } from '@element-plus/icons-vue'
import { Graph } from '@antv/g6'

const props = defineProps({
  /** 图配置选项（透传给 G6 Graph 构造器） */
  options: {
    type: Object,
    default: () => ({})
  },
  /** 图数据源 { nodes: [], edges: [], combos: [] } */
  data: {
    type: Object,
    default: () => null
  },
  /** 画布高度 */
  height: {
    type: String,
    default: '500px'
  },
  /** 图表标题 */
  title: {
    type: String,
    default: ''
  },
  /** 是否展示顶部工具栏 */
  showToolbar: {
    type: Boolean,
    default: true
  },
  /** 是否加载中 */
  loading: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits([
  'ready',
  'node:click',
  'node:dblclick',
  'node:contextmenu',
  'edge:click',
  'canvas:click'
])

const wrapperRef = ref(null)
const containerRef = ref(null)
const isFullscreen = ref(false)

/**
 * 核心关键：必须使用 shallowRef 保存 G6 Graph 实例，避免 Vue 3 深度响应式 Proxy 劫持导致的卡顿与内存泄漏
 */
const graphInstance = shallowRef(null)

let resizeObserver = null

const isEmpty = computed(() => {
  if (!props.data) return true
  const nodes = props.data.nodes || []
  return nodes.length === 0
})

/** 初始化图实例 */
async function initGraph() {
  if (!containerRef.value) return

  const container = containerRef.value

  if (graphInstance.value) {
    try {
      graphInstance.value.destroy()
    } catch (_) {}
    graphInstance.value = null
  }
  // 清理容器内部残留画布，防止同一 DOM 复用时 G6 报 getTransformInstance 异常
  try {
    container.innerHTML = ''
  } catch (_) {}

  // 确保容器获得有效尺寸，若宽度尚未布局则延后一帧
  let width = container.clientWidth
  let height = container.clientHeight
  if (width <= 0 || height <= 0) {
    await nextTick()
    width = container.clientWidth || 800
    height = container.clientHeight || 500
  }

  // 默认合并基础配置
  const defaultOptions = {
    container,
    width,
    height,
    autoFit: 'view',
    animation: true,
    behaviors: ['drag-canvas', 'zoom-canvas', 'drag-element'],
    plugins: []
  }

  const finalOptions = {
    ...defaultOptions,
    ...props.options,
    container,
    width,
    height
  }

  try {
    const graph = new Graph(finalOptions)
    graphInstance.value = graph

    // 绑定基础事件监听
    graph.on('node:click', (e) => emit('node:click', e))
    graph.on('node:dblclick', (e) => emit('node:dblclick', e))
    graph.on('node:contextmenu', (e) => emit('node:contextmenu', e))
    graph.on('edge:click', (e) => emit('edge:click', e))
    graph.on('canvas:click', (e) => emit('canvas:click', e))

    if (props.data && !isEmpty.value) {
      graph.setData(props.data)
      await graph.render()
      try {
        await graph.fitView({ padding: 35 })
      } catch (_) {}
    }

    emit('ready', graph)
  } catch (error) {
    console.warn('[LcGraph] 渲染安全捕获:', error)
  }
}

/** 监听数据变化刷新 */
watch(
  () => props.data,
  async (newData) => {
    if (!graphInstance.value) {
      nextTick(() => initGraph())
      return
    }
    if (newData && !isEmpty.value) {
      graphInstance.value.setData(newData)
      await graphInstance.value.render()
      try {
        await graphInstance.value.fitView({ padding: 35 })
      } catch (_) {}
    } else {
      graphInstance.value.clear()
    }
  },
  { deep: true }
)

/** 监听配置（特别是布局 layout）变化动态更新 */
watch(
  () => props.options,
  async (newOpts) => {
    if (!graphInstance.value) {
      await initGraph()
      return
    }
    if (newOpts?.layout) {
      try {
        await graphInstance.value.setLayout(newOpts.layout)
        await graphInstance.value.render()
        try {
          await graphInstance.value.fitView({ padding: 35 })
        } catch (_) {}
        return
      } catch (_) {}
    }
    await initGraph()
  },
  { deep: true }
)

/** 响应式监听容器尺寸变化 */
function setupResizeObserver() {
  if (!containerRef.value || typeof ResizeObserver === 'undefined') return
  resizeObserver = new ResizeObserver((entries) => {
    for (const entry of entries) {
      const { width, height } = entry.contentRect
      if (width > 0 && height > 0 && graphInstance.value) {
        graphInstance.value.resize(width, height)
      }
    }
  })
  resizeObserver.observe(containerRef.value)
}

/** 工具栏操作 */
function handleZoomIn() {
  if (graphInstance.value) {
    graphInstance.value.zoomBy(1.2)
  }
}

function handleZoomOut() {
  if (graphInstance.value) {
    graphInstance.value.zoomBy(0.8)
  }
}

function handleFitView() {
  if (graphInstance.value) {
    graphInstance.value.fitView()
  }
}

function handleResetZoom() {
  if (graphInstance.value) {
    graphInstance.value.zoomTo(1)
    graphInstance.value.fitCenter()
  }
}

async function handleExportImage(filename = '图谱导出') {
  if (!graphInstance.value) return
  try {
    const dataURL = await graphInstance.value.toDataURL({ mode: 'viewport' })
    const link = document.createElement('a')
    link.download = `${filename}_${Date.now()}.png`
    link.href = dataURL
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    ElMessage.success('图谱导出成功')
  } catch (e) {
    console.error('导出图片失败:', e)
    ElMessage.error('导出图片失败')
  }
}

function toggleFullscreen() {
  isFullscreen.value = !isFullscreen.value
  nextTick(() => {
    if (graphInstance.value && containerRef.value) {
      graphInstance.value.resize(containerRef.value.clientWidth, containerRef.value.clientHeight)
      graphInstance.value.fitView()
    }
  })
}

onMounted(() => {
  nextTick(() => {
    initGraph()
    setupResizeObserver()
  })
})

onBeforeUnmount(() => {
  if (resizeObserver) {
    resizeObserver.disconnect()
    resizeObserver = null
  }
  if (graphInstance.value) {
    try {
      graphInstance.value.destroy()
    } catch (_) {}
    graphInstance.value = null
  }
})

// 向父组件暴露方法
defineExpose({
  getGraph: () => graphInstance.value,
  fitView: handleFitView,
  zoomIn: handleZoomIn,
  zoomOut: handleZoomOut,
  exportImage: handleExportImage,
  renderData: async (data) => {
    if (graphInstance.value) {
      graphInstance.value.setData(data)
      await graphInstance.value.render()
    }
  }
})
</script>

<style scoped>
.lc-graph-wrapper {
  position: relative;
  display: flex;
  flex-direction: column;
  width: 100%;
  background: #ffffff;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  overflow: hidden;
  box-sizing: border-box;
}

.lc-graph-wrapper.is-fullscreen {
  position: fixed;
  top: 0;
  left: 0;
  width: 100vw !important;
  height: 100vh !important;
  z-index: 3000;
  border-radius: 0;
  border: none;
}

.lc-graph-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 16px;
  background: #f8fafc;
  border-bottom: 1px solid #ebeef5;
  user-select: none;
}

.graph-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.lc-graph-container {
  position: relative;
  flex: 1;
  width: 100%;
  min-height: 200px;
  overflow: hidden;
}

.empty-placeholder {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
}

.graph-canvas-host {
  width: 100%;
  height: 100%;
  position: relative;
}
</style>
