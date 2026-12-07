<template>
    <div class="app-container">
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="90px">
            <el-form-item label="名称" prop="configName">
                <el-input v-model="queryParams.configName" placeholder="请输入名称" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item>
                <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
                <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
            <el-col :span="1.5">
                <el-button type="primary" plain icon="Plus" @click="handleAdd"
                    v-hasPermi="['lowcode:resourceAlloc:add']">新增</el-button>
            </el-col>
            <el-col :span="1.5">
                <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete"
                    v-hasPermi="['lowcode:resourceAlloc:remove']">删除</el-button>
            </el-col>
            <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
        </el-row>

        <el-table v-loading="loading" :data="dataList" @selection-change="handleSelectionChange">
            <el-table-column type="selection" width="55" align="center" />
            <el-table-column label="名称" align="center" prop="configName" min-width="160" :show-overflow-tooltip="true" />
            <el-table-column label="资源模块" align="center" prop="mainModelName" min-width="140" :show-overflow-tooltip="true" />
            <el-table-column label="子资源" align="center" prop="subModelName" min-width="140" :show-overflow-tooltip="true" />
            <el-table-column label="详情页面" align="center" prop="detailPageName" min-width="160" :show-overflow-tooltip="true" />
            <el-table-column label="资源使用工作台页面" align="center" prop="usageWorkbenchPageName" min-width="180"
                :show-overflow-tooltip="true" />
            <el-table-column label="生成状态" align="center" prop="publishStatus" width="100">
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
                        v-hasPermi="['lowcode:resourceAlloc:edit']">配置</el-button>
                    <el-dropdown style="margin: 0 10px; vertical-align: middle;">
                        <el-button link type="primary" icon="MagicStick"
                            v-hasPermi="['lowcode:resourceAlloc:generate']">生成</el-button>
                        <template #dropdown>
                            <el-dropdown-menu>
                                <el-dropdown-item icon="Coin" @click="handleBuildTables(scope.row)">生成分配表</el-dropdown-item>
                                <el-dropdown-item icon="Monitor"
                                    @click="handleGeneratePage(scope.row, 'workbench', 'pc')">生成分配工作台页面（PC版）</el-dropdown-item>
                                <el-dropdown-item icon="Iphone"
                                    @click="handleGeneratePage(scope.row, 'workbench', 'mobile')">生成分配工作台页面（手机版）</el-dropdown-item>
                                <el-dropdown-item icon="DataAnalysis" :disabled="isSimpleEdition(scope.row)"
                                    @click="handleGenerateUsagePages(scope.row, 'pc')">生成资源使用页面（概况/工作台）</el-dropdown-item>
                                <el-dropdown-item icon="Iphone" :disabled="isSimpleEdition(scope.row)"
                                    @click="handleGenerateUsagePages(scope.row, 'mobile')">生成资源使用页面（概况/工作台）手机版</el-dropdown-item>
                                <el-dropdown-item icon="Files" :disabled="isSimpleEdition(scope.row)"
                                    @click="handleGeneratePage(scope.row, 'mylist', 'pc')">生成我的资源列表页（PC版）</el-dropdown-item>
                                <el-dropdown-item icon="Iphone" :disabled="isSimpleEdition(scope.row)"
                                    @click="handleGeneratePage(scope.row, 'mylist', 'mobile')">生成我的资源列表页（手机版）</el-dropdown-item>
                                <el-dropdown-item divided icon="View"
                                    @click="handlePreviewPage(scope.row, 'workbench', 'pc')">预览PC版</el-dropdown-item>
                                <el-dropdown-item icon="View"
                                    @click="handlePreviewPage(scope.row, 'workbench', 'mobile')">预览手机版</el-dropdown-item>
                                <el-dropdown-item icon="View" :disabled="isSimpleEdition(scope.row)"
                                    @click="handlePreviewPage(scope.row, 'mylist', 'pc')">预览我的资源列表页（PC版）</el-dropdown-item>
                                <el-dropdown-item icon="View" :disabled="isSimpleEdition(scope.row)"
                                    @click="handlePreviewPage(scope.row, 'mylist', 'mobile')">预览我的资源列表页（手机版）</el-dropdown-item>
                            </el-dropdown-menu>
                        </template>
                    </el-dropdown>
                    <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)"
                        v-hasPermi="['lowcode:resourceAlloc:remove']">删除</el-button>
                </template>
            </el-table-column>
        </el-table>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize" @pagination="getList" />

        <el-dialog :title="title" v-model="open" width="860px" append-to-body destroy-on-close top="6vh">
            <el-form ref="formRef" :model="form" :rules="rules" label-width="150px">
                <el-form-item label="名称" prop="configName">
                    <el-input v-model="form.configName" placeholder="请输入名称" />
                </el-form-item>
                <el-form-item label="备注">
                    <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
                </el-form-item>

                <el-divider content-position="left">资源模块</el-divider>
                <el-row :gutter="16">
                    <el-col :span="12">
                        <el-form-item label="业务功能版本" prop="editionType">
                            <el-select v-model="form.editionType" placeholder="请选择业务功能版本" style="width: 100%">
                                <el-option label="简易版" value="simple" />
                                <el-option label="完整版" value="full" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                </el-row>
                <el-row :gutter="16">
                    <el-col :span="12">
                        <el-form-item label="选择资源模块" prop="mainModelId">
                            <el-input v-model="form.mainModelName" placeholder="请选择资源模块" readonly>
                                <template #append>
                                    <el-button icon="Search" @click="openModelDialog" />
                                </template>
                            </el-input>
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="选择子资源">
                            <el-select v-model="form.subModelId" filterable clearable placeholder="请选择子资源"
                                style="width: 100%" :disabled="!form.mainModelId" @change="onSubModelChange">
                                <el-option v-for="m in subModelOptions" :key="m.id" :label="m.moduleName"
                                    :value="String(m.id)" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                </el-row>
                <el-form-item label="业务字段说明">
                    <el-input v-model="form.businessFieldDesc" type="textarea" :rows="4"
                        placeholder="请输入业务字段说明，将作为提示词交给AI生成分配表业务字段" />
                </el-form-item>

                <el-divider content-position="left">页面配置</el-divider>
                <el-row :gutter="16">
                    <el-col :span="12">
                        <el-form-item label="详情按钮名称">
                            <el-input v-model="form.detailButtonName" placeholder="请输入详情按钮名称" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="详情页面">
                            <el-input v-model="form.detailPageName" placeholder="请选择详情页面" readonly>
                                <template #append>
                                    <el-button icon="Search" @click="openPageDialog('detail')" />
                                </template>
                            </el-input>
                        </el-form-item>
                    </el-col>
                </el-row>
                <el-row :gutter="16">
                    <el-col :span="12">
                        <el-form-item label="资源使用按钮名称">
                            <el-input v-model="form.usageButtonName" placeholder="请输入资源使用按钮名称" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="资源使用工作台页面">
                            <el-input v-model="form.usageWorkbenchPageName" placeholder="请选择资源使用工作台页面" readonly>
                                <template #append>
                                    <el-button icon="Search" @click="openPageDialog('usage')" />
                                </template>
                            </el-input>
                        </el-form-item>
                    </el-col>
                </el-row>
            </el-form>
            <template #footer>
                <el-button @click="open = false">取 消</el-button>
                <el-button type="primary" @click="submitForm">确 定</el-button>
            </template>
        </el-dialog>

        <!-- 选择资源模块（单选） -->
        <el-dialog title="选择资源模块" v-model="modelDialogOpen" width="800px" append-to-body destroy-on-close>
            <el-form :model="modelQuery" inline @submit.prevent>
                <el-form-item label="模块名称">
                    <el-input v-model="modelQuery.moduleName" placeholder="请输入模块名称" clearable
                        @keyup.enter="filterModelList" />
                </el-form-item>
                <el-form-item label="表名称">
                    <el-input v-model="modelQuery.tableName" placeholder="请输入表名称" clearable
                        @keyup.enter="filterModelList" />
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" icon="Search" @click="filterModelList">搜索</el-button>
                    <el-button icon="Refresh" @click="resetModelQuery">重置</el-button>
                </el-form-item>
            </el-form>
            <el-table v-loading="modelDialogLoading" :data="modelPagedList" @row-click="handleModelRowClick">
                <el-table-column label="选择" width="60" align="center">
                    <template #default="scope">
                        <el-radio v-model="selectedModelId" :value="String(scope.row.id)">{{ '' }}</el-radio>
                    </template>
                </el-table-column>
                <el-table-column label="模块名称" prop="moduleName" min-width="160" :show-overflow-tooltip="true" />
                <el-table-column label="表名称" prop="tableName" min-width="160" :show-overflow-tooltip="true" />
                <el-table-column label="描述" prop="tableComment" min-width="160" :show-overflow-tooltip="true" />
            </el-table>
            <pagination v-show="modelDialogTotal > 0" :total="modelDialogTotal" v-model:page="modelDialogPage"
                v-model:limit="modelDialogPageSize" @pagination="updateModelPagedList" />
            <template #footer>
                <el-button type="primary" @click="confirmModelSelect">确 定</el-button>
                <el-button @click="modelDialogOpen = false">取 消</el-button>
            </template>
        </el-dialog>

        <!-- 选择页面（详情页面 / 资源使用工作台页面） -->
        <el-dialog :title="pageDialogTitle" v-model="pageDialogOpen" width="800px" append-to-body destroy-on-close>
            <el-form :model="pageQuery" inline @submit.prevent>
                <el-form-item label="页面名称">
                    <el-input v-model="pageQuery.pageName" placeholder="请输入页面名称" clearable @keyup.enter="getPageList" />
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" icon="Search" @click="getPageList">搜索</el-button>
                    <el-button icon="Refresh" @click="resetPageQuery">重置</el-button>
                </el-form-item>
            </el-form>
            <el-table v-loading="pageLoading" :data="pageList" @row-click="handlePageRowClick">
                <el-table-column label="选择" width="60" align="center">
                    <template #default="scope">
                        <el-radio v-model="selectedPageId" :value="String(scope.row.id)">{{ '' }}</el-radio>
                    </template>
                </el-table-column>
                <el-table-column label="页面名称" prop="pageName" min-width="180" :show-overflow-tooltip="true" />
                <el-table-column label="页面编码" prop="pageCode" min-width="180" :show-overflow-tooltip="true" />
                <el-table-column label="终端" prop="terminalType" width="90" align="center" />
            </el-table>
            <pagination v-show="pageTotal > 0" :total="pageTotal" v-model:page="pageQuery.pageNum"
                v-model:limit="pageQuery.pageSize" @pagination="getPageList" />
            <template #footer>
                <el-button type="primary" @click="confirmPageSelect">确 定</el-button>
                <el-button @click="pageDialogOpen = false">取 消</el-button>
            </template>
        </el-dialog>
    </div>
