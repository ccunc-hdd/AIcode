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

        <el-table v-loading="loading" :data="columnList" row-key="id" ref="dragTable">
            <el-table-column label="排序" width="60" align="center">
                <template #default>
                    <el-icon class="drag-handler" style="cursor: move;">
                        <Rank />
                    </el-icon>
                </template>
            </el-table-column>
            <el-table-column label="物理字段名" align="left" prop="columnName" :show-overflow-tooltip="true" />
            <el-table-column label="字段描述" align="left" prop="columnComment" :show-overflow-tooltip="true" />
            <el-table-column label="SQL数据类型" align="left" prop="columnType" />
            <el-table-column label="组件类型" align="left" prop="componentType">
                <template #default="scope">
                    <span>{{lc_component_to_mysql_type.find(d => d.label === scope.row.componentType)?.remark ||
                        scope.row.componentType}}</span>
                </template>
            </el-table-column>
            <el-table-column label="是否必填" align="center" width="80">
                <template #default="scope">
                    <el-switch v-model="scope.row.isRequired" :active-value="1" :inactive-value="0"
                        :disabled="scope.row.columnCategory === 'default'" @change="handleStatusChange(scope.row)" />
                </template>
            </el-table-column>
            <el-table-column label="是否唯一" align="center" width="80">
                <template #default="scope">
                    <el-switch v-model="scope.row.isUnique" :active-value="1" :inactive-value="0"
                        :disabled="scope.row.columnCategory === 'default'" @change="handleStatusChange(scope.row)" />
                </template>
            </el-table-column>

            <el-table-column label="页面显示配置" align="center">
                <el-table-column label="查询" align="center" width="65">
                    <template #default="scope">
                        <el-switch v-model="scope.row.isQuery" :active-value="1" :inactive-value="0"
                            :disabled="scope.row.columnCategory === 'default'"
                            @change="handleStatusChange(scope.row)" />
                    </template>
                </el-table-column>
                <el-table-column label="列表" align="center" width="65">
                    <template #default="scope">
                        <el-switch v-model="scope.row.isList" :active-value="1" :inactive-value="0"
                            :disabled="scope.row.columnCategory === 'default'"
                            @change="handleStatusChange(scope.row)" />
                    </template>
                </el-table-column>
                <el-table-column label="添加" align="center" width="65">
                    <template #default="scope">
                        <el-switch v-model="scope.row.isInsert" :active-value="1" :inactive-value="0"
                            :disabled="scope.row.columnCategory === 'default'"
                            @change="handleStatusChange(scope.row)" />
                    </template>
                </el-table-column>
                <el-table-column label="编辑" align="center" width="65">
                    <template #default="scope">
                        <el-switch v-model="scope.row.isEdit" :active-value="1" :inactive-value="0"
                            :disabled="scope.row.columnCategory === 'default'"
                            @change="handleStatusChange(scope.row)" />
                    </template>
                </el-table-column>
                <el-table-column label="详情" align="center" width="65">
                    <template #default="scope">
                        <el-switch v-model="scope.row.isDetail" :active-value="1" :inactive-value="0"
                            :disabled="scope.row.columnCategory === 'default'"
                            @change="handleStatusChange(scope.row)" />
                    </template>
                </el-table-column>
            </el-table-column>

            <el-table-column label="导入导出" align="center">
                <el-table-column label="导出" align="center" width="65">
                    <template #default="scope">
                        <el-switch v-model="scope.row.isExport" :active-value="1" :inactive-value="0"
                            :disabled="scope.row.columnCategory === 'default'"
                            @change="handleStatusChange(scope.row)" />
                    </template>
                </el-table-column>
                <el-table-column label="导入" align="center" width="65">
                    <template #default="scope">
                        <el-switch v-model="scope.row.isImport" :active-value="1" :inactive-value="0"
                            :disabled="scope.row.columnCategory === 'default'"
                            @change="handleStatusChange(scope.row)" />
                    </template>
                </el-table-column>
            </el-table-column>

            <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="150" fixed="right">
                <template #default="scope">
                    <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)"
                        v-hasPermi="['lowcode:column:edit']">修改</el-button>
                    <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)"
                        v-hasPermi="['lowcode:column:remove']">删除</el-button>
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
                <el-form-item label="控件类型" prop="componentType">
                    <el-select v-model="form.componentType" placeholder="请选择" style="width: 100%"
                        @change="handleComponentTypeChange">
                        <el-option v-for="dict in lc_component_to_mysql_type" :key="dict.value" :label="dict.remark"
                            :value="dict.label" />
                    </el-select>
                </el-form-item>

                <el-form-item label="字典/分类配置" v-if="REMOTE_DATA_COMPONENTS.includes(form.componentType)">
                    <el-button type="primary" link icon="Setting" @click="handleEditCategory(form)">配置节点</el-button>
                </el-form-item>
                <el-form-item label="日期格式"
                    v-if="['date-picker', 'time-picker', 'time-select'].includes(form.componentType)">
                    <el-input v-model="form.dateFormat" placeholder="YYYY-MM-DD" />
                </el-form-item>
                <el-form-item label="SQL绑定类型" prop="columnType">
                    <el-input v-model="form.columnType" placeholder="自动关联类型" disabled />
                </el-form-item>
                <el-form-item label="显示排序" prop="sortOrder">
                    <el-input-number v-model="form.sortOrder" :min="0" controls-position="right" style="width: 100%" />
                </el-form-item>
                <el-form-item label="是否唯一" prop="isUnique">
                    <el-radio-group v-model="form.isUnique">
                        <el-radio :label="1">是</el-radio>
                        <el-radio :label="0">否</el-radio>
                    </el-radio-group>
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
import { listModelColumn, getModelColumn, delModelColumn, updateModelColumn, addModelColumn, updateModelColumnSort } from "@/api/lowCode/model";
import { getCurrentInstance, reactive, ref, toRefs, onMounted, nextTick } from "vue";
import Sortable from 'sortablejs';
import { Rank } from '@element-plus/icons-vue';
import { useRoute, useRouter } from "vue-router";
import { parseTime } from '@/utils/huidiandian'
import { useDict } from "@/utils/dict";
import { pinyin } from 'pinyin-pro';

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const { lc_component_to_mysql_type, sys_lc_column_category } = useDict("lc_component_to_mysql_type", "sys_lc_column_category");

