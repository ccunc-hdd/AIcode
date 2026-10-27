<template>
  <div class="nrfbgl-page">
    <!-- 左侧：所属栏目节点树 -->
    <div class="left-panel">
      <div class="tree-card" :class="{ active: selectedCategoryId === '' }" @click="handleCategoryClick('')">
        <span class="tree-label">全部栏目（所属栏目）</span>
      </div>
      <div
        v-for="item in categoryOptions"
        :key="item.id"
        class="tree-card"
        :class="{ active: selectedCategoryId === item.id }"
        @click="handleCategoryClick(item.id)"
      >
        <span class="tree-label">{{ item.label }}</span>
      </div>
    </div>

    <!-- 右侧：查询 + 按钮 + 列表 -->
    <div class="right-panel">
      <!-- 查询条件区域 -->
      <div class="query-panel">
        <el-form :inline="true" :model="queryParams" class="query-form">
          <el-form-item>
            <el-input
              v-model="queryParams.title"
              placeholder="请输入内容标题"
              clearable
              style="width: 180px"
              @keyup.enter="handleQuery"
            />
          </el-form-item>
          <el-form-item>
            <el-select v-model="queryParams.category_id" placeholder="请选择所属栏目" clearable style="width: 180px">
              <el-option label="全部" value="" />
              <el-option v-for="item in categoryOptions" :key="item.id" :label="item.label" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-select v-model="queryParams.content_type" placeholder="请选择内容类型" clearable style="width: 180px">
              <el-option label="全部" value="" />
              <el-option v-for="item in contentTypeOptions" :key="item.id" :label="item.label" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-select v-model="queryParams.audit_state" placeholder="请选择审核状态" clearable style="width: 180px">
              <el-option label="全部" value="" />
              <el-option v-for="item in auditStateOptions" :key="item.id" :label="item.label" :value="item.id" />
            </el-select>
          </el-form-item>
        </el-form>
      </div>

      <!-- 操作按钮区域 -->
      <div class="btn-panel">
        <el-button type="primary" @click="handleQuery">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
        <el-button @click="advancedVisible = true">高级查询</el-button>
        <el-button v-if="modelPerm.canAdd === 1" type="primary" plain @click="openDetail('add')">添加</el-button>
        <el-button v-if="modelPerm.canEdit === 1" type="warning" plain @click="openDetail('edit')">修改</el-button>
        <el-button v-if="modelPerm.canView === 1" type="info" plain @click="openDetail('view')">查看</el-button>
        <el-button v-if="modelPerm.canImport === 1" plain @click="handleImport">导入</el-button>
        <el-button v-if="modelPerm.canExport === 1" plain @click="handleExport">导出</el-button>
        <el-button v-if="modelPerm.canEdit === 1" type="success" plain @click="handleBatchAudit('pass')">批量审核通过</el-button>
        <el-button v-if="modelPerm.canEdit === 1" type="danger" plain @click="handleBatchAudit('reject')">批量审核不通过</el-button>
        <el-button v-if="modelPerm.canEdit === 1" plain @click="handleBatchRecommend">批量推荐</el-button>
        <el-button v-if="modelPerm.canEdit === 1" plain @click="handleBatchTop">批量置顶</el-button>
        <el-button v-if="modelPerm.canDelete === 1" type="danger" @click="handleBatchDelete">批量删除</el-button>
      </div>

      <!-- 数据分页列表区域 -->
      <div class="table-panel">
        <el-table
          v-loading="loading"
          :data="list"
          border
          stripe
          style="width: 100%"
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="50" align="center" />
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column label="内容标题" min-width="200" show-overflow-tooltip>
            <template #default="{ row }">
              <el-link type="primary" :underline="false" @click="openDetail('view', row)">{{ row.title }}</el-link>
            </template>
          </el-table-column>
          <el-table-column label="所属栏目" width="140" align="center" show-overflow-tooltip>
            <template #default="{ row }">{{ getLabel(categoryOptions, row.category_id) }}</template>
          </el-table-column>
          <el-table-column label="内容类型" width="120" align="center" show-overflow-tooltip>
            <template #default="{ row }">{{ getLabel(contentTypeOptions, row.content_type) }}</template>
          </el-table-column>
          <el-table-column label="审核状态" width="110" align="center" show-overflow-tooltip>
            <template #default="{ row }">{{ getLabel(auditStateOptions, row.audit_state) }}</template>
          </el-table-column>
          <el-table-column label="发布日期" prop="publish_date" width="120" align="center" show-overflow-tooltip />
          <el-table-column label="浏览量" prop="view_count" width="100" align="center" />
        </el-table>

        <div class="pagination-panel">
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
      </div>
    </div>

    <!-- 高级查询抽屉 -->
    <el-drawer v-model="advancedVisible" title="高级查询" direction="rtl" size="420px">
      <el-form :model="queryParams" label-width="120px">
        <el-form-item label="内容标题">
          <el-input v-model="queryParams.title" placeholder="请输入内容标题" clearable />
        </el-form-item>
        <el-form-item label="副标题">
          <el-input v-model="queryParams.subtitle" placeholder="请输入副标题" clearable />
        </el-form-item>
        <el-form-item label="所属栏目">
          <el-select v-model="queryParams.category_id" placeholder="请选择所属栏目" clearable style="width: 100%">
            <el-option label="全部" value="" />
            <el-option v-for="item in categoryOptions" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="内容类型">
          <el-select v-model="queryParams.content_type" placeholder="请选择内容类型" clearable style="width: 100%">
            <el-option label="全部" value="" />
            <el-option v-for="item in contentTypeOptions" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="审核状态">
          <el-select v-model="queryParams.audit_state" placeholder="请选择审核状态" clearable style="width: 100%">
            <el-option label="全部" value="" />
            <el-option v-for="item in auditStateOptions" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="数据审核状态">
          <el-input v-model="queryParams.audit_status" placeholder="请输入数据审核状态" clearable />
        </el-form-item>
        <el-form-item label="来源">
          <el-input v-model="queryParams.source" placeholder="请输入来源" clearable />
        </el-form-item>
        <el-form-item label="作者">
          <el-input v-model="queryParams.author" placeholder="请输入作者" clearable />
        </el-form-item>
        <el-form-item label="是否置顶">
          <el-select v-model="queryParams.is_top" placeholder="请选择是否置顶" clearable style="width: 100%">
            <el-option label="全部" value="" />
            <el-option label="是" value="1" />
            <el-option label="否" value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否推荐">
          <el-select v-model="queryParams.is_recommend" placeholder="请选择是否推荐" clearable style="width: 100%">
            <el-option label="全部" value="" />
            <el-option label="是" value="1" />
            <el-option label="否" value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="创建时间">
          <el-date-picker
            v-model="createTimeRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="发布日期">
          <el-date-picker
            v-model="publishDateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="创建者部门id">
          <el-input v-model="queryParams.dept_id" placeholder="请输入创建者所在部门id" clearable />
        </el-form-item>
        <el-form-item label="创建者单位id">
          <el-input v-model="queryParams.unit_id" placeholder="请输入创建者所在单位id" clearable />
        </el-form-item>
      </el-form>
      <div class="drawer-footer">
        <el-button type="primary" @click="handleAdvancedQuery">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </div>
    </el-drawer>

    <!-- 导入模态窗口 -->
    <el-dialog v-model="importVisible" title="导入内容发布数据" width="500px" append-to-body>
      <el-upload
        :action="importAction"
        :headers="uploadHeaders"
        accept=".xlsx,.xls"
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

    <!-- 详情（添加/修改/查看）模态窗口 -->
    <el-dialog
      v-model="detailVisible"
      :title="detailTitle"
      width="90%"
      top="5vh"
      append-to-body
      class="detail-dialog"
    >
      <div class="detail-frame-wrap">
        <iframe v-if="detailUrl" :src="detailUrl" class="detail-frame" />
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

