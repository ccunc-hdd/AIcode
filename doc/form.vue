<template>
  <div class="reporter-dashboard">
    <!-- 顶部全局导航 -->
    <el-row class="top-nav" :gutter="0">
      <el-col :span="18">
        <div class="nav-left">
          <Hamburger />
          <Breadcrumb />
        </div>
      </el-col>
      <el-col :span="6">
        <div class="nav-right">
          <HeaderSearch />
          <Screenfull />
          <el-badge :value="5" class="notice-badge">
            <el-icon><Bell /></el-icon>
          </el-badge>
          <span class="user-name">填报员 张工</span>
        </div>
      </el-col>
    </el-row>

    <!-- 关键指标卡片（4个，一行显示） -->
    <el-row :gutter="12" class="stats-row">
      <el-col :span="6" v-for="stat in statsData" :key="stat.key">
        <div class="stat-card" :style="{ background: stat.gradient }">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-title">{{ stat.title }}</div>
              <div class="stat-value">{{ stat.value }}</div>
              <div class="stat-sub">{{ stat.sub }}</div>
            </div>
            <div class="stat-icon">
              <el-icon :size="36"><component :is="stat.icon" /></el-icon>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 中栏：待办任务列表 + 常用功能导航 -->
    <el-row :gutter="16" class="middle-row">
      <el-col :span="14">
        <div class="block-panel todo-panel">
          <div class="block-header">
            <i class="fas fa-tasks"></i>
            <span class="header-title">待办任务列表</span>
            <span class="header-more" @click="handleMore('todo')">更多 ></span>
          </div>
          <el-tabs v-model="activeTodoTab" class="todo-tabs">
            <el-tab-pane label="系统清单与等保" name="first">
              <div class="todo-item" v-for="item in todoList1" :key="item.id">
                <div class="todo-info">
                  <span class="todo-title">{{ item.title }}</span>
                  <span class="todo-system">{{ item.system }}</span>
                  <span class="todo-deadline" :class="{ overdue: item.overdue }">{{ item.deadline }}</span>
                </div>
                <el-button size="small" type="primary" @click="handleEdit(item)">处理</el-button>
              </div>
            </el-tab-pane>
            <el-tab-pane label="资源模块与合同" name="second">
              <div class="todo-item" v-for="item in todoList2" :key="item.id">
                <div class="todo-info">
                  <span class="todo-title">{{ item.title }}</span>
                  <span class="todo-system">{{ item.system }}</span>
                  <span class="todo-deadline" :class="{ overdue: item.overdue }">{{ item.deadline }}</span>
                </div>
                <el-button size="small" type="primary" @click="handleEdit(item)">处理</el-button>
              </div>
            </el-tab-pane>
            <el-tab-pane label="系统申报与改造" name="third">
              <div class="todo-item" v-for="item in todoList3" :key="item.id">
                <div class="todo-info">
                  <span class="todo-title">{{ item.title }}</span>
                  <span class="todo-system">{{ item.system }}</span>
                  <span class="todo-deadline" :class="{ overdue: item.overdue }">{{ item.deadline }}</span>
                </div>
                <el-button size="small" type="primary" @click="handleEdit(item)">处理</el-button>
              </div>
            </el-tab-pane>
          </el-tabs>
          <div class="batch-actions">
            <el-button size="small" @click="handleBatchSubmit">批量提交</el-button>
            <el-button size="small" @click="handleImport">批量导入</el-button>
            <el-button size="small" @click="handleExport">批量导出</el-button>
          </div>
        </div>
      </el-col>
      <el-col :span="10">
        <div class="block-panel nav-panel">
          <div class="block-header">
            <i class="fas fa-th-large"></i>
            <span class="header-title">常用功能导航</span>
            <span class="header-more" @click="handleMore('nav')">更多 ></span>
          </div>
          <div class="nav-grid">
            <div class="nav-item" @click="handleAdd('system')">
              <el-icon><DocumentAdd /></el-icon>
              <span>新增系统清单</span>
            </div>
            <div class="nav-item" @click="handleAdd('db')">
              <el-icon><Lock /></el-icon>
              <span>新增等保信息</span>
            </div>
            <div class="nav-item" @click="handleAdd('resource')">
              <el-icon><Coin /></el-icon>
              <span>新增资源记录</span>
            </div>
            <div class="nav-item" @click="handleAdd('contract')">
              <el-icon><Tickets /></el-icon>
              <span>录入合同</span>
            </div>
            <div class="nav-item" @click="handleAdd('declare')">
              <el-icon><Edit /></el-icon>
              <span>系统申报</span>
            </div>
            <div class="nav-item" @click="handleAdd('progress')">
              <el-icon><TrendCharts /></el-icon>
              <span>填报改造进展</span>
            </div>
            <div class="nav-item" @click="handleAdd('online')">
              <el-icon><DataLine /></el-icon>
              <span>上线运行数据填报</span>
            </div>
            <div class="nav-item" @click="handleAdd('other')">
              <el-icon><More /></el-icon>
              <span>更多功能</span>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 下方：日程提醒 + 个人数据统计 -->
    <el-row :gutter="16" class="bottom-row">
      <el-col :span="10">
        <div class="block-panel schedule-panel">
          <div class="block-header">
            <i class="fas fa-calendar-alt"></i>
            <span class="header-title">我的日程与提醒</span>
            <span class="header-more" @click="handleMore('schedule')">更多 ></span>
          </div>
          <div class="schedule-list">
            <div class="schedule-item" v-for="item in scheduleList" :key="item.id">
              <el-icon><Clock /></el-icon>
              <span class="schedule-date">{{ item.date }}</span>
              <span class="schedule-desc">{{ item.desc }}</span>
            </div>
          </div>
          <FullCalendar ref="calendarRef" :options="calendarOptions" class="fullcalendar-wrap" />
        </div>
      </el-col>
      <el-col :span="14">
        <div class="block-panel stats-panel">
          <div class="block-header">
            <i class="fas fa-chart-pie"></i>
            <span class="header-title">个人数据统计</span>
            <span class="header-more" @click="handleMore('stats')">更多 ></span>
          </div>
          <div class="chart-filter">
            <el-select v-model="statsYear" size="small" placeholder="选择年度" @change="updateCharts">
              <el-option label="2026" value="2026" />
              <el-option label="2025" value="2025" />
              <el-option label="2024" value="2024" />
            </el-select>
          </div>
          <div class="chart-container">
            <div ref="barChartRef" class="chart-box"></div>
            <div ref="pieChartRef" class="chart-box"></div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 模态对话框：新增/编辑 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="70%" destroy-on-close>
      <iframe v-if="dialogUrl" :src="dialogUrl" class="dialog-iframe" frameborder="0"></iframe>
    </el-dialog>

    <!-- 模态对话框：详情 -->
    <el-dialog v-model="detailVisible" title="详情" width="80%" destroy-on-close>
      <iframe v-if="detailUrl" :src="detailUrl" class="dialog-iframe" frameborder="0"></iframe>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import * as echarts from 'echarts';
