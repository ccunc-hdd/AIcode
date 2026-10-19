<template>
    <div class="app-container">
        <el-row :gutter="12">
            <!-- 左侧：筛选条件树（适配终端 / 功能范围） -->
            <el-col :span="4" class="lc-filter-side">
                <el-tree :data="filterTreeData" node-key="id" default-expand-all :expand-on-click-node="false"
                    class="lc-filter-tree" @node-click="handleFilterNodeClick">
                    <template #default="{ data }">
                        <div class="lc-filter-card"
                            :class="{
                                'is-group': !data.value,
                                'is-active': data.value ? activeFilterKeys[data.field] === data.id : activeGroupKey === data.id
                            }">
                            {{ data.label }}
                        </div>
                    </template>
                </el-tree>
            </el-col>
            <!-- 右侧：列表查询条件与数据列表 -->
            <el-col :span="20">
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="lc-query-form">
            <el-form-item prop="pageCode" style="display: none;">
                <el-input v-model="queryParams.pageCode" placeholder="请输入页面编码" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item prop="pageName">
                <el-input v-model="queryParams.pageName" placeholder="请输入页面名称" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item prop="pageCategory">
                <el-tree-select v-model="queryParams.pageCategory" :data="categoryOptions"
                    :props="{ children: 'children' }" value-key="id" placeholder="请选择分类" check-strictly
                    clearable />
            </el-form-item>
            <el-form-item prop="pageFunctionType">
                <el-tree-select v-model="queryParams.pageFunctionType" :data="pageFuncOptions"
                    :props="{ children: 'children' }" value-key="id" placeholder="请选择功能" check-strictly
                    clearable />
            </el-form-item>
            <el-form-item prop="terminalType" style="display: none;">
                <el-select v-model="queryParams.terminalType" placeholder="请选择终端" clearable>
                    <el-option label="电脑端" value="pc" />
                    <el-option label="移动端" value="mobile" />
                </el-select>
            </el-form-item>
            <el-form-item prop="pageScope" style="display: none;">
                <el-select v-model="queryParams.pageScope" placeholder="请选择功能范围" clearable>
                    <el-option label="管理端" value="admin" />
                    <el-option label="游客端" value="visitor" />
                    <el-option label="用户端" value="user" />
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
                    v-hasPermi="['lowcode:dynamicPage:add']">新增页面</el-button>
            </el-col>
            <el-col :span="1.5">
                <el-button type="warning" plain icon="Document" @click="handleShowGenDialog"
                    v-if="queryParams.modelId" v-hasPermi="['lowcode:model:edit']">生成默认页面</el-button>
            </el-col>
            <el-col :span="1.5">
                <el-button type="primary" plain icon="Cpu" :class="{ 'lc-action-off': !isSingleSelected }"
                    @click="handleToolbarWrite">代码编写</el-button>
            </el-col>
            <el-col :span="1.5">
                <el-button type="primary" plain icon="Edit" :class="{ 'lc-action-off': !isSingleSelected }"
                    @click="handleToolbarEdit">源码编辑</el-button>
            </el-col>
            <el-col :span="1.5">
                <el-button type="primary" plain icon="Document" :class="{ 'lc-action-off': !isSingleSelected }"
                    @click="handleToolbarVersion">历史版本</el-button>
            </el-col>
            <el-col :span="1.5">
                <el-button type="primary" plain icon="CopyDocument" :class="{ 'lc-action-off': !isSingleSelected }"
                    @click="handleToolbarCopy">复制页面</el-button>
            </el-col>
            <el-col :span="1.5">
                <el-button type="danger" plain icon="Delete" :class="{ 'lc-action-off': isNoneSelected }"
                    @click="handleToolbarDelete">删除页面</el-button>
            </el-col>
            <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </el-row>

        <el-table class="lc-page-table" v-loading="loading" :data="pageList" @selection-change="handleSelectionChange">
            <el-table-column type="selection" width="55" align="center" />
            <el-table-column label="页面编码" width="150" align="center" prop="pageCode" show-overflow-tooltip />
            <el-table-column label="页面名称" min-width="160" align="center" prop="pageName" show-overflow-tooltip />
            <el-table-column label="终端" width="90" align="center" prop="terminalType">
                <template #default="scope">
                    <el-tag :type="scope.row.terminalType === 'pc' ? 'info' : 'warning'">
                        {{ scope.row.terminalType === 'pc' ? '电脑端' : '移动端' }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column label="功能范围" width="90" align="center">
                <template #default="scope">
                    <el-tag :type="pageScopeOf(scope.row).type">{{ pageScopeOf(scope.row).name }}</el-tag>
                </template>
            </el-table-column>
            <el-table-column label="分类" width="130" align="center" prop="categoryName" />
            <el-table-column label="功能类型" width="100" align="center" prop="pageFunctionTypeName" />
            <el-table-column label="页面状态" width="100" align="center" prop="status">
                <template #default="scope">
                    <el-tag :type="scope.row.status === '0' ? 'success' : 'danger'">
                        {{ scope.row.status === '0' ? '正常' : '停用' }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column v-if="false" label="创建时间" align="center" prop="createTime" width="180"
                class-name="lc-hidden-column">
                <template #default="scope">
                    <span>{{ parseTime(scope.row.createTime) }}</span>
                </template>
            </el-table-column>
            <el-table-column label="定制保护" width="90" align="center">
                <template #default="scope">
                    <el-switch :model-value="scope.row.isCustomized === '1'"
                        v-hasPermi="['lowcode:dynamicPage:edit']"
                        @change="(val) => handleToggleCustomized(scope.row, val)" />
                </template>
            </el-table-column>
            <el-table-column label="操作" width="240" align="center" class-name="small-padding fixed-width lc-op-cell">
                <template #default="scope">
                    <el-button link type="primary" icon="RefreshRight" @click="handleRegenerate(scope.row)"
                        v-hasPermi="['lowcode:model:edit']">生成</el-button>
                    <el-button link type="primary" icon="Position" @click="handlePublish(scope.row)">编译</el-button>
                    <el-button link type="primary" icon="View" @click="handlePreview(scope.row)">预览</el-button>
                </template>
            </el-table-column>
        </el-table>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize" @pagination="getList" />
            </el-col>
        </el-row>

        <!-- 编辑 Vue 源码对话框 -->
        <el-dialog :title="title" v-model="open" width="1000px" append-to-body>
            <el-form ref="pageRef" :model="form" :rules="rules" label-width="100px">
                <el-row>
                    <el-col :span="12">
                        <el-form-item label="页面编码" prop="pageCode">
                            <el-input v-model="form.pageCode" placeholder="如: dynamicDemo" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="页面名称" prop="pageName">
                            <el-input v-model="form.pageName" placeholder="如: 动态测试页面" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="页面分类" prop="pageCategory">
                            <el-tree-select v-model="form.pageCategory" :data="categoryOptions"
                                :props="{ children: 'children' }" value-key="id" placeholder="请选择分类"
                                check-strictly clearable style="width: 100%" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="功能类型" prop="pageFunctionType">
                            <el-tree-select v-model="form.pageFunctionType" :data="pageFuncOptions"
                                :props="{ children: 'children' }" value-key="id" placeholder="请选择功能类型"
                                check-strictly clearable style="width: 100%" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="终端类型" prop="terminalType">
                            <el-select v-model="form.terminalType" placeholder="请选择终端" style="width: 100%">
                                <el-option label="电脑端" value="pc" />
                                <el-option label="移动端" value="mobile" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                    <el-col :span="24">
                        <el-form-item label="Vue源码" prop="vueSource">
                            <MonacoEditor v-model="form.vueSource" language="html" height="500px" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="24">
                        <el-form-item label="状态">
                            <el-radio-group v-model="form.status">
                                <el-radio label="0">正常</el-radio>
                                <el-radio label="1">停用</el-radio>
                            </el-radio-group>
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

        <!-- 选择生成类型对话框 -->
        <el-dialog title="选择生成页面类型" v-model="genOpen" width="400px" append-to-body>
            <el-form label-width="100px">
                <el-form-item label="生成类型">
                    <el-checkbox-group v-model="genForm.types">
                        <el-checkbox label="form">表单页</el-checkbox>
                        <el-checkbox label="list">列表页</el-checkbox>
                    </el-checkbox-group>
                </el-form-item>
                <el-form-item label="终端类型">
                    <el-checkbox-group v-model="genForm.terminals">
                        <el-checkbox label="pc">电脑端</el-checkbox>
                        <el-checkbox label="mobile">移动端</el-checkbox>
                    </el-checkbox-group>
                </el-form-item>
                <el-form-item label="详情页样式" v-if="genForm.types.includes('form')">
                    <el-checkbox-group v-model="genForm.detailPageStyles">
                        <el-checkbox label="normal">普通</el-checkbox>
                        <el-checkbox label="workbench">工作台</el-checkbox>
                    </el-checkbox-group>
                </el-form-item>
                <el-form-item label="功能范围">
                    <el-checkbox-group v-model="genForm.scopes">
                        <el-checkbox label="admin" disabled>管理端</el-checkbox>
                        <el-checkbox label="visitor">游客端</el-checkbox>
                        <el-checkbox label="user">用户端</el-checkbox>
                    </el-checkbox-group>
                    <div style="font-size: 12px; color: #909399; line-height: 1.6; width: 100%;">管理端固定生成；勾选游客端将按所选终端额外生成该模块的游客端列表页与表单页（移动端适配手机触屏，发布后经手机端门户壳渲染）；用户端暂不生成页面</div>
                </el-form-item>
            </el-form>
            <template #footer>
                <div class="dialog-footer">
                    <el-button type="primary" @click="handleRegenerateFormPage">确 定</el-button>
                    <el-button @click="genOpen = false">取 消</el-button>
                </div>
            </template>
        </el-dialog>

        <!-- 发布对话框 -->
        <el-dialog title="发布新版本" v-model="publishOpen" width="500px" append-to-body>
            <el-form ref="publishRef" :model="publishForm" :rules="publishRules" label-width="120px">
                <el-form-item label="目标页面" prop="pageCode">
                    <el-input v-model="publishForm.pageCode" disabled />
                </el-form-item>
                <el-form-item label="发布版本号" prop="versionNum">
                    <el-input v-model="publishForm.versionNum" placeholder="如: v1.0.0" />
                </el-form-item>
                <el-form-item label="绑定路由路径" prop="routePath">
                    <el-input v-model="publishForm.routePath" placeholder="系统自动生成" disabled />
                </el-form-item>
            </el-form>
            <template #footer>
                <div class="dialog-footer">
                    <el-button type="primary" @click="submitPublish" :loading="publishing">发 布</el-button>
                    <el-button @click="publishOpen = false">取 消</el-button>
                </div>
            </template>
        </el-dialog>


        <!-- 历史版本对话框 -->
        <el-dialog title="历史版本管理" v-model="versionOpen" width="800px" append-to-body>
            <el-table v-loading="versionLoading" :data="versionList">
                <el-table-column label="版本号" align="center" prop="versionNum" />
                <el-table-column label="产物路径" align="center" prop="modulePath" show-overflow-tooltip />
                <el-table-column label="发布时间" align="center" prop="createTime" width="180">
                    <template #default="scope">
                        <span>{{ parseTime(scope.row.createTime) }}</span>
                    </template>
                </el-table-column>
                <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
                    <template #default="scope">
                        <el-button link type="warning" icon="RefreshLeft"
                            @click="handleRollback(scope.row)">回退到此版本</el-button>
                    </template>
                </el-table-column>
            </el-table>
            <pagination v-show="versionTotal > 0" :total="versionTotal" v-model:page="versionQueryParams.pageNum"
                v-model:limit="versionQueryParams.pageSize" @pagination="getVersionList" />
        </el-dialog>
    </div>
</template>

<script setup name="DynamicPage">
import { ref, reactive, toRefs, computed, getCurrentInstance, onMounted, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { listPageSource, getPageSource, savePageSource, publishPageVersion, listPageVersions, rollbackPageVersion, getNextVersion, delPageSource, markPageCustomized } from "@/api/lowCode/dynamicPage";
import { getModelTable, listModelColumnWithParam, listModelTable } from "@/api/lowCode/model";
import { listWorkbench, getWorkbenchConfigJson } from "@/api/lowCode/workbench";
import request from '@/utils/request';
import { parseTime, getAppPath } from '@/utils/huidiandian';
import { ElMessageBox } from 'element-plus';


const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const pageList = ref([]);
const open = ref(false);
const publishOpen = ref(false);
const versionOpen = ref(false);
const publishing = ref(false);
const loading = ref(true);
const versionLoading = ref(false);
const showSearch = ref(true);
const total = ref(0);
const title = ref("");
const versionList = ref([]);
const versionTotal = ref(0);
const categoryOptions = ref([]);
const pageFuncOptions = ref([]);

/** 左侧筛选树：适配终端 / 功能范围（点击节点即按该维度筛选） */
/** 左侧筛选树各维度当前选中的节点：按字段分别记录，两个维度互不影响 */
const activeFilterKeys = ref({});
/** 当前点中的一级分组节点（适配终端 / 功能范围），用于一级节点高亮 */
const activeGroupKey = ref('');
const filterTreeData = [
    {
        id: 'terminal',
        label: '适配终端',
        field: 'terminalType',
        children: [
            { id: 'terminal:pc', label: '电脑端', field: 'terminalType', value: 'pc' },
            { id: 'terminal:mobile', label: '移动端', field: 'terminalType', value: 'mobile' }
        ]
    },
    {
        id: 'scope',
        label: '功能范围',
        field: 'pageScope',
        children: [
            { id: 'scope:admin', label: '管理端', field: 'pageScope', value: 'admin' },
            { id: 'scope:visitor', label: '游客端', field: 'pageScope', value: 'visitor' },
            { id: 'scope:user', label: '用户端', field: 'pageScope', value: 'user' }
        ]
    }
];
const currentPageCode = ref("");
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const genOpen = ref(false);
const genForm = reactive({
    types: ['form', 'list'],
    terminals: ['pc', 'mobile'],
    detailPageStyles: ['normal'],
    scopes: ['admin']
});

const data = reactive({
    form: {},
    publishForm: {},
    queryParams: {
        pageNum: 1,
        pageSize: 10,
        pageCode: undefined,
        pageName: undefined,
        modelId: undefined,
        terminalType: undefined,
        pageScope: undefined,
        pageCategory: undefined,
        pageFunctionType: undefined
    },
    versionQueryParams: {
        pageNum: 1,
        pageSize: 10
    },
    rules: {
        pageCode: [{ required: true, message: "页面编码不能为空", trigger: "blur" }],
        pageName: [{ required: true, message: "页面名称不能为空", trigger: "blur" }],
        vueSource: [{ required: true, message: "Vue源码不能为空", trigger: "blur" }]
    },
    publishRules: {
        versionNum: [{ required: true, message: "版本号不能为空", trigger: "blur" }],
        routePath: [{ required: true, message: "绑定路由不能为空", trigger: "blur" }]
    }
});

const { queryParams, versionQueryParams, form, publishForm, rules, publishRules } = toRefs(data);

/** 查询分类树列表 */
function getCategoryList() {
    request({
        url: '/system/categoryTree/tree',
        method: 'get',
        params: { categoryType: 'module_type' }
    }).then(res => {
        categoryOptions.value = res.data;
    });
}

/** 查询功能类型树列表 */
function getPageFuncList() {
    request({
        url: '/system/categoryTree/tree',
        method: 'get',
        params: { categoryType: 'page_func_type' }
    }).then(res => {
        pageFuncOptions.value = res.data;
    });
}

/** 查询列表 */
function getList() {
    loading.value = true;
    listPageSource(queryParams.value).then(response => {
        const list = response.rows || response.data?.records || response.data || [];
        const totalVal = response.total !== undefined ? response.total : (response.data?.total !== undefined ? response.data.total : (Array.isArray(list) ? list.length : 0));

        pageList.value = Array.isArray(list) ? list : [];
        total.value = Number(totalVal) || 0;
        loading.value = false;
    }).catch(err => {
        console.error("动态页面查询失败:", err);
        loading.value = false;
    });
}

/**
 * 页面功能范围标签
 * 功能范围是生成时的瞬态配置，未持久化到页面行；此处按生成器页面编码约定推断：
 * visitor- 前缀 = 游客端生成页（visitor-list/visitor-form）；user- 前缀预留用户端；其余默认为管理端页面
 */
function pageScopeOf(row) {
    const code = row.pageCode || '';
    if (code.startsWith('visitor-')) {
        return { name: '游客端', type: 'warning' };
    }
    if (code.startsWith('user-')) {
        return { name: '用户端', type: 'info' };
    }
    return { name: '管理端', type: 'primary' };
}

function cancel() {
    open.value = false;
    reset();
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
    selectedRows.value = selection || [];
    ids.value = selection.map(item => item.id);
    single.value = selection.length !== 1;
    multiple.value = !selection.length;
}

function reset() {
    form.value = {
        id: undefined,
        pageCode: undefined,
        pageName: undefined,
        vueSource: '<template>\n  <div>\n    <h1>Hello World</h1>\n  </div>\n</template>\n\n<script setup>\n<\/script>',
        status: "0",
        modelId: queryParams.value.modelId || (route.query.modelId ? String(route.query.modelId) : undefined),
        terminalType: "pc",
        pageCategory: undefined,
        pageFunctionType: undefined,
        pageType: "pageType"
    };
    proxy.resetForm("pageRef");
}

function handleQuery() {
    queryParams.value.pageNum = 1;
    getList();
}

function resetQuery() {
    proxy.resetForm("queryRef");
    activeFilterKeys.value = {};
    activeGroupKey.value = '';
    handleQuery();
}

/**
 * 左侧筛选树节点点击：
 * - 一级节点（适配终端 / 功能范围）：取消该维度已选中的查询条件，相当于该维度重置
 * - 二级节点：同一维度内单选（两个维度互不影响），重复点击同一节点则取消该维度筛选
 */
function handleFilterNodeClick(nodeData) {
    if (!nodeData.field) {
        return;
    }
    // 一级分组节点：点中即高亮，并清除该维度筛选条件
    if (!nodeData.value) {
        activeGroupKey.value = nodeData.id;
        queryParams.value[nodeData.field] = undefined;
        activeFilterKeys.value[nodeData.field] = '';
        handleQuery();
        return;
    }
    // 二级节点：选中自身，同时让其所属一级节点处于点中状态
    activeGroupKey.value = nodeData.id.split(':')[0];
    const clicked = activeFilterKeys.value[nodeData.field] === nodeData.id;
    activeFilterKeys.value[nodeData.field] = clicked ? '' : nodeData.id;
    queryParams.value[nodeData.field] = clicked ? undefined : nodeData.value;
    handleQuery();
}

function handleAdd() {
    reset();
    open.value = true;
    title.value = "新增动态页面源码";
}

onMounted(() => {
    if (route.query.modelId) {
        // 确保转换为原始字符串/数字，防止 Proxy 传递导致转换错误
        const mId = route.query.modelId;
        const rawMid = Array.isArray(mId) ? mId[0] : mId;
        queryParams.value.modelId = rawMid ? String(rawMid) : undefined;
    }
    getList();
    // 分类/功能类型树仅用于筛选项，延后加载避免与列表争抢首屏
    Promise.all([getCategoryList(), getPageFuncList()]);
});

/** 监听路由参数变化，处理从模型管理跳转或其他场景下的 modelId 变化 */
watch(() => route.query.modelId, (newVal) => {
    const rawMid = Array.isArray(newVal) ? newVal[0] : newVal;
    queryParams.value.modelId = rawMid ? String(rawMid) : undefined;
    handleQuery();
});

function handleUpdate(row) {
    reset();
    // Simply editing the row directly
    form.value = { ...row };
    open.value = true;
    title.value = "修改动态页面源码";
}

function submitForm() {
    proxy.$refs["pageRef"].validate(valid => {
        if (valid) {
            savePageSource(form.value).then(response => {
                proxy.$modal.msgSuccess("保存成功");
                open.value = false;
                getList();
            });
        }
    });
}

/** 发布操作 */
function handlePublish(row) {
    const moduleName = row.modelTableName || 'default';
    // 格式为 /dynamic/模块表名/页面名称
    let routePath = `/dynamic/${moduleName}/${row.pageCode}`;
    if (row.terminalType === 'mobile') {
        routePath = `/mobile${routePath}`;
    }

    publishForm.value = {
        pageCode: row.pageCode,
        versionNum: "", // fetch next
        routePath: routePath,
        terminalType: row.terminalType,
        modelId: row.modelId
    };
    publishOpen.value = true;
    getNextVersion({ pageCode: row.pageCode, terminalType: row.terminalType, modelId: row.modelId }).then(response => {
        publishForm.value.versionNum = response.data; // Backend returns nextVersion in 'data' field
    });
}

/** 历史版本查看 */
function handleVersionHistory(row) {
    versionQueryParams.value.pageCode = row.pageCode;
    versionQueryParams.value.terminalType = row.terminalType;
    versionQueryParams.value.modelId = row.modelId;
    versionQueryParams.value.pageNum = 1;
    versionOpen.value = true;
    getVersionList();
}

/** 查询版本列表 */
function getVersionList() {
    versionLoading.value = true;
    listPageVersions(versionQueryParams.value).then(response => {
        versionList.value = response.rows || [];
        versionTotal.value = response.total || 0;
        versionLoading.value = false;
    });
}

/** 回退版本 */
function handleRollback(row) {
    proxy.$modal.confirm(`确认要将页面回滚到版本 ${row.versionNum} 吗？`).then(function () {
        return rollbackPageVersion({
            pageCode: row.pageCode,
            versionNum: row.versionNum,
            terminalType: row.terminalType,
            modelId: row.modelId
        });
    }).then(() => {
        proxy.$modal.msgSuccess("回退成功，预览已生效");
        versionOpen.value = false;
    });
}

/** 标记/取消子应用定制：标记后套件升级/重装不再覆盖该页源码 */
function handleToggleCustomized(row, val) {
    const value = val ? '1' : '0';
    markPageCustomized(row.id, value).then(() => {
        row.isCustomized = value;
        proxy.$modal.msgSuccess(val ? '已标记为定制：套件升级不会覆盖该页面' : '已取消定制标记：套件升级将覆盖该页面');
    }).catch(() => {});
}

/** 状态修改 */
function handleStatusChange(row) {    let text = row.status === "0" ? "启用" : "停用";
    proxy.$modal.confirm('确认要"' + text + '""' + row.pageName + '"页面吗？').then(function () {
        return savePageSource({ id: row.id, status: row.status });
    }).then(() => {
        proxy.$modal.msgSuccess(text + "成功");
    }).catch(function () {
        row.status = row.status === "0" ? "1" : "0";
    });
}

/** 预览操作 */
async function handlePreview(row) {
    // 必须已经发布（存在版本记录）才可以预览
    proxy.$modal.loading("正在校验发布状态...");
    try {
        const res = await listPageVersions({
            pageCode: row.pageCode,
            terminalType: row.terminalType,
            modelId: row.modelId,
            pageNum: 1,
            pageSize: 1
        });
        proxy.$modal.closeLoading();

        const versions = res.rows || [];
        if (versions.length === 0) {
            proxy.$modal.msgWarning("该页面尚未发布，请先执行“编译发布”操作后再进行预览");
            return;
        }

        // 根据发布时约定的路由规则进行跳转
        const moduleName = row.modelTableName || 'module';
        let routePath = `/dynamic/${moduleName}/${row.pageCode}`;
        if (row.terminalType === 'mobile') {
            routePath = `/mobile${routePath}`;
        }
        // 游客端页面（visitor- 前缀编码）：访问路径需带 /portal 上下文，
        // 路由守卫才会以游客门户壳（电脑端 pc/portal.vue、移动端 mobile/portal.vue）渲染配置化头部/底部，且未登录也可直接访问
        if (String(row.pageCode || '').startsWith('visitor-')) {
            routePath = `/portal${routePath}`;
        }
        const appId = sessionStorage.getItem('App-Id');
        if (appId) {
            routePath = `/app/${appId}${routePath}`;
        }
        window.open(window.location.origin + routePath, "_blank");
    } catch (e) {
        proxy.$modal.closeLoading();
        console.error("查询校验版本失败", e);
        proxy.$modal.msgError("预览失败，请稍后重试");
    }
}

/** 编译发布 */
function submitPublish() {
    proxy.$refs["publishRef"].validate(async valid => {
        if (!valid) return;

        publishing.value = true;
        proxy.$modal.loading("正在编译并发布，大约需要 10-30 秒，请耐心等待...");

        try {
            await publishPageVersion(publishForm.value);
            publishOpen.value = false;
            proxy.$modal.msgSuccess("编译并发布成功！");
            getList();
        } finally {
            proxy.$modal.closeLoading();
            publishing.value = false;
        }
    });
}

/** 删除操作（支持单条删除与多选批量删除） */
async function handleDelete(rowOrRows) {
    const rows = Array.isArray(rowOrRows) ? rowOrRows : [rowOrRows];
    if (!rows.length) {
        return;
    }
    const targetText = rows.length > 1
        ? `选中的 ${rows.length} 个页面`
        : `${rows[0].terminalType === 'pc' ? '电脑端' : '移动端'} 页面“${rows[0].pageName || rows[0].pageCode || ''}”`;
    try {
        const htmlContent = `
            <div style="font-size: 14px; color: #606266; line-height: 1.8;">
                <div style="margin-bottom: 12px; font-weight: bold; color: #303133;">请选择 ${targetText} 的删除方式：</div>
                <div style="margin-bottom: 12px;">
                    <label style="cursor: pointer; display: flex; align-items: flex-start; gap: 8px;">
                        <input type="radio" name="delType" value="logical" checked style="margin-top: 4px;" />
                        <div>
                            <span style="font-weight: bold; color: #409eff;">逻辑删除</span>
                            <span style="font-size: 12px; color: #909399; display: block;">仅停用页面配置（状态置为停用），保留页面源码。</span>
                        </div>
                    </label>
                </div>
                <div>
                    <label style="cursor: pointer; display: flex; align-items: flex-start; gap: 8px;">
                        <input type="radio" name="delType" value="physical" style="margin-top: 4px;" />
                        <div>
                            <span style="font-weight: bold; color: #f56c6c;">物理删除</span>
                            <span style="font-size: 12px; color: #909399; display: block;">彻底删除页面配置及路由元数据（不可恢复）。</span>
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

        for (const row of rows) {
            await delPageSource(row.id, isPhysical);
        }
        getList();
        proxy.$modal.msgSuccess("删除成功");
    } catch (e) {
        if (e !== 'cancel') {
            console.error("删除页面失败", e);
        }
    }
}


/**
 * 读取该主模块通用工作台的分类配置（categoryMeta）。
 * 表单页子模块页签超过 6 个时用它把卡片按业务分类分组；未配置工作台时返回空数组（页签扁平展示）。
 * 分类在这里一次性预取并写入产物，避免业务用户运行时调用管理端接口。
 */
async function fetchWorkbenchCategoryGroups(modelId) {
    if (!modelId) return [];
    try {
        const listRes = await listWorkbench({ mainModelId: modelId });
        const rows = listRes.rows || listRes.data?.records || listRes.data || [];
        const config = Array.isArray(rows) ? rows[0] : null;
        if (!config?.id) return [];
        const jsonRes = await getWorkbenchConfigJson(config.id);
        const meta = jsonRes.data?.categoryMeta;
        return Array.isArray(meta) ? meta : [];
    } catch (e) {
        console.error('读取工作台分类配置失败:', e);
        return [];
    }
}

/** 显示生成页面对话框 */
function handleShowGenDialog() {
    if (!queryParams.value.modelId) {
        proxy.$modal.msgError("缺少模型参数，请先从模型管理进入或选择模型");
        return;
    }
    genForm.detailPageStyles = ['normal'];
    genForm.scopes = ['admin'];
    genOpen.value = true;
}

/** 重新生成默认页面（列表页与表单页） */
function handleRegenerateFormPage() {
    // 管理端固定勾选，不可取消（防止异常状态下被移除）
    if (!genForm.scopes.includes('admin')) {
        genForm.scopes.unshift('admin');
    }
    if (genForm.types.length === 0) {
        proxy.$modal.msgError("请至少选择一种生成类型");
        return;
    }
    if (genForm.terminals.length === 0) {
        proxy.$modal.msgError("请至少选择一个终端类型");
        return;
    }
    if (genForm.types.includes('form') && genForm.detailPageStyles.length === 0) {
        proxy.$modal.msgError("请至少选择一种详情页样式");
        return;
    }
    genOpen.value = false;
    proxy.$modal.confirm('确认要根据选择重新生成默认页面内容吗？').then(async function () {
        const modelId = queryParams.value.modelId;
        const {
            buildSfcTemplate,
            buildListSfcTemplate,
            buildMobileSfcTemplate,
            buildMobileListSfcTemplate,
            buildWorkbenchDetailSfcTemplate,
            isTextOptionType,
            isSelectType
        } = await import('@/utils/sfcGenerator');
        // 1. 获取模型和字段
        const [tableRes, colRes] = await Promise.all([
            getModelTable(modelId),
            listModelColumnWithParam({ tableId: modelId })
        ]);

        const table = tableRes.data;
        let columns = colRes.data?.records || colRes.data || colRes.rows;
        if (!Array.isArray(columns)) columns = [];
        // 统一 optionType / options 字段名（兼容 snake_case）
        columns = columns.map((c) => ({
            ...c,
            optionType: c.optionType ?? c.option_type,
            options: c.options != null ? c.options : c.option_content
        }));
        console.log('[regen] option fields', columns
            .filter((c) => ['select', 'cascader', 'checkbox', 'radio', 'tree-select', 'transfer', 'checkbox-group'].includes(c.componentType))
            .map((c) => ({ name: c.columnName, optionType: c.optionType, options: c.options })));

        /** text 选项字段生成后不应再出现 getCategoryTree(table_col) */
        const assertTextOptionSource = (vueSource, tbl, cols, pageKind) => {
            const textCols = (cols || []).filter((c) => isSelectType(c.componentType) && isTextOptionType(c));
            for (const col of textCols) {
                const treeCall = `getCategoryTree('${tbl.tableName}_${col.columnName}'`;
                if (vueSource && vueSource.includes(treeCall)) {
                    console.error(`[regen] ${pageKind} 异常: ${col.columnName} optionType=text 仍生成了 ${treeCall}`);
                } else {
                    console.log(`[regen] ${pageKind} OK: ${col.columnName} 使用静态 options`);
                }
            }
        };

        // 表单页子模块页签超过 6 个时按工作台分类分组：生成时预取一次分类配置
        // 拿不到分类（未配置工作台 / 接口异常）时返回空数组，不影响页面生成
        const categoryGroups = await fetchWorkbenchCategoryGroups(modelId).catch(() => []);

        const tasks = [];

        // 2. 遍历选中的终端类型
        for (const terminal of genForm.terminals) {
            // 获取该终端下已有的页面
            const pageRes = await listPageSource({ modelId: modelId, terminalType: terminal });
            const pageSources = pageRes.rows || pageRes.data?.records || pageRes.data || [];

            // 普通表单必须优先按 pageCode=form 定位，避免误改其它 form 页导致运行态 /dynamic/{table}/form 仍是旧源码
            const existingForm = pageSources.find(p => p.pageType === 'form' && p.pageCode === 'form')
                || pageSources.find(p => p.pageType === 'form' && Number(p.pageFunctionType) !== 2246 && p.pageCode !== 'workbench');
            const existingWorkbench = pageSources.find(p => p.pageType === 'form' && (Number(p.pageFunctionType) === 2246 || p.pageCode === 'workbench'));
            const existingList = pageSources.find(p => p.pageType === 'list' && p.pageCode === 'list');

            const terminalSuffix = terminal === 'pc' ? '' : '（移动端）';

            // 生成并保存普通表单页
            if (genForm.types.includes('form') && genForm.detailPageStyles.includes('normal')) {
                const vueFormSource = terminal === 'pc'
                    ? buildSfcTemplate(table, columns, { categoryGroups })
                    : buildMobileSfcTemplate(table, columns);
                assertTextOptionSource(vueFormSource, table, columns, 'form');
                const pageName = table.moduleName + " - 表单页面" + terminalSuffix;
                if (existingForm) {
                    existingForm.vueSource = vueFormSource;
                    existingForm.pageName = pageName;
                    existingForm.pageCode = 'form';
                    existingForm.pageFunctionType = null;
                    tasks.push(savePageSource(existingForm));
                } else {
                    tasks.push(savePageSource({
                        pageName: pageName,
                        pageCode: "form",
                        modelId: table.id,
                        pageCategory: table.categoryId,
                        pageType: "form",
                        pageFunctionType: null,
                        terminalType: terminal,
                        status: "0",
                        vueSource: vueFormSource
                    }));
                }
            }

            // 生成并保存工作台详情页（仅 PC，与普通表单独立）
            if (genForm.types.includes('form') && terminal === 'pc' && genForm.detailPageStyles.includes('workbench')) {
                const vueWorkbenchSource = buildWorkbenchDetailSfcTemplate(table, columns);
                const pageName = table.moduleName + " - 工作台" + terminalSuffix;
                const pageFunctionType = 2246;
                if (existingWorkbench) {
                    existingWorkbench.vueSource = vueWorkbenchSource;
                    existingWorkbench.pageName = pageName;
                    existingWorkbench.pageFunctionType = pageFunctionType;
                    tasks.push(savePageSource(existingWorkbench));
                } else {
                    tasks.push(savePageSource({
                        pageName: pageName,
                        pageCode: "workbench",
                        modelId: table.id,
                        pageCategory: table.categoryId,
                        pageType: "form",
                        pageFunctionType: pageFunctionType,
                        terminalType: terminal,
                        status: "0",
                        vueSource: vueWorkbenchSource
                    }));
                }
            }

            // 生成并保存列表页
            if (genForm.types.includes('list')) {
                console.log('=== 列表页生成调试信息 ===');
                console.log('table.listDisplayType:', table.listDisplayType);
                const vueListSource = terminal === 'pc'
                    ? buildListSfcTemplate(table, columns)
                    : buildMobileListSfcTemplate(table, columns);
                assertTextOptionSource(vueListSource, table, columns, 'list');
                const pageName = table.moduleName + "管理" + terminalSuffix;
                if (existingList) {
                    existingList.vueSource = vueListSource;
                    existingList.pageName = pageName;
                    tasks.push(savePageSource(existingList));
                } else {
                    tasks.push(savePageSource({
                        pageName: pageName,
                        pageCode: "list",
                        modelId: table.id,
                        pageCategory: table.categoryId,
                        pageType: "list",
                        terminalType: terminal,
                        status: "0",
                        vueSource: vueListSource
                    }));
                }
            }
        }

        // 2.5 游客端：按所选终端生成游客端列表页与表单页（含数据服务 SQL 落库）；用户端暂不生成页面
        if (genForm.scopes.includes('visitor')) {
            const visitorTasks = await handleGenerateVisitorPages(table, columns, genForm.terminals);
            visitorTasks.forEach(t => tasks.push(t));
        }

        return Promise.all(tasks);
    }).then(() => {
        proxy.$modal.alertSuccess("页面源码已重新生成。请分别对 list / form 执行编译发布后才会在运行页生效");
        getList();
    }).catch((err) => {
        console.error("生成页面失败:", err);
    });
}

/** 构建游客端页面生成上下文：分类结果 + 选项卡子模块元数据（递归加载）+ 服务编码 + appId */
async function buildVisitorPageCtx(table, columns) {
    const gen = await import('@/utils/sfcGenerator');
    const f = gen.classifyVisitorFields(columns);

    // 选项卡子模块元数据（tab_display='1' 且关联子表）：递归查子模型字段并分类
    const tabs = [];
    // 数据服务生成需要原始 field 与子表列元数据（与 tabs 同步收集）
    const tabSubs = [];
    for (const field of f.tabFields || []) {
        try {
            const subRes = await listModelTable({ tableName: field.relate, pageNum: 1, pageSize: 1 });
            const subRows = subRes.rows || subRes.data?.records || subRes.data || [];
            const subModel = Array.isArray(subRows) && subRows.length ? subRows[0] : null;
            if (!subModel) continue;
            const scRes = await listModelColumnWithParam({ tableId: subModel.id });
            const subCols = scRes.data?.records || scRes.data || scRes.rows || [];
            if (!Array.isArray(subCols) || !subCols.length) continue;
            const sf = gen.classifyVisitorFields(subCols);
            tabs.push({
                columnName: field.columnName,
                title: field.columnComment || subModel.moduleName || field.columnName,
                service: 'visitor_' + field.relate + '_' + field.columnName + '_list',
                subTitleField: (sf.titleCol && sf.titleCol.columnName) || 'id',
                subSummaryField: (sf.summaryCol && sf.summaryCol.columnName) || '',
                subIsHtml: !!sf.summaryIsHtml,
                subThumbField: (sf.thumbCol && sf.thumbCol.columnName) || '',
                subDateField: 'create_time'
            });
            tabSubs.push({ field: field, subColumns: subCols });
        } catch (e) {
            console.warn('选项卡子模块元数据加载失败：', field.columnName, e);
        }
    }

    // 页面生成上下文（页面仅内容区，头部/底部由门户壳渲染）
    const appId = sessionStorage.getItem('App-Id') || '';
    return {
        classify: f,
        ctx: {
            appId: appId,
            listService: 'visitor_' + table.tableName + '_list',
            detailService: 'visitor_' + table.tableName + '_detail',
            treeService: f.treeCol ? 'visitor_' + table.tableName + '_tree' : '',
            tabs: tabs
        },
        tabSubs: tabSubs
    };
}

/** 游客端数据服务同步：按最新字段配置更新已存在服务的 SQL/参数，缺失的批量新增（列表页 list/tree、表单页 detail/files、选项卡子列表） */
async function syncVisitorDataServices(table, classify, tabSubs = []) {
    const gen = await import('@/utils/sfcGenerator');
    const dsApi = await import('@/api/lowCode/dataService');
    const services = gen.buildVisitorServices(table, classify, { withTree: !!classify.treeCol, withDetail: true, tabSubs: tabSubs });

    // 已有服务按编码归集（模型维度），作为新增/更新的判断基准
    const existMap = new Map();
    try {
        const dsRes = await dsApi.listDataService({ modelId: table.id, pageNum: 1, pageSize: 500 });
        const dsRows = dsRes.rows || [];
        (Array.isArray(dsRows) ? dsRows : []).forEach(s => { if (s && s.code) existMap.set(s.code, s); });
    } catch (e) {
        console.warn('查询已有数据服务失败：', e);
    }

    const addList = [];
    const updateTasks = [];
    for (const s of services) {
        const old = existMap.get(s.code);
        if (!old) {
            addList.push(s);
            continue;
        }
        // 仅当生成的 SQL/参数/名称有变化时才更新，避免无谓的缓存清理与同步消息
        if (old.customSql !== s.customSql || old.reqParamsJson !== s.reqParamsJson || old.name !== s.name) {
            updateTasks.push(dsApi.updateDataService({
                id: old.id, code: s.code, name: s.name,
                customSql: s.customSql, reqParamsJson: s.reqParamsJson
            }));
        }
    }
    if (addList.length) {
        await dsApi.batchAddDataService(addList.map(s => ({
            name: s.name, code: s.code, type: '2', status: '0',
            isCache: '0', cacheTime: 60, isLimit: '0', limitCount: 100, limitTime: 60,
            modelId: table.id,
            customSql: s.customSql,
            reqParamsJson: s.reqParamsJson,
            remark: '动态页生成：' + (table.moduleName || table.tableName) + '游客端页面自动生成'
        })));
    }
    await Promise.all(updateTasks);
}

/** 游客端页面生成：按所选终端生成列表页 + 表单页（含选项卡子模块），数据服务 SQL 同步落库（模型级共用，与终端无关） */
async function handleGenerateVisitorPages(table, columns, terminals) {
    const gen = await import('@/utils/sfcGenerator');
    const { classify: f, ctx: visitorCtx, tabSubs } = await buildVisitorPageCtx(table, columns);

    // 1. 数据服务同步：更新已存在服务的 SQL/参数，补建缺失服务（电脑端/移动端页面共用同一套服务）
    await syncVisitorDataServices(table, f, tabSubs);

    // 2. 按勾选的终端逐端生成并保存（pageCode 固定 visitor-list / visitor-form，terminalType 区分端）
    const selectedTerminals = Array.isArray(terminals) && terminals.length ? terminals : ['pc'];
    const visitorTasks = [];
    for (const terminal of selectedTerminals) {
        const isMobilePage = terminal === 'mobile';
        const vueListSource = isMobilePage
            ? gen.buildVisitorMobileListSfc(table, columns, visitorCtx)
            : gen.buildVisitorListSfc(table, columns, visitorCtx);
        const vueFormSource = isMobilePage
            ? gen.buildVisitorMobileFormSfc(table, columns, visitorCtx)
            : gen.buildVisitorFormSfc(table, columns, visitorCtx);

        const terminalSuffix = isMobilePage ? '（移动端）' : '';
        const pageRes = await listPageSource({ modelId: table.id, terminalType: terminal });
        const pageSources = pageRes.rows || pageRes.data?.records || pageRes.data || [];
        const existingVisitorList = pageSources.find(p => p.pageCode === 'visitor-list');
        const existingVisitorForm = pageSources.find(p => p.pageCode === 'visitor-form');
        const visitorPageBase = {
            modelId: table.id,
            pageCategory: table.categoryId,
            pageFunctionType: 2244,
            pageType: 'dynamic',
            terminalType: terminal,
            status: '0'
        };
        if (existingVisitorList) {
            existingVisitorList.vueSource = vueListSource;
            existingVisitorList.pageName = table.moduleName + "游客端列表页" + terminalSuffix;
            visitorTasks.push(savePageSource(existingVisitorList));
        } else {
            visitorTasks.push(savePageSource(Object.assign({}, visitorPageBase, {
                pageCode: 'visitor-list',
                pageName: table.moduleName + "游客端列表页" + terminalSuffix,
                vueSource: vueListSource
            })));
        }
        if (existingVisitorForm) {
            existingVisitorForm.vueSource = vueFormSource;
            existingVisitorForm.pageName = table.moduleName + "游客端表单页" + terminalSuffix;
            visitorTasks.push(savePageSource(existingVisitorForm));
        } else {
            visitorTasks.push(savePageSource(Object.assign({}, visitorPageBase, {
                pageCode: 'visitor-form',
                pageName: table.moduleName + "游客端表单页" + terminalSuffix,
                vueSource: vueFormSource
            })));
        }
    }
    return visitorTasks;
}

/** 单行重新生成：按当前模型/字段配置重建当前页面源码（仅覆盖该行 vueSource） */
async function handleRegenerate(row) {
    const code = row.pageCode || '';
    const isVisitorList = code === 'visitor-list';
    const isVisitorForm = code === 'visitor-form';
    const isWorkbench = code === 'workbench' || (row.pageType === 'form' && Number(row.pageFunctionType) === 2246);
    const isDefaultPage = isVisitorList || isVisitorForm || isWorkbench
        || ((code === 'form' || code === 'list') && (row.pageType === 'form' || row.pageType === 'list'));
    if (!isDefaultPage) {
        proxy.$modal.msgWarning('仅默认生成页面（form/list/workbench/visitor-list/visitor-form）支持重新生成');
        return;
    }
    if (!row.modelId) {
        proxy.$modal.msgError('缺少模型参数，无法获取生成元数据');
        return;
    }
    const pageLabel = (row.pageName || row.pageCode) + (row.terminalType === 'mobile' ? '（移动端）' : '');
    try {
        await proxy.$modal.confirm('确认根据当前模型配置重新生成页面“' + pageLabel + '”吗？将覆盖该页面现有源码。');
    } catch (e) {
        return; // 用户取消
    }
    proxy.$modal.loading('正在重新生成页面...');
    try {
        const gen = await import('@/utils/sfcGenerator');
        const [tableRes, colRes] = await Promise.all([
            getModelTable(row.modelId),
            listModelColumnWithParam({ tableId: row.modelId })
        ]);
        const table = tableRes.data;
        const columns = colRes.data?.records || colRes.data || colRes.rows;
        let vueSource;
        if (isVisitorList || isVisitorForm) {
            // 游客端页面依赖完整 ctx（tabs 子模块元数据/服务编码），与批量生成共用构建逻辑
            const { classify, ctx, tabSubs } = await buildVisitorPageCtx(table, columns);
            // 字段/配置调整后重新生成时，同步更新列表页/表单页涉及的数据服务（list/tree/detail/files/选项卡子列表）
            await syncVisitorDataServices(table, classify, tabSubs);
            // 按当前行的终端类型选择电脑端/移动端生成器（pageCode 相同、terminalType 区分）
            const isMobilePage = row.terminalType === 'mobile';
            vueSource = isVisitorList
                ? (isMobilePage ? gen.buildVisitorMobileListSfc(table, columns, ctx) : gen.buildVisitorListSfc(table, columns, ctx))
                : (isMobilePage ? gen.buildVisitorMobileFormSfc(table, columns, ctx) : gen.buildVisitorFormSfc(table, columns, ctx));
        } else if (isWorkbench) {
            vueSource = gen.buildWorkbenchDetailSfcTemplate(table, columns);
        } else if (row.terminalType === 'mobile') {
            vueSource = row.pageType === 'form' ? gen.buildMobileSfcTemplate(table, columns) : gen.buildMobileListSfcTemplate(table, columns);
        } else {
            if (row.pageType === 'form') {
                // 表单页子模块页签超过 6 个时按工作台分类分组：生成时预取分类配置
                // 拿不到分类时返回空数组，不影响页面生成
                vueSource = gen.buildSfcTemplate(table, columns, { categoryGroups: await fetchWorkbenchCategoryGroups(row.modelId).catch(() => []) });
            } else {
                vueSource = gen.buildListSfcTemplate(table, columns);
            }
        }
        await savePageSource({ ...row, vueSource: vueSource });
        proxy.$modal.closeLoading();
        proxy.$modal.msgSuccess('重新生成成功，请及时编译发布以使更改生效');
        getList();
    } catch (err) {
        proxy.$modal.closeLoading();
        console.error('重新生成页面失败:', err);
        proxy.$modal.msgError('重新生成失败，请查看控制台日志');
    }
}

/** 跳转至代码编写页面 */
function handleGoWrite(row) {
    if (!row.id) {
        proxy.$modal.msgWarning("无效的页面 ID");
        return;
    }
    router.push(getAppPath(`/ai/write/${row.id}`));
}

/** 复制操作 */
function handleCopy(row) {
    const id = row.id || ids.value[0];
    proxy.$modal.confirm('确认要复制该页面吗？').then(function () {
        return getPageSource(id);
    }).then(response => {
        const source = response.data;
        const copyData = { ...source };
        copyData.id = undefined;
        copyData.pageCode = source.pageCode + '_copy_' + Math.floor(Math.random() * 1000);
        copyData.pageName = source.pageName + ' - 副本';
        copyData.pageCategory = source.pageCategory === 'dynamic' ? source.pageCategory : 'common';
        return savePageSource(copyData);
    }).then(() => {
        proxy.$modal.msgSuccess("复制成功");
        getList();
    }).catch(() => { });
}


/* ==================== 列表上方操作按钮：选中态与可用性 ==================== */

/** 表格勾选中的行 */
const selectedRows = ref([]);
/** 恰好选中一条：代码编写 / 源码编辑 / 历史版本 / 复制页面 可用 */
const isSingleSelected = computed(() => selectedRows.value.length === 1);
/** 一条都未选中：删除页面不可用 */
const isNoneSelected = computed(() => selectedRows.value.length === 0);

/** 需要恰好选中一条数据，否则提示 */
function requireSingleRow() {
    if (selectedRows.value.length !== 1) {
        proxy.$modal.msgWarning("请选择需要操作的页面");
        return null;
    }
    return selectedRows.value[0];
}

/** 需要至少选中一条数据（用于批量删除），否则提示 */
function requireRows() {
    if (!selectedRows.value.length) {
        proxy.$modal.msgWarning("请选择需要操作的页面");
        return null;
    }
    return selectedRows.value;
}

/** 代码编写 */
function handleToolbarWrite() {
    const row = requireSingleRow();
    if (row) {
        handleGoWrite(row);
    }
}

/** 源码编辑 */
function handleToolbarEdit() {
    const row = requireSingleRow();
    if (row) {
        handleUpdate(row);
    }
}

/** 历史版本 */
function handleToolbarVersion() {
    const row = requireSingleRow();
    if (row) {
        handleVersionHistory(row);
    }
}

/** 复制页面 */
function handleToolbarCopy() {
    const row = requireSingleRow();
    if (row) {
        handleCopy(row);
    }
}

/** 删除页面（支持多选批量删除） */
function handleToolbarDelete() {
    const rows = requireRows();
    if (rows) {
        handleDelete(rows);
    }
}

// 移除 redundant getList()，已在 onMounted 中调用
</script>

<style scoped>
/* 左侧筛选树 */
.lc-filter-tree {
    padding: 4px 0;
    background: transparent;
    border-radius: 4px;
}

.lc-filter-tree :deep(.el-tree-node__content) {
    height: auto;
    background: transparent;
}

/* 隐藏树节点的展开/收起图标（树默认全展开），节省左侧空间 */
.lc-filter-tree :deep(.el-tree-node__expand-icon) {
    display: none;
}

/* 树节点卡片：边框 + 上下左右外边距 + 阴影 */
.lc-filter-card {
    flex: 1;
    margin: 6px 8px;
    padding: 8px 10px;
    font-size: 13px;
    line-height: 1.4;
    color: #303133;
    background: #fff;
    border: 1px solid #dcdfe6;
    border-radius: 4px;
    box-shadow: 0 2px 6px rgba(0, 0, 0, 0.12);
    cursor: pointer;
    transition: all 0.2s;
}

.lc-filter-card:hover {
    border-color: #409eff;
    box-shadow: 0 2px 10px rgba(64, 158, 255, 0.28);
}

/* 一级分组节点（适配终端 / 功能范围）：浅蓝底，与二级节点区分 */
.lc-filter-card.is-group {
    font-weight: 600;
    color: #1f5fa9;
    background: #e8f3ff;
    border-color: #b9dcff;
    cursor: pointer;
}

.lc-filter-card.is-group:hover {
    border-color: #409eff;
    box-shadow: 0 2px 10px rgba(64, 158, 255, 0.28);
}

/* 二级节点选中态 */
.lc-filter-card.is-active {
    color: #409eff;
    background: #ecf5ff;
    border-color: #409eff;
}

/* 一级节点点中态：高亮显示，表示处于点中状态 */
.lc-filter-card.is-group.is-active {
    color: #fff;
    background: #409eff;
    border-color: #409eff;
}

/* 左侧区域：浅灰底，与右侧列表区分 */
.lc-filter-side {
    min-height: calc(100vh - 150px);
    padding: 8px 0;
    background: #f5f7fa;
    border-radius: 4px;
}

/* 列表上方操作按钮的不可用态：置灰但仍可点击，点击后给出提示 */
.lc-action-off {
    color: #c0c4cc !important;
    background-color: #f4f4f5 !important;
    border-color: #e9e9eb !important;
    cursor: not-allowed !important;
}

/* 操作列：按钮保持一行显示不换行 */
:deep(.lc-op-cell .cell) {
    white-space: nowrap;
}

/* 主表格各列内容不换行：配合列宽，确保表格宽度 100% 时内容单行显示 */
:deep(.lc-page-table .cell) {
    white-space: nowrap;
}

/* 隐藏 el-table 列（页面状态 / 创建时间）：列渲染在 table 内部，需 :deep 穿透 */
:deep(.lc-hidden-column) {
    display: none !important;
}
</style>
