<template>
  <div class="navbar" :class="[settingsStore.sideTheme, 'nav' + settingsStore.navType]">
    <logo v-if="settingsStore.sidebarLogo" :collapse="false" class="navbar-logo-container" />

    <hamburger id="hamburger-container" :is-active="appStore.sidebar.opened" class="hamburger-container"
      @toggleClick="toggleSideBar" />
    <!-- <breadcrumb v-if="settingsStore.navType == 1" id="breadcrumb-container" class="breadcrumb-container" /> -->
    <top-nav v-if="settingsStore.navType == 2" id="topmenu-container" class="topmenu-container" />
    <template v-if="settingsStore.navType == 3">
      <top-bar id="topbar-container" class="topbar-container" />
    </template>

    <div class="right-menu">
      <template v-if="appStore.device !== 'mobile'">
        <header-search v-if="settingsStore.showSearch" id="header-search" class="right-menu-item" />

        <screenfull v-if="settingsStore.showScreenfull" id="screenfull" class="right-menu-item hover-effect" />

        <el-tooltip v-if="currentAppId && !userStore.loginAppId" content="返回主控制台" effect="dark" placement="bottom">
          <div class="right-menu-item hover-effect theme-switch-wrapper" @click="handleExitApp">
            <el-icon><Back /></el-icon>
          </div>
        </el-tooltip>

        <el-tooltip v-if="settingsStore.showTheme" content="主题模式" effect="dark" placement="bottom">
          <div class="right-menu-item hover-effect theme-switch-wrapper" @click="toggleTheme">
            <svg-icon v-if="settingsStore.isDark" icon-class="sunny" />
            <svg-icon v-if="!settingsStore.isDark" icon-class="moon" />
          </div>
        </el-tooltip>

        <el-tooltip v-if="settingsStore.showSize" content="布局大小" effect="dark" placement="bottom">
          <size-select id="size-select" class="right-menu-item hover-effect" />
        </el-tooltip>

        <el-tooltip v-if="settingsStore.showNotice" content="消息通知" effect="dark" placement="bottom">
          <header-notice id="header-notice" class="right-menu-item hover-effect" />
        </el-tooltip>

        <el-tooltip v-if="settingsStore.showMode" content="工作模式切换" effect="dark" placement="bottom">
          <el-dropdown @command="handleRoleSwitch" class="right-menu-item hover-effect" trigger="click">
            <div class="role-switch-wrapper">
              <svg-icon icon-class="monitor" />
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item v-if="appStore.terminal !== 'admin'" command="admin">管理端</el-dropdown-item>
                <el-dropdown-item v-if="appStore.terminal !== 'dev'" command="dev">开发端</el-dropdown-item>
                <el-dropdown-item v-if="appStore.terminal !== 'user'" command="user">用户端</el-dropdown-item>
                <el-dropdown-item v-if="appStore.terminal !== 'portal'" command="portal">首页</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </el-tooltip>
      </template>

      <el-dropdown @command="handleCommand" class="avatar-container right-menu-item hover-effect" trigger="hover">
        <div class="avatar-wrapper">
          <img :src="userStore.avatar" class="user-avatar" />
          <span class="user-nickname"> {{ userStore.nickName }} </span>
        </div>
        <template #dropdown>
          <el-dropdown-menu>
            <router-link :to="getAppPath('/user/profile')">
              <el-dropdown-item>个人中心</el-dropdown-item>
            </router-link>
            <el-dropdown-item command="openAiWorkbench" v-if="currentAppId">
              <span>AI工作台</span>
            </el-dropdown-item>
            <el-dropdown-item command="setLayout" v-if="settingsStore.showSettings && isSuperAdmin">
              <span>布局设置</span>
            </el-dropdown-item>
            <el-dropdown-item divided command="logout">
              <span>退出登录</span>
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </div>
</template>

