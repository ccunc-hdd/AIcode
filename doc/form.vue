<template>
  <div class="audit-workbench">
    <title>内容审核工作台 - 企业综合管理系统</title>
    <meta name="keywords" content="内容审核,审核工作台,待审核内容,已审核内容,审核统计">
    <meta name="description" content="内容审核工作台提供待审核内容、已审核内容、审核统计分析等功能，支持审核员高效处理内容审核任务。">

    <div class="workbench-layout">
      <!-- ===== 左侧面板 25% ===== -->
      <div class="left-panel">
        <!-- 业务流程阶段 -->
        <div class="stage-tabs">
          <div class="stage-item"
               :class="{ active: activeStage === 'pending' }"
               @click="switchStage('pending')">
            <i class="el-icon-document-copy"></i>
            <span>待审核内容</span>
            <el-badge :value="pendingCount" class="badge" />
          </div>
          <div class="stage-item"
               :class="{ active: activeStage === 'reviewed' }"
               @click="switchStage('reviewed')">
            <i class="el-icon-check"></i>
            <span>已审核内容</span>
          </div>
          <div class="stage-item"
               :class="{ active: activeStage === 'stats' }"
               @click="switchStage('stats')">
            <i class="el-icon-data-analysis"></i>
            <span>统计分析</span>
          </div>
        </div>

        <!-- 待办通知 & 消息提醒 -->
        <div class="notice-tabs">
          <el-tabs v-model="noticeTab" class="notice-tabs-inner">
            <el-tab-pane label="待办通知" name="todo">
              <div class="notice-list">
                <div class="notice-item" v-for="(item, idx) in todoList" :key="idx" @click="scrollToCard(item.contentId)">
                  <i class="el-icon-bell"></i>
                  <span>{{ item.text }}</span>
                </div>
              </div>
            </el-tab-pane>
            <el-tab-pane label="消息提醒" name="message">
              <div class="notice-list">
                <div class="notice-item" v-for="(item, idx) in messageList" :key="idx">
                  <i class="el-icon-message"></i>
                  <span>{{ item.text }}</span>
                </div>
              </div>
            </el-tab-pane>
          </el-tabs>
        </div>
      </div>

      <!-- ===== 右侧面板 75% ===== -->
      <div class="right-panel">
        <!-- 待审核内容 -->
        <div v-if="activeStage === 'pending'" class="stage-content">
          <div class="content-cards">
            <el-row :gutter="20">
              <el-col :span="12" v-for="item in pendingList" :key="item.id" :xs="24" :sm="12">
                <el-card class="content-card" shadow="hover">
                  <div class="card-header">
                    <span class="card-title">{{ item.title }}</span>
                    <el-badge :value="item.detailCount" class="detail-badge" @click.native="openDetailModal(item)">
                      <i class="el-icon-view"></i>
                    </el-badge>
                  </div>
                  <div class="card-meta">
                    <span>作者：{{ item.nrfb_zuozhe }}</span>
                    <span>部门：{{ item.deptName }}</span>
                    <span>提交：{{ item.nrfb_fabu_riqi }}</span>
                    <span>栏目：{{ item.nrfb_lanmu }}</span>
                  </div>
                  <div class="card-actions">
                    <el-button type="success" size="small" @click="openApproveModal(item, 'pass')">通过</el-button>
                    <el-button type="danger" size="small" @click="openApproveModal(item, 'reject')">驳回</el-button>
                  </div>
                </el-card>
              </el-col>
            </el-row>
          </div>

          <!-- 右侧表格：明细变更记录 -->
          <div class="change-table">
            <h4><i class="el-icon-document"></i> 明细变更记录</h4>
            <el-table :data="changeLogs" border size="small" style="width:100%">
              <el-table-column prop="contentTitle" label="内容标题" />
              <el-table-column prop="detailTitle" label="明细项" />
              <el-table-column prop="changeType" label="变更类型" />
              <el-table-column prop="changeTime" label="变更时间" />
            </el-table>
          </div>
        </div>

        <!-- 已审核内容 -->
        <div v-if="activeStage === 'reviewed'" class="stage-content">
          <el-tabs v-model="reviewedTab">
            <el-tab-pane label="已通过" name="passed">
              <el-row :gutter="20">
                <el-col :span="12" v-for="item in passedList" :key="item.id">
                  <el-card class="content-card passed-card" shadow="hover">
                    <div class="card-header">
                      <span class="card-title">{{ item.title }}</span>
                      <span class="review-badge passed">已通过</span>
                    </div>
                    <div class="card-meta">
                      <span>审核人：{{ item.reviewer }}</span>
                      <span>审核时间：{{ item.reviewTime }}</span>
                      <span>意见摘要：{{ item.reviewSummary }}</span>
                    </div>
                    <div class="card-actions">
                      <el-button type="warning" size="small" @click="revokeReview(item)">撤销审核</el-button>
                    </div>
                  </el-card>
                </el-col>
              </el-row>
              <div class="visit-stats">
                <h4><i class="el-icon-view"></i> 访问量统计</h4>
                <el-table :data="visitStats" border size="small">
                  <el-table-column prop="title" label="内容标题" />
                  <el-table-column prop="nrfb_liulanliang" label="浏览量" />
                  <el-table-column prop="nrfb_fabu_riqi" label="发布日期" />
                </el-table>
              </div>
            </el-tab-pane>
            <el-tab-pane label="已驳回" name="rejected">
              <el-row :gutter="20">
                <el-col :span="12" v-for="item in rejectedList" :key="item.id">
                  <el-card class="content-card rejected-card" shadow="hover">
                    <div class="card-header">
                      <span class="card-title">{{ item.title }}</span>
                      <span class="review-badge rejected">已驳回</span>
                    </div>
                    <div class="card-meta">
                      <span>驳回原因：{{ item.rejectReason }}</span>
                    </div>
                  </el-card>
                </el-col>
              </el-row>
            </el-tab-pane>
          </el-tabs>
        </div>

        <!-- 统计分析 -->
        <div v-if="activeStage === 'stats'" class="stage-content">
          <div class="stats-metrics">
            <el-row :gutter="20">
              <el-col :span="6" v-for="(stat, idx) in statsMetrics" :key="idx">
                <div class="metric-card" :style="{ background: stat.bg }">
                  <div class="metric-value">{{ stat.value }}</div>
                  <div class="metric-label">{{ stat.label }}</div>
                  <i :class="stat.icon" class="metric-icon"></i>
                </div>
              </el-col>
            </el-row>
          </div>
          <div class="chart-links">
            <el-button type="text" @click="openChartModal('trend')"><i class="el-icon-data-line"></i> 审核效率趋势</el-button>
            <el-button type="text" @click="openChartModal('distribution')"><i class="el-icon-pie-chart"></i> 各栏目审核分布</el-button>
            <el-button type="text" @click="openChartModal('ranking')"><i class="el-icon-s-data"></i> 审核员工作量排名</el-button>
            <el-button type="text" @click="openChartModal('passRate')"><i class="el-icon-s-marketing"></i> 内容栏目通过率对比</el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- ===== 审核模态 ===== -->
    <el-dialog v-model="approveDialog.visible" title="内容审核" width="800px" destroy-on-close @close="handleApproveClose">
      <div v-if="approveDialog.data">
        <h3>{{ approveDialog.data.title }}</h3>
        <div class="preview-content" v-html="approveDialog.data.nrfb_neirong || '暂无正文'"></div>
        <div class="detail-list">
          <h4>关联明细</h4>
          <el-table :data="approveDialog.details" border size="small">
            <el-table-column prop="title" label="标题" />
            <el-table-column prop="category_id" label="类别" />
            <el-table-column label="附件">
              <template #default="{ row }">
                <span v-if="row.attachment">📎 {{ row.attachment }}</span>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <el-form label-width="100px" style="margin-top:20px;">
          <el-form-item label="审核意见">
            <el-input v-model="approveDialog.opinion" type="textarea" rows="3" />
          </el-form-item>
          <el-form-item label="通知作者">
            <el-switch v-model="approveDialog.notifyAuthor" />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="approveDialog.visible = false">取消</el-button>
        <el-button type="success" @click="submitApprove('pass')">通过</el-button>
        <el-button type="danger" @click="submitApprove('reject')">驳回</el-button>
      </template>
    </el-dialog>

    <!-- ===== 明细查看模态 ===== -->
    <el-dialog v-model="detailModal.visible" title="内容明细" width="700px" destroy-on-close>
      <el-table :data="detailModal.list" border size="small">
        <el-table-column prop="title" label="标题" />
        <el-table-column prop="category_id" label="类别" />
        <el-table-column prop="xh" label="序号" />
        <el-table-column label="图片">
          <template #default="{ row }">
            <img v-if="row.nrmx_tupian" :src="row.nrmx_tupian" style="width:50px;height:50px;object-fit:cover;" />
          </template>
        </el-table-column>
        <el-table-column label="附件">
          <template #default="{ row }">
            <span v-if="row.attachment">📎 {{ row.attachment }}</span>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <!-- ===== 统计图表模态 ===== -->
    <el-dialog v-model="chartModal.visible" :title="chartModal.title" width="700px" destroy-on-close @close="handleChartClose">
      <div ref="chartContainer" style="width:100%;height:400px;"></div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import * as echarts from 'echarts';

