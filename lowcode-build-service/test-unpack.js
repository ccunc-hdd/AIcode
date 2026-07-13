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
  // 关键组件应被自动补 ref（至少应出现一个 ref="lc_*_*"）
  if (!/ref="lc_[a-z0-9]+_\d+"/i.test(tmplMatch ? tmplMatch[0] : '')) {
    console.error('[FAIL] 解包后未检测到自动补 ref 的 wrapper');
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
    if (!/treeSource\.startsWith/.test(script) && !/prop_treeTableName\.value\.startsWith/.test(script)) {
      console.error('[FAIL] script 中未见 treeSource.startsWith 或 prop_treeTableName.value.startsWith');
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

// 动态 prop 须 normalize，避免 URL 中 id 变成 [object Object]
console.log('\n==================== lc-form :id 绑定 ref ====================');
{
  const formRefId = `<template>
  <div>
    <lc-form table-name="lc_jcxxtbjd" mode="edit" :id="recordId" />
  </div>
</template>
<script setup>
import { ref } from 'vue'
const recordId = ref('123')
</script>
`;
  const r = unpackVueSource(formRefId);
  if (!r.unpacked) {
    console.error('[FAIL] lc-form 未解包');
    ok = false;
  } else {
    const script = (r.vueSource.match(/<script setup>([\s\S]*?)<\/script>/) || [])[1] || '';
    let pass = true;
    if (!/__unpackNormalizeProp/.test(script)) {
      console.error('[FAIL] 未见 __unpackNormalizeProp');
      pass = false;
    }
    if (!/prop_id\s*=\s*computed\(\(\)\s*=>\s*__unpackNormalizeProp\(["']id["'],\s*recordId\)/.test(script)) {
      console.error('[FAIL] prop_id 未 normalize');
      pass = false;
    }
    if (!/immediate:\s*true/.test(script)) {
      console.error('[FAIL] innerMode watch 缺少 immediate');
      pass = false;
    }
    if (pass) console.log('[OK] 动态 id prop 已 normalize');
    ok = ok && pass;
  }
}

console.log('\n==================== lc-form 未传 mode ====================');
{
  const formNoMode = `<template>
  <div><lc-form table-name="lc_jcxxtbjd" :id="recordId" /></div>
</template>
<script setup>
import { computed } from 'vue'
const recordId = computed(() => '1')
const formMode = computed(() => 'view')
</script>
`;
  const r = unpackVueSource(formNoMode);
  const script = (r.vueSource.match(/<script setup>([\s\S]*?)<\/script>/) || [])[1] || '';
  const pass = r.unpacked && /prop_mode\s*=\s*computed\(\(\)\s*=>\s*__unpackNormalizeProp\(["']mode["']/.test(script)
    && /typeof formMode/.test(script);
  if (!pass) {
    console.error('[FAIL] 未传 mode 时未从 formMode 推断');
    ok = false;
  } else {
    console.log('[OK] 未传 mode 时自动推断');
  }
}

console.log('\n==================== lc-form :extra-data="extraData"（defineProps） ====================');
{
  const formExtraData = `<template>
  <div><lc-form table-name="doc_order" :id="recordId" :mode="formMode" :extra-data="extraData" /></div>
</template>
<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
const route = useRoute()
const props = defineProps({
  id: [String, Number],
  mode: { type: String, default: 'add' },
  extraData: { type: Object, default: () => ({}) }
})
const recordId = computed(() => props.id || route.query.id || '')
const formMode = computed(() => props.mode || route.query.mode || 'add')
</script>
`;
  const r = unpackVueSource(formExtraData);
  const script = (r.vueSource.match(/<script setup>([\s\S]*?)<\/script>/) || [])[1] || '';
  const pass = r.unpacked
    && /prop_extraData\s*=\s*computed\(\(\)\s*=>\s*__unpackNormalizeProp\(["']extraData["']/.test(script)
    && /props\.extraData/.test(script)
    && !/__unpackNormalizeProp\("extraData", extraData\)/.test(script);
  if (!pass) {
    console.error('[FAIL] extraData 未回退到 props.extraData');
    ok = false;
  } else {
    console.log('[OK] extraData 已安全回退 props.extraData');
  }
}

console.log('\n==================== lc-list 左树点击传 id ====================');
{
  const listTree = `<template>
  <div>
    <lc-list
      table-name="lc_test"
      :show-tree="true"
      tree-table-name="lc_test"
      tree-relation-field="category_id"
    />
  </div>
</template>
<script setup></script>`;
  const r = unpackVueSource(listTree);
  const script = (r.vueSource.match(/<script setup>([\s\S]*?)<\/script>/) || [])[1] || '';
  let pass = r.unpacked;
  if (!/nodeData\.label/.test(script.match(/handleTreeNodeClick[\s\S]{0,500}/)?.[0] || '')) {
    // ok - should not prefer label
  } else {
    console.error('[FAIL] handleTreeNodeClick 使用了 label');
    pass = false;
  }
  if (!/nodeData\.id/.test(script)) {
    console.error('[FAIL] handleTreeNodeClick 未使用 nodeData.id');
    pass = false;
  }
  if (!/\/system\/categoryTree\/tree/.test(script)) {
    console.error('[FAIL] loadTreeData 未走分类树接口');
    pass = false;
  }
  if (pass) console.log('[OK] 左树点击传 id + 默认分类树');
  ok = ok && pass;
}

// lc-relate-form-list 解包后应二次解包内容区的 lc-form / lc-list
console.log('\n==================== lc-relate-form-list 嵌套解包 ====================');
{
  const relateHost = `<template>
  <div>
    <lc-relate-form-list table-name="lc_main" :id="activeId" />
  </div>
</template>
<script setup>
import { ref } from 'vue'
const activeId = ref('1')
</script>
`;
  const r = unpackVueSource(relateHost);
  let pass = true;
  if (!r.unpacked) {
    console.error('[FAIL] lc-relate-form-list 未解包');
    pass = false;
  } else {
    const src = r.vueSource;
    if (/<lc-relate-form-list[\s>]/i.test(src)) {
      console.error('[FAIL] 解包后仍含 <lc-relate-form-list>');
      pass = false;
    }
    if (/<lc-form[\s>]/i.test(src)) {
      console.error('[FAIL] 解包后仍含 <lc-form>（嵌套未二次解包）');
      pass = false;
    }
    if (/<lc-list[\s>]/i.test(src)) {
      console.error('[FAIL] 解包后仍含 <lc-list>（嵌套未二次解包）');
      pass = false;
    }
    if (!/解包自 lc-relate-form-list/.test(src)) {
      console.error('[FAIL] 未见 relate-form-list 解包脚本段');
      pass = false;
    }
    if (!/<!--\s*LC_BLOCK:\s*lc_lcrelateformlist_1\s*-->/.test(src)) {
      console.error('[FAIL] 未见 lc-relate-form-list LC_BLOCK 模板注释');
      pass = false;
    }
    if (!/<!--\s*LC_BLOCK:\s*lc_lcform_1\s*-->/.test(src) && !/<!--\s*LC_BLOCK:\s*lc_lclist_1\s*-->/.test(src)) {
      console.error('[FAIL] 未见 lc-form/lc-list LC_BLOCK 模板注释');
      pass = false;
    }
    if (!/解包自 lc-form/.test(src) && !/解包自 lc-list/.test(src)) {
      console.error('[FAIL] 未见 lc-form/lc-list 二次解包脚本段');
      pass = false;
    }
    if (/v-else-if="!lc_lcrelateformlist[^"]*fieldConfigs\.length === 0"/.test(src)) {
      console.error('[FAIL] tabs 解包后 empty-wrapper 仍为 v-else-if（会破坏 Vue 条件链）');
      pass = false;
    }
    if (pass) {
      console.log('[OK] relate-form-list 嵌套 lc-form/lc-list 已二次解包, count=', r.count);
    }
  }
  ok = ok && pass;
}

// collapse 模式：内层 lc 在 v-for 中，解包后应保留标签（运行时多面板兼容）
console.log('\n==================== lc-relate-form-list collapse 保留内层 lc ====================');
{
  const relateCollapse = `<template>
  <div>
    <lc-relate-form-list table-name="lc_main" :id="activeId" display-mode="collapse" />
  </div>
</template>
<script setup>
import { ref } from 'vue'
const activeId = ref('1')
</script>
`;
  const r = unpackVueSource(relateCollapse);
  let pass = true;
  if (!r.unpacked) {
    console.error('[FAIL] collapse 模式 relate-form-list 未解包');
    pass = false;
  } else {
    const src = r.vueSource;
    if (/<lc-relate-form-list[\s>]/i.test(src)) {
      console.error('[FAIL] collapse 解包后仍含 <lc-relate-form-list>');
      pass = false;
    }
    if (!/<lc-form[\s>]/i.test(src) && !/<lc-list[\s>]/i.test(src)) {
      console.error('[FAIL] collapse 模式内层 lc-form/lc-list 被错误移除');
      pass = false;
    }
    if (/解包自 lc-form/.test(src) || /解包自 lc-list/.test(src)) {
      console.error('[FAIL] collapse 模式不应二次解包 v-for 内 lc-form/lc-list');
      pass = false;
    }
    if (pass) console.log('[OK] collapse 模式保留 v-for 内 lc 标签');
  }
  ok = ok && pass;
}

// tabs 模式：SCSS 嵌套样式应展平，:deep 保留供宿主 scoped 样式穿透子组件
console.log('\n==================== lc-relate-form-list SCSS 样式展平 ====================');
{
  const r = unpackVueSource(`<template><div><lc-relate-form-list table-name="lc_main" :id="activeId" /></div></template><script setup>import { ref } from 'vue'; const activeId = ref('1')</script>`);
  const style = (r.vueSource.match(/<style[^>]*>([\s\S]*)<\/style>/) || [])[1] || '';
  let pass = true;
  if (!/relate-tabs-layout/.test(r.vueSource)) {
    console.error('[FAIL] 解包后缺少 relate-tabs-layout 容器');
    pass = false;
  }
  if (/\.shared-relate-content[^{]+\{[^}]*\.lc_lcrelateformlist-wrapper/.test(style)) {
    console.error('[FAIL] SCSS 嵌套未展平');
    pass = false;
  }
  if (!/\.lc_lcrelateformlist-wrapper \.shared-relate-content/.test(style) || !/overflow-y:\s*auto/.test(style)) {
    console.error('[FAIL] 未见展平后的 shared-relate-content 滚动样式');
    pass = false;
  }
  if (pass) console.log('[OK] relate-form-list SCSS 已展平，shared-relate-content 滚动样式可用');
  ok = ok && pass;
}

console.log('\n==================== 结果 ====================');
console.log(ok ? 'ALL PASS' : 'SOME FAILED');
process.exit(ok ? 0 : 1);
