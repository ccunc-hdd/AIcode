<template>
  <div class="training-workbench">
    <el-row :gutter="20">
      <el-col :span="5" class="left-panel">
        <div class="tab-container">
          <div :class="['tab-item', { active: activeStage === 'base' }]" @click="switchStage('base')">
            <el-icon><DataBoard /></el-icon>
            <span>基础数据</span>
          </div>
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
        <!-- 基础数据 -->
        <div v-show="activeStage === 'base'" class="tab-content">
          <div v-if="(portalConfig.baseOtherModules || []).length" class="section-block">
            <div class="section-header">
              <el-icon><Folder /></el-icon>
              <span>其他模块</span>
            </div>
            <div class="stats-card-grid">
              <div
                v-for="(m, idx) in (portalConfig.baseOtherModules || [])"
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
              <span>课程管理列表</span>
            </div>
            <el-form
              v-if="(portalConfig.queryFields || []).length"
              :model="baseQuery"
              inline
              class="toolbar"
            >
              <el-form-item v-for="f in portalConfig.queryFields" :key="f.columnName" :label="f.columnComment">
                <el-input
                  v-model="baseQuery[f.columnName]"
                  clearable
                  placeholder="请输入"
                  @keyup.enter="searchBaseList"
                />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" icon="Search" @click="searchBaseList">搜索</el-button>
                <el-button icon="Refresh" @click="resetBaseQuery">重置</el-button>
              </el-form-item>
            </el-form>
            <div class="operation-toolbar mb8">
              <el-button v-if="hasPerm(portalConfig.mainTableName, 'canAdd')" type="primary" plain icon="Plus" @click="handleBaseAdd">添加</el-button>
              <el-button v-if="hasPerm(portalConfig.mainTableName, 'canEdit')" type="success" plain icon="Edit" :disabled="baseSingle" @click="handleBaseUpdate()">修改</el-button>
              <el-button v-if="hasPerm(portalConfig.mainTableName, 'canDelete')" type="danger" plain icon="Delete" :disabled="baseMultiple" @click="handleBaseDelete">删除</el-button>
            </div>
            <el-table
              v-loading="baseLoading"
              :data="baseRows"
              border
              style="width: 100%"
              @selection-change="handleBaseSelectionChange"
            >
              <el-table-column type="selection" width="55" align="center" />
              <el-table-column type="index" label="序号" width="55" align="center" />
              <el-table-column
                v-for="c in (portalConfig.listFields || [])"
                :key="c.columnName"
                :prop="c.columnName"
                :label="c.columnComment"
                min-width="120"
                show-overflow-tooltip
              />
              <el-table-column label="操作" width="160" align="center" fixed="right">
                <template #default="scope">
                  <el-button v-if="hasPerm(portalConfig.mainTableName, 'canEdit')" link type="primary" @click="handleBaseUpdate(scope.row)">修改</el-button>
                  <el-button v-if="hasPerm(portalConfig.mainTableName, 'canDelete')" link type="primary" @click="handleBaseDelete(scope.row)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
            <pagination
              v-if="baseTotal > 0"
              :total="baseTotal"
              v-model:page="basePageNum"
              v-model:limit="basePageSize"
              @pagination="loadBaseList"
            />
          </div>
        </div>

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
              <span>其他模块</span>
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
              <span>课程管理列表</span>
            </div>
            <el-form
              v-if="s.showMainQuery === '1' && (portalConfig.queryFields || []).length"
              :model="ensureCardQuery(s)"
              inline
              class="toolbar"
            >
              <el-form-item v-for="f in portalConfig.queryFields" :key="f.columnName" :label="f.columnComment">
                <el-input
                  v-model="ensureCardQuery(s)[f.columnName]"
                  clearable
                  placeholder="请输入"
                  @keyup.enter="searchBizCards(s)"
                />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="searchBizCards(s)">搜索</el-button>
                <el-button @click="resetBizQuery(s)">重置</el-button>
              </el-form-item>
            </el-form>

            <div v-loading="cardLoading[s.id]" class="card-grid">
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
                <div v-if="s.subModels && s.subModels.length" class="card-footer">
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

    <!-- 基础数据主模块表单（非 lc 组件） -->
    <el-dialog
      v-model="baseFormOpen"
      :title="baseFormTitle"
      width="80%"
      align-center
      draggable
      append-to-body
      destroy-on-close
      class="modal-dialog"
      :show-close="false"
      @close="baseFormOpen = false"
    >
      <dynamic-renderer
        v-if="baseFormOpen"
        :path="'/dynamic/' + portalConfig.mainTableName + '/form'"
        :mode="baseFormMode"
        :id="baseFormId"
        @success="handleBaseFormSuccess"
        @switch-mode="(m) => baseFormMode = m"
      />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, watch, onMounted } from 'vue'
