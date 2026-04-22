/**
 * 设备类型判断
 */
export function isMobile() {
  if (typeof window === 'undefined') return false;
  const userAgent = navigator.userAgent || navigator.vendor || window.opera;
  const isUA = /android|webos|iphone|ipad|ipod|blackberry|iemobile|opera mini/i.test(userAgent.toLowerCase());
  // 同时支持 UA 判断和窗口宽度判断（与 Layout 中的 WIDTH 保持一致）
  return isUA || window.innerWidth < 992;
}
