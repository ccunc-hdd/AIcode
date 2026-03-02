<template>
  <div class="iframe-container">
    <iframe :src="iframeSrc" width="100%" height="100%" frameborder="0"></iframe>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getToken } from '@/utils/auth'

const route = useRoute()
const pageId = ref(route.params.id)
const iframeSrc = ref('')

onMounted(() => {
  if (pageId.value) {
    const editorUrl = import.meta.env.VITE_APP_AMIS_EDITOR_URL || 'http://localhost:9000'
    const token = getToken() || ''
    iframeSrc.value = `${editorUrl}/index.html?token=${token}#/edit/${pageId.value}`
  }
})
</script>

<style scoped>
.iframe-container {
  width: 100%;
  height: 100vh;
  overflow: hidden;
}
</style>