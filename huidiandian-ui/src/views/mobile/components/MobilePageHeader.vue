<template>
  <header class="mobile-page-header">
    <div class="header-inner">
      <div class="header-side header-left">
        <van-icon v-if="showBack" name="arrow-left" size="20" @click="handleBack" />
      </div>
      <h1 class="header-title">{{ title }}</h1>
      <div class="header-side header-right">
        <slot name="right"></slot>
      </div>
    </div>
    <slot name="bottom"></slot>
  </header>
</template>

<script setup>
import { useRouter } from 'vue-router'

defineProps({
  /** 页面标题 */
  title: {
    type: String,
    default: ''
  },
  /** 是否显示返回按钮 */
  showBack: {
    type: Boolean,
    default: true
  }
})

const emit = defineEmits(['back'])
const router = useRouter()

const handleBack = () => {
  emit('back')
  router.back()
}
</script>

<style lang="scss" scoped>
.mobile-page-header {
  position: sticky;
  top: 0;
  z-index: 99;
  background: linear-gradient(180deg, #0F172A 0%, #1E293B 100%);
  color: #fff;
  border-bottom-left-radius: 24px;
  border-bottom-right-radius: 24px;
  padding-top: env(safe-area-inset-top);
}

.header-inner {
  display: flex;
  align-items: center;
  height: 52px;
  padding: 0 12px;
}

.header-side {
  width: 56px;
  display: flex;
  align-items: center;
}

.header-left {
  justify-content: flex-start;
}

.header-right {
  justify-content: flex-end;
}

.header-title {
  flex: 1;
  margin: 0;
  text-align: center;
  font-size: 17px;
  font-weight: 700;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>
