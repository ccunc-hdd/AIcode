<template>
  <div class="user-page">
    <mobile-page-header title="用户管理">
      <template #right>
        <div class="header-actions">
          <span v-hasPermi="['system:user:export']" class="header-action" @click="handleExport">
            <van-icon name="down" size="18" />
          </span>
          <span class="header-action" @click="deptDrawerVisible = true">
            <van-icon name="apps-o" size="18" />
          </span>
        </div>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <van-search v-model="queryParams.userName" placeholder="搜索用户名称" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <div class="search-box">
        <van-field v-model="queryParams.phonenumber" placeholder="请输入手机号码" clearable class="search-field" />
        <div class="range-field">
          <span class="range-label">创建时间</span>
          <div class="range-inputs">
            <div class="range-cell" @click="openDatePicker('start')">{{ dateRange[0] || '开始日期' }}</div>
            <span class="range-separator">-</span>
            <div class="range-cell" @click="openDatePicker('end')">{{ dateRange[1] || '结束日期' }}</div>
          </div>
        </div>
        <div class="dept-filter" :class="{ active: !!queryParams.deptId }" @click="deptDrawerVisible = true">
          <van-icon name="apps-o" />
          <span class="dept-filter-text">{{ deptFilterText }}</span>
          <van-icon name="arrow" />
        </div>
        <van-button type="primary" round block size="small" class="search-btn" @click="handleQuery">查询</van-button>
        <van-button plain round block size="small" class="reset-btn" @click="resetQuery">重置</van-button>
      </div>

      <!-- 状态筛选 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: queryParams.status === undefined }" @click="setStatus(undefined)">全部</span>
        <span v-for="dict in userStatusOptions" :key="dict.value" class="chip"
          :class="{ active: queryParams.status === dict.value }" @click="setStatus(dict.value)">{{ dict.label }}</span>
      </div>

      <!-- 列表操作 -->
      <div class="list-toolbar">
        <span class="toolbar-tip">已选 {{ selectedRows.length }} 条</span>
        <div class="toolbar-actions">
          <span v-if="selectedRows.length > 0" class="toolbar-btn" @click="clearSelection">取消选择</span>
          <span class="toolbar-btn primary" :class="{ disabled: selectedRows.length !== 1 }"
            @click="handleResetPwd(selectedRows[0])" v-hasPermi="['system:user:resetPwd']">重置密码</span>
          <span class="toolbar-btn primary" :class="{ disabled: selectedRows.length !== 1 }"
            @click="handleAuthRole(selectedRows[0])" v-hasPermi="['system:user:edit']">分配角色</span>
        </div>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="user-list">
          <div v-for="user in userList" :key="user.id" class="user-card"
            :class="{ selected: isSelected(user) }" @click="handleCardClick(user)">
            <div class="card-head">
              <span class="user-name">{{ user.userName }}</span>
              <van-tag v-if="user.status === '2'" plain type="warning">待审核</van-tag>
              <van-tag v-else plain :type="user.status === '0' ? 'success' : 'danger'">
                {{ statusLabel(user.status) }}
              </van-tag>
            </div>
            <div class="card-meta">
              <span class="meta-item"><van-icon name="contact-o" /> {{ user.nickName || '-' }}</span>
              <span class="meta-item"><van-icon name="cluster-o" /> {{ getDeptName(user) }}</span>
            </div>
            <div class="card-meta">
              <span class="meta-item"><van-icon name="phone" /> {{ user.phonenumber || '未填写' }}</span>
            </div>
            <div class="card-footer">
              <span class="meta-item"><van-icon name="clock-o" /> {{ parseTime(user.createTime) }}</span>
              <span class="pick-hint">
                <van-icon :name="isSelected(user) ? 'checked' : 'circle'" /> 选择
              </span>
            </div>
            <div class="card-actions">
              <template v-if="user.status === '2'">
                <span v-hasPermi="['system:user:edit']" class="card-action primary"
                  @click.stop="handleAuditPass(user)">通过审核</span>
              </template>
              <template v-else>
                <span v-hasPermi="['system:user:edit']" class="card-action"
                  @click.stop="handleStatusChange(user, user.status === '0' ? '1' : '0')">
                  {{ user.status === '0' ? '停用' : '启用' }}
                </span>
              </template>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && userList.length === 0" description="暂无用户数据" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && userList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 底部操作条 -->
    <div class="action-bar">
      <van-button v-hasPermi="['system:user:add']" type="primary" size="small" round icon="plus" class="add-btn"
        @click="handleAdd">添加</van-button>
      <van-button size="small" round icon="edit" class="icon-btn" :class="{ disabled: selectedRows.length !== 1 }"
        @click="handleUpdate(selectedRows[0])" />
      <van-button size="small" round icon="delete-o" class="icon-btn danger"
        :class="{ disabled: selectedRows.length === 0 }" @click="handleDelete()" />
      <van-button v-hasPermi="['system:user:import']" size="small" round icon="upgrade" class="icon-btn"
        @click="handleImport" />
    </div>

    <!-- 部门树抽屉 -->
    <van-popup v-model:show="deptDrawerVisible" position="left" :style="{ width: '78%' }" @closed="handleDeptDrawerClosed">
      <div class="dept-panel">
        <div class="panel-header">
          <h3 class="panel-title">部门筛选</h3>
          <span class="panel-action" @click="deptDrawerVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="dept-search">
          <van-field v-model="deptName" placeholder="请输入部门名称" clearable class="search-field" />
        </div>
        <div class="dept-tree">
          <van-loading v-if="deptLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-else-if="deptOptions.length === 0" description="暂无部门数据" />
          <dept-tree-node v-else :nodes="deptOptions" :filter-text="deptName"
            :selected-id="queryParams.deptId" @select="handleNodeClick" />
        </div>
        <div class="panel-footer">
          <van-button round block plain @click="resetDeptFilter">重置部门</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 新增 / 修改用户 -->
    <van-popup v-model:show="open" position="bottom" round :style="{ height: '90%' }" @closed="handleFormClosed">
      <div class="form-panel">
        <div class="panel-header">
          <h3 class="panel-title">{{ title }}</h3>
          <span class="panel-action" @click="cancel">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-form ref="userFormRef" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="form.nickName" label="用户昵称" placeholder="请输入用户昵称" maxlength="30" required
                :rules="[{ required: true, message: '用户昵称不能为空' }]" />
              <van-field readonly is-link label="归属部门" :model-value="formDeptLabel" placeholder="请选择归属部门"
                @click="openFormDeptPicker('deptId')" />
              <van-field readonly is-link label="归属单位" :model-value="formUnitLabel" placeholder="请选择归属单位"
                @click="openFormDeptPicker('unitId')" />
              <van-field v-model="form.phonenumber" label="手机号码" placeholder="请输入手机号码" maxlength="11"
                :rules="phonenumberRules" />
              <van-field v-model="form.email" label="邮箱" placeholder="请输入邮箱" maxlength="50" :rules="emailRules" />
              <van-field v-if="form.id == undefined" v-model="form.userName" label="用户名称" placeholder="请输入用户名称"
                maxlength="30" required :rules="userNameRules" />
              <van-field v-if="form.id == undefined" v-model="form.password" type="password" label="用户密码"
                placeholder="请输入用户密码" maxlength="20" required :rules="passwordRules" />
              <van-field readonly is-link label="用户性别" :model-value="sexLabel" placeholder="请选择"
                @click="sexPickerVisible = true" />
              <van-field label="状态">
                <template #input>
                  <van-radio-group v-model="form.status" direction="horizontal" class="status-group">
                    <van-radio v-for="dict in userStatusOptions" :key="dict.value" :name="dict.value">{{ dict.label
                      }}</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field readonly is-link label="岗位" :model-value="postLabel" placeholder="请选择岗位"
                @click="openMultiPicker('post')" />
              <van-field readonly is-link label="角色" :model-value="roleLabel" placeholder="请选择角色"
                @click="openMultiPicker('role')" />
              <van-field v-model="form.remark" label="备注" type="textarea" rows="3" maxlength="500"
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

    <!-- 表单内部门 / 单位选择抽屉 -->
    <van-popup v-model:show="formDeptVisible" position="left" :style="{ width: '78%' }">
      <div class="dept-panel">
        <div class="panel-header">
          <h3 class="panel-title">{{ formDeptTarget === 'unitId' ? '选择归属单位' : '选择归属部门' }}</h3>
          <span class="panel-action" @click="formDeptVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="dept-search">
          <van-field v-model="formDeptName" placeholder="请输入部门名称" clearable class="search-field" />
        </div>
        <div class="dept-tree">
          <van-empty v-if="enabledDeptOptions.length === 0" description="暂无部门数据" />
          <dept-tree-node v-else :nodes="enabledDeptOptions" :filter-text="formDeptName"
            :selected-id="form[formDeptTarget]" @select="handleFormDeptSelect" />
        </div>
      </div>
    </van-popup>

    <!-- 性别选择 -->
    <van-popup v-model:show="sexPickerVisible" position="bottom" round>
      <van-picker :columns="sexColumns" :model-value="form.sex" @confirm="handleSexConfirm"
        @cancel="sexPickerVisible = false" />
    </van-popup>

    <!-- 岗位 / 角色多选 -->
    <van-popup v-model:show="multiPickerVisible" position="bottom" round :style="{ height: '70%' }">
      <div class="pick-panel">
        <div class="panel-header">
          <h3 class="panel-title">{{ multiPickerTarget === 'post' ? '选择岗位' : '选择角色' }}</h3>
          <span class="panel-action" @click="multiPickerVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="pick-body">
          <van-checkbox-group v-model="multiPickerValue">
            <van-cell-group :border="false">
              <van-cell v-for="item in multiPickerOptions" :key="item.id" :title="item[multiPickerLabelKey]"
                :label="item.status == 1 ? '已停用' : ''" clickable
                @click="toggleMultiPickerItem(item.id)">
                <template #right-icon>
                  <van-checkbox :name="item.id" :disabled="item.status == 1" @click.stop />
                </template>
              </van-cell>
            </van-cell-group>
          </van-checkbox-group>
          <van-empty v-if="multiPickerOptions.length === 0" description="暂无可选数据" />
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="multiPickerVisible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="confirmMultiPicker">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 重置密码 -->
    <van-popup v-model:show="resetPwdVisible" position="bottom" round @closed="handleResetPwdClosed">
      <div class="form-panel simple-panel">
        <div class="panel-header">
          <h3 class="panel-title">重置密码</h3>
          <span class="panel-action" @click="resetPwdVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="panel-body">
          <van-cell-group :border="false">
            <van-cell title="用户名称" :value="resetPwdUser.userName || '-'" />
          </van-cell-group>
          <van-form ref="resetPwdFormRef" :scroll-to-error="false" class="plain-form">
            <van-cell-group :border="false">
              <van-field v-model="resetPwdPassword" type="password" label="新密码" placeholder="请输入新密码" maxlength="20"
                required :rules="passwordRules" />
            </van-cell-group>
          </van-form>
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="resetPwdVisible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="resetPwdSaving" @click="submitResetPwd">
            确定
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 分配角色 -->
    <van-popup v-model:show="authRoleVisible" position="bottom" round :style="{ height: '78%' }"
      @closed="handleAuthRoleClosed">
      <div class="pick-panel">
        <div class="panel-header">
          <h3 class="panel-title">分配角色</h3>
          <span class="panel-action" @click="authRoleVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="pick-body">
          <van-cell-group :border="false">
            <van-cell title="用户昵称" :value="authRoleForm.nickName || '-'" />
            <van-cell title="登录账号" :value="authRoleForm.userName || '-'" />
          </van-cell-group>
          <div class="pick-section-title">角色信息</div>
          <van-checkbox-group v-model="authRoleIds">
            <van-cell-group :border="false">
              <van-cell v-for="role in authRoleList" :key="role.id" :title="role.roleName"
                :label="(role.roleKey || '') + (role.status != '0' ? ' · 已停用' : '')" clickable
                @click="toggleAuthRole(role)">
                <template #right-icon>
                  <van-checkbox :name="role.id" :disabled="role.status != '0'" @click.stop />
                </template>
              </van-cell>
            </van-cell-group>
          </van-checkbox-group>
          <van-empty v-if="authRoleList.length === 0" description="暂无可分配角色" />
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="authRoleVisible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="authRoleSaving" @click="submitAuthRole">
            提交
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 创建时间选择 -->
    <van-popup v-model:show="datePickerVisible" position="bottom" round>
      <van-date-picker v-model="datePickerValue" :title="datePickerTitle" :min-date="minDate" :max-date="maxDate"
        @confirm="handleDateConfirm" @cancel="datePickerVisible = false" />
    </van-popup>

    <!-- 用户导入 -->
    <van-popup v-model:show="upload.open" position="bottom" round :style="{ height: '70%' }" @closed="closeImport">
      <div class="form-panel">
        <div class="panel-header">
          <h3 class="panel-title">{{ upload.title }}</h3>
          <span class="panel-action" @click="upload.open = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="panel-body">
          <div class="import-body">
            <input ref="fileInputRef" class="native-file-input" type="file" accept=".xls,.xlsx"
              @change="handleNativeFileChange" />
            <van-button icon="plus" type="primary" round size="small" @click="chooseImportFile">选择文件</van-button>
            <div v-if="upload.fileName" class="import-file">
              <van-icon name="description" />
              <span class="import-file-name">{{ upload.fileName }}</span>
              <span class="import-file-remove" @click="clearImportFile">
                <van-icon name="cross" />
              </span>
            </div>
            <p class="import-tip">仅允许导入 xls、xlsx 格式文件。</p>
            <van-checkbox v-model="upload.updateSupport" shape="square" class="import-checkbox">
              是否更新已经存在的用户数据
            </van-checkbox>
            <span class="import-template" @click="importTemplate">下载模板</span>
          </div>
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="upload.open = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="upload.isUploading" @click="submitFileForm">
            确定
          </van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script>
