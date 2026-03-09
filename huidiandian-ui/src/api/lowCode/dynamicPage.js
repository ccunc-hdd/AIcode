import request from '@/utils/request'

// 获取页面源码列表
export function listPageSource(query) {
    return request({
        url: '/api/lowcode/page/source/list',
        method: 'get',
        params: query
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

// 发布新版本
export function publishPageVersion(data) {
    return request({
        url: '/api/lowcode/page/publish',
        method: 'post',
        data: data
    })
}

// 获取页面版本列表
export function listPageVersions(pageCode) {
    return request({
        url: '/api/lowcode/page/versions',
        method: 'get',
        params: { pageCode }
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
export function getPageRegistry(route) {
    return request({
        url: '/api/lowcode/page/registry',
        method: 'get',
        params: { route: route }
    })
}

// 获取建议的下一个版本号
export function getNextVersion(pageCode) {
    return request({
        url: '/api/lowcode/page/next-version',
        method: 'get',
        params: { pageCode }
    })
}
