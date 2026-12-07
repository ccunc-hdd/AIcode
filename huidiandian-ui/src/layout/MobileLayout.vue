<template>
  <div class="mobile-layout">
    <div class="mobile-main" :class="{ 'no-tabbar': !isTabbarVisible }">
      <router-view v-slot="{ Component, route }">
        <transition name="fade-transform">
          <keep-alive :include="filterCachedViews">
            <component v-if="Component" :is="Component" :key="route.fullPath" />
          </keep-alive>
        </transition>
      </router-view>
      <AgentEntryButton
        v-if="agentEntryPageId || agentEntryPageCode"
        :page-id="agentEntryPageId"
        :page-code="agentEntryPageCode"
      />
    </div>

    <!-- Global Mobile Tabbar（应用级自定义：sys_config 的 sys.mobile.tabbar）
         先渲染内置 4 项，配置返回后替换；未配置时保持内置项，其他应用零影响 -->
    <van-tabbar 
      v-show="isTabbarVisible"
      v-model="activeTab" 
      class="custom-tabbar" 
      active-color="#3B82F6" 
      inactive-color="#94A3B8"
      @change="handleTabChange"
    >
      <van-tabbar-item v-for="item in visibleTabbarItems" :key="item.name" :name="item.name">
        <template #icon>
          <svg-icon v-if="item.iconType === 'svg'" :icon-class="item.icon || 'list'" class="tab-icon-svg" />
          <van-icon v-else :name="item.icon || 'apps-o'" />
        </template>
        {{ item.label || item.name }}
      </van-tabbar-item>
    </van-tabbar>

    <!-- 左侧菜单树抽屉 -->
    <van-popup
      v-model:show="showMenuTree"
      position="left"
      :style="{ width: '76%', height: '100%' }"
      class="menu-tree-popup"
    >
      <div class="menu-tree-panel">
        <div class="menu-tree-header">
          <h3>功能导航</h3>
          <van-icon name="cross" @click="showMenuTree = false" />
        </div>
        <div class="menu-tree-body">
          <MobileMenuTree :nodes="menuTree" @select="handleMenuSelect" />
          <div v-if="menuTree.length === 0" class="menu-tree-empty">暂无可访问的菜单</div>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, watch, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import useTagsViewStore from '@/store/modules/tagsView'
import useUserStore from '@/store/modules/user'
import useAppStore from '@/store/modules/app'
import usePermissionStore from '@/store/modules/permission'
import MobileMenuTree from '@/views/mobile/components/MobileMenuTree.vue'
import { getAppPath } from '@/utils/huidiandian'
import { TerminalType } from '@/utils/routeContext'
import { showConfirmDialog } from 'vant'
import AgentEntryButton from '@/components/AgentEntryButton/index.vue'
import { resolveAgentEntryPageCode } from '@/utils/agentEntry'

const route = useRoute()
const agentEntryPageCode = computed(() => resolveAgentEntryPageCode(route))
const agentEntryPageId = computed(() => route.meta?.pageId || null)
const router = useRouter()
const tagsViewStore = useTagsViewStore()
const userStore = useUserStore()
const appStore = useAppStore()
const permissionStore = usePermissionStore()

// 过滤和处理子应用的缓存组件名称。由于子应用的路由 name 在 permission.js 中会被增加前缀：`app_${appKey}_${route.name}`
// 而 Vue 组件定义（如 .vue SFC）的组件 `name` 仍为原本的原始名，导致 keep-alive 因不匹配无法进行缓存。
// 这里通过计算属性，动态把子应用路由包含的原始组件名也推入到 keep-alive 的 include 列表中，以支持组件的缓存。
const filterCachedViews = computed(() => {
  const views = tagsViewStore.cachedViews
  const result = [...views]
  views.forEach(name => {
    if (name && name.startsWith('app_')) {
      let originalName = null
      if (appStore.appKey) {
        const prefix = `app_${appStore.appKey}_`
        if (name.startsWith(prefix)) {
          originalName = name.substring(prefix.length)
        }
      }
      // 兜底正则提取：/app_${appKey}_${originalName}/
      if (!originalName) {
        const match = name.match(/^app_[^_]+_(.*)$/)
        if (match && match[1]) {
          originalName = match[1]
        }
      }
      if (originalName && !result.includes(originalName)) {
        result.push(originalName)
      }
    }
  })
  if (!result.includes('DynamicPageRenderer')) {
    result.push('DynamicPageRenderer')
  }
  return result
})

