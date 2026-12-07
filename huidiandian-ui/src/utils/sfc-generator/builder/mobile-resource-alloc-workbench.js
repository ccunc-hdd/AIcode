/**
 * 资源分配工作台页面（手机版）SFC 生成器
 *
 * 形态遵循平台手机版规范（Vant 4）：
 * 顶部资源信息与统计 → 分配状态页签 → 搜索 → 用户列表（可勾选）→ 底部加入/取消分配操作。
 * 数据接口与电脑版共用（sys_lc_data_service）。
 *
 * @param {Object} config 后端 /lowcode/resourceAlloc/pageConfigJson/{id} 返回的上下文
 * @returns {String} Vue SFC 源码
 */
export function buildMobileResourceAllocWorkbenchSfc(config) {
    const ctx = config || {}
    const prefix = ctx.servicePrefix || ''
    const infoFields = ctx.infoFields || []
    // 第二行「简易内容」字段；未下发时回退为去掉标题字段后的展示字段
    const simpleFields = (ctx.simpleFields && ctx.simpleFields.length) ? ctx.simpleFields : infoFields.slice(1)
    const mainModelName = escapeJs(ctx.mainModelName || '资源')

    const mainInfoCode = prefix + '_main_info'
    const statCode = prefix + '_stat'
    const userListCode = prefix + '_user_list'
    const joinCode = prefix + '_join'
    const cancelCode = prefix + '_cancel'

    return `<template>
  <div class="ra-m">
    <div class="ra-m-header">
      <div class="ra-m-title">{{ mainInfo[titleField] || '—' }}</div>
      <div class="ra-m-meta">
        <span v-for="f in simpleFields" :key="f.name">{{ f.label }}：{{ formatValue(mainInfo[f.name]) }}</span>
      </div>
      <div class="ra-m-stats">
        <div class="ra-m-stat">
          <div class="ra-m-stat-v">{{ stat.allocatedCount || 0 }}</div>
          <div class="ra-m-stat-l">已分配</div>
        </div>
        <div class="ra-m-stat">
          <div class="ra-m-stat-v ra-m-stat-cancel">{{ stat.cancelledCount || 0 }}</div>
          <div class="ra-m-stat-l">已取消分配</div>
        </div>
      </div>
    </div>

    <van-tabs v-model:active="activeStatus" @change="handleQuery">
      <van-tab title="全部" name="all" />
      <van-tab title="已分配" name="allocated" />
      <van-tab title="未分配" name="unallocated" />
      <van-tab title="已取消分配" name="cancelled" />
    </van-tabs>

    <van-search v-model="query.nickName" placeholder="请输入用户姓名" @search="handleQuery" @clear="handleQuery" />

    <div v-loading="loading" class="ra-m-list">
      <van-checkbox-group v-model="selectedIds">
        <div v-for="u in userList" :key="u.userId" class="ra-m-item">
          <van-checkbox :name="String(u.userId)" class="ra-m-check" />
          <div class="ra-m-item-main">
            <div class="ra-m-item-name">{{ u.nickName || '—' }}</div>
            <div class="ra-m-item-sub">{{ u.userName }} · {{ u.phonenumber || '无电话' }}</div>
            <div class="ra-m-item-sub">{{ u.deptName || '—' }} · {{ u.roleName || '—' }}</div>
          </div>
          <van-tag :type="statusTagType(u.allocStatusCode)">{{ u.allocStatus }}</van-tag>
        </div>
      </van-checkbox-group>
      <van-empty v-if="!loading && userList.length === 0" description="暂无用户数据" />
      <div v-if="total > userList.length" class="ra-m-more" @click="loadMore">加载更多（{{ userList.length }}/{{ total }}）</div>
    </div>

    <div class="ra-m-actions">
      <van-button type="primary" size="small" block :loading="submitting" @click="handleJoin">加入分配</van-button>
      <van-button type="danger" size="small" block plain :loading="submitting" @click="handleCancel">取消分配</van-button>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import request from '@/utils/request'

const MAIN_INFO_CODE = '${mainInfoCode}'
const STAT_CODE = '${statCode}'
const USER_LIST_CODE = '${userListCode}'
const JOIN_CODE = '${joinCode}'
const CANCEL_CODE = '${cancelCode}'

const infoFields = ${JSON.stringify(infoFields)}
const simpleFields = ${JSON.stringify(simpleFields)}
const mainModelName = '${mainModelName}'

const route = useRoute()
const router = useRouter()
const resourceId = ref(route.query.id || route.query.resourceId || null)
const userId = ref(null)

const mainInfo = ref({})
const stat = ref({})
const userList = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 10
const loading = ref(false)
const submitting = ref(false)
const activeStatus = ref('all')
const selectedIds = ref([])
const query = reactive({ nickName: '' })

const titleField = infoFields.length > 0 ? infoFields[0].name : 'title'
const selectedCount = computed(() => selectedIds.value.length)

function unwrap(res) {
  if (!res || res.code !== 200) return []
  if (Array.isArray(res.data)) return res.data
  if (res.data && Array.isArray(res.data.rows)) return res.data.rows
  if (Array.isArray(res.rows)) return res.rows
  return []
}

function formatValue(v) {
  return (v === null || v === undefined || v === '') ? '—' : v
}

function statusTagType(code) {
  if (code === 'allocated') return 'success'
  if (code === 'cancelled') return 'default'
  return 'warning'
}

function call(code, params) {
  return request({ url: '/api/lc/data-service/' + code, method: 'post', data: params || {} })
}

async function loadMain() {
  const rows = unwrap(await call(MAIN_INFO_CODE, { resourceId: resourceId.value }))
  mainInfo.value = rows[0] || {}
}

async function loadStat() {
  const rows = unwrap(await call(STAT_CODE, { resourceId: resourceId.value }))
  stat.value = rows[0] || {}
}

async function loadUserList(append) {
  if (!resourceId.value) return
  loading.value = true
  try {
    const res = await call(USER_LIST_CODE, {
      resourceId: resourceId.value,
      page: page.value,
      perPage: pageSize,
      nickName: query.nickName,
      allocStatus: activeStatus.value
    })
    const rows = unwrap(res)
    userList.value = append ? userList.value.concat(rows) : rows
    if (res && res.data && typeof res.data.total !== 'undefined') {
      total.value = Number(res.data.total || 0)
    } else {
      total.value = userList.value.length
    }
  } finally {
    loading.value = false
  }
}

function handleQuery() {
  page.value = 1
  selectedIds.value = []
  loadUserList(false)
}

function loadMore() {
  page.value += 1
  loadUserList(true)
}

async function submitAll(code, ids, tip) {
  if (!ids.length) {
    showToast('请先勾选用户')
    return
  }
  submitting.value = true
  try {
    for (const id of ids) {
      await call(code, { resourceId: resourceId.value, userId: id })
    }
    showSuccessToast(tip)
    selectedIds.value = []
    await Promise.all([loadStat(), loadUserList(false)])
  } finally {
    submitting.value = false
  }
}

async function handleJoin() {
  if (!selectedCount.value) {
    showToast('请先勾选要加入分配的用户')
    return
  }
  await submitAll(JOIN_CODE, selectedIds.value, '加入分配成功')
}

async function handleCancel() {
  const targets = userList.value.filter(u => selectedIds.value.indexOf(String(u.userId)) >= 0 && u.allocStatusCode === 'allocated')
  if (!targets.length) {
    showToast('请勾选状态为已分配的用户')
    return
  }
  await submitAll(CANCEL_CODE, targets.map(u => u.userId), '取消分配成功')
}

onMounted(async () => {
  if (!resourceId.value) {
    showToast('未获取到资源数据ID')
    return
  }
  const info = await request({ url: '/getInfo', method: 'get' })
  userId.value = info && info.user ? (info.user.id ?? info.user.userId) : null
  await Promise.all([loadMain(), loadStat()])
  await loadUserList(false)
})
</script>

<style scoped>
.ra-m {
  min-height: 100vh;
  background: #f7f8fa;
  padding-bottom: 64px;
  box-sizing: border-box;
}
.ra-m-header {
  background: #fff;
  padding: 14px 16px;
  border-bottom: 1px solid #ebedf0;
}
.ra-m-title {
  font-size: 17px;
  font-weight: 600;
  color: #323233;
}
.ra-m-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 12px;
  color: #969799;
  margin-top: 6px;
}
.ra-m-stats {
  display: flex;
  gap: 32px;
  margin-top: 10px;
}
.ra-m-stat-v {
  font-size: 20px;
  font-weight: 700;
  color: #1989fa;
}
.ra-m-stat-cancel {
  color: #969799;
}
.ra-m-stat-l {
  font-size: 12px;
  color: #969799;
}
.ra-m-list {
  padding: 8px 12px;
  min-height: 120px;
}
.ra-m-item {
  display: flex;
  align-items: center;
  gap: 10px;
  background: #fff;
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 8px;
}
.ra-m-check {
  flex-shrink: 0;
}
.ra-m-item-main {
  flex: 1;
  min-width: 0;
}
.ra-m-item-name {
  font-size: 15px;
  color: #323233;
}
.ra-m-item-sub {
  font-size: 12px;
  color: #969799;
  margin-top: 2px;
}
.ra-m-more {
  text-align: center;
  color: #1989fa;
  font-size: 13px;
  padding: 10px 0;
}
.ra-m-actions {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  gap: 10px;
  padding: 8px 12px;
  background: #fff;
  border-top: 1px solid #ebedf0;
  z-index: 10;
}
</style>`
}

/**
 * 转义字符串，避免生成的 SFC 源码出现语法错误
 */
function escapeJs(value) {
    return String(value == null ? '' : value)
        .replace(/\\/g, '\\\\')
        .replace(/'/g, "\\'")
        .replace(/\r?\n/g, ' ')
}
