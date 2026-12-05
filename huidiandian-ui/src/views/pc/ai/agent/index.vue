<template>
    <div class="app-container">
        <!-- 查询表单 -->
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="90px">
            <el-form-item label="智能体名称" prop="agentName">
                <el-input v-model="queryParams.agentName" placeholder="请输入智能体名称" clearable
                    @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item label="智能体类别" prop="agentCategory">
                <el-select v-model="queryParams.agentCategory" placeholder="请选择类别" clearable>
                    <el-option label="业务助手" value="业务助手" />
                    <el-option label="数据分析" value="数据分析" />
                    <el-option label="流程审批" value="流程审批" />
                    <el-option label="知识问答" value="知识问答" />
                    <el-option label="代码开发" value="代码开发" />
                    <el-option label="其他" value="其他" />
                </el-select>
            </el-form-item>
            <el-form-item label="状态" prop="status">
                <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
                    <el-option label="全部" value="" />
                    <el-option label="草稿" value="DRAFT" />
                    <el-option label="已设计" value="DESIGNED" />
                    <el-option label="已构建" value="BUILT" />
                    <el-option label="运行中" value="RUNNING" />
                    <el-option label="已停止" value="STOPPED" />
                </el-select>
            </el-form-item>
            <el-form-item>
                <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
                <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            </el-form-item>
        </el-form>

        <!-- 操作工具栏 -->
        <div class="lc-operation-toolbar mb8">
            <el-button type="primary" plain icon="Plus" @click="handleAdd"
                v-hasPermi="['agent:add']">新增智能体</el-button>
            <el-button type="success" plain icon="Edit" :disabled="single" @click="handleUpdate"
                v-hasPermi="['agent:edit']">修改</el-button>
            <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete"
                v-hasPermi="['agent:remove']">删除</el-button>
            <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </div>

        <!-- 数据表格 -->
        <el-table ref="tableRef" v-loading="loading" :data="agentList" style="width: 100%"
            @selection-change="handleSelectionChange">
            <el-table-column type="selection" width="55" align="center" />
            <el-table-column type="index" label="序号" width="70" align="center" />
            <el-table-column label="智能体名称" align="center" prop="agentName" :show-overflow-tooltip="true">
                <template #default="scope">
                    <el-button link type="primary" @click="handleDetail(scope.row)">{{ scope.row.agentName }}</el-button>
                </template>
            </el-table-column>
            <el-table-column label="编码" align="center" prop="agentCode" width="150" :show-overflow-tooltip="true" />
            <el-table-column label="类别" align="center" prop="agentCategory" width="110">
                <template #default="scope">
                    <el-tag v-if="scope.row.agentCategory">{{ scope.row.agentCategory }}</el-tag>
                    <span v-else>-</span>
                </template>
            </el-table-column>
            <el-table-column label="状态" align="center" prop="status" width="100">
                <template #default="scope">
                    <el-tag :type="statusTagType(scope.row.status)">{{ statusText(scope.row.status) }}</el-tag>
                </template>
            </el-table-column>
            <el-table-column label="功能简介" align="center" prop="agentDescription" :show-overflow-tooltip="true" />
            <el-table-column label="是否重点页面" align="center" width="110">
                <template #default="scope">{{ scope.row.isKeyPage === '1' ? '是' : '否' }}</template>
            </el-table-column>
            <el-table-column label="优先级" align="center" prop="priority" width="90" />
            <el-table-column label="创建时间" align="center" prop="createTime" width="170" />
            <el-table-column label="操作" align="center" width="280" fixed="right">
                <template #default="scope">
                    <el-button link type="primary" icon="Edit" @click="handleDesign(scope.row)"
                        v-hasPermi="['agent:edit']">设计</el-button>
                    <el-button link type="warning" icon="Tools" @click="handleBuild(scope.row)"
                        v-hasPermi="['agent:build']">构建</el-button>
                    <el-button link type="success" icon="Monitor" @click="handleMonitor(scope.row)"
                        v-hasPermi="['agent:monitor']">监测</el-button>
                    <el-button link type="primary" icon="Link" @click="handleCall(scope.row)"
                        v-if="scope.row.octopAgentId">调用</el-button>
                    <el-button link type="primary" icon="Connection" @click="handlePageRel(scope.row)"
                        v-hasPermi="['agent:edit']">页面关联</el-button>
                </template>
            </el-table-column>
        </el-table>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize" @pagination="getList" />

        <!-- 新增/修改弹窗 -->
        <el-dialog :title="title" v-model="open" width="680px" append-to-body>
            <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
                <el-row :gutter="20">
                    <el-col :span="12">
                        <el-form-item label="智能体名称" prop="agentName">
                            <el-input v-model="form.agentName" placeholder="请输入智能体名称" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="智能体编码" prop="agentCode">
                            <el-input v-model="form.agentCode" placeholder="英文/下划线，唯一标识"
                                :disabled="form.id != null" />
                        </el-form-item>
                    </el-col>
                </el-row>
                <el-row :gutter="20">
                    <el-col :span="12">
                        <el-form-item label="所属应用系统" prop="appId">
                            <el-input v-model.number="form.appId" placeholder="请输入应用系统ID" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="所属子系统" prop="subsystemId">
                            <el-input v-model.number="form.subsystemId" placeholder="请输入子系统ID" />
                        </el-form-item>
                    </el-col>
                </el-row>
                <el-row :gutter="20">
                    <el-col :span="12">
                        <el-form-item label="智能体类别" prop="agentCategory">
                            <el-select v-model="form.agentCategory" placeholder="请选择类别" style="width:100%">
                                <el-option label="业务助手" value="业务助手" />
                                <el-option label="数据分析" value="数据分析" />
                                <el-option label="流程审批" value="流程审批" />
                                <el-option label="知识问答" value="知识问答" />
                                <el-option label="代码开发" value="代码开发" />
                                <el-option label="其他" value="其他" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="状态" prop="status">
                            <el-select v-model="form.status" placeholder="请选择状态" style="width:100%">
                                <el-option label="草稿" value="DRAFT" />
                                <el-option label="已设计" value="DESIGNED" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                </el-row>
                <el-form-item label="功能简介" prop="agentDescription">
                    <el-input v-model="form.agentDescription" type="textarea" :rows="3"
                        placeholder="请简要描述该智能体能做什么" />
                </el-form-item>
                <el-form-item label="关联模块">
                    <el-input v-model="form.relatedModules" placeholder='JSON数组，如 ["订单管理","发货管理"]' />
                </el-form-item>
                <el-form-item label="关联页面">
                    <el-input v-model="form.relatedPages" placeholder='JSON数组，如 [123, 456]' />
                </el-form-item>
                <el-row :gutter="20">
                    <el-col :span="12">
                        <el-form-item label="是否重点页面" prop="isKeyPage">
                            <el-select v-model="form.isKeyPage" placeholder="请选择" style="width:100%">
                                <el-option label="否" value="0" />
                                <el-option label="是" value="1" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="优先级" prop="priority">
                            <el-input-number v-model="form.priority" :min="0" :max="99" style="width:100%" />
                        </el-form-item>
                    </el-col>
                </el-row>
                <el-form-item label="备注">
                    <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="备注信息" />
                </el-form-item>
            </el-form>
            <template #footer>
                <div class="dialog-footer">
                    <el-button type="primary" @click="submitForm">确 定</el-button>
                    <el-button @click="cancel">取 消</el-button>
                </div>
            </template>
        </el-dialog>

        <!-- 页面关联（伴随时调用） -->
        <el-dialog title="页面关联（伴随时调用）" v-model="relOpen" width="760px" append-to-body>
            <div style="margin-bottom:12px;color:#909399;font-size:12px">
                关联后，PC 低代码页面会按 pageCode 显示智能体悬浮按钮；pageId 取 sys_lc_page_source.id。
            </div>
            <el-form :inline="true" :model="relForm">
                <el-form-item label="页面">
                    <el-select v-model="relForm.pageId" filterable placeholder="选择页面" style="width:280px" @change="onRelPageChange">
                        <el-option v-for="p in pageOptions" :key="p.id" :label="p.pageName + '（' + p.pageCode + '）'" :value="p.id" />
                    </el-select>
                </el-form-item>
                <el-form-item label="按钮名称">
                    <el-input v-model="relForm.buttonLabel" placeholder="默认智能体名称" style="width:170px" />
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" @click="submitRel">添加</el-button>
                </el-form-item>
            </el-form>
            <el-table :data="relList" size="small">
                <el-table-column label="页面" prop="pageName" />
                <el-table-column label="pageCode" prop="pageCode" width="180" />
                <el-table-column label="按钮名称" prop="buttonLabel" width="170" />
                <el-table-column label="启用" width="80">
                    <template #default="s">{{ s.row.enabled === '1' ? '是' : '否' }}</template>
                </el-table-column>
                <el-table-column label="操作" width="90">
                    <template #default="s"><el-button link type="danger" @click="delRel(s.row.id)">删除</el-button></template>
                </el-table-column>
            </el-table>
        </el-dialog>
    </div>
