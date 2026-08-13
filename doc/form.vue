<template>
  <div class="gantt-workbench">
    <!-- SEO -->
    <title>项目甘特图工作台 - 企业综合管理系统套件库平台</title>
    <meta name="keywords" content="项目甘特图,阶段管理,任务管理,进度监控,项目排程">
    <meta name="description" content="项目甘特图工作台聚合项目信息、阶段与任务的可视化排程与进度监控，支持调度编辑与预警，提升项目计划管控与风险响应效率。">

    <!-- ========== 顶部：项目概要信息栏 ========== -->
    <!-- LC_DYNAMIC_START: summary_lc_xmxx -->
    <div class="project-summary" data-lc-type="metrics" data-lc-table="lc_xmxx" data-lc-desc="项目概要信息栏">
      <div class="summary-row">
        <h2 class="project-title">{{ projectInfo.title || '项目名称' }}</h2>
        <el-button type="primary" size="small" @click="showDetailDialog = true">
          <el-icon><View /></el-icon> 查看详情
        </el-button>
      </div>
      <div class="summary-row compact">
        <span class="summary-item"><label>项目编号：</label>{{ projectInfo.xmbh || '--' }}</span>
        <span class="summary-item"><label>负责人：</label>{{ projectInfo.fzrName || '--' }}</span>
        <span class="summary-item"><label>计划开始：</label>{{ projectInfo.ksrq || '--' }}</span>
        <span class="summary-item"><label>计划结束：</label>{{ projectInfo.jsrq || '--' }}</span>
        <span class="summary-item"><label>项目进度：</label>
          <el-progress :percentage="projectInfo.xmjd || 0" :stroke-width="8" :show-text="true" />
        </span>
      </div>
    </div>
    <!-- LC_DYNAMIC_END -->

    <!-- ========== 下方：左右两栏布局 ========== -->
    <div class="main-layout">
      <!-- 左侧功能导航区（25%） -->
      <div class="left-nav">
        <!-- LC_DYNAMIC_START: tabs_lc_xmjd_lc_xmrw -->
        <div class="nav-card" data-lc-type="list" data-lc-desc="功能导航页签">
          <el-tabs v-model="activeTab" class="nav-tabs" @tab-click="handleTabClick">
            <el-tab-pane name="gantt">
              <template #label>
                <span>甘特图视图 <el-badge :value="ganttTaskCount" class="tab-badge" /></span>
              </template>
              <!-- 快捷筛选栏 -->
              <div class="quick-filter">
                <el-input v-model="ganttFilter.jdmc" placeholder="请输入阶段名称" size="small" clearable />
                <el-select v-model="ganttFilter.yxj" placeholder="请选择优先级" size="small" clearable>
                  <el-option label="高" :value="1" />
                  <el-option label="中" :value="2" />
                  <el-option label="低" :value="3" />
                </el-select>
                <el-select v-model="ganttFilter.fxdj" placeholder="请选择风险等级" size="small" clearable>
                  <el-option label="高" :value="1" />
                  <el-option label="中" :value="2" />
                  <el-option label="低" :value="3" />
                </el-select>
                <el-button size="small" type="primary" @click="showAdvancedDrawer = true">高级查询</el-button>
              </div>
            </el-tab-pane>
            <el-tab-pane name="phase">
              <template #label>
                <span>项目阶段 <el-badge :value="phaseList.length" class="tab-badge" /></span>
              </template>
            </el-tab-pane>
            <el-tab-pane name="task">
              <template #label>
                <span>项目任务 <el-badge :value="taskList.length" class="tab-badge" /></span>
              </template>
            </el-tab-pane>
          </el-tabs>
        </div>
        <!-- LC_DYNAMIC_END -->

        <!-- 阶段页签内容（在左侧导航区外部右侧渲染，这里仅作为占位） -->
        <!-- 实际阶段列表在右侧主区域渲染，但设计上阶段/任务列表在左侧页签激活后右侧展示 -->
      </div>

      <!-- 右侧甘特图交互区（75%） -->
      <div class="right-content">
        <!-- 甘特图视图 -->
        <div v-if="activeTab === 'gantt'" class="gantt-container">
          <!-- 工具栏 -->
          <!-- LC_DYNAMIC_START: toolbar_gantt -->
          <div class="gantt-toolbar" data-lc-type="query" data-lc-desc="甘特图工具栏">
            <el-radio-group v-model="timeScale" size="small" @change="changeTimeScale">
              <el-radio-button value="day">日</el-radio-button>
              <el-radio-button value="week">周</el-radio-button>
              <el-radio-button value="month">月</el-radio-button>
            </el-radio-group>
            <el-button size="small" @click="refreshGantt"><el-icon><Refresh /></el-icon> 刷新</el-button>
            <el-button size="small" @click="exportImage"><el-icon><Picture /></el-icon> 图片</el-button>
            <el-button size="small" @click="exportPDF"><el-icon><Document /></el-icon> PDF</el-button>
            <el-button size="small" @click="toggleFullscreen"><el-icon><FullScreen /></el-icon> 全屏</el-button>
            <el-input v-model="ganttSearch" placeholder="请输入任务名称搜索" size="small" clearable style="width:200px;margin-left:auto;" />
          </div>
          <!-- LC_DYNAMIC_END -->

          <!-- 甘特图主体 -->
          <!-- LC_DYNAMIC_START: gantt_lc_xmjd_lc_xmrw -->
          <div ref="ganttContainer" class="gantt-chart"
               data-lc-type="gantt" data-lc-table="lc_xmjd,lc_xmrw"
               data-lc-desc="项目阶段与任务甘特图"
               style="width:100%;height:100%;"
               @contextmenu.prevent="showGanttContextMenu"></div>
          <!-- LC_DYNAMIC_END -->
        </div>

        <!-- 阶段列表视图 -->
        <div v-if="activeTab === 'phase'" class="phase-list-container">
          <!-- LC_DYNAMIC_START: query_lc_xmjd -->
          <div class="list-toolbar" data-lc-type="query" data-lc-table="lc_xmjd" data-lc-desc="阶段查询与操作">
            <el-input v-model="phaseQuery.title" placeholder="请输入阶段名称" size="small" clearable style="width:200px;" />
            <el-button size="small" type="primary" @click="loadPhaseList">查询</el-button>
            <el-button size="small" @click="resetPhaseQuery">重置</el-button>
            <el-button size="small" type="success" @click="openPhaseForm()">添加</el-button>
            <el-button size="small" type="warning" @click="handleEditPhase">修改</el-button>
            <el-button size="small" type="danger" @click="handleDeletePhase">删除</el-button>
          </div>
          <!-- LC_DYNAMIC_END -->

          <!-- LC_DYNAMIC_START: table_lc_xmjd -->
          <div class="phase-cards" data-lc-type="list" data-lc-table="lc_xmjd" data-lc-desc="阶段卡片列表">
            <el-card v-for="item in phaseList" :key="item.id" class="phase-card" shadow="hover">
              <div class="phase-card-header">
                <strong>{{ item.title }}</strong>
                <el-tag size="small" :type="item.zt === 1 ? 'success' : 'info'">
                  {{ item.zt === 1 ? '进行中' : '未开始' }}
                </el-tag>
              </div>
              <div class="phase-card-body">
                <p><label>负责人：</label>{{ item.fzrName || '--' }}</p>
                <p><label>时间：</label>{{ item.ksrq || '--' }} ~ {{ item.jsrq || '--' }}</p>
                <p><label>进度：</label><el-progress :percentage="item.jdjd || 0" :stroke-width="6" /></p>
              </div>
            </el-card>
          </div>
          <!-- LC_DYNAMIC_END -->
        </div>

        <!-- 任务列表视图 -->
        <div v-if="activeTab === 'task'" class="task-list-container">
          <!-- LC_DYNAMIC_START: query_lc_xmrw -->
          <div class="list-toolbar" data-lc-type="query" data-lc-table="lc_xmrw" data-lc-desc="任务查询与操作">
            <el-input v-model="taskQuery.title" placeholder="请输入任务名称" size="small" clearable style="width:200px;" />
            <el-button size="small" type="primary" @click="loadTaskList">查询</el-button>
            <el-button size="small" @click="resetTaskQuery">重置</el-button>
            <el-button size="small" type="success" @click="openTaskForm()">添加</el-button>
            <el-button size="small" type="warning" @click="handleEditTask">修改</el-button>
            <el-button size="small" type="danger" @click="handleDeleteTask">删除</el-button>
          </div>
          <!-- LC_DYNAMIC_END -->

          <!-- LC_DYNAMIC_START: table_lc_xmrw -->
          <el-table :data="taskList" data-lc-type="table" data-lc-table="lc_xmrw" data-lc-desc="任务列表">
            <el-table-column prop="title" label="任务名称">
              <template #default="{ row }">
                <el-link type="primary" @click="goTaskDetail(row.id)">{{ row.title }}</el-link>
              </template>
            </el-table-column>
            <el-table-column prop="fzrName" label="负责人" />
            <el-table-column prop="ksrq" label="开始日期" />
            <el-table-column prop="jsrq" label="结束日期" />
            <el-table-column prop="rwjd" label="进度">
              <template #default="{ row }">
                <el-progress :percentage="row.rwjd || 0" :stroke-width="6" />
              </template>
            </el-table-column>
          </el-table>
          <!-- LC_DYNAMIC_END -->
        </div>
      </div>
    </div>

    <!-- ========== 项目详情弹窗 ========== -->
    <el-dialog v-model="showDetailDialog" title="项目详情" width="600px" destroy-on-close @close="showDetailDialog = false">
      <!-- LC_DYNAMIC_START: form_lc_xmxx -->
      <el-form :model="projectInfo" label-width="100px" data-lc-type="form" data-lc-table="lc_xmxx" data-lc-desc="项目详情">
        <el-form-item label="项目名称" prop="title">{{ projectInfo.title }}</el-form-item>
        <el-form-item label="项目编号" prop="xmbh">{{ projectInfo.xmbh }}</el-form-item>
        <el-form-item label="负责人" prop="fzrName">{{ projectInfo.fzrName }}</el-form-item>
        <el-form-item label="计划开始" prop="ksrq">{{ projectInfo.ksrq }}</el-form-item>
        <el-form-item label="计划结束" prop="jsrq">{{ projectInfo.jsrq }}</el-form-item>
        <el-form-item label="项目进度" prop="xmjd">
          <el-progress :percentage="projectInfo.xmjd || 0" />
        </el-form-item>
        <el-form-item label="预算金额" prop="ysje">{{ projectInfo.ysje }}</el-form-item>
        <el-form-item label="目标" prop="mb"><div v-html="projectInfo.mb"></div></el-form-item>
        <el-form-item label="范围" prop="fw"><div v-html="projectInfo.fw"></div></el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
    </el-dialog>

    <!-- ========== 高级查询抽屉 ========== -->
    <el-drawer v-model="showAdvancedDrawer" title="高级查询" size="400px" destroy-on-close @close="showAdvancedDrawer = false">
      <!-- LC_DYNAMIC_START: query_advanced_lc_xmjd -->
      <el-form :model="advancedQuery" label-width="100px" data-lc-type="query" data-lc-table="lc_xmjd" data-lc-desc="高级查询">
        <el-form-item label="阶段名称" prop="title">
          <el-input v-model="advancedQuery.title" placeholder="请输入阶段名称" />
        </el-form-item>
        <el-form-item label="优先级" prop="yxj">
          <el-select v-model="advancedQuery.yxj" placeholder="请选择优先级">
            <el-option label="高" :value="1" />
            <el-option label="中" :value="2" />
            <el-option label="低" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="风险等级" prop="fxdj">
          <el-select v-model="advancedQuery.fxdj" placeholder="请选择风险等级">
            <el-option label="高" :value="1" />
            <el-option label="中" :value="2" />
            <el-option label="低" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="负责人" prop="fzr">
          <el-select v-model="advancedQuery.fzr" placeholder="请选择负责人">
            <el-option label="张工" :value="1" />
            <el-option label="李工" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="applyAdvancedQuery">查询</el-button>
          <el-button @click="resetAdvancedQuery">重置</el-button>
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
    </el-drawer>

    <!-- ========== 阶段编辑弹窗 ========== -->
    <el-dialog v-model="phaseDialogVisible" :title="phaseFormMode === 'add' ? '新增阶段' : '编辑阶段'" width="600px" destroy-on-close @close="handlePhaseDialogClose">
      <!-- LC_DYNAMIC_START: form_lc_xmjd -->
      <el-form ref="phaseFormRef" :model="phaseForm" :rules="phaseRules" label-width="100px" data-lc-type="form" data-lc-table="lc_xmjd" data-lc-desc="阶段表单">
        <el-form-item label="阶段名称" prop="title">
          <el-input v-model="phaseForm.title" />
        </el-form-item>
        <el-form-item label="负责人" prop="fzr">
          <el-select v-model="phaseForm.fzr" placeholder="请选择负责人">
            <el-option label="张工" :value="1" />
            <el-option label="李工" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始日期" prop="ksrq">
          <el-date-picker v-model="phaseForm.ksrq" type="date" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="结束日期" prop="jsrq">
          <el-date-picker v-model="phaseForm.jsrq" type="date" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="阶段状态" prop="zt">
          <el-select v-model="phaseForm.zt" placeholder="请选择状态">
            <el-option label="未开始" :value="0" />
            <el-option label="进行中" :value="1" />
            <el-option label="已完成" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="阶段目标" prop="jdmb">
          <el-input v-model="phaseForm.jdmb" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="submitPhaseForm">保存</el-button>
          <el-button @click="phaseDialogVisible = false">取消</el-button>
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
    </el-dialog>

    <!-- ========== 任务编辑弹窗 ========== -->
    <el-dialog v-model="taskDialogVisible" :title="taskFormMode === 'add' ? '新增任务' : '编辑任务'" width="600px" destroy-on-close @close="handleTaskDialogClose">
      <!-- LC_DYNAMIC_START: form_lc_xmrw -->
      <el-form ref="taskFormRef" :model="taskForm" :rules="taskRules" label-width="100px" data-lc-type="form" data-lc-table="lc_xmrw" data-lc-desc="任务表单">
        <el-form-item label="任务名称" prop="title">
          <el-input v-model="taskForm.title" />
        </el-form-item>
        <el-form-item label="所属阶段" prop="ssjd">
          <el-select v-model="taskForm.ssjd" placeholder="请选择所属阶段">
            <el-option v-for="p in phaseList" :key="p.id" :label="p.title" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="负责人" prop="fzr">
          <el-select v-model="taskForm.fzr" placeholder="请选择负责人">
            <el-option label="张工" :value="1" />
            <el-option label="李工" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始日期" prop="ksrq">
          <el-date-picker v-model="taskForm.ksrq" type="date" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="结束日期" prop="jsrq">
          <el-date-picker v-model="taskForm.jsrq" type="date" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="任务进度" prop="rwjd">
          <el-slider v-model="taskForm.rwjd" :max="100" />
        </el-form-item>
        <el-form-item label="预估工时" prop="ysgs">
          <el-input-number v-model="taskForm.ysgs" :min="0" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="submitTaskForm">保存</el-button>
          <el-button @click="taskDialogVisible = false">取消</el-button>
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted, nextTick, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { View, Refresh, Picture, Document, FullScreen } from '@element-plus/icons-vue';
import { gantt } from 'dhtmlx-gantt';
import 'dhtmlx-gantt/codebase/dhtmlxgantt.css';

