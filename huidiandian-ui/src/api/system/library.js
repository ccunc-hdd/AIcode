import request from '@/utils/request'

// 获取文件库列表 (按父ID，支持分页)
export function listLibrary(parentId, pageNum = 1, pageSize = 20) {
    return request({
        url: '/system/file/library/list',
        method: 'get',
        params: { parentId, pageNum, pageSize }
    })
}

// 新增文件夹
export function addFolder(data) {
    return request({
        url: '/system/file/library/folder',
        method: 'post',
        data: data
    })
}

// 修改文件夹
export function updateFolder(data) {
    return request({
        url: '/system/file/library/folder',
        method: 'put',
        data: data
    })
}

// 删除文件夹
export function delFolder(id) {
    return request({
        url: '/system/file/library/folder/' + id,
        method: 'delete'
    })
}

// 重命名文件
export function renameFile(data) {
    return request({
        url: '/system/file/library/file/rename',
        method: 'put',
        data: data
    })
}

// 删除文件
export function delFile(id) {
    return request({
        url: '/system/file/library/file/' + id,
        method: 'delete'
    })
}

// 移动文件
export function moveFile(data) {
    return request({
        url: '/system/library/move',
        method: 'post',
        data: data
    })
}

// 获取文件访问票据
export function getFileTicket(id) {
    return request({
        url: '/system/file/ticket/' + id,
        method: 'get'
    })
}

// 获取全量文件夹树列表
export function getFolderTree() {
    return request({
        url: '/system/file/library/folder/list',
        method: 'get'
    })
}
