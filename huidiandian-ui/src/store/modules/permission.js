import auth from '@/plugins/auth'
import router, { constantRoutes, dynamicRoutes, addAppKeyAlias, NotFoundRoute, adjustRoutesForDevice } from '@/router'
import { getRouters, getAdminRouters, getDevRouters, getUserRouters, getGuestRouters } from '@/api/menu'
import Layout from '@/layout/index'
import ParentView from '@/components/ParentView'
import InnerLink from '@/layout/components/InnerLink'

import { isHttp } from '@/utils/validate'
import { isMobile } from '@/utils/device'

// 匹配views里面所有的.vue文件
const modules = import.meta.glob('./../../views/**/*.vue')

const usePermissionStore = defineStore(
  'permission',
  {
    state: () => ({
      routes: [],
      addRoutes: [],
      defaultRoutes: [],
      topbarRouters: [],
      sidebarRouters: [],
      terminalType: localStorage.getItem('terminal-type') || 'admin', // 从缓存读取，默认管理端
      dynamicRouteNames: [], // 记录动态添加的路由名称，用于清理（有名路由）
      dynamicRouteRemovers: [], // 记录 router.addRoute() 返回的移除函数（覆盖无名路由）
      generatingPromise: null, // 正在进行的路由生成请求 Promise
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
      setTerminalType(type) {
        if (type && type !== 'portal') {
          localStorage.setItem('last-work-type', type)
        }
        this.terminalType = type
        localStorage.setItem('terminal-type', type) // 持久化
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
        this.terminalType = localStorage.getItem('last-work-type') || 'admin'
        localStorage.setItem('terminal-type', this.terminalType)
        this.clearDynamicRoutes()
      },
      generateRoutes(type) {
        const terminal = type || this.terminalType;
        const terminalId = terminal + (sessionStorage.getItem('App-Id') || 'main');
        
        // --- 单例初始化：如果已经初始化过同端的同上下文路由，直接同步返回 ---
        if (this.isInitialized && this.lastTerminalId === terminalId && this.addRoutes.length > 0) {
          return Promise.resolve(this.addRoutes);
        }

        if (type) {
          this.setTerminalType(terminal);
        }

        // --- 请求合并：如果已有正在执行的请求，直接监听已有的 ---
        if (this.generatingPromise) {
          return this.generatingPromise;
        }

        this.generatingPromise = new Promise((resolve, reject) => {
          let requestApi = getRouters;
          if (terminal === 'admin') {
            requestApi = getAdminRouters;
          } else if (terminal === 'dev') {
            requestApi = getDevRouters;
          } else if (terminal === 'user') {
            requestApi = getUserRouters;
          } else if (terminal === 'portal') {
            requestApi = getGuestRouters;
          }

          // 向后端请求路由数据
          requestApi().then(res => {
            const sdata = JSON.parse(JSON.stringify(res.data))
            const rdata = JSON.parse(JSON.stringify(res.data))
            const defaultData = JSON.parse(JSON.stringify(res.data))
            const sidebarRoutes = filterAsyncRouter(sdata)
            let rewriteRoutes = filterAsyncRouter(rdata, false, true)

            // 清理并重新注册路由
            this.clearDynamicRoutes()

            const appId = sessionStorage.getItem('App-Id')
            if (terminal === 'user' || terminal === 'portal') {
              // 提取叶子路由：递归跳过 Layout/ParentView 包装层，只提取真正的功能页面
              const extractLeafRoutes = (routes, parentPath = '') => {
                const leaves = []
                routes.forEach(route => {
                  const absPath = route.path.startsWith('/')
                    ? route.path
                    : (parentPath + '/' + route.path).replace(/\/+/g, '/')
                  if (route.children && route.children.length) {
                    leaves.push(...extractLeafRoutes(route.children, absPath))
                  } else {
                    leaves.push({ ...route, path: absPath.replace(/^\//, '') })
                  }
                })
                return leaves
              }

              const flatChildren = extractLeafRoutes(rewriteRoutes)
              const layoutPath = '/' + (terminal === 'user' ? 'user-mode' : 'portal')
              const layoutName = terminal === 'user' ? 'UserModeLayout' : 'PortalLayout'
              
              const modeLayout = adjustRoutesForDevice([{
                path: layoutPath,
                component: loadView(terminal === 'user' ? 'user' : 'portal'),
                name: layoutName,
                children: flatChildren
              }])[0]

              const aliasedModeLayouts = addAppKeyAlias([modeLayout], '', appId)
              
              aliasedModeLayouts.forEach(route => {
                const modeRemoveFn = router.addRoute(route)
                this.dynamicRouteRemovers.push(modeRemoveFn)
              })

              rewriteRoutes = aliasedModeLayouts
            } else {
              // 移动端处理：如果是移动端，根据映射表调整组件
              rewriteRoutes = adjustRoutesForDevice(rewriteRoutes)

              const aliasedRoutes = addAppKeyAlias(rewriteRoutes, '', appId)
              aliasedRoutes.forEach(route => {
                if (!isHttp(route.path)) {
                  const removeFn = router.addRoute(route)
                  this.dynamicRouteRemovers.push(removeFn)
                  if (route.name) {
                    this.dynamicRouteNames.push(route.name)
                  }
                }
              })
              rewriteRoutes = aliasedRoutes
            }

            // 关键补丁：也要为常驻路由（如首页、个人中心、登录页）添加字面量别名，否则刷新时无法匹配
            const aliasedConstants = addAppKeyAlias(constantRoutes, '', appId)
            aliasedConstants.forEach(route => {
              const removeFn = router.addRoute(route)
              this.dynamicRouteRemovers.push(removeFn)
            })

            const asyncRoutes = filterDynamicRoutes(dynamicRoutes)
            const aliasedAsyncRoutes = addAppKeyAlias(asyncRoutes, '', appId)
            aliasedAsyncRoutes.forEach(route => {
              const removeFn = router.addRoute(route)
              this.dynamicRouteRemovers.push(removeFn)
              if (route.name) {
                this.dynamicRouteNames.push(route.name)
              }
            })

            // 关键修正：最后再添加 404 路由，确保所有通配符别名和动态路由都能被匹配到
            const aliasedNotFound = addAppKeyAlias([NotFoundRoute], '', appId)
            aliasedNotFound.forEach(route => {
              const removeFn = router.addRoute(route)
              this.dynamicRouteRemovers.push(removeFn)
            })

            this.setRoutes(rewriteRoutes)
            this.setSidebarRouters(constantRoutes.concat(sidebarRoutes))
            this.setDefaultRoutes(sidebarRoutes)
            this.setTopbarRoutes(filterAsyncRouter(defaultData))

            // 请求结束，标记为已初始化并清理合并引用
            this.isInitialized = true;
            this.lastTerminalId = terminalId;
            this.generatingPromise = null;
            resolve(rewriteRoutes)
          }).catch(err => {
            console.error("生成路由请求失败", err);
            this.generatingPromise = null;
            reject(err)
          })
        })
        return this.generatingPromise;
      }
    }
  })

// 遍历后台传来的路由字符串，转换为组件对象
function filterAsyncRouter(asyncRouterMap, lastRouter = false, type = false) {
  const terminalType = usePermissionStore().terminalType
  return asyncRouterMap.filter(route => {
    // 用户模式特有处理：相对化子路由路径
    if (terminalType === 'user') {
      // 如果是子路由且路径以 / 开头，去掉 / 使其成为相对路径
      if (lastRouter && route.path && route.path.startsWith('/')) {
        route.path = route.path.substring(1)
      }
    }
    // user/portal 模式共同处理：Layout 替换为 ParentView，防止双框架嵌套
    if (terminalType === 'user' || terminalType === 'portal') {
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
          route.name = nameSource.charAt(0).toUpperCase() + nameSource.slice(1)
        }
      }

      // Layout ParentView 组件特殊处理
      if (route.component === 'Layout') {
        route.component = Layout
      } else if (route.component === 'ParentView') {
        route.component = ParentView
      } else if (route.component === 'InnerLink') {
        route.component = InnerLink
      } else {
        route.component = loadView(route.component)
      }
    }
    if (route.children != null && route.children && route.children.length) {
      route.children = filterAsyncRouter(route.children, route, type)
    } else {
      delete route['children']
      delete route['redirect']
    }
    return true
  })
}

function filterChildren(childrenMap, lastRouter = false) {
  const terminalType = usePermissionStore().terminalType
  var children = []
  childrenMap.forEach(el => {
    // 关键修正：在用户模式（嵌套路由）下，不要手动拼接父路径，否则会导致路径翻倍（如 /flow/flow/xxx）
    // portal 模式下的绝对路径由 extractLeafRoutes 直接处理，不需要在这里拼接
    if (terminalType !== 'user') {
      // 若子路由已声明为绝对路径(以 / 开头)如动态页面生成路由，则放弃强制向上拼接
      if (lastRouter && el.path && !el.path.startsWith('/')) {
        el.path = lastRouter.path + '/' + el.path
      } else {
        el.path = el.path
      }
    }

    if (el.children && el.children.length && el.component === 'ParentView') {
      children = children.concat(filterChildren(el.children, el))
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
  let res
  
  // 1. 尝试从移动端目录匹配 (仅限移动端设备)
  if (isMobile()) {
    for (const path in modules) {
      const dir = path.split('views/')[1].split('.vue')[0]
      if (dir === `mobile/${view}`) {
        return () => modules[path]()
      }
    }
  }

  // 2. 尝试从 PC 端目录匹配
  for (const path in modules) {
    const dir = path.split('views/')[1].split('.vue')[0]
    if (dir === `pc/${view}`) {
      return () => modules[path]()
    }
  }

  // 3. 兜底逻辑：如果数据库返回的路径已经包含了 pc/ 或 mobile/
  for (const path in modules) {
    const dir = path.split('views/')[1].split('.vue')[0]
    if (dir === view) {
      res = () => modules[path]()
    }
  }
  return res
}

export default usePermissionStore
