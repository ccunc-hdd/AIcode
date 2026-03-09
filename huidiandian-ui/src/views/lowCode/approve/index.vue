<template>
    <el-dialog title="低代码表单办理" v-model="visible" width="1000px" append-to-body @close="handleClose">
        <div v-loading="loading" style="min-height: 400px; padding-bottom: 20px;">
            <AmisRenderer ref="amisRef" v-if="schema" :schema="schema" type="preview" />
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
import AmisRenderer from '@/components/lowCode/AmisRenderer.vue'
import { getFormData, approveTask, rejectTask } from '@/api/lowCode/flow'
import { getPageByPath } from '@/api/lowCode/page'

const props = defineProps({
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
const schema = ref(null)
const amisRef = ref(null)

const modelId = ref(null)
const recordId = ref(null)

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

        // 1. 获取表单 Schema 
        const pagePath = `/${modelId.value}__edit`
        const pageRes = await getPageByPath(pagePath)

        // 2. 获取业务数据
        const dataRes = await getFormData({ modelId: modelId.value, recordId: recordId.value })

        if (pageRes.code === 200 && pageRes.data && pageRes.data.schema) {
            const originSchema = JSON.parse(pageRes.data.schema)
            const businessData = dataRes.data || {}

            // 3. 隐藏默认的提交按钮，因为我们外层用了 Vue 的提交按钮
            if (originSchema.body) {
                let formBlock = Array.isArray(originSchema.body) ? originSchema.body.find(item => item.type === 'form') : (originSchema.body.type === 'form' ? originSchema.body : null);
                if (formBlock) {
                    formBlock.data = Object.assign({}, formBlock.data || {}, businessData);
                    // 将底部的 action 置空
                    formBlock.actions = [];
                }
            }

            schema.value = originSchema;
        } else {
            proxy.$modal.msgError('未找到相关表单页面配置')
        }
    } catch (error) {
        console.error(error)
        proxy.$modal.msgError('加载表单失败')
    } finally {
        loading.value = false
    }
}

const getAmisData = () => {
    if (amisRef.value && typeof amisRef.value.getComponent === 'function') {
        const component = amisRef.value.getComponent()
        if (component && typeof component.getValues === 'function') {
            return component.getValues()
        }
    }
    return {}
}

const handleApprove = async () => {
    try {
        submitLoading.value = true
        const data = getAmisData()
        const params = {
            taskId: props.taskId,
            modelId: modelId.value,
            recordId: recordId.value,
            message: "同意",
            data: data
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
        const data = getAmisData()
        const params = {
            taskId: props.taskId,
            modelId: modelId.value,
            recordId: recordId.value,
            message: "驳回",
            data: data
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
