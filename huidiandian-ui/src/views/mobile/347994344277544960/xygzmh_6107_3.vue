<template>
  <div class="portal-container">
    <!-- 功能入口区（九宫格） -->
    <div class="quick-entry-grid">
      <div v-for="item in quickEntries" :key="item.name" class="entry-item" @click="goToEntry(item)">
        <i :class="item.icon" class="entry-icon"></i>
        <span class="entry-label">{{ item.name }}</span>
      </div>
    </div>

    <!-- 个人学习指标卡片区 -->
    <div class="indicator-cards">
      <div
        v-for="(card, index) in indicatorCards"
        :key="card.name"
        class="indicator-card"
        :style="{ background: card.bg }"
        @click="goToIndicator(card)"
      >
        <div class="card-left">
          <div class="card-value">{{ card.value }}</div>
          <div class="card-name">{{ card.name }}</div>
        </div>
        <div class="card-right">
          <i :class="card.icon" class="card-icon"></i>
        </div>
      </div>
    </div>

    <!-- 消息与通知页签区 -->
    <div class="section-block">
      <div class="section-header">
        <i class="fa fa-bell-o"></i>
        <span class="section-title">消息与通知</span>
        <span class="section-more">更多</span>
      </div>
      <div class="tab-bar">
        <div
          :class="['tab-item', { active: msgTab === 'message' }]"
          @click="msgTab = 'message'"
        >
          消息提醒
        </div>
        <div
          :class="['tab-item', { active: msgTab === 'notice' }]"
          @click="msgTab = 'notice'"
        >
          通知公告
        </div>
      </div>

      <!-- 消息提醒列表 -->
      <div v-show="msgTab === 'message'" class="tab-content">
        <div
          v-for="msg in messageList"
          :key="msg.id"
          class="msg-item"
          @click="goToMessage(msg)"
        >
          <div class="msg-title">{{ msg.title }}</div>
          <div class="msg-sub">
            <span class="msg-summary">{{ msg.summary }}</span>
            <span class="msg-time">{{ msg.time }}</span>
          </div>
          <i class="el-icon-arrow-right arrow-right"></i>
        </div>
      </div>

      <!-- 通知公告列表 -->
      <div v-show="msgTab === 'notice'" class="tab-content">
        <div
          v-for="notice in noticeList"
          :key="notice.id"
          class="notice-item"
          @click="goToNotice(notice)"
        >
          <div class="notice-title">{{ notice.title }}</div>
          <div class="notice-sub">
            <span class="urgency" :style="{ color: notice.urgencyColor }">
              {{ notice.urgency }}
            </span>
            <span class="dept">{{ notice.dept }}</span>
            <span class="date">{{ notice.date }}</span>
          </div>
          <i class="el-icon-arrow-right arrow-right"></i>
        </div>
      </div>
    </div>

    <!-- 学习业务页签区 -->
    <div class="section-block">
      <div class="section-header">
        <i class="fa fa-graduation-cap"></i>
        <span class="section-title">学习业务</span>
        <span class="section-more">更多</span>
      </div>
      <div class="tab-bar business-tabs">
        <div
          v-for="tab in businessTabs"
          :key="tab.key"
          :class="['tab-item', { active: businessTab === tab.key }]"
          @click="businessTab = tab.key"
        >
          {{ tab.label }}
        </div>
      </div>

      <!-- 我的课程 -->
      <div v-show="businessTab === 'course'" class="tab-content">
        <div
          v-for="course in courseList"
          :key="course.id"
          class="business-card"
          @click="showCourseDetail(course)"
        >
          <div class="card-title" @click.stop="goToCourseDetail(course)">
            {{ course.courseName }}
          </div>
          <div class="card-row">
            <span class="label">学习进度：</span>
            <span class="value">{{ course.progress }}%</span>
          </div>
          <div class="card-row">
            <span class="label">已学时长：</span>
            <span class="value">{{ course.learnedDuration }} / {{ course.totalDuration }}</span>
          </div>
          <div class="card-row">
            <span class="label">上次学习：</span>
            <span class="value">{{ course.lastStudyTime }}</span>
          </div>
          <div class="card-row">
            <span class="label">完成状态：</span>
            <span class="value">{{ course.status }}</span>
          </div>
          <div class="card-btn" @click.stop="goToCourseDetail(course)">进入学习</div>
        </div>
      </div>

      <!-- 我的培训 -->
      <div v-show="businessTab === 'training'" class="tab-content">
        <div
          v-for="train in trainingList"
          :key="train.id"
          class="business-card"
          @click="showTrainingDetail(train)"
        >
          <div class="card-title" @click.stop="goToTrainingDetail(train)">
            {{ train.trainName }}
          </div>
          <div class="card-row">
            <span class="label">完成进度：</span>
            <span class="value">{{ train.progress }}%</span>
          </div>
          <div class="card-row">
            <span class="label">培训时间：</span>
            <span class="value">{{ train.startTime }} ~ {{ train.endTime }}</span>
          </div>
          <div class="card-row">
            <span class="label">分配方式：</span>
            <span class="value">{{ train.assignType }}</span>
          </div>
          <div class="card-row">
            <span class="label">完成状态：</span>
            <span class="value">{{ train.status }}</span>
          </div>
          <div class="card-btn" @click.stop="goToTrainingDetail(train)">培训详情</div>
        </div>
      </div>

      <!-- 我的考试 -->
      <div v-show="businessTab === 'exam'" class="tab-content">
        <div
          v-for="exam in examList"
          :key="exam.id"
          class="business-card"
          @click="showExamDetail(exam)"
        >
          <div class="card-title" @click.stop="goToExamDetail(exam)">
            {{ exam.examName }}
          </div>
          <div class="card-row">
            <span class="label">考试时间：</span>
            <span class="value">{{ exam.startTime }} ~ {{ exam.endTime }}</span>
          </div>
          <div class="card-row">
            <span class="label">考试状态：</span>
            <span class="value" :style="{ color: exam.statusColor }">{{ exam.status }}</span>
          </div>
          <div class="card-row">
            <span class="label">是否交卷：</span>
            <span class="value">{{ exam.submitFlag }}</span>
          </div>
          <div class="card-row">
            <span class="label">考试成绩：</span>
            <span class="value">{{ exam.score }}</span>
          </div>
          <div class="card-btn" @click.stop="goToExamDetail(exam)">考场详情</div>
        </div>
      </div>

      <!-- 统计分析 -->
      <div v-show="businessTab === 'analysis'" class="tab-content">
        <div
          v-for="chart in chartConfigs"
          :key="chart.id"
          :id="chart.id"
          class="chart-card"
        ></div>
      </div>
    </div>

    <!-- 详情弹窗 -->
    <el-dialog
      v-model="detailDialogVisible"
      :title="detailDialogTitle"
      fullscreen
      append-to-body
    >
      <div class="detail-content">
        <div
          v-for="(value, key) in currentDetailData"
          :key="key"
          class="detail-row"
        >
          <span class="detail-label">{{ key }}:</span>
          <span class="detail-value">{{ value }}</span>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, nextTick, onMounted, onUnmounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import * as echarts from 'echarts';