// 数据
const activeStage = ref('pending');
const reviewedTab = ref('passed');
const noticeTab = ref('todo');

// 模拟数据
const pendingList = ref([
  { id: 1, title: '2026预算调整方案', nrfb_zuozhe: '张三', deptName: '财务部', nrfb_fabu_riqi: '2026-06-14 10:30', nrfb_lanmu: '预算管理', detailCount: 3, nrfb_neirong: '<p>预算调整方案详细内容...</p>', nrfb_shenhe_zhuangtai: '待审核' },
  { id: 2, title: '新员工入职指南', nrfb_zuozhe: '李四', deptName: '人事部', nrfb_fabu_riqi: '2026-06-13 16:20', nrfb_lanmu: '人力资源管理', detailCount: 5, nrfb_neirong: '<p>新员工入职指南内容...</p>', nrfb_shenhe_zhuangtai: '待审核' },
  { id: 3, title: '安全培训通知', nrfb_zuozhe: '王五', deptName: '行政部', nrfb_fabu_riqi: '2026-06-12 09:15', nrfb_lanmu: '安全管理', detailCount: 2, nrfb_neirong: '<p>安全培训通知内容...</p>', nrfb_shenhe_zhuangtai: '待审核' }
]);
const pendingCount = computed(() => pendingList.value.length);

