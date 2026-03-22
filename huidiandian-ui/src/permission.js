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

const whiteList = ['/login', '/register']
const loadedPages = new Set()

const isWhiteList = (path) => {
  return whiteList.some(pattern => isPathMatch(pattern, path))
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
      const isPortalPath = to.path.startsWith('/portal')

      // 核心修复：当从门户模式跳转到后台工作端（或反之）时，必须重新生成对应的路由菜单
      if (permissionStore.terminalType === 'portal' && !isPortalPath) {
        const lastWorkType = localStorage.getItem('last-work-type') || 'admin'
        permissionStore.generateRoutes(lastWorkType).then(() => {
          next({ ...to, replace: true })
        })
        return
      }
      if (permissionStore.terminalType !== 'portal' && isPortalPath) {
        permissionStore.generateRoutes('portal').then(() => {
          next({ ...to, replace: true })
        })
        return
      }

      if (useUserStore().roles.length === 0) {
        // 判断当前用户是否已拉取完user_info信息
        useUserStore().getInfo().then(() => {
          usePermissionStore().generateRoutes().then(accessRoutes => {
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
        // If route is missing, check if it's a dynamic remote module. Avoid double fetching if already attempted/loaded
        if (to.matched.length === 0 && !loadedPages.has(to.path)) {
          request({ url: '/api/lowcode/page/registry', method: 'get', params: { route: to.path } })
            .then(async res => {
              // res might be the code/msg wrapper or unwrapped object depending on request.js
              const pageInfo = res.data || res;
              if (pageInfo && pageInfo.remoteUrl) {
                try {
                  const RemoteComponent = await loadRemoteModule(pageInfo.remoteUrl, "remote_app", "./Page")
                  // markRaw prevents Vue from making the component object itself reactive,
                  // which eliminates the "Component was made reactive" warning.
                  const { markRaw } = await import('vue')
                  router.addRoute({
                    path: pageInfo.route,
                    component: Layout,
                    children: [{
                      path: '',
                      component: markRaw(RemoteComponent),
                      name: 'Dynamic_' + pageInfo.route.replace(/\//g, '_'),
                      meta: { title: '动态页面' }
                    }]
                  })
                  loadedPages.add(pageInfo.route)
                  next({ ...to, replace: true })
                } catch (e) {
                  console.error("Failed to load remote module", e)
                  next()
                }
              } else {
                next()
              }
            })
            .catch(() => {
              next()
            })
        } else {
          next()
        }
      }
    }
  } else {
    // 没有token
    const isPortalPath = to.path.startsWith('/portal');
    if (usePermissionStore().terminalType === 'portal' || isPortalPath) {
      if (isPortalPath && usePermissionStore().terminalType !== 'portal') {
        usePermissionStore().setTerminalType('portal');
      }
      if (usePermissionStore().routes.length === 0) {
        usePermissionStore().generateRoutes('portal').then(accessRoutes => {
          accessRoutes.forEach(route => {
            if (!isHttp(route.path)) {
              router.addRoute(route)
            }
          })
          next({ ...to, replace: true })
        }).catch(() => {
          if (isWhiteList(to.path)) {
            next()
          } else {
            next(`/login?redirect=${to.fullPath}`)
            NProgress.done()
          }
        })
      } else {
        next()
      }
    } else if (isWhiteList(to.path)) {
      // 在免登录白名单，直接进入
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
