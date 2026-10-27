<template>
  <!-- 游客端头部模板：顶部导航 + banner（登录弹窗） -->
  <div class="hero-nav-wrapper">
    <!-- 导航栏 -->
    <header class="top-navbar">
      <div class="navbar-inner">
        <div class="navbar-left" @click="goHome">
          <span class="system-logo">
            <img v-if="siteConf.logo" :src="siteConf.logo" alt="logo" class="logo-img" />
            <i v-else class="fa-solid fa-graduation-cap"></i>
          </span>
          <span class="system-name">{{ siteConf.siteName || '' }}</span>
        </div>
        <nav class="navbar-menu">
          <!-- 首页 -->
          <div class="nav-item" @mouseenter="showDropdown('home')" @mouseleave="hideDropdown">
            <span class="nav-label" @click="goHome">
              <i class="fa-solid fa-house"></i> 首页
            </span>
          </div>
          <!-- 内容发布（下拉全部栏目） -->
          <div class="nav-item" v-if="navMode === 'menu'" @mouseenter="showDropdown('pub')" @mouseleave="hideDropdown">
            <span class="nav-label">
              <i class="fa-solid fa-folder-open"></i> 内容发布
              <i class="fa-solid fa-chevron-down nav-arrow"></i>
            </span>
            <div class="dropdown-panel" :class="{ 'dropdown-visible': dropdownKey === 'pub' }">
              <div class="dropdown-item" v-for="(cat, ci) in nrfbCategories" :key="ci" @click="goCategory(cat)">
                <i class="fa-solid fa-circle"></i> {{ cat.name }}
              </div>
            </div>
          </div>
          <!-- 游客端可见菜单（前5个）/ 无配置时内容发布一级栏目前5 -->
          <div class="nav-item" v-for="(menu, mi) in showNavItems" :key="'n' + mi"
               @mouseenter="showDropdown('m' + mi)" @mouseleave="hideDropdown">
            <span class="nav-label" @click="goGuestMenu(menu)">
              <i :class="menu.icon"></i> {{ menu.label }}
              <i v-if="menu.children && menu.children.length" class="fa-solid fa-chevron-down nav-arrow"></i>
            </span>
            <div v-if="menu.children && menu.children.length" class="dropdown-panel"
                 :class="{ 'dropdown-visible': dropdownKey === 'm' + mi }">
              <div class="dropdown-item" v-for="(sub, si) in menu.children" :key="si" @click="goGuestMenu(sub)">
                <i :class="sub.icon"></i> {{ sub.label }}
              </div>
            </div>
          </div>
        </nav>
        <div class="navbar-actions">
          <template v-if="!isLoggedIn">
            <button class="btn-login" @click="showLogin = true">
              <i class="fa-solid fa-sign-in-alt"></i> 登录
            </button>
            <button class="btn-register" @click="goRegister">
              <i class="fa-solid fa-user-plus"></i> 注册
            </button>
          </template>
          <template v-else>
            <span class="user-nick"><i class="fa-solid fa-circle-user"></i> {{ nickName || '用户' }}</span>
            <button class="btn-login" @click="goUserCenter">
              <i class="fa-solid fa-user"></i> 个人中心
            </button>
            <button class="btn-register" @click="handleLogout">
              <i class="fa-solid fa-right-from-bracket"></i> 退出
            </button>
          </template>
        </div>
      </div>
    </header>

    <!-- banner 区域 -->
    <section class="hero-section">
      <div class="hero-bg-grid"></div>
      <div class="hero-particles" v-for="i in 14" :key="'p' + i" :style="getParticleStyle(i)"></div>
      <div class="hero-left">
        <h1 class="hero-title">{{ siteConf.bannerTitle || '在线学习考试系统' }}</h1>
        <p class="hero-subtitle">{{ siteConf.bannerSubtitle || '企业培训与考试一体化解决方案' }}</p>
        <div class="hero-buttons" v-if="bannerCats.length >= 2">
          <button class="btn-hero-primary" @click="goCategory(bannerCats[0])">
            <i class="fa-solid fa-book-open"></i> {{ bannerCats[0].name }}
          </button>
          <button class="btn-hero-secondary" @click="goCategory(bannerCats[1])">
            <i class="fa-solid fa-pen-to-square"></i> {{ bannerCats[1].name }}
          </button>
        </div>
      </div>
      <div class="hero-right">
        <div class="tech-animation">
          <div class="orbit orbit-1"></div>
          <div class="orbit orbit-2"></div>
          <div class="orbit orbit-3"></div>
          <div class="core-sphere">
            <i class="fa-solid fa-brain"></i>
          </div>
          <div class="data-ring ring-a"></div>
          <div class="data-ring ring-b"></div>
          <div class="floating-dot dot-1"></div>
          <div class="floating-dot dot-2"></div>
          <div class="floating-dot dot-3"></div>
          <div class="floating-dot dot-4"></div>
          <div class="neon-line line-1"></div>
          <div class="neon-line line-2"></div>
        </div>
      </div>
    </section>

    <!-- 登录小窗（验证码/表单校验逻辑与系统登录页 login.vue 对齐） -->
    <el-dialog v-model="showLogin" title="用户登录" width="400px" :close-on-click-modal="false" append-to-body>
      <el-form ref="loginRef" :model="loginForm" :rules="loginRules" label-position="top" class="dialog-form">
        <el-form-item prop="username" label="账号">
          <el-input v-model="loginForm.username" placeholder="请输入账号" clearable @keyup.enter="handleLogin" />
        </el-form-item>
        <el-form-item prop="password" label="密码">
          <el-input v-model="loginForm.password" type="password" placeholder="请输入密码" show-password @keyup.enter="handleLogin" />
        </el-form-item>
        <el-form-item v-if="captchaEnabled" prop="code" label="验证码">
          <div class="captcha-container">
            <el-input v-model="loginForm.code" placeholder="请输入验证码" @keyup.enter="handleLogin" />
            <div class="captcha-img" @click="getCode" title="点击刷新验证码">
              <img :src="codeImg" alt="验证码" />
            </div>
          </div>
        </el-form-item>
        <div class="form-actions">
          <el-button @click="showLogin = false">取消</el-button>
          <el-button type="primary" :loading="loginLoading" @click="handleLogin">登录</el-button>
        </div>
      </el-form>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()

