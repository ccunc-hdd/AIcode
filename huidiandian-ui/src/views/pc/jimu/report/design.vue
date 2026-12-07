<template>
  <div class="jimu-page-container" v-loading="loading" element-loading-text="正在加载报表设计器...">
    <iframe
      ref="frameRef"
      :src="src"
      frameborder="no"
      scrolling="auto"
      class="jimu-frame"
      :class="{ 'is-ready': !loading }"
      @load="onFrameLoad"
    />
  </div>
</template>

<script setup>
import { getToken } from "@/utils/auth"
import { useJimuBrandHider } from "../useJimuBrandHider"

const route = useRoute()

function resolveAppId() {
  return route.params.appKey || sessionStorage.getItem('App-Id') || '_MAIN_'
}

const JM_CUSTOM_HEADER_KEY = 'JmReport-Custom-Header'

/** 进入积木报表列表/设计器前，把当前应用标识写入引擎 request.js 读取的 localStorage 头，
 *  使列表、设计器、预览的所有请求都携带 X-App-Id，从而绑定本应用库（db_{appKey}），
 *  与 URL 是否带 appId 无关。主站（_MAIN_）不属任何应用，删除该键保持原有行为。 */
function applyJmReportAppHeader() {
  const appKey = resolveAppId()
  if (appKey === '_MAIN_') {
    window.localStorage.removeItem(JM_CUSTOM_HEADER_KEY)
  } else {
    window.localStorage.setItem(JM_CUSTOM_HEADER_KEY, JSON.stringify({ 'X-App-Id': appKey }))
  }
}

applyJmReportAppHeader()

const frameRef = ref(null)
const src = ref(import.meta.env.VITE_APP_BASE_API + '/jmreport/list?token=' + getToken() + '&appId=' + encodeURIComponent(resolveAppId()))

const { loading, onFrameLoad } = useJimuBrandHider(frameRef)
</script>

<style scoped>
.jimu-page-container {
  position: relative;
  width: 100%;
  height: calc(100vh - 84px);
  overflow: hidden;
}

.jimu-frame {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  border: 0;
  opacity: 0;
  transition: opacity 0.25s ease-in-out;
}

.jimu-frame.is-ready {
  opacity: 1;
}
</style>
