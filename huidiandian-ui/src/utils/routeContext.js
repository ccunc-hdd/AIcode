export const TerminalType = {
  ADMIN: 'admin',
  PORTAL: 'portal',
  USER: 'user',
  DEV: 'dev'
}

/**
 * 解析 URL 中的 appKey（子应用标识）
 * /app/:appKey/xxx  => appKey
 * 其他              => null
 */
export function parseAppKey(path) {
  const match = path.match(/^\/app\/([^/]+)/)
  return match ? match[1] : null
}

/**
 * 从路径中解析出去掉 /app/:appKey 前缀后的 "规范路径"
 */
export function normalizeAppPath(path) {
  const m = path.match(/^\/app\/[^/]+(\/.*)?$/)
  return m ? (m[1] || '/') : path
}

/**
 * 根据规范路径推断终端类型
 */
export function inferTerminal(normalizedPath) {
  if (normalizedPath === '/portal' || normalizedPath.startsWith('/portal/')) return TerminalType.PORTAL
  if (normalizedPath === '/user-mode' || normalizedPath.startsWith('/user-mode/')) return TerminalType.USER
  if (normalizedPath === '/dev' || normalizedPath.startsWith('/dev/')) return TerminalType.DEV
  return null // 代表未从前缀强推断出，留给外部依赖当前上下文判断，兜底才是 admin
}

/**
 * 从路由 to 对象中解析完整的路由上下文
 * @returns {{ appKey: string|null, normalizedPath: string, terminal: string, isAppSubRoute: boolean }}
 */
export function parseRouteContext(to) {
  const appKey = parseAppKey(to.path)
  const normalizedPath = normalizeAppPath(to.path)
  const terminal = inferTerminal(normalizedPath)
  return { appKey, normalizedPath, terminal, isAppSubRoute: !!appKey }
}

/**
 * 判断当前 Vue Router 跳转是否陷入匹配失败 (404)
 */
export function isRouteNotFound(to) {
  if (to.matched.length === 0) return true
  return to.matched.some(r => r.path === '/:pathMatch(.*)*' || r.name === '404')
}
