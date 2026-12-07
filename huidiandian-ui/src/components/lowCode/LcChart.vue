<template>
  <div class="lc-chart-container" :class="customClass" :style="customStyle" v-loading="loading">
    <div v-if="chartTitle" class="lc-chart-title">{{ chartTitle }}</div>
    <div ref="chartRef" class="lc-chart-dom" :style="chartDomStyle"></div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, watch, nextTick } from 'vue'
import request from '@/utils/request'
import * as echarts from 'echarts'

const props = defineProps({
  customClass: {
    type: String,
    default: ''
  },
  customStyle: {
    type: [String, Object],
    default: ''
  },
  // 数据服务编码（后台 SQL 的标识）
  serviceCode: {
    type: String,
    required: true
  },
  // 请求参数
  params: {
    type: Object,
    default: () => ({})
  },
  // 图表类型，可选值：line (折线图) | bar (柱状图) | pie (饼图/环形图)
  chartType: {
    type: String,
    default: 'line'
  },
  // 图表标题
  chartTitle: {
    type: String,
    default: ''
  },
  // 图表高度 (如 300px, 400px)
  height: {
    type: String,
    default: '350px'
  },
  // 别名与图例标签的中文对照表，例如：{ onlineNum: '在线人数', totalNum: '总人数' }
  labelsMap: {
    type: Object,
    default: () => ({})
  },
  // 允许外部传入自定义的完整 ECharts 配置（将与内部自适应生成的 Option 进行深度合并）
  chartOptions: {
    type: Object,
    default: () => ({})
  }
})

const loading = ref(false)
const chartRef = ref(null)

const chartDomStyle = computed(() => {
  if (props.height === '100%') {
    return { width: '100%', height: '100%', flex: '1', minHeight: '240px' }
  }
  return { width: '100%', height: props.height || '320px' }
})
let chartInstance = null

// 深层合并两个对象（辅助函数，用来合并 option）
const deepMerge = (target, source) => {
  if (!source) return target
  const merged = { ...target }
  for (const key in source) {
    if (source[key] && typeof source[key] === 'object' && !Array.isArray(source[key])) {
      merged[key] = deepMerge(merged[key] || {}, source[key])
    } else {
      merged[key] = source[key]
    }
  }
  return merged
}

// 获取图表数据
const fetchData = async () => {
  if (!props.serviceCode) return
  loading.value = true
  try {
    const res = await request({
      url: `/api/lc/data-service/${props.serviceCode}`,
      method: 'post',
      headers: { repeatSubmit: false },
      data: props.params
    })
    if (res.code === 200 && Array.isArray(res.data)) {
      renderChart(res.data)
    }
  } catch (e) {
    console.error('Fetch chart data failed:', e)
  } finally {
    loading.value = false
  }
}

// 执行图表渲染
const renderChart = (data) => {
  if (!chartRef.value) return
  
  if (!chartInstance) {
    chartInstance = echarts.init(chartRef.value)
  }

  if (!data || data.length === 0) {
    chartInstance.setOption({
      title: {
        text: '暂无数据',
        x: 'center',
        y: 'center',
        textStyle: { color: '#909399', fontWeight: 'normal', fontSize: 14 }
      }
    }, true)
    return
  }

  const option = generateOption(data)
  const finalOption = deepMerge(option, props.chartOptions)
  chartInstance.setOption(finalOption, true)
  nextTick(() => {
    if (chartInstance) {
      chartInstance.resize()
    }
  })
}

