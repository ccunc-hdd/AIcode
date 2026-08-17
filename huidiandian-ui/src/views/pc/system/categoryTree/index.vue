<template>
    <div class="app-container">
        <el-row :gutter="20">
            <!-- 分类树 -->
            <el-col :span="4" :xs="24">
                <div class="head-container">
                    <el-input v-model="categoryName" placeholder="请输入节点名称" clearable prefix-icon="Search"
                        style="margin-bottom: 20px" />
                </div>
                <div class="head-container">
                    <el-tree :data="categoryTreeOptions" :props="{ children: 'children' }"
                        :expand-on-click-node="false" :filter-node-method="filterNode" ref="categoryTreeRefLeft"
                        node-key="id" highlight-current default-expand-all @node-click="handleNodeClick" />
                </div>
            </el-col>

            <!-- 分类列表 -->
            <el-col :span="20" :xs="24">
                <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="lc-query-form">
                    <el-form-item prop="categoryType">
                        <el-input v-model="queryParams.categoryType" placeholder="请输入类别类型" clearable
                            @keyup.enter="handleQuery" />
                    </el-form-item>
                    <el-form-item prop="nodeName">
                        <el-input v-model="queryParams.nodeName" placeholder="请输入节点名称" clearable
                            @keyup.enter="handleQuery" />
                    </el-form-item>
                </el-form>

                <div class="lc-operation-toolbar mb8">
                    <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
                    <el-button icon="Refresh" @click="resetQuery">重置</el-button>
                    <el-button type="primary" plain icon="Plus" @click="handleAdd">添加</el-button>
                    <el-button type="success" plain icon="Edit" :disabled="single"
                        @click="handleUpdate(selectedRows[0])">修改</el-button>
                    <el-button type="danger" plain icon="Delete" :disabled="single"
                        @click="handleDelete(selectedRows[0])">删除</el-button>
                    <el-button type="info" plain icon="Sort" @click="toggleExpandAll">展开/折叠</el-button>
                    <el-button type="danger" plain icon="Refresh" @click="handleRefreshCache">刷新缓存</el-button>
                    <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
                </div>

                <el-table ref="rowSelectionTableRef" v-if="refreshTable" v-loading="loading" :data="categoryTreeList" row-key="id"
                    style="width: 100%" @selection-change="handleSelectionChange" @row-click="handleTableRowClick"
                    :default-expand-all="isExpandAll"
                    :tree-props="{ children: 'children', hasChildren: 'hasChildren' }">
                    <el-table-column type="selection" width="55" align="left" />
                    <el-table-column type="index" label="序号" width="70" align="left" />
                    <el-table-column prop="label" label="节点名称" width="260"></el-table-column>
                    <el-table-column prop="type" label="类别标识" width="150"></el-table-column>
                    <el-table-column prop="value" label="节点值" width="150"></el-table-column>
                    <el-table-column prop="sort" label="排序" width="100"></el-table-column>
                    <el-table-column label="操作" align="left" class-name="small-padding fixed-width">
                        <template #default="scope">
                            <el-button link type="primary" icon="Plus" @click="handleAdd(scope.row)">增加</el-button>
                        </template>
                    </el-table-column>
                </el-table>

                <!-- 添加或修改类别对话框 -->
                <el-dialog :title="title" v-model="open" width="600px" append-to-body>
                    <el-form ref="categoryTreeRef" :model="form" :rules="rules" label-width="100px">
                        <el-row>
                            <el-col :span="24" v-if="form.parentId !== 0">
                                <el-form-item label="上级分类" prop="parentId">
                                    <el-tree-select v-model="form.parentId" :data="categoryTreeOptions"
                                        :props="{ value: 'id', children: 'children' }" value-key="id"
                                        placeholder="选择上级分类" check-strictly />
                                </el-form-item>
                            </el-col>
                            <el-col :span="12">
                                <el-form-item label="类别标识" prop="categoryType">
                                    <el-input v-model="form.categoryType" placeholder="大类区分标识(必填)" />
                                </el-form-item>
                            </el-col>
                            <el-col :span="12">
                                <el-form-item label="节点名称" prop="nodeName">
                                    <el-input v-model="form.nodeName" placeholder="请输入节点名称" />
                                </el-form-item>
                            </el-col>
                            <el-col :span="12">
                                <el-form-item label="节点值" prop="nodeValue">
                                    <el-input v-model="form.nodeValue" placeholder="请输入节点值" />
                                </el-form-item>
                            </el-col>
                            <el-col :span="12">
                                <el-form-item label="显示排序" prop="orderNum">
                                    <el-input-number v-model="form.orderNum" controls-position="right" :min="0" />
                                </el-form-item>
                            </el-col>
                            <el-col :span="12">
                                <el-form-item label="状态" prop="status">
                                    <el-radio-group v-model="form.status">
                                        <el-radio v-for="dict in sys_normal_disable" :key="dict.value"
                                            :label="dict.value">{{ dict.label
                                            }}</el-radio>
                                    </el-radio-group>
                                </el-form-item>
                            </el-col>
                            <el-col :span="24">
                                <el-form-item label="扩展JSON" prop="extData">
                                    <el-input v-model="form.extData" type="textarea" placeholder="JSON对象扩展用" />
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
            </el-col>
        </el-row>
    </div>
</template>

<script setup name="CategoryTree">
import { listCategoryTree, getCategoryTree, delCategoryTree, addCategoryTree, updateCategoryTree, refreshCache } from "@/api/system/categoryTree";
import { getCurrentInstance, reactive, ref, toRefs, watch, nextTick } from "vue";
import { useRoute } from "vue-router";
import { useTableRowSelection } from "@/utils/tableRowSelection";

