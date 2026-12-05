<template>
  <div class="dynamic-renderer-wrapper" v-loading="loading">
    <!-- 本地开发模式:直接加载本地组件 -->
    <component
      v-if="localComponent"
      ref="innerCompRef"
      :is="localComponent"
      v-bind="attrs"
      :mode="mode"
      :id="id"
      @success="handleSuccess"
      @switch-mode="(m, i) => $emit('switch-mode', m, i)"
      :key="renderKey"
    />
    <!-- 远程生产模式:加载远程编译后的组件 -->
    <component
      v-else-if="remoteComponent"
      ref="innerCompRef"
      :is="remoteComponent"
      v-bind="attrs"
      :mode="mode"
      :id="id"
      @success="handleSuccess"
      @switch-mode="(m, i) => $emit('switch-mode', m, i)"
      :key="renderKey"
    />
    <el-empty v-else-if="!loading" :description="errorMsg || '无法加载动态组件'" />
  </div>
</template>

<script setup>
import { ref, onMounted, onActivated, onDeactivated, watch, useAttrs, shallowRef, defineExpose, nextTick } from 'vue'
import { getPageRegistry } from '@/api/lowCode/dynamicPage'
import { ensureLowcodeRuntimeGlobals } from '@/utils/ensureLowcodeRuntimeGlobals'
import { toRegistryRoute } from '@/utils/routeContext'

