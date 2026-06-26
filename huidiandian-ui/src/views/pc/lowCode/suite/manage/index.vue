<template>
  <div class="suite-manage-container">
    <!-- 头部横幅：采用和谐的蓝绿渐变与微阴影，营造高级感 -->
    <div class="header-banner">
      <div class="banner-content">
        <h1>🛠️ 应用套件开发工作台</h1>
        <p>支持低代码模型与前端物理源码的一键级联打包，内置 Druid AST 强校验校验引擎，确保上架套件 100% 运行高可用。</p>
      </div>
      <el-button type="primary" size="large" class="glow-button" icon="Plus" @click="handleCreateSuite">
        开发并打包新套件
      </el-button>
    </div>

    <!-- 选项卡与过滤栏 -->
    <div class="filter-wrapper">
      <el-radio-group v-model="activeTab" class="custom-radio-group">
        <el-radio-button label="my">自研套件列表</el-radio-button>
        <el-radio-button label="audit">待审核版本</el-radio-button>
      </el-radio-group>
      <div class="search-box">
        <el-input
          v-model="queryParams.suiteName"
          placeholder="搜索套件名称..."
          clearable
          prefix-icon="Search"
          class="custom-input"
          @input="getList"
        />
      </div>
    </div>

    <!-- 套件列表卡片网格 -->
    <el-skeleton :loading="loading" animated :count="3">
      <template #template>
        <div class="skeleton-card-grid">
          <div class="skeleton-card" v-for="i in 3" :key="i">
            <el-skeleton-item variant="image" class="sk-img" />
            <el-skeleton-item variant="h3" class="sk-h" />
            <el-skeleton-item variant="text" class="sk-t" />
          </div>
        </div>
      </template>
      <template #default>
        <div v-if="suiteList.length === 0" class="empty-state">
          <el-empty description="暂无符合条件的套件记录，点击右上角开始创建吧！" />
        </div>
        <div v-else class="suite-card-grid">
          <div v-for="item in suiteList" :key="item.id" class="suite-card animate-pop">
            <div class="card-header">
              <div class="suite-icon-wrapper">
                <el-icon v-if="item.icon" :size="24"><component :is="item.icon" /></el-icon>
                <span v-else class="icon-fallback">📦</span>
              </div>
              <div class="header-text">
                <h3>{{ item.suiteName }}</h3>
                <span class="suite-code">{{ item.suiteCode }}</span>
              </div>
              <el-tag :type="getStatusTag(item.status)" class="status-tag">
                {{ getStatusText(item.status) }}
              </el-tag>
            </div>
            <p class="card-desc">{{ item.description || '暂无详细描述信息。' }}</p>
            <div class="card-meta">
              <div class="meta-item">
                <span class="label">最初研发:</span>
                <span class="val">{{ item.ownerSubApp || '主系统' }}</span>
              </div>
              <div class="meta-item">
                <span class="label">可见范围:</span>
                <el-tag size="small" effect="plain" :type="item.visibility === '0' ? 'success' : 'warning'">
                  {{ getVisibilityText(item.visibility) }}
                </el-tag>
              </div>
            </div>
            <div class="card-actions">
              <el-button type="primary" size="small" plain icon="Collection" @click="viewVersions(item)">
                版本历史
              </el-button>
              <el-button 
                v-if="activeTab === 'audit' && item.status === '0'"
                type="success" 
                size="small" 
                icon="Check" 
                @click="handlePublish(item)"
              >
                同意发布
              </el-button>
            </div>
          </div>
        </div>
      </template>
    </el-skeleton>

    <!-- 分页 -->
    <div class="pagination-container" v-if="suiteList.length > 0">
      <el-pagination
        v-model:current-page="queryParams.pageNum"
        v-model:page-size="queryParams.pageSize"
        :page-sizes="[6, 12, 18]"
        layout="total, sizes, prev, pager, next, jumper"
        :total="total"
        @size-change="getList"
        @current-change="getList"
      />
    </div>

    <!-- 创建/打包套件 Dialog -->
    <el-dialog
      v-model="createDialogVisible"
      title="🛠️ 创建并打包新套件"
      width="780px"
      destroy-on-close
      class="custom-dialog"
    >
      <div v-if="packProgress.packing" class="pack-progress-overlay">
        <div class="progress-box">
          <el-progress type="circle" :percentage="packProgress.percent" :status="packProgress.status" />
          <h3>{{ packProgress.tip }}</h3>
          <p>正在拉取低代码模型，并通过 Druid AST 强校验引擎进行全级联依赖分析，请稍候...</p>
        </div>
      </div>

      <el-form :model="form" :rules="rules" ref="formRef" label-width="110px" class="custom-form">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="套件编码" prop="suiteCode">
              <el-input v-model="form.suiteCode" placeholder="如: attendance (只能输入英文字母、数字和下划线)" @input="filterSuiteCode" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="套件名称" prop="suiteName">
              <el-input v-model="form.suiteName" placeholder="如: 考勤管理套件" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="版本号" prop="versionNum">
              <el-input v-model="form.versionNum" placeholder="如: v1.0.0" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="展示图标" prop="icon">
              <el-select v-model="form.icon" placeholder="请选择展示图标" style="width: 100%">
                <el-option label="🛠️ 锤子" value="Tools" />
                <el-option label="📅 日历" value="Calendar" />
                <el-option label="📊 图表" value="Histogram" />
                <el-option label="💼 钱夹" value="Wallet" />
                <el-option label="👤 用户" value="User" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="套件描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="2" placeholder="请输入本套件的业务功能描述..." />
        </el-form-item>

        <el-form-item label="依赖其它套件">
          <el-select
            v-model="form.dependencies"
            multiple
            filterable
            allow-create
            default-first-option
            placeholder="输入所依赖的其它套件编码（如: salary）"
            style="width: 100%"
          />
        </el-form-item>

        <!-- 模型多选列表：级联打包核心 -->
        <el-form-item label="模型" prop="modelTableIds">
          <div class="model-selection-box">
            <div v-if="selectedModelMap.size > 0" class="selected-tags">
              <el-tag
                v-for="[id, model] in selectedModelMap"
                :key="id"
                closable
                @close="removeSelectedModel(id)"
              >
                {{ model.tableName }} - {{ model.moduleName }}
              </el-tag>
            </div>
            <div v-else class="empty-hint">
              <span>暂无选中模型，请点击下方按钮选择</span>
            </div>
            <el-button type="primary" plain icon="Plus" @click="openModelSelectDialog">
              选择模型
            </el-button>
          </div>
        </el-form-item>

        <!-- 关联页面选择 -->
        <el-form-item label="关联页面">
          <div class="related-page-box">
            <div class="related-page-header">
              <span class="related-page-tip">
                <el-icon><InfoFilled /></el-icon>
                从已选模型中自动检索关联的低代码页面，勾选后一并打包进套件
              </span>
              <el-button
                type="primary"
                plain
                size="small"
                icon="Search"
                :loading="relatedPageLoading"
                :disabled="selectedModelMap.size === 0"
                @click="loadRelatedPages"
              >
                查找关联页面
              </el-button>
            </div>
            <div v-if="relatedPageList.length > 0" class="related-page-list">
              <el-checkbox-group v-model="form.pageIds">
                <div v-for="page in relatedPageList" :key="page.id" class="related-page-item">
                  <el-checkbox :label="page.id">
                    <span class="page-name">{{ page.pageName }}</span>
                    <el-tag size="small" type="info" style="margin-left: 6px">{{ page.pageCode }}</el-tag>
                    <el-tag size="small" effect="plain" style="margin-left: 4px">{{ page.terminalType || 'pc' }}</el-tag>
                  </el-checkbox>
                </div>
              </el-checkbox-group>
            </div>
            <div v-else-if="relatedPageSearched" class="related-page-empty">
              <el-icon><WarningFilled /></el-icon>
              <span>未检索到关联页面，套件将仅包含模型元数据与SQL脚本</span>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="发布日志" prop="releaseNote">
          <el-input v-model="form.releaseNote" type="textarea" :rows="2" placeholder="请输入当前版本的更新迭代日志..." />
        </el-form-item>
      </el-form>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="createDialogVisible = false">取 消</el-button>
          <el-button type="primary" @click="submitPackForm">开始打包并提交</el-button>
        </span>
      </template>
    </el-dialog>

    <!-- 版本历史 Dialog -->
    <el-dialog v-model="versionDialogVisible" :title="'📦 ' + currentSuiteName + ' - 版本发布历史'" width="680px">
      <el-timeline v-if="versionList.length > 0" class="version-timeline">
        <el-timeline-item
          v-for="ver in versionList"
          :key="ver.id"
          :timestamp="parseTime(ver.createTime)"
          placement="top"
          type="primary"
        >
          <el-card class="version-card">
            <div class="ver-header">
              <h4>版本: {{ ver.versionNum }}</h4>
              <el-tag size="small" type="info">发布人: {{ ver.createBy }}</el-tag>
            </div>
            <p class="release-note"><strong>更新日志: </strong>{{ ver.releaseNote || '无' }}</p>
            <div class="ver-paths">
              <div><small>📝 元数据路径: {{ ver.metadataPath }}</small></div>
              <div><small>🗄️ SQL脚本路径: {{ ver.dbScriptPath }}</small></div>
              <div v-if="ver.frontPackagePath"><small>🎨 前端包路径: {{ ver.frontPackagePath }}</small></div>
            </div>
          </el-card>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="暂无版本历史记录" />
    </el-dialog>

    <!-- 模型选择 Dialog -->
    <el-dialog
      v-model="modelSelectDialogVisible"
      title="选择低代码模型"
      width="720px"
      class="custom-dialog"
    >
      <div class="model-search-bar">
        <el-input
          v-model="modelSearchParams.tableName"
          placeholder="搜索物理表名或描述..."
          clearable
          prefix-icon="Search"
          class="custom-input"
          @input="loadModelTableList"
        />
      </div>
      <el-table
        ref="modelSelectTableRef"
        :data="modelTableList"
        style="width: 100%"
        class="compact-table"
        @selection-change="handleModelSelectChange"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column property="tableName" label="物理表名" width="180" />
        <el-table-column property="moduleName" label="模块名称" />
      </el-table>
      <div class="model-pagination">
        <el-pagination
          v-model:current-page="modelSearchParams.page"
          v-model:page-size="modelSearchParams.size"
          :page-sizes="[10, 20, 30]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="modelTableTotal"
          @size-change="loadModelTableList"
          @current-change="loadModelTableList"
        />
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="modelSelectDialogVisible = false">取 消</el-button>
          <el-button type="primary" @click="confirmModelSelect">确 定</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, watch, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listSuite, getSuiteVersions, applyUploadSuite, publishSuite, getRelatedPages } from '@/api/lowCode/suite'
