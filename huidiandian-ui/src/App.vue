<template>
  <router-view />
</template>

<script setup>
import { onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import useSettingsStore from '@/store/modules/settings'
import { handleThemeStyle } from '@/utils/theme'
import { tokenRefreshEvent } from '@/utils/request'

const router = useRouter()
const route = useRoute()
const settingsStore = useSettingsStore()

const menuTextColor = computed(() => settingsStore.menuTextColor || '#ffffff')
const menuActiveBgColor = computed(() => settingsStore.menuActiveBg || settingsStore.theme || '#409EFF')

watch(menuTextColor, (val) => {
  document.body.style.setProperty('--custom-menu-text-color', val)
}, { immediate: true })

watch(menuActiveBgColor, (val) => {
  document.body.style.setProperty('--custom-menu-active-bg', val)
}, { immediate: true })

// 记录最近一次路由切换的时间，用于区分"页面初始化"和"用户交互"场景
let lastNavigationTime = Date.now()

// Token 静默刷新成功后，检查是否需要重载当前路由
// 规则：仅在路由切换后的短时间内（3秒），初始化请求才可能因 token 过期失败
// 用户主动点击按钮触发的请求，刷新 token 后会由队列/重试机制自动恢复，无需重载
function handleTokenRefresh() {
  const now = Date.now()
  const timeSinceNavigation = now - lastNavigationTime

  // 超过 3 秒：认为是用户主动操作触发的请求，重试机制已处理，无需重载
  if (timeSinceNavigation > 3000) return

  // 忽略不需要重载的页面
  const skipPaths = ['/login', '/register', '/portal']
  const currentPath = route.fullPath
  if (skipPaths.some(p => currentPath.startsWith(p))) return

  // 路由刚切换后发生的 token 刷新：说明是初始化请求失败，重载当前路由触发重新初始化
  router.replace({ path: '/redirect' + currentPath })
}

onMounted(() => {
  nextTick(() => {
    handleThemeStyle(useSettingsStore().theme)
  })
  tokenRefreshEvent.on(handleTokenRefresh)

  // 监听路由切换，更新导航时间戳
  router.afterEach(() => {
    lastNavigationTime = Date.now()
  })
})

onUnmounted(() => {
  tokenRefreshEvent.off(handleTokenRefresh)
})
</script>
