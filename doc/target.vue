<template>
  <div class="nrfb-page">
    <!-- 左侧内容栏目树 -->
    <div class="left-panel">
      <!-- LC_DYNAMIC_START: category_tree -->
      <el-tree
        ref="treeRef"
        data-lc-type="tree"
        data-lc-table="lc_nrfb"
        data-lc-field="nrfb_lanmu"
        data-lc-desc="内容栏目树"
        :data="treeData"
        node-key="id"
        :props="{ label: 'label', children: 'children' }"
        highlight-current
        default-expand-all
        @node-click="handleTreeNodeClick"
      />
      <!-- LC_DYNAMIC_END -->
    </div>

    <!-- 右侧主区域 -->
    <div class="right-panel">
      <!-- 查询条件区域（不显示查询/重置按钮） -->
      <div class="search-section">
        <el-form :model="queryParams" inline>
          <!-- LC_DYNAMIC_START: field_title -->
          <el-form-item label="标题" prop="title">
            <!-- SFC_FIELD:title -->
          </el-form-item>
          <!-- LC_DYNAMIC_END -->
          <!-- LC_DYNAMIC_START: field_nrfb_zuozhe -->
          <el-form-item label="作者" prop="nrfb_zuozhe">
            <!-- SFC_FIELD:nrfb_zuozhe -->
          </el-form-item>
          <!-- LC_DYNAMIC_END -->
          <!-- LC_DYNAMIC_START: field_nrfb_shenhe_zhuangtai -->
          <el-form-item label="审核状态" prop="nrfb_shenhe_zhuangtai">
            <!-- SFC_FIELD:nrfb_shenhe_zhuangtai -->
          </el-form-item>
          <!-- LC_DYNAMIC_END -->
          <!-- LC_DYNAMIC_START: field_nrfb_fabu_riqi -->
          <el-form-item label="发布日期" prop="nrfb_fabu_riqi">
            <!-- SFC_FIELD:nrfb_fabu_riqi -->
          </el-form-item>
          <!-- LC_DYNAMIC_END -->
        </el-form>
      </div>

      <!-- 操作按钮区域 -->
      <div class="toolbar-section">
        <el-button type="primary" @click="handleQuery">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
        <el-button @click="showAdvancedSearch">高级查询</el-button>
        <el-button type="primary" @click="handleAdd">添加</el-button>
        <el-button :disabled="!selectedRow" @click="handleEdit">修改</el-button>
        <el-button :disabled="!selectedRow" @click="handleView">查看</el-button>
        <el-button @click="handleImport">导入</el-button>
        <el-button @click="handleExport">导出</el-button>
        <el-button @click="batchSetTop">批量置顶</el-button>
        <el-button @click="batchRecommend">批量推荐</el-button>
        <el-button @click="batchAudit">批量审核</el-button>
      </div>

      <!-- 数据列表区域 -->
      <div class="table-section">
        <!-- LC_DYNAMIC_START: table_lc_nrfb -->
        <div
          data-lc-type="table"
          data-lc-table="lc_nrfb"
          data-lc-desc="内容发布列表"
        >
          <!-- SFC_DEFAULT_LIST -->
        </div>
        <!-- LC_DYNAMIC_END -->
      </div>
    </div>

    <!-- 高级查询抽屉 -->
    <el-drawer v-model="drawerVisible" direction="rtl" size="450px" title="高级查询">
      <el-form :model="advancedQueryParams" label-width="120px">
        <!-- LC_DYNAMIC_START: field_title -->
        <el-form-item label="标题" prop="title">
          <!-- SFC_FIELD:title -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: field_fbt -->
        <el-form-item label="副标题" prop="fbt">
          <!-- SFC_FIELD:fbt -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: field_category_id -->
        <el-form-item label="来源" prop="category_id">
          <!-- SFC_FIELD:category_id -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: field_nrfb_zuozhe -->
        <el-form-item label="作者" prop="nrfb_zuozhe">
          <!-- SFC_FIELD:nrfb_zuozhe -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: field_nrfb_lanmu -->
        <el-form-item label="内容栏目" prop="nrfb_lanmu">
          <!-- SFC_FIELD:nrfb_lanmu -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: field_nrfb_fabu_riqi -->
        <el-form-item label="发布日期" prop="nrfb_fabu_riqi">
          <!-- SFC_FIELD:nrfb_fabu_riqi -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: field_create_by -->
        <el-form-item label="创建者ID" prop="create_by">
          <!-- SFC_FIELD:create_by -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: field_create_dept_id -->
        <el-form-item label="创建者所在部门ID" prop="create_dept_id">
          <!-- SFC_FIELD:create_dept_id -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: field_nrfb_guanjianci -->
        <el-form-item label="关键词" prop="nrfb_guanjianci">
          <!-- SFC_FIELD:nrfb_guanjianci -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: field_create_unit_id -->
        <el-form-item label="创建者所在单位ID" prop="create_unit_id">
          <!-- SFC_FIELD:create_unit_id -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: field_nrfb_liulanliang -->
        <el-form-item label="浏览量" prop="nrfb_liulanliang">
          <!-- SFC_FIELD:nrfb_liulanliang -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: field_create_time -->
        <el-form-item label="创建时间" prop="create_time">
          <!-- SFC_FIELD:create_time -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: field_nrfb_shifou_zhiding -->
        <el-form-item label="是否置顶" prop="nrfb_shifou_zhiding">
          <!-- SFC_FIELD:nrfb_shifou_zhiding -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: field_nrfb_shifou_tuijian -->
        <el-form-item label="是否推荐" prop="nrfb_shifou_tuijian">
          <!-- SFC_FIELD:nrfb_shifou_tuijian -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: field_update_time -->
        <el-form-item label="修改时间" prop="update_time">
          <!-- SFC_FIELD:update_time -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: field_nrfb_shenhe_zhuangtai -->
        <el-form-item label="审核状态" prop="nrfb_shenhe_zhuangtai">
          <!-- SFC_FIELD:nrfb_shenhe_zhuangtai -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
        <!-- LC_DYNAMIC_START: field_data_shzt -->
        <el-form-item label="数据审核状态" prop="data_shzt">
          <!-- SFC_FIELD:data_shzt -->
        </el-form-item>
        <!-- LC_DYNAMIC_END -->
      </el-form>
      <template #footer>
        <el-button @click="drawerVisible = false">取消</el-button>
        <el-button type="primary" @click="advancedQuery">查询</el-button>
      </template>
    </el-drawer>

    <!-- 新增 / 修改 / 查看 模态窗口 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="90%"
      top="5vh"
      :close-on-click-modal="false"
      @close="handleDialogClose"
    >
      <dynamic-renderer
        v-if="dialogVisible"
        :path="getRoutePath(formPagePath)"
        :id="formId"
        :mode="formModeVal"
        @success="handleFormSuccess"
      />
      <!-- 关联内容明细操作区域（占位） -->
      <div v-if="showRelatedSection" class="related-section">
        <!-- LC_DYNAMIC_START: related_nrmx -->
        <div data-lc-type="related-table" data-lc-table="lc_nrmx" data-lc-desc="内容明细关联区">
          <!-- SFC_DEFAULT_LIST -->
        </div>
        <!-- LC_DYNAMIC_END -->
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed, watch } from 'vue'
import request from '@/utils/request'
import DynamicRenderer from '@/components/DynamicRenderer'
import { ElMessage } from 'element-plus'

