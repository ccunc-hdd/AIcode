import request from '@/utils/request'

// 查询动态数据列表 (分页)
export function listModelData(modelId, query) {
    return request({
        url: '/lowCode/data/' + modelId + '/list',
        method: 'get',
        params: query
    })
}

// 获取动态数据详细
export function getModelData(modelId, id) {
    return request({
        url: '/lowCode/data/' + modelId + '/' + id,
        method: 'get'
    })
}

// 新增动态数据
export function addModelData(modelId, data) {
    return request({
        url: '/lowCode/data/' + modelId,
        method: 'post',
        data: data
    })
}

// 修改动态数据
export function updateModelData(modelId, id, data) {
    return request({
        url: '/lowCode/data/' + modelId + '/' + id,
        method: 'put',
        data: data
    })
}

// 删除动态数据
export function delModelData(modelId, ids) {
    return request({
        url: '/lowCode/data/' + modelId + '/' + ids,
        method: 'delete'
    })
}
