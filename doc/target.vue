<template>
  <div class="wb-detail" :class="{ 'wb-solo': soloMode }">
    <div v-if="!soloMode" class="wb-header">
      <div class="wb-header-bar">
        <div class="wb-header-title-text">{{ headerTitle }}</div>
        <div class="wb-header-fields">
          <div v-for="f in headerInfoFields" :key="f.columnName" class="wb-info-item">
            <span class="wb-info-label">{{ f.columnComment }}：</span>
            <span class="wb-info-value">{{ displayFieldValue(f, mainRecord) }}</span>
          </div>
        </div>
      </div>
    </div>
    <div class="wb-body">
      
      <div v-if="!soloMode" class="wb-left-nav">
        
        <div v-for="group in navGroups" :key="group.key" class="wb-nav-group">
          <div class="wb-nav-group-title" :class="{ expanded: expandedGroups[group.key] !== false }"
               @click="toggleGroup(group.key)">
            <span>{{ group.label }}</span>
            <span class="wb-nav-caret">{{ expandedGroups[group.key] === false ? '▸' : '▾' }}</span>
          </div>
          <div v-show="expandedGroups[group.key] !== false" class="wb-nav-group-body">
            <div v-for="tab in group.tabs" :key="tab.key" class="wb-nav-item"
                 :class="{ active: isNavTabActive(tab) }" @click="selectNavNode(tab.key)">
              <span>{{ tab.label }}</span>
            </div>
          </div>
        </div>
        <template v-if="!navGroups.length && !singleSubMode">
          <div v-for="tab in flatTabs" :key="tab.key" class="wb-nav-item"
               :class="{ active: isNavTabActive(tab) }" @click="selectNavNode(tab.key)">
            <span>{{ tab.label }}</span>
          </div>
        </template>
        
      </div>
      <div class="wb-content">
        
        
        <div v-if="activeSub" class="wb-tab-content">
          <el-empty v-if="!currentId" description="请先选择一条主数据" :image-size="72" />
          <template v-else-if="activeSub.oneToOne">
            <div v-show="activeSub && activeSub.tableName === 'lc_zj'">
              <div class="wb-panel-head">
                <span>课程章节</span>
                <div class="wb-panel-actions">
                  <el-button v-if="modelPerms['lc_zj']?.canEdit === 1 && isFormReadOnly('lc_zj')" type="primary" size="small" @click="startEditForm('lc_zj')">修改</el-button>
                  <template v-if="!isFormReadOnly('lc_zj')">
                    <el-button size="small" @click="cancelEditForm('lc_zj', activeSub)">取消</el-button>
                    <el-button v-if="modelPerms['lc_zj']?.canEdit === 1" type="primary" size="small" :loading="subState['lc_zj']?.saving" @click="saveSubForm(activeSub)">保存</el-button>
                  </template>
                </div>
              </div>
              <el-skeleton v-if="subState['lc_zj']?.loading" :rows="4" animated />
              <el-form v-else :model="subState['lc_zj'].form" label-width="160px" class="lc-table-form" :disabled="isFormReadOnly('lc_zj')">
                <el-row>
          <el-col :span="12">
            <el-form-item label="章节标题" prop="title">
              <span v-if="isReadOnly">{{ subState['lc_zj'].form.title }}</span>
              <el-input v-else v-model="subState['lc_zj'].form.title" placeholder="请输入章节标题" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="学习目标" prop="summary">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ subState['lc_zj'].form.summary }}</div>
              <el-input v-else type="textarea" v-model="subState['lc_zj'].form.summary" :rows="3" placeholder="请输入学习目标" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="章节类型" prop="category_id">
              <span v-if="isReadOnly">{{ getLabel(lc_zj_category_idOptions, subState['lc_zj'].form.category_id) }}</span>
              <el-cascader v-else v-model="subState['lc_zj'].form.category_id" :options="lc_zj_category_idOptions" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择章节类型" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="学习文件" prop="attachment">
              <file-upload v-model="subState['lc_zj'].form.attachment" :action="getUploadAction('lc_zj')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="视频文件" prop="video_upload">
              <video-upload v-model="subState['lc_zj'].form.video_upload" :action="getUploadAction('lc_zj')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="音频文件" prop="audio_upload">
              <audio-upload v-model="subState['lc_zj'].form.audio_upload" :action="getUploadAction('lc_zj')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序号" prop="sort_num">
              <span v-if="isReadOnly">{{ subState['lc_zj'].form.sort_num }}</span>
              <el-input-number v-else v-model="subState['lc_zj'].form.sort_num" placeholder="请输入排序号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="章节编码" prop="code">
              <span v-if="isReadOnly">{{ subState['lc_zj'].form.code }}</span>
              <el-input v-else v-model="subState['lc_zj'].form.code" placeholder="请输入章节编码" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否免费" prop="is_free">
              <el-switch v-model="subState['lc_zj'].form.is_free" active-value="1" inactive-value="0" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="试看时长" prop="preview_duration">
              <span v-if="isReadOnly">{{ subState['lc_zj'].form.preview_duration }}</span>
              <el-input-number v-else v-model="subState['lc_zj'].form.preview_duration" placeholder="请输入试看时长" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="外部链接" prop="external_link">
              <span v-if="isReadOnly">{{ subState['lc_zj'].form.external_link }}</span>
              <el-input v-else v-model="subState['lc_zj'].form.external_link" placeholder="请输入外部链接" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="参考资料" prop="reference">
              <file-upload v-model="subState['lc_zj'].form.reference" :action="getUploadAction('lc_zj')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发布状态" prop="publish_state">
              <span v-if="isReadOnly">{{ getLabel(lc_zj_publish_stateOptions, subState['lc_zj'].form.publish_state) }}</span>
              <el-select v-else v-model="subState['lc_zj'].form.publish_state" placeholder="请选择发布状态" style="width: 100%">
                <el-option v-for="item in lc_zj_publish_stateOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="章节内容" prop="detail_content" class="is-vertical">
              <div v-if="isReadOnly" v-html="subState['lc_zj'].form.detail_content" class="editor-content-view"></div>
              <Editor v-else v-model="subState['lc_zj'].form.detail_content" :min-height="500" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="章节时长" prop="zjsj">
              <span v-if="isReadOnly">{{ subState['lc_zj'].form.zjsj }}</span>
              <el-input-number v-else v-model="subState['lc_zj'].form.zjsj" placeholder="请输入章节时长" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="章节层级" prop="chapter_level">
              <span v-if="isReadOnly">{{ getLabel(lc_zj_chapter_levelOptions, subState['lc_zj'].form.chapter_level) }}</span>
              <el-select v-else v-model="subState['lc_zj'].form.chapter_level" placeholder="请选择章节层级" style="width: 100%">
                <el-option v-for="item in lc_zj_chapter_levelOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
                </el-row>
              </el-form>
            </div>
          </template>
          <template v-else>
            <div class="wb-list-toolbar">
              <div class="wb-query-row">
                <div v-for="f in quickQueryFields(activeSub)" :key="f.columnName" class="wb-query-item">
                  <el-date-picker v-if="f.componentType === 'date' || f.componentType === 'datetime'"
                v-model="activeSubState.query[f.columnName]" type="date" value-format="YYYY-MM-DD" clearable
                :placeholder="'请选择' + f.columnComment" style="width: 100%" />
              <el-select v-else-if="f.componentType === 'select' || f.componentType === 'radio' || f.componentType === 'switch'"
                v-model="activeSubState.query[f.columnName]" clearable :placeholder="'请选择' + f.columnComment" style="width: 100%">
                <el-option label="全部" value="" />
              </el-select>
              <el-input v-else v-model="activeSubState.query[f.columnName]" clearable
                :placeholder="'请输入' + f.columnComment" @keyup.enter="runSubQuery(activeSub)" />
                </div>
              </div>
              <div class="wb-btn-row">
                <el-button type="primary" icon="Search" @click="runSubQuery(activeSub)">查询</el-button>
                <el-button icon="Refresh" @click="resetSubQuery(activeSub)">重置</el-button>
                <el-button icon="Operation" @click="openAdvancedQuery(activeSub)">高级查询</el-button>
                <el-button v-if="modelPerms[activeSub.tableName]?.canAdd === 1" type="primary" plain icon="Plus" @click="openEditor('sub', null, activeSub)">添加</el-button>
                <el-button v-if="modelPerms[activeSub.tableName]?.canEdit === 1" plain icon="Edit" :disabled="!hasSingleSelection(activeSub)" @click="editSelected(activeSub)">修改</el-button>
                <el-button v-if="modelPerms[activeSub.tableName]?.canDelete === 1" type="danger" plain icon="Delete" :disabled="!hasSelection(activeSub)" @click="removeSelected(activeSub)">删除</el-button>
                <el-button v-if="modelPerms[activeSub.tableName]?.canView === 1" plain icon="View" :disabled="!hasSingleSelection(activeSub)" @click="viewSelected(activeSub)">查看</el-button>
                <el-button v-if="modelPerms[activeSub.tableName]?.canImport === 1" plain icon="Upload" @click="ElMessage.info('请在模块列表页使用导入')">导入</el-button>
                <el-button v-if="modelPerms[activeSub.tableName]?.canExport === 1" plain icon="Download" @click="exportSubList(activeSub)">导出</el-button>
              </div>
            </div>
            <el-table v-loading="activeSubState?.loading" :data="activeSubState?.rows || []"
              style="width: 100%" border @selection-change="rows => onSubSelectionChange(activeSub, rows)">
              <el-table-column type="selection" width="48" align="center" />
              <el-table-column type="index" label="序号" width="55" align="center" />
              <el-table-column v-if="(activeSub.columns || [])[0]" :label="activeSub.columns[0].columnComment" min-width="120" show-overflow-tooltip>
                <template #default="{ row }">
                  <el-button v-if="modelPerms[activeSub.tableName]?.canView === 1" link type="primary" @click="openDetailView(activeSub.tableName, row)">{{ displayCell(activeSub.columns[0], row) }}</el-button>
                  <span v-else>{{ displayCell(activeSub.columns[0], row) }}</span>
                </template>
              </el-table-column>
              <el-table-column v-for="c in (activeSub.columns || []).slice(1, 6)" :key="c.columnName"
                :label="c.columnComment" min-width="110" show-overflow-tooltip>
                <template #default="{ row }">{{ displayCell(c, row) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="180" align="center" fixed="right">
                <template #default="{ row }">
                  <el-button v-if="modelPerms[activeSub.tableName]?.canEdit === 1" link type="primary" @click="openEditor('sub', row, activeSub, 'edit')">修改</el-button>
                  <el-button v-if="modelPerms[activeSub.tableName]?.canView === 1" link type="primary" @click="openEditor('sub', row, activeSub, 'view')">查看</el-button>
                  <el-button v-if="modelPerms[activeSub.tableName]?.canDelete === 1" link type="danger" @click="removeRow(activeSub.tableName, row.id, () => loadSubList(activeSub))">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-pagination v-if="(activeSubState?.total || 0) > 0" class="wb-pager"
              layout="total, prev, pager, next"
              :total="activeSubState.total"
              v-model:current-page="activeSubState.page"
              :page-size="activeSubState.pageSize"
              @current-change="() => loadSubList(activeSub)" />
          </template>
        </div>
        <el-empty v-else-if="activeNode && activeNode !== 'lr_panel' && activeNode !== 'single_sub' && activeNode !== 'main'"
          description="未找到对应子模块面板" :image-size="72" />
        
        
      </div>
    </div>

    <el-drawer v-model="advancedVisible" title="高级查询" direction="rtl" size="420px" destroy-on-close>
      <div v-if="advancedSub" class="wb-advanced-body">
        <div v-for="f in (advancedSub.queryFields || [])" :key="f.columnName" class="wb-advanced-item">
          <el-date-picker v-if="f.componentType === 'date' || f.componentType === 'datetime'"
            v-model="subState[advancedSub.tableName].query[f.columnName]" type="date" value-format="YYYY-MM-DD"
            clearable :placeholder="'请选择' + f.columnComment" style="width: 100%" />
          <el-select v-else-if="f.componentType === 'select' || f.componentType === 'radio' || f.componentType === 'switch'"
            v-model="subState[advancedSub.tableName].query[f.columnName]" clearable :placeholder="'请选择' + f.columnComment" style="width: 100%">
            <el-option label="全部" value="" />
          </el-select>
          <el-input v-else v-model="subState[advancedSub.tableName].query[f.columnName]" clearable
            :placeholder="'请输入' + f.columnComment" />
        </div>
        <div class="wb-advanced-actions">
          <el-button type="primary" @click="runSubQuery(advancedSub); advancedVisible = false">查询</el-button>
          <el-button @click="resetSubQuery(advancedSub)">重置</el-button>
        </div>
      </div>
    </el-drawer>

    <el-dialog v-model="detailVisible" :title="detailTitle" width="82%" top="5vh" append-to-body destroy-on-close>
      <el-form v-if="detailVisible" :model="detailForm" label-width="120px" class="wb-native-form" disabled>
        <el-row :gutter="16">
          <el-col v-for="f in detailFields" :key="f.columnName" :span="f.componentType === 'textarea' ? 24 : 12">
            <el-form-item :label="f.columnComment">
              <el-input v-model="detailForm[f.columnName]" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-dialog>

    <el-dialog v-model="formOpen" :title="formTitle" width="80%" align-center draggable append-to-body destroy-on-close class="form-dialog" :show-close="false" @close="handleFormDialogClose">
      <dynamic-renderer v-if="formOpen" :path="getFormPath()" :mode="formMode" :id="formId" @success="handleFormSuccess" @switch-mode="handleFormSwitchMode" />
    </el-dialog>
  </div>
