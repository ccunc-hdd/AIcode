<template>
  <div :class="dialogMode ? 'role-work-portal is-dialog' : 'app-container role-work-portal'">
    <div class="lc-operation-toolbar mb8">
      <el-button v-if="!dialogMode" icon="Back" @click="goBack">返回</el-button>
      <el-button type="primary" icon="Check" :loading="saving" @click="handleSave">保存配置</el-button>
      <el-button type="success" icon="Promotion" :loading="generating" @click="handleGenerate">生成工作门户</el-button>
      <el-button icon="EditPen" :disabled="!canWrite" @click="handleGoWrite">代码编写</el-button>
      <el-button icon="View" :disabled="!canPreview" @click="handlePreview">预览</el-button>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="120px" v-loading="loading">
      <el-card shadow="never" class="mb16">
        <template #header>
          <span>基础配置（角色：{{ displayRoleName }}）</span>
        </template>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="工作门户名称" prop="portalName">
              <el-input v-model="form.portalName" placeholder="请输入工作门户名称" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注说明" prop="remark">
              <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="请输入备注说明" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="快捷菜单" prop="quickMenuIdList">
              <el-tree-select
                v-model="form.quickMenuIdList"
                :data="menuTreeOptions"
                multiple
                filterable
                show-checkbox
                check-strictly
                clearable
                collapse-tags
                collapse-tags-tooltip
                node-key="id"
                :props="{ label: 'label', children: 'children', disabled: 'disabled', value: 'id' }"
                placeholder="按菜单树选择 3/4/6/8/9 个菜单页"
                style="width: 100%"
              />
              <div class="form-tip">已选 {{ form.quickMenuIdList.length }} 个，仅允许勾选菜单页（不可选目录/按钮），数量须为 3、4、6、8 或 9</div>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="主要模块" prop="mainModelIdList">
              <div class="wp-model-select-row">
                <div class="wp-selected-model-tags">
                  <el-tag v-for="m in selectedMainModels" :key="idKey(m.id)" size="small" closable
                    @close="removeMainModel(m.id)">
                    {{ m.moduleName }} ({{ m.tableName }})
                  </el-tag>
                  <span v-if="!form.mainModelIdList.length" class="wp-model-placeholder">请选择 1~3 个模块</span>
                </div>
                <el-button icon="Search" @click="openMainModelDialog" />
              </div>
              <div class="form-tip">已选 {{ form.mainModelIdList.length }} 个，至少 1 个、最多 3 个</div>
            </el-form-item>
          </el-col>
        </el-row>
      </el-card>

      <el-card shadow="never">
        <template #header>
          <span>统计分析</span>
        </template>
        <div class="stat-tabs-bar">
          <el-button type="primary" icon="Plus" class="stat-add-btn" @click="addStat">新增统计项</el-button>
          <el-tabs v-if="form.stats.length" v-model="activeStatTab" type="card" closable class="stat-tabs"
            @tab-remove="handleStatTabRemove">
            <el-tab-pane v-for="(stat, index) in form.stats" :key="stat._key"
              :label="getStatTabLabel(stat, index)" :name="String(stat._key)">
              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item label="名称">
                    <el-input v-model="stat.name" placeholder="模块名+字段名" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="备注">
                    <el-input v-model="stat.remark" placeholder="模块名+统计方式+字段名" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="选择模块">
                    <el-select v-model="stat.modelId" filterable placeholder="请选择模块" style="width: 100%"
                      @change="() => onStatModelChange(stat)">
                      <el-option v-for="m in selectedMainModels" :key="idKey(m.id)" :label="m.moduleName"
                        :value="idKey(m.id)" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="统计方式">
                    <el-select v-model="stat.statType" placeholder="请选择统计方式" style="width: 100%"
                      @change="() => onStatTypeChange(stat)">
                      <el-option label="分类统计" value="category" />
                      <el-option label="数量统计" value="number" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="选择字段">
                    <el-select v-model="stat.columnName" filterable clearable placeholder="请选择字段"
                      style="width: 100%" @change="() => fillStatNames(stat)" @visible-change="(open) => open && onStatFieldDropdownOpen(stat)">
                      <el-option v-for="f in getStatFields(stat)" :key="f.columnName"
                        :label="(f.columnComment || f.columnName) + (f.columnComment ? ' (' + f.columnName + ')' : '')"
                        :value="f.columnName" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>
            </el-tab-pane>
          </el-tabs>
          <el-empty v-else description="暂无统计分析，可点击「新增统计项」" :image-size="60" />
        </div>
      </el-card>
    </el-form>

    <!-- 选择主要模块（多选，最多 3 个） -->
    <el-dialog title="选择主要模块" v-model="mainModelDialogOpen" width="800px" append-to-body destroy-on-close>
      <el-form :model="mainModelQuery" inline @submit.prevent>
        <el-form-item label="模块名称">
          <el-input v-model="mainModelQuery.moduleName" placeholder="请输入模块名称" clearable
            @keyup.enter="filterMainModelList" />
        </el-form-item>
        <el-form-item label="表名称">
          <el-input v-model="mainModelQuery.tableName" placeholder="请输入表名称" clearable
            @keyup.enter="filterMainModelList" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="filterMainModelList">搜索</el-button>
          <el-button icon="Refresh" @click="resetMainModelQuery">重置</el-button>
        </el-form-item>
      </el-form>
      <el-table ref="mainModelTableRef" v-loading="mainModelDialogLoading" :data="mainModelPagedList"
        :row-key="row => idKey(row.id)" @selection-change="handleMainModelSelectionChange">
        <el-table-column type="selection" width="55" align="center" reserve-selection />
        <el-table-column label="模块名称" prop="moduleName" min-width="160" show-overflow-tooltip />
        <el-table-column label="表名称" prop="tableName" min-width="160" show-overflow-tooltip />
        <el-table-column label="描述" prop="tableComment" min-width="160" show-overflow-tooltip />
      </el-table>
      <pagination v-show="mainModelDialogTotal > 0" :total="mainModelDialogTotal"
        v-model:page="mainModelDialogPage" v-model:limit="mainModelDialogPageSize"
        @pagination="updateMainModelPagedList" />
      <template #footer>
        <el-button type="primary" @click="confirmMainModelSelect">确 定</el-button>
        <el-button @click="mainModelDialogOpen = false">取 消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RoleWorkPortal">
