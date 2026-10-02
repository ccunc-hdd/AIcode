<template>
  <div class="menu-page">
    <mobile-page-header title="菜单管理" />

    <div class="page-body">
      <!-- 查询条件 -->
      <div class="search-box">
        <van-field v-model="queryParams.menuName" placeholder="请输入菜单名称" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <div class="search-actions">
          <van-button round plain size="small" class="search-btn" @click="resetQuery">重置</van-button>
          <van-button round type="primary" size="small" class="search-btn" @click="handleQuery">查询</van-button>
        </div>
      </div>

      <!-- 菜单状态筛选 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: queryParams.status === undefined }" @click="setStatus(undefined)">全部</span>
        <span v-for="dict in sys_normal_disable" :key="dict.value" class="chip"
          :class="{ active: queryParams.status === dict.value }" @click="setStatus(dict.value)">{{ dict.label }}</span>
      </div>

      <!-- 菜单树入口 / 展开折叠 -->
      <div class="tool-row">
        <span class="tree-entry" @click="openTreeDrawer">
          <van-icon name="cluster-o" /> 菜单树
        </span>
        <span v-if="treeFilterLabel" class="tree-filter" @click="clearTreeFilter">
          {{ treeFilterLabel }}
          <van-icon name="cross" />
        </span>
        <span class="tree-entry plain" @click="toggleExpandAll">
          <van-icon :name="isExpandAll ? 'shrink' : 'expand'" /> {{ isExpandAll ? '折叠全部' : '展开全部' }}
        </span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="menu-list">
          <div v-for="row in displayRows" :key="row.id" class="menu-card"
            :class="{ selected: isSelected(row) }" @click="handleCardClick(row)">
            <div class="menu-head">
              <span class="menu-indent" :style="{ width: row._depth * 12 + 'px' }"></span>
              <van-icon v-if="row._hasChildren" class="menu-caret"
                :name="isCollapsed(row.id) ? 'arrow' : 'arrow-down'" @click.stop="toggleNode(row.id)" />
              <span v-else class="menu-caret"></span>
              <span class="menu-name">{{ row.menuName }}</span>
              <van-tag plain :type="menuTypeTagType(row.menuType)">{{ menuTypeLabel(row.menuType) }}</van-tag>
            </div>
            <div class="menu-meta">
              <span class="meta-item"><van-icon name="sort" /> 排序 {{ row.orderNum ?? 0 }}</span>
              <van-tag plain :type="row.status === '0' ? 'success' : 'danger'">{{ statusLabel(row.status) }}</van-tag>
              <van-tag plain :type="row.isMobile === '0' ? 'primary' : 'default'">
                手机端{{ row.isMobile === '0' ? '是' : '否' }}
              </van-tag>
            </div>
            <div class="menu-foot">
              <span class="foot-value">{{ row.perms || '未设置权限字符' }}</span>
              <span v-hasPermi="['system:menu:add']" class="foot-add" @click.stop="handleAdd(row)">
                <van-icon name="plus" /> 增加
              </span>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && displayRows.length === 0" description="暂无菜单数据" />
          <div v-if="!loading && displayRows.length > 0" class="list-end">共 {{ displayRows.length }} 个菜单</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 底部操作条 -->
    <div class="action-bar">
      <van-button v-hasPermi="['system:menu:add']" type="primary" round icon="plus" class="add-btn"
        @click="handleAdd()">添加菜单</van-button>
      <van-button v-hasPermi="['system:menu:edit']" round icon="edit" class="icon-btn"
        :class="{ disabled: !selectedRow }" @click="handleUpdate(selectedRow)" />
      <van-button v-hasPermi="['system:menu:remove']" round icon="delete-o" class="icon-btn danger"
        :class="{ disabled: !selectedRow }" @click="handleDelete(selectedRow)" />
    </div>

    <!-- 新增 / 修改菜单 -->
    <van-popup v-model:show="open" position="bottom" round :style="{ height: '90%' }" @closed="getList">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="startDragHandle"
          @touchend.passive="(e) => endDragHandle(e, closeForm)">
          <h3>{{ title }}</h3>
          <van-icon name="cross" size="18" @click="closeForm" />
        </div>

        <div class="panel-body">
          <van-form ref="menuFormRef" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field :model-value="parentFieldText" label="上级菜单" placeholder="选择上级菜单" readonly is-link required
                :rules="[{ required: true, message: '上级菜单不能为空' }]" @click="parentVisible = true" />
              <van-field label="菜单类型" required>
                <template #input>
                  <van-radio-group v-model="form.menuType" direction="horizontal" class="radio-group">
                    <van-radio name="M">目录</van-radio>
                    <van-radio name="C">菜单</van-radio>
                    <van-radio name="F">按钮</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field v-if="form.menuType !== 'F'" label="菜单图标" placeholder="点击选择图标" readonly is-link
                @click="openIconPicker">
                <template #input>
                  <div class="icon-value">
                    <svg-icon v-if="form.icon" :icon-class="form.icon" class="icon-preview" />
                    <span class="icon-text" :class="{ placeholder: !form.icon }">
                      {{ form.icon || '点击选择图标' }}
                    </span>
                  </div>
                </template>
              </van-field>
              <van-field :model-value="orderNumText" label="显示排序" required
                :rules="[{ required: true, message: '显示排序不能为空' }]">
                <template #input>
                  <van-stepper v-model="form.orderNum" :min="0" :max="9999" integer input-width="52px"
                    button-size="28px" />
                </template>
              </van-field>
              <van-field v-model="form.menuName" label="菜单名称" placeholder="请输入菜单名称" maxlength="50" required
                :rules="[{ required: true, message: '菜单名称不能为空' }]" />
              <van-field v-if="form.menuType === 'C'" v-model="form.routeName" label="路由名称"
                placeholder="请输入路由名称" maxlength="50" />
              <van-field v-if="form.menuType !== 'F'" label="是否外链">
                <template #input>
                  <van-radio-group v-model="form.isFrame" direction="horizontal" class="radio-group">
                    <van-radio name="0">是</van-radio>
                    <van-radio name="1">否</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field v-if="form.menuType !== 'F'" v-model="form.path" label="路由地址" placeholder="请输入路由地址"
                maxlength="200" required :rules="[{ required: true, message: '路由地址不能为空' }]" />
              <van-field v-if="form.menuType === 'C'" v-model="form.component" label="组件路径"
                placeholder="请输入组件路径" maxlength="255" />
              <van-field v-if="form.menuType !== 'M'" v-model="form.perms" label="权限字符" placeholder="请输入权限标识"
                maxlength="100" />
              <van-field v-if="form.menuType === 'C'" v-model="form.query" label="路由参数" placeholder="请输入路由参数"
                maxlength="255" />
              <van-field v-if="form.menuType === 'C'" label="是否缓存">
                <template #input>
                  <van-radio-group v-model="form.isCache" direction="horizontal" class="radio-group">
                    <van-radio name="0">缓存</van-radio>
                    <van-radio name="1">不缓存</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field v-if="form.menuType !== 'F'" label="显示状态">
                <template #input>
                  <van-radio-group v-model="form.visible" direction="horizontal" class="radio-group">
                    <van-radio v-for="dict in sys_show_hide" :key="dict.value" :name="dict.value">{{ dict.label
                      }}</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field label="菜单状态">
                <template #input>
                  <van-radio-group v-model="form.status" direction="horizontal" class="radio-group">
                    <van-radio v-for="dict in sys_normal_disable" :key="dict.value" :name="dict.value">{{ dict.label
                      }}</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field v-if="form.menuType !== 'F'" label="手机端">
                <template #input>
                  <van-radio-group v-model="form.isMobile" direction="horizontal" class="radio-group">
                    <van-radio name="0">是</van-radio>
                    <van-radio name="1">否</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field :model-value="displayRangeText" label="显示范围" placeholder="请选择显示范围" readonly is-link
                @click="openDisplayRange" />
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeForm">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 上级菜单选择 -->
    <van-popup v-model:show="parentVisible" position="bottom" round :style="{ height: '70%' }">
      <div class="picker-panel">
        <div class="panel-header" @touchstart.passive="startDragHandle"
          @touchend.passive="(e) => endDragHandle(e, closeParentPicker)">
          <h3>选择上级菜单</h3>
          <van-icon name="cross" size="18" @click="closeParentPicker" />
        </div>
        <div class="picker-body">
          <div class="pick-row root" :class="{ active: form.parentId === 0 }" @click="selectParent(0)">
            <span class="pick-label">主类目</span>
            <van-icon v-if="form.parentId === 0" name="success" class="pick-check" />
          </div>
          <div v-for="node in parentNodes" :key="node.id" class="pick-row"
            :class="{ active: form.parentId === node.id }" @click="selectParent(node.id)">
            <span class="pick-indent" :style="{ width: node._depth * 14 + 'px' }"></span>
            <span class="pick-label">{{ node.menuName }}</span>
            <van-icon v-if="form.parentId === node.id" name="success" class="pick-check" />
          </div>
          <van-empty v-if="parentNodes.length === 0" description="暂无可选上级菜单" />
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeParentPicker">取消</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 菜单图标选择 -->
    <van-popup v-model:show="iconVisible" position="bottom" round :style="{ height: '78%' }">
      <div class="picker-panel">
        <div class="panel-header" @touchstart.passive="startDragHandle"
          @touchend.passive="(e) => endDragHandle(e, closeIconPicker)">
          <h3>选择菜单图标</h3>
          <van-icon name="cross" size="18" @click="closeIconPicker" />
        </div>
        <div class="icon-search">
          <van-search v-model="iconKeyword" placeholder="请输入图标名称" shape="round" background="#fff" />
          <div class="filter-chips icon-tabs">
            <span class="chip" :class="{ active: iconTab === 'local' }" @click="iconTab = 'local'">本地图标</span>
            <span class="chip" :class="{ active: iconTab === 'fontawesome' }"
              @click="iconTab = 'fontawesome'">Font Awesome</span>
          </div>
        </div>
        <div class="picker-body icon-body">
          <div class="icon-grid">
            <div v-for="item in iconList" :key="item" class="icon-cell" :class="{ active: form.icon === item }"
              @click="selectIcon(item)">
              <svg-icon :icon-class="item" class="icon-cell-svg" />
              <span class="icon-cell-name">{{ shortIconName(item) }}</span>
            </div>
          </div>
          <van-empty v-if="iconList.length === 0" description="暂无匹配图标" />
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeIconPicker">取消</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 显示范围选择 -->
    <van-popup v-model:show="displayRangeVisible" position="bottom" round>
      <div class="picker-panel">
        <div class="panel-header" @touchstart.passive="startDragHandle"
          @touchend.passive="(e) => endDragHandle(e, closeDisplayRange)">
          <h3>选择显示范围</h3>
          <van-icon name="cross" size="18" @click="closeDisplayRange" />
        </div>
        <div class="picker-body range-body">
          <van-checkbox-group v-model="displayRangeDraft" class="range-group">
            <van-checkbox v-for="dict in sys_menu_display_range" :key="dict.value" :name="dict.value" shape="square"
              class="range-item">{{ dict.label }}</van-checkbox>
          </van-checkbox-group>
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeDisplayRange">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="confirmDisplayRange">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 菜单树抽屉 -->
    <van-popup v-model:show="treeVisible" position="left" :style="{ width: '78%' }" @closed="getList">
      <div class="tree-panel">
        <div class="panel-header">
          <h3>菜单树</h3>
          <van-icon name="cross" size="18" @click="treeVisible = false" />
        </div>
        <van-search v-model="treeKeyword" placeholder="搜索菜单名称" shape="round" background="#fff" />
        <div class="tree-body">
          <div class="tree-item" :class="{ active: treeFilterId === null }" @click="selectTree(null)">
            <span class="tree-caret"></span>
            <span class="tree-label">全部菜单</span>
          </div>
          <div v-for="node in drawerRows" :key="node.id" class="tree-item"
            :class="{ active: treeFilterId === node.id }" @click="selectTree(node)">
            <span class="tree-indent" :style="{ width: node._depth * 14 + 'px' }"></span>
            <van-icon v-if="node._hasChildren" class="tree-caret"
              :name="isCollapsed(node.id) ? 'arrow' : 'arrow-down'" @click.stop="toggleNode(node.id)" />
            <span v-else class="tree-caret"></span>
            <span class="tree-label">{{ node.menuName }}</span>
          </div>
          <van-empty v-if="drawerRows.length === 0" description="暂无菜单" />
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="treeVisible = false">取消</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobileMenu">
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { addMenu, delMenu, getMenu, listMenu, updateMenu } from '@/api/system/menu'
import icons from '@/components/IconSelect/requireIcons'
import faIcons from '@/components/IconSelect/faIcons'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()
const { sys_show_hide, sys_normal_disable, sys_menu_display_range } = proxy.useDict('sys_show_hide', 'sys_normal_disable', 'sys_menu_display_range')

