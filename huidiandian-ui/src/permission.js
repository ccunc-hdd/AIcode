import router, { NotFoundRoute } from './router'
import { ElMessage } from 'element-plus'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import { getToken } from '@/utils/auth'
import { isHttp, isPathMatch } from '@/utils/validate'
import { isRelogin } from '@/utils/request'
import useUserStore from '@/store/modules/user'
import useSettingsStore from '@/store/modules/settings'
import usePermissionStore from '@/store/modules/permission'
import { loadRemoteModule } from '@/utils/remoteLoader'
import request from '@/utils/request'
import Layout from '@/layout'

NProgress.configure({ showSpinner: false })

const whiteList = ['/login', '/register', '/lowCode/file/preview', '/system/library/preview']
const loadedPages = new Set()

const isRouteNotFound = (to) => {
  if (to.matched.length === 0) return true
  // 如果匹配到了最后配置的 404 catch-all 路由，也认为是没有找到真实路由
  if (to.matched.some(r => r.path === '/:pathMatch(.*)*' || r.name === '404')) return true
  return false
}

const isWhiteList = (path) => {
  // 匹配静态白名单，同时匹配子应用登录页（/app/xxx/login）
  if (whiteList.some(pattern => isPathMatch(pattern, path))) return true
  if (path.match(/^\/app\/[^/]+\/login$/)) return true
  return false
}

const isPortalPath = (path) => {
  return path === '/' || path === '/portal' || path.startsWith('/portal/')
}

