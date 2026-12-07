<template>
  <div class="cache-page">
    <mobile-page-header title="缓存监控">
      <template #right>
        <span class="header-action" @click="getList">
          <van-icon name="replay" size="18" />
        </span>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <!-- 基本信息 -->
      <div class="info-card">
        <div class="card-title">
          <van-icon name="desktop-o" />
          <span class="title-text">基本信息</span>
        </div>
        <div class="info-list">
          <div v-for="row in basicRows" :key="row.label" class="field-row">
            <span class="field-label">{{ row.label }}</span>
            <span class="field-value">{{ row.value }}</span>
          </div>
        </div>
      </div>

      <!-- 内存占用 -->
      <div class="info-card">
        <div class="card-title">
          <van-icon name="bar-chart-o" />
          <span class="title-text">内存占用</span>
        </div>
        <div class="info-list">
          <div v-for="row in memoryRows" :key="row.label" class="field-row">
            <span class="field-label">{{ row.label }}</span>
            <span class="field-value">{{ row.value }}</span>
          </div>
        </div>
        <div class="card-action" @click="detailVisible = true">
          <span>查看全部运行参数</span>
          <van-icon name="arrow" />
        </div>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="chart-list">
          <div class="chart-card">
            <div class="card-title">
              <van-icon name="chart-trending-o" />
              <span class="title-text">命令统计</span>
            </div>
            <div class="chart-container" ref="commandstats"></div>
          </div>

          <div class="chart-card">
            <div class="card-title">
              <van-icon name="clock-o" />
              <span class="title-text">内存消耗占比</span>
            </div>
            <div class="chart-container" ref="usedmemory"></div>
          </div>

          <div class="chart-card">
            <div class="card-title">
              <van-icon name="bar-chart-o" />
              <span class="title-text">命令调用次数</span>
            </div>
            <div class="chart-container chart-container-tall" ref="commandcount"></div>
          </div>

          <div class="chart-card">
            <div class="card-title">
              <van-icon name="cluster-o" />
              <span class="title-text">内存容量对比</span>
            </div>
            <div class="chart-container" ref="memoryprofile"></div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && !hasData" description="暂无缓存监控数据" />
          <div v-if="!loading && hasData" class="load-more" @click="getList">刷新图表数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 运行参数详情 -->
    <van-popup v-model:show="detailVisible" position="bottom" round :style="{ height: '78%' }" @closed="getList">
      <div class="detail-panel">
        <div class="panel-header">
          <h3 class="panel-title">运行参数详情</h3>
          <span class="panel-action" @click="detailVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="detail-body">
          <div v-for="row in detailRows" :key="row.label" class="field-row">
            <span class="field-label">{{ row.label }}</span>
            <span class="field-value">{{ row.value }}</span>
          </div>
        </div>
        <div class="panel-footer">
          <div class="footer-btns">
            <van-button round block plain @click="detailVisible = false">取 消</van-button>
            <van-button round block type="primary" @click="getList">刷 新</van-button>
          </div>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { getCache } from '@/api/monitor/cache'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'
