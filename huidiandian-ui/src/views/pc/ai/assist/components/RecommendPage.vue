<template>
    <div class="recommend-container">
        <!-- 顶部状态栏 -->
        <div class="content-search-bar">
            <span class="system-name-label">系统名称：{{ systemName || '智能低代码平台' }}</span>
        </div>

        <!-- 推荐结果面板 -->
        <div class="recommend-panel">
            <div class="panel-actions">
                <el-button type="primary" @click="handleAddWorkPortal(null)">设计工作门户</el-button>
                <el-button type="success" @click="handleDesignWorkBench">设计工作台</el-button>
            </div>

            <!-- 树形展示列表 (业务逻辑列) -->
            <el-table ref="treeTable" :data="pageRecommendList" v-loading="pageLoading" row-key="rowKey" lazy
                :load="loadChildren" :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
                header-row-class-name="table-header" class="ai-tree-table">
                <el-table-column label="子系统、模块和页面" prop="name" min-width="280">
                    <template #default="scope">
                        <span class="row-name">{{ scope.row.name }}</span>
                    </template>
                </el-table-column>

                <el-table-column label="类别" prop="category" width="120">
                    <template #default="scope">
                        <el-tag size="small" :type="getCategoryTagType(scope.row.category)">
                            {{ getCategoryLabel(scope.row.category) }}
                        </el-tag>
                    </template>
                </el-table-column>

                <el-table-column label="操作" min-width="300">
                    <template #default="scope">
                        <div class="op-actions">
                            <!-- 子系统级别操作 -->
                            <template v-if="scope.row.category === '1'">
                                <div class="action-group">
                                    <el-tooltip content="根据业务需求推荐详情操作页面方案" placement="top">
                                        <div class="action-pill primary" @click="handleRecommendOp(scope.row)">
                                            详情操作
                                        </div>
                                    </el-tooltip>
                                    <!-- <el-tooltip content="根据业务需求推荐重点页面方案" placement="top">
                                        <div class="action-pill success" @click="handleRecommendKey(scope.row)">
                                             重点页面
                                        </div>
                                    </el-tooltip>
                                    <el-tooltip content="提交给智能体进行批量代码编写" placement="top">
                                        <div class="action-pill warning" @click="handleBatchWrite(scope.row)">
                                             批量编写
                                        </div>
                                    </el-tooltip> -->
                                    <el-tooltip content="推荐工作门户或外部门户网站" placement="top"
                                        v-if="scope.row.nodeValue === '门户网站'">
                                        <div class="action-pill info" @click="handleRecommendPortal(scope.row)">
                                            门户网站
                                        </div>
                                    </el-tooltip>
                                </div>
                            </template>

                            <!-- 模块级别操作 -->
                            <template v-else-if="scope.row.category === '2'">
                                <div class="action-group">
                                    <el-button link type="primary" size="small"
                                        @click="handleRecommendSingle(scope.row)">推荐详情页</el-button>
                                    <el-divider direction="vertical" />
                                    <!-- <el-button link type="success" size="small" @click="handleRecommendModuleKey(scope.row)">推荐重点页</el-button> -->
                                    <template v-if="scope.row.parentValue === '门户网站'">
                                        <el-button link type="success" size="small"
                                            @click="handleRecommendFront(scope.row)">推荐前台页面</el-button>
                                        <el-divider direction="vertical" />
                                    </template>
                                    <el-button link type="danger" size="small"
                                        @click="handleRecommendDynamic(scope.row)">推荐基础页面</el-button>
                                    <el-divider direction="vertical" />
                                    <el-button link type="info" size="small"
                                        @click="toDynamicPage(scope.row)">自带基础页面</el-button>
                                </div>
                            </template>

                            <!-- 页面级别操作 -->
                            <template v-else-if="scope.row.category === '3'">
                                <el-button type="primary" size="small" class="action-btn-mini"
                                    @click="handleGoWrite(scope.row)">
                                    <el-icon>
                                        <EditPen />
                                    </el-icon> 编写代码
                                </el-button>
                            </template>
                        </div>
                    </template>
                </el-table-column>

                <el-table-column label="电脑端" width="120">
                    <template #default="scope">
                        <template v-if="scope.row.category === '3'">
                            <span v-if="scope.row.edit" class="status-added">已编写</span>
                            <span v-else class="status-pending">待编写</span>
                        </template>
                    </template>
                </el-table-column>

                <el-table-column label="移动端" width="120">
                    <template #default="scope">
                        <template v-if="scope.row.category === '3'">
                            <span v-if="scope.row.mobileEdit" class="status-mobile-added">已编写</span>
                            <span v-else class="status-mobile-pending">待编写</span>
                        </template>
                    </template>
                </el-table-column>

                <el-table-column label="" width="100" align="center">
                    <template #default="scope">
                        <el-button v-if="scope.row.category === '3'" type="danger" size="small" icon="Delete"
                            class="delete-btn" @click="handleDeletePage(scope.row)">
                            删除
                        </el-button>
                    </template>
                </el-table-column>
            </el-table>
        </div>
    </div>
