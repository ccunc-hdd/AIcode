<template>
    <div class="app-container">
        <el-card class="box-card">
            <template #header>
                <div class="card-header">
                    <span>{{ title }}</span>
                </div>
            </template>
            <el-form ref="modelRef" :model="form" :rules="rules" label-width="120px">
                <el-row :gutter="20">
                    <el-col :span="24">
                        <el-form-item label="归属分类" prop="categoryId">
                            <el-tree-select v-model="form.categoryId" :data="categoryOptions"
                                :props="{ value: 'id', label: 'name', children: 'children' }" value-key="id"
                                placeholder="选择所属分类" check-strictly />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="业务模块" prop="moduleName">
                            <el-input v-model="form.moduleName" placeholder="请输入业务模块名(如system)"
                                @input="handleModuleInput" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="物理名称" prop="tableName">
                            <el-input v-model="form.tableName" placeholder="请输入表名称(模块名拼音前缀)"
                                :disabled="form.id != null" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="24">
                        <el-form-item label="模型描述" prop="tableComment">
                            <el-input v-model="form.tableComment" type="textarea" :rows="3" placeholder="请输入描述内容" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="启用工作流" prop="isWorkflowEnabled">
                            <el-switch v-model="form.isWorkflowEnabled" active-value="1" inactive-value="0"
                                @change="handleWorkflowChange" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12" v-if="form.isWorkflowEnabled === '1'">
                        <el-form-item label="关联流程" prop="flowCode">
                            <el-input v-model="form.flowCode" placeholder="请选择流程编码" readonly>
                                <template #append>
                                    <el-button icon="Search" @click="handleSelectFlow" />
                                </template>
                            </el-input>
                        </el-form-item>
                    </el-col>
                </el-row>
                <div style="text-align: center; margin-top: 20px;">
                    <el-button type="primary" @click="submitForm">保 存</el-button>
                    <el-button @click="handleClose">返 回</el-button>
                </div>
            </el-form>
        </el-card>

        <!-- 流程选择对话框 -->
        <el-dialog title="选择流程" v-model="flowOpen" width="800px" append-to-body>
            <el-table v-loading="flowLoading" :data="flowList">
                <el-table-column label="流程编码" align="center" prop="flowCode" />
                <el-table-column label="流程名称" align="center" prop="flowName" />
                <el-table-column label="版本" align="center" prop="version" />
                <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
                    <template #default="scope">
                        <el-button link type="primary" icon="Check" @click="handleFlowSelected(scope.row)">选择</el-button>
                    </template>
                </el-table-column>
            </el-table>
            <pagination v-show="flowTotal > 0" :total="flowTotal" v-model:page="flowQueryParams.pageNum"
                v-model:limit="flowQueryParams.pageSize" @pagination="getFlowList" />
        </el-dialog>
    </div>
</template>

<script setup name="ModelTableEdit">
import { getModelTable, addModelTable, updateModelTable } from "@/api/lowCode/model";
import { listCategoryTree } from "@/api/system/categoryTree";
import { listDefinition } from "@/api/flow/definition";
import { getCurrentInstance, reactive, ref, toRefs, onMounted } from "vue";
import { useRoute, useRouter } from "vue-router";
import { pinyin } from 'pinyin-pro';
import { getAppPath } from "@/utils/huidiandian";

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const title = ref("新增模型表");
const categoryOptions = ref([]);

const data = reactive({
    form: {
        id: undefined,
        categoryId: undefined,
        tableName: undefined,
        moduleName: undefined,
        tableComment: undefined,
        flowCode: undefined,
        isWorkflowEnabled: "0"
    },
    rules: {
        categoryId: [{ required: true, message: "所属分类不能为空", trigger: "blur" }],
        moduleName: [{ required: true, message: "业务模块名不能为空", trigger: "blur" }],
        tableName: [{ required: true, message: "表名称不能为空", trigger: "blur" }],
        tableComment: [{ required: true, message: "表描述不能为空", trigger: "blur" }]
    }
});

const { form, rules } = toRefs(data);

/** 查询分类树 */
function getCategoryTree() {
    listCategoryTree({ categoryType: 'module_type' }).then(response => {
        categoryOptions.value = proxy.handleTree(response.data, "id");
    });
}

/** 模块名称输入联动生成物理表名 */
function handleModuleInput(value) {
    if (form.value.id == null && value) {
        const initials = pinyin(value, { pattern: 'first', type: 'array' }).join('').toLowerCase();
        let safeInitials = initials.replace(/[^a-z0-9]/g, '');
        if (safeInitials) {
            form.value.tableName = 'lc_' + safeInitials;
        } else {
            form.value.tableName = '';
        }
    }
}

/** 启用工作流开关切换 */
function handleWorkflowChange(value) {
    if (value === '0') {
        form.value.flowCode = undefined;
    }
}

// 流程选择相关
const flowOpen = ref(false);
const flowLoading = ref(false);
const flowList = ref([]);
const flowTotal = ref(0);
const flowQueryParams = reactive({
    pageNum: 1,
    pageSize: 10,
});

function getFlowList() {
    flowLoading.value = true;
    listDefinition({ ...flowQueryParams, isPublish: 1 }).then(response => {
        flowList.value = response.rows;
        flowTotal.value = response.total;
        flowLoading.value = false;
    });
}

function handleSelectFlow() {
    flowOpen.value = true;
    getFlowList();
}

function handleFlowSelected(row) {
    form.value.flowCode = row.flowCode;
    flowOpen.value = false;
}

/** 提交按钮 */
function submitForm() {
    proxy.$refs["modelRef"].validate(valid => {
        if (valid) {
            if (form.value.id != null) {
                updateModelTable(form.value).then(response => {
                    proxy.$modal.msgSuccess("修改成功");
                    handleClose();
                });
            } else {
                addModelTable(form.value).then(response => {
                    proxy.$modal.msgSuccess("新增成功");
                    handleClose();
                });
            }
        }
    });
}

/** 关闭并返回 */
function handleClose() {
    const obj = { path: getAppPath("/ai/assist") };
    proxy.$tab.closeOpenPage(obj);
}

onMounted(() => {
    getCategoryTree();
    const id = route.params.id || route.query.id;
    if (id) {
        title.value = "修改模型表";
        getModelTable(id).then(response => {
            form.value = response.data;
        });
    } else {
        if (route.query.categoryId) {
            form.value.categoryId = Number(route.query.categoryId);
        }
        if (route.query.moduleName) {
            form.value.moduleName = route.query.moduleName;
            // 触发物理表名联想逻辑
            handleModuleInput(route.query.moduleName);
        }
        if (route.query.tableComment) {
            form.value.tableComment = route.query.tableComment;
        }
    }
});
</script>
