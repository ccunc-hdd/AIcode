<template>
    <div class="app-container">
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="lc-query-form">
            <el-form-item prop="name">
                <el-input v-model="queryParams.name" placeholder="请输入接口服务名称" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item prop="code">
                <el-input v-model="queryParams.code" placeholder="请输入服务编码" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item prop="type">
                <el-select v-model="queryParams.type" placeholder="请选择服务类型" clearable>
                    <el-option label="全部" value="" />
                    <el-option label="基于模型配置" value="1" />
                    <el-option label="自定义SQL查询" value="2" />
                </el-select>
            </el-form-item>
            <el-form-item prop="status">
                <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
                    <el-option label="全部" value="" />
                    <el-option label="正常" value="0" />
                    <el-option label="停用" value="1" />
                </el-select>
            </el-form-item>
        </el-form>

        <div class="lc-operation-toolbar mb8">
            <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            <el-button type="primary" plain icon="Plus" @click="handleAdd"
                v-hasPermi="['lowcode:dataService:add']">添加</el-button>
            <el-button type="success" plain icon="Edit" :disabled="single" @click="handleUpdate"
                v-hasPermi="['lowcode:dataService:edit']">修改</el-button>
            <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete"
                v-hasPermi="['lowcode:dataService:remove']">删除</el-button>
            <el-button type="primary" plain icon="VideoPlay" :disabled="single"
                @click="handleTest(selectedRows[0])">测试</el-button>
            <el-button type="primary" plain icon="DocumentCopy" :disabled="single"
                @click="handleCopyServiceUsage(selectedRows[0])">复制调用</el-button>
            <el-button type="primary" plain icon="Tickets" :disabled="single"
                @click="handleLog(selectedRows[0])">日志</el-button>
            <el-button type="primary" plain icon="Clock" :disabled="single"
                @click="handleVersion(selectedRows[0])">历史版本</el-button>
            <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </div>

        <!-- 列表展示 -->
        <el-table ref="rowSelectionTableRef" v-loading="loading" :data="dataServiceList" style="width: 100%"
            @selection-change="handleSelectionChange" @row-click="handleTableRowClick">
            <el-table-column type="selection" width="55" align="center" />
            <el-table-column type="index" label="序号" width="70" align="center" />
            <el-table-column label="服务名称" align="center" prop="name" :show-overflow-tooltip="true">
                <template #default="scope">
                    <el-button link type="primary" @click="handleUpdate(scope.row)">{{ scope.row.name }}</el-button>
                </template>
            </el-table-column>
            <el-table-column label="服务编码" align="center" prop="code" width="200" :show-overflow-tooltip="true" />
            <el-table-column label="服务类型" align="center" prop="type" width="120">
                <template #default="scope">
                    <span>{{ scope.row.type === '1' ? '模型配置' : '自定义SQL' }}</span>
                </template>
            </el-table-column>
            <el-table-column label="状态" align="center" prop="status" width="100">
                <template #default="scope">
                    <el-switch v-model="scope.row.status" active-value="0" inactive-value="1"
                        @change="handleStatusChange(scope.row)"></el-switch>
                </template>
            </el-table-column>
            <el-table-column label="缓存结果" align="center" prop="isCache" width="110">
                <template #default="scope">
                    <el-tag :type="scope.row.isCache === '1' ? 'success' : 'info'" size="small">
                        {{ scope.row.isCache === '1' ? '是' : '否' }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column label="创建时间" align="center" prop="createTime" width="180">
                <template #default="scope">
                    <span>{{ parseTime(scope.row.createTime) }}</span>
                </template>
            </el-table-column>
        </el-table>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize" @pagination="getList" />

        <!-- 添加或修改数据服务对话框 -->
        <DataServiceDialog v-model="open" :title="title" :data="serviceData" @success="getList" />

        <!-- 测试配置执行 对话框 -->
        <ApiTestDialog v-model="testOpen" :data="testData" />

        <!-- 历史版本抽屉 -->
        <DataServiceVersionDialog v-model="versionOpen" :service-code="versionData.code" :service-name="versionData.name"
            :current-version="versionData.version" :current-sql="versionData.customSql" @success="getList" />


        <!-- 调用日志对话框 -->
        <el-dialog title="调用日志" v-model="logOpen" width="1000px" append-to-body>
            <el-table v-loading="logLoading" :data="logList">
                <el-table-column label="调用时间" align="center" prop="createTime" width="160">
                    <template #default="scope">
                        <span>{{ parseTime(scope.row.createTime) }}</span>
                    </template>
                </el-table-column>
                <el-table-column label="调用IP" align="center" prop="ipaddr" width="140" :show-overflow-tooltip="true" />
                <el-table-column label="状态" align="center" prop="status" width="80">
                    <template #default="scope">
                        <el-tag :type="scope.row.status === '0' ? 'success' : 'danger'">
                            {{ scope.row.status === '0' ? '成功' : '失败' }}
                        </el-tag>
                    </template>
                </el-table-column>
                <el-table-column label="耗时(ms)" align="center" prop="costTime" width="100" />
                <el-table-column label="请求参数" align="center" prop="requestParams" :show-overflow-tooltip="true" />
                <el-table-column label="错误信息" align="center" prop="errorMessage" :show-overflow-tooltip="true" />
            </el-table>
            <pagination v-show="logTotal > 0" :total="logTotal" v-model:page="logQueryParams.pageNum"
                v-model:limit="logQueryParams.pageSize" @pagination="getLogList" />
            <template #footer>
                <div class="dialog-footer">
                    <el-button @click="logOpen = false">关 闭</el-button>
                </div>
            </template>
        </el-dialog>

    </div>
</template>

<script setup name="DataService">
import { listDataService, getDataService, delDataService, listDataServiceLog, updateDataService } from "@/api/lowCode/dataService";
import { parseTime, copyText } from '@/utils/huidiandian';
import { getCurrentInstance, ref, reactive } from 'vue';
import ApiTestDialog from '@/components/lowCode/ApiTestDialog';
import DataServiceDialog from '@/components/lowCode/DataServiceDialog';
import DataServiceVersionDialog from '@/components/lowCode/DataServiceVersionDialog';
import { useTableRowSelection } from "@/utils/tableRowSelection";

const { rowSelectionTableRef, handleTableRowClick } = useTableRowSelection();
const { proxy } = getCurrentInstance();

const serviceData = ref({});

const testOpen = ref(false);
const testData = ref({});

const logOpen = ref(false);
const logLoading = ref(false);
const logList = ref([]);
const logTotal = ref(0);
const logQueryParams = reactive({
    pageNum: 1,
    pageSize: 10,
    serviceCode: undefined
});

const versionOpen = ref(false);
const versionData = ref({});

const dataServiceList = ref([]);
const open = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const selectedRows = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");

const queryParams = reactive({
    pageNum: 1,
    pageSize: 10,
    name: undefined,
    code: undefined,
    type: undefined,
    status: undefined
});

/** 查询列表 */
function getList() {
    loading.value = true;
    listDataService(queryParams).then(response => {
        dataServiceList.value = response.data?.records || response.rows || [];
        total.value = Number(response.data?.total || response.total) || 0;
        loading.value = false;
    });
}

/** 搜索按钮操作 */
function handleQuery() {
    queryParams.pageNum = 1;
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
    selectedRows.value = selection;
    single.value = selection.length != 1;
    multiple.value = !selection.length;
}

/** 新增按钮操作 */
function handleAdd() {
    serviceData.value = {};
    open.value = true;
    title.value = "添加数据服务";
}

/** 修改按钮操作 */
function handleUpdate(row) {
    const id = row.id || ids.value[0];
    getDataService(id).then(response => {
        serviceData.value = response.data;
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

/** 复制数据服务接口调用 */
function handleCopyServiceUsage(row) {
    const method = (row.method || 'GET').toLowerCase();
    const paramField = method === 'get' ? 'params' : 'data';
    const codeSnippet = `request({
    url: '/lowcode/api/execute/${row.code}',
    method: '${method}',
    ${paramField}: {}
}).then(res => {
    console.log('数据服务[${row.name}]返回结果:', res);
}).catch(err => {
    console.error(err);
});`;

    copyText(codeSnippet).then(() => {
        proxy.$modal.msgSuccess("接口调用代码已复制至剪贴板");
    }).catch(err => {
        proxy.$modal.msgError("复制失败");
    });
}

/** 测试按钮操作 */
function handleTest(row) {
    testData.value = { ...row };
    testOpen.value = true;
}

/** 日志按钮操作 */
function handleLog(row) {
    logOpen.value = true;
    logQueryParams.serviceCode = row.code;
    getLogList();
}

/** 历史版本按钮操作 */
function handleVersion(row) {
    versionData.value = row;
    versionOpen.value = true;
}

/** 查询日志记录 */
function getLogList() {
    logLoading.value = true;
    listDataServiceLog(logQueryParams).then(response => {
        logList.value = response.rows || response.data?.records || [];
        logTotal.value = response.total || response.data?.total || 0;
        logLoading.value = false;
    });
}

getList();
</script>
