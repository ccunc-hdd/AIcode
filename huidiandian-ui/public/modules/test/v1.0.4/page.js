import { ref, reactive, resolveComponent, openBlock, createElementBlock, createVNode, withCtx, createTextVNode, toDisplayString, Fragment, renderList, createBlock, createElementVNode } from '/__federation_shared_vue';

const _export_sfc = (sfc, props) => {
  const target = sfc.__vccOpts || sfc;
  for (const [key, val] of props) {
    target[key] = val;
  }
  return target;
};

const _hoisted_1 = { class: "user-info-page" };
const _hoisted_2 = { class: "card-header" };
const _hoisted_3 = {
  key: 0,
  class: "info-content"
};


const _sfc_main = {
  __name: 'Page',
  setup(__props) {

/**
 * 核心：直接从 @/utils/request 导入主应用的请求工具
 * 这将共享主应用的 Token 和拦截器逻辑
 */
const request = (window.__HC_REQUEST__ || function(){ return Promise.reject(new Error("request not injected")); });
const loading = ref(false);
const userInfo = reactive({
  user: null,
  roles: [],
  permissions: []
});

/** 获取用户信息的方法 */
const fetchUserInfo = () => {
  loading.value = true;
  // 调用若依/惠点点系统的基础接口 /getInfo
  request({
    url: '/getInfo',
    method: 'get'
  }).then(res => {
    userInfo.user = res.user;
    userInfo.roles = res.roles;
    userInfo.permissions = res.permissions;
    userInfo.version = res.version;
    loading.value = false;
    console.log("用户信息获取成功:", res);
  }).catch(err => {
    loading.value = false;
    console.error("加载失败:", err);
  });
};

return (_ctx, _cache) => {
  const _component_el_button = resolveComponent("el-button");
  const _component_el_descriptions_item = resolveComponent("el-descriptions-item");
  const _component_el_tag = resolveComponent("el-tag");
  const _component_el_descriptions = resolveComponent("el-descriptions");
  const _component_el_empty = resolveComponent("el-empty");
  const _component_el_card = resolveComponent("el-card");

  return (openBlock(), createElementBlock("div", _hoisted_1, [
    createVNode(_component_el_card, {
      class: "box-card",
      shadow: "hover"
    }, {
      header: withCtx(() => [
        createElementVNode("div", _hoisted_2, [
          _cache[1] || (_cache[1] = createElementVNode("span", null, "当前用户信息", -1 /* CACHED */)),
          createVNode(_component_el_button, {
            type: "primary",
            loading: loading.value,
            onClick: fetchUserInfo
          }, {
            default: withCtx(() => [...(_cache[0] || (_cache[0] = [
              createTextVNode("点击获取信息", -1 /* CACHED */)
            ]))]),
            _: 1 /* STABLE */
          }, 8 /* PROPS */, ["loading"])
        ])
      ]),
      default: withCtx(() => [
        (userInfo.user)
          ? (openBlock(), createElementBlock("div", _hoisted_3, [
              createVNode(_component_el_descriptions, {
                column: 2,
                border: ""
              }, {
                default: withCtx(() => [
                  createVNode(_component_el_descriptions_item, { label: "用户账号" }, {
                    default: withCtx(() => [
                      createTextVNode(toDisplayString(userInfo.user.userName), 1 /* TEXT */)
                    ]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_descriptions_item, { label: "用户昵称" }, {
                    default: withCtx(() => [
                      createTextVNode(toDisplayString(userInfo.user.nickName), 1 /* TEXT */)
                    ]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_descriptions_item, { label: "所属部门" }, {
                    default: withCtx(() => [
                      createTextVNode(toDisplayString(userInfo.user.dept?.deptName), 1 /* TEXT */)
                    ]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_descriptions_item, { label: "手机号码" }, {
                    default: withCtx(() => [
                      createTextVNode(toDisplayString(userInfo.user.phonenumber || '未绑定'), 1 /* TEXT */)
                    ]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_descriptions_item, { label: "权限角色" }, {
                    default: withCtx(() => [
                      (openBlock(true), createElementBlock(Fragment, null, renderList(userInfo.roles, (role) => {
                        return (openBlock(), createBlock(_component_el_tag, {
                          key: role,
                          size: "small",
                          class: "mr-1"
                        }, {
                          default: withCtx(() => [
                            createTextVNode(toDisplayString(role), 1 /* TEXT */)
                          ]),
                          _: 2 /* DYNAMIC */
                        }, 1024 /* DYNAMIC_SLOTS */))
                      }), 128 /* KEYED_FRAGMENT */))
                    ]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_descriptions_item, { label: "系统版本" }, {
                    default: withCtx(() => [
                      createTextVNode(toDisplayString(userInfo.version || 'v1.0.0'), 1 /* TEXT */)
                    ]),
                    _: 1 /* STABLE */
                  })
                ]),
                _: 1 /* STABLE */
              })
            ]))
          : (openBlock(), createBlock(_component_el_empty, {
              key: 1,
              description: "暂无数据，请点击按钮获取"
            }))
      ]),
      _: 1 /* STABLE */
    })
  ]))
}
}

};
const Page = /*#__PURE__*/_export_sfc(_sfc_main, [['__scopeId',"data-v-0c5e073e"]]);

export { Page, Page as default };
