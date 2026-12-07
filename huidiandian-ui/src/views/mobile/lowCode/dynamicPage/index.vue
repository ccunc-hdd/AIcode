<template>
  <div class="dynamic-page">
    <mobile-page-header title="自定义页面管理">
      <template #right>
        <div class="header-actions">
          <span v-hasPermi="['lowcode:dynamicPage:add']" class="header-action" @click="handleAdd">
            <van-icon name="plus" size="18" />
          </span>
        </div>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <van-search v-model="queryParams.pageName" placeholder="搜索页面名称" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <!-- 适配终端筛选 -->
      <div class="filter-row">
        <span class="filter-label">适配终端</span>
        <div class="filter-chips">
          <span class="chip" :class="{ active: queryParams.terminalType === undefined }"
            @click="setTerminalType(undefined)">全部</span>
          <span v-for="item in terminalOptions" :key="item.value" class="chip"
            :class="{ active: queryParams.terminalType === item.value }"
            @click="setTerminalType(item.value)">{{ item.text }}</span>
        </div>
      </div>

      <!-- 功能范围筛选 -->
      <div class="filter-row">
        <span class="filter-label">功能范围</span>
        <div class="filter-chips">
          <span class="chip" :class="{ active: queryParams.pageScope === undefined }"
            @click="setPageScope(undefined)">全部</span>
          <span v-for="item in scopeOptions" :key="item.value" class="chip"
            :class="{ active: queryParams.pageScope === item.value }"
            @click="setPageScope(item.value)">{{ item.text }}</span>
        </div>
      </div>

      <!-- 页面状态筛选 -->
      <div class="filter-row">
        <span class="filter-label">页面状态</span>
        <div class="filter-chips">
          <span class="chip" :class="{ active: queryParams.status === undefined }" @click="setStatus(undefined)">全部</span>
          <span v-for="item in statusOptions" :key="item.value" class="chip"
            :class="{ active: queryParams.status === item.value }" @click="setStatus(item.value)">{{ item.text }}</span>
        </div>
      </div>

      <!-- 页面分类 / 功能类型：选项较多不常驻，点按从左侧抽屉选择 -->
      <div class="filter-chips entry-chips">
        <span class="chip entry-chip" :class="{ active: !!queryParams.pageCategory }"
          @click="openQueryDrawer('queryCategory')">
          <span class="entry-text">{{ queryCategoryLabel || '页面分类' }}</span>
          <van-icon name="arrow-down" size="12" />
        </span>
        <span class="chip entry-chip" :class="{ active: !!queryParams.pageFunctionType }"
          @click="openQueryDrawer('queryFunc')">
          <span class="entry-text">{{ queryFuncLabel || '功能类型' }}</span>
          <van-icon name="arrow-down" size="12" />
        </span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="page-list">
          <div v-for="row in pageList" :key="row.id" class="page-card">
            <div class="card-head" @click="handleDetail(row)">
              <span class="page-name">{{ row.pageName || '(未命名页面)' }}</span>
              <van-tag plain :type="row.status === '0' ? 'success' : 'danger'">
                {{ row.status === '0' ? '正常' : '停用' }}
              </van-tag>
            </div>

            <div class="card-tags" @click="handleDetail(row)">
              <span class="terminal-badge" :class="row.terminalType === 'pc' ? 'is-pc' : 'is-mobile'">
                <van-icon :name="row.terminalType === 'pc' ? 'desktop-o' : 'phone-o'" />
                {{ terminalLabel(row.terminalType) }}
              </span>
              <span class="scope-badge" :class="'scope-' + pageScopeOf(row).key">{{ pageScopeOf(row).name }}</span>
            </div>

            <div class="card-row">
              <span class="row-label">页面编码</span>
              <span class="row-value">{{ row.pageCode || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="row-label">当前版本</span>
              <span class="row-value">{{ latestVersionOf(row) }}</span>
            </div>
            <div class="card-row">
              <span class="row-label">分类</span>
              <span class="row-value">{{ row.categoryName || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="row-label">功能类型</span>
              <span class="row-value">{{ row.pageFunctionTypeName || '-' }}</span>
            </div>

            <div class="card-actions">
              <van-button class="card-btn" size="small" round plain type="primary"
                @click="handlePublish(row)">发布</van-button>
              <van-button class="card-btn" size="small" round plain type="primary"
                @click="handleVersionHistory(row)">回滚</van-button>
              <van-button class="card-btn" size="small" round plain type="primary"
                @click="handlePreview(row)">预览</van-button>
              <van-button class="card-btn" size="small" round plain @click="openActionPanel(row)">更多</van-button>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && pageList.length === 0" description="暂无自定义页面" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && pageList.length > 0" class="list-end">共 {{ total }} 个页面</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 页面详情 -->
    <van-popup v-model:show="detailVisible" position="bottom" round :style="popupStyle('detail', '82%')"
      @closed="onDetailClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'detail')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">{{ detailRow.pageName || '页面详情' }}</h3>
          <span class="panel-action" @click="detailVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <div class="detail-tags">
            <span class="terminal-badge" :class="detailRow.terminalType === 'pc' ? 'is-pc' : 'is-mobile'">
              <van-icon :name="detailRow.terminalType === 'pc' ? 'desktop-o' : 'phone-o'" />
              {{ terminalLabel(detailRow.terminalType) }}
            </span>
            <span class="scope-badge" :class="'scope-' + pageScopeOf(detailRow).key">{{ pageScopeOf(detailRow).name }}</span>
            <van-tag plain :type="detailRow.status === '0' ? 'success' : 'danger'">
              {{ detailRow.status === '0' ? '正常' : '停用' }}
            </van-tag>
          </div>

          <div class="detail-list">
            <div class="detail-item">
              <span class="item-label">页面编码</span>
              <span class="item-value">{{ detailRow.pageCode || '-' }}</span>
            </div>
            <div class="detail-item">
              <span class="item-label">页面名称</span>
              <span class="item-value">{{ detailRow.pageName || '-' }}</span>
            </div>
            <div class="detail-item">
              <span class="item-label">终端类型</span>
              <span class="item-value">{{ terminalLabel(detailRow.terminalType) }}</span>
            </div>
            <div class="detail-item">
              <span class="item-label">功能范围</span>
              <span class="item-value">{{ pageScopeOf(detailRow).name }}</span>
            </div>
            <div class="detail-item">
              <span class="item-label">分类</span>
              <span class="item-value">{{ detailRow.categoryName || '-' }}</span>
            </div>
            <div class="detail-item">
              <span class="item-label">功能类型</span>
              <span class="item-value">{{ detailRow.pageFunctionTypeName || '-' }}</span>
            </div>
            <div class="detail-item">
              <span class="item-label">当前版本</span>
              <span class="item-value">{{ latestVersionOf(detailRow) }}</span>
            </div>
            <div class="detail-item">
              <span class="item-label">创建时间</span>
              <span class="item-value">{{ parseTime(detailRow.createTime) || '-' }}</span>
            </div>
            <div class="detail-item vertical">
              <span class="item-label">访问路径</span>
              <span class="item-value break">{{ buildRoutePath(detailRow) }}</span>
            </div>
          </div>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="detailVisible = false">关闭</van-button>
          <van-button round block type="primary" class="footer-btn" @click="handleDetailEdit">编辑源码</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 页面操作面板 -->
    <van-action-sheet v-model:show="actionVisible" :actions="actionItems" cancel-text="取消"
      close-on-click-action @cancel="actionVisible = false" @select="handleActionSelect" />

    <!-- 发布新版本 -->
    <van-popup v-model:show="publishOpen" position="bottom" round :style="popupStyle('publish', '72%')"
      @closed="onPublishClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'publish')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">发布新版本</h3>
          <span class="panel-action" @click="publishOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-form ref="publishFormRef" class="plain-form" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field :model-value="publishForm.pageCode" label="目标页面" readonly />
              <van-field v-model="publishForm.versionNum" label="发布版本号" placeholder="如: v1.0.0" required
                :rules="[{ required: true, message: '版本号不能为空' }]" />
              <van-field :model-value="publishForm.routePath" label="绑定路由路径" readonly />
            </van-cell-group>
          </van-form>
          <p class="form-tip">发布将按当前源码重新编译，约需 10-30 秒，请保持页面在前台等待。</p>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="publishOpen = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="publishing" @click="submitPublish">
            发布
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 历史版本与回滚 -->
    <van-popup v-model:show="versionOpen" position="bottom" round :style="popupStyle('version', '85%')"
      @closed="onVersionClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'version')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">历史版本管理</h3>
          <span class="panel-action" @click="versionOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div v-if="versionTarget.pageName" class="panel-subtitle">
          {{ versionTarget.pageName }} · {{ terminalLabel(versionTarget.terminalType) }}
        </div>

        <div class="panel-body">
          <div v-for="item in versionList" :key="item.id || item.versionNum" class="version-card">
            <div class="version-head">
              <span class="version-num">{{ item.versionNum }}</span>
              <span class="version-time">{{ parseTime(item.createTime) || '-' }}</span>
            </div>
            <div class="version-path">{{ item.modulePath || '暂无产物路径' }}</div>
            <div class="version-actions">
              <van-button class="version-btn" size="small" round plain type="warning"
                @click="handleRollback(item)">回退到此版本</van-button>
            </div>
          </div>

          <van-loading v-if="versionLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!versionLoading && versionList.length === 0" description="该页面暂无发布版本" />
          <div v-if="versionHasMore && !versionLoading" class="load-more" @click="loadMoreVersion">加载更多</div>
          <div v-if="!versionHasMore && !versionLoading && versionList.length > 0" class="list-end">
            共 {{ versionTotal }} 个版本
          </div>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="versionOpen = false">关闭</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 新增 / 修改页面源码 -->
    <van-popup v-model:show="formOpen" position="bottom" round :style="popupStyle('form', '92%')"
      @closed="onFormClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'form')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">{{ formTitle }}</h3>
          <span class="panel-action" @click="formOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-form ref="sourceFormRef" class="plain-form" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="form.pageCode" label="页面编码" placeholder="如: dynamicDemo" required
                :rules="[{ required: true, message: '页面编码不能为空' }]" />
              <van-field v-model="form.pageName" label="页面名称" placeholder="如: 动态测试页面" required
                :rules="[{ required: true, message: '页面名称不能为空' }]" />
              <van-field :model-value="formCategoryLabel" label="页面分类" placeholder="请选择分类" readonly is-link
                @click="openTreePicker('formCategory')" />
              <van-field :model-value="formFuncLabel" label="功能类型" placeholder="请选择功能类型" readonly is-link
                @click="openTreePicker('formFunc')" />
              <van-field label="终端类型" required>
                <template #input>
                  <van-radio-group v-model="form.terminalType" direction="horizontal" class="radio-group">
                    <van-radio name="pc">电脑端</van-radio>
                    <van-radio name="mobile">移动端</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field label="状态">
                <template #input>
                  <van-radio-group v-model="form.status" direction="horizontal" class="radio-group">
                    <van-radio name="0">正常</van-radio>
                    <van-radio name="1">停用</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field v-model="form.vueSource" type="textarea" rows="12" autosize label="Vue源码"
                placeholder="请输入页面 Vue 源码" required :rules="[{ required: true, message: 'Vue源码不能为空' }]"
                class="source-field" />
            </van-cell-group>
          </van-form>
          <p class="form-tip">电脑端使用 Monaco 编辑器可折叠高亮，手机端为纯文本编辑；字段较多时建议在电脑端编辑后再发布。</p>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="cancel">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">
            确定
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 分类 / 功能类型选择 -->
    <van-popup v-model:show="treePickerOpen" position="bottom" round :style="popupStyle('tree', '70%')">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'tree')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">{{ treePickerTitle }}</h3>
          <span class="panel-action" @click="treePickerOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="panel-body">
          <div class="tree-list">
            <div v-for="node in treePickerNodes" :key="node.value" class="tree-item"
              :class="{ active: treePickerValue === node.value }" @click="handleTreeConfirm(node)">
              <span class="tree-text">{{ node.text }}</span>
              <van-icon v-if="treePickerValue === node.value" name="success" class="tree-check" />
            </div>
          </div>
          <van-empty v-if="treePickerNodes.length === 0" description="暂无可选数据" />
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="clearTreePicker">清空选择</van-button>
          <van-button round block plain class="footer-btn" @click="treePickerOpen = false">取消</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 页面分类 / 功能类型筛选（选择类条件：左侧弹出） -->
    <van-popup v-model:show="queryDrawerOpen" position="left" :style="{ width: '78%' }">
      <div class="filter-panel">
        <div class="panel-header">
          <h3 class="panel-title">{{ queryDrawerTitle }}</h3>
          <span class="panel-action" @click="queryDrawerOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="panel-body">
          <div class="tree-list">
            <div v-for="node in queryDrawerOptions" :key="node.value === '' ? 'all' : node.value" class="tree-item"
              :class="{ active: (queryDrawerValue || '') === node.value }" @click="selectQueryNode(node)">
              <span class="tree-text">{{ node.text }}</span>
              <van-icon v-if="(queryDrawerValue || '') === node.value" name="success" class="tree-check" />
            </div>
          </div>
        </div>
      </div>
    </van-popup>

    <!-- 删除页面 -->
    <van-popup v-model:show="deleteOpen" position="bottom" round :style="popupStyle('delete', '62%')"
      @closed="onDeleteClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'delete')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">选择删除方式</h3>
          <span class="panel-action" @click="deleteOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <p class="form-tip">请选择 {{ deleteTargetText }} 的删除方式：</p>
          <van-radio-group v-model="deleteType">
            <van-cell-group :border="false">
              <van-cell title="逻辑删除" label="仅停用页面配置（状态置为停用），保留页面源码。" clickable
                @click="deleteType = 'logical'">
                <template #right-icon>
                  <van-radio name="logical" @click.stop />
                </template>
              </van-cell>
              <van-cell title="物理删除" label="彻底删除页面配置及路由元数据（不可恢复）。" clickable
                @click="deleteType = 'physical'">
                <template #right-icon>
                  <van-radio name="physical" @click.stop />
                </template>
              </van-cell>
            </van-cell-group>
          </van-radio-group>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="deleteOpen = false">取消</van-button>
          <van-button round block type="danger" class="footer-btn" :loading="deleting" @click="submitDelete">
            确定删除
          </van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobileDynamicPage">
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { showToast, showSuccessToast, showFailToast, showLoadingToast, closeToast, showConfirmDialog } from 'vant'
import {
  listPageSource, getPageSource, savePageSource,
  publishPageVersion, listPageVersions, rollbackPageVersion, getNextVersion, delPageSource
} from '@/api/lowCode/dynamicPage'
import request from '@/utils/request'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()
const route = useRoute()

/** 适配终端选项（与电脑版 el-option 文案一致） */
const terminalOptions = [
  { text: '电脑端', value: 'pc' },
  { text: '移动端', value: 'mobile' }
]

/** 功能范围选项（与电脑版筛选树二级节点一致） */
const scopeOptions = [
  { text: '管理端', value: 'admin' },
  { text: '游客端', value: 'visitor' },
  { text: '用户端', value: 'user' }
]

/** 页面状态选项 */
const statusOptions = [
  { text: '正常', value: '0' },
  { text: '停用', value: '1' }
]

const pageList = ref([])
const total = ref(0)
const loading = ref(true)
const refreshing = ref(false)
const pageSize = 15

const queryParams = reactive({
  pageNum: 1,
  pageSize,
  pageCode: undefined,
  pageName: undefined,
  modelId: undefined,
  terminalType: undefined,
  pageScope: undefined,
  pageCategory: undefined,
  pageFunctionType: undefined,
  status: undefined
})

/** 分类树 / 功能类型树（与电脑版同一接口、同一参数） */
const categoryOptions = ref([])
const pageFuncOptions = ref([])

/** 每个页面已发布的最新版本号，按页面编码+终端缓存 */
const versionMap = ref({})
/** 版本查询中或已完成的页面标识，避免重复请求 */
const versionQueued = new Set()
let versionRunning = false
let versionTimer = null

const detailVisible = ref(false)
const detailRow = ref({})

const actionVisible = ref(false)
const actionRow = ref({})
const actionItems = ref([])

const publishOpen = ref(false)
const publishing = ref(false)
const publishForm = ref({})
const publishFormRef = ref(null)
const publishRow = ref({})

const versionOpen = ref(false)
const versionLoading = ref(false)
const versionList = ref([])
const versionTotal = ref(0)
const versionTarget = ref({})
const versionQueryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  pageCode: undefined,
  terminalType: undefined,
  modelId: undefined
})

const formOpen = ref(false)
const formTitle = ref('')
const saving = ref(false)
const form = ref({})
const sourceFormRef = ref(null)

const treePickerOpen = ref(false)
const treePickerTarget = ref('')
const treePickerTitle = ref('')
const treePickerNodes = ref([])
const treePickerValue = ref(undefined)

/** 页面分类 / 功能类型筛选抽屉 */
const queryDrawerOpen = ref(false)
const queryDrawerTarget = ref('')

const deleteOpen = ref(false)
const deleteType = ref('logical')
const deleteRow = ref({})
const deleting = ref(false)

const hasMore = computed(() => pageList.value.length < total.value)
const versionHasMore = computed(() => versionList.value.length < versionTotal.value)

const queryCategoryLabel = computed(() => findTreeNodeLabel(categoryOptions.value, queryParams.pageCategory))
const queryFuncLabel = computed(() => findTreeNodeLabel(pageFuncOptions.value, queryParams.pageFunctionType))
const formCategoryLabel = computed(() => findTreeNodeLabel(categoryOptions.value, form.value.pageCategory))
const formFuncLabel = computed(() => findTreeNodeLabel(pageFuncOptions.value, form.value.pageFunctionType))

/** 筛选抽屉标题：查询条件名称 */
const queryDrawerTitle = computed(() => (queryDrawerTarget.value === 'queryFunc' ? '功能类型' : '页面分类'))

/** 筛选抽屉当前选中值 */
const queryDrawerValue = computed(() =>
  queryDrawerTarget.value === 'queryFunc' ? queryParams.pageFunctionType : queryParams.pageCategory
)

/** 筛选抽屉选项：首项固定「全部」，其余沿用分类 / 功能类型树的原有数据与字段名 */
const queryDrawerOptions = computed(() => [
  { text: '全部', value: '' },
  ...flattenTree(queryDrawerTarget.value === 'queryFunc' ? pageFuncOptions.value : categoryOptions.value)
])

const deleteTargetText = computed(() => {
  const row = deleteRow.value
  if (!row.pageName && !row.pageCode) return '该页面'
  return `${terminalLabel(row.terminalType)}页面“${row.pageName || row.pageCode}”`
})

/** 终端类型文案（与电脑版一致） */
function terminalLabel(terminalType) {
  return terminalType === 'pc' ? '电脑端' : '移动端'
}

/**
 * 页面功能范围标签
 * 功能范围是生成时的瞬态配置，未持久化到页面行；此处按生成器页面编码约定推断：
 * visitor- 前缀 = 游客端生成页；user- 前缀预留用户端；其余默认为管理端页面（与电脑版 pageScopeOf 一致）
 */
function pageScopeOf(row) {
  const code = row.pageCode || ''
  if (code.startsWith('visitor-')) {
    return { name: '游客端', key: 'visitor' }
  }
  if (code.startsWith('user-')) {
    return { name: '用户端', key: 'user' }
  }
  return { name: '管理端', key: 'admin' }
}

/** 计算页面访问路径（与电脑版 handlePublish / handlePreview 同一规则） */
function buildRoutePath(row) {
  const moduleName = row.modelTableName || 'default'
  let routePath = `/dynamic/${moduleName}/${row.pageCode}`
  if (row.terminalType === 'mobile') {
    routePath = `/mobile${routePath}`
  }
  return routePath
}

/** 查询页面源码列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  listPageSource(queryParams).then(response => {
    const list = response.rows || response.data?.records || response.data || []
    const totalVal = response.total !== undefined
      ? response.total
      : (response.data?.total !== undefined ? response.data.total : (Array.isArray(list) ? list.length : 0))
    const rows = Array.isArray(list) ? list : []
    pageList.value = reset || queryParams.pageNum === 1 ? rows : [...pageList.value, ...rows]
    total.value = Number(totalVal) || 0
    loading.value = false
    refreshing.value = false
    queueLatestVersions(rows)
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 版本号缓存键：同一页面编码的电脑端与移动端版本相互独立 */
function versionKey(row) {
  return `${row.pageCode || ''}::${row.terminalType || ''}::${row.modelId || ''}`
}

/** 卡片上的当前版本号文案 */
function latestVersionOf(row) {
  const value = versionMap.value[versionKey(row)]
  return value || '未发布'
}

/** 串行补充页面最新版本号，避免首屏并发打爆版本接口 */
function queueLatestVersions(rows) {
  if (versionTimer) {
    clearTimeout(versionTimer)
  }
  versionTimer = setTimeout(() => {
    versionTimer = null
    rows.forEach(row => {
      if (!row.pageCode) return
      versionQueued.add(versionKey(row))
    })
    runVersionQueue()
  }, 300)
}

function runVersionQueue() {
  if (versionRunning) return
  versionRunning = true
  const step = () => {
    const key = findPendingVersionKey()
    if (!key) {
      versionRunning = false
      return
    }
    const row = findRowByVersionKey(key)
    if (!row) {
      versionQueued.add(key)
      step()
      return
    }
    listPageVersions({
      pageCode: row.pageCode,
      terminalType: row.terminalType,
      modelId: row.modelId,
      pageNum: 1,
      pageSize: 1
    }).then(res => {
      const rows2 = res.rows || []
      versionMap.value = { ...versionMap.value, [key]: rows2.length ? rows2[0].versionNum : '' }
    }).catch(() => {
      versionMap.value = { ...versionMap.value, [key]: '' }
    }).finally(() => {
      step()
    })
  }
  step()
}

function findPendingVersionKey() {
  for (const row of pageList.value) {
    if (!row.pageCode) continue
    const key = versionKey(row)
    if (versionQueued.has(key) && versionMap.value[key] === undefined) return key
  }
  return ''
}

function findRowByVersionKey(key) {
  return pageList.value.find(row => versionKey(row) === key)
}

/** 记录最新版本号 */
function setLatestVersion(row, versionNum) {
  versionMap.value = { ...versionMap.value, [versionKey(row)]: versionNum || '' }
}

/** 搜索按钮操作 */
function handleQuery() {
  getList(true)
}

/** 适配终端筛选 */
function setTerminalType(terminalType) {
  queryParams.terminalType = terminalType
  getList(true)
}

/** 功能范围筛选 */
function setPageScope(pageScope) {
  queryParams.pageScope = pageScope
  getList(true)
}

/** 页面状态筛选 */
function setStatus(status) {
  queryParams.status = status
  getList(true)
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  getList(true)
}

/** 查询分类树列表（与电脑版同一接口） */
function getCategoryList() {
  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'module_type' }
  }).then(res => {
    categoryOptions.value = res.data || []
  }).catch(() => {
    categoryOptions.value = []
  })
}

