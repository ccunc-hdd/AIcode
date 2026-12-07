<template>
  <div class="login-container">
    <!-- Left Side: Visuals -->
    <div class="login-left">
      <div class="login-background"></div>
      <div class="welcome-content">
        <div class="glass-card animate__animated animate__fadeInUp">
          <div class="welcome-badge">
            <a v-if="websiteUrl" :href="websiteUrl" target="_blank" class="badge-link">{{ websiteTitle }}</a>
            <span v-else>{{ websiteTitle }}</span>
          </div>
          <h2 class="animate__animated animate__fadeInUp animate__delay-1s">欢迎使用</h2>
          <p class="animate__animated animate__fadeInUp animate__delay-2s">{{ title }}</p>
          <div class="welcome-features animate__animated animate__fadeInUp animate__delay-3s">
<!--            <span class="feature-item"><svg-icon icon-class="chart" /> 智能分析</span>-->
<!--            <span class="feature-item"><svg-icon icon-class="build" /> 低代码开发</span>-->
<!--            <span class="feature-item"><svg-icon icon-class="lock" /> 安全可靠</span>-->
          </div>
        </div>
      </div>
      <!-- Decorative decorative elements -->
      <div class="floating-circles">
        <div class="circle c1"></div>
        <div class="circle c2"></div>
        <div class="circle c3"></div>
      </div>
    </div>

    <!-- Right Side: Login Form -->
    <div class="login-right">
      <div class="login-form-container">
        <div class="login-header">
          <div class="logo-container">
            <!-- Placeholder or Logo if you want -->
          </div>
          <h3 class="title">{{ title }}</h3>
          <p class="subtitle">欢迎回来，请登录您的账户</p>
        </div>

        <el-form ref="loginRef" :model="loginForm" :rules="loginRules" class="login-form">
          <el-form-item prop="appId" v-if="!isSubApp">
            <el-select v-model="loginForm.appId" placeholder="请选择登录的应用 (不选默认为主应用)" clearable filterable size="large"
              style="width: 100%" @change="handleAppChange">
              <template #prefix><svg-icon icon-class="build" class="el-input__icon input-icon" /></template>
              <el-option label="主管理系统" value="" />
              <el-option v-for="item in appOptions" :key="item.appId" :label="item.appName" :value="item.appKey">
                <span style="float: left">{{ item.appName }}</span>
                <span style="float: right; color: #9ca3af; font-size: 12px; margin-left: 10px">{{ item.appKey }}</span>
              </el-option>
            </el-select>
          </el-form-item>

          <el-form-item prop="username">
            <el-input v-model="loginForm.username" type="text" size="large" auto-complete="off" placeholder="账号">
              <template #prefix><svg-icon icon-class="user" class="el-input__icon input-icon" /></template>
            </el-input>
          </el-form-item>

          <el-form-item prop="password">
            <el-input v-model="loginForm.password" type="password" size="large" auto-complete="off" placeholder="密码"
              @keyup.enter="handleLogin">
              <template #prefix><svg-icon icon-class="password" class="el-input__icon input-icon" /></template>
            </el-input>
          </el-form-item>

          <el-form-item prop="code" v-if="captchaEnabled">
            <div class="captcha-container">
              <el-input v-model="loginForm.code" size="large" auto-complete="off" placeholder="验证码"
                class="captcha-input" @keyup.enter="handleLogin">
                <template #prefix><svg-icon icon-class="validCode" class="el-input__icon input-icon" /></template>
              </el-input>
              <div class="login-code">
                <img :src="codeUrl" @click="getCode" class="login-code-img" title="点击刷新验证码" />
              </div>
            </div>
          </el-form-item>

          <div class="form-actions">
            <el-checkbox v-model="loginForm.rememberMe">记住密码</el-checkbox>
            <router-link v-if="register" class="link-type" :to="'/register'">立即注册</router-link>
          </div>

          <el-form-item style="width:100%; margin-top: 24px;">
            <el-button :loading="loading" size="large" type="primary" class="login-btn" @click.prevent="handleLogin">
              <span v-if="!loading">登 录</span>
              <span v-else>登 录 中...</span>
            </el-button>
          </el-form-item>
        </el-form>

        <div class="el-login-footer">
          <span>{{ footerContent }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { getCodeImg } from "@/api/login"
import { getConfigKey } from "@/api/system/config"
import { listActiveApp } from "@/api/system/app"
import Cookies from "js-cookie"
import { encrypt, decrypt } from "@/utils/jsencrypt"
import useUserStore from '@/store/modules/user'
import useSettingsStore from '@/store/modules/settings'
import defaultSettings from '@/settings'
import { getAppPath } from '@/utils/huidiandian'
import { getCleanRedirectTarget, isLoginPagePath } from '@/utils/routeContext'

const title = ref(import.meta.env.VITE_APP_TITLE)
const userStore = useUserStore()
const settingsStore = useSettingsStore()
const footerContent = computed(() => settingsStore.footerContent || defaultSettings.footerContent)
const route = useRoute()
const router = useRouter()
const { proxy } = getCurrentInstance()

const loginForm = ref({
  username: "",
  password: "",
  rememberMe: false,
  code: "",
  uuid: "",
  appId: ""
})

const loginRules = {
  username: [{ required: true, trigger: "blur", message: "请输入您的账号" }],
  password: [{ required: true, trigger: "blur", message: "请输入您的密码" }],
  code: [{ required: true, trigger: "change", message: "请输入验证码" }]
}

const codeUrl = ref("")
const loading = ref(false)
const captchaEnabled = ref(false)
const register = ref(false)
const redirect = ref(undefined)
const appOptions = ref([])

const isSubApp = computed(() => {
  return route.path.startsWith('/app/') || !!route.params.appKey
})

watch(route, (newRoute) => {
  redirect.value = getCleanRedirectTarget(newRoute) || undefined
}, { immediate: true })

function handleLogin() {
  proxy.$refs.loginRef.validate(valid => {
    if (valid) {
      loading.value = true
      if (loginForm.value.rememberMe) {
        Cookies.set("username", loginForm.value.username, { expires: 30, path: '/' })
        Cookies.set("password", encrypt(loginForm.value.password), { expires: 30, path: '/' })
        Cookies.set("rememberMe", loginForm.value.rememberMe, { expires: 30, path: '/' })
      } else {
        Cookies.remove("username", { path: '/' })
        Cookies.remove("password", { path: '/' })
        Cookies.remove("rememberMe", { path: '/' })
      }

      // 登录会话绑定的 appId 必须是 appKey（与 X-App-Id / 数据源标识一致）
      const pathAppKey = route.params.appKey || (route.path.match(/^\/app\/([^/]+)/) || [])[1]
      if (isSubApp.value && pathAppKey) {
        loginForm.value.appId = pathAppKey
        sessionStorage.setItem('App-Id', pathAppKey)
      } else if (loginForm.value.appId) {
        sessionStorage.setItem('App-Id', loginForm.value.appId)
      } else if (!isSubApp.value) {
        sessionStorage.removeItem('App-Id')
      }

      userStore.login(loginForm.value).then(() => {
        const query = route.query
        const otherQueryParams = Object.keys(query).reduce((acc, cur) => {
          if (cur !== "redirect") {
            acc[cur] = query[cur]
          }
          return acc
        }, {})

        // 优先从路由路径提取 appKey（最可靠），再 fallback 到 sessionStorage
        let currentAppId = sessionStorage.getItem('App-Id')
        const appPathMatch = route.path.match(/^\/app\/([^/]+)/)
        if (appPathMatch) {
          currentAppId = appPathMatch[1]
          sessionStorage.setItem('App-Id', currentAppId)
        }
        if (currentAppId) {
          sessionStorage.setItem('Login-App-Id', currentAppId)
        } else {
          sessionStorage.removeItem('Login-App-Id')
        }

        // 计算目标路径（递归解包清洗掉可能存在的深层嵌套 /login?redirect=）
        let targetPath = getCleanRedirectTarget(query.redirect) || ''

        // 【核心修复】如果在子应用模式下，redirect 却是主应用路径（如 /index），自动补全前缀
        if (currentAppId && targetPath && targetPath.startsWith('/') && !targetPath.startsWith('/app/')) {
          // 排除掉外部链接
          if (!targetPath.startsWith('http')) {
             targetPath = `/app/${currentAppId}${targetPath}`
          }
        }

        // 如果最终跳转路径为空、指向登录页、或指向了其他应用的路径（安全性校验），则回退到当前应用首页
        const defaultPath = currentAppId ? `/app/${currentAppId}/index` : "/"
        if (!targetPath || isLoginPagePath(targetPath) || (currentAppId && !targetPath.startsWith(`/app/${currentAppId}`))) {
          targetPath = defaultPath
        }

        // 根据系统配置处理登录跳转和首页页签
        Promise.all([
          getConfigKey("sys.login.jump"),
          getConfigKey("sys.home.tab"),
          getConfigKey("sys.login.jump.url")
        ]).then(([jumpRes, tabRes, urlRes]) => {
          const loginJump = jumpRes.msg || '启用'
          const homeTab = tabRes.msg || '显示'
          const jumpUrl = urlRes.msg || ''

          sessionStorage.setItem(`sys_login_jump_${currentAppId || '_MAIN_'}`, loginJump)
          sessionStorage.setItem(`sys_home_tab_${currentAppId || '_MAIN_'}`, homeTab)
          sessionStorage.setItem(`sys_login_jump_url_${currentAppId || '_MAIN_'}`, jumpUrl)

          // 如果登录跳转配置为"启用"且指定了跳转网址，则跳转到该网址
          if (loginJump === '启用' && jumpUrl) {
            // 子应用模式下，相对路径自动补上前缀
            let finalUrl = jumpUrl
            const currentAppId = sessionStorage.getItem('App-Id')
            if (currentAppId && jumpUrl.startsWith('/') && !jumpUrl.startsWith('/app/') && !jumpUrl.startsWith('http')) {
              finalUrl = '/app/' + currentAppId + jumpUrl
            }
            window.location.href = finalUrl
            return
          }

          // 如果登录跳转配置为"不启用"，忽略 redirect 参数
          if (loginJump === '不启用') {
            targetPath = defaultPath
          }

          router.push({ path: targetPath || defaultPath, query: otherQueryParams })
        }).catch(() => {
          router.push({ path: targetPath || defaultPath, query: otherQueryParams })
        })
      }).catch(() => {
        loading.value = false
        if (captchaEnabled.value) {
          getCode()
        }
      })
    }
  })
}

function handleAppChange(val) {
  // val 即为 appKey；切换后刷新验证码与系统名称（与目标库配置一致）
  if (val) {
    sessionStorage.setItem('App-Id', val)
  } else {
    sessionStorage.removeItem('App-Id')
  }
  getCode()
  getSystemName()
  getWebsiteConfig()
}

function getAppList() {
  if (isSubApp.value) return
  listActiveApp().then(res => {
    appOptions.value = res.data
  })
}

function getCode() {
  getCodeImg().then(res => {
    captchaEnabled.value = res.captchaEnabled === undefined ? true : res.captchaEnabled
    if (captchaEnabled.value) {
      codeUrl.value = "data:image/gif;base64," + res.img
      loginForm.value.uuid = res.uuid
    }
  })
}

function getSystemName() {
  getConfigKey("sys.index.title").then(res => {
    if (res.msg) {
      title.value = res.msg
      // 同步修改浏览器页面标题
      document.title = res.msg
    }
  })
}

function getCookie() {
  const username = Cookies.get("username")
  const password = Cookies.get("password")
  const rememberMe = Cookies.get("rememberMe")
  loginForm.value = {
    username: username === undefined ? loginForm.value.username : username,
    password: password === undefined ? loginForm.value.password : decrypt(password),
    rememberMe: rememberMe === undefined ? false : Boolean(rememberMe)
  }
}

const websiteTitle = ref("Official Version")
const websiteUrl = ref("")

function getWebsiteConfig() {
  getConfigKey("sys.website.title").then(res => {
    if (res.msg) {
      websiteTitle.value = res.msg
    }
  })
  getConfigKey("sys.website.url").then(res => {
    if (res.msg) {
      // 子应用下相对路径补全 /app/:appKey，外链与已含前缀路径保持不变
      websiteUrl.value = getAppPath(res.msg)
    }
  })
}

// 子应用登录页：先同步 App-Id，再拉系统默认信息/验证码/布局配置，避免 request 默认带 _MAIN_ 打到主库
const pathAppKey = route.params.appKey || (route.path.match(/^\/app\/([^/]+)/) || [])[1]
if (isSubApp.value && pathAppKey) {
  sessionStorage.setItem('App-Id', pathAppKey)
}

getCode()
getCookie()
getSystemName()
getAppList()
getWebsiteConfig()
// 加载布局配置中的 footerContent（与布局抽屉保存的 sys.index.layoutSet 对齐）
settingsStore.getLayoutSettings()
</script>

<style lang='scss' scoped>
// Variables
$primary-color: #1890ff;
$primary-gradient: linear-gradient(135deg, #1890ff 0%, #36cfc9 100%);

.login-container {
  display: flex;
  height: 100vh;
  width: 100vw;
  overflow: hidden;
  font-family: 'Inter', -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
}

// Left Side - Visuals
.login-left {
  position: relative;
  flex: 1.5;
  background: #f8fafc;
  overflow: hidden;
  display: flex;
  justify-content: center;
  align-items: center;

  .login-background {
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    z-index: 0;
    background-image: url("../assets/images/login-saas-hd.png");
    background-size: cover;
    background-position: center;
    transition: transform 10s ease-in-out;
    animation: panBackground 24s infinite alternate linear;

    &::after {
      content: "";
      position: absolute;
      top: 0;
      left: 0;
      width: 100%;
      height: 100%;
      background: radial-gradient(circle at center, rgba(255, 255, 255, 0.2) 0%, rgba(241, 245, 249, 0.6) 100%);
    }
  }

  .welcome-content {
    position: relative;
    z-index: 10;
    width: 80%;
    max-width: 600px;
  }

  .glass-card {
    background: rgba(255, 255, 255, 0.7);
    backdrop-filter: blur(20px) saturate(180%);
    -webkit-backdrop-filter: blur(20px) saturate(180%);
    border: 1px solid rgba(255, 255, 255, 0.5);
    border-radius: 32px;
    padding: 60px 40px;
    box-shadow:
      0 10px 15px -3px rgba(0, 0, 0, 0.05),
      0 20px 40px -4px rgba(0, 0, 0, 0.08);
    text-align: center;
    transform-style: preserve-3d;
    perspective: 1000px;
    animation: float 6s ease-in-out infinite;

    .welcome-badge {
      display: inline-block;
      padding: 6px 16px;
      background: rgba(24, 144, 255, 0.08);
      border: 1px solid rgba(24, 144, 255, 0.15);
      border-radius: 100px;
      color: #1890ff;
      font-size: 14px;
      font-weight: 700;
      letter-spacing: 0.5px;
      text-transform: uppercase;
      margin-bottom: 24px;

      .badge-link {
        color: inherit;
        text-decoration: none;
        &:hover {
          text-decoration: underline;
        }
      }
    }

    h2 {
      font-size: 56px;
      font-weight: 900;
      margin-bottom: 16px;
      letter-spacing: -1.5px;
      background: linear-gradient(135deg, #1e293b 0%, #334155 100%);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
    }

    p {
      font-size: 22px;
      color: #475569;
      margin-bottom: 40px;
      font-weight: 500;
    }

    .welcome-features {
      display: flex;
      justify-content: center;
      gap: 20px;

      .feature-item {
        display: flex;
        align-items: center;
        gap: 8px;
        color: #64748b;
        font-size: 14px;
        background: white;
        padding: 10px 20px;
        border-radius: 14px;
        box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05);
        border: 1px solid rgba(226, 232, 240, 0.8);
        transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

        &:hover {
          background: #f8fafc;
          border-color: #1890ff;
          color: #1890ff;
          transform: translateY(-3px) scale(1.05);
          box-shadow: 0 10px 15px -3px rgba(24, 144, 255, 0.15);
        }

        .svg-icon {
          font-size: 18px;
          color: #1890ff;
        }
      }
    }
  }

  .floating-circles {
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    pointer-events: none;

    .circle {
      position: absolute;
      border-radius: 50%;
      background: radial-gradient(circle, rgba(24, 144, 255, 0.15) 0%, transparent 70%);
      filter: blur(40px);
      z-index: 1;
    }

    .c1 { width: 450px; height: 450px; top: -150px; left: -150px; animation: move 25s infinite alternate; }
    .c2 { width: 350px; height: 350px; bottom: 0; right: -80px; background: radial-gradient(circle, rgba(54, 207, 201, 0.12) 0%, transparent 70%); animation: move 18s infinite alternate-reverse; }
    .c3 { width: 300px; height: 300px; top: 15%; right: 5%; background: radial-gradient(circle, rgba(139, 92, 246, 0.08) 0%, transparent 70%); animation: move 14s infinite alternate; }
  }
}

@keyframes float {
  0%, 100% { transform: translateY(0) rotateX(0); }
  50% { transform: translateY(-20px) rotateX(2deg); }
}

@keyframes panBackground {
  0% { transform: scale(1) translate(0, 0); }
  100% { transform: scale(1.1) translate(-2%, -2%); }
}

@keyframes move {
  0% { transform: translate(0, 0); }
  100% { transform: translate(50px, 50px); }
}


// Right Side - Form
.login-right {
  flex: 1;
  background: white;
  display: flex;
  justify-content: center;
  align-items: center;
  position: relative;
  z-index: 10;
  box-shadow: -10px 0 30px rgba(0, 0, 0, 0.05);
}

.login-form-container {
  width: 400px;
  max-width: 85%;
  animation: slideInRight 0.8s cubic-bezier(0.2, 0.8, 0.2, 1);
}

@keyframes slideInRight {
  from {
    opacity: 0;
    transform: translateX(30px);
  }

  to {
    opacity: 1;
    transform: translateX(0);
  }
}

.login-header {
  margin-bottom: 40px;

  .title {
    margin: 0;
    font-size: 32px;
    font-weight: 700;
    color: #1f2937;
    margin-bottom: 8px;
  }

  .subtitle {
    margin: 0;
    font-size: 15px;
    color: #6b7280;
  }
}

.login-form {
  ::v-deep .el-form-item__content {
    line-height: 48px;
  }

  ::v-deep .el-input {
    .el-input__wrapper {
      height: 48px;
      padding-left: 12px;
      border-radius: 8px;
      background: #f9fafb;
      box-shadow: 0 0 0 1px #e5e7eb inset;

      &.is-focus {
        box-shadow: 0 0 0 1px $primary-color inset !important;
        background: #fff;
      }
    }

    .el-input__prefix {
      display: flex;
      align-items: center;
    }
  }

  .input-icon {
    height: 20px;
    width: 20px;
    color: #9ca3af;
  }
}

.captcha-container {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;

  .captcha-input {
    flex: 1;
    margin-right: 12px;
  }

  .login-code {
    width: 120px;
    height: 48px;
    border-radius: 8px;
    overflow: hidden;
    cursor: pointer;
    box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);

    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }
  }
}

.form-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 32px;

  .link-type {
    color: $primary-color;
    text-decoration: none;
    font-size: 14px;
    font-weight: 500;

    &:hover {
      text-decoration: underline;
    }
  }
}

.login-btn {
  width: 100%;
  height: 48px;
  font-size: 16px;
  letter-spacing: 2px;
  font-weight: 600;
  border-radius: 8px;
  border: none;
  background: $primary-gradient;
  box-shadow: 0 10px 20px rgba(24, 144, 255, 0.2);
  transition: all 0.3s;

  &:hover,
  &:focus {
    transform: translateY(-2px);
    box-shadow: 0 15px 25px rgba(24, 144, 255, 0.3);
  }
}

.el-login-footer {
  margin-top: 60px;
  text-align: center;
  color: #9ca3af;
  font-size: 12px;
}

@media (max-width: 900px) {
  .login-left {
    display: none;
  }

  .login-right {
    background: #f9fafb;

    .login-form-container {
      background: white;
      padding: 40px;
      border-radius: 16px;
      box-shadow: 0 10px 30px rgba(0, 0, 0, 0.05);
    }
  }
}
</style>