// ---------------------- 路由与表单路径 ----------------------
const formPagePath = '/dynamic/lc_nrfb/nrfbxqy_2707_1'
const getRoutePath = (path) => path // 或 return path

// ---------------------- 栏目树 ----------------------
const treeRef = ref(null)
const treeData = ref([])
const currentCategory = ref('all') // 全部或节点id

// 树节点点击筛选
const handleTreeNodeClick = (data) => {
  // 根节点“全部内容栏目”对应的id约定为 'all'，其他为栏目id
  currentCategory.value = data.id === 'all' ? 'all' : data.id
  selectedRow.value = null
  resetPagination()
  getList()
}

// 加载栏目树数据（数据字典）
const loadCategoryTree = async () => {
  try {
    const res = await request.get('/lowCode/data/dictionary/category', {
      params: { categoryType: 'lc_nrfb_nrfb_lanmu' }
    })
    const raw = res.data || []
    // 构造根节点 + 子节点结构
    treeData.value = [
      {
        id: 'all',
        label: '全部内容栏目',
        children: raw.map((item) => ({ id: item.value, label: item.label }))
      }
    ]
  } catch (e) {
    console.error('获取内容栏目树失败', e)
    treeData.value = [{ id: 'all', label: '全部内容栏目', children: [] }]
  }
}

// ---------------------- 查询 & 列表 ----------------------
const queryParams = reactive({
  title: '',
  nrfb_zuozhe: '',
  nrfb_shenhe_zhuangtai: null,
  nrfb_fabu_riqi: null
})
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const dataList = ref([]) // 平台列表组件将自动绑定此数组
const loading = ref(false)
const selectedRow = ref(null)

const advancedQueryParams = reactive({
  title: '',
  fbt: '',
  category_id: null,
  nrfb_zuozhe: '',
  nrfb_lanmu: null,
  nrfb_fabu_riqi: null,
  create_by: '',
  create_dept_id: '',
  nrfb_guanjianci: '',
  create_unit_id: '',
  nrfb_liulanliang: null,
  create_time: null,
  nrfb_shifou_zhiding: null,
  nrfb_shifou_tuijian: null,
  update_time: null,
  nrfb_shenhe_zhuangtai: null,
  data_shzt: null
})

