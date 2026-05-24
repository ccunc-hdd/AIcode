<template>
  <div class="employee-workspace">
    <div class="workspace-container">
      <!-- 左侧栏 -->
      <div class="left-panel">
        <el-tabs v-model="leftActiveTab" class="left-tabs">
          <el-tab-pane label="我的任务" name="tasks">
            <div class="tab-content">
              <div class="section-header">
                <i class="fa fa-tasks"></i>
                <span class="section-title">我的任务</span>
                <el-button type="primary" size="small" @click="handleNewTask">
                  <i class="fa fa-plus"></i> 新建任务
                </el-button>
              </div>
              <div class="filter-bar">
                <el-select v-model="taskFilter.priority" placeholder="优先级" clearable size="small" style="width: 100px;">
                  <el-option v-for="item in priorityOptions" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
                <el-select v-model="taskFilter.type" placeholder="任务类型" clearable size="small" style="width: 120px; margin-left: 10px;">
                  <el-option v-for="item in taskTypeOptions" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </div>
              <div class="task-list" style="overflow-y: auto; max-height: 450px; scrollbar-width: thin;">
                <div v-for="task in taskList" :key="task.id" class="task-item">
                  <div class="task-name" @click="openTaskDetail(task)">
                    <i class="fa fa-link"></i> {{ task.title }}
                  </div>
                  <div class="task-info">
                    <el-tag :type="getPriorityType(task.priorityName)" size="small">{{ task.priorityName }}</el-tag>
                    <span class="task-date">{{ task.planEndDate }}</span>
                    <el-progress :percentage="task.progress" size="small" style="width: 80px;"></el-progress>
                  </div>
                </div>
              </div>
            </div>
          </el-tab-pane>
          <el-tab-pane label="我的日程" name="schedule">
            <div class="tab-content">
              <div class="section-header">
                <i class="fa fa-calendar"></i>
                <span class="section-title">我的日程</span>
                <el-button type="primary" size="small" @click="handleNewSchedule">
                  <i class="fa fa-plus"></i> 新建日程
                </el-button>
              </div>
              <div class="schedule-list" style="overflow-y: auto; max-height: 450px; scrollbar-width: thin;">
                <div v-for="schedule in filteredScheduleList" :key="schedule.id" class="schedule-item">
                  <div class="schedule-name" @click="openScheduleDetail(schedule)">
                    <i class="fa fa-link"></i> {{ schedule.title }}
                  </div>
                  <div class="schedule-info">
                    <el-tag size="small">{{ schedule.scheduleTypeName }}</el-tag>
                    <span class="schedule-time">{{ schedule.startTime }}</span>
                    <span class="schedule-location"><i class="fa fa-map-marker"></i> {{ schedule.location }}</span>
                  </div>
                </div>
              </div>
            </div>
          </el-tab-pane>
          <el-tab-pane label="我的信息" name="info">
            <div class="tab-content">
              <div class="section-header">
                <i class="fa fa-user"></i>
                <span class="section-title">我的信息</span>
              </div>
              <div class="info-card" v-if="employeeInfo.name">
                <div class="info-row">
                  <span class="info-label">人员姓名：</span>
                  <span class="info-value">{{ employeeInfo.name }}</span>
                  <i class="fa fa-edit info-edit" @click="editField('title')"></i>
                </div>
                <div class="info-row">
                  <span class="info-label">工号编码：</span>
                  <span class="info-value">{{ employeeInfo.code }}</span>
                  <i class="fa fa-edit info-edit" @click="editField('ry_code')"></i>
                </div>
                <div class="info-row">
                  <span class="info-label">职位岗位：</span>
                  <span class="info-value">{{ employeeInfo.position }}</span>
                  <i class="fa fa-edit info-edit" @click="editField('position')"></i>
                </div>
                <div class="info-row">
                  <span class="info-label">职级等级：</span>
                  <span class="info-value">{{ employeeInfo.level }}</span>
                  <i class="fa fa-edit info-edit" @click="editField('job_level')"></i>
                </div>
                <div class="info-row">
                  <span class="info-label">手机号码：</span>
                  <span class="info-value">{{ employeeInfo.phone }}</span>
                  <i class="fa fa-edit info-edit" @click="editField('phone')"></i>
                </div>
                <div class="info-row">
                  <span class="info-label">电子邮箱：</span>
                  <span class="info-value">{{ employeeInfo.email }}</span>
                  <i class="fa fa-edit info-edit" @click="editField('email')"></i>
                </div>
              </div>
              <div v-else class="info-card" style="color: red; text-align: center;">
                【系统提示：无法获取当前员工信息，请检查人员信息表是否含有对应的工号记录】
              </div>
              <div class="duty-link" @click="openDutyDetail">
                <i class="fa fa-briefcase"></i>
                <span>查看岗位职责详情</span>
                <i class="fa fa-angle-right"></i>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>

      <!-- 右侧栏 -->
      <div class="right-panel">
        <el-tabs v-model="rightActiveTab" class="right-tabs">
          <el-tab-pane label="今日待办" name="today">
            <div class="tab-content">
              <div class="todo-section">
                <h4 class="todo-title"><i class="fa fa-clock-o"></i> 今日任务</h4>
                <div class="todo-list" style="overflow-y: auto; max-height: 200px; scrollbar-width: thin;">
                  <div v-for="task in todayTasks" :key="task.id" class="todo-item">
                    <div class="todo-name" @click="openTaskDetail(task)">
                      <i class="fa fa-link"></i> {{ task.title }}
                    </div>
                    <el-button type="primary" size="small" @click="startTask(task)">
                      <i class="fa fa-play"></i> 开始
                    </el-button>
                  </div>
                </div>
              </div>
              <div class="todo-section">
                <h4 class="todo-title"><i class="fa fa-calendar-check-o"></i> 今日日程</h4>
                <div class="todo-list" style="overflow-y: auto; max-height: 200px; scrollbar-width: thin;">
                  <div v-for="schedule in todaySchedules" :key="schedule.id" class="todo-item">
                    <div class="todo-name" @click="openScheduleDetail(schedule)">
                      <i class="fa fa-link"></i> {{ schedule.title }}
                    </div>
                    <el-button type="success" size="small" @click="signIn(schedule)">
                      <i class="fa fa-check"></i> 签到
                    </el-button>
                  </div>
                </div>
              </div>
              <div class="todo-section">
                <h4 class="todo-title"><i class="fa fa-file-text-o"></i> 待处理审批</h4>
                <div style="color: red; padding: 10px; text-align: center;">
                  【系统提示：相关的表 lc_approval（审批流程表）不存在，待处理审批功能暂不可用】
                </div>
              </div>
            </div>
          </el-tab-pane>

          <el-tab-pane label="工作进度总览" name="progress">
            <div class="tab-content">
              <div class="progress-stats" style="display: grid; grid-template-columns: repeat(2, 1fr); gap: 15px; margin-bottom: 20px; overflow-x: auto; scrollbar-width: thin;">
                <div class="stat-card" style="background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);">
                  <div class="stat-info">
                    <div class="stat-label">已完成任务</div>
                    <div class="stat-value">{{ progressStats.completed }}/{{ progressStats.total }}</div>
                  </div>
                  <i class="fa fa-check-circle stat-icon"></i>
                </div>
                <div class="stat-card" style="background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);">
                  <div class="stat-info">
                    <div class="stat-label">预估工时</div>
                    <div class="stat-value">{{ progressStats.estimatedHours }}h</div>
                  </div>
                  <i class="fa fa-hourglass-half stat-icon"></i>
                </div>
                <div class="stat-card" style="background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);">
                  <div class="stat-info">
                    <div class="stat-label">实际工时</div>
                    <div class="stat-value">{{ progressStats.actualHours }}h</div>
                  </div>
                  <i class="fa fa-clock-o stat-icon"></i>
                </div>
                <div class="stat-card" style="background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%);">
                  <div class="stat-info">
                    <div class="stat-label">完成率</div>
                    <div class="stat-value">{{ progressStats.completionRate }}%</div>
                  </div>
                  <i class="fa fa-chart-pie stat-icon"></i>
                </div>
              </div>
              <div class="trend-section">
                <h4 class="trend-title"><i class="fa fa-line-chart"></i> 最近一周任务完成趋势</h4>
                <div v-if="rightActiveTab === 'progress'" ref="trendChartRef" class="chart-container"></div>
              </div>
              <div class="export-section">
                <el-button type="primary" @click="exportWeeklyReport">
                  <i class="fa fa-download"></i> 导出我的工作周报
                </el-button>
              </div>
            </div>
          </el-tab-pane>

          <el-tab-pane label="提醒通知" name="notifications">
            <div class="tab-content">
              <div style="color: red; padding: 20px; text-align: center;">
                【系统提示：相关的表 sys_notification（提醒通知表）不存在，提醒通知功能暂不可用】
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>

    <!-- 任务详情模态框 -->
    <el-dialog v-model="taskDialogVisible" title="任务详情" width="70%" :close-on-click-modal="false">
      <div class="iframe-container">
        <dynamic-renderer v-if="taskDialogVisible" :path="getRoutePath(taskFormPath)" :mode="taskFormMode" :id="currentTaskId" @success="handleTaskFormSuccess" />
      </div>
    </el-dialog>

    <!-- 日程详情模态框 -->
    <el-dialog v-model="scheduleDialogVisible" title="日程详情" width="60%" :close-on-click-modal="false">
      <div class="iframe-container">
        <dynamic-renderer v-if="scheduleDialogVisible" :path="getRoutePath(scheduleFormPath)" :mode="scheduleFormMode" :id="currentScheduleId" @success="handleScheduleFormSuccess" />
      </div>
    </el-dialog>

    <!-- 岗位职责详情模态框（缺详情页模板，降级为提示） -->
    <el-dialog v-model="dutyDialogVisible" title="岗位职责详情" width="60%" :close-on-click-modal="false">
      <div style="text-align: center; padding: 40px; color: #909399;">
        <i class="fa fa-exclamation-circle" style="font-size: 48px;"></i>
        <p style="margin-top: 20px;">岗位职责详情页模板未配置，请联系管理员</p>
      </div>
    </el-dialog>

    <!-- 编辑信息模态框 -->
    <el-dialog v-model="editDialogVisible" :title="editTitle" width="40%" :close-on-click-modal="false">
      <el-form :model="editForm" label-width="100px">
        <el-form-item :label="editLabel">
          <el-input v-model="editForm.value" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveEdit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 审批处理模态框（无数据，不再使用） -->
    <el-dialog v-model="approvalDialogVisible" title="审批处理" width="50%" :close-on-click-modal="false">
      <div style="color: red; text-align: center; padding: 20px;">审批功能暂不可用</div>
    </el-dialog>

    <!-- 新建任务模态框 -->
    <el-dialog v-model="newTaskDialogVisible" title="新建任务" width="60%" :close-on-click-modal="false">
      <div class="iframe-container">
        <dynamic-renderer v-if="newTaskDialogVisible" :path="getRoutePath(taskFormPath)" mode="add" @success="handleTaskFormSuccess" />
      </div>
    </el-dialog>

    <!-- 新建日程模态框 -->
    <el-dialog v-model="newScheduleDialogVisible" title="新建日程" width="50%" :close-on-click-modal="false">
      <div class="iframe-container">
        <dynamic-renderer v-if="newScheduleDialogVisible" :path="getRoutePath(scheduleFormPath)" mode="add" @success="handleScheduleFormSuccess" />
      </div>
    </el-dialog>

    <!-- 处理中加载模态框 -->
    <el-dialog v-model="loadingDialogVisible" title="处理中" width="30%" :close-on-click-modal="false" :show-close="false">
      <div style="text-align: center; padding: 20px;">
        <el-progress type="circle" :percentage="loadingProgress" :color="loadingColor"></el-progress>
        <div style="margin-top: 20px;">{{ loadingText }}</div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch, nextTick, getCurrentInstance } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import useUserStore from '@/store/modules/user';