import { defineComponent } from 'vue'

/** 部门树节点：递归渲染部门列表，命中搜索词或含命中子节点时展示 */
const DeptTreeNode = defineComponent({
  name: 'DeptTreeNode',
  props: {
    nodes: { type: Array, default: () => [] },
    filterText: { type: String, default: '' },
    selectedId: { type: [String, Number], default: undefined },
    parentHit: { type: Boolean, default: false }
  },
  emits: ['select'],
  setup(props, { emit }) {
    const isExpanded = (node) => {
      if (props.filterText) return true
      return node.expanded !== false
    }
    /** 命中搜索词，或子节点中含命中项 */
    const matches = (node) => {
      const keyword = (props.filterText || '').trim()
      if (!keyword) return true
      if (node.label && node.label.indexOf(keyword) !== -1) return true
      return (node.children || []).some(child => matches(child))
    }
    const handleSelect = (node) => {
      emit('select', node)
    }
    return { isExpanded, matches, handleSelect }
  },
  template: `
    <div class="dept-node">
      <template v-for="node in nodes" :key="node.id">
        <div v-if="parentHit || matches(node)" class="dept-node-item">
          <div class="dept-node-row" :class="{ active: selectedId === node.id }" @click="handleSelect(node)">
            <van-icon :name="node.children && node.children.length ? 'cluster-o' : 'label-o'" class="dept-node-icon" />
            <span class="dept-node-title">{{ node.label }}</span>
            <van-icon v-if="selectedId === node.id" name="success" class="dept-node-check" />
          </div>
          <div v-if="node.children && node.children.length && isExpanded(node)" class="dept-node-children">
            <dept-tree-node :nodes="node.children" :filter-text="parentHit ? '' : filterText" :selected-id="selectedId"
              @select="handleSelect" />
          </div>
        </div>
      </template>
    </div>
  `
})