</template>
<script setup>
import { ref, computed, reactive, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Grid, Edit, Delete } from '@element-plus/icons-vue'
import request from '@/utils/request'
import useMetadataStore from '@/store/modules/metadata'

const SELECT_TYPES = ['select', 'cascader', 'checkbox', 'radio', 'tree-select', 'transfer', 'checkbox-group', 'select-multiple']
const UPLOAD_TYPES = ['upload', 'image-upload', 'audio', 'video']
const props = defineProps({
  id: { type: [String, Number], default: undefined }
})
const route = useRoute()
const metadataStore = useMetadataStore()
const appId = ref(sessionStorage.getItem('App-Id'))
const workbenchName = 'test'
const mainModuleName = '课程'
const mainTableName = 'lc_course'
const mainModelId = ''
const hasTopHeader = true
const currentId = computed(() => props.id ?? route.query?.id ?? route.query?.mainId ?? route.params?.id)
const lc_zj_category_idOptions = ref([])
const lc_zj_publish_stateOptions = ref([])
const lc_zj_chapter_levelOptions = ref([])

const getUploadAction = (tName) => '/lowCode/file/upload/' + tName
const modelPerms = reactive({})
const formModes = reactive({})
const queryNode = computed(() => {
  const q = route.query || {}
  const raw = q.node || q.panel || q.menu || ''
  return Array.isArray(raw) ? String(raw[0] || '') : String(raw || '')
})
const soloMode = computed(() => {
  const q = route.query || {}
  const raw = q.only ?? q.solo ?? q.embed
  const v = Array.isArray(raw) ? raw[0] : raw
  return v === true || v === 1 || v === '1' || v === 'true'
})
const activeNode = ref(hasTopHeader ? '' : 'main')
const mainRecord = ref({})
const mainForm = ref({})
const mainSaving = ref(false)
const infoFields = [{"columnName":"title","columnComment":"标题","componentType":"input"}]
const mainFormFields = []
const navSubModels = [{"id":"347964853102710784","tableName":"lc_zj","moduleName":"课程章节","key":"lc_zj","label":"课程章节","oneToOne":true,"linkMode":"relation","relateFieldName":"chapter_ids","columns":[{"columnName":"title","columnComment":"章节标题","componentType":"input"},{"columnName":"summary","columnComment":"学习目标","componentType":"textarea"},{"columnName":"category_id","columnComment":"章节类型","componentType":"cascader"},{"columnName":"attachment","columnComment":"学习文件","componentType":"upload"},{"columnName":"video_upload","columnComment":"视频文件","componentType":"video"}],"formFields":[{"columnName":"title","columnComment":"章节标题","componentType":"input","span":12},{"columnName":"summary","columnComment":"学习目标","componentType":"textarea","span":24},{"columnName":"category_id","columnComment":"章节类型","componentType":"cascader","optionType":"remote","span":12},{"columnName":"attachment","columnComment":"学习文件","componentType":"upload","span":24},{"columnName":"video_upload","columnComment":"视频文件","componentType":"video","span":24},{"columnName":"audio_upload","columnComment":"音频文件","componentType":"audio","span":24},{"columnName":"sort_num","columnComment":"排序号","componentType":"input-number","span":12},{"columnName":"code","columnComment":"章节编码","componentType":"input","span":12},{"columnName":"is_free","columnComment":"是否免费","componentType":"switch","span":12},{"columnName":"preview_duration","columnComment":"试看时长","componentType":"input-number","span":12},{"columnName":"external_link","columnComment":"外部链接","componentType":"input","span":12},{"columnName":"reference","columnComment":"参考资料","componentType":"upload","span":24},{"columnName":"publish_state","columnComment":"发布状态","componentType":"select","optionType":"remote","span":12},{"columnName":"detail_content","columnComment":"章节内容","componentType":"editor","span":24},{"columnName":"zjsj","columnComment":"章节时长","componentType":"input-number","span":12},{"columnName":"chapter_level","columnComment":"章节层级","componentType":"select","optionType":"text","options":"1:一级,2:二级","span":12}],"queryFields":[]}]
const categoryMeta = [{"key":"cat_1","label":"123","tabs":[{"id":"347964853102710784","tableName":"lc_zj","moduleName":"课程章节","key":"lc_zj","label":"课程章节","oneToOne":true,"linkMode":"relation","relateFieldName":"chapter_ids","columns":[{"columnName":"title","columnComment":"章节标题","componentType":"input"},{"columnName":"summary","columnComment":"学习目标","componentType":"textarea"},{"columnName":"category_id","columnComment":"章节类型","componentType":"cascader"},{"columnName":"attachment","columnComment":"学习文件","componentType":"upload"},{"columnName":"video_upload","columnComment":"视频文件","componentType":"video"}],"formFields":[{"columnName":"title","columnComment":"章节标题","componentType":"input","span":12},{"columnName":"summary","columnComment":"学习目标","componentType":"textarea","span":24},{"columnName":"category_id","columnComment":"章节类型","componentType":"cascader","optionType":"remote","span":12},{"columnName":"attachment","columnComment":"学习文件","componentType":"upload","span":24},{"columnName":"video_upload","columnComment":"视频文件","componentType":"video","span":24},{"columnName":"audio_upload","columnComment":"音频文件","componentType":"audio","span":24},{"columnName":"sort_num","columnComment":"排序号","componentType":"input-number","span":12},{"columnName":"code","columnComment":"章节编码","componentType":"input","span":12},{"columnName":"is_free","columnComment":"是否免费","componentType":"switch","span":12},{"columnName":"preview_duration","columnComment":"试看时长","componentType":"input-number","span":12},{"columnName":"external_link","columnComment":"外部链接","componentType":"input","span":12},{"columnName":"reference","columnComment":"参考资料","componentType":"upload","span":24},{"columnName":"publish_state","columnComment":"发布状态","componentType":"select","optionType":"remote","span":12},{"columnName":"detail_content","columnComment":"章节内容","componentType":"editor","span":24},{"columnName":"zjsj","columnComment":"章节时长","componentType":"input-number","span":12},{"columnName":"chapter_level","columnComment":"章节层级","componentType":"select","optionType":"text","options":"1:一级,2:二级","span":12}],"queryFields":[]}]}]
const leftRight = {"enabled":false,"leftFormFields":[],"rightFormFields":[]}
const singleSubMode = false
const singleSub = navSubModels.length === 1 ? navSubModels[0] : null
const selectedLeftId = ref(null)
const expandedGroups = reactive({})
const subState = reactive({})
const subSelection = reactive({})
const leftRows = ref([])
const leftLoading = ref(false)
const leftTotal = ref(0)
const leftPage = ref(1)
const leftPageSize = 8
const rightRows = ref([])
const rightLoading = ref(false)
const rightTotal = ref(0)
const rightPage = ref(1)
const rightPageSize = 10
const leftDetailForm = ref({})
const leftDetailSaving = ref(false)
const singleDetailForm = ref({})
const singleDetailSaving = ref(false)
const formOpen = ref(false)
const formTitle = ref('')
const formMode = ref('add')
const formId = ref(null)
const formTableName = ref('')
const formExtra = ref({})
const advancedVisible = ref(false)
const advancedSub = ref(null)
const detailVisible = ref(false)
const detailTitle = ref('查看详情')
const detailForm = ref({})
const detailFields = ref([])

