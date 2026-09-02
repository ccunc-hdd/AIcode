/**
 * 通用工作门户页面生成器（前端版）。
 *
 * @param {Object} portalConfig - 完整的门户配置 JSON（含 bizStages, listFields 等）
 * @param {string} servicePrefix - 数据服务前缀 api_wp_{configId}
 */

function genTemplate(portalConfig, servicePrefix) {
  const mainModelName = portalConfig.mainModelName || '';
  return `<template>
  <div class="wp-container">
    <div class="wp-left">
      <div class="wp-stage-list">
        <div class="wp-stage-item" :class="{ active: activeStage === 'base' }" @click="activeStage = 'base'">
          <el-icon><DataBoard /></el-icon><span>基础数据</span>
        </div>
        <div v-for="s in portalConfig.bizStages" :key="s.id" class="wp-stage-item" :class="{ active: activeStage === s.id }" @click="activeStage = s.id">
          <el-icon><Setting /></el-icon><span>{{ s.stageName }}</span>
        </div>
      </div>
      <div class="wp-left-bottom">
        <el-tabs v-model="leftBottomTab" class="wp-bottom-tabs">
          <el-tab-pane label="待办" name="todo">
            <lc-todo-list :table-name="portalConfig.mainTableName" />
          </el-tab-pane>
          <el-tab-pane label="消息" name="message">
            <lc-message-list />
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>
    <div class="wp-right">
      <!-- 基础数据 -->
      <div v-show="activeStage === 'base'" class="wp-content">
        <div v-if="baseOtherModules.length" class="wp-module-links wp-module-links-top">
          <div v-for="m in baseOtherModules" :key="m.id" class="wp-link-card" @click="openModuleList(m)">
            <div class="wp-link-icon"><el-icon><Folder /></el-icon></div>
            <span>{{ m.moduleName }}</span>
          </div>
        </div>
        <div class="wp-section-header"><el-icon><DataBoard /></el-icon><h3>${mainModelName}列表</h3></div>
        <lc-list :table-name="portalConfig.mainTableName" layout-mode="table" :show-search="true" :show-toolbar="true" form-open-type="dialog" />
      </div>
      <!-- 业务阶段 -->
      <div v-for="s in portalConfig.bizStages" :key="'biz-'+s.id" v-show="activeStage === s.id" class="wp-content">
        <div v-if="s.otherModels && s.otherModels.length" class="wp-module-links wp-module-links-top">
          <div v-for="m in s.otherModels" :key="m.id" class="wp-link-card" @click="openModuleList(m)">
            <div class="wp-link-icon"><el-icon><Folder /></el-icon></div>
            <span>{{ m.moduleName }}</span>
          </div>
        </div>
        <div class="wp-section-header"><el-icon><DataBoard /></el-icon><h3>${mainModelName}列表</h3></div>
        <el-form v-if="s.showMainQuery === '1' && (portalConfig.queryFields || []).length" :model="ensureCardQuery(s)" inline class="wp-biz-query">
          <el-form-item v-for="f in portalConfig.queryFields" :key="f.columnName" :label="f.columnComment">
            <el-input v-model="cardQuery[s.id][f.columnName]" clearable placeholder="请输入" @keyup.enter="searchBizCards(s)" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="searchBizCards(s)">搜索</el-button>
            <el-button @click="resetBizQuery(s)">重置</el-button>
          </el-form-item>
        </el-form>
        <div v-loading="cardLoading[s.id]" class="wp-card-grid">
          <div v-for="row in cardData[s.id] || []" :key="row.id" class="wp-data-card">
            <div class="wp-card-title">{{ row[portalConfig.listFields[0]?.columnName] || '—' }}
              <el-tag v-if="s.workbenchRoute" size="small" type="info" class="wp-card-tag" @click.stop="openWorkbench(s, row)">${mainModelName}工作台</el-tag>
            </div>
            <div class="wp-card-fields">
              <div v-for="f in portalConfig.listFields.slice(1)" :key="f.columnName" class="wp-card-field">
                <span class="wp-field-label">{{ f.columnComment }}：</span>
                <span class="wp-field-value">{{ row[f.columnName] ?? '—' }}</span>
              </div>
            </div>
            <div v-if="s.subModels && s.subModels.length" class="wp-sub-btns">
              <el-button v-for="sm in s.subModels" :key="sm.id" size="small" :type="getBtnType(sm)" round @click="openSubModule(s, sm, row)">{{ sm.moduleName }}</el-button>
            </div>
            <div v-if="s.subModels && s.subModels.length" class="wp-card-progress">
              <el-progress :percentage="calcProgress(row, s)" :stroke-width="8" :show-text="false" />
              <span class="wp-progress-text">工作进度 {{ getProgressLabel(row, s) }}</span>
            </div>
          </div>
          <el-empty v-if="!(cardData[s.id] || []).length && !cardLoading[s.id]" description="暂无数据" />
        </div>
        <pagination v-if="s.showMainPagination === '1' && cardPagination[s.id]?.total > 0" :total="cardPagination[s.id].total" v-model:page="cardPagination[s.id].pageNum" v-model:limit="cardPagination[s.id].pageSize" @pagination="() => loadBizCards(s)" />
      </div>
    </div>
    <el-dialog v-model="listDialog.open" :title="listDialog.title" width="90%" append-to-body destroy-on-close>
      <lc-list v-if="listDialog.open" :table-name="listDialog.tableName" :default-query-params="listDialog.queryParams" layout-mode="table" :show-search="true" :show-toolbar="true" form-open-type="dialog" />
    </el-dialog>
    <el-dialog v-model="relateDialog.open" :title="relateDialog.title" width="92%" append-to-body destroy-on-close>
      <lc-relate-form-list v-if="relateDialog.open" :table-name="portalConfig.mainTableName" :id="relateDialog.mainId" :default-active-field="relateDialog.activeField" nav-position="top" />
    </el-dialog>
  </div>
</template>`;
}

