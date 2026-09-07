<template>
  <div class="portal-layout-container">
    <!-- Navbar -->
    <header :class="['portal-header', { 'is-scrolled': isScrolled }]">
      <div class="header-container">
        <div class="logo-area" @click="goHome">
          <img src="/logo.svg" alt="Logo" class="logo-img" />
          <span class="logo-text">Huidian <span>LowCode</span></span>
        </div>

        <nav class="portal-nav">
          <ul class="nav-links">
            <!-- 固定首页菜单 -->
            <li class="nav-item">
              <a
                class="nav-link"
                :class="{ 'is-active-home': isHome }"
                @click="goHome"
              >首页</a>
            </li>
            <li
              v-for="menu in portalMenus"
              :key="menu.path"
              class="nav-item"
              :class="{ 'has-sub': getVisibleChildren(menu).length > 0 }"
            >
              <!-- 顶层项 -->
              <a
                class="nav-link"
                :class="{ 'is-dir': !isClickable(menu) }"
                @click="isClickable(menu) && handleNavigate(menu)"
              >
                {{ getMenuTitle(menu) }}
                <el-icon v-if="getVisibleChildren(menu).length" class="nav-arr"><ArrowDown /></el-icon>
              </a>

              <!-- 分栏式下拉菜单 (仿明道云风格) -->
              <div v-if="getVisibleChildren(menu).length" class="mega-menu" @mouseleave="activeCategory = ''">
                <div class="mega-container" :class="{ 'has-active': activeCategory }">
                  <!-- 左侧分类列表 (二级) -->
                  <div class="mega-left">
                    <div
                      v-for="child in getVisibleChildren(menu)"
                      :key="child.path"
                      class="mega-category-item"
                      :class="{ 'is-active': activeCategory === child.path }"
                      @mouseenter="handleCategoryHover(child)"
                    >
                      <div 
                        class="category-title" 
                        :class="{ 'is-clickable': isClickable(child) }"
                        @click="isClickable(child) && handleNavigate(child)"
                      >
                        <span>{{ getMenuTitle(child) }}</span>
                        <el-icon v-if="getVisibleChildren(child).length" class="cat-arr"><ArrowRight /></el-icon>
                      </div>
                      
                      <!-- 右侧展开的功能项 (三级) - 悬浮激活显示 -->
                      <div v-if="getVisibleChildren(child).length" v-show="activeCategory === child.path" class="mega-right">
                        <div class="right-content">
                          <div
                            v-for="grand in getVisibleChildren(child)"
                            :key="grand.path"
                            class="func-item"
                            @click="isClickable(grand) && handleNavigate(grand)"
                          >
                            <div class="func-title">{{ getMenuTitle(grand) }}</div>
                            <div v-if="grand.meta && grand.meta.remark" class="func-desc">{{ grand.meta.remark }}</div>
                          </div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </li>
          </ul>
        </nav>

        <div class="header-auth">
          <template v-if="isLoggedIn">
            <el-button type="primary" class="enter-btn mgr-16" round @click="handleEnterWorkbench">
              进入工作台
            </el-button>
            <el-dropdown trigger="click">
              <span class="user-greeting">
                <el-avatar :size="32" :src="userStore.avatar" class="user-avatar" />
                <span class="nick-name">{{ userStore.nickName }}</span>
                <el-icon class="el-icon--right"><arrow-down /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu class="user-dropdown">
                  <el-dropdown-item @click="handleEnterUserMode">
                    <el-icon><User /></el-icon>个人中心
                  </el-dropdown-item>
                  <el-dropdown-item divided @click="handleLogout">
                    <el-icon><Close /></el-icon>退出登录
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button link class="login-trigger" @click="showLogin = true">登录</el-button>
            <el-button v-if="registerEnabled" type="primary" class="signup-btn" round @click="router.push('/register')">注册</el-button>
            <el-button v-else type="primary" class="signup-btn" round @click="showLogin = true">免费注册</el-button>
            <div class="lang-selector">
              <el-icon><Connection /></el-icon>
              <span>CN</span>
              <el-icon><ArrowDown /></el-icon>
            </div>
          </template>
        </div>
      </div>
    </header>

    <!-- Login Dialog -->
    <el-dialog v-model="showLogin" width="420px" append-to-body class="p-login-dialog" :show-close="false">
      <div class="login-dialog-body">
        <div class="dialog-close" @click="showLogin = false"><el-icon><Close /></el-icon></div>
        <div class="login-header">
          <h2 class="dialog-title">登录您的账户</h2>
          <p class="dialog-subtitle">开启您的数字化协作之旅</p>
        </div>
        
        <el-form ref="loginRef" :model="loginForm" :rules="loginRules" label-position="top" class="login-form">
          <el-form-item prop="username">
            <el-input v-model="loginForm.username" placeholder="手机号 / 邮箱 / 账号" size="large">
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="loginForm.password" type="password" placeholder="密码" size="large" show-password @keyup.enter="handlePortalLogin">
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item v-if="captchaEnabled" prop="code">
            <div class="captcha-container">
              <el-input v-model="loginForm.code" placeholder="验证码" size="large" class="captcha-input" @keyup.enter="handlePortalLogin">
                <template #prefix><el-icon><CircleCheck /></el-icon></template>
              </el-input>
              <div class="login-code" @click="getCode">
                <img :src="codeUrl" alt="验证码" title="点击刷新验证码" />
              </div>
            </div>
          </el-form-item>

          <div class="form-actions">
            <el-checkbox v-model="loginForm.rememberMe">记住我</el-checkbox>
            <a v-if="registerEnabled" class="link-type" @click="router.push('/register')">注册新账号</a>
          </div>
          
          <el-button type="primary" size="large" class="login-btn" :loading="loading" @click="handlePortalLogin">
            <span v-if="!loading">登录</span>
            <span v-else>正在登录...</span>
          </el-button>
        </el-form>
      </div>
    </el-dialog>

    <!-- Main Content Area -->
    <main class="portal-main">
      <Transition name="fade-slide" mode="out-in">
        <!-- Dashboard / Hero Section for Portal Home -->
        <div v-if="isHome" class="hero-wrapper">
          <div class="hero-section">
            <div class="hero-content">
              <h1>梦想中的数字化工具</h1>
              <div class="hero-actions">
                <el-button type="primary" size="large" class="cta-btn primary" @click="router.push('/register')">免费注册</el-button>
                <el-button size="large" class="cta-btn secondary" @click="handleExplore">演示视频</el-button>
              </div>
            </div>
            
            <div class="hero-banner">
              <div class="banner-card">
                <div class="card-header">
                  <div class="hap-logo">
                    <el-icon class="cube-icon"><Box /></el-icon>
                    <span class="hap-text">HAP</span>
                  </div>
                  <h2>超级应用平台</h2>
                </div>
                <div class="banner-image">
                  <img src="/company_product_showcase_1773983514831.png" alt="Product Showcase" />
                </div>
              </div>
            </div>
          </div>

          <section class="features-section">
            <div class="section-title">
              <h2>领先的零代码/低代码能力</h2>
              <p>满足企业复杂场景的业务闭环需求</p>
            </div>
            <div class="features-grid">
              <div class="feature-card">
                <div class="f-icon blue"><el-icon><Lightning /></el-icon></div>
                <h3>应用搭建</h3>
                <p>像搭积木一样，通过拖拉拽快速构建业务应用。</p>
              </div>
              <div class="feature-card">
                <div class="f-icon purple"><el-icon><Connection /></el-icon></div>
                <h3>流程引擎</h3>
                <p>灵活配置审批流、业务流，实现自动化运营。</p>
              </div>
              <div class="feature-card">
                <div class="f-icon teal"><el-icon><Cpu /></el-icon></div>
                <h3>数据智能</h3>
                <p>实时挖掘数据价值，构建多维可视化的仪表盘。</p>
              </div>
            </div>
          </section>
        </div>

        <!-- Render Child Pages via router-view -->
        <div v-else class="inner-page-container">
          <router-view v-slot="{ Component }">
            <transition name="fade-slide" mode="out-in">
              <component :is="Component" />
            </transition>
          </router-view>
        </div>
      </Transition>
    </main>

    <!-- Footer (Only on Home) -->
    <footer v-if="isHome" class="portal-footer">
      <div class="footer-wrap">
        <div class="footer-left">
          <div class="footer-logo">Huidian LowCode</div>
          <p>&copy; 2026 Base-RY Digital Engine. All rights reserved.</p>
        </div>
        <div class="footer-links">
          <div class="link-group">
            <h4>产品</h4>
            <span>应用搭建</span>
            <span>流程管理</span>
            <span>数据协作</span>
          </div>
          <div class="link-group">
            <h4>服务</h4>
            <span>帮助中心</span>
            <span>社区论坛</span>
            <span>更新日志</span>
          </div>
          <div class="link-group">
            <h4>关于</h4>
            <span>隐私政策</span>
            <span>服务协议</span>
            <span>联系我们</span>
          </div>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, getCurrentInstance } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import useUserStore from '@/store/modules/user'
