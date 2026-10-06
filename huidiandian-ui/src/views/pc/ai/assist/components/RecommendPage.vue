<template>
    <div class="recommend-container">
        <!-- 顶部状态栏 -->
        <div class="content-search-bar">
            <span class="system-name-label">系统名称：{{ systemName || '智能低代码平台' }}</span>
            <div class="batch-btn-group">
                <el-dropdown trigger="click" @command="handleBatchCommand">
                    <el-button type="primary" size="small">
                        批量操作
                        <el-icon class="el-icon--right"><ArrowDown /></el-icon>
                    </el-button>
                    <template #dropdown>
                        <el-dropdown-menu>
                            <el-dropdown-item command="designPages">设计模块基础页面</el-dropdown-item>
                            <el-dropdown-item command="detailPages">设计模块详情页面</el-dropdown-item>
                            <el-dropdown-item command="subsystemPages">设计子系统页面</el-dropdown-item>
                            <el-dropdown-item divided command="writeFirstHalf">批量编写前一半</el-dropdown-item>
                            <el-dropdown-item command="writeSecondHalf">批量编写后一半</el-dropdown-item>
                        </el-dropdown-menu>
                    </template>
                </el-dropdown>
            </div>
        </div>

        <!-- 推荐结果面板 -->
        <div class="recommend-panel">
            <div class="panel-actions">
                <el-button type="primary" @click="handleAddWorkPortal(null)">设计工作门户</el-button>
                <el-button type="success" @click="handleDesignWorkBench">设计工作台</el-button>
                <el-button type="warning" icon="Download" @click="handleBatchExportVue">批量导出页面</el-button>
                <el-button type="info" icon="Document" @click="exportPageListMarkdown">导出页面清单</el-button>
            </div>

            <!-- 树形展示列表 (业务逻辑列) -->
            <el-table ref="treeTable" :data="pageRecommendList" v-loading="pageLoading" row-key="rowKey" lazy
                :load="loadChildren" :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
                header-row-class-name="table-header" class="ai-tree-table">
                <el-table-column label="子系统、模块和页面" prop="name" min-width="280">
                    <template #default="scope">
                        <span class="row-name" :style="{ paddingLeft: `${(scope.row.level || 0) * 5}px` }">{{ scope.row.name }}</span>
                    </template>
                </el-table-column>

                <el-table-column label="类别" prop="category" width="120">
                    <template #default="scope">
                        <el-tag size="small" :type="getCategoryTagType(scope.row.category)">
                            {{ getCategoryLabel(scope.row.category) }}
                        </el-tag>
                    </template>
                </el-table-column>

                <el-table-column label="操作" min-width="400">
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
                                    <el-tooltip content="按业务角色同时推荐通用工作门户与工作台（名称、说明、主模块）" placement="top">
                                        <div class="action-pill warning" @click="handleRecommendRoleWorkPortal(scope.row)">
                                            门户工作台
                                        </div>
                                    </el-tooltip>
                                    <el-tooltip content="批量编写当前子系统下所有待编写手机版页面" placement="top">
                                        <div class="action-pill success" @click="handleBatchWriteMobile(scope.row)">
                                            批量编写手机版
                                        </div>
                                    </el-tooltip>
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
                                    <el-divider direction="vertical" />
                                    <el-button link type="warning" size="small"
                                        @click="handleRecommendResourceAlloc(scope.row)">资源分配</el-button>
                                </div>
                            </template>

                            <!-- 页面级别操作 -->
                            <template v-else-if="scope.row.category === '3'">
                                <el-button v-if="!isConfigOnlyNode(scope.row)" type="primary" size="small"
                                    class="action-btn-mini" @click="handleGoWrite(scope.row)">
                                    <el-icon>
                                        <EditPen />
                                    </el-icon> 编写代码
                                </el-button>
                                <el-button v-if="scope.row.workPortalConfigId" type="warning" size="small"
                                    class="action-btn-mini" @click="goWorkPortalConfig(scope.row)">
                                    门户配置
                                </el-button>
                                <el-button v-if="scope.row.workbenchConfigId" type="warning" size="small"
                                    class="action-btn-mini" @click="goWorkbenchConfig(scope.row)">
                                    工作台配置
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
                        <el-button v-if="scope.row.category === '3' && !isConfigOnlyNode(scope.row)" type="danger"
                            size="small" icon="Delete" class="delete-btn" @click="handleDeletePage(scope.row)">
                            删除
                        </el-button>
                    </template>
                </el-table-column>
            </el-table>
        </div>

        <!-- 批量执行组件 -->
        <BatchAutoExecute ref="batchExecRef" />
    </div>
</template>

