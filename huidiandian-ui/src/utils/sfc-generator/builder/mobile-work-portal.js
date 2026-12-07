/**
 * 通用工作门户页面生成器（手机版）。
 *
 * 与电脑版 pc-work-portal.js 功能相同，形态按平台手机版规范（Vant 4 + 附录 H 基础样式表）：
 * - 业务阶段：顶部横向滚动页签（.lc-tabbar-scroll / .lc-tab）
 * - 关联模块：九宫格入口（.lc-grid）
 * - 主模块数据：列表卡片（一行一个）或两列网格（一行两个）；表格样式在手机端同样以列表呈现
 * - 查询：顶部搜索框 + 底部筛选抽屉（字段与电脑版一致，最多 2 个）
 * - 主模块按钮：按 mainButtons 配置显示 添加/修改/删除/导入/导出（触摸区 ≥44px）
 * - 分页：底部「加载更多」按钮（手机端不使用页码分页器）
 * - 表单：整页跳转 /dynamic/{主模块表}/form（电脑版为弹窗内嵌）
 */

const STATS_ICON_GRADIENTS = [
  'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
  'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)',
  'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)',
  'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)'
]

/** 附录 H《手机版原型基础样式表》（原文照抄，落到页面 <style scoped> 末尾） */
const MOBILE_BASE_STYLE = `/* ================= 手机版原型基础样式表 ================= */
.lc-page { min-height: 100vh; background: #f5f7fa; color: #1f2937; font-size: 14px;
  -webkit-text-size-adjust: 100%; -webkit-tap-highlight-color: transparent; overflow-x: hidden; }
.lc-page * { box-sizing: border-box; }
.lcm-main { padding: 10px 12px 16px; }
.lc-card { background: #fff; border-radius: 10px; margin-bottom: 10px; overflow: hidden;
  box-shadow: 0 1px 4px rgba(15,23,42,.05); padding: 10px 12px; }
.lc-title { display: flex; align-items: center; gap: 6px; margin: -10px -12px 10px; padding: 9px 12px;
  font-size: 14px; font-weight: 600; color: #1f2937;
  background: linear-gradient(90deg, #eef4ff 0%, #f8fbff 100%); }
.lc-muted { color: #8a94a6; font-size: 12px; }
.lc-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px 4px; padding: 10px 4px;
  background: #fff; border-radius: 10px; box-shadow: 0 1px 4px rgba(15,23,42,.05); margin-bottom: 10px; }
.lc-grid-item { display: flex; flex-direction: column; align-items: center; justify-content: center;
  gap: 4px; min-height: 44px; }
.lc-grid-icon { width: 38px; height: 38px; border-radius: 10px; display: flex; align-items: center;
  justify-content: center; }
.lc-grid-name { font-size: 11px; color: #4b5563; max-width: 100%; overflow: hidden;
  white-space: nowrap; text-overflow: ellipsis; }
.lc-tabbar-scroll { display: flex; gap: 6px; margin: 0 0 10px; overflow-x: auto; overflow-y: hidden;
  scrollbar-width: thin; -webkit-overflow-scrolling: touch; padding-bottom: 2px; }
.lc-tabbar-scroll::-webkit-scrollbar { height: 3px; }
.lc-tabbar-scroll::-webkit-scrollbar-thumb { background: #d7dfea; border-radius: 3px; }
.lc-tab { flex: 0 0 auto; padding: 6px 12px; font-size: 13px; color: #5b6b82; background: #fff;
  border-radius: 16px; white-space: nowrap; }
.lc-tab.is-active { background: linear-gradient(135deg, #3b82f6 0%, #6366f1 100%); color: #fff; font-weight: 600; }
.lc-list { background: #fff; border-radius: 10px; overflow: hidden; margin-bottom: 10px;
  box-shadow: 0 1px 4px rgba(15,23,42,.05); }
.lc-list-item { display: flex; align-items: center; gap: 8px; padding: 12px; min-height: 44px;
  border-bottom: 1px solid #f2f3f5; }
.lc-list-item:last-child { border-bottom: 0; }
.lc-list-main { flex: 1 1 auto; min-width: 0; }
.lc-list-title { font-size: 14px; font-weight: 600; color: #1f2937; overflow: hidden;
  text-overflow: ellipsis; white-space: nowrap; }
.lc-list-sub { margin-top: 4px; font-size: 12px; color: #7c8a9e; overflow: hidden;
  text-overflow: ellipsis; white-space: nowrap; }
.lc-list-arrow { color: #c0c8d4; flex: 0 0 auto; }
.lc-thumb { width: 64px; height: 48px; border-radius: 8px; overflow: hidden; flex: 0 0 auto;
  background: #eef2f7; }
.lc-thumb img { width: 100%; height: 100%; object-fit: cover; display: block; }
.lc-page img { max-width: 100%; }
.lc-fields { display: flex; flex-direction: column; }
.lc-field-row { display: flex; gap: 10px; padding: 9px 0; border-bottom: 1px solid #f2f3f5; font-size: 13px; }
.lc-field-row:last-child { border-bottom: 0; }
.lc-field-row .k { flex: 0 0 88px; color: #7c8a9e; }
.lc-field-row .v { flex: 1 1 auto; min-width: 0; color: #1f2937; word-break: break-all; }
.lc-field-row .v.bold { font-weight: 600; }
.lc-field-row.is-readonly .v { color: #7a8699; }
.lc-required::after { content: '*'; color: #ee0a24; margin-left: 3px; }
.lc-tag { display: inline-block; padding: 1px 8px; border-radius: 999px; font-size: 11px;
  line-height: 18px; background: #f0f4fa; color: #4b5563; }
.lc-tag.is-ok { background: #eaf7ee; color: #07c160; }
.lc-tag.is-warn { background: #fff7e6; color: #ff976a; }
.lc-tag.is-danger { background: #fff1f0; color: #ee0a24; }
.lc-action-bar { position: sticky; bottom: 0; z-index: 5; display: flex; gap: 8px; margin-top: 10px;
  padding: 8px 12px; background: #fff; border-top: 1px solid #f0f2f5; border-radius: 10px; }
.lc-action-bar .van-button { flex: 1 1 0; }
.lc-chart { width: 100%; height: 240px; }
.lc-sheet { display: flex; flex-direction: column; height: 100%; }
.lc-sheet-head { flex: 0 0 auto; display: flex; align-items: center; justify-content: space-between;
  padding: 14px 12px 10px; font-size: 15px; font-weight: 600; color: #1f2937; }
.lc-sheet-body { flex: 1 1 auto; min-height: 0; overflow-y: auto; padding: 0 12px 12px; }
.lc-empty { padding: 32px 0; text-align: center; color: #98a2b3; font-size: 13px; }
.lc-page :deep(.van-cell) { font-size: 14px; }
.lc-page :deep(.van-field__label) { width: 84px; color: #5b6b82; font-size: 13px; }
.lc-page :deep(.van-button) { border-radius: 8px; }
.lc-page :deep(.van-button--small) { height: 32px; }
.lc-page :deep(.van-button--normal) { height: 44px; }
.lc-page :deep(.van-popup--bottom) { border-top-left-radius: 16px; border-top-right-radius: 16px; }
.lc-page :deep(.van-cell-group--inset) { margin: 0; }
.lc-page ::-webkit-scrollbar { width: 4px; height: 4px; }
.lc-page ::-webkit-scrollbar-thumb { background: #d7dfea; border-radius: 2px; }
/* ================= 手机版原型基础样式表 END ================= */`

