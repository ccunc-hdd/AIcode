<template>
  <div class="cache-page">
    <mobile-page-header title="缓存列表">
      <template #right>
        <van-icon name="replay" size="20" class="header-action" @click="refreshCacheNames" />
      </template>
    </mobile-page-header>

    <div class="page-body">
      <div class="result-bar">
        <span class="result-text">共 {{ cacheNames.length }} 个缓存名称</span>
        <van-button v-hasPermi="['monitor:cache:list']" size="mini" plain type="danger" round
          @click="handleClearCacheAll">清理全部</van-button>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="cache-body">
          <!-- 缓存名称 -->
          <div v-if="cacheNames.length > 0" class="group-section">
            <div class="section-title">缓存名称</div>
            <div class="name-list">
              <div v-for="item in cacheNames" :key="item.cacheName" class="name-card"
                :class="{ active: item.cacheName === nowCacheName }" @click="getCacheKeys(item)">
                <div class="name-main">
                  <span class="name-text">{{ nameFormatter(item) }}</span>
                  <span v-if="item.remark" class="name-remark">{{ item.remark }}</span>
                  <span v-else class="name-remark">暂无备注</span>
                </div>
                <span v-hasPermi="['monitor:cache:list']" class="del-btn" @click.stop="handleClearCacheName(item)">
                  <van-icon name="delete-o" size="18" />
                </span>
              </div>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && cacheNames.length === 0" description="暂无缓存名称" />

          <!-- 键名列表 -->
          <div v-if="!loading && nowCacheName" class="group-section">
            <div class="section-title">
              <span class="section-name">键名列表</span>
              <span class="section-sub">{{ nameText }}</span>
              <span class="section-refresh" @click="refreshCacheKeys">
                <van-icon name="replay" size="16" /> 刷新
              </span>
            </div>

            <van-loading v-if="subLoading" class="list-loading" size="20px">加载中...</van-loading>
            <template v-else>
              <div v-for="key in visibleCacheKeys" :key="key" class="key-card" @click="handleCacheValue(key)">
                <div class="key-main">
                  <span class="key-text">{{ keyFormatter(key) }}</span>
                  <span class="key-full">{{ key }}</span>
                </div>
                <van-tag plain type="primary">查看</van-tag>
                <span v-hasPermi="['monitor:cache:list']" class="del-btn" @click.stop="handleClearCacheKey(key)">
                  <van-icon name="delete-o" size="18" />
                </span>
              </div>
              <van-empty v-if="cacheKeys.length === 0" description="暂无缓存键名" />
              <div v-else class="key-count">
                共 {{ cacheKeys.length }} 个键名<template v-if="cacheKeys.length > keyLimit">，当前显示前 {{ keyLimit }} 个</template>
              </div>
            </template>
          </div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 缓存内容 -->
    <van-popup v-model:show="valueVisible" position="bottom" round :style="{ height: '80%' }" class="detail-popup"
      close-on-popstate @closed="handleValueClosed">
      <div class="detail-panel">
        <div class="detail-header">
          <h3 class="detail-title">缓存内容</h3>
          <van-icon name="cross" size="18" @click="valueVisible = false" />
        </div>

        <div class="detail-body">
          <div class="field-row readonly">
            <span class="field-label">缓存名称</span>
            <span class="field-value">{{ cacheForm.cacheName }}</span>
          </div>
          <div class="field-row readonly">
            <span class="field-label">缓存键名</span>
            <span class="field-value">{{ cacheForm.cacheKey }}</span>
          </div>
          <div class="value-label">缓存内容</div>
          <div class="value-box">
            <pre class="value-text">{{ cacheForm.cacheValue }}</pre>
          </div>
        </div>

        <div class="detail-action-bar">
          <van-button round block plain type="primary" @click="valueVisible = false">关闭</van-button>
          <van-button v-hasPermi="['monitor:cache:list']" round block type="danger"
            @click="handleClearCacheKey(cacheForm.cacheKey)">删除该键</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { showSuccessToast, showConfirmDialog } from 'vant'
import { listCacheName, listCacheKey, getCacheValue, clearCacheName, clearCacheKey, clearCacheAll } from '@/api/monitor/cache'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const keyLimit = 200

const cacheNames = ref([])
const cacheKeys = ref([])
const cacheForm = ref({})
const loading = ref(true)
const refreshing = ref(false)
const subLoading = ref(false)
const nowCacheName = ref('')
const valueVisible = ref(false)

const nameText = computed(() => nowCacheName.value.replace(':', ''))
const visibleCacheKeys = computed(() => cacheKeys.value.slice(0, keyLimit))

