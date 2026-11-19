<template>
  <el-collapse class="collapse-container-box">
    <el-collapse-item :title="item.props?.title || '折叠面板'">
      <div
        class="collapse-body-dropzone"
        @dragover.prevent
        @drop.stop="handleDrop"
      >
        <div v-if="!item.children || item.children.length === 0" class="empty-collapse-tip">
          面板内容区（拖拽组件至此处）
        </div>
        <div v-else class="children-layout">
          <slot />
        </div>
      </div>
    </el-collapse-item>
  </el-collapse>
</template>

<script setup lang="ts">
import type { ComponentItem } from '../../../types/designer'
import { useVisualizationDesignerStore } from '../../../stores/visualizationDesignerStore'

const props = defineProps<{
  item: ComponentItem
}>()

const store = useVisualizationDesignerStore()

function handleDrop(event: DragEvent) {
  const json = event.dataTransfer?.getData('application/json')
  if (json) {
    try {
      const data = JSON.parse(json)
      store.addComponent(data, props.item.i)
    } catch (e) {
      console.error('Collapse 拖放失败:', e)
    }
  }
}
</script>

<style scoped>
.collapse-container-box {
  width: 100%;
}
.collapse-body-dropzone {
  min-height: 70px;
  padding: 4px;
}
.empty-collapse-tip {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 50px;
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
