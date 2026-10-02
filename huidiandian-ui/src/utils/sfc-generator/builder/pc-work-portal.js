/**
 * 通用工作门户页面生成器（前端版）。
 *
 * 无「基础数据」页签，仅按 bizStages 生成：
 * - 左侧：各业务阶段页签
 * - 右侧上方：本阶段「关联模块」卡片（按阶段 otherModels 配置，跳转 list）
 * - 右侧下方：主模块卡片列表（子模块按钮跳转工作台页签 / 进度条）
 * 子模块按钮：按「子模块链接」打开本阶段工作台并激活对应子模块页签；子模块数据模式带 only=1 仅显示该页签内容。
 * 不使用 lc-* 自定义列表组件。
 */

import { NORMALIZE_PORTAL_LIST_RESULT_SRC } from './work-portal-list-result.js'

const STATS_ICON_GRADIENTS = [
  'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
  'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)',
  'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)',
  'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)'
]

function genTemplate(portalConfig) {
  const mainModelName = portalConfig.mainModelName || ''
  return `<template>
  <div class="training-workbench">
    <el-row :gutter="20">
      <el-col :span="5" class="left-panel">
        <div class="tab-container">
          <div
            v-for="s in (portalConfig.bizStages || [])"
            :key="s.id"
            :class="['tab-item', { active: activeStage === s.id }]"
            @click="switchStage(s.id)"
          >
            <el-icon><Setting /></el-icon>
            <span>{{ s.stageName }}</span>
          </div>
        </div>
      </el-col>

      <el-col :span="19" class="right-panel">
        <!-- 业务阶段 -->
        <div
          v-for="s in (portalConfig.bizStages || [])"
          :key="'biz-' + s.id"
          v-show="activeStage === s.id"
          class="tab-content"
        >
          <div v-if="(s.otherModels || []).length" class="section-block">
            <div class="section-header">
              <el-icon><Folder /></el-icon>
              <span>关联模块</span>
            </div>
            <div class="stats-card-grid">
              <div
                v-for="(m, idx) in (s.otherModels || [])"
                :key="m.id"
                class="stats-card"
                @click="openModuleListPage(m)"
              >
                <div class="stats-icon" :style="{ background: statsGradients[idx % statsGradients.length] }">
                  <el-icon><Folder /></el-icon>
                </div>
                <div class="stats-content">
                  <h3>{{ m.moduleName }}</h3>
                </div>
                <div class="stats-arrow">
                  <el-icon><ArrowRight /></el-icon>
                </div>
              </div>
            </div>
          </div>

          <div class="section-block">
            <div class="section-header">
              <el-icon><DataBoard /></el-icon>
              <span>${mainModelName}列表</span>
            </div>
            <el-form
              v-if="s.showMainQuery === '1' && visibleQueryFields.length"
              :model="ensureCardQuery(s)"
              inline
              class="query-form"
            >
              <el-form-item v-for="f in visibleQueryFields" :key="f.columnName">
                <el-date-picker
                  v-if="isDateQueryField(f)"
                  v-model="ensureCardQuery(s)[f.columnName]"
                  type="date"
                  :placeholder="'请选择' + f.columnComment"
                  value-format="YYYY-MM-DD"
                  clearable
                  style="width: 200px"
                />
                <el-cascader
                  v-else-if="f.componentType === 'cascader'"
                  v-model="ensureCardQuery(s)[f.columnName]"
                  :options="[{ id: '', label: '全部' }, ...(queryFieldOptions[f.columnName] || [])]"
                  :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
                  :placeholder="'请选择' + f.columnComment"
                  clearable
                  style="width: 200px"
                />
                <el-tree-select
                  v-else-if="f.componentType === 'tree-select'"
                  v-model="ensureCardQuery(s)[f.columnName]"
                  :data="[{ id: '', label: '全部' }, ...(queryFieldOptions[f.columnName] || [])]"
                  :props="{ label: 'label', value: 'id', children: 'children' }"
                  :placeholder="'请选择' + f.columnComment"
                  clearable
                  style="width: 200px"
                />
                <el-select
                  v-else-if="isSelectQueryField(f)"
                  v-model="ensureCardQuery(s)[f.columnName]"
                  :placeholder="'请选择' + f.columnComment"
                  clearable
                  style="width: 200px"
                >
                  <el-option label="全部" value="" />
                  <el-option
                    v-for="opt in (queryFieldOptions[f.columnName] || [])"
                    :key="opt.id"
                    :label="opt.name || opt.label"
                    :value="opt.id"
                  />
                </el-select>
                <el-input
                  v-else
                  v-model="ensureCardQuery(s)[f.columnName]"
                  clearable
                  :placeholder="'请输入' + f.columnComment"
                  style="width: 200px"
                  @keyup.enter="searchBizCards(s)"
                />
              </el-form-item>
              <el-form-item class="query-actions">
                <el-button type="primary" icon="Search" @click="searchBizCards(s)">查询</el-button>
                <el-button icon="Refresh" @click="resetBizQuery(s)">重置</el-button>
              </el-form-item>
            </el-form>

            <div v-loading="cardLoading[s.id]" :class="['card-grid', s.mainCardColumns === '1' ? 'card-grid-one' : 'card-grid-two']">
              <div v-for="row in cardData[s.id] || []" :key="row.id" class="class-card">
                <div class="card-header">
                  <span class="class-name">{{ getCardTitle(row) }}</span>
                  <el-tag
                    v-if="portalConfig.firstSelectField"
                    size="small"
                    type="primary"
                    class="select-field-tag"
                  >{{ formatFirstSelect(row) }}</el-tag>
                </div>
                <div class="card-body">
                  <div
                    v-for="f in cardBodyFields()"
                    :key="f.columnName"
                    class="info-row"
                  >
                    <span class="label">{{ f.columnComment }}：</span>
                    <span class="value">{{ row[f.columnName] ?? '—' }}</span>
                  </div>
                </div>
                <div v-if="(s.subModels && s.subModels.length) || s.workbenchRoute" class="card-footer">
                  <el-button
                    v-if="s.workbenchRoute"
                    size="small"
                    type="primary"
                    class="workbench-entry-btn"
                    @click="openWorkbench(s, row)"
                  >
                    <el-icon><Grid /></el-icon>
                    <span>工作台</span>
                  </el-button>
                  <el-button
                    v-for="sm in s.subModels"
                    :key="sm.id"
                    size="small"
                    :type="getBtnType(sm)"
                    plain
                    @click="openSubModule(s, sm, row)"
                  >
                    {{ sm.moduleName }}
                    <el-badge :value="getSubCount(row, sm)" :max="99" class="btn-badge" />
                  </el-button>
                </div>
                <div v-if="(s.subModels || []).length" class="progress-section">
                  <div class="progress-label">
                    <span>工作进度</span>
                    <span class="progress-value">{{ getProgressLabel(row, s) }}</span>
                  </div>
                  <el-progress :percentage="calcProgress(row, s)" :stroke-width="8" :show-text="false" />
                </div>
              </div>
              <el-empty
                v-if="!(cardData[s.id] || []).length && !cardLoading[s.id]"
                description="暂无数据"
              />
            </div>

            <pagination
              v-if="s.showMainPagination === '1' && cardPagination[s.id]?.total > 0"
              :total="cardPagination[s.id].total"
              v-model:page="cardPagination[s.id].pageNum"
              v-model:limit="cardPagination[s.id].pageSize"
              @pagination="() => loadBizCards(s)"
            />
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>`
}

