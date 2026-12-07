<template>
  <div class="ai-assist-container">
    <!-- 主体区域 -->
    <div class="test-assistant-container">
      <!-- 左侧步骤列表  -->
      <div class="steps-panel">
        <div v-for="(step, index) in steps" :key="index"
             :class="['step-item',
              {active: currentStep === step.id},
              {completed: step.progress === 100},
              {'in-progress': step.progress > 0 && step.progress < 100},
              {'not-started': step.progress === 0}]"
             @click="currentStep = step.id">
          <div class="step-title">
            <span class="step-index">{{ step.id }}</span>
            <span>{{ step.name }}</span>
          </div>
          <div class="progress-container">
            <div class="progress-bar" :style="{width: step.progress + '%'}"></div>
          </div>
        </div>
      </div>

      <!-- 分隔条 -->
      <div class="divider" @mousedown="startResize"></div>
      <!-- 右侧内容区：按步骤渲染对应组件  -->
      <div class="content-panel">
        <StepCheckRelate v-if="currentStep === 1" @finished="handleStepFinished(1)" />
        <StepFieldGroup v-else-if="currentStep === 2" @finished="handleStepFinished(2)" />
        <StepWorkflow v-else-if="currentStep === 3" @finished="handleStepFinished(3)" />
        <StepTestData v-else @finished="handleStepFinished(4)" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '@/utils/request'
import StepCheckRelate from './components/StepCheckRelate.vue'
import StepFieldGroup from './components/StepFieldGroup.vue'
import StepWorkflow from './components/StepWorkflow.vue'
import StepTestData from './components/StepTestData.vue'

// 步骤
const currentStep = ref(1) // 默认打开【检查关联模块】
const steps = ref([
  { id: 1, name: '检查关联模块', progress: 0 },
  { id: 2, name: '设置字段分组', progress: 0 },
  { id: 3, name: '配置工作流', progress: 0 },
  { id: 4, name: '添加测试数据', progress: 0 }
])

// ===================== 步骤进度（后端 sys_config 持久化） =====================

/** 从后端加载各步骤已记录的进度 */
async function loadStepProgress() {
  try {
    const res = await request({
      url: '/sysintro/assist/step/progress',
      method: 'get'
    })
    if (res.code === 200 && res.data) {
      Object.entries(res.data).forEach(([stepId, progress]) => {
        const step = steps.value.find(s => s.id === Number(stepId))
        if (step) step.progress = Number(progress) || 0
      })
    }
  } catch (error) {
    console.error('加载步骤进度失败:', error)
  }
}

/** 步骤完成：通知后端记录进度并更新本地 */
async function handleStepFinished(stepId) {
  const step = steps.value.find(s => s.id === stepId)
  try {
    const res = await request({
      url: `/sysintro/assist/step/finish/${stepId}`,
      method: 'post'
    })
    if (res.code === 200) {
      if (step) step.progress = 100
    } else {
      console.warn('记录步骤进度失败:', res.msg)
    }
  } catch (error) {
    console.error('记录步骤进度失败:', error)
  }
}

// 页面加载时恢复已记录的步骤进度
onMounted(() => {
  loadStepProgress()
})

// 拖拽宽度
function startResize(e) {
  e.preventDefault()
  const panel = document.querySelector('.steps-panel')
  const startX = e.clientX
  const w = parseInt(getComputedStyle(panel).width)
  function move(e) {
    const nw = w + e.clientX - startX
    if (nw > 200 && nw < 500) panel.style.width = nw + 'px'
  }
  function stop() {
    removeEventListener('mousemove', move)
    removeEventListener('mouseup', stop)
  }
  addEventListener('mousemove', move)
  addEventListener('mouseup', stop)
}
</script>

<style scoped lang="scss">
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
  font-family: 'Microsoft YaHei', sans-serif;
}

.ai-assist-container {
  /* 高度撑满 app-main（其高度为 calc(100vh - 顶部导航/tags)），避免 100vh 超出可视区产生外层滚动条 */
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
  overflow: hidden;
}

.test-assistant-container {
  display: flex;
  flex: 1;
  overflow: hidden;
  padding: 0 10px;
}

.steps-panel {
  width: 280px;
  background: #fff;
  border-right: 1px solid #eee;
  overflow-y: auto;
}

.step-item {
  padding: 16px 20px;
  border-bottom: 1px solid #f5f5f5;
  cursor: pointer;

  &.active {
    background: #e6f7ff;
    border-left: 4px solid #1890ff;
  }
}

.step-title {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
  font-size: 14px;
}

.step-index {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: #f0f0f0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
}

.progress-container {
  height: 6px;
  background: #f5f5f5;
  border-radius: 3px;
  overflow: hidden;
}

.progress-bar {
  height: 100%;
  background: #52c41a;
  transition: width .3s;
}

.divider {
  width: 2px;
  background: #e8e8e8;
  cursor: col-resize;

  &:hover {
    background: #1890ff;
  }
}

.content-panel {
  flex: 1;
  padding: 20px;
  background: #fff;
  overflow: auto;
}
</style>
