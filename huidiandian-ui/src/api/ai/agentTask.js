import request from '@/utils/request'
import { getToken } from '@/utils/auth'

/**
 * 提交 CLI Agent 任务（Claude Code 工作容器）
 * @param {Object} data { appKey, pageCode, vuePath, taskType }
 * @returns {Promise} AjaxResult，data.taskId
 */
export function submitAgentTask(data) {
  return request({
    url: '/ai/agentTask/submit',
    method: 'post',
    data
  })
}

/**
 * 查询任务状态（SSE 断开时兜底）
 * @param {string} taskId
 */
export function getAgentTaskStatus(taskId) {
  return request({
    url: `/ai/agentTask/status/${taskId}`,
    method: 'get'
  })
}

/**
 * 订阅任务实时日志（SSE，命名事件 log / done）
 * 使用 fetch + Bearer（EventSource 无法带 Authorization）
 *
 * @param {string} taskId
 * @param {Object} handlers
 * @param {function(string):void} handlers.onLog
 * @param {function(string):void} handlers.onDone  finalStatus: SUCCESS|FAILED|TIMEOUT...
 * @param {function(Error):void} [handlers.onError]
 * @param {AbortSignal} [signal]
 * @returns {Promise<void>}
 */
export async function subscribeAgentTaskLogs(taskId, handlers = {}, signal) {
  const { onLog, onDone, onError } = handlers
  const appId = sessionStorage.getItem('App-Id')

  let response
  try {
    response = await fetch(
      import.meta.env.VITE_APP_BASE_API + `/ai/agentTask/${encodeURIComponent(taskId)}/logs`,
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

  const dispatchEvent = (eventName, data) => {
    if (eventName === 'log') {
      onLog?.(data)
      return
    }
    if (eventName === 'done') {
      finished = true
      onDone?.(data)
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
