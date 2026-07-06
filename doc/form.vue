<template>
<div class="jgbsgzmh-page">
    <!-- 左侧：报送导航树区域 -->
    <div class="left-tree-panel">
      <div class="tree-header">
        <h3>报送导航</h3>
      </div>
      <el-input
        v-model="treeFilterText"
        placeholder="搜索年度或类型..."
        prefix-icon="Search"
        clearable
        class="tree-search"
      />
      <el-tree
        ref="treeRef"
        :data="treeData"
        :props="treeProps"
        node-key="id"
        highlight-current
        default-expand-all
        :filter-node-method="filterTreeNode"
        @node-click="handleTreeNodeClick"
        class="custom-tree"
      >
        <template #default="{ node, data }">
          <div v-if="data.level === 1" class="tree-year-node">
            <span class="year-label">{{ data.label }}</span>
          </div>
          <div v-else class="tree-type-card">
            <div class="type-card-left">
              <span class="type-name">{{ data.label }}</span>
            </div>
            <div class="type-card-right">
              <el-tag
                :type="getStatusTagType(data.status)"
                size="small"
                effect="plain"
              >
                {{ data.status || '未开始' }}
              </el-tag>
            </div>
          </div>
        </template>
      </el-tree>
    </div>

    <!-- 右侧：报送数据管理区域 -->
    <div class="right-main-panel">
      <!-- 上方：查询条件与操作按钮区 -->
      <div class="query-toolbar-area">
        <!-- 第一行：查询条件 -->
        <el-form :inline="true" :model="queryForm" class="search-form">
          <el-form-item label="报送年度">
            <el-select v-model="queryForm.year" placeholder="请选择年度" clearable style="width: 140px;">
              <el-option
                v-for="y in yearOptions"
                :key="y"
                :label="y + '年'"
                :value="y"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="报送类型">
            <el-select v-model="queryForm.reportType" placeholder="请选择类型" clearable style="width: 180px;">
              <el-option
                v-for="t in reportTypeOptions"
                :key="t.value"
                :label="t.label"
                :value="t.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="报送状态">
            <el-select v-model="queryForm.status" placeholder="全部" clearable style="width: 120px;">
              <el-option label="全部" value="" />
              <el-option label="未开始" value="未开始" />
              <el-option label="进行中" value="进行中" />
              <el-option label="已完成" value="已完成" />
            </el-select>
          </el-form-item>
          <el-form-item label="报送名称">
            <el-input v-model="queryForm.name" placeholder="模糊搜索" clearable style="width: 200px;" />
          </el-form-item>
          <el-form-item>
            <lc-button name="查询" type="primary" icon="Search" link="" @click="handleSearch" />
            <lc-button name="重置" type="default" icon="Refresh" link="" @click="handleReset" style="margin-left: 8px;" />
          </el-form-item>
        </el-form>

        <!-- 第二行：操作按钮 -->
        <div class="action-buttons">
          <lc-button name="新增" type="primary" icon="Plus" :link="`/dynamic/323310373891608576/jgbsgzt_4856_0?mode=add`" />
          <lc-button name="修改" type="warning" icon="Edit" link="" @click="handleEditSelected" />
          <lc-button name="删除" type="danger" icon="Delete" link="" @click="handleBatchDelete" />
          <lc-button name="复制" type="success" icon="CopyDocument" link="" @click="handleCopySelected" />
        </div>
      </div>

      <!-- 下方：报送数据分页列表区（卡片视图） -->
      <div class="list-wrapper">
        <!-- LC_BLOCK: right_main -->
        <lc-list
          ref="lcListRef"
          table-name="lc_jcxxtbjd"
          form-open-type="dialog"
          view-type="card"
          :toolbar-buttons="[]"
          :row-buttons="[]"
          :show-search="false"
          :show-toolbar="false"
          :default-query-params="defaultQueryParams"
          @row-click="handleRowClick"
        >
          <!-- 自定义卡片内容 -->
          <template #card="{ row, handleCardClick, isSelected }">
            <div
              :class="['report-card', { 'card-selected': isSelected }]"
              @click="handleCardClick(row)"
            >
              <div class="card-main">
                <div class="card-left">
                  <div class="card-title" @click.stop="goToWorkbench(row)">
                    {{ row.reportName || '未命名报送' }}
                  </div>
                  <div class="card-info">
                    <span class="info-item">年度：{{ row.reportYear }}</span>
                    <span class="info-item">
                      类型：<el-tag size="small" type="primary">{{ row.reportType }}</el-tag>
                    </span>
                    <span class="info-item">机构：{{ row.orgName }}</span>
                    <span class="info-item">代码：{{ row.orgCode }}</span>
                    <span class="info-item">提交时间：{{ row.submitTime || '-' }}</span>
                    <span class="info-item">
                      状态：<el-tag :type="getStatusTagType(row.status)" size="small">{{ row.status || '未开始' }}</el-tag>
                    </span>
                    <span class="info-item">联系人：{{ row.contactPerson || '-' }}</span>
                    <span class="info-item">电话：{{ row.contactPhone || '-' }}</span>
                  </div>
                </div>
                <div class="card-right-top">
                  <lc-button name="修改" type="warning" size="small" icon="Edit" :link="`/dynamic/323310373891608576/jgbsgzt_4856_0?id=${row.id}&mode=edit`" />
                  <lc-button name="删除" type="danger" size="small" icon="Delete" link="" @click.stop="handleDeleteRow(row)" />
                </div>
              </div>
              <div class="card-bottom">
                <lc-button
                  v-for="btn in getModuleButtons(row.reportType)"
                  :key="btn.label"
                  :name="btn.label"
                  type="info"
                  size="small"
                  plain
                  :link="`/dynamic/323310373891608576/jgbsgzt_4856_0?id=${row.id}&mode=edit&tab=${btn.tab}`"
                />
              </div>
            </div>
          </template>
        </lc-list>
        <!-- /LC_BLOCK -->
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';
const queryForm = reactive({
  year: '',
  reportType: '',
  status: '',
  name: ''
});
const defaultQueryParams = ref({});


