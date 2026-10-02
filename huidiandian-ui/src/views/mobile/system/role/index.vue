<template>
  <div class="role-page">
    <mobile-page-header title="角色管理">
      <template #right>
        <van-icon v-hasPermi="['system:role:export']" name="down" size="18" @click="handleExport" />
      </template>
    </mobile-page-header>

    <div class="page-body">
      <div class="search-box">
        <van-field v-model="queryParams.roleName" placeholder="请输入角色名称" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <van-field v-model="queryParams.roleKey" placeholder="请输入权限字符" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <div class="search-actions">
          <van-button type="primary" round size="small" class="search-btn" @click="handleQuery">查询</van-button>
          <van-button round size="small" class="search-btn" @click="resetQuery">重置</van-button>
        </div>
      </div>

      <!-- 状态筛选 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: queryParams.status === undefined }"
          @click="setStatus(undefined)">全部</span>
        <span v-for="dict in sys_normal_disable" :key="dict.value" class="chip"
          :class="{ active: queryParams.status === dict.value }" @click="setStatus(dict.value)">{{ dict.label }}</span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="role-list">
          <div v-for="role in roleList" :key="role.id" class="role-card">
            <div class="role-head">
              <span class="role-name">{{ role.roleName }}</span>
              <van-tag plain :type="getStatusTagType(role.status)">{{ getStatusLabel(role.status) }}</van-tag>
            </div>
            <div class="role-meta">
              <span class="meta-item"><van-icon name="idcard" /> {{ role.roleKey }}</span>
              <span class="meta-item"><van-icon name="sort" /> 顺序 {{ role.roleSort ?? 0 }}</span>
              <span class="meta-item"><van-icon name="shield-o" /> 数据管理员 {{ role.adminFlag === 'Y' ? '是' : '否' }}</span>
            </div>
            <div v-if="role.remark" class="role-remark">{{ role.remark }}</div>
            <div class="role-foot">
              <div class="role-switch">
                <span class="switch-label">启用</span>
                <van-switch v-model="role.status" size="20px" active-value="0" inactive-value="1"
                  :loading="statusLoadingId === role.id" @update:model-value="handleStatusChange(role)" />
              </div>
              <div class="role-actions">
                <van-button v-hasPermi="['system:role:edit']" size="small" round class="op-btn"
                  @click="handleUpdate(role)">修改</van-button>
                <van-button v-hasPermi="['lowcode:modelRole:list']" size="small" round class="op-btn"
                  @click="handleModelPermissions(role)">模块权限</van-button>
                <van-button v-hasPermi="['system:role:remove']" size="small" round class="op-btn danger"
                  @click="handleDelete(role)">删除</van-button>
                <van-popover v-if="getMoreActions(role).length" :show="moreRoleId === role.id"
                  :actions="getMoreActions(role)" placement="top-end"
                  @update:show="(v) => (moreRoleId = v ? role.id : null)"
                  @select="(action) => handleMoreSelect(action, role)">
                  <template #reference>
                    <van-button size="small" round class="op-btn">
                      更多操作<van-icon name="arrow-down" size="12" />
                    </van-button>
                  </template>
                </van-popover>
              </div>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && roleList.length === 0" description="暂无角色数据" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && roleList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 底部操作条 -->
    <div class="action-bar">
      <van-button v-hasPermi="['system:role:add']" type="primary" size="small" round icon="plus" class="add-btn"
        @click="handleAdd">添加角色</van-button>
    </div>

    <!-- 新增 / 修改角色、分配数据权限 -->
    <van-popup v-model:show="open" position="bottom" round :style="{ height: '90%' }" @closed="handlePopupClosed">
      <div class="form-panel">
        <div class="panel-header">
          <span class="drag-indicator"></span>
          <h3>{{ title }}</h3>
          <van-icon name="cross" size="18" @click="open = false" />
        </div>

        <div class="panel-body">
          <van-form ref="roleFormRef" class="role-form" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="form.roleName" label="角色名称" placeholder="请输入角色名称" maxlength="30"
                :required="!isDataScopeMode" :readonly="isDataScopeMode"
                :rules="isDataScopeMode ? [] : [{ required: true, message: '角色名称不能为空' }]" />
              <van-field v-model="form.roleKey" label="权限字符" placeholder="请输入权限字符" maxlength="100"
                :required="!isDataScopeMode" :readonly="isDataScopeMode"
                :rules="isDataScopeMode ? [] : [{ required: true, message: '权限字符不能为空' }]" />
              <van-field v-if="!isDataScopeMode" label="角色顺序" required
                :rules="[{ required: true, message: '角色顺序不能为空' }]">
                <template #input>
                  <van-stepper v-model="form.roleSort" :min="0" :max="9999" integer input-width="52px"
                    button-size="28px" />
                </template>
              </van-field>
              <van-field v-if="!isDataScopeMode" label="数据管理员">
                <template #input>
                  <van-switch v-model="form.adminFlag" size="20px" active-value="Y" inactive-value="N" />
                </template>
              </van-field>
              <van-field v-if="!isDataScopeMode" label="状态">
                <template #input>
                  <van-radio-group v-model="form.status" direction="horizontal" class="status-group">
                    <van-radio v-for="dict in sys_normal_disable" :key="dict.value" :name="dict.value">{{ dict.label
                      }}</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field v-if="!isDataScopeMode" label="备注" type="textarea" rows="2" maxlength="500"
                v-model="form.remark" placeholder="请输入内容" />
              <van-field label="权限范围" required is-link readonly :value="dataScopeLabel"
                @click="openDataScopePicker" />
            </van-cell-group>
          </van-form>

          <!-- 菜单权限树 -->
          <div v-if="!isDataScopeMode" class="tree-section">
            <div class="tree-title-row">
              <span class="tree-title">菜单权限</span>
              <span class="tree-hint">已选 {{ checkedMenuIds.length }} 项</span>
            </div>
            <div class="tree-switches">
              <van-switch v-model="form.menuCheckStrictly" size="18px" />
              <span class="switch-text">父子联动</span>
              <van-button size="mini" round class="tree-btn" @click="toggleMenuExpand">
                {{ menuExpandAll ? '折叠' : '展开' }}
              </van-button>
              <van-button size="mini" round class="tree-btn" @click="toggleMenuAll">
                {{ checkedMenuIds.length > 0 ? '全不选' : '全选' }}
              </van-button>
            </div>
            <div class="tree-box" :class="{ scroll: menuExpandAll }">
              <van-loading v-if="menuLoading" class="tree-loading" size="20px">加载中...</van-loading>
              <van-empty v-else-if="menuOptions.length === 0" description="暂无菜单数据" />
              <menu-check-tree v-else :nodes="menuOptions" :checked-ids="checkedMenuIds" :strict="!!form.menuCheckStrictly"
                :expanded-ids="expandedMenuIds" @toggle="toggleMenu" @expand="expandMenuNode" />
            </div>
          </div>

          <!-- 数据权限（自定数据权限时选择部门） -->
          <div v-show="form.dataScope === '2'" class="tree-section">
            <div class="tree-title-row">
              <span class="tree-title">数据权限</span>
              <span class="tree-hint">已选 {{ checkedDeptIds.length }} 项</span>
            </div>
            <div class="tree-switches">
              <van-switch v-model="form.deptCheckStrictly" size="18px" />
              <span class="switch-text">父子联动</span>
              <van-button size="mini" round class="tree-btn" @click="toggleDeptExpand">
                {{ deptExpandAll ? '折叠' : '展开' }}
              </van-button>
              <van-button size="mini" round class="tree-btn" @click="toggleDeptAll">
                {{ checkedDeptIds.length > 0 ? '全不选' : '全选' }}
              </van-button>
            </div>
            <div class="tree-box" :class="{ scroll: deptExpandAll }">
              <van-loading v-if="deptLoading" class="tree-loading" size="20px">加载中...</van-loading>
              <van-empty v-else-if="deptOptions.length === 0" description="暂无部门数据" />
              <menu-check-tree v-else :nodes="deptOptions" :checked-ids="checkedDeptIds" :strict="!!form.deptCheckStrictly"
                :expanded-ids="expandedDeptIds" @toggle="toggleDept" @expand="expandDeptNode" />
            </div>
          </div>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="open = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 数据范围选择 -->
    <van-popup v-model:show="dataScopePickerVisible" position="bottom" round @closed="syncPickerValue">
      <van-picker :columns="dataScopeColumns" :model-value="pickerValue" @confirm="handleDataScopeConfirm"
        @cancel="dataScopePickerVisible = false" />
    </van-popup>

    <!-- 分配模块权限（分类树 + 每个模块 9 项权限） -->
    <model-permissions ref="modelPermissionsRef" @success="getList" />
    <!-- 分配模块数据范围（分类树 + 每个模块一个数据范围） -->
    <model-data-scope ref="modelDataScopeRef" @success="getList" />

    <!-- 分配用户（已授权用户列表 + 选择用户子弹层） -->
    <auth-user ref="authUserRef" @success="getList" />
    <!-- 角色工作门户配置 -->
    <role-work-portal ref="roleWorkPortalRef" @success="getList" />
  </div>