</template>

<script setup>
import { ref, reactive, getCurrentInstance, onMounted } from 'vue'
import {
    listResourceAlloc,
    getResourceAlloc,
    addResourceAlloc,
    updateResourceAlloc,
    delResourceAlloc,
    buildResourceAllocTables,
    getResourceAllocPageConfig,
    generateResourceAllocPage,
    generateResourceAllocUsagePages
} from '@/api/lowCode/resourceAlloc'
import { buildResourceAllocWorkbenchSfc } from '@/utils/sfc-generator/builder/pc-resource-alloc-workbench'
import { buildResourceAllocMyListSfc } from '@/utils/sfc-generator/builder/pc-resource-alloc-my-list'
import { buildResourceAllocUsageOverviewSfc } from '@/utils/sfc-generator/builder/pc-resource-alloc-usage-overview'
import { buildResourceAllocUsageWorkbenchSfc } from '@/utils/sfc-generator/builder/pc-resource-alloc-usage-workbench'
import { buildMobileResourceAllocWorkbenchSfc } from '@/utils/sfc-generator/builder/mobile-resource-alloc-workbench'
import { buildMobileResourceAllocMyListSfc } from '@/utils/sfc-generator/builder/mobile-resource-alloc-my-list'
import { buildMobileResourceAllocUsageOverviewSfc } from '@/utils/sfc-generator/builder/mobile-resource-alloc-usage-overview'
import { buildMobileResourceAllocUsageWorkbenchSfc } from '@/utils/sfc-generator/builder/mobile-resource-alloc-usage-workbench'
import { listPortalModels, listPortalSubModels } from '@/api/lowCode/workPortal'
import { listPageSource } from '@/api/lowCode/dynamicPage'

