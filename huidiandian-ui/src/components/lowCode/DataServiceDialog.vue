<template>
    <el-dialog :title="title" v-model="visible" width="800px" append-to-body @open="onOpen">
        <el-form ref="dataServiceRef" :model="form" :rules="rules" label-width="120px">
            <el-row>
                <el-col :span="12">
                    <el-form-item label="服务名称" prop="name">
                        <el-input v-model="form.name" :readonly="readonly" placeholder="请输入接口服务名称" />
                    </el-form-item>
                </el-col>
                <el-col :span="12">
                    <el-form-item label="服务编码" prop="code">
                        <el-input v-model="form.code" :readonly="readonly" placeholder="建议使用全英文，如 getUserList" />
                    </el-form-item>
                </el-col>
            </el-row>

            <el-row>
                <el-col :span="12">
                    <el-form-item label="服务类型" prop="type">
                        <el-radio-group v-model="form.type" :disabled="readonly">
                            <el-radio value="1">基于模型配置</el-radio>
                            <el-radio value="2">自定义SQL查询</el-radio>
                        </el-radio-group>
                    </el-form-item>
                </el-col>
                <el-col :span="12">
                    <el-form-item label="状态" prop="status">
                        <el-radio-group v-model="form.status" :disabled="readonly">
                            <el-radio value="0">正常</el-radio>
                            <el-radio value="1">停用</el-radio>
                        </el-radio-group>
                    </el-form-item>
                </el-col>
            </el-row>

            <div v-if="form.type === '1'">
                <el-row>
                    <el-col :span="24">
                        <el-form-item label="关联模型" prop="modelId">
                            <el-input v-model="form.modelName" placeholder="请选择低代码模型" readonly>
                                <template #append v-if="!readonly">
                                    <el-button icon="Search" @click="handleOpenModelSelect('modelId')">选择</el-button>
                                </template>
                            </el-input>
                        </el-form-item>
                    </el-col>
                </el-row>
            </div>

            <div v-if="form.type === '2'">
                <el-row>
                    <el-col :span="24">
                        <el-form-item label="辅助模型" prop="helperModelId" v-if="!readonly">
                            <el-input v-model="helperModelName" placeholder="请选择低代码模型以快速提取字段" readonly>
                                <template #append>
                                    <el-button icon="Search" @click="handleOpenModelSelect('helperModelId')">选择</el-button>
                                </template>
                            </el-input>
                        </el-form-item>
                    </el-col>
                </el-row>
                <el-row v-if="columnList && columnList.length > 0 && !readonly">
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
                            <el-input type="textarea" :rows="6" v-model="form.customSql" :readonly="readonly"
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
                                <el-switch v-model="form.isCache" :disabled="readonly" active-value="1" inactive-value="0"
                                    active-text="开启" inactive-text="关闭" />
                            </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="form.isCache === '1'">
                            <el-form-item label="缓存时长(秒)" prop="cacheTime"
                                :rules="[{ required: true, message: '请输入缓存时长', trigger: 'blur' }]">
                                <el-input-number v-model="form.cacheTime" :disabled="readonly" :min="1" :step="10" />
                            </el-form-item>
                        </el-col>
                    </el-row>

                    <el-row>
                        <el-col :span="12">
                            <el-form-item label="接口限流" prop="isLimit">
                                <el-switch v-model="form.isLimit" :disabled="readonly" active-value="1" inactive-value="0"
                                    active-text="开启" inactive-text="关闭" />
                            </el-form-item>
                        </el-col>
                        <el-col :span="12" v-if="form.isLimit === '1'">
                            <el-form-item label="限流配置" prop="limitCount"
                                :rules="[{ required: true, message: '请输入限流次数', trigger: 'blur' }]">
                                <div style="display: flex; align-items: center; gap: 8px;">
                                    <el-input-number v-model="form.limitCount" :disabled="readonly" :min="1"
                                        placeholder="次数" style="width: 100px" />
                                    <span>次 /</span>
                                    <el-input-number v-model="form.limitTime" :disabled="readonly" :min="1"
                                        placeholder="秒数" style="width: 100px" />
                                    <span>秒</span>
                                </div>
                            </el-form-item>
                        </el-col>
                    </el-row>

                    <el-form-item label="备注留言" prop="remark">
                        <el-input v-model="form.remark" :readonly="readonly" type="textarea" placeholder="请输入内容" />
                    </el-form-item>
                </el-col>
            </el-row>
        </el-form>
        <template #footer>
            <div class="dialog-footer">
                <el-button v-if="!readonly" type="primary" @click="submitForm">确 定</el-button>
                <el-button @click="visible = false">取 消</el-button>
            </div>
        </template>

        <!-- 模型选择对话框 -->
        <el-dialog title="选择关联模型" v-model="modelSelectOpen" width="800px" append-to-body>
            <el-form :model="modelQueryParams" @submit.prevent>
                <el-row :gutter="20">
                    <el-col :span="9">
                        <el-form-item label="表名称">
                            <el-input v-model="modelQueryParams.tableName" placeholder="请输入表名称" clearable
                                @keyup.enter="handleModelQuery" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="9">
                        <el-form-item label="表描述">
                            <el-input v-model="modelQueryParams.tableComment" placeholder="请输入表描述" clearable
                                @keyup.enter="handleModelQuery" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="6">
                        <el-button type="primary" icon="Search" @click="handleModelQuery">搜索</el-button>
                        <el-button icon="Refresh" @click="resetModelQuery">重置</el-button>
                    </el-col>
                </el-row>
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
            <div style="margin-top: 15px; display: flex; justify-content: flex-end;">
                <el-pagination v-show="modelTotal > 0" :total="modelTotal"
                    v-model:current-page="modelQueryParams.pageNum" v-model:page-size="modelQueryParams.pageSize"
                    layout="total, prev, pager, next" @current-change="getModelList" />
            </div>
            <template #footer>
                <div class="dialog-footer">
                    <el-button type="primary" @click="confirmModelSelect">确 定</el-button>
                    <el-button @click="modelSelectOpen = false">取 消</el-button>
                </div>
            </template>
        </el-dialog>
    </el-dialog>
