<template>
  <div
    class="component-wrapper"
    :class="{
      'is-selected': isSelected,
      'is-container': isContainer,
      'is-dragging': isSelfDragging,
      'drop-before': isDragOver && dropPosition === 'before',
      'drop-after': isDragOver && dropPosition === 'after'
    }"
    :style="wrapperStyle"
    :draggable="!isContainer && !store.previewMode"
    @dragstart.stop="handleSelfDragStart"
    @dragend.stop="handleSelfDragEnd"
    @click.stop="handleSelect"
    @dragover="handleDragOver"
    @dragleave="handleDragLeave"
    @drop="handleDrop"
  >
    <!-- 激活时的悬浮操作栏 -->
    <ComponentActions v-if="isSelected && !store.previewMode" :id="item.i || item.id" />

    <!-- 激活时右下角手柄：同时调宽度(栅格)与高度(行高) -->
    <div
      v-if="isSelected && !store.previewMode && !isFullWidth"
      class="resize-handle resize-handle--corner"
      title="拖拽：左右调栅格宽度，上下调组件高度"
      @mousedown.stop.prevent="(e) => handleResizeStart(e, 'both')"
    >
      <div class="resize-handle-icon" />
      <div v-if="isResizing && resizeMode === 'both'" class="resize-badge">
        {{ resizeTooltip }}
      </div>
    </div>

    <!-- 激活时底边手柄：仅上下拉伸高度（全宽组件也可用） -->
    <div
      v-if="isSelected && !store.previewMode"
      class="resize-handle resize-handle--bottom"
      title="上下拖拽调整组件高度"
      @mousedown.stop.prevent="(e) => handleResizeStart(e, 'vertical')"
    >
      <div class="resize-handle-bar" />
      <div v-if="isResizing && resizeMode === 'vertical'" class="resize-badge resize-badge--bottom">
        {{ resizeTooltip }}
      </div>
    </div>

    <!-- 容器类组件 -->
    <template v-if="item.displayType === 'canvas'">
      <CanvasContainer :item="item">
        <ComponentRenderer
          v-for="child in item.children"
          :key="child.i || child.id"
          :item="child"
        />
      </CanvasContainer>
    </template>

    <template v-else-if="item.displayType === 'tabs'">
      <TabsContainer :item="item">
        <template #default="{ tabName }">
          <ComponentRenderer
            v-for="child in getTabChildren(tabName)"
            :key="child.i || child.id"
            :item="child"
          />
        </template>
      </TabsContainer>
    </template>

    <template v-else-if="item.displayType === 'cards'">
      <CardsContainer :item="item">
        <ComponentRenderer
          v-for="child in item.children"
          :key="child.i || child.id"
          :item="child"
        />
      </CardsContainer>
    </template>

    <template v-else-if="item.displayType === 'collapse'">
      <CollapseContainer :item="item">
        <ComponentRenderer
          v-for="child in item.children"
          :key="child.i || child.id"
          :item="child"
        />
      </CollapseContainer>
    </template>

    <!-- 输入型控件 -->
    <template v-else-if="['input', 'string', 'link'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input :placeholder="item.placeholder || '请输入'" :disabled="item.disabled === 1" readonly />
      </el-form-item>
    </template>

    <template v-else-if="['textarea', 'text', 'clob'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input type="textarea" :rows="3" :placeholder="item.placeholder || '请输入详细内容'" :disabled="item.disabled === 1" readonly />
      </el-form-item>
    </template>

    <template v-else-if="['input-number', 'number', 'int', 'float'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input-number :model-value="item.defaultValue || 0" :disabled="item.disabled === 1" style="width: 100%;" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'editor'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <div class="mock-editor-box">
          <div class="editor-mock-toolbar">
            <span class="tool-btn"><b>B</b></span>
            <span class="tool-btn"><i>I</i></span>
            <span class="tool-btn"><u>U</u></span>
            <span class="tool-btn">H1</span>
            <span class="tool-btn">列表</span>
            <span class="tool-btn">链接</span>
          </div>
          <div class="editor-mock-body">
            <p>{{ item.placeholder || '请输入富文本内容...' }}</p>
          </div>
        </div>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'remark'">
      <div class="mock-remark-field">
        <div class="remark-content">{{ item.defaultValue || item.placeholder || '这是一段业务说明提示文字' }}</div>
      </div>
    </template>

    <!-- 选择型控件 -->
    <template v-else-if="item.displayType === 'select'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-select :placeholder="item.placeholder || '请选择'" style="width: 100%;" :disabled="item.disabled === 1">
          <el-option
            v-for="opt in item.optionsArray || []"
            :key="opt.value"
            :label="opt.label"
            :value="opt.value"
          />
        </el-select>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'radio'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-radio-group :model-value="item.defaultValue || '1'" :disabled="item.disabled === 1">
          <el-radio
            v-for="opt in item.optionsArray || []"
            :key="opt.value"
            :label="opt.value"
          >{{ opt.label }}</el-radio>
        </el-radio-group>
      </el-form-item>
    </template>

    <template v-else-if="['checkbox', 'checkbox-group'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-checkbox-group :model-value="item.defaultValue || []" :disabled="item.disabled === 1">
          <el-checkbox
            v-for="opt in item.optionsArray || []"
            :key="opt.value"
            :label="opt.value"
          >{{ opt.label }}</el-checkbox>
        </el-checkbox-group>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'cascader'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-cascader
          :options="(item.optionsArray && item.optionsArray.length > 0) ? item.optionsArray : defaultCascaderOptions"
          :props="{
            value: item.props?.valueField || 'value',
            label: item.props?.labelField || 'label',
            children: item.props?.childrenField || 'children',
            emitPath: false,
            checkStrictly: item.props?.checkStrictly !== false
          }"
          :placeholder="item.placeholder || '请选择分类层级'"
          style="width: 100%;"
          :disabled="item.disabled === 1"
          clearable
          filterable
        />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'switch'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-switch :model-value="item.defaultValue !== false" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'rate'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-rate :model-value="item.defaultValue || 5" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'slider'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-slider :model-value="item.defaultValue || 50" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'color-picker'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-color-picker :model-value="item.defaultValue || '#409EFF'" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'transfer'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <div class="mock-transfer-box">
          <div class="transfer-panel"><span>待选列表 (3)</span></div>
          <div class="transfer-actions"><span>⇄</span></div>
          <div class="transfer-panel"><span>已选列表 (1)</span></div>
        </div>
      </el-form-item>
    </template>

    <template v-else-if="['date-picker', 'date'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-date-picker type="date" :placeholder="item.placeholder || '选择日期'" style="width: 100%;" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'datetime'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-date-picker type="datetime" :placeholder="item.placeholder || '选择日期时间'" style="width: 100%;" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'time-picker'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-time-picker :placeholder="item.placeholder || '选择时间'" style="width: 100%;" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'time-select'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-time-select :placeholder="item.placeholder || '选择固定时间点'" style="width: 100%;" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <!-- 文件与媒体 -->
    <template v-else-if="['upload', 'file', 'files'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <div class="mock-upload-file">
          <el-button type="primary" plain size="small"><el-icon><Upload /></el-icon> 上传文件</el-button>
          <span class="upload-tip">支持 doc, xls, pdf 等格式文件</span>
        </div>
      </el-form-item>
    </template>

    <template v-else-if="['image-upload', 'img', 'imgs'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <div class="mock-image-upload">
          <div class="img-uploader-slot">
            <el-icon><Plus /></el-icon>
            <span>上传图片</span>
          </div>
        </div>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'audio'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <div class="mock-audio-box">
          <el-icon class="audio-icon"><Headset /></el-icon>
          <span class="audio-label">音频录制与上传控件 (mp3 / wav)</span>
          <el-button size="small" link type="primary">点击上传</el-button>
        </div>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'video'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <div class="mock-video-box">
          <el-icon class="video-play-icon"><VideoPlay /></el-icon>
          <span class="video-tip">视频播放与上传控件 (mp4 / webm)</span>
        </div>
      </el-form-item>
    </template>

    <!-- 业务与关联组件 -->
    <template v-else-if="['input-relate', 'relate'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input :placeholder="item.placeholder || '点击选择关联数据'" readonly>
          <template #append><el-button><el-icon><Search /></el-icon> 选择</el-button></template>
        </el-input>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'relate-user'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input :placeholder="item.placeholder || '请选择人员'" readonly>
          <template #prefix><el-icon><User /></el-icon></template>
          <template #append><el-button>选择用户</el-button></template>
        </el-input>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'relate-dept'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-cascader
          :options="sharedDeptOptions"
          :props="{
            value: 'id',
            label: 'label',
            children: 'children',
            emitPath: false,
            checkStrictly: item.props?.checkStrictly !== false
          }"
          :placeholder="item.placeholder || '请选择部门机构'"
          style="width: 100%;"
          :disabled="item.disabled === 1"
          clearable
          filterable
          @focus="loadSharedDeptTree"
        />
      </el-form-item>
    </template>

    <template v-else-if="['city-select', 'city'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-cascader :placeholder="item.placeholder || '请选择省/市/区'" style="width: 100%;" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'map'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input :placeholder="item.placeholder || '点击在地图上选点定位'" readonly>
          <template #prefix><el-icon><MapLocation /></el-icon></template>
          <template #append><el-button><el-icon><Location /></el-icon> 地图定位</el-button></template>
        </el-input>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'tree'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input :placeholder="item.placeholder || '点击选择分类树节点'" readonly>
          <template #append><el-button><el-icon><Search /></el-icon></el-button></template>
        </el-input>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'sign'">
      <el-form-item :label="item.nameDisplay">
        <div class="mock-sign-board">手写签名板区域</div>
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'autonumber'">
      <el-form-item :label="item.nameDisplay">
        <el-input value="AUTO-20261120-0001" disabled />
      </el-form-item>
    </template>

    <!-- 展示与辅助类 -->
    <template v-else-if="item.displayType === 'buttons'">
      <div
        class="widget-btn-row"
        :style="{
          display: 'flex',
          justifyContent: item.props?.align || 'flex-start',
          gap: item.props?.gap || '10px',
          flexWrap: 'wrap',
          alignItems: 'center'
        }"
      >
        <template v-if="item.props?.btnList && item.props.btnList.length > 0">
          <el-button
            v-for="(btn, bIdx) in item.props.btnList"
            :key="btn.id || bIdx"
            :type="btn.type === 'default' ? '' : btn.type"
            :plain="btn.plain"
            :round="btn.round"
          >
            <el-icon v-if="btn.icon" style="margin-right: 4px;">
              <component :is="resolveIcon(btn.icon)" />
            </el-icon>
            {{ btn.text || '按钮' }}
          </el-button>
        </template>
        <template v-else>
          <el-button :type="item.props?.type || 'primary'" :plain="item.props?.plain" :round="item.props?.round">
            {{ item.props?.text || '查询' }}
          </el-button>
          <el-button>重置</el-button>
        </template>
      </div>
    </template>

    <template v-else-if="item.displayType === 'divider'">
      <el-divider content-position="left">{{ item.nameDisplay }}</el-divider>
    </template>

    <template v-else-if="item.displayType === 'alert'">
      <el-alert :title="item.props?.title || '提示信息'" :type="item.props?.type || 'info'" show-icon />
    </template>

    <template v-else-if="item.displayType === 'matrix'">
      <div class="mock-stat-card" :style="getMatrixCardStyle(item)">
        <div class="stat-title" :style="{ color: item.props?.titleColor || '#475569' }">
          {{ item.props?.title || '指标数据' }}
        </div>
        <div class="stat-value" :style="{ color: item.props?.color || '#1d4ed8' }">
          <span>{{ item.props?.value || 8888 }}</span>
          <span v-if="item.props?.suffix" class="stat-suffix">{{ item.props.suffix }}</span>
        </div>
      </div>
    </template>

    <!-- 图表类 (支持绑定数据服务动态实时呈现，或优雅演示数据) -->
    <template v-else-if="['barchart', 'linechart', 'piechart'].includes(item.displayType)">
      <DesignerChartRenderer :item="item" />
    </template>

    <!-- 数据列表（多样式 + 数据服务） -->
    <template v-else-if="item.displayType === 'datalist'">
      <DesignerDataListRenderer :item="item" />
    </template>

    <!-- 图谱与图分析类 (AntV G6 / L7 / S2) -->
    <template v-else-if="['orgtree', 'datalineage', 'relationgraph', 'sankey', 'fishbone', 'radialtree', 'clustergraph', 'pipeline', 'flylinemap', 'heatmap', 'pivotsheet'].includes(item.displayType)">
      <DesignerGraphRenderer :item="item" />
    </template>

    <!-- 兜底通用控件 -->
    <template v-else>
      <el-form-item :label="item.nameDisplay">
        <el-input :placeholder="item.placeholder || '通用控件'" />
      </el-form-item>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import type { ComponentItem } from '../../types/designer'
