<template>
    <div class="recommend-container">
        <div class="content-search-bar" v-if="!isAdjusting">
            <span class="system-name-label">系统名称：{{ moduleKeyword || '智能低代码平台' }}</span>
        </div>
        <div class="recommend-panel">
            <template v-if="!isAdjusting">
                <div class="panel-actions">
                    <el-button type="primary" @click="handleConfirmSubmit">确认提交排序</el-button>
                </div>

                    <el-table :key="tableKey" id="moduleDragTable" :data="localSubsystemList" v-loading="moduleLoading || innerLoading"
                        :row-key="row => row.id ? (row.nodeType + '_' + row.id) : ('new_' + row.tempId)" default-expand-all
                        class="ai-tree-table" :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
                        header-row-class-name="table-header">
                        <el-table-column label="子系统和模块" prop="name" min-width="300">
                            <template #default="scope">
                                <div class="subsystem-row">
                                    <el-icon class="drag-handle"><Rank /></el-icon>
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
                            <el-button size="small" type="primary" class="edit-link-btn"
                                @click="scope.row.nodeType === '1' ? handleEditSubsystem(scope.row) : handleEditModule(scope.row)">修改</el-button>
                            <el-button v-if="scope.row.id && scope.row.nodeType === '2'" size="small" type="danger" icon="Delete"
                                @click.stop="handleDeleteNode(scope.row)">删除</el-button>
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
import { ref, getCurrentInstance, watch, onMounted, nextTick, inject } from 'vue';
import { useRouter } from 'vue-router';
import { Rank } from '@element-plus/icons-vue';
import { getAppPath } from '@/utils/huidiandian';
import request from '@/utils/request';
import Sortable from 'sortablejs';
import ModuleAdjustment from './ModuleAdjustment.vue';

const { proxy } = getCurrentInstance();
const router = useRouter();
const openAiDialog = inject('openAiDialog');

const props = defineProps({
    moduleKeyword: String,
    subsystemList: Array,
    moduleLoading: Boolean
});

const emit = defineEmits(['adjust-module']);

const isAdjusting = ref(false);
const currentSubsystem = ref(null);
const localSubsystemList = ref([]);
const tableKey = ref(0);
const innerLoading = ref(false);
let sortableInstance = null;

// 监听外部数据变化
watch(() => props.subsystemList, (newVal) => {
    if (newVal && newVal.length > 0) {
        localSubsystemList.value = JSON.parse(JSON.stringify(newVal));
    }
}, { immediate: true });

// 监听局部数据变化进行拖拽绑定
watch(localSubsystemList, () => {
    rowDrop();
}, { deep: true });

onMounted(() => {
    rowDrop();
});

function handleEnterAdjustment(row) {
    currentSubsystem.value = row;
    isAdjusting.value = true;
}

function handleAdjustmentConfirm() {
    emit('adjust-module'); // 通知父组件进行数据刷新
    isAdjusting.value = false;
}

function handleReRecommend() {
    if (!openAiDialog) {
        proxy.$modal.msgWarning("AI 对话框加载失败");
        return;
    }
    const name = currentSubsystem.value?.name || props.moduleKeyword;
    openAiDialog('重新推荐模块', { name }, (resultText) => {
        proxy.$modal.msgSuccess(`已根据 AI 结果更新模块推荐`);
    });
}

function handleEditModule(row) {
    const path = row.id ? `/lowCode/model/edit/${row.id}` : '/lowCode/model/edit';
    const query = row.id ? {} : { moduleName: row.name, tableComment: row.name };
    router.push({ path: getAppPath(path), query });
}

function handleEditSubsystem(row) {
    const path = row.id ? `/system/categoryTree/edit/${row.id}` : '/system/categoryTree/edit';
    const query = row.id ? {} : { nodeName: row.name, categoryType: 'module_type' };
    router.push({ path: getAppPath(path), query });
}

/** 删除已保存的模块 */
async function handleDeleteNode(row) {
    try {
        await proxy.$modal.confirm(`确认要删除模块“${row.name}”吗？`);
        innerLoading.value = true;
        await request({
            url: `/api/lc/model/table/${row.id}`,
            method: 'delete'
        });
        proxy.$modal.msgSuccess("删除成功");
        emit('adjust-module'); // 通知父组件刷新
        tableKey.value++;
    } catch (e) {
        console.error("删除失败", e);
    } finally {
        innerLoading.value = false;
    }
}

