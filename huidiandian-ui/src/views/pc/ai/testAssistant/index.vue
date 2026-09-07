<template>
  <div class="ai-assist-container">
    <!-- 顶部操作按钮区  -->
    <div class="header">
      <div class="header-buttons">
        <button class="header-btn" @click="openLeftTreeConfig"><el-icon><List /></el-icon> 配置左树字段</button>
        <button class="header-btn" @click="openTrimListConfig"><el-icon><List /></el-icon> 精简列表字段</button>
      </div>
    </div>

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

    <!-- 配置左树字段确认弹窗 -->
    <el-dialog
      v-model="leftTreeOpen"
      title="配置左树字段"
      width="780px"
      append-to-body
      :close-on-click-modal="false"
    >
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="将为以下未设置【左树显示】字段的模块，把第一个选项数据源为分类树（远程选项）且选项数量超过两个的选择类字段设置为左树显示（同一模块仅一个字段可开启）"
        style="margin-bottom: 12px"
      />
      <el-table v-loading="leftTreeLoading" :data="leftTreeList" border stripe max-height="420">
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="moduleName" label="模块名称" min-width="140" />
        <el-table-column prop="subsystemName" label="模块分类" min-width="110" />
        <el-table-column label="左树字段" min-width="160">
          <template #default="{ row }">
            <span>{{ row.columnComment }}</span>
            <span style="color: #909399; font-size: 12px; margin-left: 4px">{{ row.columnName }}</span>
          </template>
        </el-table-column>
        <el-table-column label="组件" width="100" align="center">
          <template #default="{ row }">{{ componentLabel(row.componentType) }}</template>
        </el-table-column>
        <el-table-column prop="optionCount" label="选项数" width="80" align="center" />
        <el-table-column label="操作" width="80" align="center" fixed="right">
          <template #default="{ row, $index }">
            <el-button link type="danger" size="small" @click="removeLeftTreeRow($index, row)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="leftTreeList.length === 0" style="text-align: center; color: #909399; font-size: 13px; margin-top: 10px">
        已移除全部模块，如需配置请重新打开弹窗
      </div>
      <template #footer>
        <el-button @click="leftTreeOpen = false">取 消</el-button>
        <el-button type="primary" :loading="leftTreeConfiguring" :disabled="leftTreeList.length === 0" @click="confirmLeftTreeConfig">确认配置</el-button>
      </template>
    </el-dialog>

    <!-- 精简列表字段确认弹窗 -->
    <el-dialog
      v-model="trimOpen"
      title="精简列表字段"
      width="860px"
      append-to-body
      :close-on-click-modal="false"
    >
      <el-alert
        type="warning"
        :closable="false"
        show-icon
        title="将为以下需要调整的业务模块执行：按字段排序取前 6 个基础字段开启列表页显示，其余字段（含多行文本、开关、上传、富文本、关联字段等）一律关闭列表页显示。基础字段：文本、数字、日期、评分、滑块、进度条、城市级联及选择类（下拉/单选/级联/树选择）"
        style="margin-bottom: 12px"
      />
      <el-table v-loading="trimLoading" :data="trimList" border stripe max-height="420">
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="moduleName" label="模块名称" min-width="140" />
        <el-table-column prop="subsystemName" label="模块分类" min-width="110" />
        <el-table-column label="保留显示字段" min-width="220" :show-overflow-tooltip="true">
          <template #default="{ row }">
            {{ (row.keepFields || []).map(f => f.columnComment).join('、') }}
          </template>
        </el-table-column>
        <el-table-column label="显示字段数(当前→精简后)" width="160" align="center">
          <template #default="{ row }">
            <span>{{ row.curListCount }}</span>
            <el-icon style="vertical-align: middle; margin: 0 4px; color: #909399"><Right /></el-icon>
            <span style="color: #67c23a; font-weight: 600">{{ row.keepCount }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="closeCount" label="将关闭字段数" width="110" align="center" />
      </el-table>
      <template #footer>
        <el-button @click="trimOpen = false">取 消</el-button>
        <el-button type="primary" :loading="trimConfiguring" @click="confirmTrimListConfig">确认精简</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Setting, Grid, List, Right } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import StepCheckRelate from './components/StepCheckRelate.vue'
import StepFieldGroup from './components/StepFieldGroup.vue'
import StepWorkflow from './components/StepWorkflow.vue'
import StepTestData from './components/StepTestData.vue'

// 图标别名
const Settings = Setting
const LayoutGrid = Grid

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

// ===================== 配置左树字段（批量规则配置） =====================

const leftTreeOpen = ref(false)
const leftTreeLoading = ref(false)
const leftTreeConfiguring = ref(false)
const leftTreeList = ref([])