export default {
  name: 'MobileUser',
  components: { DeptTreeNode }
}
</script>

<script setup>
import { ref, reactive, computed, getCurrentInstance, onMounted, toRefs } from 'vue'
import { showToast, showSuccessToast, showFailToast, showConfirmDialog } from 'vant'
import { getToken } from '@/utils/auth'
import {
  changeUserStatus, listUser, resetUserPwd, delUser, getUser, updateUser, addUser,
  deptTreeSelect, getAuthRole, updateAuthRole
} from '@/api/system/user'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()
const { sys_user_sex } = proxy.useDict('sys_user_sex')

/** 账号状态：0正常 1停用 2待审核 */
const userStatusOptions = [
  { label: '正常', value: '0' },
  { label: '停用', value: '1' },
  { label: '待审核', value: '2' }
]

/** 表单校验规则（与电脑版保持一致） */
const userNameRules = [
  { required: true, message: '用户名称不能为空' },
  { pattern: /^.{2,20}$/, message: '用户名称长度必须介于 2 和 20 之间' }
]
const passwordRules = [
  { required: true, message: '用户密码不能为空' },
  { pattern: /^.{5,20}$/, message: '用户密码长度必须介于 5 和 20 之间' },
  { pattern: /^[^<>"'|\\]+$/, message: '不能包含非法字符' }
]
const phonenumberRules = [
  { pattern: /^1[3|4|5|6|7|8|9][0-9]\d{8}$/, message: '请输入正确的手机号码' }
]
const emailRules = [
  { pattern: /^[\w.%+-]+@[\w-]+(\.[\w-]+)+$/, message: '请输入正确的邮箱地址' }
]

const userList = ref([])
const open = ref(false)
const loading = ref(true)
const refreshing = ref(false)
const saving = ref(false)
const selectedRows = ref([])
const total = ref(0)
const title = ref('')
const dateRange = ref([])
const deptName = ref('')
const formDeptName = ref('')
const deptOptions = ref([])
const enabledDeptOptions = ref([])
const deptLoading = ref(false)
const initPassword = ref(undefined)
const postOptions = ref([])
const roleOptions = ref([])
const userFormRef = ref(null)
const fileInputRef = ref(null)

// 弹层显隐
const deptDrawerVisible = ref(false)
const formDeptVisible = ref(false)
const formDeptTarget = ref('deptId')
const sexPickerVisible = ref(false)
const multiPickerVisible = ref(false)
const multiPickerTarget = ref('post')
const multiPickerValue = ref([])
const resetPwdVisible = ref(false)
const resetPwdPassword = ref('')
const resetPwdSaving = ref(false)
const resetPwdUser = ref({})
const resetPwdFormRef = ref(null)
const authRoleVisible = ref(false)
const authRoleList = ref([])
const authRoleIds = ref([])
const authRoleForm = ref({})
const authRoleSaving = ref(false)
const datePickerVisible = ref(false)
const datePickerTarget = ref('start')
const datePickerValue = ref([])
const minDate = new Date(2020, 0, 1)
const maxDate = new Date(2030, 11, 31)

/*** 用户导入参数 */
const upload = reactive({
  open: false,
  title: '',
  isUploading: false,
  updateSupport: false,
  fileName: '',
  file: null,
  headers: { Authorization: 'Bearer ' + getToken() },
  url: import.meta.env.VITE_APP_BASE_API + '/system/user/importData'
})

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 15,
    userName: undefined,
    phonenumber: undefined,
    status: undefined,
    deptId: undefined
  },
  form: {}
})

