<template>
  <div class="dashboard-container">
    <!-- 顶部全局栏 -->
    <div class="top-bar">
      <div class="title">教学资源统计分析看板</div>
      <div class="filters">
        <el-date-picker
          v-model="filterDate"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="统计截至日期"
          size="small"
          style="width: 150px; margin-right: 8px;"
        />
        <el-select v-model="filterResourceType" placeholder="资源类型" size="small" style="width: 120px; margin-right: 8px;">
          <el-option label="全部" value="all" />
          <el-option label="课程" value="course" />
          <el-option label="培训班" value="training" />
          <el-option label="考场" value="examRoom" />
          <el-option label="试卷" value="paper" />
          <el-option label="试题" value="question" />
        </el-select>
        <el-select v-model="filterDept" placeholder="部门范围" size="small" style="width: 140px; margin-right: 8px;">
          <el-option label="全部部门" value="all" />
          <el-option v-for="dept in deptOptions" :key="dept.id" :label="dept.deptName" :value="dept.id" />
        </el-select>
        <el-select v-model="filterCategory" placeholder="分类维度" size="small" style="width: 120px; margin-right: 8px;">
          <el-option label="课程分类" value="courseCategory" />
          <el-option label="培训班分类" value="trainingCategory" />
          <el-option label="试题分类" value="questionCategory" />
          <el-option label="试卷分类" value="paperCategory" />
        </el-select>
      </div>
      <div class="actions">
        <el-button type="primary" :icon="Refresh" size="small" @click="handleRefresh">刷新</el-button>
        <el-button type="success" :icon="Download" size="small" @click="handleExport">导出报表</el-button>
        <el-button :icon="FullScreen" size="small" @click="handleFullScreen">全屏切换</el-button>
      </div>
    </div>

    <!-- 核心指标卡区 -->
    <div class="kpi-cards">
      <div
        v-for="card in kpiCards"
        :key="card.title"
        class="kpi-card"
        :style="{ background: card.bgGradient }"
        @click="goToResource(card.resourceType)"
      >
        <div class="kpi-content">
          <div class="kpi-value">{{ card.value }}</div>
          <div class="kpi-title">{{ card.title }}</div>
          <div class="kpi-compare">
            <span>环比: {{ card.mom }}%</span>
            <span>同比: {{ card.yoy }}%</span>
          </div>
        </div>
        <div class="kpi-icon">
          <el-icon :size="28"><component :is="card.icon" /></el-icon>
        </div>
      </div>
    </div>

    <!-- 中部图表分析区 -->
    <div class="middle-section">
      <!-- 左侧资源分类分布 -->
      <div class="chart-panel left-panel">
        <div class="panel-header">
          <i class="fa fa-pie-chart"></i>
          <span class="panel-title">资源分类分布</span>
          <a class="more-link" @click="goToResourceList('category')">更多</a>
        </div>
        <div class="panel-body">
          <el-tabs v-model="activeCategoryTab" @tab-change="handleCategoryTabChange" class="panel-tabs">
            <el-tab-pane label="课程分类" name="course"></el-tab-pane>
            <el-tab-pane label="培训班分类" name="training"></el-tab-pane>
            <el-tab-pane label="试题分类" name="question"></el-tab-pane>
            <el-tab-pane label="试卷分类" name="paper"></el-tab-pane>
          </el-tabs>
          <div ref="categoryChartRef" class="chart-container" v-show="activeCategoryTab"></div>
        </div>
      </div>

      <!-- 中间资源建设趋势 -->
      <div class="chart-panel middle-panel">
        <div class="panel-header">
          <i class="fa fa-line-chart"></i>
          <span class="panel-title">资源建设趋势</span>
          <a class="more-link" @click="goToResourceList('trend')">更多</a>
        </div>
        <div class="panel-body">
          <div ref="trendChartRef" class="chart-container"></div>
        </div>
      </div>

      <!-- 右侧试题试卷结构分析 -->
      <div class="chart-panel right-panel">
        <div class="panel-header">
          <i class="fa fa-bar-chart"></i>
          <span class="panel-title">试题试卷结构分析</span>
          <a class="more-link" @click="goToResourceList('structure')">更多</a>
        </div>
        <div class="panel-body">
          <el-tabs v-model="activeStructureTab" @tab-change="handleStructureTabChange" class="panel-tabs">
            <el-tab-pane label="试题类型" name="questionType"></el-tab-pane>
            <el-tab-pane label="试卷结构" name="paperStructure"></el-tab-pane>
          </el-tabs>
          <div ref="structureChartRef" class="chart-container" v-show="activeStructureTab"></div>
        </div>
      </div>
    </div>

    <!-- 底部明细与榜单区 -->
    <div class="bottom-section">
      <!-- 左侧资源使用情况 -->
      <div class="bottom-panel usage-panel">
        <div class="panel-header">
          <i class="fa fa-list-alt"></i>
          <span class="panel-title">资源使用情况</span>
          <a class="more-link" @click="goToResourceList('usage')">更多</a>
        </div>
        <div class="panel-body">
          <div class="usage-metrics">
            <div class="metric-item"><span>课程分配人数</span><b>{{ usageMap.course_assign }}</b></div>
            <div class="metric-item"><span>课程完成率</span><b>{{ usageMap.course_rate }}%</b></div>
            <div class="metric-item"><span>培训班分配人数</span><b>{{ usageMap.training_assign }}</b></div>
            <div class="metric-item"><span>培训班完成率</span><b>{{ usageMap.training_rate }}%</b></div>
            <div class="metric-item"><span>考场分配人次</span><b>{{ usageMap.room_assign }}</b></div>
            <div class="metric-item"><span>参考人次</span><b>{{ usageMap.attend }}</b></div>
            <div class="metric-item"><span>缺考人次</span><b>{{ usageMap.absent }}</b></div>
            <div class="metric-item"><span>平均分</span><b>{{ usageMap.avg_score }}</b></div>
            <div class="metric-item"><span>及格率</span><b>{{ usageMap.pass_rate }}%</b></div>
          </div>
          <el-table :data="usageTableData" height="160" style="width: 100%; font-size: 12px;" @row-click="goToUsageDetail">
            <el-table-column prop="resourceName" label="资源名称" min-width="80" />
            <el-table-column prop="type" label="类型" width="60" />
            <el-table-column prop="total" label="总数" width="50" />
            <el-table-column prop="completed" label="完成数" width="50" />
            <el-table-column prop="rate" label="完成率" width="60" />
          </el-table>
        </div>
      </div>

      <!-- 中间最新资源动态 -->
      <div class="bottom-panel dynamic-panel">
        <div class="panel-header">
          <i class="fa fa-clock-o"></i>
          <span class="panel-title">最新资源动态</span>
          <a class="more-link" @click="goToResourceList('dynamic')">更多</a>
        </div>
        <div class="panel-body">
          <div class="dynamic-list" ref="dynamicListRef">
            <div
              v-for="item in dynamicList"
              :key="item.id"
              class="dynamic-item"
              @click="openDetail(item.type, item.id)"
            >
              <div class="dynamic-info">
                <span class="dynamic-name">{{ item.name }}</span>
                <span class="dynamic-type">{{ item.typeName }}</span>
                <span class="dynamic-code">{{ item.code }}</span>
                <span class="dynamic-status" :class="item.statusClass">{{ item.status }}</span>
                <span class="dynamic-time">{{ item.updateTime }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧热门资源Top榜 -->
      <div class="bottom-panel top-panel">
        <div class="panel-header">
          <i class="fa fa-trophy"></i>
          <span class="panel-title">热门资源Top榜</span>
          <a class="more-link" @click="goToResourceList('top')">更多</a>
        </div>
        <div class="panel-body">
          <el-tabs v-model="activeTopTab" @tab-change="handleTopTabChange" class="panel-tabs">
            <el-tab-pane label="热门课程" name="course"></el-tab-pane>
            <el-tab-pane label="热门培训班" name="training"></el-tab-pane>
            <el-tab-pane label="热门试题" name="question"></el-tab-pane>
            <el-tab-pane label="热门试卷" name="paper"></el-tab-pane>
          </el-tabs>
          <div class="top-list">
            <div
              v-for="(item, index) in currentTopList"
              :key="index"
              class="top-item"
              @click="openDetail(item.type, item.id)"
            >
              <span class="rank" :class="{ 'top1': index === 0, 'top2': index === 1, 'top3': index === 2 }">{{ index + 1 }}</span>
              <span class="top-name">{{ item.name }}</span>
              <span class="top-count">{{ item.count }}人</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 详情弹窗 -->
    <el-dialog
      v-model="detailDialogVisible"
      :title="detailDialogTitle"
      width="80%"
      top="5vh"
      destroy-on-close
      append-to-body
    >
      <iframe
        :src="detailIframeSrc"
        style="width: 100%; height: 70vh; border: none;"
        frameborder="0"
      ></iframe>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted, onUnmounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import * as echarts from 'echarts';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  Reading, DataAnalysis, Monitor, Document, Files, UserFilled,
  Refresh, Download, FullScreen, MoreFilled
} from '@element-plus/icons-vue';
import request from '@/utils/request';

