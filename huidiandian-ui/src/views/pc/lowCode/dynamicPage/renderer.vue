<template>
  <div class="dynamic-page-renderer">
    <dynamic-renderer :path="routePath" :mode="route.query.mode" :id="route.query.id" :key="routePath"
      @switch-mode="handleSwitchMode" />
    <agent-entry-button v-if="pageId || pageCode" :page-id="pageId" :page-code="pageCode" />
  </div>
</template>

<script setup name="DynamicPageRenderer">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AgentEntryButton from '@/components/AgentEntryButton/index.vue'

const route = useRoute()
const router = useRouter()

// 自动剥离终端工作模式前缀（如 /dev, /user-mode, /portal），但保留子应用前缀和 /mobile 前缀
// 这样才能匹配 index.vue 发布时生成的完整路径
const routePath = computed(() => {
  let raw = route.path.replace(/\/$/, '')
  // 剥离工作模式前缀 (dev, user-mode, portal)
  raw = raw.replace(/\/(dev|user-mode|portal)(\/|$)/, '$2')
  if (!raw.startsWith('/')) raw = '/' + raw
  return raw
})

// 低代码页面的页面编码：取路由最后一段（/dynamic/{table}/{pageCode}）
const pageCode = computed(() => {
  const parts = routePath.value.split('/').filter(Boolean)
  return parts.length ? parts[parts.length - 1] : ''
})

const pageId = computed(() => route.meta?.pageId || null)

const handleSwitchMode = (newMode, newId) => {
  if (router && route.path.startsWith('/dynamic/')) {
    const targetQuery = { ...route.query, mode: newMode };
    if (newId) {
      targetQuery.id = newId;
    }
    router.push({ path: route.path, query: targetQuery });
  }
}
</script>

<style scoped>
.dynamic-page-renderer {
  width: 100%;
  min-height: calc(100vh - 84px);
}
</style>

<style scoped>
.dynamic-renderer-container {
  width: 100%;
  height: 100%;
  min-height: calc(100vh - 84px);
}

.app-container {
  padding: 0;
}
</style>
