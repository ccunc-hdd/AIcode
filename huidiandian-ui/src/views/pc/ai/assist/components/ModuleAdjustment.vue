<template>
    <div class="adjustment-container">
        <!-- 顶部搜索/操作栏 (保持截图风格) -->
        <div class="adjustment-header">
            <el-input readonly v-model="subsystemName" placeholder="子系统名称" class="search-input" />
            <a v-if="!isSystemManagement" class="re-recommend-link" @click="handleReRecommend">请重新推荐模块</a>
        </div>

        <!-- 核心推荐面板 (统一风格) -->
        <div class="recommend-panel">
            <div class="panel-title">
                <span>相关模块推荐</span>
            </div>

            <!-- 操作区 -->
            <div class="panel-actions">
                <el-button plain size="small" @click="$emit('back')" class="back-btn">
                    <el-icon class="mr4">
                        <Back />
                    </el-icon>
                </el-button>
                <el-button type="primary" size="small" class="add-btn" @click="handleAddModule">
                    添加
                </el-button>
                <el-button type="success" plain size="small" @click="handleSubsystemRequirementAnalysis">
                    <el-icon class="mr4">
                        <Opportunity />
                    </el-icon>
                    需求分析
                </el-button>
            </div>

            <!-- 列表区 -->
            <div class="module-list">
                <div class="list-header">
                    <span class="col-name">模块名称</span>
                    <span class="col-op">操作</span>
                </div>

                <div v-for="(module, index) in localModules" :key="index" class="module-item">
                    <div class="input-wrapper">
                        <el-input v-model="module.name" placeholder="请输入模块名称" />
                    </div>
                    <div class="op-wrapper">
                        <template v-if="module.added">
                            <el-button size="small" type="primary" class="analysis-btn" @click="handleEditModule(module)">需求分析</el-button>
                            <span class="added-text">已添加</span>
                        </template>
                        <template v-else>
                            <el-button v-if="!module.id" size="small" type="danger" @click="handleDelete(index)">删除</el-button>
                        </template>
                    </div>
                </div>
            </div>
        </div>

        <!-- 底部提交 (统一样式) -->
        <div class="bottom-actions">
            <el-button type="primary" size="small" class="submit-btn" :loading="submitLoading" @click="handleConfirmSubmit">
                确认提交
            </el-button>
        </div>
    </div>
</template>

<script setup>
import { ref, watch, inject, getCurrentInstance, computed } from 'vue';
import { useRouter } from 'vue-router';
import { Back, Opportunity } from '@element-plus/icons-vue';
import { getAppPath } from '@/utils/huidiandian';
import request from '@/utils/request';

const { proxy } = getCurrentInstance();
const router = useRouter();
const openAiDialog = inject('openAiDialog');
const submitLoading = ref(false);

const props = defineProps({
    subsystem: {
        type: Object,
        default: () => ({})
    }
});

const emit = defineEmits(['re-recommend', 'confirm', 'back']);

const subsystemName = ref(props.subsystem.name || '');
const localModules = ref([]);

// 子系统名称为“系统管理”时不展示推荐模块
const isSystemManagement = computed(() => props.subsystem.name === '系统管理');

// 初始化本地列表
watch(() => props.subsystem, (newVal) => {
    if (newVal && newVal.children) {
        localModules.value = newVal.children.map(m => ({
            ...m,
            added: true // 默认都是已有的
        }));
        subsystemName.value = newVal.name;
    }
}, { immediate: true });

function handleAddModule() {
    localModules.value.push({
        name: '',
        categoryId: props.subsystem.id, // 绑定当前子系统 ID
        orderNum: localModules.value.length + 1,
        added: false
    });
}

function handleDelete(index) {
    localModules.value.splice(index, 1);
}

/** 需求分析 - 链接到模型修改页 */
function handleEditModule(module) {
    if (!module.name || !module.name.trim()) {
        proxy.$modal.msgWarning('请先输入模块名称');
        return;
    }
    const path = module.id ? `/lowCode/model/edit/${module.id}` : '/lowCode/model/edit';
    const query = module.id ? {} : { moduleName: module.name.trim(), tableComment: module.name.trim() };
    router.push({ path: getAppPath(path), query });
}

/** 已有模块需求分析 */
function handleSubsystemRequirementAnalysis() {
    if (!openAiDialog) {
        proxy.$modal.msgWarning("AI 对话框加载失败");
        return;
    }
    const promptId = "315334873248305152";
    const nodeId = props.subsystem.id || '';

    openAiDialog('已有模块需求分析', {
        id: promptId,
        nodeId: nodeId,
        moduleId: '',
        templateId: '',
        columnId: '',
        dataServiceId: '',
        selectedModelIds: '',
        dataId: ''
    }, (resultText) => {
        try {
            const jsonMatch = resultText.match(/\[[\s\S]*\]/);
            if (!jsonMatch) {
                proxy.$modal.msgWarning('未能解析出需求分析结果，请确保返回格式正确');
                return;
            }

            const parsed = JSON.parse(jsonMatch[0]);
            if (!Array.isArray(parsed) || parsed.length === 0) {
                proxy.$modal.msgWarning('分析结果为空');
                return;
            }

            let updateCount = 0;
            parsed.forEach(item => {
                const name = item.name;
                const content = item.content;
                if (name && content) {
                    const targetModule = localModules.value.find(m => m.name && m.name.trim() === name.trim());
                    if (targetModule) {
                        targetModule.tableComment = content.trim();
                        updateCount++;
                    }
                }
            });

            if (updateCount > 0) {
                proxy.$modal.msgSuccess(`已成功为 ${updateCount} 个已有模块补充了需求分析描述`);
            } else {
                proxy.$modal.msgInfo('未匹配到相对应的已有模块');
            }
        } catch (e) {
            console.error('解析模块需求分析失败', e);
            proxy.$modal.msgError('需求分析解析失败');
        }
    });
}

