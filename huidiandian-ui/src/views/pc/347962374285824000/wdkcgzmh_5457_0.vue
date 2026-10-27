<template>
  <title>学员考场工作门户 - 在线学习考试系统</title>
  <meta name="keywords" content="在线考试,考场门户,学员考试,考场分配,在线学习">
  <meta name="description" content="学员考场工作门户，展示当前学员的考场分配记录，支持待考试、考试中、已结束等状态筛选，提供考场查询、进入考场及统计分析功能。">

  <div class="exam-portal-wrapper">
    <!-- 左侧工作阶段页签区 -->
    <aside class="portal-left">
      <!-- LC_DYNAMIC_START: metrics_tabCounts -->
      <div class="stage-tabs" data-lc-type="metrics" data-lc-desc="工作阶段页签及数量统计">
        <div
          v-for="tab in tabs"
          :key="tab.key"
          class="stage-tab-card"
          :class="{ active: activeTab === tab.key }"
          @click="handleTabChange(tab.key)"
        >
          <span class="tab-name">{{ tab.label }}</span>
          <el-badge :value="tab.count" :max="99" class="tab-badge" />
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->
    </aside>

    <!-- 右侧主内容区 -->
    <main class="portal-right">
      <!-- 查询条件区域 -->
      <!-- LC_DYNAMIC_START: query_examPortal -->
      <div class="query-area" data-lc-type="query" data-lc-desc="考场门户基础查询过滤">
        <el-form :inline="true" :model="queryParams.lc_kcgl" class="query-form">
          <el-form-item prop="title">
            <el-input
              v-model="queryParams.lc_kcgl.title"
              placeholder="请输入考场名称"
              clearable
              @keyup.enter="handleQuery"
            />
          </el-form-item>
          <el-form-item prop="category_id">
            <el-select
              v-model="queryParams.lc_kcgl.category_id"
              placeholder="请选择考试类型"
              clearable
              style="width: 180px"
            >
              <el-option label="全部" value="" />
              <el-option label="正式考试" value="正式考试" />
              <el-option label="模拟考试" value="模拟考试" />
              <el-option label="练习模式" value="练习模式" />
              <el-option label="竞赛模式" value="竞赛模式" />
            </el-select>
          </el-form-item>
          <el-form-item prop="kssj">
            <el-date-picker
              v-model="queryParams.lc_kcgl.kssj"
              type="datetime"
              placeholder="请输入开始时间"
              value-format="YYYY-MM-DD HH:mm:ss"
              style="width: 190px"
            />
          </el-form-item>
          <el-form-item prop="jssj">
            <el-date-picker
              v-model="queryParams.lc_kcgl.jssj"
              type="datetime"
              placeholder="请输入结束时间"
              value-format="YYYY-MM-DD HH:mm:ss"
              style="width: 190px"
            />
          </el-form-item>
        </el-form>
      </div>
      <!-- LC_DYNAMIC_END -->

      <!-- 操作按钮区域 -->
      <div class="button-area">
        <el-button type="primary" icon="el-icon-search" @click="handleQuery">查询</el-button>
        <el-button icon="el-icon-refresh" @click="handleReset">重置</el-button>
        <el-button icon="el-icon-setting" @click="drawerVisible = true">高级查询</el-button>
        <el-button type="success" icon="el-icon-download" @click="handleExport">导出</el-button>
      </div>

      <!-- 内容区：列表或图表 -->
      <div class="content-area" v-loading="loading">
        <!-- 统计分析图表 -->
        <div v-if="activeTab === 'statistics'" class="chart-container">
          <!-- LC_DYNAMIC_START: chart_examStatus -->
          <div
            ref="chartRef"
            class="exam-status-chart"
            data-lc-type="chart"
            data-lc-desc="各状态考场数量统计图表"
            style="width: 100%; height: 480px"
          ></div>
          <!-- LC_DYNAMIC_END -->
        </div>

        <!-- 卡片列表 -->
        <div v-else class="list-container">
          <!-- LC_DYNAMIC_START: list_examAllocation -->
          <div class="exam-card-list" data-lc-type="list" data-lc-desc="当前学员考场分配记录卡片列表">
            <el-empty v-if="filteredList.length === 0" description="暂无考场数据" />
            <div v-for="item in pagedList" :key="item.id" class="exam-card">
              <div class="card-row card-row-1">
                <div class="room-name-wrapper">
                  <el-link type="primary" @click="handleRoomDetail(item)">{{ item.roomInfo.title }}</el-link>
                </div>
                <el-tag :type="getStatusTagType(item)" size="small">{{ getStatusText(item) }}</el-tag>
              </div>
              <div class="card-row card-row-2">
                <span class="info-item">
                  <i class="el-icon-time"></i>
                  开始：{{ getStartTime(item) }}
                </span>
                <span class="info-item">
                  <i class="el-icon-time"></i>
                  结束：{{ getEndTime(item) }}
                </span>
                <span class="info-item">
                  <i class="el-icon-collection-tag"></i>
                  类型：{{ getExamTypeText(item.roomInfo.category_id) }}
                </span>
              </div>
              <div class="card-row card-row-3">
                <div class="score-info">
                  <template v-if="item.answerInfo">
                    <span>得分：{{ item.answerInfo.dqfz }}</span>
                    <el-tag :type="item.answerInfo.sfjg === 1 ? 'success' : 'danger'" size="mini">
                      {{ item.answerInfo.sfjg === 1 ? '及格' : '不及格' }}
                    </el-tag>
                    <el-link type="primary" class="score-link" @click="handleAnswerDetail(item)">答卷详情</el-link>
                  </template>
                  <template v-else>
                    <span class="not-attended">未参加</span>
                  </template>
                </div>
              </div>
              <div class="card-row card-row-4">
                <el-button
                  :type="canEnter(item) ? 'primary' : 'info'"
                  :disabled="!canEnter(item)"
                  size="small"
                  @click="canEnter(item) && handleEnterExam(item)"
                >
                  进入考场
                </el-button>
              </div>
            </div>
          </div>
          <!-- LC_DYNAMIC_END -->

          <!-- 分页 -->
          <el-pagination
            v-if="filteredList.length > pageSize"
            class="pagination"
            layout="prev, pager, next"
            :total="filteredList.length"
            :page-size="pageSize"
            :current-page="currentPage"
            @current-change="handlePageChange"
          />
        </div>
      </div>
    </main>

    <!-- 高级查询抽屉 -->
    <!-- LC_DYNAMIC_START: query_advancedExam -->
    <el-drawer
      v-model="drawerVisible"
      title="高级查询"
      size="380px"
      destroy-on-close
      @closed="handleDrawerClosed"
      data-lc-type="query"
      data-lc-desc="考场门户高级查询条件"
    >
      <div class="advanced-query-form">
        <el-form :model="queryParams" label-width="100px" label-position="left">
          <el-form-item label="考场名称" prop="lc_kcgl.title">
            <el-input v-model="queryParams.lc_kcgl.title" placeholder="请输入考场名称" clearable />
          </el-form-item>
          <el-form-item label="考场编号" prop="lc_kcgl.kcbh">
            <el-input v-model="queryParams.lc_kcgl.kcbh" placeholder="请输入考场编号" clearable />
          </el-form-item>
          <el-form-item label="考试类型" prop="lc_kcgl.category_id">
            <el-select v-model="queryParams.lc_kcgl.category_id" placeholder="请选择考试类型" clearable style="width:100%">
              <el-option label="全部" value="" />
              <el-option label="正式考试" value="正式考试" />
              <el-option label="模拟考试" value="模拟考试" />
              <el-option label="练习模式" value="练习模式" />
              <el-option label="竞赛模式" value="竞赛模式" />
            </el-select>
          </el-form-item>
          <el-form-item label="开始时间" prop="lc_kcgl.kssj">
            <el-date-picker
              v-model="queryParams.lc_kcgl.kssj"
              type="datetime"
              placeholder="请输入开始时间"
              value-format="YYYY-MM-DD HH:mm:ss"
              style="width:100%"
            />
          </el-form-item>
          <el-form-item label="结束时间" prop="lc_kcgl.jssj">
            <el-date-picker
              v-model="queryParams.lc_kcgl.jssj"
              type="datetime"
              placeholder="请输入结束时间"
              value-format="YYYY-MM-DD HH:mm:ss"
              style="width:100%"
            />
          </el-form-item>
          <el-form-item label="考试状态" prop="lc_kskcfp.category_id">
            <el-select v-model="queryParams.lc_kskcfp.category_id" placeholder="请选择考试状态" clearable style="width:100%">
              <el-option label="全部" value="" />
              <el-option label="待考试" value="1" />
              <el-option label="考试中" value="2" />
              <el-option label="已结束" value="3" />
              <el-option label="已交卷" value="4" />
              <el-option label="缺考" value="5" />
            </el-select>
          </el-form-item>
          <el-form-item label="分配方式" prop="lc_kskcfp.assign_type">
            <el-select v-model="queryParams.lc_kskcfp.assign_type" placeholder="请选择分配方式" clearable style="width:100%">
              <el-option label="全部" value="" />
              <el-option label="人工分配" value="347988124930019328" />
              <el-option label="学员申请" value="347988124938407936" />
              <el-option label="其他" value="347988124946796544" />
            </el-select>
          </el-form-item>
          <el-form-item label="是否交卷" prop="lc_kskcfp.submit_flag">
            <el-select v-model="queryParams.lc_kskcfp.submit_flag" placeholder="请选择是否交卷" clearable style="width:100%">
              <el-option label="全部" value="" />
              <el-option label="否" :value="0" />
              <el-option label="是" :value="1" />
            </el-select>
          </el-form-item>
          <el-form-item label="是否缺考" prop="lc_kskcfp.absent_flag">
            <el-select v-model="queryParams.lc_kskcfp.absent_flag" placeholder="请选择是否缺考" clearable style="width:100%">
              <el-option label="全部" value="" />
              <el-option label="否" :value="0" />
              <el-option label="是" :value="1" />
            </el-select>
          </el-form-item>
        </el-form>
      </div>
    </el-drawer>
    <!-- LC_DYNAMIC_END -->
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick, onUnmounted, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import * as echarts from 'echarts';
import { ElMessage } from 'element-plus';
import request from '@/utils/request';

