<template>
  <div class="suite-page">
    <mobile-page-header title="套件管理" />

    <div class="page-body">
      <div class="search-box">
        <van-field v-model="queryParams.suiteName" placeholder="搜索套件名称" clearable class="search-field" />
        <van-field v-model="queryParams.suiteCode" placeholder="搜索套件唯一编码" clearable class="search-field" />
        <div class="search-actions">
          <van-button type="primary" round size="small" class="search-btn" @click="handleQuery">查询</van-button>
          <van-button plain round size="small" class="reset-btn" @click="resetQuery">重置</van-button>
        </div>
      </div>

      <div class="filter-chips">
        <span class="chip" :class="{ active: activeTab === 'my' }" @click="switchTab('my')">自研套件列表</span>
        <span v-if="isMainApp" v-hasPermi="['lowcode:suite:publish']" class="chip"
          :class="{ active: activeTab === 'audit' }" @click="switchTab('audit')">待审核版本</span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="suite-list">
          <div v-for="item in suiteList" :key="item.id" class="suite-card" @click="openDetail(item)">
            <div class="card-head">
              <div class="suite-icon-wrap">
                <van-icon :name="getIconName(item.icon)" size="20" />
              </div>
              <div class="card-title-box">
                <span class="suite-name">{{ item.suiteName }}</span>
                <span class="suite-code">{{ item.suiteCode }}</span>
              </div>
              <van-tag plain :type="getStatusTag(item.status)">{{ getStatusText(item.status) }}</van-tag>
            </div>

            <p class="card-desc">{{ item.description || '暂无详细描述信息' }}</p>

            <div class="card-meta">
              <span class="meta-item"><van-icon name="apps-o" /> {{ item.ownerAppName || '主系统' }}</span>
              <span class="meta-item"><van-icon name="eye-o" /> {{ getVisibilityText(item.visibility) }}</span>
            </div>

            <div class="card-footer">
              <span class="meta-item"><van-icon name="clock-o" /> {{ formatTime(item.createTime) }}</span>
              <span class="detail-hint">查看详情 <van-icon name="arrow" /></span>
            </div>

            <div class="card-actions">
              <span class="card-action" @click.stop="openVersions(item)">版本历史</span>
              <span v-if="activeTab === 'audit' && item.status === '0'" v-hasPermi="['lowcode:suite:publish']"
                class="card-action primary" @click.stop="handlePublish(item)">同意发布</span>
              <span v-if="item.status === '1'" class="card-action primary" @click.stop="handleNewVersion(item)">提交新版本</span>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && suiteList.length === 0" description="暂无符合条件的套件记录" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && suiteList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 底部操作条 -->
    <div class="action-bar">
      <van-button type="primary" round block icon="plus" class="add-btn" @click="handleCreateSuite">开发并打包新套件</van-button>
    </div>

    <!-- 套件详情（含版本发布历史） -->
    <van-popup v-model:show="detailVisible" position="bottom" round :style="{ height: '88%' }">
      <div class="panel">
        <div class="panel-header">
          <h3 class="panel-title">套件详情</h3>
          <span class="panel-action" @click="detailVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <div class="detail-hero">
            <div class="suite-icon-wrap large">
              <van-icon :name="getIconName(detailData.icon)" size="24" />
            </div>
            <div class="detail-hero-text">
              <span class="suite-name">{{ detailData.suiteName }}</span>
              <span class="suite-code">{{ detailData.suiteCode }}</span>
            </div>
            <van-tag plain :type="getStatusTag(detailData.status)">{{ getStatusText(detailData.status) }}</van-tag>
          </div>

          <van-collapse v-model="detailActiveNames" class="detail-collapse">
            <van-collapse-item title="基础信息" name="basic">
              <div class="info-row">
                <span class="info-label">套件编码</span>
                <span class="info-value">{{ detailData.suiteCode || '-' }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">套件名称</span>
                <span class="info-value">{{ detailData.suiteName || '-' }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">最初研发</span>
                <span class="info-value">{{ detailData.ownerAppName || '主系统' }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">可见范围</span>
                <span class="info-value">{{ getVisibilityText(detailData.visibility) }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">当前状态</span>
                <span class="info-value">{{ getStatusText(detailData.status) }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">创建信息</span>
                <span class="info-value">{{ detailData.createBy || '-' }} · {{ formatTime(detailData.createTime) }}</span>
              </div>
            </van-collapse-item>

            <van-collapse-item title="套件描述" name="desc">
              <p class="info-text">{{ detailData.description || '暂无详细描述信息' }}</p>
            </van-collapse-item>

            <van-collapse-item :title="'版本发布历史(' + versionList.length + ')'" name="versions">
              <div v-if="versionLoading" class="list-loading">
                <van-loading size="20px">加载中...</van-loading>
              </div>
              <van-empty v-else-if="versionList.length === 0" description="暂无版本历史记录" />
              <div v-else class="version-list">
                <div v-for="ver in versionList" :key="ver.id" class="version-card">
                  <div class="version-head">
                    <span class="version-num">{{ ver.versionNum }}</span>
                    <span class="version-by">{{ ver.createBy || '-' }}</span>
                  </div>
                  <div class="version-time">{{ formatTime(ver.createTime) }}</div>
                  <div class="version-row">
                    <span class="info-label">更新日志</span>
                    <span class="info-value">{{ ver.releaseNote || '无' }}</span>
                  </div>
                  <div class="version-row">
                    <span class="info-label">元数据路径</span>
                    <span class="info-value path">{{ ver.metadataPath || '-' }}</span>
                  </div>
                  <div class="version-row">
                    <span class="info-label">SQL脚本路径</span>
                    <span class="info-value path">{{ ver.dbScriptPath || '-' }}</span>
                  </div>
                  <div v-if="ver.frontPackagePath" class="version-row">
                    <span class="info-label">前端包路径</span>
                    <span class="info-value path">{{ ver.frontPackagePath }}</span>
                  </div>
                </div>
              </div>
            </van-collapse-item>
          </van-collapse>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="detailVisible = false">关闭</van-button>
          <van-button v-if="detailData.status === '1'" round block type="primary" class="footer-btn"
            @click="handleNewVersion(detailData)">提交新版本</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 创建并打包新套件 -->
    <van-popup v-model:show="createVisible" position="bottom" round :style="{ height: '94%' }" @closed="handleFormClosed">
      <div class="panel">
        <div class="panel-header">
          <h3 class="panel-title">创建并打包新套件</h3>
          <span class="panel-action" @click="createVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-form ref="formRef" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field label="套件编码" placeholder="如: attendance (只能输入英文字母、数字和下划线)" maxlength="64" required
                :model-value="form.suiteCode" :rules="suiteCodeRules" @update:model-value="handleSuiteCodeInput" />
              <van-field v-model="form.suiteName" label="套件名称" placeholder="如: 考勤管理套件" maxlength="64" required
                :rules="[{ required: true, message: '请输入套件中文名称' }]" />
              <van-field v-model="form.versionNum" label="版本号" placeholder="如: v1.0.0" maxlength="32" required
                :rules="[{ required: true, message: '请输入首发版本号' }]" />
              <van-field readonly is-link label="展示图标" :model-value="iconLabel" placeholder="请选择展示图标"
                @click="iconPickerVisible = true" />
              <van-field v-model="form.description" label="套件描述" type="textarea" rows="2" maxlength="500"
                placeholder="请输入本套件的业务功能描述..." />
            </van-cell-group>

            <div class="block-title">依赖其它套件</div>
            <van-cell-group :border="false">
              <van-field v-model="dependencyInput" label="依赖编码" placeholder="输入所依赖的其它套件编码（如: salary）" maxlength="64"
                @keyup.enter="addDependency" />
            </van-cell-group>
            <div class="block-hint">
              <span>市场安装时系统会自动进行前置拓扑依赖自检，引导用户先安装依赖项。</span>
              <span class="hint-action" @click="addDependency">添加依赖</span>
            </div>
            <div v-if="form.dependencies.length > 0" class="tag-wrap">
              <van-tag v-for="(code, idx) in form.dependencies" :key="code + idx" closeable size="medium" class="tag-item"
                @close="removeDependency(idx)">{{ code }}</van-tag>
            </div>
            <div v-else class="block-empty">暂无依赖套件</div>

            <div class="block-title">包含模型</div>
            <van-cell-group :border="false">
              <van-field readonly is-link label="已选模型" :model-value="modelSummary" placeholder="请选择模型"
                required @click="openModelPicker" />
            </van-cell-group>
            <div class="block-hint">
              <span>打包时系统将通过 Druid AST 引擎解析并自动导出建表 DDL SQL 脚本和元数据。</span>
              <span class="hint-action" @click="openModelPicker">选择模型</span>
            </div>
            <div v-if="selectedModelPool.length > 0" class="tag-wrap">
              <van-tag v-for="model in selectedModelPool" :key="model.id" closeable size="medium" class="tag-item"
                @close="removeSelectedModel(model.id)">{{ model.tableName }} - {{ model.moduleName }}</van-tag>
            </div>
            <div v-else class="block-empty">暂无选中模型，请点击上方按钮选择</div>

            <div class="block-title">关联页面</div>
            <van-cell-group :border="false">
              <van-field readonly is-link label="已选页面" :model-value="relatedPageSummary" placeholder="请先选择模型"
                @click="loadRelatedPages" />
            </van-cell-group>
            <div class="block-hint">
              <span>自动检索模型及其分类节点下的关联低代码页面，勾选后一并打包进套件。</span>
              <span class="hint-action" :class="{ disabled: selectedModelPool.length === 0 }"
                @click="loadRelatedPages">查找关联页面</span>
            </div>
            <div v-if="relatedPageLoading" class="list-loading">
              <van-loading size="20px">检索中...</van-loading>
            </div>
            <van-collapse v-else-if="relatedPageGroupList.length > 0" v-model="relatedActiveNames" class="group-collapse">
              <van-collapse-item v-for="group in relatedPageGroupList" :key="group.groupName"
                :title="group.groupName + ' (' + group.pages.length + ')'" :name="group.groupName">
                <div v-for="page in group.pages" :key="page.id" class="page-row" @click="togglePage(page.id)">
                  <div class="page-info">
                    <span class="page-name">{{ page.pageName }}</span>
                    <span class="page-sub">{{ page.pageCode }} · {{ page.terminalType || 'pc' }}</span>
                  </div>
                  <van-checkbox :model-value="form.pageIds.indexOf(page.id) > -1" @click.stop="togglePage(page.id)" />
                </div>
              </van-collapse-item>
            </van-collapse>
            <div v-else-if="relatedPageSearched" class="block-empty">未检索到关联页面，套件将仅包含模型元数据与SQL脚本</div>
            <div v-else class="block-empty">尚未检索关联页面</div>

            <div class="block-title">发布日志</div>
            <van-cell-group :border="false">
              <van-field v-model="form.releaseNote" type="textarea" rows="2" maxlength="500" required
                :rules="[{ required: true, message: '请输入版本更新日志' }]" placeholder="请输入当前版本的更新迭代日志..." />
            </van-cell-group>

            <div class="form-tip">
              套件编码为全局唯一物理标识，已创建过则为版本迭代升级，新编码则为新增上架。
            </div>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="createVisible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitPackForm">开始打包并提交</van-button>
        </div>

        <div v-if="packProgress.packing" class="pack-overlay">
          <div class="pack-box">
            <van-circle :current-rate="packProgress.percent" :rate="100" :stroke-width="80" size="120px"
              :color="packProgress.status === 'exception' ? '#EF4444' : '#3B82F6'" layer-color="#E2E8F0">
              <span class="pack-percent">{{ packProgress.percent }}%</span>
            </van-circle>
            <h4 class="pack-tip">{{ packProgress.tip }}</h4>
            <p class="pack-desc">正在拉取低代码模型，并进行全级联依赖分析与物理校验，请稍候。</p>
          </div>
        </div>
      </div>
    </van-popup>

    <!-- 展示图标选择 -->
    <van-popup v-model:show="iconPickerVisible" position="bottom" round>
      <div class="panel simple-panel">
        <div class="panel-header">
          <h3 class="panel-title">选择展示图标</h3>
          <span class="panel-action" @click="iconPickerVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="icon-grid">
          <div v-for="option in iconOptions" :key="option.value" class="icon-cell"
            :class="{ active: form.icon === option.value }" @click="selectIcon(option.value)">
            <van-icon :name="option.vant" size="22" />
            <span class="icon-name">{{ option.label }}</span>
          </div>
        </div>
      </div>
    </van-popup>

    <!-- 模型选择 -->
    <van-popup v-model:show="modelPickerVisible" position="bottom" round :style="{ height: '92%' }" teleport="body"
      :z-index="3000" @closed="resetModelPicker">
      <div class="panel">
        <div class="panel-header">
          <h3 class="panel-title">选择低代码模型</h3>
          <span class="panel-action" @click="modelPickerVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="picker-toolbar">
          <van-search v-model="modelKeyword" placeholder="搜索物理表名或分类" shape="round" />
          <div class="picker-count">
            <span>已选模型 {{ modelDraftPool.length }} 个</span>
            <span class="hint-action" :class="{ disabled: modelDraftPool.length === 0 }" @click="clearDraftModels">清空</span>
          </div>
        </div>

        <div class="panel-body">
          <van-loading v-if="modelLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-else-if="modelGroupList.length === 0" description="暂无可选模型" />
          <van-collapse v-else v-model="modelActiveNames" class="group-collapse">
            <van-collapse-item v-for="group in modelGroupList" :key="group.key" :name="group.key">
              <template #title>
                <span class="group-title">{{ group.label }}</span>
                <span class="group-count">{{ group.models.length }}</span>
              </template>
              <div v-for="model in group.visibleModels" :key="model.id" class="model-row"
                @click="toggleDraftModel(model)">
                <div class="model-info">
                  <span class="model-name">{{ model.tableName }}</span>
                  <span class="model-desc">{{ model.moduleName || '未分类' }}{{ model.tableComment ? ' · ' + model.tableComment : '' }}</span>
                </div>
                <van-checkbox :model-value="modelDraftIds.indexOf(model.id) > -1" @click.stop="toggleDraftModel(model)" />
              </div>
              <div v-if="group.models.length > group.visibleModels.length" class="load-more"
                @click="expandGroup(group.key)">展开剩余 {{ group.models.length - group.visibleModels.length }} 个模型</div>
            </van-collapse-item>
          </van-collapse>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="modelPickerVisible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="confirmModelSelect">确定</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { listSuite, getSuiteVersions, applyUploadSuite, publishSuite, getRelatedPages } from '@/api/lowCode/suite'
import { listModelTable } from '@/api/lowCode/model'
import { listCategoryTree } from '@/api/system/categoryTree'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()

/** 与电脑版一致：仅在主应用下才展示待审核版本入口 */
const isMainApp = computed(() => {
  const appId = sessionStorage.getItem('App-Id')
  return !appId || appId === '' || appId === '_MAIN_'
})

/** 电脑版图标值 -> 手机端 vant 图标名 */
const iconOptions = [
  { value: 'Tools', label: '锤子', vant: 'setting-o' },
  { value: 'Calendar', label: '日历', vant: 'calendar-o' },
  { value: 'Histogram', label: '图表', vant: 'bar-chart-o' },
  { value: 'Wallet', label: '钱夹', vant: 'gold-coin-o' },
  { value: 'User', label: '用户', vant: 'user-o' }
]

const suiteCodeRules = [
  { required: true, message: '请输入套件唯一编码' },
  { pattern: /^[a-zA-Z0-9_]+$/, message: '套件编码只能包含英文字母、数字和下划线' }
]

const loading = ref(true)
const refreshing = ref(false)
const saving = ref(false)
const activeTab = ref('my')
const suiteList = ref([])
const total = ref(0)
const detailVisible = ref(false)
const detailData = ref({})
const detailActiveNames = ref(['basic'])
const versionLoading = ref(false)
const versionList = ref([])

const queryParams = reactive({
  pageNum: 1,
  pageSize: 12,
  suiteName: '',
  suiteCode: '',
  status: undefined
})

const hasMore = computed(() => suiteList.value.length < total.value)

/** 查询套件列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  listSuite(queryParams).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    suiteList.value = reset ? rows : [...suiteList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

function handleQuery() {
  queryParams.pageNum = 1
  getList(true)
}

function resetQuery() {
  queryParams.suiteName = ''
  queryParams.suiteCode = ''
  handleQuery()
}

/** 切换列表类型：待审核时固定 status 为 0，与电脑版口径一致 */
function switchTab(tab) {
  if (activeTab.value === tab) return
  activeTab.value = tab
  queryParams.status = tab === 'audit' ? '0' : undefined
  suiteList.value = []
  handleQuery()
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  queryParams.pageNum = 1
  getList(true)
}

function getStatusTag(status) {
  switch (status) {
    case '0': return 'warning'
    case '1': return 'success'
    case '2': return 'danger'
    case '3': return 'primary'
    default: return 'primary'
  }
}

function getStatusText(status) {
  switch (status) {
    case '0': return '待审核'
    case '1': return '已发布'
    case '2': return '已下线'
    case '3': return '编译中'
    default: return '未知'
  }
}

function getVisibilityText(visibility) {
  switch (visibility) {
    case '0': return '公开可见'
    case '1': return '私有可见'
    case '2': return '授权白名单'
    default: return '公开'
  }
}

function getIconName(icon) {
  const option = iconOptions.find(item => item.value === icon)
  return option ? option.vant : 'apps-o'
}

function formatTime(time) {
  return time ? proxy.parseTime(time) : '-'
}

/** 查看套件详情：基础信息直接取列表行字段，版本历史单独拉取 */
function openDetail(suite) {
  detailData.value = suite
  detailActiveNames.value = ['basic']
  versionList.value = []
  versionLoading.value = true
  detailVisible.value = true
  fetchVersions(suite.id)
}

/** 版本历史 */
function openVersions(suite) {
  detailData.value = suite
  detailActiveNames.value = ['versions']
  versionList.value = []
  versionLoading.value = true
  detailVisible.value = true
  fetchVersions(suite.id)
}

function fetchVersions(suiteId) {
  getSuiteVersions(suiteId).then(res => {
    versionList.value = res.data || []
    versionLoading.value = false
  }).catch(() => {
    versionLoading.value = false
  })
}

/** 同意发布上架 */
function handlePublish(suite) {
  showConfirmDialog({
    title: '发布确认',
    message: `确认审核通过并正式上架发布应用套件 [${suite.suiteName}] 吗？`
  }).then(() => {
    return publishSuite(suite.id)
  }).then(() => {
    showSuccessToast('应用套件已成功发布上架')
    getList(true)
  }).catch(() => {})
}

/* ---------- 创建并打包新套件 ---------- */

const createVisible = ref(false)
const formRef = ref(null)
const iconPickerVisible = ref(false)
const dependencyInput = ref('')
const relatedPageLoading = ref(false)
const relatedPageSearched = ref(false)
const relatedPageGroupList = ref([])
const relatedActiveNames = ref([])

const form = ref(createEmptyForm())

const packProgress = ref({
  packing: false,
  percent: 0,
  tip: '',
  status: ''
})

function createEmptyForm() {
  return {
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
}

const iconLabel = computed(() => {
  const option = iconOptions.find(item => item.value === form.value.icon)
  return option ? option.label : ''
})

const modelSummary = computed(() => {
  if (selectedModelPool.value.length === 0) return ''
  return selectedModelPool.value.map(item => item.tableName).join('、')
})

const relatedPageSummary = computed(() => {
  if (form.value.pageIds.length === 0) return ''
  return '已选 ' + form.value.pageIds.length + ' 个页面'
})

/** 套件编码只保留英文字母、数字和下划线 */
function handleSuiteCodeInput(value) {
  form.value.suiteCode = (value || '').replace(/[^a-zA-Z0-9_]/g, '')
}

function selectIcon(value) {
  form.value.icon = value
  iconPickerVisible.value = false
}

function addDependency() {
  const code = (dependencyInput.value || '').trim()
  if (!code) {
    showToast('请输入依赖套件编码')
    return
  }
  if (form.value.dependencies.indexOf(code) > -1) {
    showToast('该依赖套件已添加')
    return
  }
  form.value.dependencies.push(code)
  dependencyInput.value = ''
}

function removeDependency(index) {
  form.value.dependencies.splice(index, 1)
}

/** 打开创建弹层 */
function handleCreateSuite() {
  form.value = createEmptyForm()
  dependencyInput.value = ''
  selectedModelPool.value = []
  relatedPageGroupList.value = []
  relatedActiveNames.value = []
  relatedPageSearched.value = false
  packProgress.value = { packing: false, percent: 0, tip: '', status: '' }
  createVisible.value = true
}

/** 已发布套件提交新版本：套件编码与名称沿用原值，版本号留空由用户填写 */
function handleNewVersion(suite) {
  handleCreateSuite()
  form.value.suiteCode = suite.suiteCode || ''
  form.value.suiteName = suite.suiteName || ''
  form.value.description = suite.description || ''
  form.value.icon = suite.icon || 'Tools'
  form.value.versionNum = ''
  detailVisible.value = false
  showToast('请填写高于已发布版本的新版本号')
}

/** 表单弹层关闭后重置状态并刷新背后数据 */
function handleFormClosed() {
  form.value = createEmptyForm()
  dependencyInput.value = ''
  selectedModelPool.value = []
  relatedPageGroupList.value = []
  relatedPageSearched.value = false
  packProgress.value = { packing: false, percent: 0, tip: '', status: '' }
  saving.value = false
  getList(true)
}

/* ---------- 模型选择 ---------- */

const modelPickerVisible = ref(false)
const modelLoading = ref(false)
const modelKeyword = ref('')
const modelTree = ref([])
const modelActiveNames = ref([])
const expandedKeys = ref([])
const GROUP_DEFAULT_SIZE = 40

const selectedModelPool = ref([])
const modelDraftPool = ref([])

const modelDraftIds = computed(() => modelDraftPool.value.map(item => item.id))

/** 分类分组：未选模型时每个分组默认展示前 40 个，可手动展开剩余 */
const modelGroupList = computed(() => {
  const keyword = modelKeyword.value.trim().toLowerCase()
  const groups = []
  modelTree.value.forEach(category => {
    const models = (category.models || []).filter(model => {
      if (!keyword) return true
      const text = (model.tableName || '') + ' ' + (model.moduleName || '') + ' ' + (model.tableComment || '')
      return text.toLowerCase().indexOf(keyword) > -1
    })
    if (models.length === 0) return
    const visibleCount = expandedKeys.value.indexOf(category.key) > -1 ? models.length : GROUP_DEFAULT_SIZE
    groups.push({
      key: category.key,
      label: category.label,
      models,
      visibleModels: models.slice(0, visibleCount)
    })
  })
  return groups
})

function expandGroup(key) {
  if (expandedKeys.value.indexOf(key) === -1) {
    expandedKeys.value = [...expandedKeys.value, key]
  }
}

/** 拉取分类树与模型表并融合成分组结构，沿用电脑版的分类-模型归属与空分类过滤口径 */
function loadModelTree() {
  modelLoading.value = true
  Promise.all([
    listCategoryTree({ categoryType: 'module_type' }),
    listModelTable({ page: 1, size: 10000 })
  ]).then(([catRes, modelRes]) => {
    const categories = catRes.data || []
    const catMap = {}
    categories.forEach(c => {
      const nodeName = c.label || c.name || ''
      catMap[c.id] = {
        key: 'cat_' + c.id,
        id: c.id,
        label: nodeName,
        parentId: c.parentId,
        models: [],
        children: []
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
      key: 'cat_unclassified',
      id: 'unclassified',
      label: '未分类模型',
      models: [],
      children: []
    }

    allModels.forEach(m => {
      const model = {
        id: m.id,
        tableName: m.tableName,
        moduleName: m.moduleName || '未分类',
        tableComment: m.tableComment || ''
      }
      if (m.categoryId && catMap[m.categoryId]) {
        catMap[m.categoryId].models.push(model)
      } else {
        unclassifiedNode.models.push(model)
      }
    })

    if (unclassifiedNode.models.length > 0) {
      roots.push(unclassifiedNode)
    }

    // 将分类树摊平为分组列表：以「父分类 / 子分类」作为分组名，空分类不展示
    const flatten = (nodes, prefix) => {
      const result = []
      nodes.forEach(node => {
        const label = prefix ? prefix + ' / ' + node.label : node.label
        if (node.models && node.models.length > 0) {
          result.push({ key: node.key, label, models: node.models })
        }
        const childResult = flatten(node.children || [], label)
        childResult.forEach(item => result.push(item))
      })
      return result
    }

    modelTree.value = flatten(roots, '')
    modelActiveNames.value = modelTree.value.length > 0 ? [modelTree.value[0].key] : []
    expandedKeys.value = []
    modelLoading.value = false
  }).catch(() => {
    modelTree.value = []
    modelLoading.value = false
  })
}

function openModelPicker() {
  modelKeyword.value = ''
  modelDraftPool.value = selectedModelPool.value.map(item => ({ ...item }))
  modelPickerVisible.value = true
  if (modelTree.value.length === 0) {
    loadModelTree()
  }
}

function toggleDraftModel(model) {
  const index = modelDraftPool.value.findIndex(item => item.id === model.id)
  if (index > -1) {
    modelDraftPool.value.splice(index, 1)
  } else {
    modelDraftPool.value.push({ ...model })
  }
}

function clearDraftModels() {
  if (modelDraftPool.value.length === 0) return
  modelDraftPool.value = []
}

/** 确认后同步已选模型，并按电脑版字段名写回 modelTableIds */
function confirmModelSelect() {
  selectedModelPool.value = modelDraftPool.value.map(item => ({ ...item }))
  form.value.modelTableIds = selectedModelPool.value.map(item => item.id)
  modelPickerVisible.value = false
}

function resetModelPicker() {
  modelKeyword.value = ''
  modelDraftPool.value = []
}

function removeSelectedModel(id) {
  selectedModelPool.value = selectedModelPool.value.filter(item => item.id !== id)
  form.value.modelTableIds = selectedModelPool.value.map(item => item.id)
  // 模型发生变化后已检索的关联页面需重新查找
  relatedPageGroupList.value = []
  relatedPageSearched.value = false
  form.value.pageIds = []
}

/* ---------- 关联页面 ---------- */

function togglePage(pageId) {
  const index = form.value.pageIds.indexOf(pageId)
  if (index > -1) {
    form.value.pageIds.splice(index, 1)
  } else {
    form.value.pageIds.push(pageId)
  }
}

/** 查找关联页面并按模块分组，节点页面固定放在首个分组 */
function loadRelatedPages() {
  const modelIds = selectedModelPool.value.map(item => item.id)
  if (modelIds.length === 0) {
    showToast('请先选择模型')
    return
  }
  relatedPageLoading.value = true
  getRelatedPages(modelIds).then(res => {
    const pageList = res.data || []
    relatedPageSearched.value = true

    const nodePages = []
    const modelGroupMap = new Map()
    pageList.forEach(page => {
      if (page.modelId) {
        const groupName = page.modelModuleName || page.modelTableName || `模型_${page.modelId}`
        if (!modelGroupMap.has(groupName)) {
          modelGroupMap.set(groupName, [])
        }
        modelGroupMap.get(groupName).push(page)
      } else {
        nodePages.push(page)
      }
    })

    const groups = []
    if (nodePages.length > 0) {
      groups.push({
        groupName: nodePages[0].categoryName || '分类节点页面',
        pages: nodePages
      })
    }
    for (const [groupName, pages] of modelGroupMap.entries()) {
      groups.push({ groupName, pages })
    }

    relatedPageGroupList.value = groups
    relatedActiveNames.value = groups.map(group => group.groupName)
    // 与电脑版一致：检索结果默认全选
    form.value.pageIds = pageList.map(p => p.id)
  }).catch(() => {
    showToast('查询关联页面失败')
  }).finally(() => {
    relatedPageLoading.value = false
  })
}

/* ---------- 打包提交 ---------- */

function submitPackForm() {
  formRef.value.validate().then(() => {
    if (selectedModelPool.value.length === 0) {
      showToast('请至少勾选一个所包含的模型表')
      return
    }
    form.value.modelTableIds = selectedModelPool.value.map(item => item.id)
    saving.value = true
    packProgress.value = { packing: true, percent: 10, tip: '正在扫描模型元数据及物理列结构...', status: '' }

    setTimeout(() => {
      if (!packProgress.value.packing) return
      packProgress.value.percent = 40
      packProgress.value.tip = '正在解析 SQL 语法树与依赖完整性...'
    }, 800)

    setTimeout(() => {
      if (!packProgress.value.packing) return
      packProgress.value.percent = 70
      packProgress.value.tip = '正在物理打包前端 Vue 源码与建表 DDL...'
    }, 1500)

    applyUploadSuite(form.value).then(() => {
      packProgress.value.percent = 100
      packProgress.value.status = 'success'
      packProgress.value.tip = '套件强校验打包自检通过，上架申请已成功提交'
      setTimeout(() => {
        packProgress.value.packing = false
        saving.value = false
        createVisible.value = false
        showSuccessToast('打包完成，已提交上架申请')
      }, 1200)
    }).catch(() => {
      packProgress.value.percent = 80
      packProgress.value.status = 'exception'
      packProgress.value.tip = '依赖检查或物理校验不通过，打包已拦截'
      saving.value = false
      setTimeout(() => {
        packProgress.value.packing = false
      }, 2000)
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

onMounted(() => {
  getList(true)
})
</script>

<style lang="scss" scoped>
.suite-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.page-body {
  padding: 12px;
}

.search-box {
  background: #fff;
  border-radius: 16px;
  padding: 8px 12px 12px;
  margin-bottom: 10px;

  .search-field {
    padding: 8px 0;
    background: transparent;

    :deep(.van-field__control) {
      font-size: 14px;
    }
  }

  .search-actions {
    display: flex;
    flex-wrap: nowrap;
    align-items: center;
    gap: 10px;
    margin-top: 8px;
  }

  .search-btn,
  .reset-btn {
    flex: 1;
    min-width: 0;
    min-height: 44px;
    margin: 0;
  }
}

.filter-chips {
  display: flex;
  flex-wrap: nowrap;
  overflow-x: auto;
  gap: 8px;
  padding: 4px 0 12px;
  -webkit-overflow-scrolling: touch;

  .chip {
    flex-shrink: 0;
    display: inline-flex;
    align-items: center;
    min-height: 36px;
    padding: 0 14px;
    border-radius: 18px;
    background: #fff;
    color: #64748B;
    font-size: 13px;

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

.suite-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.suite-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .card-head {
    display: flex;
    align-items: center;
    gap: 10px;
    min-width: 0;
  }

  .suite-icon-wrap {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 40px;
    height: 40px;
    border-radius: 12px;
    background: #EFF6FF;
    color: #3B82F6;
    flex-shrink: 0;

    &.large {
      width: 48px;
      height: 48px;
      border-radius: 14px;
    }
  }

  .card-title-box {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
  }

  .suite-name {
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .suite-code {
    font-size: 12px;
    color: #94A3B8;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .card-desc {
    margin: 10px 0 0;
    font-size: 13px;
    line-height: 1.6;
    color: #64748B;
    display: -webkit-box;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
    overflow: hidden;
  }

  .card-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 6px 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #64748B;
  }

  .meta-item {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    min-width: 0;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .card-footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-top: 10px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;
    font-size: 12px;
    color: #94A3B8;

    .detail-hint {
      display: inline-flex;
      align-items: center;
      gap: 2px;
      min-height: 24px;
      color: #3B82F6;
    }
  }

  .card-actions {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 8px;

    .card-action {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      min-height: 32px;
      padding: 0 12px;
      border-radius: 16px;
      background: #F1F5F9;
      font-size: 12px;
      color: #64748B;

      &.primary {
        background: #EFF6FF;
        color: #3B82F6;
        font-weight: 600;
      }
    }
  }
}

.load-more {
  text-align: center;
  padding: 12px 0;
  color: #3B82F6;
  font-size: 13px;
}

.list-end {
  text-align: center;
  padding: 12px 0;
  color: #94A3B8;
  font-size: 12px;
}

/* 底部操作条 */
.action-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 20;
  padding: 10px 12px calc(10px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.96);
  border-top: 1px solid #F1F5F9;

  .add-btn {
    min-height: 44px;
    font-size: 15px;
  }
}

/* 弹层通用 */
.panel {
  position: relative;
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.panel.simple-panel {
  height: auto;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 52px;
  padding: 0 16px;
  background: #fff;
  flex-shrink: 0;

  .panel-title {
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
  }

  .panel-action {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    min-width: 44px;
    min-height: 44px;
    color: #64748B;
  }
}

.panel-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 0;

  :deep(.van-field__label) {
    width: 76px;
  }

  :deep(.van-field__body) {
    min-width: 0;
  }
}

.panel-footer {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid #F1F5F9;
  flex-shrink: 0;

  .footer-btn {
    flex: 1;
    min-height: 44px;
    font-size: 15px;
  }
}

.block-title {
  padding: 14px 16px 6px;
  font-size: 13px;
  font-weight: 700;
  color: #0F172A;
}

.block-hint {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
  padding: 6px 16px 4px;
  font-size: 12px;
  line-height: 1.5;
  color: #94A3B8;

  .hint-action {
    flex-shrink: 0;
    display: inline-flex;
    align-items: center;
    min-height: 32px;
    color: #3B82F6;
    font-weight: 600;

    &.disabled {
      opacity: 0.45;
    }
  }
}

.block-empty {
  padding: 8px 16px 4px;
  font-size: 12px;
  color: #94A3B8;
}

.tag-wrap {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 8px 16px 4px;

  .tag-item {
    max-width: 100%;
    height: auto;
    padding: 6px 10px;
    font-size: 12px;
    line-height: 1.4;
    word-break: break-all;
    white-space: normal;
  }
}

.form-tip {
  padding: 14px 16px calc(14px + env(safe-area-inset-bottom));
  font-size: 12px;
  line-height: 1.6;
  color: #94A3B8;
}

/* 详情 */
.detail-hero {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 0 12px 12px;
  padding: 14px;
  background: #fff;
  border-radius: 16px;
  min-width: 0;

  .detail-hero-text {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
  }

  .suite-name {
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .suite-code {
    font-size: 12px;
    color: #94A3B8;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.detail-collapse {
  margin: 0 12px;
  border-radius: 16px;
  overflow: hidden;
}

.info-row {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 6px 0;
  font-size: 13px;
  min-width: 0;

  .info-label {
    flex-shrink: 0;
    width: 76px;
    color: #94A3B8;
  }

  .info-value {
    flex: 1;
    min-width: 0;
    color: #334155;
    word-break: break-all;
  }
}

.info-text {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: #334155;
  word-break: break-all;
}

.version-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.version-card {
  background: #F8FAFC;
  border: 1px solid #F1F5F9;
  border-radius: 12px;
  padding: 12px;

  .version-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .version-num {
    font-size: 14px;
    font-weight: 700;
    color: #3B82F6;
  }

  .version-by {
    font-size: 12px;
    color: #64748B;
  }

  .version-time {
    margin-top: 2px;
    font-size: 12px;
    color: #94A3B8;
  }

  .version-row {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    margin-top: 6px;
    font-size: 12px;

    .info-label {
      flex-shrink: 0;
      color: #94A3B8;
    }

    .info-value {
      flex: 1;
      min-width: 0;
      color: #334155;
      word-break: break-all;

      &.path {
        color: #64748B;
      }
    }
  }
}

/* 图标选择 */
.icon-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  padding: 12px 16px calc(16px + env(safe-area-inset-bottom));

  .icon-cell {
    flex: 1 1 calc(33.33% - 10px);
    min-width: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 6px;
    min-height: 76px;
    border-radius: 12px;
    background: #F8FAFC;
    color: #64748B;
    font-size: 12px;

    &.active {
      background: #EFF6FF;
      color: #3B82F6;
      border: 1px solid #BFDBFE;
    }

    .icon-name {
      font-size: 12px;
    }
  }
}

/* 模型选择 */
.picker-toolbar {
  background: #fff;
  flex-shrink: 0;

  :deep(.van-search) {
    padding: 4px 12px;
    background: transparent;
  }

  .picker-count {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    padding: 4px 16px 10px;
    font-size: 12px;
    color: #64748B;

    .hint-action {
      display: inline-flex;
      align-items: center;
      min-height: 32px;
      color: #3B82F6;

      &.disabled {
        opacity: 0.45;
      }
    }
  }
}

.group-collapse {
  margin: 0 12px;
  border-radius: 16px;
  overflow: hidden;

  :deep(.van-collapse-item__title) {
    font-size: 13px;
  }

  .group-title {
    font-weight: 600;
    color: #0F172A;
  }

  .group-count {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 22px;
    height: 18px;
    margin-left: 6px;
    padding: 0 6px;
    border-radius: 9px;
    background: #EFF6FF;
    color: #3B82F6;
    font-size: 11px;
  }

  .model-row {
    display: flex;
    align-items: center;
    gap: 10px;
    min-height: 44px;
    padding: 6px 0;
    min-width: 0;

    .model-info {
      flex: 1;
      min-width: 0;
      display: flex;
      flex-direction: column;
    }

    .model-name {
      font-size: 13px;
      color: #1E293B;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .model-desc {
      margin-top: 2px;
      font-size: 12px;
      color: #94A3B8;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .page-row {
    display: flex;
    align-items: center;
    gap: 10px;
    min-height: 44px;
    padding: 6px 0;
    min-width: 0;

    .page-info {
      flex: 1;
      min-width: 0;
      display: flex;
      flex-direction: column;
    }

    .page-name {
      font-size: 13px;
      color: #1E293B;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .page-sub {
      margin-top: 2px;
      font-size: 12px;
      color: #94A3B8;
    }
  }
}

/* 打包进度遮罩 */
.pack-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.96);
}

.pack-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 20px 24px;
  text-align: center;

  .pack-percent {
    font-size: 18px;
    font-weight: 700;
    color: #3B82F6;
  }

  .pack-tip {
    margin: 16px 0 8px;
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
    line-height: 1.5;
  }

  .pack-desc {
    margin: 0;
    font-size: 12px;
    line-height: 1.6;
    color: #94A3B8;
  }
}
</style>
