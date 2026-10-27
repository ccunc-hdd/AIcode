<template>
  <div class="sjglgl-page">
    <!-- 左侧试卷分类树 -->
    <div class="left-panel">
      <div class="category-tree">
        <div
          class="tree-node"
          :class="{ active: queryParams.category_id === '' }"
          @click="selectCategory('')"
        >
          <span class="node-label">全部试卷分类</span>
          <span class="node-count">{{ totalCount }}</span>
        </div>
        <div
          v-for="cat in categoryTree"
          :key="cat.id"
          class="tree-node"
          :class="{ active: queryParams.category_id === cat.value }"
          @click="selectCategory(cat.value)"
        >
          <span class="node-label">{{ cat.label }}</span>
          <span class="node-count">{{ cat.count }}</span>
        </div>
      </div>
    </div>

    <!-- 右侧主体 -->
    <div class="right-panel">
      <!-- 查询条件区域 -->
      <div class="query-area">
        <el-form :inline="true" :model="queryParams" class="query-form" @submit.prevent>
          <el-form-item>
            <el-input
              v-model="queryParams.title"
              placeholder="请输入试卷名称"
              clearable
              style="width: 200px"
              @keyup.enter="handleQuery"
            />
          </el-form-item>
          <el-form-item>
            <el-select
              v-model="queryParams.kslx"
              placeholder="请选择考试类型"
              clearable
              style="width: 180px"
            >
              <el-option label="全部" value="" />
              <el-option
                v-for="item in kslxOptions"
                :key="item.id"
                :label="item.label"
                :value="item.label"
              />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-select
              v-model="queryParams.sfqy"
              placeholder="请选择是否启用"
              clearable
              style="width: 180px"
            >
              <el-option label="全部" value="" />
              <el-option label="是" value="1" />
              <el-option label="否" value="0" />
            </el-select>
          </el-form-item>
        </el-form>
      </div>

      <!-- 操作按钮区域 -->
      <div class="toolbar-area">
        <el-button type="primary" @click="handleQuery">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
        <el-button @click="showAdvanced = true">高级查询</el-button>
        <el-button v-if="modelPerm.canAdd === 1" type="primary" plain @click="handleAdd">添加</el-button>
        <el-button v-if="modelPerm.canEdit === 1" :disabled="!singleSelectedRow" @click="handleEdit">修改</el-button>
        <el-button v-if="modelPerm.canView === 1" :disabled="!singleSelectedRow" @click="handleView">查看</el-button>
        <el-button v-if="modelPerm.canImport === 1" @click="showImport = true">导入</el-button>
        <el-button v-if="modelPerm.canExport === 1" @click="handleExport">导出</el-button>
        <el-button v-if="modelPerm.canEdit === 1" :disabled="!singleSelectedRow" @click="handlePaperDesign">试卷设计</el-button>
      </div>

      <!-- 数据分页列表区域 -->
      <div class="table-area">
        <el-table
          :data="list"
          v-loading="loading"
          empty-text="暂无试卷数据"
          row-key="id"
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="40" />
          <el-table-column type="index" label="序号" width="50" />
          <el-table-column label="试卷名称" prop="title" min-width="180" sortable>
            <template #default="{ row }">
              <a class="link-text" @click="openView(row)">{{ row.title }}</a>
            </template>
          </el-table-column>
          <el-table-column prop="sgbh" label="试卷编号" width="120" sortable />
          <el-table-column prop="category_id" label="试卷分类" width="100" />
          <el-table-column prop="kslx" label="考试类型" width="100" />
          <el-table-column prop="zjfs" label="总分" width="80" sortable />
          <el-table-column prop="kssc" label="考试时长" width="100" sortable />
          <el-table-column label="是否启用" width="80">
            <template #default="{ row }">
              {{ sfqyText(row.sfqy) }}
            </template>
          </el-table-column>
        </el-table>

        <el-pagination
          class="pagination"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          :page-sizes="[10, 20, 50]"
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </div>

    <!-- 高级查询抽屉 -->
    <el-drawer v-model="showAdvanced" title="高级查询" size="360px">
      <el-form :model="advancedQuery" label-width="80px">
        <el-form-item label="试卷名称">
          <el-input v-model="advancedQuery.title" placeholder="请输入试卷名称" clearable />
        </el-form-item>
        <el-form-item label="试卷编号">
          <el-input v-model="advancedQuery.sgbh" placeholder="请输入试卷编号" clearable />
        </el-form-item>
        <el-form-item label="试卷分类">
          <el-select v-model="advancedQuery.category_id" placeholder="全部" clearable style="width: 100%">
            <el-option label="全部" value="" />
            <el-option
              v-for="item in categoryOptions"
              :key="item.id"
              :label="item.label"
              :value="item.label"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="考试类型">
          <el-select v-model="advancedQuery.kslx" placeholder="全部" clearable style="width: 100%">
            <el-option label="全部" value="" />
            <el-option
              v-for="item in kslxOptions"
              :key="item.id"
              :label="item.label"
              :value="item.label"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="是否启用">
          <el-select v-model="advancedQuery.sfqy" placeholder="全部" clearable style="width: 100%">
            <el-option label="全部" value="" />
            <el-option label="是" value="1" />
            <el-option label="否" value="0" />
          </el-select>
        </el-form-item>
        <div class="drawer-actions">
          <el-button @click="showAdvanced = false">取消</el-button>
          <el-button type="primary" @click="applyAdvancedQuery">确定</el-button>
        </div>
      </el-form>
    </el-drawer>

    <!-- 导入弹窗 -->
    <el-dialog v-model="showImport" title="导入试卷" width="520px">
      <div class="import-tip">
        <el-button link type="primary" @click="downloadTemplate">下载导入模板</el-button>
        <p class="tip-text">支持 Excel 格式（.xlsx/.xls），请先下载模板，按模板格式填写后上传。</p>
      </div>
      <el-upload
        :show-file-list="false"
        :http-request="doImport"
        accept=".xlsx,.xls"
        drag
        style="margin-top: 16px"
      >
        <div class="el-upload__text">将文件拖到此处，或<em>点击选择文件</em></div>
      </el-upload>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const router = useRouter()