import { useVisualizationDesignerStore } from '../../stores/visualizationDesignerStore'
import ComponentActions from './ComponentActions.vue'
import CanvasContainer from './containers/CanvasContainer.vue'
import TabsContainer from './containers/TabsContainer.vue'
import CardsContainer from './containers/CardsContainer.vue'
import CollapseContainer from './containers/CollapseContainer.vue'
import DesignerChartRenderer from './DesignerChartRenderer.vue'
import DesignerDataListRenderer from './DesignerDataListRenderer.vue'
import DesignerGraphRenderer from './DesignerGraphRenderer.vue'
import {
  Upload,
  Search,
  PieChart,
  Plus,
  User,
  OfficeBuilding,
  Location,
  MapLocation,
  VideoPlay,
  Headset
} from '@element-plus/icons-vue'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import { deptTreeSelect } from '@/api/system/user'

const sharedDeptOptions = ref<any[]>([])
let deptLoaded = false

const defaultCascaderOptions = [
  {
    value: 'cat_tech',
    label: '专业技术类',
    children: [
      { value: 'cat_front', label: '前端架构与工程化' },
      { value: 'cat_back', label: '微服务与分布式高可用' },
      { value: 'cat_data', label: '大数据与AI智能算法' }
    ]
  },
  {
    value: 'cat_mgmt',
    label: '管理干部类',
    children: [
      { value: 'cat_leader', label: '战略领导力' },
      { value: 'cat_proj', label: '敏捷项目实战' }
    ]
  }
]