import request from '@/utils/request';
import { ElMessage } from 'element-plus';
import * as echarts from 'echarts';

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();
const userStore = useUserStore();

const leftActiveTab = ref('tasks');
const rightActiveTab = ref('today');

// 分类选项
const priorityOptions = ref([]);
const taskTypeOptions = ref([]);
const scheduleTypeOptions = ref([]);

// 筛选
const taskFilter = reactive({
  priority: '',
  type: ''
});

// 当前员工ID
const currentRyId = ref(null);
const employeeInfo = reactive({
  name: '',
  code: '',
  position: '',
  level: '',
  phone: '',
  email: '',
  gwzzIds: ''
});

// 任务列表
const taskList = ref([]);
const scheduleList = ref([]);

// 今日待办数据
const todayTasks = ref([]);
const todaySchedules = ref([]);

// 进度统计
const progressStats = reactive({
  completed: 0,
  total: 0,
  estimatedHours: 0,
  actualHours: 0,
  completionRate: 0
});

// 弹窗控制
const taskDialogVisible = ref(false);
const scheduleDialogVisible = ref(false);
const dutyDialogVisible = ref(false);
const editDialogVisible = ref(false);
const approvalDialogVisible = ref(false);
const newTaskDialogVisible = ref(false);
const newScheduleDialogVisible = ref(false);
const loadingDialogVisible = ref(false);

