<template>
  <div class="component-lib-panel">
    <el-collapse v-model="activeCategories">
      <el-collapse-item
        v-for="cat in defaultComponentCategories"
        :key="cat.name"
        :title="cat.title"
        :name="cat.name"
      >
        <div class="component-grid">
          <div
            v-for="(item, idx) in cat.list"
            :key="idx"
            class="component-card"
            draggable="true"
            @dragstart="handleDragStart($event, item)"
            @click="handleClickAdd(item)"
          >
            <el-icon class="card-icon"><component :is="getIcon(item.displayType)" /></el-icon>
            <span class="card-label">{{ item.nameDisplay }}</span>
          </div>
        </div>
      </el-collapse-item>
    </el-collapse>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { defaultComponentCategories } from './componentData'
import { useVisualizationDesignerStore } from '../../stores/visualizationDesignerStore'
import type { ComponentItem } from '../../types/designer'
import {
  Document,
  FolderOpened,
  Tickets,
  Calendar,
  Picture,
  Upload,
  PieChart,
  Operation,
  EditPen
} from '@element-plus/icons-vue'

const store = useVisualizationDesignerStore()
const activeCategories = ref(['layout', 'input', 'select', 'charts'])

function handleDragStart(event: DragEvent, item: Partial<ComponentItem>) {
  if (event.dataTransfer) {
    event.dataTransfer.setData('application/json', JSON.stringify(item))
    event.dataTransfer.effectAllowed = 'copy'
  }
}

function handleClickAdd(item: Partial<ComponentItem>) {
  store.addComponent(item)
}

function getIcon(displayType?: string) {
  if (!displayType) return Document
  if (['canvas', 'tabs', 'cards', 'collapse'].includes(displayType)) return FolderOpened
  if (['string', 'text', 'int', 'float'].includes(displayType)) return EditPen
  if (['select', 'radio', 'checkbox', 'switch'].includes(displayType)) return Tickets
  if (['date', 'datetime'].includes(displayType)) return Calendar
  if (['img', 'imgs', 'image'].includes(displayType)) return Picture
  if (['file', 'files'].includes(displayType)) return Upload
  if (['barchart', 'linechart', 'piechart'].includes(displayType)) return PieChart
  return Operation
}
</script>

<style scoped>
.component-lib-panel {
  padding: 10px;
  user-select: none;
}
.component-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
  padding: 4px 0;
}
.component-card {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 10px;
  background-color: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  cursor: grab;
  font-size: 13px;
  color: #334155;
  transition: all 0.2s ease;
}
.component-card:hover {
  background-color: #eff6ff;
  border-color: #3b82f6;
  color: #1d4ed8;
  transform: translateY(-1px);
  box-shadow: 0 2px 6px rgba(59, 130, 246, 0.12);
}
.card-icon {
  font-size: 15px;
}
.card-label {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