</template>

<script setup name="AgentIndex">
import { listAgent, getAgent, addAgent, updateAgent, delAgent,
    listPageRelByAgent, addPageRel, delPageRel, getAgentOctopUrl } from "@/api/ai/agent";
import { listPageSource } from "@/api/lowCode/dynamicPage";

const { proxy } = getCurrentInstance();

const agentList = ref([]);
const open = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");

// 页面关联
const relOpen = ref(false);
const relAgent = ref(null);
const relList = ref([]);
const pageOptions = ref([]);
const relForm = ref({ pageId: undefined, pageCode: "", pageName: "", buttonLabel: "" });

function loadPageOptions() {
    listPageSource({ pageNum: 1, pageSize: 500 }).then(r => { pageOptions.value = r.rows || []; }).catch(() => {});
}

function loadRels(agentId) {
    listPageRelByAgent(agentId).then(r => { relList.value = r.data || []; }).catch(() => {});
}

function handlePageRel(row) {
    relAgent.value = row;
    relForm.value = { pageId: undefined, pageCode: "", pageName: "", buttonLabel: "" };
    relOpen.value = true;
    loadPageOptions();
    loadRels(row.id);
}

function onRelPageChange(pageId) {
    const page = pageOptions.value.find(p => p.id === pageId);
    if (page) {
        relForm.value.pageCode = page.pageCode;
        relForm.value.pageName = page.pageName;
    }
}

