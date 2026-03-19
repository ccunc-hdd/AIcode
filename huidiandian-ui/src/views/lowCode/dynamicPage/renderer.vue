<template>
  <div class="dynamic-page-renderer">
    <dynamic-renderer 
      :path="routePath" 
      :mode="route.query.mode" 
      :id="route.query.id"
      @switch-mode="handleSwitchMode"
    />
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

const routePath = computed(() => route.path.replace(/\/$/, ''))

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
