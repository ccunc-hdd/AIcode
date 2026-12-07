<template>
    <div class="app-container">
        <el-row :gutter="20">
            <!-- 部门树 -->
            <el-col :span="4" :xs="24">
                <div class="head-container">
                    <el-input v-model="categoryName" placeholder="请输入分类名称" clearable prefix-icon="Search"
                        style="margin-bottom: 20px" />
                </div>
                <div class="head-container">
                    <el-tree :data="categoryOptions" :props="{ children: 'children' }"
                        :expand-on-click-node="false" :filter-node-method="filterNode" ref="categoryTreeRef"
                        node-key="id" highlight-current default-expand-all @node-click="handleNodeClick" />
                </div>
            </el-col>

            <!-- 数据列 -->
            <el-col :span="20" :xs="24">
                <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="lc-query-form">
                    <el-form-item prop="tableName">
                        <el-input v-model="queryParams.tableName" placeholder="请输入物理表名" clearable
                            @keyup.enter="handleQuery" />
                    </el-form-item>
                    <el-form-item prop="moduleName">
                        <el-input v-model="queryParams.moduleName" placeholder="请输入业务模块名" clearable
                            @keyup.enter="handleQuery" />
                    </el-form-item>
                    <el-form-item prop="tableComment">
                        <el-input v-model="queryParams.tableComment" placeholder="请输入表描述" clearable
                            @keyup.enter="handleQuery" />
                    </el-form-item>
                </el-form>

                <div class="lc-operation-toolbar mb8">
                    <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
                    <el-button icon="Refresh" @click="resetQuery">重置</el-button>
                    <el-button type="primary" plain icon="Plus" @click="handleAdd"
                        v-hasPermi="['lowcode:model:add']">添加</el-button>
                    <el-button type="success" plain icon="Edit" :disabled="single"
                        @click="handleUpdate(selectedRows[0])" v-hasPermi="['lowcode:model:edit']">修改</el-button>
                    <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete"
                        v-hasPermi="['lowcode:model:remove']">删除</el-button>
                    <el-button type="primary" plain icon="View" :disabled="single"
                        @click="handleViewColumns(selectedRows[0])"
                        v-if="checkPermi(['lowcode:column:query'])">字段维护</el-button>
                    <el-button type="primary" plain icon="View" :disabled="single"
                        @click="handleViewVisualColumns(selectedRows[0])"
                        v-if="checkPermi(['lowcode:column:query'])">可视化字段维护</el-button>
                    <el-button type="primary" plain icon="Document" :disabled="single"
                        @click="handleViewDynamicPage(selectedRows[0])"
                        v-if="checkPermi(['lowcode:design:list'])">动态页面管理</el-button>
                    <el-button type="warning" plain icon="Grid" :disabled="single"
                        @click="handleOpenVisualizationList(selectedRows[0])">可视化页面</el-button>
                    <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
                </div>

                <el-table ref="rowSelectionTableRef" v-loading="loading" :data="modelList" style="width: 100%"
                    @selection-change="handleSelectionChange" @row-click="handleTableRowClick">
                    <el-table-column type="selection" width="55" align="left" />
                    <el-table-column type="index" label="序号" width="70" align="center" />
                    <el-table-column label="业务模块" align="left" prop="moduleName" :show-overflow-tooltip="true">
                        <template #default="scope">
                            <el-button link type="primary" @click="handleUpdate(scope.row)">{{ scope.row.moduleName
                                }}</el-button>
                        </template>
                    </el-table-column>
                    <el-table-column label="物理表名(tablename)" align="left" prop="tableName" width="220"
                        :show-overflow-tooltip="true" />
                    <el-table-column label="模型描述" align="left" prop="tableComment" width="220"
                        :show-overflow-tooltip="true" />
                    <el-table-column label="绑定流程" align="center" prop="flowCode" width="140"
                        :show-overflow-tooltip="true">
                        <template #default="scope">
                            <span>{{ scope.row.flowCode || '未绑定' }}</span>
                        </template>
                    </el-table-column>
                    <el-table-column label="工作流" align="center" prop="isWorkflowEnabled" width="110">
                        <template #default="scope">
                            <el-tag :type="scope.row.isWorkflowEnabled === '1' ? 'success' : 'info'">
                                {{ scope.row.isWorkflowEnabled === '1' ? '已启用' : '未启用' }}
                            </el-tag>
                        </template>
                    </el-table-column>
                    <el-table-column label="创建时间" align="left" prop="createTime" width="160">
                        <template #default="scope">
                            <span>{{ parseTime(scope.row.createTime) }}</span>
                        </template>
                    </el-table-column>
                    <el-table-column label="操作" align="center" width="220" class-name="small-padding fixed-width">
                        <template #default="scope">
                            <el-button link type="primary" icon="View" @click.stop="handleViewColumns(scope.row)" v-if="checkPermi(['lowcode:column:query'])">字段</el-button>
                            <el-button link type="primary" icon="Edit" @click.stop="handleUpdate(scope.row)" v-hasPermi="['lowcode:model:edit']">修改</el-button>
                            <el-button link type="danger" icon="Delete" @click.stop="handleDelete(scope.row)" v-hasPermi="['lowcode:model:remove']">删除</el-button>
                        </template>
                    </el-table-column>
                </el-table>

                <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
                    v-model:limit="queryParams.pageSize" @pagination="getList" />

                <!-- 添加或修改模型表对话框 -->
                <el-dialog :title="title" v-model="open" width="500px" append-to-body>
                    <el-form ref="modelRef" :model="form" :rules="rules" label-width="100px">
                        <el-form-item label="归属分类" prop="categoryId">
                            <el-tree-select v-model="form.categoryId" :data="categoryOptions"
                                :props="{ value: 'id', children: 'children' }" value-key="id"
                                placeholder="选择所属分类" check-strictly />
                        </el-form-item>
                        <el-form-item label="业务模块" prop="moduleName">
                            <el-input v-model="form.moduleName" placeholder="请输入业务模块名(如system)"
                                @input="handleModuleInput" />
                        </el-form-item>
                        <el-form-item label="物理名称" prop="tableName">
                            <el-input v-model="form.tableName" placeholder="请输入表名称(模块名拼音前缀)"
                                :disabled="form.id != null" />
                        </el-form-item>
                        <el-form-item label="描述备注" prop="tableComment">
                            <el-input v-model="form.tableComment" type="textarea" placeholder="请输入描述内容" />
                        </el-form-item>
                        <el-form-item label="启用工作流" prop="isWorkflowEnabled">
                            <el-switch v-model="form.isWorkflowEnabled" active-value="1" inactive-value="0" @change="handleWorkflowChange" />
                        </el-form-item>
                        <el-form-item label="关联流程" prop="flowCode" v-if="form.isWorkflowEnabled === '1'">
                            <el-input v-model="form.flowCode" placeholder="请选择流程编码" readonly>
                                <template #append>
                                    <el-button icon="Search" @click="handleSelectFlow" />
                                </template>
                            </el-input>
                        </el-form-item>
                        <el-form-item label="选项卡位置" prop="tabPosition">
                            <el-select v-model="form.tabPosition" style="width:100%">
                                <el-option label="上方" value="top" />
                                <el-option label="右侧" value="right" />
                                <el-option label="下方" value="bottom" />
                                <el-option label="左侧" value="left" />
                            </el-select>
                        </el-form-item>
                    </el-form>
                    <template #footer>
                        <div class="dialog-footer">
                            <el-button type="primary" @click="submitForm">确 定</el-button>
                            <el-button @click="cancel">取 消</el-button>
                        </div>
                    </template>
                </el-dialog>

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
            </el-col>
        </el-row>
    </div>