function genScript(portalConfig, servicePrefix) {
  return `<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import request from '@/utils/request'
import { useRouter } from 'vue-router'
import { DataBoard, Setting, Folder } from '@element-plus/icons-vue'

const router = useRouter()
const activeStage = ref('base')
const leftBottomTab = ref('todo')
const portalConfig = ref(${JSON.stringify(portalConfig)})
const cardData = reactive({})
const cardLoading = reactive({})
const cardPagination = reactive({})
const cardQuery = reactive({})
const baseOtherModules = ref(portalConfig.value.baseOtherModules || [])
const listDialog = reactive({ open: false, title: '', tableName: '', queryParams: {} })
const relateDialog = reactive({ open: false, title: '', mainId: null, activeField: '' })

const btnTypes = ['primary', 'success', 'warning', 'danger', 'info']
function getBtnType(sm) { return btnTypes[Math.abs(hashCode(sm.moduleName || '')) % btnTypes.length] }
function hashCode(str) { let h = 0; for (let i = 0; i < str.length; i++) h = ((h << 5) - h) + str.charCodeAt(i); return h }

function getSubCount(row, sm) {
  const field = sm.countField || ('wp_cnt_' + sm.id)
  return Number(row[field] || 0)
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
  return filled + '/' + subs.length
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
    for (const f of portalConfig.value.queryFields || []) {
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
  if (stage.showMainQuery === '1') ensureCardQuery(stage)
  cardLoading[stage.id] = true
  try {
    const pg = ensurePagination(stage)
    const params = stage.showMainPagination === '1' ? { pageNum: pg.pageNum, pageSize: pg.pageSize } : {}
    if (stage.showMainQuery === '1') Object.assign(params, cardQuery[stage.id] || {})
    const res = await request({ url: '/api/lc/data-service/' + stage.serviceCode, method: 'get', params })
    cardData[stage.id] = res.rows || res.data || []
    if (stage.showMainPagination === '1') pg.total = res.total || cardData[stage.id].length
  } finally { cardLoading[stage.id] = false }
}

function openModuleList(m) {
  listDialog.title = m.moduleName
  listDialog.tableName = m.tableName
  listDialog.queryParams = {}
  listDialog.open = true
}

function openSubModule(stage, subModel, row) {
  if (stage.subLinkType === '0') {
    relateDialog.title = portalConfig.value.mainModelName + ' - ' + subModel.moduleName
    relateDialog.mainId = row.id
    relateDialog.activeField = subModel.relateFieldName || ''
    relateDialog.open = true
    return
  }
  listDialog.title = subModel.moduleName
  listDialog.tableName = subModel.tableName
  if (subModel.linkMode === 'fk') {
    listDialog.queryParams = { [subModel.fkColumnName]: row.id }
  } else if (subModel.relateFieldName) {
    listDialog.queryParams = { relateMainTable: portalConfig.value.mainTableName, relateMainId: row.id, relateFieldName: subModel.relateFieldName }
  } else {
    listDialog.queryParams = {}
  }
  listDialog.open = true
}

function openWorkbench(stage, row) {
  if (!stage.workbenchRoute) return
  router.push({ path: stage.workbenchRoute, query: { id: row.id } })
}

watch(activeStage, (val) => {
  const stage = (portalConfig.value.bizStages || []).find(s => s.id === val)
  if (stage) loadBizCards(stage)
})

onMounted(() => {})
<\/script>`;
}

