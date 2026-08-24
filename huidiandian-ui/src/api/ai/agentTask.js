import request from '@/utils/request'
import { getToken } from '@/utils/auth'

/** 后端 AgentTaskController 的根路径（context-path 为 /，故此处即完整前缀） */
const BASE_URL = '/api/agent/task'

/**
 * 提交 Agent 任务（首轮）
 *
 * @param {Object} data { appKey, pageId, pageCode, skillCode, componentCodes, prompt }
 * @returns {Promise} AjaxResult，data.taskId / data.sessionId
 */
export function submitAgentTask(data) {
  return request({
    url: `${BASE_URL}/submit`,
    method: 'post',
    data
  })
}

/**
 * 会话续轮追问（复用首轮 sessionId，后端以 --resume 继承上下文）
 *
 * @param {Object} data { sessionId, message }
 * @returns {Promise} AjaxResult，data.taskId
 */
export function followupAgentTask(data) {
  return request({
    url: `${BASE_URL}/followup`,
    method: 'post',
    data
  })
}

/**
 * 提交 ask_user 待答问题的答复
 *
 * @param {string} taskId
 * @param {Object} data { questionId, answer } answer 为字符串或字符串数组
 */
export function replyAgentQuestion(taskId, data) {
  return request({
    url: `${BASE_URL}/${encodeURIComponent(taskId)}/reply`,
    method: 'post',
    data
  })
}

/**
 * 查询任务状态（SSE 断开或刷新后兜底）
 *
 * @param {string} taskId
 * @returns {Promise} AjaxResult，data 为任务 Hash：status/sessionId/errorMessage 等
 */
export function getAgentTaskStatus(taskId) {
  return request({
    url: `${BASE_URL}/${encodeURIComponent(taskId)}/status`,
    method: 'get'
  })
}

/**
 * 请求取消任务（后端置取消标记并终止容器，收尾统一由生命周期完成）
 *
 * @param {string} taskId
 */
export function cancelAgentTask(taskId) {
  return request({
    url: `${BASE_URL}/${encodeURIComponent(taskId)}/cancel`,
    method: 'post'
  })
}

/**
 * 订阅任务事件流（SSE，命名事件 log / progress / question / heartbeat / done）
 *
 * 鉴权说明：项目走 JWT，后端只从 Authorization 请求头取令牌，原生 EventSource 无法自定义
 * 请求头，用查询参数携带令牌后端也不识别；因此这里用 fetch + ReadableStream 手工解析 SSE，
 * 与 request 封装一致地带上 Authorization 与 X-App-Id（axios 封装本身不支持流式响应）。
 * 断开订阅由调用方通过 AbortSignal 控制，避免连接泄漏。
 *
 * @param {string} taskId
 * @param {Object} handlers
 * @param {function(string):void} [handlers.onLog] 日志行（纯文本）
 * @param {function(Object):void} [handlers.onProgress] { currentStage, totalStage, stageName, progressPercent, detail }
 * @param {function(Object):void} [handlers.onQuestion] { questionId, question, type, options, timeoutSeconds }
 * @param {function(Object):void} [handlers.onQuestionCleared] { questionId }
 * @param {function(Object):void} [handlers.onHeartbeat] { timestamp }
 * @param {function(Object|null):void} [handlers.onDone] { status, errorMessage }；流结束但无 done 时回调 null
 * @param {function(Error):void} [handlers.onError]
 * @param {AbortSignal} [signal]
 * @returns {Promise<void>}
 */
export async function subscribeAgentTaskEvents(taskId, handlers = {}, signal) {
  const { onLog, onProgress, onQuestion, onQuestionCleared, onHeartbeat, onDone, onError } = handlers
  const appId = sessionStorage.getItem('App-Id')

  let response
  try {
    response = await fetch(
      import.meta.env.VITE_APP_BASE_API + `${BASE_URL}/${encodeURIComponent(taskId)}/logs`,
      {
        method: 'GET',
        headers: {
          Accept: 'text/event-stream',
          Authorization: 'Bearer ' + getToken(),
          'X-App-Id': appId || '_MAIN_'
        },
        signal
      }
    )
  } catch (err) {
    if (err.name === 'AbortError') throw err
    onError?.(err)
    throw err
  }

  if (!response.ok) {
    let msg = `HTTP ${response.status}`
    try {
      const json = await response.json()
      msg = json.msg || json.message || msg
    } catch (e) { /* ignore */ }
    const error = new Error(msg)
    onError?.(error)
    throw error
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''
  let finished = false

  const parseJson = (data) => {
    try {
      return JSON.parse(data)
    } catch (e) {
      return null
    }
  }

  const dispatchEvent = (eventName, data) => {
    if (eventName === 'log') {
      onLog?.(data)
      return
    }
    const payload = parseJson(data)
    if (!payload) {
      return
    }
    if (eventName === 'progress') {
      onProgress?.(payload)
    } else if (eventName === 'question') {
      onQuestion?.(payload)
    } else if (eventName === 'questionCleared') {
      onQuestionCleared?.(payload)
    } else if (eventName === 'heartbeat') {
      onHeartbeat?.(payload)
    } else if (eventName === 'done') {
      finished = true
      onDone?.(payload)
    }
  }

  try {
    while (true) {
      const { value, done } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      buffer = buffer.replace(/\r\n/g, '\n').replace(/\r/g, '\n')

      let sep
      while ((sep = buffer.indexOf('\n\n')) >= 0) {
        const rawEvent = buffer.slice(0, sep)
        buffer = buffer.slice(sep + 2)

        let eventName = 'message'
        const dataLines = []
        for (const line of rawEvent.split('\n')) {
          if (line.startsWith('event:')) {
            eventName = line.slice(6).trim()
          } else if (line.startsWith('data:')) {
            dataLines.push(line.slice(5).replace(/^ /, ''))
          }
        }
        if (!dataLines.length) continue
        dispatchEvent(eventName, dataLines.join('\n'))
      }
    }
  } catch (err) {
    if (err.name === 'AbortError') throw err
    onError?.(err)
    throw err
  } finally {
    try {
      reader.releaseLock()
    } catch (e) { /* ignore */ }
  }

  // 流正常结束但未收到 done：由调用方用 status 兜底
  if (!finished) {
    onDone?.(null)
  }
}
