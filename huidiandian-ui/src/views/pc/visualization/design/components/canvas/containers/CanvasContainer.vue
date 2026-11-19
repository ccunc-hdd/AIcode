<template>
  <div
    class="canvas-container-box"
    :style="containerStyle"
    @dragover.prevent
    @drop.stop="handleDrop"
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
import { computed } from 'vue'
import type { ComponentItem } from '../../../types/designer'
import { useVisualizationDesignerStore } from '../../../stores/visualizationDesignerStore'

const props = defineProps<{
  item: ComponentItem
}>()

const store = useVisualizationDesignerStore()

const containerStyle = computed(() => {
  return {
    backgroundColor: props.item.style?.['background-color'] || '#ffffff',
    boxShadow: props.item.style?.['box-shadow'] || 'none',
    borderRadius: props.item.style?.['border-radius'] || '6px',
    padding: props.item.style?.padding || '12px',
    minHeight: (props.item.props?.bodyHeight || 120) + 'px'
  }
})

function handleDrop(event: DragEvent) {
  const json = event.dataTransfer?.getData('application/json')
  if (json) {
    try {
      const data = JSON.parse(json)
      store.addComponent(data, props.item.i)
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
  transition: border-color 0.2s ease;
}
.canvas-container-box:hover {
  border-color: #3b82f6;
}
.empty-container-tip {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 80px;
  color: #94a3b8;
  font-size: 13px;
}
.children-layout {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
</style>
