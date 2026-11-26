<template>
  <div class="lc-s2-pivot-wrapper" :style="{ height: height }">
    <div class="s2-top-bar" v-if="title || showToolbar">
      <div class="bar-title">{{ title }}</div>
      <div class="bar-extra">
        <el-tag size="small" type="primary" effect="plain">S2 交叉透视表</el-tag>
      </div>
    </div>
    <div :id="containerId" class="s2-container" v-loading="loading"></div>
  </div>
</template>

<script setup name="LcS2PivotSheet">
import { ref, onMounted, onBeforeUnmount, watch, computed } from 'vue'
import { PivotSheet } from '@antv/s2'
import '@antv/s2/dist/s2.min.css'
import request from '@/utils/request'

const props = defineProps({
  /** 数据源 { data: [...], fields: { rows: ['province', 'city'], columns: ['type'], values: ['price', 'cost'] }, meta: [...] } */
  data: {
    type: Object,
    default: () => null
  },
  serviceCode: {
    type: String,
    default: ''
  },
  params: {
    type: Object,
    default: () => ({})
  },
  height: {
    type: String,
    default: '460px'
  },
  title: {
    type: String,
    default: '多维业务交叉分析与指标透视表'
  },
  showToolbar: {
    type: Boolean,
    default: true
  }
})

const containerId = `s2-pivot-${Math.random().toString(36).substring(2, 9)}`
const loading = ref(false)
const remoteData = ref(null)
let s2Instance = null

const activeData = computed(() => {
  if (props.serviceCode && remoteData.value) {
    return remoteData.value
  }
  return props.data || defaultSampleData
})

const initSheet = () => {
  const container = document.getElementById(containerId)
  if (!container) return

  const s2DataConfig = activeData.value

  const s2Options = {
    width: container.clientWidth || 800,
    height: container.clientHeight || 400,
    showSeriesNumber: true,
    totals: {
      row: {
        showGrandTotals: true,
        showSubTotals: true,
        reverseLayout: true,
        reverseSubLayout: true,
        subTotalsDimensions: ['province'],
        calcGrandTotals: {
          aggregation: 'SUM'
        },
        calcSubTotals: {
          aggregation: 'SUM'
        }
      },
      col: {
        showGrandTotals: true,
        showSubTotals: true,
        reverseLayout: true,
        reverseSubLayout: true,
        calcGrandTotals: {
          aggregation: 'SUM'
        },
        calcSubTotals: {
          aggregation: 'SUM'
        }
      }
    },
    style: {
      cellCfg: {
        height: 32
      }
    }
  }

  try {
    if (s2Instance) {
      s2Instance.destroy()
      s2Instance = null
    }

    s2Instance = new PivotSheet(container, s2DataConfig, s2Options)
    s2Instance.render()
  } catch (err) {
    console.warn('[LcS2PivotSheet] render failed:', err)
  }
}

const fetchDataService = async () => {
  if (!props.serviceCode) return
  loading.value = true
  try {
    const res = await request({
      url: `/api/lc/data-service/${props.serviceCode}`,
      method: 'post',
      data: props.params || {}
    })
    let payload = res?.data || res?.rows || res
    if (typeof payload === 'string') {
      try { payload = JSON.parse(payload) } catch (_) {}
    }
    if (payload && payload.data && payload.fields) {
      remoteData.value = payload
      if (s2Instance) {
        s2Instance.setDataCfg(payload)
        s2Instance.render(true)
      }
    } else if (Array.isArray(payload) && payload.length > 0) {
      // 兼容直接返回明细记录数组的普通 SQL 数据服务
      const firstRow = payload[0]
      const stringKeys = []
      const numberKeys = []
      Object.keys(firstRow).forEach((k) => {
        const val = firstRow[k]
        if (typeof val === 'number' || (!isNaN(Number(val)) && val !== '' && val !== null && !['id', 'code'].includes(k))) {
          numberKeys.push(k)
        } else {
          stringKeys.push(k)
        }
      })
      const rows = stringKeys.slice(0, 2)
      const columns = stringKeys.slice(2, 3)
      const values = numberKeys.length > 0 ? numberKeys : [Object.keys(firstRow)[0]]
      const autoDataCfg = {
        fields: {
          rows: rows.length > 0 ? rows : [stringKeys[0] || 'id'],
          columns: columns,
          values: values
        },
        data: payload
      }
      remoteData.value = autoDataCfg
      if (s2Instance) {
        s2Instance.setDataCfg(autoDataCfg)
        s2Instance.render(true)
      }
    }
  } catch (err) {
    console.warn('[LcS2PivotSheet] fetch failed:', err)
  } finally {
    loading.value = false
  }
}

watch(() => props.serviceCode, () => fetchDataService())
watch(() => props.params, () => fetchDataService(), { deep: true })

onMounted(() => {
  setTimeout(() => {
    initSheet()
  }, 100)
})

onBeforeUnmount(() => {
  if (s2Instance) {
    s2Instance.destroy()
    s2Instance = null
  }
})

// 默认演示数据：全国各省市、多产品品类的营收与毛利多维交叉表
const defaultSampleData = {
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
    { province: '北京市', city: '朝阳区', category: '智能硬件', sales: 980, profit: 260 },
    { province: '北京市', city: '朝阳区', category: '云原生服务', sales: 1450, profit: 540 },
    { province: '上海市', city: '浦东新区', category: '智能硬件', sales: 1680, profit: 490 },
    { province: '上海市', city: '浦东新区', category: '云原生服务', sales: 2100, profit: 850 },
    { province: '上海市', city: '徐汇区', category: '智能硬件', sales: 860, profit: 220 },
    { province: '上海市', city: '徐汇区', category: '云原生服务', sales: 1150, profit: 410 },
    { province: '广东省', city: '深圳市', category: '智能硬件', sales: 2200, profit: 680 },
    { province: '广东省', city: '深圳市', category: '云原生服务', sales: 1950, profit: 790 },
    { province: '广东省', city: '广州市', category: '智能硬件', sales: 1350, profit: 390 },
    { province: '广东省', city: '广州市', category: '云原生服务', sales: 1280, profit: 460 },
    { province: '浙江省', city: '杭州市', category: '智能硬件', sales: 1420, profit: 430 },
    { province: '浙江省', city: '杭州市', category: '云原生服务', sales: 2300, profit: 920 }
  ]
}
</script>

<style scoped>
.lc-s2-pivot-wrapper {
  width: 100%;
  display: flex;
  flex-direction: column;
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  overflow: hidden;
}
.s2-top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  background: #f8fafc;
  border-bottom: 1px solid #e2e8f0;
}
.bar-title {
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
}
.s2-container {
  flex: 1;
  width: 100%;
  overflow: hidden;
}
</style>