// ==================== 左侧导航树 ====================
const treeRef = ref(null);
const treeFilterText = ref('');
const treeData = ref([]);
const treeProps = { children: 'children', label: 'label' };

// 报送类型固定列表
const REPORT_TYPES = [
  { label: '基础信息报送', value: '基础信息报送' },
  { label: '年度改造计划报送', value: '年度改造计划报送' },
  { label: '一季度信息报送', value: '一季度信息报送' },
  { label: '二季度信息报送', value: '二季度信息报送' },
  { label: '三季度信息报送', value: '三季度信息报送' },
  { label: '四季度信息报送', value: '四季度信息报送' },
  { label: '年度验收信息报送', value: '年度验收信息报送' }
];

const yearOptions = ref([]);
const reportTypeOptions = REPORT_TYPES;

// 构建树数据：从后端获取所有年度，每个年度下挂7种类型
const buildTreeData = async () => {
  try {
    // 获取所有报送记录以提取年度列表
    const res = await request({
      url: '/lowCode/data/lc_jcxxtbjd/list',
      method: 'get',
      params: { pageNum: 1, pageSize: 9999 }
    });
    if (res.code === 200 && res.rows) {
      const rows = res.rows || [];
      const yearSet = new Set();
      rows.forEach(r => {
        if (r.reportYear) yearSet.add(r.reportYear);
      });
      const years = Array.from(yearSet).sort((a, b) => b - a);
      yearOptions.value = years;

      // 构建树节点
      const nodes = years.map(y => {
        const children = REPORT_TYPES.map(t => {
          // 计算该年度下该类型的完成状态
          const typeRows = rows.filter(r => r.reportYear === y && r.reportType === t.value);
          let status = '未开始';
          if (typeRows.length > 0) {
            const allSubmitted = typeRows.every(r => r.status === '已完成');
            const anyStarted = typeRows.some(r => r.status === '进行中' || r.status === '已完成');
            if (allSubmitted) status = '已完成';
            else if (anyStarted) status = '进行中';
            else status = '未开始';
          }
          return {
            id: `${y}_${t.value}`,
            label: t.label,
            level: 2,
            year: y,
            type: t.value,
            status: status
          };
        });
        return {
          id: `${y}`,
          label: `${y}年`,
          level: 1,
          year: y,
          children: children
        };
      });
      treeData.value = nodes;
    }
  } catch (e) {
    console.error('构建导航树失败', e);
  }
};