const { queryParams, form } = toRefs(data)

const hasMore = computed(() => userList.value.length < total.value)

const deptFilterText = computed(() => {
  if (!queryParams.value.deptId) return '全部部门'
  const node = findDeptNode(deptOptions.value, queryParams.value.deptId)
  return node ? node.label : '已选部门'
})

const formDeptLabel = computed(() => getDeptLabel(form.value.deptId))
const formUnitLabel = computed(() => getDeptLabel(form.value.unitId))

const sexLabel = computed(() => {
  const dict = sys_user_sex.value.find(item => item.value === form.value.sex)
  return dict ? dict.label : ''
})

const postLabel = computed(() => getMultiLabel(postOptions.value, form.value.postIds, 'postName'))
const roleLabel = computed(() => getMultiLabel(roleOptions.value, form.value.roleIds, 'roleName'))

const sexColumns = computed(() => sys_user_sex.value.map(dict => ({ text: dict.label, value: dict.value })))

const multiPickerOptions = computed(() => multiPickerTarget.value === 'post' ? postOptions.value : roleOptions.value)
const multiPickerLabelKey = computed(() => multiPickerTarget.value === 'post' ? 'postName' : 'roleName')

const datePickerTitle = computed(() => datePickerTarget.value === 'start' ? '选择开始日期' : '选择结束日期')

