<template>
  <van-popup v-model:show="visible" position="bottom" round :style="{ height: '92%' }" @closed="handleClosed">
    <div class="wp-page">
      <div class="panel-header" @touchstart="panelSwipe.start" @touchmove="panelSwipe.move" @touchend="panelSwipe.end">
        <span class="drag-indicator"></span>
        <div class="header-title">
          <h3>角色工作门户</h3>
          <span class="header-sub">{{ displayRoleName || '未选择角色' }}</span>
        </div>
        <van-icon name="cross" size="18" @click="closePanel" />
      </div>

      <div class="panel-body">
        <van-loading v-if="loading" class="panel-loading" size="20px">加载中...</van-loading>

        <template v-else>
          <!-- 基础配置 -->
          <div class="wp-card">
            <div class="card-title">基础配置</div>
            <div class="card-body">
              <van-field v-model="form.portalName" label="门户名称" placeholder="请输入工作门户名称" maxlength="100"
                required />
              <van-field v-model="form.remark" label="备注说明" type="textarea" rows="2" maxlength="200"
                placeholder="请输入备注说明" />
            </div>
          </div>

          <!-- 快捷菜单（只读展示） -->
          <div class="wp-card">
            <div class="card-head" @click="toggleGroup('quickMenu')">
              <span class="card-name">快捷菜单</span>
              <span class="card-count">已选 {{ (form.quickMenuIdList || []).length }} 个</span>
              <van-icon class="card-arrow" :class="{ expanded: isGroupExpanded('quickMenu') }" name="arrow-down" />
            </div>
            <div v-show="isGroupExpanded('quickMenu')" class="card-body">
              <div class="card-hint">
                快捷菜单为菜单树多选，数量须为 3、4、6、8 或 9 个，且只能选择菜单页。菜单树多选、卡片列与页签等复杂配置请在电脑上完成，
                替代路径：电脑端「系统管理 - 角色管理 - 工作门户」。
              </div>
              <div v-if="(form.quickMenuIdList || []).length" class="tag-wrap">
                <van-tag v-for="id in form.quickMenuIdList" :key="id" plain type="primary" class="wp-tag">
                  {{ menuLabelOf(id) }}
                </van-tag>
              </div>
              <div v-else class="empty-text">当前角色尚未配置快捷菜单</div>
            </div>
          </div>

          <!-- 主要模块 -->
          <div class="wp-card">
            <div class="card-head static">
              <span class="card-name">主要模块</span>
              <span class="card-count">已选 {{ (form.mainModelIdList || []).length }} 个</span>
            </div>
            <div class="card-body">
              <div v-if="selectedMainModels.length" class="tag-wrap">
                <van-tag v-for="m in selectedMainModels" :key="idKey(m.id)" closeable plain type="primary" class="wp-tag"
                  @close="removeMainModel(m.id)">
                  {{ m.moduleName }}（{{ m.tableName }}）
                </van-tag>
              </div>
              <div v-else class="empty-text">请选择 1~3 个模块</div>
              <div class="card-tools">
                <van-button size="small" round type="primary" plain class="tool-btn" @click="openMainModelPicker">
                  选择主要模块
                </van-button>
              </div>
              <div class="card-hint">已选 {{ (form.mainModelIdList || []).length }} 个，至少 1 个、最多 3 个。</div>
            </div>
          </div>

          <!-- 统计分析（业务阶段） -->
          <div class="wp-card">
            <div class="card-head static">
              <span class="card-name">统计分析</span>
              <span class="card-count">{{ form.stats.length }} 项</span>
            </div>
            <div class="card-body">
              <div class="card-tools">
                <van-button size="small" round type="primary" plain class="tool-btn" @click="addStat">
                  新增统计项
                </van-button>
              </div>

              <div v-if="form.stats.length === 0" class="empty-text">暂无统计分析，可点击「新增统计项」</div>

              <div v-for="(stat, index) in form.stats" :key="stat._key" class="stat-card">
                <div class="stat-head" @click="toggleStat(stat._key)">
                  <van-icon class="stat-arrow" :class="{ expanded: isStatExpanded(stat._key) }" name="arrow-down" />
                  <span class="stat-name">{{ getStatTabLabel(stat, index) }}</span>
                  <span class="stat-remove" @click.stop="removeStat(stat._key)">删除</span>
                </div>
                <div v-show="isStatExpanded(stat._key)" class="stat-body">
                  <van-field v-model="stat.name" label="名称" placeholder="模块名+字段名" maxlength="100" />
                  <van-field v-model="stat.remark" label="备注" placeholder="模块名+统计方式+字段名" maxlength="200" />
                  <van-field label="选择模块" readonly is-link :model-value="modelNameOf(stat.modelId)"
                    placeholder="请选择模块" @click="openStatModelPicker(stat)" />
                  <van-field label="统计方式" readonly is-link :model-value="statTypeLabel(stat.statType)"
                    placeholder="请选择统计方式" @click="openStatTypePicker(stat)" />
                  <van-field label="选择字段" readonly is-link :model-value="fieldLabelOf(stat)"
                    placeholder="请选择字段" @click="openStatFieldPicker(stat)" />
                </div>
              </div>
            </div>
          </div>

          <!-- 配置操作 -->
          <div class="wp-card">
            <div class="card-head static">
              <span class="card-name">配置操作</span>
            </div>
            <div class="card-body">
              <div class="card-tools">
                <van-button size="small" round class="tool-btn warn" :loading="autoConfiguring" @click="handleAutoConfig">
                  自动配置
                </van-button>
                <van-button size="small" round class="tool-btn" :disabled="!canPreview" @click="handlePreview">
                  预览
                </van-button>
                <van-button size="small" round class="tool-btn success" :loading="generating" @click="handleGenerate">
                  生成工作门户
                </van-button>
              </div>
              <div class="card-hint">
                自动配置会先补齐角色菜单权限（智配权限），再按角色权限内的菜单与模块填充推荐配置，完成后请核对并保存。
              </div>
              <div class="card-hint">
                页面状态：{{ pageStatusText }}。代码编写、卡片列与页签等复杂配置请在电脑上完成，替代路径：电脑端「系统管理 - 角色管理 - 工作门户」。
              </div>
            </div>
          </div>
        </template>
      </div>

      <div class="panel-footer">
        <van-button round block plain class="footer-btn" @click="closePanel">取消</van-button>
        <van-button round block type="primary" class="footer-btn" :loading="saving" @click="handleSave">保存</van-button>
      </div>
    </div>

    <!-- 选择主要模块（可搜索 + 分页 + 多选，最多 3 个） -->
    <van-popup v-model:show="mainModelVisible" position="bottom" round :z-index="2200" :style="{ height: '82%' }"
      @closed="handleMainModelClosed">
      <div class="picker-page">
        <div class="panel-header" @touchstart="modelSwipe.start" @touchmove="modelSwipe.move" @touchend="modelSwipe.end">
          <span class="drag-indicator"></span>
          <div class="header-title">
            <h3>选择主要模块</h3>
            <span class="header-sub">已选 {{ selectedDialogModelIds.length }} 个，最多 3 个</span>
          </div>
          <van-icon name="cross" size="18" @click="mainModelVisible = false" />
        </div>

        <div class="search-box">
          <van-field v-model="mainModelQuery.moduleName" placeholder="请输入模块名称" clearable class="search-field"
            @keyup.enter="filterMainModelList" />
          <van-field v-model="mainModelQuery.tableName" placeholder="请输入表名称" clearable class="search-field"
            @keyup.enter="filterMainModelList" />
          <div class="search-actions">
            <van-button type="primary" round block size="small" class="search-btn" @click="filterMainModelList">
              查询
            </van-button>
            <van-button round block size="small" class="search-btn" @click="resetMainModelQuery">重置</van-button>
          </div>
        </div>

        <div class="picker-body">
          <van-loading v-if="mainModelDialogLoading" class="panel-loading" size="20px">加载中...</van-loading>

          <van-empty v-else-if="mainModelPagedList.length === 0" description="暂无模块数据" />

          <div v-else class="model-list">
            <div v-for="row in mainModelPagedList" :key="idKey(row.id)" class="model-row"
              @click="toggleDialogModel(row)">
              <van-checkbox class="model-check" :model-value="isDialogModelSelected(row.id)" @click.stop="toggleDialogModel(row)" />
              <div class="model-info">
                <span class="model-name">{{ row.moduleName }}</span>
                <span class="model-table">{{ row.tableName }}</span>
                <span v-if="row.tableComment" class="model-comment">{{ row.tableComment }}</span>
              </div>
            </div>
          </div>

          <div v-if="mainModelDialogTotal > 0" class="pager">
            <span class="pager-btn" :class="{ disabled: mainModelDialogPage <= 1 }" @click="prevMainModelPage">上一页</span>
            <span class="pager-info">第 {{ mainModelDialogPage }} / {{ mainModelTotalPages }} 页 · 共 {{ mainModelDialogTotal }} 条</span>
            <span class="pager-btn" :class="{ disabled: mainModelDialogPage >= mainModelTotalPages }"
              @click="nextMainModelPage">下一页</span>
          </div>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="mainModelVisible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="confirmMainModelSelect">
            确定（已选 {{ selectedDialogModelIds.length }}）
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 统计项选择器（模块 / 统计方式 / 字段） -->
    <van-popup v-model:show="pickerVisible" position="bottom" round :z-index="2200" @closed="afterPickerClosed">
      <div class="picker-header">
        <span class="picker-title">{{ pickerTitle }}</span>
        <span v-if="pickerMode === 'statField'" class="picker-clear" @click="clearPickerValue">清空</span>
        <van-icon name="cross" size="18" @click="pickerVisible = false" />
      </div>
      <van-picker class="wp-picker" :columns="pickerColumns" :model-value="pickerValue" @confirm="handlePickerConfirm"
        @cancel="pickerVisible = false" />
    </van-popup>
  </van-popup>
