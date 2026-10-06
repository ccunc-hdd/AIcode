import request from '@/utils/request'

export function listResourceAlloc(query) {
    return request({
        url: '/lowcode/resourceAlloc/list',
        method: 'get',
        params: query
    })
}

export function getResourceAlloc(id) {
    return request({
        url: '/lowcode/resourceAlloc/' + id,
        method: 'get'
    })
}

export function addResourceAlloc(data) {
    return request({
        url: '/lowcode/resourceAlloc',
        method: 'post',
        data
    })
}

export function updateResourceAlloc(data) {
    return request({
        url: '/lowcode/resourceAlloc',
        method: 'put',
        data
    })
}

export function delResourceAlloc(ids) {
    return request({
        url: '/lowcode/resourceAlloc/' + ids,
        method: 'delete'
    })
}

/** 创建主/子模块分配表（业务字段由AI根据配置生成） */
export function buildResourceAllocTables(id) {
    return request({
        url: '/lowcode/resourceAlloc/buildTables/' + id,
        method: 'post'
    })
}

/** 获取页面生成上下文 */
export function getResourceAllocPageConfig(id) {
    return request({
        url: '/lowcode/resourceAlloc/pageConfigJson/' + id,
        method: 'get'
    })
}

/** 生成页面（type: workbench 分配工作台 / mylist 我的资源列表；terminalType: pc / mobile） */
export function generateResourceAllocPage(id, type, vueSource, terminalType) {
    return request({
        url: '/lowcode/resourceAlloc/generatePage/' + id,
        method: 'post',
        data: { type, vueSource, terminalType }
    })
}

/** 生成资源使用概况页与资源使用工作台页（低代码页面代码 + 数据接口；terminalType: pc / mobile） */
export function generateResourceAllocUsagePages(id, overviewVueSource, workbenchVueSource, terminalType) {
    return request({
        url: '/lowcode/resourceAlloc/generateUsagePages/' + id,
        method: 'post',
        data: { overviewVueSource, workbenchVueSource, terminalType }
    })
}
