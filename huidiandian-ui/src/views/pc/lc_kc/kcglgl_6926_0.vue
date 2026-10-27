<template>
  <div class="app-container">
    <el-container>
      <!-- 左侧区域：课程分类卡片树 -->
      <el-aside width="240px" class="left-aside">
        <div class="tree-card">
          <el-tree
            :data="categoryTreeData"
            :props="{ label: 'label', value: 'value', children: 'children' }"
            node-key="value"
            highlight-current
            default-expand-all
            @node-click="handleTreeNodeClick"
            class="filter-tree"
          />
        </div>
      </el-aside>

      <el-main class="right-main">
        <!-- 右侧查询条件区域 -->
        <el-form :inline="true" :model="queryParams" class="search-form">
          <el-form-item>
            <el-input v-model="queryParams.title" placeholder="请输入课程名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item>
            <el-select v-model="queryParams.category_id" placeholder="请选择课程分类" clearable>
              <el-option label="全部" value="" />
              <el-option v-for="item in categoryOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
              <el-option label="全部" value="" />
              <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-select v-model="queryParams.audit_state" placeholder="请选择审核状态" clearable>
              <el-option label="全部" value="" />
              <el-option v-for="item in auditStateOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </el-form>

        <!-- 操作按钮区域 -->
        <div class="action-bar">
          <el-button type="primary" @click="handleQuery">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
          <el-button @click="openAdvanced">高级查询</el-button>
          <el-button type="success" @click="openDetail('add')">添加</el-button>
          <el-button type="warning" :disabled="selectedRows.length !== 1" @click="openDetail('edit')">修改</el-button>
          <el-button type="info" :disabled="selectedRows.length !== 1" @click="openDetail('view')">查看</el-button>
          <el-button type="primary" @click="handleImport">导入</el-button>
          <el-button type="primary" @click="handleExport">导出</el-button>
          <el-button type="success" :disabled="selectedRows.length === 0" @click="handleBatchStatus('上架')">上架</el-button>
          <el-button type="danger" :disabled="selectedRows.length === 0" @click="handleBatchStatus('下架')">下架</el-button>
          <el-button type="success" :disabled="selectedRows.length === 0" @click="handleBatchAudit('通过')">审核通过</el-button>
          <el-button type="danger" :disabled="selectedRows.length === 0" @click="handleBatchAudit('驳回')">审核驳回</el-button>
          <el-button type="warning" :disabled="selectedRows.length !== 1" @click="handleAllocate">课程分配</el-button>
          <el-button type="primary" :disabled="selectedRows.length !== 1" @click="handleCourseMake">课程制作</el-button>
        </div>

        <!-- 数据分页列表区域 -->
        <div class="table-wrapper">
          <el-table
            :data="dataList"
            v-loading="loading"
            @selection-change="handleSelectionChange"
            style="width: 100%"
          >
            <el-table-column type="selection" width="55" align="center" />
            <el-table-column type="index" label="序号" width="80" align="center" />
            <el-table-column prop="title" label="课程名称" min-width="200" show-overflow-tooltip>
              <template #default="scope">
                <el-link type="primary" @click="openDetail('view', scope.row)">{{ scope.row.title }}</el-link>
              </template>
            </el-table-column>
            <el-table-column label="课程分类" width="120" align="center" show-overflow-tooltip>
              <template #default="scope">{{ scope.row.category_idName || '-' }}</template>
            </el-table-column>
            <el-table-column label="课程时长" width="100" align="center">
              <template #default="scope">{{ scope.row.duration }}</template>
            </el-table-column>
            <el-table-column label="收费方式" width="100" align="center">
              <template #default="scope">
                <el-tag :type="getChargeTagType(scope.row.charge_typeName)">{{ scope.row.charge_typeName || '-' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100" align="center">
              <template #default="scope">
                <el-tag :type="getStatusTagType(scope.row.statusName)">{{ scope.row.statusName || '-' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="审核状态" width="100" align="center">
              <template #default="scope">
                <el-tag :type="getAuditTagType(scope.row.audit_stateName)">{{ scope.row.audit_stateName || '-' }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <div class="pagination-wrapper">
          <el-pagination
            v-model:current-page="queryParams.pageNum"
            v-model:page-size="queryParams.pageSize"
            :total="total"
            :page-sizes="[10, 20, 50, 100]"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="getList"
            @current-change="getList"
          />
        </div>
      </el-main>
    </el-container>
  </div>

  <!-- 高级查询抽屉 -->
  <el-drawer v-model="drawerVisible" title="高级查询" direction="rtl" size="30%">
    <el-form :model="queryParams" label-width="100px">
      <el-form-item label="课程名称">
        <el-input v-model="queryParams.title" placeholder="请输入课程名称" clearable />
      </el-form-item>
      <el-form-item label="课程编号">
        <el-input v-model="queryParams.course_no" placeholder="请输入课程编号" clearable />
      </el-form-item>
      <el-form-item label="课程分类">
        <el-tree-select
          v-model="queryParams.category_id"
          :data="categoryTreeData"
          :props="{ label: 'label', value: 'value', children: 'children' }"
          node-key="value"
          check-strictly
          :render-after-expand="false"
          placeholder="请选择课程分类"
          clearable
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item label="收费方式">
        <el-select v-model="queryParams.charge_type" placeholder="请选择收费方式" clearable style="width: 100%">
          <el-option label="全部" value="" />
          <el-option v-for="item in chargeTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable style="width: 100%">
          <el-option label="全部" value="" />
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="审核状态">
        <el-select v-model="queryParams.audit_state" placeholder="请选择审核状态" clearable style="width: 100%">
          <el-option label="全部" value="" />
          <el-option v-for="item in auditStateOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="讲师">
        <el-input v-model="queryParams.teacher" placeholder="请输入讲师" clearable />
      </el-form-item>
      <el-form-item label="负责人">
        <el-input v-model="queryParams.principal" placeholder="请输入负责人" clearable />
      </el-form-item>
      <el-form-item label="难度等级">
        <el-input-number v-model="queryParams.diff_level" :min="1" :max="5" placeholder="难度等级" style="width: 100%" />
      </el-form-item>
      <el-form-item label="是否公开">
        <el-select v-model="queryParams.is_pub" placeholder="请选择是否公开" clearable style="width: 100%">
          <el-option label="是" value="1" />
          <el-option label="否" value="0" />
        </el-select>
      </el-form-item>
      <el-form-item label="创建时间">
        <el-date-picker
          v-model="createTimeRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item label="有效期起">
        <el-date-picker v-model="queryParams.valid_start" type="date" value-format="YYYY-MM-DD" placeholder="选择开始日期" style="width: 100%" />
      </el-form-item>
      <el-form-item label="有效期止">
        <el-date-picker v-model="queryParams.valid_end" type="date" value-format="YYYY-MM-DD" placeholder="选择结束日期" style="width: 100%" />
      </el-form-item>
    </el-form>
    <div class="drawer-footer">
      <el-button type="primary" @click="handleAdvancedSearch">查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
    </div>
  </el-drawer>

  <!-- 导入弹窗 -->
  <el-dialog v-model="importVisible" title="导入课程数据" width="500px" append-to-body>
    <el-upload
      :action="importAction"
      :headers="uploadHeaders"
      accept=".xlsx, .xls"
      :show-file-list="false"
      :on-success="handleImportSuccess"
      :on-error="handleImportError"
    >
      <el-button type="primary">选择 Excel 文件上传</el-button>
    </el-upload>
    <template #footer>
      <el-button @click="importVisible = false">关闭</el-button>
    </template>
  </el-dialog>

  <!-- 详情（添加/修改/查看）模态窗口：iframe 加载同模块详情页 -->
  <el-dialog
    v-model="detailVisible"
    :title="detailTitle"
    width="90%"
    top="5vh"
    append-to-body
  >
    <div class="detail-frame-wrap">
      <iframe v-if="detailUrl" :src="detailUrl" class="detail-frame" />
    </div>
    <template #footer>
      <el-button @click="detailVisible = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

// 业务模型表（课程管理）
const tableName = 'lc_kc'
// 同模块「课程管理详情页」编码（注册路由 /dynamic/lc_kc/kcglxqy_6926_1）；添加/修改/查看经 iframe 加载
const DETAIL_PAGE_CODE = 'kcglxqy_6926_1'
// 课程分配工作台路由（归属课程管理分类，注册路由 /dynamic/<分类>/kcfpgzt_8150_0）
const ALLOCATE_PAGE_PATH = '/dynamic/347962374252269568/kcfpgzt_8150_0'
// 课程设计制作工作台路由（归属课程管理分类，注册路由 /dynamic/<分类>/kcsjzzgzt_9836_0）
const WORKBENCH_PAGE_PATH = '/dynamic/347962374252269568/kcsjzzgzt_9836_0'

const loading = ref(false)
const dataList = ref([])
const total = ref(0)
const selectedRows = ref([])
const drawerVisible = ref(false)
const importVisible = ref(false)

// 详情模态窗口
const detailVisible = ref(false)
const detailMode = ref('view')
const detailId = ref('')
const detailUrl = ref('')
const detailTitle = computed(() => {
  const map = { add: '添加课程', edit: '修改课程', view: '查看课程' }
  return map[detailMode.value] || '课程详情'
})

// 导入（数据导入，非附件上传）；原生 el-upload 须加 __HC_BASE_API__ 前缀
const baseApi = (typeof window !== 'undefined' && window.__HC_BASE_API__) || ''
const importAction = `${baseApi}/lowCode/data/${tableName}/import`
const uploadHeaders = (() => {
  const appId = (typeof sessionStorage !== 'undefined' && sessionStorage.getItem('App-Id')) || ''
  const headers = {}
  if (appId) headers['X-App-Id'] = appId
  return headers
})()

// 查询参数（默认四个条件 + 高级查询扩展条件）
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  title: '',
  category_id: '',
  status: '',
  audit_state: '',
  course_no: '',
  charge_type: '',
  teacher: '',
  principal: '',
  diff_level: null,
  is_pub: '',
  valid_start: '',
  valid_end: ''
})

const createTimeRange = ref([])

// 字典选项
const statusOptions = ref([])
const auditStateOptions = ref([])
const chargeTypeOptions = ref([])
const categoryOptions = ref([])
const categoryTreeData = ref([])

// 加载字典选项（兼容「已剥根」与「仍带根节点」两种返回结构）
const loadDictOptions = async (columnName) => {
  const res = await request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: `${tableName}_${columnName}` }
  })
  if (res && res.code === 200) {
    const data = (res.data && res.data[0] && res.data[0].children) ? res.data[0].children : (res.data || [])
    return data.map((item) => ({ label: item.label, value: item.id }))
  }
  return []
}