function submitRel() {
    if (!relForm.value.pageId) {
        proxy.$modal.msgWarning("请选择页面");
        return;
    }
    addPageRel({
        ...relForm.value,
        agentId: relAgent.value.id,
        appId: relAgent.value.appId,
        buttonPosition: "BOTTOM_RIGHT",
        drawerPosition: "RIGHT",
        drawerWidth: "520px",
        enabled: "1",
        sortOrder: 0
    }).then(() => {
        proxy.$modal.msgSuccess("已添加");
        relForm.value = { pageId: undefined, pageCode: "", pageName: "", buttonLabel: "" };
        loadRels(relAgent.value.id);
    });
}

function delRel(id) {
    proxy.$modal.confirm("确认删除该页面关联？").then(() => delPageRel(id)).then(() => {
        loadRels(relAgent.value.id);
    }).catch(() => {});
}

const data = reactive({
    form: {},
    queryParams: {
        pageNum: 1,
        pageSize: 10,
        agentName: undefined,
        agentCategory: undefined,
        status: undefined
    },
    rules: {
        agentName: [{ required: true, message: "智能体名称不能为空", trigger: "blur" }],
        agentCode: [
            { required: true, message: "智能体编码不能为空", trigger: "blur" },
            { pattern: /^[a-zA-Z][a-zA-Z0-9_]*$/, message: "编码以字母开头，只允许字母/数字/下划线", trigger: "blur" }
        ],
        appId: [{ required: true, message: "请输入所属应用系统ID", trigger: "blur" }],
        subsystemId: [{ required: true, message: "请输入所属子系统ID", trigger: "blur" }]
    }
});

const { queryParams, form, rules } = toRefs(data);

