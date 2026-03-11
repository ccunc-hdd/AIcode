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
            <div v-if="activeMenu === 'recommendSubsystem'">
                <!-- 顶部搜索栏 -->
                <div class="content-search-bar">
                    <el-input v-model="subsystemKeyword" readonly placeholder="智能低代码平台" class="search-input" />
                    <a class="re-recommend-link" @click="handleReRecommend">请重新推荐子系统</a>
                </div>

                <!-- 推荐结果面板 -->
                <div class="recommend-panel">
                    <div class="panel-title">
                        相关子系统名称推荐
                        <el-button type="primary" link icon="Document" @click="handleGoToRequirementAnalysis"
                            style="float:right;margin-right: 10px;">需求分析</el-button>
                    </div>
                    <div class="panel-actions">
                        <el-button type="primary" @click="handleAddSubsystem()">添加</el-button>
                        <el-button type="primary" @click="handleConfirmSubmit">确认提交</el-button>
                    </div>

                    <!-- 树形展示列表 -->
                    <el-table :key="tableKey" id="dragTable" :data="subsystemList" v-loading="loading"
                        :row-key="row => row.id ? (row.nodeType + '_' + row.id) : ('new_' + row.tempId)"
                        default-expand-all class="ai-tree-table drag-table"
                        :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
                        header-row-class-name="table-header">
                        <el-table-column label="子系统和模块" prop="name" min-width="300">
                            <template #default="scope">
                                <div class="subsystem-row">
                                    <el-icon class="drag-handle" style="cursor: move;">
                                        <Rank />
                                    </el-icon>
                                    <el-input v-model="scope.row.name" size="small" placeholder="请输入名称" clearable />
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
                                </template>
                                <template v-else>
                                    <el-button link type="danger" icon="Close"
                                        @click.stop="handleRemoveNewRow(scope.row)">移除</el-button>
                                </template>
                            </template>
                        </el-table-column>
                    </el-table>

                    <div class="panel-actions">
                        <el-button type="primary" @click="handleConfirmSubmit">确认提交</el-button>
                    </div>
                </div>
            </div>

            <!-- 推荐模块 -->
            <div v-else-if="activeMenu === 'recommendModule'">
                <div class="content-search-bar">
                    <el-input v-model="moduleKeyword" placeholder="请输入系统关键词" class="search-input" clearable />
                    <a class="re-recommend-link" @click="handleReRecommendModule">请重新推荐模块</a>
                </div>
                <div class="recommend-panel">
                    <div class="panel-title">相关模块名称推荐</div>
                    <div class="panel-actions">
                        <el-button type="primary" @click="handleAddModule">添加</el-button>
                        <el-button type="primary" @click="handleConfirmSubmitModule">确认提交</el-button>
                    </div>
                    <el-table :data="moduleList" v-loading="moduleLoading" header-row-class-name="table-header">
                        <el-table-column label="模块名称" prop="name" min-width="300">
                            <template #default="scope">
                                <div class="subsystem-row">
                                    <el-icon class="expand-icon">
                                        <ArrowRight />
                                    </el-icon>
                                    <span class="row-name">{{ scope.row.name }}</span>
                                </div>
                            </template>
                        </el-table-column>
                        <el-table-column label="类别" prop="category" width="120" />
                        <el-table-column label="操作" width="200" align="left">
                            <template #default="scope">
                                <span class="status-added" v-if="scope.row.added">已添加</span>
                                <el-button v-if="scope.row.added" type="primary" size="small" class="analysis-btn"
                                    @click="handleModuleAnalysis(scope.row)">需求分析</el-button>
                            </template>
                        </el-table-column>
                    </el-table>
                </div>
            </div>

            <!-- 推荐字段 -->
            <div v-else-if="activeMenu === 'recommendField'">
                <div class="content-search-bar">
                    <el-input v-model="fieldKeyword" placeholder="请输入模块关键词" class="search-input" clearable />
                    <a class="re-recommend-link" @click="handleReRecommendField">请重新推荐字段</a>
                </div>
                <div class="recommend-panel">
                    <div class="panel-title">相关字段推荐</div>
                    <div class="panel-actions">
                        <el-button type="primary" @click="handleAddField">添加</el-button>
                        <el-button type="primary" @click="handleConfirmSubmitField">确认提交</el-button>
                    </div>
                    <el-table :data="fieldList" v-loading="fieldLoading" header-row-class-name="table-header">
                        <el-table-column label="字段名称" prop="name" min-width="200" />
                        <el-table-column label="字段类型" prop="fieldType" width="120" />
                        <el-table-column label="描述" prop="description" min-width="200" />
                        <el-table-column label="操作" width="200" align="left">
                            <template #default="scope">
                                <span class="status-added" v-if="scope.row.added">已添加</span>
                                <el-button v-if="scope.row.added" type="primary" size="small" class="analysis-btn"
                                    @click="handleFieldAnalysis(scope.row)">需求分析</el-button>
                            </template>
                        </el-table-column>
                    </el-table>
                </div>
            </div>

            <!-- 推荐页面 -->
            <div v-else-if="activeMenu === 'recommendPage'">
                <div class="content-search-bar">
                    <el-input v-model="pageKeyword" placeholder="请输入业务关键词" class="search-input" clearable />
                    <a class="re-recommend-link" @click="handleReRecommendPage">请重新推荐页面</a>
                </div>
                <div class="recommend-panel">
                    <div class="panel-title">相关页面推荐</div>
                    <div class="panel-actions">
                        <el-button type="primary" @click="handleAddPage">添加</el-button>
                        <el-button type="primary" @click="handleConfirmSubmitPage">确认提交</el-button>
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
                        <el-table-column label="类别" prop="category" width="120" />
                        <el-table-column label="操作" width="200" align="left">
                            <template #default="scope">
                                <span class="status-added" v-if="scope.row.added">已添加</span>
                                <el-button v-if="scope.row.added" type="primary" size="small" class="analysis-btn"
                                    @click="handlePageAnalysis(scope.row)">需求分析</el-button>
                            </template>
                        </el-table-column>
                    </el-table>
                </div>
            </div>

            <!-- 推荐规则 -->
            <div v-else-if="activeMenu === 'recommendRule'">
                <div class="recommend-panel">
                    <div class="panel-title">推荐规则配置</div>
                    <el-empty description="规则配置功能开发中..." />
                </div>
            </div>

            <!-- 推荐智能点 -->
            <div v-else-if="activeMenu === 'recommendAiPoint'">
                <div class="recommend-panel">
                    <div class="panel-title">推荐智能点配置</div>
                    <el-empty description="智能点配置功能开发中..." />
                </div>
            </div>
        </div>

        <!-- 新增子系统对话框 -->
        <el-dialog title="新增子系统" v-model="addSubsystemOpen" width="400px" append-to-body>
            <el-form ref="addSubsystemRef" :model="addSubsystemForm" label-width="80px">
                <el-form-item label="上级节点" v-if="addSubsystemForm.parentId !== 0">
                    <el-input v-model="addSubsystemForm.parentName" disabled />
                </el-form-item>
                <el-form-item label="名称" prop="nodeName"
                    :rules="[{ required: true, message: '名称不能为空', trigger: 'blur' }]">
                    <el-input v-model="addSubsystemForm.nodeName" placeholder="请输入名称" />
                </el-form-item>
                <el-form-item label="类型" prop="nodeType">
                    <el-radio-group v-model="addSubsystemForm.nodeType">
                        <el-radio value="1">子系统</el-radio>
                        <el-radio value="2">模块</el-radio>
                    </el-radio-group>
                </el-form-item>
            </el-form>
            <template #footer>
                <div class="dialog-footer">
                    <el-button type="primary" @click="submitAddSubsystem">确 定</el-button>
                    <el-button @click="addSubsystemOpen = false">取 消</el-button>
                </div>
            </template>
        </el-dialog>

        <!-- 通用 AI 推荐对话框 -->
        <el-dialog :title="aiDialog.title" v-model="aiDialog.open" width="600px" append-to-body>
            <el-form label-position="top">
                <el-form-item>
                    <template #label>
                        <div style="display:flex;align-items:center;justify-content:space-between;width:100%">
                            <span>提问内容</span>
                            <el-button link type="primary" :icon="CopyDocument"
                                @click="copyToClipboard(aiDialog.question)">复制</el-button>
                        </div>
                    </template>
                    <el-input v-model="aiDialog.question" type="textarea" :rows="8" placeholder="正在加载提问内容..."
                        readonly />
                </el-form-item>
                <el-form-item label="返回结果">
                    <el-input v-model="aiDialog.result" type="textarea" :rows="8" placeholder="等待推荐结果..." />
                </el-form-item>
            </el-form>
            <template #footer>
                <div class="dialog-footer">
                    <el-button type="primary" :loading="aiDialog.loading"
                        @click="handleExecuteRecommend">执行推荐</el-button>
                    <el-button type="success" :disabled="aiDialog.loading" @click="handleConfirmRecommend">确
                        定</el-button>
                    <el-button @click="aiDialog.open = false">取 消</el-button>
                </div>
            </template>
        </el-dialog>
    </div>