const loading = ref(true)
const refreshing = ref(false)
const menuList = ref([])
const selectedRow = ref(null)

const queryParams = reactive({
  menuName: undefined,
  status: undefined
})

// 展开 / 折叠
const collapsedIds = ref([])
const isExpandAll = ref(false)

// 菜单树抽屉
const treeVisible = ref(false)
const treeKeyword = ref('')
const treeFilterId = ref(null)

// 新增 / 修改表单
const open = ref(false)
const saving = ref(false)
const title = ref('')
const menuFormRef = ref(null)
const form = ref({})
const menuOptions = ref([])

// 上级菜单 / 图标 / 显示范围
const parentVisible = ref(false)
const iconVisible = ref(false)
const iconTab = ref('local')
const iconKeyword = ref('')
const displayRangeVisible = ref(false)
const displayRangeDraft = ref([])

/** 展开树为带层级的平铺列表（可行内展示，避免横向滚动） */
function flatten(nodes, options = {}) {
  const { depth = 0, collapsed = [], match } = options
  const list = []
  ;(nodes || []).forEach(node => {
    if (match && !match(node)) return
    const hasChildren = !!(node.children && node.children.length)
    list.push({ ...node, _depth: depth, _hasChildren: hasChildren })
    if (hasChildren && collapsed.indexOf(node.id) === -1) {
      list.push(...flatten(node.children, { ...options, depth: depth + 1 }))
    }
  })
  return list
}

