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
            <el-table-column label="操作" align="center" width="220" fixed="right">
                <template #default="scope">
                    <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)"
                        v-hasPermi="['lowcode:workPortal:edit']">配置</el-button>
                    <el-button link type="primary" icon="View" @click="handlePreview(scope.row)">预览</el-button>
                    <el-dropdown style="margin: 0 10px; vertical-align: middle;">
                        <el-button link type="primary" icon="DArrowRight">更多</el-button>
                        <template #dropdown>
                            <el-dropdown-menu>
                                <el-dropdown-item icon="Promotion" @click="handleGenerate(scope.row)"
                                    v-hasPermi="['lowcode:workPortal:generate']">生成页面</el-dropdown-item>
                                <el-dropdown-item icon="Iphone" @click="handleGenerateMobile(scope.row)"
                                    v-hasPermi="['lowcode:workPortal:generate']">生成手机版</el-dropdown-item>
                                <el-dropdown-item icon="View" @click="handlePreviewMobile(scope.row)">预览手机版</el-dropdown-item>
                                <el-dropdown-item icon="Cpu" @click="handleGoWrite(scope.row)"
                                    v-hasPermi="['lowcode:workPortal:edit']">代码编写</el-dropdown-item>
                                <el-dropdown-item icon="Delete" @click="handleDelete(scope.row)"
                                    v-hasPermi="['lowcode:workPortal:remove']" style="color: #f56c6c;">删除</el-dropdown-item>
                            </el-dropdown-menu>
                        </template>
                    </el-dropdown>
                </template>
            </el-table-column>
        </el-table>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize" @pagination="getList" />

        <el-dialog :title="title" v-model="open" width="1100px" append-to-body destroy-on-close top="5vh">
            <div class="wp-config-body">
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
                        <el-col :span="24">
                            <el-form-item label="备注说明" prop="remark">
                                <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" />
                            </el-form-item>
                        </el-col>
                    </el-row>
                </el-form>

                <el-divider content-position="left">业务阶段配置</el-divider>
                <div class="wp-biz-stages">
                    <div class="wp-biz-tabs-bar">
                        <el-button type="primary" icon="Plus" class="wp-biz-add-btn" @click="addBizStage">新增阶段</el-button>
                        <el-tabs v-model="activeBizStageTab" type="card" closable class="wp-biz-tabs"
                            @tab-remove="handleBizStageTabRemove">
                            <el-tab-pane v-for="(stage, idx) in form.bizStages" :key="stage._tabKey"
                                :label="getBizStageTabLabel(stage, idx)" :name="String(stage._tabKey)">
                            <el-form label-width="130px">
                                <el-row :gutter="16">
                                    <el-col :span="12">
                                        <el-form-item label="名称">
                                            <el-input v-model="stage.stageName" placeholder="请输入名称" />
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="12">
                                        <el-form-item label="序号">
                                            <el-input-number v-model="stage.orderNum" :min="0" controls-position="right" style="width: 100%" />
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="24">
                                        <el-form-item label="数据查询条件">
                                            <div class="wp-query-condition-box">
                                                <div v-if="mainModelColumns.length" class="wp-field-tags">
                                                    <span class="wp-field-tags-label">主模块字段：</span>
                                                    <el-tag v-for="col in mainModelColumns" :key="col.id" type="info"
                                                        class="wp-field-tag" :title="col.columnComment || col.columnName"
                                                        @click="insertMainQueryField(stage, col.columnName)">
                                                        {{ col.columnComment }}
                                                    </el-tag>
                                                </div>
                                                <div v-else-if="!form.mainModelId" class="wp-field-tags-empty">请先选择主模块</div>
                                                <el-input v-model="stage.mainQueryCondition" type="textarea" :rows="3"
                                                    placeholder="手写 SQL 查询条件片段，如：t.status = '1' 或 t.create_time >= '2024-01-01'" />
                                            </div>
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="12">
                                        <el-form-item label="主模块分页">
                                            <el-radio-group v-model="stage.showMainPagination">
                                                <el-radio label="1">显示</el-radio>
                                                <el-radio label="0">不显示</el-radio>
                                            </el-radio-group>
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="12">
                                        <el-form-item label="主模块查询区域">
                                            <el-radio-group v-model="stage.showMainQuery">
                                                <el-radio label="1">显示</el-radio>
                                                <el-radio label="0">不显示</el-radio>
                                            </el-radio-group>
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="12">
                                        <el-form-item label="主模块按钮">
                                            <el-checkbox-group v-model="stage.mainButtons">
                                                <el-checkbox label="add">添加</el-checkbox>
                                                <el-checkbox label="edit">修改</el-checkbox>
                                                <el-checkbox label="delete">删除</el-checkbox>
                                                <el-checkbox label="import">导入</el-checkbox>
                                                <el-checkbox label="export">导出</el-checkbox>
                                            </el-checkbox-group>
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="12">
                                        <el-form-item label="主模块数据列表">
                                            <el-radio-group v-model="stage.mainListStyle">
                                                <el-radio label="card">卡片样式</el-radio>
                                                <el-radio label="table">表格样式</el-radio>
                                            </el-radio-group>
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="12" v-if="stage.mainListStyle !== 'table'">
                                        <el-form-item label="主模块数据">
                                            <el-radio-group v-model="stage.mainCardColumns">
                                                <el-radio label="1">一行一个</el-radio>
                                                <el-radio label="2">一行两个</el-radio>
                                            </el-radio-group>
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="12">
                                        <el-form-item label="子模块">
                                            <div class="wp-model-select-row">
                                                <div class="wp-selected-model-tags">
                                                    <el-tag v-for="m in resolveStageModels(stage.subModelIdList, 'sub')"
                                                        :key="modelIdKey(m.id)" size="small">
                                                        {{ m.moduleName }} ({{ m.tableName }})
                                                    </el-tag>
                                                    <span v-if="!stage.subModelIdList?.length" class="wp-model-placeholder">请选择主模块关联的子模块</span>
                                                </div>
                                                <el-button icon="Search" @click="openStageModelDialog('sub', idx)" />
                                            </div>
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="12">
                                        <el-form-item label="子模块链接">
                                            <el-select v-model="stage.subLinkType" style="width: 100%">
                                                <el-option label="主模块数据（激活子模块页签）" value="0" />
                                                <el-option label="子模块数据" value="1" />
                                            </el-select>
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="12">
                                        <el-form-item label="关联模块">
                                            <div class="wp-model-select-row">
                                                <div class="wp-selected-model-tags">
                                                    <el-tag v-for="m in resolveStageModels(stage.otherModelIdList, 'other')"
                                                        :key="modelIdKey(m.id)" size="small">
                                                        {{ m.moduleName }} ({{ m.tableName }})
                                                    </el-tag>
                                                    <span v-if="!stage.otherModelIdList?.length" class="wp-model-placeholder">请选择关联模块</span>
                                                </div>
                                                <el-button icon="Search" @click="openStageModelDialog('other', idx)" />
                                            </div>
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="12">
                                        <el-form-item label="工作台">
                                            <el-select v-model="stage.workbenchPageIdList" multiple collapse-tags
                                                collapse-tags-tooltip clearable filterable
                                                placeholder="选择工作台页面（可多选）" style="width: 100%">
                                                <el-option v-for="p in pageOptions" :key="modelIdKey(p.id)" :label="p.pageName" :value="modelIdKey(p.id)" />
                                            </el-select>
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="24">
                                        <el-form-item label="备注说明">
                                            <el-input v-model="stage.remark" type="textarea" placeholder="请输入备注说明" />
                                        </el-form-item>
                                    </el-col>
                                </el-row>
                            </el-form>
                        </el-tab-pane>
                        </el-tabs>
                    </div>
                    <el-empty v-if="!form.bizStages || !form.bizStages.length"
                        description="暂未添加业务阶段，请点击「新增阶段」" />
                </div>
            </div>

            <template #footer>
                <el-button type="warning" icon="MagicStick" :loading="autoConfiguring" @click="handleAutoConfig">自动配置</el-button>
                <el-button @click="open = false">取 消</el-button>
                <el-button type="primary" @click="submitForm">保 存</el-button>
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

        <!-- 选择子模块 / 关联模块（多选） -->
        <el-dialog :title="stageModelDialogTitle" v-model="stageModelDialogOpen" width="800px" append-to-body destroy-on-close>
            <el-form :model="stageModelQueryParams" inline @submit.prevent>
                <el-form-item label="模块名称">
                    <el-input v-model="stageModelQueryParams.moduleName" placeholder="请输入模块名称" clearable
                        @keyup.enter="filterStageModelList" />
                </el-form-item>
                <el-form-item label="表名称">
                    <el-input v-model="stageModelQueryParams.tableName" placeholder="请输入表名称" clearable
                        @keyup.enter="filterStageModelList" />
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" icon="Search" @click="filterStageModelList">搜索</el-button>
                    <el-button icon="Refresh" @click="resetStageModelQuery">重置</el-button>
                </el-form-item>
            </el-form>
            <el-table ref="stageModelTableRef" v-loading="stageModelDialogLoading" :data="stageModelPagedList"
                :row-key="stageModelRowKey" @selection-change="handleStageModelSelectionChange">
                <el-table-column type="selection" width="55" align="center" reserve-selection />
                <el-table-column label="模块名称" prop="moduleName" min-width="160" :show-overflow-tooltip="true" />
                <el-table-column label="表名称" prop="tableName" min-width="160" :show-overflow-tooltip="true" />
                <el-table-column label="描述" prop="tableComment" min-width="160" :show-overflow-tooltip="true" />
            </el-table>
            <pagination v-show="stageModelDialogTotal > 0" :total="stageModelDialogTotal"
                v-model:page="stageModelDialogPage" v-model:limit="stageModelDialogPageSize"
                @pagination="onStageModelPageChange" />
            <template #footer>
                <el-button type="primary" @click="confirmStageModelSelect">确 定</el-button>
                <el-button @click="stageModelDialogOpen = false">取 消</el-button>
            </template>
        </el-dialog>
    </div>
