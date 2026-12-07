<template>
  <el-dialog
    :model-value="modelValue"
    :title="'AI 字段分组 - ' + (moduleRow ? moduleRow.moduleName : '')"
    width="780px"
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
      :title="`自动执行中（${batchIndex}/${batchTotal}）：AI 返回后自动应用分组并进入下一个模块，可点「中止批量」停止`"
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
      v-else-if="dialogState.groups && dialogState.groups.length > 0"
      type="success"
      :closable="false"
      show-icon
      :title="autoMode
        ? `AI 已返回 ${dialogState.groups.length} 个分组，正在自动应用...`
        : `AI 已返回 ${dialogState.groups.length} 个分组，可直接应用，或修改提问内容后重新生成`"
      style="margin-bottom: 12px"
    />

    <el-form label-position="top">
      <el-form-item label="提问内容（可编辑，重新执行时生效）">
        <el-input
          v-model="dialogState.question"
          type="textarea"
          :rows="9"
          :readonly="dialogState.generating"
          placeholder="正在加载提问内容..."
        />
      </el-form-item>
      <el-form-item label="AI 返回结果">
        <el-input
          v-model="dialogState.result"
          type="textarea"
          :rows="11"
          readonly
          :placeholder="dialogState.generating ? 'AI 正在生成分组方案...' : 'AI 返回的 JSON 分组数据'"
        />
      </el-form-item>
      <el-form-item v-if="dialogState.groups && dialogState.groups.length > 0" label="分组预览">
        <div class="group-preview">
          <div v-for="(g, gIdx) in dialogState.groups" :key="gIdx" class="group-line">
            <span class="group-name">{{ g.name }}</span>
            <span class="group-count">{{ g.columns.length }} 个字段</span>
            <span class="group-fields">{{ formatGroupFields(g.columns) }}</span>
          </div>
        </div>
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
          :disabled="!dialogState.groups || dialogState.groups.length === 0 || dialogState.generating"
          :loading="dialogState.applying"
          @click="applyGroups"
        >
          应用分组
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
  /** 模块行（含 moduleId/moduleName/fields 等字段分组检查信息） */
  moduleRow: {
    type: Object,
    default: null
  },
  /** 自动模式（批量执行）：AI 返回后自动应用分组并关闭弹窗，由父级驱动下一个模块 */
  autoMode: {
    type: Boolean,
    default: false
  },
  /** 自动模式下当前处理的模块序号 */
  batchIndex: {
    type: Number,
    default: 0
  },
  /** 自动模式下待处理的模块总数 */
  batchTotal: {
    type: Number,
    default: 0
  }
})

const emit = defineEmits(['update:modelValue', 'applied', 'module-done', 'closed'])

// 字段智能分组提示词 ID（见 sql/add_assist_field_group_prompt.sql）
const FIELD_GROUP_PROMPT_ID = '320000000000000023'

const dialogState = reactive({
  question: '',
  result: '',
  generating: false,
  paused: false,
  applying: false,
  error: '',
  groups: [],
  taskId: ''
})

/** 中止当前流式请求的控制器 */
let abortController = null
/** 自动模式：当前模块是否已收尾（防止重复触发 module-done） */
let settled = false
/** 自动模式：关闭弹窗的延迟定时器 */
let closeTimer = null