import request from '@/utils/request'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { DataBoard, Setting, Folder, ArrowRight } from '@element-plus/icons-vue'
import useMetadataStore from '@/store/modules/metadata'

const router = useRouter()
const metadataStore = useMetadataStore()
const appId = ref(sessionStorage.getItem('App-Id'))
const activeStage = ref('base')
const portalConfig = ref({"portalName":"test","mainTableName":"lc_kc","mainModelName":"课程管理","mainModelId":"347964852737806336","listFields":[{"columnName":"title","columnComment":"课程名称","componentType":"input","optionType":"remote","options":""},{"columnName":"summary","columnComment":"学习目标","componentType":"textarea","optionType":"remote","options":""},{"columnName":"category_id","columnComment":"课程分类","componentType":"cascader","optionType":"remote","options":"初级,中级,高级,全部"},{"columnName":"attachment","columnComment":"附件","componentType":"upload","optionType":"remote","options":""},{"columnName":"course_no","columnComment":"课程编号","componentType":"input","optionType":"remote","options":""},{"columnName":"teacher","columnComment":"讲师","componentType":"input","optionType":"remote","options":""},{"columnName":"principal","columnComment":"负责人","componentType":"input","optionType":"remote","options":""},{"columnName":"is_pub","columnComment":"是否公开","componentType":"switch","optionType":"remote","options":""},{"columnName":"hot_score","columnComment":"热度评分","componentType":"rate","optionType":"remote","options":""}],"queryFields":[{"columnName":"title","columnComment":"课程名称","componentType":"input"},{"columnName":"course_no","columnComment":"课程编号","componentType":"input"},{"columnName":"teacher","columnComment":"讲师","componentType":"input"},{"columnName":"principal","columnComment":"负责人","componentType":"input"}],"firstSelectField":{"columnName":"category_id","columnComment":"课程分类","componentType":"cascader","optionType":"remote","options":"初级,中级,高级,全部"},"baseOtherModules":[{"id":"347964853102710784","tableName":"lc_zj","moduleName":"课程章节"},{"id":"347973802824699904","tableName":"lc_kcgl","moduleName":"在线考试考场管理"},{"id":"347975086793428992","tableName":"lc_xxtl","moduleName":"学习讨论"},{"id":"347975087078641664","tableName":"lc_xxbj","moduleName":"学习笔记"}],"bizStages":[{"id":"358540262705860608","stageName":"123","mainQueryCondition":"","orderNum":1,"showMainPagination":"1","showMainQuery":"1","subLinkType":"0","workbenchPageId":"356334507743383552","workbenchRoute":"/dynamic/lc_kc/workbench_356324604433797120","serviceCode":"api_wp_357820482457833472_biz_358540262705860608","subModels":[{"id":"347964853102710784","tableName":"lc_zj","moduleName":"课程章节","countField":"wp_cnt_347964853102710784","columns":[{"columnName":"title","columnComment":"章节标题","componentType":"input","optionType":"remote","options":""},{"columnName":"summary","columnComment":"学习目标","componentType":"textarea","optionType":"remote","options":""},{"columnName":"category_id","columnComment":"章节类型","componentType":"cascader","optionType":"remote","options":"视频,图文,音频,考试,作业,外部链接"},{"columnName":"attachment","columnComment":"学习文件","componentType":"upload","optionType":"remote","options":""},{"columnName":"code","columnComment":"章节编码","componentType":"input","optionType":"remote","options":""},{"columnName":"is_free","columnComment":"是否免费","componentType":"switch","optionType":"remote","options":""},{"columnName":"external_link","columnComment":"外部链接","componentType":"input","optionType":"remote","options":""}],"queryFields":[{"columnName":"title","columnComment":"章节标题","componentType":"input"},{"columnName":"code","columnComment":"章节编码","componentType":"input"},{"columnName":"is_free","columnComment":"是否免费","componentType":"switch"},{"columnName":"external_link","columnComment":"外部链接","componentType":"input"}],"linkMode":"relation","relateFieldName":"chapter_ids","fkColumnName":null,"listServiceCode":"api_wp_357820482457833472_sub_lc_zj"},{"id":"347973802824699904","tableName":"lc_kcgl","moduleName":"在线考试考场管理","countField":"wp_cnt_347973802824699904","columns":[{"columnName":"title","columnComment":"考场名称","componentType":"input","optionType":"remote","options":""},{"columnName":"summary","columnComment":"备注说明","componentType":"textarea","optionType":"remote","options":""},{"columnName":"category_id","columnComment":"考试类型","componentType":"cascader","optionType":"text","options":"正式考试,模拟考试,练习模式,竞赛模式"},{"columnName":"attachment","columnComment":"附件资料","componentType":"upload","optionType":"remote","options":""},{"columnName":"kcbh","columnComment":"考场编号","componentType":"input","optionType":null,"options":""},{"columnName":"sfjk","columnComment":"是否监考","componentType":"switch","optionType":null,"options":""},{"columnName":"sfxsda","columnComment":"显示答案","componentType":"switch","optionType":null,"options":""},{"columnName":"sfqy","columnComment":"是否启用","componentType":"switch","optionType":null,"options":""}],"queryFields":[{"columnName":"title","columnComment":"考场名称","componentType":"input"},{"columnName":"kcbh","columnComment":"考场编号","componentType":"input"},{"columnName":"sfjk","columnComment":"是否监考","componentType":"switch"},{"columnName":"sfxsda","columnComment":"显示答案","componentType":"switch"}],"linkMode":"relation","relateFieldName":"kcgl_id","fkColumnName":null,"listServiceCode":"api_wp_357820482457833472_sub_lc_kcgl"}],"otherModels":[{"id":"347975086793428992","tableName":"lc_xxtl","moduleName":"学习讨论","listServiceCode":"api_wp_357820482457833472_other_lc_xxtl","columns":[{"columnName":"title","columnComment":"讨论主题","componentType":"input","optionType":"remote","options":""},{"columnName":"summary","columnComment":"内容摘要","componentType":"textarea","optionType":"remote","options":""},{"columnName":"category_id","columnComment":"讨论类型","componentType":"cascader","optionType":"remote","options":"课程讨论,章节讨论,答疑讨论,经验分享"},{"columnName":"attachment","columnComment":"附件","componentType":"upload","optionType":"remote","options":""},{"columnName":"is_top","columnComment":"是否置顶","componentType":"switch","optionType":"remote","options":""},{"columnName":"is_elite","columnComment":"是否精华","componentType":"switch","optionType":"remote","options":""},{"columnName":"is_anonymous","columnComment":"是否匿名","componentType":"switch","optionType":"remote","options":""},{"columnName":"allow_reply","columnComment":"允许回复","componentType":"switch","optionType":"remote","options":""}],"queryFields":[{"columnName":"title","columnComment":"讨论主题","componentType":"input"},{"columnName":"is_top","columnComment":"是否置顶","componentType":"switch"},{"columnName":"is_elite","columnComment":"是否精华","componentType":"switch"},{"columnName":"is_anonymous","columnComment":"是否匿名","componentType":"switch"}]},{"id":"347975087078641664","tableName":"lc_xxbj","moduleName":"学习笔记","listServiceCode":"api_wp_357820482457833472_other_lc_xxbj","columns":[{"columnName":"title","columnComment":"笔记标题","componentType":"input","optionType":"remote","options":""},{"columnName":"summary","columnComment":"笔记摘要","componentType":"textarea","optionType":"remote","options":""},{"columnName":"category_id","columnComment":"复习状态","componentType":"cascader","optionType":"remote","options":"未复习,已复习,需复习,已掌握"},{"columnName":"attachment","columnComment":"附件上传","componentType":"upload","optionType":"remote","options":""},{"columnName":"is_public","columnComment":"是否公开","componentType":"switch","optionType":"remote","options":""}],"queryFields":[{"columnName":"title","columnComment":"笔记标题","componentType":"input"},{"columnName":"is_public","columnComment":"是否公开","componentType":"switch"}]}]},{"id":"358540262726832128","stageName":"234","mainQueryCondition":"","orderNum":2,"showMainPagination":"1","showMainQuery":"1","subLinkType":"1","workbenchPageId":"356334507743383552","workbenchRoute":"/dynamic/lc_kc/workbench_356324604433797120","serviceCode":"api_wp_357820482457833472_biz_358540262726832128","subModels":[{"id":"347964853102710784","tableName":"lc_zj","moduleName":"课程章节","countField":"wp_cnt_347964853102710784","columns":[{"columnName":"title","columnComment":"章节标题","componentType":"input","optionType":"remote","options":""},{"columnName":"summary","columnComment":"学习目标","componentType":"textarea","optionType":"remote","options":""},{"columnName":"category_id","columnComment":"章节类型","componentType":"cascader","optionType":"remote","options":"视频,图文,音频,考试,作业,外部链接"},{"columnName":"attachment","columnComment":"学习文件","componentType":"upload","optionType":"remote","options":""},{"columnName":"code","columnComment":"章节编码","componentType":"input","optionType":"remote","options":""},{"columnName":"is_free","columnComment":"是否免费","componentType":"switch","optionType":"remote","options":""},{"columnName":"external_link","columnComment":"外部链接","componentType":"input","optionType":"remote","options":""}],"queryFields":[{"columnName":"title","columnComment":"章节标题","componentType":"input"},{"columnName":"code","columnComment":"章节编码","componentType":"input"},{"columnName":"is_free","columnComment":"是否免费","componentType":"switch"},{"columnName":"external_link","columnComment":"外部链接","componentType":"input"}],"linkMode":"relation","relateFieldName":"chapter_ids","fkColumnName":null,"listServiceCode":"api_wp_357820482457833472_sub_lc_zj"}],"otherModels":[]}],"servicePrefix":"api_wp_357820482457833472"})
const cardData = reactive({})
const cardLoading = reactive({})
const cardPagination = reactive({})
const cardQuery = reactive({})
const modelPerms = reactive({})
const firstSelectOptions = ref([])
const statsGradients = ["linear-gradient(135deg, #667eea 0%, #764ba2 100%)","linear-gradient(135deg, #f093fb 0%, #f5576c 100%)","linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)","linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)"]

