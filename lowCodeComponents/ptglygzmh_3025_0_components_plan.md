# ptglygzmh_3025_0 组件抽离设计思路

> 页面：平台管理员工作门户（超级管理员运维与监管总控台）
> 生成时间：2026-08-11

---

## 一、组件概览

| 序号 | 组件名称 | 功能说明 | 可复用场景 |
|------|---------|---------|-----------|
| 1 | `StatsCardGroup` | 统计指标卡片组，横向排列多个核心指标卡片 | 任何需要展示多维度统计数据的仪表板/概览页 |
| 2 | `PendingApprovalList` | 待审核事项聚合列表，按类型分组，支持通过/驳回操作 | 审核中心、审批管理、工单处理等场景 |
| 3 | `SystemMonitorPanel` | 系统监控面板，展示活跃用户数、存储使用率等运维指标 | 运维监控大屏、系统健康检查面板 |
| 4 | `LatestNewsPanel` | 最新资讯列表，展示最近发布的公告/资讯 | 首页资讯模块、内容管理预览 |
| 5 | `TrendLineChart` | 近30天趋势折线图，展示多维度数据变化 | 数据分析页、业务增长趋势展示 |
| 6 | `ResourcePieChart` | 资源分布饼图，展示各资源类型占比 | 资源统计、分类占比分析 |
| 7 | `EnterpriseBarChart` | 企业/学员数量排行柱状图 Top N | 排行榜、Top N 统计展示 |
| 8 | `CertUsageRanking` | 证书模板使用排行列表，带排名序号和渐变样式 | 排行榜、使用统计 Top N |
| 9 | `PortalSidebar` | 左侧导航栏，包含子系统入口、快捷管理入口、系统状态 | 多子系统门户、管理后台导航 |

---

## 二、组件 Props / Events / Slots 设计

### 1. StatsCardGroup

```vue
<StatsCardGroup :cards="statsCards" @card-click="handleCardClick" />
```

**Props:**
| 属性 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| cards | Array<StatCard> | 是 | [] | 卡片数据数组 |
| loading | Boolean | 否 | false | 加载状态 |
| columns | Number | 否 | 6 | 每行列数 |

**Events:**
| 事件名 | 参数 | 说明 |
|--------|------|------|
| card-click | card: StatCard | 点击卡片时触发 |

**StatCard 类型定义:**
```ts
interface StatCard {
  key: string           // 唯一标识
  label: string         // 卡片标题
  value: number         // 数值
  growth?: number       // 增长率（可选）
  icon: string          // Element Plus 图标组件名
  color: string         // CSS 渐变颜色
}
```

### 2. PendingApprovalList

```vue
<PendingApprovalList 
  :groups="approvalGroups" 
  :loading="loading"
  @approve="handleApprove" 
  @reject="handleReject" 
/>
```

**Props:**
| 属性 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| groups | Array<ApprovalGroup> | 是 | [] | 按类型分组的待审核数据 |
| loading | Boolean | 否 | false | 加载状态 |
| accordion | Boolean | 否 | true | 手风琴模式 |

**Events:**
| 事件名 | 参数 | 说明 |
|--------|------|------|
| approve | { type, id, item } | 点击通过按钮 |
| reject | { type, id, item } | 点击驳回按钮 |

**ApprovalGroup 类型定义:**
```ts
interface ApprovalGroup {
  type: string          // 申请类型标识
  typeName: string      // 申请类型名称
  items: ApprovalItem[] // 申请项列表
}

interface ApprovalItem {
  id: number            // 记录ID
  title: string         // 标题
  apply_desc?: string   // 申请说明
  user_id: number       // 申请人ID
  create_time: string   // 申请时间
}
```

### 3. SystemMonitorPanel

```vue
<SystemMonitorPanel :items="monitorItems" />
```

**Props:**
| 属性 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| items | Array<MonitorItem> | 是 | [] | 监控指标数组 |
| columns | Number | 否 | 3 | 每行列数 |

**MonitorItem 类型定义:**
```ts
interface MonitorItem {
  label: string         // 指标名称
  value: string|number  // 指标值
  unit?: string         // 单位
  color?: string        // 自定义颜色
}
```

### 4. TrendLineChart

```vue
<TrendLineChart :data="trendData" :series="seriesConfig" height="300px" />
```

