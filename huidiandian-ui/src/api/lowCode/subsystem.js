import request from '@/utils/request'

// 查询子系统列表
export function listSubsystem(query) {
    return request({
        url: '/lowcode/subsystem/list',
        method: 'get',
        params: query
    })
}

// 查询子系统详细
export function getSubsystem(id) {
    return request({
        url: '/lowcode/subsystem/' + id,
        method: 'get'
    })
}

// 新增子系统
export function addSubsystem(data) {
    return request({
        url: '/lowcode/subsystem',
        method: 'post',
        data: data
    })
}

// 修改子系统
export function updateSubsystem(data) {
    return request({
        url: '/lowcode/subsystem',
        method: 'put',
        data: data
    })
}

// 删除子系统
export function delSubsystem(id) {
    return request({
        url: '/lowcode/subsystem/' + id,
        method: 'delete'
    })
}
