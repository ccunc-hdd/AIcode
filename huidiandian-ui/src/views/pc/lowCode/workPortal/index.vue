<template>
    <div class="app-container">
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="90px">
            <el-form-item label="门户名称" prop="portalName">
                <el-input v-model="queryParams.portalName" placeholder="请输入工作门户名称" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item>
                <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
                <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
            <el-col :span="1.5">
                <el-button type="primary" plain icon="Plus" @click="handleAdd"
                    v-hasPermi="['lowcode:workPortal:add']">新增</el-button>
            </el-col>
            <el-col :span="1.5">
                <el-button type="success" plain icon="Edit" :disabled="single" @click="handleUpdate"
                    v-hasPermi="['lowcode:workPortal:edit']">修改</el-button>
            </el-col>
            <el-col :span="1.5">
                <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete"
                    v-hasPermi="['lowcode:workPortal:remove']">删除</el-button>
            </el-col>
            <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
        </el-row>

        <el-table v-loading="loading" :data="portalList" @selection-change="handleSelectionChange">
            <el-table-column type="selection" width="55" align="center" />
            <el-table-column label="门户名称" align="center" prop="portalName" min-width="160" :show-overflow-tooltip="true" />
            <el-table-column label="所属子系统" align="center" prop="categoryName" min-width="120">
                <template #default="scope">
                    {{ scope.row.categoryName || '—' }}
                </template>
            </el-table-column>
            <el-table-column label="主模块" align="center" prop="mainModelName" min-width="120" />
            <el-table-column label="待办消息" align="center" prop="showTodoMsg" width="90">
                <template #default="scope">
                    {{ scope.row.showTodoMsg === '1' ? '显示' : '不显示' }}
                </template>
            </el-table-column>
            <el-table-column label="发布状态" align="center" prop="publishStatus" width="90">
                <template #default="scope">
                    <el-tag :type="scope.row.publishStatus === '1' ? 'success' : 'info'">
                        {{ scope.row.publishStatus === '1' ? '已生成' : '未生成' }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column label="创建时间" align="center" prop="createTime" width="170">
                <template #default="scope">{{ parseTime(scope.row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" align="center" width="240" fixed="right">
                <template #default="scope">
                    <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)"
                        v-hasPermi="['lowcode:workPortal:edit']">配置</el-button>
                    <el-button link type="primary" icon="Promotion" @click="handleGenerate(scope.row)"
                        v-hasPermi="['lowcode:workPortal:generate']">生成页面</el-button>
                    <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)"
                        v-hasPermi="['lowcode:workPortal:remove']">删除</el-button>
                </template>
            </el-table-column>
        </el-table>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize" @pagination="getList" />

        <el-dialog :title="title" v-model="open" width="1100px" append-to-body destroy-on-close top="5vh">
            <el-steps :active="activeStep" finish-status="success" align-center class="wp-config-steps">
                <el-step title="基础配置" />
                <el-step title="业务阶段配置" />
                <el-step title="统计分析阶段配置" />
            </el-steps>

            <div class="wp-step-content">
                <div v-show="activeStep === 0">
                    <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
                        <el-row :gutter="16">
                            <el-col :span="12">
                                <el-form-item label="工作门户名称" prop="portalName">
                                    <el-input v-model="form.portalName" placeholder="请输入工作门户名称" />
                                </el-form-item>
                            </el-col>
                            <el-col :span="12">
                                <el-form-item label="主模块" prop="mainModelId">
                                    <el-input v-model="form.mainModelName" placeholder="请选择主模块" readonly>
                                        <template #append>
                                            <el-button icon="Search" @click="openModelDialog" />
                                        </template>
                                    </el-input>
                                </el-form-item>
                            </el-col>
                            <el-col :span="12">
                                <el-form-item label="待办消息" prop="showTodoMsg">
                                    <el-radio-group v-model="form.showTodoMsg">
                                        <el-radio label="1">显示</el-radio>
                                        <el-radio label="0">不显示</el-radio>
                                    </el-radio-group>
                                </el-form-item>
                            </el-col>
                            <el-col :span="24">
                                <el-form-item label="备注说明" prop="remark">
                                    <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" />
                                </el-form-item>
                            </el-col>
                        </el-row>
                    </el-form>
                </div>

                <div v-show="activeStep === 1">
                    <el-button type="primary" plain icon="Plus" size="small" @click="addBizStage" class="mb8">新增阶段</el-button>
                    <el-empty v-if="!form.bizStages || !form.bizStages.length" description="暂未添加业务阶段" />
                    <div v-for="(stage, idx) in form.bizStages" :key="idx" class="wp-biz-card">
                        <div class="wp-biz-card-header">
                            <span class="wp-biz-card-title">阶段 {{ idx + 1 }}</span>
                            <el-button link type="danger" icon="Delete" @click="removeBizStage(idx)">删除</el-button>
                        </div>
                        <el-form label-width="100px">
                            <el-row :gutter="20">
                                <el-col :span="12">
                                    <el-form-item label="阶段名称">
                                        <el-input v-model="stage.stageName" placeholder="请输入阶段名称" />
                                    </el-form-item>
                                </el-col>
                                <el-col :span="12">
                                    <el-form-item label="序号">
                                        <el-input-number v-model="stage.orderNum" :min="0" controls-position="right" style="width: 100%" />
                                    </el-form-item>
                                </el-col>
                                <el-col :span="12">
                                    <el-form-item label="主模块分页">
                                        <el-switch v-model="stage.showMainPagination" active-value="1" inactive-value="0" />
                                    </el-form-item>
                                </el-col>
                                <el-col :span="12">
                                    <el-form-item label="主模块查询">
                                        <el-switch v-model="stage.showMainQuery" active-value="1" inactive-value="0" />
                                    </el-form-item>
                                </el-col>
                                <el-col :span="12">
                                    <el-form-item label="子模块">
                                        <el-select v-model="stage.subModelIdList" multiple filterable placeholder="选择子模块（可搜索表名）" style="width: 100%">
                                            <el-option v-for="m in filteredSubModelOptions" :key="m.id" :label="m.moduleName + ' (' + m.tableName + ')'" :value="m.id" />
                                        </el-select>
                                    </el-form-item>
                                </el-col>
                                <el-col :span="12">
                                    <el-form-item label="子模块链接">
                                        <el-select v-model="stage.subLinkType" style="width: 100%">
                                            <el-option label="主模块数据" value="0" />
                                            <el-option label="子模块数据" value="1" />
                                        </el-select>
                                    </el-form-item>
                                </el-col>
                                <el-col :span="12">
                                    <el-form-item label="角标">
                                        <el-switch v-model="stage.showSubBadge" active-value="1" inactive-value="0" />
                                    </el-form-item>
                                </el-col>
                                <el-col :span="12">
                                    <el-form-item label="进度条">
                                        <el-switch v-model="stage.showProgressBar" active-value="1" inactive-value="0" />
                                    </el-form-item>
                                </el-col>
                                <el-col :span="12">
                                    <el-form-item label="其他模块">
                                        <el-select v-model="stage.otherModelIdList" multiple filterable placeholder="关联模块（可搜索表名）" style="width: 100%">
                                            <el-option v-for="m in filteredSubModelOptions" :key="m.id" :label="m.moduleName + ' (' + m.tableName + ')'" :value="m.id" />
                                        </el-select>
                                    </el-form-item>
                                </el-col>
                                <el-col :span="12">
                                    <el-form-item label="工作台">
                                        <el-select v-model="stage.workbenchPageId" placeholder="选择工作台" clearable style="width: 100%">
                                            <el-option v-for="p in pageOptions" :key="p.id" :label="p.pageName" :value="p.id" />
                                        </el-select>
                                    </el-form-item>
                                </el-col>
                                <el-col :span="12">
                                    <el-form-item label="备注">
                                        <el-input v-model="stage.remark" placeholder="备注" />
                                    </el-form-item>
                                </el-col>
                            </el-row>
                        </el-form>
                    </div>
                </div>

                <div v-show="activeStep === 2">
                    <el-button type="primary" plain icon="Plus" size="small" @click="addStatStage" class="mb8">新增统计项</el-button>
                    <el-table :data="form.statStages" border>
                        <el-table-column label="名称" min-width="120">
                            <template #default="scope">
                                <el-input v-model="scope.row.stageName" placeholder="名称" />
                            </template>
                        </el-table-column>
                        <el-table-column label="序号" width="90">
                            <template #default="scope">
                                <el-input-number v-model="scope.row.orderNum" :min="1" controls-position="right" style="width: 100%" />
                            </template>
                        </el-table-column>
                        <el-table-column label="类型" width="110">
                            <template #default="scope">
                                <el-select v-model="scope.row.stageType" style="width: 100%">
                                    <el-option label="页面" value="0" />
                                    <el-option label="图表" value="1" />
                                </el-select>
                            </template>
                        </el-table-column>
                        <el-table-column label="选择页面" min-width="140">
                            <template #default="scope">
                                <el-select v-if="scope.row.stageType === '0'" v-model="scope.row.pageId" placeholder="选择页面"
                                    clearable filterable style="width: 100%">
                                    <el-option v-for="p in allPageOptions" :key="p.id" :label="p.pageName" :value="p.id" />
                                </el-select>
                                <span v-else class="text-muted">—</span>
                            </template>
                        </el-table-column>
                        <el-table-column label="选择模块" min-width="130">
                            <template #default="scope">
                                <el-select v-if="scope.row.stageType === '1'" v-model="scope.row.modelId" placeholder="选择模块"
                                    style="width: 100%" @change="(v) => onStatModelChange(scope.row, v)">
                                    <el-option v-for="m in modelOptions" :key="m.id" :label="m.moduleName" :value="m.id" />
                                </el-select>
                                <span v-else class="text-muted">—</span>
                            </template>
                        </el-table-column>
                        <el-table-column label="选择字段" min-width="130">
                            <template #default="scope">
                                <el-select v-if="scope.row.stageType === '1'" v-model="scope.row.fieldId" placeholder="选择字段"
                                    style="width: 100%">
                                    <el-option v-for="f in (scope.row.fieldOptions || [])" :key="f.id"
                                        :label="f.columnComment" :value="f.id" />
                                </el-select>
                                <span v-else class="text-muted">—</span>
                            </template>
                        </el-table-column>
                        <el-table-column label="备注" min-width="120">
                            <template #default="scope">
                                <el-input v-model="scope.row.remark" placeholder="备注" />
                            </template>
                        </el-table-column>
                        <el-table-column label="操作" width="70" align="center">
                            <template #default="scope">
                                <el-button link type="danger" icon="Delete" @click="removeStatStage(scope.$index)" />
                            </template>
                        </el-table-column>
                    </el-table>
                </div>
            </div>

            <template #footer>
                <el-button @click="open = false">取 消</el-button>
                <el-button v-if="activeStep > 0" @click="prevStep">上一步</el-button>
                <el-button v-if="activeStep < 2" type="primary" @click="nextStep">下一步</el-button>
                <el-button v-if="activeStep === 2" type="primary" @click="submitForm">保 存</el-button>
            </template>
        </el-dialog>

        <!-- 选择主模块 -->
        <el-dialog title="选择主模块" v-model="modelDialogOpen" width="800px" append-to-body destroy-on-close>
            <el-form :model="modelQueryParams" inline @submit.prevent>
                <el-form-item label="模块名称">
                    <el-input v-model="modelQueryParams.moduleName" placeholder="请输入模块名称" clearable
                        @keyup.enter="filterModelList" />
                </el-form-item>
                <el-form-item label="表名称">
                    <el-input v-model="modelQueryParams.tableName" placeholder="请输入表名称" clearable
                        @keyup.enter="filterModelList" />
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" icon="Search" @click="filterModelList">搜索</el-button>
                    <el-button icon="Refresh" @click="resetModelQuery">重置</el-button>
                </el-form-item>
            </el-form>
            <el-table v-loading="modelDialogLoading" :data="pagedModelList" @row-click="handleModelRowClick">
                <el-table-column label="选择" width="60" align="center">
                    <template #default="scope">
                        <el-radio v-model="selectedModelId" :value="scope.row.id">{{ '' }}</el-radio>
                    </template>
                </el-table-column>
                <el-table-column label="模块名称" prop="moduleName" min-width="160" :show-overflow-tooltip="true" />
                <el-table-column label="表名称" prop="tableName" min-width="160" :show-overflow-tooltip="true" />
                <el-table-column label="描述" prop="tableComment" min-width="160" :show-overflow-tooltip="true" />
            </el-table>
            <pagination v-show="modelDialogTotal > 0" :total="modelDialogTotal"
                v-model:page="modelDialogPage" v-model:limit="modelDialogPageSize"
                @pagination="updatePagedModelList" />
            <template #footer>
                <el-button type="primary" @click="confirmModelSelect">确 定</el-button>
                <el-button @click="modelDialogOpen = false">取 消</el-button>
            </template>
        </el-dialog>
    </div>
