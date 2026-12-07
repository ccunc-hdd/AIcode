const { onMounted, ref, watch, nextTick, resolveComponent, openBlock, createElementBlock, createCommentVNode, createElementVNode, createVNode, withCtx, unref, Fragment, renderList, createBlock, normalizeStyle, toDisplayString, resolveDynamicComponent, createTextVNode  } = window.__HC_VUE__ || {};
const { useRoute, useRouter  } = window.__HC_VUE_ROUTER__ || {};

const _export_sfc = (sfc, props) => {
  const target = sfc.__vccOpts || sfc;
  for (const [key, val] of props) {
    target[key] = val;
  }
  return target;
};

const _hoisted_1 = { class: "sales-portal" };
const _hoisted_2 = { class: "top-nav" };
const _hoisted_3 = { class: "user-section" };
const _hoisted_4 = { class: "main-content" };
const _hoisted_5 = {
  class: "left-content",
  style: {"scrollbar-width":"thin"}
};
const _hoisted_6 = { class: "card-info" };
const _hoisted_7 = { class: "card-value" };
const _hoisted_8 = { class: "card-title" };
const _hoisted_9 = { class: "card-icon" };
const _hoisted_10 = {
  class: "todo-table-wrapper",
  style: {"scrollbar-width":"thin"}
};
const _hoisted_11 = { class: "right-sidebar" };
const _hoisted_12 = ["src"];
const _hoisted_13 = {
  key: 0,
  class: "todo-detail"
};
const _hoisted_14 = {
  key: 0,
  class: "attachments"
};
const _hoisted_15 = { class: "progress-content" };
const _hoisted_16 = {
  key: 0,
  style: {"margin-top":"15px","color":"#67c23a","text-align":"center"}
};
const _hoisted_17 = {
  key: 1,
  style: {"margin-top":"15px","color":"#f56c6c","text-align":"center"}
};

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
const { Bell, Avatar, Plus, TrendCharts, Tickets, Download,
  Document, DataLine, Trophy, Money
 } = window.ElementPlusIconsVue || {};
const ImagePreview = window.ImagePreview || (window.__HC_VUE__ ? window.__HC_VUE__.resolveComponent("ImagePreview") : "ImagePreview");
const route = useRoute();
useRouter();

// 页面 title / meta
onMounted(() => {
  document.title = '销售代表门户 - 惠点点智能开发平台';
  const keywordsMeta = document.querySelector('meta[name="keywords"]');
  const descriptionMeta = document.querySelector('meta[name="description"]');
  if (keywordsMeta) {
    keywordsMeta.setAttribute('content', '销售线索,商机,合同,销售代表门户,惠点点');
  } else {
    const meta = document.createElement('meta');
    meta.name = 'keywords';
    meta.content = '销售线索,商机,合同,销售代表门户,惠点点';
    document.head.appendChild(meta);
  }
  if (descriptionMeta) {
    descriptionMeta.setAttribute('content', '销售代表工作门户，提供销售线索、商机、合同管理和业绩分析');
  } else {
    const meta = document.createElement('meta');
    meta.name = 'description';
    meta.content = '销售代表工作门户，提供销售线索、商机、合同管理和业绩分析';
    document.head.appendChild(meta);
  }
});

// 数据指标
const indicators = ref([
  {
    title: '销售线索数',
    value: 125,
    icon: Document,
    bg: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)'
  },
  {
    title: '商机数',
    value: 48,
    icon: TrendCharts,
    bg: 'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)'
  },
  {
    title: '合同数',
    value: 23,
    icon: Tickets,
    bg: 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)'
  },
  {
    title: '销售额',
    value: '¥1,250,000',
    icon: Money,
    bg: 'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)'
  }
]);

// 待办列表模拟数据
const todoList = ref([
  { date: '2026-05-21', content: '与客户张总确认合同细节', status: '待处理', statusType: 'warning' },
  { date: '2026-05-20', content: '跟进商机“智慧园区项目”', status: '处理中', statusType: 'primary' },
  { date: '2026-05-19', content: '整理销售线索“新能源企业A”', status: '已完成', statusType: 'success' },
  { date: '2026-05-18', content: '提交月度销售报告', status: '已完成', statusType: 'success' },
  { date: '2026-05-17', content: '拜访客户李经理', status: '已完成', statusType: 'success' },
  { date: '2026-05-16', content: '审核新合同条款', status: '处理中', statusType: 'primary' },
  { date: '2026-05-15', content: '录入销售线索“智能硬件B”', status: '已完成', statusType: 'success' },
  { date: '2026-05-14', content: '协调技术团队支撑商机', status: '待处理', statusType: 'warning' },
  { date: '2026-05-13', content: '电话回访客户王先生', status: '已完成', statusType: 'success' },
  { date: '2026-05-12', content: '更新商机阶段信息', status: '已完成', statusType: 'success' }
]);

