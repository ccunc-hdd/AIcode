import request from '@/utils/request'

// 查询微应用配额详情
export function getQuota(appId) {
  return request({
    url: '/system/quota/' + appId,
    method: 'get'
  })
}

// 修改微应用配额
export function updateQuota(data) {
  return request({
    url: '/system/quota',
    method: 'put',
    data: data
  })
}