import { getRoleWorkPortalByRole, getRoleWorkPortalDefaults, saveRoleWorkPortal, generateRoleWorkPortal, getRoleWorkPortalConfigJson } from '@/api/lowCode/roleWorkPortal'
import { listPortalModels } from '@/api/lowCode/workPortal'
import { listModelColumnWithParam } from '@/api/lowCode/model'
import { getPageSource } from '@/api/lowCode/dynamicPage'
import { getAppPath } from '@/utils/huidiandian'
import { buildDynamicPageRoutePath } from '@/utils/dynamicPageRoute'
import { buildRoleWorkPortalSfcTemplate } from '@/utils/sfcGenerator'

const SELECT_COMPONENT_TYPES = new Set([
  'select', 'radio', 'checkbox', 'checkbox-group', 'cascader', 'switch', 'select-multiple'
])
const NUMBER_COMPONENT_TYPES = new Set(['number', 'input-number'])

const props = defineProps({
  /** 弹窗模式传入的角色 ID；未传则从路由读取 */
  roleId: { type: [Number, String], default: undefined },
  roleName: { type: String, default: '' },
  /** 是否作为弹窗内容（隐藏返回按钮） */
  dialogMode: { type: Boolean, default: false }
})

const emit = defineEmits(['close'])

const { proxy } = getCurrentInstance()
const route = useRoute()
const router = useRouter()

const resolvedRoleId = computed(() => {
  if (props.roleId !== undefined && props.roleId !== null && props.roleId !== '') {
    return props.roleId
  }
  return route.params.roleId
})
const displayRoleName = ref(props.roleName || (route.query.roleName ? decodeURIComponent(String(route.query.roleName)) : ''))
const loading = ref(false)
const saving = ref(false)
const generating = ref(false)
const publishStatus = ref('0')
const pageId = ref(null)
const menuOptions = ref([])
const menuTreeOptions = ref([])
const modelOptions = ref([])
const modelFields = ref({})

const mainModelDialogOpen = ref(false)
const mainModelDialogLoading = ref(false)
const mainModelListAll = ref([])
const mainModelFilteredList = ref([])
const mainModelPagedList = ref([])
const mainModelDialogTotal = ref(0)
const mainModelDialogPage = ref(1)
const mainModelDialogPageSize = ref(10)
const selectedDialogModelIds = ref([])
const restoringMainModelSelection = ref(false)
const mainModelQuery = reactive({
  moduleName: undefined,
  tableName: undefined
})
const activeStatTab = ref('')

