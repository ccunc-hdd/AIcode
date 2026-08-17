import request from '@/utils/request'

// 查询微应用列表
export function listApp(query) {
  return request({
    url: '/system/app/list',
    method: 'get',
    params: query
  })
}

// 查询处于正常状态的应用列表 (用于登录页)
export function listActiveApp() {
  return request({
    url: '/system/app/active/list',
    method: 'get'
  })
}

// 查询微应用详细
export function getApp(appId) {
  return request({
    url: '/system/app/' + appId,
    method: 'get'
  })
}

// 新增微应用
export function addApp(data) {
  return request({
    url: '/system/app',
    method: 'post',
    data: data
  })
}

// 复制微应用
export function copyApp(appId, data) {
  return request({
    url: '/system/app/copy/' + appId,
    method: 'post',
    data: data
  })
}

// 修改微应用
export function updateApp(data) {
  return request({
    url: '/system/app',
    method: 'put',
    data: data
  })
}

// 删除微应用
export function delApp(appId) {
  return request({
    url: '/system/app/' + appId,
    method: 'delete'
  })
}
