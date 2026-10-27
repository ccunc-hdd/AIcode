<template>
  <div class="dashboard-container">
    <!-- 顶部标题栏 -->
    <div class="header-bar">
      <div class="header-title">
        <i class="fa fa-chart-bar"></i>
        <span>教学资源统计分析</span>
      </div>
      <div class="header-right">
        <span class="header-time">{{ currentDateTime }}</span>
        <span class="header-refresh">最后刷新：{{ lastRefreshTime }}</span>
        <el-button
          circle
          size="small"
          type="primary"
          :loading="refreshing"
          @click="handleRefresh"
        >
          <el-icon><Refresh /></el-icon>
        </el-button>
        <el-button
          circle
          size="small"
          type="primary"
          @click="toggleFullscreen"
        >
          <el-icon><FullScreen /></el-icon>
        </el-button>
      </div>
    </div>

    <!-- 全局筛选区 -->
    <div class="filter-bar">
      <div class="filter-item">
        <span class="filter-label">资源类型：</span>
        <el-checkbox-group v-model="selectedTypes" @change="onFilterChange">
          <el-checkbox v-for="t in resourceTypes" :key="t.value" :label="t.value">
            {{ t.label }}
          </el-checkbox>
        </el-checkbox-group>
      </div>
      <div class="filter-item">
        <span class="filter-label">所属分类：</span>
        <el-cascader
          v-model="selectedCategory"
          :options="categoryOptions"
          :props="{ checkStrictly: true, multiple: true }"
          clearable
          collapse-tags
          placeholder="全部分类"
          style="width: 240px"
          @change="onFilterChange"
        />
      </div>
      <div class="filter-item">
        <span class="filter-label">审核状态：</span>
        <el-select
          v-model="auditState"
          placeholder="全部"
          clearable
          style="width: 140px"
          @change="onFilterChange"
        >
          <el-option label="全部" value="" />
          <el-option label="待审核" value="pending" />
          <el-option label="已通过" value="approved" />
          <el-option label="已拒绝" value="rejected" />
          <el-option label="启用" value="enabled" />
          <el-option label="停用" value="disabled" />
        </el-select>
      </div>
      <div class="filter-item">
        <span class="filter-label">发布时间：</span>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          style="width: 260px"
          @change="onFilterChange"
        />
      </div>
    </div>

    <!-- 核心指标卡片区 -->
    <div class="indicator-cards">
      <div
        v-for="card in indicatorCards"
        :key="card.key"
        class="indicator-card"
        :style="{ background: card.gradient }"
        @click="handleCardClick(card)"
      >
        <div class="card-left">
          <div class="card-value">{{ card.value }}</div>
          <div class="card-label">{{ card.label }}</div>
          <div class="card-delta">{{ card.delta }}</div>
        </div>
        <div class="card-icon">
          <el-icon :size="30"><component :is="card.icon" /></el-icon>
        </div>
      </div>
    </div>

    <!-- 中部双图区 -->
    <div class="charts-row">
      <div class="chart-panel">
        <div class="panel-title">
          <i class="fa fa-pie-chart"></i>
          <span>资源分类分布</span>
          <span class="more" @click="showMore('category')">更多</span>
        </div>
        <div class="panel-body category-panel-body">
          <div class="chart-left" ref="categoryChartRef" style="height: 300px; flex: 1;"></div>
          <div class="type-switch">
            <el-radio-group
              v-model="categoryType"
              size="small"
              @change="onCategoryTypeChange"
            >
              <el-radio-button v-for="t in resourceTypes" :key="t.value" :label="t.value">
                {{ t.label }}
              </el-radio-button>
            </el-radio-group>
          </div>
        </div>
      </div>
      <div class="chart-panel">
        <div class="panel-title">
          <i class="fa fa-bar-chart"></i>
          <span>资源状态统计</span>
          <span class="more" @click="showMore('status')">更多</span>
        </div>
        <div class="panel-body">
          <div ref="statusChartRef" style="height: 300px;"></div>
        </div>
      </div>
    </div>

    <!-- 趋势分析区 -->
    <div class="chart-panel trend-panel">
      <div class="panel-title">
        <i class="fa fa-line-chart"></i>
        <span>资源新增趋势</span>
        <span class="more" @click="showMore('trend')">更多</span>
      </div>
      <div class="panel-body">
        <div class="trend-controls">
          <el-radio-group
            v-model="trendGranularity"
            size="small"
            @change="onTrendGranularityChange"
          >
            <el-radio-button label="day">近30天</el-radio-button>
            <el-radio-button label="month">近12个月</el-radio-button>
          </el-radio-group>
        </div>
        <div ref="trendChartRef" style="height: 320px;"></div>
      </div>
    </div>

    <!-- 最新资源动态列表 -->
    <div class="chart-panel list-panel">
      <div class="panel-title">
        <i class="fa fa-list-alt"></i>
        <span>最新资源动态</span>
        <span class="more" @click="showMore('list')">更多</span>
      </div>
      <div class="panel-body">
        <el-tabs v-model="activeTab" @tab-change="onTabChange">
          <el-tab-pane
            v-for="t in resourceTypes"
            :key="t.value"
            :label="t.label"
            :name="t.value"
          />
        </el-tabs>
        <el-table
          :data="latestList"
          style="width: 100%"
          height="280"
          @row-click="handleRowClick"
        >
          <el-table-column prop="name" label="资源名称" min-width="180" show-overflow-tooltip />
          <el-table-column prop="type" label="资源类型" width="100" />
          <el-table-column prop="category" label="所属分类" width="120" />
          <el-table-column prop="status" label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.statusTag" size="small">{{ row.statusText }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="owner" label="负责人" width="100" />
          <el-table-column prop="updateTime" label="更新时间" width="160" />
          <el-table-column label="操作" width="100" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click.stop="handleRowClick(row)">查看</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <!-- 底部信息栏 -->
    <div class="footer-bar">
      <span>数据更新时间：{{ lastRefreshTime }}</span>
      <span>数据来源：课程管理、培训班管理、在线考试考场管理、试卷管理、试题管理等模块</span>
      <span>当前筛选：资源类型 {{ selectedTypes.length ? selectedTypes.join('、') : '全部' }}；审核状态 {{ auditState || '全部' }}；时间范围 {{ dateRange ? dateRange.join(' 至 ') : '全部' }}</span>
    </div>

    <!-- 详情弹窗 -->
    <el-dialog
      v-model="detailVisible"
      :title="detailTitle"
      width="80%"
      top="5vh"
      destroy-on-close
    >
      <iframe :src="detailUrl" frameborder="0" style="width: 100%; height: 70vh;"></iframe>
    </el-dialog>

    <!-- 刷新进度弹窗 -->
    <el-dialog
      v-model="refreshDialogVisible"
      title="数据刷新中"
      width="320px"
      :show-close="false"
      :close-on-click-modal="false"
    >
      <el-progress
        :percentage="refreshProgress"
        :stroke-width="12"
        striped
        striped-flow
        :duration="8"
      />
      <div class="refresh-tip">正在更新资源数据，请稍候...</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted, onUnmounted } from 'vue';