// 站点配置（sys.visitor.*，由基础配置页维护）
const siteConf = reactive({ siteName: '', logo: '', bannerTitle: '', bannerSubtitle: '' })

// 导航模式：menu=有游客端菜单配置；none=未配置（退化显示内容发布栏目）
const navMode = ref('none')
const navItems = ref([])          // 游客端可见菜单项（含子级）
const nrfbCategories = ref([])    // 内容发布一级栏目（全部）
const bannerCats = computed(() => nrfbCategories.value.slice(-2))

// 顶栏展示项：
// 有配置：游客菜单前5（「内容发布」栏目已由独立下拉入口展示，不再重复拼接）；无配置：内容发布一级栏目前5
const showNavItems = computed(() => {
  if (navMode.value === 'menu') {
    return navItems.value.slice(0, 5)
  }
  return nrfbCategories.value.slice(0, 5).map(c => ({ label: c.name, icon: 'fa-solid fa-circle', target: c, isCat: true }))
})

const dropdownKey = ref('')
const showDropdown = (k) => { dropdownKey.value = k }
const hideDropdown = () => { dropdownKey.value = '' }

// 登录态（弹窗逻辑对齐系统登录页 login.vue：验证码动态开关 + 表单校验）
const userStore = window.__HC_STORES__ && window.__HC_STORES__.user
const showLogin = ref(false)
const loginLoading = ref(false)
const loginRef = ref(null)
const captchaEnabled = ref(false)
const codeImg = ref('')
const loginForm = reactive({ username: '', password: '', code: '', uuid: '' })
const loginRules = {
  username: [{ required: true, trigger: 'blur', message: '请输入账号' }],
  password: [{ required: true, trigger: 'blur', message: '请输入密码' }],
  code: [{ required: true, trigger: 'change', message: '请输入验证码' }]
}
const isLoggedIn = ref(false)
const nickName = ref('')
const appId = (() => {
  // 应用标识：登录态由 authGuard 写入 sessionStorage；游客首次进入无此值，改从路由 /app/{appKey} 提取；
  const bound = sessionStorage.getItem('App-Id')
  if (bound) return bound
  const m = route.path.match(/^\/app\/([^/]+)/)
  return (m && m[1]) || null
})()
const LIST_ROUTE = '/dynamic/lc_nrfb/visitor-list'   // 内容发布游客端栏目列表页（与首页 visitor_home_v01「更多」入口一致）
// 门户壳根前缀：当前路由 /dynamic/ 之前层级即 /app/{appId}/portal（列表/详情页也在 portal 壳下），缺省按 appId 拼装
const pageRoot = computed(() => {
  const idx = route.path.indexOf('/dynamic/')
  return idx > 0 ? route.path.slice(0, idx) : '/app/' + appId + '/portal'
})

