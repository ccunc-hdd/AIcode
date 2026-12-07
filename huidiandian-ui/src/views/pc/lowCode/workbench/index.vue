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
            <el-table-column label="操作" align="center" width="220" fixed="right">
                <template #default="scope">
                    <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)"
                        v-hasPermi="['lowcode:workbench:edit']">配置</el-button>
                    <el-button link type="primary" icon="View" @click="handlePreview(scope.row)">预览</el-button>
                    <el-dropdown style="margin: 0 10px; vertical-align: middle;">
                        <el-button link type="primary" icon="DArrowRight">更多</el-button>
                        <template #dropdown>
                            <el-dropdown-menu>
                                <el-dropdown-item icon="Promotion" @click="handleGenerate(scope.row)"
                                    v-hasPermi="['lowcode:workbench:generate']">生成</el-dropdown-item>
                                <el-dropdown-item icon="Iphone" @click="handleGenerateMobile(scope.row)"
                                    v-hasPermi="['lowcode:workbench:generate']">生成手机版</el-dropdown-item>
                                <el-dropdown-item icon="View" @click="handlePreviewMobile(scope.row)">预览手机版</el-dropdown-item>
                                <el-dropdown-item icon="Cpu" @click="handleGoWrite(scope.row)"
                                    v-hasPermi="['lowcode:workbench:edit']">代码编写</el-dropdown-item>
                                <el-dropdown-item icon="Delete" @click="handleDelete(scope.row)"
                                    v-hasPermi="['lowcode:workbench:remove']" style="color: #f56c6c;">删除</el-dropdown-item>
                            </el-dropdown-menu>
                        </template>
                    </el-dropdown>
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
                            <el-select v-model="form.leftModelId" filterable clearable
                                placeholder="请选择主模块关联的子模块" style="width: 100%"
                                :disabled="!form.mainModelId" @change="onLeftModelChange">
                                <el-option v-for="m in subModelOptions" :key="m.id" :label="m.moduleName"
                                    :value="modelIdKey(m.id)" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="右侧数据列表">
                            <el-select v-model="form.rightModelId" filterable clearable placeholder="选择孙模块"
                                style="width: 100%" :disabled="!form.leftModelId">
                                <el-option v-for="m in grandchildOptions" :key="m.id" :label="m.moduleName"
                                    :value="modelIdKey(m.id)" />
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
                                        <el-select v-model="cat.subModelIdArr" multiple filterable clearable
                                            collapse-tags collapse-tags-tooltip
                                            placeholder="请选择主模块关联的子模块" style="width: 100%"
                                            :disabled="!form.mainModelId">
                                            <el-option v-for="m in subModelOptions" :key="m.id"
                                                :label="m.moduleName" :value="modelIdKey(m.id)"
                                                :disabled="isSubModelTaken(m.id, cat)" />
                                        </el-select>
                                    </el-form-item>
                                </el-col>
                            </el-row>
                        </el-tab-pane>
                    </el-tabs>
                    <el-empty v-else description="暂未添加分类，请新增分类并选择模块" :image-size="64" />
                </div>
            </el-form>
            <template #footer>
                <el-button type="warning" icon="MagicStick" :loading="autoConfiguring" @click="handleAutoConfig">自动配置</el-button>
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

    </div>
</template>

<script setup>
import { ref, reactive, getCurrentInstance, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
    listWorkbench,
    getWorkbench,
    addWorkbench,
    updateWorkbench,
    delWorkbench,
    generateWorkbench,
    getWorkbenchConfigJson,
    listWorkbenchRelatedModels
} from '@/api/lowCode/workbench'
import { listPortalModels, listPortalSubModels } from '@/api/lowCode/workPortal'
import { getPageSource, listPageSource } from '@/api/lowCode/dynamicPage'
import { getAppPath } from '@/utils/huidiandian'
import { buildWorkbenchSfcTemplate, buildMobileWorkbenchSfcTemplate } from '@/utils/sfcGenerator'
import { extractJsonObject, idKey, normalizeAiIdList, runAutoConfigPrompt } from '@/utils/aiAutoConfig'