import { useRouter } from 'vue-router';
import * as echarts from 'echarts';
import request from '@/utils/request';
import {
  Refresh,
  FullScreen,
  DataLine,
  School,
  Monitor,
  Document,
  Files
} from '@element-plus/icons-vue';

const router = useRouter();

// ==================== 基础数据 ====================
const resourceTypes = [
  { label: '课程', value: 'course', icon: School, listPath: '/dynamic/lc_kc/kcglgl_6926_0', detailPath: '/dynamic/lc_kc/kcglxqy_6926_1' },
  { label: '培训班', value: 'train', icon: DataLine, listPath: '/dynamic/lc_pxb/pxbgl_4134_0', detailPath: '/dynamic/lc_pxb/pxbxqy_4134_1' },
  { label: '考场', value: 'exam', icon: Monitor, listPath: '/dynamic/lc_kcgl/zxkskcglgl_2725_0', detailPath: '/dynamic/lc_kcgl/zxkskcglxqy_2725_1' },
  { label: '试卷', value: 'paper', icon: Document, listPath: '/dynamic/lc_sjgl/sjglgl_7888_0', detailPath: '/dynamic/lc_sjgl/sjglxqy_7888_1' },
  { label: '试题', value: 'question', icon: Files, listPath: '/dynamic/lc_stgl/stglgl_6371_0', detailPath: '/dynamic/lc_stgl/stglxqy_6371_1' }
];

