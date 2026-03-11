import request from '@/utils/request'

// 查询树分类列表
export function listCategoryTree(query) {
    return request({
        url: '/system/categoryTree/list',
        method: 'get',
        params: query
    })
}

// 查询详细
export function getCategoryTree(id) {
    return request({
        url: '/system/categoryTree/' + id,
        method: 'get'
    })
}

// 新增
export function addCategoryTree(data) {
    return request({
        url: '/system/categoryTree',
        method: 'post',
        data: data
    })
}

// 修改
export function updateCategoryTree(data) {
    return request({
        url: '/system/categoryTree',
        method: 'put',
        data: data
    })
}

// 删除
export function delCategoryTree(id) {
    return request({
        url: '/system/categoryTree/' + id,
        method: 'delete'
    })
}

// 刷新缓存
export function refreshCache() {
    return request({
        url: '/system/categoryTree/refreshCache',
        method: 'get'
    })
}
