<template>
  <div class="component-actions" @click.stop>
    <div
      class="action-btn move-btn"
      title="按住拖拽调整顺序"
      draggable="true"
      @dragstart.stop="handleDragStart"
      @dragend.stop="handleDragEnd"
    >
      <el-icon><Rank /></el-icon>
    </div>
    <div class="action-btn up-btn" title="上移" @click="handleMoveUp">
      <el-icon><Top /></el-icon>
    </div>
    <div class="action-btn down-btn" title="下移" @click="handleMoveDown">
      <el-icon><Bottom /></el-icon>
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
import { Rank, Top, Bottom, CopyDocument, Delete } from '@element-plus/icons-vue'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useVisualizationDesignerStore } from '../../stores/visualizationDesignerStore'

const props = defineProps<{
  id: string
}>()

const store = useVisualizationDesignerStore()

function handleDragStart(event: DragEvent) {
  if (event.dataTransfer) {
    const payload = JSON.stringify({
      isMove: true,
      sourceId: props.id
    })
    event.dataTransfer.setData('application/json', payload)
    event.dataTransfer.setData('text/plain', payload)
    event.dataTransfer.effectAllowed = 'all'
  }
}

function handleDragEnd() {
  // 拖拽结束
}

function handleMoveUp() {
  store.moveStep(props.id, 'up')
}

function handleMoveDown() {
  store.moveStep(props.id, 'down')
}

function handleClone() {
  store.cloneComponent(props.id)
}

function handleDelete() {
  ElMessageBox.confirm('确定要删除该组件吗？删除后不可恢复。', '删除确认', {
    confirmButtonText: '确定删除',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    store.removeComponent(props.id)
    ElMessage.success('组件已成功删除')
  }).catch(() => {})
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
.move-btn:active {
  cursor: grabbing;
}
.delete-btn:hover {
  background-color: #ef4444;
}
</style>
