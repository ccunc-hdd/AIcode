import auth from '@/plugins/auth'
import router, { constantRoutes, dynamicRoutes, NotFoundRoute } from '@/router'
import { getRouters, getAdminRouters, getDevRouters, getUserRouters, getGuestRouters } from '@/api/menu'
import Layout from '@/layout/index'
import ParentView from '@/components/ParentView'
import InnerLink from '@/layout/components/InnerLink'
import useAppStore from '@/store/modules/app'

import { isHttp, isExternal } from '@/utils/validate'
import { isMobile } from '@/utils/device'

// 匹配views里面所有的.vue文件（排除 _local：本地开发挂载源码，不进入 build:prod 产物）
const modules = import.meta.glob(['./../../views/**/*.vue', '!./../../views/**/dynamic/_local/**/*.vue'])

const usePermissionStore = defineStore(
  'permission',
  {
    state: () => ({
      routes: [],
      addRoutes: [],
      defaultRoutes: [],
      topbarRouters: [],
      sidebarRouters: [],
      dynamicRouteNames: [], // 记录动态添加的路由名称，用于清理（有名路由）
      dynamicRouteRemovers: [], // 记录 router.addRoute() 返回的移除函数（覆盖无名路由）
      generatingPromise: null, // 正在进行的路由生成请求 Promise
      generatingTerminalId: '', // 正在生成的终端上下文 ID，避免串台复用 Promise
      isInitialized: false, // 路由是否已初始化
      lastTerminalId: '' // 记录上次初始化的终端上下文 ID
    }),
    actions: {
      setRoutes(routes) {
        this.addRoutes = routes
        this.routes = constantRoutes.concat(routes)
      },
      setDefaultRoutes(routes) {
        this.defaultRoutes = constantRoutes.concat(routes)
      },
      setTopbarRoutes(routes) {
        this.topbarRouters = routes
      },
      setSidebarRouters(routes) {
        this.sidebarRouters = routes
      },
      clearDynamicRoutes() {
        // 优先使用移除函数精确清理（覆盖有名/无名路由）
        this.dynamicRouteRemovers.forEach(removeFn => {
          if (typeof removeFn === 'function') {
            removeFn()
          }
        })
        this.dynamicRouteRemovers = []
        // 兼容旧版：也清理 dynamicRouteNames（防止历史遗留）
        this.dynamicRouteNames.forEach(name => {
          if (name) {
            router.removeRoute(name)
          }
        })
        this.dynamicRouteNames = []
      },
      resetState() {
        this.routes = []
        this.addRoutes = []
        this.defaultRoutes = []
        this.topbarRouters = []
        this.sidebarRouters = []
        this.isInitialized = false
        this.lastTerminalId = ''
        this.generatingPromise = null
        this.generatingTerminalId = ''
        this.clearDynamicRoutes()
      },
      generateRoutes(terminal) {
        const appStore = useAppStore()
        const appKey = appStore.appKey;
        const terminalId = `${terminal}@${appKey || 'main'}`;
        
        if (this.isInitialized && this.lastTerminalId === terminalId && this.addRoutes.length > 0) {
          return Promise.resolve(this.addRoutes);
        }

        // 正在生成同一终端：复用；不同终端：等当前完成后再按新终端重跑，避免管理端拿到游客端结果
        if (this.generatingPromise) {
          if (this.generatingTerminalId === terminalId) {
            return this.generatingPromise;
          }
          return this.generatingPromise.catch(() => []).then(() => {
            if (this.isInitialized && this.lastTerminalId === terminalId && this.addRoutes.length > 0) {
              return this.addRoutes
            }
            return this.generateRoutes(terminal)
          })
        }

        this.generatingTerminalId = terminalId
        this.generatingPromise = new Promise((resolve, reject) => {
          let requestApi = getRouters;
          if (terminal === 'admin') requestApi = getAdminRouters;
          else if (terminal === 'dev') requestApi = getDevRouters;
          else if (terminal === 'user') requestApi = getUserRouters;
          else if (terminal === 'portal') requestApi = getGuestRouters;

          requestApi().then(res => {
            const sdata = JSON.parse(JSON.stringify(res.data))
            const rdata = JSON.parse(JSON.stringify(res.data))
            const defaultData = JSON.parse(JSON.stringify(res.data))
            const sidebarRoutes = filterAsyncRouter(sdata, terminal)
            let rewriteRoutes = filterAsyncRouter(rdata, terminal, true)

            this.clearDynamicRoutes()

            let asyncRoutes = filterDynamicRoutes(dynamicRoutes)

            if (terminal === 'user' || terminal === 'portal' || terminal === 'dev') {
              const isDev = terminal === 'dev'
              const extractLeafRoutes = (routes, parentPath = '', parentHidden = false) => {
                const leaves = []
                routes.forEach(route => {
                  const absPath = route.path.startsWith('/') ? route.path : (parentPath + '/' + route.path).replace(/\/+/g, '/')
                  const isHidden = route.hidden === true || parentHidden === true
                  if (route.children && route.children.length) {
                    leaves.push(...extractLeafRoutes(route.children, absPath, isHidden))
                  } else {
                    const leaf = { ...route, path: absPath.replace(/^\//, '') }
                    if (isHidden) {
                      leaf.hidden = true
                    }
                    leaves.push(leaf)
                  }
                })
                return leaves
              }

              // user/portal：路由注册用扁平叶子节点（防止父子路径叠加404）
              // dev：保留树形结构挂在 /dev 下
              let contentRoutes = []
              if (isDev) {
                contentRoutes = rewriteRoutes
                contentRoutes.unshift({
                  path: 'index',
                  component: () => import('@/views/pc/dev'),
                  name: 'DynDevIndex',
                  meta: { title: '开发中心', icon: 'dashboard', affix: true }
                })
                // asyncRoutes 里的路由是绝对路径（如 /ai），不能直接 push 进 children（会被 Vue Router 当顶层路由注册）
                // 用 extractLeafRoutes 将其扁平化为叶节点（去掉 /ai 前缀，只保留 ai/assist、ai/write/:id 等相对路径）
                // 然后作为 /dev 的子路由挂载，最终路径为 /dev/ai/assist、/dev/ai/write/:id
                if (asyncRoutes && asyncRoutes.length > 0) {
                  const devAsyncLeaves = extractLeafRoutes(asyncRoutes)
                  contentRoutes.push(...devAsyncLeaves)
                }
              } else {
                // user/portal：扁平化叶子节点注册，路径正确（ai/assist 挂在 /user-mode 下 = /user-mode/ai/assist）
                contentRoutes = extractLeafRoutes(rewriteRoutes)
                const flatAsyncChildren = extractLeafRoutes(asyncRoutes)
                contentRoutes.push(...flatAsyncChildren)
                // user 终端固定首页：手机端学习中心（不依赖菜单配置，菜单为空时也能进入）
                if (terminal === 'user' && isMobile()) {
                  contentRoutes.unshift({
                    path: 'index',
                    component: () => import('@/views/mobile/user/index.vue'),
                    name: 'UserModeIndex',
                    meta: { title: '学习中心', icon: 'user' }
                  })
                }
              }

              const layoutPath = '/' + (terminal === 'user' ? 'user-mode' : (terminal === 'portal' ? 'portal' : 'dev'))
              const layoutName = terminal === 'user' ? 'UserModeLayout' : (terminal === 'portal' ? 'PortalLayout' : 'DevModeLayout')
              // portal 终端移动设备走 loadView('portal')（内部优先匹配 views/mobile/portal.vue 移动端游客门户壳）；user 终端移动设备维持 MobileLayout
              const layoutComponent = isDev ? Layout : (isMobile() && terminal !== 'portal' ? () => import('@/layout/MobileLayout.vue') : loadView(terminal === 'user' ? 'user' : 'portal'))
              
              const modeLayout = {
                path: layoutPath,
                component: layoutComponent,
                name: layoutName,
                redirect: (isDev || (terminal === 'user' && isMobile())) ? `${layoutPath}/index` : undefined,
                children: contentRoutes
              }

              rewriteRoutes = [modeLayout]
              asyncRoutes = [] // 已合并进 modeLayout，清空避免 batchRegister 再次注册为顶层绝对路径路由
            }

            // 注册常规节点及子应用前缀副本，完全抛弃 alias
            const batchRegister = (routesMap, isDynamicMenu = false) => {
              const handleNoRedirect = (r) => {
                if (r.redirect === 'noRedirect' || r.redirect === 'noredirect') {
                  if (!r.meta) r.meta = {}
                  r.meta.noRedirect = true
                  delete r.redirect
                }
                if (r.children && r.children.length) {
                  r.children.forEach(handleNoRedirect)
                }
              }

              routesMap.forEach(route => {
                if (isDynamicMenu && route.path) {
                  const norm = route.path.replace(/\/+/g, '/').toLowerCase()
                  if (norm === '/index' || norm === 'index' || norm === '/' || norm === '') {
                   return
                  }
                }

                handleNoRedirect(route)
                if (route.path && !route.path.startsWith('http')) {
                  route.path = route.path.replace(/\/+/g, '/')
                }
                const removeFn = router.addRoute(route)
                this.dynamicRouteRemovers.push(removeFn)
                if (route.name) this.dynamicRouteNames.push(route.name)

                if (appKey && route.path && !['/401', '/:pathMatch(.*)*'].includes(route.path)) {
                   const appRoute = JSON.parse(JSON.stringify(route))
                   handleNoRedirect(appRoute)
                   let originPath = appRoute.path;
                   if (originPath === '/') { originPath = ''; }
                   appRoute.path = `/app/${appKey}${originPath.startsWith('/') ? '' : '/'}${originPath}`
                   if (appRoute.path.endsWith('/')) { appRoute.path = appRoute.path.slice(0, -1); }
                   if (appRoute.path && !appRoute.path.startsWith('http')) {
                     appRoute.path = appRoute.path.replace(/\/+/g, '/')
                   }
                   if (appRoute.name) appRoute.name = `app_${appKey}_${appRoute.name}`.replace(/\//g, '_')
                   
                   // 深度补全重定向
                   if (appRoute.redirect) {
                     if (typeof appRoute.redirect === 'string' && appRoute.redirect.startsWith('/')) {
                       appRoute.redirect = `/app/${appKey}${appRoute.redirect}`
                     } else if (typeof appRoute.redirect === 'object') {
                       // 处理对象形式的重定向
                       if (appRoute.redirect.path && appRoute.redirect.path.startsWith('/')) {
                         appRoute.redirect.path = `/app/${appKey}${appRoute.redirect.path}`
                       }
                     }
                   }
                   
                   // 递归修正组件（JSON 序列化会丢掉函数组件）
                   const restoreComponentRef = (original, cloned) => {
                      if (original.component) cloned.component = original.component
                      if (cloned.name && !cloned.name.startsWith(`app_${appKey}_`)) {
                        cloned.name = `app_${appKey}_${cloned.name}`.replace(/\//g, '_')
                      }
                      if (original.children && cloned.children) {
                        original.children.forEach((oChild, i) => restoreComponentRef(oChild, cloned.children[i]))
                      }
                   }
                   restoreComponentRef(route, appRoute)

                   const removeAppFn = router.addRoute(appRoute)
                   this.dynamicRouteRemovers.push(removeAppFn)
                }
              })
            }

            batchRegister(rewriteRoutes, true)
            
            const clonedConstants = JSON.parse(JSON.stringify(constantRoutes))
            clonedConstants.forEach((cRouter, i) => {
              const restoreComponentRef = (original, cloned) => {
                if (original.component) cloned.component = original.component
                // 修复常量路由重定向
                if (original.redirect && typeof original.redirect === 'string' && original.redirect.startsWith('/')) {
                  cloned.redirect = original.redirect
                }
                if (original.children && cloned.children) {
                  original.children.forEach((oChild, idx) => restoreComponentRef(oChild, cloned.children[idx]))
                }
              }
              restoreComponentRef(constantRoutes[i], cRouter)
            })
            batchRegister(clonedConstants)

            if (asyncRoutes && asyncRoutes.length > 0) {
              batchRegister(asyncRoutes)
            }

            batchRegister([NotFoundRoute])

            this.setRoutes(rewriteRoutes)

            // 隔离终端侧边栏：dev 用 rewriteRoutes（树形），user/portal 用 sidebarRoutes（原始树形，含目录层级）
            if (terminal === 'user' || terminal === 'portal' || terminal === 'dev') {
                if (terminal === 'dev') {
                  const devSidebarRoutes = (rewriteRoutes[0].children || []).map(route => ({
                    ...route,
                    path: route.path.startsWith('/') ? route.path : `/dev/${route.path}`
                  })).filter(route => ((route.meta && route.meta.title) || (route.children && route.children.length > 0)) && !route.hidden)
                  
                  // 在开发端，只保留常量路由中显式可见的项（防止 hidden 路由占位或干扰）
                  const visibleConstants = constantRoutes.filter(r => !r.hidden)
                  this.setSidebarRouters(visibleConstants.concat(devSidebarRoutes))
                  this.setDefaultRoutes(rewriteRoutes)
                } else {
                  // sidebarRoutes 保留了后端返回的原始树形结构（含 ParentView 目录层级）
                  // UserMenuItem 会递归渲染，路径由 filterAsyncRouter 已修正为相对于父节点
                  const visibleConstants = constantRoutes.filter(r => !r.hidden)
                  this.setSidebarRouters(visibleConstants.concat(sidebarRoutes))
                  this.setDefaultRoutes(sidebarRoutes)
                }
            } else {
                const visibleConstants = constantRoutes.filter(r => !r.hidden)
                this.setSidebarRouters(visibleConstants.concat(sidebarRoutes))
                this.setDefaultRoutes(sidebarRoutes)
            }
            this.setTopbarRoutes(filterAsyncRouter(defaultData, terminal))

            this.isInitialized = true;
            this.lastTerminalId = terminalId;
            this.generatingPromise = null;
            this.generatingTerminalId = '';
            resolve(rewriteRoutes)
          }).catch(err => {
            console.error("生成路由请求失败", err);
            this.generatingPromise = null;
            this.generatingTerminalId = '';
            reject(err)
          })
        })
        return this.generatingPromise;
      }
    }
  })

// 遍历后台传来的路由字符串，转换为组件对象
function filterAsyncRouter(asyncRouterMap, terminalType, lastRouter = false, type = false) {
  // Overload resolution since original arguments shifted
  if (typeof terminalType === 'boolean') {
    type = lastRouter
    lastRouter = terminalType
    terminalType = useAppStore().terminal
  } else if (!terminalType) {
    terminalType = useAppStore().terminal
  }

  return asyncRouterMap.filter(route => {
    // 自动兼容 InnerLink 且 path 为外网链接的情况，规避路由拼接出 http://.../http://...
    if (route.component === 'InnerLink' && route.path && isExternal(route.path)) {
      if (!route.meta) route.meta = {}
      if (!route.meta.link) {
        route.meta.link = route.path
      }
      try {
        const urlObj = new URL(route.path)
        let pathname = urlObj.pathname
        let lastSegment = pathname.substring(pathname.lastIndexOf('/') + 1)
        if (lastSegment) {
          lastSegment = lastSegment.split('.')[0]
        }
        route.path = lastSegment ? `inner-${lastSegment}` : `inner-link-${Math.random().toString(36).slice(-5)}`
      } catch (e) {
        route.path = `inner-link-${Math.random().toString(36).slice(-5)}`
      }
    }

    // 过滤掉没有标题且没有子节点的无效项（除非它是重定向或有组件的叶子节点且未隐藏）
    const hasTitle = route.meta && route.meta.title;
    const hasChildren = route.children && route.children.length > 0;
    
    // 如果是顶级目录但没有标题，且没有子节点，过滤掉
    if (!hasTitle && !hasChildren && !route.component) {
      return false;
    }

    // user/portal/dev 模式特有处理：相对化子路由路径
    if (terminalType === 'user' || terminalType === 'dev' || terminalType === 'portal') {
      // /dynamic 页面在 user/portal 终端保持绝对：它的注册键就是 /dynamic/{table}/{pageCode}，
      // 一旦相对化，菜单与注册路由都会被拼上父目录段。dev 仍按树形挂在 /dev 下，维持原逻辑。
      const keepAbsolute =
        (terminalType === 'user' || terminalType === 'portal') &&
        typeof route.path === 'string' &&
        /^\/(mobile\/)?dynamic\//.test(route.path)
      // 如果是隔离模式，强制将路径修剪为相对路径，以便后续在隔离层下进行正确拼接和挂载
      if (route.path && route.path.startsWith('/') && !keepAbsolute) {
        route.path = route.path.substring(1)
      }
    }
    // user/portal/dev 模式共同处理：Layout 替换为 ParentView，防止双框架嵌套
    if (terminalType === 'user' || terminalType === 'portal' || terminalType === 'dev') {
      if (route.component === 'Layout') {
        route.component = 'ParentView'
      }
    }

    if (type && route.children) {
      route.children = filterChildren(route.children)
    }
    if (route.component) {
      // 如果后端没有返回路由名称，则根据组件路径自动生成一个，以支持 keep-alive 缓存
      if (!route.name && typeof route.component === 'string') {
        const pathParts = route.component.split('/')
        const lastPart = pathParts[pathParts.length - 1]
        // 优先使用父目录名（如果是 index.vue），否则使用文件名
        const nameSource = (lastPart === 'index' || lastPart === '') ? pathParts[pathParts.length - 2] : lastPart
        if (nameSource) {
          // 转换为首字母大写
          const baseName = nameSource.charAt(0).toUpperCase() + nameSource.slice(1)
          // 隔离端加终端前缀，防止与 asyncRoutes 的同名路由冲突（如 dev 端 Assist 与 asyncRoutes 里的 Assist 冲突）
          const terminalPrefix = ['dev', 'user', 'portal'].includes(terminalType)
            ? terminalType.charAt(0).toUpperCase() + terminalType.slice(1) + '_'
            : ''
          route.name = terminalPrefix + baseName
        }
      }

      // Layout ParentView 组件特殊处理，如果是移动端强制替换为 MobileLayout 底座
      if (route.component === 'Layout') {
        route.component = useAppStore().device === 'mobile' ? () => import('@/layout/MobileLayout.vue') : Layout
      } else if (route.component === 'ParentView') {
        route.component = ParentView
      } else if (route.component === 'InnerLink') {
        route.component = InnerLink
      } else {
        route.component = loadView(route.component)
      }
    }
    if (route.children != null && route.children && route.children.length) {
      route.children = filterAsyncRouter(route.children, terminalType, route, type)
      // 修正：对隔离终端树形菜单，子节点路径修正为相对于父节点的路径
      // 后端返回 /ai/assist，去掉 / 后是 ai/assist；父节点是 ai
      // UserMenuItem 递归拼接时 basePath=/user-mode/ai + path=assist = /user-mode/ai/assist（正确）
      // 如果不修正，则 basePath=/user-mode/ai + path=ai/assist = /user-mode/ai/ai/assist（翻倍）
      if (!type && ['user', 'portal', 'dev'].includes(terminalType)) {
        const parentRel = route.path // 已是相对路径，如 'ai'
        route.children.forEach(child => {
          const prefix = parentRel + '/'
          if (child.path && child.path.startsWith(prefix)) {
            child.path = child.path.slice(prefix.length)
          }
        })
      }
    } else {
      delete route['children']
      delete route['redirect']
    }
    return true
  })
}

function filterChildren(childrenMap, terminalType, lastRouter = false) {
  if (typeof terminalType === 'object') {
     lastRouter = terminalType
     terminalType = useAppStore().terminal
  } else if (!terminalType) {
     terminalType = useAppStore().terminal
  }
  var children = []
  childrenMap.forEach(el => {
    // 强制将路径修剪为相对路径（剥离领先 /），防止拼接出 // 或重复前缀
    if (terminalType === 'dev' && el.path && el.path.startsWith('/')) {
       el.path = el.path.substring(1)
    }

    // 关键修正：在非隔离模式下，手动拼接父路径以补全长路径
    // dev/user/portal 模式由于挂载在二级路径下，也需要确保路径拼接正确
    if (terminalType !== 'other-isolated-type') {
      if (lastRouter && el.path && !el.path.startsWith('/')) {
        const parentPath = lastRouter.path.startsWith('/') ? lastRouter.path.substring(1) : lastRouter.path
        // 如果子路径已经是以父路径开头（可能后端直接返回了合规的长路径），则不再重复拼接
        if (el.path.startsWith(parentPath + '/')) {
           el.path = el.path // 保持原样
        } else {
           el.path = lastRouter.path + '/' + el.path
        }
      }
    }

    if (el.children && el.children.length && el.component === 'ParentView') {
      children = children.concat(filterChildren(el.children, terminalType, el))
    } else {
      children.push(el)
    }
  })
  return children
}

// 动态路由遍历，验证是否具备权限
export function filterDynamicRoutes(routes) {
  const res = []
  routes.forEach(route => {
    if (route.permissions) {
      if (auth.hasPermiOr(route.permissions)) {
        res.push(route)
      }
    } else if (route.roles) {
      if (auth.hasRoleOr(route.roles)) {
        res.push(route)
      }
    }
  })
  return res
}

export const loadView = (view) => {
  if (!view || typeof view !== 'string') {
    return undefined
  }
  // 兼容菜单组件路径：去前导 /、去 .vue 后缀
  let normalized = view.trim().replace(/^\/+/, '').replace(/\.vue$/i, '')
  if (normalized.startsWith('views/')) {
    normalized = normalized.slice('views/'.length)
  }

  const matchDir = (wanted) => {
    for (const path in modules) {
      const dir = path.split('views/')[1]?.split('.vue')[0]
      if (dir === wanted) {
        return () => modules[path]()
      }
    }
    return undefined
  }

  // 1. 尝试从移动端目录匹配 (仅限移动端设备)
  if (isMobile()) {
    const mobileView = matchDir(`mobile/${normalized}`)
    if (mobileView) return mobileView
  }

  // 2. 尝试从 PC 端目录匹配
  const pcView = matchDir(`pc/${normalized}`)
  if (pcView) return pcView

  // 3. 兜底：路径已含 pc/ 或 mobile/
  const rawView = matchDir(normalized)
  if (rawView) return rawView

  // 4. 动态页面兜底：如果数据库返回的路径指向 dynamicPage 目录但物理文件已删除，则降级使用通用 Renderer
  if (normalized.startsWith('lowCode/dynamicPage/')) {
    if (normalized !== 'lowCode/dynamicPage/index') {
      const rendererPath = '../../views/pc/lowCode/dynamicPage/renderer.vue'
      if (modules[rendererPath]) {
        return modules[rendererPath]
      }
    }
  }

  console.warn('[loadView] 未找到视图组件:', view, '→', normalized)
  return undefined
}

export default usePermissionStore
