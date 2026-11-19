<template>
  <div class="tabs-container-box">
    <el-tabs v-model="activeTab" type="border-card">
      <el-tab-pane
        v-for="tab in item.tabs"
        :key="tab.name"
        :label="tab.label"
        :name="tab.name"
      >
        <div
          class="tab-pane-content"
          @dragover.prevent
          @drop.stop="handleDrop"
        >
          <div v-if="!tab.children || tab.children.length === 0" class="empty-tab-tip">
            {{ tab.label }} 内容区（拖拽组件至此处）
          </div>
          <div v-else class="children-layout">
            <slot :tab-name="tab.name" />
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import type { ComponentItem } from '../../../types/designer'
import { useVisualizationDesignerStore } from '../../../stores/visualizationDesignerStore'

const props = defineProps<{
  item: ComponentItem
}>()

const store = useVisualizationDesignerStore()
const activeTab = ref(props.item.activeTab || (props.item.tabs && props.item.tabs[0]?.name) || 'tab1')

watch(activeTab, (val) => {
  props.item.activeTab = val
})

function handleDrop(event: DragEvent) {
  const json = event.dataTransfer?.getData('application/json')
  if (json) {
    try {
      const data = JSON.parse(json)
      store.addComponent(data, props.item.i)
    } catch (e) {
      console.error('Tabs 拖放失败:', e)
    }
  }
}
</script>

<style scoped>
.tabs-container-box {
  width: 100%;
}
.tab-pane-content {
  min-height: 80px;
  padding: 8px 0;
}
.empty-tab-tip {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 60px;
  color: #94a3b8;
  font-size: 13px;
  border: 1px dashed #e2e8f0;
  border-radius: 4px;
}
.children-layout {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
</style>