const currentTaskId = ref('');
const currentScheduleId = ref('');
const taskFormMode = ref('view');
const scheduleFormMode = ref('view');
const taskFormPath = '/dynamic/lc_rwgl/rwglxqy_386_1';
const scheduleFormPath = '/dynamic/lc_gzrc/gzrcxqy_105_1';

const editTitle = ref('');
const editLabel = ref('');
const editForm = reactive({ value: '' });
const editFieldName = ref('');

const trendChartRef = ref(null);
let trendChart = null;

const loadingProgress = ref(0);
const loadingColor = ref('#67c23a');
const loadingText = ref('处理中...');

const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id');
  return appId ? `/app/${appId}${path}` : path;
};

// 获取分类树选项
const fetchCategoryOptions = async () => {
  try {
    const res1 = await request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType: 'lc_rwgl_priority' } });
    priorityOptions.value = res1.data?.[0]?.children || [];
    const res2 = await request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType: 'lc_rwgl_rw_type' } });
    taskTypeOptions.value = res2.data?.[0]?.children || [];
    const res3 = await request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType: 'lc_gzrc_category_id' } });
    scheduleTypeOptions.value = res3.data?.[0]?.children || [];
  } catch (e) {
    console.error('获取分类选项失败', e);
  }
};

// 获取当前员工信息
const fetchCurrentEmployee = async () => {
  try {
    const userName = userStore.name;
    if (!userName) {
      ElMessage.warning('未获取到登录用户信息');
      return;
    }
    const res = await request({
      url: '/lowCode/data/lc_ryxx/list',
      method: 'get',
      params: { ry_code: userName }
    });
    if (res.rows && res.rows.length > 0) {
      const emp = res.rows[0];
      currentRyId.value = emp.id;
      Object.assign(employeeInfo, {
        name: emp.title || '',
        code: emp.ry_code || '',
        position: emp.position || '',
        level: emp.job_level || '',
        phone: emp.phone || '',
        email: emp.email || '',
        gwzzIds: emp.gwzz_ids || ''
      });
    } else {
      ElMessage.warning('未找到对应当前用户的人员信息记录');
    }
  } catch (e) {
    console.error('获取员工信息失败', e);
  }
};

