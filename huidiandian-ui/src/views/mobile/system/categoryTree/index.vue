<template>
  <div class="category-page">
    <mobile-page-header title="数据类别管理">
      <template #right>
        <span class="header-tree-btn" @click="openTree">
          <van-icon name="apps-o" size="18" />
        </span>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <!-- 查询条件 -->
      <div class="search-box">
        <van-field v-model="queryParams.categoryType" placeholder="请输入类别类型" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <van-field v-model="queryParams.nodeName" placeholder="请输入节点名称" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <div class="search-actions">
          <van-button round plain size="small" class="search-btn" @click="resetQuery">重置</van-button>
          <van-button round type="primary" size="small" class="search-btn" @click="handleQuery">查询</van-button>
        </div>
      </div>

      <!-- 当前分类 / 展开折叠 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: !!queryParams.parentId }" @click="openTree">
          <van-icon name="apps-o" /> {{ filterLabel }}
        </span>
        <span class="chip" @click="toggleExpandAll">
          <van-icon :name="isExpandAll ? 'shrink' : 'expand'" /> {{ isExpandAll ? '折叠全部' : '展开全部' }}
        </span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="node-list">
          <div v-for="node in flatNodes" :key="node.id" class="node-card"
            :class="{ 'node-child': node._depth > 0 }" :style="indent(node._depth)" @click="handleUpdate(node)">
            <div class="node-head">
              <van-icon v-if="node._hasChildren" :name="isCollapsed(node.id) ? 'arrow' : 'arrow-down'"
                class="node-caret" @click.stop="toggleNode(node.id)" />
              <span class="node-name">{{ node.label }}</span>
            </div>
            <div class="node-meta">
              <span class="meta-item"><van-icon name="label-o" /> {{ node.type || '-' }}</span>
              <span class="meta-item"><van-icon name="bookmark-o" /> {{ node.value || '-' }}</span>
              <span class="meta-item"><van-icon name="sort" /> 排序 {{ node.sort ?? 0 }}</span>
            </div>
            <div class="node-foot">
              <span class="foot-btn" @click.stop="handleAdd(node)"><van-icon name="plus" /> 增加</span>
              <span class="foot-btn" @click.stop="handleUpdate(node)"><van-icon name="edit" /> 修改</span>
              <span class="foot-btn danger" @click.stop="handleDelete(node)"><van-icon name="delete-o" /> 删除</span>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && flatNodes.length === 0" description="暂无类别数据" />
          <div v-if="!loading && flatNodes.length > 0" class="list-end">共 {{ flatNodes.length }} 个节点</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 底部操作条 -->
    <div class="action-bar">
      <van-button type="primary" size="small" round icon="plus" class="add-btn" @click="handleAdd()">添加</van-button>
      <van-button size="small" round icon="apps-o" class="icon-btn" @click="openTree" />
      <van-button size="small" round icon="replay" class="icon-btn" @click="handleRefreshCache" />
    </div>

    <!-- 分类树抽屉 -->
    <van-popup v-model:show="treeVisible" position="left" :style="{ width: '78%' }">
      <div class="tree-drawer">
        <div class="panel-header">
          <h3>选择分类节点</h3>
          <van-icon name="cross" size="18" @click="treeVisible = false" />
        </div>
        <div class="drawer-search">
          <van-search v-model="categoryName" placeholder="请输入节点名称" shape="round" />
        </div>
        <div class="drawer-body">
          <div class="tree-row root" :class="{ active: !queryParams.parentId }" @click="handleNodeClick({ id: 0 })">
            <span class="node-caret"></span>
            <span class="tree-label">全部分类</span>
          </div>
          <div v-for="node in drawerNodes" :key="node.id" class="tree-row"
            :class="{ active: queryParams.parentId === node.id }" :style="indent(node._depth)"
            @click="handleNodeClick(node)">
            <van-icon v-if="node._hasChildren" :name="isCollapsed(node.id) ? 'arrow' : 'arrow-down'"
              class="node-caret" @click.stop="toggleNode(node.id)" />
            <span v-else class="node-caret"></span>
            <span class="tree-label">{{ node.label }}</span>
          </div>
          <van-empty v-if="drawerNodes.length === 0" description="暂无分类节点" />
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="treeVisible = false">取消</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 上级分类选择 -->
    <van-popup v-model:show="parentVisible" position="bottom" round :style="{ height: '70%' }">
      <div class="picker-panel">
        <div class="panel-header">
          <h3>选择上级分类</h3>
          <van-icon name="cross" size="18" @click="parentVisible = false" />
        </div>
        <div class="picker-body">
          <div class="pick-row root" :class="{ active: form.parentId === 0 }" @click="selectParent(0)">
            <span class="pick-label">顶级分类</span>
            <van-icon v-if="form.parentId === 0" name="success" class="pick-check" />
          </div>
          <div v-for="node in parentNodes" :key="node.id" class="pick-row"
            :class="{ active: form.parentId === node.id }" :style="indent(node._depth)" @click="selectParent(node.id)">
            <span class="pick-label">{{ node.label }}</span>
            <van-icon v-if="form.parentId === node.id" name="success" class="pick-check" />
          </div>
          <van-empty v-if="parentNodes.length === 0" description="暂无可选上级分类" />
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="parentVisible = false">取消</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 添加或修改类别 -->
    <van-popup v-model:show="open" position="bottom" round :style="{ height: '90%' }" @closed="onFormClosed">
      <div class="form-panel">
        <div class="panel-header">
          <h3>{{ title }}</h3>
          <van-icon name="cross" size="18" @click="open = false" />
        </div>

        <div class="panel-body">
          <van-form ref="formRef" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field :model-value="parentLabel" label="上级分类" placeholder="选择上级分类" readonly is-link required
                class="parent-field" @click="parentVisible = true" />
              <van-field v-model="form.categoryType" label="类别标识" placeholder="大类区分标识(必填)" maxlength="64" required
                :rules="[{ required: true, message: '类别标识不能为空' }]" />
              <van-field v-model="form.nodeName" label="节点名称" placeholder="请输入节点名称" maxlength="64" required
                :rules="[{ required: true, message: '节点名称不能为空' }]" />
              <van-field v-model="form.nodeValue" label="节点值" placeholder="请输入节点值" maxlength="255" />
              <van-field label="显示排序" required :rules="[{ required: true, message: '显示排序不能为空' }]">
                <template #input>
                  <van-stepper v-model="form.orderNum" :min="0" :max="9999" integer input-width="52px"
                    button-size="28px" />
                </template>
              </van-field>
              <van-field label="状态">
                <template #input>
                  <van-radio-group v-model="form.status" direction="horizontal" class="status-group">
                    <van-radio v-for="dict in sys_normal_disable" :key="dict.value" :name="dict.value">{{ dict.label
                      }}</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field v-model="form.extData" label="扩展JSON" type="textarea" rows="3" autosize
                placeholder="JSON对象扩展用" class="ext-field" />
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="cancel">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">确定</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobileCategoryTree">
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import {
  listCategoryTree, getCategoryTree, delCategoryTree,
  addCategoryTree, updateCategoryTree, refreshCache
} from '@/api/system/categoryTree'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()
const { sys_normal_disable } = proxy.useDict('sys_normal_disable')

