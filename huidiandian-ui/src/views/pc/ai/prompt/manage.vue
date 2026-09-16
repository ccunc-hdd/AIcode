<template>
    <div class="app-container">
        <el-row :gutter="20">
            <!-- 左侧：提示词列表 -->
            <el-col :span="7">
                <el-card shadow="never" class="column-card">
                    <template #header>
                        <div class="card-header">
                            <div class="header-left">
                                <span>提示词列表</span>
                                <el-radio-group v-if="!isMainApp" v-model="queryParams.promptMode" size="small" @change="handleModeChange"
                                    style="margin-left: 10px">
                                    <el-radio-button value="0">标准版</el-radio-button>
                                    <el-radio-button value="1">精简版</el-radio-button>
                                </el-radio-group>
                                <el-popover v-if="!isMainApp" placement="top-start" title="模式说明" :width="240" trigger="hover">
                                    <template #reference>
                                        <el-icon
                                            style="margin-left: 5px; color: #909399; cursor: pointer; vertical-align: middle;">
                                            <QuestionFilled />
                                        </el-icon>
                                    </template>
                                    <div style="font-size: 13px; line-height: 1.6;">
                                        <p><strong>精简版</strong>：精简了智能化和自动化的功能，生成结果更直接、轻量。</p>
                                        <p><strong>标准版</strong>：完整版提示词，拥有完整的智能化和自动化功能设计。</p>
                                    </div>
                                </el-popover>
                            </div>
                            <el-button type="primary" link icon="Plus" @click="handleAdd">新建</el-button>
                        </div>
                    </template>

                    <div class="list-filter">
                        <el-select v-model="queryParams.category" placeholder="全部类别" clearable
                            @change="handleQuery" style="width: 120px; margin-right: 8px">
                            <el-option v-for="dict in ai_prompt_category" :key="dict.value"
                                :label="dict.label" :value="dict.value" />
                        </el-select>
                        <el-input v-model="queryParams.title" placeholder="搜索提示词..." clearable prefix-icon="Search"
                            @input="handleQuery" style="flex: 1" />
                    </div>

                    <el-table v-loading="loading" :data="promptList" highlight-current-row ref="promptTableRef"
                        @current-change="handleCurrentChange" height="calc(100vh - 250px)">
                        <el-table-column label="标题" align="left" prop="title" :show-overflow-tooltip="true" />
                        <el-table-column label="操作" align="center" width="60">
                            <template #default="scope">
                                <el-button link type="danger" icon="Delete"
                                    @click.stop="handleDelete(scope.row)"></el-button>
                            </template>
                        </el-table-column>
                    </el-table>

                    <div class="pagination-container">
                        <el-pagination small layout="prev, pager, next" :total="total"
                            v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize"
                            @current-change="getList" />
                    </div>
                </el-card>
            </el-col>

            <!-- 中间：编辑表单 -->
            <el-col :span="11">
                <div class="middle-panel" :class="{ 'is-fullscreen': isMiddleFullscreen }">
                    <el-card shadow="never" class="column-card">
                        <template #header>
                            <div class="card-header">
                                <span>{{ form.id ? '编辑提示词' : '新增提示词' }}</span>
                                <div>
                                    <el-button type="primary" @click="submitForm">保存</el-button>
                                    <el-button @click="reset">重置</el-button>
                                    <el-button :icon="isMiddleFullscreen ? 'Close' : 'FullScreen'"
                                        @click="toggleMiddleFullscreen">
                                        {{ isMiddleFullscreen ? '退出全屏' : '全屏' }}
                                    </el-button>
                                </div>
                            </div>
                        </template>

                        <el-form ref="promptRef" :model="form" :rules="rules" label-width="80px">
                            <el-form-item label="标题" prop="title">
                                <el-input v-model="form.title" placeholder="请输入标题" />
                            </el-form-item>
                            <el-row>
                                <el-col :span="12">
                                    <el-form-item label="类别" prop="category">
                                        <el-select v-model="form.category" placeholder="请选择类别" style="width: 100%">
                                            <el-option v-for="dict in ai_prompt_category" :key="dict.value"
                                                :label="dict.label" :value="dict.value" />
                                        </el-select>
                                    </el-form-item>
                                </el-col>
                                <el-col :span="12">
                                    <el-form-item label="输出方式" prop="outputType">
                                        <el-radio-group v-model="form.outputType">
                                            <el-radio value="0">文本</el-radio>
                                            <el-radio value="1">链接</el-radio>
                                        </el-radio-group>
                                    </el-form-item>
                                </el-col>
                            </el-row>
                            <el-form-item label="功能描述" prop="description">
                                <el-input v-model="form.description" type="textarea" :rows="2" placeholder="请输入描述" />
                            </el-form-item>
                            <el-form-item label="提示词" prop="content">
                                <el-input v-model="form.content" type="textarea" :rows="12" placeholder="在此编写提示词内容..."
                                    ref="contentRef" />
                            </el-form-item>
                            <el-row>
                                <el-col :span="12">
                                    <el-form-item label="状态" prop="status">
                                        <el-radio-group v-model="form.status">
                                            <el-radio value="0">正常</el-radio>
                                            <el-radio value="1">停用</el-radio>
                                        </el-radio-group>
                                    </el-form-item>
                                </el-col>
                                <el-col :span="12">
                                    <el-form-item label="模式" prop="promptMode">
                                        <el-radio-group v-model="form.promptMode">
                                            <el-radio value="0">标准</el-radio>
                                            <el-radio value="1">精简</el-radio>
                                        </el-radio-group>
                                    </el-form-item>
                                </el-col>
                            </el-row>
                            <el-form-item label="备注" prop="remark">
                                <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
                            </el-form-item>
                        </el-form>
                    </el-card>
                </div>
            </el-col>

            <!-- 右侧：标识标签 -->
            <el-col :span="6">
                <el-card shadow="never" class="column-card">
                    <template #header>
                        <div class="card-header">
                            <span>标识标签库</span>
                        </div>
                    </template>

                    <div class="list-filter">
                        <el-select v-model="tagGroupKey" placeholder="全部分类" clearable
                            style="width: 120px; margin-right: 8px">
                            <el-option v-for="rule in TAG_GROUP_RULES" :key="rule.key"
                                :label="rule.label" :value="rule.key" />
                        </el-select>
                        <el-input v-model="tagFilter" placeholder="搜索标签..." clearable prefix-icon="Filter"
                            style="flex: 1" />
                    </div>

                    <div class="tag-container">
                        <div v-for="dict in filteredTags" :key="dict.value" class="tag-item"
                            @click="insertTag(dict.value)">
                            <el-tooltip :content="dict.remark || dict.label" placement="left">
                                <div class="tag-content">
                                    <div class="tag-label">{{ dict.label }}</div>
                                    <div class="tag-value">{{ dict.value }}</div>
                                </div>
                            </el-tooltip>
                        </div>
                        <el-empty v-if="filteredTags.length === 0" description="暂无匹配标签" />
                    </div>
                </el-card>
            </el-col>
        </el-row>
    </div>
