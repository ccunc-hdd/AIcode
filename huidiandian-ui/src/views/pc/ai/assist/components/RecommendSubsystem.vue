<template>
    <div class="recommend-container">
        <!-- 顶部搜索栏 -->
        <div class="content-search-bar">
            <el-input :model-value="subsystemKeyword" readonly placeholder="智能低代码平台" class="search-input" />
            <a class="re-recommend-link" @click="handleReRecommend">请重新推荐子系统</a>
        </div>

        <!-- 推荐结果面板 -->
        <div class="recommend-panel">
            <div class="panel-title">
                <div class="panel-title-left">
                    <span class="panel-title-text">设计子系统</span>
                    <div class="panel-actions">
                        <el-button type="primary" size="small" @click="handleAddSubsystem()">添加</el-button>
                        <el-button type="primary" size="small" @click="handleConfirmSubmit()">确认提交</el-button>
                    </div>
                </div>
                <div class="header-btns">
                    <el-button type="success" size="small" icon="Memo" @click="handleRecommendCategory"
                        class="header-analysis-btn">子系统分类</el-button>
                    <el-button type="primary" size="small" icon="Document" @click="handleGoToRequirementAnalysis"
                        class="header-analysis-btn">需求分析</el-button>
                </div>
            </div>

            <!-- 树形展示列表 -->
            <el-table :key="tableKey" id="dragTable" :data="subsystemList" v-loading="loading"
                :row-key="row => row.id ? (row.nodeType + '_' + row.id) : ('new_' + row.tempId)"
                class="ai-tree-table drag-table"
                :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
                header-row-class-name="table-header">
                <el-table-column label="子系统和模块" prop="name" min-width="300">
                    <template #default="scope">
                        <div class="subsystem-row">
                            <el-icon class="drag-handle"><Rank /></el-icon>
                            <el-input v-model="scope.row.name" size="small" placeholder="请输入名称" class="name-input" />
                            <span v-if="scope.row.nodeType === '1' && scope.row.value" class="subsystem-remark">({{ scope.row.value }})</span>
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
                        <template v-if="scope.row.id">
                            <el-button v-if="scope.row.nodeType === '1'" type="primary" size="small"
                                class="analysis-btn" @click.stop="handleAnalysis(scope.row)">需求分析</el-button>
                            <el-button v-if="scope.row.nodeType === '1'" size="small" type="danger" icon="Delete"
                                @click.stop="handleDeleteSubsystem(scope.row)">删除</el-button>
                        </template>
                        <template v-else>
                            <el-button size="small" type="danger" icon="Close"
                                @click.stop="handleRemoveNewRow(scope.row)">移除</el-button>
                        </template>
                    </template>
                </el-table-column>
            </el-table>
        </div>
    </div>
</template>

<script setup>
import { ref, reactive, inject, onMounted, nextTick, watch, getCurrentInstance } from 'vue';
import { useRouter } from 'vue-router';
import { Rank, Document, Close } from '@element-plus/icons-vue';
import { delCategoryTree } from "@/api/system/categoryTree";
import { getAppPath } from '@/utils/huidiandian';
import request from '@/utils/request';
import Sortable from 'sortablejs';

const props = defineProps({
    subsystemKeyword: String,
    // 虽然内部管理，但为了让父组件及其它 Tab 同步，接收 v-model 或初始值
    modelValue: Array 
});

const emit = defineEmits([
    'update:modelValue',
    're-recommend-page' // 或者是其它与父组件通讯的事件
]);

const { proxy } = getCurrentInstance();
const router = useRouter();
const openAiDialog = inject('openAiDialog');

// ==================== 状态管理 ====================
const loading = ref(false);
const subsystemList = ref([]);
const tableKey = ref(0);
let sortableInstance = null;

// 监听内部数据变化，同步给父组件
watch(subsystemList, (val) => {
    emit('update:modelValue', val);
}, { deep: true });

