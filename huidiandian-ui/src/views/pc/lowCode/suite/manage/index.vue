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

    <!-- 套件开发说明文档：折叠面板，设计精美且支持收起 -->
    <div class="guide-card">
      <el-collapse v-model="activeCollapse" class="custom-collapse">
        <el-collapse-item name="guide">
          <template #title>
            <div class="guide-title">
              <el-icon class="title-icon"><InfoFilled /></el-icon>
              <span>📘 低代码套件开发与打包说明指南</span>
            </div>
          </template>
          <div class="guide-content">
            <el-row :gutter="24">
              <el-col :span="12">
                <div class="guide-section">
                  <h4>💡 场景说明</h4>
                  <div class="scene-item">
                    <div class="scene-badge new">新增套件</div>
                    <p>当填写的 <strong>“套件编码”</strong> 在系统中<strong>从未被创建</strong>时（且没有其他应用占用此编码），本次操作将被视作<strong>新增套件</strong>。上架并通过审核后，应用市场会新增上架该产品，建议首发版本号为 <code>v1.0.0</code>。</p>
                  </div>
                  <div class="scene-item">
                    <div class="scene-badge update">更新套件</div>
                    <p>当填写的 <strong>“套件编码”</strong> 是<strong>已创建</strong>的自研套件，且版本号<strong>高于已发布版本</strong>（例如从 <code>v1.0.0</code> 升级至 <code>v1.0.1</code> 或 <code>v1.1.0</code>）时，系统自动识别为该套件的<strong>版本迭代/升级更新</strong>。新版本审核通过后，已安装用户可一键执行增量升级，系统会自动处理物理表结构演进，并保留用户的二次定制页面数据。</p>
                  </div>
                </div>
              </el-col>
              <el-col :span="12">
                <div class="guide-section">
                  <h4>⚙️ 核心功能点及字段描述</h4>
                  <ul class="feature-list">
                    <li>
                      <strong>套件编码：</strong>
                      <span>套件的全局唯一物理标识（仅限字母、数字、下划线），一经定义不可更改。所有导出的 SQL、元数据凭证将以此编码为前缀或命名绑定。</span>
                    </li>
                    <li>
                      <strong>版本号：</strong>
                      <span>遵循语义化版本规范（格式如 <code>vX.Y.Z</code>），重大变更或破坏性更新建议递增主版本号。</span>
                    </li>
                    <li>
                      <strong>依赖套件：</strong>
                      <span>本套件如果存在外键引用、页面引用等依赖其他套件表的情况，在此填写其套件编码。市场安装时，系统会自动进行前置拓扑依赖自检，引导用户先安装依赖项。</span>
                    </li>
                    <li>
                      <strong>包含模型：</strong>
                      <span>选择该套件所拥有的低代码数据模型。打包时，系统将通过 Druid AST 引擎解析并自动导出建表 DDL SQL 脚本和元数据。</span>
                    </li>
                    <li>
                      <strong>关联页面：</strong>
                      <span>基于选择的模型自动反向检索出所有关联引用的低代码页面，勾选后其前端 Vue 源码包将一并级联打包进套件，实现“模型+页面”一体化分发。</span>
                    </li>
                  </ul>
                </div>
              </el-col>
            </el-row>
          </div>
        </el-collapse-item>
      </el-collapse>
    </div>

    <div class="filter-wrapper">
      <el-radio-group v-model="activeTab" class="custom-radio-group">
        <el-radio-button label="my">自研套件列表</el-radio-button>
        <el-radio-button v-if="isMainApp && checkPermi(['lowcode:suite:publish'])" label="audit">待审核版本</el-radio-button>
      </el-radio-group>
      <div class="search-box">
        <el-input
          v-model="queryParams.suiteName"
          placeholder="搜索套件名称..."
          clearable
          prefix-icon="Search"
          class="custom-input"
          style="width: 280px; margin-right: 15px;"
          @keyup.enter="handleQuery"
        />
        <el-input
          v-model="queryParams.suiteCode"
          placeholder="搜索套件唯一编码..."
          clearable
          prefix-icon="Key"
          class="custom-input"
          style="width: 280px; margin-right: 15px;"
          @keyup.enter="handleQuery"
        />
        <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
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
                <span class="val">{{ item.ownerAppName || '主系统' }}</span>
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
                v-if="activeTab === 'audit' && item.status === '0' && isMainApp && checkPermi(['lowcode:suite:publish'])"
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
    <div class="pagination-container" v-if="total > 0">
      <pagination
        v-show="total > 0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        :page-sizes="[6, 12, 18, 24]"
        @pagination="getList"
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
                <el-option value="Tools">
                  <span class="icon-option"><el-icon><component :is="'Tools'" /></el-icon>锤子</span>
                </el-option>
                <el-option value="Calendar">
                  <span class="icon-option"><el-icon><component :is="'Calendar'" /></el-icon>日历</span>
                </el-option>
                <el-option value="Histogram">
                  <span class="icon-option"><el-icon><component :is="'Histogram'" /></el-icon>图表</span>
                </el-option>
                <el-option value="Wallet">
                  <span class="icon-option"><el-icon><component :is="'Wallet'" /></el-icon>钱夹</span>
                </el-option>
                <el-option value="User">
                  <span class="icon-option"><el-icon><component :is="'User'" /></el-icon>用户</span>
                </el-option>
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
                自动检索模型及其分类节点下的关联低代码页面，勾选后一并打包进套件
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
            <div v-if="relatedPageGroupList.length > 0" class="related-page-tabs-container">
              <el-tabs v-model="activeRelatedTab" class="related-page-tabs">
                <el-tab-pane
                  v-for="group in relatedPageGroupList"
                  :key="group.groupName"
                  :name="group.groupName"
                >
                  <template #label>
                    <span class="tab-label-title">
                      {{ group.groupName }}
                      <el-tag size="small" round type="info" style="margin-left: 4px">{{ group.pages.length }}</el-tag>
                    </span>
                  </template>
                  <div class="related-page-list">
                    <el-checkbox-group v-model="form.pageIds">
                      <div v-for="page in group.pages" :key="page.id" class="related-page-item">
                        <el-checkbox :label="page.id">
                          <span class="page-name">{{ page.pageName }}</span>
                          <el-tag size="small" type="info" style="margin-left: 6px">{{ page.pageCode }}</el-tag>
                          <el-tag size="small" effect="plain" style="margin-left: 4px">{{ page.terminalType || 'pc' }}</el-tag>
                        </el-checkbox>
                      </div>
                    </el-checkbox-group>
                  </div>
                </el-tab-pane>
              </el-tabs>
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
      width="900px"
      class="custom-dialog"
    >
      <div class="dialog-transfer-layout">
        <!-- 左侧可选列表 (树形分类展示) -->
        <div class="transfer-left" v-loading="treeLoading">
          <div class="model-search-bar">
            <el-input
              v-model="filterText"
              placeholder="搜索物理表名、描述或分类..."
              clearable
              prefix-icon="Search"
              class="custom-input"
            />
          </div>
          <div class="tree-scroll-container">
            <el-tree
              ref="modelSelectTreeRef"
              :data="modelTreeData"
              show-checkbox
              node-key="treeId"
              :props="defaultProps"
              :filter-node-method="filterNode"
              @check="handleTreeCheck"
              class="model-select-tree"
            />
          </div>
        </div>

        <!-- 右侧已选模型列表 -->
        <div class="transfer-right">
          <div class="selected-header">
            <span>已选模型 ({{ dialogSelectedMap.size }})</span>
            <el-button type="text" size="small" @click="clearAllDialogSelected" :disabled="dialogSelectedMap.size === 0">清空</el-button>
          </div>
          <div v-if="dialogSelectedMap.size > 0" class="selected-list">
            <div v-for="[id, model] in dialogSelectedMap" :key="id" class="selected-item">
              <div class="model-info">
                <span class="model-name" :title="model.tableName">{{ model.tableName }}</span>
                <span class="model-desc" :title="model.moduleName">{{ model.moduleName }}</span>
              </div>
              <el-button
                type="text"
                icon="Close"
                circle
                class="remove-btn"
                @click="removeDialogSelectedModel(id)"
              />
            </div>
          </div>
          <div v-else class="selected-empty">
            <el-icon><InfoFilled /></el-icon>
            <span>请从左侧列表勾选模型</span>
          </div>
        </div>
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
import { ref, onMounted, watch, nextTick, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listSuite, getSuiteVersions, applyUploadSuite, publishSuite, getRelatedPages } from '@/api/lowCode/suite'
import { listModelTable } from '@/api/lowCode/model'
import { listCategoryTree } from '@/api/system/categoryTree'
import { parseTime } from '@/utils/huidiandian'
import { checkPermi } from '@/utils/permission'
import Pagination from '@/components/Pagination'

