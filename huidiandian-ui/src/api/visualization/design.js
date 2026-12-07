import request from '@/utils/request'

// 查询可视化设计模板列表
export function listTemplates(query) {
  return request({
    url: '/api/visualization/template/list',
    method: 'get',
    params: query
  })
}

// 获取模板详情
export function getTemplateDetail(id) {
  return request({
    url: '/api/visualization/template/info/' + id,
    method: 'get'
  })
}

// 保存模板
export function saveTemplate(data) {
  return request({
    url: '/api/visualization/template/save',
    method: 'post',
    data: data
  })
}

// 更新模板
export function updateTemplate(data) {
  return request({
    url: '/api/visualization/template/update',
    method: 'put',
    data: data
  })
}

// 删除模板
export function deleteTemplate(ids) {
  return request({
    url: '/api/visualization/template/delete/' + ids,
    method: 'delete'
  })
}

// 编译页面代码 (根据入参 DTO 保存并编译)
export function generatorPage(data) {
  return request({
    url: '/api/visualization/template/generator',
    method: 'post',
    data: data
  })
}

// 在线编译指定模板 (根据模板 ID 直接编译出 Vue 3 SFC 源码)
export function compileTemplate(id) {
  return request({
    url: '/api/visualization/template/compile/' + id,
    method: 'post'
  })
}

// 查询业务模型关联的物理字段
export function getModelColumns(moduleId, tableName) {
  return request({
    url: '/api/visualization/template/columns',
    method: 'get',
    params: { moduleId, tableName }
  })
}

// 查询可用组件列表
export function listComponents(type) {
  return request({
    url: '/api/visualization/component/all' + (type ? '/' + type : ''),
    method: 'get'
  })
}

// 查询模板历史发布版本
export function getTemplateVersions(id) {
  return request({
    url: '/api/visualization/template/versions/' + id,
    method: 'get'
  })
}

// 回退模板至历史发布版本
export function rollbackTemplateVersion(id, versionNum) {
  return request({
    url: '/api/visualization/template/rollback',
    method: 'post',
    data: { id, versionNum }
  })
}
