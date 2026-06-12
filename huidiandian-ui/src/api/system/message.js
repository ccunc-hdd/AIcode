import request from '@/utils/request'

// 查询收件箱消息列表
export function listInbox(query) {
  return request({
    url: '/system/message/inbox',
    method: 'get',
    params: query
  })
}

// 查询消息详情
export function getMessage(id) {
  return request({
    url: '/system/message/' + id,
    method: 'get'
  })
}

// 发送消息
export function sendMessage(data) {
  return request({
    url: '/system/message/send',
    method: 'post',
    data: data
  })
}

// 回复消息
export function replyMessage(data) {
  return request({
    url: '/system/message/reply',
    method: 'post',
    data: data
  })
}

// 转发消息
export function forwardMessage(data) {
  return request({
    url: '/system/message/forward',
    method: 'post',
    data: data
  })
}

// 标记消息已读
export function markAsRead(ids) {
  return request({
    url: '/system/message/markRead',
    method: 'post',
    params: { ids }
  })
}

// 标记全部已读
export function markAllRead() {
  return request({
    url: '/system/message/markAllRead',
    method: 'post'
  })
}

// 星标消息
export function starMessage(id, starred) {
  return request({
    url: '/system/message/star',
    method: 'put',
    params: { id, starred }
  })
}

// 删除消息（移到垃圾箱）
export function deleteMessage(ids) {
  return request({
    url: '/system/message/trash',
    method: 'post',
    params: { ids }
  })
}

// 彻底删除消息
export function deleteForever(ids) {
  return request({
    url: '/system/message/delete',
    method: 'delete',
    params: { ids }
  })
}

// 恢复消息
export function restoreMessage(ids) {
  return request({
    url: '/system/message/restore',
    method: 'post',
    params: { ids }
  })
}

// 清空垃圾箱
export function emptyTrash() {
  return request({
    url: '/system/message/emptyTrash',
    method: 'delete'
  })
}

// 查询已发送消息列表
export function listSent(query) {
  return request({
    url: '/system/message/sent',
    method: 'get',
    params: query
  })
}

// 查询草稿箱列表
export function listDrafts(query) {
  return request({
    url: '/system/message/drafts',
    method: 'get',
    params: query
  })
}

// 查询垃圾箱列表
export function listTrash(query) {
  return request({
    url: '/system/message/trashList',
    method: 'get',
    params: query
  })
}

// 保存草稿
export function saveDraft(data) {
  return request({
    url: '/system/message/draft',
    method: 'post',
    data: data
  })
}

// 删除草稿
export function deleteDraft(id) {
  return request({
    url: '/system/message/draft/' + id,
    method: 'delete'
  })
}

// 获取待办任务列表
export function listTasks(query) {
  return request({
    url: '/system/message/tasks',
    method: 'get',
    params: query
  })
}

// 完成任务
export function completeTask(id) {
  return request({
    url: '/system/message/task/' + id + '/complete',
    method: 'put'
  })
}

// 获取消息统计
export function getStats() {
  return request({
    url: '/system/message/stats',
    method: 'get'
  })
}

// 下载附件
export function downloadAttachment(attachmentId) {
  return request({
    url: '/system/message/attachment/download/' + attachmentId,
    method: 'get',
    responseType: 'blob'
  })
}

// 上传文件到服务器（通用上传）
export function uploadFile(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/common/upload',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 获取消息来源列表
export function listSources() {
  return request({
    url: '/system/message/sources/list',
    method: 'get'
  })
}

// 获取消息模板列表
export function listTemplates() {
  return request({
    url: '/system/message/templates',
    method: 'get'
  })
}

// 获取部门树
export function listDepartments() {
  return request({
    url: '/system/dept/tree/list',
    method: 'get'
  })
}

// 获取用户列表
export function listUsers(params) {
  // 支持传入 deptId 或 params 对象
  const query = typeof params === 'object' ? params : (params ? { deptId: params } : {})
  return request({
    url: '/system/user/list',
    method: 'get',
    params: query
  })
}

// 获取角色列表
export function listRoles() {
  return request({
    url: '/system/role/optionselect',
    method: 'get'
  })
}

// AI智能回复
export function smartReply(messageId) {
  return request({
    url: '/system/message/smartReply',
    method: 'post',
    params: { messageId }
  })
}

// AI消息整理
export function organizeMessages() {
  return request({
    url: '/system/message/organize',
    method: 'post'
  })
}

// ==================== 模板管理 API ====================

// 查询消息模板列表
export function listMessageTemplates(query) {
  return request({
    url: '/system/message/template/list',
    method: 'get',
    params: query
  })
}

// 查询消息模板详细
export function getMessageTemplate(id) {
  return request({
    url: '/system/message/template/' + id,
    method: 'get'
  })
}

// 新增消息模板
export function addMessageTemplate(data) {
  return request({
    url: '/system/message/template',
    method: 'post',
    data: data
  })
}

// 修改消息模板
export function updateMessageTemplate(data) {
  return request({
    url: '/system/message/template',
    method: 'put',
    data: data
  })
}

// 删除消息模板
export function deleteMessageTemplate(ids) {
  return request({
    url: '/system/message/template/' + ids,
    method: 'delete'
  })
}

// 复制模板
export function copyMessageTemplate(id) {
  return request({
    url: '/system/message/template/copy/' + id,
    method: 'post'
  })
}

// 启用/禁用模板
export function toggleMessageTemplateStatus(id, status) {
  return request({
    url: '/system/message/template/status',
    method: 'put',
    params: { id, status }
  })
}