const form = reactive({
  id: undefined,
  roleId: undefined,
  portalName: '',
  remark: '',
  quickMenuIdList: [],
  mainModelIdList: [],
  stats: []
})

/** Long 经 Jackson 序列化为字符串，选项 value 与 v-model 必须同为字符串才能显示 label */
function idKey(v) {
  return v === undefined || v === null || v === '' ? '' : String(v)
}

function isSameModelId(a, b) {
  return idKey(a) === idKey(b)
}

const selectedMainModels = computed(() => {
  return (form.mainModelIdList || []).map(id => {
    const m = modelOptions.value.find(x => isSameModelId(x.id, id))
    if (m) {
      return m
    }
    return { id, moduleName: '未知模块', tableName: idKey(id) }
  })
})

const validateQuickMenus = (rule, value, callback) => {
  const n = (value || []).length
  if (![3, 4, 6, 8, 9].includes(n)) {
    callback(new Error('快捷菜单数量必须是 3、4、6、8 或 9 个'))
  } else {
    callback()
  }
}
const validateMainModels = (rule, value, callback) => {
  const n = (value || []).length
  if (n < 1 || n > 3) {
    callback(new Error('主要模块至少 1 个、最多 3 个'))
  } else {
    callback()
  }
}

const rules = {
  portalName: [{ required: true, message: '工作门户名称不能为空', trigger: 'blur' }],
  quickMenuIdList: [{ validator: validateQuickMenus, trigger: 'change' }],
  mainModelIdList: [{ validator: validateMainModels, trigger: 'change' }]
}

const canPreview = computed(() => pageId.value && publishStatus.value === '1')
const canWrite = computed(() => !!pageId.value)

function goBack() {
  router.push(getAppPath('/system/role'))
}

function modelNameOf(modelId) {
  const key = idKey(modelId)
  const m = modelOptions.value.find(x => idKey(x.id) === key)
  return m ? m.moduleName : ''
}

function fieldCommentOf(stat) {
  const fields = getStatFields(stat)
  const f = fields.find(x => x.columnName === stat.columnName)
  return f ? (f.columnComment || f.columnName) : (stat.columnName || '')
}

function getStatFields(stat) {
  if (!stat.modelId || !stat.statType) return []
  const key = idKey(stat.modelId)
  const fields = modelFields.value[key] || {}
  return stat.statType === 'number' ? (fields.numberFields || []) : (fields.selectFields || [])
}

function classifyModelColumns(columns) {
  const selectFields = []
  const numberFields = []
  ;(columns || []).forEach(col => {
    if (!col?.columnName || col.delFlag === '2') {
      return
    }
    const ct = col.componentType || ''
    const columnType = (col.columnType || '').toLowerCase()
    const field = {
      columnName: col.columnName,
      columnComment: col.columnComment,
      componentType: ct
    }
    if (SELECT_COMPONENT_TYPES.has(ct)) {
      selectFields.push(field)
    } else if (
      NUMBER_COMPONENT_TYPES.has(ct)
      || columnType.includes('int')
      || columnType.includes('decimal')
      || columnType.includes('numeric')
    ) {
      numberFields.push(field)
    }
  })
  return { selectFields, numberFields }
}

async function ensureModelFields(modelId, force = false) {
  const key = idKey(modelId)
  if (!key) {
    return
  }
  if (!force && modelFields.value[key]
    && ((modelFields.value[key].selectFields || []).length || (modelFields.value[key].numberFields || []).length)) {
    return
  }
  const res = await listModelColumnWithParam({ tableId: modelId })
  const columns = res.data?.records || res.rows || res.data || []
  modelFields.value = {
    ...modelFields.value,
    [key]: classifyModelColumns(columns)
  }
}

function fillStatNames(stat) {
  const modelName = modelNameOf(stat.modelId)
  const fieldName = fieldCommentOf(stat)
  const typeLabel = stat.statType === 'number' ? '数量统计' : '分类统计'
  if (modelName && fieldName) {
    stat.name = modelName + fieldName
    stat.remark = modelName + typeLabel + fieldName
  }
}

async function onStatModelChange(stat) {
  stat.columnName = undefined
  fillStatNames(stat)
  if (stat.modelId) {
    try {
      await ensureModelFields(stat.modelId)
    } catch (e) {
      console.warn('加载模块字段失败', e)
    }
  }
}

