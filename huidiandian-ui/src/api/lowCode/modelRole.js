import request from '@/utils/request'

// 查询指定角色的模块权限列表
export function listRoleModel(roleId) {
    return request({
        url: '/lowCode/modelRole/listByRole/' + roleId,
        method: 'get'
    })
}

// 保存指定角色的模块权限配置
export function saveRoleModel(roleId, data) {
    return request({
        url: '/lowCode/modelRole/saveByRole/' + roleId,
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