</template>

<script setup>
import { ref, getCurrentInstance, inject, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { Delete, EditPen } from '@element-plus/icons-vue'
import request from '@/utils/request';
import { delPageSourceByCode } from "@/api/lowCode/dynamicPage";
import { getAppPath } from '@/utils/huidiandian';

const { proxy } = getCurrentInstance();
const router = useRouter();
const openAiDialog = inject('openAiDialog');

const props = defineProps({
    systemName: String
});

const pageRecommendList = ref([]);
const pageLoading = ref(false);
const workPortalNodeId = ref('');

// 用于存储懒加载节点的加载参数，实现局部刷新
const lazyLoadMap = new Map();

onMounted(() => {
    getPageTree();
});

/** 加载初始树 */
async function getPageTree() {
    pageLoading.value = true;
    try {
        const res = await request({
            url: '/subsystem/tree',
            method: 'get',
            params: { isLoadPage: true }
        });
        pageRecommendList.value = (res.data || []).map(node => transformNode(node));

        // 页面初始化时就获取 work_portal 的 ID，避免反复查找
        workPortalNodeId.value = findInternalNodeId(pageRecommendList.value, 'work_portal');
    } finally {
        pageLoading.value = false;
    }
}

/** 懒加载下级节点 */
async function loadChildren(row, treeNode, resolve) {
    // 关键：将当前节点的加载参数和 resolve 回调存入 Map
    lazyLoadMap.set(row.id, { row, treeNode, resolve });

    try {
        const res = await request({
            url: '/subsystem/tree',
            method: 'get',
            params: {
                parentId: row.id,
                nodeType: row.nodeType,
                isLoadPage: true
            }
        });
        // 转换数据
        const children = (res.data || []).map(node => {
            const transformed = transformNode(node);
            transformed.parentValue = row.nodeValue;
            return transformed;
        });
        // 安全过滤：防止回传父节点导致死循环
        const filteredChildren = children.filter(c => c.rowKey !== row.rowKey);
        resolve(filteredChildren);
    } catch (error) {
        resolve([]);
    }
}

/** 刷新特定节点数据 */
async function refreshNode(nodeOrId) {
    if (!nodeOrId) {
        getPageTree();
        return;
    }

    let nodeId = nodeOrId;
    let parentId = null;

    if (nodeOrId && typeof nodeOrId === 'object') {
        nodeId = nodeOrId.id;
        parentId = nodeOrId.parentId;
    }

    // 情况 1: 如果当前节点在 lazyLoadMap 中存在，说明被展开过，需要局部刷新该节点
    if (lazyLoadMap.has(nodeId)) {
        await executeRefresh(nodeId);
    } 
    // 情况 2: 如果当前节点没有展开过，但其父节点被展开过，说明我们可以刷新父节点使该节点更新，从而获得最新的 hasChildren 状态
    else if (parentId && lazyLoadMap.has(parentId)) {
        await executeRefresh(parentId);
    } 
    // 情况 3: 都不满足，直接刷全局
    else {
        getPageTree();
    }
}

/** 执行局部刷新的封装方法 */
async function executeRefresh(nodeId) {
    if (!lazyLoadMap.has(nodeId)) return;
    const { row, treeNode, resolve } = lazyLoadMap.get(nodeId);
    try {
        const res = await request({
            url: '/subsystem/tree',
            method: 'get',
            params: {
                parentId: row.id,
                nodeType: row.nodeType,
                isLoadPage: true
            }
        });
        const children = (res.data || []).map(node => {
            const transformed = transformNode(node);
            transformed.parentValue = row.nodeValue;
            return transformed;
        });
        const filteredChildren = children.filter(c => c.rowKey !== row.rowKey);

        // 访问表格实例背后的 store 并直接更新该节点的子数据
        const key = row.rowKey;
        if (proxy.$refs.treeTable && proxy.$refs.treeTable.store) {
            proxy.$refs.treeTable.store.states.lazyTreeNodeMap.value[key] = filteredChildren;
        }
    } catch (error) {
        console.error("局部刷新节点失败:", error);
    }
}

/** 数据转换：将后端的 nodeType 映射到组件逻辑依赖的 category，并预处理 Key */
function transformNode(node) {
    // 关键：解构并移除 children 以防止 Element Plus 原生树逻辑与懒加载逻辑冲突导致死循环
    const { children, ...rest } = node;
    return {
        ...rest,
        // 预计算唯一 Key，避免 table 渲染时执行函数
        rowKey: `${node.nodeType}_${node.id}`,
        category: node.nodeType
    };
}

// ==================== 迁移自 index.vue 的方法 ====================

function handleReRecommendPage() {
    if (!openAiDialog) return;
    openAiDialog('重新推荐页面', { systemName: props.systemName }, (resultText) => {
        proxy.$modal.msgSuccess('页面推荐已更新');
    });
}

function handleRecommendOp(row) {
    if (!openAiDialog) return;
    // 提示词：推荐详情页面
    let promptId = "127";
    if (row.nodeValue === '数据分析') {
        promptId = "305149983517184000";
    }
    if (row.nodeValue === '用户端') {
        promptId = "305151470142099456";
    }
    openAiDialog('推荐详情操作页面', {
        id: promptId,
        nodeId: row.id,
        moduleId: '',
        templateId: '',
        columnId: '',
        dataId: ''
    }, async (resultText) => {
        proxy.$modal.msgSuccess(`正在为子系统"${row.name}"生成详情操作页面方案...`);
        const pageList = parseAiResult(resultText);
        await commitPages(pageList, row, 'sys');
    });
}

function handleRecommendFront(row) {
    if (!openAiDialog) return;
    // 提示词：推荐前台网站页面
    const promptId = "162";
    openAiDialog('推荐前台页面', {
        id: promptId,
        nodeId: row.parentId,
        moduleId: row.id,
        templateId: '',
        columnId: '',
        dataServiceId: '',
        selectedModelIds: '',
        dataId: ''
    }, async (resultText) => {
        proxy.$modal.msgSuccess(`正在为子系统"${row.name}"生成前台页面方案...`);
        const pageList = parseAiResult(resultText);
        await commitPages(pageList, row, 'module');
    });
}

function handleRecommendDynamic(row) {
    if (!openAiDialog) return;
    // 提示词：推荐模块基础页面
    const promptId = "305159229076017152";
    openAiDialog('推荐基础页面', {
        id: promptId,
        nodeId: row.parentId,
        moduleId: row.id,
        templateId: '',
        columnId: '',
        dataServiceId: '',
        selectedModelIds: '',
        dataId: ''
    }, async (resultText) => {
        proxy.$modal.msgSuccess(`正在为模块"${row.name}"生成基础页面方案...`);
        const pageList = parseAiResult(resultText);
        await commitPages(pageList, row, 'module');
    });
}

function handleRecommendKey(row) {
    if (!openAiDialog) return;
    // 提示词：推荐重点页面
    const promptId = "142";
    openAiDialog('推荐重点页面', {
        id: promptId,
        nodeId: row.id,
        moduleId: '',
        templateId: '',
        columnId: '',
        dataId: ''
    }, async (resultText) => {
        proxy.$modal.msgSuccess(`正在为子系统"${row.name}"生成重点页面方案...`);
        const pageList = parseAiResult(resultText);
        await commitPages(pageList, row, 'sys');
    });
}

function handleBatchWrite(row) {
    if (!openAiDialog) return;
    // 提示词：批量编写页面
    const promptId = "152";
    openAiDialog('批量编写页面', {
        id: promptId,
        nodeId: row.id,
        moduleId: '',
        templateId: '',
        columnId: '',
        dataId: ''
    }, async (resultText) => {

    }, {
        showResult: false,
        alertConfig: {
            title: '操作说明',
            type: 'warning',
            description: '批量编写页面的任务只能提交给minimax或manus等智能体，不能直接提交给大模型。需要挨个打开minimax的文件夹、挨个打开页面代码文件、挨个复制粘贴、挨个保存和预览。'
        }
    });
}

async function handleRecommendPortal(row) {
    if (!openAiDialog) return;
    // 提示词：推荐网站页面
    const promptId = "153";
    openAiDialog('推荐网站页面', {
        id: promptId,
        nodeId: row.id,
        moduleId: '',
        templateId: '',
        columnId: '',
        dataId: ''
    }, async (resultText) => {
        proxy.$modal.msgSuccess(`正在为系统推荐网站页面方案...`);
        const pageList = parseAiResult(resultText);
        // 2. 如果解析到了页面对象，调用后端接口提交
        await commitPages(pageList, workPortalNodeId.value, 'sys');
    });
}
async function handleAddWorkPortal() {
    if (!openAiDialog) return;
    // 提示词：推荐工作门户
    const promptId = "128";
    openAiDialog('推荐工作门户', {
        id: promptId,
        nodeId: '',
        moduleId: '',
        templateId: '',
        columnId: '',
        dataId: ''
    }, async (resultText) => {
        proxy.$modal.msgSuccess(`正在为系统推荐工作门户方案...`);
        const pageList = parseAiResult(resultText);
        // 2. 如果解析到了页面对象，调用后端接口提交
        await commitPages(pageList, workPortalNodeId.value, 'sys');
    });
}

/** 触发推荐工作台 */
async function handleDesignWorkBench() {
    if (!openAiDialog) return;
    // 提示词：推荐工作台
    const promptId = "313508337834659840";
    openAiDialog('设计工作台', {
        id: promptId,
        nodeId: '',
        moduleId: '',
        templateId: '',
        columnId: '',
        dataServiceId: '',
        selectedModelIds: '',
        dataId: ''
    }, async (resultText) => {
        proxy.$modal.msgSuccess(`正在为系统推荐工作台方案...`);
        const pageList = parseAiResult(resultText);
        // 确认应用后调用方法和handleAddWorkPortal一致
        await commitPages(pageList, workPortalNodeId.value, 'sys');
    });
}

/** 解析 AI 返回的结果列表 */
function parseAiResult(resultText) {
    let pageList = [];
    try {
        // 尝试通过正则表达式提取 JSON 数组部分
        const jsonMatch = resultText.match(/\[\s*\{.*\}\s*\]/s);
        const jsonStr = jsonMatch ? jsonMatch[0] : resultText;

        try {
            // 优先尝试标准解析
            pageList = JSON.parse(jsonStr);
        } catch (jsonErr) {
            // 针对单引号、无引号键名等非标 JSON，尝试作为 JS 字面量解析
            try {
                pageList = new Function(`return ${jsonStr}`)();
            } catch (evalErr) {
                throw new Error("标准解析与宽松解析均失败");
            }
        }
    } catch (e) {
        console.error("解析 AI 返回的结果失败，尝试正则兜底:", e);
        // 兜底逻辑：如果不是数组结构，尝试按行正则解析 (格式: 名称 | 类型 | 内容)
        const lines = resultText.split('\n');
        lines.forEach(line => {
            const match = line.match(/(.+)\s*\|\s*(.+)\s*\|\s*(.+)/);
            if (match) {
                pageList.push({
                    name: match[1].trim().replace(/^\d+\.\s*/, ''),
                    type: match[2].trim(),
                    content: match[3].trim()
                });
            }
        });
    }

    // 统一清洗数据，确保符合业务模型
    if (Array.isArray(pageList)) {
        return pageList.map(item => ({
            name: item.name || item.title || '未命名页面',
            type: Array.isArray(item.type) ? item.type[0] : (item.type || '页面'),
            content: item.content || item.description || item.desc || ''
        }));
    }

    return [];
}

/** 提交解析后的页面列表并刷新树 */
async function commitPages(pageList, rowOrId, type) {
    if (!pageList || pageList.length === 0) return;
    const nodeId = rowOrId && typeof rowOrId === 'object' ? rowOrId.id : rowOrId;
    try {
        const res = await request({
            url: '/subsystem/createPage',
            method: 'post',
            params: {
                nodeId: nodeId,
                type: type
            },
            data: pageList
        });
        proxy.$modal.msgSuccess(res.msg || `成功创建 ${res.data || pageList.length} 个页面`);
        // 刷新特定节点或其父级
        refreshNode(rowOrId);
    } catch (error) {
        console.error("创建页面失败:", error);
    }
}

/** 递归查找内部节点 ID */
function findInternalNodeId(list, value) {
    for (const node of list) {
        if (node.value === value) return node.id;
        if (node.children && node.children.length > 0) {
            const foundId = findInternalNodeId(node.children, value);
            if (foundId) return foundId;
        }
    }
    return '';
}

function handleRecommendSingle(row) {
    if (!openAiDialog) return;
    // 提示词：推荐单个详情页
    const promptId = "132";
    openAiDialog('推荐单个详情页', {
        id: promptId,
        nodeId: row.parentId,
        moduleId: row.id,
        templateId: '',
        columnId: '',
        dataId: ''
    }, async (resultText) => {
        proxy.$modal.msgSuccess(`正在为系统推荐单个详情页方案...`);
        const pageList = parseAiResult(resultText);
        // 2. 如果解析到了页面对象，调用后端接口提交
        await commitPages(pageList, row, 'module');
    });
}

function toDynamicPage(row) {
    router.push(getAppPath(`/lowcode/dynamicPage?modelId=${row.id}`));
}

function handleRecommendModuleKey(row) {
    if (!openAiDialog) return;
    // 提示词：推荐重点页面
    const promptId = "122";
    openAiDialog('推荐重点页面', {
        id: promptId,
        nodeId: row.parentId,
        moduleId: row.id,
        templateId: '',
        columnId: '',
        dataId: ''
    }, async (resultText) => {
        proxy.$modal.msgSuccess(`正在为系统推荐重点页面方案...`);
        const pageList = parseAiResult(resultText);
        // 2. 如果解析到了页面对象，调用后端接口提交
        await commitPages(pageList, row, 'module');
    });
}

function handleGoWrite(row) {
    if (!row.id) {
        proxy.$modal.msgWarning("无效的页面 ID");
        return;
    }
    router.push(getAppPath(`/ai/write/${row.id}`));
}

function handleDeletePage(row) {
    proxy.$modal.confirm(`确认要删除页面 "${row.name}" 吗？这将同时删除 PC 端和移动端数据。`).then(async () => {
        try {
            await delPageSourceByCode(row.tableName);
            proxy.$modal.msgSuccess("删除成功");
            // 刷新该页面的父节点（模块或根分类）
            refreshNode(row.parentId);
        } catch (e) {
            console.error(e);
        }
    });
}

const getCategoryLabel = (cat) => {
    const map = {
        '1': '子系统',
        '2': '模块',
        '3': '页面'
    };
    return map[cat] || cat;
}

const getCategoryTagType = (cat) => {
    const map = {
        '1': '',
        '2': 'success',
        '3': 'warning'
    };
    return map[cat] || 'info';
}
</script>

<style scoped>
.recommend-container {
    padding: 0;
}

/* ===== 顶部展示栏 (与 RecommendField 一致) ===== */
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

/* ===== 推荐面板 (与 RecommendField 一致) ===== */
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
    padding: 16px 20px;
    border-bottom: 1px solid #f2f5fc;
    display: flex;
    justify-content: flex-start;
    gap: 12px;
    background: #fafcff;
}

