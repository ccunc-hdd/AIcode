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
            <!-- 推荐子系统 (逻辑已迁移至组件内部) -->
            <RecommendSubsystem 
                v-if="activeMenu === 'recommendSubsystem'" 
                :key="refreshKeys.recommendSubsystem"
                ref="recommendSubsystemRef"
                :subsystem-keyword="systemName"
                v-model="subsystemList"
                @re-recommend-page="getSubsystemTree"
            />

            <!-- 推荐模块 -->
            <RecommendModule 
                v-else-if="activeMenu === 'recommendModule'" 
                :key="refreshKeys.recommendModule"
                :module-keyword="systemName"
                :subsystem-list="subsystemList" 
                :module-loading="moduleLoading" 
                @adjust-module="handleAdjustModule" 
            />

            <!-- 推荐字段 -->
            <RecommendField 
                v-else-if="activeMenu === 'recommendField'" 
                :key="refreshKeys.recommendField"
                v-model:field-keyword="fieldKeyword"
                :module-keyword="systemName" 
                :subsystem-list="subsystemList" 
                :field-loading="fieldLoading"
            />

            <!-- 推荐页面 -->
            <RecommendPage 
                v-else-if="activeMenu === 'recommendPage'" 
                :key="refreshKeys.recommendPage"
                :system-name="systemName"
                :page-recommend-list="pageRecommendList" 
                :page-loading="pageLoading"
            />

            <!-- 推荐规则 -->
            <RecommendRule v-else-if="activeMenu === 'recommendRule'" :key="refreshKeys.recommendRule" />

            <!-- 推荐智能点 -->
            <RecommendAiPoint v-else-if="activeMenu === 'recommendAiPoint'" :key="refreshKeys.recommendAiPoint" />
        </div>



        <!-- 通用 AI 推荐对话框 -->
        <AiRecommendDialog v-model="aiDialog.open" :title="aiDialog.title" :prompt-params="aiDialog.promptParams"
            :show-result="aiDialog.showResult" :alert-config="aiDialog.alertConfig"
            @confirm="aiDialog.onConfirm" />
    </div>
</template>

<script setup name="Assist">
import { ref, reactive, getCurrentInstance, onMounted, provide } from 'vue';
import { useRouter } from 'vue-router';
import { User, Monitor, Document, ArrowUp, ArrowDown } from '@element-plus/icons-vue';
import { getConfigKey } from "@/api/system/config";
import request from '@/utils/request';

// 引入抽离的子组件
import RecommendSubsystem from './components/RecommendSubsystem.vue';
import RecommendModule from './components/RecommendModule.vue';
import RecommendField from './components/RecommendField.vue';
import RecommendPage from './components/RecommendPage.vue';
import RecommendRule from './components/RecommendRule.vue';
import RecommendAiPoint from './components/RecommendAiPoint.vue';

const { proxy } = getCurrentInstance();
const router = useRouter();

const recommendSubsystemRef = ref(null);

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
    activeGroup.value = activeGroup.value === group ? '' : group;
}

/** 点击菜单项 */
function handleMenuClick(key) {
    if (activeMenu.value === key) {
        refreshKeys[key]++;
    } else {
        activeMenu.value = key;
    }
}

/** 强制刷新的 key 映射 */
const refreshKeys = reactive({
    recommendSubsystem: 0,
    recommendModule: 0,
    recommendField: 0,
    recommendPage: 0,
    recommendRule: 0,
    recommendAiPoint: 0
});

// ==================== 全局状态 ====================
const systemName = ref('');
const subsystemList = ref([]); // 此数据由 RecommendSubsystem 同步并共享给模块/字段 Tab

onMounted(() => {
    getSystemName();
    getSubsystemTree();
})

// ==================== 通用 AI 推荐对话框 ====================
const aiDialog = reactive({
    open: false,
    title: '',
    promptParams: {},
    showResult: true,
    alertConfig: null,
    onConfirm: null
});

function openAiDialog(title, promptParams, onConfirm, config = {}) {
    aiDialog.title = title;
    aiDialog.promptParams = promptParams;
    aiDialog.onConfirm = onConfirm;
    aiDialog.showResult = config.showResult !== false;
    aiDialog.alertConfig = config.alertConfig || null;
    aiDialog.open = true;
}

provide('openAiDialog', openAiDialog);

/** 获取系统名称 */
function getSystemName() {
    getConfigKey("sys.index.title").then(res => {
        if (res.msg) {
            systemName.value = res.msg;
        }
    })
}