import * as echarts from 'echarts/core'
import { PieChart, GaugeChart, BarChart } from 'echarts/charts'
import { TooltipComponent, LegendComponent, GridComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'

echarts.use([PieChart, GaugeChart, BarChart, TooltipComponent, LegendComponent, GridComponent, CanvasRenderer])

/** 与电脑版 macarons 主题一致的配色 */
const MACARONS_COLORS = ['#2ec7c9', '#b6a2de', '#5ab1ef', '#ffb980', '#d87a80', '#8d98b3', '#e5cf0d', '#97b552']

const loading = ref(true)
const refreshing = ref(false)
const hasData = ref(false)
const detailVisible = ref(false)
const cache = ref({})

const commandstats = ref(null)
const usedmemory = ref(null)
const commandcount = ref(null)
const memoryprofile = ref(null)
const chartInstances = []

/** Redis 基本信息，字段名与电脑版一致 */
const basicRows = computed(() => {
  const info = cache.value.info || {}
  return [
    { label: 'Redis版本', value: info.redis_version },
    { label: '运行模式', value: info.redis_mode == 'standalone' ? '单机' : '集群' },
    { label: '端口', value: info.tcp_port },
    { label: '客户端数', value: info.connected_clients },
    { label: '运行时间(天)', value: info.uptime_in_days },
    { label: '使用内存', value: info.used_memory_human },
    { label: '使用CPU', value: info.used_cpu_user_children ? parseFloat(info.used_cpu_user_children).toFixed(2) : '' },
    { label: '内存配置', value: info.maxmemory_human },
    { label: 'AOF是否开启', value: info.aof_enabled == '0' ? '否' : '是' },
    { label: 'RDB是否成功', value: info.rdb_last_bgsave_status },
    { label: 'Key数量', value: cache.value.dbSize },
    {
      label: '网络入口/出口',
      value: info.instantaneous_input_kbps !== undefined
        ? `${info.instantaneous_input_kbps}kps/${info.instantaneous_output_kbps}kps`
        : ''
    }
  ].map(row => ({
    label: row.label,
    value: row.value === undefined || row.value === null || row.value === '' ? '-' : row.value
  }))
})

/** 内存相关运行参数 */
const memoryRows = computed(() => {
  const info = cache.value.info || {}
  return [
    { label: '峰值内存', value: info.used_memory_peak_human },
    { label: '启动内存', value: info.used_memory_startup },
    { label: '内存碎片率', value: info.mem_fragmentation_ratio },
    { label: 'Lua占用内存', value: info.used_memory_lua_human },
    { label: 'RDB快照占用', value: info.used_memory_rdb_human },
    { label: '过期Key数量', value: info.expired_keys },
    { label: '淘汰Key数量', value: info.evicted_keys }
  ].map(row => ({
    label: row.label,
    value: row.value === undefined || row.value === null || row.value === '' ? '-' : row.value
  }))
})

/** 弹层内的完整运行参数 */
const detailRows = computed(() => [
  ...basicRows.value.map(row => ({ label: `基本信息 · ${row.label}`, value: row.value })),
  ...memoryRows.value.map(row => ({ label: `内存 · ${row.label}`, value: row.value }))
])

/** 取数字，非数字一律归零 */
function toNumber(value) {
  const num = Number(value)
  return isNaN(num) ? 0 : num
}

/** 给每个图表容器按实际宽度等比例设高，避免写死像素宽 */
function syncChartSize(container) {
  if (!container) return
  const width = container.clientWidth
  if (width > 0) {
    container.style.height = `${Math.max(220, Math.round(width * 0.75))}px`
  }
}

/** 渲染完成后按卡片实际宽度初始化并 resize */
function renderCharts() {
  const containers = [commandstats.value, usedmemory.value, commandcount.value, memoryprofile.value]
  containers.forEach(container => {
    if (container) syncChartSize(container)
  })

  chartInstances.forEach(instance => instance.dispose())
  chartInstances.length = 0

  const option = buildOption()
  containers.forEach(container => {
    if (!container || !container.clientWidth) return
    const instance = echarts.init(container, { color: MACARONS_COLORS })
    instance.setOption(option)
    instance.resize()
    chartInstances.push(instance)
  })
}

/** 四个图表共用同一份缓存监控数据 */
function buildOption() {
  const info = cache.value.info || {}
  const commandStats = cache.value.commandStats || []
  const usedMemory = toNumber(info.used_memory)
  const maxMemory = toNumber(info.maxmemory)
  const usedRatio = maxMemory ? Math.min(100, Math.round((usedMemory / maxMemory) * 1000) / 10) : 0

  return {
    tooltip: {
      trigger: 'item',
      confine: true,
      formatter: params => {
        if (params.seriesType === 'bar') {
          return `${params.name} : ${params.value}`
        }
        if (params.seriesType === 'gauge') {
          return `${params.seriesName} : ${params.value}%`
        }
        return `${params.name} : ${params.value} (${params.percent}%)`
      }
    },
    legend: {
      type: 'scroll',
      bottom: 0,
      itemWidth: 8,
      itemHeight: 8,
      textStyle: { fontSize: 10 }
    },
    series: [
      {
        name: '命令',
        type: 'pie',
        roseType: 'radius',
        radius: ['22%', '62%'],
        center: ['50%', '46%'],
        data: commandStats.map(item => ({ name: item.name, value: toNumber(item.value) })),
        animationEasing: 'cubicInOut',
        animationDuration: 1000
      },
      {
        name: '内存消耗',
        type: 'gauge',
        min: 0,
        max: 100,
        center: ['50%', '55%'],
        radius: '78%',
        progress: { show: true, width: 10 },
        detail: {
          offsetCenter: [0, '38%'],
          fontSize: 14,
          formatter: () => (maxMemory ? `${usedRatio}%` : '未配置上限')
        },
        data: [{ value: usedRatio, name: '内存消耗' }]
      },
      {
        name: '命令调用次数',
        type: 'bar',
        barMaxWidth: 22,
        grid: { left: 8, right: 12, top: 16, bottom: 34, containLabel: true },
        xAxis: {
          type: 'category',
          data: commandStats.map(item => item.name),
          axisLabel: { fontSize: 10, interval: 0, rotate: commandStats.length > 6 ? 40 : 0 }
        },
        yAxis: {
          type: 'value',
          axisLabel: { fontSize: 10 }
        },
        data: commandStats.map(item => toNumber(item.value))
      },
      {
        name: '内存容量',
        type: 'bar',
        barMaxWidth: 22,
        grid: { left: 8, right: 12, top: 16, bottom: 34, containLabel: true },
        xAxis: {
          type: 'category',
          data: ['已用内存', '峰值内存', '内存上限'],
          axisLabel: { fontSize: 10, interval: 0 }
        },
        yAxis: {
          type: 'value',
          axisLabel: { fontSize: 10 }
        },
        data: [usedMemory, toNumber(info.used_memory_peak), maxMemory]
      }
    ]
  }
}

/** 图表按卡片实际宽度自适应 */
function handleResize() {
  const containers = [commandstats.value, usedmemory.value, commandcount.value, memoryprofile.value]
  containers.forEach(container => {
    if (!container) return
    syncChartSize(container)
    const instance = echarts.getInstanceByDom(container)
    if (instance) instance.resize()
  })
}

/** 查询缓存监控数据 */
function getList() {
  loading.value = true
  getCache().then(response => {
    cache.value = response.data || {}
    hasData.value = !!(cache.value.info || cache.value.dbSize)
    loading.value = false
    refreshing.value = false
    return nextTick()
  }).then(() => {
    renderCharts()
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

function onRefresh() {
  refreshing.value = true
  getList()
}

onMounted(() => {
  getList()
  window.addEventListener('resize', handleResize)
  window.addEventListener('orientationchange', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  window.removeEventListener('orientationchange', handleResize)
  chartInstances.forEach(instance => instance.dispose())
  chartInstances.length = 0
})
</script>

<style lang="scss" scoped>
.cache-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
}

.page-body {
  padding: 12px;
}

.header-action {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  color: #fff;
}

.card-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  font-weight: 700;
  color: #0F172A;

  .title-text {
    flex: 1;
    min-width: 0;
  }
}

.info-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  margin-bottom: 10px;

  .card-title {
    margin-bottom: 10px;
    color: #3B82F6;
  }
}

.info-list {
  .field-row {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    padding: 8px 12px;
    margin-bottom: 6px;
    border-radius: 10px;
    background: #F8FAFC;
    font-size: 12px;

    &:last-child {
      margin-bottom: 0;
    }

    .field-label {
      flex-shrink: 0;
      width: 88px;
      color: #94A3B8;
    }

    .field-value {
      flex: 1;
      min-width: 0;
      color: #334155;
      word-break: break-all;
    }
  }
}

.card-action {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  min-height: 44px;
  margin-top: 8px;
  border-top: 1px solid #F1F5F9;
  color: #3B82F6;
  font-size: 13px;
}

.chart-list {
  display: flex;
  flex-direction: column;
  gap: 10px;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.chart-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;

  .card-title {
    margin-bottom: 6px;
    color: #3B82F6;
  }

  .chart-container {
    width: 100%;
    min-width: 0;
    height: 260px;
  }

  .chart-container-tall {
    height: 300px;
  }
}

.load-more {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 44px;
  text-align: center;
  color: #3B82F6;
  font-size: 13px;
}

/* 详情弹层 */
.detail-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .panel-header {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-shrink: 0;
    padding: 16px;

    .panel-title {
      flex: 1;
      min-width: 0;
      margin: 0;
      font-size: 17px;
      font-weight: 700;
      color: #0F172A;
    }

    .panel-action {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 44px;
      height: 44px;
      color: #64748B;
    }
  }

  .detail-body {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 0 16px 16px;

    .field-row {
      display: flex;
      align-items: flex-start;
      gap: 10px;
      padding: 10px 12px;
      margin-bottom: 8px;
      border-radius: 12px;
      background: #F1F5F9;
      font-size: 12px;

      .field-label {
        flex-shrink: 0;
        width: 108px;
        color: #94A3B8;
      }

      .field-value {
        flex: 1;
        min-width: 0;
        color: #334155;
        word-break: break-all;
      }
    }
  }

  .panel-footer {
    flex-shrink: 0;
    padding: 12px 16px;
    padding-bottom: calc(12px + env(safe-area-inset-bottom));
    border-top: 1px solid #F1F5F9;
    background: #fff;

    .footer-btns {
      display: flex;
      align-items: center;
      gap: 10px;

      .van-button {
        flex: 1;
        min-width: 0;
      }
    }
  }
}
</style>