/** 查询功能类型树列表（与电脑版同一接口） */
function getPageFuncList() {
  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'page_func_type' }
  }).then(res => {
    pageFuncOptions.value = res.data || []
  }).catch(() => {
    pageFuncOptions.value = []
  })
}

/** 在树中递归查找节点名称 */
function findTreeNodeLabel(nodes, id) {
  if (id === undefined || id === null || id === '') return ''
  for (const node of nodes || []) {
    if (node.id === id) return node.label || ''
    const child = findTreeNodeLabel(node.children, id)
    if (child) return `${node.label || ''} / ${child}`
  }
  return ''
}

/** 树扁平化为单列选项（子节点带缩进） */
function flattenTree(nodes, level = 0) {
  const result = []
  ;(nodes || []).forEach(node => {
    const label = node.label || node.name || String(node.id)
    result.push({
      text: `${'　'.repeat(level)}${level > 0 ? '└ ' : ''}${label}`,
      value: node.id
    })
    if (node.children && node.children.length) {
      result.push(...flattenTree(node.children, level + 1))
    }
  })
  return result
}

/** 打开页面分类 / 功能类型筛选抽屉 */
function openQueryDrawer(target) {
  queryDrawerTarget.value = target
  queryDrawerOpen.value = true
}

/** 筛选抽屉选中：回填、关闭抽屉并触发查询；选「全部」清空该条件 */
function selectQueryNode(node) {
  const value = node.value === '' ? undefined : node.value
  if (queryDrawerTarget.value === 'queryFunc') {
    queryParams.pageFunctionType = value
  } else {
    queryParams.pageCategory = value
  }
  queryDrawerOpen.value = false
  getList(true)
}