import FullCalendar from '@fullcalendar/vue3';
import dayGridPlugin from '@fullcalendar/daygrid';
import interactionPlugin from '@fullcalendar/interaction';

// Element Plus 图标引入
import { Bell, DocumentAdd, Lock, Coin, Tickets, Edit, TrendCharts, DataLine, More, Clock } from '@element-plus/icons-vue';

// 自定义组件（按规范导入）
import Hamburger from '@/components/Hamburger';
import Breadcrumb from '@/components/Breadcrumb';
import HeaderSearch from '@/components/HeaderSearch';
import Screenfull from '@/components/Screenfull';

const route = useRoute();
const router = useRouter();

// 响应式数据
const statsYear = ref('2026');
const activeTodoTab = ref('first');
const dialogVisible = ref(false);
const dialogTitle = ref('新增');
const dialogUrl = ref('');
const detailVisible = ref(false);
const detailUrl = ref('');
const barChartRef = ref(null);
const pieChartRef = ref(null);
let barChart = null;
let pieChart = null;

// 统计卡片数据
const statsData = reactive([
  { key: '1', title: '待填报事项', value: 28, sub: '系统清单8 等保5 资源4 合同3 申报6 改造2', gradient: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)', icon: 'DocumentAdd' },
  { key: '2', title: '即将逾期任务', value: 6, sub: '3天内截止', gradient: 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)', icon: 'Clock' },
  { key: '3', title: '本月新增记录', value: 34, sub: '较上月+12%', gradient: 'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)', icon: 'TrendCharts' },
  { key: '4', title: '我的填报完成率', value: '76%', sub: '目标90%', gradient: 'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)', icon: 'Check' },
]);

// 待办任务数据
const todoList1 = ref([
  { id: 1, title: '补录系统清单', system: 'OA系统', deadline: '2026-07-26', overdue: false },
  { id: 2, title: '更新等保信息', system: '财务系统', deadline: '2026-07-23', overdue: true },
  { id: 3, title: '完善系统摘要', system: '人力系统', deadline: '2026-07-30', overdue: false },
]);
const todoList2 = ref([
  { id: 4, title: '提交资源模块', system: '服务器资源', deadline: '2026-07-25', overdue: false },
  { id: 5, title: '录入年度合同', system: '采购合同', deadline: '2026-07-22', overdue: true },
]);
const todoList3 = ref([
  { id: 6, title: '系统申报', system: '新办公系统', deadline: '2026-07-28', overdue: false },
  { id: 7, title: '填报改造进展', system: '核心业务系统', deadline: '2026-07-24', overdue: true },
]);

