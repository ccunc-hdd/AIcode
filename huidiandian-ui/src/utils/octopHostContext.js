/**
 * Host → Octop companion context bus.
 * List selection / form open / route id publish here; AgentDrawer postMessages into the iframe.
 */

export const OCTOP_HOST_CONTEXT_EVENT = 'octop:host-context'
export const OCTOP_HOST_CONTEXT_MSG = 'octop:host-context'

/** @type {object|null} */
let currentContext = null

/**
 * @typedef {object} OctopHostContext
 * @property {string|number|null} [pageId]
 * @property {string} [pageCode]
 * @property {string} [pageName]
 * @property {string|number|null} [recordId]
 * @property {Array<string|number>} [recordIds]
 * @property {string} [recordSummary]
 * @property {object} [fields]
 * @property {'list-selection'|'form'|'route'|'manual'} [source]
 * @property {'single'|'batch'} [operationMode]
 * @property {number} [updatedAt]
 */

/** @returns {OctopHostContext|null} */
export function getOctopHostContext() {
  return currentContext
}

/** @param {OctopHostContext|null} ctx */
export function setOctopHostContext(ctx) {
  currentContext = ctx ? { ...ctx, updatedAt: Date.now() } : null
  if (typeof window !== 'undefined') {
    window.dispatchEvent(
      new CustomEvent(OCTOP_HOST_CONTEXT_EVENT, { detail: currentContext })
    )
  }
  return currentContext
}

export function clearOctopHostContext() {
  return setOctopHostContext(null)
}

/**
 * Publish list selection rows as host context.
 * @param {object[]} rows
 * @param {object} [meta]
 */
export function publishListSelection(rows, meta = {}) {
  const list = Array.isArray(rows) ? rows.filter(Boolean) : []
  if (!list.length) {
    setOctopHostContext({
      pageId: meta.pageId ?? null,
      pageCode: meta.pageCode || '',
      pageName: meta.pageName || '',
      recordId: null,
      recordIds: [],
      recordSummary: '',
      fields: undefined,
      source: 'list-selection',
      operationMode: undefined
    })
    return getOctopHostContext()
  }
  const primary = list[0]
  const ids = list.map((r) => r.id).filter((id) => id != null && id !== '')
  const mode = ids.length > 1 ? 'batch' : 'single'
  setOctopHostContext({
    pageId: meta.pageId ?? null,
    pageCode: meta.pageCode || '',
    pageName: meta.pageName || '',
    recordId: ids[0] ?? null,
    recordIds: ids,
    recordSummary: summarizeRow(primary),
    // Batch: only keep first-row fields as sample; single: full fields.
    fields: mode === 'single' ? pickRowFields(primary) : undefined,
    source: 'list-selection',
    operationMode: mode
  })
  return getOctopHostContext()
}

/**
 * Publish a single form/detail record.
 * @param {string|number|null} recordId
 * @param {object} [meta]
 */
export function publishFormRecord(recordId, meta = {}) {
  const id = recordId == null || recordId === '' ? null : recordId
  setOctopHostContext({
    pageId: meta.pageId ?? null,
    pageCode: meta.pageCode || '',
    pageName: meta.pageName || '',
    recordId: id,
    recordIds: id != null ? [id] : [],
    recordSummary: meta.recordSummary || (id != null ? `记录 #${id}` : ''),
    fields: meta.fields,
    source: meta.source || 'form',
    operationMode: id != null ? 'single' : undefined
  })
  return getOctopHostContext()
}

/** Prefer route query/params id when present. */
export function publishFromRoute(route, meta = {}) {
  if (!route) return null
  const q = route.query || {}
  const p = route.params || {}
  const id = q.id || q.dataId || q.recordId || p.id || null
  if (id == null || id === '') return null
  return publishFormRecord(id, {
    ...meta,
    pageId: meta.pageId ?? route.meta?.pageId ?? null,
    pageCode: meta.pageCode || route.meta?.pageCode || '',
    pageName: meta.pageName || route.meta?.title || '',
    source: 'route'
  })
}