const headerTitle = computed(() => {
  const first = (infoFields || [])[0]
  if (first) {
    const v = displayFieldValue(first, mainRecord.value)
    if (v !== null && v !== undefined && v !== '' && v !== '—') return v
  }
  return workbenchName || mainModuleName
})
const headerInfoFields = computed(() => (infoFields || []).slice(1, 6))

const fieldOptions = reactive({})
const activeSub = computed(() => findSubByNode(activeNode.value))
const activeSubState = computed(() => {
  const sub = activeSub.value
  if (!sub?.tableName) return { rows: [], total: 0, page: 1, pageSize: 10, loading: false, saving: false, form: {}, query: {} }
  if (!subState[sub.tableName]) {
    subState[sub.tableName] = {
      rows: [], total: 0, page: 1, pageSize: 10, loading: false, saving: false,
      form: {}, query: {}
    }
    subSelection[sub.tableName] = []
  }
  return subState[sub.tableName]
})

function emptyPerm() {
  return { loaded: false, canView: 0, canAdd: 0, canEdit: 0, canDelete: 0, canImport: 0, canExport: 0 }
}

function hasPerm(tableName, key) {
  if (!tableName) return false
  const p = modelPerms[tableName]
  return !!(p && p.loaded && Number(p[key]) === 1)
}

function isFormReadOnly(tableName) {
  if (!tableName) return true
  return (formModes[tableName] || 'view') !== 'edit'
}

function startEditForm(tableName) {
  if (!hasPerm(tableName, 'canEdit')) {
    ElMessage.warning('没有修改权限')
    return
  }
  formModes[tableName] = 'edit'
}

async function cancelEditForm(tableName, sub) {
  formModes[tableName] = 'view'
  if (sub) await loadSubForm(sub)
}

async function cancelEditMainForm() {
  formModes[mainTableName] = 'view'
  await loadMainRecord()
}

async function cancelEditLeftDetail() {
  if (leftRight.leftTableName) formModes[leftRight.leftTableName] = 'view'
  await loadLeftDetail()
}