</template>

<script setup name="MobileRoleWorkPortal">
import { ref, reactive, computed } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog, showLoadingToast, closeToast } from 'vant'
import { getRoleWorkPortalByRole, getRoleWorkPortalDefaults, saveRoleWorkPortal, generateRoleWorkPortal, getRoleWorkPortalConfigJson } from '@/api/lowCode/roleWorkPortal'
import { listPortalModels } from '@/api/lowCode/workPortal'
import { listModelColumnWithParam } from '@/api/lowCode/model'
import { getPageSource } from '@/api/lowCode/dynamicPage'
import { smartAuthRole } from '@/api/system/role'
import { getAppPath } from '@/utils/huidiandian'
import { buildDynamicPageRoutePath } from '@/utils/dynamicPageRoute'
import { buildRoleWorkPortalSfcTemplate } from '@/utils/sfcGenerator'
import { getToken } from '@/utils/auth'
import request from '@/utils/request'

/** 与 doc/sql/portal_workbench_auto_config_all.sql 中提示词 id 保持一致 */
const ROLE_WORK_PORTAL_AUTO_CONFIG_PROMPT_ID = '352010000000000001'
const QUICK_MENU_ALLOWED = new Set([3, 4, 6, 8, 9])

const SELECT_COMPONENT_TYPES = new Set([
  'select', 'radio', 'checkbox', 'checkbox-group', 'cascader', 'switch', 'select-multiple'
])
const NUMBER_COMPONENT_TYPES = new Set(['number', 'input-number'])
/** 与 LowCodeConstants.SYSTEM_FIELDS 保持一致，统计字段候选排除系统保留列 */
const SYSTEM_FIELDS = new Set([
  'id', 'audit_status', 'user_id', 'create_time', 'dept_id', 'update_time', 'unit_id'
])

const emit = defineEmits(['success', 'close'])

const visible = ref(false)
const loading = ref(false)
const saving = ref(false)
const generating = ref(false)
const autoConfiguring = ref(false)
const currentRoleId = ref()
const currentRoleName = ref('')
const displayRoleName = ref('')
const publishStatus = ref('0')
const pageId = ref(null)
const menuOptions = ref([])
const menuTreeOptions = ref([])
const modelOptions = ref([])
const modelFields = ref({})
/** 角色权限范围内的候选数量（不含前端全量模块兜底），供自动配置前置校验 */
const roleMenuCandidateCount = ref(0)
const roleModelCandidateCount = ref(0)

/** 折叠分组（快捷菜单只读分组） */
const expandedGroups = ref(['quickMenu'])
/** 折叠的统计项 key */
const expandedStatKeys = ref([])