import usePermissionStore from '@/store/modules/permission'
import useAppStore from '@/store/modules/app'
import useTagsViewStore from '@/store/modules/tagsView'
import { getAppPath } from '@/utils/huidiandian'
import { isExternal } from '@/utils/validate'
import { getToken } from '@/utils/auth'
import { getCodeImg } from "@/api/login"
import { getConfigKey } from "@/api/system/config"
import { getGuestRouters } from '@/api/menu'
import { VideoPlay, Lightning, Connection, Cpu, User, Lock, CircleCheck, ArrowDown, ArrowRight, Close, Box } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const { proxy } = getCurrentInstance()
const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const permissionStore = usePermissionStore()
const appStore = useAppStore()

const activeCategory = ref('')
const isScrolled = ref(false)
const showLogin = ref(false)
const loading = ref(false)
const captchaEnabled = ref(true)
const registerEnabled = ref(false)
const codeUrl = ref("")

const loginForm = ref({
  username: "",
  password: "",
  rememberMe: false,
  code: "",
  uuid: ""
})

const loginRules = {
  username: [{ required: true, trigger: "blur", message: "请输入账号" }],
  password: [{ required: true, trigger: "blur", message: "请输入密码" }],
  code: [{ required: true, trigger: "change", message: "请输入验证码" }]
}