<script setup>
import { ElMessageBox, ElMessage } from 'element-plus'
import { launchAiWorkbench } from '@/utils/dshLaunch'
import { parseAppKey } from '@/utils/routeContext'
import Breadcrumb from '@/components/Breadcrumb'
import TopNav from '@/components/TopNav'
import TopBar from './TopBar'
import Logo from './Sidebar/Logo'
import Hamburger from '@/components/Hamburger'
import Screenfull from '@/components/Screenfull'
import SizeSelect from '@/components/SizeSelect'
import HeaderSearch from '@/components/HeaderSearch'
import useAppStore from '@/store/modules/app'
import useUserStore from '@/store/modules/user'
import useSettingsStore from '@/store/modules/settings'
import usePermissionStore from '@/store/modules/permission'
import useTagsViewStore from '@/store/modules/tagsView'
import HeaderNotice from './HeaderNotice'
import { useRouter, useRoute } from 'vue-router'
import { ref, watch, computed, nextTick } from 'vue'
import { getAppPath } from '@/utils/huidiandian'
import { checkRole } from '@/utils/permission'

const appStore = useAppStore()
const userStore = useUserStore()
const settingsStore = useSettingsStore()
const permissionStore = usePermissionStore()
const router = useRouter()
const route = useRoute()

/** 超级管理员（role_key = admin，含 userId=1 / 应用创建者） */
const isSuperAdmin = computed(() => checkRole(['admin']))

const themeGradientStart = computed(() => {
  return settingsStore.theme || '#409EFF'
})

const themeGradientEnd = computed(() => {
  const hex = settingsStore.theme || '#409EFF'
  const shorthandRegex = /^#?([a-f\d])([a-f\d])([a-f\d])$/i
  const fullHex = hex.replace(shorthandRegex, (m, r, g, b) => r + r + g + g + b + b)
  const result = /^#?([a-f\d]{2})([a-f\d]{2})([a-f\d]{2})$/i.exec(fullHex)
  if (!result) return '#1E293B'
  const r = parseInt(result[1], 16)
  const g = parseInt(result[2], 16)
  const b = parseInt(result[3], 16)
  // 亮度降低 25% (乘以 0.75)，获得平滑的主题色微深色过渡
  const nr = Math.round(r * 0.75)
  const ng = Math.round(g * 0.75)
  const nb = Math.round(b * 0.75)
  return `rgb(${nr}, ${ng}, ${nb})`
})

// 动态识别当前所属子应用（主应用下返回空）
const currentAppId = computed(() => {
  const pathKey = parseAppKey(route.path)
  if (pathKey && pathKey !== '_MAIN_' && pathKey !== 'main') return pathKey
  const storeKey = appStore.appKey || sessionStorage.getItem('App-Id') || userStore.loginAppId || ''
  if (storeKey && storeKey !== '_MAIN_' && storeKey !== 'main') {
    return storeKey
  }
  return ''
})

function handleExitApp() {
  ElMessageBox.confirm('确定要退出当前应用，返回主控制台吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    sessionStorage.removeItem('App-Id')
    location.reload()
  }).catch(() => { })
}

function handleRoleSwitch(role) {
  // Set context BEFORE pushing so contextGuard doesn't override or wipe state based on old state
  appStore.setContext({ appKey: currentAppId.value || appStore.appKey, terminal: role })

  permissionStore.generateRoutes(role).then(() => {
    useTagsViewStore().delAllViews()
    const targetPath = role === 'user' ? '/user-mode' : (role === 'portal' ? '/portal' : (role === 'dev' ? '/dev' : '/index'))
    const finalUrl = getAppPath(targetPath)
    
    if (import.meta.env.PROD) {
      // 生产环境：强制全量刷新以避开复杂的动态路由别名冲突和 404 风险，并确保各 Store 状态彻底纯净
      location.href = finalUrl
    } else {
      // 开发环境：维持 SPA 跳转，保持调试流畅
      router.push(finalUrl)
    }
  })
}

function toggleSideBar() {
  appStore.toggleSideBar()
}

function handleCommand(command) {
  switch (command) {
    case "openAiWorkbench":
      handleOpenAiWorkbench()
      break
    case "setLayout":
      if (!isSuperAdmin.value) return
      setLayout()
      break
    case "logout":
      logout()
      break
    default:
      break
  }
}