/** 状态标签颜色 */
function statusTagType(status) {
    const map = { DRAFT: 'info', DESIGNED: 'warning', BUILT: '', RUNNING: 'success', STOPPED: 'danger', ERROR: 'danger' };
    return map[status] || 'info';
}

/** 状态文字 */
function statusText(status) {
    const map = { DRAFT: '草稿', DESIGNED: '已设计', BUILT: '已构建', RUNNING: '运行中', STOPPED: '已停止', ERROR: '异常' };
    return map[status] || status;
}

/** 查询列表 */
function getList() {
    loading.value = true;
    listAgent(queryParams.value).then(response => {
        agentList.value = response.rows;
        total.value = response.total;
        loading.value = false;
    }).catch(() => { loading.value = false; });
}

/** 搜索 */
function handleQuery() {
    queryParams.value.pageNum = 1;
    getList();
}

/** 重置搜索 */
function resetQuery() {
    proxy.resetForm("queryRef");
    handleQuery();
}

/** 多选变化 */
function handleSelectionChange(selection) {
    ids.value = selection.map(item => item.id);
    single.value = selection.length != 1;
    multiple.value = !selection.length;
}

/** 表单重置 */
function reset() {
    form.value = {
        id: undefined, agentName: undefined, agentCode: undefined,
        agentDescription: undefined, agentCategory: undefined,
        appId: undefined, subsystemId: undefined,
        relatedModules: undefined, relatedPages: undefined,
        isKeyPage: '0', status: 'DRAFT', priority: 0,
        remark: undefined
    };
    proxy.resetForm("formRef");
}

/** 新增按钮 */
function handleAdd() {
    reset();
    open.value = true;
    title.value = "新增智能体";
}

/** 修改按钮 */
function handleUpdate() {
    reset();
    const id = ids.value[0];
    getAgent(id).then(response => {
        form.value = response.data;
        open.value = true;
        title.value = "修改智能体";
    });
}

/** 详情/跳转设计 */
function handleDetail(row) {
    handleDesign(row);
}

/** 进入详细设计 */
function handleDesign(row) {
    const agentId = row.id || ids.value[0];
    proxy.$router.push({ path: '/ai/agent/design/' + agentId });
}

/** 进入构建部署 */
function handleBuild(row) {
    const agentId = row.id || ids.value[0];
    proxy.$router.push({ path: '/ai/agent/build/' + agentId });
}

/** 进入监测 */
function handleMonitor(row) {
    proxy.$router.push({ path: '/ai/agent/monitor', query: { agentId: row.id } });
}

/** 独立调用（OCTOP对话页） */
function handleCall(row) {
    if (!row.octopAgentSlug) {
        proxy.$modal.msgWarning("该智能体尚未构建到智能体AI中台，请先执行构建");
        return;
    }
    getAgentOctopUrl(row.id).then(res => {
        if (!res.chatUrl) {
            proxy.$modal.msgWarning("未获取到智能体AI中台对话地址，请检查平台智能体AI中台配置");
            return;
        }
        window.open(res.chatUrl, '_blank');
    }).catch(() => {
        proxy.$modal.msgError("获取智能体AI中台对话地址失败");
    });
}

/** 提交表单 */
function submitForm() {
    proxy.$refs["formRef"].validate(valid => {
        if (!valid) return;
        if (form.value.id != null) {
            updateAgent(form.value).then(() => {
                proxy.$modal.msgSuccess("修改成功");
                open.value = false;
                getList();
            });
        } else {
            addAgent(form.value).then(() => {
                proxy.$modal.msgSuccess("新增成功");
                open.value = false;
                getList();
            });
        }
    });
}

/** 取消弹窗 */
function cancel() {
    open.value = false;
    reset();
}

/** 删除 */
function handleDelete(row) {
    const idsVal = row.id || ids.value;
    proxy.$modal.confirm('是否确认删除智能体编号为"' + idsVal + '"的数据项？').then(() => {
        return delAgent(idsVal);
    }).then(() => {
        getList();
        proxy.$modal.msgSuccess("删除成功");
    }).catch(() => {});
}

onMounted(() => {
    getList();
});
</script>

<style scoped>
.app-container { padding: 20px; }
</style>