<script setup>
import { ref, getCurrentInstance, inject, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { Delete, EditPen, Download, ArrowDown } from '@element-plus/icons-vue'
import { ElMessageBox } from 'element-plus';
import request from '@/utils/request';

import { delPageSourceByCode, getPageSource, savePageSource, publishPageVersion, getNextVersion, listPageSource } from "@/api/lowCode/dynamicPage";
import { getAppPath } from '@/utils/huidiandian';
import { getToken } from '@/utils/auth';
import JSZip from 'jszip';
import BatchAutoExecute from './BatchAutoExecute.vue';
import { listWorkPortal, addWorkPortal, listPortalModels } from '@/api/lowCode/workPortal';
import { listWorkbench, addWorkbench } from '@/api/lowCode/workbench';
import { extractJsonItems, idKey } from '@/utils/aiAutoConfig';

/** 子系统行：按业务角色同时推荐门户+工作台（仅名称/说明/主模块） */
const SUBSYSTEM_ROLE_PORTAL_PROMPT_ID = '352010000000000004';

/** 模块行：资源分配页面详细设计（返回 2 条页面：资源使用概况 + 资源使用工作台） */
const RESOURCE_ALLOC_PROMPT_ID = '352020000000000001';

const { proxy } = getCurrentInstance();
const router = useRouter();
const openAiDialog = inject('openAiDialog');
const batchExecRef = ref(null);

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
        pageRecommendList.value = (res.data || []).map(node => transformNode(node, 0));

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
            const transformed = transformNode(node, (row.level || 0) + 1);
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
function transformNode(node, level = 0) {
    const { children, ...rest } = node;
    const result = {
        ...rest,
        rowKey: `${node.nodeType}_${node.id}`,
        category: node.nodeType,
        level: level
    };
    if (node.label && !result.name) {
        result.name = node.label;
    }
    return result;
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

/**
 * 模块：资源分配页面详细设计
 * 调用提示词模板生成「资源使用概况页 + 资源使用工作台页」的详细设计，并写入页面资源表（恰好 2 条）
 */
function handleRecommendResourceAlloc(row) {
    if (!openAiDialog) return;
    openAiDialog('资源分配页面详细设计', {
        id: RESOURCE_ALLOC_PROMPT_ID,
        nodeId: row.parentId,
        moduleId: row.id,
        templateId: '',
        columnId: '',
        dataServiceId: '',
        selectedModelIds: '',
        dataId: ''
    }, async (resultText) => {
        const pageList = parseAiResult(resultText);
        if (!pageList || pageList.length === 0) {
            proxy.$modal.msgWarning('未解析到资源分配页面数据，请重试');
            return;
        }
        if (pageList.length !== 2) {
            proxy.$modal.msgWarning(`预期 2 条资源分配页面，实际解析到 ${pageList.length} 条，已按前 2 条提交`);
        }
        await commitPages(pageList.slice(0, 2), row, 'module');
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

/** 子系统行：推理业务角色，同时推荐工作门户与工作台（仅名称、说明、主模块） */
function handleRecommendRoleWorkPortal(row) {
    if (!openAiDialog) return;
    openAiDialog('推荐工作门户与工作台', {
        id: SUBSYSTEM_ROLE_PORTAL_PROMPT_ID,
        nodeId: row.id,
        moduleId: '',
        templateId: '',
        columnId: '',
        dataId: ''
    }, async (resultText) => {
        await commitRolePortalWorkbenchRecommend(resultText, row);
    });
}

function pairedWorkbenchName(portalName) {
    const name = String(portalName || '').trim();
    if (!name) return '';
    if (name.endsWith('工作门户')) {
        return name.slice(0, -4) + '工作台';
    }
    if (name.endsWith('工作台')) {
        return name;
    }
    return name + '工作台';
}

function normalizePortalName(roleName, portalObj) {
    const fromAi = String(portalObj?.portalName || portalObj?.portal_name || '').trim();
    if (fromAi) return fromAi;
    const role = String(roleName || '').trim();
    if (!role) return '';
    return role.endsWith('工作门户') ? role : role + '工作门户';
}

function normalizeWorkbenchName(roleName, portalName, workbenchObj) {
    const fromAi = String(workbenchObj?.workbenchName || workbenchObj?.workbench_name || '').trim();
    if (fromAi) return fromAi;
    if (portalName) return pairedWorkbenchName(portalName);
    const role = String(roleName || '').trim();
    if (!role) return '';
    return role.endsWith('工作台') ? role : (role.endsWith('工作门户') ? role.slice(0, -4) + '工作台' : role + '工作台');
}

async function fetchPortalsByCategory(categoryId) {
    const res = await listWorkPortal({ categoryId, pageNum: 1, pageSize: 500 });
    return res.rows || [];
}

async function fetchWorkbenchNameSet() {
    const res = await listWorkbench({ pageNum: 1, pageSize: 1000 });
    const rows = res.rows || [];
    return new Set(rows.map(r => String(r.workbenchName || '').trim()).filter(Boolean));
}

/** 仅写入名称、说明、主模块（及所属子系统） */
function buildPortalSavePayload(portalObj, categoryId, knownModelIds, portalName) {
    const mainModelId = idKey(portalObj?.mainModelId ?? portalObj?.main_model_id);
    if (!mainModelId || !knownModelIds.has(mainModelId)) {
        return null;
    }
    return {
        portalName,
        categoryId: idKey(categoryId) || categoryId,
        mainModelId,
        remark: portalObj?.remark != null ? String(portalObj.remark) : undefined,
        bizStages: [],
        publishStatus: '0',
        status: '0'
    };
}

/** 仅写入名称、说明、主模块；其余字段用安全默认值 */
function buildWorkbenchSavePayload(workbenchObj, knownModelIds, workbenchName) {
    const mainModelId = idKey(workbenchObj?.mainModelId ?? workbenchObj?.main_model_id);
    if (!mainModelId || !knownModelIds.has(mainModelId)) {
        return null;
    }
    return {
        workbenchName,
        mainModelId,
        layoutStyle: 'top_left',
        categoryEnabled: '0',
        leftModelId: null,
        rightModelId: null,
        remark: workbenchObj?.remark != null ? String(workbenchObj.remark) : undefined,
        categories: [],
        publishStatus: '0',
        status: '0'
    };
}

/**
 * 解析 AI 结果并写入通用工作门户 / 工作台基本信息；按名称跳过已存在项。
 */
async function commitRolePortalWorkbenchRecommend(resultText, row) {
    const items = extractJsonItems(resultText);
    if (!items.length) {
        proxy.$modal.msgError('未能解析 AI 返回的推荐结果，请重试');
        return;
    }
    proxy.$modal.loading(`正在写入子系统「${row.name}」的配置...`);
    let portalAdded = 0;
    let portalSkipped = 0;
    let workbenchAdded = 0;
    let workbenchSkipped = 0;
    let invalid = 0;
    try {
        const modelsRes = await listPortalModels(row.id);
        const allModels = modelsRes.data || [];
        const knownModelIds = new Set(allModels.map(m => idKey(m.id)).filter(Boolean));
        if (!knownModelIds.size) {
            proxy.$modal.msgWarning(`子系统「${row.name}」下暂无业务模块，无法写入配置`);
            return;
        }
        const existingPortals = await fetchPortalsByCategory(row.id);
        const portalNameSet = new Set(existingPortals.map(p => String(p.portalName || '').trim()).filter(Boolean));
        const workbenchNameSet = await fetchWorkbenchNameSet();

        for (const item of items) {
            if (!item) continue;
            const roleName = item.roleName || item.role_name || '';
            let portalObj = item.portal || item.workPortal || null;
            let workbenchObj = item.workbench || item.workBench || null;
            // 兼容 AI 返回扁平结构（无 portal/workbench 嵌套）
            if (!portalObj && (item.portalName || item.portal_name)) {
                portalObj = {
                    portalName: item.portalName || item.portal_name,
                    remark: item.portalRemark || item.portal_remark || item.remark,
                    mainModelId: item.portalMainModelId || item.portal_main_model_id || item.mainModelId || item.main_model_id
                };
            }
            if (!workbenchObj && (item.workbenchName || item.workbench_name)) {
                workbenchObj = {
                    workbenchName: item.workbenchName || item.workbench_name,
                    remark: item.workbenchRemark || item.workbench_remark || item.remark,
                    mainModelId: item.workbenchMainModelId || item.workbench_main_model_id || item.mainModelId || item.main_model_id
                };
            }
            // AI 常只返回 portal：按角色规范从门户合成工作台（同主模块、成对命名）
            if (!workbenchObj && portalObj) {
                const portalNameHint = normalizePortalName(roleName, portalObj);
                workbenchObj = {
                    workbenchName: pairedWorkbenchName(portalNameHint)
                        || normalizeWorkbenchName(roleName, portalNameHint, null),
                    remark: portalObj.remark,
                    mainModelId: portalObj.mainModelId ?? portalObj.main_model_id
                };
            }
            // 工作台缺 mainModelId 时回退到门户主模块
            if (workbenchObj && portalObj) {
                const wbMid = idKey(workbenchObj.mainModelId ?? workbenchObj.main_model_id);
                if (!wbMid) {
                    workbenchObj.mainModelId = portalObj.mainModelId ?? portalObj.main_model_id;
                }
            }

            if (portalObj) {
                const portalName = normalizePortalName(roleName, portalObj);
                if (!portalName) {
                    invalid++;
                } else if (portalNameSet.has(portalName)) {
                    portalSkipped++;
                } else {
                    const payload = buildPortalSavePayload(portalObj, row.id, knownModelIds, portalName);
                    if (!payload) {
                        invalid++;
                    } else {
                        await addWorkPortal(payload, { headers: { repeatSubmit: false } });
                        portalNameSet.add(portalName);
                        portalAdded++;
                    }
                }
            }

            if (workbenchObj) {
                const portalNameHint = normalizePortalName(roleName, portalObj)
                    || String(item.portalName || item.portal_name || '').trim();
                const workbenchName = normalizeWorkbenchName(roleName, portalNameHint, workbenchObj);
                if (!workbenchName) {
                    invalid++;
                } else if (workbenchNameSet.has(workbenchName)) {
                    workbenchSkipped++;
                } else {
                    const payload = buildWorkbenchSavePayload(workbenchObj, knownModelIds, workbenchName);
                    if (!payload) {
                        invalid++;
                    } else {
                        await addWorkbench(payload, { headers: { repeatSubmit: false } });
                        workbenchNameSet.add(workbenchName);
                        workbenchAdded++;
                    }
                }
            }
        }

        const parts = [
            `门户新增 ${portalAdded}、跳过 ${portalSkipped}`,
            `工作台新增 ${workbenchAdded}、跳过 ${workbenchSkipped}`
        ];
        if (invalid) {
            parts.push(`无效 ${invalid}`);
        }
        if (portalAdded + workbenchAdded === 0 && invalid === 0) {
            proxy.$modal.msgSuccess(`全部已存在，已按名称跳过（${parts.join('；')}）`);
        } else if (portalAdded + workbenchAdded === 0) {
            proxy.$modal.msgWarning(`未写入有效配置（${parts.join('；')}）`);
        } else {
            proxy.$modal.msgSuccess(`写入完成：${parts.join('；')}。请展开子系统查看门户与工作台配置，点击「门户配置/工作台配置」继续完善`);
            // 刷新当前子系统节点，使未生成页面的配置立刻出现在树中
            await refreshNode(row);
        }
    } catch (e) {
        console.error('写入工作门户/工作台配置失败', e);
        proxy.$modal.msgError(e?.message || '写入配置失败');
    } finally {
        proxy.$modal.closeLoading();
    }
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

/** 顶部批量操作下拉 */
function handleBatchCommand(command) {
    const map = {
        designPages: handleBatchDesignPages,
        detailPages: handleBatchDetailPages,
        subsystemPages: handleBatchSubsystemPages,
        writeFirstHalf: handleBatchWriteFirstHalf,
        writeSecondHalf: handleBatchWriteSecondHalf
    };
    const fn = map[command];
    if (fn) {
        fn();
    }
}

/** 设计模块基础页面 */
async function handleBatchDesignPages() {
    if (!pageRecommendList || pageRecommendList.length === 0) {
        proxy.$modal.msgWarning('暂无可处理的系统');
        return;
    }

    if (batchExecRef.value) {
        batchExecRef.value.batchDialogVisible = true;
        batchExecRef.value.addExecuteStep('开始执行设计模块基础页面操作！', 'running');
    }

    try {
        await batchAutoExecute_4();
    } catch (error) {
        if (!error.message.includes('任务已终止')) {
            const errMsg = error.message || '未知异常';
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('设计模块基础页面执行失败：' + errMsg, 'error');
                batchExecRef.value.addOrUpdateDynamicContent('执行异常信息', errMsg, 'error');
            }
            proxy.$modal.msgError('批量执行失败：' + errMsg);
            console.error('批量执行异常：', error);
        }
    }
}

/** 设计模块详情页面 */
async function handleBatchDetailPages() {
    if (!pageRecommendList || pageRecommendList.length === 0) {
        proxy.$modal.msgWarning('暂无可处理的系统');
        return;
    }

    if (batchExecRef.value) {
        batchExecRef.value.batchDialogVisible = true;
        batchExecRef.value.addExecuteStep('开始执行设计模块详情页面操作！', 'running');
    }

    try {
        await batchAutoExecute_5();
    } catch (error) {
        if (!error.message.includes('任务已终止')) {
            const errMsg = error.message || '未知异常';
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('设计模块详情页面执行失败：' + errMsg, 'error');
                batchExecRef.value.addOrUpdateDynamicContent('执行异常信息', errMsg, 'error');
            }
            proxy.$modal.msgError('批量执行失败：' + errMsg);
            console.error('批量执行异常：', error);
        }
    }
}

/** 设计子系统页面 */
async function handleBatchSubsystemPages() {
    if (!pageRecommendList || pageRecommendList.length === 0) {
        proxy.$modal.msgWarning('暂无可处理的系统');
        return;
    }

    if (batchExecRef.value) {
        batchExecRef.value.batchDialogVisible = true;
        batchExecRef.value.addExecuteStep('开始执行设计子系统页面操作！', 'running');
    }

    try {
        await batchAutoExecute_6();
    } catch (error) {
        if (!error.message.includes('任务已终止')) {
            const errMsg = error.message || '未知异常';
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('设计子系统页面执行失败：' + errMsg, 'error');
                batchExecRef.value.addOrUpdateDynamicContent('执行异常信息', errMsg, 'error');
            }
            proxy.$modal.msgError('批量执行失败：' + errMsg);
            console.error('批量执行异常：', error);
        }
    }
}

/** 批量编写前一半 */
async function handleBatchWriteFirstHalf() {
    if (!pageRecommendList || pageRecommendList.length === 0) {
        proxy.$modal.msgWarning('暂无可处理的系统');
        return;
    }

    if (batchExecRef.value) {
        batchExecRef.value.batchDialogVisible = true;
        batchExecRef.value.addExecuteStep('开始获取所有待编写页面...', 'running');
    }

    try {
        const allPages = await getAllPageNodes();
        if (allPages.length === 0) {
            proxy.$modal.msgWarning('未找到任何页面');
            return;
        }

        const total = allPages.length;
        const firstHalfCount = Math.ceil(total / 2);
        const firstHalfPages = allPages.slice(0, firstHalfCount);

        await batchAutoExecute_7(firstHalfPages, '前一半');
    } catch (error) {
        if (!error.message.includes('任务已终止')) {
            const errMsg = error.message || '未知异常';
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('批量编写前一半执行失败：' + errMsg, 'error');
                batchExecRef.value.addOrUpdateDynamicContent('执行异常信息', errMsg, 'error');
            }
            proxy.$modal.msgError('批量执行失败：' + errMsg);
            console.error('批量执行异常：', error);
        }
    }
}

/** 批量编写后一半 */
async function handleBatchWriteSecondHalf() {
    if (!pageRecommendList || pageRecommendList.length === 0) {
        proxy.$modal.msgWarning('暂无可处理的系统');
        return;
    }

    if (batchExecRef.value) {
        batchExecRef.value.batchDialogVisible = true;
        batchExecRef.value.addExecuteStep('开始获取所有待编写页面...', 'running');
    }

    try {
        const allPages = await getAllPageNodes();
        if (allPages.length === 0) {
            proxy.$modal.msgWarning('未找到任何页面');
            return;
        }

        const total = allPages.length;
        const firstHalfCount = Math.ceil(total / 2);
        const secondHalfPages = allPages.slice(firstHalfCount);

        await batchAutoExecute_7(secondHalfPages, '后一半');
    } catch (error) {
        if (!error.message.includes('任务已终止')) {
            const errMsg = error.message || '未知异常';
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('批量编写后一半执行失败：' + errMsg, 'error');
                batchExecRef.value.addOrUpdateDynamicContent('执行异常信息', errMsg, 'error');
            }
            proxy.$modal.msgError('批量执行失败：' + errMsg);
            console.error('批量执行异常：', error);
        }
    }
}

/**
 * 获取指定子系统下所有PC已编码但手机端未编码的页面节点
 * 注意：仅收集树节点，不执行页面源创建（创建逻辑在 handleBatchWriteMobile 循环中）
 */
async function getMobilePageNodes(subsystem) {
    const pages = [];

    async function collectPages(nodes) {
        for (const node of nodes) {
            if (node.category === '3' && node.edit && !node.mobileEdit) {
                pages.push(node);
            }
            if (node.children && node.children.length > 0) {
                await collectPages(node.children);
            } else if (node.hasChildren && (node.category === '1' || node.category === '2')) {
                try {
                    const res = await request({
                        url: '/subsystem/tree',
                        method: 'get',
                        params: {
                            parentId: node.id,
                            nodeType: node.nodeType,
                            isLoadPage: true
                        }
                    });
                    const children = (res.data || []).map(child => transformNode(child));
                    if (children.length > 0) {
                        node.children = children;
                        await collectPages(children);
                    }
                } catch (e) {
                    console.warn('加载节点[' + node.name + ']子节点失败:', e);
                }
            }
        }
    }

    await collectPages([subsystem]);
    return pages;
}

/**
 * 批量编写手机版页面
 * 流程：获取PC树节点 → 循环中创建手机端页面源 → AI生成代码 → 编译发布
 */
async function handleBatchWriteMobile(subsystem) {
    if (!subsystem) {
        proxy.$modal.msgWarning('请选择子系统');
        return;
    }

    // 子系统名称为“系统管理”时不处理
    if (subsystem.name === '系统管理') {
        proxy.$modal.msgWarning('系统管理子系统不处理');
        return;
    }

    if (batchExecRef.value) {
        batchExecRef.value.batchDialogVisible = true;
        batchExecRef.value.addExecuteStep('开始获取子系统【' + subsystem.name + '】下PC已编码页面...', 'running');
    }

    try {
        const pcPages = await getMobilePageNodes(subsystem);
        if (pcPages.length === 0) {
            proxy.$modal.msgWarning('未找到待编写的手机版页面');
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('未找到待编写的手机版页面', 'warning');
            }
            return;
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('共找到 ' + pcPages.length + ' 个PC页面需要生成手机版，开始依次处理', 'running');
        }

        for (let index = 0; index < pcPages.length; index++) {
            if (batchExecRef.value) {
                await batchExecRef.value.waitIfPaused();
                batchExecRef.value.batchCurrentIndex = index;
            }

            const pageItem = pcPages[index];
            let mobilePageId;

            try {
                // 1. 加载PC页面源数据
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep('页面【' + pageItem.name + '】 - 加载PC页面数据', 'running');
                }
                const pcRes = await getPageSource(pageItem.id);
                const pcPageData = pcRes.data;
                if (!pcPageData) {
                    if (batchExecRef.value) {
                        batchExecRef.value.addExecuteStep('页面【' + pageItem.name + '】 - 加载PC页面数据失败', 'error');
                    }
                    continue;
                }

                // 2. 检查/创建手机端页面源
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep('页面【' + pageItem.name + '】 - 查询手机版页面源', 'running');
                }
                const listRes = await listPageSource({
                    pageCode: pcPageData.pageCode,
                    terminalType: 'mobile'
                });
                const list = listRes.rows || listRes.data?.records || listRes.data || [];

                if (list.length > 0) {
                    mobilePageId = list[0].id;
                    if (batchExecRef.value) {
                        batchExecRef.value.addExecuteStep('页面【' + pageItem.name + '】 - 已有手机版页面源', 'success');
                    }
                } else {
                    if (batchExecRef.value) {
                        batchExecRef.value.addExecuteStep('页面【' + pageItem.name + '】 - 创建手机版页面源...', 'running');
                    }
                    const newData = {
                        ...pcPageData,
                        id: undefined,
                        terminalType: 'mobile',
                        pageName: pcPageData.pageName
                    };
                    const saveRes = await savePageSource(newData);
                    mobilePageId = saveRes.data?.id;

                    if (!mobilePageId) {
                        const retryRes = await listPageSource({
                            pageCode: pcPageData.pageCode,
                            terminalType: 'mobile'
                        });
                        const retryList = retryRes.rows || retryRes.data?.records || retryRes.data || [];
                        if (retryList.length > 0) {
                            mobilePageId = retryList[0].id;
                        }
                    }

                    if (!mobilePageId) {
                        if (batchExecRef.value) {
                            batchExecRef.value.addExecuteStep('页面【' + pageItem.name + '】 - 创建手机版页面源失败', 'error');
                        }
                        continue;
                    }
                    if (batchExecRef.value) {
                        batchExecRef.value.addExecuteStep('页面【' + pageItem.name + '】 - 手机版页面源创建成功', 'success');
                    }
                }

                // 3. 构建手机版节点对象
                const mobileNode = { ...pageItem, id: mobilePageId };

                // 4. AI生成代码
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep('页面【' + pageItem.name + '】 - 开始编写代码', 'running');
                }
                await generatePageCode(mobileNode, false);

                // 5. 编译发布
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep('页面【' + pageItem.name + '】 - 开始正式编译发布', 'running');
                }
                const publishRes = await getPageSource(mobilePageId);
                const publishData = publishRes.data;

                if (publishData) {
                    const moduleName = publishData.modelTableName || publishData.pageCategory;
                    let routePath = `/dynamic/${moduleName}/${publishData.pageCode}`;
                    if (publishData.terminalType === 'mobile') {
                        routePath = `/mobile${routePath}`;
                    }

                    const versionRes = await getNextVersion({
                        pageCode: publishData.pageCode,
                        terminalType: publishData.terminalType,
                        modelId: publishData.modelId
                    });

                    const publishForm = {
                        pageCode: publishData.pageCode,
                        versionNum: versionRes.data,
                        modelId: publishData.modelId,
                        routePath: routePath,
                        pageCategory: publishData.pageCategory,
                        terminalType: publishData.terminalType
                    };

                    await publishPageVersion(publishForm);

                    if (batchExecRef.value) {
                        batchExecRef.value.addExecuteStep('页面【' + pageItem.name + '】 - 正式编译发布成功', 'success');
                    }
                }
            } catch (pageError) {
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep('页面【' + pageItem.name + '】 - 处理失败: ' + pageError.message, 'error');
                }
                console.warn('页面【' + pageItem.name + '】处理失败:', pageError);
            }

            await new Promise(resolve => setTimeout(resolve, 200));

            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('页面【' + pageItem.name + '】 - 处理完成', 'success');
            }
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】手机版页面批量编写完成！', 'success');
            proxy.$modal.msgSuccess('批量执行完成');
        }
    } catch (error) {
        if (batchExecRef.value && error.message.includes('任务已终止')) return;
        const errMsg = error.message || '未知异常';
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('批量编写手机版页面执行失败：' + errMsg, 'error');
            batchExecRef.value.addOrUpdateDynamicContent('执行异常信息', errMsg, 'error');
        }
        proxy.$modal.msgError('批量执行失败：' + errMsg);
        console.error('批量执行异常：', error);
    }
}

