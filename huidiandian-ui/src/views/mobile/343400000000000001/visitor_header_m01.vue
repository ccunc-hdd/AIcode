<template>
  <!-- 游客端手机端头部模板：顶部导航 + 抽屉菜单 + 登录弹窗（与电脑端头部模板 visitor_header_v01 同源同数据） -->
  <div class="m-header">
    <header class="m-navbar">
      <div class="m-navbar-inner">
        <div class="m-brand" @click="goHome">
          <span class="m-logo">
            <img v-if="siteConf.logo" :src="siteConf.logo" alt="logo" class="m-logo-img" />
            <i v-else class="fa-solid fa-graduation-cap"></i>
          </span>
          <span class="m-site-name">{{ siteConf.siteName || '在线学习' }}</span>
        </div>
        <div class="m-navbar-actions">
          <button class="m-icon-btn" @click="handleUserClick">
            <i class="fa-solid fa-circle-user"></i>
            <span class="m-btn-text">{{ isLoggedIn ? (nickName || '我的') : '登录' }}</span>
          </button>
          <button class="m-icon-btn m-menu-btn" @click="drawerVisible = true">
            <i class="fa-solid fa-bars"></i>
          </button>
        </div>
      </div>
    </header>

    <!-- 抽屉菜单：首页 + 内容发布栏目 + 游客可见菜单 -->
    <el-drawer v-model="drawerVisible" direction="rtl" size="78%" :with-header="false" append-to-body class="m-drawer-wrap">
      <div class="m-drawer">
        <div class="m-drawer-head">
          <span class="m-drawer-title"><i class="fa-solid fa-compass"></i> 导航菜单</span>
          <i class="fa-solid fa-xmark m-drawer-close" @click="drawerVisible = false"></i>
        </div>
        <div class="m-drawer-body">
          <div class="m-drawer-item m-drawer-home" @click="goHome">
            <i class="fa-solid fa-house"></i>
            <span>首页</span>
          </div>
          <template v-if="navItems.length">
            <div class="m-drawer-group"><i class="fa-solid fa-bars-staggered"></i> 快捷入口</div>
            <div class="m-drawer-item" v-for="(menu, mi) in navItems" :key="'n' + mi" @click="goGuestMenu(menu)">
              <i :class="menu.icon"></i>
              <span>{{ menu.label }}</span>
            </div>
          </template>
          <template v-if="nrfbCategories.length">
            <div class="m-drawer-group"><i class="fa-solid fa-folder-open"></i> 内容发布</div>
            <div class="m-drawer-item" v-for="(cat, ci) in nrfbCategories" :key="'c' + ci" @click="goCategory(cat)">
              <i class="fa-solid fa-circle m-dot"></i>
              <span>{{ cat.name }}</span>
            </div>
          </template>
        </div>
        <div class="m-drawer-foot">
          <template v-if="!isLoggedIn">
            <button class="m-foot-btn primary" @click="openLogin">
              <i class="fa-solid fa-sign-in-alt"></i> 登录
            </button>
            <button class="m-foot-btn" @click="goRegister">
              <i class="fa-solid fa-user-plus"></i> 注册
            </button>
          </template>
          <template v-else>
            <span class="m-foot-nick"><i class="fa-solid fa-circle-user"></i> {{ nickName || '用户' }}</span>
            <button class="m-foot-btn" @click="goUserCenter">
              <i class="fa-solid fa-user"></i> 个人中心
            </button>
            <button class="m-foot-btn" @click="handleLogout">
              <i class="fa-solid fa-right-from-bracket"></i> 退出
            </button>
          </template>
        </div>
      </div>
    </el-drawer>

    <!-- 登录弹窗（校验/验证码逻辑与电脑端头部模板一致） -->
    <el-dialog v-model="showLogin" title="用户登录" width="88%" :close-on-click-modal="false" append-to-body class="m-login-dialog">
      <el-form ref="loginRef" :model="loginForm" :rules="loginRules" label-position="top">
        <el-form-item prop="username" label="账号">
          <el-input v-model="loginForm.username" placeholder="请输入账号" clearable @keyup.enter="handleLogin" />
        </el-form-item>
        <el-form-item prop="password" label="密码">
          <el-input v-model="loginForm.password" type="password" placeholder="请输入密码" show-password @keyup.enter="handleLogin" />
        </el-form-item>
        <el-form-item v-if="captchaEnabled" prop="code" label="验证码">
          <div class="m-captcha">
            <el-input v-model="loginForm.code" placeholder="请输入验证码" @keyup.enter="handleLogin" />
            <div class="m-captcha-img" @click="getCode" title="点击刷新验证码">
              <img :src="codeImg" alt="验证码" />
            </div>
          </div>
        </el-form-item>
        <div class="m-form-actions">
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

