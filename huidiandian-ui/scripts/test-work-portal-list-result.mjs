import { normalizePortalListResult } from '../src/utils/sfc-generator/builder/work-portal-list-result.js'
import assert from 'assert'

// 分页：AjaxResult.data 内嵌 TableDataInfo（含 msg:null）
const paged = normalizePortalListResult({
  code: 200,
  data: { total: 2, rows: [{ id: 1, title: 'A' }, { id: 2, title: 'B' }], code: 200, msg: null }
})
assert.strictEqual(paged.rows.length, 2)
assert.strictEqual(paged.total, 2)
assert.ok(paged.rows.every(r => r && typeof r === 'object'))

// 若误把 TableDataInfo 直接 v-for，会扫到 msg:null —— 归一化后不应出现
assert.ok(!paged.rows.includes(null))

// 数组直出
const list = normalizePortalListResult({ code: 200, data: [{ id: 1 }] })
assert.strictEqual(list.rows.length, 1)

// 空/异常
assert.deepStrictEqual(normalizePortalListResult(null), { rows: [], total: 0 })
assert.deepStrictEqual(normalizePortalListResult({ code: 200, data: { rows: [null, { id: 3 }], total: 1 } }).rows, [{ id: 3 }])

console.log('normalizePortalListResult ok')
