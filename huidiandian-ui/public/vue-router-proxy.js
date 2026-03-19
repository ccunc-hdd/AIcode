// vue-router-proxy.js
// This file acts as a shim for 'vue-router' in dynamic low-code pages.
// It proxies vue-router exports to the host application's Vue Router instance.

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