async function onStatTypeChange(stat) {
  stat.columnName = undefined
  fillStatNames(stat)
  if (stat.modelId) {
    try {
      await ensureModelFields(stat.modelId)
    } catch (e) {
      console.warn('加载模块字段失败', e)
    }
  }
}

async function onStatFieldDropdownOpen(stat) {
  if (!stat?.modelId) {
    proxy.$modal.msgWarning('请先选择模块')
    return
  }
  if (!stat.statType) {
    proxy.$modal.msgWarning('请先选择统计方式')
    return
  }
  try {
    await ensureModelFields(stat.modelId)
    if (!getStatFields(stat).length) {
      proxy.$modal.msgWarning(stat.statType === 'number'
        ? '当前模块暂无可用的数量统计字段'
        : '当前模块暂无可用的分类统计字段')
    }
  } catch (e) {
    console.warn('加载模块字段失败', e)
    proxy.$modal.msgError('加载字段列表失败')
  }
}

function addStat() {
  const key = 'stat_' + Date.now() + '_' + Math.random().toString(36).slice(2, 7)
  const modelId = form.mainModelIdList[0]
  form.stats.push({
    _key: key,
    name: '',
    remark: '',
    modelId,
    statType: 'category',
    columnName: undefined,
    orderNum: form.stats.length
  })
  activeStatTab.value = key
  if (modelId) {
    ensureModelFields(modelId).catch(() => {})
  }
}

function getStatTabLabel(stat, index) {
  if (stat.name) {
    return stat.name
  }
  return '统计项' + (index + 1)
}

function handleStatTabRemove(tabName) {
  const idx = form.stats.findIndex(s => String(s._key) === String(tabName))
  if (idx < 0) {
    return
  }
  form.stats.splice(idx, 1)
  if (!form.stats.length) {
    activeStatTab.value = ''
    return
  }
  const next = form.stats[Math.min(idx, form.stats.length - 1)]
  activeStatTab.value = String(next._key)
}

function removeMainModel(modelId) {
  form.mainModelIdList = form.mainModelIdList.filter(id => !isSameModelId(id, modelId))
  form.stats.forEach(s => {
    if (isSameModelId(s.modelId, modelId)) {
      s.modelId = form.mainModelIdList[0]
      s.columnName = undefined
    }
  })
}

async function openMainModelDialog() {
  mainModelDialogLoading.value = true
  selectedDialogModelIds.value = [...(form.mainModelIdList || [])]
  mainModelQuery.moduleName = undefined
  mainModelQuery.tableName = undefined
  restoringMainModelSelection.value = true
  mainModelDialogOpen.value = true
  try {
    const modelsRes = await listPortalModels()
    const allModels = normalizeModelOptions(modelsRes.data)
    // 合并进 modelOptions，保证已选标签与统计下拉能解析名称
    const merged = new Map()
    ;[...modelOptions.value, ...allModels].forEach(m => merged.set(idKey(m.id), m))
    modelOptions.value = Array.from(merged.values())
    mainModelListAll.value = allModels.length ? allModels : modelOptions.value
    filterMainModelList()
  } catch (e) {
    console.error(e)
    if (modelOptions.value.length) {
      mainModelListAll.value = modelOptions.value
      filterMainModelList()
    } else {
      proxy.$modal.msgError('加载模块列表失败')
      mainModelDialogOpen.value = false
    }
  } finally {
    mainModelDialogLoading.value = false
  }
}

function filterMainModelList() {
  const nameKw = (mainModelQuery.moduleName || '').trim().toLowerCase()
  const tableKw = (mainModelQuery.tableName || '').trim().toLowerCase()
  mainModelFilteredList.value = mainModelListAll.value.filter(m => {
    const matchName = !nameKw || (m.moduleName || '').toLowerCase().includes(nameKw)
    const matchTable = !tableKw || (m.tableName || '').toLowerCase().includes(tableKw)
    return matchName && matchTable
  })
  mainModelDialogPage.value = 1
  updateMainModelPagedList()
}

function updateMainModelPagedList() {
  mainModelDialogTotal.value = mainModelFilteredList.value.length
  const start = (mainModelDialogPage.value - 1) * mainModelDialogPageSize.value
  mainModelPagedList.value = mainModelFilteredList.value.slice(start, start + mainModelDialogPageSize.value)
  restoreMainModelTableSelection()
}

