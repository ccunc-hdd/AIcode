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
// 普通对象再对 value 做一层 unref：defaultQueryParams 等字面量迁入 script 后，嵌套的 prop/computed 不会自动解包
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
  if (v && typeof v === 'object' && !Array.isArray(v) && Object.getPrototypeOf(v) === Object.prototype) {
    const out = {};
    for (const k of Object.keys(v)) {
      out[k] = unref(v[k]);
    }
    return out;
  }
  return v;
}`;

/**
 * 跨实例共享的纯函数。各解包实例将同名 helper 折叠为别名，避免 28×form / 27×list 重复拷贝。
 * 标记：源码中出现 __unpackGetLabel 即视为已注入整块。
 */
const UNPACK_SHARED_HELPERS = `function __unpackSafeJsonParse(str) {
  if (!str) return [];
  try {
    const trimmed = String(str).trim();
    if (trimmed.startsWith('[') || trimmed.startsWith('{')) {
      const processedStr = trimmed
        .replace(/:\\s*(-?\\d{15,})(?=\\s*[,}\\]])/g, ': "$1"')
        .replace(/([\\[,]\\s*)(-?\\d{15,})(?=\\s*[,}\\]])/g, '$1"$2"');
      return JSON.parse(processedStr);
    }
    return trimmed;
  } catch (e) {
    try { return JSON.parse(str); } catch (err) { return []; }
  }
}
function __unpackGetLabel(options, value) {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = __unpackSafeJsonParse(value); } catch (e) { valArr = value; }
  }
  const resolve = (val) => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id !== undefined ? node.id : node.value) === String(val)) return node.name || node.label;
      if (node.children && node.children.length > 0) stack.push(...node.children);
    }
    return val;
  };
  if (Array.isArray(valArr)) return valArr.map((v) => resolve(v)).join(', ');
  return resolve(valArr);
}
function __unpackGetImgPreviewUrl(val) {
  if (!val) return '';
  const baseUrl = import.meta.env.VITE_APP_BASE_API || '';
  const firstFile = String(val).split(',')[0];
  return firstFile.startsWith('http') ? firstFile : window.location.origin + baseUrl + '/file/' + firstFile;
}
function __unpackOmitEmptyQueryValues(params) {
  const result = {};
  if (!params) return result;
  Object.keys(params).forEach((key) => {
    const v = params[key];
    if (v !== '' && v !== null && v !== undefined) result[key] = v;
  });
  return result;
}
function __unpackGetButtonTypes(normalizedButtons) {
  if (!Array.isArray(normalizedButtons)) return [];
  return normalizedButtons.map((btn) => (typeof btn === 'object' && btn !== null ? btn.type : btn));
}
function __unpackGetButtonType(type) {
  const typeMap = { view: 'primary', edit: 'primary', delete: 'danger', submit: 'success', audit: 'warning' };
  return typeMap[type] || 'primary';
}
function __unpackGetButtonIcon(type) {
  const iconMap = { view: 'View', edit: 'Edit', delete: 'Delete', submit: 'Promotion', audit: 'Checked' };
  return iconMap[type] || 'View';
}
function __unpackIsOptionsFieldForm(col) {
  return ['select', 'options', 'cascader', 'tree-select', 'radio', 'checkbox-group', 'transfer', 'relate-dept', 'dept'].includes(col && col.componentType);
}
function __unpackIsOptionsFieldList(col) {
  if (!col || !col.componentType) return false;
  if (col.componentType.includes('date') || col.componentType.includes('time')) return false;
  return ['select', 'options', 'cascader', 'radio'].includes(col.componentType);
}
function __unpackIsFullRow(col) {
  const t = (col && col.componentType) || '';
  if (['input-relate', 'related', 'relate-user', 'relate-dept'].includes(t)) return true;
  if (col && col.relate && String(col.relate).trim()) return true;
  return ['textarea', 'editor', 'code-editor', 'transfer', 'map', 'remark', 'upload', 'image-upload', 'audio', 'video', 'upload-image', 'image', 'upload-file', 'file'].includes(t);
}
function __unpackGetColSpan(col) {
  const t = (col && col.componentType) || '';
  // 相关字段 / 整行组件类型一律整行（忽略历史 span=12）
  if (['input-relate', 'related', 'relate-user', 'relate-dept'].includes(t)) return 24;
  if (col && col.relate && String(col.relate).trim()) return 24;
  if (__unpackIsFullRow(col)) return 24;
  if (col && col.span != null && col.span !== '') {
    const n = Number(col.span);
    if (!Number.isNaN(n) && n > 0) return Math.min(24, Math.max(1, n));
  }
  return 12;
}
function __unpackResolveRecordId(id) {
  if (id == null || id === '') return id;
  if (typeof id === 'object') return id.id ?? id.recordId ?? null;
  return id;
}
function __unpackResolveMode(mode) {
  if (mode == null || mode === '') return 'add';
  if (typeof mode === 'object') return String(mode.mode ?? mode.value ?? 'add');
  return String(mode);
}
function __unpackGetUploadAction(tableName) {
  return '/lowCode/file/upload/' + (tableName || '');
}`;

/** 实例绑定名 → 共享 helper；isOptionsField / getUploadAction 按 tag 特判 */
const SHARED_HELPER_ALIAS = {
  safeJsonParse: '__unpackSafeJsonParse',
  getLabel: '__unpackGetLabel',
  getImgPreviewUrl: '__unpackGetImgPreviewUrl',
  omitEmptyQueryValues: '__unpackOmitEmptyQueryValues',
  getButtonTypes: '__unpackGetButtonTypes',
  getButtonType: '__unpackGetButtonType',
  getButtonIcon: '__unpackGetButtonIcon',
  isFullRow: '__unpackIsFullRow',
  getColSpan: '__unpackGetColSpan',
  resolveRecordId: '__unpackResolveRecordId',
  resolveMode: '__unpackResolveMode',
};

function resolveSharedHelperName(baseName, tag) {
  if (baseName === 'isOptionsField') {
    return tag === 'lc-list' ? '__unpackIsOptionsFieldList' : '__unpackIsOptionsFieldForm';
  }
  if (baseName === 'getUploadAction') return '__unpackGetUploadAction';
  return SHARED_HELPER_ALIAS[baseName] || null;
}

/**
 * 将实例内纯 helper 函数体替换为共享实现别名，返回 { code, usedShared:Set }。
 */
function aliasInstanceSharedHelpers(bodyCode, prefix, tag) {
  if (!bodyCode || !prefix) return { code: bodyCode || '', usedShared: new Set() };
  let ast;
  try {
    ast = babelParser.parse(bodyCode, { sourceType: 'module', errorRecovery: true, plugins: [] });
  } catch (e) {
    return { code: bodyCode, usedShared: new Set() };
  }
  const usedShared = new Set();
  const tableNameId = t.identifier(prefix + 'prop_tableName');

  const applyAlias = (baseName, replaceInit) => {
    const shared = resolveSharedHelperName(baseName, tag);
    if (!shared) return false;
    usedShared.add(shared);
    // getUploadAction 依赖 tableName，保留薄包装
    if (baseName === 'getUploadAction') {
      replaceInit(
        t.arrowFunctionExpression(
          [],
          t.callExpression(t.identifier(shared), [
            t.memberExpression(tableNameId, t.identifier('value')),
          ])
        )
      );
    } else {
      replaceInit(t.identifier(shared));
    }
    return true;
  };

  traverse(ast, {
    FunctionDeclaration(p) {
      const name = p.node.id && p.node.id.name;
      if (!name || !name.startsWith(prefix)) return;
      const baseName = name.slice(prefix.length);
      if (!resolveSharedHelperName(baseName, tag)) return;
      applyAlias(baseName, (init) => {
        p.replaceWith(
          t.variableDeclaration('const', [t.variableDeclarator(t.identifier(name), init)])
        );
      });
    },
    VariableDeclarator(p) {
      if (!t.isIdentifier(p.node.id)) return;
      const name = p.node.id.name;
      if (!name.startsWith(prefix)) return;
      const baseName = name.slice(prefix.length);
      if (!resolveSharedHelperName(baseName, tag)) return;
      const init = p.node.init;
      if (!init) return;
      if (!t.isArrowFunctionExpression(init) && !t.isFunctionExpression(init)) return;
      applyAlias(baseName, (next) => {
        p.node.init = next;
      });
    },
  });

  return { code: generate(ast, { comments: true, retainLines: false }).code, usedShared };
}

/**
 * 对已解包整页源码做 helper 别名收折（兼容历史产物），并确保注入共享块。
 */
function retrofitSharedHelpers(vueSource) {
  if (!vueSource || !vueSource.includes('<script')) return vueSource;
  const scriptMatch = vueSource.match(/<script\b[^>]*>([\s\S]*?)<\/script>/);
  if (!scriptMatch) return vueSource;
  const scriptBody = scriptMatch[1];
  let ast;
  try {
    ast = babelParser.parse(scriptBody, { sourceType: 'module', errorRecovery: true, plugins: [] });
  } catch (e) {
    return vueSource;
  }

  const usedShared = new Set();
  const prefixRe = /^(lc_lcform_\d+_|lc_lclist_\d+_)/;

  const applyAlias = (prefix, baseName, tag, replaceInit) => {
    const shared = resolveSharedHelperName(baseName, tag);
    if (!shared) return;
    usedShared.add(shared);
    if (baseName === 'getUploadAction') {
      replaceInit(
        t.arrowFunctionExpression(
          [],
          t.callExpression(t.identifier(shared), [
            t.memberExpression(t.identifier(prefix + 'prop_tableName'), t.identifier('value')),
          ])
        )
      );
    } else {
      replaceInit(t.identifier(shared));
    }
  };

  traverse(ast, {
    FunctionDeclaration(p) {
      const name = p.node.id && p.node.id.name;
      if (!name) return;
      const pm = name.match(prefixRe);
      if (!pm) return;
      const prefix = pm[1];
      const baseName = name.slice(prefix.length);
      const tag = prefix.includes('lcform') ? 'lc-form' : 'lc-list';
      if (!resolveSharedHelperName(baseName, tag)) return;
      applyAlias(prefix, baseName, tag, (init) => {
        p.replaceWith(
          t.variableDeclaration('const', [t.variableDeclarator(t.identifier(name), init)])
        );
      });
    },
    VariableDeclarator(p) {
      if (!t.isIdentifier(p.node.id)) return;
      const name = p.node.id.name;
      const pm = name.match(prefixRe);
      if (!pm) return;
      const prefix = pm[1];
      const baseName = name.slice(prefix.length);
      const tag = prefix.includes('lcform') ? 'lc-form' : 'lc-list';
      if (!resolveSharedHelperName(baseName, tag)) return;
      const init = p.node.init;
      if (!init || (!t.isArrowFunctionExpression(init) && !t.isFunctionExpression(init))) return;
      applyAlias(prefix, baseName, tag, (next) => {
        p.node.init = next;
      });
    },
  });

  if (!usedShared.size) return vueSource;

  let nextScript = generate(ast, { comments: true, retainLines: false }).code;
  if (!/function\s+__unpackGetLabel\b/.test(nextScript)) {
    const importBlock = nextScript.match(/^(?:\s*import\s.+;\s*)+/);
    if (importBlock) {
      nextScript = importBlock[0] + '\n' + UNPACK_SHARED_HELPERS + '\n\n' + nextScript.slice(importBlock[0].length);
    } else {
      nextScript = UNPACK_SHARED_HELPERS + '\n\n' + nextScript;
    }
  }

  return vueSource.slice(0, scriptMatch.index)
    + scriptMatch[0].replace(scriptBody, nextScript)
    + vueSource.slice(scriptMatch.index + scriptMatch[0].length);
}

const NT = { ROOT: 0, ELEMENT: 1, TEXT: 2, COMMENT: 3, SIMPLE_EXPRESSION: 4, INTERPOLATION: 5, ATTRIBUTE: 6, DIRECTIVE: 7, COMPOUND: 8, IF: 9, IF_BRANCH: 10, FOR: 11, TEXT_CALL: 12 };

/**
 * 解包组件源码目录解析优先级：
 * 1. 环境变量 LOWCODE_COMPONENTS_DIR（Docker/1Panel 推荐）
 * 2. 本地 monorepo：../huidiandian-ui/src/components/lowCode（开发优先用最新源码）
 * 3. 镜像/部署目录内 vendored 副本：./components/lowCode
 */
function resolveLowcodeDir() {
  const candidates = [];
  if (process.env.LOWCODE_COMPONENTS_DIR) {
    candidates.push(path.resolve(process.env.LOWCODE_COMPONENTS_DIR));
  }
  candidates.push(path.resolve(__dirname, '../huidiandian-ui/src/components/lowCode'));
  candidates.push(path.resolve(__dirname, 'components/lowCode'));

  for (const dir of candidates) {
    if (fs.existsSync(path.join(dir, 'LcList.vue'))) {
      return dir;
    }
  }
  return candidates[0];
}

let LOWCODE_DIR = resolveLowcodeDir();

function getLowcodeDir() {
  return LOWCODE_DIR;
}

/** 供启动校验 / 测试刷新路径（env 变更后可再调） */
function refreshLowcodeDir() {
  LOWCODE_DIR = resolveLowcodeDir();
  clearComponentCache();
  return LOWCODE_DIR;
}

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

/**
 * 解包后校验：扫描脚本中是否存在"折断"的组件前缀（孤立的 lc_lclist_1 / lc_lcform_2 等
 * 后不跟合法续接）。P1 起 lc-list 合法形态为 `const lc_lclist_N = create…` / `lc_lclist_N.xxx`。
 * @param {string} scriptCode 纯 script 代码（不含 template / style）
 * @returns {{prefix:string, line:number, snippet:string}[]}
 */
function validateUnpackedPrefixes(scriptCode) {
  if (!scriptCode) return [];
  const issues = [];
  const compTags = Object.values(COMPONENT_MAP).map(c => c.comp);
  const tagAlt = compTags.join('|');
  // 匹配 lc_lc{comp}_N；后跟 . / _ / - / = / ) / , / ; / 引号 等视为合法
  const danglingRe = new RegExp(`\\blc_(${tagAlt})_\\d+\\b`, 'g');
  let m;
  const lines = scriptCode.split('\n');
  while ((m = danglingRe.exec(scriptCode))) {
    const prefix = m[0];
    const after = scriptCode.slice(m.index + prefix.length);
    // 合法续接：成员访问、赋值、调用参数、字符串字面量闭合、注释等
    if (/^([._\w-]|(\s*=)|[)\],;]|['"`]|(\s*\/\/)|(\s*\*))/.test(after)) continue;
    // 排除注释行中作为文字描述出现的
    const before = scriptCode.slice(Math.max(0, m.index - 50), m.index);
    if (before.includes('//') || before.includes('/*')) continue;
    const lineIdx = scriptCode.slice(0, m.index).split('\n').length - 1;
    const line = lines[lineIdx] || '';
    // 排除 CSS class 绑定中的合法出现（如 class="lc_lclist_1-wrapper"）
    if (/\bclass\s*[:=]\s*['"`]/.test(line)) continue;
    issues.push({ prefix, line: lineIdx + 1, snippet: line.trim() });
  }
  return issues;
}