const SELECT_QUERY_TYPES = ['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple', 'dept']

/** 下划线列名转 PascalCase（用于 picker / 日期状态名） */
function pascal(name) {
  return String(name || '').replace(/(^|_)(\w)/g, (m, p1, p2) => p2.toUpperCase())
}

function isDateField(col) {
  const ct = col?.componentType || ''
  return ct === 'date-picker' || ct === 'date' || ct === 'datetime' || ct.includes('date')
}

function isSelectField(col) {
  return SELECT_QUERY_TYPES.includes(col?.componentType || '')
}

function isPickerField(col) {
  return isSelectField(col) || col?.componentType === 'cascader' || col?.componentType === 'tree-select'
}

/** 主模块按钮：配置项 key → 展示信息 */
const MAIN_BUTTONS = [
  { key: 'add', label: '添加', icon: 'plus', type: 'primary' },
  { key: 'edit', label: '修改', icon: 'edit', type: 'success' },
  { key: 'delete', label: '删除', icon: 'delete-o', type: 'danger' },
  { key: 'import', label: '导入', icon: 'down', type: 'primary' },
  { key: 'export', label: '导出', icon: 'upgrade', type: 'warning' }
]

function genTemplate(portalConfig) {
  const mainModelName = portalConfig.mainModelName || ''
  return `<template>
  <div class="lc-page lc-work-portal">
    <!-- 业务阶段页签 -->
    <div class="lc-tabbar-scroll" v-if="(portalConfig.bizStages || []).length">
      <div
        v-for="s in (portalConfig.bizStages || [])"
        :key="s.id"
        :class="['lc-tab', { 'is-active': String(activeStage) === String(s.id) }]"
        @click="switchStage(s.id)"
      >{{ s.stageName }}</div>
    </div>

    <div
      v-for="s in (portalConfig.bizStages || [])"
      :key="'biz-' + s.id"
      v-show="String(activeStage) === String(s.id)"
    >
      <!-- 关联模块 -->
      <div v-if="(s.otherModels || []).length" class="lc-grid">
        <div
          v-for="(m, idx) in (s.otherModels || [])"
          :key="m.id"
          class="lc-grid-item"
          @click="openModuleListPage(m)"
        >
          <div class="lc-grid-icon" :style="{ background: statsGradients[idx % statsGradients.length] }">
            <van-icon name="apps-o" color="#fff" size="18" />
          </div>
          <div class="lc-grid-name">{{ m.moduleName }}</div>
        </div>
      </div>

      <!-- 主模块数据 -->
      <div class="lc-card">
        <div class="lc-title">
          <van-icon name="orders-o" color="#3b82f6" />
          <span>${mainModelName}列表</span>
        </div>

        <!-- 查询：关键字搜索 + 筛选抽屉 -->
        <div v-if="s.showMainQuery === '1' && visibleQueryFields.length" class="wp-search-row">
          <van-search
            v-if="keywordFieldName"
            v-model="cardQuery[s.id][keywordFieldName]"
            :placeholder="keywordPlaceholder"
            shape="round"
            @search="searchBizCards(s)"
            @clear="searchBizCards(s)"
          />
          <van-button
            size="small"
            icon="filter-o"
            class="wp-filter-btn"
            @click="openFilterSheet(s)"
          >筛选</van-button>
        </div>

        <!-- 主模块按钮：按配置显示 -->
        <div v-if="hasMainButtons(s)" class="wp-btn-row">
          <template v-for="btn in mainButtonList(s)" :key="btn.key">
            <van-button
              v-if="btn.key === 'export'"
              size="small"
              plain
              type="warning"
              icon="upgrade"
              @click="openExportSheet(s)"
            >导出</van-button>
            <van-button
              v-else
              size="small"
              plain
              :type="btn.type"
              :icon="btn.icon"
              :disabled="btn.needSelect && !selectedIdOf(s)"
              @click="handleMainButton(s, btn.key)"
            >{{ btn.label }}</van-button>
          </template>
        </div>

        <!-- 一行两个：两列网格；一行一个 / 表格：列表 -->
        <div v-if="s.mainListStyle !== 'table' && s.mainCardColumns === '2'" class="wp-card-grid">
          <div
            v-for="row in cardData[s.id] || []"
            :key="row.id"
            :class="['wp-card-item', { 'is-selected': isMainRowSelected(s, row) }]"
            @click="selectMainRow(s, row)"
          >
            <div class="wp-card-item-title">{{ getCardTitle(row) }}</div>
            <div class="lc-list-sub">{{ formatFirstSelect(row) }}</div>
          </div>
        </div>

        <div v-else class="lc-list">
          <div
            v-for="row in cardData[s.id] || []"
            :key="row.id"
            :class="['lc-list-item', { 'is-selected': isMainRowSelected(s, row) }]"
            @click="selectMainRow(s, row)"
          >
            <div class="lc-list-main">
              <div class="lc-list-title">{{ getCardTitle(row) }}</div>
              <div class="lc-list-sub">{{ formatFirstSelect(row) }}</div>
              <div v-if="(s.subModels || []).length" class="wp-sub-tags">
                <span v-for="sm in s.subModels" :key="sm.id" class="lc-tag">
                  {{ sm.moduleName }} {{ getSubCount(row, sm) }}
                </span>
              </div>
              <van-progress
                v-if="(s.subModels || []).length"
                :percentage="calcProgress(row, s)"
                :show-pivot="false"
                stroke-width="6"
                style="margin-top:6px"
              />
            </div>
            <van-icon name="arrow" class="lc-list-arrow" />
          </div>
          <div v-if="!(cardData[s.id] || []).length && !cardLoading[s.id]" class="lc-empty">暂无数据</div>
        </div>

        <!-- 子模块 / 工作台入口（选中该行后出现） -->
        <div v-if="selectedRowOf(s) && ((s.subModels || []).length || (s.workbenches || []).length)" class="lc-action-bar">
          <van-button
            v-for="wb in (s.workbenches || [])"
            :key="wb.pageId"
            size="small"
            type="primary"
            icon="apps-o"
            @click="openWorkbench(s, selectedRowOf(s), wb)"
          >{{ wb.name }}</van-button>
          <van-button
            v-for="sm in (s.subModels || [])"
            :key="sm.id"
            size="small"
            plain
            type="primary"
            @click="openSubModule(s, sm, selectedRowOf(s))"
          >{{ sm.moduleName }}</van-button>
        </div>

        <!-- 加载更多 -->
        <div v-if="s.showMainPagination === '1'" class="wp-more">
          <van-button
            v-if="hasMoreOf(s)"
            size="small"
            plain
            type="primary"
            :loading="!!cardLoading[s.id]"
            @click="loadMore(s)"
          >加载更多</van-button>
          <div v-else-if="(cardData[s.id] || []).length" class="lc-muted">已加载全部</div>
        </div>
      </div>
    </div>

    <!-- 筛选抽屉 -->
    <van-popup v-model:show="filterSheetOpen" position="bottom" round :style="{ maxHeight: '80%' }">
      <div class="lc-sheet">
        <div class="lc-sheet-head">
          <span>筛选条件</span>
          <van-icon name="cross" @click="filterSheetOpen = false" />
        </div>
        <div class="lc-sheet-body">
          <van-cell-group inset>
${genFilterFieldsHtml(portalConfig)}
          </van-cell-group>
        </div>
        <div class="lc-action-bar">
          <van-button size="small" @click="resetBizQuery(activeStageObj())">重置</van-button>
          <van-button size="small" type="primary" @click="confirmFilter(activeStageObj())">查询</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 导出方式 -->
    <van-action-sheet
      v-model:show="exportSheetOpen"
      :actions="exportActions"
      cancel-text="取消"
      close-on-click-action
      @select="onExportSelect"
    />

    <!-- 导入：下载模板 + 选择文件 -->
    <van-popup v-model:show="importSheetOpen" position="bottom" round>
      <div class="lc-sheet">
        <div class="lc-sheet-head">
          <span>数据导入</span>
          <van-icon name="cross" @click="importSheetOpen = false" />
        </div>
        <div class="lc-sheet-body">
          <div class="wp-import-tip lc-muted">先下载模板，按模板整理数据后上传 .xlsx / .xls / .csv 文件。</div>
          <van-button size="small" plain type="primary" icon="down" block @click="downloadMainTemplate">下载模板</van-button>
          <van-uploader
            v-model="importFiles"
            :max-count="1"
            accept=".xlsx,.xls,.csv"
            :after-read="onImportFileRead"
            style="margin-top:10px"
          >
            <van-button size="small" icon="plus" plain block>选择文件</van-button>
          </van-uploader>
        </div>
        <div class="lc-action-bar">
          <van-button size="small" @click="importSheetOpen = false">取消</van-button>
          <van-button size="small" type="primary" :loading="importLoading" @click="handleMainImportSubmit">确认导入</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>`
}

