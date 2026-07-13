/**
 * lc 自定义组件解构平铺（Unpack）引擎
 *
 * 将宿主页面中顶层的 lc-* 业务组件标签内联为原生 template + script + style，
 * 输出可完全编辑的 Vue 单文件源码。详见 doc/form.vue 方案 v4。
 *
 * 处理方式：AST 定位 + Babel 作用域重命名 + postcss 选择器前缀。
 * 核心简化：仅重命名「组件顶层绑定集合」中的标识符，因此 v-for/v-slot 的
 * 局部作用域变量（不在集合内）天然不被误改，无需完整作用域追踪。
 */

const fs = require('fs');
const path = require('path');
const { parse: parseSfc } = require('@vue/compiler-sfc');
const { parse: parseTemplate } = require('@vue/compiler-dom');
const babelParser = require('@babel/parser');
const traverse = require('@babel/traverse').default;
const generate = require('@babel/generator').default;
const t = require('@babel/types');
const postcss = require('postcss');
const selectorParser = require('postcss-selector-parser');
const sass = require('sass');

// 解包后动态 prop 归一化：unref + 行对象/id 字段提取，避免 URL 出现 [object Object]、按钮模式错乱
const UNPACK_PROP_HELPER = `function __unpackNormalizeProp(propName, val) {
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
  return v;
}`;

const NT = { ROOT: 0, ELEMENT: 1, TEXT: 2, COMMENT: 3, SIMPLE_EXPRESSION: 4, INTERPOLATION: 5, ATTRIBUTE: 6, DIRECTIVE: 7, COMPOUND: 8, IF: 9, IF_BRANCH: 10, FOR: 11, TEXT_CALL: 12 };

const LOWCODE_DIR = path.resolve(__dirname, '../huidiandian-ui/src/components/lowCode');

// 12 个可解包 lc-* 业务组件白名单：标签名 → { file, comp }
const COMPONENT_MAP = {
  'lc-list': { file: 'LcList.vue', comp: 'lclist' },
  'lc-form': { file: 'LcForm.vue', comp: 'lcform' },
  'lc-relate-form-list': { file: 'LcRelateFormList.vue', comp: 'lcrelateformlist' },
  'lc-stats': { file: 'LcStats.vue', comp: 'lcstats' },
  'lc-chart': { file: 'LcChart.vue', comp: 'lcchart' },
  'lc-button': { file: 'LcButton.vue', comp: 'lcbutton' },
  'lc-button-link': { file: 'LcButtonLink.vue', comp: 'lcbuttonlink' },
  'lc-audit-record': { file: 'LcAuditRecord.vue', comp: 'lcauditrecord' },
  'lc-todo-list': { file: 'LcTodoList.vue', comp: 'lctodolist' },
  'lc-message-list': { file: 'LcMessageList.vue', comp: 'lcmessagelist' },
  'lc-calendar': { file: 'LcCalendar.vue', comp: 'lccalendar' },
  'lc-gantt': { file: 'LcGantt.vue', comp: 'lcgantt' },
};

function kebabToCamel(s) {
  return s.replace(/-([a-z0-9])/g, (_, c) => c.toUpperCase());
}

function normalizeTag(tag) {
  return String(tag || '').toLowerCase();
}

// ---------- 组件源码缓存 ----------
const componentCache = {};
function loadComponentSfc(tag) {
  if (componentCache[tag]) return componentCache[tag];
  const info = COMPONENT_MAP[tag];
  const file = path.join(LOWCODE_DIR, info.file);
  if (!fs.existsSync(file)) {
    throw new Error(`组件源文件不存在: ${info.file}`);
  }
  const src = fs.readFileSync(file, 'utf-8');
  const { descriptor, errors } = parseSfc(src, { filename: info.file });
  if (errors && errors.length) {
    throw new Error(`解析组件 ${info.file} 失败: ${errors.map(e => e.message || e).join('; ')}`);
  }
  componentCache[tag] = descriptor;
  return descriptor;
}

// =====================================================================
// Template 侧：仅重命名 topBindings 集合中的标识符 + props.xxx 成员访问
// =====================================================================

/**
 * 收集一段表达式字符串中需要重命名的替换点（相对 baseOffset 的绝对区间）。
 */
function collectExprReplacements(exprStr, baseOffset, prefix, topBindings, propNames, out) {
  let ast;
  try {
    ast = babelParser.parseExpression(exprStr, { plugins: [] });
  } catch (e) {
    return; // 无法解析（如 v-slot 的 { row } 解构）则跳过，这类本就是局部变量
  }
  walkExprNode(ast, exprStr, baseOffset, prefix, topBindings, propNames, out);
}

