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
            @dragstart="handleDragStart($event, item, cat.name)"
            @click="handleClickAdd(item, cat.name)"
          >
            <div class="icon-badge" :style="getIconBadgeStyle(item.displayType)">
              <el-icon class="card-icon"><component :is="getIcon(item.displayType)" /></el-icon>
            </div>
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
  Grid,
  CollectionTag,
  Postcard,
  Menu,
  Edit,
  Document,
  Plus,
  Notebook,
  InfoFilled,
  Select,
  CircleCheck,
  Finished,
  Guide,
  Switch,
  StarFilled,
  Rank,
  Brush,
  SwitchFilled,
  Calendar,
  Clock,
  Timer,
  Upload,
  Picture,
  Headset,
  VideoCamera,
  Link,
  User,
  OfficeBuilding,
  Location,
  MapLocation,
  Pointer,
  SemiSelect,
  Warning,
  DataBoard,
  Histogram,
  TrendCharts,
  PieChart,
  List,
  Operation,
  Share,
  Connection,
  Aim,
  Coordinate,
  Promotion,
  Sunny,
  DataAnalysis
} from '@element-plus/icons-vue'

const store = useVisualizationDesignerStore()
const activeCategories = ref(['layout', 'input', 'select', 'upload', 'business', 'widget', 'charts', 'graphs', 'datalist'])

interface ComponentVisualMeta {
  icon: any
  color: string
  bg: string
}

const COMPONENT_VISUAL_MAP: Record<string, ComponentVisualMeta> = {
  // 1. 布局容器
  canvas: { icon: Grid, color: '#475569', bg: '#f1f5f9' },
  tabs: { icon: CollectionTag, color: '#2563eb', bg: '#eff6ff' },
  cards: { icon: Postcard, color: '#059669', bg: '#ecfdf5' },
  collapse: { icon: Menu, color: '#d97706', bg: '#fffbeb' },

  // 2. 输入组件
  input: { icon: Edit, color: '#3b82f6', bg: '#eff6ff' },
  string: { icon: Edit, color: '#3b82f6', bg: '#eff6ff' },
  textarea: { icon: Document, color: '#0284c7', bg: '#f0f9ff' },
  text: { icon: Document, color: '#0284c7', bg: '#f0f9ff' },
  'input-number': { icon: Plus, color: '#10b981', bg: '#ecfdf5' },
  number: { icon: Plus, color: '#10b981', bg: '#ecfdf5' },
  editor: { icon: Notebook, color: '#8b5cf6', bg: '#f5f3ff' },
  remark: { icon: InfoFilled, color: '#f59e0b', bg: '#fffbeb' },

  // 3. 选择组件
  select: { icon: Select, color: '#2563eb', bg: '#eff6ff' },
  radio: { icon: CircleCheck, color: '#10b981', bg: '#ecfdf5' },
  checkbox: { icon: Finished, color: '#059669', bg: '#f0fdf4' },
  cascader: { icon: Guide, color: '#6366f1', bg: '#eef2ff' },
  switch: { icon: Switch, color: '#f97316', bg: '#fff7ed' },
  rate: { icon: StarFilled, color: '#eab308', bg: '#fefce8' },
  slider: { icon: Rank, color: '#06b6d4', bg: '#ecfeff' },
  'color-picker': { icon: Brush, color: '#ec4899', bg: '#fdf2f8' },
  transfer: { icon: SwitchFilled, color: '#64748b', bg: '#f8fafc' },
  'date-picker': { icon: Calendar, color: '#0284c7', bg: '#f0f9ff' },
  date: { icon: Calendar, color: '#0284c7', bg: '#f0f9ff' },
  datetime: { icon: Calendar, color: '#0284c7', bg: '#f0f9ff' },
  'time-picker': { icon: Clock, color: '#0d9488', bg: '#f0fdfa' },
  'time-select': { icon: Timer, color: '#0891b2', bg: '#ecfeff' },

  // 4. 文件与媒体
  upload: { icon: Upload, color: '#3b82f6', bg: '#eff6ff' },
  file: { icon: Upload, color: '#3b82f6', bg: '#eff6ff' },
  'image-upload': { icon: Picture, color: '#8b5cf6', bg: '#f5f3ff' },
  img: { icon: Picture, color: '#8b5cf6', bg: '#f5f3ff' },
  audio: { icon: Headset, color: '#10b981', bg: '#ecfdf5' },
  video: { icon: VideoCamera, color: '#ef4444', bg: '#fef2f2' },

  // 5. 业务与关联
  'input-relate': { icon: Link, color: '#6366f1', bg: '#eef2ff' },
  'relate-user': { icon: User, color: '#f97316', bg: '#fff7ed' },
  'relate-dept': { icon: OfficeBuilding, color: '#0284c7', bg: '#f0f9ff' },
  'city-select': { icon: Location, color: '#ef4444', bg: '#fef2f2' },
  map: { icon: MapLocation, color: '#10b981', bg: '#ecfdf5' },

  // 6. 展示与辅助
  buttons: { icon: Pointer, color: '#7c3aed', bg: '#f5f3ff' },
  divider: { icon: SemiSelect, color: '#94a3b8', bg: '#f1f5f9' },
  alert: { icon: Warning, color: '#f59e0b', bg: '#fffbeb' },
  matrix: { icon: DataBoard, color: '#059669', bg: '#ecfdf5' },

  // 7. 图表组件
  barchart: { icon: Histogram, color: '#3b82f6', bg: '#eff6ff' },
  linechart: { icon: TrendCharts, color: '#8b5cf6', bg: '#f5f3ff' },
  piechart: { icon: PieChart, color: '#f43f5e', bg: '#fff1f2' },

  // 7.5 图谱与图分析 (AntV 全矩阵组件)
  orgtree: { icon: Share, color: '#10b981', bg: '#ecfdf5' },
  datalineage: { icon: Connection, color: '#6366f1', bg: '#eef2ff' },
  relationgraph: { icon: Rank, color: '#ec4899', bg: '#fdf2f8' },
  sankey: { icon: Guide, color: '#f59e0b', bg: '#fffbeb' },
  fishbone: { icon: Aim, color: '#ea580c', bg: '#fff7ed' },
  radialtree: { icon: Coordinate, color: '#8b5cf6', bg: '#f5f3ff' },
  clustergraph: { icon: OfficeBuilding, color: '#0284c7', bg: '#f0f9ff' },
  pipeline: { icon: Finished, color: '#0d9488', bg: '#f0fdfa' },
  flylinemap: { icon: Promotion, color: '#2563eb', bg: '#eff6ff' },
  heatmap: { icon: Sunny, color: '#ef4444', bg: '#fef2f2' },
  pivotsheet: { icon: DataAnalysis, color: '#4f46e5', bg: '#eef2ff' },

  // 8. 数据列表
  datalist: { icon: List, color: '#0ea5e9', bg: '#f0f9ff' }
}

