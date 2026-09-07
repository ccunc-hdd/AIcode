<template>
  <div class="step-wrap">
    <div class="content-header">
      <div class="content-title">
        <el-icon><Connection /></el-icon>
        <span>配置工作流</span>
      </div>
      <div class="header-actions">
        <div v-if="batchLoading" class="batch-progress-tip">
          正在 AI 判定 {{ processedCount }}/{{ pendingCount }}，请稍候...
        </div>
        <button
          class="relate-btn"
          :disabled="batchLoading || candidateRows.length === 0"
          @click="runBatchAiJudge"
        >
          <el-icon><MagicStick /></el-icon> AI 判定批量操作
        </button>
      </div>
    </div>

    <!-- 1. 尚未发布任何工作流：提示先配置 -->
    <el-empty
      v-if="!loading && flows.length === 0"
      description="尚未发布任何工作流流程，请先在「流程管理」中设计并发布流程后再执行本步骤"
      :image-size="120"
    >
      <el-button type="primary" @click="goFlowDefinition">
        <el-icon><Setting /></el-icon> 去配置工作流
      </el-button>
    </el-empty>

    <template v-else>
      <!-- 2. 已发布工作流列表：AI 判定时仅可从以下流程中选择绑定 -->
      <el-alert type="info" :closable="false" show-icon style="margin-bottom: 15px">
        <template #title>
          AI 判定时会将以下 <b>{{ flows.length }}</b> 个已发布工作流随提问提供给 AI，绑定只能从其中选择：
        </template>
        <div class="flow-tags">
          <el-tag
            v-for="flow in flows"
            :key="flow.flowCode"
            type="success"
            effect="plain"
            class="flow-tag"
          >
            {{ flow.flowName }}（{{ flow.flowCode }}）
          </el-tag>
        </div>
      </el-alert>

      <!-- 3. 模块清单：勾选需要判定的模块（已启用工作流的模块不参与判定） -->
      <div class="module-table-container">
        <el-table
          v-loading="loading"
          :data="modules"
          style="width: 100%"
          border
          stripe
          @selection-change="handleSelectionChange"
        >
          <el-table-column
            type="selection"
            width="45"
            align="center"
            :selectable="row => row.isWorkflowEnabled !== '1'"
          />
          <el-table-column label="模块名称" min-width="170">
            <template #default="{ row }">
              <div class="module-name-cell">
                <span class="module-name-text">{{ row.moduleName }}</span>
                <div class="module-table-name">{{ row.tableName }}</div>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="subsystemName" label="模块分类" min-width="140" />
          <el-table-column label="模型说明" min-width="180">
            <template #default="{ row }">
              <el-tooltip
                v-if="row.moduleComment"
                placement="top"
                effect="dark"
                :content="row.moduleComment"
                :show-after="300"
              >
                <span class="comment-ellipsis">{{ row.moduleComment }}</span>
              </el-tooltip>
              <span v-else class="empty-text">-</span>
            </template>
          </el-table-column>
          <el-table-column label="工作流状态" width="130" align="center">
            <template #default="{ row }">
              <el-tooltip
                v-if="row.isWorkflowEnabled === '1' && row.flowCode"
                placement="top"
                effect="dark"
                :content="'绑定流程：' + flowNameOf(row.flowCode) + '（' + row.flowCode + '）'"
              >
                <el-tag type="success" size="small" effect="light">已启用</el-tag>
              </el-tooltip>
              <el-tag v-else-if="row.isWorkflowEnabled === '1'" type="success" size="small" effect="light">已启用</el-tag>
              <el-tag v-else-if="row._aiStatus === 'running'" type="primary" size="small" effect="dark">判定中...</el-tag>
              <el-tooltip v-else-if="row._aiStatus === 'failed' && row._aiMsg" placement="top" effect="dark">
                <template #content>
                  <div class="tip-line" style="max-width: 300px">{{ row._aiMsg }}</div>
                </template>
                <el-tag type="danger" size="small" effect="light">判定失败</el-tag>
              </el-tooltip>
              <el-tag v-else type="info" size="small" effect="plain">未启用</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="130" align="center" fixed="right">
            <template #default="{ row }">
              <el-button
                type="warning"
                size="small"
                :disabled="batchLoading || row.isWorkflowEnabled === '1'"
                @click="openWorkflowDialog(row)"
              >
                <el-icon><MagicStick /></el-icon> AI 判定
              </el-button>
            </template>
          </el-table-column>
        </el-table>
        <div class="table-tip">
          已选 <b class="count-num">{{ checkedRows.length }}</b> 个模块参与 AI 判定（已启用工作流的模块自动排除；可勾选单个模块后用行内「AI 判定」单独处理）
        </div>
      </div>
    </template>

    <!-- AI 工作流判定弹窗：批量时自动模式逐个分类批次展示执行过程；行内按钮为人工模式 -->
    <WorkflowDialog
      v-model="workflowDialog.open"
      :batch="workflowDialog.batch"
      :flows="flows"
      :auto-mode="workflowDialog.autoMode"
      :batch-index="workflowDialog.batchIndex"
      :batch-total="workflowDialog.batchTotal"
      @applied="handleDialogApplied"
      @module-done="handleModuleDone"
      @closed="handleDialogClosed"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Connection, MagicStick, Setting } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { getAppPath } from '@/utils/huidiandian'
