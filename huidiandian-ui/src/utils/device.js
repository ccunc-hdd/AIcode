/**
 * 设备类型判断（是否为移动设备）
 *
 * 仅以 UA 为准：手机浏览器「请求桌面版网站」后 UA 会变成桌面 UA，
 * 此时应展示电脑版页面，不能再被「窗口宽度 < 992」兜底判回移动端。
 * 窄屏下的响应式适配由 Layout 内部按宽度切换 device 处理，与「PC 版/移动版站点」的选择无关。
 */
export function isMobile() {
  if (typeof window === 'undefined') return false;
  const userAgent = navigator.userAgent || navigator.vendor || window.opera;
  return /android|webos|iphone|ipad|ipod|blackberry|iemobile|opera mini/i.test(userAgent.toLowerCase());
}