// 监听表格重载或数据变化，重新绑定拖拽
watch([tableKey, () => subsystemList.value], () => {
    rowDrop();
}, { immediate: false });

// 初始化/监听外部数据同步
watch(() => props.modelValue, (val) => {
    if (val && val.length > 0) {
        subsystemList.value = val;
    }
}, { immediate: true });

onMounted(() => {
    // 首次进来如果没数据，手动触发一次排序绑定（拖拽）
    rowDrop();
});

// ==================== 业务方法 ====================


/** 处理 AI 推荐结果并合并到列表 */
function processRecommendResult(resultText) {
    try {
        const parsed = safeParseJson(resultText);
        if (!Array.isArray(parsed) || parsed.length === 0) {
            proxy.$modal.msgWarning('未能从结果中解析出有效内容，请检查 AI 返回格式');
            return;
        }

        let addSubsystemCount = 0;
        let addModuleCount = 0;

        parsed.forEach(item => {
            if (!item.name) return;

            let subsystemNode = subsystemList.value.find(s => s.name === item.name);
            if (!subsystemNode) {
                const parentTempId = Math.floor(Date.now() + Math.random() * 1000);
                subsystemNode = {
                    id: null,
                    tempId: parentTempId,
                    name: item.name,
                    requirements: item.requirements,
                    parentId: 1,
                    nodeType: '1',
                    children: []
                };
                subsystemList.value.push(subsystemNode);
                addSubsystemCount++;
            } else {
                if (item.requirements) {
                    subsystemNode.requirements = item.requirements;
                }
            }

            if (Array.isArray(item.tables)) {
                item.tables.forEach(tableName => {
                    if (!tableName) return;
                    const childExists = (subsystemNode.children || []).some(c => c.name === tableName);
                    if (!childExists) {
                        if (!subsystemNode.children) subsystemNode.children = [];
                        subsystemNode.children.push({
                            id: null,
                            tempId: Math.floor(Date.now() + Math.random() * 1000),
                            name: tableName,
                            parentId: subsystemNode.id || subsystemNode.tempId,
                            nodeType: '2',
                            children: []
                        });
                        addModuleCount++;
                    }
                });
            }
        });

        if (addSubsystemCount + addModuleCount > 0) {
            proxy.$modal.msgSuccess(`成功添加 ${addSubsystemCount} 个子系统、${addModuleCount} 个模块`);
            tableKey.value++;
        } else {
            proxy.$modal.msgInfo('推荐项已在列表中存在，无需重复添加');
        }
    } catch (e) {
        console.error('解析推荐结果失败', e);
        proxy.$modal.msgError('解析失败，请检查返回结果格式');
    }
}

/** 安全解析 AI 返回的 JSON 数组 */
function safeParseJson(resultText) {
    try {
        // 尝试匹配数组部分
        const jsonMatch = resultText.match(/\[\s*\{[\s\S]*\}\s*\]/);
        const jsonStr = jsonMatch ? jsonMatch[0] : resultText;
        
        try {
            // 优先尝试标准解析
            return JSON.parse(jsonStr);
        } catch (jsonErr) {
            // 针对非标 JSON（如单引号、键名无引号），尝试作为 JS 字面量解析
            try {
                return new Function(`return ${jsonStr}`)();
            } catch (evalErr) {
                console.error("JSON 标准解析与宽松解析均失败:", evalErr);
                return null;
            }
        }
    } catch (e) {
        console.error("提取 JSON 失败:", e);
        return null;
    }
}

