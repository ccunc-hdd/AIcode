import request from '@/utils/request'

// 查询数据同步配置列表
export function listConfig(query) {
  return request({
    url: '/lowCode/sync/config/list',
    method: 'get',
    params: query
  })
}

// 查询数据同步配置详细
export function getConfig(id) {
  return request({
    url: '/lowCode/sync/config/' + id,
    method: 'get'
  })
}

// 新增数据同步配置
export function addConfig(data) {
  return request({
    url: '/lowCode/sync/config',
    method: 'post',
    data: data
  })
}

// 修改数据同步配置
export function updateConfig(data) {
  return request({
    url: '/lowCode/sync/config',
    method: 'put',
    data: data
  })
}

// 删除数据同步配置
export function delConfig(id) {
  return request({
    url: '/lowCode/sync/config/' + id,
    method: 'delete'
  })
}

// 执行同步任务
export function executeSync(id) {
  return request({
    url: '/lowCode/sync/config/execute/' + id,
    method: 'post'
  })
}

// 查询数据同步日志列表
export function listLog(query) {
  return request({
    url: '/lowCode/sync/log/list',
    method: 'get',
    params: query
  })
}

// 获取数据库表列信息
export function getColumns(tableName) {
  return request({
    url: '/lowCode/sync/config/columns/' + tableName,
    method: 'get'
  })
}

// 获取源端字段列表
export function fetchSourceFields(data) {
  return request({
    url: '/lowCode/sync/config/fetchSourceFields',
    method: 'post',
    data: data
  })
}

// 删除数据同步日志
export function delLog(id) {
  return request({
    url: '/lowCode/sync/log/' + id,
    method: 'delete'
  })
}
