/**
 * unpack.js smoke test：单/多实例 lc-form 解包 + 解包后 SFC 语法校验。
 * 运行：node test-unpack.js
 */
const { unpackVueSource, injectInstanceMetadata, fixTemplateAutoUnwrapExpr, relaxStaticQueryFormVisibility, injectNestedRelateListTableWatch, injectNestedRelateColumns } = require('./unpack.js');
const { validateVueSource } = require('./build.js');

// 单元：模板表达式迁入 script 须补 .value
{
  const cases = [
    ['lc_lcrelateformlist_1_activeField.relate', 'lc_lcrelateformlist_1_activeField.value?.relate'],
    ['lc_lcrelateformlist_1_activeField.columnName', 'lc_lcrelateformlist_1_activeField.value?.columnName'],
    ['lc_lcrelateformlist_1_activeField.value?.relate', 'lc_lcrelateformlist_1_activeField.value?.relate'],
    [
      'lc_lcrelateformlist_1_extraFormDataForField(lc_lcrelateformlist_1_activeField)',
      'lc_lcrelateformlist_1_extraFormDataForField(lc_lcrelateformlist_1_activeField.value)'
    ],
    // defaultQueryParams 对象字面量：prop/currentMainId 须 .value，否则 axios 序列化 Ref 内部字段
    [
      `{
                relateMainTable: lc_lcrelateformlist_1_prop_tableName,
                relateMainId: lc_lcrelateformlist_1_currentMainId,
                relateFieldName: 'xtgzjh_ids'
              }`,
      `{
                relateMainTable: lc_lcrelateformlist_1_prop_tableName.value,
                relateMainId: lc_lcrelateformlist_1_currentMainId.value,
                relateFieldName: 'xtgzjh_ids'
              }`
    ],
    [
      `{
                relateMainTable: lc_lcrelateformlist_1_prop_tableName,
                relateMainId: lc_lcrelateformlist_1_currentMainId,
                relateFieldName: lc_lcrelateformlist_1_activeField.columnName
              }`,
      `{
                relateMainTable: lc_lcrelateformlist_1_prop_tableName.value,
                relateMainId: lc_lcrelateformlist_1_currentMainId.value,
                relateFieldName: lc_lcrelateformlist_1_activeField.value?.columnName
              }`
    ],
    ['lc_lcrelateformlist_1_prop_viewType', 'lc_lcrelateformlist_1_prop_viewType.value'],
    ['lc_lcrelateformlist_1_prop_tableName.value', 'lc_lcrelateformlist_1_prop_tableName.value'],
  ];
  let helperOk = true;
  for (const [input, expect] of cases) {
    const got = fixTemplateAutoUnwrapExpr(input);
    if (got !== expect) {
      console.error('[FAIL] fixTemplateAutoUnwrapExpr:', input, '=>', got, '期望', expect);
      helperOk = false;
    }
  }
  if (helperOk) console.log('[OK] fixTemplateAutoUnwrapExpr');
  else process.exitCode = 1;
}

// 单元：__unpackNormalizeProp 对 defaultQueryParams 嵌套 Ref 深度解包
{
  const unref = (v) => (v && typeof v === 'object' && 'value' in v && ('__v_isRef' in v || 'dep' in v || '_value' in v) ? v.value : (v && v.__v_isRef ? v.value : v));
  // 与 unpack 注入的 helper 行为对齐的精简版（仅测深度 unref 分支）
  function __unpackNormalizeProp(propName, val) {
    const v = unref(val);
    if (v == null || v === '') return v;
    if (propName === 'id') {
      if (typeof v === 'object') return v.id ?? v.recordId ?? '';
      return v;
    }
    if (propName === 'mode') {
      if (typeof v === 'object') return String(v.mode ?? v.value ?? 'add');
      return String(v);
    }
    if (v && typeof v === 'object' && !Array.isArray(v) && Object.getPrototypeOf(v) === Object.prototype) {
      const out = {};
      for (const k of Object.keys(v)) {
        out[k] = unref(v[k]);
      }
      return out;
    }
    return v;
  }
  const tableRef = { __v_isRef: true, value: 'lc_jcxxtbjd' };
  const idRef = { __v_isRef: true, value: '338187988381077504' };
  const got = __unpackNormalizeProp('defaultQueryParams', {
    relateMainTable: tableRef,
    relateMainId: idRef,
    relateFieldName: 'xtgzjh_ids'
  });
  if (got.relateMainTable !== 'lc_jcxxtbjd' || got.relateMainId !== '338187988381077504' || got.relateFieldName !== 'xtgzjh_ids') {
    console.error('[FAIL] __unpackNormalizeProp deep unref:', got);
    process.exitCode = 1;
  } else {
    console.log('[OK] __unpackNormalizeProp deep unref defaultQueryParams');
  }
}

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

