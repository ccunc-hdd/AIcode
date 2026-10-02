<template>
  <div class="subsystem-page">
    <mobile-page-header title="子系统模块">
      <template #right>
        <div class="header-actions">
          <span v-hasPermi="['lowcode:subsystem:add']" class="header-action" @click="handleAdd">
            <van-icon name="plus" size="18" />
          </span>
        </div>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <van-search v-model="queryParams.subsystemName" placeholder="请输入子系统名称" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <!-- 类别筛选 -->
      <div class="filter-row">
        <span class="filter-label">类别</span>
        <div class="filter-chips">
          <span class="chip" :class="{ active: !queryParams.categoryId }" @click="setCategory(undefined)">全部</span>
          <span class="chip" :class="{ active: !!queryParams.categoryId }" @click="categoryFilterVisible = true">
            {{ categoryLabel }}<van-icon name="arrow-down" class="chip-caret" />
          </span>
        </div>
      </div>

      <!-- 状态筛选 -->
      <div class="filter-row">
        <span class="filter-label">状态</span>
        <div class="filter-chips">
          <span class="chip" :class="{ active: queryParams.status === undefined }"
            @click="setStatus(undefined)">全部</span>
          <span v-for="item in statusOptions" :key="item.value" class="chip"
            :class="{ active: queryParams.status === item.value }" @click="setStatus(item.value)">{{ item.text }}</span>
        </div>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="subsystem-list">
          <div v-for="item in subsystemList" :key="item.id" class="subsystem-card">
            <div class="card-head">
              <span class="subsystem-name">{{ item.subsystemName }}</span>
              <van-tag :type="isEnabled(item) ? 'success' : 'danger'">{{ statusText(item) }}</van-tag>
            </div>

            <div class="card-meta">
              <span class="meta-item"><van-icon name="apps-o" /> {{ item.categoryName || '未分类' }}</span>
            </div>

            <div class="card-row">
              <span class="row-label">编号</span>
              <span class="row-value">{{ item.id }}</span>
            </div>
            <div class="card-row">
              <span class="row-label">创建时间</span>
              <span class="row-value">{{ parseTime(item.createTime) || '-' }}</span>
            </div>

            <div class="card-actions">
              <van-button v-hasPermi="['lowcode:subsystem:edit']" class="card-btn" size="small" round plain
                type="primary" @click="handleUpdate(item)">修改</van-button>
              <van-button v-hasPermi="['lowcode:subsystem:remove']" class="card-btn" size="small" round plain
                type="danger" @click="handleDelete(item)">删除</van-button>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && subsystemList.length === 0" description="暂无子系统数据" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && subsystemList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 类别查询条件：选择类条件不常驻，从左侧抽屉展开 -->
    <van-popup v-model:show="categoryFilterVisible" position="left" :style="{ width: '78%' }">
      <div class="picker-panel">
        <div class="panel-header">
          <h3 class="panel-title">类别</h3>
          <span class="panel-action" @click="categoryFilterVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <div class="pick-row" :class="{ active: !queryParams.categoryId }" :style="indent(0)"
            @click="selectCategoryFilter(undefined)">
            <span class="pick-label">全部</span>
            <van-icon v-if="!queryParams.categoryId" name="success" class="pick-check" />
          </div>

          <div v-for="node in categoryNodes" :key="node.id" class="pick-row"
            :class="{ active: queryParams.categoryId === node.id }" :style="indent(node._depth)"
            @click="selectCategoryFilter(node.id)">
            <span class="pick-label">{{ node.label }}</span>
            <van-icon v-if="queryParams.categoryId === node.id" name="success" class="pick-check" />
          </div>

          <van-loading v-if="categoryLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!categoryLoading && categoryNodes.length === 0" description="暂无可选类别" />
        </div>
      </div>
    </van-popup>

    <!-- 添加 / 修改子系统 -->
    <van-popup v-model:show="open" position="bottom" round :style="popupStyle('form', '90%')" @closed="onFormClosed">
      <div class="form-panel" :style="panelStyle('form')">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'form')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">{{ title }}</h3>
          <span class="panel-action" @click="open = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-form ref="subsystemFormRef" class="subsystem-form" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="form.subsystemName" label="子系统名称" placeholder="请输入子系统名称" maxlength="64"
                required :rules="[{ required: true, message: '子系统名称不能为空' }]" />
              <van-field :model-value="formCategoryLabel" label="所属类别" placeholder="请选择类别" readonly is-link required
                :rules="[{ required: true, message: '所属类别不能为空' }]" @click="categoryVisible = true" />
              <van-field label="状态">
                <template #input>
                  <van-radio-group v-model="form.status" direction="horizontal" class="radio-group">
                    <van-radio v-for="item in statusOptions" :key="item.value" :name="item.value">{{ item.text }}
                    </van-radio>
                  </van-radio-group>
                </template>
              </van-field>
            </van-cell-group>

            <div class="section-title">项目需求</div>
            <van-cell-group :border="false">
              <van-field v-model="form.projectRequirement" type="textarea" rows="4" autosize maxlength="2000"
                placeholder="请输入项目需求" />
            </van-cell-group>

            <div class="section-title">需求响应</div>
            <van-cell-group :border="false">
              <van-field v-model="form.requirementResponse" type="textarea" rows="4" autosize maxlength="2000"
                placeholder="请输入需求响应" />
            </van-cell-group>

            <div class="section-title">功能模块</div>
            <van-cell-group :border="false">
              <van-field v-model="form.functionalModule" type="textarea" rows="4" autosize maxlength="2000"
                placeholder="请输入功能模块" />
            </van-cell-group>

            <div class="section-title">备注</div>
            <van-cell-group :border="false">
              <van-field v-model="form.remark" type="textarea" rows="3" autosize maxlength="500"
                placeholder="请输入内容" />
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="cancel">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 所属类别选择 -->
    <van-popup v-model:show="categoryVisible" position="bottom" round :style="{ height: '80%' }">
      <div class="picker-panel">
        <div class="panel-header">
          <h3 class="panel-title">选择所属类别</h3>
          <span class="panel-action" @click="categoryVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <div v-for="node in categoryNodes" :key="node.id" class="pick-row"
            :class="{ active: form.categoryId === node.id }" :style="indent(node._depth)"
            @click="selectCategory(node)">
            <span class="pick-label">{{ node.label }}</span>
            <van-icon v-if="form.categoryId === node.id" name="success" class="pick-check" />
          </div>

          <van-loading v-if="categoryLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!categoryLoading && categoryNodes.length === 0" description="暂无可选类别" />
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="categoryVisible = false">取消</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobileSubsystem">
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { listSubsystem, getSubsystem, delSubsystem, addSubsystem, updateSubsystem } from '@/api/lowCode/subsystem'
import request from '@/utils/request'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()
const route = useRoute()