const passedList = ref([
  { id: 4, title: '年度会议纪要', reviewer: '赵六', reviewTime: '2026-06-10 14:30', reviewSummary: '内容详实，通过', nrfb_liulanliang: 128, nrfb_fabu_riqi: '2026-06-10' }
]);
const rejectedList = ref([
  { id: 5, title: '团建活动方案', rejectReason: '缺少预算明细' }
]);

const changeLogs = ref([
  { contentTitle: '2026预算调整方案', detailTitle: '附件-预算表.xlsx', changeType: '上传', changeTime: '2026-06-14 11:00' },
  { contentTitle: '新员工入职指南', detailTitle: '图片-入职流程.png', changeType: '更新', changeTime: '2026-06-13 17:00' }
]);

const todoList = ref([
  { text: '有3篇内容待审核', contentId: 1 },
  { text: '《新员工入职指南》等待您审核', contentId: 2 }
]);
const messageList = ref([
  { text: '您通过了《年度会议纪要》', contentId: 4 }
]);

const statsMetrics = ref([
  { label: '待审核数量', value: 3, bg: 'linear-gradient(135deg,#667eea 0%,#764ba2 100%)', icon: 'el-icon-document-copy' },
  { label: '平均审核时长', value: '2.5h', bg: 'linear-gradient(135deg,#f093fb 0%,#f5576c 100%)', icon: 'el-icon-time' },
  { label: '通过率', value: '75%', bg: 'linear-gradient(135deg,#4facfe 0%,#00f2fe 100%)', icon: 'el-icon-check' },
  { label: '驳回率', value: '25%', bg: 'linear-gradient(135deg,#43e97b 0%,#38f9d7 100%)', icon: 'el-icon-close' }
]);

const visitStats = ref([
  { title: '年度会议纪要', nrfb_liulanliang: 128, nrfb_fabu_riqi: '2026-06-10' }
]);

// 审核模态
const approveDialog = reactive({
  visible: false,
  data: null,
  details: [],
  opinion: '',
  notifyAuthor: false,
  action: 'pass'
});

// 明细查看模态
const detailModal = reactive({
  visible: false,
  list: []
});

// 图表模态
const chartModal = reactive({
  visible: false,
  title: '',
  type: ''
});
let chartInstance = null;

// 方法
const switchStage = (stage) => {
  activeStage.value = stage;
  if (stage === 'stats') {
    nextTick(() => {
      // 图表在点击链接时初始化，此处不主动初始化
    });
  }
};