// ---- 基础工具 ----
const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path)

function getParticleStyle(i) {
  const size = Math.random() * 5 + 2
  return {
    width: size + 'px', height: size + 'px',
    left: Math.random() * 100 + '%', top: Math.random() * 100 + '%',
    animationDelay: Math.random() * 5 + 's', animationDuration: (Math.random() * 8 + 6) + 's',
    opacity: Math.random() * 0.5 + 0.2
  }
}

// 返回门户首页（/app/{appId}/portal 渲染游客端首页模板 visitor_home_v01）
const goHome = () => {
  router.push(pageRoot.value)
}

// 注册入口：跳门户注册（若系统开启注册）
const goRegister = () => {
  router.push(`/app/${appId}/portal/register`)
}

// 已登录用户：个人中心
const goUserCenter = () => {
  router.push(`/app/${appId}/user-mode`)
}

// 栏目点击：进入内容发布栏目列表页（visitor-list，category_id=栏目名，与首页 visitor_home_v01「更多」跳转一致）
const goCategory = (cat) => {
  if (!cat) return
  if (cat.target) cat = cat.target
  const name = cat.name || cat.node_name || cat.label || ''
  if (!name) return
  router.push({ path: pageRoot.value + LIST_ROUTE, query: { category_id: name } })
}

// 游客菜单项点击：跳转其注册路径
const goGuestMenu = (menu) => {
  if (menu.isPub || menu.isCat) { goCategory(menu); return }
  if (menu.target && menu.target.route_path) menu = menu.target
  const path = menu.path || ''
  if (!path) return
  let relativePath = path.startsWith('/') ? path.slice(1) : path
  router.push(`/app/${appId}/portal/${relativePath}`)
}

// 登录（与 login.vue 一致：表单校验通过后携带验证码提交，失败静默刷新验证码，具体错误由后端全局提示）
const handleLogin = () => {
  if (!loginRef.value) return
  loginRef.value.validate(valid => {
    if (!valid) return
    if (!userStore) { ElMessage.error('登录组件不可用'); return }
    loginLoading.value = true
    userStore.login({ username: loginForm.username, password: loginForm.password, code: loginForm.code, uuid: loginForm.uuid, appId: appId })
      .then(() => userStore.getInfo())
      .then(() => {
        isLoggedIn.value = true
        nickName.value = userStore.nickName || userStore.name || loginForm.username
        showLogin.value = false
        loginLoading.value = false
        ElMessage.success('登录成功，欢迎回来！')
      })
      .catch(() => {
        loginLoading.value = false
        if (captchaEnabled.value) getCode()
      })
  })
}

// 拉取验证码：与系统登录页同用 /captchaImage，由接口动态返回该应用是否开启验证码（游客无登录态，须显式带 X-App-Id）
const getCode = async () => {
  try {
    const resp = await fetch(apiUrl('/captchaImage'), { headers: { 'X-App-Id': appId || '_MAIN_' } })
    const json = await resp.json()
    if (json.code === 200) {
      captchaEnabled.value = json.captchaEnabled === undefined ? true : json.captchaEnabled
      if (captchaEnabled.value) {
        codeImg.value = 'data:image/gif;base64,' + json.img
        loginForm.uuid = json.uuid
        loginForm.code = ''
      }
    } else {
      captchaEnabled.value = false
    }
  } catch (e) {
    // 验证码服务不可用时按未开启处理，仅校验账号密码
    captchaEnabled.value = false
  }
}

// 打开弹窗时拉取最新验证码并清理上次校验痕迹（关闭再打开时旧验证码已失效）
watch(showLogin, (visible) => {
  if (!visible) return
  if (loginRef.value) loginRef.value.clearValidate()
  getCode()
})

// 退出
const handleLogout = () => {
  if (!userStore) return
  userStore.logOut().then((appId2) => {
    const app = appId2 || appId
    ElMessage.success('已退出登录')
    isLoggedIn.value = false
    nickName.value = ''
    location.href = '/app/' + app + '/portal'
  })
}

