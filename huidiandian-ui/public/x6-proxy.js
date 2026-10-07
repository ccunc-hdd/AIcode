// x6-proxy.js
// 将动态页面产物中的 `import ... from '@antv/x6'` 代理到宿主应用已挂载的 X6 实例，
// 使低代码页面无需重复打包 X6（与 echarts-proxy.js 同款机制）。
// 宿主侧挂载点见 huidiandian-ui/src/main.js 的 loadDeferredGlobals：window.X6 / window.__HC_X6__
//
// 注意：X6 3.x 已把插件统一进主包（不再有 @antv/x6-plugin-*），
// 下列具名导出按 @antv/x6@3.1.8 的实际导出核对过。

const X6 = window.__HC_X6__ || window.X6;

if (!X6) {
    console.error('[HC-X6-PROXY] window.X6 is not defined. 请确认宿主应用已加载 @antv/x6。');
}

// 核心
export const {
    Graph,
    Shape,
    Cell,
    Node,
    Edge,
    Model,
    View,
    Registry,
    Util,
    Dom,
    Vector,
    Markup,
    // 几何
    Point,
    Rectangle,
    Ellipse,
    Line,
    Polyline,
    Path,
    Curve,
    Grid,
    // 3.x 内置插件（统一从主包导出）
    Clipboard,
    Dnd,
    Export,
    History,
    Keyboard,
    Selection,
    MiniMap,
    Scroller,
    Stencil,
    Snapline,
    Transform
} = X6 || {};

export default X6;
