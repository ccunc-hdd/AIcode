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
import { ref, onMounted, onActivated, watch, useAttrs, shallowRef } from 'vue'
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

import { useRoute } from 'vue-router'

const route = useRoute()

const loadDynamicComponent = async () => {
  if (!props.path) return
  loading.value = true
  remoteComponent.value = null
  
  // Remove trailing slashes if any
  const cleanPath = props.path.replace(/\/$/, '')

  // 仅对动态页面路径进行注册查询，其他静态/常规路径不参与
  const isDynamic = /\/(mobile\/)?dynamic\//.test(cleanPath)
  if (!isDynamic) {
    errorMsg.value = '该页面不是低代码动态编译页面，无需通过注册表加载'
    loading.value = false
    return
  }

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

onActivated(() => {
  if (!remoteComponent.value && !loading.value) {
    loadDynamicComponent()
  }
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
