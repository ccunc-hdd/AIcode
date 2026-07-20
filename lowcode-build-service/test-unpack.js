/**
 * unpack.js smoke test：单/多实例 lc-form 解包 + 解包后 SFC 语法校验。
 * 运行：node test-unpack.js
 */
const { unpackVueSource, injectInstanceMetadata } = require('./unpack.js');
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
    // 标准模式补高度链：解包 wrapper 透传 height，表格区内滚，避免分页被宿主 overflow:hidden 裁切
    if (!/:has\(>\s*\.lc-list-container\.layout-standard\)/.test(src)
        || !/\.layout-standard\s+\.data-view-wrapper\s*\{[^}]*overflow:\s*auto/.test(src)) {
      console.error('[FAIL] lc-list 解包缺少标准模式高度链/内滚样式');
      pass = false;
    }
    if (pass) console.log('[OK] script .value + template 裸 prop 改写正确（含高度链）');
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

  // lc-form：列数据写死进源码，且不再出现 getBusinessColumns 调用
  const formHost = `<template><div><lc-form table-name="doc_order" mode="add" /></div></template><script setup></script>`;
  const rForm = unpackVueSource(formHost, tableMetadata);
  const formBlock = rForm.vueSource.match(/解包自 lc-form[\s\S]*/)?.[0] || '';
  let pass = rForm.unpacked
    && /"columnName":"name"/.test(formBlock)
    && !/getBusinessColumns/.test(formBlock);
  if (!pass) {
    console.error('[FAIL] lc-form 未写死静态 columns（仍含 getBusinessColumns）');
    ok = false;
  } else {
    console.log('[OK] lc-form 已写死静态 columns，无 getBusinessColumns 调用');
  }

  // lc-list：同上
  const listHost = `<template><div><lc-list table-name="doc_order" /></div></template><script setup></script>`;
  const rList = unpackVueSource(listHost, tableMetadata);
  const listBlock = rList.vueSource.match(/解包自 lc-list[\s\S]*/)?.[0] || '';
  pass = rList.unpacked
    && /"columnName":"name"/.test(listBlock)
    && !/getBusinessColumns/.test(listBlock);
  if (!pass) {
    console.error('[FAIL] lc-list 未写死静态 columns（仍含 getBusinessColumns）');
    ok = false;
  } else {
    console.log('[OK] lc-list 已写死静态 columns，无 getBusinessColumns 调用');
  }

  // lc-list 动态 :table-name：表名由上游主表提供，仍应写死
  const listDynHost = `<template><div><lc-list :table-name="tbl" /></div></template><script setup>import { ref } from 'vue'; const tbl = ref('doc_order')</script>`;
  const rListDyn = unpackVueSource(listDynHost, tableMetadata);
  const listDynBlock = rListDyn.vueSource.match(/解包自 lc-list[\s\S]*/)?.[0] || '';
  pass = rListDyn.unpacked
    && /"columnName":"name"/.test(listDynBlock)
    && !/getBusinessColumns/.test(listDynBlock);
  if (!pass) {
    console.error('[FAIL] lc-list 动态 :table-name 未按主表写死');
    ok = false;
  } else {
    console.log('[OK] lc-list 动态 :table-name 已按主表写死');
  }

  // lc-list customColumns：仍需写死（LcList 在 tableName 模式下仍会调 getBusinessColumns）
  const listCustomHost = `<template><div><lc-list table-name="doc_order" :custom-columns="myCols" /></div></template><script setup>import { ref } from 'vue'; const myCols = ref([])</script>`;
  const rListCustom = unpackVueSource(listCustomHost, tableMetadata);
  const listCustomBlock = rListCustom.vueSource.match(/解包自 lc-list[\s\S]*/)?.[0] || '';
  if (rListCustom.unpacked
      && /"columnName":"name"/.test(listCustomBlock)
      && !/getBusinessColumns/.test(listCustomBlock)) {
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
  // 二次解包后不得写死主表列；改为直接读 activeField.subColumns，消除 getBusinessColumns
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
  pass = /解包自 lc-list/.test(rNest.vueSource)
    && /activeField(?:\.value)?\?\.subColumns/.test(nestedListBlock)
    && !/getBusinessColumns/.test(nestedListBlock)
    && !/"columnName":"name"/.test(nestedListBlock);
  if (!pass) {
    console.error('[FAIL] relate 内层子表 lc-list 应读 activeField.subColumns，不得 getBusinessColumns/主表列');
    ok = false;
  } else {
    console.log('[OK] relate 内层 lc-list 改用 activeField.subColumns，无 getBusinessColumns');
  }

  // 顶层 form/list：有 columns 时 template 字段静态展开
  const formTmpl = (rForm.vueSource.match(/<template>([\s\S]*)<\/template>\s*<script/) || ['', ''])[1];
  const listTmpl = (rList.vueSource.match(/<template>([\s\S]*)<\/template>\s*<script/) || ['', ''])[1];
  pass = !/v-for="col in lc_lcform_\d+_activeColumns"/.test(formTmpl)
    && /label="名称"/.test(formTmpl)
    && /prop="name"/.test(formTmpl)
    && /v-model="lc_lcform_\d+_form\.name"/.test(formTmpl);
  if (!pass) {
    console.error('[FAIL] lc-form 应静态展开 activeColumns（字面量 label/prop/v-model）');
    ok = false;
  } else {
    console.log('[OK] lc-form 已静态展开表单字段');
  }
  pass = !/v-for="col in[^"]*lc_lclist_\d+_listColumns/.test(listTmpl)
    && /label="名称"/.test(listTmpl)
    && /prop="name"/.test(listTmpl);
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
  }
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

console.log('\n==================== 结果 ====================');
console.log(ok ? 'ALL PASS' : 'SOME FAILED');
process.exit(ok ? 0 : 1);
