<template>
  <div class="model-column-panel">
    <div class="panel-header">
      <span class="title">已创建物理字段</span>
      <el-button link type="primary" size="small" @click="fetchColumns">刷新</el-button>
    </div>

    <div v-if="loading" class="loading-state">
      <el-skeleton :rows="4" animated />
    </div>

    <div v-else-if="columns.length === 0" class="empty-state">
      <el-empty description="当前模型未检测到字段" :image-size="60" />
    </div>

    <div v-else class="column-list">
      <div
        v-for="col in columns"
        :key="col.columnName"
        class="column-item"
        draggable="true"
        @dragstart="handleDragStart($event, col)"
        @click="handleClickAdd(col)"
      >
        <div class="col-main">
          <span class="col-name">{{ col.nameDisplay || col.columnName }}</span>
          <span class="col-key">({{ col.columnName }})</span>
        </div>
        <el-tag size="small" type="info">{{ col.displayType || 'string' }}</el-tag>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { getModelColumns } from '@/api/visualization/design'
import { useVisualizationDesignerStore } from '../../stores/visualizationDesignerStore'
import type { ComponentItem } from '../../types/designer'

const store = useVisualizationDesignerStore()
const loading = ref(false)
const columns = ref<any[]>([])

async function fetchColumns() {
  if (!store.template.moduleId) {
    columns.value = []
    return
  }
  loading.value = true
  try {
    const res = await getModelColumns(store.template.moduleId)
    if (res.code === 200 || res.code === 0) {
      columns.value = res.data || []
    }
  } catch (e) {
    console.error('获取模型字段失败:', e)
  } finally {
    loading.value = false
  }
}

function handleDragStart(event: DragEvent, col: any) {
  const item: Partial<ComponentItem> = {
    nameDisplay: col.nameDisplay || col.columnName,
    columnName: col.columnName,
    displayType: col.displayType || 'string',
    w: 12,
    h: 4,
    span: 12,
    placeholder: '请输入' + (col.nameDisplay || col.columnName),
    required: col.required || 0
  }
  if (event.dataTransfer) {
    event.dataTransfer.setData('application/json', JSON.stringify(item))
    event.dataTransfer.effectAllowed = 'copy'
  }
}

function handleClickAdd(col: any) {
  store.addComponent({
    nameDisplay: col.nameDisplay || col.columnName,
    columnName: col.columnName,
    displayType: col.displayType || 'string',
    w: 12,
    h: 4,
    span: 12,
    placeholder: '请输入' + (col.nameDisplay || col.columnName),
    required: col.required || 0
  })
}

onMounted(() => {
  fetchColumns()
})

watch(() => store.template.moduleId, () => {
  fetchColumns()
})
</script>

<style scoped>
.model-column-panel {
  padding: 10px;
}
.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}
.title {
  font-size: 13px;
  font-weight: 600;
  color: #475569;
}
.column-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.column-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 10px;
  background-color: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  cursor: grab;
  transition: all 0.2s ease;
}
.column-item:hover {
  background-color: #eff6ff;
  border-color: #3b82f6;
  transform: translateY(-1px);
}
.col-main {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.col-name {
  font-size: 13px;
  color: #1e293b;
  font-weight: 500;
}
.col-key {
  font-size: 11px;
  color: #94a3b8;
}
.empty-state {
  padding: 20px 0;
}
</style>
