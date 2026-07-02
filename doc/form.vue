<template>
  <div class="jgbsgzmh-root">
    <!-- LC_BLOCK: main -->
    <lc-list
      ref="lcListRef"
      table-name="lc_jcxxtbjd"
      form-open-type="dialog"
      :show-tree="true"
      tree-table-name="lc_jcxxtbjd"
      tree-relation-field="reportyear"
      tree-title="报送年度与类型"
      view-type="list"
      layout-mode="standard"
      :card-view="false"
    >
      <template #default="{ row }">
        <div class="custom-card">
          <div class="card-header">
            <div class="header-left">
              <span class="year-badge">{{ row.reportyear || '--' }}</span>
              <span class="divider">|</span>
              <span class="type-text">{{ row.reporttype || '--' }}</span>
              <el-tag
                :type="row.status === '已报送' ? 'success' : row.status === '待报送' ? 'warning' : 'info'"
                size="small"
                effect="plain"
                class="status-tag"
              >
                {{ row.status || '--' }}
              </el-tag>
            </div>
            <div class="header-right">
              <el-icon class="header-icon"><Document /></el-icon>
            </div>
          </div>
          <div class="card-body">
            <div class="info-item">
              <el-icon class="info-icon"><OfficeBuilding /></el-icon>
              <div class="info-content">
                <span class="info-label">报送单位</span>
                <span class="info-value">{{ row.reportunit || '--' }}</span>
              </div>
            </div>
            <div class="info-item">
              <el-icon class="info-icon"><Clock /></el-icon>
              <div class="info-content">
                <span class="info-label">报送时间</span>
                <span class="info-value">{{ row.reporttime || '--' }}</span>
              </div>
            </div>
            <div class="info-item">
              <el-icon class="info-icon"><User /></el-icon>
              <div class="info-content">
                <span class="info-label">联系人</span>
                <span class="info-value">{{ row.contactperson || '--' }}</span>
              </div>
            </div>
            <div class="info-item">
              <el-icon class="info-icon"><Phone /></el-icon>
              <div class="info-content">
                <span class="info-label">联系电话</span>
                <span class="info-value">{{ row.contactphone || '--' }}</span>
              </div>
            </div>
          </div>
          <div class="card-footer">
            <el-button
              type="primary"
              plain
              size="small"
              :icon="View"
              @click="handleDetail(row)"
            >
              查看详情
            </el-button>
            <el-button
              type="warning"
              plain
              size="small"
              :icon="Edit"
              @click="handleEdit(row)"
            >
              编辑
            </el-button>
          </div>
        </div>
      </template>
    </lc-list>
    <!-- /LC_BLOCK -->
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  Document,
  OfficeBuilding,
  Clock,
  User,
  Phone,
  View,
  Edit
} from '@element-plus/icons-vue'

const lcListRef = ref(null)
const router = useRouter()

const handleDetail = (row) => {
  // 根据实际业务逻辑跳转到对应的详情页
  // 可选路由列表：
  // 机构报送工作门户(/dynamic/323310373891608576/jgbsgzmh_8857_0)
  // 机构报送工作台(/dynamic/323310373891608576/jgbsgzt_4856_0)
  // 报送进度监测工作门户(/dynamic/323310373891608576/bsjdjcgzmh_541_0)
  // 基础数据报送工作台(/dynamic/323310373891608576/bxjgjcsjbsgzt_419_0)
  // 年度改造计划报送工作台(/dynamic/323310373891608576/bxjgndgzjhbsgzt_3432_0)
  // 信创信息季度报送工作台(/dynamic/323310373891608576/bxjgxcxxjdbsgzt_4855_0)
  // 年度验收信息报送工作台(/dynamic/323310373891608576/bxjgxcxxndysbsgzt_4182_0)
  router.push('/dynamic/323310373891608576/jgbsgzmh_8857_0')
}

const handleEdit = (row) => {
  if (lcListRef.value) {
    lcListRef.value.openFormDialog(row)
  }
}
</script>

<style scoped>
.jgbsgzmh-root {
  padding: 20px;
  height: calc(100vh - 84px);
  overflow: hidden;
  background: #f0f2f5;
}

.jgbsgzmh-root :deep(.lc-list-container) {
  height: 100%;
}

