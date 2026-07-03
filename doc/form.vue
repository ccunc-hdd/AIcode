<template>
  <div class="jgbsgzmh-root">
    <!-- LC_BLOCK: main -->
    <lc-list
      ref="lcListRef"
      table-name="lc_jcxxtbjd"
      view-type="card"
      :show-tree="true"
      tree-table-name="lc_jcxxtbjd"
      tree-relation-field="category_id"
      tree-title="报送完成状态"
      form-open-type="router"
      layout-mode="standard"
    >
      <!-- 自定义左侧树样式：卡片风格 + 点击查询功能 -->
      <template #tree-aside="{ treeData, treeProps, treeFilterText, treeTitle, handleTreeNodeClick, filterTreeNode, treeRef }">
        <div class="custom-tree-panel">
          <!-- 树面板标题 -->
          <div class="custom-tree-header">
            <h3 class="tree-title">{{ treeTitle }}</h3>
            <el-tag size="small" type="info" effect="plain">{{ treeData.length }} 项</el-tag>
          </div>
          <!-- 搜索框 -->
          <div class="custom-tree-search">
            <el-input
              :model-value="treeFilterText"
              @update:model-value="treeFilterText.value = $event"
              placeholder="请输入关键字搜索..."
              prefix-icon="Search"
              clearable
              size="default"
            />
          </div>
          <!-- 树组件 -->
          <div class="custom-tree-body">
            <el-tree
              :ref="(el) => treeRef.value = el"
              :data="treeData"
              :props="treeProps"
              node-key="id"
              highlight-current
              default-expand-all
              :filter-node-method="filterTreeNode"
              @node-click="handleTreeNodeClick"
            >
              <template #default="{ node, data }">
                <div class="custom-tree-node">
                  <el-icon class="tree-node-icon"><Folder /></el-icon>
                  <span class="tree-node-label">{{ node.label }}</span>
                  <span class="tree-node-count" v-if="data.count !== undefined">({{ data.count }})</span>
                </div>
              </template>
            </el-tree>
          </div>
        </div>
      </template>

      <!-- 卡片视图 -->
      <template #card="{ row, handleCardClick, isSelected }">
        <div
          class="custom-card"
          :class="{ 'card-selected': isSelected }"
          @click="handleCardClick(row)"
        >
          <div class="card-row">
            <span class="card-label">报送名称</span>
            <span class="card-value">{{ row.title }}</span>
          </div>
          <div class="card-row">
            <span class="card-label">机构名称</span>
            <span class="card-value">{{ row.jgmc }}</span>
          </div>
          <div class="card-row">
            <span class="card-label">机构代码</span>
            <span class="card-value">{{ row.orgcode }}</span>
          </div>
          <div class="card-row">
            <span class="card-label">联系人</span>
            <span class="card-value">{{ row.contactperson }}</span>
          </div>
          <div class="card-row">
            <span class="card-label">联系电话</span>
            <span class="card-value">{{ row.contactphone }}</span>
          </div>
          <div class="card-row">
            <span class="card-label">报送年度</span>
            <span class="card-value">{{ row.reportyear }}</span>
          </div>
          <div class="card-row">
            <span class="card-label">报送季度</span>
            <span class="card-value">{{ row.quarter }}</span>
          </div>
          <div class="card-row">
            <span class="card-label">报送类型</span>
            <span class="card-value">{{ row.infotype }}</span>
          </div>
          <div class="card-row">
            <span class="card-label">提交时间</span>
            <span class="card-value">{{ row.submit_time }}</span>
          </div>
          <div class="card-row">
            <span class="card-label">修改时间</span>
            <span class="card-value">{{ row.modifydate }}</span>
          </div>
          <div class="card-row">
            <span class="card-label">完成状态</span>
            <span class="card-value">
              <el-tag
                :type="getStatusType(row.category_id)"
                size="small"
                effect="plain"
              >
                {{ getCategoryText(row.category_id) }}
              </el-tag>
            </span>
          </div>
          <div class="card-row">
            <span class="card-label">备注说明</span>
            <span class="card-value">{{ row.summary }}</span>
          </div>
        </div>
      </template>
    </lc-list>
    <!-- /LC_BLOCK -->
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { Folder } from '@element-plus/icons-vue';
import useMetadataStore from '@/store/modules/metadata';

const lcListRef = ref(null);
const metadataStore = useMetadataStore();

/**
 * 分类树节点数据缓存
 * 通过调用分类树接口，构建 id -> label 的映射表
 */
const categoryMap = ref({});

/**
 * 从分类树接口获取树数据并构建映射表
 */
const fetchCategoryTree = async () => {
  try {
    const treeData = await metadataStore.getCategoryTree('lc_jcxxtbjd_category_id');
    const map = {};
    const flattenTree = (nodes) => {
      if (!nodes || !Array.isArray(nodes)) return;
      nodes.forEach((node) => {
        if (node.id !== undefined && node.id !== null) {
          map[node.id] = node.label || String(node.id);
        }
        if (node.children && Array.isArray(node.children)) {
          flattenTree(node.children);
        }
      });
    };
    flattenTree(treeData);
    categoryMap.value = map;
  } catch (error) {
    console.error('获取分类树数据失败:', error);
  }
};