function resetMainModelQuery() {
  mainModelQuery.moduleName = undefined
  mainModelQuery.tableName = undefined
  mainModelDialogPage.value = 1
  filterMainModelList()
}

function handleMainModelSelectionChange(selection) {
  if (restoringMainModelSelection.value) {
    return
  }
  const pageIdKeys = new Set(mainModelPagedList.value.map(row => idKey(row.id)))
  const merged = new Map()
  selectedDialogModelIds.value.forEach(id => {
    if (!pageIdKeys.has(idKey(id))) {
      merged.set(idKey(id), idKey(id))
    }
  })
  selection.forEach(row => merged.set(idKey(row.id), idKey(row.id)))
  selectedDialogModelIds.value = Array.from(merged.values())
}

function restoreMainModelTableSelection(retry = 0) {
  restoringMainModelSelection.value = true
  nextTick(() => {
    const table = proxy.$refs.mainModelTableRef
    if (!table) {
      if (retry < 5) {
        restoreMainModelTableSelection(retry + 1)
        return
      }
      restoringMainModelSelection.value = false
      return
    }
    table.clearSelection()
    mainModelPagedList.value.forEach(row => {
      if (selectedDialogModelIds.value.some(id => isSameModelId(id, row.id))) {
        table.toggleRowSelection(row, true)
      }
    })
    nextTick(() => {
      restoringMainModelSelection.value = false
    })
  })
}

function confirmMainModelSelect() {
  const ids = selectedDialogModelIds.value.map(id => idKey(id)).filter(Boolean)
  if (ids.length < 1 || ids.length > 3) {
    proxy.$modal.msgWarning('主要模块至少选择 1 个、最多 3 个')
    return
  }
  form.mainModelIdList = ids
  // 统计项里已选模块若不在主要模块中，回退到第一个主要模块
  form.stats.forEach(s => {
    if (!ids.some(id => isSameModelId(id, s.modelId))) {
      s.modelId = ids[0]
      s.columnName = undefined
    }
  })
  mainModelDialogOpen.value = false
  ids.forEach(id => {
    ensureModelFields(id).catch(() => {})
  })
  nextTick(() => {
    proxy.$refs.formRef?.validateField?.('mainModelIdList')
  })
}

function normalizeModelFieldsMap(raw) {
  const result = {}
  if (!raw || typeof raw !== 'object') {
    return result
  }
  Object.keys(raw).forEach(k => {
    result[idKey(k)] = raw[k] || { selectFields: [], numberFields: [] }
  })
  return result
}

function parseIdList(json) {
  if (!json) return []
  try {
    const arr = typeof json === 'string' ? JSON.parse(json) : json
    return Array.isArray(arr) ? arr.map(v => idKey(v)).filter(Boolean) : []
  } catch (e) {
    return []
  }
}

function normalizeMenuOptions(list) {
  if (!Array.isArray(list)) {
    return []
  }
  return list.map(m => ({
    ...m,
    id: idKey(m.id),
    menuName: m.menuName || m.label || m.name || ''
  })).filter(m => m.id && m.menuName)
}

function normalizeModelOptions(list) {
  if (!Array.isArray(list)) {
    return []
  }
  return list.map(m => ({
    ...m,
    id: idKey(m.id),
    moduleName: m.moduleName || m.tableName || idKey(m.id),
    tableName: m.tableName || ''
  })).filter(m => m.id)
}

function normalizeMenuTree(nodes) {
  if (!Array.isArray(nodes)) {
    return []
  }
  return nodes.map(n => {
    const id = idKey(n.id)
    const children = normalizeMenuTree(n.children)
    return {
      id,
      label: n.label || n.menuName || n.name || id,
      menuType: n.menuType,
      disabled: n.disabled === true || n.menuType === 'M' || n.menuType === 'F',
      ...(children.length ? { children } : {})
    }
  }).filter(n => n.id)
}

/** 把扁平菜单补进树，保证已选 id 能显示名称 */
function ensureMenuTreeCoversSelection(ids) {
  const known = new Set()
  const walk = (nodes) => {
    for (const n of nodes || []) {
      known.add(idKey(n.id))
      if (n.children) walk(n.children)
    }
  }
  walk(menuTreeOptions.value)
  const extras = []
  for (const raw of ids || []) {
    const id = idKey(raw)
    if (!id || known.has(id)) continue
    const flat = (menuOptions.value || []).find(m => idKey(m.id) === id)
    extras.push({
      id,
      label: flat?.menuName || ('菜单' + id),
      menuType: 'C',
      disabled: false
    })
    known.add(id)
  }
  if (extras.length) {
    menuTreeOptions.value = [...menuTreeOptions.value, ...extras]
  }
}