// 加载课程分类树（左侧树与分类下拉共用）
const loadCategoryTree = async () => {
  const res = await request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'lc_kc_category_id' }
  })
  if (res && res.code === 200) {
    const data = res.data || []
    const children = data.map((item) => ({ label: item.label, value: item.id }))
    categoryTreeData.value = [{ label: '全部课程分类', value: 0, children }]
    categoryOptions.value = children
  }
}

// 列表查询
const getList = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize,
      title: queryParams.title || undefined,
      course_no: queryParams.course_no || undefined,
      category_id: queryParams.category_id || undefined,
      charge_type: queryParams.charge_type || undefined,
      status: queryParams.status || undefined,
      audit_state: queryParams.audit_state || undefined,
      teacher: queryParams.teacher || undefined,
      principal: queryParams.principal || undefined,
      diff_level: (queryParams.diff_level === null || queryParams.diff_level === '') ? undefined : queryParams.diff_level,
      is_pub: queryParams.is_pub || undefined,
      valid_start: queryParams.valid_start || undefined,
      valid_end: queryParams.valid_end || undefined
    }
    if (createTimeRange.value && createTimeRange.value.length === 2) {
      params.create_time_start = createTimeRange.value[0]
      params.create_time_end = createTimeRange.value[1]
    }
    const res = await request({ url: '/api/lc/data-service/api_kcgl_list', method: 'post', data: params })
    if (res && res.code === 200 && res.data) {
      dataList.value = res.data.rows || []
      total.value = res.data.total || 0
    } else {
      dataList.value = []
      total.value = 0
    }
  } catch (e) {
    ElMessage.error((e && e.message) || '列表加载失败')
  } finally {
    loading.value = false
  }
}

