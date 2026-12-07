<template>
  <div :style="'height:' + height">
    <iframe id="warmChart" :src="url" style="width: 100%; height: 100%" />
  </div>
</template>

<script setup name="WarmChart">
import { getToken } from "@/utils/auth";
import { ref, watch } from 'vue'

const props = defineProps({
  // 组件调用时传入的流程实例ID
  insId: { type: [String, Number], default: null }
})

const height = ref(document.documentElement.clientHeight - 200 + "px;");
const url = ref("");

watch(() => props.insId, (newVal) => {
  if (newVal) {
    const appId = sessionStorage.getItem('App-Id') || '_MAIN_'
    const baseUrl = `${import.meta.env.VITE_APP_BASE_API}/warm-flow-ui/index.html?id=${newVal}&type=FlowChart&appId=${encodeURIComponent(appId)}`;
    url.value = baseUrl + `&Authorization=Bearer ${getToken()}`;
  }
}, { immediate: true });

function handleTheme(theme) {
  // 获取目标窗口对象
  const targetWindow = document.getElementById('warmChart').contentWindow;
  targetWindow.postMessage({ type: theme }, "*");
}
</script>