const route = useRoute();
const router = useRouter();

// 当前用户信息
const currentUser = ref({});

// 当前时间
const currentTime = new Date();

// 工作阶段页签
const tabs = ref([
  { key: 'pending', label: '待考试', count: 0 },
  { key: 'ongoing', label: '考试中', count: 0 },
  { key: 'finished', label: '已结束', count: 0 },
  { key: 'all', label: '全部考场', count: 0 },
  { key: 'statistics', label: '统计分析', count: 0 }
]);
const activeTab = ref('pending');

// 查询参数
const queryParams = reactive({
  lc_kcgl: {
    title: '',
    category_id: '',
    kcbh: '',
    kssj: '',
    jssj: ''
  },
  lc_kskcfp: {
    category_id: '',
    assign_type: '',
    submit_flag: '',
    absent_flag: ''
  }
});

// 抽屉
const drawerVisible = ref(false);

// 分页
const currentPage = ref(1);
const pageSize = 10;

// 图表容器
const chartRef = ref(null);
let chartInstance = null;

// 考场分配列表（数据服务动态返回）
const examList = ref([]);
const loading = ref(false);

// 子应用前缀
const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id');
  if (appId && !path.startsWith('/app/')) return `/app/${appId}${path}`;
  return path;
};

// 加载当前学员考场分配列表
const loadList = async () => {
  loading.value = true;
  try {
    const userId = currentUser.value.id;
    const res = await request({
      url: '/api/lc/data-service/wdkcgzmh_exam_list',
      method: 'post',
      data: { userId: userId == null ? '' : String(userId) }
    });
    if (res.code === 200) {
      const rows = Array.isArray(res.data) ? res.data : (res.data?.rows || []);
      examList.value = rows.map((r) => ({
        id: r.id,
        room_id: r.room_id,
        course_id: r.course_id,
        class_id: r.class_id,
        start_time: r.start_time,
        end_time: r.end_time,
        assign_type: r.assign_type,
        score: r.score,
        submit_flag: Number(r.submit_flag ?? 0),
        absent_flag: Number(r.absent_flag ?? 0),
        submit_time: r.submit_time,
        title: r.student_id,
        category_id: r.alloc_category_id,
        roomInfo: {
          id: r.room_id,
          title: r.room_title,
          kcbh: r.room_kcbh,
          category_id: r.room_category_id,
          kssj: r.room_kssj,
          jssj: r.room_jssj,
          sfqy: Number(r.room_sfqy ?? 0),
          kssc: r.room_kssc,
          zgfz: r.room_zgfz,
          jgfz: r.room_jgfz,
          cjcs: Number(r.room_cjcs ?? 0)
        },
        answerInfo: r.answer_id
          ? {
              id: r.answer_id,
              paperId: r.answer_paper_id,
              dqfz: r.answer_score,
              sfjg: Number(r.answer_pass ?? 0),
              jjsj: r.answer_submit_time,
              category_id: r.answer_status
            }
          : null
      }));
    } else {
      examList.value = [];
    }
  } catch (err) {
    examList.value = [];
    ElMessage.error(err.message || '加载考场数据失败');
  } finally {
    loading.value = false;
  }
};

