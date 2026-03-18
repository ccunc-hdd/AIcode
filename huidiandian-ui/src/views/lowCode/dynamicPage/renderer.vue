<template>
  <div class="dynamic-renderer-container" v-loading="loading">
    <div v-if="remoteComponent" class="app-container">
      <component :is="remoteComponent" v-bind="attrs" />
    </div>
    <el-empty v-else-if="!loading" :description="errorMsg || '无法加载动态组件'" />
  </div>
</template>

<script setup>
import { ref, onMounted, useAttrs } from 'vue'
import { useRoute } from 'vue-router'
import { getPageRegistry } from '@/api/lowCode/dynamicPage'

const route = useRoute()
const attrs = useAttrs()
const loading = ref(true)
const remoteComponent = ref(null)
const errorMsg = ref('')

const loadDynamicComponent = async () => {
  const routePath = route.path
  // Remove trailing slashes if any
  const cleanPath = routePath.replace(/\/$/, '')

  try {
    const res = await getPageRegistry(cleanPath)
    if (res.code === 200 && res.data) {
      // Build the base URL of the module directory
      // remoteUrl is something like /modules/test/v1.0.0/remoteEntry.js
      const entryUrl = res.data.remoteUrl
      const baseUrl = entryUrl.substring(0, entryUrl.lastIndexOf('/') + 1)
      const remoteUrl = window.location.origin + entryUrl + '?t=' + Date.now()

      // Dynamically import the remoteEntry.js, which exposes get() and init()
      const remoteModule = await import(/* @vite-ignore */ remoteUrl)

      if (!remoteModule || !remoteModule.get) {
        errorMsg.value = '无效的远程模块入口'
        return
      }

      // Load associated CSS if exists (Vite lib mode with cssCodeSplit: true produces page.css)
      // Since we can't easily guess the hash, we might need the backend to provide it 
      // or try to load 'page.css' if we changed build config to not use hash.
      // But for now, let's look for any .css file in the same directory if we had a manifest.
      // Alternatively, we can use a predictable name in build.js
      const cssUrl = window.location.origin + baseUrl + 'page.css?t=' + Date.now()
      const links = document.getElementsByTagName('link')
      let cssLoaded = false
      for (let i = 0; i < links.length; i++) {
        // Use baseUrl + 'page.css' to match exactly without query param
        if (links[i].href.includes(baseUrl + 'page.css')) {
          cssLoaded = true
          break
        }
      }
      if (!cssLoaded) {
        const link = document.createElement('link')
        link.rel = 'stylesheet'
        link.href = cssUrl
        document.head.appendChild(link)
      }

      // Call get('./Page') which returns a factory function
      const factory = await remoteModule.get('./Page')

      if (typeof factory === 'function') {
        // Call factory to get the module object
        const pageModule = factory()
        remoteComponent.value = pageModule.default || pageModule
      } else {
        errorMsg.value = '无法获取远程组件模块内容'
      }
    } else {
      errorMsg.value = res.msg || '页面未注册'
    }
  } catch (err) {
    console.error('Failed to load dynamic component:', err)
    errorMsg.value = '组件加载失败: ' + err.message
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadDynamicComponent()
})
</script>

<style scoped>
.dynamic-renderer-container {
  width: 100%;
  height: 100%;
  min-height: calc(100vh - 84px);
}
.app-container{
  padding:0;
}
</style>