function genStyle() {
  return `<style scoped>
.wp-container { display: flex; height: calc(100vh - 84px); overflow: hidden; background: #f0f2f5; }
.wp-left { width: 240px; min-width: 240px; display: flex; flex-direction: column; background: #fff; border-radius: 12px; margin: 12px; padding: 16px 12px; box-shadow: 0 2px 12px rgba(0,0,0,.04); }
.wp-stage-list { flex: 1; min-height: 0; overflow-y: auto; }
.wp-stage-item { display: flex; align-items: center; gap: 10px; padding: 14px 16px; margin-bottom: 8px; border-radius: 10px; cursor: pointer; font-size: 14px; color: #606266; transition: all .25s; }
.wp-stage-item:hover { background: #f5f7fa; }
.wp-stage-item.active { background: linear-gradient(135deg, #409eff, #66b1ff); color: #fff; font-weight: 600; box-shadow: 0 4px 12px rgba(64,158,255,.3); }
.wp-stage-item .el-icon { font-size: 18px; }
.wp-left-bottom { flex-shrink: 0; border-top: 1px solid #ebeef5; margin-top: 12px; padding-top: 8px; max-height: 42%; overflow: hidden; }
.wp-bottom-tabs :deep(.el-tabs__header) { margin-bottom: 8px; }
.wp-bottom-tabs :deep(.el-tabs__content) { max-height: 300px; overflow-y: auto; }
.wp-right { flex: 1; overflow-y: auto; padding: 16px 20px; }
.wp-content { animation: fadeIn .3s ease; }
@keyframes fadeIn { from { opacity: 0; transform: translateY(8px); } to { opacity: 1; transform: none; } }
.wp-section-header { display: flex; align-items: center; gap: 8px; margin-bottom: 16px; }
.wp-section-header h3 { margin: 0; font-size: 16px; font-weight: 600; color: #303133; }
.wp-section-header .el-icon { font-size: 20px; color: #409eff; }
.wp-module-links { display: grid; grid-template-columns: repeat(auto-fill, minmax(140px, 1fr)); gap: 12px; margin-bottom: 16px; }
.wp-module-links-top { margin-bottom: 20px; }
.wp-link-card { display: flex; align-items: center; gap: 10px; padding: 14px 16px; background: #fff; border-radius: 10px; cursor: pointer; transition: all .2s; box-shadow: 0 1px 4px rgba(0,0,0,.06); }
.wp-link-card:hover { box-shadow: 0 4px 12px rgba(0,0,0,.1); transform: translateY(-2px); }
.wp-link-icon { width: 36px; height: 36px; border-radius: 8px; background: linear-gradient(135deg, #409eff, #66b1ff); display: flex; align-items: center; justify-content: center; color: #fff; font-size: 18px; }
.wp-biz-query { margin-bottom: 16px; padding: 12px 16px; background: #fff; border-radius: 10px; box-shadow: 0 1px 4px rgba(0,0,0,.04); }
.wp-card-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }
.wp-data-card { background: #fff; border-radius: 12px; padding: 20px; box-shadow: 0 2px 8px rgba(0,0,0,.04); transition: all .2s; display: flex; flex-direction: column; }
.wp-data-card:hover { box-shadow: 0 4px 16px rgba(0,0,0,.08); transform: translateY(-2px); }
.wp-card-title { font-size: 15px; font-weight: 600; color: #303133; margin-bottom: 12px; display: flex; align-items: center; justify-content: space-between; }
.wp-card-tag { cursor: pointer; }
.wp-card-fields { margin-bottom: 12px; flex: 1; }
.wp-card-field { font-size: 13px; line-height: 2; display: flex; }
.wp-field-label { color: #909399; min-width: 56px; }
.wp-field-value { color: #303133; }
.wp-sub-btns { display: flex; flex-wrap: wrap; gap: 8px; margin: 12px 0 8px; }
.wp-card-progress { margin-top: auto; padding-top: 8px; }
.wp-progress-text { display: block; margin-top: 6px; font-size: 12px; color: #909399; text-align: right; }
@media (max-width: 1200px) { .wp-card-grid { grid-template-columns: repeat(2, 1fr); } }
</style>`;
}

export function buildWorkPortalSfcTemplate(portalConfig, servicePrefix) {
  return [
    genTemplate(portalConfig, servicePrefix),
    genScript(portalConfig, servicePrefix),
    genStyle()
  ].join('\n\n');
}
