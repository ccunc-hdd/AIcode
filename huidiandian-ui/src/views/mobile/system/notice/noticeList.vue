<template>
  <div class="message-page">
    <mobile-page-header title="消息中心">
      <template #right>
        <van-icon name="edit" size="18" @click="openCompose" />
      </template>
    </mobile-page-header>

    <div class="page-body">
      <van-search v-model="searchSubject" placeholder="搜索消息主题" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <!-- 快速筛选 -->
      <div class="filter-chips">
        <span v-for="f in filters" :key="f.value" class="chip" :class="{ active: currentFilter === f.value }"
          @click="setFilter(f.value)">{{ f.label }}</span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="msg-list">
          <div v-for="msg in messages" :key="msg.id" class="msg-card" :class="{ unread: !msg.isRead }"
            @click="openDetail(msg)">
            <div class="msg-icon-wrap">
              <van-icon :name="getTypeIcon(msg.messageType)" />
            </div>
            <div class="msg-body">
              <div class="msg-head">
                <span class="msg-sender">{{ msg.senderName || '系统' }}</span>
                <span class="msg-time">{{ formatTime(msg.createTime) }}</span>
              </div>
              <div class="msg-subject">
                <span v-if="!msg.isRead" class="unread-dot"></span>{{ msg.subject || '(无主题)' }}
              </div>
              <div class="msg-summary">{{ msg.summary }}</div>
              <div class="msg-footer">
                <div class="msg-tags">
                  <span v-if="msg.priority && msg.priority !== 'normal'" class="priority-tag" :class="'p-' + msg.priority">
                    {{ getPriorityText(msg.priority) }}
                  </span>
                  <van-icon v-if="msg.hasAttachment === true || msg.hasAttachment === '1'" name="description"
                    class="attach-icon" />
                </div>
                <div class="msg-footer-actions">
                  <van-icon name="star" class="star-icon"
                    :color="msg.isStarred ? '#F59E0B' : '#E2E8F0'" @click.stop="handleStar(msg)" />
                  <van-button v-if="isWorkflowMessage(msg)" size="mini" type="primary" class="handle-btn"
                    @click.stop="handleFlowTask(msg)">办理</van-button>
                </div>
              </div>
            </div>
          </div>
          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && messages.length === 0" description="暂无消息" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 消息详情 -->
    <van-popup v-model:show="detailVisible" position="bottom" round :style="{ height: '85%' }">
      <div class="detail-panel">
        <div class="detail-header">
          <h3 class="detail-title">{{ detailData.subject || '(无主题)' }}</h3>
          <van-icon name="cross" size="18" @click="detailVisible = false" />
        </div>
        <div class="detail-meta">
          <span v-if="detailData.priority && detailData.priority !== 'normal'" class="priority-tag"
            :class="'p-' + detailData.priority">{{ getPriorityText(detailData.priority) }}</span>
          <span class="meta-item"><van-icon name="user-o" /> {{ detailData.senderName || '系统' }}</span>
          <span class="meta-item"><van-icon name="clock-o" /> {{ detailData.createTime }}</span>
        </div>

        <div class="detail-content">
          <div v-if="detailAttachments.length > 0" class="detail-attachments">
            <div v-for="att in detailAttachments" :key="att.id" class="attach-row" @click="downloadAtt(att)">
              <van-icon name="description" />
              <span class="attach-name">{{ att.fileName }}</span>
              <van-icon name="down" />
            </div>
          </div>
          <p class="detail-text">{{ detailData.content || '暂无内容' }}</p>
        </div>

        <div class="detail-action-bar">
          <van-button v-if="isWorkflowMessage(detailData)" size="small" type="primary" round
            @click="handleFlowTask(detailData)">办理</van-button>
          <van-button size="small" plain round @click="handleDeleteMessage(detailData)">删除</van-button>
        </div>

        <div class="reply-box">
          <van-field v-model="replyContent" type="textarea" rows="2" maxlength="500" placeholder="输入回复内容..."
            class="reply-field" />
          <van-button size="small" type="primary" round :loading="replyLoading" @click="sendReply">回复</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 撰写新消息 -->
    <van-popup v-model:show="composeVisible" position="bottom" :style="{ height: '100%' }">
      <div class="compose-panel">
        <div class="compose-header">
          <van-icon name="arrow-left" size="20" @click="composeVisible = false" />
          <h3 class="compose-title">撰写新消息</h3>
          <span class="compose-send" :class="{ disabled: sending }" @click="handleSendMessage">发送</span>
        </div>
        <div class="compose-body">
          <van-cell title="收件人" is-link :value="recipientText" value-class="compose-cell-value"
            @click="recipientVisible = true" />
          <van-cell title="消息模板" is-link value="选择模板" @click="openTemplates" />
          <van-field v-model="compose.subject" label="主题" placeholder="请输入消息主题" />
          <van-field label="类型" class="radio-field">
            <template #input>
              <van-radio-group v-model="compose.type" direction="horizontal" class="radio-group">
                <van-radio name="work">工作</van-radio>
                <van-radio name="personal">个人</van-radio>
                <van-radio name="system">系统</van-radio>
              </van-radio-group>
            </template>
          </van-field>
          <van-field label="优先级" class="radio-field">
            <template #input>
              <van-radio-group v-model="compose.priority" direction="horizontal" class="radio-group">
                <van-radio name="normal">普通</van-radio>
                <van-radio name="important">重要</van-radio>
                <van-radio name="urgent">紧急</van-radio>
              </van-radio-group>
            </template>
          </van-field>
          <van-field v-model="compose.content" type="textarea" rows="8" label="内容" placeholder="请输入消息内容"
            class="content-field" />
        </div>
      </div>
    </van-popup>

    <!-- 模板选择 -->
    <van-popup v-model:show="templateVisible" position="bottom" round :style="{ height: '65%' }">
      <div class="template-panel">
        <div class="template-header">
          <h3>选择消息模板</h3>
          <van-icon name="cross" size="18" @click="templateVisible = false" />
        </div>
        <div class="template-list">
          <van-loading v-if="templateLoading" class="list-loading" size="20px">加载中...</van-loading>
          <template v-else>
            <div v-for="tpl in templateList" :key="tpl.id" class="template-card" @click="applyTemplate(tpl)">
              <div class="template-head">
                <span class="template-name">{{ tpl.configName }}</span>
                <span class="priority-tag" :class="'p-' + tpl.priority">{{ getPriorityText(tpl.priority) }}</span>
              </div>
              <div v-if="tpl.configValue" class="template-subject">主题：{{ tpl.configValue }}</div>
              <div class="template-content">{{ tpl.templateContent || '无内容' }}</div>
            </div>
            <van-empty v-if="templateList.length === 0" description="暂无可用模板" />
          </template>
        </div>
      </div>
    </van-popup>

    <!-- 收件人选择 -->
    <user-select-popup v-model:show="recipientVisible" title="选择收件人" mode="recipient"
      :selected-ids="compose.recipients.map(r => r.id)" @confirm="handleRecipientsConfirm" />

    <!-- 工作流办理 -->
    <flow-approve-popup v-model:show="approveVisible" :business-id="approveBusinessId" :task-id="approveTaskId"
      @refresh="getMessages(true)" />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { showSuccessToast, showFailToast, showToast, showConfirmDialog } from 'vant'
