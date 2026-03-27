import auth from '@/plugins/auth'
import router, { constantRoutes, dynamicRoutes } from '@/router'
import { getRouters, getAdminRouters, getDevRouters, getUserRouters, getGuestRouters } from '@/api/menu'
import Layout from '@/layout/index'
import ParentView from '@/components/ParentView'
import InnerLink from '@/layout/components/InnerLink'

import { isHttp } from '@/utils/validate'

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
      dynamicRouteNames: [] // 记录动态添加的路由名称，用于清理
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
        this.terminalType = localStorage.getItem('last-work-type') || 'admin'
        localStorage.setItem('terminal-type', this.terminalType)
        this.clearDynamicRoutes()
      },
      generateRoutes(type) {
        return new Promise(resolve => {
          // 如果传入了 type 则更新，否则使用先前的 terminalType
          const terminal = type || this.terminalType;
          if (type) {
            this.setTerminalType(terminal);
          }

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

            // 清理旧的动态路由
            this.clearDynamicRoutes()

            if (terminal === 'user' || terminal === 'portal') {
              // 提取叶子路由：递归跳过 Layout/ParentView 包装层，只提取真正的功能页面
              // 这样用户端/门户端 Layout 内的 router-view 只渲染纯功能内容，不会出现双重框架
              const extractLeafRoutes = (routes, parentPath = '') => {
                const leaves = []
                routes.forEach(route => {
                  // 计算当前绝对路径
                  const absPath = route.path.startsWith('/')
                    ? route.path
                    : (parentPath + '/' + route.path).replace(/\/+/g, '/')

                  if (route.children && route.children.length) {
                    // 中间节点（Layout/ParentView）：递归提取子节点
                    leaves.push(...extractLeafRoutes(route.children, absPath))
                  } else {
                    // 叶子节点（真正的功能组件）：转为相对路径后注册
                    leaves.push({
                      ...route,
                      path: absPath.replace(/^\//, '') // 去掉前导 /，成为相对子路径
                    })
                  }
                })
                return leaves
              }

              const flatChildren = extractLeafRoutes(rewriteRoutes)
              const layoutPath = '/' + (terminal === 'user' ? 'user-mode' : 'portal')
              const layoutName = terminal === 'user' ? 'UserModeLayout' : 'PortalLayout'
              
              const modeLayout = {
                path: layoutPath,
                component: loadView(terminal === 'user' ? 'user' : 'portal'),
                name: layoutName,
                children: flatChildren
              }

              // 注册并追踪路由，以便切换端时清理
              router.addRoute(modeLayout)
              this.dynamicRouteNames.push(layoutName)

              rewriteRoutes = [modeLayout]
            } else {
              // 管理端和开发端：直接将路由注册到根或 Layout 下
              rewriteRoutes.forEach(route => {
                if (!isHttp(route.path)) {
                  router.addRoute(route)
                  if (route.name) {
                    this.dynamicRouteNames.push(route.name)
                  }
                }
              })
            }

            const defaultRoutes = filterAsyncRouter(defaultData)
            const asyncRoutes = filterDynamicRoutes(dynamicRoutes)
            asyncRoutes.forEach(route => {
              router.addRoute(route)
              if (route.name) {
                this.dynamicRouteNames.push(route.name)
              }
            })

            this.setRoutes(rewriteRoutes)
            this.setSidebarRouters(constantRoutes.concat(sidebarRoutes))
            this.setDefaultRoutes(sidebarRoutes)
            this.setTopbarRoutes(defaultRoutes)
            resolve(rewriteRoutes)
          })
        })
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
    // 关键修复：在用户模式（嵌套路由）下，不要手动拼接父路径，否则会导致路径翻倍（如 /flow/flow/xxx）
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
  for (const path in modules) {
    const dir = path.split('views/')[1].split('.vue')[0]
    if (dir === view) {
      res = () => modules[path]()
    }
  }
  return res
}

export default usePermissionStore
