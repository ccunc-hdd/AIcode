import { createWebHistory, createRouter } from 'vue-router'
/* Layout */
import Layout from '@/layout'
import { isMobile } from '@/utils/device'

// ... (Note: 路由配置项 comments remain the same)

/**
 * Note: 路由配置项
 *
 * hidden: true                     // 当设置 true 的时候该路由不会再侧边栏出现 如401，login等页面，或者如一些编辑页面/edit/1
 * alwaysShow: true                 // 当你一个路由下面的 children 声明的路由大于1个时，自动会变成嵌套的模式--如组件页面
 *                                  // 只有一个时，会将那个子路由当做根路由显示在侧边栏--如引导页面
 *                                  // 若你想不管路由下面的 children 声明的个数都显示你的根路由
 *                                  // 你可以设置 alwaysShow: true，这样它就会忽略之前定义的规则，一直显示根路由
 * redirect: noRedirect             // 当设置 noRedirect 的时候该路由在面包屑导航中不可被点击
 * name:'router-name'               // 设定路由的名字，一定要填写不然使用<keep-alive>时会出现各种问题
 * query: '{"id": 1, "name": "ry"}' // 访问路由的默认传递参数
 * roles: ['admin', 'common']       // 访问路由的角色权限
 * permissions: ['a:a:a', 'b:b:b']  // 访问路由的菜单权限
 * meta : {
    noCache: true                   // 如果设置为true，则不会被 <keep-alive> 缓存(默认 false)
    title: 'title'                  // 设置该路由在侧边栏和面包屑中展示的名字
    icon: 'svg-name'                // 设置该路由的图标，对应路径src/assets/icons/svg
    breadcrumb: false               // 如果设置为false，则不会在breadcrumb面包屑中显示
    activeMenu: '/system/user'      // 当路由设置了该属性，则会高亮相对应的侧边栏。
  }
 */

// 公共路由 (基础定义)
const baseConstantRoutes = [
  {
    path: '/redirect',
    component: Layout,
    hidden: true,
    children: [
      {
        path: '/redirect/:path(.*)',
        component: () => import('@/views/pc/redirect/index.vue')
      }
    ]
  },
  {
    path: '/login',
    component: () => import('@/views/pc/login'),
    hidden: true
  },
  {
    path: '/register',
    component: () => import('@/views/pc/register'),
    hidden: true
  },
  {
    path: '/columns',
    component: Layout,
    hidden: true,
    children: [
      {
        path: 'model/column/:id(\\d+)',
        component: () => import('@/views/pc/lowCode/model/column.vue'),
        name: 'ModelColumn',
        meta: { title: '模型字段', activeMenu: '/lowCode/model' }
      }
    ]
  },
  {
    path: '/',
    component: Layout,
    hidden: true,
    redirect: '/index',
    children: [
      {
        path: 'index',
        component: () => import('@/views/pc/index'),
        name: 'Index',
        meta: { title: '首页', icon: 'dashboard', affix: true }
      }
    ]
  },
  {
    path: '/user',
    component: Layout,
    hidden: true,
    redirect: 'noredirect',
    children: [
      {
        path: 'profile',
        component: () => import('@/views/pc/system/user/profile/index'),
        name: 'Profile',
        meta: { title: '个人中心', icon: 'user' }
      }
    ]
  },
  {
    path: '/portal',
    component: () => import('@/views/pc/portal'),
    name: 'PortalLayout',
    hidden: true,
    children: []
  },
  {
    path: '/system/library/preview',
    component: () => import('@/views/pc/system/library/preview'),
    hidden: true,
    meta: { title: '文件预览' }
  },
  {
    path: '/lowCode/preview/viewer',
    component: () => import('@/views/pc/lowCode/preview/index'),
    hidden: true,
    meta: { title: '文件预览界面' }
  }
]

// 404 路由（需动态添加在最后，避免干扰 /app/ 别名匹配）
export const NotFoundRoute = {
  path: "/:pathMatch(.*)*",
  name: '404',
  component: () => import('@/views/pc/error/404'),
  hidden: true
}