</template>

<script setup name="WorkPortal">
import {
    listWorkPortal, getWorkPortal, addWorkPortal, updateWorkPortal,
    delWorkPortal, generateWorkPortalPage, getPortalConfigJson, listPortalModels, listPortalSubModels,
    listPortalPages, listPortalSelectFields
} from '@/api/lowCode/workPortal'
import { buildWorkPortalSfcTemplate } from '@/utils/sfcGenerator'
import { computed, getCurrentInstance, reactive, ref, toRefs } from 'vue'

const { proxy } = getCurrentInstance()

const portalList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref('')
const activeStep = ref(0)
const modelOptions = ref([])
const subModelOptions = ref([])
const filteredSubModelOptions = computed(() => {
    const mainId = form.value.mainModelId
    if (!mainId) return subModelOptions.value
    return subModelOptions.value.filter(m => m.id !== mainId)
})
const pageOptions = ref([])
const allPageOptions = ref([])
const modelDialogOpen = ref(false)
const modelDialogLoading = ref(false)
const modelListAll = ref([])
const filteredModelList = ref([])
const pagedModelList = ref([])
const modelDialogTotal = ref(0)
const modelDialogPage = ref(1)
const modelDialogPageSize = ref(10)
const selectedModelId = ref(undefined)
const selectedModelName = ref('')
const modelQueryParams = reactive({
    moduleName: undefined,
    tableName: undefined
})

