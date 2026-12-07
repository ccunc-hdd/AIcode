/**
 * 回归：解包后 LcMessageList 的 messageApi 不得被 FINAL FALLBACK 注释掉。
 * 运行：node test-message-api-mock.js
 */
const assert = require('assert');
const { transformVueSource } = require('./build.js');

const vue = `
<template><div class="lc-message-list" /></template>
<script setup>
import * as messageApi from '@/api/system/message'
import * as flowApi from '@/api/flow/execute'
import { active, unActive } from '@/api/flow/execute'

messageApi.listInbox({ pageNum: 1 })
messageApi.markAsRead([1])
messageApi.markAllRead()
flowApi.toDoPage({})
active('1')
unActive('1')
</script>
`;

const out = transformVueSource(vue, []);

assert.ok(!/import\s+\*\s+as\s+messageApi\s+from/.test(out), 'messageApi import 应被改写');
assert.ok(/const\s+messageApi\s*=\s*\{/.test(out), '应注入 messageApi 对象');
assert.ok(/\/system\/message\/inbox/.test(out), 'listInbox 应对齐真实 URL');
assert.ok(/\/system\/message\/markRead/.test(out), 'markAsRead 应对齐真实 URL');
assert.ok(/\/system\/message\/markAllRead/.test(out), 'markAllRead 应对齐真实 URL');
assert.ok(!/\/\/\s*import\s+\*\s+as\s+messageApi/.test(out), '不得被 FINAL FALLBACK 注释掉');

assert.ok(/const\s+flowApi\s*=\s*\{/.test(out), '应注入 flowApi 对象');
assert.ok(/const\s+active\s*=/.test(out) && /\/flow\/execute\/active\//.test(out), 'active 应对齐真实 URL');
assert.ok(/const\s+unActive\s*=/.test(out) && /\/flow\/execute\/unActive\//.test(out), 'unActive 应对齐真实 URL');

console.log('[OK] messageApi / flowApi 远程构建 mock 齐全');

const { unpackVueSource } = require('./unpack.js');
const host = `<template><div><lc-message-list :simple="true" /></div></template>
<script setup>
import { ref } from 'vue'
</script>`;
const unpacked = unpackVueSource(host);
assert.ok(unpacked.unpacked, 'lc-message-list 应能解包');
const after = transformVueSource(unpacked.vueSource, []);
assert.ok(/const\s+messageApi\s*=/.test(after), '解包+transform 后应有 messageApi');
assert.ok(!/\/\/\s*import\s+\*\s+as\s+messageApi/.test(after), '解包后 import 不得被注释');
console.log('[OK] unpack+transform messageApi 齐全');
