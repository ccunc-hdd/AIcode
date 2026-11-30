import type { ComponentItem } from '../../types/designer'

export interface ComponentCategory {
  title: string
  name: string
  icon?: string
  list: Partial<ComponentItem>[]
}

export const defaultComponentCategories: ComponentCategory[] = [
  {
    title: '布局容器',
    name: 'layout',
    list: [
      {
        nameDisplay: '画布',
        displayType: 'canvas',
        w: 24,
        h: 8,
        formCol: false,
        style: { 'background-color': '#ffffff', 'box-shadow': '0 2px 12px 0 rgba(0,0,0,0.06)', 'border-radius': '6px', padding: '15px' },
        props: { bodyHeight: 200 },
        children: []
      },
      {
        nameDisplay: '标签页',
        displayType: 'tabs',
        w: 24,
        h: 8,
        formCol: false,
        activeTab: 'tab1',
        tabs: [
          { label: '页签一', name: 'tab1', children: [] },
          { label: '页签二', name: 'tab2', children: [] }
        ]
      },
      {
        nameDisplay: '卡片容器',
        displayType: 'cards',
        w: 12,
        h: 6,
        formCol: false,
        props: { header: '卡片标题', shadow: 'always' },
        style: { 'background-color': '#ffffff', 'border-radius': '6px' },
        children: []
      },
      {
        nameDisplay: '折叠面板',
        displayType: 'collapse',
        w: 24,
        h: 6,
        formCol: false,
        props: { title: '面板标题' },
        children: []
      }
    ]
  },
  {
    title: '输入组件',
    name: 'input',
    list: [
      {
        nameDisplay: '文本',
        displayType: 'input',
        w: 12,
        h: 4,
        span: 12,
        placeholder: '请输入内容',
        required: 0,
        disabled: 0,
        readonly: 0
      },
      {
        nameDisplay: '多行文本',
        displayType: 'textarea',
        w: 12,
        h: 5,
        span: 12,
        placeholder: '请输入详细内容',
        required: 0
      },
      {
        nameDisplay: '数字',
        displayType: 'input-number',
        w: 12,
        h: 4,
        span: 12,
        defaultValue: 0,
        required: 0
      },
      {
        nameDisplay: '富文本',
        displayType: 'editor',
        w: 24,
        h: 8,
        span: 24,
        placeholder: '请输入富文本内容',
        required: 0
      },
      {
        nameDisplay: '说明字段',
        displayType: 'remark',
        w: 24,
        h: 3,
        span: 24,
        defaultValue: '这是一段业务说明提示文字'
      },
      {
        nameDisplay: '文本链接',
        displayType: 'link',
        w: 12,
        h: 3,
        span: 12,
        defaultValue: '点击跳转查看详情',
        props: { text: '点击跳转查看详情', href: 'https://', target: '_blank', underline: true, type: 'primary' }
      },
      {
        nameDisplay: '关键词标签',
        displayType: 'keywords',
        w: 12,
        h: 4,
        span: 12,
        defaultValue: ['研发', '重点', '协同'],
        props: { placeholder: '输入标签后回车', tagType: 'primary', effect: 'light' }
      },
      {
        nameDisplay: '图形验证码',
        displayType: 'captcha',
        w: 12,
        h: 4,
        span: 12,
        placeholder: '请输入4位验证码',
        props: { codeLength: 4 }
      },
      {
        nameDisplay: '自动编号',
        displayType: 'autonumber',
        w: 12,
        h: 4,
        span: 12,
        readonly: 1,
        placeholder: '系统按规则自动生成',
        props: { prefix: 'ORD', datePattern: 'YYYYMMDD', digits: 4 }
      }
    ]
  },
  {
    title: '选择组件',
    name: 'select',
    list: [
      {
        nameDisplay: '下拉选择',
        displayType: 'select',
        w: 12,
        h: 4,
        span: 12,
        placeholder: '请选择',
        optionsArray: [
          { label: '选项一', value: '1' },
          { label: '选项二', value: '2' }
        ]
      },
      {
        nameDisplay: '单选框',
        displayType: 'radio',
        w: 12,
        h: 4,
        span: 12,
        defaultValue: '1',
        optionsArray: [
          { label: '男', value: '1' },
          { label: '女', value: '2' }
        ]
      },
      {
        nameDisplay: '复选框',
        displayType: 'checkbox',
        w: 12,
        h: 4,
        span: 12,
        defaultValue: [],
        optionsArray: [
          { label: '选项A', value: 'A' },
          { label: '选项B', value: 'B' }
        ]
      },
      {
        nameDisplay: '级联选择器',
        displayType: 'cascader',
        w: 12,
        h: 4,
        span: 12,
        placeholder: '请选择分类层级'
      },
      {
        nameDisplay: '开关',
        displayType: 'switch',
        w: 12,
        h: 4,
        span: 12,
        defaultValue: true
      },
      {
        nameDisplay: '评分',
        displayType: 'rate',
        w: 12,
        h: 4,
        span: 12,
        defaultValue: 5
      },
      {
        nameDisplay: '滑块',
        displayType: 'slider',
        w: 12,
        h: 4,
        span: 12,
        defaultValue: 50
      },
      {
        nameDisplay: '颜色选择器',
        displayType: 'color-picker',
        w: 12,
        h: 4,
        span: 12,
        defaultValue: '#409EFF'
      },
      {
        nameDisplay: '穿梭框',
        displayType: 'transfer',
        w: 24,
        h: 8,
        span: 24
      },
      {
        nameDisplay: '日期',
        displayType: 'date-picker',
        w: 12,
        h: 4,
        span: 12,
        placeholder: '请选择日期'
      },
      {
        nameDisplay: '时间选择',
        displayType: 'time-picker',
        w: 12,
        h: 4,
        span: 12,
        placeholder: '请选择时间'
      },
      {
        nameDisplay: '时间点选择',
        displayType: 'time-select',
        w: 12,
        h: 4,
        span: 12,
        placeholder: '请选择固定时间点'
      },
      {
        nameDisplay: '进度条',
        displayType: 'progress',
        w: 12,
        h: 4,
        span: 12,
        defaultValue: 68,
        props: { type: 'line', strokeWidth: 14, status: 'primary', showText: true }
      }
    ]
  },
  {
    title: '文件与媒体',
    name: 'upload',
    list: [
      {
        nameDisplay: '文件上传',
        displayType: 'upload',
        w: 12,
        h: 4,
        span: 12
      },
      {
        nameDisplay: '多附件上传',
        displayType: 'files',
        w: 12,
        h: 5,
        span: 12,
        props: { limit: 5 }
      },
      {
        nameDisplay: '图片上传',
        displayType: 'image-upload',
        w: 12,
        h: 5,
        span: 12
      },
      {
        nameDisplay: '多图片上传',
        displayType: 'imgs',
        w: 12,
        h: 5,
        span: 12,
        props: { limit: 9 }
      },
      {
        nameDisplay: '电子签名',
        displayType: 'sign',
        w: 12,
        h: 5,
        span: 12,
        props: { penColor: '#000000', lineWidth: 2 }
      },
      {
        nameDisplay: '音频',
        displayType: 'audio',
        w: 12,
        h: 4,
        span: 12
      },
      {
        nameDisplay: '视频',
        displayType: 'video',
        w: 12,
        h: 5,
        span: 12
      }
    ]
  },
  {
    title: '业务与关联',
    name: 'business',
    list: [
      {
        nameDisplay: '相关字段',
        displayType: 'input-relate',
        w: 12,
        h: 4,
        span: 12,
        placeholder: '点击选择关联数据'
      },
      {
        nameDisplay: '相关用户',
        displayType: 'relate-user',
        w: 12,
        h: 4,
        span: 12,
        placeholder: '请选择用户'
      },
      {
        nameDisplay: '所属部门',
        displayType: 'relate-dept',
        w: 12,
        h: 4,
        span: 12,
        placeholder: '请选择部门'
      },
      {
        nameDisplay: '城市选择',
        displayType: 'city-select',
        w: 12,
        h: 4,
        span: 12,
        placeholder: '请选择省/市/区'
      },
      {
        nameDisplay: '地图',
        displayType: 'map',
        w: 12,
        h: 4,
        span: 12,
        placeholder: '点击在地图上选点'
      },
      {
        nameDisplay: '公式计算',
        displayType: 'formula',
        w: 12,
        h: 4,
        span: 12,
        readonly: 1,
        placeholder: '公式计算结果',
        props: { expression: '单价 * 数量 * (1 - 折扣/100)' }
      },
      {
        nameDisplay: '二维码/条码',
        displayType: 'qrcode',
        w: 12,
        h: 5,
        span: 12,
        props: { codeType: 'qrcode', value: 'SYS-SN-20261125', width: 120 }
      },
      {
        nameDisplay: '树形控件',
        displayType: 'tree',
        w: 12,
        h: 6,
        span: 12,
        props: { showCheckbox: false, defaultExpandAll: true }
      },
      {
        nameDisplay: '导航菜单',
        displayType: 'menu',
        w: 24,
        h: 4,
        span: 24,
        props: {
          mode: 'horizontal',
          menuItems: [
            { label: '综合大屏', index: '1' },
            { label: '业务大厅', index: '2' },
            { label: '审批中心', index: '3' },
            { label: '统计报表', index: '4' }
          ]
        }
      }
    ]
  },
  {
    title: '展示与辅助',
    name: 'widget',
    list: [
      {
        nameDisplay: '自定义循环体',
        displayType: 'custom',
        w: 24,
        h: 9,
        span: 24,
        formCol: false,
        props: {
          title: '自定义动态循环流',
          dataSourceMode: 'mock',
          serviceCode: '',
          columns: 3,
          gap: 12,
          loopTemplate: `<div style="background:#ffffff; border:1px solid #e2e8f0; border-radius:8px; padding:12px; box-shadow:0 1px 3px rgba(0,0,0,0.05);">
  <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:8px;">
    <span style="font-weight:600; color:#1e293b; font-size:14px;">{{ item.title }}</span>
    <span style="background:#eff6ff; color:#2563eb; font-size:11px; padding:2px 8px; border-radius:12px; font-weight:500;">{{ item.status }}</span>
  </div>
  <p style="color:#64748b; font-size:12px; margin:4px 0 10px 0; line-height:1.5;">{{ item.description }}</p>
  <div style="font-size:11px; color:#94a3b8; display:flex; justify-content:space-between; border-top:1px dashed #f1f5f9; padding-top:8px;">
    <span>👤 负责人: {{ item.author }}</span>
    <span>📅 {{ item.date }}</span>
  </div>
</div>`,
          mockDataJson: `[
  {
    "title": "数字化运营协同平台",
    "status": "进行中",
    "description": "全要素态势感知与跨部门智能协同大屏",
    "author": "张项目经理",
    "date": "2026-11-20"
  },
  {
    "title": "供应链全干线跟踪",
    "status": "已办结",
    "description": "全国仓储干线流转与配送实时调度看板",
    "author": "李供应链总监",
    "date": "2026-11-22"
  },
  {
    "title": "全生命周期质量溯源",
    "status": "待审核",
    "description": "批次工序根因鱼骨图与质检合格率监控",
    "author": "王质量工程师",
    "date": "2026-11-25"
  }
]`
        }
      },

      {
        nameDisplay: '操作按钮组',
        displayType: 'buttons',
        w: 12,
        h: 4,
        span: 12,
        props: { text: '查询' }
      },
      {
        nameDisplay: '分割线',
        displayType: 'divider',
        w: 24,
        h: 2,
        span: 24
      },
      {
        nameDisplay: '提示警告',
        displayType: 'alert',
        w: 24,
        h: 3,
        span: 24,
        props: { title: '这是一条操作提示', type: 'info' }
      },
      {
        nameDisplay: '指标统计卡',
        displayType: 'matrix',
        w: 6,
        h: 4,
        span: 6,
        props: { title: '访问总量', value: 9988 }
      },
      {
        nameDisplay: '走马灯轮播',
        displayType: 'carousel',
        w: 12,
        h: 7,
        span: 12,
        props: { height: 180, interval: 3500, autoplay: true }
      },
      {
        nameDisplay: '图片展板',
        displayType: 'img2',
        w: 6,
        h: 5,
        span: 6,
        props: {
          src: 'https://images.unsplash.com/photo-1551288049-bebda4e38f71?w=500&auto=format&fit=crop&q=60',
          fit: 'cover',
          alt: '可视化展示图'
        }
      },
      {
        nameDisplay: '步骤条',
        displayType: 'steps',
        w: 24,
        h: 3,
        span: 24,
        props: {
          active: 1,
          finishStatus: 'success',
          steps: [
            { title: '填写申请', desc: '业务数据登记' },
            { title: '部门审核', desc: '业务主管初审' },
            { title: '领导签批', desc: '分管领导会签' },
            { title: '办结归档', desc: '流程完结存档' }
          ]
        }
      },
      {
        nameDisplay: '时间线',
        displayType: 'timeline',
        w: 8,
        h: 6,
        span: 8,
        props: {
          activities: [
            { timestamp: '10:00', content: '创建工单申请', type: 'primary' },
            { timestamp: '11:30', content: '主管审核通过', type: 'success' },
            { timestamp: '14:20', content: '执行人处理中', type: 'warning' }
          ]
        }
      },
      {
        nameDisplay: '面包屑导航',
        displayType: 'breadcrumb',
        w: 24,
        h: 2,
        span: 24,
        props: {
          separator: '/',
          items: ['首页', '运营看板', '实时态势']
        }
      },
      {
        nameDisplay: '徽标标记',
        displayType: 'badge',
        w: 6,
        h: 3,
        span: 6,
        props: { value: 12, max: 99, type: 'danger', isDot: false }
      },
      {
        nameDisplay: '搜索框',
        displayType: 'searchInput',
        w: 12,
        h: 3,
        span: 12,
        props: { placeholder: '全站综合检索...', buttonText: '搜索' }
      },
      {
        nameDisplay: 'Iframe网页',
        displayType: 'iframe',
        w: 24,
        h: 8,
        span: 24,
        props: { src: 'https://cn.bing.com', height: 260 }
      },
      {
        nameDisplay: '模态弹窗',
        displayType: 'dialog',
        w: 6,
        h: 3,
        span: 6,
        props: { buttonText: '弹出详情模态框', title: '详情查看窗口', width: '50%' }
      },
      {
        nameDisplay: '电话呼叫',
        displayType: 'phone',
        w: 6,
        h: 3,
        span: 6,
        props: { phoneNumber: '400-888-9999', text: '拨打服务热线' }
      },
      {
        nameDisplay: '快捷短信',
        displayType: 'sms',
        w: 6,
        h: 3,
        span: 6,
        props: { text: '发送通知短信' }
      },
      {
        nameDisplay: '门户顶部导航',
        displayType: 'theader',
        w: 24,
        h: 3,
        span: 24,
        props: { logoText: '数字化业务协同运营门户' }
      },
      {
        nameDisplay: '门户页脚',
        displayType: 'tfooter',
        w: 24,
        h: 3,
        span: 24,
        props: { copyright: '© 2026 数字化运营协同平台 版权所有' }
      },
      {
        nameDisplay: '内嵌登录框',
        displayType: 'loginAndRegister',
        w: 8,
        h: 7,
        span: 8,
        props: { title: '用户身份验证登录' }
      }
    ]
  },
  {
    title: '图表组件',
    name: 'charts',
    list: [
      {
        nameDisplay: '柱状统计图',
        displayType: 'barchart',
        w: 12,
        h: 8,
        span: 12,
        props: { title: '柱状图统计' }
      },
      {
        nameDisplay: '趋势折线图',
        displayType: 'linechart',
        w: 12,
        h: 8,
        span: 12,
        props: { title: '月度趋势' }
      },
      {
        nameDisplay: '占比饼图',
        displayType: 'piechart',
        w: 12,
        h: 8,
        span: 12,
        props: { title: '类别占比' }
      },
      {
        nameDisplay: '雷达评估图',
        displayType: 'radarchart',
        w: 12,
        h: 8,
        span: 12,
        props: { title: '多维综合能力评估' }
      },
      {
        nameDisplay: '分布散点图',
        displayType: 'scatterchart',
        w: 12,
        h: 8,
        span: 12,
        props: { title: '样本相关性分布' }
      }
    ]
  },
  {
    title: '流程与规则',
    name: 'flow',
    list: [
      {
        nameDisplay: '工作流进度',
        displayType: 'audit',
        w: 24,
        h: 4,
        span: 24,
        props: {
          currentStep: 2,
          steps: ['提交申请', '部门审批', '财务复核', '办结归档']
        }
      },
      {
        nameDisplay: '审核待办列表',
        displayType: 'task',
        w: 24,
        h: 6,
        span: 24,
        props: { title: '我的待办审批任务' }
      },
      {
        nameDisplay: '业务规则',
        displayType: 'rule',
        w: 12,
        h: 4,
        span: 12,
        props: { ruleName: '表单校验与联动规则' }
      },
      {
        nameDisplay: '空间资源网格',
        displayType: 'spaceResource',
        w: 24,
        h: 8,
        span: 24,
        props: { title: '空间网格资源占用视图' }
      },
      {
        nameDisplay: '时间资源排程',
        displayType: 'timeResource',
        w: 24,
        h: 8,
        span: 24,
        props: { title: '日程排期时间甘特图' }
      }
    ]
  },
  {
    title: '图谱与图分析',
    name: 'graphs',
    list: [
      {
        nameDisplay: '组织架构树',
        displayType: 'orgtree',
        w: 24,
        h: 12,
        span: 24,
        props: {
          title: '组织架构与层级分解图',
          direction: 'TB',
          height: 480
        }
      },
      {
        nameDisplay: '数据血缘追溯',
        displayType: 'datalineage',
        w: 24,
        h: 12,
        span: 24,
        props: {
          title: '低代码元数据与数据血缘影响面追溯',
          height: 480
        }
      },
      {
        nameDisplay: '关系网络图',
        displayType: 'relationgraph',
        w: 24,
        h: 12,
        span: 24,
        props: {
          title: '实体关联网络与穿透分析',
          height: 480
        }
      },
      {
        nameDisplay: '桑基流向图',
        displayType: 'sankey',
        w: 24,
        h: 12,
        span: 24,
        props: {
          title: '业务流向与资金转化桑基图',
          height: 480
        }
      },
      {
        nameDisplay: '因果鱼骨图',
        displayType: 'fishbone',
        w: 24,
        h: 12,
        span: 24,
        props: {
          title: '质量管理与根因追溯鱼骨图',
          height: 480
        }
      },
      {
        nameDisplay: '实体径向图',
        displayType: 'radialtree',
        w: 24,
        h: 12,
        span: 24,
        props: {
          title: '360° 核心资产与客户画像同心圆图',
          height: 520
        }
      },
      {
        nameDisplay: '股权聚类图',
        displayType: 'clustergraph',
        w: 24,
        h: 12,
        span: 24,
        props: {
          title: '集团股权穿透与实体聚类图谱',
          height: 500
        }
      },
      {
        nameDisplay: '推进流水线',
        displayType: 'pipeline',
        w: 24,
        h: 10,
        span: 24,
        props: {
          title: '业务流转与交付流水线状态图',
          height: 420
        }
      },
      {
        nameDisplay: '干线飞线图',
        displayType: 'flylinemap',
        w: 24,
        h: 12,
        span: 24,
        props: {
          title: '全国物流供应链干线飞线图',
          height: 500
        }
      },
      {
        nameDisplay: '空间热力图',
        displayType: 'heatmap',
        w: 24,
        h: 12,
        span: 24,
        props: {
          title: '城市空间订单与业务热力密度图',
          height: 500
        }
      },
      {
        nameDisplay: '多维透视表',
        displayType: 'pivotsheet',
        w: 24,
        h: 11,
        span: 24,
        props: {
          title: '多维业务交叉分析指标透视表',
          height: 460
        }
      }
    ]
  },
  {
    title: '数据列表',
    name: 'datalist',
    list: [
      {
        nameDisplay: '数据列表',
        displayType: 'datalist',
        w: 24,
        h: 10,
        span: 24,
        formCol: false,
        props: {
          title: '数据列表',
          listStyle: 'table',
          dataSourceMode: 'service',
          height: 360,
          params: {},
          queryBodyList: [],
          titleField: 'title',
          subtitleField: 'subtitle',
          imageField: 'image',
          contentField: 'content',
          dateField: 'date',
          taskNameField: 'taskName',
          startDateField: 'startDate',
          endDateField: 'endDate',
          progressField: 'progress',
          lngField: 'lng',
          latField: 'lat',
          iconField: 'icon',
          iconMap: {},
          columns: [],
          detailFields: [],
          showActions: false,
          editRoute: '',
          tableName: ''
        }
      }
    ]
  }
]