</template>

<script setup name="Manage">
import { listPrompt, getPrompt, delPrompt, addPrompt, updatePrompt, syncFromMaster } from "@/api/ai/prompt";
import { ref, reactive, toRefs, onMounted, onUnmounted, computed, nextTick, getCurrentInstance } from "vue";

const { proxy } = getCurrentInstance();
const { ai_prompt_category, ai_prompt_tag } = proxy.useDict("ai_prompt_category", "ai_prompt_tag");

const promptList = ref([]);
const promptTableRef = ref(null);
const loading = ref(true);
const total = ref(0);
const tagFilter = ref("");
const tagGroupKey = ref("");
const isMiddleFullscreen = ref(false);

/** 切换中间编辑区全屏 */
function toggleMiddleFullscreen() {
    isMiddleFullscreen.value = !isMiddleFullscreen.value;
}

/** Esc 退出全屏 */
function handleFullscreenKeydown(e) {
    if (e.key === "Escape" && isMiddleFullscreen.value) {
        isMiddleFullscreen.value = false;
    }
}

/** 标签关键词分组规则（按占位符前缀匹配） */
const TAG_GROUP_RULES = [
    { key: 'web', label: '系统信息', match: (v) => v.startsWith('{web_') },
    { key: 'child_nodes', label: '子系统列表', match: (v) => v.startsWith('{child_nodes') },
    { key: 'target_node', label: '当前子系统', match: (v) => v.startsWith('{target_node') },
    { key: 'target_module', label: '当前模块', match: (v) => v.startsWith('{target_module') || v === '{module_comment}' },
    { key: 'target_template', label: '当前模板', match: (v) => v.startsWith('{target_template') },
    { key: 'target_column', label: '当前字段', match: (v) => v.startsWith('{target_column') },
    { key: 'target_data', label: '业务数据', match: (v) => v.startsWith('{target_data') },
    { key: 'data_service', label: '数据服务', match: (v) => v.includes('data_service') || v.includes('date_service') },
    { key: 'selected', label: '已选模块', match: (v) => v.startsWith('{selected_') },
    { key: 'system', label: '系统配置', match: (v) => ['{rules}', '{roles}', '{menus}', '{current_role_name}'].includes(v) },
    { key: 'thirdparty', label: '第三方', match: (v) => v.startsWith('{thirdparty') },
    { key: 'other', label: '其他', match: () => true }
];