// 待办详情查看
const todoDetailVisible = ref(false);
const currentTodo = ref(null);

const openTodoDetail = (row) => {
  // 模拟附件数据
  const todoWithAttachment = {
    ...row,
    hasAttachment: row.date >= '2026-05-20' ? true : false,
    imageUrl: 'https://fuss10.elemecdn.com/e/5d/4a731a90594a4af544c0c25941171jpeg.jpeg'
  };
  currentTodo.value = todoWithAttachment;
  todoDetailVisible.value = true;
};

// 图表相关
const activeChartTab = ref('trend');
const trendChartRef = ref(null);
const distChartRef = ref(null);
let trendChartInstance = null;
let distChartInstance = null;

const initTrendChart = () => {
  if (!trendChartRef.value) return;
  if (trendChartInstance) trendChartInstance.dispose();
  trendChartInstance = echarts.init(trendChartRef.value);
  const option = {
    tooltip: { trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: ['1月', '2月', '3月', '4月', '5月', '6月'] },
    yAxis: { type: 'value' },
    series: [
      {
        name: '销售额',
        type: 'line',
        data: [120, 200, 150, 80, 270, 300],
        smooth: true,
        areaStyle: { opacity: 0.3 }
      }
    ]
  };
  trendChartInstance.setOption(option);
};

const initDistChart = () => {
  if (!distChartRef.value) return;
  if (distChartInstance) distChartInstance.dispose();
  distChartInstance = echarts.init(distChartRef.value);
  const option = {
    tooltip: { trigger: 'item' },
    legend: { orient: 'vertical', left: 'left' },
    series: [
      {
        name: '客户分布',
        type: 'pie',
        radius: '50%',
        data: [
          { value: 35, name: '华东' },
          { value: 28, name: '华南' },
          { value: 20, name: '华北' },
          { value: 12, name: '西南' },
          { value: 5, name: '其他' }
        ],
        emphasis: {
          itemStyle: { shadowBlur: 10, shadowOffsetX: 0, shadowColor: 'rgba(0, 0, 0, 0.5)' }
        }
      }
    ]
  };
  distChartInstance.setOption(option);
};

const handleTabClick = () => {
  nextTick(() => {
    if (activeChartTab.value === 'trend') {
      initTrendChart();
    } else {
      initDistChart();
    }
  });
};

// 初始化图表（首次加载）
watch(activeChartTab, (val) => {
  nextTick(() => {
    if (val === 'trend' && trendChartRef.value) {
      initTrendChart();
    } else if (val === 'dist' && distChartRef.value) {
      initDistChart();
    }
  });
}, { immediate: true });

// 窗口大小变化自适应
window.addEventListener('resize', () => {
  trendChartInstance?.resize();
  distChartInstance?.resize();
});

// 构建表单路径
const getFormPath = (tableName) => {
  const path = `/dynamic/${tableName}/form`;
  const appId = sessionStorage.getItem('App-Id');
  if (appId) {
    const routePrefix = route.path.split('/')[1] || 'main';
    return `/${routePrefix}/${appId}${path}`;
  }
  return `/main${path}`;
};

// 右侧功能按钮：打开详情模态窗口（iframe + noLayout）
const detailDialogVisible = ref(false);
const detailDialogTitle = ref('');
const detailIframeSrc = ref('');

const openDetail = (tableName) => {
  const basePath = getFormPath(tableName);
  detailIframeSrc.value = `${basePath}?noLayout=1`;
  switch (tableName) {
    case 'sales_lead': detailDialogTitle.value = '新增销售线索'; break;
    case 'business_opportunity': detailDialogTitle.value = '跟进商机'; break;
    case 'contract': detailDialogTitle.value = '签订合同'; break;
    default: detailDialogTitle.value = '详情';
  }
  detailDialogVisible.value = true;
};

