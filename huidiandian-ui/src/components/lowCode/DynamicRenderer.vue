<template>
  <div class="dynamic-renderer-wrapper" v-loading="loading">
    <component 
      v-if="remoteComponent" 
      :is="remoteComponent" 
      v-bind="attrs"
      :mode="mode"
      :id="id"
      @success="handleSuccess"
      @switch-mode="(m, i) => $emit('switch-mode', m, i)"
      :key="`${path}-${id || 'new'}-${mode || 'add'}`"
    />
    <el-empty v-else-if="!loading" :description="errorMsg || '无法加载动态组件'" />
  </div>
</template>

<script setup>
import { ref, onMounted, watch, useAttrs, shallowRef } from 'vue'
import { getPageRegistry } from '@/api/lowCode/dynamicPage'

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
  }
})

const emit = defineEmits(['success', 'switch-mode'])

const attrs = useAttrs()
const loading = ref(true)
const remoteComponent = shallowRef(null)
const errorMsg = ref('')

const loadDynamicComponent = async () => {
  if (!props.path) return
  loading.value = true
  remoteComponent.value = null
  
  // Remove trailing slashes if any
  const cleanPath = props.path.replace(/\/$/, '')

  try {
    const res = await getPageRegistry(cleanPath)
    if (res.code === 200 && res.data) {
      // 修复路径中的双斜杠问题，防止在移动端环境下解析失败
      const entryUrl = res.data.remoteUrl.replace(/\/+/g, '/')
      const baseUrl = entryUrl.substring(0, entryUrl.lastIndexOf('/') + 1)
      const remoteUrl = window.location.origin + entryUrl + '?t=' + Date.now()

      const remoteModule = await import(/* @vite-ignore */ remoteUrl)
      if (!remoteModule || !remoteModule.get) {
        errorMsg.value = '无效的远程模块入口'
        return
      }

      const cssUrl = window.location.origin + baseUrl + 'page.css?t=' + Date.now()
      const links = document.getElementsByTagName('link')
      let cssLoaded = false
      for (let i = 0; i < links.length; i++) {
        // 使用完整路径匹配，并处理可能的重复斜杠
        const normalizedHref = links[i].href.replace(/\/+/g, '/')
        if (normalizedHref.includes(baseUrl + 'page.css')) {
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
      } else {
        errorMsg.value = '无法获取远程组件模块内容'
      }
    } else {
      errorMsg.value = res.msg || '页面未注册'
    }
  } catch (err) {
    // console.error('Failed to load dynamic component:', err)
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

watch(() => [props.path, props.id, props.mode], () => {
  loadDynamicComponent()
})
</script>

<style scoped>
.dynamic-renderer-wrapper {
  width: 100%;
}
</style>