import {
  listInbox, getMessage, markAsRead, starMessage, deleteMessage,
  replyMessage, sendMessage, downloadAttachment, listTemplates
} from '@/api/system/message'
import { batchTaskStatus } from '@/api/lowCode/flow'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'
import UserSelectPopup from '@/views/mobile/components/UserSelectPopup.vue'
import FlowApprovePopup from '@/views/mobile/components/FlowApprovePopup.vue'

const filters = [
  { label: '全部', value: '' },
  { label: '未读', value: 'unread' },
  { label: '已读', value: 'read' },
  { label: '星标', value: 'starred' },
  { label: '今日', value: 'today' },
  { label: '带附件', value: 'attachment' },
  { label: '需回复', value: 'reply' },
  { label: '高优先级', value: 'urgent' }
]

const loading = ref(true)
const refreshing = ref(false)
const messages = ref([])
const total = ref(0)
const pageSize = 15
const pageNum = ref(1)
const currentFilter = ref('')
const searchSubject = ref('')
const taskPendingMap = ref({})

// 详情
const detailVisible = ref(false)
const detailData = ref({})
const replyContent = ref('')
const replyLoading = ref(false)

// 撰写
const composeVisible = ref(false)
const recipientVisible = ref(false)
const templateVisible = ref(false)
const templateLoading = ref(false)
const templateList = ref([])
const sending = ref(false)
const compose = reactive({
  recipients: [],
  subject: '',
  content: '',
  priority: 'normal',
  type: 'work'
})

