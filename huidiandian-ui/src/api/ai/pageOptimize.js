import request from '@/utils/request'
import { getToken } from '@/utils/auth'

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

/** 查询当前 session/page/batch 数据服务草稿 Diff */
export function fetchOptimizeDraftDiffs(params) {
  return request({
    url: '/ai/page/optimize/draft-diffs',
    method: 'get',
    params
  });
}

/** 采纳优化：同一事务保存候选 Vue 并合并当前批次数据服务草稿 */
export function acceptOptimizeDrafts(data) {
  return request({
    url: '/ai/page/optimize/accept',
    method: 'post',
    data
  });
}

/** 拒绝数据服务草稿（标记 rejected，不改正式表） */
export function rejectOptimizeDrafts(data) {
  return request({
    url: '/ai/page/optimize/reject',
    method: 'post',
    data
  });
}

/** 取消进行中的页面优化 */
export function cancelPageOptimizeRequest(data) {
  return fetch(import.meta.env.VITE_APP_BASE_API + '/ai/page/optimize/cancel', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: 'Bearer ' + getToken()
    },
    body: JSON.stringify(data || {})
  }).catch((e) => {
    console.warn('取消页面优化请求失败:', e);
  });
}