// 查询 / 重置
const handleQuery = () => {
  queryParams.pageNum = 1
  getList()
}

const resetQuery = () => {
  queryParams.title = ''
  queryParams.category_id = ''
  queryParams.status = ''
  queryParams.audit_state = ''
  queryParams.course_no = ''
  queryParams.charge_type = ''
  queryParams.teacher = ''
  queryParams.principal = ''
  queryParams.diff_level = null
  queryParams.is_pub = ''
  queryParams.valid_start = ''
  queryParams.valid_end = ''
  createTimeRange.value = []
  queryParams.pageNum = 1
  getList()
}

// 左侧分类树节点点击
const handleTreeNodeClick = (data) => {
  queryParams.category_id = data.value === 0 ? '' : data.value
  handleQuery()
}

// 高级查询
const openAdvanced = () => {
  drawerVisible.value = true
}

const handleAdvancedSearch = () => {
  drawerVisible.value = false
  handleQuery()
}

// 列表勾选
const handleSelectionChange = (rows) => {
  selectedRows.value = rows
}

// 添加 / 修改 / 查看 —— 打开详情页模态窗口（iframe 加载同模块详情页）
const openDetail = (mode, row) => {
  if (mode === 'edit' || mode === 'view') {
    const target = row || selectedRows.value[0]
    if (!target) {
      ElMessage.warning('请选择一条记录')
      return
    }
    detailId.value = target.id
  } else {
    detailId.value = ''
  }
  detailMode.value = mode
  const pathname = window.location.pathname
  const base = pathname.slice(0, pathname.lastIndexOf('/'))
  detailUrl.value = `${window.location.origin}${base}/${DETAIL_PAGE_CODE}?id=${detailId.value}&mode=${mode}`
  detailVisible.value = true
}

