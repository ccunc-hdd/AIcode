<template>
  <div class="lc-stats" :class="customClass" :style="customStyle" v-loading="loading">
    <!-- 1. 简单单值布局 -->
    <div v-if="layout === 'simple'" class="stats-simple-wrapper">
      <div class="stats-simple-card" :class="[theme]">
        <div class="stats-simple-body">
          <div class="stats-simple-info">
            <div class="stats-simple-value-area">
              <span class="stats-simple-value">{{ singleValue }}</span>
              <span v-if="unit" class="stats-simple-unit">{{ unit }}</span>
            </div>
            <div v-if="title" class="stats-simple-title">{{ title }}</div>
          </div>
          <!-- 图标区域 -->
          <div v-if="icon || defaultIcon" class="stats-simple-icon-box">
            <el-icon :size="40" class="stats-simple-icon">
              <component :is="resolveIconComponent(icon || defaultIcon)" />
            </el-icon>
          </div>
        </div>
      </div>
    </div>

    <!-- 2. 网格卡片布局 -->
    <el-row v-else :gutter="gutter" class="stats-grid-wrapper">
      <el-col
        v-for="(stat, index) in statsList"
        :key="index"
        :xs="24"
        :sm="12"
        :md="getSpanByCols(cols)"
        :lg="getSpanByCols(cols)"
        class="stats-col"
      >
        <slot name="item" :item="stat" :index="index">
          <slot :item="stat" :index="index">
            <div class="stats-card stats-grid-card" :class="[theme, 'card-' + (index % 4)]">
              <div class="stats-card-body">
                <div class="stats-card-info">
                  <div class="stats-card-title">{{ stat.title }}</div>
                  <div class="stats-card-value-area">
                    <span class="stats-card-value">{{ stat.value }}</span>
                    <span v-if="stat.unit || unit" class="stats-card-unit">{{ stat.unit || unit }}</span>
                  </div>
                  <!-- 涨跌幅趋势 -->
                  <div v-if="stat.trend !== undefined && stat.trend !== null" class="stats-card-trend">
                    <span class="trend-label">较上期</span>
                    <span :class="['trend-value', stat.trendDirection || (stat.trend >= 0 ? 'up' : 'down')]">
                      <el-icon class="trend-icon">
                        <component :is="stat.trendDirection === 'down' || (stat.trend < 0 && stat.trendDirection !== 'up') ? CaretBottom : CaretTop" />
                      </el-icon>
                      {{ Math.abs(stat.trend) }}%
                    </span>
                  </div>
                </div>
                <!-- 图标区域 -->
                <div v-if="stat.icon || defaultIcon" class="stats-card-icon-box">
                  <el-icon :size="48" class="stats-card-icon">
                    <component :is="resolveIconComponent(stat.icon || defaultIcon)" />
                  </el-icon>
                </div>
              </div>
            </div>
          </slot>
        </slot>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, watch, computed } from 'vue'
import request from '@/utils/request'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

const { CaretTop, CaretBottom } = ElementPlusIconsVue

const props = defineProps({
  customClass: {
    type: String,
    default: ''
  },
  customStyle: {
    type: [String, Object],
    default: ''
  },
  // 数据服务编码（系统内全局唯一的 SQL 执行编码）
  serviceCode: {
    type: String,
    required: true
  },
  // 传入数据服务的请求参数对象
  params: {
    type: Object,
    default: () => ({})
  },
  // 布局模式：simple (单数字大字号布局), grid (网格卡片列队布局)
  layout: {
    type: String,
    default: 'grid'
  },
  // 网格布局下的平分列数 (24 栅格平分，一般可选：1, 2, 3, 4, 6)
  cols: {
    type: Number,
    default: 4
  },
  // 间距大小
  gutter: {
    type: Number,
    default: 20
  },
  // 简单布局时的标签标题
  title: {
    type: String,
    default: ''
  },
  // 全局统一数值单位
  unit: {
    type: String,
    default: ''
  },
  // 简单布局下读取数据的特定字段名，不指定时自动抓取返回的第一个数字
  valueKey: {
    type: String,
    default: ''
  },
  // 属性列与展示名称映射配置（单行多列映射模式使用）
  labelsMap: {
    type: Object,
    default: () => ({})
  },
  // 默认图标
  defaultIcon: {
    type: String,
    default: ''
  },
  // 卡片背景与文字主题风格：gradient (彩虹渐变)、light (卡片亮白)、dark (科技暗色)、glass (高光磨砂玻璃)
  theme: {
    type: String,
    default: 'gradient'
  },
  // 自定义/传入图标，如 'el-icon-document-copy'
  icon: {
    type: String,
    default: ''
  }
})