/** 与 doc/sql/portal_workbench_auto_config_all.sql 中提示词 id 保持一致 */
const WORKBENCH_AUTO_CONFIG_PROMPT_ID = '352010000000000003'

const { proxy } = getCurrentInstance()
const router = useRouter()
const route = useRoute()

const layoutStyleMap = { top_left: '顶部+左侧页签', top_top: '顶部+顶部页签', left: '左侧页签', top: '顶部页签' }
const LAYOUT_STYLE_ALLOWED = new Set(['top_left', 'top_top', 'left', 'top'])

const loading = ref(false)
const autoConfiguring = ref(false)
const showSearch = ref(true)
const dataList = ref([])
const total = ref(0)
const ids = ref([])
const multiple = ref(true)
const open = ref(false)
const title = ref('')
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

function onMainModelChange(val, keepSub = false) {
    if (!keepSub) {
        form.value.leftModelId = null
        form.value.rightModelId = null
        grandchildOptions.value = []
        if (form.value.categories) {
            form.value.categories.forEach(c => { c.subModelIdArr = [] })
        }
    }
    if (!val) {
        subModelOptions.value = []
        return Promise.resolve()
    }
    return listPortalSubModels(val).then(res => {
        subModelOptions.value = (res.data || []).map(m => ({ ...m, id: modelIdKey(m.id) }))
    })
}

function loadGrandchildOptions(leftModelId) {
    grandchildOptions.value = []
    if (!leftModelId) return
    listWorkbenchRelatedModels(leftModelId).then(res => {
        grandchildOptions.value = (res.data || []).map(m => ({ ...m, id: modelIdKey(m.id) }))
    })
}

function onLeftModelChange(val) {
    form.value.rightModelId = null
    loadGrandchildOptions(val)
}

function isSubModelTaken(modelId, currentCat) {
    return (form.value.categories || []).some(cat => {
        if (cat === currentCat || cat._tabKey === currentCat._tabKey) return false
        return (cat.subModelIdArr || []).some(id => String(id) === String(modelId))
    })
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
        categories: []
    }
    grandchildOptions.value = []
    subModelOptions.value = []
    activeCategoryTab.value = ''
}

