import request from '@/utils/request'

// 查询指定角色的模块数据范围配置
export function listRoleDataScope(roleId) {
    return request({
        url: '/lowCode/modelDataScope/listByRole/' + roleId,
        method: 'get'
    })
}

// 保存指定角色的模块数据范围配置
export function saveRoleDataScope(roleId, data) {
    return request({
        url: '/lowCode/modelDataScope/saveByRole/' + roleId,
        method: 'post',
        data: data
    })
}

// 获取当前登录用户对某模块的最终数据范围策略
export function getCurrentUserDataScope(modelId) {
    return request({
        url: '/lowCode/modelDataScope/currentUserInfo/' + modelId,
        method: 'get'
    })
}