</template>

<script setup name="AiAssist">
import { ref, reactive, getCurrentInstance, onMounted, nextTick, watch } from 'vue';
import { useRouter } from 'vue-router';
import { User, Monitor, Document, ArrowUp, ArrowDown, ArrowRight, Plus, Delete, Rank, CopyDocument } from '@element-plus/icons-vue';
import { getConfigKey } from "@/api/system/config";
import { addCategoryTree, updateCategoryTree, delCategoryTree } from "@/api/system/categoryTree";
import { getToken } from "@/utils/auth";
import request from '@/utils/request';
import Sortable from 'sortablejs';

const { proxy } = getCurrentInstance();
const router = useRouter();

/** 表格重载 Key */
const tableKey = ref(0);
/** Sortable 实例引用 */
let sortableInstance = null;



/** 自定义指令：自动获取焦点 */
const vFocus = {
    mounted: (el) => el.querySelector('input').focus()
}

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

// ==================== 推荐子系统 ====================
const subsystemKeyword = ref('');
const loading = ref(false);
const subsystemList = ref([]);

/** 监听表格重载或数据变化，重新绑定拖拽 */
watch([tableKey, () => subsystemList.value], () => {
    rowDrop();
}, { immediate: false });

const addSubsystemOpen = ref(false);
const addSubsystemForm = reactive({
    parentId: 1,
    parentName: '',
    nodeName: '',
    nodeType: '1',
    category: 'module_type'
});