// 计算各状态数量
const statusCounts = computed(() => {
  const counts = { pending: 0, ongoing: 0, finished: 0, all: 0, submitted: 0, absent: 0 };
  examList.value.forEach(item => {
    counts.all++;
    if (item.absent_flag === 1) {
      counts.absent++;
    } else if (item.submit_flag === 1) {
      counts.submitted++;
    } else {
      const start = new Date(getStartTime(item));
      const end = new Date(getEndTime(item));
      if (currentTime < start) counts.pending++;
      else if (currentTime >= start && currentTime <= end) counts.ongoing++;
      else counts.finished++;
    }
  });
  return counts;
});

// 更新 tabs 数量
const updateTabCounts = () => {
  tabs.value[0].count = statusCounts.value.pending;
  tabs.value[1].count = statusCounts.value.ongoing;
  tabs.value[2].count = statusCounts.value.finished;
  tabs.value[3].count = statusCounts.value.all;
  tabs.value[4].count = 0; // 统计页签不显示数量
};

// 过滤后的列表
const filteredList = computed(() => {
  let list = examList.value;

  // 状态过滤
  if (activeTab.value === 'pending') {
    list = list.filter(item => {
      if (item.absent_flag === 1 || item.submit_flag === 1) return false;
      const start = new Date(getStartTime(item));
      return currentTime < start;
    });
  } else if (activeTab.value === 'ongoing') {
    list = list.filter(item => {
      if (item.absent_flag === 1 || item.submit_flag === 1) return false;
      const start = new Date(getStartTime(item));
      const end = new Date(getEndTime(item));
      return currentTime >= start && currentTime <= end;
    });
  } else if (activeTab.value === 'finished') {
    list = list.filter(item => {
      if (item.absent_flag === 1 || item.submit_flag === 1) return true;
      const end = new Date(getEndTime(item));
      return currentTime > end;
    });
  } else if (activeTab.value === 'all') {
    // 不过滤
  }

  // 查询条件过滤
  const q = queryParams.lc_kcgl;
  const a = queryParams.lc_kskcfp;
  list = list.filter(item => {
    // 考场名称
    if (q.title && !item.roomInfo.title.includes(q.title)) return false;
    // 考试类型（存中文，字符串比较）
    if (q.category_id && item.roomInfo.category_id !== q.category_id) return false;
    // 考场编号
    if (q.kcbh && !item.roomInfo.kcbh.includes(q.kcbh)) return false;
    // 开始时间（考场开始时间 >= 查询开始时间）
    if (q.kssj && new Date(item.roomInfo.kssj) < new Date(q.kssj)) return false;
    // 结束时间（考场结束时间 <= 查询结束时间）
    if (q.jssj && new Date(item.roomInfo.jssj) > new Date(q.jssj)) return false;
    // 考试状态（派生状态）
    if (a.category_id) {
      const status = getStatusText(item);
      if (a.category_id === 1 && status !== '待考试') return false;
      if (a.category_id === 2 && status !== '考试中') return false;
      if (a.category_id === 3 && status !== '已结束') return false;
      if (a.category_id === 4 && status !== '已交卷') return false;
      if (a.category_id === 5 && status !== '缺考') return false;
    }
    // 分配方式（字典雪花ID，字符串比较）
    if (a.assign_type !== '' && a.assign_type !== undefined && item.assign_type !== a.assign_type) return false;
    // 是否交卷
    if (a.submit_flag !== '' && a.submit_flag !== undefined && item.submit_flag !== Number(a.submit_flag)) return false;
    // 是否缺考
    if (a.absent_flag !== '' && a.absent_flag !== undefined && item.absent_flag !== Number(a.absent_flag)) return false;
    return true;
  });

  return list;
});

