<template>
  <teleport to="head">
    <title>学员培训班学习门户 - 在线学习考试系统</title>
    <meta name="keywords" content="培训班,在线学习,培训门户,课程分配">
    <meta name="description" content="学员培训班学习门户，聚合展示当前学员已获得的培训班分配信息和申请来源的培训班信息，支持进度跟踪与在线学习入口。">
  </teleport>

  <div class="portal-container">
    <!-- 左侧工作阶段页签区 -->
    <!-- LC_DYNAMIC_START: list_tabs -->
    <div class="left-panel" data-lc-type="list" data-lc-desc="工作阶段页签列表">
      <div
        v-for="tab in tabs"
        :key="tab.key"
        class="tab-card"
        :class="{ active: activeTab === tab.key }"
        @click="handleTabClick(tab.key)"
      >
        <span class="tab-label">{{ tab.label }}</span>
        <span class="tab-count" v-if="tab.key !== 'stats'">{{ getTabCount(tab.key) }}</span>
        <span class="tab-count" v-else>4</span>
      </div>
    </div>
    <!-- LC_DYNAMIC_END -->

    <!-- 右侧数据列表区 -->
    <div class="right-panel">
      <!-- 查询条件区 -->
      <!-- LC_DYNAMIC_START: query_training -->
      <div class="query-area" data-lc-type="query" data-lc-desc="培训班查询过滤">
        <el-input
          v-model="queryParams.title"
          placeholder="请输入培训班名称"
          clearable
          style="width: 200px; margin-right: 10px;"
        />
        <el-select
          v-model="queryParams.category_id"
          placeholder="请选择培训分类"
          clearable
          style="width: 160px; margin-right: 10px;"
        >
          <el-option label="全部" value="" />
          <el-option v-for="cat in categoryOptions" :key="cat" :label="cat" :value="cat" />
        </el-select>
        <el-select
          v-model="queryParams.finish_progress"
          placeholder="请选择完成状态"
          clearable
          style="width: 160px; margin-right: 10px;"
        >
          <el-option label="全部" value="" />
          <el-option label="待开始" :value="0" />
          <el-option label="培训中" :value="50" />
          <el-option label="已完成" :value="100" />
          <el-option label="已延期" :value="-1" />
          <el-option label="已取消" :value="-2" />
        </el-select>
        <el-select
          v-model="queryParams.assign_type"
          placeholder="请选择来源"
          clearable
          style="width: 140px; margin-right: 10px;"
        >
          <el-option label="全部" value="" />
          <el-option label="分配" value="人工分配" />
          <el-option label="申请" value="学员申请" />
        </el-select>
        <el-button type="primary" @click="handleQuery">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
        <el-button @click="advancedVisible = true">高级查询</el-button>
        <el-button @click="handleExport">导出</el-button>
      </div>
      <!-- LC_DYNAMIC_END -->

      <!-- 统计分析页签下的指标卡片 -->
      <!-- LC_DYNAMIC_START: metrics_stats -->
      <div v-if="activeTab === 'stats'" class="stats-cards" data-lc-type="metrics" data-lc-desc="统计分析指标卡片">
        <div class="stat-card" @click="goToStats('all')">
          <i class="el-icon-notebook-2"></i>
          <div class="stat-value">{{ stats.total }}</div>
          <div class="stat-label">总培训班数</div>
        </div>
        <div class="stat-card" @click="goToStats('completed')">
          <i class="el-icon-circle-check"></i>
          <div class="stat-value">{{ stats.completed }}</div>
          <div class="stat-label">已完成数</div>
        </div>
        <div class="stat-card" @click="goToStats('ongoing')">
          <i class="el-icon-reading"></i>
          <div class="stat-value">{{ stats.ongoingCredits }}</div>
          <div class="stat-label">培训中学分</div>
        </div>
        <div class="stat-card" @click="goToStats('pending')">
          <i class="el-icon-time"></i>
          <div class="stat-value">{{ stats.pending }}</div>
          <div class="stat-label">待开始数</div>
        </div>
      </div>
      <!-- LC_DYNAMIC_END -->

      <!-- 培训班卡片列表 -->
      <!-- LC_DYNAMIC_START: list_training_cards -->
      <div class="card-list" v-loading="loading" data-lc-type="list" data-lc-desc="培训班卡片列表">
        <div v-for="item in filteredList" :key="item.train_id" class="training-card">
          <div class="card-left">
            <div class="train-title">
              <a href="#" @click.prevent="handleDetail(item)">{{ item.title }}</a>
            </div>
            <div class="card-info">
              <span>类别：{{ item.category_id }}</span>
              <span>来源：{{ getSourceLabel(item) }}</span>
              <span>总学分：{{ item.pxb_zxf }}</span>
              <span>已获学分：{{ item.pxb_yhxf }}</span>
              <span>开始时间：{{ item.pxb_start_date || item.start_time }}</span>
              <span>结束时间：{{ item.pxb_end_date || item.end_time }}</span>
            </div>
            <div class="progress-wrap">
              <el-progress :percentage="getProgress(item)" :stroke-width="8" />
              <span class="progress-text">{{ getProgress(item) }}%</span>
            </div>
          </div>
          <div class="card-right">
            <el-button v-if="canStart(item)" type="primary" @click="handleStart(item)">开始培训</el-button>
            <el-button v-else @click="handleDetail(item)">查看详情</el-button>
          </div>
        </div>
        <el-empty v-if="filteredList.length === 0" description="暂无培训班数据" />
      </div>
      <!-- LC_DYNAMIC_END -->
    </div>

    <!-- 高级查询抽屉 -->
    <el-drawer
      v-model="advancedVisible"
      title="高级查询"
      size="420px"
      @close="handleDrawerClose"
    >
      <!-- LC_DYNAMIC_START: query_advanced -->
      <el-form :model="advancedParams" label-width="90px" data-lc-type="query" data-lc-desc="培训班高级查询">
        <el-form-item label="培训班名称">
          <el-input v-model="advancedParams.title" placeholder="请输入培训班名称" />
        </el-form-item>
        <el-form-item label="类别">
          <el-input v-model="advancedParams.category_id" placeholder="请输入类别" />
        </el-form-item>
        <el-form-item label="来源">
          <el-select v-model="advancedParams.assign_type" placeholder="请选择来源" clearable style="width: 100%;">
            <el-option label="全部" value="" />
            <el-option label="分配" value="人工分配" />
            <el-option label="申请" value="学员申请" />
          </el-select>
        </el-form-item>
        <el-form-item label="总学分">
          <el-input-number v-model="advancedParams.pxb_zxf" :min="0" style="width: 100%;" />
        </el-form-item>
        <el-form-item label="已获学分">
          <el-input-number v-model="advancedParams.pxb_yhxf" :min="0" style="width: 100%;" />
        </el-form-item>
        <el-form-item label="完成进度">
          <el-slider v-model="advancedParams.pxb_pxjd" :min="0" :max="100" />
        </el-form-item>
        <el-form-item label="开始时间">
          <el-date-picker
            v-model="advancedParams.pxb_start_date"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择开始时间"
            style="width: 100%;"
          />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker
            v-model="advancedParams.pxb_end_date"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择结束时间"
            style="width: 100%;"
          />
        </el-form-item>
        <el-form-item label="完成状态">
          <el-select v-model="advancedParams.finish_progress" placeholder="请选择完成状态" clearable style="width: 100%;">
            <el-option label="全部" value="" />
            <el-option label="待开始" :value="0" />
            <el-option label="培训中" :value="50" />
            <el-option label="已完成" :value="100" />
            <el-option label="已延期" :value="-1" />
            <el-option label="已取消" :value="-2" />
          </el-select>
        </el-form-item>
      </el-form>
      <div class="drawer-footer">
        <el-button @click="advancedVisible = false">取消</el-button>
        <el-button type="primary" @click="handleAdvancedQuery">确定</el-button>
      </div>
      <!-- LC_DYNAMIC_END -->
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';

