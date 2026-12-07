import request from '@/utils/request'

// 查询套件主列表
export function listSuite(query) {
    return request({
        url: '/lowcode/suite/list',
        method: 'get',
        params: query
    })
}

// 查询套件市场列表
export function listMarketSuite(query) {
    return request({
        url: '/lowcode/suite/marketList',
        method: 'get',
        params: query
    })
}

// 套件市场详情（模块字段 + 安装状态）
export function getMarketSuiteDetail(suiteId) {
    return request({
        url: '/lowcode/suite/marketDetail/' + suiteId,
        method: 'get'
    })
}

// 获取套件的历史版本
export function getSuiteVersions(suiteId) {
    return request({
        url: '/lowcode/suite/versions/' + suiteId,
        method: 'get'
    })
}

// 获取套件的安装关联记录列表
export function listInstalls(query) {
    return request({
        url: '/lowcode/suite/installs',
        method: 'get',
        params: query
    })
}

// 不分页获取所有子应用的安装关联记录，专供套件市场页按 suiteId 匹配安装状态
export function listAllInstalls() {
    return request({
        url: '/lowcode/suite/installs/all',
        method: 'get'
    })
}

// 打包自检与上架申请
export function applyUploadSuite(data) {
    return request({
        url: '/lowcode/suite/applyUpload',
        method: 'post',
        data: data
    })
}

// 主应用审核发布上架
export function publishSuite(suiteId) {
    return request({
        url: '/lowcode/suite/publish/' + suiteId,
        method: 'put'
    })
}

// 安装前置冲突与依赖自检
export function preCheckSuite(data) {
    return request({
        url: '/lowcode/suite/preCheck',
        method: 'post',
        data: data
    })
}

// 下载并执行安装
export function installSuite(data) {
    return request({
        url: '/lowcode/suite/install',
        method: 'post',
        data: data
    })
}

// 升级套件
export function upgradeSuite(data) {
    return request({
        url: '/lowcode/suite/upgrade',
        method: 'post',
        data: data
    })
}

// 卸载套件
export function uninstallSuite(data) {
    return request({
        url: '/lowcode/suite/uninstall',
        method: 'post',
        data: data
    })
}



// 根据模型 ID 列表查询关联页面
export function getRelatedPages(modelIds) {
    return request({
        url: '/lowcode/suite/relatedPages',
        method: 'get',
        params: { modelIds: modelIds.join(',') }
    })
}