function summarizeRow(row) {
  if (!row || typeof row !== 'object') return ''
  const candidates = [
    'title', 'name', 'work_name', 'workName', 'book_name', 'bookName',
    'script_name', 'scriptName', 'batch_name', 'batchName', 'label',
    'subject', 'code', 'work_title', 'workTitle'
  ]
  for (const key of candidates) {
    const v = row[key]
    if (v != null && String(v).trim()) {
      return String(v).trim().slice(0, 120)
    }
  }
  if (row.id != null) return `记录 #${row.id}`
  return ''
}

function pickRowFields(row) {
  if (!row || typeof row !== 'object') return undefined
  const out = {}
  const keys = Object.keys(row).slice(0, 24)
  for (const key of keys) {
    const v = row[key]
    if (v == null) continue
    if (typeof v === 'object') continue
    const s = String(v)
    if (s.length > 200) continue
    out[key] = s
  }
  return Object.keys(out).length ? out : undefined
}

/** @param {OctopHostContext|null|undefined} ctx */
export function resolveOperationMode(ctx) {
  if (!ctx) return null
  if (ctx.operationMode === 'batch' || ctx.operationMode === 'single') {
    return ctx.operationMode
  }
  const n =
    ctx.recordIds && ctx.recordIds.length
      ? ctx.recordIds.length
      : ctx.recordId != null
        ? 1
        : 0
  if (n > 1) return 'batch'
  if (n === 1) return 'single'
  return null
}

/** Text block for Octop composer prefill. */
export function formatHostContextPrefill(ctx) {
  if (!ctx || (ctx.recordId == null && !(ctx.recordIds && ctx.recordIds.length))) {
    return ''
  }
  const mode = resolveOperationMode(ctx) || 'single'
  const ids =
    ctx.recordIds && ctx.recordIds.length
      ? ctx.recordIds
      : ctx.recordId != null
        ? [ctx.recordId]
        : []

  if (mode === 'batch' && ids.length > 1) {
    const lines = ['【当前业务记录·批量】', '操作模式：批量']
    if (ctx.pageName) lines.push(`页面：${ctx.pageName}`)
    lines.push(
      `已选 ${ids.length} 条：${ids.slice(0, 12).join(', ')}${ids.length > 12 ? '…' : ''}`
    )
    if (ctx.recordSummary) lines.push(`首条摘要（仅样例）：${ctx.recordSummary}`)
    lines.push(
      '请按批量范围处理以上全部记录；确认写入时必须对全部已选 ID 生效，禁止只更新第一条，也不要新建。'
    )
    lines.push('')
    return lines.join('\n')
  }

  const lines = ['【当前业务记录·单条】', '操作模式：单条']
  if (ctx.pageName) lines.push(`页面：${ctx.pageName}`)
  if (ctx.recordId != null) lines.push(`记录ID：${ctx.recordId}`)
  if (ctx.recordSummary) lines.push(`标题/摘要：${ctx.recordSummary}`)
  if (ctx.fields && typeof ctx.fields === 'object') {
    const pairs = Object.entries(ctx.fields).slice(0, 10)
    if (pairs.length) {
      lines.push('字段：')
      for (const [k, v] of pairs) lines.push(`- ${k}: ${v}`)
    }
  }
  lines.push(
    '请基于以上单条记录修改内容；确认写入时只更新该条，不要新建，也不要波及其他行。'
  )
  lines.push('')
  return lines.join('\n')
}

/**
 * Post context into an Octop iframe.
 * @param {HTMLIFrameElement|null} iframe
 * @param {object|null} ctx
 * @param {string} [targetOrigin]
 */
