import request from '@/utils/request'

// 查询页面列表
export function listPage(query) {
  return request({
    url: '/api/lc/page/list',
    method: 'get',
    params: query
  })
}

// 获取页面详情
export function getPage(id) {
  return request({
    url: `/api/lc/page/detail`,
    method: 'get',
    params: { id }
  })
}

// 根据路径获取页面详情
export function getPageByPath(pagePath) {
  return request({
    url: `/api/lc/page/detailByPath`,
    method: 'get',
    params: { pagePath }
  })
}

// 新增页面
export function addPage(data) {
  return request({
    url: '/api/lc/page/save',
    method: 'post',
    data: data
  })
}

// 修改页面
export function updatePage(data) {
  return request({
    url: '/api/lc/page/update',
    method: 'put',
    data: data
  })
}

// 删除页面
export function delPage(ids) {
  return request({
    url: `/api/lc/page/delete`,
    method: 'delete',
    params: { ids: Array.isArray(ids) ? ids.join(',') : ids }
  })
}

// 复制页面
export function copyPage(id) {
  return request({
    url: `/api/lc/page/copy/${id}`,
    method: 'post'
  })
}