// 加载我的任务
const loadTaskList = async () => {
  if (!currentRyId.value) return;
  try {
    const params = { fzr_ry_id: currentRyId.value };
    if (taskFilter.priority) params['category_id'] = taskFilter.priority;
    if (taskFilter.type) params['rw_type'] = taskFilter.type;
    const res = await request({
      url: '/lowCode/data/lc_rwgl/list',
      method: 'get',
      params
    });
    const rows = res.rows || [];
    // 添加优先级显示名称
    rows.forEach(task => {
      const priOpt = priorityOptions.value.find(o => o.id == task.category_id);
      task.priorityName = priOpt ? priOpt.name : task.category_id;
      task.planEndDate = task.plan_end_date || '';
    });
    taskList.value = rows;
  } catch (e) {
    console.error('加载任务列表失败', e);
  }
};

// 加载我的日程（全部，前端过滤未来7天）
const loadScheduleList = async () => {
  if (!currentRyId.value) return;
  try {
    const res = await request({
      url: '/lowCode/data/lc_gzrc/list',
      method: 'get',
      params: { ry_id: currentRyId.value }
    });
    const rows = res.rows || [];
    rows.forEach(s => {
      const typeOpt = scheduleTypeOptions.value.find(o => o.id == s.category_id);
      s.scheduleTypeName = typeOpt ? typeOpt.name : s.category_id;
      s.startTime = s.start_time || '';
    });
    scheduleList.value = rows;
  } catch (e) {
    console.error('加载日程列表失败', e);
  }
};