const statusOptions = [
  { text: '正常', value: '0' },
  { text: '停用', value: '1' }
]

const subsystemList = ref([])
const total = ref(0)
const loading = ref(true)
const refreshing = ref(false)
const pageSize = 10

const queryParams = reactive({
  pageNum: 1,
  pageSize,
  subsystemName: undefined,
  categoryId: undefined,
  status: undefined
})

const hasMore = computed(() => subsystemList.value.length < total.value)

// 类别树
const categoryOptions = ref([])
const categoryLoading = ref(false)
const categoryVisible = ref(false)
// 类别查询条件抽屉（与表单的 categoryVisible 分开，避免两个入口互相干扰）
const categoryFilterVisible = ref(false)

// 表单
const open = ref(false)
const title = ref('')
const saving = ref(false)
const subsystemFormRef = ref(null)
const form = ref({})

const categoryNodes = computed(() => flatten(categoryOptions.value))

const categoryLabel = computed(() => {
  if (!queryParams.categoryId) return '全部类别'
  const node = flatten(categoryOptions.value).find(item => item.id === queryParams.categoryId)
  return node ? node.label : '已选类别'
})

const formCategoryLabel = computed(() => {
  if (!form.value.categoryId) return ''
  const node = flatten(categoryOptions.value).find(item => item.id === form.value.categoryId)
  return node ? node.label : ''
})

/** 展开类别树为带层级的平铺列表（可行内展示，避免横向滚动） */
function flatten(nodes, depth = 0) {
  const list = []
  ;(nodes || []).forEach(node => {
    list.push({ ...node, _depth: depth })
    if (node.children && node.children.length) {
      list.push(...flatten(node.children, depth + 1))
    }
  })
  return list
}

/** 层级缩进 */
function indent(depth) {
  return { paddingLeft: (16 + Math.min(depth || 0, 4) * 14) + 'px' }
}

