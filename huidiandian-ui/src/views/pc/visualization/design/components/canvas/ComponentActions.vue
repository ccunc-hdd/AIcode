<template>
  <div class="component-actions" @click.stop>
    <div class="action-btn move-btn" title="拖拽移动">
      <el-icon><Rank /></el-icon>
    </div>
    <div class="action-btn copy-btn" title="复制组件" @click="handleClone">
      <el-icon><CopyDocument /></el-icon>
    </div>
    <div class="action-btn delete-btn" title="删除组件" @click="handleDelete">
      <el-icon><Delete /></el-icon>
    </div>
  </div>
</template>

<script setup lang="ts">
import { Rank, CopyDocument, Delete } from '@element-plus/icons-vue'
import { useVisualizationDesignerStore } from '../../stores/visualizationDesignerStore'

const props = defineProps<{
  id: string
}>()

const store = useVisualizationDesignerStore()

function handleClone() {
  store.cloneComponent(props.id)
}

function handleDelete() {
  store.removeComponent(props.id)
}
</script>

<style scoped>
.component-actions {
  position: absolute;
  right: 0;
  top: -26px;
  height: 26px;
  background-color: #3b82f6;
  border-radius: 4px 4px 0 0;
  display: flex;
  align-items: center;
  padding: 0 4px;
  gap: 2px;
  z-index: 50;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.15);
}
.action-btn {
  width: 22px;
  height: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  cursor: pointer;
  border-radius: 2px;
  font-size: 13px;
  transition: background-color 0.15s ease;
}
.action-btn:hover {
  background-color: rgba(255, 255, 255, 0.25);
}
.move-btn {
  cursor: grab;
}
.delete-btn:hover {
  background-color: #ef4444;
}
</style>
