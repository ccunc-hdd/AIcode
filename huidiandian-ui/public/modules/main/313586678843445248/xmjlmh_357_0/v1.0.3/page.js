const { ref, reactive, onMounted, nextTick, onUnmounted, resolveComponent, resolveDirective, openBlock, createElementBlock, createCommentVNode, createElementVNode, createVNode, withCtx, unref, toDisplayString, createTextVNode, Fragment, renderList, normalizeStyle, createBlock, resolveDynamicComponent, withDirectives  } = window.__HC_VUE__ || {};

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
const _hoisted_6 = { class: "metrics-cards" };
const _hoisted_7 = { class: "metric-content" };
const _hoisted_8 = { class: "metric-info" };
const _hoisted_9 = { class: "metric-value" };
const _hoisted_10 = { class: "metric-title" };
const _hoisted_11 = { class: "metric-icon" };
const _hoisted_12 = { class: "action-buttons" };
const _hoisted_13 = { class: "block-container" };
const _hoisted_14 = { class: "block-header" };
const _hoisted_15 = { class: "header-right" };
const _hoisted_16 = { class: "block-content" };
const _hoisted_17 = { class: "charts-row" };
const _hoisted_18 = { class: "block-container half-width" };
const _hoisted_19 = { class: "block-header" };
const _hoisted_20 = { class: "header-right" };
const _hoisted_21 = { class: "block-content chart-content" };
const _hoisted_22 = { class: "block-container half-width" };
const _hoisted_23 = { class: "block-header" };
const _hoisted_24 = { class: "header-right" };
const _hoisted_25 = { class: "block-content chart-content" };
const _hoisted_26 = ["src"];
const _hoisted_27 = { class: "progress-simulator" };
const _hoisted_28 = { class: "progress-message" };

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
const { Plus, Bell, ArrowDown, UserFilled, TrendCharts, List, DataAnalysis, Clock, Warning  } = window.ElementPlusIconsVue || {};
const echarts = window.__HC_ECHART__ || window.echarts;
const request = (window.__HC_REQUEST__ || function(){ return Promise.reject(new Error("request not injected")); });
const useUserStore = () => (window.__HC_STORES__ && window.__HC_STORES__["user"]) || { 
                    actions: {}, 
                    state: () => ({}),
                    getCategoryTree: () => Promise.resolve([]),
                    getDictAsync: () => Promise.resolve([])
                };
const userStore = useUserStore();
const userId = userStore.id;
const nickName = userStore.nickName || '张三';

// 通知公告数量
const noticeCount = ref(3);

// 数据指标定义（动态值从接口获取，静态结构保留）
const metrics = ref([
  { key: 'total', title: '项目总数', value: 0, icon: 'List', gradient: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)' },
  { key: 'ongoing', title: '进行中项目数', value: 0, icon: 'TrendCharts', gradient: 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)' },
  { key: 'pending', title: '待交付项目数', value: 0, icon: 'Clock', gradient: 'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)' },
  { key: 'risk', title: '风险项目数', value: 0, icon: 'Warning', gradient: 'linear-gradient(135deg, #fa709a 0%, #fee140 100%)' }
]);

// 待办事项数据
const todoList = ref([]);
const todoLoading = ref(false);

// 图表相关
const progressChartRef = ref(null);
const riskChartRef = ref(null);
let progressChart = null;
let riskChart = null;

// 图表加载状态
const chartLoading = reactive({
  progress: false,
  risk: false
});

// 对话框相关
const dialogVisible = ref(false);
const dialogTitle = ref('');
const templateDetailPage = ref('{template_detail_page}');
const progressDialogVisible = ref(false);
const progressPercentage = ref(0);
const progressStatus = ref('');
const progressMessage = ref('');

// 获取优先级标签类型
const getPriorityType = (priority) => {
  const map = { '高': 'danger', '中': 'warning', '低': 'info' };
  return map[priority] || 'info'
};

// ==================== 数据加载函数 ====================

// 加载指标数据
const loadMetrics = async () => {
  try {
    const res = await request({
      url: '/api/lc/data-service/pm_portal_metrics_6729',
      method: 'get',
      params: { userId: userId }
    });
    if (res.code === 200 && res.data && res.data.length > 0) {
      const data = res.data[0];
      metrics.value = metrics.value.map(m => ({
        ...m,
        value: data[m.key] || 0
      }));
    }
  } catch (error) {
    console.error('加载指标数据失败:', error);
    ElMessage.error('加载指标数据失败');
  }
};