onMounted(() => {
    getSystemName();
    getSubsystemTree();
})

// ==================== 通用 AI 推荐对话框 ====================
const aiDialog = reactive({
    open: false,
    title: '',
    question: '',
    result: '',
    loading: false,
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
    aiDialog.question = '';
    aiDialog.result = '';
    aiDialog.loading = false;
    aiDialog.onConfirm = onConfirm;
    aiDialog.open = true;

    request({
        url: '/ai/prompt/detail',
        method: 'get',
        params: promptParams
    }).then(res => {
        aiDialog.question = res.content;
    }).catch(() => {
        proxy.$modal.msgError('获取提示词失败');
    });
}

/** 执行推荐逻辑（通用） */
async function handleExecuteRecommend() {
    if (!aiDialog.question) {
        proxy.$modal.msgWarning('提问内容不能为空');
        return;
    }

    aiDialog.result = '';
    aiDialog.loading = true;
    proxy.$modal.msgSuccess('正在执行推荐...');

    try {
        const response = await fetch(`${import.meta.env.VITE_APP_BASE_API}/ai/chat/stream`, {
            method: 'POST',
            headers: {
                'Authorization': 'Bearer ' + getToken(),
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({ content: aiDialog.question })
        });

        const contentType = response.headers.get('content-type') || '';
        if (contentType.includes('application/json')) {
            const errJson = await response.json().catch(() => ({}));
            proxy.$modal.msgError(errJson.msg || '推荐执行失败');
            return;
        }

        const reader = response.body.getReader();
        const decoder = new TextDecoder();
        let buffer = '';
        let fullText = '';

        try {
            while (true) {
                const { value, done } = await reader.read();

                if (value) {
                    const chunk = decoder.decode(value, { stream: true });
                    buffer += chunk;
                }

                // SSE 解析：按换行符拆分，循环处理 buffer 中所有完整的 data 行
                let lineBreakIdx;
                while ((lineBreakIdx = buffer.indexOf('\n')) >= 0) {
                    const line = buffer.slice(0, lineBreakIdx).trim();
                    buffer = buffer.slice(lineBreakIdx + 1);

                    if (line.startsWith('data:')) {
                        const content = line.slice(5).trim();
                        if (content === '[DONE]') {
                            proxy.$modal.msgSuccess('推荐已完成，请点击确定进行解析');
                            return;
                        }
                        if (content) {
                            fullText += content;
                            aiDialog.result = fullText;
                        }
                    }
                }

                if (done) {
                    // 处理收尾：处理最后可能残留在 buffer 中的消息（如果没有以换行符结尾）
                    if (buffer.startsWith('data:')) {
                        const content = buffer.slice(5).trim();
                        if (content && content !== '[DONE]') {
                            fullText += content;
                            aiDialog.result = fullText;
                        }
                    }
                    proxy.$modal.msgSuccess('推荐已完成，请点击确定进行解析');
                    break;
                }
            }
        } finally {
            reader.releaseLock();
        }
    } catch (err) {
        console.error('流式对话失败', err);
        proxy.$modal.msgError(err.message || '推荐执行失败');
    } finally {
        aiDialog.loading = false;
    }
}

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

/** 确认推荐结果，调用业务回调 */
function handleConfirmRecommend() {
    if (!aiDialog.result) {
        proxy.$modal.msgWarning('暂无推荐结果可确认');
        return;
    }
    if (typeof aiDialog.onConfirm === 'function') {
        aiDialog.onConfirm(aiDialog.result);
    }
    aiDialog.open = false;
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

/** 复制文本到剪贴板 */
async function copyToClipboard(text) {
    if (!text) {
        proxy.$modal.msgWarning('暂无内容可复制');
        return;
    }
    try {
        await navigator.clipboard.writeText(text);
        proxy.$modal.msgSuccess('复制成功');
    } catch (e) {
        proxy.$modal.msgError('复制失败，请手动选中内容');
    }
}

/** 获取系统名称 */
function getSystemName() {
    getConfigKey("sys.index.title").then(res => {
        if (res.msg) {
            subsystemKeyword.value = res.msg;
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

/**
 * 通用：从 AI 返回文本中解析名称列表
 * 支持 JSON {"name":"xxx"} 格式和普通文本行格式
 */
function parseNamesFromText(fullText) {
    const names = [];
    const jsonNameRegex = /"name"\s*:\s*"([^"]+)"/g;
    let match;
    while ((match = jsonNameRegex.exec(fullText)) !== null) {
        names.push(match[1]);
    }
    if (names.length === 0) {
        fullText.split('\n').forEach(line => {
            const name = line.replace(/^\d+[\.、\s]*/, '').trim();
            if (name && name.length > 0 && name.length < 50 && !name.includes('"') && !name.includes('{') && !name.includes('[')) {
                names.push(name);
            }
        });
    }
    return names;
}

/** 开启行编辑 (已废弃，改为直接显示输入框) */
function handleEdit(row) {
    // row.editing = true;
}

/** 提交行编辑 (已废弃，改为批量提交) */
function submitEdit(row) {
    // ...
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
        path: '/lowCode/subsystem',
        query: { id: row.id }
    });
}

// ==================== 推荐模块 ====================
const moduleKeyword = ref('');
const moduleLoading = ref(false);
const moduleList = ref([]);

function handleReRecommendModule() {
    proxy.$modal.msgSuccess('已重新推荐模块');
}

function handleAddModule() {
    proxy.$modal.msgSuccess('请在左侧添加模块');
}

function handleConfirmSubmitModule() {
    proxy.$modal.msgSuccess('模块提交成功');
}

function handleModuleAnalysis(row) {
    proxy.$modal.msgSuccess(`正在进行"${row.name}"的需求分析...`);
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

/* ===== 顶部搜索栏 ===== */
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
    text-decoration: none;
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

:deep(.panel-actions .el-button--primary) {
    background: linear-gradient(90deg, #3a7bd5 0%, #5b9ef7 100%);
    border: none;
    border-radius: 8px;
    box-shadow: 0 3px 10px rgba(58, 123, 213, 0.25);
    font-weight: 500;
    padding: 8px 20px;
    transition: all 0.2s ease;
}

:deep(.panel-actions .el-button--primary:hover) {
    background: linear-gradient(90deg, #2665c5 0%, #3a7bd5 100%);
    box-shadow: 0 5px 16px rgba(58, 123, 213, 0.38);
    transform: translateY(-1px);
}

/* ===== 树形表格深度定制 ===== */
:deep(.ai-tree-table .el-table__placeholder) {
    width: 24px;
}

:deep(.ai-tree-table .el-table__expand-icon) {
    color: #3a7bd5 !important;
    font-size: 14px;
    transition: transform 0.3s;
    margin-right: 4px;
}

:deep(.ai-tree-table .el-table__expand-icon--expanded) {
    transform: rotate(90deg);
}

:deep(.ai-tree-table .el-table__indent) {
    padding-left: 12px !important;
}

/* ===== 表格行样式 ===== */
.subsystem-row {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    width: auto;
}

.row-name {
    font-size: 13.5px;
    color: #2c3e6b;
    font-weight: 500;
    padding: 4px 8px;
    border-radius: 4px;
    transition: all 0.2s;
    cursor: pointer;
    display: block;
    width: fit-content;
}

.subsystem-row:hover .row-name {
    background: rgba(58, 123, 213, 0.08);
    color: #3a7bd5;
}

.status-added {
    display: inline-block;
    font-size: 11.5px;
    color: #52b969;
    background: #edf9f1;
    border: 1px solid #b8eac5;
    border-radius: 4px;
    padding: 1px 7px;
    margin-right: 8px;
    font-weight: 500;
}

.analysis-btn {
    font-size: 12px !important;
    padding: 3px 10px !important;
    height: 24px !important;
    border-radius: 5px !important;
    background: linear-gradient(90deg, #3a7bd5, #5b9ef7) !important;
    border: none !important;
    font-weight: 500 !important;
    letter-spacing: 0.5px;
    transition: all 0.18s ease !important;
}

.analysis-btn:hover {
    background: linear-gradient(90deg, #2665c5, #3a7bd5) !important;
    box-shadow: 0 3px 10px rgba(58, 123, 213, 0.35) !important;
    transform: translateY(-1px) !important;
}

/* ===== 表头与表格 ===== */
:deep(.ai-tree-table .table-header th) {
    background: linear-gradient(90deg, #f2f6ff 0%, #f7faff 100%) !important;
    color: #4a5a80 !important;
    font-weight: 700 !important;
    font-size: 12.5px !important;
    border-bottom: 2px solid #e4ecfb !important;
    letter-spacing: 0.3px;
    height: 44px;
    padding: 0 !important;
}

:deep(.ai-tree-table .el-table__row) {
    transition: background 0.15s;
}

:deep(.ai-tree-table .el-table__row:hover > td) {
    background: #f5fafe !important;
}

:deep(.ai-tree-table .el-table__row td) {
    border-bottom: 1px solid #f2f5fc !important;
    padding: 12px 0 !important;
}

:deep(.ai-tree-table.el-table) {
    border: none !important;
    background-color: transparent !important;
}

:deep(.ai-tree-table .el-table__empty-block) {
    background: #fafcff;
    padding: 40px 0;
}
</style>
