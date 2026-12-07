<template>
  <div v-if="portalGateReady" class="portal-layout-container">
    <!-- 首屏启动遮罩：游客端 header/home 模板就绪前整屏盖住「官网默认头部」占位，避免模板替换时的视觉跳变（超时/失败自动放行） -->
    <Transition name="portal-boot-fade">
      <div v-if="shellBooting" class="portal-boot-mask">
        <div class="portal-boot-spinner"></div>
        <p class="portal-boot-text">加载资源中...</p>
      </div>
    </Transition>
    <!-- 配置化头部：当前应用存在「游客端头部模板」时整体替换官网导航（无配置/加载失败自动回退官网头部） -->
    <component :is="headerComp" v-if="headerComp" />
    <!-- Navbar（官网默认头部） -->
    <header v-else :class="['portal-header', { 'is-scrolled': isScrolled }]">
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
            <RegisterEntryDropdown round />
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
            <RegisterEntryDropdown @select="showLogin = false">
              <a class="link-type" @click.prevent>
                注册新账号<el-icon class="el-icon--right"><ArrowDown /></el-icon>
              </a>
            </RegisterEntryDropdown>
          </div>

          <el-button type="primary" size="large" class="login-btn" :loading="loading" @click="handlePortalLogin">
            <span v-if="!loading">登录</span>
            <span v-else>正在登录...</span>
          </el-button>
        </el-form>
      </div>
    </el-dialog>

    <!-- Main Content Area -->
    <main class="portal-main" :class="{ 'has-config-header': !!headerComp }">
      <Transition name="fade-slide" mode="out-in">
        <!-- 游客端首页模板：/portal 直接渲染首页模板（栏目数据动态展示），不再强制重定向 -->
        <div v-if="isHome && (homeComp || homeLoading)" class="portal-home-template">
          <component :is="homeComp" v-if="homeComp" />
          <div v-else class="portal-home-loading" />
        </div>
        <!-- Dashboard / Hero Section for Portal Home（官网兜底：无首页模板亦无配置化头部时展示官网 landing） -->
        <div v-else-if="isHome && !homeComp && !homeLoading && !headerComp" class="hero-wrapper">
          <div class="hero-section">
            <div class="hero-content">
              <h1>梦想中的数字化工具</h1>
              <div class="hero-actions">
                <RegisterEntryDropdown>
                  <el-button type="primary" size="large" class="cta-btn primary">
                    注册<el-icon class="el-icon--right"><ArrowDown /></el-icon>
                  </el-button>
                </RegisterEntryDropdown>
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

        <!-- Render Child Pages via router-view（子路由页面；首页模板不可用时由兜底重定向离开） -->
        <div v-else class="inner-page-container">
          <!-- 谨慎修改：动态页面根可能是 Fragment 多根，若让 transition 直接包裹组件，
               离开时钩子挂在 Fragment vnode 上不会被回调 afterLeave，out-in 的 isLeaving 永久卡死导致新页面不渲染；
               用带 key 的单元素 div 包裹后，过渡节点恒为普通元素，动画与渲染均正常 -->
          <router-view v-slot="{ Component, route: currentRoute }">
            <transition name="fade-slide" mode="out-in">
              <div :key="currentRoute.path" class="inner-route-view">
                <component :is="Component" />
              </div>
            </transition>
          </router-view>
        </div>
      </Transition>
    </main>

    <!-- 配置化底部：当前应用存在「游客端底部模板」时所有页面统一使用（含内容页） -->
    <component :is="footerComp" v-if="footerComp" />
    <!-- Footer (Only on Home) 官网默认底部 -->
    <footer v-else-if="isHome" class="portal-footer">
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
import { ref, computed, watch, shallowRef, onMounted, onUnmounted, getCurrentInstance } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import useUserStore from '@/store/modules/user'
import usePermissionStore from '@/store/modules/permission'
import useAppStore from '@/store/modules/app'
import useTagsViewStore from '@/store/modules/tagsView'
import { getAppPath } from '@/utils/huidiandian'
import { isExternal } from '@/utils/validate'
import { getToken } from '@/utils/auth'
import { getCodeImg } from "@/api/login"
import { getGuestRouters } from '@/api/menu'
import { VideoPlay, Lightning, Connection, Cpu, User, Lock, CircleCheck, ArrowDown, ArrowRight, Close, Box } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import RegisterEntryDropdown from '@/components/RegisterEntryDropdown'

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