// ====== 路由 ======
const route = useRoute();
const router = useRouter();
const projectId = ref(route.query.projectId || '1'); // 模拟从路由获取项目ID

// ====== 项目概要 ======
const projectInfo = reactive({
  id: '',
  title: '智能化办公平台研发项目',
  xmbh: 'XM-2026-001',
  fzr: 1,
  fzrName: '张伟',
  ksrq: '2026-01-01',
  jsrq: '2026-12-31',
  xmjd: 45,
  ysje: 200000,
  mb: '<p>完成平台核心功能研发</p>',
  fw: '<p>涵盖模块A、B、C</p>'
});

// ====== 左侧导航 ======
const activeTab = ref('gantt');
const ganttTaskCount = computed(() => taskList.length);

// ====== 甘特图相关 ======
const ganttContainer = ref(null);
const timeScale = ref('week');
const ganttSearch = ref('');
const ganttFilter = reactive({ jdmc: '', yxj: '', fxdj: '' });
const showAdvancedDrawer = ref(false);
const advancedQuery = reactive({ title: '', yxj: '', fxdj: '', fzr: '' });

// ====== 甘特图数据 ======
const phaseList = ref([]);
const taskList = ref([]);

// ====== 甘特图模拟数据 ======
const mockGanttData = () => {
  const phases = [
    { id: 1, title: '需求分析', fzr: 1, fzrName: '张伟', ksrq: '2026-01-01', jsrq: '2026-02-15', jdjd: 80, zt: 1, ssxm: projectId.value },
    { id: 2, title: '系统设计', fzr: 2, fzrName: '李芳', ksrq: '2026-02-16', jsrq: '2026-04-01', jdjd: 50, zt: 1, ssxm: projectId.value },
    { id: 3, title: '开发实施', fzr: 3, fzrName: '王磊', ksrq: '2026-04-02', jsrq: '2026-08-30', jdjd: 30, zt: 1, ssxm: projectId.value },
  ];
  const tasks = [
    { id: 1, title: '用户调研', ssjd: 1, fzr: 1, fzrName: '张伟', ksrq: '2026-01-01', jsrq: '2026-01-20', rwjd: 100, ysgs: 40, zt: 2 },
    { id: 2, title: '需求文档编写', ssjd: 1, fzr: 2, fzrName: '李芳', ksrq: '2026-01-15', jsrq: '2026-02-10', rwjd: 70, ysgs: 60, zt: 1 },
    { id: 3, title: '架构设计', ssjd: 2, fzr: 3, fzrName: '王磊', ksrq: '2026-02-16', jsrq: '2026-03-15', rwjd: 60, ysgs: 80, zt: 1 },
    { id: 4, title: '数据库设计', ssjd: 2, fzr: 1, fzrName: '张伟', ksrq: '2026-03-01', jsrq: '2026-03-31', rwjd: 40, ysgs: 50, zt: 1 },
    { id: 5, title: '前端开发', ssjd: 3, fzr: 2, fzrName: '李芳', ksrq: '2026-04-02', jsrq: '2026-06-30', rwjd: 35, ysgs: 120, zt: 1 },
    { id: 6, title: '后端开发', ssjd: 3, fzr: 3, fzrName: '王磊', ksrq: '2026-04-15', jsrq: '2026-07-31', rwjd: 25, ysgs: 150, zt: 1 },
  ];
  phaseList.value = phases;
  taskList.value = tasks;
  return { phases, tasks };
};