.action-group {
    display: flex;
    align-items: center;
    gap: 8px;
}

.action-pill {
    padding: 4px 12px;
    border-radius: 20px;
    font-size: 12px;
    cursor: pointer;
    transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
    display: flex;
    align-items: center;
    gap: 6px;
    border: 1px solid transparent;
}

.pill-num {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 16px;
    height: 16px;
    background: rgba(255, 255, 255, 0.4);
    border-radius: 50%;
    font-size: 10px;
    font-weight: 700;
}

.action-pill.primary {
    background: #e6f7ff;
    color: #1890ff;
    border-color: #91d5ff;
}

.action-pill.primary:hover {
    background: #1890ff;
    color: #fff;
    transform: translateY(-1px);
    box-shadow: 0 4px 12px rgba(24, 144, 255, 0.2);
}

.action-pill.success {
    background: #f6ffed;
    color: #52c41a;
    border-color: #b7eb8f;
}

.action-pill.success:hover {
    background: #52c41a;
    color: #fff;
    transform: translateY(-1px);
    box-shadow: 0 4px 12px rgba(82, 196, 26, 0.2);
}

.action-pill.warning {
    background: #fff7e6;
    color: #fa8c16;
    border-color: #ffd591;
}

.action-pill.warning:hover {
    background: #fa8c16;
    color: #fff;
    transform: translateY(-1px);
    box-shadow: 0 4px 12px rgba(250, 140, 22, 0.2);
}

