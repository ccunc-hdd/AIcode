import request from '@/utils/request'

export function listWorkbench(query) {
    return request({
        url: '/lowcode/workbench/list',
        method: 'get',
        params: query
    })
}

export function getWorkbench(id) {
    return request({
        url: '/lowcode/workbench/' + id,
        method: 'get'
    })
}

export function addWorkbench(data) {
    return request({
        url: '/lowcode/workbench',
        method: 'post',
        data
    })
}

export function updateWorkbench(data) {
    return request({
        url: '/lowcode/workbench',
        method: 'put',
        data
    })
}

export function delWorkbench(ids) {
    return request({
        url: '/lowcode/workbench/' + ids,
        method: 'delete'
    })
}

export function generateWorkbench(id, vueSource) {
    return request({
        url: '/lowcode/workbench/generate/' + id,
        method: 'post',
        data: vueSource ? { vueSource } : {}
    })
}

export function listWorkbenchRelatedModels(modelId) {
    return request({
        url: '/lowcode/workbench/relatedModels',
        method: 'get',
        params: { modelId }
    })
}

export function getWorkbenchConfigJson(id) {
    return request({
        url: '/lowcode/workbench/configJson/' + id,
        method: 'get'
    })
}