/** 筛选抽屉内的字段控件：文本直接输入，日期 / 下拉用底部弹层承载 */
function genFilterFieldsHtml(portalConfig) {
  const fields = (portalConfig.queryFields || []).slice(0, 2)
  return fields.map((col) => {
    const cap = pascal(col.columnName)
    const label = col.columnComment || col.columnName
    if (isDateField(col)) {
      return `            <van-field
              :model-value="cardQuery[activeStage] ? cardQuery[activeStage].${col.columnName} : ''"
              readonly
              is-link
              label="${label}"
              placeholder="请选择${label}"
              @click="show${cap}Date = true"
            />
            <van-popup v-model:show="show${cap}Date" position="bottom" round>
              <van-date-picker
                v-model="dateVal${cap}"
                title="选择${label}"
                @confirm="(val) => { setQueryField('${col.columnName}', val.selectedValues.join('-')); show${cap}Date = false; }"
                @cancel="show${cap}Date = false"
              />
            </van-popup>`
    }
    if (isPickerField(col)) {
      return `            <van-field
              :model-value="pickerLabel('${col.columnName}')"
              readonly
              is-link
              label="${label}"
              placeholder="请选择${label}"
              @click="show${cap}Picker = true"
            />
            <van-popup v-model:show="show${cap}Picker" position="bottom" round>
              <van-picker
                :columns="pickerColumns['${col.columnName}'] || []"
                title="选择${label}"
                @confirm="(val) => { setQueryField('${col.columnName}', val.selectedValues[0]); show${cap}Picker = false; }"
                @cancel="show${cap}Picker = false"
              />
            </van-popup>`
    }
    return `            <van-field
              :model-value="cardQuery[activeStage] ? cardQuery[activeStage].${col.columnName} : ''"
              label="${label}"
              placeholder="请输入${label}"
              clearable
              @update:model-value="(val) => setQueryField('${col.columnName}', val)"
              @keyup.enter="confirmFilter(activeStageObj())"
            />`
  }).join('\n')
}