/** 仅保留可勾选的菜单页 id（排除目录/按钮） */
function filterSelectableMenuIds(ids) {
  const selectable = new Set()
  const walk = (nodes) => {
    for (const n of nodes || []) {
      if (!n.disabled) selectable.add(idKey(n.id))
      if (n.children) walk(n.children)
    }
  }
  walk(menuTreeOptions.value)
  ;(menuOptions.value || []).forEach(m => selectable.add(idKey(m.id)))
  return (ids || []).map(idKey).filter(id => id && selectable.has(id))
}

async function loadPage() {
  if (resolvedRoleId.value === undefined || resolvedRoleId.value === null || resolvedRoleId.value === '') {
    return
  }
  loading.value = true
  try {
    const [defaultsRes, cfgRes] = await Promise.all([
      getRoleWorkPortalDefaults(resolvedRoleId.value),
      getRoleWorkPortalByRole(resolvedRoleId.value)
    ])
    const defaults = defaultsRes.data || {}
    displayRoleName.value = defaults.roleName || props.roleName || displayRoleName.value
    menuOptions.value = normalizeMenuOptions(defaults.menus)
    menuTreeOptions.value = normalizeMenuTree(defaults.menuTree)
    if (!menuTreeOptions.value.length && menuOptions.value.length) {
      menuTreeOptions.value = menuOptions.value.map(m => ({
        id: idKey(m.id),
        label: m.menuName,
        menuType: 'C',
        disabled: false
      }))
    }
    modelOptions.value = normalizeModelOptions(defaults.models)
    modelFields.value = normalizeModelFieldsMap(defaults.modelFields)
    // 后端未返回模块时，回退拉取全部模块，避免「主要模块」下拉为空
    if (!modelOptions.value.length) {
      try {
        const modelsRes = await listPortalModels()
        modelOptions.value = normalizeModelOptions(modelsRes.data)
      } catch (e) {
        console.warn('回退加载模块列表失败', e)
      }
    }

    const cfg = cfgRes.data
    if (cfg && cfg.id) {
      form.id = cfg.id
      form.roleId = cfg.roleId
      form.portalName = cfg.portalName
      form.remark = cfg.remark
      form.quickMenuIdList = parseIdList(cfg.quickMenuIds)
      form.mainModelIdList = parseIdList(cfg.mainModelIds)
      form.stats = (cfg.stats || []).map((s, idx) => ({
        ...s,
        _key: 's_' + (s.id || idx),
        modelId: s.modelId != null ? idKey(s.modelId) : undefined
      }))
      activeStatTab.value = form.stats.length ? String(form.stats[0]._key) : ''
      pageId.value = cfg.pageId
      publishStatus.value = cfg.publishStatus || '0'
    } else {
      form.id = undefined
      form.roleId = resolvedRoleId.value
      form.portalName = defaults.portalName || (displayRoleName.value + '工作门户')
      form.remark = defaults.remark || ''
      form.quickMenuIdList = (defaults.quickMenuIds || []).map(v => idKey(v))
      form.mainModelIdList = (defaults.mainModelIds || []).map(v => idKey(v))
      form.stats = (defaults.stats || []).map((s, idx) => ({
        ...s,
        _key: 'd_' + idx,
        modelId: s.modelId != null ? idKey(s.modelId) : undefined
      }))
      activeStatTab.value = form.stats.length ? String(form.stats[0]._key) : ''
      pageId.value = null
      publishStatus.value = '0'
    }
    ensureMenuTreeCoversSelection(form.quickMenuIdList)
    form.quickMenuIdList = filterSelectableMenuIds(form.quickMenuIdList)
    // 预加载主要模块/统计项字段，避免选择字段为空
    const preloadIds = new Set([
      ...(form.mainModelIdList || []),
      ...form.stats.map(s => s.modelId).filter(Boolean)
    ].map(id => idKey(id)))
    await Promise.all(Array.from(preloadIds).map(id => ensureModelFields(id).catch(() => {})))
  } catch (e) {
    console.error(e)
    proxy.$modal.msgError('加载角色工作门户配置失败')
  } finally {
    loading.value = false
  }
}

