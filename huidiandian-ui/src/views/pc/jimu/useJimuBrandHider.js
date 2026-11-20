import { ref, onMounted, onBeforeUnmount } from 'vue'

const HIDE_STYLE_ID = 'hdd-jimu-hide-brand'
const HIDE_CSS = `
  .aui-logo,
  .jimu-header,
  .ivu-layout-header,
  .header-bg-color,
  .page-header,
  header,
  [class*="jimu-header"],
  [class*="aui-logo"],
  [class*="header-bg"],
  [style*="#1890ff" i],
  [style*="rgb(24, 144, 255)" i],
  [style*="rgb(24,144,255)" i],
  [style*="height:47px" i],
  [style*="height: 47px" i] {
    display: none !important;
  }
  .ivu-layout-footer,
  .jimu-footer,
  .page-footer,
  footer {
    display: none !important;
  }
`

export function useJimuBrandHider(frameRef) {
  const loading = ref(true)
  let checkTimer = null
  let maxWaitTimer = null

  function getDoc() {
    try {
      return frameRef.value?.contentDocument || null
    } catch {
      return null
    }
  }

  function injectStyle(doc) {
    if (!doc) return false
    try {
      const targetParent = doc.head || doc.documentElement
      if (!targetParent) return false

      let style = doc.getElementById(HIDE_STYLE_ID)
      if (!style) {
        style = doc.createElement('style')
        style.id = HIDE_STYLE_ID
        targetParent.appendChild(style)
      }
      style.textContent = HIDE_CSS
      return true
    } catch {
      return false
    }
  }

  function hideBlueHeader(doc) {
    if (!doc) return
    try {
      const elements = doc.querySelectorAll('[style]')
      for (const el of elements) {
        const s = (el.getAttribute('style') || '').toLowerCase().replace(/\s+/g, '')
        const isBlue = s.includes('rgb(24,144,255)') || s.includes('#1890ff')
        const isBar = s.includes('height:47px') || (s.includes('height:48px') && s.includes('flex')) || s.includes('display:flex')
        if (isBlue && isBar) {
          el.style.setProperty('display', 'none', 'important')
        }
      }
    } catch {
      // ignore
    }
  }

  function hideFooterByText(doc) {
    if (!doc) return
    try {
      const markers = ['积木官网', '出品']
      const candidates = doc.querySelectorAll('footer, p, span, div')
      for (const el of candidates) {
        const text = (el.textContent || '').replace(/\s+/g, '')
        if (markers.some((m) => text.includes(m)) && text.length <= 120) {
          el.style.setProperty('display', 'none', 'important')
        }
      }
    } catch {
      // ignore
    }
  }

  function applyHide(doc) {
    if (!doc) return
    injectStyle(doc)
    hideBlueHeader(doc)
    hideFooterByText(doc)
  }

  function onFrameLoad() {
    const doc = getDoc()
    if (doc) {
      applyHide(doc)
    }
    // 首屏渲染完成后平滑淡入解除遮罩
    setTimeout(() => {
      if (doc) {
        applyHide(doc)
      }
      loading.value = false
    }, 150)
  }

  onMounted(() => {
    // 早期一次性探测注入样式
    checkTimer = setTimeout(() => {
      const doc = getDoc()
      if (doc) {
        injectStyle(doc)
      }
    }, 100)

    // 兜底保护：无论任何原因，最多 2.5 秒后关闭 loading，防止卡住
    maxWaitTimer = setTimeout(() => {
      loading.value = false
      const doc = getDoc()
      if (doc) {
        applyHide(doc)
      }
    }, 2500)
  })

  onBeforeUnmount(() => {
    if (checkTimer) {
      clearTimeout(checkTimer)
      checkTimer = null
    }
    if (maxWaitTimer) {
      clearTimeout(maxWaitTimer)
      maxWaitTimer = null
    }
  })

  return {
    loading,
    onFrameLoad,
    applyHide
  }
}