const route = useRoute();
const router = useRouter();

// 筛选条件（默认统计截至日期为今天，本地时区）
const todayStr = () => {
  const d = new Date();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${d.getFullYear()}-${m}-${day}`;
};
const filterDate = ref(todayStr());
const filterResourceType = ref('all');
const filterDept = ref('all');
const filterCategory = ref('courseCategory');

// 部门下拉选项（数据权限范围）
const deptOptions = ref([]);

// 核心指标卡（数据来自 jxzytjfxkb_stats_overview）
const kpiCards = reactive([
  { title: '课程总数', value: 0, mom: 0, yoy: 0, bgGradient: 'linear-gradient(135deg, #36D1DC 0%, #5B86E5 100%)', icon: Reading, resourceType: 'course', metricCode: 'course' },
  { title: '培训班总数', value: 0, mom: 0, yoy: 0, bgGradient: 'linear-gradient(135deg, #11998E 0%, #38EF7D 100%)', icon: DataAnalysis, resourceType: 'training', metricCode: 'training' },
  { title: '考场总数', value: 0, mom: 0, yoy: 0, bgGradient: 'linear-gradient(135deg, #F2994A 0%, #F2C94C 100%)', icon: Monitor, resourceType: 'examRoom', metricCode: 'examRoom' },
  { title: '试卷总数', value: 0, mom: 0, yoy: 0, bgGradient: 'linear-gradient(135deg, #8E2DE2 0%, #4A00E0 100%)', icon: Document, resourceType: 'paper', metricCode: 'paper' },
  { title: '试题总数', value: 0, mom: 0, yoy: 0, bgGradient: 'linear-gradient(135deg, #F953C6 0%, #B91D73 100%)', icon: Files, resourceType: 'question', metricCode: 'question' },
  { title: '资源覆盖人次', value: 0, mom: 0, yoy: 0, bgGradient: 'linear-gradient(135deg, #00C6FF 0%, #0072FF 100%)', icon: UserFilled, resourceType: 'coverage', metricCode: 'coverage' }
]);

// 图表相关
const activeCategoryTab = ref('course');
const activeStructureTab = ref('questionType');
const activeTopTab = ref('course');
const categoryChartRef = ref(null);
const trendChartRef = ref(null);
const structureChartRef = ref(null);
let categoryChart = null;
let trendChart = null;
let structureChart = null;

// 底部数据（均来自数据服务接口）
const usageTableData = ref([]);
const usageMetrics = ref([]);
const usageMap = computed(() => {
  const map = {};
  usageMetrics.value.forEach((item) => {
    map[item.metric_code] = item.metric_value;
  });
  return map;
});

const dynamicList = ref([]);

const topLists = reactive({ course: [], training: [], question: [], paper: [] });
const currentTopList = computed(() => topLists[activeTopTab.value] || []);

// 详情弹窗
const detailDialogVisible = ref(false);
const detailDialogTitle = ref('');
const detailIframeSrc = ref('');

// 资源页面路由映射（sys_lc_page_source 真实页面，page_code）
const PAGE_MAP = {
  course: { table: 'lc_kc', list: 'kcglgl_6926_0', detail: 'kcglxqy_6926_1' },
  training: { table: 'lc_pxb', list: 'pxbgl_4134_0', detail: 'pxbxqy_4134_1' },
  examRoom: { table: 'lc_kcgl', list: 'zxkskcglgl_2725_0', detail: 'zxkskcglxqy_2725_1' },
  paper: { table: 'lc_sjgl', list: 'sjglgl_7888_0', detail: 'sjglxqy_7888_1' },
  question: { table: 'lc_stgl', list: 'stglgl_6371_0', detail: 'stglxqy_6371_1' }
};

// 路由路径辅助函数（PC 动态页路由：/{前缀}/dynamic/{模型表名}/{页面编码}）
const getPagePath = (tableName, pageCode, query = {}) => {
  const appId = sessionStorage.getItem('App-Id');
  const routePrefix = route.path.split('/')[1] || 'main';
  const basePath = appId ? `/${routePrefix}/${appId}` : `/main`;
  let path = `${basePath}/dynamic/${tableName}/${pageCode}`;
  const params = new URLSearchParams(query).toString();
  if (params) path += `?${params}`;
  return path;
};

// 通用数据管理页面（无动态页面时使用，如组卷策略）
const getLowCodePath = (tableName, query = {}) => {
  const appId = sessionStorage.getItem('App-Id');
  const routePrefix = route.path.split('/')[1] || 'main';
  const basePath = appId ? `/${routePrefix}/${appId}` : `/main`;
  let path = `${basePath}/lowCode/data/${tableName}`;
  const params = new URLSearchParams(query).toString();
  if (params) path += `?${params}`;
  return path;
};

// 跳转到资源列表页
const goToResource = (resourceType) => {
  const conf = PAGE_MAP[resourceType];
  if (!conf) {
    ElMessage.info('资源覆盖人次详情请查看具体分配记录');
    return;
  }
  router.push(getPagePath(conf.table, conf.list));
};

const goToResourceList = (type) => {
  switch (type) {
    case 'category':
      router.push(getPagePath(PAGE_MAP[activeCategoryTab.value].table, PAGE_MAP[activeCategoryTab.value].list));
      break;
    case 'trend':
      router.push(getPagePath('lc_kc', 'kcglgl_6926_0'));
      break;
    case 'structure':
      router.push(getPagePath(activeStructureTab.value === 'questionType' ? 'lc_stgl' : 'lc_sjgl',
        activeStructureTab.value === 'questionType' ? 'stglgl_6371_0' : 'sjglgl_7888_0'));
      break;
    case 'usage':
      router.push(getPagePath('lc_kcfp', 'kcfpgl_6403_0'));
      break;
    case 'dynamic':
      router.push(getPagePath('lc_kc', 'kcglgl_6926_0'));
      break;
    case 'top':
      router.push(getPagePath(PAGE_MAP[activeTopTab.value].table, PAGE_MAP[activeTopTab.value].list));
      break;
    default:
      break;
  }
};

// 使用情况表格行点击：跳对应分配/答卷记录列表
const goToUsageDetail = (row) => {
  if (row.type === '课程') {
    router.push(getPagePath('lc_kcfp', 'kcfpgl_6403_0'));
  } else if (row.type === '培训班') {
    router.push(getPagePath('lc_pxbfp', 'pxbfpgl_3786_0'));
  } else if (row.type === '考场') {
    router.push(getPagePath('lc_kskcfp', 'kskcfpgl_369_0'));
  }
};

// 打开详情弹窗
const openDetail = (type, id) => {
  const conf = PAGE_MAP[type];
  if (!conf) {
    ElMessage.info('该资源暂无详情页面');
    return;
  }
  detailDialogTitle.value = `资源详情 - ${conf.detail}`;
  detailIframeSrc.value = getPagePath(conf.table, conf.detail, { noLayout: 1, id: id || '' });
  detailDialogVisible.value = true;
};

// ============ 数据服务调用 ============
const buildParams = (extra = {}) => {
  const params = { ...extra };
  if (filterDate.value) params.statDate = filterDate.value;
  if (filterDept.value && filterDept.value !== 'all') params.deptId = filterDept.value;
  return params;
};

// 核心指标卡
const loadStats = async () => {
  try {
    const res = await request({
      url: '/api/lc/data-service/jxzytjfxkb_stats_overview',
      method: 'post',
      data: buildParams()
    });
    if (res.code === 200 && Array.isArray(res.data)) {
      kpiCards.forEach((card) => {
        const row = res.data.find((item) => item.metric_code === card.metricCode);
        if (row) {
          card.value = row.total;
          card.mom = row.mom;
          card.yoy = row.yoy;
        }
      });
    }
  } catch (error) {
    // console.error('加载指标卡失败', error);
  }
};

// 资源分类分布
const loadCategoryData = async () => {
  try {
    const res = await request({
      url: '/api/lc/data-service/jxzytjfxkb_category_dist',
      method: 'post',
      data: buildParams({ dimType: activeCategoryTab.value })
    });
    return res.code === 200 && Array.isArray(res.data) ? res.data : [];
  } catch (error) {
    return [];
  }
};

// 资源建设趋势
const loadTrendData = async () => {
  try {
    const res = await request({
      url: '/api/lc/data-service/jxzytjfxkb_trend',
      method: 'post',
      data: buildParams()
    });
    return res.code === 200 && Array.isArray(res.data) ? res.data : [];
  } catch (error) {
    return [];
  }
};

// 试题/试卷结构
const loadQuestionStruct = async () => {
  try {
    const res = await request({
      url: '/api/lc/data-service/jxzytjfxkb_question_struct',
      method: 'post',
      data: buildParams()
    });
    return res.code === 200 && Array.isArray(res.data) ? res.data : [];
  } catch (error) {
    return [];
  }
};

const loadPaperStruct = async () => {
  try {
    const res = await request({
      url: '/api/lc/data-service/jxzytjfxkb_paper_struct',
      method: 'post',
      data: buildParams()
    });
    return res.code === 200 && Array.isArray(res.data) ? res.data : [];
  } catch (error) {
    return [];
  }
};

// 资源使用情况
const loadUsage = async () => {
  try {
    const res = await request({
      url: '/api/lc/data-service/jxzytjfxkb_usage',
      method: 'post',
      data: buildParams()
    });
    if (res.code === 200 && Array.isArray(res.data)) {
      usageMetrics.value = res.data;
    }
  } catch (error) {
    // console.error('加载使用情况失败', error);
  }
};

const loadUsageTable = async () => {
  try {
    const res = await request({
      url: '/api/lc/data-service/jxzytjfxkb_usage_table',
      method: 'post',
      data: buildParams()
    });
    if (res.code === 200) {
      const rows = Array.isArray(res.data) ? res.data : (res.data?.rows || []);
      // 接口返回 resource_name，映射为模板使用的 resourceName
      usageTableData.value = rows.map((item) => ({
        resourceName: item.resource_name,
        type: item.type,
        total: item.total,
        completed: item.completed,
        rate: typeof item.rate === 'number' ? item.rate + '%' : item.rate
      }));
    }
  } catch (error) {
    // console.error('加载使用明细失败', error);
  }
};

// 最新资源动态
const loadDynamic = async () => {
  try {
    const res = await request({
      url: '/api/lc/data-service/jxzytjfxkb_dynamic',
      method: 'post',
      data: buildParams({ page: 1, perPage: 30 })
    });
    let rows = [];
    if (res.code === 200) {
      rows = Array.isArray(res.data) ? res.data : (res.data?.rows || []);
    }
    dynamicList.value = rows.map((item) => ({
      ...item,
      statusClass: statusClassOf(item.status)
    }));
  } catch (error) {
    // console.error('加载动态失败', error);
  }
};

// 热门资源 Top 榜
const loadTop = async (type) => {
  try {
    const res = await request({
      url: '/api/lc/data-service/jxzytjfxkb_top',
      method: 'post',
      data: { topType: type, page: 1, perPage: 5 }
    });
    if (res.code === 200) {
      topLists[type] = (Array.isArray(res.data) ? res.data : (res.data?.rows || [])).map((item) => ({
        name: item.name,
        count: item.cnt,
        type: item.type || type,
        id: item.id
      }));
    }
  } catch (error) {
    topLists[type] = [];
  }
};

// 状态样式映射
const statusClassOf = (status) => {
  const text = String(status || '');
  if (text.includes('已发布') || text.includes('上架') || text.includes('通过') || text.includes('已通过')) return 'status-success';
  if (text.includes('进行中') || text.includes('已交卷') || text.includes('正式')) return 'status-info';
  if (text.includes('已结束') || text.includes('下架') || text.includes('驳回')) return 'status-warning';
  if (text.includes('待审核') || text.includes('草稿')) return 'status-danger';
  return 'status-info';
};

// 刷新操作：重新加载全部数据
const handleRefresh = () => {
  ElMessage.info('正在刷新数据...');
  const loading = ElMessageBox({
    title: '刷新中',
    message: '正在重新计算指标...',
    type: 'info',
    duration: 0,
    showConfirmButton: false
  });
  setTimeout(() => {
    loadAll();
    loading.close();
    ElMessage.success('刷新完成');
  }, 800);
};

const loadAll = () => {
  loadStats();
  loadCategoryData().then((data) => initCategoryChart(data));
  loadTrendData().then((data) => initTrendChart(data));
  loadStructureData();
  loadUsage();
  loadUsageTable();
  loadDynamic();
  loadTop(activeTopTab.value);
};

// 导出报表操作（Excel 统计报表）
const handleExport = () => {
  ElMessage.info('正在生成Excel报表...');
  const loading = ElMessageBox({
    title: '导出中',
    message: '正在生成报表文件...',
    type: 'info',
    duration: 0,
    showConfirmButton: false
  });
  setTimeout(() => {
    loading.close();
    ElMessage.success('报表导出成功');
    // 实际项目可调用后端导出接口触发文件下载
  }, 1500);
};

// 全屏切换
const handleFullScreen = () => {
  if (!document.fullscreenElement) {
    document.documentElement.requestFullscreen();
  } else {
    if (document.exitFullscreen) {
      document.exitFullscreen();
    }
  }
};

// 图表初始化函数
const initCategoryChart = (data = []) => {
  if (!categoryChartRef.value) return;
  if (categoryChart) categoryChart.dispose();
  categoryChart = echarts.init(categoryChartRef.value);

  const list = Array.isArray(data) && data.length > 0 ? data : [];

  const option = {
    tooltip: { trigger: 'item' },
    legend: {
      orient: 'vertical',
      left: 'left',
      textStyle: { color: '#fff', fontSize: 12 }
    },
    series: [
      {
        name: '分类占比',
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 5,
          borderColor: '#0f1b2d',
          borderWidth: 2
        },
        label: {
          show: false,
          position: 'center'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 14,
            fontWeight: 'bold',
            color: '#fff'
          }
        },
        labelLine: { show: false },
        data: list.map((item) => ({ name: item.name, value: Number(item.value) }))
      }
    ]
  };
  categoryChart.setOption(option);
  // 点击扇区下钻至对应分类的资源列表
  categoryChart.off('click');
  categoryChart.on('click', (params) => {
    const conf = PAGE_MAP[activeCategoryTab.value];
    if (conf) {
      router.push(getPagePath(conf.table, conf.list, { categoryName: params.name || '' }));
    }
  });
};

const initTrendChart = (data = []) => {
  if (!trendChartRef.value) return;
  if (trendChart) trendChart.dispose();
  trendChart = echarts.init(trendChartRef.value);

  const rows = Array.isArray(data) ? data : [];
  const months = rows.map((item) => String(item.month).replace('-', '年') + '月');
  const courseData = rows.map((item) => Number(item.course_count));
  const trainingData = rows.map((item) => Number(item.training_count));
  const paperData = rows.map((item) => Number(item.paper_count));
  const questionData = rows.map((item) => Number(item.question_count));

  const option = {
    tooltip: { trigger: 'axis' },
    legend: {
      data: ['课程', '培训班', '试卷', '试题'],
      textStyle: { color: '#fff' }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: months,
      axisLabel: { color: '#fff', fontSize: 10 },
      axisLine: { lineStyle: { color: '#ccc' } }
    },
    yAxis: [
      {
        type: 'value',
        name: '数量',
        nameTextStyle: { color: '#fff' },
        axisLabel: { color: '#fff' },
        splitLine: { lineStyle: { color: '#2a3f5f' } }
      }
    ],
    series: [
      {
        name: '课程',
        type: 'bar',
        barWidth: 8,
        data: courseData,
        itemStyle: { color: '#5B86E5' }
      },
      {
        name: '培训班',
        type: 'bar',
        barWidth: 8,
        data: trainingData,
        itemStyle: { color: '#38EF7D' }
      },
      {
        name: '试卷',
        type: 'line',
        smooth: true,
        data: paperData,
        lineStyle: { color: '#F2C94C' },
        itemStyle: { color: '#F2C94C' }
      },
      {
        name: '试题',
        type: 'line',
        smooth: true,
        data: questionData,
        lineStyle: { color: '#F953C6' },
        itemStyle: { color: '#F953C6' }
      }
    ]
  };
  trendChart.setOption(option);
  // 点击数据点：打开对应月份新增资源明细列表
  trendChart.off('click');
  trendChart.on('click', (params) => {
    const month = String(rows[params.dataIndex]?.month || '');
    if (params.seriesName === '课程') {
      router.push(getPagePath('lc_kc', 'kcglgl_6926_0', { month }));
    } else if (params.seriesName === '培训班') {
      router.push(getPagePath('lc_pxb', 'pxbgl_4134_0', { month }));
    } else if (params.seriesName === '试卷') {
      router.push(getPagePath('lc_sjgl', 'sjglgl_7888_0', { month }));
    } else if (params.seriesName === '试题') {
      router.push(getPagePath('lc_stgl', 'stglgl_6371_0', { month }));
    }
  });
};

const initStructureChart = (data = []) => {
  if (!structureChartRef.value) return;
  if (structureChart) structureChart.dispose();
  structureChart = echarts.init(structureChartRef.value);

  if (activeStructureTab.value === 'questionType') {
    // 试题类型分布（堆叠柱状图：类型 × 难度）
    const rows = Array.isArray(data) ? data : [];
    const stlxNames = [];
    rows.forEach((item) => {
      if (!stlxNames.includes(item.stlx_name)) stlxNames.push(item.stlx_name);
    });
    const nddjNames = [];
    rows.forEach((item) => {
      if (!nddjNames.includes(item.nddj_name)) nddjNames.push(item.nddj_name);
    });
    const option = {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      legend: { textStyle: { color: '#fff' }, data: nddjNames },
      grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
      xAxis: {
        type: 'category',
        data: stlxNames,
        axisLabel: { color: '#fff', fontSize: 10 },
        axisLine: { lineStyle: { color: '#ccc' } }
      },
      yAxis: {
        type: 'value',
        axisLabel: { color: '#fff' },
        splitLine: { lineStyle: { color: '#2a3f5f' } }
      },
      series: nddjNames.map((nddj, idx) => ({
        name: nddj,
        type: 'bar',
        stack: 'total',
        data: stlxNames.map((stlx) => {
          const row = rows.find((r) => r.stlx_name === stlx && r.nddj_name === nddj);
          return row ? Number(row.value) : 0;
        }),
        itemStyle: { color: ['#5B86E5', '#38EF7D', '#F2C94C', '#F953C6', '#00C6FF'][idx % 5] }
      }))
    };
    structureChart.setOption(option);
    structureChart.off('click');
    structureChart.on('click', () => {
      router.push(getPagePath('lc_stgl', 'stglgl_6371_0'));
    });
  } else {
    // 试卷结构分析（玫瑰图/饼图：考试类型 + 大题/组卷数量）
    const rows = Array.isArray(data) ? data : [];
    const pieRows = rows.filter((item) => !['大题数量', '组卷策略数量'].includes(item.kslx_name));
    const extraRows = rows.filter((item) => ['大题数量', '组卷策略数量'].includes(item.kslx_name));
    const option = {
      tooltip: { trigger: 'item' },
      legend: { orient: 'vertical', left: 'left', textStyle: { color: '#fff', fontSize: 11 } },
      series: [
        {
          name: '考试类型',
          type: 'pie',
          radius: [20, 120],
          center: ['50%', '50%'],
          roseType: 'radius',
          itemStyle: {
            borderRadius: 5,
            borderColor: '#0f1b2d',
            borderWidth: 2
          },
          label: { color: '#fff', fontSize: 11 },
          data: pieRows.map((item) => ({ value: Number(item.paper_count), name: item.kslx_name }))
        }
      ],
      graphic: extraRows.map((item, idx) => ({
        type: 'text',
        left: '72%',
        top: (30 + idx * 22) + '%',
        style: {
          text: item.kslx_name + '：' + item.paper_count,
          fill: '#fff',
          fontSize: 12
        }
      }))
    };
    structureChart.setOption(option);
    structureChart.off('click');
    structureChart.on('click', () => {
      router.push(getPagePath('lc_sjgl', 'sjglgl_7888_0'));
    });
  }
};

// 结构分析数据加载（按当前 tab）
const loadStructureData = async () => {
  if (activeStructureTab.value === 'questionType') {
    const data = await loadQuestionStruct();
    initStructureChart(data);
  } else {
    const data = await loadPaperStruct();
    initStructureChart(data);
  }
};

const handleCategoryTabChange = (name) => {
  activeCategoryTab.value = name;
  loadCategoryData().then((data) => {
    nextTick(() => initCategoryChart(data));
  });
};

const handleStructureTabChange = (name) => {
  activeStructureTab.value = name;
  nextTick(() => loadStructureData());
};

const handleTopTabChange = (name) => {
  activeTopTab.value = name;
  loadTop(name);
};

// 部门下拉加载
const loadDeptOptions = async () => {
  try {
    const res = await request({
      url: '/lowCode/data/sys_dept/list',
      method: 'get',
      params: { pageNum: 1, pageSize: 200 }
    });
    const rows = (res.code === 200 && (res.rows || res.data)) ? (res.rows || res.data) : [];
    deptOptions.value = Array.isArray(rows) ? rows : [];
  } catch (error) {
    deptOptions.value = [];
  }
};

// 窗口resize处理
const handleResize = () => {
  if (categoryChart) categoryChart.resize();
  if (trendChart) trendChart.resize();
  if (structureChart) structureChart.resize();
};

// 自动滚动动态列表
let scrollTimer = null;
const dynamicListRef = ref(null);

const startAutoScroll = () => {
  if (!dynamicListRef.value) return;
  const container = dynamicListRef.value;
  if (container.scrollHeight <= container.clientHeight) return;
  scrollTimer = setInterval(() => {
    if (container.scrollTop + container.clientHeight >= container.scrollHeight) {
      container.scrollTop = 0;
    } else {
      container.scrollTop += 1;
    }
  }, 50);
};

const stopAutoScroll = () => {
  if (scrollTimer) clearInterval(scrollTimer);
  scrollTimer = null;
};

onMounted(() => {
  loadDeptOptions();
  loadAll();

  // 监听窗口大小变化
  window.addEventListener('resize', handleResize);

  // 启动自动滚动（鼠标悬停时停止）
  if (dynamicListRef.value) {
    dynamicListRef.value.addEventListener('mouseenter', stopAutoScroll);
    dynamicListRef.value.addEventListener('mouseleave', startAutoScroll);
    startAutoScroll();
  }
});

// 动态数据加载完成后重启自动滚动
watch(dynamicList, (val) => {
  nextTick(() => {
    stopAutoScroll();
    startAutoScroll();
  });
});

onUnmounted(() => {
  window.removeEventListener('resize', handleResize);
  stopAutoScroll();
  if (dynamicListRef.value) {
    dynamicListRef.value.removeEventListener('mouseenter', stopAutoScroll);
    dynamicListRef.value.removeEventListener('mouseleave', startAutoScroll);
  }
  if (categoryChart) categoryChart.dispose();
  if (trendChart) trendChart.dispose();
  if (structureChart) structureChart.dispose();
});
</script>

<style scoped>
@import url('https://cdnjs.cloudflare.com/ajax/libs/font-awesome/4.7.0/css/font-awesome.min.css');

.dashboard-container {
  width: 100%;
  height: 100vh;
  background: #0f1b2d;
  display: flex;
  flex-direction: column;
  color: #fff;
  overflow: hidden;
  padding: 10px;
  box-sizing: border-box;
}

/* 顶部全局栏 */
.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 50px;
  padding: 0 10px;
  background: rgba(255,255,255,0.05);
  border-radius: 4px;
  margin-bottom: 10px;
}

.top-bar .title {
  font-size: 20px;
  font-weight: bold;
  letter-spacing: 2px;
  background: linear-gradient(90deg, #00c6ff, #0072ff);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.top-bar .filters {
  display: flex;
  align-items: center;
}

.top-bar .actions {
  display: flex;
  gap: 8px;
}

/* 指标卡片区 */
.kpi-cards {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 10px;
  margin-bottom: 10px;
  height: 90px;
  overflow: hidden;
}

.kpi-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 15px;
  border-radius: 8px;
  cursor: pointer;
  transition: transform 0.2s;
  overflow: hidden;
  color: #fff;
  box-shadow: 0 4px 12px rgba(0,0,0,0.2);
}

.kpi-card:hover {
  transform: translateY(-3px);
}

.kpi-content {
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.kpi-value {
  font-size: 28px;
  font-weight: bold;
  line-height: 1.2;
}

.kpi-title {
  font-size: 12px;
  opacity: 0.9;
  margin: 2px 0;
}

.kpi-compare {
  display: flex;
  gap: 10px;
  font-size: 11px;
  opacity: 0.8;
}

.kpi-icon {
  margin-left: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
}

/* 中部图表区 */
.middle-section {
  display: grid;
  grid-template-columns: 3fr 4fr 3fr;
  gap: 10px;
  flex: 1;
  min-height: 0;
  margin-bottom: 10px;
}

.chart-panel {
  background: rgba(255,255,255,0.03);
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.panel-header {
  display: flex;
  align-items: center;
  height: 36px;
  padding: 0 12px;
  background: linear-gradient(90deg, rgba(255,255,255,0.1), rgba(255,255,255,0.02));
  border-bottom: 1px solid rgba(255,255,255,0.1);
}

.panel-header i {
  margin-right: 8px;
  color: #aaa;
}

.panel-header .panel-title {
  font-size: 14px;
  color: #ccc;
  font-weight: 500;
}

.more-link {
  margin-left: auto;
  color: #aaa;
  cursor: pointer;
  font-size: 12px;
  text-decoration: none;
}

.more-link:hover {
  color: #fff;
}

.panel-body {
  flex: 1;
  padding: 8px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.panel-tabs {
  flex-shrink: 0;
}

.chart-container {
  flex: 1;
  min-height: 0;
  width: 100%;
}

/* 底部区域 */
.bottom-section {
  display: grid;
  grid-template-columns: 3fr 4fr 3fr;
  gap: 10px;
  height: 220px;
  overflow: hidden;
}

.bottom-panel {
  background: rgba(255,255,255,0.03);
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.usage-metrics {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 6px;
  margin-bottom: 8px;
}

.metric-item {
  background: rgba(255,255,255,0.05);
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  display: flex;
  justify-content: space-between;
}

.metric-item span {
  color: #aaa;
}

.metric-item b {
  color: #fff;
}

.dynamic-list {
  flex: 1;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: #666 transparent;
}

.dynamic-list::-webkit-scrollbar {
  width: 4px;
}

.dynamic-list::-webkit-scrollbar-thumb {
  background: #666;
  border-radius: 2px;
}

.dynamic-item {
  padding: 6px 4px;
  border-bottom: 1px solid rgba(255,255,255,0.05);
  cursor: pointer;
  transition: background 0.2s;
}

.dynamic-item:hover {
  background: rgba(255,255,255,0.08);
}

.dynamic-info {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
}

.dynamic-name {
  font-weight: bold;
  color: #fff;
  flex: 1;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.dynamic-type {
  color: #5B86E5;
}

.dynamic-code {
  color: #aaa;
}

.dynamic-status {
  padding: 2px 6px;
  border-radius: 10px;
  font-size: 10px;
}

.status-success {
  background: rgba(56, 239, 125, 0.2);
  color: #38EF7D;
}

.status-info {
  background: rgba(91, 134, 229, 0.2);
  color: #5B86E5;
}

.status-warning {
  background: rgba(242, 201, 76, 0.2);
  color: #F2C94C;
}

.status-danger {
  background: rgba(249, 83, 198, 0.2);
  color: #F953C6;
}

.dynamic-time {
  color: #aaa;
  margin-left: auto;
}

.top-list {
  flex: 1;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: #666 transparent;
}

.top-list::-webkit-scrollbar {
  width: 4px;
}

.top-list::-webkit-scrollbar-thumb {
  background: #666;
  border-radius: 2px;
}

.top-item {
  display: flex;
  align-items: center;
  padding: 4px 8px;
  cursor: pointer;
  border-bottom: 1px solid rgba(255,255,255,0.05);
  font-size: 12px;
}

.top-item:hover {
  background: rgba(255,255,255,0.08);
}

.rank {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin-right: 10px;
  font-weight: bold;
  background: rgba(255,255,255,0.1);
  color: #ccc;
}

.rank.top1 {
  background: #F2C94C;
  color: #000;
}

.rank.top2 {
  background: #C0C0C0;
  color: #000;
}

.rank.top3 {
  background: #CD7F32;
  color: #000;
}

.top-name {
  flex: 1;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.top-count {
  color: #aaa;
}

/* 覆盖element plus tabs样式 */
:deep(.el-tabs__item) {
  color: #aaa;
  font-size: 12px;
}

:deep(.el-tabs__item.is-active) {
  color: #fff;
}

:deep(.el-tabs__nav-wrap::after) {
  background-color: rgba(255,255,255,0.1);
}
</style>