// 标签颜色（基于字典文本）
const getChargeTagType = (name) => {
  if (name === '付费') return 'danger'
  if (name === '限时免费') return 'warning'
  return 'success'
}

const getStatusTagType = (name) => {
  if (name === '上架') return 'success'
  if (name === '下架') return 'info'
  return 'warning'
}

const getAuditTagType = (name) => {
  if (name === '通过') return 'success'
  if (name === '驳回') return 'danger'
  return 'warning'
}

// 从字典选项按 label 取 value
const findDictValue = (options, label) => {
  const found = options.value.find((item) => item.label === label)
  return found ? found.value : null
}

// 批量更新（走模型通用批量修改接口）
const batchUpdate = async (payload) => {
  const idList = selectedRows.value.map((row) => ({ id: row.id, ...payload }))
  return request({ url: `/lowCode/data/${tableName}/batch`, method: 'put', data: idList })
}

// 批量上架 / 下架
const handleBatchStatus = (label) => {
  if (!selectedRows.value.length) {
    ElMessage.warning('请选择至少一条记录')
    return
  }
  const statusId = findDictValue(statusOptions, label)
  if (!statusId) {
    ElMessage.warning('未找到状态字典项')
    return
  }
  ElMessageBox.confirm(`确认对选中的 ${selectedRows.value.length} 条数据执行「${label}」操作吗？`, '提示', { type: 'warning' })
    .then(async () => {
      const res = await batchUpdate({ status: statusId })
      if (res && res.code === 200) {
        ElMessage.success('操作成功')
        getList()
      } else {
        ElMessage.error((res && res.msg) || '操作失败')
      }
    })
    .catch(() => {})
}

// 批量审核通过 / 驳回
const handleBatchAudit = (label) => {
  if (!selectedRows.value.length) {
    ElMessage.warning('请选择至少一条记录')
    return
  }
  const auditId = findDictValue(auditStateOptions, label)
  if (!auditId) {
    ElMessage.warning('未找到审核状态字典项')
    return
  }
  ElMessageBox.confirm(`确认对选中的 ${selectedRows.value.length} 条数据执行「审核${label}」操作吗？`, '提示', { type: 'warning' })
    .then(async () => {
      const res = await batchUpdate({ audit_state: auditId })
      if (res && res.code === 200) {
        ElMessage.success('操作成功')
        getList()
      } else {
        ElMessage.error((res && res.msg) || '操作失败')
      }
    })
    .catch(() => {})
}