const props = defineProps({
  path: {
    type: String,
    required: true
  },
  mode: {
    type: String,
    default: 'add'
  },
  id: {
    type: [String, Number],
    default: null
  },
  // 新增:强制使用本地组件(用于调试)
  forceLocal: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['success', 'switch-mode'])

const attrs = useAttrs()
const loading = ref(true)
const remoteComponent = shallowRef(null)
const localComponent = shallowRef(null)
const errorMsg = ref('')
// 组件是否处于活跃状态（keep-alive 缓存中的页面不响应路由变化）
const isActive = ref(true)
// 子组件渲染 key：缓存期间冻结，避免 id 随路由变化导致子组件重建
const renderKey = ref(`${props.path}-${props.id || 'new'}-${props.mode || 'add'}`)

import { useRoute } from 'vue-router'

const route = useRoute()

// 路径到本地组件的映射表
const LOCAL_COMPONENT_MAP = {

}

// 本地源码优先加载（与 dynamicPageGuard 同一调试机制）：dev 模式下约定路径 /(mobile/)dynamic/{目录}/{页面}
// 命中 views/(pc|mobile)/dynamic 下同名 .vue 源码时直接渲染本地文件，Vite HMR 即时生效；
// 本地不存在时回退远程 registry 产物，保证生产行为不变
// （_local 子目录为本地开发专用的多应用源码挂载点，单独走下面的 dev glob）
const localPcPages = import.meta.glob(['../../views/pc/dynamic/**/*.vue', '!../../views/pc/dynamic/_local/**/*.vue'])
const localMobilePages = import.meta.glob(['../../views/mobile/dynamic/**/*.vue', '!../../views/mobile/dynamic/_local/**/*.vue'])
// 本地开发专用：_local/{appKey}/ 下多应用实体源码（junction 挂载，仅本机生效）。
// 占位符由 vite.config.js 的 local-dynamic-glob 插件处理：dev 展开为真实 glob；build:prod 替换为空对象，不进产物。
const localDevPcPages = import.meta.glob('__LOCAL_DYNAMIC_GLOB_PC__')
const localDevMobilePages = import.meta.glob('__LOCAL_DYNAMIC_GLOB_MOBILE__')

const resolveLocalLoader = (cleanPath) => {
  if (LOCAL_COMPONENT_MAP[cleanPath]) return LOCAL_COMPONENT_MAP[cleanPath]
  const dynamicSuffix = cleanPath.match(/(\/dynamic\/[^/]+\/[^/]+)$/)?.[1]
  if (dynamicSuffix && LOCAL_COMPONENT_MAP[dynamicSuffix]) return LOCAL_COMPONENT_MAP[dynamicSuffix]
  // 约定式本地源码探测：按路径中是否含 /mobile/dynamic/ 选择同端目录，仅同端匹配
  // （避免 PC 端弹窗打开 /dynamic/.../form 时误渲染移动端源码，跨端回退交回远程加载）；
  // 部分调用方（如 LcButtonLink）会传带 query/hash 的路径，探测前先剥离
  const probePath = cleanPath.split('?')[0].split('#')[0]
  const m = probePath.match(/\/(mobile\/)?dynamic\/(.+)$/)
  if (!m) return null
  const pageSubPath = m[2]
  // 本地开发专用：_local/{appKey}/ 下多应用实体源码优先（无 /app/{appKey} 前缀时默认 main）
  const devPages = m[1] ? localDevMobilePages : localDevPcPages
  const appKey = (probePath.match(/^\/app\/([^/]+)\//) || [])[1] || 'main'
  const devKey = Object.keys(devPages).find(k => k.endsWith('/_local/' + appKey + '/' + pageSubPath + '.vue'))
  if (devKey) return devPages[devKey]
  const localPages = m[1] ? localMobilePages : localPcPages
  const targetKey = Object.keys(localPages).find(k => k.endsWith('/' + pageSubPath + '.vue'))
  return targetKey ? localPages[targetKey] : null
}

const loadLocalComponent = async (cleanPath) => {
  const loader = resolveLocalLoader(cleanPath)
  if (!loader) return null

  try {
    const module = await loader()
    return module.default || module
  } catch (err) {
    console.error(`加载本地组件失败 [${cleanPath}]:`, err)
    return null
  }
}

const loadDynamicComponent = async () => {
  if (!props.path) return
  loading.value = true
  remoteComponent.value = null
  localComponent.value = null

  // 归一化为发布时登记的注册键（剥 /app 前缀、终端前缀与菜单目录段）
  const cleanPath = toRegistryRoute(props.path)

  // 仅对动态页面路径进行注册查询,其他静态/常规路径不参与
  const isDynamic = /\/(mobile\/)?dynamic\//.test(cleanPath)
  if (!isDynamic) {
    errorMsg.value = '该页面不是低代码动态编译页面,无需通过注册表加载'
    loading.value = false
    return
  }

  // 优先尝试加载本地组件(如果配置了 forceLocal 或开发环境下未指定 _version 时存在本地映射)
  const isDevMode = import.meta.env.DEV
  const hasVersionParam = !!(route && route.query && route.query._version)
  const shouldUseLocal = props.forceLocal || (isDevMode && !hasVersionParam && resolveLocalLoader(cleanPath))

  if (shouldUseLocal) {
    try {
      const component = await loadLocalComponent(cleanPath)
      if (component) {
        localComponent.value = component
        loading.value = false
        console.log(`[DynamicRenderer] 🛠️ 使用本地组件: ${cleanPath}`)
        return
      }
    } catch (err) {
      console.warn(`[DynamicRenderer] ⚠️ 本地组件加载失败,回退到远程:`, err)
    }
  }

  // 加载远程组件
  try {
    const version = route.query._version
    const res = await getPageRegistry(cleanPath, version)
    if (res.code === 200 && res.data) {
      // 修复路径中的双斜杠问题，同时保护协议头不被破坏
      let entryUrl = res.data.remoteUrl;
      const protocolMatch = entryUrl.match(/^https?:\/\//);
      if (protocolMatch) {
        const protocol = protocolMatch[0];
        const rest = entryUrl.substring(protocol.length).replace(/\/+/g, '/');
        entryUrl = protocol + rest;
      } else {
        entryUrl = entryUrl.replace(/\/+/g, '/');
      }

      const remoteUrl = entryUrl.startsWith('http') ? entryUrl : window.location.origin + entryUrl;
      const baseUrl = remoteUrl.substring(0, remoteUrl.lastIndexOf('/') + 1);
      const finalRemoteUrl = remoteUrl + '?t=' + Date.now();
      const cssUrl = baseUrl + 'page.css?t=' + Date.now();
      // get('./Page') 会 import page.js，其顶层会解构 useRouter；必须先就绪
      await ensureLowcodeRuntimeGlobals()
      const remoteModule = await import(/* @vite-ignore */ finalRemoteUrl)
      if (!remoteModule || !remoteModule.get) {
        errorMsg.value = '无效的远程模块入口'
        return
      }

      // 处理 CSS 加载，增加更健壮的重复项检查（忽略查询参数）
      const links = document.getElementsByTagName('link')
      let cssLoaded = false
      const targetCssPath = cssUrl.split('?')[0];

      for (let i = 0; i < links.length; i++) {
        const existingHref = links[i].href.split('?')[0];
        if (existingHref === targetCssPath) {
          cssLoaded = true
          break
        }
      }

      if (!cssLoaded) {
        const link = document.createElement('link')
        link.rel = 'stylesheet'
        link.type = 'text/css'
        link.href = cssUrl
        document.head.appendChild(link)
      }

      const factory = await remoteModule.get('./Page')
      if (typeof factory === 'function') {
        const pageModule = factory()
        remoteComponent.value = pageModule.default || pageModule
        console.log(`[DynamicRenderer] 🚀 使用远程组件: ${cleanPath}`)
      } else {
        errorMsg.value = '无法获取远程组件模块内容'
      }
    } else {
      // 远端未注册，尝试回退本地静态组件
      const localComp = await loadLocalComponent(cleanPath)
      if (localComp) {
        localComponent.value = localComp
        console.log(`[DynamicRenderer] 🛠️ 远端未注册，回退本地组件: ${cleanPath}`)
        return
      }
      errorMsg.value = res.msg || '页面未注册'
    }
  } catch (err) {
    // 远程加载异常，尝试回退本地静态组件
    try {
      const localComp = await loadLocalComponent(cleanPath)
      if (localComp) {
        localComponent.value = localComp
        console.log(`[DynamicRenderer] 🛠️ 远程异常，回退本地组件: ${cleanPath}`)
        return
      }
    } catch (_) {}
    errorMsg.value = '组件加载失败: ' + err.message
  } finally {
    loading.value = false
  }
}

const handleSuccess = (data) => {
  emit('success', data)
}

onMounted(() => {
  loadDynamicComponent()
})

onActivated(() => {
  isActive.value = true
  if (!remoteComponent.value && !loading.value) {
    loadDynamicComponent()
  }
})

onDeactivated(() => {
  isActive.value = false
})

watch([() => props.path, () => props.id, () => props.mode], () => {
  // 路由切换时，本组件会在 deactivated（keep-alive 缓存）之前先收到 props 变化
  // （pre-flush watch 早于路由 patch），因此延迟到本轮渲染结束后再检查活跃状态，
  // 避免缓存页面因 id 随路由变化而被错误重建子组件
  nextTick(() => {
    if (!isActive.value) return
    renderKey.value = `${props.path}-${props.id || 'new'}-${props.mode || 'add'}`
    loadDynamicComponent()
  })
})

// 1. 内部真实子组件ref
const innerCompRef = ref(null)

// 2. 通用中转函数，统一转发任意子组件方法
const callChildMethod = async (methodName, ...args) => {
  await nextTick()
  const child = innerCompRef.value
  // 双重校验，杜绝报错
  if (!child) {
    console.warn(`【动态渲染器】子组件未加载，无法执行 ${methodName}`)
    return null
  }
  if (typeof child[methodName] !== 'function') {
    console.warn(`【动态渲染器】子组件不存在方法：${methodName}`)
    return null
  }
  // 执行子组件方法，返回子组件结果
  return child[methodName](...args)
}

// 3. 批量暴露中转入口，父统一调用callChildMethod
defineExpose({
  callChildMethod
})
</script>

<style scoped>
.dynamic-renderer-wrapper {
  width: 100%;
}
</style>
