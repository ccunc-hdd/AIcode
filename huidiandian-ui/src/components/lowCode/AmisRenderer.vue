<template>
  <div ref="containerRef" class="amis-renderer"></div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch } from 'vue'
import useUserStore from '@/store/modules/user'

const props = defineProps({
  schema: {
    type: Object,
    default: () => ({})
  },
  type: {
    type: String,
    default: 'preview', // 'preview' 或 'editor'
    validator: (value) => ['preview', 'editor'].includes(value)
  },
  onSchemaChange: {
    type: Function,
    default: () => {}
  }
})

const emit = defineEmits(['schema-change'])

const containerRef = ref(null)
const renderer = ref(null)
const userStore = useUserStore()
const resourcesLoaded = ref(false)

// 动态加载资源
const loadResource = (url, type = 'script') => {
  return new Promise((resolve, reject) => {
    const el = document.createElement(type === 'script' ? 'script' : 'link')
    if (type === 'script') {
      el.src = url
      el.onload = resolve
      el.onerror = reject
    } else {
      el.rel = 'stylesheet'
      el.href = url
      resolve()
    }
    document.head.appendChild(el)
  })
}

// 身份认证 Token 注入
const fetcher = (config) => {
  // 从 Pinia 或本地存储获取 Token
  const token = userStore.token || localStorage.getItem('token')
  if (token) {
    config.headers = {
      ...config.headers,
      Authorization: `Bearer ${token}`
    }
  }
  return config
}

const initRenderer = () => {
  if (!containerRef.value || !resourcesLoaded.value) return

  if (props.type === 'editor') {
    // 初始化编辑器
    if (window.AmisEditor) {
      const { createEditor } = window.AmisEditor
      renderer.value = createEditor({
        container: containerRef.value,
        schema: props.schema,
        theme: 'cxd',
        locale: 'zh-CN',
        fetcher: fetcher,
        onSchemaChange: (schema) => {
          props.onSchemaChange(schema)
          emit('schema-change', schema)
        }
      })
    }
  } else {
    // 初始化预览器
    if (window.amis) {
      const { render } = window.amis
      renderer.value = render(containerRef.value, props.schema, {
        theme: 'cxd',
        locale: 'zh-CN',
        fetcher: fetcher
      })
    }
  }
}

const destroyRenderer = () => {
  if (renderer.value) {
    renderer.value.destroy()
    renderer.value = null
  }
}

onMounted(async () => {
  try {
    // 按顺序加载本地资源
    await loadResource('/libs/amis/sdk/cxd.css', 'link')
    await loadResource('/libs/amis/sdk/helper.css', 'link')
    await loadResource('/libs/amis/sdk/iconfont.css', 'link')
    await loadResource('/libs/amis/sdk/sdk.js', 'script')
    
    // // 如果是编辑器模式，加载编辑器资源
    // if (props.type === 'editor') {
    //   // 使用 CDN 加载编辑器资源（本地下载失败）
    //   await loadResource('https://unpkg.com/amis-editor@latest/dist/style.css', 'link')
    //   await loadResource('https://unpkg.com/amis-editor@latest/dist/index.js', 'script')
    // }
    
    resourcesLoaded.value = true
    initRenderer()
  } catch (error) {
    console.error('Failed to load amis resources:', error)
  }
})

onUnmounted(() => {
  destroyRenderer()
})

watch(
  () => props.schema,
  () => {
    destroyRenderer()
    initRenderer()
  },
  { deep: true }
)

watch(
  () => props.type,
  async (newType) => {
    destroyRenderer()
    
    // 如果切换到编辑器模式，加载编辑器资源
    if (newType === 'editor' && !window.AmisEditor) {
      try {
        // 使用 CDN 加载编辑器资源（本地下载失败）
        await loadResource('https://unpkg.com/amis-editor@latest/dist/style.css', 'link')
        await loadResource('https://unpkg.com/amis-editor@latest/dist/index.js', 'script')
      } catch (error) {
        console.error('Failed to load amis editor resources:', error)
      }
    }
    
    initRenderer()
  }
)
</script>

<style scoped>
.amis-renderer {
  width: 100%;
  height: 100%;
}
</style>