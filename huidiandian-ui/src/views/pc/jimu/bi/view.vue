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

const JM_CUSTOM_HEADER_KEY = 'JmReport-Custom-Header'

/** 进入积木大屏预览前，把当前应用标识写入引擎 request.js 读取的 localStorage 头，
 *  使预览的所有请求都携带 X-App-Id，从而绑定本应用库（db_{appKey}），
 *  与 URL 是否带 appId 无关。主站（_MAIN_）不属任何应用，删除该键保持原有行为。 */
function applyJmReportAppHeader() {
    const appKey = resolveAppId()
    if (appKey === '_MAIN_') {
        window.localStorage.removeItem(JM_CUSTOM_HEADER_KEY)
    } else {
        window.localStorage.setItem(JM_CUSTOM_HEADER_KEY, JSON.stringify({ 'X-App-Id': appKey }))
    }
}

function getUrl() {
    applyJmReportAppHeader()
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
