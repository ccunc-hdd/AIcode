<template>
  <title>学员课程学习工作门户 - 在线学习考试系统</title>
  <meta name="keywords" content="在线学习,课程学习,考试,学习门户,网络课程">
  <meta name="description" content="学员课程学习工作门户聚合课程任务查看、在线学习、学习进度跟踪、结业考试、学习统计分析等核心功能，按照学习业务流程划分课程学习、结业考试、统计分析三个阶段，学员无需在功能菜单树中跳转即可完成全部学习活动。">

  <div class="portal-container">
    <!-- 左侧阶段页签 -->
    <div class="left-panel">
      <div class="stage-card" :class="{ active: activeStage === 'study' }" @click="switchStage('study')">
        <i class="el-icon-reading"></i>
        <span>课程学习</span>
      </div>
      <div class="stage-card" :class="{ active: activeStage === 'exam' }" @click="switchStage('exam')">
        <i class="el-icon-edit-outline"></i>
        <span>结业考试</span>
      </div>
      <div class="stage-card" :class="{ active: activeStage === 'stats' }" @click="switchStage('stats')">
        <i class="el-icon-data-analysis"></i>
        <span>统计分析</span>
      </div>
    </div>

    <!-- 右侧内容区域 -->
    <div class="right-panel">
      <!-- 课程学习阶段 -->
      <div v-if="activeStage === 'study'" class="stage-content">
        <!-- LC_DYNAMIC_START: query_study_course -->
        <el-form :inline="true" :model="queryParams" class="query-form" data-lc-type="query" data-lc-desc="课程学习查询过滤">
          <el-form-item label="课程名称" prop="title">
            <el-input v-model="queryParams.title" placeholder="请输入课程名称" clearable style="width: 180px" />
          </el-form-item>
          <el-form-item label="课程类别" prop="category_id">
            <el-select v-model="queryParams.category_id" placeholder="请选择课程类别" clearable style="width: 160px">
              <el-option label="全部" value="" />
              <el-option v-for="item in courseCategoryOptions" :key="item.id" :label="item.label" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="完成状态" prop="finish_status">
            <el-select v-model="queryParams.finish_status" placeholder="请选择完成状态" clearable style="width: 160px">
              <el-option label="全部" value="" />
              <el-option v-for="item in finishStatusOptions" :key="item.id" :label="item.label" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="分配时间" prop="start_time">
            <el-date-picker v-model="queryParams.start_time" type="date" value-format="YYYY-MM-DD" placeholder="请选择分配时间" style="width: 160px" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="el-icon-search" @click="handleStudyQuery">查询</el-button>
            <el-button icon="el-icon-refresh" @click="handleStudyReset">重置</el-button>
            <el-button type="text" @click="openAdvanced">高级查询</el-button>
            <el-button icon="el-icon-refresh" @click="handleRefresh('study')">刷新</el-button>
            <el-button icon="el-icon-download" @click="handleExport">导出</el-button>
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->

        <!-- LC_DYNAMIC_START: list_study_course -->
        <div class="course-cards" data-lc-type="list" data-lc-table="lc_kcfp" data-lc-desc="课程学习课程分配卡片列表" v-loading="studyLoading">
          <el-card v-for="item in courseList" :key="item.assign_id" class="course-card" shadow="hover">
            <div class="card-content">
              <div class="card-main">
                <div class="course-title">
                  <el-link type="primary" @click="openCourseDetail(item)">{{ item.title }}</el-link>
                </div>
                <div class="course-meta">
                  <span>课程类别：{{ item.category_idName || '-' }}</span>
                  <span>分配时间：{{ item.start_time || '-' }}</span>
                  <span>学习截止：{{ item.end_time || '-' }}</span>
                </div>
                <div class="progress-wrap">
                  <span>学习进度：</span>
                  <el-progress :percentage="toNumber(item.learn_progress)" :status="toNumber(item.learn_progress) === 100 ? 'success' : ''" style="flex: 1" />
                </div>
              </div>
              <div class="card-actions">
                <el-button type="primary" size="small" @click="startLearning(item)">开始学习</el-button>
              </div>
            </div>
          </el-card>
          <el-empty v-if="courseList.length === 0 && !studyLoading" description="暂无课程分配" />
        </div>
        <!-- LC_DYNAMIC_END -->
      </div>

      <!-- 结业考试阶段 -->
      <div v-else-if="activeStage === 'exam'" class="stage-content">
        <!-- LC_DYNAMIC_START: query_exam_course -->
        <el-form :inline="true" :model="examQueryParams" class="query-form" data-lc-type="query" data-lc-desc="结业考试查询过滤">
          <el-form-item label="课程名称" prop="title">
            <el-input v-model="examQueryParams.title" placeholder="请输入课程名称" clearable style="width: 180px" />
          </el-form-item>
          <el-form-item label="课程类别" prop="category_id">
            <el-select v-model="examQueryParams.category_id" placeholder="请选择课程类别" clearable style="width: 160px">
              <el-option label="全部" value="" />
              <el-option v-for="item in courseCategoryOptions" :key="item.id" :label="item.label" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="分配时间" prop="start_time">
            <el-date-picker v-model="examQueryParams.start_time" type="date" value-format="YYYY-MM-DD" placeholder="请选择分配时间" style="width: 160px" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="el-icon-search" @click="handleExamQuery">查询</el-button>
            <el-button icon="el-icon-refresh" @click="handleExamReset">重置</el-button>
            <el-button type="text" @click="openAdvanced">高级查询</el-button>
            <el-button icon="el-icon-refresh" @click="handleRefresh('exam')">刷新</el-button>
            <el-button icon="el-icon-download" @click="handleExport">导出</el-button>
          </el-form-item>
        </el-form>
        <!-- LC_DYNAMIC_END -->

        <!-- LC_DYNAMIC_START: list_exam_course -->
        <div class="course-cards" data-lc-type="list" data-lc-table="lc_kcfp" data-lc-desc="结业考试可考试课程卡片列表" v-loading="examLoading">
          <el-card v-for="item in examList" :key="item.assign_id" class="course-card" shadow="hover">
            <div class="card-content">
              <div class="card-main">
                <div class="course-title">
                  <el-link type="primary" @click="openCourseDetail(item)">{{ item.title }}</el-link>
                </div>
                <div class="course-meta">
                  <span>课程类别：{{ item.category_idName || '-' }}</span>
                  <span>分配时间：{{ item.start_time || '-' }}</span>
                  <span>学习截止：{{ item.end_time || '-' }}</span>
                </div>
                <div class="progress-wrap">
                  <span>学习进度：</span>
                  <el-progress :percentage="toNumber(item.learn_progress)" :status="toNumber(item.learn_progress) === 100 ? 'success' : ''" style="flex: 1" />
                </div>
              </div>
              <div class="card-actions">
                <el-button v-if="isFinished(item)" type="primary" size="small" @click="startExam(item)">开始考试</el-button>
                <el-tooltip v-else content="请先完成课程学习" placement="top">
                  <span><el-button type="primary" size="small" disabled>开始考试</el-button></span>
                </el-tooltip>
              </div>
            </div>
          </el-card>
          <el-empty v-if="examList.length === 0 && !examLoading" description="暂无课程分配" />
        </div>
        <!-- LC_DYNAMIC_END -->
      </div>

      <!-- 统计分析阶段 -->
      <div v-else-if="activeStage === 'stats'" class="stage-content">
        <!-- LC_DYNAMIC_START: metrics_study_stats -->
        <div class="stats-cards" data-lc-type="metrics" data-lc-desc="学习统计指标卡片" v-loading="statsLoading">
          <div class="stat-card" v-for="stat in statCards" :key="stat.key">
            <div class="stat-icon" :style="{ background: stat.color }"><i :class="stat.icon"></i></div>
            <div class="stat-info">
              <div class="stat-value">{{ stat.value }}</div>
              <div class="stat-label">{{ stat.label }}</div>
              <div class="stat-desc">{{ stat.desc }}</div>
            </div>
          </div>
        </div>
        <!-- LC_DYNAMIC_END -->

        <!-- LC_DYNAMIC_START: list_chart_nav -->
        <div class="chart-nav" data-lc-type="list" data-lc-desc="统计图表导航入口">
          <el-card v-for="nav in chartNavs" :key="nav.key" class="nav-card" shadow="hover">
            <div class="nav-icon"><i :class="nav.icon"></i></div>
            <div class="nav-title">{{ nav.title }}</div>
            <div class="nav-desc">{{ nav.desc }}</div>
          </el-card>
        </div>
        <!-- LC_DYNAMIC_END -->
      </div>
    </div>

    <!-- 高级查询抽屉 -->
    <el-drawer v-model="advancedDrawerVisible" title="高级查询" size="400px" @close="handleAdvancedClose">
      <!-- LC_DYNAMIC_START: query_study_advanced -->
      <el-form :model="advancedParams" label-width="90px" data-lc-type="query" data-lc-desc="高级查询条件">
        <el-form-item label="课程类别" prop="category_id">
          <el-select v-model="advancedParams.category_id" placeholder="请选择课程类别" clearable style="width: 100%">
            <el-option label="全部" value="" />
            <el-option v-for="item in courseCategoryOptions" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="课程时长" prop="course_duration">
          <el-input-number v-model="advancedParams.course_duration" :min="0" placeholder="请输入课程时长" style="width: 100%" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleAdvancedQuery">查询</el-button>
          <el-button @click="handleAdvancedReset">重置</el-button>
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import request from '@/utils/request';