const router = useRouter();
const loading = ref(false);
const activeTab = ref('all');
const advancedVisible = ref(false);

const tabs = [
  { key: 'all', label: '全部培训班' },
  { key: 'pending', label: '待开始' },
  { key: 'ongoing', label: '培训中' },
  { key: 'completed', label: '已完成' },
  { key: 'delayed', label: '已延期' },
  { key: 'cancelled', label: '已取消' },
  { key: 'stats', label: '统计分析' }
];

const queryParams = reactive({
  title: '',
  category_id: '',
  finish_progress: '',
  assign_type: ''
});

const advancedParams = reactive({
  title: '',
  category_id: '',
  assign_type: '',
  pxb_zxf: null,
  pxb_yhxf: null,
  pxb_pxjd: 0,
  pxb_start_date: '',
  pxb_end_date: '',
  finish_progress: ''
});

const categoryOptions = ['岗位技能', 'IT技术', '管理类', '安全类', '合规类', '其他'];

const trainingList = ref([
  {
    train_id: 101,
    title: '直播授课-新员工入职培训',
    category_id: '岗位技能',
    pxb_zxf: 100,
    pxb_yhxf: 60,
    pxb_pxjd: 60,
    pxb_mode: '直播授课',
    pxb_start_date: '2026-09-01',
    pxb_end_date: '2026-09-30',
    assign_type: '人工分配',
    finish_progress: 60,
    start_time: '2026-09-01',
    end_time: '2026-09-30',
    pxb_cover: 'https://placehold.co/600x400?text=Live',
    sq_code: null,
    sq_type: null
  },
  {
    train_id: 102,
    title: '录播学习-Python数据分析',
    category_id: 'IT技术',
    pxb_zxf: 80,
    pxb_yhxf: 30,
    pxb_pxjd: 37,
    pxb_mode: '录播学习',
    pxb_start_date: '2026-08-15',
    pxb_end_date: '2026-12-31',
    assign_type: '学员申请',
    finish_progress: 37,
    start_time: '2026-08-15',
    end_time: '2026-12-31',
    pxb_cover: 'https://placehold.co/600x400?text=Video',
    sq_code: 'SQ202608001',
    sq_type: '个人申请'
  },
  {
    train_id: 103,
    title: '混合教学-项目管理实战',
    category_id: '管理类',
    pxb_zxf: 120,
    pxb_yhxf: 90,
    pxb_pxjd: 75,
    pxb_mode: '混合教学',
    pxb_start_date: '2026-07-01',
    pxb_end_date: '2026-10-31',
    assign_type: '人工分配',
    finish_progress: 75,
    start_time: '2026-07-01',
    end_time: '2026-10-31',
    pxb_cover: 'https://placehold.co/600x400?text=Hybrid',
    sq_code: null,
    sq_type: null
  },
  {
    train_id: 104,
    title: '已完成-安全培训',
    category_id: '安全类',
    pxb_zxf: 60,
    pxb_yhxf: 60,
    pxb_pxjd: 100,
    pxb_mode: '录播学习',
    pxb_start_date: '2026-01-01',
    pxb_end_date: '2026-03-31',
    assign_type: '人工分配',
    finish_progress: 100,
    start_time: '2026-01-01',
    end_time: '2026-03-31',
    pxb_cover: 'https://placehold.co/600x400?text=Done',
    sq_code: null,
    sq_type: null
  },
  {
    train_id: 105,
    title: '待开始-合规培训',
    category_id: '合规类',
    pxb_zxf: 40,
    pxb_yhxf: 0,
    pxb_pxjd: 0,
    pxb_mode: '直播授课',
    pxb_start_date: '2026-11-01',
    pxb_end_date: '2026-12-31',
    assign_type: '学员申请',
    finish_progress: 0,
    start_time: '2026-11-01',
    end_time: '2026-12-31',
    pxb_cover: 'https://placehold.co/600x400?text=Pending',
    sq_code: 'SQ202610002',
    sq_type: '个人申请'
  },
  {
    train_id: 106,
    title: '已延期-领导力培训',
    category_id: '管理类',
    pxb_zxf: 90,
    pxb_yhxf: 20,
    pxb_pxjd: 22,
    pxb_mode: '混合教学',
    pxb_start_date: '2026-05-01',
    pxb_end_date: '2026-08-31',
    assign_type: '人工分配',
    finish_progress: -1,
    start_time: '2026-05-01',
    end_time: '2026-08-31',
    pxb_cover: 'https://placehold.co/600x400?text=Delayed',
    sq_code: null,
    sq_type: null
  },
  {
    train_id: 107,
    title: '已取消-旧版课程',
    category_id: '其他',
    pxb_zxf: 0,
    pxb_yhxf: 0,
    pxb_pxjd: 0,
    pxb_mode: '录播学习',
    pxb_start_date: '2026-02-01',
    pxb_end_date: '2026-04-30',
    assign_type: '学员申请',
    finish_progress: -2,
    start_time: '2026-02-01',
    end_time: '2026-04-30',
    pxb_cover: 'https://placehold.co/600x400?text=Cancelled',
    sq_code: 'SQ202601003',
    sq_type: '个人申请'
  }
]);

