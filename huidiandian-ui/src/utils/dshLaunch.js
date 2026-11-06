import useUserStore from '@/store/modules/user'
import { getToken } from '@/utils/auth'

/**
 * 应用开发跳转走 DSH SSO 适配器 GET /enter。
 * 适配器解析用户、签发票据并 302 到工作台。密钥留在适配器，不进前端包。
 * 业务系统标识取应用备注。
 *
 * 必须带上当前登录的 Admin-Token（query `token`）：跨域打开适配器时
 * Cookie / Authorization 不会自动带过去；适配器再把它写入中台 launch 的
 * platformTokens，MCP 调业务接口才有登录态。
 */

function resolveSsoBaseUrl() {
  const envUrl = String(import.meta.env.VITE_DSH_SSO_BASE_URL || '').trim()
  const raw = envUrl || (import.meta.env.DEV ? 'http://127.0.0.1:3090' : '/common/dsh')
  const trimmed = raw.replace(/\/+$/, '')
  if (trimmed.startsWith('http://') || trimmed.startsWith('https://')) {
    return trimmed
  }
  const prefix = trimmed.startsWith('/') ? trimmed : `/${trimmed}`
  return `${window.location.origin}${prefix}`
}

/**
 * 拼出 SSO 适配器进入地址。调用方负责把浏览器导航到该地址。
 * @param {{ appKey: string, appName?: string, remark?: string }} app
 * @returns {Promise<string>}
 */
export function launchAppDevWorkbench(app) {
  const baseUrl = resolveSsoBaseUrl()
  const remarkId = String(app?.remark || '').trim()
  const appKey = String(app?.appKey || '').trim()
  const systemId = /^[A-Za-z0-9_-]{1,64}$/.test(remarkId) ? remarkId : appKey

  if (!baseUrl) {
    return Promise.reject(new Error('未配置应用开发工作台 SSO 适配器（VITE_DSH_SSO_BASE_URL）'))
  }
  if (!appKey) {
    return Promise.reject(new Error('应用不存在或缺少应用标识'))
  }
  if (!/^[A-Za-z0-9_-]{1,64}$/.test(systemId)) {
    return Promise.reject(new Error('应用标识格式不正确'))
  }

  const userStore = useUserStore()
  const externalUserId = String(userStore.id || userStore.userId || "")
  if (!/^[A-Za-z0-9_-]{1,64}$/.test(externalUserId)) {
    return Promise.reject(new Error('请先登录后再打开应用开发工作台'))
  }

  const accessToken = String(getToken() || '').trim()
  if (!accessToken) {
    return Promise.reject(new Error('请先登录后再打开应用开发工作台（缺少访问令牌）'))
  }

  const params = new URLSearchParams({
    systemId,
    externalUserId,
    appKey,
    // 给适配器转发为 launch.platformTokens（Token 鉴权业务系统必需）
    token: accessToken,
    backUrl: `${window.location.origin}/app/${appKey}/index`
  })
  if (app.appName) {
    params.set('appName', app.appName)
  }
  const displayName = userStore.nickName || userStore.name
  if (displayName) {
    params.set('displayName', displayName)
  }
  return Promise.resolve(`${baseUrl}/enter?${params.toString()}`)
}

/**
 * AI工作台跳转走 DSH SSO 适配器 GET /enter。
 * 业务系统标识（systemId）直接使用子应用的 appKey。
 *
 * @param {{ appKey: string, appName?: string }} app
 * @returns {Promise<string>}
 */
export function launchAiWorkbench(app) {
  const baseUrl = resolveSsoBaseUrl()
  const appKey = String(app?.appKey || '').trim()
  const systemId = appKey

  if (!baseUrl) {
    return Promise.reject(new Error('未配置 AI 工作台 SSO 适配器（VITE_DSH_SSO_BASE_URL）'))
  }
  if (!appKey) {
    return Promise.reject(new Error('子应用不存在或缺少应用标识'))
  }
  if (!/^[A-Za-z0-9_-]{1,64}$/.test(systemId)) {
    return Promise.reject(new Error('子应用标识格式不正确'))
  }

  const userStore = useUserStore()
  const externalUserId = String(userStore.id || userStore.userId || "")
  if (!/^[A-Za-z0-9_-]{1,64}$/.test(externalUserId)) {
    return Promise.reject(new Error('请先登录后再打开 AI 工作台'))
  }

  const accessToken = String(getToken() || '').trim()
  if (!accessToken) {
    return Promise.reject(new Error('请先登录后再打开 AI 工作台（缺少访问令牌）'))
  }

  const params = new URLSearchParams({
    systemId,
    externalUserId,
    appKey,
    // 给适配器转发为 launch.platformTokens（Token 鉴权业务系统必需）
    token: accessToken,
    backUrl: `${window.location.origin}/app/${appKey}/index`
  })
  if (app?.appName) {
    params.set('appName', app.appName)
  }
  const displayName = userStore.nickName || userStore.name
  if (displayName) {
    params.set('displayName', displayName)
  }
  return Promise.resolve(`${baseUrl}/enter?${params.toString()}`)
}