</template>

<script setup name="ModelList">
import { listModelTable, getModelTable, delModelTable, updateModelTable, addModelTable } from "@/api/lowCode/model";
import { listPage, addPage } from "@/api/lowCode/page";
import { listCategoryTree } from "@/api/system/categoryTree";
import { listDefinition } from "@/api/flow/definition";
import { checkPermi } from "@/utils/permission";
import { getCurrentInstance, reactive, ref, toRefs, watch } from "vue";
import { useRouter } from "vue-router";
import { parseTime, getAppPath } from '@/utils/huidiandian'
import { pinyin } from 'pinyin-pro';
import { ElMessageBox } from 'element-plus';
import { useTableRowSelection } from "@/utils/tableRowSelection";


const { rowSelectionTableRef, handleTableRowClick } = useTableRowSelection();
const { proxy } = getCurrentInstance();
const router = useRouter();

const modelList = ref([]);
const categoryOptions = ref([]);
const flowOptions = ref([]);
const open = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const selectedRows = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");
const categoryName = ref("");

const data = reactive({
    form: {},
    queryParams: {
        pageNum: 1,
        pageSize: 10,
        tableName: undefined,
        moduleName: undefined,
        tableComment: undefined,
        categoryId: undefined
    },
    rules: {
        categoryId: [
            { required: true, message: "所属分类不能为空", trigger: "blur" }
        ],
        moduleName: [
            { required: true, message: "业务模块名不能为空", trigger: "blur" }
        ],
        tableName: [
            { required: true, message: "表名称不能为空", trigger: "blur" }
        ],
        tableComment: [
            { required: true, message: "表描述不能为空", trigger: "blur" }
        ]
    }
});