</template>

<script setup name="MobileRole">
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog, showLoadingToast, closeToast } from 'vant'
import {
  listRole, getRole, addRole, updateRole, delRole,
  changeRoleStatus, dataScope, deptTreeSelect, smartAuthRole
} from '@/api/system/role'
import { roleMenuTreeselect, treeselect as menuTreeselect } from '@/api/system/menu'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'
import MenuCheckTree from '@/views/mobile/system/role/menuCheckTree.vue'
import ModelPermissions from '@/views/mobile/system/role/modelPermissions.vue'
import ModelDataScope from '@/views/mobile/system/role/modelDataScope.vue'
import AuthUser from '@/views/mobile/system/role/authUser.vue'
import RoleWorkPortal from '@/views/mobile/system/role/workPortal.vue'
import { checkPermi } from '@/utils/permission'

const { proxy } = getCurrentInstance()
const { sys_normal_disable } = proxy.useDict('sys_normal_disable')

/** 数据范围选项（与 PC 版一致） */
const dataScopeOptions = [
  { value: '1', label: '全部数据权限' },
  { value: '2', label: '自定数据权限' },
  { value: '3', label: '本部门数据权限' },
  { value: '4', label: '本部门及以下数据权限' },
  { value: '5', label: '仅本人数据权限' }
]
const dataScopeColumns = dataScopeOptions.map(item => ({ text: item.label, value: item.value }))

