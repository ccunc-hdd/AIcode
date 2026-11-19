<template>
  <div
    class="component-wrapper"
    :class="{
      'is-selected': isSelected,
      'is-container': isContainer
    }"
    :style="wrapperStyle"
    @click.stop="handleSelect"
  >
    <!-- 激活时的悬浮操作栏 -->
    <ComponentActions v-if="isSelected && !store.previewMode" :id="item.i" />

    <!-- 容器类组件 -->
    <template v-if="item.displayType === 'canvas'">
      <CanvasContainer :item="item">
        <ComponentRenderer
          v-for="child in item.children"
          :key="child.i"
          :item="child"
        />
      </CanvasContainer>
    </template>

    <template v-else-if="item.displayType === 'tabs'">
      <TabsContainer :item="item">
        <template #default="{ tabName }">
          <ComponentRenderer
            v-for="child in getTabChildren(tabName)"
            :key="child.i"
            :item="child"
          />
        </template>
      </TabsContainer>
    </template>

    <template v-else-if="item.displayType === 'cards'">
      <CardsContainer :item="item">
        <ComponentRenderer
          v-for="child in item.children"
          :key="child.i"
          :item="child"
        />
      </CardsContainer>
    </template>

    <template v-else-if="item.displayType === 'collapse'">
      <CollapseContainer :item="item">
        <ComponentRenderer
          v-for="child in item.children"
          :key="child.i"
          :item="child"
        />
      </CollapseContainer>
    </template>

    <!-- 输入型控件 -->
    <template v-else-if="item.displayType === 'string' || item.displayType === 'link'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input :placeholder="item.placeholder || '请输入'" :disabled="item.disabled === 1" readonly />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'text' || item.displayType === 'clob'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input type="textarea" :rows="3" :placeholder="item.placeholder || '请输入'" :disabled="item.disabled === 1" readonly />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'int' || item.displayType === 'float'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input-number :model-value="item.defaultValue || 0" :disabled="item.disabled === 1" style="width: 100%;" />
      </el-form-item>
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

    <template v-else-if="item.displayType === 'checkbox'">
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

    <template v-else-if="item.displayType === 'switch'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-switch :model-value="item.defaultValue !== false" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'slider'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-slider :model-value="item.defaultValue || 50" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'rate'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-rate :model-value="item.defaultValue || 5" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <template v-else-if="item.displayType === 'date' || item.displayType === 'datetime'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-date-picker type="date" :placeholder="item.placeholder || '选择日期'" style="width: 100%;" :disabled="item.disabled === 1" />
      </el-form-item>
    </template>

    <!-- 文件与上传 -->
    <template v-else-if="['file', 'files', 'img', 'imgs'].includes(item.displayType)">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-button type="primary" plain size="small"><el-icon><Upload /></el-icon> 上传文件</el-button>
      </el-form-item>
    </template>

    <!-- 业务与关联组件 -->
    <template v-else-if="item.displayType === 'relate' || item.displayType === 'tree'">
      <el-form-item :label="item.nameDisplay" :required="item.required === 1">
        <el-input :placeholder="item.placeholder || '点击选择关联数据'" readonly>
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
      <div class="widget-btn-row">
        <el-button type="primary">{{ item.props?.text || '查询' }}</el-button>
        <el-button>重置</el-button>
      </div>
    </template>

    <template v-else-if="item.displayType === 'divider'">
      <el-divider content-position="left">{{ item.nameDisplay }}</el-divider>
    </template>

    <template v-else-if="item.displayType === 'alert'">
      <el-alert :title="item.props?.title || '提示信息'" :type="item.props?.type || 'info'" show-icon />
    </template>

    <template v-else-if="item.displayType === 'matrix'">
      <div class="mock-stat-card">
        <div class="stat-title">{{ item.props?.title || '指标数据' }}</div>
        <div class="stat-value">{{ item.props?.value || 8888 }}</div>
      </div>
    </template>

    <!-- 图表类 -->
    <template v-else-if="['barchart', 'linechart', 'piechart'].includes(item.displayType)">
      <div class="mock-chart-container">
        <div class="chart-header">{{ item.props?.title || item.nameDisplay }}</div>
        <div class="chart-mock-body">
          <el-icon class="chart-icon"><PieChart /></el-icon>
          <span>ECharts 实时渲染区 ({{ item.displayType }})</span>
        </div>
      </div>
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
import { computed } from 'vue'
import type { ComponentItem } from '../../types/designer'
import { useVisualizationDesignerStore } from '../../stores/visualizationDesignerStore'
import ComponentActions from './ComponentActions.vue'
import CanvasContainer from './containers/CanvasContainer.vue'
import TabsContainer from './containers/TabsContainer.vue'
import CardsContainer from './containers/CardsContainer.vue'
import CollapseContainer from './containers/CollapseContainer.vue'
import { Upload, Search, PieChart } from '@element-plus/icons-vue'

const props = defineProps<{
  item: ComponentItem
}>()

const store = useVisualizationDesignerStore()

const isSelected = computed(() => store.selectedId === props.item.i)
const isContainer = computed(() => ['canvas', 'tabs', 'cards', 'collapse'].includes(props.item.displayType))

const wrapperStyle = computed(() => {
  const w = props.item.w || 12
  const spanPercent = (w / 24) * 100
  return {
    width: `calc(${spanPercent}% - 8px)`,
    minHeight: '40px'
  }
})

function handleSelect() {
  store.selectComponent(props.item.i)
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
</style>
