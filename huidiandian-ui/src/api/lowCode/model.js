import request from '@/utils/request'

// 查询模型表列表
export function listModelTable(query) {
    return request({
        url: '/api/lc/model/table/page',
        method: 'get',
        params: query
    })
}

// 查询模型表详细
export function getModelTable(id) {
    return request({
        url: '/api/lc/model/table/' + id,
        method: 'get'
    })
}

// 新增模型表
export function addModelTable(data) {
    return request({
        url: '/api/lc/model/table',
        method: 'post',
        data: data
    })
}

// 修改模型表
export function updateModelTable(data) {
    return request({
        url: '/api/lc/model/table',
        method: 'put',
        data: data
    })
}

// 删除模型表
export function delModelTable(id) {
    return request({
        url: '/api/lc/model/table/' + id,
        method: 'delete'
    })
}

// 查询模型字段列表
export function listModelColumn(query) {
    return request({
        url: '/api/lc/model/column/page',
        method: 'get',
        params: query
    })
}

// 查询模型字段详细
export function getModelColumn(id) {
    return request({
        url: '/api/lc/model/column/' + id,
        method: 'get'
    })
}

// 新增模型字段
export function addModelColumn(data) {
    return request({
        url: '/api/lc/model/column',
        method: 'post',
        data: data
    })
}

// 修改模型字段
export function updateModelColumn(data) {
    return request({
        url: '/api/lc/model/column',
        method: 'put',
        data: data
    })
}

// 删除模型字段
export function delModelColumn(id) {
    return request({
        url: '/api/lc/model/column/' + id,
        method: 'delete'
    })
}
// 批量修改模型字段排序
export function updateModelColumnSort(data) {
    return request({
        url: '/api/lc/model/column/sort',
        method: 'put',
        data: data
    })
}
// 重新生成默认页面
export function generateDefaultPages(modelId) {
    return request({
        url: '/api/lc/model/generateDefaultPages/' + modelId,
        method: 'post'
    })
}