/** 打开分类 / 功能类型选择（表单） */
function openTreePicker(target) {
  treePickerTarget.value = target
  if (target === 'formCategory') {
    treePickerTitle.value = '选择页面分类'
    treePickerNodes.value = flattenTree(categoryOptions.value)
    treePickerValue.value = form.value.pageCategory
  } else {
    treePickerTitle.value = '选择功能类型'
    treePickerNodes.value = flattenTree(pageFuncOptions.value)
    treePickerValue.value = form.value.pageFunctionType
  }
  treePickerOpen.value = true
}

/** 选择分类 / 功能类型（表单）：仅回填表单字段 */
function handleTreeConfirm(node) {
  if (treePickerTarget.value === 'formCategory') {
    form.value.pageCategory = node.value
  } else {
    form.value.pageFunctionType = node.value
  }
  treePickerOpen.value = false
}

/** 清空表单中的分类 / 功能类型选择 */
function clearTreePicker() {
  treePickerOpen.value = false
  if (treePickerTarget.value === 'formCategory') {
    form.value.pageCategory = undefined
  } else {
    form.value.pageFunctionType = undefined
  }
}

/** 查看详情 */
function handleDetail(row) {
  detailRow.value = { ...row }
  detailVisible.value = true
  if (row.pageCode && versionMap.value[versionKey(row)] === undefined) {
    versionQueued.add(versionKey(row))
    runVersionQueue()
  }
}

