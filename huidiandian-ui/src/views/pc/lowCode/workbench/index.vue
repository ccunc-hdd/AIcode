<template>
    <div class="app-container">
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="90px">
            <el-form-item label="工作台名称" prop="workbenchName">
                <el-input v-model="queryParams.workbenchName" placeholder="请输入名称" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item>
                <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
                <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
            <el-col :span="1.5">
                <el-button type="primary" plain icon="Plus" @click="handleAdd"
                    v-hasPermi="['lowcode:workbench:add']">新增</el-button>
            </el-col>
            <el-col :span="1.5">
                <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete"
                    v-hasPermi="['lowcode:workbench:remove']">删除</el-button>
            </el-col>
            <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
        </el-row>

        <el-table v-loading="loading" :data="dataList" @selection-change="handleSelectionChange">
            <el-table-column type="selection" width="55" align="center" />
            <el-table-column label="工作台名称" align="center" prop="workbenchName" min-width="160" :show-overflow-tooltip="true" />
            <el-table-column label="主模块" align="center" prop="mainModelName" min-width="120" />
            <el-table-column label="样式方案" align="center" prop="layoutStyle" min-width="120">
                <template #default="scope">{{ layoutStyleMap[scope.row.layoutStyle] || scope.row.layoutStyle }}</template>
            </el-table-column>
            <el-table-column label="分类" align="center" prop="categoryEnabled" width="90">
                <template #default="scope">
                    <el-tag :type="scope.row.categoryEnabled === '1' ? 'success' : 'info'" size="small">
                        {{ scope.row.categoryEnabled === '1' ? '启用' : '不启用' }}
                    </el-tag>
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
            <el-table-column label="操作" align="center" width="260" fixed="right">
                <template #default="scope">
                    <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)"
                        v-hasPermi="['lowcode:workbench:edit']">配置</el-button>
                    <el-button link type="primary" icon="Promotion" @click="handleGenerate(scope.row)"
                        v-hasPermi="['lowcode:workbench:generate']">生成</el-button>
                    <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)"
                        v-hasPermi="['lowcode:workbench:remove']">删除</el-button>
                </template>
            </el-table-column>
        </el-table>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize" @pagination="getList" />

        <el-dialog :title="title" v-model="open" width="960px" append-to-body destroy-on-close top="4vh">
            <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
                <el-row :gutter="16">
                    <el-col :span="12">
                        <el-form-item label="工作台名称" prop="workbenchName">
                            <el-input v-model="form.workbenchName" placeholder="请输入名称" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="样式方案" prop="layoutStyle">
                            <el-select v-model="form.layoutStyle" placeholder="请选择" style="width: 100%">
                                <el-option label="顶部+左侧页签" value="top_left" />
                                <el-option label="顶部+顶部页签" value="top_top" />
                                <el-option label="左侧页签" value="left" />
                                <el-option label="顶部页签" value="top" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                </el-row>
                <el-row :gutter="16">
                    <el-col :span="12">
                        <el-form-item label="主模块" prop="mainModelId">
                            <el-input v-model="form.mainModelName" placeholder="请选择主模块" readonly>
                                <template #append>
                                    <el-button icon="Search" @click="openMainModelDialog" />
                                </template>
                            </el-input>
                        </el-form-item>
                    </el-col>
                </el-row>
                <el-form-item label="备注">
                    <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
                </el-form-item>

                <el-divider content-position="left">左右数据列表</el-divider>
                <el-row :gutter="16">
                    <el-col :span="12">
                        <el-form-item label="左侧数据列表">
                            <div class="wb-model-select-row">
                                <div class="wb-selected-model-tags">
                                    <el-tag v-if="leftModelDisplay" size="small" closable @close="clearLeftModel">
                                        {{ leftModelDisplay.moduleName }}
                                    </el-tag>
                                    <span v-else class="wb-model-placeholder">请选择主模块关联的子模块（单选）</span>
                                </div>
                                <el-button icon="Search" @click="openLeftModelDialog" />
                            </div>
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="右侧数据列表">
                            <el-select v-model="form.rightModelId" filterable clearable placeholder="选择孙模块"
                                style="width: 100%" :disabled="!form.leftModelId">
                                <el-option v-for="m in grandchildOptions" :key="m.id" :label="m.moduleName" :value="m.id" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                </el-row>

                <el-divider content-position="left">分类配置</el-divider>
                <el-form-item label="分类配置">
                    <el-radio-group v-model="form.categoryEnabled">
                        <el-radio label="1">启用</el-radio>
                        <el-radio label="0">不启用</el-radio>
                    </el-radio-group>
                </el-form-item>
                <div v-if="form.categoryEnabled === '1'" class="wb-category-box">
                    <el-button type="primary" icon="Plus" size="small" @click="addCategory">新增分类</el-button>
                    <el-tabs v-if="form.categories?.length" v-model="activeCategoryTab" type="card" closable
                        class="wb-category-tabs" @tab-remove="removeCategoryTab">
                        <el-tab-pane v-for="(cat, idx) in form.categories" :key="cat._tabKey"
                            :label="cat.categoryName?.trim() || `分类 ${idx + 1}`" :name="String(cat._tabKey)">
                            <el-row :gutter="16">
                                <el-col :span="12">
                                    <el-form-item label="分类名称">
                                        <el-input v-model="cat.categoryName" placeholder="请输入分类名称" />
                                    </el-form-item>
                                </el-col>
                                <el-col :span="12">
                                    <el-form-item label="排序">
                                        <el-input-number v-model="cat.orderNum" :min="0" controls-position="right"
                                            style="width: 100%" />
                                    </el-form-item>
                                </el-col>
                                <el-col :span="24">
                                    <el-form-item label="子模块">
                                        <div class="wb-model-select-row">
                                            <div class="wb-selected-model-tags">
                                                <el-tag v-for="m in resolveCategoryModels(cat)" :key="modelIdKey(m.id)"
                                                    size="small" closable @close="removeCategorySubModel(cat, m.id)">
                                                    {{ m.moduleName }}
                                                </el-tag>
                                                <span v-if="!cat.subModelIdArr?.length" class="wb-model-placeholder">
                                                    请选择本分类下的模块（多选，可从全部模块中选）
                                                </span>
                                            </div>
                                            <el-button icon="Search" @click="openCategoryModelDialog(cat)" />
                                        </div>
                                    </el-form-item>
                                </el-col>
                            </el-row>
                        </el-tab-pane>
                    </el-tabs>
                    <el-empty v-else description="暂未添加分类，请新增分类并选择模块" :image-size="64" />
                </div>

                <template v-if="form.id">
                    <el-divider content-position="left">业务规则（数据服务接口）</el-divider>
                    <el-alert v-if="!form.bizRules?.length" type="info" :closable="false" show-icon
                        title="业务规则将在「生成」工作台时自动创建，生成后可在此修改。" style="margin-bottom: 16px" />
                    <el-table v-else :data="form.bizRules" border size="small" style="margin-bottom: 16px">
                        <el-table-column label="接口编码" min-width="200">
                            <template #default="{ row }">
                                <el-input v-model="row.serviceCode" placeholder="数据服务接口编码" />
                            </template>
                        </el-table-column>
                        <el-table-column label="接口名称" min-width="200">
                            <template #default="{ row }">
                                <el-input v-model="row.serviceName" placeholder="接口名称(可选)" />
                            </template>
                        </el-table-column>
                    </el-table>
                </template>
            </el-form>
            <template #footer>
                <el-button @click="open = false">取 消</el-button>
                <el-button type="primary" @click="submitForm">确 定</el-button>
            </template>
        </el-dialog>

        <!-- 选择主模块（单选） -->
        <el-dialog title="选择主模块" v-model="mainModelDialogOpen" width="800px" append-to-body destroy-on-close>
            <el-form :model="mainModelQuery" inline @submit.prevent>
                <el-form-item label="模块名称">
                    <el-input v-model="mainModelQuery.moduleName" placeholder="请输入模块名称" clearable
                        @keyup.enter="filterMainModelList" />
                </el-form-item>
                <el-form-item label="表名称">
                    <el-input v-model="mainModelQuery.tableName" placeholder="请输入表名称" clearable
                        @keyup.enter="filterMainModelList" />
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" icon="Search" @click="filterMainModelList">搜索</el-button>
                    <el-button icon="Refresh" @click="resetMainModelQuery">重置</el-button>
                </el-form-item>
            </el-form>
            <el-table v-loading="mainModelDialogLoading" :data="mainModelPagedList" @row-click="handleMainModelRowClick">
                <el-table-column label="选择" width="60" align="center">
                    <template #default="scope">
                        <el-radio v-model="selectedMainModelId" :value="scope.row.id">{{ '' }}</el-radio>
                    </template>
                </el-table-column>
                <el-table-column label="模块名称" prop="moduleName" min-width="160" :show-overflow-tooltip="true" />
                <el-table-column label="表名称" prop="tableName" min-width="160" :show-overflow-tooltip="true" />
                <el-table-column label="描述" prop="tableComment" min-width="160" :show-overflow-tooltip="true" />
            </el-table>
            <pagination v-show="mainModelDialogTotal > 0" :total="mainModelDialogTotal"
                v-model:page="mainModelDialogPage" v-model:limit="mainModelDialogPageSize"
                @pagination="updateMainModelPagedList" />
            <template #footer>
                <el-button type="primary" @click="confirmMainModelSelect">确 定</el-button>
                <el-button @click="mainModelDialogOpen = false">取 消</el-button>
            </template>
        </el-dialog>

        <!-- 分类选择模块（多选，全部模块） -->
        <el-dialog title="选择分类模块" v-model="categoryModelDialogOpen" width="800px" append-to-body destroy-on-close>
            <el-form :model="categoryModelQuery" inline @submit.prevent>
                <el-form-item label="模块名称">
                    <el-input v-model="categoryModelQuery.moduleName" placeholder="请输入模块名称" clearable
                        @keyup.enter="filterCategoryModelList" />
                </el-form-item>
                <el-form-item label="表名称">
                    <el-input v-model="categoryModelQuery.tableName" placeholder="请输入表名称" clearable
                        @keyup.enter="filterCategoryModelList" />
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" icon="Search" @click="filterCategoryModelList">搜索</el-button>
                    <el-button icon="Refresh" @click="resetCategoryModelQuery">重置</el-button>
                </el-form-item>
            </el-form>
            <el-table ref="categoryModelTableRef" v-loading="categoryModelDialogLoading" :data="categoryModelPagedList"
                :row-key="modelIdKey" @selection-change="handleCategoryModelSelectionChange"
                :row-class-name="categoryModelRowClassName">
                <el-table-column type="selection" width="55" align="center" reserve-selection
                    :selectable="isCategoryModelSelectable" />
                <el-table-column label="模块名称" prop="moduleName" min-width="160" :show-overflow-tooltip="true" />
                <el-table-column label="表名称" prop="tableName" min-width="160" :show-overflow-tooltip="true" />
                <el-table-column label="描述" prop="tableComment" min-width="160" :show-overflow-tooltip="true" />
            </el-table>
            <pagination v-show="categoryModelDialogTotal > 0" :total="categoryModelDialogTotal"
                v-model:page="categoryModelDialogPage" v-model:limit="categoryModelDialogPageSize"
                @pagination="updateCategoryModelPagedList" />
            <template #footer>
                <el-button type="primary" @click="confirmCategoryModelSelect">确 定</el-button>
                <el-button @click="categoryModelDialogOpen = false">取 消</el-button>
            </template>
        </el-dialog>

        <!-- 左侧数据列表（单选，主模块关联子模块） -->
        <el-dialog title="选择左侧数据列表模块" v-model="leftModelDialogOpen" width="800px" append-to-body destroy-on-close>
            <el-form :model="leftModelQuery" inline @submit.prevent>
                <el-form-item label="模块名称">
                    <el-input v-model="leftModelQuery.moduleName" placeholder="请输入模块名称" clearable
                        @keyup.enter="filterLeftModelList" />
                </el-form-item>
                <el-form-item label="表名称">
                    <el-input v-model="leftModelQuery.tableName" placeholder="请输入表名称" clearable
                        @keyup.enter="filterLeftModelList" />
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" icon="Search" @click="filterLeftModelList">搜索</el-button>
                    <el-button icon="Refresh" @click="resetLeftModelQuery">重置</el-button>
                </el-form-item>
            </el-form>
            <el-table v-loading="leftModelDialogLoading" :data="leftModelPagedList" @row-click="handleLeftModelRowClick">
                <el-table-column label="选择" width="60" align="center">
                    <template #default="scope">
                        <el-radio v-model="selectedLeftModelId" :value="scope.row.id">{{ '' }}</el-radio>
                    </template>
                </el-table-column>
                <el-table-column label="模块名称" prop="moduleName" min-width="160" :show-overflow-tooltip="true" />
                <el-table-column label="表名称" prop="tableName" min-width="160" :show-overflow-tooltip="true" />
                <el-table-column label="描述" prop="tableComment" min-width="160" :show-overflow-tooltip="true" />
            </el-table>
            <pagination v-show="leftModelDialogTotal > 0" :total="leftModelDialogTotal"
                v-model:page="leftModelDialogPage" v-model:limit="leftModelDialogPageSize"
                @pagination="updateLeftModelPagedList" />
            <template #footer>
                <el-button type="primary" @click="confirmLeftModelSelect">确 定</el-button>
                <el-button @click="leftModelDialogOpen = false">取 消</el-button>
            </template>
        </el-dialog>
    </div>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance, nextTick } from 'vue'
