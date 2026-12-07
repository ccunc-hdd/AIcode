<template>
  <div v-if="portalGateReady" class="m-portal-container">
    <!-- 配置化头部：当前应用存在「游客端手机端头部模板」时整体替换默认品牌条（无配置/加载失败自动回退） -->
    <component :is="headerComp" v-if="headerComp" />
    <!-- 默认品牌条（官网兜底） -->
    <header v-else class="m-default-header">
      <div class="m-default-inner">
        <span class="m-default-logo"><i class="fa-solid fa-graduation-cap"></i></span>
        <span class="m-default-name">{{ siteName || '在线学习' }}</span>
      </div>
    </header>

    <!-- 主内容区 -->
    <main class="m-portal-main">
      <!-- 游客端首页模板：/portal 直接渲染首页模板（栏目数据动态展示） -->
      <div v-if="isHome && (homeComp || homeLoading)" class="m-portal-home">
        <component :is="homeComp" v-if="homeComp" />
        <!-- 首页模板加载中骨架（避免首屏白屏闪烁） -->
        <div v-else class="m-home-loading">
          <div class="m-loading-line tall"></div>
          <div class="m-loading-line"></div>
          <div class="m-loading-line"></div>
        </div>
      </div>
      <!-- 首页但未配置首页模板：占位提示 -->
      <div v-else-if="isHome && !homeLoading && !homeComp" class="m-portal-empty">
        <i class="fa-regular fa-folder-open"></i>
        <p>首页模板未配置</p>
      </div>
      <!-- 非首页：子路由页面（内容页/注册页等） -->
      <div v-else class="m-inner-page">
        <router-view v-slot="{ Component }">
          <component :is="Component" />
        </router-view>
      </div>
    </main>

    <!-- 配置化底部：当前应用存在「游客端手机端底部模板」时所有页面统一使用（含内容页） -->
    <component :is="footerComp" v-if="footerComp" />
  </div>
</template>