/**
 * 递归获取树中所有模块节点（category === '2'）
 */
async function getAllModuleNodes() {
    const modules = [];

    async function collectModules(nodes, parentId) {
        for (const node of nodes) {
            // 子系统名称为“系统管理”时，其下方模块不生成页面
            if (node.category === '1' && node.name === '系统管理') {
                continue;
            }
            if (node.category === '2') {
                modules.push({ ...node, parentId: parentId });
            }
            // 递归处理子节点（懒加载时需要手动加载子节点）
            if (node.children && node.children.length > 0) {
                await collectModules(node.children, node.id);
            } else if (node.hasChildren && node.category === '1') {
                // 子系统节点有懒加载子节点，需要手动加载
                try {
                    const res = await request({
                        url: '/subsystem/tree',
                        method: 'get',
                        params: {
                            parentId: node.id,
                            nodeType: node.nodeType,
                            isLoadPage: true
                        }
                    });
                    const children = (res.data || []).map(child => transformNode(child));
                    if (children.length > 0) {
                        node.children = children;
                        await collectModules(children, node.id);
                    }
                } catch (e) {
                    console.warn('加载子系统[' + node.name + ']子节点失败:', e);
                }
            }
        }
    }

    await collectModules(pageRecommendList.value, null);
    return modules;
}

