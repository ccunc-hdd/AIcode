<template>
    <div class="app-container">
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="68px">
            <el-form-item label="子系统" prop="subsystemName">
                <el-input v-model="queryParams.subsystemName" placeholder="请输入子系统名称" clearable
                    @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item label="类别" prop="categoryId">
                <el-tree-select v-model="queryParams.categoryId" :data="categoryOptions"
                    :props="{ value: 'id', label: 'name', children: 'children' }" value-key="id" placeholder="请选择类别"
                    clearable check-strictly />
            </el-form-item>
            <el-form-item label="状态" prop="status">
                <el-select v-model="queryParams.status" placeholder="子系统状态" clearable>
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
                    v-hasPermi="['lowcode:subsystem:add']">新增</el-button>
            </el-col>
            <el-col :span="1.5">
                <el-button type="success" plain icon="Edit" :disabled="single" @click="handleUpdate"
                    v-hasPermi="['lowcode:subsystem:edit']">修改</el-button>
            </el-col>
            <el-col :span="1.5">
                <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete"
                    v-hasPermi="['lowcode:subsystem:remove']">删除</el-button>
            </el-col>
            <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </el-row>

        <el-table v-loading="loading" :data="subsystemList" @selection-change="handleSelectionChange">
            <el-table-column type="selection" width="55" align="center" />
            <el-table-column label="编号" align="center" prop="id" width="80" />
            <el-table-column label="子系统名称" align="center" prop="subsystemName" :show-overflow-tooltip="true" />
            <el-table-column label="所属类别" align="center" prop="categoryName" />
            <el-table-column label="状态" align="center" prop="status" width="80">
                <template #default="scope">
                    <el-tag :type="scope.row.status === '0' ? 'success' : 'danger'">
                        {{ scope.row.status === '0' ? '正常' : '停用' }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column label="创建时间" align="center" prop="createTime" width="180">
                <template #default="scope">
                    <span>{{ parseTime(scope.row.createTime) }}</span>
                </template>
            </el-table-column>
            <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
                <template #default="scope">
                    <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)"
                        v-hasPermi="['lowcode:subsystem:edit']">修改</el-button>
                    <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)"
                        v-hasPermi="['lowcode:subsystem:remove']">删除</el-button>
                </template>
            </el-table-column>
        </el-table>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize" @pagination="getList" />

        <!-- 添加或修改子系统对话框 -->
        <el-dialog :title="title" v-model="open" width="900px" append-to-body>
            <el-form ref="subsystemRef" :model="form" :rules="rules" label-width="100px">
                <el-row>
                    <el-col :span="12">
                        <el-form-item label="子系统名称" prop="subsystemName">
                            <el-input v-model="form.subsystemName" placeholder="请输入子系统名称" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="所属类别" prop="categoryId">
                            <el-tree-select v-model="form.categoryId" :data="categoryOptions"
                                :props="{ value: 'id', label: 'name', children: 'children' }" value-key="id"
                                placeholder="请选择类别" check-strictly style="width: 100%" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="24">
                        <el-form-item label="状态" prop="status">
                            <el-radio-group v-model="form.status">
                                <el-radio label="0">正常</el-radio>
                                <el-radio label="1">停用</el-radio>
                            </el-radio-group>
                        </el-form-item>
                    </el-col>
                    <el-col :span="24">
                        <el-form-item label="项目需求" prop="projectRequirement">
                            <editor v-model="form.projectRequirement" :min-height="192" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="24">
                        <el-form-item label="需求响应" prop="requirementResponse">
                            <editor v-model="form.requirementResponse" :min-height="192" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="24">
                        <el-form-item label="功能模块" prop="functionalModule">
                            <editor v-model="form.functionalModule" :min-height="192" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="24">
                        <el-form-item label="备注" prop="remark">
                            <el-input v-model="form.remark" type="textarea" placeholder="请输入内容"></el-input>
                        </el-form-item>
                    </el-col>
                </el-row>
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