/** 详情弹层关闭后刷新背后数据 */
function onDetailClosed() {
  getList(true)
}

/** 打开操作面板 */
function openActionPanel(row) {
  actionRow.value = { ...row }
  actionItems.value = [
    { name: '查看详情', key: 'detail' },
    { name: '编辑源码', key: 'edit' },
    { name: '发布新版本', key: 'publish' },
    { name: '历史版本与回滚', key: 'version' },
    { name: '预览页面', key: 'preview' },
    { name: '删除页面', key: 'delete', color: '#EF4444' }
  ]
  actionVisible.value = true
}

function handleActionSelect(action) {
  const row = actionRow.value
  if (action.key === 'detail') {
    handleDetail(row)
  } else if (action.key === 'edit') {
    handleUpdate(row)
  } else if (action.key === 'publish') {
    handlePublish(row)
  } else if (action.key === 'version') {
    handleVersionHistory(row)
  } else if (action.key === 'preview') {
    handlePreview(row)
  } else if (action.key === 'delete') {
    handleDelete(row)
  }
}

/** 发布操作（与电脑版一致：路由按终端类型拼装，版本号由后端建议） */
function handlePublish(row) {
  publishRow.value = { ...row }
  publishForm.value = {
    pageCode: row.pageCode,
    versionNum: '',
    routePath: buildRoutePath(row),
    terminalType: row.terminalType,
    modelId: row.modelId
  }
  publishOpen.value = true
  getNextVersion({ pageCode: row.pageCode, terminalType: row.terminalType, modelId: row.modelId }).then(response => {
    publishForm.value.versionNum = response.data
  }).catch(() => {})
}