const activeTab = ref('/index')

// 只有特定的主页面才显示 Tabbar，或者根据用户要求“一直都有”
// 如果是“一直都有”，则保留下面这个一直返回 true 的计算属性
const isTabbarVisible = computed(() => {
  const inIframe = typeof window !== 'undefined' && window.self !== window.top
  if (route.query.noLayout === '1' || inIframe) return false

  // 排除登录注册等基础页面
  const excludePaths = ['/login', '/register', '/404', '/401']
  return !excludePaths.some(p => route.path.includes(p))
})

// ===== 底部 Tabbar：应用级自定义（sys_config: sys.mobile.tabbar） =====
// 条目格式 { name, label, icon, iconType?, terminals? }
//   name      路由路径；特殊值 menu（打开菜单抽屉）/ logout（退出登录）
//   iconType  省略按 Vant 内置图标渲染，'svg' 表示使用项目 svg-icon 图标集
//   terminals 限定生效终端（admin/user/portal/dev），省略表示全部终端
// 未配置时保持内置 4 项，其他应用零影响
const DEFAULT_TABBAR_ITEMS = [
  { name: 'menu', label: '菜单', icon: 'list', iconType: 'svg' },
  { name: '/index', label: '首页', icon: 'wap-home' },
  { name: '/user/profile', label: '我的', icon: 'manager' },
  { name: 'logout', label: '退出', icon: 'share-o' }
]
const tabbarItems = ref(DEFAULT_TABBAR_ITEMS)
const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path)

const currentTerminal = computed(() => appStore.terminal || TerminalType.ADMIN)
const visibleTabbarItems = ref([])

// 终端入口路径（/user-mode、/portal、/dev）由路由守卫按终端动态生成，不参与可达性检查
const TERMINAL_ENTRY_PATHS = ['/user-mode', '/portal', '/dev']
// 目标路由未注册（角色无该菜单权限 / 路径写错）时自动隐藏，避免点击后落到 404
const canReach = (name) => {
  if (name === 'menu' || name === 'logout') return true
  if (TERMINAL_ENTRY_PATHS.some(p => name === p || name.startsWith(p + '/'))) return true
  const resolved = router.resolve(name)
  const last = resolved.matched[resolved.matched.length - 1]
  return !!last && last.path !== '/:pathMatch(.*)*'
}

// 监听路由/终端变化，同步 Tabbar 激活状态
// 处理带 appId 的路径，提取核心路径进行匹配
const resolveActiveTab = (path) => {
  let normalizedPath = path
  if (path.includes('/app/')) {
    normalizedPath = '/' + path.split('/').slice(3).join('/')
  }
  // 匹配最接近的 Tab；未匹配到（如深层管理页面）返回空，确保下次点击能触发 change 事件
  const tabs = visibleTabbarItems.value
    .filter(item => item.name !== 'menu' && item.name !== 'logout')
    .map(item => item.name)
  return tabs.find(t => normalizedPath.startsWith(t)) || ''
}

// 按终端过滤 + 剔除不可达项
const refreshTabbar = () => {
  const term = currentTerminal.value
  visibleTabbarItems.value = tabbarItems.value
    .filter(item => {
      if (!item || !item.name) return false
      if (Array.isArray(item.terminals) && item.terminals.length > 0) {
        return item.terminals.includes(term)
      }
      return true
    })
    .filter(item => canReach(item.name))
  activeTab.value = resolveActiveTab(route.path)
}

watch([() => route.path, currentTerminal], refreshTabbar, { immediate: true })

const loadTabbar = async () => {
  try {
    const appId = sessionStorage.getItem('App-Id')
    const resp = await fetch(apiUrl('/system/config/configKey/sys.mobile.tabbar'), {
      headers: appId ? { 'X-App-Id': appId } : {}
    })
    const json = await resp.json()
    if (json.code === 200 && json.msg && json.msg !== 'false') {
      const list = JSON.parse(json.msg)
      if (Array.isArray(list) && list.length > 0) {
        tabbarItems.value = list.filter(item => item && item.name)
      }
    }
  } catch (e) {
    // 未配置或格式异常时保持内置项
  } finally {
    refreshTabbar()
  }
}

onMounted(loadTabbar)

