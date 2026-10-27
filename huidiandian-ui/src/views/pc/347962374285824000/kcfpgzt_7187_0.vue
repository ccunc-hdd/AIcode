<template>
  <div class="kcfpgzt-page">
    <!-- 顶部通栏区：90px 紧凑通栏 -->
    <div class="top-bar">
      <div class="top-line1">
        <el-link type="primary" :underline="false" class="room-title" @click="goRoomDetail">
          {{ room.title || '--' }}
        </el-link>
        <div class="assign-count">
          已分配 <span class="count-num">{{ assignedCount }}</span> 人
        </div>
      </div>
      <div class="top-line2">
        <span class="meta-item">考场编号：{{ room.kcbh || '--' }}</span>
        <span class="meta-item">考试类型：{{ kcTypeLabel(room.category_id) }}</span>
        <span class="meta-item">考试时长：{{ showVal(room.kssc) !== '--' ? room.kssc + ' 分钟' : '--' }}</span>
        <span class="meta-item">开始时间：{{ fmtTime(room.kssj) }}</span>
        <span class="meta-item">结束时间：{{ fmtTime(room.jssj) }}</span>
        <span class="meta-item">及格分数：{{ showVal(room.jgfz) }}</span>
        <span class="meta-item">总分：{{ showVal(room.zgfz) }}</span>
      </div>
    </div>

    <!-- 主体两栏 -->
    <div class="main-row">
      <!-- 左侧操作面板区 -->
      <div class="left-panel">
        <div class="panel-title">分配操作</div>
        <div class="op-btn" @click="handleAssign">加入分配</div>
        <div class="op-btn" @click="handleCancelAssign">取消分配</div>
        <div class="op-btn" @click="openImport">批量导入分配</div>
        <div class="op-btn" @click="handleExport">导出分配记录</div>
        <div class="panel-title view-title">视图切换</div>
        <div class="op-btn" :class="{ active: assignStatus === 'assigned' }" @click="switchView('assigned')">已分配</div>
        <div class="op-btn" :class="{ active: assignStatus === 'unassigned' }" @click="switchView('unassigned')">未分配</div>
        <div class="op-btn" :class="{ active: assignStatus === '' }" @click="switchView('')">全部用户</div>
      </div>

      <!-- 右侧：查询条件行 + 用户列表 -->
      <div class="right-area">
        <!-- 查询条件行 -->
        <div class="query-row">
          <el-input
            v-model="query.nickName"
            placeholder="请输入用户姓名"
            clearable
            class="query-item"
            @keyup.enter="handleQuery"
          />
          <el-select
            v-model="query.deptId"
            placeholder="请选择部门名称"
            clearable
            class="query-item"
          >
            <el-option label="全部部门名称" value="" />
            <el-option
              v-for="d in deptOptions"
              :key="String(d.id)"
              :label="d.name"
              :value="String(d.id)"
            />
          </el-select>
          <el-select
            v-model="assignStatus"
            placeholder="请选择分配状态"
            clearable
            class="query-item"
          >
            <el-option label="全部分配状态" value="" />
            <el-option label="已分配" value="assigned" />
            <el-option label="未分配" value="unassigned" />
            <el-option label="已取消分配" value="canceled" />
          </el-select>
          <div class="query-btns">
            <el-button type="primary" @click="handleQuery">查询</el-button>
            <el-button @click="resetQuery">重置</el-button>
            <el-button @click="queryDrawerVisible = true">高级查询</el-button>
          </div>
        </div>

        <!-- 用户列表卡片 -->
        <div class="user-card">
          <div class="user-card-body list-body" v-loading="loading">
            <el-table
              ref="tableRef"
              :data="userRows"
              class="user-table"
              @selection-change="onSelectionChange"
            >
              <el-table-column type="selection" width="44" />
              <el-table-column label="用户姓名" min-width="120">
                <template #default="{ row }">
                  <el-link type="primary" :underline="false" @click="goUserDetail(row)">
                    {{ row.nickName || row.userName || '--' }}
                  </el-link>
                </template>
              </el-table-column>
              <el-table-column prop="userName" label="用户名" min-width="110" show-overflow-tooltip />
              <el-table-column prop="deptName" label="部门名称" min-width="130" show-overflow-tooltip>
                <template #default="{ row }">{{ row.deptName || '--' }}</template>
              </el-table-column>
              <el-table-column prop="phonenumber" label="联系电话" min-width="120">
                <template #default="{ row }">{{ row.phonenumber || '--' }}</template>
              </el-table-column>
              <el-table-column label="分配状态" width="110" fixed="right">
                <template #default="{ row }">
                  <el-tag :type="statusType(row)" size="small">{{ statusText(row) }}</el-tag>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </div>
      </div>
    </div>

    <!-- 批量导入分配对话框 -->
    <el-dialog
      v-model="importVisible"
      title="批量导入分配"
      width="480px"
      :close-on-click-modal="false"
    >
      <div class="import-tip">
        <p>1. 请先下载分配导入模板，按模板填写用户后上传。</p>
        <p>2. 模板中「用户ID」为系统用户ID，须与平台用户一致。</p>
        <p>3. 文件内记录将写入当前考场（考场ID：{{ idVal }}），重复有效分配记录将自动忽略。</p>
      </div>
      <div class="import-actions">
        <el-button @click="downloadTemplate">下载模板</el-button>
        <el-upload
          :action="importAction"
          :show-file-list="false"
          :on-success="onImportSuccess"
          :on-error="onImportError"
          accept=".xlsx,.xls"
        >
          <el-button type="primary">选择文件上传</el-button>
        </el-upload>
      </div>
      <template #footer>
        <el-button @click="importVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 高级查询抽屉 -->
    <el-drawer v-model="queryDrawerVisible" title="高级查询" size="380px" append-to-body>
      <el-form label-width="80px" label-position="left">
        <el-form-item label="用户姓名">
          <el-input v-model="query.nickName" placeholder="请输入用户姓名" clearable />
        </el-form-item>
        <el-form-item label="部门名称">
          <el-select v-model="query.deptId" placeholder="请选择部门名称" clearable class="full-w">
            <el-option label="全部部门名称" value="" />
            <el-option v-for="d in deptOptions" :key="String(d.id)" :label="d.name" :value="String(d.id)" />
          </el-select>
        </el-form-item>
        <el-form-item label="分配状态">
          <el-select v-model="assignStatus" placeholder="请选择分配状态" clearable class="full-w">
            <el-option label="全部分配状态" value="" />
            <el-option label="已分配" value="assigned" />
            <el-option label="未分配" value="unassigned" />
            <el-option label="已取消分配" value="canceled" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQueryFromDrawer">查询</el-button>
          <el-button @click="resetQueryFromDrawer">重置</el-button>
        </el-form-item>
      </el-form>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()

