/**
 * 游客端页面生成器 - 公共字段分类与工具
 *
 * 输入：sys_lc_model_table + sys_lc_model_column（驼峰，由 listModelColumnWithParam 返回）
 * 说明：列顺序即 sort_order 顺序；remark 行（component_type==='remark'）为表单分组不参与。
 */
import { REMOTE_DATA_COMPONENTS } from '../config.js';

/** 系统列：不参与游客端展示（保留 id/create_time 供图位兜底与跳转） */
export const SYS_COLUMNS = [
  'id', 'user_id', 'dept_id', 'unit_id', 'audit_status', 'del_flag',
  'create_by', 'update_by', 'create_dept', 'params', 'remark'
];

/** 媒体/文件类组件（表单页有专属区块，概要/信息行不显示原始值） */
export const MEDIA_COMPONENTS = [
  'upload', 'upload-file', 'file', 'upload-image', 'image', 'image-upload', 'audio', 'video'
];

/** 大文本类组件（摘要位/正文区块独占） */
export const TEXTAREA_COMPONENTS = ['textarea'];
export const EDITOR_COMPONENTS = ['editor', 'code-editor'];

/** 简件（可做信息行/概要显示的标量字段） */
const SIMPLE_COMPONENTS = [
  'input', 'input-number', 'select', 'radio', 'checkbox', 'checkbox-group', 'switch',
  'cascader', 'tree-select', 'transfer', 'dept', 'city-select', 'date-picker',
  'time-picker', 'time-select', 'datetime', 'input-relate', 'relate-user', 'relate-dept'
];

const eq = (v, t) => String(v == null ? '' : v) === String(t);

/** 是否为系统审计列 */
export const isSysColumn = (name) => SYS_COLUMNS.includes(name);

/** 有效业务列：过滤 remark 分组行与系统审计列 */
export function businessColumns(columns) {
  return (columns || []).filter(c => c && c.componentType !== 'remark' && !isSysColumn(c.columnName));
}

/** 是否选择类组件（选项字段：树/下拉数据源） */
export const isSelectType = (comp) => REMOTE_DATA_COMPONENTS.includes(comp);

/** 是否媒体/文件类 */
export const isMediaType = (comp) => MEDIA_COMPONENTS.includes(comp);

/** 是否简件 */
export const isSimpleType = (comp) => SIMPLE_COMPONENTS.includes(comp);

/** 是否多行/富文本 */
export const isTextAreaType = (comp) => TEXTAREA_COMPONENTS.includes(comp);
export const isEditorType = (comp) => EDITOR_COMPONENTS.includes(comp);

/**
 * 解析静态 options（归一为 {label, value} 平铺数组；解析失败返回 null）
 *
 * 与平台列配置/运行时消费规则对齐（createLcFormRuntime 同规则）：
 * 1. JSON 数组字符串：项取 {label/name/text, value/id/name}
 * 2. 逗号分隔文本：项支持“值:标签”（半角冒号拆分，无冒号则值=标签），如“通知公告,政策文件”或“1:通知,2:动态”
 */
export function parseStaticOptions(col) {
  if (!col || col.options == null || col.options === '') return null;
  let arr = null;
  const raw = col.options;
  if (typeof raw === 'string') {
    const t = raw.trim();
    if (t.startsWith('[')) {
      try {
        const parsed = JSON.parse(t);
        if (Array.isArray(parsed)) arr = parsed;
      } catch (e) { /* 非 JSON，走逗号分隔兜底 */ }
    }
    if (!arr) {
      // 逗号分隔文本选项（编辑端占位符：“值:标签,值:标签 或 选项1,选项2”），每项仅拆第一个冒号
      arr = t.split(',').map(s => s.trim()).filter(Boolean).map(s => {
        const ci = s.indexOf(':');
        if (ci > 0) return { value: s.slice(0, ci).trim(), label: s.slice(ci + 1).trim() };
        return { value: s, label: s };
      });
    }
  } else if (Array.isArray(raw)) {
    arr = raw;
  }
  if (!arr) return null;
  return arr.map(o => {
    if (o == null) return null;
    if (typeof o === 'object') {
      return { label: o.label != null ? o.label : (o.name != null ? o.name : o.text), value: o.value != null ? o.value : (o.id != null ? o.id : o.name) };
    }
    return { label: String(o), value: String(o) };
  }).filter(o => o && o.label != null);
}

/** 是否文本选项静态树字段（optionType 非 remote 且 options 可解析出静态选项） */
export function isStaticOptionsTreeCol(col) {
  return !!col
    && String(col.optionType || '').toLowerCase() !== 'remote'
    && !!(parseStaticOptions(col) || []).length;
}