// 办理
const approveVisible = ref(false)
const approveBusinessId = ref('')
const approveTaskId = ref('')

const hasMore = computed(() => messages.value.length < total.value)

const recipientText = computed(() => {
  if (compose.recipients.length === 0) return '请选择收件人'
  return compose.recipients.map(r => r.name).join('、')
})

const detailAttachments = computed(() => {
  const data = detailData.value
  return data.attachments || (data.params && data.params.attachments) || []
})

/** 查询收件箱消息 */
function getMessages(reset = false) {
  if (reset) {
    pageNum.value = 1
  }
  loading.value = true
  const params = {
    pageNum: pageNum.value,
    pageSize
  }
  if (currentFilter.value) params.filter = currentFilter.value
  if (searchSubject.value) params.subject = searchSubject.value
  listInbox(params).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    messages.value = reset ? rows : [...messages.value, ...rows]
    refreshWorkflowStatus(messages.value)
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

function handleQuery() {
  getMessages(true)
}

function setFilter(value) {
  currentFilter.value = value
  getMessages(true)
}

function loadMore() {
  pageNum.value++
  getMessages()
}

function onRefresh() {
  refreshing.value = true
  getMessages(true)
}

/** 批量查询工作流任务待办状态 */
function refreshWorkflowStatus(list) {
  const taskIds = []
  list.forEach(msg => {
    if (msg.bizType !== 'workflow' || !msg.bizData) return
    try {
      const bizData = typeof msg.bizData === 'string' ? JSON.parse(msg.bizData) : msg.bizData
      if (bizData.taskId) taskIds.push(bizData.taskId)
    } catch (e) {}
  })
  if (taskIds.length === 0) return
  const uniqueIds = [...new Set(taskIds)]
  batchTaskStatus(uniqueIds).then(res => {
    const map = res.data || res || {}
    taskPendingMap.value = { ...taskPendingMap.value, ...map }
  }).catch(() => {})
}

/** 是否为待办中的工作流消息 */
function isWorkflowMessage(msg) {
  if (!msg || msg.bizType !== 'workflow') return false
  let taskId = null
  if (msg.bizData) {
    try {
      const bizData = typeof msg.bizData === 'string' ? JSON.parse(msg.bizData) : msg.bizData
      taskId = bizData.taskId
    } catch (e) {}
  }
  if (!taskId) return false
  return taskPendingMap.value[taskId] === true
}

/** 办理工作流任务 */
function handleFlowTask(msg) {
  let bizData = {}
  if (msg.bizData) {
    try {
      bizData = typeof msg.bizData === 'string' ? JSON.parse(msg.bizData) : msg.bizData
    } catch (e) {}
  }
  const taskId = bizData.taskId
  const businessId = bizData.businessId
  if (!taskId) {
    showToast('未找到关联的任务ID')
    return
  }
  if (businessId && businessId.includes(':')) {
    approveTaskId.value = String(taskId)
    approveBusinessId.value = businessId
    detailVisible.value = false
    approveVisible.value = true
  } else {
    showToast('该类型流程表单请在电脑端办理')
  }
}

/** 打开详情 */
function openDetail(msg) {
  if (!msg.isRead) {
    markAsRead([msg.id]).then(() => {
      msg.isRead = true
    }).catch(() => {})
  }
  getMessage(msg.id).then(res => {
    detailData.value = { ...msg, ...(res.data || {}) }
    detailVisible.value = true
  }).catch(() => {
    detailData.value = { ...msg }
    detailVisible.value = true
  })
}

/** 星标 */
function handleStar(msg) {
  starMessage(msg.id, !msg.isStarred).then(() => {
    msg.isStarred = !msg.isStarred
  }).catch(() => {})
}

/** 删除（移至垃圾箱） */
function handleDeleteMessage(msg) {
  showConfirmDialog({
    title: '删除确认',
    message: '确定删除该消息吗？删除后将移至垃圾箱。'
  }).then(() => {
    return deleteMessage([msg.id])
  }).then(() => {
    showSuccessToast('已移至垃圾箱')
    detailVisible.value = false
    getMessages(true)
  }).catch(() => {})
}

/** 发送回复 */
function sendReply() {
  if (!replyContent.value.trim()) {
    showToast('请输入回复内容')
    return
  }
  const origin = detailData.value || {}
  if (!origin.senderId) {
    showToast('无法确定回复对象，请在电脑端处理')
    return
  }
  replyLoading.value = true
  replyMessage({
    recipients: [{
      recipientId: origin.senderId,
      recipientName: origin.senderName || '',
      recipientType: 'user'
    }],
    subject: ('回复：' + (origin.subject || '')).slice(0, 200),
    content: replyContent.value,
    messageType: origin.messageType || 'work',
    priority: 'normal'
  }).then(() => {
    showSuccessToast('回复成功')
    replyContent.value = ''
  }).catch(() => {
    showFailToast('回复失败')
  }).finally(() => {
    replyLoading.value = false
  })
}

/** 下载附件 */
function downloadAtt(att) {
  if (!att.id) {
    showToast('附件信息不完整')
    return
  }
  downloadAttachment(att.id).then(response => {
    const blob = new Blob([response])
    const link = document.createElement('a')
    link.href = URL.createObjectURL(blob)
    link.download = att.fileName || 'attachment'
    link.click()
    URL.revokeObjectURL(link.href)
  }).catch(() => {
    showFailToast('下载失败')
  })
}

/** 打开撰写 */
function openCompose() {
  compose.recipients = []
  compose.subject = ''
  compose.content = ''
  compose.priority = 'normal'
  compose.type = 'work'
  composeVisible.value = true
}

/** 收件人选择完成 */
function handleRecipientsConfirm(users) {
  compose.recipients = users.map(u => ({ id: u.id, name: u.name, type: 'user' }))
}

/** 模板选择 */
function openTemplates() {
  templateVisible.value = true
  templateLoading.value = true
  listTemplates().then(res => {
    let data = []
    if (res.code === 200 || !res.code) {
      if (res.rows && Array.isArray(res.rows)) {
        data = res.rows
      } else if (res.data) {
        data = Array.isArray(res.data) ? res.data : (res.data.rows || [])
      } else if (Array.isArray(res)) {
        data = res
      }
    }
    templateList.value = data.map(tpl => ({
      id: tpl.id,
      configName: tpl.configName || tpl.name || '未命名模板',
      configValue: tpl.configValue || tpl.subject || '',
      templateContent: tpl.templateContent || tpl.content || '',
      priority: tpl.priority || 'normal',
      messageType: tpl.messageType || tpl.configType || 'work'
    }))
  }).catch(() => {
    templateList.value = []
  }).finally(() => {
    templateLoading.value = false
  })
}

function applyTemplate(tpl) {
  if (tpl.configValue) compose.subject = tpl.configValue
  if (tpl.templateContent) compose.content = tpl.templateContent
  if (tpl.priority) compose.priority = tpl.priority
  if (tpl.messageType) compose.type = tpl.messageType
  templateVisible.value = false
  showSuccessToast('已应用模板')
}

/** 发送消息 */
function handleSendMessage() {
  if (sending.value) return
  if (compose.recipients.length === 0) {
    showToast('请选择收件人')
    return
  }
  if (!compose.subject) {
    showToast('请输入消息主题')
    return
  }
  if (!compose.content) {
    showToast('请输入消息内容')
    return
  }
  sending.value = true
  sendMessage({
    recipients: compose.recipients.map(r => ({
      recipientId: r.id,
      recipientName: r.name,
      recipientType: r.type || 'user'
    })),
    attachments: [],
    subject: compose.subject,
    content: compose.content,
    priority: compose.priority,
    messageType: compose.type
  }).then(() => {
    showSuccessToast('消息发送成功')
    composeVisible.value = false
    getMessages(true)
  }).catch(() => {
    showFailToast('发送失败')
  }).finally(() => {
    sending.value = false
  })
}

const typeIconMap = {
  system: 'setting-o',
  work: 'records-o',
  personal: 'friends-o',
  cooperation: 'friends-o',
  approval: 'passed'
}

function getTypeIcon(type) {
  return typeIconMap[type] || 'bell'
}

function getPriorityText(priority) {
  const map = { normal: '普通', important: '重要', urgent: '紧急' }
  return map[priority] || '普通'
}

function formatTime(time) {
  if (!time) return ''
  return time.substring(5, 16)
}

onMounted(() => {
  getMessages(true)
})
</script>

<style lang="scss" scoped>
.message-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
}