/** 记录含子节点的菜单 id，用于折叠全部 */
function collectParentIds(nodes) {
  const ids = []
  ;(nodes || []).forEach(node => {
    if (node.children && node.children.length) {
      ids.push(node.id, ...collectParentIds(node.children))
    }
  })
  return ids
}

/** 按关键字过滤：自身或后代命中即保留 */
function buildMatcher(keyword) {
  const match = node => {
    if ((node.menuName || '').indexOf(keyword) !== -1) return true
    return (node.children || []).some(match)
  }
  return match
}

/** 依据折叠状态剔除被折叠节点的后代行 */
function applyCollapse(rows) {
  const result = []
  const collapsedDepths = []
  rows.forEach(row => {
    while (collapsedDepths.length && collapsedDepths[collapsedDepths.length - 1] >= row._depth) {
      collapsedDepths.pop()
    }
    if (collapsedDepths.length) return
    result.push(row)
    if (row._hasChildren && collapsedIds.value.indexOf(row.id) > -1) {
      collapsedDepths.push(row._depth)
    }
  })
  return result
}

const allRows = computed(() => flatten(menuList.value))

/** 列表展示行：菜单树筛选后按折叠状态输出 */
const displayRows = computed(() => {
  const rows = allRows.value
  const filterId = treeFilterId.value
  if (filterId !== null) {
    const startIndex = rows.findIndex(row => row.id === filterId)
    if (startIndex > -1) {
      const baseDepth = rows[startIndex]._depth
      const subRows = [rows[startIndex]]
      for (let i = startIndex + 1; i < rows.length; i++) {
        if (rows[i]._depth <= baseDepth) break
        subRows.push(rows[i])
      }
      return applyCollapse(subRows)
    }
  }
  return applyCollapse(rows)
})