// 读 sys.visitor.* 配置（匿名 config 接口）
const loadSiteConfig = async () => {
  const keys = [
    ['sys.visitor.siteName', 'siteName'],
    ['sys.visitor.logo', 'logo'],
    ['sys.visitor.bannerTitle', 'bannerTitle'],
    ['sys.visitor.bannerSubtitle', 'bannerSubtitle']
  ]
  const tasks = keys.map(async ([key, field]) => {
    try {
      // 必须带 X-App-Id（游客无登录态时后端按默认库查不到应用配置），
      const resp = await fetch(apiUrl('/system/config/configKey/' + key), { headers: { 'X-App-Id': appId } })
      const json = await resp.json()
      if (json.code === 200 && json.msg && json.msg !== 'false') siteConf[field] = json.msg
    } catch (e) { /* 配置缺失时使用默认文案 */ }
  })
  await Promise.all(tasks)
}

// 拉取游客端可见菜单（匿名 getGuestRouters）
const loadGuestMenus = async () => {
  try {
    const resp = await fetch(apiUrl('/getGuestRouters'))
    const json = await resp.json()
    const routers = (json && json.data) || []
    const items = []
    const walk = (list) => {
      list.forEach(r => {
        const meta = r.meta || {}
        const label = meta.title || r.name || ''
        if (!label) return
        const children = (r.children || []).filter(c => !(c.meta && c.meta.hidden))
        if (children.length) {
          walk(children)
        } else if (r.component && r.component !== 'Layout') {
          // 叶子可点击菜单
          items.push({ label: label, icon: 'fa-solid fa-circle', path: r.path })
        }
      })
    }
    walk(routers)
    navItems.value = items
    navMode.value = items.length ? 'menu' : 'none'
  } catch (e) {
    navMode.value = 'none'
  }
}

// 拉取内容发布一级栏目：与首页 visitor_home_v01 同源（visitor_lc_nrfb_cats 读栏目元数据 options，逗号分隔栏目名）
const loadNrfbCategories = async () => {
  try {
    const resp = await fetch(apiUrl('/api/lc/data-service/visitor_lc_nrfb_cats'), { method: 'POST', headers: { 'Content-Type': 'application/json', 'X-App-Id': appId }, body: '{}' })
    const json = await resp.json()
    const data = json && (json.data !== undefined ? json.data : json)
    const list = Array.isArray(data) ? data : ((data && data.rows) || [])
    const first = list && list[0]
    const options = String(first && first.options != null ? first.options : '').split(/[,，]/).map(s => s.trim()).filter(Boolean)
    nrfbCategories.value = options.map(name => ({ id: name, name: name }))
  } catch (e) {
    nrfbCategories.value = []
  }
}

onMounted(async () => {
  // 恢复登录态（token 已存在时展示昵称）
  if (userStore && userStore.token) {
    isLoggedIn.value = true
    try {
      if (!userStore.nickName) await userStore.getInfo()
      nickName.value = userStore.nickName || userStore.name || ''
    } catch (e) { /* 令牌失效则保持未登录展示 */ }
  }
  await Promise.all([loadSiteConfig(), loadGuestMenus(), loadNrfbCategories()])
})
</script>

<style scoped>
.hero-nav-wrapper {
  position: relative;
  /* 为 fixed 导航栏预留 60px 顶部空间（与 .top-navbar 高度一致，避免 banner 被导航遮住） */
  padding-top: 60px;
  background: linear-gradient(135deg, #0a1e3c 0%, #0f2a52 30%, #1a3a6c 60%, #2d5fa8 100%);
  overflow: hidden;
  font-family: 'Microsoft YaHei', 'PingFang SC', 'Helvetica Neue', Arial, sans-serif;
}

/* 导航栏 */
/* 导航栏：固定在视口顶部，页面滚动时不跟随滚动（高度 60px，与 .hero-nav-wrapper 的 padding-top 同步） */
.top-navbar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 1000;
  height: 60px;
  background: rgba(10, 30, 60, 0.85);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.navbar-inner {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  height: 100%;
  padding: 0 20px;
  gap: 20px;
}

.navbar-left {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  cursor: pointer;
}

.system-logo {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: linear-gradient(135deg, #3a7bd5, #00d2ff);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 18px;
  box-shadow: 0 0 15px rgba(0, 210, 255, 0.5);
  overflow: hidden;
}

.logo-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 50%;
}

.system-name {
  font-size: 20px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 1px;
  white-space: nowrap;
}

.navbar-menu {
  display: flex;
  gap: 4px;
  flex: 1;
  justify-content: center;
}

.nav-item {
  position: relative;
  cursor: pointer;
}

.nav-label {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 8px 12px;
  color: rgba(255, 255, 255, 0.85);
  font-size: 14px;
  border-radius: 6px;
  transition: all 0.3s;
  white-space: nowrap;
}

.nav-label:hover {
  background: rgba(255, 255, 255, 0.12);
  color: #00d2ff;
}

.nav-arrow {
  font-size: 10px;
  opacity: 0.7;
}

.dropdown-panel {
  position: absolute;
  top: 100%;
  left: 0;
  min-width: 180px;
  max-height: 340px;
  overflow-y: auto;
  background: rgba(15, 40, 80, 0.95);
  backdrop-filter: blur(10px);
  border-radius: 8px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.3);
  padding: 6px 0;
  opacity: 0;
  visibility: hidden;
  transform: translateY(8px);
  transition: all 0.25s;
  z-index: 100;
}