// 多站点：/portal/site/{siteCode} 为站点首页，/portal/site/{siteCode}/dynamic/... 为站点内容页
const siteCode = computed(() => {
  const matched = route.path.match(/\/portal\/site\/([^/]+)/)
  return matched ? decodeURIComponent(matched[1]) : ''
})
const isSiteMode = computed(() => !!siteCode.value)

// 基于路由路径判断是否为首页（参照 user.vue 的 route.path 检测方式）；站点模式以 /portal/site/{siteCode} 结尾为首页
const isHome = computed(() => {
  const path = route.path
  if (siteCode.value) return /\/portal\/site\/[^/]+\/?$/.test(path)
  return path === '/portal' || path === '/portal/' || path.endsWith('/portal') || path.endsWith('/portal/')
})
const isLoggedIn = computed(() => !!userStore.token && userStore.nickName)

// 电脑端门户发布状态：未发布已发布产物时整页不渲染，仅提示前往门户基础配置发布
const portalGateReady = ref(isSiteMode.value || !isHome.value)
let portalPromptShown = false

// ===== 游客端头部/底部模板：运行时按当前应用配置动态引用（无配置/加载失败自动回退官网样式） =====
// 模板 registry 记录存在于应用库（如 db_nlqp2t），其他应用无记录时接口返回失败 -> 回退官网样式，互不影响
const headerComp = shallowRef(null)
const footerComp = shallowRef(null)
// 游客端首页模板：/portal 直接渲染首页，渲染成功则不再重定向到旧门户首页（mhwzsy）
const homeComp = shallowRef(null)
const homeLoading = ref(true) // 首页模板加载中（避免首屏白屏闪烁）
let homeLoadSettled = false   // 首页模板加载是否已结束（无论成功/失败）
// 首屏启动遮罩：头部与首页模板 settle 后再放行，避免「官网默认头部 → 客户模板头部」替换跳变
const shellBooting = ref(true)
const BOOT_MAX_WAIT = 1200    // 兜底：模板缺失/接口异常时最多遮挡 1.2s，之后走原有回退逻辑
let bootTimer = null
const markShellReady = () => {
  if (!shellBooting.value) return
  shellBooting.value = false
  if (bootTimer) {
    clearTimeout(bootTimer)
    bootTimer = null
  }
}
const TEMPLATE_CATEGORY_ID = '343400000000000001'
const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path)

const PORTAL_HOME_TEMPLATE_ROUTE = '/dynamic/' + TEMPLATE_CATEGORY_ID + '/visitor_home_v01'

// 当前应用 appKey（/app/{appKey}/portal），主应用返回 null
const resolveAppKey = () => {
  const matched = route.path.match(/^\/app\/([^/]+)/)
  if (matched) return decodeURIComponent(matched[1])
  return appStore.appKey || sessionStorage.getItem('App-Id') || null
}

// 查询电脑端门户首页是否已发布：必须限定在当前应用库内查询，并确认产物真实可访问
const checkPcPortalPublished = async () => {
  const appKey = resolveAppKey()
  try {
    // 匿名接口需显式带 X-App-Id 才会切到应用库，否则会查到主库导致子应用误判为已发布
    const resp = await fetch(apiUrl('/api/lowcode/page/registry?route=' + encodeURIComponent(PORTAL_HOME_TEMPLATE_ROUTE)), {
      headers: appKey ? { 'X-App-Id': appKey } : {}
    })
    if (!resp.ok) return false
    const json = await resp.json()
    if (!json || json.code !== 200 || !json.data) return false
    const remoteUrl = json.data.remoteUrl || json.data.url || ''
    // 无正式版本时后端会拼出 /null/remoteEntry.js，视为未发布
    if (!json.data.currentVersion || !remoteUrl || remoteUrl.includes('/null/')) return false
    // registry 记录可能残留而构建产物已被清理，需实际校验产物入口是否可访问
    const entryUrl = remoteUrl.startsWith('http') ? remoteUrl : window.location.origin + remoteUrl
    const artifact = await fetch(entryUrl, { cache: 'no-store' })
    return artifact.ok
  } catch (e) {
    // 查询失败按未发布处理，避免未生成门户端的应用静默显示空白页
    console.warn('门户首页发布状态查询失败，按未发布处理', e)
    return false
  }
}

