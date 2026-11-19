<template>
  <div class="property-inspector-panel">
    <el-tabs v-model="activeTab" stretch class="inspector-tabs">
      <el-tab-pane label="组件属性" name="component">
        <div v-if="!store.selectedComponent" class="no-selection-tip">
          <el-empty description="请在画布中选中组件进行属性配置" :image-size="60" />
        </div>
        <div v-else class="props-scroll-body">
          <div class="selected-header">
            <span class="comp-type-tag">{{ store.selectedComponent.displayType }}</span>
            <span class="comp-id-text">ID: {{ store.selectedComponent.i }}</span>
          </div>

          <el-collapse v-model="activeCollapse">
            <el-collapse-item title="基础属性" name="basic">
              <BasicPropEditor :item="store.selectedComponent" />
            </el-collapse-item>

            <el-collapse-item title="校验与交互" name="validation">
              <ValidationPropEditor :item="store.selectedComponent" />
            </el-collapse-item>

            <el-collapse-item title="外观样式" name="style">
              <StylePropEditor :item="store.selectedComponent" />
            </el-collapse-item>

            <el-collapse-item title="联动显隐 (ShowConfig)" name="condition">
              <ShowConditionEditor :item="store.selectedComponent" />
            </el-collapse-item>
          </el-collapse>
        </div>
      </el-tab-pane>

      <el-tab-pane label="页面属性" name="page">
        <div class="props-scroll-body">
          <PageGlobalConfigEditor />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useVisualizationDesignerStore } from '../../stores/visualizationDesignerStore'
import BasicPropEditor from './props/BasicPropEditor.vue'
import ValidationPropEditor from './props/ValidationPropEditor.vue'
import StylePropEditor from './props/StylePropEditor.vue'
import ShowConditionEditor from './props/ShowConditionEditor.vue'
import PageGlobalConfigEditor from './PageGlobalConfigEditor.vue'

const store = useVisualizationDesignerStore()
const activeTab = ref('component')
const activeCollapse = ref(['basic', 'validation', 'style', 'condition'])
</script>

<style scoped>
.property-inspector-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
}
.inspector-tabs {
  height: 100%;
  display: flex;
  flex-direction: column;
}
:deep(.el-tabs__content) {
  flex: 1;
  overflow-y: auto;
  padding: 0 12px 24px 12px;
}
.props-scroll-body {
  padding-top: 8px;
}
.no-selection-tip {
  padding: 40px 0;
}
.selected-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 6px 10px;
  background-color: #eff6ff;
  border-radius: 4px;
  margin-bottom: 12px;
}
.comp-type-tag {
  font-size: 12px;
  font-weight: 600;
  color: #1d4ed8;
  text-transform: uppercase;
}
.comp-id-text {
  font-size: 11px;
  color: #64748b;
}
</style>
