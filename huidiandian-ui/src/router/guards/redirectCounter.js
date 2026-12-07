/** 路由重试计数（内存级，F5 刷新自动归零，避免 URL 中 _rd 不断累积） */
const MAX_REDIRECT_COUNT = 5
const counters = new Map()

export function bumpRedirect(path) {
  const key = path || '/'
  const next = (counters.get(key) || 0) + 1
  counters.set(key, next)
  return next
}

export function isRedirectExceeded(path) {
  return (counters.get(path || '/') || 0) > MAX_REDIRECT_COUNT
}

export function clearRedirect(path) {
  if (path) {
    counters.delete(path)
  } else {
    counters.clear()
  }
}

/** 剥离历史遗留的 URL 查询参数 _rd */
export function stripRdFromQuery(query) {
  if (!query || query._rd === undefined) {
    return query
  }
  const { _rd, ...rest } = query
  return rest
}
