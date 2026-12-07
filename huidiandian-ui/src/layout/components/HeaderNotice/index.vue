<template>
  <div class="right-menu-item hover-effect notice-trigger">
    <el-popover placement="bottom-end" :width="320" trigger="hover" v-model:visible="noticeVisible" popper-class="notice-popover">
      <template #reference>
        <div class="notice-trigger-inner">
          <el-icon class="bell-icon"><Bell /></el-icon>
          <span v-if="unreadCount > 0" class="notice-badge">{{ unreadCount }}</span>
        </div>
      </template>

      <div class="notice-header">
        <span class="notice-title">通知公告</span>
        <span class="notice-mark-all" @click="handleMarkAllRead">全部已读</span>
      </div>
      <div v-if="noticeLoading" class="notice-loading">
        <el-icon class="is-loading"><Loading /></el-icon> 加载中...
      </div>
      <div v-else-if="noticeList.length === 0" class="notice-empty">
        <el-icon size="32px" color="#bbb"><Box /></el-icon><br>暂无公告
      </div>
      <div v-else>
        <div v-for="item in noticeList" :key="item.id" class="notice-item" :class="{ 'is-read': item.isRead }" @click="handlePreviewNotice(item)">
          <el-tag size="small" :type="item.noticeType === '1' ? 'warning' : 'success'" class="notice-tag">
            {{ item.noticeType === '1' ? '通知' : '公告' }}
          </el-tag>
          <span class="notice-item-title">{{ item.noticeTitle }}</span>
          <span class="notice-item-date">{{ item.createTime }}</span>
        </div>
      </div>
    </el-popover>

    <el-dialog :title="previewTitle" v-model="previewVisible" width="680px" append-to-body class="notice-preview-dialog">
      <div class="notice-preview-meta">
        <el-tag size="small" :type="previewNoticeType === '1' ? 'warning' : 'success'">
          {{ previewNoticeType === '1' ? '通知' : '公告' }}
        </el-tag>
        <span class="notice-preview-info"><el-icon><User /></el-icon> {{ previewCreateBy }}</span>
        <span class="notice-preview-info"><el-icon><Clock /></el-icon> {{ previewCreateTime }}</span>
      </div>
      <div class="notice-preview-divider"></div>
      <div class="notice-preview-content" v-html="previewContent"></div>
    </el-dialog>
  </div>
</template>

<script setup name="HeaderNotice">
import { ref, onMounted } from 'vue'
import { listNoticeTop, markNoticeRead, markNoticeReadAll, getNotice } from '@/api/system/notice'
import { Bell, Loading, Box, User, Clock } from '@element-plus/icons-vue'

const noticeList = ref([])
const unreadCount = ref(0)
const noticeLoading = ref(false)
const noticeVisible = ref(false)
const previewVisible = ref(false)
const previewTitle = ref('')
const previewContent = ref('')
const previewNoticeType = ref('')
const previewCreateBy = ref('')
const previewCreateTime = ref('')

// 加载顶部公告列表
function loadNoticeTop() {
  noticeLoading.value = true
  listNoticeTop().then(res => {
    noticeList.value = res.data || []
    unreadCount.value = res.unreadCount !== undefined ? res.unreadCount : noticeList.value.filter(n => !n.isRead).length
  }).finally(() => {
    noticeLoading.value = false
  })
}

// 预览公告详情
function handlePreviewNotice(item) {
  if (!item.isRead) {
    markNoticeRead(item.id).catch(() => {})
    item.isRead = true
    unreadCount.value = Math.max(0, unreadCount.value - 1)
  }
  getNotice(item.id).then(res => {
    const notice = res.data
    previewTitle.value = notice.noticeTitle
    previewContent.value = notice.noticeContent
    previewNoticeType.value = notice.noticeType
    previewCreateBy.value = notice.createBy
    previewCreateTime.value = notice.createTime
    previewVisible.value = true
  })
}

// 全部已读
function handleMarkAllRead() {
  const ids = noticeList.value.map(n => n.id).join(',')
  if (!ids) return
  markNoticeReadAll(ids).catch(() => {})
  noticeList.value = noticeList.value.map(n => ({ ...n, isRead: true }))
  unreadCount.value = 0
}

onMounted(() => {
  loadNoticeTop()
})
</script>

<style lang="scss" scoped>
.notice-trigger {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  padding: 0 8px;

  .notice-trigger-inner {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    height: 100%;
  }
  
  .notice-badge {
    position: absolute;
    top: 7px;
    right: -3px;
    background: #f56c6c;
    color: #fff;
    border-radius: 10px;
    font-size: 10px;
    height: 16px;
    line-height: 16px;
    padding: 0 4px;
    min-width: 16px;
    text-align: center;
    white-space: nowrap;
    pointer-events: none;
    z-index: 10;
  }
}

.notice-popover {
  padding: 0 !important;
}
.notice-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  background: #f7f9fb;
  border-bottom: 1px solid #eee;
  font-size: 13px;
  font-weight: 600;
  color: #333;
}
.notice-mark-all {
  font-size: 12px;
  color: #409EFF;
  font-weight: normal;
  cursor: pointer;
}
.notice-mark-all:hover {
  color: #2b7cc1;
}
.notice-loading,
.notice-empty {
  padding: 24px;
  text-align: center;
  color: #bbb;
  font-size: 12px;
  line-height: 1.8;
}
.notice-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  border-bottom: 1px solid #f5f5f5;
  cursor: pointer;
  transition: background 0.15s;
}
.notice-item:last-child {
  border-bottom: none;
}
.notice-item:hover {
  background: #f7f9fb;
}
.notice-item.is-read {
  .notice-tag,
  .notice-item-title,
  .notice-item-date {
    opacity: 0.45;
    filter: grayscale(1);
    color: #999;
  }
}
.notice-tag {
  flex-shrink: 0;
}
.notice-item-title {
  flex: 1;
  font-size: 12px;
  color: #333;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.notice-item-date {
  flex-shrink: 0;
  font-size: 11px;
  color: #bbb;
}

</style>

<style lang="scss">
.notice-preview-dialog {
  .el-dialog__body {
    padding: 0 20px 20px;
  }
  .notice-preview-meta {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 12px 0;
    font-size: 12px;
    color: #888;
    .notice-preview-info {
      display: flex;
      align-items: center;
      gap: 4px;
    }
  }
  .notice-preview-divider {
    height: 1px;
    background: linear-gradient(to right, transparent, #e2e8f0, transparent);
    margin-bottom: 16px;
  }
  .notice-preview-content {
    font-size: 14px;
    line-height: 1.85;
    color: #2d3748;
    word-break: break-word;
    img {
      max-width: 100%;
      border-radius: 4px;
    }
    p {
      margin: 0 0 1em;
    }
    a {
      color: #409EFF;
      text-decoration: underline;
    }
  }
}
</style>