const loading = ref(true)
const refreshing = ref(false)
const saving = ref(false)
const open = ref(false)
const treeVisible = ref(false)
const parentVisible = ref(false)
const title = ref('')
const categoryName = ref('')
const isExpandAll = ref(true)
const collapsedIds = ref([])
const categoryTreeList = ref([])
const categoryTreeOptions = ref([])
const formRef = ref(null)
const form = ref({})

const queryParams = reactive({
  parentId: undefined,
  categoryType: undefined,
  nodeName: undefined,
  status: undefined
})

/** 展开树为带层级的平铺列表（可行内展示，避免横向滚动） */
function flatten(nodes, options = {}) {
  const { depth = 0, collapsed = [], match, excludeId } = options
  const list = []
  ;(nodes || []).forEach(node => {
    if (match && !match(node)) return
    if (excludeId != null && node.id === excludeId) return
    const hasChildren = !!(node.children && node.children.length)
    list.push({ ...node, _depth: depth, _hasChildren: hasChildren })
    if (hasChildren && collapsed.indexOf(node.id) === -1) {
      list.push(...flatten(node.children, { ...options, depth: depth + 1 }))
    }
  })
  return list
}

/** 参与过滤的节点（自身或后代命中关键字即显示） */
function buildMatcher(keyword) {
  const match = node => {
    if ((node.label || '').indexOf(keyword) !== -1) return true
    return (node.children || []).some(match)
  }
  return match
}

/** 层级缩进 */
function indent(depth) {
  return { paddingLeft: (16 + Math.min(depth || 0, 4) * 14) + 'px' }
}

function collectParentIds(nodes) {
  const ids = []
  ;(nodes || []).forEach(node => {
    if (node.children && node.children.length) {
      ids.push(node.id, ...collectParentIds(node.children))
    }
  })
  return ids
}