/** 处理 AI 子系统分类结果 */
function processCategoryResult(resultText) {
    try {
        const parsed = safeParseJson(resultText);
        if (!Array.isArray(parsed) || parsed.length === 0) {
            proxy.$modal.msgWarning('未能从分类结果中解析出有效内容，请检查 AI 返回格式');
            return;
        }

        // 构建分类映射表
        const categoryMap = new Map();
        parsed.forEach(item => {
            if (item.name && item.type) {
                categoryMap.set(item.name, item.type);
            }
        });
        // 递归匹配并更新子系统列表
        const updateNodeValue = (nodes) => {
            nodes.forEach(node => {
                if (categoryMap.has(node.name)) {
                    const categoryType = categoryMap.get(node.name);
                    node.value = categoryType;
                }
                if (node.children && node.children.length > 0) {
                    updateNodeValue(node.children);
                }
            });
        };

        updateNodeValue(subsystemList.value);
        proxy.$modal.msgSuccess('子系统分类已更新');
        tableKey.value++; // 强制表格重绘以显示变化
    } catch (e) {
        console.error('处理子系统分类失败', e);
        proxy.$modal.msgError('分类解析失败，请检查 AI 返回格式');
    }
}

/** 子系统分类 (AI) */
function handleRecommendCategory() {
    if (!openAiDialog) return;
    // 提示词：子系统分类
    const promptId = "121";
    openAiDialog('子系统分类', {
        id: promptId,
        nodeId: '',
        moduleId: '',
        templateId: '',
        columnId: '',
        dataServiceId: '',
        selectedModelIds: '',
        dataId: ''
    }, (resultText) => {
        processCategoryResult(resultText);
    });
}

/** 重新推荐子系统 (AI) */
function handleReRecommend() {
    if (!openAiDialog) return;
    openAiDialog('重新推荐子系统', { id: '112' }, (resultText) => {
        processRecommendResult(resultText);
    });
}

/** 跳转至顶层需求分析 */
function handleGoToRequirementAnalysis() {
    router.push({
        path: getAppPath('/ai/requirementAnalysis'),
        query: { id: 1 }
    });
}

/** 添加子系统/模块 (行内直添) */
function handleAddSubsystem() {
    const newNode = {
        id: null,
        name: '',
        requirements: '',
        parentId: 1,
        nodeType: '1',
        children: []
    };
    subsystemList.value.push(newNode);
}

/** 移除未保存的新行 */
function handleRemoveNewRow(row) {
    const removeNode = (list) => {
        const index = list.findIndex(item => item === row);
        if (index > -1) {
            list.splice(index, 1);
            return true;
        }
        for (const item of list) {
            if (item.children && removeNode(item.children)) return true;
        }
        return false;
    };
    removeNode(subsystemList.value);
}

/** 删除已保存的子系统 */
async function handleDeleteSubsystem(row) {
    try {
        await proxy.$modal.confirm(`确认要删除子系统“${row.name}”吗？`);
        loading.value = true;
        await request({
            url: `/system/categoryTree/${row.id}`,
            method: 'delete'
        });
        proxy.$modal.msgSuccess("删除成功");
        
        // 重新加载数据（通知父组件刷新）
        emit('re-recommend-page');
        tableKey.value++;
    } catch (e) {
        console.error("删除失败", e);
    } finally {
        loading.value = false;
    }
}

/** 确认提交（全量保存） */
async function handleConfirmSubmit(successMsg = '保存成功') {
    if (!subsystemList.value || subsystemList.value.length === 0) return;
    if (loading.value) return;
    loading.value = true;

    const msg = typeof successMsg === 'string' ? successMsg : '保存成功';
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
                    value: item.value,
                    sort: item.sort,
                    requirements: item.requirements
                });
                if (item.children && item.children.length > 0) {
                    collectNodesDfs(item.children);
                }
            });
        };
        collectNodesDfs(subsystemList.value);

        await request({
            url: '/subsystem/batchUpdate',
            method: 'post',
            data: flatNodes
        });
        proxy.$modal.msgSuccess(msg);
        tableKey.value++;
        emit('re-recommend-page'); // 借用现有事件或通知父组件刷新
    } catch (error) {
        console.error('保存失败:', error);
        proxy.$modal.msgError('保存失败，请重试');
    } finally {
        loading.value = false;
    }
}

