function safeJsonParse(str) {
  if (!str) return [];
  try {
    const trimmed = str.trim();
    if (trimmed.startsWith('[') || trimmed.startsWith('{')) {
      const processedStr = trimmed
        .replace(/:\s*(-?\d{15,})(?=\s*[,}\]])/g, ': "$1"')
        .replace(/([\[,]\s*)(-?\d{15,})(?=\s*[,}\]])/g, '$1"$2"');
      return JSON.parse(processedStr);
    }
    return trimmed;
  } catch (e) {
    try {
      return JSON.parse(str);
    } catch (err) {
      return [];
    }
  }
}

const flatDictMap = new Map();

export function buildDictIndex(options, columnName) {
   if (!flatDictMap.has(columnName)) {
      flatDictMap.set(columnName, new Map());
   }
   const map = flatDictMap.get(columnName);
   
   const stack = [...options];
   while (stack.length > 0) {
      const node = stack.pop();
      const nodeId = node.id !== undefined ? node.id : node.value;
      const nodeName = node.name || node.label || node.text || node.dictLabel;
      if (nodeId !== undefined) {
         map.set(String(nodeId), nodeName);
      }
      if (node.children && node.children.length > 0) {
         stack.push(...node.children);
      }
   }
}

export function getDictLabel(dictOptions, col, value) {
   const options = dictOptions[col.columnName];
   if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;

   if (!flatDictMap.has(col.columnName)) {
      buildDictIndex(options, col.columnName);
   }
   
   const fastMap = flatDictMap.get(col.columnName);

   let valArr = value;
   if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
      try { valArr = safeJsonParse(value); } catch (e) { valArr = value; }
   }
   
   if (typeof valArr === 'string' && valArr.includes(',') && !valArr.startsWith('{')) {
      valArr = valArr.split(',').filter(Boolean);
   }

   if (Array.isArray(valArr)) {
      return valArr.map(v => fastMap.get(String(v)) || v).join(', ');
   }
   return fastMap.get(String(valArr)) || valArr;
}