const treeNameMap = computed(() => {
  const map = {}
  allRows.value.forEach(row => {
    map[row.id] = row.menuName
  })
  return map
})

const treeFilterLabel = computed(() => (treeFilterId.value === null ? '' : (treeNameMap.value[treeFilterId.value] || '')))

/** 树抽屉行 */
const drawerRows = computed(() => {
  const keyword = treeKeyword.value.trim()
  return flatten(menuList.value, {
    collapsed: keyword ? [] : collapsedIds.value,
    match: keyword ? buildMatcher(keyword) : undefined
  })
})

/** 上级菜单可选节点 */
const parentNodes = computed(() => flatten((menuOptions.value[0] && menuOptions.value[0].children) || []))

const parentNameMap = computed(() => {
  const map = {}
  parentNodes.value.forEach(node => {
    map[node.id] = node.menuName
  })
  return map
})

const parentFieldText = computed(() => {
  const parentId = form.value.parentId
  if (parentId === undefined || parentId === null || parentId === '') return ''
  if (parentId === 0) return '主类目'
  return parentNameMap.value[parentId] || treeNameMap.value[parentId] || String(parentId)
})

const orderNumText = computed(() => {
  const value = form.value.orderNum
  return value === undefined || value === null || value === '' ? '' : String(value)
})