</template>

<script setup>
import { ref, reactive, watch, computed, getCurrentInstance } from 'vue';
import { getDataService, addDataService, updateDataService } from "@/api/lowCode/dataService";
import { listModelTable, listModelColumn } from "@/api/lowCode/model";

const props = defineProps({
    modelValue: Boolean,
    title: {
        type: String,
        default: '数据服务配置'
    },
    data: {
        type: Object,
        default: () => ({})
    },
    readonly: {
        type: Boolean,
        default: false
    }
});

const emit = defineEmits(['update:modelValue', 'success']);
const { proxy } = getCurrentInstance();

const visible = computed({
    get: () => props.modelValue,
    set: (val) => emit('update:modelValue', val)
});

const form = ref({
    id: undefined,
    name: undefined,
    code: undefined,
    type: "2",
    modelId: undefined,
    modelName: undefined,
    configJson: undefined,
    customSql: undefined,
    status: "0",
    isCache: "0",
    cacheTime: 60,
    isLimit: "0",
    limitCount: 100,
    limitTime: 60,
    remark: undefined
});

const rules = {
    name: [{ required: true, message: "接口服务名称不能为空", trigger: "blur" }],
    code: [{ required: true, message: "服务编码不能为空", trigger: "blur" }],
    type: [{ required: true, message: "服务类型不能为空", trigger: "change" }],
    modelId: [{ required: true, message: "关联模型ID不能为空", trigger: "blur" }],
    customSql: [{ required: true, message: "自定义SQL不能为空", trigger: "blur" }]
};

const columnList = ref([]);
const helperModelName = ref(null);
const currentSelectField = ref('modelId');

// 模型选择相关
const modelSelectOpen = ref(false);
const modelLoading = ref(false);
const modelList = ref([]);
const modelTotal = ref(0);
const selectedModelId = ref(null);
const selectedModelName = ref(null);
const modelQueryParams = reactive({
    pageNum: 1,
    pageSize: 10,
    tableName: undefined,
    tableComment: undefined
});

function onOpen() {
    if (props.data && (props.data.id || props.data.code)) {
        form.value = { ...props.data };
        // 如果没有完整数据，可以异步加载
        if (form.value.id && !form.value.customSql && form.value.type === '2') {
             loadDetail(form.value.id);
        }
    } else {
        reset();
    }
}

function loadDetail(id) {
    getDataService(id).then(res => {
        form.value = res.data;
    });
}

function reset() {
    form.value = {
        id: undefined,
        name: undefined,
        code: undefined,
        type: "2",
        modelId: undefined,
        modelName: undefined,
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
    helperModelName.value = null;
    if (proxy.$refs.dataServiceRef) {
        proxy.$refs.dataServiceRef.resetFields();
    }
}

/** 打开模型选择 */
function handleOpenModelSelect(field) {
    currentSelectField.value = field;
    selectedModelId.value = field === 'modelId' ? form.value.modelId : null;
    modelSelectOpen.value = true;
    getModelList();
}

/** 获取模型列表 */
function getModelList() {
    modelLoading.value = true;
    listModelTable(modelQueryParams).then(res => {
        modelList.value = res.data.records || res.rows;
        modelTotal.value = Number(res.data.total || res.total) || 0;
        modelLoading.value = false;
    });
}

function handleModelQuery() {
    modelQueryParams.pageNum = 1;
    getModelList();
}

function resetModelQuery() {
    modelQueryParams.tableName = undefined;
    modelQueryParams.tableComment = undefined;
    handleModelQuery();
}

function handleModelSelect(row) {
    selectedModelId.value = row.id;
    selectedModelName.value = row.tableName; // 注意这里是 tableName
}

function confirmModelSelect() {
    if (!selectedModelId.value) {
        proxy.$modal.msgWarning("请选择一个模型");
        return;
    }
    if (currentSelectField.value === 'modelId') {
        form.value.modelId = selectedModelId.value;
        form.value.modelName = selectedModelName.value;
    } else if (currentSelectField.value === 'helperModelId') {
        helperModelName.value = selectedModelName.value;
        loadColumns(selectedModelId.value);
    }
    modelSelectOpen.value = false;
}

function loadColumns(modelId) {
    columnList.value = [];
    listModelColumn({ tableId: modelId, pageNum: 1, pageSize: 1000 }).then(res => {
        columnList.value = res.data?.records || res.rows;
    });
}

function insertColumn(columnName) {
    if (!form.value.customSql) {
        form.value.customSql = columnName;
    } else {
        form.value.customSql += " " + columnName;
    }
}

function submitForm() {
    proxy.$refs.dataServiceRef.validate(valid => {
        if (valid) {
            const action = form.value.id ? updateDataService : addDataService;
            action(form.value).then(res => {
                proxy.$modal.msgSuccess(form.value.id ? "修改成功" : "新增成功");
                visible.value = false;
                emit('success', form.value);
            });
        }
    });
}
</script>