/** 发布弹层关闭后刷新背后数据 */
function onPublishClosed() {
  getList(true)
}

/** 编译发布：手机端浏览器切后台会中断编译，需先提示 */
function submitPublish() {
  publishFormRef.value.validate().then(() => {
    showConfirmDialog({
      title: '发布确认',
      message: '正在编译并发布，大约需要 10-30 秒，请保持页面在前台等待。确认开始发布吗？'
    }).then(() => {
      publishing.value = true
      showLoadingToast({ message: '正在编译并发布...', forbidClick: true, duration: 0 })
      publishPageVersion(publishForm.value).then(() => {
        closeToast()
        showSuccessToast('编译并发布成功')
        setLatestVersion(publishRow.value, publishForm.value.versionNum)
        versionQueued.add(versionKey(publishRow.value))
        publishOpen.value = false
        getList(true)
      }).catch(() => {
        closeToast()
      }).finally(() => {
        publishing.value = false
      })
    }).catch(() => {})
  }).catch(() => {
    showToast('请填写发布版本号')
  })
}

/** 历史版本查看（查询条件沿用电脑版字段名） */
function handleVersionHistory(row) {
  versionTarget.value = { ...row }
  versionQueryParams.pageCode = row.pageCode
  versionQueryParams.terminalType = row.terminalType
  versionQueryParams.modelId = row.modelId
  versionQueryParams.pageNum = 1
  versionList.value = []
  versionTotal.value = 0
  versionOpen.value = true
  getVersionList()
}