function buildPayload() {
  return {
    id: form.id,
    roleId: resolvedRoleId.value,
    portalName: form.portalName,
    remark: form.remark,
    quickMenuIds: JSON.stringify(form.quickMenuIdList || []),
    mainModelIds: JSON.stringify(form.mainModelIdList || []),
    stats: (form.stats || []).map((s, idx) => ({
      name: s.name,
      remark: s.remark,
      modelId: s.modelId,
      statType: s.statType,
      columnName: s.columnName,
      orderNum: idx
    }))
  }
}

function handleSave() {
  proxy.$refs.formRef.validate(valid => {
    if (!valid) return
    for (const s of form.stats) {
      if (!s.modelId || !s.statType || !s.columnName) {
        proxy.$modal.msgWarning('请完善统计分析的模块、统计方式和字段')
        return
      }
    }
    saving.value = true
    saveRoleWorkPortal(buildPayload()).then(() => {
      proxy.$modal.msgSuccess('保存成功')
      return loadPage()
    }).finally(() => {
      saving.value = false
    })
  })
}

function handleGenerate() {
  proxy.$refs.formRef.validate(valid => {
    if (!valid) return
    for (const s of form.stats) {
      if (!s.modelId || !s.statType || !s.columnName) {
        proxy.$modal.msgWarning('请完善统计分析后再生成')
        return
      }
    }
    proxy.$modal.confirm('将保存配置并生成工作门户页面、数据服务与菜单，是否继续？').then(() => {
      generating.value = true
      return saveRoleWorkPortal(buildPayload())
    }).then(() => {
      return getRoleWorkPortalConfigJson(resolvedRoleId.value)
    }).then(res => {
      const configJson = res.data
      const vueSource = buildRoleWorkPortalSfcTemplate(configJson)
      return generateRoleWorkPortal(resolvedRoleId.value, vueSource)
    }).then(() => {
      proxy.$modal.msgSuccess('生成工作门户成功')
      return loadPage()
    }).catch(() => {}).finally(() => {
      generating.value = false
    })
  })
}

async function handlePreview() {
  if (!canPreview.value) {
    proxy.$modal.msgWarning('请先生成工作门户后再预览')
    return
  }
  proxy.$modal.loading('正在打开预览...')
  try {
    const res = await getPageSource(pageId.value, true)
    const page = res.data
    if (!page?.pageCode) {
      proxy.$modal.msgWarning('页面信息不完整，请重新生成后再预览')
      return
    }
    // 与 RoleWorkPortalPageGenerator 发布路由保持一致
    const routePath = getAppPath(buildDynamicPageRoutePath({
      pageCode: page.pageCode,
      terminalType: page.terminalType,
      modelTableName: page.modelTableName,
      pageCategory: page.pageCategory
    }))
    window.open(window.location.origin + routePath, '_blank')
  } catch (e) {
    console.error(e)
    proxy.$modal.msgError('预览失败，请稍后重试')
  } finally {
    proxy.$modal.closeLoading()
  }
}

function handleGoWrite() {
  if (!pageId.value) {
    proxy.$modal.msgWarning('请先生成工作门户页面后再进行代码编写')
    return
  }
  if (props.dialogMode) {
    emit('close')
  }
  router.push(getAppPath(`/ai/write/${pageId.value}`))
}

watch(() => resolvedRoleId.value, () => {
  loadPage()
}, { immediate: true })
</script>

<style scoped>
.role-work-portal.is-dialog {
  max-height: 70vh;
  overflow-y: auto;
  padding-right: 4px;
}
.mb16 {
  margin-bottom: 16px;
}
.form-tip {
  margin-top: 4px;
  color: #909399;
  font-size: 12px;
}
.stat-tabs-bar {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}
.stat-add-btn {
  flex-shrink: 0;
  margin-top: 2px;
}
.stat-tabs {
  flex: 1;
  min-width: 0;
}
.stat-tabs :deep(.el-tabs__header) {
  margin-bottom: 12px;
}
.stat-tabs :deep(.el-tabs__content) {
  padding: 4px 0 0;
}
.wp-model-select-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  width: 100%;
}
.wp-selected-model-tags {
  flex: 1;
  min-height: 32px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  padding: 4px 8px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #fff;
}
.wp-model-placeholder {
  font-size: 13px;
  color: #a8abb2;
  line-height: 24px;
}
</style>
