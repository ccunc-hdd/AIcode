import request from '@/utils/request'
import { loadRemoteModule } from '@/utils/remoteLoader'
import { markRaw, h, defineComponent } from 'vue'
import router from '../index'
import { isRouteNotFound, parseRouteContext } from '@/utils/routeContext'
import useAppStore from '@/store/modules/app'
import Layout from '@/layout'
import BlankLayout from '@/layout/BlankLayout.vue'
import MobileLayout from '@/layout/MobileLayout.vue'
import { isMobile } from '@/utils/device'
import { ElMessage } from 'element-plus'
import { bumpRedirect, stripRdFromQuery } from './redirectCounter'

const loadedDynamicPages = new Set()
// 工程内单文件本地源码（_local 子目录除外，那是本地开发专用的多应用源码挂载点）
const localPcPages = import.meta.glob(['../../views/pc/dynamic/**/*.vue', '!../../views/pc/dynamic/_local/**/*.vue'])
const localMobilePages = import.meta.glob(['../../views/mobile/dynamic/**/*.vue', '!../../views/mobile/dynamic/_local/**/*.vue'])
// 本地开发专用：_local 下按 appKey 分目录的多应用实体源码（junction 挂载，仅本机生效）。
// 占位符由 vite.config.js 的 local-dynamic-glob 插件处理：dev 展开为真实 glob；build:prod 替换为空对象，不进产物。
const localDevPcPages = import.meta.glob('__LOCAL_DYNAMIC_GLOB_PC__')
const localDevMobilePages = import.meta.glob('__LOCAL_DYNAMIC_GLOB_MOBILE__')

function isVisitorRegisterPath(path) {
  const pure = (path || '').replace(/^\/app\/[^/]+/, '') || '/'
  return /^\/register\/[^/]+/.test(pure)
}