// 本页关联的业务模型表（内容发布）
const tableName = 'lc_nrfb'
// 页面绑定的模型 id（按钮权限用，取自 sys_lc_page_source.model_id）
const modelId = '349110370654359552'
// 同模块「内容发布详情页」编码（注册路由 /dynamic/lc_nrfb/nrfbxqy_2585_1）；添加/修改/查看模态窗口经 iframe 加载该详情页
const DETAIL_PAGE_CODE = 'nrfbxqy_2585_1'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const selectedRows = ref([])
const advancedVisible = ref(false)
const importVisible = ref(false)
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
  subtitle: '',
  category_id: '',
  content_type: '',
  audit_state: '',
  audit_status: '',
  source: '',
  author: '',
  is_top: '',
  is_recommend: '',
  dept_id: '',
  unit_id: ''
})

const createTimeRange = ref([])
const publishDateRange = ref([])

// 字典选项
const categoryOptions = ref([])
const contentTypeOptions = ref([])
const auditStateOptions = ref([])

// 左侧选中栏目（'' 表示全部栏目）
const selectedCategoryId = ref('')

// 按钮权限
const modelPerm = ref({})

// 详情模态窗口
const detailVisible = ref(false)
const detailMode = ref('view')
const detailId = ref('')
const detailUrl = ref('')
const detailTitle = computed(() => {
  const map = { add: '添加内容发布', edit: '修改内容发布', view: '查看内容发布' }
  return map[detailMode.value] || '内容发布详情'
})

