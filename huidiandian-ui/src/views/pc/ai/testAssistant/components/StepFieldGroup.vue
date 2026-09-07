<template>
  <div class="step-wrap">
    <div class="content-header">
      <div class="content-title">
        <el-icon><LayoutGrid /></el-icon>
        <span>设置字段分组</span>
      </div>
      <div class="header-actions">
        <div v-if="batchLoading" class="batch-progress-tip">
          正在 AI 分组 {{ processedCount }}/{{ pendingCount }}，请稍候...
        </div>
        <button class="relate-btn" :disabled="batchLoading" @click="runBatchAiGroup">
          <el-icon><MagicStick /></el-icon> AI 分组批量操作
        </button>
      </div>
    </div>

    <el-alert
      v-if="!batchLoading"
      type="info"
      :closable="false"
      show-icon
      title="批量操作说明"
      description="将调用 AI 为满足条件的模块（业务字段不少于 9 个且尚未配置分组）自动判断字段归属并保存分组；字段数不足或已存在分组的模块自动跳过。"
      style="margin-bottom: 15px"
    />

    <div class="module-table-container">
      <el-table
        v-loading="loading"
        :data="list"
        style="width: 100%"
        border
        stripe
      >
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column label="模块名称" min-width="180">
          <template #default="{ row }">
            <div class="module-name-cell">
              <span class="module-name-text">{{ row.moduleName }}</span>
              <el-tag v-if="row.autoGroup && !batchLoading" type="warning" size="small" effect="light">待AI分组</el-tag>
              <div class="module-table-name">{{ row.tableName }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="subsystemName" label="模块分类" min-width="110" />
        <el-table-column label="字段数量" width="110" align="center">
          <template #default="{ row }">
            <span class="tab-text"><b class="count-num">{{ row.fieldCount }}</b> 个字段</span>
          </template>
        </el-table-column>
        <el-table-column label="分组数量" min-width="160" align="center">
          <template #default="{ row }">
            <el-tooltip
              v-if="row.groupNames && row.groupNames.length > 0"
              placement="top"
              effect="dark"
              popper-class="relate-tip-popper"
            >
              <template #content>
                <div class="tip-line">{{ row.groupNames.join('、') }}</div>
              </template>
              <span class="tab-text"><b class="count-num">{{ row.groupCount }}</b> 个分组</span>
            </el-tooltip>
            <span v-else class="empty-text">未分组</span>
          </template>
        </el-table-column>
        <el-table-column label="AI 分组状态" width="140" align="center">
          <template #default="{ row }">
            <el-tag v-if="row._aiStatus === 'running'" type="primary" size="small" effect="dark">分组中...</el-tag>
            <el-tooltip v-else-if="row._aiStatus === 'failed' && row._aiMsg" placement="top" effect="dark">
              <template #content>
                <div class="tip-line" style="max-width: 300px">{{ row._aiMsg }}</div>
              </template>
              <el-tag type="danger" size="small" effect="light">分组失败</el-tag>
            </el-tooltip>
            <!-- 已配置分组（含此前 AI 分组成功落库）：服务端持久化事实，重载页面后依然展示 -->
            <el-tag v-else-if="hasGroups(row)" type="success" size="small" effect="light">已分组</el-tag>
            <!-- 满足 AI 分组条件但尚无分组：待处理 -->
            <span v-else-if="row.autoGroup" class="pending-text">未分组</span>
            <span v-else class="empty-text">-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="250" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="warning" size="small" :disabled="batchLoading || !row.autoGroup" @click="openFieldGroupDialog(row)">
              <el-icon><MagicStick /></el-icon> AI 分组
            </el-button>
            <el-button type="primary" size="small" @click="showVisualColumn(row)">
              <el-icon><Eye /></el-icon> 查看
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- AI 分组处理弹窗：批量时自动模式逐个展示执行过程；行内按钮为人工模式 -->
    <FieldGroupDialog
      v-model="fieldGroupDialog.open"
      :module-row="fieldGroupDialog.row"
      :auto-mode="fieldGroupDialog.autoMode"
      :batch-index="fieldGroupDialog.batchIndex"
      :batch-total="fieldGroupDialog.batchTotal"
      @applied="handleGroupApplied"
      @module-done="handleModuleDone"
      @closed="handleDialogClosed"
    />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Grid, MagicStick, View } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { getAppPath } from '@/utils/huidiandian'
import FieldGroupDialog from './FieldGroupDialog.vue'

