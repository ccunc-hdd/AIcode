import useUserStore from '@/store/modules/user'
import { getToken } from '@/utils/auth'
import { getConfigKey } from '@/api/system/config'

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
 * - appName / systemName: 真实的子应用名称（绝不使用标识代替名称）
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
 * 解析子应用的真实名称（不要用子应用标识代替名称）
 * @param {string} appKey
 * @param {string} [rawAppName]
 * @returns {Promise<string>}
 */
async function resolveRealAppName(appKey, rawAppName) {
  const candidate = String(rawAppName || '').trim()
  if (candidate && candidate !== appKey) {
    return candidate
  }
  if (typeof window !== 'undefined' && window.sessionStorage) {
    const cached = window.sessionStorage.getItem(`app_name_${appKey}`) || window.sessionStorage.getItem('App-Name')
    if (cached && String(cached).trim() && String(cached).trim() !== appKey) {
      return String(cached).trim()
    }
  }

  // 1. 尝试从活动应用列表中精准查找
  try {
    const { listActiveApp } = await import('@/api/system/app')
    const res = await listActiveApp()
    const list = res?.data || res?.rows || []
    const target = list.find(item => item?.appKey === appKey)
    if (target?.appName && String(target.appName).trim() && String(target.appName).trim() !== appKey) {
      const realName = String(target.appName).trim()
      if (typeof window !== 'undefined' && window.sessionStorage) {
        window.sessionStorage.setItem(`app_name_${appKey}`, realName)
      }
      return realName
    }
  } catch (e) {
    // 忽略异常
  }

  // 2. 尝试从当前子应用的系统配置标题查询 (sys.index.title)
  try {
    const { getConfigKey } = await import('@/api/system/config')
    const res = await getConfigKey('sys.index.title')
    let titleVal = String(res?.msg || '').trim()
    if (titleVal && titleVal !== appKey) {
      titleVal = titleVal.replace(/^(若依|RuoYi)[-_—\s]*/i, '').trim() || titleVal
      if (typeof window !== 'undefined' && window.sessionStorage) {
        window.sessionStorage.setItem(`app_name_${appKey}`, titleVal)
      }
      return titleVal
    }
  } catch (e) {
    // 忽略异常
  }

  // 3. 尝试从页面侧边栏标题或 DOM 结构中提取
  try {
    if (typeof document !== 'undefined') {
      const sidebarTitle = document.querySelector('.sidebar-title')?.textContent?.trim()
      if (sidebarTitle && sidebarTitle !== appKey && !sidebarTitle.includes('若依') && sidebarTitle !== 'RuoYi') {
        return sidebarTitle
      }
    }
  } catch (e) {
    // 忽略异常
  }

  // 4. 尝试从当前页面标题或 settingsStore 提取
  try {
    if (typeof document !== 'undefined' && document.title) {
      const parts = document.title.split(/[-_—|]/).map(s => s.trim()).filter(Boolean)
      for (const part of parts) {
        if (part && part !== appKey && !part.includes('若依') && !part.includes('RuoYi') && part.length < 32) {
          return part
        }
      }
    }
  } catch (e) {
    // 忽略异常
  }

  return ''
}

/**
 * 把 DSH 返回的绝对地址的主机名换成当前浏览器访问的主机名。
 * 端口、路径、query 与 hash 保持不变，系统迁移 IP 或域名后无需改配置。
 * @param {string} raw DSH 返回的跳转地址
 * @returns {string}
 */
export function rebaseToCurrentHost(raw) {
  const text = String(raw || '').trim()
  if (!text) return text
  try {
    const target = new URL(text)
    target.hostname = window.location.hostname
    return target.toString()
  } catch {
    return text
  }
}

/**
 * 读取参数配置里的 DSH 基地址；未配置或读取失败时返回空串。
 * @returns {Promise<string>}
 */
export async function readDshLaunchBase() {
  try {
    const res = await getConfigKey('dsh.launch.baseUrl')
    return String(res?.msg ?? res?.data ?? '').trim()
  } catch {
    return ''
  }
}

/**
 * 用参数配置的 DSH 基地址重写跳转地址；未配置时跟随当前访问主机名。
 * 配置只接受 http(s):// 或 // 开头的绝对基地址，其余（含纯路径）按未配置处理。
 * @param {string} raw DSH 返回的跳转地址
 * @param {string} base 参数配置 dsh.launch.baseUrl 的值
 * @returns {string}
 */
