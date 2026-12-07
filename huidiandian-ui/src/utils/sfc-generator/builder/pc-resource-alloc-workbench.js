/**
 * 转义字符串，避免生成的 SFC 源码出现语法错误
 *
 * @param {*} value 原始值
 * @returns {String} 转义后的字符串
 */
function escapeJs(value) {
    return String(value == null ? '' : value)
        .replace(/\\/g, '\\\\')
        .replace(/'/g, "\\'")
        .replace(/\r?\n/g, ' ')
}

/**
 * 资源分配工作台页面（PC）SFC 生成器
 *
 * 产物为一份完整的 Vue 3 SFC 源码，包含：
 * - 顶部通栏：主模块数据标题 + 基本信息 + 分配结果数量统计
 * - 主体左右两栏：左侧操作区（加入/取消分配 + 三个状态卡片），右侧用户列表（组合查询 + 表格 + 分页）
 * 数据来自后端生成的 sys_lc_data_service 数据接口。
 *
 * @param {Object} config 后端 /lowcode/resourceAlloc/pageConfigJson/{id} 返回的上下文
 * @returns {String} Vue SFC 源码
 */
export function buildResourceAllocWorkbenchSfc(config) {
    const ctx = config || {}
    const servicePrefix = ctx.servicePrefix || ''
    const infoFields = ctx.infoFields || []
    // 顶部右侧「选择类」字段（最多 2 个）
    const selectFields = ctx.selectFields || []
    // 第二行「简易内容」字段；未下发时回退为去掉标题字段后的展示字段
    const simpleFields = (ctx.simpleFields && ctx.simpleFields.length) ? ctx.simpleFields : infoFields.slice(1)
    const configName = escapeJs(ctx.configName || '资源分配工作台')
    const mainModelName = escapeJs(ctx.mainModelName || '资源')
    const detailButtonName = escapeJs(ctx.detailButtonName || '详情')
    const usageButtonName = escapeJs(ctx.usageButtonName || '资源使用')

    const mainInfoCode = servicePrefix + '_main_info'
    const statCode = servicePrefix + '_stat'
    const userListCode = servicePrefix + '_user_list'
    const joinCode = servicePrefix + '_join'
    const cancelCode = servicePrefix + '_cancel'

    return `<template>
  <div class="ra-workbench">
    <!-- 顶部通栏 -->
    <div class="ra-banner">
      <div class="ra-banner-left">
        <div class="ra-title">{{ mainInfo[titleField] || '—' }}</div>
        <div class="ra-meta">
          <span v-for="f in simpleFields" :key="f.name" class="ra-meta-item">
            <span class="ra-meta-label">{{ f.label }}</span>
            <span v-if="isSliderField(f)" class="ra-slider">
              <span class="ra-slider-bar">
                <span class="ra-slider-fill" :style="{ width: sliderPercent(mainInfo[f.name]) + '%' }"></span>
              </span>
              <span class="ra-slider-text">{{ sliderPercent(mainInfo[f.name]) }}%</span>
            </span>
            <el-rate v-else-if="isRateField(f)" :model-value="rateValue(mainInfo[f.name])" disabled size="small" />
            <el-tooltip v-else-if="isLongText(formatFieldValue(f, mainInfo[f.name]))"
              :content="String(formatFieldValue(f, mainInfo[f.name]))" placement="top" effect="dark">
              <span class="ra-meta-value">{{ truncateText(formatFieldValue(f, mainInfo[f.name])) }}</span>
            </el-tooltip>
            <span v-else class="ra-meta-value">{{ formatFieldValue(f, mainInfo[f.name]) }}</span>
          </span>
        </div>
      </div>
      <div class="ra-banner-right">
        <div v-for="f in selectFields" :key="f.name" class="ra-select-item">
          <div v-if="isSliderField(f)" class="ra-select-value">
            <span class="ra-slider">
              <span class="ra-slider-bar">
                <span class="ra-slider-fill" :style="{ width: sliderPercent(mainInfo[f.name]) + '%' }"></span>
              </span>
              <span class="ra-slider-text">{{ sliderPercent(mainInfo[f.name]) }}%</span>
            </span>
          </div>
          <div v-else-if="isRateField(f)" class="ra-select-value">
            <el-rate :model-value="rateValue(mainInfo[f.name])" disabled size="small" />
          </div>
          <div v-else class="ra-select-value">{{ formatFieldValue(f, mainInfo[f.name]) }}</div>
          <div class="ra-select-label">{{ f.label }}</div>
        </div>
      </div>
    </div>

    <!-- 主体左右两栏 -->
    <div class="ra-body">
      <!-- 左侧操作区 -->
      <div class="ra-left">
        <div class="ra-op-buttons">
          <el-button type="primary" icon="Plus" :loading="submitting" @click="handleJoin">加入分配</el-button>
          <el-button type="danger" plain icon="Minus" :loading="submitting" @click="handleCancel">取消分配</el-button>
        </div>
        <div class="ra-status-cards">
          <div class="ra-status-card" :class="{ active: activeStatus === 'allocated' }" @click="setStatus('allocated')">
            <div class="ra-status-count">{{ stat.allocatedCount || 0 }}</div>
            <div class="ra-status-label">已分配</div>
          </div>
          <div class="ra-status-card" :class="{ active: activeStatus === 'unallocated' }" @click="setStatus('unallocated')">
            <div class="ra-status-count">{{ unallocatedCount }}</div>
            <div class="ra-status-label">未分配</div>
          </div>
          <div class="ra-status-card" :class="{ active: activeStatus === 'cancelled' }" @click="setStatus('cancelled')">
            <div class="ra-status-count">{{ stat.cancelledCount || 0 }}</div>
            <div class="ra-status-label">已取消分配</div>
          </div>
        </div>
      </div>

      <!-- 右侧用户列表区 -->
      <div class="ra-right">
        <div class="ra-query-bar">
          <el-input v-model="query.nickName" placeholder="请输入用户姓名" clearable class="ra-query-item" @keyup.enter="handleQuery" />
          <el-input v-model="query.userName" placeholder="请输入用户名" clearable class="ra-query-item" @keyup.enter="handleQuery" />
          <el-input v-model="query.phonenumber" placeholder="请输入联系电话" clearable class="ra-query-item" @keyup.enter="handleQuery" />
          <el-input v-model="query.deptName" placeholder="请选择部门名称" clearable class="ra-query-item" @keyup.enter="handleQuery" />
          <el-input v-model="query.roleName" placeholder="请选择角色名称" clearable class="ra-query-item" @keyup.enter="handleQuery" />
          <el-select v-model="activeStatus" placeholder="请选择分配状态" class="ra-query-item">
            <el-option label="全部" value="all" />
            <el-option label="已分配" value="allocated" />
            <el-option label="未分配" value="unallocated" />
            <el-option label="已取消分配" value="cancelled" />
          </el-select>
          <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
          <el-button icon="Refresh" @click="handleReset">重置</el-button>
        </div>

        <div class="ra-table-wrap">
          <el-table v-loading="loading" :data="userList" height="100%" border stripe @selection-change="handleSelectionChange">
            <el-table-column type="selection" width="50" align="center" />
            <el-table-column label="用户姓名" prop="nickName" min-width="110" show-overflow-tooltip>
              <template #default="scope">
                <el-link type="primary" @click="goUserDetail(scope.row)">{{ scope.row.nickName }}</el-link>
              </template>
            </el-table-column>
            <el-table-column label="用户名" prop="userName" min-width="110" show-overflow-tooltip />
            <el-table-column label="联系电话" prop="phonenumber" min-width="120" />
            <el-table-column label="所属部门" prop="deptName" min-width="120" show-overflow-tooltip />
            <el-table-column label="角色名称" prop="roleName" min-width="120" show-overflow-tooltip />
            <el-table-column label="分配状态" prop="allocStatus" width="110" align="center">
              <template #default="scope">
                <el-tag :type="statusTagType(scope.row.allocStatusCode)" size="small">{{ scope.row.allocStatus }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="110" align="center" fixed="right">
              <template #default="scope">
                <el-link v-if="scope.row.allocStatusCode === 'allocated'" type="danger" @click="handleCancelOne(scope.row)">取消分配</el-link>
                <el-link v-else type="primary" @click="handleJoinOne(scope.row)">加入分配</el-link>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <div class="ra-pagination">
          <el-pagination
            v-model:current-page="query.page"
            v-model:page-size="query.perPage"
            :page-sizes="[10, 20, 50]"
            :total="total"
            layout="total, sizes, prev, pager, next"
            @size-change="handleQuery"
            @current-change="loadUserList"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

/** 数据接口编码 */
const MAIN_INFO_CODE = '${mainInfoCode}'
const STAT_CODE = '${statCode}'
const USER_LIST_CODE = '${userListCode}'
const JOIN_CODE = '${joinCode}'
const CANCEL_CODE = '${cancelCode}'

const infoFields = ${JSON.stringify(infoFields)}
const selectFields = ${JSON.stringify(selectFields)}
const simpleFields = ${JSON.stringify(simpleFields)}
const configName = '${configName}'
const mainModelName = '${mainModelName}'

const route = useRoute()
const router = useRouter()

/** 当前操作的主模块数据ID */
const resourceId = ref(route.query.id || route.query.resourceId || route.query.courseId || null)
/** 标题字段：优先使用主模块第一个展示字段 */
const titleField = infoFields.length > 0 ? infoFields[0].name : 'title'

const mainInfo = ref({})
const stat = ref({})
const userList = ref([])
const total = ref(0)
const loading = ref(false)
const submitting = ref(false)
const activeStatus = ref('all')
const selectedRows = ref([])
const query = reactive({ page: 1, perPage: 10, nickName: '', userName: '', phonenumber: '', deptName: '', roleName: '' })

const unallocatedCount = computed(() => {
  const allocated = Number(stat.value.allocatedCount || 0)
  const cancelled = Number(stat.value.cancelledCount || 0)
  const all = Number(stat.value.totalCount || 0)
  if (all > 0) {
    return Math.max(all - allocated, 0)
  }
  return cancelled
})

function callService(code, params) {
  return request({ url: '/api/lc/data-service/' + code, method: 'post', data: params || {} })
}

function unwrap(res) {
  if (!res) {
    return []
  }
  if (res.code === 200) {
    if (Array.isArray(res.data)) {
      return res.data
    }
    if (res.data && Array.isArray(res.data.rows)) {
      return res.data.rows
    }
    if (Array.isArray(res.rows)) {
      return res.rows
    }
    if (res.data && typeof res.data === 'object') {
      return [res.data]
    }
  }
  return []
}

function formatValue(value) {
  if (value === null || value === undefined || value === '') {
    return '—'
  }
  return value
}

/** 按组件类型格式化字段值：开关类显示「是/否」 */
function formatFieldValue(field, value) {
  if (value === null || value === undefined || value === '') {
    return '—'
  }
  const component = field && field.componentType ? String(field.componentType) : ''
  if (component === 'switch') {
    const text = String(value).trim().toLowerCase()
    return (text === '1' || text === 'true' || text === 'y' || text === 'yes') ? '是' : '否'
  }
  return value
}

/** 滑块字段（显示为进度条） */
function isSliderField(field) {
  return !!field && field.componentType === 'slider'
}

/** 评分字段（显示为星标） */
function isRateField(field) {
  return !!field && field.componentType === 'rate'
}

/** 滑块百分比：0-100，非法值按 0 处理 */
function sliderPercent(value) {
  const num = Number(value)
  if (isNaN(num)) {
    return 0
  }
  return Math.max(0, Math.min(100, Math.round(num)))
}

/** 评分星标数：0-5，非法值按 0 处理 */
function rateValue(value) {
  const num = Number(value)
  if (isNaN(num)) {
    return 0
  }
  return Math.max(0, Math.min(5, num))
}

/** 简易内容字段的截断长度（字符） */
const TEXT_TRUNCATE_LIMIT = 12

/** 内容是否超过截断长度（超出时悬停以气泡展示完整内容） */
function isLongText(value) {
  return value !== null && value !== undefined && String(value).length > TEXT_TRUNCATE_LIMIT
}

/** 截断内容：超过部分以省略号隐藏 */
function truncateText(value) {
  const text = value === null || value === undefined ? '' : String(value)
  return text.length > TEXT_TRUNCATE_LIMIT ? text.slice(0, TEXT_TRUNCATE_LIMIT) + '…' : text
}

function statusTagType(code) {
  if (code === 'allocated') {
    return 'success'
  }
  if (code === 'cancelled') {
    return 'info'
  }
  return 'warning'
}

async function loadMainInfo() {
  if (!resourceId.value) {
    return
  }
  const rows = unwrap(await callService(MAIN_INFO_CODE, { resourceId: resourceId.value }))
  mainInfo.value = rows[0] || {}
}

async function loadStat() {
  if (!resourceId.value) {
    return
  }
  const rows = unwrap(await callService(STAT_CODE, { resourceId: resourceId.value }))
  stat.value = rows[0] || {}
}

async function loadUserList() {
  if (!resourceId.value) {
    return
  }
  loading.value = true
  try {
    const params = {
      resourceId: resourceId.value,
      page: query.page,
      perPage: query.perPage,
      nickName: query.nickName,
      userName: query.userName,
      phonenumber: query.phonenumber,
      deptName: query.deptName,
      roleName: query.roleName,
      allocStatus: activeStatus.value
    }
    const res = await callService(USER_LIST_CODE, params)
    const rows = unwrap(res)
    userList.value = rows
    if (res && res.data && typeof res.data.total !== 'undefined') {
      total.value = Number(res.data.total || 0)
    } else if (res && typeof res.total !== 'undefined') {
      total.value = Number(res.total || 0)
    } else {
      total.value = rows.length
    }
  } finally {
    loading.value = false
  }
}

function handleQuery() {
  query.page = 1
  loadUserList()
}

function handleReset() {
  query.nickName = ''
  query.userName = ''
  query.phonenumber = ''
  query.deptName = ''
  query.roleName = ''
  activeStatus.value = 'all'
  handleQuery()
}

function setStatus(status) {
  activeStatus.value = status
  handleQuery()
}

function handleSelectionChange(selection) {
  selectedRows.value = selection
}

async function submitAll(code, rows, tip) {
  submitting.value = true
  try {
    for (const row of rows) {
      await callService(code, { resourceId: resourceId.value, userId: row.userId })
    }
    ElMessage.success(tip)
    await Promise.all([loadStat(), loadUserList()])
  } finally {
    submitting.value = false
  }
}

async function handleJoin() {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请先勾选要加入分配的用户')
    return
  }
  await submitAll(JOIN_CODE, selectedRows.value, '加入分配成功')
}

async function handleCancel() {
  const targets = selectedRows.value.filter(r => r.allocStatusCode === 'allocated')
  if (targets.length === 0) {
    ElMessage.warning('请勾选状态为已分配的用户')
    return
  }
  await submitAll(CANCEL_CODE, targets, '取消分配成功')
}

async function handleJoinOne(row) {
  await submitAll(JOIN_CODE, [row], '加入分配成功')
}

async function handleCancelOne(row) {
  await submitAll(CANCEL_CODE, [row], '取消分配成功')
}

function goUserDetail(row) {
  router.push({ path: '/system/user', query: { userName: row.userName } })
}

onMounted(async () => {
  if (!resourceId.value) {
    ElMessage.warning('未获取到资源数据ID，请在资源数据列表中打开本页面')
    return
  }
  await Promise.all([loadMainInfo(), loadStat()])
  await loadUserList()
})
</script>

<style scoped>
.ra-workbench {
  height: calc(100vh - 120px);
  display: flex;
  flex-direction: column;
  background: #f0f2f5;
  padding: 12px;
  box-sizing: border-box;
}
.ra-banner {
  flex-shrink: 0;
  min-height: 100px;
  background: #fff;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  padding: 16px 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-left: 4px solid #409eff;
}
.ra-title {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
}
.ra-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  font-size: 13px;
  color: #606266;
}
.ra-meta-item {
  display: inline-flex;
  align-items: baseline;
  gap: 6px;
}
.ra-meta-label {
  color: #909399;
}
.ra-meta-value {
  color: #303133;
  font-weight: 500;
}
/* 滑块字段：进度条（外层灰条 100%，内层彩条按字段值百分比） */
.ra-slider {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}
.ra-slider-bar {
  display: inline-block;
  width: 100px;
  height: 8px;
  border-radius: 4px;
  background: #ebeef5;
  overflow: hidden;
}
.ra-slider-fill {
  display: block;
  height: 100%;
  border-radius: 4px;
  background: #409eff;
  transition: width 0.3s;
}
.ra-slider-text {
  font-size: 12px;
  color: #606266;
  min-width: 34px;
}
.ra-banner-right {
  display: flex;
  gap: 28px;
}
.ra-select-item {
  text-align: center;
  min-width: 90px;
  max-width: 220px;
}
.ra-select-value {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  word-break: break-all;
}
.ra-select-label {
  font-size: 13px;
  color: #909399;
  margin-top: 4px;
}
.ra-stat {
  text-align: center;
  min-width: 90px;
}
.ra-stat-value {
  font-size: 28px;
  font-weight: 700;
  color: #409eff;
  line-height: 1.2;
}
.ra-stat-cancel {
  color: #909399;
}
.ra-stat-label {
  font-size: 13px;
  color: #909399;
  margin-top: 4px;
}
.ra-body {
  flex: 1;
  display: flex;
  gap: 12px;
  margin-top: 12px;
  overflow: hidden;
}
.ra-left {
  width: 24%;
  min-width: 220px;
  background: #fff;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  padding: 16px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  gap: 16px;
  overflow-y: auto;
}
.ra-op-buttons {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.ra-op-buttons .el-button {
  width: 100%;
  margin-left: 0;
}
.ra-status-cards {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.ra-status-card {
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 12px;
  cursor: pointer;
  transition: all 0.2s;
  text-align: center;
}
.ra-status-card:hover {
  border-color: #c6e2ff;
  background: #f5f9ff;
}
.ra-status-card.active {
  border-color: #409eff;
  background: #ecf5ff;
  box-shadow: 0 0 6px rgba(64, 158, 255, 0.25);
}
.ra-status-count {
  font-size: 22px;
  font-weight: 700;
  color: #303133;
}
.ra-status-label {
  font-size: 13px;
  color: #606266;
  margin-top: 4px;
}
.ra-right {
  flex: 1;
  background: #fff;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  padding: 12px 16px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.ra-query-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  margin-bottom: 12px;
  flex-shrink: 0;
}
.ra-query-item {
  width: 150px;
}
.ra-table-wrap {
  flex: 1;
  overflow: hidden;
}
.ra-pagination {
  flex-shrink: 0;
  display: flex;
  justify-content: flex-end;
  padding-top: 10px;
}
</style>`
}
