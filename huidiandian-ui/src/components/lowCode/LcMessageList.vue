<template>
  <div class="lc-message-list">
    <el-table v-loading="loading" :data="messageList" border style="width: 100%">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" width="60" align="center">
        <template #default="{ $index }">{{ $index + 1 }}</template>
      </el-table-column>
      <el-table-column label="标题" prop="title" align="center" :show-overflow-tooltip="true" min-width="150">
        <template #default="{ row }">
          <el-button link type="primary" @click="handleView(row)" style="padding: 0">
            <el-tag v-if="!row.readFlag" type="danger" size="small" style="margin-right: 8px">未读</el-tag>
            {{ row.title }}
          </el-button>
        </template>
      </el-table-column>
      <el-table-column label="类型" prop="type" align="center" width="100">
        <template #default="{ row }">
          <el-tag :type="getMessageTypeTagType(row.type)">{{ getMessageTypeLabel(row.type) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="发送人" prop="senderName" align="center" width="120" />
      <el-table-column label="发送时间" prop="sendTime" align="center" width="180">
        <template #default="{ row }">
          <span>{{ parseTime(row.sendTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="200" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="handleView(row)">查看</el-button>
          <el-button link type="success" size="small" v-if="!row.readFlag" @click="handleMarkRead(row)">标为已读</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize" @pagination="getList" />

    <el-dialog title="消息详情" v-model="detailDialogVisible" width="600px" append-to-body>
      <el-descriptions :column="1" border v-if="currentMessage">
        <el-descriptions-item label="标题">{{ currentMessage.title }}</el-descriptions-item>
        <el-descriptions-item label="类型">
          <el-tag :type="getMessageTypeTagType(currentMessage.type)">{{ getMessageTypeLabel(currentMessage.type) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="发送人">{{ currentMessage.senderName }}</el-descriptions-item>
        <el-descriptions-item label="发送时间">{{ parseTime(currentMessage.sendTime) }}</el-descriptions-item>
        <el-descriptions-item label="消息内容">
          <div v-html="currentMessage.content"></div>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup name="LcMessageList">
import { ref, reactive, getCurrentInstance, onMounted } from 'vue'
import * as messageApi from '@/api/system/message'

const { proxy } = getCurrentInstance()

const loading = ref(false)
const total = ref(0)
const messageList = ref([])
const detailDialogVisible = ref(false)
const currentMessage = ref(null)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  readFlag: '0'
})

const messageTypeMap = {
  '1': { label: '系统通知', tagType: 'info' },
  '2': { label: '公告', tagType: 'warning' },
  '3': { label: '消息', tagType: 'primary' },
  '4': { label: '提醒', tagType: 'success' }
}

const getMessageTypeLabel = (type) => {
  return messageTypeMap[type]?.label || type || '未知'
}

const getMessageTypeTagType = (type) => {
  return messageTypeMap[type]?.tagType || 'info'
}

const parseTime = (time) => {
  if (!time) return ''
  return proxy.parseTime ? proxy.parseTime(time) : time
}

const getList = () => {
  loading.value = true
  messageApi.listInbox(queryParams).then(response => {
    messageList.value = response.rows || []
    total.value = response.total || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

const handleView = (row) => {
  currentMessage.value = row
  detailDialogVisible.value = true
  if (!row.readFlag) {
    handleMarkRead(row)
  }
}

const handleMarkRead = (row) => {
  messageApi.markAsRead([row.id]).then(() => {
    proxy.$modal.msgSuccess('标记成功')
    getList()
  })
}

onMounted(() => {
  getList()
})
</script>

<style scoped>
.lc-message-list {
  width: 100%;
}
</style>
