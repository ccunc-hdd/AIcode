import request from '@/utils/request'

// 获取页面源码列表
export function listPageSource(query) {
    return request({
        url: '/api/lowcode/page/source/list',
        method: 'get',
        params: query
    })
}

// 获取页面源码详情；lite=true 时不返回 vueSource，用于工作台首屏
export function getPageSource(id, lite = false) {
    return request({
        url: '/api/lowcode/page/source/' + id,
        method: 'get',
        params: lite ? { lite: true } : undefined
    })
}

// 保存页面源码
export function savePageSource(data) {
    return request({
        url: '/api/lowcode/page/source/save',
        method: 'post',
        data: data
    })
}

// 标记/取消「子应用定制」：标记后套件升级不再覆盖该页面源码
export function markPageCustomized(id, value) {
    return request({
        url: '/api/lowcode/page/source/customized/' + id,
        method: 'put',
        params: { value: value }
    })
}

// 发布新版本
export function publishPageVersion(data) {
    return request({
        url: '/api/lowcode/page/publish',
        method: 'post',
        data: data
    })
}

// 获取页面版本列表
export function listPageVersions(query) {
    return request({
        url: '/api/lowcode/page/listVersions',
        method: 'get',
        params: query
    })
}

// 回退/切换版本
export function rollbackPageVersion(data) {
    return request({
        url: '/api/lowcode/page/rollback',
        method: 'post',
        data: data
    })
}

// 获取页面注册信息
export function getPageRegistry(route, version, headers = {}) {
    return request({
        url: '/api/lowcode/page/registry',
        method: 'get',
        params: { route: route, version: version },
        headers: headers
    })
}

// 获取建议的下一个版本号
export function getNextVersion(params) {
    return request({
        url: '/api/lowcode/page/getNextVersion',
        method: 'get',
        params: params
    })
}

// 删除页面源码
export function delPageSource(id, isPhysical) {
    return request({
        url: '/api/lowcode/page/source/remove/' + id,
        method: 'delete',
        params: { isPhysical }
    })
}

// 根据编码删除页面源码 (同步删除多端数据)
export function delPageSourceByCode(pageCode, isPhysical) {
    return request({
        url: '/api/lowcode/page/source/removeByCode/' + pageCode,
        method: 'delete',
        params: { isPhysical }
    })
}


// 获取模块对应的自定义详情页配置
export function getCustomDetailPage(params) {
    return request({
        url: '/api/lowcode/page/customDetailPage',
        method: 'get',
        params: params
    })
}