/** 查询用户列表 */
function getList() {
  loading.value = true
  listUser(proxy.addDateRange(queryParams.value, dateRange.value)).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    userList.value = queryParams.value.pageNum === 1 ? rows : [...userList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 查询部门下拉树结构 */
function getDeptTree() {
  deptLoading.value = true
  deptTreeSelect().then(response => {
    const list = response.data || []
    deptOptions.value = list
    enabledDeptOptions.value = filterDisabledDept(JSON.parse(JSON.stringify(list)))
    deptLoading.value = false
  }).catch(() => {
    deptLoading.value = false
  })
}

/** 过滤禁用的部门 */
function filterDisabledDept(deptList) {
  return deptList.filter(dept => {
    if (dept.disabled) {
      return false
    }
    if (dept.children && dept.children.length) {
      dept.children = filterDisabledDept(dept.children)
    }
    return true
  })
}

/** 递归查找部门节点 */
function findDeptNode(list, id) {
  for (const node of list) {
    if (node.id === id) return node
    if (node.children && node.children.length) {
      const found = findDeptNode(node.children, id)
      if (found) return found
    }
  }
  return null
}

function getDeptLabel(id) {
  if (!id) return ''
  const node = findDeptNode(enabledDeptOptions.value, id) || findDeptNode(deptOptions.value, id)
  return node ? node.label : ''
}

function getMultiLabel(options, ids, labelKey) {
  if (!ids || ids.length === 0) return ''
  const names = options.filter(item => ids.indexOf(item.id) > -1).map(item => item[labelKey])
  return names.join('、')
}

/** 部门树节点单击：筛选用户列表 */
function handleNodeClick(node) {
  queryParams.value.deptId = node.id
  deptDrawerVisible.value = false
  handleQuery()
}

/** 抽屉关闭后清空搜索词，列表数据由 @closed 刷新 */
function handleDeptDrawerClosed() {
  deptName.value = ''
  getList()
}

/** 重置部门筛选 */
function resetDeptFilter() {
  queryParams.value.deptId = undefined
  deptName.value = ''
  deptDrawerVisible.value = false
  handleQuery()
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  selectedRows.value = []
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  dateRange.value = []
  queryParams.value.pageNum = 1
  queryParams.value.userName = undefined
  queryParams.value.phonenumber = undefined
  queryParams.value.status = undefined
  queryParams.value.deptId = undefined
  deptName.value = ''
  selectedRows.value = []
  getList()
}

/** 状态筛选 */
function setStatus(status) {
  queryParams.value.status = status
  handleQuery()
}

function loadMore() {
  queryParams.value.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  queryParams.value.pageNum = 1
  selectedRows.value = []
  getList()
}

function isSelected(user) {
  return selectedRows.value.some(item => item.id === user.id)
}

/** 卡片点击：未勾选时直接进入修改，已勾选时切换勾选状态（供批量删除） */
function handleCardClick(user) {
  if (selectedRows.value.length === 0) {
    handleUpdate(user)
    return
  }
  toggleSelect(user)
}

function toggleSelect(user) {
  const index = selectedRows.value.findIndex(item => item.id === user.id)
  if (index > -1) {
    selectedRows.value.splice(index, 1)
  } else {
    selectedRows.value.push(user)
  }
}

function clearSelection() {
  selectedRows.value = []
}

function statusLabel(value) {
  const dict = userStatusOptions.find(item => item.value === value)
  return dict ? dict.label : '未知'
}

function getDeptName(user) {
  if (user.dept && user.dept.deptName) return user.dept.deptName
  return '未分配部门'
}

/** 用户状态修改 */
function handleStatusChange(row, status) {
  const text = status === '0' ? '启用' : '停用'
  showConfirmDialog({
    title: '状态确认',
    message: '确认要"' + text + '""' + row.userName + '"用户吗?'
  }).then(() => {
    return changeUserStatus(row.id, status)
  }).then(() => {
    showSuccessToast(text + '成功')
    getList()
  }).catch(() => {})
}

/** 待审核用户通过（置为正常） */
function handleAuditPass(row) {
  showConfirmDialog({
    title: '审核确认',
    message: '确认通过用户"' + row.userName + '"的注册审核吗？'
  }).then(() => {
    return changeUserStatus(row.id, '0')
  }).then(() => {
    showSuccessToast('审核通过')
    getList()
  }).catch(() => {})
}

/** 删除按钮操作 */
function handleDelete(row) {
  const targetRows = row ? [row] : selectedRows.value
  if (targetRows.length === 0) {
    showToast('请选择要删除的用户数据')
    return
  }
  const userIds = targetRows.map(item => item.id).join(',')
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除用户编号为"' + userIds + '"的数据项？'
  }).then(() => {
    return delUser(userIds)
  }).then(() => {
    showSuccessToast('删除成功')
    selectedRows.value = []
    getList()
  }).catch(() => {})
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download('system/user/export', {
    ...queryParams.value
  }, `user_${new Date().getTime()}.xlsx`)
}