import {
    listWorkbench,
    getWorkbench,
    addWorkbench,
    updateWorkbench,
    delWorkbench,
    generateWorkbench
} from '@/api/lowCode/workbench'
import { listPortalModels, listPortalSubModels } from '@/api/lowCode/workPortal'

const { proxy } = getCurrentInstance()

const layoutStyleMap = { top_left: '顶部+左侧页签', top_top: '顶部+顶部页签', left: '左侧页签', top: '顶部页签' }

const loading = ref(false)
const showSearch = ref(true)
const dataList = ref([])
const total = ref(0)
const ids = ref([])
const multiple = ref(true)
const open = ref(false)
const title = ref('')
const modelList = ref([])
const subModelOptions = ref([])
const grandchildOptions = ref([])
const activeCategoryTab = ref('')
let categoryTabKeySeed = 0

const queryParams = reactive({ pageNum: 1, pageSize: 10, workbenchName: '' })

const form = ref({})
const rules = {
    workbenchName: [{ required: true, message: '请输入工作台名称', trigger: 'blur' }],
    mainModelId: [{ required: true, message: '请选择主模块', trigger: 'change' }],
    layoutStyle: [{ required: true, message: '请选择样式方案', trigger: 'change' }]
}

function modelIdKey(idOrRow) {
    const id = idOrRow && typeof idOrRow === 'object' ? idOrRow.id : idOrRow
    return id === null || id === undefined || id === '' ? '' : String(id)
}

