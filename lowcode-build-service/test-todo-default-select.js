/**
 * 回归：lc-todo-list 解包后，列表加载完成且当前无选中时须默认办理第一条。
 * 运行：node test-todo-default-select.js
 */
const fs = require('fs');
const path = require('path');
const { unpackVueSource } = require('./unpack.js');

function assert(cond, msg) {
  if (!cond) {
    console.error('[FAIL]', msg);
    process.exit(1);
  }
}

const srcPath = path.join(__dirname, 'components/lowCode/LcTodoList.vue');
const uiSrcPath = path.join(__dirname, '../huidiandian-ui/src/components/lowCode/LcTodoList.vue');
const src = fs.readFileSync(srcPath, 'utf8');
const uiSrc = fs.readFileSync(uiSrcPath, 'utf8');

assert(/stillSelected/.test(src), 'build-service LcTodoList 须含默认选中逻辑');
assert(/handle\(first,\s*false\)/.test(src), 'build-service LcTodoList 须默认 handle 第一条');
assert(/is-active/.test(src), 'build-service LcTodoList 简易列表须有选中样式');
assert(/stillSelected/.test(uiSrc), 'ui LcTodoList 须与 build-service 同源默认选中逻辑');
assert(/handle\(first,\s*false\)/.test(uiSrc), 'ui LcTodoList 须默认 handle 第一条');

const page = `<template><div><lc-todo-list table-name="lc_xtqd" /></div></template>
<script setup>
</script>
`;
const unpacked = unpackVueSource(page);
assert(unpacked.unpacked, 'lc-todo-list 应能解包');
const out = unpacked.vueSource;

assert(/lc_lctodolist_\d+_instanceList\.value\[0\]/.test(out), '解包后须读取列表第一条');
assert(/stillSelected/.test(out), '解包后须保留 stillSelected 守卫');
assert(/handle\(first,\s*false\)/.test(out) || /lc_lctodolist_\d+_handle\(first,\s*false\)/.test(out),
  '解包后须默认调用 handle(first, false)');
assert(/is-active/.test(out), '解包后简易列表须保留 is-active 选中态');

console.log('[OK] lc-todo-list 解包后默认选中第一条');
