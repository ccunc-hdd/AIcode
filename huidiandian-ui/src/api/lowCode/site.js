import request from '@/utils/request'

// 查询站点列表
export function listSite(query) {
  return request({
    url: '/lowcode/site/list',
    method: 'get',
    params: query
  })
}

// 站点可选模块（业务表含 unit_id 字段、可按单位过滤数据的模型）
export function listSiteModelOptions() {
  return request({
    url: '/lowcode/site/modelOptions',
    method: 'get'
  })
}

// 查询站点详情
export function getSite(id) {
  return request({
    url: '/lowcode/site/' + id,
    method: 'get'
  })
}

// 新增站点
export function addSite(data) {
  return request({
    url: '/lowcode/site',
    method: 'post',
    data: data
  })
}

// 修改站点
export function updateSite(data) {
  return request({
    url: '/lowcode/site',
    method: 'put',
    data: data
  })
}

// 删除站点
export function delSite(ids) {
  return request({
    url: '/lowcode/site/' + ids,
    method: 'delete'
  })
}

// 一键生成站点页面与数据服务（逐页编译发布，单页约 10-30 秒，需放宽超时）
export function generateSite(id) {
  return request({
    url: '/lowcode/site/generate/' + id,
    method: 'post',
    timeout: 900000
  })
}
