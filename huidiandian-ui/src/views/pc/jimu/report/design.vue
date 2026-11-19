<template>
  <div class="app-container">
    <iframe
      ref="frameRef"
      :src="src"
      frameborder="no"
      scrolling="auto"
      class="jimu-frame"
      @load="onFrameLoad"
    />
  </div>
</template>

<script setup>
import { getToken } from "@/utils/auth"

const route = useRoute()

function resolveAppId() {
  return route.params.appKey || sessionStorage.getItem('App-Id') || '_MAIN_'
}

const HIDE_STYLE_ID = 'hdd-jimu-hide-brand'
const HIDE_CSS = `
  .aui-logo,
  .jimu-header,
  .ivu-layout-header,
  .header-bg-color,
  [style*="background-color: rgb(24, 144, 255)"],
  [style*="background-color:rgb(24, 144, 255)"],
  [style*="background-color: rgb(24,144,255)"],
  [style*="background-color:#1890ff"],
  [style*="background-color: #1890ff"] {
    display: none !important;
  }
  .ivu-layout-footer,
  .jimu-footer,
  .page-footer {
    display: none !important;
  }
`

const frameRef = ref(null)
const src = ref(import.meta.env.VITE_APP_BASE_API + '/jmreport/list?token=' + getToken() + '&appId=' + encodeURIComponent(resolveAppId()))

/** 同域 iframe 内注入样式；父页 ::v-deep 无法穿透 iframe */
function onFrameLoad() {
  const doc = frameRef.value?.contentDocument
  if (!doc?.head) {
    return
  }
  let style = doc.getElementById(HIDE_STYLE_ID)
  if (!style) {
    style = doc.createElement('style')
    style.id = HIDE_STYLE_ID
    doc.head.appendChild(style)
  }
  style.textContent = HIDE_CSS
  applyHide(doc)
  // 积木列表为内部 Vue 渲染，顶栏/页脚可能晚于 iframe load
  setTimeout(() => applyHide(doc), 800)
  setTimeout(() => applyHide(doc), 2000)
}

function applyHide(doc) {
  hideBlueHeader(doc)
  hideFooterByText(doc)
}

/** 顶栏多为行内 style，class 选择器不够时按特征强制隐藏 */
function hideBlueHeader(doc) {
  for (const el of doc.querySelectorAll('[style]')) {
    const s = (el.getAttribute('style') || '').replace(/\s+/g, '')
    const isBlue = s.includes('background-color:rgb(24,144,255)') || s.includes('background-color:#1890ff')
    const isBar = s.includes('height:47px') && s.includes('display:flex')
    if (isBlue && isBar) {
      el.style.setProperty('display', 'none', 'important')
    }
  }
}

function hideFooterByText(doc) {
  const markers = ['积木官网', '出品']
  const candidates = doc.querySelectorAll('div, p, span, footer, section')
  for (const el of candidates) {
    const text = (el.textContent || '').replace(/\s+/g, '')
    if (!markers.some((m) => text.includes(m))) {
      continue
    }
    // 只藏较小的底部版权块，避免误伤整页
    if (text.length > 120) {
      continue
    }
    el.style.setProperty('display', 'none', 'important')
  }
}
</script>

<style scoped>
.jimu-frame {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  border: 0;
}
</style>
