import request from '@/utils/request'
import { loadRemoteModule } from '@/utils/remoteLoader'
import { markRaw } from 'vue'
import router from '../index'
import { isRouteNotFound } from '@/utils/routeContext'
import useAppStore from '@/store/modules/app'
import Layout from '@/layout'
import MobileLayout from '@/layout/MobileLayout.vue'

const loadedDynamicPages = new Set()

export async function runDynamicPageGuard(to, from) {
  if (!isRouteNotFound(to)) return true
  
  // 固定页面无需校验动态注册，防止误触后端请求
  const purePath = to.path.replace(/^\/app\/[^/]+/, '') || '/'
  const STATIC_PATHS = ['/', '/index', '/login', '/register', '/portal', '/dev', '/user-mode']
  if (STATIC_PATHS.includes(purePath) || STATIC_PATHS.includes(to.path)) {
     return true
  }

  // 剥离终端工作模式前缀（如 /dev, /user-mode, /portal），但保留子应用前缀和 /mobile 前缀
  // 这样才能匹配 index.vue 发布时生成的路径：/app/:appKey/dynamic/... 或 /app/:appKey/mobile/dynamic/...
  let requestRoute = to.path.replace(/\/$/, '')
  requestRoute = requestRoute.replace(/\/(dev|user-mode|portal)(\/|$)/, '$2')
  if (!requestRoute.startsWith('/')) requestRoute = '/' + requestRoute

  const routeName = 'DynPage_' + to.path.replace(/\//g, '_')
  if (loadedDynamicPages.has(to.path) || router.hasRoute(routeName)) return true

  try {
    const res = await request({
      url: '/api/lowcode/page/registry',
      method: 'get',
      params: { route: requestRoute },
      headers: { ignoreGlobalError: true }
    })

    const pageInfo = res.data || res
    // 如果也没有低代码注册页面，那就让它堂堂正正的404
    if (!pageInfo || !pageInfo.remoteUrl) {
      return true
    }

    const RemoteComponent = await loadRemoteModule(pageInfo.remoteUrl, 'remote_app', './Page')
    const appStore = useAppStore()
    
    // 摒弃路径的 Hack，直接依托设备类型进行挂载层切换
    const LayoutComponent = appStore.isMobileDevice ? MobileLayout : Layout

    router.addRoute({
      path: to.path,
      name: routeName,
      component: LayoutComponent,
      children: [{
        path: '',
        component: markRaw(RemoteComponent),
        meta: { title: pageInfo.title || '动态页面', noCache: false }
      }]
    })

    loadedDynamicPages.add(to.path)
    
    const rd = parseInt(to.query._rd || '0') + 1
    return { path: to.path, query: { ...to.query, _rd: rd }, hash: to.hash, replace: true }
  } catch (e) {
    // 报错异常情况也统统给放走去404提示
    return true
  }
}
