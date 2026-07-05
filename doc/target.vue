<template>
<div class="portal-root">
    <!-- 顶部区域：指标卡片 + 通知公告 -->
    <div class="portal-top">
      <div class="stats-section">
        <!-- LC_BLOCK: stats_bar -->
        <lc-stats
          service-code="api_stats_overview"
          layout="grid"
          :cols="4"
          theme="gradient"
        />
        <!-- /LC_BLOCK -->
      </div>
      <div class="message-section">
        <!-- LC_BLOCK: top_right -->
        <lc-message-list :simple="true" />
        <!-- /LC_BLOCK -->
      </div>
    </div>

    <!-- 中部区域：待办任务 + 常用功能导航 -->
    <el-row :gutter="20" class="portal-middle">
      <el-col :xs="24" :md="14" class="middle-left-col">
        <!-- LC_BLOCK: middle_left -->
        <el-card class="todo-card" shadow="hover">
          <template #header>
            <span class="todo-card-title">待办任务列表</span>
          </template>
          <el-tabs type="border-card" class="todo-tabs">
            <el-tab-pane label="系统清单" name="xtqd">
              <lc-todo-list table-name="lc_xtqd" />
            </el-tab-pane>
            <el-tab-pane label="等保管理" name="dbgl">
              <lc-todo-list table-name="lc_dbgl" />
            </el-tab-pane>
            <el-tab-pane label="资源模块" name="zymk">
              <lc-todo-list table-name="lc_zymk" />
            </el-tab-pane>
            <el-tab-pane label="合同管理" name="htgl">
              <lc-todo-list table-name="lc_htgl" />
            </el-tab-pane>
            <el-tab-pane label="系统申报" name="xtsb">
              <lc-todo-list table-name="lc_xtsb" />
            </el-tab-pane>
            <el-tab-pane label="改造进展" name="xcgzjz">
              <lc-todo-list table-name="lc_xcgzjz" />
            </el-tab-pane>
            <el-tab-pane label="上线运行数据" name="sxyxsj">
              <lc-todo-list table-name="lc_sxyxsj" />
            </el-tab-pane>
          </el-tabs>
        </el-card>
        <!-- /LC_BLOCK -->
      </el-col>
      <el-col :xs="24" :md="10" class="middle-right-col">
        <!-- NATIVE_BLOCK: middle_right -->
        <el-card class="nav-card" shadow="hover">
          <template #header>
            <span class="nav-card-title">常用功能导航</span>
          </template>
          <div class="nav-grid">
            <lc-button-link
              name="新增系统清单"
              link="/dynamic/lc_xtqd/form?mode=add"
              type="primary"
              icon="Plus"
              class="nav-btn-item"
            />
            <lc-button-link
              name="新增等保信息"
              link="/dynamic/lc_dbgl/form?mode=add"
              type="success"
              icon="Plus"
              class="nav-btn-item"
            />
            <lc-button-link
              name="新增资源记录"
              link="/dynamic/lc_zymk/form?mode=add"
              type="warning"
              icon="Plus"
              class="nav-btn-item"
            />
            <lc-button-link
              name="录入合同"
              link="/dynamic/lc_htgl/form?mode=add"
              type="danger"
              icon="Plus"
              class="nav-btn-item"
            />
            <lc-button-link
              name="系统申报"
              link="/dynamic/lc_xtsb/form?mode=add"
              type="info"
              icon="Plus"
              class="nav-btn-item"
            />
            <lc-button-link
              name="填报改造进展"
              link="/dynamic/lc_xcgzjz/form?mode=add"
              type="primary"
              icon="Plus"
              class="nav-btn-item"
            />
            <lc-button-link
              name="上线运行数据填报"
              link="/dynamic/lc_sxyxsj/form?mode=add"
              type="success"
              icon="Plus"
              class="nav-btn-item"
            />
          </div>
        </el-card>
        <!-- /NATIVE_BLOCK -->
      </el-col>
    </el-row>

    <!-- 下方区域：日程日历 + 数据统计图表 -->
    <el-row :gutter="20" class="portal-bottom">
      <el-col :xs="24" :md="12" class="bottom-left-col">
        <!-- LC_BLOCK: bottom_left -->
        <lc-calendar
          table-name="lc_xtsb"
          date-field-name="jhwcrq"
        />
        <!-- /LC_BLOCK -->
      </el-col>
      <el-col :xs="24" :md="12" class="bottom-right-col">
        <div class="chart-group">
          <!-- LC_BLOCK: bottom_right_chart1 -->
          <lc-chart
            service-code="api_chart_monthly_fill"
            chart-type="bar"
            chart-title="各月填报数量趋势"
            height="350px"
          />
          <!-- /LC_BLOCK -->
          <!-- LC_BLOCK: bottom_right_chart2 -->
          <lc-chart
            service-code="api_chart_xc_status"
            chart-type="pie"
            chart-title="负责系统信创状态分布"
            height="350px"
          />
          <!-- /LC_BLOCK -->
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
// 门户页面无需额外数据获取逻辑，所有 lc-* 组件内置数据加载能力
// 无 nativeBlocks 需要手动 fetch 数据
</script>

<style scoped>
.portal-root {
  width: 100%;
  min-height: 100%;
  padding: 20px;
  box-sizing: border-box;
  background-color: #f5f7fa;
}

/* 顶部区域 */
.portal-top {
  display: flex;
  align-items: flex-start;
  gap: 20px;
  margin-bottom: 20px;
}

.stats-section {
  flex: 1;
  min-width: 0;
}

.message-section {
  width: 320px;
  flex-shrink: 0;
}

/* 中部区域 */
.portal-middle {
  margin-bottom: 20px;
}

.middle-left-col,
.middle-right-col {
  margin-bottom: 20px;
}

.todo-card {
  height: 100%;
}

.todo-card-title {
  font-weight: 600;
  font-size: 16px;
}

.todo-tabs {
  min-height: 300px;
}

.todo-tabs :deep(.el-tabs__content) {
  padding: 0;
}

.todo-tabs :deep(.el-table) {
  margin-top: 0;
}

.todo-tabs :deep(.query-form) {
  margin-top: 0;
}

.nav-card {
  height: 100%;
}

.nav-card-title {
  font-weight: 600;
  font-size: 16px;
}

.nav-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.nav-btn-item {
  flex: 1 1 calc(50% - 12px);
  min-width: 140px;
}

/* 下方区域 */
.portal-bottom {
  margin-bottom: 20px;
}

.bottom-left-col,
.bottom-right-col {
  margin-bottom: 20px;
}

.chart-group {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .portal-top {
    flex-direction: column;
  }

  .message-section {
    width: 100%;
  }

  .nav-btn-item {
    flex: 1 1 100%;
  }
}
</style>
