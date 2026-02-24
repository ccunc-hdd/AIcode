<template>
    <div class="app-container">
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
            <el-form-item label="物理名称" prop="tableName">
                <el-input v-model="queryParams.tableName" placeholder="请输入物理表名" clearable style="width: 200px"
                    @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item label="表描述" prop="tableComment">
                <el-input v-model="queryParams.tableComment" placeholder="请输入表描述" clearable style="width: 200px"
                    @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item>
                <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
                <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
            <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </el-row>

        <el-table v-loading="loading" :data="modelList" @selection-change="handleSelectionChange">
            <el-table-column type="selection" width="55" align="center" />
            <el-table-column label="序号" width="50" align="center">
                <template #default="scope">
                    <span>{{ (queryParams.pageNum - 1) * queryParams.pageSize + scope.$index + 1 }}</span>
                </template>
            </el-table-column>
            <el-table-column label="编号" align="center" prop="id" width="80" />
            <el-table-column label="物理表名(tablename)" align="center" prop="tableName" :show-overflow-tooltip="true" />
            <el-table-column label="模型描述" align="center" prop="tableComment" :show-overflow-tooltip="true" />
            <el-table-column label="所在页面Id" align="center" prop="pageId" />
            <el-table-column label="创建时间" align="center" prop="createTime" width="160">
                <template #default="scope">
                    <span>{{ parseTime(scope.row.createTime) }}</span>
                </template>
            </el-table-column>
            <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
                <template #default="scope">
                    <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)">修改</el-button>
                    <el-button link type="primary" icon="View" @click="handleViewColumns(scope.row)">列清单维护</el-button>
                    <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)">删除(高危)</el-button>
                </template>
            </el-table-column>
        </el-table>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize" @pagination="getList" />

        <!-- 添加或修改模型表对话框 -->
        <el-dialog :title="title" v-model="open" width="500px" append-to-body>
            <el-form ref="modelRef" :model="form" :rules="rules" label-width="100px">
                <el-form-item label="物理名称" prop="tableName">
                    <el-input v-model="form.tableName" placeholder="请输入表名称" :disabled="form.id != null" />
                </el-form-item>
                <el-form-item label="描述备注" prop="tableComment">
                    <el-input v-model="form.tableComment" type="textarea" placeholder="请输入描述内容" />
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

<script setup name="ModelTable">
import { listModelTable, getModelTable, delModelTable, updateModelTable } from "@/api/lowCode/model";
import { getCurrentInstance, reactive, ref, toRefs } from "vue";
import { useRouter } from "vue-router";
import { parseTime } from '@/utils/huidiandian'

const { proxy } = getCurrentInstance();
const router = useRouter();

const modelList = ref([]);
const open = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");

const data = reactive({
    form: {},
    queryParams: {
        pageNum: 1,
        pageSize: 10,
        tableName: undefined,
        tableComment: undefined
    },
    rules: {
        tableName: [
            { required: true, message: "表名称不能为空", trigger: "blur" }
        ],
        tableComment: [
            { required: true, message: "表描述不能为空", trigger: "blur" }
        ]
    }
});

const { queryParams, form, rules } = toRefs(data);

/** 查询模型列表 */
function getList() {
    loading.value = true;
    const params = {
        page: queryParams.value.pageNum,
        size: queryParams.value.pageSize,
        tableName: queryParams.value.tableName,
        tableComment: queryParams.value.tableComment
    };
    listModelTable(params).then(response => {
        modelList.value = response.data.records;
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
        tableName: undefined,
        tableComment: undefined
    };
    proxy.resetForm("modelRef");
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

/** 修改按钮操作 */
function handleUpdate(row) {
    reset();
    const id = row.id || ids.value;
    getModelTable(id).then(response => {
        form.value = response.data;
        open.value = true;
        title.value = "修改模型表备注属性";
    });
}

/** 查看下属列视图 */
function handleViewColumns(row) {
    router.push("/default-layout/lowCode/model/column/" + row.id);
}

/** 提交按钮 */
function submitForm() {
    proxy.$refs["modelRef"].validate(valid => {
        if (valid) {
            if (form.value.id != null) {
                updateModelTable(form.value).then(response => {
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
    const tIds = row.id || ids.value;
    proxy.$modal.confirm('是否确认强制删除模型表编号为"' + tIds + '"的数据项？这亦将级联干掉所有的子字段配置。注意：实际数据库中的表数据需手工丢弃。').then(function () {
        return delModelTable(tIds);
    }).then(() => {
        getList();
        proxy.$modal.msgSuccess("删除成功");
    }).catch(() => { });
}

getList();
</script>
