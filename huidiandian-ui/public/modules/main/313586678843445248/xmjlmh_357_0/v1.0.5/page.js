const { ref, onMounted, onUnmounted, resolveComponent, openBlock, createElementBlock, createCommentVNode, createElementVNode, createVNode, withCtx, unref, toDisplayString, createTextVNode  } = window.__HC_VUE__ || {};

const _export_sfc = (sfc, props) => {
  const target = sfc.__vccOpts || sfc;
  for (const [key, val] of props) {
    target[key] = val;
  }
  return target;
};

const _hoisted_1 = { class: "project-manager-portal" };
const _hoisted_2 = { class: "top-navbar" };
const _hoisted_3 = { class: "user-area" };
const _hoisted_4 = { class: "user-info" };
const _hoisted_5 = { class: "username" };
const _hoisted_6 = { class: "action-buttons" };
const _hoisted_7 = { class: "block-container" };
const _hoisted_8 = { class: "block-header" };
const _hoisted_9 = { class: "header-right" };
const _hoisted_10 = { class: "charts-row" };
const _hoisted_11 = { class: "block-container half-width" };
const _hoisted_12 = { class: "block-header" };
const _hoisted_13 = { class: "header-right" };
const _hoisted_14 = { class: "block-container half-width" };
const _hoisted_15 = { class: "block-header" };
const _hoisted_16 = { class: "header-right" };
const _hoisted_17 = { class: "progress-simulator" };
const _hoisted_18 = { class: "progress-message" };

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

const { ElMessage, ElMessageBox  } = window.ElementPlus || {};
const { Plus, Bell, ArrowDown, UserFilled, TrendCharts  } = window.ElementPlusIconsVue || {};
const useUserStore = () => (window.__HC_STORES__ && window.__HC_STORES__["user"]) || { 
                    actions: {}, 
                    state: () => ({}),
                    getCategoryTree: () => Promise.resolve([]),
                    getDictAsync: () => Promise.resolve([])
                };
const request = (window.__HC_REQUEST__ || function(){ return Promise.reject(new Error("request not injected")); });

const userStore = useUserStore();

// 用户信息
const userName = ref(userStore.nickName || '用户');
const userAvatar = ref(userStore.avatar || 'https://picsum.photos/32/32?random=2');

// 通知公告未读数量
const unreadNoticeCount = ref(0);

// 对话框相关
const dialogVisible = ref(false);
const dialogTitle = ref('');
const progressDialogVisible = ref(false);
const progressPercentage = ref(0);
const progressStatus = ref('');
const progressMessage = ref('');

// 获取未读通知公告数量
const fetchUnreadNoticeCount = async () => {
  try {
    const res = await request({
      url: '/system/notice/list',
      method: 'get',
      params: { page: 1, perPage: 1 }
    });
    if (res.code === 200) {
      // 使用 total 或 rows.length 作为未读数量（此处假设所有状态正常的公告均为未读）
      unreadNoticeCount.value = res.total || res.rows?.length || 0;
    }
  } catch (error) {
    console.error('获取通知公告失败:', error);
  }
};

// 按钮点击处理 - 因无对应业务表，给出提示
const handleCreateProject = () => {
  ElMessage.warning('相关业务表不存在，无法新建项目。请添加对应的业务表后重试。');
};

const handleTaskAssign = () => {
  ElMessage.warning('相关业务表不存在，无法进行任务分配。请添加对应的业务表后重试。');
};

const handleProgressTrack = () => {
  ElMessage.warning('相关业务表不存在，无法进行进度跟踪。请添加对应的业务表后重试。');
};

const handleMoreTodos = () => {
  ElMessage.warning('相关业务表不存在，无法加载更多待办事项。请添加对应的业务表后重试。');
};

const handleMoreProgress = () => {
  ElMessage.warning('相关业务表不存在，无法加载项目进度趋势详情。请添加对应的业务表后重试。');
};

const handleMoreRisk = () => {
  ElMessage.warning('相关业务表不存在，无法加载风险分布详情。请添加对应的业务表后重试。');
};

