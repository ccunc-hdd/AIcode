const LOGIN_APP_ID_KEY = 'Login-App-Id'

/** 登录会话绑定的子应用 appKey（与当前浏览上下文 App-Id 解耦） */
export function getLoginAppId() {
  return sessionStorage.getItem(LOGIN_APP_ID_KEY) || ''
}

export function setLoginAppId(appKey) {
  if (appKey) {
    sessionStorage.setItem(LOGIN_APP_ID_KEY, appKey)
  } else {
    sessionStorage.removeItem(LOGIN_APP_ID_KEY)
  }
}

export function clearLoginAppId() {
  sessionStorage.removeItem(LOGIN_APP_ID_KEY)
}

/** 子应用用户误入主应用路径时，补全 /app/:appKey 前缀 */
export function toBoundAppPath(appKey, path) {
  if (!appKey) {
    return path
  }
  if (!path || path === '/') {
    return `/app/${appKey}/index`
  }
  if (path.startsWith('/app/')) {
    return path
  }
  return `/app/${appKey}${path.startsWith('/') ? '' : '/'}${path}`
}