const loading = ref(false)
const rawData = ref([])
const statsList = ref([])

// 从 element-plus/icons-vue 中解析图标组件名
const resolveIconComponent = (iconName) => {
  if (!iconName) return null
  // 移除可能存在的 el-icon- 前缀，兼容旧数据格式
  const cleanName = iconName.replace(/^el-icon-/, '')
  // 尝试做首字母大写匹配
  const pascalName = cleanName.charAt(0).toUpperCase() + cleanName.slice(1)
  return ElementPlusIconsVue[pascalName] || ElementPlusIconsVue[cleanName] || null
}

// 根据列数计算 24 栅格 span 宽度
const getSpanByCols = (cols) => {
  const c = Number(cols)
  if (!c || c <= 0) return 6
  return Math.floor(24 / c)
}

const singleValue = computed(() => {
  if (rawData.value.length === 0) return '--'
  const row = rawData.value[0]
  if (props.valueKey && row[props.valueKey] !== undefined) {
    return row[props.valueKey]
  }
  // 默认提取首个数字型字段
  for (const key in row) {
    if (typeof row[key] === 'number' || !isNaN(Number(row[key]))) {
      return row[key]
    }
  }
  const keys = Object.keys(row)
  return keys.length > 0 ? row[keys[0]] : 0
})

// 使用 labelsMap 生成占位卡片（数据获取失败时的回退方案）
const generateFallbackCards = () => {
  const map = props.labelsMap
  if (!map || Object.keys(map).length === 0) {
    statsList.value = []
    return
  }
  statsList.value = Object.entries(map).map(([key, label]) => ({
    title: label,
    value: '--',
    unit: '',
    icon: '',
    trend: undefined,
    trendDirection: undefined
  }))
}

// 执行数据服务获取
const fetchData = async () => {
  if (!props.serviceCode) return
  loading.value = true
  try {
    const res = await request({
      url: `/api/lc/data-service/${props.serviceCode}`,
      method: 'post',
      data: props.params
    })
    if (res.code === 200 && Array.isArray(res.data) && res.data.length > 0) {
      rawData.value = res.data
      processData(res.data)
    } else {
      rawData.value = []
      generateFallbackCards()
    }
  } catch (e) {
    console.error('Fetch stats data failed:', e)
    rawData.value = []
    generateFallbackCards()
  } finally {
    loading.value = false
  }
}

// 核心数据适配算法
const processData = (data) => {
  if (!data || data.length === 0) {
    statsList.value = []
    return
  }

  // 1. 判断是否是多行数据指标模式（即每一行作为一个指标：要求包含名称和数值列）
  const firstRow = data[0]
  const titleField = ['title', 'label', 'name'].find(key => firstRow[key] !== undefined)
  const valueField = ['value', 'amount', 'count', 'num'].find(key => firstRow[key] !== undefined)

  if (data.length > 1 && titleField && valueField) {
    statsList.value = data.map(item => ({
      title: item[titleField],
      value: item[valueField],
      unit: item.unit || '',
      icon: item.icon || '',
      trend: item.trend,
      trendDirection: item.trendDirection || (item.trend >= 0 ? 'up' : 'down')
    }))
    return
  }

  // 2. 否则按单行多列映射模式（解析首行记录的所有键值属性）
  const formatted = []
  for (const key in firstRow) {
    if (['id', 'createTime', 'updateTime', 'delFlag'].includes(key)) continue
    
    const label = props.labelsMap[key] || key
    const val = firstRow[key]
    
    if (typeof val === 'number' || !isNaN(Number(val))) {
      // 提取附加的趋势列，如对于字段 activeNum 匹配 activeNumTrend 和 activeNumTrendDirection
      const trendVal = firstRow[`${key}Trend`]
      const trendDir = firstRow[`${key}TrendDirection`] || (trendVal >= 0 ? 'up' : 'down')
      
      formatted.push({
        title: label,
        value: val,
        unit: firstRow[`${key}Unit`] || '',
        icon: firstRow[`${key}Icon`] || '',
        trend: trendVal,
        trendDirection: trendDir
      })
    }
  }
  statsList.value = formatted
}