/** 查询缓存名称列表 */
function getCacheNames() {
  loading.value = true
  listCacheName().then(response => {
    cacheNames.value = response.data || []
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 刷新缓存名称列表 */
function refreshCacheNames() {
  getCacheNames()
  showSuccessToast('刷新缓存列表成功')
}

/** 清理指定名称缓存 */
function handleClearCacheName(row) {
  showConfirmDialog({
    title: '清理确认',
    message: `确定清理缓存名称「${nameFormatter(row)}」吗？`
  }).then(() => {
    return clearCacheName(row.cacheName)
  }).then(() => {
    showSuccessToast('清理缓存名称[' + row.cacheName + ']成功')
    getCacheKeys(row)
    getCacheNames()
  }).catch(() => {})
}

/** 查询缓存键名列表 */
function getCacheKeys(row) {
  const cacheName = row !== undefined ? row.cacheName : nowCacheName.value
  if (cacheName === '') {
    return
  }
  subLoading.value = true
  listCacheKey(cacheName).then(response => {
    cacheKeys.value = response.data || []
    subLoading.value = false
    nowCacheName.value = cacheName
  }).catch(() => {
    subLoading.value = false
  })
}

/** 刷新缓存键名列表 */
function refreshCacheKeys() {
  getCacheKeys()
  showSuccessToast('刷新键名列表成功')
}

/** 清理指定键名缓存 */
function handleClearCacheKey(cacheKey) {
  if (!cacheKey) {
    return
  }
  showConfirmDialog({
    title: '清理确认',
    message: `确定清理缓存键名「${cacheKey}」吗？`
  }).then(() => {
    return clearCacheKey(cacheKey)
  }).then(() => {
    showSuccessToast('清理缓存键名[' + cacheKey + ']成功')
    valueVisible.value = false
    getCacheKeys()
  }).catch(() => {})
}

/** 列表前缀去除 */
function nameFormatter(row) {
  return row.cacheName.replace(':', '')
}

/** 键名前缀去除 */
function keyFormatter(cacheKey) {
  return cacheKey.replace(nowCacheName.value, '')
}

/** 查询缓存内容详细 */
function handleCacheValue(cacheKey) {
  getCacheValue(nowCacheName.value, cacheKey).then(response => {
    const data = response.data || {}
    cacheForm.value = {
      cacheName: data.cacheName,
      cacheKey: data.cacheKey,
      cacheValue: data.cacheValue
    }
    valueVisible.value = true
  })
}

/** 弹层关闭后刷新背后数据 */
function handleValueClosed() {
  cacheForm.value = {}
  getCacheKeys()
}

/** 清理全部缓存 */
function handleClearCacheAll() {
  showConfirmDialog({
    title: '清理确认',
    message: '确定清理全部缓存吗？'
  }).then(() => {
    return clearCacheAll()
  }).then(() => {
    showSuccessToast('清理全部缓存成功')
    cacheKeys.value = []
    getCacheNames()
  }).catch(() => {})
}

function onRefresh() {
  refreshing.value = true
  if (nowCacheName.value) {
    getCacheKeys()
  }
  getCacheNames()
}

onMounted(() => {
  getCacheNames()
})
</script>

<style lang="scss" scoped>
.cache-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
}

.header-action {
  padding: 11px;
}

.page-body {
  padding: 12px;
}

.result-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 2px 0 10px;

  .result-text {
    flex: 1;
    min-width: 0;
    font-size: 13px;
    color: #64748B;
  }
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 2px 8px;
  font-size: 13px;
  font-weight: 700;
  color: #0F172A;

  .section-name {
    flex-shrink: 0;
  }

  .section-sub {
    flex: 1;
    min-width: 0;
    font-size: 12px;
    font-weight: 400;
    color: #94A3B8;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .section-refresh {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    flex-shrink: 0;
    min-height: 44px;
    padding: 0 4px;
    font-size: 12px;
    font-weight: 400;
    color: #3B82F6;
  }
}

.group-section {
  margin-bottom: 14px;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.name-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.name-card {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 56px;
  padding: 12px 14px;
  background: #fff;
  border-radius: 16px;
  border: 1px solid transparent;

  &.active {
    border-color: #3B82F6;
    background: #EFF6FF;
  }

  .name-main {
    flex: 1;
    min-width: 0;
  }

  .name-text {
    display: block;
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
    word-break: break-all;
  }

  .name-remark {
    display: block;
    margin-top: 3px;
    font-size: 12px;
    color: #94A3B8;
    word-break: break-all;
  }
}

.key-card {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 56px;
  padding: 12px 14px;
  margin-bottom: 10px;
  background: #fff;
  border-radius: 16px;

  .key-main {
    flex: 1;
    min-width: 0;
  }

  .key-text {
    display: block;
    font-size: 14px;
    font-weight: 600;
    color: #0F172A;
    word-break: break-all;
  }

  .key-full {
    display: block;
    margin-top: 3px;
    font-size: 12px;
    color: #94A3B8;
    word-break: break-all;
  }
}

.del-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  flex-shrink: 0;
  color: #EF4444;
}

.key-count {
  padding: 6px 0;
  text-align: center;
  font-size: 12px;
  color: #94A3B8;
}

/* 缓存内容弹层 */
.detail-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 20px;
  padding-bottom: calc(16px + env(safe-area-inset-bottom));

  .detail-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    flex-shrink: 0;

    .detail-title {
      margin: 0;
      font-size: 17px;
      font-weight: 800;
      color: #0F172A;
    }
  }

  .detail-body {
    flex: 1;
    display: flex;
    flex-direction: column;
    min-height: 0;
    margin-top: 14px;
  }

  .field-row {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    padding: 12px;
    margin-bottom: 10px;
    background: #F8FAFC;
    border-radius: 12px;

    .field-label {
      width: 68px;
      flex-shrink: 0;
      font-size: 13px;
      color: #94A3B8;
    }

    .field-value {
      flex: 1;
      min-width: 0;
      font-size: 13px;
      color: #334155;
      word-break: break-all;
    }
  }

  .value-label {
    padding: 0 2px 8px;
    font-size: 13px;
    font-weight: 700;
    color: #0F172A;
    flex-shrink: 0;
  }

  .value-box {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 12px;
    background: #F8FAFC;
    border-radius: 12px;

    .value-text {
      margin: 0;
      font-size: 12px;
      line-height: 1.7;
      color: #334155;
      white-space: pre-wrap;
      word-break: break-all;
      font-family: inherit;
    }
  }

  .detail-action-bar {
    display: flex;
    gap: 10px;
    padding-top: 14px;
    flex-shrink: 0;
  }
}
</style>
