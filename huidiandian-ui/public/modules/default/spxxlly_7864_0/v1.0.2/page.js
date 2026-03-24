import { resolveComponent, resolveDirective, openBlock, createElementBlock, createCommentVNode, createElementVNode, createVNode, withCtx, createTextVNode, withDirectives, createBlock, Fragment, renderList, toDisplayString } from '/vue-proxy.js';

const _export_sfc = (sfc, props) => {
  const target = sfc.__vccOpts || sfc;
  for (const [key, val] of props) {
    target[key] = val;
  }
  return target;
};

const _sfc_main = {
  name: "ProductInfoBrowse",
  components: {
    Pagination,
    DictTag,
    FileUpload,
    ImageUpload,
    ImagePreview,
    Editor,
    RelatedField,
    RightToolbar,
    Breadcrumb,
    Hamburger,
    TopNav,
    HeaderSearch,
    Screenfull,
    SizeSelect,
    SvgIcon,
    ThemePicker,
    DictData
  },
  data() {
    return {
      loading: false,
      searchForm: {
        title: '',
        category: '',
        brand: ''
      },
      queryParams: {
        pageNum: 1,
        pageSize: 10
      },
      total: 0,
      productList: [],
      categoryDict: [
        { label: '电子产品', value: 'electronics' },
        { label: '服装鞋帽', value: 'clothing' },
        { label: '食品饮料', value: 'food' }
      ],
      dialogVisible: false,
      dialogTitle: '',
      dialogType: 'add', // add, edit, view
      productDetail: {
        id: null,
        title: '',
        code: '',
        category: '',
        brand: '',
        cost: 0,
        price: 0,
        specs: [],
        images: [],
        description: '',
        warehouse: ''
      },
      alertDialogVisible: false,
      alertForm: {
        productId: null,
        threshold: 10,
        methods: []
      },
      showAIPanel: false,
      backgroundRequirement: '',
      aiResult: ''
    };
  },
  computed: {
    grossProfit() {
      return this.productDetail.price - this.productDetail.cost;
    }
  },
  created() {
    this.getList();
    this.initBackgroundRequirement();
  },
  methods: {
    getList() {
      this.loading = true;
      // 模拟API请求
      setTimeout(() => {
        this.productList = [
          {
            id: 1,
            title: '华为 Mate 60 Pro',
            code: 'HW-M60P-001',
            category: 'electronics',
            brand: '华为',
            cost: 5999,
            price: 6999,
            specs: [
              { specType: '颜色', specValue: '雅川青' },
              { specType: '内存', specValue: '12GB+512GB' }
            ],
            grossProfit: 1000,
            warehouse: '北京总仓',
            images: [],
            description: '华为Mate 60 Pro，支持卫星通话'
          },
          {
            id: 2,
            title: '小米 14 Ultra',
            code: 'XM-14U-001',
            category: 'electronics',
            brand: '小米',
            cost: 5499,
            price: 6499,
            specs: [
              { specType: '颜色', specValue: '白色' },
              { specType: '内存', specValue: '16GB+512GB' }
            ],
            grossProfit: 1000,
            warehouse: '上海分仓',
            images: [],
            description: '小米14 Ultra，徕卡光学镜头'
          },
          {
            id: 3,
            title: '苹果 iPhone 15 Pro',
            code: 'AP-15P-001',
            category: 'electronics',
            brand: '苹果',
            cost: 7999,
            price: 8999,
            specs: [
              { specType: '颜色', specValue: '原色钛金属' },
              { specType: '内存', specValue: '256GB' }
            ],
            grossProfit: 1000,
            warehouse: '深圳分仓',
            images: [],
            description: 'iPhone 15 Pro，A17 Pro芯片'
          }
        ];
        this.total = 3;
        this.loading = false;
      }, 500);
    },
    handleSearch() {
      this.queryParams.pageNum = 1;
      this.getList();
    },
    resetSearch() {
      this.searchForm = {
        title: '',
        category: '',
        brand: ''
      };
      this.handleSearch();
    },
    handleAddProduct() {
      this.dialogTitle = '新增商品';
      this.dialogType = 'add';
      this.productDetail = {
        id: null,
        title: '',
        code: '',
        category: '',
        brand: '',
        cost: 0,
        price: 0,
        specs: [],
        images: [],
        description: '',
        warehouse: ''
      };
      this.dialogVisible = true;
    },
    handleView(row) {
      this.dialogTitle = '查看商品';
      this.dialogType = 'view';
      this.productDetail = { ...row, specs: [...row.specs] };
      this.dialogVisible = true;
    },
    handleEdit(row) {
      this.dialogTitle = '编辑商品';
      this.dialogType = 'edit';
      this.productDetail = { ...row, specs: [...row.specs] };
      this.dialogVisible = true;
    },
    handleStockAlert(row) {
      this.alertForm.productId = row.id;
      this.alertDialogVisible = true;
    },
    handleDelete(row) {
      this.$confirm('确认删除该商品吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.$message.success('删除成功');
        this.getList();
      }).catch(() => {});
    },
    handleExport() {
      this.$message.info('权限不足，请联系管理员提升权限');
    },
    addSpec() {
      this.productDetail.specs.push({ specType: '', specValue: '' });
    },
    removeSpec(index) {
      this.productDetail.specs.splice(index, 1);
    },
    saveProduct() {
      if (this.dialogType === 'add') {
        this.$message.success('新增成功');
      } else if (this.dialogType === 'edit') {
        this.$message.success('修改成功');
      }
      this.dialogVisible = false;
      this.getList();
    },
    saveAlert() {
      this.$message.success('预警设置保存成功');
      this.alertDialogVisible = false;
    },
    closeDialog() {
      this.dialogVisible = false;
    },
    initBackgroundRequirement() {
      this.backgroundRequirement = `当前商品管理子系统包含以下模块：库存盘点单、库存预警、商品价格、商品组合、商品标签、采购订单、采购入库单、采购退货单、销售订单、销售出库单、销售退货单、库存调拨单、库房、出库入库、商品信息、商品规格。
      
当前页面为商品信息浏览页，展示商品列表数据。当前共有3条商品记录，包括华为Mate 60 Pro、小米14 Ultra、iPhone 15 Pro等产品。每个商品包含基本信息（名称、编号、分类、品牌）、价格信息（成本价、销售价、毛利）、规格信息（颜色、内存等）和库房信息。`;
    },
    handleAIAction() {
      // 模拟AI处理结果
      this.aiResult = `基于当前商品管理系统的商品信息浏览页数据分析，提供以下建议：

1. 商品毛利分析：
   - 当前3款手机产品的毛利均为1000元，毛利率约为14.3%-15.2%
   - 建议：可考虑调整定价策略，提高高价值产品的毛利率

2. 库存管理建议：
   - 华为Mate 60 Pro在北京总仓库存，小米14 Ultra在上海分仓，iPhone 15 Pro在深圳分仓
   - 建议：建立合理的库存预警机制，设置10件的预警阈值

3. 商品规格管理：
   - 当前商品规格主要包含颜色和内存两个维度
   - 建议：增加更多规格维度，如电池容量、处理器型号等，方便用户筛选

4. 商品信息完善度：
   - 所有商品都有完整的描述信息
   - 建议：增加商品图片上传功能，提升商品展示效果

5. 系统功能优化：
   - 建议添加批量导入导出功能，提高商品管理效率
   - 建议增加商品组合功能，支持套餐销售

以上是基于当前模拟数据的AI分析结果，建议优先处理库存预警和商品规格优化。`;
    },
    copyRequirement() {
      navigator.clipboard.writeText(this.backgroundRequirement);
      this.$message.success('需求说明已复制到剪贴板');
    },
    acceptResult() {
      this.$message.success('已接受AI处理结果');
      this.showAIPanel = false;
    },
    handleCloseAI(done) {
      done();
    }
  },
  metaInfo: {
    title: '商品信息浏览 - 惠点点管理系统',
    meta: [
      { name: 'keywords', content: '商品管理,商品信息,库存管理,采购管理,销售管理' },
      { name: 'description', content: '惠点点管理系统商品信息浏览页面，提供商品信息的查看、编辑、删除等功能，支持库存预警设置' }
    ]
  }
};

