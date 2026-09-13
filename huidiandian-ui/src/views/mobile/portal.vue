<template>
  <div class="m-portal-layout">
    <!-- 配置化头部：存在「游客端手机端头部模板」时整体替换默认顶栏 -->
    <component :is="headerComp" v-if="headerComp" />
    <!-- 默认顶栏（无配置/加载失败回退） -->
    <van-nav-bar
      v-else
      :title="siteTitle"
      fixed
      placeholder
      safe-area-inset-top
      class="m-portal-navbar"
    >
      <template #left>
        <div class="m-logo" @click="goHome">
          <img src="/logo.svg" alt="Logo" class="m-logo-img" />
          <span class="m-logo-text">慧点点</span>
        </div>
      </template>
      <template #right>
        <template v-if="isLoggedIn">
          <van-button size="mini" type="primary" round class="mgr-8" @click="handleEnterWorkbench">工作台</van-button>
          <van-image round width="28" height="28" :src="userStore.avatar" @click="showUserSheet = true" />
        </template>
        <van-button v-else size="mini" type="primary" round @click="showLogin = true">登录</van-button>
      </template>
    </van-nav-bar>

    <!-- 登录弹层 -->
    <van-popup v-model:show="showLogin" position="bottom" round :style="{ minHeight: '52%' }">
      <div class="m-login-sheet">
        <div class="m-login-title">登录账户</div>
        <van-form @submit="handlePortalLogin">
          <van-cell-group inset>
            <van-field
              v-model="loginForm.username"
              name="username"
              label="账号"
              placeholder="手机号 / 邮箱 / 账号"
              :rules="[{ required: true, message: '请输入账号' }]"
            />
            <van-field
              v-model="loginForm.password"
              type="password"
              name="password"
              label="密码"
              placeholder="请输入密码"
              :rules="[{ required: true, message: '请输入密码' }]"
            />
            <van-field
              v-if="captchaEnabled"
              v-model="loginForm.code"
              name="code"
              label="验证码"
              placeholder="验证码"
              :rules="[{ required: true, message: '请输入验证码' }]"
            >
              <template #button>
                <img v-if="codeUrl" :src="codeUrl" class="m-captcha" alt="验证码" @click="getCode" />
              </template>
            </van-field>
          </van-cell-group>
          <div class="m-login-actions">
            <van-button round block type="primary" native-type="submit" :loading="loading">登录</van-button>
          </div>
        </van-form>
      </div>
    </van-popup>

    <!-- 已登录用户操作 -->
    <van-action-sheet
      v-model:show="showUserSheet"
      :actions="userActions"
      cancel-text="取消"
      close-on-click-action
      @select="handleUserAction"
    />

    <!-- 主内容 -->
    <main class="m-portal-main" :class="{ 'has-config-header': !!headerComp }">
      <!-- 游客端首页模板 -->
      <div v-if="isHome && (homeComp || homeLoading)" class="m-portal-home">
        <component :is="homeComp" v-if="homeComp" />
        <div v-else class="m-portal-home-loading" />
      </div>
      <!-- 无首页模板时的轻量兜底 -->
      <div v-else-if="isHome && !homeComp && !homeLoading && !headerComp" class="m-portal-fallback">
        <h1>{{ siteTitle || '欢迎访问' }}</h1>
        <p>游客端首页模板未配置或加载失败</p>
        <van-button type="primary" round @click="showLogin = true">登录</van-button>
      </div>
      <!-- 子路由内容页（列表/表单等仅内容区，头底由本壳渲染） -->
      <div v-else class="m-portal-content">
        <router-view v-slot="{ Component }">
          <transition name="m-fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </div>
    </main>

    <!-- 配置化底部 -->
    <component :is="footerComp" v-if="footerComp" />
  </div>
</template>

