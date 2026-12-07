// echarts-proxy.js
// Proxies echarts imports to the host app's echarts instance.

const echarts = window.__HC_ECHART__;

if (!echarts) {
    console.error('[HC-ECHART-PROXY] window.__HC_ECHART__ is not defined.');
}

export const {
    init,
    use,
    registerMap,
    registerTheme,
    getMap,
    getInstanceByDom,
    connect,
    disconnect,
    dispose,
    version,
    setCanvasCreator,
    graphic,
    color,
    model,
    util
} = echarts || {};

export default echarts;
