<template>
  <div id="tags-view-container" class="tags-view-container">
    <scroll-pane ref="scrollPaneRef" class="tags-view-wrapper" @scroll="handleScroll">
      <router-link v-for="tag in visitedViews" :key="tag.path" :data-path="tag.path"
        :class="{ 'active': isActive(tag), 'has-icon': tagsIcon }"
        :to="{ path: tag.path, query: tag.query }" class="tags-view-item"
        :style="activeStyle(tag)" @click.middle="!isAffix(tag) ? closeSelectedTag(tag) : ''"
        @click="handleTagClick(tag)"
        @contextmenu.prevent="openMenu(tag, $event)">
        <svg-icon v-if="tagsIcon && tag.meta && tag.meta.icon && tag.meta.icon !== '#'" :icon-class="tag.meta.icon" />
        {{ tag.title }}
        <span v-if="!isAffix(tag)" @click.prevent.stop="closeSelectedTag(tag)">
          <close class="el-icon-close" style="width: 1em; height: 1em;vertical-align: middle;" />
        </span>
      </router-link>
    </scroll-pane>
    <ul v-show="visible" :style="{ left: left + 'px', top: top + 'px' }" class="contextmenu">
      <li @click="refreshSelectedTag(selectedTag)">
        <refresh-right style="width: 1em; height: 1em;" /> 刷新页面
      </li>
      <li v-if="!isAffix(selectedTag)" @click="closeSelectedTag(selectedTag)">
        <close style="width: 1em; height: 1em;" /> 关闭当前
      </li>
      <li @click="closeOthersTags">
        <circle-close style="width: 1em; height: 1em;" /> 关闭其他
      </li>
      <li v-if="!isFirstView()" @click="closeLeftTags">
        <back style="width: 1em; height: 1em;" /> 关闭左侧
      </li>
      <li v-if="!isLastView()" @click="closeRightTags">
        <right style="width: 1em; height: 1em;" /> 关闭右侧
      </li>
      <li @click="closeAllTags(selectedTag)">
        <circle-close style="width: 1em; height: 1em;" /> 全部关闭
      </li>
    </ul>
  </div>
</template>

<script setup>
import ScrollPane from './ScrollPane'
import { getNormalPath } from '@/utils/huidiandian'
import { isExternal } from '@/utils/validate'
import useTagsViewStore from '@/store/modules/tagsView'
import useSettingsStore from '@/store/modules/settings'
import usePermissionStore from '@/store/modules/permission'
import useAppStore from '@/store/modules/app'

const visible = ref(false)
const top = ref(0)
const left = ref(0)
const selectedTag = ref({})
const affixTags = ref([])
const scrollPaneRef = ref(null)

const { proxy } = getCurrentInstance()
const route = useRoute()
const router = useRouter()

const visitedViews = computed(() => useTagsViewStore().visitedViews)
const routes = computed(() => usePermissionStore().routes)
const theme = computed(() => useSettingsStore().theme)
const tagsIcon = computed(() => useSettingsStore().tagsIcon)

watch(route, () => {
  addTags()
  moveToCurrentTag()
})

watch(() => routes.value, () => {
  // terminal 切换导致 routes 重新生成时，重新初始化 affixTags
  const res = filterAffixTags(routes.value)
  affixTags.value = res
  // 将不属于当前终端的 affix tags 从 visitedViews 中剔除
  const tagsViewStore = useTagsViewStore()
  tagsViewStore.visitedViews = tagsViewStore.visitedViews.filter(v => {
    return !v.meta.affix || res.some(t => t.path === v.path)
  })
  initTags()
})

watch(visible, (value) => {
  if (value) {
    document.body.addEventListener('click', closeMenu)
  } else {
    document.body.removeEventListener('click', closeMenu)
  }
})

onMounted(() => {
  initTags()
  addTags()
})

function isActive(r) {
  return r.path === route.path
}

function activeStyle(tag) {
  if (!isActive(tag)) return {}
  return {
    "background-color": theme.value,
    "border-color": theme.value
  }
}

function isAffix(tag) {
  return tag.meta && tag.meta.affix
}

function isFirstView() {
  try {
    const firstTag = visitedViews.value[0]
    return selectedTag.value.fullPath === firstTag.fullPath
  } catch (err) {
    return false
  }
}

function isLastView() {
  try {
    return selectedTag.value.fullPath === visitedViews.value[visitedViews.value.length - 1].fullPath
  } catch (err) {
    return false
  }
}

