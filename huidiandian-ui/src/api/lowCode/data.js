import request from '@/utils/request'

// 查询动态数据列表 (分页)
export function listModelData(tableName, query) {
    return request({
        url: '/lowCode/data/' + tableName + '/list',
        method: 'get',
        params: query
    })
}

// 供相关字段专用的拼接搜索条件的查询
export function listRelateData(tableName, query) {
    return request({
        url: '/lowCode/data/' + tableName + '/relateList',
        method: 'get',
        params: query
    })
}

// 获取动态数据详细
export function getModelData(tableName, id) {
    return request({
        url: '/lowCode/data/' + tableName + '/' + id,
        method: 'get'
    })
}

// 新增动态数据
export function addModelData(tableName, data) {
    return request({
        url: '/lowCode/data/' + tableName,
        method: 'post',
        data: data
    })
}

// 修改动态数据
export function updateModelData(tableName, id, data) {
    return request({
        url: '/lowCode/data/' + tableName + '/' + id,
        method: 'put',
        data: data
    })
}

// 删除动态数据
export function delModelData(tableName, ids) {
    return request({
        url: '/lowCode/data/' + tableName + '/' + ids,
        method: 'delete'
    })
}

// 批量修改动态数据
export function batchUpdateModelData(tableName, ids, data) {
    const idList = typeof ids === 'string' ? ids.split(',') : (Array.isArray(ids) ? ids : [ids]);
    const dataList = idList.map(id => ({
        id: id,
        ...data
    }));
    return request({
        url: '/lowCode/data/' + tableName + '/batch',
        method: 'put',
        data: dataList
    })
}