.action-pill.info {
    background: #f5f5f5;
    color: #595959;
    border-color: #d9d9d9;
}

.action-pill.info:hover {
    background: #595959;
    color: #fff;
    transform: translateY(-1px);
    box-shadow: 0 4px 12px rgba(89, 89, 89, 0.2);
}

.action-btn-mini {
    border-radius: 4px !important;
    padding: 4px 8px !important;
    font-size: 12px !important;
}

/* ===== 表格样式 (保持列逻辑) ===== */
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

.row-name {
    font-size: 13.5px;
    color: #2c3e6b;
    font-weight: 500;
}

.op-actions {
    display: flex;
    align-items: center;
}

/* ===== 操作部分按钮样式 (业务特定) ===== */
.subsystem-btns {
    display: flex;
    gap: 12px;
}

.recommend-tag {
    background: #f0f7ff;
    border: 1px solid #d1e2ff;
    color: #1890ff;
    padding: 2px 10px;
    border-radius: 6px;
    font-size: 12px;
    cursor: pointer;
    transition: all 0.2s;
    user-select: none;
}

.recommend-tag:hover {
    background: #1890ff;
    color: #fff;
    border-color: #1890ff;
}

.text-op-btn {
    color: #1890ff;
    cursor: pointer;
    font-size: 13px;
    margin-right: 16px;
    transition: all 0.2s;
    user-select: none;
    font-weight: 400;
}

