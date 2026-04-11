import { openBlock, createElementBlock, createElementVNode } from '/vue-proxy.js';

const _export_sfc = (sfc, props) => {
  const target = sfc.__vccOpts || sfc;
  for (const [key, val] of props) {
    target[key] = val;
  }
  return target;
};

const _sfc_main = {  };

function _sfc_render(_ctx, _cache) {
  return (openBlock(), createElementBlock("div", null, [...(_cache[0] || (_cache[0] = [
    createElementVNode("h1", null, "Hello World", -1 /* CACHED */)
  ]))]))
}
const Page = /*#__PURE__*/_export_sfc(_sfc_main, [['render',_sfc_render]]);

export { Page, Page as default };
