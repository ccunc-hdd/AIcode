import useUserStore from '@/store/modules/user'
import { getToken } from '@/utils/auth'

/**
 * AI工作台与应用开发跳转走 Octop SSO 适配器 GET /api/sso/enter。
 * 前端直接拼装参数并在浏览器中导航，不涉及后端和配置文件。
 *
 * 参数说明：
 * - systemId: 业务系统标识（子应用 appKey 或应用备注）
 * - userId / externalUserId: 当前业务系统用户唯一标识
 * - userName / displayName: 用户昵称或姓名
 * - ticket / token: 当前业务系统的登录凭证
 * - appKey: 目标子应用标识
 * - backUrl: 工作台退出或回跳地址
 */

function resolveSsoEnterUrl() {
  const envUrl = String(import.meta.env.VITE_OCTOP_SSO_URL || import.meta.env.VITE_OCTOP_SSO_BASE_URL || '').trim()
  if (envUrl) {
    const trimmed = envUrl.replace(/\/+$/, '')
    if (trimmed.endsWith('/enter')) return trimmed
    if (trimmed.endsWith('/sso')) return `${trimmed}/enter`
    return `${trimmed}/api/sso/enter`
  }
  // 默认直接直连 Octop SSO 适配器，无需改动任何后端代码与配置文件
  return import.meta.env.DEV ? 'http://127.0.0.1:8088/api/sso/enter' : `${window.location.origin}/api/sso/enter`
}

/**
 * 拼出应用开发工作台 SSO 适配器进入地址。调用方负责把浏览器导航到该地址。
 * @param {{ appKey: string, appName?: string, remark?: string }} app
 * @returns {Promise<string>}
 */
export function launchAppDevWorkbench(app) {
  const enterUrl = resolveSsoEnterUrl()
  const remarkId = String(app?.remark || '').trim()
  const appKey = String(app?.appKey || '').trim()
  const systemId = /^[A-Za-z0-9_-]{1,64}$/.test(remarkId) ? remarkId : appKey

  if (!enterUrl) {
    return Promise.reject(new Error('未配置应用开发工作台 SSO 适配器地址'))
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

  const displayName = userStore.nickName || userStore.name || ''
  const params = new URLSearchParams({
    systemId,
    userId: externalUserId,
    externalUserId,
    appKey,
    ticket: accessToken,
    token: accessToken,
    backUrl: `${window.location.origin}/app/${appKey}/index`
  })
  if (app.appName) {
    params.set('appName', app.appName)
  }
  if (displayName) {
    params.set('userName', displayName)
    params.set('displayName', displayName)
  }
  return Promise.resolve(`${enterUrl}?${params.toString()}`)
}

/**
 * AI工作台跳转走 Octop SSO 适配器 GET /api/sso/enter。
 * 业务系统标识（systemId）直接使用子应用的 appKey。
 *
 * @param {{ appKey: string, appName?: string }} app
 * @returns {Promise<string>}
 */
export function launchAiWorkbench(app) {
  const enterUrl = resolveSsoEnterUrl()
  const appKey = String(app?.appKey || '').trim()
  const systemId = appKey

  if (!enterUrl) {
    return Promise.reject(new Error('未配置 AI 工作台 SSO 适配器地址'))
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

  const displayName = userStore.nickName || userStore.name || ''
  const params = new URLSearchParams({
    systemId,
    userId: externalUserId,
    externalUserId,
    appKey,
    ticket: accessToken,
    token: accessToken,
    backUrl: `${window.location.origin}/app/${appKey}/index`
  })
  if (app?.appName) {
    params.set('appName', app.appName)
  }
  if (displayName) {
    params.set('userName', displayName)
    params.set('displayName', displayName)
  }
  return Promise.resolve(`${enterUrl}?${params.toString()}`)
}
