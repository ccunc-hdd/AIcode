import request from '@/utils/request'

// 查询指定角色的模块权限列表
export function listRoleModel(id) {
    return request({
        url: '/lowCode/modelRole/listByRole/' + id,
        method: 'get'
    })
}

// 保存指定角色的模块权限配置
export function saveRoleModel(id, data) {
    return request({
        url: '/lowCode/modelRole/saveByRole/' + id,
        method: 'post',
        data: data
    })
}

// 获取当前登录用户对模块的权限
export function getCurrentUserPermission(modelId) {
    return request({
        url: '/lowCode/modelRole/currentUserInfo/' + modelId,
        method: 'get'
    })
}