// 未来7天日程
const filteredScheduleList = computed(() => {
  const now = new Date();
  const sevenDaysLater = new Date(now.getTime() + 7 * 24 * 60 * 60 * 1000);
  return scheduleList.value.filter(s => {
    if (!s.startTime) return false;
    const startDate = new Date(s.startTime);
    return startDate >= now && startDate <= sevenDaysLater;
  });
});

// 今日任务（计划结束日期为今天）
const loadTodayTasks = async () => {
  if (!currentRyId.value) return;
  const todayStr = new Date().toISOString().slice(0, 10);
  try {
    const res = await request({
      url: '/lowCode/data/lc_rwgl/list',
      method: 'get',
      params: { fzr_ry_id: currentRyId.value, plan_end_date: todayStr }
    });
    todayTasks.value = (res.rows || []).map(t => ({
      ...t,
      title: t.title
    }));
  } catch (e) {
    console.error('加载今日任务失败', e);
  }
};

// 今日日程（开始时间为今天）
const loadTodaySchedules = async () => {
  if (!currentRyId.value) return;
  try {
    const res = await request({
      url: '/lowCode/data/lc_gzrc/list',
      method: 'get',
      params: { ry_id: currentRyId.value }
    });
    const todayStr = new Date().toISOString().slice(0, 10);
    const rows = (res.rows || []).filter(s => s.start_time && s.start_time.startsWith(todayStr));
    todaySchedules.value = rows.map(s => ({ ...s, title: s.title }));
  } catch (e) {
    console.error('加载今日日程失败', e);
  }
};

// 加载进度统计
const loadProgressStats = async () => {
  if (!currentRyId.value) return;
  try {
    const res = await request({
      url: '/api/lc/data-service/getTaskProgressStats_5732',
      method: 'get',
      params: { ryId: currentRyId.value }
    });
    if (res.data && res.data.length > 0) {
      const stat = res.data[0];
      Object.assign(progressStats, {
        completed: stat.completed || 0,
        total: stat.total || 0,
        estimatedHours: stat.estimatedHours || 0,
        actualHours: stat.actualHours || 0,
        completionRate: stat.completionRate || 0
      });
    }
  } catch (e) {
    console.error('加载进度统计失败', e);
  }
};

// 加载趋势数据并绘图表
const loadTrendChart = async () => {
  if (!currentRyId.value || !trendChartRef.value) return;
  try {
    const res = await request({
      url: '/api/lc/data-service/getWeeklyTaskTrend_6419',
      method: 'get',
      params: { ryId: currentRyId.value }
    });
    const data = res.data || [];
    const dayMap = { '0': '周日', '1': '周一', '2': '周二', '3': '周三', '4': '周四', '5': '周五', '6': '周六' };
    const weekDays = [];
    const counts = [];
    const today = new Date();
    for (let i = 6; i >= 0; i--) {
      const d = new Date(today.getTime() - i * 24 * 60 * 60 * 1000);
      const dateStr = d.toISOString().slice(0, 10);
      weekDays.push(dayMap[d.getDay()] || dateStr);
      const found = data.find(item => item.date === dateStr);
      counts.push(found ? found.count : 0);
    }

    nextTick(() => {
      if (trendChart) trendChart.dispose();
      trendChart = echarts.init(trendChartRef.value);
      trendChart.setOption({
        tooltip: { trigger: 'axis' },
        grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
        xAxis: {
          type: 'category',
          data: weekDays,
          axisLine: { lineStyle: { color: '#999' } },
          axisLabel: { color: '#666' }
        },
        yAxis: {
          type: 'value',
          axisLine: { lineStyle: { color: '#999' } },
          axisLabel: { color: '#666' }
        },
        series: [{
          name: '完成任务数',
          type: 'line',
          smooth: true,
          data: counts,
          lineStyle: { color: '#667eea', width: 3 },
          itemStyle: { color: '#667eea' },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(102, 126, 234, 0.5)' },
              { offset: 1, color: 'rgba(102, 126, 234, 0.1)' }
            ])
          }
        }]
      });
    });
  } catch (e) {
    console.error('加载趋势图失败', e);
  }
};

