<template>
<div class="portal-root">
    <el-row :gutter="0" class="portal-container">
      <!-- 左侧栏 25% -->
      <el-col :span="6" class="left-panel">
        <div class="left-tabs-wrapper">
          <!-- 左侧纵向页签：部门工作总览、团队协作、统计分析 -->
          <el-tabs
            v-model="activeLeftTab"
            tab-position="left"
            class="left-tabs"
            @tab-click="handleLeftTabClick"
          >
            <el-tab-pane label="部门工作总览" name="overview">
              <template #label>
                <span class="tab-label-with-badge">
                  部门工作总览
                  <el-badge :value="todoCount" class="tab-badge" />
                </span>
              </template>
            </el-tab-pane>
            <el-tab-pane label="团队协作" name="collab">
              <template #label>
                <span class="tab-label-with-badge">
                  团队协作
                  <el-badge :value="todoCount" class="tab-badge" />
                </span>
              </template>
            </el-tab-pane>
            <el-tab-pane label="统计分析" name="stats">
              <template #label>
                <span class="tab-label-with-badge">
                  统计分析
                  <el-badge :value="todoCount" class="tab-badge" />
                </span>
              </template>
            </el-tab-pane>
          </el-tabs>

          <!-- 下方横向页签：待办通知、消息提醒 -->
          <div class="bottom-tabs-wrapper">
            <el-tabs v-model="activeBottomTab" class="bottom-tabs">
              <el-tab-pane label="待办通知" name="todo">
                <!-- LC_BLOCK: left-todo -->
                <lc-todo-list :simple="true" />
                <!-- /LC_BLOCK -->
              </el-tab-pane>
              <el-tab-pane label="消息提醒" name="message">
                <!-- LC_BLOCK: left-message -->
                <lc-message-list />
                <!-- /LC_BLOCK -->
              </el-tab-pane>
            </el-tabs>
          </div>
        </div>
      </el-col>

      <!-- 右侧栏 75% -->
      <el-col :span="18" class="right-panel">
        <!-- 根据左侧选中页签动态切换内容 -->
        <!-- 部门工作总览 -->
        <div v-if="activeLeftTab === 'overview'" class="tab-content">
          <el-tabs v-model="activeOverviewTab" class="overview-tabs">
            <el-tab-pane label="部门工作计划" name="plan">
              <!-- LC_BLOCK: tab-overview-plan -->
              <lc-list
                ref="planListRef"
                table-name="lc_gzjh"
                view-type="card"
                form-open-type="dialog"
                layout-mode="compact"
              />
              <!-- /LC_BLOCK -->
              <!-- NATIVE_BLOCK: tab-overview-plan-progress -->
              <el-card class="native-block progress-block" shadow="hover">
                <template #header>
                  <span>整体完成率</span>
                </template>
                <el-progress
                  :percentage="planProgress.progressRate"
                  :format="() => `${planProgress.doneCount || 0}/${planProgress.totalCount || 0}`"
                  :status="planProgress.progressRate === 100 ? 'success' : 'active'"
                />
              </el-card>
              <!-- /NATIVE_BLOCK -->
            </el-tab-pane>
            <el-tab-pane label="部门督查督办" name="supervise">
              <!-- LC_BLOCK: tab-overview-supervise -->
              <lc-list
                ref="superviseListRef"
                table-name="lc_dcdbxm"
                view-type="table"
                form-open-type="dialog"
                layout-mode="compact"
              />
              <!-- /LC_BLOCK -->
            </el-tab-pane>
            <el-tab-pane label="部门内容管理" name="content">
              <!-- LC_BLOCK: tab-overview-content -->
              <lc-list
                ref="contentListRef"
                table-name="lc_nrfb"
                view-type="table"
                form-open-type="dialog"
                layout-mode="compact"
              />
              <!-- /LC_BLOCK -->
            </el-tab-pane>
          </el-tabs>
        </div>

        <!-- 团队协作 -->
        <div v-if="activeLeftTab === 'collab'" class="tab-content">
          <el-tabs v-model="activeCollabTab" class="collab-tabs">
            <el-tab-pane label="待审批" name="approval">
              <!-- LC_BLOCK: tab-collab-approval -->
              <lc-list
                ref="approvalListRef"
                table-name="lc_gzjh"
                view-type="table"
                form-open-type="dialog"
                layout-mode="compact"
              />
              <!-- /LC_BLOCK -->
            </el-tab-pane>
            <el-tab-pane label="我发起的" name="initiated">
              <!-- LC_BLOCK: tab-collab-initiated -->
              <lc-list
                ref="initiatedListRef"
                table-name="lc_gzjh"
                view-type="table"
                form-open-type="dialog"
                layout-mode="compact"
              />
              <!-- /LC_BLOCK -->
            </el-tab-pane>
            <el-tab-pane label="部门协作统计" name="collab-stats">
              <!-- LC_BLOCK: tab-collab-stats -->
              <lc-stats
                service-code="api_stats_dept_collab"
                layout="grid"
                title="部门协作统计"
                theme="glass"
              />
              <!-- /LC_BLOCK -->
              <!-- LC_BLOCK: tab-collab-chart -->
              <lc-chart
                service-code="api_chart_collab_trend"
                chart-type="line"
                chart-title="协作趋势图"
                height="400px"
              />
              <!-- /LC_BLOCK -->
            </el-tab-pane>
          </el-tabs>
        </div>

        <!-- 统计分析 -->
        <div v-if="activeLeftTab === 'stats'" class="tab-content">
          <!-- LC_BLOCK: tab-stats-overview -->
          <lc-stats
            service-code="api_stats_overview"
            layout="grid"
            title="关键指标"
            theme="gradient"
          />
          <!-- /LC_BLOCK -->
          <el-row :gutter="20" class="chart-nav-row">
            <el-col :xs="24" :sm="12" :md="12" :lg="6">
              <!-- LC_BLOCK: tab-stats-chart-plan -->
              <lc-chart
                service-code="api_chart_plan_dist"
                chart-type="pie"
                chart-title="计划进度分布"
                height="300px"
              />
              <!-- /LC_BLOCK -->
            </el-col>
            <el-col :xs="24" :sm="12" :md="12" :lg="6">
              <!-- LC_BLOCK: tab-stats-chart-supervise -->
              <lc-chart
                service-code="api_chart_supervise_dist"
                chart-type="pie"
                chart-title="督办状态分布"
                height="300px"
              />
              <!-- /LC_BLOCK -->
            </el-col>
            <el-col :xs="24" :sm="12" :md="12" :lg="6">
              <!-- LC_BLOCK: tab-stats-chart-content -->
              <lc-chart
                service-code="api_chart_content_dist"
                chart-type="pie"
                chart-title="内容栏目占比"
                height="300px"
              />
              <!-- /LC_BLOCK -->
            </el-col>
            <el-col :xs="24" :sm="12" :md="12" :lg="6">
              <!-- LC_BLOCK: tab-stats-chart-workload -->
              <lc-chart
                service-code="api_chart_workload_rank"
                chart-type="bar"
                chart-title="成员工作量排行"
                height="300px"
              />
              <!-- /LC_BLOCK -->
            </el-col>
          </el-row>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { getLcData } from '@/api/lc/dataService';