/** 打开部门 / 单位选择抽屉 */
function openFormDeptPicker(target) {
  formDeptTarget.value = target
  formDeptName.value = ''
  formDeptVisible.value = true
}

/** 表单内部门选择 */
function handleFormDeptSelect(node) {
  form.value[formDeptTarget.value] = node.id
  formDeptVisible.value = false
}

/** 性别选择 */
function handleSexConfirm({ selectedValues }) {
  form.value.sex = selectedValues[0]
  sexPickerVisible.value = false
}

/** 打开岗位 / 角色多选 */
function openMultiPicker(target) {
  multiPickerTarget.value = target
  const current = target === 'post' ? form.value.postIds : form.value.roleIds
  multiPickerValue.value = current ? [...current] : []
  multiPickerVisible.value = true
}

function toggleMultiPickerItem(id) {
  const option = multiPickerOptions.value.find(item => item.id === id)
  if (option && option.status == 1) {
    showToast('该数据已停用，不可选择')
    return
  }
  const index = multiPickerValue.value.indexOf(id)
  if (index > -1) {
    multiPickerValue.value.splice(index, 1)
  } else {
    multiPickerValue.value.push(id)
  }
}

function confirmMultiPicker() {
  if (multiPickerTarget.value === 'post') {
    form.value.postIds = [...multiPickerValue.value]
  } else {
    form.value.roleIds = [...multiPickerValue.value]
  }
  multiPickerVisible.value = false
}

/** 重置操作表单 */
function reset() {
  form.value = {
    id: undefined,
    deptId: undefined,
    unitId: undefined,
    userName: undefined,
    nickName: undefined,
    password: undefined,
    phonenumber: undefined,
    email: undefined,
    sex: undefined,
    status: '0',
    remark: undefined,
    postIds: [],
    roleIds: []
  }
  userFormRef.value && userFormRef.value.resetValidation()
}

/** 取消按钮 */
function cancel() {
  open.value = false
}

/** 表单弹层关闭后取消选中并刷新背后数据 */
function handleFormClosed() {
  reset()
  selectedRows.value = []
  getList()
}

/** 查询角色和岗位列表 */
function getRoleAndPost() {
  getUser().then(response => {
    postOptions.value = response.posts || []
    roleOptions.value = response.roles || []
  })
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  title.value = '添加用户'
  open.value = true
  form.value.password = initPassword.value
}

/** 修改按钮操作 */
function handleUpdate(row) {
  const userId = row ? row.id : (selectedRows.value.length === 1 ? selectedRows.value[0].id : undefined)
  if (!userId) {
    showToast('请选择一条用户数据')
    return
  }
  reset()
  getUser(userId).then(response => {
    form.value = response.data
    postOptions.value = response.posts || []
    roleOptions.value = response.roles || []
    form.value.postIds = response.postIds || []
    form.value.roleIds = response.roleIds || []
    title.value = '修改用户'
    open.value = true
    form.value.password = ''
  }).catch(() => {
    showToast('用户数据加载失败')
  })
}

