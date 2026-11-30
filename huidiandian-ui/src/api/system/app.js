import request from '@/utils/request'

// 查询微应用列表
export function listApp(query) {
  return request({
    url: '/system/app/list',
    method: 'get',
    params: query
  })
}

// 查询全部微应用列表
export function listAllApp(query) {
  return request({
    url: '/system/app/list/all',
    method: 'get',
    params: query
  })
}

// 查询处于正常状态的应用列表 (用于登录页及应用上下文解析，强制查主库)
export function listActiveApp() {
  return request({
    url: '/system/app/active/list',
    method: 'get',
    headers: { 'X-App-Id': '_MAIN_' }
  })
}

// 查询微应用详细
export function getApp(appId) {
  return request({
    url: '/system/app/' + appId,
    method: 'get'
  })
}

// 查询应用开发（DeepSeek Harness 工作台）跳转地址
export function getAppDevUrl(appId) {
  return request({
    url: '/system/app/' + appId + '/dev-url',
    method: 'get',
    headers: { ignoreGlobalError: true }
  })
}

// 查询 AI 开发（Octop 工作台）跳转地址
// 失败提示由调用方弹窗展示，这里关闭全局提示避免重复弹出
export function getAppAiDevUrl(appId) {
  return request({
    url: '/system/app/' + appId + '/ai-dev-url',
    method: 'get',
    // 强制使用平台主库：应用列表页可能残留 sessionStorage 的 App-Id，避免切到子库查不到 sys_app
    headers: { ignoreGlobalError: true, 'X-App-Id': '_MAIN_' }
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

// 修改应用所有者
export function changeAppOwner(data) {
  return request({
    url: '/system/app/owner',
    method: 'put',
    data: data
  })
}

// 修改应用负责人
export function changeAppManager(data) {
  return request({
    url: '/system/app/manager',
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

// 导出应用（下载包含数据库与前端文件夹的压缩包）
export function exportApp(appId) {
  return request({
    url: '/system/app/export/' + appId,
    method: 'get',
    responseType: 'blob'
  })
}

// 导入应用预检
export function preCheckImportApp(data) {
  return request({
    url: '/system/app/import/pre-check',
    method: 'post',
    data: data,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 导入应用（上传应用压缩包，支持 importMode: DIRECT / OVERWRITE / CREATE_NEW）
export function importApp(data, importMode) {
  return request({
    url: '/system/app/import' + (importMode ? ('?importMode=' + encodeURIComponent(importMode)) : ''),
    method: 'post',
    data: data,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