// ====== 构建甘特图扁平数据（dhtmlx-gantt 使用 parent，不支持 children 嵌套） ======
const buildGanttData = () => {
  const { phases, tasks } = mockGanttData();
  const ganttData = [];
  phases.forEach(p => {
    const phaseId = 'phase_' + p.id;
    ganttData.push({
      id: phaseId,
      text: p.title,
      start_date: p.ksrq,
      end_date: p.jsrq,
      progress: p.jdjd / 100,
      open: true,
      type: 'project',
      phaseId: p.id,
      parent: 0
    });
    tasks.filter(t => t.ssjd === p.id).forEach(t => {
      ganttData.push({
        id: 'task_' + t.id,
        text: t.title,
        start_date: t.ksrq,
        end_date: t.jsrq,
        progress: t.rwjd / 100,
        type: 'task',
        taskId: t.id,
        parent: phaseId,
        fzr: t.fzrName,
        ysgs: t.ysgs
      });
    });
  });
  return ganttData;
};

const parseGanttDate = (value) => {
  if (!value) return null;
  if (value instanceof Date) return value;
  const text = String(value).substring(0, 10);
  const parsed = new Date(text);
  return isNaN(parsed.getTime()) ? null : parsed;
};

const formatGanttDate = (value) => {
  const date = parseGanttDate(value);
  if (!date) return '';
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
};

