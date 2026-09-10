/**
 * 游客端页面生成器 - SysLcDataService SQL 数据服务生成
 *
 * 编码规范（与既有服务一致）：visitor_{table}_{list|detail|files|tree}、visitor_{relate}_{column}_list（选项卡子列表）
 * SQL 风格参照 lc_xwzx_list / lc_xwzx_category_tree：:param 命名参数 + IFNULL 空值短路 + sys_category_tree JOIN 取名
 * 注意：列表服务由平台自动分页（请求体传 pageNum/pageSize 返回 {total, rows}），SQL 无需 LIMIT
 */
import { businessColumns, isSelectType, isStaticOptionsTreeCol } from './visitor-common.js';

/** 单值选择类（可 JOIN sys_category_tree 取名）；checkbox 等多值不 JOIN */
const JOIN_TREE_COMPONENTS = ['select', 'radio', 'cascader', 'tree-select', 'dept'];
const DATE_COMPONENTS = ['date-picker', 'time-picker', 'time-select', 'datetime'];

/** SELECT 主体（业务列全集 + 单值选择列 JOIN 出 {col}Name） */
function buildSelectBody(table, columns) {
  const cols = businessColumns(columns);
  const singleSelectCols = cols.filter(c => JOIN_TREE_COMPONENTS.includes(c.componentType));
  const lines = [];
  // 主键 id 恒返回（列表跳详情/子列表均依赖），即使元数据将其标注为系统列
  const selects = ['x.id'];
  const joins = [];
  cols.forEach(c => {
    selects.push(`x.${c.columnName}`);
  });
  singleSelectCols.forEach((c, i) => {
    const alias = 't' + (i + 1);
    selects.push(`${alias}.node_name AS ${c.columnName}Name`);
    joins.push(`LEFT JOIN sys_category_tree ${alias} ON ${alias}.id = x.${c.columnName} AND ${alias}.category_type = '${table.tableName}_${c.columnName}'`);
  });
  // 拼接列（每行 6 个，便于阅读）
  for (let i = 0; i < selects.length; i += 5) {
    lines.push('  ' + selects.slice(i, i + 5).join(', '));
  }
  return { selectLines: lines.join(',\n'), joins: joins.join('\n') };
}

/** WHERE 片段：树过滤 + 查询参数（date 拆 _begin/_end 范围） */
function buildWhereParts(tableName, classify, withIds, idsDesc) {
  const parts = ["x.del_flag = '0'"];
  if (classify.treeCol) {
    const name = classify.treeCol.columnName;
    parts.push(`AND (IFNULL(:${name}, '') = '' OR x.${name} = :${name})`);
  }
  const params = [];
  classify.queryCols.forEach(c => {
    if (DATE_COMPONENTS.includes(c.componentType)) {
      const begin = `${c.columnName}_begin`;
      const end = `${c.columnName}_end`;
      parts.push(`AND (IFNULL(:${begin}, '') = '' OR x.${c.columnName} >= :${begin})`);
      parts.push(`AND (IFNULL(:${end}, '') = '' OR x.${c.columnName} <= :${end})`);
      params.push(
        { name: begin, type: 'String', required: false, description: `${c.columnComment}（起） yyyy-MM-dd` },
        { name: end, type: 'String', required: false, description: `${c.columnComment}（止） yyyy-MM-dd` }
      );
    } else if (isSelectType(c.componentType) || c.componentType === 'switch') {
      parts.push(`AND (IFNULL(:${c.columnName}, '') = '' OR x.${c.columnName} = :${c.columnName})`);
      params.push({ name: c.columnName, type: 'String', required: false, description: `${c.columnComment}精确匹配` });
    } else {
      parts.push(`AND (IFNULL(:${c.columnName}, '') = '' OR x.${c.columnName} LIKE CONCAT('%', :${c.columnName}, '%'))`);
      params.push({ name: c.columnName, type: 'String', required: false, description: `${c.columnComment}模糊查询` });
    }
  });
  if (withIds) {
    parts.push('AND FIND_IN_SET(x.id, :ids)');
    params.push({ name: 'ids', type: 'String', required: true, description: idsDesc || '主记录关联的子记录ID列表，逗号分隔' });
  }
  return { where: parts.join('\n'), params };
}

/** ORDER BY：置顶 → 排序号 → 添加时间倒序 */
function buildOrderBy(tableName, classify) {
  const order = [];
  if (classify.hasIsTop) order.push('x.is_top DESC');
  const hasSort = classify.biz.some(c => c.columnName === 'sort_no');
  if (hasSort) order.push('CAST(x.sort_no AS UNSIGNED) DESC');
  order.push('x.create_time DESC');
  return 'ORDER BY ' + order.join(', ');
}

/**
 * 生成列表数据服务
 */
export function buildVisitorListServiceSql(table, classify) {
  const code = `visitor_${table.tableName}_list`;
  const body = buildSelectBody(table, classify.biz);
  const { where, params } = buildWhereParts(table.tableName, classify, false);
  const customSql = `SELECT
${body.selectLines}
FROM ${table.tableName} x
${body.joins ? body.joins + '\n' : ''}WHERE ${where}
${buildOrderBy(table.tableName, classify)}`;
  return {
    code,
    name: `${table.moduleName || table.tableComment || table.tableName}-游客端列表查询`,
    type: '2',
    reqParamsJson: JSON.stringify(params),
    customSql
  };
}