const selectedTypes = ref(['course', 'train', 'exam', 'paper', 'question']);
const selectedCategory = ref([]);
const auditState = ref('');
const dateRange = ref([]);

const categoryOptions = ref([]);

// ==================== 指标卡片数据 ====================
const cardGradients = {
  course: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
  train: 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)',
  exam: 'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)',
  paper: 'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)',
  question: 'linear-gradient(135deg, #fa709a 0%, #fee140 100%)'
};
const indicatorCards = ref([]);

// ==================== 时间与状态 ====================
const currentDateTime = ref('');
const lastRefreshTime = ref('--');
const refreshing = ref(false);
const refreshProgress = ref(0);
const refreshDialogVisible = ref(false);
let clockTimer = null;

// ==================== 图表相关 ====================
const categoryChartRef = ref(null);
const statusChartRef = ref(null);
const trendChartRef = ref(null);
let categoryChart = null;
let statusChart = null;
let trendChart = null;

const categoryType = ref('course');
const trendGranularity = ref('day');
const activeTab = ref('course');

// ==================== 图表与列表数据 ====================
const categoryDistData = ref([]);
const statusStatData = ref([]);
const trendData = ref([]);
const latestList = ref([]);

// ==================== 详情弹窗 ====================
const detailVisible = ref(false);
const detailTitle = ref('');
const detailUrl = ref('');

// ==================== 工具函数 ====================
const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id');
  if (appId && !path.startsWith('/app/')) return `/app/${appId}${path}`;
  return path;
};

const callDataService = async (code, params) => {
  const res = await request({
    url: `/api/lc/data-service/${code}`,
    method: 'post',
    data: params || {}
  });
  if (res && res.code === 200) return res.data || [];
  return [];
};

const statusTagMap = {
  启用: 'success',
  上架: 'success',
  已通过: 'success',
  停用: 'info',
  下架: 'info',
  已驳回: 'danger',
  驳回: 'danger',
  待审核: 'warning',
  审核中: 'warning',
  草稿: 'warning'
};
const statusTagOf = (status) => statusTagMap[status] || 'primary';

// ==================== 数据加载 ====================
const loadIndicators = async () => {
  const data = await callDataService('api_stats_zyzs');
  const totalMap = {};
  const enabledMap = {};
  data.forEach((d) => {
    totalMap[d.resource_type] = Number(d.total || 0);
    enabledMap[d.resource_type] = Number(d.enabled || 0);
  });
  indicatorCards.value = resourceTypes.map((t) => ({
    key: t.value,
    label: `${t.label}总数`,
    value: totalMap[t.value] ?? 0,
    delta: `启用 ${enabledMap[t.value] ?? 0} 个`,
    gradient: cardGradients[t.value],
    icon: t.icon,
    listPath: t.listPath
  }));
};

const loadCategoryDist = async () => {
  const data = await callDataService('api_stats_flfb', { resourceType: categoryType.value });
  categoryDistData.value = data.map((d) => ({ name: d.category_name, value: Number(d.cnt || 0) }));
  nextTick(renderCategoryChart);
};

const loadStatusStat = async () => {
  statusStatData.value = await callDataService('api_stats_zttj');
  nextTick(renderStatusChart);
};

const loadTrend = async () => {
  trendData.value = await callDataService('api_stats_qsfx', { granularity: trendGranularity.value });
  nextTick(renderTrendChart);
};

const loadLatest = async () => {
  const data = await callDataService('api_stats_zxdt', { resourceType: activeTab.value });
  latestList.value = data.map((d) => ({
    id: d.id,
    name: d.name,
    type: d.type,
    category: d.category,
    status: d.status,
    statusText: d.status || '--',
    statusTag: statusTagOf(d.status),
    owner: d.owner,
    updateTime: d.update_time
  }));
};

const loadCategoryOptions = async () => {
  const data = await callDataService('api_category_options');
  const typeLabelMap = {
    course: '课程分类',
    train: '培训分类',
    exam: '考试类型',
    paper: '试卷分类',
    question: '试题分类'
  };
  categoryOptions.value = resourceTypes.map((t) => ({
    value: t.value,
    label: typeLabelMap[t.value],
    children: data
      .filter((d) => d.resource_type === t.value)
      .map((d) => ({ value: d.category_name, label: d.category_name }))
  }));
};

