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
        nameDisplay: '单行文本',
        displayType: 'string',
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
        displayType: 'text',
        w: 12,
        h: 5,
        span: 12,
        placeholder: '请输入详细描述',
        required: 0
      },
      {
        nameDisplay: '整数数值',
        displayType: 'int',
        w: 12,
        h: 4,
        span: 12,
        defaultValue: 0,
        required: 0
      },
      {
        nameDisplay: '浮点数字',
        displayType: 'float',
        w: 12,
        h: 4,
        span: 12,
        defaultValue: 0.0,
        required: 0
      },
      {
        nameDisplay: '超链接',
        displayType: 'link',
        w: 12,
        h: 4,
        span: 12,
        defaultValue: 'https://',
        placeholder: '请输入链接地址'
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
        nameDisplay: '单选框组',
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
        nameDisplay: '多选框组',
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
        nameDisplay: '开关控制',
        displayType: 'switch',
        w: 12,
        h: 4,
        span: 12,
        defaultValue: true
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
        nameDisplay: '评分',
        displayType: 'rate',
        w: 12,
        h: 4,
        span: 12,
        defaultValue: 5
      },
      {
        nameDisplay: '日期选择',
        displayType: 'date',
        w: 12,
        h: 4,
        span: 12,
        placeholder: '请选择日期'
      }
    ]
  },
  {
    title: '文件与媒体',
    name: 'upload',
    list: [
      {
        nameDisplay: '单文件上传',
        displayType: 'file',
        w: 12,
        h: 4,
        span: 12
      },
      {
        nameDisplay: '多文件上传',
        displayType: 'files',
        w: 12,
        h: 5,
        span: 12
      },
      {
        nameDisplay: '图片上传',
        displayType: 'img',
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
        nameDisplay: '关联模型',
        displayType: 'relate',
        w: 12,
        h: 4,
        span: 12,
        placeholder: '选择关联项'
      },
      {
        nameDisplay: '字典树',
        displayType: 'tree',
        w: 12,
        h: 4,
        span: 12,
        placeholder: '选择分类树节点'
      },
      {
        nameDisplay: '手写签名',
        displayType: 'sign',
        w: 12,
        h: 6,
        span: 12
      },
      {
        nameDisplay: '自增编号',
        displayType: 'autonumber',
        w: 12,
        h: 4,
        span: 12,
        readonly: 1
      }
    ]
  },
  {
    title: '展示与辅助',
    name: 'widget',
    list: [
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
      }
    ]
  }
]
