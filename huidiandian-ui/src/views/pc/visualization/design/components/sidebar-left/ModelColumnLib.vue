<template>
  <div class="model-column-panel">
    <!-- 模型切换选择区 -->
    <div class="model-select-section">
      <div class="select-label">关联业务模型</div>
      <el-select
        v-model="selectedModuleId"
        placeholder="请选择业务模型"
        filterable
        clearable
        size="small"
        style="width: 100%;"
        @change="handleModuleChange"
      >
        <el-option
          v-for="m in modelList"
          :key="String(m.id || m.tableName || Math.random())"
          :label="formatModelLabel(m)"
          :value="String(m.id || '')"
        >
          <div class="model-option-item">
            <span class="model-opt-name">{{ getModelDisplayName(m) }}</span>
            <span v-if="getModelTableStr(m)" class="model-opt-table">({{ getModelTableStr(m) }})</span>
          </div>
        </el-option>
      </el-select>
    </div>

    <div class="panel-header">
      <span class="title">已创建物理字段 ({{ columns.length }})</span>
      <el-button link type="primary" size="small" :loading="loading" @click="fetchColumns">刷新</el-button>
    </div>

    <div v-if="loading" class="loading-state">
      <el-skeleton :rows="4" animated />
    </div>

    <div v-else-if="!store.template.moduleId" class="empty-state">
      <el-empty description="请先在上方选择关联业务模型" :image-size="60" />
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
        title="拖拽或点击可添加到画布"
        @dragstart="handleDragStart($event, col)"
        @click="handleClickAdd(col)"
      >
        <div class="col-main">
          <span v-if="col.required === 1" class="col-required">*</span>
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
import { listModelTable } from '@/api/lowCode/model'
import { useVisualizationDesignerStore } from '../../stores/visualizationDesignerStore'
import type { ComponentItem } from '../../types/designer'

const store = useVisualizationDesignerStore()
const loading = ref(false)
const columns = ref<any[]>([])
const modelList = ref<any[]>([])
const selectedModuleId = ref<string>('')

function cleanStr(val: any): string {
  if (val === undefined || val === null) return ''
  const s = String(val).trim()
  if (s === 'undefined' || s === 'null') return ''
  return s
}

function getModelDisplayName(m: any): string {
  if (!m) return '未命名模型'
  const comment = cleanStr(m.tableComment || m.table_comment)
  const moduleName = cleanStr(m.moduleName || m.module_name)
  const name = cleanStr(m.name)
  const tableName = cleanStr(m.tableName || m.table_name)
  const idStr = cleanStr(m.id)

  return comment || moduleName || name || tableName || (idStr ? `业务模型[${idStr}]` : '未命名模型')
}

function getModelTableStr(m: any): string {
  if (!m) return ''
  const t = cleanStr(m.tableName || m.table_name)
  const d = getModelDisplayName(m)
  // 如果表名和显示名称完全相同，则无需返回表名
  if (t === d) return ''
  return t
}

function formatModelLabel(m: any): string {
  if (!m) return ''
  const displayName = getModelDisplayName(m)
  const tableStr = getModelTableStr(m)
  if (tableStr) {
    return `${displayName} (${tableStr})`
  }
  return displayName || cleanStr(m.id) || '业务模型'
}

function syncSelectedPlaceholder() {
  const modId = cleanStr(store.template.moduleId)
  if (!modId) return
  selectedModuleId.value = modId
  if (modelList.value.length > 0) {
    const exist = modelList.value.some(m => cleanStr(m.id) === modId)
    if (!exist) {
      const displayName = cleanStr(store.template.moduleName) || cleanStr(store.template.tableComment) || `业务模型[${modId}]`
      const tableName = cleanStr(store.template.tableName)
      modelList.value.unshift({
        id: modId,
        moduleName: displayName,
        tableName: tableName,
        tableComment: displayName
      })
    }
  }
}

async function fetchModelList() {
  try {
    const res = await listModelTable({ page: 1, size: 200 })
    const dataObj = res.data || res
    const rawList = Array.isArray(dataObj.records)
      ? dataObj.records
      : (Array.isArray(dataObj.rows) ? dataObj.rows : (Array.isArray(dataObj) ? dataObj : []))
    modelList.value = rawList || []

    if (store.template.moduleId) {
      syncSelectedPlaceholder()
    } else if (modelList.value.length > 0) {
      selectedModuleId.value = String(modelList.value[0].id)
      store.template.moduleId = selectedModuleId.value
    }
  } catch (e) {
    console.error('加载模型列表失败:', e)
  }
}

function handleModuleChange(val: string) {
  store.template.moduleId = val || ''
  fetchColumns()
}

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
    columnType: col.columnType,
    displayType: col.displayType || 'string',
    w: 12,
    h: 4,
    span: 12,
    placeholder: '请输入' + (col.nameDisplay || col.columnName),
    required: col.required || 0,
    fromModel: true, // 明确标记直接来自已有业务模型物理字段（无需新建数据库字段）
    isNewColumn: false
  }
  if (event.dataTransfer) {
    const payload = JSON.stringify(item)
    event.dataTransfer.setData('application/json', payload)
    event.dataTransfer.setData('text/plain', payload)
    event.dataTransfer.effectAllowed = 'all'
  }
}

function handleClickAdd(col: any) {
  store.addComponent({
    nameDisplay: col.nameDisplay || col.columnName,
    columnName: col.columnName,
    columnType: col.columnType,
    displayType: col.displayType || 'string',
    w: 12,
    h: 4,
    span: 12,
    placeholder: '请输入' + (col.nameDisplay || col.columnName),
    required: col.required || 0,
    fromModel: true, // 明确标记直接来自已有业务模型物理字段（无需新建数据库字段）
    isNewColumn: false
  })
}

onMounted(() => {
  if (store.template.moduleId) {
    selectedModuleId.value = String(store.template.moduleId)
  }
  fetchModelList().then(() => {
    fetchColumns()
  })
})

watch(() => store.template.moduleId, (val) => {
  if (val) {
    syncSelectedPlaceholder()
  }
  fetchColumns()
})
</script>

<style scoped>
.model-column-panel {
  padding: 10px;
}
.model-select-section {
  margin-bottom: 12px;
  padding-bottom: 10px;
  border-bottom: 1px solid #f1f5f9;
}
.select-label {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 4px;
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
  gap: 8px;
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
.col-required {
  color: #ef4444;
  font-weight: bold;
}
.model-option-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}
.model-opt-name {
  font-weight: 500;
  color: #1e293b;
}
.model-opt-table {
  font-size: 11px;
  color: #94a3b8;
  margin-left: 8px;
}
.col-main {
  display: flex;
  align-items: center;
  gap: 4px;
}
.col-name {
  font-size: 13px;
  font-weight: 500;
  color: #1e293b;
}
.col-key {
  font-size: 11px;
  color: #94a3b8;
}
.empty-state {
  padding: 24px 0;
}
</style>