const router = useRouter();
const currentUserId = ref('');

// 完成状态「已完成」节点ID（sys_category_tree，category_type=lc_kcfp_category_id）
const FINISHED_STATUS_ID = '347964853580861440';

// 阶段切换
const activeStage = ref('study');
const switchStage = (stage) => {
  activeStage.value = stage;
};

// 字典选项
const courseCategoryOptions = ref([]); // 课程类别 lc_kc_category_id
const finishStatusOptions = ref([]);   // 完成状态 lc_kcfp_category_id

// 课程学习查询参数
const queryParams = reactive({
  title: '',
  category_id: '',    // 课程类别 (lc_kc)
  finish_status: '',  // 完成状态 (lc_kcfp)
  start_time: '',     // 分配时间 (lc_kcfp)
  course_duration: null
});

// 高级查询参数
const advancedParams = reactive({
  category_id: '', // 课程类别 (lc_kc)
  course_duration: null
});
const advancedDrawerVisible = ref(false);

// 结业考试查询参数
const examQueryParams = reactive({
  title: '',
  category_id: '', // 课程类别 (lc_kc)
  start_time: ''   // 分配时间 (lc_kcfp)
});

// 课程分配数据 (lc_kcfp 关联 lc_kc)
const courseList = ref([]);
const studyLoading = ref(false);