function filterAffixTags(routes, basePath = '') {
  let tags = []
  // 识别当前是否处于子应用模式
  const storageAppId = sessionStorage.getItem('App-Id')
  const appStore = useAppStore()

  routes.forEach(route => {
    if (route.meta && route.meta.affix) {
      // 防止不同终端的首页在 TagsView 中相互串门
      if ((route.name === 'Index' || route.path === '/index') && appStore.terminal !== 'admin') {
        return
      }
      if ((route.name === 'StaticDevIndex' || route.name === 'DynDevIndex') && appStore.terminal !== 'dev') {
        return
      }

      let tagPath = getNormalPath(basePath + '/' + route.path)

      // 如果处于子应用模式，且该路径属于需要同步前缀的范围（非首页或已含前缀的不处理）
      // 实际上这里最关键的是把 /index 纠偏为 /app/xxx/index
      if (storageAppId && !tagPath.startsWith('/app/')) {
        tagPath = getNormalPath(`/app/${storageAppId}/${tagPath}`)
      }

      tags.push({
        fullPath: tagPath,
        path: tagPath,
        name: route.name,
        meta: { ...route.meta }
      })
    }
    if (route.children) {
      const tempTags = filterAffixTags(route.children, route.path)
      if (tempTags.length >= 1) {
        tags = [...tags, ...tempTags]
      }
    }
  })
  return tags
}

function getHomeTab() {
  const appId = sessionStorage.getItem('App-Id')
  return sessionStorage.getItem(`sys_home_tab_${appId || '_MAIN_'}`)
}

function initTags() {
  const res = filterAffixTags(routes.value)
  affixTags.value = res
  const homeTab = getHomeTab()
  for (const tag of res) {
    // Must have tag name
    if (tag.name) {
      // 如果首页页签配置为"不显示"，跳过首页页签
      if (homeTab === '不显示' && tag.name.endsWith('Index')) {
        continue
      }
      useTagsViewStore().addVisitedView(tag)
    }
  }
}

import { ElMessageBox } from 'element-plus'

function addTags() {
  const { name, path } = route
  if (!name) return

  // 如果首页页签配置为"不显示"，跳过首页页签的添加
  const homeTab = getHomeTab()
  console.log('homeTab', homeTab,name)
  if (homeTab === '不显示' && name.endsWith('Index')) {
    return
  }

  const tagsViewStore = useTagsViewStore()
  const settingsStore = useSettingsStore()

  // 1. 判断是否已经在 visitedViews 中了
  const isExist = tagsViewStore.visitedViews.some(v => v.path === path)
  if (isExist) {
    tagsViewStore.addView(route)
    return
  }

  // 2. 如果不存在，判断加入后会不会超额
  const maxTags = settingsStore.maxTags
  if (maxTags && maxTags > 0 && tagsViewStore.visitedViews.length >= maxTags) {
    ElMessageBox.confirm(
      `最多可以同时打开${maxTags}个页面,是否关闭其他页面保留最新打开的页面？`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    ).then(() => {
      // 确定：关闭其他页签，保留最新打开的这一个和固定页签
      tagsViewStore.delOthersViews(route).then(() => {
        tagsViewStore.addView(route)
      })
    }).catch(() => {
      // 取消：不打开当前页签，回退到上一个页面
      router.go(-1)
    })
  } else {
    tagsViewStore.addView(route)
  }
}

function handleTagClick(tag) {
  if (isActive(tag)) {
    refreshSelectedTag(tag)
  }
}

function moveToCurrentTag() {
  nextTick(() => {
    for (const r of visitedViews.value) {
      if (r.path === route.path) {
        scrollPaneRef.value.moveToTarget(r)
        // when query is different then update
        if (r.fullPath !== route.fullPath) {
          useTagsViewStore().updateVisitedView(route)
        }
      }
    }
  })
}

function refreshSelectedTag(view) {
  proxy.$tab.refreshPage(view)
  if (route.meta.link) {
    useTagsViewStore().delIframeView(route)
  }
}

function closeSelectedTag(view) {
  proxy.$tab.closePage(view).then(({ visitedViews }) => {
    if (isActive(view)) {
      toLastView(visitedViews, view)
    }
  })
}

function closeRightTags() {
  proxy.$tab.closeRightPage(selectedTag.value).then(visitedViews => {
    if (!visitedViews.find(i => i.fullPath === route.fullPath)) {
      toLastView(visitedViews)
    }
  })
}

function closeLeftTags() {
  proxy.$tab.closeLeftPage(selectedTag.value).then(visitedViews => {
    if (!visitedViews.find(i => i.fullPath === route.fullPath)) {
      toLastView(visitedViews)
    }
  })
}

function closeOthersTags() {
  router.push(selectedTag.value).catch(() => { })
  proxy.$tab.closeOtherPage(selectedTag.value).then(() => {
    moveToCurrentTag()
  })
}

function closeAllTags(view) {
  proxy.$tab.closeAllPage().then(({ visitedViews }) => {
    // 如果首页页签配置为"不显示"，全部关闭后跳转到第一个菜单页面
    const homeTab = getHomeTab()
    if (homeTab === '不显示') {
      navigateToFirstMenu()
      return
    }
    if (affixTags.value.some(tag => tag.path === route.path)) {
      return
    }
    toLastView(visitedViews, view)
  })
}

function toLastView(visitedViews, view) {
  const latestView = visitedViews.slice(-1)[0]
  if (latestView) {
    router.push(latestView.fullPath)
  } else if (view && view.name === 'Dashboard') {
    router.replace({ path: '/redirect' + view.fullPath })
  } else {
    navigateToFirstMenu()
  }
}

