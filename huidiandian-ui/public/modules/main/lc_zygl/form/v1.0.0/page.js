const { computed, ref, reactive, onMounted, watch, resolveComponent, openBlock, createElementBlock, createVNode, withCtx, toDisplayString, createBlock, Fragment, renderList, createTextVNode, createCommentVNode, createElementVNode  } = window.__HC_VUE__ || {};
const { useRoute, useRouter  } = window.__HC_VUE_ROUTER__ || {};

const _export_sfc = (sfc, props) => {
  const target = sfc.__vccOpts || sfc;
  for (const [key, val] of props) {
    target[key] = val;
  }
  return target;
};

const _hoisted_1 = { class: "card-header" };
const _hoisted_2 = {
  key: 0,
  class: "header-ops"
};
const _hoisted_3 = { key: 0 };
const _hoisted_4 = {
  key: 0,
  style: {"white-space":"pre-wrap"}
};
const _hoisted_5 = { key: 0 };
const _hoisted_6 = { key: 0 };

const _sfc_main = {
  __name: 'Page',
  props: {
  id: { type: [String, Number], default: undefined },
  mode: { type: String, default: undefined } // add, edit, view, audit
},
  emits: ['success', 'cancel', 'switch-mode'],
  setup(__props, { emit: __emit }) {

// --- Browser Console & Prototype Safeguards ---
(function() {
  // Safeguard v-charts Vue 2 properties in Vue 3
  if (typeof Object !== 'undefined' && !Object.prototype.hasOwnProperty('_watchers')) {
    try {
      Object.defineProperty(Object.prototype, '_watchers', {
        get() { return []; },
        configurable: true
      });
    } catch (e) {}
  }

  const patchConsole = (method) => {
    const original = console[method];
    if (!original) return;
    console[method] = function(...args) {
      const safeArgs = args.map(arg => {
        if (arg && typeof arg === 'object') {
          try {
            String(arg);
            return arg;
          } catch (e) {
            return '[Unconvertible Object]';
          }
        }
        return arg;
      });
      try {
        original.apply(console, safeArgs);
      } catch (err) {}
    };
  };
  patchConsole('warn');
  patchConsole('error');
})();

const { ElMessage  } = window.ElementPlus || {};
const request = (window.__HC_REQUEST__ || function(){ return Promise.reject(new Error("request not injected")); });
const useMetadataStore = () => (window.__HC_STORES__ && window.__HC_STORES__["metadata"]) || { 
                    actions: {}, 
                    state: () => ({}),
                    getCategoryTree: () => Promise.resolve([]),
                    getDictAsync: () => Promise.resolve([])
                };
const metadataStore = useMetadataStore();

const props = __props;

const route = useRoute();
const router = useRouter();
const emit = __emit;

const currentMode = computed(() => props.mode || (route && route.path && route.path.includes('/dynamic/') ? route.query?.mode : undefined) || 'add');
const currentId = computed(() => {
  // 如果通过 Props 传入了模式，说明它是作为子表单操作，ID 必须来自 Props 或后续提交产生，绝不能读取全局路由
  if (props.mode) return props.id;
  return props.id || (route && route.path && route.path.includes('/dynamic/') ? route.query?.id : undefined);
});

const formRef = ref();
const submitLoading = ref(false);
ref(302789636659482624);
const tableName = ref('lc_zygl');
const appId = ref(sessionStorage.getItem('App-Id'));

const category_idOptions = ref([]);
const priorityOptions = ref([]);

const form = reactive({
  title: undefined,
  summary: undefined,
  category_id: undefined,
  attachment: undefined,
  priority: undefined,
  assigned_to: undefined,
});

const rules = reactive({

});

const isReadOnly = computed(() => ['view', 'audit'].includes(currentMode.value));
const isHideButtons = computed(() => ['view', 'audit'].includes(currentMode.value));
const modeText = computed(() => {
  const map = { add: '新增', edit: '修改', view: '查看', audit: '审核', relate: '快速新增' };
  return map[currentMode.value] || '未知';
});

const loadOptions = async () => {
  metadataStore.getCategoryTree('lc_zygl_category_id', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('cascader')) {
      category_idOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      category_idOptions.value = data || [];
    }
  });
  metadataStore.getCategoryTree('lc_zygl_priority', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('radio')) {
      priorityOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      priorityOptions.value = data || [];
    }
  });
};

