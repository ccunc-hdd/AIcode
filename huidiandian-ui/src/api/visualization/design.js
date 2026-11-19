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

// 编译页面代码
export function generatorPage(data) {
  return request({
    url: '/api/visualization/template/generator',
    method: 'post',
    data: data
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
