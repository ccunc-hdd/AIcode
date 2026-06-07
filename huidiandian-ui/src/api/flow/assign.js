import request from '@/utils/request'

// 分页查询 SQL 审核人配置列表
export function listSqlConfig(query) {
  return request({
    url: '/flow/assign/sqlConfig/list',
    method: 'get',
    params: query
  })
}

// 查询 SQL 审核人配置详情
export function getSqlConfig(id) {
  return request({
    url: '/flow/assign/sqlConfig/' + id,
    method: 'get'
  })
}

// 新增 SQL 审核人配置
export function addSqlConfig(data) {
  return request({
    url: '/flow/assign/sqlConfig',
    method: 'post',
    data: data
  })
}

// 修改 SQL 审核人配置
export function updateSqlConfig(data) {
  return request({
    url: '/flow/assign/sqlConfig',
    method: 'put',
    data: data
  })
}

// 删除 SQL 审核人配置
export function delSqlConfig(id) {
  return request({
    url: '/flow/assign/sqlConfig/' + id,
    method: 'delete'
  })
}