/** 查询版本列表 */
function getVersionList() {
  versionLoading.value = true
  listPageVersions(versionQueryParams).then(response => {
    const rows = response.rows || []
    versionList.value = versionQueryParams.pageNum === 1 ? rows : [...versionList.value, ...rows]
    versionTotal.value = response.total || 0
    versionLoading.value = false
    if (versionQueryParams.pageNum === 1 && rows.length) {
      setLatestVersion(versionTarget.value, rows[0].versionNum)
    }
  }).catch(() => {
    versionLoading.value = false
  })
}

function loadMoreVersion() {
  versionQueryParams.pageNum++
  getVersionList()
}

/** 版本弹层关闭后刷新背后数据 */
function onVersionClosed() {
  getList(true)
}

/** 回退版本（请求参数沿用电脑版字段名） */
function handleRollback(item) {
  const target = versionTarget.value
  showConfirmDialog({
    title: '回滚确认',
    message: `确认要将页面回滚到版本 ${item.versionNum} 吗？`
  }).then(() => {
    return rollbackPageVersion({
      pageCode: target.pageCode,
      versionNum: item.versionNum,
      terminalType: target.terminalType,
      modelId: target.modelId
    })
  }).then(() => {
    showSuccessToast('回退成功，预览已生效')
    setLatestVersion(target, item.versionNum)
    versionQueued.add(versionKey(target))
    versionOpen.value = false
  }).catch(() => {})
}

/** 预览操作：必须先发布过（存在版本记录）才能预览 */
function handlePreview(row) {
  showLoadingToast({ message: '正在校验发布状态...', forbidClick: true, duration: 0 })
  listPageVersions({
    pageCode: row.pageCode,
    terminalType: row.terminalType,
    modelId: row.modelId,
    pageNum: 1,
    pageSize: 1
  }).then(res => {
    closeToast()
    const versions = res.rows || []
    if (versions.length === 0) {
      showToast('该页面尚未发布，请先执行“发布”操作后再预览')
      return
    }
    let routePath = buildRoutePath(row)
    if (String(row.pageCode || '').startsWith('visitor-')) {
      routePath = `/portal${routePath}`
    }
    const appId = sessionStorage.getItem('App-Id')
    if (appId) {
      routePath = `/app/${appId}${routePath}`
    }
    const targetUrl = window.location.origin + routePath
    showConfirmDialog({
      title: '预览页面',
      message: `将在当前窗口打开预览：${routePath}`
    }).then(() => {
      window.location.href = targetUrl
    }).catch(() => {})
  }).catch(() => {
    closeToast()
    showFailToast('预览失败，请稍后重试')
  })
}