/** 确认提交（全量保存排序） */
async function handleConfirmSubmit() {
    if (!localSubsystemList.value || localSubsystemList.value.length === 0) return;
    
    // 打开全局遮罩层
    proxy.$modal.loading("正在保存排序...");

    try {
        const flatNodes = [];
        const collectNodesDfs = (list) => {
            list.forEach(item => {
                flatNodes.push({
                    id: item.id,
                    tempId: item.tempId,
                    label: item.name,
                    nodeType: item.nodeType,
                    modelId: item.modelId,
                    parentId: item.parentId,
                    sort: item.sort
                });
                if (item.children && item.children.length > 0) {
                    collectNodesDfs(item.children);
                }
            });
        };
        collectNodesDfs(localSubsystemList.value);

        await request({
            url: '/subsystem/batchUpdate',
            method: 'post',
            data: flatNodes
        });
        
        proxy.$modal.msgSuccess('排序保存成功');
        emit('adjust-module'); // 通知父组件刷新
    } catch (error) {
        console.error('保存排序失败:', error);
        proxy.$modal.msgError('保存排序失败，请重试');
    } finally {
        // 关闭全局遮罩层
        proxy.$modal.closeLoading();
    }
}

/** 行拖拽排序 */
function rowDrop() {
    nextTick(() => {
        setTimeout(() => {
            const tbody = document.querySelector('#moduleDragTable .el-table__body-wrapper tbody');
            if (!tbody) return;

            if (sortableInstance) {
                sortableInstance.destroy();
                sortableInstance = null;
            }

            sortableInstance = Sortable.create(tbody, {
                handle: '.drag-handle',
                animation: 150,
                ghostClass: 'sortable-ghost',
                onEnd: ({ oldIndex, newIndex }) => {
                    if (oldIndex === newIndex) return;
                    try {
                        const allNodes = [];
                        const flatten = (list) => {
                            list.forEach(node => {
                                const { children, ...nodeData } = node;
                                allNodes.push(nodeData);
                                if (children && children.length > 0) flatten(children);
                            });
                        };
                        flatten(localSubsystemList.value);

                        // 识别移动单元 (Block Move)
                        const movedNode = allNodes[oldIndex];
                        let moveCount = 1;
                        if (movedNode.nodeType === '1') {
                            // 如果是1级节点，将该子系统及其下方的所有模块作为一个块整体移动
                            for (let i = oldIndex + 1; i < allNodes.length; i++) {
                                if (allNodes[i].nodeType === '2') {
                                    moveCount++;
                                } else {
                                    break;
                                }
                            }
                        }
                        const movedItems = allNodes.splice(oldIndex, moveCount);
                        allNodes.splice(newIndex, 0, ...movedItems);

                        // 智能重新归类
                        let currentParentId = 1;
                        const idMap = new Map();
                        const newTree = [];
                        allNodes.forEach((node, index) => {
                            if (node.nodeType === '1') {
                                node.parentId = 1;
                                currentParentId = node.id || node.tempId;
                            } else {
                                node.parentId = currentParentId;
                            }
                            node.sort = index + 1;
                            node.children = [];
                            const key = node.id ? ('id_' + node.id) : ('temp_' + node.tempId);
                            idMap.set(key, node);
                        });

                        allNodes.forEach(node => {
                            if (node.parentId && node.parentId !== 1) {
                                const parent = idMap.get('id_' + node.parentId) || idMap.get('temp_' + node.parentId);
                                if (parent) {
                                    parent.children.push(node);
                                } else {
                                    newTree.push(node);
                                }
                            } else {
                                newTree.push(node);
                            }
                        });

                        localSubsystemList.value = newTree;
                        tableKey.value++;
                        proxy.$modal.msgSuccess('排序调整成功');
                    } catch (err) {
                        console.error('拖拽失败', err);
                    }
                }
            });
        }, 200);
    });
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
    background: #1890ff !important;
    color: #ffffff !important;
    border-color: #1890ff !important;
    box-shadow: 0 2px 8px rgba(24, 144, 255, 0.2);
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
    gap: 8px;
    white-space: nowrap;
}

.row-name {
    font-size: 13.5px;
    color: #2c3e6b;
    font-weight: 500;
}

.drag-handle {
    cursor: move;
    color: #909399;
    font-size: 16px;
    transition: color 0.2s;
    flex-shrink: 0;
}

.drag-handle:hover {
    color: #3a7bd5;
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
</style>