function genScript(portalConfig) {
  const stages = portalConfig.bizStages || []
  const initialStageId = stages.length ? stages[0].id : null
  return `<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import request from '@/utils/request'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { DataBoard, Setting, Folder, ArrowRight, Grid } from '@element-plus/icons-vue'
import useMetadataStore from '@/store/modules/metadata'

const router = useRouter()
const metadataStore = useMetadataStore()
const appId = ref(sessionStorage.getItem('App-Id'))
const activeStage = ref(${JSON.stringify(initialStageId)})
const portalConfig = ref(${JSON.stringify(portalConfig)})
const cardData = reactive({})
const cardLoading = reactive({})
const cardPagination = reactive({})
const cardQuery = reactive({})
const firstSelectOptions = ref([])
const queryFieldOptions = reactive({})
const statsGradients = ${JSON.stringify(STATS_ICON_GRADIENTS)}
const SELECT_QUERY_TYPES = ['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple', 'dept']
const visibleQueryFields = computed(() => (portalConfig.value.queryFields || []).slice(0, 3))

function isSelectQueryField(f) {
  return SELECT_QUERY_TYPES.includes(f?.componentType || '')
}
function isDateQueryField(f) {
  const ct = f?.componentType || ''
  return ct === 'date-picker' || ct === 'date' || ct === 'datetime' || ct.includes('date')
}

const btnTypes = ['primary', 'success', 'warning', 'danger', 'info']
function getBtnType(sm) { return btnTypes[Math.abs(hashCode(sm.moduleName || '')) % btnTypes.length] }
function hashCode(str) { let h = 0; for (let i = 0; i < str.length; i++) h = ((h << 5) - h) + str.charCodeAt(i); return h }

${NORMALIZE_PORTAL_LIST_RESULT_SRC}

function switchStage(id) {
  activeStage.value = id
}

function getSubCount(row, sm) {
  if (!row || !sm) return 0
  const field = sm.countField || ('wp_cnt_' + sm.id)
  return Number(row[field] || 0)
}

function parseTextOptions(text) {
  if (!text) return []
  try {
    const parsed = JSON.parse(text)
    if (Array.isArray(parsed)) {
      return parsed.map(item => {
        if (item == null) return null
        if (typeof item !== 'object') {
          const id = String(item)
          return { id, label: id, name: id }
        }
        const id = item.id ?? item.value ?? ''
        const label = item.label || item.name || String(id)
        const node = { id, label, name: item.name || label }
        if (Array.isArray(item.children) && item.children.length) {
          node.children = parseTextOptions(JSON.stringify(item.children))
        }
        return node
      }).filter(Boolean)
    }
  } catch (e) { /* ignore */ }
  return String(text).split(',').map(item => {
    const parts = item.split(':')
    const id = (parts[0] || '').trim()
    const label = (parts.length > 1 ? parts.slice(1).join(':') : parts[0] || '').trim()
    return { id, label, name: label }
  }).filter(o => o.id !== '' || o.label !== '')
}

function getLabel(options, value) {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value
  let valArr = value
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = JSON.parse(value) } catch (e) { valArr = value }
  }
  const getValueLabel = (val) => {
    const stack = [...options]
    while (stack.length > 0) {
      const node = stack.pop()
      if (!node || typeof node !== 'object') continue
      if (String(node.id ?? node.value) === String(val)) return node.name || node.label
      if (Array.isArray(node.children) && node.children.length > 0) {
        for (const child of node.children) {
          if (child != null) stack.push(child)
        }
      }
    }
    return val
  }
  if (Array.isArray(valArr)) return valArr.map(v => getValueLabel(v)).join(', ')
  return getValueLabel(valArr)
}

function getCardTitleField() {
  const fields = portalConfig.value.listFields || []
  const sel = portalConfig.value.firstSelectField?.columnName
  return fields.find(f => f.columnName !== sel) || fields[0] || null
}

function getCardTitle(row) {
  const f = getCardTitleField()
  if (!f || !row) return '—'
  const v = row[f.columnName]
  return v === null || v === undefined || v === '' ? '—' : v
}

function cardBodyFields() {
  const fields = portalConfig.value.listFields || []
  const sel = portalConfig.value.firstSelectField?.columnName
  const titleCol = getCardTitleField()?.columnName
  return fields.filter(f => f.columnName !== sel && f.columnName !== titleCol)
}

function formatFirstSelect(row) {
  const field = portalConfig.value.firstSelectField
  if (!field || !row) return '—'
  const raw = row[field.columnName]
  if (raw === null || raw === undefined || raw === '') return '—'
  const nameVal = row[field.columnName + 'Name']
  if (nameVal !== null && nameVal !== undefined && nameVal !== '') return nameVal
  const label = getLabel(firstSelectOptions.value || [], raw)
  return label === null || label === undefined || label === '' ? String(raw) : label
}

async function loadFirstSelectOptions() {
  const field = portalConfig.value.firstSelectField
  if (!field?.columnName) {
    firstSelectOptions.value = []
    return
  }
  const optionType = String(field.optionType || '').trim().toLowerCase()
  if (optionType === 'text') {
    firstSelectOptions.value = parseTextOptions(field.options || '')
    return
  }
  try {
    const tableName = portalConfig.value.mainTableName
    const data = await metadataStore.getCategoryTree(tableName + '_' + field.columnName, appId.value)
    const ct = field.componentType || ''
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes(ct)) {
      firstSelectOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || [])
    } else {
      firstSelectOptions.value = data || []
    }
  } catch (e) {
    console.error('加载选择类字段选项失败', e)
    firstSelectOptions.value = []
  }
}

async function loadQueryFieldOptions() {
  const fields = visibleQueryFields.value
  const tableName = portalConfig.value.mainTableName
  for (const f of fields) {
    if (!f?.columnName) continue
    if (!isSelectQueryField(f) && f.componentType !== 'cascader' && f.componentType !== 'tree-select') {
      continue
    }
    const optionType = String(f.optionType || '').trim().toLowerCase()
    if (optionType === 'text') {
      queryFieldOptions[f.columnName] = parseTextOptions(f.options || '')
      continue
    }
    try {
      const data = await metadataStore.getCategoryTree(tableName + '_' + f.columnName, appId.value)
      const ct = f.componentType || ''
      if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes(ct)) {
        queryFieldOptions[f.columnName] = (data && data.length > 0 && data[0].children) ? data[0].children : (data || [])
      } else {
        queryFieldOptions[f.columnName] = data || []
      }
    } catch (e) {
      console.error('加载查询字段选项失败', f.columnName, e)
      queryFieldOptions[f.columnName] = []
    }
  }
}

function calcProgress(row, stage) {
  const subs = stage.subModels || []
  if (!subs.length) return 0
  let filled = 0
  for (const sm of subs) {
    if (getSubCount(row, sm) > 0) filled++
  }
  return Math.round((filled / subs.length) * 100)
}

function getProgressLabel(row, stage) {
  const subs = stage.subModels || []
  if (!subs.length) return ''
  let filled = 0
  for (const sm of subs) {
    if (getSubCount(row, sm) > 0) filled++
  }
  return filled + ' / ' + subs.length
}

function ensurePagination(stage) {
  if (!cardPagination[stage.id]) {
    cardPagination[stage.id] = { pageNum: 1, pageSize: 10, total: 0 }
  }
  return cardPagination[stage.id]
}

function ensureCardQuery(stage) {
  if (!cardQuery[stage.id]) {
    cardQuery[stage.id] = {}
    for (const f of visibleQueryFields.value) {
      cardQuery[stage.id][f.columnName] = ''
    }
  }
  return cardQuery[stage.id]
}

function searchBizCards(stage) {
  const pg = cardPagination[stage.id]
  if (pg) pg.pageNum = 1
  loadBizCards(stage)
}

function resetBizQuery(stage) {
  const q = ensureCardQuery(stage)
  for (const k of Object.keys(q)) q[k] = ''
  searchBizCards(stage)
}

async function loadBizCards(stage) {
  if (!stage) return
  if (stage.showMainQuery === '1') ensureCardQuery(stage)
  cardLoading[stage.id] = true
  try {
    const pg = ensurePagination(stage)
    const params = stage.showMainPagination === '1' ? { pageNum: pg.pageNum, pageSize: pg.pageSize } : {}
    if (stage.showMainQuery === '1') Object.assign(params, cardQuery[stage.id] || {})
    const res = await request({ url: '/api/lc/data-service/' + stage.serviceCode, method: 'get', params })
    const normalized = normalizePortalListResult(res)
    cardData[stage.id] = normalized.rows
    if (stage.showMainPagination === '1') pg.total = normalized.total
  } catch (e) {
    console.error('加载业务阶段数据失败', e)
    cardData[stage.id] = []
    if (stage.showMainPagination === '1') {
      const pg = ensurePagination(stage)
      pg.total = 0
    }
  } finally { cardLoading[stage.id] = false }
}

function openModuleListPage(m) {
  if (!m?.tableName) return
  router.push('/dynamic/' + m.tableName + '/list')
}

/**
 * 工作台入口按钮：打开本阶段配置的工作台，不带子模块参数，进入工作台默认页签。
 * 与子模块按钮的区别：子模块按钮会额外传 node 以激活对应子模块页签。
 */
function openWorkbench(stage, row) {
  if (!row?.id) return
  if (!stage?.workbenchRoute) {
    ElMessage.warning('请先为该业务阶段配置工作台页面')
    return
  }
  router.push({
    path: stage.workbenchRoute,
    query: { id: row.id }
  })
}

/**
 * 子模块按钮：打开本阶段配置的工作台，并激活对应子模块页签。
 * subLinkType=0 主模块数据：完整工作台并激活子模块页签；
 * subLinkType=1 子模块数据：仅展示该子模块页签内容（only=1 隐藏页头/导航/其他页签）。
 */
function openSubModule(stage, subModel, row) {
  if (!subModel || !row?.id) return
  if (!stage?.workbenchRoute) {
    ElMessage.warning('请先为该业务阶段配置工作台页面')
    return
  }
  const node = subModel.tableName || subModel.moduleName
  if (!node) {
    ElMessage.warning('子模块信息不完整，无法打开工作台页签')
    return
  }
  const query = { id: row.id, node }
  // 子模块数据：solo 模式，只显示当前子模块页签内容
  if (String(stage.subLinkType) === '1') {
    query.only = '1'
  }
  router.push({
    path: stage.workbenchRoute,
    query
  })
}

watch(activeStage, (val) => {
  const stage = (portalConfig.value.bizStages || []).find(s => String(s.id) === String(val))
  if (stage) loadBizCards(stage)
})

onMounted(async () => {
  await Promise.all([loadFirstSelectOptions(), loadQueryFieldOptions()])
  const stage = (portalConfig.value.bizStages || []).find(s => String(s.id) === String(activeStage.value))
  if (stage) loadBizCards(stage)
})
<\/script>`
}