const isGanttTaskComplete = (item) => {
  if (item.type === 'task') {
    const task = taskList.value.find(t => t.id === item.taskId);
    return task?.zt === 2 || item.progress >= 1;
  }
  if (item.type === 'project') {
    const phase = phaseList.value.find(p => p.id === item.phaseId);
    return phase?.zt === 2 || item.progress >= 1;
  }
  return item.progress >= 1;
};

const isGanttTaskOverdue = (item) => {
  if (isGanttTaskComplete(item)) return false;
  const endDate = parseGanttDate(item.end_date);
  if (!endDate) return false;
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  endDate.setHours(0, 0, 0, 0);
  return endDate < today;
};

const buildGanttTooltip = (item) => {
  if (item.type === 'task') {
    const task = taskList.value.find(t => t.id === item.taskId);
    if (!task) return item.text;
    let tip = `<b>${task.title}</b><br/>负责人：${task.fzrName || '--'}<br/>进度：${task.rwjd || 0}%<br/>预估工时：${task.ysgs || 0}h`;
    if (isGanttTaskOverdue(item)) {
      const days = Math.ceil((Date.now() - parseGanttDate(item.end_date).getTime()) / 86400000);
      tip += `<br/>⚠️ 已延期 ${days} 天`;
    }
    return tip;
  }
  if (item.type === 'project') {
    const phase = phaseList.value.find(p => p.id === item.phaseId);
    if (!phase) return item.text;
    let tip = `<b>${phase.title}</b><br/>负责人：${phase.fzrName || '--'}<br/>进度：${phase.jdjd || 0}%`;
    if (isGanttTaskOverdue(item)) {
      const days = Math.ceil((Date.now() - parseGanttDate(item.end_date).getTime()) / 86400000);
      tip += `<br/>⚠️ 已延期 ${days} 天`;
    }
    return tip;
  }
  return item.text;
};

