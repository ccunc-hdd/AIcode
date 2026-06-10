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

/**
 * 一键转换 Agent 专用：pc-list-agent.js，显式 queryFields / listFields / treeField。
 */
export async function generateAgentListSfc(payload) {
  const { table, columns, queryFields, listFields, treeField } = payload || {};
  if (!table || !Array.isArray(columns)) {
    throw new Error('Missing table or columns');
  }
  const { buildAgentListSfcTemplate } = await loadPcListAgentModule();
  const sfc = buildAgentListSfcTemplate(table, columns, { queryFields, listFields, treeField });
  return splitSfc(sfc);
}

/**
 * 模型设计器默认路径：pc-list.js，依赖 isQuery / isList。
 */
export async function generateListSfc(payload) {
  const { table, columns, fullList, agentMode } = payload || {};
  if (agentMode || payload?.queryFields || payload?.listFields) {
    return generateAgentListSfc(payload);
  }
  if (!table || !Array.isArray(columns)) {
    throw new Error('Missing table or columns');
  }
  const { buildListSfcTemplate, buildSubListSfcTemplate, isSubTableModel } = await loadPcListModule();
  const useSubTemplate = !fullList && isSubTableModel(columns, table.tableName);
  const sfc = useSubTemplate
    ? buildSubListSfcTemplate(table, columns)
    : buildListSfcTemplate(table, columns);
  return splitSfc(sfc);
}
