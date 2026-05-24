<template>
    <div class="app-container">
        <el-row :gutter="20">
            <!--提示词类别树-->
            <el-col :span="4" :xs="24">
                <div class="head-container">
                    <el-input v-model="categoryName" placeholder="请输入类别名称" clearable prefix-icon="Search"
                        style="margin-bottom: 20px" />
                </div>
                <div class="head-container">
                    <el-tree :data="categoryOptions" :props="{ label: 'label', children: 'children' }"
                        :expand-on-click-node="false" :filter-node-method="filterNode" ref="categoryTreeRef"
                        node-key="id" highlight-current default-expand-all @node-click="handleNodeClick" />
                </div>
            </el-col>

            <!--提示词列表数据-->
            <el-col :span="20" :xs="24">
                <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
                    <el-form-item label="标题" prop="title">
                        <el-input v-model="queryParams.title" placeholder="请输入标题" clearable style="width: 200px"
                            @keyup.enter="handleQuery" />
                    </el-form-item>
                    <el-form-item label="输出方式" prop="outputType">
                        <el-select v-model="queryParams.outputType" placeholder="输出方式" clearable style="width: 200px">
                            <el-option label="文本" value="0" />
                            <el-option label="链接" value="1" />
                        </el-select>
                    </el-form-item>
                    <el-form-item label="状态" prop="status">
                        <el-select v-model="queryParams.status" placeholder="状态" clearable style="width: 200px">
                            <el-option label="正常" value="0" />
                            <el-option label="停用" value="1" />
                        </el-select>
                    </el-form-item>
                    <el-form-item>
                        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
                        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
                    </el-form-item>
                </el-form>

                <el-row :gutter="10" class="mb8">
                    <el-col :span="1.5">
                        <el-button type="primary" plain icon="Plus" @click="handleAdd"
                            v-hasPermi="['ai:prompt:add']">新增</el-button>
                    </el-col>
                    <el-col :span="1.5">
                        <el-button type="success" plain icon="Edit" :disabled="single" @click="handleUpdate"
                            v-hasPermi="['ai:prompt:edit']">修改</el-button>
                    </el-col>
                    <el-col :span="1.5">
                        <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete"
                            v-hasPermi="['ai:prompt:remove']">删除</el-button>
                    </el-col>
                    <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
                </el-row>

                <el-table v-loading="loading" :data="promptList" @selection-change="handleSelectionChange">
                    <el-table-column type="selection" width="55" align="center" />
                    <el-table-column label="标题" align="center" prop="title" />
                    <el-table-column label="类别" align="center" prop="category">
                        <template #default="scope">
                            <dict-tag :options="ai_prompt_category" :value="scope.row.category" />
                        </template>
                    </el-table-column>
                    <el-table-column label="输出方式" align="center" prop="outputType">
                        <template #default="scope">
                            <el-tag :type="scope.row.outputType === '1' ? 'success' : 'info'">
                                {{ scope.row.outputType === '1' ? '链接' : '文本' }}
                            </el-tag>
                        </template>
                    </el-table-column>
                    <el-table-column label="功能描述" align="center" prop="description" :show-overflow-tooltip="true" />
                    <el-table-column label="状态" align="center" prop="status">
                        <template #default="scope">
                            <el-switch v-model="scope.row.status" active-value="0" inactive-value="1"
                                @change="handleStatusChange(scope.row)"></el-switch>
                        </template>
                    </el-table-column>
                    <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
                        <template #default="scope">
                            <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)"
                                v-hasPermi="['ai:prompt:edit']">修改</el-button>
                            <el-button link type="primary" icon="Link" @click="handleCopyInterface(scope.row)"
                                v-hasPermi="['ai:prompt:list']">复制接口</el-button>
                            <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)"
                                v-hasPermi="['ai:prompt:remove']">删除</el-button>
                        </template>
                    </el-table-column>
                </el-table>

                <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
                    v-model:limit="queryParams.pageSize" @pagination="getList" />
            </el-col>
        </el-row>

        <!-- 添加或修改AI提示词对话框 -->
        <el-dialog :title="title" v-model="open" width="80%" append-to-body>
            <el-form ref="promptRef" :model="form" :rules="rules" label-width="80px">
                <el-form-item label="标题" prop="title">
                    <el-input v-model="form.title" placeholder="请输入标题" />
                </el-form-item>
                <el-form-item label="类别" prop="category">
                    <el-select v-model="form.category" placeholder="请选择类别">
                        <el-option v-for="dict in ai_prompt_category" :key="dict.value" :label="dict.label"
                            :value="dict.value" />
                    </el-select>
                </el-form-item>
                <el-form-item label="输出方式" prop="outputType">
                    <el-radio-group v-model="form.outputType">
                        <el-radio value="0">文本</el-radio>
                        <el-radio value="1">链接</el-radio>
                    </el-radio-group>
                </el-form-item>
                <el-form-item label="模式" prop="promptMode">
                    <el-radio-group v-model="form.promptMode">
                        <el-radio value="0">标准版</el-radio>
                        <el-radio value="1">精简版</el-radio>
                    </el-radio-group>
                </el-form-item>
                <el-form-item label="功能描述" prop="description">
                    <el-input v-model="form.description" type="textarea" placeholder="请输入内容" />
                </el-form-item>
                <el-form-item label="提示词" prop="content">
                    <div style="margin-bottom: 5px;">
                        <el-tooltip v-for="dict in ai_prompt_tag" :key="dict.value" :content="dict.label"
                            placement="top-start">
                            <el-tag @click="insertTag(dict.value)"
                                style="cursor: pointer; margin-right: 5px; margin-bottom: 5px;">
                                {{ dict.label }}{{ dict.remark ? '(' + dict.remark + ')' : '' }}
                            </el-tag>
                        </el-tooltip>
                    </div>
                    <el-input v-model="form.content" type="textarea" :rows="6" placeholder="请输入提示词内容"
                        ref="contentRef" />
                </el-form-item>
                <el-form-item label="状态" prop="status">
                    <el-radio-group v-model="form.status">
                        <el-radio value="0">正常</el-radio>
                        <el-radio value="1">停用</el-radio>
                    </el-radio-group>
                </el-form-item>
                <el-form-item label="备注" prop="remark">
                    <el-input v-model="form.remark" type="textarea" placeholder="请输入内容" />
                </el-form-item>
            </el-form>
            <template #footer>
                <div class="dialog-footer">
                    <el-button type="primary" @click="submitForm">确 定</el-button>
                    <el-button @click="cancel">取 消</el-button>
                </div>
            </template>
        </el-dialog>
    </div>