const route = useRoute();
const router = useRouter();

const routePrefix = route.path.split('/')[1] || 'main';
const appId = sessionStorage.getItem('App-Id') || '';

const getListPath = (tableName) => {
  const prefix = appId ? `/${routePrefix}/${appId}` : '/main';
  return `${prefix}/dynamic/${tableName}/list`;
};

const getFormPath = (tableName) => {
  const prefix = appId ? `/${routePrefix}/${appId}` : '/main';
  return `${prefix}/dynamic/${tableName}/form`;
};

const goToPage = (path) => {
  const separator = path.includes('?') ? '&' : '?';
  router.push(`${path}${separator}noLayout=1`);
};

const quickEntries = [
  { name: '我的课程', icon: 'el-icon-reading', table: 'lc_kcfp' },
  { name: '我的培训', icon: 'el-icon-school', table: 'lc_pxbfp' },
  { name: '我的考试', icon: 'el-icon-document-checked', table: 'lc_kskcfp' },
  { name: '错题本', icon: 'el-icon-edit-outline', table: 'lc_ctgl' },
  { name: '学习笔记', icon: 'el-icon-notebook-2', table: 'lc_xxbj' },
  { name: '学习讨论', icon: 'el-icon-chat-dot-round', table: 'lc_xxtl' },
  { name: '课程申请', icon: 'el-icon-folder-add', table: 'lc_kcsq' },
  { name: '培训班申请', icon: 'el-icon-folder-add', table: 'lc_pxbsq' },
  { name: '考场申请', icon: 'el-icon-folder-add', table: 'lc_zxkskcsq' },
];

