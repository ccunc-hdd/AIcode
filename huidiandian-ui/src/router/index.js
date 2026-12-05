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
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
    hidden: true,
    children: [
      {
        path: '/redirect/:path(.*)',
        component: () => import('@/views/pc/redirect/index.vue')
      }
    ]
  },
  {
    path: '/system/graph-demo',
    component: () => import('@/views/pc/system/graphDemo/index.vue'),
    hidden: true
  },
  {
    path: '/login',
    component: () => isMobile() ? import('@/views/mobile/login.vue') : import('@/views/pc/login'),
    hidden: true
  },
  {
    path: '/app/:appKey/login',
    component: () => isMobile() ? import('@/views/mobile/login.vue') : import('@/views/pc/login'),
    hidden: true
  },
  {
    path: '/register',
    component: () => import('@/views/pc/register'),
    hidden: true
  },
  {
    path: '/app/:appKey/register',
    component: () => import('@/views/pc/register'),
    hidden: true
  },
  {
    path: '/columns',
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
    hidden: true,
    children: [
      {
        path: 'model/column/:id(\\d+)',
        component: () => import('@/views/pc/lowCode/model/column.vue'),
        name: 'ModelColumn',
        meta: { title: '模型字段', activeMenu: '/lowCode/model' }
      },
      {
        path: 'model/visualColumn/:id(\\d+)',
        component: () => import('@/views/pc/lowCode/model/visualColumn.vue'),
        name: 'VisualColumn',
        meta: { title: '可视化字段维护', activeMenu: '/lowCode/model' }
      }
    ]
  },
  {
    path: '/',
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : import('@/layout/index.vue'),
    name: 'Root',
    hidden: true,
    redirect: '/index',
    children: [
      {
        path: 'index',
        component: () => isMobile() ? import('@/views/mobile/index.vue') : import('@/views/pc/index'),
        name: 'Index',
        meta: { title: '首页', icon: 'dashboard', affix: true }
      }
    ]
  },
  {
    path: '/user',
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : import('@/layout/index.vue'),
    hidden: true,
    redirect: 'noredirect',
    children: [
      {
        path: 'profile',
        component: () => isMobile() ? import('@/views/mobile/system/user/profile/index.vue') : import('@/views/pc/system/user/profile/index'),
        name: 'Profile',
        meta: { title: '个人中心', icon: 'user' }
      }
    ]
  },
  {
    path: '/portal',
    component: () => isMobile() ? import('@/views/mobile/portal.vue') : import('@/views/pc/portal'),
    name: 'PortalLayout',
    hidden: true,
    children: [
      {
        // 多站点首页：/portal/site/{siteCode}，页面由门户壳 portal.vue 按站点编码加载站点头部/底部/首页模板
        path: 'site/:siteCode',
        name: 'PortalSiteHome',
        meta: { title: '站点首页' }
      }
    ]
  },
  {
    path: '/dev',
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
    hidden: true,
    redirect: '/dev/index',
    children: [
      {
        path: 'index',
        component: () => import('@/views/pc/dev'),
        name: 'StaticDevIndex',
        meta: { title: '开发中心', icon: 'dashboard', affix: true }
      }
    ]
  },
  {
    path: '/visualization',
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
    hidden: true,
    children: [
      {
        path: 'list',
        component: () => import('@/views/pc/visualization/list/index.vue'),
        name: 'VisualizationPageList',
        meta: { title: '可视化页面管理', icon: 'list' }
      }
    ]
  },
  {
    path: '/visualization/design',
    component: () => import('@/views/pc/visualization/design/index.vue'),
    hidden: true,
    name: 'VisualizationDesign',
    meta: { title: '可视化页面设计器' }
  },
  {
    path: '/visualization/preview',
    component: () => import('@/views/pc/visualization/preview/AllComponentsPreview.vue'),
    hidden: true,
    name: 'AllComponentsVisualizationPreview',
    meta: { title: '全景可视化组件矩阵效果预览', isGuest: true }
  },
  {
    path: '/modules/visualization/design.html',
    component: () => import('@/views/pc/visualization/design/index.vue'),
    hidden: true,
    name: 'VisualizationDesignLegacyHtml',
    meta: { title: '可视化页面设计器' }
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
  },
  {
    path: '/lowCode/model',
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
    hidden: true,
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
        name: 'ModelTableAdd',
        meta: { title: '新增模型', activeMenu: '/lowCode/model' }
      }
    ]
  },
  {
    path: '/error/404',
    name: '404',
    component: () => import('@/views/pc/error/404'),
    hidden: true
  }
]

// 404 兜底路由（需动态添加在最后，避免干扰 /app/ 别名匹配；name 由上方静态路由承载）
export const NotFoundRoute = {
  path: "/:pathMatch(.*)*",
  component: () => import('@/views/pc/error/404'),
  hidden: true
}

