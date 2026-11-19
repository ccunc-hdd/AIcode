<template>
    <i-frame :src="url" />
</template>

<script setup>
import iFrame from "@/components/iFrame"
import { getToken } from "@/utils/auth"

const route = useRoute()
const { proxy } = getCurrentInstance()
const url = ref("")

function resolveAppId() {
    return route.params.appKey || sessionStorage.getItem('App-Id') || '_MAIN_'
}

function getUrl() {
    // Support both path param :id and query param ?id=
    const id = route.params.id || route.query.id
    url.value = ""
    if (id) {
        url.value = import.meta.env.VITE_APP_BASE_API + '/drag/share/view/' + id + '?token=' + getToken() + '&appId=' + encodeURIComponent(resolveAppId())
    } else {
        proxy.$modal.msgError("报表不存在")
    }
}

watch(() => route.fullPath, () => {
    getUrl()
})

onMounted(() => {
    getUrl()
})
</script>