/** 获取子系统树 (全局共享数据) */
async function getSubsystemTree() {
    moduleLoading.value = true;
    try {
        const res = await request({
            url: '/subsystem/tree',
            method: 'get',
            params: { categoryType: 'module_type' }
        });
        const data = (res.data || []).filter(item => item.nodeValue !== 'work_portal' && item.value !== 'work_portal');
        const mapLabelToName = (nodes) => {
            nodes.forEach(node => {
                if (node.label && !node.name) {
                    node.name = node.label;
                }
                if (node.children && node.children.length > 0) {
                    mapLabelToName(node.children);
                }
            });
        };
        mapLabelToName(data);
        subsystemList.value = data;
    } finally {
        moduleLoading.value = false;
    }
}

// ==================== 各 Tab 回调处理 ====================

const moduleLoading = ref(false);
const fieldKeyword = ref('');
const fieldLoading = ref(false);
const pageLoading = ref(false);
const pageRecommendList = ref([]);

function handleAdjustModule() {
    // 模块调整后的回调，通知子组件刷新列表
    getSubsystemTree();
}
</script>

<style scoped>
/* ===== 容器布局 ===== */
.ai-assist-container {
    display: flex;
    height: calc(100vh - 84px);
    background: linear-gradient(135deg, #f8faff 0%, #f0f4ff 100%);
    font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Microsoft YaHei', sans-serif;
    overflow: hidden;
}

/* ===== 左侧菜单 ===== */
.ai-left-menu {
    width: 240px;
    min-width: 240px;
    background: #ffffff;
    border-right: 1px solid #e4ecfb;
    overflow-y: auto;
    flex-shrink: 0;
    box-shadow: 4px 0 15px rgba(58, 123, 213, 0.04);
    z-index: 10;
    display: flex;
    flex-direction: column;
}

.ai-left-menu::-webkit-scrollbar {
    width: 4px;
}

.ai-left-menu::-webkit-scrollbar-thumb {
    background: #e1e8f5;
    border-radius: 2px;
}

.menu-group {
    border-bottom: 1px solid #f2f6ff;
}

.menu-group-header {
    display: flex;
    align-items: center;
    padding: 16px 20px;
    cursor: pointer;
    font-size: 14px;
    font-weight: 700;
    color: #2c3e6b;
    background: #fff;
    transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
    user-select: none;
    letter-spacing: 0.4px;
}

.menu-group-header:hover {
    background: #f5f8ff;
    color: #3a7bd5;
}

.menu-group-header.active {
    background: linear-gradient(90deg, #3a7bd5 0%, #5b9ef7 100%);
    color: #fff;
    box-shadow: 0 4px 12px rgba(58, 123, 213, 0.2);
}

.menu-icon {
    margin-right: 10px;
    font-size: 16px;
    opacity: 0.9;
}

.arrow-icon {
    margin-left: auto;
    font-size: 12px;
    transition: transform 0.3s ease;
}

.menu-group-items {
    background: #fafcff;
    padding: 4px 0;
}

.menu-item {
    padding: 10px 20px 10px 42px;
    font-size: 13px;
    color: #5a6a8a;
    cursor: pointer;
    transition: all 0.2s ease;
    border-left: 4px solid transparent;
    position: relative;
    margin: 2px 0;
}

.menu-item::before {
    content: '';
    position: absolute;
    left: 26px;
    top: 50%;
    transform: translateY(-50%);
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: #d4e0f1;
    transition: all 0.2s;
}

.menu-item:hover {
    background: #edf3ff;
    color: #3a7bd5;
    padding-left: 46px;
}

.menu-item:hover::before {
    background: #3a7bd5;
    transform: translateY(-50%) scale(1.2);
}

.menu-item.active {
    background: linear-gradient(90deg, #e8f0fe 0%, #f4f8ff 100%);
    color: #316cc3;
    border-left-color: #3a7bd5;
    font-weight: 600;
    padding-left: 46px;
}

.menu-item.active::before {
    background: #3a7bd5;
    box-shadow: 0 0 0 4px rgba(58, 123, 213, 0.12);
}

/* ===== 右侧内容区 ===== */
.ai-right-content {
    flex: 1;
    padding: 20px 30px 30px;
    overflow-y: auto;
    background: transparent;
    scroll-behavior: smooth;
}

.ai-right-content::-webkit-scrollbar {
    width: 6px;
}

.ai-right-content::-webkit-scrollbar-track {
    background: transparent;
}

.ai-right-content::-webkit-scrollbar-thumb {
    background: #dce6f7;
    border-radius: 3px;
}

.ai-right-content::-webkit-scrollbar-thumb:hover {
    background: #c5d7f7;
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


</style>