/** 解析上传/媒体字段值为 url 数组（兼容 URL 字符串、JSON 数组/对象、无效文本） */
export function parseMediaUrls(val) {
  if (val == null || val === '') return [];
  const s = String(val).trim();
  const looksUrl = (u) => /^(https?:)?\/\//.test(u) || /^data:/.test(u) || /^\/profile\//.test(u) || /^\/dev-api/.test(u) || /^\/common\//.test(u) || /^\/lowCode\//.test(u);
  if (looksUrl(s)) return [s];
  if (s.startsWith('[')) {
    try {
      const arr = JSON.parse(s);
      if (Array.isArray(arr)) {
        return arr.map(it => {
          if (it == null) return '';
          if (typeof it === 'string') return looksUrl(it) ? it : '';
          return it.url || it.src || it.fileUrl || '';
        }).filter(Boolean);
      }
      return [];
    } catch (e) { return []; }
  }
  if (s.startsWith('{')) {
    try {
      const obj = JSON.parse(s);
      return [obj.url || obj.src || obj.fileUrl || ''].filter(Boolean);
    } catch (e) { return []; }
  }
  return [];
}

/** HTML 标签剥离 + 截取 n 字并以 '.' 结尾（PRD：富文本摘要过滤规则） */
export function stripHtmlAndCut(html, n) {
  const text = String(html == null ? '' : html)
    .replace(/<[^>]*>/g, ' ')
    .replace(/&nbsp;/gi, ' ')
    .replace(/&amp;/gi, '&')
    .replace(/&lt;/gi, '<')
    .replace(/&gt;/gi, '>')
    .replace(/&quot;/gi, '"')
    .replace(/&#39;/gi, "'")
    .replace(/\s+/g, ' ')
    .trim();
  if (!text) return '';
  if (text.length <= n) return text;
  return text.slice(0, n).replace(/[，。；、,.!?！？;:：\s]+$/, '') + '.';
}

/** switch 值展示（1/'1'/'true' → 是） */
export function fmtSwitch(v) {
  const s = String(v == null ? '' : v).toLowerCase();
  if (s === '1' || s === 'true' || s === '是' || s === 'Y' || s === 'yes') return '是';
  if (s === '0' || s === 'false' || s === '否' || s === 'N' || s === 'no' || s === '') return '否';
  return String(v);
}

/**
 * 游客端字段分类中心（列表页/表单页共用）
 * @returns {object} 各展示位字段分类
 */
export function classifyVisitorFields(columns) {
  const biz = businessColumns(columns);
  // 选项卡字段：tabDisplay='1' 且关联子表（内容由表单页顶部选项卡承载，不占用信息行/简易字段/概要/查询位）
  const tabFields = (columns || []).filter(c =>
    eq(c.tabDisplay, '1') && c.relate && String(c.relate).trim() !== '' && c.componentType !== 'remark'
  );
  const tabNames = new Set(tabFields.map(c => c.columnName));
  const detailCols = biz.filter(c => eq(c.isDetail, 1) && !tabNames.has(c.columnName)); // 详情可见字段（表单页边界）
  const listCols = biz.filter(c => eq(c.isList, 1) && !tabNames.has(c.columnName));      // 列表页显示字段

  // 左树字段：第一个勾选 isTree 的选择类字段（无则不渲染左树）
  const treeCol = biz.find(c => eq(c.isTree, 1) && isSelectType(c.componentType)) || null;

  // 标题位：第一个单行文本(input) 业务字段；兜底第一个简件
  const titleCol = biz.find(c => c.componentType === 'input') || biz.find(c => isSimpleType(c.componentType)) || null;
  // 摘要位：第一个多行文本；无则第一个富文本（HTML 过滤截 70 字）
  const summaryCol = biz.find(c => isTextAreaType(c.componentType))
    || biz.find(c => isEditorType(c.componentType)) || null;
  const summaryIsHtml = !!summaryCol && isEditorType(summaryCol.componentType);
  // 摘要位占用的列（textarea/editor 首个）
  const summaryUsedCols = [summaryCol].filter(Boolean);

  // 左图位：第一个图片字段 → 第一个日期时间字段（业务列）→ 添加时间 create_time
  const imageCol = biz.find(c => c.componentType === 'image-upload' || c.componentType === 'image') || null;
  const dateThumbCol = imageCol
    ? null
    : (biz.find(c => ['date-picker', 'time-picker', 'time-select', 'datetime'].includes(c.componentType)) || null);
  const thumbCol = imageCol || dateThumbCol;
  const thumbKind = imageCol ? 'image' : (dateThumbCol ? 'date' : 'create_time');

  // 第二个文本字段（表单页上区第二位；input 且非标题位）
  const secondTextCol = biz.find(c => c.componentType === 'input' && c.columnName !== (titleCol && titleCol.columnName)) || null;

  // 概要字段（列表页信息概要）：is_list 排除标题/摘要/左图位/大文本，其余按序
  const excludeMetaNames = [
    titleCol && titleCol.columnName,
    summaryCol && summaryCol.columnName,
    thumbCol && thumbCol.columnName
  ].filter(Boolean);
  const metaCols = listCols.filter(c =>
    !excludeMetaNames.includes(c.columnName)
    && !isTextAreaType(c.componentType) && !isEditorType(c.componentType)
  );

  // 查询字段：is_query 且轻量；无 is_query 时降级用 is_list（剔除大文本/媒体）
  const lightEnough = c => !isTextAreaType(c.componentType) && !isEditorType(c.componentType) && !isMediaType(c.componentType) && c.componentType !== 'remark';
  const qCols = biz.filter(c => eq(c.isQuery, 1) && lightEnough(c) && !tabNames.has(c.columnName));
  const queryCols = qCols.length > 0 ? qCols : listCols.filter(lightEnough);

  // 表单页分区（均以 is_detail 为界）
  // 表单页多行文本/正文：详情可见的全部 textarea/editor（含摘要位字段；摘要位若为 editor 则正文区全文显示）
  const textareaCols = detailCols.filter(c => isTextAreaType(c.componentType));
  const editorCols = detailCols.filter(c => isEditorType(c.componentType));
  const imageCols = detailCols.filter(c => c.componentType === 'image-upload' || c.componentType === 'image');
  const videoCols = detailCols.filter(c => c.componentType === 'video');
  const audioCols = detailCols.filter(c => c.componentType === 'audio');
  const fileCols = detailCols.filter(c => ['upload', 'upload-file', 'file', 'upload-image'].includes(c.componentType));
  // 上区信息行：列表显示字段 且 非大文本/媒体（媒体与正文由下区区块展示）
  const detailUsedNames = new Set([
    ...summaryUsedCols.map(c => c.columnName),
    ...editorCols.map(c => c.columnName),
    ...imageCols.map(c => c.columnName),
    ...videoCols.map(c => c.columnName),
    ...audioCols.map(c => c.columnName),
    ...fileCols.map(c => c.columnName)
  ]);
  const formTopCols = [];
  if (titleCol && !detailUsedNames.has(titleCol.columnName)) formTopCols.push(titleCol);
  if (secondTextCol && !detailUsedNames.has(secondTextCol.columnName) && !formTopCols.some(c => c.columnName === secondTextCol.columnName)) {
    formTopCols.push(secondTextCol);
  }
  const topNames = formTopCols.map(c => c.columnName);
  listCols.filter(c => !topNames.includes(c.columnName))
    .filter(c => !detailUsedNames.has(c.columnName))
    .forEach(c => formTopCols.push(c));
  const finalTopNames = formTopCols.map(c => c.columnName);
  // 下区其余简易字段：详情可见、非大文本/媒体、未在上区
  const formSimpleCols = detailCols.filter(c =>
    !finalTopNames.includes(c.columnName)
    && !summaryUsedCols.some(s => s.columnName === c.columnName)
    && !editorCols.some(s => s.columnName === c.columnName)
    && !imageCols.some(s => s.columnName === c.columnName)
    && !videoCols.some(s => s.columnName === c.columnName)
    && !audioCols.some(s => s.columnName === c.columnName)
    && !fileCols.some(s => s.columnName === c.columnName)
    && isSimpleType(c.componentType)
  );

  // 排序增强（有 is_top 列则置顶）
  const hasIsTop = biz.some(c => c.columnName === 'is_top');

  return {
    treeCol,
    titleCol,
    secondTextCol,
    summaryCol,
    summaryIsHtml,
    thumbCol,
    thumbKind,
    imageCol,
    dateThumbCol,
    metaCols,
    queryCols,
    textareaCols,
    editorCols,
    imageCols,
    videoCols,
    audioCols,
    fileCols,
    formTopCols,
    formSimpleCols,
    tabFields,
    hasIsTop,
    biz
  };
}

/** 渲染列值（信息行/概要通用）：选择类取 Name 后缀，switch 转是/否，媒体显示有/无 */
export function fmtCellValue(row, col) {
  const raw = row[col.columnName];
  if (raw == null || raw === '') {
    if (isSelectType(col.componentType)) {
      const nv = row[col.columnName + 'Name'];
      return nv != null && nv !== '' ? nv : '-';
    }
    return '-';
  }
  if (isMediaType(col.componentType)) return '有';
  if (col.componentType === 'switch') return fmtSwitch(raw);
  if (isSelectType(col.componentType)) {
    const nv = row[col.columnName + 'Name'];
    return nv != null && nv !== '' ? nv : raw;
  }
  return raw;
}
