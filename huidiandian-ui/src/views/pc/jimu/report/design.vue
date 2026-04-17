<template>
  <div class="app-container">
    <i-frame :src="src" style="position:absolute;top:0;left: 0px;width: 100%;height: 100%;"></i-frame>
  </div>
</template>

<script setup>
import iFrame from "@/components/iFrame"
import { getToken } from "@/utils/auth"

const src = ref(import.meta.env.VITE_APP_BASE_API + '/jmreport/list?token=' + getToken())
</script>

<style scoped>
::v-deep .aui-logo,
.jimu-header {
  display: none !important;
}
</style>