// 基于路由路径判断是否为首页（参照 user.vue 的 route.path 检测方式）
const isHome = computed(() => {
  const path = route.path
  return path === '/portal' || path === '/portal/' || path.endsWith('/portal') || path.endsWith('/portal/')
})
const isLoggedIn = computed(() => !!userStore.token && userStore.nickName)

/**
 * 计算门户菜单。
 * 仅在游客端路由上下文下读取 sidebarRouters，避免「进入工作台」切换管理端菜单时污染门户顶栏。
 */
const portalMenus = computed(() => {
  if (appStore.terminal !== 'portal') return []
  if (!String(permissionStore.lastTerminalId || '').startsWith('portal@')) return []
  // 过滤掉静态路由（如 /portal 本身、/index、/login 等）后的动态菜单
  const constantPaths = ['/index', '/login', '/register', '/portal', '/portal/', '/404', '/:pathMatch(.*)*']
  return permissionStore.sidebarRouters.filter(r =>
    r.path && !constantPaths.includes(r.path) && !r.hidden
  )
})

onMounted(async () => {
  window.addEventListener('scroll', handleScroll)

  getCode()
  getRegisterConfig()

  // 不再主动 await generateRoutes
  // 由 permission.js 守卫根据路由分流策略自动平衡
})

onUnmounted(() => {
  window.removeEventListener('scroll', handleScroll)
})

function getCode() {
  getCodeImg().then(res => {
    captchaEnabled.value = res.captchaEnabled === undefined ? true : res.captchaEnabled
    if (captchaEnabled.value) {
      codeUrl.value = "data:image/gif;base64," + res.img
      loginForm.value.uuid = res.uuid
    }
  })
}

function getRegisterConfig() {
  getConfigKey("sys.account.registerUser").then(res => {
    registerEnabled.value = res.msg === "true"
  })
}

