import { getToken } from '@/utils/auth'
import { ElMessage } from 'element-plus'
import { isPathMatch } from '@/utils/validate'
import { parseAppKey } from '@/utils/routeContext'
import { getLoginAppId } from '@/utils/appSession'
import useSettingsStore from '@/store/modules/settings'
import useUserStore from '@/store/modules/user'

const WHITE_LIST = ['/login', '/register', '/register/**', '/lowCode/preview/viewer', '/system/library/preview', '/lowCode/file/preview/**']

function isWhiteList(path) {
  if (WHITE_LIST.some(p => isPathMatch(p, path))) return true
  const match = path.match(/^\/app\/[^/]+(\/.*)$/)
  if (match) return WHITE_LIST.some(p => isPathMatch(p, match[1]))
  return false
}

function isPortalPath(path) {
  return path === '/portal' || path.startsWith('/portal/') || path.match(/^\/app\/[^/]+\/portal(\/.*)?$/)
}

function isGuestAccess(to) {
  return isPortalPath(to.path) || !!(to.meta && to.meta.isGuest)
}

export async function runAuthGuard(to, from) {
  if (to.path.startsWith('/redirect/') || to.path === '/redirect') {
    return true
  }
  const hasToken = getToken()
  const userStore = useUserStore()
  const isLoginPage = to.path === '/login' || /^\/app\/[^/]+\/login$/.test(to.path)

  if (hasToken) {
    // 白名单/游客页面（如文件预览、登录页等）不受应用切换权限限制，直接放行
    if (isWhiteList(to.path) || isGuestAccess(to)) {
      return true
    }

    const boundAppId = getLoginAppId() || userStore.loginAppId
    const targetAppKey = parseAppKey(to.path)

    // 子应用账号误入主应用：直接跳转到错误提示页，避免触发大量 601 提示
    if (boundAppId && !targetAppKey) {
      return {
        name: '404',
        query: {
          reason: 'subAppAccessDenied',
          appKey: boundAppId,
          from: to.fullPath
        },
        replace: true
      }
    }

    if (boundAppId) {
      sessionStorage.setItem('App-Id', boundAppId)
    }

    if (userStore.roles.length === 0) {
      await userStore.getInfo()
    }

    const loginAppId = getLoginAppId() || userStore.loginAppId
    // 应用切换权限校验
    if (loginAppId && targetAppKey && targetAppKey !== loginAppId) {
      // 子应用登录的用户，不允许切换到其他子应用
      console.warn(`[AuthGuard] Sub-app user (${loginAppId}) attempted to access restricted app (${targetAppKey}). Forced logout.`)
      await userStore.logOut()
      ElMessage.error('当前会话无权访问该应用，请重新登录')
      const loginPath = `/app/${targetAppKey}/login`
      return `${loginPath}?redirect=${encodeURIComponent(to.fullPath)}`
    }

    if (isLoginPage) {
      // 已登录状态下避免卡在登录页：根据想要访问的路径推导应用，其次取默认绑定应用
      const currentAppKey = targetAppKey || userStore.loginAppId
      let target = '/index'
      if (currentAppKey) target = `/app/${currentAppKey}/index`
      return { path: target, replace: true }
    }
    if (to.meta && to.meta.title) {
      useSettingsStore().setTitle(to.meta.title)
    }
    return true
  }

  // 未登录的情况，白名单或游客页面直接放行
  if (isWhiteList(to.path) || isGuestAccess(to)) return true

  // 未登录，跳往最近的登录页
  const appKey = parseAppKey(to.path)
  const loginPath = appKey ? `/app/${appKey}/login` : '/login'
  return `${loginPath}?redirect=${encodeURIComponent(to.fullPath)}`
}
