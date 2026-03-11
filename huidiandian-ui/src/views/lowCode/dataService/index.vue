<template>
    <div class="app-container">
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="88px">
            <el-form-item label="服务名称" prop="name">
                <el-input v-model="queryParams.name" placeholder="请输入接口服务名称" clearable style="width: 240px"
                    @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item label="服务编码" prop="code">
                <el-input v-model="queryParams.code" placeholder="请输入服务编码" clearable style="width: 240px"
                    @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item label="服务类型" prop="type">
                <el-select v-model="queryParams.type" placeholder="请选择服务类型" clearable style="width: 240px">
                    <el-option label="基于模型配置" value="1" />
                    <el-option label="自定义SQL查询" value="2" />
                </el-select>
            </el-form-item>
            <el-form-item label="状态" prop="status">
                <el-select v-model="queryParams.status" placeholder="请选择状态" clearable style="width: 240px">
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
                    v-hasPermi="['lowcode:dataService:add']">新增</el-button>
            </el-col>
            <el-col :span="1.5">
                <el-button type="success" plain icon="Edit" :disabled="single" @click="handleUpdate"
                    v-hasPermi="['lowcode:dataService:edit']">修改</el-button>
            </el-col>
            <el-col :span="1.5">
                <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete"
                    v-hasPermi="['lowcode:dataService:remove']">删除</el-button>
            </el-col>
            <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </el-row>

        <!-- 列表展示 -->
        <el-table v-loading="loading" :data="dataServiceList" @selection-change="handleSelectionChange">
            <el-table-column type="selection" width="55" align="center" />
            <el-table-column label="主键ID" align="center" prop="id" width="80" />
            <el-table-column label="服务名称" align="center" prop="name" :show-overflow-tooltip="true" />
            <el-table-column label="服务编码" align="center" prop="code" :show-overflow-tooltip="true" />
            <el-table-column label="服务类型" align="center" prop="type">
                <template #default="scope">
                    <span>{{ scope.row.type === '1' ? '模型配置' : '自定义SQL' }}</span>
                </template>
            </el-table-column>
            <el-table-column label="状态" align="center" prop="status">
                <template #default="scope">
                    <el-switch v-model="scope.row.status" active-value="0" inactive-value="1"
                        @change="handleStatusChange(scope.row)"></el-switch>
                </template>
            </el-table-column>
            <el-table-column label="开启限流" align="center" prop="isLimit">
                <template #default="scope">
                    <el-tag :type="scope.row.isLimit === '1' ? 'warning' : 'info'" size="small">
                        {{ scope.row.isLimit === '1' ? '是' : '否' }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column label="缓存结果" align="center" prop="isCache">
                <template #default="scope">
                    <el-tag :type="scope.row.isCache === '1' ? 'success' : 'info'" size="small">
                        {{ scope.row.isCache === '1' ? '是' : '否' }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column label="关联页面" align="center" prop="pageName" :show-overflow-tooltip="true" />
            <el-table-column label="创建时间" align="center" prop="createTime" width="180">
                <template #default="scope">
                    <span>{{ parseTime(scope.row.createTime) }}</span>
                </template>
            </el-table-column>
            <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="180">
                <template #default="scope">
                    <el-button link type="primary" icon="VideoPlay" @click="handleTest(scope.row)">测试</el-button>
                    <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)"
                        v-hasPermi="['lowcode:dataService:edit']">修改</el-button>
                    <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)"
                        v-hasPermi="['lowcode:dataService:remove']">删除</el-button>
                </template>
            </el-table-column>
        </el-table>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize" @pagination="getList" />

        <!-- 添加或修改数据服务对话框 -->
        <el-dialog :title="title" v-model="open" width="800px" append-to-body>
            <el-form ref="dataServiceRef" :model="form" :rules="rules" label-width="120px">
                <el-row>
                    <el-col :span="12">
                        <el-form-item label="服务名称" prop="name">
                            <el-input v-model="form.name" placeholder="请输入接口服务名称" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="服务编码" prop="code">
                            <el-input v-model="form.code" placeholder="建议使用全英文，如 getUserList" />
                        </el-form-item>
                    </el-col>
                </el-row>

                <el-row>
                    <el-col :span="12">
                        <el-form-item label="服务类型" prop="type">
                            <el-radio-group v-model="form.type">
                                <el-radio value="1">基于模型配置</el-radio>
                                <el-radio value="2">自定义SQL查询</el-radio>
                            </el-radio-group>
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="状态" prop="status">
                            <el-radio-group v-model="form.status">
                                <el-radio value="0">正常</el-radio>
                                <el-radio value="1">停用</el-radio>
                            </el-radio-group>
                        </el-form-item>
                    </el-col>
                </el-row>

                <div v-if="form.type === '1'">
                    <el-row>
                        <el-col :span="12">
                            <el-form-item label="关联模型" prop="modelId">
                                <el-input v-model="form.modelName" placeholder="请选择低代码模型" readonly>
                                    <template #append>
                                        <el-button icon="Search"
                                            @click="handleOpenModelSelect('modelId')">选择</el-button>
                                    </template>
                                </el-input>
                            </el-form-item>
                        </el-col>
                        <el-col :span="12">
                            <el-form-item label="关联页面" prop="pageId">
                                <el-input v-model="form.pageName" placeholder="请选择关联页面" readonly>
                                    <template #append>
                                        <el-button icon="Search" @click="handleOpenPageSelect">选择</el-button>
                                    </template>
                                </el-input>
                            </el-form-item>
                        </el-col>
                    </el-row>
                </div>

                <div v-if="form.type === '2'">
                    <el-row>
                        <el-col :span="24">
                            <el-form-item label="辅助模型" prop="helperModelId">
                                <el-input v-model="helperModelName" placeholder="请选择低代码模型以快速提取字段" readonly>
                                    <template #append>
                                        <el-button icon="Search"
                                            @click="handleOpenModelSelect('helperModelId')">选择</el-button>
                                    </template>
                                </el-input>
                            </el-form-item>
                        </el-col>
                    </el-row>
                    <el-row v-if="columnList && columnList.length > 0">
                        <el-col :span="24">
                            <el-form-item label="点击插入字段">
                                <div style="display: flex; flex-wrap: wrap; gap: 8px;">
                                    <el-tag v-for="col in columnList" :key="col.id" type="info" style="cursor: pointer;"
                                        @click="insertColumn(col.columnName)" :title="col.columnComment">
                                        {{ col.columnName }} ({{ col.columnComment }})
                                    </el-tag>
                                </div>
                            </el-form-item>
                        </el-col>
                    </el-row>

                    <el-row>
                        <el-col :span="24">
                            <el-form-item label="自定义SQL" prop="customSql">
                                <el-input type="textarea" :rows="6" v-model="form.customSql"
                                    placeholder="请输入SQL查询语句。例如：select * from sys_user where user_id = :userId" />
                            </el-form-item>
                        </el-col>
                    </el-row>
                </div>

                <el-row>
                    <el-col :span="24">
                        <el-row>
                            <el-col :span="12">
                                <el-form-item label="结果缓存" prop="isCache">
                                    <el-switch v-model="form.isCache" active-value="1" inactive-value="0"
                                        active-text="开启" inactive-text="关闭" />
                                </el-form-item>
                            </el-col>
                            <el-col :span="12" v-if="form.isCache === '1'">
                                <el-form-item label="缓存时长(秒)" prop="cacheTime"
                                    :rules="[{ required: true, message: '请输入缓存时长', trigger: 'blur' }]">
                                    <el-input-number v-model="form.cacheTime" :min="1" :step="10" />
                                </el-form-item>
                            </el-col>
                        </el-row>

                        <el-row>
                            <el-col :span="12">
                                <el-form-item label="接口限流" prop="isLimit">
                                    <el-switch v-model="form.isLimit" active-value="1" inactive-value="0"
                                        active-text="开启" inactive-text="关闭" />
                                </el-form-item>
                            </el-col>
                            <el-col :span="12" v-if="form.isLimit === '1'">
                                <el-form-item label="限流配置" prop="limitCount"
                                    :rules="[{ required: true, message: '请输入限流次数', trigger: 'blur' }]">
                                    <div style="display: flex; align-items: center; gap: 8px;">
                                        <el-input-number v-model="form.limitCount" :min="1" placeholder="次数"
                                            style="width: 100px" />
                                        <span>次 /</span>
                                        <el-input-number v-model="form.limitTime" :min="1" placeholder="秒数"
                                            style="width: 100px" />
                                        <span>秒</span>
                                    </div>
                                </el-form-item>
                            </el-col>
                        </el-row>

                        <el-form-item label="备注留言" prop="remark">
                            <el-input v-model="form.remark" type="textarea" placeholder="请输入内容" />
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

        <!-- 测试配置执行 对话框 -->
        <el-dialog title="API 接口测试" v-model="testOpen" width="700px" append-to-body>
            <el-form label-width="100px">
                <el-form-item label="服务名称">
                    <el-input v-model="testForm.name" disabled />
                </el-form-item>
                <el-form-item label="服务编码">
                    <el-input v-model="testForm.code" disabled />
                </el-form-item>
                <el-form-item label="接口说明">
                    <div
                        style="background-color: #f8f9fa; padding: 10px; border-radius: 4px; border-left: 4px solid #409eff; font-size: 13px; line-height: 1.6;width: 100%;">
                        <p style="margin: 0; font-weight: bold;">调用地址例：</p>
                        <p style="margin: 4px 0;"><code>/api/lowcode/api/execute/{{ testForm.code }}</code></p>
                        <p style="margin: 8px 0 0 0; font-weight: bold;">说明：</p>
                        <ul style="margin: 4px 0; padding-left: 20px;">
                            <li>直接在下方输入参数进行实时测试。</li>
                            <li>参数请使用标准 JSON 格式。</li>
                            <li>支持分页参数：<code>page</code> (页码), <code>perPage</code> (每页数量)。</li>
                        </ul>
                    </div>
                </el-form-item>
                <el-form-item label="请求方式">
                    <el-radio-group v-model="testForm.method">
                        <el-radio value="GET">GET</el-radio>
                        <el-radio value="POST">POST</el-radio>
                    </el-radio-group>
                </el-form-item>
                <el-form-item label="请求参数">
                    <el-input type="textarea" :rows="5" v-model="testForm.paramsStr"
                        placeholder="请输入JSON格式参数，例如: {'userId': 1, 'page': 1, 'perPage': 10}" />
                </el-form-item>
                <el-form-item label="返回结果">
                    <el-input type="textarea" :rows="10" v-model="testForm.response" disabled />
                </el-form-item>
            </el-form>
            <template #footer>
                <div class="dialog-footer">
                    <el-button type="primary" @click="handleExecuteTest" :loading="testLoading">执 行</el-button>
                    <el-button @click="testOpen = false">关 闭</el-button>
                </div>
            </template>
        </el-dialog>

        <!-- 页面选择对话框 -->
        <el-dialog title="选择关联页面" v-model="pageSelectOpen" width="800px" append-to-body>
            <el-form :model="pageQueryParams" ref="pageQueryRef" :inline="true">
                <el-form-item label="页面名称" prop="pageName">
                    <el-input v-model="pageQueryParams.pageName" placeholder="请输入页面名称" clearable
                        @keyup.enter="handlePageQuery" />
                </el-form-item>
                <el-form-item label="页面编码" prop="pageCode">
                    <el-input v-model="pageQueryParams.pageCode" placeholder="请输入页面编码" clearable
                        @keyup.enter="handlePageQuery" />
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" icon="Search" @click="handlePageQuery">搜索</el-button>
                    <el-button icon="Refresh" @click="resetPageQuery">重置</el-button>
                </el-form-item>
            </el-form>
            <el-table v-loading="pageLoading" :data="pageList" @row-click="handlePageSelect">
                <el-table-column label="选择" width="60" align="center">
                    <template #default="scope">
                        <el-radio v-model="selectedPageId" :value="scope.row.id">{{ '' }}</el-radio>
                    </template>
                </el-table-column>
                <el-table-column label="页面ID" align="center" prop="id" width="80" />
                <el-table-column label="页面名称" align="center" prop="pageName" :show-overflow-tooltip="true" />
                <el-table-column label="页面编码" align="center" prop="pageCode" :show-overflow-tooltip="true" />
            </el-table>
            <pagination v-show="pageTotal > 0" :total="pageTotal" v-model:page="pageQueryParams.pageNum"
                v-model:limit="pageQueryParams.pageSize" @pagination="getPageList" />
            <template #footer>
                <div class="dialog-footer">
                    <el-button type="primary" @click="confirmPageSelect">确 定</el-button>
                    <el-button @click="pageSelectOpen = false">取 消</el-button>
                </div>
            </template>
        </el-dialog>

        <!-- 模型选择对话框 -->
        <el-dialog title="选择关联模型" v-model="modelSelectOpen" width="800px" append-to-body>
            <el-form :model="modelQueryParams" ref="modelQueryRef" :inline="true">
                <el-form-item label="表名称" prop="tableName">
                    <el-input v-model="modelQueryParams.tableName" placeholder="请输入表名称" clearable
                        @keyup.enter="handleModelQuery" />
                </el-form-item>
                <el-form-item label="表描述" prop="tableComment">
                    <el-input v-model="modelQueryParams.tableComment" placeholder="请输入表描述" clearable
                        @keyup.enter="handleModelQuery" />
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" icon="Search" @click="handleModelQuery">搜索</el-button>
                    <el-button icon="Refresh" @click="resetModelQuery">重置</el-button>
                </el-form-item>
            </el-form>
            <el-table v-loading="modelLoading" :data="modelList" @row-click="handleModelSelect">
                <el-table-column label="选择" width="60" align="center">
                    <template #default="scope">
                        <el-radio v-model="selectedModelId" :value="scope.row.id">{{ '' }}</el-radio>
                    </template>
                </el-table-column>
                <el-table-column label="模型ID" align="center" prop="id" width="80" />
                <el-table-column label="表名称" align="center" prop="tableName" :show-overflow-tooltip="true" />
                <el-table-column label="表描述" align="center" prop="tableComment" :show-overflow-tooltip="true" />
            </el-table>
            <pagination v-show="modelTotal > 0" :total="modelTotal" v-model:page="modelQueryParams.pageNum"
                v-model:limit="modelQueryParams.pageSize" @pagination="getModelList" />
            <template #footer>
                <div class="dialog-footer">
                    <el-button type="primary" @click="confirmModelSelect">确 定</el-button>
                    <el-button @click="modelSelectOpen = false">取 消</el-button>
                </div>
            </template>
        </el-dialog>

    </div>