const loadDetail = async () => {
  try {
    const res = await request({
      url: `/lowCode/data/${tableName.value}/${currentId.value}`,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      const row = res.data;
      if (row.attachment && typeof row.attachment === 'string') {
        try { row.attachment = JSON.parse(row.attachment); } catch (e) { row.attachment = []; }
      } else if (!row.attachment) {
        row.attachment = [];
      }
      Object.assign(form, row);
    }
  } catch (error) {
    // console.error('加载详情失败', error);
  }
};

onMounted(() => {
  loadOptions();
  if (currentId.value && !['add', 'relate'].includes(currentMode.value)) {
    loadDetail();
  }
});

watch(() => [currentId.value, currentMode.value], ([newId, newMode]) => {
  if (newId && !['add', 'relate'].includes(newMode)) {
    loadDetail();
  }
}, { immediate: false });

const onSubmit = async () => {
  if (!formRef.value) return;
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true;
      try {
        const postData = reactive({ ...form });
        if (Array.isArray(postData.attachment)) {
          postData.attachment = JSON.stringify(postData.attachment);
        }
        const isEdit = currentMode.value === 'edit';
        const url = isEdit ? `/lowCode/data/${tableName.value}/${currentId.value}` : `/lowCode/data/${tableName.value}`;
        const method = isEdit ? 'put' : 'post';
        const res = await request({
          url,
          method,
          data: postData
        });

        if (res.code === 200) {
          ElMessage.success(`${isEdit ? '修改' : '提交'}成功`);
          const entryId = isEdit ? currentId.value : (res.data?.id || res.data || res.id);
          emit('success', entryId);
          // 如果是作为组件子项（有 props.mode）或者是关联新增，则在此终止，防止对主路由产生副作用
          if (props.mode || currentMode.value === 'relate') return;
          
          emit('switch-mode', 'view', entryId);
          
          if (router && route && route.path && route.path.includes('/dynamic/')) {
            router.push({ path: route.path, query: { ...route.query, mode: 'view', id: entryId } });
          }
        } else {
          ElMessage.error(res.msg || '提交失败');
        }
      } catch (error) {
        // console.error('提交失败', error);
      } finally {
        submitLoading.value = false;
      }
    }
  });
};

const onReset = () => {
  formRef.value.resetFields();
};

const handleEdit = () => {
  emit('switch-mode', 'edit');
  // 只有非组件形式（无 props.mode）且路由匹配时，才允许修改全局 url
  if (!props.mode && router && route && route.path && route.path.includes('/dynamic/')) {
    router.push({ path: route.path, query: { ...route.query, mode: 'edit', id: currentId.value } });
  }
};

const getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = JSON.parse(value); } catch (e) { valArr = value; }
  }
  const getValueLabel = (val) => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id || node.value) === String(val)) return node.name || node.label;
      if (node.children && node.children.length > 0) stack.push(...node.children);
    }
    return val;
  };
  if (Array.isArray(valArr)) {
    return valArr.map(v => getValueLabel(v)).join(', ');
  }
  return getValueLabel(valArr);
};

const getUploadAction = (tName) => {
  return `/lowCode/file/upload/${tName}`;
};

