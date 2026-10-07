<template>
  <div class="lc-x6-designer" :class="{ 'is-readonly': isReadonly }" v-loading="loading">
    <div v-if="title" class="lc-x6-title">{{ title }}</div>
    <div class="lc-x6-body">
      <!-- 左侧节点面板：按住拖入画布 -->
      <div v-if="!isReadonly && paletteNodes.length" class="lc-x6-palette">
        <div class="lc-x6-palette-head">节点</div>
        <div
          v-for="item in paletteNodes"
          :key="item.type"
          class="lc-x6-palette-item"
          :style="{ borderLeftColor: item.color || '#409eff' }"
          @mousedown="startDrag(item, $event)"
        >
          {{ item.label || item.type }}
        </div>
      </div>

      <div class="lc-x6-canvas-wrap">
        <div class="lc-x6-toolbar">
          <el-button-group v-if="!isReadonly">
            <el-button size="small" :disabled="!canUndo" @click="undo">撤销</el-button>
            <el-button size="small" :disabled="!canRedo" @click="redo">重做</el-button>
          </el-button-group>
          <el-button-group>
            <el-button size="small" @click="zoomIn">放大</el-button>
            <el-button size="small" @click="zoomOut">缩小</el-button>
            <el-button size="small" @click="fitCanvas">适应</el-button>
          </el-button-group>
          <el-button v-if="!isReadonly" size="small" type="danger" plain :disabled="!hasSelection" @click="removeSelected">删除选中</el-button>
          <el-button v-if="!isReadonly" size="small" plain @click="clearCanvas">清空</el-button>
          <span class="lc-x6-spacer"></span>
          <span class="lc-x6-stat">{{ nodeCount }} 节点 / {{ edgeCount }} 连线</span>
          <el-button v-if="!isReadonly && showSave" size="small" type="primary" :loading="saving" @click="handleSave">保存</el-button>
        </div>
        <div ref="canvasRef" class="lc-x6-canvas" :style="{ height }"></div>
        <div v-if="minimap" ref="minimapRef" class="lc-x6-minimap"></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

/**
 * LcX6Designer 可视化操作设计器（AntV X6）
 *
 * 用途：在低代码页面中提供「拖拉拽」的可视化操作区（流程编排 / 拓扑配置 / 节点关系维护），
 * 并把画布数据保存回关联的模块表单记录，实现可视化操作与模块表单数据的关联。
 *
 * 数据约定：
 * - 图数据以 JSON 字符串写入 props.tableName 对应物理表的 props.graphField 字段（默认 graph_json）；
 * - 有 props.id 走 PUT /lowCode/data/{table}/{id}（更新），无 id 走 POST /lowCode/data/{table}（新增）。
 */
const props = defineProps({
  /** 关联的模块物理表名（图数据写入该表） */
  tableName: { type: String, default: '' },
  /** 关联的模块表单数据 ID；为空表示新增 */
  id: { type: [String, Number], default: undefined },
  /** 图数据存储字段名（需为物理表中已存在的长文本字段） */
  graphField: { type: String, default: 'graph_json' },
  /** 左侧可拖拽节点类型：[{ type, label, color, width, height }] */
  nodeTypes: { type: Array, default: () => [] },
  /** 标题 */
  title: { type: String, default: '' },
  /** 画布高度 */
  height: { type: String, default: '560px' },
  /** 模式：edit 可编辑 / view 只读 */
  mode: { type: String, default: 'edit' },
  /** 是否展示保存按钮 */
  showSave: { type: Boolean, default: true },
  /** 是否强制只读 */
  readonly: { type: Boolean, default: false },
  /** 是否展示缩略图 */
  minimap: { type: Boolean, default: false },
  /** 保存时附加写入的其它业务字段 */
  extraData: { type: Object, default: () => ({}) }
})
const emit = defineEmits(['save', 'success', 'change', 'node-click'])

const isReadonly = computed(() => props.readonly || props.mode === 'view')
const paletteNodes = computed(() => (Array.isArray(props.nodeTypes) ? props.nodeTypes.filter(Boolean) : []))

const canvasRef = ref(null)
const minimapRef = ref(null)
const loading = ref(false)
const saving = ref(false)
const canUndo = ref(false)
const canRedo = ref(false)
const hasSelection = ref(false)
const nodeCount = ref(0)
const edgeCount = ref(0)

let X6Lib = null
let graph = null
let dnd = null
let historyPlugin = null

/** X6 由宿主应用空闲时挂到 window（与 echarts 同款）；未就绪时按需动态加载本包 */
async function ensureX6() {
  if (X6Lib) return X6Lib
  X6Lib = window.X6 || window.__HC_X6__ || null
  if (!X6Lib) {
    const mod = await import('@antv/x6')
    X6Lib = mod
  }
  return X6Lib
}