function walkExprNode(node, exprStr, baseOffset, prefix, topBindings, propNames, out) {
  if (!node || typeof node !== 'object') return;

  if (node.type === 'MemberExpression') {
    // props.xxx → prefix_prop_xxx（template 自动 unwrap，不加 .value）
    if (!node.computed && node.object && node.object.type === 'Identifier'
      && node.object.name === 'props' && node.property && node.property.type === 'Identifier'
      && propNames.has(node.property.name)) {
      out.push({ start: baseOffset + node.start, end: baseOffset + node.end, text: prefix + 'prop_' + node.property.name });
      return;
    }
    // 普通成员访问：递归 object；computed 时递归 property
    walkExprNode(node.object, exprStr, baseOffset, prefix, topBindings, propNames, out);
    if (node.computed) walkExprNode(node.property, exprStr, baseOffset, prefix, topBindings, propNames, out);
    return;
  }

  if (node.type === 'Identifier') {
    // 顶层绑定优先（如同类名的 local ref 会遮蔽 prop）
    if (topBindings.has(node.name)) {
      out.push({ start: baseOffset + node.start, end: baseOffset + node.end, text: prefix + node.name });
    } else if (propNames && propNames.has(node.name)) {
      // template 裸用 prop 名（Vue setup 约定）→ prefix_prop_xxx
      out.push({ start: baseOffset + node.start, end: baseOffset + node.end, text: prefix + 'prop_' + node.name });
    }
    return;
  }

  if (node.type === 'ObjectProperty') {
    if (node.computed) walkExprNode(node.key, exprStr, baseOffset, prefix, topBindings, propNames, out);
    walkExprNode(node.value, exprStr, baseOffset, prefix, topBindings, propNames, out);
    return;
  }

  // 通用递归
  for (const key of Object.keys(node)) {
    if (key === 'loc' || key === 'start' || key === 'end' || key === 'range' || key === 'leadingComments' || key === 'trailingComments') continue;
    const child = node[key];
    if (Array.isArray(child)) {
      child.forEach(c => c && c.type && walkExprNode(c, exprStr, baseOffset, prefix, topBindings, propNames, out));
    } else if (child && child.type) {
      walkExprNode(child, exprStr, baseOffset, prefix, topBindings, propNames, out);
    }
  }
}

/**
 * 遍历组件 template AST，收集所有表达式/静态 ref 的重命名替换点。
 */
function collectTemplateReplacements(node, prefix, topBindings, propNames, out) {
  if (!node) return;
  const type = node.type;

  if (type === NT.INTERPOLATION && node.content && node.content.type === NT.SIMPLE_EXPRESSION) {
    const exp = node.content;
    collectExprReplacements(exp.content, exp.loc.start.offset, prefix, topBindings, propNames, out);
  }

  if (type === NT.ELEMENT) {
    for (const prop of node.props || []) {
      if (prop.type === NT.ATTRIBUTE) {
        // 静态 ref="formRef"
        if (prop.name === 'ref' && prop.value && topBindings.has(prop.value.content)) {
          out.push({ start: prop.value.loc.start.offset, end: prop.value.loc.end.offset, text: replaceQuotedContent(prop.value, prefix) });
        }
      } else if (prop.type === NT.DIRECTIVE) {
        if (prop.exp && prop.exp.type === NT.SIMPLE_EXPRESSION && prop.exp.content) {
          collectExprReplacements(prop.exp.content, prop.exp.loc.start.offset, prefix, topBindings, propNames, out);
        }
        if (prop.arg && prop.arg.type === NT.SIMPLE_EXPRESSION && !prop.arg.isStatic && prop.arg.content) {
          collectExprReplacements(prop.arg.content, prop.arg.loc.start.offset, prefix, topBindings, propNames, out);
        }
      }
    }
  }

  const children = node.children || node.branches || [];
  for (const child of children) collectTemplateReplacements(child, prefix, topBindings, propNames, out);
  if (node.content && node.content.type === NT.ELEMENT) {
    collectTemplateReplacements(node.content, prefix, topBindings, propNames, out);
  }
}

