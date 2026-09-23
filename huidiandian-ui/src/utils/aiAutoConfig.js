import { getToken } from '@/utils/auth'
import request from '@/utils/request'

/**
 * 拉取已替换占位符的提示词正文并流式调用 AI。
 * @param {string} promptId
 * @param {Record<string, string>} [extraParams] 如 moduleId
 * @param {string} [taskPrefix]
 * @returns {Promise<string>}
 */
export async function runAutoConfigPrompt(promptId, extraParams = {}, taskPrefix = 'ai_auto') {
  const promptRes = await request({
    url: '/ai/prompt/detail',
    method: 'get',
    params: { id: promptId, ...extraParams }
  })
  const promptContent = promptRes.content || ''
  if (!promptContent) {
    throw new Error('自动配置提示词为空，请确认已执行 SQL 种子并同步提示词')
  }
  const resultText = await streamAiChat(promptContent, taskPrefix)
  if (!resultText || !resultText.trim()) {
    throw new Error('AI 返回为空，请稍后重试')
  }
  return resultText
}

/**
 * 全自动两轮：先定主模块，再带 moduleId 补全关联配置。
 * 若已有 mainModelId 则只跑一轮。
 */
export async function runTwoPassAutoConfig({
  promptId,
  existingMainModelId,
  taskPrefix,
  resolveMainModelId,
  onProgress
}) {
  const preselected = existingMainModelId != null && existingMainModelId !== ''
    ? String(existingMainModelId)
    : ''

  if (preselected) {
    onProgress?.('正在根据主模块生成配置…')
    return {
      mainModelId: preselected,
      resultText: await runAutoConfigPrompt(promptId, { moduleId: preselected }, taskPrefix)
    }
  }

  onProgress?.('第 1 步：正在选择主模块…')
  const firstText = await runAutoConfigPrompt(promptId, {}, taskPrefix + '_p1')
  const mainModelId = resolveMainModelId(firstText)
  if (!mainModelId) {
    throw new Error('AI 未返回有效的主模块，请检查候选模块或先手动选择主模块后再试')
  }

  onProgress?.('第 2 步：正在补全关联配置…')
  const secondText = await runAutoConfigPrompt(promptId, { moduleId: mainModelId }, taskPrefix + '_p2')
  return { mainModelId, resultText: secondText, firstText }
}

/**
 * 从 AI 首轮文本解析主模块 ID（兼容多种字段名，并可用已知候选兜底匹配）。
 * @param {string} text
 * @param {Set<string>|string[]} knownModelIds
 * @returns {string}
 */
export function resolveMainModelIdFromAiText(text, knownModelIds) {
  const known = knownModelIds instanceof Set
    ? knownModelIds
    : new Set((knownModelIds || []).map(idKey).filter(Boolean))
  const parsed = extractJsonObject(text)
  const rawCandidates = [
    parsed?.mainModelId,
    parsed?.main_model_id,
    parsed?.moduleId,
    parsed?.module_id,
    parsed?.mainModel?.id,
    parsed?.main_model?.id,
    parsed?.modelId,
    parsed?.model_id
  ]
  for (const raw of rawCandidates) {
    const mid = idKey(raw).trim()
    if (mid && known.has(mid)) {
      return mid
    }
  }
  // 响应中直接出现的候选雪花 ID（AI 有时只写了 id 未包进标准字段）
  if (text && known.size) {
    for (const id of known) {
      if (id && id.length >= 15 && text.includes(id)) {
        return id
      }
    }
  }
  return ''
}

/**
 * 将 JSON 文本中 ≥15 位的裸整数改为字符串，避免雪花 ID 经 JSON.parse 丢失精度。
 */