// 核心自适应 ECharts 配置项生成算法
const generateOption = (data) => {
  const firstRow = data[0]
  
  // 筛选提取分类维度（X轴）和数值度量（Y轴/Series）
  const dimensionKeys = []
  const valueKeys = []
  
  for (const key in firstRow) {
    if (['id', 'createTime', 'updateTime', 'delFlag'].includes(key)) continue
    const val = firstRow[key]
    if (typeof val === 'number' || (!isNaN(Number(val)) && val !== '')) {
      valueKeys.push(key)
    } else if (typeof val === 'string') {
      dimensionKeys.push(key)
    }
  }

  const dimKey = dimensionKeys[0] || ''

  // 1. 饼图/环形图结构自适应生成
  if (props.chartType === 'pie') {
    const pieData = data.map(item => {
      const name = dimKey ? item[dimKey] : '数据项'
      const valField = valueKeys[0] || Object.keys(item)[0]
      return {
        name: name,
        value: Number(item[valField]) || 0
      }
    })

    return {
      tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
      legend: { bottom: '2%', left: 'center', itemWidth: 10, itemHeight: 10 },
      series: [
        {
          type: 'pie',
          radius: ['45%', '70%'],
          avoidLabelOverlap: true,
          itemStyle: {
            borderRadius: 8,
            borderColor: '#fff',
            borderWidth: 2
          },
          label: { show: false, position: 'center' },
          emphasis: {
            label: { show: true, fontSize: 15, fontWeight: 'bold' }
          },
          labelLine: { show: false },
          data: pieData
        }
      ]
    }
  }

  // 1.2 雷达图结构自适应生成
  if (props.chartType === 'radar') {
    const isVerticalIndicators = dimensionKeys.length > 0 && valueKeys.length <= 2
    if (isVerticalIndicators) {
      const indicators = data.map(item => {
        const name = item[dimKey] || '指标'
        const val = Number(item[valueKeys[0]]) || 0
        const max = Number(item.max) || Math.max(100, Math.ceil(val * 1.25))
        return { name, max }
      })
      const values = data.map(item => Number(item[valueKeys[0]]) || 0)
      return {
        tooltip: { trigger: 'item' },
        legend: { bottom: '2%', orient: 'horizontal' },
        radar: {
          indicator: indicators,
          center: ['50%', '50%'],
          radius: '56%',
          splitNumber: 4,
          splitArea: { areaStyle: { color: ['#f8fafc', '#ffffff'] } }
        },
        series: [{
          type: 'radar',
          name: props.chartTitle || '综合评估',
          data: [{ value: values, name: props.chartTitle || '评估值' }],
          areaStyle: { opacity: 0.25 }
        }]
      }
    } else {
      const indicators = valueKeys.map(k => ({
        name: props.labelsMap[k] || k,
        max: 100
      }))
      const seriesData = data.map(item => ({
        name: dimKey ? item[dimKey] : '样本',
        value: valueKeys.map(k => Number(item[k]) || 0)
      }))
      return {
        tooltip: { trigger: 'item' },
        legend: { bottom: '2%', orient: 'horizontal' },
        radar: { indicator: indicators, center: ['50%', '50%'], radius: '56%' },
        series: [{ type: 'radar', data: seriesData, areaStyle: { opacity: 0.2 } }]
      }
    }
  }

  // 1.3 散点图结构自适应生成
  if (props.chartType === 'scatter') {
    const xKey = valueKeys[0] || Object.keys(firstRow)[0]
    const yKey = valueKeys[1] || valueKeys[0]
    const scatterData = data.map(item => [Number(item[xKey]) || 0, Number(item[yKey]) || 0])
    return {
      tooltip: {
        trigger: 'item',
        formatter: (params) => `${props.labelsMap[xKey] || xKey}: ${params.value[0]}<br/>${props.labelsMap[yKey] || yKey}: ${params.value[1]}`
      },
      grid: { left: '4%', right: '5%', top: '15%', bottom: '10%', containLabel: true },
      xAxis: { type: 'value', name: props.labelsMap[xKey] || xKey, splitLine: { lineStyle: { type: 'dashed' } } },
      yAxis: { type: 'value', name: props.labelsMap[yKey] || yKey, splitLine: { lineStyle: { type: 'dashed' } } },
      series: [{
        type: 'scatter',
        symbolSize: 12,
        itemStyle: { color: '#3b82f6', opacity: 0.8 },
        data: scatterData
      }]
    }
  }

  // 2. 折线图/柱状图结构自适应生成
  const xData = data.map((item, index) => dimKey ? item[dimKey] : `第 ${index + 1} 项`)
  
  const series = valueKeys.map(valKey => {
    const seriesData = data.map(item => Number(item[valKey]) || 0)
    const labelName = props.labelsMap[valKey] || valKey
    return {
      name: labelName,
      type: props.chartType,
      smooth: props.chartType === 'line', // 折线图默认平滑
      data: seriesData,
      barMaxWidth: 25, // 柱体最大宽度优化
      itemStyle: props.chartType === 'line' ? {} : {
        borderRadius: [4, 4, 0, 0] // 柱体上端圆角
      }
    }
  })

  const legendData = valueKeys.map(valKey => props.labelsMap[valKey] || valKey)

  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    legend: { data: legendData, top: '2%' },
    grid: { left: '4%', right: '4%', top: '15%', bottom: '10%', containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: props.chartType === 'bar',
      data: xData,
      axisLabel: { interval: 'auto', rotate: xData.length > 8 ? 30 : 0 }
    },
    yAxis: { type: 'value' },
    series: series
  }
}

