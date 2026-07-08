/**
 * unpack.js smoke test：单/多实例 lc-form 解包 + 解包后 SFC 语法校验。
 * 运行：node test-unpack.js
 */
const { unpackVueSource } = require('./unpack.js');
const { validateVueSource } = require('./build.js');

function run(name, source) {
  console.log('\n==================== ' + name + ' ====================');
  let res;
  try {
    res = unpackVueSource(source);
  } catch (e) {
    console.error('[FAIL] 解包抛异常:', e.stack || e.message);
    return false;
  }
  if (!res.unpacked) {
    console.error('[FAIL] 未解包:', res.message);
    return false;
  }
  console.log('[OK] 解包完成，实例数=', res.count);
  // 顶层不应残留 lc- 业务标签
  const tmplMatch = res.vueSource.match(/<template>[\s\S]*?<\/template>/);
  if (/<lc-form\b/i.test(tmplMatch ? tmplMatch[0] : '')) {
    console.error('[FAIL] 解包后仍含 <lc-form> 标签');
    return false;
  }
  // 解包后 SFC 语法校验
  try {
    validateVueSource(res.vueSource);
    console.log('[OK] validateVueSource 通过');
  } catch (e) {
    console.error('[FAIL] 解包后 SFC 校验失败:', e.message);
    console.log('--- 生成源码（前 3000 字） ---\n' + res.vueSource.slice(0, 3000));
    return false;
  }
  return true;
}

const single = `<template>
  <div class="page-container">
    <lc-form table-name="doc_order" mode="add" :id="recordId" />
  </div>
</template>

<script setup>
import { ref } from 'vue'
const recordId = ref(1)
</script>

<style scoped>
.page-container { padding: 20px; }
</style>
`;

const multi = `<template>
  <div class="page-container">
    <lc-form table-name="doc_order" mode="add" />
    <lc-form table-name="doc_audit" mode="edit" :id="auditId" />
  </div>
</template>

<script setup>
import { ref } from 'vue'
const auditId = ref(9)
</script>

<style scoped>
.page-container { padding: 20px; }
</style>
`;

const vforKept = `<template>
  <div>
    <div v-for="it in list" :key="it.id">
      <lc-form :table-name="it.relate" />
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
const list = ref([])
</script>
`;

// props 同名冲突用例：LcList 内部存在 showSearch 状态，同时也有 props.showSearch
const listPropCollision = `<template>
  <div class="page-container">
    <lc-list :show-search="true" />
  </div>
</template>

<script setup>
</script>
`;

let ok = true;
ok = run('单实例 lc-form', single) && ok;
ok = run('多实例 lc-form', multi) && ok;
ok = run('lc-list props 同名冲突', listPropCollision) && ok;

// lc-list 解包后不得保留 ./DynamicRenderer.vue 相对路径（会导致发布 Vite 找不到文件）
console.log('\n==================== lc-list DynamicRenderer 路径改写 ====================');
{
  const rList = unpackVueSource(listPropCollision);
  if (!rList.unpacked) {
    console.error('[FAIL] lc-list 未解包');
    ok = false;
  } else if (/from\s+['"]\.\/DynamicRenderer\.vue['"]/.test(rList.vueSource)) {
    console.error('[FAIL] 仍含相对路径 ./DynamicRenderer.vue');
    ok = false;
  } else if (!/from\s+['"]@\/components\/lowCode\/DynamicRenderer\.vue['"]/.test(rList.vueSource)) {
    console.error('[FAIL] 未改写为 @/components/lowCode/DynamicRenderer.vue');
    console.log(rList.vueSource.match(/import\s+.*DynamicRenderer.*/)?.[0] || '(无 DynamicRenderer import)');
    ok = false;
  } else {
    console.log('[OK] DynamicRenderer 已改写为 @/components/lowCode/...');
  }
}

// v-for 内 lc-form 应保留（不解包）
console.log('\n==================== v-for 内 lc-form（应保留） ====================');
const r3 = unpackVueSource(vforKept);
if (!r3.unpacked && /未发现/.test(r3.message)) {
  console.log('[OK] v-for 内 lc-form 未被解包（符合预期）');
} else {
  console.error('[FAIL] v-for 内 lc-form 被错误解包');
  ok = false;
}

// props 解包后：script 必须 .value，template 不加 .value；裸 prop 名须改写
console.log('\n==================== lc-list props .value 解包 ====================');
{
  const listHost = `<template>
  <div>
    <lc-list
      table-name="t1"
      :show-tree="true"
      tree-table-name="reportyear"
      :custom-columns="customCols"
    />
  </div>
</template>
<script setup>
import { ref } from 'vue'
const customCols = [{ columnName: 'a', columnComment: 'A' }]
</script>
`;
  const rListProp = unpackVueSource(listHost);
  if (!rListProp.unpacked) {
    console.error('[FAIL] lc-list 未解包');
    ok = false;
  } else {
    const src = rListProp.vueSource;
    const scriptMatch = src.match(/<script setup>([\s\S]*?)<\/script>/);
    const script = scriptMatch ? scriptMatch[1] : '';
    const tmplMatch = src.match(/<template>([\s\S]*?)<\/template>/);
    const tmpl = tmplMatch ? tmplMatch[1] : '';
    let pass = true;
    if (/prop_treeTableName\.startsWith/.test(script)) {
      console.error('[FAIL] script 中 prop_treeTableName.startsWith 缺 .value');
      pass = false;
    }
    if (!/prop_treeTableName\.value\.startsWith/.test(script)) {
      console.error('[FAIL] script 中未见 prop_treeTableName.value.startsWith');
      pass = false;
    }
    if (/listColumns\.value\s*=\s*[^\n;]*prop_customColumns\s*[;\n]/.test(script)
      && !/listColumns\.value\s*=\s*[^\n;]*prop_customColumns\.value/.test(script)) {
      console.error('[FAIL] listColumns 赋值为整个 Ref，未取 .value');
      pass = false;
    }
    if (!/listColumns\.value\s*=\s*[^\n;]*prop_customColumns\.value/.test(script)) {
      console.error('[FAIL] 未见 listColumns.value = ...prop_customColumns.value');
      pass = false;
    }
    // template 应把裸 showTree 改成 prop_showTree，且不加 .value
    if (!/prop_showTree/.test(tmpl)) {
      console.error('[FAIL] template 未将裸 prop showTree 改写为 prop_showTree');
      pass = false;
    }
    if (/prop_showTree\.value/.test(tmpl)) {
      console.error('[FAIL] template 中不应出现 prop_showTree.value');
      pass = false;
    }
    if (pass) console.log('[OK] script .value + template 裸 prop 改写正确');
    ok = ok && pass;
  }
}

console.log('\n==================== 结果 ====================');
console.log(ok ? 'ALL PASS' : 'SOME FAILED');
process.exit(ok ? 0 : 1);
