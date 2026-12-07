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
 * 归一化动态页面“注册键”：剥掉 /app/{appKey}、终端前缀（/user-mode|/portal|/dev）
 * 以及菜单目录段，只保留发布时登记的路由：
 *   /app/x/user-mode/<目录>/dynamic/a/b → /dynamic/a/b
 *   /app/x/mobile/dynamic/a/b           → /mobile/dynamic/a/b
 * 非动态页面（/register/:pageCode 等）沿用原有剥前缀口径，行为不变；幂等。
 */
export function toRegistryRoute(rawPath) {
  if (!rawPath || typeof rawPath !== 'string') return rawPath
  const path = rawPath.split('?')[0].split('#')[0]
  const mobileIndex = path.indexOf('/mobile/dynamic/')
  if (mobileIndex >= 0) return path.slice(mobileIndex).replace(/\/$/, '')
  const dynamicIndex = path.indexOf('/dynamic/')
  if (dynamicIndex >= 0) return path.slice(dynamicIndex).replace(/\/$/, '')
  let rest = path.replace(/^\/app\/[^/]+/, '')
  rest = rest.replace(/\/(dev|user-mode|portal)(\/|$)/, '$2')
  if (!rest.startsWith('/')) rest = '/' + rest
  return rest.replace(/\/$/, '') || '/'
}

/**
 * 判断当前 Vue Router 跳转是否陷入匹配失败 (404)
 */
export function isRouteNotFound(to) {
  if (to.matched.length === 0) return true
  return to.matched.some(r => r.path === '/:pathMatch(.*)*' || r.name === '404')
}

/**
 * 判断是否为登录页路径
 */
export function isLoginPagePath(path) {
  if (!path || typeof path !== 'string') return false
  const pure = path.split('?')[0].replace(/\/$/, '')
  return pure === '/login' || /^\/app\/[^/]+\/login$/.test(pure)
}

/**
 * 递归清洗并提取最终有效的业务重定向路径，杜绝登录页嵌套无限叠加
 * 例如: /app/203ld7/login?redirect=/app/203ld7/login?redirect=/app/203ld7/index => /app/203ld7/index
 */
export function getCleanRedirectTarget(toOrUrl) {
  if (!toOrUrl) return ''
  let raw = ''
  if (typeof toOrUrl === 'string') {
    raw = toOrUrl
  } else if (toOrUrl.query && toOrUrl.query.redirect) {
    raw = toOrUrl.query.redirect
  } else if (toOrUrl.fullPath) {
    if (isLoginPagePath(toOrUrl.path)) {
      return ''
    }
    raw = toOrUrl.fullPath
  }

  let current = raw
  let depth = 0
  while (current && depth < 10) {
    depth++
    const match = current.match(/[?&]redirect=([^&]+)/i)
    if (match) {
      try {
        current = decodeURIComponent(match[1])
      } catch {
        current = match[1]
      }
    } else {
      break
    }
  }

  if (isLoginPagePath(current)) {
    return ''
  }
  return current || ''
}

