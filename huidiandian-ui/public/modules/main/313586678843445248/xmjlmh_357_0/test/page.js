const { computed, ref, onMounted, nextTick, onUnmounted, resolveComponent, openBlock, createElementBlock, createCommentVNode, createElementVNode, createVNode, withCtx, unref, toDisplayString, createTextVNode, Fragment, renderList, normalizeStyle, createBlock  } = window.__HC_VUE__ || {};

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
const _hoisted_7 = { class: "action-buttons" };
const _hoisted_8 = { class: "block-container" };
const _hoisted_9 = { class: "block-header" };
const _hoisted_10 = { class: "header-right" };
const _hoisted_11 = { class: "charts-row" };
const _hoisted_12 = { class: "block-container half-width" };
const _hoisted_13 = { class: "block-header" };
const _hoisted_14 = { class: "header-right" };
const _hoisted_15 = { class: "block-content chart-content" };
const _hoisted_16 = { class: "block-container half-width" };
const _hoisted_17 = { class: "block-header" };
const _hoisted_18 = { class: "header-right" };
const _hoisted_19 = { class: "block-content chart-content" };
const _hoisted_20 = {
  key: 0,
  class: "notice-list-dialog"
};
const _hoisted_21 = {
  key: 1,
  class: "notice-detail"
};
const _hoisted_22 = { style: {"color":"#999","margin":"12px 0"} };
const _hoisted_23 = ["innerHTML"];
const _hoisted_24 = {
  key: 2,
  style: {"color":"red","padding":"20px","text-align":"center"}
};
const _hoisted_25 = { class: "progress-simulator" };
const _hoisted_26 = { class: "progress-message" };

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
const currentUserName = computed(() => userStore.nickName || userStore.userName || '未登录');
const userAvatar = computed(() => userStore.avatar || 'https://picsum.photos/32/32?random=2');
computed(() => userStore.id);

// 通知角标数量
const unreadNoticeCount = ref(0);

// 数据指标定义（因lc_project表不存在，保留容器但内容替换为红色提示）
const metrics = ref([
  { key: 'total', title: '项目总数', value: 0, icon: 'List', gradient: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)' },
  { key: 'ongoing', title: '进行中项目数', value: 0, icon: 'TrendCharts', gradient: 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)' },
  { key: 'pending', title: '待交付项目数', value: 0, icon: 'Clock', gradient: 'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)' },
  { key: 'risk', title: '风险项目数', value: 0, icon: 'Warning', gradient: 'linear-gradient(135deg, #fa709a 0%, #fee140 100%)' }
]);

// 图表相关
const progressChartRef = ref(null);
const riskChartRef = ref(null);
let progressChart = null;
let riskChart = null;

// 对话框相关
const dialogVisible = ref(false);
const dialogTitle = ref('');
const dialogContentType = ref(''); // 'noticeList' | 'noticeDetail' | 'default'
ref('{template_detail_page}');
const progressDialogVisible = ref(false);
const progressPercentage = ref(0);
const progressStatus = ref('');
const progressMessage = ref('');

// 通知列表相关
const noticeList = ref([]);
const noticePage = ref(1);
const noticePerPage = ref(10);
const noticeTotal = ref(0);
const currentNotice = ref({});

// 获取未读通知数量
const fetchUnreadNoticeCount = async () => {
  try {
    const res = await request({
      url: '/api/lc/data-service/get_unread_notice_count_7394',
      method: 'get',
      params: {}
    });
    if (res.code === 200) {
      unreadNoticeCount.value = res.data?.[0]?.unreadCount || 0;
    }
  } catch (error) {
    console.error('获取未读通知数量失败:', error);
  }
};

// 加载通知列表
const loadNoticeList = async () => {
  try {
    const offset = (noticePage.value - 1) * noticePerPage.value;
    const res = await request({
      url: '/api/lc/data-service/get_notice_list_page_8516',
      method: 'get',
      params: {
        page: noticePage.value,
        perPage: noticePerPage.value,
        _offset: offset,
        _limit: noticePerPage.value
      }
    });
    if (res.code === 200) {
      noticeList.value = res.data || [];
      noticeTotal.value = res.total || res.data?.length || 0;
    }
  } catch (error) {
    console.error('加载通知列表失败:', error);
  }
};

// 通知角标点击
const handleNoticeClick = () => {
  dialogTitle.value = '通知公告';
  dialogContentType.value = 'noticeList';
  noticePage.value = 1;
  loadNoticeList();
  dialogVisible.value = true;
};

