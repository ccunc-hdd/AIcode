/**
 * 门户业务阶段列表：归一化数据服务返回值。
 * AjaxResult.success(TableDataInfo) => { code, data: { rows, total } }
 */
export function normalizePortalListResult(res) {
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
