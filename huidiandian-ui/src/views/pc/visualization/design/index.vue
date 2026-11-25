<template>
  <div class="visualization-designer-page">
    <!-- 顶部操作栏 -->
    <DesignerToolbar />

    <!-- 主设计区域 (三栏布局) -->
    <div class="designer-body">
      <!-- 左侧物料面板 -->
      <div
        class="sidebar-left"
        :class="{ 'is-collapsed': isLeftCollapsed }"
        :style="{ width: isLeftCollapsed ? '0px' : '300px' }"
      >
        <div class="collapse-toggle-btn left-toggle" @click="isLeftCollapsed = !isLeftCollapsed">
          <el-icon><component :is="isLeftCollapsed ? ArrowRight : ArrowLeft" /></el-icon>
        </div>

        <div v-show="!isLeftCollapsed" class="sidebar-inner">
          <el-tabs v-model="activeLeftTab" stretch class="left-tabs">
            <el-tab-pane label="组件库" name="components">
              <ComponentLib />
            </el-tab-pane>
            <el-tab-pane label="模型字段" name="columns">
              <ModelColumnLib />
            </el-tab-pane>
          </el-tabs>
        </div>
      </div>

      <!-- 中间画布区域 -->
      <div class="canvas-area">
        <DesignerCanvas />
      </div>

      <!-- 右侧属性面板 -->
      <div
        class="sidebar-right"
        :class="{ 'is-collapsed': isRightCollapsed }"
        :style="{ width: isRightCollapsed ? '0px' : '380px' }"
      >
        <div class="collapse-toggle-btn right-toggle" @click="isRightCollapsed = !isRightCollapsed">
          <el-icon><component :is="isRightCollapsed ? ArrowLeft : ArrowRight" /></el-icon>
        </div>

        <div v-show="!isRightCollapsed" class="sidebar-inner">
          <PropertyInspector />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, ArrowRight } from '@element-plus/icons-vue'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useVisualizationDesignerStore } from './stores/visualizationDesignerStore'
import { getTemplateDetail, listTemplates } from '@/api/visualization/design'
import DesignerToolbar from './components/toolbar/DesignerToolbar.vue'
import ComponentLib from './components/sidebar-left/ComponentLib.vue'
import ModelColumnLib from './components/sidebar-left/ModelColumnLib.vue'
import DesignerCanvas from './components/canvas/DesignerCanvas.vue'
import PropertyInspector from './components/sidebar-right/PropertyInspector.vue'

const route = useRoute()
const router = useRouter()
const store = useVisualizationDesignerStore()

const isLeftCollapsed = ref(false)
const isRightCollapsed = ref(false)
const activeLeftTab = ref('components')

function handleKeydown(e: KeyboardEvent) {
  // 当用户在 input 或 textarea 中编辑文字时，不拦截快捷键
  const target = e.target as HTMLElement
  if (target && (target.tagName === 'INPUT' || target.tagName === 'TEXTAREA' || target.isContentEditable)) {
    return
  }

  // Ctrl + Z: 撤销
  if ((e.ctrlKey || e.metaKey) && !e.shiftKey && (e.key === 'z' || e.key === 'Z')) {
    e.preventDefault()
    if (store.canUndo) {
      store.undo()
    }
  }

  // Ctrl + Y 或 Ctrl + Shift + Z: 重做
  if (((e.ctrlKey || e.metaKey) && (e.key === 'y' || e.key === 'Y')) ||
      ((e.ctrlKey || e.metaKey) && e.shiftKey && (e.key === 'z' || e.key === 'Z'))) {
    e.preventDefault()
    if (store.canRedo) {
      store.redo()
    }
  }

  // Delete 或 Backspace: 删除当前选中的组件 (带有二次确认)
  if (e.key === 'Delete' && store.selectedId) {
    e.preventDefault()
    const targetId = store.selectedId
    ElMessageBox.confirm('确定要删除选中的组件吗？删除后不可恢复。', '删除确认', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      store.removeComponent(targetId)
      ElMessage.success('组件已成功删除')
    }).catch(() => {})
  }
}

async function loadTemplateData() {
  const id = (route.query.id as string) || (route.params.id as string)
  const moduleId = (route.query.moduleId as string) || ''
  if (moduleId) {
    store.template.moduleId = moduleId
  }

  if (id) {
    try {
      const res = await getTemplateDetail(id)
      if (res.code === 200 || res.code === 0) {
        const tpl = res.template || res.data
        if (tpl) {
          store.initFromTemplate(tpl)
          return
        }
      }
    } catch (e) {
      console.error('加载设计模板异常:', e)
    }
  } else if (moduleId) {
    // 若未带 id 但指定了关联模块 moduleId，自动检索该模块最近已保存的设计
    try {
      const res = await listTemplates({ moduleId })
      const list = res.rows || res.data || []
      if (list.length > 0) {
        const latest = list[0]
        const latestId = latest.id
        const detailRes = await getTemplateDetail(latestId)
        const tpl = detailRes.template || detailRes.data || latest
        if (tpl) {
          store.initFromTemplate(tpl)
          // 自动同步 URL 补齐 id 参数
          router.replace({
            query: {
              ...route.query,
              id: latestId
            }
          })
          return
        }
      }
    } catch (e) {
      console.error('根据 moduleId 加载模板失败:', e)
    }
  }

  // 无既有设计时清空画布
  store.clearLayout()
}

onMounted(() => {
  window.addEventListener('keydown', handleKeydown)
  loadTemplateData()
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleKeydown)
})
</script>

<style scoped>
.visualization-designer-page {
  width: 100%;
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background-color: #ffffff;
}
.designer-body {
  flex: 1;
  display: flex;
  position: relative;
  overflow: hidden;
}
.sidebar-left,
.sidebar-right {
  position: relative;
  height: 100%;
  background-color: #ffffff;
  border-right: 1px solid #e2e8f0;
  flex-shrink: 0;
  transition: width 0.25s cubic-bezier(0.4, 0, 0.2, 1);
  z-index: 20;
}
.sidebar-right {
  border-right: none;
  border-left: 1px solid #e2e8f0;
}
.sidebar-inner {
  height: 100%;
  overflow-y: auto;
}
.canvas-area {
  flex: 1;
  height: 100%;
  position: relative;
  overflow-y: auto;
  overflow-x: auto;
}
.collapse-toggle-btn {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 18px;
  height: 38px;
  background-color: #ffffff;
  border: 1px solid #cbd5e1;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  z-index: 30;
  color: #64748b;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.08);
  transition: all 0.2s ease;
}
.collapse-toggle-btn:hover {
  color: #3b82f6;
  border-color: #3b82f6;
}
.left-toggle {
  right: -18px;
  border-radius: 0 6px 6px 0;
  border-left: none;
}
.right-toggle {
  left: -18px;
  border-radius: 6px 0 0 6px;
  border-right: none;
}
.left-tabs {
  height: 100%;
  display: flex;
  flex-direction: column;
}
:deep(.left-tabs .el-tabs__content) {
  flex: 1;
  overflow-y: auto;
  padding: 0;
}
</style>
