import { createWebHistory, createRouter } from 'vue-router'
/* Layout */
import Layout from '@/layout'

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

// 公共路由
export const constantRoutes = [
  {
    path: '/redirect',
    component: Layout,
    hidden: true,
    children: [
      {
        path: '/redirect/:path(.*)',
        component: () => import('@/views/redirect/index.vue')
      }
    ]
  },
  {
    path: '/login',
    component: () => import('@/views/login'),
    hidden: true
  },
  {
    path: '/register',
    component: () => import('@/views/register'),
    hidden: true
  },
  {
    path: "/:pathMatch(.*)*",
    component: () => import('@/views/error/404'),
    hidden: true
  },
  {
    path: '/401',
    component: () => import('@/views/error/401'),
    hidden: true
  },
  {
    path: '',
    component: Layout,
    redirect: '/index',
    children: [
      {
        path: '/index',
        component: () => import('@/views/index'),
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
        path: 'profile/:activeTab?',
        component: () => import('@/views/system/user/profile/index'),
        name: 'Profile',
        meta: { title: '个人中心', icon: 'user' }
      }
    ]
  },
  {
    path: '/ai/subsystem',
    component: Layout,
    hidden: true,
    children: [
      {
        path: '',
        component: () => import('@/views/lowCode/subsystem/detail.vue'),
        name: 'AiSubsystemDetail',
        meta: { title: '子系统需求分析', activeMenu: '/lowCode/subsystem' }
      }
    ]
  },
  {
    path: '/ai',
    component: Layout,
    hidden: true,
    children: [
      {
        path: 'assist',
        component: () => import('@/views/ai/assist/index.vue'),
        name: 'AiAssist',
        meta: { title: 'AI 助理', icon: 'user' }
      },
      {
        path: 'requirementAnalysis',
        component: () => import('@/views/ai/requirementAnalysis/index.vue'),
        name: 'RequirementAnalysis',
        meta: { title: '需求分析', activeMenu: '/ai/assist' }
      },
      {
        path: 'write/:id(\\d+)',
        component: () => import('@/views/ai/write/index.vue'),
        name: 'AiWritePage',
        meta: { title: '页面编写', activeMenu: '/ai/assist' }
      }
    ]
  },
  {
    path: '/lc',
    component: Layout,
    hidden: true,
    children: [
      {
        path: ':pagePath(.*)',
        component: () => import('@/views/lowCode/render/index.vue'),
        name: 'LowCodeRender',
        meta: { title: '视图渲染' }
      }
    ]
  },
  {
    path: '/system/library',
    component: Layout,
    hidden: true,
    children: [
      {
        path: 'index',
        component: () => import('@/views/system/library/index.vue'),
        name: 'FileLibrary',
        meta: { title: '云文件库', icon: 'folder' }
      }
    ]
  },
  {
    path: '/system/library/preview',
    component: () => import('@/views/system/library/preview.vue'),
    hidden: true,
    meta: { title: '文件预览' }
  },
  {
    path: '/lowCode/file/preview',
    component: () => import('@/views/lowCode/preview/index.vue'),
    hidden: true,
    meta: { title: '低代码文件预览' }
  },
  {
    path: '/dev',
    component: Layout,
    hidden: true,
    children: [
      {
        path: '',
        component: () => import('@/views/dev'),
        name: 'Dev',
        meta: { title: '开发端首页', icon: 'code', affix: false }
      }
    ]
  },
  {
    path: '/user-mode',
    component: () => import('@/views/user'),
    hidden: true,
    name: 'UserHome',
    meta: { title: '用户中心', icon: 'user' }
  },
  {
    path: '/dynamic',
    component: Layout,
    hidden: true,
    children: [
      {
        path: ':path(.*)',
        component: () => import('@/views/lowCode/dynamicPage/renderer.vue'),
        name: 'DynamicPageRenderer',
        meta: { title: '页面预览' }
      }
    ]
  },
  {
    path: '/system/categoryTree',
    component: Layout,
    hidden: true,
    children: [
      {
        path: 'edit/:id(\\d+)?',
        component: () => import('@/views/system/categoryTree/edit.vue'),
        name: 'CategoryTreeEdit',
        meta: { title: '编辑类别', activeMenu: '/system/categoryTree' }
      }
    ]
  },
  {
    path: '/lowCode/model',
    component: Layout,
    hidden: true,
    children: [
      {
        path: 'edit/:id(\\d+)?',
        component: () => import('@/views/lowCode/model/edit.vue'),
        name: 'ModelTableEdit',
        meta: { title: '编辑模型', activeMenu: '/lowCode/model/edit' }
      }
    ]
  },
]

// 动态路由，基于用户权限动态去加载
export const dynamicRoutes = [
  {
    path: '/system/user-auth',
    component: Layout,
    hidden: true,
    permissions: ['system:user:edit'],
    children: [
      {
        path: 'role/:userId(\\d+)',
        component: () => import('@/views/system/user/authRole'),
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
        path: 'user/:roleId(\\d+)',
        component: () => import('@/views/system/role/authUser'),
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
        path: 'index/:dictId(\\d+)',
        component: () => import('@/views/system/dict/data'),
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
        path: 'index/:jobId(\\d+)',
        component: () => import('@/views/monitor/job/log'),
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
        component: () => import('@/views/flow/definition/warm-flow'),
        name: 'flowDesign',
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
        path: 'index/:instanceId(\\d+)',
        component: () => import('@/views/flow/task/done/doneList'),
        name: 'DoneList',
        meta: { title: '流程历史记录', activeMenu: '/flow/task/done' }
      }
    ]
  },

  {
    path: '/low-code',
    hidden: true,
    permissions: ['lowcode:design:design'],
    children: [
      {
        path: 'design/:id(\\d+)',
        component: () => import('@/views/lowCode/design'),
        name: 'pageDesign',
        meta: { title: '设计页面', activeMenu: '/lowCode' }
      },
      {
        path: 'design-form/:id(\\d+)',
        component: () => import('@/views/lowCode/design'),
        name: 'formDesign',
        meta: { title: '设计表单', activeMenu: '/lowCode' }
      }
    ]
  },
  {
    path: '/columns',
    component: Layout,
    hidden: true,
    permissions: ['lowcode:column:query'],
    children: [
      {
        path: 'model/column/:tableId(\\d+)',
        component: () => import('@/views/lowCode/model/column'),
        name: 'modelColumn',
        meta: { title: '模型字段', activeMenu: '/lowCode/model' }
      }
    ]
  },
]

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

export default router
