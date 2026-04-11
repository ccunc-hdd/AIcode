<template>
    <div class="recommend-container">
        <div class="content-search-bar">
            <span class="system-name-label">系统名称：{{ moduleKeyword || '智能低代码平台' }}</span>
            <a class="re-recommend-link" @click="handleReRecommendField">请重新推荐字段</a>
        </div>
        <div class="recommend-panel">
            <!-- 推荐列表视图 -->
            <template v-if="!isAdjusting">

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
                    <el-table-column label="操作" width="220" align="left">
                        <template #default="scope">
                            <el-button v-if="scope.row.nodeType === '1'" type="primary" size="small" class="adjust-btn"
                                @click="handleEnterAdjustment(scope.row)">智能调整模块字段</el-button>
                            <!-- <el-button v-else size="small" type="primary" class="edit-link-btn"
                                @click="handleDesignForm(scope.row)">自定义表单</el-button> -->
                        </template>
                    </el-table-column>
                </el-table>
            </template>

            <!-- 智能调整视图 -->
            <FieldAdjustment v-else :subsystem="currentSubsystem" @back="isAdjusting = false"
                @confirm="isAdjusting = false" />
        </div>
    </div>
</template>

<script setup>
import { ref, getCurrentInstance } from 'vue';
import { useRouter } from 'vue-router';
import { listPage } from "@/api/lowCode/page";
import { getAppPath } from '@/utils/huidiandian';
import FieldAdjustment from './FieldAdjustment.vue';

const { proxy } = getCurrentInstance();
const router = useRouter();
const openAiDialog = inject('openAiDialog');

const props = defineProps({
    moduleKeyword: String,
    subsystemList: Array,
    fieldLoading: Boolean
});

const isAdjusting = ref(false);
const currentSubsystem = ref(null);

function handleEnterAdjustment(row) {
    currentSubsystem.value = row;
    isAdjusting.value = true;
}

async function handleDesignForm(row) {
    if (!row.id) return;
    try {
        // 1. 查询该模型下是否已经有表单页面
        const response = await listPage({ modelId: row.id, page: 1, size: 10, pageType: "form" });
        const pages = response.data.records || [];

        // 寻找类型为表单的页面。建表时会自动创建 pageType 为 'form' 的页面
        let targetPage = pages[0];
        if (targetPage) {
            const routeData = router.resolve(getAppPath(`/low-code/design-form/${targetPage.id}`));
            window.open(routeData.href, '_blank');
        } else {
            proxy.$modal.msgWarning("未找到关联的表单页面，请先创建或发布模块");
        }
    } catch (error) {
        console.error("handleDesignForm error", error);
        proxy.$modal.msgError("获取页面信息失败");
    }
}

// ==================== 迁移自 index.vue 的方法 ====================

function handleReRecommendField() {
    if (!openAiDialog) {
        proxy.$modal.msgWarning("AI 对话框加载失败");
        return;
    }
    openAiDialog('重新推荐字段', { keyword: props.moduleKeyword }, (resultText) => {
        proxy.$modal.msgSuccess('字段推荐已更新');
    });
}

function handleAddField() {
    proxy.$modal.msgSuccess('请添加字段');
}

function handleConfirmSubmitField() {
    proxy.$modal.msgSuccess('字段提交成功');
}

function handleFieldAnalysis(row) {
    proxy.$modal.msgSuccess(`正在分析"${row.name}"字段...`);
}

function handleEditField(row) {
    proxy.$modal.msgSuccess(`正在修改"${row.name}"字段详情...`);
}
</script>

<style scoped>
/* ===== 状态展示栏 ===== */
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

.system-name-label {
    font-size: 14px;
    font-weight: 700;
    color: #2c3e6b;
}

.re-recommend-link {
    margin-left: auto;
    color: #1890ff;
    font-size: 13px;
    cursor: pointer;
    text-decoration: none;
    white-space: nowrap;
    padding: 5px 14px;
    border-radius: 6px;
    border: 1px solid #d1e2ff;
    transition: all 0.25s ease;
    background: #f0f7ff;
    display: inline-flex;
    align-items: center;
}

.re-recommend-link:hover {
    color: #fff;
    background: linear-gradient(90deg, #1890ff, #3a7bd5);
    border-color: transparent;
    box-shadow: 0 3px 10px rgba(24, 144, 255, 0.3);
    transform: translateY(-1px);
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
    background: linear-gradient(90deg, #3a7bd5 0%, #5b9ef7 100%) !important;
    border: none !important;
    border-radius: 6px !important;
    box-shadow: 0 3px 10px rgba(58, 123, 213, 0.25) !important;
    font-weight: 500 !important;
    transition: all 0.2s ease;
}

:deep(.el-button--primary:hover) {
    box-shadow: 0 5px 15px rgba(58, 123, 213, 0.35) !important;
    transform: translateY(-1px);
}

.adjust-btn {
    font-size: 12px !important;
    padding: 3px 12px !important;
    height: 26px !important;
    background: linear-gradient(90deg, #3a7bd5 0%, #5b9ef7 100%) !important;
    color: #ffffff !important;
    border: none !important;
    border-radius: 6px !important;
    box-shadow: 0 3px 10px rgba(58, 123, 213, 0.25) !important;
    transition: all 0.2s ease;
}

.adjust-btn:hover {
    box-shadow: 0 5px 15px rgba(58, 123, 213, 0.35) !important;
    transform: translateY(-1px);
}

/* ===== 通用表格/树样式 ===== */
:deep(.el-table) {
    --el-table-border-color: #f2f5fc;
    --el-table-header-bg-color: transparent;
}

:deep(.el-table th) {
    background: linear-gradient(90deg, #f2f6ff 0%, #f7faff 100%) !important;
    color: #4a5a80 !important;
    font-weight: 700 !important;
    height: 46px;
    border-bottom: 1px solid #e4ecfb !important;
}

:deep(.el-table__row td) {
    padding: 12px 0 !important;
}

:deep(.el-table__expand-icon) {
    color: #3a7bd5 !important;
    font-size: 14px;
}

:deep(.el-table__placeholder) {
    width: 20px;
}

:deep(.el-table__indent) {
    padding-left: 16px !important;
}

/* ===== 表格样式 ===== */
.subsystem-row {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    white-space: nowrap;
}

.row-name {
    font-size: 13.5px;
    color: #2c3e6b;
    font-weight: 500;
}
</style>