// 结业考试可考试课程分配数据 (lc_kcfp 关联 lc_kc)
const examList = ref([]);
const examLoading = ref(false);

// 统计指标
const statCards = ref([]);
const statsLoading = ref(false);

// 图表导航（静态入口）
const chartNavs = [
  { key: 'trend', title: '学习趋势图', desc: '按周/月查看学习趋势', icon: 'el-icon-trend-charts' },
  { key: 'pie', title: '课程完成分布饼图', desc: '查看课程完成状态分布', icon: 'el-icon-pie-chart' },
  { key: 'heatmap', title: '学习时段热力图', desc: '查看学习时段分布', icon: 'el-icon-s-data' },
];

// 工具函数
const toNumber = (v) => {
  const n = Number(v);
  return isNaN(n) ? 0 : n;
};
const isFinished = (item) => String(item.finish_status) === FINISHED_STATUS_ID || toNumber(item.learn_progress) >= 100;

// 子应用路由前缀
const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id');
  if (appId && !path.startsWith('/app/')) return `/app/${appId}${path}`;
  return path;
};

// 加载当前登录用户
const loadUser = async () => {
  try {
    const res = await request({ url: '/getInfo', method: 'get' });
    const user = res?.user || {};
    currentUserId.value = user.id || '';
  } catch (e) {
    currentUserId.value = '';
  }
};