/** 弹窗打开：加载提示词并自动发送给 AI */
async function handleOpen() {
  const row = props.moduleRow
  if (!row) return
  const fieldListText = buildFieldListText(row.fields)
  // 1. 尝试获取渲染后的提示词（{target_module} 已替换为模块名）
  let content = ''
  try {
    const res = await request({
      url: '/ai/prompt/detail',
      method: 'get',
      params: { id: FIELD_GROUP_PROMPT_ID, moduleId: row.moduleId }
    })
    if (res.code === 200 && res.content) {
      content = res.content
    }
  } catch (error) {
    console.error('获取 AI 分组提示词失败:', error)
  }
  if (!content) {
    // 2. 提示词未配置时使用兜底提示词，保证单模块处理可用
    content = `请为模块「${row.moduleName}」的表单字段设计「字段分组」。

待分组的字段清单（columnName(中文注释:组件类型)）：
${fieldListText}

分组要求：依据字段业务语义分组，每组 3～8 个字段；组名用简短中文（4～10 字）；字段清单中每个字段必须且只能出现在一个分组中；零散难以归类的字段放入「其他信息」组。

输出硬性约束：只返回一个 JSON 数组，禁止 Markdown 代码块与任何解释文字；数组元素结构为 [{"name": "组名", "columns": ["columnName1", "columnName2"]}]；columns 中的值必须是字段清单里的 columnName。`
  }
  // 3. 注入模块字段清单（后端变量替换不识别 {{FIELD_LIST}}，由前端补全）
  dialogState.question = content.replace('{{FIELD_LIST}}', fieldListText)
  // 4. 自动将提问内容发送给 AI
  await startGeneration()
}

/** 构建注入提示词的字段清单文本 */
function buildFieldListText(fields) {
  if (!fields || fields.length === 0) {
    return '（无字段）'
  }
  return fields
    .map(f => {
      const comment = f.columnComment || f.columnName
      const type = f.componentType || 'input'
      return `${f.columnName}(${comment}:${type})`
    })
    .join('\n')
}

/** 从 SSE data 行提取文本片段（与 AiRecommendDialog 一致的解析逻辑） */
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

/** 宽容解析 AI 返回的 JSON 数组 */
function extractJsonArray(text) {
  if (!text) return null
  let t = text.trim()
  // 剥离可能的 markdown 代码块围栏
  const fence = t.match(/```(?:json)?\s*([\s\S]*?)```/)
  if (fence) t = fence[1].trim()
  const start = t.indexOf('[')
  const end = t.lastIndexOf(']')
  if (start < 0 || end <= start) return null
  try {
    const parsed = JSON.parse(t.substring(start, end + 1))
    return Array.isArray(parsed) ? parsed : null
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
  dialogState.groups = []
  dialogState.result = ''
  dialogState.taskId = 'field_group_' + props.moduleRow.moduleId + '_' + Date.now() + '_' + Math.random().toString(36).substring(2, 9)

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
    console.error('AI 分组流式请求失败:', err)
    dialogState.generating = false
    const failMsg = 'AI 请求失败: ' + (err.message || '未知错误') + (props.autoMode ? '' : '，可点击「继续执行」重试')
    if (props.autoMode) failAuto(failMsg)
    else dialogState.error = failMsg
  }
}

/** 生成结束：尝试解析 JSON 分组（自动模式解析成功后立即自动应用） */
function handleGenerationDone() {
  dialogState.generating = false
  const rawGroups = extractJsonArray(dialogState.result)
  if (!rawGroups || rawGroups.length === 0) {
    const msg = 'AI 返回内容无法解析为分组 JSON，可修改提问内容后重新生成'
    if (props.autoMode) failAuto(msg)
    else dialogState.error = msg
    dialogState.groups = []
    return
  }
  dialogState.groups = rawGroups
    .map(g => ({
      name: String(g && g.name != null ? g.name : '').trim(),
      columns: (g && Array.isArray(g.columns) ? g.columns : []).map(String).filter(Boolean)
    }))
    .filter(g => g.name && g.columns.length > 0)
  if (dialogState.groups.length === 0) {
    const msg = 'AI 分组结果为空，可修改提问内容后重新生成'
    if (props.autoMode) failAuto(msg)
    else dialogState.error = msg
    return
  }
  if (props.autoMode) {
    // 自动模式：AI 返回有效分组后立即自动应用
    applyGroups()
  }
}