function loadSharedDeptTree() {
  if (deptLoaded && sharedDeptOptions.value.length > 0) return
  deptLoaded = true
  deptTreeSelect().then((res: any) => {
    sharedDeptOptions.value = res.data || []
  }).catch((e: any) => {
    console.error('加载部门树失败:', e)
  })
}

// 初始化时如果包含部门组件则自动预加载
loadSharedDeptTree()

function resolveIcon(name?: string) {
  if (!name) return null
  return (ElementPlusIconsVue as any)[name] || null
}

const props = defineProps<{
  item: ComponentItem
}>()

const store = useVisualizationDesignerStore()

const isSelected = computed(() => {
  const compId = props.item?.i || props.item?.id
  if (!store.selectedId || !compId) return false
  return store.selectedId === compId
})
const isContainer = computed(() => ['canvas', 'tabs', 'cards', 'collapse'].includes(props.item.displayType))
const fullWidthTypes = ['alert', 'divider', 'canvas', 'collapse', 'tabs']
const isFullWidth = computed(() => fullWidthTypes.includes(props.item?.displayType))

/** 设计态行高单位（px），与 item.h 相乘得到组件最小高度 */
const ROW_HEIGHT_PX = 40
const MIN_H = 2
const MAX_H = 40

const isResizing = ref(false)
const resizeMode = ref<'both' | 'vertical' | 'horizontal'>('both')
const resizeTooltip = ref('')

