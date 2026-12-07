<template>
  <div class="lc-message-list" :class="customClass" :style="customStyle">
    <!-- 简易模式：闹铃图标 + 下拉消息列表，常用于门户页面 -->
    <template v-if="simple">
      <el-popover placement="bottom-end" :width="360" trigger="click" v-model:visible="popoverVisible"
        popper-class="lc-message-popover">
        <template #reference>
          <el-badge :value="unreadCount" :max="99" :hidden="unreadCount === 0" class="message-bell-badge">
            <el-button class="message-bell-btn" circle>
              <el-icon :size="20"><Bell /></el-icon>
            </el-button>
          </el-badge>
        </template>

        <div class="popover-header">
          <span class="popover-title">消息通知</span>
          <div class="popover-actions">
            <el-button link type="primary" size="small" @click="handleMarkAllRead">全部已读</el-button>
          </div>
        </div>

        <div v-loading="simpleLoading" class="popover-list">
          <div v-for="item in simpleMessageList" :key="item.id" class="popover-item" @click="handleSimpleView(item)">
            <div class="popover-item-dot" :class="{ unread: !item.readFlag }"></div>
            <div class="popover-item-content">
              <div class="popover-item-title">
                <span class="popover-item-text">{{ item.title }}</span>
                <el-tag :type="getMessageTypeTagType(item.type)" size="small">{{ getMessageTypeLabel(item.type) }}</el-tag>
              </div>
              <div class="popover-item-time">{{ parseTime(item.sendTime) }}</div>
            </div>
          </div>
          <el-empty v-if="simpleMessageList.length === 0 && !simpleLoading" description="暂无未读消息"
            :image-size="60" />
        </div>

        <div class="popover-footer">
          <el-button link type="primary" size="small" @click="$emit('viewAll')">查看全部</el-button>
        </div>
      </el-popover>
    </template>

    <!-- 完整模式：表格列表 -->
    <template v-else>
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
    </template>
  </div>
</template>

<script setup name="LcMessageList">
import { ref, reactive, getCurrentInstance, onMounted, watch } from 'vue'
import { Bell } from '@element-plus/icons-vue'
import * as messageApi from '@/api/system/message'

const props = defineProps({
  customClass: { type: String, default: '' },
  customStyle: { type: [String, Object], default: '' },
  simple: {
    type: Boolean,
    default: false
  }
})

defineEmits(['viewAll'])

const { proxy } = getCurrentInstance()

// ---- 完整模式 ----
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

// ---- 简易模式 ----
const popoverVisible = ref(false)
const simpleLoading = ref(false)
const simpleMessageList = ref([])
const unreadCount = ref(0)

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

// ---- 简易模式方法 ----
const fetchUnreadCount = () => {
  messageApi.listInbox({ pageNum: 1, pageSize: 1, readFlag: '0' }).then(response => {
    unreadCount.value = response.total || 0
  })
}

const fetchSimpleMessages = () => {
  simpleLoading.value = true
  messageApi.listInbox({ pageNum: 1, pageSize: 10, readFlag: '0' }).then(response => {
    simpleMessageList.value = response.rows || []
    unreadCount.value = response.total || 0
    simpleLoading.value = false
  }).catch(() => {
    simpleLoading.value = false
  })
}

const handleSimpleView = (row) => {
  currentMessage.value = row
  detailDialogVisible.value = true
  if (!row.readFlag) {
    messageApi.markAsRead([row.id]).then(() => {
      fetchSimpleMessages()
    })
  }
}

const handleMarkAllRead = () => {
  messageApi.markAllRead().then(() => {
    proxy.$modal.msgSuccess('全部标记为已读')
    fetchSimpleMessages()
  })
}

// 展开 popover 时加载消息列表
watch(popoverVisible, (visible) => {
  if (visible) {
    fetchSimpleMessages()
  }
})

onMounted(() => {
  if (props.simple) {
    fetchUnreadCount()
  } else {
    getList()
  }
})
</script>

<style scoped>
.lc-message-list {
  width: 100%;
}

/* 简易模式：闹铃按钮 */
.message-bell-badge {
  cursor: pointer;
}

.message-bell-btn {
  width: 40px;
  height: 40px;
  border: none;
  background: transparent;
  color: var(--el-text-color-regular);
  font-size: 20px;
}

.message-bell-btn:hover {
  background-color: var(--el-fill-color-light);
  color: var(--el-color-primary);
}
</style>

<style>
/* popover 为非 scoped，故放在全局样式中 */
.lc-message-popover {
  padding: 0 !important;
}

.lc-message-popover .popover-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.lc-message-popover .popover-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.lc-message-popover .popover-actions {
  display: flex;
  gap: 4px;
}

.lc-message-popover .popover-list {
  max-height: 360px;
  overflow-y: auto;
  min-height: 80px;
}

.lc-message-popover .popover-item {
  display: flex;
  align-items: flex-start;
  padding: 12px 16px;
  cursor: pointer;
  border-bottom: 1px solid var(--el-border-color-extra-light);
  transition: background-color 0.2s;
}

.lc-message-popover .popover-item:hover {
  background-color: var(--el-fill-color-light);
}

.lc-message-popover .popover-item-dot {
  width: 8px;
  height: 8px;
  min-width: 8px;
  border-radius: 50%;
  margin-top: 6px;
  margin-right: 10px;
  background-color: transparent;
}

.lc-message-popover .popover-item-dot.unread {
  background-color: var(--el-color-danger);
}

.lc-message-popover .popover-item-content {
  flex: 1;
  min-width: 0;
}

.lc-message-popover .popover-item-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 4px;
}

.lc-message-popover .popover-item-text {
  font-size: 14px;
  color: var(--el-text-color-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lc-message-popover .popover-item-time {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.lc-message-popover .popover-footer {
  display: flex;
  justify-content: center;
  padding: 10px 16px;
  border-top: 1px solid var(--el-border-color-lighter);
}
</style>