const loadAll = async () => {
  try {
    await Promise.all([
      loadIndicators(),
      loadCategoryDist(),
      loadStatusStat(),
      loadTrend(),
      loadLatest(),
      loadCategoryOptions()
    ]);
  } catch (e) {
    console.error('教学资源统计分析数据加载失败:', e);
  }
  lastRefreshTime.value = new Date().toLocaleTimeString();
};

// ==================== 交互函数 ====================
const handleRefresh = async () => {
  if (refreshing.value) return;
  refreshing.value = true;
  refreshDialogVisible.value = true;
  refreshProgress.value = 0;
  const timer = setInterval(() => {
    refreshProgress.value += Math.floor(Math.random() * 15) + 5;
    if (refreshProgress.value >= 100) {
      refreshProgress.value = 100;
      clearInterval(timer);
      setTimeout(async () => {
        await loadAll();
        refreshDialogVisible.value = false;
        refreshing.value = false;
      }, 300);
    }
  }, 200);
};

const toggleFullscreen = () => {
  if (!document.fullscreenElement) {
    document.documentElement.requestFullscreen();
  } else {
    if (document.exitFullscreen) {
      document.exitFullscreen();
    }
  }
};

const handleCardClick = (card) => {
  if (card.listPath) router.push(getRoutePath(card.listPath));
};

const handleRowClick = (row) => {
  const typeObj = resourceTypes.find((t) => t.value === activeTab.value);
  if (typeObj) {
    detailTitle.value = `${row.name} - 详情`;
    detailUrl.value = getRoutePath(typeObj.detailPath + `?id=${row.id}&mode=view`);
    detailVisible.value = true;
  }
};

const showMore = (type) => {
  const key = type === 'list' ? activeTab.value : categoryType.value;
  const tObj = resourceTypes.find((t) => t.value === key);
  if (tObj) router.push(getRoutePath(tObj.listPath));
};

const onFilterChange = () => {
  loadAll();
};

const onCategoryTypeChange = () => {
  loadCategoryDist();
};

const onTrendGranularityChange = () => {
  loadTrend();
};

const onTabChange = () => {
  loadLatest();
};

// ==================== 图表渲染 ====================
const renderCategoryChart = () => {
  if (!categoryChartRef.value) return;
  if (categoryChart) categoryChart.dispose();

  const data = categoryDistData.value || [];
  categoryChart = echarts.init(categoryChartRef.value);
  categoryChart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'item' },
    legend: {
      orient: 'vertical',
      right: 10,
      top: 'center',
      textStyle: { color: '#c0d0e0' }
    },
    series: [
      {
        name: '资源分类',
        type: 'pie',
        radius: ['45%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 6,
          borderColor: '#0d1b2a',
          borderWidth: 2
        },
        label: { show: false },
        emphasis: {
          label: { show: true, fontSize: 14, fontWeight: 'bold', color: '#fff' }
        },
        data
      }
    ]
  });
};

const renderStatusChart = () => {
  if (!statusChartRef.value) return;
  if (statusChart) statusChart.dispose();

  const selectedTypeList = selectedTypes.value.length ? selectedTypes.value : ['course'];
  const categories = [];
  const statusSet = new Set();

  selectedTypeList.forEach((typeKey) => {
    const typeObj = resourceTypes.find((t) => t.value === typeKey);
    if (typeObj) categories.push(typeObj.label);
  });
  statusStatData.value.forEach((d) => {
    if (selectedTypeList.includes(d.resource_type)) statusSet.add(d.status_name);
  });
  const statusKeys = Array.from(statusSet);

  const seriesData = statusKeys.map((status) => ({
    name: status,
    type: 'bar',
    stack: 'total',
    emphasis: { focus: 'series' },
    data: selectedTypeList.map((typeKey) => {
      const item = statusStatData.value.find((d) => d.resource_type === typeKey && d.status_name === status);
      return item ? Number(item.cnt || 0) : 0;
    }),
    itemStyle: { borderRadius: 4 }
  }));

  if (!seriesData.length) {
    seriesData.push({ name: '启用', type: 'bar', data: [0] });
    categories.push('暂无数据');
  }

  statusChart = echarts.init(statusChartRef.value);
  statusChart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    legend: {
      bottom: 0,
      textStyle: { color: '#c0d0e0' }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '15%',
      top: '10%',
      containLabel: true
    },
    xAxis: {
      type: 'value',
      axisLabel: { color: '#c0d0e0' },
      splitLine: { lineStyle: { color: 'rgba(255,255,255,0.1)' } }
    },
    yAxis: {
      type: 'category',
      data: categories,
      axisLabel: { color: '#c0d0e0', fontSize: 12 },
      axisLine: { lineStyle: { color: 'rgba(255,255,255,0.2)' } }
    },
    series: seriesData
  });
};