const indicatorCards = [
  { name: '我的课程数', value: 12, icon: 'el-icon-reading', table: 'lc_kcfp', bg: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)' },
  { name: '我的培训班数', value: 3, icon: 'el-icon-school', table: 'lc_pxbfp', bg: 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)' },
  { name: '待考试数', value: 2, icon: 'el-icon-document-checked', table: 'lc_kskcfp', bg: 'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)' },
  { name: '已获学分', value: 56, icon: 'el-icon-star-on', table: 'lc_pxb', bg: 'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)' },
];

const msgTab = ref('message');

const messageList = ref([
  { id: 1, title: '考试提醒：《在线学习考试系统操作培训》考试即将开始', summary: '请于2026-08-28 14:00准时参加考试', time: '2026-08-26 09:30', biz_type: 'exam', biz_data: { examId: 1 } },
  { id: 2, title: '课程分配提醒：《JavaScript高级程序设计》已分配给您', summary: '请尽快开始学习，截止日期2026-09-15', time: '2026-08-25 16:20', biz_type: 'course', biz_data: { courseId: 2 } },
  { id: 3, title: '培训班开班提醒：《2026年新员工入职培训班》开班通知', summary: '培训时间：2026-09-01至2026-09-05', time: '2026-08-24 10:00', biz_type: 'train', biz_data: { trainId: 3 } },
  { id: 4, title: '成绩发布提醒：您的《数据库原理》考试成绩已发布', summary: '成绩：92分，请查看答卷详情', time: '2026-08-23 11:45', biz_type: 'score', biz_data: { recordId: 4 } },
]);

const noticeList = ref([
  { id: 1, title: '关于2026年秋季网络课程开课的通知', urgency: '紧急', urgencyColor: '#f56c6c', dept: '教务处', date: '2026-08-25' },
  { id: 2, title: '关于举办在线考试系统操作培训的通知', urgency: '普通', urgencyColor: '#909399', dept: '信息中心', date: '2026-08-22' },
  { id: 3, title: '关于调整部分课程学习时间的公告', urgency: '重要', urgencyColor: '#e6a23c', dept: '继续教育学院', date: '2026-08-20' },
  { id: 4, title: '关于开展2026年员工培训需求调查的通知', urgency: '普通', urgencyColor: '#909399', dept: '人力资源部', date: '2026-08-18' },
]);

const businessTab = ref('course');
const businessTabs = [
  { key: 'course', label: '我的课程' },
  { key: 'training', label: '我的培训' },
  { key: 'exam', label: '我的考试' },
  { key: 'analysis', label: '统计分析' },
];

const courseList = ref([
  { id: 1, courseName: 'JavaScript高级程序设计', progress: 65, learnedDuration: '12小时30分', totalDuration: '20小时', lastStudyTime: '2026-08-25 14:20', status: '进行中' },
  { id: 2, courseName: '数据库原理与应用', progress: 100, learnedDuration: '16小时', totalDuration: '16小时', lastStudyTime: '2026-08-20 09:00', status: '已完成' },
  { id: 3, courseName: '网络安全基础', progress: 30, learnedDuration: '6小时', totalDuration: '20小时', lastStudyTime: '2026-08-26 08:00', status: '进行中' },
]);

const trainingList = ref([
  { id: 1, trainName: '2026年新员工入职培训班', progress: 80, startTime: '2026-08-01', endTime: '2026-08-30', assignType: '组织分配', status: '进行中' },
  { id: 2, trainName: '中层管理人员领导力提升班', progress: 100, startTime: '2026-06-01', endTime: '2026-07-30', assignType: '自主报名', status: '已完成' },
  { id: 3, trainName: '安全合规专项培训', progress: 40, startTime: '2026-08-15', endTime: '2026-09-15', assignType: '组织分配', status: '进行中' },
]);

