import path from 'path';
import { fileURLToPath } from 'url';
import { build } from 'vite';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const PC_LIST_ENTRY = path.resolve(__dirname, '../huidiandian-ui/src/utils/sfc-generator/builder/pc-list.js');
const PC_LIST_AGENT_ENTRY = path.resolve(__dirname, '../huidiandian-ui/src/utils/sfc-generator/builder/pc-list-agent.js');

let pcListModulePromise;
let pcListAgentModulePromise;

async function loadModule(entry, cacheKey) {
  const cache = cacheKey === 'agent' ? pcListAgentModulePromise : pcListModulePromise;
  if (cache) {
    return cache;
  }
  const promise = (async () => {
    const result = await build({
      configFile: false,
      build: {
        lib: {
          entry,
          formats: ['es'],
          fileName: path.basename(entry, '.js')
        },
        write: false,
        emptyOutDir: false,
        rollupOptions: {
          external: []
        }
      },
      resolve: {
        extensions: ['.js', '.mjs', '.json']
      }
    });
    const bundle = Array.isArray(result) ? result[0] : result;
    const chunk = bundle?.output?.find((o) => o.type === 'chunk' && o.code);
    const code = chunk?.code;
    if (!code) {
      throw new Error(`Vite bundle ${entry} failed: empty output`);
    }
    const dataUrl = 'data:text/javascript;base64,' + Buffer.from(code, 'utf8').toString('base64');
    return await import(dataUrl);
  })();
  if (cacheKey === 'agent') {
    pcListAgentModulePromise = promise;
  } else {
    pcListModulePromise = promise;
  }
  return promise;
}

function loadPcListModule() {
  return loadModule(PC_LIST_ENTRY, 'default');
}

function loadPcListAgentModule() {
  return loadModule(PC_LIST_AGENT_ENTRY, 'agent');
}

/**
 * 按 SFC 块边界拆分（template → script → style）。
 * 不可用非贪婪正则匹配 </template>：pc-list 等模板内含 #default/#footer 等嵌套 <template>。
 */
function splitSfc(sfc) {
  if (!sfc || typeof sfc !== 'string') {
    return { template: '', script: '', style: '' };
  }
  const scriptStart = sfc.search(/<script\b/i);
  const styleStart = sfc.search(/<style\b/i);

  let template = '';
  let script = '';
  let style = '';

  if (scriptStart >= 0) {
    template = sfc.slice(0, scriptStart).trim();
    const scriptEnd = styleStart > scriptStart ? styleStart : sfc.length;
    script = sfc.slice(scriptStart, scriptEnd).trim();
  } else if (styleStart >= 0) {
    template = sfc.slice(0, styleStart).trim();
  } else {
    template = sfc.trim();
  }

  if (styleStart >= 0) {
    style = sfc.slice(styleStart).trim();
  }

  return { template, script, style };
}

/** 左树回退候选：单选、下拉选项、数据类别（级联/树形下拉），按列顺序取第一个 isQuery 字段 */
const TREE_FIELD_COMPONENT_TYPES = ['radio', 'select', 'cascader', 'tree-select'];

function isTreeFieldCandidate(column) {
  return column
    && column.isQuery === 1
    && TREE_FIELD_COMPONENT_TYPES.includes(column.componentType);
}

function inferTreeFieldFromModel(columns) {
  if (!Array.isArray(columns)) {
    return null;
  }
  const treeCol = columns.find((c) => isTreeFieldCandidate(c));
  return treeCol?.columnName || null;
}

function resolveAgentListSpec({ queryFields, listFields, treeField }, columns) {
  const resolvedTreeField = treeField || inferTreeFieldFromModel(columns);
  const resolvedQueryFields = Array.isArray(queryFields) ? [...queryFields] : [];
  if (resolvedTreeField) {
    const idx = resolvedQueryFields.indexOf(resolvedTreeField);
    if (idx >= 0) {
      resolvedQueryFields.splice(idx, 1);
    }
  }
  return {
    queryFields: resolvedQueryFields,
    listFields: Array.isArray(listFields) ? listFields : [],
    treeField: resolvedTreeField
  };
}

/**
 * 一键转换 Agent 专用：pc-list-agent.js，显式 queryFields / listFields / treeField。
 */
export async function generateAgentListSfc(payload) {
  const { table, columns, queryFields, listFields, treeField } = payload || {};
  if (!table || !Array.isArray(columns)) {
    throw new Error('Missing table or columns');
  }
  const { buildAgentListSfcTemplate, buildAgentListSfcFromModelColumns } = await loadPcListAgentModule();
  const spec = resolveAgentListSpec({ queryFields, listFields, treeField }, columns);
  const hasExplicitSpec =
    spec.queryFields.length > 0
    || spec.listFields.length > 0
    || !!spec.treeField;
  const sfc = hasExplicitSpec
    ? buildAgentListSfcTemplate(table, columns, spec)
    : buildAgentListSfcFromModelColumns(table, columns);
  return splitSfc(sfc);
}

/**
 * 列表页 SFC 生成：主路径统一走 pc-list-agent.js；子表精简模板仍用 pc-list.js。
 */
export async function generateListSfc(payload) {
  const { table, columns, fullList, agentMode, subTableMode } = payload || {};
  if (!table || !Array.isArray(columns)) {
    throw new Error('Missing table or columns');
  }
  const { isSubTableModel, buildSubListSfcTemplate } = await loadPcListModule();
  const useSubTemplate = subTableMode || (!fullList && !agentMode && isSubTableModel(columns, table.tableName));
  if (useSubTemplate) {
    const sfc = buildSubListSfcTemplate(table, columns);
    return splitSfc(sfc);
  }
  return generateAgentListSfc(payload);
}

/**
 * 表单页内嵌子表：强制走 pc-list.js 子表 SFC（table-only + 子表 Script）。
 */
export async function generateSubTableSfc(payload) {
  return generateListSfc({ ...payload, subTableMode: true, fullList: false, agentMode: false });
}
