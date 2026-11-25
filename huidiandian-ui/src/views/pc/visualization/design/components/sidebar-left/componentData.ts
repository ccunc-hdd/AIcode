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
        nameDisplay: '图片上传',
        displayType: 'image-upload',
        w: 12,
        h: 5,
        span: 12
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
          detailFields: []
        }
      }
    ]
  }
]