const isMainApp = computed(() => !sessionStorage.getItem('App-Id'));


const data = reactive({
    form: {
        id: undefined,
        title: undefined,
        category: undefined,
        outputType: "0",
        description: undefined,
        content: undefined,
        status: "0",
        promptMode: "0",
        remark: undefined
    },

    queryParams: {
        pageNum: 1,
        pageSize: 20,
        title: undefined,
        category: undefined,
        promptMode: "0"
    },

    rules: {
        title: [{ required: true, message: "标题不能为空", trigger: "blur" }],
        content: [{ required: true, message: "内容不能为空", trigger: "blur" }]
    }
});

const { queryParams, form, rules } = toRefs(data);

/** 解析标签所属分类 */
function resolveTagGroupKey(value) {
    for (const rule of TAG_GROUP_RULES) {
        if (rule.key === 'other') continue;
        if (rule.match(value)) return rule.key;
    }
    return 'other';
}

/** 按分类 + 关键词过滤标签 */
const filteredTags = computed(() => {
    let list = ai_prompt_tag.value || [];
    if (tagGroupKey.value) {
        list = list.filter(item => resolveTagGroupKey(item.value) === tagGroupKey.value);
    }
    if (tagFilter.value) {
        const keyword = tagFilter.value;
        list = list.filter(item =>
            item.label.includes(keyword) || item.value.includes(keyword) || (item.remark || '').includes(keyword)
        );
    }
    return list;
});

/** 查询列表 */
function getList() {
    loading.value = true;
    listPrompt(queryParams.value).then(response => {
        promptList.value = response.rows;
        total.value = response.total;
        loading.value = false;
    });
}

/** 搜索 */
function handleQuery() {
    queryParams.value.pageNum = 1;
    getList();
}

/** 处理模式切换 */
function handleModeChange(val) {
    if (val === '0') {
        // 切换到标准版，强制同步主库数据
        proxy.$modal.loading("正在从主库同步提示词模板...");
        syncFromMaster().then(() => {
            proxy.$modal.closeLoading();
            proxy.$modal.msgSuccess("同步成功");
            handleQuery();
        }).catch(() => {
            proxy.$modal.closeLoading();
            handleQuery();
        });
    } else {
        // 精简版直接查询
        handleQuery();
    }
}

