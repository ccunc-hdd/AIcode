/**
 * 远程低代码页（page.js）在模块求值时会执行：
 *   const { useRouter } = window.__HC_VUE_ROUTER__ || {}
 * 若宿主尚未挂载该全局，会得到 TypeError: useRouter is not a function。
 *
 * vue-router 已在主应用依赖图中，此处补挂几乎无额外成本，仅消除竞态。
 */
export async function ensureLowcodeRuntimeGlobals() {
  if (typeof window === 'undefined') {
    return
  }
  if (typeof window.__HC_VUE_ROUTER__?.useRouter === 'function') {
    return
  }
  const VueRouter = await import('vue-router')
  window.__HC_VUE_ROUTER__ = VueRouter
}
