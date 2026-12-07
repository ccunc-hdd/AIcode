const { ref, reactive, onMounted, onUnmounted, resolveComponent, openBlock, createElementBlock, createVNode, withCtx, createCommentVNode, createElementVNode, unref, createTextVNode, toDisplayString, nextTick  } = window.__HC_VUE__ || {};
const { useRoute, useRouter  } = window.__HC_VUE_ROUTER__ || {};

const _export_sfc = (sfc, props) => {
  const target = sfc.__vccOpts || sfc;
  for (const [key, val] of props) {
    target[key] = val;
  }
  return target;
};

const _hoisted_1 = { class: "user-detail-container" };
const _hoisted_2 = { class: "section-block" };
const _hoisted_3 = { class: "section-body" };
const _hoisted_4 = { class: "avatar-section" };
const _hoisted_5 = {
  key: 0,
  style: {"margin-top":"15px"}
};
const _hoisted_6 = { class: "progress-text" };
const _hoisted_7 = { class: "section-block" };
const _hoisted_8 = {
  class: "section-body",
  style: {"scrollbar-width":"thin"}
};
const _hoisted_9 = { class: "section-block" };
const _hoisted_10 = {
  class: "section-body",
  style: {"scrollbar-width":"thin"}
};
const _hoisted_11 = { class: "section-block" };
const _hoisted_12 = {
  class: "section-body",
  style: {"scrollbar-width":"thin"}
};
const _hoisted_13 = {
  key: 0,
  class: "attachment-link"
};
const _hoisted_14 = { class: "section-block" };
const _hoisted_15 = {
  class: "section-body",
  style: {"scrollbar-width":"thin"}
};
const _hoisted_16 = {
  key: 0,
  class: "attachment-link"
};
const _hoisted_17 = ["src"];

