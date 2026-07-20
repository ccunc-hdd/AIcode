import { ElMessage } from 'element-plus'

const tipState = new Map()

/** 在指定时间窗口内对同一 key 只展示一次提示，避免并发请求重复弹窗 */
export function showWarningOnce(key, message, intervalMs = 4000) {
  const now = Date.now()
  const last = tipState.get(key)
  if (last && now - last < intervalMs) {
    return false
  }
  tipState.set(key, now)
  ElMessage.warning(message)
  return true
}

export function notifySubAppRedirect(appKey) {
  showWarningOnce(
    'sub-app-bound-redirect',
    `您当前登录的是子应用「${appKey}」，已自动切回该应用`
  )
}
