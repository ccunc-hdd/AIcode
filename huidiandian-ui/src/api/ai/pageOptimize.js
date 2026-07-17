import request from '@/utils/request';

/** 页面优化后 Vue 语法 dry-run 校验 */
export function validatePageVue(data) {
  return request({
    url: '/ai/page/validate',
    method: 'post',
    data
  });
}

/** 拉取页面优化 SSE 成功后的 Vue 源码（大结果存 Redis） */
export function fetchOptimizeResult(resultId) {
  return request({
    url: `/ai/page/optimize-result/${resultId}`,
    method: 'get'
  });
}
