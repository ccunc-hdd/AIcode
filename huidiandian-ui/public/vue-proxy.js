// vue-proxy.js
// This file acts as a shim for the 'vue' module in dynamic low-code pages.
// It proxies all core Vue exports to the host application's Vue instance.

const _vue = window.__HC_VUE__;

if (!_vue) {
    console.error('[HC-VUE-PROXY] window.__HC_VUE__ is not defined. Please ensure the host app sets it before loading dynamic modules.');
}

// Named exports for all Vue 3 core APIs
export const {
    ref, reactive, computed, watch, watchEffect,
    onMounted, onUnmounted, onBeforeMount, onBeforeUnmount, onUpdated, onBeforeUpdate,
    onActivated, onDeactivated, onErrorCaptured, onRenderTracked, onRenderTriggered,
    nextTick, defineComponent, defineProps, defineEmits,
    inject, provide, h, shallowRef, toRef, toRefs, isRef, unref,
    markRaw, readonly, resolveComponent,
    openBlock, createBlock, createElementBlock, createElementVNode,
    createVNode, createTextVNode, createCommentVNode,
    withCtx, withDirectives, renderList, renderSlot, toDisplayString,
    Fragment, Transition, TransitionGroup, Teleport, Suspense, KeepAlive, Text, Comment, Static,
    mergeProps, normalizeClass, normalizeStyle, normalizeProps, guardReactiveProps,
    createApp, getCurrentInstance, useAttrs, useSlots,
    effectScope, getCurrentScope, onScopeDispose,
    watchPostEffect, watchSyncEffect,
    isVNode, toRaw, resolveDynamicComponent, resolveDirective,
    warn, defineAsyncComponent,
    vShow, vModelText, vModelCheckbox, vModelRadio, vModelSelect, vModelDynamic,
    withMemo, withModifiers, withKeys,
    shallowReactive, shallowReadonly, triggerRef, toValue, customRef, proxyRefs,
    render, cloneVNode, createStaticVNode, createSlots
} = _vue || {};

// Default export
export default _vue;
