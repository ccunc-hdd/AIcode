/** 页面优化：区块标签采集与代码片段提取 */

export function escapeRegExp(str) {
  return String(str).replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

const UNPACK_WRAPPER_REF_REG = /^lc_[a-z0-9]+_\d+$/;

/** 细粒度布局 class（适合作为插入锚点） */
const LAYOUT_SECTION_CLASSES = [
  'header-bar', 'header-left', 'header-right', 'page-header', 'page-footer',
  'left-panel', 'right-panel', 'toolbar-area', 'filter-panel',
  'tab-content-pane', 'shared-relate-content'
];

/**
 * 过粗的布局壳：几乎整页，点标签会「太多」。
 * 仅在没有任何 LC_BLOCK / 细粒度区域时才作为兜底标签。
 */
const COARSE_LAYOUT_CLASSES = [
  'main-area', 'page-body', 'workbench-root', 'workbench-layout',
  'content-area', 'relate-tabs-layout'
];

/** 插入需求框的片段软上限（完整源码已在优化提示词中，此处只需定位） */
const INSERT_SNIPPET_MAX = 8000;
/** 超过此长度的区域/布局标签不再展示（避免整栏塞进需求） */
const SECTION_TAG_MAX = 6000;

const BLOCK_FRIENDLY_NAMES = {
  header_info: '顶部报送信息',
  header_actions: '顶部操作区',
  main: '主内容区',
  stats_bar: '指标统计',
  top_right: '右上消息',
  middle_left: '中部左侧',
  middle_right: '中部右侧',
  bottom_left: '底部左侧',
  bottom_right_chart1: '底部图表1',
  bottom_right_chart2: '底部图表2'
};

const UNPACK_REF_TYPE_LABELS = {
  lcform: '表单',
  lclist: '列表',
  lcrelateformlist: '关联表单列表',
  lcbutton: '按钮',
  lcstats: '统计卡片',
  lcchart: '图表',
  lccalendar: '日历',
  lctodolist: '待办列表',
  lcmessagelist: '消息列表',
  lcauditrecord: '审核记录',
  lcgantt: '甘特图'
};

export function resolveUnpackRefLabel(refValue) {
  const match = /^lc_(lc[a-z]+)_(\d+)$/.exec(refValue || '');
  if (!match) {
    return refValue || '';
  }
  const typeLabel = UNPACK_REF_TYPE_LABELS[match[1]] || match[1];
  return `${typeLabel}${match[2]}`;
}

function resolveBlockDisplayLabel(blockId) {
  if (!blockId) {
    return '';
  }
  if (BLOCK_FRIENDLY_NAMES[blockId]) {
    return BLOCK_FRIENDLY_NAMES[blockId];
  }
  if (UNPACK_WRAPPER_REF_REG.test(blockId)) {
    return resolveUnpackRefLabel(blockId);
  }
  return blockId;
}

function resolveBusinessAreaLabel(code, blockId) {
  if (!code || !blockId) {
    return '';
  }
  const startReg = new RegExp(
    `<!--\\s*(?:LC_DYNAMIC_START|LC_BLOCK|NATIVE_BLOCK|BLOCK)\\s*:\\s*${escapeRegExp(blockId)}\\s*-->`,
    'i'
  );
  const m = startReg.exec(code);
  if (!m) {
    return '';
  }
  const prefix = code.slice(Math.max(0, m.index - 120), m.index);
  const labelMatch = /<!--\s*业务区域[：:]\s*([^->]+?)\s*-->\s*$/i.exec(prefix);
  if (labelMatch && labelMatch[1]) {
    return labelMatch[1].trim();
  }
  return '';
}

function inferRelateTabLabel(code, tabName) {
  if (!code || !tabName) {
    return tabName;
  }
  const escaped = escapeRegExp(tabName);
  const preferredReg = new RegExp(
    `activeTab\\s*===\\s*['"]${escaped}['"][\\s\\S]{0,800}?<(?:el-form-item|el-table-column)\\b[^>]*\\blabel\\s*=\\s*["']([^"']+)["']`,
    'i'
  );
  const preferred = preferredReg.exec(code);
  if (preferred && preferred[1] && /[\u4e00-\u9fff]/.test(preferred[1])) {
    return `${tabName}（${preferred[1]}…）`;
  }
  const afterReg = new RegExp(
    `activeTab\\s*===\\s*['"]${escaped}['"][\\s\\S]{0,500}?\\blabel\\s*=\\s*["']([^"']+)["']`,
    'i'
  );
  const match = afterReg.exec(code);
  if (match && match[1] && /[\u4e00-\u9fff]/.test(match[1])) {
    return `${tabName}（${match[1]}…）`;
  }
  return tabName;
}

export function collectRelateTabModules(code) {
  const tabs = [];
  const seen = new Set();
  const tabReg = /activeTab\s*===\s*['"]([\w]+)['"]/g;
  let match;
  while ((match = tabReg.exec(code)) !== null) {
    const tabName = match[1];
    if (seen.has(tabName)) {
      continue;
    }
    seen.add(tabName);
    tabs.push({
      tabName,
      label: inferRelateTabLabel(code, tabName),
      firstIndex: match.index
    });
  }
  tabs.sort((a, b) => a.firstIndex - b.firstIndex);
  return tabs;
}

function extractRelateTabModuleCode(source, tabName) {
  if (!source || !tabName) {
    return '';
  }
  const condHint = new RegExp(`activeTab\\s*===\\s*['"]${escapeRegExp(tabName)}['"]`);
  const allowedTags = new Set(['el-col', 'el-form-item', 'el-table-column', 'div', 'template']);
  const snippets = [];
  const openTagReg = /<([a-zA-Z][a-zA-Z0-9_-]*)\b[^>]*>/g;
  let match;
  let budget = 48;
  let totalLen = 0;
  const maxLen = 28000;

  while ((match = openTagReg.exec(source)) !== null && budget > 0 && totalLen < maxLen) {
    const tag = match[1].toLowerCase();
    if (!allowedTags.has(tag)) {
      continue;
    }
    if (!condHint.test(match[0])) {
      continue;
    }
    let nested = false;
    for (const prev of snippets) {
      if (match.index > prev.start && match.index < prev.end) {
        nested = true;
        break;
      }
    }
    if (nested) {
      continue;
    }
    const snippet = extractElementAt(source, match.index);
    if (!snippet) {
      continue;
    }
    snippets.push({
      start: match.index,
      end: match.index + snippet.length,
      text: snippet
    });
    budget -= 1;
    totalLen += snippet.length;
  }

  if (!snippets.length) {
    return '';
  }
  return `<!-- 关联模块 activeTab=${tabName} 共 ${snippets.length} 处 -->\n`
    + snippets.map(item => item.text).join('\n');
}

function isSectionComment(text) {
  const label = String(text || '').trim();
  if (label.length < 4 || label.length > 40) {
    return false;
  }
  if (/^\d+[\.\、]/.test(label)) {
    return false;
  }
  if (/只读|渲染|模式$|弹窗|抽屉|展示$|拉手$/.test(label)) {
    return false;
  }
  if (/^(单行|文本域|数字|下拉|级联|树选择|单选|多选|开关|日期|时间|评分|滑块|颜色|穿梭|富文本|代码编辑|关联|图片|音频|视频|文件|城市|部门|地图|默认|动态|表格|卡片|分页|导入|批量|高级|内置|工具栏|核心|操作|审核|流程|普通文本|单个|固定时间|第一个字段|选项翻译)/.test(label)) {
    return false;
  }
  return /(?:栏|区域|编辑区|工作区|信息区|模块区|导航|侧边|主区域|布局|面板|信息栏|内容区|模块编辑)/.test(label);
}

function isMainComponentRef(refValue) {
  return UNPACK_WRAPPER_REF_REG.test(refValue || '');
}

export function extractElementAt(source, searchFrom = 0) {
  if (!source || searchFrom >= source.length) {
    return '';
  }
  const slice = source.slice(searchFrom);
  const openMatch = /^\s*<([a-zA-Z][a-zA-Z0-9_-]*)\b[^>]*>/m.exec(slice);
  if (!openMatch) {
    return '';
  }
  const tagName = openMatch[1];
  const startIndex = searchFrom + openMatch.index;
  const openTag = openMatch[0].trimStart();
  if (/\/\s*>$/.test(openTag)) {
    return openTag;
  }

  const openTagReg = new RegExp(`<${escapeRegExp(tagName)}\\b[^>]*>`, 'gi');
  const closeTagReg = new RegExp(`</${escapeRegExp(tagName)}\\s*>`, 'gi');
  let pos = startIndex + openMatch[0].length;
  let depth = 1;

  while (depth > 0 && pos < source.length) {
    openTagReg.lastIndex = pos;
    closeTagReg.lastIndex = pos;
    const nextOpen = openTagReg.exec(source);
    const nextClose = closeTagReg.exec(source);
    if (!nextClose) {
      break;
    }
    if (nextOpen && nextOpen.index < nextClose.index) {
      depth += 1;
      pos = nextOpen.index + nextOpen[0].length;
      continue;
    }
    depth -= 1;
    if (depth === 0) {
      return source.slice(startIndex, nextClose.index + nextClose[0].length);
    }
    pos = nextClose.index + nextClose[0].length;
  }

  return source.slice(startIndex, Math.min(source.length, startIndex + 3000));
}

function extractSectionByComment(source, label) {
  if (!source || !label) {
    return '';
  }
  const commentReg = new RegExp(`<!--\\s*${escapeRegExp(label)}\\s*-->`, 'i');
  const match = commentReg.exec(source);
  if (!match) {
    return '';
  }
  return extractElementAt(source, match.index + match[0].length);
}

function extractSectionByClass(source, className) {
  if (!source || !className) {
    return '';
  }
  const classReg = new RegExp(
    `<([a-zA-Z][a-zA-Z0-9_-]*)\\b[^>]*\\bclass\\s*=\\s*["'][^"']*\\b${escapeRegExp(className)}\\b[^"']*["'][^>]*>`,
    'i'
  );
  const match = classReg.exec(source);
  if (!match) {
    return '';
  }
  return extractElementAt(source, match.index);
}

export function collectSectionCommentBlocks(code) {
  const blocks = [];
  const seenStarts = new Set();
  const commentLineReg = /^\s*<!--\s*(.+?)\s*-->\s*$/gm;
  let match;
  while ((match = commentLineReg.exec(code)) !== null) {
    const label = match[1].trim();
    if (!isSectionComment(label)) {
      continue;
    }
    const snippet = extractElementAt(code, match.index + match[0].length);
    if (!snippet) {
      continue;
    }
    const elemStart = code.indexOf(snippet, match.index);
    if (elemStart === -1 || seenStarts.has(elemStart)) {
      continue;
    }
    seenStarts.add(elemStart);
    blocks.push({ label, elemStart });
  }
  return blocks;
}

export function collectLayoutClassBlocks(code, seenStarts) {
  const blocks = [];
  for (const className of LAYOUT_SECTION_CLASSES) {
    const snippet = extractSectionByClass(code, className);
    if (!snippet) {
      continue;
    }
    const elemStart = code.indexOf(snippet);
    if (elemStart === -1 || seenStarts.has(elemStart)) {
      continue;
    }
    seenStarts.add(elemStart);
    blocks.push({ label: className, elemStart, className });
  }
  return blocks;
}

export function extractVueTemplateCode(source) {
  if (!source) {
    return '';
  }
  const startMatch = /<template\b[^>]*>/i.exec(source);
  if (!startMatch) return source;

  const startIndex = startMatch.index + startMatch[0].length;
  const openTagReg = /<template\b[^>]*>/gi;
  const closeTagReg = /<\/template>/gi;
  let pos = startIndex;
  let depth = 1;

  while (depth > 0 && pos < source.length) {
    openTagReg.lastIndex = pos;
    closeTagReg.lastIndex = pos;
    const nextOpen = openTagReg.exec(source);
    const nextClose = closeTagReg.exec(source);
    if (!nextClose) break;

    if (nextOpen && nextOpen.index < nextClose.index) {
      depth += 1;
      pos = nextOpen.index + nextOpen[0].length;
      continue;
    }

    depth -= 1;
    if (depth === 0) {
      return source.slice(startIndex, nextClose.index);
    }
    pos = nextClose.index + nextClose[0].length;
  }

  return source;
}

/**
 * 采集全部 LC_BLOCK / NATIVE_BLOCK（含嵌套子区块）。
 * 旧实现只收 depth===0，嵌套页会只露出最外层「整页」标签，导致插入代码过多。
 */
export function collectPageLevelLcBlocks(code) {
  const blocks = [];
  const seenKeys = new Set();
  const startReg = /<!--\s*(?:LC_DYNAMIC_START|LC_BLOCK|NATIVE_BLOCK|BLOCK)\s*:\s*([\w_-]+)\s*-->/gi;
  const endReg = /<!--\s*(?:\/(?:LC_BLOCK|NATIVE_BLOCK|BLOCK)|LC_DYNAMIC_END)\s*-->/gi;
  const markers = [];

  let m;
  while ((m = startReg.exec(code)) !== null) {
    markers.push({ kind: 'start', index: m.index, blockId: m[1], markerLen: m[0].length });
  }
  while ((m = endReg.exec(code)) !== null) {
    markers.push({ kind: 'end', index: m.index, markerLen: m[0].length });
  }
  markers.sort((a, b) => a.index - b.index || (a.kind === 'end' ? 1 : -1));

  const stack = [];
  for (const marker of markers) {
    if (marker.kind === 'start') {
      stack.push(marker);
      const blockId = marker.blockId;
      const uniqueKey = `block:${blockId}@${marker.index}`;
      if (seenKeys.has(uniqueKey)) {
        continue;
      }
      seenKeys.add(uniqueKey);
      const depth = stack.length;
      const businessLabel = resolveBusinessAreaLabel(code, blockId);
      const baseLabel = businessLabel || resolveBlockDisplayLabel(blockId);
      blocks.push({
        blockId,
        startIndex: marker.index,
        depth,
        label: depth > 1 ? `${baseLabel}` : baseLabel
      });
      continue;
    }
    if (stack.length > 0) {
      stack.pop();
    }
  }
  return blocks;
}

function findListRowActionOpenTag(source, searchFrom = 0, searchTo = -1) {
  if (!source || searchFrom >= source.length) {
    return null;
  }
  const end = searchTo > searchFrom ? Math.min(searchTo, source.length) : source.length;
  const slice = source.slice(searchFrom, end);
  const openTagReg = /<(div)\b[^>]*\bclass\s*=\s*["'][^"']*\bcard-actions\b[^"']*["'][^>]*>/gi;
  const match = openTagReg.exec(slice);
  if (!match) {
    return null;
  }
  return {
    tagName: match[1],
    index: searchFrom + match.index,
    openTag: match[0]
  };
}

function extractListRowActionSnippet(source, searchFrom = 0, searchTo = -1) {
  const found = findListRowActionOpenTag(source, searchFrom, searchTo);
  if (!found) {
    return '';
  }
  return extractElementAt(source, found.index);
}

function extractBlockCode(source, blockId, startIndex = -1) {
  if (!source || !blockId) {
    return '';
  }
  const startReg = new RegExp(
    `<!--\\s*(?:LC_DYNAMIC_START|LC_BLOCK|NATIVE_BLOCK|BLOCK)\\s*:\\s*${escapeRegExp(blockId)}\\s*-->`,
    'i'
  );
  let startMatch;
  if (startIndex >= 0) {
    startReg.lastIndex = startIndex;
    startMatch = startReg.exec(source);
    if (!startMatch || startMatch.index !== startIndex) {
      return '';
    }
  } else {
    startMatch = startReg.exec(source);
  }
  if (!startMatch) {
    return '';
  }
  const blockStartIndex = startMatch.index;
  const afterStart = blockStartIndex + startMatch[0].length;
  const innerStartReg = /<!--\s*(?:LC_DYNAMIC_START|LC_BLOCK|NATIVE_BLOCK|BLOCK)\s*:\s*[\w_-]+\s*-->/gi;
  const endReg = /<!--\s*(?:\/(?:LC_BLOCK|NATIVE_BLOCK|BLOCK)|LC_DYNAMIC_END)\s*-->/gi;
  let pos = afterStart;
  let depth = 1;

  while (depth > 0 && pos < source.length) {
    innerStartReg.lastIndex = pos;
    endReg.lastIndex = pos;
    const nextStart = innerStartReg.exec(source);
    const nextEnd = endReg.exec(source);
    if (!nextEnd) {
      break;
    }
    if (nextStart && nextStart.index < nextEnd.index) {
      depth += 1;
      pos = nextStart.index + nextStart[0].length;
      continue;
    }
    depth -= 1;
    if (depth === 0) {
      return source.slice(blockStartIndex, nextEnd.index + nextEnd[0].length);
    }
    pos = nextEnd.index + nextEnd[0].length;
  }

  // 缺闭合标记：截到下一个同级/外层区块开始，避免固定 3000 字「半截或过多」
  const nextSiblingStart = /<!--\s*(?:LC_DYNAMIC_START|LC_BLOCK|NATIVE_BLOCK|BLOCK)\s*:\s*[\w_-]+\s*-->/gi;
  nextSiblingStart.lastIndex = afterStart;
  const nextStart = nextSiblingStart.exec(source);
  if (nextStart && nextStart.index > blockStartIndex) {
    return source.slice(blockStartIndex, nextStart.index).trimEnd()
      + '\n<!-- /LC_BLOCK（自动补全：原闭合标记缺失） -->';
  }
  return source.slice(blockStartIndex, Math.min(source.length, blockStartIndex + INSERT_SNIPPET_MAX));
}

function extractRefElementCode(source, refValue, startIndex = -1) {
  if (!source || !refValue) {
    return '';
  }
  const openReg = new RegExp(
    `<([a-zA-Z][a-zA-Z0-9_-]*)\\b([^>]*\\bref\\s*=\\s*["']${escapeRegExp(refValue)}["'][^>]*)>`,
    'gi'
  );
  if (startIndex >= 0) {
    openReg.lastIndex = startIndex;
  }
  const openMatch = openReg.exec(source);
  if (!openMatch) {
    return '';
  }
  if (startIndex >= 0 && openMatch.index !== startIndex) {
    return '';
  }
  return extractElementAt(source, openMatch.index);
}

export function getOptimizeComponentCode(vueSource, comp) {
  const source = extractVueTemplateCode(vueSource || '');
  if (!comp || !source) {
    return '';
  }
  const startIndex = typeof comp.startIndex === 'number' ? comp.startIndex : -1;
  if (comp.type === 'block') {
    return extractBlockCode(source, comp.ref, startIndex);
  }
  if (comp.type === 'tab') {
    return extractRelateTabModuleCode(source, comp.ref);
  }
  if (comp.type === 'section') {
    if (startIndex >= 0) {
      return extractElementAt(source, startIndex);
    }
    if (comp.className) {
      return extractSectionByClass(source, comp.className);
    }
    return extractSectionByComment(source, comp.ref);
  }
  if (comp.type === 'row-actions') {
    if (startIndex >= 0) {
      const at = extractElementAt(source, startIndex);
      if (at && /<div\b[^>]*\bclass\s*=\s*["'][^"']*\bcard-actions\b/i.test(at.slice(0, Math.min(at.length, 400)))) {
        return at;
      }
    }
    return extractListRowActionSnippet(source, startIndex >= 0 ? startIndex : 0);
  }
  return extractRefElementCode(source, comp.ref, startIndex);
}

/**
 * 从 template 片段里收集可能关联的 script 标识，并抽取对应声明（缓解「只有 HTML、缺交互逻辑」）。
 */
export function extractRelatedScriptSnippets(vueSource, templateSnippet) {
  if (!vueSource || !templateSnippet) {
    return '';
  }
  const scriptMatch = /<script\b[^>]*>([\s\S]*?)<\/script>/i.exec(vueSource);
  if (!scriptMatch) {
    return '';
  }
  const scriptBody = scriptMatch[1];
  const ids = new Set();

  let m;
  const eventReg = /@(?:click|change|input|node-click|select|command|keyup(?:\.\w+)?)\s*=\s*"([a-zA-Z_$][\w$]*)/g;
  while ((m = eventReg.exec(templateSnippet)) !== null) {
    ids.add(m[1]);
  }
  const lcIdReg = /\b(lc_[a-z0-9]+_\d+_[a-zA-Z][\w]*)\b/g;
  while ((m = lcIdReg.exec(templateSnippet)) !== null) {
    ids.add(m[1]);
  }
  const refCallReg = /\b([a-zA-Z_$][\w$]*)\s*\(/g;
  while ((m = refCallReg.exec(templateSnippet)) !== null) {
    if (!/^(if|for|switch|return|const|let|var|function|new|typeof)$/.test(m[1])) {
      ids.add(m[1]);
    }
  }

  if (ids.size === 0) {
    return '';
  }

  const chunks = [];
  let total = 0;
  const maxTotal = 4000;
  for (const id of ids) {
    if (total >= maxTotal) {
      break;
    }
    const decl = extractScriptDeclaration(scriptBody, id);
    if (!decl || chunks.includes(decl)) {
      continue;
    }
    chunks.push(decl);
    total += decl.length;
  }
  if (!chunks.length) {
    return '';
  }
  return `<!-- 关联 script（由模板标识自动抽取，供定位；完整 script 见页面源码） -->\n`
    + chunks.join('\n\n');
}

function extractScriptDeclaration(scriptBody, id) {
  if (!scriptBody || !id) {
    return '';
  }
  const escaped = escapeRegExp(id);
  const patterns = [
    new RegExp(`(?:export\\s+)?(?:async\\s+)?function\\s+${escaped}\\s*\\(`, 'm'),
    new RegExp(`(?:const|let|var)\\s+${escaped}\\s*=`, 'm')
  ];
  let start = -1;
  for (const re of patterns) {
    const match = re.exec(scriptBody);
    if (match) {
      start = match.index;
      break;
    }
  }
  if (start < 0) {
    return '';
  }

  const head = scriptBody.slice(start, Math.min(scriptBody.length, start + 120));
  const bracePos = scriptBody.indexOf('{', start);
  const isBlockFn = /function\s/.test(head) || /=>\s*\{/.test(head.slice(0, Math.min(head.length, (bracePos === -1 ? head.length : bracePos - start + 1))));

  if (!isBlockFn) {
    // ref/reactive/简单赋值：取到行尾或下一声明
    const stop = scriptBody.slice(start).search(/\n(?:const|let|var|function|export)\b/);
    const end = stop === -1
      ? Math.min(scriptBody.length, start + 400)
      : start + stop;
    let slice = scriptBody.slice(start, end).trim();
    if (slice.length > 800) {
      slice = slice.slice(0, 800) + '\n/* …已截断… */';
    }
    return slice;
  }

  if (bracePos < 0) {
    return scriptBody.slice(start, Math.min(scriptBody.length, start + 240)).trim();
  }
  let depth = 0;
  for (let i = bracePos; i < scriptBody.length; i++) {
    const ch = scriptBody[i];
    if (ch === '{') {
      depth += 1;
    } else if (ch === '}') {
      depth -= 1;
      if (depth === 0) {
        let end = i + 1;
        if (scriptBody[end] === ';') {
          end += 1;
        }
        const slice = scriptBody.slice(start, end).trim();
        if (slice.length > 2500) {
          return slice.slice(0, 2500) + '\n/* …声明过长已截断… */';
        }
        return slice;
      }
    }
  }
  return scriptBody.slice(start, Math.min(scriptBody.length, start + 500)).trim();
}

function shrinkSnippetForInsert(snippet) {
  if (!snippet || snippet.length <= INSERT_SNIPPET_MAX) {
    return { text: snippet || '', truncated: false };
  }
  const headLen = Math.floor(INSERT_SNIPPET_MAX * 0.62);
  const tailLen = INSERT_SNIPPET_MAX - headLen - 120;
  const omitted = snippet.length - headLen - tailLen;
  const text = snippet.slice(0, headLen)
    + `\n<!-- … 已省略中间 ${omitted} 字符：完整源码已在优化上下文中；请改点更细的子区块 … -->\n`
    + snippet.slice(snippet.length - tailLen);
  return { text, truncated: true };
}

function collectLayoutClassesForTags(hasFineBlocks) {
  return hasFineBlocks
    ? LAYOUT_SECTION_CLASSES
    : LAYOUT_SECTION_CLASSES.concat(COARSE_LAYOUT_CLASSES);
}

/** 从 Vue 源码扫描全部可插入区块标签 */
export function collectOptimizeComponents(vueSource) {
  const code = extractVueTemplateCode(vueSource || '');
  const components = [];
  const seenKeys = new Set();
  const lcBlocks = collectPageLevelLcBlocks(code);
  const hasLcBlocks = lcBlocks.length > 0;

  // 有嵌套时优先展示更细的子区块（depth 大的靠前），外层大块仍保留但排后
  const orderedBlocks = [...lcBlocks].sort((a, b) => {
    if (b.depth !== a.depth) {
      return b.depth - a.depth;
    }
    return a.startIndex - b.startIndex;
  });

  for (const block of orderedBlocks) {
    const uniqueKey = `block:${block.blockId}@${block.startIndex}`;
    if (seenKeys.has(uniqueKey)) {
      continue;
    }
    const blockCode = extractBlockCode(code, block.blockId, block.startIndex);
    const blockEnd = block.startIndex + (blockCode ? blockCode.length : 0);
    // 有子 LC_BLOCK 时不展示外层，避免「点一下塞进整页」
    const hasChild = lcBlocks.some(
      other => other.startIndex > block.startIndex
        && other.startIndex < blockEnd
        && other.blockId !== block.blockId
    );
    if (hasChild) {
      continue;
    }
    seenKeys.add(uniqueKey);
    components.push({
      key: uniqueKey,
      tagName: 'BLOCK',
      ref: block.blockId,
      label: block.label || block.blockId,
      type: 'block',
      startIndex: block.startIndex,
      depth: block.depth
    });

    const rowActionOpen = findListRowActionOpenTag(code, block.startIndex, blockEnd);
    if (rowActionOpen) {
      const rowKey = `row-actions@${rowActionOpen.index}`;
      if (!seenKeys.has(rowKey)) {
        seenKeys.add(rowKey);
        components.push({
          key: rowKey,
          tagName: 'ROW-ACTIONS',
          ref: block.blockId,
          label: `${block.label || block.blockId} · 循环体操作区`,
          type: 'row-actions',
          startIndex: rowActionOpen.index
        });
      }
    }
  }

  for (const tab of collectRelateTabModules(code)) {
    const uniqueKey = `tab:${tab.tabName}`;
    if (seenKeys.has(uniqueKey) || seenKeys.has(`block:${tab.tabName}`)) {
      continue;
    }
    seenKeys.add(uniqueKey);
    components.push({
      key: uniqueKey,
      tagName: 'TAB',
      ref: tab.tabName,
      label: tab.label,
      type: 'tab'
    });
  }

  const sectionSeenStarts = new Set();
  for (const section of collectSectionCommentBlocks(code)) {
    const uniqueKey = `section:${section.label}`;
    if (seenKeys.has(uniqueKey)) {
      continue;
    }
    const snippet = extractElementAt(code, section.elemStart);
    // 与 LC_BLOCK 重叠的「业务区域」注释不再重复展示；过大区域直接丢弃
    if (snippet.length > SECTION_TAG_MAX) {
      continue;
    }
    if (hasLcBlocks && /业务区域/.test(section.label)) {
      continue;
    }
    seenKeys.add(uniqueKey);
    sectionSeenStarts.add(section.elemStart);
    components.push({
      key: uniqueKey,
      tagName: 'SECTION',
      ref: section.label,
      label: section.label,
      type: 'section',
      startIndex: section.elemStart
    });
  }

  const layoutClasses = collectLayoutClassesForTags(hasLcBlocks);
  for (const className of layoutClasses) {
    const snippet = extractSectionByClass(code, className);
    if (!snippet || snippet.length > SECTION_TAG_MAX) {
      continue;
    }
    const elemStart = code.indexOf(snippet);
    if (elemStart === -1 || sectionSeenStarts.has(elemStart)) {
      continue;
    }
    const uniqueKey = `section-class:${className}`;
    if (seenKeys.has(uniqueKey)) {
      continue;
    }
    seenKeys.add(uniqueKey);
    sectionSeenStarts.add(elemStart);
    components.push({
      key: uniqueKey,
      tagName: 'SECTION',
      ref: className,
      label: className,
      className,
      type: 'section',
      startIndex: elemStart
    });
  }

  const tagReg = /<([a-zA-Z][a-zA-Z0-9_-]*)\b([^>]*)>/g;
  let match;
  while ((match = tagReg.exec(code)) !== null) {
    const tagName = match[1];
    const attrStr = match[2];
    const refMatch = /\bref\s*=\s*["']([^"']+)["']/.exec(attrStr);
    const refValue = refMatch ? refMatch[1] : '';
    if (!refValue || !isMainComponentRef(refValue)) {
      continue;
    }
    const uniqueKey = `ref:${refValue}`;
    const coveredByBlock = components.some(
      c => c.type === 'block' && c.ref === refValue
    );
    if (seenKeys.has(uniqueKey) || coveredByBlock) {
      continue;
    }
    seenKeys.add(uniqueKey);
    components.push({
      key: uniqueKey,
      tagName,
      ref: refValue,
      label: resolveUnpackRefLabel(refValue),
      type: 'ref',
      startIndex: match.index
    });
  }

  return components;
}

export function buildOptimizeInsertText(vueSource, comp) {
  const snippet = getOptimizeComponentCode(vueSource, comp);
  let label;
  if (comp.type === 'block') {
    label = `区块 ${comp.label || comp.ref}`;
  } else if (comp.type === 'tab') {
    label = `关联模块 ${comp.label || comp.ref}`;
  } else if (comp.type === 'section') {
    label = `区域 ${comp.label || comp.ref}`;
  } else if (comp.type === 'row-actions') {
    label = `列表循环体操作区 ${comp.label || comp.ref}`;
  } else {
    label = `${comp.label || ('ref="' + comp.ref + '"')} <${comp.tagName}>`;
  }
  if (!snippet) {
    return `【${label} - 未能定位到对应代码】\n\n`;
  }
  const { text: body, truncated } = shrinkSnippetForInsert(snippet);
  const relatedScript = extractRelatedScriptSnippets(vueSource || '', snippet);
  const hint = comp.type === 'row-actions'
    ? '（说明：以上为每行卡片底部 class="card-actions" 行操作区。改行内按钮可在此片段补丁；若要挪到循环体上方/工具栏，请写明目标位置，并使用「此处删除 + 目标处插入」跨区块补丁。）\n\n'
    : (truncated
      ? '（说明：该区块较大，已省略中间内容；完整页面源码已随优化请求提交。若定位不准，请改点更细的子区块标签。）\n\n'
      : '');
  const scriptPart = relatedScript ? `\n${relatedScript}\n` : '';
  return `【${label}】\n${body}${scriptPart}\n${hint}`;
}

/** 统计两段源码之间的变更行数（用于 Diff 控制条文案） */
export function countLineChanges(originalCode, modifiedCode) {
  const origLines = (originalCode || '').split('\n');
  const modLines = (modifiedCode || '').split('\n');
  const maxLen = Math.max(origLines.length, modLines.length);
  let changes = 0;
  for (let i = 0; i < maxLen; i++) {
    if ((origLines[i] || '') !== (modLines[i] || '')) {
      changes += 1;
    }
  }
  return changes;
}
