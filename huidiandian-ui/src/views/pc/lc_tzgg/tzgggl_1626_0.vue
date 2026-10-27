<template>
  <div class="tzgg-page">
    <div class="page-body">
      <!-- 左侧：公告类别节点树 -->
      <div class="left-panel">
        <div
          class="tree-card root-card"
          :class="{ active: activeCategoryId === '' }"
          @click="onCategoryClick('')"
        >
          <span>全部公告类别</span>
        </div>
        <div
          v-for="item in categoryOptions"
          :key="item.id"
          class="tree-card"
          :class="{ active: String(activeCategoryId) === String(item.id) }"
          @click="onCategoryClick(item.id)"
        >
          <span>{{ item.label }}</span>
        </div>
      </div>

      <!-- 右侧：查询条件 + 操作按钮 + 列表 -->
      <div class="right-panel">
        <!-- 查询条件区域（不显示名称，仅 placeholder） -->
        <div class="query-bar">
          <el-input
            v-model="queryParams.title"
            placeholder="请输入公告标题"
            clearable
            class="query-item"
            @keyup.enter="handleQuery"
          />
          <el-select v-model="queryParams.categoryId" placeholder="请选择公告类别" clearable class="query-item">
            <el-option label="全部" value="" />
            <el-option v-for="item in categoryOptions" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
          <el-select v-model="queryParams.urgency" placeholder="请选择紧急程度" clearable class="query-item">
            <el-option label="全部" value="" />
            <el-option v-for="item in urgencyOptions" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
          <el-select v-model="queryParams.publishScope" placeholder="请选择发布范围" clearable class="query-item">
            <el-option label="全部" value="" />
            <el-option v-for="item in publishScopeOptions" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
        </div>

        <!-- 操作按钮区域 -->
        <div class="btn-bar">
          <el-button type="primary" @click="handleQuery">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
          <el-button @click="drawerVisible = true">高级查询</el-button>
          <el-button type="success" @click="handleAdd">添加</el-button>
          <el-button type="warning" @click="handleEdit">修改</el-button>
          <el-button @click="handleView">查看</el-button>
          <el-upload
            class="import-upload"
            :action="importAction"
            :headers="importHeaders"
            :show-file-list="false"
            accept=".xlsx,.xls"
            :on-success="handleImportSuccess"
            :on-error="handleImportError"
          >
            <el-button>导入</el-button>
          </el-upload>
          <el-button @click="handleExport">导出</el-button>
        </div>

        <!-- 数据分页列表 -->
        <div class="list-panel">
          <el-table
            :data="list"
            v-loading="loading"
            border
            stripe
            height="100%"
            @selection-change="handleSelectionChange"
          >
            <el-table-column type="selection" width="50" align="center" />
            <el-table-column
              type="index"
              label="序号"
              width="70"
              align="center"
              :index="(idx) => indexOffset + idx + 1"
            />
            <el-table-column label="公告标题" min-width="200">
              <template #default="{ row }">
                <el-link type="primary" @click="openDetail(row)">{{ row.title }}</el-link>
              </template>
            </el-table-column>
            <el-table-column prop="notice_code" label="公告文号" width="140" />
            <el-table-column prop="category_idName" label="公告类别" width="120" />
            <el-table-column prop="urgencyName" label="紧急程度" width="110" />
            <el-table-column prop="publish_scopeName" label="发布范围" width="110" />
            <el-table-column prop="valid_period" label="有效期" width="130" />
          </el-table>

          <div class="pagination-bar">
            <el-pagination
              background
              layout="total, sizes, prev, pager, next"
              :total="total"
              :page-sizes="[10, 20, 50, 100]"
              v-model:current-page="pageParams.pageNum"
              v-model:page-size="pageParams.pageSize"
              @size-change="getList"
              @current-change="getList"
            />
          </div>
        </div>
      </div>
    </div>

    <!-- 高级查询抽屉 -->
    <el-drawer v-model="drawerVisible" title="高级查询" size="460px">
      <el-form label-width="96px">
        <el-form-item label="公告标题">
          <el-input v-model="queryParams.title" placeholder="请输入公告标题" clearable />
        </el-form-item>
        <el-form-item label="公告文号">
          <el-input v-model="advancedParams.noticeCode" placeholder="请输入公告文号" clearable />
        </el-form-item>
        <el-form-item label="公告类别">
          <el-select v-model="queryParams.categoryId" placeholder="请选择公告类别" clearable style="width: 100%">
            <el-option label="全部" value="" />
            <el-option v-for="item in categoryOptions" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="紧急程度">
          <el-select v-model="queryParams.urgency" placeholder="请选择紧急程度" clearable style="width: 100%">
            <el-option label="全部" value="" />
            <el-option v-for="item in urgencyOptions" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="发布范围">
          <el-select v-model="queryParams.publishScope" placeholder="请选择发布范围" clearable style="width: 100%">
            <el-option label="全部" value="" />
            <el-option v-for="item in publishScopeOptions" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="来源部门">
          <el-tree-select
            v-model="advancedParams.sourceDept"
            :data="deptTreeOptions"
            :props="{ label: 'label', value: 'id', children: 'children' }"
            check-strictly
            :render-after-expand="false"
            placeholder="请选择来源部门"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="发布人">
          <el-select v-model="advancedParams.publisher" placeholder="请选择发布人" clearable filterable style="width: 100%">
            <el-option label="全部" value="" />
            <el-option
              v-for="item in userOptions"
              :key="item.userId"
              :label="item.nickName || item.userName"
              :value="String(item.userId)"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="是否置顶">
          <el-select v-model="advancedParams.isTop" placeholder="请选择" clearable style="width: 100%">
            <el-option label="全部" value="" />
            <el-option label="是" value="1" />
            <el-option label="否" value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否弹窗">
          <el-select v-model="advancedParams.isPopup" placeholder="请选择" clearable style="width: 100%">
            <el-option label="全部" value="" />
            <el-option label="是" value="1" />
            <el-option label="否" value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="有效期">
          <el-input v-model="advancedParams.validPeriod" placeholder="请输入有效期" clearable />
        </el-form-item>
        <el-form-item label="数据审核状态">
          <el-select v-model="advancedParams.auditStatus" placeholder="请选择" clearable style="width: 100%">
            <el-option label="全部" value="" />
            <el-option label="待审核" value="0" />
            <el-option label="审核通过" value="1" />
            <el-option label="审核不通过" value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="创建时间">
          <el-date-picker
            v-model="advancedParams.createTimeRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="修改时间">
          <el-date-picker
            v-model="advancedParams.updateTimeRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleResetAdvanced">重置</el-button>
        <el-button type="primary" @click="handleAdvancedQuery">查询</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const tableName = 'lc_tzgg'