const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id')
  if (appId && !path.startsWith('/app/')) return `/app/${appId}${path}`
  return path
}
const baseApi = window.__HC_BASE_API__ || ''

const idVal = String(route.query.id || '').split(',')[0] || ''
const roomId = idVal

// ---------------- 顶部考场概要 ----------------
const room = ref({})
const assignedCount = ref(0)

const KC_TYPE_MAP = {
  '349366998116995072': '正式考试',
  '349366998129577984': '模拟考试',
  '349366998137966592': '练习模式',
  '349366998142160896': '竞赛模式'
}
const kcTypeLabel = (v) => {
  if (v === null || v === undefined || v === '') return '--'
  return KC_TYPE_MAP[v] || v
}
const showVal = (v) => (v === null || v === undefined || v === '') ? '--' : v
const fmtTime = (v) => {
  if (v === null || v === undefined || v === '') return '--'
  return String(v).replace('T', ' ').slice(0, 19)
}

const loadRoom = async () => {
  if (!roomId) return
  try {
    const res = await request({
      url: '/api/lc/data-service/api_kcfpgzt_room_info',
      method: 'post',
      data: { roomId }
    })
    if (res && res.code === 200) {
      room.value = (res.data && res.data[0]) || {}
    } else {
      ElMessage.error((res && res.msg) || '考场信息加载失败')
    }
  } catch (e) {
    ElMessage.error('考场信息加载失败')
  }
}