.jgbsgzmh-root :deep(.lc-list-layout) {
  height: 100%;
  display: flex;
  flex-direction: row;
}

.jgbsgzmh-root :deep(.lc-list-main) {
  height: 100%;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.jgbsgzmh-root :deep(.data-view-wrapper) {
  flex: 1;
  overflow-y: auto;
  min-height: 0;
  padding: 4px;
}

/* 左侧树面板美化 */
.jgbsgzmh-root :deep(.lc-list-tree-panel) {
  background: #ffffff;
  border-radius: 12px;
  padding: 16px;
  margin-right: 16px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);
  border: 1px solid #e5e7eb;
}

.jgbsgzmh-root :deep(.lc-list-tree-panel .el-tree) {
  background: transparent;
}

.jgbsgzmh-root :deep(.lc-list-tree-panel .el-tree-node__content) {
  border-radius: 8px;
  margin: 2px 0;
  padding: 6px 10px;
  transition: all 0.2s ease;
}

.jgbsgzmh-root :deep(.lc-list-tree-panel .el-tree-node__content:hover) {
  background: #f3f4f6;
}

.jgbsgzmh-root :deep(.lc-list-tree-panel .el-tree-node.is-current > .el-tree-node__content) {
  background: #eff6ff;
  color: #2563eb;
  font-weight: 600;
}

.jgbsgzmh-root :deep(.lc-list-tree-panel .el-tree-node__label) {
  font-size: 14px;
}

.jgbsgzmh-root :deep(.lc-list-tree-title) {
  font-size: 16px;
  font-weight: 700;
  color: #111827;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 2px solid #e5e7eb;
  display: flex;
  align-items: center;
  gap: 8px;
}

.jgbsgzmh-root :deep(.lc-list-tree-title::before) {
  content: '';
  display: inline-block;
  width: 4px;
  height: 18px;
  background: #2563eb;
  border-radius: 2px;
}

/* 隐藏默认表格和卡片视图 */
.jgbsgzmh-root :deep(.lc-list-main .el-table) {
  display: none !important;
}

.jgbsgzmh-root :deep(.lc-list-main .el-card) {
  display: none !important;
}

.jgbsgzmh-root :deep(.lc-list-main .card-list) {
  display: none !important;
}

.jgbsgzmh-root :deep(.lc-list-main .list-view) {
  display: block !important;
}

/* 自定义卡片样式 */
.custom-card {
  background: #ffffff;
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 16px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);
  border: 1px solid #e5e7eb;
  transition: all 0.3s ease;
  position: relative;
  overflow: hidden;
}

.custom-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 4px;
  height: 100%;
  background: linear-gradient(180deg, #2563eb 0%, #7c3aed 100%);
  border-radius: 4px 0 0 4px;
}

.custom-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
  border-color: #d1d5db;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px dashed #e5e7eb;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.year-badge {
  display: inline-flex;
  align-items: center;
  padding: 4px 12px;
  background: linear-gradient(135deg, #eff6ff 0%, #dbeafe 100%);
  color: #1e40af;
  border-radius: 20px;
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.divider {
  color: #d1d5db;
  font-size: 18px;
  font-weight: 300;
}

.type-text {
  font-size: 15px;
  font-weight: 500;
  color: #374151;
}

.status-tag {
  margin-left: 4px;
}

.header-right {
  display: flex;
  align-items: center;
}

.header-icon {
  font-size: 24px;
  color: #9ca3af;
}

.card-body {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 12px 20px;
  margin-bottom: 16px;
}

.info-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 8px 12px;
  background: #f9fafb;
  border-radius: 8px;
  transition: background 0.2s ease;
}

.info-item:hover {
  background: #f3f4f6;
}

.info-icon {
  font-size: 18px;
  color: #6b7280;
  margin-top: 2px;
  flex-shrink: 0;
}

.info-content {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.info-label {
  font-size: 12px;
  color: #9ca3af;
  font-weight: 500;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.info-value {
  font-size: 14px;
  color: #111827;
  font-weight: 500;
  word-break: break-all;
}

.card-footer {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
  padding-top: 12px;
  border-top: 1px solid #f3f4f6;
}

.card-footer .el-button {
  border-radius: 8px;
  font-weight: 500;
  transition: all 0.2s ease;
}

.card-footer .el-button:hover {
  transform: translateY(-1px);
}
</style>