// 加载字典选项
const loadOptions = async (categoryType, target) => {
  try {
    const res = await request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType } });
    if (res.code === 200) {
      target.value = (res.data?.[0]?.children) ? res.data[0].children : (res.data || []);
    }
  } catch (e) {
    // 选项加载失败时保持空数组
  }
};

// 加载课程学习列表
const loadCourseList = async () => {
  studyLoading.value = true;
  try {
    const res = await request({
      url: '/api/lc/data-service/xykcxxgzmh_course_list',
      method: 'post',
      data: {
        user_id: currentUserId.value,
        title: queryParams.title,
        category_id: queryParams.category_id,
        finish_status: queryParams.finish_status,
        start_time: queryParams.start_time,
        course_duration: queryParams.course_duration
      }
    });
    if (res.code === 200) {
      courseList.value = Array.isArray(res.data) ? res.data : (res.data?.rows || []);
    } else {
      courseList.value = [];
    }
  } catch (e) {
    courseList.value = [];
  } finally {
    studyLoading.value = false;
  }
};

// 加载结业考试列表
const loadExamList = async () => {
  examLoading.value = true;
  try {
    const res = await request({
      url: '/api/lc/data-service/xykcxxgzmh_exam_list',
      method: 'post',
      data: {
        user_id: currentUserId.value,
        title: examQueryParams.title,
        category_id: examQueryParams.category_id,
        start_time: examQueryParams.start_time
      }
    });
    if (res.code === 200) {
      examList.value = Array.isArray(res.data) ? res.data : (res.data?.rows || []);
    } else {
      examList.value = [];
    }
  } catch (e) {
    examList.value = [];
  } finally {
    examLoading.value = false;
  }
};

// 加载统计指标
const loadStats = async () => {
  statsLoading.value = true;
  try {
    const res = await request({
      url: '/api/lc/data-service/xykcxxgzmh_stats',
      method: 'post',
      data: { userId: currentUserId.value }
    });
    if (res.code === 200) {
      const stats = (Array.isArray(res.data) ? res.data[0] : res.data) || {};
      statCards.value = [
        { key: 'completedCourses', label: '累计完成课程数', value: stats.completed_count ?? 0, desc: '已完成学习的课程数', icon: 'el-icon-success', color: '#409eff' },
        { key: 'totalDuration', label: '总学习时长', value: (stats.total_duration ?? 0) + ' 小时', desc: '累计已学时长', icon: 'el-icon-time', color: '#67c23a' },
        { key: 'avgProgress', label: '平均完成率', value: Math.round(toNumber(stats.avg_progress)) + '%', desc: '所有课程平均学习进度', icon: 'el-icon-data-line', color: '#e6a23c' },
      ];
    }
  } catch (e) {
    // 指标加载失败时保持空
  } finally {
    statsLoading.value = false;
  }
};

// 查询/重置/刷新/导出
const handleStudyQuery = () => {
  loadCourseList();
};
const handleStudyReset = () => {
  queryParams.title = '';
  queryParams.category_id = '';
  queryParams.finish_status = '';
  queryParams.start_time = '';
  queryParams.course_duration = null;
  loadCourseList();
};
const handleExamQuery = () => {
  loadExamList();
};
const handleExamReset = () => {
  examQueryParams.title = '';
  examQueryParams.category_id = '';
  examQueryParams.start_time = '';
  loadExamList();
};
const handleRefresh = (type) => {
  if (type === 'study') {
    loadCourseList();
  } else if (type === 'exam') {
    loadExamList();
  }
};
const handleExport = () => {
  window.open('/lowCode/data/lc_kcfp/export', '_blank');
  ElMessage.success('导出任务已创建，请稍候');
};

