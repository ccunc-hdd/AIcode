import request from '@/utils/request'

export function getLcData(serviceCode, params = {}) {
  return request({
    url: `/api/lc/data-service/${serviceCode}`,
    method: 'post',
    data: params
  })
}