// 加载字典选项（兼容「已剥根」与「仍带根节点」两种返回结构）
const loadDictOptions = async (columnName) => {
  const res = await request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: `${tableName}_${columnName}` }
  })
  if (res && res.code === 200) {
    return (res.data && res.data[0] && res.data[0].children) ? res.data[0].children : (res.data || [])
  }
  return []
}

// 选项 id -> 文本（与低代码 Runtime 一致）
const getLabel = (options, value) => {
  if (!options || !options.length || value === undefined || value === null || value === '') return value
  let valArr = value
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = JSON.parse(value) } catch (e) { valArr = value }
  }
  const resolve = (val) => {
    const stack = [...options]
    while (stack.length) {
      const node = stack.pop()
      if (String(node.id ?? node.value) === String(val)) return node.label
      if (node.children && node.children.length) stack.push(...node.children)
    }
    return val
  }
  return Array.isArray(valArr) ? valArr.map(resolve).join(', ') : resolve(valArr)
}

// 加载模型按钮权限（接口异常时降级为显示按钮，避免阻断页面）
const loadModelPerm = async () => {
  try {
    const res = await request({ url: `/lowCode/modelRole/currentUserInfo/${modelId}`, method: 'get' })
    const data = (res && (res.data || res)) || {}
    if (data && typeof data === 'object' && Object.keys(data).length) {
      modelPerm.value = data
    } else {
      modelPerm.value = { canAdd: 1, canEdit: 1, canView: 1, canDelete: 1, canImport: 1, canExport: 1 }
    }
  } catch (e) {
    // 权限接口不可用（未登录/接口异常）时降级为默认展示全部按钮
    modelPerm.value = { canAdd: 1, canEdit: 1, canView: 1, canDelete: 1, canImport: 1, canExport: 1 }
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
      subtitle: queryParams.subtitle || undefined,
      category_id: queryParams.category_id || undefined,
      content_type: queryParams.content_type || undefined,
      audit_state: queryParams.audit_state || undefined,
      audit_status: queryParams.audit_status || undefined,
      source: queryParams.source || undefined,
      author: queryParams.author || undefined,
      is_top: queryParams.is_top || undefined,
      is_recommend: queryParams.is_recommend || undefined,
      dept_id: queryParams.dept_id || undefined,
      unit_id: queryParams.unit_id || undefined
    }
    if (selectedCategoryId.value !== '') {
      params.category_id = selectedCategoryId.value
    }
    if (createTimeRange.value && createTimeRange.value.length === 2) {
      params.begin_create_time = createTimeRange.value[0]
      params.end_create_time = createTimeRange.value[1]
    }
    if (publishDateRange.value && publishDateRange.value.length === 2) {
      params.begin_publish_date = publishDateRange.value[0]
      params.end_publish_date = publishDateRange.value[1]
    }
    const res = await request({ url: `/api/lc/data-service/api_nrfb_list`, method: 'post', data: params })
    if (res && res.code === 200 && res.data) {
      list.value = res.data.rows || []
      total.value = res.data.total || 0
    } else {
      list.value = []
      total.value = 0
    }
  } catch (e) {
    ElMessage.error((e && e.message) || '列表加载失败')
  } finally {
    loading.value = false
  }
}

