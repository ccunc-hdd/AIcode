<template>
  <el-card
    class="cards-container-box"
    :shadow="item.props?.shadow || 'always'"
    :style="cardStyle"
  >
    <template #header>
      <div class="card-header">
        <span>{{ item.props?.header || '卡片标题' }}</span>
      </div>
    </template>
    <div
      class="card-body-dropzone"
      @dragover.prevent
      @drop.stop="handleDrop"
    >
      <div v-if="!item.children || item.children.length === 0" class="empty-card-tip">
        卡片内容区（拖拽组件至此处）
      </div>
      <div v-else class="children-layout">
        <slot />
      </div>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { ComponentItem } from '../../../types/designer'
import { useVisualizationDesignerStore } from '../../../stores/visualizationDesignerStore'

const props = defineProps<{
  item: ComponentItem
}>()

const store = useVisualizationDesignerStore()

const cardStyle = computed(() => {
  return {
    backgroundColor: props.item.style?.['background-color'] || '#ffffff',
    borderRadius: props.item.style?.['border-radius'] || '6px',
    boxShadow: props.item.style?.['box-shadow'] || 'none'
  }
})

function handleDrop(event: DragEvent) {
  const json = event.dataTransfer?.getData('application/json')
  if (json) {
    try {
      const data = JSON.parse(json)
      store.addComponent(data, props.item.i)
    } catch (e) {
      console.error('Cards 拖放失败:', e)
    }
  }
}
</script>

<style scoped>
.cards-container-box {
  width: 100%;
}
.card-header {
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
}
.card-body-dropzone {
  min-height: 80px;
  padding: 4px;
}
.empty-card-tip {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 60px;
  color: #94a3b8;
  font-size: 13px;
  border: 1px dashed #e2e8f0;
  border-radius: 4px;
}
.children-layout {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
</style>
