<template>
  <el-dialog
    :model-value="modelValue"
    :title="'AI 智能判定工作流 - ' + (batch ? batch.subsystemName : '')"
    width="820px"
    append-to-body
    :show-close="!autoMode"
    :close-on-click-modal="!autoMode"
    :close-on-press-escape="!autoMode"
    @open="handleOpen"
    @closed="resetState"
  >
    <el-alert
      v-if="autoMode"
      type="info"
      :closable="false"
      show-icon
      :title="`自动执行中（${batchIndex}/${batchTotal}）：AI 返回后自动应用判定并进入下一分类批次，可点「中止批量」停止`"
      style="margin-bottom: 12px"
    />
    <el-alert
      v-if="dialogState.error"
      :title="dialogState.error"
      type="error"
      :closable="false"
      show-icon
      style="margin-bottom: 12px"
    />
    <el-alert
      v-else-if="dialogState.decisions && dialogState.decisions.length > 0"
      type="success"
      :closable="false"
      show-icon
      :title="autoMode
        ? `AI 已返回 ${dialogState.decisions.length} 个模块的判定，正在自动应用...`
        : `AI 已返回 ${dialogState.decisions.length} 个模块的判定，可调整后应用，或修改提问内容后重新生成`"
      style="margin-bottom: 12px"
    />

    <el-form label-position="top">
      <el-form-item label="提问内容（可编辑，重新执行时生效）">
        <el-input
          v-model="dialogState.question"
          type="textarea"
          :rows="8"
          :readonly="dialogState.generating"
          placeholder="正在加载提问内容..."
        />
      </el-form-item>
      <el-form-item label="AI 返回结果">
        <el-input
          v-model="dialogState.result"
          type="textarea"
          :rows="7"
          readonly
          :placeholder="dialogState.generating ? 'AI 正在判定各模块是否需要开启工作流...' : 'AI 返回的 JSON 判定数据'"
        />
      </el-form-item>
      <el-form-item
        v-if="dialogState.decisions && dialogState.decisions.length > 0"
        label="判定结果（AI 判定已预填开关，可人工调整后应用）"
      >
        <el-table :data="dialogState.decisions" style="width: 100%" border size="small" max-height="230">
          <el-table-column prop="moduleName" label="模块名称" min-width="150" show-overflow-tooltip />
          <el-table-column label="开启工作流" width="110" align="center">
            <template #default="{ row }">
              <el-switch
                v-model="row.enableWorkflow"
                :disabled="autoMode || dialogState.applying"
                @change="onEnableChange(row)"
              />
            </template>
          </el-table-column>
          <el-table-column label="绑定流程" min-width="210">
            <template #default="{ row }">
              <el-select
                v-if="row.enableWorkflow"
                v-model="row.flowCode"
                size="small"
                placeholder="选择流程"
                :disabled="autoMode || dialogState.applying"
                style="width: 100%"
              >
                <el-option
                  v-for="flow in flows"
                  :key="flow.flowCode"
                  :label="flow.flowName + '（' + flow.flowCode + '）'"
                  :value="flow.flowCode"
                />
              </el-select>
              <span v-else class="empty-text">-</span>
            </template>
          </el-table-column>
          <el-table-column prop="reason" label="建议原因" min-width="160" show-overflow-tooltip />
        </el-table>
      </el-form-item>
    </el-form>

    <template #footer>
      <template v-if="autoMode">
        <el-button type="danger" plain :disabled="dialogState.applying" @click="abortBatch">
          中止批量
        </el-button>
      </template>
      <template v-else>
        <el-button type="warning" v-if="dialogState.generating" :loading="true" @click="pauseGeneration">
          暂停生成
        </el-button>
        <el-button
          type="primary"
          v-else
          :disabled="!dialogState.question"
          @click="startGeneration"
        >
          {{ dialogState.paused ? '继续执行' : '执行生成' }}
        </el-button>
        <el-button
          type="success"
          :disabled="!dialogState.decisions || dialogState.decisions.length === 0 || dialogState.generating"
          :loading="dialogState.applying"
          @click="applyDecisions"
        >
          应用判定
        </el-button>
        <el-button :disabled="dialogState.generating" @click="handleClose">关 闭</el-button>
      </template>
    </template>
  </el-dialog>