const effectiveQuery = computed(() => {
  return {
    title: advancedParams.title || queryParams.title,
    category_id: advancedParams.category_id || queryParams.category_id,
    assign_type: advancedParams.assign_type || queryParams.assign_type,
    finish_progress: advancedParams.finish_progress !== '' && advancedParams.finish_progress !== null
      ? advancedParams.finish_progress
      : queryParams.finish_progress,
    pxb_zxf: advancedParams.pxb_zxf,
    pxb_yhxf: advancedParams.pxb_yhxf,
    pxb_pxjd: advancedParams.pxb_pxjd,
    pxb_start_date: advancedParams.pxb_start_date,
    pxb_end_date: advancedParams.pxb_end_date
  };
});

const filteredList = computed(() => {
  const q = effectiveQuery.value;
  return trainingList.value.filter(item => {
    // 页签状态过滤
    if (activeTab.value === 'pending' && item.finish_progress !== 0) return false;
    if (activeTab.value === 'ongoing' && !(item.finish_progress > 0 && item.finish_progress < 100)) return false;
    if (activeTab.value === 'completed' && item.finish_progress !== 100) return false;
    if (activeTab.value === 'delayed' && item.finish_progress !== -1) return false;
    if (activeTab.value === 'cancelled' && item.finish_progress !== -2) return false;
    if (activeTab.value === 'stats') return false; // stats 显示指标，不显示列表

    // 查询条件过滤
    if (q.title && !item.title.includes(q.title)) return false;
    if (q.category_id && item.category_id !== q.category_id) return false;
    if (q.assign_type && item.assign_type !== q.assign_type) return false;
    if (q.finish_progress !== '' && q.finish_progress !== null && Number(item.finish_progress) !== Number(q.finish_progress)) return false;
    if (q.pxb_zxf !== null && q.pxb_zxf !== undefined && item.pxb_zxf !== q.pxb_zxf) return false;
    if (q.pxb_yhxf !== null && q.pxb_yhxf !== undefined && item.pxb_yhxf !== q.pxb_yhxf) return false;
    if (q.pxb_pxjd !== 0 && item.pxb_pxjd !== q.pxb_pxjd) return false;
    if (q.pxb_start_date && item.pxb_start_date !== q.pxb_start_date) return false;
    if (q.pxb_end_date && item.pxb_end_date !== q.pxb_end_date) return false;

    return true;
  });
});

