const { ref, reactive, toRefs, onMounted, resolveComponent, resolveDirective, openBlock, createElementBlock, withDirectives, createVNode, unref, withCtx, createTextVNode, vShow, createBlock, createCommentVNode, createElementVNode  } = window.__HC_VUE__ || {};
const { useRouter  } = window.__HC_VUE_ROUTER__ || {};

const _export_sfc = (sfc, props) => {
  const target = sfc.__vccOpts || sfc;
  for (const [key, val] of props) {
    target[key] = val;
  }
  return target;
};

const _hoisted_1 = {
  class: "app-container",
  style: { "padding": "20px" }
};
const _hoisted_2 = {
  class: "preview-container",
  style: { "height": "85vh" }
};
const _hoisted_3 = ["src"];
const _sfc_main = {
  __name: "Page",
  setup(__props) {
    (function() {
      if (typeof Object !== "undefined" && !Object.prototype.hasOwnProperty("_watchers")) {
        try {
          Object.defineProperty(Object.prototype, "_watchers", {
            get() {
              return [];
            },
            configurable: true
          });
        } catch (e) {
        }
      }
      const patchConsole = (method) => {
        const original = console[method];
        if (!original) return;
        console[method] = function(...args) {
          const safeArgs = args.map((arg) => {
            if (arg && typeof arg === "object") {
              try {
                String(arg);
                return arg;
              } catch (e) {
                return "[Unconvertible Object]";
              }
            }
            return arg;
          });
          try {
            original.apply(console, safeArgs);
          } catch (err) {
          }
        };
      };
      patchConsole("warn");
      patchConsole("error");
    })();
    const { ElMessage, ElMessageBox } = window.ElementPlus || {};
    const request = window.__HC_REQUEST__ || function() {
      return Promise.reject(new Error("request not injected"));
    };
    const useMetadataStore = () => window.__HC_STORES__ && window.__HC_STORES__["metadata"] || {
      actions: {},
      state: () => ({}),
      getCategoryTree: () => Promise.resolve([]),
      getDictAsync: () => Promise.resolve([])
    };
    useMetadataStore();
    useRouter();
    const loading = ref(true);
    const showSearch = ref(true);
    ref(false);
    ref(true);
    const ids = ref([]);
    const single = ref(true);
    const multiple = ref(true);
    const total = ref(0);
    const dataList = ref([]);
    ref("");
    ref(null);
    const formOpen = ref(false);
    const formId = ref(null);
    const formMode = ref("add");
    const formTitle = ref("");
    const previewOpen = ref(false);
    const previewSrc = ref("");
    const previewTitle = ref("");
    ref(302789636659482600);
    const tableName = ref("lc_zygl");
    ref(sessionStorage.getItem("App-Id"));
    const data = reactive({
      queryParams: {
        pageNum: 1,
        pageSize: 10
      }
    });
    const { queryParams } = toRefs(data);
    onMounted(() => {
      loadOptions();
      getList();
    });
    const loadOptions = async () => {
    };
    const getList = () => {
      loading.value = true;
      request({
        url: `/lowCode/data/${tableName.value}/list`,
        method: "get",
        params: queryParams.value
      }).then((res) => {
        dataList.value = res.rows;
        total.value = res.total;
        loading.value = false;
      });
    };
    const handleQuery = () => {
      queryParams.value.pageNum = 1;
      getList();
    };
    const resetQuery = () => {
      queryParams.value = { pageNum: 1, pageSize: 10 };
      handleQuery();
    };
    const handleSelectionChange = (selection) => {
      ids.value = selection.map((item) => item.id);
      single.value = selection.length !== 1;
      multiple.value = !selection.length;
    };
    const openForm = (mode, id, title) => {
      formMode.value = mode;
      formId.value = id;
      formTitle.value = title;
      formOpen.value = true;
    };
    const handleFormSuccess = () => {
      formOpen.value = false;
      getList();
    };
    const handleSwitchMode = (mode, id) => {
      formMode.value = mode;
      if (id) formId.value = id;
    };
    const getFormPath = () => {
      const path = `/dynamic/${tableName.value}/form`;
      const appId2 = sessionStorage.getItem("App-Id");
      if (appId2) return `/app/${appId2}${path}`;
      return `/main${path}`;
    };
    const handleAdd = () => {
      openForm("add", null, "新增");
    };
    const handleUpdate = (row) => {
      openForm("edit", row?.id, "修改");
    };
    const handleView = (row) => {
      openForm("view", row?.id, "查看");
    };
    const handleDelete = (row) => {
      const delIds = row?.id || ids.value.join(",");
      ElMessageBox.confirm("是否确认删除选中的数据项？", "提示", { confirmButtonText: "确定", cancelButtonText: "取消", type: "warning" }).then(() => {
        return request({ url: `/lowCode/data/${tableName.value}/${delIds}`, method: "delete" });
      }).then(() => {
        getList();
        ElMessage.success("删除成功");
      }).catch(() => {
      });
    };
    return (_ctx, _cache) => {
      const _component_el_button = resolveComponent("el-button");
      const _component_el_form_item = resolveComponent("el-form-item");
      const _component_el_form = resolveComponent("el-form");
      const _component_el_col = resolveComponent("el-col");
      const _component_right_toolbar = resolveComponent("right-toolbar");
      const _component_el_row = resolveComponent("el-row");
      const _component_el_table_column = resolveComponent("el-table-column");
      const _component_el_table = resolveComponent("el-table");
      const _component_pagination = resolveComponent("pagination");
      const _component_dynamic_renderer = resolveComponent("dynamic-renderer");
      const _component_el_dialog = resolveComponent("el-dialog");
      const _directive_loading = resolveDirective("loading");
      return openBlock(), createElementBlock("div", _hoisted_1, [
        withDirectives(createVNode(_component_el_form, {
          model: unref(queryParams),
          ref: "queryRef",
          inline: true,
          class: "query-form"
        }, {
          default: withCtx(() => [
            createVNode(_component_el_form_item, null, {
              default: withCtx(() => [
                createVNode(_component_el_button, {
                  type: "primary",
                  icon: "Search",
                  onClick: handleQuery
                }, {
                  default: withCtx(() => [..._cache[5] || (_cache[5] = [
                    createTextVNode(
                      "查询",
                      -1
                      /* CACHED */
                    )
                  ])]),
                  _: 1
                  /* STABLE */
                }),
                createVNode(_component_el_button, {
                  icon: "Refresh",
                  onClick: resetQuery
                }, {
                  default: withCtx(() => [..._cache[6] || (_cache[6] = [
                    createTextVNode(
                      "重置",
                      -1
                      /* CACHED */
                    )
                  ])]),
                  _: 1
                  /* STABLE */
                })
              ]),
              _: 1
              /* STABLE */
            })
          ]),
          _: 1
          /* STABLE */
        }, 8, ["model"]), [
          [vShow, showSearch.value]
        ]),
        createVNode(_component_el_row, {
          gutter: 10,
          class: "mb8"
        }, {
          default: withCtx(() => [
            createVNode(_component_el_col, { span: 1.5 }, {
              default: withCtx(() => [
                createVNode(_component_el_button, {
                  type: "primary",
                  plain: "",
                  icon: "Plus",
                  onClick: handleAdd
                }, {
                  default: withCtx(() => [..._cache[7] || (_cache[7] = [
                    createTextVNode(
                      "新增",
                      -1
                      /* CACHED */
                    )
                  ])]),
                  _: 1
                  /* STABLE */
                })
              ]),
              _: 1
              /* STABLE */
            }),
            createVNode(_component_el_col, { span: 1.5 }, {
              default: withCtx(() => [
                createVNode(_component_el_button, {
                  type: "danger",
                  plain: "",
                  icon: "Delete",
                  disabled: multiple.value,
                  onClick: handleDelete
                }, {
                  default: withCtx(() => [..._cache[8] || (_cache[8] = [
                    createTextVNode(
                      "删除",
                      -1
                      /* CACHED */
                    )
                  ])]),
                  _: 1
                  /* STABLE */
                }, 8, ["disabled"])
              ]),
              _: 1
              /* STABLE */
            }),
            createVNode(_component_right_toolbar, {
              showSearch: showSearch.value,
              "onUpdate:showSearch": _cache[0] || (_cache[0] = ($event) => showSearch.value = $event),
              onQueryTable: getList
            }, null, 8, ["showSearch"])
          ]),
          _: 1
          /* STABLE */
        }),
        withDirectives((openBlock(), createBlock(_component_el_table, {
          data: dataList.value,
          onSelectionChange: handleSelectionChange
        }, {
          default: withCtx(() => [
            createVNode(_component_el_table_column, {
              type: "selection",
              width: "55",
              align: "center"
            }),
            createVNode(_component_el_table_column, {
              label: "操作",
              fixed: "right",
              align: "center",
              "class-name": "small-padding fixed-width",
              width: "200"
            }, {
              default: withCtx((scope) => [
                createVNode(_component_el_button, {
                  link: "",
                  type: "primary",
                  icon: "View",
                  onClick: ($event) => handleView(scope.row)
                }, {
                  default: withCtx(() => [..._cache[9] || (_cache[9] = [
                    createTextVNode(
                      "查看",
                      -1
                      /* CACHED */
                    )
                  ])]),
                  _: 1
                  /* STABLE */
                }, 8, ["onClick"]),
                createVNode(_component_el_button, {
                  link: "",
                  type: "primary",
                  icon: "Edit",
                  onClick: ($event) => handleUpdate(scope.row)
                }, {
                  default: withCtx(() => [..._cache[10] || (_cache[10] = [
                    createTextVNode(
                      "修改",
                      -1
                      /* CACHED */
                    )
                  ])]),
                  _: 1
                  /* STABLE */
                }, 8, ["onClick"]),
                createVNode(_component_el_button, {
                  link: "",
                  type: "danger",
                  icon: "Delete",
                  onClick: ($event) => handleDelete(scope.row)
                }, {
                  default: withCtx(() => [..._cache[11] || (_cache[11] = [
                    createTextVNode(
                      "删除",
                      -1
                      /* CACHED */
                    )
                  ])]),
                  _: 1
                  /* STABLE */
                }, 8, ["onClick"])
              ]),
              _: 1
              /* STABLE */
            })
          ]),
          _: 1
          /* STABLE */
        }, 8, ["data"])), [
          [_directive_loading, loading.value]
        ]),
        withDirectives(createVNode(_component_pagination, {
          total: total.value,
          page: unref(queryParams).pageNum,
          "onUpdate:page": _cache[1] || (_cache[1] = ($event) => unref(queryParams).pageNum = $event),
          limit: unref(queryParams).pageSize,
          "onUpdate:limit": _cache[2] || (_cache[2] = ($event) => unref(queryParams).pageSize = $event),
          onPagination: getList
        }, null, 8, ["total", "page", "limit"]), [
          [vShow, total.value > 0]
        ]),
        createVNode(_component_el_dialog, {
          modelValue: formOpen.value,
          "onUpdate:modelValue": _cache[3] || (_cache[3] = ($event) => formOpen.value = $event),
          width: "1120px",
          "append-to-body": "",
          "destroy-on-close": "",
          class: "form-dialog",
          "show-close": false
        }, {
          default: withCtx(() => [
            formOpen.value ? (openBlock(), createBlock(_component_dynamic_renderer, {
              key: 0,
              path: getFormPath(),
              mode: formMode.value,
              id: formId.value,
              onSuccess: handleFormSuccess,
              onSwitchMode: handleSwitchMode
            }, null, 8, ["path", "mode", "id"])) : createCommentVNode("v-if", true)
          ]),
          _: 1
          /* STABLE */
        }, 8, ["modelValue"]),
        createCommentVNode(" 预览对话框 "),
        createVNode(_component_el_dialog, {
          modelValue: previewOpen.value,
          "onUpdate:modelValue": _cache[4] || (_cache[4] = ($event) => previewOpen.value = $event),
          title: previewTitle.value,
          width: "90%",
          top: "2vh",
          class: "preview-dialog",
          "append-to-body": "",
          "destroy-on-close": ""
        }, {
          default: withCtx(() => [
            createElementVNode("div", _hoisted_2, [
              previewSrc.value ? (openBlock(), createElementBlock("iframe", {
                key: 0,
                src: previewSrc.value,
                frameborder: "0",
                width: "100%",
                height: "100%"
              }, null, 8, _hoisted_3)) : createCommentVNode("v-if", true)
            ])
          ]),
          _: 1
          /* STABLE */
        }, 8, ["modelValue", "title"])
      ]);
    };
  }
};
const Page = /* @__PURE__ */ _export_sfc(_sfc_main, [["__scopeId", "data-v-90cb6757"]]);

export { Page, Page as default };