const roleList = ref([])
const loading = ref(true)
const refreshing = ref(false)
const total = ref(0)
const statusLoadingId = ref(undefined)
const smartAuthId = ref(undefined)

const open = ref(false)
const saving = ref(false)
const title = ref('')
const isDataScopeMode = ref(false)
const roleFormRef = ref(null)
const modelPermissionsRef = ref(null)
const modelDataScopeRef = ref(null)
const authUserRef = ref(null)
const roleWorkPortalRef = ref(null)

const menuOptions = ref([])
const menuLoading = ref(false)
const checkedMenuIds = ref([])
const expandedMenuIds = ref([])
const menuExpandAll = ref(false)

const deptOptions = ref([])
const deptLoading = ref(false)
const checkedDeptIds = ref([])
const expandedDeptIds = ref([])
const deptExpandAll = ref(false)

const dataScopePickerVisible = ref(false)
const pickerValue = ref(['1'])

const queryParams = reactive({
  pageNum: 1,
  pageSize: 15,
  roleName: undefined,
  roleKey: undefined,
  status: undefined
})

const form = ref({})

const hasMore = computed(() => roleList.value.length < total.value)

const dataScopeLabel = computed(() => {
  const option = dataScopeOptions.find(item => item.value === form.value.dataScope)
  return option ? option.label : '请选择权限范围'
})