router.beforeEach((to, from, next) => {
  NProgress.start()

  // 根路径分流：根据当前 terminalType 或 引导页设置分流，防止主页空白
  if (to.path === '/') {
    const permissionStore = usePermissionStore()
    if (permissionStore.terminalType === 'portal') {
      next({ path: '/portal', replace: true })
    } else {
      next({ path: '/index', replace: true })
    }
    NProgress.done()
    return
  }

  // 提取子应用上下文 (针对 /app/:appKey/... 格式)
  const isAppUrl = to.path.startsWith('/app/')
  if (isAppUrl) {
    const parts = to.path.split('/')
    if (parts.length >= 3) {
      const appKey = parts[2]
      if (appKey) {
        sessionStorage.setItem('App-Id', appKey)
      }
    }
  }

  const storageAppId = sessionStorage.getItem('App-Id')

  // 释放逻辑：先判断是否为"主动退出子应用"的行为，以避免误纠偏
  if (storageAppId && !isAppUrl && !isWhiteList(to.path)) {
    const isFromSubApp = from.path.startsWith('/app/')
    // 只要跳转来源不是子应用内部路径，即视为用户主动访问主应用地址（包括：直接输入 URL、刷新主应用页面、在主应用内跳转等）
    // 此时清除 App-Id，退出子应用上下文
    if (!isFromSubApp) {
      sessionStorage.removeItem('App-Id')
      next({ path: to.path, query: to.query, hash: to.hash, replace: true })
      return
    }
  }

  // 核心纠偏：如果在应用模式且路径不含前缀，自动补全前缀 (排除了白名单、门户)
  // 此时已经确认是从子应用内部发起的跳转（from是/app/前缀路径）
  if (storageAppId && !isAppUrl && !isWhiteList(to.path) && !isPortalPath(to.path)) {
    next({ path: `/app/${storageAppId}${to.path}`, query: to.query, replace: true })
    return
  }

  if (getToken()) {
    to.meta.title && useSettingsStore().setTitle(to.meta.title)
    /* has token*/
    if (to.path === '/login') {
      const target = usePermissionStore().terminalType === 'portal' ? '/' : '/index'
      next({ path: target })
      NProgress.done()
    } else if (isWhiteList(to.path)) {
      next()
    } else {
      const permissionStore = usePermissionStore()
      const isPortal = isPortalPath(to.path)

      if (permissionStore.terminalType === 'portal' && !isPortal) {
        // 核心纠偏：根据目标路径判别对应的终端，防止由于恢复 last-work-type 导致在访问管理端时加载了开发端菜单
        let workType = localStorage.getItem('last-work-type') || 'admin'
        if (to.path === '/index' || to.path.startsWith('/app/')) {
          workType = 'admin'
        } else if (to.path.startsWith('/user-mode')) {
          workType = 'user'
        }

        permissionStore.generateRoutes(workType).then(() => {
          permissionStore.setTerminalType(workType)
          next({ ...to, replace: true })
        })
        return
      }
      if (permissionStore.terminalType !== 'portal' && isPortal) {
        permissionStore.generateRoutes('portal').then(() => {
          permissionStore.setTerminalType('portal')
          next({ ...to, replace: true })
        })
        return
      }

      if (useUserStore().roles.length === 0) {
        // 判断当前用户是否已拉取完user_info信息
        useUserStore().getInfo().then(() => {
          // 加密加载布局设置 (读取 Redis 缓存)
          useSettingsStore().getLayoutSettings();

          // 根据目标路径判定要加载哪一个端的路由，防止登录后重定向到 user-mode 却加载了 admin 菜单
          let targetTerminal = permissionStore.terminalType
          if (to.path.startsWith('/portal')) {
            targetTerminal = 'portal'
          } else if (to.path.startsWith('/user-mode')) {
            targetTerminal = 'user'
          } else if (to.path.startsWith('/index') || to.path.startsWith('/app/')) {
            // /app/:appKey/... 属于子应用访问，应加载 admin 端路由
            targetTerminal = 'admin'
          }

          usePermissionStore().generateRoutes(targetTerminal).then(() => {
            // generateRoutes 内部已完成路由注册（含 alias 和 remover 追踪），此处无需重复 addRoute
            router.addRoute(NotFoundRoute) // 404 放在最后
            next({ ...to, replace: true }) // hack方法 确保addRoutes已完成且路由被重新 Match
          })
        }).catch(err => {
          useUserStore().logOut().then(() => {
            ElMessage.error(err)
            next({ path: '/' })
          })
        })
      } else {
        // ===== 关键修复：roles > 0 但动态路由尚未注册（页面刷新场景）=====
        // 当 addRoutes 为空时，说明动态路由还没有被注册（SPA 刷新后 Pinia 状态重置）。
        // 此时不能直接走低代码 registry 查询，而应先重新注册路由，再导航到目标页面。
        // 否则 /app/:appKey/system/user 等普通权限路由会因匹配不到路由
        // 而被误判为低代码动态页，registry 查不到后 next() 导致 404。
        if (isRouteNotFound(to) && permissionStore.addRoutes.length === 0) {
          let targetTerminal = permissionStore.terminalType || 'admin'
          if (to.path.startsWith('/portal')) {
            targetTerminal = 'portal'
          } else if (to.path.startsWith('/user-mode')) {
            targetTerminal = 'user'
          } else if (to.path.startsWith('/index') || to.path.startsWith('/app/')) {
            targetTerminal = 'admin'
          }
          permissionStore.generateRoutes(targetTerminal).then(() => {
            // generateRoutes 内部已完成路由注册（含 alias 和 remover 追踪），此处无需重复 addRoute
            router.addRoute(NotFoundRoute) // 404 放在最后
            next({ ...to, replace: true })
          })
          return
        }

        // 处理动态低代码页面加载
        // 仅在动态权限路由已注册（addRoutes.length > 0）但仍未匹配时，
        // 才认为是低代码动态页，走 registry 查询
        if (isRouteNotFound(to) && !loadedPages.has(to.path)) {
          // 1. 规范化路径：如果路径带有 /app/:appKey 前缀，提取真实功能路径
          let normalizedPath = to.path
          const appPrefixMatch = to.path.match(/^\/app\/[^/]+(\/.*)$/)
          if (appPrefixMatch) {
            normalizedPath = appPrefixMatch[1]

            // 2. 核心补丁：检查 normalizedPath 是否属于已有的常规路由
            // 如果解析到了真实匹配（非 404），说明别名匹配失效，需要同步上下文并重定向
            const resolved = router.resolve(normalizedPath)
            if (resolved && resolved.matched.length > 0 && !resolved.matched.some(r => r.path === '/:pathMatch(.*)*' || r.name === '404')) {
              // 防止无限循环：如果已经尝试过修复该路径但仍然走到这里，则不再重试
              const repairKey = 'repair:' + to.path
              if (loadedPages.has(repairKey)) {
                 next()
                 return
              }
              loadedPages.add(repairKey)

              let targetTerminal = permissionStore.terminalType || 'admin'
              permissionStore.generateRoutes(targetTerminal).then(() => {
                router.addRoute(NotFoundRoute) // 404 放在最后
                next({ path: to.path, query: to.query, hash: to.hash, replace: true })
              })
              return
            }
          }

          // 增加判断：如果访问的是 /dynamic 开头但没有 /portal 前缀且当前是门户模式，自动补全前缀以保持在容器内
          if (normalizedPath.startsWith('/dynamic/')) {
            next({ path: '/portal' + normalizedPath, replace: true })
            return
          }

          request({ url: '/api/lowcode/page/registry', method: 'get', params: { route: normalizedPath }, headers: { ignoreGlobalError: true } })
            .then(async res => {
              const pageInfo = res.data || res;
              if (pageInfo && pageInfo.remoteUrl) {
                try {
                  const RemoteComponent = await loadRemoteModule(pageInfo.remoteUrl, "remote_app", "./Page")
                  const { markRaw } = await import('vue')

                  const isPortalSubPath = normalizedPath.startsWith('/portal')
                  const routeConfig = {
                    path: isPortalSubPath ? normalizedPath.substring(8) : normalizedPath,
                    component: markRaw(RemoteComponent),
                    name: 'Dynamic_' + (pageInfo.route || normalizedPath).replace(/\//g, '_'),
                    meta: { title: '动态页面' }
                  }

                  if (isPortalSubPath) {
                    router.addRoute('PortalLayout', routeConfig)
                  } else {
                    router.addRoute({
                      path: pageInfo.route,
                      component: Layout,
                      children: [{ path: '', ...routeConfig }]
                    })
                  }
                  loadedPages.add(normalizedPath)
                  next({ path: to.path, query: to.query, hash: to.hash, replace: true })
                } catch (e) {
                  console.error("Failed to load remote module", e)
                  next()
                }
              } else {
                next()
              }
            })
            .catch(() => {
              // 找不到低代码路由，静默降级，让它最终真正走到 404
              next()
            })
        } else {
          next()
        }
      }
    }
  } else {
    // 没有token
    if (isPortalPath(to.path)) {
      if (usePermissionStore().terminalType !== 'portal') {
        usePermissionStore().setTerminalType('portal')
      }
      // 门户路由还未加载过，动态加载一次，确保匿名用户能看到菜单
      if (usePermissionStore().addRoutes.length === 0) {
        usePermissionStore().generateRoutes('portal').then(() => {
          // 如果依然未匹配，且属于动态低代码路径
          if (isRouteNotFound(to) && !loadedPages.has(to.path)) {
            // 自动纠正丢失的前缀 (针对匿名访问 /dynamic/xxx 的情况)
            if (to.path.startsWith('/dynamic/')) {
              next({ path: '/portal' + to.path, replace: true })
              return
            }
            request({ url: '/api/lowcode/page/registry', method: 'get', params: { route: to.path }, headers: { ignoreGlobalError: true } })
              .then(async res => {
                const pageInfo = res.data || res;
                if (pageInfo && pageInfo.remoteUrl) {
                  try {
                    const RemoteComponent = await loadRemoteModule(pageInfo.remoteUrl, "remote_app", "./Page")
                    const { markRaw } = await import('vue')

                    const isPortalSubPath = to.path.startsWith('/portal')
                    const routeConfig = {
                      path: isPortalSubPath ? to.path.substring(8) : to.path,
                      component: markRaw(RemoteComponent),
                      name: 'Dynamic_' + (pageInfo.route || to.path).replace(/\//g, '_'),
                      meta: { title: '动态页面' }
                    }
                    if (isPortalSubPath) {
                      router.addRoute('PortalLayout', routeConfig)
                    } else {
                      router.addRoute(routeConfig)
                    }
                    loadedPages.add(to.path)
                    next({ path: to.path, query: to.query, hash: to.hash, replace: true })
                  } catch (e) {
                    console.error("Failed to load remote portal module", e)
                    next()
                  }
                } else {
                  next()
                }
              })
              .catch(() => next())
          } else {
            next({ ...to, replace: true })
          }
        }).catch(() => {
          next()
        })
      } else {
        // 门户已初始化，处理单独访问的动态路由
        if (isRouteNotFound(to) && !loadedPages.has(to.path)) {
          if (to.path.startsWith('/dynamic/')) {
            next({ path: '/portal' + to.path, replace: true })
            return
          }
          request({ url: '/api/lowcode/page/registry', method: 'get', params: { route: to.path }, headers: { ignoreGlobalError: true } })
            .then(async res => {
              const pageInfo = res.data || res;
              if (pageInfo && pageInfo.remoteUrl) {
                try {
                  const RemoteComponent = await loadRemoteModule(pageInfo.remoteUrl, "remote_app", "./Page")
                  const { markRaw } = await import('vue')

                  const isPortalSubPath = to.path.startsWith('/portal')
                  const routeConfig = {
                    path: isPortalSubPath ? to.path.substring(8) : to.path,
                    component: markRaw(RemoteComponent),
                    name: 'Dynamic_' + (pageInfo.route || to.path).replace(/\//g, '_'),
                    meta: { title: '动态页面' }
                  }
                  if (isPortalSubPath) {
                    router.addRoute('PortalLayout', routeConfig)
                  } else {
                    router.addRoute(routeConfig)
                  }
                  loadedPages.add(to.path)
                  next({ path: to.path, query: to.query, hash: to.hash, replace: true })
                } catch (e) {
                  console.error("Failed to load remote portal module", e)
                  next()
                }
              } else {
                next()
              }
            })
            .catch(() => next())
        } else {
          next()
        }
      }
    } else if (isWhiteList(to.path)) {
      next()
    } else {
      next(`/login?redirect=${to.fullPath}`) // 否则全部重定向到登录页
      NProgress.done()
    }
  }
})

router.afterEach(() => {
  NProgress.done()
})
