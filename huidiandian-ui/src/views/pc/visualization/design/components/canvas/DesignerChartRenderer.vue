<template>
  <div class="designer-chart-card">
    <!-- 图表顶部标题栏与数据源徽标 -->
    <div class="chart-top-bar">
      <div class="chart-title-area">
        <span class="chart-title-text">{{ item.props?.title || item.nameDisplay }}</span>
        <span v-if="item.props?.subTitle" class="chart-subtitle-text">{{ item.props?.subTitle }}</span>
      </div>
      <div class="chart-status-area">
        <el-tag v-if="hasService" size="small" type="success" effect="plain" class="source-tag">
          <el-icon><Connection /></el-icon>
          <span>数据服务: {{ serviceCode }}</span>
        </el-tag>
        <el-tag v-else size="small" type="info" effect="plain" class="source-tag">
          <span>静态演示数据</span>
        </el-tag>
      </div>
    </div>

    <!-- 图表渲染区域 -->
    <div class="chart-canvas-wrapper" :style="{ height: chartHeight + 'px' }">
      <!-- 1. 已绑定数据服务：使用真实 LcChart 渲染动态数据 -->
      <LcChart
        v-if="hasService"
        :key="serviceCode + '_' + item.displayType + '_' + refreshKey"
        custom-class="designer-lc-chart-embed"
        :custom-style="{ background: 'transparent', border: 'none', borderRadius: '0', boxShadow: 'none', padding: '0', width: '100%', height: '100%' }"
        :service-code="serviceCode"
        :chart-type="chartType"
        :chart-title="''"
        :height="'100%'"
        :chart-options="customChartOptions"
      />

      <!-- 2. 未绑定数据服务：渲染高质量真实 ECharts 演示图表 -->
      <div v-else ref="demoChartRef" class="demo-echart-dom" :style="{ height: chartHeight + 'px' }"></div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, watch, nextTick } from 'vue'
import * as echarts from 'echarts'
import { Connection } from '@element-plus/icons-vue'
import LcChart from '@/components/lowCode/LcChart.vue'
import type { ComponentItem } from '../../../types/designer'

const props = defineProps<{
  item: ComponentItem
}>()

const demoChartRef = ref<HTMLDivElement | null>(null)
let demoChartInstance: echarts.ECharts | null = null
const refreshKey = ref(0)

const chartType = computed<'bar' | 'line' | 'pie' | 'radar' | 'scatter'>(() => {
  const t = (props.item.displayType || '').toLowerCase()
  if (t === 'linechart') return 'line'
  if (t === 'piechart') return 'pie'
  if (t === 'radarchart' || t === 'radar') return 'radar'
  if (t === 'scatterchart' || t === 'scatter') return 'scatter'
  return 'bar'
})

const serviceCode = computed(() => {
  return props.item.props?.serviceCode || props.item.dataConfig?.url || (props.item as any).serviceCode || ''
})

const hasService = computed(() => {
  return !!serviceCode.value && (props.item.props?.dataSourceMode !== 'mock')
})

const chartHeight = computed(() => {
  return Number(props.item.props?.height) || 260
})

const customChartOptions = computed(() => {
  const pos = props.item.props?.legendPosition || 'top'
  if (pos === 'none') {
    return { legend: { show: false } }
  } else if (pos === 'bottom') {
    return { legend: { bottom: '2%', top: 'auto', left: 'center' } }
  } else if (pos === 'right') {
    return { legend: { orient: 'vertical', right: '2%', top: 'middle' } }
  }
  return { legend: { top: '2%', left: 'center' } }
})

