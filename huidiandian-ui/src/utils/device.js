/**
 * 设备类型判断（是否为移动设备）
 *
 * 判定顺序：
 *  1. UA 命中移动端关键字 → 移动端；
 *  2. 否则，若**窗口宽度 < MOBILE_MAX_WIDTH**（700px）→ 同样按移动端处理，
 *     这样桌面浏览器窄窗口/平板窄屏访问系统时也会自动加载对应的手机版页面。
 *
 * ⚠️ MOBILE_MAX_WIDTH 必须与 layout/mixin/ResizeHandler.js 的 WIDTH 保持一致：
 *    前者决定「手机版页面 / PC 版页面」的选择，后者决定 app.device（布局），
 *    两者阈值不一致时会出现「PC 版页面套移动端布局」的错配。
 */
export const MOBILE_MAX_WIDTH = 700

export function isMobile() {
  if (typeof window === 'undefined') return false
  const userAgent = navigator.userAgent || navigator.vendor || window.opera
  const uaMobile = /android|webos|iphone|ipad|ipod|blackberry|iemobile|opera mini/i.test(
    userAgent.toLowerCase()
  )
  if (uaMobile) return true
  // 非移动 UA：窄窗口同样按移动端处理
  return window.innerWidth < MOBILE_MAX_WIDTH
}