function isSameModelId(a, b) {
    return modelIdKey(a) === modelIdKey(b)
}

const modelCache = ref(new Map())

function cacheModels(list) {
    ;(list || []).forEach(m => {
        if (m && m.id != null) modelCache.value.set(modelIdKey(m.id), m)
    })
}

const modelLookup = computed(() => {
    const map = new Map(modelCache.value)
    ;(modelList.value || []).forEach(m => map.set(modelIdKey(m.id), m))
    ;(subModelOptions.value || []).forEach(m => map.set(modelIdKey(m.id), m))
    return map
})

const leftModelDisplay = computed(() => {
    if (!form.value.leftModelId) return null
    return modelLookup.value.get(modelIdKey(form.value.leftModelId)) || null
})

function resolveCategoryModels(cat) {
    return (cat?.subModelIdArr || [])
        .map(id => modelLookup.value.get(modelIdKey(id)))
        .filter(Boolean)
}

// ---- 主模块 dialog ----
const mainModelDialogOpen = ref(false)
const mainModelDialogLoading = ref(false)
const mainModelListAll = ref([])
const mainModelFilteredList = ref([])
const mainModelPagedList = ref([])
const mainModelDialogTotal = ref(0)
const mainModelDialogPage = ref(1)
const mainModelDialogPageSize = ref(10)
const selectedMainModelId = ref(null)
const selectedMainModelName = ref('')
const mainModelQuery = reactive({ moduleName: undefined, tableName: undefined })

