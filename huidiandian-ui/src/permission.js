import router from './router'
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

const isWhiteList = (path) => {
  return whiteList.some(pattern => isPathMatch(pattern, path))
}

const isPortalPath = (path) => {
  return path === '/' || path === '/portal' || path.startsWith('/portal/')
}

router.beforeEach((to, from, next) => {
  NProgress.start()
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

      // 核心修复：当从门户模式跳转到后台工作端（或反之）时，必须重新生成对应的路由菜单
      if (permissionStore.terminalType === 'portal' && !isPortal) {
        const lastWorkType = localStorage.getItem('last-work-type') || 'admin'
        permissionStore.generateRoutes(lastWorkType).then(() => {
          next({ ...to, replace: true })
        })
        return
      }
      if (permissionStore.terminalType !== 'portal' && isPortal) {
        permissionStore.generateRoutes('portal').then(() => {
          next({ ...to, replace: true })
        })
        return
      }

      if (useUserStore().roles.length === 0) {
        // 判断当前用户是否已拉取完user_info信息
        useUserStore().getInfo().then(() => {
          // 根据目标路径判定要加载哪一个端的路由，防止登录后重定向到 user-mode 却加载了 admin 菜单
          let targetTerminal = permissionStore.terminalType
          if (to.path.startsWith('/portal')) {
            targetTerminal = 'portal'
          } else if (to.path.startsWith('/user-mode')) {
            targetTerminal = 'user'
          } else if (to.path.startsWith('/index')) {
            targetTerminal = 'admin'
          }
          
          usePermissionStore().generateRoutes(targetTerminal).then(accessRoutes => {
            // 根据roles权限生成可访问的路由表
            accessRoutes.forEach(route => {
              if (!isHttp(route.path)) {
                router.addRoute(route) // 动态添加可访问路由表
              }
            })
            next({ ...to, replace: true }) // hack方法 确保addRoutes已完成
          })
        }).catch(err => {
          useUserStore().logOut().then(() => {
            ElMessage.error(err)
            next({ path: '/' })
          })
        })
      } else {
        // 处理动态低代码页面加载
        if (to.matched.length === 0 && !loadedPages.has(to.path)) {
          // 增加判断：如果访问的是 /dynamic 开头但没有 /portal 前缀且当前是门户模式，自动补全前缀以保持在容器内
          if (to.path.startsWith('/dynamic/')) {
            next({ path: '/portal' + to.path, replace: true })
            return
          }

          request({ url: '/api/lowcode/page/registry', method: 'get', params: { route: to.path } })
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
                    router.addRoute({
                      path: pageInfo.route,
                      component: Layout,
                      children: [{ path: '', ...routeConfig }]
                    })
                  }
                  loadedPages.add(to.path)
                  next({ ...to, replace: true })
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
    // 自动纠正丢失的前缀 (针对匿名访问 /dynamic/xxx 的情况，强制转到门户)
    if (to.path.startsWith('/dynamic/')) {
      next({ path: '/portal' + to.path, replace: true })
      NProgress.done()
      return
    }

    if (isPortalPath(to.path)) {
      if (usePermissionStore().terminalType !== 'portal') {
        usePermissionStore().setTerminalType('portal')
      }
      // 门户路由还未加载过，动态加载一次，确保匿名用户能看到菜单
      if (usePermissionStore().addRoutes.length === 0) {
        usePermissionStore().generateRoutes('portal').then(accessRoutes => {
          accessRoutes.forEach(route => {
            if (!isHttp(route.path)) {
              router.addRoute(route)
            }
          })
          
          // 如果依然未匹配，且属于动态低代码路径
          if (to.matched.length === 0 && !loadedPages.has(to.path)) {
             // 自动纠正丢失的前缀 (针对匿名访问 /dynamic/xxx 的情况)
             if (to.path.startsWith('/dynamic/')) {
               next({ path: '/portal' + to.path, replace: true })
               return
             }
             request({ url: '/api/lowcode/page/registry', method: 'get', params: { route: to.path } })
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
                    next({ ...to, replace: true })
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
        if (to.matched.length === 0 && !loadedPages.has(to.path)) {
           if (to.path.startsWith('/dynamic/')) {
             next({ path: '/portal' + to.path, replace: true })
             return
           }
           request({ url: '/api/lowcode/page/registry', method: 'get', params: { route: to.path } })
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
                  next({ ...to, replace: true })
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
