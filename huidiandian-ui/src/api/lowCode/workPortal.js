import request from '@/utils/request'

export function listWorkPortal(query) {
    return request({
        url: '/lowcode/workPortal/list',
        method: 'get',
        params: query
    })
}

export function getWorkPortal(id) {
    return request({
        url: '/lowcode/workPortal/' + id,
        method: 'get'
    })
}

export function addWorkPortal(data, config = {}) {
    return request({
        url: '/lowcode/workPortal',
        method: 'post',
        data,
        headers: config.headers
    })
}

export function updateWorkPortal(data) {
    return request({
        url: '/lowcode/workPortal',
        method: 'put',
        data
    })
}

export function delWorkPortal(ids) {
    return request({
        url: '/lowcode/workPortal/' + ids,
        method: 'delete'
    })
}

export function generateWorkPortalPage(id, vueSource, terminalType) {
    const data = {}
    if (vueSource) {
        data.vueSource = vueSource
    }
    if (terminalType) {
        data.terminalType = terminalType
    }
    return request({
        url: '/lowcode/workPortal/generate/' + id,
        method: 'post',
        data
    })
}

export function getPortalConfigJson(id) {
    return request({
        url: '/lowcode/workPortal/configJson/' + id,
        method: 'get'
    })
}

export function listPortalModels(categoryId) {
    return request({
        url: '/lowcode/workPortal/models',
        method: 'get',
        params: categoryId ? { categoryId } : {}
    })
}

export function listPortalSubModels(mainModelId) {
    return request({
        url: '/lowcode/workPortal/subModels',
        method: 'get',
        params: { mainModelId }
    })
}

export function listPortalPages(mainModelId, type) {
    const params = { mainModelId }
    if (type) params.type = type
    return request({
        url: '/lowcode/workPortal/pages',
        method: 'get',
        params
    })
}
