/**
 * 修复被二次转义打穿的换行正则字面量。
 * <p>
 * Agent/管道偶发把 {@code /\r?\n/} 中的 {@code \r}/{@code \n} 解成真实 CR/LF，
 * 源码变成跨行 {@code /␤?␤/}，Vite 报 {@code Unterminated regular expression}。
 * 改写为 Unicode 转义，语义等价且不易再被 {@code \r}/{@code \n} 打穿。
 */
function repairBrokenNewlineRegexLiterals(script) {
  if (!script || typeof script !== 'string') {
    return script;
  }
  return script
    // /\r?\n/ → 真实 CR + '?' + LF
    .replace(/\/\r\?\n\//g, '/\\u000d?\\u000a/')
    // /\r\n/
    .replace(/\/\r\n\//g, '/\\u000d\\u000a/')
    // /\n/（单独 LF 夹在两斜杠之间，几乎必为损坏；左侧为 * 或 / 时为注释边界 */、//，不可误改）
    .replace(/(?<![*\/])\/\n\//g, '/\\u000a/');
}

/**
 * 修复 script 中单/双引号跨行字符串（换行 → \n），避免 Vite Unterminated string constant。
 * 模板字符串 ` 保持不变。
 *
 * 状态机必须感知正则字面量 /.../ 与注释：否则正则字符类内的引号（如 /[\[\]"]/g）
 * 会被误判为字符串起点，导致其后全部真实换行被改写成字面 \n（整段压行，Vite 报语法错）。
 */
// 关键字后可直接跟正则字面量（如 return /x/）；标识符/数字/闭括号后通常为除法
const REGEX_PRECEDING_KEYWORDS = [
  'return', 'typeof', 'instanceof', 'in', 'of', 'new', 'delete', 'void',
  'throw', 'do', 'else', 'yield', 'await', 'case'
];

/** 判断 script[i] 处的 '/' 是否为正则字面量起点（而非除法/注释） */
function isRegexStart(script, i) {
  let j = i - 1;
  while (j >= 0 && /\s/.test(script[j])) j--;
  if (j < 0) return true; // 文首/行首
  const prev = script[j];
  if (/[A-Za-z0-9_$)\]/]/.test(prev)) {
    // 回溯取完整词：关键字（return 等）后接正则；否则视为除法
    let k = j;
    while (k >= 0 && /[A-Za-z0-9_$]/.test(script[k])) k--;
    const word = script.slice(k + 1, j + 1);
    return REGEX_PRECEDING_KEYWORDS.indexOf(word) >= 0;
  }
  // 运算符/括号/逗号/分号等符号后 → 正则
  return true;
}

function repairMultilineStringLiterals(script) {
  if (!script || typeof script !== 'string') {
    return script;
  }
  let out = '';
  // 0=code 1=单引号串 2=双引号串 3=模板串 4=正则字面量 5=行注释 6=块注释
  let state = 0;
  let inReClass = false; // 正则字符类 [...]
  for (let i = 0; i < script.length; i++) {
    const c = script[i];
    const nxt = script[i + 1];
    if (state === 1 || state === 2) {
      // 单/双引号字符串：跨行换行改写为 \n
      if (c === '\r') {
        out += '\\n';
        if (nxt === '\n') i++;
        continue;
      }
      if (c === '\n') {
        out += '\\n';
        continue;
      }
      if (c === '\\' && nxt != null) {
        out += c + nxt;
        i++;
        continue;
      }
      if ((state === 1 && c === "'") || (state === 2 && c === '"')) state = 0;
      out += c;
      continue;
    }
    if (state === 3) {
      // 模板字符串：换行原样保留
      if (c === '\\' && nxt != null) {
        out += c + nxt;
        i++;
        continue;
      }
      if (c === '`') state = 0;
      out += c;
      continue;
    }
    if (state === 4) {
      // 正则字面量：引号/换行均不参与字符串判定
      if (c === '\\' && nxt != null) {
        out += c + nxt;
        i++;
        continue;
      }
      if (inReClass) {
        if (c === ']') inReClass = false;
        out += c;
        continue;
      }
      if (c === '[') {
        inReClass = true;
        out += c;
        continue;
      }
      if (c === '/') state = 0;
      if (c === '\n' || c === '\r') {
        // 跨行正则本非法：退出正则态原样输出，交由编译器报错，不做静默改写
        state = 0;
        out += c;
        continue;
      }
      out += c;
      continue;
    }
    if (state === 5) {
      // 行注释：到换行结束，内容原样
      if (c === '\n') state = 0;
      out += c;
      continue;
    }
    if (state === 6) {
      // 块注释：到 */ 结束，内容原样
      if (c === '*' && nxt === '/') {
        out += '*/';
        i++;
        state = 0;
        continue;
      }
      out += c;
      continue;
    }
    // code 态
    if (c === "'") {
      state = 1;
      out += c;
      continue;
    }
    if (c === '"') {
      state = 2;
      out += c;
      continue;
    }
    if (c === '`') {
      state = 3;
      out += c;
      continue;
    }
    if (c === '/' && nxt === '/') {
      state = 5;
      out += c;
      continue;
    }
    if (c === '/' && nxt === '*') {
      state = 6;
      out += '/*';
      i++;
      continue;
    }
    if (c === '/' && isRegexStart(script, i)) {
      state = 4;
      inReClass = false;
      out += c;
      continue;
    }
    out += c;
  }
  return out;
}

function extractScriptBlocks(vueSource) {
  const blocks = [];
  const re = /<script\b[^>]*>([\s\S]*?)<\/script>/gi;
  let match;
  while ((match = re.exec(vueSource)) !== null) {
    blocks.push({
      full: match[0],
      inner: match[1],
      start: match.index,
      end: match.index + match[0].length,
    });
  }
  return blocks;
}

function repairVueSourceMultilineStringLiterals(vueSource) {
  if (!vueSource || typeof vueSource !== 'string') {
    return vueSource;
  }
  const blocks = extractScriptBlocks(vueSource);
  if (blocks.length === 0) {
    return vueSource;
  }
  let result = vueSource;
  for (let i = blocks.length - 1; i >= 0; i--) {
    const block = blocks[i];
    const repairedInner = repairBrokenNewlineRegexLiterals(
      repairMultilineStringLiterals(block.inner)
    );
    if (repairedInner === block.inner) {
      continue;
    }
    const openTagEnd = block.full.indexOf('>') + 1;
    const closeTagStart = block.full.lastIndexOf('</script>');
    const openTag = block.full.slice(0, openTagEnd);
    const closeTag = block.full.slice(closeTagStart);
    const repairedBlock = openTag + repairedInner + closeTag;
    result = result.slice(0, block.start) + repairedBlock + result.slice(block.end);
  }
  return result;
}

module.exports = {
  repairBrokenNewlineRegexLiterals,
  repairMultilineStringLiterals,
  repairVueSourceMultilineStringLiterals,
};