// 日程数据
const scheduleList = ref([
  { id: 1, date: '07-24', desc: '合同报送截止日' },
  { id: 2, date: '07-25', desc: '系统清单补录截止' },
  { id: 3, date: '07-27', desc: '改造进展填报提醒' },
  { id: 4, date: '07-30', desc: '月度数据汇总' },
]);

// FullCalendar 配置
const calendarOptions = reactive({
  plugins: [dayGridPlugin, interactionPlugin],
  initialView: 'dayGridMonth',
  height: 200,
  events: [
    { title: '合同截止', start: '2026-07-24' },
    { title: '清单补录', start: '2026-07-25' },
    { title: '改造进展', start: '2026-07-27' },
  ],
});

// 工具函数：获取表单路径
const getFormPath = (tableName) => {
  const path = `/dynamic/${tableName}/form`;
  const appId = sessionStorage.getItem('App-Id');
  if (appId) {
    const routePrefix = route.path.split('/')[1] || 'main';
    return `/${routePrefix}/${appId}${path}`;
  }
  return `/main${path}`;
};

// 获取详情路径（带 noLayout=1）
const getDetailPath = (tableName, id) => {
  const base = getFormPath(tableName);
  return `${base}?noLayout=1&id=${id}`;
};

// 处理函数
const handleMore = (type) => {
  ElMessage.info(`查看全部 ${type} 数据`);
};

const handleEdit = (item) => {
  dialogTitle.value = '编辑任务';
  // 模拟动态获取详情页地址
  const tableName = 'lc_xtqd'; // 示例
  dialogUrl.value = getDetailPath(tableName, item.id);
  dialogVisible.value = true;
};

const handleBatchSubmit = () => {
  ElMessage.success('已批量提交选中的待办任务');
};

const handleImport = () => {
  ElMessage.info('打开批量导入对话框');
};

const handleExport = () => {
  ElMessage.info('正在导出数据...');
};

const handleAdd = (type) => {
  dialogTitle.value = `新增${type}`;
  let tableName = 'lc_xtqd';
  if (type === 'db') tableName = 'lc_dbgl';
  else if (type === 'resource') tableName = 'lc_zymk';
  else if (type === 'contract') tableName = 'lc_htgl';
  else if (type === 'declare') tableName = 'lc_xtsb';
  else if (type === 'progress') tableName = 'lc_xcgzjz';
  else if (type === 'online') tableName = 'lc_sxyxsj';
  else tableName = 'lc_xtqd';
  dialogUrl.value = `${getFormPath(tableName)}?noLayout=1`;
  dialogVisible.value = true;
};

// ECharts 图表
const updateCharts = () => {
  nextTick(() => {
    initBarChart();
    initPieChart();
  });
};

const initBarChart = () => {
  if (!barChartRef.value) return;
  if (!barChart) {
    barChart = echarts.init(barChartRef.value);
  }
  const option = {
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: ['1月', '2月', '3月', '4月', '5月', '6月'] },
    yAxis: { type: 'value' },
    series: [{ data: [12, 18, 15, 22, 30, 28], type: 'bar', color: '#667eea' }],
    grid: { left: '5%', right: '5%', top: '15%', bottom: '15%' },
  };
  barChart.setOption(option);
  barChart.resize();
};

const initPieChart = () => {
  if (!pieChartRef.value) return;
  if (!pieChart) {
    pieChart = echarts.init(pieChartRef.value);
  }
  const option = {
    tooltip: { trigger: 'item' },
    legend: { orient: 'vertical', left: 'left' },
    series: [
      {
        name: '信创状态',
        type: 'pie',
        radius: ['40%', '70%'],
        data: [
          { value: 8, name: '已改造' },
          { value: 12, name: '改造中' },
          { value: 10, name: '未改造' },
        ],
        emphasis: { itemStyle: { shadowBlur: 10, shadowOffsetX: 0, shadowColor: 'rgba(0,0,0,0.5)' } },
      },
    ],
  };
  pieChart.setOption(option);
  pieChart.resize();
};

// 生命周期
onMounted(() => {
  nextTick(() => {
    initBarChart();
    initPieChart();
    // 监听窗口变化
    window.addEventListener('resize', () => {
      barChart && barChart.resize();
      pieChart && pieChart.resize();
    });
  });
});

// 组件卸载时销毁图表
onUnmounted(() => {
  barChart && barChart.dispose();
  pieChart && pieChart.dispose();
  window.removeEventListener('resize', () => {});
});
</script>

<style scoped>
.reporter-dashboard {
  padding: 16px;
  background: #f5f7fa;
  min-height: 100vh;
  font-family: 'Segoe UI', 'PingFang SC', Roboto, 'Helvetica Neue', sans-serif;
}