// 动态路由 (基础定义)
const baseDynamicRoutes = [
  {
    path: '/system/user-auth',
    component: Layout,
    hidden: true,
    permissions: ['system:user:edit'],
    children: [
      {
        path: 'role/:id(\\d+)',
        component: () => import('@/views/pc/system/user/authRole'),
        name: 'AuthRole',
        meta: { title: '分配角色', activeMenu: '/system/user' }
      }
    ]
  },
  {
    path: '/system/role-auth',
    component: Layout,
    hidden: true,
    permissions: ['system:role:edit'],
    children: [
      {
        path: 'user/:id(\\d+)',
        component: () => import('@/views/pc/system/role/authUser'),
        name: 'AuthUser',
        meta: { title: '分配用户', activeMenu: '/system/role' }
      }
    ]
  },
  {
    path: '/system/dict-data',
    component: Layout,
    hidden: true,
    permissions: ['system:dict:list'],
    children: [
      {
        path: 'index/:id(\\d+)',
        component: () => import('@/views/pc/system/dict/data'),
        name: 'Data',
        meta: { title: '字典数据', activeMenu: '/system/dict' }
      }
    ]
  },
  {
    path: '/monitor/job-log',
    component: Layout,
    hidden: true,
    permissions: ['monitor:job:list'],
    children: [
      {
        path: 'index/:id(\\d+)',
        component: () => import('@/views/pc/monitor/job/log'),
        name: 'JobLog',
        meta: { title: '调度日志', activeMenu: '/monitor/job' }
      }
    ]
  },
  {
    path: '/flow/flow-design',
    component: Layout,
    hidden: true,
    permissions: ['flow:definition:design'],
    children: [
      {
        path: 'index/:id(\\d+)',
        component: () => import('@/views/pc/flow/definition/warm-flow'),
        name: 'WarmFlow',
        meta: { title: '流程设计', activeMenu: '/flow/definition' }
      }
    ]
  },
  {
    path: '/done/done-list',
    component: Layout,
    hidden: true,
    permissions: ['flow:execute:doneList'],
    children: [
      {
        path: 'index/:id(\\d+)',
        component: () => import('@/views/pc/flow/task/done/doneList'),
        name: 'DoneList',
        meta: { title: '流程历史记录', activeMenu: '/flow/task/done' }
      }
    ]
  },
  {
    path: '/ai',
    component: Layout,
    hidden: true,
    permissions: ['ai:assist:query'], // 必须有权限标识才能通过 filterDynamicRoutes
    children: [
      {
        path: 'assist',
        component: () => import('@/views/pc/ai/assist/index'),
        name: 'Assist',
        meta: { title: 'AI助手', activeMenu: '/ai/assist' }
      },
      {
        path: 'write/:id',
        component: () => import('@/views/pc/ai/write/index'),
        name: 'Write',
        meta: { title: '代码编写', activeMenu: '/ai/assist' }
      },
      {
        path: 'requirementAnalysis/:id',
        component: () => import('@/views/pc/ai/requirementAnalysis/index'),
        name: 'RequirementAnalysis',
        meta: { title: '需求分析', activeMenu: '/ai/assist' }
      }
    ]
  },
  {
    path: '/system/categoryTree',
    component: Layout,
    hidden: true,
    permissions: ['system:categoryTree:edit'],
    children: [
      {
        path: 'edit/:id',
        component: () => import('@/views/pc/system/categoryTree/edit.vue'),
        name: 'CategoryTreeEdit',
        meta: { title: '修改分类树', activeMenu: '/system/categoryTree' }
      },
      {
        path: 'edit',
        component: () => import('@/views/pc/system/categoryTree/edit.vue'),
        name: 'CategoryTreeEdit',
        meta: { title: '新增分类树', activeMenu: '/system/categoryTree' }
      }
    ]
  },
  {
    path: '/lowCode/subsystem',
    component: Layout,
    hidden: true,
    permissions: ['ai:assist:edit'],
    children: [
      {
        path: 'detail',
        component: () => import('@/views/pc/lowCode/subsystem/detail.vue'),
        name: 'SubsystemDetail',
        meta: { title: '子系统详情', activeMenu: '/ai/assist' }
      }
    ]
  },
  {
    path: '/lowCode/model',
    component: Layout,
    hidden: true,
    permissions: ['lowCode:model:edit'],
    children: [
      {
        path: 'edit/:id',
        component: () => import('@/views/pc/lowCode/model/edit.vue'),
        name: 'ModelTableEdit',
        meta: { title: '修改模型', activeMenu: '/lowCode/model' }
      },
      {
        path: 'edit',
        component: () => import('@/views/pc/lowCode/model/edit.vue'),
        name: 'ModelTableEdit',
        meta: { title: '新增模型', activeMenu: '/lowCode/model' }
      }
    ]
  }
]

/**
 * 为一组路由自动生成 /app/:appKey 前缀别名（alias）
 * appId: 如果传入了具体的 appId，则生成字面量别名，否则生成通配符别名
 */