import WorkflowDialog from './WorkflowDialog.vue'

const router = useRouter()
// 步骤完成事件：通知父级持久化进度
const emit = defineEmits(['finished'])

// ===================== 数据 =====================

const loading = ref(false)
// 模块清单（含 flowCode/isWorkflowEnabled）
const modules = ref([])
// 已发布的工作流定义列表
const flows = ref([])
// 勾选参与判定的模块
const checkedRows = ref([])
const batchLoading = ref(false)
const processedCount = ref(0)
const pendingCount = ref(0)

// AI 工作流判定弹窗状态（autoMode=true 时为批量自动执行模式）
const workflowDialog = ref({
  open: false,
  batch: null,
  autoMode: false,
  batchIndex: 0,
  batchTotal: 0
})

// 批量模式：当前分类批次处理完成的回调（弹窗 module-done 事件驱动）
let moduleDoneResolver = null
let moduleDoneTimer = null

// ===================== 计算属性 =====================

/** 未启用工作流、可参与判定的模块 */
const candidateRows = computed(() => modules.value.filter(m => m.isWorkflowEnabled !== '1'))

/** 流程编码 -> 流程名称 */
function flowNameOf(code) {
  const flow = flows.value.find(f => f.flowCode === code)
  return flow ? flow.flowName : code
}

// ===================== 加载 =====================

/** 加载模块工作流检查结果（保留旧行执行状态，避免刷新丢失成功/失败反馈） */
async function loadCheck() {
  loading.value = true
  try {
    const res = await request({
      url: '/sysintro/module/workflow/check/list',
      method: 'get'
    })
    if (res.code === 200 && res.data) {
      // 按 moduleId 保留上一轮的执行状态（_aiStatus/_aiMsg）
      const prevMap = new Map(modules.value.map(row => [row.moduleId, { s: row._aiStatus, m: row._aiMsg }]))
      modules.value = (res.data.modules || []).map(row => {
        const prev = prevMap.get(row.moduleId)
        return prev
          ? { ...row, _aiStatus: prev.s, _aiMsg: prev.m }
          : { ...row, _aiStatus: '' }
      })
      flows.value = res.data.flows || []
    } else {
      modules.value = []
      flows.value = []
      ElMessage.error(res.msg || '加载工作流检查数据失败')
    }
  } catch (error) {
    console.error('加载工作流检查数据失败:', error)
    modules.value = []
    flows.value = []
  } finally {
    loading.value = false
  }
}

/** 跳转流程定义管理页 */
function goFlowDefinition() {
  router.push(getAppPath('/flow/definition')).catch(() => {
    // 路由未注册时给出提示，避免页面异常
    ElMessage.info('未找到流程管理页面，请在系统菜单中进入「流程管理」')
  })
}

/** 表格勾选变化：同步选中模块 */
function handleSelectionChange(rows) {
  checkedRows.value = rows
}

// ===================== 弹窗驱动 =====================

