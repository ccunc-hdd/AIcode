import request from '@/utils/request'

// 获取路由
export const getRouters = () => {
  return request({
    url: '/getRouters',
    method: 'get'
  })
}

// 获取管理端路由
export const getAdminRouters = () => {
  return request({
    url: '/getAdminRouters',
    method: 'get'
  })
}

// 获取开发端路由
export const getDevRouters = () => {
  return request({
    url: '/getDevRouters',
    method: 'get'
  })
}

// 获取用户端路由
export const getUserRouters = () => {
  return request({
    url: '/getUserRouters',
    method: 'get'
  })
}

// 获取游客端路由
export const getGuestRouters = () => {
  return request({
    url: '/getGuestRouters',
    method: 'get'
  })
}