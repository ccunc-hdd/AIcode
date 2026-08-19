/**
 * 通用工作门户页面生成器（前端版）。
 *
 * 布局参考：
 * - 左侧：带图标的阶段标签（蓝色渐变高亮）+ 底部待办/消息
 * - 右侧基础数据：主模块列表 + 关联模块卡片
 * - 右侧业务阶段：主列表/搜索 + 三列子模块卡片（彩色按钮/进度条）
 * - 右侧统计分析：统计报表两列卡片 + 数据概览四列指标 + 图表
 *
 * @param {Object} portalConfig - 完整的门户配置 JSON（含 bizStages, statStages, listFields 等）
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
        <div v-for="(s, idx) in portalConfig.bizStages" :key="s.id" class="wp-stage-item" :class="{ active: activeStage === s.id }" @click="activeStage = s.id">
          <el-icon><Setting /></el-icon><span>{{ s.stageName }}</span>
        </div>
        <div v-if="portalConfig.hasStatStage" class="wp-stage-item" :class="{ active: activeStage === 'stat' }" @click="activeStage = 'stat'">
          <el-icon><TrendCharts /></el-icon><span>统计分析</span>
        </div>
      </div>
      <div v-if="portalConfig.showTodoMsg === '1'" class="wp-bottom-tabs">
        <el-tabs v-model="bottomTab">
          <el-tab-pane label="待办" name="todo"><lc-todo-list simple /></el-tab-pane>
          <el-tab-pane label="消息" name="msg"><lc-message-list simple /></el-tab-pane>
        </el-tabs>
      </div>
    </div>
    <div class="wp-right">
      <!-- 基础数据 -->
      <div v-show="activeStage === 'base'" class="wp-content">
        <div class="wp-section-header"><el-icon><DataBoard /></el-icon><h3>${mainModelName}列表</h3></div>
        <lc-list :table-name="portalConfig.mainTableName" layout-mode="table" :show-search="true" :show-toolbar="true" form-open-type="dialog" />
        <div v-if="baseOtherModules.length" class="wp-section-header" style="margin-top:24px"><el-icon><Grid /></el-icon><h3>关联模块</h3></div>
        <div class="wp-module-links" v-if="baseOtherModules.length">
          <div v-for="m in baseOtherModules" :key="m.id" class="wp-link-card" @click="openModuleList(m)">
            <div class="wp-link-icon"><el-icon><Folder /></el-icon></div>
            <span>{{ m.moduleName }}</span>
          </div>
        </div>
      </div>
      <!-- 业务阶段 -->
      <div v-for="s in portalConfig.bizStages" :key="'biz-'+s.id" v-show="activeStage === s.id" class="wp-content">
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
        <lc-list v-if="s.showMainQuery !== '1'" :table-name="portalConfig.mainTableName" layout-mode="table" :show-search="false" :show-toolbar="true" form-open-type="dialog" />
        <!-- 子模块卡片 -->
        <div v-if="s.subModels && s.subModels.length" class="wp-section-header" style="margin-top:24px">
          <el-icon><Grid /></el-icon><h3>{{ s.stageName }}</h3>
          <span class="wp-more-link" @click="loadBizCards(s)">更多</span>
        </div>
        <div v-loading="cardLoading[s.id]" class="wp-card-grid">
          <div v-for="row in cardData[s.id] || []" :key="row.id" class="wp-data-card">
            <div class="wp-card-title">{{ row[portalConfig.listFields[0]?.columnName] || '—' }}
              <el-tag v-if="s.workbenchRoute" size="small" type="info" class="wp-card-tag" @click="openWorkbench(s, row)">${mainModelName}工作台</el-tag>
            </div>
            <div class="wp-card-fields">
              <div v-for="f in portalConfig.listFields.slice(1)" :key="f.columnName" class="wp-card-field">
                <span class="wp-field-label">{{ f.columnComment }}：</span>
                <span class="wp-field-value">{{ row[f.columnName] ?? '—' }}</span>
              </div>
            </div>
            <div class="wp-sub-btns">
              <el-badge v-for="sm in s.subModels" :key="sm.id" :value="s.showSubBadge === '1' ? (row[sm.badgeKey] || 0) : undefined" :hidden="s.showSubBadge !== '1' || !(row[sm.badgeKey] > 0)">
                <el-button size="small" :type="getBtnType(sm)" round @click="openSubModule(s, sm, row)">{{ sm.moduleName }} <span v-if="s.showSubBadge === '1'" class="wp-badge-num">{{ row[sm.badgeKey] || 0 }}</span></el-button>
              </el-badge>
            </div>
            <el-progress v-if="s.showProgressBar === '1'" :percentage="calcProgress(s, row)" :stroke-width="10" :color="progressColors" class="wp-progress" />
            <div v-if="s.showProgressBar === '1'" class="wp-progress-text">报名进度 <span class="wp-progress-num">{{ row._filledCount || 0 }} / {{ (s.subModels || []).length }}</span></div>
          </div>
          <el-empty v-if="!(cardData[s.id] || []).length && !cardLoading[s.id]" description="暂无数据" />
        </div>
        <pagination v-if="s.showMainPagination === '1' && cardPagination[s.id]?.total > 0" :total="cardPagination[s.id].total" v-model:page="cardPagination[s.id].pageNum" v-model:limit="cardPagination[s.id].pageSize" @pagination="() => loadBizCards(s)" />
        <!-- 其他模块 -->
        <div v-if="s.otherModels && s.otherModels.length" class="wp-section-header" style="margin-top:24px"><el-icon><Grid /></el-icon><h3>关联模块</h3></div>
        <div class="wp-module-links" v-if="s.otherModels && s.otherModels.length">
          <div v-for="m in s.otherModels" :key="m.id" class="wp-link-card" @click="openModuleList(m)">
            <div class="wp-link-icon"><el-icon><Folder /></el-icon></div>
            <span>{{ m.moduleName }}</span>
          </div>
        </div>
      </div>
      <!-- 统计分析 -->
      <div v-show="activeStage === 'stat'" class="wp-content">
        <div v-if="statPageItems.length" class="wp-section-header"><el-icon><Document /></el-icon><h3>统计报表</h3></div>
        <div class="wp-stat-page-grid" v-if="statPageItems.length">
          <div v-for="(st, idx) in statPageItems" :key="st.id" class="wp-stat-page-card" @click="openStatPage(st)">
            <div class="wp-stat-icon" :style="{ background: gradientColors[idx % gradientColors.length] }"><el-icon><Document /></el-icon></div>
            <div class="wp-stat-info"><div class="wp-stat-title">{{ st.stageName }}</div><div class="wp-stat-desc">{{ st.pageName || '查看详情' }}</div></div>
          </div>
        </div>
        <div v-if="statChartItems.length" class="wp-section-header" style="margin-top:24px"><el-icon><TrendCharts /></el-icon><h3>数据概览</h3></div>
        <div class="wp-stat-chart-grid" v-if="statChartItems.length">
          <div v-for="(st, idx) in statChartItems" :key="st.id" class="wp-stat-num-card">
            <div class="wp-stat-num-icon" :style="{ background: gradientColors[idx % gradientColors.length] }"><el-icon><TrendCharts /></el-icon></div>
            <div class="wp-stat-num-value">{{ statValues[st.id] ?? '—' }}</div>
            <div class="wp-stat-num-label">{{ st.stageName }}</div>
          </div>
        </div>
        <el-row :gutter="16" style="margin-top:24px">
          <el-col v-for="st in statChartItems" :key="'chart-'+st.id" :span="12" class="wp-chart-col">
            <lc-chart :service-code="st.serviceCode" :chart-type="st.chartType" :chart-title="st.stageName" height="300px" />
          </el-col>
        </el-row>
      </div>
    </div>
    <!-- 弹窗：模块列表 -->
    <el-dialog v-model="listDialog.open" :title="listDialog.title" width="90%" append-to-body destroy-on-close>
      <lc-list v-if="listDialog.open" :table-name="listDialog.tableName" :default-query-params="listDialog.queryParams" layout-mode="table" />
    </el-dialog>
    <!-- 弹窗：主模块详情 + 子模块页签 -->
    <el-dialog v-model="relateDialog.open" :title="relateDialog.title" width="92%" append-to-body destroy-on-close>
      <lc-relate-form-list v-if="relateDialog.open" :table-name="portalConfig.mainTableName" :id="relateDialog.mainId" :default-active-field="relateDialog.activeField" nav-position="top" />
    </el-dialog>
  </div>
</template>`;
}

function genScript(portalConfig, servicePrefix) {
  const mainTableName = portalConfig.mainTableName || '';
  const mainModelName = portalConfig.mainModelName || '';
  return `<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import request from '@/utils/request'
import { useRouter } from 'vue-router'
import { DataBoard, Setting, TrendCharts, Grid, Folder, Document } from '@element-plus/icons-vue'

const router = useRouter()
const activeStage = ref('base')
const bottomTab = ref('todo')
const portalConfig = ref(${JSON.stringify(portalConfig)})
const cardData = reactive({})
const cardLoading = reactive({})
const cardPagination = reactive({})
const cardQuery = reactive({})
const baseOtherModules = ref(portalConfig.value.baseOtherModules || [])
const statValues = reactive({})
const listDialog = reactive({ open: false, title: '', tableName: '', queryParams: {} })
const relateDialog = reactive({ open: false, title: '', mainId: null, activeField: '' })

const gradientColors = ['linear-gradient(135deg, #667eea 0%, #764ba2 100%)', 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)', 'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)', 'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)', 'linear-gradient(135deg, #fa709a 0%, #fee140 100%)']
const progressColors = [{ color: '#f56c6c', percentage: 30 }, { color: '#e6a23c', percentage: 60 }, { color: '#409eff', percentage: 80 }, { color: '#67c23a', percentage: 100 }]
const btnTypes = ['primary', 'success', 'warning', 'danger', 'info']
function getBtnType(sm) { return btnTypes[Math.abs(hashCode(sm.moduleName || '')) % btnTypes.length] }
function hashCode(str) { let h = 0; for (let i = 0; i < str.length; i++) h = ((h << 5) - h) + str.charCodeAt(i); return h }

const statPageItems = computed(() => (portalConfig.value.statStages || []).filter(s => s.stageType === '0'))
const statChartItems = computed(() => (portalConfig.value.statStages || []).filter(s => s.stageType === '1'))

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

function calcProgress(stage, row) {
  const total = (stage.subModels || []).length
  if (!total) return 0
  const filled = Number(row._filledCount || 0)
  return Math.min(100, Math.round(filled / total * 100))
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

function openStatPage(st) {
  if (st.pageRoute) router.push(st.pageRoute)
}

async function loadStatValues() {
  for (const st of statChartItems.value) {
    try {
      const res = await request({ url: '/api/lc/data-service/' + st.serviceCode, method: 'get' })
      const data = res.data || []
      statValues[st.id] = data.reduce((sum, r) => sum + (Number(r.value) || 0), 0)
    } catch(e) { statValues[st.id] = '—' }
  }
}

watch(activeStage, (val) => {
  const stage = (portalConfig.value.bizStages || []).find(s => s.id === val)
  if (stage && !cardData[stage.id]) loadBizCards(stage)
})

onMounted(async () => { await loadStatValues() })
<\/script>`;
}

function genStyle() {
  return `<style scoped>
.wp-container { display: flex; height: calc(100vh - 84px); overflow: hidden; background: #f0f2f5; }
.wp-left { width: 200px; min-width: 200px; display: flex; flex-direction: column; background: #fff; border-radius: 12px; margin: 12px; padding: 16px 12px; box-shadow: 0 2px 12px rgba(0,0,0,.04); }
.wp-stage-list { flex: 1; overflow-y: auto; }
.wp-stage-item { display: flex; align-items: center; gap: 10px; padding: 14px 16px; margin-bottom: 8px; border-radius: 10px; cursor: pointer; font-size: 14px; color: #606266; transition: all .25s; }
.wp-stage-item:hover { background: #f5f7fa; }
.wp-stage-item.active { background: linear-gradient(135deg, #409eff, #66b1ff); color: #fff; font-weight: 600; box-shadow: 0 4px 12px rgba(64,158,255,.3); }
.wp-stage-item .el-icon { font-size: 18px; }
.wp-bottom-tabs { margin-top: 12px; max-height: 240px; overflow: hidden; }
.wp-right { flex: 1; overflow-y: auto; padding: 16px 20px; }
.wp-content { animation: fadeIn .3s ease; }
@keyframes fadeIn { from { opacity: 0; transform: translateY(8px); } to { opacity: 1; transform: none; } }
.wp-section-header { display: flex; align-items: center; gap: 8px; margin-bottom: 16px; }
.wp-section-header h3 { margin: 0; font-size: 16px; font-weight: 600; color: #303133; }
.wp-section-header .el-icon { font-size: 20px; color: #409eff; }
.wp-more-link { margin-left: auto; font-size: 13px; color: #409eff; cursor: pointer; }
.wp-module-links { display: grid; grid-template-columns: repeat(auto-fill, minmax(140px, 1fr)); gap: 12px; margin-bottom: 16px; }
.wp-link-card { display: flex; align-items: center; gap: 10px; padding: 14px 16px; background: #fff; border-radius: 10px; cursor: pointer; transition: all .2s; box-shadow: 0 1px 4px rgba(0,0,0,.06); }
.wp-link-card:hover { box-shadow: 0 4px 12px rgba(0,0,0,.1); transform: translateY(-2px); }
.wp-link-icon { width: 36px; height: 36px; border-radius: 8px; background: linear-gradient(135deg, #409eff, #66b1ff); display: flex; align-items: center; justify-content: center; color: #fff; font-size: 18px; }
.wp-biz-query { margin-bottom: 16px; padding: 12px 16px; background: #fff; border-radius: 10px; box-shadow: 0 1px 4px rgba(0,0,0,.04); }
.wp-card-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }
.wp-data-card { background: #fff; border-radius: 12px; padding: 20px; box-shadow: 0 2px 8px rgba(0,0,0,.04); transition: all .2s; }
.wp-data-card:hover { box-shadow: 0 4px 16px rgba(0,0,0,.08); transform: translateY(-2px); }
.wp-card-title { font-size: 15px; font-weight: 600; color: #303133; margin-bottom: 12px; display: flex; align-items: center; justify-content: space-between; }
.wp-card-tag { cursor: pointer; }
.wp-card-fields { margin-bottom: 12px; }
.wp-card-field { font-size: 13px; line-height: 2; display: flex; }
.wp-field-label { color: #909399; min-width: 56px; }
.wp-field-value { color: #303133; }
.wp-sub-btns { display: flex; flex-wrap: wrap; gap: 8px; margin: 12px 0 8px; }
.wp-badge-num { margin-left: 4px; }
.wp-progress { margin-top: 8px; }
.wp-progress-text { font-size: 12px; color: #909399; margin-top: 4px; display: flex; justify-content: space-between; }
.wp-progress-num { color: #409eff; font-weight: 600; }
.wp-stat-page-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 16px; }
.wp-stat-page-card { display: flex; align-items: center; gap: 16px; padding: 20px 24px; background: #fff; border-radius: 12px; cursor: pointer; transition: all .2s; box-shadow: 0 2px 8px rgba(0,0,0,.04); }
.wp-stat-page-card:hover { box-shadow: 0 4px 16px rgba(0,0,0,.1); transform: translateY(-2px); }
.wp-stat-icon { width: 48px; height: 48px; border-radius: 12px; display: flex; align-items: center; justify-content: center; color: #fff; font-size: 22px; flex-shrink: 0; }
.wp-stat-info { flex: 1; }
.wp-stat-title { font-size: 15px; font-weight: 600; color: #303133; }
.wp-stat-desc { font-size: 12px; color: #909399; margin-top: 4px; }
.wp-stat-chart-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; }
.wp-stat-num-card { background: #fff; border-radius: 12px; padding: 20px; text-align: center; box-shadow: 0 2px 8px rgba(0,0,0,.04); transition: all .2s; }
.wp-stat-num-card:hover { box-shadow: 0 4px 12px rgba(0,0,0,.08); }
.wp-stat-num-icon { width: 44px; height: 44px; border-radius: 10px; display: flex; align-items: center; justify-content: center; color: #fff; font-size: 20px; margin: 0 auto 12px; }
.wp-stat-num-value { font-size: 28px; font-weight: 700; color: #303133; }
.wp-stat-num-label { font-size: 13px; color: #909399; margin-top: 4px; }
.wp-chart-col { margin-bottom: 16px; }
@media (max-width: 1200px) { .wp-card-grid { grid-template-columns: repeat(2, 1fr); } .wp-stat-chart-grid { grid-template-columns: repeat(2, 1fr); } }
</style>`;
}

/**
 * 生成工作门户 SFC 模板。
 * @param {Object} portalConfig - 完整配置 JSON（后端 /workPortal/configJson 接口返回）
 * @param {string} servicePrefix - 数据服务前缀
 * @returns {string} 完整 Vue SFC 源码
 */
export function buildWorkPortalSfcTemplate(portalConfig, servicePrefix) {
  return [
    genTemplate(portalConfig, servicePrefix),
    genScript(portalConfig, servicePrefix),
    genStyle()
  ].join('\n\n');
}