/** 设计模块基础页面：为每个模块生成基础页面 */
async function batchAutoExecute_4() {
    if (batchExecRef.value) {
        batchExecRef.value.batchTaskStatus = 'running';
        batchExecRef.value.batchCurrentIndex = 0;
    }

    try {
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('开始获取所有模块列表...', 'running');
        }

        // 获取所有模块节点
        const allModules = await getAllModuleNodes();

        if (allModules.length === 0) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('未找到任何模块', 'error');
            }
            return;
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('共找到 ' + allModules.length + ' 个模块，开始依次设计基础页面', 'running');
        }

        for (let index = 0; index < allModules.length; index++) {
            if (batchExecRef.value) {
                await batchExecRef.value.waitIfPaused();
                batchExecRef.value.batchCurrentIndex = index;
            }

            const moduleItem = allModules[index];

            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('处理模块【' + moduleItem.name + '】 - 开始设计基础页面', 'running');
            }
            // 为模块生成基础页面
            await generateModulePages(moduleItem);

            await new Promise(resolve => setTimeout(resolve, 200));

            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('模块【' + moduleItem.name + '】 - 基础页面设计完成', 'success');
            }
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('设计模块基础页面操作全部执行完成！', 'success');
            proxy.$modal.msgSuccess('批量执行完成');
        }
    } catch (error) {
        if (batchExecRef.value && error.message.includes('任务已终止')) return;

        const errMsg = error.message || '未知异常';
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('设计模块基础页面执行失败：' + errMsg, 'error');
            batchExecRef.value.addOrUpdateDynamicContent('执行异常信息', errMsg, 'error');
        }
        throw error;
    }
}