// 高级查询
const openAdvanced = () => {
  advancedDrawerVisible.value = true;
};
const handleAdvancedClose = () => {};
const handleAdvancedQuery = () => {
  if (advancedParams.category_id) {
    queryParams.category_id = advancedParams.category_id;
  }
  queryParams.course_duration = advancedParams.course_duration;
  advancedDrawerVisible.value = false;
  loadCourseList();
};
const handleAdvancedReset = () => {
  advancedParams.category_id = '';
  advancedParams.course_duration = null;
  advancedDrawerVisible.value = false;
};

// 链接跳转
const openCourseDetail = (item) => {
  router.push(getRoutePath('/dynamic/lc_kc/kcglxqy_6926_1?id=' + item.course_id + '&mode=view'));
};
const startLearning = (item) => {
  router.push(getRoutePath('/dynamic/347962374252269568/xyzxxxym_1847_0?assignId=' + item.assign_id + '&courseId=' + item.course_id + '&userId=' + currentUserId.value));
};
const startExam = (item) => {
  // 考场信息归属考试管理子系统，本页面数据服务不跨子系统引用，跳转降级为提示
  ElMessage.info('请前往考试系统参加「' + item.title + '」的结业考试');
};

onMounted(async () => {
  await loadUser();
  await Promise.all([
    loadOptions('lc_kc_category_id', courseCategoryOptions),
    loadOptions('lc_kcfp_category_id', finishStatusOptions)
  ]);
  loadCourseList();
  loadExamList();
  loadStats();
});
</script>

<style scoped>
.portal-container {
  display: flex;
  height: 100%;
  min-height: 600px;
  padding: 16px;
  box-sizing: border-box;
  background: #f5f7fa;
  overflow: hidden;
}

.left-panel {
  width: 25%;
  min-width: 180px;
  padding-right: 16px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.stage-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 16px 20px;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  cursor: pointer;
  transition: all 0.3s;
  font-size: 16px;
  font-weight: 500;
  color: #333;
  border: 1px solid #ebeef5;
  margin: 8px 0;
}

.stage-card i {
  font-size: 22px;
  color: #909399;
  transition: color 0.3s;
}

.stage-card:hover {
  border-color: #409eff;
  box-shadow: 0 4px 16px rgba(64, 158, 255, 0.2);
}

.stage-card.active {
  background: linear-gradient(135deg, #e8f4ff 0%, #d0e8ff 100%);
  border-color: #409eff;
  color: #409eff;
  box-shadow: 0 4px 16px rgba(64, 158, 255, 0.25);
}

.stage-card.active i {
  color: #409eff;
}

.right-panel {
  flex: 1;
  background: #ffffff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  overflow-y: auto;
  scrollbar-width: thin;
}

.stage-content {
  min-height: 100%;
}

.query-form {
  margin-bottom: 20px;
  padding: 12px;
  background: #fafafa;
  border-radius: 6px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
}

.query-form .el-form-item {
  margin-bottom: 8px;
  margin-right: 12px;
}

.course-cards {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.course-card {
  border-radius: 8px;
  transition: all 0.3s;
}

.course-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.1);
}

.card-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
}

.card-main {
  flex: 1;
}

.course-title {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 10px;
}

.course-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  color: #606266;
  font-size: 14px;
  margin-bottom: 10px;
}

.progress-wrap {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.card-actions {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}

/* 统计分析 */
.stats-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 16px;
  margin-bottom: 24px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px;
  border-radius: 8px;
  background: #ffffff;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.06);
  cursor: pointer;
  transition: transform 0.3s;
}

.stat-card:hover {
  transform: translateY(-3px);
}

.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  font-size: 22px;
  flex-shrink: 0;
}

.stat-info {
  flex: 1;
}

.stat-value {
  font-size: 24px;
  font-weight: 700;
  color: #303133;
}

.stat-label {
  font-size: 14px;
  color: #606266;
  margin: 4px 0;
}

.stat-desc {
  font-size: 12px;
  color: #909399;
}

.chart-nav {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 16px;
}

.nav-card {
  text-align: center;
  border-radius: 8px;
  cursor: pointer;
}

.nav-icon {
  font-size: 32px;
  color: #409eff;
  margin-bottom: 10px;
}

.nav-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 6px;
}

.nav-desc {
  font-size: 13px;
  color: #909399;
}
</style>