/** 子系统深度分析 */
/** 跳转到编辑页 */
function handleAnalysis(row) {
    router.push({
        path: getAppPath('/lowCode/subsystem/detail'),
        query: { cagetoryId: row.id }
    });
}

/** 行拖拽排序 */
function rowDrop() {
    nextTick(() => {
        setTimeout(() => {
            const tbody = document.querySelector('#dragTable .el-table__body-wrapper tbody');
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
                        flatten(subsystemList.value);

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

                        subsystemList.value = newTree;
                        tableKey.value++;
                        handleConfirmSubmit('排序已保存');
                    } catch (err) {
                        console.error('拖拽失败', err);
                        getSubsystemTree();
                    }
                }
            });
        }, 200);
    });
}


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

.panel-title-left {
    display: flex;
    align-items: center;
    gap: 12px;
    min-width: 0;
}

.panel-title-text {
    flex-shrink: 0;
}

.panel-actions {
    display: flex;
    align-items: center;
    gap: 8px;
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

.submit-btn {
    padding: 10px 48px !important;
    height: 42px !important;
    font-size: 15px !important;
    background: linear-gradient(90deg, #1890ff 0%, #3a7bd5 100%) !important;
    border: none !important;
    border-radius: 8px !important;
    box-shadow: 0 4px 12px rgba(24, 144, 255, 0.3) !important;
    transition: all 0.3s ease !important;
}

.submit-btn:hover {
    box-shadow: 0 6px 18px rgba(24, 144, 255, 0.45) !important;
    transform: translateY(-1px);
}

.header-btns {
    display: flex;
    gap: 8px;
    align-items: center;
}

.header-analysis-btn {
    background: rgba(58, 123, 213, 0.08) !important;
    color: #3a7bd5 !important;
    border: 1px solid rgba(58, 123, 213, 0.2) !important;
    border-radius: 6px !important;
    padding: 6px 12px !important;
    font-size: 13px !important;
    height: 30px !important;
    transition: all 0.25s ease !important;
}

.header-analysis-btn:hover {
    background: linear-gradient(90deg, #3a7bd5, #5b9ef7) !important;
    color: #ffffff !important;
    border-color: transparent !important;
    box-shadow: 0 4px 12px rgba(58, 123, 213, 0.25) !important;
    transform: translateY(-1px);
}

/* ===== 表格样式 ===== */
.subsystem-row {
    display: inline-flex;
    align-items: center;
    gap: 8px;

    white-space: nowrap;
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

.name-input {
    flex: 1;
}

.subsystem-remark {
    font-size: 11px;
    color: #7a8ba6;
    background: #f0f4fc;
    padding: 1px 7px;
    border-radius: 4px;
    margin-left: 6px;
    font-weight: 500;
    border: 1px solid #dbe3f1;
    display: inline-flex;
    align-items: center;
    flex-shrink: 0;
    letter-spacing: 0.3px;
    user-select: none;
}

:deep(.name-input .el-input__wrapper) {
    background-color: transparent !important;
    box-shadow: none !important;
    padding: 0 8px !important;
    transition: all 0.2s;
}

:deep(.name-input .el-input__wrapper:hover),
:deep(.name-input .el-input__wrapper.is-focus) {
    background-color: #f5f7fa !important;
    box-shadow: 0 0 0 1px #dcdfe6 inset !important;
}

:deep(.name-input .el-input__inner) {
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

.adjust-btn {
    font-size: 12px !important;
    padding: 3px 12px !important;
    height: 26px !important;
    background: #f0f7ff !important;
    color: #1890ff !important;
    border: 1px solid #d1e2ff !important;
    border-radius: 6px !important;
    transition: all 0.2s;
}

.adjust-btn:hover {
    background: #1890ff !important;
    color: #ffffff !important;
    border-color: #1890ff !important;
    box-shadow: 0 2px 8px rgba(24, 144, 255, 0.2);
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
