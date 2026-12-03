<template>
  <section class="app-main" :class="{ 'no-copyright': !settingsStore.footerVisible }">
    <router-view v-slot="{ Component, route }">
      <transition v-if="!route.meta.link" name="fade-transform">
        <keep-alive :include="filterCachedViews">
          <component v-if="Component" :is="Component" :key="route.fullPath"/>
        </keep-alive>
      </transition>
    </router-view>
    <AgentEntryButton
      v-if="agentEntryPageId || agentEntryPageCode"
      :page-id="agentEntryPageId"
      :page-code="agentEntryPageCode"
    />
    <iframe-toggle />
    <copyright />
  </section>
</template>

<script setup>
import copyright from "./Copyright/index"
import iframeToggle from "./IframeToggle/index"
import useTagsViewStore from '@/store/modules/tagsView'
import useAppStore from '@/store/modules/app'
import useSettingsStore from '@/store/modules/settings'
import AgentEntryButton from '@/components/AgentEntryButton/index.vue'
import { resolveAgentEntryPageCode } from '@/utils/agentEntry'

const route = useRoute()
const agentEntryPageCode = computed(() => resolveAgentEntryPageCode(route))
const agentEntryPageId = computed(() => route.meta?.pageId || null)
const tagsViewStore = useTagsViewStore()
const appStore = useAppStore()
const settingsStore = useSettingsStore()

// 过滤和处理子应用的缓存组件名称。由于子应用的路由 name 在 permission.js 中会被增加前缀：`app_${appKey}_${route.name}`
// 而 Vue 组件定义（如 .vue SFC）的组件 `name` 仍为原本的原始名，导致 keep-alive 因不匹配无法进行缓存。
// 这里通过计算属性，动态把子应用路由包含的原始组件名也推入到 keep-alive 的 include 列表中，以支持组件的缓存。
const filterCachedViews = computed(() => {
  const views = tagsViewStore.cachedViews
  const result = [...views]
  views.forEach(name => {
    if (name && name.startsWith('app_')) {
      let originalName = null
      if (appStore.appKey) {
        const prefix = `app_${appStore.appKey}_`
        if (name.startsWith(prefix)) {
          originalName = name.substring(prefix.length)
        }
      }
      // 兜底正则提取：/app_${appKey}_${originalName}/
      if (!originalName) {
        const match = name.match(/^app_[^_]+_(.*)$/)
        if (match && match[1]) {
          originalName = match[1]
        }
      }
      if (originalName && !result.includes(originalName)) {
        result.push(originalName)
      }
    }
  })
  // 低代码动态页统一走 renderer 组件，其 name 与路由 name 不同，需显式加入 include
  if (!result.includes('DynamicPageRenderer')) {
    result.push('DynamicPageRenderer')
  }
  return result
})

onMounted(() => {
  addIframe()
})

watchEffect(() => {
  addIframe()
})

function addIframe() {
  if (route.meta.link) {
    useTagsViewStore().addIframeView(route)
  }
}
</script>

<style lang="scss">
.app-main {
  /* 50= navbar  50; 使用固定 height 而非 min-height，确保 overflow-y: auto 在 SPA 路由切换时稳定触发滚动条 */
  height: calc(100vh - 50px);
  width: 100%;
  position: relative;
  overflow-y: auto;
  padding: 10px;
  padding-bottom: 36px;
}

.fixed-header + .app-main {
  overflow-y: auto;
  scrollbar-gutter: auto;
  height: calc(100vh - 50px);
  min-height: 0px;
}

.fixed-header + .app-main {
  margin-top: 35px;
}

.hasTagsView {
  .app-main {
    /* 84 = navbar + tags-view = 50 + 34 */
    height: calc(100vh - 84px);
  }

  .fixed-header + .app-main {
    height: calc(100vh - 84px);
    min-height: 0px;
  }
}

/* 移动端fixed-header优化 */
@media screen and (max-width: 991px) {
  .fixed-header + .app-main {
    padding-bottom: max(60px, calc(constant(safe-area-inset-bottom) + 40px));
    padding-bottom: max(60px, calc(env(safe-area-inset-bottom) + 40px));
    overscroll-behavior-y: none;
  }

  .hasTagsView .fixed-header + .app-main {
    padding-bottom: max(60px, calc(constant(safe-area-inset-bottom) + 40px));
    padding-bottom: max(60px, calc(env(safe-area-inset-bottom) + 40px));
    overscroll-behavior-y: none;
  }
}

@supports (-webkit-touch-callout: none) {
  @media screen and (max-width: 991px) {
    .fixed-header + .app-main {
      padding-bottom: max(17px, calc(constant(safe-area-inset-bottom) + 10px));
      padding-bottom: max(17px, calc(env(safe-area-inset-bottom) + 10px));
      height: calc(100svh - 50px);
      height: calc(100dvh - 50px);
    }

    .hasTagsView .fixed-header + .app-main {
      padding-bottom: max(17px, calc(constant(safe-area-inset-bottom) + 10px));
      padding-bottom: max(17px, calc(env(safe-area-inset-bottom) + 10px));
      height: calc(100svh - 84px);
      height: calc(100dvh - 84px);
    }
  }
}

/* 未开启底部版权时，不再为其预留底部间距（含窄屏媒体查询下的兜底间距），避免页面底部出现空白区域 */
.app-main.no-copyright,
.fixed-header + .app-main.no-copyright,
.hasTagsView .fixed-header + .app-main.no-copyright {
  padding-bottom: 0;
}
</style>

<style lang="scss">
::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

::-webkit-scrollbar-track {
  background-color: #f1f1f1;
}

::-webkit-scrollbar-thumb {
  background-color: #c0c0c0;
  border-radius: 3px;
}
</style>