<script setup>
import { ref, computed, shallowRef, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import useUserStore from '@/store/modules/user'
import usePermissionStore from '@/store/modules/permission'
import useAppStore from '@/store/modules/app'
import useTagsViewStore from '@/store/modules/tagsView'
import { getAppPath } from '@/utils/huidiandian'
import { getCodeImg } from '@/api/login'
import { getConfigKey } from '@/api/system/config'
import { showToast, showConfirmDialog } from 'vant'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const permissionStore = usePermissionStore()
const appStore = useAppStore()

const showLogin = ref(false)
const showUserSheet = ref(false)
const loading = ref(false)
const captchaEnabled = ref(true)
const codeUrl = ref('')
const siteTitle = ref('慧点点')

const loginForm = ref({
  username: '',
  password: '',
  rememberMe: false,
  code: '',
  uuid: ''
})

const isHome = computed(() => {
  const path = route.path
  return path === '/portal' || path === '/portal/' || path.endsWith('/portal') || path.endsWith('/portal/')
})
const isLoggedIn = computed(() => !!userStore.token && userStore.nickName)

const userActions = [
  { name: '个人中心', key: 'profile' },
  { name: '退出登录', key: 'logout', color: '#ee0a24' }
]

// 游客端手机端头部/底部/首页模板（与 visitorConfig 中 MOBILE_*_PREVIEW_PATH 一致）
const headerComp = shallowRef(null)
const footerComp = shallowRef(null)
const homeComp = shallowRef(null)
const homeLoading = ref(true)
const TEMPLATE_CATEGORY_ID = '343400000000000001'
const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path)

// 本地手机端头部模板探测（调试）：匹配 mobile/dynamic/{任意目录}/visitor_header_m01.vue
const localHeaderMods = import.meta.glob('@/views/mobile/dynamic/*/visitor_header_m01.vue')

const loadRemoteTemplate = async (pageCode, target) => {
  try {
    const resp = await fetch(apiUrl('/api/lowcode/page/registry?route=/mobile/dynamic/' + TEMPLATE_CATEGORY_ID + '/' + pageCode))
    const json = await resp.json()
    const entryUrl = json && json.data && (json.data.remoteUrl || json.data.url)
    if (!entryUrl) throw new Error('registry 未返回产物地址')
    const remoteUrl = entryUrl.startsWith('http') ? entryUrl : window.location.origin + entryUrl
    const baseUrl = remoteUrl.substring(0, remoteUrl.lastIndexOf('/') + 1)
    const mod = await import(/* @vite-ignore */ remoteUrl + '?t=' + Date.now())
    if (!mod || !mod.get) throw new Error('无效的远程模块入口')
    const cssUrl = baseUrl + 'page.css?t=' + Date.now()
    const cssPath = cssUrl.split('?')[0]
    if (![...document.querySelectorAll('link')].some(l => l.href.split('?')[0] === cssPath)) {
      const link = document.createElement('link')
      link.rel = 'stylesheet'
      link.href = cssUrl
      document.head.appendChild(link)
    }
    const factory = await mod.get('./Page')
    if (typeof factory !== 'function') throw new Error('无法获取远程组件模块内容')
    const pageModule = factory()
    const comp = (pageModule && pageModule.default) || pageModule
    if (!comp) throw new Error('产物中未找到 Page 组件')
    target.value = comp
  } catch (e) {
    console.warn('手机端游客模板加载失败，回退默认样式 [' + pageCode + ']', e)
  }
}

const loadHeaderTemplate = async () => {
  const localKey = Object.keys(localHeaderMods).find(k => k.endsWith('/' + TEMPLATE_CATEGORY_ID + '/visitor_header_m01.vue'))
  if (localKey) {
    try {
      const mod = await localHeaderMods[localKey]()
      headerComp.value = mod.default
      return
    } catch (e) {
      console.warn('本地手机端头部模板加载失败，回退远程产物', e)
    }
  }
  loadRemoteTemplate('visitor_header_m01', headerComp)
}