const baseRows = ref([])
const baseLoading = ref(false)
const baseTotal = ref(0)
const basePageNum = ref(1)
const basePageSize = ref(10)
const baseQuery = reactive({"title":"","course_no":"","teacher":"","principal":""})
const baseIds = ref([])
const baseSingle = ref(true)
const baseMultiple = ref(true)
const baseFormOpen = ref(false)
const baseFormTitle = ref('')
const baseFormMode = ref('add')
const baseFormId = ref(undefined)

const btnTypes = ['primary', 'success', 'warning', 'danger', 'info']
function getBtnType(sm) { return btnTypes[Math.abs(hashCode(sm.moduleName || '')) % btnTypes.length] }
function hashCode(str) { let h = 0; for (let i = 0; i < str.length; i++) h = ((h << 5) - h) + str.charCodeAt(i); return h }

function normalizePortalListResult(res) {
  if (!res) {
    return { rows: [], total: 0 }
  }
  let payload = res
  if (res.data != null && (Array.isArray(res.data) || Array.isArray(res.data.rows) || res.data.total != null)) {
    payload = res.data
  }
  let rows = []
  if (Array.isArray(payload)) {
    rows = payload
  } else if (Array.isArray(payload?.rows)) {
    rows = payload.rows
  } else if (Array.isArray(res.rows)) {
    rows = res.rows
  }
  rows = rows.filter(r => r != null)
  const total = Array.isArray(payload)
    ? rows.length
    : (Number(payload?.total ?? res.total) || rows.length || 0)
  return { rows, total }
}