/** 查询角色列表 */
function getList() {
  loading.value = true
  listRole(queryParams).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    roleList.value = queryParams.pageNum === 1 ? rows : [...roleList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

function resetQuery() {
  queryParams.roleName = undefined
  queryParams.roleKey = undefined
  queryParams.status = undefined
  handleQuery()
}

function setStatus(status) {
  queryParams.status = status
  handleQuery()
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  queryParams.pageNum = 1
  getList()
}

function getStatusLabel(value) {
  const dict = sys_normal_disable.value.find(item => item.value === value)
  return dict ? dict.label : '未知'
}

function getStatusTagType(value) {
  return value === '0' ? 'success' : 'danger'
}

/** 角色状态修改 */
function handleStatusChange(row) {
  const text = row.status === '0' ? '启用' : '停用'
  statusLoadingId.value = row.id
  showConfirmDialog({
    title: '状态确认',
    message: '确认要"' + text + '""' + row.roleName + '"角色吗?'
  }).then(() => {
    return changeRoleStatus(row.id, row.status)
  }).then(() => {
    showSuccessToast(text + '成功')
  }).catch(() => {
    row.status = row.status === '0' ? '1' : '0'
  }).finally(() => {
    statusLoadingId.value = undefined
  })
}

/** 智配权限 */
function handleSmartAuth(row) {
  if (!row || row.id === 1) {
    return
  }
  showConfirmDialog({
    title: '智配权限',
    message: '确认为角色「' + row.roleName + '」执行智配权限？将覆盖该角色现有菜单权限。'
  }).then(() => {
    smartAuthId.value = row.id
    showLoadingToast({ message: '正在智配权限...', forbidClick: true, duration: 0 })
    return smartAuthRole(row.id)
  }).then(() => {
    closeToast()
    showSuccessToast('智配权限成功')
  }).catch(() => {
    closeToast()
  }).finally(() => {
    smartAuthId.value = undefined
  })
}

/** 删除角色 */
function handleDelete(row) {
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除角色编号为"' + row.id + '"的数据项?'
  }).then(() => {
    return delRole(row.id)
  }).then(() => {
    showSuccessToast('删除成功')
    getList()
  }).catch(() => {})
}

/** 导出角色 */
function handleExport() {
  proxy.download('system/role/export', { ...queryParams }, `role_${new Date().getTime()}.xlsx`)
}

/** 树节点辅助操作 */
function walkNodes(nodes, visit) {
  ;(nodes || []).forEach(node => {
    visit(node)
    walkNodes(node.children, visit)
  })
}

function collectNodeIds(nodes, target) {
  walkNodes(nodes, node => target.push(String(node.id)))
}

/** 节点 id 统一字符串比较，避免数字/字符串混用 */
function toKey(id) {
  return String(id)
}

function findNodeById(nodes, id) {
  let found = null
  walkNodes(nodes, node => {
    if (toKey(node.id) === toKey(id)) {
      found = node
    }
  })
  return found
}

/** 自下而上计算半选节点 */
function collectHalfChecked(nodes, checkedSet, halfSet) {
  let allChecked = true
  ;(nodes || []).forEach(node => {
    const children = node.children || []
    if (children.length > 0) {
      const childChecked = collectHalfChecked(children, checkedSet, halfSet)
      if (!childChecked) {
        allChecked = false
        if (children.some(child => checkedSet.has(child.id) || halfSet.has(child.id))) {
          halfSet.add(node.id)
        }
      } else if (!checkedSet.has(node.id)) {
        allChecked = false
      }
    }
  })
  nodes.forEach(node => {
    if (!checkedSet.has(node.id)) {
      allChecked = false
    }
  })
  return allChecked
}

/** 取勾选节点（含半选父节点），与 PC 版 getCheckedKeys + getHalfCheckedKeys 口径一致 */
function getCheckedKeysWithHalf(nodes, checkedIds, strict) {
  if (strict) {
    return [...checkedIds]
  }
  const checkedSet = new Set(checkedIds)
  const halfSet = new Set()
  collectHalfChecked(nodes, checkedSet, halfSet)
  return [...checkedSet, ...halfSet]
}

/** 收集默认展开节点（前两级） */
function collectDefaultExpanded(nodes, depth) {
  const target = []
  ;(nodes || []).forEach(node => {
    if (depth <= 2) {
      target.push(node.id)
    }
    if (node.children && node.children.length > 0) {
      collectDefaultExpanded(node.children, depth + 1).forEach(id => target.push(id))
    }
  })
  return target
}

/** 菜单勾选（父子联动时级联子节点） */
function toggleMenu(nodeId, values) {
  cascadeToggle(menuOptions.value, checkedMenuIds, nodeId, values, !!form.value.menuCheckStrictly)
}

function expandMenuNode(nodeId) {
  toggleIdInList(expandedMenuIds, nodeId)
}