// ====== 初始化甘特图 ======
let ganttInitialized = false;
let ganttEventsAttached = false;

const setupGanttConfig = () => {
  if (ganttEventsAttached) return;

  gantt.plugins({ tooltip: true });
  gantt.config.xml_date = '%Y-%m-%d';
  gantt.config.date_format = '%Y-%m-%d';
  gantt.config.row_height = 36;
  gantt.config.bar_height = 20;
  gantt.config.columns = [
    { name: 'text', label: '任务名称', width: 180, tree: true },
    { name: 'start_date', label: '开始日期', align: 'center', width: 110 },
    { name: 'end_date', label: '结束日期', align: 'center', width: 110 },
    {
      name: 'progress',
      label: '进度',
      align: 'center',
      width: 80,
      template: (task) => Math.round((task.progress || 0) * 100) + '%'
    }
  ];

  gantt.templates.task_class = (start, end, task) => (isGanttTaskOverdue(task) ? 'gantt-warning' : '');
  gantt.templates.tooltip_text = (start, end, task) => buildGanttTooltip(task);

  gantt.attachEvent('onTaskClick', (id) => {
    const item = gantt.getTask(id);
    if (item.type === 'task') {
      const task = taskList.value.find(t => t.id === item.taskId);
      if (task) openTaskForm(task);
    } else if (item.type === 'project') {
      const phase = phaseList.value.find(p => p.id === item.phaseId);
      if (phase) openPhaseForm(phase);
    }
    return true;
  });

  gantt.attachEvent('onAfterTaskUpdate', (id, item) => {
    if (item.type === 'task') {
      const task = taskList.value.find(t => t.id === item.taskId);
      if (task) {
        task.ksrq = formatGanttDate(item.start_date);
        task.jsrq = formatGanttDate(item.end_date);
        task.rwjd = Math.round(item.progress * 100);
        ElMessage.success('任务日期已更新');
      }
    } else if (item.type === 'project') {
      const phase = phaseList.value.find(p => p.id === item.phaseId);
      if (phase) {
        phase.ksrq = formatGanttDate(item.start_date);
        phase.jsrq = formatGanttDate(item.end_date);
        ElMessage.success('阶段日期已更新');
      }
    }
    gantt.render();
    return true;
  });

  ganttEventsAttached = true;
};

const initGantt = () => {
  if (!ganttContainer.value) return;
  setupGanttConfig();

  if (ganttInitialized && typeof gantt.destructor === 'function') {
    gantt.destructor();
    ganttInitialized = false;
  }

  gantt.init(ganttContainer.value);
  ganttInitialized = true;
  refreshGantt();
};

