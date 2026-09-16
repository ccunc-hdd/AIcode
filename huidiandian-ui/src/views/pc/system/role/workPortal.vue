<template>
  <div class="app-container role-work-portal">
    <div class="lc-operation-toolbar mb8">
      <el-button icon="Back" @click="goBack">返回</el-button>
      <el-button type="primary" icon="Check" :loading="saving" @click="handleSave">保存配置</el-button>
      <el-button type="success" icon="Promotion" :loading="generating" @click="handleGenerate">生成工作门户</el-button>
      <el-button icon="View" :disabled="!canPreview" @click="handlePreview">预览</el-button>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="120px" v-loading="loading">
      <el-card shadow="never" class="mb16">
        <template #header>
          <span>基础配置（角色：{{ roleName }}）</span>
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
              <el-select v-model="form.quickMenuIdList" multiple filterable placeholder="选择 3/4/6/8/9 个菜单"
                style="width: 100%">
                <el-option v-for="m in menuOptions" :key="m.id" :label="m.menuName" :value="m.id" />
              </el-select>
              <div class="form-tip">已选 {{ form.quickMenuIdList.length }} 个，仅允许 3、4、6、8 或 9 个</div>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="主要模块" prop="mainModelIdList">
              <el-select v-model="form.mainModelIdList" multiple filterable placeholder="选择 1~3 个模块"
                style="width: 100%">
                <el-option v-for="m in modelOptions" :key="m.id" :label="m.moduleName + ' (' + m.tableName + ')'"
                  :value="m.id" />
              </el-select>
              <div class="form-tip">已选 {{ form.mainModelIdList.length }} 个，至少 1 个、最多 3 个</div>
            </el-form-item>
          </el-col>
        </el-row>
      </el-card>

      <el-card shadow="never">
        <template #header>
          <div class="stat-header">
            <span>统计分析</span>
            <el-button type="primary" plain icon="Plus" @click="addStat">新增统计项</el-button>
          </div>
        </template>
        <div v-for="(stat, index) in form.stats" :key="stat._key" class="stat-row">
          <el-row :gutter="12">
            <el-col :span="5">
              <el-form-item label="名称">
                <el-input v-model="stat.name" placeholder="模块名+字段名" />
              </el-form-item>
            </el-col>
            <el-col :span="5">
              <el-form-item label="备注">
                <el-input v-model="stat.remark" placeholder="模块名+统计方式+字段名" />
              </el-form-item>
            </el-col>
            <el-col :span="4">
              <el-form-item label="选择模块">
                <el-select v-model="stat.modelId" filterable placeholder="模块" style="width: 100%"
                  @change="() => onStatModelChange(stat)">
                  <el-option v-for="m in modelOptions" :key="m.id" :label="m.moduleName" :value="m.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="4">
              <el-form-item label="统计方式">
                <el-select v-model="stat.statType" placeholder="方式" style="width: 100%"
                  @change="() => onStatTypeChange(stat)">
                  <el-option label="分类统计" value="category" />
                  <el-option label="数量统计" value="number" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="4">
              <el-form-item label="选择字段">
                <el-select v-model="stat.columnName" filterable placeholder="字段" style="width: 100%"
                  @change="() => fillStatNames(stat)">
                  <el-option v-for="f in getStatFields(stat)" :key="f.columnName"
                    :label="(f.columnComment || f.columnName)" :value="f.columnName" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="2" class="stat-actions">
              <el-button link type="danger" @click="removeStat(index)">删除</el-button>
            </el-col>
          </el-row>
        </div>
        <el-empty v-if="!form.stats.length" description="暂无统计分析，可点击新增或保存前使用默认字段" :image-size="60" />
      </el-card>
    </el-form>
  </div>
</template>

<script setup name="RoleWorkPortal">
import { getRoleWorkPortalByRole, getRoleWorkPortalDefaults, saveRoleWorkPortal, generateRoleWorkPortal } from '@/api/lowCode/roleWorkPortal'
import { getPageSource } from '@/api/lowCode/dynamicPage'
import { getAppPath } from '@/utils/huidiandian'

const { proxy } = getCurrentInstance()
const route = useRoute()
const router = useRouter()