// 分页后的列表
const pagedList = computed(() => {
  const start = (currentPage.value - 1) * pageSize;
  const end = start + pageSize;
  return filteredList.value.slice(start, end);
});

// 获取考场开始时间（优先分配时间，否则考场时间）
const getStartTime = (item) => {
  return item.start_time || item.roomInfo.kssj;
};

// 获取考场结束时间（优先分配时间，否则考场时间）
const getEndTime = (item) => {
  return item.end_time || item.roomInfo.jssj;
};

// 获取考试类型文本（lc_kcgl.category_id 存中文，直接展示）
const getExamTypeText = (categoryId) => {
  return categoryId || '';
};

// 获取状态文本
const getStatusText = (item) => {
  if (item.absent_flag === 1) return '缺考';
  if (item.submit_flag === 1) return '已交卷';
  const start = new Date(getStartTime(item));
  const end = new Date(getEndTime(item));
  if (currentTime < start) return '待考试';
  if (currentTime >= start && currentTime <= end) return '考试中';
  return '已结束';
};

// 获取状态标签类型
const getStatusTagType = (item) => {
  const status = getStatusText(item);
  switch (status) {
    case '待考试': return 'warning';
    case '考试中': return 'primary';
    case '已结束': return 'info';
    case '已交卷': return 'success';
    case '缺考': return 'danger';
    default: return 'info';
  }
};

