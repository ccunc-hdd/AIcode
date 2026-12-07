<template>
  <van-popup :show="show" position="bottom" :style="{ height: '100%' }" teleport="body"
    @update:show="(v) => emit('update:show', v)">
    <div class="flow-approve-popup">
      <!-- 顶部导航 -->
      <div class="approve-header">
        <van-icon name="arrow-left" size="20" @click="handleClose" />
        <h3 class="approve-title">{{ formTitle }}</h3>
        <span class="header-placeholder"></span>
      </div>

      <!-- 表单内容 -->
      <div class="approve-body">
        <van-loading v-if="loading" class="approve-loading" size="24px" vertical>表单加载中...</van-loading>
        <template v-else>
          <dynamic-renderer v-if="path" :path="path" mode="view" :id="recordId" />
          <van-empty v-else :description="errorMsg || '无法加载表单'" />

          <div class="approve-message">
            <h4 class="message-label">审批意见</h4>
            <van-field v-model="message" type="textarea" rows="3" maxlength="200" show-word-limit
              placeholder="请输入审批意见（选填）" class="message-field" />
          </div>
        </template>
      </div>

      <!-- 底部操作 -->
      <div class="approve-footer">
        <van-button round block type="danger" class="footer-btn" :loading="submitLoading" @click="handleReject">
          驳回
        </van-button>
        <van-button round block type="primary" class="footer-btn" :loading="submitLoading" @click="handleApprove">
          同意
        </van-button>
      </div>
    </div>
  </van-popup>
</template>

<script setup>
import { ref, watch } from 'vue'
import { showSuccessToast, showFailToast, showToast } from 'vant'
import { approveTask, rejectTask } from '@/api/lowCode/flow'
import { getModelTable } from '@/api/lowCode/model'

const props = defineProps({
  show: {
    type: Boolean,
    default: false
  },
  /** 业务ID，格式：modelId:recordId */
  businessId: {
    type: String,
    default: ''
  },
  /** 任务ID */
  taskId: {
    type: [String, Number],
    default: ''
  }
})

const emit = defineEmits(['update:show', 'refresh'])

const loading = ref(true)
const submitLoading = ref(false)
const formTitle = ref('流程办理')
const errorMsg = ref('')
const modelId = ref(null)
const recordId = ref(null)
const path = ref(null)
const message = ref('')

/** 解析业务ID */
const parseBusinessId = () => {
  modelId.value = null
  recordId.value = null
  if (props.businessId && props.businessId.includes(':')) {
    const parts = props.businessId.split(':')
    modelId.value = parts[0]
    recordId.value = parts[1]
  }
}

/** 加载表单配置 */
const loadForm = async () => {
  loading.value = true
  path.value = null
  message.value = ''
  errorMsg.value = ''
  formTitle.value = '流程办理'
  parseBusinessId()

  if (!modelId.value || !recordId.value) {
    errorMsg.value = '缺少模型ID或记录ID'
    loading.value = false
    return
  }

  try {
    const res = await getModelTable(modelId.value)
    if (res.code === 200 && res.data) {
      const tableName = res.data.tableName
      formTitle.value = res.data.tableComment || '自定义表单'
      path.value = `/mobile/dynamic/${tableName}/form`
    } else {
      errorMsg.value = '获取模型信息失败'
    }
  } catch (e) {
    errorMsg.value = '加载表单失败'
  } finally {
    loading.value = false
  }
}

const handleClose = () => {
  emit('update:show', false)
}

const submit = async (type) => {
  if (!props.taskId) {
    showToast('缺少任务ID，无法办理')
    return
  }
  submitLoading.value = true
  const params = {
    taskId: props.taskId,
    modelId: modelId.value,
    recordId: recordId.value,
    message: message.value || (type === 'approve' ? '同意' : '驳回'),
    data: {}
  }
  try {
    if (type === 'approve') {
      await approveTask(params)
      showSuccessToast('办理成功')
    } else {
      await rejectTask(params)
      showSuccessToast('驳回成功')
    }
    handleClose()
    emit('refresh')
  } catch (e) {
    showFailToast(type === 'approve' ? '办理失败' : '驳回失败')
  } finally {
    submitLoading.value = false
  }
}

const handleApprove = () => submit('approve')
const handleReject = () => submit('reject')

watch(() => props.show, (val) => {
  if (val) {
    loadForm()
  }
})
</script>

<style lang="scss" scoped>
.flow-approve-popup {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: #F8FAFC;
}

.approve-header {
  display: flex;
  align-items: center;
  height: 52px;
  padding: 0 16px;
  padding-top: env(safe-area-inset-top);
  background: linear-gradient(180deg, #0F172A 0%, #1E293B 100%);
  color: #fff;
  flex-shrink: 0;

  .approve-title {
    flex: 1;
    margin: 0;
    text-align: center;
    font-size: 17px;
    font-weight: 700;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .header-placeholder {
    width: 20px;
  }
}

.approve-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px;

  .approve-loading {
    display: flex;
    justify-content: center;
    padding-top: 120px;
  }

  .approve-message {
    margin-top: 12px;
    background: #fff;
    border-radius: 16px;
    overflow: hidden;

    .message-label {
      margin: 0;
      padding: 12px 16px 4px;
      font-size: 14px;
      font-weight: 700;
      color: #0F172A;
    }

    .message-field {
      --van-field-input-textarea-line-height: 1.6;
    }
  }
}

.approve-footer {
  display: flex;
  gap: 12px;
  padding: 12px 16px;
  padding-bottom: calc(12px + env(safe-area-inset-bottom));
  background: #fff;
  box-shadow: 0 -4px 16px rgba(0, 0, 0, 0.04);
  flex-shrink: 0;
}
</style>