// ---- 分类模块 dialog（多选，全部模块） ----
const categoryModelDialogOpen = ref(false)
const categoryModelDialogLoading = ref(false)
const categoryModelFilteredList = ref([])
const categoryModelPagedList = ref([])
const categoryModelDialogTotal = ref(0)
const categoryModelDialogPage = ref(1)
const categoryModelDialogPageSize = ref(10)
const selectedCategoryModelIds = ref([])
const restoringCategoryModelSelection = ref(false)
const categoryModelTarget = ref(null)
const categoryModelQuery = reactive({ moduleName: undefined, tableName: undefined })

// ---- 左侧数据列表 dialog（单选，主模块关联子模块） ----
const leftModelDialogOpen = ref(false)
const leftModelDialogLoading = ref(false)
const leftModelFilteredList = ref([])
const leftModelPagedList = ref([])
const leftModelDialogTotal = ref(0)
const leftModelDialogPage = ref(1)
const leftModelDialogPageSize = ref(10)
const selectedLeftModelId = ref(null)
const leftModelQuery = reactive({ moduleName: undefined, tableName: undefined })

function getList() {
    loading.value = true
    listWorkbench(queryParams).then(res => {
        dataList.value = res.rows || []
        total.value = res.total || 0
    }).finally(() => { loading.value = false })
}