export function postHostContextToIframe(iframe, ctx, targetOrigin = '*') {
  if (!iframe || !iframe.contentWindow) return false
  try {
    iframe.contentWindow.postMessage(
      { type: OCTOP_HOST_CONTEXT_MSG, context: ctx },
      targetOrigin || '*'
    )
    return true
  } catch (e) {
    return false
  }
}

/**
 * Best-effort scrape of current list selection / open form id from Vue 3 tree.
 * Works on already-published list SFCs without regenerating pages.
 * @param {object} [meta]
 * @returns {OctopHostContext|null}
 */
export function scrapeAndPublishPageContext(meta = {}) {
  if (typeof document === 'undefined') return getOctopHostContext()

  const fromForm = scrapeOpenFormRecord()
  if (fromForm) {
    return publishFormRecord(fromForm.id, {
      ...meta,
      recordSummary: fromForm.summary || meta.recordSummary,
      fields: fromForm.fields,
      source: 'form'
    })
  }

  const rows = scrapeTableSelectionRows()
  if (rows.length) {
    return publishListSelection(rows, meta)
  }

  return getOctopHostContext()
}

function scrapeTableSelectionRows() {
  const rows = []
  const tables = document.querySelectorAll('.el-table')
  for (const node of tables) {
    let inst = node.__vueParentComponent
    let depth = 0
    while (inst && depth < 12) {
      const exposed = inst.exposed || {}
      const proxy = inst.proxy || {}
      const setup = inst.setupState || {}
      const getter =
        exposed.getSelectionRows ||
        proxy.getSelectionRows ||
        setup.getSelectionRows
      if (typeof getter === 'function') {
        try {
          const selected = getter.call(exposed.getSelectionRows ? exposed : proxy) || []
          if (Array.isArray(selected) && selected.length) {
            return selected
          }
        } catch (e) {
          /* ignore */
        }
      }
      const selectedRows = unwrapRef(setup.selectedRows) || unwrapRef(proxy.selectedRows)
      if (Array.isArray(selectedRows) && selectedRows.length) {
        return selectedRows
      }
      const ids = unwrapRef(setup.ids) || unwrapRef(proxy.ids)
      const dataList = unwrapRef(setup.dataList) || unwrapRef(proxy.dataList)
      if (Array.isArray(ids) && ids.length && Array.isArray(dataList)) {
        const idset = new Set(ids.map((id) => String(id)))
        const matched = dataList.filter((r) => r && idset.has(String(r.id)))
        if (matched.length) return matched
      }
      inst = inst.parent
      depth += 1
    }
  }
  return rows
}

function scrapeOpenFormRecord() {
  const roots = document.querySelectorAll('.app-container, .dynamic-page-renderer, .el-dialog')
  const seen = new Set()
  for (const node of roots) {
    let inst = node.__vueParentComponent
    let depth = 0
    while (inst && depth < 16) {
      if (seen.has(inst)) break
      seen.add(inst)
      const setup = inst.setupState || {}
      const proxy = inst.proxy || {}
      const formOpen = unwrapRef(setup.formOpen) ?? unwrapRef(proxy.formOpen)
      const formId = unwrapRef(setup.formId) ?? unwrapRef(proxy.formId)
      const formMode = unwrapRef(setup.formMode) ?? unwrapRef(proxy.formMode)
      if (formOpen && formId != null && formId !== '' && formMode !== 'add') {
        const selectedRows = unwrapRef(setup.selectedRows) || []
        const hit = Array.isArray(selectedRows)
          ? selectedRows.find((r) => r && String(r.id) === String(formId))
          : null
        return {
          id: formId,
          summary: hit ? summarizeRow(hit) : `记录 #${formId}`,
          fields: hit ? pickRowFields(hit) : undefined
        }
      }
      inst = inst.parent
      depth += 1
    }
  }
  return null
}

function unwrapRef(value) {
  if (value == null) return value
  if (typeof value === 'object' && 'value' in value) return value.value
  return value
}