function genStyle() {
  return `<style scoped>
.training-workbench {
  padding: 20px;
  min-height: calc(100vh - 120px);
  background: #f5f7fa;
}

.left-panel {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  height: fit-content;
  position: sticky;
  top: 20px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.tab-container {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.tab-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 15px 20px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
  background: #f5f7fa;
  font-size: 15px;
  color: #606266;
}

.tab-item:hover {
  background: #ecf5ff;
  color: #409eff;
}

.tab-item.active {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: #fff;
  box-shadow: 0 4px 15px rgba(102, 126, 234, 0.4);
}

.tab-item .el-icon {
  font-size: 18px;
}

.right-panel {
  min-height: 600px;
}

.tab-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.section-block {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
}

.section-header {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 15px;
  border-bottom: 1px solid #ebeef5;
  margin-bottom: 15px;
}

.section-header .el-icon {
  color: #667eea;
  font-size: 18px;
}

.section-header span {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.toolbar {
  margin-bottom: 15px;
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-start;
  gap: 10px;
}

.query-form {
  display: flex;
  flex-wrap: nowrap;
  align-items: center;
  gap: 12px;
  margin-bottom: 15px;
  overflow-x: auto;
}

.query-form :deep(.el-form-item) {
  flex: 0 0 auto;
  margin-right: 0;
  margin-bottom: 0;
}

.query-form :deep(.query-actions .el-button + .el-button) {
  margin-left: 8px;
}

.operation-toolbar {
  margin-bottom: 12px;
  display: flex;
  flex-wrap: nowrap;
  gap: 8px;
  overflow-x: auto;
}

.mb8 {
  margin-bottom: 8px;
}

.card-grid {
  display: grid;
  gap: 20px;
}

.card-grid-one {
  grid-template-columns: 1fr;
}

.card-grid-two {
  grid-template-columns: repeat(2, 1fr);
}

.class-card {
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 15px;
  transition: all 0.3s;
  background: #fff;
  display: flex;
  flex-direction: column;
}

.class-card:hover {
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.1);
  border-color: #c0c4cc;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  padding-bottom: 10px;
  border-bottom: 1px dashed #ebeef5;
}

.class-name {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  flex: 1;
  margin-right: 10px;
}

.select-field-tag {
  flex-shrink: 0;
  max-width: 40%;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-body {
  margin-bottom: 12px;
  flex: 1;
}

.info-row {
  display: flex;
  align-items: center;
  margin-bottom: 8px;
  font-size: 14px;
}

.info-row .label {
  color: #909399;
  min-width: 80px;
}

.info-row .value {
  color: #606266;
  flex: 1;
}

.card-footer {
  display: flex;
  gap: 8px;
  flex-wrap: nowrap;
  overflow-x: auto;
  padding-top: 10px;
  border-top: 1px solid #ebeef5;
}

.card-footer :deep(.el-button) {
  flex-shrink: 0;
}

.workbench-entry-btn :deep(.el-icon) {
  margin-right: 4px;
}

.btn-badge {
  margin-left: 4px;
}

:deep(.el-button .el-badge__content) {
  line-height: 16px;
  font-size: 11px;
}

.progress-section {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid #f0f0f0;
}

.progress-label {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  font-size: 12px;
  color: #909399;
}

.progress-value {
  color: #409eff;
  font-weight: 600;
}

.stats-card-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
}

.stats-card {
  display: flex;
  align-items: center;
  padding: 20px;
  border-radius: 10px;
  background: #fff;
  border: 1px solid #ebeef5;
  cursor: pointer;
  transition: all 0.3s;
}

.stats-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.1);
}

.stats-icon {
  width: 60px;
  height: 60px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 20px;
  color: #fff;
}

.stats-icon .el-icon {
  font-size: 28px;
  color: #fff;
}

.stats-content {
  flex: 1;
}

.stats-content h3 {
  margin: 0 0 5px;
  font-size: 16px;
  color: #303133;
}

.stats-content p {
  margin: 0;
  font-size: 13px;
  color: #909399;
}

.stats-arrow {
  color: #c0c4cc;
  font-size: 20px;
}

:deep(.modal-dialog) {
  .el-dialog {
    height: 95vh;
    display: flex;
    flex-direction: column;
  }
  .el-dialog__body {
    flex: 1;
    padding: 0 16px 16px;
    overflow: auto;
  }
}

:deep(.el-table) {
  font-size: 13px;
}

:deep(.el-table th) {
  background: #f5f7fa !important;
}

@media (max-width: 1200px) {
  .card-grid-two {
    grid-template-columns: 1fr;
  }
  .stats-card-grid {
    grid-template-columns: 1fr;
  }
}
</style>`
}

export function buildWorkPortalSfcTemplate(portalConfig, servicePrefix) {
  return [
    genTemplate(portalConfig, servicePrefix),
    genScript(portalConfig, servicePrefix),
    genStyle()
  ].join('\n\n')
}
