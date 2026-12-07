<template>
  <div
    class="canvas-container-box"
    :class="{ 'is-inner-dragover': isDragOver }"
    :style="containerStyle"
    @dragover.prevent.stop="handleDragOver"
    @dragleave.stop="handleDragLeave"
    @drop.prevent.stop="handleDrop"
  >
    <div v-if="!item.children || item.children.length === 0" class="empty-container-tip">
      画布容器（拖拽组件至此处）
    </div>
    <div v-else class="children-layout">
      <slot />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import type { ComponentItem } from '../../../types/designer'
import { useVisualizationDesignerStore } from '../../../stores/visualizationDesignerStore'

const props = defineProps<{
  item: ComponentItem
}>()

const store = useVisualizationDesignerStore()
const isDragOver = ref(false)

const containerStyle = computed(() => {
  return {
    backgroundColor: props.item.style?.['background-color'] || '#ffffff',
    boxShadow: props.item.style?.['box-shadow'] || 'none',
    borderRadius: props.item.style?.['border-radius'] || '6px',
    padding: props.item.style?.padding || '12px',
    minHeight: (props.item.props?.bodyHeight || 120) + 'px'
  }
})

function handleDragOver(event: DragEvent) {
  if (event.dataTransfer) {
    event.dataTransfer.dropEffect = 'move'
  }
  isDragOver.value = true
}

function handleDragLeave() {
  isDragOver.value = false
}

function handleDrop(event: DragEvent) {
  isDragOver.value = false
  const json = event.dataTransfer?.getData('application/json') || event.dataTransfer?.getData('text/plain')
  if (json) {
    try {
      const data = JSON.parse(json)
      if (data.isMove && data.sourceId) {
        store.moveToContainer(data.sourceId, props.item.i)
      } else {
        store.addComponent(data, props.item.i)
      }
    } catch (e) {
      console.error('拖放解析失败:', e)
    }
  }
}
</script>

<style scoped>
.canvas-container-box {
  width: 100%;
  border: 1px dashed #cbd5e1;
  transition: all 0.2s ease;
  box-sizing: border-box;
}
.canvas-container-box:hover {
  border-color: #3b82f6;
}
.canvas-container-box.is-inner-dragover {
  border: 2px dashed #3b82f6 !important;
  background-color: #eff6ff !important;
}
.empty-container-tip {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 80px;
  color: #94a3b8;
  font-size: 13px;
  pointer-events: none;
  user-select: none;
}
.children-layout {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
</style>
