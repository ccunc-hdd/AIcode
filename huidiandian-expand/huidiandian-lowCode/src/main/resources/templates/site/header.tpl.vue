<template>
  <div class="site-header-wrap">
    <header class="site-header" :style="themeStyle">
      <div class="header-inner">
        <div class="header-brand" @click="goHome">
          <img v-if="iconUrl" :src="iconUrl" class="brand-img" alt="" />
          <span v-else class="brand-logo">{{ logoText }}</span>
          <span class="brand-name">{{ SITE_DISPLAY_NAME }}</span>
        </div>
        <nav class="header-menu">
          <div v-for="menu in MENUS" :key="menu.key" class="menu-item"
            :class="{ 'menu-item-active': activeMenu === menu.key }" @click="goMenu(menu)">
            <span class="menu-label">{{ menu.label }}</span>
          </div>
        </nav>
      </div>
    </header>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

// 站点编码、显示名称、图标、主题色与菜单（由「站点管理-一键生成」固化）
const SITE_CODE = '@@SITE_CODE@@'
const SITE_DISPLAY_NAME = @@SITE_DISPLAY_NAME_JSON@@
const SITE_ICON = @@SITE_ICON_JSON@@
const THEME_COLOR = @@THEME_COLOR_JSON@@
const MENUS = @@MENUS_JSON@@

const appId = (() => {
  const m = route.path.match(/^\/app\/([^/]+)/)
  return m ? decodeURIComponent(m[1]) : ''
})()

const pageRoot = computed(() => (appId ? '/app/' + appId : '') + '/portal/site/' + SITE_CODE)
const logoText = String(SITE_DISPLAY_NAME || '').slice(0, 1)

// 站点图标：支持图片地址或系统文件ID（系统文件预览接口匿名可访问）
const iconUrl = computed(() => {
  if (!SITE_ICON) return ''
  const s = String(SITE_ICON).trim()
  if (/^(https?:)?\/\//.test(s) || /^data:/.test(s) || s.startsWith('/')) return s
  if (/^\d+$/.test(s)) {
    const path = '/system/file/preview?id=' + s
    return window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path
  }
  return ''
})

// 主题色注入 CSS 变量：渐变用透明度叠加，保证任意主色下观感一致
const themeStyle = {
  '--site-primary': THEME_COLOR
}

// 当前菜单高亮：按路由所在模块表名判定；非动态内容页视为首页
const activeMenu = computed(() => {
  const p = route.path
  for (let i = 0; i < MENUS.length; i++) {
    const m = MENUS[i]
    if (m.tableName && p.indexOf('/dynamic/' + m.tableName + '/') >= 0) return m.key
  }
  return p.indexOf('/dynamic/') >= 0 ? '' : 'home'
})

const goHome = () => {
  router.push(pageRoot.value)
}

const goMenu = (menu) => {
  if (!menu.tableName) {
    goHome()
    return
  }
  router.push(pageRoot.value + '/dynamic/' + menu.tableName + '/' + menu.listPageCode)
}
</script>

<style scoped>
.site-header-wrap {
  position: sticky;
  top: 0;
  z-index: 1000;
}

.site-header {
  height: 64px;
  background-color: var(--site-primary, #1677ff);
  background-image: linear-gradient(90deg, rgba(0, 0, 0, 0.22), rgba(255, 255, 255, 0.08));
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.18);
}

.header-inner {
  max-width: 1200px;
  height: 100%;
  margin: 0 auto;
  padding: 0 20px;
  display: flex;
  align-items: center;
  gap: 32px;
}

.header-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  flex-shrink: 0;
}

.brand-img {
  width: 38px;
  height: 38px;
  border-radius: 8px;
  object-fit: cover;
  background: rgba(255, 255, 255, 0.9);
}

.brand-logo {
  width: 38px;
  height: 38px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.18);
  color: #fff;
  font-size: 20px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.brand-name {
  color: #fff;
  font-size: 20px;
  font-weight: 600;
  letter-spacing: 1px;
  white-space: nowrap;
}

.header-menu {
  display: flex;
  align-items: center;
  height: 100%;
  gap: 4px;
  overflow-x: auto;
}

.menu-item {
  height: 100%;
  display: flex;
  align-items: center;
  padding: 0 16px;
  cursor: pointer;
  transition: background-color 0.2s;
}

.menu-item:hover {
  background: rgba(255, 255, 255, 0.14);
}

.menu-item-active {
  background: rgba(0, 0, 0, 0.18);
}

.menu-label {
  color: #f5f8ff;
  font-size: 15px;
  white-space: nowrap;
}
</style>
