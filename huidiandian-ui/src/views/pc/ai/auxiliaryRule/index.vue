<template>
    <div class="app-container">
        <el-form ref="form" :model="form" :rules="rules" label-width="120px">
            <el-card shadow="hover" border-0>
                <template #header>
                    <div class="card-header">
                        <span class="title">辅助规则配置</span>
                        <div class="header-ops">
                            <el-button v-if="!isEdit" type="primary" plain icon="Edit"
                                @click="handleEdit">编辑</el-button>
                            <template v-else>
                                <el-button type="success" icon="Check" @click="submitForm">保存</el-button>
                                <el-button icon="Close" @click="cancel">取消</el-button>
                            </template>
                        </div>
                    </div>
                </template>

                <el-row :gutter="20">
                    <el-col :span="24">
                        <el-form-item label="关联数据服务" prop="dataServiceId">
                            <el-select v-model="form.dataServiceId" placeholder="请选择关联的数据服务" clearable
                                :disabled="!isEdit" style="width: 100%">
                                <el-option v-for="item in dataServiceOptions" :key="item.id"
                                    :label="item.name + ' (' + item.code + ')'" :value="item.id" />
                            </el-select>
                        </el-form-item>
                    </el-col>
                    <el-col :span="24">
                        <el-form-item label="规则内容" prop="ruleContent">
                            <div v-if="!isEdit" class="view-content" v-html="form.ruleContent || '暂无内容'"></div>
                            <editor v-else v-model="form.ruleContent" :min-height="400" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="24">
                        <el-form-item label="备注" prop="remark">
                            <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" :disabled="!isEdit"
                                :rows="3" />
                        </el-form-item>
                    </el-col>
                </el-row>
            </el-card>
        </el-form>
    </div>
</template>

<script setup name="AiAuxiliaryRule">
import { getAuxiliaryRuleDetail, updateAuxiliaryRule, listDataService } from "@/api/ai/auxiliaryRule";
import { getCurrentInstance, onMounted, reactive, ref } from "vue";

const { proxy } = getCurrentInstance();

const form = ref({
    id: 1,
    ruleContent: "",
    dataServiceId: null,
    remark: ""
});

const isEdit = ref(false);
const dataServiceOptions = ref([]);

const rules = reactive({
    ruleContent: [{ required: true, message: "规则内容不能为空", trigger: "blur" }]
});

/** 查询详情 */
function getDetail() {
    getAuxiliaryRuleDetail().then(response => {
        form.value = response.data;
    });
}

/** 查询数据服务列表 */
function getDataServiceList() {
    listDataService({ pageSize: 100 }).then(response => {
        dataServiceOptions.value = response.rows;
    });
}

/** 编辑按钮操作 */
function handleEdit() {
    isEdit.value = true;
}

/** 取消按钮 */
function cancel() {
    isEdit.value = false;
    getDetail();
}

/** 提交按钮 */
function submitForm() {
    proxy.$refs["form"].validate(valid => {
        if (valid) {
            updateAuxiliaryRule(form.value).then(response => {
                proxy.$modal.msgSuccess("保存成功");
                isEdit.value = false;
                getDetail();
            });
        }
    });
}

onMounted(() => {
    getDetail();
    getDataServiceList();
});
</script>

<style scoped lang="scss">
.app-container {
    padding: 20px;
    background-color: #f8fafc;
    min-height: calc(100vh - 84px);
}

.card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .title {
        font-size: 18px;
        font-weight: 600;
        color: #1e293b;
        position: relative;
        padding-left: 12px;

        &::before {
            content: "";
            position: absolute;
            left: 0;
            top: 50%;
            transform: translateY(-50%);
            width: 4px;
            height: 18px;
            background: #3b82f6;
            border-radius: 2px;
        }
    }
}

.view-content {
    padding: 12px;
    border: 1px solid #e2e8f0;
    border-radius: 4px;
    background-color: #ffffff;
    min-height: 200px;
    line-height: 1.6;
    color: #334155;
    width: 100%;
}

:deep(.el-card) {
    border-radius: 12px;
    box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1), 0 2px 4px -1px rgba(0, 0, 0, 0.06);
}

:deep(.el-form-item__label) {
    font-weight: 500;
    color: #475569;
}
</style>