const setTimeScale = (scale) => {
  if (!ganttInitialized) return;
  // dhtmlx-gantt v8+ 使用 config.scales；旧的 scale_unit/date_scale/subscales 在 v9 无效
  switch (scale) {
    case 'day':
      gantt.config.scales = [
        { unit: 'day', step: 1, format: '%m-%d' },
        { unit: 'hour', step: 6, format: '%H' }
      ];
      break;
    case 'month':
      gantt.config.scales = [
        { unit: 'month', step: 1, format: '%Y-%m' },
        { unit: 'week', step: 1, format: '第%W周' }
      ];
      break;
    case 'week':
    default:
      gantt.config.scales = [
        { unit: 'week', step: 1, format: '第%W周' },
        { unit: 'day', step: 1, format: '%m-%d' }
      ];
      break;
  }
  gantt.render();
};

const changeTimeScale = (val) => {
  setTimeScale(val || timeScale.value);
};

// ====== 右键菜单 ======
const showGanttContextMenu = (e) => {
  // 模拟右键菜单，使用el-dropdown或自定义菜单，简单实现用浏览器confirm
  ElMessageBox.confirm('选择操作', '快捷菜单', {
    distinguishCancelAndClose: true,
    confirmButtonText: '新增阶段',
    cancelButtonText: '新增任务'
  }).then(() => {
    openPhaseForm();
  }).catch((action) => {
    if (action === 'cancel') {
      openTaskForm();
    }
  });
};

// ====== 甘特图操作 ======
const refreshGantt = () => {
  if (!ganttInitialized) {
    initGantt();
    return;
  }
  gantt.clearAll();
  gantt.parse({ data: buildGanttData() });
  setTimeScale(timeScale.value);
  gantt.setSizes();
};

const exportImage = () => {
  if (typeof gantt.exportToPNG === 'function') {
    gantt.exportToPNG();
    return;
  }
  ElMessage.warning('图片导出需启用 dhtmlx-gantt 导出插件');
};

const exportPDF = () => {
  if (typeof gantt.exportToPDF === 'function') {
    gantt.exportToPDF();
    return;
  }
  ElMessage.warning('PDF 导出需启用 dhtmlx-gantt 导出插件');
};

const toggleFullscreen = () => {
  const el = ganttContainer.value;
  if (el) {
    if (!document.fullscreenElement) {
      el.requestFullscreen();
    } else {
      document.exitFullscreen();
    }
  }
};

// ====== 阶段列表 ======
const phaseQuery = reactive({ title: '' });
const phaseDialogVisible = ref(false);
const phaseFormRef = ref(null);
const phaseFormMode = ref('add');
const phaseForm = reactive({
  id: '',
  title: '',
  fzr: '',
  ksrq: '',
  jsrq: '',
  zt: 0,
  jdmb: '',
  ssxm: projectId.value
});
const phaseRules = {
  title: [{ required: true, message: '请输入阶段名称', trigger: 'blur' }],
  fzr: [{ required: true, message: '请选择负责人', trigger: 'change' }],
  ksrq: [{ required: true, message: '请选择开始日期', trigger: 'change' }],
  jsrq: [{ required: true, message: '请选择结束日期', trigger: 'change' }]
};

const loadPhaseList = () => {
  // 模拟数据已存在
  ElMessage.success('阶段列表已刷新');
};

const resetPhaseQuery = () => {
  phaseQuery.title = '';
  loadPhaseList();
};

const openPhaseForm = (data) => {
  if (data) {
    phaseFormMode.value = 'edit';
    Object.assign(phaseForm, {
      id: data.id,
      title: data.title,
      fzr: data.fzr,
      ksrq: data.ksrq,
      jsrq: data.jsrq,
      zt: data.zt || 0,
      jdmb: data.jdmb || '',
      ssxm: projectId.value
    });
  } else {
    phaseFormMode.value = 'add';
    Object.assign(phaseForm, {
      id: '',
      title: '',
      fzr: '',
      ksrq: '',
      jsrq: '',
      zt: 0,
      jdmb: '',
      ssxm: projectId.value
    });
  }
  phaseDialogVisible.value = true;
};

const handleEditPhase = () => {
  if (phaseList.value.length === 0) {
    ElMessage.warning('请先添加阶段');
    return;
  }
  // 编辑第一个阶段
  openPhaseForm(phaseList.value[0]);
};

const handleDeletePhase = async () => {
  if (phaseList.value.length === 0) {
    ElMessage.warning('暂无阶段可删除');
    return;
  }
  try {
    await ElMessageBox.confirm('确认删除该阶段？', '提示', { type: 'warning' });
    phaseList.value.shift();
    ElMessage.success('删除成功');
    refreshGantt();
  } catch (e) {}
};