<script setup name="Subsystem">
import { listSubsystem, getSubsystem, delSubsystem, addSubsystem, updateSubsystem } from "@/api/lowCode/subsystem";
import request from '@/utils/request'
import { getCurrentInstance, onMounted, reactive, ref, toRefs } from "vue";
import { useRoute } from 'vue-router';

const { proxy } = getCurrentInstance();
const route = useRoute();

const subsystemList = ref([]);
const open = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");
const categoryOptions = ref([]);

const data = reactive({
    form: {},
    queryParams: {
        pageNum: 1,
        pageSize: 10,
        subsystemName: undefined,
        categoryId: undefined,
        status: undefined
    },
    rules: {
        subsystemName: [{ required: true, message: "子系统名称不能为空", trigger: "blur" }],
        categoryId: [{ required: true, message: "所属类别不能为空", trigger: "change" }]
    }
});

const { queryParams, form, rules } = toRefs(data);

/** 查询子系统列表 */
function getList() {
    loading.value = true;
    listSubsystem(queryParams.value).then(response => {
        subsystemList.value = response.rows;
        total.value = response.total;
        loading.value = false;
    });
}

/** 查询类别树 */
function getCategoryTree() {
    request({
        url: '/system/categoryTree/tree',
        method: 'get',
        params: { categoryType: 'module_type' }
    }).then(response => {
        categoryOptions.value = response.data;
    });
}

/** 取消按钮 */
function cancel() {
    open.value = false;
    reset();
}

/** 表单重置 */
function reset() {
    form.value = {
        id: undefined,
        subsystemName: undefined,
        categoryId: undefined,
        projectRequirement: undefined,
        requirementResponse: undefined,
        functionalModule: undefined,
        status: "0",
        remark: undefined
    };
    proxy.resetForm("subsystemRef");
}

/** 搜索按钮操作 */
function handleQuery() {
    queryParams.value.pageNum = 1;
    getList();
}

/** 重置按钮操作 */
function resetQuery() {
    proxy.resetForm("queryRef");
    handleQuery();
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
    ids.value = selection.map(item => item.id);
    single.value = selection.length != 1;
    multiple.value = !selection.length;
}

/** 新增按钮操作 */
function handleAdd() {
    reset();
    open.value = true;
    title.value = "添加子系统";
}

/** 修改按钮操作 */
function handleUpdate(row) {
    reset();
    const id = row.id || ids.value;
    getSubsystem(id).then(response => {
        form.value = response.data || {};
        open.value = true;
        title.value = "修改子系统";
    });
}

/** 提交按钮 */
function submitForm() {
    proxy.$refs["subsystemRef"].validate(valid => {
        if (valid) {
            if (form.value.id != undefined) {
                updateSubsystem(form.value).then(response => {
                    proxy.$modal.msgSuccess("修改成功");
                    open.value = false;
                    getList();
                });
            } else {
                addSubsystem(form.value).then(response => {
                    proxy.$modal.msgSuccess("新增成功");
                    open.value = false;
                    getList();
                });
            }
        }
    });
}

/** 删除按钮操作 */
function handleDelete(row) {
    const subsystemIds = row.id || ids.value;
    proxy.$modal.confirm('是否确认删除子系统编号为"' + subsystemIds + '"的数据项？').then(function () {
        return delSubsystem(subsystemIds);
    }).then(() => {
        getList();
        proxy.$modal.msgSuccess("删除成功");
    }).catch(() => { });
}

onMounted(() => {
    getCategoryTree();
    if (route.query.cagetoryId) {
        queryParams.value.categoryId = route.query.cagetoryId;
        loading.value = true;
        listSubsystem(queryParams.value).then(response => {
            subsystemList.value = response.rows;
            total.value = response.total;
            loading.value = false;
            if (subsystemList.value.length > 0) {
                handleUpdate(subsystemList.value[0]);
            }
        });
    } else {
        getList();
    }
});
</script>