function syncInnerHeightFromRows(rows: number) {
  // 图表 / 数据列表等用 props.height 控制内部区域时，同步预览高度
  if (!props.item.props || typeof props.item.props !== 'object') return
  const dt = (props.item.displayType || '').toLowerCase()
  if (['barchart', 'linechart', 'piechart', 'datalist', 'orgtree', 'datalineage', 'relationgraph', 'sankey', 'fishbone', 'radialtree', 'clustergraph', 'pipeline', 'flylinemap', 'heatmap', 'pivotsheet'].includes(dt)) {
    props.item.props.height = Math.max(120, rows * ROW_HEIGHT_PX)
  }
}

function handleResizeStart(e: MouseEvent, mode: 'both' | 'vertical' | 'horizontal' = 'both') {
  if (store.previewMode) return
  if (mode !== 'vertical' && isFullWidth.value) return

  isResizing.value = true
  resizeMode.value = mode
  const startX = e.clientX
  const startY = e.clientY
  const startSpan = Number(props.item?.span ?? props.item?.w) || 12
  const startH = Math.max(MIN_H, Number(props.item?.h) || 4)

  const gridEl = (e.currentTarget as HTMLElement)?.closest('.canvas-flow-grid') as HTMLElement
  const containerWidth = gridEl ? gridEl.clientWidth : 1100
  const colWidth = containerWidth / 24

  document.body.style.cursor = mode === 'vertical' ? 'ns-resize' : (mode === 'horizontal' ? 'ew-resize' : 'nwse-resize')
  document.body.style.userSelect = 'none'

  const onMouseMove = (moveEvent: MouseEvent) => {
    const tips: string[] = []

    if (mode === 'both' || mode === 'horizontal') {
      const deltaX = moveEvent.clientX - startX
      const deltaSpan = Math.round(deltaX / colWidth)
      const newSpan = Math.min(24, Math.max(4, startSpan + deltaSpan))
      if (newSpan !== props.item.span) {
        props.item.span = newSpan
        props.item.w = newSpan
      }
      tips.push(`${newSpan}/24 宽`)
    }

    if (mode === 'both' || mode === 'vertical') {
      const deltaY = moveEvent.clientY - startY
      const deltaH = Math.round(deltaY / ROW_HEIGHT_PX)
      const newH = Math.min(MAX_H, Math.max(MIN_H, startH + deltaH))
      if (newH !== props.item.h) {
        props.item.h = newH
        syncInnerHeightFromRows(newH)
      }
      tips.push(`${newH} 行高 (${newH * ROW_HEIGHT_PX}px)`)
    }

    resizeTooltip.value = tips.join(' · ')
  }

  const onMouseUp = () => {
    isResizing.value = false
    resizeTooltip.value = ''
    document.body.style.cursor = ''
    document.body.style.userSelect = ''
    window.removeEventListener('mousemove', onMouseMove)
    window.removeEventListener('mouseup', onMouseUp)
    store.recordHistory()
  }

  window.addEventListener('mousemove', onMouseMove)
  window.addEventListener('mouseup', onMouseUp)
}