/** 表单重置（字段与电脑版 reset 保持一致） */
function reset() {
  form.value = {
    id: undefined,
    pageCode: undefined,
    pageName: undefined,
    vueSource: '<template>\n  <div>\n    <h1>Hello World</h1>\n  </div>\n</template>\n\n<script setup>\n<\/script>',
    status: '0',
    modelId: queryParams.modelId || (route.query.modelId ? String(route.query.modelId) : undefined),
    terminalType: 'pc',
    pageCategory: undefined,
    pageFunctionType: undefined,
    pageType: 'pageType'
  }
  sourceFormRef.value && sourceFormRef.value.resetValidation()
}

/** 新增页面 */
function handleAdd() {
  reset()
  formTitle.value = '新增动态页面源码'
  formOpen.value = true
}

/** 修改页面源码 */
function handleUpdate(row) {
  reset()
  getPageSource(row.id).then(response => {
    form.value = { ...response.data }
    formTitle.value = '修改动态页面源码'
    formOpen.value = true
  }).catch(() => {
    showToast('页面源码加载失败')
  })
}

/** 从详情弹层进入编辑 */
function handleDetailEdit() {
  const row = detailRow.value
  detailVisible.value = false
  handleUpdate(row)
}

/** 表单弹层关闭后刷新背后数据 */
function onFormClosed() {
  saving.value = false
  getList(true)
}

/** 取消按钮 */
function cancel() {
  formOpen.value = false
}