/** 等待弹窗完成当前分类批次（成功/失败/中止），带兜底超时避免流程挂死 */
function waitModuleDone() {
  return new Promise(resolve => {
    moduleDoneResolver = resolve
    clearTimeout(moduleDoneTimer)
    moduleDoneTimer = setTimeout(() => {
      const resolver = moduleDoneResolver
      moduleDoneResolver = null
      if (resolver) resolver({ success: false, msg: '执行超时，已跳过该批次' })
    }, 180000)
  })
}

/** 弹窗 module-done 事件：唤醒批量流程进入下一个分类批次 */
function handleModuleDone(result) {
  clearTimeout(moduleDoneTimer)
  const resolver = moduleDoneResolver
  moduleDoneResolver = null
  if (resolver) resolver(result)
}

/** 打开单模块 AI 判定弹窗（人工模式：展示提问内容并自动发送给 AI，可暂停/继续） */
function openWorkflowDialog(row) {
  // 行级标记判定中（应用成功置成功；未应用关闭后由 handleDialogClosed 清理）
  row._aiStatus = 'running'
  row._aiMsg = ''
  workflowDialog.value = {
    open: true,
    batch: { subsystemName: row.subsystemName, rows: [{ ...row }] },
    autoMode: false,
    batchIndex: 0,
    batchTotal: 0
  }
}

/** 人工模式判定应用成功：标记行状态、刷新列表并标记步骤完成 */
async function handleDialogApplied() {
  const dialog = workflowDialog.value
  const batchRows = dialog.batch?.rows || []
  if (dialog.batch && batchRows.length === 1) {
    const target = modules.value.find(m => m.moduleId === batchRows[0].moduleId)
    if (target) {
      target._aiStatus = 'success'
      target._aiMsg = ''
    }
  }
  await loadCheck()
  // 有判定成功落库，标记步骤完成
  emit('finished')
}

/** 人工模式弹窗关闭：未应用判定时清理行级「判定中」状态 */
function handleDialogClosed() {
  const dialog = workflowDialog.value
  if (!dialog.batch || dialog.autoMode) return
  const batchRows = dialog.batch.rows || []
  batchRows.forEach(batchRow => {
    const target = modules.value.find(m => m.moduleId === batchRow.moduleId)
    if (target && target._aiStatus === 'running') {
      target._aiStatus = ''
      target._aiMsg = ''
    }
  })
}

/** 简易延时 */
function sleep(ms) {
  return new Promise(resolve => setTimeout(resolve, ms))
}

// ===================== AI 批量判定 =====================