// 左侧页签
const activeLeftTab = ref('overview');
const activeBottomTab = ref('todo');
const todoCount = ref(0);

// 右侧子页签
const activeOverviewTab = ref('plan');
const activeCollabTab = ref('approval');

// 列表 refs
const planListRef = ref(null);
const superviseListRef = ref(null);
const contentListRef = ref(null);
const approvalListRef = ref(null);
const initiatedListRef = ref(null);

// 原生区块：部门工作计划整体完成率进度条
const planProgress = ref({
  totalCount: 0,
  doneCount: 0,
  progressRate: 0
});

onMounted(async () => {
  try {
    const res = await getLcData('api_native_plan_progress');
    if (res.code === 200 && res.data) {
      const data = Array.isArray(res.data) ? res.data[0] : res.data;
      planProgress.value = {
        totalCount: data.totalCount || 0,
        doneCount: data.doneCount || 0,
        progressRate: data.progressRate || 0
      };
    }
  } catch (e) {
    // 静默处理
  }
});

const handleLeftTabClick = (tab) => {
  // 左侧页签切换逻辑（如有需要可扩展）
};
</script>

<style scoped>
.portal-root {
  height: calc(100vh - 84px);
  overflow: hidden;
}

.portal-container {
  height: 100%;
}

.left-panel {
  height: 100%;
  border-right: 1px solid #ebeef5;
  background: #fafafa;
}

.left-tabs-wrapper {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.left-tabs {
  flex: 1;
  overflow-y: auto;
}

.left-tabs :deep(.el-tabs__content) {
  display: none;
}

.tab-label-with-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.tab-badge {
  margin-left: 4px;
}

.bottom-tabs-wrapper {
  border-top: 1px solid #ebeef5;
  padding: 8px 0;
  background: #fff;
}

.bottom-tabs {
  padding: 0 12px;
}

.right-panel {
  height: 100%;
  overflow-y: auto;
  padding: 16px 20px;
  background: #fff;
}

.tab-content {
  min-height: 100%;
}

.overview-tabs,
.collab-tabs {
  margin-bottom: 16px;
}

.native-block {
  margin-top: 16px;
}

.progress-block {
  margin-top: 16px;
}

.chart-nav-row {
  margin-top: 20px;
}

/* 响应式调整 */
@media (max-width: 1200px) {
  .left-panel {
    flex: 0 0 30%;
    max-width: 30%;
  }
  .right-panel {
    flex: 0 0 70%;
    max-width: 70%;
  }
}

@media (max-width: 768px) {
  .portal-container {
    flex-direction: column;
  }
  .left-panel {
    flex: 0 0 100%;
    max-width: 100%;
    height: auto;
    border-right: none;
    border-bottom: 1px solid #ebeef5;
  }
  .right-panel {
    flex: 0 0 100%;
    max-width: 100%;
    height: auto;
  }
}
</style>
