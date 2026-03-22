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
            <li v-for="menu in guestMenus" :key="menu.path" class="nav-item">
              <a @click="handleNavigate(menu)">{{ menu.meta?.title || menu.name }}</a>
            </li>
          </ul>
        </nav>

        <div class="header-auth">
          <template v-if="isLoggedIn">
            <el-button type="primary" class="enter-btn mgr-16" round @click="router.push('/index')">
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
                  <el-dropdown-item @click="router.push('/user-mode')">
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

        <!-- Render Child Components (Dynamic Pages) -->
        <div v-else class="inner-page-container">
          <router-view v-slot="{ Component }">
            <transition name="fade-slide" mode="out-in">
              <component :is="Component" />
            </transition>
          </router-view>
        </div>
      </Transition>
    </main>

    <!-- Footer -->
    <footer class="portal-footer">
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
import { getToken } from '@/utils/auth'
import { getCodeImg } from "@/api/login"
import { getConfigKey } from "@/api/system/config"
import { VideoPlay, Lightning, Connection, Cpu, User, Lock, CircleCheck, ArrowDown, Close, Box } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const { proxy } = getCurrentInstance()
const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const permissionStore = usePermissionStore()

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

const isHome = computed(() => route.path === '/portal' || route.path === '/portal/')
const isLoggedIn = computed(() => !!userStore.token && userStore.nickName)

const guestMenus = computed(() => {
  return permissionStore.sidebarRouters.filter(r => r.path !== '/portal' && !r.hidden)
})

onMounted(() => {
  window.addEventListener('scroll', handleScroll)
  
  getCode()
  getRegisterConfig()
  
  if (getToken() && !userStore.nickName) {
    userStore.getInfo()
  }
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
      userStore.login(loginForm.value).then(() => {
        showLogin.value = false
        loading.value = false
        ElMessage.success("登录成功")
        userStore.getInfo().then(() => {
           permissionStore.generateRoutes('portal')
        })
      }).catch(() => {
        loading.value = false
        if (captchaEnabled.value) getCode()
      })
    }
  })
}

function handleLogout() {
  userStore.logOut().then(() => {
    location.reload()
  })
}

function handleScroll() {
  isScrolled.value = window.scrollY > 20
}

function handleNavigate(menu) {
  router.push(menu.path.startsWith('/') ? menu.path : `/portal/${menu.path}`)
}

function goHome() {
  router.push('/portal')
}

function handleExplore() {
  if (guestMenus.value.length > 0) {
    handleNavigate(guestMenus.value[0])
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
  background: transparent;

  &.is-scrolled {
    background: rgba(255, 255, 255, 0.95);
    backdrop-filter: blur(10px);
    box-shadow: 0 2px 10px rgba(0,0,0,0.05);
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
    gap: 40px;
    margin: 0;
    padding: 0;

    .nav-item a {
      font-size: 15px;
      font-weight: 500;
      color: #333;
      cursor: pointer;
      transition: color 0.2s;
      &:hover { color: #2196F3; }
    }
  }
}

.header-auth {
  display: flex;
  align-items: center;
  gap: 16px;

  .login-trigger {
    color: #333 !important;
    font-weight: 500;
    font-size: 15px;
    &:hover { color: #2196F3 !important; }
  }

  .signup-btn {
    padding: 10px 24px;
    font-weight: 600;
    background: #2196F3 !important;
    border: none !important;
    border-radius: 4px !important;
    font-size: 15px;
    &:hover { background: #1E88E5 !important; }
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
.inner-page-container {
  padding-top: 70px;
  min-height: calc(100vh - 70px);
  background: #f8fafc;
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