// 站点配置（sys.visitor.*，由管理端「基础配置」页维护）
const siteConf = reactive({ siteName: '', logo: '', bannerTitle: '', bannerSubtitle: '' })

// 登录态（登录组件复用宿主全局 store）
const userStore = window.__HC_STORES__ && window.__HC_STORES__.user
const isLoggedIn = ref(false)
const nickName = ref('')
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

// 应用标识：登录态由 authGuard 写入 sessionStorage；游客首次进入无此值，改从路由 /app/{appKey} 提取
const appId = (() => {
  const bound = sessionStorage.getItem('App-Id')
  if (bound) return bound
  const m = route.path.match(/^\/app\/([^/]+)/)
  return (m && m[1]) || null
})()
const LIST_ROUTE = '/dynamic/lc_nrfb/visitor-list'   // 内容发布游客端栏目列表页（与首页模板「更多」入口一致）
// 门户壳根前缀：当前路由 /dynamic/ 之前层级即 /app/{appId}/portal（列表/详情页也在 portal 壳下），缺省按 appId 拼装
const pageRoot = computed(() => {
  const idx = route.path.indexOf('/dynamic/')
  return idx > 0 ? route.path.slice(0, idx) : '/app/' + appId + '/portal'
})

// 抽屉菜单
const drawerVisible = ref(false)
// 导航数据：游客可见菜单 + 内容发布栏目（与电脑端头部取数完全一致）
const navItems = ref([])
const nrfbCategories = ref([])

// ---- 基础工具 ----
const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path)

// 返回门户首页（/app/{appId}/portal 渲染手机端首页模板 visitor_home_m01）
// 移动端内容页路径为 …/portal/mobile/dynamic/…，pageRoot 会带上 /mobile 内容层，首页地址须去掉该层
const goHome = () => {
  drawerVisible.value = false
  router.push(pageRoot.value.replace(/\/mobile$/, '') || '/portal')
}

// 注册入口：跳门户注册（若系统开启注册）
const goRegister = () => {
  // drawerVisible.value = false
  // router.push(`/app/${appId}/portal/register`)
}

// 已登录用户：个人中心
const goUserCenter = () => {
  drawerVisible.value = false
  router.push(`/app/${appId}/user-mode`)
}

// 栏目点击：进入内容发布栏目列表页（visitor-list，category_id=栏目名，与首页模板「更多」跳转一致）
const goCategory = (cat) => {
  if (!cat) return
  if (cat.target) cat = cat.target
  const name = cat.name || cat.node_name || cat.label || ''
  if (!name) return
  drawerVisible.value = false
  router.push({ path: pageRoot.value + LIST_ROUTE, query: { category_id: name } })
}

// 游客菜单项点击：跳转其注册路径
const goGuestMenu = (menu) => {
  if (menu.isPub || menu.isCat) { goCategory(menu); return }
  if (menu.target && menu.target.route_path) menu = menu.target
  const path = menu.path || ''
  if (!path) return
  let relativePath = path.startsWith('/') ? path.slice(1) : path
  drawerVisible.value = false
  router.push(`/app/${appId}/portal/${relativePath}`)
}

// 顶栏头像按钮：已登录进个人中心，未登录打开登录弹窗
const handleUserClick = () => {
  if (isLoggedIn.value) {
    goUserCenter()
  } else {
    openLogin()
  }
}

const openLogin = () => {
  drawerVisible.value = false
  showLogin.value = true
}

// 登录（与电脑端头部模板一致：表单校验通过后携带验证码提交，失败静默刷新验证码）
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
    drawerVisible.value = false
    location.href = '/app/' + app + '/portal'
  })
}