// 课程分配：打开课程分配工作台（携带课程 ID）
const handleAllocate = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条记录进行分配')
    return
  }
  const courseId = selectedRows.value[0].id
  const pathname = window.location.pathname
  const dynamicIdx = pathname.indexOf('/dynamic/')
  const appBase = dynamicIdx >= 0 ? pathname.slice(0, dynamicIdx) : ''
  const url = `${window.location.origin}${appBase}${ALLOCATE_PAGE_PATH}?courseId=${courseId}`
  window.open(url, '_blank')
}

// 课程制作：打开课程设计制作工作台（携带课程 ID）
const handleCourseMake = () => {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请选择一条记录进行课程制作')
    return
  }
  const courseId = selectedRows.value[0].id
  const pathname = window.location.pathname
  const dynamicIdx = pathname.indexOf('/dynamic/')
  const appBase = dynamicIdx >= 0 ? pathname.slice(0, dynamicIdx) : ''
  const url = `${window.location.origin}${appBase}${WORKBENCH_PAGE_PATH}?courseId=${courseId}`
  window.open(url, '_blank')
}

// 导入
const handleImport = () => {
  importVisible.value = true
}

const handleImportSuccess = () => {
  ElMessage.success('导入成功')
  importVisible.value = false
  getList()
}

const handleImportError = () => {
  ElMessage.error('导入失败')
}

// 导出（按当前查询条件）
const handleExport = async () => {
  try {
    const params = { ...queryParams }
    delete params.pageNum
    delete params.pageSize
    if (createTimeRange.value && createTimeRange.value.length === 2) {
      params.create_time_start = createTimeRange.value[0]
      params.create_time_end = createTimeRange.value[1]
    }
    const raw = await request({
      url: `/lowCode/data/${tableName}/export`,
      method: 'get',
      params,
      responseType: 'blob'
    })
    const blob = raw instanceof Blob ? raw : (raw && raw.data instanceof Blob ? raw.data : null)
    if (!blob) {
      ElMessage.error('导出失败')
      return
    }
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = '课程管理.xlsx'
    link.click()
    window.URL.revokeObjectURL(url)
  } catch (e) {
    ElMessage.error((e && e.message) || '导出失败')
  }
}

onMounted(async () => {
  // 先加载字典依赖，再加载主列表
  statusOptions.value = await loadDictOptions('status')
  auditStateOptions.value = await loadDictOptions('audit_state')
  chargeTypeOptions.value = await loadDictOptions('charge_type')
  await loadCategoryTree()
  await getList()
})
</script>

<style scoped>
.app-container {
  padding: 0;
  height: 100%;
  box-sizing: border-box;
}

.left-aside {
  background-color: #f5f7fa;
  padding: 20px 0;
  height: 100%;
}

.tree-card {
  margin: 0 15px 15px 15px;
  padding: 15px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
  background-color: #fff;
}

.filter-tree {
  width: 100%;
}

.filter-tree :deep(.el-tree-node__content) {
  height: 36px;
  border-radius: 4px;
  margin-bottom: 4px;
}

.filter-tree :deep(.el-tree-node__content:hover),
.filter-tree :deep(.el-tree-node.is-current > .el-tree-node__content) {
  background-color: #ecf5ff;
  color: #409eff;
}

.right-main {
  padding: 20px;
  height: 100%;
  box-sizing: border-box;
  overflow-y: auto;
  scrollbar-width: thin;
}

.search-form {
  margin-bottom: 15px;
}

.search-form .el-form-item {
  margin-bottom: 0;
  margin-right: 10px;
}

.search-form .el-select,
.search-form .el-input {
  width: 220px;
}

.action-bar {
  margin-bottom: 15px;
  padding: 15px;
  background-color: #f8fafc;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
}

.action-bar .el-button {
  margin-right: 8px;
  margin-bottom: 5px;
}

.table-wrapper {
  margin-bottom: 15px;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
}

.drawer-footer {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}

.import-body {
  text-align: center;
  padding: 20px;
}

.detail-frame-wrap {
  height: 78vh;
}

.detail-frame {
  width: 100%;
  height: 100%;
  border: none;
}
</style>
