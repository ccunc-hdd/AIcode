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
import { isMobile } from '@/utils/device'

NProgress.configure({ showSpinner: false })

const whiteList = ['/login', '/register', '/lowCode/preview/viewer', '/system/library/preview', '/lowCode/file/preview/**']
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
  const isLoginPage = to.path === '/login' || to.path.match(/^\/app\/[^/]+\/login$/)
  if (isLoginPage) {
    const appMatch = to.path.match(/^\/app\/([^/]+)/)
    if (appMatch) {
      sessionStorage.setItem('App-Id', appMatch[1])
    } else if (to.path === '/login') {
      sessionStorage.removeItem('App-Id')
    }
  }

  // 1.0 移动端动态路径分流 (针对低代码动态页面)
  if (isMobile() && to.path.includes('/dynamic/') && !to.path.includes('/mobile/dynamic/')) {
    const mobilePath = to.path.replace('/dynamic/', '/mobile/dynamic/')
    next({ path: mobilePath, query: to.query, hash: to.hash, replace: true })
    return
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
        ElMessage.warning('您当前处于应用模式，无权跨应用访问')
        userStore.logOut().then(() => {
          next({ path: `/app/${appKey}/login`, replace: true })
        })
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
  // 补丁：对 /index 等特定跳转进行静默修复，优先于登出逻辑
  const currentAppId = sessionStorage.getItem('App-Id')
  if (currentAppId && !isAppUrl && !isWhiteList(to.path) && !isPortalPath(to.path)) {
    // 如果是子应用受限用户，且尝试访问没有前缀的后台路径（如登录后的 /index）
    // 此时不应直接报错登出，而是尝试补全前缀后再由路由守卫进一步校验角色权限
    const fixedPath = `/app/${currentAppId}${to.path}`
    next({ path: fixedPath, query: to.query, replace: true })
    return
  }

  // 身份校验强制拦截：如果用户身份已绑定且尝试彻底脱离应用范围（且上方修复未生效），则强制登出
  if (userStore.loginAppId && !isAppUrl && !isWhiteList(to.path) && !isPortalPath(to.path)) {
    ElMessage.warning('您当前处于应用模式，无权访问主后台')
    // 关键修正：对于尝试访问主后台路径的行为，统一重定向回主登录页，不再强行推往子应用登录页
    userStore.logOut().then(() => {
      next(`/login?redirect=${to.fullPath}`)
    })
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
            next({ path: to.path, query: to.query, hash: to.hash, replace: true })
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

        // 关键补丁：generateRoutes 依赖 App-Id 生成子应用别名，先从路径恢复
        if (!sessionStorage.getItem('App-Id') && to.path.startsWith('/app/')) {
          const appKey = to.path.split('/')[2]
          if (appKey) sessionStorage.setItem('App-Id', appKey)
        }

        permissionStore.generateRoutes(workType).then(() => {
          permissionStore.setTerminalType(workType)
          next({ path: to.path, query: to.query, hash: to.hash, replace: true })
        }).catch(() => {
          if (to.path.startsWith('/app/')) {
            const appKey = to.path.split('/')[2]
            permissionStore.generateRoutes('portal').then(() => {
              permissionStore.setTerminalType('portal')
              next({ path: `/app/${appKey}/portal`, replace: true })
            }).catch(() => next())
            return
          }
          next()
        })
        return
      }
      
      if (permissionStore.terminalType !== 'portal' && isPortal) {
        permissionStore.generateRoutes('portal').then(() => {
          permissionStore.setTerminalType('portal')
          next({ path: to.path, query: to.query, hash: to.hash, replace: true })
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

          // 关键补丁：generateRoutes 依赖 sessionStorage['App-Id'] 来生成子应用别名路由
          // 若 App-Id 在中间环节被清除，则 /app/${appKey}/... 的别名不会被添加，导致路由 404
          // 这里从目标路径重新恢复，确保生成的路由包含正确的子应用前缀别名
          if (!sessionStorage.getItem('App-Id') && to.path.startsWith('/app/')) {
            const appKey = to.path.split('/')[2]
            if (appKey) sessionStorage.setItem('App-Id', appKey)
          }

          permissionStore.generateRoutes(targetTerminal).then(() => {
            router.addRoute(NotFoundRoute)
            next({ path: to.path, query: to.query, hash: to.hash, replace: true })
          }).catch(() => {
            // generateRoutes 失败：如果是子应用路径，尝试用 portal 模式重新生成，而不是跳到主应用
            if (to.path.startsWith('/app/')) {
              const appKey = to.path.split('/')[2]
              permissionStore.generateRoutes('portal').then(() => {
                router.addRoute(NotFoundRoute)
                next({ path: `/app/${appKey}/portal`, replace: true })
              }).catch(() => {
                ElMessage.error('无法加载应用环境')
                sessionStorage.removeItem('App-Id')
                next({ path: `/app/${appKey}/login`, replace: true })
                NProgress.done()
              })
              return
            }
            sessionStorage.removeItem('App-Id')
            next({ path: '/index', replace: true })
            NProgress.done()
          })
        }).catch(err => {
          // getInfo 失败：子应用环境下跳子应用登录页，主应用环境下登出并跳 '/' 
          const appId = sessionStorage.getItem('App-Id') || (to.path.match(/^\/app\/([^/]+)/) || [])[1]
          if (appId) {
            sessionStorage.removeItem('App-Id')
            ElMessage.error('应用环境校验失败，请重新登录')
            next({ path: `/app/${appId}/login`, replace: true })
          } else {
            useUserStore().logOut().then(() => {
              ElMessage.error(err)
              next({ path: '/' })
            })
          }
        })
      } else {
        // 刷新场景补丁：对于常规后台页面，如果找不到路由则尝试从后端重新加载菜单
        // 注意：排除 /dynamic/ 路径，防止其干扰低代码页面的独立加载流程
        const isAppPath = to.path.startsWith('/app/')
        const isDynamicPath = to.path.includes('/dynamic/')
        if (isRouteNotFound(to) && !isDynamicPath && (permissionStore.addRoutes.length === 0 || isAppPath)) {
          // 防止无限重定向补丁
          if (to.query._rd && parseInt(to.query._rd) > 1) {
            console.error("[Router] Max redirection reached for:", to.path)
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

          // 关键补丁：generateRoutes 依赖 App-Id 生成子应用别名，先从路径恢复
          if (!sessionStorage.getItem('App-Id') && to.path.startsWith('/app/')) {
            const appKey = to.path.split('/')[2]
            if (appKey) sessionStorage.setItem('App-Id', appKey)
          }

          permissionStore.generateRoutes(targetTerminal).then(() => {
            router.addRoute(NotFoundRoute)
            // 携带重定向深度标识，防止无限递归
            const rd = (parseInt(to.query._rd) || 0) + 1
            next({ path: to.path, query: { ...to.query, _rd: rd }, hash: to.hash, replace: true })
          }).catch(() => {
            // 子应用路径生成路由失败：尝试 portal 模式，不跳主应用
            if (to.path.startsWith('/app/')) {
              const appKey = to.path.split('/')[2]
              permissionStore.generateRoutes('portal').then(() => {
                router.addRoute(NotFoundRoute)
                next({ path: `/app/${appKey}/portal`, replace: true })
              }).catch(() => {
                ElMessage.error('权限不足，无法进入该应用')
                sessionStorage.removeItem('App-Id')
                next({ path: `/app/${appKey}/login`, replace: true })
                NProgress.done()
              })
              return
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

          // 核心修复：根据用户反馈，子应用数据库存储的 route_path 包含完整应用前缀
          // 故查询时优先使用 to.path (带 /app/appId)，而非剥除前缀后的 normalizedPath
          const searchRoute = (to.path.startsWith('/app/') || normalizedPath.startsWith('/portal')) ? to.path : normalizedPath
          
          request({ url: '/api/lowcode/page/registry', method: 'get', params: { route: searchRoute }, headers: { ignoreGlobalError: true } })
            .then(async res => {
              const pageInfo = res.data || res;
              if (pageInfo && pageInfo.remoteUrl) {
                try {
                  const RemoteComponent = await loadRemoteModule(pageInfo.remoteUrl, "remote_app", "./Page")
                  const { markRaw } = await import('vue')
                  const appId = sessionStorage.getItem('App-Id')
                  const isPortalSubPath = normalizedPath.startsWith('/portal')
                  
                  const regPath = normalizedPath
                  const appPath = appId ? `/app/${appId}${normalizedPath}` : null

                  const routeConfig = {
                    path: isPortalSubPath ? regPath.substring(normalizedPath.indexOf('/', 1) + 1) : '',
                    component: markRaw(RemoteComponent),
                    name: 'Dyn_' + Math.random().toString(36).substring(2, 8),
                    meta: { title: '动态页面' }
                  }

                  const registerAction = (path, nameSuffix) => {
                    router.addRoute({
                      path: path,
                      name: routeConfig.name + nameSuffix,
                      component: isMobile() ? () => import('@/layout/MobileLayout.vue') : Layout,
                      children: [routeConfig]
                    })
                  }

                  if (isPortalSubPath) {
                    router.addRoute('PortalLayout', routeConfig)
                    if (appPath) {
                       router.addRoute('PortalLayout', { ...routeConfig, path: appPath.substring(appPath.indexOf('/portal/') + 8), name: routeConfig.name + '_app' })
                    }
                  } else {
                    registerAction(regPath, '_reg')
                    if (appPath) registerAction(appPath, '_app')
                    
                    if (isMobile() && normalizedPath.includes('/mobile/dynamic/') && !pageInfo.route?.includes('/mobile/')) {
                      const originalPath = normalizedPath.replace('/mobile/dynamic/', '/dynamic/')
                      registerAction(originalPath, '_orig')
                    }
                  }
                  loadedPages.add(normalizedPath)
                  console.error("[DynamicPage] Route registered, re-routing to:", to.path);
                  next({ path: to.path, query: to.query, hash: to.hash, replace: true })
                } catch (e) {
                  console.error("[DynamicPage] Failed to load remote module:", e)
                  next()
                }
              } else {
                console.error("[DynamicPage] Registry found but no remoteUrl provided");
                next()
              }
            })
            .catch((err) => {
              console.error("[DynamicPage] Registry request failed:", err);
              next();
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
      if (usePermissionStore().addRoutes.length === 0) {
        usePermissionStore().generateRoutes('portal').then(() => {
          // 重新解析路径，检查是否已经匹配到有效的别名路由
          const resolved = router.resolve(to.path)
          const isMatched = resolved && resolved.matched.length > 0 && !resolved.matched.some(r => r.path === '/:pathMatch(.*)*' || r.name === '404')

          if (isMatched) {
            // 已匹配到有效的别名路由（内建页面），直接重定向
            next({ path: to.path, query: to.query, hash: to.hash, replace: true })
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
                    const appId = sessionStorage.getItem('App-Id')
                    const isPortalSubPath = to.path.startsWith('/portal')
                    
                    const actualPath = to.path
                    const aliases = []
                    if (appId) aliases.push(`/app/${appId}${to.path}`)
                    if (isMobile() && to.path.includes('/mobile/dynamic/')) {
                      const original = to.path.replace('/mobile/dynamic/', '/dynamic/')
                      aliases.push(original)
                      if (appId) aliases.push(`/app/${appId}${original}`)
                    }

                    const routeConfig = {
                      path: isPortalSubPath ? actualPath.substring(to.path.indexOf('/', 1) + 1) : actualPath,
                      component: markRaw(RemoteComponent),
                      name: 'Dynamic_' + (pageInfo.route || to.path).replace(/\//g, '_'),
                      meta: { title: '动态页面' },
                      alias: aliases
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
            next({ path: to.path, query: to.query, hash: to.hash, replace: true })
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
                    const appId = sessionStorage.getItem('App-Id')
                    const isPortalSubPath = to.path.startsWith('/portal')
                    
                    const actualPath = to.path
                    const aliases = []
                    if (appId) aliases.push(`/app/${appId}${to.path}`)
                    if (isMobile() && to.path.includes('/mobile/dynamic/')) {
                      const original = to.path.replace('/mobile/dynamic/', '/dynamic/')
                      aliases.push(original)
                      if (appId) aliases.push(`/app/${appId}${original}`)
                    }

                    const routeConfig = {
                      path: isPortalSubPath ? actualPath.substring(to.path.indexOf('/', 1) + 1) : actualPath,
                      component: markRaw(RemoteComponent),
                      name: 'Dynamic_' + (pageInfo.route || to.path).replace(/\//g, '_'),
                      meta: { title: '动态页面' },
                      alias: aliases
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
            next({ path: to.path, query: to.query, hash: to.hash, replace: true })
          })
          return
        }
      }
      next()
    } else {
      const appMatch = to.path.match(/^\/app\/([^/]+)/)
      const loginPath = appMatch ? `/app/${appMatch[1]}/login` : '/login'
      next(`${loginPath}?redirect=${to.fullPath}`)
      NProgress.done()
    }
  }
})

router.afterEach(() => {
  NProgress.done()
})