// 渲染演示用的 ECharts 图表（未绑定数据服务时提供高颜值预览）
function renderDemoChart() {
  if (!demoChartRef.value) return
  if (!demoChartInstance) {
    demoChartInstance = echarts.init(demoChartRef.value)
  }

  const t = chartType.value
  let option: echarts.EChartsOption = {}

  if (t === 'pie') {
    option = {
      tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
      legend: {
        show: props.item.props?.legendPosition !== 'none',
        bottom: '2%',
        left: 'center'
      },
      color: ['#3b82f6', '#10b981', '#f59e0b', '#8b5cf6', '#ec4899'],
      series: [
        {
          name: props.item.props?.title || '数据占比',
          type: 'pie',
          radius: ['45%', '72%'],
          avoidLabelOverlap: true,
          itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
          data: [
            { value: 1048, name: '华东大区' },
            { value: 735, name: '华南大区' },
            { value: 580, name: '华北大区' },
            { value: 484, name: '西南大区' },
            { value: 300, name: '西北大区' }
          ]
        }
      ]
    }
  } else if (t === 'line') {
    option = {
      tooltip: { trigger: 'axis' },
      grid: { left: '3%', right: '4%', bottom: '5%', top: '15%', containLabel: true },
      xAxis: {
        type: 'category',
        data: ['1月', '2月', '3月', '4月', '5月', '6月', '7月'],
        axisLine: { lineStyle: { color: '#cbd5e1' } },
        axisLabel: { color: '#64748b' }
      },
      yAxis: {
        type: 'value',
        splitLine: { lineStyle: { type: 'dashed', color: '#f1f5f9' } }
      },
      series: [
        {
          name: '业务增长',
          type: 'line',
          smooth: true,
          data: [120, 192, 161, 234, 290, 330, 310],
          itemStyle: { color: '#3b82f6' },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(59, 130, 246, 0.35)' },
              { offset: 1, color: 'rgba(59, 130, 246, 0.02)' }
            ])
          }
        }
      ]
    }
  } else if (t === 'radar') {
    option = {
      tooltip: { trigger: 'item' },
      legend: {
        show: props.item.props?.legendPosition !== 'none',
        bottom: '2%',
        left: 'center'
      },
      radar: {
        indicator: [
          { name: '研发效能', max: 100 },
          { name: '交付质量', max: 100 },
          { name: '合规安全', max: 100 },
          { name: '代码规范', max: 100 },
          { name: '业务敏捷', max: 100 },
          { name: '满意度', max: 100 }
        ],
        splitArea: {
          areaStyle: {
            color: ['rgba(59, 130, 246, 0.05)', 'rgba(59, 130, 246, 0.02)']
          }
        }
      },
      series: [
        {
          name: props.item.props?.title || '综合评估',
          type: 'radar',
          data: [
            {
              value: [85, 90, 78, 95, 88, 92],
              name: '目标期望值',
              itemStyle: { color: '#3b82f6' },
              areaStyle: { color: 'rgba(59, 130, 246, 0.25)' }
            },
            {
              value: [70, 82, 85, 80, 75, 86],
              name: '实际评估值',
              itemStyle: { color: '#10b981' },
              areaStyle: { color: 'rgba(16, 185, 129, 0.2)' }
            }
          ]
        }
      ]
    }
  } else if (t === 'scatter') {
    option = {
      tooltip: {
        trigger: 'item',
        formatter: (params: any) => `样本: X=${params.value[0]}, Y=${params.value[1]}`
      },
      grid: { left: '4%', right: '5%', bottom: '8%', top: '15%', containLabel: true },
      xAxis: {
        type: 'value',
        name: '自变量',
        splitLine: { lineStyle: { type: 'dashed', color: '#f1f5f9' } }
      },
      yAxis: {
        type: 'value',
        name: '指标因变量',
        splitLine: { lineStyle: { type: 'dashed', color: '#f1f5f9' } }
      },
      series: [
        {
          name: props.item.props?.title || '分布样本',
          type: 'scatter',
          symbolSize: (data: any) => (data[2] ? data[2] : 14),
          data: [
            [10.0, 8.04, 18], [8.07, 6.95, 14], [13.0, 7.58, 22], [9.05, 8.81, 16],
            [11.0, 8.33, 20], [14.0, 9.96, 26], [6.03, 7.24, 12], [4.04, 4.26, 10],
            [12.0, 10.84, 24], [7.08, 4.82, 14], [5.02, 5.68, 12]
          ],
          itemStyle: {
            color: new echarts.graphic.RadialGradient(0.4, 0.3, 1, [
              { offset: 0, color: 'rgba(244, 63, 94, 0.85)' },
              { offset: 1, color: 'rgba(236, 72, 153, 0.4)' }
            ])
          }
        }
      ]
    }
  } else {
    // 柱状图
    option = {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      grid: { left: '3%', right: '4%', bottom: '5%', top: '15%', containLabel: true },
      xAxis: {
        type: 'category',
        data: ['周一', '周二', '周三', '周四', '周五', '周六', '周日'],
        axisLine: { lineStyle: { color: '#cbd5e1' } },
        axisLabel: { color: '#64748b' }
      },
      yAxis: {
        type: 'value',
        splitLine: { lineStyle: { type: 'dashed', color: '#f1f5f9' } }
      },
      series: [
        {
          name: '订单量',
          type: 'bar',
          barMaxWidth: 24,
          data: [120, 200, 150, 80, 70, 110, 130],
          itemStyle: {
            borderRadius: [4, 4, 0, 0],
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: '#3b82f6' },
              { offset: 1, color: '#60a5fa' }
            ])
          }
        }
      ]
    }
  }

  demoChartInstance.setOption(option, true)
}

function handleResize() {
  if (demoChartInstance) {
    demoChartInstance.resize()
  }
}

watch(
  () => [props.item.displayType, props.item.props?.title, props.item.props?.legendPosition],
  () => {
    if (!hasService.value) {
      nextTick(() => renderDemoChart())
    }
  }
)

watch(hasService, (val) => {
  if (!val) {
    nextTick(() => renderDemoChart())
  } else if (demoChartInstance) {
    demoChartInstance.dispose()
    demoChartInstance = null
  }
})

onMounted(() => {
  window.addEventListener('resize', handleResize)
  if (!hasService.value) {
    nextTick(() => renderDemoChart())
  }
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  if (demoChartInstance) {
    demoChartInstance.dispose()
    demoChartInstance = null
  }
})
</script>

<style scoped>
.designer-chart-card {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 12px 14px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.03);
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
  overflow: hidden;
}
.chart-top-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  padding-bottom: 6px;
  border-bottom: 1px dashed #f1f5f9;
}
.chart-title-area {
  display: flex;
  align-items: baseline;
  gap: 8px;
}
.chart-title-text {
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
}
.chart-subtitle-text {
  font-size: 11px;
  color: #94a3b8;
}
.source-tag {
  font-size: 11px;
  display: flex;
  align-items: center;
  gap: 3px;
}
.chart-canvas-wrapper {
  position: relative;
  width: 100%;
  box-sizing: border-box;
  overflow: hidden;
}
.chart-canvas-wrapper :deep(.lc-chart-container.designer-lc-chart-embed),
.chart-canvas-wrapper :deep(.lc-chart-container) {
  background: transparent !important;
  border: none !important;
  border-radius: 0 !important;
  box-shadow: none !important;
  padding: 0 !important;
  width: 100% !important;
  height: 100% !important;
  box-sizing: border-box;
}
.chart-canvas-wrapper :deep(.lc-chart-title) {
  display: none !important;
}
.chart-canvas-wrapper :deep(.lc-chart-dom) {
  width: 100% !important;
  height: 100% !important;
}
.demo-echart-dom {
  width: 100%;
}
</style>
