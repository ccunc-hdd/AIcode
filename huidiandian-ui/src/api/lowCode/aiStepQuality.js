import request from '@/utils/request'

// 质量遥测明细分页
export function listAiStepQuality(query) {
  return request({
    url: '/lowcode/aiStepQuality/list',
    method: 'get',
    params: query
  })
}

// 按 step/model/prompt_version 聚合
export function aggregateAiStepQuality(query) {
  return request({
    url: '/lowcode/aiStepQuality/aggregate',
    method: 'get',
    params: query
  })
}