const { proxy } = getCurrentInstance()

const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const multiple = ref(true)
const total = ref(0)
const dataList = ref([])
const title = ref('')
const open = ref(false)

const queryParams = reactive({
    pageNum: 1,
    pageSize: 10,
    configName: undefined
})

const form = ref({})
const rules = {
    configName: [{ required: true, message: '名称不能为空', trigger: 'blur' }],
    mainModelId: [{ required: true, message: '请选择资源模块', trigger: 'change' }]
}

const subModelOptions = ref([])

/** 选择资源模块弹窗 */
const modelDialogOpen = ref(false)
const modelDialogLoading = ref(false)
const modelQuery = reactive({ moduleName: undefined, tableName: undefined })
const modelListAll = ref([])
const modelFilteredList = ref([])
const modelPagedList = ref([])
const modelDialogPage = ref(1)
const modelDialogPageSize = ref(10)
const modelDialogTotal = ref(0)
const selectedModelId = ref('')

/** 选择页面弹窗 */
const pageDialogOpen = ref(false)
const pageDialogTitle = ref('选择页面')
const pageDialogTarget = ref('detail')
const pageLoading = ref(false)
const pageList = ref([])
const pageTotal = ref(0)
const selectedPageId = ref('')
const pageQuery = reactive({ pageNum: 1, pageSize: 10, pageName: undefined })