const examList = ref([
  { id: 1, examName: '在线学习考试系统操作培训考试', startTime: '2026-08-28 14:00', endTime: '2026-08-28 16:00', status: '未开始', statusColor: '#909399', submitFlag: '否', score: '--' },
  { id: 2, examName: '数据库原理期末考试', startTime: '2026-08-20 09:00', endTime: '2026-08-20 11:00', status: '已结束', statusColor: '#67c23a', submitFlag: '是', score: 92 },
  { id: 3, examName: '网络安全知识测试', startTime: '2026-08-25 10:00', endTime: '2026-08-25 11:00', status: '进行中', statusColor: '#e6a23c', submitFlag: '否', score: '--' },
]);

const chartConfigs = [
  { id: 'chart1', title: '我的课程状态分布', type: 'bar', data: { categories: ['未开始', '进行中', '已完成'], values: [2, 7, 3] } },
  { id: 'chart2', title: '近12个月课程学习时长趋势', type: 'line', data: { categories: ['2025-09','2025-10','2025-11','2025-12','2026-01','2026-02','2026-03','2026-04','2026-05','2026-06','2026-07','2026-08'], values: [20,35,28,40,50,45,60,55,70,80,90,100] } },
  { id: 'chart3', title: '我的课程分类占比', type: 'pie', data: { categories: ['前端开发', '数据库', '网络安全', '管理'], values: [5,3,2,2] } },
  { id: 'chart4', title: '我的培训完成进度分布', type: 'bar', data: { categories: ['0-20%','20-40%','40-60%','60-80%','80-100%'], values: [0,1,1,1,0] } },
  { id: 'chart5', title: '近12个月培训完成数趋势', type: 'line', data: { categories: ['2025-09','2025-10','2025-11','2025-12','2026-01','2026-02','2026-03','2026-04','2026-05','2026-06','2026-07','2026-08'], values: [1,0,2,1,0,2,1,3,1,2,1,3] } },
  { id: 'chart6', title: '我的培训分类占比', type: 'pie', data: { categories: ['新员工培训', '管理培训', '安全合规'], values: [1,1,1] } },
  { id: 'chart7', title: '我的考试状态分布', type: 'bar', data: { categories: ['未开始', '进行中', '已结束', '缺考'], values: [1,1,2,0] } },
  { id: 'chart8', title: '近12个月考试成绩趋势', type: 'line', data: { categories: ['2025-09','2025-10','2025-11','2025-12','2026-01','2026-02','2026-03','2026-04','2026-05','2026-06','2026-07','2026-08'], values: [88,90,85,92,95,89,91,93,94,96,98,92] } },
  { id: 'chart9', title: '错题分类占比', type: 'pie', data: { categories: ['数据库', '前端', '网络安全'], values: [6,4,2] } },
  { id: 'chart10', title: '我的学习数据量概览', type: 'bar', data: { categories: ['课程数', '培训班数', '考试数', '错题数', '申请数'], values: [12,3,3,12,5] } },
];

const detailDialogVisible = ref(false);
const detailDialogTitle = ref('');
const currentDetailData = ref({});

const chartInstances = {};
let chartsInited = false;

const initCharts = () => {
  if (chartsInited) return;
  chartsInited = true;
  chartConfigs.forEach((config) => {
    const dom = document.getElementById(config.id);
    if (dom) {
      const chart = echarts.init(dom);
      chartInstances[config.id] = chart;
      let option = {};
      if (config.type === 'bar') {
        option = {
          title: { text: config.title, left: 'center', textStyle: { fontSize: 14 } },
          tooltip: { trigger: 'axis' },
          legend: { bottom: 0, data: [config.title] },
          grid: { left: '10%', right: '5%', bottom: '15%', top: '15%' },
          xAxis: { type: 'category', data: config.data.categories },
          yAxis: { type: 'value' },
          series: [{ name: config.title, type: 'bar', data: config.data.values, barWidth: '50%' }],
        };
      } else if (config.type === 'line') {
        option = {
          title: { text: config.title, left: 'center', textStyle: { fontSize: 14 } },
          tooltip: { trigger: 'axis' },
          legend: { bottom: 0 },
          grid: { left: '10%', right: '5%', bottom: '15%', top: '15%' },
          xAxis: { type: 'category', data: config.data.categories, axisLabel: { rotate: 30 } },
          yAxis: { type: 'value' },
          series: [{ name: config.title, type: 'line', smooth: true, data: config.data.values }],
        };
      } else if (config.type === 'pie') {
        option = {
          title: { text: config.title, left: 'center', textStyle: { fontSize: 14 } },
          tooltip: { trigger: 'item' },
          legend: { orient: 'vertical', left: 'left', top: 'middle' },
          series: [
            {
              name: config.title,
              type: 'pie',
              radius: ['40%', '70%'],
              avoidLabelOverlap: false,
              itemStyle: { borderRadius: 10, borderColor: '#fff', borderWidth: 2 },
              label: { show: true, formatter: '{b}: {c}' },
              data: config.data.categories.map((name, index) => ({ name, value: config.data.values[index] })),
            },
          ],
        };
      }
      chart.setOption(option);
    }
  });
};

