import request from '@/utils/request'

// 查询辅助规则详情
export function getAuxiliaryRuleDetail() {
    return request({
        url: '/ai/auxiliaryRule/detail',
        method: 'get'
    })
}

// 更新辅助规则
export function updateAuxiliaryRule(data) {
    return request({
        url: '/ai/auxiliaryRule',
        method: 'put',
        data: data
    })
}

// 查询数据服务列表 (用于下拉选择)
export function listDataService(query) {
    return request({
        url: '/lowcode/dataService/list',
        method: 'get',
        params: query
    })
}
