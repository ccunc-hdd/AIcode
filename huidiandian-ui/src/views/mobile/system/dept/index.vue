<template>
  <div class="dept-page">
    <mobile-page-header title="部门管理" />

    <div class="page-body">
      <div class="search-box">
        <van-field v-model="queryParams.deptName" placeholder="请输入部门名称" clearable class="search-field" />
        <div class="search-actions">
          <van-button type="primary" round size="small" class="search-btn" @click="handleQuery">查询</van-button>
          <van-button round plain size="small" class="search-btn" @click="resetQuery">重置</van-button>
        </div>
      </div>

      <div class="tool-row">
        <span class="tree-entry" @click="openTreeDrawer">
          <van-icon name="cluster-o" /> 部门树
        </span>
        <span v-if="treeFilterLabel" class="tree-filter" @click="clearTreeFilter">
          {{ treeFilterLabel }}
          <van-icon name="cross" />
        </span>
      </div>

      <!-- 状态筛选 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: queryParams.status === undefined }"
          @click="setStatus(undefined)">全部</span>
        <span v-for="dict in sys_normal_disable" :key="dict.value" class="chip"
          :class="{ active: queryParams.status === dict.value }" @click="setStatus(dict.value)">{{ dict.label }}</span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="dept-list">
          <div v-for="row in displayRows" :key="row.id" class="dept-card"
            :class="{ selected: selectedRow && selectedRow.id === row.id }" @click="handleCardClick(row)">
            <div class="dept-head">
              <span class="dept-indent" :style="{ width: row.depth * 12 + 'px' }"></span>
              <van-icon v-if="row.children && row.children.length > 0" class="dept-toggle" name="arrow-down" />
              <span v-else class="dept-leaf"></span>
              <span class="dept-name">{{ row.deptName }}</span>
              <van-tag plain :type="getStatusTagType(row.status)">{{ getStatusLabel(row.status) }}</van-tag>
            </div>
            <div class="dept-meta">
              <span class="meta-item"><van-icon name="sort" /> 排序 {{ row.orderNum ?? 0 }}</span>
              <span class="meta-item"><van-icon name="clock-o" /> {{ formatTime(row.createTime) }}</span>
            </div>
            <div class="dept-foot">
              <span class="foot-label">上级部门</span>
              <span class="foot-value">{{ parentName(row) }}</span>
              <span class="foot-pick"><van-icon :name="isSelected(row) ? 'checked' : 'circle'" /> 选中</span>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && displayRows.length === 0" description="暂无部门数据" />
          <div v-if="!loading && displayRows.length > 0" class="list-end">共 {{ displayRows.length }} 个部门</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 底部操作条 -->
    <div class="action-bar">
      <van-button v-hasPermi="['system:dept:add']" type="primary" size="small" round icon="plus" class="add-btn"
        @click="handleAdd()">添加</van-button>
      <van-button v-hasPermi="['system:dept:edit']" size="small" round icon="edit" class="icon-btn"
        :class="{ disabled: !selectedRow }" @click="handleUpdate(selectedRow)" />
      <van-button v-hasPermi="['system:dept:remove']" size="small" round icon="delete-o" class="icon-btn danger"
        :class="{ disabled: !selectedRow || selectedRow.parentId == 0 }" @click="handleDelete(selectedRow)" />
      <van-button size="small" round icon="back-top" class="icon-btn plain-icon" @click="handleScrollTop" />
    </div>

    <!-- 部门树抽屉 -->
    <van-popup v-model:show="treeVisible" position="left" :style="{ width: '78%' }">
      <div class="tree-panel">
        <div class="panel-header">
          <h3>部门树</h3>
          <van-icon name="cross" size="18" @click="treeVisible = false" />
        </div>
        <van-search v-model="treeKeyword" placeholder="搜索部门名称" shape="round" background="#fff" />
        <div class="tree-body">
          <div class="tree-item" :class="{ active: treeFilterId === null }" @click="selectTree(null)">
            <span class="tree-name">全部部门</span>
          </div>
          <div v-for="node in treeRows" :key="node.id" class="tree-item" :class="{ active: treeFilterId === node.id }"
            @click="selectTree(node)">
            <span class="tree-indent" :style="{ width: node.depth * 14 + 'px' }"></span>
            <span class="tree-name">{{ node.deptName }}</span>
          </div>
          <van-empty v-if="treeRows.length === 0" description="暂无部门" />
        </div>
      </div>
    </van-popup>

    <!-- 上级部门选择 -->
    <van-popup v-model:show="parentPickerVisible" position="bottom" round>
      <van-picker :columns="parentColumns" :model-value="parentPickerValue" @confirm="handleParentConfirm"
        @cancel="parentPickerVisible = false" />
    </van-popup>

    <!-- 新增 / 修改部门 -->
    <van-popup v-model:show="open" position="bottom" round :style="{ height: '90%' }" @closed="getList">
      <div class="form-panel">
        <div class="panel-header">
          <h3>{{ title }}</h3>
          <van-icon name="cross" size="18" @click="open = false" />
        </div>

        <div class="panel-body">
          <van-form ref="deptFormRef" class="dept-form" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-if="form.parentId !== 0" :model-value="parentFieldText" label="上级部门" placeholder="选择上级部门"
                readonly is-link required :rules="[{ required: true, message: '上级部门不能为空' }]"
                @click="openParentPicker" />
              <van-field v-model="form.deptName" label="部门名称" placeholder="请输入部门名称" maxlength="30" required
                :rules="[{ required: true, message: '部门名称不能为空' }]" />
              <van-field label="显示排序" required :rules="[{ required: true, message: '显示排序不能为空' }]">
                <template #input>
                  <van-stepper v-model="form.orderNum" :min="0" :max="9999" integer input-width="52px"
                    button-size="28px" />
                </template>
              </van-field>
              <van-field :model-value="leaderName" label="负责人" placeholder="请选择负责人" readonly is-link
                @click="userDialogOpen = true" />
              <van-field v-model="form.phone" label="联系电话" type="tel" placeholder="请输入联系电话" maxlength="11"
                :rules="[{ pattern: /^1[3|4|5|6|7|8|9][0-9]\d{8}$/, message: '请输入正确的手机号码' }]" />
              <van-field v-model="form.email" label="邮箱" placeholder="请输入邮箱" maxlength="50"
                :rules="[{ pattern: /^[\w.-]+@[\w-]+(\.[\w-]+)+$/, message: '请输入正确的邮箱地址' }]" />
              <van-field label="部门状态">
                <template #input>
                  <van-radio-group v-model="form.status" direction="horizontal" class="status-group">
                    <van-radio v-for="dict in sys_normal_disable" :key="dict.value" :name="dict.value">{{ dict.label
                      }}</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="open = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 负责人选择 -->
    <user-select-popup v-model:show="userDialogOpen" title="选择负责人" mode="recipient" :multiple="false"
      :selected-ids="form.leader != undefined ? [form.leader] : []" @confirm="handleUserConfirm" />
  </div>
