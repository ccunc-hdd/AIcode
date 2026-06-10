import { buildListSfcFromParts } from './pc-list.js';

function pickColumns(columns, names) {
  if (!Array.isArray(names) || names.length === 0) {
    return [];
  }
  const map = new Map(columns.map((c) => [c.columnName, c]));
  return names.map((name) => map.get(name)).filter(Boolean);
}

/**
 * 一键转换 Agent 专用列表页生成器。
 * 不依赖模型 isQuery / isList，由调用方显式指定查询区、列表列与左树字段；
 * 始终输出完整模板（左树 + 查询区 + 全量工具栏按钮组）。
 *
 * @param {object} table 表元数据
 * @param {object[]} columns 全部列元数据
 * @param {object} spec
 * @param {string[]} [spec.queryFields] 查询区物理列名（顺序保留）
 * @param {string[]} [spec.listFields] 表格列物理列名（顺序保留）
 * @param {string} [spec.treeField] 左侧树筛选物理列名（可选）
 */
export function buildAgentListSfcTemplate(table, columns, spec = {}) {
  const queryFieldNames = Array.isArray(spec.queryFields) ? spec.queryFields : [];
  const listFieldNames = Array.isArray(spec.listFields) ? spec.listFields : [];
  const treeFieldName = spec.treeField || null;

  const colMap = new Map(columns.map((c) => [c.columnName, c]));
  const treeCol = treeFieldName ? colMap.get(treeFieldName) : null;
  const queryCols = pickColumns(columns, queryFieldNames).filter((c) => c !== treeCol);
  const listCols = pickColumns(columns, listFieldNames);

  return buildListSfcFromParts(table, columns, { treeCol, queryCols, listCols });
}