const data = reactive({
    form: {},
    queryParams: {
        pageNum: 1,
        pageSize: 10,
        portalName: undefined
    },
    rules: {
        portalName: [{ required: true, message: '工作门户名称不能为空', trigger: 'blur' }],
        mainModelId: [{ required: true, message: '请选择主模块', trigger: 'change' }]
    }
})

const { queryParams, form, rules } = toRefs(data)

function getList() {
    loading.value = true
    listWorkPortal(queryParams.value).then(res => {
        portalList.value = res.rows
        total.value = res.total
        loading.value = false
    })
}

function openModelDialog() {
    selectedModelId.value = form.value.mainModelId
    selectedModelName.value = form.value.mainModelName || ''
    modelQueryParams.moduleName = undefined
    modelQueryParams.tableName = undefined
    modelDialogOpen.value = true
    loadModelListForDialog()
}

function loadModelListForDialog() {
    modelDialogLoading.value = true
    listPortalModels().then(res => {
        modelListAll.value = res.data || []
        filterModelList()
        modelDialogLoading.value = false
    }).catch(() => {
        modelDialogLoading.value = false
    })
}

function filterModelList() {
    const nameKw = (modelQueryParams.moduleName || '').trim().toLowerCase()
    const tableKw = (modelQueryParams.tableName || '').trim().toLowerCase()
    filteredModelList.value = modelListAll.value.filter(m => {
        const matchName = !nameKw || (m.moduleName || '').toLowerCase().includes(nameKw)
        const matchTable = !tableKw || (m.tableName || '').toLowerCase().includes(tableKw)
        return matchName && matchTable
    })
    modelDialogPage.value = 1
    updatePagedModelList()
}