const submitPhaseForm = async () => {
  await phaseFormRef.value.validate();
  if (phaseFormMode.value === 'add') {
    const newPhase = {
      id: Date.now(),
      title: phaseForm.title,
      fzr: phaseForm.fzr,
      fzrName: phaseForm.fzr == 1 ? '张伟' : '李芳',
      ksrq: phaseForm.ksrq,
      jsrq: phaseForm.jsrq,
      jdjd: 0,
      zt: phaseForm.zt,
      ssxm: projectId.value
    };
    phaseList.value.push(newPhase);
    ElMessage.success('新增阶段成功');
  } else {
    const idx = phaseList.value.findIndex(p => p.id === phaseForm.id);
    if (idx > -1) {
      phaseList.value[idx] = { ...phaseList.value[idx], ...phaseForm };
      ElMessage.success('修改阶段成功');
    }
  }
  phaseDialogVisible.value = false;
  refreshGantt();
};

const handlePhaseDialogClose = () => {
  phaseDialogVisible.value = false;
  loadPhaseList();
  refreshGantt();
};

// ====== 任务列表 ======
const taskQuery = reactive({ title: '' });
const taskDialogVisible = ref(false);
const taskFormRef = ref(null);
const taskFormMode = ref('add');
const taskForm = reactive({
  id: '',
  title: '',
  ssjd: '',
  fzr: '',
  ksrq: '',
  jsrq: '',
  rwjd: 0,
  ysgs: 0,
  zt: 0,
  ssxm: projectId.value
});
const taskRules = {
  title: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  ssjd: [{ required: true, message: '请选择所属阶段', trigger: 'change' }],
  fzr: [{ required: true, message: '请选择负责人', trigger: 'change' }],
  ksrq: [{ required: true, message: '请选择开始日期', trigger: 'change' }],
  jsrq: [{ required: true, message: '请选择结束日期', trigger: 'change' }]
};

const loadTaskList = () => {
  ElMessage.success('任务列表已刷新');
};

const resetTaskQuery = () => {
  taskQuery.title = '';
  loadTaskList();
};

const openTaskForm = (data) => {
  if (data) {
    taskFormMode.value = 'edit';
    Object.assign(taskForm, {
      id: data.id,
      title: data.title,
      ssjd: data.ssjd,
      fzr: data.fzr,
      ksrq: data.ksrq,
      jsrq: data.jsrq,
      rwjd: data.rwjd || 0,
      ysgs: data.ysgs || 0,
      zt: data.zt || 0,
      ssxm: projectId.value
    });
  } else {
    taskFormMode.value = 'add';
    Object.assign(taskForm, {
      id: '',
      title: '',
      ssjd: '',
      fzr: '',
      ksrq: '',
      jsrq: '',
      rwjd: 0,
      ysgs: 0,
      zt: 0,
      ssxm: projectId.value
    });
  }
  taskDialogVisible.value = true;
};

const handleEditTask = () => {
  if (taskList.value.length === 0) {
    ElMessage.warning('请先添加任务');
    return;
  }
  openTaskForm(taskList.value[0]);
};

const handleDeleteTask = async () => {
  if (taskList.value.length === 0) {
    ElMessage.warning('暂无任务可删除');
    return;
  }
  try {
    await ElMessageBox.confirm('确认删除该任务？', '提示', { type: 'warning' });
    taskList.value.shift();
    ElMessage.success('删除成功');
    refreshGantt();
  } catch (e) {}
};

const submitTaskForm = async () => {
  await taskFormRef.value.validate();
  if (taskFormMode.value === 'add') {
    const newTask = {
      id: Date.now(),
      title: taskForm.title,
      ssjd: taskForm.ssjd,
      fzr: taskForm.fzr,
      fzrName: taskForm.fzr == 1 ? '张伟' : '李芳',
      ksrq: taskForm.ksrq,
      jsrq: taskForm.jsrq,
      rwjd: taskForm.rwjd,
      ysgs: taskForm.ysgs,
      zt: taskForm.zt,
      ssxm: projectId.value
    };
    taskList.value.push(newTask);
    ElMessage.success('新增任务成功');
  } else {
    const idx = taskList.value.findIndex(t => t.id === taskForm.id);
    if (idx > -1) {
      taskList.value[idx] = { ...taskList.value[idx], ...taskForm };
      ElMessage.success('修改任务成功');
    }
  }
  taskDialogVisible.value = false;
  refreshGantt();
};

const handleTaskDialogClose = () => {
  taskDialogVisible.value = false;
  loadTaskList();
  refreshGantt();
};

// ====== 高级查询 ======
const applyAdvancedQuery = () => {
  showAdvancedDrawer.value = false;
  // 应用高级查询过滤
  ElMessage.success('高级查询已应用');
  refreshGantt();
};

const resetAdvancedQuery = () => {
  Object.assign(advancedQuery, { title: '', yxj: '', fxdj: '', fzr: '' });
};

// ====== 任务详情跳转 ======
const goTaskDetail = (taskId) => {
  router.push({
    path: '/task/detail',
    query: { id: taskId, noLayout: 1 }
  });
};

// ====== 页签切换 ======
const handleTabClick = (tab) => {
  if (tab.paneName === 'gantt') {
    nextTick(() => initGantt());
  }
};

