<template>
  <div
    class="designer-canvas-wrapper"
    :class="{ 'is-mobile-device': store.deviceMode === 'mobile' }"
    @click="handleCanvasClick"
  >
    <!-- 移动端模拟机壳顶部 -->
    <div v-if="store.deviceMode === 'mobile'" class="mobile-phone-notch">
      <div class="speaker" />
      <div class="camera" />
    </div>

    <!-- 画布核心内容区 -->
    <div
      class="canvas-content-board"
      :style="boardStyle"
      @dragover.prevent
      @drop.stop="handleRootDrop"
    >
      <el-form
        :label-position="store.formConf.labelPosition || 'right'"
        :label-width="(store.formConf.labelWidth || 120) + 'px'"
        :size="store.formConf.size || 'default'"
        class="canvas-form"
      >
        <div v-if="store.layout.length === 0" class="canvas-empty-placeholder">
          <el-icon class="empty-icon"><Plus /></el-icon>
          <div class="empty-title">从左侧面板拖拽或点击组件添加到此处</div>
          <div class="empty-desc">支持24栅格响应式布局、多级容器嵌套与模型字段直接拖放</div>
        </div>

        <div v-else class="canvas-flow-grid">
          <ComponentRenderer
            v-for="item in store.layout"
            :key="item.i || item.id"
            :item="item"
          />
        </div>
      </el-form>
    </div>

    <!-- 移动端模拟机壳底部操作横条 -->
    <div v-if="store.deviceMode === 'mobile'" class="mobile-phone-chin">
      <div class="home-indicator" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { useVisualizationDesignerStore } from '../../stores/visualizationDesignerStore'
import ComponentRenderer from './ComponentRenderer.vue'

const store = useVisualizationDesignerStore()

const boardStyle = computed(() => {
  return {
    backgroundColor: store.formConf.bgColor || '#ffffff',
    borderRadius: (store.formConf.borderRadius || 4) + 'px'
  }
})

function handleCanvasClick() {
  store.selectComponent(null)
}

function handleRootDrop(event: DragEvent) {
  const json = event.dataTransfer?.getData('application/json') || event.dataTransfer?.getData('text/plain')
  if (json) {
    try {
      const data = JSON.parse(json)
      if (data.isMove && data.sourceId) {
        store.moveToContainer(data.sourceId)
      } else {
        store.addComponent(data)
      }
    } catch (e) {
      console.error('根画布拖放解析失败:', e)
    }
  }
}
</script>

<style scoped>
.designer-canvas-wrapper {
  width: 100%;
  min-width: max-content;
  min-height: 100%;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 24px;
  background-color: #f1f5f9;
  background-image: radial-gradient(#cbd5e1 1px, transparent 1px);
  background-size: 16px 16px;
  transition: all 0.3s ease;
}

/* 电脑版模式 */
.canvas-content-board {
  width: 100%;
  min-width: 900px;
  max-width: 1200px;
  min-height: calc(100vh - 160px);
  padding: 24px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.06);
  border: 1px solid #e2e8f0;
  box-sizing: border-box;
  transition: width 0.3s ease;
}

/* 手机版外壳模拟 */
.designer-canvas-wrapper.is-mobile-device .canvas-content-board {
  width: 375px;
  min-height: 667px;
  padding: 16px 12px;
  border-radius: 0 0 24px 24px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.15);
}

.mobile-phone-notch {
  width: 375px;
  height: 36px;
  background: #1e293b;
  border-radius: 28px 28px 0 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
}
.mobile-phone-notch .speaker {
  width: 48px;
  height: 4px;
  background: #475569;
  border-radius: 2px;
}
.mobile-phone-notch .camera {
  width: 8px;
  height: 8px;
  background: #334155;
  border-radius: 50%;
}
.mobile-phone-chin {
  width: 375px;
  height: 24px;
  background: #1e293b;
  border-radius: 0 0 28px 28px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.mobile-phone-chin .home-indicator {
  width: 120px;
  height: 4px;
  background: #64748b;
  border-radius: 2px;
}

.canvas-form {
  min-height: 100%;
}
.canvas-flow-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: flex-start;
  align-content: flex-start;
}
.canvas-empty-placeholder {
  min-height: 400px;
  border: 2px dashed #cbd5e1;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: #94a3b8;
  padding: 40px;
  text-align: center;
  pointer-events: none;
  user-select: none;
}
.empty-icon {
  font-size: 36px;
  color: #94a3b8;
}
.empty-title {
  font-size: 15px;
  font-weight: 600;
  color: #475569;
}
.empty-desc {
  font-size: 12px;
  color: #94a3b8;
}
</style>