// ===== 左侧菜单树抽屉 =====
const showMenuTree = ref(false)

// 递归构建手机端菜单树：仅保留「手机端=是」的菜单，父级标记后子级继承（与首页“全部功能”口径一致）
function buildMenuTree(routes, parentPath, parentMobile) {
  const nodes = []
  for (const route of routes) {
    if (!route || route.hidden) continue
    const mobile = parentMobile || route.meta?.isMobile === '0'
    const path = route.path?.startsWith('/')
      ? route.path
      : (parentPath + '/' + (route.path || '')).replace(/\/+/g, '/')
    const children = buildMenuTree(route.children || [], path, mobile)
    if (children.length > 0) {
      // 有子菜单的目录始终保留，作为可折叠分组
      nodes.push({ path, title: route.meta?.title || path, icon: route.meta?.icon, children })
    } else if (mobile && route.meta?.title) {
      nodes.push({ path, title: route.meta.title, icon: route.meta?.icon, children: [] })
    }
  }
  return nodes
}

const menuTree = computed(() => buildMenuTree(permissionStore.sidebarRouters || [], '', false))

const handleMenuSelect = (node) => {
  showMenuTree.value = false
  router.push(getAppPath(node.path))
}

const handleTabChange = (name) => {
  // 菜单按钮仅作为抽屉入口，不参与 Tab 切换，立即复位激活态
  if (name === 'menu') {
    showMenuTree.value = true
    activeTab.value = resolveActiveTab(route.path)
    return
  }
  if (name === 'logout') {
    handleLogout()
    return
  }
  router.push(getAppPath(name))
}

const handleLogout = () => {
  showConfirmDialog({
    title: '系统提示',
    message: '确定注销并退出系统吗？',
    confirmButtonText: '确定退出',
    cancelButtonText: '点错了',
    confirmButtonColor: '#EF4444'
  }).then(() => {
    userStore.logOut().then((appId) => {
      // 重定向到对应应用的登录页
      const loginPath = appId ? `/app/${appId}/login` : '/login'
      const contextPath = import.meta.env.VITE_APP_CONTEXT_PATH || ''
      location.href = contextPath + loginPath
    })
  }).catch(() => {
    // 取消退出时，恢复当前路由匹配的 tab
    activeTab.value = resolveActiveTab(route.path)
  })
}
</script>

<style lang="scss" scoped>
.mobile-layout {
  width: 100%;
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: constant(safe-area-inset-bottom);
  padding-bottom: env(safe-area-inset-bottom);
}

.mobile-main {
  width: 100%;
  min-height: calc(100vh - 70px);
  padding-bottom: 70px; // 为 Tabbar 留出空间
}

.mobile-main.no-tabbar {
  min-height: 100vh;
  padding-bottom: 0;
}

/* Tabbar Styling */
.custom-tabbar {
  height: 70px;
  border-top-left-radius: 24px;
  border-top-right-radius: 24px;
  box-shadow: 0 -10px 30px rgba(0, 0, 0, 0.03);
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(10px);
  
  :deep(.van-tabbar-item__icon) {
    font-size: 22px;
    margin-bottom: 4px;
  }
  :deep(.van-tabbar-item__text) {
    font-weight: 700;
    font-size: 11px;
  }
}

/* Tabbar 图标：svg-icon 固定尺寸，van-icon 由 van-tabbar-item__icon 的 font-size 控制 */
.tab-icon-svg {
  width: 22px;
  height: 22px;
}

/* 左侧菜单树抽屉 */
.menu-tree-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: #fff;
}

.menu-tree-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;
  padding: calc(16px + env(safe-area-inset-top)) 16px 16px;
  background: linear-gradient(180deg, #0F172A 0%, #1E293B 100%);
  color: #fff;

  h3 {
    margin: 0;
    font-size: 16px;
    font-weight: 700;
  }
}

.menu-tree-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding-bottom: env(safe-area-inset-bottom);
}

.menu-tree-empty {
  padding: 40px 16px;
  text-align: center;
  font-size: 13px;
  color: #94A3B8;
}

/* fade-transform */
.fade-transform-leave-active,
.fade-transform-enter-active {
  transition: all .3s;
}

.fade-transform-enter-from {
  opacity: 0;
  transform: translateX(-20px);
}

.fade-transform-leave-to {
  opacity: 0;
  transform: translateX(20px);
}
</style>