function genScript(portalConfig) {
  const stages = portalConfig.bizStages || []
  const initialStageId = stages.length ? stages[0].id : null
  const queryFields = (portalConfig.queryFields || []).slice(0, 2)
  const firstTextField = queryFields.find((f) => !isDateField(f) && !isPickerField(f))
  const keywordField = firstTextField || null
  const dateFields = queryFields.filter(isDateField)
  const pickerFields = queryFields.filter((f) => !isDateField(f) && isPickerField(f))
  return `<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import request from '@/utils/request'
import { useRouter } from 'vue-router'
import * as vant from 'vant'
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
const pickerColumns = reactive({})
const statsGradients = ${JSON.stringify(STATS_ICON_GRADIENTS)}

// 查询条件：与电脑版一致，最多 2 个
const visibleQueryFields = computed(() => (portalConfig.value.queryFields || []).slice(0, 2))
const keywordFieldName = ${JSON.stringify(keywordField?.columnName || '')}
const keywordPlaceholder = ${JSON.stringify(keywordField ? '搜索' + (keywordField.columnComment || keywordField.columnName) : '搜索')}

// 主模块数据选中行（按阶段记录，单选）
const selectedRowId = reactive({})

// 抽屉 / 弹层状态
const filterSheetOpen = ref(false)
const exportSheetOpen = ref(false)
const exportStageId = ref('')
const importSheetOpen = ref(false)
const importLoading = ref(false)
const importFiles = ref([])
const importFile = ref(null)
const importStageId = ref('')
const exportActions = [
  { name: '导出所选', value: 'selected' },
  { name: '导出全部', value: 'all' }
]
${dateFields.map((c) => `const show${pascal(c.columnName)}Date = ref(false)
const dateVal${pascal(c.columnName)} = ref([])`).join('\n')}
${pickerFields.map((c) => `const show${pascal(c.columnName)}Picker = ref(false)`).join('\n')}

/** 主模块按钮配置（与电脑版 mainButtons 取值一致） */
const MAIN_BUTTONS = ${JSON.stringify(MAIN_BUTTONS.map((b) => ({ key: b.key, label: b.label, icon: b.icon, type: b.type })))}

function resolveActiveStage() {
  return (portalConfig.value.bizStages || []).find(s => String(s.id) === String(activeStage.value))
}
function activeStageObj() {
  return resolveActiveStage()
}
function switchStage(id) {
  activeStage.value = id
}

/* ===== 主模块按钮 ===== */
function hasMainButton(stage, key) {
  const buttons = Array.isArray(stage?.mainButtons) ? stage.mainButtons : []
  return buttons.includes(key)
}
function hasMainButtons(stage) {
  return mainButtonList(stage).length > 0
}
function mainButtonList(stage) {
  return MAIN_BUTTONS.filter(b => hasMainButton(stage, b.key)).map(b => ({
    key: b.key,
    label: b.label,
    icon: b.icon,
    type: b.type,
    needSelect: b.key === 'edit' || b.key === 'delete'
  }))
}
function handleMainButton(stage, key) {
  if (key === 'add') {
    openMainForm(stage, 'add')
  } else if (key === 'edit') {
    openMainForm(stage, 'edit')
  } else if (key === 'delete') {
    handleMainDelete(stage)
  } else if (key === 'import') {
    openImportSheet(stage)
  }
}

/* ===== 选中行 ===== */
function selectedIdOf(stage) {
  return stage ? (selectedRowId[stage.id] || '') : ''
}
function selectedRowOf(stage) {
  if (!stage) return null
  const id = selectedRowId[stage.id]
  if (id === undefined || id === null || id === '') return null
  return (cardData[stage.id] || []).find(r => String(r.id) === String(id)) || null
}
function isMainRowSelected(stage, row) {
  if (!stage || !row || row.id === undefined || row.id === null) return false
  return String(selectedRowId[stage.id] || '') === String(row.id)
}
function selectMainRow(stage, row) {
  if (!stage) return
  const id = row && row.id !== undefined && row.id !== null ? row.id : ''
  selectedRowId[stage.id] = String(selectedRowId[stage.id] || '') === String(id) ? '' : id
}

/* ===== 查询状态与数据加载 ===== */
function ensurePagination(stage) {
  if (!cardPagination[stage.id]) {
    cardPagination[stage.id] = { pageNum: 1, pageSize: 10, total: 0, loaded: 0 }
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
// 页面渲染前先为每个业务阶段初始化查询状态（模板中直接读写 cardQuery[s.id]）
;(portalConfig.value.bizStages || []).forEach(s => ensureCardQuery(s))

function setQueryField(columnName, value) {
  const stage = resolveActiveStage()
  if (!stage) return
  ensureCardQuery(stage)
  cardQuery[stage.id][columnName] = value
}
function pickerLabel(columnName) {
  const stage = resolveActiveStage()
  const raw = stage && cardQuery[stage.id] ? cardQuery[stage.id][columnName] : ''
  if (raw === '' || raw === undefined || raw === null) return ''
  return getLabel(queryFieldOptions[columnName] || [], raw)
}
function hasMoreOf(stage) {
  if (!stage) return false
  const pg = cardPagination[stage.id]
  if (!pg) return false
  return pg.loaded < pg.total
}
function searchBizCards(stage) {
  const pg = stage ? cardPagination[stage.id] : null
  if (pg) pg.pageNum = 1
  loadBizCards(stage, false)
}
function resetBizQuery(stage) {
  if (!stage) return
  const q = ensureCardQuery(stage)
  for (const k of Object.keys(q)) q[k] = ''
  searchBizCards(stage)
}
function openFilterSheet(stage) {
  if (stage) ensureCardQuery(stage)
  filterSheetOpen.value = true
}
function confirmFilter(stage) {
  filterSheetOpen.value = false
  searchBizCards(stage)
}
function loadMore(stage) {
  const pg = stage ? cardPagination[stage.id] : null
  if (!pg) return
  pg.pageNum += 1
  loadBizCards(stage, true)
}
async function loadBizCards(stage, append) {
  if (!stage) return
  if (stage.showMainQuery === '1') ensureCardQuery(stage)
  cardLoading[stage.id] = true
  try {
    const pg = ensurePagination(stage)
    const params = stage.showMainPagination === '1' ? { pageNum: pg.pageNum, pageSize: pg.pageSize } : {}
    if (stage.showMainQuery === '1') {
      const q = cardQuery[stage.id] || {}
      Object.keys(q).forEach(k => {
        if (q[k] !== '' && q[k] !== undefined && q[k] !== null) params[k] = q[k]
      })
    }
    const res = await request({ url: '/api/lc/data-service/' + stage.serviceCode, method: 'get', params })
    const normalized = normalizePortalListResult(res)
    if (append) {
      cardData[stage.id] = (cardData[stage.id] || []).concat(normalized.rows)
    } else {
      cardData[stage.id] = normalized.rows
    }
    pg.loaded = (cardData[stage.id] || []).length
    pg.total = stage.showMainPagination === '1' ? normalized.total : pg.loaded
  } catch (e) {
    console.error('加载业务阶段数据失败', e)
    if (!append) cardData[stage.id] = []
  } finally {
    cardLoading[stage.id] = false
  }
}

function normalizePortalListResult(res) {
  if (!res) return { rows: [], total: 0 }
  let payload = res
  if (res.data != null && (Array.isArray(res.data) || Array.isArray(res.data.rows) || res.data.total != null)) {
    payload = res.data
  }
  let rows = []
  if (Array.isArray(payload)) rows = payload
  else if (Array.isArray(payload?.rows)) rows = payload.rows
  else if (Array.isArray(res.rows)) rows = res.rows
  rows = rows.filter(r => r != null)
  const total = Array.isArray(payload) ? rows.length : (Number(payload?.total ?? res.total) || rows.length || 0)
  return { rows, total }
}

/* ===== 展示辅助 ===== */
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
function getSubCount(row, sm) {
  if (!row || !sm) return 0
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
function parseTextOptions(text) {
  if (!text) return []
  try {
    const parsed = JSON.parse(text)
    if (Array.isArray(parsed)) {
      return parsed.map(item => {
        if (item == null) return null
        if (typeof item !== 'object') {
          const id = String(item)
          return { id, label: id, name: id, text: id }
        }
        const id = item.id ?? item.value ?? ''
        const label = item.label || item.name || String(id)
        return { id, label, name: item.name || label, text: label }
      }).filter(Boolean)
    }
  } catch (e) { /* ignore */ }
  return String(text).split(',').map(item => {
    const parts = item.split(':')
    const id = (parts[0] || '').trim()
    const label = (parts.length > 1 ? parts.slice(1).join(':') : parts[0] || '').trim()
    return { id, label, name: label, text: label }
  }).filter(o => o.id !== '' || o.label !== '')
}
function getLabel(options, value) {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value
  const hit = options.find(o => String(o.id ?? o.value) === String(value))
  return hit ? (hit.name || hit.label || value) : value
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

/* ===== 选项加载 ===== */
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
    firstSelectOptions.value = ['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes(ct)
      ? ((data && data.length > 0 && data[0].children) ? data[0].children : (data || []))
      : (data || [])
  } catch (e) {
    firstSelectOptions.value = []
  }
}
async function loadQueryFieldOptions() {
  const tableName = portalConfig.value.mainTableName
  for (const f of visibleQueryFields.value) {
    if (!f?.columnName) continue
    if (!isPickerField(f)) continue
    const optionType = String(f.optionType || '').trim().toLowerCase()
    if (optionType === 'text') {
      const opts = parseTextOptions(f.options || '')
      queryFieldOptions[f.columnName] = opts
      pickerColumns[f.columnName] = opts.map(o => ({ text: o.name || o.label, value: o.id }))
      continue
    }
    try {
      const data = await metadataStore.getCategoryTree(tableName + '_' + f.columnName, appId.value)
      const ct = f.componentType || ''
      const opts = ['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes(ct)
        ? ((data && data.length > 0 && data[0].children) ? data[0].children : (data || []))
        : (data || [])
      queryFieldOptions[f.columnName] = opts
      pickerColumns[f.columnName] = opts.map(o => ({ text: o.name || o.label, value: o.id }))
    } catch (e) {
      queryFieldOptions[f.columnName] = []
      pickerColumns[f.columnName] = []
    }
  }
}
function isPickerField(f) {
  return ${JSON.stringify(SELECT_QUERY_TYPES)}.includes(f?.componentType || '')
    || f?.componentType === 'cascader' || f?.componentType === 'tree-select'
}

/* ===== 添加 / 修改：跳转主模块表单页 ===== */
function openMainForm(stage, mode) {
  const isEdit = mode === 'edit'
  const id = isEdit ? selectedIdOf(stage) : ''
  if (isEdit && !id) {
    vant.showToast('请先选择一条数据')
    return
  }
  const path = '/dynamic/' + portalConfig.value.mainTableName + '/form'
  router.push(id ? { path, query: { id, mode: 'edit' } } : { path, query: { mode: 'add' } })
}
function handleMainDelete(stage) {
  const id = selectedIdOf(stage)
  if (!id) {
    vant.showToast('请先选择一条数据')
    return
  }
  vant.showConfirmDialog({ title: '提示', message: '是否确认删除选中的数据项？' })
    .then(() => request({ url: '/lowCode/data/' + portalConfig.value.mainTableName + '/' + id, method: 'delete' }))
    .then(() => {
      vant.showToast('删除成功')
      if (stage) selectedRowId[stage.id] = ''
      searchBizCards(stage)
    })
    .catch(() => {})
}

/* ===== 导入 / 导出 ===== */
function buildMainDataUrl(subPath, query) {
  const params = new URLSearchParams()
  Object.entries(query || {}).forEach(([key, val]) => {
    if (key === 'pageNum' || key === 'pageSize') return
    if (val !== undefined && val !== null && val !== '') params.set(key, val)
  })
  const qs = params.toString()
  const path = '/lowCode/data/' + portalConfig.value.mainTableName + subPath + (qs ? '?' + qs : '')
  return typeof window.__HC_API_URL__ === 'function'
    ? window.__HC_API_URL__(path)
    : (import.meta.env.VITE_APP_BASE_API || '') + path
}
function openExportSheet(stage) {
  exportStageId.value = stage ? stage.id : ''
  exportSheetOpen.value = true
}
function onExportSelect(action) {
  const stage = (portalConfig.value.bizStages || []).find(s => String(s.id) === String(exportStageId.value))
  if (!stage) return
  const query = Object.assign({}, cardQuery[stage.id] || {})
  if (action.value === 'selected') {
    const id = selectedIdOf(stage)
    if (!id) {
      vant.showToast('请先选择要导出的数据')
      return
    }
    query.ids = id
  }
  window.open(buildMainDataUrl('/export', query), '_blank')
}
function openImportSheet(stage) {
  importStageId.value = stage ? stage.id : ''
  importFile.value = null
  importFiles.value = []
  importSheetOpen.value = true
}
function downloadMainTemplate() {
  window.open(buildMainDataUrl('/importTemplate'), '_blank')
}
function onImportFileRead(file) {
  importFile.value = file?.file || null
}
async function handleMainImportSubmit() {
  if (!importFile.value) {
    vant.showToast('请选择文件')
    return
  }
  importLoading.value = true
  try {
    const formData = new FormData()
    formData.append('file', importFile.value)
    const res = await request({
      url: '/lowCode/data/' + portalConfig.value.mainTableName + '/import',
      method: 'post',
      data: formData,
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.code === 200) {
      vant.showToast('导入成功')
      importSheetOpen.value = false
      const stage = (portalConfig.value.bizStages || []).find(s => String(s.id) === String(importStageId.value))
      if (stage) searchBizCards(stage)
    } else {
      vant.showToast(res.msg || '导入失败')
    }
  } catch (e) {
    vant.showToast('导入失败')
  } finally {
    importLoading.value = false
  }
}

/* ===== 关联模块 / 子模块 / 工作台 ===== */
function openModuleListPage(m) {
  if (!m?.tableName) return
  router.push('/dynamic/' + m.tableName + '/list')
}
function openWorkbench(stage, row, wb) {
  if (!row?.id) return
  const route = wb?.route || stage?.workbenchRoute
  if (!route) {
    vant.showToast('请先为该业务阶段配置工作台页面')
    return
  }
  router.push({ path: route, query: { id: row.id } })
}
function openSubModule(stage, subModel, row) {
  if (!subModel || !row?.id) return
  const wbRoute = stage?.workbenchRoute || (stage?.workbenches || [])[0]?.route
  if (!wbRoute) {
    vant.showToast('请先为该业务阶段配置工作台页面')
    return
  }
  const node = subModel.tableName || subModel.moduleName
  if (!node) {
    vant.showToast('子模块信息不完整，无法打开工作台页签')
    return
  }
  const query = { id: row.id, node }
  if (String(stage.subLinkType) === '1') query.only = '1'
  router.push({ path: wbRoute, query })
}

watch(activeStage, (val) => {
  const stage = (portalConfig.value.bizStages || []).find(s => String(s.id) === String(val))
  if (stage) loadBizCards(stage, false)
})

onMounted(async () => {
  await Promise.all([loadFirstSelectOptions(), loadQueryFieldOptions()])
  const stage = resolveActiveStage()
  if (stage) loadBizCards(stage, false)
})
<\/script>`
}

