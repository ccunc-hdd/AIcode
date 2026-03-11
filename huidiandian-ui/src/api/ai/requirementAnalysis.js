import request from '@/utils/request'

// 查询需求分析详情
export function getDetail() {
  return request({
    url: '/ai/requirementAnalysis/detail',
    method: 'get'
  })
}

// 修改需求分析
export function updateRecord(data) {
  return request({
    url: '/ai/requirementAnalysis',
    method: 'post',
    data: data
  })
}