const roleId = computed(() => Number(route.params.roleId))
const roleName = ref(route.query.roleName ? decodeURIComponent(String(route.query.roleName)) : '')
const loading = ref(false)
const saving = ref(false)
const generating = ref(false)
const publishStatus = ref('0')
const pageId = ref(null)
const menuOptions = ref([])
const modelOptions = ref([])
const modelFields = ref({})

const form = reactive({
  id: undefined,
  roleId: undefined,
  portalName: '',
  remark: '',
  quickMenuIdList: [],
  mainModelIdList: [],
  stats: []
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

function goBack() {
  router.push(getAppPath('/system/role'))
}

function modelNameOf(modelId) {
  const m = modelOptions.value.find(x => x.id === modelId)
  return m ? m.moduleName : ''
}

function fieldCommentOf(stat) {
  const fields = getStatFields(stat)
  const f = fields.find(x => x.columnName === stat.columnName)
  return f ? (f.columnComment || f.columnName) : (stat.columnName || '')
}

function getStatFields(stat) {
  if (!stat.modelId || !stat.statType) return []
  const fields = modelFields.value[stat.modelId] || modelFields.value[String(stat.modelId)] || {}
  return stat.statType === 'number' ? (fields.numberFields || []) : (fields.selectFields || [])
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

function onStatModelChange(stat) {
  stat.columnName = undefined
  fillStatNames(stat)
}

function onStatTypeChange(stat) {
  stat.columnName = undefined
  fillStatNames(stat)
}

function addStat() {
  form.stats.push({
    _key: Date.now() + '_' + Math.random(),
    name: '',
    remark: '',
    modelId: form.mainModelIdList[0],
    statType: 'category',
    columnName: undefined,
    orderNum: form.stats.length
  })
}

function removeStat(index) {
  form.stats.splice(index, 1)
}

function parseIdList(json) {
  if (!json) return []
  try {
    const arr = typeof json === 'string' ? JSON.parse(json) : json
    return Array.isArray(arr) ? arr.map(v => Number(v)) : []
  } catch (e) {
    return []
  }
}

async function loadPage() {
  loading.value = true
  try {
    const defaultsRes = await getRoleWorkPortalDefaults(roleId.value)
    const defaults = defaultsRes.data || {}
    roleName.value = defaults.roleName || roleName.value
    menuOptions.value = defaults.menus || []
    modelOptions.value = defaults.models || []
    modelFields.value = defaults.modelFields || {}

    const cfgRes = await getRoleWorkPortalByRole(roleId.value)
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
        modelId: s.modelId ? Number(s.modelId) : undefined
      }))
      pageId.value = cfg.pageId
      publishStatus.value = cfg.publishStatus || '0'
    } else {
      form.id = undefined
      form.roleId = roleId.value
      form.portalName = defaults.portalName || (roleName.value + '工作门户')
      form.remark = defaults.remark || ''
      form.quickMenuIdList = (defaults.quickMenuIds || []).map(v => Number(v))
      form.mainModelIdList = (defaults.mainModelIds || []).map(v => Number(v))
      form.stats = (defaults.stats || []).map((s, idx) => ({
        ...s,
        _key: 'd_' + idx,
        modelId: s.modelId ? Number(s.modelId) : undefined
      }))
      pageId.value = null
      publishStatus.value = '0'
    }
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
    roleId: roleId.value,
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
      return generateRoleWorkPortal(roleId.value)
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
    let routePath = `/dynamic/role_portal/${page.pageCode}`
    if (page.modelTableName) {
      routePath = `/dynamic/${page.modelTableName}/${page.pageCode}`
    }
    const appId = sessionStorage.getItem('App-Id')
    if (appId) {
      routePath = `/app/${appId}${routePath}`
    }
    window.open(window.location.origin + routePath, '_blank')
  } catch (e) {
    proxy.$modal.msgError('预览失败，请稍后重试')
  } finally {
    proxy.$modal.closeLoading()
  }
}

loadPage()
</script>

<style scoped>
.mb16 {
  margin-bottom: 16px;
}
.form-tip {
  margin-top: 4px;
  color: #909399;
  font-size: 12px;
}
.stat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.stat-row {
  padding: 8px 0;
  border-bottom: 1px solid #f0f2f5;
}
.stat-actions {
  display: flex;
  align-items: center;
  padding-top: 4px;
}
</style>