// 未发布电脑端：仅弹提示框，点击「点此发布」跳转本应用的门户基础配置
const promptPortalUnpublished = () => {
  if (portalPromptShown) return
  portalPromptShown = true
  ElMessageBox.alert('当前应用尚未发布门户端，点此发布', '提示', {
    confirmButtonText: '点此发布',
    type: 'warning',
    showClose: false,
    closeOnClickModal: false,
    closeOnPressEscape: false
  }).then(() => {
    const appKey = resolveAppKey()
    window.location.href = appKey
      ? '/app/' + encodeURIComponent(appKey) + '/system/visitorConfig/base'
      : '/system/visitorConfig/base'
  }).catch(() => {})
}

// 本地头部模板探测（调试）：匹配 dynamic/{任意目录}/visitor_header_v01.vue，供 loadHeaderTemplate 本地优先加载
const localHeaderMods = import.meta.glob('@/views/pc/dynamic/*/visitor_header_v01.vue')
// 本地底部模板探测（调试）：匹配 dynamic/{任意目录}/visitor_footer_v01.vue，供 loadFooterTemplate 本地优先加载
const localFooterMods = import.meta.glob('@/views/pc/dynamic/*/visitor_footer_v01.vue')
// 本地首页模板探测（调试）：匹配 dynamic/{任意目录}/visitor_home_v01.vue，供 loadHomeTemplate 本地优先加载
const localHomeMods = import.meta.glob('@/views/pc/dynamic/*/visitor_home_v01.vue')
// 站点模板探测（站点管理-一键生成产物）：匹配 dynamic/{站点目录}/site_{站点编码}_{header|footer|home}.vue
const localSiteHeaderMods = import.meta.glob('@/views/pc/dynamic/*/site_*_header.vue')
const localSiteFooterMods = import.meta.glob('@/views/pc/dynamic/*/site_*_footer.vue')
const localSiteHomeMods = import.meta.glob('@/views/pc/dynamic/*/site_*_home.vue')
// 本地多应用模板探测（调试）：匹配 _local/{appKey}/{模板目录}/visitor_*_v01.vue（挂载自 C:\dynamic\{appKey}）
// 占位符由 vite 插件处理：dev 展开为真实 _local glob，build 置空，不影响 build:prod
const localDevTemplateMods = import.meta.glob('__LOCAL_DYNAMIC_GLOB_PC__')

// 本地模板查找：优先 _local/{appKey}/{模板目录}/{页面}.vue（多应用挂载结构，dev 专属）；
// 再回退 dynamic/{模板目录}/{页面}.vue（历史直存结构）；均未命中返回 null（调用方回退远程 registry 产物）
const findLocalTemplate = (mods, pageCode) => {
  const appKey = appStore.appKey || 'main'
  const suffix = '/' + TEMPLATE_CATEGORY_ID + '/' + pageCode + '.vue'
  const devKey = Object.keys(localDevTemplateMods).find(k => k.endsWith('/_local/' + appKey + suffix))
  if (devKey) return localDevTemplateMods[devKey]
  const localKey = Object.keys(mods).find(k => k.endsWith(suffix))
  return localKey ? mods[localKey] : null
}

// 加载远程模板组件：registry 取产物入口 -> import -> module federation get（async 返回工厂）-> 取 default；并注入产物样式
const loadRemoteTemplate = async (pageCode, target) => {
  try {
    const resp = await fetch(apiUrl('/api/lowcode/page/registry?route=/dynamic/' + TEMPLATE_CATEGORY_ID + '/' + pageCode))
    const json = await resp.json()
    const entryUrl = json && json.data && (json.data.remoteUrl || json.data.url)
    if (!entryUrl) throw new Error('registry 未返回产物地址')
    const remoteUrl = entryUrl.startsWith('http') ? entryUrl : window.location.origin + entryUrl
    const baseUrl = remoteUrl.substring(0, remoteUrl.lastIndexOf('/') + 1)
    const mod = await import(/* @vite-ignore */ remoteUrl + '?t=' + Date.now())
    if (!mod || !mod.get) throw new Error('无效的远程模块入口')
    // 注入产物样式（同目录 page.css，忽略查询参数去重）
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
    // 无配置/加载失败属预期回退路径，仅警告不打扰
    console.warn('游客端模板加载失败，回退官网样式 [' + pageCode + ']', e)
  }
}