// 左侧栏目点击筛选
const handleCategoryClick = (id) => {
  selectedCategoryId.value = id
  queryParams.pageNum = 1
  getList()
}

// 查询 / 重置
const handleQuery = () => {
  queryParams.pageNum = 1
  getList()
}

const handleReset = () => {
  queryParams.title = ''
  queryParams.subtitle = ''
  queryParams.category_id = ''
  queryParams.content_type = ''
  queryParams.audit_state = ''
  queryParams.audit_status = ''
  queryParams.source = ''
  queryParams.author = ''
  queryParams.is_top = ''
  queryParams.is_recommend = ''
  queryParams.dept_id = ''
  queryParams.unit_id = ''
  createTimeRange.value = []
  publishDateRange.value = []
  selectedCategoryId.value = ''
  queryParams.pageNum = 1
  getList()
}

const handleAdvancedQuery = () => {
  advancedVisible.value = false
  handleQuery()
}

// 列表勾选
const handleSelectionChange = (rows) => {
  selectedRows.value = rows
}

const requireSelection = () => {
  if (!selectedRows.value.length) {
    ElMessage.warning('请先勾选一条或多条数据')
    return false
  }
  return true
}

// 添加 / 修改 / 查看 —— 打开详情页模态窗口
const openDetail = (mode, row) => {
  if (mode === 'edit' || mode === 'view') {
    if (!requireSelection()) return
  }
  detailMode.value = mode
  detailId.value = row ? row.id : ''
  const pathname = window.location.pathname
  const base = pathname.slice(0, pathname.lastIndexOf('/'))
  detailUrl.value = `${window.location.origin}${base}/${DETAIL_PAGE_CODE}?id=${detailId.value}&mode=${mode}`
  detailVisible.value = true
}

// 导入 / 导出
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

const handleExport = async () => {
  try {
    const params = { ...queryParams }
    delete params.pageNum
    delete params.pageSize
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
    link.download = '内容发布.xlsx'
    link.click()
    window.URL.revokeObjectURL(url)
  } catch (e) {
    ElMessage.error((e && e.message) || '导出失败')
  }
}

// 批量更新（走已有模型批量修改接口）
const batchUpdate = async (payload) => {
  const idList = selectedRows.value.map((row) => ({ id: row.id, ...payload }))
  const res = await request({ url: `/lowCode/data/${tableName}/batch`, method: 'put', data: idList })
  return res
}

