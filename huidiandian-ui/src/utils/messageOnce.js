import { ElMessage, ElMessageBox } from 'element-plus'
import { getLoginAppId } from '@/utils/appSession'
import useUserStore from '@/store/modules/user'

const tipState = new Map()

/** 与后端 AppMessageConstants 对齐：子应用会话误入主应用/跨应用 */
const APP_ACCESS_DENIED_MSGS = new Set([
  '您无权访问当前应用',
  '您无权访问此应用'
])

let isAppAccessDeniedShowing = false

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

export function isAppAccessDeniedMessage(message) {
  return APP_ACCESS_DENIED_MSGS.has(message)
}

/**
 * 子应用账号无权访问主应用时，提供「去登录 / 返回子应用」操作，避免仅 toast 卡住。
 * @returns {boolean} 是否已接管该提示（调用方勿再弹普通 warning）
 */
export function showAppAccessDeniedDialog(message) {
  if (!isAppAccessDeniedMessage(message)) {
    return false
  }
  if (isAppAccessDeniedShowing) {
    return true
  }
  isAppAccessDeniedShowing = true

  const userStore = useUserStore()
  const appKey = getLoginAppId() || userStore.loginAppId || ''
  const options = {
    confirmButtonText: '去登录',
    cancelButtonText: appKey ? '返回子应用' : '取消',
    type: 'warning',
    distinguishCancelAndClose: true,
    closeOnClickModal: false,
    closeOnPressEscape: false
  }

  ElMessageBox.confirm(message || '您无权访问当前应用', '系统提示', options)
    .then(() => {
      userStore.logOut().then(() => {
        location.href = '/login'
      })
    })
    .catch((action) => {
      if (action === 'cancel' && appKey) {
        location.href = `/app/${appKey}/index`
      }
    })
    .finally(() => {
      isAppAccessDeniedShowing = false
    })

  return true
}

export function notifySubAppRedirect(appKey) {
  showWarningOnce(
    'sub-app-bound-redirect',
    `您当前登录的是子应用「${appKey}」，已自动切回该应用`
  )
}
