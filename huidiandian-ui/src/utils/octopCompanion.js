// 【占位符说明】本文件中的服务器地址、密钥、Token 与密码均为模拟占位值，非真实可用凭据，部署时请自行配置
/**
 * Build Octop companion (SSO enter + embed) URLs for side-drawer chat.
 *
 * Env (optional):
 *   VITE_OCTOP_BASE_URL                 e.g. http://YOUR_SERVER_IP:8088
 *   VITE_OCTOP_SYSTEM_ID                business system id
 *   VITE_OCTOP_SYSTEM_NAME              display name
 *   VITE_OCTOP_AGENT_UTILIZATION        agent id for 数据利用专家
 */

export const DEFAULT_UTILIZATION_AGENT_ID = 'SJXBC0'

export function getOctopBaseUrl() {
  const fromEnv = String(import.meta.env.VITE_OCTOP_BASE_URL || '').replace(/\/+$/, '')
  if (fromEnv) return fromEnv
  if (import.meta.env.DEV) return 'http://127.0.0.1:8088'
  // production: Octop listens on :8088 on the same host by default
  if (typeof window !== 'undefined' && window.location?.hostname) {
    return `${window.location.protocol}//${window.location.hostname}:8088`
  }
  return ''
}

export function getOctopSystemId() {
  const fromEnv = String(import.meta.env.VITE_OCTOP_SYSTEM_ID || '').trim()
  if (fromEnv) return fromEnv
  if (typeof sessionStorage !== 'undefined') {
    return String(sessionStorage.getItem('App-Id') || sessionStorage.getItem('appKey') || 'huidiandian').trim()
  }
  return 'huidiandian'
}

export function getOctopSystemName() {
  const fromEnv = String(import.meta.env.VITE_OCTOP_SYSTEM_NAME || '').trim()
  if (fromEnv) return fromEnv
  if (typeof sessionStorage !== 'undefined') {
    const cached = String(sessionStorage.getItem('App-Name') || '').trim()
    if (cached) return cached
  }
  return '慧点点'
}

export function resolveUtilizationAgentId() {
  return String(import.meta.env.VITE_OCTOP_AGENT_UTILIZATION || DEFAULT_UTILIZATION_AGENT_ID).trim()
}

/**
 * @param {object} opts
 * @param {string} opts.agentId
 * @param {string|number} opts.externalUserId
 * @param {string} [opts.displayName]
 * @param {string} [opts.backUrl]
 * @param {string} [opts.token]
 * @returns {string}
 */
export function buildOctopEnterUrl({
  agentId,
  externalUserId,
  displayName,
  backUrl,
  token,
}) {
  const base = getOctopBaseUrl()
  if (!base) {
    throw new Error('VITE_OCTOP_BASE_URL is not configured')
  }
  const cleanAgent = String(agentId || '').trim()
  if (!cleanAgent) {
    throw new Error('Octop agentId is empty')
  }
  const uid = String(externalUserId ?? '').trim() || 'anonymous'
  const params = new URLSearchParams()
  params.set('systemId', getOctopSystemId())
  params.set('systemName', getOctopSystemName())
  params.set('agentId', cleanAgent)
  params.set('embed', 'true')
  params.set('externalUserId', uid)
  params.set('userId', uid)
  params.set('displayName', String(displayName || uid).trim() || uid)
  if (backUrl) {
    params.set('backUrl', backUrl)
  }
  if (token) {
    params.set('token', token)
    params.set('ticket', token)
  }
  return `${base}/api/sso/enter?${params.toString()}`
}