function getList() {
    loading.value = true
    listResourceAlloc(queryParams).then(res => {
        dataList.value = res.rows || []
        total.value = res.total || 0
    }).finally(() => {
        loading.value = false
    })
}

function handleQuery() {
    queryParams.pageNum = 1
    getList()
}

function resetQuery() {
    proxy.resetForm('queryRef')
    handleQuery()
}

function handleSelectionChange(selection) {
    ids.value = selection.map(item => item.id)
    multiple.value = !selection.length
}

function resetForm() {
    form.value = {
        id: undefined,
        configName: '',
        mainModelId: undefined,
        mainModelName: '',
        subModelId: undefined,
        editionType: 'full',
        businessFieldDesc: '',
        detailButtonName: '',
        detailPageId: undefined,
        detailPageName: '',
        usageButtonName: '',
        usageWorkbenchPageId: undefined,
        usageWorkbenchPageName: '',
        remark: ''
    }
    subModelOptions.value = []
}

function handleAdd() {
    resetForm()
    title.value = '新增资源分配工作台配置'
    open.value = true
}

function handleUpdate(row) {
    resetForm()
    title.value = '配置资源分配工作台'
    open.value = true
    getResourceAlloc(row.id).then(res => {
        const data = res.data || {}
        form.value = {
            ...form.value,
            ...data,
            id: data.id != null ? String(data.id) : undefined,
            mainModelId: data.mainModelId != null ? String(data.mainModelId) : undefined,
            subModelId: data.subModelId != null ? String(data.subModelId) : undefined,
            detailPageId: data.detailPageId != null ? String(data.detailPageId) : undefined,
            usageWorkbenchPageId: data.usageWorkbenchPageId != null ? String(data.usageWorkbenchPageId) : undefined
        }
        if (form.value.mainModelId) {
            loadSubModels(form.value.mainModelId)
        }
    })
}

function submitForm() {
    proxy.$refs['formRef'].validate(valid => {
        if (!valid) {
            return
        }
        const payload = { ...form.value }
        if (payload.id) {
            updateResourceAlloc(payload).then(() => {
                proxy.$modal.msgSuccess('修改成功')
                open.value = false
                getList()
            })
        } else {
            addResourceAlloc(payload).then(() => {
                proxy.$modal.msgSuccess('新增成功')
                open.value = false
                getList()
            })
        }
    })
}

function handleDelete(row) {
    const delIds = row ? [row.id] : ids.value
    if (!delIds.length) {
        return
    }
    proxy.$modal.confirm('是否确认删除选中的资源分配工作台配置？').then(() => {
        return delResourceAlloc(delIds.join(','))
    }).then(() => {
        getList()
        proxy.$modal.msgSuccess('删除成功')
    }).catch(() => {})
}

/** 简易版：只生成分配表与分配工作台，用户端页面（资源使用页、我的资源列表页）不可生成/预览 */
function isSimpleEdition(row) {
    return row && row.editionType === 'simple'
}