function assertLowcodeComponentsAvailable() {
  const dir = getLowcodeDir();
  const required = Object.values(COMPONENT_MAP).map((info) => info.file);
  required.push('DynamicRenderer.vue');
  required.push('createLcListRuntime.js');
  required.push('createLcFormRuntime.js');
  const missing = required.filter((file) => !fs.existsSync(path.join(dir, file)));
  if (missing.length) {
    throw new Error(
      `解包组件源码目录不可用: ${dir}\n`
      + `缺少: ${missing.join(', ')}\n`
      + `请设置 LOWCODE_COMPONENTS_DIR，或执行 npm run sync-components 后重新构建镜像。`
    );
  }
  return dir;
}

/** 薄壳模板中仍以裸名出现、解包后应绑到实例对象的配置项 */
const LC_LIST_TEMPLATE_BARE_PROPS = new Set([
  'showTree', 'layoutMode', 'treeTitle', 'treeProps', 'treeRelationField',
  'formOpenType', 'canOperate', 'hasCardActions', 'showPagination',
  'showAdvanced', 'showToolbar', 'viewType', 'extraFormData',
]);

const LC_LIST_BOOLEAN_PROPS = new Set([
  'showTree', 'showOperations', 'showAdvanced', 'showSearch', 'showToolbar', 'showPagination',
]);

const LC_LIST_NUMBER_PROPS = new Set(['pageSize']);

/**
 * 解析静态 bool 属性。
 * @returns {true|false|null} null = 动态/不确定，禁止硬裁
 */
function resolveStaticBoolAttr(tagAttrs, name, defaultVal) {
  const attr = tagAttrs && tagAttrs[name];
  if (!attr) return defaultVal;
  if (attr.type === 'static') {
    if (attr.value === '' || attr.value === true || attr.value === 'true') return true;
    if (attr.value === false || attr.value === 'false') return false;
    return null;
  }
  if (attr.type === 'dynamic') {
    const expr = String(attr.value || '').trim();
    if (expr === 'true') return true;
    if (expr === 'false') return false;
    return null;
  }
  return null;
}

/**
 * 解析静态字符串（含 :layout-mode="'compact'" 字面量）。
 * @returns {{ kind: 'absent'|'static'|'dynamic', value?: string }}
 */