const columnList = ref([]);
const open = ref(false);
const loading = ref(true);
const rendering = ref(false); // 标记是否正在响应式数据赋值过程中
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

const REMOTE_DATA_COMPONENTS = ["select", "cascader", "checkbox", "radio", "tree-select", "transfer", "checkbox-group"];
const UPLOAD_COMPONENTS = ["upload", "image-upload"];

const { queryParams, form, rules } = toRefs(data);

/** 回退列表 */
function handleGoBack() {
    router.push({ path: '/lowCode/model' });
}

/** 查询字段列表 */
function getList(data) {
    loading.value = true;
    if (data) {
        queryParams.value.pageNum = data.page;
        queryParams.value.pageSize = data.limit;
    }
    const params = {
        page: queryParams.value.pageNum,
        size: queryParams.value.pageSize,
        tableId: queryParams.value.tableId,
        columnName: queryParams.value.columnName,
        columnComment: queryParams.value.columnComment,
        columnCategory: 'business'
    };
    listModelColumn(params).then(response => {
        rendering.value = true; // 开始赋值，忽略产生的事件
        columnList.value = response.data.records.filter(item => item.columnCategory === 'business');
        total.value = parseInt(response.data.total) || 0;
        loading.value = false;
        // 数据加载后，确保拖拽初始化
        nextTick(() => {
            initSortable();
            rendering.value = false; // 渲染完成，恢复正常
        });
    }).catch(error => {
        loading.value = false;
        rendering.value = false;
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
        columnCategory: 'business',
        dateFormat: 'YYYY-MM-DD',
        sortOrder: 0,
        isRequired: 0,
        isQuery: 0,
        isList: 1,
        isInsert: 1,
        isEdit: 1,
        isDetail: 1,
        isExport: 1,
        isImport: 1,
        isUnique: 0
    };
    proxy.resetForm("colRef");
}

/** 自动根据控件类型填充 SQL 类型 */
function handleComponentTypeChange(val) {
    const dict = lc_component_to_mysql_type.value.find(item => item.label === val);
    if (dict) {
        form.value.columnType = dict.value;
    }
}

/** 字段名称输入时自动生成物理名称 */
function handleCommentInput(val) {
    // 仅在新增模式（ID为空）且物理名称尚未由用户决定大规模修改前进行同步（或者简单点：新增模式下自动填充）
    if (form.value.id == null && val) {
        // 生成拼音首字母缩写，如 '标题' -> 'bt'
        const initials = pinyin(val, { pattern: 'first', type: 'array' }).join('').toLowerCase();
        // 过滤非英文字符
        let safeInitials = initials.replace(/[^a-z0-9]/g, '');
        form.value.columnName = safeInitials;
    }
}

/** 新增按钮操作 */
function handleAdd() {
    reset();
    form.value.tableId = tableIdParam.value;
    open.value = true;
    title.value = "新增字段模型";
}

/** 跳转到分类配置页面 */
function handleEditCategory(row) {
    let categoryType = '';
    if (row.sourceUrl) {
        const match = row.sourceUrl.match(/categoryType=([^&]+)/);
        if (match) {
            categoryType = match[1];
        }
    }

    if (categoryType) {
        router.push({ path: '/system/tree', query: { categoryType: categoryType } });
    } else {
        proxy.$modal.msgWarning("无法找到类别标识，请先保存该字段配置");
    }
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

/** 状态修改 */
function handleStatusChange(row) {
    if (loading.value || rendering.value) return;
    updateModelColumn(row).then(response => {
        proxy.$modal.msgSuccess("更新成功");
    });
}

/** 拖拽排序 */
let sortableInstance = null;
function initSortable() {
    if (sortableInstance) {
        sortableInstance.destroy();
    }
    const el = proxy.$refs.dragTable?.$el.querySelector('.el-table__body-wrapper tbody');
    if (!el) return;
    sortableInstance = Sortable.create(el, {
        handle: ".drag-handler",
        ghostClass: 'sortable-ghost',
        animation: 150,
        onEnd: ({ newIndex, oldIndex }) => {
            if (newIndex === oldIndex) return;
            const targetRow = columnList.value.splice(oldIndex, 1)[0];
            columnList.value.splice(newIndex, 0, targetRow);
            const newList = columnList.value.map((item, index) => {
                return {
                    id: item.id,
                    sortOrder: (queryParams.value.pageNum - 1) * queryParams.value.pageSize + index + 1
                };
            });
            updateModelColumnSort(newList).then(() => {
                proxy.$modal.msgSuccess("排序更新成功");
                getList();
            });
        }
    });
}

onMounted(() => {
    initSortable();
});

getList();
</script>
