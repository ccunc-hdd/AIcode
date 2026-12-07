<template>
  <div :class="classObj" class="app-wrapper" :style="{ '--current-color': theme }">
    <div v-if="device === 'mobile' && sidebar.opened" class="drawer-bg" @click="handleClickOutside"/>
    <template v-if="!isNoLayout">
      <sidebar v-if="!sidebar.hide" class="sidebar-container" />
      <div :class="{ hasTagsView: needTagsView, sidebarHide: sidebar.hide, 'has-fixed-header': fixedHeader }" class="main-container">
        <div :class="{ 'fixed-header': fixedHeader }">
          <navbar @setLayout="setLayout" />
          <tags-view v-if="needTagsView" />
        </div>
        <app-main />
        <settings ref="settingRef" />
      </div>
    </template>
    <template v-else>
      <div class="main-container no-layout">
        <app-main />
      </div>
    </template>
  </div>
</template>

<script setup>
import { useWindowSize } from '@vueuse/core'
import Sidebar from './components/Sidebar/index.vue'
import { AppMain, Navbar, Settings, TagsView } from './components'
import useAppStore from '@/store/modules/app'
import useSettingsStore from '@/store/modules/settings'

const settingsStore = useSettingsStore()
const theme = computed(() => settingsStore.theme)
const sidebar = computed(() => useAppStore().sidebar)
const device = computed(() => useAppStore().device)
const needTagsView = computed(() => settingsStore.tagsView)
const fixedHeader = computed(() => settingsStore.fixedHeader)

const classObj = computed(() => ({
  hideSidebar: !sidebar.value.opened,
  openSidebar: sidebar.value.opened,
  withoutAnimation: sidebar.value.withoutAnimation,
  mobile: device.value === 'mobile',
  'no-layout-wrapper': isNoLayout.value
}))

const route = useRoute()
const isNoLayout = computed(() => {
  const inIframe = typeof window !== 'undefined' && window.self !== window.top
  return route.query.noLayout === '1' || inIframe
})

const { width, height } = useWindowSize()
const WIDTH = 992 // refer to Bootstrap's responsive design

watch(() => device.value, () => {
  if (device.value === 'mobile' && sidebar.value.opened) {
    useAppStore().closeSideBar({ withoutAnimation: false })
  }
})

watchEffect(() => {
  if (width.value - 1 < WIDTH) {
    useAppStore().toggleDevice('mobile')
    useAppStore().closeSideBar({ withoutAnimation: true })
  } else {
    useAppStore().toggleDevice('desktop')
  }
})

function handleClickOutside() {
  useAppStore().closeSideBar({ withoutAnimation: false })
}

const settingRef = ref(null)
function setLayout() {
  settingRef.value?.openSetting()
}

import usePermissionStore from '@/store/modules/permission'
import { isExternal } from '@/utils/validate'
import { getConfigKey } from '@/api/system/config'

const permissionStore = usePermissionStore()
const router = useRouter()

onMounted(() => {
  redirectToFirstMenu()
  loadTabConfig()
})

watch(() => route.path, (path) => {
  // 首页隐藏时，导航到首页路径自动跳转到第一个菜单
  const appId = sessionStorage.getItem('App-Id')
  const homeTab = sessionStorage.getItem(`sys_home_tab_${appId || '_MAIN_'}`)
  if (homeTab === '不显示' && (path === '/index' || path === '/' || /^\/app\/[^/]+\/index$/.test(path))) {
    nextTick(() => {
      const firstPath = getFirstMenuPath(permissionStore.sidebarRouters)
      if (firstPath && firstPath !== path) {
        router.replace(firstPath)
      }
    })
  }
})

function redirectToFirstMenu() {
  const appId = sessionStorage.getItem('App-Id')
  const homeTab = sessionStorage.getItem(`sys_home_tab_${appId || '_MAIN_'}`)
  // 仅「首页页签=不显示」时才离开首页；此前误对 /index 无条件 replace，会与首页/菜单同时初始化叠加重载导致卡死
  if (homeTab !== '不显示') {
    return
  }
  const currentPath = route.path
  const isIndexPath = currentPath === '/index' || currentPath === '/' ||
    /^\/app\/[^/]+\/index$/.test(currentPath)
  if (!isIndexPath) {
    return
  }
  nextTick(() => {
    const firstPath = getFirstMenuPath(permissionStore.sidebarRouters)
    if (firstPath && firstPath !== currentPath) {
      router.replace(firstPath)
    }
  })
}

function getFirstMenuPath(routes, basePath = '', depth = 0) {
  if (!routes || depth > 30) {
    return null
  }
  for (const r of routes) {
    if (r.hidden) continue
    if (r.path === 'index' || r.path === '/index' || r.path === 'dev' || r.path === '/dev') continue
    if (isExternal(r.path)) continue

    if (r.children && r.children.length > 0) {
      const nextBasePath = (basePath + '/' + r.path).replace(/\/+/g, '/')
      const subPath = getFirstMenuPath(r.children, nextBasePath, depth + 1)
      if (subPath) return subPath
    } else {
      let targetPath = r.path
      if (targetPath.startsWith('/')) {
        return targetPath
      }
      return (basePath + '/' + targetPath).replace(/\/+/g, '/')
    }
  }
  return null
}

/** 加载页签配置到 sessionStorage */
function getTabConfigKey(key) {
  const appId = sessionStorage.getItem('App-Id')
  return `${key}_${appId || '_MAIN_'}`
}

function loadTabConfig() {
  const appId = sessionStorage.getItem('App-Id')
  const scopeKey = `sys_home_tab_${appId || '_MAIN_'}`
  if (sessionStorage.getItem(scopeKey)) return // 已存在则跳过
  Promise.all([
    getConfigKey('sys.login.jump'),
    getConfigKey('sys.home.tab'),
    getConfigKey('sys.login.jump.url')
  ]).then(([jumpRes, tabRes, urlRes]) => {
    sessionStorage.setItem(`sys_login_jump_${appId || '_MAIN_'}`, jumpRes.msg || '启用')
    sessionStorage.setItem(`sys_home_tab_${appId || '_MAIN_'}`, tabRes.msg || '显示')
    sessionStorage.setItem(`sys_login_jump_url_${appId || '_MAIN_'}`, urlRes.msg || '')
  })
}
</script>

<style lang="scss" scoped>
@use "@/assets/styles/mixin.scss" as mix;
@use "@/assets/styles/variables.module.scss" as vars;

.app-wrapper {
  @include mix.clearfix;
  position: relative;
  height: 100%;
  width: 100%;

  &.mobile.openSidebar {
    position: fixed;
    top: 0;
  }
}

.main-container {
  padding-top: 50px;
}

.main-container.has-fixed-header {
  height: 100vh;
  overflow: hidden;
}

.drawer-bg {
  background: #000;
  opacity: 0.3;
  width: 100%;
  top: 0;
  height: 100%;
  position: absolute;
  z-index: 999;
}

.fixed-header {
  position: fixed;
  top: 50px;
  right: 0;
  z-index: 9;
  width: calc(100% - #{vars.$base-sidebar-width});
  transition: width 0.28s;
}

.hideSidebar .fixed-header {
  width: calc(100% - 54px);
}

.sidebarHide .fixed-header {
  width: 100%;
}

.mobile .fixed-header {
  width: 100%;
}

.main-container.no-layout {
  margin-left: 0 !important;
  width: 100% !important;
  min-height: 100vh;

  .app-main {
    min-height: 100vh !important;
    padding-bottom: 0 !important;
  }

  .copyright {
    display: none !important;
  }
}
</style>
