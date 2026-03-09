import { ref as x, reactive as N, resolveComponent as a, openBlock as _, createElementBlock as p, createVNode as s, withCtx as t, createTextVNode as n, toDisplayString as c, Fragment as I, renderList as B, createBlock as f, createElementVNode as v } from "vue";
import C from "@/utils/request";
const V = (d, l) => {
  const e = d.__vccOpts || d;
  for (const [u, o] of l)
    e[u] = o;
  return e;
}, w = { class: "user-info-page" }, E = { class: "card-header" }, P = {
  key: 0,
  class: "info-content"
}, q = {
  __name: "Page",
  setup(d) {
    const l = x(!1), e = N({
      user: null,
      roles: [],
      permissions: []
    }), u = () => {
      l.value = !0, C({
        url: "/getInfo",
        method: "get"
      }).then((o) => {
        e.user = o.user, e.roles = o.roles, e.permissions = o.permissions, e.version = o.version, l.value = !1, console.log("用户信息获取成功:", o);
      }).catch((o) => {
        l.value = !1, console.error("加载失败:", o);
      });
    };
    return (o, i) => {
      const g = a("el-button"), r = a("el-descriptions-item"), b = a("el-tag"), h = a("el-descriptions"), k = a("el-empty"), y = a("el-card");
      return _(), p("div", w, [
        s(y, {
          class: "box-card",
          shadow: "hover"
        }, {
          header: t(() => [
            v("div", E, [
              i[1] || (i[1] = v(
                "span",
                null,
                "当前用户信息",
                -1
                /* CACHED */
              )),
              s(g, {
                type: "primary",
                loading: l.value,
                onClick: u
              }, {
                default: t(() => [...i[0] || (i[0] = [
                  n(
                    "点击获取信息",
                    -1
                    /* CACHED */
                  )
                ])]),
                _: 1
                /* STABLE */
              }, 8, ["loading"])
            ])
          ]),
          default: t(() => [
            e.user ? (_(), p("div", P, [
              s(h, {
                column: 2,
                border: ""
              }, {
                default: t(() => [
                  s(r, { label: "用户账号" }, {
                    default: t(() => [
                      n(
                        c(e.user.userName),
                        1
                        /* TEXT */
                      )
                    ]),
                    _: 1
                    /* STABLE */
                  }),
                  s(r, { label: "用户昵称" }, {
                    default: t(() => [
                      n(
                        c(e.user.nickName),
                        1
                        /* TEXT */
                      )
                    ]),
                    _: 1
                    /* STABLE */
                  }),
                  s(r, { label: "所属部门" }, {
                    default: t(() => [
                      n(
                        c(e.user.dept?.deptName),
                        1
                        /* TEXT */
                      )
                    ]),
                    _: 1
                    /* STABLE */
                  }),
                  s(r, { label: "手机号码" }, {
                    default: t(() => [
                      n(
                        c(e.user.phonenumber || "未绑定"),
                        1
                        /* TEXT */
                      )
                    ]),
                    _: 1
                    /* STABLE */
                  }),
                  s(r, { label: "权限角色" }, {
                    default: t(() => [
                      (_(!0), p(
                        I,
                        null,
                        B(e.roles, (m) => (_(), f(
                          b,
                          {
                            key: m,
                            size: "small",
                            class: "mr-1"
                          },
                          {
                            default: t(() => [
                              n(
                                c(m),
                                1
                                /* TEXT */
                              )
                            ]),
                            _: 2
                            /* DYNAMIC */
                          },
                          1024
                          /* DYNAMIC_SLOTS */
                        ))),
                        128
                        /* KEYED_FRAGMENT */
                      ))
                    ]),
                    _: 1
                    /* STABLE */
                  }),
                  s(r, { label: "系统版本" }, {
                    default: t(() => [
                      n(
                        c(e.version || "v1.0.0"),
                        1
                        /* TEXT */
                      )
                    ]),
                    _: 1
                    /* STABLE */
                  })
                ]),
                _: 1
                /* STABLE */
              })
            ])) : (_(), f(k, {
              key: 1,
              description: "暂无数据，请点击按钮获取"
            }))
          ]),
          _: 1
          /* STABLE */
        })
      ]);
    };
  }
}, F = /* @__PURE__ */ V(q, [["__scopeId", "data-v-0ab7312c"]]);
export {
  F as Page,
  F as default
};