function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { proxy.$refs.queryRef.resetFields(); handleQuery() }
function handleSelectionChange(selection) {
    ids.value = selection.map(item => item.id)
    multiple.value = !selection.length
}

function loadModels() {
    listPortalModels().then(res => {
        modelList.value = res.data || []
        cacheModels(modelList.value)
    })
}

function onMainModelChange(val, keepSub = false) {
    if (!keepSub) {
        form.value.leftModelId = null
        form.value.rightModelId = null
        grandchildOptions.value = []
        if (form.value.categories) {
            form.value.categories.forEach(c => { c.subModelIdArr = [] })
        }
    }
    if (val) {
        listPortalSubModels(val).then(res => {
            subModelOptions.value = res.data || []
            cacheModels(subModelOptions.value)
        })
    } else {
        subModelOptions.value = []
    }
}

function onLeftModelChange(val) {
    form.value.rightModelId = null
    grandchildOptions.value = []
    if (val) {
        listPortalSubModels(val).then(res => {
            grandchildOptions.value = res.data || []
        })
    }
}

function clearLeftModel() {
    form.value.leftModelId = null
    onLeftModelChange(null)
}

function openLeftModelDialog() {
    if (!form.value.mainModelId) {
        proxy.$modal.msgWarning('请先选择主模块')
        return
    }
    selectedLeftModelId.value = form.value.leftModelId
    leftModelQuery.moduleName = undefined
    leftModelQuery.tableName = undefined
    leftModelDialogOpen.value = true
    leftModelDialogLoading.value = true
    const applyList = () => {
        filterLeftModelList()
        leftModelDialogLoading.value = false
    }
    if (subModelOptions.value?.length) {
        applyList()
    } else {
        listPortalSubModels(form.value.mainModelId).then(res => {
            subModelOptions.value = res.data || []
            cacheModels(subModelOptions.value)
            if (!subModelOptions.value.length) {
                proxy.$modal.msgWarning('当前主模块暂无关联子模块')
                leftModelDialogOpen.value = false
                return
            }
            filterLeftModelList()
        }).finally(() => { leftModelDialogLoading.value = false })
    }
}

function filterLeftModelList() {
    const nameKw = (leftModelQuery.moduleName || '').trim().toLowerCase()
    const tableKw = (leftModelQuery.tableName || '').trim().toLowerCase()
    leftModelFilteredList.value = (subModelOptions.value || []).filter(m => {
        const matchName = !nameKw || (m.moduleName || '').toLowerCase().includes(nameKw)
        const matchTable = !tableKw || (m.tableName || '').toLowerCase().includes(tableKw)
        return matchName && matchTable
    })
    leftModelDialogPage.value = 1
    updateLeftModelPagedList()
}