// ref="formRef" 的 value.loc 含引号，替换时保留引号
function replaceQuotedContent(valueNode, prefix) {
  const raw = valueNode.loc.source; // 形如 "formRef" 含引号
  const m = raw.match(/^(['"]?)([\s\S]*?)(['"]?)$/);
  if (m) return `${m[1]}${prefix}${m[2]}${m[3]}`;
  return raw;
}

function applyReplacements(str, replacements) {
  // 去重 + 从后往前替换，避免偏移错乱
  const seen = new Set();
  const uniq = [];
  for (const r of replacements) {
    const k = r.start + ':' + r.end;
    if (seen.has(k)) continue;
    seen.add(k);
    uniq.push(r);
  }
  uniq.sort((a, b) => b.start - a.start);
  let result = str;
  for (const r of uniq) {
    result = result.slice(0, r.start) + r.text + result.slice(r.end);
  }
  return result;
}

/**
 * 生成解包后的组件 template HTML（含双类 wrapper）。
 */
function unpackComponentTemplate(descriptor, prefix, typeWrapper, instWrapper, topBindings, propNames, templateOverride) {
  const tplContent = templateOverride != null ? templateOverride : (descriptor.template ? descriptor.template.content : '');
  if (!tplContent.trim()) return `<div class="${typeWrapper} ${instWrapper}"></div>`;
  const ast = parseTemplate(tplContent, { comments: true });
  const out = [];
  for (const child of ast.children) collectTemplateReplacements(child, prefix, topBindings, propNames, out);
  const renamed = applyReplacements(tplContent, out).trim();
  return `<div class="${typeWrapper} ${instWrapper}">\n${renamed}\n</div>`;
}

// =====================================================================
// Script 侧：Babel 作用域重命名
// =====================================================================

function inferLcFormPropExpr(propName, propDefault) {
  if (propName === 'id') {
    return `(typeof recordId !== 'undefined' ? recordId : (typeof activeId !== 'undefined' ? activeId : (typeof route !== 'undefined' ? (route.query?.id || route.params?.id) : null)))`;
  }
  if (propName === 'mode') {
    const fallback = propDefault || "'add'";
    return `(typeof formMode !== 'undefined' ? formMode : ((typeof route !== 'undefined' && route.query?.mode) || (((typeof recordId !== 'undefined' && unref(recordId)) || (typeof activeId !== 'undefined' && unref(activeId))) ? 'view' : ${fallback}))))`;
  }
  if (propName === 'extraData') {
    return resolveLcFormExtraDataExpr('extraData');
  }
  return null;
}

/**
 * lc-form 的 extraData 在宿主模板中常写作 :extra-data="extraData"（defineProps 名），
 * 但 script 中仅有 props.extraData，解包后 computed 直接引用 extraData 会 ReferenceError。
 */
function resolveLcFormExtraDataExpr(dynamicExpr) {
  const expr = (dynamicExpr || '').trim();
  if (!expr || expr === 'extraData') {
    return `(typeof extraData !== 'undefined' ? extraData : (typeof props !== 'undefined' ? (props.extraData ?? {}) : {}))`;
  }
  return `(typeof (${expr}) !== 'undefined' && (${expr}) != null ? (${expr}) : {})`;
}

function fixLcFormInnerModeSync(bodyCode, prefix) {
  let code = bodyCode;
  const initOld = `const ${prefix}innerMode = ref(${prefix}prop_mode.value);`;
  const initNew = `const ${prefix}innerMode = ref(__unpackNormalizeProp('mode', ${prefix}prop_mode.value));`;
  if (code.includes(initOld)) {
    code = code.replace(initOld, initNew);
  }
  const watchRe = new RegExp(
    `watch\\(\\(\\) => ${prefix.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}prop_mode\\.value,\\s*newVal\\s*=>\\s*\\{\\s*${prefix.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}innerMode\\.value = newVal;\\s*\\}\\);`
  );
  code = code.replace(
    watchRe,
    `watch(() => ${prefix}prop_mode.value, (newVal) => { ${prefix}innerMode.value = __unpackNormalizeProp('mode', newVal); }, { immediate: true });`
  );
  return code;
}

/** 解包后统一左树点击/加载逻辑：点击传 id；默认分类树接口 */
function fixLcListTreeHandlers(code, prefix) {
  const esc = (s) => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const fnClick = esc(prefix + 'handleTreeNodeClick');
  const fnLoad = esc(prefix + 'loadTreeData');
  const clickRe = new RegExp(`const ${fnClick} = [\\s\\S]*?${esc(prefix + 'handleQuery();')}\\s*\\n\\};`, 'm');
  const clickCanonical = `const ${prefix}handleTreeNodeClick = (nodeData) => {
  if (!nodeData) return;
  const treeValKey = ${prefix}prop_treeProps.value?.value;
  const selectedVal = (treeValKey && treeValKey !== 'label' && nodeData[treeValKey] != null)
    ? nodeData[treeValKey]
    : (nodeData.id ?? nodeData.value);
  ${prefix}queryParams[${prefix}prop_treeRelationField.value] = selectedVal;
  ${prefix}handleQuery();
}`;
  if (clickRe.test(code)) {
    code = code.replace(clickRe, clickCanonical);
  }
  const loadRe = new RegExp(`const ${fnLoad} = async \\(\\) => \\{[\\s\\S]*?\\n\\};`, 'm');
  const loadCanonical = `const ${prefix}loadTreeData = async () => {
  if (!${prefix}prop_showTree.value) return;
  const ${prefix}treeSource = ${prefix}prop_treeTableName.value || ${prefix}prop_tableName.value;
  if (!${prefix}treeSource) return;
  try {
    let url = '';
    let params = {};
    let method = 'get';
    if (${prefix}treeSource === 'sys_dept') {
      url = '/system/user/deptTree';
    } else if (${prefix}treeSource.startsWith('api_')) {
      url = \`/api/lc/data-service/\${${prefix}treeSource}\`;
      method = 'post';
    } else {
      url = '/system/categoryTree/tree';
      params = { categoryType: \`\${${prefix}treeSource}_\${${prefix}prop_treeRelationField.value}\` };
    }
    const res = await request({
      url,
      method,
      params: method === 'get' ? params : undefined,
      data: method === 'post' ? params : undefined
    });
    if (res.code === 200) {
      let data = res.data || res.rows || [];
      ${prefix}treeData.value = Array.isArray(data) ? data : [data];
    }
  } catch (e) {
    console.error('获取左侧分类树数据失败:', e);
  }
};`;
  if (loadRe.test(code)) {
    code = code.replace(loadRe, loadCanonical);
  }
  return code;
}

function parseDefaultExpr(valueNode) {
  // valueNode 为 defineProps 中某 prop 的配置 ObjectExpression / 或简写类型
  if (!valueNode) return 'null';
  if (valueNode.type === 'ObjectExpression') {
    const def = valueNode.properties.find(p => t.isObjectProperty(p) && (p.key.name === 'default' || p.key.value === 'default'));
    if (def) {
      const src = generate(def.value).code;
      if (t.isArrowFunctionExpression(def.value) || t.isFunctionExpression(def.value)) {
        return `(${src})()`; // 工厂函数取返回值
      }
      return src;
    }
  }
  return 'null';
}

/**
 * 处理单个组件的 script，返回 { importDecls, bodyCode, usedVue:Set }
 */
function processComponentScript(descriptor, prefix, tagAttrs, tag) {
  const scriptContent = (descriptor.scriptSetup && descriptor.scriptSetup.content) || (descriptor.script && descriptor.script.content) || '';
  const ast = babelParser.parse(scriptContent, { sourceType: 'module', plugins: [] });

  const importDecls = [];
  let propsVarName = null;
  let emitVarName = null;
  const propDefaults = {}; // propName -> default expr src
  const propNames = new Set();

  // --- Pass 1: 收集 import、解析并移除 defineProps/defineEmits/defineExpose ---
  traverse(ast, {
    ImportDeclaration(p) {
      importDecls.push(p.node);
      p.remove();
    },
    VariableDeclarator(p) {
      const init = p.node.init;
      if (init && t.isCallExpression(init) && t.isIdentifier(init.callee)) {
        if (init.callee.name === 'defineProps') {
          propsVarName = t.isIdentifier(p.node.id) ? p.node.id.name : 'props';
          const arg = init.arguments[0];
          if (arg && t.isObjectExpression(arg)) {
            for (const prop of arg.properties) {
              if (t.isObjectProperty(prop)) {
                const name = prop.key.name || prop.key.value;
                propNames.add(name);
                propDefaults[name] = parseDefaultExpr(prop.value);
              }
            }
          }
          p.parentPath.remove();
        } else if (init.callee.name === 'defineEmits') {
          emitVarName = t.isIdentifier(p.node.id) ? p.node.id.name : 'emit';
          p.parentPath.remove();
        }
      }
    },
    ExpressionStatement(p) {
      const expr = p.node.expression;
      if (t.isCallExpression(expr) && t.isIdentifier(expr.callee) && expr.callee.name === 'defineExpose') {
        p.remove();
      }
    },
  });

  // --- Pass 2: props.xxx → prefix_prop_xxx.value（script 需解包 ref/computed）；emit(...) → TODO ---
  traverse(ast, {
    MemberExpression(p) {
      if (!p.node.computed && propsVarName && t.isIdentifier(p.node.object, { name: propsVarName })
        && t.isIdentifier(p.node.property) && propNames.has(p.node.property.name)) {
        // 与 template 不同：script 访问 ref/computed 必须 .value，否则会把 Ref 对象赋给 listColumns 等
        p.replaceWith(
          t.memberExpression(
            t.identifier(prefix + 'prop_' + p.node.property.name),
            t.identifier('value')
          )
        );
        p.skip();
      }
    },
    CallExpression(p) {
      if (emitVarName && t.isIdentifier(p.node.callee, { name: emitVarName })) {
        const orig = generate(p.node).code;
        const replacement = t.identifier('undefined');
        t.addComment(replacement, 'leading', ` TODO[unpack]: 原事件 ${orig}，请在宿主页面接入 `);
        p.replaceWith(replacement);
        p.skip();
      }
    },
  });

  // --- Pass 3: 收集顶层非 import 绑定并重命名 ---
  const importedNames = new Set();
  for (const decl of importDecls) {
    for (const spec of decl.specifiers) importedNames.add(spec.local.name);
  }

  traverse(ast, {
    Program(p) {
      p.scope.crawl();
      const bindings = p.scope.bindings;
      for (const name of Object.keys(bindings)) {
        if (importedNames.has(name)) continue;
        if (name === propsVarName || name === emitVarName) continue;
        p.scope.rename(name, prefix + name);
      }
      p.stop();
    },
  });

  // --- 生成 props 初始化声明 ---
  const propInit = [];
  const usedVue = new Set();
  let needsPropHelper = false;
  for (const name of propNames) {
    const attr = tagAttrs[name];
    if (attr && attr.type === 'static') {
      if (name === 'mode' || name === 'id') {
        propInit.push(`const ${prefix}prop_${name} = ref(__unpackNormalizeProp(${JSON.stringify(name)}, ${JSON.stringify(attr.value)}))`);
        needsPropHelper = true;
        usedVue.add('ref');
      } else {
        propInit.push(`const ${prefix}prop_${name} = ref(${JSON.stringify(attr.value)})`);
        usedVue.add('ref');
      }
    } else if (attr && attr.type === 'dynamic') {
      const dynamicExpr = (tag === 'lc-form' && name === 'extraData')
        ? resolveLcFormExtraDataExpr(attr.value)
        : attr.value;
      propInit.push(`const ${prefix}prop_${name} = computed(() => __unpackNormalizeProp(${JSON.stringify(name)}, ${dynamicExpr}))`);
      usedVue.add('computed');
      usedVue.add('unref');
      needsPropHelper = true;
    } else if (tag === 'lc-form' && inferLcFormPropExpr(name, propDefaults[name])) {
      const expr = inferLcFormPropExpr(name, propDefaults[name]);
      propInit.push(`const ${prefix}prop_${name} = computed(() => __unpackNormalizeProp(${JSON.stringify(name)}, ${expr}))`);
      usedVue.add('computed');
      usedVue.add('unref');
      needsPropHelper = true;
    } else {
      propInit.push(`const ${prefix}prop_${name} = ref(${propDefaults[name] || 'null'})`);
      usedVue.add('ref');
    }
  }

  let bodyCode = generate(ast, { comments: true, retainLines: false }).code;
  if (tag === 'lc-form') {
    bodyCode = fixLcFormInnerModeSync(bodyCode, prefix);
  }
  if (tag === 'lc-list') {
    bodyCode = fixLcListTreeHandlers(bodyCode, prefix);
  }
  const combined = (propInit.length ? propInit.join('\n') + '\n' : '') + bodyCode;

  return { importDecls, bodyCode: combined, propNames, usedVue, needsPropHelper };
}

// =====================================================================
// Style 侧：postcss 类型级 wrapper 前缀
// =====================================================================

function compileStyleBlock(content, lang) {
  const normalizedLang = (lang || '').toLowerCase();
  if (normalizedLang === 'scss' || normalizedLang === 'sass') {
    return sass.compileString(content, { style: 'expanded' }).css.replace(/^@charset[^;]+;\s*/i, '');
  }
  return content;
}

/**
 * lc-relate-form-list 解包会多包一层 typeWrapper div，需补高度链样式，
 * 否则嵌入 workbench 等 flex 容器时 shared-relate-content 高度坍缩为 0。
 */
function appendRelateFormListEmbedLayoutFix(css, typeWrapper) {
  const fix = `
/* 解包外层 wrapper 参与宿主 flex 高度链，避免 Tab 内容区空白 */
.${typeWrapper} {
  flex: 1;
  min-height: 0;
  height: 100%;
  width: 100%;
  display: flex;
  flex-direction: column;
}
.${typeWrapper} > .lc-relate-form-list-container {
  flex: 1;
  min-height: 0;
}`;
  return (css || '').trim() + fix;
}

function processComponentStyle(descriptor, typeWrapper, comp) {
  const styleContent = (descriptor.styles || [])
    .map(s => compileStyleBlock(s.content, s.lang))
    .join('\n');
  if (!styleContent.trim()) return '';
  const kfPrefix = `lc_${comp}_`;
  const keyframeNames = new Set();

  const root = postcss.parse(styleContent);

  // 收集并重命名 @keyframes
  root.walkAtRules(/keyframes/i, (at) => {
    const orig = at.params.trim();
    keyframeNames.add(orig);
    at.params = kfPrefix + orig;
  });
  // 更新 animation / animation-name 引用
  root.walkDecls(/^(animation|animation-name)$/i, (decl) => {
    for (const orig of keyframeNames) {
      decl.value = decl.value.replace(new RegExp(`\\b${orig}\\b`, 'g'), kfPrefix + orig);
    }
  });

  // 选择器加前缀（跳过 keyframes 内的 from/to/百分比）
  root.walkRules((rule) => {
    if (rule.parent && rule.parent.type === 'atrule' && /keyframes/i.test(rule.parent.name)) return;
    rule.selector = prefixSelector(rule.selector, typeWrapper);
  });

  // lc-relate-form-list：解包后会额外包一层 wrapper div（typeWrapper + instWrapper）。
  // 为避免宿主页面为固定高度 + overflow:hidden 的工作台布局时内容区高度坍缩，这里补齐 wrapper 的 flex 高度链。
  if (comp === 'lcrelateformlist') {
    const extra = `
.${typeWrapper} {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.${typeWrapper} > .lc-relate-form-list-container {
  flex: 1;
  min-height: 0;
}
`.trim();
    return `${extra}\n\n${root.toString()}`;
  }

  return root.toString();
}

function prefixSelector(selector, typeWrapper) {
  try {
    return selectorParser((selectors) => {
      selectors.each((sel) => {
        // 保留 :deep()，解包后宿主仍使用 scoped 样式，子组件内部节点需 :deep 才能命中
        const firstNode = sel.first;
        const space = selectorParser.combinator({ value: ' ' });
        const cls = selectorParser.className({ value: typeWrapper });
        if (firstNode) {
          sel.insertBefore(firstNode, space);
          sel.insertBefore(space, cls);
        } else {
          sel.append(cls);
        }
      });
    }).processSync(selector);
  } catch (e) {
    return `.${typeWrapper} ${selector}`;
  }
}

// =====================================================================
// Import 合并去重
// =====================================================================

/**
 * 组件内相对路径（如 ./DynamicRenderer.vue）解包后相对宿主 Page.vue 会失效，
 * 改写为平台别名，供运行时与 build-service 的 @/components mock 解析。
 */
function normalizeComponentImportSource(source) {
  if (!source || typeof source !== 'string') return source;
  if (source.startsWith('./') || source.startsWith('../')) {
    const base = path.posix.basename(source.replace(/\\/g, '/'));
    return `@/components/lowCode/${base}`;
  }
  return source;
}

function mergeImports(hostImportCodes, componentImportDecls, ensureVue) {
  // key: source。named → Map(localExportPair)；default → local；namespace → local
  const named = {}; // source -> Map(imported -> local)
  const defaults = {}; // source -> local
  const namespaces = {}; // source -> local
  const sideEffects = new Set();

  function ingestDecl(decl, fromComponent) {
    const source = fromComponent
      ? normalizeComponentImportSource(decl.source.value)
      : decl.source.value;
    if (!decl.specifiers.length) { sideEffects.add(source); return; }
    for (const spec of decl.specifiers) {
      if (t.isImportDefaultSpecifier(spec)) {
        if (!defaults[source]) defaults[source] = spec.local.name;
      } else if (t.isImportNamespaceSpecifier(spec)) {
        namespaces[source] = spec.local.name;
      } else if (t.isImportSpecifier(spec)) {
        if (!named[source]) named[source] = new Map();
        const imported = spec.imported.name || spec.imported.value;
        if (!named[source].has(imported)) named[source].set(imported, spec.local.name);
      }
    }
  }

  // 宿主已有 import（字符串）先 parse；组件 import 需改写相对路径
  for (const code of hostImportCodes) {
    try {
      const a = babelParser.parse(code, { sourceType: 'module' });
      a.program.body.forEach(n => t.isImportDeclaration(n) && ingestDecl(n, false));
    } catch (e) { /* ignore */ }
  }
  for (const decl of componentImportDecls) ingestDecl(decl, true);

  if (ensureVue && ensureVue.size) {
    if (!named['vue']) named['vue'] = new Map();
    for (const api of ensureVue) if (!named['vue'].has(api)) named['vue'].set(api, api);
  }

  const lines = [];
  for (const source of Object.keys(defaults)) {
    const hasNamed = named[source] && named[source].size;
    if (hasNamed) {
      const namedStr = [...named[source].entries()].map(([i, l]) => (i === l ? i : `${i} as ${l}`)).join(', ');
      lines.push(`import ${defaults[source]}, { ${namedStr} } from '${source}'`);
      delete named[source];
    } else {
      lines.push(`import ${defaults[source]} from '${source}'`);
    }
  }
  for (const source of Object.keys(namespaces)) {
    lines.push(`import * as ${namespaces[source]} from '${source}'`);
  }
  for (const source of Object.keys(named)) {
    if (!named[source].size) continue;
    const namedStr = [...named[source].entries()].map(([i, l]) => (i === l ? i : `${i} as ${l}`)).join(', ');
    lines.push(`import { ${namedStr} } from '${source}'`);
  }
  for (const source of sideEffects) lines.push(`import '${source}'`);
  return lines.join('\n');
}

// =====================================================================
// 宿主 template：定位顶层 lc-* 标签
// =====================================================================

function findTopLevelLcTags(templateContent) {
  const ast = parseTemplate(templateContent, { comments: true });
  const hits = [];
  walkHost(ast, false);
  function walkHost(node, inVFor) {
    if (!node) return;
    const type = node.type;
    if (type === NT.IF) {
      for (const branch of node.branches || []) walkHost(branch, inVFor);
      return;
    }
    if (type === NT.IF_BRANCH) {
      for (const child of node.children || []) walkHost(child, inVFor);
      return;
    }
    if (type === NT.FOR) {
      for (const child of node.children || []) walkHost(child, true);
      return;
    }
    const children = node.children || [];
    for (const child of children) {
      if (child.type !== NT.ELEMENT) { walkHost(child, inVFor); continue; }
      const tag = normalizeTag(child.tag);
      const selfVFor = (child.props || []).some(p => p.type === NT.DIRECTIVE && p.name === 'for');
      if (COMPONENT_MAP[tag] && !inVFor && !selfVFor) {
        hits.push({ tag, node: child });
        // 不递归进入已命中的 lc 标签（其内部整体内联）
        continue;
      }
      walkHost(child, inVFor || selfVFor);
    }
  }
  return { ast, hits };
}

/** 从宿主标签 attrs 解析 lc-relate-form-list 的静态 displayMode；动态绑定返回 null */
function resolveRelateFormListDisplayMode(tagAttrs) {
  const dm = tagAttrs.displayMode;
  if (!dm) return 'tabs';
  if (dm.type === 'static') {
    const v = String(dm.value || 'tabs').replace(/^['"]|['"]$/g, '');
    return v === 'collapse' ? 'collapse' : 'tabs';
  }
  return null;
}

/** 按静态 displayMode 裁剪模板，避免 inactive 分支的内层 lc 被误二次解包 */
function pruneRelateFormListTemplate(content, mode) {
  if (!mode) return content;
  let s = content;
  if (mode === 'tabs') {
    s = s.replace(/<!-- RELATE_UNPACK_COLLAPSE_START -->[\s\S]*?<!-- RELATE_UNPACK_COLLAPSE_END -->\s*/m, '');
    s = s.replace(/<!-- RELATE_UNPACK_TABS_START -->\s*<template\s+v-else-if="displayMode\s*===\s*'tabs'">\s*/m, '');
    s = s.replace(/\s*<\/template>\s*<!-- RELATE_UNPACK_TABS_END -->\s*/m, '\n');
    // 移除 collapse/tabs 分支后，empty-wrapper 的 v-else-if 失去前置 v-if，须改为独立 v-if
    s = s.replace(
      /v-else-if="!loading\s*&&\s*fieldConfigs\.length\s*===\s*0"/g,
      'v-if="!loading && fieldConfigs.length === 0"'
    );
    return s;
  }
  if (mode === 'collapse') {
    s = s.replace(/<!-- RELATE_UNPACK_TABS_START -->[\s\S]*?<!-- RELATE_UNPACK_TABS_END -->\s*/m, '');
    s = s.replace(
      /v-if="displayMode\s*===\s*'collapse'\s*&&\s*fieldConfigs\.length\s*>\s*0"/,
      'v-if="fieldConfigs.length > 0"'
    );
    return s;
  }
  return content;
}

/**
 * 从宿主标签节点读取 attrs → { propCamelName: {type:'static'|'dynamic', value} }
 */
function extractTagAttrs(node) {
  const attrs = {};
  for (const prop of node.props || []) {
    if (prop.type === NT.ATTRIBUTE) {
      if (prop.name === 'class' || prop.name === 'style' || prop.name === 'ref') continue;
      attrs[kebabToCamel(prop.name)] = { type: 'static', value: prop.value ? prop.value.content : '' };
    } else if (prop.type === NT.DIRECTIVE && prop.name === 'bind' && prop.arg && prop.arg.isStatic) {
      const name = kebabToCamel(prop.arg.content);
      if (name === 'class' || name === 'style') continue;
      attrs[name] = { type: 'dynamic', value: prop.exp ? prop.exp.content : 'undefined' };
    }
  }
  return attrs;
}

function extractStaticRef(node) {
  for (const prop of node.props || []) {
    if (prop.type === NT.ATTRIBUTE && prop.name === 'ref' && prop.value && prop.value.content) {
      return String(prop.value.content).trim();
    }
  }
  return null;
}

function buildUnpackRefName(info, idx) {
  return `lc_${info.comp}_${idx}`;
}

/** 解包后的 template 区块标记，供页面优化等功能识别主要区域 */
function wrapUnpackTemplateBlock(html, hitTag, idx, wrapperRef) {
  const blockId = wrapperRef;
  return `<!-- 解包自 ${hitTag} 实例 ${idx} -->\n<!-- LC_BLOCK: ${blockId} -->\n${html}\n<!-- /LC_BLOCK -->`;
}

// =====================================================================
// 主入口（支持迭代：父组件解包后继续解包新露出的顶层 lc-*）
// =====================================================================

const UNPACK_MAX_PASSES = 5;

function unpackVueSource(vueSource) {
  let current = vueSource;
  let totalCount = 0;
  const counters = {};
  const styleByType = {};

  for (let pass = 0; pass < UNPACK_MAX_PASSES; pass++) {
    const result = unpackOnePass(current, counters, styleByType);
    if (!result.unpacked) {
      if (pass === 0) {
        return result;
      }
      break;
    }
    totalCount += result.count;
    current = result.vueSource;
  }

  if (totalCount === 0) {
    return { unpacked: false, vueSource, message: '未发现可解包的顶层 lc-* 组件' };
  }
  return { unpacked: true, vueSource: current, count: totalCount };
}

/**
 * 单轮解包：仅处理当前模板中非 v-for 的顶层 lc-* 标签。
 * counters / styleByType 跨轮次共享，避免实例序号冲突与样式重复。
 */
function unpackOnePass(vueSource, counters, styleByType) {
  const { descriptor, errors } = parseSfc(vueSource, { filename: 'Page.vue' });
  if (errors && errors.length) {
    throw new Error('宿主页面 SFC 解析失败: ' + errors.map(e => e.message || e).join('; '));
  }
  if (!descriptor.template) {
    throw new Error('宿主页面缺少 <template>');
  }

  const templateContent = descriptor.template.content;
  const { hits } = findTopLevelLcTags(templateContent);
  if (!hits.length) {
    return { unpacked: false, vueSource, message: '未发现可解包的顶层 lc-* 组件' };
  }

  const scriptSegments = [];
  const componentImportDecls = [];
  const ensureVue = new Set();
  const templateReplacements = [];
  let needsPropHelper = false;
  /** 本轮新产生的类型，用于追加 style（已在宿主中的不重复写） */
  const stylesAddedThisPass = new Set();

  for (const hit of hits) {
    const info = COMPONENT_MAP[hit.tag];
    const comp = info.comp;
    counters[comp] = (counters[comp] || 0) + 1;
    const idx = counters[comp];
    const prefix = `lc_${comp}_${idx}_`;
    const typeWrapper = `lc_${comp}-wrapper`;
    const instWrapper = `lc_${comp}_${idx}-wrapper`;

    const cdesc = loadComponentSfc(hit.tag);
    const tagAttrs = extractTagAttrs(hit.node);
    const hostRef = extractStaticRef(hit.node);
    const wrapperRef = hostRef || buildUnpackRefName(info, idx);

    const scriptRes = processComponentScript(cdesc, prefix, tagAttrs, hit.tag);
    if (scriptRes.needsPropHelper) needsPropHelper = true;
    scriptRes.usedVue.forEach(v => ensureVue.add(v));
    componentImportDecls.push(...scriptRes.importDecls);

    const topBindings = collectTopBindings(cdesc, scriptRes.propNames, prefix);
    let relateTemplateOverride = null;
    if (hit.tag === 'lc-relate-form-list' && cdesc.template) {
      const mode = resolveRelateFormListDisplayMode(tagAttrs);
      if (mode) {
        relateTemplateOverride = pruneRelateFormListTemplate(cdesc.template.content, mode);
      }
    }
    let html = unpackComponentTemplate(cdesc, prefix, typeWrapper, instWrapper, topBindings.names, scriptRes.propNames, relateTemplateOverride);
    html = html.replace(
      /^<div class="/,
      `<div ref="${wrapperRef}" class="`
    );
    html = wrapUnpackTemplateBlock(html, hit.tag, idx, wrapperRef);

    scriptSegments.push(`// --- 解包自 ${hit.tag} 实例 ${idx} ---\n${scriptRes.bodyCode}`);

    if (!styleByType[comp]) {
      let style = processComponentStyle(cdesc, typeWrapper, comp);
      if (comp === 'lcrelateformlist') {
        style = appendRelateFormListEmbedLayoutFix(style, typeWrapper);
      }
      styleByType[comp] = style;
      stylesAddedThisPass.add(comp);
    }

    templateReplacements.push({ start: hit.node.loc.start.offset, end: hit.node.loc.end.offset, html });
  }

  const newTemplateInner = applyReplacements(templateContent, templateReplacements.map(r => ({ start: r.start, end: r.end, text: r.html })));

  const hostScript = (descriptor.scriptSetup && descriptor.scriptSetup.content) || '';
  const { hostImports, hostBody } = splitHostScript(hostScript);
  const mergedImports = mergeImports(hostImports, componentImportDecls, ensureVue);
  const helperAlready = hostScript.includes('__unpackNormalizeProp');
  const helperBlock = needsPropHelper && !helperAlready ? UNPACK_PROP_HELPER + '\n\n' : '';
  const newScript = `${mergedImports}\n\n${helperBlock}${hostBody.trim()}\n\n${scriptSegments.join('\n\n')}\n`;

  const hostStyle = (descriptor.styles || []).map(s => s.content).join('\n');
  const mergedStyleParts = [hostStyle.trim()];
  for (const comp of stylesAddedThisPass) {
    if (styleByType[comp] && styleByType[comp].trim()) {
      mergedStyleParts.push(`/* --- 解包自 lc-${comp} 类型 --- */\n${styleByType[comp].trim()}`);
    }
  }
  const newStyle = mergedStyleParts.filter(Boolean).join('\n\n');

  const scoped = (descriptor.styles || []).some(s => s.scoped) ? ' scoped' : ' scoped';
  let result = `<template>\n${newTemplateInner}\n</template>\n\n<script setup>\n${newScript}</script>\n\n<style${scoped}>\n${newStyle}\n</style>\n`;
  result = result.replace(
    /from\s+(['"])\.\.?\/([^'"]+\.vue)\1/g,
    (_, q, p) => {
      const base = path.posix.basename(String(p).replace(/\\/g, '/'));
      return `from ${q}@/components/lowCode/${base}${q}`;
    }
  );

  return { unpacked: true, vueSource: result, count: hits.length };
}

/**
 * 收集组件顶层非 import 绑定名（用于 template 重命名）。
 */
function collectTopBindings(descriptor, propNames) {
  const scriptContent = (descriptor.scriptSetup && descriptor.scriptSetup.content) || (descriptor.script && descriptor.script.content) || '';
  const ast = babelParser.parse(scriptContent, { sourceType: 'module', plugins: [] });
  const importedNames = new Set();
  const names = new Set();
  traverse(ast, {
    ImportDeclaration(p) { p.node.specifiers.forEach(s => importedNames.add(s.local.name)); },
    Program(p) {
      p.scope.crawl();
      for (const name of Object.keys(p.scope.bindings)) {
        if (importedNames.has(name)) continue;
        names.add(name);
      }
      p.stop();
    },
  });
  // props 变量名与 emit 不作为 template 绑定（已被替换/删除）；propNames 用 props.xxx 单独通道
  names.delete('props');
  names.delete('emit');
  return { names };
}

/**
 * 拆分宿主 <script setup>：import 行 与 其余 body。
 */
function splitHostScript(scriptContent) {
  if (!scriptContent.trim()) return { hostImports: [], hostBody: '' };
  const ast = babelParser.parse(scriptContent, { sourceType: 'module', plugins: [] });
  const hostImports = [];
  traverse(ast, {
    ImportDeclaration(p) {
      hostImports.push(generate(p.node).code);
      p.remove();
    },
  });
  const hostBody = generate(ast, { comments: true }).code;
  return { hostImports, hostBody };
}

module.exports = { unpackVueSource, COMPONENT_MAP };