/** 为单个模块生成基础页面：获取提示词 → 调用AI → 解析结果 → 提交保存 */
async function generateModulePages(mod) {
    try {
        const promptId = '305159229076017152';

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 获取提示词', 'running');
        }

        const promptRes = await request({
            url: '/ai/prompt/detail',
            method: 'get',
            params: {
                id: promptId,
                nodeId: mod.parentId || '',
                moduleId: mod.id || '',
            }
        });

        if (!promptRes.content) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 获取提示词失败', 'error');
            }
            return;
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 提示词获取成功', 'success');
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 调用AI接口生成基础页面', 'running');
        }

        // 调用AI接口
        const resultText = await batchExecRef.value.chatgptMsg(promptRes.content);

        if (!resultText || resultText.trim() === '') {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - AI返回内容为空', 'error');
            }
            return;
        }

        // 解析AI结果
        const pageList = parseAiResult(resultText);

        if (!pageList || pageList.length === 0) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 未解析到页面数据', 'warning');
            }
            return;
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 解析到 ' + pageList.length + ' 个页面', 'success');
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 正在提交页面...', 'running');
        }

        // 提交保存
        await request({
            url: '/subsystem/createPage',
            method: 'post',
            params: {
                nodeId: mod.id,
                type: 'module'
            },
            data: pageList
        });

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 基础页面提交成功', 'success');
            batchExecRef.value.addOrUpdateDynamicContent(mod.name + '基础页面', resultText, 'normal');
        }
    } catch (e) {
        console.error('generateModulePages error:', e);
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 设计基础页面失败: ' + e.message, 'error');
        }
    }
}

/** 设计模块详情页面：为每个模块生成详情页面 */
async function batchAutoExecute_5() {
    if (batchExecRef.value) {
        batchExecRef.value.batchTaskStatus = 'running';
        batchExecRef.value.batchCurrentIndex = 0;
    }

    try {
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('开始获取所有模块列表...', 'running');
        }

        const allModules = await getAllModuleNodes();

        if (allModules.length === 0) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('未找到任何模块', 'error');
            }
            return;
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('共找到 ' + allModules.length + ' 个模块，开始依次设计详情页面', 'running');
        }

        for (let index = 0; index < allModules.length; index++) {
            if (batchExecRef.value) {
                await batchExecRef.value.waitIfPaused();
                batchExecRef.value.batchCurrentIndex = index;
            }

            const moduleItem = allModules[index];

            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('处理模块【' + moduleItem.name + '】 - 开始设计详情页面', 'running');
            }
            await generateModuleDetailPages(moduleItem);

            await new Promise(resolve => setTimeout(resolve, 200));

            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('模块【' + moduleItem.name + '】 - 详情页面设计完成', 'success');
            }
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('设计模块详情页面操作全部执行完成！', 'success');
            proxy.$modal.msgSuccess('批量执行完成');
        }
    } catch (error) {
        if (batchExecRef.value && error.message.includes('任务已终止')) return;

        const errMsg = error.message || '未知异常';
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('设计模块详情页面执行失败：' + errMsg, 'error');
            batchExecRef.value.addOrUpdateDynamicContent('执行异常信息', errMsg, 'error');
        }
        throw error;
    }
}

/** 为单个模块生成详情页面：获取提示词 → 调用AI → 解析结果 → 提交保存 */
async function generateModuleDetailPages(mod) {
    try {
        // 提示词ID：推荐详情页
        const promptId = '132';

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 获取提示词', 'running');
        }

        const promptRes = await request({
            url: '/ai/prompt/detail',
            method: 'get',
            params: {
                id: promptId,
                nodeId: mod.parentId || '',
                moduleId: mod.id || '',
            }
        });

        if (!promptRes.content) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 获取提示词失败', 'error');
            }
            return;
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 提示词获取成功', 'success');
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 调用AI接口生成详情页面', 'running');
        }

        const resultText = await batchExecRef.value.chatgptMsg(promptRes.content);

        if (!resultText || resultText.trim() === '') {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - AI返回内容为空', 'error');
            }
            return;
        }

        const pageList = parseAiResult(resultText);

        if (!pageList || pageList.length === 0) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 未解析到页面数据', 'warning');
            }
            return;
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 解析到 ' + pageList.length + ' 个页面', 'success');
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 正在提交页面...', 'running');
        }

        await request({
            url: '/subsystem/createPage',
            method: 'post',
            params: {
                nodeId: mod.id,
                type: 'module'
            },
            data: pageList
        });

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 详情页面提交成功', 'success');
            batchExecRef.value.addOrUpdateDynamicContent(mod.name + '详情页面', resultText, 'normal');
        }
    } catch (e) {
        console.error('generateModuleDetailPages error:', e);
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 设计详情页面失败: ' + e.message, 'error');
        }
    }
}

/**
 * 获取树中所有子系统节点（category === '1'）
 */
async function getAllSubsystemNodes() {
    const subsystems = [];

    async function collectNodes(nodes) {
        for (const node of nodes) {
            // 子系统名称为“系统管理”时不设计页面
            if (node.category === '1' && node.name === '系统管理') {
                continue;
            }
            if (node.category === '1') {
                subsystems.push(node);
            }
            if (node.children && node.children.length > 0) {
                await collectNodes(node.children);
            }
        }
    }

    await collectNodes(pageRecommendList.value);
    return subsystems;
}

/**
 * 递归获取树中所有 PC 端待编写页面节点（category === '3' 且 edit 为 false）
 */
async function getAllPageNodes() {
    const pages = [];

    async function collectPages(nodes) {
        for (const node of nodes) {
            // 子系统名称为“系统管理”时，其下方页面不处理
            if (node.category === '1' && node.name === '系统管理') {
                continue;
            }
            //PC 端待编写的页面
            if (node.category === '3' && !node.edit) {
                pages.push(node);
            }
            if (node.children && node.children.length > 0) {
                await collectPages(node.children);
            } else if (node.hasChildren && (node.category === '1' || node.category === '2')) {
                // 懒加载节点，手动加载子节点
                try {
                    const res = await request({
                        url: '/subsystem/tree',
                        method: 'get',
                        params: {
                            parentId: node.id,
                            nodeType: node.nodeType,
                            isLoadPage: true
                        }
                    });
                    const children = (res.data || []).map(child => transformNode(child));
                    if (children.length > 0) {
                        node.children = children;
                        await collectPages(children);
                    }
                } catch (e) {
                    console.warn('加载节点[' + node.name + ']子节点失败:', e);
                }
            }
        }
    }

    await collectPages(pageRecommendList.value);
    return pages;
}