onMounted(() => {
  fetchData()
})

watch(() => props.params, () => {
  fetchData()
}, { deep: true })

watch(() => props.serviceCode, () => {
  fetchData()
})
</script>

<style scoped>
.lc-stats {
  width: 100%;
}

/* 简单布局样式 */
.stats-simple-wrapper {
  width: 100%;
}
.stats-simple-card {
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-light);
  border-radius: 12px;
  padding: 24px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  display: flex;
  flex-direction: column;
  justify-content: center;
  position: relative;
  overflow: hidden;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  border: 1px solid transparent;
}
.stats-simple-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 24px rgba(0, 0, 0, 0.08);
}
.stats-simple-body {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}
.stats-simple-info {
  flex: 1;
}
.stats-simple-title {
  font-size: 14px;
  color: var(--el-text-color-secondary);
  margin-top: 6px;
  font-weight: 500;
}
.stats-simple-card.glass .stats-simple-title {
  color: #515154;
}
.stats-simple-card.light .stats-simple-title {
  color: var(--el-text-color-secondary);
}
.stats-simple-card.dark .stats-simple-title {
  color: #999999;
}
.stats-simple-value-area {
  display: flex;
  align-items: baseline;
}
.stats-simple-value {
  font-size: 32px;
  font-weight: 700;
  color: var(--el-text-color-primary);
  font-family: 'Outfit', 'Inter', sans-serif;
  line-height: 1.2;
}
.stats-simple-card.glass .stats-simple-value {
  color: #1d1d1f;
}
.stats-simple-card.light .stats-simple-value {
  color: var(--el-text-color-primary);
}
.stats-simple-card.dark .stats-simple-value {
  color: #ffffff;
}
.stats-simple-unit {
  font-size: 14px;
  color: var(--el-text-color-regular);
  margin-left: 4px;
}
.stats-simple-card.glass .stats-simple-unit {
  color: #1d1d1f;
}
.stats-simple-card.light .stats-simple-unit {
  color: var(--el-text-color-regular);
}
.stats-simple-card.dark .stats-simple-unit {
  color: #ffffff;
}
.stats-simple-icon-box {
  opacity: 0.15;
  margin-left: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.stats-simple-card.glass .stats-simple-icon-box {
  color: #1d1d1f;
  opacity: 0.2;
}
.stats-simple-card.light .stats-simple-icon-box {
  color: var(--el-text-color-secondary);
}
.stats-simple-card.dark .stats-simple-icon-box {
  color: #ffffff;
  opacity: 0.3;
}


/* 网格卡片通用样式 */
.stats-card {
  border-radius: 12px;
  padding: 20px;
  position: relative;
  overflow: hidden;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  box-sizing: border-box;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  border: 1px solid transparent;
}

.stats-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 24px rgba(0, 0, 0, 0.08);
}

.stats-card-body {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}

.stats-info {
  flex: 1;
}

.stats-label {
  font-size: 13px;
  margin-bottom: 8px;
  font-weight: 500;
}

.stats-value-row {
  display: flex;
  align-items: baseline;
  margin-bottom: 6px;
}

.stats-value {
  font-size: 28px;
  font-weight: 700;
  font-family: 'Outfit', 'Inter', sans-serif;
}

.stats-unit {
  font-size: 12px;
  margin-left: 4px;
}

.stats-trend {
  display: flex;
  align-items: center;
  font-size: 11px;
}

.trend-up {
  color: #67c23a;
  display: inline-flex;
  align-items: center;
  font-weight: bold;
}

.trend-down {
  color: #f56c6c;
  display: inline-flex;
  align-items: center;
  font-weight: bold;
}

.trend-text {
  margin-left: 6px;
}