// 动态路由 (基础定义)
const baseDynamicRoutes = [
  {
    path: '/system/user-auth',
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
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
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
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
    path: '/system/role-portal',
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
    hidden: true,
    permissions: ['system:role:edit'],
    children: [
      {
        path: 'config/:roleId(\\d+)',
        component: () => import('@/views/pc/system/role/workPortal'),
        name: 'RoleWorkPortal',
        meta: { title: '角色工作门户', activeMenu: '/system/role' }
      }
    ]
  },
  {
    path: '/system/dict-data',
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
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
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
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
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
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
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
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
    path: '/flow/assign',
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
    hidden: true,
    permissions: ['flow:assign:list'],
    children: [
      {
        path: 'index/:id(\\d+)',
        component: () => import('@/views/pc/flow/assign/index'),
        name: 'FlowAssign',
        meta: { title: '办理人设置', activeMenu: '/flow/definition' }
      }
    ]
  },
  {
    path: '/thirdParty',
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
    hidden: true,
    permissions: ['ai:assist:query'],
    children: [
      {
        path: 'assist',
        component: () => import('@/views/pc/thirdParty/assist/index'),
        name: 'ThirdPartyAssist',
        meta: { title: 'AI辅助', icon: 'chat' }
      },
      {
        path: 'kg',
        component: () => import('@/views/pc/thirdParty/kg/index'),
        name: 'ThirdPartyKg',
        meta: { title: '知识图谱', icon: 'share' }
      },
      {
        path: 'dh',
        component: () => import('@/views/pc/thirdParty/dh/index'),
        name: 'ThirdPartyDh',
        meta: { title: '数字教员', icon: 'avatar' }
      },
      {
        path: 'task',
        component: () => import('@/views/pc/thirdParty/task/index'),
        name: 'ThirdPartyTask',
        meta: { title: '任务中心', icon: 'list' }
      }
    ]
  },
  {
    path: '/ai',
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
    hidden: true,
    permissions: ['ai:assist:query'], // 必须有权限标识才能通过 filterDynamicRoutes
    children: [
      {
        path: 'assist',
        // 静态路由的注册与匹配优先级均高于菜单动态路由，此处必须同样做设备判定，
        // 否则手机端会被这里的 PC 组件抢先匹配，导致 views/mobile/ai/assist 的手机版页面失效
        component: () => isMobile()
          ? import('@/views/mobile/ai/assist/index.vue')
          : import('@/views/pc/ai/assist/index'),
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
        path: 'requirementAnalysis',
        // 同上：静态路由优先于菜单动态路由，需在此做设备判定
        component: () => isMobile()
          ? import('@/views/mobile/ai/requirementAnalysis/index.vue')
          : import('@/views/pc/ai/requirementAnalysis/index'),
        name: 'RequirementAnalysis',
        meta: { title: '需求分析', activeMenu: '/ai/assist' }
      },
      // 智能体详细设计页（不在菜单中，静态路由注册）
      {
        path: 'agent/design/:agentId',
        component: () => import('@/views/pc/ai/agent/design.vue'),
        name: 'AgentDesign',
        meta: { title: '智能体详细设计', activeMenu: '/agent' }
      },
      // 智能体构建部署页
      {
        path: 'agent/build/:agentId',
        component: () => import('@/views/pc/ai/agent/build.vue'),
        name: 'AgentBuild',
        meta: { title: '智能体构建部署', activeMenu: '/agent' }
      },
      {
        path: 'agent/monitor',
        component: () => import('@/views/pc/ai/agent/monitor.vue'),
        name: 'AgentMonitor',
        meta: { title: '智能体监测', activeMenu: '/agent' }
      }
    ]
  },
  {
    path: '/system/categoryTree',
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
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
        name: 'CategoryTreeAdd',
        meta: { title: '新增分类树', activeMenu: '/system/categoryTree' }
      }
    ]
  },
  {
    path: '/lowCode/subsystem',
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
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
    path: '/lowCode/suite',
    component: () => isMobile() ? import('@/layout/MobileLayout.vue') : Promise.resolve(Layout),
    hidden: true,
    permissions: ['lowcode:suite:market'],
    children: [
      {
        path: 'market/detail',
        component: () => isMobile()
          ? import('@/views/mobile/lowCode/suite/market/detail.vue')
          : import('@/views/pc/lowCode/suite/market/detail.vue'),
        name: 'SuiteMarketDetail',
        meta: { title: '套件详情', activeMenu: '/lowCode/suite/market' }
      }
    ]
  }
]

// 常量抽取
export const constantRoutes = baseConstantRoutes;
export const dynamicRoutes = baseDynamicRoutes;

const router = createRouter({
  history: createWebHistory(),
  routes: constantRoutes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) {
      return savedPosition
    }
    return { top: 0 }
  },
})

// 捕获异步组件加载失败（如 ChunkLoadError / Failed to fetch dynamically imported module）
router.onError((error, to) => {
  console.error('[Router Error]', error)
  const pattern = /Failed to fetch dynamically imported module|Loading chunk \d+ failed|error loading/i
  const isChunkLoadFailed = pattern.test(error.message || error.stack || '')
  if (isChunkLoadFailed) {
    console.warn('[Router Error] 检测到页面资源加载失败（通常由于前端部署更新或网络波动导致）。正在为您自动刷新页面以加载最新版本...')
    window.location.reload()
  }
})

export default router