const { queryParams, form, rules } = toRefs(data);

/** 查询分类树 */
function getCategoryTree() {
    listCategoryTree({ categoryType: 'module_type' }).then(response => {
        categoryOptions.value = proxy.handleTree(response.data, "id");
    });
}

/** 查询发布流程列表 */
function getFlowList() {
    flowLoading.value = true;
    listDefinition({ ...flowQueryParams, isPublish: 1 }).then(response => {
        flowList.value = response.rows;
        flowTotal.value = response.total;
        flowLoading.value = false;
    });
}

/** 筛选树节点 */
const filterNode = (value, data) => {
    if (!value) return true;
    return data.label.indexOf(value) !== -1;
};

/** 节点单击事件 */
function handleNodeClick(data) {
    queryParams.value.categoryId = data.id;
    handleQuery();
}

/** 监控树搜索过滤 */
watch(categoryName, val => {
    proxy.$refs["categoryTreeRef"].filter(val);
});

/** 查询模型列表 */
function getList() {
    loading.value = true;
    const params = {
        page: queryParams.value.pageNum,
        size: queryParams.value.pageSize,
        tableName: queryParams.value.tableName,
        moduleName: queryParams.value.moduleName,
        tableComment: queryParams.value.tableComment,
        categoryId: queryParams.value.categoryId
    };
    listModelTable(params).then(response => {
        const dataObj = response.data || response;
        modelList.value = Array.isArray(dataObj.records) ? dataObj.records : [];

        const totalRaw = dataObj.total !== undefined ? dataObj.total : 0;
        total.value = typeof totalRaw === 'object' ? 0 : Number(totalRaw);

        loading.value = false;
    }).catch(error => {
        console.error("listModelTable error:", error);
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
        categoryId: undefined,
        tableName: undefined,
        moduleName: undefined,
        tableComment: undefined,
        flowCode: undefined,
        isWorkflowEnabled: "0",
        tabPosition: "top"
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
    queryParams.value.categoryId = undefined;
    proxy.$refs.categoryTreeRef?.setCurrentKey(null);
    handleQuery();
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
    ids.value = selection.map(item => item.id);
    selectedRows.value = selection;
    single.value = selection.length != 1;
    multiple.value = !selection.length;
}

/** 新增按钮操作 */
function handleAdd() {
    reset();
    getCategoryTree();
    getFlowList();
    open.value = true;
    title.value = "添加模型表";
}

/** 模块名称输入联动生成物理表名 */
function handleModuleInput(value) {
    if (form.value.id == null && value) {
        // 取首字母, 如 '系统管理' -> 'xtgl'
        const initials = pinyin(value, { pattern: 'first', type: 'array' }).join('').toLowerCase();
        // 过滤非英文字符并用下划线拼接
        let safeInitials = initials.replace(/[^a-z0-9]/g, '');
        if (safeInitials) {
            form.value.tableName = 'lc_' + safeInitials;
        } else {
            form.value.tableName = '';
        }
    }
}

/** 启用工作流开关切换事件 */
function handleWorkflowChange(value) {
    if (value === '0') {
        form.value.flowCode = undefined;
    }
}

const flowOpen = ref(false);
const flowLoading = ref(false);
const flowList = ref([]);
const flowTotal = ref(0);
const flowQueryParams = reactive({
    pageNum: 1,
    pageSize: 10,
    flowCode: undefined,
    flowName: undefined
});

/** 打开流程选择弹窗 */
function handleSelectFlow() {
    flowOpen.value = true;
    getFlowList();
}

/** 选中流程 */
function handleFlowSelected(row) {
    form.value.flowCode = row.flowCode;
    flowOpen.value = false;
}

/** 修改按钮操作 */
function handleUpdate(row) {
    reset();
    getCategoryTree();
    getFlowList();
    const id = row.id || ids.value;
    getModelTable(id).then(response => {
        form.value = response.data;
        open.value = true;
        title.value = "修改模型表备注属性";
    });
}

/** 查看下属列视图 */
function handleViewColumns(row) {
    router.push(getAppPath("/columns/model/column/" + row.id));
}

/** 查看可视化字段维护 */
function handleViewVisualColumns(row) {
  router.push(getAppPath("/columns/model/visualColumn/" + row.id));
}

/** 查看低代码页面列表 */
function handleViewPage(row) {
    if (!row.id) return;
    router.push({ path: getAppPath("/lowCode/lowCodeList"), query: { modelId: row.id } });
}


/** 查看动态页面列表 */
function handleViewDynamicPage(row) {
    if (!row.id) return;
    router.push({ path: getAppPath("/lowcode/dynamicPage"), query: { modelId: row.id } });
}

/** 打开可视化页面管理列表 */
function handleOpenVisualizationList(row) {
    const targetRow = row || selectedRows.value[0];
    const query = targetRow?.id ? { moduleId: targetRow.id } : {};
    router.push({ path: '/visualization/list', query });
}

/** 打开可视化页面设计器 */
function handleOpenVisualization(row) {
    const targetRow = row || selectedRows.value[0];
    if (!targetRow?.id) {
        proxy.$modal.msgWarning("请选择要进行设计的业务模块");
        return;
    }
    const url = `/visualization/design?moduleId=${encodeURIComponent(targetRow.id)}`;
    window.open(url, '_blank');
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
            } else {
                addModelTable(form.value).then(response => {
                    proxy.$modal.msgSuccess("新增成功");
                    open.value = false;
                    getList();
                });
            }
        }
    });
}