function handleGenerateUsagePages(row, terminalType) {
    const mobile = terminalType === 'mobile'
    const label = mobile ? '资源使用概况（手机版）与资源使用工作台（手机版）' : '资源使用概况与资源使用工作台'
    proxy.$modal.confirm('将生成「' + label + '」两个页面（含页面代码与数据接口），是否继续？').then(() => {
        proxy.$modal.loading('正在生成' + label + '...')
        return getResourceAllocPageConfig(row.id).then(res => {
            const config = res.data || {}
            const overviewVueSource = mobile
                ? buildMobileResourceAllocUsageOverviewSfc(config)
                : buildResourceAllocUsageOverviewSfc(config)
            const workbenchVueSource = mobile
                ? buildMobileResourceAllocUsageWorkbenchSfc(config)
                : buildResourceAllocUsageWorkbenchSfc(config)
            return generateResourceAllocUsagePages(row.id, overviewVueSource, workbenchVueSource, mobile ? 'mobile' : 'pc')
        }).then(async res => {
            // 电脑版生成后，配置已回写页面关联；此处同步刷新已存在的「我的资源列表页」，
            // 使其「查看详情 / 参加培训」按钮指向最新路由（手机版不改配置，无需刷新）
            if (!mobile) {
                await refreshMyListPage(row.id)
            }
            return res
        })
    }).then(res => {
        proxy.$modal.closeLoading()
        proxy.$modal.msgSuccess(res.msg || '生成成功')
        getList()
    }).catch(() => {
        proxy.$modal.closeLoading()
    })
}

/** 重新生成已存在的「我的资源列表页」（PC），使其按钮路由与最新配置保持一致 */
async function refreshMyListPage(configId) {
    try {
        const pageRes = await listPageSource({ pageCode: 'zyfp_my_' + configId, terminalType: 'pc', pageNum: 1, pageSize: 1 })
        const exists = (pageRes.rows || [])[0]
        if (!exists) {
            return
        }
        const cfgRes = await getResourceAllocPageConfig(configId)
        await generateResourceAllocPage(configId, 'mylist', buildResourceAllocMyListSfc(cfgRes.data || {}), 'pc')
    } catch (e) {
        console.warn('刷新我的资源列表页失败', e)
    }
}

function handleGeneratePage(row, type, terminalType) {
    const mobile = terminalType === 'mobile'
    const label = (type === 'mylist' ? '我的资源列表页' : '分配工作台页面') + (mobile ? '（手机版）' : '（PC版）')
    proxy.$modal.confirm('将生成' + label + '（包含前端页面文件与页面数据接口），是否继续？').then(() => {
        proxy.$modal.loading('正在生成' + label + '...')
        return getResourceAllocPageConfig(row.id).then(res => {
            const config = res.data || {}
            let vueSource
            if (type === 'mylist') {
                vueSource = mobile ? buildMobileResourceAllocMyListSfc(config) : buildResourceAllocMyListSfc(config)
            } else {
                vueSource = mobile ? buildMobileResourceAllocWorkbenchSfc(config) : buildResourceAllocWorkbenchSfc(config)
            }
            return generateResourceAllocPage(row.id, type, vueSource, mobile ? 'mobile' : 'pc')
        })
    }).then(res => {
        proxy.$modal.closeLoading()
        proxy.$modal.msgSuccess(res.msg || '生成成功')
        getList()
    }).catch(() => {
        proxy.$modal.closeLoading()
    })
}

/**
 * 预览生成的页面：按终端类型定位页面记录并打开对应路由
 */
async function handlePreviewPage(row, type, terminalType) {
    const mobile = terminalType === 'mobile'
    const label = (type === 'mylist' ? '我的资源列表页' : '分配工作台页面') + (mobile ? '（手机版）' : '（PC版）')
    proxy.$modal.loading('正在打开' + label + '...')
    try {
        const cfgRes = await getResourceAllocPageConfig(row.id)
        const config = cfgRes.data || {}
        const pageCode = type === 'mylist' ? config.myPageCode : config.pageCode
        if (!pageCode) {
            proxy.$modal.msgWarning('未获取到页面编码，请先保存配置')
            return
        }
        const pageRes = await listPageSource({ pageCode, terminalType: mobile ? 'mobile' : 'pc', pageNum: 1, pageSize: 1 })
        const page = (pageRes.rows || [])[0]
        if (!page) {
            proxy.$modal.msgWarning(label + '尚未生成，请先执行生成')
            return
        }
        let routePath = (mobile ? '/mobile' : '') + '/dynamic/' + config.categorySegment + '/' + pageCode
        const appId = sessionStorage.getItem('App-Id')
        if (appId) {
            routePath = '/app/' + appId + routePath
        }
        window.open(window.location.origin + routePath, '_blank')
    } catch (e) {
        proxy.$modal.msgError('预览失败，请稍后重试')
    } finally {
        proxy.$modal.closeLoading()
    }
}

