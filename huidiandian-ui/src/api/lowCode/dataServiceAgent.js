import request from '@/utils/request'
import { getToken } from '@/utils/auth'

const BASE_URL = '/lowcode/dataService/agent/sql'

/**
 * 提交数据服务 SQL CLI Agent 任务
 *
 * @param {Object} data { serviceCode, serviceId, pageId, prompt, selectedModelIds, appKey }
 */
export function submitDataServiceSqlAgent(data) {
  return request({
    url: `${BASE_URL}/submit`,
    method: 'post',
    data
  })
}

/**
 * 会话续轮：按 sessionId 继续修改 SQL
 *
 * @param {Object} data { sessionId, message }
 */
export function followupDataServiceSqlAgent(data) {
  return request({
    url: `${BASE_URL}/followup`,
    method: 'post',
    data
  })
}

export function getDataServiceSqlAgentStatus(taskId) {
  return request({
    url: `${BASE_URL}/${encodeURIComponent(taskId)}/status`,
    method: 'get'
  })
}

export function getDataServiceSqlAgentResult(taskId) {
  return request({
    url: `${BASE_URL}/${encodeURIComponent(taskId)}/result`,
    method: 'get'
  })
}

export function cancelDataServiceSqlAgent(taskId) {
  return request({
    url: `${BASE_URL}/${encodeURIComponent(taskId)}/cancel`,
    method: 'post'
  })
}

/**
 * 订阅数据服务 SQL Agent SSE 日志（fetch + ReadableStream）
 */
export async function subscribeDataServiceSqlAgentEvents(taskId, handlers = {}, signal) {
  const { onLog, onProgress, onDone, onError } = handlers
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
    if (!payload) return
    if (eventName === 'progress') {
      onProgress?.(payload)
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

  if (!finished) {
    onDone?.(null)
  }
}