/** 提交保存 */
function submitForm() {
  sourceFormRef.value.validate().then(() => {
    saving.value = true
    savePageSource(form.value).then(() => {
      showSuccessToast('保存成功')
      formOpen.value = false
    }).catch(() => {
      saving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

/** 删除页面：先选删除方式，再确认执行 */
function handleDelete(row) {
  deleteRow.value = { ...row }
  deleteType.value = 'logical'
  deleteOpen.value = true
}

/** 删除弹层关闭后刷新背后数据 */
function onDeleteClosed() {
  deleting.value = false
  deleteType.value = 'logical'
}

function submitDelete() {
  const row = deleteRow.value
  const isPhysical = deleteType.value === 'physical'
  showConfirmDialog({
    title: '删除确认',
    message: isPhysical
      ? `物理删除将彻底移除${deleteTargetText.value}的配置与路由元数据，不可恢复。确认继续吗？`
      : `逻辑删除将把${deleteTargetText.value}的状态置为停用并保留源码。确认继续吗？`
  }).then(() => {
    deleting.value = true
    return delPageSource(row.id, isPhysical)
  }).then(() => {
    showSuccessToast('删除成功')
    deleteOpen.value = false
    getList(true)
  }).catch(() => {
    deleting.value = false
  })
}

/* ==================== 弹层手势下拉关闭 ==================== */
const dragTarget = ref('')
const dragOffset = ref(0)
let dragStartY = 0

/** 弹层样式：拖动时跟随手指下移 */
function popupStyle(target, height) {
  const style = { height }
  if (dragTarget.value === target && dragOffset.value > 0) {
    style.transform = `translate3d(0, ${dragOffset.value}px, 0)`
    style.transition = 'none'
  }
  return style
}

function onDragStart(event, target) {
  dragStartY = event.touches[0].clientY
  dragTarget.value = target
  dragOffset.value = 0
}

function onDragMove(event) {
  if (!dragTarget.value) return
  const delta = event.touches[0].clientY - dragStartY
  dragOffset.value = delta > 0 ? delta : 0
}

function onDragEnd() {
  if (!dragTarget.value) return
  const target = dragTarget.value
  const closedByDrag = dragOffset.value > 80
  dragTarget.value = ''
  dragOffset.value = 0
  if (!closedByDrag) return
  if (target === 'detail') {
    detailVisible.value = false
  } else if (target === 'publish') {
    publishOpen.value = false
  } else if (target === 'version') {
    versionOpen.value = false
  } else if (target === 'form') {
    formOpen.value = false
  } else if (target === 'tree') {
    treePickerOpen.value = false
  } else if (target === 'delete') {
    deleteOpen.value = false
  }
}

onMounted(() => {
  if (route.query.modelId) {
    const mId = route.query.modelId
    const rawMid = Array.isArray(mId) ? mId[0] : mId
    queryParams.modelId = rawMid ? String(rawMid) : undefined
  }
  getList(true)
  getCategoryList()
  getPageFuncList()
})
</script>

<style lang="scss" scoped>
.dynamic-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

:deep(.header-inner .header-right) {
  width: auto;
  min-width: 56px;
}

.header-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;

  .header-action {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 44px;
    height: 44px;
    color: #fff;
  }
}

.page-body {
  padding: 12px;
  min-width: 0;
}

.filter-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 0 10px;
  min-width: 0;

  .filter-label {
    flex-shrink: 0;
    font-size: 12px;
    color: #94A3B8;
  }
}

.filter-chips {
  display: flex;
  flex-wrap: nowrap;
  gap: 10px;
  min-width: 0;
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;

  .chip {
    position: relative;
    flex-shrink: 0;
    display: inline-flex;
    align-items: center;
    min-height: 34px;
    padding: 0 14px;
    border-radius: 17px;
    background: #fff;
    color: #64748B;
    font-size: 13px;

    /* 视觉保持 34px，触控区补到 44px */
    &::before {
      content: '';
      position: absolute;
      top: -5px;
      right: 0;
      bottom: -5px;
      left: 0;
    }

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

/* 页面分类 / 功能类型入口：选项较多，点按唤起左侧抽屉 */
.entry-chips {
  padding: 0 0 10px;

  .entry-chip {
    max-width: 48%;
    gap: 4px;

    .entry-text {
      min-width: 0;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .van-icon {
      flex-shrink: 0;
    }
  }
}

.page-list {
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

.page-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .page-name {
      flex: 1;
      min-width: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .card-tags {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 8px;
    min-width: 0;
  }

  .card-row {
    display: flex;
    gap: 8px;
    margin-top: 6px;
    font-size: 12px;
    min-width: 0;

    .row-label {
      flex-shrink: 0;
      width: 60px;
      color: #94A3B8;
    }

    .row-value {
      flex: 1;
      min-width: 0;
      color: #334155;
      word-break: break-all;
    }
  }

  .card-actions {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 12px;
    padding-top: 10px;
    border-top: 1px solid #F1F5F9;

    .card-btn {
      flex: 1 1 40%;
      min-width: 0;
      height: 44px;
      padding: 0 8px;
      font-size: 13px;
    }
  }
}

.terminal-badge {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  min-height: 22px;
  padding: 0 8px;
  border-radius: 8px;
  font-size: 12px;

  &.is-pc {
    background: #F1F5F9;
    color: #475569;
  }

  &.is-mobile {
    background: #FEF3C7;
    color: #B45309;
  }
}

.scope-badge {
  display: inline-flex;
  align-items: center;
  min-height: 22px;
  padding: 0 8px;
  border-radius: 8px;
  font-size: 12px;

  &.scope-admin {
    background: #EFF6FF;
    color: #3B82F6;
  }

  &.scope-visitor {
    background: #FEF3C7;
    color: #B45309;
  }

  &.scope-user {
    background: #F1F5F9;
    color: #64748B;
  }
}

.load-more {
  text-align: center;
  padding: 14px 0;
  min-height: 44px;
  color: #3B82F6;
  font-size: 13px;
}

.list-end {
  text-align: center;
  padding: 12px 0;
  color: #94A3B8;
  font-size: 12px;
}

/* 弹层公共结构 */
.panel-header {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  padding: 8px 16px;
  background: #fff;
  border-bottom: 1px solid #F1F5F9;

  .panel-title {
    flex: 1;
    min-width: 0;
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .panel-action {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    width: 44px;
    height: 44px;
    flex-shrink: 0;
    color: #64748B;
  }
}

.panel-subtitle {
  flex-shrink: 0;
  padding: 10px 16px 0;
  font-size: 12px;
  color: #94A3B8;
  word-break: break-all;
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 0;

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
    min-width: 0;
    min-height: 44px;
    font-size: 15px;
  }
}

.form-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

/* 筛选抽屉面板（左侧弹出） */
.filter-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.plain-form {
  :deep(.van-field__label) {
    width: 84px;
    font-size: 13px;
  }

  :deep(.van-field__control) {
    font-size: 13px;
    min-width: 0;
  }

  .radio-group {
    display: flex;
    flex-wrap: wrap;
    gap: 4px 16px;
  }

  .source-field {
    :deep(.van-field__control) {
      min-height: 200px;
      font-size: 12px;
      line-height: 1.6;
      padding: 8px;
      border-radius: 10px;
      background: #F8FAFC;
    }
  }
}

.form-tip {
  margin: 8px 16px 0;
  font-size: 12px;
  line-height: 1.7;
  color: #94A3B8;
}

/* 详情弹层 */
.detail-tags {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  padding: 12px 16px 4px;
}

.detail-list {
  padding: 8px 12px 0;

  .detail-item {
    display: flex;
    gap: 10px;
    padding: 12px;
    margin-bottom: 8px;
    background: #fff;
    border-radius: 12px;
    font-size: 13px;
    min-width: 0;

    &.vertical {
      flex-direction: column;
      gap: 4px;
    }

    .item-label {
      flex-shrink: 0;
      width: 72px;
      color: #94A3B8;
    }

    .item-value {
      flex: 1;
      min-width: 0;
      color: #334155;
      word-break: break-all;

      &.break {
        color: #3B82F6;
      }
    }
  }
}

/* 版本列表 */
.version-card {
  margin: 0 12px 10px;
  padding: 12px 14px;
  background: #fff;
  border-radius: 16px;
  min-width: 0;

  .version-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    min-width: 0;

    .version-num {
      flex: 1;
      min-width: 0;
      font-size: 14px;
      font-weight: 700;
      color: #0F172A;
      word-break: break-all;
    }

    .version-time {
      flex-shrink: 0;
      font-size: 12px;
      color: #94A3B8;
    }
  }

  .version-path {
    margin-top: 6px;
    font-size: 12px;
    color: #64748B;
    word-break: break-all;
  }

  .version-actions {
    display: flex;
    justify-content: flex-end;
    margin-top: 10px;
    padding-top: 10px;
    border-top: 1px solid #F1F5F9;

    .version-btn {
      min-height: 44px;
      padding: 0 16px;
      font-size: 13px;
    }
  }
}

/* 分类 / 功能类型选择 */
.tree-list {
  padding: 0 12px;

  .tree-item {
    display: flex;
    align-items: center;
    gap: 8px;
    min-height: 44px;
    padding: 0 12px;
    margin-bottom: 6px;
    border-radius: 10px;
    background: #fff;
    font-size: 13px;
    color: #334155;
    min-width: 0;

    .tree-text {
      flex: 1;
      min-width: 0;
      word-break: break-all;
    }

    .tree-check {
      flex-shrink: 0;
      color: #3B82F6;
    }

    &.active {
      background: #EFF6FF;
      color: #3B82F6;
      font-weight: 600;
    }
  }
}
</style>