const PORT_GROUPS = {
  top: { position: 'top', attrs: { circle: { r: 4, magnet: true, stroke: '#409eff', strokeWidth: 1, fill: '#fff' } } },
  right: { position: 'right', attrs: { circle: { r: 4, magnet: true, stroke: '#409eff', strokeWidth: 1, fill: '#fff' } } },
  bottom: { position: 'bottom', attrs: { circle: { r: 4, magnet: true, stroke: '#409eff', strokeWidth: 1, fill: '#fff' } } },
  left: { position: 'left', attrs: { circle: { r: 4, magnet: true, stroke: '#409eff', strokeWidth: 1, fill: '#fff' } } }
}

function buildNode(item, x, y) {
  const color = item.color || '#409eff'
  return graph.createNode({
    shape: 'rect',
    x,
    y,
    width: item.width || 150,
    height: item.height || 48,
    label: item.label || item.type,
    attrs: {
      body: { fill: '#f0f5ff', stroke: color, strokeWidth: 1, rx: 8, ry: 8 },
      label: { fill: '#303133', fontSize: 13 }
    },
    ports: {
      groups: PORT_GROUPS,
      items: [{ group: 'top' }, { group: 'right' }, { group: 'bottom' }, { group: 'left' }]
    },
    data: { nodeType: item.type }
  })
}

function refreshStat() {
  if (!graph) return
  nodeCount.value = graph.getNodes().length
  edgeCount.value = graph.getEdges().length
  hasSelection.value = graph.getSelectedCells().length > 0
  if (historyPlugin) {
    canUndo.value = historyPlugin.canUndo()
    canRedo.value = historyPlugin.canRedo()
  }
}

async function initGraph() {
  const lib = await ensureX6()
  const { Graph, Selection, Snapline, Keyboard, History, Clipboard, Transform, Dnd, MiniMap } = lib
  if (!canvasRef.value) return

  graph = new Graph({
    container: canvasRef.value,
    autoResize: true,
    /** 只读模式禁止拖动节点 / 改连线 */
    interacting: !isReadonly.value,
    background: { color: '#fafbfc' },
    grid: { visible: true, type: 'dot', size: 12, args: { color: '#e3e8ef', thickness: 1 } },
    panning: true,
    mousewheel: { enabled: true, modifiers: ['ctrl', 'meta'], minScale: 0.3, maxScale: 2.5 },
    connecting: {
      router: 'orth',
      connector: { name: 'rounded', args: { radius: 8 } },
      anchor: 'center',
      connectionPoint: 'boundary',
      allowBlank: false,
      allowLoop: false,
      snap: { radius: 24 },
      highlight: true,
      createEdge() {
        return graph.createEdge({
          attrs: {
            line: { stroke: '#409eff', strokeWidth: 2, targetMarker: { name: 'block', width: 10, height: 7 } }
          }
        })
      }
    }
  })

  if (!isReadonly.value) {
    graph.use(new Selection({ enabled: true, multiple: true, rubberband: true, showNodeSelectionBox: true }))
    graph.use(new Snapline({ enabled: true }))
    graph.use(new Keyboard({ enabled: true, global: false }))
    historyPlugin = new History({ enabled: true })
    graph.use(historyPlugin)
    graph.use(new Clipboard({ enabled: true }))
    graph.use(new Transform({ resizing: true }))
    dnd = new Dnd({ target: graph, scaled: false })
    if (props.minimap && minimapRef.value) {
      graph.use(new MiniMap({ container: minimapRef.value, width: 180, height: 120, padding: 8 }))
    }
  }

  graph.on('node:click', ({ node }) => emit('node-click', node.getData()))
  graph.on('node:dblclick', ({ node }) => {
    if (isReadonly.value) return
    const current = node.attr('label/text') || ''
    const next = window.prompt('节点名称', current)
    if (next != null && next !== '') node.attr('label/text', next)
  })
  graph.on('cell:added', refreshStat)
  graph.on('cell:removed', refreshStat)
  graph.on('selection:changed', refreshStat)
  graph.on('history:undo', refreshStat)
  graph.on('history:redo', refreshStat)
  graph.on('edge:connected', refreshStat)
  graph.on('node:change:data', () => emit('change', graph.toJSON()))

  refreshStat()
}

/** 解析后端返回的图数据（兼容 JSON 字符串与对象） */
function parseGraphJson(raw) {
  if (raw == null || raw === '') return null
  if (typeof raw === 'object') return raw
  try {
    const parsed = JSON.parse(String(raw))
    return parsed && typeof parsed === 'object' ? parsed : null
  } catch (e) {
    console.warn('[LcX6Designer] 图数据解析失败，已忽略', e)
    return null
  }
}