function updatePagedModelList() {
    modelDialogTotal.value = filteredModelList.value.length
    const start = (modelDialogPage.value - 1) * modelDialogPageSize.value
    pagedModelList.value = filteredModelList.value.slice(start, start + modelDialogPageSize.value)
}

function resetModelQuery() {
    modelQueryParams.moduleName = undefined
    modelQueryParams.tableName = undefined
    modelDialogPage.value = 1
    filterModelList()
}

function handleModelRowClick(row) {
    selectedModelId.value = row.id
    selectedModelName.value = row.moduleName
}

function confirmModelSelect() {
    if (!selectedModelId.value) {
        proxy.$modal.msgWarning('请选择主模块')
        return
    }
    form.value.mainModelId = selectedModelId.value
    form.value.mainModelName = selectedModelName.value
    modelDialogOpen.value = false
    onMainModelChange(form.value.mainModelId)
}

function onMainModelChange(mainModelId) {
    if (!mainModelId) {
        subModelOptions.value = []
        modelOptions.value = []
        pageOptions.value = []
        allPageOptions.value = []
        return
    }
    listPortalSubModels(mainModelId).then(res => {
        subModelOptions.value = res.data || []
    })
    listPortalModels().then(res => {
        modelOptions.value = res.data || []
    })
    listPortalPages(mainModelId, 'workbench').then(res => {
        pageOptions.value = res.data || []
    })
    listPortalPages(mainModelId).then(res => {
        allPageOptions.value = res.data || []
    })
}

