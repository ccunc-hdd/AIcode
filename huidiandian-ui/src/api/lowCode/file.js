import request from '@/utils/request'

/**
 * 获取低代码文件访问票据
 * @param {number|string} id 文件ID
 */
export function getLcFileTicket(id) {
    return request({
        url: '/lowCode/file/ticket/' + id,
        method: 'get'
    })
}