/** 暂停生成：中止当前流式请求（保留已生成内容，仅人工模式） */
function pauseGeneration() {
  if (abortController) {
    abortController.abort()
    abortController = null
  }
  dialogState.generating = false
  dialogState.paused = true
  ElMessage.info('已暂停生成，可点击「继续执行」重新生成')
}

/** 自动模式：处理失败，短暂展示错误后自动关闭进入下一个模块 */
function failAuto(msg) {
  dialogState.error = msg
  clearTimeout(closeTimer)
  closeTimer = setTimeout(() => {
    emit('update:modelValue', false)
    settleModule({ success: false, msg })
  }, 900)
}

/** 自动模式：模块处理收尾，保证每个模块只触发一次 module-done */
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

/** 分组预览字段文本：columnName 转中文注释 */
function formatGroupFields(columns) {
  const fieldMap = {}
  ;(props.moduleRow?.fields || []).forEach(f => {
    fieldMap[f.columnName] = f.columnComment || f.columnName
  })
  const names = columns.slice(0, 4).map(c => fieldMap[c] || c)
  return names.join('、') + (columns.length > 4 ? ` 等 ${columns.length} 个` : '')
}

/** 应用分组：插入 remark 分组标题并重排字段（自动模式跳过确认并自动收尾） */
async function applyGroups() {
  if (!dialogState.groups || dialogState.groups.length === 0) return
  if (!props.autoMode) {
    try {
      await ElMessageBox.confirm(
        `确定为模块「${props.moduleRow.moduleName}」应用 ${dialogState.groups.length} 个字段分组？\n` +
          '系统将插入分组标题行并重排字段顺序（已有分组的模块会被拒绝）。',
        '应用字段分组',
        { type: 'info', confirmButtonText: '确定应用', cancelButtonText: '取消' }
      )
    } catch {
      return
    }
  }
  dialogState.applying = true
  try {
    const res = await request({
      url: '/sysintro/module/fieldGroup/save',
      method: 'post',
      data: {
        moduleId: props.moduleRow.moduleId,
        groups: dialogState.groups.map(g => ({ name: g.name, columns: g.columns }))
      }
    })
    if (res.code === 200) {
      ElMessage.success(`「${props.moduleRow.moduleName}」分组应用成功：${res.data?.groupCount || dialogState.groups.length} 个分组`)
      if (props.autoMode) {
        // 自动模式：短暂停留展示应用结果后自动关闭，进入下一个模块
        closeTimer = setTimeout(() => {
          emit('update:modelValue', false)
          settleModule({ success: true })
        }, 900)
      } else {
        emit('applied', res.data)
        emit('update:modelValue', false)
      }
    } else {
      const failMsg = res.msg || '应用分组失败'
      ElMessage.error(failMsg)
      if (props.autoMode) failAuto(failMsg)
      else dialogState.error = failMsg
    }
  } catch (error) {
    console.error('应用分组失败:', error)
    const failMsg = '应用分组失败: ' + (error.message || '未知错误')
    if (props.autoMode) failAuto(failMsg)
    else dialogState.error = failMsg
  } finally {
    dialogState.applying = false
  }
}

/** 关闭弹窗 */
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
  dialogState.groups = []
  dialogState.taskId = ''
  // 通知父级弹窗已关闭（人工模式用于清理行级分组中状态）
  emit('closed')
}
</script>

<style scoped lang="scss">
.group-preview {
  width: 100%;
  max-height: 200px;
  overflow-y: auto;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  padding: 8px 12px;
}

.group-line {
  display: flex;
  align-items: baseline;
  gap: 10px;
  padding: 4px 0;
  line-height: 1.6;

  & + .group-line {
    border-top: 1px dashed #ebeef5;
  }
}

.group-name {
  font-weight: 600;
  color: #303133;
  min-width: 90px;
}

.group-count {
  color: #1890ff;
  font-size: 12px;
  white-space: nowrap;
}

.group-fields {
  color: #909399;
  font-size: 12px;
}
</style>