<script setup>
import { ref, computed, shallowRef, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import useAppStore from '@/store/modules/app'

const route = useRoute()
const appStore = useAppStore()

// 基于路由路径判断是否为首页（与电脑端门户壳判断方式一致）
const isHome = computed(() => {
  const path = route.path
  return path === '/portal' || path === '/portal/' || path.endsWith('/portal') || path.endsWith('/portal/')
})

// 首页发布状态：未发布手机端门户首页时整页不渲染，仅提示前往门户基础配置发布
const portalGateReady = ref(!isHome.value)
let portalPromptShown = false

// 当前应用 appKey（/app/{appKey}/portal），主应用返回 null
const resolveAppKey = () => {
  const matched = route.path.match(/^\/app\/([^/]+)/)
  if (matched) return decodeURIComponent(matched[1])
  return appStore.appKey || sessionStorage.getItem('App-Id') || null
}

// ===== 游客端手机端头部/底部/首页模板：运行时按当前应用配置动态引用（无配置/加载失败自动回退默认样式） =====
// 模板 registry 记录存在于应用库（如 db_nlqp2t），其他应用无记录时接口返回失败 -> 回退默认样式，互不影响
const headerComp = shallowRef(null)
const footerComp = shallowRef(null)
const homeComp = shallowRef(null)
const homeLoading = ref(true) // 首页模板加载中（避免首屏白屏闪烁）
const siteName = ref('')
const TEMPLATE_CATEGORY_ID = '343400000000000001'
// 手机端模板 registry 路由前缀：/mobile/dynamic/{category}/{pageCode}（与电脑端 /dynamic/ 区分）
const MOBILE_ROUTE_PREFIX = '/mobile/dynamic/' + TEMPLATE_CATEGORY_ID + '/'
const apiUrl = (path) => (window.__HC_API_URL__ ? window.__HC_API_URL__(path) : path)
const MOBILE_HOME_TEMPLATE_ROUTE = MOBILE_ROUTE_PREFIX + 'visitor_home_m01'

// 查询手机端门户首页是否已发布：必须限定在当前应用库内查询，并确认产物真实可访问
const checkMobilePortalPublished = async () => {
  const appKey = resolveAppKey()
  try {
    // 匿名接口需显式带 X-App-Id 才会切到应用库，否则会查到主库导致子应用误判为已发布
    const resp = await fetch(apiUrl('/api/lowcode/page/registry?route=' + encodeURIComponent(MOBILE_HOME_TEMPLATE_ROUTE)), {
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
    console.warn('手机端门户首页发布状态查询失败，按未发布处理', e)
    return false
  }
}

// 未发布手机端：仅弹提示框，点击「点此发布」跳转本应用的门户基础配置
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

// 本地多应用模板探测（调试）：匹配 _local/{appKey}/{模板目录}/**/*.vue（挂载自 C:\chen\work\dynamic-mobile）
// 占位符由 vite 插件处理：dev 展开为真实 _local glob，build 置空，本地源码不会进入 build:prod 产物
const localDevMobileMods = import.meta.glob('__LOCAL_DYNAMIC_GLOB_MOBILE__')

// 加载远程模板组件：registry 取产物入口 -> import -> module federation get（async 返回工厂）-> 取 default；并注入产物样式
const loadRemoteTemplate = async (pageCode, target) => {
  try {
    const resp = await fetch(apiUrl('/api/lowcode/page/registry?route=' + MOBILE_ROUTE_PREFIX + pageCode))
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
    console.warn('游客端手机端模板加载失败，回退默认样式 [' + pageCode + ']', e)
  }
}

// 加载游客端手机端模板（头部/底部/首页）：本地优先（调试用）——按 appKey 从 _local/{appKey}/{categoryId} 读取（junction 挂载，各应用互不影响）；缺失/失败时回退远程 registry 产物
const loadTemplate = async (pageCode, target) => {
  const appKey = appStore.appKey || 'main'
  const suffix = '/' + TEMPLATE_CATEGORY_ID + '/' + pageCode + '.vue'
  const localKey = Object.keys(localDevMobileMods).find(k => k.endsWith('/_local/' + appKey + suffix))
  if (localKey) {
    try {
      const mod = await localDevMobileMods[localKey]()
      target.value = mod.default
      return
    } catch (e) {
      console.warn('本地手机端模板加载失败，回退远程产物 [' + pageCode + ']', e)
    }
  }
  await loadRemoteTemplate(pageCode, target)
}

// 读默认品牌条的站点名称（匿名 config 接口，无模板兜底时使用）
const loadSiteName = async () => {
  try {
    const resp = await fetch(apiUrl('/system/config/configKey/sys.visitor.siteName'))
    const json = await resp.json()
    if (json.code === 200 && json.msg && json.msg !== 'false') siteName.value = json.msg
  } catch (e) { /* 配置缺失时使用默认文案 */ }
}

onMounted(async () => {
  // 门户首页：当前应用未发布手机端门户首页时不渲染任何内容，仅提示前往门户基础配置发布
  if (isHome.value) {
    const published = await checkMobilePortalPublished()
    if (!published) {
      portalGateReady.value = false
      homeLoading.value = false
      promptPortalUnpublished()
      return
    }
  }
  portalGateReady.value = true

  // 并行加载游客端手机端头部/底部/首页模板（_local 本地文件优先，缺失/失败时回退远程 registry；均无配置时回退默认样式）
  loadTemplate('visitor_header_m01', headerComp)
  loadTemplate('visitor_footer_m01', footerComp)
  loadTemplate('visitor_home_m01', homeComp).finally(() => {
    homeLoading.value = false
  })
  loadSiteName()
})
</script>

<style lang="scss" scoped>
.m-portal-container {
  min-height: 100vh;
  background: #f0f5fa;
  display: flex;
  flex-direction: column;
  font-family: 'PingFang SC', 'Microsoft YaHei', 'Helvetica Neue', Arial, sans-serif;
}

/* 默认品牌条（未配置化头部时的兜底） */
.m-default-header {
  position: sticky;
  top: 0;
  z-index: 1000;
  height: 52px;
  background: linear-gradient(135deg, #0a1e3c 0%, #0f2a52 50%, #1a3a6c 100%);
  box-shadow: 0 2px 12px rgba(10, 30, 60, 0.25);
}

.m-default-inner {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 100%;
  padding: 0 16px;
  justify-content: center;
}

.m-default-logo {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: linear-gradient(135deg, #3a7bd5, #00d2ff);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 15px;
}

.m-default-name {
  font-size: 16px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 0.5px;
}

/* 主内容区：撑满剩余高度，避免底部模板贴顶 */
.m-portal-main {
  flex: 1;
  min-height: 0;
}

.m-portal-home {
  min-height: 100%;
}

.m-inner-page {
  min-height: 300px;
}

/* 首页模板加载骨架 */
.m-home-loading {
  padding: 12px;
}

.m-loading-line {
  height: 68px;
  border-radius: 10px;
  margin-bottom: 12px;
  background: linear-gradient(90deg, #e4ecf4 25%, #f1f6fa 50%, #e4ecf4 75%);
  background-size: 200% 100%;
  animation: m-portal-shimmer 1.4s infinite;
}

.m-loading-line.tall {
  height: 190px;
  border-radius: 12px;
}

@keyframes m-portal-shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

/* 首页未配置模板占位 */
.m-portal-empty {
  padding: 60px 16px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  color: #9db4c8;
}

.m-portal-empty i {
  font-size: 36px;
}

.m-portal-empty p {
  margin: 0;
  font-size: 14px;
  color: #7a8a9a;
}
</style>