/** AI 判定批量操作：按模块分类分批，自动弹出处理弹窗逐个分类展示执行过程并自动应用 */
async function runBatchAiJudge() {
  if (checkedRows.value.length === 0) {
    ElMessage.warning('请先勾选需要判定的模块（已启用工作流的模块自动排除）')
    return
  }
  const batches = buildBatches(checkedRows.value)
  const flowText = flows.value.map(f => `- ${f.flowName}（${f.flowCode}）`).join('\n')
  try {
    await ElMessageBox.confirm(
      '确定执行 AI 判定批量操作？\n\n' +
        `将为 ${checkedRows.value.length} 个模块按模块分类分 ${batches.length} 批，逐个弹出处理弹窗：自动展示提问内容并调用 AI，AI 返回后自动应用并进入下一分类批次：\n` +
        batches.map(b => `- ${b.subsystemName}（${b.rows.length} 个模块）`).join('\n') + '\n\n' +
        '随提问提供给 AI 的已发布工作流（' + flows.value.length + ' 个，绑定时只能从中选择）：\n' +
        flowText + '\n\n执行过程中可随时点击弹窗内「中止批量」停止。',
      'AI 判定批量操作',
      { type: 'warning', confirmButtonText: '开始执行', cancelButtonText: '取消' }
    )
  } catch {
    return
  }

  batchLoading.value = true
  pendingCount.value = batches.length
  processedCount.value = 0
  let successCount = 0
  const failList = []
  let aborted = false
  try {
    for (let i = 0; i < batches.length; i++) {
      const batch = batches[i]
      batch.rows.forEach(row => {
        row._aiStatus = 'running'
        row._aiMsg = ''
      })
      processedCount.value = i + 1
      // 打开弹窗：自动展示提问内容并发送给 AI，等待本分类批次处理完成（成功/失败/中止）
      const donePromise = waitModuleDone()
      workflowDialog.value = {
        open: true,
        batch: { subsystemName: batch.subsystemName, rows: batch.rows.map(row => ({ ...row })) },
        autoMode: true,
        batchIndex: i + 1,
        batchTotal: batches.length
      }
      const result = await donePromise
      if (result && result.aborted) {
        aborted = true
        batch.rows.forEach(row => {
          row._aiStatus = ''
          row._aiMsg = ''
        })
        break
      }
      if (result && result.success) {
        batch.rows.forEach(row => {
          row._aiStatus = 'success'
          row._aiMsg = ''
        })
        successCount++
      } else {
        const failMsg = (result && result.msg) || '执行失败'
        batch.rows.forEach(row => {
          row._aiStatus = 'failed'
          row._aiMsg = failMsg
        })
        failList.push({ subsystemName: batch.subsystemName, msg: failMsg })
      }
      // 等待弹窗关闭动画结束后再打开下一个分类批次
      await sleep(450)
    }
  } finally {
    batchLoading.value = false
    workflowDialog.value.open = false
    // 重新加载列表，刷新各模块工作流启用状态
    await loadCheck()
  }

  // 汇总结果
  const failText = failList.map(f => `「${f.subsystemName}」：${f.msg}`).join('\n')
  let summary = `成功 ${successCount} 个分类批次，失败 ${failList.length} 个分类批次${failText ? '：\n' + failText : ''}`
  if (aborted) {
    summary = '已手动中止批量执行。\n\n' + summary
  }
  summary += '\n\n失败模块（AI 未给出有效绑定流程或解析失败）可勾选后点击行内「AI 判定」弹窗单独处理。'
  if (failList.length === 0 && !aborted) {
    ElMessage.success(`AI 判定完成：${successCount} 个分类批次的模块已应用工作流配置`)
  } else {
    await ElMessageBox.alert(
      summary,
      'AI 判定批量操作完成',
      { type: successCount > 0 ? 'warning' : 'error', confirmButtonText: '知道了' }
    )
  }
  // 存在成功应用的模块，标记步骤完成
  if (successCount > 0) {
    emit('finished')
  }
}

/** 按模块分类分组（保持模块原有顺序） */
function buildBatches(rows) {
  const groupMap = new Map()
  for (const row of rows) {
    if (!groupMap.has(row.subsystemName)) {
      groupMap.set(row.subsystemName, [])
    }
    groupMap.get(row.subsystemName).push(row)
  }
  return Array.from(groupMap.entries()).map(([subsystemName, list]) => ({ subsystemName, rows: list }))
}

// 生命周期：进入本步骤时加载
onMounted(() => {
  loadCheck()
})
</script>

<style scoped lang="scss">
.step-wrap {
  width: 100%;
}

.content-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 1px solid #eee;
}

.content-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.header-actions {
  display: flex;
  gap: 8px;
  align-items: center;
}

.batch-progress-tip {
  font-size: 13px;
  color: #1890ff;
}

.relate-btn {
  padding: 6px 12px;
  border: 1px solid #1890ff;
  color: #1890ff;
  background: #fff;
  border-radius: 4px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 6px;

  &:hover {
    background: #e6f7ff;
  }

  &:disabled {
    opacity: .5;
    cursor: not-allowed;
    background: #fff;
  }
}

.flow-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.flow-tag {
  font-size: 13px;
}

.module-table-container {
  width: 100%;
}

.table-tip {
  margin-top: 8px;
  font-size: 13px;
  color: #909399;
}

.count-num {
  color: #1890ff;
  font-size: 14px;
}

.module-name-cell {
  text-align: left;
}

.module-name-text {
  font-weight: 500;
  color: #303133;
  margin-right: 6px;
}

.module-table-name {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

.comment-ellipsis {
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: bottom;
}

.empty-text {
  color: #bfbfbf;
}
</style>

<style>
/* 悬浮提示内容（teleport 到 body，需全局样式） */
.tip-line {
  line-height: 1.8;
  max-width: 320px;
  white-space: normal;
}
</style>