/**
 * 生成单条详情数据服务（表单页）
 */
export function buildVisitorDetailServiceSql(table, classify) {
  const code = `visitor_${table.tableName}_detail`;
  const body = buildSelectBody(table, classify.biz);
  const customSql = `SELECT
${body.selectLines}
FROM ${table.tableName} x
${body.joins ? body.joins + '\n' : ''}WHERE x.del_flag = '0'
  AND x.id = :id`;
  return {
    code,
    name: `${table.moduleName || table.tableComment || table.tableName}-游客端详情查询`,
    type: '2',
    reqParamsJson: JSON.stringify([{ name: 'id', type: 'Long', required: true, description: `${table.moduleName || '主记录'}ID` }]),
    customSql
  };
}

/**
 * 生成左树数据服务（一级分类 + 数据量统计；无树字段或文本选项静态树不生成）
 */
export function buildVisitorTreeServiceSql(table, classify) {
  if (!classify.treeCol) return null;
  // 文本选项静态树无 sys_category_tree 节点：页面直接取字段 options，不创建树服务
  if (isStaticOptionsTreeCol(classify.treeCol)) return null;
  const code = `visitor_${table.tableName}_tree`;
  const col = classify.treeCol;
  const type = `${table.tableName}_${col.columnName}`;
  const moduleName = table.moduleName || table.tableComment || table.tableName;
  const customSql = `SELECT 0 AS id, '全部${moduleName}' AS name, 0 AS order_num,
  (SELECT COUNT(*) FROM ${table.tableName} x WHERE x.del_flag = '0') AS item_count
UNION ALL
SELECT cat.id, cat.node_name AS name, cat.order_num,
  (SELECT COUNT(*) FROM ${table.tableName} x WHERE x.del_flag = '0' AND x.${col.columnName} = cat.id) AS item_count
FROM sys_category_tree cat
WHERE cat.category_type = '${type}'
ORDER BY order_num ASC, id ASC`;
  return {
    code,
    name: `${moduleName}-游客端分类树`,
    type: '2',
    reqParamsJson: '[]',
    customSql
  };
}

/**
 * 生成选项卡子模块数据服务（关联字段 relate 子表，FIND_IN_SET 过滤）
 * @param table 主表 model
 * @param field 选项卡关联字段（sys_lc_model_column）
 * @param subColumns 子表列元数据（驼峰）
 */
export function buildVisitorTabServiceSql(table, field, subColumns) {
  const subTable = field.relate;
  const code = `visitor_${subTable}_${field.columnName}_list`;
  const body = buildSelectBody({ tableName: subTable, moduleName: field.columnComment }, subColumns);
  const { where, params } = buildWhereParts(subTable, { queryCols: [], treeCol: null }, true, `关联的${subTable}记录ID列表，逗号分隔（来自主表字段 ${field.columnName}）`);
  const customSql = `SELECT
${body.selectLines}
FROM ${subTable} x
${body.joins ? body.joins + '\n' : ''}WHERE ${where}
ORDER BY x.create_time DESC`;
  return {
    code,
    name: `${field.columnComment}-游客端子列表`,
    type: '2',
    reqParamsJson: JSON.stringify(params),
    customSql
  };
}

/**
 * 生成附件文件查询数据服务（主表存在附件列时随表单页生成）
 *
 * 供游客端表单页 loadAttachNames 联查 sys_file 回填 <col>Names / <col>Sizes（附件卡片取真实文件名与文件大小）。
 * 注意：与引擎安全规范一致使用 FIND_IN_SET 绑定参数，不做 JSON_TABLE 等复杂拆解；
 * 游客端附件均为上传 ID 型（组件 upload/upload-file/file/upload-image），URL 直链型无需本服务。
 */
export function buildVisitorFilesServiceSql(table) {
  const code = `visitor_${table.tableName}_files`;
  const moduleName = table.moduleName || table.tableComment || table.tableName;
  const customSql = `SELECT id, original_name, file_ext, file_size
FROM sys_file
WHERE FIND_IN_SET(id, :ids)`;
  return {
    code,
    name: `${moduleName}-游客端附件文件查询`,
    type: '2',
    reqParamsJson: JSON.stringify([{ name: 'ids', type: 'String', required: true, description: '文件ID列表（逗号分隔）' }]),
    customSql
  };
}

/** 汇总生成（列表页服务集：list + tree；表单页服务集：detail + files + tree + 选项卡子服务） */
export function buildVisitorServices(table, classify, options = {}) {
  const { withTree = false, withDetail = false, tabSubs = [] } = options;
  const services = [];
  services.push(buildVisitorListServiceSql(table, classify));
  if (withDetail) {
    services.push(buildVisitorDetailServiceSql(table, classify));
    // 附件列存在时配套生成附件文件查询服务（表单页 loadAttachNames 联查文件名）
    if ((classify.fileCols || []).length > 0) services.push(buildVisitorFilesServiceSql(table));
  }
  if (withTree && classify.treeCol) {
    const tree = buildVisitorTreeServiceSql(table, classify);
    if (tree) services.push(tree);
  }
  (tabSubs || []).forEach(({ field, subColumns }) => {
    if (field && field.relate && subColumns) {
      services.push(buildVisitorTabServiceSql(table, field, subColumns));
    }
  });
  return services;
}
