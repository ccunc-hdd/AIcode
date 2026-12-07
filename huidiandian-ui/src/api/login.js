import request from '@/utils/request'

// 登录方法
export function login(username, password, code, uuid, appId) {
  const data = {
    username,
    password,
    code,
    uuid,
    appId
  }
  const headers = {
    isToken: false,
    repeatSubmit: false
  }
  // 子应用登录必须带上 X-App-Id，后端拦截器才能在鉴权前切到子库（勿依赖 sessionStorage）
  if (appId && appId !== '_MAIN_') {
    headers['X-App-Id'] = appId
  } else {
    headers['X-App-Id'] = '_MAIN_'
  }
  return request({
    url: '/login',
    headers,
    method: 'post',
    data: data
  })
}

// 注册方法
export function register(data) {
  return request({
    url: '/register',
    headers: {
      isToken: false
    },
    method: 'post',
    data: data
  })
}

// 获取用户详细信息
export function getInfo() {
  return request({
    url: '/getInfo',
    method: 'get'
  })
}

// 退出方法
export function logout() {
  return request({
    url: '/logout',
    method: 'post',
    headers: {
      repeatSubmit: false
    }
  })
}

// 获取验证码
export function getCodeImg() {
  return request({
    url: '/captchaImage',
    headers: {
      isToken: false
    },
    method: 'get',
    timeout: 20000
  })
}

// 刷新令牌
export function refreshToken(token) {
  return request({
    url: '/auth/refresh',
    method: 'post',
    params: { refreshToken: token },
    headers: { isToken: false, repeatSubmit: false }
  })
}