// 判断是否可以进入考场
const canEnter = (item) => {
  const start = new Date(getStartTime(item));
  const end = new Date(getEndTime(item));
  const timeValid = currentTime >= start && currentTime <= end;
  const roomEnabled = item.roomInfo.sfqy === 1;
  const notAbsent = item.absent_flag === 0;
  const notSubmitted = item.submit_flag === 0;
  const referenceLimit = item.roomInfo.cjcs;
  // 参考次数限制（已参考次数以是否存在答卷记录近似）
  let referenceValid = true;
  if (referenceLimit > 0) {
    const usedCount = item.answerInfo ? 1 : 0;
    referenceValid = usedCount < referenceLimit;
  }
  return timeValid && roomEnabled && notAbsent && notSubmitted && referenceValid;
};

// 页签切换
const handleTabChange = (key) => {
  activeTab.value = key;
  currentPage.value = 1;
  if (key === 'statistics') {
    nextTick(() => {
      initChart();
    });
  }
};

// 查询
const handleQuery = () => {
  currentPage.value = 1;
  ElMessage.success('查询完成');
};

// 重置
const handleReset = () => {
  queryParams.lc_kcgl.title = '';
  queryParams.lc_kcgl.category_id = '';
  queryParams.lc_kcgl.kcbh = '';
  queryParams.lc_kcgl.kssj = '';
  queryParams.lc_kcgl.jssj = '';
  queryParams.lc_kskcfp.category_id = '';
  queryParams.lc_kskcfp.assign_type = '';
  queryParams.lc_kskcfp.submit_flag = '';
  queryParams.lc_kskcfp.absent_flag = '';
  currentPage.value = 1;
  ElMessage.success('已重置查询条件');
};

