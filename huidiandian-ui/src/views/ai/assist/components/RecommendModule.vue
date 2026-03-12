<template>
    <div class="recommend-container">
        <div class="content-search-bar">
            <span class="system-name-label">系统名称：{{ moduleKeyword || '智能低代码平台' }}</span>
        </div>
        <div class="recommend-panel">
            <template v-if="!isAdjusting">
                <div class="panel-title">
                    <span>相关模块名称推荐</span>
                </div>

                <el-table :data="subsystemList" v-loading="moduleLoading"
                    :row-key="row => row.id ? (row.nodeType + '_' + row.id) : ('new_' + row.tempId)" default-expand-all
                    class="ai-tree-table" :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
                    header-row-class-name="table-header">
                    <el-table-column label="子系统和模块" prop="name" min-width="300">
                        <template #default="scope">
                            <div class="subsystem-row">
                                <span class="row-name">{{ scope.row.name }}</span>
                            </div>
                        </template>
                    </el-table-column>
                    <el-table-column label="类别" prop="nodeType" width="100">
                        <template #default="scope">
                            <el-tag size="small" :type="scope.row.nodeType === '1' ? '' : 'success'">
                                {{ scope.row.nodeType === '1' ? '子系统' : '模块' }}
                            </el-tag>
                        </template>
                    </el-table-column>
                    <el-table-column label="状态" width="100">
                        <template #default="scope">
                            <span :class="scope.row.id ? 'status-added' : 'status-not-added'">
                                {{ scope.row.id ? '已添加' : '未添加' }}
                            </span>
                        </template>
                    </el-table-column>
                    <el-table-column label="操作" width="220" align="left">
                        <template #default="scope">
                            <el-button v-if="scope.row.nodeType === '1'" type="primary" size="small" class="adjust-btn"
                                @click="handleEnterAdjustment(scope.row)">智能调整模块</el-button>
                            <el-button link type="primary" class="edit-link-btn"
                                @click="$emit(scope.row.nodeType === '1' ? 'edit-subsystem' : 'edit-module', scope.row)">修改</el-button>
                        </template>
                    </el-table-column>
                </el-table>
            </template>

            <ModuleAdjustment v-else :subsystem="currentSubsystem" @confirm="handleAdjustmentConfirm"
                @re-recommend="handleReRecommend" @back="isAdjusting = false" />
        </div>
    </div>
</template>

<script setup>
import { ref } from 'vue';
import ModuleAdjustment from './ModuleAdjustment.vue';

const props = defineProps({
    moduleKeyword: String,
    subsystemList: Array,
    moduleLoading: Boolean
});

const emit = defineEmits(['re-recommend-module', 'add-module', 'confirm-submit-module', 'module-analysis', 'batch-execute', 'adjust-module', 'edit-module', 'edit-subsystem']);

const isAdjusting = ref(false);
const currentSubsystem = ref(null);

function handleEnterAdjustment(row) {
    currentSubsystem.value = row;
    isAdjusting.value = true;
}

function handleAdjustmentConfirm() {
    emit('adjust-module'); // 通知父组件进行数据刷新
    isAdjusting.value = false;
}

function handleReRecommend(name) {
    emit('re-recommend-module', { subsystem: currentSubsystem.value, name });
}
</script>

<style scoped>
/* ===== 状态展示栏 ===== */
.content-search-bar {
    display: flex;
    align-items: center;
    background: #e1f3ff;
    padding: 10px 16px;
    border-radius: 4px;
    margin-bottom: 16px;
    border: none;
    box-shadow: none;
}

.system-name-label {
    font-size: 14px;
    font-weight: 700;
    color: #000;
}

.batch-exec-btn {
    margin-left: auto;
    background-color: #0076fe !important;
    border: none !important;
    border-radius: 4px !important;
    font-size: 13px !important;
    padding: 6px 12px !important;
}

.batch-exec-btn:hover {
    background-color: #0056bc !important;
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
    font-weight: 500;
}



.adjust-btn {
    font-size: 12px !important;
    padding: 3px 10px !important;
    height: 24px !important;
    background: #e1f3ff !important;
    color: #1a88e9 !important;
    border: 1px solid #b3d8ff !important;
    border-radius: 4px !important;
}

.adjust-btn:hover {
    background: #1a88e9 !important;
    color: #ffffff !important;
}

.edit-link-btn {
    font-size: 13px !important;
    margin-left: 12px !important;
}

.type-text {
    color: #1a88e9;
    font-size: 13px;
}

/* ===== 表格样式 ===== */
.subsystem-row {
    display: inline-flex;
    align-items: center;
    gap: 4px;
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

:deep(.ai-tree-table .table-header th) {
    background: linear-gradient(90deg, #f2f6ff 0%, #f7faff 100%) !important;
    color: #4a5a80 !important;
    font-weight: 700 !important;
    height: 44px;
}

:deep(.ai-tree-table .el-table__row td) {
    border-bottom: 1px solid #f2f5fc !important;
    padding: 12px 0 !important;
}
</style>