const { rowSelectionTableRef, handleTableRowClick } = useTableRowSelection();
const route = useRoute();
const { proxy } = getCurrentInstance();
const { sys_normal_disable } = proxy.useDict('sys_normal_disable');

const categoryTreeList = ref([]);
const categoryTreeOptions = ref([]);
const open = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const selectedRows = ref([]);
const single = ref(true);
const multiple = ref(true);
const title = ref("");
const categoryName = ref("");
const isExpandAll = ref(true);
const refreshTable = ref(true);

const data = reactive({
    form: {},
    queryParams: {
        parentId: undefined,
        categoryType: route.query.categoryType || undefined,
        nodeName: undefined,
        status: undefined
    },
    rules: {
        parentId: [
            { required: true, message: "上级类别不能为空", trigger: "blur" }
        ],
        categoryType: [
            { required: true, message: "类别标识不能为空", trigger: "blur" }
        ],
        nodeName: [
            { required: true, message: "节点名称不能为空", trigger: "blur" }
        ],
        orderNum: [
            { required: true, message: "显示排序不能为空", trigger: "blur" }
        ]
    }
});

const { queryParams, form, rules } = toRefs(data);

/** 查询列表 */
function getList() {
    loading.value = true;
    listCategoryTree(queryParams.value).then(response => {
        categoryTreeList.value = proxy.handleTree(response.data, "id");
        loading.value = false;
        // 联动选中左侧树
        if (route.query.id || queryParams.value.parentId) {
            const selectId = route.query.id || queryParams.value.parentId;
            nextTick(() => {
                proxy.$refs["categoryTreeRefLeft"].setCurrentKey(selectId);
            });
        }
    });
}

/** 查询下拉树结构 */
function getTreeselect() {
    listCategoryTree({ categoryType: queryParams.value.categoryType }).then(response => {
        categoryTreeOptions.value = [];
        const data = { id: 0, label: '顶级分类', children: [] };
        data.children = proxy.handleTree(response.data, "id");
        categoryTreeOptions.value.push(data);
    });
}

/** 树节点过滤 */
const filterNode = (value, data) => {
    if (!value) return true;
    return data.label.indexOf(value) !== -1;
};

/** 节点单击事件 */
function handleNodeClick(data) {
    if (data.id === 0) {
        queryParams.value.parentId = undefined;
    } else {
        queryParams.value.parentId = data.id;
    }
    handleQuery();
}

/** 监听树节点过滤 */
watch(categoryName, val => {
    proxy.$refs["categoryTreeRefLeft"].filter(val);
});

/** 监听路由变化，支持联动 */
watch(() => route.query, (newQuery) => {
    if (newQuery.categoryType || newQuery.id) {
        queryParams.value.categoryType = newQuery.categoryType;
        if (newQuery.id) {
            queryParams.value.parentId = newQuery.id;
        }
        handleQuery();
        getTreeselect();
    }
}, { deep: true });

/** 取消按钮 */
function cancel() {
    open.value = false;
    reset();
}

/** 表单重置 */
function reset() {
    form.value = {
        id: undefined,
        parentId: 0,
        categoryType: queryParams.value.categoryType || undefined,
        nodeName: undefined,
        nodeValue: undefined,
        orderNum: 0,
        status: "0",
        extData: undefined
    };
    proxy.resetForm("categoryTreeRef");
}

/** 搜索按钮操作 */
function handleQuery() {
    getList();
}

/** 重置按钮操作 */
function resetQuery() {
    proxy.resetForm("queryRef");
    handleQuery();
}

/** 新增按钮操作 */
function handleAdd(row) {
    reset();
    getTreeselect();
    if (row != null && row.id) {
        form.value.parentId = row.id;
        form.value.categoryType = row.type;
    } else {
        form.value.parentId = 0;
    }
    open.value = true;
    title.value = "添加树形类别";
}

/** 展开/折叠操作 */
function toggleExpandAll() {
    refreshTable.value = false;
    isExpandAll.value = !isExpandAll.value;
    nextTick(() => {
        refreshTable.value = true;
    });
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
    selectedRows.value = selection;
    ids.value = selection.map(item => item.id);
    single.value = selection.length != 1;
    multiple.value = !selection.length;
}

/** 修改按钮操作 */
function handleUpdate(row) {
    reset();
    getTreeselect();
    getCategoryTree(row.id).then(response => {
        form.value = response.data;
        open.value = true;
        title.value = "修改树形类别";
    });
}

/** 提交按钮 */
function submitForm() {
    proxy.$refs["categoryTreeRef"].validate(valid => {
        if (valid) {
            if (form.value.id != undefined) {
                updateCategoryTree(form.value).then(response => {
                    proxy.$modal.msgSuccess("修改成功");
                    open.value = false;
                    getList();
                    getTreeselect();
                });
            } else {
                addCategoryTree(form.value).then(response => {
                    proxy.$modal.msgSuccess("新增成功");
                    open.value = false;
                    getList();
                    getTreeselect();
                });
            }
        }
    });
}

/** 删除按钮操作 */
function handleDelete(row) {
    proxy.$modal.confirm('是否确认删除名称为"' + row.name + '"的数据项？').then(function () {
        return delCategoryTree(row.id);
    }).then(() => {
        getList();
        getTreeselect();
        proxy.$modal.msgSuccess("删除成功");
    }).catch(() => { });
}

/** 刷新缓存按钮操作 */
function handleRefreshCache() {
    refreshCache().then(() => {
        proxy.$modal.msgSuccess("刷新成功");
        getList();
        getTreeselect();
    });
}

getTreeselect();
getList();
</script>