/** 提交按钮 */
function submitForm() {
  userFormRef.value.validate().then(() => {
    saving.value = true
    const request = form.value.id != undefined ? updateUser(form.value) : addUser(form.value)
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

/** 重置密码按钮操作 */
function handleResetPwd(row) {
  const target = row || (selectedRows.value.length === 1 ? selectedRows.value[0] : undefined)
  if (!target) {
    showToast('请选择一条用户数据')
    return
  }
  resetPwdUser.value = target
  resetPwdPassword.value = ''
  resetPwdVisible.value = true
}

function submitResetPwd() {
  resetPwdFormRef.value.validate().then(() => {
    resetPwdSaving.value = true
    resetUserPwd(resetPwdUser.value.id, resetPwdPassword.value).then(() => {
      showSuccessToast('修改成功，新密码是：' + resetPwdPassword.value)
      resetPwdVisible.value = false
    }).catch(() => {
      showFailToast('密码重置失败')
    }).finally(() => {
      resetPwdSaving.value = false
    })
  }).catch(() => {
    showToast('请完善密码信息')
  })
}

/** 重置密码弹层关闭后清空输入并刷新背后数据 */
function handleResetPwdClosed() {
  resetPwdPassword.value = ''
  resetPwdSaving.value = false
  getList()
}

/** 分配角色弹层关闭后刷新背后数据 */
function handleAuthRoleClosed() {
  authRoleSaving.value = false
  selectedRows.value = []
  getList()
}

/** 分配角色按钮操作 */
function handleAuthRole(row) {
  const target = row || (selectedRows.value.length === 1 ? selectedRows.value[0] : undefined)
  if (!target) {
    showToast('请选择一条用户数据')
    return
  }
  getAuthRole(target.id).then(response => {
    authRoleForm.value = response.user || {}
    authRoleList.value = response.roles || []
    authRoleIds.value = authRoleList.value.filter(role => role.flag).map(role => role.id)
    authRoleVisible.value = true
  }).catch(() => {
    showToast('角色数据加载失败')
  })
}

function toggleAuthRole(role) {
  if (role.status != '0') {
    showToast('该角色已停用，不可分配')
    return
  }
  const index = authRoleIds.value.indexOf(role.id)
  if (index > -1) {
    authRoleIds.value.splice(index, 1)
  } else {
    authRoleIds.value.push(role.id)
  }
}

function submitAuthRole() {
  const userId = authRoleForm.value.id
  const rIds = authRoleIds.value.join(',')
  authRoleSaving.value = true
  updateAuthRole({ id: userId, roleIds: rIds }).then(() => {
    showSuccessToast('授权成功')
    authRoleVisible.value = false
    getList()
  }).catch(() => {
    showFailToast('授权失败')
  }).finally(() => {
    authRoleSaving.value = false
  })
}

/** 创建时间选择 */
function openDatePicker(target) {
  datePickerTarget.value = target
  const current = dateRange.value[target === 'start' ? 0 : 1]
  datePickerValue.value = current ? current.split('-') : ['2024', '01', '01']
  datePickerVisible.value = true
}

function handleDateConfirm({ selectedValues }) {
  const value = selectedValues.join('-')
  const next = [...dateRange.value]
  next[datePickerTarget.value === 'start' ? 0 : 1] = value
  dateRange.value = next
  datePickerVisible.value = false
}

/** 导入按钮操作 */
function handleImport() {
  upload.title = '用户导入'
  upload.open = true
  upload.isUploading = false
  upload.fileName = ''
  upload.file = null
}

/** 下载模板操作 */
function importTemplate() {
  proxy.download('system/user/importTemplate', {}, `user_template_${new Date().getTime()}.xlsx`)
}

/** 唤起系统文件选择 */
function chooseImportFile() {
  if (upload.isUploading) return
  const input = fileInputRef.value
  if (!input) {
    showToast('文件选择组件未就绪，请重新打开')
    return
  }
  input.value = ''
  input.click()
}

/** 校验并记录所选文件 */
function handleNativeFileChange(event) {
  const file = event.target.files && event.target.files[0]
  if (!file) return
  const name = (file.name || '').toLowerCase()
  if (!name.endsWith('.xls') && !name.endsWith('.xlsx')) {
    showToast('请选择后缀为 "xls"或"xlsx"的文件')
    event.target.value = ''
    return
  }
  upload.file = file
  upload.fileName = file.name
}

/** 清除所选文件 */
function clearImportFile() {
  upload.file = null
  upload.fileName = ''
  if (fileInputRef.value) {
    fileInputRef.value.value = ''
  }
}

/** 关闭导入弹层 */
function closeImport() {
  upload.file = null
  upload.fileName = ''
  upload.isUploading = false
  if (fileInputRef.value) {
    fileInputRef.value.value = ''
  }
}

/** 提交上传文件：沿用电脑版同一上传地址与请求头 */
function submitFileForm() {
  if (!upload.file) {
    showToast('请选择后缀为 "xls"或"xlsx"的文件')
    return
  }
  upload.isUploading = true
  const formData = new FormData()
  formData.append('file', upload.file)
  formData.append('updateSupport', upload.updateSupport ? 1 : 0)
  const xhr = new XMLHttpRequest()
  xhr.open('post', upload.url + '?updateSupport=' + (upload.updateSupport ? 1 : 0), true)
  Object.keys(upload.headers).forEach(key => {
    xhr.setRequestHeader(key, upload.headers[key])
  })
  xhr.onload = () => {
    upload.isUploading = false
    let result = {}
    try {
      result = JSON.parse(xhr.responseText)
    } catch (e) {
      result = {}
    }
    if (result.code === 200) {
      showSuccessToast(result.msg || '导入成功')
      upload.open = false
    } else {
      showToast(result.msg || '导入失败，请检查文件内容')
    }
  }
  xhr.onerror = () => {
    upload.isUploading = false
    showToast('导入失败，请检查网络后重试')
  }
  xhr.send(formData)
}

onMounted(() => {
  getDeptTree()
  getList()
  getRoleAndPost()
  proxy.getConfigKey('sys.user.initPassword').then(response => {
    initPassword.value = response.msg
  })
})
</script>

<style lang="scss" scoped>
.user-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

.header-action {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 40px;
  min-height: 44px;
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

  .range-field {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 6px 0;
    min-width: 0;

    .range-label {
      flex-shrink: 0;
      font-size: 14px;
      color: #64748B;
    }

    .range-inputs {
      flex: 1;
      min-width: 0;
      display: flex;
      align-items: center;
      gap: 6px;
    }

    .range-cell {
      flex: 1;
      min-width: 0;
      display: flex;
      align-items: center;
      justify-content: center;
      min-height: 44px;
      padding: 0 8px;
      background: #F8FAFC;
      border-radius: 10px;
      font-size: 13px;
      color: #0F172A;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }

    .range-separator {
      color: #94A3B8;
    }
  }

  .dept-filter {
    display: flex;
    align-items: center;
    gap: 6px;
    min-height: 44px;
    padding: 0 12px;
    margin-top: 4px;
    border-radius: 10px;
    background: #F8FAFC;
    font-size: 13px;
    color: #64748B;

    .dept-filter-text {
      flex: 1;
      min-width: 0;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }

    &.active {
      color: #3B82F6;
      background: #EFF6FF;
    }
  }

  .search-btn {
    min-height: 44px;
    margin-top: 8px;
  }

  .reset-btn {
    min-height: 44px;
    margin-top: 8px;
    margin-left: 0;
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

.list-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 0 2px 10px;

  .toolbar-tip {
    font-size: 12px;
    color: #94A3B8;
  }

  .toolbar-actions {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-wrap: wrap;
    justify-content: flex-end;
  }

  .toolbar-btn {
    display: inline-flex;
    align-items: center;
    min-height: 32px;
    padding: 0 10px;
    border-radius: 16px;
    background: #fff;
    font-size: 12px;
    color: #64748B;

    &.primary {
      color: #3B82F6;
      background: #EFF6FF;
    }

    &.danger {
      color: #EF4444;
      background: #FEF2F2;
    }

    &.disabled {
      opacity: 0.45;
    }
  }
}

.user-list {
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

.user-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  border: 1px solid transparent;
  transition: border-color 0.2s;

  &.selected {
    border-color: #3B82F6;
  }

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;

    .user-name {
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

    .pick-hint {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      min-height: 24px;
      color: #3B82F6;
    }
  }

  .card-actions {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    gap: 8px;
    margin-top: 6px;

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

.form-panel.simple-panel {
  height: auto;
}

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
  }

  .plain-form {
    margin-top: 10px;
  }

  .import-body {
    padding: 16px;
    background: #fff;
    border-radius: 16px;
    margin: 0 12px;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 12px;

    .native-file-input {
      display: none;
    }

    .import-file {
      display: flex;
      align-items: center;
      gap: 8px;
      width: 100%;
      min-width: 0;
      padding: 10px 12px;
      background: #F8FAFC;
      border-radius: 10px;
      font-size: 13px;
      color: #3B82F6;

      .import-file-name {
        flex: 1;
        min-width: 0;
        overflow: hidden;
        white-space: nowrap;
        text-overflow: ellipsis;
        color: #334155;
      }

      .import-file-remove {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        min-width: 32px;
        min-height: 32px;
        color: #94A3B8;
      }
    }

    .import-tip {
      margin: 0;
      font-size: 12px;
      color: #94A3B8;
    }

    .import-checkbox {
      font-size: 13px;
      color: #334155;
    }

    .import-template {
      display: inline-flex;
      align-items: center;
      min-height: 44px;
      font-size: 13px;
      color: #3B82F6;
    }
  }
}

/* 部门树抽屉 */
.dept-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .dept-search {
    padding: 8px 12px;
    background: #fff;
    flex-shrink: 0;

    .search-field {
      padding: 6px 0;
      background: transparent;
    }
  }

  .dept-tree {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 8px 10px;

    .list-loading {
      display: flex;
      justify-content: center;
      padding: 24px 0;
    }
  }
}

.pick-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.pick-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 8px 0 12px;

  .pick-section-title {
    padding: 12px 16px 6px;
    font-size: 13px;
    font-weight: 600;
    color: #64748B;
  }
}
</style>

<style lang="scss">
/* 部门树节点（递归组件，需非 scoped 样式以作用到子层） */
.dept-node {
  .dept-node-row {
    display: flex;
    align-items: center;
    gap: 8px;
    min-height: 44px;
    padding: 0 12px;
    border-radius: 10px;
    background: #fff;
    margin-bottom: 6px;
    font-size: 14px;
    color: #1E293B;

    &:active {
      background-color: #F1F5F9;
    }

    &.active {
      background: #EFF6FF;
      color: #3B82F6;
      font-weight: 600;
    }

    .dept-node-icon {
      flex-shrink: 0;
      font-size: 15px;
      color: #3B82F6;
    }

    .dept-node-title {
      flex: 1;
      min-width: 0;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }

    .dept-node-check {
      flex-shrink: 0;
      color: #3B82F6;
    }
  }

  .dept-node-children {
    padding-left: 12px;
  }
}
</style>