.text-op-btn:hover {
    color: #40a9ff;
    text-decoration: underline;
}

.adjust-btn-link {
    font-size: 13px !important;
    color: #1890ff !important;
    padding: 0 !important;
}

.write-btn {
    background: linear-gradient(90deg, #67C23A, #85ce61) !important;
    border: none !important;
    padding: 4px 16px !important;
}

.status-added {
    color: #67C23A;
    font-size: 12px;
    background: #edf9f1;
    border: 1px solid #b8eac5;
    border-radius: 4px;
    padding: 1px 7px;
}

.status-pending {
    color: #e6a23c;
    font-size: 12px;
    background: #fdf6ec;
    border: 1px solid #f5dab1;
    border-radius: 4px;
    padding: 1px 7px;
}

.status-mobile-added {
    color: #2f54eb;
    font-size: 12px;
    background: #f0f5ff;
    border: 1px solid #adc6ff;
    border-radius: 4px;
    padding: 1px 7px;
}

.status-mobile-pending {
    color: #722ed1;
    font-size: 12px;
    background: #f9f0ff;
    border: 1px solid #d3adf7;
    border-radius: 4px;
    padding: 1px 7px;
}

.mobile-none {
    color: #f56c6c;
    font-size: 13px;
    font-weight: 500;
}

.delete-btn {
    padding: 4px 12px !important;
}

.page-func-type-label {
    display: inline-block;
    padding: 2px 8px;
    background-color: #f5f7fa;
    border: 1px solid #ebeef5;
    border-radius: 4px;
    font-size: 12px;
    color: #606266;
}

:deep(.el-table__expand-icon) {
    color: #3a7bd5 !important;
    font-size: 14px;
}

:deep(.el-table__indent) {
    padding-left: 16px !important;
}
</style>
