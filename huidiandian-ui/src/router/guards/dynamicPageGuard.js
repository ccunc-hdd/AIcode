import request from '@/utils/request'
import { loadRemoteModule } from '@/utils/remoteLoader'
import { markRaw, h, defineComponent } from 'vue'
import router from '../index'
import { isRouteNotFound } from '@/utils/routeContext'
import useAppStore from '@/store/modules/app'
import Layout from '@/layout'
import MobileLayout from '@/layout/MobileLayout.vue'
import { isMobile } from '@/utils/device'
import { ElMessage } from 'element-plus'

const loadedDynamicPages = new Set()
const localPcPages = import.meta.glob('../../views/pc/dynamic/**/*.vue')
const localMobilePages = import.meta.glob('../../views/mobile/dynamic/**/*.vue')
const localPages = { ...localPcPages, ...localMobilePages }

export async function runDynamicPageGuard(to, from) {
  console.log('[DynamicPageGuard] ENTER runDynamicPageGuard with to.path:', to.path, 'isRouteNotFound:', isRouteNotFound(to))
  // 移动端设备访问电脑端动态页面，自动跳转到移动端页面
  if (isMobile()) {
    if (to.path.includes('/dynamic/') && !to.path.includes('/mobile/dynamic/')) {
      const targetPath = to.path.replace('/dynamic/', '/mobile/dynamic/')
      console.log('[DynamicPageGuard] Mobile redirecting to:', targetPath)
      return { path: targetPath, query: to.query, hash: to.hash, replace: true }
    }
  }

  // 固定页面无需校验动态注册，防止误触后端请求
  const purePath = to.path.replace(/^\/app\/[^/]+/, '') || '/'
  const STATIC_PATHS = ['/', '/index', '/login', '/register', '/portal', '/dev', '/user-mode']
  if (STATIC_PATHS.includes(purePath) || STATIC_PATHS.includes(to.path)) {
     console.log('[DynamicPageGuard] Early return because path is a static system path')
     return true
  }

  // 1. 先检查 huidiandian-ui\src\views\pc\dynamic 文件夹下是否有对应页面
  const match = to.path.match(/\/(mobile\/)?dynamic\/(.+)$/)
  let LocalComponent = null
  let pageTitle = '动态页面'
  const routeName = 'DynPage_' + to.path.replace(/\//g, '_')
  
  if (match) {
    const pageSubPath = match[2]
    const segments = pageSubPath.split('/')
    const lastSegment = segments[segments.length - 1]
    
    const localKeys = Object.keys(localPages)
    console.log('[DynamicPageGuard] Checking local file for path:', pageSubPath)
    const targetKey = localKeys.find(key => 
      key.endsWith('/' + pageSubPath + '.vue') || 
      key.endsWith('/' + lastSegment + '.vue')
    )
    console.log('[DynamicPageGuard] Local targetKey match result:', targetKey)
    
    if (targetKey) {
      if (loadedDynamicPages.has(to.path)) {
        console.log('[DynamicPageGuard] Local route is already registered and loaded. Render immediately.')
        return true
      }
      
      console.log('[DynamicPageGuard] Local component matched! Loading component:', targetKey)
      pageTitle = lastSegment
      try {
        const module = await localPages[targetKey]()
        LocalComponent = module.default || module
      } catch (err) {
        console.error('[DynamicPageGuard] Failed to load local component:', err)
      }
    }
  }

  const appStore = useAppStore()
  const LayoutComponent = appStore.isMobileDevice ? MobileLayout : Layout

  if (LocalComponent) {
    console.log('[DynamicPageGuard] Registering local route:', to.path, 'with name:', routeName)
    
    // 强制卸载已有的同路径路由，避免 Vue Router 优先匹配原有菜单路由导致本地文件无法渲染
    const resolved = router.resolve(to.path)
    if (resolved && resolved.name && resolved.name !== routeName && !isRouteNotFound(resolved)) {
      console.log('[DynamicPageGuard] Removing existing route to override:', resolved.name)
      router.removeRoute(resolved.name)
    }

    const ComponentToRegister = markRaw(defineComponent({
      name: routeName,
      render() {
        return h(LocalComponent)
      }
    }))

    router.addRoute({
      path: to.path,
      name: routeName,
      component: LayoutComponent,
      children: [{
        path: '',
        component: ComponentToRegister,
        meta: { title: pageTitle || '动态页面', noCache: false }
      }]
    })

    loadedDynamicPages.add(to.path)
    const rd = parseInt(to.query._rd || '0') + 1
    return { path: to.path, query: { ...to.query, _rd: rd }, hash: to.hash, replace: true }
  }

  // 2. 本地没有，且路由已经被找到（已经由其它菜单/静态路径匹配），放行
  if (!isRouteNotFound(to)) {
    console.log('[DynamicPageGuard] Local page not found, but route is already registered in router. Let it proceed.')
    return true
  }

  if (loadedDynamicPages.has(to.path) || router.hasRoute(routeName)) {
    console.log('[DynamicPageGuard] Early return because loadedDynamicPages or router.hasRoute is true')
    return true
  }

  // 剥离终端工作模式前缀（如 /dev, /user-mode, /portal），但保留子应用前缀和 /mobile 前缀
  // 这样才能匹配 index.vue 发布时生成的路径：/app/:appKey/dynamic/... 或 /app/:appKey/mobile/dynamic/...
  let requestRoute = to.path.replace(/\/$/, '')
  requestRoute = requestRoute.replace(/\/(dev|user-mode|portal)(\/|$)/, '$2')
  if (!requestRoute.startsWith('/')) requestRoute = '/' + requestRoute

  // 3. 本地没有，且是 404 路由，则去后台查询注册信息，并从 public/modules 动态加载
  try {
    console.log('[DynamicPageGuard] Falling back to remote database registry query for route:', requestRoute)
    const res = await request({
      url: '/api/lowcode/page/registry',
      method: 'get',
      params: { route: requestRoute, version: to.query._version },
      headers: { ignoreGlobalError: true }
    })

    const pageInfo = res.data || res
    // 如果也没有低代码注册页面，那就让它堂堂正正的404
    if (!pageInfo || !pageInfo.remoteUrl) {
      if (to.path.includes('/dynamic/')) {
        ElMessage.error('页面不存在')
      }
      return true
    }

    const RemoteComponent = await loadRemoteModule(pageInfo.remoteUrl, 'remote_app', './Page')

    // 使用包装组件（Wrapper Component）动态声明名字，使其与路由的 name (routeName) 完全一致，
    // 这样能完美解决 Webpack/Vite 编译 SFC 后 options.name 或 __vccOpts 造成的缓存不一致问题
    const ComponentToRegister = markRaw(defineComponent({
      name: routeName,
      render() {
        return h(RemoteComponent)
      }
    }))

    router.addRoute({
      path: to.path,
      name: routeName,
      component: LayoutComponent,
      children: [{
        path: '',
        component: ComponentToRegister,
        meta: { title: pageInfo.title || '动态页面', noCache: false }
      }]
    })

    loadedDynamicPages.add(to.path)
    
    const rd = parseInt(to.query._rd || '0') + 1
    return { path: to.path, query: { ...to.query, _rd: rd }, hash: to.hash, replace: true }
  } catch (e) {
    // 报错异常情况也统统给放走去404提示
    if (to.path.includes('/dynamic/')) {
      ElMessage.error('页面加载失败，请检查编译状态')
    }
    return true
  }
}