// 监听筛选变化重新加载任务
watch([() => taskFilter.priority, () => taskFilter.type], () => {
  loadTaskList();
});

// 监听右侧页签切换到进度时加载统计和图表
watch(rightActiveTab, (newVal) => {
  if (newVal === 'progress') {
    loadProgressStats();
    nextTick(() => {
      loadTrendChart();
    });
  }
});

// 监听currentRyId准备就绪后加载数据
watch(currentRyId, (newVal) => {
  if (newVal) {
    loadTaskList();
    loadScheduleList();
    loadTodayTasks();
    loadTodaySchedules();
  }
});

// 页面初始化
onMounted(async () => {
  await fetchCategoryOptions();
  await fetchCurrentEmployee();
  window.addEventListener('resize', () => {
    if (trendChart) trendChart.resize();
  });
});

const getPriorityType = (priorityName) => {
  const map = { '紧急': 'danger', '高': 'warning', '中': 'info', '低': 'success' };
  return map[priorityName] || 'info';
};

// 任务操作
const openTaskDetail = (task) => {
  currentTaskId.value = task.id;
  taskFormMode.value = 'view';
  taskDialogVisible.value = true;
};

const handleNewTask = () => {
  currentTaskId.value = '';
  taskFormMode.value = 'add';
  newTaskDialogVisible.value = true;
};

const handleTaskFormSuccess = () => {
  taskDialogVisible.value = false;
  newTaskDialogVisible.value = false;
  loadTaskList();
  loadTodayTasks();
  loadProgressStats();
};

const startTask = async (task) => {
  loadingProgress.value = 0;
  loadingText.value = '正在更新任务实际开始时间...';
  loadingDialogVisible.value = true;
  try {
    await request({
      url: `/lowCode/data/lc_rwgl/${task.id}`,
      method: 'put',
      data: { actual_start_date: new Date().toISOString().slice(0, 10) }
    });
    ElMessage.success('任务已开始');
    loadTaskList();
    loadTodayTasks();
  } catch (e) {
    ElMessage.error('操作失败');
  } finally {
    loadingDialogVisible.value = false;
  }
};

// 日程操作
const openScheduleDetail = (schedule) => {
  currentScheduleId.value = schedule.id;
  scheduleFormMode.value = 'view';
  scheduleDialogVisible.value = true;
};

const handleNewSchedule = () => {
  currentScheduleId.value = '';
  scheduleFormMode.value = 'add';
  newScheduleDialogVisible.value = true;
};

const handleScheduleFormSuccess = () => {
  scheduleDialogVisible.value = false;
  newScheduleDialogVisible.value = false;
  loadScheduleList();
  loadTodaySchedules();
};

const signIn = (schedule) => {
  loadingText.value = '正在签到...';
  loadingProgress.value = 0;
  loadingDialogVisible.value = true;
  const interval = setInterval(() => {
    loadingProgress.value += 20;
    if (loadingProgress.value >= 100) {
      clearInterval(interval);
      setTimeout(() => {
        loadingDialogVisible.value = false;
        ElMessage.success('签到成功（模拟）');
      }, 500);
    }
  }, 200);
};

// 岗位职责
const openDutyDetail = () => {
  if (!employeeInfo.gwzzIds) {
    ElMessage.info('暂无关联岗位职责');
    return;
  }
  dutyDialogVisible.value = true;
};

// 编辑信息
const editField = (fieldName) => {
  editFieldName.value = fieldName;
  const labels = {
    title: '人员姓名',
    ry_code: '工号编码',
    position: '职位岗位',
    job_level: '职级等级',
    phone: '手机号码',
    email: '电子邮箱'
  };
  editTitle.value = '编辑信息';
  editLabel.value = labels[fieldName] || fieldName;
  editForm.value = employeeInfo[fieldName === 'title' ? 'name' : fieldName === 'ry_code' ? 'code' : fieldName === 'job_level' ? 'level' : fieldName] || '';
  editDialogVisible.value = true;
};