/**
 * 字段组件中文展示名映射
 */
export const componentNameMap: Record<string, string> = {
  input: '单行文本',
  string: '单行文本',
  textarea: '多行文本',
  text: '多行文本',
  clob: '多行文本',
  'input-number': '数字',
  number: '数字',
  int: '数字',
  float: '数字',
  decimal: '数字',
  editor: '富文本',
  remark: '说明字段',
  link: '文本链接',
  keywords: '关键词标签',
  captcha: '图形验证码',
  autonumber: '自动编号',
  select: '下拉选择',
  radio: '单选框',
  checkbox: '复选框',
  'checkbox-group': '复选框',
  cascader: '级联选择',
  switch: '开关',
  rate: '评分',
  star: '评分',
  slider: '滑块',
  'color-picker': '颜色选择',
  color: '颜色选择',
  transfer: '穿梭框',
  'date-picker': '日期',
  date: '日期',
  datetime: '日期时间',
  'time-picker': '时间选择',
  'time-select': '时间点选择',
  progress: '进度条',
  upload: '文件上传',
  file: '文件上传',
  files: '多附件上传',
  'image-upload': '图片上传',
  img: '图片上传',
  imgs: '多图片上传',
  sign: '电子签名',
  audio: '音频',
  video: '视频',
  'input-relate': '相关字段',
  relate: '相关字段',
  'relate-user': '人员选择',
  user: '人员选择',
  'relate-dept': '部门选择',
  dept: '部门选择',
  'city-select': '城市选择',
  city: '城市选择',
  map: '地图',
  formula: '公式计算',
  qrcode: '二维码/条码',
  tree: '树形控件'
}

