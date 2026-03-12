<template>
    <div class="ai-assist-container">
        <!-- 左侧导航菜单 -->
        <div class="ai-left-menu">
            <!-- AI助手菜单组 -->
            <div class="menu-group">
                <div class="menu-group-header" :class="{ active: activeGroup === 'ai' }" @click="toggleGroup('ai')">
                    <el-icon class="menu-icon">
                        <User />
                    </el-icon>
                    <span>一、AI助手</span>
                    <el-icon class="arrow-icon" :class="{ 'is-open': activeGroup === 'ai' }">
                        <ArrowUp v-if="activeGroup === 'ai'" />
                        <ArrowDown v-else />
                    </el-icon>
                </div>
                <div class="menu-group-items" v-show="activeGroup === 'ai'">
                    <div v-for="item in aiMenuItems" :key="item.key" class="menu-item"
                        :class="{ active: activeMenu === item.key }" @click="handleMenuClick(item.key)">
                        {{ item.label }}
                    </div>
                </div>
            </div>

            <!-- 零代码菜单组 -->
            <div class="menu-group">
                <div class="menu-group-header" :class="{ active: activeGroup === 'noCode' }"
                    @click="toggleGroup('noCode')">
                    <el-icon class="menu-icon">
                        <Monitor />
                    </el-icon>
                    <span>二、零代码</span>
                    <el-icon class="arrow-icon">
                        <ArrowDown />
                    </el-icon>
                </div>
            </div>

            <!-- 低代码菜单组 -->
            <div class="menu-group">
                <div class="menu-group-header" :class="{ active: activeGroup === 'lowCode' }"
                    @click="toggleGroup('lowCode')">
                    <el-icon class="menu-icon">
                        <Document />
                    </el-icon>
                    <span>三、低代码</span>
                    <el-icon class="arrow-icon">
                        <ArrowDown />
                    </el-icon>
                </div>
            </div>
        </div>

        <!-- 右侧内容区 -->
        <div class="ai-right-content">
            <!-- 推荐子系统 -->
            <RecommendSubsystem v-if="activeMenu === 'recommendSubsystem'" :subsystem-keyword="systemName"
                :subsystem-list="subsystemList" :loading="loading" :table-key="tableKey" @re-recommend="handleReRecommend"
                @go-to-requirement-analysis="handleGoToRequirementAnalysis" @add-subsystem="handleAddSubsystem"
                @confirm-submit="handleConfirmSubmit" @analysis="handleAnalysis" @remove-new-row="handleRemoveNewRow" />

            <!-- 推荐模块 -->
            <RecommendModule v-else-if="activeMenu === 'recommendModule'" :module-keyword="systemName"
                :subsystem-list="subsystemList" :module-loading="moduleLoading"
                @adjust-module="handleAdjustModule" @edit-module="handleEditModule" @edit-subsystem="handleEditSubsystem" />

            <!-- 推荐字段 -->
            <RecommendField v-else-if="activeMenu === 'recommendField'" v-model:field-keyword="fieldKeyword"
                :field-list="fieldList" :field-loading="fieldLoading" @re-recommend-field="handleReRecommendField"
                @add-field="handleAddField" @confirm-submit-field="handleConfirmSubmitField"
                @field-analysis="handleFieldAnalysis" />

            <!-- 推荐页面 -->
            <RecommendPage v-else-if="activeMenu === 'recommendPage'" v-model:page-keyword="pageKeyword"
                :page-recommend-list="pageRecommendList" :page-loading="pageLoading"
                @re-recommend-page="handleReRecommendPage" @add-page="handleAddPage"
                @confirm-submit-page="handleConfirmSubmitPage" @page-analysis="handlePageAnalysis" />

            <!-- 推荐规则 -->
            <RecommendRule v-else-if="activeMenu === 'recommendRule'" />

            <!-- 推荐智能点 -->
            <RecommendAiPoint v-else-if="activeMenu === 'recommendAiPoint'" />
        </div>



        <!-- 通用 AI 推荐对话框 -->
        <AiRecommendDialog v-model="aiDialog.open" :title="aiDialog.title" :prompt-params="aiDialog.promptParams"
            @confirm="aiDialog.onConfirm" />
    </div>
</template>