const renderTrendChart = () => {
  if (!trendChartRef.value) return;
  if (trendChart) trendChart.dispose();

  const periodSet = new Set();
  trendData.value.forEach((d) => periodSet.add(d.period));
  const periods = Array.from(periodSet).sort();

  const seriesData = resourceTypes.map((t) => {
    const cntMap = {};
    trendData.value.forEach((d) => {
      if (d.resource_type === t.value) cntMap[d.period] = Number(d.cnt || 0);
    });
    return {
      name: t.label,
      type: 'line',
      smooth: true,
      symbol: 'circle',
      symbolSize: 6,
      lineStyle: { width: 3 },
      data: periods.map((p) => cntMap[p] ?? 0)
    };
  });

  trendChart = echarts.init(trendChartRef.value);
  trendChart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'axis' },
    legend: {
      top: 0,
      textStyle: { color: '#c0d0e0' }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      top: '18%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: periods,
      axisLabel: { color: '#c0d0e0' },
      axisLine: { lineStyle: { color: 'rgba(255,255,255,0.2)' } }
    },
    yAxis: {
      type: 'value',
      axisLabel: { color: '#c0d0e0' },
      splitLine: { lineStyle: { color: 'rgba(255,255,255,0.1)' } }
    },
    series: seriesData
  });
};

// ==================== 时钟与元数据 ====================
const updateClock = () => {
  const now = new Date();
  currentDateTime.value = now.toLocaleString('zh-CN', { hour12: false });
};

const setMeta = () => {
  document.title = '教学资源统计分析 - 在线学习考试系统';
  let keywords = document.querySelector('meta[name="keywords"]');
  if (!keywords) {
    keywords = document.createElement('meta');
    keywords.name = 'keywords';
    document.head.appendChild(keywords);
  }
  keywords.content = '在线学习,考试系统,教学资源,统计分析,课程,培训班,考场,试卷,试题';
  let description = document.querySelector('meta[name="description"]');
  if (!description) {
    description = document.createElement('meta');
    description.name = 'description';
    document.head.appendChild(description);
  }
  description.content = '工作门户教学资源统计分析大屏，展示课程、培训班、考场、试卷、试题等核心指标与趋势。';
};

// ==================== 生命周期 ====================
onMounted(() => {
  setMeta();
  updateClock();
  clockTimer = setInterval(updateClock, 1000);
  loadAll();
  nextTick(() => {
    window.addEventListener('resize', handleResize);
  });
});

onUnmounted(() => {
  if (clockTimer) clearInterval(clockTimer);
  window.removeEventListener('resize', handleResize);
  if (categoryChart) categoryChart.dispose();
  if (statusChart) statusChart.dispose();
  if (trendChart) trendChart.dispose();
});

const handleResize = () => {
  if (categoryChart) categoryChart.resize();
  if (statusChart) statusChart.resize();
  if (trendChart) trendChart.resize();
};
</script>

<style scoped>
@import url('https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.0.0-beta3/css/all.min.css');

.dashboard-container {
  min-height: 100vh;
  background: #0d1b2a;
  padding: 16px;
  color: #e0e6ed;
  font-family: 'Helvetica Neue', Helvetica, Arial, sans-serif;
  box-sizing: border-box;
  overflow-x: hidden;
  scrollbar-width: thin;
}

/* 顶部标题栏 */
.header-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: linear-gradient(135deg, #1b2a41 0%, #0f1e30 100%);
  padding: 12px 20px;
  border-radius: 8px;
  margin-bottom: 16px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.3);
}

.header-title {
  font-size: 22px;
  font-weight: bold;
  color: #fff;
  display: flex;
  align-items: center;
  gap: 10px;
}

.header-title i {
  color: #4facfe;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 14px;
  color: #b0c4de;
}

.header-time,
.header-refresh {
  white-space: nowrap;
}