// 导出
const handleExport = () => {
  if (filteredList.value.length === 0) {
    ElMessage.warning('暂无数据可导出');
    return;
  }
  const headers = ['考场名称', '考场编号', '考试类型', '开始时间', '结束时间', '考试成绩', '状态'];
  const rows = filteredList.value.map(item => [
    item.roomInfo.title,
    item.roomInfo.kcbh,
    getExamTypeText(item.roomInfo.category_id),
    getStartTime(item),
    getEndTime(item),
    item.answerInfo ? item.answerInfo.dqfz : '未参加',
    getStatusText(item)
  ]);
  const csvContent = [headers, ...rows].map(row => row.join(',')).join(String.fromCharCode(10));
  const blob = new Blob(['﻿' + csvContent], { type: 'text/csv;charset=utf-8;' });
  const link = document.createElement('a');
  link.href = URL.createObjectURL(blob);
  link.download = `考场数据_${new Date().toISOString().slice(0,10)}.csv`;
  link.click();
  URL.revokeObjectURL(link.href);
  ElMessage.success('导出成功');
};

// 考场名称链接 → 考场管理数据详情页
const handleRoomDetail = (item) => {
  router.push(getRoutePath('/dynamic/lc_kcgl/zxkskcglxqy_2725_1?id=' + item.room_id + '&mode=view'));
};

// 考试成绩链接 → 答卷记录数据详情页
const handleAnswerDetail = (item) => {
  if (item.answerInfo && item.answerInfo.id) {
    router.push(getRoutePath('/dynamic/lc_djjl/djjlxqy_7524_0?id=' + item.answerInfo.id + '&mode=view'));
  }
};

// 进入考场 → 学员在线考试答题工作台
const handleEnterExam = (item) => {
  // 二次校验
  if (!canEnter(item)) {
    ElMessage.warning('当前不可进入考场');
    return;
  }
  router.push(getRoutePath('/dynamic/347962374285824000/xyzxksdtgzt_576_0'
    + '?allocationId=' + item.id
    + '&roomId=' + item.room_id
    + '&userId=' + item.title
    + '&paperId=' + ((item.answerInfo && item.answerInfo.paperId) || '')));
};

// 分页
const handlePageChange = (page) => {
  currentPage.value = page;
};

// 抽屉关闭后刷新
const handleDrawerClosed = () => {
  // 关闭后刷新数据，避免条件未生效
  handleQuery();
};

