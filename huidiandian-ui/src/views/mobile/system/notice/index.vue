<template>
  <div class="notice-page">
    <mobile-page-header title="通知公告" />

    <div class="page-body">
      <van-search v-model="queryParams.noticeTitle" placeholder="搜索公告标题" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <!-- 类型筛选 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: queryParams.noticeType === undefined }" @click="setType(undefined)">全部</span>
        <span v-for="dict in sys_notice_type" :key="dict.value" class="chip"
          :class="{ active: queryParams.noticeType === dict.value }" @click="setType(dict.value)">{{ dict.label }}</span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="notice-list">
          <div v-for="notice in noticeList" :key="notice.id" class="notice-card" @click="viewDetail(notice)">
            <div class="notice-head">
              <span class="notice-title">{{ notice.noticeTitle }}</span>
              <van-tag plain :type="notice.noticeType === '2' ? 'success' : 'warning'">
                {{ getTypeLabel(notice.noticeType) }}
              </van-tag>
            </div>
            <div class="notice-meta">
              <span class="meta-item"><van-icon name="user-o" /> {{ notice.createBy }}</span>
              <span class="meta-item"><van-icon name="clock-o" /> {{ formatTime(notice.createTime) }}</span>
              <van-tag v-if="notice.status === '1'" plain size="mini">已关闭</van-tag>
              <span class="notice-del" v-hasPermi="['system:notice:remove']" @click.stop="handleDelete(notice)">
                <van-icon name="delete-o" />
              </span>
            </div>
          </div>
          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && noticeList.length === 0" description="暂无公告" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 公告详情 -->
    <van-popup v-model:show="detailVisible" position="bottom" round :style="{ height: '80%' }" class="detail-popup">
      <div class="detail-panel">
        <div class="detail-header">
          <h3 class="detail-title">{{ detailData.noticeTitle }}</h3>
          <van-icon name="cross" size="18" @click="detailVisible = false" />
        </div>
        <div class="detail-meta">
          <van-tag plain :type="detailData.noticeType === '2' ? 'success' : 'warning'">
            {{ getTypeLabel(detailData.noticeType) }}
          </van-tag>
          <span class="meta-item"><van-icon name="user-o" /> {{ detailData.createBy }}</span>
          <span class="meta-item"><van-icon name="clock-o" /> {{ detailData.createTime }}</span>
        </div>
        <div class="detail-content" v-html="detailData.noticeContent"></div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { showSuccessToast, showConfirmDialog } from 'vant'
import { listNotice, getNotice, delNotice } from '@/api/system/notice'
import MobilePageHeader from '../../components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()
const { sys_notice_type } = proxy.useDict('sys_notice_type')

const loading = ref(true)
const refreshing = ref(false)
const noticeList = ref([])
const total = ref(0)
const pageSize = 15
const detailVisible = ref(false)
const detailData = ref({})

const queryParams = reactive({
  pageNum: 1,
  pageSize,
  noticeTitle: undefined,
  noticeType: undefined
})

const hasMore = computed(() => noticeList.value.length < total.value)

/** 查询公告列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  listNotice(queryParams).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    noticeList.value = reset ? rows : [...noticeList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

function handleQuery() {
  getList(true)
}

function setType(type) {
  queryParams.noticeType = type
  getList(true)
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  getList(true)
}

function getTypeLabel(value) {
  const dict = sys_notice_type.value.find(d => d.value === value)
  return dict ? dict.label : '公告'
}

function formatTime(time) {
  return time ? time.substring(0, 16) : ''
}

/** 查看详情 */
function viewDetail(notice) {
  getNotice(notice.id).then(res => {
    detailData.value = res.data || {}
    detailVisible.value = true
  })
}

/** 删除公告 */
function handleDelete(notice) {
  showConfirmDialog({
    title: '删除确认',
    message: `确定删除公告「${notice.noticeTitle}」吗？`
  }).then(() => {
    return delNotice(notice.id)
  }).then(() => {
    showSuccessToast('删除成功')
    getList(true)
  }).catch(() => {})
}

onMounted(() => {
  getList(true)
})
</script>

<style lang="scss" scoped>
.notice-page {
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

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 10px;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.notice-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;

  .notice-head {
    display: flex;
    align-items: center;
    gap: 8px;

    .notice-title {
      flex: 1;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .notice-meta {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #94A3B8;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
    }

    .notice-del {
      margin-left: auto;
      padding: 4px;
      color: #EF4444;
      font-size: 16px;
    }
  }
}

.load-more {
  text-align: center;
  padding: 12px 0;
  color: #3B82F6;
  font-size: 13px;
}

.detail-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 20px;
  padding-bottom: calc(20px + env(safe-area-inset-bottom));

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
    margin-top: 16px;
    font-size: 14px;
    line-height: 1.8;
    color: #334155;
    word-break: break-all;

    :deep(img) {
      max-width: 100%;
      height: auto;
    }

    :deep(p) {
      margin: 8px 0;
    }
  }
}
</style>