async function cancelEditSingleDetail() {
  if (singleSub?.tableName) formModes[singleSub.tableName] = 'view'
  await loadSingleDetail()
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

async function loadAllModelPermissions() {
  const tasks = [loadPermForModel(mainModelId, mainTableName)]
  for (const sub of navSubModels || []) {
    if (sub?.id && sub?.tableName) tasks.push(loadPermForModel(sub.id, sub.tableName))
  }
  if (leftRight.enabled) {
    if (leftRight.leftModelId && leftRight.leftTableName) {
      tasks.push(loadPermForModel(leftRight.leftModelId, leftRight.leftTableName))
    }
    if (leftRight.rightModelId && leftRight.rightTableName) {
      tasks.push(loadPermForModel(leftRight.rightModelId, leftRight.rightTableName))
    }
  }
  await Promise.all(tasks)
}

// 一对一表单项内部 isReadOnly（对齐 pc-form 只读展示）
const isReadOnly = computed(() => {
  const sub = activeSub.value
  if (sub?.oneToOne && sub.tableName) return isFormReadOnly(sub.tableName)
  if (activeNode.value === 'main') return isFormReadOnly(mainTableName)
  return true
})

function optionKey(tableName, columnName) {
  return String(tableName || '') + '.' + String(columnName || '')
}

function isSelectField(f) {
  return f && SELECT_TYPES.includes(f.componentType)
}

function parseTextOptions(raw) {
  if (raw == null) return []
  const text = String(raw).trim()
  if (!text || text === '[]') return []
  try {
    const parsed = JSON.parse(text)
    if (Array.isArray(parsed)) {
      return parsed.map(item => {
        if (item == null || typeof item !== 'object') {
          const s = String(item)
          return { id: s, label: s, name: s }
        }
        const id = item.id ?? item.value ?? ''
        const label = item.label || item.name || String(id)
        const node = { id, label, name: item.name || label }
        if (Array.isArray(item.children) && item.children.length) {
          node.children = parseTextOptions(JSON.stringify(item.children))
        }
        return node
      })
    }
  } catch (e) { /* ignore */ }
  return text.split(',').map(item => {
    const parts = item.split(':')
    const id = (parts[0] || '').trim()
    const label = (parts.length > 1 ? parts.slice(1).join(':') : parts[0] || '').trim()
    return { id, label, name: label }
  }).filter(o => o.id !== '' || o.label !== '')
}

async function loadOneFieldOptions(tableName, field) {
  if (!isSelectField(field)) return
  const key = optionKey(tableName, field.columnName)
  const optionType = String(field.optionType || '').trim().toLowerCase()
  if (optionType === 'text') {
    fieldOptions[key] = parseTextOptions(field.options)
    return
  }
  try {
    const data = await metadataStore.getCategoryTree(tableName + '_' + field.columnName, appId.value)
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes(field.componentType)) {
      fieldOptions[key] = (data && data.length > 0 && data[0].children) ? data[0].children : (data || [])
    } else {
      fieldOptions[key] = data || []
    }
  } catch (e) {
    console.error(e)
    fieldOptions[key] = []
  }
}

async function loadAllFieldOptions() {
  const tasks = []
  for (const f of infoFields || []) tasks.push(loadOneFieldOptions(mainTableName, f))
  for (const f of mainFormFields || []) tasks.push(loadOneFieldOptions(mainTableName, f))
  for (const sub of navSubModels || []) {
    for (const f of [...(sub.columns || []), ...(sub.formFields || []), ...(sub.queryFields || [])]) {
      tasks.push(loadOneFieldOptions(sub.tableName, f))
    }
  }
  if (leftRight.enabled) {
    for (const f of [...(leftRight.leftColumns || []), ...(leftRight.leftFormFields || [])]) {
      tasks.push(loadOneFieldOptions(leftRight.leftTableName, f))
    }
    for (const f of [...(leftRight.rightColumns || []), ...(leftRight.rightFormFields || [])]) {
      tasks.push(loadOneFieldOptions(leftRight.rightTableName, f))
    }
  }
  await Promise.all(tasks)
  await loadOneToOneFormOptions()
}

async function loadOneToOneFormOptions() {
  metadataStore.getCategoryTree('lc_zj_category_id', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes('cascader')) {
      lc_zj_category_idOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || [])
    } else {
      lc_zj_category_idOptions.value = data || []
    }
  })
  metadataStore.getCategoryTree('lc_zj_publish_state', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes('select')) {
      lc_zj_publish_stateOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || [])
    } else {
      lc_zj_publish_stateOptions.value = data || []
    }
  })
  lc_zj_chapter_levelOptions.value = [{"id":"1","label":"一级","name":"一级"},{"id":"2","label":"二级","name":"二级"}];
}

function normalizeLoadedForm(sub, row) {
  const form = { ...(row || {}) }
  for (const f of (sub.formFields || [])) {
    if (!UPLOAD_TYPES.includes(f.componentType)) continue
    const v = form[f.columnName]
    if (typeof v === 'string' && v) {
      try { form[f.columnName] = JSON.parse(v) } catch (e) { form[f.columnName] = [] }
    } else if (!v) {
      form[f.columnName] = []
    }
  }
  return form
}

function normalizeSubmitForm(sub, row) {
  const form = { ...(row || {}) }
  for (const f of (sub.formFields || [])) {
    if (!UPLOAD_TYPES.includes(f.componentType)) continue
    if (Array.isArray(form[f.columnName])) {
      form[f.columnName] = JSON.stringify(form[f.columnName])
    }
  }
  return form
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
      if (String(node.id || node.value) === String(val)) return node.name || node.label
      if (node.children && node.children.length > 0) stack.push(...node.children)
    }
    return val
  }
  if (Array.isArray(valArr)) return valArr.map(v => getValueLabel(v)).join(', ')
  return getValueLabel(valArr)
}

function displayFieldValue(field, record, tableName = mainTableName) {
  if (!field || !record) return '—'
  const raw = record[field.columnName]
  if (raw === null || raw === undefined || raw === '') return '—'
  if (isSelectField(field)) {
    const label = getLabel(fieldOptions[optionKey(tableName, field.columnName)] || [], raw)
    return label == null || label === '' ? formatValue(raw) : label
  }
  return formatValue(raw)
}

function displayCell(field, row, tableName) {
  return displayFieldValue(field, row, tableName || activeSub.value?.tableName || mainTableName)
}

const leftCardColumns = computed(() => {
  if (leftRight.enabled) return leftRight.leftColumns || []
  return singleSub?.columns || []
})

;(navSubModels || []).forEach(sub => {
  subState[sub.tableName] = {
    rows: [], total: 0, page: 1, pageSize: 10, loading: false, saving: false,
    form: {}, query: {}
  }
  subSelection[sub.tableName] = []
})

const navGroups = computed(() => {
  return (categoryMeta || []).map(g => ({
    key: g.key,
    label: g.label,
    tabs: (g.tabs || []).map(t => ({
      key: String(t.tableName || t.key || ''),
      tableName: t.tableName,
      label: t.label || t.moduleName
    })).filter(t => t.key)
  })).filter(g => g.tabs.length)
})

const flatTabs = computed(() => {
  if (navGroups.value.length) {
    const list = []
    for (const g of navGroups.value) list.push(...g.tabs)
    return list
  }
  return (navSubModels || []).map(s => ({
    key: String(s.tableName || s.key),
    tableName: s.tableName,
    label: s.moduleName || s.label
  }))
})

const validNodeKeys = computed(() => {
  const keys = new Set()
  if (!hasTopHeader) keys.add('main')
  for (const t of flatTabs.value) {
    keys.add(t.key)
    if (t.tableName) keys.add(String(t.tableName))
  }
  for (const s of navSubModels || []) {
    if (s.tableName) keys.add(String(s.tableName))
    if (s.key) keys.add(String(s.key))
  }
  if (leftRight.enabled) keys.add('lr_panel')
  if (singleSubMode) keys.add('single_sub')
  return keys
})

function quickQueryFields(sub) {
  return (sub.queryFields || []).slice(0, 4)
}

function findSubByNode(key) {
  const k = String(key || '')
  return (navSubModels || []).find(s =>
    String(s.tableName) === k || String(s.key || '') === k || String(s.moduleName || '') === k || String(s.id || '') === k
  ) || null
}

function isNavTabActive(tab) {
  const k = String(activeNode.value || '')
  if (!k || !tab) return false
  return k === String(tab.key || '') || k === String(tab.tableName || '')
}

function isSubActive(sub) {
  const k = String(activeNode.value || '')
  if (!k || !sub) return false
  return k === String(sub.tableName || '') || k === String(sub.key || '') || k === String(sub.moduleName || '') || k === String(sub.id || '')
}

function selectNavNode(key) {
  const next = resolveNodeKey(key)
  activeNode.value = next
  for (const g of categoryMeta || []) {
    const hit = (g.tabs || []).some(t => {
      const tk = String(t.tableName || t.key || '')
      return tk === String(next) || String(t.key || '') === String(next) || String(t.moduleName || '') === String(next)
    })
    if (hit) expandedGroups[g.key] = true
  }
  refreshActivePanel()
}