const displayRangeText = computed(() => {
  const values = form.value.displayRangeArr || []
  return values.map(value => {
    const dict = sys_menu_display_range.value.find(item => item.value === value)
    return dict ? dict.label : value
  }).join('、')
})

/** 图标列表：按名称关键字过滤当前分类 */
const iconList = computed(() => {
  const source = iconTab.value === 'local' ? icons : faIcons
  const keyword = iconKeyword.value.trim()
  return keyword ? source.filter(item => item.indexOf(keyword) !== -1) : source
})

/** 查询菜单列表 */
function getList() {
  loading.value = true
  listMenu({ ...queryParams }).then(res => {
    menuList.value = proxy.handleTree(res.data || [], 'id')
    if (!isExpandAll.value) {
      collapsedIds.value = collectParentIds(menuList.value)
    }
    if (selectedRow.value && !findNode(menuList.value, selectedRow.value.id)) {
      selectedRow.value = null
    }
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 查询菜单下拉树结构 */
function getTreeselect() {
  menuOptions.value = []
  return listMenu().then(res => {
    menuOptions.value = [{ id: 0, menuName: '主类目', children: proxy.handleTree(res.data || [], 'id') }]
  })
}

function findNode(nodes, id) {
  for (const node of nodes || []) {
    if (node.id === id) return node
    const matched = findNode(node.children, id)
    if (matched) return matched
  }
  return null
}

/** 搜索按钮操作 */
function handleQuery() {
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  queryParams.menuName = undefined
  queryParams.status = undefined
  getList()
}

/** 状态筛选 */
function setStatus(status) {
  queryParams.status = status
  getList()
}

function onRefresh() {
  refreshing.value = true
  getList()
}

function isCollapsed(id) {
  return collapsedIds.value.indexOf(id) > -1
}

/** 单个菜单展开 / 折叠 */
function toggleNode(id) {
  const index = collapsedIds.value.indexOf(id)
  if (index > -1) {
    collapsedIds.value.splice(index, 1)
  } else {
    collapsedIds.value.push(id)
  }
  isExpandAll.value = collapsedIds.value.length === 0
}

/** 展开 / 折叠全部 */
function toggleExpandAll() {
  isExpandAll.value = !isExpandAll.value
  collapsedIds.value = isExpandAll.value ? [] : collectParentIds(menuList.value)
}

function openTreeDrawer() {
  treeKeyword.value = ''
  treeVisible.value = true
}

/** 选中树节点：关闭抽屉并按菜单层级过滤 */
function selectTree(node) {
  treeFilterId.value = node ? node.id : null
  isExpandAll.value = true
  collapsedIds.value = []
  treeVisible.value = false
}

function clearTreeFilter() {
  treeFilterId.value = null
}

function isSelected(row) {
  return !!selectedRow.value && selectedRow.value.id === row.id
}

/** 卡片点击：单选 / 取消选中 */
function handleCardClick(row) {
  if (isSelected(row)) {
    selectedRow.value = null
    return
  }
  selectedRow.value = row
}

function statusLabel(value) {
  const dict = sys_normal_disable.value.find(item => item.value === value)
  return dict ? dict.label : '未知'
}

const menuTypeMap = { M: '目录', C: '菜单', F: '按钮' }

function menuTypeLabel(value) {
  return menuTypeMap[value] || '未知'
}

function menuTypeTagType(value) {
  if (value === 'M') return 'primary'
  if (value === 'C') return 'success'
  return 'warning'
}

/** 表单重置 */
function reset() {
  form.value = {
    id: undefined,
    parentId: 0,
    menuName: undefined,
    icon: undefined,
    menuType: 'M',
    orderNum: undefined,
    isFrame: '1',
    isCache: '0',
    visible: '0',
    status: '0',
    isMobile: '0',
    displayRange: '0',
    displayRangeArr: ['0']
  }
  menuFormRef.value && menuFormRef.value.resetValidation()
}

/** 新增按钮操作 */
function handleAdd(row) {
  reset()
  getTreeselect().then(() => {
    form.value.parentId = row != null && row.id ? row.id : 0
    title.value = '添加菜单'
    open.value = true
  }).catch(() => {
    showToast('上级菜单数据加载失败')
  })
}

/** 修改按钮操作 */
function handleUpdate(row) {
  if (!row) {
    showToast('请先选择要修改的菜单')
    return
  }
  reset()
  Promise.all([getTreeselect(), getMenu(row.id)]).then(([, res]) => {
    form.value = { ...res.data }
    if (form.value.isMobile == null) {
      form.value.isMobile = '0'
    }
    form.value.displayRangeArr = form.value.displayRange ? form.value.displayRange.split(',') : []
    title.value = '修改菜单'
    open.value = true
  }).catch(() => {
    showToast('菜单数据加载失败')
  })
}

/** 关闭表单弹层 */
function closeForm() {
  open.value = false
}

/** 提交按钮 */
function submitForm() {
  menuFormRef.value.validate().then(() => {
    if (form.value.displayRangeArr) {
      form.value.displayRange = form.value.displayRangeArr.join(',')
    } else {
      form.value.displayRange = ''
    }
    saving.value = true
    const isUpdate = form.value.id != undefined
    const request = isUpdate ? updateMenu(form.value) : addMenu(form.value)
    request.then(() => {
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
  if (!row) {
    showToast('请先选择要删除的菜单')
    return
  }
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除名称为"' + row.menuName + '"的数据项?'
  }).then(() => {
    return delMenu(row.id)
  }).then(() => {
    showSuccessToast('删除成功')
    selectedRow.value = null
    getList()
  }).catch(() => {})
}

/** 上级菜单选择 */
function closeParentPicker() {
  parentVisible.value = false
}

function selectParent(parentId) {
  form.value.parentId = parentId
  parentVisible.value = false
}

/** 图标选择 */
function openIconPicker() {
  iconKeyword.value = ''
  iconTab.value = 'local'
  iconVisible.value = true
}

function closeIconPicker() {
  iconVisible.value = false
}

function selectIcon(name) {
  form.value.icon = name
  iconVisible.value = false
}

function shortIconName(name) {
  return name.replace('fas ', '').replace('fab ', '').replace('far ', '')
}

/** 显示范围选择 */
function openDisplayRange() {
  displayRangeDraft.value = [...(form.value.displayRangeArr || [])]
  displayRangeVisible.value = true
}

function closeDisplayRange() {
  displayRangeVisible.value = false
}

function confirmDisplayRange() {
  form.value.displayRangeArr = [...displayRangeDraft.value]
  displayRangeVisible.value = false
}

/** 弹层顶部下拉手势关闭 */
const dragStartY = ref(0)

function startDragHandle(event) {
  dragStartY.value = event.touches[0].clientY
}

function endDragHandle(event, close) {
  if (event.changedTouches[0].clientY - dragStartY.value > 60) {
    close()
  }
}

onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.menu-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.page-body {
  padding: 12px;
  min-width: 0;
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
  }

  .search-btn {
    flex: 1;
    min-width: 0;
    min-height: 44px;
    margin: 0;
  }
}

.filter-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 4px 0 12px;

  .chip {
    flex-shrink: 0;
    display: inline-flex;
    align-items: center;
    min-height: 44px;
    padding: 0 14px;
    border-radius: 22px;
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

.tool-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 8px;

  .tree-entry {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    min-height: 44px;
    padding: 0 14px;
    border-radius: 22px;
    background: #EFF6FF;
    color: #3B82F6;
    font-size: 13px;
    font-weight: 600;

    &.plain {
      background: #fff;
      color: #64748B;
      font-weight: 400;
    }
  }

  .tree-filter {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    min-height: 44px;
    max-width: 60%;
    padding: 0 12px;
    border-radius: 22px;
    background: #fff;
    color: #64748B;
    font-size: 12px;
    overflow: hidden;

    :deep(.van-icon) {
      flex-shrink: 0;
    }
  }
}

.menu-list {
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

.menu-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  border: 1px solid transparent;
  transition: border-color 0.2s;
  min-width: 0;

  &.selected {
    border-color: #3B82F6;
    background: #F8FBFF;
  }

  .menu-head {
    display: flex;
    align-items: center;
    gap: 4px;
    min-height: 44px;

    .menu-indent {
      flex-shrink: 0;
    }

    .menu-caret {
      display: flex;
      align-items: center;
      width: 30px;
      min-height: 44px;
      flex-shrink: 0;
      font-size: 16px;
      color: #64748B;
    }

    .menu-name {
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

  .menu-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 12px;
    margin-top: 4px;
    font-size: 12px;
    color: #64748B;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
    }
  }

  .menu-foot {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-top: 8px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;
    font-size: 12px;
    color: #94A3B8;

    .foot-value {
      flex: 1;
      min-width: 0;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
      color: #475569;
    }

    .foot-add {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      flex-shrink: 0;
      min-height: 44px;
      padding: 0 8px;
      color: #3B82F6;
      font-weight: 600;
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

    &.danger {
      color: #EF4444;
      border-color: #FECACA;
      background: #FEF2F2;
    }

    &.disabled {
      opacity: 0.45;
    }
  }
}

/* 弹层通用 */
.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 52px;
  padding: 0 16px;
  background: #fff;
  flex-shrink: 0;

  h3 {
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
  }

  .van-icon {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    min-width: 44px;
    min-height: 44px;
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

/* 表单弹层 */
.form-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 0;
  min-width: 0;

  :deep(.van-field__label) {
    width: 76px;
    font-size: 13px;
  }

  :deep(.van-field__value) {
    min-width: 0;
  }

  :deep(.van-field__control) {
    font-size: 14px;
  }

  :deep(.van-field__error-message) {
    font-size: 12px;
  }

  .radio-group {
    display: flex;
    flex-wrap: wrap;
    gap: 16px;
  }

  .icon-value {
    display: flex;
    align-items: center;
    gap: 6px;
    min-height: 24px;
    min-width: 0;

    .icon-preview {
      flex-shrink: 0;
      font-size: 16px;
      color: #3B82F6;
    }

    .icon-text {
      flex: 1;
      min-width: 0;
      font-size: 14px;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;

      &.placeholder {
        color: #C8C9CC;
      }
    }
  }
}

/* 选择弹层 */
.picker-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.picker-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 10px 12px;
  min-width: 0;

  .pick-row {
    display: flex;
    align-items: center;
    gap: 4px;
    min-height: 44px;
    padding: 0 12px;
    margin-bottom: 8px;
    background: #fff;
    border-radius: 12px;
    font-size: 13px;
    color: #0F172A;

    &.active {
      background: #EFF6FF;
      color: #3B82F6;
      font-weight: 600;
    }

    .pick-indent {
      flex-shrink: 0;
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
      font-size: 16px;
    }
  }
}

/* 图标选择 */
.icon-search {
  display: flex;
  flex-direction: column;
  background: #fff;
  flex-shrink: 0;

  .icon-tabs {
    padding: 0 12px 12px;
    margin: 0;
  }
}

.icon-body {
  padding: 12px;
  background: #fff;
}

.icon-grid {
  display: flex;
  flex-wrap: wrap;

  .icon-cell {
    box-sizing: border-box;
    width: 33.333%;
    min-height: 76px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 4px;
    padding: 8px 4px;
    border: 1px solid transparent;
    border-radius: 12px;

    &.active {
      border-color: #3B82F6;
      background: #EFF6FF;
    }

    .icon-cell-svg {
      font-size: 20px;
      color: #3B82F6;
    }

    .icon-cell-name {
      max-width: 100%;
      font-size: 12px;
      color: #64748B;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }
}

/* 显示范围 */
.range-body {
  background: #fff;
}

.range-group {
  display: flex;
  flex-direction: column;

  .range-item {
    min-height: 44px;
    align-items: center;

    :deep(.van-checkbox__label) {
      font-size: 14px;
      color: #0F172A;
    }
  }
}

/* 菜单树抽屉 */
.tree-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .tree-body {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 10px 12px;
    min-width: 0;

    .tree-item {
      display: flex;
      align-items: center;
      gap: 4px;
      min-height: 44px;
      padding: 0 12px;
      margin-bottom: 8px;
      background: #fff;
      border-radius: 12px;
      font-size: 13px;
      color: #0F172A;

      &.active {
        background: #EFF6FF;
        color: #3B82F6;
        font-weight: 600;
      }

      .tree-indent {
        flex-shrink: 0;
      }

      .tree-caret {
        display: flex;
        align-items: center;
        width: 26px;
        min-height: 44px;
        flex-shrink: 0;
        font-size: 14px;
        color: #94A3B8;
      }

      .tree-label {
        flex: 1;
        min-width: 0;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }
  }
}
</style>
