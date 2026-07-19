/**
 * 优化成功后是否进入审阅态：Vue 有变更，或仅有数据服务草稿 Diff。
 * （纯函数，便于无别名环境下断言）
 *
 * 依赖后端：当「补丁结果与原文相同」但已写入 pending 草稿时，须发 SSE `success`
 * （见 PageOptimizeDraftOnlyOutcome / Controller），否则前端收不到事件，本函数永不被调用。
 *
 * @param {{ vueChanged: boolean, draftChangeCount: number }} input
 */
export function shouldEnterOptimizeReview({ vueChanged, draftChangeCount }) {
  return !!vueChanged || (Number(draftChangeCount) || 0) > 0;
}
