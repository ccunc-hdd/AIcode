import { getToken } from '@/utils/auth'
import { parseRouteContext } from '@/utils/routeContext'
import { getLoginAppId } from '@/utils/appSession'
import useAppStore from '@/store/modules/app'
import usePermissionStore from '@/store/modules/permission'
import useUserStore from '@/store/modules/user'
import { isPathMatch } from '@/utils/validate'

const WHITE_LIST = ['/login', '/register', '/register/**', '/lowCode/preview/viewer', '/system/library/preview', '/lowCode/file/preview/**']

function isWhiteList(path) {
  if (WHITE_LIST.some(p => isPathMatch(p, path))) return true
  const match = path.match(/^\/app\/[^/]+(\/.*)$/)
  if (match) return WHITE_LIST.some(p => isPathMatch(p, match[1]))
  return false
}

function isPortalPath(path) {
  return path === '/portal' || path.startsWith('/portal/') || path.match(/^\/app\/[^/]+\/portal(\/.*)?$/)
}

export async function runContextGuard(to, from) {
  if (to.path.startsWith('/redirect/') || to.path === '/redirect') {
    return true
  }
  const parsed = parseRouteContext(to)
  const appKey = parsed.appKey
  const inferredTerminal = parsed.terminal

  const appStore = useAppStore()
  const boundAppId = getLoginAppId() || useUserStore().loginAppId

  // 0. 子应用账号误入主应用路径
  if (getToken() && boundAppId && !appKey && !isWhiteList(to.path) && !isPortalPath(to.path)) {
    // 动态页：自动补齐 /app/:appKey 前缀，避免 404 / 重定向空转
    if (/\/(mobile\/)?dynamic\//.test(to.path)) {
      return {
        path: `/app/${boundAppId}${to.path}`,
        query: to.query,
        hash: to.hash,
        replace: true
      }
    }
    return {
      name: '404',
      query: {
        reason: 'subAppAccessDenied',
        appKey: boundAppId,
        from: to.fullPath
      },
      replace: true
    }
  }

  // 0.1 session 中有 App-Id、但 URL 无前缀时（如 pageList 直链），同样补齐前缀
  const sessionAppIdHint = sessionStorage.getItem('App-Id')
  if (
    getToken() &&
    !boundAppId &&
    sessionAppIdHint &&
    !appKey &&
    /\/(mobile\/)?dynamic\//.test(to.path) &&
    !isWhiteList(to.path)
  ) {
    return {
      path: `/app/${sessionAppIdHint}${to.path}`,
      query: to.query,
      hash: to.hash,
      replace: true
    }
  }

  // 1. 静默前缀修补：如果原本在子应用，但访问的主应用路径没带前缀（可能是由于老系统绝对跳转缺陷），则贴心补齐它
  const isEscape = !to.path.startsWith('/app/') && !isWhiteList(to.path) && !isPortalPath(to.path)
  const fromSubApp = from.path.startsWith('/app/')
  if (appStore.appKey && isEscape && fromSubApp) {
     return { path: `/app/${appStore.appKey}${to.path}`, query: to.query, hash: to.hash, replace: true }
  }

  // 2. 白名单路径（如文件预览等）默认继承父级上下文；
  // 但 URL 显式带 /app/:appKey 时（如子应用登录页）必须同步 App-Id，
  // 否则匿名接口（验证码/系统标题）会注入 _MAIN_ 打到主库。
  if (isWhiteList(to.path)) {
    if (appKey) {
      const sessionAppId = sessionStorage.getItem('App-Id') || null
      if (appStore.appKey !== appKey || sessionAppId !== appKey) {
        appStore.setContext({
          appKey,
          terminal: inferredTerminal || appStore.terminal || 'admin'
        })
      }
    }
    return true
  }

  // 3. 上下文切换执行
  // 如果路径明确推断出了终端（如 /portal/*），则使用之；
  // 否则，如果当前处于隔离模式（portal/user/dev），则应当回归 admin，除非它是白名单路径。
  let terminal = inferredTerminal
  if (!terminal) {
    const isIsolated = ['portal', 'user', 'dev'].includes(appStore.terminal)
    terminal = isIsolated ? 'admin' : (appStore.terminal || 'admin')
  }

  const appKeyChanged = appStore.appKey !== appKey
  const terminalChanged = appStore.terminal !== terminal
  
  // 兜底校验：页面刷新后 Pinia 被重置为 null，此时可能无法察觉 SessionStorage 中仍遗留上个路由的脏数据
  const sessionAppId = sessionStorage.getItem('App-Id') || null
  const expectedAppKey = appKey || null
  const sessionDirty = sessionAppId !== expectedAppKey

  if (appKeyChanged || terminalChanged || sessionDirty) {
    // 只有 appKey 切换或 session 脏数据时才立即 reset 路由表。
    // terminal 切换不在此处 reset：Navbar.handleRoleSwitch 会提前调用 generateRoutes 完成路由注册，
    // 此处 reset 会清空已注册路由导致跳转后 404；routeGuard 的 generateRoutes 内置了 terminalId
    // 缓存，会自动在 terminal 不匹配时重新生成路由，无须在这里强制清除。
    if (appKeyChanged || sessionDirty) {
      usePermissionStore().resetState() // reset permissions cleanly
    }
    appStore.setContext({ appKey, terminal })
  }

  return true
}