function handlePortalLogin() {
  proxy.$refs.loginRef.validate(valid => {
    if (valid) {
      loading.value = true
      userStore.login(loginForm.value).then(async () => {
        showLogin.value = false
        loading.value = false
        ElMessage.success("登录成功")
        // 必须 await，确保路由在菜单加载前就注册完毕
        await userStore.getInfo()
        await permissionStore.generateRoutes('portal')
      }).catch(() => {
        loading.value = false
        if (captchaEnabled.value) getCode()
      })
    }
  })
}

function handleEnterWorkbench() {
  // 与 Navbar.handleRoleSwitch 一致：先切终端上下文，再生成路由，避免门户顶栏读到管理端菜单
  appStore.setContext({ appKey: appStore.appKey, terminal: 'admin' })
  permissionStore.generateRoutes('admin').then(() => {
    useTagsViewStore().delAllViews()
    router.push(getAppPath('/index'))
  })
}

function handleEnterUserMode() {
  appStore.setContext({ appKey: appStore.appKey, terminal: 'user' })
  permissionStore.generateRoutes('user').then(() => {
    useTagsViewStore().delAllViews()
    router.push(getAppPath('/user-mode'))
  })
}

function handleLogout() {
  ElMessageBox.confirm('确定注销并退出系统吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    await userStore.logOut()
    appStore.setContext({ appKey: appStore.appKey, terminal: 'portal' })
    await permissionStore.generateRoutes('portal')
  }).catch(() => { })
}

function handleScroll() {
  isScrolled.value = window.scrollY > 20
}

async function handleNavigate(menu) {
  const path = menu.path || ''
  if (!path) return

  // 如果是外链，直接在新窗口打开
  if (isExternal(path)) {
    window.open(path, '_blank')
    return
  }

  // 未登录时不再强制拦截，让 permission.js 和后端去判断页面级权限
  // 如果页面确实需要登录，由于白名单和动态路由处理，已在路由守卫中实现
  /*
  if (!getToken()) {
    showLogin.value = true
    return
  }
  */

  // 如果路由还未注册，先等待注册完毕
  if (permissionStore.sidebarRouters.length <= 5) {
    await permissionStore.generateRoutes('portal')
  }

  // 参照 user.vue 的方式：
  // permission.js 的 extractLeafRoutes 会将路径去除前导 /，
  // 然后挂载为 /portal 的子路由，实际访问路径是 /portal/dynamic/lc_cs/list
  let relativePath = path.startsWith('/') ? path.slice(1) : path
  const targetPath = '/portal/' + relativePath

  router.push(getAppPath(targetPath))
  activeCategory.value = ''
}

/**
 * 处理二级分类悬浮
 */
function handleCategoryHover(child) {
  if (getVisibleChildren(child).length) {
    activeCategory.value = child.path
  }
}

/**
 * 原有的点击处理（如果用户点击二级菜单且没有子项则跳转）已内联至模板 @click
 */

/**
 * 返回菜单标题，防御式取値
 */
function getMenuTitle(menu) {
  return (menu.meta && menu.meta.title) ? menu.meta.title : (menu.name || '')
}

/**
 * 判断是否可以点击跳转（仅菜单类型 'C' 可点击）
 * 目录类型 'M' 不可点击，用于展开子菜单
 * 如果后端未返回 menuType 则用有无子菜单判断
 */
function isClickable(menu) {
  if (menu.menuType === 'C') return true
  if (menu.menuType === 'M' || menu.menuType === 'F') return false
  // 寄退判断：没有可见子菜单 = 可点击的叶子菜单
  return getVisibleChildren(menu).length === 0
}

/**
 * 获取可见子菜单（过滤 hidden）
 */
function getVisibleChildren(menu) {
  if (!menu.children || !menu.children.length) return []
  return menu.children.filter(c => !c.hidden)
}

function goHome() {
  router.push(getAppPath('/portal'))
}

function handleExplore() {
  if (portalMenus.value.length > 0) {
    handleNavigate(portalMenus.value[0])
  } else {
    showLogin.value = true
  }
}
</script>

<style lang="scss" scoped>
.portal-layout-container {
  min-height: 100vh;
  background-color: #ffffff;
  color: #333;
  font-family: "PingFang SC", "Microsoft YaHei", -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
  overflow-x: hidden;
}