</template>

<script setup name="Prompt">
import { listPrompt, getPrompt, delPrompt, addPrompt, updatePrompt, syncFromMaster } from "@/api/ai/prompt";
import { Link } from '@element-plus/icons-vue';
import { copyText } from '@/utils/huidiandian';

const { proxy } = getCurrentInstance();
const { ai_prompt_category, ai_prompt_tag } = proxy.useDict("ai_prompt_category", "ai_prompt_tag");

const promptList = ref([]);
const open = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");

// 树相关
const categoryName = ref("");
const categoryOptions = ref([{ id: "0", label: "所有类别", children: [] }]);

const data = reactive({
    form: {},
    queryParams: {
        pageNum: 1,
        pageSize: 10,
        title: undefined,
        category: undefined,
        outputType: undefined,
        status: undefined,
        promptMode: "0"
    },

    rules: {
        title: [
            { required: true, message: "标题不能为空", trigger: "blur" }
        ],
        content: [
            { required: true, message: "提示词内容不能为空", trigger: "blur" }
        ]
    }
});

const { queryParams, form, rules } = toRefs(data);

/** 通过条件过滤节点  */
const filterNode = (value, data) => {
    if (!value) return true
    return data.label.indexOf(value) !== -1
}

/** 监听筛选输入 */
watch(categoryName, val => {
    proxy.$refs["categoryTreeRef"].filter(val)
})

/** 树节点单击事件 */
function handleNodeClick(data) {
    // 如果点击的是根节点"所有类别"，清空 category 过滤
    if (data.id === "0") {
        queryParams.value.category = undefined;
    } else {
        queryParams.value.category = data.id;
    }
    handleQuery();
}

/** 构建类别树数据 */
function getCategoryTree() {
    // 监听字典加载，手动构建树
    const options = (ai_prompt_category.value || []).map(item => ({
        id: item.value,
        label: item.label
    }));
    categoryOptions.value = [{
        id: "0",
        label: "所有类别",
        children: options
    }];
}

// 监听字典数据变化，同步树结构
watch(ai_prompt_category, () => {
    getCategoryTree();
}, { deep: true });