function onStatModelChange(row, modelId) {
    row.fieldId = undefined
    row.fieldOptions = []
    if (modelId) {
        listPortalSelectFields(modelId).then(res => {
            row.fieldOptions = res.data || []
        })
    }
}

function resetFormData() {
    form.value = {
        id: undefined,
        portalName: undefined,
        mainModelId: undefined,
        mainModelName: undefined,
        showTodoMsg: '1',
        remark: undefined,
        bizStages: [],
        statStages: []
    }
}

function parseStageIds(jsonStr) {
    if (!jsonStr) return []
    try {
        const arr = JSON.parse(jsonStr)
        return arr.map(v => typeof v === 'number' ? v : Number(v))
    } catch {
        return []
    }
}

function validateBaseStep() {
    return new Promise(resolve => {
        proxy.$refs.formRef.validate(valid => resolve(valid))
    })
}

function prevStep() {
    if (activeStep.value > 0) {
        activeStep.value--
    }
}

async function nextStep() {
    if (activeStep.value === 0) {
        const valid = await validateBaseStep()
        if (!valid) {
            return
        }
    }
    if (activeStep.value < 2) {
        activeStep.value++
    }
}

function handleAdd() {
    resetFormData()
    activeStep.value = 0
    open.value = true
    title.value = '新增通用工作门户配置'
}

function handleUpdate(row) {
    resetFormData()
    const id = row.id || ids.value[0]
    getWorkPortal(id).then(res => {
        const data = res.data
        form.value = {
            ...data,
            bizStages: (data.bizStages || []).map(s => ({
                ...s,
                subModelIdList: parseStageIds(s.subModelIds),
                otherModelIdList: parseStageIds(s.otherModelIds)
            })),
            statStages: (data.statStages || []).map(s => ({ ...s, fieldOptions: [] }))
        }
        onMainModelChange(form.value.mainModelId)
        form.value.statStages.forEach(s => {
            if (s.modelId) onStatModelChange(s, s.modelId)
        })
        activeStep.value = 0
        open.value = true
        title.value = '修改通用工作门户配置'
    })
}