const serviceCode = 'api_tzgg_list'
const detailPath = '/dynamic/lc_tzgg/tzggxqy_1626_1'

const router = useRouter()

// 字典选项
const categoryOptions = ref([])
const urgencyOptions = ref([])
const publishScopeOptions = ref([])

// 来源部门树 / 发布人用户列表
const deptTreeOptions = ref([])
const userOptions = ref([])

// 左侧树当前选中（'' 表示全部公告类别）
const activeCategoryId = ref('')

// 常用查询条件
const queryParams = reactive({
  title: '',
  categoryId: '',
  urgency: '',
  publishScope: ''
})

// 高级查询条件（公告标题 / 公告类别 / 紧急程度 / 发布范围 与常用查询共用 queryParams）
const advancedParams = reactive({
  noticeCode: '',
  sourceDept: '',
  publisher: '',
  isTop: '',
  isPopup: '',
  validPeriod: '',
  auditStatus: '',
  createTimeRange: [],
  updateTimeRange: []
})

// 列表与分页
const list = ref([])
const total = ref(0)
const loading = ref(false)
const selection = ref([])
const pageParams = reactive({ pageNum: 1, pageSize: 20 })

// 序号偏移量（跨页累加序号）
const indexOffset = computed(() => (pageParams.pageNum - 1) * pageParams.pageSize)

// 弹窗
const drawerVisible = ref(false)

// 导入配置
const baseApi = typeof window !== 'undefined' ? (window.__HC_BASE_API__ || '') : ''
const importAction = baseApi + '/lowCode/data/' + tableName + '/import'
const importHeaders = { 'X-App-Id': sessionStorage.getItem('App-Id') }