// 加载待办事项列表
const loadTodoList = async () => {
  todoLoading.value = true;
  try {
    const res = await request({
      url: '/api/lc/data-service/pm_portal_todo_list_8193',
      method: 'get',
      params: {
        userId: userId,
        _limit: 5,
        _offset: 0
      }
    });
    if (res.code === 200) {
      todoList.value = res.data || [];
    }
  } catch (error) {
    console.error('加载待办事项失败:', error);
    ElMessage.error('加载待办事项失败');
  } finally {
    todoLoading.value = false;
  }
};

// 加载项目进度趋势数据并渲染图表
const loadProgressTrend = async () => {
  chartLoading.progress = true;
  try {
    const res = await request({
      url: '/api/lc/data-service/pm_portal_progress_trend_4512',
      method: 'get',
      params: { userId: userId }
    });
    if (res.code === 200) {
      const data = res.data || [];
      const months = data.map(item => item.month);
      const rates = data.map(item => item.rate);
      if (progressChart) {
        progressChart.setOption({
          xAxis: { data: months },
          series: [{ data: rates }]
        });
      }
    }
  } catch (error) {
    console.error('加载项目进度趋势失败:', error);
    ElMessage.error('加载项目进度趋势失败');
  } finally {
    chartLoading.progress = false;
  }
};

// 加载风险分布数据并渲染图表
const loadRiskDistribution = async () => {
  chartLoading.risk = true;
  try {
    const res = await request({
      url: '/api/lc/data-service/pm_portal_risk_distribution_7834',
      method: 'get',
      params: { userId: userId }
    });
    if (res.code === 200) {
      const data = (res.data || []).map((item, index) => {
        const colors = ['#f5576c', '#f093fb', '#4facfe', '#fa709a', '#fee140', '#764ba2'];
        return {
          ...item,
          itemStyle: { color: colors[index % colors.length] }
        }
      });
      if (riskChart) {
        riskChart.setOption({
          series: [{ data: data }]
        });
      }
    }
  } catch (error) {
    console.error('加载风险分布失败:', error);
    ElMessage.error('加载风险分布失败');
  } finally {
    chartLoading.risk = false;
  }
};

// ==================== 按钮交互处理 ====================

const handleCreateProject = () => {
  dialogTitle.value = '新建项目';
  templateDetailPage.value = '/dynamic/lc_project/form';
  dialogVisible.value = true;
};

const handleTaskAssign = () => {
  dialogTitle.value = '任务分配';
  templateDetailPage.value = '/dynamic/lc_task/form';
  dialogVisible.value = true;
};

const handleProgressTrack = () => {
  dialogTitle.value = '进度跟踪';
  templateDetailPage.value = '/dynamic/lc_project_progress/list';
  dialogVisible.value = true;
};

const handleViewTodo = (row) => {
  dialogTitle.value = `处理待办：${row.task}`;
  templateDetailPage.value = `/dynamic/lc_todo/form?id=${row.id}`;
  dialogVisible.value = true;
};

const handleMoreTodos = () => {
  dialogTitle.value = '全部待办事项';
  templateDetailPage.value = '/dynamic/lc_todo/list';
  dialogVisible.value = true;
};

const handleMoreProgress = () => {
  dialogTitle.value = '项目进度趋势详情';
  templateDetailPage.value = '/dynamic/lc_project_progress/list';
  dialogVisible.value = true;
};

const handleMoreRisk = () => {
  dialogTitle.value = '风险分布详情';
  templateDetailPage.value = '/dynamic/lc_project_risk/list';
  dialogVisible.value = true;
};

const handleCommand = (command) => {
  if (command === 'logout') {
    ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(async () => {
      try {
        // 调用登出接口
        await request({
          url: '/api/logout',
          method: 'post'
        });
      } catch (error) {
        console.error('登出请求失败:', error);
      } finally {
        // 清除本地存储并跳转登录页
        userStore.logOut().then(() => {
          location.href = '/index';
        });
      }
    }).catch(() => {});
  } else if (command === 'profile') {
    dialogTitle.value = '个人中心';
    templateDetailPage.value = '/dynamic/sys_user/profile';
    dialogVisible.value = true;
  } else if (command === 'settings') {
    dialogTitle.value = '系统设置';
    templateDetailPage.value = '/dynamic/sys_config/form';
    dialogVisible.value = true;
  }
};

// ==================== 图表初始化 ====================