</template>

<script setup name="MobileDept">
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { listDept, listDeptExcludeChild, getDept, addDept, updateDept, delDept } from '@/api/system/dept'
import { listUser } from '@/api/system/user'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'
import UserSelectPopup from '@/views/mobile/components/UserSelectPopup.vue'

const { proxy } = getCurrentInstance()
const { sys_normal_disable } = proxy.useDict('sys_normal_disable')

const deptList = ref([])
const loading = ref(true)
const refreshing = ref(false)
const selectedRow = ref(null)
const deptFormRef = ref(null)

const open = ref(false)
const saving = ref(false)
const title = ref('')
const leaderName = ref('')
const userDialogOpen = ref(false)

const parentPickerVisible = ref(false)
const deptOptions = ref([])

const treeVisible = ref(false)
const treeFilterId = ref(null)
const treeNameMap = ref({})
const treeKeyword = ref('')

const queryParams = reactive({
  deptName: undefined,
  status: undefined
})

const form = ref({})

/** 部门树展开后的扁平行 */
function flattenRows(list, depth, result) {
  for (const node of list || []) {
    result.push({ ...node, depth })
    if (node.children && node.children.length > 0) {
      flattenRows(node.children, depth + 1, result)
    }
  }
  return result
}

const flatRows = computed(() => flattenRows(deptList.value, 0, []))

