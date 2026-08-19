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

        <!-- 新增/修改弹窗 -->
        <el-dialog :title="title" v-model="open" width="900px" append-to-body destroy-on-close top="5vh">
            <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
                <el-row :gutter="16">
                    <el-col :span="12">
                        <el-form-item label="工作台名称" prop="workbenchName">
                            <el-input v-model="form.workbenchName" placeholder="请输入名称" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="样式方案" prop="layoutStyle">
                            <el-select v-model="form.layoutStyle" placeholder="请选择">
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
                            <el-select v-model="form.mainModelId" filterable placeholder="选择主模块" @change="onMainModelChange">
                                <el-option v-for="m in modelList" :key="m.id" :label="m.moduleName" :value="m.id" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="子模块">
                            <el-select v-model="form.subModelIdArr" multiple filterable placeholder="选择子模块">
                                <el-option v-for="m in subModelOptions" :key="m.id" :label="m.moduleName" :value="m.id" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                </el-row>
                <el-form-item label="备注">
                    <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="请输入备注" />
                </el-form-item>

                <!-- 业务规则 -->
                <el-divider content-position="left">业务规则（数据服务接口）</el-divider>
                <el-table :data="form.bizRules" border size="small" style="margin-bottom: 16px">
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
                    <el-table-column label="操作" width="80" align="center">
                        <template #default="{ $index }">
                            <el-button link type="danger" icon="Delete" @click="form.bizRules.splice($index, 1)" />
                        </template>
                    </el-table-column>
                </el-table>
                <el-button type="primary" plain size="small" icon="Plus" @click="addBizRule">添加接口</el-button>
            </el-form>
            <template #footer>
                <el-button @click="open = false">取 消</el-button>
                <el-button type="primary" @click="submitForm">确 定</el-button>
            </template>
        </el-dialog>
    </div>
</template>

<script setup>
import { ref, reactive, getCurrentInstance } from 'vue'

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

const queryParams = reactive({ pageNum: 1, pageSize: 10, workbenchName: '' })

const form = ref({})
const rules = {
    workbenchName: [{ required: true, message: '请输入工作台名称', trigger: 'blur' }],
    mainModelId: [{ required: true, message: '请选择主模块', trigger: 'change' }],
    layoutStyle: [{ required: true, message: '请选择样式方案', trigger: 'change' }]
}

function getList() {
    loading.value = true
    proxy.$http.get('/lowcode/workbench/list', { params: queryParams }).then(res => {
        dataList.value = res.rows || []
        total.value = res.total || 0
    }).finally(() => { loading.value = false })
}

function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { proxy.$refs.queryRef.resetFields(); handleQuery() }
function handleSelectionChange(selection) { ids.value = selection.map(item => item.id); multiple.value = !selection.length }

function loadModels() {
    proxy.$http.get('/lowcode/workPortal/models').then(res => { modelList.value = res.data || [] })
}

function onMainModelChange(val) {
    if (val) {
        proxy.$http.get('/lowcode/workPortal/subModels', { params: { mainModelId: val } }).then(res => {
            subModelOptions.value = res.data || []
        })
    } else {
        subModelOptions.value = []
    }
}

function resetForm() {
    form.value = { workbenchName: '', mainModelId: null, subModelIdArr: [], layoutStyle: 'top_left', remark: '', bizRules: [] }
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
    proxy.$http.get('/lowcode/workbench/' + id).then(res => {
        const data = res.data
        data.subModelIdArr = data.subModelIds ? JSON.parse(data.subModelIds) : []
        if (!data.bizRules) data.bizRules = []
        form.value = data
        if (data.mainModelId) onMainModelChange(data.mainModelId)
        title.value = '修改通用工作台'
        open.value = true
    })
}

function addBizRule() {
    if (!form.value.bizRules) form.value.bizRules = []
    form.value.bizRules.push({ serviceCode: '', serviceName: '', orderNum: form.value.bizRules.length })
}

function submitForm() {
    proxy.$refs.formRef.validate(valid => {
        if (!valid) return
        const data = { ...form.value }
        data.subModelIds = JSON.stringify(data.subModelIdArr || [])
        delete data.subModelIdArr
        const method = data.id ? 'put' : 'post'
        proxy.$http({ url: '/lowcode/workbench', method, data }).then(() => {
            proxy.$modal.msgSuccess(data.id ? '修改成功' : '新增成功')
            open.value = false
            getList()
        })
    })
}

function handleDelete(row) {
    const delIds = row.id ? [row.id] : ids.value
    proxy.$modal.confirm('是否确认删除?').then(() => {
        return proxy.$http.delete('/lowcode/workbench/' + delIds.join(','))
    }).then(() => { getList(); proxy.$modal.msgSuccess('删除成功') })
}

function handleGenerate(row) {
    proxy.$modal.confirm('确认生成工作台页面？将自动生成页面、数据服务接口、编译并生成菜单。').then(() => {
        return proxy.$http.post('/lowcode/workbench/generate/' + row.id)
    }).then(res => {
        proxy.$modal.msgSuccess(res.msg || '生成成功')
        getList()
    })
}

getList()
</script>