const initCharts = () => {
  if (progressChartRef.value) {
    progressChart = echarts.init(progressChartRef.value);
    progressChart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: [] },
      yAxis: { type: 'value', name: '完成率(%)' },
      series: [{
        data: [],
        type: 'line',
        smooth: true,
        lineStyle: { color: '#667eea', width: 3 },
        areaStyle: { opacity: 0.3, color: 'linear-gradient(180deg, #667eea 0%, #764ba2 100%)' }
      }]
    });
  }
  
  if (riskChartRef.value) {
    riskChart = echarts.init(riskChartRef.value);
    riskChart.setOption({
      tooltip: { trigger: 'item' },
      legend: { orient: 'vertical', left: 'left' },
      series: [{
        type: 'pie',
        radius: '55%',
        data: [],
        emphasis: { scale: true },
        label: { show: true, formatter: '{b}: {d}%' }
      }]
    });
  }
};

// 窗口resize时重新调整图表
const handleResize = () => {
  if (progressChart) progressChart.resize();
  if (riskChart) riskChart.resize();
};

// 页面加载入口
const loadAllData = async () => {
  await Promise.all([
    loadMetrics(),
    loadTodoList()
  ]);
  // 图表初始化后立即加载数据
  await loadProgressTrend();
  await loadRiskDistribution();
};

onMounted(async () => {
  await nextTick();
  initCharts();
  window.addEventListener('resize', handleResize);
  // 加载所有动态数据
  await loadAllData();
});