const handleResize = () => {
  if (chartInstance) {
    chartInstance.resize()
  }
}

onMounted(() => {
  fetchData()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  if (chartInstance) {
    chartInstance.dispose()
    chartInstance = null
  }
})

watch(() => props.params, () => {
  fetchData()
}, { deep: true })

watch(() => [props.serviceCode, props.chartType], () => {
  nextTick(() => {
    fetchData()
  })
})
</script>

<style scoped>
.lc-chart-container {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-light);
  border-radius: 12px;
  padding: 14px 16px;
  box-sizing: border-box;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.03);
}
.lc-chart-title {
  flex-shrink: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  margin-bottom: 10px;
  padding-left: 8px;
  border-left: 4px solid var(--el-color-primary);
}
.lc-chart-dom {
  width: 100%;
  flex: 1;
  min-height: 220px;
}
</style>

<!-- 使用说明
# LcChart ECharts 可视化常用图表组件

## 1. 简介
基于 ECharts 构建的数据可视化标准组件。支持折线图（line）、柱状图（bar）、饼图（pie）。本组件最大特色是内置了极强的智能数据映射规则，可直接读取 SQL 的任意列数据进行图形适配，省去了繁琐的前端映射代码。

## 2. 属性 (Props)
| 属性名 | 类型 | 默认值 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| serviceCode | String | - | 是 | 数据服务接口编码（调用对应的 SQL） |
| params | Object | {} | 否 | 数据服务执行时所使用的参数对象 |
| chartType | String | 'line' | 否 | 图表绘制类型：`line` (折线图)、`bar` (柱状图)、`pie` (饼/环形图) |
| chartTitle | String | '' | 否 | 图表左上方展示的标题名称 |
| height | String | '350px' | 否 | 图表画布的高度 (支持 px、vh 等) |
| labelsMap | Object | {} | 否 | 字段别名到图例 Legend 显示中文的翻译映射对照表 |
| chartOptions | Object | {} | 否 | 用于深合并的自定义额外 ECharts 配置，满足所有复杂个性化要求 |

## 3. 图表自动解析适配规则

### 折线图 (line) 与 柱状图 (bar)
- **X 轴维度**：组件会自动抓取 SQL 返回的第一行记录中，首个**字符串/文本类型**的列（如 `date_str` / `month` 等）作为 X 轴时间或分类坐标；若没有文本字段，则默认以序号填充。
- **Y 轴度量 (一条或多条折线/柱子)**：组件会将 SQL 中所有**数值类型**的列提取为独立的数据线。有多少数值度量，就会在图中并排显示多少条曲线或柱子。
- **图例 Legends**：通过 `labelsMap` 属性对数值列别名进行中文翻译。

**SQL 写法示例：**
```sql
SELECT 
  DATE_FORMAT(create_time, '%m-%d') AS dayStr,
  SUM(hjje) AS totalJe,
  COUNT(*) AS totalNum
FROM lc_cgd 
WHERE del_flag = '0' 
GROUP BY DATE(create_time)
ORDER BY create_time ASC
```
**组件调用配合 labelsMap 使用：**
```html
<lc-chart
  service-code="api_lc_cgd_trend_daily"
  chart-type="line"
  chart-title="采购趋势"
  :labels-map="{ totalJe: '每日总额', totalNum: '采购单量' }"
/>
```

### 饼图 / 环形图 (pie)
- **饼图的 Name**：同上，提取 SQL 中第一个文本类型列的值作为扇区标签。
- **饼图的 Value**：提取第一个数值类型列的值作为扇区大小占比。

**SQL 写法示例：**
```sql
SELECT 
  c.node_name AS categoryName,
  COUNT(*) AS orderCount
FROM lc_cgd t
LEFT JOIN sys_category_tree c ON t.category_id = c.id AND c.category_type = 'lc_cgd_category'
WHERE t.del_flag = '0'
GROUP BY t.category_id
```

## 4. 深度配置图表 (chartOptions)
如果您有其他更个性的绘图诉求（比如修改调色盘、多轴联动等），可以使用 `chartOptions`。该属性会使用深合并覆盖默认的 option：
```html
<!-- 自定义颜色调色盘并显示数据标签 -->
<lc-chart
  service-code="api_lc_cgd_pie_ratio"
  chart-type="pie"
  :chart-options="{
    color: ['#3b82f6', '#10b981', '#f59e0b'],
    series: [{
      label: { show: true }
    }]
  }"
/>
```
-->