// 查看通知详情
const handleViewNotice = (row) => {
  currentNotice.value = row;
  dialogTitle.value = '通知详情';
  dialogContentType.value = 'noticeDetail';
};

// 模拟耗时操作
const simulateLongOperation = (operationName, callback) => {
  progressDialogVisible.value = true;
  progressPercentage.value = 0;
  progressStatus.value = '';
  progressMessage.value = `${operationName}中...`;
  
  const interval = setInterval(() => {
    if (progressPercentage.value >= 100) {
      clearInterval(interval);
      progressStatus.value = 'success';
      progressMessage.value = `${operationName}完成！`;
      if (callback) callback();
    } else {
      progressPercentage.value += 10;
    }
  }, 200);
};

// 按钮点击处理
const handleCreateProject = () => {
  dialogTitle.value = '新建项目';
  dialogContentType.value = 'default';
  dialogVisible.value = true;
};

const handleTaskAssign = () => {
  dialogTitle.value = '任务分配';
  dialogContentType.value = 'default';
  dialogVisible.value = true;
};

const handleProgressTrack = () => {
  dialogTitle.value = '进度跟踪';
  dialogContentType.value = 'default';
  dialogVisible.value = true;
};

const handleMoreTodos = () => {
  ElMessage.warning('待办事项表不存在，请添加 lc_todo 表后再进行操作');
};

const handleMoreProgress = () => {
  simulateLongOperation('加载登录趋势详情', () => {
    ElMessage.success('加载完成');
  });
};

const handleMoreRisk = () => {
  simulateLongOperation('加载登录状态分布详情', () => {
    ElMessage.success('加载完成');
  });
};

const handleCommand = (command) => {
  if (command === 'logout') {
    ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      userStore.logOut().then(() => {
        location.href = '/index';
      });
      ElMessage.success('已退出登录');
    }).catch(() => {});
  } else if (command === 'profile') {
    dialogTitle.value = '个人中心';
    dialogContentType.value = 'default';
    dialogVisible.value = true;
  } else if (command === 'settings') {
    dialogTitle.value = '系统设置';
    dialogContentType.value = 'default';
    dialogVisible.value = true;
  }
};

// 获取登录趋势数据并初始化图表
const fetchLoginTrendAndInitChart = async () => {
  try {
    const res = await request({
      url: '/api/lc/data-service/get_login_trend_monthly_2637',
      method: 'get',
      params: {}
    });
    if (res.code === 200 && res.data && res.data.length > 0) {
      const months = res.data.map(item => item.month);
      const counts = res.data.map(item => item.loginCount);
      if (progressChartRef.value) {
        progressChart = echarts.init(progressChartRef.value);
        progressChart.setOption({
          tooltip: { trigger: 'axis' },
          xAxis: { type: 'category', data: months },
          yAxis: { type: 'value', name: '登录次数' },
          series: [{
            data: counts,
            type: 'line',
            smooth: true,
            lineStyle: { color: '#667eea', width: 3 },
            areaStyle: { opacity: 0.3, color: 'linear-gradient(180deg, #667eea 0%, #764ba2 100%)' }
          }]
        });
      }
    } else {
      // 无数据时使用默认空状态
      if (progressChartRef.value) {
        progressChart = echarts.init(progressChartRef.value);
        progressChart.setOption({
          title: { text: '暂无登录数据', left: 'center', top: 'center', textStyle: { color: '#999', fontSize: 14 } },
          xAxis: { type: 'category', data: [] },
          yAxis: { type: 'value' },
          series: []
        });
      }
    }
  } catch (error) {
    console.error('获取登录趋势失败:', error);
    if (progressChartRef.value) {
      progressChart = echarts.init(progressChartRef.value);
      progressChart.setOption({
        title: { text: '数据加载失败', left: 'center', top: 'center', textStyle: { color: '#f56c6c', fontSize: 14 } }
      });
    }
  }
};