const saveEdit = async () => {
  try {
    const updateData = {};
    updateData[editFieldName.value] = editForm.value;
    await request({
      url: `/lowCode/data/lc_ryxx/${currentRyId.value}`,
      method: 'put',
      data: updateData
    });
    ElMessage.success('保存成功');
    // 更新本地显示
    if (editFieldName.value === 'title') employeeInfo.name = editForm.value;
    else if (editFieldName.value === 'ry_code') employeeInfo.code = editForm.value;
    else if (editFieldName.value === 'position') employeeInfo.position = editForm.value;
    else if (editFieldName.value === 'job_level') employeeInfo.level = editForm.value;
    else if (editFieldName.value === 'phone') employeeInfo.phone = editForm.value;
    else if (editFieldName.value === 'email') employeeInfo.email = editForm.value;
    editDialogVisible.value = false;
  } catch (e) {
    ElMessage.error('保存失败');
  }
};

const exportWeeklyReport = () => {
  ElMessage.info('工作周报导出功能开发中，敬请期待');
};
</script>

<style scoped>
.employee-workspace {
  display: flex;
  height: 100%;
  width: 100%;
  background: #f5f7fa;
  overflow: hidden;
}

.workspace-container {
  display: flex;
  width: 100%;
  height: 100%;
}