function resolveNodeKey(raw) {
  if (!raw && raw !== 0) return defaultNodeKey()
  const key = String(raw)
  if (validNodeKeys.value.has(key)) {
    const sub = findSubByNode(key)
    return sub ? String(sub.tableName || sub.key) : key
  }
  const byName = findSubByNode(key)
  if (byName) return String(byName.tableName || byName.key)
  if (leftRight.enabled && (key === leftRight.leftTableName || key === leftRight.leftModuleName)) return 'lr_panel'
  if (singleSubMode && singleSub && (key === singleSub.tableName || key === singleSub.moduleName)) return 'single_sub'
  return defaultNodeKey()
}

function defaultNodeKey() {
  if (!hasTopHeader) return 'main'
  if (singleSubMode) return 'single_sub'
  if (flatTabs.value.length) return flatTabs.value[0].key
  if (leftRight.enabled) return 'lr_panel'
  return 'main'
}

function applyRouteNode() {
  const raw = queryNode.value
  if (!raw) {
    activeNode.value = defaultNodeKey()
    refreshActivePanel()
    return
  }
  selectNavNode(raw)
}

function toggleGroup(key) {
  expandedGroups[key] = expandedGroups[key] === false
}

function formatValue(v) {
  if (v === null || v === undefined || v === '') return '—'
  if (typeof v === 'object') { try { return JSON.stringify(v) } catch (e) { return String(v) } }
  return v
}

function buildRelateQuery(linkMode, fkColumn, relateField, parentId, parentTable) {
  // 无父级或无有效关联条件时，返回不可能命中的条件，禁止查全表
  const empty = { id: -1 }
  if (!parentId) return empty
  if (linkMode === 'fk' && fkColumn) {
    return { [fkColumn]: parentId }
  }
  // relation：走中间表（bind 只写中间表，不能靠父行字段拼 id）
  if (linkMode === 'relation' && relateField && parentTable) {
    return {
      relateMainTable: parentTable,
      relateMainId: parentId,
      relateFieldName: relateField
    }
  }
  return empty
}

async function fetchList(tableName, params, page, pageSize) {
  const res = await request({
    url: '/lowCode/data/' + tableName + '/list',
    method: 'get',
    params: { ...(params || {}), pageNum: page, pageSize }
  })
  if (res.code !== 200) throw new Error(res.msg || '查询失败')
  return { rows: res.rows || [], total: res.total || 0 }
}

async function loadMainRecord() {
  if (!currentId.value) {
    mainRecord.value = {}
    mainForm.value = {}
    return
  }
  try {
    const res = await request({ url: '/lowCode/data/' + mainTableName + '/' + currentId.value, method: 'get' })
    if (res.code === 200 && res.data) {
      mainRecord.value = res.data
      mainForm.value = { ...res.data }
    }
  } catch (e) { console.error(e) }
}

async function saveMainForm() {
  if (!currentId.value) return
  if (!hasPerm(mainTableName, 'canEdit')) {
    ElMessage.warning('没有修改权限')
    return
  }
  mainSaving.value = true
  try {
    const payload = { ...mainForm.value, id: currentId.value }
    const res = await request({ url: '/lowCode/data/' + mainTableName, method: 'put', data: payload })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      formModes[mainTableName] = 'view'
      await loadMainRecord()
    }
  } catch (e) { console.error(e) }
  finally { mainSaving.value = false }
}

function cleanQuery(query) {
  const out = {}
  Object.keys(query || {}).forEach(k => {
    const v = query[k]
    if (v !== undefined && v !== null && v !== '') out[k] = v
  })
  return out
}

async function loadSubList(sub) {
  if (!sub?.tableName) return
  const state = subState[sub.tableName]
  if (!state) return
  if (!currentId.value) {
    state.rows = []
    state.total = 0
    return
  }
  state.loading = true
  try {
    const params = {
      ...buildRelateQuery(sub.linkMode, sub.fkColumnName, sub.relateFieldName, currentId.value, mainTableName),
      ...cleanQuery(state.query)
    }
    const data = await fetchList(sub.tableName, params, state.page, state.pageSize)
    state.rows = data.rows
    state.total = data.total
  } catch (e) {
    console.error(e)
    state.rows = []
    state.total = 0
  } finally { state.loading = false }
}

async function loadSubForm(sub) {
  if (!sub?.tableName) return
  const state = subState[sub.tableName]
  if (!state) return
  if (!currentId.value) {
    state.form = normalizeLoadedForm(sub, {})
    return
  }
  state.loading = true
  try {
    if (sub.linkMode === 'relation' && sub.relateFieldName) {
      const relRes = await request({
        url: '/lowCode/data/' + mainTableName + '/' + currentId.value + '/relations/' + sub.relateFieldName,
        method: 'get'
      })
      const relateId = (relRes.code === 200 && Array.isArray(relRes.data) && relRes.data[0])
        ? (relRes.data[0].relateId || relRes.data[0].relate_id)
        : null
      if (!relateId) {
        state.form = normalizeLoadedForm(sub, {})
        return
      }
      const res = await request({ url: '/lowCode/data/' + sub.tableName + '/' + relateId, method: 'get' })
      state.form = normalizeLoadedForm(sub, (res.code === 200 && res.data) ? res.data : {})
      return
    }
    const params = buildRelateQuery(sub.linkMode, sub.fkColumnName, sub.relateFieldName, currentId.value, mainTableName)
    const data = await fetchList(sub.tableName, params, 1, 1)
    state.form = normalizeLoadedForm(sub, data.rows[0] || {})
  } catch (e) {
    console.error(e)
    state.form = normalizeLoadedForm(sub, {})
  } finally { state.loading = false }
}

async function loadSubPanel(sub) {
  if (!sub?.tableName) return
  if (!subState[sub.tableName]) {
    subState[sub.tableName] = {
      rows: [], total: 0, page: 1, pageSize: 10, loading: false, saving: false,
      form: {}, query: {}
    }
    subSelection[sub.tableName] = []
  }
  formModes[sub.tableName] = 'view'
  if (sub.oneToOne) await loadSubForm(sub)
  else await loadSubList(sub)
}

async function saveSubForm(sub) {
  if (!sub?.tableName) return
  if (!hasPerm(sub.tableName, 'canEdit')) {
    ElMessage.warning('没有修改权限')
    return
  }
  const state = subState[sub.tableName]
  if (!state) return
  state.saving = true
  try {
    const payload = normalizeSubmitForm(sub, state.form)
    const method = payload.id ? 'put' : 'post'
    if (!payload.id && sub.linkMode === 'fk' && sub.fkColumnName && currentId.value) {
      payload[sub.fkColumnName] = currentId.value
    }
    const res = await request({ url: '/lowCode/data/' + sub.tableName, method, data: payload })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      formModes[sub.tableName] = 'view'
      await loadSubForm(sub)
      await loadMainRecord()
    }
  } catch (e) { console.error(e) }
  finally { state.saving = false }
}

function runSubQuery(sub) {
  if (!sub) return
  const state = subState[sub.tableName]
  if (state) state.page = 1
  loadSubList(sub)
}

function resetSubQuery(sub) {
  if (!sub) return
  const state = subState[sub.tableName]
  if (state) {
    state.query = {}
    state.page = 1
  }
  loadSubList(sub)
}

function openAdvancedQuery(sub) {
  advancedSub.value = sub
  advancedVisible.value = true
}

function onSubSelectionChange(sub, rows) {
  subSelection[sub.tableName] = rows || []
}

function hasSingleSelection(sub) {
  return (subSelection[sub.tableName] || []).length === 1
}

function hasSelection(sub) {
  return (subSelection[sub.tableName] || []).length > 0
}