const scrollToCard = (id) => {
  activeStage.value = 'pending';
  // 模拟滚动到卡片
  ElMessage.info(`定位到内容 ID: ${id}`);
};

const openDetailModal = (item) => {
  detailModal.list = [
    { title: '明细1', category_id: '文档', xh: 1, nrmx_tupian: 'https://picsum.photos/seed/1/100/100', attachment: '附件1.pdf' },
    { title: '明细2', category_id: '图片', xh: 2, nrmx_tupian: 'https://picsum.photos/seed/2/100/100', attachment: '' }
  ];
  detailModal.visible = true;
};

const openApproveModal = (item, action) => {
  approveDialog.data = { ...item };
  approveDialog.details = [
    { title: '附件-预算表.xlsx', category_id: '附件', attachment: '预算表.xlsx' },
    { title: '预算调整说明', category_id: '文档', attachment: '' }
  ];
  approveDialog.opinion = '';
  approveDialog.notifyAuthor = true;
  approveDialog.action = action;
  approveDialog.visible = true;
};

const submitApprove = (action) => {
  if (action === 'reject' && !approveDialog.opinion) {
    ElMessage.warning('驳回必须填写原因');
    return;
  }
  const idx = pendingList.value.findIndex(p => p.id === approveDialog.data.id);
  if (idx > -1) {
    const item = pendingList.value.splice(idx, 1)[0];
    if (action === 'pass') {
      passedList.value.push({ ...item, reviewer: '当前用户', reviewTime: new Date().toLocaleString(), reviewSummary: approveDialog.opinion || '审核通过' });
      ElMessage.success('审核通过，已通知作者');
    } else {
      rejectedList.value.push({ ...item, rejectReason: approveDialog.opinion });
      ElMessage.success('已驳回，已通知作者');
    }
  }
  approveDialog.visible = false;
  // 刷新数据
  refreshAllData();
};

const handleApproveClose = () => {
  refreshAllData();
};

const revokeReview = (item) => {
  ElMessageBox.confirm('确认撤销审核？撤销后内容将回到待审核状态', '提示', { type: 'warning' })
    .then(() => {
      const idx = passedList.value.findIndex(p => p.id === item.id);
      if (idx > -1) {
        const revoked = passedList.value.splice(idx, 1)[0];
        pendingList.value.push({ ...revoked, nrfb_shenhe_zhuangtai: '待审核' });
        ElMessage.success('已撤销审核');
        refreshAllData();
      }
    })
    .catch(() => {});
};

const openChartModal = (type) => {
  const titles = {
    trend: '审核效率趋势',
    distribution: '各栏目审核分布',
    ranking: '审核员工作量排名',
    passRate: '内容栏目通过率对比'
  };
  chartModal.title = titles[type] || '统计图表';
  chartModal.type = type;
  chartModal.visible = true;
  nextTick(() => {
    initChart(type);
  });
};

const handleChartClose = () => {
  if (chartInstance) {
    chartInstance.dispose();
    chartInstance = null;
  }
  refreshAllData();
};

const initChart = (type) => {
  const container = document.querySelector('.el-dialog__body .chart-container');
  if (!container) return;
  if (chartInstance) {
    chartInstance.dispose();
  }
  chartInstance = echarts.init(container);
  let option = {};
  if (type === 'trend') {
    option = {
      xAxis: { data: ['6/10', '6/11', '6/12', '6/13', '6/14'] },
      yAxis: {},
      series: [{ type: 'line', data: [2, 4, 3, 5, 1], smooth: true }]
    };
  } else if (type === 'distribution') {
    option = {
      tooltip: { trigger: 'item' },
      series: [{ type: 'pie', radius: '50%', data: [{ value: 3, name: '预算管理' }, { value: 5, name: '人事' }, { value: 2, name: '安全' }] }]
    };
  } else if (type === 'ranking') {
    option = {
      xAxis: { data: ['张三', '李四', '王五'] },
      yAxis: {},
      series: [{ type: 'bar', data: [12, 8, 5] }]
    };
  } else if (type === 'passRate') {
    option = {
      tooltip: { trigger: 'item' },
      series: [{ type: 'pie', radius: '50%', data: [{ value: 80, name: '通过率' }, { value: 20, name: '驳回率' }] }]
    };
  }
  chartInstance.setOption(option);
  setTimeout(() => chartInstance.resize(), 100);
};