/* 全局筛选区 */
.filter-bar {
  background: #16273d;
  padding: 14px 18px;
  border-radius: 8px;
  margin-bottom: 16px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 20px;
  box-shadow: 0 2px 6px rgba(0,0,0,0.2);
  scrollbar-width: thin;
}

.filter-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.filter-label {
  color: #b0c4de;
  font-size: 14px;
  white-space: nowrap;
}

/* 指标卡片 */
.indicator-cards {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  overflow: hidden;
}

.indicator-card {
  flex: 1;
  min-width: 0;
  border-radius: 10px;
  padding: 12px 16px;
  color: #fff;
  display: flex;
  justify-content: space-between;
  align-items: center;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
  height: 90px;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(0,0,0,0.25);
}

.indicator-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(0,0,0,0.4);
}

.card-left {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.card-value {
  font-size: 28px;
  font-weight: bold;
  line-height: 1;
}

.card-label {
  font-size: 14px;
  opacity: 0.9;
}

.card-delta {
  font-size: 12px;
  opacity: 0.8;
}

.card-icon {
  opacity: 0.9;
}

/* 标题行通用 */
.panel-title {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  background: linear-gradient(90deg, #eef2f7 0%, #dbe4f0 100%);
  border-radius: 8px 8px 0 0;
  color: #2c3e50;
  font-weight: 600;
  font-size: 15px;
}

.panel-title i {
  font-size: 16px;
}

.panel-title .more {
  margin-left: auto;
  cursor: pointer;
  color: #5a7a9a;
  font-size: 13px;
  transition: color 0.2s;
}

.panel-title .more:hover {
  color: #2c3e50;
}

/* 图表面板 */
.chart-panel {
  background: #16273d;
  border-radius: 8px;
  margin-bottom: 16px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.2);
  overflow: hidden;
}

.charts-row {
  display: flex;
  gap: 16px;
  margin-bottom: 16px;
}

.charts-row .chart-panel {
  flex: 1;
  margin-bottom: 0;
  min-width: 0;
}

.panel-body {
  padding: 16px;
  position: relative;
}

.category-panel-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.type-switch {
  display: flex;
  justify-content: center;
  padding: 4px;
}

/* 趋势控制 */
.trend-controls {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 8px;
}

/* 列表面板 */
.list-panel .panel-body {
  padding: 12px 16px;
}

/* 底部信息栏 */
.footer-bar {
  background: #16273d;
  border-radius: 8px;
  padding: 12px 20px;
  font-size: 13px;
  color: #8fa8c8;
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
  align-items: center;
  scrollbar-width: thin;
}

/* 弹窗提示 */
.refresh-tip {
  text-align: center;
  margin-top: 12px;
  color: #b0c4de;
  font-size: 14px;
}

/* 表格深色微调 */
:deep(.el-table) {
  background-color: transparent;
  color: #d0dae8;
}

:deep(.el-table th.el-table__cell) {
  background-color: #1f3450;
  color: #b0c4de;
}

:deep(.el-table tr) {
  background-color: #1b2a41;
}

:deep(.el-table td.el-table__cell) {
  border-bottom: 1px solid #2a3f5a;
}

:deep(.el-table--enable-row-hover .el-table__body tr:hover > td.el-table__cell) {
  background-color: #20344d;
}

:deep(.el-tabs__item) {
  color: #b0c4de;
}

:deep(.el-tabs__item.is-active) {
  color: #4facfe;
}

:deep(.el-tabs__nav-wrap::after) {
  background-color: #2a3f5a;
}

/* 全局薄滚动条 */
.dashboard-container,
.filter-bar,
.footer-bar,
.panel-body {
  scrollbar-width: thin;
  scrollbar-color: #4a6a8a #1b2a41;
}

.dashboard-container::-webkit-scrollbar,
.filter-bar::-webkit-scrollbar,
.footer-bar::-webkit-scrollbar,
.panel-body::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

.dashboard-container::-webkit-scrollbar-thumb,
.filter-bar::-webkit-scrollbar-thumb,
.footer-bar::-webkit-scrollbar-thumb,
.panel-body::-webkit-scrollbar-thumb {
  background: #4a6a8a;
  border-radius: 3px;
}

.dashboard-container::-webkit-scrollbar-track,
.filter-bar::-webkit-scrollbar-track,
.footer-bar::-webkit-scrollbar-track,
.panel-body::-webkit-scrollbar-track {
  background: #1b2a41;
}
</style>
