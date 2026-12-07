import request from '@/utils/request'

export function getFormData(query) {
    return request({
        url: '/api/lc/flow/getFormData',
        method: 'get',
        params: query
    })
}

export function approveTask(data) {
    return request({
        url: '/api/lc/flow/approve',
        method: 'post',
        data: data
    })
}

export function rejectTask(data) {
    return request({
        url: '/api/lc/flow/reject',
        method: 'post',
        data: data
    })
}

/** 批量查询任务是否待办（用于消息中心判断是否显示办理按钮） */
export function batchTaskStatus(taskIds) {
    return request({
        url: '/api/lc/flow/batchTaskStatus',
        method: 'get',
        params: { taskIds: taskIds.join(',') }
    })
}
