import request from '@/utils/request'

// 查询大模型配置列表
export function listModelConfig(query) {
  return request({
    url: '/ai/modelConfig/list',
    method: 'get',
    params: query
  })
}

// 查询大模型配置详细
export function getModelConfig(id) {
  return request({
    url: '/ai/modelConfig/' + id,
    method: 'get'
  })
}

// 新增大模型配置
export function addModelConfig(data) {
  return request({
    url: '/ai/modelConfig',
    method: 'post',
    data: data
  })
}

// 修改大模型配置
export function updateModelConfig(data) {
  return request({
    url: '/ai/modelConfig',
    method: 'put',
    data: data
  })
}

// 删除大模型配置
export function delModelConfig(id) {
  return request({
    url: '/ai/modelConfig/' + id,
    method: 'delete'
  })
}
