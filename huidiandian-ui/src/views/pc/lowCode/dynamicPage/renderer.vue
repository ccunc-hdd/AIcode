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
import { toRegistryRoute } from '@/utils/routeContext'

const route = useRoute()
const router = useRouter()

// 归一化为发布时登记的注册键（剥 /app 前缀、终端前缀与菜单目录段）
const routePath = computed(() => toRegistryRoute(route.path))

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