export function quoteLargeJsonIntegers(jsonText) {
  if (!jsonText) {
    return jsonText
  }
  let out = ''
  let inString = false
  let escaped = false
  for (let i = 0; i < jsonText.length; i++) {
    const ch = jsonText[i]
    if (inString) {
      out += ch
      if (escaped) {
        escaped = false
      } else if (ch === '\\') {
        escaped = true
      } else if (ch === '"') {
        inString = false
      }
      continue
    }
    if (ch === '"') {
      inString = true
      out += ch
      continue
    }
    if ((ch === '-' || (ch >= '0' && ch <= '9')) && (i === 0 || /[:,\[{\s]/.test(jsonText[i - 1]))) {
      let j = i
      if (jsonText[j] === '-') {
        j++
      }
      const digitStart = j
      while (j < jsonText.length && jsonText[j] >= '0' && jsonText[j] <= '9') {
        j++
      }
      const digitCount = j - digitStart
      const next = jsonText[j]
      const isIntegerLiteral = digitCount > 0 && (next === undefined || /[,\]}\s]/.test(next))
      if (isIntegerLiteral && digitCount >= 15) {
        out += '"' + jsonText.slice(i, j) + '"'
        i = j - 1
        continue
      }
    }
    out += ch
  }
  return out
}

function tryParseJsonObject(text) {
  if (!text || !text.trim().startsWith('{')) {
    return null
  }
  try {
    return JSON.parse(quoteLargeJsonIntegers(text))
  } catch (e) {
    return null
  }
}

/** 从 AI 文本中提取 JSON 对象 */
export function extractJsonObject(raw) {
  if (!raw || typeof raw !== 'string') {
    return null
  }
  let text = raw.trim()
  if (text.startsWith('```')) {
    const firstNl = text.indexOf('\n')
    const lastFence = text.lastIndexOf('```')
    if (firstNl > 0 && lastFence > firstNl) {
      text = text.slice(firstNl + 1, lastFence).trim()
      if (text.startsWith('json')) {
        text = text.slice(4).trim()
      }
    }
  }
  const direct = tryParseJsonObject(text)
  if (direct) {
    return direct
  }
  const start = text.indexOf('{')
  if (start < 0) {
    return null
  }
  let depth = 0
  for (let i = start; i < text.length; i++) {
    const ch = text[i]
    if (ch === '{') depth++
    else if (ch === '}') {
      depth--
      if (depth === 0) {
        return tryParseJsonObject(text.slice(start, i + 1))
      }
    }
  }
  return null
}

export function idKey(v) {
  return v === undefined || v === null || v === '' ? '' : String(v)
}

export function normalizeAiIdList(list) {
  if (!Array.isArray(list)) {
    return []
  }
  return list.map(v => {
    if (v && typeof v === 'object') {
      return idKey(v.id ?? v.menuId ?? v.modelId)
    }
    return idKey(v)
  }).filter(Boolean)
}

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

/** 调用 /ai/chat/stream，返回完整文本 */
export async function streamAiChat(promptContent, taskPrefix = 'ai_auto') {
  const taskId = taskPrefix + '_' + Date.now() + '_' + Math.random().toString(36).slice(2, 8)
  const response = await fetch(`${import.meta.env.VITE_APP_BASE_API}/ai/chat/stream`, {
    method: 'POST',
    headers: {
      Authorization: 'Bearer ' + getToken(),
      'Content-Type': 'application/json',
      Accept: 'text/event-stream'
    },
    body: JSON.stringify({
      content: promptContent,
      taskId
    })
  })
  if (!response.ok) {
    throw new Error('AI 请求失败: HTTP ' + response.status)
  }
  const contentType = response.headers.get('content-type') || ''
  if (contentType.includes('application/json')) {
    const errJson = await response.json().catch(() => ({}))
    throw new Error(errJson.msg || 'AI 推荐执行失败')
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
        if (!line.startsWith('data:')) {
          continue
        }
        const content = line.slice(5)
        if (content === '[DONE]') {
          return fullText
        }
        if (content !== '') {
          const chunkText = extractStreamChunkText(content)
          if (chunkText) {
            fullText += chunkText
          }
        }
      }
      if (done) {
        break
      }
    }
  } finally {
    reader.releaseLock()
  }
  return fullText
}