/** 设计子系统页面：为每个子系统生成详情操作页面 */
async function batchAutoExecute_6() {
    if (batchExecRef.value) {
        batchExecRef.value.batchTaskStatus = 'running';
        batchExecRef.value.batchCurrentIndex = 0;
    }

    try {
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('开始获取所有子系统列表...', 'running');
        }

        const allSubsystems = await getAllSubsystemNodes();

        if (allSubsystems.length === 0) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('未找到任何子系统', 'error');
            }
            return;
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('共找到 ' + allSubsystems.length + ' 个子系统，开始依次设计页面', 'running');
        }

        for (let index = 0; index < allSubsystems.length; index++) {
            if (batchExecRef.value) {
                await batchExecRef.value.waitIfPaused();
                batchExecRef.value.batchCurrentIndex = index;
            }

            const subsystemItem = allSubsystems[index];

            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('处理子系统【' + subsystemItem.name + '】 - 开始设计页面', 'running');
            }
            await generateSubsystemPages(subsystemItem);

            await new Promise(resolve => setTimeout(resolve, 200));

            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('子系统【' + subsystemItem.name + '】 - 页面设计完成', 'success');
            }
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('设计子系统页面操作全部执行完成！', 'success');
            proxy.$modal.msgSuccess('批量执行完成');
        }
    } catch (error) {
        if (batchExecRef.value && error.message.includes('任务已终止')) return;

        const errMsg = error.message || '未知异常';
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('设计子系统页面执行失败：' + errMsg, 'error');
            batchExecRef.value.addOrUpdateDynamicContent('执行异常信息', errMsg, 'error');
        }
        throw error;
    }
}

/** 获取子系统对应的提示词ID（参考handleRecommendOp） */
function getSubsystemPromptId(subsystem) {
    if (subsystem.nodeValue === '数据分析') return '305149983517184000';
    if (subsystem.nodeValue === '用户端') return '305151470142099456';
    return '127';
}

/** 为单个子系统生成页面：获取提示词 → 调用AI → 解析结果 → 提交保存 */
async function generateSubsystemPages(subsystem) {
    try {
        const promptId = getSubsystemPromptId(subsystem);

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - 获取提示词', 'running');
        }

        const promptRes = await request({
            url: '/ai/prompt/detail',
            method: 'get',
            params: {
                id: promptId,
                nodeId: subsystem.id || '',
                moduleId: '',
            }
        });

        if (!promptRes.content) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - 获取提示词失败', 'error');
            }
            return;
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - 提示词获取成功', 'success');
            batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - 调用AI接口生成页面', 'running');
        }

        const resultText = await batchExecRef.value.chatgptMsg(promptRes.content);

        if (!resultText || resultText.trim() === '') {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - AI返回内容为空', 'error');
            }
            return;
        }

        const pageList = parseAiResult(resultText);

        if (!pageList || pageList.length === 0) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - 未解析到页面数据', 'warning');
            }
            return;
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - 解析到 ' + pageList.length + ' 个页面', 'success');
            batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - 正在提交页面...', 'running');
        }

        await request({
            url: '/subsystem/createPage',
            method: 'post',
            params: {
                nodeId: subsystem.id,
                type: 'sys'
            },
            data: pageList
        });

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - 页面提交成功', 'success');
            batchExecRef.value.addOrUpdateDynamicContent(subsystem.name + '页面', resultText, 'normal');
        }
    } catch (e) {
        console.error('generateSubsystemPages error:', e);
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - 设计页面失败: ' + e.message, 'error');
        }
    }
}

/** 批量编写代码页面 */
async function batchAutoExecute_7(pages, halfName) {
    if (batchExecRef.value) {
        batchExecRef.value.batchTaskStatus = 'running';
        batchExecRef.value.batchCurrentIndex = 0;
    }

    try {
        if (pages.length === 0) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('未找到任何页面', 'error');
            }
            return;
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('共处理 ' + pages.length + ' 个页面（' + halfName + '），开始依次编写代码', 'running');
        }

        for (let index = 0; index < pages.length; index++) {
            if (batchExecRef.value) {
                await batchExecRef.value.waitIfPaused();
                batchExecRef.value.batchCurrentIndex = index;
            }

            const pageItem = pages[index];

            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('处理页面【' + pageItem.name + '】 - 开始编写代码', 'running');
            }

            await generatePageCode(pageItem);

            // 执行正式编译发布
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('页面【' + pageItem.name + '】 - 开始正式编译发布', 'running');
            }
            try {
                // 获取页面完整数据以获取必要字段
                const pageRes = await getPageSource(pageItem.id);
                const pageData = pageRes.data;

                if (pageData) {
                    // 生成路由路径
                    const moduleName = pageData.modelTableName || pageData.pageCategory;
                    let routePath = `/dynamic/${moduleName}/${pageData.pageCode}`;
                    if (pageData.terminalType === 'mobile') {
                        routePath = `/mobile${routePath}`;
                    }

                    // 获取下一个版本号
                    const versionRes = await getNextVersion({
                        pageCode: pageData.pageCode,
                        terminalType: pageData.terminalType,
                        modelId: pageData.modelId
                    });

                    // 构建发布表单
                    const publishForm = {
                        pageCode: pageData.pageCode,
                        versionNum: versionRes.data,
                        modelId: pageData.modelId,
                        routePath: routePath,
                        pageCategory: pageData.pageCategory,
                        terminalType: pageData.terminalType
                    };

                    // 执行发布
                    await publishPageVersion(publishForm);

                    if (batchExecRef.value) {
                        batchExecRef.value.addExecuteStep('页面【' + pageItem.name + '】 - 正式编译发布成功', 'success');
                    }
                }
            } catch (publishError) {
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep('页面【' + pageItem.name + '】 - 正式编译发布失败: ' + publishError.message, 'warning');
                }
                console.warn('页面【' + pageItem.name + '】发布失败:', publishError);
            }

            await new Promise(resolve => setTimeout(resolve, 200));

            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('页面【' + pageItem.name + '】 - 代码编写完成', 'success');
            }
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('批量编写代码全部执行完成！（' + halfName + '）', 'success');
            proxy.$modal.msgSuccess('批量执行完成');
        }
    } catch (error) {
        if (batchExecRef.value && error.message.includes('任务已终止')) return;
        const errMsg = error.message || '未知异常';
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('批量编写代码执行失败：' + errMsg, 'error');
            batchExecRef.value.addOrUpdateDynamicContent('执行异常信息', errMsg, 'error');
        }
        throw error;
    }
}

