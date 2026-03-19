<template>
  <div class="map-select">
    <el-input v-model="address" readonly :placeholder="placeholder">
      <template #append>
        <el-button icon="Location" @click="openMap">地图选点</el-button>
      </template>
    </el-input>

    <el-dialog v-model="visible" title="选择位置" width="800px" append-to-body>
      <div id="amap-container" style="height: 400px; width: 100%"></div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="visible = false">取消</el-button>
          <el-button type="primary" @click="confirmLocation">确定</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'

const props = defineProps({
  modelValue: String,
  placeholder: {
    type: String,
    default: '点击按钮选择位置'
  }
})

const emit = defineEmits(['update:modelValue'])

const address = ref('')
const visible = ref(false)
const marker = ref(null)
const selectedPoint = ref(null)
let map = null

watch(() => props.modelValue, (val) => {
  address.value = val || ''
}, { immediate: true })

const openMap = () => {
  visible.value = true
  initMap()
}

const initMap = () => {
  if (map) return
  // 这里是一个演示用的占位实现，实际项目中应引入高德地图 SDK
  setTimeout(() => {
    const container = document.getElementById('amap-container')
    if (container) {
      container.innerHTML = '<div style="display:flex;align-items:center;justify-content:center;height:100%;background:#f0f2f5;color:#909399">高德地图加载中... (请在 main.js 中配置 AMap Key)</div>'
    }
  }, 500)
}

const confirmLocation = () => {
  // 模拟选点成功
  const mockAddr = "经度:116.397428, 纬度:39.90923"
  address.value = mockAddr
  emit('update:modelValue', mockAddr)
  visible.value = false
}
</script>

<style scoped>
.map-select {
  width: 100%;
}
</style>
