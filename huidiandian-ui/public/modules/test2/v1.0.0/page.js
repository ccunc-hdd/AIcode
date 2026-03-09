/**
* @vue/shared v3.5.26
* (c) 2018-present Yuxi (Evan) You and Vue contributors
* @license MIT
**/
const V = [], j = (t) => t.charCodeAt(0) === 111 && t.charCodeAt(1) === 110 && // uppercase letter
(t.charCodeAt(2) > 122 || t.charCodeAt(2) < 97), k = Object.assign, _ = Array.isArray, b = (t) => typeof t == "function", f = (t) => typeof t == "string", z = (t) => typeof t == "symbol", p = (t) => t !== null && typeof t == "object";
let N;
const h = () => N || (N = typeof globalThis < "u" ? globalThis : typeof self < "u" ? self : typeof window < "u" ? window : typeof global < "u" ? global : {});
function F(t) {
  if (_(t)) {
    const e = {};
    for (let n = 0; n < t.length; n++) {
      const l = t[n], s = f(l) ? D(l) : F(l);
      if (s)
        for (const c in s)
          e[c] = s[c];
    }
    return e;
  } else if (f(t) || p(t))
    return t;
}
const P = /;(?![^(]*\))/g, B = /:([^]+)/, M = /\/\*[^]*?\*\//g;
function D(t) {
  const e = {};
  return t.replace(M, "").split(P).forEach((n) => {
    if (n) {
      const l = n.split(B);
      l.length > 1 && (e[l[0].trim()] = l[1].trim());
    }
  }), e;
}
function T(t) {
  let e = "";
  if (f(t))
    e = t;
  else if (_(t))
    for (let n = 0; n < t.length; n++) {
      const l = T(t[n]);
      l && (e += l + " ");
    }
  else if (p(t))
    for (const n in t)
      t[n] && (e += n + " ");
  return e.trim();
}
/**
* @vue/reactivity v3.5.26
* (c) 2018-present Yuxi (Evan) You and Vue contributors
* @license MIT
**/
new Set(
  /* @__PURE__ */ Object.getOwnPropertyNames(Symbol).filter((t) => t !== "arguments" && t !== "caller").map((t) => Symbol[t]).filter(z)
);
function A(t) {
  return t ? !!t.__v_raw : !1;
}
function H(t) {
  return t ? t.__v_isRef === !0 : !1;
}
/**
* @vue/runtime-core v3.5.26
* (c) 2018-present Yuxi (Evan) You and Vue contributors
* @license MIT
**/
let u = null, L = null;
const U = (t) => t.__isTeleport;
function I(t, e) {
  t.shapeFlag & 6 && t.component ? (t.transition = e, I(t.component.subTree, e)) : t.shapeFlag & 128 ? (t.ssContent.transition = e.clone(t.ssContent), t.ssFallback.transition = e.clone(t.ssFallback)) : t.transition = e;
}
h().requestIdleCallback;
h().cancelIdleCallback;
const G = /* @__PURE__ */ Symbol.for("v-ndc"), Y = {}, R = (t) => Object.getPrototypeOf(t) === Y, q = (t) => t.__isSuspense, w = /* @__PURE__ */ Symbol.for("v-fgt"), K = /* @__PURE__ */ Symbol.for("v-txt"), W = /* @__PURE__ */ Symbol.for("v-cmt"), g = [];
let a = null;
function J(t = !1) {
  g.push(a = t ? null : []);
}
function Q() {
  g.pop(), a = g[g.length - 1] || null;
}
function X(t) {
  return t.dynamicChildren = a || V, Q(), a && a.push(t), t;
}
function Z(t, e, n, l, s, c) {
  return X(
    d(
      t,
      e,
      n,
      l,
      s,
      c,
      !0
    )
  );
}
function $(t) {
  return t ? t.__v_isVNode === !0 : !1;
}
const x = ({ key: t }) => t ?? null, m = ({
  ref: t,
  ref_key: e,
  ref_for: n
}) => (typeof t == "number" && (t = "" + t), t != null ? f(t) || H(t) || b(t) ? { i: u, r: t, k: e, f: !!n } : t : null);
function d(t, e = null, n = null, l = 0, s = null, c = t === w ? 0 : 1, i = !1, r = !1) {
  const o = {
    __v_isVNode: !0,
    __v_skip: !0,
    type: t,
    props: e,
    key: e && x(e),
    ref: e && m(e),
    scopeId: L,
    slotScopeIds: null,
    children: n,
    component: null,
    suspense: null,
    ssContent: null,
    ssFallback: null,
    dirs: null,
    transition: null,
    el: null,
    anchor: null,
    target: null,
    targetStart: null,
    targetAnchor: null,
    staticCount: 0,
    shapeFlag: c,
    patchFlag: l,
    dynamicProps: s,
    dynamicChildren: null,
    appContext: null,
    ctx: u
  };
  return r ? (E(o, n), c & 128 && t.normalize(o)) : n && (o.shapeFlag |= f(n) ? 8 : 16), // avoid a block node from tracking itself
  !i && // has current parent block
  a && // presence of a patch flag indicates this node needs patching on updates.
  // component nodes also should always be patched, because even if the
  // component doesn't need to update, it needs to persist the instance on to
  // the next vnode so that it can be properly unmounted later.
  (o.patchFlag > 0 || c & 6) && // the EVENTS flag is only for hydration and if it is the only flag, the
  // vnode should not be considered dynamic due to handler caching.
  o.patchFlag !== 32 && a.push(o), o;
}
const v = tt;
function tt(t, e = null, n = null, l = 0, s = null, c = !1) {
  if ((!t || t === G) && (t = W), $(t)) {
    const r = S(
      t,
      e,
      !0
      /* mergeRef: true */
    );
    return n && E(r, n), !c && a && (r.shapeFlag & 6 ? a[a.indexOf(t)] = r : a.push(r)), r.patchFlag = -2, r;
  }
  if (lt(t) && (t = t.__vccOpts), e) {
    e = et(e);
    let { class: r, style: o } = e;
    r && !f(r) && (e.class = T(r)), p(o) && (A(o) && !_(o) && (o = k({}, o)), e.style = F(o));
  }
  const i = f(t) ? 1 : q(t) ? 128 : U(t) ? 64 : p(t) ? 4 : b(t) ? 2 : 0;
  return d(
    t,
    e,
    n,
    l,
    s,
    i,
    c,
    !0
  );
}
function et(t) {
  return t ? A(t) || R(t) ? k({}, t) : t : null;
}
function S(t, e, n = !1, l = !1) {
  const { props: s, ref: c, patchFlag: i, children: r, transition: o } = t, y = e ? st(s || {}, e) : s, C = {
    __v_isVNode: !0,
    __v_skip: !0,
    type: t.type,
    props: y,
    key: y && x(y),
    ref: e && e.ref ? (
      // #2078 in the case of <component :is="vnode" ref="extra"/>
      // if the vnode itself already has a ref, cloneVNode will need to merge
      // the refs so the single vnode can be set on multiple refs
      n && c ? _(c) ? c.concat(m(e)) : [c, m(e)] : m(e)
    ) : c,
    scopeId: t.scopeId,
    slotScopeIds: t.slotScopeIds,
    children: r,
    target: t.target,
    targetStart: t.targetStart,
    targetAnchor: t.targetAnchor,
    staticCount: t.staticCount,
    shapeFlag: t.shapeFlag,
    // if the vnode is cloned with extra props, we can no longer assume its
    // existing patch flag to be reliable and need to add the FULL_PROPS flag.
    // note: preserve flag for fragments since they use the flag for children
    // fast paths only.
    patchFlag: e && t.type !== w ? i === -1 ? 16 : i | 16 : i,
    dynamicProps: t.dynamicProps,
    dynamicChildren: t.dynamicChildren,
    appContext: t.appContext,
    dirs: t.dirs,
    transition: o,
    // These should technically only be non-null on mounted VNodes. However,
    // they *should* be copied for kept-alive vnodes. So we just always copy
    // them since them being non-null during a mount doesn't affect the logic as
    // they will simply be overwritten.
    component: t.component,
    suspense: t.suspense,
    ssContent: t.ssContent && S(t.ssContent),
    ssFallback: t.ssFallback && S(t.ssFallback),
    placeholder: t.placeholder,
    el: t.el,
    anchor: t.anchor,
    ctx: t.ctx,
    ce: t.ce
  };
  return o && l && I(
    C,
    o.clone(C)
  ), C;
}
function nt(t = " ", e = 0) {
  return v(K, null, t, e);
}
function E(t, e) {
  let n = 0;
  const { shapeFlag: l } = t;
  if (e == null)
    e = null;
  else if (_(e))
    n = 16;
  else if (typeof e == "object")
    if (l & 65) {
      const s = e.default;
      s && (s._c && (s._d = !1), E(t, s()), s._c && (s._d = !0));
      return;
    } else {
      n = 32;
      const s = e._;
      !s && !R(e) ? e._ctx = u : s === 3 && u && (u.slots._ === 1 ? e._ = 1 : (e._ = 2, t.patchFlag |= 1024));
    }
  else
    b(e) ? (e = { default: e, _ctx: u }, n = 32) : (e = String(e), l & 64 ? (n = 16, e = [nt(e)]) : n = 8);
  t.children = e, t.shapeFlag |= n;
}
function st(...t) {
  const e = {};
  for (let n = 0; n < t.length; n++) {
    const l = t[n];
    for (const s in l)
      if (s === "class")
        e.class !== l.class && (e.class = T([e.class, l.class]));
      else if (s === "style")
        e.style = F([e.style, l.style]);
      else if (j(s)) {
        const c = e[s], i = l[s];
        i && c !== i && !(_(c) && c.includes(i)) && (e[s] = c ? [].concat(c, i) : i);
      } else
        s !== "" && (e[s] = l[s]);
  }
  return e;
}
{
  const t = h(), e = (n, l) => {
    let s;
    return (s = t[n]) || (s = t[n] = []), s.push(l), (c) => {
      s.length > 1 ? s.forEach((i) => i(c)) : s[0](c);
    };
  };
  e(
    "__VUE_INSTANCE_SETTERS__",
    (n) => n
  ), e(
    "__VUE_SSR_SETTERS__",
    (n) => n
  );
}
function lt(t) {
  return b(t) && "__vccOpts" in t;
}
/**
* @vue/runtime-dom v3.5.26
* (c) 2018-present Yuxi (Evan) You and Vue contributors
* @license MIT
**/
let ct;
const O = typeof window < "u" && window.trustedTypes;
if (O)
  try {
    ct = /* @__PURE__ */ O.createPolicy("vue", {
      createHTML: (t) => t
    });
  } catch {
  }
const ot = (t, e) => {
  const n = t.__vccOpts || t;
  for (const [l, s] of e)
    n[l] = s;
  return n;
}, it = {};
function rt(t, e) {
  return J(), Z("div", null, [...e[0] || (e[0] = [
    d(
      "h1",
      null,
      "Hello World",
      -1
      /* CACHED */
    )
  ])]);
}
const at = /* @__PURE__ */ ot(it, [["render", rt], ["__file", "Page.vue"]]);
export {
  at as Page,
  at as default
};