function emptyPerm() {
  return { loaded: false, canView: 0, canAdd: 0, canEdit: 0, canDelete: 0, canImport: 0, canExport: 0 }
}

function hasPerm(tableName, key) {
  if (!tableName) return false
  const p = modelPerms[tableName]
  return !!(p && p.loaded && Number(p[key]) === 1)
}

async function loadPermForModel(modelId, tableName) {
  if (!modelId || !tableName) return
  if (!modelPerms[tableName]) modelPerms[tableName] = emptyPerm()
  try {
    const res = await request({
      url: '/lowCode/modelRole/currentUserInfo/' + modelId,
      method: 'get'
    })
    if (res.code === 200 && res.data) {
      const p = modelPerms[tableName]
      ;['canView', 'canAdd', 'canEdit', 'canDelete', 'canImport', 'canExport'].forEach(k => {
        if (res.data[k] !== undefined && res.data[k] !== null) {
          p[k] = Number(res.data[k]) === 1 ? 1 : 0
        }
      })
      if (res.data.canList != null && res.data.canView == null) {
        p.canView = Number(res.data.canList) === 1 ? 1 : 0
      }
    }
  } catch (e) {
    console.error('加载模块权限失败:', e)
  } finally {
    modelPerms[tableName].loaded = true
  }
}

