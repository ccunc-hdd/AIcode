const assert = require('assert');
const { parse: parseSfc } = require('@vue/compiler-sfc');
const {
  repairBrokenNewlineRegexLiterals,
  repairMultilineStringLiterals,
  repairVueSourceMultilineStringLiterals,
} = require('./vue-script-sanitize');

function assertParses(vueSource) {
  const sanitized = repairVueSourceMultilineStringLiterals(vueSource);
  const { errors } = parseSfc(sanitized, { filename: 'Page.vue' });
  assert.strictEqual(errors.length, 0, errors.map((e) => e.message).join('\n'));
}

const broken = `<template><div/></template>
<script setup>
setTimeout(() => {
  const replies = {
    workbench: '推理过程：分析当前用户
返回内容：课程审核提醒',
    message: \`推理过程：逐条分析
返回内容：共 \${messages.value.length} 条\`,
  };
}, 1000);
</script>`;

const repaired = repairVueSourceMultilineStringLiterals(broken);
assert.ok(repaired.includes('\\n'), 'should escape newline in single-quoted string');
assert.ok(repaired.includes('`推理过程：逐条分析\n返回内容'), 'template literal should stay multiline');
assertParses(broken);
assertParses(repaired);

const scriptOnly = repairMultilineStringLiterals("const x = 'a\nb';");
assert.strictEqual(scriptOnly, "const x = 'a\\nb';");

// /\r?\n/ 被解成真实 CR + '?' + LF
const cr = String.fromCharCode(13);
const lf = String.fromCharCode(10);
const brokenRegexVue =
  '<template><div/></template>\n'
  + '<script setup>\n'
  + `const lines = text.split(/${cr}?${lf}/).map((s) => s.trim()).filter(Boolean)\n`
  + '</script>';

const fixedViaSanitize = repairVueSourceMultilineStringLiterals(brokenRegexVue);
assert.ok(fixedViaSanitize.includes('/\\u000d?\\u000a/'), `got: ${fixedViaSanitize}`);
assertParses(brokenRegexVue);

const direct = repairBrokenNewlineRegexLiterals(`split(/${cr}?${lf}/)`);
assert.strictEqual(direct, 'split(/\\u000d?\\u000a/)');

console.log('[OK] vue-script-sanitize tests passed');

