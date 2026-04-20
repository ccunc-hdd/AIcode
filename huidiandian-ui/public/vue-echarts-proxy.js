// Proxy for vue-echarts: resolve to the global variables exported by the host app
const VueECharts = window.__HC_VUE_ECHARTS__ || window.VueECharts;
export default VueECharts;
export { VueECharts };
