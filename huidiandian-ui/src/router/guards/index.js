import router from '../index'
import { runRootGuard } from './rootGuard'
import { runContextGuard } from './contextGuard'
import { runAuthGuard } from './authGuard'
import { runRouteGuard } from './routeGuard'
import { runDynamicPageGuard } from './dynamicPageGuard'
import { clearRedirect, stripRdFromQuery } from './redirectCounter'
import { isRouteNotFound } from '@/utils/routeContext'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'

NProgress.configure({ showSpinner: false })

export function setupRouterGuards() {
  router.beforeEach(async (to, from, next) => {
    NProgress.start()
    try {
      const guards = [
        runRootGuard,
        runContextGuard,
        runAuthGuard,
        runRouteGuard,
        runDynamicPageGuard
      ]

      for (const guard of guards) {
        const result = await guard(to, from)
        if (result !== true) {
          return next(result)
        }
      }
      next()
    } catch (e) {
      console.error('[Router Guard] Unhandled error:', e)
      next() // Fallback to let the route proceed or break
    }
  })

  router.afterEach((to) => {
    NProgress.done()
    if (!isRouteNotFound(to)) {
      clearRedirect(to.path)
    }
    // 清理历史书签/刷新遗留 of URL 参数 ?_rd=N
    if (to.query._rd !== undefined) {
      router.replace({ path: to.path, query: stripRdFromQuery(to.query), hash: to.hash })
    }
    // 强制清除可能由 Dialog/Drawer 遗留的 body 溢出隐藏样式，解决路由跳转后滚动条消失的问题
    if (typeof document !== 'undefined' && document.body) {
      document.body.classList.remove('el-popup-parent--hidden')
      document.body.style.overflow = ''
      document.body.style.paddingRight = ''
    }
  })
}
