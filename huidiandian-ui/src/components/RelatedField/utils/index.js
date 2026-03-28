import { getDictLabel } from '../utils/dict';

export function getRowName(row, columnConfig) {
  if (!row) return '';
  const showKey = columnConfig?.showColumnName;
  if (showKey && row[showKey]) return row[showKey];
  
  const mainKey = ['name', 'title', 'nickName', 'nick_name', 'label', 'userName', 'user_name', 'code', 'columnComment'].find(k => row[k]);
  return row[mainKey] || `数据#${row.id}`;
}

export function parseOptions(options) {
  if (!options) return [];
  if (typeof options !== 'string') return options;
  if (options.startsWith('[')) {
    try { return JSON.parse(options); } catch (e) { return []; }
  }
  return options.split(',').map(pair => {
    const parts = pair.split('=');
    return parts.length === 2 ? { value: parts[0], label: parts[1] } : { value: parts[0], label: parts[0] };
  });
}
