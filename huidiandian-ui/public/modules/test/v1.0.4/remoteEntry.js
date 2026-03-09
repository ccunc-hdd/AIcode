// Auto-generated remoteEntry.js for test@v1.0.4
// This implements the Module Federation container API
let initialized = false;
let shareScope = {};

const get = async (module) => {
    if (module === './Page') {
        // Dynamically import the page, providing shared deps via globals set by the host
        const m = await import('./page.js');
        return () => m.default || m;
    }
    throw new Error('Module ' + module + ' not found');
};

const init = (scope) => {
    if (initialized) return;
    shareScope = scope || {};
    initialized = true;
    // Make vue available for the externalized imports in page.js
    if (shareScope.vue && shareScope.vue['3']) {
        const vueModule = shareScope.vue['3'];
        const vueInstance = vueModule.get ? vueModule.get() : (vueModule.loaded ? vueModule.module : null);
        if (vueInstance) {
            window.__federation_shared_vue = vueInstance;
        }
    }
};

export { get, init };