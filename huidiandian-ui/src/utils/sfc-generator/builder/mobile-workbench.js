/**
 * 通用工作台页面生成器（手机版）。
 *
 * 与电脑版 pc-workbench.js 功能相同，形态按平台手机版规范（Vant 4 + 附录 H 基础样式表）：
 * - 主模块：顶部信息卡（infoFields）+ 主模块字段卡；「编辑」跳转 /dynamic/{主表}/form?id=..&mode=edit
 * - 子模块：横向滚动页签（分类名作为分组小标题）+ 列表卡片（查询 / 新增 / 删除 / 加载更多 / 点击查看或编辑）
 * - 一对一子模块：页签内直接打开对应表单页（relation 关联先解析关联 id）
 * - 左右列表：左列表页签，选中左行后展示其右表列表
 * - soloMode：URL only=1 时只展示 node 指定的单个页签（供工作台页签内嵌调用）
 */

const SELECT_TYPES = [
  'select', 'cascader', 'checkbox', 'radio', 'tree-select',
  'transfer', 'checkbox-group', 'dept', 'select-multiple'
]

const IMAGE_TYPES = ['image-upload', 'upload', 'audio', 'video']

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
.lc-fields { display: flex; flex-direction: column; }
.lc-field-row { display: flex; gap: 10px; padding: 9px 0; border-bottom: 1px solid #f2f3f5; font-size: 13px; }
.lc-field-row:last-child { border-bottom: 0; }
.lc-field-row .k { flex: 0 0 88px; color: #7c8a9e; }
.lc-field-row .v { flex: 1 1 auto; min-width: 0; color: #1f2937; word-break: break-all; }
.lc-required::after { content: '*'; color: #ee0a24; margin-left: 3px; }
.lc-tag { display: inline-block; padding: 1px 8px; border-radius: 999px; font-size: 11px;
  line-height: 18px; background: #f0f4fa; color: #4b5563; }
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

function isDateField(col) {
  const ct = col?.componentType || ''
  return ct === 'date-picker' || ct === 'date' || ct === 'datetime' || ct.includes('date')
}

function isPickerField(col) {
  return SELECT_TYPES.includes(col?.componentType || '')
    || col?.componentType === 'cascader' || col?.componentType === 'tree-select'
}

function pascal(name) {
  return String(name || '').replace(/(^|_)(\w)/g, (m, p1, p2) => p2.toUpperCase())
}

/** 收集需要预加载选项的字段（各表展示字段 + 查询字段） */
function collectOptionFields(config) {
  const pairs = []
  const push = (tableName, fields) => {
    for (const f of fields || []) {
      if (isPickerField(f) && f.columnName) pairs.push({ tableName, field: f })
    }
  }
  push(config.mainTableName, config.infoFields)
  push(config.mainTableName, config.mainFormFields)
  for (const sub of config.navSubModels || []) {
    push(sub.tableName, sub.columns)
    push(sub.tableName, sub.queryFields)
  }
  const lr = config.leftRight || {}
  if (lr.enabled) {
    push(lr.leftTableName, lr.leftColumns)
    push(lr.rightTableName, lr.rightColumns)
  }
  const seen = new Set()
  return pairs.filter(p => {
    const key = p.tableName + '.' + p.field.columnName
    if (seen.has(key)) return false
    seen.add(key)
    return true
  })
}

function genTemplate(config) {
  return `<template>
  <div class="lc-page lc-workbench" :class="{ 'wb-solo': soloMode }">
    <!-- 主模块信息卡 -->
    <div v-if="hasInfoHeader && !soloMode" class="lc-card">
      <div class="lc-title">
        <van-icon name="records" color="#3b82f6" />
        <span class="wb-title-text">{{ mainModuleName }}</span>
        <van-button
          v-if="hasPerm(mainTableName, 'canEdit')"
          size="mini"
          type="primary"
          plain
          class="wb-title-btn"
          @click="openForm(mainTableName, currentId, 'edit')"
        >编辑</van-button>
      </div>
      <div class="lc-fields">
        <div v-for="f in infoFields" :key="f.columnName" class="lc-field-row">
          <span class="k">{{ f.columnComment }}</span>
          <span class="v">{{ cellText(mainTableName, f, mainRecord) }}</span>
        </div>
      </div>
    </div>

    <!-- 页签导航 -->
    <div v-if="!soloMode" class="lc-tabbar-scroll">
      <div
        v-if="!hasInfoHeader"
        :class="['lc-tab', { 'is-active': activeNode === 'main' }]"
        @click="selectNode('main')"
      >{{ mainModuleName }}</div>
      <div
        v-for="tab in navTabs"
        :key="tab.key"
        :class="['lc-tab', { 'is-active': activeNode === tab.key }]"
        @click="onTabClick(tab)"
      >{{ tab.label }}</div>
      <div
        v-if="lrEnabled"
        :class="['lc-tab', { 'is-active': activeNode === 'lr_panel' }]"
        @click="selectNode('lr_panel')"
      >{{ lr.leftModuleName || '列表' }}</div>
    </div>

    <!-- 主模块内容（无顶部信息栏时占第一个页签） -->
    <div v-show="activeNode === 'main'">
      <div class="lc-card">
        <div class="lc-title">
          <van-icon name="contact-o" color="#3b82f6" />
          <span class="wb-title-text">{{ mainModuleName }}详情</span>
          <van-button
            v-if="hasPerm(mainTableName, 'canEdit')"
            size="mini"
            type="primary"
            plain
            class="wb-title-btn"
            @click="openForm(mainTableName, currentId, 'edit')"
          >编辑</van-button>
        </div>
        <div class="lc-fields">
          <div v-for="f in mainFormFields" :key="f.columnName" class="lc-field-row">
            <span class="k">{{ f.columnComment }}</span>
            <span class="v">{{ cellText(mainTableName, f, mainRecord) }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 子模块列表页签 -->
    <template v-for="sub in listSubs" :key="sub.tableName">
      <div v-show="activeNode === sub.tableName">
        <div class="wb-actions">
          <van-search
            v-if="keywordFieldOf(sub)"
            v-model="subState[sub.tableName].query[keywordFieldOf(sub).columnName]"
            :placeholder="keywordPlaceholderOf(sub)"
            shape="round"
            @search="searchSub(sub)"
            @clear="searchSub(sub)"
          />
          <van-button
            v-if="(sub.queryFields || []).length"
            size="small"
            icon="filter-o"
            class="wb-filter-btn"
            @click="openFilter(sub)"
          >筛选</van-button>
          <van-button
            v-if="hasPerm(sub.tableName, 'canAdd')"
            size="small"
            type="primary"
            icon="plus"
            @click="openSubCreate(sub)"
          >新增</van-button>
          <van-button
            v-if="hasPerm(sub.tableName, 'canDelete')"
            size="small"
            type="danger"
            plain
            icon="delete-o"
            :disabled="!selectedRowId[sub.tableName]"
            @click="handleDeleteRow(sub)"
          >删除</van-button>
        </div>

        <div class="lc-list">
          <div
            v-for="row in subState[sub.tableName].rows"
            :key="row.id"
            :class="['lc-list-item', { 'is-selected': String(selectedRowId[sub.tableName]) === String(row.id) }]"
            @click="onSubRowClick(sub, row)"
          >
            <div class="lc-list-main">
              <div class="lc-list-title">{{ cellText(sub.tableName, (sub.columns || [])[0], row) }}</div>
              <div
                v-for="f in subCardFields(sub)"
                :key="f.columnName"
                class="lc-list-sub"
              >{{ f.columnComment }}：{{ cellText(sub.tableName, f, row) }}</div>
            </div>
            <van-icon name="arrow" class="lc-list-arrow" />
          </div>
          <div v-if="!(subState[sub.tableName].rows || []).length && !subState[sub.tableName].loading" class="lc-empty">暂无数据</div>
        </div>

        <div v-if="hasMore(sub)" class="wb-more">
          <van-button size="small" plain type="primary" :loading="subState[sub.tableName].loading" @click="loadSubMore(sub)">
            加载更多（{{ subState[sub.tableName].page }}/{{ totalPages(sub) }}）
          </van-button>
        </div>
      </div>
    </template>

    <!-- 一对一子模块 -->
    <div v-for="sub in oneToOneSubs" :key="'o2o-' + sub.tableName" v-show="activeNode === sub.tableName" class="lc-card">
      <div class="lc-title">
        <van-icon name="link-o" color="#3b82f6" />
        <span>{{ sub.moduleName }}</span>
      </div>
      <div class="lc-muted">一对一关联数据在独立表单页中维护。</div>
      <div class="lc-action-bar">
        <van-button
          size="small"
          type="primary"
          :loading="o2oLoading[sub.tableName]"
          @click="openOneToOne(sub)"
        >打开{{ sub.moduleName }}</van-button>
      </div>
    </div>

    <!-- 左右列表：左列表 + 右表 -->
    <div v-if="lrEnabled" v-show="activeNode === 'lr_panel'">
      <div class="lc-list">
        <div
          v-for="row in leftState.rows"
          :key="row.id"
          :class="['lc-list-item', { 'is-selected': String(selectedRowId['lr_left']) === String(row.id) }]"
          @click="onLeftRowClick(row)"
        >
          <div class="lc-list-main">
            <div class="lc-list-title">{{ cellText(leftTableName, (lr.leftColumns || [])[0], row) }}</div>
            <div
              v-for="f in (lr.leftColumns || []).slice(1, 3)"
              :key="f.columnName"
              class="lc-list-sub"
            >{{ f.columnComment }}：{{ cellText(leftTableName, f, row) }}</div>
          </div>
          <van-icon name="arrow" class="lc-list-arrow" />
        </div>
        <div v-if="!(leftState.rows || []).length && !leftState.loading" class="lc-empty">暂无数据</div>
      </div>
      <div v-if="leftState.total > leftState.rows.length" class="wb-more">
        <van-button size="small" plain type="primary" :loading="leftState.loading" @click="loadLeftMore()">
          加载更多（{{ leftState.page }}/{{ Math.max(1, Math.ceil(leftState.total / PAGE_SIZE)) }}）
        </van-button>
      </div>

      <template v-if="lr.rightTableName">
        <div class="lc-title wb-sub-title">
          <van-icon name="apps-o" color="#3b82f6" />
          <span>{{ lr.rightModuleName || lr.leftModuleName }}</span>
        </div>
        <div class="lc-list">
          <div v-for="row in rightState.rows" :key="row.id" class="lc-list-item" @click="openForm(lr.rightTableName, row.id, 'view')">
            <div class="lc-list-main">
              <div class="lc-list-title">{{ cellText(lr.rightTableName, (lr.rightColumns || [])[0], row) }}</div>
            </div>
            <van-icon name="arrow" class="lc-list-arrow" />
          </div>
          <div v-if="!(rightState.rows || []).length" class="lc-empty">{{ selectedRowId['lr_left'] ? '暂无数据' : '请先选择左侧数据' }}</div>
        </div>
      </template>
    </div>

    <!-- 筛选抽屉 -->
    <van-popup v-model:show="filterOpen" position="bottom" round :style="{ maxHeight: '80%' }">
      <div class="lc-sheet">
        <div class="lc-sheet-head">
          <span>筛选条件</span>
          <van-icon name="cross" @click="filterOpen = false" />
        </div>
        <div class="lc-sheet-body">
          <van-cell-group inset>
            <template v-for="f in filterFields" :key="f.columnName">
              <van-field
                v-if="isDateField(f) || isPickerField(f)"
                :model-value="filterFieldText(f)"
                readonly
                is-link
                :label="f.columnComment"
                :placeholder="'请选择' + f.columnComment"
                @click="openFilterPicker(f)"
              />
              <van-field
                v-else
                :model-value="currentQuery()[f.columnName] || ''"
                :label="f.columnComment"
                :placeholder="'请输入' + f.columnComment"
                clearable
                @update:model-value="(val) => setQueryField(f.columnName, val)"
              />
            </template>
          </van-cell-group>
        </div>
        <div class="lc-action-bar">
          <van-button size="small" @click="resetFilter">重置</van-button>
          <van-button size="small" type="primary" @click="confirmFilter">查询</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 筛选值选择器 -->
    <van-popup v-model:show="filterPickerOpen" position="bottom" round>
      <van-picker
        v-if="filterPickerField && !isDateField(filterPickerField)"
        :columns="filterPickerColumns"
        :title="'选择' + (filterPickerField.columnComment || '')"
        @confirm="onFilterPickerConfirm"
        @cancel="filterPickerOpen = false"
      />
      <van-date-picker
        v-else-if="filterPickerField"
        v-model="filterDateValue"
        :title="'选择' + (filterPickerField.columnComment || '')"
        @confirm="onFilterDateConfirm"
        @cancel="filterPickerOpen = false"
      />
    </van-popup>
  </div>
</template>`
}

function genScript(config) {
  const optionFields = collectOptionFields(config)
  return `<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as vant from 'vant'
import request from '@/utils/request'
import useMetadataStore from '@/store/modules/metadata'

const route = useRoute()
const router = useRouter()
const metadataStore = useMetadataStore()
const appId = ref(sessionStorage.getItem('App-Id'))
const PAGE_SIZE = 10
const SELECT_TYPES = ${JSON.stringify(SELECT_TYPES)}
const IMAGE_TYPES = ${JSON.stringify(IMAGE_TYPES)}
const wbConfig = ${JSON.stringify(config)}

const workbenchName = wbConfig.workbenchName || '工作台'
const layoutStyle = wbConfig.layoutStyle || 'top_left'
const mainTableName = wbConfig.mainTableName || ''
const mainModuleName = wbConfig.mainModuleName || ''
const infoFields = wbConfig.infoFields || []
const mainFormFields = wbConfig.mainFormFields || []
const navSubModels = wbConfig.navSubModels || []
const categoryMeta = wbConfig.categoryMeta || []
const lr = wbConfig.leftRight || { enabled: false }
const lrEnabled = !!lr.enabled
const leftTableName = lr.leftTableName || ''
const hasInfoHeader = layoutStyle === 'top_left' || layoutStyle === 'top_top'
const currentId = ref(route.query.id || '')

/** soloMode：工作台页签内嵌调用（only=1），只显示 node 指定页签 */
const soloMode = computed(() => String(route.query.only) === '1')
const soloNode = computed(() => String(route.query.node || ''))

const mainRecord = ref({})
const modelPerms = reactive({})
const fieldOptions = reactive({})
const selectedRowId = reactive({})
const activeNode = ref('')

/* ===== 页签集合 ===== */
const listSubs = computed(() => navSubModels.filter(s => !s.oneToOne))
const oneToOneSubs = computed(() => navSubModels.filter(s => s.oneToOne))

/** 页签：分类分组用 label 前缀呈现，扁平为一维滚动页签 */
const navTabs = computed(() => {
  const flat = []
  const grouped = new Map()
  for (const g of categoryMeta) {
    for (const t of (g.tabs || [])) {
      const key = t.tableName || t.key
      if (key) grouped.set(key, g.label || '')
    }
  }
  for (const sub of navSubModels) {
    const groupLabel = grouped.get(sub.tableName) || ''
    flat.push({
      key: sub.tableName,
      label: groupLabel ? groupLabel + '·' + sub.moduleName : sub.moduleName,
      sub
    })
  }
  return flat
})

function subOf(tableName) {
  return navSubModels.find(s => s.tableName === tableName) || null
}

/* ===== 权限 ===== */
function emptyPerm() {
  return { loaded: false, canView: 0, canAdd: 0, canEdit: 0, canDelete: 0 }
}
function hasPerm(tableName, key) {
  const p = modelPerms[tableName]
  if (!p || !p.loaded) return true
  return Number(p[key]) === 1
}
async function loadPermForModel(modelId, tableName) {
  if (!modelId || !tableName) return
  if (!modelPerms[tableName]) modelPerms[tableName] = emptyPerm()
  try {
    const res = await request({ url: '/lowCode/modelRole/currentUserInfo/' + modelId, method: 'get' })
    if (res && res.code === 200 && res.data) {
      const p = modelPerms[tableName]
      Object.keys(res.data).forEach(k => {
        if (k === 'loaded') return
        if (res.data[k] !== undefined && res.data[k] !== null) p[k] = Number(res.data[k]) === 1 ? 1 : 0
      })
      if (res.data.canList == null) p.canView = Number(res.data.canView) === 1 ? 1 : 0
    }
  } catch (e) { /* ignore */ }
  modelPerms[tableName].loaded = true
}

/* ===== 字段选项与展示 ===== */
function optionKey(tableName, columnName) {
  return String(tableName || '') + '.' + String(columnName || '')
}
function isDateField(f) {
  const ct = f?.componentType || ''
  return ct === 'date-picker' || ct === 'date' || ct === 'datetime' || ct.includes('date')
}
function isPickerField(f) {
  return SELECT_TYPES.includes(f?.componentType || '')
    || f?.componentType === 'cascader' || f?.componentType === 'tree-select'
}
function isImageField(f) {
  return IMAGE_TYPES.includes(f?.componentType || '')
}
function parseTextOptions(text) {
  if (text == null) return []
  const raw = String(text).trim()
  if (!raw || raw === '[]') return []
  try {
    const parsed = JSON.parse(raw)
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
  return String(raw).split(',').map(item => {
    const parts = item.split(':')
    const id = (parts[0] || '').trim()
    const label = (parts.length > 1 ? parts.slice(1).join(':') : parts[0] || '').trim()
    return { id, label, name: label, text: label }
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
async function loadOptionField(tableName, field) {
  if (!isPickerField(field) || !field?.columnName) return
  const key = optionKey(tableName, field.columnName)
  if (Object.prototype.hasOwnProperty.call(fieldOptions, key)) return
  const optionType = String(field.optionType || '').trim().toLowerCase()
  if (optionType === 'text') {
    fieldOptions[key] = parseTextOptions(field.options || '')
    return
  }
  try {
    const data = await metadataStore.getCategoryTree(String(tableName || '') + '_' + field.columnName, appId.value)
    const ct = field.componentType || ''
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes(ct)) {
      const children = (data && data.length > 0) ? data[0].children : null
      fieldOptions[key] = (Array.isArray(children) && children.length > 0) ? children : (data || [])
    } else {
      fieldOptions[key] = data || []
    }
  } catch (e) {
    fieldOptions[key] = []
  }
}
async function loadAllOptions() {
  const pairs = ${JSON.stringify(optionFields.map(p => ({ tableName: p.tableName, field: p.field })))}
  for (const p of pairs) {
    await loadOptionField(p.tableName, p.field)
  }
}
function cellText(tableName, field, record) {
  if (!field || !record) return '—'
  const raw = record[field.columnName]
  if (raw === null || raw === undefined || raw === '') return '—'
  const nameVal = record[field.columnName + 'Name']
  if (nameVal !== null && nameVal !== undefined && nameVal !== '') return nameVal
  if (isImageField(field)) return '已上传'
  if (!isPickerField(field)) return raw
  const label = getLabel(fieldOptions[optionKey(tableName, field.columnName)] || [], raw)
  return label === null || label === undefined || label === '' ? String(raw) : label
}

/* ===== 主模块记录 ===== */
async function loadMainRecord() {
  if (!currentId.value) {
    mainRecord.value = {}
    return
  }
  try {
    const res = await request({ url: '/lowCode/data/' + mainTableName + '/' + currentId.value, method: 'get' })
    if (res && res.code === 200 && res.data) mainRecord.value = res.data
  } catch (e) { console.error(e) }
}

/* ===== 表单跳转（手机版统一整页跳转） ===== */
function formPathOf(tableName) {
  return '/dynamic/' + tableName + '/form'
}
function openForm(tableName, id, mode) {
  const query = {}
  if (id !== undefined && id !== null && id !== '') query.id = id
  if (mode) query.mode = mode
  router.push({ path: formPathOf(tableName), query })
}
/** 子模块新增：带主模块外键预填，便于表单页自动关联 */
function openSubCreate(sub) {
  const query = { mode: 'add' }
  if (sub.fkColumnName && currentId.value) query[sub.fkColumnName] = currentId.value
  router.push({ path: formPathOf(sub.tableName), query })
}
function onSubRowClick(sub, row) {
  selectedRowId[sub.tableName] = row.id
  openForm(sub.tableName, row.id, 'view')
}

/* ===== 子模块列表 ===== */
const subState = reactive({})
const keywordFieldOf = (sub) => (sub.queryFields || []).find(f => !isDateField(f) && !isPickerField(f)) || null
const keywordPlaceholderOf = (sub) => {
  const f = keywordFieldOf(sub)
  return f ? '搜索' + (f.columnComment || f.columnName) : '搜索'
}
function subCardFields(sub) {
  return (sub.columns || []).slice(1, 4)
}
function ensureSubState(sub) {
  if (!subState[sub.tableName]) {
    const query = {}
    for (const f of (sub.queryFields || [])) query[f.columnName] = ''
    subState[sub.tableName] = { rows: [], total: 0, page: 1, loading: false, query }
  }
  return subState[sub.tableName]
}
// 渲染前初始化各子模块列表状态（模板中直接读写 subState[tableName]）
;(wbConfig.navSubModels || []).filter(s => !s.oneToOne).forEach(sub => ensureSubState(sub))
function cleanQuery(query) {
  const out = {}
  Object.keys(query || {}).forEach(k => {
    const v = query[k]
    if (v !== undefined && v !== null && v !== '') out[k] = v
  })
  return out
}
function normalizeServiceListResult(res) {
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
async function fetchListByService(serviceCode, params, page, pageSize) {
  if (!serviceCode || !params || params.mainId == null || params.mainId === '') {
    return { rows: [], total: 0 }
  }
  const res = await request({
    url: '/api/lc/data-service/' + serviceCode,
    method: 'get',
    params: { ...params, pageNum: page, pageSize }
  })
  if (res.code !== 200) throw new Error(res.msg || '查询失败')
  return normalizeServiceListResult(res)
}
async function loadSubList(sub, page) {
  const state = ensureSubState(sub)
  state.page = page || 1
  if (!currentId.value) {
    state.rows = []
    state.total = 0
    return
  }
  state.loading = true
  try {
    const params = { mainId: currentId.value, ...cleanQuery(state.query) }
    const data = await fetchListByService(sub.listServiceCode, params, state.page, PAGE_SIZE)
    state.rows = data.rows
    state.total = data.total
  } catch (e) {
    console.error(e)
    state.rows = []
    state.total = 0
  } finally {
    state.loading = false
  }
}
function searchSub(sub) {
  loadSubList(sub, 1)
}
function loadSubMore(sub) {
  const state = ensureSubState(sub)
  loadSubList(sub, state.page + 1)
}
function totalPages(sub) {
  const state = ensureSubState(sub)
  return Math.max(1, Math.ceil((state.total || 0) / PAGE_SIZE))
}
function hasMore(sub) {
  const state = ensureSubState(sub)
  return (state.total || 0) > (state.rows || []).length
}
async function handleDeleteRow(sub) {
  const id = selectedRowId[sub.tableName]
  if (!id) {
    vant.showToast('请先选择一条数据')
    return
  }
  try {
    await vant.showConfirmDialog({ title: '提示', message: '是否确认删除选中的数据项？' })
  } catch (e) {
    return
  }
  try {
    const res = await request({ url: '/lowCode/data/' + sub.tableName + '/' + id, method: 'delete' })
    if (res && res.code === 200) {
      vant.showToast('删除成功')
      selectedRowId[sub.tableName] = ''
      loadSubList(sub, 1)
    } else {
      vant.showToast((res && res.msg) || '删除失败')
    }
  } catch (e) {
    vant.showToast('删除失败')
  }
}

/* ===== 一对一子模块 ===== */
const o2oLoading = reactive({})
async function openOneToOne(sub) {
  o2oLoading[sub.tableName] = true
  try {
    let id = currentId.value
    if (sub.linkMode === 'relation' && sub.relateFieldName && currentId.value) {
      const relRes = await request({
        url: '/lowCode/data/' + mainTableName + '/' + currentId.value + '/relations/' + sub.relateFieldName,
        method: 'get'
      })
      const first = (relRes && relRes.code === 200 && Array.isArray(relRes.data)) ? relRes.data[0] : null
      const relateId = first ? (first.relateId || first.relate_id) : null
      if (!relateId) {
        vant.showToast('暂无关联数据')
        router.push({ path: formPathOf(sub.tableName), query: { mode: 'add' } })
        return
      }
      id = relateId
    }
    openForm(sub.tableName, id, 'edit')
  } catch (e) {
    console.error(e)
    vant.showToast('打开失败')
  } finally {
    o2oLoading[sub.tableName] = false
  }
}

/* ===== 左右列表 ===== */
const leftState = reactive({ rows: [], total: 0, page: 1, loading: false })
const rightState = reactive({ rows: [], total: 0, page: 1, loading: false })
async function loadLeft(page) {
  leftState.page = page || 1
  if (!lrEnabled || !currentId.value) {
    leftState.rows = []
    leftState.total = 0
    return
  }
  leftState.loading = true
  try {
    const data = await fetchListByService(lr.leftListServiceCode, { mainId: currentId.value }, leftState.page, PAGE_SIZE)
    leftState.rows = data.rows
    leftState.total = data.total
  } catch (e) {
    leftState.rows = []
    leftState.total = 0
  } finally {
    leftState.loading = false
  }
}
function loadLeftMore() {
  loadLeft(leftState.page + 1)
}
async function loadRight(leftRowId) {
  if (!lr.rightTableName || !leftRowId) {
    rightState.rows = []
    rightState.total = 0
    return
  }
  rightState.loading = true
  try {
    const data = await fetchListByService(lr.rightListServiceCode, { mainId: leftRowId }, 1, PAGE_SIZE)
    rightState.rows = data.rows
    rightState.total = data.total
  } catch (e) {
    rightState.rows = []
    rightState.total = 0
  } finally {
    rightState.loading = false
  }
}
function onLeftRowClick(row) {
  selectedRowId['lr_left'] = row.id
  loadRight(row.id)
  if (!lr.rightTableName) openForm(leftTableName, row.id, 'view')
}

/* ===== 筛选抽屉 ===== */
const filterOpen = ref(false)
const filterPickerOpen = ref(false)
const filterSub = ref(null)
const filterPickerField = ref(null)
const filterDateValue = ref([])
const filterFields = computed(() => (filterSub.value ? (filterSub.value.queryFields || []) : []))
const filterPickerColumns = computed(() => {
  const f = filterPickerField.value
  if (!f || !filterSub.value) return []
  const opts = fieldOptions[optionKey(filterSub.value.tableName, f.columnName)] || []
  return opts.map(o => ({ text: o.name || o.label, value: o.id }))
})
function openFilter(sub) {
  ensureSubState(sub)
  filterSub.value = sub
  filterOpen.value = true
}
function currentQuery() {
  if (!filterSub.value) return {}
  return ensureSubState(filterSub.value).query
}
function setQueryField(columnName, value) {
  if (!filterSub.value) return
  ensureSubState(filterSub.value).query[columnName] = value
}
function filterFieldText(f) {
  const raw = currentQuery()[f.columnName]
  if (raw === undefined || raw === null || raw === '') return ''
  if (isDateField(f)) return String(raw)
  return getLabel(fieldOptions[optionKey(filterSub.value.tableName, f.columnName)] || [], raw)
}
function openFilterPicker(f) {
  filterPickerField.value = f
  if (isDateField(f)) {
    const raw = currentQuery()[f.columnName]
    filterDateValue.value = raw ? String(raw).split('-') : []
  }
  filterPickerOpen.value = true
}
function onFilterPickerConfirm(val) {
  if (filterPickerField.value) setQueryField(filterPickerField.value.columnName, val.selectedValues[0])
  filterPickerOpen.value = false
}
function onFilterDateConfirm(val) {
  if (filterPickerField.value) setQueryField(filterPickerField.value.columnName, val.selectedValues.join('-'))
  filterPickerOpen.value = false
}
function resetFilter() {
  if (!filterSub.value) return
  const query = ensureSubState(filterSub.value).query
  Object.keys(query).forEach(k => { query[k] = '' })
  confirmFilter()
}
function confirmFilter() {
  filterOpen.value = false
  if (filterSub.value) loadSubList(filterSub.value, 1)
}

/* ===== 页签切换 ===== */
function selectNode(key) {
  activeNode.value = key
  if (key === 'lr_panel') {
    if (!leftState.rows.length && !leftState.loading) loadLeft(1)
    return
  }
  const sub = subOf(key)
  if (sub && !sub.oneToOne) loadSubList(sub, 1)
}
function onTabClick(tab) {
  selectNode(tab.key)
}
function defaultNode() {
  if (hasInfoHeader) {
    const first = navSubModels[0]
    if (first) return first.tableName
    return lrEnabled ? 'lr_panel' : 'main'
  }
  return 'main'
}

onMounted(async () => {
  await loadAllOptions()
  await loadMainRecord()
  const permTasks = [loadPermForModel(wbConfig.mainModelId, mainTableName)]
  for (const sub of navSubModels) {
    permTasks.push(loadPermForModel(sub.id, sub.tableName))
  }
  if (lrEnabled && lr.leftModelId) permTasks.push(loadPermForModel(lr.leftModelId, leftTableName))
  await Promise.all(permTasks)

  // soloMode：只加载并激活 node 指定页签
  if (soloMode.value && soloNode.value) {
    const node = soloNode.value
    activeNode.value = node
    const sub = subOf(node)
    if (sub && !sub.oneToOne) await loadSubList(sub, 1)
    if (node === 'lr_panel') await loadLeft(1)
    return
  }

  const node = defaultNode()
  activeNode.value = node
  if (node === 'lr_panel') {
    await loadLeft(1)
  } else {
    const sub = subOf(node)
    if (sub && !sub.oneToOne) await loadSubList(sub, 1)
  }
})
<\/script>`
}

function genStyle() {
  return `<style scoped>
.lc-workbench {
  padding: 10px 12px 16px;
}
.lc-workbench.wb-solo {
  padding: 0;
}

.wb-title-text {
  flex: 1 1 auto;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.wb-title-btn {
  flex: 0 0 auto;
}

.wb-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.wb-actions :deep(.van-search) {
  flex: 1 1 100%;
  padding: 4px 0;
}
.wb-filter-btn {
  flex: 0 0 auto;
}

.lc-list-item.is-selected {
  background: #eef4ff;
  box-shadow: inset 0 0 0 1px #3b82f6;
}

.wb-more {
  display: flex;
  justify-content: center;
  padding: 6px 0 10px;
}

.wb-sub-title {
  margin: 12px 0 8px;
  padding: 8px 10px;
  border-radius: 8px;
}

${MOBILE_BASE_STYLE}
</style>`
}

export function buildMobileWorkbenchSfcTemplate(rawConfig) {
  const config = { ...(rawConfig || {}) }
  return [
    genTemplate(config),
    genScript(config),
    genStyle()
  ].join('\n\n')
}
