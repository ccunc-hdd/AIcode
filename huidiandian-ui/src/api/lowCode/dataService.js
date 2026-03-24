import request from '@/utils/request'

// 查询数据服务列表
export function listDataService(query) {
    return request({
        url: '/lowcode/dataService/list',
        method: 'get',
        params: query
    })
}

// 查询数据服务详细
export function getDataService(id) {
    return request({
        url: '/lowcode/dataService/' + id,
        method: 'get'
    })
}

// 新增数据服务
export function addDataService(data) {
    return request({
        url: '/lowcode/dataService',
        method: 'post',
        data: data
    })
}

// 修改数据服务
export function updateDataService(data) {
    return request({
        url: '/lowcode/dataService',
        method: 'put',
        data: data
    })
}

// 删除数据服务
export function delDataService(id) {
    return request({
        url: '/lowcode/dataService/' + id,
        method: 'delete'
    })
}

// 执行接口测试
export function executeDataService(code, method, params) {
    if (method.toUpperCase() === 'POST') {
        return request({
            url: '/api/lc/data-service/' + code,
            method: 'post',
            data: params
        })
    } else {
        return request({
            url: '/api/lc/data-service/' + code,
            method: 'get',
            params: params
        })
    }
}
// 批量新增数据服务
export function batchAddDataService(data) {
    return request({
        url: '/lowcode/dataService/batch',
        method: 'post',
        data: data
    })
}

// 查询数据服务日志列表
export function listDataServiceLog(query) {
    return request({
        url: '/lowcode/dataService/log/list',
        method: 'get',
        params: query
    })
}

// 删除数据服务日志
export function delDataServiceLog(ids) {
    return request({
        url: '/lowcode/dataService/log/' + ids,
        method: 'delete'
    })
}