// 获取登录状态分布数据并初始化图表
const fetchLoginStatusAndInitChart = async () => {
  try {
    const res = await request({
      url: '/api/lc/data-service/get_login_status_distribution_9045',
      method: 'get',
      params: {}
    });
    if (res.code === 200 && res.data && res.data.length > 0) {
      const chartData = res.data.map(item => ({
        value: item.countValue,
        name: item.statusName
      }));
      const colors = ['#67c23a', '#f56c6c'];
      chartData.forEach((item, index) => {
        item.itemStyle = { color: colors[index % colors.length] };
      });
      if (riskChartRef.value) {
        riskChart = echarts.init(riskChartRef.value);
        riskChart.setOption({
          tooltip: { trigger: 'item' },
          legend: { orient: 'vertical', left: 'left' },
          series: [{
            type: 'pie',
            radius: '55%',
            data: chartData,
            emphasis: { scale: true },
            label: { show: true, formatter: '{b}: {d}%' }
          }]
        });
      }
    } else {
      if (riskChartRef.value) {
        riskChart = echarts.init(riskChartRef.value);
        riskChart.setOption({
          title: { text: '暂无登录状态数据', left: 'center', top: 'center', textStyle: { color: '#999', fontSize: 14 } },
          series: []
        });
      }
    }
  } catch (error) {
    console.error('获取登录状态分布失败:', error);
    if (riskChartRef.value) {
      riskChart = echarts.init(riskChartRef.value);
      riskChart.setOption({
        title: { text: '数据加载失败', left: 'center', top: 'center', textStyle: { color: '#f56c6c', fontSize: 14 } }
      });
    }
  }
};

// 初始化所有图表
const initCharts = async () => {
  await fetchLoginTrendAndInitChart();
  await fetchLoginStatusAndInitChart();
};

// 窗口resize时重新调整图表
const handleResize = () => {
  if (progressChart) progressChart.resize();
  if (riskChart) riskChart.resize();
};