// 加载游客端头部模板：本地优先（调试用）——优先 _local/{appKey}/{categoryId} 多应用挂载结构（junction），回退 dynamic/{categoryId} 历史直存结构；直接加载本地源码（vite HMR 即时生效），缺失/失败时回退远程 registry 产物
const loadHeaderTemplate = async () => {
  const loader = findLocalTemplate(localHeaderMods, 'visitor_header_v01')
  if (loader) {
    try {
      const mod = await loader()
      headerComp.value = mod.default
      return
    } catch (e) {
      console.warn('本地头部模板加载失败，回退远程产物', e)
    }
  }
  return loadRemoteTemplate('visitor_header_v01', headerComp)
}

// 加载游客端底部模板：本地优先（调试用）——优先 _local/{appKey}/{categoryId} 多应用挂载结构（junction），回退 dynamic/{categoryId} 历史直存结构；直接加载本地源码（vite HMR 即时生效），缺失/失败时回退远程 registry 产物
const loadFooterTemplate = async () => {
  const loader = findLocalTemplate(localFooterMods, 'visitor_footer_v01')
  if (loader) {
    try {
      const mod = await loader()
      footerComp.value = mod.default
      return
    } catch (e) {
      console.warn('本地底部模板加载失败，回退远程产物', e)
    }
  }
  return loadRemoteTemplate('visitor_footer_v01', footerComp)
}

// 加载游客端首页模板：本地优先（调试用）——优先 _local/{appKey}/{categoryId} 多应用挂载结构（junction），回退 dynamic/{categoryId} 历史直存结构；直接加载本地源码（vite HMR 即时生效），缺失/失败时回退远程 registry 产物
const loadHomeTemplate = async () => {
  const loader = findLocalTemplate(localHomeMods, 'visitor_home_v01')
  if (loader) {
    try {
      const mod = await loader()
      homeComp.value = mod.default
      return
    } catch (e) {
      console.warn('本地首页模板加载失败，回退远程产物', e)
    }
  }
  return loadRemoteTemplate('visitor_home_v01', homeComp)
}

// 站点模板查找：按 dynamic/{站点目录}/{页面编码}.vue 文件后缀匹配（页面编码全局唯一）
const findLocalSiteTemplate = (mods, pageCode) => {
  const appKey = appStore.appKey || 'main'
  const devKey = Object.keys(localDevTemplateMods).find(k => k.endsWith('/_local/' + appKey + '/dynamic/' + pageCode + '.vue'))
  if (devKey) return localDevTemplateMods[devKey]
  const suffix = '/dynamic/' + pageCode + '.vue'
  const key = Object.keys(mods).find(k => k.endsWith(suffix))
  return key ? mods[key] : null
}