/** 部门勾选 */
function toggleDept(nodeId, values) {
  cascadeToggle(deptOptions.value, checkedDeptIds, nodeId, values, !!form.value.deptCheckStrictly)
}

function expandDeptNode(nodeId) {
  toggleIdInList(expandedDeptIds, nodeId)
}

function toggleIdInList(targetRef, id) {
  const current = targetRef.value
  targetRef.value = current.indexOf(id) > -1 ? current.filter(item => item !== id) : [...current, id]
}

function cascadeToggle(nodes, targetRef, nodeId, values, strict) {
  const next = [...(values || [])]
  const checked = next.indexOf(nodeId) > -1
  if (strict) {
    targetRef.value = next
    return
  }
  const node = findNodeById(nodes, nodeId)
  const childIds = []
  collectNodeIds(node ? node.children : [], childIds)
  if (checked) {
    childIds.forEach(id => {
      if (next.indexOf(id) === -1) {
        next.push(id)
      }
    })
  } else if (childIds.length > 0) {
    targetRef.value = next.filter(id => childIds.indexOf(id) === -1)
    return
  }
  targetRef.value = next
}

function toggleMenuExpand() {
  menuExpandAll.value = !menuExpandAll.value
  if (menuExpandAll.value) {
    const allIds = []
    collectNodeIds(menuOptions.value, allIds)
    expandedMenuIds.value = allIds
  } else {
    expandedMenuIds.value = collectDefaultExpanded(menuOptions.value, 1)
  }
}

function toggleMenuAll() {
  if (checkedMenuIds.value.length > 0) {
    checkedMenuIds.value = []
    return
  }
  const allIds = []
  collectNodeIds(menuOptions.value, allIds)
  checkedMenuIds.value = allIds
}

function toggleDeptExpand() {
  deptExpandAll.value = !deptExpandAll.value
  if (deptExpandAll.value) {
    const allIds = []
    collectNodeIds(deptOptions.value, allIds)
    expandedDeptIds.value = allIds
  } else {
    expandedDeptIds.value = collectDefaultExpanded(deptOptions.value, 1)
  }
}

function toggleDeptAll() {
  if (checkedDeptIds.value.length > 0) {
    checkedDeptIds.value = []
    return
  }
  const allIds = []
  collectNodeIds(deptOptions.value, allIds)
  checkedDeptIds.value = allIds
}

/** 表单重置 */
function reset() {
  form.value = {
    id: undefined,
    roleName: undefined,
    roleKey: undefined,
    roleSort: 0,
    status: '0',
    menuIds: [],
    deptIds: [],
    menuCheckStrictly: true,
    deptCheckStrictly: true,
    adminFlag: 'N',
    remark: undefined,
    dataScope: '1'
  }
  checkedMenuIds.value = []
  checkedDeptIds.value = []
  expandedMenuIds.value = []
  expandedDeptIds.value = []
  menuExpandAll.value = false
  deptExpandAll.value = false
  pickerValue.value = ['1']
  roleFormRef.value && roleFormRef.value.resetValidation()
}

/** 查询菜单树结构 */
function getMenuTreeselect() {
  menuLoading.value = true
  return menuTreeselect().then(res => {
    menuOptions.value = res.data || []
    expandedMenuIds.value = collectDefaultExpanded(menuOptions.value, 1)
  }).catch(() => {
    menuOptions.value = []
  }).finally(() => {
    menuLoading.value = false
  })
}

/** 根据角色ID查询菜单树结构 */
function getRoleMenuTreeselect(roleId) {
  menuLoading.value = true
  return roleMenuTreeselect(roleId).then(res => {
    menuOptions.value = res.menus || []
    checkedMenuIds.value = (res.checkedKeys || []).map(toKey)
    expandedMenuIds.value = collectDefaultExpanded(menuOptions.value, 1)
    return res
  }).catch(() => {
    showToast('菜单权限加载失败')
    menuOptions.value = []
    checkedMenuIds.value = []
  }).finally(() => {
    menuLoading.value = false
  })
}

/** 根据角色ID查询部门树结构 */
function getDeptTree(roleId) {
  deptLoading.value = true
  return deptTreeSelect(roleId).then(res => {
    deptOptions.value = res.depts || []
    checkedDeptIds.value = (res.checkedKeys || []).map(toKey)
    const allIds = []
    collectNodeIds(deptOptions.value, allIds)
    expandedDeptIds.value = allIds
    deptExpandAll.value = true
    return res
  }).catch(() => {
    deptOptions.value = []
    checkedDeptIds.value = []
  }).finally(() => {
    deptLoading.value = false
  })
}