// ECharts 初始化
const initChart = () => {
  if (!chartRef.value) return;
  if (chartInstance) {
    chartInstance.dispose();
  }
  chartInstance = echarts.init(chartRef.value);
  const data = [
    { name: '待考试', value: statusCounts.value.pending },
    { name: '考试中', value: statusCounts.value.ongoing },
    { name: '已结束', value: statusCounts.value.finished },
    { name: '已交卷', value: statusCounts.value.submitted },
    { name: '缺考', value: statusCounts.value.absent }
  ];
  const option = {
    title: {
      text: '考场状态统计',
      left: 'center'
    },
    tooltip: {
      trigger: 'item',
      formatter: '{a} <br/>{b}: {c} ({d}%)'
    },
    legend: {
      orient: 'vertical',
      left: 'left',
      top: 'middle'
    },
    series: [
      {
        name: '考场状态',
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: true,
          formatter: '{b}: {c}'
        },
        data: data
      }
    ]
  };
  chartInstance.setOption(option);
  chartInstance.resize();
};

// 窗口大小变化
const handleResize = () => {
  if (chartInstance) {
    chartInstance.resize();
  }
};

onMounted(async () => {
  try {
    const infoRes = await request({ url: '/getInfo', method: 'get' });
    currentUser.value = (infoRes && infoRes.user) || {};
  } catch (err) {
    currentUser.value = {};
  }
  await loadList();
  updateTabCounts();
  window.addEventListener('resize', handleResize);
  if (activeTab.value === 'statistics') {
    nextTick(() => initChart());
  }
});

onUnmounted(() => {
  window.removeEventListener('resize', handleResize);
  if (chartInstance) {
    chartInstance.dispose();
    chartInstance = null;
  }
});

// 监听 activeTab 变化，更新统计数量
watch(activeTab, (newVal) => {
  if (newVal === 'statistics') {
    nextTick(() => initChart());
  }
});

watch(statusCounts, () => {
  updateTabCounts();
}, { deep: true });

</script>

<style scoped>
.exam-portal-wrapper {
  display: flex;
  height: 100%;
  background: #f0f2f5;
  overflow: hidden;
}

.portal-left {
  width: 25%;
  min-width: 200px;
  padding: 16px;
  background: #fff;
  border-right: 1px solid #e4e7ed;
  overflow-y: auto;
  box-sizing: border-box;
}

.stage-tabs {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.stage-tab-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  border-radius: 8px;
  background: #fafafa;
  border: 1px solid #e4e7ed;
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.02);
}

.stage-tab-card:hover {
  border-color: #409EFF;
  background: #ecf5ff;
}

.stage-tab-card.active {
  background: #409EFF;
  border-color: #409EFF;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.3);
}

.stage-tab-card.active .tab-name {
  color: #fff;
  font-weight: 600;
}

.tab-name {
  font-size: 15px;
  color: #303133;
}

.tab-badge {
  flex-shrink: 0;
}

.portal-right {
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 16px;
  box-sizing: border-box;
  overflow: hidden;
}

.query-area {
  background: #fff;
  padding: 16px;
  border-radius: 8px;
  margin-bottom: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.query-form {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.button-area {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
}

.content-area {
  flex: 1;
  overflow-y: auto;
  scrollbar-width: thin;
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.list-container {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.exam-card-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.exam-card {
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  padding: 12px 16px;
  background: #fafafa;
  transition: all 0.3s;
}

.exam-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  border-color: #c6e2ff;
}

.card-row {
  display: flex;
  align-items: center;
  margin-bottom: 8px;
}

.card-row-1 {
  justify-content: space-between;
}

.room-name-wrapper {
  font-size: 16px;
  font-weight: 600;
}

.card-row-2 {
  gap: 24px;
  font-size: 13px;
  color: #606266;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 4px;
}

.card-row-3 {
  gap: 8px;
}

.score-info {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #303133;
}

.not-attended {
  color: #909399;
  font-style: italic;
}

.score-link {
  font-size: 13px;
}

.card-row-4 {
  justify-content: flex-end;
}

.pagination {
  margin-top: 16px;
  display: flex;
  justify-content: center;
}

.chart-container {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.exam-status-chart {
  width: 100%;
  height: 480px;
}

.advanced-query-form {
  padding: 0 16px;
}
</style>
