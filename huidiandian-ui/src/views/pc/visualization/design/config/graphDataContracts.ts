/**
 * 可视化组件数据契约与格式规范配置字典
 * 专供右侧属性面板展示数据结构契约、字段说明及一键复制示例 JSON
 */

export interface FieldContract {
  name: string
  type: string
  required: boolean
  desc: string
}

export interface GraphDataContract {
  title: string
  category: 'G6 图分析' | 'L7 地理空间' | 'S2 交叉透视表'
  shape: string
  sqlTip: string
  fields: FieldContract[]
  sample: Record<string, any> | Array<any>
}

export const GRAPH_DATA_CONTRACTS: Record<string, GraphDataContract> = {
  // 1. 组织架构树
  orgtree: {
    title: '组织架构与层级分解树',
    category: 'G6 图分析',
    shape: '嵌套树形对象 或 平铺自关联记录 (带 parent_id)',
    sqlTip: 'SQL查询建议：SELECT id, name, parent_id, subtitle, badge FROM sys_dept，组件内置平铺自关联转树算法。',
    fields: [
      { name: 'id', type: 'String | Number', required: true, desc: '节点唯一标识' },
      { name: 'name', type: 'String', required: true, desc: '节点主要标题/组织名称 (别名 label)' },
      { name: 'parent_id', type: 'String | Number', required: false, desc: '平铺模式下父级ID (根节点为空或0)' },
      { name: 'subtitle', type: 'String', required: false, desc: '副标题/岗位描述/人员编制等' },
      { name: 'badge', type: 'String', required: false, desc: '右上角状态小角标 (如：核心/重点)' },
      { name: 'children', type: 'Array<Node>', required: false, desc: '嵌套模式下的子节点数组' }
    ],
    sample: {
      id: '1',
      name: '集团总部 / 数字化中心',
      subtitle: '总经办直属',
      badge: '总部',
      children: [
        {
          id: '2',
          name: '技术研发与创新中心',
          subtitle: '负责人: 张架构 / 68人',
          badge: '重点',
          children: [
            { id: '2-1', name: '低代码引擎开发组', subtitle: '核心底座研发 / 22人' },
            { id: '2-2', name: 'AI Agent 与大模型实验室', subtitle: '智能编码与算法 / 18人' }
          ]
        },
        {
          id: '3',
          name: '数字运营中心',
          subtitle: '全国业务运营 / 45人',
          children: [
            { id: '3-1', name: '客户成功部', subtitle: '交付运维 / 25人' }
          ]
        }
      ]
    }
  },

  // 2. 数据血缘追溯图
  datalineage: {
    title: '元数据血缘与影响面追溯图',
    category: 'G6 图分析',
    shape: '有向无环图 (DAG) 对象：{ nodes: [...], edges: [...] }',
    sqlTip: '建议 SQL 分别返回节点列表与依赖边列表，或由图谱数据服务整合返回。',
    fields: [
      { name: 'nodes[].id', type: 'String', required: true, desc: '节点唯一ID' },
      { name: 'nodes[].label', type: 'String', required: true, desc: '节点名称 (如表名/模型名/服务编码)' },
      { name: 'nodes[].type', type: 'String', required: true, desc: '节点分类：table(物理表) / model(模型) / service(数据服务) / page(页面) / menu(菜单)' },
      { name: 'nodes[].subTitle', type: 'String', required: false, desc: '节点补充说明/备注' },
      { name: 'edges[].source', type: 'String', required: true, desc: '依赖起点/上游节点 ID' },
      { name: 'edges[].target', type: 'String', required: true, desc: '依赖终点/下游受影响节点 ID' },
      { name: 'edges[].label', type: 'String', required: false, desc: '关系流向描述 (如：映射/依赖/消费)' }
    ],
    sample: {
      nodes: [
        { id: 't_user', label: 'sys_user', type: 'table', subTitle: '物理表' },
        { id: 'm_user', label: '系统用户模型', type: 'model', subTitle: 'Model: 1001' },
        { id: 's_user', label: 'user_page_list', type: 'service', subTitle: '分页查询' },
        { id: 'p_user', label: '用户管理列表页', type: 'page', subTitle: 'List' }
      ],
      edges: [
        { source: 't_user', target: 'm_user', label: '映射' },
        { source: 'm_user', target: 's_user', label: '依赖' },
        { source: 's_user', target: 'p_user', label: '消费数据' }
      ]
    }
  },

  // 3. 桑基流向分析图
  sankey: {
    title: '业务流向与资金转化桑基图',
    category: 'G6 图分析',
    shape: '流向拓扑对象：{ nodes: [...], links: [...] }',
    sqlTip: 'SQL数据服务返回阶段节点与各分流的流量值 (value)。',
    fields: [
      { name: 'nodes[].id', type: 'String', required: true, desc: '流向阶段节点 ID' },
      { name: 'nodes[].name', type: 'String', required: true, desc: '阶段节点名称' },
      { name: 'nodes[].value', type: 'Number', required: false, desc: '节点总量/输入量' },
      { name: 'links[].source', type: 'String', required: true, desc: '流出源节点 ID' },
      { name: 'links[].target', type: 'String', required: true, desc: '流入目标节点 ID' },
      { name: 'links[].value', type: 'Number', required: true, desc: '该支流的流转数值/资金额/转化量' }
    ],
    sample: {
      nodes: [
        { id: '1', name: '总销售收入', value: 1200 },
        { id: '2', name: '线上电商', value: 700 },
        { id: '3', name: '线下门店', value: 350 },
        { id: '4', name: '产品毛利', value: 680 },
        { id: '5', name: '净利润', value: 360 }
      ],
      links: [
        { source: '1', target: '2', value: 700 },
        { source: '1', target: '3', value: 350 },
        { source: '2', target: '4', value: 420 },
        { source: '3', target: '4', value: 260 },
        { source: '4', target: '5', value: 360 }
      ]
    }
  },

  // 4. 因果鱼骨分析图
  fishbone: {
    title: '质量管理与根因追溯鱼骨图 (5M1E)',
    category: 'G6 图分析',
    shape: '因果归因层级对象：{ problem: "...", causes: [...] }',
    sqlTip: 'SQL 可返回主事故 problem 及按照原因大类 group by 的 items 数组。',
    fields: [
      { name: 'problem', type: 'String', required: true, desc: '鱼头核心问题 / 质量事故现象' },
      { name: 'causes[].category', type: 'String', required: true, desc: '大骨分类名称 (人/机/料/法/环/测)' },
      { name: 'causes[].items', type: 'Array<String>', required: true, desc: '该分类下归纳的具体致因列表' }
    ],
    sample: {
      problem: '系统接口响应延迟突增',
      causes: [
        {
          category: '人员 (Man)',
          items: ['新人压测配置参数过大', '慢SQL审核流程遗漏']
        },
        {
          category: '方法 (Method)',
          items: ['缺乏多级缓存预热策略', '数据库锁粒度过粗']
        },
        {
          category: '机器 (Machine)',
          items: ['从库磁盘 IOPS 达到上限', 'JVM GC 停顿时间过长']
        },
        {
          category: '环境 (Environment)',
          items: ['跨可用区专线出现网络抖动', '突发高并发流量峰值']
        }
      ]
    }
  },

  // 5. 实体画像径向同心圆图
  radialtree: {
    title: '360° 实体画像径向同心圆图',
    category: 'G6 图分析',
    shape: '以中心实体为根节点的嵌套树形对象',
    sqlTip: '返回中心实体为 root，children 按维度分类（资产、合作、财务等）。',
    fields: [
      { name: 'id', type: 'String', required: true, desc: '实体或属性节点 ID' },
      { name: 'name', type: 'String', required: true, desc: '中心实体名称 / 外层属性名称' },
      { name: 'children', type: 'Array<Node>', required: false, desc: '同心圆外圈扩散的下级关联属性' }
    ],
    sample: {
      id: 'root',
      name: '核心大客户 (中国航天科技)',
      children: [
        {
          id: 'c1',
          name: '战略合作协议',
          children: [
            { id: 'c1-1', name: '2026年年度框架' },
            { id: 'c1-2', name: '智慧园区二期' }
          ]
        },
        {
          id: 'c2',
          name: '财务与开票信息',
          children: [
            { id: 'c2-1', name: '已回款 4,800 万' },
            { id: 'c2-2', name: 'AAA 级授信评级' }
          ]
        },
        {
          id: 'c3',
          name: '关键决策人',
          children: [
            { id: 'c3-1', name: '张副总裁 (决策者)' },
            { id: 'c3-2', name: '李总工 (技术选型)' }
          ]
        }
      ]
    }
  },

  // 6. 股权穿透与实体聚类图
  clustergraph: {
    title: '集团股权穿透与实体聚类图谱',
    category: 'G6 图分析',
    shape: '带聚类标识的网络图对象：{ nodes: [...], edges: [...] }',
    sqlTip: '节点字段中携带 cluster 分组键，边字段携带 percent 持股比例。',
    fields: [
      { name: 'nodes[].id', type: 'String', required: true, desc: '企业/主体唯一ID' },
      { name: 'nodes[].label', type: 'String', required: true, desc: '企业/实体全称' },
      { name: 'nodes[].cluster', type: 'String', required: true, desc: '所属板块分组键：head(总部) / finance(金融) / industry(智造) / technology(科技) / overseas(海外)' },
      { name: 'nodes[].isCore', type: 'Boolean', required: false, desc: '是否为控股母体核心' },
      { name: 'edges[].source', type: 'String', required: true, desc: '持股方主体 ID' },
      { name: 'edges[].target', type: 'String', required: true, desc: '被持股方主体 ID' },
      { name: 'edges[].percent', type: 'Number', required: false, desc: '持股比例数值 (如 72 代表 72%)' },
      { name: 'edges[].label', type: 'String', required: false, desc: '控制关系标签 (如：全资控股、实际控制)' }
    ],
    sample: {
      nodes: [
        { id: '1', label: '惠点点集团控股', cluster: 'head', isCore: true },
        { id: '2', label: '惠点点金控投资', cluster: 'finance' },
        { id: '3', label: '智造工业机器人', cluster: 'industry' },
        { id: '4', label: '云计算与AI实验室', cluster: 'technology' }
      ],
      edges: [
        { source: '1', target: '2', label: '全资控股', percent: 100 },
        { source: '1', target: '3', label: '控股', percent: 72 },
        { source: '1', target: '4', label: '全资控股', percent: 100 }
      ]
    }
  },

  // 7. 推进流水线状态图
  pipeline: {
    title: '业务推进与交付流水线状态图',
    category: 'G6 图分析',
    shape: '顺序阶段任务记录数组：Array<Step>',
    sqlTip: 'SQL 可直接按阶段序号排序返回：SELECT id, stage, title, status, duration FROM ... ORDER BY seq',
    fields: [
      { name: 'id', type: 'String', required: true, desc: '阶段任务唯一ID' },
      { name: 'stage', type: 'String', required: true, desc: '阶段标识 (如：01. 源码检测)' },
      { name: 'title', type: 'String', required: true, desc: '阶段核心任务描述' },
      { name: 'status', type: 'String', required: true, desc: '执行状态：success (成功) / running (执行中) / pending (待触发) / failed (失败)' },
      { name: 'duration', type: 'String', required: false, desc: '执行耗时或进度说明 (如：45秒、运行中 30s)' }
    ],
    sample: [
      { id: '1', stage: '01. 源码检测', title: 'Sonar 代码质量门禁', status: 'success', duration: '45秒' },
      { id: '2', stage: '02. 单元测试', title: 'Maven 自动化回归测试', status: 'success', duration: '2分10秒' },
      { id: '3', stage: '03. 镜像构建', title: 'Docker 镜像打包上传', status: 'success', duration: '1分25秒' },
      { id: '4', stage: '04. 安全巡检', title: '依赖漏洞与容器扫描', status: 'running', duration: '运行中 30s' },
      { id: '5', stage: '05. 预发部署', title: 'K8s 准生产集群部署', status: 'pending', duration: '待执行' }
    ]
  },

  // 8. 物流干线飞线图
  flylinemap: {
    title: '全国物流供应链干线飞线图',
    category: 'L7 地理空间',
    shape: '地理坐标点位与跨区连线对象：{ points: [...], lines: [...] }',
    sqlTip: '返回城市经纬度 points 列表及跨省市调度干线 lines 列表。',
    fields: [
      { name: 'points[].name', type: 'String', required: true, desc: '枢纽城市名称' },
      { name: 'points[].lng', type: 'Number', required: true, desc: '城市中心点经度' },
      { name: 'points[].lat', type: 'Number', required: true, desc: '城市中心点纬度' },
      { name: 'lines[].fromName', type: 'String', required: true, desc: '调度起点城市' },
      { name: 'lines[].toName', type: 'String', required: true, desc: '调度终点城市' },
      { name: 'lines[].from', type: '[lng, lat]', required: true, desc: '起点坐标数组 [经度, 纬度]' },
      { name: 'lines[].to', type: '[lng, lat]', required: true, desc: '终点坐标数组 [经度, 纬度]' },
      { name: 'lines[].value', type: 'Number', required: false, desc: '调拨干线运力/频次' }
    ],
    sample: {
      points: [
        { name: '北京总部枢纽', lng: 116.4074, lat: 39.9042 },
        { name: '上海中心仓', lng: 121.4737, lat: 31.2304 },
        { name: '深圳湾集散中心', lng: 114.0579, lat: 22.5431 },
        { name: '成都西南基地', lng: 104.0668, lat: 30.5728 }
      ],
      lines: [
        { fromName: '北京', toName: '上海', from: [116.4074, 39.9042], to: [121.4737, 31.2304], value: 120 },
        { fromName: '北京', toName: '深圳', from: [116.4074, 39.9042], to: [114.0579, 22.5431], value: 95 },
        { fromName: '深圳', toName: '成都', from: [114.0579, 22.5431], to: [104.0668, 30.5728], value: 65 }
      ]
    }
  },

  // 9. 空间热力密度图
  heatmap: {
    title: '城市空间订单与业务热力密度图',
    category: 'L7 地理空间',
    shape: '热力坐标散点记录数组：Array<{ lng, lat, count }>',
    sqlTip: 'SQL查询建议：SELECT longitude AS lng, latitude AS lat, order_count AS count FROM biz_store_stat',
    fields: [
      { name: 'lng', type: 'Number', required: true, desc: '地点坐标经度 (Longitude)' },
      { name: 'lat', type: 'Number', required: true, desc: '地点坐标纬度 (Latitude)' },
      { name: 'count', type: 'Number', required: true, desc: '热力权重数值 / 订单密度 / 人流量' }
    ],
    sample: [
      { lng: 116.3974, lat: 39.9092, count: 95 },
      { lng: 116.4174, lat: 39.9192, count: 88 },
      { lng: 116.4674, lat: 39.9142, count: 120 },
      { lng: 116.3104, lat: 39.9822, count: 135 },
      { lng: 116.4864, lat: 39.9982, count: 125 }
    ]
  },

  // 10. S2 多维交叉透视表
  pivotsheet: {
    title: '多维业务交叉分析指标透视表',
    category: 'S2 交叉透视表',
    shape: 'S2 交叉透视配置对象：{ fields: { rows, columns, values }, meta: [...], data: [...] }',
    sqlTip: 'data 为明细记录行平铺数组；组件自动按 rows 行维度与 columns 列维度进行交叉重组并求和汇总。',
    fields: [
      { name: 'fields.rows', type: 'Array<String>', required: true, desc: '行维度字段名列表 (如：["province", "city"])' },
      { name: 'fields.columns', type: 'Array<String>', required: true, desc: '列维度字段名列表 (如：["category"])' },
      { name: 'fields.values', type: 'Array<String>', required: true, desc: '度量指标数值字段名列表 (如：["sales", "profit"])' },
      { name: 'meta', type: 'Array<{ field, name }>', required: false, desc: '字段中文别名对照字典' },
      { name: 'data', type: 'Array<Object>', required: true, desc: '平铺明细数据记录集' }
    ],
    sample: {
      fields: {
        rows: ['province', 'city'],
        columns: ['category'],
        values: ['sales', 'profit']
      },
      meta: [
        { field: 'province', name: '省份' },
        { field: 'city', name: '城市' },
        { field: 'category', name: '产品品类' },
        { field: 'sales', name: '销售总额(万元)' },
        { field: 'profit', name: '净利润(万元)' }
      ],
      data: [
        { province: '北京市', city: '海淀区', category: '智能硬件', sales: 1250, profit: 380 },
        { province: '北京市', city: '海淀区', category: '云原生服务', sales: 1820, profit: 720 },
        { province: '上海市', city: '浦东新区', category: '智能硬件', sales: 1680, profit: 490 },
        { province: '广东省', city: '深圳市', category: '云原生服务', sales: 1950, profit: 790 }
      ]
    }
  },

  // 11. 实体关联拓扑力导向图
  relationgraph: {
    title: '实体关联网络与穿透分析',
    category: 'G6 图分析',
    shape: '实体网络拓扑对象：{ nodes: [...], edges: [...] }',
    sqlTip: 'SQL 分别提供实体节点列表与关联边列表。',
    fields: [
      { name: 'nodes[].id', type: 'String', required: true, desc: '实体唯一标识' },
      { name: 'nodes[].label', type: 'String', required: true, desc: '实体名称' },
      { name: 'nodes[].type', type: 'String', required: false, desc: '实体类型：person(人) / company(企业) / asset(资产) / event(事件)' },
      { name: 'nodes[].size', type: 'Number', required: false, desc: '节点圆形直径大小 (默认 38)' },
      { name: 'edges[].source', type: 'String', required: true, desc: '关联起点实体 ID' },
      { name: 'edges[].target', type: 'String', required: true, desc: '关联终点实体 ID' },
      { name: 'edges[].label', type: 'String', required: false, desc: '关联关系描述 (如：持股 42%、实际控制)' },
      { name: 'edges[].weight', type: 'Number', required: false, desc: '关系权重粗细 (1 ~ 5)' }
    ],
    sample: {
      nodes: [
        { id: 'c1', label: '未来数字科技公司', type: 'company', size: 52 },
        { id: 'p1', label: '张总 (法定代表人)', type: 'person', size: 42 },
        { id: 'p2', label: '李董事 (大股东)', type: 'person', size: 38 },
        { id: 'a1', label: '低代码引擎核心专利', type: 'asset', size: 36 }
      ],
      edges: [
        { source: 'p1', target: 'c1', label: '法人/实际控制', weight: 3 },
        { source: 'p2', target: 'c1', label: '持股 42%', weight: 2.5 },
        { source: 'c1', target: 'a1', label: '专利持有者', weight: 1 }
      ]
    }
  }
}