/** 列表展示行：树抽屉筛选时只保留该节点及其子树 */
const displayRows = computed(() => {
  const rows = flatRows.value
  if (treeFilterId.value === null) {
    return rows
  }
  const startIndex = rows.findIndex(r => r.id === treeFilterId.value)
  if (startIndex === -1) {
    return rows
  }
  const baseDepth = rows[startIndex].depth
  const subRows = [rows[startIndex]]
  for (let i = startIndex + 1; i < rows.length; i++) {
    if (rows[i].depth <= baseDepth) break
    subRows.push(rows[i])
  }
  return subRows
})

/** 树抽屉行：按关键字过滤 */
const treeRows = computed(() => {
  const keyword = treeKeyword.value ? treeKeyword.value.trim() : ''
  if (keyword) {
    return flatRows.value.filter(row => row.deptName && row.deptName.indexOf(keyword) > -1)
  }
  return flatRows.value
})

const treeFilterLabel = computed(() => (treeFilterId.value === null ? '' : (treeNameMap.value[treeFilterId.value] || '')))

const parentPickerValue = computed(() => [form.value.parentId === undefined ? '' : form.value.parentId])

/** 上级部门选择列 */
const parentColumns = computed(() => {
  const columns = [{ text: '顶级部门', value: 0 }]
  flattenRows(deptOptions.value, 0, []).forEach(row => {
    columns.push({ text: '　'.repeat(row.depth) + row.deptName, value: row.id })
  })
  return columns
})

const parentFieldText = computed(() => {
  const parentId = form.value.parentId
  if (parentId === undefined || parentId === null || parentId === '') return ''
  return treeNameMap.value[parentId] || `${parentId}`
})

function isSelected(row) {
  return !!selectedRow.value && selectedRow.value.id === row.id
}

function findNode(list, id) {
  for (const node of list || []) {
    if (node.id === id) return node
    const matched = findNode(node.children, id)
    if (matched) return matched
  }
  return null
}

/** 收集部门名称，便于还原上级部门文案 */
function collectNames(list, result) {
  for (const node of list || []) {
    result[node.id] = node.deptName
    collectNames(node.children, result)
  }
  return result
}