const mainModelVisible = ref(false)
const mainModelDialogLoading = ref(false)
const mainModelListAll = ref([])
const mainModelFilteredList = ref([])
const mainModelPagedList = ref([])
const mainModelDialogTotal = ref(0)
const mainModelDialogPage = ref(1)
const mainModelDialogPageSize = ref(10)
const selectedDialogModelIds = ref([])
const mainModelQuery = reactive({
  moduleName: undefined,
  tableName: undefined
})

const pickerVisible = ref(false)
const pickerTitle = ref('')
const pickerColumns = ref([])
const pickerValue = ref([])
const pickerMode = ref('')
const pickerTarget = ref(null)

const resolvedRoleId = computed(() => currentRoleId.value)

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

const mainModelTotalPages = computed(() => {
  return Math.max(1, Math.ceil(mainModelDialogTotal.value / mainModelDialogPageSize.value))
})

const canPreview = computed(() => pageId.value && publishStatus.value === '1')

const pageStatusText = computed(() => {
  if (!pageId.value) {
    return '尚未生成，保存后可点击「生成工作门户」'
  }
  return `页面编号 ${pageId.value}，${publishStatus.value === '1' ? '已发布' : '未发布'}`
})

/** 打开面板 */
function open(roleId, roleName) {
  currentRoleId.value = roleId
  currentRoleName.value = roleName || ''
  displayRoleName.value = roleName || ''
  mainModelVisible.value = false
  pickerVisible.value = false
  resetForm()
  loadPage()
  visible.value = true
}

/** 关闭面板 */
function closePanel() {
  visible.value = false
}

/** 分组折叠 */
function isGroupExpanded(key) {
  return expandedGroups.value.indexOf(key) > -1
}

function toggleGroup(key) {
  expandedGroups.value = isGroupExpanded(key)
    ? expandedGroups.value.filter(item => item !== key)
    : [...expandedGroups.value, key]
}

/** 统计项折叠 */
function isStatExpanded(key) {
  return expandedStatKeys.value.indexOf(key) > -1
}

function toggleStat(key) {
  expandedStatKeys.value = isStatExpanded(key)
    ? expandedStatKeys.value.filter(item => item !== key)
    : [...expandedStatKeys.value, key]
}

/** 表单重置 */
function resetForm() {
  form.id = undefined
  form.roleId = resolvedRoleId.value
  form.portalName = ''
  form.remark = ''
  form.quickMenuIdList = []
  form.mainModelIdList = []
  form.stats = []
  pageId.value = null
  publishStatus.value = '0'
  menuOptions.value = []
  menuTreeOptions.value = []
  modelOptions.value = []
  modelFields.value = {}
  expandedGroups.value = ['quickMenu']
  expandedStatKeys.value = []
  mainModelListAll.value = []
  mainModelFilteredList.value = []
  mainModelPagedList.value = []
  mainModelDialogTotal.value = 0
  mainModelDialogPage.value = 1
  selectedDialogModelIds.value = []
  roleMenuCandidateCount.value = 0
  roleModelCandidateCount.value = 0
}

/** 加载角色工作门户配置 */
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
    displayRoleName.value = defaults.roleName || currentRoleName.value || displayRoleName.value
    menuOptions.value = normalizeMenuOptions(defaults.menus)
    menuTreeOptions.value = normalizeMenuTree(defaults.menuTree)
    roleMenuCandidateCount.value = menuOptions.value.length
    const roleModels = normalizeModelOptions(defaults.models)
    roleModelCandidateCount.value = roleModels.length
    if (!menuTreeOptions.value.length && menuOptions.value.length) {
      menuTreeOptions.value = menuOptions.value.map(m => ({
        id: idKey(m.id),
        label: m.menuName,
        menuType: 'C',
        disabled: false
      }))
    }
    modelOptions.value = roleModels
    modelFields.value = normalizeModelFieldsMap(defaults.modelFields)
    // 后端未返回模块时，回退拉取全部模块，避免「主要模块」选择为空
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
      pageId.value = cfg.pageId
      publishStatus.value = cfg.publishStatus || '0'
    } else {
      form.id = undefined
      form.roleId = resolvedRoleId.value
      form.portalName = defaults.portalName || (displayRoleName.value + '工作门户')
      form.remark = defaults.remark || ''
      form.quickMenuIdList = (defaults.quickMenuIds || []).map(v => idKey(v))
      form.mainModelIdList = (defaults.mainModelIds || []).map(v => idKey(v))
      form.stats = (defaults.stats || [])
        .filter(s => s?.columnName && !SYSTEM_FIELDS.has(String(s.columnName).toLowerCase()))
        .map((s, idx) => ({
          ...s,
          _key: 'd_' + idx,
          modelId: s.modelId != null ? idKey(s.modelId) : undefined
        }))
      pageId.value = null
      publishStatus.value = '0'
    }
    ensureMenuTreeCoversSelection(form.quickMenuIdList)
    form.quickMenuIdList = filterSelectableMenuIds(form.quickMenuIdList)
    expandedStatKeys.value = form.stats.length ? [String(form.stats[0]._key)] : []
    // 预加载主要模块/统计项字段，避免选择字段为空
    const preloadIds = new Set([
      ...(form.mainModelIdList || []),
      ...form.stats.map(s => s.modelId).filter(Boolean)
    ].map(id => idKey(id)))
    await Promise.all(Array.from(preloadIds).map(id => ensureModelFields(id).catch(() => {})))
  } catch (e) {
    console.error(e)
    showToast('加载角色工作门户配置失败')
  } finally {
    loading.value = false
  }
}