async function loadGraph() {
  if (!graph) return
  const json = await fetchGraphJson()
  graph.fromJSON(json || { cells: [] })
  refreshStat()
}

async function fetchGraphJson() {
  if (!props.tableName || props.id == null || props.id === '' || !props.graphField) return null
  loading.value = true
  try {
    const res = await request({ url: `/lowCode/data/${props.tableName}/${props.id}`, method: 'get' })
    if (res && res.code === 200 && res.data) {
      return parseGraphJson(res.data[props.graphField])
    }
    return null
  } catch (e) {
    console.error('[LcX6Designer] 加载图数据失败', e)
    return null
  } finally {
    loading.value = false
  }
}

function startDrag(item, e) {
  if (isReadonly.value || !dnd || !graph) return
  dnd.start(buildNode(item, 0, 0), e)
}

async function handleSave() {
  if (!graph) return
  if (!props.tableName) {
    ElMessage.warning('未配置关联的模块表，无法保存')
    return
  }
  const graphJson = graph.toJSON()
  const payload = { ...props.extraData, [props.graphField]: JSON.stringify(graphJson) }
  saving.value = true
  try {
    const hasId = props.id != null && props.id !== ''
    const res = hasId
      ? await request({ url: `/lowCode/data/${props.tableName}/${props.id}`, method: 'put', data: payload })
      : await request({ url: `/lowCode/data/${props.tableName}`, method: 'post', data: payload })
    if (res && res.code === 200) {
      ElMessage.success('保存成功')
      const recordId = hasId ? props.id : (res.data?.id || res.data)
      emit('save', { graph: graphJson, recordId })
      emit('success', recordId)
    } else {
      ElMessage.error((res && res.msg) || '保存失败')
    }
  } catch (e) {
    console.error('[LcX6Designer] 保存失败', e)
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

function undo() {
  historyPlugin && historyPlugin.undo()
  refreshStat()
}

function redo() {
  historyPlugin && historyPlugin.redo()
  refreshStat()
}

function zoomIn() {
  graph && graph.zoom(0.1)
}

function zoomOut() {
  graph && graph.zoom(-0.1)
}

function fitCanvas() {
  graph && graph.zoomToFit({ padding: 24, maxScale: 1.2 })
}

function removeSelected() {
  if (!graph) return
  const cells = graph.getSelectedCells()
  if (cells.length) graph.removeCells(cells)
  refreshStat()
}

function clearCanvas() {
  if (!graph) return
  graph.clearCells()
  refreshStat()
}

/** 供父页面调用：取当前图数据 */
function getGraphJson() {
  return graph ? graph.toJSON() : null
}

defineExpose({ getGraphJson, fitCanvas, clearCanvas })

onMounted(async () => {
  await nextTick()
  await initGraph()
  await loadGraph()
})

onBeforeUnmount(() => {
  if (graph) {
    graph.dispose()
    graph = null
  }
  dnd = null
  historyPlugin = null
})

watch(() => [props.id, props.tableName], async () => {
  await loadGraph()
})
</script>

<style scoped>
.lc-x6-designer {
  width: 100%;
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-light);
  border-radius: 12px;
  padding: 16px;
  box-sizing: border-box;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.03);
}
.lc-x6-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  margin-bottom: 12px;
  padding-left: 8px;
  border-left: 4px solid var(--el-color-primary);
}
.lc-x6-body {
  display: flex;
  gap: 12px;
  align-items: stretch;
}
.lc-x6-palette {
  width: 150px;
  min-width: 150px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  background: #fafbfc;
  padding: 8px;
  max-height: 640px;
  overflow-y: auto;
}
.lc-x6-palette-head {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  margin-bottom: 8px;
  padding-left: 2px;
}
.lc-x6-palette-item {
  height: 36px;
  line-height: 34px;
  padding: 0 10px;
  margin-bottom: 8px;
  background: #fff;
  border: 1px solid var(--el-border-color-light);
  border-left-width: 3px;
  border-radius: 6px;
  font-size: 13px;
  color: var(--el-text-color-regular);
  cursor: grab;
  user-select: none;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: all 0.2s;
}
.lc-x6-palette-item:hover {
  border-color: var(--el-color-primary);
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.16);
}
.lc-x6-canvas-wrap {
  flex: 1;
  min-width: 0;
}
.lc-x6-toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 8px;
}
.lc-x6-spacer {
  flex: 1;
}
.lc-x6-stat {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.lc-x6-canvas {
  width: 100%;
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  overflow: hidden;
}
.lc-x6-minimap {
  margin-top: 8px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  overflow: hidden;
}
</style>
