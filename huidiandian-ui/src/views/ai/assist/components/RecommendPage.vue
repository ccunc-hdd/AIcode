<template>
    <div class="recommend-container">
        <div class="content-search-bar">
            <el-input :model-value="pageKeyword" @update:model-value="$emit('update:pageKeyword', $event)" placeholder="请输入业务关键词" class="search-input" clearable />
            <a class="re-recommend-link" @click="$emit('re-recommend-page')">请重新推荐页面</a>
        </div>
        <div class="recommend-panel">
            <div class="panel-title">相关页面推荐</div>
            <div class="panel-actions">
                <el-button type="primary" @click="$emit('add-page')">添加</el-button>
                <el-button type="primary" @click="$emit('confirm-submit-page')">确认提交</el-button>
            </div>
            <el-table :data="pageRecommendList" v-loading="pageLoading" header-row-class-name="table-header">
                <el-table-column label="页面名称" prop="name" min-width="300">
                    <template #default="scope">
                        <div class="subsystem-row">
                            <el-icon class="expand-icon">
                                <ArrowRight />
                            </el-icon>
                            <span class="row-name">{{ scope.row.name }}</span>
                        </div>
                    </template>
                </el-table-column>
                <el-table-column label="类别" prop="category" width="120">
                    <template #default="scope">
                        <el-tag size="small" type="info">{{ scope.row.category }}</el-tag>
                    </template>
                </el-table-column>
                <el-table-column label="状态" width="100">
                    <template #default="scope">
                        <span :class="scope.row.added ? 'status-added' : 'status-not-added'">
                            {{ scope.row.added ? '已添加' : '未添加' }}
                        </span>
                    </template>
                </el-table-column>
                <el-table-column label="操作" width="200" align="left">
                    <template #default="scope">
                        <el-button v-if="scope.row.added" type="primary" size="small" class="analysis-btn"
                            @click="$emit('page-analysis', scope.row)">需求分析</el-button>
                    </template>
                </el-table-column>
            </el-table>
        </div>
    </div>
</template>

<script setup>
import { ArrowRight } from '@element-plus/icons-vue'

const props = defineProps({
    pageKeyword: String,
    pageRecommendList: Array,
    pageLoading: Boolean
});

defineEmits(['re-recommend-page', 'add-page', 'confirm-submit-page', 'page-analysis']);
</script>

<style scoped>
/* ===== 搜索栏 ===== */
.content-search-bar {
    display: flex;
    align-items: center;
    background: #fff;
    padding: 12px 20px;
    border-radius: 10px;
    margin-bottom: 16px;
    border: 1px solid #e4ecfb;
    box-shadow: 0 2px 10px rgba(58, 123, 213, 0.07);
    transition: box-shadow 0.2s;
}

.content-search-bar:hover {
    box-shadow: 0 4px 16px rgba(58, 123, 213, 0.12);
}

.search-input {
    flex: 1;
    max-width: 520px;
}

:deep(.search-input .el-input__wrapper) {
    border-radius: 8px;
    box-shadow: 0 0 0 1px #dde6f7 inset !important;
    background: #f7faff;
    transition: all 0.2s;
}

:deep(.search-input .el-input__wrapper:hover),
:deep(.search-input .el-input__wrapper.is-focus) {
    box-shadow: 0 0 0 1px #3a7bd5 inset !important;
    background: #fff;
}

.re-recommend-link {
    margin-left: auto;
    color: #3a7bd5;
    font-size: 13px;
    cursor: pointer;
    text-decoration: none;
    white-space: nowrap;
    padding: 4px 12px;
    border-radius: 6px;
    border: 1px solid #c5d7f7;
    transition: all 0.18s ease;
    background: #f0f5ff;
}

.re-recommend-link:hover {
    color: #fff;
    background: linear-gradient(90deg, #3a7bd5, #5b9ef7);
    border-color: transparent;
    box-shadow: 0 3px 10px rgba(58, 123, 213, 0.3);
}

/* ===== 推荐面板 ===== */
.recommend-panel {
    background: #fff;
    border-radius: 12px;
    border: 1px solid #e4ecfb;
    padding: 0;
    overflow: hidden;
    box-shadow: 0 4px 20px rgba(58, 123, 213, 0.08);
    transition: box-shadow 0.2s;
}

.recommend-panel:hover {
    box-shadow: 0 6px 28px rgba(58, 123, 213, 0.13);
}

.panel-title {
    background: linear-gradient(90deg, #eef3ff 0%, #f5f8ff 100%);
    padding: 12px 20px;
    font-size: 14px;
    font-weight: 700;
    color: #2c3e6b;
    border-bottom: 1px solid #e4ecfb;
    letter-spacing: 0.4px;
    position: relative;
    display: flex;
    align-items: center;
    justify-content: space-between;
}

.panel-title::before {
    content: '';
    position: absolute;
    left: 0;
    top: 0;
    bottom: 0;
    width: 4px;
    background: linear-gradient(180deg, #3a7bd5, #5b9ef7);
    border-radius: 0 2px 2px 0;
}

.panel-actions {
    padding: 14px 20px;
    border-bottom: 1px solid #f2f5fc;
    display: flex;
    justify-content: center;
    gap: 10px;
    background: #fafcff;
}

:deep(.el-button--primary) {
    background: linear-gradient(90deg, #3a7bd5 0%, #5b9ef7 100%);
    border: none;
    border-radius: 8px;
    box-shadow: 0 3px 10px rgba(58, 123, 213, 0.25);
    font-weight: 500;
}

/* ===== 表格样式 ===== */
.subsystem-row {
    display: inline-flex;
    align-items: center;
    gap: 4px;
}

.expand-icon {
    font-size: 14px;
    color: #3a7bd5;
    margin-right: 4px;
}

.row-name {
    font-size: 13.5px;
    color: #2c3e6b;
    font-weight: 500;
}

.status-added {
    color: #67C23A;
    font-size: 12px;
    background: #edf9f1;
    border: 1px solid #b8eac5;
    border-radius: 4px;
    padding: 1px 7px;
}

.status-not-added {
    color: #909399;
    font-size: 12px;
}

.analysis-btn {
    font-size: 12px !important;
    padding: 3px 10px !important;
    height: 24px !important;
    background: linear-gradient(90deg, #3a7bd5, #5b9ef7) !important;
    border: none !important;
}

:deep(.table-header th) {
    background: linear-gradient(90deg, #f2f6ff 0%, #f7faff 100%) !important;
    color: #4a5a80 !important;
    font-weight: 700 !important;
    height: 44px;
}

:deep(.el-table__row td) {
    border-bottom: 1px solid #f2f5fc !important;
    padding: 12px 0 !important;
}
</style>
