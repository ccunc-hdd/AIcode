import usePermissionStore from '@/store/modules/permission'
import useAppStore from '@/store/modules/app'
import useUserStore from '@/store/modules/user'
import useSettingsStore from '@/store/modules/settings'
import { isRouteNotFound } from '@/utils/routeContext'
import router, { NotFoundRoute } from '../index'

import { getToken } from '@/utils/auth'
import { bumpRedirect, stripRdFromQuery } from './redirectCounter'

export async function runRouteGuard(to, from) {
  if (to.path.startsWith('/redirect/') || to.path === '/redirect') {
    return true
  }
  const permissionStore = usePermissionStore()
  const appStore = useAppStore()
  const userStore = useUserStore()

  const hasToken = !!getToken()
  const isPortal = appStore.terminal === 'portal'

  // 若无Token，且非 Portal 终端（非游客访问），则直接放行（由于已通过 authGuard，说明是白名单路径）
  if (!hasToken && !isPortal) {
    return true
  }

  // 1. 若已经成功拉取并渲染路由，且终端上下文未变、路径能命中，直接放行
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

  // 2. 核心补偿逻辑：处理 Matcher 更新滞后产生的 404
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
    const loginPath = appStore.appKey ? `/app/${appStore.appKey}/login` : '/login'
    return { path: loginPath, query: { redirect: to.fullPath }, replace: true }
  }
}