function logout() {
  ElMessageBox.confirm('确定注销并退出系统吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    userStore.logOut().then((appId) => {
      if (permissionStore.terminalType === 'portal') {
        location.reload()
      } else {
        if (appId) {
          location.href = `/app/${appId}/login`
        } else {
          location.href = '/login'
        }
      }
    })
  }).catch(() => { })
}

function handleOpenAiWorkbench() {
  const appKey = currentAppId.value
  if (!appKey) return
  const devWindow = window.open('', '_blank')
  if (!devWindow) {
    ElMessage.error('浏览器拦截了新窗口，请允许本站弹出窗口后重试')
    return
  }
  const cachedName = sessionStorage.getItem(`app_name_${appKey}`) || sessionStorage.getItem('App-Name') || ''
  launchAiWorkbench({ appKey, appName: cachedName }).then(url => {
    devWindow.location.href = url
  }).catch(err => {
    devWindow.close()
    ElMessage.error(err?.message || '打开 AI 工作台失败')
  })
}

const emits = defineEmits(['setLayout'])
function setLayout() {
  emits('setLayout')
}

async function toggleTheme(event) {
  const x = event?.clientX || window.innerWidth / 2
  const y = event?.clientY || window.innerHeight / 2
  const wasDark = settingsStore.isDark

  const isReducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches
  const isSupported = document.startViewTransition && !isReducedMotion

  if (!isSupported) {
    settingsStore.toggleTheme()
    return
  }

  try {
    const transition = document.startViewTransition(async () => {
      await new Promise((resolve) => setTimeout(resolve, 10))
      settingsStore.toggleTheme()
      await nextTick()
    })
    await transition.ready

    const endRadius = Math.hypot(Math.max(x, window.innerWidth - x), Math.max(y, window.innerHeight - y))
    const clipPath = [`circle(0px at ${x}px ${y}px)`, `circle(${endRadius}px at ${x}px ${y}px)`]
    document.documentElement.animate(
      {
        clipPath: !wasDark ? [...clipPath].reverse() : clipPath
      }, {
      duration: 650,
      easing: "cubic-bezier(0.4, 0, 0.2, 1)",
      fill: "forwards",
      pseudoElement: !wasDark ? "::view-transition-old(root)" : "::view-transition-new(root)"
    }
    )
    await transition.finished
  } catch (error) {
    console.warn("View transition failed, falling back to immediate toggle:", error)
    settingsStore.toggleTheme()
  }
}
</script>

<style lang='scss' scoped>
.navbar.nav3 {
  .hamburger-container {
    display: none !important;
  }
}