const stats = computed(() => {
  const list = trainingList.value;
  return {
    total: list.length,
    completed: list.filter(i => i.finish_progress === 100).length,
    ongoingCredits: list
      .filter(i => i.finish_progress > 0 && i.finish_progress < 100)
      .reduce((sum, i) => sum + (i.pxb_yhxf || 0), 0),
    pending: list.filter(i => i.finish_progress === 0).length
  };
});

const getTabCount = (key) => {
  const map = {
    all: trainingList.value.length,
    pending: trainingList.value.filter(i => i.finish_progress === 0).length,
    ongoing: trainingList.value.filter(i => i.finish_progress > 0 && i.finish_progress < 100).length,
    completed: trainingList.value.filter(i => i.finish_progress === 100).length,
    delayed: trainingList.value.filter(i => i.finish_progress === -1).length,
    cancelled: trainingList.value.filter(i => i.finish_progress === -2).length
  };
  return map[key] || 0;
};

const getProgress = (item) => {
  if (item.finish_progress < 0) return 0;
  return item.finish_progress;
};

const getSourceLabel = (item) => {
  if (item.assign_type === '学员申请') return '申请';
  return '分配';
};

const canStart = (item) => {
  return item.finish_progress >= 0 && item.finish_progress < 100;
};

const handleTabClick = (key) => {
  activeTab.value = key;
  if (key !== 'stats') {
    // 切换页签时清空完成状态查询条件，避免干扰
    queryParams.finish_progress = '';
  }
};

const handleQuery = () => {
  loading.value = true;
  setTimeout(() => {
    loading.value = false;
  }, 300);
};