watch(activeTab, (tab) => {
  if (tab === 'gantt') {
    nextTick(() => initGantt());
  }
});

// ====== 生命周期 ======
onMounted(() => {
  mockGanttData();
  nextTick(() => {
    if (activeTab.value === 'gantt') {
      initGantt();
    }
  });
});

onUnmounted(() => {
  if (ganttInitialized && typeof gantt.destructor === 'function') {
    gantt.destructor();
    ganttInitialized = false;
  }
});

// ====== 关闭弹窗统一刷新 ======
const showDetailDialog = ref(false);
// 详情弹窗关闭时刷新
watch(showDetailDialog, (val) => {
  if (!val) {
    // 刷新概要数据
    ElMessage.info('数据已刷新');
  }
});

// 导出的图片/PDF功能使用gantt内置

</script>

<style scoped>
.gantt-workbench {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #f5f7fa;
  overflow: hidden;
}

/* 顶部概要 */
.project-summary {
  height: 90px;
  background: linear-gradient(135deg, #ffffff 0%, #f0f4ff 100%);
  padding: 12px 24px;
  border-bottom: 1px solid #e4e7ed;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.summary-row {
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}
.summary-row.compact {
  margin-top: 6px;
  gap: 30px;
}
.project-title {
  font-size: 20px;
  font-weight: 600;
  color: #1d2129;
  margin: 0;
  flex: 1;
}
.summary-item {
  font-size: 14px;
  color: #4e5969;
  display: flex;
  align-items: center;
  gap: 4px;
}
.summary-item label {
  font-weight: 500;
  color: #86909c;
}
.summary-item .el-progress {
  width: 120px;
  display: inline-block;
}

/* 主布局 */
.main-layout {
  display: flex;
  flex: 1;
  overflow: hidden;
}

/* 左侧导航 */
.left-nav {
  width: 25%;
  min-width: 260px;
  background: #ffffff;
  border-right: 1px solid #e4e7ed;
  overflow-y: auto;
  padding: 12px 0;
}
.nav-card {
  height: 100%;
}
.nav-tabs {
  height: 100%;
}
.nav-tabs :deep(.el-tabs__header) {
  margin: 0 12px 0 0;
}
.nav-tabs :deep(.el-tabs__content) {
  padding: 12px 16px;
}
.tab-badge {
  margin-left: 4px;
}
.quick-filter {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 8px;
}
.quick-filter .el-input,
.quick-filter .el-select {
  width: 100%;
}

/* 右侧内容 */
.right-content {
  flex: 1;
  overflow: hidden;
  background: #f5f7fa;
  padding: 12px 16px;
}
.gantt-container,
.phase-list-container,
.task-list-container {
  width: 100%;
  height: 100%;
  background: #ffffff;
  border-radius: 8px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

/* 甘特图工具栏 */
.gantt-toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 16px;
  background: #fafafa;
  border-bottom: 1px solid #e4e7ed;
  flex-shrink: 0;
  flex-wrap: wrap;
}
.gantt-chart {
  flex: 1;
  min-height: 0;
  position: relative;
}
.gantt-chart :deep(.gantt-task-content) {
  border-radius: 4px;
}
.gantt-chart :deep(.gantt-warning) .gantt-task-content {
  background: #f56c6c !important;
  animation: blinkWarning 1s ease-in-out infinite;
}
@keyframes blinkWarning {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}

/* 阶段卡片 */
.phase-cards {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 12px;
  align-content: start;
}
.phase-card {
  margin-bottom: 0;
}
.phase-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.phase-card-body p {
  margin: 4px 0;
  font-size: 13px;
  color: #4e5969;
}
.phase-card-body label {
  color: #86909c;
}

/* 列表工具栏 */
.list-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  background: #fafafa;
  border-bottom: 1px solid #e4e7ed;
  flex-shrink: 0;
  flex-wrap: wrap;
}

/* 任务表格 */
.task-list-container .el-table {
  flex: 1;
}

/* 滚动条 */
.left-nav::-webkit-scrollbar,
.phase-cards::-webkit-scrollbar {
  width: 6px;
}
.left-nav::-webkit-scrollbar-thumb,
.phase-cards::-webkit-scrollbar-thumb {
  background: #c0c4cc;
  border-radius: 3px;
}

/* 响应式 */
@media (max-width: 768px) {
  .left-nav {
    width: 100%;
    min-width: auto;
    border-right: none;
    border-bottom: 1px solid #e4e7ed;
    max-height: 300px;
  }
  .main-layout {
    flex-direction: column;
  }
  .project-summary {
    height: auto;
    padding: 8px 12px;
  }
  .summary-row.compact {
    gap: 10px;
  }
}
</style>

<!-- 全局样式补充 -->
<style>
.gantt-chart .gantt_task_progress {
  background: #409eff;
}
.gantt-chart .gantt_task_content {
  font-size: 12px;
}
.gantt-chart .gantt-warning .gantt_task_content::before {
  content: '⚠️ ';
}
</style>