<script setup name="AiAssist">
import { ref, reactive, getCurrentInstance, onMounted, nextTick, watch, provide } from 'vue';
import { useRouter } from 'vue-router';
import { User, Monitor, Document, ArrowUp, ArrowDown, ArrowRight, Plus, Delete, Rank } from '@element-plus/icons-vue';
import { getConfigKey } from "@/api/system/config";
import { addCategoryTree, updateCategoryTree, delCategoryTree } from "@/api/system/categoryTree";
import { getToken } from "@/utils/auth";
import request from '@/utils/request';
import Sortable from 'sortablejs';

// 引入抽离的子组件
import RecommendSubsystem from './components/RecommendSubsystem.vue';
import RecommendModule from './components/RecommendModule.vue';
import RecommendField from './components/RecommendField.vue';
import RecommendPage from './components/RecommendPage.vue';
import RecommendRule from './components/RecommendRule.vue';
import RecommendAiPoint from './components/RecommendAiPoint.vue';

const { proxy } = getCurrentInstance();
const router = useRouter();

/** 表格重载 Key */
const tableKey = ref(0);
/** Sortable 实例引用 */
let sortableInstance = null;





/** 当前激活的菜单组 */
const activeGroup = ref('ai');
/** 当前激活的菜单项 */
const activeMenu = ref('recommendSubsystem');

/** 左侧 AI 助手子菜单 */
const aiMenuItems = [
    { key: 'recommendSubsystem', label: '1、推荐子系统' },
    { key: 'recommendModule', label: '2、推荐模块' },
    { key: 'recommendField', label: '3、推荐字段' },
    { key: 'recommendPage', label: '4、推荐页面' },
    { key: 'recommendRule', label: '5、推荐规则' },
    { key: 'recommendAiPoint', label: '6、推荐智能点' }
];

/** 切换菜单组 */
function toggleGroup(group) {
    if (activeGroup.value === group) {
        activeGroup.value = '';
    } else {
        activeGroup.value = group;
    }
}

/** 点击菜单项 */
function handleMenuClick(key) {
    activeMenu.value = key;
    if (key === 'recommendSubsystem') {
        getSubsystemTree();
    }
}

// ==================== 全局状态 ====================
const systemName = ref('');

// ==================== 推荐子系统 ====================
const loading = ref(false);
const subsystemList = ref([]);

/** 监听表格重载或数据变化，重新绑定拖拽 */
watch([tableKey, () => subsystemList.value], () => {
    rowDrop();
}, { immediate: false });



onMounted(() => {
    getSystemName();
    getSubsystemTree();
})

// ==================== 通用 AI 推荐对话框 ====================
const aiDialog = reactive({
    open: false,
    title: '',
    promptParams: {},
    /** 点击「确定」时的业务回调，由各推荐场景传入 */
    onConfirm: null
});

/**
 * 打开通用 AI 推荐对话框
 * @param {string}   title      - 对话框标题
 * @param {Object}   promptParams - 提示词请求参数，必须包含 id 字段，其他参数按需传入
 * @param {Function} onConfirm  - 确认回调，接收推荐结果文本作为参数
 */
function openAiDialog(title, promptParams, onConfirm) {
    aiDialog.title = title;
    aiDialog.promptParams = promptParams;
    aiDialog.onConfirm = onConfirm;
    aiDialog.open = true;
}

provide('openAiDialog', openAiDialog);

/** 辅助方法：去重添加子系统 */
function addUniqueSubsystem(name) {
    if (!name || name.length > 50) return;
    const exists = subsystemList.value.some(item => item.name === name);
    if (!exists) {
        subsystemList.value.push({
            id: null,
            tempId: Math.floor(Date.now() + Math.random() * 1000),
            name: name,
            parentId: 0,
            nodeType: '1',
            children: []
        });
    }
}