// 耗时操作模拟：生成报表
const progressDialogVisible = ref(false);
const progressPercent = ref(0);
const progressStatus = ref('');

const startExport = () => {
  progressDialogVisible.value = true;
  progressPercent.value = 0;
  progressStatus.value = '';
  let timer = setInterval(() => {
    if (progressPercent.value >= 100) {
      progressPercent.value = 100;
      progressStatus.value = 'success';
      clearInterval(timer);
    } else {
      progressPercent.value += Math.floor(Math.random() * 10) + 5;
      if (progressPercent.value > 100) progressPercent.value = 100;
    }
  }, 300);
};

const downloadReport = () => {
  // 模拟下载
  alert('报表已下载（模拟）');
  progressDialogVisible.value = false;
};

return (_ctx, _cache) => {
  const _component_el_icon = resolveComponent("el-icon");
  const _component_el_badge = resolveComponent("el-badge");
  const _component_el_col = resolveComponent("el-col");
  const _component_el_row = resolveComponent("el-row");
  const _component_el_table_column = resolveComponent("el-table-column");
  const _component_el_tag = resolveComponent("el-tag");
  const _component_el_button = resolveComponent("el-button");
  const _component_el_table = resolveComponent("el-table");
  const _component_el_card = resolveComponent("el-card");
  const _component_el_tab_pane = resolveComponent("el-tab-pane");
  const _component_el_tabs = resolveComponent("el-tabs");
  const _component_el_dialog = resolveComponent("el-dialog");
  const _component_el_progress = resolveComponent("el-progress");

  return (openBlock(), createElementBlock("div", _hoisted_1, [
    createCommentVNode(" 顶部导航栏 "),
    createElementVNode("div", _hoisted_2, [
      _cache[8] || (_cache[8] = createElementVNode("div", { class: "logo" }, [
        createElementVNode("img", {
          src: "https://fuss10.elemecdn.com/8/27/f01c15bb73e1e3e8a8d4f6e9c9f2fjpeg.jpeg",
          alt: "logo",
          class: "logo-img"
        }),
        createElementVNode("span", { class: "logo-text" }, "惠点点智能开发平台")
      ], -1 /* CACHED */)),
      createElementVNode("div", _hoisted_3, [
        createVNode(_component_el_badge, {
          value: 3,
          class: "notice-badge"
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
        }),
        _cache[7] || (_cache[7] = createElementVNode("span", { class: "username" }, "张三", -1 /* CACHED */)),
        createVNode(_component_el_icon, { size: 20 }, {
          default: withCtx(() => [
            createVNode(unref(Avatar))
          ]),
          _: 1 /* STABLE */
        })
      ])
    ]),
    createCommentVNode(" 主内容区域：左 + 右布局 "),
    createElementVNode("div", _hoisted_4, [
      createElementVNode("div", _hoisted_5, [
        createCommentVNode(" 数据指标看板，无标题行，一行四个卡片 "),
        createVNode(_component_el_row, {
          gutter: 16,
          class: "indicator-row"
        }, {
          default: withCtx(() => [
            (openBlock(true), createElementBlock(Fragment, null, renderList(indicators.value, (item) => {
              return (openBlock(), createBlock(_component_el_col, {
                span: 6,
                key: item.title
              }, {
                default: withCtx(() => [
                  createElementVNode("div", {
                    class: "indicator-card",
                    style: normalizeStyle({ background: item.bg })
                  }, [
                    createElementVNode("div", _hoisted_6, [
                      createElementVNode("div", _hoisted_7, toDisplayString(item.value), 1 /* TEXT */),
                      createElementVNode("div", _hoisted_8, toDisplayString(item.title), 1 /* TEXT */)
                    ]),
                    createElementVNode("div", _hoisted_9, [
                      createVNode(_component_el_icon, {
                        size: 28,
                        color: "#fff"
                      }, {
                        default: withCtx(() => [
                          (openBlock(), createBlock(resolveDynamicComponent(item.icon)))
                        ]),
                        _: 2 /* DYNAMIC */
                      }, 1024 /* DYNAMIC_SLOTS */)
                    ])
                  ], 4 /* STYLE */)
                ]),
                _: 2 /* DYNAMIC */
              }, 1024 /* DYNAMIC_SLOTS */))
            }), 128 /* KEYED_FRAGMENT */))
          ]),
          _: 1 /* STABLE */
        }),
        createCommentVNode(" 待办事项列表，带标题行 "),
        createVNode(_component_el_card, {
          class: "section-card",
          shadow: "never"
        }, {
          header: withCtx(() => [...(_cache[9] || (_cache[9] = [
            createElementVNode("div", { class: "section-header" }, [
              createElementVNode("span", { class: "header-left" }, [
                createElementVNode("i", { class: "fa fa-tasks header-icon" }),
                createElementVNode("span", { class: "header-title" }, "待办事项")
              ]),
              createElementVNode("span", { class: "header-more" }, [
                createTextVNode("更多 "),
                createElementVNode("i", { class: "fa fa-angle-right" })
              ])
            ], -1 /* CACHED */)
          ]))]),
          default: withCtx(() => [
            createElementVNode("div", _hoisted_10, [
              createVNode(_component_el_table, {
                data: todoList.value,
                style: {"width":"100%"},
                height: "260",
                size: "small"
              }, {
                default: withCtx(() => [
                  createVNode(_component_el_table_column, {
                    prop: "date",
                    label: "日期",
                    width: "120",
                    sortable: ""
                  }),
                  createVNode(_component_el_table_column, {
                    prop: "content",
                    label: "事项内容",
                    "show-overflow-tooltip": ""
                  }),
                  createVNode(_component_el_table_column, {
                    prop: "status",
                    label: "状态",
                    width: "100"
                  }, {
                    default: withCtx((scope) => [
                      createVNode(_component_el_tag, {
                        type: scope.row.statusType,
                        size: "small"
                      }, {
                        default: withCtx(() => [
                          createTextVNode(toDisplayString(scope.row.status), 1 /* TEXT */)
                        ]),
                        _: 2 /* DYNAMIC */
                      }, 1032 /* PROPS, DYNAMIC_SLOTS */, ["type"])
                    ]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_table_column, {
                    label: "操作",
                    width: "100"
                  }, {
                    default: withCtx((scope) => [
                      createVNode(_component_el_button, {
                        type: "primary",
                        link: "",
                        size: "small",
                        onClick: $event => (openTodoDetail(scope.row))
                      }, {
                        default: withCtx(() => [...(_cache[10] || (_cache[10] = [
                          createTextVNode("查看", -1 /* CACHED */)
                        ]))]),
                        _: 1 /* STABLE */
                      }, 8 /* PROPS */, ["onClick"])
                    ]),
                    _: 1 /* STABLE */
                  })
                ]),
                _: 1 /* STABLE */
              }, 8 /* PROPS */, ["data"])
            ])
          ]),
          _: 1 /* STABLE */
        }),
        createCommentVNode(" 统计图表区域，带标题行，内部用tabs切换 "),
        createVNode(_component_el_card, {
          class: "section-card",
          shadow: "never"
        }, {
          header: withCtx(() => [...(_cache[11] || (_cache[11] = [
            createElementVNode("div", { class: "section-header" }, [
              createElementVNode("span", { class: "header-left" }, [
                createElementVNode("i", { class: "fa fa-bar-chart header-icon" }),
                createElementVNode("span", { class: "header-title" }, "数据统计")
              ]),
              createElementVNode("span", { class: "header-more" }, [
                createTextVNode("更多 "),
                createElementVNode("i", { class: "fa fa-angle-right" })
              ])
            ], -1 /* CACHED */)
          ]))]),
          default: withCtx(() => [
            createVNode(_component_el_tabs, {
              modelValue: activeChartTab.value,
              "onUpdate:modelValue": _cache[0] || (_cache[0] = $event => ((activeChartTab).value = $event)),
              onTabClick: handleTabClick
            }, {
              default: withCtx(() => [
                createVNode(_component_el_tab_pane, {
                  label: "销售业绩趋势",
                  name: "trend"
                }, {
                  default: withCtx(() => [
                    (activeChartTab.value === 'trend')
                      ? (openBlock(), createElementBlock("div", {
                          key: 0,
                          ref_key: "trendChartRef",
                          ref: trendChartRef,
                          class: "chart-container"
                        }, null, 512 /* NEED_PATCH */))
                      : createCommentVNode("v-if", true)
                  ]),
                  _: 1 /* STABLE */
                }),
                createVNode(_component_el_tab_pane, {
                  label: "客户分布",
                  name: "dist"
                }, {
                  default: withCtx(() => [
                    (activeChartTab.value === 'dist')
                      ? (openBlock(), createElementBlock("div", {
                          key: 0,
                          ref_key: "distChartRef",
                          ref: distChartRef,
                          class: "chart-container"
                        }, null, 512 /* NEED_PATCH */))
                      : createCommentVNode("v-if", true)
                  ]),
                  _: 1 /* STABLE */
                })
              ]),
              _: 1 /* STABLE */
            }, 8 /* PROPS */, ["modelValue"])
          ]),
          _: 1 /* STABLE */
        })
      ]),
      createCommentVNode(" 右侧常用功能按钮区，无标题行 "),
      createElementVNode("div", _hoisted_11, [
        createVNode(_component_el_button, {
          type: "primary",
          size: "default",
          onClick: _cache[1] || (_cache[1] = $event => (openDetail('sales_lead'))),
          class: "action-btn"
        }, {
          default: withCtx(() => [
            createVNode(_component_el_icon, null, {
              default: withCtx(() => [
                createVNode(unref(Plus))
              ]),
              _: 1 /* STABLE */
            }),
            _cache[12] || (_cache[12] = createTextVNode(" 新增销售线索 ", -1 /* CACHED */))
          ]),
          _: 1 /* STABLE */
        }),
        createVNode(_component_el_button, {
          type: "success",
          size: "default",
          onClick: _cache[2] || (_cache[2] = $event => (openDetail('business_opportunity'))),
          class: "action-btn"
        }, {
          default: withCtx(() => [
            createVNode(_component_el_icon, null, {
              default: withCtx(() => [
                createVNode(unref(TrendCharts))
              ]),
              _: 1 /* STABLE */
            }),
            _cache[13] || (_cache[13] = createTextVNode(" 跟进商机 ", -1 /* CACHED */))
          ]),
          _: 1 /* STABLE */
        }),
        createVNode(_component_el_button, {
          type: "warning",
          size: "default",
          onClick: _cache[3] || (_cache[3] = $event => (openDetail('contract'))),
          class: "action-btn"
        }, {
          default: withCtx(() => [
            createVNode(_component_el_icon, null, {
              default: withCtx(() => [
                createVNode(unref(Tickets))
              ]),
              _: 1 /* STABLE */
            }),
            _cache[14] || (_cache[14] = createTextVNode(" 签订合同 ", -1 /* CACHED */))
          ]),
          _: 1 /* STABLE */
        }),
        createVNode(_component_el_button, {
          type: "info",
          size: "default",
          onClick: startExport,
          class: "action-btn"
        }, {
          default: withCtx(() => [
            createVNode(_component_el_icon, null, {
              default: withCtx(() => [
                createVNode(unref(Download))
              ]),
              _: 1 /* STABLE */
            }),
            _cache[15] || (_cache[15] = createTextVNode(" 生成报表 ", -1 /* CACHED */))
          ]),
          _: 1 /* STABLE */
        })
      ])
    ]),
    createCommentVNode(" 详情模态窗口（iframe） "),
    createVNode(_component_el_dialog, {
      modelValue: detailDialogVisible.value,
      "onUpdate:modelValue": _cache[4] || (_cache[4] = $event => ((detailDialogVisible).value = $event)),
      title: detailDialogTitle.value,
      width: "80%",
      "destroy-on-close": ""
    }, {
      default: withCtx(() => [
        (detailIframeSrc.value)
          ? (openBlock(), createElementBlock("iframe", {
              key: 0,
              src: detailIframeSrc.value,
              frameborder: "0",
              width: "100%",
              height: "500",
              style: {"border":"none"}
            }, null, 8 /* PROPS */, _hoisted_12))
          : createCommentVNode("v-if", true)
      ]),
      _: 1 /* STABLE */
    }, 8 /* PROPS */, ["modelValue", "title"]),
    createCommentVNode(" 待办详情多媒体预览弹窗 "),
    createVNode(_component_el_dialog, {
      modelValue: todoDetailVisible.value,
      "onUpdate:modelValue": _cache[5] || (_cache[5] = $event => ((todoDetailVisible).value = $event)),
      title: "待办事项详情",
      width: "50%"
    }, {
      default: withCtx(() => [
        (currentTodo.value)
          ? (openBlock(), createElementBlock("div", _hoisted_13, [
              createElementVNode("p", null, [
                _cache[16] || (_cache[16] = createElementVNode("strong", null, "日期：", -1 /* CACHED */)),
                createTextVNode(toDisplayString(currentTodo.value.date), 1 /* TEXT */)
              ]),
              createElementVNode("p", null, [
                _cache[17] || (_cache[17] = createElementVNode("strong", null, "事项：", -1 /* CACHED */)),
                createTextVNode(toDisplayString(currentTodo.value.content), 1 /* TEXT */)
              ]),
              createElementVNode("p", null, [
                _cache[18] || (_cache[18] = createElementVNode("strong", null, "状态：", -1 /* CACHED */)),
                createVNode(_component_el_tag, {
                  type: currentTodo.value.statusType,
                  size: "small"
                }, {
                  default: withCtx(() => [
                    createTextVNode(toDisplayString(currentTodo.value.status), 1 /* TEXT */)
                  ]),
                  _: 1 /* STABLE */
                }, 8 /* PROPS */, ["type"])
              ]),
              (currentTodo.value.hasAttachment)
                ? (openBlock(), createElementBlock("div", _hoisted_14, [
                    _cache[19] || (_cache[19] = createElementVNode("h4", null, "相关附件", -1 /* CACHED */)),
                    createVNode(unref(ImagePreview), {
                      src: currentTodo.value.imageUrl,
                      width: "100%",
                      height: "200px",
                      style: {"margin-bottom":"10px"}
                    }, null, 8 /* PROPS */, ["src"]),
                    _cache[20] || (_cache[20] = createElementVNode("video", {
                      controls: "",
                      style: {"width":"100%","height":"200px"}
                    }, [
                      createElementVNode("source", {
                        src: "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4",
                        type: "video/mp4"
                      }),
                      createTextVNode(" 您的浏览器不支持视频标签。 ")
                    ], -1 /* CACHED */))
                  ]))
                : createCommentVNode("v-if", true)
            ]))
          : createCommentVNode("v-if", true)
      ]),
      _: 1 /* STABLE */
    }, 8 /* PROPS */, ["modelValue"]),
    createCommentVNode(" 耗时操作进度弹窗 "),
    createVNode(_component_el_dialog, {
      modelValue: progressDialogVisible.value,
      "onUpdate:modelValue": _cache[6] || (_cache[6] = $event => ((progressDialogVisible).value = $event)),
      title: "生成报表",
      width: "40%",
      "close-on-click-modal": false
    }, {
      default: withCtx(() => [
        createElementVNode("div", _hoisted_15, [
          createVNode(_component_el_progress, {
            percentage: progressPercent.value,
            status: progressStatus.value,
            "stroke-width": 20
          }, null, 8 /* PROPS */, ["percentage", "status"]),
          (progressStatus.value === 'success')
            ? (openBlock(), createElementBlock("div", _hoisted_16, [
                _cache[22] || (_cache[22] = createElementVNode("i", { class: "fa fa-check-circle" }, null, -1 /* CACHED */)),
                _cache[23] || (_cache[23] = createTextVNode(" 报表生成成功！", -1 /* CACHED */)),
                _cache[24] || (_cache[24] = createElementVNode("br", null, null, -1 /* CACHED */)),
                createVNode(_component_el_button, {
                  type: "primary",
                  link: "",
                  onClick: downloadReport
                }, {
                  default: withCtx(() => [...(_cache[21] || (_cache[21] = [
                    createTextVNode("下载报表", -1 /* CACHED */)
                  ]))]),
                  _: 1 /* STABLE */
                })
              ]))
            : (progressStatus.value === 'exception')
              ? (openBlock(), createElementBlock("div", _hoisted_17, " 生成失败，请重试。 "))
              : createCommentVNode("v-if", true)
        ])
      ]),
      _: 1 /* STABLE */
    }, 8 /* PROPS */, ["modelValue"])
  ]))
}
}

};
const Page = /*#__PURE__*/_export_sfc(_sfc_main, [['__scopeId',"data-v-ff343f36"]]);

export { Page, Page as default };
