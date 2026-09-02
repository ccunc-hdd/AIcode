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
    const repairedInner = repairMultilineStringLiterals(block.inner);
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
  repairMultilineStringLiterals,
  repairVueSourceMultilineStringLiterals,
};