function updateLeftModelPagedList() {
    leftModelDialogTotal.value = leftModelFilteredList.value.length
    const start = (leftModelDialogPage.value - 1) * leftModelDialogPageSize.value
    leftModelPagedList.value = leftModelFilteredList.value.slice(start, start + leftModelDialogPageSize.value)
}

function resetLeftModelQuery() {
    leftModelQuery.moduleName = undefined
    leftModelQuery.tableName = undefined
    filterLeftModelList()
}

function handleLeftModelRowClick(row) {
    selectedLeftModelId.value = row.id
}

function confirmLeftModelSelect() {
    if (!selectedLeftModelId.value) {
        proxy.$modal.msgWarning('请选择左侧数据列表模块')
        return
    }
    const id = selectedLeftModelId.value
    const selectedModel = (subModelOptions.value || []).find(m => isSameModelId(m.id, id))
    if (selectedModel) cacheModels([selectedModel])
    form.value.leftModelId = id
    leftModelDialogOpen.value = false
    onLeftModelChange(id)
}

function isSubModelTaken(modelId, currentCat) {
    return (form.value.categories || []).some(cat => {
        if (cat === currentCat || cat._tabKey === currentCat._tabKey) return false
        return (cat.subModelIdArr || []).some(id => String(id) === String(modelId))
    })
}

function removeCategorySubModel(cat, id) {
    cat.subModelIdArr = (cat.subModelIdArr || []).filter(x => !isSameModelId(x, id))
}

function openCategoryModelDialog(cat) {
    categoryModelTarget.value = cat
    selectedCategoryModelIds.value = [...(cat.subModelIdArr || [])]
    categoryModelQuery.moduleName = undefined
    categoryModelQuery.tableName = undefined
    restoringCategoryModelSelection.value = true
    categoryModelDialogOpen.value = true
    categoryModelDialogLoading.value = true
    const applyList = (list) => {
        modelList.value = list || []
        cacheModels(modelList.value)
        filterCategoryModelList()
    }
    if (modelList.value?.length) {
        applyList(modelList.value)
        categoryModelDialogLoading.value = false
    } else {
        listPortalModels().then(res => {
            applyList(res.data || [])
        }).finally(() => { categoryModelDialogLoading.value = false })
    }
}

function filterCategoryModelList() {
    const nameKw = (categoryModelQuery.moduleName || '').trim().toLowerCase()
    const tableKw = (categoryModelQuery.tableName || '').trim().toLowerCase()
    categoryModelFilteredList.value = (modelList.value || []).filter(m => {
        const matchName = !nameKw || (m.moduleName || '').toLowerCase().includes(nameKw)
        const matchTable = !tableKw || (m.tableName || '').toLowerCase().includes(tableKw)
        return matchName && matchTable
    })
    categoryModelDialogPage.value = 1
    updateCategoryModelPagedList()
}

function updateCategoryModelPagedList() {
    categoryModelDialogTotal.value = categoryModelFilteredList.value.length
    const start = (categoryModelDialogPage.value - 1) * categoryModelDialogPageSize.value
    categoryModelPagedList.value = categoryModelFilteredList.value.slice(start, start + categoryModelDialogPageSize.value)
    restoreCategoryModelTableSelection()
}

function resetCategoryModelQuery() {
    categoryModelQuery.moduleName = undefined
    categoryModelQuery.tableName = undefined
    filterCategoryModelList()
}

function isCategoryModelSelectable(row) {
    const cat = categoryModelTarget.value
    if (!cat) return true
    return !isSubModelTaken(row.id, cat)
}

function categoryModelRowClassName({ row }) {
    return isCategoryModelSelectable(row) ? '' : 'wb-row-disabled'
}

