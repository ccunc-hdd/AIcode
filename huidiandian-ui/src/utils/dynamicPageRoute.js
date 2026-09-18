/**
 * 动态页路由模块段与路径构建。
 * 角色工作门户（pageCode 以 rwp_ 开头）发布固定为 /dynamic/role_portal/{pageCode}，
 * 不可用 modelTableName 覆盖，否则 registry 对不上导致预览失败。
 */

export function resolveDynamicModuleName(page = {}) {
  const pageCode = page && typeof page === 'object' ? page.pageCode : page
  if (typeof pageCode === 'string' && pageCode.startsWith('rwp_')) {
    return 'role_portal'
  }
  if (page && typeof page === 'object') {
    return page.modelTableName || page.pageCategory || 'common'
  }
  return 'common'
}

/**
 * @param {object} page { pageCode, modelTableName, pageCategory, terminalType }
 * @returns {string} 如 /dynamic/role_portal/rwp_xxx 或 /mobile/dynamic/...
 */
export function buildDynamicPageRoutePath(page = {}) {
  const moduleName = resolveDynamicModuleName(page)
  const pageCode = page.pageCode || ''
  let routePath = `/dynamic/${moduleName}/${pageCode}`
  if (page.terminalType === 'mobile') {
    routePath = `/mobile${routePath}`
  }
  return routePath
}
