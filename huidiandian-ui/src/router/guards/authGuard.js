import { getToken } from '@/utils/auth'
import { ElMessage } from 'element-plus'
import { isPathMatch } from '@/utils/validate'
import { parseAppKey, isLoginPagePath, getCleanRedirectTarget } from '@/utils/routeContext'
import { getLoginAppId, toBoundAppPath } from '@/utils/appSession'
import useSettingsStore from '@/store/modules/settings'
import useUserStore from '@/store/modules/user'

const WHITE_LIST = ['/login', '/register', '/register/**', '/lowCode/preview/viewer', '/system/library/preview', '/lowCode/file/preview/**', '/visualization/preview']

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
  const isLoginPage = isLoginPagePath(to.path)

  if (hasToken) {
    if (isLoginPage) {
      // 已登录状态下避免停留在登录页：根据当前应用推导跳转首页，避免死循环
      const targetAppKey = parseAppKey(to.path) || userStore.loginAppId
      let target = targetAppKey ? `/app/${targetAppKey}/index` : '/index'
      const cleanRedirect = getCleanRedirectTarget(to)
      if (cleanRedirect) {
        target = cleanRedirect
      }
      return { path: target, replace: true }
    }

    // 白名单/游客页面（如文件预览等）不受应用切换权限限制，直接放行
    if (isWhiteList(to.path) || isGuestAccess(to)) {
      return true
    }

    const boundAppId = getLoginAppId() || userStore.loginAppId
    const targetAppKey = parseAppKey(to.path)

    // 子应用账号访问未带前缀的主应用路径：补齐 /app/:appKey（与 contextGuard 一致），勿直接 404
    if (boundAppId && !targetAppKey) {
      return {
        path: toBoundAppPath(boundAppId, to.path),
        query: to.query,
        hash: to.hash,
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
      const cleanRedirect = getCleanRedirectTarget(to)
      return cleanRedirect ? `${loginPath}?redirect=${encodeURIComponent(cleanRedirect)}` : loginPath
    }

    if (to.meta && to.meta.title) {
      useSettingsStore().setTitle(to.meta.title)
    }
    return true
  }

  // 未登录的情况：如果当前就是登录页，直接放行，坚决不重定向到自身！
  if (isLoginPage) {
    // 若 URL 中的 redirect 存在多层嵌套叠加的脏数据，清洗 URL 参数
    if (to.query && to.query.redirect) {
      const cleanRedirect = getCleanRedirectTarget(to)
      if (cleanRedirect !== to.query.redirect) {
        return {
          path: to.path,
          query: cleanRedirect ? { ...to.query, redirect: cleanRedirect } : { ...to.query, redirect: undefined },
          hash: to.hash,
          replace: true
        }
      }
    }
    return true
  }

  // 未登录的情况，白名单或游客页面直接放行
  if (isWhiteList(to.path) || isGuestAccess(to)) return true

  // 未登录，跳往最近的登录页
  const appKey = parseAppKey(to.path)
  const loginPath = appKey ? `/app/${appKey}/login` : '/login'
  const cleanRedirect = getCleanRedirectTarget(to)
  return cleanRedirect ? `${loginPath}?redirect=${encodeURIComponent(cleanRedirect)}` : loginPath
}