onUnmounted(() => {
  window.removeEventListener('resize', handleResize);
  if (progressChart) progressChart.dispose();
  if (riskChart) riskChart.dispose();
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
  const _component_el_tag = resolveComponent("el-tag");
  const _component_el_table_column = resolveComponent("el-table-column");
  const _component_el_table = resolveComponent("el-table");
  const _component_el_dialog = resolveComponent("el-dialog");
  const _component_el_progress = resolveComponent("el-progress");
  const _directive_loading = resolveDirective("loading");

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
          value: noticeCount.value,
          class: "notification-badge"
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
        }, 8 /* PROPS */, ["value"]),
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
                src: "https://picsum.photos/32/32?random=2"
              }),
              createElementVNode("span", _hoisted_5, toDisplayString(unref(nickName)), 1 /* TEXT */),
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
    createElementVNode("div", _hoisted_6, [
      (openBlock(true), createElementBlock(Fragment, null, renderList(metrics.value, (metric) => {
        return (openBlock(), createElementBlock("div", {
          class: "metric-card",
          key: metric.key,
          style: normalizeStyle({ background: metric.gradient })
        }, [
          createElementVNode("div", _hoisted_7, [
            createElementVNode("div", _hoisted_8, [
              createElementVNode("div", _hoisted_9, toDisplayString(metric.value), 1 /* TEXT */),
              createElementVNode("div", _hoisted_10, toDisplayString(metric.title), 1 /* TEXT */)
            ]),
            createElementVNode("div", _hoisted_11, [
              createVNode(_component_el_icon, { size: 32 }, {
                default: withCtx(() => [
                  (openBlock(), createBlock(resolveDynamicComponent(metric.icon)))
                ]),
                _: 2 /* DYNAMIC */
              }, 1024 /* DYNAMIC_SLOTS */)
            ])
          ])
        ], 4 /* STYLE */))
      }), 128 /* KEYED_FRAGMENT */))
    ]),
    createCommentVNode(" 常用功能按钮区域 "),
    createElementVNode("div", _hoisted_12, [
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
    createElementVNode("div", _hoisted_13, [
      createElementVNode("div", _hoisted_14, [
        _cache[12] || (_cache[12] = createElementVNode("div", { class: "header-left" }, [
          createElementVNode("i", { class: "fas fa-tasks" }),
          createElementVNode("span", { class: "header-title" }, "待办事项")
        ], -1 /* CACHED */)),
        createElementVNode("div", _hoisted_15, [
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
      createElementVNode("div", _hoisted_16, [
        withDirectives((openBlock(), createBlock(_component_el_table, {
          data: todoList.value,
          stripe: "",
          style: {"width":"100%"}
        }, {
          default: withCtx(() => [
            createVNode(_component_el_table_column, {
              prop: "priority",
              label: "优先级",
              width: "100"
            }, {
              default: withCtx(({ row }) => [
                createVNode(_component_el_tag, {
                  type: getPriorityType(row.priority),
                  size: "small"
                }, {
                  default: withCtx(() => [
                    createTextVNode(toDisplayString(row.priority), 1 /* TEXT */)
                  ]),
                  _: 2 /* DYNAMIC */
                }, 1032 /* PROPS, DYNAMIC_SLOTS */, ["type"])
              ]),
              _: 1 /* STABLE */
            }),
            createVNode(_component_el_table_column, {
              prop: "task",
              label: "任务名称"
            }),
            createVNode(_component_el_table_column, {
              prop: "deadline",
              label: "截止日期",
              width: "120"
            }),
            createVNode(_component_el_table_column, {
              label: "操作",
              width: "120"
            }, {
              default: withCtx(({ row }) => [
                createVNode(_component_el_button, {
                  link: "",
                  type: "primary",
                  onClick: $event => (handleViewTodo(row))
                }, {
                  default: withCtx(() => [...(_cache[13] || (_cache[13] = [
                    createTextVNode("处理", -1 /* CACHED */)
                  ]))]),
                  _: 1 /* STABLE */
                }, 8 /* PROPS */, ["onClick"])
              ]),
              _: 1 /* STABLE */
            })
          ]),
          _: 1 /* STABLE */
        }, 8 /* PROPS */, ["data"])), [
          [_directive_loading, todoLoading.value]
        ])
      ])
    ]),
    createCommentVNode(" 统计图表区域 - 两列布局 "),
    createElementVNode("div", _hoisted_17, [
      createCommentVNode(" 项目进度趋势图表 "),
      createElementVNode("div", _hoisted_18, [
        createElementVNode("div", _hoisted_19, [
          _cache[15] || (_cache[15] = createElementVNode("div", { class: "header-left" }, [
            createElementVNode("i", { class: "fas fa-chart-line" }),
            createElementVNode("span", { class: "header-title" }, "项目进度趋势")
          ], -1 /* CACHED */)),
          createElementVNode("div", _hoisted_20, [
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
        createElementVNode("div", _hoisted_21, [
          withDirectives(createElementVNode("div", {
            ref_key: "progressChartRef",
            ref: progressChartRef,
            class: "chart-container"
          }, null, 512 /* NEED_PATCH */), [
            [_directive_loading, chartLoading.progress]
          ])
        ])
      ]),
      createCommentVNode(" 风险分布图表 "),
      createElementVNode("div", _hoisted_22, [
        createElementVNode("div", _hoisted_23, [
          _cache[17] || (_cache[17] = createElementVNode("div", { class: "header-left" }, [
            createElementVNode("i", { class: "fas fa-chart-pie" }),
            createElementVNode("span", { class: "header-title" }, "风险分布")
          ], -1 /* CACHED */)),
          createElementVNode("div", _hoisted_24, [
            createVNode(_component_el_link, {
              type: "primary",
              onClick: handleMoreRisk
            }, {
              default: withCtx(() => [...(_cache[16] || (_cache[16] = [
                createTextVNode("更多", -1 /* CACHED */)
              ]))]),
              _: 1 /* STABLE */
            })
          ])
        ]),
        createElementVNode("div", _hoisted_25, [
          withDirectives(createElementVNode("div", {
            ref_key: "riskChartRef",
            ref: riskChartRef,
            class: "chart-container"
          }, null, 512 /* NEED_PATCH */), [
            [_directive_loading, chartLoading.risk]
          ])
        ])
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
          default: withCtx(() => [...(_cache[18] || (_cache[18] = [
            createTextVNode("关闭", -1 /* CACHED */)
          ]))]),
          _: 1 /* STABLE */
        })
      ]),
      default: withCtx(() => [
        createElementVNode("iframe", {
          src: templateDetailPage.value,
          class: "dialog-iframe",
          frameborder: "0"
        }, null, 8 /* PROPS */, _hoisted_26)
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
          default: withCtx(() => [...(_cache[19] || (_cache[19] = [
            createTextVNode("关闭", -1 /* CACHED */)
          ]))]),
          _: 1 /* STABLE */
        }, 8 /* PROPS */, ["disabled"])
      ]),
      default: withCtx(() => [
        createElementVNode("div", _hoisted_27, [
          createVNode(_component_el_progress, {
            percentage: progressPercentage.value,
            status: progressStatus.value
          }, null, 8 /* PROPS */, ["percentage", "status"]),
          createElementVNode("p", _hoisted_28, toDisplayString(progressMessage.value), 1 /* TEXT */)
        ])
      ]),
      _: 1 /* STABLE */
    }, 8 /* PROPS */, ["modelValue"])
  ]))
}
}

};
const Page = /*#__PURE__*/_export_sfc(_sfc_main, [['__scopeId',"data-v-8d1a3e29"]]);

export { Page, Page as default };
