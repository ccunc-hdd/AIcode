import router from '../index'
import { runRootGuard } from './rootGuard'
import { runContextGuard } from './contextGuard'
import { runAuthGuard } from './authGuard'
import { runRouteGuard } from './routeGuard'
import { runDynamicPageGuard } from './dynamicPageGuard'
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

  router.afterEach(() => {
    NProgress.done()
  })
}
