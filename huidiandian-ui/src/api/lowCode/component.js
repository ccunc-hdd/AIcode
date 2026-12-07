import request from '@/utils/request'

// 分页查询组件列表
export function listComponentPage(query) {
    return request({
        url: '/api/lc/component/page',
        method: 'get',
        params: query
    })
}

// 查询所有可用组件列表 (不分页)
export function listComponent(query) {
    return request({
        url: '/api/lc/component/list',
        method: 'get',
        params: query
    })
}

// 查询组件详细
export function getComponent(id) {
    return request({
        url: '/api/lc/component/' + id,
        method: 'get'
    })
}

// 新增组件
export function addComponent(data) {
    return request({
        url: '/api/lc/component',
        method: 'post',
        data: data
    })
}

// 修改组件
export function updateComponent(data) {
    return request({
        url: '/api/lc/component',
        method: 'put',
        data: data
    })
}

// 删除组件
export function delComponent(id) {
    return request({
        url: '/api/lc/component/' + id,
        method: 'delete'
    })
}
