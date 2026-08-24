import { buildListSfcFromParts } from './pc-list.js';
import { buildListDisplaySfc } from './pc-list-display.js';

// 非表格展示形式列表
const DISPLAY_MODES = ['image-text', 'text-only', 'gallery', 'card', 'collapse', 'timeline', 'calendar', 'gantt'];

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
  // 参数验证
  if (!Array.isArray(columns)) {
    console.error('[buildAgentListSfcTemplate] columns 不是数组:', columns);
    columns = [];
  }
  
  // 检测是否使用非表格展示形式
  const displayType = table.listDisplayType || 'table';
  console.log('[buildAgentListSfcTemplate] displayType:', displayType, '是否在非表格模式中:', DISPLAY_MODES.includes(displayType));
  if (DISPLAY_MODES.includes(displayType)) {
    console.log('[buildAgentListSfcTemplate] 使用 buildListDisplaySfc 生成');
    return buildListDisplaySfc(table, columns, displayType);
  }

  // 保持原有表格逻辑
  console.log('[buildAgentListSfcTemplate] 使用传统表格模式生成');
  const queryFieldNames = Array.isArray(spec.queryFields) ? spec.queryFields : [];
  const listFieldNames = Array.isArray(spec.listFields) ? spec.listFields : [];
  const treeFieldName = spec.treeField || null;

  const colMap = new Map(columns.map((c) => [c.columnName, c]));
  const treeCol = treeFieldName ? colMap.get(treeFieldName) : null;
  const queryCols = pickColumns(columns, queryFieldNames).filter((c) => c !== treeCol);
  const listCols = pickColumns(columns, listFieldNames);

  return buildListSfcFromParts(table, columns, { treeCol, queryCols, listCols });
}

/**
 * 模型设计器回退：按 isQuery / isList 推导字段规格后走 Agent 生成器（与 buildListSfcTemplate 等价）。
 */
/** 左树回退：按列顺序取第一个单选 / 下拉 / 数据类别（级联、树形下拉）查询字段 */
const TREE_FIELD_COMPONENT_TYPES = ['radio', 'select', 'cascader', 'tree-select'];

export function buildAgentListSfcFromModelColumns(table, columns) {
  // 参数验证
  if (!Array.isArray(columns)) {
    console.error('[buildAgentListSfcFromModelColumns] columns 不是数组:', columns);
    columns = [];
  }
  
  console.log('[buildAgentListSfcFromModelColumns] table.listDisplayType:', table.listDisplayType);
  // 左树：按列顺序取第一个单选 / 下拉 / 级联 / 树形下拉查询字段（与 pc-list 一致）
  const treeCol = columns.find(
    (c) => c.isQuery == 1 && TREE_FIELD_COMPONENT_TYPES.includes(c.componentType)
  );
  const queryFields = columns
    .filter((c) => c.isQuery == 1 && c !== treeCol)
    .map((c) => c.columnName);
  const listFields = columns.filter((c) => c.isList === 1).map((c) => c.columnName);
  return buildAgentListSfcTemplate(table, columns, {
    queryFields,
    listFields,
    treeField: treeCol?.columnName || null
  });
}