/** 为单个页面编写代码：加载页面 → 获取提示词 → 调用AI → 清理代码 → 提交保存 */
async function generatePageCode(pageNode, pc = true) {
    try {
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('页面【' + pageNode.name + '】 - 加载页面数据', 'running');
        }

        // 1. 加载页面完整数据
        const res = await getPageSource(pageNode.id);
        const pageData = res.data;

        if (!pageData) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('页面【' + pageNode.name + '】 - 加载数据失败', 'error');
            }
            return;
        }

        // 2. 确定提示词ID（PC版129，移动端115）
        const promptId = pc ? '129' : '115';

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('页面【' + pageNode.name + '】 - 获取提示词', 'running');
        }

        const promptRes = await request({
            url: '/ai/prompt/detail',
            method: 'get',
            params: {
                id: promptId,
                nodeId: pageData.pageCategory || '',
                moduleId: pageData.modelId || '',
                templateId: pageData.id || '',
                columnId: '',
                dataId: ''
            }
        });

        const promptContent = promptRes.data || promptRes.content;

        if (!promptContent) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('页面【' + pageNode.name + '】 - 获取提示词失败', 'error');
            }
            return;
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('页面【' + pageNode.name + '】 - 提示词获取成功', 'success');
            batchExecRef.value.addExecuteStep('页面【' + pageNode.name + '】 - 调用AI接口编写代码', 'running');
        }

        // 3. 调用 minimax 接口生成页面代码
        const resultText = await callMinimaxApi(promptContent);

        if (!resultText || resultText.trim() === '') {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('页面【' + pageNode.name + '】 - AI返回内容为空', 'error');
            }
            return;
        }

        // 4. 清理代码（过滤 ```vue 等 markdown 标识）
        const cleanedCode = resultText.replace(/```vue\n?|```\n?/g, '').trim();

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('页面【' + pageNode.name + '】 - AI代码生成成功', 'success');
            batchExecRef.value.addExecuteStep('页面【' + pageNode.name + '】 - 保存代码', 'running');
        }

        // 5. 保存页面代码
        pageData.vueSource = cleanedCode;
        await savePageSource(pageData);

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('页面【' + pageNode.name + '】 - 代码保存成功', 'success');
            batchExecRef.value.addOrUpdateDynamicContent(pageNode.name + '代码', cleanedCode, 'normal');
        }
    } catch (e) {
        console.error('generatePageCode error:', e);
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('页面【' + pageNode.name + '】 - 编写代码失败: ' + e.message, 'error');
        }
    }
}

