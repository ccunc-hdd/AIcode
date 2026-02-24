<template>
    <div class="app-container">
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
            <el-form-item label="物理字段" prop="columnName">
                <el-input v-model="queryParams.columnName" placeholder="请输入字段名称" clearable style="width: 200px"
                    @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item label="字段描述" prop="columnComment">
                <el-input v-model="queryParams.columnComment" placeholder="请输入表述描述" clearable style="width: 200px"
                    @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item>
                <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
                <el-button icon="Refresh" @click="resetQuery">重置</el-button>
                <el-button icon="Back" @click="handleGoBack">回退模型管理</el-button>
            </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
            <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </el-row>

        <el-table v-loading="loading" :data="columnList">
            <el-table-column label="序号" width="50" align="center">
                <template #default="scope">
                    <span>{{ (queryParams.pageNum - 1) * queryParams.pageSize + scope.$index + 1 }}</span>
                </template>
            </el-table-column>
            <el-table-column label="包含表Id" align="center" prop="tableId" width="100" />
            <el-table-column label="物理字段名" align="center" prop="columnName" :show-overflow-tooltip="true" />
            <el-table-column label="模型描述" align="center" prop="columnComment" :show-overflow-tooltip="true" />
            <el-table-column label="SQL数据类型" align="center" prop="columnType" />
            <el-table-column label="AMIS组件类型" align="center" prop="componentType" />
            <el-table-column label="是否必填" align="center" width="80">
                <template #default="scope">
                    <el-tag :type="scope.row.isRequired == 1 ? 'danger' : 'success'">
                        {{ scope.row.isRequired == 1 ? '必填' : '选填' }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column label="创建时间" align="center" prop="createTime" width="160">
                <template #default="scope">
                    <span>{{ parseTime(scope.row.createTime) }}</span>
                </template>
            </el-table-column>
            <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="160">
                <template #default="scope">
                    <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)">修饰</el-button>
                    <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)">弃用(高危)</el-button>
                </template>
            </el-table-column>
        </el-table>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize" @pagination="getList" />

        <!-- 添加或修改列配置对话框 -->
        <el-dialog :title="title" v-model="open" width="500px" append-to-body>
            <el-form ref="colRef" :model="form" :rules="rules" label-width="120px">
                <el-form-item label="物理名称" prop="columnName">
                    <el-input v-model="form.columnName" placeholder="字段数据库名" disabled />
                </el-form-item>
                <el-form-item label="描述标记" prop="columnComment">
                    <el-input v-model="form.columnComment" placeholder="如 '年龄'" />
                </el-form-item>
                <el-form-item label="AMIS控件类型" prop="componentType">
                    <el-input v-model="form.componentType" placeholder="如 'input-text', 'switch'" />
                </el-form-item>
                <el-form-item label="SQL绑定类型" prop="columnType">
                    <el-input v-model="form.columnType" placeholder="强干预SQL建表字段类型，如 'INT'" />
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

<script setup name="ModelColumn">
import { listModelColumn, getModelColumn, delModelColumn, updateModelColumn } from "@/api/lowCode/model";
import { getCurrentInstance, reactive, ref, toRefs } from "vue";
import { useRoute, useRouter } from "vue-router";
import { parseTime } from '@/utils/huidiandian'

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const columnList = ref([]);
const open = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const total = ref(0);
const title = ref("");

const tableIdParam = ref(route.params && route.params.tableId);

const data = reactive({
    form: {},
    queryParams: {
        pageNum: 1,
        pageSize: 10,
        tableId: tableIdParam.value, // 强制限定范围
        columnName: undefined,
        columnComment: undefined
    },
    rules: {
        columnComment: [
            { required: true, message: "列描述必填", trigger: "blur" }
        ],
        componentType: [
            { required: true, message: "绑定的 AMIS 控件类型需维护", trigger: "blur" }
        ]
    }
});

const { queryParams, form, rules } = toRefs(data);

/** 回退列表 */
function handleGoBack() {
    router.push({ path: '/default-layout/lowCode/model/index' });
}

/** 查询字段列表 */
function getList() {
    loading.value = true;
    const params = {
        page: queryParams.value.pageNum,
        size: queryParams.value.pageSize,
        tableId: queryParams.value.tableId,
        columnName: queryParams.value.columnName,
        columnComment: queryParams.value.columnComment
    };
    listModelColumn(params).then(response => {
        columnList.value = response.data.records;
        total.value = parseInt(response.data.total) || 0;
        loading.value = false;
    }).catch(error => {
        loading.value = false;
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
        columnName: undefined,
        columnComment: undefined,
        columnType: undefined,
        componentType: undefined
    };
    proxy.resetForm("colRef");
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

/** 修改按钮操作 */
function handleUpdate(row) {
    reset();
    const id = row.id;
    getModelColumn(id).then(response => {
        form.value = response.data;
        open.value = true;
        title.value = "深度修饰模型字段绑定数据";
    });
}

/** 提交按钮 */
function submitForm() {
    proxy.$refs["colRef"].validate(valid => {
        if (valid) {
            if (form.value.id != null) {
                updateModelColumn(form.value).then(response => {
                    proxy.$modal.msgSuccess("修改成功");
                    open.value = false;
                    getList();
                });
            }
        }
    });
}

/** 删除按钮操作 */
function handleDelete(row) {
    const ids = row.id;
    proxy.$modal.confirm('是否抛弃物理主键标识为"' + ids + '"的字段模型？如果是被关联项删除将直接导致表单展示出错！').then(function () {
        return delModelColumn(ids);
    }).then(() => {
        getList();
        proxy.$modal.msgSuccess("舍弃成功");
    }).catch(() => { });
}

getList();
</script>