export function applyDshBaseUrl(raw, base) {
  const text = String(raw || '').trim()
  if (!text) return text
  let target
  try {
    target = new URL(text)
  } catch {
    return text
  }
  const configured = String(base || '').trim()
  let baseUrl
  if (configured !== '') {
    const absolute = configured.startsWith('//') ? `${window.location.protocol}${configured}` : configured
    try {
      baseUrl = new URL(absolute)
    } catch {
      baseUrl = undefined
    }
    if (baseUrl !== undefined && !/^https?:$/.test(baseUrl.protocol)) {
      baseUrl = undefined
    }
  }
  if (baseUrl === undefined) {
    return rebaseToCurrentHost(text)
  }
  target.protocol = baseUrl.protocol
  target.hostname = baseUrl.hostname
  target.port = baseUrl.port
  const prefix = baseUrl.pathname.replace(/\/+$/, '')
  if (prefix !== '') target.pathname = `${prefix}${target.pathname}`
  return target.toString()
}

/**
 * 拼出应用开发工作台 SSO 适配器进入地址。调用方负责把浏览器导航到该地址。
 * @param {{ appKey: string, appName?: string, remark?: string }} app
 * @returns {Promise<string>}
 */
export async function launchAppDevWorkbench(app) {
  const enterUrl = resolveSsoEnterUrl()
  const remarkId = String(app?.remark || '').trim()
  const appKey = String(app?.appKey || '').trim()
  const systemId = /^[A-Za-z0-9_-]{1,64}$/.test(remarkId) ? remarkId : appKey

  if (!enterUrl) {
    throw new Error('未配置应用开发工作台 SSO 适配器地址')
  }
  if (!appKey) {
    throw new Error('应用不存在或缺少应用标识')
  }
  if (!/^[A-Za-z0-9_-]{1,64}$/.test(systemId)) {
    throw new Error('应用标识格式不正确')
  }

  const userStore = useUserStore()
  const externalUserId = String(userStore.id || userStore.userId || "")
  if (!/^[A-Za-z0-9_-]{1,64}$/.test(externalUserId)) {
    throw new Error('请先登录后再打开应用开发工作台')
  }

  const accessToken = String(getToken() || '').trim()
  if (!accessToken) {
    throw new Error('请先登录后再打开应用开发工作台（缺少访问令牌）')
  }

  const displayName = userStore.nickName || userStore.name || ''
  const realAppName = await resolveRealAppName(appKey, app?.appName)

  const params = new URLSearchParams({
    systemId,
    userId: externalUserId,
    externalUserId,
    appKey,
    ticket: accessToken,
    token: accessToken,
    backUrl: `${window.location.origin}/app/${appKey}/index`
  })

  // 必须带上真实的子应用名称，坚决不用标识代替名称
  if (realAppName) {
    params.set('appName', realAppName)
    params.set('systemName', realAppName)
  }
  if (displayName) {
    params.set('userName', displayName)
    params.set('displayName', displayName)
  }
  return `${enterUrl}?${params.toString()}`
}

/**
 * AI工作台跳转走 Octop SSO 适配器 GET /api/sso/enter。
 * 业务系统标识（systemId）直接使用子应用的 appKey。
 *
 * @param {{ appKey: string, appName?: string }} app
 * @returns {Promise<string>}
 */
export async function launchAiWorkbench(app) {
  const enterUrl = resolveSsoEnterUrl()
  const appKey = String(app?.appKey || '').trim()
  const systemId = appKey

  if (!enterUrl) {
    throw new Error('未配置 AI 工作台 SSO 适配器地址')
  }
  if (!appKey) {
    throw new Error('子应用不存在或缺少应用标识')
  }
  if (!/^[A-Za-z0-9_-]{1,64}$/.test(systemId)) {
    throw new Error('子应用标识格式不正确')
  }

  const userStore = useUserStore()
  const externalUserId = String(userStore.id || userStore.userId || "")
  if (!/^[A-Za-z0-9_-]{1,64}$/.test(externalUserId)) {
    throw new Error('请先登录后再打开 AI 工作台')
  }

  const accessToken = String(getToken() || '').trim()
  if (!accessToken) {
    throw new Error('请先登录后再打开 AI 工作台（缺少访问令牌）')
  }

  const displayName = userStore.nickName || userStore.name || ''
  const realAppName = await resolveRealAppName(appKey, app?.appName)

  const params = new URLSearchParams({
    systemId,
    userId: externalUserId,
    externalUserId,
    appKey,
    ticket: accessToken,
    token: accessToken,
    backUrl: `${window.location.origin}/app/${appKey}/index`
  })

  // 必须带上真实的子应用名称，坚决不用标识代替名称
  if (realAppName) {
    params.set('appName', realAppName)
    params.set('systemName', realAppName)
  }
  if (displayName) {
    params.set('userName', displayName)
    params.set('displayName', displayName)
  }
  return `${enterUrl}?${params.toString()}`
}