// 加载字典选项
const loadOptions = async (columnName, ref_) => {
  try {
    const res = await request({
      url: '/system/categoryTree/tree',
      method: 'get',
      params: { categoryType: `${tableName}_${columnName}` }
    })
    if (res.code === 200) {
      ref_.value = (res.data && res.data[0] && res.data[0].children) ? res.data[0].children : (res.data || [])
    }
  } catch (e) {
    ElMessage.error((e && e.message) || '字典加载失败')
  }
}

// 加载来源部门树
const normalizeDeptTree = (nodes) => {
  if (!Array.isArray(nodes)) return []
  return nodes.map((n) => ({
    id: String(n.id !== undefined ? n.id : n.deptId),
    label: n.label !== undefined ? n.label : n.deptName,
    children: n.children ? normalizeDeptTree(n.children) : []
  }))
}

const loadDeptTree = async () => {
  try {
    const res = await request({ url: '/system/dept/tree/list', method: 'get' })
    if (res.code === 200) {
      deptTreeOptions.value = normalizeDeptTree(res.data || [])
    }
  } catch (e) {
    // 部门树加载失败不阻塞主流程
  }
}

// 加载发布人用户列表
const loadUserList = async () => {
  try {
    const res = await request({ url: '/system/user/list', method: 'get', params: { pageNum: 1, pageSize: 100 } })
    if (res.code === 200) {
      userOptions.value = res.rows || []
    }
  } catch (e) {
    // 用户列表加载失败不阻塞主流程
  }
}

// 构建数据服务入参（空值转 null）
const buildQuery = () => {
  const q = {
    title: queryParams.title || null,
    category_id: queryParams.categoryId || null,
    urgency: queryParams.urgency || null,
    publish_scope: queryParams.publishScope || null,
    notice_code: advancedParams.noticeCode || null,
    source_dept: advancedParams.sourceDept || null,
    publisher: advancedParams.publisher || null,
    is_top: advancedParams.isTop || null,
    is_popup: advancedParams.isPopup || null,
    valid_period: advancedParams.validPeriod || null,
    audit_status: advancedParams.auditStatus || null,
    begin_create_time: (advancedParams.createTimeRange && advancedParams.createTimeRange[0]) || null,
    end_create_time: (advancedParams.createTimeRange && advancedParams.createTimeRange[1]) || null,
    begin_update_time: (advancedParams.updateTimeRange && advancedParams.updateTimeRange[0]) || null,
    end_update_time: (advancedParams.updateTimeRange && advancedParams.updateTimeRange[1]) || null
  }
  return q
}

// 查询列表
const getList = async () => {
  loading.value = true
  try {
    const res = await request({
      url: '/api/lc/data-service/' + serviceCode,
      method: 'post',
      data: {
        ...buildQuery(),
        pageNum: pageParams.pageNum,
        pageSize: pageParams.pageSize
      }
    })
    if (res.code === 200) {
      const data = res.data || {}
      const rows = Array.isArray(data.rows) ? data.rows : (Array.isArray(data) ? data : [])
      if (data.total !== undefined && data.total !== null) {
        total.value = Number(data.total)
        list.value = rows
      } else {
        total.value = rows.length
        const start = (pageParams.pageNum - 1) * pageParams.pageSize
        list.value = rows.slice(start, start + pageParams.pageSize)
      }
    } else {
      ElMessage.error(res.msg || '查询失败')
    }
  } catch (e) {
    ElMessage.error((e && e.message) || '查询失败')
  } finally {
    loading.value = false
  }
}

// 左侧树点击
const onCategoryClick = (id) => {
  const val = id === '' ? '' : String(id)
  activeCategoryId.value = val
  queryParams.categoryId = val
  pageParams.pageNum = 1
  getList()
}

// 查询 / 重置
const handleQuery = () => {
  pageParams.pageNum = 1
  getList()
}

const handleReset = () => {
  queryParams.title = ''
  queryParams.categoryId = ''
  queryParams.urgency = ''
  queryParams.publishScope = ''
  activeCategoryId.value = ''
  handleResetAdvanced()
  pageParams.pageNum = 1
  getList()
}

