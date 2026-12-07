<template>
    <el-dialog :title="formTitle" v-model="visible" width="1000px" append-to-body @close="handleClose" destroy-on-close>
        <div v-loading="loading" style="min-height: 400px; padding-bottom: 20px;">
            <dynamic-renderer 
                v-if="path && !loading" 
                :path="path" 
                mode="view" 
                :id="recordId" 
            />
            <el-empty v-else-if="!loading" description="表单加载中..." />

            <!-- 审批意见输入区 -->
            <div v-if="!loading" style="margin-top: 20px; border-top: 1px solid #eee; padding-top: 20px;">
                <el-form label-width="80px">
                    <el-form-item label="审批意见">
                        <el-input
                            v-model="message"
                            type="textarea"
                            :rows="3"
                            placeholder="请输入审批意见 (选填)"
                            maxlength="200"
                            show-word-limit
                        />
                    </el-form-item>
                </el-form>
            </div>
        </div>
        <template #footer>
            <div class="dialog-footer">
                <el-button @click="handleClose">取 消</el-button>
                <el-button type="danger" @click="handleReject" :loading="submitLoading">驳 回</el-button>
                <el-button type="primary" @click="handleApprove" :loading="submitLoading">同 意</el-button>
            </div>
        </template>
    </el-dialog>
</template>

<script setup>
import { ref, onMounted, getCurrentInstance } from 'vue'
import { approveTask, rejectTask } from '@/api/lowCode/flow'
import { getModelTable } from '@/api/lowCode/model'

import { isMobile } from '@/utils/device'

const props = defineProps({
// ... (Note: props items same as before)
    modelValue: {
        type: String,
        default: ""
    },
    taskId: {
        type: String,
        default: ""
    },
    type: {
        type: String,
        default: "0"
    }
})

const emit = defineEmits(['update:modelValue', 'refresh'])
const { proxy } = getCurrentInstance()

const visible = ref(true)
const loading = ref(true)
const submitLoading = ref(false)

const modelId = ref(null)
const recordId = ref(null)
const path = ref(null)
const message = ref("")
const formTitle = ref("低代码表单办理")

const handleClose = () => {
    visible.value = false
    emit('refresh')
}

// 解析业务ID
const parseBusinessId = () => {
    if (props.modelValue && props.modelValue.includes(':')) {
        const parts = props.modelValue.split(':')
        modelId.value = parts[0]
        recordId.value = parts[1]
    }
}

// 加载表单配置和数据
const loadForm = async () => {
    loading.value = true
    parseBusinessId()

    try {
        if (!modelId.value || !recordId.value) {
            proxy.$modal.msgError('缺少模型ID或记录ID')
            loading.value = false
            return
        }

        const res = await getModelTable(modelId.value)
        if (res.code === 200 && res.data) {
            const tableName = res.data.tableName
            formTitle.value = res.data.tableComment || "自定义表单"
            path.value = (isMobile() ? '/mobile' : '') + `/dynamic/${tableName}/form`
        } else {
            proxy.$modal.msgError('获取模型信息失败')
        }
    } catch (error) {
        console.error(error)
        proxy.$modal.msgError('加载表单失败')
    } finally {
        loading.value = false
    }
}

const handleApprove = async () => {
    try {
        submitLoading.value = true
        const params = {
            taskId: props.taskId,
            modelId: modelId.value,
            recordId: recordId.value,
            message: message.value || "同意",
            data: {}
        }
        await approveTask(params)
        proxy.$modal.msgSuccess("办理成功")
        handleClose()
    } catch (err) {
        console.error(err)
        proxy.$modal.msgError("办理失败")
    } finally {
        submitLoading.value = false
    }
}

const handleReject = async () => {
    try {
        submitLoading.value = true
        const params = {
            taskId: props.taskId,
            modelId: modelId.value,
            recordId: recordId.value,
            message: message.value || "驳回",
            data: {}
        }
        await rejectTask(params)
        proxy.$modal.msgSuccess("驳回成功")
        handleClose()
    } catch (err) {
        console.error(err)
        proxy.$modal.msgError("驳回失败")
    } finally {
        submitLoading.value = false
    }
}

onMounted(() => {
    loadForm()
})
</script>