function handleBuildTables(row) {
    proxy.$modal.confirm('将根据该配置创建主模块与子模块分配表，业务字段由AI生成，是否继续？').then(() => {
        proxy.$modal.loading('正在调用AI生成分配表业务字段，请稍候...')
        return buildResourceAllocTables(row.id)
    }).then(res => {
        proxy.$modal.closeLoading()
        const tables = res.data || {}
        const parts = []
        if (tables.mainTable) parts.push('主分配表：' + tables.mainTable)
        if (tables.subTable) parts.push('子分配表：' + tables.subTable)
        proxy.$modal.msgSuccess('分配表创建成功' + (parts.length ? '（' + parts.join('；') + '）' : ''))
        getList()
    }).catch(() => {
        proxy.$modal.closeLoading()
    })
}

function loadSubModels(mainModelId) {
    subModelOptions.value = []
    if (!mainModelId) {
        return
    }
    listPortalSubModels(mainModelId).then(res => {
        subModelOptions.value = res.data || []
    })
}

function onSubModelChange() {
    // 子资源变化时无需联动其它字段
}

function openModelDialog() {
    selectedModelId.value = form.value.mainModelId ? String(form.value.mainModelId) : ''
    modelQuery.moduleName = undefined
    modelQuery.tableName = undefined
    modelDialogOpen.value = true
    modelDialogLoading.value = true
    listPortalModels().then(res => {
        modelListAll.value = res.data || []
        filterModelList()
    }).finally(() => {
        modelDialogLoading.value = false
    })
}

function filterModelList() {
    const nameKw = (modelQuery.moduleName || '').trim().toLowerCase()
    const tableKw = (modelQuery.tableName || '').trim().toLowerCase()
    modelFilteredList.value = modelListAll.value.filter(m => {
        const matchName = !nameKw || (m.moduleName || '').toLowerCase().includes(nameKw)
        const matchTable = !tableKw || (m.tableName || '').toLowerCase().includes(tableKw)
        return matchName && matchTable
    })
    modelDialogPage.value = 1
    updateModelPagedList()
}

function updateModelPagedList() {
    modelDialogTotal.value = modelFilteredList.value.length
    const start = (modelDialogPage.value - 1) * modelDialogPageSize.value
    modelPagedList.value = modelFilteredList.value.slice(start, start + modelDialogPageSize.value)
}

function resetModelQuery() {
    modelQuery.moduleName = undefined
    modelQuery.tableName = undefined
    filterModelList()
}

function handleModelRowClick(row) {
    selectedModelId.value = String(row.id)
}

function confirmModelSelect() {
    if (!selectedModelId.value) {
        proxy.$modal.msgWarning('请选择资源模块')
        return
    }
    const hit = modelListAll.value.find(m => String(m.id) === String(selectedModelId.value))
    const changed = String(form.value.mainModelId || '') !== String(selectedModelId.value)
    form.value.mainModelId = selectedModelId.value
    form.value.mainModelName = hit ? hit.moduleName : ''
    if (changed) {
        form.value.subModelId = undefined
    }
    modelDialogOpen.value = false
    loadSubModels(form.value.mainModelId)
}

function openPageDialog(target) {
    pageDialogTarget.value = target
    pageDialogTitle.value = target === 'usage' ? '选择资源使用工作台页面' : '选择详情页面'
    selectedPageId.value = String(
        (target === 'usage' ? form.value.usageWorkbenchPageId : form.value.detailPageId) || ''
    )
    pageQuery.pageNum = 1
    pageQuery.pageName = undefined
    pageDialogOpen.value = true
    getPageList()
}

function getPageList() {
    pageLoading.value = true
    listPageSource(pageQuery).then(res => {
        pageList.value = res.rows || []
        pageTotal.value = res.total || 0
    }).finally(() => {
        pageLoading.value = false
    })
}

function resetPageQuery() {
    pageQuery.pageName = undefined
    pageQuery.pageNum = 1
    getPageList()
}

function handlePageRowClick(row) {
    selectedPageId.value = String(row.id)
}

function confirmPageSelect() {
    if (!selectedPageId.value) {
        proxy.$modal.msgWarning('请选择页面')
        return
    }
    const hit = pageList.value.find(p => String(p.id) === String(selectedPageId.value))
    const pageName = hit ? hit.pageName : ''
    if (pageDialogTarget.value === 'usage') {
        form.value.usageWorkbenchPageId = selectedPageId.value
        form.value.usageWorkbenchPageName = pageName
    } else {
        form.value.detailPageId = selectedPageId.value
        form.value.detailPageName = pageName
    }
    pageDialogOpen.value = false
}

onMounted(() => {
    getList()
})
</script>