</template>

<script setup name="DataService">
import { listDataService, getDataService, delDataService, addDataService, updateDataService, executeDataService } from "@/api/lowCode/dataService";
import { listModelTable, listModelColumn } from "@/api/lowCode/model";
import { listPageSource } from "@/api/lowCode/dynamicPage";
import { parseTime } from '@/utils/huidiandian';
import { getCurrentInstance, ref, reactive, toRefs } from 'vue';

const { proxy } = getCurrentInstance();

const dataServiceList = ref([]);
const open = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");

const columnList = ref([]);

const modelSelectOpen = ref(false);
const modelLoading = ref(true);
const modelList = ref([]);
const modelTotal = ref(0);
const selectedModelId = ref(null);
const selectedModelName = ref(null);
const currentSelectField = ref('modelId');
const helperModelId = ref(null);
const helperModelName = ref(null);
const modelQueryParams = reactive({
    pageNum: 1,
    pageSize: 10,
    tableName: undefined,
    tableComment: undefined
});

const pageSelectOpen = ref(false);
const pageLoading = ref(true);
const pageList = ref([]);
const pageTotal = ref(0);
const selectedPageId = ref(null);
const selectedPageName = ref(null);
const pageQueryParams = reactive({
    pageNum: 1,
    pageSize: 10,
    pageName: undefined,
    pageCode: undefined
});

