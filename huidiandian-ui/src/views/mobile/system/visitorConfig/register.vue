<template>
  <div class="visitor-register-page">
    <mobile-page-header title="自定义注册">
      <template #right>
        <span v-hasPermi="['system:visitorRegister:add']" class="header-action" @click="handleAdd">
          <van-icon name="plus" size="18" />
        </span>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <!-- 查询条件 -->
      <div class="search-box">
        <van-field v-model="queryParams.configName" label="名称" placeholder="请输入名称" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <van-field v-model="queryParams.pageCode" label="页面英文名" placeholder="请输入页面英文名" clearable
          class="search-field" @keyup.enter="handleQuery" />
        <div class="status-chips">
          <span class="chip" :class="{ active: queryParams.status === undefined }" @click="setStatus(undefined)">全部</span>
          <span class="chip" :class="{ active: queryParams.status === '0' }" @click="setStatus('0')">正常</span>
          <span class="chip" :class="{ active: queryParams.status === '1' }" @click="setStatus('1')">停用</span>
        </div>
        <div class="search-actions">
          <van-button round type="primary" class="search-btn" @click="handleQuery">查询</van-button>
          <van-button round plain class="search-btn" @click="resetQuery">重置</van-button>
        </div>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="register-list">
          <div v-for="row in dataList" :key="row.id" class="register-card">
            <div class="card-head">
              <span class="card-title" @click="handleUpdate(row)">{{ row.configName }}</span>
              <van-tag plain :type="row.status === '0' ? 'success' : 'danger'">
                {{ row.status === '0' ? '正常' : '停用' }}
              </van-tag>
            </div>
            <div class="card-row">
              <span class="row-label">页面英文名</span>
              <span class="row-value">{{ row.pageCode || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="row-label">访问路径</span>
              <span class="row-value">/register/{{ row.pageCode }}</span>
            </div>
            <div class="card-row">
              <span class="row-label">部门</span>
              <span class="row-value">{{ row.deptName || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="row-label">资源模块</span>
              <span class="row-value">{{ row.modelName || '未关联' }}</span>
            </div>
            <div class="card-actions">
              <van-button v-hasPermi="['system:visitorRegister:edit']" size="small" round plain type="primary"
                class="card-btn" @click="handleUpdate(row)">修改</van-button>
              <van-button size="small" round plain type="primary" class="card-btn" :loading="generatingId === row.id"
                @click="handleGenerate(row)">生成</van-button>
              <van-button v-hasPermi="['system:visitorRegister:remove']" size="small" round plain type="danger"
                class="card-btn" @click="handleDelete(row)">删除</van-button>
              <van-popover v-if="getMoreActions(row).length" :show="moreRowId === row.id" :actions="getMoreActions(row)"
                placement="top-end" @update:show="(v) => (moreRowId = v ? row.id : null)"
                @select="(action) => handleMoreSelect(action, row)">
                <template #reference>
                  <van-button size="small" round class="card-btn">
                    更多操作<van-icon name="arrow-down" size="12" />
                  </van-button>
                </template>
              </van-popover>
            </div>
          </div>
          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && dataList.length === 0" description="暂无自定义注册配置" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 新增 / 修改自定义注册 -->
    <van-popup v-model:show="open" position="bottom" round :style="{ height: '90%' }" @closed="handleFormClosed">
      <div class="form-panel">
        <div class="panel-header">
          <h3 class="panel-title">{{ title }}</h3>
          <span class="panel-action" @click="open = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-form ref="formRef" :scroll-to-error="false">
            <!-- 基本信息 -->
            <div class="form-section">
              <div class="section-title">基本信息</div>
              <van-cell-group :border="false">
                <van-field v-model="form.configName" label="名称" placeholder="请输入名称" maxlength="100" required
                  :rules="configNameRules" />
                <van-field label="状态">
                  <template #input>
                    <van-radio-group v-model="form.status" direction="horizontal" class="radio-group">
                      <van-radio name="0">正常</van-radio>
                      <van-radio name="1">停用</van-radio>
                    </van-radio-group>
                  </template>
                </van-field>
                <van-field v-model="form.pageCode" label="页面英文名" placeholder="如 partner_apply" maxlength="64"
                  :disabled="!!form.id" required :rules="pageCodeRules" @blur="onPageCodeBlur" />
              </van-cell-group>
              <div class="cfg-tip">
                唯一标识，小写字母开头，仅含小写字母/数字/下划线；保存后点「生成」，访问 /register/{{ form.pageCode ||
                  'xxx' }}
              </div>
            </div>

            <!-- 注册校验 -->
            <div class="form-section">
              <div class="section-title">注册校验</div>
              <van-cell-group :border="false">
                <van-field label="用户审核">
                  <template #input>
                    <van-radio-group v-model="form.needAudit" direction="horizontal" class="radio-group">
                      <van-radio name="1">需要</van-radio>
                      <van-radio name="0">不需要</van-radio>
                    </van-radio-group>
                  </template>
                </van-field>
                <van-field label="手机验证码">
                  <template #input>
                    <van-radio-group v-model="form.smsEnabled" direction="horizontal" class="radio-group"
                      @change="onSmsEnabledChange">
                      <van-radio name="1">启用</van-radio>
                      <van-radio name="0">不启用</van-radio>
                    </van-radio-group>
                  </template>
                </van-field>
                <van-field label="图形验证码">
                  <template #input>
                    <van-radio-group v-model="form.captchaEnabled" direction="horizontal" class="radio-group">
                      <van-radio name="1">启用</van-radio>
                      <van-radio name="0">不启用</van-radio>
                    </van-radio-group>
                  </template>
                </van-field>
              </van-cell-group>
            </div>

            <!-- 组织与权限 -->
            <div class="form-section">
              <div class="section-title">组织与权限</div>
              <van-cell-group :border="false">
                <van-field readonly is-link label="部门" :model-value="deptLabel" placeholder="请选择部门" required
                  @click="deptDrawerVisible = true" />
                <van-field readonly is-link label="角色" :model-value="roleLabel" placeholder="请选择角色（不含超管）"
                  required @click="openRolePicker" />
              </van-cell-group>
            </div>

            <!-- 用户注册协议 -->
            <div class="form-section">
              <div class="section-title">用户注册协议</div>
              <div class="editor-wrap">
                <Editor v-model="form.agreementText" :min-height="200" />
              </div>
            </div>

            <!-- 业务关联 -->
            <van-collapse v-model="bizCollapseActive" class="form-section section-collapse">
              <van-collapse-item name="biz" title="业务关联"
                label="可选；不选资源模块则仅写入用户表，选择后同时写入业务表">
                <!-- 资源模块 -->
                <div class="block-panel">
                  <div class="block-toolbar">
                    <span class="block-title">资源模块</span>
                    <span class="block-action" :class="{ disabled: !!form.modelId }" @click="openModelPicker">添加模块</span>
                  </div>
                  <div v-if="modelRows.length" class="model-row">
                    <div class="model-info">
                      <span class="model-name">{{ modelRows[0].modelName }}</span>
                      <span class="model-table">{{ modelRows[0].tableName }}</span>
                    </div>
                    <span class="row-remove" @click="clearModel">移除</span>
                  </div>
                  <div v-else class="block-empty">未关联资源模块</div>
                  <div class="cfg-tip">仅允许关联 1 个业务主表</div>
                </div>

                <!-- 字段映射 -->
                <div class="block-panel">
                  <div class="block-toolbar">
                    <span class="block-title">字段映射</span>
                  </div>
                  <div class="toolbar-btns">
                    <van-button size="small" round plain type="primary" class="toolbar-btn" @click="addMappingRow">
                      添加映射
                    </van-button>
                    <van-button size="small" round plain class="toolbar-btn" @click="remapFromModel">重新自动映射</van-button>
                    <van-button v-if="!form.modelId && mappingRows.length === 0" size="small" round plain
                      class="toolbar-btn" @click="addDefaultMappings">填充默认账号字段</van-button>
                  </div>
                  <div class="mapping-list">
                    <div v-for="(row, index) in mappingRows" :key="index" class="mapping-card"
                      @click="openMappingEditor(index)">
                      <div class="mapping-head">
                        <span class="mapping-key">{{ row.formKey || '未命名字段' }}</span>
                        <span class="mapping-remove" @click.stop="removeMappingRow(index)">删除</span>
                      </div>
                      <div class="mapping-meta">
                        <span class="mapping-item">用户字段：{{ getUserFieldLabel(row.userField) || '未绑定' }}</span>
                        <span class="mapping-item">业务表字段：{{ row.bizColumn || '未绑定' }}</span>
                      </div>
                      <div class="mapping-tags">
                        <van-tag plain size="mini" :type="row.writeOnRegister ? 'primary' : 'default'">
                          注册写入{{ row.writeOnRegister ? '开' : '关' }}
                        </van-tag>
                        <van-tag plain size="mini" :type="row.syncOnBizUpdate ? 'success' : 'default'">
                          业务回写{{ row.syncOnBizUpdate ? '开' : '关' }}
                        </van-tag>
                      </div>
                    </div>
                    <van-empty v-if="mappingRows.length === 0" description="暂无字段映射" image-size="60" />
                  </div>
                  <div class="cfg-tip">不选资源模块：注册只写入用户表。业务回写仅在关联模块后生效（登录账号 / 密码禁止回写）</div>
                </div>
              </van-collapse-item>
            </van-collapse>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="open = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 部门选择抽屉 -->
    <van-popup v-model:show="deptDrawerVisible" position="left" :style="{ width: '78%' }">
      <div class="dept-panel">
        <div class="panel-header">
          <h3 class="panel-title">选择部门</h3>
          <span class="panel-action" @click="deptDrawerVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="dept-search">
          <van-field v-model="deptName" placeholder="请输入部门名称" clearable class="search-field" />
        </div>
        <div class="dept-tree">
          <van-empty v-if="deptOptions.length === 0" description="暂无部门数据" />
          <dept-tree-node v-else :nodes="deptOptions" :filter-text="deptName" :selected-id="form.deptId"
            @select="handleDeptSelect" />
        </div>
      </div>
    </van-popup>

    <!-- 角色多选 -->
    <van-popup v-model:show="rolePickerVisible" position="bottom" round :style="{ height: '70%' }">
      <div class="pick-panel">
        <div class="panel-header">
          <h3 class="panel-title">选择角色</h3>
          <span class="panel-action" @click="rolePickerVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="pick-body">
          <van-checkbox-group v-model="rolePickerValue">
            <van-cell-group :border="false">
              <van-cell v-for="role in roleOptions" :key="String(role.id)" :title="role.roleName"
                :label="role.roleKey || ''" clickable @click="toggleRolePick(role.id)">
                <template #right-icon>
                  <van-checkbox :name="String(role.id)" @click.stop />
                </template>
              </van-cell>
            </van-cell-group>
          </van-checkbox-group>
          <van-empty v-if="roleOptions.length === 0" description="暂无可选角色" />
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="rolePickerVisible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="confirmRolePick">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 选择资源模块 -->
    <van-popup v-model:show="modelPickerOpen" position="bottom" round :style="{ height: '80%' }">
      <div class="pick-panel">
        <div class="panel-header">
          <h3 class="panel-title">选择资源模块</h3>
          <span class="panel-action" @click="modelPickerOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="model-search">
          <van-field v-model="modelQuery.tableName" placeholder="请输入表名" clearable class="search-field"
            @keyup.enter="loadModels(true)" />
          <van-button size="small" round type="primary" class="model-search-btn" @click="loadModels(true)">查询</van-button>
        </div>
        <div class="pick-body">
          <van-cell-group :border="false">
            <van-cell v-for="model in modelList" :key="model.id" :title="model.moduleName || model.tableName"
              :label="model.tableName" clickable :class="{ picked: pickedModel && pickedModel.id === model.id }"
              @click="onModelPick(model)">
              <template #right-icon>
                <van-icon v-if="pickedModel && pickedModel.id === model.id" name="success" class="picked-icon" />
              </template>
            </van-cell>
          </van-cell-group>
          <van-loading v-if="modelLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!modelLoading && modelList.length === 0" description="暂无资源模块" />
          <div v-if="!modelLoading && modelList.length < modelTotal" class="load-more" @click="loadMoreModels">加载更多</div>
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="modelPickerOpen = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :disabled="!pickedModel" @click="confirmModel">
            确定
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 字段映射编辑 -->
    <van-popup v-model:show="mappingVisible" position="bottom" round :style="{ height: '72%' }">
      <div class="form-panel">
        <div class="panel-header">
          <h3 class="panel-title">字段映射</h3>
          <span class="panel-action" @click="mappingVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>
        <div class="panel-body">
          <div class="form-section">
            <van-cell-group :border="false">
              <van-field v-model="mappingForm.formKey" label="表单字段" placeholder="formKey" maxlength="64" />
              <van-field readonly is-link label="用户字段" :model-value="getUserFieldLabel(mappingForm.userField)"
                placeholder="可选" @click="userFieldPickerVisible = true" />
              <van-field v-model="mappingForm.bizColumn" label="业务表字段" placeholder="可选，可手填或选择" maxlength="64">
                <template #button>
                  <van-button size="mini" round plain type="primary" class="field-pick-btn"
                    @click="bizColumnPickerVisible = true">选择</van-button>
                </template>
              </van-field>
              <van-field label="注册写入">
                <template #input>
                  <van-switch v-model="mappingForm.writeOnRegister" size="20" />
                </template>
              </van-field>
              <van-field label="业务回写">
                <template #input>
                  <van-switch v-model="mappingForm.syncOnBizUpdate" size="20" :disabled="syncDisabled" />
                </template>
              </van-field>
            </van-cell-group>
            <div class="cfg-tip">业务回写仅在关联模块后生效（登录账号 / 密码禁止回写）</div>
          </div>
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="mappingVisible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="confirmMappingRow">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 用户字段选择 -->
    <van-popup v-model:show="userFieldPickerVisible" position="bottom" round>
      <van-picker title="用户字段" :columns="userFieldColumns" :model-value="mappingForm.userField"
        @confirm="onUserFieldConfirm" @cancel="userFieldPickerVisible = false" />
    </van-popup>

    <!-- 业务表字段选择 -->
    <van-popup v-model:show="bizColumnPickerVisible" position="bottom" round>
      <van-picker title="业务表字段" :columns="bizColumnColumns" :model-value="mappingForm.bizColumn"
        @confirm="onBizColumnConfirm" @cancel="bizColumnPickerVisible = false" />
    </van-popup>
  </div>
</template>

<script>
import { defineComponent } from 'vue'

/** 部门树节点：递归渲染部门，命中搜索词或含命中子节点时展示 */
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
    const matches = (node) => {
      const keyword = (props.filterText || '').trim()
      if (!keyword) return true
      if (node.label && node.label.indexOf(keyword) !== -1) return true
      return (node.children || []).some(child => matches(child))
    }
    const handleSelect = (node) => {
      emit('select', node)
    }
    return { matches, handleSelect }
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
          <div v-if="node.children && node.children.length" class="dept-node-children">
            <dept-tree-node :nodes="node.children" :filter-text="parentHit ? '' : filterText" :selected-id="selectedId"
              @select="handleSelect" />
          </div>
        </div>
      </template>
    </div>
  `
})

export default {
  name: 'MobileVisitorRegister',
  components: { DeptTreeNode }
}
</script>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import {
  listVisitorRegister, getVisitorRegister, addVisitorRegister, updateVisitorRegister,
  delVisitorRegister, checkVisitorRegisterPageCode, getVisitorRegisterConfigJson, generateVisitorRegister
} from '@/api/system/visitorRegister'
import { listModelTable, listModelColumnWithParam } from '@/api/lowCode/model'
import { deptTreeSelect } from '@/api/system/user'
import { listRole } from '@/api/system/role'
import { buildVisitorRegisterSfcTemplate, isFullRow } from '@/utils/sfcGenerator'
import { getAppPath } from '@/utils/huidiandian'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

/** 用户字段候选（与电脑版一致） */
const userFieldOptions = [
  { value: 'userName', label: '登录账号 userName' },
  { value: 'nickName', label: '昵称 nickName' },
  { value: 'password', label: '密码 password' },
  { value: 'phonenumber', label: '手机号 phonenumber' },
  { value: 'email', label: '邮箱 email' },
  { value: 'sex', label: '性别 sex' },
  { value: 'avatar', label: '头像 avatar' }
]

const configNameRules = [{ required: true, message: '名称不能为空' }]
const pageCodeRules = [
  { required: true, message: '页面英文名不能为空' },
  { pattern: /^[a-z][a-z0-9_]{1,63}$/, message: '须以小写字母开头，仅含小写字母/数字/下划线' }
]

const loading = ref(true)
const refreshing = ref(false)
const saving = ref(false)
const generatingId = ref(null)
const dataList = ref([])
const total = ref(0)
const pageSize = 10
const hasMore = computed(() => dataList.value.length < total.value)

const open = ref(false)
const title = ref('')
const formRef = ref(null)
const form = ref(resetForm())
const deptOptions = ref([])
const roleOptions = ref([])
const rolePickerVisible = ref(false)
const rolePickerValue = ref([])
const deptDrawerVisible = ref(false)
const deptName = ref('')
const bizColumns = ref([])
const mappingRows = ref([])
/** 业务关联折叠面板；空数组表示默认收缩 */
const bizCollapseActive = ref([])

const modelPickerOpen = ref(false)
const modelLoading = ref(false)
const modelList = ref([])
const modelTotal = ref(0)
const pickedModel = ref(null)

const mappingVisible = ref(false)
const mappingIndex = ref(-1)
const mappingForm = reactive({
  formKey: '',
  userField: '',
  bizColumn: '',
  writeOnRegister: true,
  syncOnBizUpdate: false
})
const userFieldPickerVisible = ref(false)
const bizColumnPickerVisible = ref(false)

const queryParams = reactive({
  pageNum: 1,
  pageSize,
  configName: undefined,
  pageCode: undefined,
  status: undefined
})

const modelQuery = reactive({
  page: 1,
  size: 10,
  tableName: undefined
})

const deptLabel = computed(() => findDeptLabel(deptOptions.value, form.value.deptId))

const roleLabel = computed(() => {
  const list = form.value.roleIdList || []
  return list.map(id => {
    const role = roleOptions.value.find(r => String(r.id) === String(id))
    return role ? role.roleName : id
  }).join('、')
})

const modelRows = computed(() => {
  if (!form.value.modelId) return []
  return [{
    modelName: form.value.modelName || form.value.tableName,
    tableName: form.value.tableName
  }]
})

const syncDisabled = computed(() => mappingForm.userField === 'userName' || mappingForm.userField === 'password')

const userFieldColumns = computed(() => [
  { text: '不绑定', value: '' },
  ...userFieldOptions.map(item => ({ text: item.label, value: item.value }))
])

const bizColumnColumns = computed(() => [
  { text: '不绑定', value: '' },
  ...bizColumns.value.map(col => ({ text: col.columnComment || col.columnName, value: col.columnName }))
])

function resetForm() {
  return {
    id: undefined,
    configName: '',
    pageCode: '',
    needAudit: '0',
    smsEnabled: '0',
    captchaEnabled: '0',
    agreementText: '',
    deptId: undefined,
    roleIdList: [],
    modelId: undefined,
    modelName: '',
    tableName: '',
    pageId: undefined,
    status: '0',
    userLinkColumn: 'user_id'
  }
}

/* ------------------------- 列表 ------------------------- */

function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  listVisitorRegister(queryParams).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    dataList.value = reset ? rows : [...dataList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

function handleQuery() {
  getList(true)
}

function resetQuery() {
  queryParams.configName = undefined
  queryParams.pageCode = undefined
  queryParams.status = undefined
  getList(true)
}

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

/* ------------------------- 表单 ------------------------- */

function handleAdd() {
  form.value = resetForm()
  mappingRows.value = []
  bizColumns.value = []
  bizCollapseActive.value = []
  addDefaultMappings()
  title.value = '添加自定义注册'
  open.value = true
}

function handleUpdate(row) {
  if (!row || !row.id) return
  getVisitorRegister(row.id).then(res => {
    const data = res.data || {}
    form.value = {
      ...resetForm(),
      ...data,
      roleIdList: parseRoleIdList(data.roleIds),
      userLinkColumn: 'user_id'
    }
    const mapping = parseJsonObject(data.fieldMapping)
    form.value.userLinkColumn = mapping.userLinkColumn || 'user_id'
    mappingRows.value = (mapping.mappings || []).map(m => ({
      formKey: m.formKey || '',
      userField: m.userField || '',
      bizColumn: m.bizColumn || '',
      writeOnRegister: m.writeOnRegister !== false,
      syncOnBizUpdate: !!m.syncOnBizUpdate
    }))
    if (form.value.modelId) {
      loadBizColumns(form.value.modelId)
    } else {
      bizColumns.value = []
    }
    bizCollapseActive.value = []
    title.value = '修改自定义注册'
    open.value = true
  }).catch(() => {
    showToast('注册配置加载失败')
  })
}

/** 表单弹层关闭后刷新背后列表数据 */
function handleFormClosed() {
  mappingVisible.value = false
  mappingIndex.value = -1
  mappingRows.value = []
  bizColumns.value = []
  getList(true)
}

function submitForm() {
  formRef.value.validate().then(() => {
    if (!form.value.deptId) {
      showToast('部门不能为空')
      return
    }
    if (!form.value.roleIdList || form.value.roleIdList.length === 0) {
      showToast('至少选择一个角色')
      return
    }
    saving.value = true
    const payload = buildPayload()
    const req = form.value.id ? updateVisitorRegister(payload) : addVisitorRegister(payload)
    req.then(() => {
      showSuccessToast('保存成功')
      open.value = false
    }).catch(() => {
      showToast('保存失败')
    }).finally(() => {
      saving.value = false
    })
  }).catch(() => {})
}

function onPageCodeBlur() {
  const code = form.value.pageCode
  if (!code || !/^[a-z][a-z0-9_]{1,63}$/.test(code)) return
  checkVisitorRegisterPageCode(code, form.value.id).then(res => {
    if (res.data === false) {
      showToast('页面英文名已存在')
    }
  }).catch(() => {})
}

function buildPayload() {
  ensureAccountMappings()
  const colByName = {}
  ;(bizColumns.value || []).forEach(c => {
    if (c?.columnName) colByName[c.columnName] = c
  })
  const formFields = []
  const seen = new Set()
  mappingRows.value.forEach(m => {
    if (m.formKey && !seen.has(m.formKey)) {
      seen.add(m.formKey)
      const col = colByName[m.bizColumn] || colByName[m.formKey] || {}
      const componentType = m.componentType || col.componentType || null
      const accountLabel = formFieldLabel(m.formKey, m.userField)
      // 与 pc-form 一致：业务字段用 columnComment 文本，不用字段名
      const label = accountLabel || resolveColumnLabel(col, m.formKey) || m.formKey
      // 仅登录账号/密码/手机号始终必填；昵称/邮箱等跟模型 isRequired
      const required = isAlwaysRequiredAccount(m.formKey, m.userField)
        || col.isRequired === 1 || col.isRequired === '1' || col.isRequired === true
      formFields.push({
        key: m.formKey,
        label,
        columnComment: col.columnComment || label,
        component: (m.userField === 'password' || m.formKey === 'confirmPassword' || m.formKey === 'password')
          ? 'password'
          : (componentType === 'textarea' ? 'textarea' : 'input'),
        componentType: componentType,
        span: resolveFieldSpan(col, m.span),
        relate: col.relate || null,
        relateType: col.relateType || null,
        options: col.options || null,
        optionType: col.optionType || null,
        userField: m.userField || null,
        required: !!required,
        showOnForm: true
      })
    }
  })
  return {
    id: form.value.id,
    configName: form.value.configName,
    pageCode: form.value.pageCode,
    needAudit: form.value.needAudit,
    smsEnabled: form.value.smsEnabled,
    captchaEnabled: form.value.captchaEnabled,
    agreementText: form.value.agreementText,
    deptId: form.value.deptId,
    roleIds: JSON.stringify(form.value.roleIdList || []),
    modelId: form.value.modelId || null,
    tableName: form.value.tableName || null,
    status: form.value.status,
    fieldMapping: JSON.stringify({
      userLinkColumn: form.value.userLinkColumn || 'user_id',
      formFields,
      mappings: mappingRows.value.map(m => {
        const col = colByName[m.bizColumn] || colByName[m.formKey] || {}
        return {
          formKey: m.formKey,
          userField: m.userField || null,
          bizColumn: m.bizColumn || null,
          label: formFieldLabel(m.formKey, m.userField) || resolveColumnLabel(col, m.formKey) || m.formKey,
          componentType: m.componentType || col.componentType || null,
          span: resolveFieldSpan(col, m.span),
          options: col.options || null,
          optionType: col.optionType || null,
          isRequired: col.isRequired != null ? col.isRequired : null,
          writeOnRegister: !!m.writeOnRegister,
          syncOnBizUpdate: !!m.syncOnBizUpdate
        }
      })
    })
  }
}

/* ------------------------- 部门 / 角色 ------------------------- */

function findDeptLabel(nodes, id) {
  if (!id) return ''
  for (const node of nodes || []) {
    if (node.id === id) return node.label
    const hit = findDeptLabel(node.children, id)
    if (hit) return hit
  }
  return ''
}

function handleDeptSelect(node) {
  form.value.deptId = node.id
  deptDrawerVisible.value = false
}

function openRolePicker() {
  rolePickerValue.value = [...(form.value.roleIdList || [])]
  rolePickerVisible.value = true
}

function toggleRolePick(id) {
  const value = String(id)
  const index = rolePickerValue.value.indexOf(value)
  if (index > -1) {
    rolePickerValue.value.splice(index, 1)
  } else {
    rolePickerValue.value.push(value)
  }
}

function confirmRolePick() {
  form.value.roleIdList = [...rolePickerValue.value]
  rolePickerVisible.value = false
}

function loadOptions() {
  deptTreeSelect().then(res => {
    deptOptions.value = res.data || []
  }).catch(() => {
    deptOptions.value = []
  })
  listRole({ pageNum: 1, pageSize: 200, status: '0' }).then(res => {
    // 注册默认角色不允许选择超管（id=1 或 roleKey=admin）
    roleOptions.value = (res.rows || []).filter(r => String(r.id) !== '1' && r.roleKey !== 'admin')
  }).catch(() => {
    roleOptions.value = []
  })
}

/* ------------------------- 资源模块 / 字段映射 ------------------------- */

function addMappingRow() {
  mappingRows.value.push({
    formKey: '',
    userField: '',
    bizColumn: '',
    writeOnRegister: true,
    syncOnBizUpdate: false
  })
}

function removeMappingRow(index) {
  mappingRows.value.splice(index, 1)
}

function getUserFieldLabel(value) {
  const option = userFieldOptions.find(item => item.value === value)
  return option ? option.label : ''
}

function addDefaultMappings() {
  const rows = [
    { formKey: 'username', userField: 'userName', bizColumn: '', writeOnRegister: true, syncOnBizUpdate: false },
    { formKey: 'password', userField: 'password', bizColumn: '', writeOnRegister: true, syncOnBizUpdate: false },
    { formKey: 'confirmPassword', userField: '', bizColumn: '', writeOnRegister: false, syncOnBizUpdate: false }
  ]
  if (form.value.smsEnabled === '1') {
    rows.push({ formKey: 'phonenumber', userField: 'phonenumber', bizColumn: '', writeOnRegister: true, syncOnBizUpdate: false })
  }
  mappingRows.value = rows
}

function ensureAccountMappings() {
  const rows = [...mappingRows.value]
  const has = (pred) => rows.some(pred)
  if (!has(m => m.userField === 'userName' || m.formKey === 'username')) {
    rows.unshift({ formKey: 'username', userField: 'userName', bizColumn: '', writeOnRegister: true, syncOnBizUpdate: false })
  }
  if (!has(m => m.userField === 'password' || m.formKey === 'password')) {
    const idx = rows.findIndex(m => m.userField === 'userName' || m.formKey === 'username')
    rows.splice(idx >= 0 ? idx + 1 : 0, 0, {
      formKey: 'password', userField: 'password', bizColumn: '', writeOnRegister: true, syncOnBizUpdate: false
    })
  }
  if (!has(m => m.formKey === 'confirmPassword')) {
    const idx = rows.findIndex(m => m.userField === 'password' || m.formKey === 'password')
    rows.splice(idx >= 0 ? idx + 1 : rows.length, 0, {
      formKey: 'confirmPassword', userField: '', bizColumn: '', writeOnRegister: false, syncOnBizUpdate: false
    })
  }
  if (form.value.smsEnabled === '1' && !has(m => m.userField === 'phonenumber')) {
    rows.push({ formKey: 'phonenumber', userField: 'phonenumber', bizColumn: '', writeOnRegister: true, syncOnBizUpdate: false })
  }
  mappingRows.value = rows
}

function formFieldLabel(formKey, userField) {
  const map = {
    username: '用户名', password: '密码', confirmPassword: '确认密码',
    nickname: '昵称', phonenumber: '手机号', phone: '手机号',
    email: '邮箱', sex: '性别', avatar: '头像'
  }
  // 未知账号字段返回空，交给业务列 columnComment（与 pc-form 一致用文本注释）
  return map[formKey] || map[userField] || ''
}

/** 注册页始终必填的账号字段（不含昵称/邮箱等可选项） */
function isAlwaysRequiredAccount(formKey, userField) {
  if (formKey === 'confirmPassword' || formKey === 'username' || formKey === 'password') return true
  if (formKey === 'phonenumber' || formKey === 'phone') return true
  return userField === 'userName' || userField === 'password' || userField === 'phonenumber'
}

/** 解析业务列展示名：优先注释文本，不用字段名 */
function resolveColumnLabel(col, formKey) {
  const comment = col && String(col.columnComment || '').trim()
  if (comment) return comment
  return formKey || ''
}

/** 与 pc-form resolveFormItemSpan 一致 */
function resolveFieldSpan(col, spanOverride) {
  const meta = col || {}
  const t = meta.componentType || ''
  if (['input-relate', 'related', 'relate-user', 'relate-dept'].includes(t)) return 24
  if (meta.relate && String(meta.relate).trim()) return 24
  if (isFullRow(t)) return 24
  const raw = spanOverride != null && spanOverride !== '' ? spanOverride : meta.span
  if (raw != null && raw !== '') {
    const n = Number(raw)
    if (!Number.isNaN(n) && n > 0) return Math.min(24, Math.max(1, n))
  }
  return 12
}

function onSmsEnabledChange() {
  ensureAccountMappings()
}

function openMappingEditor(index) {
  const row = mappingRows.value[index] || {}
  mappingIndex.value = index
  mappingForm.formKey = row.formKey || ''
  mappingForm.userField = row.userField || ''
  mappingForm.bizColumn = row.bizColumn || ''
  mappingForm.writeOnRegister = row.writeOnRegister !== false
  mappingForm.syncOnBizUpdate = !!row.syncOnBizUpdate
  mappingVisible.value = true
}

function confirmMappingRow() {
  if (mappingIndex.value < 0) {
    mappingVisible.value = false
    return
  }
  mappingRows.value[mappingIndex.value] = {
    formKey: mappingForm.formKey,
    userField: mappingForm.userField,
    bizColumn: mappingForm.bizColumn,
    writeOnRegister: !!mappingForm.writeOnRegister,
    syncOnBizUpdate: !!mappingForm.syncOnBizUpdate
  }
  mappingVisible.value = false
}

function onUserFieldConfirm({ selectedValues }) {
  mappingForm.userField = selectedValues[0] || ''
  if (syncDisabled.value) {
    mappingForm.syncOnBizUpdate = false
  }
  userFieldPickerVisible.value = false
}

function onBizColumnConfirm({ selectedValues }) {
  mappingForm.bizColumn = selectedValues[0] || ''
  bizColumnPickerVisible.value = false
}

function remapFromModel() {
  if (!bizColumns.value.length) {
    showToast('暂无业务字段，请先选择资源模块')
    return
  }
  showConfirmDialog({
    title: '重新映射确认',
    message: '将按模块字段重新生成映射，当前手动调整会被覆盖，是否继续？'
  }).then(() => {
    autoMapFromColumns(bizColumns.value)
    showSuccessToast('已重新自动映射')
  }).catch(() => {})
}

/** 平台内置列，不参与自动映射 */
const SKIP_BIZ_COLS = new Set([
  'id', 'user_id', 'create_by', 'create_time', 'update_by', 'update_time',
  'del_flag', 'remark', 'dept_id', 'unit_id', 'tenant_id', 'version'
])

/**
 * 根据业务表字段自动生成映射：账号必备字段 + 可识别的业务列。
 * 标题类字段默认：初始化 userName（不回写）+ nickName（可回写）。
 */
function autoMapFromColumns(columns) {
  const cols = (columns || []).filter(c => c?.columnName && !SKIP_BIZ_COLS.has(String(c.columnName).toLowerCase()))
  const byName = (aliases) => {
    const set = aliases.map(a => a.toLowerCase())
    return cols.find(c => set.includes(String(c.columnName).toLowerCase()))
      || cols.find(c => {
        const comment = String(c.columnComment || '')
        return aliases.some(a => comment.includes(a))
      })
  }
  const titleCol = byName(['title', 'name', 'user_name', 'username', 'nick_name', 'nickname', '名称', '标题', '姓名'])
  const phoneCol = byName(['phonenumber', 'phone', 'mobile', 'tel', '手机', '电话'])
  const emailCol = byName(['email', 'mail', '邮箱'])
  const sexCol = byName(['sex', 'gender', '性别'])
  const avatarCol = byName(['avatar', '头像'])

  const rows = []
  const usedBiz = new Set()

  if (titleCol) {
    usedBiz.add(titleCol.columnName)
    rows.push({
      formKey: titleCol.columnName,
      userField: 'userName',
      bizColumn: titleCol.columnName,
      writeOnRegister: true,
      syncOnBizUpdate: false
    })
    rows.push({
      formKey: titleCol.columnName,
      userField: 'nickName',
      bizColumn: titleCol.columnName,
      writeOnRegister: true,
      syncOnBizUpdate: true
    })
  } else {
    rows.push({
      formKey: 'username',
      userField: 'userName',
      bizColumn: '',
      writeOnRegister: true,
      syncOnBizUpdate: false
    })
    rows.push({
      formKey: 'nickname',
      userField: 'nickName',
      bizColumn: '',
      writeOnRegister: true,
      syncOnBizUpdate: false
    })
  }

  rows.push({
    formKey: 'password',
    userField: 'password',
    bizColumn: '',
    writeOnRegister: true,
    syncOnBizUpdate: false
  })
  rows.push({
    formKey: 'confirmPassword',
    userField: '',
    bizColumn: '',
    writeOnRegister: false,
    syncOnBizUpdate: false
  })

  if (phoneCol) {
    usedBiz.add(phoneCol.columnName)
    rows.push({
      formKey: phoneCol.columnName,
      userField: 'phonenumber',
      bizColumn: phoneCol.columnName,
      writeOnRegister: true,
      syncOnBizUpdate: true
    })
  } else if (form.value.smsEnabled === '1') {
    rows.push({
      formKey: 'phonenumber',
      userField: 'phonenumber',
      bizColumn: '',
      writeOnRegister: true,
      syncOnBizUpdate: false
    })
  }
  if (emailCol) {
    usedBiz.add(emailCol.columnName)
    rows.push({
      formKey: emailCol.columnName,
      userField: 'email',
      bizColumn: emailCol.columnName,
      writeOnRegister: true,
      syncOnBizUpdate: true
    })
  }
  if (sexCol) {
    usedBiz.add(sexCol.columnName)
    rows.push({
      formKey: sexCol.columnName,
      userField: 'sex',
      bizColumn: sexCol.columnName,
      writeOnRegister: true,
      syncOnBizUpdate: true
    })
  }
  if (avatarCol) {
    usedBiz.add(avatarCol.columnName)
    rows.push({
      formKey: avatarCol.columnName,
      userField: 'avatar',
      bizColumn: avatarCol.columnName,
      writeOnRegister: true,
      syncOnBizUpdate: true
    })
  }

  // 其余业务列：仅写业务表，不绑用户字段，便于再手动挂映射
  cols.forEach(c => {
    if (usedBiz.has(c.columnName)) return
    rows.push({
      formKey: c.columnName,
      userField: '',
      bizColumn: c.columnName,
      writeOnRegister: true,
      syncOnBizUpdate: false
    })
  })

  // 关联列：业务表有 user_id 则沿用
  const link = (columns || []).find(c => String(c.columnName).toLowerCase() === 'user_id')
  form.value.userLinkColumn = link ? link.columnName : 'user_id'
  mappingRows.value = rows
}

function loadBizColumns(modelId, autoMap = false) {
  return listModelColumnWithParam({ tableId: modelId }).then(res => {
    const data = res.data
    bizColumns.value = data?.records || data || res.rows || []
    if (autoMap) {
      autoMapFromColumns(bizColumns.value)
      showSuccessToast('已根据模块字段自动生成映射，可继续手动调整')
    }
  }).catch(() => {
    bizColumns.value = []
  })
}

function openModelPicker() {
  if (form.value.modelId) {
    showToast('仅允许关联 1 个业务主表')
    return
  }
  pickedModel.value = null
  modelQuery.page = 1
  modelPickerOpen.value = true
  loadModels(true)
}

function loadModels(reset = false) {
  if (reset) {
    modelQuery.page = 1
  }
  modelLoading.value = true
  listModelTable(modelQuery).then(res => {
    const data = res.data || res
    const rows = data.records || data.rows || []
    modelTotal.value = Number(data.total || 0)
    modelList.value = reset ? rows : [...modelList.value, ...rows]
  }).catch(() => {
    if (reset) {
      modelList.value = []
      modelTotal.value = 0
    }
  }).finally(() => {
    modelLoading.value = false
  })
}

function loadMoreModels() {
  modelQuery.page++
  loadModels()
}

function onModelPick(model) {
  pickedModel.value = model
}

function confirmModel() {
  if (!pickedModel.value) return
  form.value.modelId = pickedModel.value.id
  form.value.tableName = pickedModel.value.tableName
  form.value.modelName = pickedModel.value.moduleName
  modelPickerOpen.value = false
  // 选完模块后先自动映射，再由用户手动调整
  loadBizColumns(form.value.modelId, true)
}

function clearModel() {
  form.value.modelId = undefined
  form.value.tableName = ''
  form.value.modelName = ''
  bizColumns.value = []
  form.value.userLinkColumn = 'user_id'
  // 移除模块后仅写用户表，恢复默认账号字段映射
  addDefaultMappings()
}

/* ------------------------- 生成 / 预览 / 删除 ------------------------- */

function parseJsonArray(val) {
  if (!val) return []
  if (Array.isArray(val)) return val
  try {
    const arr = JSON.parse(val)
    return Array.isArray(arr) ? arr : []
  } catch (e) {
    return []
  }
}

/** 角色 ID 统一为字符串，与 Long 转 String 序列化后的 option value 对齐，避免回显成裸 ID */
function parseRoleIdList(val) {
  return parseJsonArray(val)
    .map(id => (id == null || id === '' ? '' : String(id)))
    .filter(id => id !== '')
}

function parseJsonObject(val) {
  if (!val) return {}
  if (typeof val === 'object') return val
  try {
    return JSON.parse(val) || {}
  } catch (e) {
    return {}
  }
}

function doGenerate(id, pageCodeHint) {
  generatingId.value = id
  return getVisitorRegisterConfigJson(id).then(res => {
    const configJson = res.data
    const vueSource = buildVisitorRegisterSfcTemplate(configJson)
    return generateVisitorRegister(id, vueSource).then(genRes => ({ configJson, genRes }))
  }).then(({ configJson, genRes }) => {
    const code = pageCodeHint || configJson?.pageCode || form.value.pageCode || ''
    const newPageId = genRes?.data
    if (newPageId && form.value.id === id) {
      form.value.pageId = newPageId
    }
    showSuccessToast('生成注册页成功，编译完成后可访问 /register/' + code)
    getList(true)
  }).catch(() => {
    showToast('生成注册页失败')
  }).finally(() => {
    generatingId.value = null
  })
}

function handleGenerate(row) {
  if (!row?.id) return
  if (generatingId.value) {
    showToast('正在生成中，请稍候')
    return
  }
  showConfirmDialog({
    title: '生成确认',
    message: '将根据当前配置生成并发布注册页，是否继续？'
  }).then(() => {
    return doGenerate(row.id, row.pageCode)
  }).catch(() => {})
}

function handlePreview(row) {
  if (!row?.pageId) {
    showToast('请先生成注册页后再预览')
    return
  }
  if (!row.pageCode) {
    showToast('页面英文名缺失，无法预览')
    return
  }
  const routePath = getAppPath('/register/' + row.pageCode)
  window.open(window.location.origin + routePath, '_blank')
}

function handleGoWrite(row) {
  if (!row?.pageId) {
    showToast('请先生成注册页后再进行代码编写')
    return
  }
  showToast('代码编写请在电脑端进行')
}

function handleDelete(row) {
  if (!row?.id) return
  showConfirmDialog({
    title: '删除确认',
    message: `是否确认删除自定义注册配置「${row.configName}」？`
  }).then(() => {
    return delVisitorRegister(String(row.id))
  }).then(() => {
    showSuccessToast('删除成功')
    getList(true)
  }).catch(() => {})
}

/**
 * 当前展开「更多操作」下拉的配置 id（同时只允许展开一个）
 * 按钮区规范：一行内最多三个直接展示的按钮，其余收进「更多操作」下拉。
 */
const moreRowId = ref(null)

/** 「更多操作」下拉项：按行数据动态生成（popover 选项是数据驱动，无法使用 v-hasPermi） */
function getMoreActions(row) {
  const actions = [
    { text: '预览', key: 'preview' },
    { text: '代码编写', key: 'goWrite' }
  ]
  if (!row.pageId) {
    // 未生成注册页时置灰预览项（原按钮 btn-muted 的等价提示），点击后仍给出原因提示
    actions[0].color = '#94A3B8'
  }
  return actions
}

/** 「更多操作」选中处理：分发到原有处理函数 */
function handleMoreSelect(action, row) {
  moreRowId.value = null
  const handlers = {
    preview: handlePreview,
    goWrite: handleGoWrite
  }
  const handler = handlers[action.key]
  if (typeof handler === 'function') {
    handler(row)
  }
}

onMounted(() => {
  loadOptions()
  getList(true)
})
</script>

<style lang="scss" scoped>
.visitor-register-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
}

.header-action {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 44px;
  min-height: 44px;
}

.page-body {
  padding: 12px;
}

/* 查询区 */
.search-box {
  background: #fff;
  border-radius: 16px;
  padding: 8px 12px 12px;
  margin-bottom: 10px;

  .search-field {
    padding: 8px 0;
    background: transparent;

    :deep(.van-field__label) {
      width: 84px;
    }

    :deep(.van-field__control) {
      font-size: 14px;
    }
  }

  .status-chips {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    padding: 4px 0 10px;

    .chip {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      min-height: 44px;
      padding: 0 16px;
      border-radius: 22px;
      background: #F8FAFC;
      color: #64748B;
      font-size: 13px;

      &.active {
        background: #3B82F6;
        color: #fff;
        font-weight: 600;
      }
    }
  }

  .search-actions {
    display: flex;
    flex-wrap: nowrap;
    gap: 10px;

    .search-btn {
      flex: 1;
      min-width: 0;
      min-height: 44px;
      margin: 0;
    }
  }
}

/* 列表 */
.register-list {
  display: flex;
  flex-direction: column;
  gap: 10px;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.register-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-height: 44px;

    .card-title {
      flex: 1;
      min-width: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }
  }

  .card-row {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    padding: 3px 0;
    font-size: 12px;

    .row-label {
      flex-shrink: 0;
      width: 76px;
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
    align-items: center;
    /* 按钮区固定一行；超过三个按钮时收进「更多操作」下拉 */
    flex-wrap: nowrap;
    gap: 6px;
    margin-top: 10px;
    padding-top: 10px;
    border-top: 1px solid #F1F5F9;

    .card-btn {
      flex: 0 0 auto;
      min-height: 36px;
      padding: 0 8px;
      margin: 0;
      font-size: 12px;
    }
  }
}

.load-more {
  text-align: center;
  padding: 12px 0;
  color: #3B82F6;
  font-size: 13px;
  min-height: 44px;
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

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px;

  :deep(.van-field__label) {
    width: 86px;
  }

  :deep(.van-field__body) {
    min-width: 0;
  }

  .radio-group {
    display: flex;
    flex-wrap: wrap;
    gap: 14px;
  }
}

.form-section {
  background: #fff;
  border-radius: 12px;
  padding: 4px 0 8px;
  margin-bottom: 12px;
  overflow: hidden;

  .section-title {
    padding: 12px 16px 4px;
    font-size: 14px;
    font-weight: 700;
    color: #0F172A;
  }

  .cfg-tip {
    padding: 6px 16px 4px;
    font-size: 12px;
    color: #94A3B8;
    line-height: 1.5;
  }

  .editor-wrap {
    padding: 8px 12px 4px;
  }
}

.section-collapse {
  padding: 0;

  :deep(.van-collapse-item__title) {
    font-size: 14px;
    font-weight: 700;
    color: #0F172A;
  }

  :deep(.van-collapse-item__content) {
    padding: 0 12px 12px;
    color: #334155;
  }
}

/* 业务关联 */
.block-panel {
  background: #F8FAFC;
  border-radius: 10px;
  padding: 10px 12px;
  margin-bottom: 10px;

  .block-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    min-height: 44px;

    .block-title {
      font-size: 13px;
      font-weight: 600;
      color: #0F172A;
    }

    .block-action {
      display: inline-flex;
      align-items: center;
      min-height: 44px;
      padding: 0 4px;
      font-size: 13px;
      color: #3B82F6;

      &.disabled {
        color: #CBD5E1;
      }
    }
  }

  .model-row {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 10px 12px;
    background: #fff;
    border-radius: 10px;

    .model-info {
      flex: 1;
      min-width: 0;

      .model-name {
        display: block;
        font-size: 13px;
        font-weight: 600;
        color: #0F172A;
        overflow: hidden;
        white-space: nowrap;
        text-overflow: ellipsis;
      }

      .model-table {
        display: block;
        margin-top: 2px;
        font-size: 12px;
        color: #94A3B8;
        overflow: hidden;
        white-space: nowrap;
        text-overflow: ellipsis;
      }
    }

    .row-remove {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      min-width: 44px;
      min-height: 44px;
      color: #EF4444;
      font-size: 13px;
    }
  }

  .block-empty {
    padding: 14px 0;
    text-align: center;
    font-size: 12px;
    color: #94A3B8;
  }

  .toolbar-btns {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    padding-bottom: 6px;

    .toolbar-btn {
      min-height: 44px;
      margin: 0;
      font-size: 13px;
    }
  }

  .mapping-list {
    display: flex;
    flex-direction: column;
    gap: 8px;

    .mapping-card {
      background: #fff;
      border-radius: 10px;
      padding: 10px 12px;

      .mapping-head {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: 8px;

        .mapping-key {
          flex: 1;
          min-width: 0;
          font-size: 13px;
          font-weight: 700;
          color: #0F172A;
          overflow: hidden;
          white-space: nowrap;
          text-overflow: ellipsis;
        }

        .mapping-remove {
          display: inline-flex;
          align-items: center;
          justify-content: center;
          min-width: 44px;
          min-height: 44px;
          color: #EF4444;
          font-size: 13px;
        }
      }

      .mapping-meta {
        display: flex;
        flex-direction: column;
        gap: 2px;

        .mapping-item {
          font-size: 12px;
          color: #64748B;
          word-break: break-all;
        }
      }

      .mapping-tags {
        display: flex;
        flex-wrap: wrap;
        gap: 6px;
        margin-top: 6px;
      }
    }
  }
}

.field-pick-btn {
  min-height: 44px;
  margin: 0;
}

/* 部门抽屉 */
.dept-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #fff;

  .dept-search {
    padding: 6px 12px;
    border-bottom: 1px solid #F1F5F9;

    .search-field {
      padding: 8px 0;
      background: transparent;
    }
  }

  .dept-tree {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;

    :deep(.dept-node-item) {
      .dept-node-row {
        display: flex;
        align-items: center;
        gap: 8px;
        min-height: 48px;
        padding: 0 12px;
        font-size: 14px;
        color: #1E293B;

        &.active {
          color: #3B82F6;
        }

        .dept-node-icon {
          flex-shrink: 0;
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
  }
}

/* 选择类弹层 */
.pick-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #fff;
}

.pick-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }

  :deep(.van-cell.picked) {
    background: #EFF6FF;

    .picked-icon {
      color: #3B82F6;
    }
  }
}

.model-search {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 12px;
  border-bottom: 1px solid #F1F5F9;
  flex-shrink: 0;

  .search-field {
    flex: 1;
    min-width: 0;
    padding: 8px 0;
    background: transparent;
  }

  .model-search-btn {
    flex-shrink: 0;
    min-height: 44px;
    margin: 0;
  }
}
</style>
