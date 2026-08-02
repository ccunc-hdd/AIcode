<template>
  <div class="lc-flow-chart" :class="customClass" :style="customStyle">
    <iframe
      v-if="chartUrl"
      :key="chartUrl"
      class="lc-flow-chart-iframe"
      :src="chartUrl"
      frameborder="0"
    />
    <el-empty v-else description="暂无流程图" :image-size="80" />
  </div>
</template>

<script setup name="LcFlowChart">
import { ref, watch } from 'vue'
import { getToken } from '@/utils/auth'

const props = defineProps({
  customClass: {
    type: String,
    default: ''
  },
  customStyle: {
    type: [String, Object],
    default: ''
  },
  instanceId: {
    type: [String, Number],
    default: null
  }
})

const chartUrl = ref('')

function buildChartUrl(id) {
  if (id == null || id === '') return ''
  const appId = sessionStorage.getItem('App-Id') || '_MAIN_'
  const baseApi = import.meta.env.VITE_APP_BASE_API || ''
  const token = getToken()
  return `${baseApi}/warm-flow-ui/index.html?id=${id}&type=FlowChart&appId=${encodeURIComponent(appId)}&Authorization=Bearer ${token}`
}

watch(
  () => props.instanceId,
  (id) => {
    chartUrl.value = buildChartUrl(id)
  },
  { immediate: true }
)
</script>

<style scoped>
.lc-flow-chart {
  width: 100%;
  min-height: 480px;
  height: calc(100vh - 320px);
  max-height: 720px;
}

.lc-flow-chart-iframe {
  width: 100%;
  height: 100%;
  border: none;
  display: block;
  background: #fff;
}
</style>
