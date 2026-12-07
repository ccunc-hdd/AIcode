// element-plus-proxy.js
const _ep = window.ElementPlus;

if (!_ep) {
    console.error('[HC-EP-PROXY] window.ElementPlus is not defined.');
}

// Export all named exports from the global object
export const {
    ElMessage, ElMessageBox, ElNotification, ElLoading,
    // Add other commonly used components or services if needed
} = _ep || {};

// In Element Plus, many things are naming exports. 
// We can also proxy everything if we want to be dynamic, 
// but ESM doesn't support dynamic named exports easily.
// However, most components are registered globally anyway.

export default _ep;