/** 仅刷新角色权限候选（菜单/模块），不覆盖表单已填值 */
async function refreshRoleCandidates() {
  const defaultsRes = await getRoleWorkPortalDefaults(resolvedRoleId.value)
  const defaults = defaultsRes.data || {}
  menuOptions.value = normalizeMenuOptions(defaults.menus)
  menuTreeOptions.value = normalizeMenuTree(defaults.menuTree)
  roleMenuCandidateCount.value = menuOptions.value.length
  const roleModels = normalizeModelOptions(defaults.models)
  roleModelCandidateCount.value = roleModels.length
  if (!menuTreeOptions.value.length && menuOptions.value.length) {
    menuTreeOptions.value = menuOptions.value.map(m => ({
      id: idKey(m.id),
      label: m.menuName,
      menuType: 'C',
      disabled: false
    }))
  }
  modelOptions.value = roleModels
  modelFields.value = normalizeModelFieldsMap(defaults.modelFields)
  if (!modelOptions.value.length) {
    try {
      const modelsRes = await listPortalModels()
      modelOptions.value = normalizeModelOptions(modelsRes.data)
    } catch (e) {
      console.warn('回退加载模块列表失败', e)
    }
  }
  return defaults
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

function normalizeModelFieldsMap(raw) {
  const result = {}
  if (!raw || typeof raw !== 'object') {
    return result
  }
  Object.keys(raw).forEach(k => {
    const item = raw[k] || { selectFields: [], numberFields: [] }
    result[idKey(k)] = {
      selectFields: (item.selectFields || []).filter(f => f?.columnName && !SYSTEM_FIELDS.has(String(f.columnName).toLowerCase())),
      numberFields: (item.numberFields || []).filter(f => f?.columnName && !SYSTEM_FIELDS.has(String(f.columnName).toLowerCase()))
    }
  })
  return result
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

/** 已选快捷菜单的名称 */
function menuLabelOf(id) {
  const key = idKey(id)
  let found = ''
  const walk = (nodes) => {
    for (const n of nodes || []) {
      if (found) return
      if (idKey(n.id) === key) {
        found = n.label || ''
        return
      }
      if (n.children) walk(n.children)
    }
  }
  walk(menuTreeOptions.value)
  if (!found) {
    const flat = (menuOptions.value || []).find(m => idKey(m.id) === key)
    found = flat ? flat.menuName : ''
  }
  return found || ('菜单 ' + key)
}

/* ---------------- 主要模块选择 ---------------- */

function openMainModelPicker() {
  mainModelDialogLoading.value = true
  selectedDialogModelIds.value = [...(form.mainModelIdList || [])].map(id => idKey(id))
  mainModelQuery.moduleName = undefined
  mainModelQuery.tableName = undefined
  mainModelDialogPage.value = 1
  mainModelVisible.value = true
  listPortalModels().then(modelsRes => {
    const allModels = normalizeModelOptions(modelsRes.data)
    // 合并进 modelOptions，保证已选标签与统计下拉能解析名称
    const merged = new Map()
    ;[...modelOptions.value, ...allModels].forEach(m => merged.set(idKey(m.id), m))
    modelOptions.value = Array.from(merged.values())
    mainModelListAll.value = allModels.length ? allModels : modelOptions.value
    filterMainModelList()
  }).catch(() => {
    if (modelOptions.value.length) {
      mainModelListAll.value = modelOptions.value
      filterMainModelList()
    } else {
      showToast('加载模块列表失败')
      mainModelVisible.value = false
    }
  }).finally(() => {
    mainModelDialogLoading.value = false
  })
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

function resetMainModelQuery() {
  mainModelQuery.moduleName = undefined
  mainModelQuery.tableName = undefined
  mainModelDialogPage.value = 1
  filterMainModelList()
}

function updateMainModelPagedList() {
  mainModelDialogTotal.value = mainModelFilteredList.value.length
  const start = (mainModelDialogPage.value - 1) * mainModelDialogPageSize.value
  mainModelPagedList.value = mainModelFilteredList.value.slice(start, start + mainModelDialogPageSize.value)
}

function prevMainModelPage() {
  if (mainModelDialogPage.value <= 1) {
    return
  }
  mainModelDialogPage.value--
  updateMainModelPagedList()
}

function nextMainModelPage() {
  if (mainModelDialogPage.value >= mainModelTotalPages.value) {
    return
  }
  mainModelDialogPage.value++
  updateMainModelPagedList()
}

function isDialogModelSelected(id) {
  return selectedDialogModelIds.value.some(item => isSameModelId(item, id))
}

/** 跨页保留勾选结果（与 PC 版 reserve-selection 口径一致），最多 3 个 */
function toggleDialogModel(row) {
  const key = idKey(row.id)
  if (isDialogModelSelected(key)) {
    selectedDialogModelIds.value = selectedDialogModelIds.value.filter(item => !isSameModelId(item, key))
    return
  }
  if (selectedDialogModelIds.value.length >= 3) {
    showToast('主要模块最多选择 3 个')
    return
  }
  selectedDialogModelIds.value = [...selectedDialogModelIds.value, key]
}

function confirmMainModelSelect() {
  const ids = selectedDialogModelIds.value.map(id => idKey(id)).filter(Boolean)
  if (ids.length < 1 || ids.length > 3) {
    showToast('主要模块至少选择 1 个、最多 3 个')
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
  mainModelVisible.value = false
  ids.forEach(id => {
    ensureModelFields(id).catch(() => {})
  })
}

function handleMainModelClosed() {
  mainModelListAll.value = []
  mainModelFilteredList.value = []
  mainModelPagedList.value = []
  mainModelDialogTotal.value = 0
  mainModelDialogPage.value = 1
  selectedDialogModelIds.value = []
  mainModelQuery.moduleName = undefined
  mainModelQuery.tableName = undefined
  mainModelDialogLoading.value = false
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

/* ---------------- 统计分析（业务阶段） ---------------- */

function modelNameOf(modelId) {
  const key = idKey(modelId)
  const m = modelOptions.value.find(x => idKey(x.id) === key)
  return m ? m.moduleName : ''
}

function statTypeLabel(statType) {
  if (statType === 'number') {
    return '数量统计'
  }
  if (statType === 'category') {
    return '分类统计'
  }
  return ''
}

function getStatFields(stat) {
  if (!stat.modelId || !stat.statType) return []
  const key = idKey(stat.modelId)
  const fields = modelFields.value[key] || {}
  return stat.statType === 'number' ? (fields.numberFields || []) : (fields.selectFields || [])
}

/** 字段注释（PC 版 fillStatNames 的取值口径） */
function fieldCommentOf(stat) {
  const fields = getStatFields(stat)
  const f = fields.find(x => x.columnName === stat.columnName)
  return f ? (f.columnComment || f.columnName) : (stat.columnName || '')
}

/** 字段展示文案（PC 版字段下拉的 option label 口径） */
function fieldLabelOf(stat) {
  const fields = getStatFields(stat)
  const f = fields.find(x => x.columnName === stat.columnName)
  if (f) {
    return (f.columnComment || f.columnName) + (f.columnComment ? ' (' + f.columnName + ')' : '')
  }
  return stat.columnName || ''
}

function classifyModelColumns(columns) {
  const selectFields = []
  const numberFields = []
  ;(columns || []).forEach(col => {
    if (!col?.columnName || col.delFlag === '2' || SYSTEM_FIELDS.has(String(col.columnName).toLowerCase())) {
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
  const typeLabel = statTypeLabel(stat.statType)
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
  if (!isStatExpanded(key)) {
    expandedStatKeys.value = [...expandedStatKeys.value, key]
  }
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

function removeStat(key) {
  const idx = form.stats.findIndex(s => String(s._key) === String(key))
  if (idx < 0) {
    return
  }
  showConfirmDialog({
    title: '删除确认',
    message: '确认删除该统计项？'
  }).then(() => {
    form.stats.splice(idx, 1)
    expandedStatKeys.value = expandedStatKeys.value.filter(item => String(item) !== String(key))
  }).catch(() => {})
}

/* ---------------- 统计项选择器 ---------------- */

function openPicker(mode, title, columns, value, stat) {
  pickerMode.value = mode
  pickerTitle.value = title
  pickerColumns.value = columns
  pickerValue.value = value
  pickerTarget.value = stat
  pickerVisible.value = true
}

function openStatModelPicker(stat) {
  const models = selectedMainModels.value
  if (!models.length) {
    showToast('请先选择主要模块')
    return
  }
  openPicker(
    'statModel',
    '选择模块',
    models.map(m => ({ text: m.moduleName, value: idKey(m.id) })),
    stat.modelId ? [idKey(stat.modelId)] : [],
    stat
  )
}

function openStatTypePicker(stat) {
  openPicker(
    'statType',
    '选择统计方式',
    [{ text: '分类统计', value: 'category' }, { text: '数量统计', value: 'number' }],
    stat.statType ? [stat.statType] : [],
    stat
  )
}

async function openStatFieldPicker(stat) {
  if (!stat.modelId) {
    showToast('请先选择模块')
    return
  }
  if (!stat.statType) {
    showToast('请先选择统计方式')
    return
  }
  try {
    await ensureModelFields(stat.modelId)
    const fields = getStatFields(stat)
    if (!fields.length) {
      showToast(stat.statType === 'number'
        ? '当前模块暂无可用的数量统计字段'
        : '当前模块暂无可用的分类统计字段')
      return
    }
    openPicker(
      'statField',
      '选择字段',
      fields.map(f => ({
        text: (f.columnComment || f.columnName) + (f.columnComment ? ' (' + f.columnName + ')' : ''),
        value: f.columnName
      })),
      stat.columnName ? [stat.columnName] : [],
      stat
    )
  } catch (e) {
    console.warn('加载模块字段失败', e)
    showToast('加载字段列表失败')
  }
}

function handlePickerConfirm({ selectedOptions }) {
  const option = selectedOptions && selectedOptions[0]
  const stat = pickerTarget.value
  if (!option || !stat) {
    pickerVisible.value = false
    return
  }
  if (pickerMode.value === 'statModel') {
    stat.modelId = option.value
    onStatModelChange(stat)
  } else if (pickerMode.value === 'statType') {
    stat.statType = option.value
    onStatTypeChange(stat)
  } else if (pickerMode.value === 'statField') {
    stat.columnName = option.value
    fillStatNames(stat)
  }
  pickerVisible.value = false
}

/** 字段支持清空，与 PC 版 clearable 口径一致 */
function clearPickerValue() {
  const stat = pickerTarget.value
  if (stat && pickerMode.value === 'statField') {
    stat.columnName = undefined
  }
  pickerVisible.value = false
}

function afterPickerClosed() {
  pickerMode.value = ''
  pickerTitle.value = ''
  pickerColumns.value = []
  pickerValue.value = []
  pickerTarget.value = null
}

/* ---------------- 自动配置（智配） ---------------- */

/** 从 SSE data 行提取文本片段 */
function extractStreamChunkText(rawContent) {
  const text = (rawContent || '').trim()
  if (!text || text === '[DONE]') {
    return ''
  }
  try {
    const parsed = JSON.parse(text)
    if (parsed && typeof parsed === 'object') {
      if (parsed.content != null) {
        return String(parsed.content)
      }
      if (parsed.choices?.[0]?.delta?.content != null) {
        return String(parsed.choices[0].delta.content)
      }
      return ''
    }
  } catch (e) {
    // 非 JSON 对象，按原样追加
  }
  return text
}

async function streamAiRecommend(promptContent) {
  const taskId = 'role_wp_auto_' + Date.now() + '_' + Math.random().toString(36).slice(2, 8)
  const response = await fetch(`${import.meta.env.VITE_APP_BASE_API}/ai/chat/stream`, {
    method: 'POST',
    headers: {
      Authorization: 'Bearer ' + getToken(),
      'Content-Type': 'application/json',
      Accept: 'text/event-stream'
    },
    body: JSON.stringify({
      content: promptContent,
      taskId
    })
  })
  if (!response.ok) {
    throw new Error('AI 请求失败: HTTP ' + response.status)
  }
  const contentType = response.headers.get('content-type') || ''
  if (contentType.includes('application/json')) {
    const errJson = await response.json().catch(() => ({}))
    throw new Error(errJson.msg || 'AI 推荐执行失败')
  }
  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  let fullText = ''
  try {
    while (true) {
      const { value, done } = await reader.read()
      if (value) {
        buffer += decoder.decode(value, { stream: true })
      }
      let lineBreakIdx
      while ((lineBreakIdx = buffer.indexOf('\n')) >= 0) {
        const line = buffer.slice(0, lineBreakIdx).replace(/\r$/, '')
        buffer = buffer.slice(lineBreakIdx + 1)
        if (!line.startsWith('data:')) {
          continue
        }
        const content = line.slice(5)
        if (content === '[DONE]') {
          return fullText
        }
        if (content !== '') {
          const chunkText = extractStreamChunkText(content)
          if (chunkText) {
            fullText += chunkText
          }
        }
      }
      if (done) {
        break
      }
    }
  } finally {
    reader.releaseLock()
  }
  return fullText
}

/**
 * 将 JSON 文本中 ≥15 位的裸整数改为字符串，避免雪花 ID 经 JSON.parse 丢失精度。
 * 仅处理结构位置上的数字字面量，不改动已有字符串内容。
 */
function quoteLargeJsonIntegers(jsonText) {
  if (!jsonText) {
    return jsonText
  }
  let out = ''
  let inString = false
  let escaped = false
  for (let i = 0; i < jsonText.length; i++) {
    const ch = jsonText[i]
    if (inString) {
      out += ch
      if (escaped) {
        escaped = false
      } else if (ch === '\\') {
        escaped = true
      } else if (ch === '"') {
        inString = false
      }
      continue
    }
    if (ch === '"') {
      inString = true
      out += ch
      continue
    }
    if ((ch === '-' || (ch >= '0' && ch <= '9')) && (i === 0 || /[:,\[{\s]/.test(jsonText[i - 1]))) {
      let j = i
      if (jsonText[j] === '-') {
        j++
      }
      const digitStart = j
      while (j < jsonText.length && jsonText[j] >= '0' && jsonText[j] <= '9') {
        j++
      }
      const digitCount = j - digitStart
      const next = jsonText[j]
      const isIntegerLiteral = digitCount > 0 && (next === undefined || /[,\]}\s]/.test(next))
      if (isIntegerLiteral && digitCount >= 15) {
        out += '"' + jsonText.slice(i, j) + '"'
        i = j - 1
        continue
      }
    }
    out += ch
  }
  return out
}

function tryParseJsonObject(text) {
  if (!text || !text.trim().startsWith('{')) {
    return null
  }
  try {
    return JSON.parse(quoteLargeJsonIntegers(text))
  } catch (e) {
    return null
  }
}

/** 从 AI 文本中提取 JSON 对象 */
function extractJsonObject(raw) {
  if (!raw || typeof raw !== 'string') {
    return null
  }
  let text = raw.trim()
  if (text.startsWith('```')) {
    const firstNl = text.indexOf('\n')
    const lastFence = text.lastIndexOf('```')
    if (firstNl > 0 && lastFence > firstNl) {
      text = text.slice(firstNl + 1, lastFence).trim()
      if (text.startsWith('json')) {
        text = text.slice(4).trim()
      }
    }
  }
  const direct = tryParseJsonObject(text)
  if (direct) {
    return direct
  }
  const start = text.indexOf('{')
  if (start < 0) {
    return null
  }
  let depth = 0
  for (let i = start; i < text.length; i++) {
    const ch = text[i]
    if (ch === '{') depth++
    else if (ch === '}') {
      depth--
      if (depth === 0) {
        return tryParseJsonObject(text.slice(start, i + 1))
      }
    }
  }
  return null
}

function normalizeAiIdList(list) {
  if (!Array.isArray(list)) {
    return []
  }
  return list.map(v => {
    if (v && typeof v === 'object') {
      return idKey(v.id ?? v.menuId ?? v.modelId)
    }
    return idKey(v)
  }).filter(Boolean)
}

async function applyAiAutoConfigResult(resultText) {
  const parsed = extractJsonObject(resultText)
  if (!parsed) {
    showToast('未能解析 AI 返回的 JSON，请重试')
    return
  }
  let quickIds = filterSelectableMenuIds(normalizeAiIdList(parsed.quickMenuIds || parsed.quick_menu_ids))
  if (quickIds.length > 0 && !QUICK_MENU_ALLOWED.has(quickIds.length)) {
    const allowed = [9, 8, 6, 4, 3]
    const target = allowed.find(n => quickIds.length >= n) || quickIds.length
    quickIds = quickIds.slice(0, target)
  }
  let mainIds = normalizeAiIdList(
    parsed.mainModelIds || parsed.main_model_ids || parsed.mainModels || parsed.main_models
  )
  const knownModelIds = new Set((modelOptions.value || []).map(m => idKey(m.id)))
  const rawMainCount = mainIds.length
  if (knownModelIds.size) {
    mainIds = mainIds.filter(id => knownModelIds.has(id))
  }
  if (mainIds.length > 3) {
    mainIds = mainIds.slice(0, 3)
  }
  if (!mainIds.length) {
    if (rawMainCount > 0 && knownModelIds.size) {
      console.warn('AI 返回的主要模块 ID 与候选列表不匹配', {
        raw: normalizeAiIdList(parsed.mainModelIds || parsed.main_model_ids || parsed.mainModels || parsed.main_models),
        knownSample: Array.from(knownModelIds).slice(0, 5)
      })
    }
    if (!quickIds.length) {
      showToast('AI 未推荐任何配置（快捷菜单与主要模块均为空），请确认该角色已分配菜单/模块权限，或改为手动配置')
    } else {
      showToast('AI 未返回有效的主要模块，请检查候选模块或手动选择')
    }
    return
  }

  const rawStats = Array.isArray(parsed.stats) ? parsed.stats : []
  const mainIdSet = new Set(mainIds)
  const stats = []
  for (const s of rawStats) {
    if (!s) continue
    const modelId = idKey(s.modelId ?? s.model_id)
    const statType = s.statType === 'number' || s.stat_type === 'number' ? 'number' : 'category'
    const columnName = s.columnName || s.column_name
    if (!modelId || !columnName || !mainIdSet.has(modelId)) {
      continue
    }
    stats.push({
      _key: 'ai_' + Date.now() + '_' + Math.random().toString(36).slice(2, 7),
      name: s.name || '',
      remark: s.remark || '',
      modelId,
      statType,
      columnName,
      orderNum: stats.length
    })
  }

  form.quickMenuIdList = quickIds
  form.mainModelIdList = mainIds
  form.stats = stats
  expandedStatKeys.value = form.stats.map(s => String(s._key))
  ensureMenuTreeCoversSelection(form.quickMenuIdList)

  await Promise.all(mainIds.map(id => ensureModelFields(id).catch(() => {})))
  form.stats.forEach(stat => {
    if (!stat.name || !stat.remark) {
      fillStatNames(stat)
    }
  })

  showSuccessToast('已填充 AI 推荐，请确认后点击「保存」')
}

async function handleAutoConfig() {
  if (resolvedRoleId.value === undefined || resolvedRoleId.value === null || resolvedRoleId.value === '') {
    showToast('角色编号无效')
    return
  }
  if (autoConfiguring.value) {
    return
  }
  autoConfiguring.value = true
  showLoadingToast({ message: '正在自动配置，请稍候...', forbidClick: true, duration: 0 })
  try {
    // 无菜单时先智配权限，写入角色菜单后再拉候选，避免空候选导致 AI 返回空数组
    if (roleMenuCandidateCount.value === 0) {
      showLoadingToast({ message: '当前角色未分配菜单，正在智能推荐菜单权限...', forbidClick: true, duration: 0 })
      await smartAuthRole(resolvedRoleId.value)
      await refreshRoleCandidates()
      if (roleMenuCandidateCount.value === 0) {
        closeToast()
        showToast('智能推荐后仍无可用菜单，请手动为该角色分配菜单权限后再试')
        return
      }
      showLoadingToast({ message: '菜单权限已推荐，正在自动配置工作门户...', forbidClick: true, duration: 0 })
    }
    if (roleModelCandidateCount.value === 0 && !modelOptions.value.length) {
      closeToast()
      showToast('当前角色无可用业务模块候选，无法自动配置主要模块。请先分配模块权限或手动选择模块。')
      return
    }
    const promptRes = await request({
      url: '/ai/prompt/detail',
      method: 'get',
      params: {
        id: ROLE_WORK_PORTAL_AUTO_CONFIG_PROMPT_ID,
        roleId: String(resolvedRoleId.value)
      }
    })
    const promptContent = promptRes.content || ''
    if (!promptContent) {
      closeToast()
      showToast('自动配置提示词为空，请确认已执行 SQL 种子并同步提示词')
      return
    }
    const resultText = await streamAiRecommend(promptContent)
    if (!resultText || !resultText.trim()) {
      closeToast()
      showToast('AI 返回为空，请稍后重试')
      return
    }
    closeToast()
    await applyAiAutoConfigResult(resultText)
  } catch (e) {
    console.error('自动配置失败', e)
    closeToast()
    showToast(e?.message || '自动配置失败')
  } finally {
    autoConfiguring.value = false
  }
}

/* ---------------- 保存 / 生成 / 预览 ---------------- */

/** 基础配置校验，规则与 PC 版表单 rules 一致 */
function validateBase() {
  if (!form.portalName || !String(form.portalName).trim()) {
    showToast('工作门户名称不能为空')
    return false
  }
  const menuCount = (form.quickMenuIdList || []).length
  if (!QUICK_MENU_ALLOWED.has(menuCount)) {
    showToast('快捷菜单数量必须是 3、4、6、8 或 9 个，请在电脑上完成调整')
    return false
  }
  const modelCount = (form.mainModelIdList || []).length
  if (modelCount < 1 || modelCount > 3) {
    showToast('主要模块至少 1 个、最多 3 个')
    return false
  }
  return true
}

function validateStats(message) {
  for (const s of form.stats) {
    if (!s.modelId || !s.statType || !s.columnName) {
      showToast(message)
      return false
    }
  }
  return true
}

/** 提交结构与 PC 版 buildPayload 逐字一致 */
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

async function handleSave() {
  if (!validateBase()) {
    return
  }
  if (!validateStats('请完善统计分析的模块、统计方式和字段')) {
    return
  }
  saving.value = true
  try {
    await saveRoleWorkPortal(buildPayload())
    showSuccessToast('保存成功')
    emit('success')
    await loadPage()
  } catch (e) {
    // 请求异常已由请求层提示
  } finally {
    saving.value = false
  }
}

function handleGenerate() {
  if (!validateBase()) {
    return
  }
  if (!validateStats('请完善统计分析后再生成')) {
    return
  }
  showConfirmDialog({
    title: '生成工作门户',
    message: '将保存配置并生成工作门户页面、数据服务与菜单，是否继续？'
  }).then(() => {
    generating.value = true
    return saveRoleWorkPortal(buildPayload())
  }).then(() => {
    return getRoleWorkPortalConfigJson(resolvedRoleId.value)
  }).then(res => {
    const configJson = res.data
    const vueSource = buildRoleWorkPortalSfcTemplate(configJson)
    return generateRoleWorkPortal(resolvedRoleId.value, vueSource)
  }).then(() => {
    showSuccessToast('生成工作门户成功')
    emit('success')
    return loadPage()
  }).catch(() => {
    // 取消或请求异常
  }).finally(() => {
    generating.value = false
  })
}

async function handlePreview() {
  if (!canPreview.value) {
    showToast('请先生成工作门户后再预览')
    return
  }
  showLoadingToast({ message: '正在打开预览...', forbidClick: true, duration: 0 })
  let page = null
  try {
    const res = await getPageSource(pageId.value, true)
    page = res.data
  } catch (e) {
    console.error(e)
    closeToast()
    showToast('预览失败，请稍后重试')
    return
  }
  if (!page?.pageCode) {
    closeToast()
    showToast('页面信息不完整，请重新生成后再预览')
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
  closeToast()
}

/** 顶部下滑手势关闭弹层 */
function createSwipeClose(close) {
  let startY = 0
  let offset = 0
  return {
    start(event) {
      const touch = event.touches && event.touches[0]
      if (!touch) {
        return
      }
      startY = touch.clientY
      offset = 0
    },
    move(event) {
      const touch = event.touches && event.touches[0]
      if (!touch) {
        return
      }
      offset = touch.clientY - startY
    },
    end() {
      if (offset > 60) {
        close()
      }
      offset = 0
    }
  }
}

const panelSwipe = createSwipeClose(closePanel)
const modelSwipe = createSwipeClose(() => {
  mainModelVisible.value = false
})

/** 弹层关闭后清理数据，并通知弹层场景的父级 */
function handleClosed() {
  resetForm()
  loading.value = false
  saving.value = false
  generating.value = false
  autoConfiguring.value = false
  closeToast()
  emit('close')
}

defineExpose({
  open
})
</script>

<style lang="scss" scoped>
.wp-page {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.picker-page {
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
  gap: 8px;
  min-height: 56px;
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

  .header-title {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    justify-content: center;
    gap: 2px;
    padding: 8px 0;

    h3 {
      margin: 0;
      font-size: 16px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .header-sub {
      font-size: 12px;
      color: #94A3B8;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .van-icon {
    flex-shrink: 0;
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
  padding: 12px;
  min-width: 0;

  .panel-loading {
    display: flex;
    justify-content: center;
    padding: 32px 0;
  }
}

.wp-card {
  background: #fff;
  border-radius: 16px;
  padding: 4px 0 10px;
  margin-bottom: 10px;
  min-width: 0;

  .card-title {
    padding: 12px 16px 4px;
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
  }

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-height: 48px;
    padding: 0 16px;
    min-width: 0;

    .card-name {
      flex: 1;
      min-width: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .card-count {
      flex-shrink: 0;
      font-size: 12px;
      color: #94A3B8;
    }

    .card-arrow {
      flex-shrink: 0;
      font-size: 14px;
      color: #64748B;
      transition: transform 0.2s;

      &.expanded {
        transform: rotate(180deg);
      }
    }
  }

  .card-body {
    min-width: 0;
    padding-top: 2px;

    :deep(.van-field__label) {
      width: 76px;
    }

    :deep(.van-field__control) {
      min-width: 0;
      font-size: 14px;
      word-break: break-all;
    }
  }

  .card-tools {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    padding: 4px 16px 2px;

    .tool-btn {
      min-height: 44px;
      padding: 0 16px;
      font-size: 13px;

      &.warn {
        color: #D97706;
        border-color: #FDE68A;
        background: #FFFBEB;
      }

      &.success {
        color: #059669;
        border-color: #A7F3D0;
        background: #ECFDF5;
      }
    }
  }

  .card-hint {
    padding: 6px 16px 0;
    font-size: 12px;
    line-height: 1.6;
    color: #94A3B8;
    word-break: break-all;
  }

  .empty-text {
    padding: 10px 16px 4px;
    font-size: 12px;
    color: #94A3B8;
  }

  .tag-wrap {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 6px;
    padding: 8px 16px 2px;
    min-width: 0;

    .wp-tag {
      max-width: 100%;
      height: auto;
      min-height: 28px;
      padding: 4px 10px;
      font-size: 12px;
      line-height: 1.4;
      white-space: normal;
      word-break: break-all;

      :deep(.van-tag__close) {
        min-width: 20px;
        font-size: 14px;
      }
    }
  }
}

.stat-card {
  margin: 8px 12px 0;
  border: 1px solid #F1F5F9;
  border-radius: 12px;
  overflow: hidden;
  min-width: 0;

  .stat-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-height: 48px;
    padding: 0 12px;
    background: #F8FAFC;
    min-width: 0;

    .stat-arrow {
      flex-shrink: 0;
      font-size: 14px;
      color: #64748B;
      transition: transform 0.2s;

      &.expanded {
        transform: rotate(180deg);
      }
    }

    .stat-name {
      flex: 1;
      min-width: 0;
      font-size: 14px;
      font-weight: 600;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .stat-remove {
      flex-shrink: 0;
      display: inline-flex;
      align-items: center;
      justify-content: flex-end;
      min-width: 44px;
      min-height: 44px;
      font-size: 12px;
      color: #EF4444;
    }
  }

  .stat-body {
    min-width: 0;
    background: #fff;
    padding-bottom: 4px;

    :deep(.van-field__label) {
      width: 76px;
    }

    :deep(.van-field__control) {
      min-width: 0;
      font-size: 14px;
      word-break: break-all;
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

/* 主要模块选择 */
.search-box {
  margin: 12px 12px 0;
  padding: 8px 12px 12px;
  background: #fff;
  border-radius: 16px;
  flex-shrink: 0;

  .search-field {
    min-height: 44px;
    padding: 8px 0;
    background: transparent;

    :deep(.van-field__control) {
      font-size: 14px;
      min-width: 0;
    }
  }

  .search-actions {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-top: 6px;

    .search-btn {
      flex: 1;
      min-height: 44px;
    }
  }
}

.picker-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 8px 12px 12px;
  min-width: 0;

  .panel-loading {
    display: flex;
    justify-content: center;
    padding: 32px 0;
  }
}

.model-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
}

.model-row {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  min-height: 56px;
  padding: 12px 14px;
  background: #fff;
  border-radius: 12px;
  min-width: 0;

  .model-check {
    flex-shrink: 0;
    min-height: 24px;
    display: flex;
    align-items: center;
  }

  .model-info {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 4px;

    .model-name {
      font-size: 14px;
      font-weight: 600;
      color: #0F172A;
      word-break: break-all;
    }

    .model-table {
      font-size: 12px;
      color: #64748B;
      word-break: break-all;
    }

    .model-comment {
      font-size: 12px;
      color: #94A3B8;
      word-break: break-all;
    }
  }
}

.pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 12px 0 4px;
  min-width: 0;

  .pager-btn {
    flex-shrink: 0;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 76px;
    min-height: 44px;
    padding: 0 12px;
    border-radius: 22px;
    background: #EFF6FF;
    color: #3B82F6;
    font-size: 13px;
    font-weight: 600;

    &.disabled {
      background: #F1F5F9;
      color: #CBD5E1;
    }
  }

  .pager-info {
    flex: 1;
    min-width: 0;
    text-align: center;
    font-size: 12px;
    color: #94A3B8;
    word-break: break-all;
  }
}

/* 统计项选择器 */
.picker-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  min-height: 52px;
  padding: 0 16px;
  background: #fff;
  border-bottom: 1px solid #F1F5F9;

  .picker-title {
    flex: 1;
    min-width: 0;
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .picker-clear {
    flex-shrink: 0;
    display: inline-flex;
    align-items: center;
    justify-content: flex-end;
    min-width: 44px;
    min-height: 44px;
    font-size: 13px;
    color: #3B82F6;
  }

  .van-icon {
    flex-shrink: 0;
    min-width: 44px;
    min-height: 44px;
    display: flex;
    align-items: center;
    justify-content: flex-end;
    color: #64748B;
  }
}

.wp-picker {
  min-width: 0;

  :deep(.van-picker__toolbar) {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  :deep(.van-picker__cancel),
  :deep(.van-picker__confirm) {
    flex: 1;
    min-height: 44px;
    padding: 0;
  }

  :deep(.van-picker__title) {
    flex: 1;
    min-width: 0;
    text-align: center;
  }
}
</style>