const tableName = 'lc_sjgl'
const modelId = '347971947650486272'
const dataDetailRoute = '/dynamic/lc_sjgl/sjglxqy_7888_1'
const paperDesignRoute = '/dynamic/347962374285824000/sjsjzzgzt_1103_0'

const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id')
  if (appId && !path.startsWith('/app/')) return `/app/${appId}${path}`
  return path
}

// 查询参数
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  title: '',
  sgbh: '',
  category_id: '',
  kslx: '',
  sfqy: ''
})

const advancedQuery = reactive({
  title: '',
  sgbh: '',
  category_id: '',
  kslx: '',
  sfqy: ''
})

// 列表数据
const list = ref([])
const total = ref(0)
const loading = ref(false)
const selectedRows = ref([])
const singleSelectedRow = computed(() => (selectedRows.value.length === 1 ? selectedRows.value[0] : null))

// 字典选项
const categoryOptions = ref([])
const kslxOptions = ref([])
const categoryTree = ref([])
const totalCount = ref(0)

// 权限
const modelPerm = ref({})

// 弹窗 / 抽屉
const showAdvanced = ref(false)
const showImport = ref(false)

// 是否启用文本
const sfqyText = (v) => (v === '1' || v === 1 ? '是' : '否')

// 加载字典选项
const loadOptions = async () => {
  const [kslxRes, catRes] = await Promise.all([
    request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType: 'lc_sjgl_kslx' } }),
    request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType: 'lc_sjgl_category_id' } })
  ])
  // 字典树接口返回扁平节点数组 {id,label,value,parentId,type,sort}；category_id/kslx 存中文，故下拉 value 取 label
  if (kslxRes && kslxRes.code === 200 && Array.isArray(kslxRes.data)) {
    kslxOptions.value = kslxRes.data
  }
  if (catRes && catRes.code === 200 && Array.isArray(catRes.data)) {
    categoryOptions.value = catRes.data
  }
}