const handleReset = () => {
  queryParams.title = '';
  queryParams.category_id = '';
  queryParams.finish_progress = '';
  queryParams.assign_type = '';
  advancedParams.title = '';
  advancedParams.category_id = '';
  advancedParams.assign_type = '';
  advancedParams.pxb_zxf = null;
  advancedParams.pxb_yhxf = null;
  advancedParams.pxb_pxjd = 0;
  advancedParams.pxb_start_date = '';
  advancedParams.pxb_end_date = '';
  advancedParams.finish_progress = '';
  activeTab.value = 'all';
};

const handleAdvancedQuery = () => {
  // 将高级查询参数合并到快捷查询（effectiveQuery 已自动处理）
  advancedVisible.value = false;
  handleQuery();
};

const handleDrawerClose = () => {
  // 抽屉关闭时不做额外刷新，但保留已应用的条件
};

const handleExport = () => {
  loading.value = true;
  setTimeout(() => {
    loading.value = false;
    ElMessage.success('导出成功');
  }, 800);
};

const handleDetail = (item) => {
  router.push({
    path: '/train/detail',
    query: { id: item.train_id, noLayout: 1 }
  });
};

const handleStart = (item) => {
  router.push({
    path: '/train/onlineStudy',
    query: {
      trainId: item.train_id,
      userId: 'currentUserId',
      source: getSourceLabel(item) === '申请' ? 'application' : 'allocation',
      sourceId: item.train_id
    }
  });
};

const goToStats = (key) => {
  activeTab.value = key;
  if (key === 'all') {
    queryParams.finish_progress = '';
  } else if (key === 'completed') {
    queryParams.finish_progress = 100;
  } else if (key === 'ongoing') {
    queryParams.finish_progress = 50;
  } else if (key === 'pending') {
    queryParams.finish_progress = 0;
  }
};

onMounted(() => {
  // 初始加载模拟
  loading.value = true;
  setTimeout(() => {
    loading.value = false;
  }, 300);
});
</script>

<style scoped>
.portal-container {
  display: flex;
  width: 100%;
  height: 100vh;
  background: #f0f2f5;
  overflow: hidden;
}

.left-panel {
  width: 25%;
  background: #fff;
  padding: 16px;
  overflow-y: auto;
  box-shadow: 2px 0 8px rgba(0,0,0,0.05);
}

.tab-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  margin-bottom: 10px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  background: #fafafa;
  box-shadow: 0 2px 4px rgba(0,0,0,0.04);
}

.tab-card:hover {
  border-color: #409eff;
}

.tab-card.active {
  background: #ecf5ff;
  border-color: #409eff;
  color: #409eff;
}

.tab-label {
  font-weight: 500;
}

.tab-count {
  background: #f0f0f0;
  padding: 2px 10px;
  border-radius: 12px;
  font-size: 12px;
}

.tab-card.active .tab-count {
  background: #409eff;
  color: #fff;
}

.right-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 16px;
  overflow: hidden;
}

.query-area {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  margin-bottom: 12px;
  padding: 12px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0,0,0,0.05);
}

.stats-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 16px;
}

.stat-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: #fff;
  border-radius: 12px;
  padding: 20px;
  cursor: pointer;
  transition: transform 0.2s;
  box-shadow: 0 4px 8px rgba(0,0,0,0.1);
}

.stat-card:nth-child(2) {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.stat-card:nth-child(3) {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
}

.stat-card:nth-child(4) {
  background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%);
}

.stat-card:hover {
  transform: translateY(-4px);
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  margin: 8px 0;
}

.stat-label {
  font-size: 14px;
  opacity: 0.9;
}

.card-list {
  flex: 1;
  overflow-y: auto;
  scrollbar-width: thin;
  background: #fff;
  border-radius: 8px;
  padding: 12px;
  box-shadow: 0 2px 4px rgba(0,0,0,0.05);
}

.training-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 12px;
  background: #fafafa;
}

.training-card:hover {
  border-color: #c6e2ff;
}

.card-left {
  flex: 1;
  padding-right: 20px;
}

.train-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 8px;
}

.train-title a {
  color: #409eff;
  text-decoration: none;
}

.train-title a:hover {
  text-decoration: underline;
}

.card-info {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 20px;
  font-size: 13px;
  color: #606266;
  margin-bottom: 10px;
}

.progress-wrap {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
}

.progress-wrap .el-progress {
  flex: 1;
}

.progress-text {
  font-size: 13px;
  color: #909399;
  white-space: nowrap;
}

.card-right {
  flex-shrink: 0;
  margin-left: 20px;
}

.drawer-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 20px;
}
</style>