const router = useRouter()
// 步骤完成事件：通知父级持久化进度
const emit = defineEmits(['finished'])
// 图标别名
const LayoutGrid = Grid
const Eye = View

// 字段分组检查列表
const list = ref([])
const loading = ref(false)
const batchLoading = ref(false)
const processedCount = ref(0)
const pendingCount = ref(0)

// AI 分组弹窗状态（autoMode=true 时为批量自动执行模式）
const fieldGroupDialog = ref({
  open: false,
  row: null,
  autoMode: false,
  batchIndex: 0,
  batchTotal: 0
})

// 批量模式：当前模块处理完成的回调（弹窗 module-done 事件驱动）
let moduleDoneResolver = null
let moduleDoneTimer = null

/** 等待弹窗完成当前模块（成功/失败/中止），带兜底超时避免流程挂死 */
function waitModuleDone() {
  return new Promise(resolve => {
    moduleDoneResolver = resolve
    clearTimeout(moduleDoneTimer)
    moduleDoneTimer = setTimeout(() => {
      const resolver = moduleDoneResolver
      moduleDoneResolver = null
      if (resolver) resolver({ success: false, msg: '执行超时，已跳过该模块' })
    }, 180000)
  })
}

/** 弹窗 module-done 事件：唤醒批量流程进入下一个模块 */
function handleModuleDone(result) {
  clearTimeout(moduleDoneTimer)
  const resolver = moduleDoneResolver
  moduleDoneResolver = null
  if (resolver) resolver(result)
}

/** 打开单模块 AI 分组弹窗（人工模式：展示提问内容并自动发送给 AI，可暂停/继续） */
function openFieldGroupDialog(row) {
  // 行级标记分组中（应用成功置成功；未应用关闭后由 handleDialogClosed 清理）
  row._aiStatus = 'running'
  row._aiMsg = ''
  fieldGroupDialog.value = {
    open: true,
    row: { ...row },
    autoMode: false,
    batchIndex: 0,
    batchTotal: 0
  }
}

/** 人工模式弹窗关闭：未应用分组时清理行级「分组中」状态 */
function handleDialogClosed() {
  const dialog = fieldGroupDialog.value
  if (!dialog.row || dialog.autoMode) return
  const target = list.value.find(m => m.moduleId === dialog.row.moduleId)
  if (target && target._aiStatus === 'running') {
    target._aiStatus = ''
    target._aiMsg = ''
  }
}

/** 模块是否已配置字段分组（存在 remark 分组标题，服务端持久化事实） */
function hasGroups(row) {
  return Array.isArray(row.groupNames) && row.groupNames.length > 0
}

/** 简易延时 */
function sleep(ms) {
  return new Promise(resolve => setTimeout(resolve, ms))
}

/** 单模块分组应用成功：标记行状态、刷新列表并标记步骤完成 */
async function handleGroupApplied() {
  // 行级标记分组成功
  const dialog = fieldGroupDialog.value
  const target = list.value.find(m => m.moduleId === dialog.row?.moduleId)
  if (target) {
    target._aiStatus = 'success'
    target._aiMsg = ''
  }
  await loadCheckList()
  // 有分组成功落库，标记步骤完成
  emit('finished')
}

/** 加载字段分组检查列表（保留旧行执行状态，避免刷新丢失成功/失败反馈） */
async function loadCheckList() {
  loading.value = true
  try {
    const res = await request({
      url: '/sysintro/module/fieldGroup/check/list',
      method: 'get'
    })
    if (res.code === 200 && res.data) {
      // 按 moduleId 保留上一轮的执行状态（_aiStatus/_aiMsg）
      const prevMap = new Map(list.value.map(row => [row.moduleId, { s: row._aiStatus, m: row._aiMsg }]))
      list.value = (res.data || []).map(row => {
        const prev = prevMap.get(row.moduleId)
        return prev
          ? { ...row, _aiStatus: prev.s, _aiMsg: prev.m }
          : { ...row, _aiStatus: '' }
      })
    } else {
      list.value = []
      ElMessage.error(res.msg || '加载字段分组列表失败')
    }
  } catch (error) {
    console.error('加载字段分组列表失败:', error)
    list.value = []
    ElMessage.error('加载字段分组列表失败')
  } finally {
    loading.value = false
  }
}