const flatNodes = computed(() => flatten(categoryTreeList.value, { collapsed: collapsedIds.value }))

const treeNodes = computed(() => (categoryTreeOptions.value[0] && categoryTreeOptions.value[0].children) || [])

const drawerNodes = computed(() => flatten(treeNodes.value, {
  collapsed: categoryName.value ? [] : collapsedIds.value,
  match: categoryName.value ? buildMatcher(categoryName.value) : undefined
}))

const parentNodes = computed(() => flatten(treeNodes.value, { excludeId: form.value.id }))

const allTreeNodes = computed(() => flatten(treeNodes.value))

const filterLabel = computed(() => {
  if (!queryParams.parentId) return '全部分类'
  const node = allTreeNodes.value.find(item => item.id === queryParams.parentId)
  return node ? node.label : '已选分类'
})

const parentLabel = computed(() => {
  if (!form.value.parentId) return '顶级分类'
  const node = parentNodes.value.find(item => item.id === form.value.parentId)
  return node ? node.label : '未知上级节点'
})

/** 查询列表 */
function getList() {
  loading.value = true
  listCategoryTree(queryParams).then(res => {
    categoryTreeList.value = proxy.handleTree(res.data || [], 'id')
    if (!isExpandAll.value) {
      collapsedIds.value = collectParentIds(categoryTreeList.value)
    }
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 查询下拉树结构 */
function getTreeselect() {
  listCategoryTree({ categoryType: queryParams.categoryType }).then(res => {
    categoryTreeOptions.value = [
      { id: 0, label: '顶级分类', children: proxy.handleTree(res.data || [], 'id') }
    ]
  }).catch(() => {})
}

/** 搜索按钮操作 */
function handleQuery() {
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  queryParams.categoryType = undefined
  queryParams.nodeName = undefined
  handleQuery()
}

/** 打开分类树抽屉 */
function openTree() {
  treeVisible.value = true
}

/** 节点单击事件 */
function handleNodeClick(data) {
  if (data.id === 0) {
    queryParams.parentId = undefined
  } else {
    queryParams.parentId = data.id
  }
  treeVisible.value = false
  getList()
}

function isCollapsed(id) {
  return collapsedIds.value.indexOf(id) > -1
}

/** 单个节点展开/折叠 */
function toggleNode(id) {
  const index = collapsedIds.value.indexOf(id)
  if (index > -1) {
    collapsedIds.value.splice(index, 1)
  } else {
    collapsedIds.value.push(id)
  }
  isExpandAll.value = collapsedIds.value.length === 0
}

/** 展开/折叠操作 */
function toggleExpandAll() {
  isExpandAll.value = !isExpandAll.value
  collapsedIds.value = isExpandAll.value ? [] : collectParentIds(categoryTreeList.value)
}

function onRefresh() {
  refreshing.value = true
  getList()
}

/** 表单重置 */
function reset() {
  form.value = {
    id: undefined,
    parentId: 0,
    categoryType: queryParams.categoryType || undefined,
    nodeName: undefined,
    nodeValue: undefined,
    orderNum: 0,
    status: '0',
    extData: undefined
  }
  formRef.value && formRef.value.resetValidation()
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 关闭表单弹层后刷新背后数据 */
function onFormClosed() {
  saving.value = false
  getList()
  getTreeselect()
}

/** 新增按钮操作 */
function handleAdd(row) {
  reset()
  getTreeselect()
  if (row != null && row.id) {
    form.value.parentId = row.id
    form.value.categoryType = row.type
  } else {
    form.value.parentId = 0
  }
  title.value = '添加树形类别'
  open.value = true
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  getTreeselect()
  getCategoryTree(row.id).then(res => {
    form.value = { ...res.data, orderNum: Number(res.data.orderNum) || 0 }
    title.value = '修改树形类别'
    open.value = true
  }).catch(() => {
    showToast('类别数据加载失败')
  })
}

/** 选择上级分类 */
function selectParent(id) {
  form.value.parentId = id
  parentVisible.value = false
}

/** 提交按钮 */
function submitForm() {
  if (form.value.parentId === undefined || form.value.parentId === null) {
    showToast('上级类别不能为空')
    return
  }
  formRef.value.validate().then(() => {
    saving.value = true
    const data = { ...form.value, orderNum: Number(form.value.orderNum) || 0 }
    const request = data.id != undefined ? updateCategoryTree(data) : addCategoryTree(data)
    request.then(() => {
      showSuccessToast(data.id != undefined ? '修改成功' : '新增成功')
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
    message: '是否确认删除节点「' + row.label + '」？'
  }).then(() => {
    return delCategoryTree(row.id)
  }).then(() => {
    showSuccessToast('删除成功')
    getList()
    getTreeselect()
  }).catch(() => {})
}

/** 刷新缓存按钮操作 */
function handleRefreshCache() {
  refreshCache().then(() => {
    showSuccessToast('刷新成功')
    getList()
    getTreeselect()
  }).catch(() => {})
}

onMounted(() => {
  getTreeselect()
  getList()
})
</script>

<style lang="scss" scoped>
.category-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.header-tree-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 44px;
  min-height: 44px;
  color: #fff;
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
    gap: 10px;
    margin-top: 6px;

    .search-btn {
      flex: 1;
      min-width: 0;
      min-height: 44px;
      margin: 0;
    }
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
    gap: 4px;
    max-width: 60%;
    min-height: 44px;
    padding: 0 14px;
    border-radius: 18px;
    background: #fff;
    color: #64748B;
    font-size: 13px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

.node-list {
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

.node-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  &.node-child {
    border-left: 3px solid #BFDBFE;
  }

  .node-head {
    display: flex;
    align-items: center;
    gap: 6px;
    min-width: 0;

    .node-caret {
      flex-shrink: 0;
      min-width: 44px;
      min-height: 44px;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      color: #64748B;
      font-size: 16px;
    }

    .node-name {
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

  .node-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #64748B;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
      max-width: 100%;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .node-foot {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    gap: 8px;
    margin-top: 10px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;

    .foot-btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 4px;
      min-width: 64px;
      min-height: 44px;
      padding: 0 10px;
      border-radius: 10px;
      background: #EFF6FF;
      color: #3B82F6;
      font-size: 13px;

      &.danger {
        background: #FEF2F2;
        color: #EF4444;
      }
    }
  }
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
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px calc(10px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.96);
  border-top: 1px solid #F1F5F9;

  .add-btn {
    flex: 1;
    min-height: 44px;
    font-size: 15px;
  }

  .icon-btn {
    width: 44px;
    min-height: 44px;
    color: #3B82F6;
    border-color: #BFDBFE;
    background: #EFF6FF;
  }
}

/* 弹层通用 */
.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  height: 52px;
  padding: 0 16px;
  background: #fff;
  flex-shrink: 0;

  h3 {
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

  .van-icon {
    min-width: 44px;
    min-height: 44px;
    display: flex;
    align-items: center;
    justify-content: flex-end;
    color: #64748B;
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

/* 分类树抽屉 */
.tree-drawer {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #fff;

  .drawer-search {
    flex-shrink: 0;
    padding: 0 8px;
  }

  .drawer-body {
    flex: 1;
    min-width: 0;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 0 8px 12px;
  }
}

.tree-row {
  display: flex;
  align-items: center;
  gap: 4px;
  min-width: 0;
  min-height: 44px;
  padding-left: 12px;
  padding-right: 8px;
  border-radius: 10px;
  color: #334155;
  font-size: 14px;

  &.root {
    font-weight: 600;
    color: #0F172A;
  }

  &.active {
    background: #EFF6FF;
    color: #3B82F6;
    font-weight: 600;
  }

  .node-caret {
    flex-shrink: 0;
    width: 44px;
    min-height: 44px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    color: #64748B;
    font-size: 16px;
  }

  .tree-label {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

/* 上级分类选择 */
.picker-panel {
  display: flex;
  flex-direction: column;
  height: 100%;

  .picker-body {
    flex: 1;
    min-width: 0;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 8px 8px 12px;
  }
}

.pick-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  min-width: 0;
  min-height: 44px;
  padding-left: 12px;
  padding-right: 12px;
  border-radius: 10px;
  color: #334155;
  font-size: 14px;

  &.root {
    font-weight: 600;
    color: #0F172A;
  }

  &.active {
    background: #EFF6FF;
    color: #3B82F6;
    font-weight: 600;
  }

  .pick-label {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .pick-check {
    flex-shrink: 0;
    color: #3B82F6;
  }
}

/* 表单弹层 */
.form-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .panel-body {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 12px 0;

    :deep(.van-field__label) {
      width: 76px;
    }

    :deep(.van-field__body) {
      min-width: 0;
    }

    .status-group {
      display: flex;
      flex-wrap: wrap;
      gap: 12px;

      :deep(.van-radio) {
        min-height: 44px;
      }
    }

    .ext-field {
      padding-bottom: 20px;
    }
  }
}
</style>
