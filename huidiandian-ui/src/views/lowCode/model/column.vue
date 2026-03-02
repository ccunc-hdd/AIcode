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
                <el-button type="success" icon="Plus" @click="handleAdd"
                    v-hasPermi="['lowcode:column:add']">新增</el-button>
                <el-button icon="Back" @click="handleGoBack">回退模型管理</el-button>
            </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
            <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </el-row>

        <el-table v-loading="loading" :data="columnList">
            <el-table-column label="物理字段名" align="left" prop="columnName" :show-overflow-tooltip="true" />
            <el-table-column label="模型描述" align="left" prop="columnComment" :show-overflow-tooltip="true" />
            <el-table-column label="SQL数据类型" align="left" prop="columnType" />
            <el-table-column label="AMIS组件类型" align="left" prop="componentType">
                <template #default="scope">
                    <span>{{lc_amis_to_mysql_type.find(d => d.label === scope.row.componentType)?.remark ||
                        scope.row.componentType}}</span>
                </template>
            </el-table-column>
            <el-table-column label="是否必填" align="left" width="80">
                <template #default="scope">
                    <el-tag :type="scope.row.isRequired == 1 ? 'danger' : 'success'">
                        {{ scope.row.isRequired == 1 ? '必填' : '选填' }}
                    </el-tag>
                </template>
            </el-table-column>

            <el-table-column label="创建时间" align="left" prop="createTime" width="160">
                <template #default="scope">
                    <span>{{ parseTime(scope.row.createTime) }}</span>
                </template>
            </el-table-column>
            <el-table-column label="操作" align="left" class-name="small-padding fixed-width" width="160">
                <template #default="scope">
                    <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)"
                        v-hasPermi="['lowcode:column:edit']">修改</el-button>
                    <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)"
                        v-hasPermi="['lowcode:column:remove']">删除(高危)</el-button>
                </template>
            </el-table-column>
        </el-table>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize" @pagination="getList" />

        <!-- 添加或修改列配置对话框 -->
        <el-dialog :title="title" v-model="open" width="500px" append-to-body>
            <el-form ref="colRef" :model="form" :rules="rules" label-width="120px">
                <el-form-item label="字段名称" prop="columnComment">
                    <el-input v-model="form.columnComment" placeholder="如 '年龄'" @input="handleCommentInput" />
                </el-form-item>
                <el-form-item label="物理名称" prop="columnName">
                    <el-input v-model="form.columnName" placeholder="字段数据库名，如 'phone_number'"
                        :disabled="form.id != null" />
                </el-form-item>
                <el-form-item label="AMIS控件类型" prop="componentType">
                    <el-select v-model="form.componentType" placeholder="请选择" style="width: 100%"
                        @change="handleComponentTypeChange">
                        <el-option v-for="dict in lc_amis_to_mysql_type" :key="dict.value" :label="dict.remark"
                            :value="dict.label" />
                    </el-select>
                </el-form-item>
                <el-form-item label="SQL绑定类型" prop="columnType">
                    <el-input v-model="form.columnType" placeholder="自动关联类型" disabled />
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
import { listModelColumn, getModelColumn, delModelColumn, updateModelColumn, addModelColumn } from "@/api/lowCode/model";
import { getCurrentInstance, reactive, ref, toRefs } from "vue";
import { useRoute, useRouter } from "vue-router";
import { parseTime } from '@/utils/huidiandian'
import { useDict } from "@/utils/dict";
import { pinyin } from 'pinyin-pro';

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const { lc_amis_to_mysql_type, sys_lc_column_category } = useDict("lc_amis_to_mysql_type", "sys_lc_column_category");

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
            { required: true, message: "绑定的 AMIS 控件类型需维护", trigger: "change" }
        ],
        columnName: [
            { required: true, message: "物理名称必填", trigger: "blur" },
            { pattern: /^[a-z][a-z0-9_]*$/, message: "物理名称必须以小写字母开头，且仅包含字母、数字、下划线", trigger: "blur" }
        ]
    }
});

const { queryParams, form, rules } = toRefs(data);

/** 回退列表 */
function handleGoBack() {
    router.push({ path: '/lowCode/model' });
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
        componentType: undefined,
        columnCategory: 'business'
    };
    proxy.resetForm("colRef");
}

/** 自动根据控件类型填充 SQL 类型 */
function handleComponentTypeChange(val) {
    const dict = lc_amis_to_mysql_type.value.find(item => item.label === val);
    if (dict) {
        form.value.columnType = dict.value;
    }
}

/** 字段名称输入时自动生成物理名称 */
function handleCommentInput(val) {
    // 仅在新增模式（ID为空）且物理名称尚未由用户决定大规模修改前进行同步（或者简单点：新增模式下自动填充）
    if (form.value.id == null) {
        // 生成拼音首字母缩写
        const initials = pinyin(val, { pattern: 'initial', toneType: 'none', type: 'array' }).join('').toLowerCase();
        form.value.columnName = initials;
    }
}

/** 新增按钮操作 */
function handleAdd() {
    reset();
    form.value.tableId = tableIdParam.value;
    open.value = true;
    title.value = "新增字段模型";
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
        title.value = "修改字段名称";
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
            } else {
                addModelColumn(form.value).then(response => {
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
    const ids = row.id;
    proxy.$modal.confirm('确认删除吗？').then(function () {
        return delModelColumn(ids);
    }).then(() => {
        getList();
        proxy.$modal.msgSuccess("删除成功");
    }).catch(() => { });
}

getList();
</script>
