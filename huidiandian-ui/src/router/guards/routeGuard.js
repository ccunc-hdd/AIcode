import usePermissionStore from '@/store/modules/permission'
import useAppStore from '@/store/modules/app'
import useUserStore from '@/store/modules/user'
import useSettingsStore from '@/store/modules/settings'
import { isRouteNotFound, isLoginPagePath, getCleanRedirectTarget } from '@/utils/routeContext'
import router, { NotFoundRoute } from '../index'

import { getToken, removeToken, removeRefreshToken } from '@/utils/auth'
import { bumpRedirect, stripRdFromQuery } from './redirectCounter'
import { isPathMatch } from '@/utils/validate'

const WHITE_LIST = ['/login', '/register', '/register/**', '/lowCode/preview/viewer', '/system/library/preview', '/lowCode/file/preview/**']

function isWhiteList(path) {
  if (WHITE_LIST.some(p => isPathMatch(p, path))) return true
  const match = path.match(/^\/app\/[^/]+(\/.*)$/)
  if (match) return WHITE_LIST.some(p => isPathMatch(p, match[1]))
  return false
}

export async function runRouteGuard(to, from) {
  if (to.path.startsWith('/redirect/') || to.path === '/redirect') {
    return true
  }
  const permissionStore = usePermissionStore()
  const appStore = useAppStore()
  const userStore = useUserStore()

  const hasToken = !!getToken()
  const isPortal = appStore.terminal === 'portal'
  const isLoginPage = isLoginPagePath(to.path)

  // 1. 若为登录页或白名单页面，无需在后台生成菜单及动态路由，直接放行
  if (isLoginPage || isWhiteList(to.path)) {
    return true
  }

  // 2. 若无Token，且非 Portal 终端（非游客访问），则直接放行（由于已通过 authGuard，说明是公开白名单页面）
  if (!hasToken && !isPortal) {
    return true
  }

  // 3. 若已经成功拉取并渲染路由，且终端上下文未变、路径能命中，直接放行
  // 终端切换（如 portal→admin）时不得跳过，否则侧栏仍是上一终端菜单（刷新才恢复）
  const currentTerminalId = `${appStore.terminal}@${appStore.appKey || 'main'}`
  if (
    permissionStore.isInitialized &&
    permissionStore.lastTerminalId === currentTerminalId &&
    !isRouteNotFound(to)
  ) {
    return true
  }
  if (permissionStore.isInitialized && permissionStore.lastTerminalId !== currentTerminalId) {
    permissionStore.resetState()
  }

  // 4. 核心补偿逻辑：处理 Matcher 更新滞后产生的 404
  if (isRouteNotFound(to)) {
    const resolved = router.resolve(to.fullPath)
    if (resolved.matched.length > 0 && !isRouteNotFound(resolved)) {
      bumpRedirect(to.path)
      return { path: to.path, query: stripRdFromQuery(to.query), hash: to.hash, replace: true }
    }

    // 若彻底找不到路由且终端上下文不匹配，则触发初始化/重置
    if (permissionStore.isInitialized && permissionStore.lastTerminalId !== currentTerminalId) {
      permissionStore.resetState()
    } else if (permissionStore.isInitialized) {
      // 已经隔离初始化过了，仍然找不着，那就是真的找不着（可能是低代码页面，交给 dynamicPageGuard）
      return true
    }
  }

  try {
    if (hasToken) {
      if (userStore.roles.length === 0) {
        await userStore.getInfo()
      }
      await useSettingsStore().getLayoutSettings()
    }

    await permissionStore.generateRoutes(appStore.terminal)
    router.addRoute(NotFoundRoute)

    // addRoute 后必须重新导航，否则当前 to 仍使用旧的 matched 记录，页面会空白
    const resolved = router.resolve(to.fullPath)
    if (resolved.matched.length > 0 && !isRouteNotFound(resolved)) {
      bumpRedirect(to.path)
      return { path: to.path, query: stripRdFromQuery(to.query), hash: to.hash, replace: true }
    }
    return true
  } catch (e) {
    console.error('[RouteGuard] generate routes fail:', e)
    // 捕获异常（如 Token 无效/过期），清理残留登录状态防止死循环重试
    removeToken()
    removeRefreshToken()
    userStore.token = ''
    userStore.roles = []
    userStore.loginAppId = ''

    if (isLoginPagePath(to.path)) {
      return true
    }

    const loginPath = appStore.appKey ? `/app/${appStore.appKey}/login` : '/login'
    const cleanRedirect = getCleanRedirectTarget(to)
    return {
      path: loginPath,
      query: cleanRedirect ? { redirect: cleanRedirect } : {},
      replace: true
    }
  }
}