const handleResetAdvanced = () => {
  advancedParams.noticeCode = ''
  advancedParams.sourceDept = ''
  advancedParams.publisher = ''
  advancedParams.isTop = ''
  advancedParams.isPopup = ''
  advancedParams.validPeriod = ''
  advancedParams.auditStatus = ''
  advancedParams.createTimeRange = []
  advancedParams.updateTimeRange = []
}

const handleAdvancedQuery = () => {
  drawerVisible.value = false
  pageParams.pageNum = 1
  getList()
}

// 列表选择
const handleSelectionChange = (rows) => {
  selection.value = rows
}

// 添加 / 修改 / 查看：跳转通知公告详情页
const handleAdd = () => {
  router.push(detailPath)
}

const handleEdit = () => {
  if (selection.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行修改')
    return
  }
  router.push(detailPath + '?id=' + selection.value[0].id)
}

const handleView = () => {
  if (selection.value.length !== 1) {
    ElMessage.warning('请勾选一条数据进行查看')
    return
  }
  router.push(detailPath + '?id=' + selection.value[0].id + '&mode=view')
}

// 标题链接点击 → 查看详情
const openDetail = (row) => {
  router.push(detailPath + '?id=' + row.id + '&mode=view')
}

// 导入 / 导出
const handleImportSuccess = (res) => {
  if (res && res.code === 200) {
    ElMessage.success('导入成功')
    getList()
  } else {
    ElMessage.error((res && res.msg) || '导入失败')
  }
}

const handleImportError = () => {
  ElMessage.error('导入失败')
}

const handleExport = async () => {
  try {
    const res = await request({
      url: `/lowCode/data/${tableName}/export`,
      method: 'get',
      params: buildQuery(),
      responseType: 'blob'
    })
    const blob = res instanceof Blob ? res : (res && res.data instanceof Blob ? res.data : null)
    if (!blob) {
      ElMessage.error('导出失败')
      return
    }
    const downloadUrl = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = downloadUrl
    a.download = '通知公告列表.xlsx'
    a.click()
    URL.revokeObjectURL(downloadUrl)
  } catch (e) {
    ElMessage.error('导出失败')
  }
}

onMounted(() => {
  loadOptions('category_id', categoryOptions)
  loadOptions('urgency', urgencyOptions)
  loadOptions('publish_scope', publishScopeOptions)
  loadDeptTree()
  loadUserList()
  getList()
})
</script>

<style scoped>
.tzgg-page {
  width: 100%;
  height: 100%;
  box-sizing: border-box;
  padding: 12px;
  background: #f5f7fa;
}

.page-body {
  display: flex;
  height: 100%;
  gap: 12px;
}

/* 左侧类别树 */
.left-panel {
  width: 220px;
  flex-shrink: 0;
  background: #fff;
  border-radius: 6px;
  padding: 12px;
  overflow-y: auto;
  box-sizing: border-box;
}

.tree-card {
  width: 100%;
  box-sizing: border-box;
  padding: 10px 12px;
  margin: 8px 0;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  cursor: pointer;
  font-size: 14px;
  color: #303133;
  transition: all 0.2s;
}

.tree-card:hover {
  border-color: #409eff;
  color: #409eff;
}

.tree-card.active {
  border-color: #409eff;
  background: #ecf5ff;
  color: #409eff;
}

.root-card {
  font-weight: 600;
  margin-top: 0;
}

/* 右侧面板 */
.right-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-width: 0;
}

.query-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  background: #fff;
  border-radius: 6px;
  padding: 12px;
  box-sizing: border-box;
}

.query-item {
  width: 220px;
}

.btn-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  background: #fff;
  border-radius: 6px;
  padding: 12px;
  box-sizing: border-box;
}

.import-upload {
  display: inline-block;
}

.list-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #fff;
  border-radius: 6px;
  padding: 12px;
  box-sizing: border-box;
  min-height: 0;
}

.list-panel .el-table {
  flex: 1;
  min-height: 0;
}

.pagination-bar {
  display: flex;
  justify-content: flex-end;
  padding-top: 12px;
}
</style>
