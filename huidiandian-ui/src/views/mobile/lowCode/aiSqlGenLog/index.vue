<template>
  <div class="ai-sql-log-page">
    <mobile-page-header title="Golden SQL 日志" />

    <div class="page-body">
      <van-search v-model="queryParams.serviceCode" placeholder="搜索服务编码" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <van-field v-model="queryParams.tableName" label="主表" label-width="42" placeholder="请输入主表名" clearable
        class="table-field" @keyup.enter="handleQuery" />

      <!-- 审核状态筛选 -->
      <div class="filter-row">
        <span class="filter-label">审核状态</span>
        <div class="filter-chips">
          <span class="chip" :class="{ active: queryParams.reviewStatus === undefined }"
            @click="setReviewStatus(undefined)">全部</span>
          <span v-for="item in reviewStatusOptions" :key="item.value" class="chip"
            :class="{ active: queryParams.reviewStatus === item.value }"
            @click="setReviewStatus(item.value)">{{ item.text }}</span>
        </div>
      </div>

      <!-- 最终通过筛选 -->
      <div class="filter-row">
        <span class="filter-label">最终通过</span>
        <div class="filter-chips">
          <span class="chip" :class="{ active: queryParams.finalPass === undefined }"
            @click="setFinalPass(undefined)">全部</span>
          <span v-for="item in finalPassOptions" :key="item.value" class="chip"
            :class="{ active: queryParams.finalPass === item.value }" @click="setFinalPass(item.value)">{{ item.text
            }}</span>
        </div>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="log-list">
          <div v-for="row in logList" :key="row.id" class="log-card" @click="showDetail(row)">
            <div class="card-head">
              <span class="service-code">{{ row.serviceCode || '-' }}</span>
              <span class="detail-arrow">
                <van-icon name="arrow" />
              </span>
            </div>

            <div class="card-meta">
              <span class="meta-item"><van-icon name="cluster-o" /> {{ row.tableName || '-' }}</span>
              <span class="meta-item"><van-icon name="clock-o" /> {{ parseTime(row.createTime) }}</span>
            </div>

            <div class="card-sql">{{ effectiveSql(row) || '-' }}</div>

            <div class="card-footer">
              <van-tag :type="statusType(row.reviewStatus)">{{ statusText(row.reviewStatus) }}</van-tag>
              <van-tag :type="row.finalPass === 1 ? 'success' : 'danger'">
                {{ row.finalPass === 1 ? '通过' : '未通过' }}
              </van-tag>
              <span class="meta-item">重试 {{ row.retryCount == null ? 0 : row.retryCount }}</span>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && logList.length === 0" description="暂无生成日志" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && logList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- SQL 样本详情 -->
    <van-popup v-model:show="detailVisible" position="bottom" round :style="popupStyle('detail', '88%')"
      @closed="onDetailClosed">
      <div class="detail-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'detail')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">SQL 样本详情</h3>
          <span class="panel-action" @click="detailVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <div class="detail-row">
            <span class="detail-label">服务编码</span>
            <span class="detail-value">{{ detail.serviceCode || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">主表</span>
            <span class="detail-value">{{ detail.tableName || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">数据库方言</span>
            <span class="detail-value">{{ detail.dbDialect || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">Schema 指纹</span>
            <span class="detail-value">{{ detail.schemaFingerprint || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">审核状态</span>
            <span class="detail-value">{{ statusText(detail.reviewStatus) }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">最终通过</span>
            <span class="detail-value">{{ detail.finalPass === 1 ? '是' : '否' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">重试次数</span>
            <span class="detail-value">{{ detail.retryCount == null ? 0 : detail.retryCount }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">错误分类</span>
            <span class="detail-value">{{ detail.errorType || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">审核人</span>
            <span class="detail-value">{{ detail.reviewBy || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">审核时间</span>
            <span class="detail-value">{{ parseTime(detail.reviewTime) || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">生成时间</span>
            <span class="detail-value">{{ parseTime(detail.createTime) || '-' }}</span>
          </div>

          <div class="block-title">SQL</div>
          <pre class="sql-block">{{ effectiveSql(detail) || '-' }}</pre>

          <div class="block-title">错误信息</div>
          <div class="error-block">{{ detail.errorMsg || '-' }}</div>
        </div>

        <div class="panel-footer">
          <van-button class="footer-btn" plain round type="primary" @click="detailVisible = false">关闭</van-button>
          <van-button class="footer-btn" round type="primary" @click="handleCopySql">复制 SQL</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { showSuccessToast, showToast, showFailToast } from 'vant'
import { listAiSqlGenLog } from '@/api/lowCode/aiSqlGenLog'
import { copyText } from '@/utils/huidiandian'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()

const reviewStatusOptions = [
  { text: '待审核', value: 'pending' },
  { text: '已采纳', value: 'accepted' },
  { text: '已拒绝', value: 'rejected' }
]

const finalPassOptions = [
  { text: '是', value: 1 },
  { text: '否', value: 0 }
]

const loading = ref(true)
const refreshing = ref(false)
const logList = ref([])
const total = ref(0)

const detailVisible = ref(false)
const detail = ref({})

const queryParams = reactive({
  pageNum: 1,
  pageSize: 15,
  serviceCode: undefined,
  tableName: undefined,
  reviewStatus: 'pending',
  finalPass: 1
})

const hasMore = computed(() => logList.value.length < total.value)

/** 查询生成日志列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  listAiSqlGenLog(queryParams).then(response => {
    const rows = response.rows || []
    total.value = response.total || 0
    logList.value = reset ? rows : [...logList.value, ...rows]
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

function setReviewStatus(status) {
  queryParams.reviewStatus = status
  getList(true)
}

function setFinalPass(value) {
  queryParams.finalPass = value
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

function effectiveSql(row) {
  return row.fixedSql || row.sqlText
}

function statusText(status) {
  return { pending: '待审核', accepted: '已采纳', rejected: '已拒绝' }[status] || status || '-'
}

function statusType(status) {
  return { pending: 'warning', accepted: 'success', rejected: 'danger' }[status] || 'default'
}

/** 打开详情 */
function showDetail(row) {
  detail.value = row
  detailVisible.value = true
}

/** 详情弹层关闭后刷新背后列表 */
function onDetailClosed() {
  getList(true)
}

/** 复制 SQL 全文 */
function handleCopySql() {
  const sql = effectiveSql(detail.value)
  if (!sql) {
    showToast('当前记录没有可复制的 SQL')
    return
  }
  copyText(sql).then(() => {
    showSuccessToast('SQL 已复制')
  }).catch(() => {
    showFailToast('复制失败，请长按选中复制')
  })
}

/** 手势下拉关闭：拖动距离记录 */
const dragTarget = ref('')
const dragOffset = ref(0)
let dragStartY = 0

/** 弹层样式：拖动时跟随手指下移 */
function popupStyle(target, height) {
  const style = { height }
  if (dragTarget.value === target && dragOffset.value > 0) {
    style.transform = `translate3d(0, ${dragOffset.value}px, 0)`
    style.transition = 'none'
  }
  return style
}

function onDragStart(event, target) {
  dragStartY = event.touches[0].clientY
  dragTarget.value = target
  dragOffset.value = 0
}

function onDragMove(event) {
  if (!dragTarget.value) return
  const delta = event.touches[0].clientY - dragStartY
  dragOffset.value = delta > 0 ? delta : 0
}

function onDragEnd() {
  if (!dragTarget.value) return
  const target = dragTarget.value
  const closedByDrag = dragOffset.value > 80
  dragTarget.value = ''
  dragOffset.value = 0
  if (!closedByDrag) return
  if (target === 'detail') {
    detailVisible.value = false
  }
}

onMounted(() => {
  getList(true)
})
</script>

<style lang="scss" scoped>
.ai-sql-log-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
}

.page-body {
  padding: 12px;
}

.table-field {
  margin-top: 8px;
  border-radius: 12px;
  overflow: hidden;
}

.filter-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-top: 10px;

  .filter-label {
    flex-shrink: 0;
    padding-top: 5px;
    font-size: 13px;
    color: #64748B;
  }
}

.filter-chips {
  display: flex;
  flex-wrap: nowrap;
  overflow-x: auto;
  gap: 8px;
  flex: 1;
  min-width: 0;
  -webkit-overflow-scrolling: touch;

  .chip {
    flex-shrink: 0;
    padding: 5px 14px;
    min-height: 30px;
    box-sizing: border-box;
    border-radius: 16px;
    background: #fff;
    color: #64748B;
    font-size: 13px;
    line-height: 20px;

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

.log-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 12px;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.log-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;

    .service-code {
      flex: 1;
      min-width: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .detail-arrow {
      color: #94A3B8;
      font-size: 14px;
    }
  }

  .card-meta {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #94A3B8;
  }

  .meta-item {
    display: inline-flex;
    align-items: center;
    gap: 3px;
  }

  .card-sql {
    margin-top: 8px;
    font-size: 12px;
    line-height: 1.6;
    color: #475569;
    word-break: break-all;
    display: -webkit-box;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
    overflow: hidden;
  }

  .card-footer {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    margin-top: 10px;
    font-size: 12px;
    color: #94A3B8;
  }
}

.load-more {
  text-align: center;
  padding: 12px 0;
  color: #3B82F6;
  font-size: 13px;
}

.list-end {
  text-align: center;
  padding: 12px 0;
  color: #94A3B8;
  font-size: 12px;
}

/* 详情弹层 */
.detail-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #fff;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  height: 52px;
  padding: 0 16px;
  border-bottom: 1px solid #F1F5F9;
  flex-shrink: 0;
  touch-action: none;

  .panel-title {
    flex: 1;
    min-width: 0;
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .panel-action {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 44px;
    height: 44px;
    margin-right: -12px;
    color: #94A3B8;
  }
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 16px;

  .detail-row {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    padding: 8px 10px;
    margin-bottom: 6px;
    background: #F8FAFC;
    border-radius: 10px;

    .detail-label {
      flex-shrink: 0;
      width: 76px;
      font-size: 12px;
      color: #94A3B8;
      line-height: 20px;
    }

    .detail-value {
      flex: 1;
      min-width: 0;
      font-size: 13px;
      color: #334155;
      line-height: 20px;
      word-break: break-all;
    }
  }

  .block-title {
    margin: 14px 0 6px;
    font-size: 13px;
    font-weight: 700;
    color: #0F172A;
  }

  .sql-block {
    margin: 0;
    padding: 12px;
    background: #F1F5F9;
    border-radius: 12px;
    font-size: 12px;
    line-height: 1.7;
    color: #334155;
    font-family: Consolas, Monaco, monospace;
    white-space: pre-wrap;
    word-break: break-all;
    overflow-wrap: anywhere;
  }

  .error-block {
    padding: 12px;
    background: #FEF2F2;
    border-radius: 12px;
    font-size: 12px;
    line-height: 1.7;
    color: #EF4444;
    word-break: break-all;
  }
}

.panel-footer {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  padding-bottom: calc(10px + env(safe-area-inset-bottom));
  border-top: 1px solid #F1F5F9;
  flex-shrink: 0;

  .footer-btn {
    flex: 1;
    min-width: 0;
    height: 44px;
    font-size: 14px;
  }
}
</style>