import { listModelTable } from '@/api/lowCode/model'
import { parseTime } from '@/utils/huidiandian'

const activeTab = ref('my')
const loading = ref(false)
const suiteList = ref([])
const total = ref(0)

const queryParams = ref({
  pageNum: 1,
  pageSize: 6,
  suiteName: '',
  status: undefined
})

// 监听tab变化，重置参数重新加载
watch(activeTab, (newTab) => {
  queryParams.value.pageNum = 1
  if (newTab === 'audit') {
    queryParams.value.status = '0' // 待审核
  } else {
    queryParams.value.status = undefined
  }
  getList()
})

const getList = () => {
  loading.value = true
  listSuite(queryParams.value).then(res => {
    suiteList.value = res.rows
    total.value = res.total
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

// 状态标识
const getStatusTag = (status) => {
  switch (status) {
    case '0': return 'warning'
    case '1': return 'success'
    case '2': return 'danger'
    default: return 'info'
  }
}
const getStatusText = (status) => {
  switch (status) {
    case '0': return '待审核'
    case '1': return '已发布'
    case '2': return '已下线'
    default: return '未知'
  }
}
const getVisibilityText = (visibility) => {
  switch (visibility) {
    case '0': return '公开可见'
    case '1': return '私有可见'
    case '2': return '授权白名单'
    default: return '公开'
  }
}

// 版本历史查看
const versionDialogVisible = ref(false)
const currentSuiteName = ref('')
const versionList = ref([])
const viewVersions = (suite) => {
  currentSuiteName.value = suite.suiteName
  getSuiteVersions(suite.id).then(res => {
    versionList.value = res.data
    versionDialogVisible.value = true
  })
}

// 同意发布上架
const handlePublish = (suite) => {
  ElMessageBox.confirm(`确认审核通过并正式上架发布应用套件 [${suite.suiteName}] 吗？`, '提示', {
    type: 'warning'
  }).then(() => {
    publishSuite(suite.id).then(() => {
      ElMessage.success('应用套件已成功发布上架，市场终端即可下载！')
      getList()
    })
  })
}

// 打包创建套件
const createDialogVisible = ref(false)
const formRef = ref(null)
const form = ref({
  suiteCode: '',
  suiteName: '',
  description: '',
  icon: 'Tools',
  dependencies: [],
  versionNum: 'v1.0.0',
  releaseNote: '',
  modelTableIds: [],
  vueSourceDirs: [],
  pageIds: []
})

const rules = {
  suiteCode: [
    { required: true, message: '请输入套件唯一编码', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: '套件编码只能包含英文字母、数字和下划线', trigger: 'blur' }
  ],
  suiteName: [{ required: true, message: '请输入套件中文名称', trigger: 'blur' }],
  versionNum: [{ required: true, message: '请输入首发版本号', trigger: 'blur' }],
  modelTableIds: [{ required: true, message: '请至少勾选一个所包含的模型表', trigger: 'change' }],
  releaseNote: [{ required: true, message: '请输入版本更新日志', trigger: 'blur' }]
}

// 模型选择相关状态
const modelSelectDialogVisible = ref(false)
const modelSelectTableRef = ref(null)
const modelTableList = ref([])
const modelTableTotal = ref(0)
const modelSearchParams = ref({
  page: 1,
  size: 10,
  tableName: '',
  moduleName: ''
})
const selectedModelMap = ref(new Map())

const handleCreateSuite = () => {
  form.value = {
    suiteCode: '',
    suiteName: '',
    description: '',
    icon: 'Tools',
    dependencies: [],
    versionNum: 'v1.0.0',
    releaseNote: '',
    modelTableIds: [],
    vueSourceDirs: [],
    pageIds: []
  }
  selectedModelMap.value = new Map()
  relatedPageList.value = []
  relatedPageSearched.value = false
  createDialogVisible.value = true
}

const filterSuiteCode = () => {
  form.value.suiteCode = form.value.suiteCode.replace(/[^a-zA-Z0-9_]/g, '')
}

const openModelSelectDialog = () => {
  modelSearchParams.value = {
    page: 1,
    size: 10,
    tableName: '',
    moduleName: ''
  }
  modelSelectDialogVisible.value = true
  nextTick(() => {
    loadModelTableList()
  })
}

const loadModelTableList = () => {
  listModelTable(modelSearchParams.value).then(res => {
    const dataObj = res.data || res
    modelTableList.value = Array.isArray(dataObj.rows) ? dataObj.rows : (Array.isArray(dataObj.records) ? dataObj.records : [])
    modelTableTotal.value = Number(dataObj.total) || 0
    nextTick(() => {
      if (modelSelectTableRef.value && selectedModelMap.value.size > 0) {
        modelTableList.value.forEach(item => {
          if (selectedModelMap.value.has(item.id)) {
            modelSelectTableRef.value.toggleRowSelection(item, true)
          }
        })
      }
    })
  })
}

const handleModelSelectChange = (val) => {
  modelTableList.value.forEach(item => {
    const isSelected = val.some(v => v.id === item.id)
    if (isSelected) {
      selectedModelMap.value.set(item.id, item)
    } else {
      selectedModelMap.value.delete(item.id)
    }
  })
}

const removeSelectedModel = (id) => {
  selectedModelMap.value.delete(id)
  updateModelTableIds()
}

const updateModelTableIds = () => {
  form.value.modelTableIds = Array.from(selectedModelMap.value.keys())
}

const confirmModelSelect = () => {
  updateModelTableIds()
  modelSelectDialogVisible.value = false
}

// 前端源码目录列表操作
const addSourceDir = () => {
  form.value.vueSourceDirs.push('')
}
const removeSourceDir = (idx) => {
  form.value.vueSourceDirs.splice(idx, 1)
}

// 关联页面查找
const relatedPageLoading = ref(false)
const relatedPageList = ref([])
const relatedPageSearched = ref(false)

const loadRelatedPages = () => {
  const modelIds = Array.from(selectedModelMap.value.keys())
  if (modelIds.length === 0) return
  relatedPageLoading.value = true
  getRelatedPages(modelIds).then(res => {
    relatedPageList.value = res.data || []
    relatedPageSearched.value = true
    // 默认全选
    form.value.pageIds = relatedPageList.value.map(p => p.id)
  }).catch(() => {
    ElMessage.warning('查询关联页面失败')
  }).finally(() => {
    relatedPageLoading.value = false
  })
}

// 打包自检进度条控制
const packProgress = ref({
  packing: false,
  percent: 0,
  tip: '初始化打包自检流程...',
  status: ''
})

const submitPackForm = () => {
  updateModelTableIds()
  formRef.value.validate(valid => {
    if (valid) {
      packProgress.value.packing = true
      packProgress.value.percent = 10
      packProgress.value.status = ''
      packProgress.value.tip = '正在扫描模型元数据及物理列结构...'

      setTimeout(() => {
        packProgress.value.percent = 40
        packProgress.value.tip = 'Druid AST 语法树级联解析 SQL 与依赖完整性...'
      }, 800)

      setTimeout(() => {
        packProgress.value.percent = 70
        packProgress.value.tip = '正在物理打包前端 Vue 物理源码与建表 DDL...'
      }, 1500)

      applyUploadSuite(form.value).then(res => {
        packProgress.value.percent = 100
        packProgress.value.status = 'success'
        packProgress.value.tip = '套件强校验打包自检通过，上架申请已成功提交！'
        
        setTimeout(() => {
          packProgress.value.packing = false
          createDialogVisible.value = false
          getList()
        }, 1200)
      }).catch(err => {
        packProgress.value.percent = 80
        packProgress.value.status = 'exception'
        packProgress.value.tip = '依赖检查或物理校验不通过，打包已拦截！'
        
        setTimeout(() => {
          packProgress.value.packing = false
        }, 3000)
      })
    }
  })
}

onMounted(() => {
  getList()
})
</script>

<style scoped>
.suite-manage-container {
  padding: 24px;
  background-color: #f7f9fc;
  min-height: calc(100vh - 84px);
}

.header-banner {
  background: linear-gradient(135deg, #1f70e6 0%, #10b981 100%);
  border-radius: 12px;
  padding: 30px;
  color: white;
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  box-shadow: 0 8px 24px rgba(31, 112, 230, 0.15);
}

.banner-content h1 {
  font-size: 26px;
  margin: 0 0 10px 0;
  font-weight: 700;
}

.banner-content p {
  font-size: 14px;
  margin: 0;
  opacity: 0.9;
}

.glow-button {
  box-shadow: 0 4px 15px rgba(255, 255, 255, 0.3);
  transition: all 0.3s ease;
}
.glow-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(255, 255, 255, 0.4);
}

.filter-wrapper {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.custom-radio-group :deep(.el-radio-button__inner) {
  padding: 10px 24px;
  font-weight: 600;
}

.custom-input :deep(.el-input__wrapper) {
  border-radius: 8px;
}

.suite-card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 20px;
}

.suite-card {
  background-color: white;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.04);
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  display: flex;
  flex-direction: column;
}
.suite-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 24px rgba(0, 0, 0, 0.08);
}

.card-header {
  display: flex;
  align-items: center;
  margin-bottom: 12px;
  position: relative;
}

.suite-icon-wrapper {
  width: 48px;
  height: 48px;
  background-color: #f0f5ff;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #1f70e6;
  margin-right: 12px;
}

.icon-fallback {
  font-size: 24px;
}

.header-text h3 {
  font-size: 16px;
  margin: 0;
  font-weight: 600;
  color: #2c3e50;
}

.suite-code {
  font-size: 12px;
  color: #94a3b8;
}

.status-tag {
  margin-left: auto;
  font-weight: 600;
}

.card-desc {
  font-size: 13px;
  color: #64748b;
  margin: 0 0 16px 0;
  line-height: 1.6;
  flex-grow: 1;
}

.card-meta {
  border-top: 1px solid #f1f5f9;
  border-bottom: 1px solid #f1f5f9;
  padding: 10px 0;
  margin-bottom: 16px;
  display: flex;
  justify-content: space-between;
}

.meta-item {
  font-size: 12px;
}
.meta-item .label {
  color: #94a3b8;
  margin-right: 4px;
}
.meta-item .val {
  color: #475569;
  font-weight: 600;
}

.card-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.animate-pop {
  animation: popIn 0.4s ease-out;
}

@keyframes popIn {
  0% { transform: scale(0.95); opacity: 0; }
  100% { transform: scale(1); opacity: 1; }
}

.skeleton-card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 20px;
}
.skeleton-card {
  background: white;
  padding: 20px;
  border-radius: 12px;
  border: 1px solid #e2e8f0;
}
.sk-img {
  width: 48px;
  height: 48px;
  margin-bottom: 12px;
}
.sk-h {
  width: 60%;
  height: 20px;
  margin-bottom: 8px;
}
.sk-t {
  width: 100%;
  height: 40px;
}

