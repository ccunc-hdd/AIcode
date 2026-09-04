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
    // /\n/（单独 LF 夹在两斜杠之间，几乎必为损坏）
    .replace(/\/\n\//g, '/\\u000a/');
}

/**
 * 修复 script 中单/双引号跨行字符串（换行 → \n），避免 Vite Unterminated string constant。
 * 模板字符串 ` 保持不变。
 */
function repairMultilineStringLiterals(script) {
  if (!script || typeof script !== 'string') {
    return script;
  }
  let out = '';
  let inSingle = false;
  let inDouble = false;
  let inTemplate = false;
  for (let i = 0; i < script.length; i++) {
    const c = script[i];
    if (inSingle || inDouble) {
      if (c === '\r') {
        out += '\\n';
        if (i + 1 < script.length && script[i + 1] === '\n') {
          i++;
        }
        continue;
      }
      if (c === '\n') {
        out += '\\n';
        continue;
      }
      if (c === '\\' && i + 1 < script.length) {
        out += c + script[++i];
        continue;
      }
      if (inSingle && c === '\'') {
        inSingle = false;
      } else if (inDouble && c === '"') {
        inDouble = false;
      }
      out += c;
      continue;
    }
    if (inTemplate) {
      if (c === '\\' && i + 1 < script.length) {
        out += c + script[++i];
        continue;
      }
      if (c === '`') {
        inTemplate = false;
      }
      out += c;
      continue;
    }
    if (c === '\'') {
      inSingle = true;
    } else if (c === '"') {
      inDouble = true;
    } else if (c === '`') {
      inTemplate = true;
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