/** 重新推荐模块 */
function handleReRecommend() {
    const promptId = "150";
    const nodeId = props.subsystem.id || '';

    openAiDialog('重新推荐业务模块', { id: promptId, nodeId: nodeId }, (resultText) => {
        try {
            // 解析 AI 返回的 JSON 列表
            const jsonMatch = resultText.match(/\[[\s\S]*\]/);
            if (!jsonMatch) {
                proxy.$modal.msgWarning('未能解析出模块列表，请确保返回格式正确');
                return;
            }

            const parsed = JSON.parse(jsonMatch[0]);
            if (!Array.isArray(parsed) || parsed.length === 0) {
                proxy.$modal.msgWarning('推荐结果为空');
                return;
            }

            // 将推荐的模块批量添加到当前列表
            let addCount = 0;
            parsed.forEach(item => {
                const name = typeof item === 'string' ? item : item.name;
                const content = typeof item === 'string' ? '' : item.content;
                // 去重逻辑：名称不为空且当前列表不存在同名模块（忽略首尾空格）
                if (name && !localModules.value.some(m => m.name.trim() === name.trim())) {
                    localModules.value.push({
                        name: name.trim(),
                        tableComment: content ? content.trim() : '',
                        categoryId: props.subsystem.id, // 绑定当前子系统 ID
                        orderNum: localModules.value.length + 1,
                        added: false // AI 新推荐的属于“待添加”状态
                    });
                    addCount++;
                }
            });

            if (addCount > 0) {
                proxy.$modal.msgSuccess(`成功同步 ${addCount} 个 AI 建议模块`);
            } else {
                proxy.$modal.msgInfo('所有推荐模块已在当前列表中');
            }
        } catch (e) {
            console.error('解析方案模块失败', e);
            proxy.$modal.msgError('内容解析失败');
        }
    });
}
/** 批量保存模块（模型）调整 */
function handleConfirmSubmit() {
    if (!localModules.value || localModules.value.length === 0) {
        proxy.$modal.msgWarning('当前没有可提交的模块');
        return;
    }

    // 校验：所有模块名称不能为空
    const hasEmpty = localModules.value.some(m => !m.name || !m.name.trim());
    if (hasEmpty) {
        proxy.$modal.msgError('模块名称不能为空');
        return;
    }

    submitLoading.value = true;

    // 构造提交数据 (对应低代码 SysLcModelTable 实体)
    const subsystemId = props.subsystem.id;
    const submitData = localModules.value.map((m, idx) => ({
        id: m.id || null,
        moduleName: m.name.trim(),
        tableName: m.tableName,
        tableComment: m.tableComment || null,
        categoryId: m.categoryId || subsystemId,
        orderNum: m.orderNum || (idx + 1)
    }));
    request({
        url: '/api/lc/model/table/batchUpdate',
        method: 'post',
        data: submitData
    }).then(() => {
        proxy.$modal.msgSuccess('模块调整保存成功');
        emit('confirm'); // 通知父组件刷新列表
    }).catch(err => {
        console.error('批量保存模块失败:', err);
        proxy.$modal.msgError('操作失败，请确保后端服务正常');
    }).finally(() => {
        submitLoading.value = false;
    });
}
</script>

<style scoped>
.adjustment-container {
    background: #fff;
    min-height: 400px;
}

/* ===== 顶部搜索栏 ===== */
.adjustment-header {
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

/* ===== 推荐面板 (统一风格) ===== */
.recommend-panel {
    background: #fff;
    border-radius: 12px;
    border: 1px solid #e4ecfb;
    padding: 0;
    overflow: hidden;
    box-shadow: 0 4px 20px rgba(58, 123, 213, 0.08);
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
    padding: 10px 20px;
    border-bottom: 1px solid #f2f5fc;
    display: flex;
    gap: 12px;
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

.module-list {
    padding: 10px 20px;
}

.list-header {
    display: flex;
    padding: 10px 0;
    font-weight: bold;
    color: #4a5a80;
    font-size: 14px;
    border-bottom: 1px solid #f2f5fc;
}

.col-name {
    flex: 1;
}

.col-op {
    width: 180px;
    text-align: center;
}

.module-item {
    display: flex;
    align-items: center;
    padding: 14px 0;
    gap: 16px;
    border-bottom: 1px solid #f2f5fc;
}

.module-item:last-child {
    border-bottom: none;
}

.input-wrapper {
    flex: 1;
}

.op-wrapper {
    width: 180px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
}

.added-text {
    color: #3a7bd5;
    background: #f0f7ff;
    border: 1px solid #c6e2ff;
    padding: 2px 12px;
    border-radius: 4px;
    font-size: 12px;
}

.bottom-actions {
    display: flex;
    justify-content: center;
    margin-top: 30px;
    padding-bottom: 30px;
}

.submit-btn {
    padding: 0 24px !important;
    height: 32px !important;
    font-size: 13px !important;
    background: linear-gradient(90deg, #1890ff 0%, #3a7bd5 100%) !important;
    border: none !important;
    border-radius: 6px !important;
    box-shadow: 0 4px 12px rgba(24, 144, 255, 0.3) !important;
    transition: all 0.3s ease !important;
}

.submit-btn:hover {
    box-shadow: 0 6px 18px rgba(24, 144, 255, 0.45) !important;
    transform: translateY(-1px);
}
</style>
