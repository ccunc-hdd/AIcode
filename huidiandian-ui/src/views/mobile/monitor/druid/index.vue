<template>
  <div class="druid-page">
    <mobile-page-header title="数据监控" />

    <div class="druid-tip">
      <van-icon name="info-o" class="tip-icon" />
      <span class="tip-text">数据监控为电脑版监控界面，建议在电脑上查看</span>
    </div>

    <div class="iframe-body">
      <i-frame v-model:src="url" />
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import iFrame from '@/components/iFrame'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const url = ref(import.meta.env.VITE_APP_BASE_API + '/druid/login.html')
</script>

<style lang="scss" scoped>
.druid-page {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 70px);
  height: calc(100dvh - 70px);
  background-color: #F8FAFC;
  overflow: hidden;
}

.druid-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
  margin: 10px 12px;
  padding: 10px 12px;
  background: #EFF6FF;
  border-radius: 12px;
  font-size: 12px;
  line-height: 1.5;
  color: #3B82F6;

  .tip-icon {
    flex-shrink: 0;
    font-size: 14px;
  }

  .tip-text {
    flex: 1;
    min-width: 0;
    word-break: break-all;
  }
}

.iframe-body {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  margin: 0 12px 12px;
  border-radius: 16px;
  background: #fff;

  /* iFrame 组件按桌面高度计算，这里改为占满手机端容器 */
  :deep(div) {
    height: 100% !important;
  }

  :deep(iframe) {
    display: block;
    width: 100%;
    height: 100%;
    border: 0;
  }
}
</style>