async function removeSelected(sub) {
  if (!sub?.tableName) return
  if (!hasPerm(sub.tableName, 'canDelete')) {
    ElMessage.warning('没有删除权限')
    return
  }
  const rows = subSelection[sub.tableName] || []
  if (!rows.length) {
    ElMessage.warning('请选择要删除的数据')
    return
  }
  const ids = rows.map(r => r.id).filter(Boolean)
  if (!ids.length) return
  try {
    await ElMessageBox.confirm('确认删除选中的 ' + ids.length + ' 条记录？', '提示', { type: 'warning' })
    const res = await request({ url: '/lowCode/data/' + sub.tableName + '/' + ids.join(','), method: 'delete' })
    if (res.code === 200) {
      ElMessage.success('删除成功')
      subSelection[sub.tableName] = []
      await loadSubList(sub)
    }
  } catch (e) {
    if (e !== 'cancel') console.error(e)
  }
}

function editSelected(sub) {
  const row = (subSelection[sub.tableName] || [])[0]
  if (!row) return
  openEditor('sub', row, sub, 'edit')
}

function viewSelected(sub) {
  const row = (subSelection[sub.tableName] || [])[0]
  if (!row) return
  openEditor('sub', row, sub, 'view')
}

function exportSubList(sub) {
  if (!sub?.tableName) return
  if (!hasPerm(sub.tableName, 'canExport')) {
    ElMessage.warning('没有导出权限')
    return
  }
  const state = subState[sub.tableName]
  const params = new URLSearchParams({
    ...buildRelateQuery(sub.linkMode, sub.fkColumnName, sub.relateFieldName, currentId.value, mainTableName),
    ...cleanQuery(state?.query)
  })
  window.open('/lowCode/data/' + sub.tableName + '/export?' + params.toString(), '_blank')
}

async function openDetailView(tableName, row) {
  if (!tableName || !row?.id) return
  const sub = (navSubModels || []).find(s => s.tableName === tableName)
  if (sub) {
    openEditor('sub', row, sub, 'view')
    return
  }
  if (leftRight.rightTableName === tableName) {
    openEditor('right', row, null, 'view')
    return
  }
  if (leftRight.leftTableName === tableName) {
    openEditor('left', row, null, 'view')
    return
  }
  if (!hasPerm(tableName, 'canView')) {
    ElMessage.warning('没有查看权限')
    return
  }
  detailTitle.value = '查看详情'
  detailFields.value = Object.keys(row).filter(k => k !== 'id').slice(0, 12).map(k => ({ columnName: k, columnComment: k, componentType: 'input' }))
  detailForm.value = { ...row }
  detailVisible.value = true
}

async function loadLeftList() {
  const tableName = leftRight.enabled ? leftRight.leftTableName : singleSub?.tableName
  const linkMode = leftRight.enabled ? leftRight.leftLinkMode : singleSub?.linkMode
  const fk = leftRight.enabled ? leftRight.leftFkColumnName : singleSub?.fkColumnName
  const relate = leftRight.enabled ? leftRight.leftRelateFieldName : singleSub?.relateFieldName
  if (!tableName) return
  if (!currentId.value) {
    leftRows.value = []
    leftTotal.value = 0
    return
  }
  leftLoading.value = true
  try {
    const params = buildRelateQuery(linkMode, fk, relate, currentId.value, mainTableName)
    const data = await fetchList(tableName, params, leftPage.value, leftPageSize)
    leftRows.value = data.rows
    leftTotal.value = data.total
    if (!selectedLeftId.value && data.rows.length) {
      onLeftRowClick(data.rows[0])
    }
  } catch (e) {
    console.error(e)
    leftRows.value = []
    leftTotal.value = 0
  } finally { leftLoading.value = false }
}

async function loadRightList() {
  if (!leftRight.rightTableName || !selectedLeftId.value) {
    rightRows.value = []
    rightTotal.value = 0
    return
  }
  rightLoading.value = true
  try {
    const params = buildRelateQuery(
      leftRight.rightLinkMode,
      leftRight.rightFkColumnName,
      leftRight.rightRelateFieldName,
      selectedLeftId.value,
      leftRight.leftTableName
    )
    const data = await fetchList(leftRight.rightTableName, params, rightPage.value, rightPageSize)
    rightRows.value = data.rows
    rightTotal.value = data.total
  } catch (e) {
    console.error(e)
    rightRows.value = []
    rightTotal.value = 0
  } finally { rightLoading.value = false }
}

async function loadLeftDetail() {
  if (!selectedLeftId.value || !leftRight.leftTableName) {
    leftDetailForm.value = {}
    return
  }
  try {
    const res = await request({ url: '/lowCode/data/' + leftRight.leftTableName + '/' + selectedLeftId.value, method: 'get' })
    leftDetailForm.value = (res.code === 200 && res.data) ? { ...res.data } : {}
  } catch (e) {
    console.error(e)
    leftDetailForm.value = {}
  }
}

async function loadSingleDetail() {
  if (!selectedLeftId.value || !singleSub?.tableName) {
    singleDetailForm.value = {}
    return
  }
  try {
    const res = await request({ url: '/lowCode/data/' + singleSub.tableName + '/' + selectedLeftId.value, method: 'get' })
    singleDetailForm.value = (res.code === 200 && res.data) ? { ...res.data } : {}
  } catch (e) {
    console.error(e)
    singleDetailForm.value = {}
  }
}

async function saveLeftDetail() {
  if (!leftDetailForm.value?.id) return
  if (!hasPerm(leftRight.leftTableName, 'canEdit')) {
    ElMessage.warning('没有修改权限')
    return
  }
  leftDetailSaving.value = true
  try {
    const payload = { ...leftDetailForm.value }
    const res = await request({ url: '/lowCode/data/' + leftRight.leftTableName, method: 'put', data: payload })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      formModes[leftRight.leftTableName] = 'view'
      await loadLeftList()
      await loadLeftDetail()
    }
  } catch (e) { console.error(e) }
  finally { leftDetailSaving.value = false }
}

async function saveSingleDetail() {
  if (!singleDetailForm.value?.id || !singleSub?.tableName) return
  if (!hasPerm(singleSub.tableName, 'canEdit')) {
    ElMessage.warning('没有修改权限')
    return
  }
  singleDetailSaving.value = true
  try {
    const payload = { ...singleDetailForm.value }
    const res = await request({ url: '/lowCode/data/' + singleSub.tableName, method: 'put', data: payload })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      formModes[singleSub.tableName] = 'view'
      await loadLeftList()
      await loadSingleDetail()
    }
  } catch (e) { console.error(e) }
  finally { singleDetailSaving.value = false }
}

function onLeftRowClick(row) {
  selectedLeftId.value = row?.id
  if (leftRight.enabled && leftRight.leftTableName) formModes[leftRight.leftTableName] = 'view'
  if (singleSub?.tableName) formModes[singleSub.tableName] = 'view'
  if (leftRight.enabled) {
    selectNavNode('lr_panel')
    rightPage.value = 1
    if (leftRight.rightTableName) loadRightList()
    else loadLeftDetail()
  } else if (singleSubMode) {
    selectNavNode('single_sub')
    loadSingleDetail()
  }
}

function leftCardValue(row, index) {
  const cols = leftCardColumns.value || []
  const col = cols[index]
  if (!col || !row) return ''
  const v = row[col.columnName]
  return v == null ? '' : String(v)
}

function leftCardTagClass(row) {
  const v = leftCardValue(row, 1)
  if (/高|urgent|high/i.test(v)) return 'tag-high'
  if (/中|important|medium/i.test(v)) return 'tag-mid'
  if (/低|normal|low/i.test(v)) return 'tag-low'
  return 'tag-default'
}

function leftCardProgress(row) {
  const v = leftCardValue(row, 2)
  if (!v) return ''
  if (/%$/.test(v)) return v
  if (/^\d+(\.\d+)?$/.test(v)) return v + '%'
  return v
}

async function removeLeftRow(row) {
  const id = row?.id
  if (!id) return
  const tableName = leftRight.enabled ? leftRight.leftTableName : singleSub?.tableName
  await removeRow(tableName, id, async () => {
    if (String(selectedLeftId.value) === String(id)) {
      selectedLeftId.value = null
      rightRows.value = []
      leftDetailForm.value = {}
      singleDetailForm.value = {}
    }
    await loadLeftList()
  })
}

