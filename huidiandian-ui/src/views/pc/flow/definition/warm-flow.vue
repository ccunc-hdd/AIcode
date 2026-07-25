<template>
  <div :style="'height:' + height">
    <iframe id="warmChart" :src="url" style="width: 100%; height: 100%" />
  </div>
</template>

<script setup name="WarmFlow">
import { getToken } from "@/utils/auth";
import { ref, onMounted, onBeforeUnmount, getCurrentInstance } from 'vue'
import { useRoute } from 'vue-router'

const { proxy } = getCurrentInstance();
const route = useRoute();

const height = ref(document.documentElement.clientHeight - 94.5 + "px;");
const url = ref("");

function handleMessage(event) {
  // console.log(event.data.method, event);
  switch (event.data.method) {
    case "close":
      close();
      break;
  }
}

function close() {
  // 路由参数传递时间戳 来触发页面刷新
  const obj = { path: "/flow/definition", query: { t: Date.now(), pageNum: route.query.pageNum } };
  proxy.$tab.closeOpenPage(obj);
}

function handleTheme(theme) {
  // 获取目标窗口对象
  const targetWindow = document.getElementById('warmChart').contentWindow;
  targetWindow.postMessage({ type: theme }, "*");
}

onMounted(() => {
  // 流程定义id
  const id = route.params.id
  // 是否只显示设计器, true:只显示设计器 false:显示基础信息和设计器
  const onlyDesignShow = route.query.onlyDesignShow
  // 是否可编辑 , true:不可标记 false:可标记 (本身warm-flow工作流内部会通过发布状态自行判断是否可以编辑，但是如果是需要查看的场景可以单独可控制)
  const disabled = route.query.disabled
  // 子应用切库标识：iframe 内请求无法读到主站 sessionStorage，需经 URL 传入
  const appId = sessionStorage.getItem('App-Id') || '_MAIN_'
  const baseUrl = `${import.meta.env.VITE_APP_BASE_API}/warm-flow-ui/index.html?id=${id}&onlyDesignShow=${onlyDesignShow}&disabled=${disabled}&appId=${encodeURIComponent(appId)}`;
  url.value = baseUrl + `&Authorization=Bearer ` + getToken();
  // this.url = baseUrl + `&showGrid=true&Authorization=Bearer ` + getToken();
  window.addEventListener("message", handleMessage);
})

onBeforeUnmount(() => {
  window.removeEventListener("message", handleMessage);
})
</script>