.navbar {
  height: 50px;
  overflow: hidden;
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 1002;
  width: 100%;
  background: var(--navbar-bg);
  box-shadow: none;
  border-bottom: 1px solid #F1F5F9; // Slate 100
  display: flex;
  align-items: center;
  // padding: 0 8px;
  box-sizing: border-box;

  .navbar-logo-container {
    width: auto;
    padding: 0 16px;
    height: 50px;
    flex-shrink: 0;
    background: transparent !important;
    
    :deep(.sidebar-logo-link) {
      display: flex;
      align-items: center;
      justify-content: center;
      text-decoration: none;
    }
  }

  .hamburger-container {
    line-height: 46px;
    height: 100%;
    cursor: pointer;
    transition: background 0.3s;
    -webkit-tap-highlight-color: transparent;
    display: flex;
    align-items: center;
    flex-shrink: 0;
    margin-right: 8px;

    &:hover {
      background: #F8FAFC; // Slate 50
    }
  }

  .breadcrumb-container {
    flex-shrink: 0;
  }

  /* 强行约束混合菜单与顶部菜单的高度为 50px，并设置内部菜单项 flex 垂直居中 */
  :deep(.topmenu-container),
  :deep(.topbar-menu) {
    height: 50px !important;
    border-bottom: none !important;

    .el-menu-item,
    .el-sub-menu,
    .el-sub-menu__title {
      height: 50px !important;
      line-height: 50px !important;
      display: inline-flex !important;
      align-items: center !important;
      vertical-align: middle !important;
    }
  }

  .topmenu-container {
    flex: 1;
    min-width: 0;
    display: flex;
    align-items: center;
    overflow: hidden;
    margin-left: 8px;
  }

  .topbar-container {
    flex: 1;
    min-width: 0;
    display: flex;
    align-items: center;
    overflow: hidden;
    margin-left: 8px;
  }

  .errLog-container {
    display: inline-block;
    vertical-align: top;
  }

  .right-menu {
    height: 100%;
    line-height: 50px;
    display: flex;
    align-items: center;
    margin-left: auto;

    &:focus {
      outline: none;
    }

    .right-menu-item {
      display: inline-block;
      padding: 0 8px;
      height: 100%;
      font-size: 18px;
      color: #5a5e66;
      vertical-align: text-bottom;

      &.hover-effect {
        cursor: pointer;
        transition: background 0.3s;

        &:hover {
          background: #F1F5F9; // Slate 100
          color: #0EA5E9; // Sky 500
        }
      }

      &.theme-switch-wrapper {
        display: flex;
        align-items: center;

        svg {
          transition: transform 0.3s;

          &:hover {
            transform: scale(1.15);
          }
        }
      }

      .role-switch-wrapper {
        display: flex;
        align-items: center;
        justify-content: center;
        height: 100%;
      }
    }

    .avatar-container {
      margin-right: 0px;
      padding-right: 0px;

      .avatar-wrapper {
        margin-top: 10px;
        right: 8px;
        position: relative;

        .user-avatar {
          cursor: pointer;
          width: 30px;
          height: 30px;
          margin-right: 8px;
          border-radius: 50%;
        }

        .user-nickname {
          position: relative;
          left: 0px;
          bottom: 10px;
          font-size: 14px;
        }

        i {
          cursor: pointer;
          position: absolute;
          right: -20px;
          top: 25px;
          font-size: 12px;
        }
      }
    }
  }

  /* 兼容侧边栏深色主题配置 */
  &.theme-dark,
  &.theme-top {
    background: linear-gradient(90deg, v-bind(themeGradientStart) 0%, v-bind(themeGradientEnd) 100%);
    border-bottom: 1px solid rgba(255, 255, 255, 0.08);

    :deep(.hamburger) {
      fill: #ffffff !important;
      color: #ffffff !important;
    }

    :deep(.el-breadcrumb__inner),
    :deep(.el-breadcrumb__inner a),
    :deep(.el-breadcrumb__separator),
    :deep(.no-redirect) {
      color: #ffffff !important;
    }

    :deep(.el-breadcrumb__inner a:hover) {
      color: rgba(255, 255, 255, 0.8) !important;
    }

    .hamburger-container:hover {
      background: rgba(255, 255, 255, 0.08) !important;
    }

    /* 兼容混合菜单 (TopNav) 和顶部菜单 (TopBar) 的深色样式，移除其 el-menu 默认的白底并设为白字 */
    :deep(.topmenu-container),
    :deep(.topbar-menu) {
      background: transparent !important;
      border-bottom: none !important;

      .el-menu-item,
      .el-sub-menu__title {
        color: #ffffff !important;
        background: transparent !important;

        .svg-icon {
          color: #ffffff !important;
          fill: #ffffff !important;
        }

        &:hover,
        &:focus {
          background-color: rgba(255, 255, 255, 0.08) !important;
          color: #ffffff !important;
        }
      }

      .el-menu-item.is-active,
      .el-sub-menu.is-active .el-sub-menu__title {
        color: #ffffff !important;
      }
    }

    .right-menu {
      .right-menu-item {
        color: #ffffff !important;

        :deep(.el-icon),
        :deep(.svg-icon),
        :deep(.search-icon),
        :deep(.size-icon),
        :deep(svg),
        :deep(.el-dropdown),
        :deep(.size-icon--style) {
          color: #ffffff !important;
          fill: #ffffff !important;
        }

        &.hover-effect:hover {
          background: rgba(255, 255, 255, 0.08) !important;
          color: #ffffff !important;
        }
      }

      .avatar-container {
        .avatar-wrapper {
          .user-avatar {
            border: 2px solid #ffffff !important;
            box-sizing: border-box;
          }

          .user-nickname {
            color: #ffffff !important;
          }
        }
      }
    }
  }
}
</style>