.dropdown-visible {
  opacity: 1;
  visibility: visible;
  transform: translateY(0);
}

.dropdown-item {
  padding: 9px 16px;
  color: rgba(255, 255, 255, 0.8);
  font-size: 14px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: all 0.2s;
}

.dropdown-item:hover {
  background: rgba(0, 210, 255, 0.15);
  color: #00d2ff;
}

.navbar-actions {
  display: flex;
  gap: 10px;
  flex-shrink: 0;
  align-items: center;
}

.user-nick {
  color: rgba(255, 255, 255, 0.9);
  font-size: 14px;
  display: flex;
  align-items: center;
  gap: 5px;
  max-width: 140px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.btn-login,
.btn-register {
  padding: 7px 16px;
  border-radius: 6px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s;
  border: none;
  display: flex;
  align-items: center;
  gap: 5px;
  white-space: nowrap;
}

.btn-login {
  background: transparent;
  color: rgba(255, 255, 255, 0.85);
  border: 1px solid rgba(255, 255, 255, 0.3);
}

.btn-login:hover {
  background: rgba(255, 255, 255, 0.1);
  border-color: #00d2ff;
  color: #00d2ff;
}

.btn-register {
  background: linear-gradient(135deg, #3a7bd5, #00d2ff);
  color: #fff;
}

.btn-register:hover {
  box-shadow: 0 0 20px rgba(0, 210, 255, 0.5);
  transform: translateY(-1px);
}

/* HERO 区域 */
.hero-section {
  height: 290px;
  position: relative;
  z-index: 10;
  display: flex;
  align-items: center;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
  gap: 40px;
}

.hero-bg-grid {
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(0, 210, 255, 0.06) 1px, transparent 1px),
  linear-gradient(90deg, rgba(0, 210, 255, 0.06) 1px, transparent 1px);
  background-size: 40px 40px;
  pointer-events: none;
}

.hero-particles {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
  animation: floatParticle 8s ease-in-out infinite;
}

@keyframes floatParticle {
  0%, 100% { transform: translateY(0) scale(1); }
  25% { transform: translateY(-25px) scale(1.2); }
  50% { transform: translateY(-10px) scale(0.9); }
  75% { transform: translateY(-30px) scale(1.1); }
}

.hero-left {
  flex: 1;
  z-index: 5;
  padding-right: 20px;
}

.hero-title {
  font-size: 38px;
  font-weight: 800;
  color: #fff;
  margin: 0 0 10px;
  letter-spacing: 2px;
  background: linear-gradient(90deg, #ffffff, #00d2ff);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.hero-subtitle {
  font-size: 17px;
  color: rgba(255, 255, 255, 0.7);
  margin: 0 0 24px;
  letter-spacing: 1px;
}

.hero-buttons {
  display: flex;
  gap: 14px;
}

.btn-hero-primary,
.btn-hero-secondary {
  padding: 11px 26px;
  border-radius: 25px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  border: none;
  transition: all 0.35s;
  display: flex;
  align-items: center;
  gap: 7px;
  letter-spacing: 0.5px;
}

.btn-hero-primary {
  background: linear-gradient(135deg, #3a7bd5, #00d2ff);
  color: #fff;
  box-shadow: 0 4px 20px rgba(0, 210, 255, 0.4);
}

.btn-hero-primary:hover {
  box-shadow: 0 6px 30px rgba(0, 210, 255, 0.6);
  transform: translateY(-2px);
}

.btn-hero-secondary {
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
  border: 1px solid rgba(255, 255, 255, 0.4);
  backdrop-filter: blur(5px);
}

.btn-hero-secondary:hover {
  background: rgba(255, 255, 255, 0.2);
  border-color: #00d2ff;
  color: #00d2ff;
}

.hero-right {
  flex: 1;
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 5;
  height: 100%;
}

.tech-animation {
  position: relative;
  width: 240px;
  height: 240px;
  display: flex;
  justify-content: center;
  align-items: center;
}

.core-sphere {
  width: 60px;
  height: 60px;
  border-radius: 50%;
  background: radial-gradient(circle at 30% 30%, #00d2ff, #1a3a6c);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 26px;
  box-shadow: 0 0 30px rgba(0, 210, 255, 0.6), inset 0 0 20px rgba(255, 255, 255, 0.2);
  animation: corePulse 3s ease-in-out infinite;
  z-index: 5;
}

@keyframes corePulse {
  0%, 100% { box-shadow: 0 0 25px rgba(0, 210, 255, 0.5), inset 0 0 15px rgba(255, 255, 255, 0.15); }
  50% { box-shadow: 0 0 50px rgba(0, 210, 255, 0.8), inset 0 0 25px rgba(255, 255, 255, 0.25); }
}

.orbit {
  position: absolute;
  border-radius: 50%;
  border: 1.5px solid rgba(0, 210, 255, 0.35);
  animation: orbitSpin 8s linear infinite;
}

.orbit-1 { width: 100px; height: 100px; animation-duration: 6s; }
.orbit-2 { width: 160px; height: 160px; animation-duration: 10s; border-color: rgba(58, 123, 213, 0.4); }
.orbit-3 { width: 220px; height: 220px; animation-duration: 14s; border-color: rgba(255, 255, 255, 0.2); }

@keyframes orbitSpin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.data-ring {
  position: absolute;
  border-radius: 50%;
  border: 2px dashed rgba(0, 210, 255, 0.25);
  animation: ringSpin 20s linear infinite;
}

.ring-a { width: 130px; height: 130px; animation-duration: 12s; }
.ring-b { width: 190px; height: 190px; animation-duration: 18s; border-color: rgba(255, 255, 255, 0.15); }

@keyframes ringSpin {
  from { transform: rotate(0deg) scale(1); }
  50% { transform: rotate(180deg) scale(1.05); }
  to { transform: rotate(360deg) scale(1); }
}

.floating-dot {
  position: absolute;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #00d2ff;
  box-shadow: 0 0 10px rgba(0, 210, 255, 0.7);
  animation: dotFloat 4s ease-in-out infinite;
}

.dot-1 { top: 15%; left: 30%; animation-delay: 0s; }
.dot-2 { bottom: 20%; right: 28%; animation-delay: 1.2s; }
.dot-3 { top: 45%; right: 10%; animation-delay: 2.1s; background: #3a7bd5; }
.dot-4 { bottom: 35%; left: 15%; animation-delay: 3s; background: #fff; }

@keyframes dotFloat {
  0%, 100% { transform: translateY(0) scale(1); opacity: 0.7; }
  50% { transform: translateY(-15px) scale(1.4); opacity: 1; }
}

.neon-line {
  position: absolute;
  height: 2px;
  background: linear-gradient(90deg, transparent, #00d2ff, transparent);
  animation: neonFlow 3s ease-in-out infinite;
}

.line-1 { width: 80%; top: 40%; animation-delay: 0s; }
.line-2 { width: 60%; bottom: 30%; animation-delay: 1.5s; }

@keyframes neonFlow {
  0%, 100% { opacity: 0.3; transform: scaleX(0.8); }
  50% { opacity: 1; transform: scaleX(1); }
}

.dialog-form {
  padding: 8px 4px;
}

.dialog-form :deep(.el-form-item) {
  margin-bottom: 16px;
}

.dialog-form :deep(.el-form-item__label) {
  padding-bottom: 5px;
  font-size: 14px;
  font-weight: 600;
  color: #4a5a6a;
}

.captcha-container {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
}

.captcha-container :deep(.el-input) {
  flex: 1;
}

.captcha-img {
  width: 104px;
  height: 32px;
  flex-shrink: 0;
  border-radius: 6px;
  overflow: hidden;
  cursor: pointer;
  border: 1px solid #dcdfe6;
  background: #fff;
}

.captcha-img img {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
}

.form-actions {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
  margin-top: 18px;
}
</style>