const _sfc_main = {
  __name: 'Page',
  setup(__props) {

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

const echarts = window.__HC_ECHART__ || window.echarts;
const Pagination = window.Pagination || (window.__HC_VUE__ ? window.__HC_VUE__.resolveComponent("Pagination") : "Pagination");
const DictTag = window.DictTag || (window.__HC_VUE__ ? window.__HC_VUE__.resolveComponent("DictTag") : "DictTag");
const ImageUpload = window.ImageUpload || (window.__HC_VUE__ ? window.__HC_VUE__.resolveComponent("ImageUpload") : "ImageUpload");
const { ElMessage, ElMessageBox, ElLoading  } = window.ElementPlus || {};
const route = useRoute();
useRouter();
ref('sys_user');

const activeTab = ref('userInfo');
const userFormRef = ref(null);
const taskChartRef = ref(null);
let taskChartInstance = null;

// 用户表单数据
const userForm = reactive({
  avatar: 'https://via.placeholder.com/150',
  userName: 'zhangsan',
  nickName: '张三',
  deptId: '1',
  email: 'zhangsan@example.com',
  phone: '13800138000',
  remark: '这是一条示例备注信息。'
});

const rules = {
  userName: [{ required: true, message: '请输入用户账号', trigger: 'blur' }],
  nickName: [{ required: true, message: '请输入用户昵称', trigger: 'blur' }],
  deptId: [{ required: true, message: '请选择部门', trigger: 'change' }],
  email: [{ type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }]
};

// 进度模拟相关
const progressVisible = ref(false);
const progressPercent = ref(0);
const progressStatus = ref('');
const progressText = ref('');

const simulateProgress = () => {
  progressVisible.value = true;
  progressPercent.value = 0;
  progressStatus.value = '';
  progressText.value = '正在保存用户信息...';
  const interval = setInterval(() => {
    if (progressPercent.value >= 100) {
      clearInterval(interval);
      progressStatus.value = 'success';
      progressText.value = '保存成功！';
      ElMessage.success('用户信息模拟保存成功');
      setTimeout(() => { progressVisible.value = false; }, 2000);
    } else {
      progressPercent.value += 10;
    }
  }, 300);
};

const submitForm = () => {
  userFormRef.value.validate((valid) => {
    if (valid) {
      ElMessage.success('用户信息保存成功');
    } else {
      ElMessage.error('请完善表单信息');
    }
  });
};

const resetForm = () => {
  userFormRef.value.resetFields();
};

// 参与项目模拟数据
const projectStatusOptions = [
  { label: '进行中', value: 'active' },
  { label: '已完成', value: 'done' },
  { label: '暂停', value: 'pause' }
];

const projectList = ref([
  { id: 1, projectName: '智慧城市管理平台', role: '项目经理', status: 'active' },
  { id: 2, projectName: '企业ERP系统升级', role: '开发主管', status: 'active' },
  { id: 3, projectName: '移动端商城建设', role: '前端开发', status: 'done' },
  { id: 4, projectName: '数据分析平台', role: '技术顾问', status: 'pause' }
]);
const projectTotal = ref(4);
const projectQuery = reactive({ pageNum: 1, pageSize: 10 });
const getProjectList = () => { /* 模拟分页无实际操作 */ };

// 任务协同模拟数据
const taskList = ref([
  { taskName: '用户模块接口开发', projectName: '智慧城市管理平台', progress: '80%', deadline: '2026-06-15' },
  { taskName: '数据库优化', projectName: '企业ERP系统升级', progress: '60%', deadline: '2026-06-20' },
  { taskName: '移动端首页重构', projectName: '移动端商城建设', progress: '100%', deadline: '2026-05-30' },
  { taskName: '数据可视化报表', projectName: '数据分析平台', progress: '30%', deadline: '2026-07-01' }
]);
const taskTotal = ref(4);
const taskQuery = reactive({ pageNum: 1, pageSize: 10 });
const getTaskList = () => {};

// 沟通记录模拟数据
const commList = ref([
  { title: '需求评审会议纪要', summary: '讨论了版本1.2需求细节', category: '会议', attachment: true },
  { title: '技术方案讨论', summary: '确定了微服务拆分方案', category: '讨论', attachment: false },
  { title: '客户反馈记录', summary: '客户对新UI风格提出意见', category: '反馈', attachment: true }
]);
const commTotal = ref(3);
const commQuery = reactive({ pageNum: 1, pageSize: 10 });
const getCommList = () => {};

// 文档与知识库模拟数据
const docList = ref([
  { title: '系统部署手册', summary: '介绍生产环境部署步骤', category: '技术文档', attachment: true },
  { title: 'API接口规范', summary: 'RESTful接口设计标准', category: '规范', attachment: false },
  { title: '新人入门指南', summary: '新员工培训资料', category: '指南', attachment: true }
]);
const docTotal = ref(3);
const docQuery = reactive({ pageNum: 1, pageSize: 10 });
const getDocList = () => {};

// 项目详情模态窗
const projectDetailVisible = ref(false);
const projectIframeUrl = ref('');

const getFormPath = (tbl) => {
  const path = `/dynamic/${tbl}/form`;
  const appId = sessionStorage.getItem('App-Id');
  if (appId) {
    const routePrefix = route.path.split('/')[1] || 'main';
    return `/${routePrefix}/${appId}${path}`
  }
  return `/main${path}`
};

const openProjectDetail = (row) => {
  const baseUrl = getFormPath('lc_xmlx');
  projectIframeUrl.value = `${baseUrl}?noLayout=1&id=${row.id}`;
  projectDetailVisible.value = true;
};

// 任务图表初始化
const initTaskChart = () => {
  if (!taskChartRef.value) return
  if (taskChartInstance) {
    taskChartInstance.dispose();
  }
  taskChartInstance = echarts.init(taskChartRef.value);
  const option = {
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: ['任务A', '任务B', '任务C', '任务D'] },
    yAxis: { type: 'value' },
    series: [{ data: [80, 60, 100, 30], type: 'bar', color: '#409EFF' }]
  };
  taskChartInstance.setOption(option);
  window.addEventListener('resize', () => {
    taskChartInstance?.resize();
  });
};

const handleTabClick = (tab) => {
  if (tab.name === 'tasks') {
    nextTick(() => {
      if (!taskChartInstance) {
        initTaskChart();
      } else {
        taskChartInstance.resize();
      }
    });
  }
};

onMounted(() => {
  // 默认页签无图表
});

onUnmounted(() => {
  if (taskChartInstance) {
    taskChartInstance.dispose();
    taskChartInstance = null;
  }
});

return (_ctx, _cache) => {
  const _component_el_form_item = resolveComponent("el-form-item");
  const _component_el_col = resolveComponent("el-col");
  const _component_el_input = resolveComponent("el-input");
  const _component_el_row = resolveComponent("el-row");
  const _component_el_option = resolveComponent("el-option");
  const _component_el_select = resolveComponent("el-select");
  const _component_el_button = resolveComponent("el-button");
  const _component_el_form = resolveComponent("el-form");
  const _component_el_progress = resolveComponent("el-progress");
  const _component_el_tab_pane = resolveComponent("el-tab-pane");
  const _component_el_table_column = resolveComponent("el-table-column");
  const _component_el_table = resolveComponent("el-table");
  const _component_el_tabs = resolveComponent("el-tabs");
  const _component_el_dialog = resolveComponent("el-dialog");

  return (openBlock(), createElementBlock("div", _hoisted_1, [
    createVNode(_component_el_tabs, {
      modelValue: activeTab.value,
      "onUpdate:modelValue": _cache[7] || (_cache[7] = $event => ((activeTab).value = $event)),
      type: "border-card",
      onTabClick: handleTabClick
    }, {
      default: withCtx(() => [
        createCommentVNode(" 用户信息表单页签 "),
        createVNode(_component_el_tab_pane, {
          label: "用户信息",
          name: "userInfo"
        }, {
          default: withCtx(() => [
            createElementVNode("div", _hoisted_2, [
              _cache[12] || (_cache[12] = createElementVNode("div", { class: "section-header" }, [
                createElementVNode("span", { class: "header-left" }, [
                  createElementVNode("i", { class: "fas fa-user-circle" }),
                  createElementVNode("span", { class: "header-title" }, "用户信息")
                ]),
                createElementVNode("span", { class: "header-right" }, "更多")
              ], -1 /* CACHED */)),
              createElementVNode("div", _hoisted_3, [
                createVNode(_component_el_form, {
                  model: userForm,
                  rules: rules,
                  ref_key: "userFormRef",
                  ref: userFormRef,
                  "label-width": "100px"
                }, {
                  default: withCtx(() => [
                    createVNode(_component_el_row, { gutter: 20 }, {
                      default: withCtx(() => [
                        createCommentVNode(" 多媒体字段：头像，横向半行纵向多行 "),
                        createVNode(_component_el_col, { span: 12 }, {
                          default: withCtx(() => [
                            createElementVNode("div", _hoisted_4, [
                              createVNode(_component_el_form_item, { label: "头像" }, {
                                default: withCtx(() => [
                                  createVNode(unref(ImageUpload), {
                                    modelValue: userForm.avatar,
                                    "onUpdate:modelValue": _cache[0] || (_cache[0] = $event => ((userForm.avatar) = $event)),
                                    limit: 1
                                  }, null, 8 /* PROPS */, ["modelValue"])
                                ]),
                                _: 1 /* STABLE */
                              })
                            ])
                          ]),
                          _: 1 /* STABLE */
                        }),
                        createCommentVNode(" 其他字段排列 "),
                        createVNode(_component_el_col, { span: 12 }, {
                          default: withCtx(() => [
                            createVNode(_component_el_row, { gutter: 20 }, {
                              default: withCtx(() => [
                                createVNode(_component_el_col, { span: 12 }, {
                                  default: withCtx(() => [
                                    createVNode(_component_el_form_item, {
                                      label: "用户账号",
                                      prop: "userName"
                                    }, {
                                      default: withCtx(() => [
                                        createVNode(_component_el_input, {
                                          modelValue: userForm.userName,
                                          "onUpdate:modelValue": _cache[1] || (_cache[1] = $event => ((userForm.userName) = $event)),
                                          placeholder: "请输入用户账号"
                                        }, null, 8 /* PROPS */, ["modelValue"])
                                      ]),
                                      _: 1 /* STABLE */
                                    })
                                  ]),
                                  _: 1 /* STABLE */
                                }),
                                createVNode(_component_el_col, { span: 12 }, {
                                  default: withCtx(() => [
                                    createVNode(_component_el_form_item, {
                                      label: "用户昵称",
                                      prop: "nickName"
                                    }, {
                                      default: withCtx(() => [
                                        createVNode(_component_el_input, {
                                          modelValue: userForm.nickName,
                                          "onUpdate:modelValue": _cache[2] || (_cache[2] = $event => ((userForm.nickName) = $event)),
                                          placeholder: "请输入用户昵称"
                                        }, null, 8 /* PROPS */, ["modelValue"])
                                      ]),
                                      _: 1 /* STABLE */
                                    })
                                  ]),
                                  _: 1 /* STABLE */
                                })
                              ]),
                              _: 1 /* STABLE */
                            }),
                            createVNode(_component_el_row, { gutter: 20 }, {
                              default: withCtx(() => [
                                createVNode(_component_el_col, { span: 12 }, {
                                  default: withCtx(() => [
                                    createVNode(_component_el_form_item, {
                                      label: "所属部门",
                                      prop: "deptId"
                                    }, {
                                      default: withCtx(() => [
                                        createVNode(_component_el_select, {
                                          modelValue: userForm.deptId,
                                          "onUpdate:modelValue": _cache[3] || (_cache[3] = $event => ((userForm.deptId) = $event)),
                                          placeholder: "请选择部门",
                                          style: {"width":"100%"}
                                        }, {
                                          default: withCtx(() => [
                                            createVNode(_component_el_option, {
                                              label: "技术部",
                                              value: "1"
                                            }),
                                            createVNode(_component_el_option, {
                                              label: "产品部",
                                              value: "2"
                                            }),
                                            createVNode(_component_el_option, {
                                              label: "设计部",
                                              value: "3"
                                            }),
                                            createVNode(_component_el_option, {
                                              label: "市场部",
                                              value: "4"
                                            })
                                          ]),
                                          _: 1 /* STABLE */
                                        }, 8 /* PROPS */, ["modelValue"])
                                      ]),
                                      _: 1 /* STABLE */
                                    })
                                  ]),
                                  _: 1 /* STABLE */
                                }),
                                createVNode(_component_el_col, { span: 12 }, {
                                  default: withCtx(() => [
                                    createVNode(_component_el_form_item, {
                                      label: "用户邮箱",
                                      prop: "email"
                                    }, {
                                      default: withCtx(() => [
                                        createVNode(_component_el_input, {
                                          modelValue: userForm.email,
                                          "onUpdate:modelValue": _cache[4] || (_cache[4] = $event => ((userForm.email) = $event)),
                                          placeholder: "请输入邮箱"
                                        }, null, 8 /* PROPS */, ["modelValue"])
                                      ]),
                                      _: 1 /* STABLE */
                                    })
                                  ]),
                                  _: 1 /* STABLE */
                                })
                              ]),
                              _: 1 /* STABLE */
                            }),
                            createVNode(_component_el_row, { gutter: 20 }, {
                              default: withCtx(() => [
                                createVNode(_component_el_col, { span: 12 }, {
                                  default: withCtx(() => [
                                    createVNode(_component_el_form_item, {
                                      label: "手机号码",
                                      prop: "phone"
                                    }, {
                                      default: withCtx(() => [
                                        createVNode(_component_el_input, {
                                          modelValue: userForm.phone,
                                          "onUpdate:modelValue": _cache[5] || (_cache[5] = $event => ((userForm.phone) = $event)),
                                          placeholder: "请输入手机号码"
                                        }, null, 8 /* PROPS */, ["modelValue"])
                                      ]),
                                      _: 1 /* STABLE */
                                    })
                                  ]),
                                  _: 1 /* STABLE */
                                }),
                                createVNode(_component_el_col, { span: 12 }, {
                                  default: withCtx(() => [
                                    createCommentVNode(" 空白占位保持布局 ")
                                  ]),
                                  _: 1 /* STABLE */
                                })
                              ]),
                              _: 1 /* STABLE */
                            })
                          ]),
                          _: 1 /* STABLE */
                        })
                      ]),
                      _: 1 /* STABLE */
                    }),
                    createVNode(_component_el_row, null, {
                      default: withCtx(() => [
                        createVNode(_component_el_col, { span: 24 }, {
                          default: withCtx(() => [
                            createVNode(_component_el_form_item, {
                              label: "备注",
                              prop: "remark"
                            }, {
                              default: withCtx(() => [
                                createVNode(_component_el_input, {
                                  modelValue: userForm.remark,
                                  "onUpdate:modelValue": _cache[6] || (_cache[6] = $event => ((userForm.remark) = $event)),
                                  type: "textarea",
                                  rows: 3,
                                  placeholder: "请输入备注"
                                }, null, 8 /* PROPS */, ["modelValue"])
                              ]),
                              _: 1 /* STABLE */
                            })
                          ]),
                          _: 1 /* STABLE */
                        })
                      ]),
                      _: 1 /* STABLE */
                    }),
                    createVNode(_component_el_form_item, null, {
                      default: withCtx(() => [
                        createVNode(_component_el_button, {
                          type: "primary",
                          onClick: submitForm
                        }, {
                          default: withCtx(() => [...(_cache[9] || (_cache[9] = [
                            createTextVNode("保存", -1 /* CACHED */)
                          ]))]),
                          _: 1 /* STABLE */
                        }),
                        createVNode(_component_el_button, { onClick: resetForm }, {
                          default: withCtx(() => [...(_cache[10] || (_cache[10] = [
                            createTextVNode("重置", -1 /* CACHED */)
                          ]))]),
                          _: 1 /* STABLE */
                        }),
                        createVNode(_component_el_button, { onClick: simulateProgress }, {
                          default: withCtx(() => [...(_cache[11] || (_cache[11] = [
                            createTextVNode("模拟耗时保存", -1 /* CACHED */)
                          ]))]),
                          _: 1 /* STABLE */
                        })
                      ]),
                      _: 1 /* STABLE */
                    })
                  ]),
                  _: 1 /* STABLE */
                }, 8 /* PROPS */, ["model"]),
                createCommentVNode(" 进度展示区域 "),
                (progressVisible.value)
                  ? (openBlock(), createElementBlock("div", _hoisted_5, [
                      createVNode(_component_el_progress, {
                        percentage: progressPercent.value,
                        status: progressStatus.value
                      }, null, 8 /* PROPS */, ["percentage", "status"]),
                      createElementVNode("p", _hoisted_6, toDisplayString(progressText.value), 1 /* TEXT */)
                    ]))
                  : createCommentVNode("v-if", true)
              ])
            ])
          ]),
          _: 1 /* STABLE */
        }),
        createCommentVNode(" 参与项目页签 "),
        createVNode(_component_el_tab_pane, {
          label: "参与项目",
          name: "projects"
        }, {
          default: withCtx(() => [
            createElementVNode("div", _hoisted_7, [
              _cache[14] || (_cache[14] = createElementVNode("div", { class: "section-header" }, [
                createElementVNode("span", { class: "header-left" }, [
                  createElementVNode("i", { class: "fas fa-project-diagram" }),
                  createElementVNode("span", { class: "header-title" }, "参与项目")
                ]),
                createElementVNode("span", { class: "header-right" }, "更多")
              ], -1 /* CACHED */)),
              createElementVNode("div", _hoisted_8, [
                createVNode(_component_el_table, {
                  data: projectList.value,
                  border: "",
                  stripe: "",
                  style: {"width":"100%"}
                }, {
                  default: withCtx(() => [
                    createVNode(_component_el_table_column, {
                      prop: "projectName",
                      label: "项目名称"
                    }),
                    createVNode(_component_el_table_column, {
                      prop: "role",
                      label: "角色"
                    }),
                    createVNode(_component_el_table_column, {
                      prop: "status",
                      label: "状态"
                    }, {
                      default: withCtx((scope) => [
                        createVNode(unref(DictTag), {
                          options: projectStatusOptions,
                          value: scope.row.status
                        }, null, 8 /* PROPS */, ["value"])
                      ]),
                      _: 1 /* STABLE */
                    }),
                    createVNode(_component_el_table_column, {
                      label: "操作",
                      width: "120"
                    }, {
                      default: withCtx((scope) => [
                        createVNode(_component_el_button, {
                          type: "text",
                          onClick: $event => (openProjectDetail(scope.row))
                        }, {
                          default: withCtx(() => [...(_cache[13] || (_cache[13] = [
                            createTextVNode("查看", -1 /* CACHED */)
                          ]))]),
                          _: 1 /* STABLE */
                        }, 8 /* PROPS */, ["onClick"])
                      ]),
                      _: 1 /* STABLE */
                    })
                  ]),
                  _: 1 /* STABLE */
                }, 8 /* PROPS */, ["data"]),
                createVNode(unref(Pagination), {
                  total: projectTotal.value,
                  page: projectQuery.pageNum,
                  limit: projectQuery.pageSize,
                  onPagination: getProjectList
                }, null, 8 /* PROPS */, ["total", "page", "limit"])
              ])
            ])
          ]),
          _: 1 /* STABLE */
        }),
        createCommentVNode(" 任务协同页签（含图表） "),
        createVNode(_component_el_tab_pane, {
          label: "任务协同",
          name: "tasks"
        }, {
          default: withCtx(() => [
            createElementVNode("div", _hoisted_9, [
              _cache[15] || (_cache[15] = createElementVNode("div", { class: "section-header" }, [
                createElementVNode("span", { class: "header-left" }, [
                  createElementVNode("i", { class: "fas fa-tasks" }),
                  createElementVNode("span", { class: "header-title" }, "任务协同")
                ]),
                createElementVNode("span", { class: "header-right" }, "更多")
              ], -1 /* CACHED */)),
              createElementVNode("div", _hoisted_10, [
                createElementVNode("div", {
                  ref_key: "taskChartRef",
                  ref: taskChartRef,
                  style: {"width":"100%","height":"300px"}
                }, null, 512 /* NEED_PATCH */),
                createVNode(_component_el_table, {
                  data: taskList.value,
                  border: "",
                  stripe: "",
                  style: {"width":"100%","margin-top":"20px"}
                }, {
                  default: withCtx(() => [
                    createVNode(_component_el_table_column, {
                      prop: "taskName",
                      label: "任务名称"
                    }),
                    createVNode(_component_el_table_column, {
                      prop: "projectName",
                      label: "所属项目"
                    }),
                    createVNode(_component_el_table_column, {
                      prop: "progress",
                      label: "进度"
                    }),
                    createVNode(_component_el_table_column, {
                      prop: "deadline",
                      label: "截止日期"
                    })
                  ]),
                  _: 1 /* STABLE */
                }, 8 /* PROPS */, ["data"]),
                createVNode(unref(Pagination), {
                  total: taskTotal.value,
                  page: taskQuery.pageNum,
                  limit: taskQuery.pageSize,
                  onPagination: getTaskList
                }, null, 8 /* PROPS */, ["total", "page", "limit"])
              ])
            ])
          ]),
          _: 1 /* STABLE */
        }),
        createCommentVNode(" 沟通协作页签 "),
        createVNode(_component_el_tab_pane, {
          label: "沟通记录",
          name: "communications"
        }, {
          default: withCtx(() => [
            createElementVNode("div", _hoisted_11, [
              _cache[16] || (_cache[16] = createElementVNode("div", { class: "section-header" }, [
                createElementVNode("span", { class: "header-left" }, [
                  createElementVNode("i", { class: "fas fa-comments" }),
                  createElementVNode("span", { class: "header-title" }, "沟通记录")
                ]),
                createElementVNode("span", { class: "header-right" }, "更多")
              ], -1 /* CACHED */)),
              createElementVNode("div", _hoisted_12, [
                createVNode(_component_el_table, {
                  data: commList.value,
                  border: "",
                  stripe: "",
                  style: {"width":"100%"}
                }, {
                  default: withCtx(() => [
                    createVNode(_component_el_table_column, {
                      prop: "title",
                      label: "标题"
                    }),
                    createVNode(_component_el_table_column, {
                      prop: "summary",
                      label: "摘要"
                    }),
                    createVNode(_component_el_table_column, {
                      prop: "category",
                      label: "类别"
                    }),
                    createVNode(_component_el_table_column, { label: "附件" }, {
                      default: withCtx((scope) => [
                        (scope.row.attachment)
                          ? (openBlock(), createElementBlock("span", _hoisted_13, "查看附件"))
                          : createCommentVNode("v-if", true)
                      ]),
                      _: 1 /* STABLE */
                    })
                  ]),
                  _: 1 /* STABLE */
                }, 8 /* PROPS */, ["data"]),
                createVNode(unref(Pagination), {
                  total: commTotal.value,
                  page: commQuery.pageNum,
                  limit: commQuery.pageSize,
                  onPagination: getCommList
                }, null, 8 /* PROPS */, ["total", "page", "limit"])
              ])
            ])
          ]),
          _: 1 /* STABLE */
        }),
        createCommentVNode(" 文档与知识库页签 "),
        createVNode(_component_el_tab_pane, {
          label: "文档与知识库",
          name: "docs"
        }, {
          default: withCtx(() => [
            createElementVNode("div", _hoisted_14, [
              _cache[17] || (_cache[17] = createElementVNode("div", { class: "section-header" }, [
                createElementVNode("span", { class: "header-left" }, [
                  createElementVNode("i", { class: "fas fa-book" }),
                  createElementVNode("span", { class: "header-title" }, "文档与知识库")
                ]),
                createElementVNode("span", { class: "header-right" }, "更多")
              ], -1 /* CACHED */)),
              createElementVNode("div", _hoisted_15, [
                createVNode(_component_el_table, {
                  data: docList.value,
                  border: "",
                  stripe: "",
                  style: {"width":"100%"}
                }, {
                  default: withCtx(() => [
                    createVNode(_component_el_table_column, {
                      prop: "title",
                      label: "标题"
                    }),
                    createVNode(_component_el_table_column, {
                      prop: "summary",
                      label: "摘要"
                    }),
                    createVNode(_component_el_table_column, {
                      prop: "category",
                      label: "类别"
                    }),
                    createVNode(_component_el_table_column, { label: "附件" }, {
                      default: withCtx((scope) => [
                        (scope.row.attachment)
                          ? (openBlock(), createElementBlock("span", _hoisted_16, "查看附件"))
                          : createCommentVNode("v-if", true)
                      ]),
                      _: 1 /* STABLE */
                    })
                  ]),
                  _: 1 /* STABLE */
                }, 8 /* PROPS */, ["data"]),
                createVNode(unref(Pagination), {
                  total: docTotal.value,
                  page: docQuery.pageNum,
                  limit: docQuery.pageSize,
                  onPagination: getDocList
                }, null, 8 /* PROPS */, ["total", "page", "limit"])
              ])
            ])
          ]),
          _: 1 /* STABLE */
        })
      ]),
      _: 1 /* STABLE */
    }, 8 /* PROPS */, ["modelValue"]),
    createCommentVNode(" 关联项目详情模态窗 "),
    createVNode(_component_el_dialog, {
      modelValue: projectDetailVisible.value,
      "onUpdate:modelValue": _cache[8] || (_cache[8] = $event => ((projectDetailVisible).value = $event)),
      title: "项目详情",
      width: "80%",
      "destroy-on-close": ""
    }, {
      default: withCtx(() => [
        (projectIframeUrl.value)
          ? (openBlock(), createElementBlock("iframe", {
              key: 0,
              src: projectIframeUrl.value,
              style: {"width":"100%","height":"500px","border":"none"},
              frameborder: "0"
            }, null, 8 /* PROPS */, _hoisted_17))
          : createCommentVNode("v-if", true)
      ]),
      _: 1 /* STABLE */
    }, 8 /* PROPS */, ["modelValue"])
  ]))
}
}

};
const Page = /*#__PURE__*/_export_sfc(_sfc_main, [['__scopeId',"data-v-075cfc77"]]);

export { Page, Page as default };