**Props:**
| 属性 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| data | Array<TrendPoint> | 是 | [] | 趋势数据点 |
| series | Array<SeriesConfig> | 是 | [] | 系列配置 |
| height | String | 否 | '300px' | 图表高度 |
| title | String | 否 | '' | 图表标题 |

### 5. ResourcePieChart

```vue
<ResourcePieChart :data="pieData" height="250px" />
```

**Props:**
| 属性 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| data | Array<{name, value}> | 是 | [] | 饼图数据 |
| height | String | 否 | '250px' | 图表高度 |
| innerRadius | String | 否 | '40%' | 内半径 |

### 6. EnterpriseBarChart

```vue
<EnterpriseBarChart :data="barData" height="250px" />
```

**Props:**
| 属性 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| data | Array<{name, value}> | 是 | [] | 柱状图数据 |
| height | String | 否 | '250px' | 图表高度 |
| limit | Number | 否 | 10 | 显示数量上限 |

### 7. CertUsageRanking

```vue
<CertUsageRanking :items="rankingItems" :limit="5" />
```

**Props:**
| 属性 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| items | Array<RankingItem> | 是 | [] | 排行数据 |
| limit | Number | 否 | 5 | 显示数量 |

**RankingItem 类型定义:**
```ts
interface RankingItem {
  id: number            // 记录ID
  title: string         // 名称
  subtitle?: string     // 副标题
  value: number         // 排行值
  unit?: string         // 单位
}
```

### 8. PortalSidebar

```vue
<PortalSidebar 
  :subSystems="subSystems" 
  :quickLinks="quickLinks" 
  :serverStatus="serverStatus"
  @navigate="handleNavigate" 
/>
```

**Props:**
| 属性 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| subSystems | Array<SubSystem> | 是 | [] | 子系统列表 |
| quickLinks | Array<QuickLink> | 是 | [] | 快捷入口列表 |
| serverStatus | 'normal'\|'error' | 否 | 'normal' | 系统状态 |

**Events:**
| 事件名 | 参数 | 说明 |
|--------|------|------|
| navigate | { type, target } | 导航跳转 |

---

## 三、组件层级关系图

```
PlatformAdminPortal (主页面)
├── PortalSidebar (左侧导航)
│   ├── SidebarHeader (Logo + 标题)
│   ├── SubSystemMenu (子系统列表)
│   ├── QuickLinks (快捷入口)
│   └── SystemStatus (状态指示)
├── MainContent (右侧主区域)
│   ├── StatsCardGroup (统计卡片组)
│   │   └── StatCard × 6 (单个统计卡片)
│   ├── MiddleSection (中部区域)
│   │   ├── PendingApprovalList (待审核列表)
│   │   │   └── ApprovalGroup × N (分组)
│   │   │       └── ApprovalItem × N (单项)
│   │   └── RightPanel (右侧面板)
│   │       ├── SystemMonitorPanel (系统监控)
│   │       └── LatestNewsPanel (最新资讯)
│   └── BottomSection (底部区域)
│       ├── TrendLineChart (趋势折线图)
│       ├── ResourcePanel (资源分布)
│       │   ├── ResourcePieChart (饼图)
│       │   └── EnterpriseBarChart (柱状图)
│       └── CertUsageRanking (证书排行)
└── ApproveDialog (审核对话框)
```

---

## 四、实施建议与优先级

| 优先级 | 组件 | 理由 |
|--------|------|------|
| P0 | StatsCardGroup | 统计卡片是仪表板最常见组件，几乎每个门户都需要 |
| P0 | PendingApprovalList | 审核功能是管理后台核心，复用价值极高 |
| P1 | TrendLineChart | 趋势图是数据分析标配，但 ECharts 封装成本较高 |
| P1 | PortalSidebar | 多子系统门户侧边栏，不同项目可复用 |
| P2 | SystemMonitorPanel | 运维监控面板，特定场景需要 |
| P2 | CertUsageRanking | 排行组件，多种业务场景可用 |
| P3 | ResourcePieChart | 与 ECharts 强耦合，可考虑抽象为通用 Chart 组件 |
| P3 | EnterpriseBarChart | 同上 |
| P3 | LatestNewsPanel | 资讯列表，样式差异大，复用价值一般 |

**建议实施路径：**
1. 先完成 P0 组件（StatsCardGroup + PendingApprovalList），覆盖最核心场景
2. 再补充 P1 组件（TrendLineChart + PortalSidebar），提升通用性
3. 最后根据实际需求决定是否实现 P2/P3 组件