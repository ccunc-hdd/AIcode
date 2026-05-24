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

                    <el-input v-model="queryParams.title" placeholder="搜索提示词..." clearable prefix-icon="Search"
                        @input="handleQuery" style="margin-bottom: 10px" />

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
                <el-card shadow="never" class="column-card">
                    <template #header>
                        <div class="card-header">
                            <span>{{ form.id ? '编辑提示词' : '新增提示词' }}</span>
                            <div>
                                <el-button type="primary" @click="submitForm">保存</el-button>
                                <el-button @click="reset">重置</el-button>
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
            </el-col>

            <!-- 右侧：标识标签 -->
            <el-col :span="6">
                <el-card shadow="never" class="column-card">
                    <template #header>
                        <div class="card-header">
                            <span>标识标签库</span>
                        </div>
                    </template>

                    <el-input v-model="tagFilter" placeholder="搜索标签..." clearable prefix-icon="Filter"
                        style="margin-bottom: 10px" />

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
import { ref, reactive, toRefs, onMounted, computed, nextTick, getCurrentInstance } from "vue";

const { proxy } = getCurrentInstance();
const { ai_prompt_category, ai_prompt_tag } = proxy.useDict("ai_prompt_category", "ai_prompt_tag");

const promptList = ref([]);
const promptTableRef = ref(null);
const loading = ref(true);
const total = ref(0);
const tagFilter = ref("");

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
        promptMode: "0"
    },

    rules: {
        title: [{ required: true, message: "标题不能为空", trigger: "blur" }],
        content: [{ required: true, message: "内容不能为空", trigger: "blur" }]
    }
});

const { queryParams, form, rules } = toRefs(data);

/** 过滤标识标签 */
const filteredTags = computed(() => {
    if (!tagFilter.value) return ai_prompt_tag.value || [];
    return (ai_prompt_tag.value || []).filter(item =>
        item.label.includes(tagFilter.value) || item.value.includes(tagFilter.value)
    );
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
});
</script>

<style scoped>
.app-container {
    height: calc(100vh - 84px);
    padding: 15px;
    background-color: #f5f7fa;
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