const handleCommand = (command) => {
  if (command === 'logout') {
    ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      // 调用退出登录接口
      userStore.logOut().then(() => {
        ElMessage.success('已退出登录');
      }).catch(() => {
        ElMessage.success('已退出登录');
      });
    }).catch(() => {});
  } else if (command === 'profile') {
    dialogTitle.value = '个人中心';
    dialogVisible.value = true;
  } else if (command === 'settings') {
    dialogTitle.value = '系统设置';
    dialogVisible.value = true;
  }
};

// 窗口resize时重新调整图表（保留以防后续添加图表）
const handleResize = () => {
  // 图表已移除，暂无操作
};

onMounted(() => {
  fetchUnreadNoticeCount();
  window.addEventListener('resize', handleResize);
});

onUnmounted(() => {
  window.removeEventListener('resize', handleResize);
});

return (_ctx, _cache) => {
  const _component_el_icon = resolveComponent("el-icon");
  const _component_el_badge = resolveComponent("el-badge");
  const _component_el_avatar = resolveComponent("el-avatar");
  const _component_el_dropdown_item = resolveComponent("el-dropdown-item");
  const _component_el_dropdown_menu = resolveComponent("el-dropdown-menu");
  const _component_el_dropdown = resolveComponent("el-dropdown");
  const _component_el_button = resolveComponent("el-button");
  const _component_el_link = resolveComponent("el-link");
  const _component_el_dialog = resolveComponent("el-dialog");
  const _component_el_progress = resolveComponent("el-progress");

  return (openBlock(), createElementBlock("div", _hoisted_1, [
    createCommentVNode(" 顶部导航栏 "),
    createElementVNode("div", _hoisted_2, [
      _cache[7] || (_cache[7] = createElementVNode("div", { class: "logo-area" }, [
        createElementVNode("img", {
          src: "https://picsum.photos/40/40?random=1",
          alt: "Logo",
          class: "logo"
        }),
        createElementVNode("span", { class: "logo-text" }, "项目管理系统")
      ], -1 /* CACHED */)),
      createElementVNode("div", _hoisted_3, [
        createVNode(_component_el_badge, {
          value: unreadNoticeCount.value,
          class: "notification-badge",
          hidden: unreadNoticeCount.value === 0
        }, {
          default: withCtx(() => [
            createVNode(_component_el_icon, { size: 20 }, {
              default: withCtx(() => [
                createVNode(unref(Bell))
              ]),
              _: 1 /* STABLE */
            })
          ]),
          _: 1 /* STABLE */
        }, 8 /* PROPS */, ["value", "hidden"]),
        createVNode(_component_el_dropdown, { onCommand: handleCommand }, {
          dropdown: withCtx(() => [
            createVNode(_component_el_dropdown_menu, null, {
              default: withCtx(() => [
                createVNode(_component_el_dropdown_item, { command: "profile" }, {
                  default: withCtx(() => [...(_cache[4] || (_cache[4] = [
                    createTextVNode("个人中心", -1 /* CACHED */)
                  ]))]),
                  _: 1 /* STABLE */
                }),
                createVNode(_component_el_dropdown_item, { command: "settings" }, {
                  default: withCtx(() => [...(_cache[5] || (_cache[5] = [
                    createTextVNode("系统设置", -1 /* CACHED */)
                  ]))]),
                  _: 1 /* STABLE */
                }),
                createVNode(_component_el_dropdown_item, {
                  divided: "",
                  command: "logout"
                }, {
                  default: withCtx(() => [...(_cache[6] || (_cache[6] = [
                    createTextVNode("退出登录", -1 /* CACHED */)
                  ]))]),
                  _: 1 /* STABLE */
                })
              ]),
              _: 1 /* STABLE */
            })
          ]),
          default: withCtx(() => [
            createElementVNode("div", _hoisted_4, [
              createVNode(_component_el_avatar, {
                size: 32,
                src: userAvatar.value
              }, null, 8 /* PROPS */, ["src"]),
              createElementVNode("span", _hoisted_5, toDisplayString(userName.value), 1 /* TEXT */),
              createVNode(_component_el_icon, null, {
                default: withCtx(() => [
                  createVNode(unref(ArrowDown))
                ]),
                _: 1 /* STABLE */
              })
            ])
          ]),
          _: 1 /* STABLE */
        })
      ])
    ]),
    createCommentVNode(" 数据指标卡片区域 - 一行显示4个 "),
    _cache[23] || (_cache[23] = createElementVNode("div", { class: "metrics-cards" }, [
      createElementVNode("div", { style: {"color":"red","padding":"20px","text-align":"center","width":"100%"} }, "【系统提示：相关的表不存在，请及时添加后再进行转换】")
    ], -1 /* CACHED */)),
    createCommentVNode(" 常用功能按钮区域 "),
    createElementVNode("div", _hoisted_6, [
      createVNode(_component_el_button, {
        type: "primary",
        onClick: handleCreateProject
      }, {
        default: withCtx(() => [
          createVNode(_component_el_icon, null, {
            default: withCtx(() => [
              createVNode(unref(Plus))
            ]),
            _: 1 /* STABLE */
          }),
          _cache[8] || (_cache[8] = createTextVNode(" 新建项目 ", -1 /* CACHED */))
        ]),
        _: 1 /* STABLE */
      }),
      createVNode(_component_el_button, {
        type: "success",
        onClick: handleTaskAssign
      }, {
        default: withCtx(() => [
          createVNode(_component_el_icon, null, {
            default: withCtx(() => [
              createVNode(unref(UserFilled))
            ]),
            _: 1 /* STABLE */
          }),
          _cache[9] || (_cache[9] = createTextVNode(" 任务分配 ", -1 /* CACHED */))
        ]),
        _: 1 /* STABLE */
      }),
      createVNode(_component_el_button, {
        type: "warning",
        onClick: handleProgressTrack
      }, {
        default: withCtx(() => [
          createVNode(_component_el_icon, null, {
            default: withCtx(() => [
              createVNode(unref(TrendCharts))
            ]),
            _: 1 /* STABLE */
          }),
          _cache[10] || (_cache[10] = createTextVNode(" 进度跟踪 ", -1 /* CACHED */))
        ]),
        _: 1 /* STABLE */
      })
    ]),
    createCommentVNode(" 待办事项列表 "),
    createElementVNode("div", _hoisted_7, [
      createElementVNode("div", _hoisted_8, [
        _cache[12] || (_cache[12] = createElementVNode("div", { class: "header-left" }, [
          createElementVNode("i", { class: "fas fa-tasks" }),
          createElementVNode("span", { class: "header-title" }, "待办事项")
        ], -1 /* CACHED */)),
        createElementVNode("div", _hoisted_9, [
          createVNode(_component_el_link, {
            type: "primary",
            onClick: handleMoreTodos
          }, {
            default: withCtx(() => [...(_cache[11] || (_cache[11] = [
              createTextVNode("更多", -1 /* CACHED */)
            ]))]),
            _: 1 /* STABLE */
          })
        ])
      ]),
      _cache[13] || (_cache[13] = createElementVNode("div", { class: "block-content" }, [
        createElementVNode("div", { style: {"color":"red","padding":"20px","text-align":"center"} }, "【系统提示：相关的表不存在，请及时添加后再进行转换】")
      ], -1 /* CACHED */))
    ]),
    createCommentVNode(" 统计图表区域 - 两列布局 "),
    createElementVNode("div", _hoisted_10, [
      createCommentVNode(" 项目进度趋势图表 "),
      createElementVNode("div", _hoisted_11, [
        createElementVNode("div", _hoisted_12, [
          _cache[15] || (_cache[15] = createElementVNode("div", { class: "header-left" }, [
            createElementVNode("i", { class: "fas fa-chart-line" }),
            createElementVNode("span", { class: "header-title" }, "项目进度趋势")
          ], -1 /* CACHED */)),
          createElementVNode("div", _hoisted_13, [
            createVNode(_component_el_link, {
              type: "primary",
              onClick: handleMoreProgress
            }, {
              default: withCtx(() => [...(_cache[14] || (_cache[14] = [
                createTextVNode("更多", -1 /* CACHED */)
              ]))]),
              _: 1 /* STABLE */
            })
          ])
        ]),
        _cache[16] || (_cache[16] = createElementVNode("div", { class: "block-content chart-content" }, [
          createElementVNode("div", { style: {"color":"red","padding":"20px","text-align":"center"} }, "【系统提示：相关的表不存在，请及时添加后再进行转换】")
        ], -1 /* CACHED */))
      ]),
      createCommentVNode(" 风险分布图表 "),
      createElementVNode("div", _hoisted_14, [
        createElementVNode("div", _hoisted_15, [
          _cache[18] || (_cache[18] = createElementVNode("div", { class: "header-left" }, [
            createElementVNode("i", { class: "fas fa-chart-pie" }),
            createElementVNode("span", { class: "header-title" }, "风险分布")
          ], -1 /* CACHED */)),
          createElementVNode("div", _hoisted_16, [
            createVNode(_component_el_link, {
              type: "primary",
              onClick: handleMoreRisk
            }, {
              default: withCtx(() => [...(_cache[17] || (_cache[17] = [
                createTextVNode("更多", -1 /* CACHED */)
              ]))]),
              _: 1 /* STABLE */
            })
          ])
        ]),
        _cache[19] || (_cache[19] = createElementVNode("div", { class: "block-content chart-content" }, [
          createElementVNode("div", { style: {"color":"red","padding":"20px","text-align":"center"} }, "【系统提示：相关的表不存在，请及时添加后再进行转换】")
        ], -1 /* CACHED */))
      ])
    ]),
    createCommentVNode(" 模态对话框 - 通用详情页面 "),
    createVNode(_component_el_dialog, {
      modelValue: dialogVisible.value,
      "onUpdate:modelValue": _cache[1] || (_cache[1] = $event => ((dialogVisible).value = $event)),
      title: dialogTitle.value,
      width: "70%",
      "destroy-on-close": ""
    }, {
      footer: withCtx(() => [
        createVNode(_component_el_button, {
          onClick: _cache[0] || (_cache[0] = $event => (dialogVisible.value = false))
        }, {
          default: withCtx(() => [...(_cache[20] || (_cache[20] = [
            createTextVNode("关闭", -1 /* CACHED */)
          ]))]),
          _: 1 /* STABLE */
        })
      ]),
      default: withCtx(() => [
        _cache[21] || (_cache[21] = createElementVNode("div", { style: {"color":"red","padding":"20px","text-align":"center"} }, "【系统提示：相关的表不存在，请及时添加后再进行转换】", -1 /* CACHED */))
      ]),
      _: 1 /* STABLE */
    }, 8 /* PROPS */, ["modelValue", "title"]),
    createCommentVNode(" 进度模拟对话框 "),
    createVNode(_component_el_dialog, {
      modelValue: progressDialogVisible.value,
      "onUpdate:modelValue": _cache[3] || (_cache[3] = $event => ((progressDialogVisible).value = $event)),
      title: "操作进度",
      width: "400px"
    }, {
      footer: withCtx(() => [
        createVNode(_component_el_button, {
          onClick: _cache[2] || (_cache[2] = $event => (progressDialogVisible.value = false)),
          disabled: progressPercentage.value < 100
        }, {
          default: withCtx(() => [...(_cache[22] || (_cache[22] = [
            createTextVNode("关闭", -1 /* CACHED */)
          ]))]),
          _: 1 /* STABLE */
        }, 8 /* PROPS */, ["disabled"])
      ]),
      default: withCtx(() => [
        createElementVNode("div", _hoisted_17, [
          createVNode(_component_el_progress, {
            percentage: progressPercentage.value,
            status: progressStatus.value
          }, null, 8 /* PROPS */, ["percentage", "status"]),
          createElementVNode("p", _hoisted_18, toDisplayString(progressMessage.value), 1 /* TEXT */)
        ])
      ]),
      _: 1 /* STABLE */
    }, 8 /* PROPS */, ["modelValue"])
  ]))
}
}

};
const Page = /*#__PURE__*/_export_sfc(_sfc_main, [['__scopeId',"data-v-5e71041d"]]);

export { Page, Page as default };
