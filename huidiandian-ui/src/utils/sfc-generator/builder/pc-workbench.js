/**
 * 通用工作台页面生成器（前端版）。
 *
 * 四种样式方案（勿混用）：
 * - top_left：顶部信息栏 + 左侧页签 + 右侧内容（无主模块表单页签，主数据仅顶部展示）
 * - top_top ：顶部信息栏 + 顶部页签 + 下方内容（无主模块表单页签）
 * - left    ：左侧页签 + 右侧内容（无顶部；第一个页签=主模块内容详情，进入时优先选中主模块）
 * - top     ：顶部页签 + 下方内容（无顶部；第一个页签=主模块内容详情，进入时优先选中主模块）
 *
 * 左侧优先展示分类分组页签；配置了左右列表时卡片区叠在分类下方。
 * 顶部页签有分类时保留分类父节点，其下再显示该分类的子模块页签。
 * 仅当无分类且仅 1 个子模块时，左侧改为该子模块数据卡片列表。
 * 一对一子模块、以及无顶部时的主模块表单字段生成对齐 pc-form（buildFormItemHtml / mapToElementTag）。
 */

import { buildFormItemHtml } from './pc-form'
import { isSelectType, isTextOptionType, buildTextOptionsAssign } from '../config'

/** 与后端 normalizeFormComponentType / pc-element 对齐的表单组件类型别名 */
const FORM_COMPONENT_ALIASES = {
  number: 'input-number',
  date: 'date-picker',
  'date-time': 'datetime',
  'upload-image': 'image-upload',
  image: 'image-upload',
  'upload-file': 'upload',
  file: 'upload',
  'audio-upload': 'audio',
  'video-upload': 'video',
  related: 'input-relate'
}

function normalizeFormComponentType(ct) {
  const t = String(ct == null ? '' : ct).trim()
  if (!t) return 'input'
  return FORM_COMPONENT_ALIASES[t] || t
}

function normalizeFormField(field) {
  if (!field || typeof field !== 'object') return field
  return { ...field, componentType: normalizeFormComponentType(field.componentType) }
}

function normalizeFormFields(list) {
  return (list || []).map(normalizeFormField)
}

/** 生成前校正 config 中全部表单字段类型，避免列表归一化残留的 input/number 导致错组件 */
function normalizeWorkbenchConfig(raw) {
  const config = { ...(raw || {}) }
  config.mainFormFields = normalizeFormFields(config.mainFormFields)
  config.infoFields = normalizeFormFields(config.infoFields)
  config.navSubModels = (config.navSubModels || []).map(sub => ({
    ...sub,
    formFields: normalizeFormFields(sub.formFields)
  }))
  config.categoryMeta = (config.categoryMeta || []).map(g => ({
    ...g,
    tabs: (g.tabs || []).map(tab => ({
      ...tab,
      formFields: normalizeFormFields(tab.formFields)
    }))
  }))
  if (config.leftRight && typeof config.leftRight === 'object') {
    config.leftRight = {
      ...config.leftRight,
      leftFormFields: normalizeFormFields(config.leftRight.leftFormFields),
      rightFormFields: normalizeFormFields(config.leftRight.rightFormFields)
    }
  }
  return config
}

export function buildWorkbenchSfcTemplate(rawConfig) {
  const config = normalizeWorkbenchConfig(rawConfig)
  const layout = config.layoutStyle || 'top_left'
  const hasTopHeader = layout === 'top_left' || layout === 'top_top'
  const hasLeftNav = layout === 'top_left' || layout === 'left'
  const hasTopNav = layout === 'top_top' || layout === 'top'
  const leftRight = config.leftRight || { enabled: false }
  const lrEnabled = !!leftRight.enabled
  const navSubModels = config.navSubModels || []
  const categoryMeta = config.categoryMeta || []
  // 有分类分组时必须展示分类；仅无分类且仅 1 个非一对一子模块时走左侧数据卡片模式
  // 一对一子模块右侧为 pc-form 风格表单，不走单子模块卡片详情
  const singleSubMode = !lrEnabled && categoryMeta.length === 0 && navSubModels.length === 1 && !navSubModels[0].oneToOne

  return [
    genTemplate(config, { hasTopHeader, hasLeftNav, hasTopNav, lrEnabled, singleSubMode }),
    genScript(config, { hasTopHeader, hasLeftNav, hasTopNav, lrEnabled, singleSubMode }),
    genStyle(hasLeftNav)
  ].join('\n')
}

function optionsRefName(tableName, columnName) {
  return String(tableName + '_' + columnName).replace(/[^a-zA-Z0-9_$]/g, '_') + 'Options'
}

function needsOneToOneOptions(componentType) {
  return isSelectType(componentType)
    || componentType === 'relate-dept'
    || componentType === 'select-multiple'
}

function collectOptionFields(tableName, fields) {
  const list = []
  for (const f of fields || []) {
    if (!needsOneToOneOptions(f.componentType)) continue
    list.push({
      tableName,
      field: f,
      refName: optionsRefName(tableName, f.columnName)
    })
  }
  return list
}

function collectOneToOneOptionFields(navSubModels) {
  const list = []
  for (const sub of navSubModels || []) {
    if (!sub.oneToOne) continue
    list.push(...collectOptionFields(sub.tableName, sub.formFields))
  }
  return list
}

function genOptionLoadSnippet(o) {
  const f = o.field
  if (f.componentType === 'relate-dept') {
    return `  request({ url: '/system/user/deptTree', method: 'get' }).then(res => {
    ${o.refName}.value = res.data
  })`
  }
  if (isTextOptionType(f)) {
    return buildTextOptionsAssign(f).replaceAll(`${f.columnName}Options`, o.refName)
  }
  return `  metadataStore.getCategoryTree('${o.tableName}_${f.columnName}', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes('${f.componentType}')) {
      ${o.refName}.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || [])
    } else {
      ${o.refName}.value = data || []
    }
  })`
}

/** 按 pc-form 的 buildFormItemHtml 生成表单项，只读判断落到指定表 */
function genPcFormItemsHtml(tableName, modelId, fields, formModel) {
  const tn = esc(tableName)
  return (fields || []).map(col => buildFormItemHtml(
    col,
    tableName,
    modelId,
    col.span,
    {
      formModel,
      optionsRef: optionsRefName(tableName, col.columnName),
      modeVisible: false
    }
  )).join('\n').replace(/isReadOnly/g, `isFormReadOnly('${tn}')`)
}

function js(s) {
  return JSON.stringify(s == null ? '' : String(s))
}

/** 嵌进 HTML 双引号属性里的 JS 字符串 */
function sq(s) {
  return "'" + esc(s) + "'"
}