const isDragOver = ref(false)
const isSelfDragging = ref(false)
const dropPosition = ref<'before' | 'after' | 'inside'>('before')

function handleSelfDragStart(event: DragEvent) {
  if (isContainer.value || store.previewMode) return
  isSelfDragging.value = true
  if (event.dataTransfer) {
    const payload = JSON.stringify({
      isMove: true,
      sourceId: props.item.i || props.item.id
    })
    event.dataTransfer.setData('application/json', payload)
    event.dataTransfer.setData('text/plain', payload)
    event.dataTransfer.effectAllowed = 'all'
  }
}

function handleSelfDragEnd() {
  isSelfDragging.value = false
}

function handleDragOver(event: DragEvent) {
  event.preventDefault()
  if (event.dataTransfer) {
    event.dataTransfer.dropEffect = 'move'
  }
  const rect = (event.currentTarget as HTMLElement).getBoundingClientRect()
  const offsetY = event.clientY - rect.top

  if (isContainer.value) {
    // 容器组件：边缘 12px 判定为同级外部插入，中间广大区域判定为容器内部放入
    if (offsetY <= 12) {
      dropPosition.value = 'before'
      isDragOver.value = true
    } else if (offsetY >= rect.height - 12) {
      dropPosition.value = 'after'
      isDragOver.value = true
    } else {
      dropPosition.value = 'inside'
      isDragOver.value = false
    }
  } else {
    const midY = rect.top + rect.height / 2
    dropPosition.value = event.clientY < midY ? 'before' : 'after'
    isDragOver.value = true
  }
}

function handleDragLeave() {
  isDragOver.value = false
}

function handleDrop(event: DragEvent) {
  const currentDropPos = dropPosition.value
  isDragOver.value = false
  const json = event.dataTransfer?.getData('application/json') || event.dataTransfer?.getData('text/plain')
  if (!json) return

  const targetId = props.item.i || props.item.id
  try {
    const data = JSON.parse(json)
    if (isContainer.value && currentDropPos === 'inside') {
      // 放入容器内部
      if (data.isMove && data.sourceId) {
        store.moveToContainer(data.sourceId, targetId)
      } else {
        store.addComponent(data, targetId)
      }
    } else {
      // 同级前后插入
      const pos = currentDropPos === 'after' ? 'after' : 'before'
      if (data.isMove && data.sourceId) {
        store.moveComponent(data.sourceId, targetId, pos)
      } else {
        store.insertComponent(data, targetId, pos)
      }
    }
  } catch (e) {
    console.error('组件拖放处理失败:', e)
  }
}

