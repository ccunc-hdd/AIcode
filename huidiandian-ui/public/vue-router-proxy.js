// vue-router-proxy.js
// This file acts as a shim for 'vue-router' in dynamic low-code pages.
// It proxies vue-router exports to the host application's Vue Router instance.
// 正式构建产物通常由 build.js 后置处理器改写为 window.__HC_VUE_ROUTER__ 解构；
// 本文件仅作未改写/开发兜底。宿主须在求值前同步挂好该全局（见 main.js）。

const _vueRouter = window.__HC_VUE_ROUTER__;

if (!_vueRouter) {
    console.error('[HC-VUE-ROUTER-PROXY] window.__HC_VUE_ROUTER__ is not defined. Please ensure the host app sets it.');
}

// Named exports for Vue Router 4
export const {
    useRouter, useRoute, createRouter, createWebHistory, createWebHashHistory,
    RouterLink, RouterView, onBeforeRouteLeave, onBeforeRouteUpdate,
    RouterLinkProps, START_LOCATION, NavigationFailureType
} = _vueRouter || {};

// Default export
export default _vueRouter;