/** 重置表单 */
function reset() {
    form.value = {
        id: undefined,
        title: undefined,
        category: undefined,
        outputType: "0",
        description: undefined,
        content: undefined,
        status: "0",
        promptMode: queryParams.value.promptMode || "0",
        remark: undefined
    };

    proxy.resetForm("promptRef");
}

/** 新建 */
function handleAdd() {
    reset();
    if (proxy.$refs.promptTableRef) {
        proxy.$refs.promptTableRef.setCurrentRow(null);
    }
}

/** 选中行变化 */
function handleCurrentChange(val) {
    if (!val) return;
    getPrompt(val.id).then(response => {
        form.value = response.data;
    });
}

/** 提交表单 */
function submitForm() {
    proxy.$refs["promptRef"].validate(valid => {
        if (valid) {
            if (form.value.id != null) {
                updatePrompt(form.value).then(() => {
                    proxy.$modal.msgSuccess("修改成功");
                    getList();
                });
            } else {
                addPrompt(form.value).then(() => {
                    proxy.$modal.msgSuccess("新增成功");
                    getList();
                });
            }
        }
    });
}

/** 删除 */
function handleDelete(row) {
    proxy.$modal.confirm('确认删除 "' + row.title + '" 吗?').then(() => {
        return delPrompt(row.id);
    }).then(() => {
        getList();
        proxy.$modal.msgSuccess("删除成功");
        if (form.value.id === row.id) reset();
    });
}

/** 插入标记 */
function insertTag(tagValue) {
    const textarea = proxy.$refs.contentRef.$el.querySelector('textarea');
    if (!textarea) return;

    const startPos = textarea.selectionStart;
    const endPos = textarea.selectionEnd;
    const content = form.value.content || "";

    form.value.content = content.substring(0, startPos) + tagValue + content.substring(endPos);

    nextTick(() => {
        textarea.focus();
        const newPos = startPos + tagValue.length;
        textarea.setSelectionRange(newPos, newPos);
    });
}

onMounted(() => {
    getList();
    window.addEventListener("keydown", handleFullscreenKeydown);
});

onUnmounted(() => {
    window.removeEventListener("keydown", handleFullscreenKeydown);
});
</script>

<style scoped>
.app-container {
    height: calc(100vh - 84px);
    padding: 15px;
    background-color: #f5f7fa;
}

.middle-panel {
    height: 100%;
}

.middle-panel.is-fullscreen {
    position: fixed;
    inset: 0;
    z-index: 2000;
    padding: 15px;
    background-color: #f5f7fa;
}

.middle-panel.is-fullscreen .column-card {
    height: 100%;
}

.column-card {
    height: calc(100vh - 114px);
    display: flex;
    flex-direction: column;
}

:deep(.el-card__body) {
    flex: 1;
    overflow: hidden;
    display: flex;
    flex-direction: column;
    padding: 15px;
}

.card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    font-weight: bold;
}

.header-left {
    display: flex;
    align-items: center;
}

.list-filter {
    display: flex;
    align-items: center;
    margin-bottom: 10px;
}


.pagination-container {
    margin-top: 10px;
    display: flex;
    justify-content: center;
}

.tag-container {
    overflow-y: auto;
    padding-right: 5px;
}

.tag-item {
    padding: 10px;
    margin-bottom: 8px;
    border: 1px solid #e4e7ed;
    border-radius: 4px;
    cursor: pointer;
    transition: all 0.3s;
    background-color: #fff;
}

.tag-item:hover {
    border-color: #409eff;
    background-color: #ecf5ff;
}

.tag-content {
    display: flex;
    flex-direction: column;
}

.tag-label {
    font-size: 14px;
    color: #303133;
    font-weight: 500;
}

.tag-value {
    font-size: 12px;
    color: #909399;
    margin-top: 4px;
    font-family: monospace;
}

:deep(.el-form) {
    overflow-y: auto;
    padding-right: 10px;
}
</style>