export async function runDynamicPageGuard(to, from) {
  console.log('[DynamicPageGuard] ENTER runDynamicPageGuard with to.path:', to.path, 'isRouteNotFound:', isRouteNotFound(to))
  // /redirect/xxx 是刷新/重载的中间路由（页签刷新、token 刷新重载、关闭页签跳转），
  // 由 redirect/index.vue 组件负责跳回真实路径；此处直接放行，避免被误注册为动态页面路由，
  // 否则会劫持 redirect 组件导致 URL 卡死在 /redirect/ 前缀（与其他守卫的早退逻辑保持一致）
  if (to.path.startsWith('/redirect/') || to.path === '/redirect') {
    return true
  }
  // 移动端设备访问电脑端动态页面，自动跳转到移动端页面
  if (isMobile()) {
    if (to.path.includes('/dynamic/') && !to.path.includes('/mobile/dynamic/')) {
      const targetPath = to.path.replace('/dynamic/', '/mobile/dynamic/')
      console.log('[DynamicPageGuard] Mobile redirecting to:', targetPath)
      return { path: targetPath, query: to.query, hash: to.hash, replace: true }
    }
  }

  // 固定页面无需校验动态注册，防止误触后端请求（自定义注册 /register/:pageCode 除外）
  const purePath = to.path.replace(/^\/app\/[^/]+/, '') || '/'
  const STATIC_PATHS = ['/', '/index', '/login', '/register', '/portal', '/dev', '/user-mode']
  if (STATIC_PATHS.includes(purePath) || STATIC_PATHS.includes(to.path)) {
     console.log('[DynamicPageGuard] Early return because path is a static system path')
     return true
  }

  // 低代码数据 API 路径（导出/导入/模板下载等），不应走动态页面注册
  if (/^\/lowCode\/data\/[^/]+\/(export|import|importTemplate)(\/|$)/.test(purePath)) {
    return true
  }

  // 路由注册检测：动态页 + 自定义注册页
  const isRegisterPagePath = isVisitorRegisterPath(to.path)
  const isDynamicPagePath = /\/(mobile\/)?dynamic\//.test(to.path) || isRegisterPagePath
  if (!isDynamicPagePath) {
    return true
  }

  // 1. 先检查 huidiandian-ui\src\views\pc\dynamic 文件夹下是否有对应页面
  const match = to.path.match(/\/(mobile\/)?dynamic\/(.+)$/)
  let LocalComponent = null
  let pageTitle = '动态页面'
  const routeName = 'DynPage_' + to.path.replace(/\//g, '_')
  let targetKey = null
  let devPages = null
  let lastSegment = ''

  // 剥离终端工作模式前缀（如 /dev, /user-mode, /portal）以及子应用前缀（如 /app/:appKey）
  // 这样才能匹配发布时生成的无前缀干净路径：/dynamic/... 或 /mobile/dynamic/... 或 /register/...
  let requestRoute = to.path.replace(/\/$/, '')
  requestRoute = requestRoute.replace(/\/(dev|user-mode|portal)(\/|$)/, '$2')
  requestRoute = requestRoute.replace(/^\/app\/[^/]+/, '')
  // 多站点：/portal/site/{siteCode}/dynamic/... → /dynamic/...（站点页面发布路由不带站点前缀）
  requestRoute = requestRoute.replace(/^\/site\/[^/]+(?=\/(mobile\/)?dynamic\/)/, '')
  if (!requestRoute.startsWith('/')) requestRoute = '/' + requestRoute

  if (match) {
    const pageSubPath = match[2]
    const segments = pageSubPath.split('/')
    lastSegment = segments[segments.length - 1]

    // 同名页面可能同时存在于 pc 与 mobile 目录：/mobile/dynamic/... 必须优先命中 mobile 目录，
    // 否则会因 pc 键排在前面先命中 pc 版本，导致移动端渲染电脑端页面（反之亦然）
    const isMobilePath = to.path.includes('/mobile/dynamic/')
    // 本地开发专用：_local/{appKey}/ 下多应用实体源码优先（无 /app/{appKey} 前缀时默认 main）
    devPages = isMobilePath ? localDevMobilePages : localDevPcPages
    const appKey = (to.path.match(/^\/app\/([^/]+)\//) || [])[1] || 'main'
    const devTargetKey = Object.keys(devPages).find(key =>
      key.endsWith('/_local/' + appKey + '/' + pageSubPath + '.vue')
    )
    const primaryKeys = Object.keys(isMobilePath ? localMobilePages : localPcPages)
    const fallbackKeys = Object.keys(isMobilePath ? localPcPages : localMobilePages)
    targetKey = devTargetKey || primaryKeys.find(key =>
      key.endsWith('/' + pageSubPath + '.vue')
    ) || fallbackKeys.find(key =>
      key.endsWith('/' + pageSubPath + '.vue')
    )

    // 仅在明确本地开发调试模式 (import.meta.env.DEV) 且未显式指定 _version 时，才优先加载本地调试源码（以支持 Vite HMR）；
    // 生产环境 (import.meta.env.PROD) 或带 _version 查询时，必须优先查询远程已发布的微前端模块，保证在线编译后即刻生效！
    const shouldUseLocalDev = import.meta.env.DEV && !to.query._version

    if (targetKey && shouldUseLocalDev) {
      // 权限上下文 reset 会清掉动态路由，但 loadedDynamicPages 仍保留。
      // 若当前仍是 404，必须重新注册，否则会跳转空转卡死。
      if (loadedDynamicPages.has(to.path) && !isRouteNotFound(to)) {
        return true
      }

      pageTitle = lastSegment
      try {
        const loader = devPages[targetKey] || localPcPages[targetKey] || localMobilePages[targetKey]
        const module = await loader()
        LocalComponent = module.default || module
      } catch (err) {
        console.error('[DynamicPageGuard] Failed to load local component:', err)
      }
      // 本地文件命中时默认用页面编码作标题，这里补取菜单/页面名称，取不到再回退为页面编码
      try {
        const res = await request({
          url: '/api/lowcode/page/registry',
          method: 'get',
          params: { route: requestRoute, version: to.query._version },
          headers: { ignoreGlobalError: true, isToken: !isRegisterPagePath }
        })
        const registryInfo = res.data || res
        if (registryInfo && registryInfo.title) {
          pageTitle = registryInfo.title
        }
        // 暂存 registry，本地组件注册时写入 meta.pageId
        if (registryInfo) {
          to.__registryPageInfo = registryInfo
        }
      } catch (err) {
        // 页面未发布或接口异常时保持页面编码作为标题
      }
    }
  }

  function buildDynamicMeta(title, registryInfo) {
    const meta = { title: title || '动态页面', noCache: false }
    if (registryInfo?.pageId) meta.pageId = registryInfo.pageId
    if (registryInfo?.pageCode) meta.pageCode = registryInfo.pageCode
    return meta
  }

  const appStore = useAppStore()
  const { terminal } = parseRouteContext(to)
  let LayoutComponent = appStore.isMobileDevice ? MobileLayout : Layout
  if (isRegisterPagePath) {
    LayoutComponent = BlankLayout
  } else if (appStore.isMobileDevice) {
    // 移动设备的游客端内容页（/portal/mobile/dynamic/...）：渲染在手机端门户壳内（配置化头部/底部 + 内容 router-view）
    if (terminal === 'portal') {
      // 在线考试页（答题 visitor-answer / 答卷回顾 visitor-review）全屏渲染：与电脑端一致，脱离门户壳
      LayoutComponent = /\/visitor-(answer|review)\/?$/.test(to.path)
        ? BlankLayout
        : () => import('@/views/mobile/portal.vue')
    }
  } else if (terminal === 'portal') {
    // 在线考试页（答题 visitor-answer / 答卷回顾 visitor-review）全屏渲染：
    // 脱离门户壳（无配置化头部/底部）直接铺满视口，与旧系统考试页全屏一致
    LayoutComponent = /\/visitor-(answer|review)\/?$/.test(to.path)
      ? BlankLayout
      : () => import('@/views/pc/portal.vue')
  } else if (terminal === 'user') {
    LayoutComponent = () => import('@/views/pc/user.vue')
  }

  // 动态路由注册后的重导航是否替换历史记录：
  // - 来源为 404 兜底/直达刷新（START_LOCATION）或 /redirect/ 中间页时替换，避免残留无效历史；
  // - 正常页面间导航保留 push 语义，否则来源页会被目标页覆盖，浏览器后退无法回到上一页
  const shouldReplaceHistory = isRouteNotFound(from) || (from && from.path && from.path.startsWith('/redirect/'))

  if (LocalComponent) {
    // 强制移除已存在的同名及同路径路由（避免远程版本覆盖本地文件）
    if (router.hasRoute(routeName)) {
      router.removeRoute(routeName)
    }
    // 按路径查找并移除所有旧路由（权限系统可能用不同名称注册）
    const existingRoutes = router.getRoutes()
    existingRoutes.forEach(r => {
      if (r.path === to.path) {
        if (r.name) router.removeRoute(r.name)
      }
    })

    const ComponentToRegister = markRaw(defineComponent({
      name: routeName,
      render() {
        return h(LocalComponent)
      }
    }))

    router.addRoute({
      path: to.path,
      component: LayoutComponent,
      children: [{
        path: '',
        name: routeName,
        component: ComponentToRegister,
        meta: buildDynamicMeta(pageTitle || '动态页面', to.__registryPageInfo)
      }]
    })

    loadedDynamicPages.add(to.path)
    bumpRedirect(to.path)
    return { path: to.path, query: stripRdFromQuery(to.query), replace: shouldReplaceHistory }
  }

  if (loadedDynamicPages.has(to.path) && !isRouteNotFound(to)) {
    return true
  }

  // 如果路由已存在但组件为空，先移除它再重新注册
  if (router.hasRoute(routeName)) {
    const existingRoute = router.resolve(to.path)
    if (existingRoute && existingRoute.matched.length > 0) {
      const hasValidComponent = existingRoute.matched.some(m => m.components && m.components.default)
      if (!hasValidComponent) {
        router.removeRoute(routeName)
      } else {
        return true
      }
    }
  }

  // 严格二次校验，防止非法或静态页面路由请求后端接口
  if (!/\/(mobile\/)?dynamic\//.test(requestRoute) && !isVisitorRegisterPath(requestRoute)) {
     return true
  }

  // 3. 本地没有，且是 404 路由，则去后台查询注册信息，并从 public/modules 动态加载
  try {
    const queryRegistry = async (route) => {
      const res = await request({
        url: '/api/lowcode/page/registry',
        method: 'get',
        params: { route, version: to.query._version },
        headers: isRegisterPagePath
          ? { ignoreGlobalError: true, isToken: false }
          : { ignoreGlobalError: true }
      })
      return res.data || res
    }

    let pageInfo = null
    try {
      pageInfo = await queryRegistry(requestRoute)
    } catch (e) {
      // 手机版路由未注册时后端返回业务 500，仍需继续执行下方 PC 版兜底查询
      if (!requestRoute.includes('/mobile/dynamic/')) throw e
    }

    // 手机端本端没有注册手机版动态页面时，回退查询 PC 版注册记录：
    // 让「没有手机版页面」的菜单也能在手机壳内直接展示电脑版页面。
    // 注意 URL 必须保持 /mobile/dynamic/... 不变（下面的 addRoute 用 to.path），
    // 否则会再次命中上方 isMobile() 的移动端重写，造成两条路径之间往复跳转。
    if ((!pageInfo || !pageInfo.remoteUrl) && requestRoute.includes('/mobile/dynamic/')) {
      pageInfo = await queryRegistry(requestRoute.replace('/mobile/dynamic/', '/dynamic/'))
    }

    // 如果远端未发布或未查到产物，但本地构建包含该页面源码，优雅回退到本地组件
    if (!pageInfo || !pageInfo.remoteUrl) {
      if (targetKey) {
        try {
          const loader = devPages[targetKey] || localPcPages[targetKey] || localMobilePages[targetKey]
          const module = await loader()
          LocalComponent = module.default || module
          if (LocalComponent) {
            console.log('[DynamicPageGuard] 远端未发布，优雅回退至本地静态组件:', targetKey)
            const ComponentToRegister = markRaw(defineComponent({
              name: routeName,
              render() {
                return h(LocalComponent)
              }
            }))
            router.addRoute({
              path: to.path,
              component: LayoutComponent,
              children: [{
                path: '',
                name: routeName,
                component: ComponentToRegister,
                meta: buildDynamicMeta(lastSegment || '动态页面', pageInfo)
              }]
            })
            loadedDynamicPages.add(to.path)
            bumpRedirect(to.path)
            return { path: to.path, query: stripRdFromQuery(to.query), replace: shouldReplaceHistory }
          }
        } catch (fallbackErr) {
          console.warn('[DynamicPageGuard] 本地回退组件加载失败:', fallbackErr)
        }
      }

      if (to.path.includes('/dynamic/') || isRegisterPagePath) {
        ElMessage.error(isRegisterPagePath ? '注册页面不存在或尚未生成' : '页面不存在')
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
      component: LayoutComponent,
      children: [{
        path: '',
        name: routeName,
        component: ComponentToRegister,
        meta: buildDynamicMeta(
          pageInfo.title || (isRegisterPagePath ? '用户注册' : '动态页面'),
          pageInfo
        )
      }]
    })

    loadedDynamicPages.add(to.path)

    bumpRedirect(to.path)
    // 注意：必须用 { path: to.path } 而不是 { ...to }，原因同上（name 属性不一致）
    return { path: to.path, query: stripRdFromQuery(to.query), replace: shouldReplaceHistory }
  } catch (e) {
    // 报错异常情况也统统给放走去404提示
    if (to.path.includes('/dynamic/') || isRegisterPagePath) {
      ElMessage.error(isRegisterPagePath ? '注册页面加载失败，请检查是否已生成' : '页面加载失败，请检查编译状态')
    }
    return true
  }
}