function handleCategoryModelSelectionChange(selection) {
    if (restoringCategoryModelSelection.value) return
    const pageIdKeys = new Set(categoryModelPagedList.value.map(row => modelIdKey(row.id)))
    const merged = new Map()
    selectedCategoryModelIds.value.forEach(id => {
        if (!pageIdKeys.has(modelIdKey(id))) {
            merged.set(modelIdKey(id), id)
        }
    })
    selection.forEach(row => {
        if (isCategoryModelSelectable(row)) {
            merged.set(modelIdKey(row.id), row.id)
        }
    })
    selectedCategoryModelIds.value = Array.from(merged.values())
}

function restoreCategoryModelTableSelection(retry = 0) {
    restoringCategoryModelSelection.value = true
    nextTick(() => {
        const table = proxy.$refs.categoryModelTableRef
        if (!table) {
            if (retry < 5) {
                restoreCategoryModelTableSelection(retry + 1)
                return
            }
            restoringCategoryModelSelection.value = false
            return
        }
        table.clearSelection()
        categoryModelPagedList.value.forEach(row => {
            if (selectedCategoryModelIds.value.some(id => isSameModelId(id, row.id))) {
                table.toggleRowSelection(row, true)
            }
        })
        nextTick(() => { restoringCategoryModelSelection.value = false })
    })
}

function confirmCategoryModelSelect() {
    const cat = categoryModelTarget.value
    if (!cat) {
        categoryModelDialogOpen.value = false
        return
    }
    const ids = [...selectedCategoryModelIds.value]
    const selectedModels = (modelList.value || []).filter(m => ids.some(id => isSameModelId(id, m.id)))
    cacheModels(selectedModels)
    cat.subModelIdArr = ids
    categoryModelDialogOpen.value = false
    categoryModelTarget.value = null
}

function addCategory() {
    if (!form.value.categories) form.value.categories = []
    const tabKey = ++categoryTabKeySeed
    form.value.categories.push({
        _tabKey: tabKey,
        categoryName: '',
        orderNum: form.value.categories.length + 1,
        subModelIdArr: []
    })
    activeCategoryTab.value = String(tabKey)
}

function removeCategoryTab(name) {
    const idx = form.value.categories.findIndex(c => String(c._tabKey) === name)
    if (idx < 0) return
    form.value.categories.splice(idx, 1)
    if (form.value.categories.length) {
        const next = form.value.categories[Math.min(idx, form.value.categories.length - 1)]
        activeCategoryTab.value = String(next._tabKey)
    } else {
        activeCategoryTab.value = ''
    }
}

function openMainModelDialog() {
    selectedMainModelId.value = form.value.mainModelId
    selectedMainModelName.value = form.value.mainModelName || ''
    mainModelQuery.moduleName = undefined
    mainModelQuery.tableName = undefined
    mainModelDialogOpen.value = true
    mainModelDialogLoading.value = true
    listPortalModels().then(res => {
        mainModelListAll.value = res.data || []
        modelList.value = mainModelListAll.value
        cacheModels(modelList.value)
        filterMainModelList()
    }).finally(() => { mainModelDialogLoading.value = false })
}

function filterMainModelList() {
    const nameKw = (mainModelQuery.moduleName || '').trim().toLowerCase()
    const tableKw = (mainModelQuery.tableName || '').trim().toLowerCase()
    mainModelFilteredList.value = mainModelListAll.value.filter(m => {
        const matchName = !nameKw || (m.moduleName || '').toLowerCase().includes(nameKw)
        const matchTable = !tableKw || (m.tableName || '').toLowerCase().includes(tableKw)
        return matchName && matchTable
    })
    mainModelDialogPage.value = 1
    updateMainModelPagedList()
}

function updateMainModelPagedList() {
    mainModelDialogTotal.value = mainModelFilteredList.value.length
    const start = (mainModelDialogPage.value - 1) * mainModelDialogPageSize.value
    mainModelPagedList.value = mainModelFilteredList.value.slice(start, start + mainModelDialogPageSize.value)
}

function resetMainModelQuery() {
    mainModelQuery.moduleName = undefined
    mainModelQuery.tableName = undefined
    filterMainModelList()
}

function handleMainModelRowClick(row) {
    selectedMainModelId.value = row.id
    selectedMainModelName.value = row.moduleName
}