/* --- Navbar --- */
.portal-header {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 70px;
  z-index: 1000;
  transition: all 0.3s ease;
  background: #ffffff;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  border-bottom: 1px solid #f1f5f9;

  &.is-scrolled {
    background: rgba(255, 255, 255, 0.98);
    backdrop-filter: blur(15px);
  }

  .header-container {
    max-width: 1320px;
    height: 100%;
    margin: 0 auto;
    padding: 0 24px;
    display: flex;
    align-items: center;
    justify-content: space-between;
  }
}

.logo-area {
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;

  .logo-img {
    width: 32px;
    height: 32px;
  }

  .logo-text {
    font-size: 20px;
    font-weight: 700;
    color: #1a1a1a;
    letter-spacing: -0.5px;
    span { color: #2196F3; }
  }
}

.portal-nav {
  .nav-links {
    display: flex;
    list-style: none;
    gap: 32px;
    margin: 0;
    padding: 0;

    .nav-item {
      position: relative;
      display: flex;
      align-items: center;

      &:hover > .mega-menu {
        display: block;
        animation: navSubIn 0.2s ease-out;
      }

      .nav-link {
        font-size: 15px;
        font-weight: 500;
        color: #1e293b;
        cursor: pointer;
        transition: color 0.2s;
        display: flex;
        align-items: center;
        gap: 6px;
        white-space: nowrap;
        padding: 12px 0; // 适当增加垂直 padding 扩大热区触发范围
        &:hover { color: #2196F3; }
        &.is-dir { cursor: default; }
        &.is-active-home {
          color: #2196F3;
          font-weight: 700;
        }

        .nav-arr {
          font-size: 12px;
          color: #94a3b8;
          transition: transform 0.2s;
        }
      }

      &:hover > .nav-link .nav-arr {
        transform: rotate(180deg);
        color: #2196F3;
      }
    }
  }

  // 大菜单 (仿明道云分栏级联结构)
  .mega-menu {
    display: none;
    position: absolute;
    top: 100%;
    left: 0;
    background: #fff;
    border-radius: 4px;
    box-shadow: 0 10px 40px rgba(0,0,0,0.12);
    border: 1px solid #f1f5f9;
    z-index: 2000;
    margin-top: 8px; // 与 header 的间距

    // 关键修复：添加“隐形桥梁”填补 8px 间隙，防止鼠标下移时 hover 中断
    &::before {
      content: '';
      position: absolute;
      top: -8px;
      left: 0;
      width: 100%;
      height: 8px;
      background: transparent;
    }

    .mega-container {
      display: flex;
      min-width: 220px;
      transition: min-width 0.2s;
      
      &.has-active {
        min-width: 540px; 
      }
    }

    .mega-left {
      width: 220px;
      padding: 12px 0;
      background: #fcfdfe;
      border-right: 1px solid #f1f5f9;

      .mega-category-item {
        position: static; 

        // 选中状态样式
        &.is-active .category-title {
          background: #f1f5f9;
          color: #2196F3;
          font-weight: 600;
          .cat-arr { visibility: visible; }
        }

        .category-title {
          display: flex;
          align-items: center;
          justify-content: space-between;
          padding: 12px 24px;
          font-size: 14px;
          color: #334155;
          cursor: pointer;
          transition: all 0.2s;
          
          &:hover:not(.is-active) {
            background: #f8fafc;
            color: #2196F3;
          }

          .cat-arr {
            font-size: 12px;
            color: #2196F3;
            visibility: hidden;
          }
        }
      }
    }

    .mega-right {
      position: absolute;
      top: 0;
      left: 220px;
      right: 0;
      min-height: 100%;
      background: #fff;
      padding: 16px 24px 24px;
      border-radius: 0 4px 4px 0;
      box-shadow: inset 1px 0 0 #f1f5f9;

      .right-content {
        display: flex;
        flex-direction: column;
        gap: 2px;
      }

      .func-item {
        padding: 10px 12px;
        border-radius: 4px;
        cursor: pointer;
        transition: background 0.2s;

        &:hover {
          background: #f8fafc;
          .func-title { color: #2196F3; }
        }

        .func-title {
          font-size: 14px;
          font-weight: 600;
          color: #1e293b;
          margin-bottom: 2px;
        }
        .func-desc {
          font-size: 12px;
          color: #94a3b8;
        }
      }
    }
  }
}

@keyframes navSubIn {
  from { opacity: 0; transform: translateY(10px); }
  to   { opacity: 1; transform: translateY(0); }
}

.header-auth {
  display: flex;
  align-items: center;
  gap: 16px;

  .login-trigger {
    color: #334155 !important;
    font-size: 14px;
    border: 1px solid #e2e8f0 !important;
    padding: 10px 24px !important;
    border-radius: 4px;
    &:hover { background: #f8fafc !important; }
  }

  .signup-btn {
    padding: 10px 24px;
    font-weight: 600;
    background: #2196f3 !important;
    border: none !important;
    border-radius: 4px !important;
    color: #fff !important;
    font-size: 14px;
    &:hover { background: #1b81d2 !important; }
  }

  .lang-selector {
    display: flex;
    align-items: center;
    gap: 4px;
    color: #666;
    font-size: 14px;
    margin-left: 8px;
    cursor: pointer;
    &:hover { color: #333; }
  }
}

.user-greeting {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 12px;
  border-radius: 100px;
  background: #f1f5f9;
  transition: 0.3s;
  .nick-name { font-weight: 600; font-size: 14px; color: #333; }
}

/* --- Hero Section --- */
.hero-wrapper {
  background: linear-gradient(to bottom, #fcfdff 0%, #ffffff 100%);
}

.hero-section {
  padding: 160px 24px 80px;
  max-width: 1200px;
  margin: 0 auto;
  text-align: center;

  h1 {
    font-size: 56px;
    font-weight: 800;
    color: #1a1a1a;
    margin-bottom: 48px;
    letter-spacing: -1px;
    line-height: 1.2;
  }

  .hero-actions {
    display: flex;
    justify-content: center;
    gap: 20px;
    margin-bottom: 80px;

    .cta-btn {
      height: 56px;
      padding: 0 44px;
      font-size: 17px;
      font-weight: 600;
      border-radius: 4px;
      
      &.primary {
        background: #2196F3;
        border: none;
        color: #fff;
        box-shadow: 0 4px 14px rgba(33, 150, 243, 0.25);
      }
      &.secondary {
        background: #fff;
        border: 1px solid #d1d5db;
        color: #374151;
        &:hover { background: #f9fafb; border-color: #9ca3af; }
      }
    }
  }
}

.hero-banner {
  margin-top: 40px;
  
  .banner-card {
    background: #fff;
    border-radius: 20px;
    padding: 60px 40px 0;
    box-shadow: 0 20px 80px rgba(0,0,0,0.06);
    border: 1px solid #f1f5f9;
    
    .card-header {
      margin-bottom: 40px;
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 12px;

      .hap-logo {
        display: flex;
        align-items: center;
        gap: 8px;
        color: #2196F3;
        font-weight: 800;
        font-size: 24px;
        .cube-icon { font-size: 32px; }
      }

      h2 {
        font-size: 36px;
        font-weight: 800;
        color: #1a1a1a;
        margin: 0;
      }
    }

    .banner-image {
      max-width: 1000px;
      margin: 0 auto;
      img {
        width: 100%;
        display: block;
        border-radius: 12px 12px 0 0;
        box-shadow: 0 -10px 40px rgba(0,0,0,0.04);
      }
    }
  }
}

/* --- Features Section --- */
.features-section {
  padding: 120px 24px;
  max-width: 1200px;
  margin: 0 auto;

  .section-title {
    text-align: center;
    margin-bottom: 64px;
    h2 { font-size: 36px; font-weight: 800; color: #1a1a1a; margin-bottom: 20px; }
    p { font-size: 18px; color: #666; }
  }
}

.features-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 48px;

  .feature-card {
    padding: 40px;
    border-radius: 16px;
    background: #fff;
    transition: all 0.3s ease;
    border: 1px solid transparent;

    &:hover {
      box-shadow: 0 10px 30px rgba(0,0,0,0.04);
      transform: translateY(-5px);
      border-color: #f3f4f6;
    }

    .f-icon {
      width: 56px;
      height: 56px;
      border-radius: 12px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 28px;
      margin-bottom: 24px;
      &.blue { background: #e3f2fd; color: #2196F3; }
      &.purple { background: #f3e5f5; color: #9c27b0; }
      &.teal { background: #e0f2f1; color: #009688; }
    }

    h3 { font-size: 21px; font-weight: 700; margin-bottom: 14px; color: #1a1a1a; }
    p { font-size: 15px; color: #666; line-height: 1.7; }
  }
}

/* --- Inner Page Area --- */
/* Header 固定定位高 70px，主内容必须偏移相同高度 */
.portal-main {
  padding-top: 70px;
}

.inner-page-container {
  width: 100%;
  min-height: calc(100vh - 70px);
  padding: 0;
  background: #f5f7fa;
  overflow: auto;
}

/* --- Footer --- */
.portal-footer {
  padding: 100px 24px;
  background-color: #ffffff;
  border-top: 1px solid #f1f5f9;

  .footer-wrap {
    max-width: 1200px;
    margin: 0 auto;
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
  }

  .footer-left {
    .footer-logo { font-size: 22px; font-weight: 800; color: #1a1a1a; margin-bottom: 20px; }
    p { color: #94a3b8; font-size: 14px; }
  }

  .footer-links {
    display: flex;
    gap: 80px;
    
    .link-group {
      h4 { font-size: 16px; font-weight: 700; color: #1a1a1a; margin-bottom: 24px; }
      span { display: block; color: #64748b; font-size: 14px; margin-bottom: 12px; cursor: pointer; transition: color 0.2s; &:hover { color: #2196F3; } }
    }
  }
}

/* --- Transitions --- */
.fade-slide-enter-active, .fade-slide-leave-active { transition: all 0.4s ease; }
.fade-slide-enter-from { opacity: 0; transform: translateY(20px); }
.fade-slide-leave-to { opacity: 0; transform: translateY(-20px); }

.mgr-16 { margin-right: 16px; }
</style>

<style lang="scss">
/* --- Login Dialog Styles --- */
.p-login-dialog.el-dialog {
  background: #ffffff !important;
  border-radius: 8px !important;
  box-shadow: 0 20px 50px rgba(0,0,0,0.1) !important;
  .el-dialog__header { display: none; }
  
  .login-dialog-body {
    padding: 48px 40px;
    position: relative;
    
    .dialog-close {
      position: absolute;
      top: 24px;
      right: 24px;
      color: #cbd5e1;
      cursor: pointer;
      font-size: 20px;
      transition: color 0.2s;
      &:hover { color: #64748b; }
    }

    .login-header {
      text-align: center;
      margin-bottom: 40px;
      .dialog-title { font-size: 26px; font-weight: 700; color: #1e293b; margin-bottom: 10px; }
      .dialog-subtitle { font-size: 15px; color: #64748b; }
    }

    .login-form {
      .el-input__wrapper {
        height: 50px;
        background: #f8fafc !important;
        box-shadow: none !important;
        border: 1px solid #e2e8f0 !important;
        border-radius: 6px;
        padding-left: 16px;
        &.is-focus { border-color: #2196F3 !important; }
        .el-input__inner { font-size: 15px; }
      }

      .captcha-container {
        display: flex;
        gap: 12px;
        .login-code {
          width: 120px;
          height: 50px;
          border-radius: 6px;
          overflow: hidden;
          border: 1px solid #e2e8f0;
          cursor: pointer;
          img { width: 100%; height: 100%; object-fit: cover; }
        }
      }

      .form-actions {
        display: flex;
        justify-content: space-between;
        margin: 20px 0 32px;
        font-size: 14px;
        .link-type { color: #2196F3; cursor: pointer; text-decoration: none; font-weight: 500; &:hover { text-decoration: underline; } }
      }

      .login-btn {
        width: 100%;
        height: 54px;
        font-size: 16px;
        font-weight: 700;
        background: #2196F3;
        border: none;
        border-radius: 4px;
        color: #fff;
        &:hover { background: #1E88E5; }
      }
    }
  }
}
</style>