watch(businessTab, (newVal) => {
  if (newVal === 'analysis') {
    nextTick(() => {
      initCharts();
      Object.values(chartInstances).forEach((chart) => {
        if (chart && !chart.isDisposed()) chart.resize();
      });
    });
  }
});

onMounted(() => {});

onUnmounted(() => {
  Object.values(chartInstances).forEach((chart) => {
    if (chart && !chart.isDisposed()) chart.dispose();
  });
});

const goToEntry = (entry) => {
  goToPage(getListPath(entry.table));
};

const goToIndicator = (card) => {
  goToPage(getListPath(card.table));
};

const goToMessage = (msg) => {
  let path = '';
  switch (msg.biz_type) {
    case 'exam':
      path = `${getFormPath('lc_kcgl')}?id=${msg.biz_data.examId}`;
      break;
    case 'course':
      path = `${getFormPath('lc_kc')}?id=${msg.biz_data.courseId}`;
      break;
    case 'train':
      path = `${getFormPath('lc_pxb')}?id=${msg.biz_data.trainId}`;
      break;
    case 'score':
      path = `${getFormPath('lc_djjl')}?id=${msg.biz_data.recordId}`;
      break;
    default:
      path = getListPath('sys_message');
  }
  goToPage(path);
};

const goToNotice = (notice) => {
  goToPage(`${getFormPath('lc_tzgg')}?id=${notice.id}`);
};

const showCourseDetail = (course) => {
  detailDialogTitle.value = '课程分配详情';
  currentDetailData.value = {
    课程名称: course.courseName,
    学习进度: course.progress + '%',
    已学时长: course.learnedDuration,
    课程时长: course.totalDuration,
    上次学习时间: course.lastStudyTime,
    完成状态: course.status,
  };
  detailDialogVisible.value = true;
};

const goToCourseDetail = (course) => {
  goToPage(`${getFormPath('lc_kc')}?id=${course.id}`);
};

const showTrainingDetail = (train) => {
  detailDialogTitle.value = '培训班分配详情';
  currentDetailData.value = {
    培训班名称: train.trainName,
    完成进度: train.progress + '%',
    培训开始时间: train.startTime,
    培训结束时间: train.endTime,
    分配方式: train.assignType,
    完成状态: train.status,
  };
  detailDialogVisible.value = true;
};

const goToTrainingDetail = (train) => {
  goToPage(`${getFormPath('lc_pxb')}?id=${train.id}`);
};

const showExamDetail = (exam) => {
  detailDialogTitle.value = '考场分配详情';
  currentDetailData.value = {
    考场名称: exam.examName,
    考试开始时间: exam.startTime,
    考试结束时间: exam.endTime,
    考试状态: exam.status,
    是否交卷: exam.submitFlag,
    考试成绩: exam.score,
  };
  detailDialogVisible.value = true;
};

const goToExamDetail = (exam) => {
  goToPage(`${getFormPath('lc_kcgl')}?id=${exam.id}`);
};
</script>

<style scoped>
.portal-container {
  width: 100%;
  max-width: 480px;
  margin: 0 auto;
  background-color: #f5f7fa;
  min-height: 100vh;
  padding-bottom: 20px;
  box-sizing: border-box;
}

.quick-entry-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  padding: 15px;
  background-color: #fff;
  margin-bottom: 10px;
}

.entry-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 10px 0;
  border-radius: 8px;
  background-color: #f8f9fb;
  cursor: pointer;
  transition: background-color 0.2s;
}

.entry-item:active {
  background-color: #e9ecef;
}

.entry-icon {
  font-size: 24px;
  color: #409eff;
  margin-bottom: 5px;
}

.entry-label {
  font-size: 12px;
  color: #333;
}