return (_ctx, _cache) => {
  const _component_el_button = resolveComponent("el-button");
  const _component_el_input = resolveComponent("el-input");
  const _component_el_form_item = resolveComponent("el-form-item");
  const _component_el_col = resolveComponent("el-col");
  const _component_el_cascader = resolveComponent("el-cascader");
  const _component_file_upload = resolveComponent("file-upload");
  const _component_el_radio = resolveComponent("el-radio");
  const _component_el_radio_group = resolveComponent("el-radio-group");
  const _component_RelatedField = resolveComponent("RelatedField");
  const _component_el_row = resolveComponent("el-row");
  const _component_el_form = resolveComponent("el-form");
  const _component_el_card = resolveComponent("el-card");

  return (openBlock(), createElementBlock("div", null, [
    createVNode(_component_el_card, { shadow: "hover" }, {
      header: withCtx(() => [
        createElementVNode("div", _hoisted_1, [
          createElementVNode("span", null, toDisplayString(modeText.value), 1 /* TEXT */),
          (currentMode.value === 'view' && !['1', '2', 1, 2].includes(form?.audit_status))
            ? (openBlock(), createElementBlock("div", _hoisted_2, [
                createVNode(_component_el_button, {
                  type: "primary",
                  onClick: handleEdit
                }, {
                  default: withCtx(() => [...(_cache[6] || (_cache[6] = [
                    createTextVNode("编辑", -1 /* CACHED */)
                  ]))]),
                  _: 1 /* STABLE */
                })
              ]))
            : createCommentVNode("v-if", true)
        ])
      ]),
      default: withCtx(() => [
        createVNode(_component_el_form, {
          model: form,
          rules: rules,
          ref_key: "formRef",
          ref: formRef,
          "label-width": "100px",
          disabled: isReadOnly.value
        }, {
          default: withCtx(() => [
            createVNode(_component_el_row, { gutter: 20 }, {
              default: withCtx(() => [
                createVNode(_component_el_col, { span: 12 }, {
                  default: withCtx(() => [
                    createVNode(_component_el_form_item, {
                      label: "标题",
                      prop: "title"
                    }, {
                      default: withCtx(() => [
                        (isReadOnly.value)
                          ? (openBlock(), createElementBlock("span", _hoisted_3, toDisplayString(form.title), 1 /* TEXT */))
                          : (openBlock(), createBlock(_component_el_input, {
                              key: 1,
                              modelValue: form.title,
                              "onUpdate:modelValue": _cache[0] || (_cache[0] = $event => ((form.title) = $event)),
                              placeholder: "请输入标题"
                            }, null, 8 /* PROPS */, ["modelValue"]))
                      ]),
                      _: 1 /* STABLE */
                    })
                  ]),
                  _: 1 /* STABLE */
                }),
                createVNode(_component_el_col, { span: 24 }, {
                  default: withCtx(() => [
                    createVNode(_component_el_form_item, {
                      label: "摘要",
                      prop: "summary"
                    }, {
                      default: withCtx(() => [
                        (isReadOnly.value)
                          ? (openBlock(), createElementBlock("div", _hoisted_4, toDisplayString(form.summary), 1 /* TEXT */))
                          : (openBlock(), createBlock(_component_el_input, {
                              key: 1,
                              type: "textarea",
                              modelValue: form.summary,
                              "onUpdate:modelValue": _cache[1] || (_cache[1] = $event => ((form.summary) = $event)),
                              rows: 3,
                              placeholder: "请输入摘要"
                            }, null, 8 /* PROPS */, ["modelValue"]))
                      ]),
                      _: 1 /* STABLE */
                    })
                  ]),
                  _: 1 /* STABLE */
                }),
                createVNode(_component_el_col, { span: 12 }, {
                  default: withCtx(() => [
                    createVNode(_component_el_form_item, {
                      label: "资源类型",
                      prop: "category_id"
                    }, {
                      default: withCtx(() => [
                        (isReadOnly.value)
                          ? (openBlock(), createElementBlock("span", _hoisted_5, toDisplayString(getLabel(category_idOptions.value, form.category_id)), 1 /* TEXT */))
                          : (openBlock(), createBlock(_component_el_cascader, {
                              key: 1,
                              modelValue: form.category_id,
                              "onUpdate:modelValue": _cache[2] || (_cache[2] = $event => ((form.category_id) = $event)),
                              options: category_idOptions.value,
                              props: { label: 'name', value: 'id', children: 'children', emitPath: false },
                              placeholder: "请选择资源类型",
                              style: {"width":"100%"}
                            }, null, 8 /* PROPS */, ["modelValue", "options"]))
                      ]),
                      _: 1 /* STABLE */
                    })
                  ]),
                  _: 1 /* STABLE */
                }),
                createVNode(_component_el_col, { span: 24 }, {
                  default: withCtx(() => [
                    createVNode(_component_el_form_item, {
                      label: "附件",
                      prop: "attachment"
                    }, {
                      default: withCtx(() => [
                        createVNode(_component_file_upload, {
                          modelValue: form.attachment,
                          "onUpdate:modelValue": _cache[3] || (_cache[3] = $event => ((form.attachment) = $event)),
                          action: getUploadAction('lc_zygl'),
                          disabled: isReadOnly.value
                        }, null, 8 /* PROPS */, ["modelValue", "action", "disabled"])
                      ]),
                      _: 1 /* STABLE */
                    })
                  ]),
                  _: 1 /* STABLE */
                }),
                createVNode(_component_el_col, { span: 12 }, {
                  default: withCtx(() => [
                    createVNode(_component_el_form_item, {
                      label: "优先级",
                      prop: "priority"
                    }, {
                      default: withCtx(() => [
                        (isReadOnly.value)
                          ? (openBlock(), createElementBlock("span", _hoisted_6, toDisplayString(getLabel(priorityOptions.value, form.priority)), 1 /* TEXT */))
                          : (openBlock(), createBlock(_component_el_radio_group, {
                              key: 1,
                              modelValue: form.priority,
                              "onUpdate:modelValue": _cache[4] || (_cache[4] = $event => ((form.priority) = $event))
                            }, {
                              default: withCtx(() => [
                                (openBlock(true), createElementBlock(Fragment, null, renderList(priorityOptions.value, (item) => {
                                  return (openBlock(), createBlock(_component_el_radio, {
                                    key: item.id,
                                    label: item.id
                                  }, {
                                    default: withCtx(() => [
                                      createTextVNode(toDisplayString(item.name), 1 /* TEXT */)
                                    ]),
                                    _: 2 /* DYNAMIC */
                                  }, 1032 /* PROPS, DYNAMIC_SLOTS */, ["label"]))
                                }), 128 /* KEYED_FRAGMENT */))
                              ]),
                              _: 1 /* STABLE */
                            }, 8 /* PROPS */, ["modelValue"]))
                      ]),
                      _: 1 /* STABLE */
                    })
                  ]),
                  _: 1 /* STABLE */
                }),
                createVNode(_component_el_col, { span: 12 }, {
                  default: withCtx(() => [
                    createVNode(_component_el_form_item, {
                      label: "分配对象",
                      prop: "assigned_to"
                    }, {
                      default: withCtx(() => [
                        createVNode(_component_RelatedField, {
                          modelValue: form.assigned_to,
                          "onUpdate:modelValue": _cache[5] || (_cache[5] = $event => ((form.assigned_to) = $event)),
                          "table-name": "lc_zygl",
                          "column-name": "assigned_to",
                          "dialog-type": "select",
                          "show-type": "title",
                          placeholder: "请选择分配对象",
                          disabled: isReadOnly.value
                        }, null, 8 /* PROPS */, ["modelValue", "disabled"])
                      ]),
                      _: 1 /* STABLE */
                    })
                  ]),
                  _: 1 /* STABLE */
                })
              ]),
              _: 1 /* STABLE */
            }),
            (!isHideButtons.value)
              ? (openBlock(), createBlock(_component_el_form_item, { key: 0 }, {
                  default: withCtx(() => [
                    createVNode(_component_el_button, {
                      type: "primary",
                      onClick: onSubmit,
                      loading: submitLoading.value
                    }, {
                      default: withCtx(() => [...(_cache[7] || (_cache[7] = [
                        createTextVNode("提交", -1 /* CACHED */)
                      ]))]),
                      _: 1 /* STABLE */
                    }, 8 /* PROPS */, ["loading"]),
                    createVNode(_component_el_button, { onClick: onReset }, {
                      default: withCtx(() => [...(_cache[8] || (_cache[8] = [
                        createTextVNode("重置", -1 /* CACHED */)
                      ]))]),
                      _: 1 /* STABLE */
                    })
                  ]),
                  _: 1 /* STABLE */
                }))
              : createCommentVNode("v-if", true)
          ]),
          _: 1 /* STABLE */
        }, 8 /* PROPS */, ["model", "rules", "disabled"])
      ]),
      _: 1 /* STABLE */
    })
  ]))
}
}

};
const Page = /*#__PURE__*/_export_sfc(_sfc_main, [['__scopeId',"data-v-794690e2"]]);

export { Page, Page as default };