</template>

<script setup name="WorkPortal">
import {
    listWorkPortal, getWorkPortal, addWorkPortal, updateWorkPortal,
    delWorkPortal, generateWorkPortalPage, getPortalConfigJson, listPortalModels, listPortalSubModels,
    listPortalPages
} from '@/api/lowCode/workPortal'
import { getPageSource, listPageSource } from '@/api/lowCode/dynamicPage'
import { listModelColumnWithParam } from '@/api/lowCode/model'
import { buildWorkPortalSfcTemplate, buildMobileWorkPortalSfcTemplate } from '@/utils/sfcGenerator'
import { getAppPath } from '@/utils/huidiandian'
import { extractJsonObject, idKey, normalizeAiIdList, runAutoConfigPrompt } from '@/utils/aiAutoConfig'
import { getCurrentInstance, reactive, ref, toRefs, computed, nextTick, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'

/** 与 doc/sql/portal_workbench_auto_config_all.sql 中提示词 id 保持一致 */
const WORK_PORTAL_AUTO_CONFIG_PROMPT_ID = '352010000000000002'

const router = useRouter()
const route = useRoute()
const modelMetaCache = reactive({})

function modelIdKey(id) {
    return id === null || id === undefined || id === '' ? '' : String(id)
}

function isSameModelId(a, b) {
    return modelIdKey(a) === modelIdKey(b)
}

function stageModelRowKey(row) {
    return modelIdKey(row.id)
}

function cacheModelList(models) {
    (models || []).forEach(m => {
        if (m?.id != null) {
            modelMetaCache[modelIdKey(m.id)] = m
        }
    })
}

function resolveStageModels(idList, type) {
    if (!idList?.length) {
        return []
    }
    const source = type === 'sub' ? subModelOptions.value : modelOptions.value
    return idList.map(id => {
        const cached = modelMetaCache[modelIdKey(id)]
        if (cached) {
            return cached
        }
        const model = source.find(item => isSameModelId(item.id, id))
        if (model) {
            modelMetaCache[modelIdKey(id)] = model
            return model
        }
        return { id, moduleName: '未知模块', tableName: modelIdKey(id) }
    })
}

const { proxy } = getCurrentInstance()

const portalList = ref([])
const open = ref(false)
const loading = ref(true)
const autoConfiguring = ref(false)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref('')
const activeBizStageTab = ref('')
let bizStageTabKeySeed = 0
const modelOptions = ref([])
const subModelOptions = ref([])
const pageOptions = ref([])
const mainModelColumns = ref([])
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

const stageModelDialogOpen = ref(false)
const stageModelDialogLoading = ref(false)
const stageModelDialogType = ref('sub')
const stageModelDialogStageIdx = ref(-1)
const stageModelListAll = ref([])
const stageModelFilteredList = ref([])
const stageModelPagedList = ref([])
const stageModelDialogTotal = ref(0)
const stageModelDialogPage = ref(1)
const stageModelDialogPageSize = ref(10)
const selectedStageModelIds = ref([])
const restoringStageModelSelection = ref(false)
const stageModelQueryParams = reactive({
    moduleName: undefined,
    tableName: undefined
})

const stageModelDialogTitle = computed(() =>
    stageModelDialogType.value === 'sub' ? '选择子模块' : '选择关联模块'
)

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

function openStageModelDialog(type, stageIdx) {
    if (!form.value.mainModelId) {
        proxy.$modal.msgWarning('请先在基础配置中选择主模块')
        return
    }
    const sourceList = type === 'sub' ? subModelOptions.value : modelOptions.value
    if (!sourceList.length) {
        proxy.$modal.msgWarning(type === 'sub' ? '当前主模块暂无关联子模块' : '暂无可用模块')
        return
    }
    const stage = form.value.bizStages[stageIdx]
    stageModelDialogType.value = type
    stageModelDialogStageIdx.value = stageIdx
    selectedStageModelIds.value = [...(type === 'sub' ? stage.subModelIdList : stage.otherModelIdList) || []]
    stageModelListAll.value = sourceList
    stageModelQueryParams.moduleName = undefined
    stageModelQueryParams.tableName = undefined
    restoringStageModelSelection.value = true
    stageModelDialogOpen.value = true
    filterStageModelList()
}

function filterStageModelList() {
    const nameKw = (stageModelQueryParams.moduleName || '').trim().toLowerCase()
    const tableKw = (stageModelQueryParams.tableName || '').trim().toLowerCase()
    stageModelFilteredList.value = stageModelListAll.value.filter(m => {
        const matchName = !nameKw || (m.moduleName || '').toLowerCase().includes(nameKw)
        const matchTable = !tableKw || (m.tableName || '').toLowerCase().includes(tableKw)
        return matchName && matchTable
    })
    stageModelDialogPage.value = 1
    updateStageModelPagedList()
}

function updateStageModelPagedList() {
    stageModelDialogTotal.value = stageModelFilteredList.value.length
    const start = (stageModelDialogPage.value - 1) * stageModelDialogPageSize.value
    stageModelPagedList.value = stageModelFilteredList.value.slice(start, start + stageModelDialogPageSize.value)
    restoreStageModelTableSelection()
}

function onStageModelPageChange() {
    updateStageModelPagedList()
}

function resetStageModelQuery() {
    stageModelQueryParams.moduleName = undefined
    stageModelQueryParams.tableName = undefined
    stageModelDialogPage.value = 1
    filterStageModelList()
}

function handleStageModelSelectionChange(selection) {
    if (restoringStageModelSelection.value) {
        return
    }
    const pageIdKeys = new Set(stageModelPagedList.value.map(row => modelIdKey(row.id)))
    const merged = new Map()
    selectedStageModelIds.value.forEach(id => {
        if (!pageIdKeys.has(modelIdKey(id))) {
            merged.set(modelIdKey(id), id)
        }
    })
    selection.forEach(row => merged.set(modelIdKey(row.id), row.id))
    selectedStageModelIds.value = Array.from(merged.values())
}

function restoreStageModelTableSelection(retry = 0) {
    restoringStageModelSelection.value = true
    nextTick(() => {
        const table = proxy.$refs.stageModelTableRef
        if (!table) {
            if (retry < 5) {
                restoreStageModelTableSelection(retry + 1)
                return
            }
            restoringStageModelSelection.value = false
            return
        }
        table.clearSelection()
        stageModelPagedList.value.forEach(row => {
            if (selectedStageModelIds.value.some(id => isSameModelId(id, row.id))) {
                table.toggleRowSelection(row, true)
            }
        })
        nextTick(() => {
            restoringStageModelSelection.value = false
        })
    })
}

function confirmStageModelSelect() {
    const stage = form.value.bizStages[stageModelDialogStageIdx.value]
    if (!stage) {
        stageModelDialogOpen.value = false
        return
    }
    const ids = [...selectedStageModelIds.value]
    const selectedModels = stageModelListAll.value.filter(m => ids.some(id => isSameModelId(id, m.id)))
    cacheModelList(selectedModels)
    if (stageModelDialogType.value === 'sub') {
        stage.subModelIdList = ids
    } else {
        stage.otherModelIdList = ids
    }
    stageModelDialogOpen.value = false
}

function onMainModelChange(mainModelId) {
    if (!mainModelId) {
        subModelOptions.value = []
        modelOptions.value = []
        pageOptions.value = []
        mainModelColumns.value = []
        return Promise.resolve()
    }
    return Promise.all([
        listPortalSubModels(mainModelId).then(res => {
            subModelOptions.value = res.data || []
            cacheModelList(subModelOptions.value)
        }),
        listPortalModels().then(res => {
            modelOptions.value = res.data || []
            cacheModelList(modelOptions.value)
        }),
        listPortalPages(mainModelId, 'workbench').then(res => {
            pageOptions.value = (res.data || []).map(p => ({
                ...p,
                id: modelIdKey(p.id)
            }))
        }),
        loadMainModelColumns(mainModelId)
    ])
}

function loadMainModelColumns(mainModelId) {
    mainModelColumns.value = []
    return listModelColumnWithParam({ tableId: mainModelId }).then(res => {
        mainModelColumns.value = res.data?.records || res.rows || res.data || []
    })
}

function insertMainQueryField(stage, columnName) {
    if (!columnName) {
        return
    }
    const token = columnName.includes('.') ? columnName : `t.${columnName}`
    if (!stage.mainQueryCondition) {
        stage.mainQueryCondition = token
        return
    }
    const trimmed = stage.mainQueryCondition.trimEnd()
    stage.mainQueryCondition = trimmed ? `${trimmed} ${token}` : token
}

function resetFormData() {
    activeBizStageTab.value = ''
    form.value = {
        id: undefined,
        portalName: undefined,
        mainModelId: undefined,
        mainModelName: undefined,
        remark: undefined,
        bizStages: []
    }
}

function parseStageIds(jsonStr) {
    if (!jsonStr) {
        return []
    }
    try {
        // 雪花 ID 超过 JS 安全整数，未加引号的数字 JSON.parse 会丢精度，先转成字符串再解析
        const quoted = String(jsonStr).replace(/([{,\[\s])(-?\d{15,})(?=\s*[,\]}])/g, '$1"$2"')
        const arr = JSON.parse(quoted)
        if (!Array.isArray(arr)) {
            return []
        }
        return arr.map(v => modelIdKey(v)).filter(Boolean)
    } catch {
        return []
    }
}

function validateBaseForm() {
    return new Promise(resolve => {
        proxy.$refs.formRef.validate(valid => resolve(valid))
    })
}

function handleAdd() {
    resetFormData()
    open.value = true
    title.value = '新增通用工作门户配置'
}

async function handleAutoConfig() {
    if (autoConfiguring.value) {
        return
    }
    const lockedMainModelId = idKey(form.value.mainModelId)
    if (!lockedMainModelId) {
        proxy.$modal.msgWarning('请先选择主模块')
        return
    }
    autoConfiguring.value = true
    proxy.$modal.loading('正在根据主模块自动配置，请稍候...')
    try {
        const modelsRes = await listPortalModels()
        const allModels = modelsRes.data || []
        cacheModelList(allModels)
        if (!allModels.length) {
            proxy.$modal.msgWarning('暂无可用业务模块，无法自动配置')
            return
        }
        const resultText = await runAutoConfigPrompt(
            WORK_PORTAL_AUTO_CONFIG_PROMPT_ID,
            { moduleId: lockedMainModelId },
            'wp_auto'
        )
        await applyAiAutoConfigResult(resultText, allModels, lockedMainModelId)
    } catch (e) {
        console.error('自动配置失败', e)
        proxy.$modal.msgError(e?.message || '自动配置失败')
    } finally {
        proxy.$modal.closeLoading()
        autoConfiguring.value = false
    }
}

async function applyAiAutoConfigResult(resultText, allModelsPrefetch, lockedMainModelId) {
    const parsed = extractJsonObject(resultText)
    if (!parsed) {
        proxy.$modal.msgError('未能解析 AI 返回的 JSON，请重试')
        return
    }
    const allModels = allModelsPrefetch || (await listPortalModels()).data || []
    cacheModelList(allModels)
    const knownModelIds = new Set(allModels.map(m => modelIdKey(m.id)))
    // 主模块由前端锁定传递，禁止被 AI JSON 覆盖
    const mainModelId = idKey(lockedMainModelId)
    if (!mainModelId || !knownModelIds.has(mainModelId)) {
        proxy.$modal.msgWarning('主模块无效，请重新选择主模块后再自动配置')
        return
    }
    const mainModel = allModels.find(m => isSameModelId(m.id, mainModelId))
    form.value.mainModelId = mainModelId
    form.value.mainModelName = mainModel?.moduleName || form.value.mainModelName
    if (parsed.portalName) {
        form.value.portalName = String(parsed.portalName)
    }
    if (parsed.remark != null) {
        form.value.remark = String(parsed.remark)
    }
    await onMainModelChange(mainModelId)

    const subIdSet = new Set((subModelOptions.value || []).map(m => modelIdKey(m.id)))
    const otherIdSet = new Set((modelOptions.value || []).map(m => modelIdKey(m.id)))
    const pageIdSet = new Set((pageOptions.value || []).map(p => modelIdKey(p.id)))
    // 统一工作台选项 value 为字符串，避免雪花 ID 与 v-model 类型不一致导致不回显
    pageOptions.value = (pageOptions.value || []).map(p => ({
        ...p,
        id: modelIdKey(p.id)
    }))
    const rawStages = Array.isArray(parsed.bizStages) ? parsed.bizStages
        : (Array.isArray(parsed.biz_stages) ? parsed.biz_stages : [])
    const stages = []
    rawStages.slice(0, 6).forEach((s, idx) => {
        if (!s) return
        const subIds = normalizeAiIdList(s.subModelIds || s.sub_model_ids).filter(id => subIdSet.has(id))
        let otherIds = normalizeAiIdList(s.otherModelIds || s.other_model_ids)
            .filter(id => otherIdSet.has(id) && !isSameModelId(id, mainModelId) && !subIds.includes(id))
        // AI 未返回关联模块时，从未被选为子模块的候选中补 1~2 个
        if (!otherIds.length && otherIdSet.size) {
            const used = new Set([...subIds, modelIdKey(mainModelId)])
            otherIds = Array.from(otherIdSet).filter(id => !used.has(id)).slice(0, 2)
        }
        let workbenchPageIdList = normalizeAiIdList(s.workbenchPageIds || s.workbench_page_ids)
            .filter(id => pageIdSet.has(id))
        if (!workbenchPageIdList.length) {
            const singleWb = idKey(s.workbenchPageId ?? s.workbench_page_id)
            if (singleWb && pageIdSet.has(singleWb)) {
                workbenchPageIdList = [singleWb]
            }
        }
        // AI 未返回或无效时，回退到当前主模块下第一个工作台页
        if (!workbenchPageIdList.length && pageOptions.value.length) {
            workbenchPageIdList = [modelIdKey(pageOptions.value[0].id)]
        }
        const stage = createBizStage()
        stage.stageName = s.stageName || s.stage_name || `阶段 ${idx + 1}`
        stage.mainQueryCondition = s.mainQueryCondition || s.main_query_condition || ''
        stage.showMainPagination = s.showMainPagination === '0' || s.show_main_pagination === '0' ? '0' : '1'
        stage.showMainQuery = s.showMainQuery === '0' || s.show_main_query === '0' ? '0' : '1'
        stage.mainCardColumns = s.mainCardColumns === '1' || s.main_card_columns === '1' ? '1' : '2'
        stage.subModelIdList = subIds
        stage.subLinkType = s.subLinkType === '1' || s.sub_link_type === '1' ? '1' : '0'
        stage.otherModelIdList = otherIds
        stage.workbenchPageIdList = workbenchPageIdList
        stage.orderNum = Number.isFinite(Number(s.orderNum ?? s.order_num)) ? Number(s.orderNum ?? s.order_num) : (idx + 1)
        stage.remark = s.remark || undefined
        stages.push(stage)
    })
    if (!stages.length) {
        const stage = createBizStage()
        if (pageOptions.value.length) {
            stage.workbenchPageIdList = [modelIdKey(pageOptions.value[0].id)]
        }
        const fallbackOther = Array.from(otherIdSet)
            .filter(id => !isSameModelId(id, mainModelId))
            .slice(0, 2)
        stage.otherModelIdList = fallbackOther
        stages.push(stage)
    }
    form.value.bizStages = stages
    activeBizStageTab.value = String(stages[0]._tabKey)
    nextTick(() => {
        proxy.$refs.formRef?.clearValidate?.()
    })
    proxy.$modal.msgSuccess('已填充 AI 推荐，请确认后保存')
}

function handleUpdate(row) {
    resetFormData()
    const id = row.id || ids.value[0]
    getWorkPortal(id).then(async res => {
        const data = res.data
        form.value = {
            ...data,
            bizStages: (data.bizStages || []).map(s => ({
                ...s,
                _tabKey: ++bizStageTabKeySeed,
                mainCardColumns: s.mainCardColumns === '1' ? '1' : '2',
                mainButtons: parseMainButtons(s.mainButtons),
                mainListStyle: s.mainListStyle === 'table' ? 'table' : 'card',
                subModelIdList: parseStageIds(s.subModelIds),
                otherModelIdList: parseStageIds(s.otherModelIds),
                workbenchPageIdList: parseStageWorkbenchIds(s)
            }))
        }
        activeBizStageTab.value = form.value.bizStages[0] ? String(form.value.bizStages[0]._tabKey) : ''
        await onMainModelChange(form.value.mainModelId)
        open.value = true
        title.value = '修改通用工作门户配置'
    })
}

function createBizStage() {
    return {
        _tabKey: ++bizStageTabKeySeed,
        stageName: '',
        mainQueryCondition: '',
        showMainPagination: '1',
        showMainQuery: '1',
        mainCardColumns: '2',
        mainButtons: [],
        mainListStyle: 'card',
        subModelIdList: [],
        subLinkType: '0',
        otherModelIdList: [],
        workbenchPageIdList: [],
        orderNum: (form.value.bizStages?.length || 0) + 1,
        remark: undefined
    }
}

/**
 * 业务阶段的工作台页面ID列表：优先取多选字段(JSON数组)，为空时回退历史单选字段。
 * 兼容后端返回值与 AI 推荐结果（驼峰/下划线两种命名）。
 */
function parseStageWorkbenchIds(stage) {
    if (!stage) {
        return []
    }
    const raw = stage.workbenchPageIds ?? stage.workbench_page_ids
    let list = []
    if (Array.isArray(raw)) {
        list = raw.map(v => modelIdKey(v)).filter(Boolean)
    } else if (typeof raw === 'string' && raw.trim()) {
        try {
            const parsed = JSON.parse(raw)
            list = Array.isArray(parsed) ? parsed.map(v => modelIdKey(v)).filter(Boolean) : []
        } catch (e) {
            list = raw.split(',').map(v => modelIdKey(v.trim())).filter(Boolean)
        }
    }
    if (!list.length) {
        const single = idKey(stage.workbenchPageId ?? stage.workbench_page_id)
        if (single) {
            list = [single]
        }
    }
    return Array.from(new Set(list))
}

/** 主模块按钮(JSON数组字符串)转数组，兼容逗号分隔与历史空值 */
function parseMainButtons(raw) {
    if (Array.isArray(raw)) {
        return raw.map(v => modelIdKey(v)).filter(Boolean)
    }
    if (!raw) {
        return []
    }
    const text = String(raw).trim()
    if (text.startsWith('[')) {
        try {
            return parseMainButtons(JSON.parse(text))
        } catch {
            return []
        }
    }
    return text.split(',').map(v => v.trim()).filter(Boolean)
}

function getBizStageTabLabel(stage, idx) {
    return stage.stageName?.trim() || `阶段 ${idx + 1}`
}

function addBizStage() {
    const stage = createBizStage()
    if (!form.value.bizStages) {
        form.value.bizStages = []
    }
    form.value.bizStages.push(stage)
    activeBizStageTab.value = String(stage._tabKey)
}

function handleBizStageTabRemove(targetName) {
    const idx = form.value.bizStages.findIndex(s => String(s._tabKey) === targetName)
    if (idx >= 0) {
        removeBizStage(idx)
    }
}

function removeBizStage(index) {
    form.value.bizStages.splice(index, 1)
    if (form.value.bizStages.length) {
        const nextIdx = Math.min(index, form.value.bizStages.length - 1)
        activeBizStageTab.value = String(form.value.bizStages[nextIdx]._tabKey)
    } else {
        activeBizStageTab.value = ''
    }
}

function buildSubmitData() {
    const payload = { ...form.value }
    payload.bizStages = (payload.bizStages || []).map(s => {
        const { subModelIdList, otherModelIdList, workbenchPageIdList, _tabKey, ...rest } = s
        const wbIds = (workbenchPageIdList || []).map(id => modelIdKey(id)).filter(Boolean)
        return {
            ...rest,
            mainButtons: JSON.stringify((s.mainButtons || []).filter(Boolean)),
            subModelIds: JSON.stringify((subModelIdList || []).map(id => modelIdKey(id)).filter(Boolean)),
            otherModelIds: JSON.stringify((otherModelIdList || []).map(id => modelIdKey(id)).filter(Boolean)),
            workbenchPageIds: JSON.stringify(wbIds),
            workbenchPageId: wbIds.length ? wbIds[0] : null
        }
    })
    return payload
}

function submitForm() {
    validateBaseForm().then(valid => {
        if (!valid) {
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

function handleGoWrite(row) {
    if (!row.pageId) {
        proxy.$modal.msgWarning('请先生成工作门户页面后再进行代码编写')
        return
    }
    router.push(getAppPath(`/ai/write/${row.pageId}`))
}

async function handlePreview(row) {
    if (!row.pageId || row.publishStatus !== '1') {
        proxy.$modal.msgWarning('请先生成工作门户页面后再预览')
        return
    }
    proxy.$modal.loading('正在打开预览...')
    try {
        const res = await getPageSource(row.pageId, true)
        const page = res.data
        if (!page?.pageCode) {
            proxy.$modal.msgWarning('页面信息不完整，请重新生成后再预览')
            return
        }
        const moduleName = page.modelTableName || 'module'
        let routePath = `/dynamic/${moduleName}/${page.pageCode}`
        if (page.terminalType === 'mobile') {
            routePath = `/mobile${routePath}`
        }
        const appId = sessionStorage.getItem('App-Id')
        if (appId) {
            routePath = `/app/${appId}${routePath}`
        }
        window.open(window.location.origin + routePath, '_blank')
    } catch (e) {
        console.error('工作门户预览失败', e)
        proxy.$modal.msgError('预览失败，请稍后重试')
    } finally {
        proxy.$modal.closeLoading()
    }
}

function handleGenerate(row) {
    proxy.$modal.confirm('将根据当前配置生成工作门户页面、数据服务并自动编译发布，是否继续？').then(() => {
        return getPortalConfigJson(row.id)
    }).then(res => {
        const configJson = res.data
        if (!configJson?.bizStages?.length) {
            proxy.$modal.msgWarning('请先配置业务阶段后再生成页面')
            return Promise.reject(new Error('未配置业务阶段'))
        }
        const servicePrefix = configJson.servicePrefix || ('api_wp_' + row.id)
        const vueSource = buildWorkPortalSfcTemplate(configJson, servicePrefix)
        return generateWorkPortalPage(row.id, vueSource)
    }).then(() => {
        proxy.$modal.msgSuccess('页面生成并发布成功')
        getList()
    }).catch(() => {})
}

/** 手机版页面编码与电脑版相同（wp_{configId}），仅终端类型不同 */
function mobilePageCode(configId) {
    return 'wp_' + configId
}

/** 生成手机版：写入 terminal_type='mobile' 的页面记录并发布到 /mobile/dynamic/... */
function handleGenerateMobile(row) {
    proxy.$modal.confirm('将根据当前配置生成手机版页面并自动编译发布，是否继续？').then(() => {
        return getPortalConfigJson(row.id)
    }).then(res => {
        const configJson = res.data
        if (!configJson?.bizStages?.length) {
            proxy.$modal.msgWarning('请先配置业务阶段后再生成页面')
            return Promise.reject(new Error('未配置业务阶段'))
        }
        const servicePrefix = configJson.servicePrefix || ('api_wp_' + row.id)
        const vueSource = buildMobileWorkPortalSfcTemplate(configJson, servicePrefix)
        return generateWorkPortalPage(row.id, vueSource, 'mobile')
    }).then(() => {
        proxy.$modal.msgSuccess('手机版页面生成并发布成功')
        getList()
    }).catch(() => {})
}

async function handlePreviewMobile(row) {
    proxy.$modal.loading('正在打开手机版预览...')
    try {
        const mobileRes = await listPageSource({ pageCode: mobilePageCode(row.id), terminalType: 'mobile' })
        const mobileRows = mobileRes.rows || mobileRes.data?.records || mobileRes.data || []
        if (!mobileRows.length) {
            proxy.$modal.msgWarning('尚未生成手机版，请先点击「生成手机版」')
            return
        }
        const configRes = await getPortalConfigJson(row.id)
        const tableName = configRes.data?.mainTableName
        if (!tableName) {
            proxy.$modal.msgWarning('缺少主模块信息，请重新保存配置后再预览')
            return
        }
        const appId = sessionStorage.getItem('App-Id')
        const routePath = `/mobile/dynamic/${tableName}/${mobilePageCode(row.id)}`
        window.open(window.location.origin + (appId ? `/app/${appId}` : '') + routePath, '_blank')
    } catch (e) {
        console.error('工作门户手机版预览失败', e)
        proxy.$modal.msgError('预览失败，请稍后重试')
    } finally {
        proxy.$modal.closeLoading()
    }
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

onMounted(() => {
    getList()
    const configId = route.query.configId
    if (configId) {
        handleUpdate({ id: configId })
    }
})
</script>

<style scoped>
.text-muted {
    color: #909399;
}
.mb8 {
    margin-bottom: 8px;
}
.wp-config-body {
    max-height: calc(90vh - 160px);
    overflow-x: hidden;
    overflow-y: auto;
    padding-right: 4px;
    box-sizing: border-box;
    width: 100%;
}
.wp-config-body :deep(.el-form-item__content) {
    min-width: 0;
}
.wp-biz-stages {
    min-height: 240px;
    width: 100%;
    overflow-x: hidden;
}
.wp-biz-tabs-bar {
    display: flex;
    align-items: flex-start;
    gap: 12px;
    width: 100%;
    min-width: 0;
}
.wp-biz-add-btn {
    flex-shrink: 0;
    margin-top: 2px;
    font-weight: 600;
    box-shadow: 0 2px 8px rgba(64, 158, 255, 0.35);
}
.wp-biz-tabs {
    flex: 1;
    min-width: 0;
    overflow: hidden;
}
.wp-biz-tabs :deep(.el-tabs__header) {
    margin-bottom: 0;
}
.wp-biz-tabs :deep(.el-tabs__nav-wrap) {
    overflow: hidden;
}
.wp-biz-tabs :deep(.el-tabs__content) {
    padding-top: 16px;
    overflow-x: hidden;
}
.wp-query-condition-box {
    width: 100%;
    max-width: 100%;
    box-sizing: border-box;
}
.wp-field-tags {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;
    padding: 10px 12px;
    background: #f5f7fa;
    border-radius: 6px;
    border: 1px solid #ebeef5;
    max-width: 100%;
    box-sizing: border-box;
}
.wp-field-tags-label {
    font-size: 12px;
    color: #909399;
    flex-shrink: 0;
}
.wp-field-tag {
    cursor: pointer;
    max-width: 100%;
}
.wp-field-tags-empty {
    margin-bottom: 8px;
    font-size: 12px;
    color: #909399;
}
.wp-model-select-row {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    width: 100%;
    max-width: 100%;
    min-width: 0;
    box-sizing: border-box;
}
.wp-selected-model-tags {
    flex: 1;
    min-width: 0;
    min-height: 32px;
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 6px;
    padding: 4px 8px;
    border: 1px solid #dcdfe6;
    border-radius: 4px;
    background: #fff;
    overflow: hidden;
}
.wp-selected-model-tags :deep(.el-tag) {
    max-width: 100%;
    overflow: hidden;
    text-overflow: ellipsis;
}
.wp-model-placeholder {
    font-size: 13px;
    color: #a8abb2;
    line-height: 24px;
}
</style>