.page-body {
  padding: 12px;
}

.filter-chips {
  display: flex;
  flex-wrap: nowrap;
  overflow-x: auto;
  gap: 8px;
  padding: 4px 0 12px;
  -webkit-overflow-scrolling: touch;

  .chip {
    flex-shrink: 0;
    padding: 5px 14px;
    border-radius: 16px;
    background: #fff;
    color: #64748B;
    font-size: 13px;

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

.msg-list {
  display: flex;
  flex-direction: column;
  gap: 10px;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.msg-card {
  display: flex;
  gap: 12px;
  background: #fff;
  border-radius: 16px;
  padding: 14px;

  &.unread {
    .msg-subject {
      font-weight: 700;
    }
  }

  .msg-icon-wrap {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 38px;
    height: 38px;
    border-radius: 12px;
    background: #EFF6FF;
    color: #3B82F6;
    font-size: 18px;
    flex-shrink: 0;
  }

  .msg-body {
    flex: 1;
    min-width: 0;
  }

  .msg-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    font-size: 12px;
    color: #94A3B8;

    .msg-sender {
      color: #64748B;
      font-weight: 600;
    }
  }

  .msg-subject {
    display: flex;
    align-items: center;
    gap: 5px;
    margin-top: 4px;
    font-size: 14px;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;

    .unread-dot {
      width: 7px;
      height: 7px;
      border-radius: 50%;
      background: #EF4444;
      flex-shrink: 0;
    }
  }

  .msg-summary {
    margin-top: 2px;
    font-size: 12px;
    color: #94A3B8;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .msg-footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-top: 8px;

    .msg-tags {
      display: flex;
      align-items: center;
      gap: 8px;
    }

    .attach-icon {
      color: #94A3B8;
      font-size: 14px;
    }

    .msg-footer-actions {
      display: flex;
      align-items: center;
      gap: 10px;
    }

    .star-icon {
      font-size: 20px;
    }
  }
}

.priority-tag {
  display: inline-block;
  padding: 1px 8px;
  border-radius: 8px;
  font-size: 11px;

  &.p-important {
    background: #FEF3C7;
    color: #B45309;
  }

  &.p-urgent {
    background: #FEE2E2;
    color: #B91C1C;
  }

  &.p-normal {
    background: #F1F5F9;
    color: #64748B;
  }
}

.load-more {
  text-align: center;
  padding: 12px 0;
  color: #3B82F6;
  font-size: 13px;
}

/* 详情弹窗 */
.detail-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 20px;
  padding-bottom: calc(16px + env(safe-area-inset-bottom));

  .detail-header {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    flex-shrink: 0;

    .detail-title {
      flex: 1;
      margin: 0;
      font-size: 17px;
      font-weight: 800;
      color: #0F172A;
      line-height: 1.4;
    }
  }

  .detail-meta {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-top: 10px;
    font-size: 12px;
    color: #94A3B8;
    flex-shrink: 0;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
    }
  }

  .detail-content {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    margin-top: 12px;

    .detail-attachments {
      margin-bottom: 12px;

      .attach-row {
        display: flex;
        align-items: center;
        gap: 8px;
        padding: 10px 12px;
        margin-bottom: 8px;
        background: #F1F5F9;
        border-radius: 10px;
        font-size: 13px;
        color: #3B82F6;

        .attach-name {
          flex: 1;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
          color: #334155;
        }
      }
    }

    .detail-text {
      margin: 0;
      font-size: 14px;
      line-height: 1.8;
      color: #334155;
      white-space: pre-wrap;
      word-break: break-all;
    }
  }

  .detail-action-bar {
    display: flex;
    justify-content: flex-end;
    gap: 10px;
    padding: 10px 0;
    flex-shrink: 0;
  }

  .reply-box {
    display: flex;
    align-items: flex-end;
    gap: 10px;
    padding-top: 10px;
    border-top: 1px solid #F1F5F9;
    flex-shrink: 0;

    .reply-field {
      flex: 1;
      background: #F8FAFC;
      border-radius: 10px;
    }
  }
}