function openEditor(mode, row, sub, pageMode) {
  let tableName = ''
  let title = '编辑'
  const extra = { _panelMode: mode }
  if (mode === 'sub' && sub) {
    tableName = sub.tableName
    title = (row ? '修改' : '新增') + (sub.moduleName || '')
    extra._subTableName = sub.tableName
    if (!row && currentId.value) {
      if (sub.linkMode === 'fk' && sub.fkColumnName) {
        extra._fkColumn = sub.fkColumnName
        extra._fkValue = currentId.value
      } else if (sub.linkMode === 'relation' && sub.relateFieldName) {
        extra._relateMainTable = mainTableName
        extra._relateMainId = currentId.value
        extra._relateFieldName = sub.relateFieldName
      }
    }
  } else if (mode === 'left') {
    tableName = leftRight.leftTableName
    title = (row ? '修改' : '新增') + (leftRight.leftModuleName || '')
    if (!row && currentId.value) {
      if (leftRight.leftLinkMode === 'fk' && leftRight.leftFkColumnName) {
        extra._fkColumn = leftRight.leftFkColumnName
        extra._fkValue = currentId.value
      } else if (leftRight.leftLinkMode === 'relation' && leftRight.leftRelateFieldName) {
        extra._relateMainTable = mainTableName
        extra._relateMainId = currentId.value
        extra._relateFieldName = leftRight.leftRelateFieldName
      }
    }
  } else if (mode === 'right') {
    tableName = leftRight.rightTableName
    title = (row ? '修改' : '新增') + (leftRight.rightModuleName || '')
    if (!row && selectedLeftId.value) {
      if (leftRight.rightLinkMode === 'fk' && leftRight.rightFkColumnName) {
        extra._fkColumn = leftRight.rightFkColumnName
        extra._fkValue = selectedLeftId.value
      } else if (leftRight.rightLinkMode === 'relation' && leftRight.rightRelateFieldName) {
        extra._relateMainTable = leftRight.leftTableName
        extra._relateMainId = selectedLeftId.value
        extra._relateFieldName = leftRight.rightRelateFieldName
      }
    }
  }
  if (!tableName) {
    ElMessage.warning('未配置目标模块')
    return
  }
  if ((mode === 'sub' || mode === 'left') && !currentId.value) {
    ElMessage.warning('请先选择主数据')
    return
  }
  if (mode === 'right' && !selectedLeftId.value) {
    ElMessage.warning('请先选择左侧数据')
    return
  }
  const resolvedMode = pageMode || (row?.id ? 'edit' : 'add')
  if (resolvedMode === 'view') {
    if (!hasPerm(tableName, 'canView')) {
      ElMessage.warning('没有查看权限')
      return
    }
    title = '查看' + (title.replace(/^(修改|新增)/, '') || '')
  } else if (resolvedMode === 'edit') {
    if (!hasPerm(tableName, 'canEdit')) {
      ElMessage.warning('没有修改权限')
      return
    }
  } else if (!hasPerm(tableName, 'canAdd')) {
    ElMessage.warning('没有新增权限')
    return
  }
  formTableName.value = tableName
  formMode.value = resolvedMode
  formId.value = row?.id || null
  formTitle.value = title
  formExtra.value = extra
  formOpen.value = true
}

function getFormPath() {
  if (!formTableName.value) return ''
  const path = '/dynamic/' + formTableName.value + '/form'
  const aid = sessionStorage.getItem('App-Id')
  return aid ? ('/app/' + aid + path) : path
}

function handleFormSwitchMode(mode, id) {
  formMode.value = mode
  if (id) formId.value = id
}

async function reloadAfterForm(extra) {
  const ctx = extra || formExtra.value || {}
  if (ctx._panelMode === 'sub' && ctx._subTableName) {
    const sub = (navSubModels || []).find(s => s.tableName === ctx._subTableName)
    if (sub) await loadSubPanel(sub)
    if (singleSubMode) await loadLeftList()
  } else if (ctx._panelMode === 'left') {
    await loadLeftList()
  } else if (ctx._panelMode === 'right') {
    await loadRightList()
  }
}

async function handleFormSuccess(entryId) {
  const extra = formExtra.value || {}
  const tableName = formTableName.value
  const wasAdd = formMode.value === 'add'
  formOpen.value = false
  if (wasAdd && entryId) {
    // relation：写入父模块关联（子→孙 时父=子模块；主→子 时父=主模块）
    if (extra._relateMainTable && extra._relateMainId && extra._relateFieldName) {
      try {
        await request({
          url: '/lowCode/data/relations/bind',
          method: 'post',
          data: {
            mainTable: extra._relateMainTable,
            mainId: extra._relateMainId,
            fieldName: extra._relateFieldName,
            relateTable: tableName,
            relateIds: [entryId]
          }
        })
      } catch (e) {
        console.error('绑定关联失败:', e)
      }
    }
    // fk：回写子/孙表外键列
    if (extra._fkColumn && extra._fkValue) {
      try {
        await request({
          url: '/lowCode/data/' + tableName + '/' + entryId,
          method: 'put',
          data: { id: entryId, [extra._fkColumn]: extra._fkValue }
        })
      } catch (e) {
        console.error('回写外键失败:', e)
      }
    }
  }
  // 绑到主表时刷新主记录；绑到左侧子表时刷新右侧孙列表（走中间表查询）
  if (extra._relateMainTable && String(extra._relateMainTable) === String(mainTableName)) {
    await loadMainRecord()
  }
  await reloadAfterForm(extra)
}

async function handleFormDialogClose() {
  await reloadAfterForm(formExtra.value)
}

async function removeRow(tableName, id, reloadFn) {
  if (!tableName || !id) return
  if (!hasPerm(tableName, 'canDelete')) {
    ElMessage.warning('没有删除权限')
    return
  }
  try {
    await ElMessageBox.confirm('确认删除该记录？', '提示', { type: 'warning' })
    const res = await request({ url: '/lowCode/data/' + tableName + '/' + id, method: 'delete' })
    if (res.code === 200) {
      ElMessage.success('删除成功')
      if (typeof reloadFn === 'function') await reloadFn()
    }
  } catch (e) {
    if (e !== 'cancel') console.error(e)
  }
}

function refreshActivePanel() {
  const key = String(activeNode.value || '')
  if (!key || key === 'main') return
  if (key === 'lr_panel') {
    loadLeftList()
    if (selectedLeftId.value) {
      if (leftRight.rightTableName) loadRightList()
      else loadLeftDetail()
    }
    return
  }
  if (key === 'single_sub') {
    loadLeftList()
    if (selectedLeftId.value) loadSingleDetail()
    return
  }
  const sub = findSubByNode(key)
  if (sub) loadSubPanel(sub)
}

watch(currentId, async () => {
  selectedLeftId.value = null
  await loadMainRecord()
  if (leftRight.enabled || singleSubMode) await loadLeftList()
  refreshActivePanel()
})

