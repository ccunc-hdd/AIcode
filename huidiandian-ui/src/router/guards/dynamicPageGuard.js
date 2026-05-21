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

export async function runDynamicPageGuard(to, from) {
  // 移动端设备访问电脑端动态页面，自动跳转到移动端页面
  if (isMobile()) {
    if (to.path.includes('/dynamic/') && !to.path.includes('/mobile/dynamic/')) {
      const targetPath = to.path.replace('/dynamic/', '/mobile/dynamic/')
      return { path: targetPath, query: to.query, hash: to.hash, replace: true }
    }
  }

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
    const appStore = useAppStore()
    
    // 摒弃路径的 Hack，直接依托设备类型进行挂载层切换
    const LayoutComponent = appStore.isMobileDevice ? MobileLayout : Layout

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