/** 添加角色 */
function handleAdd() {
  reset()
  isDataScopeMode.value = false
  title.value = '添加角色'
  open.value = true
  getMenuTreeselect()
}

/** 修改角色 */
function handleUpdate(row) {
  if (!row || !row.id) {
    showToast('请选择一条角色数据')
    return
  }
  reset()
  isDataScopeMode.value = false
  title.value = '修改角色'
  getRoleMenuTreeselect(row.id)
  getRole(row.id).then(res => {
    form.value = { ...form.value, ...res.data, roleSort: Number(res.data.roleSort) || 0 }
    open.value = true
  }).catch(() => {
    showToast('角色数据加载失败')
  })
}

/** 分配模块权限 */
function handleModelPermissions(row) {
  if (!row || !row.id) {
    showToast('请选择一条角色数据')
    return
  }
  modelPermissionsRef.value?.open(row.id, row.roleName)
}

/** 分配模块数据范围 */
function handleModelDataScope(row) {
  if (!row || !row.id) {
    showToast('请选择一条角色数据')
    return
  }
  modelDataScopeRef.value?.open(row.id, row.roleName)
}

/** 分配用户 */
function handleAuthUser(row) {
  if (!row || !row.id) {
    showToast('请选择一条角色数据')
    return
  }
  authUserRef.value?.open(row.id, row.roleName)
}

/** 角色工作门户 */
function handleWorkPortal(row) {
  if (!row || row.id === 1) {
    return
  }
  roleWorkPortalRef.value?.open(row.id, row.roleName)
}

/**
 * 当前展开「更多操作」下拉的角色 id（同时只展开一个）
 * 按钮区规范：一行内最多三个直接展示的按钮，其余收进「更多操作」下拉。
 */
const moreRoleId = ref(null)

/** 「更多操作」下拉项：按权限码与角色动态生成，权限码与 PC 版逐字一致 */
function getMoreActions(role) {
  const actions = []
  const canEdit = checkPermi(['system:role:edit'])
  if (role.id !== 1 && canEdit) {
    actions.push({ text: '数据权限', key: 'dataScope' })
    actions.push({ text: '智配权限', key: 'smartAuth' })
  }
  if (checkPermi(['lowcode:modelRole:list'])) {
    actions.push({ text: '模块数据范围', key: 'modelDataScope' })
  }
  if (canEdit) {
    actions.push({ text: '分配用户', key: 'authUser' })
    if (role.id !== 1) {
      actions.push({ text: '工作门户', key: 'workPortal' })
    }
  }
  return actions
}

/** 「更多操作」选中处理 */
function handleMoreSelect(action, role) {
  moreRoleId.value = null
  const handlers = {
    dataScope: handleDataScope,
    smartAuth: handleSmartAuth,
    modelDataScope: handleModelDataScope,
    authUser: handleAuthUser,
    workPortal: handleWorkPortal
  }
  const handler = handlers[action.key]
  if (typeof handler === 'function') {
    handler(role)
  }
}

/** 分配数据权限 */
function handleDataScope(row) {
  if (!row || !row.id) {
    showToast('请选择一条角色数据')
    return
  }
  reset()
  isDataScopeMode.value = true
  title.value = '分配数据权限'
  getDeptTree(row.id)
  getRole(row.id).then(res => {
    form.value = { ...form.value, ...res.data, roleSort: Number(res.data.roleSort) || 0 }
    open.value = true
  }).catch(() => {
    showToast('角色数据加载失败')
  })
}

/** 打开权限范围选择器 */
function openDataScopePicker() {
  pickerValue.value = [form.value.dataScope || '1']
  dataScopePickerVisible.value = true
}

/** 选择器关闭后回填当前值，避免下次打开显示旧选择 */
function syncPickerValue() {
  pickerValue.value = [form.value.dataScope || '1']
}