function getMatrixCardStyle(item: ComponentItem) {
  const bg = item.props?.bgColor || item.style?.['background-color'] || ''
  const br = item.style?.['border-radius'] || '8px'
  const bs = item.style?.['box-shadow'] || '0 1px 4px rgba(0,0,0,0.05)'
  const styleObj: Record<string, string> = {
    borderRadius: br,
    boxShadow: bs
  }
  if (bg) {
    styleObj.background = bg
  }
  return styleObj
}

const wrapperStyle = computed(() => {
  let rawH = Number(props.item?.h)
  if (!rawH || isNaN(rawH) || rawH < MIN_H) {
    rawH = 4
  }
  const safeH = Math.min(MAX_H, Math.max(MIN_H, Math.round(rawH)))
  const minHeight = `${safeH * ROW_HEIGHT_PX}px`

  if (isFullWidth.value) {
    return {
      width: 'calc(100% - 8px)',
      flex: '0 0 calc(100% - 8px)',
      alignSelf: 'flex-start',
      minHeight
    }
  }
  let raw = Number(props.item?.span ?? props.item?.w)
  if (!raw || isNaN(raw) || raw < 4) {
    raw = 12
  }
  const w = Math.min(24, Math.max(4, Math.round(raw)))
  const spanPercent = (w / 24) * 100
  return {
    width: `calc(${spanPercent}% - 8px)`,
    flex: `0 0 calc(${spanPercent}% - 8px)`,
    alignSelf: 'flex-start',
    minHeight
  }
})

function handleSelect() {
  const targetId = props.item.i || props.item.id
  if (targetId) {
    store.selectComponent(targetId)
  }
}

function getTabChildren(tabName: string) {
  if (!props.item.tabs) return []
  const target = props.item.tabs.find(t => t.name === tabName)
  return target?.children || []
}
</script>

