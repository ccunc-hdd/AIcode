// vant-proxy.js
const _vant = window.vant;

if (!_vant) {
    console.error('[HC-VANT-PROXY] window.vant is not defined.');
}

// Export common Vant functions
export const {
    showConfirmDialog,
    showSuccessToast,
    showToast,
    showLoadingToast,
    showImagePreview,
    showDialog,
    showFailToast,
    allowMultipleToast
} = _vant || {};

export default _vant;