/** 查询部门列表 */
function getList() {
  loading.value = true
  listDept(queryParams).then(res => {
    deptList.value = proxy.handleTree(res.data || [], 'id')
    treeNameMap.value = collectNames(deptList.value, {})
    if (selectedRow.value) {
      selectedRow.value = findNode(deptList.value, selectedRow.value.id)
    }
    if (treeFilterId.value !== null && !findNode(deptList.value, treeFilterId.value)) {
      treeFilterId.value = null
    }
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 构建上级部门可选树 */
function buildDeptOptions(excludeId) {
  const request = excludeId === null ? listDept() : listDeptExcludeChild(excludeId)
  return request.then(res => {
    deptOptions.value = proxy.handleTree(res.data || [], 'id')
    treeNameMap.value = { ...treeNameMap.value, ...collectNames(deptOptions.value, {}) }
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  queryParams.deptName = undefined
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

function openTreeDrawer() {
  treeVisible.value = true
  buildDeptOptions(null)
}

function selectTree(row) {
  treeFilterId.value = row ? row.id : null
  treeVisible.value = false
}

function clearTreeFilter() {
  treeFilterId.value = null
}

/** 回到列表顶部 */
function handleScrollTop() {
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

/** 卡片点击 */
function handleCardClick(row) {
  if (isSelected(row)) {
    selectedRow.value = null
    return
  }
  selectedRow.value = row
}

function findDict(list, value) {
  return list.find(item => item.value === value)
}

function getStatusLabel(value) {
  const dict = findDict(sys_normal_disable.value, value)
  return dict ? dict.label : '未知'
}

function getStatusTagType(value) {
  return value === '0' ? 'success' : 'danger'
}

function formatTime(time) {
  return time ? proxy.parseTime(time).substring(0, 16) : '-'
}

function parentName(row) {
  if (row.parentId == 0) return '顶级部门'
  return treeNameMap.value[row.parentId] || '-'
}

/** 表单重置 */
function reset() {
  form.value = {
    id: undefined,
    parentId: undefined,
    deptName: undefined,
    orderNum: 0,
    leader: undefined,
    phone: undefined,
    email: undefined,
    status: '0'
  }
  leaderName.value = ''
  deptFormRef.value && deptFormRef.value.resetValidation()
}

/** 新增按钮操作 */
function handleAdd(row) {
  reset()
  buildDeptOptions(null).then(() => {
    if (row) {
      form.value.parentId = row.id
    }
    title.value = '添加部门'
    open.value = true
  })
}

/** 修改按钮操作 */
function handleUpdate(row) {
  if (!row) {
    showToast('请先选择要修改的部门')
    return
  }
  reset()
  Promise.all([buildDeptOptions(row.id), getDept(row.id)]).then(([, res]) => {
    form.value = { ...res.data, orderNum: Number(res.data.orderNum) || 0 }
    if (form.value.leader) {
      listUser({ pageNum: 1, pageSize: 100 }).then(listRes => {
        const user = (listRes.rows || []).find(u => u.id === form.value.leader)
        if (user) {
          leaderName.value = user.nickName
        }
      }).catch(() => {})
    }
    title.value = '修改部门'
    open.value = true
  }).catch(() => {
    showToast('部门数据加载失败')
  })
}

function openParentPicker() {
  parentPickerVisible.value = true
}

function handleParentConfirm({ selectedOptions }) {
  const option = selectedOptions && selectedOptions[0]
  if (option) {
    form.value.parentId = option.value
  }
  parentPickerVisible.value = false
}

/** 选择负责人 */
function handleUserConfirm(users) {
  const user = users && users[0]
  if (user) {
    form.value.leader = user.id
    leaderName.value = user.name
  } else {
    form.value.leader = undefined
    leaderName.value = ''
  }
}

/** 提交按钮 */
function submitForm() {
  deptFormRef.value.validate().then(() => {
    saving.value = true
    const data = { ...form.value, orderNum: Number(form.value.orderNum) || 0 }
    const request = data.id != undefined ? updateDept(data) : addDept(data)
    request.then(() => {
      showSuccessToast(data.id != undefined ? '修改成功' : '新增成功')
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
    showToast('请先选择要删除的部门')
    return
  }
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除名称为"' + row.deptName + '"的数据项？'
  }).then(() => {
    return delDept(row.id)
  }).then(() => {
    showSuccessToast('删除成功')
    selectedRow.value = null
    getList()
  }).catch(() => {})
}

onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.dept-page {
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
  }

  .search-btn {
    flex: 1;
    min-width: 0;
    min-height: 44px;
    margin: 0;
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
  }

  .tree-filter {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    min-height: 36px;
    max-width: 60%;
    padding: 0 12px;
    border-radius: 18px;
    background: #fff;
    color: #64748B;
    font-size: 12px;

    :deep(.van-icon) {
      flex-shrink: 0;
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

.dept-list {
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

.dept-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  border: 1px solid transparent;
  transition: border-color 0.2s;

  &.selected {
    border-color: #3B82F6;
  }

  .dept-head {
    display: flex;
    align-items: center;
    gap: 6px;

    .dept-indent {
      flex-shrink: 0;
    }

    .dept-toggle {
      flex-shrink: 0;
      min-width: 24px;
      font-size: 16px;
      color: #64748B;
    }

    .dept-leaf {
      width: 24px;
      flex-shrink: 0;
    }

    .dept-name {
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

  .dept-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #64748B;
  }

  .dept-foot {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-top: 10px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;
    font-size: 12px;
    color: #94A3B8;

    .foot-label {
      flex-shrink: 0;
    }

    .foot-value {
      flex: 1;
      min-width: 0;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
      color: #475569;
    }

    .foot-pick {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      flex-shrink: 0;
      min-height: 24px;
      color: #3B82F6;
    }
  }

  .meta-item {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    min-width: 0;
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

    &.plain-icon {
      color: #64748B;
      border-color: #E2E8F0;
      background: #F1F5F9;
    }

    &.disabled {
      opacity: 0.45;
    }
  }
}

/* 部门树抽屉 */
.tree-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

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
      min-width: 44px;
      min-height: 44px;
      display: flex;
      align-items: center;
      justify-content: flex-end;
      color: #64748B;
    }
  }

  .tree-body {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 10px 12px calc(16px + env(safe-area-inset-bottom));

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

      .tree-name {
        flex: 1;
        min-width: 0;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }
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

  .dept-form {
    :deep(.van-field__label) {
      width: 76px;
    }

    :deep(.van-field__body) {
      min-width: 0;
    }

    :deep(.van-field__value) {
      min-width: 0;
    }
  }

  .status-group {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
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