/**
 * 根据 displayType 或组件类型获取组件中文名称
 */
export function getComponentDisplayName(type: string | undefined): string {
  if (!type) return '单行文本'
  const key = String(type).trim().toLowerCase()
  return componentNameMap[key] || type
}

/**
 * 根据 displayType 获取设计器组件库中的预设原型对象
 */
export function getComponentPreset(type: string | undefined): Partial<ComponentItem> | null {
  if (!type) return null
  const key = String(type).trim().toLowerCase()
  for (const cat of defaultComponentCategories) {
    for (const item of cat.list) {
      if (item.displayType && item.displayType.toLowerCase() === key) {
        return JSON.parse(JSON.stringify(item))
      }
    }
  }
  // 别名尝试查找
  const aliasMap: Record<string, string> = {
    string: 'input',
    text: 'textarea',
    clob: 'textarea',
    int: 'input-number',
    float: 'input-number',
    number: 'input-number',
    date: 'date-picker',
    file: 'upload',
    img: 'image-upload',
    star: 'rate',
    user: 'relate-user',
    dept: 'relate-dept'
  }
  const aliasKey = aliasMap[key]
  if (aliasKey) {
    for (const cat of defaultComponentCategories) {
      for (const item of cat.list) {
        if (item.displayType && item.displayType.toLowerCase() === aliasKey) {
          return JSON.parse(JSON.stringify(item))
        }
      }
    }
  }
  return null
}

