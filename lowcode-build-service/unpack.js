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
 * 后不跟 _ 连接符），这通常意味着 babel generate(retainLines:false) 或后续字符串正则
 * 替换步骤意外剥离了部分标识符前缀。
 * @param {string} scriptCode 纯 script 代码（不含 template / style）
 * @returns {{prefix:string, line:number, snippet:string}[]}
 */
function validateUnpackedPrefixes(scriptCode) {
  if (!scriptCode) return [];
  const issues = [];
  const compTags = Object.values(COMPONENT_MAP).map(c => c.comp);
  const tagAlt = compTags.join('|');
  // 匹配 lc_lc{comp}_N 且后面不跟 _ 或 -wrapper 的情况
  const danglingRe = new RegExp(`\\blc_(${tagAlt})_\\d+\\b(?![-_])`, 'g');
  let m;
  const lines = scriptCode.split('\n');
  while ((m = danglingRe.exec(scriptCode))) {
    const prefix = m[0];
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

function kebabToCamel(s) {
  return s.replace(/-([a-z0-9])/g, (_, c) => c.toUpperCase());
}

function normalizeTag(tag) {
  return String(tag || '').toLowerCase();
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
  const startMarker = '<div v-if="activeField" class="tab-content-pane shared-relate-content">';
  const start = content.indexOf(startMarker);
  if (start < 0) return content;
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
function formModeVisibleExpr(prefix, col) {
  const isInsert = col.isInsert === 1;
  const isDetail = col.isDetail === 1;
  if (isInsert && isDetail) return null;
  if (!isInsert && !isDetail) return false;
  const m = `${prefix}innerMode`;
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
  String.raw`\(\((lc_[\w]+_)innerMode === 'add' \|\| \1innerMode === 'copy'\) \? true : \(\1innerMode === 'edit' \|\| \1innerMode === 'update' \|\| \1innerMode === 'detail' \|\| \1innerMode === 'view' \|\| \1innerMode === 'audit'\) \? true : true\)`;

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
  const formBind = `${prefix}form.${name}`;
  const opts = `${prefix}fieldOptions.${name}`;
  const ct = col.componentType || 'input-text';
  const relateType = col.relateType || 'select';
  const showType = relateType === 'select' ? 'title' : 'table';
  const tableNameExpr = `${prefix}prop_tableName`;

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
    if (ct === 'transfer') return `<div>{{ ${prefix}getLabel(${opts}, ${formBind}) }}</div>`;
    if (isOptionsComponentType(ct)) return `<span>{{ ${prefix}getLabel(${opts}, ${formBind}) }}</span>`;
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
    if (['upload-image', 'image', 'image-upload'].includes(ct)) return `<image-upload v-model="${formBind}" :action="${prefix}getUploadAction()" />`;
    if (ct === 'audio') return `<audio-upload v-model="${formBind}" :action="${prefix}getUploadAction()" />`;
    if (ct === 'video') return `<video-upload v-model="${formBind}" :action="${prefix}getUploadAction()" />`;
    if (['upload-file', 'file', 'upload'].includes(ct)) return `<file-upload v-model="${formBind}" :action="${prefix}getUploadAction()" />`;
    if (ct === 'city-select') return `<city-select v-model="${formBind}" placeholder="请选择${comment}" />`;
    if (ct === 'relate-dept' || ct === 'dept') {
      return `<el-cascader v-model="${formBind}" :options="${opts} || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择${comment}" style="width: 100%" clearable />`;
    }
    if (ct === 'map') return `<map-select v-model="${formBind}" placeholder="请选择${comment}" />`;
    return `<el-input v-model="${formBind}" placeholder="请输入${comment}" />`;
  })();

  return `<template v-if="${prefix}isReadOnly">${readOnly}</template><template v-else>${editable}</template>`;
}

/**
 * 将 lc-form 中指定列集合的 v-for 展开为独立表单项（字面量 label/prop）。
 * @param {string} columnsProp 如 'activeColumns' / 'baseInfoColumns'
 */
function expandFormColumnsVFor(html, prefix, columnsProp, columns) {
  if (!html) return html;
  const esc = prefix.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const propEsc = String(columnsProp || '').replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const vforRe = new RegExp(
    `<el-col\\s[^>]*v-for="col in ${esc}${propEsc}"[^>]*>[\\s\\S]*?<\\/el-col>`,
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

function renderListQueryControl(prefix, col) {
  const name = col.columnName;
  const comment = escapeHtmlAttr(col.columnComment || name);
  const bind = `${prefix}queryParams.${name}`;
  const opts = `${prefix}fieldOptions.${name}`;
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
  return `<el-input v-model="${bind}" placeholder="请输入${comment}" clearable style="width: 200px" @keyup.enter="${prefix}handleQuery" />`;
}

function renderListTableColumn(prefix, col, isFirst) {
  const name = col.columnName;
  const comment = escapeHtmlAttr(col.columnComment || name);
  const opts = `${prefix}fieldOptions.${name}`;
  const ct = col.componentType || '';
  let cell;
  if (isFirst) {
    if (isOptionsComponentType(ct) || col.options) {
      cell = `<el-button link type="primary" @click.stop="${prefix}handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ ${prefix}getLabel(${opts}, scope.row.${name}) }}</span></el-button>`;
    } else {
      cell = `<el-button link type="primary" @click.stop="${prefix}handleView(scope.row)" style="padding: 0; height: auto;"><span>{{ scope.row.${name} !== undefined && scope.row.${name} !== null ? scope.row.${name} : '-' }}</span></el-button>`;
    }
  } else if (name === 'audit_status') {
    cell = `<el-tag v-if="scope.row.audit_status == '0' || !scope.row.audit_status" type="info">待提交</el-tag>
                    <el-tag v-else-if="scope.row.audit_status == '1'" type="warning">审核中</el-tag>
                    <el-tag v-else-if="scope.row.audit_status == '2'" type="success">已通过</el-tag>
                    <el-tag v-else-if="scope.row.audit_status == '3'" type="danger">已驳回</el-tag>
                    <span v-else>{{ scope.row.audit_status }}</span>`;
  } else if (ct === 'image-upload') {
    cell = `<el-image v-if="scope.row.${name}" style="width: 40px; height: 40px; border-radius: 4px;" :src="${prefix}getImgPreviewUrl(scope.row.${name})" :preview-src-list="[${prefix}getImgPreviewUrl(scope.row.${name})]" preview-teleported /><span v-else>-</span>`;
  } else if (['upload', 'file', 'upload-file'].includes(ct)) {
    cell = `<file-upload :modelValue="scope.row.${name}" :disabled="true" />`;
  } else if (isOptionsComponentType(ct) || col.options) {
    cell = `<span>{{ ${prefix}getLabel(${opts}, scope.row.${name}) }}</span>`;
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
  const opts = `${prefix}fieldOptions.${name}`;
  const ct = col.componentType || '';
  let val;
  if (isOptionsComponentType(ct) || col.options) {
    val = `{{ ${prefix}getLabel(${opts}, row.${name}) }}`;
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
 */
function expandStaticListFields(html, prefix, columns) {
  if (!html || !columns || !columns.length) return html;
  const esc = prefix.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const sorted = sortColumns(columns);
  const queryCols = sorted.filter((c) => c && c.isQuery === 1);
  const listCols = sorted.filter((c) => c && c.isList === 1);

  // 查询区
  const queryRe = new RegExp(
    `<el-form-item\\s[^>]*v-for="col in ${esc}queryColumns[^"]*"[^>]*>[\\s\\S]*?<\\/el-form-item>`,
    'm'
  );
  if (queryRe.test(html) && queryCols.length) {
    const items = queryCols.map((col) => {
      const label = escapeHtmlAttr(col.columnComment || col.columnName);
      return `<el-form-item label="${label}" prop="${escapeHtmlAttr(col.columnName)}" v-if="'${escapeJsStr(col.columnName)}' !== ${prefix}treeRelationField">
            ${renderListQueryControl(prefix, col)}
          </el-form-item>`;
    }).join('\n          ');
    html = html.replace(queryRe, items);
    html = relaxStaticQueryFormVisibility(html, prefix);
  }

  // 表格动态列
  const tableColRe = new RegExp(
    `<el-table-column\\s[^>]*v-for="col in \\(${esc}layoutMode === 'compact' \\? ${esc}listColumns\\.slice\\(0, 2\\) : ${esc}listColumns\\)"[^>]*>[\\s\\S]*?<\\/el-table-column>`,
    'm'
  );
  if (tableColRe.test(html) && listCols.length) {
    const colsHtml = listCols.map((col, i) => renderListTableColumn(prefix, col, i === 0)).join('\n            ');
    html = html.replace(tableColRe, colsHtml);
  } else {
    // 兼容解包后 layoutMode / listColumns 已带前缀但表达式被空白改写
    const tableColRe2 = new RegExp(
      `<el-table-column\\s[^>]*v-for="col in [^"]*${esc}listColumns[^"]*"[^>]*>[\\s\\S]*?<\\/el-table-column>`,
      'm'
    );
    if (tableColRe2.test(html) && listCols.length) {
      const colsHtml = listCols.map((col, i) => renderListTableColumn(prefix, col, i === 0)).join('\n            ');
      html = html.replace(tableColRe2, colsHtml);
    }
  }

  // 卡片字段
  const cardRe = new RegExp(
    `<div\\s[^>]*v-for="col in ${esc}listColumns\\.slice\\(1, 5\\)"[^>]*>[\\s\\S]*?<\\/div>`,
    'm'
  );
  if (cardRe.test(html) && listCols.length > 1) {
    const cardFields = listCols.slice(1).map((col) => renderListCardField(prefix, col)).join('\n                    ');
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
  const esc = listPrefix.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  return html.replace(
    new RegExp(
      `v-if="${esc}showSearch\\s*&&\\s*${esc}queryColumns\\.length\\s*>\\s*0"`,
      'g'
    ),
    `v-if="${listPrefix}showSearch"`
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

  const formPrefixRe = /v-for="col in (lc_lcform_\d+_)(?:activeColumns|baseInfoColumns)"/g;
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

  const listPrefixRe = /v-for="col in[^"]*(lc_lclist_\d+_)listColumns/g;
  const listPrefixes = new Set();
  let lm;
  while ((lm = listPrefixRe.exec(html))) {
    listPrefixes.add(lm[1]);
  }
  const queryPrefixRe = /v-for="col in (lc_lclist_\d+_)queryColumns/g;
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
      /v-if="(lc_lclist_\d+_)showSearch\s*&&\s*\1queryColumns\.length\s*>\s*0"/g,
      'v-if="$1showSearch"'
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
  const esc = formPrefix.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const re = new RegExp(
    `${esc}prop_tableName\\s*=\\s*computed\\(\\(\\)\\s*=>\\s*__unpackNormalizeProp\\("tableName",\\s*((?:lc_lcrelateformlist_\\d+_)activeField)`
  );
  const m = scriptText.match(re);
  if (!m) return null;
  return m[1].replace(/activeField$/, '');
}

function detectRelatePrefixForList(scriptText, listPrefix) {
  const esc = listPrefix.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const re = new RegExp(
    `${esc}prop_tableName\\s*=\\s*computed\\(\\(\\)\\s*=>\\s*__unpackNormalizeProp\\("tableName",\\s*((?:lc_lcrelateformlist_\\d+_)activeField)`
  );
  const m = scriptText.match(re);
  if (!m) return null;
  return m[1].replace(/activeField$/, '');
}

function expandSharedRelateFormFields(html, formPrefix, relatePrefix, relateFields, columnsMap) {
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
    `<el-col\\s[^>]*v-for="col in ${esc}activeColumns"[^>]*>[\\s\\S]*?<\\/el-col>`,
    'm'
  );
  if (activeRe.test(out)) {
    const parts = buildParts(null);
    if (parts.length) {
      out = out.replace(activeRe, parts.join('\n                        '));
    }
  }

  const baseRe = new RegExp(
    `<el-col\\s[^>]*v-for="col in ${esc}baseInfoColumns"[^>]*>[\\s\\S]*?<\\/el-col>`,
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
  const esc = listPrefix.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');

  // 查询区：按 tab 展开 isQuery 列
  const queryRe = new RegExp(
    `<el-form-item\\s[^>]*v-for="col in ${esc}queryColumns[^"]*"[^>]*>[\\s\\S]*?<\\/el-form-item>`,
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
        items.push(`<el-form-item label="${label}" prop="${escapeHtmlAttr(col.columnName)}" v-if="${relatePrefix}activeTab === '${escapeJsStr(tab)}' && '${escapeJsStr(col.columnName)}' !== ${listPrefix}treeRelationField">
                            ${renderListQueryControl(listPrefix, col)}
                          </el-form-item>`);
      }
    }
    if (items.length) {
      out = out.replace(queryRe, items.join('\n                          '));
      out = relaxStaticQueryFormVisibility(out, listPrefix);
    }
  }

  // 表格列
  const tableColRe = new RegExp(
    `<el-table-column\\s[^>]*v-for="col in [^"]*${esc}listColumns[^"]*"[^>]*>[\\s\\S]*?<\\/el-table-column>`,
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
        const base = renderListTableColumn(listPrefix, col, i === 0);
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
    `<div\\s[^>]*v-for="col in ${esc}listColumns\\.slice\\(1, 5\\)"[^>]*>[\\s\\S]*?<\\/div>`,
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
        const block = renderListCardField(listPrefix, col);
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

function unpackVueSource(vueSource, tableMetadata) {
  let current = vueSource;
  let totalCount = 0;
  const counters = {};
  const styleByType = {};
  const columnsRegistry = createColumnsRegistry();

  for (let pass = 0; pass < UNPACK_MAX_PASSES; pass++) {
    const result = unpackOnePass(current, counters, styleByType, tableMetadata, pass, columnsRegistry);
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
  return { unpacked: true, vueSource: current, count: totalCount };
}

/**
 * 单轮解包：仅处理当前模板中非 v-for 的顶层 lc-* 标签。
 * counters / styleByType 跨轮次共享，避免实例序号冲突与样式重复。
 *
 * passIndex：第 0 轮解包的是宿主作者直接写的顶层 lc-*（含顶层 form/list 与 relate），
 * 主表列写死仅在 pass 0 生效；relate 解包后其内层子表 form/list 在 pass 1+ 露出：
 * form 改读 activeField.subColumns；list 保留 getBusinessColumns(prop_tableName) 并注入 tableName watch。
 */
function unpackOnePass(vueSource, counters, styleByType, tableMetadata, passIndex, columnsRegistry) {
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
  let needsSharedHelpers = false;
  const registry = columnsRegistry || createColumnsRegistry();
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

    let instanceBody = scriptRes.bodyCode;
    if (hit.tag === 'lc-form' || hit.tag === 'lc-list') {
      const aliased = aliasInstanceSharedHelpers(instanceBody, prefix, hit.tag);
      instanceBody = aliased.code;
      if (aliased.usedShared.size) needsSharedHelpers = true;
    }
    const resolvedCols = tableMetadata
      ? resolveInstanceColumns(hit.tag, tagAttrs, tableMetadata, passIndex)
      : null;
    const columnsForExpand = resolvedCols ? resolvedCols.columns : null;
    if (resolvedCols) {
      instanceBody = injectStaticColumns(
        instanceBody,
        prefix,
        resolvedCols.columns,
        registry,
        resolvedCols.tableName
      );
    } else if (passIndex > 0) {
      // 未拆面板的共享子表：form→subColumns；list→getBusinessColumns + tableName watch
      instanceBody = injectNestedRelateColumns(instanceBody, hit.tag, prefix);
    }

    const topBindings = collectTopBindings(cdesc, scriptRes.propNames, prefix);
    let relateTemplateOverride = null;
    if (hit.tag === 'lc-relate-form-list' && cdesc.template) {
      const mode = resolveRelateFormListDisplayMode(tagAttrs);
      if (mode) {
        relateTemplateOverride = pruneRelateFormListTemplate(cdesc.template.content, mode);
        if (tableMetadata && Array.isArray(tableMetadata.relateFields) && tableMetadata.relateFields.length) {
          relateTemplateOverride = materializeRelateTabsPanels(relateTemplateOverride, tableMetadata.relateFields);
        }
      }
    }
    let html = unpackComponentTemplate(cdesc, prefix, typeWrapper, instWrapper, topBindings.names, scriptRes.propNames, relateTemplateOverride);
    if (hit.tag === 'lc-form' && columnsForExpand) {
      html = expandStaticFormFields(html, prefix, columnsForExpand);
    } else if (hit.tag === 'lc-list' && columnsForExpand) {
      html = expandStaticListFields(html, prefix, columnsForExpand);
    }
    html = html.replace(
      /^<div class="/,
      `<div ref="${wrapperRef}" class="`
    );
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
  UNPACK_SHARED_HELPERS,
};