function getVisualMeta(displayType?: string): ComponentVisualMeta {
  if (!displayType) {
    return { icon: Operation, color: '#64748b', bg: '#f8fafc' }
  }
  const key = displayType.toLowerCase()
  return COMPONENT_VISUAL_MAP[key] || { icon: Operation, color: '#64748b', bg: '#f8fafc' }
}

function getIcon(displayType?: string) {
  return getVisualMeta(displayType).icon
}

function getIconBadgeStyle(displayType?: string) {
  const meta = getVisualMeta(displayType)
  return {
    backgroundColor: meta.bg,
    color: meta.color
  }
}

const NEED_NEW_COLUMN_CATEGORIES = ['input', 'select', 'upload', 'business']

function resolveDefaultColumnType(displayType?: string): string {
  if (!displayType) return 'VARCHAR(255)'
  const dt = displayType.toLowerCase()
  if (['input-number', 'number', 'rate', 'slider'].includes(dt)) return 'DECIMAL(18,2)'
  if (['editor', 'textarea'].includes(dt)) return 'TEXT'
  if (['date-picker', 'time-picker'].includes(dt)) return 'DATETIME'
  if (['relate-user', 'user-select', 'relate-dept', 'dept-select'].includes(dt)) return 'BIGINT'
  if (['upload', 'image-upload'].includes(dt)) return 'VARCHAR(500)'
  return 'VARCHAR(255)'
}

function prepareComponentItem(item: Partial<ComponentItem>, categoryName?: string): Partial<ComponentItem> {
  const isFieldComponent = NEED_NEW_COLUMN_CATEGORIES.includes(categoryName || '')
  return {
    ...item,
    category: categoryName,
    fromModel: false, // 来自组件库
    isNewColumn: isFieldComponent, // 四大类组件标记需要新建数据库表字段
    columnType: isFieldComponent ? resolveDefaultColumnType(item.displayType) : undefined
  }
}

function handleDragStart(event: DragEvent, item: Partial<ComponentItem>, categoryName?: string) {
  if (event.dataTransfer) {
    const finalItem = prepareComponentItem(item, categoryName)
    const payload = JSON.stringify(finalItem)
    event.dataTransfer.setData('application/json', payload)
    event.dataTransfer.setData('text/plain', payload)
    event.dataTransfer.effectAllowed = 'all'
  }
}

function handleClickAdd(item: Partial<ComponentItem>, categoryName?: string) {
  const finalItem = prepareComponentItem(item, categoryName)
  store.addComponent(finalItem)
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
  gap: 8px;
  padding: 7px 9px;
  background-color: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  cursor: grab;
  font-size: 12px;
  font-weight: 500;
  color: #334155;
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.02);
}
.component-card:hover {
  background-color: #ffffff;
  border-color: #3b82f6;
  color: #2563eb;
  transform: translateY(-2px);
  box-shadow: 0 4px 10px rgba(37, 99, 235, 0.12);
}
.icon-badge {
  width: 26px;
  height: 26px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: transform 0.2s ease;
}
.component-card:hover .icon-badge {
  transform: scale(1.1);
}
.card-icon {
  font-size: 14px;
}
.card-label {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