const loadStats = async () => {
  if (!roomId) return
  try {
    const res = await request({
      url: '/api/lc/data-service/api_kcfpgzt_stats',
      method: 'post',
      data: { roomId }
    })
    if (res && res.code === 200) {
      assignedCount.value = Number((res.data && res.data[0] && res.data[0].cnt) || 0)
    }
  } catch (e) {
    assignedCount.value = 0
  }
}

// ---------------- 当前操作用户 ----------------
const currentUser = reactive({ id: null, deptId: null, unitId: null })
const loadCurrentUser = async () => {
  try {
    const res = await request({ url: '/getInfo', method: 'get' })
    const body = (res && res.data && typeof res.data === 'object' && res.data.code !== undefined) ? res.data : res
    const info = (body && body.data) || body || {}
    const u = info.user || info
    currentUser.id = u.userId ?? u.id ?? null
    currentUser.deptId = u.deptId ?? u.dept_id ?? null
    currentUser.unitId = u.unitId ?? u.unit_id ?? null
  } catch (e) {
    // 匿名/会话异常时保持空，写库字段置空由库容错
  }
}

// ---------------- 部门下拉 ----------------
const deptOptions = ref([])
const loadDeptOptions = async () => {
  try {
    const res = await request({ url: '/system/dept/list', method: 'get' })
    const arr = (res && res.data) || []
    const list = Array.isArray(arr) ? arr : []
    deptOptions.value = list
      .map(d => ({ id: d.id ?? d.deptId, name: d.deptName ?? d.dept_name }))
      .filter(d => d.id !== null && d.id !== undefined)
  } catch (e) {
    deptOptions.value = []
  }
}

// ---------------- 用户列表与筛选 ----------------
const query = reactive({ nickName: '', deptId: '' })
const assignStatus = ref('unassigned')
const queryDrawerVisible = ref(false)
const userRows = ref([])
const loading = ref(false)
const tableRef = ref(null)
const currentSelection = ref([])

const loadUsers = async () => {
  if (!roomId) return
  loading.value = true
  try {
    const res = await request({
      url: '/api/lc/data-service/api_kcfpgzt_user_list',
      method: 'post',
      data: {
        roomId: String(roomId),
        nickName: query.nickName || '',
        deptId: query.deptId ? String(query.deptId) : null,
        assignStatus: assignStatus.value || ''
      }
    })
    if (res && res.code === 200) {
      userRows.value = res.data || []
    } else {
      ElMessage.error((res && res.msg) || '用户列表加载失败')
    }
  } catch (e) {
    ElMessage.error('用户列表加载失败')
  } finally {
    loading.value = false
  }
}

const statusText = (row) => {
  if (Number(row.hasValid) === 1) return '已分配'
  if (Number(row.hasCancel) === 1) return '已取消分配'
  return '未分配'
}
const statusType = (row) => {
  const s = statusText(row)
  if (s === '已分配') return 'success'
  if (s === '已取消分配') return 'warning'
  return 'info'
}

const handleQuery = () => {
  loadUsers()
}
const resetQuery = () => {
  query.nickName = ''
  query.deptId = ''
  assignStatus.value = ''
  loadUsers()
}
const switchView = (v) => {
  assignStatus.value = v
  loadUsers()
}

const handleQueryFromDrawer = () => {
  queryDrawerVisible.value = false
  loadUsers()
}
const resetQueryFromDrawer = () => {
  query.nickName = ''
  query.deptId = ''
  assignStatus.value = ''
  queryDrawerVisible.value = false
  loadUsers()
}