// 加载分类树（含各分类数量）
const loadCategoryTree = async () => {
  try {
    const statsRes = await request({ url: '/api/lc/data-service/api_sjglgl_category_stats', method: 'post', data: {} })
    const cntMap = {}
    if (statsRes && statsRes.code === 200 && Array.isArray(statsRes.data)) {
      statsRes.data.forEach((s) => { cntMap[String(s.category_id)] = Number(s.cnt) || 0 })
    }
    categoryTree.value = categoryOptions.value.map((item) => {
      const byLabel = cntMap[item.label]
      const byId = cntMap[String(item.id)]
      return {
        id: item.id,
        label: item.label,
        value: item.label,
        count: byLabel !== undefined ? byLabel : (byId || 0)
      }
    })
    totalCount.value = categoryTree.value.reduce((sum, c) => sum + c.count, 0)
  } catch (e) {
    ElMessage.error('分类统计加载失败')
  }
}

// 加载列表
const getList = async () => {
  loading.value = true
  try {
    const res = await request({
      url: '/api/lc/data-service/api_sjglgl_list',
      method: 'post',
      data: {
        title: queryParams.title,
        sgbh: queryParams.sgbh,
        category_id: queryParams.category_id,
        kslx: queryParams.kslx,
        sfqy: queryParams.sfqy,
        pageNum: queryParams.pageNum,
        pageSize: queryParams.pageSize
      }
    })
    if (res && res.code === 200) {
      const data = res.data
      if (data && data.rows) {
        list.value = data.rows
        total.value = Number(data.total) || 0
      } else if (Array.isArray(data)) {
        list.value = data
        total.value = data.length
      } else {
        list.value = []
        total.value = 0
      }
    } else {
      list.value = []
      total.value = 0
    }
  } catch (e) {
    list.value = []
    total.value = 0
    ElMessage.error(e.message || '列表加载失败')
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
  queryParams.sgbh = ''
  queryParams.category_id = ''
  queryParams.kslx = ''
  queryParams.sfqy = ''
  queryParams.pageNum = 1
  getList()
}

// 选择分类
const selectCategory = (value) => {
  queryParams.category_id = value
  queryParams.pageNum = 1
  getList()
}

// 高级查询
const applyAdvancedQuery = () => {
  queryParams.title = advancedQuery.title
  queryParams.sgbh = advancedQuery.sgbh
  queryParams.category_id = advancedQuery.category_id
  queryParams.kslx = advancedQuery.kslx
  queryParams.sfqy = advancedQuery.sfqy
  showAdvanced.value = false
  queryParams.pageNum = 1
  getList()
}

// 选择
const handleSelectionChange = (rows) => {
  selectedRows.value = rows
}

// 打开详情页（添加 / 修改 / 查看）
const openRecord = (mode, row) => {
  const q = mode === 'add' ? '?mode=add' : `?id=${row.id}&mode=${mode}`
  router.push(getRoutePath(dataDetailRoute + q))
}

const handleAdd = () => openRecord('add', null)
const handleEdit = () => { if (singleSelectedRow.value) openRecord('edit', singleSelectedRow.value) }
const handleView = () => { if (singleSelectedRow.value) openRecord('view', singleSelectedRow.value) }
const openView = (row) => openRecord('view', row)

// 试卷设计
const handlePaperDesign = () => {
  if (!singleSelectedRow.value) return
  router.push(getRoutePath(paperDesignRoute + '?id=' + singleSelectedRow.value.id))
}

// 导入模板下载
const downloadTemplate = async () => {
  try {
    const res = await request({ url: `/lowCode/data/${tableName}/importTemplate`, method: 'get', responseType: 'blob' })
    const blob = res instanceof Blob ? res : (res && res.data instanceof Blob ? res.data : null)
    if (blob) {
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = '试卷管理导入模板.xlsx'
      document.body.appendChild(a)
      a.click()
      document.body.removeChild(a)
      URL.revokeObjectURL(url)
    } else {
      ElMessage.error('模板下载失败')
    }
  } catch (e) {
    ElMessage.error('模板下载失败')
  }
}

// 导入
const doImport = async ({ file }) => {
  const formData = new FormData()
  formData.append('file', file)
  try {
    const res = await request({ url: `/lowCode/data/${tableName}/import`, method: 'post', data: formData })
    if (res && res.code === 200) {
      ElMessage.success('导入成功')
      showImport.value = false
      getList()
    } else {
      ElMessage.error((res && res.msg) || '导入失败')
    }
  } catch (e) {
    ElMessage.error('导入失败')
  }
}

// 导出
const handleExport = async () => {
  try {
    const res = await request({
      url: `/lowCode/data/${tableName}/export`,
      method: 'get',
      params: {
        title: queryParams.title,
        sgbh: queryParams.sgbh,
        category_id: queryParams.category_id,
        kslx: queryParams.kslx,
        sfqy: queryParams.sfqy
      },
      responseType: 'blob'
    })
    const blob = res instanceof Blob ? res : (res && res.data instanceof Blob ? res.data : null)
    if (blob) {
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = `试卷管理_${Date.now()}.xlsx`
      document.body.appendChild(a)
      a.click()
      document.body.removeChild(a)
      URL.revokeObjectURL(url)
    } else {
      ElMessage.error('导出失败')
    }
  } catch (e) {
    ElMessage.error('导出失败')
  }
}

// 分页
const handleSizeChange = () => {
  queryParams.pageNum = 1
  getList()
}
const handleCurrentChange = () => {
  getList()
}

// 加载模型权限
const loadPerm = async () => {
  try {
    const res = await request({ url: `/lowCode/modelRole/currentUserInfo/${modelId}`, method: 'get' })
    modelPerm.value = (res && res.data) || res || {}
  } catch (e) {
    modelPerm.value = {}
  }
}

onMounted(async () => {
  await loadOptions()
  await Promise.all([loadPerm(), loadCategoryTree(), getList()])
})
</script>

<style scoped>
.sjglgl-page {
  display: flex;
  width: 100%;
  height: 100%;
  box-sizing: border-box;
}

.left-panel {
  width: 240px;
  flex-shrink: 0;
  background-color: #f5f5f5;
  overflow-y: auto;
  box-sizing: border-box;
}

.category-tree {
  padding: 8px 0;
}

.tree-node {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 8px 12px;
  padding: 10px 12px;
  border: 1px solid #e0e0e0;
  border-radius: 4px;
  background-color: #ffffff;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.15);
  font-size: 14px;
  cursor: pointer;
  text-align: left;
  transition: background-color 0.2s;
}

.tree-node .node-label {
  text-align: left;
  color: #303133;
}

.tree-node .node-count {
  color: #909399;
}

.tree-node.active {
  background-color: #ecf5ff;
}

.tree-node.active .node-label {
  color: #337ecc;
  font-weight: 600;
}

.right-panel {
  flex: 1;
  min-width: 0;
  padding: 16px;
  box-sizing: border-box;
  overflow: auto;
}

.query-area {
  width: 100%;
}

.query-form {
  width: 100%;
}

.toolbar-area {
  margin-top: 16px;
  width: 100%;
}

.table-area {
  margin-top: 16px;
  width: 100%;
}

.link-text {
  color: #409eff;
  text-decoration: underline;
  cursor: pointer;
}

.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}

.drawer-actions {
  margin-top: 24px;
  text-align: right;
}

.import-tip {
  margin-bottom: 8px;
}

.tip-text {
  margin: 8px 0 0;
  color: #909399;
  font-size: 13px;
  line-height: 1.6;
}
</style>
