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

        // 根据路由路径判断使用哪个编辑器
        // /low-code/design-form/:id -> edit-form
        // /low-code/design/:id      -> edit
        const isFormDesign = route.path.includes('design-form')
        const editorType = isFormDesign ? 'edit-form' : 'edit'
        iframeSrc.value = `${editorUrl}/index.html?token=${token}#/${editorType}/${pageId.value}`
        console.log('Final design.vue iframeSrc:', iframeSrc.value)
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