.indicator-cards {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  padding: 0 15px 15px;
  background-color: #fff;
  margin-bottom: 10px;
}

.indicator-card {
  width: calc(50% - 5px);
  height: 70px;
  border-radius: 8px;
  padding: 10px 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  cursor: pointer;
  color: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  transition: transform 0.2s;
}

.indicator-card:active {
  transform: scale(0.98);
}

.card-left {
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.card-value {
  font-size: 22px;
  font-weight: 700;
  line-height: 1;
}

.card-name {
  font-size: 12px;
  opacity: 0.9;
  margin-top: 4px;
}

.card-right {
  display: flex;
  align-items: center;
}

.card-icon {
  font-size: 28px;
  opacity: 0.8;
}

.section-block {
  background-color: #fff;
  margin-bottom: 10px;
  padding: 0 15px 15px;
  border-radius: 4px;
  overflow: hidden;
}

.section-header {
  display: flex;
  align-items: center;
  padding: 12px 0;
  background: linear-gradient(90deg, #f0f5ff 0%, #e6f7ff 100%);
  border-radius: 4px;
  margin-bottom: 10px;
}

.section-header i {
  font-size: 16px;
  color: #666;
  margin-right: 8px;
}

.section-title {
  font-size: 15px;
  font-weight: 600;
  color: #555;
  flex: 1;
}

.section-more {
  font-size: 13px;
  color: #999;
  cursor: pointer;
}

.tab-bar {
  display: flex;
  border-bottom: 1px solid #ebeef5;
  margin-bottom: 10px;
  overflow-x: auto;
  scrollbar-width: thin;
}

.tab-item {
  flex: 1;
  text-align: center;
  padding: 8px 0;
  font-size: 14px;
  color: #666;
  cursor: pointer;
  position: relative;
  white-space: nowrap;
  min-width: 60px;
}

.tab-item.active {
  color: #409eff;
  font-weight: 600;
}

.tab-item.active::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 20%;
  width: 60%;
  height: 2px;
  background-color: #409eff;
  border-radius: 1px;
}

.tab-content {
  min-height: 50px;
  scrollbar-width: thin;
}

.msg-item,
.notice-item {
  position: relative;
  padding: 10px 0;
  border-bottom: 1px solid #f0f0f0;
  cursor: pointer;
}

.msg-item:last-child,
.notice-item:last-child {
  border-bottom: none;
}

.msg-title,
.notice-title {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  margin-bottom: 4px;
}

.msg-sub,
.notice-sub {
  display: flex;
  align-items: center;
  font-size: 12px;
  color: #999;
}

.msg-summary {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.msg-time {
  margin-left: 10px;
  white-space: nowrap;
}

.urgency {
  margin-right: 8px;
  font-weight: 600;
}

.dept {
  margin-right: 8px;
}

.arrow-right {
  position: absolute;
  right: 0;
  top: 50%;
  transform: translateY(-50%);
  color: #c0c4cc;
}

.business-card {
  background-color: #f8f9fb;
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 10px;
  border: 1px solid #ebeef5;
  cursor: pointer;
}

.card-title {
  font-size: 15px;
  font-weight: 700;
  color: #333;
  margin-bottom: 8px;
}

.card-row {
  display: flex;
  align-items: center;
  font-size: 13px;
  color: #666;
  margin-bottom: 5px;
}

.label {
  width: 80px;
  flex-shrink: 0;
  color: #999;
}

.value {
  flex: 1;
}

.card-btn {
  margin-top: 8px;
  padding: 6px 12px;
  background-color: #409eff;
  color: #fff;
  border-radius: 4px;
  text-align: center;
  font-size: 13px;
  cursor: pointer;
  align-self: flex-end;
  width: auto;
}

.chart-card {
  width: 100%;
  height: 250px;
  margin-bottom: 15px;
  background-color: #fff;
  border-radius: 4px;
}

.detail-content {
  padding: 10px;
  overflow-y: auto;
  scrollbar-width: thin;
}

.detail-row {
  display: flex;
  margin-bottom: 10px;
  font-size: 14px;
}

.detail-label {
  width: 100px;
  color: #666;
  flex-shrink: 0;
}

.detail-value {
  flex: 1;
  color: #333;
  word-break: break-all;
}

.portal-container * {
  scrollbar-width: thin;
}
</style>