// 组件类型中文名
const COMPONENT_TYPE_LABELS = {
  select: '下拉选择',
  radio: '单选',
  cascader: '级联选择',
  'tree-select': '树选择'
}
function componentLabel(type) {
  return COMPONENT_TYPE_LABELS[type] || type || '-'
}

/** 打开左树字段配置弹窗：先查询待配置的模块与字段清单 */
async function openLeftTreeConfig() {
  leftTreeLoading.value = true
  try {
    const res = await request({
      url: '/sysintro/module/tree/check/list',
      method: 'get'
    })
    if (res.code === 200 && res.data && res.data.length > 0) {
      leftTreeList.value = res.data
      leftTreeOpen.value = true
    } else {
      ElMessage.info(res.code === 200
        ? '所有业务模块均已设置左树显示字段，或没有可配置的选择类字段（数据源为分类树且选项超过两个）'
        : (res.msg || '获取左树字段检查列表失败'))
    }
  } catch (error) {
    console.error('获取左树字段检查列表失败:', error)
    ElMessage.error('获取左树字段检查列表失败')
  } finally {
    leftTreeLoading.value = false
  }
}

/** 弹窗内移除模块：确认配置时仅对剩余模块生效 */
function removeLeftTreeRow(index, row) {
  leftTreeList.value.splice(index, 1)
  ElMessage.info(`已移除「${row.moduleName}」，确认配置时将跳过该模块`)
}

/** 确认批量配置左树字段 */
async function confirmLeftTreeConfig() {
  leftTreeConfiguring.value = true
  try {
    const res = await request({
      url: '/sysintro/module/tree/config',
      method: 'post',
      data: leftTreeList.value.map(r => r.columnId)
    })
    if (res.code === 200) {
      const count = res.data && res.data.moduleCount != null ? res.data.moduleCount : leftTreeList.value.length
      ElMessage.success(`已为 ${count} 个模块配置左树显示`)
      leftTreeOpen.value = false
      leftTreeList.value = []
    } else {
      ElMessage.error(res.msg || '配置左树字段失败')
    }
  } catch (error) {
    console.error('配置左树字段失败:', error)
    ElMessage.error('配置左树字段失败')
  } finally {
    leftTreeConfiguring.value = false
  }
}

// ===================== 精简列表字段（批量规则配置） =====================

const trimOpen = ref(false)
const trimLoading = ref(false)
const trimConfiguring = ref(false)
const trimList = ref([])

/** 打开精简列表字段弹窗：先查询需要调整的模块与精简计划 */
async function openTrimListConfig() {
  trimLoading.value = true
  try {
    const res = await request({
      url: '/sysintro/module/trim/check/list',
      method: 'get'
    })
    if (res.code === 200 && res.data && res.data.length > 0) {
      trimList.value = res.data
      trimOpen.value = true
    } else {
      ElMessage.info(res.code === 200
        ? '所有业务模块的列表显示字段均已符合精简规则（基础字段前 6 个），无需调整'
        : (res.msg || '获取列表字段精简检查列表失败'))
    }
  } catch (error) {
    console.error('获取列表字段精简检查列表失败:', error)
    ElMessage.error('获取列表字段精简检查列表失败')
  } finally {
    trimLoading.value = false
  }
}

/** 确认执行：对全部业务模块按规则精简列表显示字段 */
async function confirmTrimListConfig() {
  trimConfiguring.value = true
  try {
    const res = await request({
      url: '/sysintro/module/trim/config',
      method: 'post'
    })
    if (res.code === 200) {
      const data = res.data || {}
      ElMessage.success(`已精简 ${data.moduleCount || 0} 个模块：关闭 ${data.closeCount || 0} 个、新开启 ${data.enableCount || 0} 个字段的列表显示`)
      trimOpen.value = false
      trimList.value = []
    } else {
      ElMessage.error(res.msg || '精简列表字段失败')
    }
  } catch (error) {
    console.error('精简列表字段失败:', error)
    ElMessage.error('精简列表字段失败')
  } finally {
    trimConfiguring.value = false
  }
}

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

.header {
  height: 60px;
  background: #e6f7ff;
  display: flex;
  align-items: center;
  padding: 0 20px;
  box-shadow: 0 2px 4px #0001;
}

.header-buttons {
  display: flex;
  gap: 12px;
}

.header-btn {
  padding: 8px 14px;
  background: #fff;
  border: 1px solid #ddd;
  border-radius: 4px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 6px;
  transition: .2s;

  &:hover {
    background: #f0f0f0;
    border-color: #1890ff66;
  }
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