onMounted(() => {
  fetchUnreadNoticeCount();
  nextTick(() => {
    initCharts();
    window.addEventListener('resize', handleResize);
  });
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
  const _component_el_table_column = resolveComponent("el-table-column");
  const _component_el_tag = resolveComponent("el-tag");
  const _component_el_table = resolveComponent("el-table");
  const _component_el_pagination = resolveComponent("el-pagination");
  const _component_el_dialog = resolveComponent("el-dialog");
  const _component_el_progress = resolveComponent("el-progress");

  return (openBlock(), createElementBlock("div", _hoisted_1, [
    createCommentVNode(" 顶部导航栏 "),
    createElementVNode("div", _hoisted_2, [
      _cache[8] || (_cache[8] = createElementVNode("div", { class: "logo-area" }, [
        createElementVNode("img", {
          src: "https://picsum.photos/40/40?random=1",
          alt: "Logo",
          class: "logo"
        }),
        createElementVNode("span", { class: "logo-text" }, "项目管理系统1111")
      ], -1 /* CACHED */)),
      createElementVNode("div", _hoisted_3, [
        createVNode(_component_el_badge, {
          value: unreadNoticeCount.value,
          class: "notification-badge",
          onClick: handleNoticeClick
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
                  default: withCtx(() => [...(_cache[5] || (_cache[5] = [
                    createTextVNode("个人中心", -1 /* CACHED */)
                  ]))]),
                  _: 1 /* STABLE */
                }),
                createVNode(_component_el_dropdown_item, { command: "settings" }, {
                  default: withCtx(() => [...(_cache[6] || (_cache[6] = [
                    createTextVNode("系统设置", -1 /* CACHED */)
                  ]))]),
                  _: 1 /* STABLE */
                }),
                createVNode(_component_el_dropdown_item, {
                  divided: "",
                  command: "logout"
                }, {
                  default: withCtx(() => [...(_cache[7] || (_cache[7] = [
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
              createElementVNode("span", _hoisted_5, toDisplayString(currentUserName.value), 1 /* TEXT */),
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
        }, [...(_cache[9] || (_cache[9] = [
          createElementVNode("div", { style: {"color":"red","padding":"20px","text-align":"center"} }, "【111111111系统提示：相关的表 lc_project 不存在，请及时添加后再进行转换】", -1 /* CACHED */)
        ]))], 4 /* STYLE */))
      }), 128 /* KEYED_FRAGMENT */))
    ]),
    createCommentVNode(" 常用功能按钮区域 "),
    createElementVNode("div", _hoisted_7, [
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
          _cache[10] || (_cache[10] = createTextVNode(" 新建项目 ", -1 /* CACHED */))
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
          _cache[11] || (_cache[11] = createTextVNode(" 任务分配 ", -1 /* CACHED */))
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
          _cache[12] || (_cache[12] = createTextVNode(" 进度跟踪 ", -1 /* CACHED */))
        ]),
        _: 1 /* STABLE */
      })
    ]),
    createCommentVNode(" 待办事项列表 "),
    createElementVNode("div", _hoisted_8, [
      createElementVNode("div", _hoisted_9, [
        _cache[14] || (_cache[14] = createElementVNode("div", { class: "header-left" }, [
          createElementVNode("i", { class: "fas fa-tasks" }),
          createElementVNode("span", { class: "header-title" }, "待办事项")
        ], -1 /* CACHED */)),
        createElementVNode("div", _hoisted_10, [
          createVNode(_component_el_link, {
            type: "primary",
            onClick: handleMoreTodos
          }, {
            default: withCtx(() => [...(_cache[13] || (_cache[13] = [
              createTextVNode("更多", -1 /* CACHED */)
            ]))]),
            _: 1 /* STABLE */
          })
        ])
      ]),
      _cache[15] || (_cache[15] = createElementVNode("div", { class: "block-content" }, [
        createElementVNode("div", { style: {"color":"red","padding":"20px","text-align":"center"} }, "【系统提示：相关的表 lc_todo 不存在，请及时添加后再进行转换】")
      ], -1 /* CACHED */))
    ]),
    createCommentVNode(" 统计图表区域 - 两列布局 "),
    createElementVNode("div", _hoisted_11, [
      createCommentVNode(" 登录趋势图表（原项目进度趋势） "),
      createElementVNode("div", _hoisted_12, [
        createElementVNode("div", _hoisted_13, [
          _cache[17] || (_cache[17] = createElementVNode("div", { class: "header-left" }, [
            createElementVNode("i", { class: "fas fa-chart-line" }),
            createElementVNode("span", { class: "header-title" }, "登录趋势")
          ], -1 /* CACHED */)),
          createElementVNode("div", _hoisted_14, [
            createVNode(_component_el_link, {
              type: "primary",
              onClick: handleMoreProgress
            }, {
              default: withCtx(() => [...(_cache[16] || (_cache[16] = [
                createTextVNode("更多", -1 /* CACHED */)
              ]))]),
              _: 1 /* STABLE */
            })
          ])
        ]),
        createElementVNode("div", _hoisted_15, [
          createElementVNode("div", {
            ref_key: "progressChartRef",
            ref: progressChartRef,
            class: "chart-container"
          }, null, 512 /* NEED_PATCH */)
        ])
      ]),
      createCommentVNode(" 登录状态分布图表（原风险分布） "),
      createElementVNode("div", _hoisted_16, [
        createElementVNode("div", _hoisted_17, [
          _cache[19] || (_cache[19] = createElementVNode("div", { class: "header-left" }, [
            createElementVNode("i", { class: "fas fa-chart-pie" }),
            createElementVNode("span", { class: "header-title" }, "登录状态分布")
          ], -1 /* CACHED */)),
          createElementVNode("div", _hoisted_18, [
            createVNode(_component_el_link, {
              type: "primary",
              onClick: handleMoreRisk
            }, {
              default: withCtx(() => [...(_cache[18] || (_cache[18] = [
                createTextVNode("更多", -1 /* CACHED */)
              ]))]),
              _: 1 /* STABLE */
            })
          ])
        ]),
        createElementVNode("div", _hoisted_19, [
          createElementVNode("div", {
            ref_key: "riskChartRef",
            ref: riskChartRef,
            class: "chart-container"
          }, null, 512 /* NEED_PATCH */)
        ])
      ])
    ]),
    createCommentVNode(" 模态对话框 - 通用详情页面 "),
    createVNode(_component_el_dialog, {
      modelValue: dialogVisible.value,
      "onUpdate:modelValue": _cache[2] || (_cache[2] = $event => ((dialogVisible).value = $event)),
      title: dialogTitle.value,
      width: "70%",
      "destroy-on-close": ""
    }, {
      footer: withCtx(() => [
        createVNode(_component_el_button, {
          onClick: _cache[1] || (_cache[1] = $event => (dialogVisible.value = false))
        }, {
          default: withCtx(() => [...(_cache[21] || (_cache[21] = [
            createTextVNode("关闭", -1 /* CACHED */)
          ]))]),
          _: 1 /* STABLE */
        })
      ]),
      default: withCtx(() => [
        (dialogContentType.value === 'noticeList')
          ? (openBlock(), createElementBlock("div", _hoisted_20, [
              createVNode(_component_el_table, {
                data: noticeList.value,
                stripe: "",
                style: {"width":"100%"},
                "max-height": "400"
              }, {
                default: withCtx(() => [
                  createVNode(_component_el_table_column, {
                    prop: "noticeTitle",
                    label: "标题",
                    "show-overflow-tooltip": ""
                  }),
                  createVNode(_component_el_table_column, {
                    prop: "noticeType",
                    label: "类型",
                    width: "80"
                  }, {
                    default: withCtx(({ row }) => [
                      createVNode(_component_el_tag, {
                        type: row.noticeType === '1' ? 'info' : 'warning',
                        size: "small"
                      }, {
                        default: withCtx(() => [
                          createTextVNode(toDisplayString(row.noticeType === '1' ? '通知' : '公告'), 1 /* TEXT */)
                        ]),
                        _: 2 /* DYNAMIC */
                      }, 1032 /* PROPS, DYNAMIC_SLOTS */, ["type"])
                    ]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_table_column, {
                    prop: "createTime",
                    label: "发布时间",
                    width: "180"
                  }),
                  createVNode(_component_el_table_column, {
                    label: "操作",
                    width: "100"
                  }, {
                    default: withCtx(({ row }) => [
                      createVNode(_component_el_button, {
                        link: "",
                        type: "primary",
                        onClick: $event => (handleViewNotice(row))
                      }, {
                        default: withCtx(() => [...(_cache[20] || (_cache[20] = [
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
              (noticeTotal.value > 0)
                ? (openBlock(), createBlock(_component_el_pagination, {
                    key: 0,
                    style: {"margin-top":"16px","justify-content":"flex-end"},
                    "current-page": noticePage.value,
                    "onUpdate:currentPage": _cache[0] || (_cache[0] = $event => ((noticePage).value = $event)),
                    "page-size": noticePerPage.value,
                    total: noticeTotal.value,
                    layout: "prev, pager, next",
                    onCurrentChange: loadNoticeList
                  }, null, 8 /* PROPS */, ["current-page", "page-size", "total"]))
                : createCommentVNode("v-if", true)
            ]))
          : (dialogContentType.value === 'noticeDetail')
            ? (openBlock(), createElementBlock("div", _hoisted_21, [
                createElementVNode("h3", null, toDisplayString(currentNotice.value.noticeTitle), 1 /* TEXT */),
                createElementVNode("div", _hoisted_22, "发布时间：" + toDisplayString(currentNotice.value.createTime), 1 /* TEXT */),
                createElementVNode("div", {
                  innerHTML: currentNotice.value.noticeContent || '暂无内容'
                }, null, 8 /* PROPS */, _hoisted_23)
              ]))
            : (openBlock(), createElementBlock("div", _hoisted_24, " 【系统提示：相关的表 lc_project 不存在，请及时添加后再进行转换】 "))
      ]),
      _: 1 /* STABLE */
    }, 8 /* PROPS */, ["modelValue", "title"]),
    createCommentVNode(" 进度模拟对话框 "),
    createVNode(_component_el_dialog, {
      modelValue: progressDialogVisible.value,
      "onUpdate:modelValue": _cache[4] || (_cache[4] = $event => ((progressDialogVisible).value = $event)),
      title: "操作进度",
      width: "400px"
    }, {
      footer: withCtx(() => [
        createVNode(_component_el_button, {
          onClick: _cache[3] || (_cache[3] = $event => (progressDialogVisible.value = false)),
          disabled: progressPercentage.value < 100
        }, {
          default: withCtx(() => [...(_cache[22] || (_cache[22] = [
            createTextVNode("关闭", -1 /* CACHED */)
          ]))]),
          _: 1 /* STABLE */
        }, 8 /* PROPS */, ["disabled"])
      ]),
      default: withCtx(() => [
        createElementVNode("div", _hoisted_25, [
          createVNode(_component_el_progress, {
            percentage: progressPercentage.value,
            status: progressStatus.value
          }, null, 8 /* PROPS */, ["percentage", "status"]),
          createElementVNode("p", _hoisted_26, toDisplayString(progressMessage.value), 1 /* TEXT */)
        ])
      ]),
      _: 1 /* STABLE */
    }, 8 /* PROPS */, ["modelValue"])
  ]))
}
}

};
const Page = /*#__PURE__*/_export_sfc(_sfc_main, [['__scopeId',"data-v-a93eb638"]]);

export { Page, Page as default };