const filterTreeNode = (value, data) => {
  if (!value) return true;
  return data.label.includes(value) || (data.year && String(data.year).includes(value));
};

watch(treeFilterText, (val) => {
  treeRef.value?.filter(val);
});

const handleTreeNodeClick = (data) => {
  if (data.level === 2) {
    // 点击二级节点：筛选右侧列表
    defaultQueryParams.value = {
      reportYear: data.year,
      reportType: data.type
    };
    queryForm.year = data.year;
    queryForm.reportType = data.type;
  } else if (data.level === 1) {
    // 点击一级节点：仅筛选年度
    defaultQueryParams.value = {
      reportYear: data.year
    };
    queryForm.year = data.year;
    queryForm.reportType = '';
  }
};

// ==================== 右侧查询与列表 ====================
const lcListRef = ref(null);
const handleSearch = () => {
  const params = {};
  if (queryForm.year) params.reportYear = queryForm.year;
  if (queryForm.reportType) params.reportType = queryForm.reportType;
  if (queryForm.status) params.status = queryForm.status;
  if (queryForm.name) params.reportName = queryForm.name;
  defaultQueryParams.value = params;
};

const handleReset = () => {
  queryForm.year = '';
  queryForm.reportType = '';
  queryForm.status = '';
  queryForm.name = '';
  defaultQueryParams.value = {};
};

// ==================== 卡片内操作 ====================
const goToWorkbench = (row) => {
  // 通过 lc-button 的 link 跳转，此处仅作为点击标题的快捷方式
  // 实际上卡片标题点击应触发跳转，但 lc-button 已处理，这里用 window.open 或 router
  // 由于规范要求用 lc-button link，标题点击通过原生方式补充
  const url = `/dynamic/323310373891608576/jgbsgzt_4856_0?id=${row.id}&mode=edit`;
  window.open(url, '_self');
};

const handleDeleteRow = (row) => {
  ElMessageBox.confirm('确认删除该报送记录及所有关联子模块数据？', '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      await request({
        url: `/lowCode/data/lc_jcxxtbjd/${row.id}`,
        method: 'delete'
      });
      ElMessage.success('删除成功');
      lcListRef.value?.refresh();
    } catch (e) {
      ElMessage.error('删除失败');
    }
  }).catch(() => {});
};

const handleEditSelected = () => {
  // lc-list 内置选中逻辑，此处通过 ref 获取选中行
  // 由于 lc-list 未暴露选中行 API，这里提示用户从卡片操作
  ElMessage.warning('请点击卡片右上角的修改按钮进行操作');
};

const handleBatchDelete = () => {
  ElMessage.warning('请点击卡片右上角的删除按钮进行操作');
};

const handleCopySelected = () => {
  ElMessage.warning('请点击卡片右上角的操作按钮，或使用工具栏复制功能');
};

const handleRowClick = (row) => {
  // 行点击事件，可用于选中高亮
};

// ==================== 模块按钮映射 ====================
const moduleBtnMap = {
  '基础信息报送': [
    { label: '机构基础信息', tab: '0' },
    { label: '系统基础信息', tab: '1' },
    { label: '资源基础信息', tab: '2' }
  ],
  '年度改造计划报送': [
    { label: '投入计划', tab: '0' },
    { label: '资源采购计划', tab: '1' },
    { label: '系统改造计划', tab: '2' },
    { label: '其它任务计划', tab: '3' }
  ],
  '一季度信息报送': [
    { label: '总体进展', tab: '0' },
    { label: '存量替代情况', tab: '1' },
    { label: '系统替代情况', tab: '2' },
    { label: '产品使用问题台账', tab: '3' },
    { label: '开源技术使用情况', tab: '4' }
  ],
  '二季度信息报送': [
    { label: '总体进展', tab: '0' },
    { label: '存量替代情况', tab: '1' },
    { label: '系统替代情况', tab: '2' },
    { label: '产品使用问题台账', tab: '3' },
    { label: '开源技术使用情况', tab: '4' }
  ],
  '三季度信息报送': [
    { label: '总体进展', tab: '0' },
    { label: '存量替代情况', tab: '1' },
    { label: '系统替代情况', tab: '2' },
    { label: '产品使用问题台账', tab: '3' },
    { label: '开源技术使用情况', tab: '4' }
  ],
  '四季度信息报送': [
    { label: '总体进展', tab: '0' },
    { label: '存量替代情况', tab: '1' },
    { label: '系统替代情况', tab: '2' },
    { label: '产品使用问题台账', tab: '3' },
    { label: '开源技术使用情况', tab: '4' }
  ],
  '年度验收信息报送': [
    { label: '信创工作完成情况', tab: '0' },
    { label: '设备采购比例完成情况', tab: '1' },
    { label: '年度任务指标完成情况', tab: '2' },
    { label: '实施方案改造任务未完成情况', tab: '3' },
    { label: '上线情况', tab: '4' },
    { label: '采购中标情况', tab: '5' },
    { label: '信创替代路线情况', tab: '6' },
    { label: '信创经验分享情况', tab: '7' },
    { label: '信创审计情况', tab: '8' },
    { label: '开源治理落实情况', tab: '9' },
    { label: '信创整体推进相关数据情况（产品）', tab: '10' },
    { label: '信创整体推进相关数据情况（系统）', tab: '11' },
    { label: '建设完成情况', tab: '12' },
    { label: '系统使用情况', tab: '13' },
    { label: '文档资料情况', tab: '14' }
  ]
};

