<template>
  <div ref="containerRef" class="amis-renderer"></div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch } from 'vue'
import useUserStore from '@/store/modules/user'
import request from '@/utils/request'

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
    default: () => { }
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

// API 请求拦截器，给 Amis 使用
const fetcher = ({
  url, // 接口地址
  method, // 请求方法 get、post、put、delete
  data, // 请求数据
  responseType,
  config, // 其他配置
  headers // 请求头
}) => {
  config = config || {}
  config.headers = config.headers || {}
  if (headers) {
    Object.assign(config.headers, headers)
  }

  // 避免 request.js 中的防重提交干扰（可选）
  config.headers.repeatSubmit = false

  method = method.toLowerCase()

  let reqConf = {
    ...config,
    url,
    method,
    responseType
  }

  if (method !== 'post' && method !== 'put' && method !== 'patch') {
    if (data) {
      reqConf.params = data
    }
  } else if (data && data instanceof FormData) {
    reqConf.headers['Content-Type'] = 'multipart/form-data'
    reqConf.data = data
  } else if (
    data &&
    typeof data !== 'string' &&
    !(data instanceof Blob) &&
    !(data instanceof ArrayBuffer)
  ) {
    reqConf.data = JSON.stringify(data)
    reqConf.headers['Content-Type'] = 'application/json'
  } else {
    reqConf.data = data
  }

  return request(reqConf).then(res => {
    // request.js 会直接返回数据体(res.data) 如果 code 是 200
    // 而且会自动剥除 axios 配置外壳
    // Amis 需要返回对象包含： { data: { status: 0, msg: '', data: {} } }

    // 兼容没有后端标准 code 的返回或者是 Blob
    if (res instanceof Blob || res instanceof ArrayBuffer) {
      return { data: res }
    }

    const adaptedData = {
      status: res.code === 200 ? 0 : (res.code || 0),
      msg: res.msg || '',
      data: res.data !== undefined ? res.data : res
    }
    return { data: adaptedData }
  }).catch(err => {
    return Promise.reject(err)
  })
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
    if (window.amisRequire) {
      const amis = window.amisRequire('amis/embed')
      renderer.value = amis.embed(containerRef.value, props.schema, {
        theme: 'cxd',
        locale: 'zh-CN'
      }, {
        fetcher: fetcher
      })
    }
  }
}

const destroyRenderer = () => {
  if (renderer.value) {
    if (typeof renderer.value.unmount === 'function') {
      renderer.value.unmount()
    } else if (typeof renderer.value.destroy === 'function') {
      renderer.value.destroy()
    }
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

defineExpose({
  getComponent: () => renderer.value
})
</script>

<style scoped>
.amis-renderer {
  width: 100%;
  height: 100%;
}
</style>