/* 撰写弹窗 */
.compose-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: #F8FAFC;
}

.compose-header {
  display: flex;
  align-items: center;
  height: 52px;
  padding: 0 16px;
  padding-top: env(safe-area-inset-top);
  background: linear-gradient(180deg, #0F172A 0%, #1E293B 100%);
  color: #fff;
  flex-shrink: 0;

  .compose-title {
    flex: 1;
    margin: 0;
    text-align: center;
    font-size: 17px;
    font-weight: 700;
  }

  .compose-send {
    font-size: 14px;
    font-weight: 600;
    color: #60A5FA;

    &.disabled {
      opacity: 0.5;
    }
  }
}

.compose-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;

  :deep(.compose-cell-value) {
    max-width: 220px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .radio-field {
    :deep(.van-field__label) {
      width: 64px;
    }
  }

  .radio-group {
    display: flex;
    gap: 16px;
  }

  .content-field {
    padding-bottom: 20px;
  }
}

/* 模板弹窗 */
.template-panel {
  display: flex;
  flex-direction: column;
  height: 100%;

  .template-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 16px;
    flex-shrink: 0;

    h3 {
      margin: 0;
      font-size: 16px;
      font-weight: 700;
      color: #0F172A;
    }
  }

  .template-list {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 0 16px 16px;

    .list-loading {
      display: flex;
      justify-content: center;
      padding: 40px 0;
    }
  }

  .template-card {
    background: #F8FAFC;
    border: 1px solid #F1F5F9;
    border-radius: 12px;
    padding: 12px;
    margin-bottom: 10px;

    .template-head {
      display: flex;
      align-items: center;
      justify-content: space-between;

      .template-name {
        font-size: 14px;
        font-weight: 700;
        color: #0F172A;
      }
    }

    .template-subject {
      margin-top: 6px;
      font-size: 12px;
      color: #475569;
    }

    .template-content {
      margin-top: 4px;
      font-size: 12px;
      color: #94A3B8;
      display: -webkit-box;
      -webkit-box-orient: vertical;
      -webkit-line-clamp: 2;
      overflow: hidden;
    }
  }
}
</style>
