/**
 * 轻量断言：数据服务优化审阅决策（无需 vitest / 无 @ 别名）。
 * 运行：node src/composables/optimizeReviewDecision.test.mjs
 *
 * 注意：仅当后端在「Vue 未变 + 有草稿」时发 SSE success，前端才会走到 shouldEnterOptimizeReview。
 */
import { shouldEnterOptimizeReview } from './optimizeReviewDecision.js';

function assert(cond, msg) {
  if (!cond) {
    throw new Error(msg || 'assertion failed');
  }
}

assert(
  shouldEnterOptimizeReview({ vueChanged: true, draftChangeCount: 0 }) === true,
  'vue changed -> review'
);
assert(
  shouldEnterOptimizeReview({ vueChanged: false, draftChangeCount: 2 }) === true,
  'draft only -> review'
);
assert(
  shouldEnterOptimizeReview({ vueChanged: false, draftChangeCount: 0 }) === false,
  'neither -> no review'
);

console.log('optimizeReviewDecision.test.mjs: OK');
