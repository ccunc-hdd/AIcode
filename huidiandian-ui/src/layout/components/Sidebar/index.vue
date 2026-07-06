<template>
  <div :class="{ 'has-logo': showLogo }" class="sidebar-container">
    <el-scrollbar wrap-class="scrollbar-wrapper">
      <el-menu :default-active="activeMenu" :collapse="isCollapse" :background-color="getMenuBackground"
        :text-color="getMenuTextColor" :unique-opened="true" :active-text-color="theme" :collapse-transition="false"
        mode="vertical" :class="sideTheme" @select="handleSelect">
        <sidebar-item v-for="(route, index) in sidebarRouters" :key="route.path + index" :item="route"
          :base-path="route.path" />
      </el-menu>
    </el-scrollbar>
  </div>
</template>

<script setup>
import Logo from './Logo'
import SidebarItem from './SidebarItem'
import variables from '@/assets/styles/variables.module.scss'
import useAppStore from '@/store/modules/app'
import useSettingsStore from '@/store/modules/settings'
import usePermissionStore from '@/store/modules/permission'

const route = useRoute()
const appStore = useAppStore()
const settingsStore = useSettingsStore()
const permissionStore = usePermissionStore()

const sidebarRouters = computed(() => permissionStore.sidebarRouters)
const showLogo = computed(() => settingsStore.sidebarLogo)
const sideTheme = computed(() => settingsStore.sideTheme)
const theme = computed(() => settingsStore.theme)
const isCollapse = computed(() => !appStore.sidebar.opened)

// 获取菜单背景色
const getMenuBackground = computed(() => {
  if (settingsStore.isDark) {
    return 'var(--sidebar-bg)'
  }
  if (sideTheme.value !== 'theme-dark') {
    return variables.menuLightBg
  }
  const hex = theme.value || '#409EFF'
  const shorthandRegex = /^#?([a-f\d])([a-f\d])([a-f\d])$/i
  const fullHex = hex.replace(shorthandRegex, (m, r, g, b) => r + r + g + g + b + b)
  const result = /^#?([a-f\d]{2})([a-f\d]{2})([a-f\d]{2})$/i.exec(fullHex)
  if (!result) return 'linear-gradient(180deg, #1E293B 0%, #0F172A 100%)'
  
  const r = parseInt(result[1], 16)
  const g = parseInt(result[2], 16)
  const b = parseInt(result[3], 16)
  
  const nr2 = Math.round(r * 0.75)
  const ng2 = Math.round(g * 0.75)
  const nb2 = Math.round(b * 0.75)
  
  return `linear-gradient(180deg, ${hex} 0%, rgb(${nr2}, ${ng2}, ${nb2}) 100%)`
})

const menuActiveBgColor = computed(() => {
  return settingsStore.menuActiveBg || theme.value
})

const menuHoverBgColor = computed(() => {
  return settingsStore.menuHoverBg || 'rgba(255, 255, 255, 0.08)'
})

// 获取菜单文字颜色
const getMenuTextColor = computed(() => {
  if (settingsStore.isDark) {
    return 'var(--sidebar-text)'
  }
  return sideTheme.value === 'theme-dark' ? settingsStore.menuTextColor : variables.menuLightText
})

const activeMenu = computed(() => {
  const { meta, path } = route
  if (meta.activeMenu) {
    return meta.activeMenu
  }
  return path
})

const { proxy } = getCurrentInstance()

function handleSelect(index) {
  if (index === activeMenu.value) {
    proxy.$tab.refreshPage(route)
  }
}
</script>

<style lang="scss" scoped>
.sidebar-container {
  background: v-bind(getMenuBackground);

  .scrollbar-wrapper {
    background: v-bind(getMenuBackground);
  }

  .el-menu {
    border: none;
    height: 100%;
    width: 100% !important;

    .el-menu-item,
    .el-sub-menu__title {
      &:hover {
        background-color: var(--menu-hover, rgba(0, 0, 0, 0.06)) !important;
      }
    }

    .el-menu-item {
      color: v-bind(getMenuTextColor);

      &.is-active {
        color: var(--menu-active-text, #409eff);
        background-color: var(--menu-hover, rgba(0, 0, 0, 0.06)) !important;
      }
    }

    .el-sub-menu__title {
      color: v-bind(getMenuTextColor);
    }
  }

  :deep(.theme-dark) {
    // 子菜单背景和普通项背景，使用半透明遮罩，透出侧边栏背景的主题色渐变
    &.nest-menu .el-sub-menu>.el-sub-menu__title,
    &.el-menu-item,
    .nest-menu .el-sub-menu>.el-sub-menu__title,
    .el-menu-item {
      background-color: rgba(0, 0, 0, 0.15) !important;

      &:hover {
        background-color: var(--custom-menu-hover-bg, rgba(255, 255, 255, 0.08)) !important;
      }

      // 选中激活态菜单项，背景色变为配置的选中背景色！
      &.is-active {
        background-color: var(--custom-menu-active-bg, #409EFF) !important;
        color: #FFFFFF !important;
        font-weight: 600;
      }
    }
    
    // 主菜单项 hover 时背景
    .el-sub-menu__title:hover {
      background-color: var(--custom-menu-hover-bg, rgba(255, 255, 255, 0.08)) !important;
    }
  }
}
</style>

<style lang="scss">
/* 穿透覆盖 Element Plus 弹出菜单 Popper 层的背景色与文字悬浮选中颜色 */
.el-popper.theme-dark,
.theme-dark .el-menu--popup,
.theme-dark.el-menu--popup {
  background: #1E293B !important; 
  border: 1px solid rgba(255, 255, 255, 0.08) !important;
  box-shadow: 0 10px 20px rgba(0, 0, 0, 0.15) !important;

  .el-menu--popup {
    background: #1E293B !important;
  }

  .el-menu-item,
  .el-sub-menu__title {
    color: var(--custom-menu-text-color, #ffffff) !important;
    background-color: transparent !important;

    &:hover {
      background-color: var(--custom-menu-hover-bg, rgba(255, 255, 255, 0.08)) !important;
    }

    &.is-active {
      background-color: var(--custom-menu-active-bg, #409EFF) !important;
      color: #ffffff !important;
    }
  }
}
</style>
