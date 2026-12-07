<template>
  <div :style="'height:' + height">
    <iframe :src="url" style="width: 100%; height: 100%" />
  </div>
</template>

<script setup name="WarmForm">
import { getToken } from "@/utils/auth";
import { ref, onMounted, onBeforeUnmount, getCurrentInstance } from 'vue'
import { useRoute } from 'vue-router'

const { proxy } = getCurrentInstance();
const route = useRoute();

const height = ref(document.documentElement.clientHeight - 94.5 + "px;");
const url = ref("");

function handleMessage(event) {
  switch (event.data.method) {
    case "close":
      close();
      break;
  }
}

function close() {
  const obj = { path: "/flow/form" };
  proxy.$tab.closeOpenPage(obj);
}

onMounted(() => {
  const appId = sessionStorage.getItem('App-Id') || '_MAIN_'
  url.value = `${import.meta.env.VITE_APP_BASE_API}/warm-flow-ui/index.html?type=form&id=${route.params.id}&disabled=${route.query.disabled}&appId=${encodeURIComponent(appId)}&Authorization=Bearer ` + getToken();
  window.addEventListener("message", handleMessage);
})

onBeforeUnmount(() => {
  window.removeEventListener("message", handleMessage);
})
</script>