function resolveStaticStringAttr(tagAttrs, name) {
  const attr = tagAttrs && tagAttrs[name];
  if (!attr) return { kind: 'absent' };
  if (attr.type === 'static') {
    return { kind: 'static', value: String(attr.value == null ? '' : attr.value) };
  }
  if (attr.type === 'dynamic') {
    const expr = String(attr.value || '').trim();
    const m = expr.match(/^(['"`])([\s\S]*)\1$/);
    if (m) return { kind: 'static', value: m[2] };
    return { kind: 'dynamic' };
  }
  return { kind: 'dynamic' };
}

/** 实例是否需要左树（true/false/null=不确定） */
function instanceNeedsTree(tagAttrs) {
  return resolveStaticBoolAttr(tagAttrs, 'showTree', false);
}

/**
 * 实例是否需要 import：默认 toolbar 含 import。
 * 仅当能证明无 import（显式 toolbarButtons 不含 import，或 showToolbar=false）才返回 false。
 */
function instanceNeedsImport(tagAttrs) {
  const showToolbar = resolveStaticBoolAttr(tagAttrs, 'showToolbar', true);
  if (showToolbar === false) return false;
  if (showToolbar === null) return null;
  const attr = tagAttrs && tagAttrs.toolbarButtons;
  if (!attr) return true;
  if (attr.type === 'static') {
    // 静态字符串少见；保守保留
    return null;
  }
  const expr = String(attr.value || '').trim();
  if (/^\[/.test(expr)) {
    if (/['"`]import['"`]/.test(expr)) return true;
    // 静态数组字面量且无 'import'
    if (/^\[\s*([`'"][\w]+[`'"]\s*,\s*)*[`'"][\w]+[`'"]\s*\]$/.test(expr)
        || /^\[\s*\]$/.test(expr)
        || /^\[\s*([`'"][\w]+[`'"]\s*,\s*)*[`'"][\w]+[`'"]\s*,?\s*\]$/.test(expr)) {
      return false;
    }
    return null;
  }
  return null;
}

/** 实例是否需要高级搜索 */
function instanceNeedsAdvanced(tagAttrs) {
  return resolveStaticBoolAttr(tagAttrs, 'showAdvanced', true);
}

function createListFeatureUnion() {
  return {
    seen: 0,
    keepTree: false,
    keepImport: false,
    keepAdvanced: false,
    /** @type {Set<string>} 'compact'|'standard'|'dynamic' */
    layoutModes: new Set(),
  };
}

function contributeListFeatures(union, tagAttrs) {
  if (!union) return;
  union.seen += 1;
  const tree = instanceNeedsTree(tagAttrs);
  if (tree === true || tree === null) union.keepTree = true;
  const imp = instanceNeedsImport(tagAttrs);
  if (imp === true || imp === null) union.keepImport = true;
  const adv = instanceNeedsAdvanced(tagAttrs);
  if (adv === true || adv === null) union.keepAdvanced = true;
  const layout = resolveStaticStringAttr(tagAttrs, 'layoutMode');
  if (layout.kind === 'dynamic') {
    union.layoutModes.add('dynamic');
  } else if (layout.kind === 'static' && layout.value === 'compact') {
    union.layoutModes.add('compact');
  } else {
    // 缺省或 standard
    union.layoutModes.add('standard');
  }
}

/** 删除 // #region unpack-feature:X ... // #endregion unpack-feature:X */
function stripUnpackFeatureRegion(code, feature) {
  if (!code || !feature) return code;
  const re = new RegExp(
    `[ \\t]*\\/\\/\\s*#region\\s+unpack-feature:${feature}\\b[^\\n]*\\n[\\s\\S]*?[ \\t]*\\/\\/\\s*#endregion\\s+unpack-feature:${feature}\\b[^\\n]*\\n?`,
    'g'
  );
  return code.replace(re, '');
}

function pruneListRuntimeFeatures(code, union) {
  if (!code || !union) return code;
  let out = code;
  if (!union.keepTree) out = stripUnpackFeatureRegion(out, 'tree');
  if (!union.keepImport) out = stripUnpackFeatureRegion(out, 'import');
  if (!union.keepAdvanced) out = stripUnpackFeatureRegion(out, 'advanced');
  return out;
}

/** 内联 runtime 时去掉过长文件头 JSDoc / AI 指南注释 */
function stripRuntimeNoiseComments(code) {
  if (!code) return code;
  let out = code;
  out = out.replace(/^\/\*\*[\s\S]*?\*\/\s*(?=function\s+createLc(?:List|Form)Runtime\b)/m, '');
  out = out.replace(/\/\*\*[\s\S]*?【AI\s*使用指南】[\s\S]*?\*\//g, '');
  return out;
}

/**
 * 按 class 名删除配对的 <div>...</div>（含紧邻前置 HTML 注释）。
 */
function removeDivBlocksByClass(html, className) {
  if (!html || !className) return html;
  let result = html;
  const classRe = new RegExp(`class=["'][^"']*\\b${className}\\b[^"']*["']`);
  let guard = 0;
  while (guard++ < 30) {
    const classMatch = classRe.exec(result);
    if (!classMatch) break;
    let start = result.lastIndexOf('<div', classMatch.index);
    if (start < 0) break;
    const before = result.slice(0, start);
    const commentMatch = before.match(/<!--[\s\S]*?-->\s*$/);
    if (commentMatch) {
      start = before.length - commentMatch[0].length;
    }
    const openTagEnd = result.indexOf('>', classMatch.index);
    if (openTagEnd < 0) break;
    let depth = 1;
    let i = openTagEnd + 1;
    while (i < result.length && depth > 0) {
      const nextOpen = result.indexOf('<div', i);
      const nextClose = result.indexOf('</div>', i);
      if (nextClose < 0) {
        depth = 0;
        break;
      }
      if (nextOpen >= 0 && nextOpen < nextClose) {
        depth += 1;
        i = nextOpen + 4;
      } else {
        depth -= 1;
        i = nextClose + 6;
      }
    }
    result = result.slice(0, start) + result.slice(i);
  }
  return result;
}

/**
 * 实例级模板硬裁：仅当静态可证明关闭时删除 DOM。
 */
function pruneLcListInstanceTemplate(html, tagAttrs) {
  if (!html) return html;
  let out = html;
  const needTree = instanceNeedsTree(tagAttrs);
  if (needTree === false) {
    out = removeDivBlocksByClass(out, 'lc-tree-aside');
    out = removeDivBlocksByClass(out, 'tree-toggle-handle');
  }
  // 可选：showSearch / showToolbar / showAdvanced / import 对话框
  if (resolveStaticBoolAttr(tagAttrs, 'showSearch', true) === false) {
    out = out.replace(/\s*<el-form\b[^>]*class="[^"]*query-form[^"]*"[\s\S]*?<\/el-form>/, '');
  }
  if (resolveStaticBoolAttr(tagAttrs, 'showToolbar', true) === false) {
    out = removeDivBlocksByClass(out, 'table-toolbar');
  }
  if (instanceNeedsAdvanced(tagAttrs) === false) {
    out = out.replace(/\s*<el-button\b[^>]*>高级搜索<\/el-button>/g, '');
    out = out.replace(/\s*<!--\s*高级搜索[\s\S]*?-->\s*<el-drawer\b[\s\S]*?<\/el-drawer>/, '');
  }
  if (instanceNeedsImport(tagAttrs) === false) {
    out = out.replace(/\s*<!--\s*导入弹窗\s*-->\s*<el-dialog\b[\s\S]*?<\/el-dialog>/, '');
  }
  return out;
}

/**
 * 页级 layoutMode 并集裁 CSS：全 compact 去 standard；全 standard 去 compact；混用/动态全留。
 */
function pruneLcListStyleByLayoutUnion(css, union) {
  if (!css || !union || !union.seen) return css;
  const modes = union.layoutModes;
  if (modes.has('dynamic')) return css;
  const hasCompact = modes.has('compact');
  const hasStandard = modes.has('standard');
  if (hasCompact && hasStandard) return css;
  let out = css;
  if (hasCompact && !hasStandard) {
    // 去掉仅 standard 相关枝（含 embed 高度链）
    out = out.replace(/\/\*[^*]*layout-standard[^*]*\*\/[^\n]*/gi, '');
    out = out.replace(/[^\n{]*\.layout-standard[^{]*\{[^{}]*\}/g, '');
    out = out.replace(/[^\n{]*:has\(>\s*\.lc-list-container\.layout-standard\)[^{]*\{[^{}]*\}/g, '');
    out = out.replace(/[^\n{]*:has\(>\s*\.lc-list-container\.layout-standard\)[^\n{]*\{[^{}]*\}/g, '');
    // 多行规则：粗暴按选择器含 layout-standard 的规则块删
    out = stripCssRulesMatching(out, /layout-standard/);
  } else if (!hasCompact) {
    out = stripCssRulesMatching(out, /layout-compact/);
  }
  return out;
}

function stripCssRulesMatching(css, selRe) {
  try {
    const root = postcss.parse(css);
    root.walkRules((rule) => {
      if (selRe.test(rule.selector)) {
        rule.remove();
      }
    });
    return root.toString();
  } catch (e) {
    return css;
  }
}

/**
 * 全页解包收尾：按并集剪工厂 region + list 样式死枝。
 */
function applyLcListPageUnionPrune(vueSource, union) {
  if (!vueSource || !union || !union.seen) return vueSource;
  // region 锚点仅存在于 createLcListRuntime 内，可对整页安全剪枝
  let src = pruneListRuntimeFeatures(vueSource, union);
  if (union.layoutModes.size) {
    src = src.replace(
      /(\/\*\s*---\s*解包自 lc-lclist 类型\s*---\s*\*\/\n)([\s\S]*?)(?=\n\/\*\s*---\s*解包自|\n<\/style>|$)/,
      (m, head, body) => head + pruneLcListStyleByLayoutUnion(body, union)
    );
  }
  return src;
}

/** 缓存：内联后的 createLcListRuntime 源 + importDecls */
let _listRuntimeCache = null;
function clearListRuntimeCache() {
  _listRuntimeCache = null;
}

/** 薄壳模板中仍以裸名出现、解包后应绑到实例对象的配置项（form） */
const LC_FORM_TEMPLATE_BARE_PROPS = new Set([
  'layoutMode',
]);

/** 缓存：内联后的 createLcFormRuntime 源 + importDecls */
let _formRuntimeCache = null;
function clearFormRuntimeCache() {
  _formRuntimeCache = null;
}

/**
 * 从 lowcode 目录加载 createLcListRuntime.js，去掉 import/export，供页面内联。
 * @returns {{ code: string, importDecls: object[], usedVue: Set<string> }}
 */
function loadCreateLcListRuntimeInline() {
  if (_listRuntimeCache) return _listRuntimeCache;
  const file = path.join(getLowcodeDir(), 'createLcListRuntime.js');
  if (!fs.existsSync(file)) {
    throw new Error(`createLcListRuntime.js 不存在: ${file}`);
  }
  const raw = fs.readFileSync(file, 'utf8');
  const ast = babelParser.parse(raw, { sourceType: 'module', plugins: [] });
  const importDecls = [];
  const usedVue = new Set();
  traverse(ast, {
    ImportDeclaration(p) {
      const src = p.node.source && p.node.source.value;
      // 禁止页面 import UI 路径下的 runtime；函数体将内联
      if (src && /createLcListRuntime/.test(src)) {
        p.remove();
        return;
      }
      importDecls.push(p.node);
      if (src === 'vue') {
        for (const spec of p.node.specifiers) {
          if (t.isImportSpecifier(spec)) {
            const n = spec.imported.name || spec.imported.value;
            if (n) usedVue.add(n);
          }
        }
      }
      p.remove();
    },
    ExportNamedDeclaration(p) {
      if (p.node.declaration) {
        p.replaceWith(p.node.declaration);
      } else {
        p.remove();
      }
    },
    ExportDefaultDeclaration(p) {
      p.remove();
    },
  });
  let code = generate(ast, { comments: true, retainLines: false }).code;
  code = code.replace(/\bexport\s+function\s+createLcListRuntime\b/, 'function createLcListRuntime');
  code = code.replace(/\bexport\s+\{[^}]*createLcListRuntime[^}]*\}\s*;?/, '');
  code = stripRuntimeNoiseComments(code.trim());
  _listRuntimeCache = { code, importDecls, usedVue };
  return _listRuntimeCache;
}

/**
 * 登记共享列常量，返回 ident。
 */
function registerStaticColumnsIdent(columns, columnsRegistry, tableName) {
  if (!columns || !columns.length) return null;
  const json = JSON.stringify(columns);
  const registry = columnsRegistry || createColumnsRegistry();
  const key = tableName ? `t:${tableName}` : `h:${columnsContentHash(json)}`;
  let entry = registry.byKey.get(key);
  if (!entry) {
    let ident = columnsShareIdent(tableName, json);
    if ([...registry.byKey.values()].some((e) => e.ident === ident)) {
      ident = `${ident}_${columnsContentHash(json).slice(0, 6)}`;
    }
    entry = { ident, json };
    registry.byKey.set(key, entry);
    registry.decls.push(`const ${ident} = ${json};`);
  }
  return entry.ident;
}

function formatLcListStaticAttr(name, value) {
  if (LC_LIST_BOOLEAN_PROPS.has(name)) {
    if (value === '' || value === true || value === 'true') return 'true';
    if (value === false || value === 'false') return 'false';
  }
  if (LC_LIST_NUMBER_PROPS.has(name)) {
    const n = Number(value);
    return Number.isFinite(n) ? String(n) : JSON.stringify(value);
  }
  return JSON.stringify(value);
}

function isSimpleLiteralExpr(expr) {
  const s = String(expr || '').trim();
  return /^(true|false|null|undefined|\d+(\.\d+)?|(['"`])(?:\\.|(?!\2).)*\2)$/.test(s);
}

/**
 * lc-list P1：生成 `const instId = createLcListRuntime({...})`，不再 AST 整份前缀拷贝。
 */
function processLcListRuntimeInstance(instId, tagAttrs, tableMetadata, passIndex, columnsRegistry) {
  const usedVue = new Set(['unref']);
  let needsPropHelper = false;
  const optsLines = [`instanceId: ${JSON.stringify(instId)}`];

  for (const [name, attr] of Object.entries(tagAttrs || {})) {
    if (!attr) continue;
    if (attr.type === 'static') {
      optsLines.push(`${name}: ${formatLcListStaticAttr(name, attr.value)}`);
    } else if (attr.type === 'dynamic') {
      const expr = fixTemplateAutoUnwrapExpr(attr.value);
      if (isSimpleLiteralExpr(expr)) {
        optsLines.push(`${name}: ${expr.trim()}`);
      } else {
        needsPropHelper = true;
        usedVue.add('unref');
        optsLines.push(`get ${name}() { return __unpackNormalizeProp(${JSON.stringify(name)}, ${expr}) }`);
      }
    }
  }

  const resolved = tableMetadata
    ? resolveInstanceColumns('lc-list', tagAttrs, tableMetadata, passIndex == null ? 0 : passIndex)
    : null;
  if (resolved) {
    const ident = registerStaticColumnsIdent(resolved.columns, columnsRegistry, resolved.tableName);
    if (ident) optsLines.push(`staticColumns: ${ident}`);
  }

  optsLines.push('router: useRouter()');
  optsLines.push('hasOperationSlot: false');

  const runtime = loadCreateLcListRuntimeInline();
  runtime.usedVue.forEach((v) => usedVue.add(v));

  // DynamicRenderer 来自 LcList 薄壳模板依赖
  const dynImport = babelParser.parse(
    `import DynamicRenderer from './DynamicRenderer.vue'`,
    { sourceType: 'module' }
  ).program.body[0];

  const bodyCode = `const ${instId} = createLcListRuntime({\n  ${optsLines.join(',\n  ')}\n})`;

  return {
    bodyCode,
    importDecls: [...runtime.importDecls, dynImport],
    usedVue,
    needsPropHelper,
    columnsForExpand: resolved ? resolved.columns : null,
  };
}

/**
 * lc-list 模板：api.* → instId.*；裸配置 prop → instId.prop；再按静态 attrs 硬裁。
 */
function unpackLcListRuntimeTemplate(descriptor, instId, typeWrapper, instWrapper, tagAttrs) {
  const tplContent = descriptor.template ? descriptor.template.content : '';
  if (!tplContent.trim()) return `<div class="${typeWrapper} ${instWrapper}"></div>`;
  const content = tplContent.replace(/\bapi\./g, `${instId}.`);
  const ast = parseTemplate(content, { comments: true });
  const out = [];
  // prefix 带尾部 '.'，topBindings 命中后拼成 instId.name
  const memberPrefix = `${instId}.`;
  for (const child of ast.children) {
    collectTemplateReplacements(child, memberPrefix, LC_LIST_TEMPLATE_BARE_PROPS, null, out);
  }
  let renamed = applyReplacements(content, out).trim();
  renamed = pruneLcListInstanceTemplate(renamed, tagAttrs || {});
  return `<div class="${typeWrapper} ${instWrapper}">\n${renamed}\n</div>`;
}
/**
 * 从 lowcode 目录加载 createLcFormRuntime.js，去掉 import/export，供页面内联。
 * @returns {{ code: string, importDecls: object[], usedVue: Set<string> }}
 */
function loadCreateLcFormRuntimeInline() {
  if (_formRuntimeCache) return _formRuntimeCache;
  const file = path.join(getLowcodeDir(), 'createLcFormRuntime.js');
  if (!fs.existsSync(file)) {
    throw new Error(`createLcFormRuntime.js 不存在: ${file}`);
  }
  const raw = fs.readFileSync(file, 'utf8');
  const ast = babelParser.parse(raw, { sourceType: 'module', plugins: [] });
  const importDecls = [];
  const usedVue = new Set();
  traverse(ast, {
    ImportDeclaration(p) {
      const src = p.node.source && p.node.source.value;
      if (src && /createLcFormRuntime/.test(src)) {
        p.remove();
        return;
      }
      importDecls.push(p.node);
      if (src === 'vue') {
        for (const spec of p.node.specifiers) {
          if (t.isImportSpecifier(spec)) {
            const n = spec.imported.name || spec.imported.value;
            if (n) usedVue.add(n);
          }
        }
      }
      p.remove();
    },
    ExportNamedDeclaration(p) {
      if (p.node.declaration) {
        p.replaceWith(p.node.declaration);
      } else {
        p.remove();
      }
    },
    ExportDefaultDeclaration(p) {
      p.remove();
    },
  });
  let code = generate(ast, { comments: true, retainLines: false }).code;
  code = code.replace(/\bexport\s+function\s+createLcFormRuntime\b/, 'function createLcFormRuntime');
  code = code.replace(/\bexport\s+\{[^}]*createLcFormRuntime[^}]*\}\s*;?/, '');
  code = stripRuntimeNoiseComments(code.trim());
  _formRuntimeCache = { code, importDecls, usedVue };
  return _formRuntimeCache;
}

function formatLcFormStaticAttr(name, value) {
  return JSON.stringify(value);
}

/**
 * 从动态 tableName 表达式提取 activeField 基址，用于 nested subColumns。
 */
function extractActiveFieldBaseFromTableNameExpr(expr) {
  if (!expr) return null;
  const fixed = fixTemplateAutoUnwrapExpr(String(expr));
  const m = fixed.match(/((?:[\w$]+_)activeField\.value)/);
  return m ? m[1] : null;
}

/**
 * lc-form P2：生成 `const instId = createLcFormRuntime({...})`，不再 AST 整份前缀拷贝。
 */
function processLcFormRuntimeInstance(instId, tagAttrs, tableMetadata, passIndex, columnsRegistry) {
  const usedVue = new Set(['unref']);
  let needsPropHelper = false;
  const optsLines = [`instanceId: ${JSON.stringify(instId)}`];
  const propDefaults = {
    tableName: 'null',
    id: 'null',
    mode: "'add'",
    layoutMode: "'standard'",
    extraData: '() => ({})',
  };
  const seen = new Set();

  for (const [name, attr] of Object.entries(tagAttrs || {})) {
    if (!attr) continue;
    seen.add(name);
    if (attr.type === 'static') {
      if (name === 'mode' || name === 'id') {
        needsPropHelper = true;
        usedVue.add('unref');
        optsLines.push(`get ${name}() { return __unpackNormalizeProp(${JSON.stringify(name)}, ${JSON.stringify(attr.value)}) }`);
      } else {
        optsLines.push(`${name}: ${formatLcFormStaticAttr(name, attr.value)}`);
      }
    } else if (attr.type === 'dynamic') {
      const dynamicExpr = name === 'extraData'
        ? resolveLcFormExtraDataExpr(attr.value)
        : fixTemplateAutoUnwrapExpr(attr.value);
      if (isSimpleLiteralExpr(dynamicExpr)) {
        optsLines.push(`${name}: ${dynamicExpr.trim()}`);
      } else {
        needsPropHelper = true;
        usedVue.add('unref');
        optsLines.push(`get ${name}() { return __unpackNormalizeProp(${JSON.stringify(name)}, ${dynamicExpr}) }`);
      }
    }
  }

  for (const name of ['id', 'mode', 'extraData']) {
    if (seen.has(name)) continue;
    const expr = inferLcFormPropExpr(name, propDefaults[name]);
    if (!expr) continue;
    needsPropHelper = true;
    usedVue.add('unref');
    optsLines.push(`get ${name}() { return __unpackNormalizeProp(${JSON.stringify(name)}, ${expr}) }`);
  }

  const resolved = tableMetadata
    ? resolveInstanceColumns('lc-form', tagAttrs, tableMetadata, passIndex == null ? 0 : passIndex)
    : null;
  if (resolved) {
    const ident = registerStaticColumnsIdent(resolved.columns, columnsRegistry, resolved.tableName);
    if (ident) optsLines.push(`staticColumns: ${ident}`);
  } else {
    const tnAttr = tagAttrs && tagAttrs.tableName;
    const tnExpr = tnAttr && tnAttr.type === 'dynamic'
      ? fixTemplateAutoUnwrapExpr(tnAttr.value)
      : null;
    const afBase = extractActiveFieldBaseFromTableNameExpr(tnExpr);
    if (afBase) {
      optsLines.push(`get staticColumns() { return ${afBase}?.subColumns || [] }`);
    }
  }

  optsLines.push('route: useRoute()');
  optsLines.push(`getRootEl: () => document.querySelector(${JSON.stringify('.' + instId + '-wrapper')})`);
  optsLines.push('closePage: () => { window.history.back() }');

  const runtime = loadCreateLcFormRuntimeInline();
  runtime.usedVue.forEach((v) => usedVue.add(v));

  const bodyCode = `const ${instId} = createLcFormRuntime({\n  ${optsLines.join(',\n  ')}\n})`;

  return {
    bodyCode,
    importDecls: [...runtime.importDecls],
    usedVue,
    needsPropHelper,
    columnsForExpand: resolved ? resolved.columns : null,
  };
}

/**
 * lc-form 模板：api.* → instId.*；裸 layoutMode → instId.layoutMode。
 */
function unpackLcFormRuntimeTemplate(descriptor, instId, typeWrapper, instWrapper) {
  const tplContent = descriptor.template ? descriptor.template.content : '';
  if (!tplContent.trim()) return `<div class="${typeWrapper} ${instWrapper}"></div>`;
  const content = tplContent.replace(/\bapi\./g, `${instId}.`);
  const ast = parseTemplate(content, { comments: true });
  const out = [];
  const memberPrefix = `${instId}.`;
  for (const child of ast.children) {
    collectTemplateReplacements(child, memberPrefix, LC_FORM_TEMPLATE_BARE_PROPS, null, out);
  }
  const renamed = applyReplacements(content, out).trim();
  return `<div class="${typeWrapper} ${instWrapper}">\n${renamed}\n</div>`;
}


function kebabToCamel(s) {
  return s.replace(/-([a-z0-9])/g, (_, c) => c.toUpperCase());
}

function normalizeTag(tag) {
  const raw = String(tag || '').trim();
  if (!raw) return '';
  // PascalCase / camelCase → kebab-case，再统一小写（LcRelateFormList → lc-relate-form-list）
  const kebab = raw
    .replace(/([a-z0-9])([A-Z])/g, '$1-$2')
    .replace(/([A-Z])([A-Z][a-z])/g, '$1-$2')
    .toLowerCase();
  return kebab;
}

// ---------- 组件源码缓存（按文件 mtime 失效，避免改 LcList 后不解包仍用旧模板） ----------
const componentCache = {};
function loadComponentSfc(tag) {
  const info = COMPONENT_MAP[tag];
  const file = path.join(getLowcodeDir(), info.file);
  if (!fs.existsSync(file)) {
    throw new Error(
      `组件源文件不存在: ${info.file}（目录: ${getLowcodeDir()}）。`
      + `请设置 LOWCODE_COMPONENTS_DIR 或执行 npm run sync-components 后重新构建镜像。`
    );
  }
  const mtimeMs = fs.statSync(file).mtimeMs;
  const cached = componentCache[tag];
  if (cached && cached.mtimeMs === mtimeMs) {
    return cached.descriptor;
  }
  const src = fs.readFileSync(file, 'utf-8');
  const { descriptor, errors } = parseSfc(src, { filename: info.file });
  if (errors && errors.length) {
    throw new Error(`解析组件 ${info.file} 失败: ${errors.map(e => e.message || e).join('; ')}`);
  }
  componentCache[tag] = { mtimeMs, descriptor };
  return descriptor;
}

/** 清空组件 SFC 缓存（切换目录或强制刷新时调用） */
function clearComponentCache() {
  for (const key of Object.keys(componentCache)) {
    delete componentCache[key];
  }
  clearListRuntimeCache();
  clearFormRuntimeCache();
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
    return `(typeof formMode !== 'undefined' ? formMode : ((typeof route !== 'undefined' && route.query?.mode) || (((typeof recordId !== 'undefined' && unref(recordId)) || (typeof activeId !== 'undefined' && unref(activeId))) ? 'view' : ${fallback})))`;
  }
  if (propName === 'extraData') {
    return resolveLcFormExtraDataExpr('extraData');
  }
  return null;
}

/**
 * 模板表达式迁入 script 后，对父级 computed/ref 的成员访问需显式 .value
 * （模板会自动解包，script 不会）。
 * 例：xxx_activeField.relate → xxx_activeField.value?.relate
 *     extraFormDataForField(xxx_activeField) → extraFormDataForField(xxx_activeField.value)
 *     relateMainTable: xxx_prop_tableName → relateMainTable: xxx_prop_tableName.value
 */
function fixTemplateAutoUnwrapExpr(expr) {
  if (!expr || typeof expr !== 'string') return expr;
  let s = expr;
  // 成员访问：xxx_activeField.foo / xxx_activeField?.foo → xxx_activeField.value?.foo
  s = s.replace(
    /(\b[\w$]+_activeField)(?!\.value)(\??\.)([\w$]+)/g,
    '$1.value?.$3'
  );
  // 未加前缀的短名（拆面板前组件内模板）
  s = s.replace(
    /(^|[^\w$.])activeField(?!\.value)(\??\.)([\w$]+)/g,
    '$1activeField.value?.$3'
  );
  // 整对象作函数参数：须解包后再取 columnName 等
  s = s.replace(
    /(\b(?:[\w$]+_)?extraFormDataForField)\(\s*((?:[\w$]+_)?activeField)\s*\)/g,
    (m, fn, arg) => (arg.endsWith('.value') ? m : `${fn}(${arg}.value)`)
  );
  // 对象字面量/独立引用中的父级 prop、currentMainId：须 .value，否则 axios 会序列化 Ref 内部字段
  // 例：{ relateMainTable: xxx_prop_tableName, relateMainId: xxx_currentMainId }
  s = s.replace(
    /(^|[^.\w$])((?:[\w$]+_)?(?:prop_[\w$]+|currentMainId))\b(?!\s*[\.(])/g,
    '$1$2.value'
  );
  return s;
}

/**
 * lc-form 的 extraData 在宿主模板中常写作 :extra-data="extraData"（defineProps 名），
 * 但 script 中仅有 props.extraData，解包后 computed 直接引用 extraData 会 ReferenceError。
 */
function resolveLcFormExtraDataExpr(dynamicExpr) {
  const expr = fixTemplateAutoUnwrapExpr((dynamicExpr || '').trim());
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

/**
 * 解包后 getList/export：queryParams 空串不得覆盖 defaultQueryParams。
 * 新版 LcList 已含 omitEmptyQueryValues；旧版/残留裸 spread 在此兜底改写。
 */
function fixLcListQueryMerge(code, prefix) {
  const esc = (s) => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const omitFn = `${prefix}omitEmptyQueryValues`;
  const queryRef = `${prefix}queryParams`;
  const defaultRef = `${prefix}prop_defaultQueryParams.value`;
  // 已用 omitEmptyQueryValues / Object.fromEntries 过滤则跳过
  if (code.includes(`${omitFn}(`) || code.includes(`Object.entries(${queryRef})`)) {
    return code;
  }
  const spreadRe = new RegExp(
    `\\.\\.\\.(?:\\(${esc(defaultRef)}\\s*\\|\\|\\s*\\{\\}\\)|${esc(defaultRef)})\\s*,\\s*\\.\\.\\.${esc(queryRef)}\\b`,
    'g'
  );
  if (!spreadRe.test(code)) {
    return code;
  }
  spreadRe.lastIndex = 0;
  let result = code.replace(spreadRe, (match) => match.replace(`...${queryRef}`, `...${omitFn}(${queryRef})`));
  if (!result.includes(`const ${omitFn}`)) {
    const helper = `const ${omitFn} = (params) => {\n`
      + `  const result = {};\n`
      + `  if (!params) return result;\n`
      + `  Object.keys(params).forEach(key => {\n`
      + `    const val = params[key];\n`
      + `    if (val !== '' && val !== null && val !== undefined) result[key] = val;\n`
      + `  });\n`
      + `  return result;\n`
      + `};\n`;
    const getListRe = new RegExp(`const ${esc(prefix)}getList\\s*=`);
    if (getListRe.test(result)) {
      result = result.replace(getListRe, `${helper}const ${prefix}getList =`);
    } else {
      result = helper + result;
    }
  }
  return result;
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
        : fixTemplateAutoUnwrapExpr(attr.value);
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
    bodyCode = fixLcListQueryMerge(bodyCode, prefix);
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

/**
 * lc-list 解包同样多包一层 typeWrapper。宿主页常写 height:calc(100vh-N)+overflow:hidden
 * 并把高度传到 .lc-list-container / .lc-list-main；多出的 wrapper 打断高度链后，
 * 分页等底部内容会被页面 overflow:hidden 裁切。此处补齐透传，并让表格区内部滚动。
 * compact（嵌套窄容器）保持内容撑开，不强制 height:100%。
 */
function appendLcListEmbedLayoutFix(css, typeWrapper) {
  const fix = `
/* 解包外层 wrapper 透传宿主固定高度，避免分页被裁切 */
.${typeWrapper} {
  width: 100%;
  min-height: 0;
  box-sizing: border-box;
}
.${typeWrapper}:has(> .lc-list-container.layout-standard) {
  height: 100%;
  display: flex;
  flex-direction: column;
}
.${typeWrapper}:has(> .lc-list-container.layout-standard) > .lc-list-container {
  flex: 1;
  min-height: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
}
.${typeWrapper} > .lc-list-container.layout-standard > .lc-list-layout {
  flex: 1;
  min-height: 0;
  height: 100%;
}
.${typeWrapper} .layout-standard > .lc-list-layout > .lc-list-main {
  display: flex;
  flex-direction: column;
  min-height: 0;
  height: 100%;
  overflow: hidden;
}
.${typeWrapper} .layout-standard .data-view-wrapper {
  flex: 1;
  min-height: 0;
  overflow: auto;
}`;
  return (css || '').trim() + '\n' + fix;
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
    // 解包页禁止 import createLcListRuntime / createLcFormRuntime（函数体已内联）
    if (source && /createLcListRuntime|createLcFormRuntime/.test(source)) return;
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

/** lc-relate-form-list：默认左右分栏；嵌套实例运行时/解包后均切顶部导航 */
function resolveRelateFormListDisplayMode() {
  return 'split';
}

/** 单一布局无需按 displayMode 裁剪；将 empty-wrapper 的 v-else-if 改为独立 v-if，避免解包后条件链断裂 */
function pruneRelateFormListTemplate(content, mode) {
  if (!mode || !content) return content;
  return content.replace(
    /v-else-if="!loading\s*&&\s*fieldConfigs\.length\s*===\s*0"/g,
    'v-if="!loading && fieldConfigs.length === 0"'
  );
}

/**
 * tabs 共享内容区 → 按关联字段拆成独立 form/list 面板（便于写死子表列并静态展开）。
 * 标识符仍用组件内短名，交给后续 unpackComponentTemplate 统一加前缀。
 */
function materializeRelateTabsPanels(content, relateFields) {
  if (!relateFields || !relateFields.length || !content) return content;
  // 兼容 :key="activeTab" 是否存在（组件模板会变）
  const startRe = /<div v-if="activeField"(?:\s+:key="activeTab")?\s+class="tab-content-pane shared-relate-content">/;
  const startMatch = content.match(startRe);
  if (!startMatch) return content;
  const start = startMatch.index;
  const openTagEnd = content.indexOf('>', start);
  if (openTagEnd < 0) return content;
  let depth = 1;
  let i = openTagEnd + 1;
  while (i < content.length && depth > 0) {
    const nextOpen = content.indexOf('<div', i);
    const nextClose = content.indexOf('</div>', i);
    if (nextClose < 0) return content;
    if (nextOpen >= 0 && nextOpen < nextClose) {
      depth += 1;
      i = nextOpen + 4;
    } else {
      depth -= 1;
      i = nextClose + 6;
    }
  }
  const end = i;
  const panels = relateFields.map((rf) => {
    const col = String(rf.columnName || '').trim();
    const relate = String(rf.relate || '').trim();
    if (!col || !relate) return '';
    const selectLimit = rf.selectLimit == null ? 'null' : String(Number(rf.selectLimit));
    const fieldLit = `{ columnName: '${escapeJsStr(col)}', selectLimit: ${selectLimit}, relate: '${escapeJsStr(relate)}' }`;
    return `        <div v-if="activeTab === '${escapeJsStr(col)}'" class="tab-content-pane shared-relate-content">
          <template v-if="isOneToOne(${fieldLit})">
            <div class="relate-single-form-wrapper animate-fade-in">
              <lc-form
                :key="'form_${escapeJsStr(col)}_' + (getRelateIds('${escapeJsStr(col)}')[0] ?? 'new')"
                table-name="${escapeJsStr(relate)}"
                :id="getRelateIds('${escapeJsStr(col)}').length > 0 ? getRelateIds('${escapeJsStr(col)}')[0] : null"
                :mode="getRelateIds('${escapeJsStr(col)}').length > 0 ? 'view' : 'add'"
                layout-mode="compact"
                :extra-data="extraFormDataForField(${fieldLit})"
              />
            </div>
          </template>
          <div v-else class="relate-list-wrapper animate-fade-in">
            <lc-list
              :key="'list_${escapeJsStr(col)}'"
              table-name="${escapeJsStr(relate)}"
              :default-query-params="{
                relateMainTable: tableName,
                relateMainId: currentMainId,
                relateFieldName: '${escapeJsStr(col)}'
              }"
              :show-search="true"
              :show-toolbar="showListToolbar"
              :show-operations="showListOperations"
              :toolbar-buttons="listToolbarButtons"
              :row-buttons="listRowButtons"
              :extra-form-data="extraFormDataForField(${fieldLit})"
              layout-mode="compact"
              :view-type="viewType"
              :show-pagination="true"
            />
          </div>
        </div>`;
  }).filter(Boolean).join('\n');
  if (!panels) return content;
  return content.slice(0, start) + panels + content.slice(end);
}

/**
 * 按当前 relate 实例的 tableName 过滤 relateFields，避免嵌套实例误用整页全局关联字段拆面板。
 * 静态表名可精确过滤；动态表名时退回全量（与历史行为一致）。
 */
function resolveRelateFieldsForInstance(tagAttrs, tableMetadata) {
  const all = Array.isArray(tableMetadata && tableMetadata.relateFields)
    ? tableMetadata.relateFields
    : [];
  if (!all.length) return [];
  const staticTn = tagAttrs && tagAttrs.tableName && tagAttrs.tableName.type === 'static'
    ? String(tagAttrs.tableName.value || '').trim()
    : '';
  // 动态 tableName（如 activeField.relate / 父 form.tableName）无法静态归属，跳过拆面板
  if (!staticTn) return [];

  const columnsMap = (tableMetadata && tableMetadata.columns) || {};
  const cols = Array.isArray(columnsMap[staticTn]) ? columnsMap[staticTn] : [];
  const colNames = new Set(
    cols.filter((c) => isRelateFormCol(c)).map((c) => String(c.columnName || '').trim()).filter(Boolean)
  );
  if (colNames.size > 0) {
    const filtered = all.filter((rf) => colNames.has(String(rf.columnName || '').trim()));
    if (filtered.length) return filtered;
    // 元数据 columns 有关联列但 relateFields 未覆盖时，直接从列推导
    return cols.filter((c) => isRelateFormCol(c) && c.relate).map((c) => ({
      columnName: c.columnName,
      relate: c.relate,
      selectLimit: c.selectLimit,
      columnComment: c.columnComment
    }));
  }
  // 无列信息时：若 mainTableName 匹配则用全量；否则保守不拆（避免嵌套错面板）
  const mainTn = tableMetadata && tableMetadata.mainTableName
    ? String(tableMetadata.mainTableName).trim()
    : '';
  if (mainTn && staticTn === mainTn) return all;
  return [];
}

function escapeJsStr(s) {
  return String(s).replace(/\\/g, '\\\\').replace(/'/g, "\\'");
}

function escapeHtmlAttr(s) {
  return String(s)
    .replace(/&/g, '&amp;')
    .replace(/"/g, '&quot;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
}

function sortColumns(columns) {
  return [...(columns || [])].sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
}

function isRelateFullRowCol(col) {
  const t = (col && col.componentType) || '';
  if (['input-relate', 'related', 'relate-user', 'relate-dept'].includes(t)) return true;
  return !!(col && col.relate && String(col.relate).trim());
}

/** 查看页迁入 lc-relate-form-list 的字段（不含无关联表的 dept/user 选择器） */
function isRelateFormCol(col) {
  const t = (col && col.componentType) || '';
  if (t === 'input-relate' || t === 'related') return true;
  return !!(col && col.relate && String(col.relate).trim());
}

function isFormFullRow(col) {
  // 相关字段（RelatedField）一律整行，不受历史 span=12 影响
  if (isRelateFullRowCol(col)) return true;
  const t = col.componentType || '';
  if (col.span != null && col.span !== '') {
    const n = Number(col.span);
    if (!Number.isNaN(n) && n > 0) return n >= 24;
  }
  return ['textarea', 'editor', 'code-editor', 'transfer', 'map', 'remark',
    'upload', 'image-upload', 'audio', 'video', 'upload-image', 'image', 'upload-file', 'file'].includes(t);
}

/** 解析表单列宽：相关字段 / 整行组件类型固定 24；其余优先元数据 span，默认 12 */
function resolveFormSpan(col) {
  if (isRelateFullRowCol(col)) return 24;
  const t = col.componentType || '';
  if (['textarea', 'editor', 'code-editor', 'transfer', 'map', 'remark',
    'upload', 'image-upload', 'audio', 'video', 'upload-image', 'image', 'upload-file', 'file'].includes(t)) {
    return 24;
  }
  if (col.span != null && col.span !== '') {
    const n = Number(col.span);
    if (!Number.isNaN(n) && n > 0) return Math.min(24, Math.max(1, n));
  }
  return 12;
}

/**
 * 表单字段可见性表达式（对齐 LcForm.activeColumns）。
 * @returns {null|false|string}
 *   - null：各常见 mode 下恒真，调用方应省略 v-if
 *   - false：add/copy/edit/detail 下均不可见，调用方可跳过该字段
 *   - string：需要挂到 v-if 的表达式（未知 mode 仍回落为可见，与组件一致）
 */
/** form 绑定：兼容旧扁平前缀 lc_lcform_1_ 与新对象根 lc_lcform_1 */
function formMember(prefixOrRoot, name) {
  const s = String(prefixOrRoot || '');
  // 扁平前缀 lc_lcform_1_xxx；对象根 lc_lcform_1.xxx
  if (s.endsWith('_')) return `${s}${name}`;
  return `${s}.${name}`;
}

function formModeVisibleExpr(prefix, col) {
  const isInsert = col.isInsert === 1;
  const isDetail = col.isDetail === 1;
  if (isInsert && isDetail) return null;
  if (!isInsert && !isDetail) return false;
  const m = formMember(prefix, 'innerMode');
  if (isInsert) {
    // 非 edit 族 → 可见（含 add/copy 与未知 mode）
    return `!(${m} === 'edit' || ${m} === 'update' || ${m} === 'detail' || ${m} === 'view' || ${m} === 'audit')`;
  }
  // 非 add 族 → 可见（含 edit 族与未知 mode）
  return `!(${m} === 'add' || ${m} === 'copy')`;
}

/** 生成 ` v-if="..."`；expr 为空时返回空串 */
function vIfAttr(expr) {
  return expr ? ` v-if="${expr}"` : '';
}

/** 恒真 mode 可见性三元式（捕获同一 prefix） */
const ALWAYS_TRUE_MODE_VIS_SRC =
  String.raw`\(\((lc_[a-z]+_\d+)(?:_|\.)innerMode === 'add' \|\| \1(?:_|\.)innerMode === 'copy'\) \? true : \(\1(?:_|\.)innerMode === 'edit' \|\| \1(?:_|\.)innerMode === 'update' \|\| \1(?:_|\.)innerMode === 'detail' \|\| \1(?:_|\.)innerMode === 'view' \|\| \1(?:_|\.)innerMode === 'audit'\) \? true : true\)`;

/**
 * 收尾瘦身：去掉历史解包产物中「恒真」的 mode 可见性 v-if
 *（isInsert=isDetail=1 时展开的冗长三元式）。
 */
function stripAlwaysTrueFormModeVIf(vueSource) {
  if (!vueSource) return vueSource;
  return vueSource.replace(/\s*v-if="([^"]*)"/g, (full, expr) => {
    let e = expr.replace(new RegExp(ALWAYS_TRUE_MODE_VIS_SRC, 'g'), 'true');
    e = e.replace(/\(\s*true\s*\)/g, 'true');
    // (gate) && true  /  true && (gate)
    e = e.replace(/^\((.+)\)\s*&&\s*true$/s, '($1)');
    e = e.replace(/^true\s*&&\s*\((.+)\)$/s, '($1)');
    e = e.trim();
    if (!e || e === 'true') return '';
    return ` v-if="${e}"`;
  });
}

function isOptionsComponentType(componentType) {
  return ['select', 'options', 'radio', 'checkbox-group', 'cascader', 'tree-select', 'transfer', 'relate-dept', 'dept'].includes(componentType || '');
}

/** 生成单个表单字段的控件（读写两支），字段名/文案已字面量写死 */
function renderFormFieldControl(prefix, col) {
  const name = col.columnName;
  const comment = escapeHtmlAttr(col.columnComment || name);
  const formBind = `${formMember(prefix, 'form')}.${name}`;
  const opts = `${formMember(prefix, 'fieldOptions')}.${name}`;
  const ct = col.componentType || 'input-text';
  const relateType = col.relateType || 'select';
  const showType = relateType === 'select' ? 'title' : 'table';
  const flat = String(prefix || '').endsWith('_');
  const tableNameExpr = flat
    ? `${prefix}prop_tableName`
    : formMember(prefix, 'tableName');

  const readOnly = (() => {
    if (ct === 'editor') return `<div v-html="${formBind}" class="editor-content-view"></div>`;
    if (ct === 'code-editor') return `<MonacoEditor v-model="${formBind}" language="javascript" height="150px" :read-only="true" />`;
    if (['upload-image', 'image', 'image-upload'].includes(ct)) return `<image-upload v-model="${formBind}" :disabled="true" />`;
    if (ct === 'audio') return `<audio-upload v-model="${formBind}" :disabled="true" />`;
    if (ct === 'video') return `<video-upload v-model="${formBind}" :disabled="true" />`;
    if (['upload-file', 'file', 'upload'].includes(ct)) return `<file-upload v-model="${formBind}" :disabled="true" />`;
    if (ct === 'related' || col.relate || ct === 'input-relate' || ct === 'relate-user') {
      return `<RelatedField v-model="${formBind}" :table-name="${tableNameExpr}" column-name="${escapeHtmlAttr(name)}" dialog-type="${escapeHtmlAttr(relateType)}" show-type="${showType}" :disabled="true" />`;
    }
    if (ct === 'checkbox') return `<el-checkbox v-model="${formBind}" label="${comment}" :disabled="true" />`;
    if (ct === 'switch') return `<el-switch v-model="${formBind}" :disabled="true" />`;
    if (ct === 'rate') return `<el-rate v-model="${formBind}" :disabled="true" />`;
    if (ct === 'slider') return `<el-slider v-model="${formBind}" :disabled="true" />`;
    if (ct === 'color-picker') return `<el-color-picker v-model="${formBind}" :disabled="true" />`;
    if (ct === 'transfer') return `<div>{{ ${formMember(prefix, 'getLabel')}(${opts}, ${formBind}) }}</div>`;
    if (isOptionsComponentType(ct)) return `<span>{{ ${formMember(prefix, 'getLabel')}(${opts}, ${formBind}) }}</span>`;
    return `<span class="text-detail">{{ ${formBind} }}</span>`;
  })();

  const editable = (() => {
    if (ct === 'textarea') return `<el-input type="textarea" :rows="3" v-model="${formBind}" placeholder="请输入${comment}" />`;
    if (ct === 'input-number') return `<el-input-number v-model="${formBind}" placeholder="请输入${comment}" style="width: 100%" />`;
    if (ct === 'select' || ct === 'options') {
      return `<el-select v-model="${formBind}" placeholder="请选择${comment}" style="width: 100%" clearable><el-option v-for="opt in ${opts} || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select>`;
    }
    if (ct === 'cascader') {
      return `<el-cascader v-model="${formBind}" :options="${opts} || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择${comment}" style="width: 100%" clearable />`;
    }
    if (ct === 'tree-select') {
      return `<el-tree-select v-model="${formBind}" :data="${opts} || []" :props="{ label: 'label', value: 'id', children: 'children' }" placeholder="请选择${comment}" style="width: 100%" clearable />`;
    }
    if (ct === 'radio') {
      return `<el-radio-group v-model="${formBind}"><el-radio v-for="opt in ${opts} || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio></el-radio-group>`;
    }
    if (ct === 'checkbox') return `<el-checkbox v-model="${formBind}" label="${comment}" />`;
    if (ct === 'checkbox-group') {
      return `<el-checkbox-group v-model="${formBind}"><el-checkbox v-for="opt in ${opts} || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-checkbox></el-checkbox-group>`;
    }
    if (ct === 'switch') return `<el-switch v-model="${formBind}" />`;
    if (ct === 'date' || ct === 'date-picker') return `<el-date-picker v-model="${formBind}" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />`;
    if (ct === 'datetime' || ct === 'datetime-picker') return `<el-date-picker v-model="${formBind}" type="datetime" format="YYYY-MM-DD HH:mm:ss" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择日期时间" style="width: 100%" />`;
    if (ct === 'time-picker') return `<el-time-picker v-model="${formBind}" placeholder="选择时间" style="width: 100%" value-format="HH:mm:ss" />`;
    if (ct === 'time-select') return `<el-time-select v-model="${formBind}" placeholder="选择时间" style="width: 100%" />`;
    if (ct === 'rate') return `<el-rate v-model="${formBind}" />`;
    if (ct === 'slider') return `<el-slider v-model="${formBind}" />`;
    if (ct === 'color-picker') return `<el-color-picker v-model="${formBind}" />`;
    if (ct === 'transfer') return `<el-transfer v-model="${formBind}" :data="${opts} || []" :props="{ label: 'label', key: 'id' }" />`;
    if (ct === 'editor') return `<Editor v-model="${formBind}" :min-height="300" />`;
    if (ct === 'code-editor') return `<MonacoEditor v-model="${formBind}" language="javascript" height="500px" />`;
    if (ct === 'related' || col.relate || ct === 'input-relate' || ct === 'relate-user') {
      return `<RelatedField v-model="${formBind}" :table-name="${tableNameExpr}" column-name="${escapeHtmlAttr(name)}" dialog-type="${escapeHtmlAttr(relateType)}" show-type="${showType}" placeholder="请选择${comment}" />`;
    }
    if (['upload-image', 'image', 'image-upload'].includes(ct)) return `<image-upload v-model="${formBind}" :action="${formMember(prefix, 'getUploadAction')}()" />`;
    if (ct === 'audio') return `<audio-upload v-model="${formBind}" :action="${formMember(prefix, 'getUploadAction')}()" />`;
    if (ct === 'video') return `<video-upload v-model="${formBind}" :action="${formMember(prefix, 'getUploadAction')}()" />`;
    if (['upload-file', 'file', 'upload'].includes(ct)) return `<file-upload v-model="${formBind}" :action="${formMember(prefix, 'getUploadAction')}()" />`;
    if (ct === 'city-select') return `<city-select v-model="${formBind}" placeholder="请选择${comment}" />`;
    if (ct === 'relate-dept' || ct === 'dept') {
      return `<el-cascader v-model="${formBind}" :options="${opts} || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择${comment}" style="width: 100%" clearable />`;
    }
    if (ct === 'map') {
      const mode = (col && col.options === 'path') ? 'path' : 'picker';
      return `<map-select v-model="${formBind}" mode="${mode}" placeholder="请选择${comment}" />`;
    }
    return `<el-input v-model="${formBind}" placeholder="请输入${comment}" />`;
  })();

  return `<template v-if="${formMember(prefix, 'isReadOnly')}">${readOnly}</template><template v-else>${editable}</template>`;
}

/**
 * 将 lc-form 中指定列集合的 v-for 展开为独立表单项（字面量 label/prop）。
 * @param {string} columnsProp 如 'activeColumns' / 'baseInfoColumns'
 */
function expandFormColumnsVFor(html, prefix, columnsProp, columns) {
  if (!html) return html;
  const root = String(prefix || '').replace(/_$/, '');
  const escRoot = root.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const propEsc = String(columnsProp || '').replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const vforRe = new RegExp(
    `<el-col\\s[^>]*v-for="col in ${escRoot}(?:_|\\.)${propEsc}"[^>]*>[\\s\\S]*?<\\/el-col>`,
    'm'
  );
  if (!vforRe.test(html)) return html;
  const list = Array.isArray(columns) ? columns : [];
  const sorted = sortColumns(list);
  const parts = sorted.map((col) => {
    if (!col || !col.columnName) return '';
    const visible = formModeVisibleExpr(prefix, col);
    if (visible === false) return '';
    const span = resolveFormSpan(col);
    const label = escapeHtmlAttr(col.columnComment || col.columnName);
    return `<el-col :span="${span}"${vIfAttr(visible)}>
          <el-form-item label="${label}" prop="${escapeHtmlAttr(col.columnName)}">
            ${renderFormFieldControl(prefix, col)}
          </el-form-item>
        </el-col>`;
  }).filter(Boolean).join('\n        ');
  return html.replace(vforRe, parts);
}

/**
 * 将 lc-form 中 activeColumns / baseInfoColumns 的 v-for 展开为独立表单项。
 * baseInfoColumns 会过滤掉关联表字段（查看页基础信息 Tab）。
 */
function expandStaticFormFields(html, prefix, columns) {
  if (!html || !columns || !columns.length) return html;
  let out = expandFormColumnsVFor(html, prefix, 'activeColumns', columns);
  const baseCols = columns.filter((c) => c && !isRelateFormCol(c));
  out = expandFormColumnsVFor(out, prefix, 'baseInfoColumns', baseCols);
  return out;
}

/** list 绑定：兼容旧扁平前缀 lc_lclist_1_ 与新对象根 lc_lclist_1 */
function listMember(prefixOrRoot, name) {
  const root = String(prefixOrRoot || '').replace(/_$/, '');
  return `${root}.${name}`;
}

function renderListQueryControl(prefix, col) {
  const name = col.columnName;
  const comment = escapeHtmlAttr(col.columnComment || name);
  const bind = `${listMember(prefix, 'queryParams')}.${name}`;
  const opts = `${listMember(prefix, 'fieldOptions')}.${name}`;
  const ct = col.componentType || '';
  if (ct === 'cascader') {
    return `<el-cascader v-model="${bind}" :options="${opts} || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择${comment}" clearable style="width: 200px" />`;
  }
  if (isOptionsComponentType(ct) || (col.options && ct !== 'date' && ct !== 'datetime')) {
    return `<el-select v-model="${bind}" placeholder="请选择${comment}" clearable style="width: 200px"><el-option v-for="opt in ${opts} || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" /></el-select>`;
  }
  if (ct === 'date' || ct === 'date-picker') {
    return `<el-date-picker v-model="${bind}" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 200px" />`;
  }
  if (ct === 'datetime' || ct === 'datetime-picker') {
    return `<el-date-picker v-model="${bind}" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择日期时间" style="width: 200px" />`;
  }
  if (ct === 'time-picker') {
    return `<el-time-picker v-model="${bind}" value-format="HH:mm:ss" placeholder="选择时间" style="width: 200px" />`;
  }
  if (ct === 'time-select') {
    return `<el-time-select v-model="${bind}" placeholder="选择时间" style="width: 200px" />`;
  }
  return `<el-input v-model="${bind}" placeholder="请输入${comment}" clearable style="width: 200px" @keyup.enter="${listMember(prefix, 'handleQuery')}" />`;
}

function renderListTableColumn(prefix, col, isFirst) {
  const name = col.columnName;
  const comment = escapeHtmlAttr(col.columnComment || name);
  const opts = `${listMember(prefix, 'fieldOptions')}.${name}`;
  const getLabel = listMember(prefix, 'getLabel');
  const handleView = listMember(prefix, 'handleView');
  const getImg = listMember(prefix, 'getImgPreviewUrl');
  const ct = col.componentType || '';
  let cell;
  if (isFirst) {
    if (isOptionsComponentType(ct) || col.options) {
      cell = `<el-button link type="primary" @click.stop="${handleView}(scope.row)" style="padding: 0; height: auto;"><span>{{ ${getLabel}(${opts}, scope.row.${name}) }}</span></el-button>`;
    } else {
      cell = `<el-button link type="primary" @click.stop="${handleView}(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.${name} !== undefined && scope.row.${name} !== null ? scope.row.${name} : '-' }}</span></el-button>`;
    }
  } else if (name === 'audit_status') {
    cell = `<el-tag v-if="scope.row.audit_status == '0' || !scope.row.audit_status" type="info">待提交</el-tag>
                    <el-tag v-else-if="scope.row.audit_status == '1'" type="warning">审核中</el-tag>
                    <el-tag v-else-if="scope.row.audit_status == '2'" type="success">已通过</el-tag>
                    <el-tag v-else-if="scope.row.audit_status == '3'" type="danger">已驳回</el-tag>
                    <span v-else>{{ scope.row.audit_status }}</span>`;
  } else if (ct === 'image-upload') {
    cell = `<el-image v-if="scope.row.${name}" style="width: 40px; height: 40px; border-radius: 4px;" :src="${getImg}(scope.row.${name})" :preview-src-list="[${getImg}(scope.row.${name})]" preview-teleported /><span v-else>-</span>`;
  } else if (['upload', 'file', 'upload-file'].includes(ct)) {
    cell = `<file-upload :modelValue="scope.row.${name}" :disabled="true" />`;
  } else if (isOptionsComponentType(ct) || col.options) {
    cell = `<span>{{ ${getLabel}(${opts}, scope.row.${name}) }}</span>`;
  } else {
    cell = `<span>{{ scope.row.${name} !== undefined && scope.row.${name} !== null ? scope.row.${name} : '-' }}</span>`;
  }
  return `<el-table-column label="${comment}" prop="${escapeHtmlAttr(name)}" align="center" :show-overflow-tooltip="true" :min-width="120">
              <template #default="scope">
                <slot name="${escapeHtmlAttr(name)}" :row="scope.row">
                  ${cell}
                </slot>
              </template>
            </el-table-column>`;
}

function renderListCardField(prefix, col) {
  const name = col.columnName;
  const comment = escapeHtmlAttr(col.columnComment || name);
  const opts = `${listMember(prefix, 'fieldOptions')}.${name}`;
  const getLabel = listMember(prefix, 'getLabel');
  const ct = col.componentType || '';
  let val;
  if (isOptionsComponentType(ct) || col.options) {
    val = `{{ ${getLabel}(${opts}, row.${name}) }}`;
  } else {
    val = `{{ row.${name} !== undefined && row.${name} !== null ? row.${name} : '-' }}`;
  }
  return `<div class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">${comment}: </span>
                      <span>${val}</span>
                    </div>`;
}

/**
 * 将 lc-list 查询区 / 表格列 / 卡片字段的 v-for 展开为静态项。
 * prefix 可为旧扁平 `lc_lclist_1_` 或新根 `lc_lclist_1`。
 */
function expandStaticListFields(html, prefix, columns) {
  if (!html || !columns || !columns.length) return html;
  const root = String(prefix || '').replace(/_$/, '');
  const escRoot = root.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  // 兼容扁平 lc_lclist_1_xxx 与对象 lc_lclist_1.xxx
  const colRef = (name) => `(?:${escRoot}_${name}|${escRoot}\\.${name})`;
  const sorted = sortColumns(columns);
  const queryCols = sorted.filter((c) => c && c.isQuery === 1);
  const listCols = sorted.filter((c) => c && c.isList === 1);

  // 查询区
  const queryRe = new RegExp(
    `<el-form-item\\s[^>]*v-for="col in ${colRef('queryColumns')}[^"]*"[^>]*>[\\s\\S]*?<\\/el-form-item>`,
    'm'
  );
  if (queryRe.test(html) && queryCols.length) {
    const items = queryCols.map((col) => {
      const label = escapeHtmlAttr(col.columnComment || col.columnName);
      return `<el-form-item label="${label}" prop="${escapeHtmlAttr(col.columnName)}" v-if="'${escapeJsStr(col.columnName)}' !== ${listMember(root, 'treeRelationField')}">
            ${renderListQueryControl(root, col)}
          </el-form-item>`;
    }).join('\n          ');
    html = html.replace(queryRe, items);
    html = relaxStaticQueryFormVisibility(html, root);
  }

  // 表格动态列
  const tableColRe = new RegExp(
    `<el-table-column\\s[^>]*v-for="col in \\(${colRef('layoutMode')} === 'compact' \\? ${colRef('listColumns')}\\.slice\\(0, 2\\) : ${colRef('listColumns')}\\)"[^>]*>[\\s\\S]*?<\\/el-table-column>`,
    'm'
  );
  if (tableColRe.test(html) && listCols.length) {
    const colsHtml = listCols.map((col, i) => renderListTableColumn(root, col, i === 0)).join('\n            ');
    html = html.replace(tableColRe, colsHtml);
  } else {
    const tableColRe2 = new RegExp(
      `<el-table-column\\s[^>]*v-for="col in [^"]*${colRef('listColumns')}[^"]*"[^>]*>[\\s\\S]*?<\\/el-table-column>`,
      'm'
    );
    if (tableColRe2.test(html) && listCols.length) {
      const colsHtml = listCols.map((col, i) => renderListTableColumn(root, col, i === 0)).join('\n            ');
      html = html.replace(tableColRe2, colsHtml);
    }
  }

  // 卡片字段
  const cardRe = new RegExp(
    `<div\\s[^>]*v-for="col in ${colRef('listColumns')}\\.slice\\(1, 5\\)"[^>]*>[\\s\\S]*?<\\/div>`,
    'm'
  );
  if (cardRe.test(html) && listCols.length > 1) {
    const cardFields = listCols.slice(1).map((col) => renderListCardField(root, col)).join('\n                    ');
    html = html.replace(cardRe, cardFields);
  }

  return html;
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

/**
 * 宿主 lc-* 上的条件指令需迁到解包后的根 wrapper，否则后续兄弟上的 v-else
 * 会变成「没有相邻的 v-if」。
 */
function extractHostConditionDirectives(node) {
  const dirs = [];
  for (const prop of node.props || []) {
    if (prop.type !== NT.DIRECTIVE) continue;
    if (prop.name === 'else') {
      dirs.push('v-else');
      continue;
    }
    if (prop.name === 'if' || prop.name === 'else-if' || prop.name === 'show') {
      if (prop.exp && prop.exp.content) {
        dirs.push(`v-${prop.name}="${prop.exp.content}"`);
      }
    }
  }
  return dirs;
}

function buildUnpackRefName(info, idx) {
  return `lc_${info.comp}_${idx}`;
}

/**
 * 解包后的 template 区块标记。注释必须写在根 wrapper 内部，
 * 不可包在外侧——否则会把相邻兄弟上的 v-else/v-else-if 与 v-if 隔开，
 * 触发 Vue「v-else has no adjacent v-if」编译错误。
 */
function wrapUnpackTemplateBlock(html, hitTag, idx, wrapperRef) {
  const openMatch = html.match(/^(\s*<([a-zA-Z][\w-]*)\b[^>]*>)/);
  if (!openMatch) {
    return `<!-- 解包自 ${hitTag} 实例 ${idx} -->\n<!-- LC_BLOCK: ${wrapperRef} -->\n${html}\n<!-- /LC_BLOCK -->`;
  }
  const openTag = openMatch[1];
  const tagName = openMatch[2];
  const rest = html.slice(openMatch[0].length);
  const closeRe = new RegExp(`</${tagName}>\\s*$`);
  const closeMatch = rest.match(closeRe);
  if (!closeMatch) {
    return `${openTag}\n<!-- 解包自 ${hitTag} 实例 ${idx} -->\n<!-- LC_BLOCK: ${wrapperRef} -->\n${rest}\n<!-- /LC_BLOCK -->`;
  }
  const inner = rest.slice(0, rest.length - closeMatch[0].length);
  return `${openTag}\n<!-- 解包自 ${hitTag} 实例 ${idx} -->\n<!-- LC_BLOCK: ${wrapperRef} -->\n${inner}\n<!-- /LC_BLOCK -->\n</${tagName}>`;
}

/**
 * 把宿主条件指令插到解包根 div 的开标签上。
 */
function applyHostConditionDirectives(html, conditionDirs) {
  if (!conditionDirs || !conditionDirs.length) return html;
  const dirStr = conditionDirs.join(' ');
  return html.replace(/^(\s*<div\b)/, `$1 ${dirStr}`);
}

/**
 * 解析当前 lc-form / lc-list 实例应写死的列：
 * 1) 标签静态 table-name 且 columns 有该表（relate 拆面板后的子表）
 * 2) pass 0 回退 mainTableName（顶层宿主主表）
 */
/**
 * 解析实例可用的静态列定义。
 * @returns {{ columns: Array, tableName: string }|null}
 */
function resolveInstanceColumns(tag, tagAttrs, tableMetadata, passIndex) {
  if (!tableMetadata || (tag !== 'lc-form' && tag !== 'lc-list')) return null;
  if (tag === 'lc-list') {
    const hasServiceCode = tagAttrs.serviceCode && tagAttrs.serviceCode.type === 'static' && tagAttrs.serviceCode.value;
    if (hasServiceCode) return null;
  }
  const columnsMap = tableMetadata.columns || {};
  const staticTn = tagAttrs.tableName && tagAttrs.tableName.type === 'static'
    ? String(tagAttrs.tableName.value || '').trim()
    : '';
  if (staticTn && columnsMap[staticTn] && columnsMap[staticTn].length) {
    return { columns: columnsMap[staticTn], tableName: staticTn };
  }
  if (passIndex === 0) {
    const mainTableName = tableMetadata.mainTableName;
    if (mainTableName && columnsMap[mainTableName] && columnsMap[mainTableName].length) {
      return { columns: columnsMap[mainTableName], tableName: mainTableName };
    }
  }
  return null;
}

/**
 * 解包后把静态列定义写死进源码（替换 getBusinessColumns）。
 * 有可用列时返回改写后的 body；否则返回 null，由调用方改走 injectNestedRelateColumns。
 */
function injectInstanceMetadata(bodyCode, tag, prefix, tagAttrs, tableMetadata, passIndex, columnsRegistry) {
  if (!tableMetadata || !bodyCode) return null;
  const resolved = resolveInstanceColumns(tag, tagAttrs, tableMetadata, passIndex == null ? 0 : passIndex);
  if (!resolved) return null;
  if (tag === 'lc-form' || tag === 'lc-list') {
    return injectStaticColumns(bodyCode, prefix, resolved.columns, columnsRegistry, resolved.tableName);
  }
  return null;
}

function createColumnsRegistry() {
  return {
    /** @type {Map<string, { ident: string, json: string }>} */
    byKey: new Map(),
    /** @type {string[]} */
    decls: [],
  };
}

function columnsContentHash(json) {
  let h = 2166136261;
  for (let i = 0; i < json.length; i++) {
    h ^= json.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return (h >>> 0).toString(16);
}

function columnsShareIdent(tableName, json) {
  if (tableName) {
    const safe = String(tableName).replace(/[^a-zA-Z0-9_$]/g, '_');
    return `__unpackColumns_${safe}`;
  }
  return `__unpackColumns_h${columnsContentHash(json)}`;
}

/**
 * 将 `await <prefix>metadataStore.getBusinessColumns(...)` 替换为共享列常量引用。
 * 同一 tableName / 相同 JSON 只声明一次，form+list 成对解包时可省一半列元数据体积。
 */
function injectStaticColumns(bodyCode, prefix, columns, columnsRegistry, tableName) {
  if (!columns || !columns.length) return bodyCode;
  const json = JSON.stringify(columns);
  const registry = columnsRegistry || createColumnsRegistry();
  const key = tableName ? `t:${tableName}` : `h:${columnsContentHash(json)}`;
  let entry = registry.byKey.get(key);
  if (!entry) {
    let ident = columnsShareIdent(tableName, json);
    // 极端情况：不同表规范化后同名，追加短 hash
    if ([...registry.byKey.values()].some((e) => e.ident === ident)) {
      ident = `${ident}_${columnsContentHash(json).slice(0, 6)}`;
    }
    entry = { ident, json };
    registry.byKey.set(key, entry);
    registry.decls.push(`const ${ident} = ${json};`);
  }
  const esc = prefix.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const re = new RegExp(`await\\s+${esc}metadataStore\\.getBusinessColumns\\([^)]*\\)`, 'g');
  return bodyCode.replace(re, entry.ident);
}

/**
 * 历史解包产物：按列数组内容去重，折叠为 __unpackColumns_* 共享常量。
 */
function retrofitSharedColumns(vueSource) {
  if (!vueSource || !vueSource.includes('<script')) return vueSource;
  const scriptMatch = vueSource.match(/<script\b[^>]*>([\s\S]*?)<\/script>/);
  if (!scriptMatch) return vueSource;
  let scriptBody = scriptMatch[1];

  const arrays = [];
  const startRe = /\[\s*\{\s*"(?:columnComment|columnName)"/g;
  let m;
  while ((m = startRe.exec(scriptBody))) {
    const openIdx = m.index;
    let depth = 0;
    let i = openIdx;
    for (; i < scriptBody.length; i++) {
      const ch = scriptBody[i];
      if (ch === '[') depth++;
      else if (ch === ']') {
        depth--;
        if (depth === 0) {
          i++;
          break;
        }
      } else if (ch === '"' || ch === "'") {
        const q = ch;
        i++;
        while (i < scriptBody.length) {
          if (scriptBody[i] === '\\') {
            i += 2;
            continue;
          }
          if (scriptBody[i] === q) break;
          i++;
        }
      }
    }
    const raw = scriptBody.slice(openIdx, i);
    let canon;
    try {
      canon = JSON.stringify(JSON.parse(raw));
    } catch (e) {
      startRe.lastIndex = i;
      continue;
    }
    arrays.push({ start: openIdx, end: i, raw, canon, hash: columnsContentHash(canon) });
    startRe.lastIndex = i;
  }
  if (arrays.length < 2) return vueSource;

  const byHash = new Map();
  for (const a of arrays) {
    if (!byHash.has(a.hash)) byHash.set(a.hash, []);
    byHash.get(a.hash).push(a);
  }
  const dupGroups = [...byHash.values()].filter((g) => g.length >= 2);
  if (!dupGroups.length) return vueSource;

  // 从后往前替换，避免偏移错乱
  const replacements = [];
  const decls = [];
  for (const g of dupGroups) {
    const ident = `__unpackColumns_h${g[0].hash}`;
    decls.push(`const ${ident} = ${g[0].canon};`);
    for (const item of g) {
      replacements.push({ start: item.start, end: item.end, text: ident });
    }
  }
  replacements.sort((a, b) => b.start - a.start);
  for (const r of replacements) {
    scriptBody = scriptBody.slice(0, r.start) + r.text + scriptBody.slice(r.end);
  }

  if (!/const\s+__unpackColumns_/.test(scriptBody)) {
    const importBlock = scriptBody.match(/^(?:\s*import\s.+;\s*)+/);
    const block = `/* --- 共享列元数据（按内容去重） --- */\n${decls.join('\n')}\n\n`;
    if (importBlock) {
      scriptBody = importBlock[0] + '\n' + block + scriptBody.slice(importBlock[0].length);
    } else {
      scriptBody = block + scriptBody;
    }
  } else {
    // 已有部分共享声明时，把新 decls 插到首个 __unpackColumns_ 前
    const insertAt = scriptBody.search(/const\s+__unpackColumns_/);
    if (insertAt >= 0) {
      scriptBody = scriptBody.slice(0, insertAt)
        + `${decls.join('\n')}\n`
        + scriptBody.slice(insertAt);
    }
  }

  return vueSource.slice(0, scriptMatch.index)
    + scriptMatch[0].replace(scriptMatch[1], scriptBody)
    + vueSource.slice(scriptMatch.index + scriptMatch[0].length);
}

/**
 * relate 内层 form/list（pass≥1）：tableName 来自 activeField.relate。
 * - form：列定义读父级 activeField.subColumns（已由 getRelateFields 带回）
 * - list：保留 getBusinessColumns(prop_tableName) 以正确拿到 isQuery；
 *   并注入 tableName watch（共享面板无 :key 重挂载，否则查询区 queryColumns 一直为空）
 */
function injectNestedRelateColumns(bodyCode, tag, prefix) {
  if (!bodyCode || (tag !== 'lc-form' && tag !== 'lc-list')) return bodyCode;
  const esc = prefix.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const parentRe = new RegExp(
    `${esc}prop_tableName\\s*=\\s*computed\\(\\(\\)\\s*=>\\s*__unpackNormalizeProp\\("tableName",\\s*((?:[\\w$]+)_activeField(?:\\.value)?)(?:\\?\\.\\s*|\\.\\s*)relate`
  );
  const parentMatch = bodyCode.match(parentRe);
  if (!parentMatch) return bodyCode;

  if (tag === 'lc-list') {
    return injectNestedRelateListTableWatch(bodyCode, prefix);
  }

  const activeFieldBase = parentMatch[1].includes('.value')
    ? parentMatch[1]
    : `${parentMatch[1]}.value`;
  const callRe = new RegExp(`await\\s+${esc}metadataStore\\.getBusinessColumns\\([^)]*\\)`, 'g');
  return bodyCode.replace(callRe, `(${activeFieldBase}?.subColumns || [])`);
}

/**
 * 共享 relate 内层 list：表名随 activeTab 变化时重载元数据与列表。
 * 解包前 lc-list 有 :key="list_${columnName}" 会整实例重挂载；解包后共享一份脚本，须显式 watch。
 */
function injectNestedRelateListTableWatch(bodyCode, prefix) {
  if (!bodyCode || bodyCode.includes(`${prefix}prop_tableName.value, async`)) {
    return bodyCode;
  }
  if (!bodyCode.includes(`${prefix}loadMetadata`)) {
    return bodyCode;
  }
  const watchBlock = `
watch(() => ${prefix}prop_tableName.value, async (table, prev) => {
  if (!table || table === prev) return;
  await ${prefix}loadMetadata();
  await ${prefix}getList();
  if (typeof ${prefix}loadCustomDetailPage === 'function') {
    await ${prefix}loadCustomDetailPage();
  }
});
`;
  // 插到最后一个 onMounted 之后；找不到则追加末尾
  const onMountedRe = /onMounted\s*\(\s*async\s*\(\s*\)\s*=>\s*\{[\s\S]*?\}\s*\)\s*;/;
  const matches = [...bodyCode.matchAll(new RegExp(onMountedRe.source, 'g'))];
  if (matches.length) {
    const last = matches[matches.length - 1];
    const insertAt = last.index + last[0].length;
    return bodyCode.slice(0, insertAt) + watchBlock + bodyCode.slice(insertAt);
  }
  return bodyCode + watchBlock;
}

/**
 * 查询区已静态展开后，去掉依赖 runtime queryColumns.length 的外层门控，
 * 否则共享 list 在 metadata 未就绪时整块查询表单不渲染。
 */
function relaxStaticQueryFormVisibility(html, listPrefix) {
  if (!html || !listPrefix) return html;
  const root = String(listPrefix).replace(/_$/, '');
  const escRoot = root.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  return html.replace(
    new RegExp(
      `v-if="${escRoot}(?:_|\\.)showSearch\\s*&&\\s*${escRoot}(?:_|\\.)queryColumns\\.length\\s*>\\s*0"`,
      'g'
    ),
    `v-if="${root}.showSearch"`
  );
}

/**
 * 从已解包（可经 W4 改写）的页面中，把仍残留的 activeColumns / listColumns v-for
 * 按 relateFields 展开为「按 activeTab 分区的静态字段」。解决 W4 把拆面板改回共享 form 后无法改文案的问题。
 */
function finalizeStaticFieldExpansion(vueSource, tableMetadata) {
  if (!vueSource || !tableMetadata) {
    return { changed: false, vueSource, reason: !vueSource ? 'empty-source' : 'no-metadata' };
  }
  const { descriptor, errors } = parseSfc(vueSource, { filename: 'Page.vue' });
  // 仅缺 template 时放弃；compiler warnings 不当作失败（否则 W4 产出含告警时永远 changed=false）
  if (!descriptor.template) {
    return { changed: false, vueSource, reason: 'no-template' };
  }
  if (errors && errors.length) {
    console.warn('[finalize] SFC parse warnings:', errors.map(e => e.message || e).join('; '));
  }
  let html = descriptor.template.content;
  let changed = false;
  const relateFields = Array.isArray(tableMetadata.relateFields) ? tableMetadata.relateFields : [];
  const columnsMap = tableMetadata.columns || {};
  const scriptText = (descriptor.scriptSetup && descriptor.scriptSetup.content)
    || (descriptor.script && descriptor.script.content)
    || '';

  const formPrefixRe = /v-for="col in (lc_lcform_\d+)(?:_|\.)(?:activeColumns|baseInfoColumns)"/g;
  const formPrefixes = new Set();
  let fm;
  while ((fm = formPrefixRe.exec(html))) {
    formPrefixes.add(fm[1]);
  }
  for (const formPrefix of formPrefixes) {
    const relatePrefix = detectRelatePrefixForForm(scriptText, formPrefix);
    if (relatePrefix && relateFields.length) {
      const next = expandSharedRelateFormFields(html, formPrefix, relatePrefix, relateFields, columnsMap);
      if (next !== html) {
        html = next;
        changed = true;
      }
    } else if (tableMetadata.mainTableName && columnsMap[tableMetadata.mainTableName]) {
      const next = expandStaticFormFields(html, formPrefix, columnsMap[tableMetadata.mainTableName]);
      if (next !== html) {
        html = next;
        changed = true;
      }
    }
  }

  const listPrefixRe = /v-for="col in[^"]*(lc_lclist_\d+)(?:_|\\.)listColumns/g;
  const listPrefixes = new Set();
  let lm;
  while ((lm = listPrefixRe.exec(html))) {
    listPrefixes.add(lm[1]);
  }
  const queryPrefixRe = /v-for="col in (lc_lclist_\d+)(?:_|\\.)queryColumns/g;
  while ((lm = queryPrefixRe.exec(html))) {
    listPrefixes.add(lm[1]);
  }
  for (const listPrefix of listPrefixes) {
    const relatePrefix = detectRelatePrefixForList(scriptText, listPrefix);
    if (relatePrefix && relateFields.length) {
      const next = expandSharedRelateListFields(html, listPrefix, relatePrefix, relateFields, columnsMap);
      if (next !== html) {
        html = next;
        changed = true;
      }
    } else if (tableMetadata.mainTableName && columnsMap[tableMetadata.mainTableName]) {
      const next = expandStaticListFields(html, listPrefix, columnsMap[tableMetadata.mainTableName]);
      if (next !== html) {
        html = next;
        changed = true;
      }
    }
  }

  // 查询区已静态化后，统一去掉 queryColumns.length 门控（含历史产物）
  {
    const next = html.replace(
      /v-if="(lc_lclist_\d+)(?:_|\\.)showSearch\s*&&\s*\1(?:_|\\.)queryColumns\.length\s*>\s*0"/g,
      'v-if="$1.showSearch"'
    );
    if (next !== html) {
      html = next;
      changed = true;
    }
  }

  if (!changed) {
    return {
      changed: false,
      vueSource,
      reason: `no-op formPrefixes=${formPrefixes.size} listPrefixes=${listPrefixes.size} relateFields=${relateFields.length} columnTables=${Object.keys(columnsMap).length} main=${tableMetadata.mainTableName || ''}`,
    };
  }
  return { changed: true, vueSource: rebuildSfc(descriptor, html) };
}

function detectRelatePrefixForForm(scriptText, formPrefix) {
  const root = String(formPrefix || '').replace(/_$/, '');
  const esc = root.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const flatRe = new RegExp(
    `${esc}_prop_tableName\\s*=\\s*computed\\(\\(\\)\\s*=>\\s*__unpackNormalizeProp\\("tableName",\\s*((?:lc_lcrelateformlist_\\d+_)activeField)`
  );
  let m = scriptText.match(flatRe);
  if (m) return m[1].replace(/activeField$/, '');
  const rtRe = new RegExp(
    `const\\s+${esc}\\s*=\\s*createLcFormRuntime\\(\\{[\\s\\S]*?__unpackNormalizeProp\\("tableName",\\s*((?:lc_lcrelateformlist_\\d+_)activeField)`
  );
  m = scriptText.match(rtRe);
  if (m) return m[1].replace(/activeField$/, '');
  return null;
}

function detectRelatePrefixForList(scriptText, listPrefix) {
  const root = String(listPrefix || '').replace(/_$/, '');
  const esc = root.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  // 旧扁平：lc_lclist_1_prop_tableName = computed(... activeField
  const flatRe = new RegExp(
    `${esc}_prop_tableName\\s*=\\s*computed\\(\\(\\)\\s*=>\\s*__unpackNormalizeProp\\("tableName",\\s*((?:lc_lcrelateformlist_\\d+_)activeField)`
  );
  let m = scriptText.match(flatRe);
  if (m) return m[1].replace(/activeField$/, '');
  // 新 runtime：const lc_lclist_1 = createLcListRuntime({ ... tableName ... activeField
  const rtRe = new RegExp(
    `const\\s+${esc}\\s*=\\s*createLcListRuntime\\(\\{[\\s\\S]*?__unpackNormalizeProp\\("tableName",\\s*((?:lc_lcrelateformlist_\\d+_)activeField)`
  );
  m = scriptText.match(rtRe);
  if (m) return m[1].replace(/activeField$/, '');
  return null;
}

function expandSharedRelateFormFields(html, formPrefix, relatePrefix, relateFields, columnsMap) {
  const root = String(formPrefix || '').replace(/_$/, '');
  const escRoot = root.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const esc = formPrefix.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');

  const buildParts = (filterFn) => {
    const parts = [];
    for (const rf of relateFields) {
      const tab = String(rf.columnName || '').trim();
      const relate = String(rf.relate || '').trim();
      if (!tab || !relate) continue;
      const cols = sortColumns(columnsMap[relate] || rf.subColumns || []).filter((c) => c && (!filterFn || filterFn(c)));
      for (const col of cols) {
        if (!col || !col.columnName) continue;
        const modeVis = formModeVisibleExpr(formPrefix, col);
        if (modeVis === false) continue;
        const span = resolveFormSpan(col);
        const label = escapeHtmlAttr(col.columnComment || col.columnName);
        const tabGate = `${relatePrefix}activeTab === '${escapeJsStr(tab)}'`;
        const visible = modeVis ? `(${tabGate}) && (${modeVis})` : tabGate;
        parts.push(`<el-col :span="${span}"${vIfAttr(visible)}>
                          <el-form-item label="${label}" prop="${escapeHtmlAttr(col.columnName)}">
                            ${renderFormFieldControl(formPrefix, col)}
                          </el-form-item>
                        </el-col>`);
      }
    }
    return parts;
  };

  let out = html;
  const activeRe = new RegExp(
    `<el-col\\s[^>]*v-for="col in ${escRoot}(?:_|\\.)activeColumns"[^>]*>[\\s\\S]*?<\\/el-col>`,
    'm'
  );
  if (activeRe.test(out)) {
    const parts = buildParts(null);
    if (parts.length) {
      out = out.replace(activeRe, parts.join('\n                        '));
    }
  }

  const baseRe = new RegExp(
    `<el-col\\s[^>]*v-for="col in ${escRoot}(?:_|\\.)baseInfoColumns"[^>]*>[\\s\\S]*?<\\/el-col>`,
    'm'
  );
  if (baseRe.test(out)) {
    const parts = buildParts((c) => !isRelateFormCol(c));
    out = out.replace(baseRe, parts.join('\n                        '));
  }

  return out;
}

function expandSharedRelateListFields(html, listPrefix, relatePrefix, relateFields, columnsMap) {
  let out = html;
  const root = String(listPrefix || '').replace(/_$/, '');
  const escRoot = root.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const colRef = (name) => `(?:${escRoot}_${name}|${escRoot}\\.${name})`;

  // 查询区：按 tab 展开 isQuery 列
  const queryRe = new RegExp(
    `<el-form-item\\s[^>]*v-for="col in ${colRef('queryColumns')}[^"]*"[^>]*>[\\s\\S]*?<\\/el-form-item>`,
    'm'
  );
  if (queryRe.test(out)) {
    const items = [];
    for (const rf of relateFields) {
      const tab = String(rf.columnName || '').trim();
      const relate = String(rf.relate || '').trim();
      if (!tab || !relate) continue;
      const cols = sortColumns(columnsMap[relate] || rf.subColumns || []).filter((c) => c && c.isQuery === 1);
      for (const col of cols) {
        const label = escapeHtmlAttr(col.columnComment || col.columnName);
        items.push(`<el-form-item label="${label}" prop="${escapeHtmlAttr(col.columnName)}" v-if="${relatePrefix}activeTab === '${escapeJsStr(tab)}' && '${escapeJsStr(col.columnName)}' !== ${listMember(root, 'treeRelationField')}">
                            ${renderListQueryControl(root, col)}
                          </el-form-item>`);
      }
    }
    if (items.length) {
      out = out.replace(queryRe, items.join('\n                          '));
      out = relaxStaticQueryFormVisibility(out, root);
    }
  }

  // 表格列
  const tableColRe = new RegExp(
    `<el-table-column\\s[^>]*v-for="col in [^"]*${colRef('listColumns')}[^"]*"[^>]*>[\\s\\S]*?<\\/el-table-column>`,
    'm'
  );
  if (tableColRe.test(out)) {
    const colsHtml = [];
    for (const rf of relateFields) {
      const tab = String(rf.columnName || '').trim();
      const relate = String(rf.relate || '').trim();
      if (!tab || !relate) continue;
      const cols = sortColumns(columnsMap[relate] || rf.subColumns || []).filter((c) => c && c.isList === 1);
      cols.forEach((col, i) => {
        const base = renderListTableColumn(root, col, i === 0);
        // 给列加上 tab 显隐
        colsHtml.push(base.replace(/^<el-table-column\b/, `<el-table-column v-if="${relatePrefix}activeTab === '${escapeJsStr(tab)}'"`));
      });
    }
    if (colsHtml.length) {
      out = out.replace(tableColRe, colsHtml.join('\n                            '));
    }
  }

  // 卡片字段
  const cardRe = new RegExp(
    `<div\\s[^>]*v-for="col in ${colRef('listColumns')}\\.slice\\(1, 5\\)"[^>]*>[\\s\\S]*?<\\/div>`,
    'm'
  );
  if (cardRe.test(out)) {
    const cardFields = [];
    for (const rf of relateFields) {
      const tab = String(rf.columnName || '').trim();
      const relate = String(rf.relate || '').trim();
      if (!tab || !relate) continue;
      const cols = sortColumns(columnsMap[relate] || rf.subColumns || []).filter((c) => c && c.isList === 1).slice(1);
      for (const col of cols) {
        const block = renderListCardField(root, col);
        cardFields.push(block.replace(/^<div\b/, `<div v-if="${relatePrefix}activeTab === '${escapeJsStr(tab)}'"`));
      }
    }
    if (cardFields.length) {
      out = out.replace(cardRe, cardFields.join('\n                                    '));
    }
  }

  return out;
}

function rebuildSfc(descriptor, newTemplateInner) {
  const parts = [];
  parts.push(`<template>\n${newTemplateInner}\n</template>`);
  if (descriptor.scriptSetup) {
    const lang = descriptor.scriptSetup.attrs && descriptor.scriptSetup.attrs.lang
      ? ` lang="${descriptor.scriptSetup.attrs.lang}"`
      : '';
    parts.push(`\n<script setup${lang}>\n${descriptor.scriptSetup.content}\n</script>`);
  } else if (descriptor.script) {
    const lang = descriptor.script.attrs && descriptor.script.attrs.lang
      ? ` lang="${descriptor.script.attrs.lang}"`
      : '';
    parts.push(`\n<script${lang}>\n${descriptor.script.content}\n</script>`);
  }
  for (const style of descriptor.styles || []) {
    const attrs = [];
    if (style.scoped) attrs.push('scoped');
    if (style.attrs && style.attrs.lang) attrs.push(`lang="${style.attrs.lang}"`);
    const attrStr = attrs.length ? ' ' + attrs.join(' ') : '';
    parts.push(`\n<style${attrStr}>\n${style.content}\n</style>`);
  }
  return parts.join('\n');
}

// =====================================================================
// 主入口（支持迭代：父组件解包后继续解包新露出的顶层 lc-*）
// =====================================================================

const UNPACK_MAX_PASSES = 5;
/** lc-relate-form-list 递归解包最大层数（宿主第 1 层 + 表单「相关信息」内第 2 层） */
const RELATE_UNPACK_MAX_DEPTH = 2;

/**
 * 去掉表单查看页「相关信息」tab（含内嵌 lc-relate-form-list），用于第 2 层 relate
 * 解出的子 form，避免再露出第 3 层 relate。
 */
function stripFormRelateInfoPane(html) {
  if (!html || typeof html !== 'string') return html;
  return html.replace(
    /<el-tab-pane\b(?=[^>]*\bname\s*=\s*["']relate["'])[^>]*>[\s\S]*?<\/el-tab-pane>/gi,
    ''
  );
}

/** 从 from 起匹配与之配对的 </div> 结束位置（开标签已消费） */
function findMatchingDivCloseOffset(html, from) {
  let depth = 1;
  let i = from;
  while (i < html.length && depth > 0) {
    const nextOpen = html.indexOf('<div', i);
    const nextClose = html.indexOf('</div>', i);
    if (nextClose < 0) return -1;
    if (nextOpen >= 0 && nextOpen < nextClose) {
      depth += 1;
      i = nextOpen + 4;
    } else {
      depth -= 1;
      i = nextClose + 6;
      if (depth === 0) return i;
    }
  }
  return -1;
}

/**
 * 计算 offset 处已被解包的 relate 包裹深度（读 data-relate-unpack-depth）。
 * 同层多个 sibling relate 互不影响。
 */
function getEnclosingRelateUnpackDepth(templateContent, offset) {
  if (!templateContent || offset == null || offset < 0) return 0;
  const re = /<div\b[^>]*\bdata-relate-unpack-depth="(\d+)"[^>]*>/gi;
  let maxDepth = 0;
  let m;
  while ((m = re.exec(templateContent)) !== null) {
    const depth = Number(m[1]) || 0;
    const openEnd = m.index + m[0].length;
    const closeEnd = findMatchingDivCloseOffset(templateContent, openEnd);
    if (closeEnd > 0 && offset >= m.index && offset < closeEnd && depth > maxDepth) {
      maxDepth = depth;
    }
  }
  return maxDepth;
}

function unpackVueSource(vueSource, tableMetadata) {
  let current = vueSource;
  let totalCount = 0;
  const counters = {};
  const styleByType = {};
  const columnsRegistry = createColumnsRegistry();
  const listFeatureUnion = createListFeatureUnion();

  for (let pass = 0; pass < UNPACK_MAX_PASSES; pass++) {
    const result = unpackOnePass(current, counters, styleByType, tableMetadata, pass, columnsRegistry, listFeatureUnion);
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
  // 收尾：即使未拆面板（或 W4 前的共享 form），也尽量把残留 v-for 展开成可编辑静态字段
  if (tableMetadata) {
    const fin = finalizeStaticFieldExpansion(current, tableMetadata);
    if (fin.changed) {
      current = fin.vueSource;
    }
  }
  current = stripAlwaysTrueFormModeVIf(current);
  // P3：按本页全部 lc-list 实例 attrs 并集剪工厂 region + layout CSS 死枝
  current = applyLcListPageUnionPrune(current, listFeatureUnion);
  return { unpacked: true, vueSource: current, count: totalCount };
}

function formatSfcError(err, vueSource) {
  if (typeof err === 'string') return err;
  const msg = (err && err.message) ? err.message : String(err);
  const loc = err && err.loc;
  if (!loc || !loc.start || !vueSource) return msg;
  const line = loc.start.line;
  const col = loc.start.column || 1;
  const lines = vueSource.replace(/\r\n/g, '\n').split('\n');
  const parts = [`Page.vue:${line}:${col}: ${msg}`];
  if (line >= 1 && line <= lines.length) {
    const from = Math.max(1, line - 2);
    const to = Math.min(lines.length, line + 2);
    const gutter = String(to).length;
    for (let i = from; i <= to; i++) {
      parts.push(`${String(i).padStart(gutter, ' ')}| ${lines[i - 1]}`);
      if (i === line) {
        parts.push(`${' '.repeat(gutter)}| ${' '.repeat(Math.max(0, col - 1))}^`);
      }
    }
  }
  return parts.join('\n');
}

/**
 * 单轮解包：仅处理当前模板中非 v-for 的顶层 lc-* 标签。
 * counters / styleByType 跨轮次共享，避免实例序号冲突与样式重复。
 *
 * passIndex：第 0 轮解包的是宿主作者直接写的顶层 lc-*（含顶层 form/list 与 relate），
 * 主表列写死仅在 pass 0 生效；relate 解包后其内层子表 form/list 在 pass 1+ 露出：
 * form 改读 activeField.subColumns；list 走 createLcListRuntime（动态 tableName + 工厂内 watch）。
 *
 * lc-relate-form-list 最多解包 RELATE_UNPACK_MAX_DEPTH 层；更深剥掉，避免无限展开。
 */
function unpackOnePass(vueSource, counters, styleByType, tableMetadata, passIndex, columnsRegistry, listFeatureUnion) {
  const { descriptor, errors } = parseSfc(vueSource, { filename: 'Page.vue' });
  if (errors && errors.length) {
    const formattedErrors = errors.map(e => formatSfcError(e, vueSource)).join('\n\n');
    throw new Error('宿主页面 SFC 解析失败: ' + formattedErrors);
  }
  if (!descriptor.template) {
    throw new Error('宿主页面缺少 <template>');
  }

  const templateContent = descriptor.template.content;
  const { hits: rawHits } = findTopLevelLcTags(templateContent);
  // relate 按嵌套深度限制：已在 depth=N 的 relate 包裹内，则本实例为 N+1；超过上限则跳过
  const hits = rawHits.filter((hit) => {
    if (hit.tag !== 'lc-relate-form-list') return true;
    const enclosing = getEnclosingRelateUnpackDepth(templateContent, hit.node.loc.start.offset);
    return enclosing + 1 <= RELATE_UNPACK_MAX_DEPTH;
  });
  if (!hits.length) {
    return { unpacked: false, vueSource, message: '未发现可解包的顶层 lc-* 组件' };
  }

  const scriptSegments = [];
  const componentImportDecls = [];
  const ensureVue = new Set();
  const templateReplacements = [];
  let needsPropHelper = false;
  let needsSharedHelpers = false;
  let needsListRuntime = false;
  let needsFormRuntime = false;
  const registry = columnsRegistry || createColumnsRegistry();
  /** 本轮新产生的类型，用于追加 style（已在宿主中的不重复写） */
  const stylesAddedThisPass = new Set();

  for (const hit of hits) {
    const info = COMPONENT_MAP[hit.tag];
    const comp = info.comp;
    counters[comp] = (counters[comp] || 0) + 1;
    const idx = counters[comp];
    const prefix = `lc_${comp}_${idx}_`;
    const instId = `lc_${comp}_${idx}`;
    const typeWrapper = `lc_${comp}-wrapper`;
    const instWrapper = `lc_${comp}_${idx}-wrapper`;

    const cdesc = loadComponentSfc(hit.tag);
    const tagAttrs = extractTagAttrs(hit.node);
    const hostRef = extractStaticRef(hit.node);
    const wrapperRef = hostRef || buildUnpackRefName(info, idx);

    let instanceBody;
    let columnsForExpand = null;
    let propNames = new Set();

    if (hit.tag === 'lc-list') {
      // P1：工厂 + 实例，不再整份 AST 前缀拷贝
      needsListRuntime = true;
      contributeListFeatures(listFeatureUnion, tagAttrs);
      const listRes = processLcListRuntimeInstance(instId, tagAttrs, tableMetadata, passIndex, registry);
      if (listRes.needsPropHelper) needsPropHelper = true;
      listRes.usedVue.forEach((v) => ensureVue.add(v));
      // useRouter
      ensureVue.add('computed'); // may already be there
      componentImportDecls.push(...listRes.importDecls);
      // vue-router useRouter
      const routerImport = babelParser.parse(
        `import { useRouter } from 'vue-router'`,
        { sourceType: 'module' }
      ).program.body[0];
      componentImportDecls.push(routerImport);
      instanceBody = listRes.bodyCode;
      columnsForExpand = listRes.columnsForExpand;
    } else if (hit.tag === 'lc-form') {
      // P2：工厂 + 实例；不再 processComponentScript 整份前缀拷贝（旧路径废弃）
      needsFormRuntime = true;
      const formRes = processLcFormRuntimeInstance(instId, tagAttrs, tableMetadata, passIndex, registry);
      if (formRes.needsPropHelper) needsPropHelper = true;
      formRes.usedVue.forEach((v) => ensureVue.add(v));
      componentImportDecls.push(...formRes.importDecls);
      const routeImport = babelParser.parse(
        `import { useRoute } from 'vue-router'`,
        { sourceType: 'module' }
      ).program.body[0];
      componentImportDecls.push(routeImport);
      instanceBody = formRes.bodyCode;
      columnsForExpand = formRes.columnsForExpand;
    } else {
      // 其它 lc-* 仍走整份 AST 前缀拷贝（lc-form 已废弃此路径）
      const scriptRes = processComponentScript(cdesc, prefix, tagAttrs, hit.tag);
      if (scriptRes.needsPropHelper) needsPropHelper = true;
      scriptRes.usedVue.forEach(v => ensureVue.add(v));
      componentImportDecls.push(...scriptRes.importDecls);
      propNames = scriptRes.propNames || new Set();

      instanceBody = scriptRes.bodyCode;
      const resolvedCols = tableMetadata
        ? resolveInstanceColumns(hit.tag, tagAttrs, tableMetadata, passIndex)
        : null;
      columnsForExpand = resolvedCols ? resolvedCols.columns : null;
      if (resolvedCols) {
        instanceBody = injectStaticColumns(
          instanceBody,
          prefix,
          resolvedCols.columns,
          registry,
          resolvedCols.tableName
        );
      } else if (passIndex > 0) {
        instanceBody = injectNestedRelateColumns(instanceBody, hit.tag, prefix);
      }
    }

    let relateTemplateOverride = null;
    if (hit.tag === 'lc-relate-form-list' && cdesc.template) {
      const mode = resolveRelateFormListDisplayMode(tagAttrs);
      if (mode) {
        relateTemplateOverride = pruneRelateFormListTemplate(cdesc.template.content, mode);
        if (tableMetadata && Array.isArray(tableMetadata.relateFields) && tableMetadata.relateFields.length) {
          const relateFields = resolveRelateFieldsForInstance(tagAttrs, tableMetadata);
          if (relateFields.length) {
            relateTemplateOverride = materializeRelateTabsPanels(relateTemplateOverride, relateFields);
          }
        }
      }
    }
    let html;
    if (hit.tag === 'lc-list') {
      html = unpackLcListRuntimeTemplate(cdesc, instId, typeWrapper, instWrapper, tagAttrs);
    } else if (hit.tag === 'lc-form') {
      html = unpackLcFormRuntimeTemplate(cdesc, instId, typeWrapper, instWrapper);
      // 已在第 2 层 relate 内：子 form 不再保留「相关信息」嵌套 relate，防止第 3 层
      const formEnclosingRelateDepth = getEnclosingRelateUnpackDepth(
        templateContent,
        hit.node.loc.start.offset
      );
      if (formEnclosingRelateDepth >= RELATE_UNPACK_MAX_DEPTH) {
        html = stripFormRelateInfoPane(html);
      }
    } else {
      const topBindings = collectTopBindings(cdesc, propNames, prefix);
      html = unpackComponentTemplate(cdesc, prefix, typeWrapper, instWrapper, topBindings.names, propNames, relateTemplateOverride);
    }
    if (hit.tag === 'lc-relate-form-list') {
      const enclosing = getEnclosingRelateUnpackDepth(templateContent, hit.node.loc.start.offset);
      const thisDepth = enclosing + 1;
      html = html.replace(
        /^(\s*<div\b)/,
        `$1 data-relate-unpack-depth="${thisDepth}"`
      );
    }
    if (hit.tag === 'lc-form' && columnsForExpand) {
      html = expandStaticFormFields(html, instId, columnsForExpand);
    } else if (hit.tag === 'lc-list' && columnsForExpand) {
      html = expandStaticListFields(html, instId, columnsForExpand);
    }
    // 兼容已插入 data-relate-unpack-depth 等属性的根 div
    if (!/\bref\s*=/.test((html.match(/^(\s*<div\b[^>]*>)/) || [])[1] || '')) {
      html = html.replace(/^(\s*<div\b)/, `$1 ref="${wrapperRef}"`);
    }
    const conditionDirs = extractHostConditionDirectives(hit.node);
    html = applyHostConditionDirectives(html, conditionDirs);
    html = wrapUnpackTemplateBlock(html, hit.tag, idx, wrapperRef);

    scriptSegments.push(`// --- 解包自 ${hit.tag} 实例 ${idx} ---\n${instanceBody}`);

    if (!styleByType[comp]) {
      let style = processComponentStyle(cdesc, typeWrapper, comp);
      if (comp === 'lcrelateformlist') {
        style = appendRelateFormListEmbedLayoutFix(style, typeWrapper);
      } else if (comp === 'lclist') {
        style = appendLcListEmbedLayoutFix(style, typeWrapper);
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
  let helperBlock = '';
  if (needsPropHelper && !hostScript.includes('__unpackNormalizeProp')) {
    helperBlock += UNPACK_PROP_HELPER + '\n\n';
  }
  if (needsSharedHelpers && !/function\s+__unpackGetLabel\b/.test(hostScript)) {
    helperBlock += UNPACK_SHARED_HELPERS + '\n\n';
  }
  // 全页只注入一次 createLcListRuntime（宿主已有则跳过）
  if (needsListRuntime && !/function\s+createLcListRuntime\b/.test(hostScript)) {
    const runtime = loadCreateLcListRuntimeInline();
    helperBlock += `/* --- createLcListRuntime（全页一份） --- */\n${runtime.code}\n\n`;
  }
  if (needsFormRuntime && !/function\s+createLcFormRuntime\b/.test(hostScript)) {
    const runtime = loadCreateLcFormRuntimeInline();
    helperBlock += `/* --- createLcFormRuntime（全页一份） --- */\n${runtime.code}\n\n`;
  }
  // 本轮新登记的列常量：只注入尚未出现在宿主脚本中的声明
  const newColDecls = registry.decls.filter((d) => {
    const ident = (d.match(/^const\s+(\w+)/) || [])[1];
    return ident && !hostScript.includes(ident);
  });
  // 避免多轮重复追加同一 decl 字符串：已写入的从 registry.decls 视角仍在，靠 hostScript 去重
  if (newColDecls.length) {
    helperBlock += `/* --- 共享列元数据 --- */\n${newColDecls.join('\n')}\n\n`;
  }
  const newScript = `${mergedImports}\n\n${helperBlock}${hostBody.trim()}\n\n${scriptSegments.join('\n\n')}\n`;

  const hostStyle = (descriptor.styles || []).map(s => s.content).join('\n');
  const mergedStyleParts = [hostStyle.trim()];
  for (const comp of stylesAddedThisPass) {
    if (styleByType[comp] && styleByType[comp].trim()) {
      mergedStyleParts.push(`/* --- 解包自 lc-${comp} 类型 --- */\n${styleByType[comp].trim()}`);
    }
  }
  const newStyle = mergedStyleParts.filter(Boolean).join('\n\n');

  // 前缀完整性校验：防止 babel generate(retainLines:false) 后偶然发生的标识符前缀折断
  const danglingIssues = validateUnpackedPrefixes(newScript);
  if (danglingIssues.length) {
    const details = danglingIssues.map(d => `  - L${d.line}: "${d.snippet}"`).join('\n');
    console.warn(`[unpack] 检测到 ${danglingIssues.length} 处可疑的组件前缀折断（孤立的 lc_* 前缀）：\n${details}`);
  }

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

module.exports = {
  unpackVueSource,
  COMPONENT_MAP,
  getLowcodeDir,
  refreshLowcodeDir,
  assertLowcodeComponentsAvailable,
  injectInstanceMetadata,
  injectNestedRelateColumns,
  injectNestedRelateListTableWatch,
  relaxStaticQueryFormVisibility,
  expandStaticFormFields,
  expandStaticListFields,
  materializeRelateTabsPanels,
  stripFormRelateInfoPane,
  RELATE_UNPACK_MAX_DEPTH,
  resolveRelateFieldsForInstance,
  resolveInstanceColumns,
  finalizeStaticFieldExpansion,
  fixTemplateAutoUnwrapExpr,
  formModeVisibleExpr,
  stripAlwaysTrueFormModeVIf,
  aliasInstanceSharedHelpers,
  retrofitSharedHelpers,
  retrofitSharedColumns,
  injectStaticColumns,
  createColumnsRegistry,
  loadCreateLcListRuntimeInline,
  processLcListRuntimeInstance,
  loadCreateLcFormRuntimeInline,
  processLcFormRuntimeInstance,
  resolveStaticBoolAttr,
  pruneLcListInstanceTemplate,
  applyLcListPageUnionPrune,
  createListFeatureUnion,
  UNPACK_SHARED_HELPERS,
};