/** AI 分组批量操作：自动弹出处理弹窗，逐个模块展示执行过程并自动应用 */
async function runBatchAiGroup() {
  // 列表未加载时先加载
  if (list.value.length === 0 && !loading.value) {
    await loadCheckList()
  }
  // 找出满足自动分组条件的模块
  const pending = list.value.filter(m => m.autoGroup)
  if (pending.length === 0) {
    ElMessage.info('没有满足 AI 分组条件的模块：需业务字段不少于 9 个且尚未配置分组')
    // 无待处理模块说明分组工作已完成，标记步骤完成
    emit('finished')
    return
  }
  const moduleText = pending.slice(0, 6)
    .map(m => `「${m.moduleName}」(${m.fieldCount}个字段)`)
    .join('、')
  try {
    await ElMessageBox.confirm(
      '确定执行 AI 分组批量操作？\n\n' +
        `将为 ${pending.length} 个模块逐个弹出处理弹窗：自动展示提问内容并调用 AI，AI 返回分组后自动应用并进入下一个模块：\n` +
        moduleText + (pending.length > 6 ? ` 等 ${pending.length} 个模块` : '') +
        '\n\n执行过程中可随时点击弹窗内「中止批量」停止。',
      'AI 分组批量操作',
      { type: 'warning', confirmButtonText: '开始执行', cancelButtonText: '取消' }
    )
  } catch {
    return
  }

  batchLoading.value = true
  pendingCount.value = pending.length
  processedCount.value = 0
  let successCount = 0
  const failList = []
  let aborted = false
  try {
    for (let i = 0; i < pending.length; i++) {
      const row = pending[i]
      row._aiStatus = 'running'
      row._aiMsg = ''
      processedCount.value = i + 1
      // 打开弹窗：自动展示提问内容并发送给 AI，等待本模块处理完成（成功/失败/中止）
      const donePromise = waitModuleDone()
      fieldGroupDialog.value = {
        open: true,
        row: { ...row },
        autoMode: true,
        batchIndex: i + 1,
        batchTotal: pending.length
      }
      const result = await donePromise
      if (result && result.aborted) {
        aborted = true
        row._aiStatus = ''
        break
      }
      if (result && result.success) {
        row._aiStatus = 'success'
        successCount++
      } else {
        row._aiStatus = 'failed'
        row._aiMsg = (result && result.msg) || '执行失败'
        failList.push({ moduleName: row.moduleName, msg: row._aiMsg })
      }
      // 等待弹窗关闭动画结束后再打开下一个模块
      await sleep(450)
    }
  } finally {
    batchLoading.value = false
    fieldGroupDialog.value.open = false
    // 重新加载列表，刷新各模块分组状态
    await loadCheckList()
  }

  // 汇总结果
  const failText = failList.map(f => `「${f.moduleName}」：${f.msg}`).join('\n')
  let summary = `成功 ${successCount} 个，失败 ${failList.length} 个${failText ? '：\n' + failText : ''}`
  if (aborted) {
    summary = '已手动中止批量执行。\n\n' + summary
  }
  summary += '\n\n失败模块可点击行内「AI 分组」弹窗单独处理，或在可视化字段维护中手工调整。'
  if (failList.length === 0 && !aborted) {
    ElMessage.success(`AI 分组完成：${successCount} 个模块已设置字段分组`)
  } else {
    await ElMessageBox.alert(
      summary,
      'AI 分组批量操作完成',
      { type: successCount > 0 ? 'warning' : 'error', confirmButtonText: '知道了' }
    )
  }
  // 存在成功配置的分组，标记步骤完成
  if (successCount > 0) {
    emit('finished')
  }
}

/** 打开模块可视化字段维护 */
function showVisualColumn(row) {
  router.push(getAppPath('/columns/model/visualColumn/' + row.moduleId))
}

// 生命周期：进入本步骤时加载
onMounted(() => {
  loadCheckList()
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

  &:hover {
    background: #e6f7ff;
  }

  &:disabled {
    opacity: .5;
    cursor: not-allowed;
    background: #fff;
  }
}

.module-table-container {
  width: 100%;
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

.tab-text {
  cursor: pointer;
  color: #606266;
}

.count-num {
  color: #1890ff;
  font-size: 14px;
}

.empty-text {
  color: #bfbfbf;
}

.pending-text {
  color: #e6a23c;
}
</style>

<style>
/* 悬浮提示内容（teleport 到 body，需全局样式） */
.relate-tip-popper .tip-line {
  line-height: 1.8;
  max-width: 320px;
  white-space: normal;
}
</style>
