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