/** 仅加载主模块权限，供基础列表按钮校验使用 */
async function loadAllModelPermissions() {
  const cfg = portalConfig.value || {}
  if (cfg.mainModelId && cfg.mainTableName) {
    await loadPermForModel(cfg.mainModelId, cfg.mainTableName)
  }
}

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

async function loadBaseList() {
  baseLoading.value = true
  try {
    const params = { pageNum: basePageNum.value, pageSize: basePageSize.value, ...baseQuery }
    const res = await request({
      url: '/lowCode/data/' + portalConfig.value.mainTableName + '/list',
      method: 'get',
      params
    })
    if (res.code === 200) {
      baseRows.value = res.rows || []
      baseTotal.value = res.total || 0
    } else {
      baseRows.value = []
      baseTotal.value = 0
    }
  } catch (e) {
    console.error('加载主模块列表失败', e)
    baseRows.value = []
    baseTotal.value = 0
  } finally {
    baseLoading.value = false
  }
}

function searchBaseList() {
  basePageNum.value = 1
  loadBaseList()
}

function resetBaseQuery() {
  for (const k of Object.keys(baseQuery)) baseQuery[k] = ''
  searchBaseList()
}

function handleBaseSelectionChange(selection) {
  baseIds.value = selection.map(item => item.id)
  baseSingle.value = selection.length !== 1
  baseMultiple.value = !selection.length
}

function handleBaseAdd() {
  if (!hasPerm(portalConfig.value.mainTableName, 'canAdd')) {
    ElMessage.warning('没有新增权限')
    return
  }
  baseFormTitle.value = '添加' + (portalConfig.value.mainModelName || '')
  baseFormMode.value = 'add'
  baseFormId.value = undefined
  baseFormOpen.value = true
}

function handleBaseUpdate(row) {
  if (!hasPerm(portalConfig.value.mainTableName, 'canEdit')) {
    ElMessage.warning('没有修改权限')
    return
  }
  const id = row?.id || baseIds.value[0]
  if (!id) return
  baseFormTitle.value = '修改' + (portalConfig.value.mainModelName || '')
  baseFormMode.value = 'edit'
  baseFormId.value = id
  baseFormOpen.value = true
}

function handleBaseDelete(row) {
  if (!hasPerm(portalConfig.value.mainTableName, 'canDelete')) {
    ElMessage.warning('没有删除权限')
    return
  }
  const ids = row?.id ? [row.id] : baseIds.value
  if (!ids.length) return
  ElMessageBox.confirm('是否确认删除选中的数据？').then(() => {
    return request({
      url: '/lowCode/data/' + portalConfig.value.mainTableName + '/' + ids.join(','),
      method: 'delete'
    })
  }).then(() => {
    ElMessage.success('删除成功')
    loadBaseList()
  }).catch(() => {})
}

function handleBaseFormSuccess() {
  baseFormOpen.value = false
  loadBaseList()
}

function openModuleListPage(m) {
  if (!m?.tableName) return
  router.push('/dynamic/' + m.tableName + '/list')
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
  if (val === 'base') {
    loadBaseList()
    return
  }
  const stage = (portalConfig.value.bizStages || []).find(s => String(s.id) === String(val))
  if (stage) loadBizCards(stage)
})

onMounted(async () => {
  await Promise.all([loadAllModelPermissions(), loadFirstSelectOptions()])
  if (activeStage.value === 'base') loadBaseList()
})
</script>

<style scoped>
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

.operation-toolbar {
  margin-bottom: 12px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.mb8 {
  margin-bottom: 8px;
}

.card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(380px, 1fr));
  gap: 20px;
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
  flex-wrap: wrap;
  padding-top: 10px;
  border-top: 1px solid #ebeef5;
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
  .card-grid {
    grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  }
  .stats-card-grid {
    grid-template-columns: 1fr;
  }
}
</style>