const isMainApp = computed(() => {
  const appId = sessionStorage.getItem('App-Id')
  return !appId || appId === '' || appId === '_MAIN_'
})

const activeCollapse = ref(['guide'])
const activeTab = ref('my')
const loading = ref(false)
const suiteList = ref([])
const total = ref(0)

const queryParams = ref({
  pageNum: 1,
  pageSize: 12,
  suiteName: '',
  suiteCode: '',
  status: undefined
})

const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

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
    case '3': return 'info'
    default: return 'info'
  }
}
const getStatusText = (status) => {
  switch (status) {
    case '0': return '待审核'
    case '1': return '已发布'
    case '2': return '已下线'
    case '3': return '编译中'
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
const dialogSelectedMap = ref(new Map()) // Dialog 内的临时选择状态

// 模型选择相关状态 (树形结构)
const modelSelectTreeRef = ref(null)
const modelTreeData = ref([])
const treeLoading = ref(false)
const filterText = ref('')
const defaultProps = {
  children: 'children',
  label: 'label'
}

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
  dialogSelectedMap.value = new Map()
  relatedPageList.value = []
  relatedPageGroupList.value = []
  activeRelatedTab.value = ''
  relatedPageSearched.value = false
  createDialogVisible.value = true
}

const filterSuiteCode = () => {
  form.value.suiteCode = form.value.suiteCode.replace(/[^a-zA-Z0-9_]/g, '')
}

// 监听搜索词变化，触发树组件搜索
watch(filterText, (val) => {
  if (modelSelectTreeRef.value) {
    modelSelectTreeRef.value.filter(val)
  }
})

// 树节点模糊过滤函数
const filterNode = (value, data) => {
  if (!value) return true
  const label = (data.label || '').toLowerCase()
  return label.indexOf(value.toLowerCase()) !== -1
}

const openModelSelectDialog = () => {
  filterText.value = ''
  // 打开对话框时，克隆当前的已选状态
  dialogSelectedMap.value = new Map(selectedModelMap.value)
  modelSelectDialogVisible.value = true
  nextTick(() => {
    loadModelTreeData()
  })
}

// 拉取全量分类与全量模型表并融合成树
const loadModelTreeData = () => {
  treeLoading.value = true
  Promise.all([
    listCategoryTree({ categoryType: 'module_type' }),
    listModelTable({ page: 1, size: 10000 })
  ]).then(([catRes, modelRes]) => {
    const categories = catRes.data || []
    const catMap = {}
    categories.forEach(c => {
      const nodeName = c.label || c.name || '';
      catMap[c.id] = {
        treeId: 'cat_' + c.id,
        id: c.id,
        label: nodeName,
        name: nodeName,
        children: [],
        parentId: c.parentId
      }
    })

    const roots = []
    categories.forEach(c => {
      const node = catMap[c.id]
      if (c.parentId && catMap[c.parentId]) {
        catMap[c.parentId].children.push(node)
      } else {
        roots.push(node)
      }
    })

    const modelsObj = modelRes.data || modelRes
    const allModels = Array.isArray(modelsObj.rows) ? modelsObj.rows : (Array.isArray(modelsObj.records) ? modelsObj.records : [])
    
    const unclassifiedNode = {
      treeId: 'cat_unclassified',
      id: 'unclassified',
      label: '未分类模型',
      name: '未分类模型',
      children: []
    }

    allModels.forEach(m => {
      let displayComment = m.moduleName || m.tableComment || '';
      if (m.moduleName && m.tableComment && m.moduleName !== m.tableComment) {
        displayComment = `${m.moduleName} - ${m.tableComment}`;
      }
      const modelNodeName = `${m.tableName}${displayComment ? ' (' + displayComment + ')' : ''}`;
      const modelNode = {
        treeId: 'model_' + m.id,
        id: m.id,
        label: modelNodeName,
        name: modelNodeName,
        isModel: true,
        tableName: m.tableName,
        moduleName: m.moduleName || '未分类',
        raw: m
      }

      if (m.categoryId && catMap[m.categoryId]) {
        catMap[m.categoryId].children.push(modelNode)
      } else {
        unclassifiedNode.children.push(modelNode)
      }
    })

    if (unclassifiedNode.children.length > 0) {
      roots.push(unclassifiedNode)
    }

    // 过滤掉下属无模型表的空分类节点
    const filterEmptyCategories = (nodes) => {
      return nodes.filter(node => {
        if (node.isModel) return true
        if (node.children && node.children.length > 0) {
          node.children = filterEmptyCategories(node.children)
          return node.children.length > 0
        }
        return false
      })
    }

    modelTreeData.value = filterEmptyCategories(roots)
    
    // 初始化勾选
    nextTick(() => {
      if (modelSelectTreeRef.value) {
        const checkedKeys = Array.from(dialogSelectedMap.value.keys()).map(id => 'model_' + id)
        modelSelectTreeRef.value.setCheckedKeys(checkedKeys)
      }
    })
    
    treeLoading.value = false
  }).catch(() => {
    treeLoading.value = false
  })
}

// 树勾选触发更新已选 Map
const handleTreeCheck = (data, checkedObj) => {
  const checkedModelIds = new Set()
  checkedObj.checkedNodes.forEach(node => {
    if (node.isModel) {
      checkedModelIds.add(node.id)
    }
  })

  // 1) 增量勾选
  checkedObj.checkedNodes.forEach(node => {
    if (node.isModel && !dialogSelectedMap.value.has(node.id)) {
      dialogSelectedMap.value.set(node.id, node.raw || node)
    }
  })

  // 2) 增量取消勾选
  for (const id of dialogSelectedMap.value.keys()) {
    if (!checkedModelIds.has(id)) {
      dialogSelectedMap.value.delete(id)
    }
  }
}

// 右侧移除某项
const removeDialogSelectedModel = (id) => {
  dialogSelectedMap.value.delete(id)
  if (modelSelectTreeRef.value) {
    const checkedKeys = Array.from(dialogSelectedMap.value.keys()).map(mid => 'model_' + mid)
    modelSelectTreeRef.value.setCheckedKeys(checkedKeys)
  }
}

// 右侧全部清空
const clearAllDialogSelected = () => {
  dialogSelectedMap.value.clear()
  if (modelSelectTreeRef.value) {
    modelSelectTreeRef.value.setCheckedKeys([])
  }
}

const removeSelectedModel = (id) => {
  selectedModelMap.value.delete(id)
  updateModelTableIds()
}

const updateModelTableIds = () => {
  form.value.modelTableIds = Array.from(selectedModelMap.value.keys())
}

const confirmModelSelect = () => {
  // 点击确定时，将临时状态应用到全局已选择状态
  selectedModelMap.value = new Map(dialogSelectedMap.value)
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

// 关联页面查找与分组 (el-tabs)
const relatedPageLoading = ref(false)
const relatedPageList = ref([])
const relatedPageGroupList = ref([])
const activeRelatedTab = ref('')
const relatedPageSearched = ref(false)

const loadRelatedPages = () => {
  const modelIds = Array.from(selectedModelMap.value.keys())
  if (modelIds.length === 0) return
  relatedPageLoading.value = true
  getRelatedPages(modelIds).then(res => {
    relatedPageList.value = res.data || []
    relatedPageSearched.value = true

    // 按模块分类与节点/分类树分组（节点页面固定放在首个 Tab）
    const nodePages = []
    const modelGroupMap = new Map()

    relatedPageList.value.forEach(page => {
      if (page.modelId) {
        // 模型关联的页面：直接使用模块中文名（无中文名时取表名）
        const mName = page.modelModuleName || page.modelTableName || `模型_${page.modelId}`
        if (!modelGroupMap.has(mName)) {
          modelGroupMap.set(mName, [])
        }
        modelGroupMap.get(mName).push(page)
      } else {
        // 未绑定模型的节点/分类树页面
        nodePages.push(page)
      }
    })

    const groups = []

    // 1. 节点页面放在第一个 Tab
    if (nodePages.length > 0) {
      // 如果有具体的分类节点名称，则使用该节点名称，否则为“分类节点页面”
      const firstCatName = nodePages[0].categoryName || '分类节点页面'
      groups.push({
        groupName: firstCatName,
        pages: nodePages
      })
    }

    // 2. 依次添加各大模块的 Tab（直接使用模块中文名）
    for (const [mName, pages] of modelGroupMap.entries()) {
      groups.push({
        groupName: mName,
        pages: pages
      })
    }

    relatedPageGroupList.value = groups
    if (groups.length > 0) {
      activeRelatedTab.value = groups[0].groupName
    }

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

.search-box {
  display: flex;
  align-items: center;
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

.icon-option {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  color: #303133;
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

.related-page-tabs-container {
  border-top: 1px solid #f1f5f9;
  padding-top: 6px;
}

.related-page-tabs :deep(.el-tabs__header) {
  margin-bottom: 8px;
}

.related-page-tabs :deep(.el-tabs__nav-wrap::after) {
  height: 1px;
  background-color: #f1f5f9;
}

.tab-label-title {
  display: inline-flex;
  align-items: center;
  font-size: 13px;
  font-weight: 500;
}

.related-page-list {
  max-height: 160px;
  overflow-y: auto;
  padding-top: 4px;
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

/* 模型选择左右分栏穿梭框布局 */
.dialog-transfer-layout {
  display: flex;
  gap: 20px;
  height: 480px;
}

.transfer-left {
  flex: 1;
  display: flex;
  flex-direction: column;
  border-right: 1px solid #f1f5f9;
  padding-right: 20px;
  overflow: hidden;
}

.transfer-right {
  width: 240px;
  display: flex;
  flex-direction: column;
  background-color: #f8fafc;
  border-radius: 8px;
  padding: 12px;
  border: 1px solid #e2e8f0;
}

.selected-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  font-size: 14px;
  font-weight: 600;
  color: #334155;
  flex-shrink: 0;
}

.selected-list {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.selected-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background-color: white;
  padding: 8px 10px;
  border-radius: 6px;
  border: 1px solid #e2e8f0;
  transition: all 0.2s ease;
}

.selected-item:hover {
  border-color: #cbd5e1;
  background-color: #f1f5f9;
}

.model-info {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  flex: 1;
}

.model-name {
  font-size: 13px;
  font-weight: 500;
  color: #1e293b;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.model-desc {
  font-size: 11px;
  color: #64748b;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  margin-top: 2px;
}

.remove-btn {
  color: #94a3b8;
  padding: 4px;
}

.remove-btn:hover {
  color: #ef4444;
}

.selected-empty {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #94a3b8;
  font-size: 13px;
}

.tree-scroll-container {
  flex: 1;
  overflow-y: auto;
  padding: 8px 4px;
}

.model-select-tree {
  background: transparent;
}

/* 套件开发与打包指南样式 */
.guide-card {
  margin-bottom: 24px;
  background-color: white;
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.03);
  overflow: hidden;
  border: 1px solid #e2e8f0;
}

.custom-collapse {
  border: none !important;
}

.custom-collapse :deep(.el-collapse-item__header) {
  border-bottom: none;
  padding: 0 24px;
  height: 54px;
  background-color: #fcfdfe;
  transition: background-color 0.2s ease;
}

.custom-collapse :deep(.el-collapse-item__header):hover {
  background-color: #f8fafc;
}

.custom-collapse :deep(.el-collapse-item__wrap) {
  border-bottom: none;
  background-color: white;
}

.custom-collapse :deep(.el-collapse-item__content) {
  padding: 20px 24px 24px 24px;
  color: #475569;
}

.guide-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 700;
  color: #1e293b;
}

.title-icon {
  color: #1f70e6;
  font-size: 18px;
}

.guide-section h4 {
  font-size: 15px;
  font-weight: 700;
  color: #1e293b;
  margin: 0 0 16px 0;
  padding-left: 8px;
  border-left: 3px solid #1f70e6;
}

.scene-item {
  background: #f8fafc;
  border: 1px solid #f1f5f9;
  border-radius: 8px;
  padding: 14px;
  margin-bottom: 12px;
  display: flex;
  gap: 12px;
  align-items: flex-start;
  box-shadow: 0 1px 2px rgba(0,0,0,0.01);
}

.scene-badge {
  font-size: 11px;
  font-weight: 700;
  padding: 3px 8px;
  border-radius: 4px;
  white-space: nowrap;
}

.scene-badge.new {
  background-color: #ecfdf5;
  color: #10b981;
  border: 1px solid #a7f3d0;
}

.scene-badge.update {
  background-color: #eff6ff;
  color: #1f70e6;
  border: 1px solid #bfdbfe;
}

.scene-item p {
  margin: 0;
  font-size: 13px;
  color: #475569;
  line-height: 1.6;
}

.feature-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.feature-list li {
  margin-bottom: 12px;
  font-size: 13px;
  line-height: 1.6;
  color: #475569;
  display: flex;
  align-items: flex-start;
}

.feature-list li strong {
  color: #1e293b;
  min-width: 82px;
  white-space: nowrap;
}

.feature-list li span {
  flex: 1;
}
</style>