/** 跳转到第一个菜单并添加页签 */
function navigateToFirstMenu() {
  const permissionStore = usePermissionStore()
  let firstPath = getFirstMenuPath(permissionStore.sidebarRouters)
  if (!firstPath) {
    firstPath = getFirstMenuPath(permissionStore.routes)
  }
  if (!firstPath) {
    return
  }
  // 子应用模式下补充前缀
  const storageAppId = sessionStorage.getItem('App-Id')
  if (storageAppId && !firstPath.startsWith('/app/')) {
    firstPath = '/app/' + storageAppId + firstPath
  }
  const tagsViewStore = useTagsViewStore()
  const resolved = router.resolve(firstPath)
  if (resolved.path === route.path) {
    tagsViewStore.addView(resolved)
  } else {
    router.push(firstPath)
  }
}

function getFirstMenuPath(routes, basePath = '') {
  for (const r of routes) {
    if (r.hidden) continue
    if (r.path === 'index' || r.path === '/index' || r.path === 'dev' || r.path === '/dev' || r.path.endsWith('/index')) continue
    if (isExternal(r.path)) continue

    if (r.children && r.children.length > 0) {
      const nextBasePath = (basePath + '/' + r.path).replace(/\/+/g, '/')
      const subPath = getFirstMenuPath(r.children, nextBasePath)
      if (subPath) return subPath
    } else {
      let targetPath = r.path
      if (targetPath.startsWith('/')) {
        return targetPath
      }
      return (basePath + '/' + targetPath).replace(/\/+/g, '/')
    }
  }
  return null
}

function openMenu(tag, e) {
  const menuMinWidth = 105
  const offsetLeft = proxy.$el.getBoundingClientRect().left // container margin left
  const offsetWidth = proxy.$el.offsetWidth // container width
  const maxLeft = offsetWidth - menuMinWidth // left boundary
  const l = e.clientX - offsetLeft + 15 // 15: margin right

  if (l > maxLeft) {
    left.value = maxLeft
  } else {
    left.value = l
  }

  top.value = e.clientY
  visible.value = true
  selectedTag.value = tag
}

function closeMenu() {
  visible.value = false
}

function handleScroll() {
  closeMenu()
}
</script>

<style lang="scss" scoped>
.tags-view-container {
  height: 34px;
  width: 100%;
  background: var(--tags-bg, #fff);
  border-bottom: 1px solid var(--tags-item-border, #d8dce5);
  box-shadow: 0 1px 3px 0 rgba(0, 0, 0, .12), 0 0 3px 0 rgba(0, 0, 0, .04);

  .tags-view-wrapper {
    .tags-view-item {
      display: inline-block;
      position: relative;
      cursor: pointer;
      height: 26px;
      line-height: 26px;
      border: 1px solid var(--tags-item-border, #d8dce5);
      color: var(--tags-item-text, #495060);
      background: var(--tags-item-bg, #fff);
      padding: 0 8px;
      font-size: 12px;
      margin-left: 5px;
      margin-top: 4px;

      &:first-of-type {
        margin-left: 15px;
      }

      &:last-of-type {
        margin-right: 15px;
      }

      &.active {
        background-color: #42b983;
        color: #fff;
        border-color: #42b983;

        &::before {
          content: '';
          background: #fff;
          display: inline-block;
          width: 8px;
          height: 8px;
          border-radius: 50%;
          position: relative;
          margin-right: 5px;
        }
      }
    }
  }

  .tags-view-item.active.has-icon::before {
    content: none !important;
  }

  .contextmenu {
    margin: 0;
    background: var(--el-bg-color-overlay, #fff);
    z-index: 3000;
    position: absolute;
    list-style-type: none;
    padding: 5px 0;
    border-radius: 4px;
    font-size: 12px;
    font-weight: 400;
    color: var(--tags-item-text, #333);
    box-shadow: 2px 2px 3px 0 rgba(0, 0, 0, .3);
    border: 1px solid var(--el-border-color-light, #e4e7ed);

    li {
      margin: 0;
      padding: 7px 16px;
      cursor: pointer;

      &:hover {
        background: var(--tags-item-hover, #eee);
      }
    }
  }
}
</style>

<style lang="scss">
//reset element css of el-icon-close
.tags-view-wrapper {
  .tags-view-item {
    .el-icon-close {
      width: 16px;
      height: 16px;
      vertical-align: 2px;
      border-radius: 50%;
      text-align: center;
      transition: all .3s cubic-bezier(.645, .045, .355, 1);
      transform-origin: 100% 50%;

      &:before {
        transform: scale(.6);
        display: inline-block;
        vertical-align: -3px;
      }

      &:hover {
        background-color: var(--tags-close-hover, #b4bccc);
        color: #fff;
        width: 12px !important;
        height: 12px !important;
      }
    }
  }
}
</style>