/** 权限范围选择确认 */
function handleDataScopeConfirm({ selectedOptions }) {
  const value = selectedOptions[0] ? selectedOptions[0].value : '1'
  form.value.dataScope = value
  if (value !== '2') {
    checkedDeptIds.value = []
  }
  dataScopePickerVisible.value = false
}

/** 弹层关闭后刷新背后数据 */
function handlePopupClosed() {
  reset()
  getList()
}

/** 提交按钮 */
function submitForm() {
  roleFormRef.value.validate().then(() => {
    saving.value = true
    if (isDataScopeMode.value) {
      form.value.deptIds = getCheckedKeysWithHalf(deptOptions.value, checkedDeptIds.value, !!form.value.deptCheckStrictly)
      dataScope(form.value).then(() => {
        showSuccessToast('修改成功')
        open.value = false
      }).catch(() => {
        saving.value = false
      })
      return
    }
    form.value.menuIds = getCheckedKeysWithHalf(menuOptions.value, checkedMenuIds.value, !!form.value.menuCheckStrictly)
    const request = form.value.id != undefined ? updateRole(form.value) : addRole(form.value)
    request.then(() => {
      showSuccessToast(form.value.id != undefined ? '修改成功' : '新增成功')
      open.value = false
    }).catch(() => {
      saving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.role-page {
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
    margin-top: 6px;
  }

  .search-btn {
    flex: 1;
    min-width: 0;
    min-height: 44px;
    margin: 0;
    padding: 0 6px;
    font-size: 13px;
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

.role-list {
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

.role-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .role-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .role-name {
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

  .role-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 10px;
    margin-top: 8px;
    font-size: 12px;
    color: #64748B;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
      min-width: 0;
      max-width: 100%;
      word-break: break-all;
    }
  }

  .role-remark {
    margin-top: 6px;
    font-size: 12px;
    color: #94A3B8;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .role-foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 10px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;

    .role-switch {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      min-height: 44px;

      .switch-label {
        font-size: 12px;
        color: #94A3B8;
      }
    }

    .role-actions {
      display: flex;
      align-items: center;
      /* 按钮区固定一行；超过三个按钮时收进「更多操作」下拉 */
      flex-wrap: nowrap;
      gap: 6px;

      .op-btn {
        min-height: 36px;
        padding: 0 8px;
        font-size: 12px;
        color: #3B82F6;
        border-color: #BFDBFE;
        background: #EFF6FF;

        &.danger {
          color: #EF4444;
          border-color: #FECACA;
          background: #FEF2F2;
        }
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
}

/* 表单弹层 */
.form-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.panel-header {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 52px;
  padding: 0 16px;
  background: #fff;
  flex-shrink: 0;

  /* 顶部拖拽条：支持下滑手势关闭弹层 */
  .drag-indicator {
    position: absolute;
    top: 6px;
    left: 50%;
    transform: translateX(-50%);
    width: 36px;
    height: 4px;
    border-radius: 2px;
    background: #E2E8F0;
  }

  h3 {
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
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

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 0;

  .role-form {
    :deep(.van-field__label) {
      width: 76px;
    }

    :deep(.van-field__body) {
      min-width: 0;
    }

    :deep(.van-field__control) {
      word-break: break-all;
    }
  }

  .status-group {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
  }
}

.tree-section {
  margin: 12px;
  padding: 12px;
  background: #fff;
  border-radius: 16px;
  min-width: 0;

  .tree-title-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;

    .tree-title {
      font-size: 14px;
      font-weight: 700;
      color: #0F172A;
    }

    .tree-hint {
      font-size: 12px;
      color: #94A3B8;
    }
  }

  .tree-switches {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 10px;

    .switch-text {
      font-size: 12px;
      color: #64748B;
    }

    .tree-btn {
      min-height: 32px;
      padding: 0 12px;
      font-size: 12px;
      color: #3B82F6;
      border-color: #BFDBFE;
      background: #EFF6FF;
    }
  }

  .tree-box {
    margin-top: 10px;
    border: 1px solid #F1F5F9;
    border-radius: 12px;
    padding: 4px 8px;
    min-width: 0;

    &.scroll {
      max-height: 320px;
      overflow-y: auto;
      -webkit-overflow-scrolling: touch;
    }

    .tree-loading {
      display: flex;
      justify-content: center;
      padding: 20px 0;
    }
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
</style>