function attrEsc(s) {
  return String(s == null ? '' : s).replace(/&/g, '&amp;').replace(/"/g, '&quot;').replace(/</g, '&lt;')
}

function isQueryDate(ct) {
  return ct === 'date' || ct === 'datetime' || ct === 'date-picker' || ct === 'date-time'
}

function isQuerySelect(ct) {
  return ct === 'select' || ct === 'radio' || ct === 'switch'
}

function cellExpr(tableName, field, rowExpr) {
  return `cellText(${js(tableName)}, ${js(field.columnName)}, ${js(field.componentType || '')}, ${rowExpr})`
}

function genQueryInput(field, modelExpr, enterFn) {
  const name = sq(field.columnName)
  const ph = attrEsc(field.columnComment || field.columnName || '')
  if (isQueryDate(field.componentType)) {
    return `<el-date-picker v-model="${modelExpr}[${name}]" type="date" value-format="YYYY-MM-DD" clearable placeholder="请选择${ph}" style="width: 100%" />`
  }
  if (isQuerySelect(field.componentType)) {
    return `<el-select v-model="${modelExpr}[${name}]" clearable placeholder="请选择${ph}" style="width: 100%"><el-option label="全部" value="" /></el-select>`
  }
  const enter = enterFn ? ` @keyup.enter="${enterFn}"` : ''
  return `<el-input v-model="${modelExpr}[${name}]" clearable placeholder="请输入${ph}"${enter} />`
}

function genTableColumnsHtml(tableName, columns, reloadExpr) {
  const cols = (columns || []).slice(0, 6)
  if (!cols.length) return ''
  const tn = sq(tableName)
  const first = cols[0]
  const rest = cols.slice(1).map(c => `              <el-table-column label="${attrEsc(c.columnComment || c.columnName)}" min-width="110" show-overflow-tooltip>
                <template #default="{ row }">{{ ${cellExpr(tableName, c, 'row')} }}</template>
              </el-table-column>`).join('\n')
  return `              <el-table-column label="${attrEsc(first.columnComment || first.columnName)}" min-width="120" show-overflow-tooltip>
                <template #default="{ row }">
                  <el-button v-if="modelPerms[${tn}]?.canView === 1" link type="primary" @click="openDetailView(${tn}, row)">{{ ${cellExpr(tableName, first, 'row')} }}</el-button>
                  <span v-else>{{ ${cellExpr(tableName, first, 'row')} }}</span>
                </template>
              </el-table-column>
${rest}`
}

function genLeftCardBody(columns) {
  const cols = columns || []
  const raw = (field) => field ? `(row && row[${sq(field.columnName)}] != null ? row[${sq(field.columnName)}] : '')` : `''`
  const title = raw(cols[0])
  let mid = ''
  if (cols.length > 1) {
    const tag = raw(cols[1])
    const progress = cols.length > 2
      ? `<span class="wb-left-card-progress">{{ leftCardProgress(${raw(cols[2])}) }}</span>`
      : ''
    mid = `<div class="wb-left-card-mid">
                <span class="wb-left-card-tag" :class="leftCardTagClass(${tag})">{{ ${tag} }}</span>
                ${progress}
              </div>`
  }
  const metas = cols.slice(3).map(c => `              <div class="wb-left-card-meta">{{ ${raw(c)} }}</div>`).join('\n')
  return `              <div class="wb-left-card-top">
                <div class="wb-left-card-title" :title="${title}">{{ ${title} || '-' }}</div>
              </div>
              ${mid}
${metas}`
}

function genOneToOneFormsHtml(navSubModels) {
  return (navSubModels || []).filter(s => s.oneToOne).map(sub => {
    const tn = esc(sub.tableName)
    const formModel = `subState['${sub.tableName}'].form`
    const items = genPcFormItemsHtml(sub.tableName, sub.id, sub.formFields, formModel)
    return `            <div v-show="activeNode === '${tn}'" class="wb-tab-content">
              <el-empty v-if="!currentId" description="请先选择一条主数据" :image-size="72" />
              <template v-else>
              <div class="wb-panel-head">
                <span>${esc(sub.moduleName || '')}</span>
                <div class="wb-panel-actions">
                  <el-button v-if="modelPerms['${tn}']?.canEdit === 1 && isFormReadOnly('${tn}')" type="primary" size="small" @click="startEditForm('${tn}')">修改</el-button>
                  <template v-if="!isFormReadOnly('${tn}')">
                    <el-button size="small" @click="cancelEditForm('${tn}')">取消</el-button>
                    <el-button v-if="modelPerms['${tn}']?.canEdit === 1" type="primary" size="small" :loading="subState['${tn}']?.saving" @click="saveSubForm('${tn}')">保存</el-button>
                  </template>
                </div>
              </div>
              <el-skeleton v-if="subState['${tn}']?.loading" :rows="4" animated />
              <el-form v-else :model="subState['${tn}'].form" label-width="160px" class="lc-table-form" :disabled="isFormReadOnly('${tn}')">
                <el-row>
${items}
                </el-row>
              </el-form>
              </template>
            </div>`
  }).join('\n')
}

function esc(s) {
  return String(s == null ? '' : s).replace(/\\/g, '\\\\').replace(/'/g, "\\'")
}

function genMainFormPanel(config) {
  const items = genPcFormItemsHtml(config.mainTableName, config.mainModelId, config.mainFormFields, 'mainForm')
  return `<div v-show="activeNode === 'main'" class="wb-tab-content">
          <el-empty v-if="!currentId" description="请先选择一条主数据" :image-size="72" />
          <template v-else>
            <div class="wb-panel-head">
              <span>{{ mainModuleName }}</span>
              <div class="wb-panel-actions">
                <el-button v-if="modelPerms[mainTableName]?.canEdit === 1 && isFormReadOnly(mainTableName)" type="primary" size="small" @click="startEditForm(mainTableName)">修改</el-button>
                <template v-if="!isFormReadOnly(mainTableName)">
                  <el-button size="small" @click="cancelEditMainForm">取消</el-button>
                  <el-button v-if="modelPerms[mainTableName]?.canEdit === 1" type="primary" size="small" :loading="mainSaving" @click="saveMainForm">保存</el-button>
                </template>
              </div>
            </div>
            <el-form :model="mainForm" label-width="160px" class="lc-table-form" :disabled="isFormReadOnly(mainTableName)">
              <el-row>
${items}
              </el-row>
            </el-form>
          </template>
        </div>`
}

function genLeftListBlock(opts) {
  const title = attrEsc(opts.title || '')
  const tn = sq(opts.tableName || '')
  const addClick = opts.mode === 'left'
    ? `openEditor('left', null)`
    : `openEditor('sub', null, ${sq(opts.subTableName || opts.tableName || '')})`
  const editClick = opts.mode === 'left'
    ? `openEditor('left', row, null, 'edit')`
    : `openEditor('sub', row, ${sq(opts.subTableName || opts.tableName || '')}, 'edit')`
  return `<div class="wb-left-list-head">
            <div class="wb-left-list-title">
              <el-icon><Grid /></el-icon>
              <span>${title}</span>
            </div>
            <el-button v-if="modelPerms[${tn}]?.canAdd === 1" type="primary" size="small" @click="${addClick}">
              添加${title}
            </el-button>
          </div>
          <div v-loading="leftLoading" class="wb-left-cards">
            <div v-for="row in leftRows" :key="row?.id"
              class="wb-left-card"
              :class="{ active: String(selectedLeftId) === String(row?.id) }"
              @click="onLeftRowClick(row)">
              <div class="wb-left-card-ops" @click.stop>
                <el-button v-if="modelPerms[${tn}]?.canEdit === 1" link type="primary" @click="${editClick}">编辑</el-button>
                <el-button v-if="modelPerms[${tn}]?.canDelete === 1" link type="danger" @click="removeLeftRow(row)">删除</el-button>
              </div>
${genLeftCardBody(opts.columns)}
            </div>
            <el-empty v-if="!leftLoading && !(leftRows || []).length" :image-size="48" description="暂无数据" />
          </div>
          <el-pagination v-if="leftTotal > 0" class="wb-pager" small layout="prev, pager, next"
            :total="leftTotal" v-model:current-page="leftPage" :page-size="leftPageSize"
            @current-change="loadLeftList" />`
}

function genListPanel(sub) {
  const tn = esc(sub.tableName)
  const quick = (sub.queryFields || []).slice(0, 4)
  const queryHtml = quick.map(f => `                <div class="wb-query-item">
                  ${genQueryInput(f, `subState['${tn}'].query`, `runSubQuery('${tn}')`)}
                </div>`).join('\n')
  return `<div v-show="activeNode === '${tn}'" class="wb-tab-content">
          <el-empty v-if="!currentId" description="请先选择一条主数据" :image-size="72" />
          <template v-else>
            <div class="wb-list-toolbar">
              <div class="wb-query-row">
${queryHtml}
              </div>
              <div class="wb-btn-row">
                <el-button type="primary" icon="Search" @click="runSubQuery('${tn}')">查询</el-button>
                <el-button icon="Refresh" @click="resetSubQuery('${tn}')">重置</el-button>
                <el-button icon="Operation" @click="openAdvancedQuery('${tn}')">高级查询</el-button>
                <el-button v-if="modelPerms['${tn}']?.canAdd === 1" type="primary" plain icon="Plus" @click="openEditor('sub', null, '${tn}')">添加</el-button>
                <el-button v-if="modelPerms['${tn}']?.canEdit === 1" plain icon="Edit" :disabled="!hasSingleSelection('${tn}')" @click="editSelected('${tn}')">修改</el-button>
                <el-button v-if="modelPerms['${tn}']?.canDelete === 1" type="danger" plain icon="Delete" :disabled="!hasSelection('${tn}')" @click="removeSelected('${tn}')">删除</el-button>
                <el-button v-if="modelPerms['${tn}']?.canView === 1" plain icon="View" :disabled="!hasSingleSelection('${tn}')" @click="viewSelected('${tn}')">查看</el-button>
                <el-button v-if="modelPerms['${tn}']?.canImport === 1" plain icon="Upload" @click="ElMessage.info('请在模块列表页使用导入')">导入</el-button>
                <el-button v-if="modelPerms['${tn}']?.canExport === 1" plain icon="Download" @click="exportSubList('${tn}')">导出</el-button>
              </div>
            </div>
            <el-table v-loading="subState['${tn}']?.loading" :data="subState['${tn}']?.rows || []"
              style="width: 100%" border @selection-change="rows => onSubSelectionChange('${tn}', rows)">
              <el-table-column type="selection" width="48" align="center" />
              <el-table-column type="index" label="序号" width="55" align="center" />
${genTableColumnsHtml(sub.tableName, sub.columns, `() => loadSubList('${tn}')`)}
              <el-table-column label="操作" width="180" align="center" fixed="right">
                <template #default="{ row }">
                  <el-button v-if="modelPerms['${tn}']?.canEdit === 1" link type="primary" @click="openEditor('sub', row, '${tn}', 'edit')">修改</el-button>
                  <el-button v-if="modelPerms['${tn}']?.canView === 1" link type="primary" @click="openEditor('sub', row, '${tn}', 'view')">查看</el-button>
                  <el-button v-if="modelPerms['${tn}']?.canDelete === 1" link type="danger" @click="removeRow('${tn}', row.id, () => loadSubList('${tn}'))">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-pagination v-if="(subState['${tn}']?.total || 0) > 0" class="wb-pager"
              layout="total, prev, pager, next"
              :total="subState['${tn}'].total"
              v-model:current-page="subState['${tn}'].page"
              :page-size="subState['${tn}'].pageSize"
              @current-change="() => loadSubList('${tn}')" />
          </template>
        </div>`
}

function genSubPanels(config) {
  const subs = config.navSubModels || []
  const forms = genOneToOneFormsHtml(subs)
  const lists = subs.filter(s => !s.oneToOne).map(genListPanel).join('\n')
  return `${forms}
        ${lists}
        <el-empty v-if="activeNode && !isKnownNode(activeNode)" description="未找到对应子模块面板" :image-size="72" />`
}

function genNavItems(config, { singleSubMode }) {
  const groups = categoryGroups(config)
  if (groups.length) {
    return groups.map(g => {
      const gk = sq(g.key || '')
      const tabs = (g.tabs || []).map(t => {
        const key = String(t.tableName || t.key || '')
        if (!key) return ''
        return `            <div class="wb-nav-item" :class="{ active: activeNode === ${sq(key)} }" @click="selectNavNode(${sq(key)})">
              <span>${attrEsc(t.label || t.moduleName || '')}</span>
            </div>`
      }).join('\n')
      return `        <div class="wb-nav-group">
          <div class="wb-nav-group-title" :class="{ expanded: expandedGroups[${gk}] !== false }" @click="toggleGroup(${gk})">
            <span>${attrEsc(g.label || '')}</span>
            <span class="wb-nav-caret">{{ expandedGroups[${gk}] === false ? '▸' : '▾' }}</span>
          </div>
          <div v-show="expandedGroups[${gk}] !== false" class="wb-nav-group-body">
${tabs}
          </div>
        </div>`
    }).join('\n')
  }
  if (singleSubMode) return ''
  return (config.navSubModels || []).map(s => {
    const key = String(s.tableName || s.key || '')
    if (!key) return ''
    return `        <div class="wb-nav-item" :class="{ active: activeNode === ${sq(key)} }" @click="selectNavNode(${sq(key)})">
          <span>${attrEsc(s.moduleName || s.label || '')}</span>
        </div>`
  }).join('\n')
}

/** 子模块卡片分组门槛：子模块数量未超过该值时不分卡片组（覆盖工作台分类配置） */
const NAV_GROUP_THRESHOLD = 6

/** 生效的分类分组：仅当子模块数量超过 {@link NAV_GROUP_THRESHOLD} 个时才分组，否则扁平展示 */
function categoryGroups(config) {
  if ((config.navSubModels || []).length <= NAV_GROUP_THRESHOLD) return []
  return (config.categoryMeta || []).filter(g => (g.tabs || []).some(t => t.tableName || t.key))
}

function tabKeyOf(tab) {
  return String(tab?.tableName || tab?.key || '')
}

function initialCategoryKey(groups, node) {
  const current = String(node || '')
  for (const g of groups || []) {
    if ((g.tabs || []).some(t => tabKeyOf(t) === current)) return g.key || ''
  }
  return current
}

function genFlatTopTabPanes(config, { lrEnabled, singleSubMode }) {
  const panes = (singleSubMode ? [] : (config.navSubModels || [])).map(t => {
    const key = tabKeyOf(t)
    if (!key) return ''
    return `<el-tab-pane label="${attrEsc(t.label || t.moduleName || '')}" name="${attrEsc(key)}" />`
  }).filter(Boolean)
  const lr = config.leftRight || {}
  if (lrEnabled) panes.push(`<el-tab-pane label="${attrEsc(lr.leftModuleName || '列表')}" name="lr_panel" />`)
  if (singleSubMode) {
    const sub = (config.navSubModels || [])[0] || {}
    panes.push(`<el-tab-pane label="${attrEsc(sub.moduleName || '')}" name="single_sub" />`)
  }
  return panes.join('\n          ')
}

function genGroupedTopTabs(config, { hasTopHeader, lrEnabled, singleSubMode }) {
  const groups = categoryGroups(config)
  const lr = config.leftRight || {}
  const parentPanes = []
  if (!hasTopHeader) parentPanes.push('<el-tab-pane :label="mainModuleName" name="main" />')
  for (const g of groups) {
    parentPanes.push(`<el-tab-pane label="${attrEsc(g.label || '')}" name="${attrEsc(g.key || '')}" />`)
  }
  if (lrEnabled) parentPanes.push(`<el-tab-pane label="${attrEsc(lr.leftModuleName || '列表')}" name="lr_panel" />`)
  if (singleSubMode) {
    const sub = (config.navSubModels || [])[0] || {}
    parentPanes.push(`<el-tab-pane label="${attrEsc(sub.moduleName || '')}" name="single_sub" />`)
  }
  const childBlocks = groups.map(g => {
    const panes = (g.tabs || []).map(t => {
      const key = tabKeyOf(t)
      if (!key) return ''
      return `<el-tab-pane label="${attrEsc(t.label || t.moduleName || '')}" name="${attrEsc(key)}" />`
    }).filter(Boolean).join('\n            ')
    return `<el-tabs v-if="activeCategory === ${sq(g.key || '')}" v-model="activeNode" class="wb-top-child-tabs" @tab-change="selectNavNode">
            ${panes}
          </el-tabs>`
  }).join('\n          ')
  return `<el-tabs v-if="!soloMode" v-model="activeCategory" class="wb-top-tabs wb-top-parent-tabs" @tab-change="onParentTabChange">
          ${parentPanes.join('\n          ')}
        </el-tabs>
          ${childBlocks}`
}

function genAdvancedDrawer(config) {
  const blocks = (config.navSubModels || []).filter(s => !s.oneToOne).map(sub => {
    const tn = esc(sub.tableName)
    const fields = (sub.queryFields || []).map(f => `        <div class="wb-advanced-item">
          ${genQueryInput(f, `subState['${tn}'].query`)}
        </div>`).join('\n')
    return `      <div v-if="advancedTable === '${tn}'" class="wb-advanced-body">
${fields}
        <div class="wb-advanced-actions">
          <el-button type="primary" @click="runSubQuery('${tn}'); advancedVisible = false">查询</el-button>
          <el-button @click="resetSubQuery('${tn}')">重置</el-button>
        </div>
      </div>`
  }).join('\n')
  if (!blocks) return ''
  return `    <el-drawer v-model="advancedVisible" title="高级查询" direction="rtl" size="420px" destroy-on-close>
${blocks}
    </el-drawer>`
}

function leftListOpts(config, lrEnabled, singleSubMode) {
  const lr = config.leftRight || {}
  if (lrEnabled) {
    return {
      mode: 'left',
      title: lr.leftModuleName || '',
      tableName: lr.leftTableName || '',
      columns: lr.leftColumns || []
    }
  }
  const sub = (config.navSubModels || [])[0] || {}
  return {
    mode: 'sub',
    title: sub.moduleName || '',
    tableName: sub.tableName || '',
    subTableName: sub.tableName || '',
    columns: sub.columns || []
  }
}

function genHeaderHtml(config) {
  const rest = (config.infoFields || []).slice(1, 6)
  const items = rest.map(f => `          <div class="wb-info-item">
            <span class="wb-info-label">${attrEsc(f.columnComment || f.columnName)}：</span>
            <span class="wb-info-value">{{ ${cellExpr(config.mainTableName, f, 'mainRecord')} }}</span>
          </div>`).join('\n')
  return `<div v-if="!soloMode" class="wb-header">
      <div class="wb-header-bar">
        <div class="wb-header-title-text">{{ headerTitle }}</div>
        <div class="wb-header-fields">
${items}
        </div>
      </div>
    </div>`
}

function genTemplate(config, { hasTopHeader, hasLeftNav, hasTopNav, lrEnabled, singleSubMode }) {
  const lr = config.leftRight || {}
  const single = (config.navSubModels || [])[0] || {}
  const cardOpts = leftListOpts(config, lrEnabled, singleSubMode)

  let leftNav = ''
  if (hasLeftNav) {
    const listPanel = (lrEnabled || singleSubMode)
      ? `<div class="wb-left-list-panel">${genLeftListBlock(cardOpts)}</div>`
      : ''
    const mainTab = hasTopHeader
      ? ''
      : `<div class="wb-nav-item" :class="{ active: activeNode === 'main' }" @click="selectNavNode('main')">
          <span>{{ mainModuleName }}</span>
        </div>`
    leftNav = `
      <div v-if="!soloMode" class="wb-left-nav">
        ${mainTab}
        ${genNavItems(config, { singleSubMode })}
        ${listPanel}
      </div>`
  }

  let topTabs = ''
  if (hasTopNav) {
    if (categoryGroups(config).length) {
      topTabs = `
        ${genGroupedTopTabs(config, { hasTopHeader, lrEnabled, singleSubMode })}`
    } else {
      const mainPane = hasTopHeader ? '' : '<el-tab-pane :label="mainModuleName" name="main" />'
      topTabs = `
        <el-tabs v-if="!soloMode" v-model="activeNode" class="wb-top-tabs" @tab-change="selectNavNode">
          ${mainPane}
          ${genFlatTopTabPanes(config, { lrEnabled, singleSubMode })}
        </el-tabs>`
    }
  }

  let lrPanel = ''
  if (lrEnabled) {
    const splitLeft = !hasLeftNav
      ? `<div class="wb-lr-split"><div class="wb-lr-split-left">${genLeftListBlock(cardOpts)}</div><div class="wb-lr-split-right">`
      : ''
    const splitClose = !hasLeftNav ? `</div></div>` : ''
    const rightName = attrEsc(lr.rightModuleName || lr.leftModuleName || '详情')
    const rightTable = lr.rightTableName || ''
    const leftTable = lr.leftTableName || ''
    const rightTableHtml = rightTable
      ? `<template v-if="selectedLeftId">
            <el-table v-loading="rightLoading" :data="rightRows" style="width: 100%" border>
${genTableColumnsHtml(rightTable, lr.rightColumns)}
              <el-table-column label="操作" width="180" align="center" fixed="right">
                <template #default="{ row }">
                  <el-button v-if="modelPerms[${sq(rightTable)}]?.canEdit === 1" link type="primary" @click="openEditor('right', row, null, 'edit')">修改</el-button>
                  <el-button v-if="modelPerms[${sq(rightTable)}]?.canView === 1" link type="primary" @click="openEditor('right', row, null, 'view')">查看</el-button>
                  <el-button v-if="modelPerms[${sq(rightTable)}]?.canDelete === 1" link type="danger" @click="removeRow(${sq(rightTable)}, row.id, loadRightList)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-pagination v-if="rightTotal > 0" class="wb-pager" layout="total, prev, pager, next"
              :total="rightTotal" v-model:current-page="rightPage" :page-size="rightPageSize"
              @current-change="loadRightList" />
          </template>`
      : ''
    const leftDetailHtml = (!rightTable && leftTable)
      ? `<template v-if="selectedLeftId">
            <div class="wb-panel-head">
              <span>${attrEsc(lr.leftModuleName || '')}详情</span>
              <div class="wb-panel-actions">
                <el-button v-if="modelPerms[${sq(leftTable)}]?.canEdit === 1 && isFormReadOnly(${sq(leftTable)})" type="primary" size="small" @click="startEditForm(${sq(leftTable)})">修改</el-button>
                <template v-if="!isFormReadOnly(${sq(leftTable)})">
                  <el-button size="small" @click="cancelEditLeftDetail">取消</el-button>
                  <el-button v-if="modelPerms[${sq(leftTable)}]?.canEdit === 1" type="primary" size="small" :loading="leftDetailSaving" @click="saveLeftDetail">保存</el-button>
                </template>
              </div>
            </div>
            <el-form :model="leftDetailForm" label-width="160px" class="lc-table-form" :disabled="isFormReadOnly(${sq(leftTable)})">
              <el-row>
${genPcFormItemsHtml(leftTable, lr.leftModelId, lr.leftFormFields, 'leftDetailForm')}
              </el-row>
            </el-form>
          </template>`
      : ''
    const addBtn = rightTable
      ? `<el-button v-if="selectedLeftId && modelPerms[${sq(rightTable)}]?.canAdd === 1" type="primary" size="small" @click="openEditor('right', null)">添加</el-button>`
      : ''
    lrPanel = `
        <div v-show="activeNode === 'lr_panel'" class="wb-tab-content wb-lr-right">
          ${splitLeft}
          <div class="wb-lr-right-head">
            <span>${rightName}</span>
            ${addBtn}
          </div>
          ${rightTableHtml}
          ${leftDetailHtml}
          <el-empty v-if="!selectedLeftId" description="请在左侧选择一条数据" :image-size="72" />
          ${splitClose}
        </div>`
  }

  let singleSubPanel = ''
  if (singleSubMode) {
    const splitLeft = !hasLeftNav
      ? `<div class="wb-lr-split"><div class="wb-lr-split-left">${genLeftListBlock(cardOpts)}</div><div class="wb-lr-split-right">`
      : ''
    const splitClose = !hasLeftNav ? `</div></div>` : ''
    const tn = single.tableName || ''
    singleSubPanel = `
        <div v-show="activeNode === 'single_sub'" class="wb-tab-content">
          ${splitLeft}
          <el-empty v-if="!selectedLeftId" description="请在左侧选择一条数据" :image-size="72" />
          <template v-else>
            <div class="wb-panel-head">
              <span>${attrEsc(single.moduleName || '')}详情</span>
              <div class="wb-panel-actions">
                <el-button v-if="modelPerms[${sq(tn)}]?.canEdit === 1 && isFormReadOnly(${sq(tn)})" type="primary" size="small" @click="startEditForm(${sq(tn)})">修改</el-button>
                <template v-if="!isFormReadOnly(${sq(tn)})">
                  <el-button size="small" @click="cancelEditSingleDetail">取消</el-button>
                  <el-button v-if="modelPerms[${sq(tn)}]?.canEdit === 1" type="primary" size="small" :loading="singleDetailSaving" @click="saveSingleDetail">保存</el-button>
                </template>
              </div>
            </div>
            <el-form :model="singleDetailForm" label-width="160px" class="lc-table-form" :disabled="isFormReadOnly(${sq(tn)})">
              <el-row>
${genPcFormItemsHtml(tn, single.id, single.formFields, 'singleDetailForm')}
              </el-row>
            </el-form>
          </template>
          ${splitClose}
        </div>`
  }

  const header = hasTopHeader ? genHeaderHtml(config) : ''

  return `<template>
  <div class="wb-detail" :class="{ 'wb-solo': soloMode }">
    ${header}
    <div class="wb-body">
      ${leftNav}
      <div class="wb-content">
        ${topTabs}
        ${hasTopHeader ? '' : genMainFormPanel(config)}
        ${singleSubMode ? '' : genSubPanels(config)}
        ${lrPanel}
        ${singleSubPanel}
      </div>
    </div>

    ${genAdvancedDrawer(config)}

    <el-dialog v-model="formOpen" :title="formTitle" width="80%" align-center draggable append-to-body destroy-on-close class="form-dialog" :show-close="false" @close="handleFormDialogClose">
      <dynamic-renderer v-if="formOpen" :path="getFormPath()" :mode="formMode" :id="formId" @success="handleFormSuccess" @switch-mode="handleFormSwitchMode" />
    </el-dialog>
  </div>
</template>`
}

const UPLOAD_COMPONENT_TYPES = ['upload', 'image-upload', 'audio', 'video']

function genNormalizeBranches(entries) {
  return entries.map(({ tableName, fields }) => {
    const switches = (fields || []).filter(f => f.componentType === 'switch').map(f => `    {
      const v = form[${js(f.columnName)}]
      form[${js(f.columnName)}] = (v === true || v === 1 || v === '1') ? '1' : '0'
    }`).join('\n')
    const uploads = (fields || []).filter(f => UPLOAD_COMPONENT_TYPES.includes(f.componentType)).map(f => `    {
      const v = form[${js(f.columnName)}]
      if (typeof v === 'string' && v) {
        try { form[${js(f.columnName)}] = JSON.parse(v) } catch (e) { form[${js(f.columnName)}] = [] }
      } else if (!v) {
        form[${js(f.columnName)}] = []
      }
    }`).join('\n')
    const submitUploads = (fields || []).filter(f => UPLOAD_COMPONENT_TYPES.includes(f.componentType)).map(f => `    if (Array.isArray(form[${js(f.columnName)}])) form[${js(f.columnName)}] = JSON.stringify(form[${js(f.columnName)}])`).join('\n')
    return { tableName, switches, uploads, submitUploads }
  }).filter(b => b.switches || b.uploads || b.submitUploads)
}

function genSubOfFn(subs) {
  const branches = (subs || []).map(s => {
    const keys = [s.tableName, s.key, s.moduleName, s.label, s.id].filter(v => v != null && v !== '')
    const cond = [...new Set(keys.map(k => String(k)))].map(k => `k === ${js(k)}`).join(' || ')
    return `  if (${cond}) return { tableName: ${js(s.tableName)}, moduleName: ${js(s.moduleName || '')}, id: ${js(s.id != null ? s.id : '')}, oneToOne: ${s.oneToOne ? 'true' : 'false'}, listServiceCode: ${js(s.listServiceCode || '')}, linkMode: ${js(s.linkMode || '')}, relateFieldName: ${js(s.relateFieldName || '')}, fkColumnName: ${js(s.fkColumnName || '')} }`
  }).join('\n')
  return `function subOf(key) {
  const k = String(key || '')
${branches}
  return null
}`
}

function firstCategoryTabKey(groups) {
  for (const g of groups || []) {
    for (const t of g.tabs || []) {
      const key = String(t.tableName || t.key || '')
      if (key) return key
    }
  }
  return ''
}

function genGroupKeyFn(categoryMeta) {
  const lines = []
  for (const g of categoryMeta || []) {
    for (const t of g.tabs || []) {
      const keys = [t.tableName, t.key, t.moduleName, t.label].filter(v => v != null && v !== '')
      for (const k of keys) lines.push(`  if (k === ${js(k)}) return ${js(g.key || '')}`)
    }
  }
  return `function groupKeyOf(node) {
  const k = String(node || '')
${lines.join('\n')}
  return ''
}`
}

function genDisplayOptionLoads(pairs) {
  const seen = new Set()
  const lines = []
  for (const { tableName, field } of pairs) {
    if (!tableName || !field || !isSelectType(field.componentType)) continue
    const key = tableName + '.' + field.columnName
    if (seen.has(key)) continue
    seen.add(key)
    if (isTextOptionType(field)) {
      lines.push(`  fieldOptions[${js(key)}] = parseTextOptions(${js(field.options || '')})`)
      continue
    }
    const ct = field.componentType || ''
    lines.push(`  try {
    const data = await metadataStore.getCategoryTree(${js(tableName + '_' + field.columnName)}, appId.value)
    fieldOptions[${js(key)}] = ['select', 'radio', 'checkbox', 'checkbox-group', 'transfer', 'select-multiple'].includes(${js(ct)})
      ? ((data && data.length > 0 && data[0].children) ? data[0].children : (data || []))
      : (data || [])
  } catch (e) {
    fieldOptions[${js(key)}] = []
  }`)
  }
  return lines.join('\n')
}

function collectDisplayPairs(config, flags) {
  const pairs = []
  const push = (tableName, fields) => {
    for (const f of fields || []) pairs.push({ tableName, field: f })
  }
  push(config.mainTableName, config.infoFields)
  for (const sub of config.navSubModels || []) push(sub.tableName, sub.columns)
  const lr = config.leftRight || {}
  if (flags.lrEnabled) {
    push(lr.leftTableName, lr.leftColumns)
    push(lr.rightTableName, lr.rightColumns)
  }
  return pairs
}

function genScript(config, flags) {
  const { hasTopHeader, lrEnabled, singleSubMode } = flags
  const lr = config.leftRight || {}
  const subs = config.navSubModels || []
  const single = subs[0] || {}
  const formOptionFields = collectOneToOneOptionFields(subs)
  if (!hasTopHeader) formOptionFields.push(...collectOptionFields(config.mainTableName, config.mainFormFields))
  if (lrEnabled) formOptionFields.push(...collectOptionFields(lr.leftTableName, lr.leftFormFields))
  if (singleSubMode) formOptionFields.push(...collectOptionFields(single.tableName, single.formFields))
  const seenOptionRefs = new Set()
  const optionFields = formOptionFields.filter(o => {
    if (!o?.refName || seenOptionRefs.has(o.refName)) return false
    seenOptionRefs.add(o.refName)
    return true
  })
  const optionsInit = optionFields.map(o => `const ${o.refName} = ref([])`).join('\n')
  const loadFormOptionsLogic = optionFields.map(genOptionLoadSnippet).join('\n')
  const normalizeEntries = [
    { tableName: config.mainTableName, fields: config.mainFormFields },
    ...subs.map(s => ({ tableName: s.tableName, fields: s.formFields })),
    ...(lrEnabled ? [{ tableName: lr.leftTableName, fields: lr.leftFormFields }] : []),
    ...(singleSubMode ? [{ tableName: single.tableName, fields: single.formFields }] : [])
  ]
  const normalizeBranches = genNormalizeBranches(normalizeEntries)
  const loadBranches = normalizeBranches.map(b => `  if (tableName === ${js(b.tableName)}) {\n${b.switches}\n${b.uploads}\n  }`).join(' else ')
  const submitBranches = normalizeBranches.map(b => `  if (tableName === ${js(b.tableName)}) {\n${b.submitUploads}\n  }`).join(' else ')
  const permCalls = [
    ...subs.filter(s => s.id && s.tableName).map(s => `loadPermForModel(${js(s.id)}, ${js(s.tableName)})`),
    ...(lrEnabled && lr.leftModelId && lr.leftTableName ? [`loadPermForModel(${js(lr.leftModelId)}, ${js(lr.leftTableName)})`] : []),
    ...(lrEnabled && lr.rightModelId && lr.rightTableName ? [`loadPermForModel(${js(lr.rightModelId)}, ${js(lr.rightTableName)})`] : [])
  ]
  const subStateInit = subs.map(s => `subState[${js(s.tableName)}] = { rows: [], total: 0, page: 1, pageSize: 10, loading: false, saving: false, form: {}, query: {} }
subSelection[${js(s.tableName)}] = []`).join('\n')
  const groupInit = categoryGroups(config).map(g => `expandedGroups[${js(g.key || '')}] = true`).join('\n  ')
  const firstInfo = (config.infoFields || [])[0]
  const headerTitleExpr = firstInfo
    ? `cellText(${js(config.mainTableName)}, ${js(firstInfo.columnName)}, ${js(firstInfo.componentType || '')}, mainRecord.value)`
    : `''`
  const groups = categoryGroups(config)
  const categoryTab = firstCategoryTabKey(groups)
  const firstTab = groups.length
    ? categoryTab
    : String((subs[0] || {}).tableName || '')
  // 无顶部时有主模块页签，优先选中主模块；否则再选分类节点
  const defaultNode = !hasTopHeader
    ? `'main'`
    : (categoryTab
      ? js(categoryTab)
      : (singleSubMode ? `'single_sub'` : (firstTab ? js(firstTab) : (lrEnabled ? `'lr_panel'` : `'main'`))))
  const topGroups = flags.hasTopNav ? categoryGroups(config) : []
  const topCategoryMode = topGroups.length > 0
  const defaultNodeValue = defaultNode.replace(/^['"]|['"]$/g, '')
  const categoryScript = topCategoryMode
    ? `const categoryChildren = { ${topGroups.map(g => `${js(g.key || '')}: [${(g.tabs || []).map(tabKeyOf).filter(Boolean).map(k => js(k)).join(', ')}]`).join(', ')} }
const activeCategory = ref(${js(initialCategoryKey(topGroups, defaultNodeValue))})

function onParentTabChange(key) {
  const k = String(key || '')
  const children = categoryChildren[k] || []
  if (children.length) {
    const current = String(activeNode.value || '')
    selectNavNode(children.indexOf(current) >= 0 ? current : children[0])
    return
  }
  selectNavNode(k)
}

function syncActiveCategory() {
  const gk = groupKeyOf(activeNode.value)
  activeCategory.value = gk || String(activeNode.value || '')
}`
    : ''
  const syncCategoryCall = topCategoryMode ? '\n  syncActiveCategory()' : ''
  const displayLoads = genDisplayOptionLoads(collectDisplayPairs(config, flags))

  return `<script setup>
import { ref, computed, reactive, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Grid } from '@element-plus/icons-vue'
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
const workbenchName = '${esc(config.workbenchName)}'
const mainModuleName = '${esc(config.mainModuleName)}'
const mainTableName = '${esc(config.mainTableName)}'
const mainModelId = '${config.mainModelId != null ? config.mainModelId : ''}'
const hasTopHeader = ${hasTopHeader ? 'true' : 'false'}
const currentId = computed(() => props.id ?? route.query?.id ?? route.query?.mainId ?? route.params?.id)
${optionsInit}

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
const activeNode = ref(${defaultNode})
${categoryScript}
const mainRecord = ref({})
const mainForm = ref({})
const mainSaving = ref(false)
const lrEnabled = ${lrEnabled ? 'true' : 'false'}
const leftTableName = ${js(lr.leftTableName || '')}
const leftModuleName = ${js(lr.leftModuleName || '')}
const leftModelId = ${js(lr.leftModelId != null ? lr.leftModelId : '')}
const leftListServiceCode = ${js(lr.leftListServiceCode || '')}
const leftLinkMode = ${js(lr.leftLinkMode || '')}
const leftRelateFieldName = ${js(lr.leftRelateFieldName || '')}
const leftFkColumnName = ${js(lr.leftFkColumnName || '')}
const rightTableName = ${js(lr.rightTableName || '')}
const rightModuleName = ${js(lr.rightModuleName || '')}
const rightModelId = ${js(lr.rightModelId != null ? lr.rightModelId : '')}
const rightListServiceCode = ${js(lr.rightListServiceCode || '')}
const rightLinkMode = ${js(lr.rightLinkMode || '')}
const rightRelateFieldName = ${js(lr.rightRelateFieldName || '')}
const rightFkColumnName = ${js(lr.rightFkColumnName || '')}
const singleSubMode = ${singleSubMode ? 'true' : 'false'}
const singleSubTableName = ${js(singleSubMode ? (single.tableName || '') : '')}
const singleSubModuleName = ${js(singleSubMode ? (single.moduleName || '') : '')}
const singleSubListServiceCode = ${js(singleSubMode ? (single.listServiceCode || '') : '')}
const hasListCards = lrEnabled || singleSubMode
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
const advancedTable = ref('')

const headerTitle = computed(() => {
  const v = ${headerTitleExpr}
  if (v !== null && v !== undefined && v !== '' && v !== '—') return v
  return workbenchName || mainModuleName
})

const fieldOptions = reactive({})
${genSubOfFn(subs)}
${genGroupKeyFn(categoryGroups(config))}

function isKnownNode(key) {
  const k = String(key || '')
  if (!k) return false
  if (k === 'main' || k === 'lr_panel' || k === 'single_sub') return true
  return !!subOf(k)
}

function cellText(tableName, columnName, componentType, record) {
  if (!record) return '—'
  const raw = record[columnName]
  if (raw === null || raw === undefined || raw === '') return '—'
  if (SELECT_TYPES.includes(componentType)) {
    const label = getLabel(fieldOptions[String(tableName) + '.' + String(columnName)] || [], raw)
    return label == null || label === '' ? formatValue(raw) : label
  }
  return formatValue(raw)
}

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
  if (!tableName) return
  if (!hasPerm(tableName, 'canEdit')) {
    ElMessage.warning('没有修改权限')
    return
  }
  formModes[tableName] = 'edit'
}

async function cancelEditForm(tableName) {
  formModes[tableName] = 'view'
  const sub = subOf(tableName)
  if (sub?.oneToOne) await loadSubForm(tableName)
}

async function cancelEditMainForm() {
  formModes[mainTableName] = 'view'
  await loadMainRecord()
}

async function cancelEditLeftDetail() {
  if (leftTableName) formModes[leftTableName] = 'view'
  await loadLeftDetail()
}

async function cancelEditSingleDetail() {
  if (singleSubTableName) formModes[singleSubTableName] = 'view'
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
  await Promise.all([
    loadPermForModel(mainModelId, mainTableName),
    ${permCalls.join(',\n    ')}
  ])
}

function isReadOnly() {
  const sub = subOf(activeNode.value)
  if (sub?.oneToOne && sub.tableName) return isFormReadOnly(sub.tableName)
  if (activeNode.value === 'main') return isFormReadOnly(mainTableName)
  if (activeNode.value === 'lr_panel' && leftTableName) return isFormReadOnly(leftTableName)
  if (activeNode.value === 'single_sub' && singleSubTableName) return isFormReadOnly(singleSubTableName)
  return true
}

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
${displayLoads || '  // no display select fields'}
  await loadOneToOneFormOptions()
}

async function loadOneToOneFormOptions() {
${loadFormOptionsLogic || '  // no pc-form select fields'}
}

function normalizeLoadedForm(tableName, row) {
  const form = { ...(row || {}) }
  ${loadBranches || '// no switch/upload fields'}
  return form
}

function normalizeSubmitForm(tableName, row) {
  const form = { ...(row || {}) }
  ${submitBranches || '// no upload fields'}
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

${subStateInit}

function selectNavNode(key) {
  const next = resolveNodeKey(key)
  activeNode.value = next
  const gk = groupKeyOf(next)
  if (gk) expandedGroups[gk] = true${syncCategoryCall}
  refreshActivePanel()
}

function resolveNodeKey(raw) {
  if (!raw && raw !== 0) return defaultNodeKey()
  const key = String(raw)
  const sub = subOf(key)
  if (sub) return sub.tableName
  if (lrEnabled && (key === leftTableName || key === leftModuleName || key === 'lr_panel')) return 'lr_panel'
  if (singleSubMode && (key === singleSubTableName || key === singleSubModuleName || key === 'single_sub')) return 'single_sub'
  if (key === 'main') return 'main'
  return defaultNodeKey()
}

function defaultNodeKey() {
  return ${defaultNode}
}

function applyRouteNode() {
  const raw = queryNode.value
  if (!raw) {
    activeNode.value = defaultNodeKey()${syncCategoryCall}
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

/** 专用列表数据服务参数：mainId + 查询条件（不再走默认 /lowCode/data 列表） */
function buildListServiceParams(mainId, query) {
  if (!mainId) return null
  return { mainId, ...cleanQuery(query) }
}

/** 解析数据服务列表结果：AjaxResult.data 内为 TableDataInfo，兼容顶层 rows */
function normalizeServiceListResult(res) {
  if (!res) return { rows: [], total: 0 }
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

async function fetchListByService(serviceCode, params, page, pageSize) {
  if (!serviceCode) {
    console.warn('缺少 listServiceCode，跳过默认全表查询')
    return { rows: [], total: 0 }
  }
  if (!params || params.mainId == null || params.mainId === '') {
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
      mainForm.value = normalizeLoadedForm(mainTableName, res.data)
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
    const payload = normalizeSubmitForm(mainTableName, { ...mainForm.value, id: currentId.value })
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

function asSub(tableName) {
  return subOf(tableName)
}

async function loadSubList(tableName) {
  const sub = asSub(tableName)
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
    // 子模块列表必须按关联主模块过滤，只走专用数据服务，禁止 /lowCode/data/.../list
    const data = await fetchListByService(sub.listServiceCode, buildListServiceParams(currentId.value, state.query), state.page, state.pageSize)
    state.rows = data.rows
    state.total = data.total
  } catch (e) {
    console.error(e)
    state.rows = []
    state.total = 0
  } finally { state.loading = false }
}

async function loadSubForm(tableName) {
  const sub = asSub(tableName)
  if (!sub?.tableName) return
  const state = subState[sub.tableName]
  if (!state) return
  if (!currentId.value) {
    state.form = normalizeLoadedForm(sub.tableName, {})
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
        state.form = normalizeLoadedForm(sub.tableName, {})
        return
      }
      const res = await request({ url: '/lowCode/data/' + sub.tableName + '/' + relateId, method: 'get' })
      state.form = normalizeLoadedForm(sub.tableName, (res.code === 200 && res.data) ? res.data : {})
      return
    }
    const params = buildRelateQuery(sub.linkMode, sub.fkColumnName, sub.relateFieldName, currentId.value, mainTableName)
    const data = await fetchList(sub.tableName, params, 1, 1)
    state.form = normalizeLoadedForm(sub.tableName, data.rows[0] || {})
  } catch (e) {
    console.error(e)
    state.form = normalizeLoadedForm(sub.tableName, {})
  } finally { state.loading = false }
}

async function loadSubPanel(tableName) {
  const sub = asSub(tableName)
  if (!sub?.tableName) return
  if (!subState[sub.tableName]) {
    subState[sub.tableName] = {
      rows: [], total: 0, page: 1, pageSize: 10, loading: false, saving: false,
      form: {}, query: {}
    }
    subSelection[sub.tableName] = []
  }
  formModes[sub.tableName] = 'view'
  if (sub.oneToOne) await loadSubForm(sub.tableName)
  else await loadSubList(sub.tableName)
}

async function saveSubForm(tableName) {
  const sub = asSub(tableName)
  if (!sub?.tableName) return
  const state = subState[sub.tableName]
  if (!state) return
  const payload = normalizeSubmitForm(sub.tableName, state.form)
  const isNew = !payload.id
  if (isNew) {
    if (!hasPerm(sub.tableName, 'canAdd') && !hasPerm(sub.tableName, 'canEdit')) {
      ElMessage.warning('没有新增权限')
      return
    }
  } else if (!hasPerm(sub.tableName, 'canEdit')) {
    ElMessage.warning('没有修改权限')
    return
  }
  state.saving = true
  try {
    const method = isNew ? 'post' : 'put'
    if (isNew && sub.linkMode === 'fk' && sub.fkColumnName && currentId.value) {
      payload[sub.fkColumnName] = currentId.value
    }
    const res = await request({ url: '/lowCode/data/' + sub.tableName, method, data: payload })
    if (res.code === 200) {
      const entryId = payload.id || (res.data != null && typeof res.data === 'object' ? res.data.id : res.data)
      // 一对一新增：中间表关联（relation/reverse）需显式 bind，否则刷新后 loadSubForm 查不到
      if (isNew && entryId && currentId.value) {
        if (sub.linkMode === 'relation' && sub.relateFieldName) {
          try {
            await request({
              url: '/lowCode/data/relations/bind',
              method: 'post',
              data: {
                mainTable: mainTableName,
                mainId: currentId.value,
                fieldName: sub.relateFieldName,
                relateTable: sub.tableName,
                relateIds: [entryId]
              }
            })
          } catch (e) {
            console.error('绑定一对一关联失败:', e)
            ElMessage.warning('子模块已保存，但与主模块绑定失败')
          }
        } else if (sub.linkMode === 'reverse' && sub.relateFieldName) {
          try {
            await request({
              url: '/lowCode/data/relations/bind',
              method: 'post',
              data: {
                mainTable: sub.tableName,
                mainId: entryId,
                fieldName: sub.relateFieldName,
                relateTable: mainTableName,
                relateIds: [currentId.value]
              }
            })
          } catch (e) {
            console.error('绑定一对一反向关联失败:', e)
            ElMessage.warning('子模块已保存，但与主模块绑定失败')
          }
        }
      }
      ElMessage.success('保存成功')
      formModes[sub.tableName] = 'view'
      await loadSubForm(sub.tableName)
      await loadMainRecord()
    }
  } catch (e) { console.error(e) }
  finally { state.saving = false }
}

function runSubQuery(tableName) {
  const sub = asSub(tableName)
  if (!sub) return
  const state = subState[sub.tableName]
  if (state) state.page = 1
  loadSubList(sub.tableName)
}

function resetSubQuery(tableName) {
  const sub = asSub(tableName)
  if (!sub) return
  const state = subState[sub.tableName]
  if (state) {
    state.query = {}
    state.page = 1
  }
  loadSubList(sub.tableName)
}

function openAdvancedQuery(tableName) {
  advancedTable.value = tableName
  advancedVisible.value = true
}

function onSubSelectionChange(tableName, rows) {
  subSelection[tableName] = rows || []
}

function hasSingleSelection(tableName) {
  return (subSelection[tableName] || []).length === 1
}

function hasSelection(tableName) {
  return (subSelection[tableName] || []).length > 0
}

async function removeSelected(tableName) {
  const sub = asSub(tableName)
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
      await loadSubList(sub.tableName)
    }
  } catch (e) {
    if (e !== 'cancel') console.error(e)
  }
}

function editSelected(tableName) {
  const row = (subSelection[tableName] || [])[0]
  if (!row) return
  openEditor('sub', row, tableName, 'edit')
}

function viewSelected(tableName) {
  const row = (subSelection[tableName] || [])[0]
  if (!row) return
  openEditor('sub', row, tableName, 'view')
}

function exportSubList(tableName) {
  const sub = asSub(tableName)
  if (!sub?.tableName) return
  if (!hasPerm(sub.tableName, 'canExport')) {
    ElMessage.warning('没有导出权限')
    return
  }
  if (!sub.listServiceCode || !currentId.value) {
    ElMessage.warning('暂无可导出的关联数据')
    return
  }
  const state = subState[sub.tableName]
  const params = new URLSearchParams({
    ...buildListServiceParams(currentId.value, state?.query),
    pageNum: 1,
    pageSize: 10000
  })
  window.open('/api/lc/data-service/' + sub.listServiceCode + '?' + params.toString(), '_blank')
}

async function openDetailView(tableName, row) {
  if (!tableName || !row?.id) return
  const sub = subOf(tableName)
  if (sub) {
    openEditor('sub', row, sub.tableName, 'view')
    return
  }
  if (rightTableName === tableName) {
    openEditor('right', row, null, 'view')
    return
  }
  if (leftTableName === tableName) {
    openEditor('left', row, null, 'view')
    return
  }
  ElMessage.warning('没有查看权限')
}

async function loadLeftList() {
  const tableName = lrEnabled ? leftTableName : singleSubTableName
  const serviceCode = lrEnabled ? leftListServiceCode : singleSubListServiceCode
  if (!tableName) return
  if (!currentId.value) {
    leftRows.value = []
    leftTotal.value = 0
    return
  }
  leftLoading.value = true
  try {
    const data = await fetchListByService(serviceCode, buildListServiceParams(currentId.value, {}), leftPage.value, leftPageSize)
    leftRows.value = data.rows
    leftTotal.value = data.total
    // 当前就在左右列表/单子模块面板时，才自动选中第一条；否则保持分类节点选中
    const leftPanelActive = activeNode.value === 'lr_panel' || activeNode.value === 'single_sub'
    if (!selectedLeftId.value && data.rows.length && leftPanelActive) {
      onLeftRowClick(data.rows[0])
    }
  } catch (e) {
    console.error(e)
    leftRows.value = []
    leftTotal.value = 0
  } finally { leftLoading.value = false }
}

async function loadRightList() {
  if (!rightTableName || !selectedLeftId.value) {
    rightRows.value = []
    rightTotal.value = 0
    return
  }
  rightLoading.value = true
  try {
    const data = await fetchListByService(
      rightListServiceCode,
      buildListServiceParams(selectedLeftId.value, {}),
      rightPage.value,
      rightPageSize
    )
    rightRows.value = data.rows
    rightTotal.value = data.total
  } catch (e) {
    console.error(e)
    rightRows.value = []
    rightTotal.value = 0
  } finally { rightLoading.value = false }
}

async function loadLeftDetail() {
  if (!selectedLeftId.value || !leftTableName) {
    leftDetailForm.value = {}
    return
  }
  try {
    const res = await request({ url: '/lowCode/data/' + leftTableName + '/' + selectedLeftId.value, method: 'get' })
    leftDetailForm.value = (res.code === 200 && res.data) ? normalizeLoadedForm(leftTableName, res.data) : {}
  } catch (e) {
    console.error(e)
    leftDetailForm.value = {}
  }
}

async function loadSingleDetail() {
  if (!selectedLeftId.value || !singleSubTableName) {
    singleDetailForm.value = {}
    return
  }
  try {
    const res = await request({ url: '/lowCode/data/' + singleSubTableName + '/' + selectedLeftId.value, method: 'get' })
    singleDetailForm.value = (res.code === 200 && res.data) ? normalizeLoadedForm(singleSubTableName, res.data) : {}
  } catch (e) {
    console.error(e)
    singleDetailForm.value = {}
  }
}

async function saveLeftDetail() {
  if (!leftDetailForm.value?.id) return
  if (!hasPerm(leftTableName, 'canEdit')) {
    ElMessage.warning('没有修改权限')
    return
  }
  leftDetailSaving.value = true
  try {
    const payload = normalizeSubmitForm(leftTableName, leftDetailForm.value)
    const res = await request({ url: '/lowCode/data/' + leftTableName, method: 'put', data: payload })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      formModes[leftTableName] = 'view'
      await loadLeftList()
      await loadLeftDetail()
    }
  } catch (e) { console.error(e) }
  finally { leftDetailSaving.value = false }
}

async function saveSingleDetail() {
  if (!singleDetailForm.value?.id || !singleSubTableName) return
  if (!hasPerm(singleSubTableName, 'canEdit')) {
    ElMessage.warning('没有修改权限')
    return
  }
  singleDetailSaving.value = true
  try {
    const payload = normalizeSubmitForm(singleSubTableName, singleDetailForm.value)
    const res = await request({ url: '/lowCode/data/' + singleSubTableName, method: 'put', data: payload })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      formModes[singleSubTableName] = 'view'
      await loadLeftList()
      await loadSingleDetail()
    }
  } catch (e) { console.error(e) }
  finally { singleDetailSaving.value = false }
}

function onLeftRowClick(row) {
  selectedLeftId.value = row?.id
  if (lrEnabled && leftTableName) formModes[leftTableName] = 'view'
  if (singleSubTableName) formModes[singleSubTableName] = 'view'
  if (lrEnabled) {
    selectNavNode('lr_panel')
    rightPage.value = 1
    if (rightTableName) loadRightList()
    else loadLeftDetail()
  } else if (singleSubMode) {
    selectNavNode('single_sub')
    loadSingleDetail()
  }
}

function leftCardTagClass(v) {
  const s = v == null ? '' : String(v)
  if (/高|urgent|high/i.test(s)) return 'tag-high'
  if (/中|important|medium/i.test(s)) return 'tag-mid'
  if (/低|normal|low/i.test(s)) return 'tag-low'
  return 'tag-default'
}

function leftCardProgress(v) {
  const s = v == null ? '' : String(v)
  if (!s) return ''
  if (/%$/.test(s)) return s
  if (/^\\d+(\\.\\d+)?$/.test(s)) return s + '%'
  return s
}

async function removeLeftRow(row) {
  const id = row?.id
  if (!id) return
  const tableName = lrEnabled ? leftTableName : singleSubTableName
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

function openEditor(mode, row, tableNameArg, pageMode) {
  let tableName = ''
  let title = '编辑'
  const extra = { _panelMode: mode }
  const sub = mode === 'sub' ? subOf(tableNameArg) : null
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
      } else if (sub.linkMode === 'reverse' && sub.relateFieldName) {
        extra._reverseFieldName = sub.relateFieldName
        extra._reverseRelateTable = mainTableName
        extra._reverseRelateId = currentId.value
      }
    }
  } else if (mode === 'left') {
    tableName = leftTableName
    title = (row ? '修改' : '新增') + (leftModuleName || '')
    if (!row && currentId.value) {
      if (leftLinkMode === 'fk' && leftFkColumnName) {
        extra._fkColumn = leftFkColumnName
        extra._fkValue = currentId.value
      } else if (leftLinkMode === 'relation' && leftRelateFieldName) {
        extra._relateMainTable = mainTableName
        extra._relateMainId = currentId.value
        extra._relateFieldName = leftRelateFieldName
      } else if (leftLinkMode === 'reverse' && leftRelateFieldName) {
        extra._reverseFieldName = leftRelateFieldName
        extra._reverseRelateTable = mainTableName
        extra._reverseRelateId = currentId.value
      }
    }
  } else if (mode === 'right') {
    tableName = rightTableName
    title = (row ? '修改' : '新增') + (rightModuleName || '')
    if (!row && selectedLeftId.value) {
      if (rightLinkMode === 'fk' && rightFkColumnName) {
        extra._fkColumn = rightFkColumnName
        extra._fkValue = selectedLeftId.value
      } else if (rightLinkMode === 'relation' && rightRelateFieldName) {
        extra._relateMainTable = leftTableName
        extra._relateMainId = selectedLeftId.value
        extra._relateFieldName = rightRelateFieldName
      } else if (rightLinkMode === 'reverse' && rightRelateFieldName) {
        extra._reverseFieldName = rightRelateFieldName
        extra._reverseRelateTable = leftTableName
        extra._reverseRelateId = selectedLeftId.value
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
    const sub = subOf(ctx._subTableName)
    if (sub) await loadSubPanel(sub.tableName)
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
    // 反向：相关字段在子表，中间表 main=新建子记录，relate=当前父记录
    if (extra._reverseFieldName && extra._reverseRelateTable && extra._reverseRelateId) {
      try {
        await request({
          url: '/lowCode/data/relations/bind',
          method: 'post',
          data: {
            mainTable: tableName,
            mainId: entryId,
            fieldName: extra._reverseFieldName,
            relateTable: extra._reverseRelateTable,
            relateIds: [extra._reverseRelateId]
          }
        })
      } catch (e) {
        console.error('绑定反向关联失败:', e)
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
      if (rightTableName) loadRightList()
      else loadLeftDetail()
    }
    return
  }
  if (key === 'single_sub') {
    loadLeftList()
    if (selectedLeftId.value) loadSingleDetail()
    return
  }
  const sub = subOf(key)
  if (sub) loadSubPanel(sub.tableName)
}

watch(currentId, async () => {
  selectedLeftId.value = null
  await loadMainRecord()
  if (hasListCards) await loadLeftList()
  refreshActivePanel()
})

watch(queryNode, () => {
  applyRouteNode()
})

onMounted(async () => {
  ${groupInit || '// no groups'}
  await loadAllModelPermissions()
  await loadAllFieldOptions()
  await loadMainRecord()
  applyRouteNode()
  if (hasListCards) await loadLeftList()
  refreshActivePanel()
})
<\/script>`
}

function genStyle(hasLeftNav) {
  const leftNavCss = hasLeftNav
    ? `.wb-left-nav { width: 300px; min-width: 300px; background: #fff; border-radius: 8px; padding: 12px 10px;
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
`
    : ''

  return `<style scoped lang="scss">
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
${leftNavCss}.wb-left-list-head { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-bottom: 12px; }
.wb-left-list-title { display: flex; align-items: center; gap: 6px; font-size: 15px; font-weight: 600; color: #303133; min-width: 0; }
.wb-left-list-title span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.wb-left-cards { display: flex; flex-direction: column; gap: 10px; min-height: 80px; }
.wb-left-card { position: relative; background: #fff; border: 1px solid #ebeef5; border-radius: 4px; padding: 12px 88px 12px 14px; cursor: pointer; transition: all .2s;
  margin: 0 2px; box-shadow: 0 1px 4px rgba(0,0,0,.04); }
.wb-left-card:hover { border-color: #c6e2ff; }
.wb-left-card.active { background: #e6f4ff; border-color: #409eff; }
.wb-left-card-top { display: flex; align-items: flex-start; margin-bottom: 8px; }
.wb-left-card-title { flex: 1; min-width: 0; font-size: 14px; font-weight: 600; color: #303133; line-height: 1.4;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.wb-left-card-ops { position: absolute; top: 8px; right: 8px; z-index: 1; display: flex; align-items: center; }
.wb-left-card-ops .el-button { padding: 0 4px; height: 22px; }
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
.wb-top-parent-tabs { margin-bottom: 0; }
.wb-top-child-tabs { margin: 0 0 12px; padding: 0 8px; background: #f5f7fa; border-radius: 0 0 6px 6px; }
.wb-top-child-tabs :deep(.el-tabs__header) { margin-bottom: 0; }
.wb-top-child-tabs :deep(.el-tabs__nav-wrap::after) { display: none; }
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
.form-dialog {
  display: flex;
  flex-direction: column;
  height: 90vh;
}
.form-dialog :deep(.el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
  display: none;
}
.form-dialog :deep(.el-dialog__body) {
  padding: 0 !important;
  flex: 1;
  overflow: auto;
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
`
}
