export const UPLOAD_COMPONENTS = ["upload", "image-upload"];
export const REMOTE_DATA_COMPONENTS = [
  "select", "cascader", "checkbox", "radio", "tree-select", "transfer", "checkbox-group", "dept"
];
export const DATE_FORMAT_COMPONENTS = ["date-picker", "time-picker", "time-select"];
export const FULL_ROW_COMPONENTS = [
  "textarea", "upload", "upload-file", "file", "image-upload", "image", "upload-image", "audio", "video",
  "editor", "code-editor", "transfer", "map", "remark",
  "input-relate", "relate-dept", "relate-user"
];
/** 可作为列表左树的组件类型 */
export const TREE_FIELD_COMPONENT_TYPES = ["radio", "select", "cascader", "tree-select"];

export const isSelectType = (componentType) => REMOTE_DATA_COMPONENTS.includes(componentType);
export const isFullRow = (componentType) => FULL_ROW_COMPONENTS.includes(componentType);

/**
 * 仅按 optionType 判断：text → 文本选项；remote / 空 → 远程分类树。
 * 切换到分类树时 options 可能残留，绝不能用「有没有 options」推断数据源。
 */
export function isTextOptionType(col) {
  if (!col) return false;
  const t = col.optionType ?? col.option_type;
  return String(t ?? "").trim().toLowerCase() === "text";
}

/**
 * 列表左树字段：优先 isTree=1（仅按“左树显示”开关判定，不要求同时勾选查询）；
 * 否则回退第一个查询类树字段（与历史行为一致）。
 */
export function findLeftTreeColumn(columns) {
  if (!Array.isArray(columns)) return undefined;
  const explicit = columns.find(
    (c) => c.isTree == 1 && TREE_FIELD_COMPONENT_TYPES.includes(c.componentType)
  );
  if (explicit) return explicit;
  return columns.find(
    (c) => c.isQuery == 1 && TREE_FIELD_COMPONENT_TYPES.includes(c.componentType)
  );
}

/**
 * 解析文本选项为 { id, label, name, children? }。
 * 支持 JSON 数组（可含 children）与「值:标签,值:标签」或「选项1,选项2」。
 */
export function parseTextOptions(raw) {
  if (raw == null) return [];
  const text = String(raw).trim();
  if (!text || text === "[]") return [];
  try {
    const parsed = JSON.parse(text);
    if (Array.isArray(parsed)) {
      return normalizeOptionNodes(parsed);
    }
  } catch (_) {
    // 非 JSON 时按逗号分隔解析
  }
  return text.split(",").map((item) => {
    const parts = item.split(":");
    const id = (parts.length > 1 ? parts[0] : parts[0]).trim();
    const label = (parts.length > 1 ? parts.slice(1).join(":") : parts[0]).trim();
    return { id, label, name: label };
  }).filter((o) => o.id !== "" || o.label !== "");
}

function normalizeOptionNodes(nodes) {
  return (nodes || []).map((item) => {
    if (item == null || typeof item !== "object") {
      const s = String(item);
      return { id: s, label: s, name: s };
    }
    const id = item.id ?? item.value ?? "";
    const label = item.label || item.name || String(id);
    const node = { id, label, name: item.name || label };
    if (Array.isArray(item.children) && item.children.length > 0) {
      node.children = normalizeOptionNodes(item.children);
    }
    return node;
  });
}

/** optionType=text：固化 options 为静态选项（空则空数组，不回退分类树） */
export function buildTextOptionsAssign(column) {
  const raw = column.options != null ? column.options : column.option_content;
  const data = JSON.stringify(parseTextOptions(raw));
  return `  ${column.columnName}Options.value = ${data};`;
}

/**
 * optionType=text 时的加载语句：只用 options，不用分类树。
 * （切换到 remote 时由调用方走 getCategoryTree，残留 options 自动忽略）
 */
export function buildTextOptionLoadLine(table, column, appIdExpr = "appId.value") {
  return buildTextOptionsAssign(column);
}

/**
 * 与 LcForm.activeColumns 一致的字段可见性表达式。
 * add/copy 看 isInsert；edit/update 看 isEdit；detail/view/audit 看 isDetail；其余 mode 始终可见。
 * 三种都显示、或说明字段（分组标题）时返回 null，调用方应省略条件。
 * @returns {string|null}
 */
export function formFieldVisibleExpr(col, modeExpr = "currentMode") {
  if (!col || col.componentType === "remark") return null;
  const isInsert = col.isInsert === 1;
  const isEdit = col.isEdit === 1;
  const isDetail = col.isDetail === 1;
  if (isInsert && isEdit && isDetail) return null;
  const mode = modeExpr || "currentMode";
  const hidden = [];
  if (!isInsert) hidden.push(`['add','copy'].includes(${mode})`);
  if (!isEdit) hidden.push(`['edit','update'].includes(${mode})`);
  if (!isDetail) hidden.push(`['detail','view','audit'].includes(${mode})`);
  if (hidden.length === 1) return `!${hidden[0]}`;
  return `!(${hidden.join(" || ")})`;
}

/** @returns {string} ` v-if="..."` 或空串 */
export function formFieldVisibleAttr(col, modeExpr = "currentMode") {
  const expr = formFieldVisibleExpr(col, modeExpr);
  return expr ? ` v-if="${expr}"` : "";
}