// 列表数据请求
const getList = async () => {
  loading.value = true
  try {
    const params = {
      ...queryParams,
      categoryId: currentCategory.value !== 'all' ? currentCategory.value : undefined,
      page: page.value,
      pageSize: pageSize.value
    }
    // 清除空值
    Object.keys(params).forEach((key) => {
      if (params[key] === '' || params[key] === null || params[key] === undefined) {
        delete params[key]
      }
    })
    const res = await request.get('/lowCode/data/lc_nrfb/list', { params })
    // 通用解析
    const rows = Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || [])
    dataList.value = rows
    total.value = res.total || (res.data && res.data.total) || 0
  } catch (e) {
    ElMessage.error('获取列表失败')
    dataList.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const handleQuery = () => {
  resetPagination()
  getList()
}

const handleReset = () => {
  queryParams.title = ''
  queryParams.nrfb_zuozhe = ''
  queryParams.nrfb_shenhe_zhuangtai = null
  queryParams.nrfb_fabu_riqi = null
  resetPagination()
  getList()
}

const resetPagination = () => {
  page.value = 1
}

// ---------------------- 高级查询 ----------------------
const drawerVisible = ref(false)

const showAdvancedSearch = () => {
  // 可以回填当前查询参数
  Object.assign(advancedQueryParams, {
    title: queryParams.title,
    nrfb_zuozhe: queryParams.nrfb_zuozhe,
    nrfb_shenhe_zhuangtai: queryParams.nrfb_shenhe_zhuangtai,
    nrfb_fabu_riqi: queryParams.nrfb_fabu_riqi
  })
  drawerVisible.value = true
}

const advancedQuery = () => {
  // 将高级查询参数合并到基础查询，并触发查询（关闭抽屉）
  Object.assign(queryParams, advancedQueryParams)
  drawerVisible.value = false
  handleQuery()
}

// ---------------------- 增删改查模态 ----------------------
const dialogVisible = ref(false)
const dialogTitle = ref('')
const formId = ref(null)
const formModeVal = ref('add') // add, edit, view
const showRelatedSection = computed(() => ['edit', 'view'].includes(formModeVal.value))

const handleAdd = () => {
  formId.value = null
  formModeVal.value = 'add'
  dialogTitle.value = '新增内容发布'
  dialogVisible.value = true
}

const handleEdit = () => {
  if (!selectedRow.value) {
    ElMessage.warning('请选择一条数据')
    return
  }
  formId.value = selectedRow.value.id
  formModeVal.value = 'edit'
  dialogTitle.value = '修改内容发布'
  dialogVisible.value = true
}

const handleView = () => {
  if (!selectedRow.value) {
    ElMessage.warning('请选择一条数据')
    return
  }
  formId.value = selectedRow.value.id
  formModeVal.value = 'view'
  dialogTitle.value = '查看内容发布'
  dialogVisible.value = true
}

const handleDialogClose = () => {
  // 触发刷新（符合 refreshPlan: dialog_close -> getList）
  getList()
}

const handleFormSuccess = () => {
  dialogVisible.value = false
  getList() // form_save_success 时也需要刷新列表
}

// ---------------------- 批量操作（占位） ----------------------
const batchSetTop = () => {
  ElMessage.info('批量置顶功能待实现')
}
const batchRecommend = () => {
  ElMessage.info('批量推荐功能待实现')
}
const batchAudit = () => {
  ElMessage.info('批量审核功能待实现')
}

// ---------------------- 导入导出（占位） ----------------------
const handleImport = () => {
  ElMessage.info('导入功能待实现')
}
const handleExport = () => {
  ElMessage.info('导出功能待实现')
}

// ---------------------- 生命周期 ----------------------
onMounted(() => {
  loadCategoryTree()
  // 默认选中“全部内容栏目”
  getList()
})
</script>

<style scoped>
.nrfb-page {
  display: flex;
  height: 100%;
  overflow: hidden;
}

.left-panel {
  width: 240px;
  flex-shrink: 0;
  border-right: 1px solid #e4e7ed;
  padding: 12px;
  overflow-y: auto;
  background-color: #fafafa;
}

.right-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 16px;
  overflow: hidden;
}

.search-section {
  margin-bottom: 12px;
}

.toolbar-section {
  margin-bottom: 12px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.table-section {
  flex: 1;
  overflow: hidden;
}

.related-section {
  margin-top: 20px;
  padding: 12px;
  border: 1px dashed #dcdfe6;
}
</style>