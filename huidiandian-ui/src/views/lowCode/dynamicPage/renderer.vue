<template>
  <div class="dynamic-renderer-container" v-loading="loading">
    <component :is="remoteComponent" v-if="remoteComponent" v-bind="attrs" />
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
  const pageCode = route.params.pageCode
  const routePath = "/dynamic/" + pageCode

  try {
    const res = await getPageRegistry(routePath)
    if (res.code === 200 && res.data) {
      // Build the base URL of the module directory
      // remoteUrl is something like /modules/test/v1.0.0/remoteEntry.js
      const remoteUrl = window.location.origin + res.data.remoteUrl + '?t=' + Date.now()

      // Dynamically import the remoteEntry.js, which exposes get() and init()
      const remoteModule = await import(/* @vite-ignore */ remoteUrl)

      if (!remoteModule || !remoteModule.get) {
        errorMsg.value = '无效的远程模块入口'
        return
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
  padding: 20px;
}
</style>
