import request from '@/utils/request'

export function listVisitorRegister(query) {
  return request({
    url: '/system/visitorRegister/list',
    method: 'get',
    params: query
  })
}

export function getVisitorRegister(id) {
  return request({
    url: '/system/visitorRegister/' + id,
    method: 'get'
  })
}

export function addVisitorRegister(data) {
  return request({
    url: '/system/visitorRegister',
    method: 'post',
    data
  })
}

export function updateVisitorRegister(data) {
  return request({
    url: '/system/visitorRegister',
    method: 'put',
    data
  })
}

export function delVisitorRegister(ids) {
  return request({
    url: '/system/visitorRegister/' + ids,
    method: 'delete'
  })
}

export function checkVisitorRegisterPageCode(pageCode, excludeId) {
  return request({
    url: '/system/visitorRegister/checkPageCode',
    method: 'get',
    params: { pageCode, excludeId }
  })
}

/** 管理端：生成器配置 JSON */
export function getVisitorRegisterConfigJson(id) {
  return request({
    url: '/system/visitorRegister/configJson/' + id,
    method: 'get'
  })
}

/** 管理端：提交 vueSource 生成并发布注册页 */
export function generateVisitorRegister(id, vueSource) {
  return request({
    url: '/system/visitorRegister/generate/' + id,
    method: 'post',
    data: { vueSource }
  })
}

/** 匿名：门户注册入口列表（已开放且已生成） */
export function listPublicRegisterEntries() {
  return request({
    url: '/visitor/register/entries',
    method: 'get',
    headers: { isToken: false }
  })
}

/** 匿名：按 pageCode 取对外开放配置 */
export function getPublicRegisterConfig(pageCode) {
  return request({
    url: '/visitor/register/' + pageCode,
    method: 'get',
    headers: { isToken: false }
  })
}

/** 匿名：提交自定义注册 */
export function submitPublicRegister(pageCode, data) {
  return request({
    url: '/visitor/register/' + pageCode,
    method: 'post',
    headers: { isToken: false },
    data
  })
}

/** 匿名：发送注册手机验证码 */
export function sendPublicRegisterSms(pageCode, data) {
  return request({
    url: '/visitor/register/' + pageCode + '/sms',
    method: 'post',
    headers: { isToken: false },
    data
  })
}
