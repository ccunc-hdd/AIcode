<template>
  <div class="navbar" :class="'nav' + settingsStore.navType">
    <hamburger id="hamburger-container" :is-active="appStore.sidebar.opened" class="hamburger-container"
      @toggleClick="toggleSideBar" />
    <breadcrumb v-if="settingsStore.navType == 1" id="breadcrumb-container" class="breadcrumb-container" />
    <top-nav v-if="settingsStore.navType == 2" id="topmenu-container" class="topmenu-container" />
    <template v-if="settingsStore.navType == 3">
      <logo v-show="settingsStore.sidebarLogo" :collapse="false"></logo>
      <top-bar id="topbar-container" class="topbar-container" />
    </template>

    <div class="right-menu">
      <template v-if="appStore.device !== 'mobile'">
        <header-search id="header-search" class="right-menu-item" />



        <screenfull id="screenfull" class="right-menu-item hover-effect" />

        <el-tooltip content="返回主控制台" effect="dark" placement="bottom" v-if="currentAppId && !userStore.loginAppId">
          <div class="right-menu-item hover-effect theme-switch-wrapper" @click="handleExitApp">
            <el-icon><Back /></el-icon>
          </div>
        </el-tooltip>

        <el-tooltip content="主题模式" effect="dark" placement="bottom">
          <div class="right-menu-item hover-effect theme-switch-wrapper" @click="toggleTheme">
            <svg-icon v-if="settingsStore.isDark" icon-class="sunny" />
            <svg-icon v-if="!settingsStore.isDark" icon-class="moon" />
          </div>
        </el-tooltip>

        <el-tooltip content="布局大小" effect="dark" placement="bottom">
          <size-select id="size-select" class="right-menu-item hover-effect" />
        </el-tooltip>

        <el-tooltip content="消息通知" effect="dark" placement="bottom">
          <header-notice id="header-notice" class="right-menu-item hover-effect" />
        </el-tooltip>

        <el-tooltip content="工作模式切换" effect="dark" placement="bottom" v-if="!userStore.loginAppId">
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
            <el-dropdown-item command="setLayout" v-if="settingsStore.showSettings && checkPermi(['system:config:edit'])">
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
import { ElMessageBox } from 'element-plus'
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
import { ref, watch, nextTick } from 'vue'
import { getAppPath } from '@/utils/huidiandian'
import { checkPermi } from '@/utils/permission'

const appStore = useAppStore()
const userStore = useUserStore()
const settingsStore = useSettingsStore()
const permissionStore = usePermissionStore()
const router = useRouter()
const route = useRoute()

const currentAppId = ref('')

// 监听路由变化，动态同步 App-Id 状态，确保退出子应用后按鈕即时隐藏
watch(
  () => route.path,
  (newPath) => {
    if (newPath.startsWith('/app/')) {
      currentAppId.value = sessionStorage.getItem('App-Id') || ''
    } else {
      currentAppId.value = ''
    }
  },
  { immediate: true }
)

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
    case "setLayout":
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
  position: relative;
  background: var(--navbar-bg);
  box-shadow: none;
  border-bottom: 1px solid #F1F5F9; // Slate 100
  display: flex;
  align-items: center;
  // padding: 0 8px;
  box-sizing: border-box;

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

  .topmenu-container {
    position: absolute;
    left: 50px;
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
          font-weight: bold;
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
}
</style>