function handleAdd() {
    resetForm()
    title.value = '新增通用工作台'
    open.value = true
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
        if (!allModels.length) {
            proxy.$modal.msgWarning('暂无可用业务模块，无法自动配置')
            return
        }
        const resultText = await runAutoConfigPrompt(
            WORKBENCH_AUTO_CONFIG_PROMPT_ID,
            { moduleId: lockedMainModelId },
            'wb_auto'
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
    const knownModelIds = new Set(allModels.map(m => modelIdKey(m.id)))
    // 主模块由前端锁定传递，禁止被 AI JSON 覆盖
    const mainModelId = idKey(lockedMainModelId)
    if (!mainModelId || !knownModelIds.has(mainModelId)) {
        proxy.$modal.msgWarning('主模块无效，请重新选择主模块后再自动配置')
        return
    }
    const mainModel = allModels.find(m => isSameModelId(m.id, mainModelId))
    if (parsed.workbenchName) {
        form.value.workbenchName = String(parsed.workbenchName)
    }
    if (parsed.remark != null) {
        form.value.remark = String(parsed.remark)
    }
    const layout = parsed.layoutStyle || parsed.layout_style || 'top_left'
    form.value.layoutStyle = LAYOUT_STYLE_ALLOWED.has(layout) ? layout : 'top_left'
    form.value.mainModelId = mainModelId
    form.value.mainModelName = mainModel?.moduleName || ''

    const subRes = await listPortalSubModels(mainModelId)
    subModelOptions.value = (subRes.data || []).map(m => ({ ...m, id: modelIdKey(m.id) }))
    // 左侧 / 分类子模块：仅主模块关联子模块；右侧另取左模块的孙模块
    const mainRelatedIdSet = new Set(subModelOptions.value.map(m => modelIdKey(m.id)).filter(Boolean))

    let leftModelId = idKey(parsed.leftModelId || parsed.left_model_id)
    if (leftModelId && !mainRelatedIdSet.has(leftModelId)) {
        leftModelId = ''
    }
    if (!leftModelId && subModelOptions.value.length) {
        leftModelId = modelIdKey(subModelOptions.value[0].id)
    }
    form.value.leftModelId = leftModelId || null

    let rightModelId = idKey(parsed.rightModelId || parsed.right_model_id)
    if (leftModelId) {
        const gcRes = await listWorkbenchRelatedModels(leftModelId)
        grandchildOptions.value = (gcRes.data || []).map(m => ({ ...m, id: modelIdKey(m.id) }))
        const gcIds = new Set(grandchildOptions.value.map(m => modelIdKey(m.id)))
        if (rightModelId && !gcIds.has(rightModelId)) {
            rightModelId = ''
        }
        // 有孙模块候选时兜底填第一个，避免 AI 照抄示例 null / 误选兄弟模块导致右侧为空
        if (!rightModelId && grandchildOptions.value.length) {
            rightModelId = modelIdKey(grandchildOptions.value[0].id)
        }
    } else {
        grandchildOptions.value = []
        rightModelId = ''
    }
    form.value.rightModelId = rightModelId || null

    const categoryEnabled = parsed.categoryEnabled === '1' || parsed.category_enabled === '1' ? '1' : '0'
    form.value.categoryEnabled = categoryEnabled
    const rawCats = Array.isArray(parsed.categories) ? parsed.categories : []
    const mainRelatedIds = subModelOptions.value.map(m => modelIdKey(m.id)).filter(Boolean)

    if (categoryEnabled === '1') {
        const used = new Set()
        let categories = (rawCats.length ? rawCats : [{}]).slice(0, 6).map((c, idx) => {
            const subIds = normalizeAiIdList(c.subModelIds || c.sub_model_ids)
                .filter(id => mainRelatedIdSet.has(id) && !used.has(id))
            subIds.forEach(id => used.add(id))
            return {
                _tabKey: ++categoryTabKeySeed,
                categoryName: c.categoryName || c.category_name || `分类 ${idx + 1}`,
                orderNum: Number.isFinite(Number(c.orderNum ?? c.order_num)) ? Number(c.orderNum ?? c.order_num) : (idx + 1),
                subModelIdArr: subIds
            }
        })
        // 每个分类至少绑定 1 个主模块关联子模块；空则从剩余候选兜底
        const leftover = mainRelatedIds.filter(id => !used.has(id))
        for (const cat of categories) {
            if (cat.subModelIdArr.length) {
                continue
            }
            const next = leftover.shift()
            if (!next) {
                break
            }
            cat.subModelIdArr = [next]
            used.add(next)
        }
        // 仍无子模块的分类丢弃；若全部被丢弃且有候选，按模块各建一个分类
        categories = categories.filter(c => c.subModelIdArr.length > 0)
        if (!categories.length && mainRelatedIds.length) {
            categories = mainRelatedIds.slice(0, 4).map((id, idx) => ({
                _tabKey: ++categoryTabKeySeed,
                categoryName: subModelOptions.value.find(m => modelIdKey(m.id) === id)?.moduleName || `分类 ${idx + 1}`,
                orderNum: idx + 1,
                subModelIdArr: [id]
            }))
        }
        form.value.categories = categories
        if (!categories.length) {
            form.value.categoryEnabled = '0'
        }
        activeCategoryTab.value = categories[0] ? String(categories[0]._tabKey) : ''
    } else {
        form.value.categories = []
        activeCategoryTab.value = ''
    }

    proxy.$refs.formRef?.clearValidate?.()
    proxy.$modal.msgSuccess('已填充 AI 推荐，请确认后保存')
}

/** 解析模块 ID 数组：雪花 ID 必须以字符串保留，避免 JSON 数字丢精度 */
function parseModelIdArray(jsonStr) {
    if (!jsonStr) {
        return []
    }
    try {
        const quoted = String(jsonStr).replace(/([{,\[\s])(-?\d{15,})(?=\s*[,\]}])/g, '$1"$2"')
        const arr = JSON.parse(quoted)
        if (!Array.isArray(arr)) {
            return []
        }
        return arr.map(v => (v === null || v === undefined || v === '' ? '' : String(v))).filter(Boolean)
    } catch {
        return []
    }
}

function handleUpdate(row) {
    const id = row.id || ids.value[0]
    getWorkbench(id).then(res => {
        const data = res.data
        if (!data.categoryEnabled) data.categoryEnabled = '0'
        if (!data.mainModelName) data.mainModelName = data.mainModelName || ''
        data.categories = (data.categories || []).map(c => ({
            ...c,
            _tabKey: ++categoryTabKeySeed,
            subModelIdArr: parseModelIdArray(c.subModelIds)
        }))
        if (data.mainModelId != null) data.mainModelId = modelIdKey(data.mainModelId)
        if (data.leftModelId != null) data.leftModelId = modelIdKey(data.leftModelId)
        if (data.rightModelId != null) data.rightModelId = modelIdKey(data.rightModelId)
        form.value = data
        if (data.mainModelId) onMainModelChange(data.mainModelId, true)
        if (data.leftModelId) {
            loadGrandchildOptions(data.leftModelId)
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
            item.subModelIds = JSON.stringify((item.subModelIdArr || []).map(id => String(id)).filter(Boolean))
            delete item.subModelIdArr
            delete item._tabKey
            return item
        })
        if (data.categoryEnabled !== '1') {
            data.categories = []
        }
        delete data.subModelIds
        delete data.subModelIdArr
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
    proxy.$modal.confirm('确认生成工作台页面？将由前端组装页面源码并自动编译发布。').then(() => {
        return getWorkbenchConfigJson(row.id)
    }).then(res => {
        const vueSource = buildWorkbenchSfcTemplate(res.data || {})
        return generateWorkbench(row.id, vueSource)
    }).then(res => {
        proxy.$modal.msgSuccess(res.msg || '生成成功')
        getList()
    }).catch(() => {})
}

/** 手机版页面编码与电脑版相同（workbench_{configId}），仅终端类型不同 */
function mobilePageCode(configId) {
    return 'workbench_' + configId
}

function handleGenerateMobile(row) {
    proxy.$modal.confirm('确认生成手机版工作台页面？将由前端组装手机版源码并自动编译发布。').then(() => {
        return getWorkbenchConfigJson(row.id)
    }).then(res => {
        const vueSource = buildMobileWorkbenchSfcTemplate(res.data || {})
        return generateWorkbench(row.id, vueSource, 'mobile')
    }).then(res => {
        proxy.$modal.msgSuccess(res.msg || '手机版生成成功')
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
        const configRes = await getWorkbenchConfigJson(row.id)
        const tableName = configRes.data?.mainTableName
        if (!tableName) {
            proxy.$modal.msgWarning('缺少主模块信息，请重新保存配置后再预览')
            return
        }
        const appId = sessionStorage.getItem('App-Id')
        // 手机版需要在工作台内带入主模块记录 id（与电脑版一致，运行时可再切换）
        const routePath = `/mobile/dynamic/${tableName}/${mobilePageCode(row.id)}`
        window.open(window.location.origin + (appId ? `/app/${appId}` : '') + routePath, '_blank')
    } catch (e) {
        console.error('工作台手机版预览失败', e)
        proxy.$modal.msgError('预览失败，请稍后重试')
    } finally {
        proxy.$modal.closeLoading()
    }
}

function handleGoWrite(row) {
    if (!row.pageId) {
        proxy.$modal.msgWarning('请先生成工作台页面后再进行代码编写')
        return
    }
    router.push(getAppPath(`/ai/write/${row.pageId}`))
}

async function handlePreview(row) {
    if (!row.pageId || row.publishStatus !== '1') {
        proxy.$modal.msgWarning('请先生成工作台页面后再预览')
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
        console.error('工作台预览失败', e)
        proxy.$modal.msgError('预览失败，请稍后重试')
    } finally {
        proxy.$modal.closeLoading()
    }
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
.wb-category-box {
    margin: 0 0 8px 110px;
}
.wb-category-tabs {
    margin-top: 12px;
}
</style>
