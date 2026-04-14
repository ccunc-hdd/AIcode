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

const whiteList = ['/login', '/register', '/lowCode/preview/viewer', '/system/library/preview']
const loadedPages = new Set()

const isRouteNotFound = (to) => {
  if (to.matched.length === 0) return true
  // 如果匹配到了最后配置的 404 catch-all 路由，也认为是没有找到真实路由
  if (to.matched.some(r => r.path === '/:pathMatch(.*)*' || r.name === '404')) return true
  return false
}

const isWhiteList = (path) => {
  // 匹配静态白名单
  if (whiteList.some(pattern => isPathMatch(pattern, path))) return true
  
  // 处理子应用路径：将 /app/:appKey/xxx 规范化为 /xxx 后再次检查白名单
  const appMatch = path.match(/^\/app\/[^/]+(\/.*)$/)
  if (appMatch) {
    const normalizedPath = appMatch[1]
    if (whiteList.some(pattern => isPathMatch(pattern, normalizedPath))) return true
  }
  
  return false
}

const isPortalPath = (path) => {
  return path === '/' || path === '/portal' || path.startsWith('/portal/') || path.match(/^\/app\/[^/]+\/portal(\/.*)?$/)
}

const isUserPath = (path) => {
  return path.startsWith('/user-mode') || path.match(/^\/app\/[^/]+\/user-mode(\/.*)?$/)
}

