import Cookies from 'js-cookie'
 
const TokenKey = 'Admin-Token'
const RefreshTokenKey = 'Admin-Refresh-Token'

// refresh token 后端默认有效期 7 天，Cookie 也需要设置对应的过期时间
// 否则 session cookie 会被浏览器 Tab Freezing / Memory Saver 等功能提前清除
const REFRESH_TOKEN_EXPIRE_DAYS = 7
 
export function getToken() {
  return Cookies.get(TokenKey)
}
 
export function setToken(token) {
  return Cookies.set(TokenKey, token, { path: '/', expires: REFRESH_TOKEN_EXPIRE_DAYS })
}
 
export function removeToken() {
  return Cookies.remove(TokenKey, { path: '/' })
}
 
export function getRefreshToken() {
  return Cookies.get(RefreshTokenKey)
}
 
export function setRefreshToken(token) {
  return Cookies.set(RefreshTokenKey, token, { path: '/', expires: REFRESH_TOKEN_EXPIRE_DAYS })
}
 
export function removeRefreshToken() {
  return Cookies.remove(RefreshTokenKey, { path: '/' })
}