function genStyle() {
  return `<style scoped>
.lc-work-portal {
  padding: 10px 12px 16px;
}

.wp-search-row {
  display: flex;
  align-items: center;
  gap: 8px;
}
.wp-search-row :deep(.van-search) {
  flex: 1 1 auto;
  min-width: 0;
  padding: 4px 0;
}
.wp-filter-btn {
  flex: 0 0 auto;
}

.wp-btn-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 8px 0;
}
.wp-btn-row :deep(.van-button) {
  flex: 0 0 auto;
}

.wp-card-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}
.wp-card-item {
  background: #f7f9fc;
  border: 1px solid #eef2f7;
  border-radius: 10px;
  padding: 10px;
  min-height: 64px;
}
.wp-card-item-title {
  font-size: 14px;
  font-weight: 600;
  color: #1f2937;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.lc-list-item.is-selected,
.wp-card-item.is-selected {
  background: #eef4ff;
  box-shadow: inset 0 0 0 1px #3b82f6;
}

.wp-sub-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 6px;
}

.wp-more {
  display: flex;
  justify-content: center;
  padding: 10px 0 4px;
}

.wp-import-tip {
  margin-bottom: 10px;
  line-height: 1.6;
}

${MOBILE_BASE_STYLE}
</style>`
}

export function buildMobileWorkPortalSfcTemplate(portalConfig, servicePrefix) {
  return [
    genTemplate(portalConfig),
    genScript(portalConfig, servicePrefix),
    genStyle()
  ].join('\n\n')
}