router.beforeEach((to, from, next) => {
  NProgress.start()

  // 0. 登录页纠偏：切换回主登录页时，强行清理上下文 appId，防止请求主登录接口时携带不必要的 X-App-Id
  if (to.path === '/login' && sessionStorage.getItem('App-Id')) {
    sessionStorage.removeItem('App-Id')
  }

  // 1. 提取子应用上下文 (针对 /app/:appKey/... 格式)
  const isAppUrl = to.path.startsWith('/app/')
  const userStore = useUserStore()

  if (isAppUrl) {
    const parts = to.path.split('/')
    if (parts.length >= 3) {
      const appKey = parts[2]
      
      // 身份校验补丁：如果用户身份已绑定至特定应用，但尝试访问其他应用路径，则强制纠偏回其所属应用
      if (userStore.loginAppId && appKey !== userStore.loginAppId && !isWhiteList(to.path) && !isPortalPath(to.path)) {
        if (!isWhiteList(from.path)) {
          ElMessage.warning('您当前处于应用模式，无权跨应用访问')
        }
        const remainingPath = parts.slice(3).join('/') || 'index'
        next({ path: `/app/${userStore.loginAppId}/${remainingPath}`, query: to.query, replace: true })
        return
      }

      if (appKey) {
        sessionStorage.setItem('App-Id', appKey)
      }
    }
  }

  const storageAppId = sessionStorage.getItem('App-Id')
  const lastCheckedAppId = sessionStorage.getItem('Last-Checked-App-Id')

  // 跨库权限安全补丁：一旦环境标识 (App-Id) 发生变化，立即清空角色信息，强制触发 getInfo() 加载新环境权限
  if ((storageAppId || '') !== (lastCheckedAppId || '')) {
    userStore.roles = []
    usePermissionStore().resetState()
    sessionStorage.setItem('Last-Checked-App-Id', storageAppId || '')
  }

  // 2. 释放逻辑：仅在明确“离开”子应用范围且不是在刷新时才清除
  if (storageAppId && !isAppUrl && !isWhiteList(to.path)) {
    const isFromSubApp = from.path.startsWith('/app/')
    // 显式逃离场景 1: 直接输入域名访问根路径 '/'
    const isRootEscape = to.path === '/'
    // 显式逃离场景 2: 从门户/404等非应用页面尝试进入后台仪表盘，视为切换回主后台
    const isTerminalSwitch = !isFromSubApp && (to.path === '/index' || to.path === '/')
    // 显式逃离场景 3: 手动从子应用页面修改地址栏去往主应用后台
    const isManualEscape = isFromSubApp && !to.path.startsWith('/app/')

    if ((isRootEscape || isTerminalSwitch || isManualEscape) && !isWhiteList(from.path)) {
      sessionStorage.removeItem('App-Id')
      // 关键：清除后必须重启导航，以触发上方的权限监控和后续的路由重新生成
      next({ ...to, replace: true })
      return
    }
  }

  // 3. 根路径分流：根据当前 terminalType 或 引导页设置分流，防止主页空白
  if (to.path === '/') {
    const permissionStore = usePermissionStore()
    const targetPath = permissionStore.terminalType === 'portal' ? '/portal' : '/index'
    next({ path: targetPath, replace: true })
    NProgress.done()
    return
  }

  // 4. 核心纠偏：如果在应用模式且路径不含前缀，自动补全前缀
  // 优先根据用户身份 (loginAppId) 进行强制纠偏，防止越权或路径混乱
  if (userStore.loginAppId && !isAppUrl && !isWhiteList(to.path) && !isPortalPath(to.path)) {
    if (!isWhiteList(from.path)) {
      ElMessage.warning('您当前处于应用模式，无权访问主后台')
    }
    next({ path: `/app/${userStore.loginAppId}${to.path}`, query: to.query, replace: true })
    return
  }
  
  const currentAppId = sessionStorage.getItem('App-Id')
  if (currentAppId && !isAppUrl && !isWhiteList(to.path)) {
    next({ path: `/app/${currentAppId}${to.path}`, query: to.query, replace: true })
    return
  }

  if (getToken()) {
    to.meta.title && useSettingsStore().setTitle(to.meta.title)
    if (to.path === '/login' || to.path.match(/^\/app\/[^/]+\/login$/)) {
      const storageAppId = sessionStorage.getItem('App-Id')
      let target = usePermissionStore().terminalType === 'portal' ? '/' : '/index'
      if (storageAppId) {
        target = `/app/${storageAppId}${target === '/' ? '' : target}`
      }
      next({ path: target })
      NProgress.done()
    } else if (isWhiteList(to.path)) {
      if (isRouteNotFound(to) && to.path.startsWith('/app/')) {
        const parts = to.path.split('/')
        if (parts.length >= 3 && parts[2]) {
          sessionStorage.setItem('App-Id', parts[2])
          const terminal = usePermissionStore().terminalType || 'portal'
          usePermissionStore().generateRoutes(terminal).then(() => {
            router.addRoute(NotFoundRoute)
            next({ ...to, replace: true })
          }).catch(() => {
            ElMessage.error('无法加载应用环境，已为您返回主后台')
            sessionStorage.removeItem('App-Id')
            next({ path: '/index', replace: true })
            NProgress.done()
          })
          return
        }
      }
      next()
    } else {
      const permissionStore = usePermissionStore()
      const isPortal = isPortalPath(to.path)

      // 终端切换检测
      if (permissionStore.terminalType === 'portal' && !isPortal) {
        // 核心纠偏：根据目标路径判别对应的终端
        let workType = localStorage.getItem('last-work-type') || 'admin'
        if (isPortalPath(to.path)) {
          workType = 'portal'
        } else if (to.path.startsWith('/user-mode')) {
          workType = 'user'
        } else if (to.path === '/index' || to.path.startsWith('/app/')) {
          workType = 'admin'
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
        useUserStore().getInfo().then(() => {
          useSettingsStore().getLayoutSettings();
          let targetTerminal = permissionStore.terminalType
          if (isPortalPath(to.path)) {
            targetTerminal = 'portal'
          } else if (isUserPath(to.path)) {
            targetTerminal = 'user'
          } else if (to.path.startsWith('/index') || to.path.startsWith('/app/')) {
            // 关键：对于后台路径，如果当前已选择 dev/admin 模式且不是 portal/user/user-mode，则尊重现有选择
            if (targetTerminal !== 'dev' && targetTerminal !== 'admin') {
               targetTerminal = 'admin'
            }
          }

          permissionStore.generateRoutes(targetTerminal).then(() => {
            router.addRoute(NotFoundRoute)
            next({ ...to, replace: true })
          }).catch(() => {
            // 首次加载路由失败处理
            if (to.path.startsWith('/app/')) {
              ElMessage.error('您没有权限访问该子应用，已为您返回主后台')
              sessionStorage.removeItem('App-Id')
              next({ path: '/index', replace: true })
              return
            }
            sessionStorage.removeItem('App-Id')
            next({ path: '/index', replace: true })
            NProgress.done()
          })
        }).catch(err => {
          // 增强：如果是在子应用环境下鉴权失败，尝试回退主后台而非直接登出
          const appId = sessionStorage.getItem('App-Id')
          if (appId) {
            sessionStorage.removeItem('App-Id')
            ElMessage.error('应用环境校验失败，已为您返回主后台')
            next({ path: '/index', replace: true })
          } else {
            useUserStore().logOut().then(() => {
              ElMessage.error(err)
              next({ path: '/' })
            })
          }
        })
      } else {
        // 刷新场景补丁
        const isAppPath = to.path.startsWith('/app/')
        if (isRouteNotFound(to) && (permissionStore.addRoutes.length === 0 || isAppPath)) {
          // 防止无限重定向补丁：如果当前已是通过纠偏重定向过来的，且依然找不到路由
          // 则不再继续重定向，直接放行去 404 页面
          if (to.query._rd && parseInt(to.query._rd) > 1) {
            next()
            return
          }

          let targetTerminal = permissionStore.terminalType || 'admin'
          if (isPortalPath(to.path)) {
            targetTerminal = 'portal'
          } else if (isUserPath(to.path)) {
            targetTerminal = 'user'
          } else if (to.path.startsWith('/index') || to.path.startsWith('/app/')) {
            if (targetTerminal !== 'dev' && targetTerminal !== 'admin') {
              targetTerminal = 'admin'
            }
          }

          permissionStore.generateRoutes(targetTerminal).then(() => {
            router.addRoute(NotFoundRoute)
            // 携带重定向深度标识，防止无限递归
            const rd = (parseInt(to.query._rd) || 0) + 1
            next({ ...to, query: { ...to.query, _rd: rd }, replace: true })
          }).catch(() => {
            // 子应用无权访问或其他生成路由失败时，回退到主后台，不直接登出
            if (to.path.startsWith('/app/')) {
              ElMessage.error('权限不足，无法进入该应用')
            }
            sessionStorage.removeItem('App-Id')
            next({ path: '/index', replace: true })
            NProgress.done()
          })
          return
        }

        // 动态低代码页面加载
        if (isRouteNotFound(to) && !loadedPages.has(to.path)) {
          let normalizedPath = to.path
          const appPrefixMatch = to.path.match(/^\/app\/[^/]+(\/.*)$/)
          if (appPrefixMatch) {
            normalizedPath = appPrefixMatch[1]
            const resolved = router.resolve(normalizedPath)
            if (resolved && resolved.matched.length > 0 && !resolved.matched.some(r => r.path === '/:pathMatch(.*)*' || r.name === '404')) {
              const repairKey = 'repair:' + to.path
              if (loadedPages.has(repairKey)) {
                 next()
                 return
              }
              loadedPages.add(repairKey)
              let targetTerminal = isPortalPath(to.path) ? 'portal' : (permissionStore.terminalType || 'admin')
              permissionStore.generateRoutes(targetTerminal).then(() => {
                router.addRoute(NotFoundRoute)
                next({ path: to.path, query: to.query, hash: to.hash, replace: true })
              })
              return
            }
          }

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
            .catch(() => next())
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
      if (usePermissionStore().addRoutes.length === 0) {
        usePermissionStore().generateRoutes('portal').then(() => {
          // 重新解析路径，检查是否已经匹配到有效的别名路由
          const resolved = router.resolve(to.path)
          const isMatched = resolved && resolved.matched.length > 0 && !resolved.matched.some(r => r.path === '/:pathMatch(.*)*' || r.name === '404')

          if (isMatched) {
            // 已匹配到有效的别名路由（内建页面），直接重定向
            next({ ...to, replace: true })
            return
          }

          // 如果依然未匹配，且属于动态低代码路径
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
        }).catch(() => next())
      } else {
        // 门户已初始化，处理单独访问的动态路由或切换子应用场景
        const isAppPath = to.path.startsWith('/app/')
        if (isRouteNotFound(to) && isAppPath) {
          usePermissionStore().generateRoutes('portal').then(() => {
            next({ ...to, replace: true })
          })
          return
        }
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
      // 兼容子应用登录页在未登录状态下的刷新场景：如果匹配不到路由但属于子应用路径，则尝试初始化路由环境
      if (isRouteNotFound(to) && to.path.startsWith('/app/')) {
        const parts = to.path.split('/')
        if (parts.length >= 3 && parts[2]) {
          sessionStorage.setItem('App-Id', parts[2])
          usePermissionStore().generateRoutes('portal').then(() => {
            router.addRoute(NotFoundRoute)
            next({ ...to, replace: true })
          })
          return
        }
      }
      next()
    } else {
      next(`/login?redirect=${to.fullPath}`)
      NProgress.done()
    }
  }
})

router.afterEach(() => {
  NProgress.done()
})
