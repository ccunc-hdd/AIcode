<template>
  <el-collapse v-model="activeCollapse" class="collapse-container-box">
    <el-collapse-item :title="item.props?.title || '折叠面板'" name="panel1">
      <div
        class="collapse-body-dropzone"
        :class="{ 'is-inner-dragover': isDragOver }"
        @dragover.prevent.stop="handleDragOver"
        @dragleave.stop="handleDragLeave"
        @drop.prevent.stop="handleDrop"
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
import { ref } from 'vue'
import type { ComponentItem } from '../../../types/designer'
import { useVisualizationDesignerStore } from '../../../stores/visualizationDesignerStore'

const props = defineProps<{
  item: ComponentItem
}>()

const store = useVisualizationDesignerStore()
const activeCollapse = ref(['panel1'])
const isDragOver = ref(false)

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
  border-radius: 4px;
  transition: all 0.2s ease;
}
.collapse-body-dropzone.is-inner-dragover {
  border: 2px dashed #3b82f6 !important;
  background-color: #eff6ff !important;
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
  pointer-events: none;
  user-select: none;
}
.children-layout {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
</style>