<style scoped>
.component-wrapper {
  position: relative;
  box-sizing: border-box;
  padding: 8px;
  background-color: transparent;
  border: 1px dashed transparent;
  border-radius: 4px;
  transition: all 0.15s ease;
  cursor: default;
  flex: 0 0 auto;
  align-self: flex-start;
}
.component-wrapper:not(.is-container) {
  cursor: grab;
}
.component-wrapper.is-dragging {
  opacity: 0.45;
  border: 1px dashed #3b82f6;
}
.component-wrapper:hover {
  border-color: #93c5fd;
  background-color: rgba(239, 246, 255, 0.4);
}
.component-wrapper.is-selected {
  border-color: #3b82f6 !important;
  border-style: solid !important;
  background-color: rgba(239, 246, 255, 0.6);
  box-shadow: 0 0 0 1px #3b82f6;
}
.component-wrapper.drop-before::before {
  content: '';
  position: absolute;
  top: -3px;
  left: 0;
  right: 0;
  height: 4px;
  background-color: #2563eb;
  border-radius: 2px;
  z-index: 100;
  box-shadow: 0 0 8px rgba(37, 99, 235, 0.8);
  pointer-events: none;
}
.component-wrapper.drop-after::after {
  content: '';
  position: absolute;
  bottom: -3px;
  left: 0;
  right: 0;
  height: 4px;
  background-color: #2563eb;
  border-radius: 2px;
  z-index: 100;
  box-shadow: 0 0 8px rgba(37, 99, 235, 0.8);
  pointer-events: none;
}
.mock-sign-board {
  height: 80px;
  background-color: #f8fafc;
  border: 1px dashed #cbd5e1;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #94a3b8;
  font-size: 12px;
}
.mock-editor-box {
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background-color: #ffffff;
  overflow: hidden;
}
.editor-mock-toolbar {
  display: flex;
  gap: 8px;
  padding: 6px 10px;
  background-color: #f8fafc;
  border-bottom: 1px solid #e2e8f0;
}
.tool-btn {
  font-size: 12px;
  color: #64748b;
  padding: 2px 6px;
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 3px;
  cursor: default;
}
.editor-mock-body {
  min-height: 80px;
  padding: 8px 10px;
  color: #94a3b8;
  font-size: 13px;
}
.mock-remark-field {
  border-left: 3px solid #409eff;
  background-color: #ecf5ff;
  padding: 8px 12px;
  border-radius: 0 4px 4px 0;
  margin: 4px 0 12px 0;
}
.remark-content {
  color: #409eff;
  font-size: 13px;
  line-height: 1.5;
}
.mock-transfer-box {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}
.transfer-panel {
  flex: 1;
  height: 90px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #fafafa;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #909399;
}
.transfer-actions {
  font-size: 18px;
  color: #409eff;
  font-weight: bold;
}
.mock-upload-file {
  display: flex;
  align-items: center;
  gap: 12px;
}
.upload-tip {
  font-size: 12px;
  color: #94a3b8;
}
.mock-image-upload {
  display: flex;
  gap: 8px;
}
.img-uploader-slot {
  width: 78px;
  height: 78px;
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #8c939d;
  font-size: 12px;
  gap: 4px;
  background-color: #fafafa;
}
.mock-audio-box {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
  border-radius: 6px;
}
.audio-icon {
  font-size: 20px;
  color: #16a34a;
}
.audio-label {
  flex: 1;
  font-size: 12px;
  color: #15803d;
}
.mock-video-box {
  height: 100px;
  background-color: #0f172a;
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #94a3b8;
  gap: 6px;
}
.video-play-icon {
  font-size: 28px;
  color: #ffffff;
}
.video-tip {
  font-size: 12px;
  color: #cbd5e1;
}
.mock-stat-card {
  padding: 12px;
  background: linear-gradient(135deg, #eff6ff 0%, #dbeafe 100%);
  border-radius: 6px;
  text-align: center;
}
.stat-title {
  font-size: 12px;
  color: #475569;
}
.stat-value {
  font-size: 22px;
  font-weight: 700;
  color: #1d4ed8;
  margin-top: 4px;
  display: flex;
  align-items: baseline;
  justify-content: center;
  gap: 4px;
}
.stat-suffix {
  font-size: 13px;
  font-weight: normal;
  color: #64748b;
}
.mock-chart-container {
  height: 180px;
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 10px;
  display: flex;
  flex-direction: column;
}
.chart-header {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 6px;
}
.chart-mock-body {
  flex: 1;
  background: #f8fafc;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #94a3b8;
  font-size: 12px;
  gap: 6px;
}
.chart-icon {
  font-size: 28px;
  color: #60a5fa;
}
.widget-btn-row {
  display: flex;
  gap: 8px;
}
/* 拖拽拉伸手柄 */
.resize-handle {
  position: absolute;
  z-index: 60;
  background-color: #3b82f6;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.25);
  transition: transform 0.15s ease, background-color 0.15s ease;
}
.resize-handle:hover,
.resize-handle:active {
  background-color: #1d4ed8;
}
.resize-handle--corner {
  right: -2px;
  bottom: -2px;
  width: 16px;
  height: 16px;
  cursor: nwse-resize;
  border-radius: 4px 0 4px 0;
}
.resize-handle--corner:hover,
.resize-handle--corner:active {
  transform: scale(1.15);
}
.resize-handle--bottom {
  left: 50%;
  bottom: -5px;
  transform: translateX(-50%);
  width: 36px;
  height: 10px;
  cursor: ns-resize;
  border-radius: 6px;
}
.resize-handle--bottom:hover,
.resize-handle--bottom:active {
  transform: translateX(-50%) scale(1.08);
}
.resize-handle-icon {
  width: 6px;
  height: 6px;
  border-right: 2px solid #ffffff;
  border-bottom: 2px solid #ffffff;
}
.resize-handle-bar {
  width: 16px;
  height: 2px;
  border-radius: 1px;
  background: #ffffff;
}
.resize-badge {
  position: absolute;
  bottom: 22px;
  right: 0;
  background: #1e293b;
  color: #ffffff;
  font-size: 11px;
  font-weight: 600;
  padding: 3px 8px;
  border-radius: 4px;
  white-space: nowrap;
  pointer-events: none;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.25);
  z-index: 70;
}
.resize-badge--bottom {
  right: auto;
  left: 50%;
  transform: translateX(-50%);
}
</style>