// 加载站点模板（头部/底部/首页）：本地优先（一键生成后即时生效），缺失/失败回退远程 registry 产物
const loadSiteTemplate = async (mods, pageCode, target) => {
  const loader = findLocalSiteTemplate(mods, pageCode)
  if (loader) {
    try {
      const mod = await loader()
      target.value = mod.default
      return
    } catch (e) {
      console.warn('本地站点模板加载失败，回退远程产物 [' + pageCode + ']', e)
    }
  }
  return loadRemoteTemplate(pageCode, target)
}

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

  // 门户首页：当前应用未发布电脑端时不渲染任何内容，仅提示前往门户基础配置发布
  if (!isSiteMode.value && isHome.value) {
    const published = await checkPcPortalPublished()
    if (!published) {
      portalGateReady.value = false
      homeLoading.value = false
      homeLoadSettled = true
      markShellReady()
      promptPortalUnpublished()
      return
    }
    portalGateReady.value = true
  }

  // 站点模式：并行加载站点头部/底部/首页模板；游客端模式：加载通用模板（无配置时 loadRemoteTemplate 内部回退，不影响官网展示）
  let headerTask
  let homeTask
  if (isSiteMode.value) {
    const code = siteCode.value
    headerTask = loadSiteTemplate(localSiteHeaderMods, 'site_' + code + '_header', headerComp)
    loadSiteTemplate(localSiteFooterMods, 'site_' + code + '_footer', footerComp)
    homeTask = loadSiteTemplate(localSiteHomeMods, 'site_' + code + '_home', homeComp).finally(() => {
      homeLoading.value = false
      homeLoadSettled = true
    })
  } else {
    headerTask = loadHeaderTemplate()
    loadFooterTemplate()
    // 首页模板加载结束后统一决策：成功则停留 /portal 展示首页；失败且头部模板就绪时兜底重定向旧门户首页
    homeTask = loadHomeTemplate().finally(() => {
      homeLoading.value = false
      homeLoadSettled = true
    })
  }
  // 首屏启动遮罩：首页等 header+home 双双 settle，内页只等 header；超时后一律放行
  Promise.allSettled(isHome.value ? [headerTask, homeTask] : [headerTask]).finally(markShellReady)
  bootTimer = setTimeout(markShellReady, BOOT_MAX_WAIT)

  // 不再主动 await generateRoutes
  // 由 permission.js 守卫根据路由分流策略自动平衡
})

// 站点与游客端/不同站点之间切换时（同一门户壳组件复用），重新加载对应头部/底部/首页模板
watch(siteCode, async (code) => {
  if (code) {
    portalGateReady.value = true
  } else {
    const published = await checkPcPortalPublished()
    portalGateReady.value = published
    if (!published) {
      homeLoading.value = false
      homeLoadSettled = true
      promptPortalUnpublished()
      return
    }
  }
  headerComp.value = null
  footerComp.value = null
  homeComp.value = null
  homeLoading.value = true
  if (code) {
    await Promise.allSettled([
      loadSiteTemplate(localSiteHeaderMods, 'site_' + code + '_header', headerComp),
      loadSiteTemplate(localSiteFooterMods, 'site_' + code + '_footer', footerComp),
      loadSiteTemplate(localSiteHomeMods, 'site_' + code + '_home', homeComp)
    ])
  } else {
    await Promise.allSettled([loadHeaderTemplate(), loadFooterTemplate(), loadHomeTemplate()])
  }
  homeLoading.value = false
  homeLoadSettled = true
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
  router.push(getAppPath(isSiteMode.value ? '/portal/site/' + siteCode.value : '/portal'))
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
  /* 横向裁剪用 clip 而非 hidden：hidden 会使本容器成为滚动容器，导致 visitor_header_v01 的吸顶 sticky 失效；clip 不创建滚动容器 */
  overflow-x: clip;
}

/* --- 首屏启动遮罩（与 index.html loader 视觉一致，模板就绪后淡出） --- */
.portal-boot-mask {
  position: fixed;
  inset: 0;
  z-index: 99999;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
  background: #ffffff;
}

.portal-boot-spinner {
  width: 42px;
  height: 42px;
  border: 3px solid #e6ebf2;
  border-top-color: #2d5fa8;
  border-radius: 50%;
  animation: portal-boot-spin 0.9s linear infinite;
}

.portal-boot-text {
  margin: 0;
  font-size: 14px;
  color: #8a94a6;
}

.portal-boot-fade-leave-active {
  transition: opacity 0.2s ease-out;
}

.portal-boot-fade-leave-to {
  opacity: 0;
}

@keyframes portal-boot-spin {
  to { transform: rotate(360deg); }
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

  &.has-config-header {
    padding-top: 0;

    .inner-page-container {
      min-height: 100vh;
      background: #f0f5fa;
    }
  }
}

.inner-page-container {
  width: 100%;
  min-height: calc(100vh - 70px);
  padding: 0;
  background: #f5f7fa;
  overflow: auto;
}

/* --- 游客端首页模板容器（模板自带全幅 banner 与内容区） --- */
.portal-home-template {
  min-height: 100vh;
  background: #f0f5fa;
}
.portal-home-loading {
  min-height: 100vh;
  background: #f0f5fa;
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