</template>

<script setup>
import { reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { getToken } from '@/utils/auth'

const props = defineProps({
  modelValue: Boolean,
  /** 当前判定的分类批次（含 subsystemName 与模块行列表 rows） */
  batch: {
    type: Object,
    default: null
  },
  /** 已发布的工作流定义列表（AI 判定绑定时只能从中选择） */
  flows: {
    type: Array,
    default: () => []
  },
  /** 自动模式（批量执行）：AI 返回后自动应用判定并关闭弹窗，由父级驱动下一个分类批次 */
  autoMode: {
    type: Boolean,
    default: false
  },
  /** 自动模式下当前处理的分批序号 */
  batchIndex: {
    type: Number,
    default: 0
  },
  /** 自动模式下待处理的分类批次总数 */
  batchTotal: {
    type: Number,
    default: 0
  }
})

const emit = defineEmits(['update:modelValue', 'applied', 'module-done', 'closed'])

const dialogState = reactive({
  question: '',
  result: '',
  generating: false,
  paused: false,
  applying: false,
  error: '',
  decisions: [],
  taskId: ''
})

/** 中止当前流式请求的控制器 */
let abortController = null
/** 自动模式：当前批次是否已收尾（防止重复触发 module-done） */
let settled = false
/** 自动模式：关闭弹窗的延迟定时器 */
let closeTimer = null

/** 弹窗打开：构建提问内容并自动发送给 AI */
async function handleOpen() {
  if (!props.batch || !props.batch.rows || props.batch.rows.length === 0) return
  // 1. 构建按分类组织的提问内容（已发布工作流随提问提供）
  dialogState.question = buildQuestion()
  // 2. 自动将提问内容发送给 AI
  await startGeneration()
}

/** 构建当前批次提问内容 */
function buildQuestion() {
  const batch = props.batch
  const moduleLines = batch.rows
    .map((m, index) => `${index + 1}. ${m.moduleName}（模型说明：${m.moduleComment || '无'}；物理表：${m.tableName}）`)
    .join('\n')
  const flowLines = props.flows
    .map(f => `- ${f.flowCode}：${f.flowName}（版本 ${f.flowVersion || '1'}）`)
    .join('\n')
  return '你是业务系统配置顾问，请判断下列业务模块是否需要开启「工作流」（业务审批流程）。\n\n' +
    `【模块分类：${batch.subsystemName}】需要判定的模块（共 ${batch.rows.length} 个）：\n` +
    moduleLines + '\n\n' +
    '【可绑定的已发布工作流（flowCode=流程编码，只能从下列中选择，禁止自创流程编码）】\n' +
    flowLines + '\n\n' +
    '判定依据：\n' +
    '- 业务存在多级审批、流转、会签、驳回等诉求时开启工作流，并选择最匹配的流程；\n' +
    '- 仅做增删改查维护、无审批诉求的模块不需要开启，enableWorkflow 置 false；\n' +
    '- 每个模块输出 20 字以内的 reason（判定原因）。\n\n' +
    '输出硬性约束：只返回一个 JSON 对象，禁止 Markdown 代码块与任何解释文字；' +
    '结构为 {"decisions":[{"moduleName":"模块中文名","enableWorkflow":true,"flowCode":"流程编码","reason":"原因"}]}；' +
    'moduleName 必须取自上方模块清单；enableWorkflow 为 false 时 flowCode 必须为 null；清单中每个模块必须且只能出现一次。'
}

/** 从 SSE data 行提取文本片段（与 FieldGroupDialog 一致的解析逻辑） */
function extractStreamChunkText(rawContent) {
  const text = (rawContent || '').trim()
  if (!text || text === '[DONE]') {
    return ''
  }
  try {
    const parsed = JSON.parse(text)
    if (parsed && typeof parsed === 'object') {
      if (parsed.content != null) {
        return String(parsed.content)
      }
      if (parsed.choices?.[0]?.delta?.content != null) {
        return String(parsed.choices[0].delta.content)
      }
      return ''
    }
  } catch (e) {
    // 非 JSON 对象，按原样追加
  }
  return text
}

/** 宽容解析 AI 返回的 JSON 对象 */
function extractJsonObject(text) {
  if (!text) return null
  let t = text.trim()
  // 剥离可能的 markdown 代码块围栏
  const fence = t.match(/```(?:json)?\s*([\s\S]*?)```/)
  if (fence) t = fence[1].trim()
  const start = t.indexOf('{')
  const end = t.lastIndexOf('}')
  if (start < 0 || end <= start) return null
  try {
    return JSON.parse(t.substring(start, end + 1))
  } catch (e) {
    return null
  }
}

/** 执行/继续执行：向 AI 发送提问内容并流式收集结果 */
async function startGeneration() {
  if (!dialogState.question) {
    ElMessage.warning('提问内容不能为空')
    return
  }
  // 重新生成时中止上一个可能存在的请求
  if (abortController) abortController.abort()
  abortController = new AbortController()

  dialogState.generating = true
  dialogState.paused = false
  dialogState.error = ''
  dialogState.decisions = []
  dialogState.result = ''
  dialogState.taskId = 'workflow_judge_' + Date.now() + '_' + Math.random().toString(36).substring(2, 9)

  try {
    const response = await fetch(`${import.meta.env.VITE_APP_BASE_API}/ai/chat/stream`, {
      method: 'POST',
      headers: {
        'Authorization': 'Bearer ' + getToken(),
        'Content-Type': 'application/json',
        'Accept': 'text/event-stream'
      },
      signal: abortController.signal,
      body: JSON.stringify({
        content: dialogState.question,
        taskId: dialogState.taskId
      })
    })
    if (!response.ok) {
      throw new Error(`AI 接口请求失败: HTTP ${response.status}`)
    }
    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    let fullText = ''
    try {
      while (true) {
        const { value, done } = await reader.read()
        if (value) {
          buffer += decoder.decode(value, { stream: true })
        }
        let lineBreakIdx
        while ((lineBreakIdx = buffer.indexOf('\n')) >= 0) {
          const line = buffer.slice(0, lineBreakIdx).replace(/\r$/, '')
          buffer = buffer.slice(lineBreakIdx + 1)
          if (line.startsWith('data:')) {
            const content = line.slice(5).trim()
            if (content === '[DONE]') {
              dialogState.result = fullText
              handleGenerationDone()
              return
            }
            if (content !== '') {
              const chunkText = extractStreamChunkText(content)
              if (chunkText) {
                fullText += chunkText
                dialogState.result = fullText
              }
            }
          }
        }
        if (done) break
      }
    } finally {
      reader.releaseLock()
    }
    // 流结束但未收到 [DONE]（连接中断），已收集的内容仍尝试解析
    dialogState.result = fullText
    handleGenerationDone()
  } catch (err) {
    if (err.name === 'AbortError') {
      // 中止请求：自动模式由「中止批量」统一收尾，人工模式保留内容供继续执行
      dialogState.generating = false
      if (!props.autoMode) {
        dialogState.paused = true
      }
      return
    }
    console.error('AI 工作流判定流式请求失败:', err)
    dialogState.generating = false
    const failMsg = 'AI 请求失败: ' + (err.message || '未知错误') + (props.autoMode ? '' : '，可点击「继续执行」重试')
    if (props.autoMode) failAuto(failMsg)
    else dialogState.error = failMsg
  }
}

/** 生成结束：解析判定 JSON（自动模式解析成功且绑定流程全部有效时立即自动应用） */
function handleGenerationDone() {
  dialogState.generating = false
  const decisions = parseDecisions(dialogState.result)
  dialogState.decisions = decisions && decisions.length > 0 ? mergeDecisions(decisions) : []
  if (dialogState.decisions.length === 0) {
    const msg = 'AI 返回内容无法解析为判定结果，可修改提问内容后重新生成'
    if (props.autoMode) failAuto(msg)
    else dialogState.error = msg
    return
  }
  if (props.autoMode) {
    // 开启工作流的模块必须绑定已发布流程才能自动应用
    const invalid = dialogState.decisions.some(d => d.enableWorkflow && !d.flowCode)
    if (invalid) {
      failAuto('AI 返回的部分判定缺少有效绑定流程（已置空待选），无法自动应用；可稍后点击该模块行内「AI 判定」人工处理')
      return
    }
    applyDecisions()
  }
}

/** 解析 AI 返回的判定 JSON：{"decisions":[{moduleName, enableWorkflow, flowCode, reason}]} */
function parseDecisions(text) {
  const obj = extractJsonObject(text)
  const list = obj && Array.isArray(obj.decisions) ? obj.decisions : null
  if (!list) return null
  return list
    .map(d => ({
      moduleName: String(d && d.moduleName != null ? d.moduleName : '').trim(),
      enableWorkflow: !!(d && d.enableWorkflow),
      flowCode: d && d.enableWorkflow && d.flowCode ? String(d.flowCode).trim() : '',
      reason: String(d && d.reason != null ? d.reason : '').trim()
    }))
    .filter(d => d.moduleName)
}

/** 将 AI 判定结果映射为可编辑行（moduleName 关联模块；非法流程编码置空由人工选择；未覆盖模块默认不开启） */
function mergeDecisions(decisions) {
  const rows = props.batch?.rows || []
  const moduleMap = new Map(rows.map(m => [m.moduleName, m]))
  const validCodes = new Set((props.flows || []).map(f => f.flowCode))
  const coveredNames = new Set()
  const result = []
  for (const d of decisions) {
    const module = moduleMap.get(d.moduleName)
    if (!module) continue
    coveredNames.add(d.moduleName)
    let flowCode = d.flowCode
    let flowTip = ''
    if (d.enableWorkflow && !validCodes.has(flowCode)) {
      // 非法/缺失流程编码：置空由人工选择
      flowCode = ''
      flowTip = 'AI 建议的流程不在已发布列表中，请人工选择'
    }
    result.push({
      moduleId: module.moduleId,
      moduleName: module.moduleName,
      subsystemName: module.subsystemName,
      enableWorkflow: d.enableWorkflow,
      flowCode: d.enableWorkflow ? flowCode : '',
      reason: (flowTip ? flowTip + '；' : '') + d.reason
    })
  }
  // 清单中未被 AI 覆盖的模块：默认不开启，避免遗漏
  for (const module of rows) {
    if (!coveredNames.has(module.moduleName)) {
      result.push({
        moduleId: module.moduleId,
        moduleName: module.moduleName,
        subsystemName: module.subsystemName,
        enableWorkflow: false,
        flowCode: '',
        reason: 'AI 未返回该模块的判定，默认不开启，可人工调整'
      })
    }
  }
  return result
}

/** 结果行开关切换：关闭开启时清空已选流程 */
function onEnableChange(row) {
  if (!row.enableWorkflow) {
    row.flowCode = ''
  }
}

/** 应用判定：批量更新模块的启用开关与绑定流程（自动模式跳过确认并自动收尾） */
async function applyDecisions() {
  if (!dialogState.decisions || dialogState.decisions.length === 0) return
  if (dialogState.decisions.some(d => d.enableWorkflow && !d.flowCode)) {
    ElMessage.warning('存在开启工作流但未绑定流程的模块，请先为每个模块选择流程')
    return
  }
  if (!props.autoMode) {
    const enabledList = dialogState.decisions.filter(d => d.enableWorkflow)
    const enabledText = enabledList.length > 0
      ? '\n' + enabledList.map(d => `- ${d.moduleName}：${flowNameOf(d.flowCode)}（${d.flowCode}）`).join('\n')
      : ''
    try {
      await ElMessageBox.confirm(
        `确定为「${props.batch?.subsystemName}」的 ${dialogState.decisions.length} 个模块应用工作流配置？\n` +
          `其中 ${enabledList.length} 个模块将开启工作流：${enabledText}`,
        '应用工作流判定',
        { type: 'info', confirmButtonText: '确定应用', cancelButtonText: '取消' }
      )
    } catch {
      return
    }
  }
  dialogState.applying = true
  try {
    const res = await request({
      url: '/sysintro/module/workflow/save',
      method: 'post',
      data: {
        items: dialogState.decisions.map(d => ({
          moduleId: d.moduleId,
          enabled: d.enableWorkflow ? '1' : '0',
          flowCode: d.enableWorkflow ? d.flowCode : null
        }))
      }
    })
    if (res.code === 200) {
      const count = res.data?.enabledCount ?? dialogState.decisions.filter(d => d.enableWorkflow).length
      ElMessage.success(`「${props.batch?.subsystemName}」工作流配置应用成功：${count} 个模块开启工作流`)
      if (props.autoMode) {
        // 自动模式：短暂停留展示应用结果后自动关闭，进入下一个分类批次
        closeTimer = setTimeout(() => {
          emit('update:modelValue', false)
          settleModule({ success: true })
        }, 900)
      } else {
        emit('applied', res.data)
        emit('update:modelValue', false)
      }
    } else {
      const failMsg = res.msg || '应用工作流配置失败'
      ElMessage.error(failMsg)
      if (props.autoMode) failAuto(failMsg)
      else dialogState.error = failMsg
    }
  } catch (error) {
    console.error('应用工作流配置失败:', error)
    const failMsg = '应用工作流配置失败: ' + (error.message || '未知错误')
    if (props.autoMode) failAuto(failMsg)
    else dialogState.error = failMsg
  } finally {
    dialogState.applying = false
  }
}

/** 流程编码 -> 流程名称 */
function flowNameOf(code) {
  const flow = props.flows.find(f => f.flowCode === code)
  return flow ? flow.flowName : code
}

/** 暂停生成：中止当前流式请求（保留已生成内容，仅人工模式） */
function pauseGeneration() {
  if (abortController) {
    abortController.abort()
    abortController = null
  }
  dialogState.generating = false
  dialogState.paused = true
  ElMessage.info('已暂停生成，可修改提问内容后点击「继续执行」重新生成')
}

/** 自动模式：处理失败，短暂展示错误后自动关闭进入下一个分类批次 */
function failAuto(msg) {
  dialogState.error = msg
  clearTimeout(closeTimer)
  closeTimer = setTimeout(() => {
    emit('update:modelValue', false)
    settleModule({ success: false, msg })
  }, 900)
}

/** 自动模式：批次处理收尾，保证每个批次只触发一次 module-done */
function settleModule(result) {
  if (settled) return
  settled = true
  emit('module-done', result)
}

/** 自动模式：中止整个批量执行 */
function abortBatch() {
  clearTimeout(closeTimer)
  closeTimer = null
  if (abortController) {
    abortController.abort()
    abortController = null
  }
  dialogState.generating = false
  emit('update:modelValue', false)
  settleModule({ success: false, aborted: true, msg: '已手动中止批量执行' })
}

/** 关闭弹窗（仅人工模式） */
function handleClose() {
  if (abortController) {
    abortController.abort()
    abortController = null
  }
  dialogState.generating = false
  emit('update:modelValue', false)
}

/** 重置弹窗状态 */
function resetState() {
  if (abortController) {
    abortController.abort()
    abortController = null
  }
  clearTimeout(closeTimer)
  closeTimer = null
  settled = false
  dialogState.question = ''
  dialogState.result = ''
  dialogState.generating = false
  dialogState.paused = false
  dialogState.applying = false
  dialogState.error = ''
  dialogState.decisions = []
  dialogState.taskId = ''
  // 通知父级弹窗已关闭（人工模式用于清理行级判定中状态）
  emit('closed')
}
</script>

<style scoped lang="scss">
.empty-text {
  color: #bfbfbf;
}
</style>