.stats-icon-box {
  opacity: 0.15;
  margin-left: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

/* 渐变风格定义 */
.gradient {
  background: linear-gradient(135deg, #ffffff, #f5f7fa);
  border-color: #e4e7ed;
  color: #303133;
}
.gradient.card-0 {
  background: linear-gradient(135deg, #e0f2fe 0%, #bae6fd 100%);
  border-color: #bae6fd;
}
.gradient.card-0 .stats-value, .gradient.card-0 .stats-card-value { color: #0369a1; }
.gradient.card-0 .stats-label, .gradient.card-0 .stats-card-title { color: #0c4a6e; }
.gradient.card-0 .stats-icon-box, .gradient.card-0 .stats-card-icon-box { color: #0284c7; opacity: 0.25; }

.gradient.card-1 {
  background: linear-gradient(135deg, #f0fdf4 0%, #dcfce7 100%);
  border-color: #dcfce7;
}
.gradient.card-1 .stats-value, .gradient.card-1 .stats-card-value { color: #15803d; }
.gradient.card-1 .stats-label, .gradient.card-1 .stats-card-title { color: #14532d; }
.gradient.card-1 .stats-icon-box, .gradient.card-1 .stats-card-icon-box { color: #16a34a; opacity: 0.25; }

.gradient.card-2 {
  background: linear-gradient(135deg, #faf5ff 0%, #f3e8ff 100%);
  border-color: #f3e8ff;
}
.gradient.card-2 .stats-value, .gradient.card-2 .stats-card-value { color: #6b21a8; }
.gradient.card-2 .stats-label, .gradient.card-2 .stats-card-title { color: #581c87; }
.gradient.card-2 .stats-icon-box, .gradient.card-2 .stats-card-icon-box { color: #9333ea; opacity: 0.25; }

.gradient.card-3 {
  background: linear-gradient(135deg, #fff7ed 0%, #ffedd5 100%);
  border-color: #ffedd5;
}
.gradient.card-3 .stats-value, .gradient.card-3 .stats-card-value { color: #c2410c; }
.gradient.card-3 .stats-label, .gradient.card-3 .stats-card-title { color: #7c2d12; }
.gradient.card-3 .stats-icon-box, .gradient.card-3 .stats-card-icon-box { color: #ea580c; opacity: 0.25; }

/* 亮白风格定义 */
.light {
  background-color: var(--el-bg-color-overlay);
  border-color: var(--el-border-color-light);
  color: var(--el-text-color-primary);
}
.light .stats-label, .light .stats-card-title { color: var(--el-text-color-secondary); }
.light .stats-icon-box, .light .stats-card-icon-box { color: var(--el-text-color-secondary); }

/* 深色科技风定义 */
.dark {
  background-color: #1a1a1a;
  border-color: #333333;
  color: #ffffff;
}
.dark .stats-label, .dark .stats-card-title { color: #999999; }
.dark .stats-icon-box, .dark .stats-card-icon-box { color: #ffffff; opacity: 0.3; }

/* 玻璃拟态设计 */
.glass {
  background: rgba(255, 255, 255, 0.45);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.25);
  color: #1d1d1f;
}
.glass .stats-label, .glass .stats-card-title { color: #515154; }
.glass .stats-icon-box, .glass .stats-card-icon-box { color: #1d1d1f; opacity: 0.2; }
</style>

<!-- 使用说明
# LcStats 统计数字区域组件

## 1. 简介
用于快速拉取数据服务（Data Service）SQL 执行的结果，并自动以“简单单值大字”或“绚丽指标卡片网格”样式进行渲染。组件内置强大的双数据模式自适应解析机制。

**容错与优雅降级**：当数据服务不可用、返回空数据或请求异常时，组件不会直接空白。若配置了 `labelsMap`，网格布局会自动使用其中的 label 生成占位卡片（数值显示 `--`），确保页面结构完整、主要文本可见。simple 布局则在无数据时显示 `--`。

## 2. 属性 (Props)
| 属性名 | 类型 | 默认值 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| serviceCode | String | - | 是 | 数据服务编码（调用该编码的 SQL） |
| params | Object | {} | 否 | 数据服务执行所需要的请求参数对象 |
| layout | String | 'grid' | 否 | 布局方式：`simple` (单值展示)、`grid` (多卡片网格展示) |
| cols | Number | 4 | 否 | 网格模式下等分列数：`1`/`2`/`3`/`4`/`6` |
| gutter | Number | 20 | 否 | 卡片之间的间距 (px) |
| theme | String | 'gradient' | 否 | 卡片视觉风格：`gradient` (渐变炫彩)、`light` (亮白)、`dark` (暗黑)、`glass` (高光玻璃拟态) |
| title | String | '' | 否 | `simple` 单值模式时的中文标题标签 |
| unit | String | '' | 否 | 指标数值的物理单位（如 件, 个, % 等） |
| valueKey | String | '' | 否 | `simple` 单值模式时要抓取的字段（默认取首个数字） |
| labelsMap | Object | {} | 否 | 单行多列模式下字段名到中文名称的映射表。双用途：① B 模式下列名翻译 ② 数据获取失败时作为回退布局，确保卡片标签正常渲染 |
| defaultIcon | String | '' | 否 | 卡片右下角的默认展示图标 (Element Plus Icon) |

## 3. 数据源适配说明
LcStats 支持以下两种数据服务返回结果的自动解析：

### A 模式：多行数据指标模式 (Rows as Stats)
如果数据服务返回多行数据，且每行数据均包含 `title` (或 label / name) 和 `value` (或 amount / count / num) 属性时，组件会将每一行作为一个卡片。
**数据服务配置对应的 SQL 示例：**
```sql
SELECT '待审批任务' AS title, COUNT(*) AS value, 'Ticket' AS icon, 5.2 AS trend, 'up' AS trendDirection FROM lc_cgd WHERE audit_status = '0'
UNION ALL
SELECT '今日采购总额' AS title, SUM(hjje) AS value, 'Money' AS icon, -2.1 AS trend, 'down' AS trendDirection FROM lc_cgd WHERE DATE(create_time) = CURDATE()
```

### B 模式：单行多列映射模式 (Columns as Stats)
如果数据服务返回仅一行，且包含多列数据时，组件会遍历这行数据中的每一列（非 ID 和审计字段），将每一列渲染为一个独立卡片。可以通过 `labelsMap` 属性对列名进行翻译映射。
**数据服务配置对应的 SQL 示例：**
```sql
SELECT 
  COUNT(*) AS totalCount, 
  SUM(hjje) AS totalAmount,
  AVG(hjje) AS avgAmount
FROM lc_cgd 
WHERE del_flag = '0'
```
**组件调用配合 labelsMap 使用：**
```html
<lc-stats 
  service-code="api_lc_cgd_count_overview" 
  :labels-map="{ totalCount: '采购单总数', totalAmount: '总金额', avgAmount: '平均金额' }" 
  unit="元"
/>
```

## 4. 容错与优雅降级

当数据服务接口不可用、返回空数组或请求异常时，组件进入降级模式：

| 布局 | 有无 labelsMap | 行为 |
| :--- | :--- | :--- |
| `grid` | 已配置 | 按 `labelsMap` 的 key-value 生成等量卡片，数值显示 `--`，布局结构完整 |
| `grid` | 未配置 | 不渲染任何卡片（`statsList` 为空数组） |
| `simple` | — | `singleValue` 显示 `--`，标题 `title` 正常展示 |

**最佳实践**：即使在正常场景下也能复用 `labelsMap`，建议始终配置该属性，确保极端情况下页面不会出现大片空白区域。

## 5. 调用示例
```html
<!-- 示例 1: 简单布局大数字展示 -->
<lc-stats service-code="api_lc_cgd_count_total" layout="simple" title="待付总金额" unit="元" value-key="totalWfje" />

<!-- 示例 2: 渐变玻璃风格指标网格 -->
<lc-stats service-code="api_lc_cgd_rows_summary" layout="grid" theme="glass" :cols="3" default-icon="TrendCharts" />

<!-- 示例 3: 配合 labelsMap 实现优雅降级（即使接口异常也能渲染卡片） -->
<lc-stats 
  service-code="api_stats_overview" 
  layout="grid" 
  :cols="4" 
  theme="gradient" 
  :labels-map="{ pendingCount: '待填报事项', overdueCount: '即将逾期任务', newCount: '本月新增记录', completionRate: '填报完成率' }" 
/>
```
-->