// 读 sys.visitor.* 配置（匿名 config 接口，须带 X-App-Id）
const loadSiteConfig = async () => {
  const keys = [
    ['sys.visitor.siteName', 'siteName'],
    ['sys.visitor.logo', 'logo'],
    ['sys.visitor.bannerTitle', 'bannerTitle'],
    ['sys.visitor.bannerSubtitle', 'bannerSubtitle']
  ]
  const tasks = keys.map(async ([key, field]) => {
    try {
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
          items.push({ label: label, icon: 'fa-solid fa-circle m-dot', path: r.path })
        }
      })
    }
    walk(routers)
    navItems.value = items
  } catch (e) {
    navItems.value = []
  }
}

// 拉取内容发布一级栏目：与首页模板同源（visitor_lc_nrfb_cats 读栏目元数据 options，逗号分隔栏目名）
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
/* 头部整体吸附：sticky 须由高度不受限的外层承载（置于 52px 高的内层会被父容器范围截断而滚走） */
.m-header {
  position: sticky;
  top: 0;
  z-index: 1000;
  font-family: 'PingFang SC', 'Microsoft YaHei', 'Helvetica Neue', Arial, sans-serif;
}

/* 顶栏 */
.m-navbar {
  height: 52px;
  background: linear-gradient(135deg, #0a1e3c 0%, #0f2a52 50%, #1a3a6c 100%);
  box-shadow: 0 2px 12px rgba(10, 30, 60, 0.25);
}

.m-navbar-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 100%;
  padding: 0 12px;
  gap: 10px;
}

.m-brand {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  cursor: pointer;
}

.m-logo {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: linear-gradient(135deg, #3a7bd5, #00d2ff);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 15px;
  flex-shrink: 0;
  overflow: hidden;
}

.m-logo-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 50%;
}

.m-site-name {
  font-size: 16px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 0.5px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.m-navbar-actions {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
}

.m-icon-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 8px;
  border: none;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.12);
  color: rgba(255, 255, 255, 0.9);
  font-size: 15px;
  cursor: pointer;
  transition: all 0.25s;
}

.m-icon-btn:hover {
  background: rgba(0, 210, 255, 0.22);
  color: #00d2ff;
}

.m-btn-text {
  font-size: 12px;
  max-width: 60px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 抽屉菜单 */
.m-drawer {
  display: flex;
  flex-direction: column;
  height: 100%;
  font-family: 'PingFang SC', 'Microsoft YaHei', sans-serif;
}

.m-drawer-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 16px 12px;
  background: linear-gradient(135deg, #0a1e3c, #1a3a6c);
  color: #fff;
}

.m-drawer-title {
  font-size: 16px;
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 8px;
}

.m-drawer-close {
  font-size: 18px;
  cursor: pointer;
  padding: 4px;
  color: rgba(255, 255, 255, 0.8);
}

.m-drawer-body {
  flex: 1;
  overflow-y: auto;
  padding: 8px 0;
}

.m-drawer-group {
  padding: 12px 16px 6px;
  font-size: 12px;
  color: #909399;
  display: flex;
  align-items: center;
  gap: 6px;
}

.m-drawer-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  font-size: 15px;
  color: #3a4a5a;
  cursor: pointer;
  transition: all 0.2s;
}

.m-drawer-item:hover,
.m-drawer-item:active {
  background: #f0f6fc;
  color: #2d5fa8;
}

.m-drawer-home {
  font-weight: 600;
  color: #2d5fa8;
}

.m-dot {
  font-size: 7px;
  color: #9db4c8;
}

.m-drawer-foot {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  border-top: 1px solid #eef2f7;
  flex-wrap: wrap;
}

.m-foot-nick {
  flex: 1;
  font-size: 13px;
  color: #4a5a6a;
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 100px;
}

.m-foot-btn {
  padding: 8px 14px;
  border-radius: 18px;
  border: 1px solid #d6e4f0;
  background: #fff;
  color: #4a6a8a;
  font-size: 13px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 5px;
  transition: all 0.25s;
}

.m-foot-btn.primary {
  background: linear-gradient(135deg, #2d5fa8, #3a7bd5);
  border-color: transparent;
  color: #fff;
}

/* 登录弹窗 */
.m-captcha {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.m-captcha :deep(.el-input) {
  flex: 1;
}

.m-captcha-img {
  width: 96px;
  height: 32px;
  flex-shrink: 0;
  border-radius: 6px;
  overflow: hidden;
  cursor: pointer;
  border: 1px solid #dcdfe6;
  background: #fff;
}

.m-captcha-img img {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
}

.m-form-actions {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
  margin-top: 6px;
}
</style>