/** 行拖拽排序 (支持跨层级) */
function rowDrop() {
    // 使用 nextTick + setTimeout 确保 DOM 节点在 tableKey 变化或数据更新后完全渲染稳定
    nextTick(() => {
        setTimeout(() => {
            const tbody = document.querySelector('#dragTable .el-table__body-wrapper tbody');
            if (!tbody) return;

            // 销毁旧实例，防止重复绑定和内存泄露
            if (sortableInstance) {
                try {
                    sortableInstance.destroy();
                } catch (e) {
                    console.error('销毁旧拖拽实例失败', e);
                }
                sortableInstance = null;
            }

            sortableInstance = Sortable.create(tbody, {
                handle: '.drag-handle',
                animation: 150,
                ghostClass: 'sortable-ghost',
                onEnd: ({ oldIndex, newIndex }) => {
                    if (oldIndex === newIndex) return;

                    try {
                        // 1. 获取全量打平的节点数组 (反映当前 DOM 顺序)
                        const allNodes = [];
                        const flatten = (list) => {
                            list.forEach(node => {
                                const { children, ...nodeData } = node;
                                allNodes.push(nodeData);
                                if (children && children.length > 0) {
                                    flatten(children);
                                }
                            });
                        };
                        flatten(subsystemList.value);

                        // 2. 模拟拖拽后的数组变化
                        const currRow = allNodes.splice(oldIndex, 1)[0];
                        allNodes.splice(newIndex, 0, currRow);

                        // 3. 跨层级核心逻辑推断
                        if (newIndex === 0) {
                            currRow.parentId = 0;
                        } else {
                            const prevNode = allNodes[newIndex - 1];
                            if (prevNode.nodeType === '1') {
                                currRow.parentId = prevNode.id || prevNode.tempId;
                            } else {
                                currRow.parentId = prevNode.parentId;
                            }
                        }

                        // 4. 重建嵌套树结构
                        const idMap = new Map();
                        const newTree = [];

                        allNodes.forEach((node, index) => {
                            node.sort = index + 1;
                            node.children = [];
                            const key = node.id ? ('id_' + node.id) : ('temp_' + node.tempId);
                            idMap.set(key, node);
                        });

                        allNodes.forEach(node => {
                            if (node.parentId && node.parentId !== 0) {
                                const pKeyId = 'id_' + node.parentId;
                                const pKeyTemp = 'temp_' + node.parentId;
                                const parent = idMap.get(pKeyId) || idMap.get(pKeyTemp);
                                if (parent) {
                                    parent.children.push(node);
                                } else {
                                    newTree.push(node);
                                }
                            } else {
                                newTree.push(node);
                            }
                        });

                        // 5. 更新响应式数据并强制刷新全表
                        subsystemList.value = newTree;
                        tableKey.value++;
                        proxy.$modal.msgSuccess('排序调整成功');
                    } catch (err) {
                        console.error('拖拽排序处理异常', err);
                        proxy.$modal.msgError('排序处理失败，请刷新页面重试');
                        getSubsystemTree(); // 异常时回滚
                    }
                }
            });
        }, 200); // 增加 200ms 缓冲区
    });
}



/** 获取系统名称 */
function getSystemName() {
    getConfigKey("sys.index.title").then(res => {
        if (res.msg) {
            systemName.value = res.msg;
        }
    })
}

/** 获取子系统树 */
function getSubsystemTree() {
    loading.value = true;
    request({
        url: '/subsystem/tree',
        method: 'get',
        params: { categoryType: 'module_type' }
    }).then(res => {
        subsystemList.value = res.data;
        loading.value = false;
        // 数据加载并渲染后，重新绑定拖拽
        rowDrop();
    });
}

