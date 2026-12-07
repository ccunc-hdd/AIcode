<template>
  <div class="designer-datalist-card">
    <div class="datalist-top-bar">
      <div class="datalist-title-area">
        <span class="datalist-title-text">{{ item.props?.title || item.nameDisplay || '数据列表' }}</span>
        <el-tag size="small" effect="plain" type="primary">{{ styleLabel }}</el-tag>
      </div>
      <div class="datalist-status-area">
        <el-tag v-if="hasService" size="small" type="success" effect="plain">
          <el-icon><Connection /></el-icon>
          <span>数据服务: {{ serviceCode }}</span>
        </el-tag>
        <el-tag v-else size="small" type="info" effect="plain">演示数据</el-tag>
      </div>
    </div>
    <LcDataList
      :key="renderKey"
      :service-code="hasService ? serviceCode : ''"
      :params="queryParams"
      :list-style="listStyle"
      :title="''"
      :height="listHeight"
      :title-field="item.props?.titleField || 'title'"
      :subtitle-field="item.props?.subtitleField || ''"
      :image-field="item.props?.imageField || 'image'"
      :content-field="item.props?.contentField || 'content'"
      :group-field="item.props?.groupField || ''"
      :date-field="item.props?.dateField || 'date'"
      :task-name-field="item.props?.taskNameField || 'taskName'"
      :start-date-field="item.props?.startDateField || 'startDate'"
      :end-date-field="item.props?.endDateField || 'endDate'"
      :progress-field="item.props?.progressField || 'progress'"
      :lng-field="item.props?.lngField || 'lng'"
      :lat-field="item.props?.latField || 'lat'"
      :icon-field="item.props?.iconField || 'icon'"
      :icon-map="item.props?.iconMap || {}"
      :detail-fields="item.props?.detailFields || []"
      :columns="item.props?.columns || []"
      :show-actions="Boolean(item.props?.showActions)"
      :edit-route="item.props?.editRoute || ''"
      :table-name="item.props?.tableName || ''"
      :mock-data="mockData"
      :custom-style="{ border: 'none', boxShadow: 'none', padding: '0', background: 'transparent' }"
    />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { Connection } from '@element-plus/icons-vue'
import LcDataList from '@/components/lowCode/LcDataList.vue'
import type { ComponentItem } from '../../../types/designer'

const props = defineProps<{
  item: ComponentItem
}>()

const STYLE_LABELS: Record<string, string> = {
  table: '表格',
  card: '卡片',
  collapse: '折叠面板',
  imageText: '图文',
  calendar: '日历',
  gantt: '甘特图',
  gallery: '画廊',
  map: '地图'
}

const serviceCode = computed(() => props.item.props?.serviceCode || '')
const hasService = computed(() => !!serviceCode.value && props.item.props?.dataSourceMode !== 'mock')
const listStyle = computed(() => props.item.props?.listStyle || 'table')
const styleLabel = computed(() => STYLE_LABELS[listStyle.value] || listStyle.value)
const listHeight = computed(() => {
  const h = Number(props.item.props?.height)
  return (Number.isFinite(h) && h > 0 ? h : 360) + 'px'
})
const queryParams = computed(() => {
  const p = props.item.props?.params
  return p && typeof p === 'object' && !Array.isArray(p) ? p : {}
})
const renderKey = computed(() =>
  [
    serviceCode.value,
    listStyle.value,
    props.item.props?.titleField,
    props.item.props?.lngField,
    props.item.props?.latField,
    JSON.stringify(queryParams.value || {}),
    JSON.stringify(props.item.props?.columns || []),
    JSON.stringify(props.item.props?.detailFields || []),
    JSON.stringify(props.item.props?.iconMap || {}),
    Boolean(props.item.props?.showActions),
    props.item.props?.editRoute || '',
    props.item.props?.tableName || ''
  ].join('|')
)

const mockData = computed(() => {
  const today = new Date()
  const fmt = (d: Date) =>
    `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
  const d0 = fmt(today)
  const d1 = fmt(new Date(today.getTime() + 2 * 86400000))
  const d2 = fmt(new Date(today.getTime() + 5 * 86400000))
  return [
    {
      id: 1,
      title: '示例事件 A',
      subtitle: '演示副标题',
      content: '这是一条演示图文内容，用于设计态预览。',
      image: '',
      date: d0,
      taskName: '示例任务 A',
      startDate: d0,
      endDate: d1,
      progress: 40,
      lng: 116.397428,
      lat: 39.90923,
      icon: '事故',
      status: '进行中'
    },
    {
      id: 2,
      title: '示例事件 B',
      subtitle: '巡检记录',
      content: '第二条演示数据，可切换样式查看效果。',
      image: '',
      date: d1,
      taskName: '示例任务 B',
      startDate: d0,
      endDate: d2,
      progress: 70,
      lng: 116.407428,
      lat: 39.91923,
      icon: '巡检',
      status: '已完成'
    },
    {
      id: 3,
      title: '示例事件 C',
      subtitle: '告警信息',
      content: '第三条演示数据。',
      image: '',
      date: d2,
      taskName: '示例任务 C',
      startDate: d1,
      endDate: d2,
      progress: 15,
      lng: 116.387428,
      lat: 39.89923,
      icon: '告警',
      status: '待处理'
    }
  ]
})
</script>

<style scoped>
.designer-datalist-card {
  width: 100%;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 10px 12px 12px;
  box-sizing: border-box;
}
.datalist-top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 8px;
}
.datalist-title-area {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}
.datalist-title-text {
  font-weight: 600;
  font-size: 14px;
  color: #1e293b;
}
.datalist-status-area :deep(.el-tag) {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
</style>
