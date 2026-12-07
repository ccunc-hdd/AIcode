/**
 * 回归：解包后导入 / 导出 / 批量修改 / 批量删除所需运行时钩子必须齐备。
 * 运行：node test-download-hook.js
 */
const fs = require('fs');
const path = require('path');
const { transformVueSource } = require('./build.js');
const { unpackVueSource } = require('./unpack.js');

function assert(cond, msg) {
  if (!cond) {
    console.error('[FAIL]', msg);
    process.exit(1);
  }
}

const mainJs = fs.readFileSync(path.join(__dirname, '../huidiandian-ui/src/main.js'), 'utf8');
assert(/window\.__HC_DOWNLOAD__\s*=\s*download/.test(mainJs), 'main.js 必须同步挂载 __HC_DOWNLOAD__');
assert(/window\.__HC_REQUEST__\s*=\s*request/.test(mainJs), 'main.js 必须同步挂载 __HC_REQUEST__');
assert(/window\.ElementPlus\s*=\s*ElementPlusAll/.test(mainJs), 'main.js 必须同步挂载 ElementPlus（批量删除/提示依赖）');
assert(!/const ElementPlusAll = await import\('element-plus'\)/.test(mainJs), 'ElementPlus 不可再放到 idle 延迟加载');

const namedOut = transformVueSource(`<template><div/></template>
<script setup>
import { download } from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
download('/x', {}, 'a.xlsx')
ElMessage.success('ok')
ElMessageBox.confirm('q')
</script>
`);
assert(namedOut.includes('window.__HC_DOWNLOAD__'), 'download 应改写为 __HC_DOWNLOAD__');
assert(namedOut.includes('new Proxy'), 'ElMessage/ElMessageBox 应改写为惰性 Proxy');
assert(namedOut.includes('window.ElementPlus'), '应引用 window.ElementPlus');

const page = `<template><div><lc-list table-name="doc_order" /></div></template>
<script setup>
</script>
`;
const unpacked = unpackVueSource(page);
assert(unpacked.unpacked, 'lc-list 应能解包');
const built = transformVueSource(unpacked.vueSource);

const handlers = [
  ['导出', /lc_lclist_\d+(?:\.handleExport|_handleExport)/],
  ['导入弹窗', /lc_lclist_\d+(?:\.handleImport\b|_handleImport\b)/],
  ['下载模板', /lc_lclist_\d+(?:\.downloadTemplate|_downloadTemplate)/],
  ['确认导入', /lc_lclist_\d+(?:\.handleImportSubmit|_handleImportSubmit)/],
  ['批量删除', /lc_lclist_\d+(?:\.handleBatchDelete|_handleBatchDelete)/],
  ['批量修改', /lc_lclist_\d+(?:\.handleBatchSubmit|_handleBatchSubmit)/],
];
for (const [label, re] of handlers) {
  assert(re.test(built), `解包后应保留${label}处理函数`);
}

assert(built.includes('window.__HC_DOWNLOAD__'), '导出/下载模板需 __HC_DOWNLOAD__');
assert(built.includes('window.__HC_REQUEST__'), '导入/批量操作需 __HC_REQUEST__');
assert(built.includes('window.ElementPlus'), '提示/确认框需 ElementPlus');
assert(/:headers="uploadHeaders"/.test(built), '导入 el-upload 应补 :headers');
assert(
  /:ref="\(el\)\s*=>\s*\{\s*lc_lclist_\d+\.uploadRef\s*=\s*el\s*\}"/.test(built),
  '补 :headers 不得截断 :ref 箭头函数'
);
assert(!/\(el\)\s*=\s*:headers/.test(built), '不得把 :headers 插入到 (el) = 与 > 之间');
assert(/lc_lclist_\d+(?:\.importUploadUrl|_importUploadUrl)/.test(built), '导入应保留 upload action URL');

// 最小复现：仅含箭头 :ref 的 el-upload，transform 后仍应合法
{
  const mini = transformVueSource(`<template>
  <el-upload :ref="(el) => { lc_lclist_1.uploadRef = el }" :action="lc_lclist_1.importUploadUrl" />
</template>
<script setup>
import { computed } from 'vue'
</script>
`);
  assert(/:headers="uploadHeaders"/.test(mini), '最小用例应补 :headers');
  assert(/:ref="\(el\)\s*=>\s*\{\s*lc_lclist_1\.uploadRef\s*=\s*el\s*\}"/.test(mini), '最小用例 :ref 箭头完整');
  assert(!/\(el\)\s*=\s*:headers/.test(mini), '最小用例不得截断 =>');
}

// 模拟点击时 ElementPlus 已挂载，惰性代理应能转发 success
global.window = {
  ElementPlus: {
    ElMessage: { success: (m) => `ok:${m}`, warning: (m) => `warn:${m}` },
    ElMessageBox: { confirm: async () => true },
  },
  __HC_DOWNLOAD__: () => 'downloaded',
  __HC_REQUEST__: async () => ({ code: 200 }),
};
const proxySnip = built.match(/const ElMessage = new Proxy[\s\S]*?\}\);/);
assert(proxySnip, '应生成 ElMessage Proxy');
const ElMessage = new Function('window', `${proxySnip[0]}; return ElMessage;`)(global.window);
assert(ElMessage.success('批量删除成功') === 'ok:批量删除成功', 'ElMessage.success 应惰性转发');

console.log('[OK] 解包后导入/导出/批量修改/批量删除运行时钩子齐全');