const onSelectionChange = (sel) => {
  currentSelection.value = sel || []
}

// ---------------- 加入分配 ----------------
const handleAssign = async () => {
  if (!currentSelection.value.length) {
    ElMessage.warning('请先勾选用户')
    return
  }
  const dupRows = currentSelection.value.filter(r => Number(r.hasValid) === 1)
  const targetRows = currentSelection.value.filter(r => Number(r.hasValid) !== 1)
  if (!targetRows.length) {
    ElMessage.warning('勾选的用户均已分配，请选择未分配或已取消分配的用户')
    return
  }
  let ok = 0
  const failed = []
  for (const row of targetRows) {
    try {
      const res = await request({
        url: '/api/lc/data-service/api_kcfpgzt_assign',
        method: 'post',
        data: {
          roomId: String(roomId),
          userId: String(row.uid),
          creatorId: currentUser.id,
          creatorDeptId: currentUser.deptId,
          creatorUnitId: currentUser.unitId
        }
      })
      if (res && res.code === 200 && Number(res.data) >= 1) {
        ok++
      } else {
        failed.push(row.nickName || row.userName || String(row.uid))
      }
    } catch (e) {
      failed.push(row.nickName || row.userName || String(row.uid))
    }
  }
  let msg = ''
  if (ok > 0) msg += `成功分配 ${ok} 名用户`
  if (dupRows.length) msg += (msg ? '；' : '') + `${dupRows.length} 名用户已存在有效分配记录，已跳过`
  if (failed.length) msg += (msg ? '；' : '') + `${failed.length} 名用户分配未成功`
  if (ok > 0 || failed.length || dupRows.length) {
    ElMessage({ type: ok > 0 ? 'success' : 'warning', message: msg || '未产生有效分配' })
    if (tableRef.value) tableRef.value.clearSelection()
    loadUsers()
    loadStats()
  }
}

// ---------------- 取消分配 ----------------
const handleCancelAssign = () => {
  if (!currentSelection.value.length) {
    ElMessage.warning('请先勾选用户')
    return
  }
  const validRows = currentSelection.value.filter(r => Number(r.hasValid) === 1)
  if (!validRows.length) {
    ElMessage.warning('勾选的用户中没有已分配记录，无需取消分配')
    return
  }
  ElMessageBox.confirm(
    `确认取消勾选的 ${validRows.length} 名用户的分配吗？取消后保留历史记录，可在「已取消分配」中查看。`,
    '取消分配',
    { type: 'warning', confirmButtonText: '确认取消', cancelButtonText: '再想想' }
  ).then(async () => {
    const ids = validRows.map(r => r.validId).filter(v => v !== null && v !== undefined).join(',')
    if (!ids) {
      ElMessage.warning('所选记录的分配标识缺失，无法取消')
      return
    }
    try {
      const res = await request({ url: `/lowCode/data/lc_kskcfp/${ids}`, method: 'delete' })
      if (res && res.code === 200) {
        ElMessage.success('取消分配成功')
        if (tableRef.value) tableRef.value.clearSelection()
        loadUsers()
        loadStats()
      } else {
        ElMessage.error((res && res.msg) || '取消分配失败')
      }
    } catch (e) {
      ElMessage.error('取消分配失败')
    }
  }).catch(() => {})
}

// ---------------- 批量导入分配 ----------------
const importVisible = ref(false)
const importAction = computed(() => `${baseApi}/lowCode/data/lc_kskcfp/import?roomId=${roomId}`)

const openImport = () => {
  importVisible.value = true
}
const downloadTemplate = () => {
  window.open(`${baseApi}/lowCode/data/lc_kskcfp/importTemplate`)
}
const onImportSuccess = (response) => {
  if (response && response.code === 200) {
    ElMessage.success('导入成功，已刷新分配数据')
    importVisible.value = false
    loadUsers()
    loadStats()
  } else {
    ElMessage.error((response && response.msg) || '导入失败，请检查模板内容')
  }
}
const onImportError = () => {
  ElMessage.error('导入失败，请检查文件后重试')
}

