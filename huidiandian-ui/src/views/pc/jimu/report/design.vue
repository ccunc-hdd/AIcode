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