/** 查询子系统列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  listSubsystem(queryParams).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    subsystemList.value = queryParams.pageNum === 1 ? rows : [...subsystemList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 查询类别树 */
function getCategoryTree() {
  categoryLoading.value = true
  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'module_type' }
  }).then(res => {
    categoryOptions.value = res.data || []
    categoryLoading.value = false
  }).catch(() => {
    categoryOptions.value = []
    categoryLoading.value = false
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  getList(true)
}

/** 类别筛选 */
function setCategory(categoryId) {
  queryParams.categoryId = categoryId
  getList(true)
}

/** 类别查询条件选中：回填 queryParams、关闭左侧抽屉并触发查询；选「全部」清空该条件 */
function selectCategoryFilter(categoryId) {
  categoryFilterVisible.value = false
  setCategory(categoryId)
}

/** 状态筛选 */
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

/** 状态文案 */
function statusText(row) {
  return String(row.status) === '0' ? '正常' : '停用'
}

/** 是否正常状态 */
function isEnabled(row) {
  return String(row.status) === '0'
}

/** 表单重置 */
function reset() {
  form.value = {
    id: undefined,
    subsystemName: undefined,
    categoryId: undefined,
    projectRequirement: undefined,
    requirementResponse: undefined,
    functionalModule: undefined,
    status: '0',
    remark: undefined
  }
  subsystemFormRef.value && subsystemFormRef.value.resetValidation()
}

/** 取消按钮 */
function cancel() {
  open.value = false
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  title.value = '添加子系统'
  open.value = true
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  getSubsystem(row.id).then(res => {
    form.value = res.data || {}
    title.value = '修改子系统'
    open.value = true
  }).catch(() => {
    showToast('子系统数据加载失败')
  })
}

/** 弹层关闭后刷新背后数据 */
function onFormClosed() {
  getList()
}

/** 选择所属类别 */
function selectCategory(node) {
  form.value.categoryId = node.id
  categoryVisible.value = false
}

/** 提交按钮 */
function submitForm() {
  subsystemFormRef.value.validate().then(() => {
    saving.value = true
    const isUpdate = form.value.id != undefined
    const requestAction = isUpdate ? updateSubsystem(form.value) : addSubsystem(form.value)
    requestAction.then(() => {
      showSuccessToast(isUpdate ? '修改成功' : '新增成功')
      saving.value = false
      open.value = false
    }).catch(() => {
      saving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除子系统编号为"' + row.id + '"的数据项？'
  }).then(() => {
    return delSubsystem(row.id)
  }).then(() => {
    showSuccessToast('删除成功')
    getList(true)
  }).catch(() => {})
}

/** 手势下拉关闭：拖动距离记录 */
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

/** 弹层内容样式：拖动时跟随手指下移 */
function panelStyle(target) {
  if (dragTarget.value === target && dragOffset.value > 0) {
    return { transform: `translate3d(0, ${dragOffset.value}px, 0)`, transition: 'none' }
  }
  return {}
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
  if (target === 'form') {
    open.value = false
  }
}

onMounted(() => {
  getCategoryTree()
  if (route.query.cagetoryId) {
    queryParams.categoryId = route.query.cagetoryId
  }
  getList(true)
})
</script>

<style lang="scss" scoped>
.subsystem-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.page-body {
  padding: 12px;
}

/* 头部操作按钮保持 44px 触控区 */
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
  flex-wrap: wrap;
  gap: 10px;
  min-width: 0;

  .chip {
    position: relative;
    display: inline-flex;
    align-items: center;
    gap: 3px;
    min-height: 34px;
    padding: 0 14px;
    border-radius: 17px;
    background: #fff;
    color: #64748B;
    font-size: 13px;
    max-width: 60vw;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;

    /* 视觉保持 34px，触控区补到 44px */
    &::before {
      content: '';
      position: absolute;
      top: -5px;
      right: 0;
      bottom: -5px;
      left: 0;
    }

    .chip-caret {
      flex-shrink: 0;
      font-size: 12px;
    }

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

.subsystem-list {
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

.subsystem-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .subsystem-name {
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

  .card-meta {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-top: 8px;
    font-size: 12px;
    color: #94A3B8;
    min-width: 0;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .card-row {
    display: flex;
    gap: 8px;
    margin-top: 6px;
    font-size: 12px;
    min-width: 0;

    .row-label {
      flex-shrink: 0;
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
    gap: 10px;
    margin-top: 12px;
    padding-top: 10px;
    border-top: 1px solid #F1F5F9;

    .card-btn {
      flex: 1;
      min-width: 0;
      height: 44px;
      font-size: 13px;
    }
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

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 0;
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

/* 表单弹层 */
.form-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.subsystem-form {
  :deep(.van-field__label) {
    width: 88px;
    font-size: 13px;
  }

  :deep(.van-field__body) {
    min-width: 0;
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

  .section-title {
    padding: 12px 16px 8px;
    font-size: 12px;
    color: #94A3B8;
  }
}

:deep(.van-radio) {
  min-height: 44px;
}

/* 类别选择弹层 */
.picker-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.pick-row {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 48px;
  margin: 0 12px 8px;
  padding-right: 14px;
  background: #fff;
  border-radius: 12px;
  min-width: 0;

  .pick-label {
    flex: 1;
    min-width: 0;
    font-size: 13px;
    color: #0F172A;
    word-break: break-all;
  }

  .pick-check {
    flex-shrink: 0;
    color: #3B82F6;
  }

  &.active {
    background: #EFF6FF;

    .pick-label {
      color: #3B82F6;
      font-weight: 600;
    }
  }
}
</style>