const getModuleButtons = (reportType) => {
  return moduleBtnMap[reportType] || [];
};

const getStatusTagType = (status) => {
  if (status === '已完成') return 'success';
  if (status === '进行中') return 'warning';
  return 'info';
};

// ==================== 生命周期 ====================
onMounted(() => {
  buildTreeData();
});
</script>

<style scoped>
.jgbsgzmh-page {
  display: flex;
  height: calc(100vh - 84px);
  overflow: hidden;
  background: #f5f7fa;
}

/* 左侧导航树 */
.left-tree-panel {
  width: 260px;
  min-width: 260px;
  background: #fff;
  border-right: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.tree-header {
  padding: 16px 16px 8px;
  border-bottom: 1px solid #ebeef5;
}

.tree-header h3 {
  margin: 0;
  font-size: 16px;
  color: #303133;
}

.tree-search {
  margin: 8px 16px;
}

.custom-tree {
  flex: 1;
  overflow-y: auto;
  padding: 8px 12px;
}

.tree-year-node {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  padding: 4px 0;
}

.tree-type-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  margin: 4px 0;
  background: #f8f9fc;
  border-radius: 8px;
  border: 1px solid #e8eaed;
  transition: all 0.2s;
}

.tree-type-card:hover {
  background: #ecf5ff;
  border-color: #c6e2ff;
}

.type-card-left .type-name {
  font-size: 13px;
  font-weight: 500;
  color: #303133;
}

/* 右侧主区域 */
.right-main-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: 16px;
}

.query-toolbar-area {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 12px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);
}

.search-form {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  align-items: center;
  margin-bottom: 12px;
}

.search-form .el-form-item {
  margin-bottom: 0;
}

.action-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  padding-top: 8px;
  border-top: 1px solid #ebeef5;
}

.list-wrapper {
  flex: 1;
  overflow: hidden;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);
  display: flex;
  flex-direction: column;
}

.list-wrapper :deep(.lc-list-container) {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.list-wrapper :deep(.lc-list-main) {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.list-wrapper :deep(.data-view-wrapper) {
  flex: 1;
  overflow-y: auto;
  min-height: 0;
  padding: 12px;
}

/* 自定义卡片样式 */
.report-card {
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 10px;
  padding: 16px;
  margin-bottom: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.report-card:hover {
  border-color: #c6e2ff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.15);
}

.report-card.card-selected {
  border-color: #409eff;
  background: #f0f7ff;
}

.card-main {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.card-left {
  flex: 1;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: #409eff;
  cursor: pointer;
  margin-bottom: 10px;
}

.card-title:hover {
  text-decoration: underline;
}

.card-info {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
}

.info-item {
  font-size: 13px;
  color: #606266;
}

.card-right-top {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
  margin-left: 16px;
}

.card-bottom {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px dashed #e4e7ed;
}

/* 树节点样式覆盖 */
:deep(.el-tree-node__content) {
  height: auto;
  padding: 2px 0;
}

:deep(.el-tree-node.is-current > .el-tree-node__content) {
  background: transparent;
}
</style>