/* 顶部导航 */
.top-nav {
  background: #ffffff;
  padding: 8px 16px;
  border-radius: 8px;
  margin-bottom: 16px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  display: flex;
  align-items: center;
}
.nav-left {
  display: flex;
  align-items: center;
}
.nav-right {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
}
.notice-badge {
  margin-right: 8px;
}
.user-name {
  font-size: 14px;
  color: #333;
  font-weight: 500;
}

/* 统计卡片行 */
.stats-row {
  margin-bottom: 16px;
}
.stat-card {
  border-radius: 12px;
  padding: 12px 16px;
  color: #fff;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  height: 80px;
  display: flex;
  align-items: center;
  transition: transform 0.2s;
}
.stat-card:hover {
  transform: translateY(-2px);
}
.stat-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}
.stat-info {
  display: flex;
  flex-direction: column;
}
.stat-title {
  font-size: 13px;
  opacity: 0.9;
  font-weight: 400;
}
.stat-value {
  font-size: 24px;
  font-weight: 600;
  line-height: 1.2;
}
.stat-sub {
  font-size: 11px;
  opacity: 0.8;
  margin-top: 2px;
}
.stat-icon {
  opacity: 0.7;
  display: flex;
  align-items: center;
}

/* 区块通用样式 */
.block-panel {
  background: #ffffff;
  border-radius: 12px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.05);
  padding: 0 16px 16px;
  margin-bottom: 16px;
}
.block-header {
  display: flex;
  align-items: center;
  padding: 10px 0;
  border-bottom: 1px solid #f0f2f5;
  margin-bottom: 12px;
  background: linear-gradient(to right, #f8faff, #eef2f7);
  border-radius: 8px 8px 0 0;
  padding-left: 12px;
  padding-right: 12px;
}
.block-header i {
  font-size: 18px;
  color: #5b6b8a;
  margin-right: 8px;
}
.header-title {
  font-size: 15px;
  font-weight: 600;
  color: #2c3e50;
  flex: 1;
}
.header-more {
  font-size: 13px;
  color: #8c9ab0;
  cursor: pointer;
  transition: color 0.2s;
}
.header-more:hover {
  color: #409eff;
}

/* 待办任务 */
.todo-panel .todo-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px solid #f5f7fa;
}
.todo-info {
  display: flex;
  align-items: center;
  gap: 20px;
  flex: 1;
}
.todo-title {
  font-weight: 500;
  color: #2c3e50;
  width: 120px;
}
.todo-system {
  color: #5b6b8a;
  font-size: 13px;
  width: 100px;
}
.todo-deadline {
  font-size: 13px;
  color: #5b6b8a;
}
.todo-deadline.overdue {
  color: #f56c6c;
  font-weight: 600;
}
.batch-actions {
  margin-top: 12px;
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

/* 常用功能导航 */
.nav-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  margin-top: 4px;
}
.nav-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 12px 4px;
  background: #f8faff;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s;
  border: 1px solid transparent;
}
.nav-item:hover {
  background: #ecf5ff;
  border-color: #b3d8ff;
  transform: translateY(-2px);
}
.nav-item .el-icon {
  font-size: 28px;
  color: #409eff;
  margin-bottom: 6px;
}
.nav-item span {
  font-size: 12px;
  color: #2c3e50;
  text-align: center;
}

/* 日程 */
.schedule-list {
  margin-bottom: 12px;
}
.schedule-item {
  display: flex;
  align-items: center;
  padding: 4px 0;
  gap: 8px;
  font-size: 13px;
}
.schedule-item .el-icon {
  color: #409eff;
}
.schedule-date {
  font-weight: 500;
  color: #2c3e50;
  width: 60px;
}
.schedule-desc {
  color: #5b6b8a;
}
.fullcalendar-wrap {
  margin-top: 8px;
  font-size: 12px;
}

/* 统计图表 */
.chart-filter {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 8px;
}
.chart-container {
  display: flex;
  gap: 16px;
  height: 220px;
}
.chart-box {
  flex: 1;
  height: 100%;
  min-height: 180px;
}

/* 模态框iframe */
.dialog-iframe {
  width: 100%;
  height: 70vh;
  border: none;
}

/* 响应式调整 */
@media (max-width: 1200px) {
  .stat-card {
    height: 70px;
  }
  .stat-value {
    font-size: 20px;
  }
  .nav-grid {
    grid-template-columns: repeat(3, 1fr);
  }
}
@media (max-width: 992px) {
  .el-col {
    width: 100%;
  }
  .stats-row .el-col {
    width: 50%;
    margin-bottom: 8px;
  }
  .middle-row .el-col,
  .bottom-row .el-col {
    width: 100%;
  }
  .chart-container {
    flex-direction: column;
    height: auto;
  }
  .chart-box {
    height: 200px;
  }
}
</style>