// 批量审核通过 / 不通过（更新审核状态、数据审核状态）
const handleBatchAudit = (action) => {
  if (!requireSelection()) return
  const passId = '349122186759507968'
  const rejectId = '349122186767896576'
  const auditId = action === 'pass' ? passId : rejectId
  const tip = action === 'pass' ? '批量审核通过' : '批量审核不通过'
  ElMessageBox.confirm(`确认对选中的 ${selectedRows.value.length} 条数据执行${tip}操作吗？`, '提示', { type: 'warning' })
    .then(async () => {
      const payload = { audit_state: auditId, audit_status: auditId }
      const res = await batchUpdate(payload)
      if (res && res.code === 200) {
        ElMessage.success('操作成功')
        getList()
      } else {
        ElMessage.error((res && res.msg) || '操作失败')
      }
    })
    .catch(() => {})
}

// 批量推荐（更新是否推荐）
const handleBatchRecommend = () => {
  if (!requireSelection()) return
  ElMessageBox.confirm(`确认推荐选中的 ${selectedRows.value.length} 条数据吗？`, '提示', { type: 'warning' })
    .then(async () => {
      const res = await batchUpdate({ is_recommend: '1' })
      if (res && res.code === 200) {
        ElMessage.success('操作成功')
        getList()
      } else {
        ElMessage.error((res && res.msg) || '操作失败')
      }
    })
    .catch(() => {})
}

// 批量置顶（更新是否置顶）
const handleBatchTop = () => {
  if (!requireSelection()) return
  ElMessageBox.confirm(`确认置顶选中的 ${selectedRows.value.length} 条数据吗？`, '提示', { type: 'warning' })
    .then(async () => {
      const res = await batchUpdate({ is_top: '1' })
      if (res && res.code === 200) {
        ElMessage.success('操作成功')
        getList()
      } else {
        ElMessage.error((res && res.msg) || '操作失败')
      }
    })
    .catch(() => {})
}

// 批量删除（逻辑删除，不物理删除）
const handleBatchDelete = () => {
  if (!requireSelection()) return
  const ids = selectedRows.value.map((row) => row.id).join(',')
  ElMessageBox.confirm(`确认删除选中的 ${selectedRows.value.length} 条数据吗？`, '提示', { type: 'warning' })
    .then(async () => {
      const res = await request({ url: `/lowCode/data/${tableName}/${ids}`, method: 'delete' })
      if (res && res.code === 200) {
        ElMessage.success('删除成功')
        getList()
      } else {
        ElMessage.error((res && res.msg) || '删除失败')
      }
    })
    .catch(() => {})
}

onMounted(async () => {
  // 先加载字典依赖，再加载主列表
  categoryOptions.value = await loadDictOptions('category_id')
  contentTypeOptions.value = await loadDictOptions('content_type')
  auditStateOptions.value = await loadDictOptions('audit_state')
  await loadModelPerm()
  await getList()
})
</script>

<style scoped>
.nrfbgl-page {
  display: flex;
  gap: 12px;
  width: 100%;
  height: 100%;
  padding: 12px;
  box-sizing: border-box;
}

.left-panel {
  width: 220px;
  flex-shrink: 0;
  overflow-y: auto;
}

.tree-card {
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  margin: 8px;
  padding: 10px 14px;
  cursor: pointer;
  background: #fff;
  transition: all 0.2s;
}

.tree-card:hover {
  border-color: #409eff;
}

.tree-card.active {
  border-color: #409eff;
  background: #ecf5ff;
  color: #409eff;
}

.tree-label {
  font-size: 14px;
}

.right-panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.query-panel {
  background: #fff;
  padding: 12px;
  border-radius: 6px;
}

.query-form {
  margin-bottom: 0;
}

.btn-panel {
  background: #fff;
  padding: 12px;
  border-radius: 6px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.table-panel {
  flex: 1;
  background: #fff;
  padding: 12px;
  border-radius: 6px;
  min-height: 0;
}

.pagination-panel {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}

.drawer-footer {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 12px;
  border-top: 1px solid #e4e7ed;
  background: #fff;
  text-align: right;
}

.detail-frame-wrap {
  height: 70vh;
}

.detail-frame {
  width: 100%;
  height: 100%;
  border: none;
}
</style>