.pagination-container {
  margin-top: 24px;
  display: flex;
  justify-content: flex-end;
}

.pack-progress-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(255, 255, 255, 0.95);
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: center;
}

.progress-box {
  text-align: center;
  max-width: 450px;
  padding: 20px;
}

.progress-box h3 {
  font-size: 18px;
  color: #1f70e6;
  margin: 15px 0 10px 0;
}

.progress-box p {
  font-size: 13px;
  color: #94a3b8;
  margin: 0;
}

.model-selection-box {
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 16px;
  background-color: #fafbfc;
}

.selected-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.empty-hint {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 20px 0;
  color: #94a3b8;
  font-size: 14px;
}

.empty-icon {
  color: #cbd5e1;
}

.model-search-bar {
  margin-bottom: 16px;
}

.model-pagination {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.compact-table :deep(.el-table__row) {
  height: 36px;
}

.version-timeline {
  padding: 10px;
}

.version-card {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.02);
  border-radius: 8px;
}

.ver-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.ver-header h4 {
  font-size: 14px;
  margin: 0;
  font-weight: 700;
  color: #1f70e6;
}

.release-note {
  font-size: 13px;
  color: #475569;
  margin: 0 0 10px 0;
}

.ver-paths {
  border-top: 1px dashed #f1f5f9;
  padding-top: 8px;
  color: #94a3b8;
  line-height: 1.5;
}

/* 前端源码目录多行列表 */
.source-dir-list {
  width: 100%;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 12px;
  background-color: #fafbfc;
}

.source-dir-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.source-dir-row .dir-input {
  flex: 1;
}

.dir-empty-hint {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #94a3b8;
  font-size: 13px;
  padding: 8px 0;
}

/* 关联页面查找区域 */
.related-page-box {
  width: 100%;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 12px;
  background-color: #fafbfc;
}

.related-page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.related-page-tip {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  color: #94a3b8;
}

.related-page-list {
  max-height: 160px;
  overflow-y: auto;
  border-top: 1px solid #f1f5f9;
  padding-top: 8px;
}

.related-page-item {
  padding: 4px 0;
  display: flex;
  align-items: center;
}

.related-page-empty {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #f59e0b;
  padding: 6px 0;
  border-top: 1px solid #f1f5f9;
}

.page-name {
  font-size: 13px;
  color: #334155;
}
</style>