// ---------------- 导出分配记录 ----------------
const handleExport = () => {
  if (!roomId) return
  const q = []
  q.push('roomId=' + encodeURIComponent(roomId))
  q.push('assignStatus=' + encodeURIComponent(assignStatus.value || ''))
  q.push('nickName=' + encodeURIComponent(query.nickName || ''))
  if (query.deptId) q.push('deptId=' + encodeURIComponent(query.deptId))
  window.open(`${baseApi}/lowCode/data/lc_kskcfp/export?${q.join('&')}`)
}

// ---------------- 页面链接 ----------------
const goRoomDetail = () => {
  if (!roomId) return
  router.push(getRoutePath(`/dynamic/lc_kcgl/zxkskcglxqy_2725_1?id=${roomId}&mode=view`))
}
const goUserDetail = (row) => {
  if (!row || !row.uid) return
  router.push(getRoutePath(`/dynamic/sys_user/form?id=${row.uid}&mode=view`))
}

onMounted(async () => {
  if (!roomId) {
    ElMessage.warning('缺少考场ID参数，无法加载考场分配工作台')
    return
  }
  loadCurrentUser()
  loadDeptOptions()
  loadRoom()
  loadStats()
  loadUsers()
})
</script>

<style scoped>
.kcfpgzt-page {
  height: 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  box-sizing: border-box;
  background: #f0f2f5;
  padding: 10px;
}

/* 顶部通栏 */
.top-bar {
  height: 90px;
  flex: none;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  padding: 14px 20px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}
.top-line1 {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.room-title {
  font-size: 18px;
  font-weight: 600;
}
.assign-count {
  font-size: 14px;
  color: #606266;
}
.count-num {
  color: #f56c6c;
  font-size: 24px;
  font-weight: 700;
  margin: 0 2px;
}
.top-line2 {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 24px;
  font-size: 13px;
  color: #303133;
}
.meta-item {
  color: #606266;
}

/* 主体两栏 */
.main-row {
  flex: 1;
  min-height: 0;
  display: flex;
  margin-top: 10px;
}

/* 左侧操作面板 */
.left-panel {
  flex: none;
  width: 132px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  padding: 12px 10px;
  box-sizing: border-box;
  overflow-y: auto;
}
.panel-title {
  font-size: 13px;
  color: #909399;
  margin: 6px 2px 8px;
  font-weight: 600;
}
.view-title {
  margin-top: 18px;
}
.op-btn {
  margin-bottom: 10px;
  padding: 10px 4px;
  text-align: center;
  font-size: 13px;
  color: #303133;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.06);
  cursor: pointer;
  transition: all 0.2s;
  user-select: none;
}
.op-btn:hover {
  color: #409eff;
  border-color: #409eff;
}
.op-btn.active {
  color: #fff;
  background: #409eff;
  border-color: #409eff;
}

/* 右侧 */
.right-area {
  flex: 1;
  min-width: 0;
  margin-left: 10px;
  display: flex;
  flex-direction: column;
  min-height: 0;
}
.query-row {
  flex: none;
  display: flex;
  align-items: center;
  gap: 10px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  padding: 10px 12px;
  box-sizing: border-box;
}
.query-item {
  width: 170px;
}
.query-btns {
  display: flex;
  gap: 8px;
}

.user-card {
  flex: 1;
  min-height: 0;
  margin-top: 10px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  padding: 4px 6px 6px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
}
.user-card-body {
  flex: 1;
  min-height: 0;
  overflow: auto;
}
.user-table {
  width: 100%;
}

.import-tip {
  font-size: 13px;
  color: #606266;
  line-height: 1.6;
  background: #f5f7fa;
  border-radius: 6px;
  padding: 10px 12px;
  margin-bottom: 12px;
}
.import-tip p {
  margin: 0;
}
.import-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}
.full-w {
  width: 100%;
}
</style>