function confirmMainModelSelect() {
    if (!selectedMainModelId.value) {
        proxy.$modal.msgWarning('请选择主模块')
        return
    }
    const changed = !isSameModelId(form.value.mainModelId, selectedMainModelId.value)
    form.value.mainModelId = selectedMainModelId.value
    form.value.mainModelName = selectedMainModelName.value
    mainModelDialogOpen.value = false
    onMainModelChange(form.value.mainModelId, !changed)
}

function resetForm() {
    form.value = {
        workbenchName: '',
        mainModelId: null,
        mainModelName: '',
        layoutStyle: 'top_left',
        categoryEnabled: '0',
        leftModelId: null,
        rightModelId: null,
        remark: '',
        bizRules: [],
        categories: []
    }
    grandchildOptions.value = []
    subModelOptions.value = []
    activeCategoryTab.value = ''
}

function handleAdd() {
    resetForm()
    loadModels()
    title.value = '新增通用工作台'
    open.value = true
}

function handleUpdate(row) {
    const id = row.id || ids.value[0]
    loadModels()
    getWorkbench(id).then(res => {
        const data = res.data
        if (!data.bizRules) data.bizRules = []
        if (!data.categoryEnabled) data.categoryEnabled = '0'
        if (!data.mainModelName) data.mainModelName = data.mainModelName || ''
        data.categories = (data.categories || []).map(c => ({
            ...c,
            _tabKey: ++categoryTabKeySeed,
            subModelIdArr: c.subModelIds ? JSON.parse(c.subModelIds) : []
        }))
        form.value = data
        if (data.mainModelId) onMainModelChange(data.mainModelId, true)
        if (data.leftModelId) {
            listPortalSubModels(data.leftModelId).then(r => {
                grandchildOptions.value = r.data || []
            })
        }
        activeCategoryTab.value = data.categories[0] ? String(data.categories[0]._tabKey) : ''
        title.value = '修改通用工作台'
        open.value = true
    })
}

function submitForm() {
    proxy.$refs.formRef.validate(valid => {
        if (!valid) return
        if (form.value.categoryEnabled === '1') {
            const emptyName = (form.value.categories || []).find(c => !c.categoryName?.trim())
            if (emptyName) {
                proxy.$modal.msgWarning('请填写全部分类名称')
                return
            }
        }
        const data = { ...form.value }
        data.categories = (data.categories || []).map(c => {
            const item = { ...c }
            item.subModelIds = JSON.stringify(item.subModelIdArr || [])
            delete item.subModelIdArr
            delete item._tabKey
            return item
        })
        if (data.categoryEnabled !== '1') {
            data.categories = []
        }
        delete data.subModelIds
        delete data.subModelIdArr
        if (!data.id) {
            delete data.bizRules
        }
        const req = data.id ? updateWorkbench(data) : addWorkbench(data)
        req.then(() => {
            proxy.$modal.msgSuccess(data.id ? '修改成功' : '新增成功')
            open.value = false
            getList()
        })
    })
}

function handleDelete(row) {
    const delIds = row.id ? [row.id] : ids.value
    proxy.$modal.confirm('是否确认删除?').then(() => {
        return delWorkbench(delIds.join(','))
    }).then(() => { getList(); proxy.$modal.msgSuccess('删除成功') })
}

function handleGenerate(row) {
    proxy.$modal.confirm('确认生成工作台页面？将自动生成页面、数据服务接口、编译并生成菜单。').then(() => {
        return generateWorkbench(row.id)
    }).then(res => {
        proxy.$modal.msgSuccess(res.msg || '生成成功')
        getList()
    })
}

getList()
</script>

<style scoped>
.wb-category-box {
    margin: 0 0 8px 110px;
}
.wb-category-tabs {
    margin-top: 12px;
}
.wb-model-select-row {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    width: 100%;
}
.wb-selected-model-tags {
    flex: 1;
    min-height: 32px;
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 6px;
    padding: 4px 8px;
    border: 1px solid #dcdfe6;
    border-radius: 4px;
    background: #fff;
}
.wb-model-placeholder {
    font-size: 13px;
    color: #a8abb2;
    line-height: 24px;
}
:deep(.wb-row-disabled) {
    color: #c0c4cc;
}
</style>