/**
 * 根据 category_id 获取对应的分类文本
 * @param {string|number} categoryId - 完成状态 ID
 * @returns {string} 分类文本
 */
const getCategoryText = (categoryId) => {
  if (categoryId === undefined || categoryId === null || categoryId === '') {
    return '未知';
  }
  const text = categoryMap.value[categoryId];
  return text || String(categoryId);
};

/**
 * 根据完成状态 ID 返回对应的 el-tag 类型
 * @param {string|number} categoryId - 完成状态 ID
 * @returns {string} el-tag 的 type 属性值
 */
const getStatusType = (categoryId) => {
  if (categoryId === undefined || categoryId === null || categoryId === '') return 'info';
  const statusText = getCategoryText(categoryId);
  if (statusText.includes('已完成') || statusText.includes('完成')) return 'success';
  if (statusText.includes('进行中') || statusText.includes('处理中')) return 'warning';
  if (statusText.includes('未开始') || statusText.includes('待处理')) return 'info';
  if (statusText.includes('逾期') || statusText.includes('异常')) return 'danger';
  return 'info';
};

onMounted(() => {
  fetchCategoryTree();
});
</script>

<style scoped>
.jgbsgzmh-root {
  padding: 16px;
  height: calc(100vh - 84px);
  overflow: hidden;
}

.jgbsgzmh-root :deep(.lc-list-container) {
  height: 100%;
}

.jgbsgzmh-root :deep(.lc-list-layout) {
  height: 100%;
  display: flex;
  flex-direction: row;
}

.jgbsgzmh-root :deep(.lc-tree-aside) {
  width: 280px;
  flex-shrink: 0;
  border-right: 1px solid #ebeef5;
  overflow-y: auto;
}

.jgbsgzmh-root :deep(.lc-list-main) {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
  overflow: hidden;
}

.jgbsgzmh-root :deep(.data-view-wrapper) {
  flex: 1;
  overflow-y: auto;
  min-height: 0;
}

/* 卡片网格布局优化：一条数据占一行 */
.jgbsgzmh-root :deep(.card-view-custom) {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

/* ==================== 自定义左侧树面板样式（卡片风格） ==================== */
.custom-tree-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
}

.custom-tree-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 16px 12px 16px;
  border-bottom: 1px solid #f0f0f0;
  background: linear-gradient(135deg, #fafbfc 0%, #f5f7fa 100%);
}

.custom-tree-header .tree-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  letter-spacing: 0.5px;
}

.custom-tree-search {
  padding: 12px 16px;
  border-bottom: 1px solid #f0f0f0;
  background: #fff;
}

.custom-tree-search :deep(.el-input__wrapper) {
  border-radius: 8px;
  background: #f5f7fa;
  box-shadow: none;
  transition: all 0.3s;
}

.custom-tree-search :deep(.el-input__wrapper:hover) {
  background: #ebeef5;
}

.custom-tree-search :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1px #409eff inset;
}

.custom-tree-body {
  flex: 1;
  overflow-y: auto;
  padding: 8px 12px;
}

/* 树节点自定义样式 */
.custom-tree-node {
  display: flex;
  align-items: center;
  gap: 6px;
  width: 100%;
  padding: 4px 0;
}

.tree-node-icon {
  font-size: 16px;
  color: #909399;
  flex-shrink: 0;
}

.tree-node-label {
  font-size: 13px;
  color: #303133;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tree-node-count {
  font-size: 12px;
  color: #909399;
  flex-shrink: 0;
}

/* 树节点 hover 与选中状态 */
.custom-tree-body :deep(.el-tree-node__content) {
  height: 38px;
  border-radius: 8px;
  padding: 0 8px;
  margin-bottom: 2px;
  transition: all 0.2s;
}

.custom-tree-body :deep(.el-tree-node__content:hover) {
  background: #f5f7fa;
}

.custom-tree-body :deep(.el-tree-node.is-current > .el-tree-node__content) {
  background: linear-gradient(90deg, #ecf5ff, #d9ecff);
  color: #409eff;
  font-weight: 600;
}

.custom-tree-body :deep(.el-tree-node.is-current > .el-tree-node__content .tree-node-icon) {
  color: #409eff;
}

.custom-tree-body :deep(.el-tree-node.is-current > .el-tree-node__content .tree-node-label) {
  color: #409eff;
}

/* ==================== 卡片样式 ==================== */
.custom-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 16px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: #fff;
  cursor: pointer;
  transition: all 0.3s;
}

.custom-card:hover {
  border-color: #409eff;
  box-shadow: 0 2px 12px rgba(64, 158, 255, 0.15);
  transform: translateY(-1px);
}

.custom-card.card-selected {
  border-color: #409eff;
  box-shadow: 0 2px 12px rgba(64, 158, 255, 0.3);
  background: #ecf5ff;
}

.card-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.card-label {
  font-weight: 600;
  color: #606266;
  font-size: 13px;
  white-space: nowrap;
  min-width: 70px;
}

.card-value {
  color: #303133;
  font-size: 13px;
  word-break: break-all;
}
</style>