const refreshAllData = () => {
  // 模拟刷新数据
  pendingCount.value = pendingList.value.length;
  ElMessage.success('数据已刷新');
};

// 生命周期
onMounted(() => {
  // 默认选中待审核
  activeStage.value = 'pending';
});

// 监听窗口resize
window.addEventListener('resize', () => {
  if (chartInstance) {
    chartInstance.resize();
  }
});
</script>

<style scoped lang="scss">
.audit-workbench {
  height: 100vh;
  background: #f5f7fa;
  padding: 16px;
  overflow: hidden;
}

.workbench-layout {
  display: flex;
  height: 100%;
  gap: 16px;
}

.left-panel {
  width: 25%;
  background: #fff;
  border-radius: 12px;
  padding: 16px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.06);
  display: flex;
  flex-direction: column;
  gap: 16px;
  overflow-y: auto;
}

.stage-tabs {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.stage-item {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
  background: #f8f9fc;
  color: #606266;
  font-weight: 500;
  gap: 10px;
  position: relative;
}

.stage-item:hover {
  background: #ecf5ff;
  color: #409eff;
}

.stage-item.active {
  background: #409eff;
  color: #fff;
  box-shadow: 0 4px 12px rgba(64,158,255,0.3);
}

.stage-item .badge {
  margin-left: auto;
}

.notice-tabs {
  flex: 1;
  background: #f8f9fc;
  border-radius: 8px;
  padding: 8px 0;
}

.notice-tabs-inner {
  height: 100%;
}

.notice-list {
  padding: 8px 12px;
  max-height: 300px;
  overflow-y: auto;
}

.notice-item {
  padding: 8px 12px;
  border-radius: 6px;
  cursor: pointer;
  transition: background 0.2s;
  display: flex;
  align-items: center;
  gap: 8px;
  border-bottom: 1px solid #f0f0f0;
}

.notice-item:hover {
  background: #ecf5ff;
}

.right-panel {
  width: 75%;
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.06);
  overflow-y: auto;
}

.stage-content {
  height: 100%;
}

.content-cards {
  margin-bottom: 24px;
}

.content-card {
  margin-bottom: 16px;
  border-radius: 12px;
  transition: all 0.3s;
}

.content-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(0,0,0,0.08);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
  font-size: 16px;
}

.card-title {
  flex: 1;
}

.detail-badge {
  cursor: pointer;
  margin-left: 8px;
}

.card-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 13px;
  color: #909399;
  margin: 12px 0;
}

.card-actions {
  display: flex;
  gap: 12px;
  margin-top: 12px;
  border-top: 1px solid #f0f0f0;
  padding-top: 12px;
}

.change-table {
  margin-top: 24px;
}

.change-table h4 {
  margin-bottom: 12px;
  font-size: 15px;
  color: #303133;
}

.passed-card .review-badge {
  background: #67c23a;
  color: #fff;
  padding: 2px 12px;
  border-radius: 12px;
  font-size: 12px;
}

.rejected-card .review-badge {
  background: #f56c6c;
  color: #fff;
  padding: 2px 12px;
  border-radius: 12px;
  font-size: 12px;
}

.visit-stats {
  margin-top: 24px;
}

.visit-stats h4 {
  margin-bottom: 12px;
  font-size: 15px;
  color: #303133;
}

.stats-metrics {
  margin-bottom: 24px;
}

.metric-card {
  padding: 20px;
  border-radius: 12px;
  color: #fff;
  position: relative;
  overflow: hidden;
}

.metric-value {
  font-size: 28px;
  font-weight: 700;
  line-height: 1.2;
}

.metric-label {
  font-size: 14px;
  opacity: 0.9;
  margin-top: 4px;
}

.metric-icon {
  position: absolute;
  right: 16px;
  top: 16px;
  font-size: 32px;
  opacity: 0.3;
}

.chart-links {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  padding: 16px 0;
}

.chart-links .el-button {
  font-size: 14px;
}

.preview-content {
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  padding: 16px;
  max-height: 200px;
  overflow-y: auto;
  background: #fafafa;
  margin-bottom: 16px;
}

.detail-list {
  margin-bottom: 16px;
}

.detail-list h4 {
  margin-bottom: 8px;
}

.el-dialog__body {
  max-height: 70vh;
  overflow-y: auto;
}
</style>