/** 查询AI提示词列表 */
function getList() {
    loading.value = true;
    listPrompt(queryParams.value).then(response => {
        promptList.value = response.rows;
        total.value = response.total;
        loading.value = false;
    });
}

// 取消按钮
function cancel() {
    open.value = false;
    reset();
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

// 表单重置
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

/** 搜索按钮操作 */
function handleQuery() {
    queryParams.value.pageNum = 1;
    getList();
}

/** 重置按钮操作 */
function resetQuery() {
    proxy.resetForm("queryRef");
    queryParams.value.category = undefined;
    queryParams.value.promptMode = "0";
    proxy.$refs.categoryTreeRef.setCurrentKey(null);
    handleQuery();
}

// 多选框选中数据
function handleSelectionChange(selection) {
    ids.value = selection.map(item => item.id);
    single.value = selection.length != 1;
    multiple.value = !selection.length;
}

/** 新增按钮操作 */
function handleAdd() {
    reset();
    open.value = true;
    title.value = "添加AI提示词";
}

/** 修改按钮操作 */
function handleUpdate(row) {
    reset();
    const id = row.id || ids.value
    getPrompt(id).then(response => {
        form.value = response.data;
        open.value = true;
        title.value = "修改AI提示词";
    });
}

/** 提交按钮 */
function submitForm() {
    proxy.$refs["promptRef"].validate(valid => {
        if (valid) {
            if (form.value.id != null) {
                updatePrompt(form.value).then(response => {
                    proxy.$modal.msgSuccess("修改成功");
                    open.value = false;
                    getList();
                });
            } else {
                addPrompt(form.value).then(response => {
                    proxy.$modal.msgSuccess("新增成功");
                    open.value = false;
                    getList();
                });
            }
        }
    });
}

/** 角色状态修改 */
function handleStatusChange(row) {
    let text = row.status === "0" ? "启用" : "停用";
    proxy.$modal.confirm('确认要"' + text + '""' + row.title + '"提示词吗?').then(function () {
        return updatePrompt(row);
    }).then(() => {
        proxy.$modal.msgSuccess(text + "成功");
    }).catch(function () {
        row.status = row.status === "0" ? "1" : "0";
    });
}

/** 插入标记 */
function insertTag(tagValue) {
    const textarea = proxy.$refs.contentRef.$el.querySelector('textarea');
    const startPos = textarea.selectionStart;
    const endPos = textarea.selectionEnd;
    const scrollTop = textarea.scrollTop; // 记录插入前的滚动高度
    const content = form.value.content || "";
    form.value.content = content.substring(0, startPos) + tagValue + content.substring(endPos);

    // 异步聚焦并恢复光标位置和滚动位置
    nextTick(() => {
        textarea.focus();
        const newPos = startPos + tagValue.length;
        textarea.setSelectionRange(newPos, newPos);
        textarea.scrollTop = scrollTop; // 恢复滚动高度
    });
}

/** 删除按钮操作 */
function handleDelete(row) {
    const ids_val = row.id || ids.value;
    proxy.$modal.confirm('是否确认删除AI提示词编号为"' + ids_val + '"的数据项？').then(function () {
        return delPrompt(ids_val);
    }).then(() => {
        getList();
        proxy.$modal.msgSuccess("删除成功");
    }).catch(() => { });
}

/** 复制接口操作 */
function handleCopyInterface(row) {
    const code = `// 提示词：${row.title}
const promptId = "${row.id}";
request({
    url: '/ai/prompt/detail',
    method: 'get',
    params: { 
        id: promptId, 
        nodeId: '', 
        moduleId: '', 
        templateId: '', 
        columnId: '', 
        dataServiceId: '', 
        selectedModelIds: '', 
        dataId: '' 
    }
}).then(res => {
    // res.data 即为替换变量后的提示词内容
    const promptContent = res.data;
    // console.log(promptContent);
});`;

    copyText(code).then(() => {
        proxy.$modal.msgSuccess("复制接口代码成功");
    }).catch(err => {
        proxy.$modal.msgError("复制失败，请手动复制");
    });
}


onMounted(() => {
    // 初始构建树（如果字典已加载）
    if (ai_prompt_category.value.length > 0) {
        getCategoryTree();
    }
    getList();
});
</script>

<style scoped>
.app-container {
    padding: 20px;
}

.splitpanes.default-theme {
    height: calc(100vh - 84px);
    background-color: transparent;
}

.head-container {
    margin-top: 10px;
}
</style>