const _hoisted_1 = { class: "product-info-browse-container" };
const _hoisted_2 = { class: "page-header" };
const _hoisted_3 = { class: "header-actions" };
const _hoisted_4 = { class: "product-info-main" };
const _hoisted_5 = { class: "search-section" };
const _hoisted_6 = { class: "product-table-section" };
const _hoisted_7 = { class: "section-header" };
const _hoisted_8 = { class: "header-left" };
const _hoisted_9 = { class: "header-right" };
const _hoisted_10 = { "slot-scope": "scope" };
const _hoisted_11 = { "slot-scope": "scope" };
const _hoisted_12 = { "slot-scope": "scope" };
const _hoisted_13 = { "slot-scope": "scope" };
const _hoisted_14 = { "slot-scope": "scope" };
const _hoisted_15 = { "slot-scope": "scope" };
const _hoisted_16 = {
  slot: "footer",
  class: "dialog-footer"
};
const _hoisted_17 = { slot: "footer" };
const _hoisted_18 = { class: "ai-panel" };
const _hoisted_19 = { class: "ai-actions" };
const _hoisted_20 = { class: "ai-textarea" };
const _hoisted_21 = { class: "ai-textarea" };

function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  const _component_Breadcrumb = resolveComponent("Breadcrumb");
  const _component_Screenfull = resolveComponent("Screenfull");
  const _component_SizeSelect = resolveComponent("SizeSelect");
  const _component_ThemePicker = resolveComponent("ThemePicker");
  const _component_el_input = resolveComponent("el-input");
  const _component_el_form_item = resolveComponent("el-form-item");
  const _component_el_option = resolveComponent("el-option");
  const _component_el_select = resolveComponent("el-select");
  const _component_el_button = resolveComponent("el-button");
  const _component_el_form = resolveComponent("el-form");
  const _component_RightToolbar = resolveComponent("RightToolbar");
  const _component_SvgIcon = resolveComponent("SvgIcon");
  const _component_el_table_column = resolveComponent("el-table-column");
  const _component_DictTag = resolveComponent("DictTag");
  const _component_el_table = resolveComponent("el-table");
  const _component_Pagination = resolveComponent("Pagination");
  const _component_el_col = resolveComponent("el-col");
  const _component_el_input_number = resolveComponent("el-input-number");
  const _component_ImageUpload = resolveComponent("ImageUpload");
  const _component_Editor = resolveComponent("Editor");
  const _component_el_row = resolveComponent("el-row");
  const _component_el_dialog = resolveComponent("el-dialog");
  const _component_el_checkbox = resolveComponent("el-checkbox");
  const _component_el_checkbox_group = resolveComponent("el-checkbox-group");
  const _component_el_drawer = resolveComponent("el-drawer");
  const _directive_loading = resolveDirective("loading");

  return (openBlock(), createElementBlock("div", _hoisted_1, [
    createCommentVNode(" 页面头部面包屑导航 "),
    createElementVNode("div", _hoisted_2, [
      createVNode(_component_Breadcrumb),
      createElementVNode("div", _hoisted_3, [
        createVNode(_component_Screenfull),
        createVNode(_component_SizeSelect),
        createVNode(_component_ThemePicker)
      ])
    ]),
    createCommentVNode(" 商品信息浏览页面主要内容 "),
    createElementVNode("div", _hoisted_4, [
      createCommentVNode(" 搜索筛选区域 "),
      createElementVNode("div", _hoisted_5, [
        createVNode(_component_el_form, {
          model: $data.searchForm,
          inline: ""
        }, {
          default: withCtx(() => [
            createVNode(_component_el_form_item, { label: "商品名称" }, {
              default: withCtx(() => [
                createVNode(_component_el_input, {
                  modelValue: $data.searchForm.title,
                  "onUpdate:modelValue": _cache[0] || (_cache[0] = $event => (($data.searchForm.title) = $event)),
                  placeholder: "请输入商品名称",
                  clearable: ""
                }, null, 8 /* PROPS */, ["modelValue"])
              ]),
              _: 1 /* STABLE */
            }),
            createVNode(_component_el_form_item, { label: "商品分类" }, {
              default: withCtx(() => [
                createVNode(_component_el_select, {
                  modelValue: $data.searchForm.category,
                  "onUpdate:modelValue": _cache[1] || (_cache[1] = $event => (($data.searchForm.category) = $event)),
                  placeholder: "请选择商品分类",
                  clearable: ""
                }, {
                  default: withCtx(() => [
                    createVNode(_component_el_option, {
                      label: "电子产品",
                      value: "electronics"
                    }),
                    createVNode(_component_el_option, {
                      label: "服装鞋帽",
                      value: "clothing"
                    }),
                    createVNode(_component_el_option, {
                      label: "食品饮料",
                      value: "food"
                    })
                  ]),
                  _: 1 /* STABLE */
                }, 8 /* PROPS */, ["modelValue"])
              ]),
              _: 1 /* STABLE */
            }),
            createVNode(_component_el_form_item, { label: "商品品牌" }, {
              default: withCtx(() => [
                createVNode(_component_el_select, {
                  modelValue: $data.searchForm.brand,
                  "onUpdate:modelValue": _cache[2] || (_cache[2] = $event => (($data.searchForm.brand) = $event)),
                  placeholder: "请选择商品品牌",
                  clearable: ""
                }, {
                  default: withCtx(() => [
                    createVNode(_component_el_option, {
                      label: "华为",
                      value: "huawei"
                    }),
                    createVNode(_component_el_option, {
                      label: "小米",
                      value: "xiaomi"
                    }),
                    createVNode(_component_el_option, {
                      label: "苹果",
                      value: "apple"
                    })
                  ]),
                  _: 1 /* STABLE */
                }, 8 /* PROPS */, ["modelValue"])
              ]),
              _: 1 /* STABLE */
            }),
            createVNode(_component_el_form_item, null, {
              default: withCtx(() => [
                createVNode(_component_el_button, {
                  type: "primary",
                  onClick: $options.handleSearch
                }, {
                  default: withCtx(() => [...(_cache[22] || (_cache[22] = [
                    createTextVNode("搜索", -1 /* CACHED */)
                  ]))]),
                  _: 1 /* STABLE */
                }, 8 /* PROPS */, ["onClick"]),
                createVNode(_component_el_button, { onClick: $options.resetSearch }, {
                  default: withCtx(() => [...(_cache[23] || (_cache[23] = [
                    createTextVNode("重置", -1 /* CACHED */)
                  ]))]),
                  _: 1 /* STABLE */
                }, 8 /* PROPS */, ["onClick"])
              ]),
              _: 1 /* STABLE */
            })
          ]),
          _: 1 /* STABLE */
        }, 8 /* PROPS */, ["model"]),
        createVNode(_component_RightToolbar, {
          showSearch: true,
          onQueryTable: $options.getList
        }, null, 8 /* PROPS */, ["onQueryTable"])
      ]),
      createCommentVNode(" 商品信息列表 "),
      createElementVNode("div", _hoisted_6, [
        createElementVNode("div", _hoisted_7, [
          createElementVNode("div", _hoisted_8, [
            createVNode(_component_SvgIcon, { "icon-class": "product" }),
            _cache[24] || (_cache[24] = createElementVNode("span", { class: "header-title" }, "商品信息列表", -1 /* CACHED */))
          ]),
          createElementVNode("div", _hoisted_9, [
            createVNode(_component_el_button, {
              type: "primary",
              size: "small",
              onClick: $options.handleAddProduct
            }, {
              default: withCtx(() => [...(_cache[25] || (_cache[25] = [
                createElementVNode("i", { class: "el-icon-plus" }, null, -1 /* CACHED */),
                createTextVNode(" 新增商品 ", -1 /* CACHED */)
              ]))]),
              _: 1 /* STABLE */
            }, 8 /* PROPS */, ["onClick"]),
            createVNode(_component_el_button, {
              size: "small",
              onClick: $options.handleExport
            }, {
              default: withCtx(() => [...(_cache[26] || (_cache[26] = [
                createTextVNode("导出", -1 /* CACHED */)
              ]))]),
              _: 1 /* STABLE */
            }, 8 /* PROPS */, ["onClick"])
          ])
        ]),
        withDirectives((openBlock(), createBlock(_component_el_table, {
          data: $data.productList,
          border: "",
          style: {"width":"100%"}
        }, {
          default: withCtx(() => [
            createVNode(_component_el_table_column, {
              prop: "title",
              label: "商品名称",
              "min-width": "180",
              "show-overflow-tooltip": ""
            }),
            createVNode(_component_el_table_column, {
              prop: "category",
              label: "商品分类",
              width: "120"
            }, {
              default: withCtx(() => [
                createElementVNode("template", _hoisted_10, [
                  createVNode(_component_DictTag, {
                    value: _ctx.scope.row.category,
                    dictData: $data.categoryDict
                  }, null, 8 /* PROPS */, ["value", "dictData"])
                ])
              ]),
              _: 1 /* STABLE */
            }),
            createVNode(_component_el_table_column, {
              prop: "brand",
              label: "商品品牌",
              width: "120"
            }),
            createVNode(_component_el_table_column, {
              prop: "spec",
              label: "规格",
              width: "150"
            }, {
              default: withCtx(() => [
                createElementVNode("template", _hoisted_11, [
                  (openBlock(true), createElementBlock(Fragment, null, renderList(_ctx.scope.row.specs, (spec, index) => {
                    return (openBlock(), createElementBlock("div", { key: index }, toDisplayString(spec.specType) + ": " + toDisplayString(spec.specValue), 1 /* TEXT */))
                  }), 128 /* KEYED_FRAGMENT */))
                ])
              ]),
              _: 1 /* STABLE */
            }),
            createVNode(_component_el_table_column, {
              prop: "cost",
              label: "成本价",
              width: "100",
              align: "right"
            }, {
              default: withCtx(() => [
                createElementVNode("template", _hoisted_12, [
                  createTextVNode(" ¥" + toDisplayString(_ctx.scope.row.cost), 1 /* TEXT */)
                ])
              ]),
              _: 1 /* STABLE */
            }),
            createVNode(_component_el_table_column, {
              prop: "price",
              label: "销售价",
              width: "100",
              align: "right"
            }, {
              default: withCtx(() => [
                createElementVNode("template", _hoisted_13, [
                  createTextVNode(" ¥" + toDisplayString(_ctx.scope.row.price), 1 /* TEXT */)
                ])
              ]),
              _: 1 /* STABLE */
            }),
            createVNode(_component_el_table_column, {
              prop: "grossProfit",
              label: "毛利",
              width: "100",
              align: "right"
            }, {
              default: withCtx(() => [
                createElementVNode("template", _hoisted_14, [
                  createTextVNode(" ¥" + toDisplayString(_ctx.scope.row.grossProfit), 1 /* TEXT */)
                ])
              ]),
              _: 1 /* STABLE */
            }),
            createVNode(_component_el_table_column, {
              prop: "warehouse",
              label: "库房",
              width: "120"
            }),
            createVNode(_component_el_table_column, {
              label: "操作",
              width: "250",
              fixed: "right"
            }, {
              default: withCtx(() => [
                createElementVNode("template", _hoisted_15, [
                  createVNode(_component_el_button, {
                    type: "text",
                    size: "small",
                    onClick: _cache[3] || (_cache[3] = $event => ($options.handleView(_ctx.scope.row)))
                  }, {
                    default: withCtx(() => [...(_cache[27] || (_cache[27] = [
                      createTextVNode("查看", -1 /* CACHED */)
                    ]))]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_button, {
                    type: "text",
                    size: "small",
                    onClick: _cache[4] || (_cache[4] = $event => ($options.handleEdit(_ctx.scope.row)))
                  }, {
                    default: withCtx(() => [...(_cache[28] || (_cache[28] = [
                      createTextVNode("编辑", -1 /* CACHED */)
                    ]))]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_button, {
                    type: "text",
                    size: "small",
                    onClick: _cache[5] || (_cache[5] = $event => ($options.handleStockAlert(_ctx.scope.row)))
                  }, {
                    default: withCtx(() => [...(_cache[29] || (_cache[29] = [
                      createTextVNode("库存预警", -1 /* CACHED */)
                    ]))]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_button, {
                    type: "text",
                    size: "small",
                    style: {"color":"#f56c6c"},
                    onClick: _cache[6] || (_cache[6] = $event => ($options.handleDelete(_ctx.scope.row)))
                  }, {
                    default: withCtx(() => [...(_cache[30] || (_cache[30] = [
                      createTextVNode("删除", -1 /* CACHED */)
                    ]))]),
                    _: 1 /* STABLE */
                  })
                ])
              ]),
              _: 1 /* STABLE */
            })
          ]),
          _: 1 /* STABLE */
        }, 8 /* PROPS */, ["data"])), [
          [_directive_loading, $data.loading]
        ]),
        createCommentVNode(" 分页组件 "),
        createVNode(_component_Pagination, {
          total: $data.total,
          page: $data.queryParams.pageNum,
          limit: $data.queryParams.pageSize,
          onPagination: $options.getList
        }, null, 8 /* PROPS */, ["total", "page", "limit", "onPagination"])
      ]),
      createCommentVNode(" 商品详情弹窗 "),
      createVNode(_component_el_dialog, {
        title: $data.dialogTitle,
        visible: $data.dialogVisible,
        width: "800px",
        onClose: $options.closeDialog
      }, {
        default: withCtx(() => [
          createVNode(_component_el_form, {
            model: $data.productDetail,
            "label-width": "100px"
          }, {
            default: withCtx(() => [
              createVNode(_component_el_row, { gutter: 20 }, {
                default: withCtx(() => [
                  createVNode(_component_el_col, { span: 12 }, {
                    default: withCtx(() => [
                      createVNode(_component_el_form_item, { label: "商品名称" }, {
                        default: withCtx(() => [
                          createVNode(_component_el_input, {
                            modelValue: $data.productDetail.title,
                            "onUpdate:modelValue": _cache[7] || (_cache[7] = $event => (($data.productDetail.title) = $event)),
                            disabled: $data.dialogType === 'view'
                          }, null, 8 /* PROPS */, ["modelValue", "disabled"])
                        ]),
                        _: 1 /* STABLE */
                      })
                    ]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_col, { span: 12 }, {
                    default: withCtx(() => [
                      createVNode(_component_el_form_item, { label: "商品编号" }, {
                        default: withCtx(() => [
                          createVNode(_component_el_input, {
                            modelValue: $data.productDetail.code,
                            "onUpdate:modelValue": _cache[8] || (_cache[8] = $event => (($data.productDetail.code) = $event)),
                            disabled: $data.dialogType === 'view'
                          }, null, 8 /* PROPS */, ["modelValue", "disabled"])
                        ]),
                        _: 1 /* STABLE */
                      })
                    ]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_col, { span: 12 }, {
                    default: withCtx(() => [
                      createVNode(_component_el_form_item, { label: "商品分类" }, {
                        default: withCtx(() => [
                          createVNode(_component_el_select, {
                            modelValue: $data.productDetail.category,
                            "onUpdate:modelValue": _cache[9] || (_cache[9] = $event => (($data.productDetail.category) = $event)),
                            disabled: $data.dialogType === 'view'
                          }, {
                            default: withCtx(() => [
                              createVNode(_component_el_option, {
                                label: "电子产品",
                                value: "electronics"
                              }),
                              createVNode(_component_el_option, {
                                label: "服装鞋帽",
                                value: "clothing"
                              }),
                              createVNode(_component_el_option, {
                                label: "食品饮料",
                                value: "food"
                              })
                            ]),
                            _: 1 /* STABLE */
                          }, 8 /* PROPS */, ["modelValue", "disabled"])
                        ]),
                        _: 1 /* STABLE */
                      })
                    ]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_col, { span: 12 }, {
                    default: withCtx(() => [
                      createVNode(_component_el_form_item, { label: "商品品牌" }, {
                        default: withCtx(() => [
                          createVNode(_component_el_input, {
                            modelValue: $data.productDetail.brand,
                            "onUpdate:modelValue": _cache[10] || (_cache[10] = $event => (($data.productDetail.brand) = $event)),
                            disabled: $data.dialogType === 'view'
                          }, null, 8 /* PROPS */, ["modelValue", "disabled"])
                        ]),
                        _: 1 /* STABLE */
                      })
                    ]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_col, { span: 12 }, {
                    default: withCtx(() => [
                      createVNode(_component_el_form_item, { label: "成本价" }, {
                        default: withCtx(() => [
                          createVNode(_component_el_input_number, {
                            modelValue: $data.productDetail.cost,
                            "onUpdate:modelValue": _cache[11] || (_cache[11] = $event => (($data.productDetail.cost) = $event)),
                            disabled: $data.dialogType === 'view',
                            precision: 2
                          }, null, 8 /* PROPS */, ["modelValue", "disabled"])
                        ]),
                        _: 1 /* STABLE */
                      })
                    ]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_col, { span: 12 }, {
                    default: withCtx(() => [
                      createVNode(_component_el_form_item, { label: "销售价" }, {
                        default: withCtx(() => [
                          createVNode(_component_el_input_number, {
                            modelValue: $data.productDetail.price,
                            "onUpdate:modelValue": _cache[12] || (_cache[12] = $event => (($data.productDetail.price) = $event)),
                            disabled: $data.dialogType === 'view',
                            precision: 2
                          }, null, 8 /* PROPS */, ["modelValue", "disabled"])
                        ]),
                        _: 1 /* STABLE */
                      })
                    ]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_col, { span: 24 }, {
                    default: withCtx(() => [
                      createVNode(_component_el_form_item, { label: "商品规格" }, {
                        default: withCtx(() => [
                          (openBlock(true), createElementBlock(Fragment, null, renderList($data.productDetail.specs, (spec, index) => {
                            return (openBlock(), createElementBlock("div", {
                              key: index,
                              style: {"margin-bottom":"10px"}
                            }, [
                              createVNode(_component_el_input, {
                                modelValue: spec.specType,
                                "onUpdate:modelValue": $event => ((spec.specType) = $event),
                                placeholder: "规格类型",
                                style: {"width":"150px","margin-right":"10px"},
                                disabled: $data.dialogType === 'view'
                              }, null, 8 /* PROPS */, ["modelValue", "onUpdate:modelValue", "disabled"]),
                              createVNode(_component_el_input, {
                                modelValue: spec.specValue,
                                "onUpdate:modelValue": $event => ((spec.specValue) = $event),
                                placeholder: "规格值",
                                style: {"width":"150px"},
                                disabled: $data.dialogType === 'view'
                              }, null, 8 /* PROPS */, ["modelValue", "onUpdate:modelValue", "disabled"]),
                              ($data.dialogType !== 'view')
                                ? (openBlock(), createBlock(_component_el_button, {
                                    key: 0,
                                    type: "text",
                                    onClick: $event => ($options.removeSpec(index))
                                  }, {
                                    default: withCtx(() => [...(_cache[31] || (_cache[31] = [
                                      createTextVNode("删除", -1 /* CACHED */)
                                    ]))]),
                                    _: 1 /* STABLE */
                                  }, 8 /* PROPS */, ["onClick"]))
                                : createCommentVNode("v-if", true)
                            ]))
                          }), 128 /* KEYED_FRAGMENT */)),
                          ($data.dialogType !== 'view')
                            ? (openBlock(), createBlock(_component_el_button, {
                                key: 0,
                                type: "primary",
                                size: "small",
                                onClick: $options.addSpec
                              }, {
                                default: withCtx(() => [...(_cache[32] || (_cache[32] = [
                                  createTextVNode("添加规格", -1 /* CACHED */)
                                ]))]),
                                _: 1 /* STABLE */
                              }, 8 /* PROPS */, ["onClick"]))
                            : createCommentVNode("v-if", true)
                        ]),
                        _: 1 /* STABLE */
                      })
                    ]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_col, { span: 24 }, {
                    default: withCtx(() => [
                      createVNode(_component_el_form_item, { label: "商品图片" }, {
                        default: withCtx(() => [
                          createVNode(_component_ImageUpload, {
                            modelValue: $data.productDetail.images,
                            "onUpdate:modelValue": _cache[13] || (_cache[13] = $event => (($data.productDetail.images) = $event)),
                            disabled: $data.dialogType === 'view'
                          }, null, 8 /* PROPS */, ["modelValue", "disabled"])
                        ]),
                        _: 1 /* STABLE */
                      })
                    ]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_col, { span: 24 }, {
                    default: withCtx(() => [
                      createVNode(_component_el_form_item, { label: "商品描述" }, {
                        default: withCtx(() => [
                          createVNode(_component_Editor, {
                            modelValue: $data.productDetail.description,
                            "onUpdate:modelValue": _cache[14] || (_cache[14] = $event => (($data.productDetail.description) = $event)),
                            disabled: $data.dialogType === 'view'
                          }, null, 8 /* PROPS */, ["modelValue", "disabled"])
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
          }, 8 /* PROPS */, ["model"]),
          createElementVNode("span", _hoisted_16, [
            createVNode(_component_el_button, {
              onClick: _cache[15] || (_cache[15] = $event => ($data.dialogVisible = false))
            }, {
              default: withCtx(() => [...(_cache[33] || (_cache[33] = [
                createTextVNode("取消", -1 /* CACHED */)
              ]))]),
              _: 1 /* STABLE */
            }),
            ($data.dialogType !== 'view')
              ? (openBlock(), createBlock(_component_el_button, {
                  key: 0,
                  type: "primary",
                  onClick: $options.saveProduct
                }, {
                  default: withCtx(() => [...(_cache[34] || (_cache[34] = [
                    createTextVNode("保存", -1 /* CACHED */)
                  ]))]),
                  _: 1 /* STABLE */
                }, 8 /* PROPS */, ["onClick"]))
              : createCommentVNode("v-if", true)
          ])
        ]),
        _: 1 /* STABLE */
      }, 8 /* PROPS */, ["title", "visible", "onClose"]),
      createCommentVNode(" 库存预警弹窗 "),
      createVNode(_component_el_dialog, {
        title: "库存预警设置",
        visible: $data.alertDialogVisible,
        width: "500px"
      }, {
        default: withCtx(() => [
          createVNode(_component_el_form, { model: $data.alertForm }, {
            default: withCtx(() => [
              createVNode(_component_el_form_item, { label: "预警阈值" }, {
                default: withCtx(() => [
                  createVNode(_component_el_input_number, {
                    modelValue: $data.alertForm.threshold,
                    "onUpdate:modelValue": _cache[16] || (_cache[16] = $event => (($data.alertForm.threshold) = $event)),
                    min: 0
                  }, null, 8 /* PROPS */, ["modelValue"])
                ]),
                _: 1 /* STABLE */
              }),
              createVNode(_component_el_form_item, { label: "预警方式" }, {
                default: withCtx(() => [
                  createVNode(_component_el_checkbox_group, {
                    modelValue: $data.alertForm.methods,
                    "onUpdate:modelValue": _cache[17] || (_cache[17] = $event => (($data.alertForm.methods) = $event))
                  }, {
                    default: withCtx(() => [
                      createVNode(_component_el_checkbox, { label: "短信通知" }, {
                        default: withCtx(() => [...(_cache[35] || (_cache[35] = [
                          createTextVNode("短信通知", -1 /* CACHED */)
                        ]))]),
                        _: 1 /* STABLE */
                      }),
                      createVNode(_component_el_checkbox, { label: "邮件通知" }, {
                        default: withCtx(() => [...(_cache[36] || (_cache[36] = [
                          createTextVNode("邮件通知", -1 /* CACHED */)
                        ]))]),
                        _: 1 /* STABLE */
                      }),
                      createVNode(_component_el_checkbox, { label: "站内消息" }, {
                        default: withCtx(() => [...(_cache[37] || (_cache[37] = [
                          createTextVNode("站内消息", -1 /* CACHED */)
                        ]))]),
                        _: 1 /* STABLE */
                      })
                    ]),
                    _: 1 /* STABLE */
                  }, 8 /* PROPS */, ["modelValue"])
                ]),
                _: 1 /* STABLE */
              })
            ]),
            _: 1 /* STABLE */
          }, 8 /* PROPS */, ["model"]),
          createElementVNode("span", _hoisted_17, [
            createVNode(_component_el_button, {
              onClick: _cache[18] || (_cache[18] = $event => ($data.alertDialogVisible = false))
            }, {
              default: withCtx(() => [...(_cache[38] || (_cache[38] = [
                createTextVNode("取消", -1 /* CACHED */)
              ]))]),
              _: 1 /* STABLE */
            }),
            createVNode(_component_el_button, {
              type: "primary",
              onClick: $options.saveAlert
            }, {
              default: withCtx(() => [...(_cache[39] || (_cache[39] = [
                createTextVNode("保存", -1 /* CACHED */)
              ]))]),
              _: 1 /* STABLE */
            }, 8 /* PROPS */, ["onClick"])
          ])
        ]),
        _: 1 /* STABLE */
      }, 8 /* PROPS */, ["visible"])
    ]),
    createCommentVNode(" AI助手按钮 "),
    createElementVNode("div", {
      class: "ai-assistant-button",
      onClick: _cache[19] || (_cache[19] = $event => ($data.showAIPanel = true))
    }, [...(_cache[40] || (_cache[40] = [
      createElementVNode("i", { class: "el-icon-service" }, null, -1 /* CACHED */),
      createElementVNode("span", null, "AI助手", -1 /* CACHED */)
    ]))]),
    createCommentVNode(" AI助手面板 "),
    createVNode(_component_el_drawer, {
      title: "AI助手",
      visible: $data.showAIPanel,
      direction: "rtl",
      size: "500px",
      "before-close": $options.handleCloseAI
    }, {
      default: withCtx(() => [
        createElementVNode("div", _hoisted_18, [
          createElementVNode("div", _hoisted_19, [
            createVNode(_component_el_button, {
              type: "primary",
              size: "small",
              onClick: $options.handleAIAction
            }, {
              default: withCtx(() => [...(_cache[41] || (_cache[41] = [
                createTextVNode("转交AI操作", -1 /* CACHED */)
              ]))]),
              _: 1 /* STABLE */
            }, 8 /* PROPS */, ["onClick"]),
            createVNode(_component_el_button, {
              size: "small",
              onClick: $options.copyRequirement
            }, {
              default: withCtx(() => [...(_cache[42] || (_cache[42] = [
                createTextVNode("复制需求说明", -1 /* CACHED */)
              ]))]),
              _: 1 /* STABLE */
            }, 8 /* PROPS */, ["onClick"]),
            createVNode(_component_el_button, {
              size: "small",
              onClick: $options.acceptResult
            }, {
              default: withCtx(() => [...(_cache[43] || (_cache[43] = [
                createTextVNode("接受处理结果", -1 /* CACHED */)
              ]))]),
              _: 1 /* STABLE */
            }, 8 /* PROPS */, ["onClick"])
          ]),
          createElementVNode("div", _hoisted_20, [
            _cache[44] || (_cache[44] = createElementVNode("div", { class: "textarea-label" }, "背景和需求", -1 /* CACHED */)),
            createVNode(_component_el_input, {
              type: "textarea",
              rows: 8,
              modelValue: $data.backgroundRequirement,
              "onUpdate:modelValue": _cache[20] || (_cache[20] = $event => (($data.backgroundRequirement) = $event)),
              placeholder: "背景和需求说明"
            }, null, 8 /* PROPS */, ["modelValue"])
          ]),
          createElementVNode("div", _hoisted_21, [
            _cache[45] || (_cache[45] = createElementVNode("div", { class: "textarea-label" }, "AI处理结果", -1 /* CACHED */)),
            createVNode(_component_el_input, {
              type: "textarea",
              rows: 10,
              modelValue: $data.aiResult,
              "onUpdate:modelValue": _cache[21] || (_cache[21] = $event => (($data.aiResult) = $event)),
              placeholder: "AI处理结果",
              readonly: ""
            }, null, 8 /* PROPS */, ["modelValue"])
          ])
        ])
      ]),
      _: 1 /* STABLE */
    }, 8 /* PROPS */, ["visible", "before-close"])
  ]))
}
const Page = /*#__PURE__*/_export_sfc(_sfc_main, [['render',_sfc_render],['__scopeId',"data-v-6d5d8646"]]);

export { Page, Page as default };
