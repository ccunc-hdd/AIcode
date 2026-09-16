import request from '@/utils/request'

export function getRoleWorkPortalByRole(roleId) {
  return request({
    url: '/lowcode/roleWorkPortal/byRole/' + roleId,
    method: 'get'
  })
}

export function getRoleWorkPortalDefaults(roleId) {
  return request({
    url: '/lowcode/roleWorkPortal/defaults/' + roleId,
    method: 'get'
  })
}

export function saveRoleWorkPortal(data) {
  return request({
    url: '/lowcode/roleWorkPortal',
    method: 'post',
    data
  })
}

export function generateRoleWorkPortal(roleId, vueSource) {
  return request({
    url: '/lowcode/roleWorkPortal/generate/' + roleId,
    method: 'post',
    data: vueSource ? { vueSource } : {},
    timeout: 120000
  })
}

export function getRoleWorkPortalConfigJson(roleId) {
  return request({
    url: '/lowcode/roleWorkPortal/configJson/' + roleId,
    method: 'get'
  })
}
