<template>
  <div class="dynamic-page-renderer">
    <dynamic-renderer 
      :path="routePath" 
      :mode="route.query.mode" 
      :id="route.query.id"
      :key="routePath"
      @switch-mode="handleSwitchMode"
    />
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

// 自动剥离门户模式注入的 /portal 前缀，保证后端能找到页面注册信息
const routePath = computed(() => {
  const raw = route.path.replace(/\/$/, '')
  // 若经由门户导航，路径形如 /portal/dynamic/xxx，需还原为 /dynamic/xxx
  return raw.startsWith('/portal/') ? raw.slice('/portal'.length) : raw
})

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
.app-container{
  padding:0;
}
</style>