/** 调用 minimax 接口生成页面代码 */
async function callMinimaxApi(content) {
    if (batchExecRef.value) {
        batchExecRef.value.addExecuteStep('开始调用 minimax 接口', 'running');
    }

    const taskId = "task-minimax-" + Date.now() + "_" + Math.random().toString(36).substr(2, 8);

    try {
        const baseURL = import.meta.env.VITE_APP_BASE_API || '';
        const response = await fetch(baseURL + '/ai/chat/stream/minimax', {
            method: 'POST',
            headers: {
                'Authorization': 'Bearer ' + getToken(),
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                content: content,
                taskId: taskId
            })
        });

        if (!response.ok) {
            throw new Error(`HTTP error! status: ${response.status}`);
        }

        const cType = response.headers.get('content-type') || '';
        if (cType.includes('application/json')) {
            const errJson = await response.json().catch(() => ({}));
            throw new Error(errJson.msg || 'minimax接口调用失败');
        }

        const reader = response.body.getReader();
        const decoder = new TextDecoder();
        let buffer = '';
        let fullText = '';

        while (true) {
            const { value, done } = await reader.read();
            if (value) {
                buffer += decoder.decode(value, { stream: true });
            }

            let eventEndIdx;
            while ((eventEndIdx = buffer.indexOf('\n\n')) >= 0) {
                const eventBlock = buffer.slice(0, eventEndIdx);
                buffer = buffer.slice(eventEndIdx + 2);

                const dataParts = [];
                const lines = eventBlock.split('\n');
                for (const line of lines) {
                    const trimmed = line.replace(/\r$/, '');
                    if (trimmed.startsWith('data:')) {
                        dataParts.push(trimmed.slice(5));
                    }
                }
                const eventData = dataParts.join('\n');

                if (eventData === '[DONE]') {
                    if (batchExecRef.value) {
                        batchExecRef.value.addExecuteStep('minimax接口调用完成', 'success');
                    }
                    const cleanedText = fullText.replace(/```[\w]*\n?/g, '').trim();
                    return cleanedText;
                }

                if (eventData !== '') {
                    try {
                        const jsonObj = JSON.parse(eventData);
                        fullText += jsonObj.content || eventData;
                    } catch (e) {
                        try {
                            const decoded = decodeURIComponent(escape(atob(eventData)));
                            fullText += decoded.replace(/```/g, '');
                        } catch (e2) {
                            fullText += eventData;
                        }
                    }
                }
            }

            if (done) break;
        }

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('minimax接口调用完成', 'success');
        }
        const cleanedText = fullText.replace(/```[\w]*\n?/g, '').trim();
        return cleanedText;

    } catch (error) {
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep(`minimax接口调用失败: ${error.message}`, 'error');
            batchExecRef.value.addOrUpdateDynamicContent('接口错误信息', error.message, 'error');
        }
        console.error('minimax接口调用失败:', error);
        return '';
    }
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
    if (isConfigOnlyNode(row)) {
        proxy.$modal.msgWarning('请先在配置页生成页面后再编写代码');
        return;
    }
    router.push(getAppPath(`/ai/write/${row.id}`));
}

/** 仅配置、尚未生成页面的树节点（推荐写入后挂载） */
function isConfigOnlyNode(row) {
    const code = String(row.tableName || '');
    return code.startsWith('wp_cfg_') || code.startsWith('wb_cfg_');
}

/** 解析菜单中通用工作门户/工作台配置页 path */
function resolveConfigMenuPath(preferredFragments) {
    const routes = router.getRoutes() || [];
    for (const frag of preferredFragments) {
        const needle = String(frag).toLowerCase();
        const hit = routes.find(r => {
            const p = String(r.path || '').toLowerCase();
            // 避开角色工作门户等其它入口
            if (p.includes('/role')) {
                return false;
            }
            return p.includes(needle);
        });
        if (hit?.path) {
            return hit.path;
        }
    }
    return '';
}

/** 打开由配置生成的工作门户配置修改页 */
function goWorkPortalConfig(row) {
    const configId = row.workPortalConfigId;
    if (!configId) {
        proxy.$modal.msgWarning('未找到关联的工作门户配置');
        return;
    }
    const menuPath = resolveConfigMenuPath(['/lowcode/workportal', '/lowCode/workPortal', 'workportal'])
        || '/lowCode/workPortal';
    router.push({ path: getAppPath(menuPath), query: { configId: String(configId) } });
}

/** 打开由配置生成的工作台配置修改页 */
function goWorkbenchConfig(row) {
    const configId = row.workbenchConfigId;
    if (!configId) {
        proxy.$modal.msgWarning('未找到关联的工作台配置');
        return;
    }
    const menuPath = resolveConfigMenuPath(['/lowcode/workbench', '/lowCode/workbench', 'workbench'])
        || '/lowCode/workbench';
    router.push({ path: getAppPath(menuPath), query: { configId: String(configId) } });
}

async function handleDeletePage(row) {
    const pageName = row.name || row.tableName || '';
    try {
        const htmlContent = `
            <div style="font-size: 14px; color: #606266; line-height: 1.8;">
                <div style="margin-bottom: 12px; font-weight: bold; color: #303133;">请选择页面“${pageName}”的删除方式：</div>
                <div style="margin-bottom: 12px;">
                    <label style="cursor: pointer; display: flex; align-items: flex-start; gap: 8px;">
                        <input type="radio" name="delType" value="logical" checked style="margin-top: 4px;" />
                        <div>
                            <span style="font-weight: bold; color: #409eff;">逻辑删除</span>
                            <span style="font-size: 12px; color: #909399; display: block;">仅停用页面配置（状态置为停用），保留页面源码。</span>
                        </div>
                    </label>
                </div>
                <div>
                    <label style="cursor: pointer; display: flex; align-items: flex-start; gap: 8px;">
                        <input type="radio" name="delType" value="physical" style="margin-top: 4px;" />
                        <div>
                            <span style="font-weight: bold; color: #f56c6c;">物理删除</span>
                            <span style="font-size: 12px; color: #909399; display: block;">彻底删除页面配置及路由元数据（不可恢复）。</span>
                        </div>
                    </label>
                </div>
            </div>
        `;

        await ElMessageBox.confirm(htmlContent, '确认删除', {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            dangerouslyUseHTMLString: true,
            type: 'warning'
        });

        const checkedRadio = document.querySelector('input[name="delType"]:checked');
        const deleteType = checkedRadio ? checkedRadio.value : 'logical';
        const isPhysical = deleteType === 'physical';

        await delPageSourceByCode(row.tableName, isPhysical);
        proxy.$modal.msgSuccess("删除成功");
        // 刷新该页面的父节点（模块或根分类）
        refreshNode(row.parentId);
    } catch (e) {
        if (e !== 'cancel') {
            console.error("删除页面失败", e);
        }
    }
}


/** 批量导出Vue页面 */
async function handleBatchExportVue() {
    proxy.$modal.loading("正在获取所有页面源码...");
    try {
        // 1. 获取所有页面源码 (不分页，设置一个较大的 pageSize)
        const res = await listPageSource({
            pageNum: 1,
            pageSize: 10000
        });
        const list = res.rows || res.data?.records || res.data || [];
        
        // 2. 过滤出有页面代码 (vueSource) 的记录
        const pagesWithSource = list.filter(item => item.vueSource && item.vueSource.trim() !== '');
        
        if (pagesWithSource.length === 0) {
            proxy.$modal.closeLoading();
            proxy.$modal.msgWarning("暂无已编写代码的页面，无法导出");
            return;
        }
        
        proxy.$modal.closeLoading();
        proxy.$modal.loading(`正在压缩 ${pagesWithSource.length} 个页面...`);
        
        const zip = new JSZip();
        
        // 3. 将每个页面分类放入压缩包
        pagesWithSource.forEach(item => {
            const moduleName = item.modelTableName || item.pageCategory || 'default';
            const pageName = item.pageCode || item.pageName || 'template';
            const isMobile = item.terminalType === 'mobile';
            
            // 区分 PC 端 and 移动端路径
            const folderPath = isMobile ? `mobile/${moduleName}` : `pc/${moduleName}`;
            zip.folder(folderPath).file(`${pageName}.vue`, item.vueSource);
        });
        
        const blob = await zip.generateAsync({ type: 'blob' });
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = `batch_export_pages.zip`;
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        URL.revokeObjectURL(url);
        
        proxy.$modal.closeLoading();
        
        // 弹窗提示用户配置指南
        proxy.$modal.alert(
            `批量导出成功！共导出 ${pagesWithSource.length} 个页面。\n\n请解压该压缩包：\n1. 将 pc 目录下的文件夹直接放入前端项目的 huidiandian-ui/src/views/pc/dynamic/ 目录下。\n2. 将 mobile 目录下的文件夹直接放入前端项目的 huidiandian-ui/src/views/mobile/dynamic/ 目录下。\n\n放入对应目录后，系统会自动优先加载这些本地 Vue 页面文件，支持本地实时热重载开发调试！`,
            "批量导出成功与配置指南"
        );
    } catch (error) {
        proxy.$modal.closeLoading();
        console.error("批量生成压缩包失败:", error);
        proxy.$modal.msgError("批量导出失败，请重试");
    }
}

/** 导出页面清单为 Markdown */
async function exportPageListMarkdown() {
    proxy.$modal.loading("正在生成页面清单...");
    try {
        let mdContent = '| 文件中文名 | 文件物理名 | 页面层级 | 所属模块 | 功能需求说明 | 文件路径地址 | 文件访问网址 |\n';
        mdContent += '| --- | --- | --- | --- | --- | --- | --- |\n';

        const pagesData = [];

        async function collect(nodes, currentSubsystem, currentModule) {
            for (const node of nodes) {
                if (node.category === '1') {
                    // 子系统
                    let newSubsystem = node.name;
                    if (node.children && node.children.length > 0) {
                        await collect(node.children, newSubsystem, currentModule);
                    } else if (node.hasChildren) {
                        try {
                            const res = await request({
                                url: '/subsystem/tree',
                                method: 'get',
                                params: { parentId: node.id, nodeType: node.nodeType, isLoadPage: true }
                            });
                            const children = (res.data || []).map(child => transformNode(child));
                            await collect(children, newSubsystem, currentModule);
                        } catch (e) {}
                    }
                } else if (node.category === '2') {
                    // 模块
                    let newModule = node.name;
                    if (node.children && node.children.length > 0) {
                        await collect(node.children, currentSubsystem, newModule);
                    } else if (node.hasChildren) {
                        try {
                            const res = await request({
                                url: '/subsystem/tree',
                                method: 'get',
                                params: { parentId: node.id, nodeType: node.nodeType, isLoadPage: true }
                            });
                            const children = (res.data || []).map(child => transformNode(child));
                            await collect(children, currentSubsystem, newModule);
                        } catch (e) {}
                    }
                } else if (node.category === '3') {
                    // 页面
                    let belongModule = currentModule || currentSubsystem || '系统';
                    if (currentSubsystem === '工作门户') {
                        belongModule = '系统';
                    }
                    
                    try {
                        const pageRes = await getPageSource(node.id);
                        const pageData = pageRes.data;
                        if (pageData) {
                            // 过滤已删除/作废的页面：status='1'（停用） 或 页面名称以"（删除）"/"（作废）"结尾
                            const fileChineseName = (pageData.pageName || node.name || '').trim();
                            if (pageData.status !== '0') return;
                            if (fileChineseName.endsWith('（删除）') || fileChineseName.endsWith('（作废）')) return;
                            const filePhysicalName = pageData.pageCode + '.vue';
                            
                            let pageLevel = '系统';
                            if (currentModule) {
                                pageLevel = '模块';
                            } else if (currentSubsystem) {
                                pageLevel = '子系统';
                            }

                            const reqDesc = (pageData.requirementAnalysis || pageData.remark || '').replace(/\r?\n/g, '<br/>');
                            const moduleNameEng = pageData.modelTableName || pageData.pageCategory || 'default';
                            
                            const filePath = `\\huidiandian-ui\\src\\views\\pc\\dynamic\\${moduleNameEng}\\${filePhysicalName}`;
                            
                            const accessUrl = `http://localhost/dynamic/${moduleNameEng}/${pageData.pageCode}`;
                            
                            pagesData.push(`| ${fileChineseName} | ${filePhysicalName} | ${pageLevel} | ${belongModule} | ${reqDesc} | ${filePath} | ${accessUrl} |`);
                        }
                    } catch (e) {
                        console.warn('获取页面详情失败:', node.name, e);
                    }
                }
            }
        }
        
        await collect(pageRecommendList.value, null, null);

        mdContent += pagesData.join('\n');
        
        const blob = new Blob([mdContent], { type: 'text/markdown;charset=utf-8' });
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = `pageList.md`;
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        URL.revokeObjectURL(url);
        
        proxy.$modal.closeLoading();
        proxy.$modal.msgSuccess("导出页面清单成功");
    } catch (error) {
        proxy.$modal.closeLoading();
        console.error("导出页面清单失败:", error);
        proxy.$modal.msgError("导出页面清单失败，请重试");
    }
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

.batch-btn-group {
    margin-left: auto;
    display: flex;
    align-items: center;
    flex-shrink: 0;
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