/** 重新推荐子系统 */
function handleReRecommend() {
    openAiDialog('重新推荐子系统', { id: '112' }, (resultText) => {
        try {
            // 尝试从文本中提取 JSON 数组
            const jsonMatch = resultText.match(/\[[\s\S]*\]/);
            if (!jsonMatch) {
                proxy.$modal.msgWarning('未能从结果中解析出有效内容');
                return;
            }
            const parsed = JSON.parse(jsonMatch[0]);
            if (!Array.isArray(parsed) || parsed.length === 0) {
                proxy.$modal.msgWarning('解析结果为空，请检查返回格式');
                return;
            }

            let addSubsystemCount = 0;
            let addModuleCount = 0;

            parsed.forEach(item => {
                if (!item.name) return;

                // 查找是否已存在同名子系统
                let subsystemNode = subsystemList.value.find(s => s.name === item.name);
                if (!subsystemNode) {
                    // 新建子系统节点（nodeType = '1'）
                    const parentTempId = Math.floor(Date.now() + Math.random() * 1000);
                    subsystemNode = {
                        id: null,
                        tempId: parentTempId,
                        name: item.name,
                        parentId: 1,
                        nodeType: '1',
                        children: []
                    };
                    subsystemList.value.push(subsystemNode);
                    addSubsystemCount++;
                }

                // 处理 tables → 模块子节点（nodeType = '2'）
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
    });
}



/** 添加子系统/模块 */
/** 添加子系统/模块 (行内直添) */
function handleAddSubsystem(row) {
    const newNode = {
        id: null,
        tempId: Math.floor(Date.now() + Math.random() * 1000), // 确保是整数以匹配 Java 的 Long
        name: '',
        parentId: row ? row.id : 0,
        nodeType: row ? '2' : '1', // 有父级则是模块，无父级是子系统
        children: []
    };

    if (!row) {
        // 添加顶层子系统
        subsystemList.value.push(newNode);
    } else {
        // 添加模块
        if (!row.children) row.children = [];
        row.children.push(newNode);
    }
}

/** 移除未提交的新行 */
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

/** 删除子系统/模块 */
function handleDeleteSubsystem(row) {
    proxy.$modal.confirm(`确认要删除 "${row.nodeName}" 吗？`).then(() => {
        return delCategoryTree(row.id);
    }).then(() => {
        proxy.$modal.msgSuccess("删除成功");
        tableKey.value++; // 强制重载表格
        getSubsystemTree();
    });
}

/** 确认提交（全量保存） */
function handleConfirmSubmit() {
    if (!subsystemList.value || subsystemList.value.length === 0) {
        return;
    }
    loading.value = true;

    // 递归收集所有节点 (DFS 保证父节点在子节点之前)
    const flatNodes = [];
    const collectNodesDfs = (list) => {
        list.forEach(item => {
            flatNodes.push({
                id: item.id,
                tempId: item.tempId, // 新节点带有 tempId
                name: item.name,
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
    collectNodesDfs(subsystemList.value);

    request({
        url: '/subsystem/batchUpdate',
        method: 'post',
        data: flatNodes // 发送扁平 DFS 顺序列表
    }).then(() => {
        proxy.$modal.msgSuccess('保存成功');
        tableKey.value++; // 强制重载表格，修复展开下级 Bug
        getSubsystemTree(); // 刷新数据
    }).finally(() => {
        loading.value = false;
    });
}

/** 子系统模块需求分析（跳转至模块编辑页） */
function handleAnalysis(row) {
    router.push({
        path: '/ai/subsystem',
        query: { cagetoryId: row.id }
    });
}

// ==================== 推荐模块 ====================

const moduleLoading = ref(false);
const moduleList = ref([]);

function handleReRecommendModule(payload) {
    const name = payload?.name || systemName.value;
    proxy.$modal.msgSuccess(`正在为子系统"${name}"重新推荐模块...`);
    // 此处可调用 AI 推荐接口
}

function handleAddModule() {
    proxy.$modal.msgSuccess('请点击“智能调整模块”进行添加');
}

function handleConfirmSubmitModule() {
    proxy.$modal.msgSuccess('模块提交成功');
}

function handleModuleAnalysis(row) {
    proxy.$modal.msgSuccess(`正在进行"${row.name}"的需求分析...`);
}

function handleAdjustModule() {
    // 模块调整后的回调，刷新整个树结构以获取最新 ID 和状态
    getSubsystemTree();
}

function handleEditModule(row) {
    const path = row.id ? `/lowCode/model/edit/${row.id}` : '/lowCode/model/edit';
    const query = row.id ? {} : { moduleName: row.name, tableComment: row.name };
    router.push({ path, query });
}

function handleEditSubsystem(row) {
    const path = row.id ? `/system/categoryTree/edit/${row.id}` : '/system/categoryTree/edit';
    const query = row.id ? {} : { nodeName: row.name, categoryType: 'module_type' };
    router.push({ path, query });
}

// ==================== 推荐字段 ====================
const fieldKeyword = ref('');
const fieldLoading = ref(false);
const fieldList = ref([]);

function handleReRecommendField() {
    proxy.$modal.msgSuccess('已重新推荐字段');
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

// ==================== 推荐页面 ====================
const pageKeyword = ref('');
const pageLoading = ref(false);
const pageRecommendList = ref([]);

function handleReRecommendPage() {
    proxy.$modal.msgSuccess('已重新推荐页面');
}

function handleAddPage() {
    proxy.$modal.msgSuccess('请添加页面');
}

function handleConfirmSubmitPage() {
    proxy.$modal.msgSuccess('页面提交成功');
}

function handlePageAnalysis(row) {
    proxy.$modal.msgSuccess(`正在分析"${row.name}"页面...`);
}

/** 跳转到需求分析页，固定 ID=1 */
function handleGoToRequirementAnalysis() {
    router.push({
        path: '/ai/requirementAnalysis',
        query: { id: 1 }
    });
}
</script>

<style scoped>
/* ===== 容器布局 ===== */
.ai-assist-container {
    display: flex;
    height: calc(100vh - 84px);
    background: linear-gradient(135deg, #f0f4ff 0%, #f5f7fa 100%);
    font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Microsoft YaHei', sans-serif;
}

/* ===== 左侧菜单 ===== */
.ai-left-menu {
    width: 220px;
    min-width: 220px;
    background: #ffffff;
    border-right: 1px solid #e8edf5;
    overflow-y: auto;
    flex-shrink: 0;
    box-shadow: 2px 0 12px rgba(58, 123, 213, 0.06);
}

.ai-left-menu::-webkit-scrollbar {
    width: 4px;
}

.ai-left-menu::-webkit-scrollbar-thumb {
    background: #dce6f7;
    border-radius: 2px;
}

.menu-group {
    border-bottom: 1px solid #f2f5fc;
}

.menu-group-header {
    display: flex;
    align-items: center;
    padding: 14px 16px;
    cursor: pointer;
    font-size: 13.5px;
    font-weight: 700;
    color: #2c3e6b;
    background: #fff;
    transition: all 0.22s ease;
    user-select: none;
    letter-spacing: 0.3px;
}

.menu-group-header:hover {
    background: #f0f5ff;
    color: #3a7bd5;
}

.menu-group-header.active {
    background: linear-gradient(90deg, #3a7bd5 0%, #5b9ef7 100%);
    color: #fff;
    box-shadow: 0 3px 10px rgba(58, 123, 213, 0.25);
}

.menu-icon {
    margin-right: 8px;
    font-size: 15px;
    opacity: 0.85;
}

.arrow-icon {
    margin-left: auto;
    font-size: 12px;
    transition: transform 0.2s;
}

.arrow-icon.is-open {
    transform: rotate(180deg);
}

.menu-group-items {
    background: #fafcff;
}

.menu-item {
    padding: 9px 16px 9px 38px;
    font-size: 13px;
    color: #5a6a8a;
    cursor: pointer;
    transition: all 0.18s ease;
    border-left: 3px solid transparent;
    position: relative;
}

.menu-item::before {
    content: '';
    position: absolute;
    left: 24px;
    top: 50%;
    transform: translateY(-50%);
    width: 5px;
    height: 5px;
    border-radius: 50%;
    background: #c5d3e8;
    transition: background 0.18s;
}

.menu-item:hover {
    background: #e8f0fe;
    color: #3a7bd5;
    padding-left: 42px;
}

.menu-item:hover::before {
    background: #3a7bd5;
}

.menu-item.active {
    background: linear-gradient(90deg, #e8f0fe 0%, #f0f5ff 100%);
    color: #2665c5;
    border-left-color: #3a7bd5;
    font-weight: 600;
    padding-left: 42px;
}

.menu-item.active::before {
    background: #3a7bd5;
    box-shadow: 0 0 0 3px rgba(58, 123, 213, 0.15);
}

/* ===== 右侧内容区 ===== */
.ai-right-content {
    flex: 1;
    padding: 20px 24px;
    overflow-y: auto;
    background: transparent;
}

.status-added {
    color: #67C23A;
    font-size: 12px;
}

.status-not-added {
    color: #909399;
    font-size: 12px;
}

.drag-handle {
    color: #909399;
    transition: color 0.2s;
}

.drag-handle:hover {
    color: #3a7bd5;
}

.sortable-ghost {
    opacity: 0.4;
    background: #e8f0fe !important;
}

.ai-right-content::-webkit-scrollbar {
    width: 5px;
}

.ai-right-content::-webkit-scrollbar-thumb {
    background: #dce6f7;
    border-radius: 3px;
}

</style>
