<template>
  <div class="mindmap-container">
    <div class="view-controls">
      <el-button-group>
        <el-button size="small" icon="ZoomIn" @click="scale += 0.1" />
        <el-button size="small" icon="ZoomOut" @click="scale -= 0.1" />
        <el-button size="small" icon="FullScreen" @click="scale = 1" />
      </el-button-group>
    </div>
    
    <div class="canvas-wrapper" @mousedown="onMouseDown" @mousemove="onMouseMove" @mouseup="onMouseUp" @mouseleave="onMouseUp" @wheel.prevent="onWheel">
      <div class="canvas-inner" :style="{ transform: `translate(${translateX}px, ${translateY}px) scale(${scale})` }">
        <!-- 连线 (用 svg 模拟连线) -->
        <svg class="connections" v-if="processedData">
          <path v-for="(line, idx) in lines" :key="idx" :d="line.d" stroke="#cbd5e1" stroke-width="2" fill="none" />
        </svg>

        <!-- 节点 -->
        <div class="nodes" v-if="processedData">
          <div 
            v-for="node in renderNodes" 
            :key="node.id"
            class="mind-node"
            :class="['level-' + node.level, selectedId === node.id ? 'is-selected' : '']"
            :style="{ left: node.x + 'px', top: node.y + 'px' }"
            @click.stop="selectNode(node)"
          >
            <div class="node-content">
              <span class="node-label">{{ node.label }}</span>
              <div class="node-count" v-if="node.childrenCount">{{ node.childrenCount }}</div>
            </div>
          </div>
        </div>
        
        <div v-else class="empty-mindmap">
          <el-empty description="暂无节点数据" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, defineProps, defineEmits, onMounted } from 'vue'

const props = defineProps({
  data: {
    type: Array,
    default: () => []
  }
})

const emits = defineEmits(['node-click'])

const scale = ref(1)
const translateX = ref(100)
const translateY = ref(300)
const isDragging = ref(false)
const dragStartX = ref(0)
const dragStartY = ref(0)
const initX = ref(0)
const initY = ref(0)
const selectedId = ref(null)

const renderNodes = ref([])
const lines = ref([])

const processedData = computed(() => {
  return props.data && props.data.length > 0 ? props.data : null
})

watch(() => props.data, () => {
  layoutNodes()
}, { deep: true })

const selectNode = (node) => {
  selectedId.value = node.id
  emits('node-click', node.raw)
}

// 极其简易的树状布局算法 (为了演示效果)
const layoutNodes = () => {
  if (!props.data || props.data.length === 0) {
    renderNodes.value = []
    lines.value = []
    return
  }
  
  const nodes = []
  const links = []
  
  let currentY = 0
  
  const traverse = (treeList, level, x) => {
    const levelNodes = []
    treeList.forEach((item, index) => {
      const nodeId = item.id || `node_${Math.random()}`
      const node = {
        id: nodeId,
        label: item.nodeName || '未命名',
        level: level,
        childrenCount: item.children ? item.children.length : 0,
        x: x,
        y: currentY,
        raw: item
      }
      
      currentY += 80 // 纵向间距
      
      nodes.push(node)
      levelNodes.push(node)
      
      if (item.children && item.children.length > 0) {
        const childrenNodes = traverse(item.children, level + 1, x + 250) // 横向间距
        // 连线
        childrenNodes.forEach(child => {
          links.push({
            d: `M ${node.x + 120} ${node.y + 20} C ${node.x + 180} ${node.y + 20}, ${child.x - 60} ${child.y + 20}, ${child.x} ${child.y + 20}`
          })
        })
      }
    })
    return levelNodes
  }
  
  traverse(props.data, 0, 50)
  
  renderNodes.value = nodes
  lines.value = links
}

onMounted(() => {
  layoutNodes()
})

const onMouseDown = (e) => {
  isDragging.value = true
  dragStartX.value = e.clientX
  dragStartY.value = e.clientY
  initX.value = translateX.value
  initY.value = translateY.value
}

const onMouseMove = (e) => {
  if (!isDragging.value) return
  translateX.value = initX.value + (e.clientX - dragStartX.value)
  translateY.value = initY.value + (e.clientY - dragStartY.value)
}

const onMouseUp = () => {
  isDragging.value = false
}

const onWheel = (e) => {
  if (e.deltaY > 0) {
    scale.value = Math.max(0.3, scale.value - 0.1)
  } else {
    scale.value = Math.min(3, scale.value + 0.1)
  }
}
</script>

<style scoped>
.mindmap-container {
  width: 100%;
  height: 100%;
  position: relative;
  background: #f8fafc;
  overflow: hidden;
  border-radius: 12px;
}

.view-controls {
  position: absolute;
  top: 20px;
  right: 20px;
  z-index: 10;
  box-shadow: 0 4px 12px rgba(0,0,0,0.05);
  border-radius: 6px;
}

.canvas-wrapper {
  width: 100%;
  height: 100%;
  cursor: grab;
  position: relative;
}

.canvas-wrapper:active {
  cursor: grabbing;
}

.canvas-inner {
  position: absolute;
  top: 0;
  left: 0;
  transform-origin: 0 0;
  transition: transform 0.1s ease-out;
}

.connections {
  position: absolute;
  top: 0;
  left: 0;
  width: 5000px;
  height: 5000px;
  pointer-events: none;
}

.nodes {
  position: absolute;
  top: 0;
  left: 0;
}

.mind-node {
  position: absolute;
  padding: 10px 20px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 4px 6px -1px rgba(0,0,0,0.05);
  border: 1px solid #e2e8f0;
  cursor: pointer;
  transition: all 0.2s;
  min-width: 80px;
  max-width: 200px;
  user-select: none;
  z-index: 2;
}

.mind-node:hover {
  transform: scale(1.05);
  box-shadow: 0 10px 15px -3px rgba(0,0,0,0.1);
  border-color: #3b82f6;
  z-index: 3;
}

.mind-node.is-selected {
  border-color: #3b82f6;
  background: #eff6ff;
  box-shadow: 0 0 0 2px rgba(59,130,246,0.3);
}

.node-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.node-label {
  font-size: 14px;
  font-weight: 600;
  color: #334155;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.node-count {
  background: #f1f5f9;
  color: #64748b;
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 10px;
  font-weight: 700;
}

/* 根节点样式 */
.mind-node.level-0 {
  background: linear-gradient(135deg, #1e3a8a, #3b82f6);
  border: none;
  border-radius: 12px;
}
.mind-node.level-0 .node-label { color: #fff; font-size: 16px; }
.mind-node.level-0 .node-count { background: rgba(255,255,255,0.2); color: #fff; }

/* 一级节点样式 */
.mind-node.level-1 {
  border-color: #93c5fd;
  border-left: 4px solid #3b82f6;
}

/* 二级节点样式 */
.mind-node.level-2 {
  border-color: #cbd5e1;
  background: #f8fafc;
  font-size: 13px;
  padding: 8px 16px;
}
.mind-node.level-2 .node-label { color: #475569; font-size: 13px; }

.empty-mindmap {
  position: absolute;
  top: 300px;
  left: 300px;
}
</style>