// props 解包后：runtime opts 动态 prop 用 getter+normalize；模板绑 lc_lclist_N.xxx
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
    if (!/function\s+createLcListRuntime\b/.test(script)) {
      console.error('[FAIL] 未见内联 createLcListRuntime');
      pass = false;
    }
    if (!/const\s+lc_lclist_1\s*=\s*createLcListRuntime\s*\(/.test(script)) {
      console.error('[FAIL] 未见顶层 const lc_lclist_1 = createLcListRuntime');
      pass = false;
    }
    if (!/get\s+customColumns\s*\(\)\s*\{\s*return\s+__unpackNormalizeProp\("customColumns",\s*customCols\)/.test(script)) {
      console.error('[FAIL] customColumns 未以 getter+normalize 注入 opts');
      pass = false;
    }
    // 左树逻辑在工厂内：须能读到 treeTableName / startsWith
    if (!/treeSource\.startsWith/.test(script) && !/o\(['"]treeTableName['"]\)/.test(script)) {
      console.error('[FAIL] runtime 中未见 treeTableName / treeSource.startsWith');
      pass = false;
    }
    // template 对象绑定：裸 showTree → lc_lclist_1.showTree
    if (!/lc_lclist_1\.showTree/.test(tmpl)) {
      console.error('[FAIL] template 未将裸 prop showTree 改写为 lc_lclist_1.showTree');
      pass = false;
    }
    if (/prop_showTree\.value/.test(tmpl) || /lc_lclist_1\.showTree\.value/.test(tmpl)) {
      console.error('[FAIL] template 中不应出现 showTree.value');
      pass = false;
    }
    if (/const\s+lc_lclist_1_getList\s*=/.test(script)) {
      console.error('[FAIL] 不应再生成扁平业务函数 lc_lclist_1_getList');
      pass = false;
    }
    // 标准模式补高度链：解包 wrapper 透传 height，表格区内滚，避免分页被宿主 overflow:hidden 裁切
    if (!/:has\(>\s*\.lc-list-container\.layout-standard\)/.test(src)
        || !/\.layout-standard\s+\.data-view-wrapper\s*\{[^}]*overflow:\s*auto/.test(src)) {
      console.error('[FAIL] lc-list 解包缺少标准模式高度链/内滚样式');
      pass = false;
    }
    if (pass) console.log('[OK] runtime 工厂 + opts getter + template 对象绑定（含高度链）');
    ok = ok && pass;
  }
}

// 宿主 v-if + 兄弟 v-else：条件须迁到根 wrapper，LC_BLOCK 注释须在 wrapper 内
console.log('\n==================== lc-list v-if 与兄弟 v-else 相邻 ====================');
{
  const host = `<template>
  <div>
    <lc-list v-if="recordId" table-name="t1" />
    <el-empty v-else description="请先保存基本信息后再添加计划事项" />
  </div>
</template>
<script setup>
import { ref } from 'vue'
const recordId = ref('')
</script>`;
  const r = unpackVueSource(host);
  let pass = r.unpacked;
  const { parse: parseSfc } = require('@vue/compiler-sfc');
  const { descriptor, errors } = parseSfc(r.vueSource, { filename: 'Page.vue' });
  if (errors && errors.length) {
    console.error('[FAIL] 解包后 SFC 解析失败:', errors.map(e => e.message || e).join('; '));
    pass = false;
  }
  const tmpl = descriptor.template ? descriptor.template.content : '';
  if (!/<div\b[^>]*\bv-if="recordId"[^>]*>/.test(tmpl)) {
    console.error('[FAIL] 宿主 v-if 未迁到解包根 wrapper');
    pass = false;
  }
  // LC_BLOCK 关闭注释不可出现在根 wrapper 之外、紧挨 v-else 之前
  if (/<!--\s*\/LC_BLOCK\s*-->\s*<el-empty\b[^>]*\bv-else/.test(tmpl)) {
    console.error('[FAIL] /LC_BLOCK 仍在 wrapper 外，会隔断 v-if/v-else');
    pass = false;
  }
  if (!/v-if="recordId"[\s\S]*<!--\s*\/LC_BLOCK\s*-->[\s\S]*?<\/div>\s*<el-empty\b[^>]*\bv-else/.test(tmpl)) {
    console.error('[FAIL] 期望结构：带 v-if 的 wrapper（内含 /LC_BLOCK）紧邻 el-empty v-else');
    pass = false;
  }
  if (pass) {
    const { compileTemplate } = require('@vue/compiler-sfc');
    const compiled = compileTemplate({ source: tmpl, filename: 'Page.vue', id: 'vif-else-test' });
    const msgs = (compiled.errors || []).map(e => String(e.message || e));
    if (msgs.some(m => /v-else/.test(m))) {
      console.error('[FAIL] compileTemplate 仍报 v-else 问题:', msgs.join('; '));
      pass = false;
    }
  }
  if (pass) console.log('[OK] v-if 已迁到 wrapper，且不隔断兄弟 v-else');
  ok = ok && pass;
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
    if (!/get\s+id\s*\(\)\s*\{\s*return\s+__unpackNormalizeProp\(["']id["'],\s*recordId\)/.test(script)) {
      console.error('[FAIL] opts.id getter 未 normalize');
      pass = false;
    }
    if (!/immediate:\s*true/.test(script)) {
      console.error('[FAIL] innerMode watch 缺少 immediate');
      pass = false;
    }
    if (!/const\s+lc_lcform_1\s*=\s*createLcFormRuntime/.test(script)) {
      console.error('[FAIL] 未见 createLcFormRuntime 实例');
      pass = false;
    }
    if (pass) console.log('[OK] 动态 id opts getter 已 normalize');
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
  const pass = r.unpacked && /get\s+mode\s*\(\)\s*\{\s*return\s+__unpackNormalizeProp\(["']mode["']/.test(script)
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
    && /get\s+extraData\s*\(\)\s*\{\s*return\s+__unpackNormalizeProp\(["']extraData["']/.test(script)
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

console.log('\n==================== lc-list getList 空串不覆盖 defaultQueryParams ====================');
{
  const listSrc = `<template>
  <div>
    <lc-list table-name="lc_test" :default-query-params="defaultQueryParams" />
  </div>
</template>
<script setup>
const defaultQueryParams = ref({})
</script>`;
  const r = unpackVueSource(listSrc);
  const script = (r.vueSource.match(/<script setup>([\s\S]*?)<\/script>/) || [])[1] || '';
  let pass = r.unpacked;
  if (!/omitEmptyQueryValues\(/.test(script)) {
    console.error('[FAIL] 解包后 getList 未使用 omitEmptyQueryValues');
    pass = false;
  }
  // 不应残留「...default, ...queryParams」裸合并（query 侧未过滤）
  if (/\.\.\.(?:lc_lclist_\d+_prop_defaultQueryParams\.value|props\.defaultQueryParams)\s*,\s*\.\.\.lc_lclist_\d+_queryParams\b/.test(script)) {
    console.error('[FAIL] 解包后仍存在裸 ...queryParams 覆盖 defaultQueryParams');
    pass = false;
  }
  if (pass) console.log('[OK] getList 合并已过滤空串 queryParams');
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
    // 宿主层 relate + 表单「相关信息」内第 2 层 relate 均应解包；禁止第 3 层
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
    if (!/lc_lcrelateformlist_2/.test(src) || !/data-relate-unpack-depth="2"/.test(src)) {
      console.error('[FAIL] 表单内嵌套 relate 应解包为第 2 层 lc_lcrelateformlist_2');
      pass = false;
    }
    if (/lc_lcrelateformlist_3/.test(src) || /data-relate-unpack-depth="3"/.test(src)) {
      console.error('[FAIL] 不应出现第 3 层 relate 解包');
      pass = false;
    }
    if (/v-else-if="!lc_lcrelateformlist[^"]*fieldConfigs\.length === 0"/.test(src)) {
      console.error('[FAIL] tabs 解包后 empty-wrapper 仍为 v-else-if（会破坏 Vue 条件链）');
      pass = false;
    }
    if (pass) {
      console.log('[OK] relate 两层解包（宿主+相关信息），无第 3 层, count=', r.count);
    }
  }
  ok = ok && pass;
}

// 左右分栏：解包后应保留 nav/content 结构；嵌套顶部导航样式一并保留
console.log('\n==================== lc-relate-form-list 左右分栏卡片结构 ====================');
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
    console.error('[FAIL] relate-form-list 未解包');
    pass = false;
  } else {
    const src = r.vueSource;
    // 宿主层已解包；表单内第 2 层 relate 也应解包；禁止第 3 层
    if (!/<!--\s*LC_BLOCK:\s*lc_lcrelateformlist_1\s*-->/.test(src)) {
      console.error('[FAIL] 宿主 relate 未解包');
      pass = false;
    }
    if (!/lc_lcrelateformlist_2/.test(src)) {
      console.error('[FAIL] 表单内嵌套 relate 应解包为第 2 层');
      pass = false;
    }
    if (/lc_lcrelateformlist_3/.test(src)) {
      console.error('[FAIL] 不应解包出第 3 层 relate 实例');
      pass = false;
    }
    if (!/relate-split-layout/.test(src)) {
      console.error('[FAIL] 解包后缺少 relate-split-layout 容器');
      pass = false;
    }
    if (!/relate-nav-panel/.test(src) || !/relate-content-panel/.test(src)) {
      console.error('[FAIL] 解包后缺少左右分栏 nav/content 结构');
      pass = false;
    }
    if (!/is-nav-top/.test(src) || !/useTopNav/.test(src) || !/relate-top-menu/.test(src)) {
      console.error('[FAIL] 解包后缺少嵌套顶部 el-menu 导航');
      pass = false;
    }
    const topMenuChunk = (src.match(/relate-nav-panel--top[\s\S]*?<\/aside>/) || [])[0] || '';
    if (!/el-sub-menu/.test(topMenuChunk) || !/navGroups/.test(topMenuChunk)) {
      console.error('[FAIL] 顶部导航应保留 el-sub-menu 分组');
      pass = false;
    }
    if (!/onTopNavGroupOpen|@open="\w*onTopNavGroupOpen"/.test(src)) {
      console.error('[FAIL] 顶部导航缺少分组 open 时切换内容的处理');
      pass = false;
    }
    if (!/selectNavField/.test(src)) {
      console.error('[FAIL] 解包后缺少 selectNavField 切换方法');
      pass = false;
    }
    if (pass) console.log('[OK] 左右分栏 + 嵌套顶部分组菜单结构已解包');
  }
  ok = ok && pass;
}

// SCSS 嵌套样式应展平，:deep 保留供宿主 scoped 样式穿透子组件
console.log('\n==================== lc-relate-form-list SCSS 样式展平 ====================');
{
  const r = unpackVueSource(`<template><div><lc-relate-form-list table-name="lc_main" :id="activeId" /></div></template><script setup>import { ref } from 'vue'; const activeId = ref('1')</script>`);
  const style = (r.vueSource.match(/<style[^>]*>([\s\S]*)<\/style>/) || [])[1] || '';
  let pass = true;
  if (!/relate-split-layout/.test(r.vueSource)) {
    console.error('[FAIL] 解包后缺少 relate-split-layout 容器');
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

// 静态元数据内联：lc-form / lc-list / lc-relate-form-list 解包后不再请求 businessSimple / relate-fields
console.log('\n==================== 静态元数据内联 ====================');
{
  const sampleColumns = [
    { columnName: 'name', columnComment: '名称', componentType: 'input-text', isList: 1, isQuery: 1, isInsert: 1, isEdit: 1, isDetail: 1, sortOrder: 1 },
    { columnName: 'status', columnComment: '状态', componentType: 'select', isList: 1, isQuery: 0, isInsert: 1, isEdit: 1, isDetail: 1, sortOrder: 2, options: '0:否,1:是' }
  ];
  // 表名由上游提供（页面主表），不从源码提取
  const tableMetadata = {
    columns: { doc_order: sampleColumns },
    mainTableName: 'doc_order'
  };

  // lc-form：列数据写死进源码（共享常量），且不再出现 getBusinessColumns 调用
  const formHost = `<template><div><lc-form table-name="doc_order" mode="add" /></div></template><script setup></script>`;
  const rForm = unpackVueSource(formHost, tableMetadata);
  const formInstBlock = rForm.vueSource.match(/\/\/ --- 解包自 lc-form[\s\S]*?(?=\/\/ --- 解包自|\n<\/script>|$)/)?.[0] || '';
  let pass = rForm.unpacked
    && /const\s+__unpackColumns_doc_order\s*=/.test(rForm.vueSource)
    && /"columnName":"name"/.test(rForm.vueSource)
    && /staticColumns:\s*__unpackColumns_doc_order/.test(formInstBlock)
    && /const\s+lc_lcform_1\s*=\s*createLcFormRuntime/.test(formInstBlock)
    && !/await\s+\w*metadataStore\.getBusinessColumns/.test(formInstBlock);
  if (!pass) {
    console.error('[FAIL] lc-form 未写死静态 columns（opts.staticColumns）');
    ok = false;
  } else {
    console.log('[OK] lc-form 已写死静态 columns，无 getBusinessColumns 调用');
  }

  // lc-list：opts.staticColumns 引用共享常量；工厂内仍可有 getBusinessColumns 定义
  const listHost = `<template><div><lc-list table-name="doc_order" /></div></template><script setup></script>`;
  const rList = unpackVueSource(listHost, tableMetadata);
  const listBlock = rList.vueSource.match(/\/\/ --- 解包自 lc-list[\s\S]*?(?=\/\/ --- 解包自|\n<\/script>|$)/)?.[0] || '';
  pass = rList.unpacked
    && /const\s+__unpackColumns_doc_order\s*=/.test(rList.vueSource)
    && /"columnName":"name"/.test(rList.vueSource)
    && /staticColumns:\s*__unpackColumns_doc_order/.test(listBlock)
    && /instanceId:\s*["']lc_lclist_1["']/.test(listBlock)
    && /const\s+lc_lclist_1\s*=\s*createLcListRuntime/.test(listBlock)
    && !/await\s+\w*metadataStore\.getBusinessColumns/.test(listBlock);
  if (!pass) {
    console.error('[FAIL] lc-list 未写死静态 columns（opts.staticColumns）');
    ok = false;
  } else {
    console.log('[OK] lc-list 已写死静态 columns，无 getBusinessColumns 调用');
  }

  // lc-list 动态 :table-name：表名由上游主表提供，仍应写死
  const listDynHost = `<template><div><lc-list :table-name="tbl" /></div></template><script setup>import { ref } from 'vue'; const tbl = ref('doc_order')</script>`;
  const rListDyn = unpackVueSource(listDynHost, tableMetadata);
  const listDynBlock = rListDyn.vueSource.match(/\/\/ --- 解包自 lc-list[\s\S]*?(?=\/\/ --- 解包自|\n<\/script>|$)/)?.[0] || '';
  pass = rListDyn.unpacked
    && /"columnName":"name"/.test(rListDyn.vueSource)
    && /staticColumns:\s*__unpackColumns_doc_order/.test(listDynBlock)
    && !/await\s+\w*metadataStore\.getBusinessColumns/.test(listDynBlock);
  if (!pass) {
    console.error('[FAIL] lc-list 动态 :table-name 未按主表写死');
    ok = false;
  } else {
    console.log('[OK] lc-list 动态 :table-name 已按主表写死');
  }

  // lc-list customColumns：仍需写死（消除 businessSimple）
  const listCustomHost = `<template><div><lc-list table-name="doc_order" :custom-columns="myCols" /></div></template><script setup>import { ref } from 'vue'; const myCols = ref([])</script>`;
  const rListCustom = unpackVueSource(listCustomHost, tableMetadata);
  const listCustomBlock = rListCustom.vueSource.match(/\/\/ --- 解包自 lc-list[\s\S]*?(?=\/\/ --- 解包自|\n<\/script>|$)/)?.[0] || '';
  if (rListCustom.unpacked
      && /"columnName":"name"/.test(rListCustom.vueSource)
      && /staticColumns:\s*__unpackColumns_doc_order/.test(listCustomBlock)
      && !/await\s+\w*metadataStore\.getBusinessColumns/.test(listCustomBlock)) {
    console.log('[OK] lc-list customColumns 仍按主表写死，消除 businessSimple');
  } else {
    console.error('[FAIL] lc-list customColumns 也应写死 getBusinessColumns');
    ok = false;
  }

  // lc-relate-form-list：权限相关，不静态内联；必须保留运行时 getRelateFields 接口调用
  const relateHost = `<template><div><lc-relate-form-list table-name="doc_order" :id="activeId" /></div></template><script setup>import { ref } from 'vue'; const activeId = ref('1')</script>`;
  const rRelate = unpackVueSource(relateHost, tableMetadata);
  pass = rRelate.unpacked
    && /getRelateFields\(/.test(rRelate.vueSource)
    && !/__staticRelateFields/.test(rRelate.vueSource);
  if (!pass) {
    console.error('[FAIL] lc-relate-form-list 应保留 getRelateFields 接口、不静态内联');
    ok = false;
  } else {
    console.log('[OK] lc-relate-form-list 保留 getRelateFields 接口（按权限过滤）');
  }

  // relate（tabs 默认）内层 lc-form/lc-list 指向子表（:table-name="activeField.relate"），
  // form 改读 subColumns；list 走 createLcListRuntime + 动态 tableName（工厂内 watch）
  const rNest = unpackVueSource(relateHost, tableMetadata);
  const nestedFormMatch = rNest.vueSource.match(/\/\/ --- 解包自 lc-form[\s\S]*?(?=\/\/ --- 解包自|\n<\/script>|$)/);
  const nestedListMatch = rNest.vueSource.match(/\/\/ --- 解包自 lc-list[\s\S]*?(?=\/\/ --- 解包自|\n<\/script>|$)/);
  const nestedFormBlock = nestedFormMatch ? nestedFormMatch[0] : '';
  const nestedListBlock = nestedListMatch ? nestedListMatch[0] : '';
  pass = rNest.unpacked
    && /解包自 lc-form/.test(rNest.vueSource)
    && /activeField(?:\.value)?\?\.subColumns/.test(nestedFormBlock)
    && !/getBusinessColumns/.test(nestedFormBlock)
    && !/"columnName":"name"/.test(nestedFormBlock);
  if (!pass) {
    console.error('[FAIL] relate 内层子表 lc-form 应读 activeField.subColumns，不得 getBusinessColumns/主表列');
    ok = false;
  } else {
    console.log('[OK] relate 内层 lc-form 改用 activeField.subColumns，无 getBusinessColumns');
  }
  // 模板 activeField.relate 迁入 script 须显式 .value，否则提交 URL 为 /lowCode/data/undefined → 模型不存在
  pass = /get\s+tableName\s*\(\)\s*\{\s*return\s+__unpackNormalizeProp\("tableName",\s*lc_lcrelateformlist_\d+_activeField\.value\?\.relate\)/.test(nestedFormBlock)
    && /extraFormDataForField\(lc_lcrelateformlist_\d+_activeField\.value\)/.test(nestedFormBlock);
  if (!pass) {
    console.error('[FAIL] relate 内层 lc-form 的 tableName/extraData 须用 activeField.value');
    ok = false;
  } else {
    console.log('[OK] relate 内层 lc-form tableName/extraData 使用 activeField.value');
  }
  pass = /解包自 lc-list/.test(rNest.vueSource)
    && /const\s+lc_lclist_\d+\s*=\s*createLcListRuntime/.test(nestedListBlock)
    && /get\s+tableName\s*\(\)\s*\{\s*return\s+__unpackNormalizeProp\("tableName",\s*lc_lcrelateformlist_\d+_activeField\.value\?\.relate\)/.test(nestedListBlock)
    && /watch\(\s*\(\)\s*=>\s*o\(['"]tableName['"]\)/.test(rNest.vueSource)
    && !/"columnName":"name"/.test(nestedListBlock);
  if (!pass) {
    console.error('[FAIL] relate 内层子表 lc-list 应 createLcListRuntime + 动态 tableName，工厂含 tableName watch');
    ok = false;
  } else {
    console.log('[OK] relate 内层 lc-list 使用 createLcListRuntime + tableName watch');
  }
  pass = /get\s+tableName\s*\(\)\s*\{\s*return\s+__unpackNormalizeProp\("tableName",\s*lc_lcrelateformlist_\d+_activeField\.value\?\.relate\)/.test(nestedListBlock)
    && /extraFormDataForField\(lc_lcrelateformlist_\d+_activeField\.value\)/.test(nestedListBlock);
  if (!pass) {
    console.error('[FAIL] relate 内层 lc-list 的 tableName/extraFormData 须用 activeField.value');
    ok = false;
  } else {
    console.log('[OK] relate 内层 lc-list tableName/extraFormData 使用 activeField.value');
  }

  // 顶层 form/list：有 columns 时 template 字段静态展开
  const formTmpl = (rForm.vueSource.match(/<template>([\s\S]*)<\/template>\s*<script/) || ['', ''])[1];
  const listTmpl = (rList.vueSource.match(/<template>([\s\S]*)<\/template>\s*<script/) || ['', ''])[1];
  pass = !/v-for="col in lc_lcform_\d+(?:_|\.)activeColumns"/.test(formTmpl)
    && /label="名称"/.test(formTmpl)
    && /prop="name"/.test(formTmpl)
    && /v-model="lc_lcform_\d+\.form\.name"/.test(formTmpl);
  if (!pass) {
    console.error('[FAIL] lc-form 应静态展开 activeColumns（字面量 label/prop/v-model）');
    ok = false;
  } else {
    console.log('[OK] lc-form 已静态展开表单字段');
  }
  pass = !/v-for="col in[^"]*lc_lclist_\d+(?:_|\\.)listColumns/.test(listTmpl)
    && /label="名称"/.test(listTmpl)
    && /prop="name"/.test(listTmpl)
    && /lc_lclist_1\./.test(listTmpl);
  if (!pass) {
    console.error('[FAIL] lc-list 应静态展开 listColumns');
    ok = false;
  } else {
    console.log('[OK] lc-list 已静态展开列表列');
  }
}

// relateFields：tabs 拆面板 + 子表 form/list 字段展开；仍保留 getRelateFields
console.log('\n==================== relateFields 拆面板+字段展开 ====================');
{
  const childCols = [
    { columnName: 'title', columnComment: '标题', componentType: 'input-text', isList: 1, isQuery: 1, isInsert: 1, isDetail: 1, sortOrder: 1 },
    { columnName: 'amt', columnComment: '金额', componentType: 'input-number', isList: 1, isQuery: 0, isInsert: 1, isDetail: 1, sortOrder: 2 }
  ];
  const mainCols = [
    { columnName: 'name', columnComment: '名称', componentType: 'input-text', isList: 1, isQuery: 1, isInsert: 1, isDetail: 1, sortOrder: 1 }
  ];
  const tableMetadata = {
    mainTableName: 'doc_order',
    columns: { doc_order: mainCols, child_order: childCols },
    relateFields: [
      { columnName: 'rel_one', columnComment: '一对一', relate: 'child_order', selectLimit: 1, subColumns: childCols },
      { columnName: 'rel_many', columnComment: '一对多', relate: 'child_order', selectLimit: 0, subColumns: childCols }
    ]
  };
  const relateHost = `<template><div><lc-relate-form-list table-name="doc_order" :id="activeId" /></div></template><script setup>import { ref } from 'vue'; const activeId = ref('1')</script>`;
  let rSplit;
  try {
    rSplit = unpackVueSource(relateHost, tableMetadata);
    validateVueSource(rSplit.vueSource);
  } catch (e) {
    console.error('[FAIL] relateFields 拆面板解包/校验异常:', e.message || e);
    ok = false;
    rSplit = null;
  }
  if (rSplit) {
    const tmpl = (rSplit.vueSource.match(/<template>([\s\S]*)<\/template>\s*<script/) || ['', ''])[1];
    let pass = rSplit.unpacked
      && /activeTab === 'rel_one'/.test(tmpl)
      && /activeTab === 'rel_many'/.test(tmpl)
      && !/v-if="[^"]*activeField[^"]*"\s+class="tab-content-pane shared-relate-content"/.test(tmpl)
      && /getRelateFields\(/.test(rSplit.vueSource)
      && /label="标题"/.test(tmpl)
      && !/v-for="col in lc_lcform_\d+_activeColumns"/.test(tmpl)
      && /prop="title"/.test(tmpl);
    if (!pass) {
      console.error('[FAIL] relateFields 应拆 tabs 面板并展开子表 form/list 字段');
      ok = false;
    } else {
      console.log('[OK] relateFields 已拆面板，子表 form/list 字段已展开，保留 getRelateFields');
    }
    // 嵌套 lc-list 的 defaultQueryParams 须解包 prop_tableName / currentMainId，避免关联查询传 Ref
    pass = /get\s+defaultQueryParams\s*\(\)\s*\{\s*return\s+__unpackNormalizeProp\("defaultQueryParams",\s*\{[^}]*relateMainTable:\s*lc_lcrelateformlist_\d+_prop_tableName\.value[^}]*relateMainId:\s*lc_lcrelateformlist_\d+_currentMainId\.value/s.test(rSplit.vueSource);
    if (!pass) {
      console.error('[FAIL] 嵌套 lc-list defaultQueryParams 须使用 prop_tableName.value / currentMainId.value');
      const m = rSplit.vueSource.match(/defaultQueryParams[\s\S]{0,400}/);
      if (m) console.error('--- snippet ---\n' + m[0]);
      ok = false;
    } else {
      console.log('[OK] 嵌套 lc-list defaultQueryParams 已解包 Ref');
    }
  }
}

// 多实例 relate：各自按 tableName 过滤 relateFields，禁止嵌套实例吃到主表/全局面板
console.log('\n==================== relateFields 按实例表过滤 ====================');
{
  const host = `<template>
  <div>
    <lc-relate-form-list table-name="main_tbl" :id="activeId" />
    <lc-relate-form-list table-name="child_a" :id="childId" nav-position="top" />
  </div>
</template>
<script setup>
import { ref } from 'vue'
const activeId = ref('1')
const childId = ref('2')
</script>`;
  const meta = {
    mainTableName: 'main_tbl',
    columns: {
      main_tbl: [
        { columnName: 'rel_a', columnComment: '关联A', componentType: 'input-relate', relate: 'child_a', selectLimit: 1, isInsert: 1, isEdit: 1, isDetail: 1, sortOrder: 1 }
      ],
      child_a: [
        { columnName: 'rel_b1', columnComment: '子1', componentType: 'input-relate', relate: 'child_b', selectLimit: 1, isInsert: 1, isEdit: 1, isDetail: 1, sortOrder: 1 },
        { columnName: 'rel_b2', columnComment: '子2', componentType: 'input-relate', relate: 'child_c', selectLimit: 1, isInsert: 1, isEdit: 1, isDetail: 1, sortOrder: 2 }
      ],
      child_b: [{ columnName: 'n', columnComment: '名', componentType: 'input-text', isInsert: 1, isEdit: 1, isDetail: 1, sortOrder: 1 }],
      child_c: [{ columnName: 'n', columnComment: '名', componentType: 'input-text', isInsert: 1, isEdit: 1, isDetail: 1, sortOrder: 1 }]
    },
    relateFields: [
      { columnName: 'rel_a', relate: 'child_a', selectLimit: 1 },
      { columnName: 'rel_b1', relate: 'child_b', selectLimit: 1 },
      { columnName: 'rel_b2', relate: 'child_c', selectLimit: 1 }
    ]
  };
  let pass = true;
  try {
    const r = unpackVueSource(host, meta);
    const panelRe = /v-if="(lc_lcrelateformlist_\d+_activeTab) === '([^']+)'"\s+class="tab-content-pane/g;
    const byInst = { 1: new Set(), 2: new Set() };
    for (const m of r.vueSource.matchAll(panelRe)) {
      const inst = m[1].includes('_1_') ? 1 : m[1].includes('_2_') ? 2 : 0;
      if (inst) byInst[inst].add(m[2]);
    }
    const u1 = [...byInst[1]];
    const u2 = [...byInst[2]];
    if (u1.join(',') !== 'rel_a') {
      console.error('[FAIL] 主表 relate 面板应仅 rel_a，实际=', u1);
      pass = false;
    }
    if (u2.includes('rel_a') || !(u2.includes('rel_b1') && u2.includes('rel_b2'))) {
      console.error('[FAIL] 嵌套 relate 面板应仅 rel_b1/rel_b2，实际=', u2);
      pass = false;
    }
  } catch (e) {
    console.error('[FAIL] relateFields 按实例过滤异常:', e.message || e);
    pass = false;
  }
  if (pass) console.log('[OK] 多实例 relateFields 已按 tableName 过滤');
  ok = ok && pass;
}

// W4 回退场景：共享 activeField form 仍含 activeColumns v-for → finalize 按 tab 展开
console.log('\n==================== finalize 收尾（共享 form 残留 v-for） ====================');
{
  const { finalizeStaticFieldExpansion } = require('./unpack.js');
  const childCols = [
    { columnName: 'title', columnComment: '标题', componentType: 'input-text', isList: 1, isQuery: 1, isInsert: 1, isDetail: 1, sortOrder: 1 },
    { columnName: 'amt', columnComment: '金额', componentType: 'input-number', isList: 1, isQuery: 0, isInsert: 1, isDetail: 1, sortOrder: 2 }
  ];
  const meta = {
    mainTableName: 'doc_order',
    columns: { doc_order: [], child_a: childCols, child_b: childCols },
    relateFields: [
      { columnName: 'rel_a', relate: 'child_a', selectLimit: 1, subColumns: childCols },
      { columnName: 'rel_b', relate: 'child_b', selectLimit: 0, subColumns: childCols }
    ]
  };
  const sharedPage = `<template>
  <div>
    <div v-if="lc_lcrelateformlist_1_activeField" class="tab-content-pane shared-relate-content">
      <el-form>
        <el-row>
          <el-col v-for="col in lc_lcform_1_activeColumns" :key="col.columnName" :span="12">
            <el-form-item :label="col.columnComment" :prop="col.columnName">
              <el-input v-model="lc_lcform_1_form[col.columnName]" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </div>
  </div>
</template>
<script setup>
const lc_lcform_1_prop_tableName = computed(() => __unpackNormalizeProp("tableName", lc_lcrelateformlist_1_activeField.value?.relate))
const lc_lcform_1_activeColumns = computed(() => [])
const lc_lcform_1_form = reactive({})
const lc_lcform_1_innerMode = ref('add')
const lc_lcform_1_isReadOnly = computed(() => false)
const lc_lcrelateformlist_1_activeTab = ref('rel_a')
const lc_lcrelateformlist_1_activeField = computed(() => null)
</script>`;
  const fin = finalizeStaticFieldExpansion(sharedPage, meta);
  const tmpl = (fin.vueSource.match(/<template>([\s\S]*)<\/template>\s*<script/) || ['', ''])[1];
  let pass = fin.changed
    && !/v-for="col in lc_lcform_1_activeColumns"/.test(tmpl)
    && /activeTab === 'rel_a'/.test(tmpl)
    && /activeTab === 'rel_b'/.test(tmpl)
    && /label="标题"/.test(tmpl)
    && /prop="title"/.test(tmpl);
  if (!pass) {
    console.error('[FAIL] finalize 应将共享 form 的 activeColumns v-for 按 relateFields 展开');
    ok = false;
  } else {
    console.log('[OK] finalize 已按 activeTab 静态展开共享 form 字段');
  }
}

// 可见性瘦身：isInsert=isDetail=1 省略 v-if；单端用短表达式；两端皆 0 跳过字段
console.log('\n==================== formModeVisible 瘦身 ====================');
{
  const {
    formModeVisibleExpr,
    expandStaticFormFields,
    stripAlwaysTrueFormModeVIf,
  } = require('./unpack.js');
  const prefix = 'lc_lcform_1_';
  let pass = true;

  if (formModeVisibleExpr(prefix, { isInsert: 1, isDetail: 1 }) !== null) {
    console.error('[FAIL] 双端可见应返回 null');
    pass = false;
  }
  if (formModeVisibleExpr(prefix, { isInsert: 0, isDetail: 0 }) !== false) {
    console.error('[FAIL] 双端不可见应返回 false');
    pass = false;
  }
  const insertOnly = formModeVisibleExpr(prefix, { isInsert: 1, isDetail: 0 });
  if (!insertOnly || insertOnly.includes('? true') || !insertOnly.includes('edit')) {
    console.error('[FAIL] 仅 insert 应生成短表达式:', insertOnly);
    pass = false;
  }
  const detailOnly = formModeVisibleExpr(prefix, { isInsert: 0, isDetail: 1 });
  if (!detailOnly || detailOnly.includes('? true') || !detailOnly.includes("'add'")) {
    console.error('[FAIL] 仅 detail 应生成短表达式:', detailOnly);
    pass = false;
  }

  const stub = `<el-col v-for="col in lc_lcform_1_activeColumns" :key="col.columnName" :span="12"><el-form-item /></el-col>`;
  const expanded = expandStaticFormFields(stub, prefix, [
    { columnName: 'both', columnComment: '双端', componentType: 'input-text', isInsert: 1, isDetail: 1, sortOrder: 1 },
    { columnName: 'ins', columnComment: '仅增', componentType: 'input-text', isInsert: 1, isDetail: 0, sortOrder: 2 },
    { columnName: 'hidden', columnComment: '隐藏', componentType: 'input-text', isInsert: 0, isDetail: 0, sortOrder: 3 },
  ]);
  if (/prop="hidden"/.test(expanded)) {
    console.error('[FAIL] 双端不可见字段应被跳过');
    pass = false;
  }
  if (/prop="both"[^>]*>/.test(expanded) === false && !/prop="both"/.test(expanded)) {
    console.error('[FAIL] 双端可见字段应保留');
    pass = false;
  }
  // both 字段的 el-col 开标签不应带 mode 三元 v-if
  const bothOpen = (expanded.match(/<el-col[^>]*>[\s\S]*?prop="both"/) || [''])[0].match(/^<el-col[^>]*>/)?.[0] || '';
  if (/v-if=/.test(bothOpen)) {
    console.error('[FAIL] 双端可见字段 el-col 不应带 v-if:', bothOpen);
    pass = false;
  }
  if (!/v-if="!\(lc_lcform_1_innerMode === 'edit'/.test(expanded)) {
    console.error('[FAIL] 仅 insert 字段应带短 v-if');
    pass = false;
  }

  const legacy = `<el-col :span="12" v-if="((lc_lcform_3_innerMode === 'add' || lc_lcform_3_innerMode === 'copy') ? true : (lc_lcform_3_innerMode === 'edit' || lc_lcform_3_innerMode === 'update' || lc_lcform_3_innerMode === 'detail' || lc_lcform_3_innerMode === 'view' || lc_lcform_3_innerMode === 'audit') ? true : true)"><el-form-item label="X" prop="x" /></el-col>`;
  const slimmed = stripAlwaysTrueFormModeVIf(legacy);
  if (/v-if=/.test(slimmed) || !/prop="x"/.test(slimmed)) {
    console.error('[FAIL] stripAlwaysTrueFormModeVIf 应去掉恒真 v-if:', slimmed);
    pass = false;
  }

  const gated = `<el-col v-if="(lc_rel_1_activeTab === 't1') && ((lc_lcform_2_innerMode === 'add' || lc_lcform_2_innerMode === 'copy') ? true : (lc_lcform_2_innerMode === 'edit' || lc_lcform_2_innerMode === 'update' || lc_lcform_2_innerMode === 'detail' || lc_lcform_2_innerMode === 'view' || lc_lcform_2_innerMode === 'audit') ? true : true)" />`;
  const gatedSlim = stripAlwaysTrueFormModeVIf(gated);
  if (!/v-if="\(lc_rel_1_activeTab === 't1'\)"/.test(gatedSlim) || /innerMode/.test(gatedSlim)) {
    console.error('[FAIL] 带 tabGate 的恒真 mode 应折叠为仅 tabGate:', gatedSlim);
    pass = false;
  }

  // 解包集成：双端可见字段无冗长 mode v-if
  const meta = {
    mainTableName: 'doc_slim',
    columns: {
      doc_slim: [
        { columnName: 'title', columnComment: '标题', componentType: 'input-text', isInsert: 1, isDetail: 1, sortOrder: 1 },
        { columnName: 'onlyAdd', columnComment: '仅新增', componentType: 'input-text', isInsert: 1, isDetail: 0, sortOrder: 2 },
      ],
    },
  };
  const r = unpackVueSource(
    `<template><div><lc-form table-name="doc_slim" mode="add" /></div></template><script setup></script>`,
    meta
  );
  const tmpl = (r.vueSource.match(/<template>([\s\S]*)<\/template>/) || ['', ''])[1];
  if (/\? true : \(lc_lcform_\d+(?:_|\.)innerMode === 'edit'/.test(tmpl)) {
    console.error('[FAIL] 解包产物不应再含恒真 mode 三元式');
    pass = false;
  }
  if (!/prop="title"/.test(tmpl) || !/prop="onlyAdd"/.test(tmpl)) {
    console.error('[FAIL] 解包后字段缺失');
    pass = false;
  }
  if (!/v-if="!\(lc_lcform_\d+(?:_|\.)innerMode === 'edit'/.test(tmpl)) {
    console.error('[FAIL] 仅新增字段应保留短 v-if');
    pass = false;
  }

  if (pass) console.log('[OK] formModeVisible 瘦身：省略恒真 / 短表达式 / 跳过隐藏字段');
  ok = ok && pass;
}

// 公共 helper 抽离：实例折叠为别名，页面级注入一次
console.log('\n==================== 公共 helper 抽离 ====================');
{
  const { aliasInstanceSharedHelpers, retrofitSharedHelpers, UNPACK_SHARED_HELPERS } = require('./unpack.js');
  let pass = true;

  const formBody = `
const lc_lcform_1_prop_tableName = ref('t1');
function lc_lcform_1_safeJsonParse(str) {
  if (!str) return [];
  return JSON.parse(str);
}
const lc_lcform_1_getLabel = (options, value) => {
  if (!options) return value;
  return value;
};
const lc_lcform_1_isOptionsField = (col) => {
  return ['select'].includes(col.componentType);
};
const lc_lcform_1_getUploadAction = () => '/lowCode/file/upload/' + lc_lcform_1_prop_tableName.value;
const lc_lcform_1_loadModelColumns = async () => {
  if (lc_lcform_1_isOptionsField({ componentType: 'select' })) {
    lc_lcform_1_getLabel([], 1);
  }
};
`;
  const formAliased = aliasInstanceSharedHelpers(formBody, 'lc_lcform_1_', 'lc-form');
  if (!/lc_lcform_1_getLabel\s*=\s*__unpackGetLabel/.test(formAliased.code)) {
    console.error('[FAIL] getLabel 应别名到 __unpackGetLabel');
    pass = false;
  }
  if (!/lc_lcform_1_safeJsonParse\s*=\s*__unpackSafeJsonParse/.test(formAliased.code)) {
    console.error('[FAIL] safeJsonParse 应别名到共享函数');
    pass = false;
  }
  if (!/lc_lcform_1_isOptionsField\s*=\s*__unpackIsOptionsFieldForm/.test(formAliased.code)) {
    console.error('[FAIL] form isOptionsField 应指向 Form 版共享函数');
    pass = false;
  }
  if (!/__unpackGetUploadAction\(\s*lc_lcform_1_prop_tableName\.value\s*\)/.test(formAliased.code)) {
    console.error('[FAIL] getUploadAction 应薄包装共享函数:', formAliased.code.match(/getUploadAction[\s\S]{0,120}/)?.[0]);
    pass = false;
  }
  if (/if \(!str\) return \[\]/.test(formAliased.code)) {
    console.error('[FAIL] 不应残留 safeJsonParse 函数体');
    pass = false;
  }

  const listBody = `
const lc_lclist_1_isOptionsField = (col) => {
  if (!col || !col.componentType) return false;
  return ['select', 'options', 'cascader', 'radio'].includes(col.componentType);
};
const lc_lclist_1_omitEmptyQueryValues = (params) => {
  const result = {};
  return result;
};
const lc_lclist_1_getButtonTypes = (normalizedButtons) => [];
`;
  const listAliased = aliasInstanceSharedHelpers(listBody, 'lc_lclist_1_', 'lc-list');
  if (!/__unpackIsOptionsFieldList/.test(listAliased.code)) {
    console.error('[FAIL] list isOptionsField 应指向 List 版');
    pass = false;
  }
  if (!/omitEmptyQueryValues\s*=\s*__unpackOmitEmptyQueryValues/.test(listAliased.code)) {
    console.error('[FAIL] omitEmptyQueryValues 应别名');
    pass = false;
  }

  const meta = {
    mainTableName: 'doc_helper',
    columns: {
      doc_helper: [
        { columnName: 'title', columnComment: '标题', componentType: 'input-text', isInsert: 1, isDetail: 1, sortOrder: 1 },
        { columnName: 'status', columnComment: '状态', componentType: 'select', isInsert: 1, isDetail: 1, isList: 1, isQuery: 1, sortOrder: 2, options: '0:否,1:是' },
      ],
    },
  };
  const r = unpackVueSource(
    `<template><div>
      <lc-form table-name="doc_helper" mode="add" />
      <lc-list table-name="doc_helper" />
    </div></template><script setup></script>`,
    meta
  );
  const src = r.vueSource;
  // P2：form/list 均走 runtime，不再注入实例 getLabel 别名
  if (/lc_lcform_1_getLabel\s*=\s*__unpackGetLabel/.test(src)) {
    console.error('[FAIL] form 不应再生成扁平 getLabel 别名');
    pass = false;
  }
  if (/lc_lclist_1_getLabel\s*=\s*__unpackGetLabel/.test(src)) {
    console.error('[FAIL] list 不应再生成扁平 getLabel 别名');
    pass = false;
  }
  if (!/const\s+lc_lcform_1\s*=\s*createLcFormRuntime/.test(src)) {
    console.error('[FAIL] form 应使用 createLcFormRuntime');
    pass = false;
  }
  if (!/const\s+lc_lclist_1\s*=\s*createLcListRuntime/.test(src)) {
    console.error('[FAIL] list 应使用 createLcListRuntime');
    pass = false;
  }
  const getLabelBodies = (src.match(/options\.length === 0 \|\| value === undefined/g) || []).length;
  if (getLabelBodies !== 2) {
    console.error('[FAIL] getLabel 函数体应为 form+list runtime 各一份, got', getLabelBodies);
    pass = false;
  }
  if (!UNPACK_SHARED_HELPERS.includes('__unpackOmitEmptyQueryValues')) {
    console.error('[FAIL] UNPACK_SHARED_HELPERS 缺少 omitEmpty');
    pass = false;
  }

  // retrofit 历史产物
  const legacy = `<template><div/></template><script setup>
const lc_lcform_2_getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  return value;
};
</script>`;
  const retro = retrofitSharedHelpers(legacy);
  if (!/lc_lcform_2_getLabel\s*=\s*__unpackGetLabel/.test(retro) || !/function\s+__unpackGetLabel\b/.test(retro)) {
    console.error('[FAIL] retrofit 应折叠并注入共享 helper');
    pass = false;
  }

  if (pass) console.log('[OK] 公共 helper 已抽离：别名折叠 + 单次注入 + retrofit');
  ok = ok && pass;
}

// 列元数据按表共享：form+list 同表只声明一份
console.log('\n==================== 列元数据按表共享 ====================');
{
  const { retrofitSharedColumns } = require('./unpack.js');
  let pass = true;
  const cols = [
    { columnName: 'name', columnComment: '名称', componentType: 'input-text', isList: 1, isQuery: 1, isInsert: 1, isDetail: 1, sortOrder: 1 },
    { columnName: 'status', columnComment: '状态', componentType: 'select', isList: 1, isQuery: 0, isInsert: 1, isDetail: 1, sortOrder: 2, options: '0:否,1:是' },
  ];
  const meta = { mainTableName: 'doc_share', columns: { doc_share: cols } };
  const r = unpackVueSource(
    `<template><div>
      <lc-form table-name="doc_share" mode="add" />
      <lc-list table-name="doc_share" />
    </div></template><script setup></script>`,
    meta
  );
  const src = r.vueSource;
  const declCount = (src.match(/const\s+__unpackColumns_doc_share\s*=/g) || []).length;
  const refCount = (src.match(/__unpackColumns_doc_share/g) || []).length;
  const literalCount = (src.match(/"columnName":"name"/g) || []).length;
  if (declCount !== 1) {
    console.error('[FAIL] 同表列常量应只声明一次, got', declCount);
    pass = false;
  }
  // 声明 1 次 + form/list 各引用 ≥1
  if (refCount < 3) {
    console.error('[FAIL] form/list 应引用共享列常量, refs=', refCount);
    pass = false;
  }
  if (literalCount !== 1) {
    console.error('[FAIL] 列 JSON 字面量应只出现一次, got', literalCount);
    pass = false;
  }
  if (/await\s+lc_lcform_1_metadataStore\.getBusinessColumns/.test(src)
      || /await\s+lc_lclist_1_metadataStore\.getBusinessColumns/.test(src)) {
    console.error('[FAIL] 不应残留 getBusinessColumns');
    pass = false;
  }
  if (!/staticColumns:\s*__unpackColumns_doc_share/.test(src)) {
    console.error('[FAIL] list 应以 staticColumns 引用共享列常量');
    pass = false;
  }

  // retrofit：两份相同数组折叠
  const legacy = `<template><div/></template><script setup>
const a = [{"columnName":"title","columnComment":"标题","isInsert":1,"isDetail":1}];
const b = [{"columnName":"title","columnComment":"标题","isInsert":1,"isDetail":1}];
</script>`;
  const retro = retrofitSharedColumns(legacy);
  if ((retro.match(/"columnName":"title"/g) || []).length !== 1) {
    console.error('[FAIL] retrofit 应按内容去重列数组');
    pass = false;
  }
  if (!/const\s+__unpackColumns_h/.test(retro) || !/const a = __unpackColumns_h/.test(retro)) {
    console.error('[FAIL] retrofit 应替换为共享常量引用');
    pass = false;
  }

  if (pass) console.log('[OK] 列元数据按表共享：单次声明 + form/list 引用 + retrofit');
  ok = ok && pass;
}

// 查看页 Tabs：baseInfoColumns 不含 RelatedField；activeColumns 仍含；保留 lc-relate-form-list
console.log('\n==================== 查看页 baseInfoColumns / relate tabs ====================');
{
  const { expandStaticFormFields } = require('./unpack.js');
  const stub = `
<template v-if="lc_lcform_1_showViewTabs">
  <el-tabs>
    <el-tab-pane label="基础信息" name="base">
      <el-col v-for="col in lc_lcform_1_baseInfoColumns" :key="col.columnName" :span="12"><el-form-item /></el-col>
    </el-tab-pane>
    <el-tab-pane label="相关信息" name="relate">
      <lc-relate-form-list :table-name="lc_lcform_1_prop_tableName" :id="lc_lcform_1_effectiveId" />
    </el-tab-pane>
    <el-tab-pane label="审核记录" name="auditRecord">
      <lc-audit-record :instance-id="lc_lcform_1_instanceId" />
    </el-tab-pane>
    <el-tab-pane label="流程图" name="flowChart">
      <lc-flow-chart v-if="lc_lcform_1_viewActiveTab === 'flowChart'" :instance-id="lc_lcform_1_instanceId" />
    </el-tab-pane>
  </el-tabs>
</template>
<el-form v-else>
  <el-col v-for="col in lc_lcform_1_activeColumns" :key="col.columnName" :span="12"><el-form-item /></el-col>
</el-form>`;
  const cols = [
    { columnName: 'title', columnComment: '标题', componentType: 'input', isInsert: 1, isDetail: 1, sortOrder: 1 },
    { columnName: 'rel_a', columnComment: '关联A', componentType: 'input-relate', relate: 'lc_a', isInsert: 1, isDetail: 1, sortOrder: 2 },
    { columnName: 'dept_id', columnComment: '部门', componentType: 'relate-dept', isInsert: 1, isDetail: 1, sortOrder: 3 },
  ];
  const out = expandStaticFormFields(stub, 'lc_lcform_1_', cols);
  const basePane = (out.match(/label="基础信息"[\s\S]*?<\/el-tab-pane>/) || [''])[0];
  const editForm = (out.match(/<el-form v-else>[\s\S]*$/ ) || [''])[0];
  const pass = /lc-relate-form-list/.test(out)
    && /prop="title"/.test(basePane)
    && /prop="dept_id"/.test(basePane)
    && !/prop="rel_a"/.test(basePane)
    && !/RelatedField[\s\S]*rel_a|column-name="rel_a"/.test(basePane)
    && /column-name="rel_a"/.test(editForm)
    && /prop="title"/.test(editForm)
    && !/v-for="col in lc_lcform_1_baseInfoColumns"/.test(out)
    && !/v-for="col in lc_lcform_1_activeColumns"/.test(out);
  if (!pass) {
    console.error('[FAIL] 查看页 baseInfo 应过滤关联字段，编辑分支保留 RelatedField');
    console.error('basePane has rel_a=', /prop="rel_a"/.test(basePane), 'edit has RF=', /column-name="rel_a"/.test(editForm));
    ok = false;
  } else {
    console.log('[OK] 查看页 baseInfoColumns 过滤关联字段，activeColumns 保留 RelatedField');
  }
}

// 相关字段（RelatedField / input-relate）解包后必须 span=24，即使元数据 span=12
console.log('\n==================== RelatedField 整行 span ====================');
{
  const { expandStaticFormFields } = require('./unpack.js');
  const stub = '<el-col v-for="col in lc_lcform_1_activeColumns" :key="col.columnName" :span="getColSpan(col)"><el-form-item /></el-col>';
  const out = expandStaticFormFields(stub, 'lc_lcform_1_', [
    { columnName: 'title', columnComment: '标题', componentType: 'input', isInsert: 1, isDetail: 1, sortOrder: 1 },
    { columnName: 'rel_a', columnComment: '关联A', componentType: 'input-relate', relate: 'lc_a', span: 12, isInsert: 1, isDetail: 1, sortOrder: 2 },
    { columnName: 'rel_b', columnComment: '关联B', componentType: 'input-relate', relate: 'lc_b', isInsert: 1, isDetail: 1, sortOrder: 3 },
  ]);
  const spans = [...out.matchAll(/:span="(\d+)"/g)].map((m) => m[1]);
  const pass = spans[0] === '12' && spans[1] === '24' && spans[2] === '24' && /RelatedField/.test(out);
  if (!pass) {
    console.error('[FAIL] RelatedField 解包后应占一整行, spans=', spans);
    ok = false;
  } else {
    console.log('[OK] RelatedField 解包后 span=24（含历史 span=12）');
  }
}

console.log('\n==================== relate 内层 list 查询区门控 / tableName watch ====================');
{
  let pass = true;
  const gated = '<el-form v-if="lc_lclist_1.showSearch && lc_lclist_1.queryColumns.length > 0" class="query-form">';
  const relaxed = relaxStaticQueryFormVisibility(gated, 'lc_lclist_1');
  if (relaxed !== '<el-form v-if="lc_lclist_1.showSearch" class="query-form">') {
    console.error('[FAIL] relaxStaticQueryFormVisibility 未去掉 queryColumns.length 门控:', relaxed);
    pass = false;
  }
  // 兼容历史扁平输入 → 统一输出对象形态
  const gatedFlat = '<el-form v-if="lc_lclist_1_showSearch && lc_lclist_1_queryColumns.length > 0" class="query-form">';
  const relaxedFlat = relaxStaticQueryFormVisibility(gatedFlat, 'lc_lclist_1_');
  if (relaxedFlat !== '<el-form v-if="lc_lclist_1.showSearch" class="query-form">') {
    console.error('[FAIL] 扁平前缀输入也应放宽为对象形态:', relaxedFlat);
    pass = false;
  }

  // 历史扁平 injectNestedRelateColumns 辅助仍可用（form 路径）
  const listBody = `
const lc_lclist_1_prop_tableName = computed(() => __unpackNormalizeProp("tableName", lc_lcrelateformlist_1_activeField.value?.relate));
const lc_lclist_1_loadMetadata = async () => {};
const lc_lclist_1_getList = async () => {};
onMounted(async () => {
  await lc_lclist_1_loadMetadata();
  await lc_lclist_1_getList();
});
`;
  const withWatch = injectNestedRelateColumns(listBody, 'lc-list', 'lc_lclist_1_');
  if (!/watch\(\s*\(\)\s*=>\s*lc_lclist_1_prop_tableName\.value/.test(withWatch)) {
    console.error('[FAIL] 嵌套 lc-list 应注入 prop_tableName watch');
    pass = false;
  }
  if (/activeField\.value\?\.subColumns/.test(withWatch)) {
    console.error('[FAIL] 嵌套 lc-list 不应再改写为 subColumns');
    pass = false;
  }

  const formBody = `
const lc_lcform_1_prop_tableName = computed(() => __unpackNormalizeProp("tableName", lc_lcrelateformlist_1_activeField.value?.relate));
const columnsData = await lc_lcform_1_metadataStore.getBusinessColumns(lc_lcform_1_prop_tableName.value);
`;
  const formOut = injectNestedRelateColumns(formBody, 'lc-form', 'lc_lcform_1_');
  if (!/lc_lcrelateformlist_1_activeField\.value\?\.subColumns/.test(formOut)) {
    console.error('[FAIL] 嵌套 lc-form 仍应改读 subColumns');
    pass = false;
  }

  if (pass) console.log('[OK] 查询区门控放宽 + list tableName watch + form 仍用 subColumns');
  ok = ok && pass;
}

console.log('\n==================== P1 双 list 单工厂 / 对象绑定 ====================');
{
  const host = `<template><div>
    <lc-list table-name="doc_a" />
    <lc-list table-name="doc_b" />
  </div></template><script setup></script>`;
  const meta = {
    mainTableName: 'doc_a',
    columns: {
      doc_a: [{ columnName: 'a', columnComment: 'A', isList: 1, isQuery: 1, sortOrder: 1 }],
      doc_b: [{ columnName: 'b', columnComment: 'B', isList: 1, isQuery: 1, sortOrder: 1 }],
    },
  };
  const r = unpackVueSource(host, meta);
  const { parse: parseSfc } = require('@vue/compiler-sfc');
  const { descriptor } = parseSfc(r.vueSource, { filename: 'Page.vue' });
  const script = (descriptor.scriptSetup && descriptor.scriptSetup.content) || '';
  const tmpl = (descriptor.template && descriptor.template.content) || '';
  let pass = r.unpacked;
  const factoryCount = (script.match(/function\s+createLcListRuntime\b/g) || []).length;
  if (factoryCount !== 1) {
    console.error('[FAIL] function createLcListRuntime 应恰好 1 次, got', factoryCount);
    pass = false;
  }
  if (!/const\s+lc_lclist_1\s*=\s*createLcListRuntime\s*\(/.test(script)
      || !/const\s+lc_lclist_2\s*=\s*createLcListRuntime\s*\(/.test(script)) {
    console.error('[FAIL] 应有两处顶层 const lc_lclist_N = createLcListRuntime');
    pass = false;
  }
  const callIdx = script.search(/const\s+lc_lclist_1\s*=\s*createLcListRuntime/);
  const before = script.slice(0, callIdx);
  if (/onMounted\s*\(\s*(?:async\s*)?\(\s*\)\s*=>\s*\{[^}]*$/.test(before.replace(/\n/g, ' '))) {
    console.error('[FAIL] createLcListRuntime 调用疑似包在 onMounted 内');
    pass = false;
  }
  if (!/instanceId:\s*["']lc_lclist_1["']/.test(script) || !/staticColumns:\s*__unpackColumns_doc_a/.test(script)) {
    console.error('[FAIL] 实例1 opts 应含 instanceId + staticColumns');
    pass = false;
  }
  if (!/instanceId:\s*["']lc_lclist_2["']/.test(script) || !/staticColumns:\s*__unpackColumns_doc_b/.test(script)) {
    console.error('[FAIL] 实例2 opts 应含 instanceId + staticColumns');
    pass = false;
  }
  if (!/lc_lclist_1\./.test(tmpl) || !/lc_lclist_2\./.test(tmpl)) {
    console.error('[FAIL] 模板应出现 lc_lclist_N. 对象绑定');
    pass = false;
  }
  if (/const\s+lc_lclist_1_getList\s*=/.test(script) || /lc_lclist_1_queryParams\b/.test(tmpl)) {
    console.error('[FAIL] 不应再出现扁平前缀业务绑定');
    pass = false;
  }
  if (/from\s+['"][^'"]*createLcListRuntime/.test(script)) {
    console.error('[FAIL] 页面不得 import createLcListRuntime');
    pass = false;
  }
  if (pass) console.log('[OK] 双 list：单工厂 + 两实例顶层调用 + staticColumns + 对象绑定');
  ok = ok && pass;
}


console.log('\n==================== P2 双 form 单工厂 / 对象绑定 ====================');
{
  const host = `<template><div>
    <lc-form table-name="doc_a" mode="add" />
    <lc-form table-name="doc_b" mode="edit" />
  </div></template><script setup></script>`;
  const meta = {
    mainTableName: 'doc_a',
    columns: {
      doc_a: [{ columnName: 'a', columnComment: 'A', isInsert: 1, isDetail: 1, sortOrder: 1 }],
      doc_b: [{ columnName: 'b', columnComment: 'B', isInsert: 1, isDetail: 1, sortOrder: 1 }],
    },
  };
  const r = unpackVueSource(host, meta);
  const { parse: parseSfc } = require('@vue/compiler-sfc');
  const { descriptor } = parseSfc(r.vueSource, { filename: 'Page.vue' });
  const script = (descriptor.scriptSetup && descriptor.scriptSetup.content) || '';
  const tmpl = (descriptor.template && descriptor.template.content) || '';
  let pass = r.unpacked;
  const factoryCount = (script.match(/function\s+createLcFormRuntime\b/g) || []).length;
  if (factoryCount !== 1) {
    console.error('[FAIL] function createLcFormRuntime 应恰好 1 次, got', factoryCount);
    pass = false;
  }
  if (!/const\s+lc_lcform_1\s*=\s*createLcFormRuntime\s*\(/.test(script)
      || !/const\s+lc_lcform_2\s*=\s*createLcFormRuntime\s*\(/.test(script)) {
    console.error('[FAIL] 应有两处顶层 const lc_lcform_N = createLcFormRuntime');
    pass = false;
  }
  const callIdx = script.search(/const\s+lc_lcform_1\s*=\s*createLcFormRuntime/);
  const before = script.slice(0, callIdx);
  if (/onMounted\s*\(\s*(?:async\s*)?\(\s*\)\s*=>\s*\{[^}]*$/.test(before.replace(/\n/g, ' '))) {
    console.error('[FAIL] createLcFormRuntime 调用疑似包在 onMounted 内');
    pass = false;
  }
  if (!/staticColumns:\s*__unpackColumns_doc_a/.test(script)
      || !/staticColumns:\s*__unpackColumns_doc_b/.test(script)) {
    console.error('[FAIL] 双 form 均应含 staticColumns');
    pass = false;
  }
  if (!/lc_lcform_1\./.test(tmpl) || !/lc_lcform_2\./.test(tmpl)) {
    console.error('[FAIL] template 应为对象绑定 lc_lcform_N.*');
    pass = false;
  }
  if (/from\s+['"][^'"]*createLcFormRuntime/.test(script)) {
    console.error('[FAIL] 页面不得 import createLcFormRuntime');
    pass = false;
  }
  if (pass) console.log('[OK] 双 form：单工厂 + 两实例顶层调用 + staticColumns + 对象绑定');
  ok = ok && pass;
}

// P3: showTree 硬裁 + 页级并集
console.log('\n==================== P3 showTree 硬裁与并集 ====================');
{
  const { parse: parseSfc } = require('@vue/compiler-sfc');
  let pass = true;

  const falseHost = `<template>
  <div><lc-list table-name="t1" /></div>
</template>
<script setup>
</script>`;
  const rFalse = unpackVueSource(falseHost);
  if (!rFalse.unpacked) {
    console.error('[FAIL] P3 默认 showTree 未解包');
    pass = false;
  } else {
    const { descriptor: d } = parseSfc(rFalse.vueSource, { filename: 'P3False.vue' });
    const tmpl = d.template ? d.template.content : '';
    const script = d.scriptSetup ? d.scriptSetup.content : '';
    if (/<el-tree\b/.test(tmpl)) {
      console.error('[FAIL] showTree 缺省(false) 模板仍含 <el-tree');
      pass = false;
    }
    if (/lc-tree-aside|tree-toggle-handle/.test(tmpl)) {
      console.error('[FAIL] showTree 缺省 模板仍含左树 DOM');
      pass = false;
    }
    if (/loadTreeData|handleTreeNodeClick/.test(script)) {
      console.error('[FAIL] 页内无树时工厂仍保留 tree 逻辑');
      pass = false;
    }
  }

  const trueHost = `<template>
  <div><lc-list table-name="t1" :show-tree="true" tree-table-name="cat" /></div>
</template>
<script setup>
</script>`;
  const rTrue = unpackVueSource(trueHost);
  if (!rTrue.unpacked) {
    console.error('[FAIL] P3 showTree=true 未解包');
    pass = false;
  } else {
    const { descriptor: d } = parseSfc(rTrue.vueSource, { filename: 'P3True.vue' });
    const tmpl = d.template ? d.template.content : '';
    const script = d.scriptSetup ? d.scriptSetup.content : '';
    if (!/<el-tree\b/.test(tmpl)) {
      console.error('[FAIL] showTree=true 模板缺少 <el-tree');
      pass = false;
    }
    if (!/loadTreeData/.test(script) || !/handleTreeNodeClick/.test(script)) {
      console.error('[FAIL] showTree=true 工厂缺少树逻辑');
      pass = false;
    }
  }

  const dualHost = `<template>
  <div>
    <lc-list table-name="t1" />
    <lc-list table-name="t2" :show-tree="true" tree-table-name="cat" />
  </div>
</template>
<script setup>
</script>`;
  const rDual = unpackVueSource(dualHost);
  if (!rDual.unpacked) {
    console.error('[FAIL] P3 双 list 未解包');
    pass = false;
  } else {
    const { descriptor: d } = parseSfc(rDual.vueSource, { filename: 'P3Dual.vue' });
    const tmpl = d.template ? d.template.content : '';
    const script = d.scriptSetup ? d.scriptSetup.content : '';
    const b1 = (tmpl.match(/<!-- LC_BLOCK: lc_lclist_1 -->[\s\S]*?<!-- \/LC_BLOCK -->/) || [])[0] || '';
    const b2 = (tmpl.match(/<!-- LC_BLOCK: lc_lclist_2 -->[\s\S]*?<!-- \/LC_BLOCK -->/) || [])[0] || '';
    if (/<el-tree\b/.test(b1)) {
      console.error('[FAIL] 并集场景：false 实例模板不应含 el-tree');
      pass = false;
    }
    if (!/<el-tree\b/.test(b2)) {
      console.error('[FAIL] 并集场景：true 实例模板应含 el-tree');
      pass = false;
    }
    if (!/loadTreeData/.test(script)) {
      console.error('[FAIL] 并集场景：页级工厂应保留 tree region');
      pass = false;
    }
  }

  if (pass) console.log('[OK] P3 showTree 硬裁 + 并集剪枝');
  ok = ok && pass;
}

// PascalCase 标签应能被 normalizeTag 识别并解包（LcForm 查看页内嵌套）
console.log('\n==================== PascalCase LcRelateFormList 可解包 ====================');
{
  const host = `<template>
  <div>
    <LcRelateFormList table-name="doc_order" :id="activeId" nav-position="top" />
  </div>
</template>
<script setup>
import { ref } from 'vue'
const activeId = ref('1')
</script>`;
  let pass = true;
  try {
    const r = unpackVueSource(host);
    if (!r.unpacked) {
      console.error('[FAIL] PascalCase LcRelateFormList 未解包');
      pass = false;
    } else {
      const src = r.vueSource;
      if (/<LcRelateFormList[\s>]/.test(src)) {
        console.error('[FAIL] PascalCase 宿主标签未被解包');
        pass = false;
      }
      if (!/解包自 lc-relate-form-list/.test(src) || !/<!--\s*LC_BLOCK:\s*lc_lcrelateformlist_1\s*-->/.test(src)) {
        console.error('[FAIL] PascalCase 解包后缺少脚本/模板块');
        pass = false;
      }
      // 表单查看页内嵌套 relate 应解包为第 2 层；第 2 层子 form 剥离相关信息，无第 3 层
      if (!/lc_lcrelateformlist_2/.test(src) || !/data-relate-unpack-depth="2"/.test(src)) {
        console.error('[FAIL] 表单内嵌套 relate 应解包为第 2 层');
        pass = false;
      }
      if (/lc_lcrelateformlist_3/.test(src)) {
        console.error('[FAIL] 不应解包出第 3 层 relate');
        pass = false;
      }
      // 第 2 层 relate 内的 form 不应再残留可解包的嵌套 relate 标签
      const depth2FormsHaveNestedRelateTag = /data-relate-unpack-depth="2"[\s\S]*?<lc-relate-form-list[\s>]/.test(src);
      if (depth2FormsHaveNestedRelateTag) {
        console.error('[FAIL] 第 2 层 relate 内的 form 应剥离「相关信息」嵌套 relate');
        pass = false;
      }
      if (!/is-nav-top/.test(src) || !/relate-top-menu/.test(src)) {
        console.error('[FAIL] PascalCase 解包后缺少顶部导航');
        pass = false;
      }
      const style = (src.match(/<style[^>]*>([\s\S]*?)<\/style>/) || [])[1] || '';
      const navTopRules = [...style.matchAll(/is-nav-top[^{]*\{[^}]+\}/g)].map(m => m[0]);
      const bad = navTopRules.some(r => /overflow:\s*visible/.test(r) && /flex-direction:\s*column/.test(r));
      if (bad) {
        console.error('[FAIL] is-nav-top 分栏不应 overflow:visible（会打断高度链）');
        pass = false;
      }
    }
  } catch (e) {
    console.error('[FAIL] PascalCase 解包异常:', e.message || e);
    pass = false;
  }
  if (pass) console.log('[OK] PascalCase LcRelateFormList 可解包且顶部导航高度链正确');
  ok = ok && pass;
}

console.log('\n==================== 结果 ====================');
console.log(ok ? 'ALL PASS' : 'SOME FAILED');
process.exit(ok ? 0 : 1);