onMounted(async () => {
  for (const g of categoryMeta || []) expandedGroups[g.key] = true
  await loadAllModelPermissions()
  await loadAllFieldOptions()
  await loadMainRecord()
  applyRouteNode()
  if (leftRight.enabled || singleSubMode) await loadLeftList()
  refreshActivePanel()
})
</script>
<style scoped lang="scss">
.wb-detail { display: flex; flex-direction: column; height: 100%; overflow: hidden; box-sizing: border-box; background: #f0f2f5; }
.wb-detail.wb-solo { background: #fff; }
.wb-detail.wb-solo .wb-body { padding: 0; }
.wb-detail.wb-solo .wb-content { box-shadow: none; border-radius: 0; }
.wb-header { flex-shrink: 0; margin: 12px 16px 8px; background: #fff; border-radius: 8px; overflow: hidden; }
.wb-header-bar { padding: 10px 16px; height: 90px; box-sizing: border-box;
  background: linear-gradient(135deg, #409eff 0%, #337ecc 100%); color: #fff;
  display: flex; flex-direction: column; justify-content: center; }
.wb-header-title-text { font-size: 16px; font-weight: 600; margin-bottom: 8px; line-height: 1.2;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.wb-header-fields { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 4px 16px; }
.wb-info-item { display: flex; align-items: center; font-size: 13px; min-width: 0; }
.wb-info-label { color: rgba(255,255,255,.85); white-space: nowrap; margin-right: 4px; }
.wb-info-value { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.wb-body { flex: 1; min-height: 0; display: flex; padding: 0 16px 16px; gap: 12px; }
.wb-left-nav { width: 300px; min-width: 300px; background: #fff; border-radius: 8px; padding: 12px 10px;
  overflow-y: auto; box-shadow: 0 2px 8px rgba(0,0,0,.06); display: flex; flex-direction: column; gap: 8px; }
.wb-nav-group { margin: 6px 4px; }
.wb-nav-group-title { display: flex; align-items: center; justify-content: space-between; height: 48px; padding: 0 14px;
  border-radius: 8px; background: #f0f5ff; border: 1px solid #d6e4ff; cursor: pointer; font-weight: 600; color: #606266;
  box-shadow: 0 2px 6px rgba(0,0,0,.06); margin: 4px 0; }
.wb-nav-group-title:hover, .wb-nav-group-title.expanded { background: #dbeafe; border-color: #409eff; }
.wb-nav-group-body { padding: 4px 0 4px 4px; }
.wb-nav-item { display: flex; align-items: center; height: 44px; padding: 0 14px; margin: 4px 6px; border-radius: 8px;
  cursor: pointer; color: #606266; border: 1px solid #ebeef5; background: #fff;
  box-shadow: 0 2px 6px rgba(0,0,0,.04); transition: all .2s; }
.wb-nav-item:hover { background: #eef4ff; border-color: #409eff; }
.wb-nav-item.active { background: #dbeafe; border-color: #409eff; font-weight: 600; box-shadow: 0 0 0 2px rgba(64,158,255,.25); }
.wb-left-list-panel { margin-top: 8px; border-top: 1px solid #ebeef5; padding-top: 12px; flex: 1; min-height: 0; display: flex; flex-direction: column; }
.wb-left-list-head { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-bottom: 12px; }
.wb-left-list-title { display: flex; align-items: center; gap: 6px; font-size: 15px; font-weight: 600; color: #303133; min-width: 0; }
.wb-left-list-title span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.wb-left-cards { display: flex; flex-direction: column; gap: 10px; min-height: 80px; }
.wb-left-card { background: #fff; border: 1px solid #ebeef5; border-radius: 4px; padding: 14px; cursor: pointer; transition: all .2s;
  margin: 0 2px; box-shadow: 0 1px 4px rgba(0,0,0,.04); }
.wb-left-card:hover { border-color: #c6e2ff; }
.wb-left-card.active { background: #e6f4ff; border-color: #409eff; }
.wb-left-card-top { display: flex; align-items: flex-start; justify-content: space-between; gap: 8px; margin-bottom: 8px; }
.wb-left-card-title { flex: 1; min-width: 0; font-size: 14px; font-weight: 600; color: #303133; line-height: 1.4;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.wb-left-card-ops { display: flex; align-items: center; gap: 8px; flex-shrink: 0; color: #c0c4cc; }
.wb-left-card-op { cursor: pointer; font-size: 14px; }
.wb-left-card-op:hover { color: #409eff; }
.wb-left-card-mid { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-bottom: 8px; }
.wb-left-card-tag { display: inline-block; padding: 0 6px; height: 20px; line-height: 20px; border-radius: 3px; font-size: 12px; }
.wb-left-card-tag.tag-high { background: #fef0f0; color: #f56c6c; }
.wb-left-card-tag.tag-mid { background: #fdf6ec; color: #e6a23c; }
.wb-left-card-tag.tag-low { background: #f0f9eb; color: #67c23a; }
.wb-left-card-tag.tag-default { background: #f4f4f5; color: #909399; }
.wb-left-card-progress { color: #409eff; font-size: 13px; font-weight: 500; }
.wb-left-card-meta { font-size: 12px; color: #909399; line-height: 1.6; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.wb-content { flex: 1; min-width: 0; background: #fff; border-radius: 8px; padding: 12px 16px; overflow: auto;
  box-shadow: 0 2px 8px rgba(0,0,0,.06); }
.wb-top-tabs { margin-bottom: 12px; }
.wb-tab-content { min-height: 200px; }
.wb-panel-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; font-weight: 600; color: #303133; }
.wb-panel-actions { display: flex; align-items: center; gap: 8px; }
.wb-list-toolbar { margin-bottom: 12px; padding: 12px; background: #fafafa; border: 1px solid #ebeef5; border-radius: 6px; }
.wb-query-row { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; margin-bottom: 10px; }
.wb-query-item { min-width: 0; }
.wb-btn-row { display: flex; flex-wrap: wrap; gap: 8px; }
.wb-advanced-body { display: flex; flex-direction: column; gap: 12px; padding: 4px 4px 16px; }
.wb-advanced-actions { display: flex; gap: 8px; margin-top: 8px; }
.wb-native-form { max-width: 100%; }
.wb-pager { margin-top: 12px; justify-content: flex-end; }
.wb-lr-right-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; font-weight: 600; }
.wb-lr-split { display: flex; gap: 12px; min-height: 360px; }
.wb-lr-split-left { width: 38%; min-width: 300px; border-right: 1px solid #ebeef5; padding-right: 12px; }
.wb-lr-split-right { flex: 1; min-width: 0; }
.form-dialog :deep(.el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
  display: none;
}
.form-dialog :deep(.el-dialog__body) {
  padding: 0 !important;
}
.form-dialog :deep(.app-container) {
  padding: 0 !important;
}
.form-dialog :deep(.el-card) {
  border: none;
}
/* 一对一表单样式对齐 pc-form（表格边框表单） */
.lc-table-form {
  border: 1px solid #e4e7ed;
  border-bottom: none;
  border-right: none;
  background: #fff;
}
.lc-table-form :deep(.el-row) { margin: 0 !important; }
.lc-table-form :deep(.el-row > .el-col) {
  padding: 0 !important;
  border-right: 1px solid #e4e7ed;
  border-bottom: 1px solid #e4e7ed;
}
.lc-table-form :deep(.el-form-item) {
  margin-bottom: 0;
  height: 100%;
  display: flex;
  align-items: stretch;
}
.lc-table-form :deep(.el-form-item__label) {
  background: #f5f7fa;
  border-right: 1px solid #e4e7ed;
  color: #606266;
  font-weight: 400;
  padding: 12px;
  line-height: 1.5;
  height: auto !important;
  min-height: 48px;
  white-space: normal;
  text-align: right;
  justify-content: flex-end;
  align-items: center;
  box-sizing: border-box;
}
.lc-table-form :deep(.el-form-item__content) {
  background: #fff;
  padding: 8px 12px;
  line-height: normal;
  align-items: center;
  min-height: 48px;
  box-sizing: border-box;
  flex: 1;
  min-width: 0;
}
.lc-table-form :deep(.el-input),
.lc-table-form :deep(.el-select),
.lc-table-form :deep(.el-cascader),
.lc-table-form :deep(.el-date-editor),
.lc-table-form :deep(.el-textarea) { width: 100%; }
.form-group-header {
  display: flex; align-items: center; gap: 8px; width: 100%;
  padding: 8px 12px; margin: 4px 0 12px; border-radius: 4px;
  background: linear-gradient(90deg, #ecf5ff 0%, #f5f7fa 100%);
}
.form-group-bar { width: 3px; height: 16px; background: #409eff; border-radius: 2px; }
.form-group-icon { color: #409eff; }
.form-group-title { font-weight: 600; color: #303133; }
.lc-table-form :deep(.form-group-col) { margin-bottom: 4px; }
.lc-table-form :deep(.is-vertical) { flex-direction: column; align-items: stretch; }
.lc-table-form :deep(.is-vertical .el-form-item__label) {
  justify-content: flex-start; text-align: left; border-right: none;
  border-bottom: 1px solid #e4e7ed; width: 100% !important; max-width: 100% !important;
}
.lc-table-form :deep(.is-vertical .el-form-item__content) {
  width: 100%; max-width: 100%; margin-left: 0 !important;
}
</style>