/** 删除按钮操作 */
async function handleDelete(row) {
    const delIds = row?.id || ids.value.join(',');
    const moduleName = row?.moduleName || row?.tableName || delIds;
    try {
        const htmlContent = `
            <div style="font-size: 14px; color: #606266; line-height: 1.8;">
                <div style="margin-bottom: 12px; font-weight: bold; color: #303133;">请选择模块“${moduleName}”的删除方式：</div>
                <div style="margin-bottom: 12px;">
                    <label style="cursor: pointer; display: flex; align-items: flex-start; gap: 8px;">
                        <input type="radio" name="delType" value="logical" checked style="margin-top: 4px;" />
                        <div>
                            <span style="font-weight: bold; color: #409eff;">逻辑删除</span>
                            <span style="font-size: 12px; color: #909399; display: block;">仅将模块标记为已删除，保留数据库中的物理数据表及已有数据。</span>
                        </div>
                    </label>
                </div>
                <div>
                    <label style="cursor: pointer; display: flex; align-items: flex-start; gap: 8px;">
                        <input type="radio" name="delType" value="physical" style="margin-top: 4px;" />
                        <div>
                            <span style="font-weight: bold; color: #f56c6c;">物理删除</span>
                            <span style="font-size: 12px; color: #909399; display: block;">同时删除模块配置并在数据库中物理删掉数据表（DROP TABLE，不可恢复）。</span>
                        </div>
                    </label>
                </div>
            </div>
        `;

        await ElMessageBox.confirm(htmlContent, '确认删除', {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            dangerouslyUseHTMLString: true,
            type: 'warning'
        });

        const checkedRadio = document.querySelector('input[name="delType"]:checked');
        const deleteType = checkedRadio ? checkedRadio.value : 'logical';
        const isPhysical = deleteType === 'physical';

        await delModelTable(delIds, isPhysical);
        getList();
        proxy.$modal.msgSuccess("删除成功");
    } catch (e) {
        if (e !== 'cancel') {
            console.error("删除模块失败", e);
        }
    }
}


getCategoryTree();
getList();
</script>