onMounted(() => {
  getCode()
  getConfigKey('sys.visitor.siteName').then(res => {
    if (res && res.msg) siteTitle.value = res.msg
  }).catch(() => {})

  loadHeaderTemplate()
  loadRemoteTemplate('visitor_footer_m01', footerComp)
  loadRemoteTemplate('visitor_home_m01', homeComp).finally(() => {
    homeLoading.value = false
  })
})

function getCode() {
  getCodeImg().then(res => {
    captchaEnabled.value = res.captchaEnabled === undefined ? true : res.captchaEnabled
    if (captchaEnabled.value) {
      codeUrl.value = 'data:image/gif;base64,' + res.img
      loginForm.value.uuid = res.uuid
    }
  })
}

function handlePortalLogin() {
  loading.value = true
  userStore.login(loginForm.value).then(async () => {
    showLogin.value = false
    loading.value = false
    showToast('登录成功')
    await userStore.getInfo()
    await permissionStore.generateRoutes('portal')
  }).catch(() => {
    loading.value = false
    if (captchaEnabled.value) getCode()
  })
}

function handleEnterWorkbench() {
  appStore.setContext({ appKey: appStore.appKey, terminal: 'admin' })
  permissionStore.generateRoutes('admin').then(() => {
    useTagsViewStore().delAllViews()
    router.push(getAppPath('/index'))
  })
}

function handleUserAction(action) {
  if (action.key === 'profile') {
    appStore.setContext({ appKey: appStore.appKey, terminal: 'user' })
    permissionStore.generateRoutes('user').then(() => {
      useTagsViewStore().delAllViews()
      router.push(getAppPath('/user-mode'))
    })
  } else if (action.key === 'logout') {
    showConfirmDialog({
      title: '提示',
      message: '确定注销并退出系统吗？'
    }).then(async () => {
      await userStore.logOut()
      appStore.setContext({ appKey: appStore.appKey, terminal: 'portal' })
      await permissionStore.generateRoutes('portal')
    }).catch(() => {})
  }
}

function goHome() {
  router.push(getAppPath('/portal'))
}
</script>

<style lang="scss" scoped>
.m-portal-layout {
  min-height: 100vh;
  background: #f5f7fa;
  color: #1e293b;
}

.m-portal-navbar {
  :deep(.van-nav-bar__left) {
    padding-left: 8px;
  }
}

.m-logo {
  display: flex;
  align-items: center;
  gap: 6px;
  .m-logo-img {
    width: 22px;
    height: 22px;
  }
  .m-logo-text {
    font-size: 15px;
    font-weight: 700;
    color: #1e293b;
  }
}

.m-portal-main {
  min-height: calc(100vh - 46px);

  &.has-config-header {
    min-height: 100vh;
  }
}

.m-portal-home,
.m-portal-home-loading {
  min-height: 100vh;
  background: #f0f5fa;
}

.m-portal-fallback {
  padding: 80px 24px;
  text-align: center;
  h1 {
    font-size: 22px;
    font-weight: 700;
    margin-bottom: 12px;
  }
  p {
    color: #94a3b8;
    font-size: 14px;
    margin-bottom: 24px;
  }
}

.m-portal-content {
  width: 100%;
  min-height: calc(100vh - 46px);
  overflow: auto;
}

.m-login-sheet {
  padding: 24px 16px 32px;
  .m-login-title {
    text-align: center;
    font-size: 18px;
    font-weight: 700;
    margin-bottom: 16px;
  }
  .m-login-actions {
    margin: 24px 16px 0;
  }
}

.m-captcha {
  height: 32px;
  border-radius: 4px;
  cursor: pointer;
}

.mgr-8 {
  margin-right: 8px;
}

.m-fade-enter-active,
.m-fade-leave-active {
  transition: opacity 0.25s ease;
}
.m-fade-enter-from,
.m-fade-leave-to {
  opacity: 0;
}
</style>
