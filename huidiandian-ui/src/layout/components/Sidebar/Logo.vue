<template>
  <div class="sidebar-logo-container" :class="{ 'collapse': collapse }">
    <transition name="sidebarLogoFade">
      <router-link v-if="collapse" key="collapse" class="sidebar-logo-link" :to="getAppPath('/')">
        <img v-if="logo" :src="logo" class="sidebar-logo" />
        <h1 v-else class="sidebar-title">{{ title }}</h1>
      </router-link>
      <router-link v-else key="expand" class="sidebar-logo-link" :to="getAppPath('/')">
        <img v-if="logo" :src="logo" class="sidebar-logo" />
        <h1 class="sidebar-title">{{ title }}</h1>
      </router-link>
    </transition>
  </div>
</template>

<script setup>
import defaultLogo from '@/assets/logo/logo.svg'
import { getAppPath } from '@/utils/huidiandian'
import useSettingsStore from '@/store/modules/settings'
import variables from '@/assets/styles/variables.module.scss'
import { isHttp } from '@/utils/validate'

defineProps({
  collapse: {
    type: Boolean,
    required: true
  }
})

const title = ref(import.meta.env.VITE_APP_TITLE)
const settingsStore = useSettingsStore()

onMounted(() => {
  getSystemName()
})

function getSystemName() {
  settingsStore.getSystemName().then(name => {
    title.value = name
  })
}

function resolveLogoUrl(url) {
  if (!url) return defaultLogo
  if (isHttp(url) || url.startsWith('data:') || url.startsWith('blob:')) return url
  if (/^\d+$/.test(url)) {
    return import.meta.env.VITE_APP_BASE_API + `/system/file/preview?id=${url}`
  }
  return import.meta.env.VITE_APP_BASE_API + url
}

const logo = computed(() => resolveLogoUrl(settingsStore.sidebarLogoUrl))
const sideTheme = computed(() => settingsStore.sideTheme)

// 获取Logo背景色
const getLogoBackground = computed(() => {
  if (settingsStore.isDark) {
    return 'var(--sidebar-bg)'
  }
  if (sideTheme.value === 'theme-dark' || sideTheme.value === 'theme-top') {
    return 'transparent'
  }
  return variables.menuLightBg
})

// 获取Logo文字颜色
const getLogoTextColor = computed(() => {
  if (settingsStore.isDark) {
    return 'var(--sidebar-text)'
  }
  return sideTheme.value === 'theme-dark' || sideTheme.value === 'theme-top' ? '#fff' : variables.menuLightText
})
</script>

<style lang="scss" scoped>
.sidebar-title {
  font-size: 18px !important;
}

.sidebarLogoFade-enter-active {
  transition: opacity 1.5s;
}

.sidebarLogoFade-enter,
.sidebarLogoFade-leave-to {
  opacity: 0;
}

.sidebar-logo-container {
  position: relative;
  height: 50px;
  line-height: 50px;
  background: v-bind(getLogoBackground);
  text-align: center;
  overflow: hidden;

  & .sidebar-logo-link {
    height: 100%;
    width: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
    box-sizing: border-box;
    padding: 0 12px;

    & .sidebar-logo {
      width: 32px;
      height: 32px;
      flex-shrink: 0;
    }

    & .sidebar-title {
      margin: 0 0 0 12px;
      color: v-bind(getLogoTextColor);
      font-weight: 600;
      line-height: 50px;
      font-size: 14px;
      font-family: Avenir, Helvetica Neue, Arial, Helvetica, sans-serif;
      text-align: left;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
  }

  &.collapse {
    .sidebar-logo {
      margin-right: 0px;
    }
  }
}
</style>