function addBizStage() {
    form.value.bizStages.push({
        stageName: '',
        showMainPagination: '1',
        showMainQuery: '1',
        subModelIdList: [],
        subLinkType: '0',
        otherModelIdList: [],
        showSubBadge: '0',
        showProgressBar: '0',
        workbenchPageId: undefined,
        orderNum: form.value.bizStages.length + 1,
        remark: undefined
    })
}

function removeBizStage(index) {
    form.value.bizStages.splice(index, 1)
}

function addStatStage() {
    form.value.statStages.push({
        stageName: '',
        orderNum: form.value.statStages.length + 1,
        stageType: '1',
        pageId: undefined,
        modelId: undefined,
        fieldId: undefined,
        fieldOptions: [],
        remark: undefined
    })
}

function removeStatStage(index) {
    form.value.statStages.splice(index, 1)
}

function buildSubmitData() {
    const payload = { ...form.value }
    payload.bizStages = (payload.bizStages || []).map(s => ({
        ...s,
        subModelIds: JSON.stringify(s.subModelIdList || []),
        otherModelIds: JSON.stringify(s.otherModelIdList || [])
    }))
    payload.statStages = (payload.statStages || []).map(s => {
        const { fieldOptions, subModelIdList, otherModelIdList, ...rest } = s
        return rest
    })
    return payload
}

function submitForm() {
    validateBaseStep().then(valid => {
        if (!valid) {
            activeStep.value = 0
            return
        }
        const payload = buildSubmitData()
        const req = payload.id ? updateWorkPortal(payload) : addWorkPortal(payload)
        req.then(() => {
            proxy.$modal.msgSuccess(payload.id ? '修改成功' : '新增成功')
            open.value = false
            getList()
        })
    })
}

function handleDelete(row) {
    const delIds = row.id ? [row.id] : ids.value
    proxy.$modal.confirm('是否确认删除选中的门户配置？').then(() => {
        return delWorkPortal(delIds.join(','))
    }).then(() => {
        getList()
        proxy.$modal.msgSuccess('删除成功')
    }).catch(() => {})
}

function handleGenerate(row) {
    proxy.$modal.confirm('将根据当前配置生成工作门户页面、数据服务并自动编译发布，是否继续？').then(() => {
        return getPortalConfigJson(row.id)
    }).then(res => {
        const configJson = res.data
        const servicePrefix = configJson.servicePrefix || ('api_wp_' + row.id)
        const vueSource = buildWorkPortalSfcTemplate(configJson, servicePrefix)
        return generateWorkPortalPage(row.id, vueSource)
    }).then(() => {
        proxy.$modal.msgSuccess('页面生成并发布成功')
        getList()
    }).catch(() => {})
}

function handleQuery() {
    queryParams.value.pageNum = 1
    getList()
}

function resetQuery() {
    proxy.resetForm('queryRef')
    handleQuery()
}

function handleSelectionChange(selection) {
    ids.value = selection.map(item => item.id)
    single.value = selection.length !== 1
    multiple.value = !selection.length
}

getList()
</script>

<style scoped>
.text-muted {
    color: #909399;
}
.mb8 {
    margin-bottom: 8px;
}
.wp-config-steps {
    margin-bottom: 24px;
}
.wp-step-content {
    min-height: 360px;
}
.wp-biz-card {
    border: 1px solid #e4e7ed;
    border-radius: 8px;
    padding: 18px 20px 4px;
    margin-bottom: 16px;
    background: #fafbfc;
    transition: box-shadow 0.2s;
}
.wp-biz-card:hover {
    box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}
.wp-biz-card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16px;
    padding-bottom: 10px;
    border-bottom: 1px solid #f0f2f5;
}
.wp-biz-card-title {
    font-weight: 600;
    font-size: 14px;
    color: #303133;
}
</style>
