<template>
  <div class="login-container">
    <!-- Left Side: Visuals -->
    <div class="login-left">
      <div class="login-background">
        <!-- Background image set in SCSS -->
      </div>
      <div class="welcome-text">
        <h2>欢迎使用</h2>
        <p>{{ title }}</p>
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
import Cookies from "js-cookie"
import { encrypt, decrypt } from "@/utils/jsencrypt"
import useUserStore from '@/store/modules/user'
import defaultSettings from '@/settings'

const title = ref(import.meta.env.VITE_APP_TITLE)
const footerContent = defaultSettings.footerContent
const userStore = useUserStore()
const route = useRoute()
const router = useRouter()
const { proxy } = getCurrentInstance()

const loginForm = ref({
  username: "",
  password: "",
  rememberMe: false,
  code: "",
  uuid: ""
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

watch(route, (newRoute) => {
  redirect.value = newRoute.query && newRoute.query.redirect
}, { immediate: true })

function handleLogin() {
  proxy.$refs.loginRef.validate(valid => {
    if (valid) {
      loading.value = true
      if (loginForm.value.rememberMe) {
        Cookies.set("username", loginForm.value.username, { expires: 30 })
        Cookies.set("password", encrypt(loginForm.value.password), { expires: 30 })
        Cookies.set("rememberMe", loginForm.value.rememberMe, { expires: 30 })
      } else {
        Cookies.remove("username")
        Cookies.remove("password")
        Cookies.remove("rememberMe")
      }
      userStore.login(loginForm.value).then(() => {
        const query = route.query
        const otherQueryParams = Object.keys(query).reduce((acc, cur) => {
          if (cur !== "redirect") {
            acc[cur] = query[cur]
          }
          return acc
        }, {})
        router.push({ path: redirect.value || "/", query: otherQueryParams })
      }).catch(() => {
        loading.value = false
        if (captchaEnabled.value) {
          getCode()
        }
      })
    }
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

getCode()
getCookie()
getSystemName()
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
  background: #f0f2f5;
  overflow: hidden;
  display: flex;
  flex-direction: column;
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

    &::after {
      content: "";
      position: absolute;
      top: 0;
      left: 0;
      width: 100%;
      height: 100%;
      background: linear-gradient(to bottom, rgba(15, 23, 42, 0.05), rgba(15, 23, 42, 0.45)); // Slate-900 based deep overlay
    }
  }

  .welcome-text {
    position: relative;
    z-index: 10;
    text-align: center;
    color: #ffffff;
    text-shadow: 0 2px 4px rgba(0, 0, 0, 0.2);

    h2 {
      font-size: 48px;
      font-weight: 800;
      margin-bottom: 20px;
      color: #ffffff;
    }

    p {
      font-size: 24px;
      color: rgba(255, 255, 255, 0.9);
      font-weight: 300;
    }
  }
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