const testOpen = ref(false);
const testLoading = ref(false);
const testForm = reactive({
    name: '',
    code: '',
    method: 'GET',
    paramsStr: '{\n  "page": 1,\n  "perPage": 10\n}',
    response: ''
});

const data = reactive({
    form: {},
    queryParams: {
        pageNum: 1,
        pageSize: 10,
        name: undefined,
        code: undefined,
        type: undefined,
        status: undefined
    },
    rules: {
        name: [
            { required: true, message: "接口服务名称不能为空", trigger: "blur" }
        ],
        code: [
            { required: true, message: "服务编码不能为空", trigger: "blur" }
        ],
        type: [
            { required: true, message: "服务类型不能为空", trigger: "change" }
        ],
        modelId: [
            { required: true, message: "关联模型ID不能为空", trigger: "blur" }
        ],
        customSql: [
            { required: true, message: "自定义SQL不能为空", trigger: "blur" }
        ]
    }
});

const { queryParams, form, rules } = toRefs(data);

/** 查询列表 */
function getList() {
    loading.value = true;
    listDataService(queryParams.value).then(response => {
        dataServiceList.value = response.data?.records || response.rows || [];
        total.value = Number(response.data?.total || response.total) || 0;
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
        name: undefined,
        code: undefined,
        type: "2",
        modelId: undefined,
        modelName: undefined,
        pageId: undefined,
        pageName: undefined,
        configJson: undefined,
        customSql: undefined,
        status: "0",
        isCache: "0",
        cacheTime: 60,
        isLimit: "0",
        limitCount: 100,
        limitTime: 60,
        remark: undefined
    };
    columnList.value = [];
    helperModelId.value = null;
    helperModelName.value = null;
    proxy.resetForm("dataServiceRef");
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

/** 打开模型选择对话框 */
function handleOpenModelSelect(field) {
    currentSelectField.value = field;
    selectedModelId.value = form.value[field] || null;
    modelSelectOpen.value = true;
    getModelList();
}

/** 获取分页模型列表 */
function getModelList() {
    modelLoading.value = true;
    listModelTable(modelQueryParams).then(res => {
        modelList.value = res.data.records || res.rows;
        modelTotal.value = Number(res.data.total || res.total) || 0;
        modelLoading.value = false;
    });
}

/** 搜索关联模型 */
function handleModelQuery() {
    modelQueryParams.pageNum = 1;
    getModelList();
}

/** 重置关联模型搜索 */
function resetModelQuery() {
    modelQueryParams.tableName = undefined;
    modelQueryParams.tableComment = undefined;
    handleModelQuery();
}

/** 行点击选择 */
function handleModelSelect(row) {
    selectedModelId.value = row.id;
    selectedModelName.value = row.moduleName;
}

/** 确认选择关联模型 */
function confirmModelSelect() {
    if (!selectedModelId.value) {
        proxy.$modal.msgWarning("请选择一个模型");
        return;
    }
    if (currentSelectField.value === 'modelId') {
        form.value.modelId = selectedModelId.value;
        form.value.modelName = selectedModelName.value;
    } else if (currentSelectField.value === 'helperModelId') {
        helperModelId.value = selectedModelId.value;
        helperModelName.value = selectedModelName.value;
        handleModelChange(selectedModelId.value);
    }
    modelSelectOpen.value = false;
}

/** 打开页面选择对话框 */
function handleOpenPageSelect() {
    selectedPageId.value = form.value.pageId || null;
    pageSelectOpen.value = true;
    getPageList();
}

/** 获取分页页面列表 */
function getPageList() {
    pageLoading.value = true;
    listPageSource(pageQueryParams).then(res => {
        pageList.value = res.data?.records || res.rows || [];
        pageTotal.value = Number(res.data?.total || res.total) || 0;
        pageLoading.value = false;
    }).catch(() => {
        pageLoading.value = false;
    });
}

/** 搜索页面 */
function handlePageQuery() {
    pageQueryParams.pageNum = 1;
    getPageList();
}

/** 重置页面搜索 */
function resetPageQuery() {
    pageQueryParams.pageName = undefined;
    pageQueryParams.pageCode = undefined;
    handlePageQuery();
}

/** 页面行点击选择 */
function handlePageSelect(row) {
    selectedPageId.value = row.id;
    selectedPageName.value = row.pageName;
}

/** 确认选择关联页面 */
function confirmPageSelect() {
    if (!selectedPageId.value) {
        proxy.$modal.msgWarning("请选择一个页面");
        return;
    }
    form.value.pageId = selectedPageId.value;
    form.value.pageName = selectedPageName.value;
    pageSelectOpen.value = false;
}


/** 选中模型后获取字典 */
function handleModelChange(modelId) {
    columnList.value = [];
    if (modelId) {
        listModelColumn({ tableId: modelId, pageNum: 1, pageSize: 1000 }).then(res => {
            columnList.value = res.data?.records || res.rows;
        });
    }
}

/** 插入字段名到 SQL */
function insertColumn(columnName) {
    if (!form.value.customSql) {
        form.value.customSql = columnName;
    } else {
        form.value.customSql += " " + columnName;
    }
}

/** 新增按钮操作 */
function handleAdd() {
    reset();
    open.value = true;
    title.value = "添加数据服务";
}

/** 修改按钮操作 */
function handleUpdate(row) {
    reset();
    const idStr = row.id || ids.value;
    getDataService(idStr).then(response => {
        form.value = response.data;
        open.value = true;
        title.value = "修改数据服务";
    });
}

/** 状态修改 */
function handleStatusChange(row) {
    let text = row.status === "0" ? "启用" : "停用";
    proxy.$modal.confirm('确认要"' + text + '""' + row.name + '"服务吗？').then(function () {
        return updateDataService({ id: row.id, status: row.status });
    }).then(() => {
        proxy.$modal.msgSuccess(text + "成功");
    }).catch(function () {
        row.status = row.status === "0" ? "1" : "0";
    });
}

/** 提交按钮 */
function submitForm() {
    proxy.$refs["dataServiceRef"].validate(valid => {
        if (valid) {
            if (form.value.id != null) {
                updateDataService(form.value).then(response => {
                    proxy.$modal.msgSuccess("修改成功");
                    open.value = false;
                    getList();
                });
            } else {
                addDataService(form.value).then(response => {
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
    const idStr = row.id || ids.value;
    proxy.$modal.confirm('是否确认删除数据服务编号为"' + idStr + '"的数据项？').then(function () {
        return delDataService(idStr);
    }).then(() => {
        getList();
        proxy.$modal.msgSuccess("删除成功");
    }).catch(() => { });
}

/** 测试按钮操作 */
function handleTest(row) {
    testForm.name = row.name;
    testForm.code = row.code;
    testForm.method = 'GET';
    testForm.response = '';
    testOpen.value = true;
}

/** 执行接口测试 */
function handleExecuteTest() {
    let params = {};
    if (testForm.paramsStr) {
        try {
            params = JSON.parse(testForm.paramsStr);
        } catch (e) {
            proxy.$modal.msgError("JSON参数格式错误: " + e.message);
            return;
        }
    }
    testLoading.value = true;
    executeDataService(testForm.code, testForm.method, params).then(res => {
        testLoading.value = false;
        testForm.response = JSON.stringify(res, null, 2);
    }).catch(err => {
        testLoading.value = false;
        testForm.response = JSON.stringify(err, null, 2);
    });
}

getList();
</script>