.left-panel {
  width: 35%;
  background: #fff;
  border-right: 1px solid #e4e7ed;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.right-panel {
  width: 65%;
  background: #fff;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.left-tabs,
.right-tabs {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.left-tabs :deep(.el-tabs__header),
.right-tabs :deep(.el-tabs__header) {
  margin: 0;
  background: linear-gradient(135deg, #f5f7fa 0%, #e8edf2 100%);
  border-bottom: 1px solid #e4e7ed;
}

.left-tabs :deep(.el-tabs__nav-wrap)::after,
.right-tabs :deep(.el-tabs__nav-wrap)::after {
  display: none;
}

.left-tabs :deep(.el-tabs__content),
.right-tabs :deep(.el-tabs__content) {
  flex: 1;
  overflow: hidden;
}

.left-tabs :deep(.el-tab-pane),
.right-tabs :deep(.el-tab-pane) {
  height: 100%;
  overflow: hidden;
}

.tab-content {
  padding: 15px;
  height: 100%;
  overflow-y: auto;
  scrollbar-width: thin;
}

.section-header {
  display: flex;
  align-items: center;
  padding: 12px 15px;
  background: linear-gradient(135deg, #f0f4ff 0%, #e8f0ff 100%);
  border-radius: 8px;
  margin-bottom: 15px;
}

.section-header i {
  color: #667eea;
  font-size: 18px;
  margin-right: 10px;
}

.section-title {
  flex: 1;
  font-size: 16px;
  font-weight: 600;
  color: #333;
}

.filter-bar {
  display: flex;
  margin-bottom: 15px;
}

.task-list,
.schedule-list,
.notification-list {
  overflow-y: auto;
  scrollbar-width: thin;
}

.task-item,
.schedule-item {
  padding: 12px 15px;
  border-bottom: 1px solid #f0f0f0;
  cursor: pointer;
  transition: all 0.3s;
}

.task-item:hover,
.schedule-item:hover {
  background: #f5f7fa;
}

.task-name,
.schedule-name {
  font-size: 14px;
  color: #409eff;
  margin-bottom: 8px;
}

.task-name i,
.schedule-name i {
  margin-right: 5px;
}

.task-info,
.schedule-info {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: #666;
}

.task-date,
.schedule-time {
  color: #999;
}

.schedule-location {
  color: #67c23a;
}

.info-card {
  padding: 15px;
  background: linear-gradient(135deg, #f0f9ff 0%, #e8f4ff 100%);
  border-radius: 8px;
  margin-bottom: 15px;
}

.info-row {
  display: flex;
  align-items: center;
  padding: 10px 0;
  border-bottom: 1px solid #e8f0ff;
}

.info-row:last-child {
  border-bottom: none;
}

.info-label {
  width: 100px;
  color: #666;
  font-size: 14px;
}

.info-value {
  flex: 1;
  color: #333;
  font-size: 14px;
  font-weight: 500;
}

.info-edit {
  color: #409eff;
  cursor: pointer;
  opacity: 0.6;
  transition: opacity 0.3s;
}

.info-edit:hover {
  opacity: 1;
}

.duty-link {
  display: flex;
  align-items: center;
  padding: 15px;
  background: linear-gradient(135deg, #fff7e6 0%, #fff3d9 100%);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
}

.duty-link:hover {
  background: linear-gradient(135deg, #ffe6cc 0%, #ffd9b3 100%);
}

.duty-link i {
  color: #fa8c16;
  margin-right: 10px;
}

.duty-link span {
  flex: 1;
  color: #fa8c16;
  font-weight: 500;
}

.duty-link .fa-angle-right {
  color: #fa8c16;
}

.todo-section {
  margin-bottom: 20px;
}

.todo-title {
  display: flex;
  align-items: center;
  font-size: 14px;
  color: #333;
  margin-bottom: 10px;
  padding: 10px 15px;
  background: linear-gradient(135deg, #f5f7fa 0%, #e8edf2 100%);
  border-radius: 6px;
}

.todo-title i {
  color: #667eea;
  margin-right: 8px;
}

.todo-list {
  overflow-y: auto;
  max-height: 200px;
  scrollbar-width: thin;
}

.todo-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 15px;
  border-bottom: 1px solid #f0f0f0;
}

.todo-name {
  color: #409eff;
  cursor: pointer;
  flex: 1;
}

.todo-name i {
  margin-right: 5px;
}

.progress-stats {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 15px;
  margin-bottom: 20px;
  overflow-x: auto;
  scrollbar-width: thin;
}

.stat-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 15px;
  border-radius: 10px;
  color: #fff;
  min-width: 0;
}

.stat-info {
  flex: 1;
  min-width: 0;
}

.stat-label {
  font-size: 12px;
  opacity: 0.9;
  margin-bottom: 5px;
}

.stat-value {
  font-size: 20px;
  font-weight: 600;
}

.stat-icon {
  font-size: 32px;
  opacity: 0.5;
}

.trend-section {
  margin-bottom: 20px;
}

.trend-title {
  display: flex;
  align-items: center;
  font-size: 14px;
  color: #333;
  margin-bottom: 15px;
  padding: 10px 15px;
  background: linear-gradient(135deg, #f5f7fa 0%, #e8edf2 100%);
  border-radius: 6px;
}

.trend-title i {
  color: #667eea;
  margin-right: 8px;
}

.chart-container {
  width: 100%;
  height: 250px;
  background: linear-gradient(135deg, #fafafa 0%, #f5f5f5 100%);
  border-radius: 8px;
  padding: 15px;
}

.export-section {
  text-align: center;
  padding: 20px;
}

.notification-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 15px;
  background: linear-gradient(135deg, #f5f7fa 0%, #e8edf2 100%);
  border-radius: 8px;
  margin-bottom: 15px;
}

.notification-title {
  display: flex;
  align-items: center;
  font-size: 16px;
  font-weight: 600;
  color: #333;
}

.notification-title i {
  color: #667eea;
  margin-right: 8px;
}

.notification-item {
  display: flex;
  align-items: flex-start;
  padding: 15px;
  border-bottom: 1px solid #f0f0f0;
  transition: background 0.3s;
}

.notification-item:hover {
  background: #f5f7fa;
}

.notification-item.unread {
  background: #f0f9ff;
}

.notification-icon {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 50%;
  margin-right: 12px;
  flex-shrink: 0;
}

.notification-icon i {
  color: #fff;
  font-size: 16px;
}

.notification-content {
  flex: 1;
  min-width: 0;
}

.notification-time {
  font-size: 12px;
  color: #999;
  margin-bottom: 5px;
}

.notification-text {
  font-size: 14px;
  color: #333;
  margin-bottom: 5px;
  word-break: break-all;
}

.notification-source {
  font-size: 12px;
  color: #666;
}

:deep(.el-tabs__item) {
  padding: 0 20px;
  height: 50px;
  line-height: 50px;
  font-size: 14px;
  font-weight: 500;
}

:deep(.el-tabs__item.is-active) {
  color: #667eea;
}

:deep(.el-tabs__active-bar) {
  background-color: #667eea;
}

:deep(.el-progress) {
  display: inline-flex;
  align-items: center;
}

:deep(.el-progress__text) {
  font-size: 12px !important;
}

.iframe-container {
  width: 100%;
  height: auto;
  max-height: 70vh;
  overflow-y: auto;
}
</style>