export function addAppKeyAlias(routes, parentPath = '', appId = null) {
  const noPrefixPaths = new Set(['/401', '/:pathMatch(.*)*'])

  return routes.map(route => {
    if (noPrefixPaths.has(route.path)) return route

    const aliased = { ...route }

    // 计算当前路由的正规化绝对路径（不含 App 前缀）
    let fullPath = route.path
    if (!fullPath.startsWith('/')) {
      fullPath = (parentPath + '/' + fullPath).replace(/\/+/g, '/')
    }

    // 针对根路由、绝对路由或合并后的全路径，添加子应用前缀作为别名
    // 优先级优化：如果有具体的 appId，使用字面量别名以提高匹配权重
    const appPrefix = appId ? `/app/${appId}` : '/app/:appKey'
    
    // 特殊处理根路径：/app/:appKey (不带后缀斜杠)
    const normalizedFullPath = fullPath === '/' ? '' : fullPath
    const aliasPath = appPrefix + normalizedFullPath

    // alias 可以是数组，与原有 alias 合并
    const existingAlias = Array.isArray(aliased.alias)
      ? aliased.alias
      : aliased.alias
        ? [aliased.alias]
        : []
    
    // 避免重复添加相同的别名
    if (!existingAlias.includes(aliasPath)) {
      aliased.alias = [...existingAlias, aliasPath]
    }

    // 递归处理子路由，将当前全路径作为父路径传递
    if (aliased.children && aliased.children.length) {
      aliased.children = addAppKeyAlias(aliased.children, fullPath, appId)
    }

    // 处理重定向路径：如果是内部路径且带有 appId 上下文，则自动补全前缀
    if (aliased.redirect && typeof aliased.redirect === 'string' && aliased.redirect.startsWith('/') && appId) {
      if (!aliased.redirect.startsWith('/app/')) {
        aliased.redirect = `/app/${appId}${aliased.redirect}`
      }
    }

    return aliased
  })
}

// 移动端视图映射表 (路径 -> 移动端组件)
const mobileViewMap = {
  '/login': () => import('@/views/mobile/login.vue'),
  '/index': () => import('@/views/mobile/index.vue'),
  // 可以在此处继续添加移动端视图映射
}

/**
 * 根据设备类型调整路由配置
 */
export function adjustRoutesForDevice(routes) {
  if (!isMobile()) return routes;

  const result = [];
  routes.forEach(route => {
    // 基础变更：如果使用了 Layout 且在移动端，切换为 MobileLayout (包含底部导航栏)
    const newRoute = { ...route };
    if (newRoute.component === Layout) {
      newRoute.component = () => import('@/layout/MobileLayout.vue');
    }

    // 移动端全屏处理：如果访问 / 或 /index，确保它们在 MobileLayout 下渲染
    if (newRoute.path === '/' && newRoute.children && newRoute.children.some(c => c.path === 'index')) {
      const indexMobile = mobileViewMap['/index'];
      if (indexMobile) {
        result.push({
          path: '/',
          component: () => import('@/layout/MobileLayout.vue'),
          name: 'MobileRoot',
          redirect: '/index',
          children: [
            {
              path: 'index',
              component: indexMobile,
              name: 'MobileIndex',
              meta: { title: '首页' }
            }
          ]
        });
        return; // 跳过原本的 / 路由处理
      }
    }

    const mobileComponent = mobileViewMap[newRoute.path];
    if (mobileComponent) {
      newRoute.component = mobileComponent;
    }

    if (newRoute.children && newRoute.children.length) {
      newRoute.children = newRoute.children.map(child => {
        const fullPath = (newRoute.path + '/' + child.path).replace(/\/+/g, '/');
        const childMobileComponent = mobileViewMap[fullPath];
        if (childMobileComponent) {
          return { ...child, component: childMobileComponent };
        }
        return child;
      });
    }
    result.push(newRoute);
  });
  return result;
}

// 最终导出的路由（已根据设备调整）
export const constantRoutes = adjustRoutesForDevice(baseConstantRoutes);
export const dynamicRoutes = adjustRoutesForDevice(baseDynamicRoutes);

const router = createRouter({
  history: createWebHistory(),
  // 移除初始化时的通配符别名，避免 Vue Router 4 参数不匹配警告。
  // 刷新时的匹配将由 permission.js 拦截 404 后动态生成字面量别名来处理。
  routes: constantRoutes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) {
      return savedPosition
    }
    return { top: 0 }
  },
})

// 路由动态分发逻辑
router.beforeEach((to, from, next) => {
  if (isMobile()) {
    // 如果是移动端且访问的是 PC 的特定布局可能需要重定向
    // 这里可以根据业务需求进一步扩展
    console.log('Mobile device detected, routing to:', to.path);
  }
  next();
});

export default router
