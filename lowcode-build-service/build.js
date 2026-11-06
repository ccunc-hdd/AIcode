const fs = require('fs');
const path = require('path');
const { repairVueSourceMultilineStringLiterals } = require('./vue-script-sanitize');
const { build } = require('vite');
const { execSync } = require('child_process');
const {
  getDefaultOutputDir,
  resolveBuildPaths,
  readArtifactIndex,
  writeArtifactIndex,
  checkArtifactIdempotency,
  atomicPublishDir,
  createHashConflictError,
  buildModulePath,
  deleteArtifactById,
  validateArtifactId,
  validateSourceHash,
} = require('./artifact.js');

function extractMissingPackages(vueSource) {
  const packages = new Set();
  const allowed = [
    'vue', 'vue-router', 'echarts', 'vant', 'element-plus',
    '@element-plus/icons-vue', 'vuedraggable', 'chart.js/auto', 'chart.js', 'vue-echarts',
    '@antv/x6',
    '@vueuse/core', '@vueuse/head', '@unhead/vue'
  ];

  const addPackage = (moduleName) => {
    if (!moduleName) return;
    if (moduleName.startsWith('.') || moduleName.startsWith('/') || moduleName.startsWith('@/')) {
      return;
    }
    if (allowed.includes(moduleName)) {
      return;
    }
    let pkgName = moduleName.startsWith('@') ? moduleName.split('/').slice(0, 2).join('/') : moduleName.split('/')[0];
    packages.add(pkgName);
  };

  // 1. Static imports: import ... from 'pkg' or import 'pkg'
  const importRegex = /import\s+(?:[\w\s{},*]+\s+from\s+)?['"]([^'"]+)['"]/g;
  let match;
  while ((match = importRegex.exec(vueSource)) !== null) {
    addPackage(match[1]);
  }

  // 2. Dynamic imports: import('pkg')
  const dynamicImportRegex = /import\s*\(\s*['"]([^'"]+)['"]\s*\)/g;
  while ((match = dynamicImportRegex.exec(vueSource)) !== null) {
    addPackage(match[1]);
  }

  // 3. CommonJS require: require('pkg')
  const requireRegex = /require\s*\(\s*['"]([^'"]+)['"]\s*\)/g;
  while ((match = requireRegex.exec(vueSource)) !== null) {
    addPackage(match[1]);
  }

  return Array.from(packages);
}

/**
 * 读取 build-service 自身 package.json 中声明的依赖版本，供自动安装钉版本。
 * 避免 `npm install @fullcalendar/vue3` 拉到 v7，而 daygrid 仍为 v6 导致
 * Missing "./index.js" specifier in "@fullcalendar/core"。
 */
function loadServiceDependencyPins() {
  try {
    const pkgJson = require(path.join(__dirname, 'package.json'));
    return { ...(pkgJson.dependencies || {}), ...(pkgJson.devDependencies || {}) };
  } catch (_) {
    return {};
  }
}

function isPackageResolvableFromService(pkgName) {
  try {
    require.resolve(pkgName, { paths: [__dirname] });
    return true;
  } catch (_) {
    return false;
  }
}

function toInstallSpec(pkgName, pins) {
  const range = pins && pins[pkgName];
  if (!range) {
    return pkgName;
  }
  // Windows cmd 中 ^ 是转义符；钉确切版本，避免 ^6 被吃掉或拉到跨 major
  const exact = String(range).replace(/^[\^~]/, '');
  return `${pkgName}@${exact}`;
}

/** FullCalendar 插件族必须同 major；缺一或混装会导致 core/index.js 解析失败 */
const FULLCALENDAR_FAMILY = [
  '@fullcalendar/core',
  '@fullcalendar/daygrid',
  '@fullcalendar/timegrid',
  '@fullcalendar/interaction',
  '@fullcalendar/vue3',
];

/**
 * 将 element-plus 具名导入改写为惰性代理，避免页面求值时 window.ElementPlus 尚未挂载。
 * @param {string} importsCsv 如 "ElMessage, ElMessageBox as Box"
 * @returns {string}
 */
function rewriteElementPlusNamedImports(importsCsv) {
  const names = String(importsCsv || '').split(',').map(s => s.trim()).filter(Boolean);
  return names.map((raw) => {
    const parts = raw.split(/\s+as\s+/);
    const exportName = parts[0].trim();
    const localName = (parts[1] || parts[0]).trim();
    return `const ${localName} = new Proxy(function(){}, {`
      + ` apply(_t,_this,args){ const fn=(window.ElementPlus||{})[${JSON.stringify(exportName)}]; if(typeof fn==='function') return fn(...args); console.error('[lowcode] window.ElementPlus.${exportName} 未注入'); },`
      + ` get(_t,prop){ const api=(window.ElementPlus||{})[${JSON.stringify(exportName)}]; const v=api&&api[prop]; return typeof v==='function'?v.bind(api):v; }`
      + ` });`;
  }).join('\n') + '\n';
}

/**
 * 扫描并改写每个 <el-upload ...> 开标签（引号内的 >、=> 不算标签结束）。
 * 旧正则 [^>]* 会在 :ref="(el) => { ... }" 的 => 处截断，注入 :headers 后产物非法。
 * @param {string} source
 * @param {(openTag: string) => string} mapper 收到完整开标签（含 <el-upload 与结尾 > 或 />），返回替换文本
 */
function mapElUploadOpenTags(source, mapper) {
  if (!source || typeof mapper !== 'function') return source;
  let out = '';
  let i = 0;
  const lower = source.toLowerCase();
  while (i < source.length) {
    const idx = lower.indexOf('<el-upload', i);
    if (idx === -1) {
      out += source.slice(i);
      break;
    }
    out += source.slice(i, idx);
    let j = idx + '<el-upload'.length;
    let quote = null;
    while (j < source.length) {
      const ch = source[j];
      if (quote) {
        if (ch === quote) quote = null;
        j += 1;
        continue;
      }
      if (ch === '"' || ch === "'") {
        quote = ch;
        j += 1;
        continue;
      }
      if (ch === '>') {
        j += 1;
        break;
      }
      j += 1;
    }
    const openTag = source.slice(idx, j);
    out += mapper(openTag);
    i = j;
  }
  return out;
}

/**
 * Transform vue source code to replace host-app imports with global variable references.
 */
function transformVueSource(vueSource, installedPkgs = []) {
  let transformed = repairVueSourceMultilineStringLiterals(vueSource);

  // LcTodoList 等解包后会留下 import.meta.glob('../../../**/*.vue')。
  // 在 workspace/<app>/<page>/ 下 ../../../ 指向整个 lowcode-build-service，
  // Vite 会扫入其它页面产物（含 FullCalendar v6/v7 混装），触发
  // Missing "./index.js" specifier in "@fullcalendar/core"。
  // 远程构建审批表单已走 @/views mock，glob 在此无意义，置为空映射。
  transformed = transformed.replace(
    /import\.meta\.glob\s*\(\s*(['"])[^'"]*\1\s*(?:,\s*\{[\s\S]*?\})?\s*\)/g,
    '(/* lowcode-build: import.meta.glob neutralized */ {})'
  );

  // 最早改写：解包遗留的 ./DynamicRenderer.vue 等相对路径在工作区无法解析
  transformed = transformed.replace(
    /import\s+(\w+)\s+from\s+['"]\.\.?\/[^'"]+\.vue['"];?\s*/g,
    'const $1 = window.$1 || (window.__HC_VUE__ ? window.__HC_VUE__.resolveComponent("$1") : "$1");\n'
  );
  transformed = transformed.replace(
    /from\s+(['"])\.\.?\/([^'"]+\.vue)\1/g,
    (_, q, p) => {
      const base = path.posix.basename(String(p).replace(/\\/g, '/'));
      return `from ${q}@/components/lowCode/${base}${q}`;
    }
  );

  // 🌟 核心鲁棒性增强：自动合并并去重 Vue 核心依赖的重复 import 语句，防止 Vite 在编译 SFC 时抛出 "already been declared" 语法错误
  transformed = (function (source) {
    const vueImportRegex = /import\s*\{\s*([^}]+)\s*\}\s*from\s*['"]vue['"];?/g;
    const importedNames = new Set();
    const importSpecs = [];
    let match;
    let matchesCount = 0;
    while ((match = vueImportRegex.exec(source)) !== null) {
      matchesCount++;
      const content = match[1];
      const parts = content.split(',');
      parts.forEach(part => {
        const trimmed = part.trim();
        if (trimmed) {
          let key = trimmed;
          if (trimmed.includes(' as ')) {
            key = trimmed.split(' as ')[1].trim();
          }
          if (!importedNames.has(key)) {
            importedNames.add(key);
            importSpecs.push(trimmed);
          }
        }
      });
    }
    if (matchesCount > 1 && importSpecs.length > 0) {
      source = source.replace(vueImportRegex, '');
      const scriptSetupRegex = /(<script\s+setup[^>]*>)/;
      if (scriptSetupRegex.test(source)) {
        const mergedImport = `\nimport { ${importSpecs.join(', ')} } from 'vue';\n`;
        source = source.replace(scriptSetupRegex, '$1' + mergedImport);
      }
    }
    return source;
  })(transformed);

  // 脚本使用了 Vue API 但未 import 时自动补全（常见于 AI 按「全局符号无需 import」生成的 onUnmounted 等）
  // 须在后续注入 uploadHeaders/recordId/formMode 等依赖 computed/ref 的 helper 之后再跑一遍
  const ensureVueApiImports = (source) => {
    const vueApis = [
      'computed', 'ref', 'reactive',
      'onUnmounted', 'onBeforeUnmount', 'onBeforeMount', 'watch', 'watchEffect', 'nextTick', 'onMounted'
    ];
    const isImported = (api) => {
      const vueImportRegex = /import\s*\{\s*([^}]+)\s*\}\s*from\s*['"]vue['"];?/g;
      let match;
      while ((match = vueImportRegex.exec(source)) !== null) {
        for (const item of match[1].split(',')) {
          const trimmed = item.trim();
          if (!trimmed) continue;
          const localName = trimmed.includes(' as ') ? trimmed.split(' as ')[1].trim() : trimmed;
          if (localName === api) return true;
        }
      }
      return false;
    };
    const needed = vueApis.filter(api => new RegExp('\\b' + api + '\\s*\\(').test(source) && !isImported(api));
    if (needed.length === 0) return source;
    const vueImportRegex = /import\s*\{\s*([^}]+)\s*\}\s*from\s*['"]vue['"];?/;
    const match = source.match(vueImportRegex);
    if (match) {
      const existing = match[1].split(',').map(s => s.trim()).filter(Boolean);
      const merged = [...existing];
      needed.forEach(api => {
        if (!merged.some(item => item === api || item.endsWith(' as ' + api))) {
          merged.push(api);
        }
      });
      console.log('[BUILD] Auto-injected missing Vue imports: ' + needed.join(', '));
      return source.replace(vueImportRegex, `import { ${merged.join(', ')} } from 'vue';`);
    }
    const scriptSetupRegex = /(<script\s+setup[^>]*>)/;
    if (scriptSetupRegex.test(source)) {
      console.log('[BUILD] Auto-injected missing Vue imports: ' + needed.join(', '));
      return source.replace(scriptSetupRegex, `$1\nimport { ${needed.join(', ')} } from 'vue';\n`);
    }
    return source;
  };
  transformed = ensureVueApiImports(transformed);

  // Prepend a console override safeguard to prevent buggy third-party logging tools (like vConsole)
  // from throwing "Cannot convert object to primitive value" when Vue 3 logs warnings/errors.
  const consoleSafeguard = `\n// --- Browser Console & Prototype Safeguards ---
(function() {
  // Safeguard v-charts Vue 2 properties in Vue 3
  if (typeof Object !== 'undefined' && !Object.prototype.hasOwnProperty('_watchers')) {
    try {
      Object.defineProperty(Object.prototype, '_watchers', {
        get() { return []; },
        configurable: true
      });
    } catch (e) {}
  }

  const patchConsole = (method) => {
    const original = console[method];
    if (!original) return;
    console[method] = function(...args) {
      const safeArgs = args.map(arg => {
        if (arg && typeof arg === 'object') {
          try {
            String(arg);
            return arg;
          } catch (e) {
            return '[Unconvertible Object]';
          }
        }
        return arg;
      });
      try {
        original.apply(console, safeArgs);
      } catch (err) {}
    };
  };
  patchConsole('warn');
  patchConsole('error');
})();\n`;

  const scriptSetupRegex = /(<script\s+setup[^>]*>)/;
  if (scriptSetupRegex.test(transformed)) {
    transformed = transformed.replace(scriptSetupRegex, (match) => match + consoleSafeguard);
  }

  // file-upload 组件内部会拼接 BASE_API，getUploadAction 只返回相对路径；原生 el-upload 模板须自行加 __HC_BASE_API__
  const uploadActionOnly = "\nconst getUploadAction = (tName) => `/lowCode/file/upload/${tName}`;\n";
  const uploadHeadersOnly = "\nconst getToken = () => { const m = document.cookie.match(/Admin-Token=([^;]+)/); return m ? decodeURIComponent(m[1]) : ((window.__HC_STORES__ && window.__HC_STORES__.user && window.__HC_STORES__.user.token) || ''); };\nconst uploadHeaders = computed(() => { const h = { Authorization: 'Bearer ' + getToken(), Accept: 'application/json' }; const appId = sessionStorage.getItem('App-Id'); if (appId) h['X-App-Id'] = appId; return h; });\n";
  const uploadHelperFull = uploadHeadersOnly + uploadActionOnly;

  const injectUploadHelper = (helper) => {
    const routerAnchor = /(const\s+router\s*=\s*useRouter\(\);\s*\n)/;
    if (routerAnchor.test(transformed)) {
      transformed = transformed.replace(routerAnchor, `$1${helper}`);
    } else if (scriptSetupRegex.test(transformed)) {
      transformed = transformed.replace(scriptSetupRegex, `$1${helper}`);
    } else {
      transformed += helper;
    }
  };

  const hasUploadActionDef = /^[ \t]*(?:const\s+getUploadAction\s*=\s*(?:async\s*)?\([^)]*\)\s*=>|(?:async\s+)?function\s+getUploadAction\s*\()/m.test(transformed);
  const hasUploadHeadersDef = /^[ \t]*const\s+uploadHeaders\s*=/m.test(transformed);
  const hasElUpload = /<el-upload\b/i.test(transformed);
  const needsUploadAction = /getUploadAction\s*\(/.test(transformed);

  if (needsUploadAction && !hasUploadActionDef && hasElUpload && !hasUploadHeadersDef) {
    injectUploadHelper(uploadHelperFull);
    console.log('[BUILD] Auto-injected getUploadAction + uploadHeaders helpers');
  } else {
    if (hasElUpload && !hasUploadHeadersDef) {
      injectUploadHelper(uploadHeadersOnly);
      console.log('[BUILD] Auto-injected uploadHeaders helper');
    }
    if (needsUploadAction && !hasUploadActionDef) {
      injectUploadHelper(uploadActionOnly);
      console.log('[BUILD] Auto-injected getUploadAction helper');
    }
  }
  if (hasUploadActionDef) {
    transformed = transformed.replace(
      /(const\s+getUploadAction\s*=\s*(?:async\s*)?\([^)]*\)\s*=>\s*)(?:\(window\.__HC_BASE_API__\s*\|\|\s*''\)\s*\+\s*)?`(\/lowCode\/file\/upload\/\$\{tName\})`/g,
      "$1`$2`"
    );
  }

  // 为原生 el-upload 补全 :headers；附件上传的 :action 须含 __HC_BASE_API__（由转换阶段写入模板）
  // 须尊重引号内的 =>（runtime 解包 :ref="(el) => { inst.uploadRef = el }"），不可用 [^>]*
  if (hasElUpload) {
    transformed = mapElUploadOpenTags(transformed, (openTag) => {
      const m = openTag.match(/^(<el-upload\b)([\s\S]*?)(\/?>)$/i);
      if (!m) return openTag;
      let attrs = m[2];
      const closing = m[3];
      if (!/:headers\b/.test(attrs) && !/\sheaders\s*=/.test(attrs)) {
        attrs += ' :headers="uploadHeaders"';
      }
      if (!attrs.includes('importUploadUrl') && !attrs.includes('handleImport')
          && attrs.includes('getUploadAction(') && !attrs.includes('__HC_BASE_API__')) {
        attrs = attrs.replace(
          /:action\s*=\s*"getUploadAction\('([^']+)'\)"/,
          ':action="(window.__HC_BASE_API__ || \'\') + getUploadAction(\'$1\')"'
        );
      }
      return `${m[1]}${attrs}${closing}`;
    });
  }

  // recordId / formMode 兜底：watch 引用了 recordId 但未声明时避免 ReferenceError
  const hasRecordIdDef = /^[ \t]*const\s+recordId\s*=/m.test(transformed);
  const hasFormModeDef = /^[ \t]*const\s+formMode\s*=/m.test(transformed);
  const usesRecordId = /\brecordId\b/.test(transformed);
  const usesFormMode = /\bformMode\b/.test(transformed);
  const injectAfterRouter = (block) => {
    const routerAnchor = /(const\s+router\s*=\s*useRouter\(\);\s*\n)/;
    if (routerAnchor.test(transformed)) {
      transformed = transformed.replace(routerAnchor, `$1${block}`);
      return true;
    }
    const routeAnchor = /(const\s+route\s*=\s*useRoute\(\);\s*\n)/;
    if (routeAnchor.test(transformed)) {
      transformed = transformed.replace(routeAnchor, `$1${block}`);
      return true;
    }
    return false;
  };
  if (usesRecordId && !hasRecordIdDef) {
    let recordBlock = '';
    if (!/^[ \t]*const\s+props\s*=/m.test(transformed)) {
      recordBlock += "const props = typeof __props !== 'undefined' ? __props : {};\n";
    }
    recordBlock += "const recordId = computed(() => props.id || route.query.id || route.params.id || '');\n";
    if (injectAfterRouter(recordBlock)) {
      console.log('[BUILD] Auto-injected recordId helper');
    }
  }
  if (usesFormMode && !hasFormModeDef) {
    const formModeBlock = "const formMode = computed(() => {\n"
      + "  let m = (props.mode || route.query.mode || route.params.mode || '').toString().toLowerCase().trim();\n"
      + "  if (['edit', 'update', 'modify'].includes(m)) return 'update';\n"
      + "  if (['add', 'create', 'new'].includes(m)) return 'add';\n"
      + "  if (['copy', 'clone'].includes(m)) return 'copy';\n"
      + "  if (['view', 'detail', 'read'].includes(m)) return 'view';\n"
      + "  return recordId.value ? 'view' : 'add';\n"
      + "});\n";
    if (injectAfterRouter(formModeBlock)) {
      console.log('[BUILD] Auto-injected formMode helper');
    }
  }

  // 工作门户：AI 常混用 currentStage，平台统一为 activeStage 并补全 ref
  const isPortalStagePage = /stage-nav-cards|switchStage|handleStageChange/.test(transformed)
    || (/\bstageList\b/.test(transformed) && /\b(?:activeStage|currentStage)\b/.test(transformed));
  const hasActiveStageDef = /^[ \t]*const\s+activeStage\s*=/m.test(transformed);
  // 仅当页面尚未定义 activeStage 时才做归一化：
  // 若页面已定义 const activeStage，说明它已采用平台规范命名，此时的 currentStage
  // 往往是语义不同的其它标识符（例如生成器中的辅助函数名），强行全局改名会与已有
  // activeStage 撞名，导致 Vue 编译失败（Identifier 'activeStage' has already been declared）
  if (isPortalStagePage && !hasActiveStageDef && /\bcurrentStage\b/.test(transformed)) {
    transformed = transformed.replace(/\bcurrentStage\b/g, 'activeStage');
    console.log('[BUILD] Normalized currentStage -> activeStage');
  }
  const usesActiveStage = /\bactiveStage\b/.test(transformed);
  if (isPortalStagePage && usesActiveStage && !hasActiveStageDef) {
    const stageKeyMatch = transformed.match(/activeStage\s*===\s*['"]([^'"]+)['"]/);
    const defaultKey = stageKeyMatch ? stageKeyMatch[1] : 'basic';
    const stageBlock = `const activeStage = ref('${defaultKey}');\n`;
    if (injectAfterRouter(stageBlock)) {
      console.log('[BUILD] Auto-injected activeStage helper');
    } else if (scriptSetupRegex.test(transformed)) {
      transformed = transformed.replace(scriptSetupRegex, `$1${stageBlock}`);
      console.log('[BUILD] Auto-injected activeStage helper');
    }
  }

  // uploadHeaders / recordId / formMode / activeStage 注入后可能新增 computed/ref 用法，再补一次 import
  transformed = ensureVueApiImports(transformed);

  // 移除错误的 loadDeptTreeOptions 调用（函数不存在会导致 onMounted 中断）
  if (/loadDeptTreeOptions\s*\(/.test(transformed) && !/^[ \t]*const\s+loadDeptTreeOptions\s*=/m.test(transformed)) {
    transformed = transformed.replace(/await\s+loadDeptTreeOptions\(\)\s*;\s*/g, '');
    console.log('[BUILD] Removed orphan loadDeptTreeOptions() call');
  }

  // dynamic-renderer 须传 id 而非 data-id，否则弹窗详情页收不到 props.id
  if (/<dynamic-renderer\b/i.test(transformed) || /dynamic_renderer/i.test(transformed)) {
    transformed = transformed.replace(/"data-id":/g, 'id:');
    transformed = transformed.replace(/:data-id="/g, ':id="');
  }
  // 详情页 onMounted 须从 props.id 读取主键（弹窗模式）
  if (/\bgetDetail\b/.test(transformed)) {
    transformed = transformed.replace(
      /const id = route\.params\.id \|\| route\.query\.id \|\| ''/g,
      "const id = (typeof props !== 'undefined' && props.id) || route.params.id || route.query.id || ''"
    );
  }

  // 详情页查看模式：form/itemForm 输入控件注入 disabled（AI 模板常缺失）
  if (/\bformMode\b/.test(transformed) && /modelValue:\s*(?:form|itemForm)\./.test(transformed)) {
    transformed = transformed.replace(
      /(modelValue: (?:form|itemForm)\.[a-zA-Z0-9_]+,)\n(\s+)(?!disabled:)/g,
      "$1\n$2disabled: formMode.value === 'view',\n$2"
    );
    transformed = transformed.replace(
      /disabled: formMode\.value === 'view',([\s\S]*?\}, null, 8 \/\* PROPS \*\/, \[)([^\]]*)(\]\))/g,
      (m, mid, props, end) => (props.includes('"disabled"') ? m : m.replace(`[${props}]`, `[${props}, "disabled"]`))
    );
    console.log('[BUILD] Injected form view-mode disabled bindings');
  }

  // 列表页误注入的 recordId watch（无 getDetail/loadDetail）会导致 ReferenceError
  if (!/\bgetDetail\b/.test(transformed) && !/\bloadDetail\b/.test(transformed)) {
    const orphanWatch = /\nwatch\(\(\) => \[recordId\.value, formMode\.value\],[\s\S]*?\}, \{ immediate: true \}\);\s*/;
    if (orphanWatch.test(transformed)) {
      transformed = transformed.replace(orphanWatch, '\n');
      console.log('[BUILD] Removed orphan recordId watch from list page');
    }
  }

  // A. Scan for all require(...) calls in the vueSource and shim them with ESM equivalents
  const requireRegex = /require\s*\(\s*['"]([^'"]+)['"]\s*\)/g;
  const requiredPkgs = new Set();
  let rMatch;
  while ((rMatch = requireRegex.exec(vueSource)) !== null) {
    requiredPkgs.add(rMatch[1]);
  }

  if (requiredPkgs.size > 0) {
    let importsCode = '\n// --- Auto-generated require shims by Compiler ---\n';
    let shimMapEntries = [];

    requiredPkgs.forEach(pkg => {
      const safeNameAll = '__req_all_' + pkg.replace(/[^a-zA-Z0-9_$]/g, '_');

      if (pkg.endsWith('.css')) {
        importsCode += `import '${pkg}';\n`;
        shimMapEntries.push(`'${pkg}': {}`);
      } else {
        importsCode += `import * as ${safeNameAll} from '${pkg}';\n`;
        shimMapEntries.push(`'${pkg}': ${safeNameAll}`);
      }
    });

    importsCode += `const require = (name) => {
            const map = {
                ${shimMapEntries.join(',\n                ')}
            };
            if (name in map) {
                const mod = map[name];
                // If it's a fallback mock function, throw to let try-catch identify it as uninstalled
                if (typeof mod === 'function') {
                    throw new Error('Module fallback mocked: ' + name);
                }
                return mod;
            }
            throw new Error('Module not found: ' + name);
        };\n// ----------------------------------------\n`;

    // Inject shims inside the <script setup> block
    const scriptSetupRegex = /(<script\s+setup[^>]*>)/;
    if (scriptSetupRegex.test(transformed)) {
      transformed = transformed.replace(scriptSetupRegex, `$1${importsCode}`);
    }
  }

  // 将所有 import 提升到 <script setup> 顶部，避免构建时 import→const 后出现 TDZ（request 未初始化）
  // 注意：支持多行 import（大括号换行写法），否则单行正则只取第一行会破坏 import 结构
  transformed = (function hoistImportStatements(source) {
    // 匹配完整的 import 语句：支持单行 `import X from 'y'` 和多行 `import {\n  X\n} from 'y'`
    const importBlockRegex = /^[ \t]*import\s+[\s\S]*?from\s+['"][^'"]+['"];?[ \t]*\r?\n?/gm;
    const imports = [];
    const seen = new Set();
    let im;
    while ((im = importBlockRegex.exec(source)) !== null) {
      const block = im[0].trim();
      if (!seen.has(block)) {
        seen.add(block);
        imports.push(block);
      }
    }
    if (imports.length === 0) {
      return source;
    }
    const body = source.replace(importBlockRegex, '');
    const importBlock = imports.join('\n') + '\n';
    const scriptSetupRegex = /(<script\s+setup[^>]*>)/i;
    if (scriptSetupRegex.test(body)) {
      return body.replace(scriptSetupRegex, (match) => match + '\n' + importBlock);
    }
    return importBlock + body;
  })(transformed);

  // 1. Handle Store imports: @/store/modules/xxx, @/store/xxx, @/stores/xxx
  // Supports both default and named imports
  transformed = transformed.replace(
    /import\s+(?:(\w+)|\{([^}]+)\})\s+from\s+['"]@\/stores?(\/modules)?\/(\w+)['"];?\s*/g,
    (match, defaultName, namedImports, isModules, moduleName) => {
      const localNames = [];
      if (defaultName) localNames.push(defaultName.trim());
      if (namedImports) {
        namedImports.split(',').forEach(s => {
          const name = s.trim();
          if (name) {
            const localName = name.includes(' as ') ? name.split(' as ')[1].trim() : name;
            localNames.push(localName);
          }
        });
      }

      return localNames.map(localName => {
        return `const ${localName} = () => (window.__HC_STORES__ && window.__HC_STORES__["${moduleName}"]) || { 
                    actions: {}, 
                    state: () => ({}),
                    getCategoryTree: () => Promise.resolve([]),
                    getDictAsync: () => Promise.resolve([])
                };\n`;
      }).join('');
    }
  );

  // 2. Replace: import request from '@/utils/request'
  // 以及合并写法: import request, { download } from '@/utils/request'
  transformed = transformed.replace(
    /import\s+(\w+)\s*,\s*\{([^}]+)\}\s+from\s+['"]@\/utils\/request['"];?\s*/g,
    (match, defaultName, namedImports) => {
      const req = `const ${defaultName} = (window.__HC_REQUEST__ || function(){ return Promise.reject(new Error("request not injected")); });\n`;
      const named = namedImports.split(',').map(s => s.trim()).filter(Boolean).map(name => {
        const localName = name.includes(' as ') ? name.split(' as ')[1].trim() : name;
        if (localName === 'download') {
          return `const download = window.__HC_DOWNLOAD__ || function(){ console.error('[lowcode] window.__HC_DOWNLOAD__ 未注入，导出/下载不可用'); };\n`;
        }
        return `const ${localName} = window.__HC_REQUEST__;\n`;
      }).join('');
      return req + named;
    }
  );
  transformed = transformed.replace(
    /import\s+(\w+)\s+from\s+['"]@\/utils\/request['"];?\s*/g,
    'const $1 = (window.__HC_REQUEST__ || function(){ return Promise.reject(new Error("request not injected")); });\n'
  );

  // 2.1 Replace import.meta.env.VITE_APP_BASE_API — remote modules cannot access Vite env at build time
  transformed = transformed.replace(
    /import\.meta\.env\.VITE_APP_BASE_API/g,
    '(window.__HC_BASE_API__ || \'\')'
  );
  // 3. Handle: import { ... } from '@/utils/request'
  transformed = transformed.replace(
    /import\s+\{([^}]+)\}\s+from\s+['"]@\/utils\/request['"];?\s*/g,
    (match, imports) => {
      const names = imports.split(',').map(s => s.trim());
      return names.map(name => {
        const localName = name.includes(' as ') ? name.split(' as ')[1].trim() : name;
        if (localName === 'download') {
          return `const download = window.__HC_DOWNLOAD__ || function(){ console.error('[lowcode] window.__HC_DOWNLOAD__ 未注入，导出/下载不可用'); };`;
        }
        return `const ${localName} = window.__HC_REQUEST__;`;
      }).join('\n') + '\n';
    }
  );

  // 4. Handle: import { getToken } from '@/utils/auth'
  // Broaden regex to handle optional spaces, semicolons, and named imports more flexibly
  transformed = transformed.replace(
    /import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]@\/utils\/auth['"];?\s*/g,
    (match, imports) => {
      const names = imports.split(',').map(s => s.trim());
      return names.map(name => {
        const localName = name.includes(' as ') ? name.split(' as ')[1].trim() : name;
        if (localName === 'getToken') {
          return `const getToken = () => { const m = document.cookie.match(/Admin-Token=([^;]+)/); return m ? m[1] : (sessionStorage.getItem("Admin-Token") || ""); };\n`;
        }
        return `const ${localName} = () => "";\n`;
      }).join('');
    }
  );

  // 5. Handle: import { getLcData } from '@/api/lc/dataService'
  transformed = transformed.replace(
    /import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]@\/api\/lc\/dataService['"];?\s*/g,
    (match, imports) => {
      const names = imports.split(',').map(s => s.trim());
      return names.map(name => {
        const localName = name.includes(' as ') ? name.split(' as ')[1].trim() : name;
        return `const ${localName} = window.getLcData || function(){ return Promise.reject(new Error("getLcData not injected")); };\n`;
      }).join('');
    }
  );

  // 5.1 Handle: import { getCustomDetailPage } from '@/api/lowCode/dynamicPage'
  // 解包后 LcList 会带上该 import；远程构建无 @/api，需 mock 为 request 调用
  transformed = transformed.replace(
    /import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]@\/api\/lowCode\/dynamicPage['"];?\s*/g,
    (match, imports) => {
      const names = imports.split(',').map(s => s.trim()).filter(Boolean);
      return names.map(name => {
        const localName = name.includes(' as ') ? name.split(' as ')[1].trim() : name;
        if (localName === 'getCustomDetailPage') {
          return `const getCustomDetailPage = (params) => (window.__HC_REQUEST__ || (() => Promise.resolve({ code: 200, data: null })))({ url: '/api/lowcode/page/customDetailPage', method: 'get', params });\n`;
        }
        return `const ${localName} = () => Promise.resolve({ code: 200, data: null });\n`;
      }).join('');
    }
  );

  // 5.2 Handle: import { getRelateFields } from '@/api/lowCode/model'
  // 解包后 LcRelateFormList 会带上该 import；远程构建无 @/api，需映射为 request 调用
  transformed = transformed.replace(
    /import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]@\/api\/lowCode\/model['"];?\s*/g,
    (match, imports) => {
      const names = imports.split(',').map(s => s.trim()).filter(Boolean);
      return names.map(name => {
        const localName = name.includes(' as ') ? name.split(' as ')[1].trim() : name;
        if (localName === 'getRelateFields') {
          return `const getRelateFields = (tableName) => { const tn = String(tableName || '').trim(); if (!tn) return Promise.resolve({ code: 200, data: [] }); return (window.__HC_REQUEST__ || function(){ return Promise.reject(new Error(\"request not injected\")); })({ url: \`/lowCode/data/\${tn}/relate-fields\`, method: 'get' }); };\n`;
        }
        return `const ${localName} = () => Promise.resolve({ code: 200, data: null });\n`;
      }).join('');
    }
  );

  // 5.3 Handle: import * as messageApi from '@/api/system/message'
  // 解包后 LcMessageList 会带上该 import；FINAL FALLBACK 会注释掉 @/ 导致 messageApi is not defined
  const hcReq = `(window.__HC_REQUEST__ || function(){ return Promise.reject(new Error("request not injected")); })`;
  transformed = transformed.replace(
    /import\s+\*\s+as\s+(\w+)\s+from\s+['"]@\/api\/system\/message['"];?\s*/g,
    (match, localName) => `const ${localName} = {\n`
      + `  listInbox: (params) => ${hcReq}({ url: '/system/message/inbox', method: 'get', params }),\n`
      + `  markAsRead: (ids) => ${hcReq}({ url: '/system/message/markRead', method: 'post', params: { ids } }),\n`
      + `  markAllRead: () => ${hcReq}({ url: '/system/message/markAllRead', method: 'post' }),\n`
      + `};\n`
  );

  // 5.4 Handle: import * as flowApi from '@/api/flow/execute'（LcTodoList）
  transformed = transformed.replace(
    /import\s+\*\s+as\s+(\w+)\s+from\s+['"]@\/api\/flow\/execute['"];?\s*/g,
    (match, localName) => `const ${localName} = {\n`
      + `  toDoPage: (params) => ${hcReq}({ url: '/flow/execute/toDoPage', method: 'get', params }),\n`
      + `  getTaskById: (taskId) => ${hcReq}({ url: '/flow/execute/getTaskById/' + taskId, method: 'get' }),\n`
      + `  interactiveType: (taskId, assigneePermission, operatorType) => ${hcReq}({ url: '/flow/execute/interactiveType', method: 'post', params: { taskId, addHandlers: assigneePermission, operatorType } }),\n`
      + `};\n`
  );

  // 5.5 Handle: import { active, unActive, ... } from '@/api/flow/execute'
  transformed = transformed.replace(
    /import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]@\/api\/flow\/execute['"];?\s*/g,
    (match, imports) => {
      const names = imports.split(',').map(s => s.trim()).filter(Boolean);
      return names.map(name => {
        const localName = name.includes(' as ') ? name.split(' as ')[1].trim() : name;
        if (localName === 'active') {
          return `const active = (instanceId) => ${hcReq}({ url: '/flow/execute/active/' + instanceId, method: 'get' });\n`;
        }
        if (localName === 'unActive') {
          return `const unActive = (instanceId) => ${hcReq}({ url: '/flow/execute/unActive/' + instanceId, method: 'get' });\n`;
        }
        return `const ${localName} = () => Promise.resolve({ code: 200, data: null });\n`;
      }).join('');
    }
  );

  // 5.6 Handle: import { getInfo, login, logout } from '@/api/login'
  // 远程构建无 @/api；FINAL FALLBACK 会注释掉 import 导致 getInfo is not defined
  transformed = transformed.replace(
    /import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]@\/api\/login['"];?\s*/g,
    (match, imports) => {
      const names = imports.split(',').map(s => s.trim()).filter(Boolean);
      return names.map(name => {
        const localName = name.includes(' as ') ? name.split(' as ')[1].trim() : name;
        if (localName === 'getInfo') {
          return `const getInfo = () => ${hcReq}({ url: '/getInfo', method: 'get' });\n`;
        }
        if (localName === 'login') {
          return `const login = (data) => ${hcReq}({ url: '/login', method: 'post', data });\n`;
        }
        if (localName === 'logout') {
          return `const logout = () => ${hcReq}({ url: '/logout', method: 'post' });\n`;
        }
        if (localName === 'refreshToken') {
          return `const refreshToken = (token) => ${hcReq}({ url: '/auth/refresh', method: 'post', data: { refresh_token: token } });\n`;
        }
        return `const ${localName} = () => Promise.resolve({ code: 200, data: null });\n`;
      }).join('');
    }
  );

  // 5.7 Handle: import { getCurrentUserPermission, ... } from '@/api/lowCode/modelRole'
  transformed = transformed.replace(
    /import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]@\/api\/lowCode\/modelRole['"];?\s*/g,
    (match, imports) => {
      const names = imports.split(',').map(s => s.trim()).filter(Boolean);
      return names.map(name => {
        const localName = name.includes(' as ') ? name.split(' as ')[1].trim() : name;
        if (localName === 'getCurrentUserPermission') {
          return `const getCurrentUserPermission = (modelId) => ${hcReq}({ url: '/lowCode/modelRole/currentUserInfo/' + modelId, method: 'get' });\n`;
        }
        if (localName === 'listModelRoleByRole') {
          return `const listModelRoleByRole = (id) => ${hcReq}({ url: '/lowCode/modelRole/listByRole/' + id, method: 'get' });\n`;
        }
        if (localName === 'saveModelRoleByRole') {
          return `const saveModelRoleByRole = (id, data) => ${hcReq}({ url: '/lowCode/modelRole/saveByRole/' + id, method: 'post', data });\n`;
        }
        return `const ${localName} = () => Promise.resolve({ code: 200, data: null });\n`;
      }).join('');
    }
  );

  // 5.8 Handle: import { getModelData, addModelData, ... } from '@/api/lowCode/data'
  // 解包后的表单/列表页会带上该 import；FINAL FALLBACK 会注释掉 @/ 导致 xxx is not defined
  transformed = transformed.replace(
    /import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]@\/api\/lowCode\/data['"];?\s*/g,
    (match, imports) => {
      const names = imports.split(',').map(s => s.trim()).filter(Boolean);
      return names.map(name => {
        const localName = name.includes(' as ') ? name.split(' as ')[1].trim() : name;
        if (localName === 'listModelData') {
          return `const listModelData = (tableName, query) => ${hcReq}({ url: '/lowCode/data/' + tableName + '/list', method: 'get', params: query });\n`;
        }
        if (localName === 'listRelateData') {
          return `const listRelateData = (tableName, query) => ${hcReq}({ url: '/lowCode/data/' + tableName + '/relateList', method: 'get', params: query });\n`;
        }
        if (localName === 'getModelData') {
          return `const getModelData = (tableName, id) => ${hcReq}({ url: '/lowCode/data/' + tableName + '/' + id, method: 'get' });\n`;
        }
        if (localName === 'addModelData') {
          return `const addModelData = (tableName, data) => ${hcReq}({ url: '/lowCode/data/' + tableName, method: 'post', data: data });\n`;
        }
        if (localName === 'updateModelData') {
          return `const updateModelData = (tableName, id, data) => ${hcReq}({ url: '/lowCode/data/' + tableName + '/' + id, method: 'put', data: data });\n`;
        }
        if (localName === 'delModelData') {
          return `const delModelData = (tableName, ids) => ${hcReq}({ url: '/lowCode/data/' + tableName + '/' + ids, method: 'delete' });\n`;
        }
        if (localName === 'batchUpdateModelData') {
          return `const batchUpdateModelData = (tableName, ids, data) => { const idList = typeof ids === 'string' ? ids.split(',') : (Array.isArray(ids) ? ids : [ids]); const dataList = idList.map(id => ({ id: id, ...data })); return ${hcReq}({ url: '/lowCode/data/' + tableName + '/batch', method: 'put', data: dataList }); };\n`;
        }
        return `const ${localName} = () => Promise.resolve({ code: 200, data: null });\n`;
      }).join('');
    }
  );

  // 6. Handle: import { xxx } from '@/utils/file'
  transformed = transformed.replace(
    /import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]@\/utils\/file['"];?\s*/g,
    (match, imports) => {
      const names = imports.split(',').map(s => s.trim());
      return names.map(name => {
        const localName = name.includes(' as ') ? name.split(' as ')[1].trim() : name;
        return `const ${localName} = window.__HC_UTILS_FILE__ || {};\n`;
      }).join('');
    }
  );

  // 6. Handle useHead and other missing imports by stripping them and providing a mock if needed
  transformed = transformed.replace(/import\s+[\w\s{},*]+\s+from\s+['"](@vueuse\/head|@unhead\/vue)['"];?/g, '');
  if (transformed.includes('useHead(')) {
    transformed = 'const useHead = () => {};\n' + transformed;
  }

  // Handle @/components imports: import FileUpload from '@/components/FileUpload'
  // Map them to window.ComponentName (assuming they are exposed there)
  transformed = transformed.replace(
    /import\s+(\w+)\s+from\s+['"]@\/components\/[^'"]+['"];?\s*/g,
    'const $1 = window.$1 || (window.__HC_VUE__ ? window.__HC_VUE__.resolveComponent("$1") : "$1");\n'
  );

  // 解包后遗留的同目录相对组件（如 ./DynamicRenderer.vue）：工作区无此文件，按全局组件解析
  transformed = transformed.replace(
    /import\s+(\w+)\s+from\s+['"]\.\.?\/[^'"]+\.vue['"];?\s*/g,
    'const $1 = window.$1 || (window.__HC_VUE__ ? window.__HC_VUE__.resolveComponent("$1") : "$1");\n'
  );

  // 7. Handle: import { XXX } from '@element-plus/icons-vue'
  transformed = transformed.replace(
    /import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]@element-plus\/icons-vue['"];?\s*/g,
    (match, imports) => {
      return `const { ${imports} } = window.ElementPlusIconsVue || {};\n`;
    }
  );

  // 8. Handle @vueuse/core: import { xxx } from '@vueuse/core'
  transformed = transformed.replace(
    /import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]@vueuse\/core['"];?\s*/g,
    (match, imports) => {
      return `const { ${imports} } = window.VueUse || {};\n`;
    }
  );

  // 9. Handle vue-echarts: import VChart from 'vue-echarts'
  transformed = transformed.replace(
    /import\s+(\w+)\s+from\s+['"]vue-echarts['"];?\s*/g,
    'const $1 = window.__HC_VUE_ECHARTS__ || window.VChart;\n'
  );

  // 10. Handle echarts: import * as echarts from 'echarts' or import echarts from 'echarts'
  transformed = transformed.replace(
    /import\s+(?:\*\s+as\s+(\w+)|(\w+))\s+from\s+['"]echarts['"];?\s*/g,
    (match, starName, defaultName) => {
      const name = starName || defaultName;
      return `const ${name} = window.__HC_ECHART__ || window.echarts;\n`;
    }
  );

  // 11. Handle vant: import { xxx } from 'vant' or import Vant from 'vant'
  transformed = transformed.replace(
    /import\s+(?:(\w+)|\{\s*([^}]+)\s*\})\s+from\s+['"]vant['"];?\s*/g,
    (match, defaultName, namedImports) => {
      if (defaultName) {
        return `const ${defaultName} = window.vant;\n`;
      }
      return `const { ${namedImports} } = window.vant || {};\n`;
    }
  );

  // 12. Handle chart.js: import Chart from 'chart.js/auto'
  transformed = transformed.replace(
    /import\s+(\w+)\s+from\s+['"]chart\.js(\/auto)?['"];?\s*/g,
    'const $1 = window.Chart;\n'
  );

  // 13. Handle element-plus: import { xxx } from 'element-plus'
  transformed = transformed.replace(
    /import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]element-plus['"];?\s*/g,
    (match, imports) => rewriteElementPlusNamedImports(imports)
  );

  // 14. FINAL FALLBACK: For any remaining @/ imports that weren't caught by the rules above,
  // we comment them out so Vite doesn't fail the build, but we leave a comment for debugging.
  // Handles both single-line and multi-line host imports gracefully.
  transformed = transformed.replace(
    /import\s+(?:(?!import)[\s\S])*?\s+from\s+['"]@\/[^'"]+['"];?\s*/g,
    (match) => {
      return '\n' + match.split('\n').map(line => `// ${line}`).join('\n') + '\n';
    }
  );

  // 15. Catch all remaining bare imports and mock them to prevent build errors.
  transformed = transformed.replace(
    /import\s+([\w\s{},*]+)\s+from\s+['"]([^'"]+)['"];?\s*/g,
    (match, importsStr, moduleName) => {
      if (moduleName.startsWith('.') || moduleName.startsWith('/') || moduleName.startsWith('@/')) {
        return match;
      }
      const allowed = [
        'vue', 'vue-router', 'echarts', 'vant', 'element-plus',
        '@element-plus/icons-vue', 'vuedraggable', 'chart.js/auto', 'chart.js', 'vue-echarts',
        '@antv/x6',
        '@vueuse/core'
      ];
      if (allowed.includes(moduleName)) {
        return match;
      }

      let pkgName = moduleName.startsWith('@') ? moduleName.split('/').slice(0, 2).join('/') : moduleName.split('/')[0];
      if (installedPkgs.includes(pkgName)) {
        return match;
      }

      let mocks = [];
      // Clean up the imports string to extract local variable names
      let cleanedStr = importsStr.replace(/[\w*]+\s+as\s+([\w]+)/g, '$1');
      const matches = cleanedStr.match(/[a-zA-Z_$][a-zA-Z0-9_$]*/g);
      if (matches) {
        matches.forEach(name => {
          if (name !== 'as') {
            mocks.push(`const ${name} = () => {};`);
          }
        });
      }
      return `// Unresolved import mocked: ${moduleName}\n${mocks.join('\n')}\n`;
    }
  );

  // 16. Catch side-effect only bare imports: import "missing-lib"
  transformed = transformed.replace(
    /import\s+['"]([^'"]+)['"];?\s*/g,
    (match, moduleName) => {
      if (moduleName.startsWith('.') || moduleName.startsWith('/') || moduleName.startsWith('@/')) {
        return match;
      }
      let pkgName = moduleName.startsWith('@') ? moduleName.split('/').slice(0, 2).join('/') : moduleName.split('/')[0];
      if (installedPkgs.includes(pkgName)) {
        return match;
      }
      return `// Unresolved side-effect import mocked: ${moduleName}\n`;
    }
  );

  // 17. 上传组件 resolveComponent shim：模板使用 kebab-case 标签依赖全局注册，
  // 编译服务看不到全局注册时会把 :file-size 等属性丢弃，这里补本地绑定。
  const GLOBAL_UPLOAD_COMPONENTS = [
    { tag: 'file-upload', constName: 'FileUpload' },
    { tag: 'image-upload', constName: 'ImageUpload' },
    { tag: 'video-upload', constName: 'VideoUpload' },
    { tag: 'audio-upload', constName: 'AudioUpload' }
  ];
  const scriptSetupRegexGlobal = /(<script\s+setup[^>]*>)/;
  const uploadShims = [];
  for (const { tag, constName } of GLOBAL_UPLOAD_COMPONENTS) {
    if (!new RegExp(`<${tag}(?:[\\s/>])`, 'i').test(transformed)) continue;
    if (new RegExp(`^\\s*const\\s+${constName}\\s*=`, 'm').test(transformed)) continue;
    uploadShims.push(`const ${constName} = window.${constName} || (window.__HC_VUE__ ? window.__HC_VUE__.resolveComponent(${JSON.stringify(tag)}) : ${JSON.stringify(tag)});`);
  }
  if (uploadShims.length > 0 && scriptSetupRegexGlobal.test(transformed)) {
    transformed = transformed.replace(scriptSetupRegexGlobal, `$1\n${uploadShims.join('\n')}`);
  }

  return transformed;
}

/**
 * @param {string} pageCode
 * @param {string} version
 * @param {string} vueSource
 * @param {string} [category='default']
 * @param {Function} [logToFile]
 * @param {{ artifactId?: string, sourceHash?: string, appId?: string }} [options]
 * @returns {Promise<{ distFile: string, modulePath: string, artifactId?: string, idempotent?: boolean }>}
 */
async function buildPage(pageCode, version, vueSource, category = 'default', logToFile, options) {
  const opts = options && typeof options === 'object' ? options : {};
  const artifactId = opts.artifactId || null;
  const sourceHash = opts.sourceHash || null;
  const appId = opts.appId || null;
  const logger = typeof logToFile === 'function' ? logToFile : (msg) => console.log(msg);

  const baseDir = getDefaultOutputDir();
  const paths = resolveBuildPaths({
    outputDir: baseDir,
    workspaceRoot: path.resolve(__dirname, 'workspace'),
    category,
    pageCode,
    version,
    artifactId,
    appId,
  });
  const { workDir, finalDist, modulePath } = paths;

  // 不可变产物：同 artifactId+sourceHash 幂等；同 artifactId 不同 hash → 409
  if (artifactId) {
    if (!sourceHash) {
      throw new Error('sourceHash is required when artifactId is provided');
    }
    const existing = readArtifactIndex(baseDir, artifactId);
    const idempotency = checkArtifactIdempotency(existing, sourceHash);
    if (idempotency === 'hit') {
      logger(`[BUILD] Idempotent hit for artifactId=${artifactId}`);
      return {
        distFile: existing.path,
        modulePath: existing.modulePath || modulePath,
        artifactId,
        idempotent: true,
      };
    }
    if (idempotency === 'conflict') {
      throw createHashConflictError(artifactId);
    }
  }

  // 产物输出：有 artifactId 时先写临时目录，成功后再原子 rename；禁止 emptyOutDir 清空已有有效目录
  let buildOutDir = finalDist;
  let emptyOutDir = true;
  if (artifactId) {
    buildOutDir = path.join(
      path.dirname(finalDist),
      `.tmp_${artifactId}_${process.pid}_${Date.now()}`
    );
    emptyOutDir = true;
  }

  // 1. Prepare Workspace
  if (fs.existsSync(workDir)) {
    fs.rmSync(workDir, { recursive: true });
  }
  fs.mkdirSync(workDir, { recursive: true });
  fs.mkdirSync(buildOutDir, { recursive: true });

  // 1.5 Auto-install missing packages（优先复用 service 已安装依赖，安装时钉 package.json 版本）
  const declaredPkgs = extractMissingPackages(vueSource);
  const dependencyPins = loadServiceDependencyPins();
  let successfullyInstalled = [];
  if (declaredPkgs.length > 0) {
    const toInstall = [];
    for (const pkg of declaredPkgs) {
      if (pkg === 'v-charts' || pkg === 'vue3-viewerjs') {
        logger(`[BUILD] Skipping npm install for "${pkg}" as it will be fulfilled by high-performance native Vue 3 virtual components.`);
        successfullyInstalled.push(pkg);
        continue;
      }
      if (isPackageResolvableFromService(pkg)) {
        successfullyInstalled.push(pkg);
        logger(`[BUILD] Reusing service dependency: ${pkg}`);
        continue;
      }
      toInstall.push(pkg);
    }

    // FullCalendar：任一成员需安装时，整族按 service 钉版本一起装，禁止 vue3@7 + daygrid@6 混装
    const installingFullCalendar = toInstall.some((p) => p.startsWith('@fullcalendar/'));
    if (installingFullCalendar) {
      for (const fcPkg of FULLCALENDAR_FAMILY) {
        if (!toInstall.includes(fcPkg) && !isPackageResolvableFromService(fcPkg)) {
          toInstall.push(fcPkg);
        }
      }
    }

    if (toInstall.length > 0) {
      logger(`[BUILD] Detected missing packages: ${toInstall.join(', ')}. Attempting auto-install...`);
      fs.writeFileSync(path.join(workDir, 'package.json'), '{"name": "temp-workspace", "private": true}');

      for (const pkg of toInstall) {
        const installPkg = toInstallSpec(pkg, dependencyPins);
        try {
          logger(`[BUILD] Installing package: ${installPkg}...`);
          // 引号包裹，避免 Windows 下 ^/~ 被 shell 吃掉
          execSync(`npm install "${installPkg}" --save --legacy-peer-deps`, { cwd: workDir, stdio: 'pipe' });
          successfullyInstalled.push(pkg);
          logger(`[BUILD] Successfully installed package: ${installPkg}.`);
        } catch (err) {
          logger(`[BUILD WARNING] Failed to install package "${installPkg}". Error: ${err.message}. It will be fallback mocked.`);
        }
      }
      logger(`[BUILD] Auto-install complete. Successfully installed: [${successfullyInstalled.join(', ')}].`);
    }
  }

  const vueFile = path.join(workDir, 'Page.vue');
  const entryFile = path.join(workDir, 'main.js');

  const transformedSource = transformVueSource(vueSource, successfullyInstalled);
  fs.writeFileSync(vueFile, transformedSource);
  fs.writeFileSync(entryFile, `import Page from './Page.vue';\nexport default Page;\nexport { Page };`);

  logger(`[BUILD] Building ${pageCode}@${version}${artifactId ? ' artifact=' + artifactId : ''}...`);
  // Debug: Print a snippet of transformed source to see what we're building
  if (transformedSource) {
    console.log(`[DEBUG] Transformed Source (first 200 chars): ${transformedSource.substring(0, 200)}...`);
  }

  try {
    await build({
      // 禁止合并仓库根 vite.config.js（federation 等），避免扫到无关入口
      configFile: false,
      root: workDir,
      resolve: {
        // 强制走 service 已钉版本，避免 workspace 残留的 v6/v7 混装及 temp workspace 依赖丢失
        alias: {
          'vue': path.resolve(__dirname, 'node_modules/vue'),
          '@vue/compiler-sfc': path.resolve(__dirname, 'node_modules/@vue/compiler-sfc'),
          '@fullcalendar/core': path.resolve(__dirname, 'node_modules/@fullcalendar/core'),
          '@fullcalendar/daygrid': path.resolve(__dirname, 'node_modules/@fullcalendar/daygrid'),
          '@fullcalendar/timegrid': path.resolve(__dirname, 'node_modules/@fullcalendar/timegrid'),
          '@fullcalendar/interaction': path.resolve(__dirname, 'node_modules/@fullcalendar/interaction'),
          '@fullcalendar/vue3': path.resolve(__dirname, 'node_modules/@fullcalendar/vue3'),
        },
      },
      build: {
        outDir: buildOutDir,
        emptyOutDir,
        target: 'esnext',
        minify: false,
        cssCodeSplit: false,
        lib: {
          entry: entryFile,
          name: 'RemotePage',
          fileName: 'page',
          formats: ['es']
        },
        rollupOptions: {
          // Externalize vue, vue-router and echarts - do NOT bundle them.
          external: [
            'vue',
            'vue-router',
            'echarts',
            'element-plus',
            '@element-plus/icons-vue',
            'vuedraggable',
            'chart.js/auto',
            'chart.js',
            'vant',
            'vue-echarts',
            '@antv/x6'
          ],
          output: {
            entryFileNames: 'page.js',
            assetFileNames: (assetInfo) => {
              if (assetInfo.name && assetInfo.name.endsWith('.css')) {
                return 'page.css';
              }
              return '[name].[ext]';
            },
            // Map the imports to our proxy files in the host app's public directory.
            // These shims will resolve to the actual global variables at runtime.
            paths: {
              'vue': '/vue-proxy.js',
              'vue-router': '/vue-router-proxy.js',
              'echarts': '/echarts-proxy.js',
              'element-plus': '/element-plus-proxy.js',
              '@element-plus/icons-vue': '/element-plus-icons-proxy.js',
              'vuedraggable': '/vuedraggable-proxy.js',
              'chart.js/auto': '/chart-proxy.js',
              'chart.js': '/chart-proxy.js',
              'vant': '/vant-proxy.js',
              'vue-echarts': '/vue-echarts-proxy.js',
              '@antv/x6': '/x6-proxy.js'
            }
          }
        }
      },
      define: {
        'process.env.NODE_ENV': JSON.stringify('production'),
        'process.env': '{}',
        '__VUE_OPTIONS_API__': 'true',
        '__VUE_PROD_DEVTOOLS__': 'false',
        '__VUE_PROD_HYDRATION_MISMATCH_DETAILS__': 'false'
      },
      plugins: [
        (() => {
          const vuePlugin = require('@vitejs/plugin-vue');
          return (vuePlugin.default || vuePlugin)({
            compiler: require('@vue/compiler-sfc'),
            template: {
              compilerOptions: {
                // 上传组件必须按 Vue 组件解析，否则 kebab-case props 会被当作 DOM attribute 丢弃
                isCustomElement: (tag) => {
                  if (['file-upload', 'image-upload', 'video-upload', 'audio-upload'].includes(tag)) return false;
                  return false;
                }
              }
            }
          });
        })(),
        {
          name: 'resolve-fallback',
          async resolveId(source, importer, options) {
            if (source.startsWith('.') || source.startsWith('/') || source.startsWith('\0')) {
              return null;
            }

            const proxies = [
              'vue', 'vue-router', 'echarts', 'element-plus',
              '@element-plus/icons-vue', 'vuedraggable', 'chart.js/auto',
              'chart.js', 'vant', 'vue-echarts'
            ];
            if (proxies.includes(source)) {
              return null;
            }

            try {
              const resolution = await this.resolve(source, importer, { skipSelf: true, ...options });
              if (resolution) return null;
            } catch (err) {
              // Suppress error
            }

            console.log(`[resolve-fallback] Mocking unresolved import: ${source}`);
            return '\0virtual-mock-' + source;
          },
          load(id) {
            if (id.startsWith('\0virtual-mock-')) {
              if (id.includes('v-charts')) {
                return `
import { h, ref, computed } from 'vue';
const VeLine = {
  name: 'VeLine',
  props: {
    data: { type: Object, default: () => ({ columns: [], rows: [] }) },
    settings: Object,
    extend: Object
  },
  setup(props) {
    const hoverIdx = ref(null);
    const width = 500;
    const height = 280;
    const paddingLeft = 40;
    const paddingRight = 20;
    const paddingTop = 20;
    const paddingBottom = 30;

    const rows = computed(() => Array.isArray(props.data?.rows) ? props.data.rows : []);
    const columns = computed(() => Array.isArray(props.data?.columns) ? props.data.columns : []);
    const xKey = computed(() => columns.value[0] || 'date');
    const yKey = computed(() => columns.value[1] || 'count');

    const maxVal = computed(() => {
      const vals = rows.value.map(r => Number(r[yKey.value]) || 0);
      const max = Math.max(...vals, 10);
      return Math.ceil(max * 1.15 / 10) * 10;
    });

    const gridLines = computed(() => {
      const lines = [];
      const count = 4;
      for (let i = 0; i <= count; i++) {
        const value = Math.round(maxVal.value * i / count);
        const y = height - paddingBottom - (height - paddingTop - paddingBottom) * i / count;
        lines.push({ value, y });
      }
      return lines;
    });

    const points = computed(() => {
      const list = rows.value;
      const count = list.length;
      if (count === 0) return [];
      const chartWidth = width - paddingLeft - paddingRight;
      const chartHeight = height - paddingTop - paddingBottom;
      return list.map((item, idx) => {
        const label = item[xKey.value];
        const val = Number(item[yKey.value]) || 0;
        const x = paddingLeft + (count > 1 ? (chartWidth * idx / (count - 1)) : chartWidth / 2);
        const y = height - paddingBottom - (chartHeight * val / maxVal.value);
        return { x, y, label, val };
      });
    });

    const linePath = computed(() => {
      const pts = points.value;
      if (pts.length < 2) return '';
      return pts.map((p, idx) => (idx === 0 ? 'M' : 'L') + ' ' + p.x + ' ' + p.y).join(' ');
    });

    const areaPath = computed(() => {
      const pts = points.value;
      if (pts.length < 2) return '';
      const first = pts[0];
      const last = pts[pts.length - 1];
      return linePath.value + ' L ' + last.x + ' ' + (height - paddingBottom) + ' L ' + first.x + ' ' + (height - paddingBottom) + ' Z';
    });

    return () => {
      const children = [];
      gridLines.value.forEach(line => {
        children.push(
          h('line', { x1: paddingLeft, y1: line.y, x2: width - paddingRight, y2: line.y, stroke: '#f0f0f0', 'stroke-width': 1 }),
          h('text', { x: paddingLeft - 8, y: line.y + 4, 'text-anchor': 'end', 'font-size': 10, fill: '#999' }, line.value)
        );
      });

      points.value.forEach(point => {
        children.push(
          h('line', { x1: point.x, y1: height - paddingBottom, x2: point.x, y2: height - paddingBottom + 4, stroke: '#ccc', 'stroke-width': 1 }),
          h('text', { x: point.x, y: height - paddingBottom + 16, 'text-anchor': 'middle', 'font-size': 10, fill: '#999' }, point.label)
        );
      });

      if (areaPath.value) {
        children.push(h('path', { d: areaPath.value, fill: 'url(#chart-area-grad)', opacity: 0.15 }));
      }

      if (linePath.value) {
        children.push(h('path', { d: linePath.value, fill: 'none', stroke: 'url(#chart-line-grad)', 'stroke-width': 3, 'stroke-linecap': 'round', 'stroke-linejoin': 'round' }));
      }

      points.value.forEach((point, idx) => {
        const isHovered = hoverIdx.value === idx;
        children.push(
          h('circle', {
            cx: point.x,
            cy: point.y,
            r: isHovered ? 6 : 4,
            fill: isHovered ? '#409eff' : '#fff',
            stroke: '#409eff',
            'stroke-width': 2,
            style: { cursor: 'pointer', transition: 'all 0.2s' },
            onMouseenter: () => { hoverIdx.value = idx; },
            onMouseleave: () => { hoverIdx.value = null; }
          })
        );
        if (isHovered) {
          children.push(
            h('g', {}, [
              h('rect', { x: point.x - 40, y: point.y - 35, width: 80, height: 25, rx: 4, fill: 'rgba(0,0,0,0.8)' }),
              h('text', { x: point.x, y: point.y - 18, 'text-anchor': 'middle', 'font-size': 11, fill: '#fff', 'font-weight': 'bold' }, point.val)
            ])
          );
        }
      });

      children.push(
        h('defs', {}, [
          h('linearGradient', { id: 'chart-line-grad', x1: 0, y1: 0, x2: 1, y2: 0 }, [
            h('stop', { offset: '0%', 'stop-color': '#409eff' }),
            h('stop', { offset: '100%', 'stop-color': '#36d1dc' })
          ]),
          h('linearGradient', { id: 'chart-area-grad', x1: 0, y1: 0, x2: 0, y2: 1 }, [
            h('stop', { offset: '0%', 'stop-color': '#409eff' }),
            h('stop', { offset: '100%', 'stop-color': '#fff', 'stop-opacity': 0 })
          ])
        ])
      );

      return h('div', {
        class: 've-line-chart-container',
        style: {
          width: '100%',
          height: '350px',
          background: '#fff',
          padding: '15px',
          borderRadius: '8px',
          boxShadow: '0 4px 12px rgba(0,0,0,0.05)',
          boxSizing: 'border-box',
          display: 'flex',
          flexDirection: 'column'
        }
      }, [
        h('div', {
          style: {
            fontSize: '14px',
            fontWeight: 'bold',
            color: '#333',
            marginBottom: '10px',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between'
          }
        }, [
          h('span', {}, '数据统计图表'),
          h('span', {
            style: {
              fontSize: '12px',
              fontWeight: 'normal',
              color: '#666',
              background: '#f0f2f5',
              padding: '2px 8px',
              borderRadius: '10px'
            }
          }, '智能图表组件')
        ]),
        h('div', { style: { flex: 1, position: 'relative' } }, [
          h('svg', {
            viewBox: '0 0 ' + width + ' ' + height,
            style: { width: '100%', height: '100%' },
            xmlns: 'http://www.w3.org/2000/svg'
          }, children)
        ])
      ]);
    };
  }
};
export default VeLine;
`;
              }

              if (id.includes('vue3-viewerjs')) {
                return `
import { h, ref } from 'vue';
const VueViewer = {
  name: 'VueViewer',
  props: {
    images: { type: Array, default: () => [] },
    trigger: { type: String, default: 'custom' }
  },
  setup(props, { expose }) {
    const visible = ref(false);
    const activeIndex = ref(0);
    const scale = ref(1);
    const rotate = ref(0);

    const show = (index = 0) => {
      activeIndex.value = typeof index === 'number' ? index : 0;
      scale.value = 1;
      rotate.value = 0;
      visible.value = true;
    };

    const close = () => { visible.value = false; };
    const prev = () => {
      if (props.images.length === 0) return;
      activeIndex.value = (activeIndex.value - 1 + props.images.length) % props.images.length;
      scale.value = 1;
      rotate.value = 0;
    };
    const next = () => {
      if (props.images.length === 0) return;
      activeIndex.value = (activeIndex.value + 1) % props.images.length;
      scale.value = 1;
      rotate.value = 0;
    };

    const zoomIn = () => { scale.value += 0.2; };
    const zoomOut = () => { if (scale.value > 0.4) scale.value -= 0.2; };
    const rotateLeft = () => { rotate.value -= 90; };
    const rotateRight = () => { rotate.value += 90; };

    expose({ show });

    const btnStyle = {
      padding: '6px 12px',
      border: 'none',
      borderRadius: '4px',
      backgroundColor: 'rgba(255,255,255,0.2)',
      color: '#fff',
      cursor: 'pointer',
      fontSize: '12px',
      transition: 'background-color 0.2s',
      marginLeft: '5px'
    };

    const arrowStyle = {
      position: 'absolute',
      top: '50%',
      transform: 'translateY(-50%)',
      width: '50px',
      height: '50px',
      borderRadius: '25px',
      border: 'none',
      backgroundColor: 'rgba(255,255,255,0.1)',
      color: '#fff',
      fontSize: '30px',
      cursor: 'pointer',
      display: 'flex',
      justifyContent: 'center',
      alignItems: 'center',
      zIndex: 10000,
      transition: 'background-color 0.2s'
    };

    return () => {
      if (!visible.value || props.images.length === 0) return null;
      const currentImg = props.images[activeIndex.value];

      return h('div', {
        style: {
          position: 'fixed',
          top: 0,
          left: 0,
          width: '100vw',
          height: '100vh',
          backgroundColor: 'rgba(0, 0, 0, 0.9)',
          zIndex: 9999,
          display: 'flex',
          flexDirection: 'column',
          justifyContent: 'center',
          alignItems: 'center',
          userSelect: 'none'
        }
      }, [
        h('div', {
          style: { position: 'absolute', top: '20px', right: '20px', display: 'flex', gap: '15px', zIndex: 10000 }
        }, [
          h('button', { onClick: zoomIn, style: btnStyle }, '放大'),
          h('button', { onClick: zoomOut, style: btnStyle }, '缩小'),
          h('button', { onClick: rotateLeft, style: btnStyle }, '左转'),
          h('button', { onClick: rotateRight, style: btnStyle }, '右转'),
          h('button', { onClick: close, style: { ...btnStyle, backgroundColor: '#f56c6c' } }, '关闭')
        ]),

        props.images.length > 1 && h('button', { onClick: prev, style: { ...arrowStyle, left: '40px' } }, '‹'),
        props.images.length > 1 && h('button', { onClick: next, style: { ...arrowStyle, right: '40px' } }, '›'),

        h('div', {
          style: { width: '80%', height: '70%', display: 'flex', justifyContent: 'center', alignItems: 'center', overflow: 'hidden' }
        }, [
          h('img', {
            src: currentImg,
            style: {
              maxHeight: '100%',
              maxWidth: '100%',
              objectFit: 'contain',
              transform: 'scale(' + scale.value + ') rotate(' + rotate.value + 'deg)',
              transition: 'transform 0.2s cubic-bezier(0.25, 0.8, 0.25, 1)'
            }
          })
        ]),

        h('div', {
          style: {
            position: 'absolute',
            bottom: '20px',
            color: '#fff',
            fontSize: '14px',
            backgroundColor: 'rgba(0,0,0,0.5)',
            padding: '5px 15px',
            borderRadius: '15px'
          }
        }, (activeIndex.value + 1) + ' / ' + props.images.length)
      ]);
    };
  }
};
export default VueViewer;
`;
              }

              if (id.match(/\.(css|scss|sass|less)$/)) {
                return '/* mocked style */';
              }
              return 'export default {};';
            }
            return null;
          }
        }
      ],
      logLevel: 'info'
    });
  } catch (viteError) {
    console.error('Vite build error:', viteError);
    logger(`[VITE ERROR] ${viteError.stack || viteError.message}`);
    if (artifactId && buildOutDir !== finalDist && fs.existsSync(buildOutDir)) {
      try { fs.rmSync(buildOutDir, { recursive: true, force: true }); } catch (_) { /* ignore */ }
    }
    throw viteError;
  }

  // 3. Ensure page.css exists to avoid 404 in host app
  // Sometimes assetFileNames is ignored or hashed anyway, so let's find it.
  const files = fs.readdirSync(buildOutDir);
  const cssFile = files.find(f => f.startsWith('page') && f.endsWith('.css'));

  if (cssFile && cssFile !== 'page.css') {
    fs.renameSync(path.join(buildOutDir, cssFile), path.join(buildOutDir, 'page.css'));
  } else if (!cssFile) {
    fs.writeFileSync(path.join(buildOutDir, 'page.css'), '/* empty styles */');
  }

  // 4. Generate remoteEntry.js
  const pageJsPath = path.join(buildOutDir, 'page.js');
  if (!fs.existsSync(pageJsPath)) {
    throw new Error(`Build failed: page.js not found at ${pageJsPath}`);
  }

  // 🌟 方案一后置处理器：将 Proxy 物理依赖完全转换为零 HTTP 请求、100% 容错防丢的宿主全局解构绑定
  try {
    let jsContent = fs.readFileSync(pageJsPath, 'utf-8');
    jsContent = jsContent
      // 0. Fix Vite env placeholder that becomes undefined in remote module builds
      .replace(/\$\{\s*undefined\s*\}/g, '${window.__HC_BASE_API__ || \'\'}')
      // 1. vue
      .replace(/import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]\/vue-proxy\.js['"];?/g, (match, imports) => {
        const safeImports = imports.replace(/\b(\w+)\s+as\s+(\w+)\b/g, '$1: $2');
        return `const { ${safeImports} } = window.__HC_VUE__ || {};`;
      })
      .replace(/import\s+(\w+)\s+from\s+['"]\/vue-proxy\.js['"];?/g, 'const $1 = window.__HC_VUE__;')

      // 2. vue-router
      .replace(/import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]\/vue-router-proxy\.js['"];?/g, (match, imports) => {
        const safeImports = imports.replace(/\b(\w+)\s+as\s+(\w+)\b/g, '$1: $2');
        return `const { ${safeImports} } = window.__HC_VUE_ROUTER__ || {};`;
      })
      .replace(/import\s+(\w+)\s+from\s+['"]\/vue-router-proxy\.js['"];?/g, 'const $1 = window.__HC_VUE_ROUTER__;')

      // 3. echarts
      .replace(/import\s+\*\s+as\s+(\w+)\s+from\s+['"]\/echarts-proxy\.js['"];?/g, 'const $1 = window.__HC_ECHART__ || window.echarts;')
      .replace(/import\s+(\w+)\s+from\s+['"]\/echarts-proxy\.js['"];?/g, 'const $1 = window.__HC_ECHART__ || window.echarts;')

      // 4. element-plus
      .replace(/import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]\/element-plus-proxy\.js['"];?/g, (match, imports) => {
        return rewriteElementPlusNamedImports(imports);
      })

      // 5. @element-plus/icons-vue
      .replace(/import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]\/element-plus-icons-proxy\.js['"];?/g, (match, imports) => {
        const safeImports = imports.replace(/\b(\w+)\s+as\s+(\w+)\b/g, '$1: $2');
        return `const { ${safeImports} } = window.ElementPlusIconsVue || {};`;
      })

      // 6. vuedraggable
      .replace(/import\s+(\w+)\s+from\s+['"]\/vuedraggable-proxy\.js['"];?/g, 'const $1 = window.vuedraggable || window.draggable;')

      // 7. vant
      .replace(/import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]\/vant-proxy\.js['"];?/g, (match, imports) => {
        const safeImports = imports.replace(/\b(\w+)\s+as\s+(\w+)\b/g, '$1: $2');
        return `const { ${safeImports} } = window.vant || {};`;
      })
      .replace(/import\s+(\w+)\s+from\s+['"]\/vant-proxy\.js['"];?/g, 'const $1 = window.vant;')

      // 8. vue-echarts
      .replace(/import\s+(\w+)\s+from\s+['"]\/vue-echarts-proxy\.js['"];?/g, 'const $1 = window.__HC_VUE_ECHARTS__ || window.VChart;')

      // 9. @antv/x6（可视化操作页面：图编辑引擎）
      .replace(/import\s+\{\s*([^}]+)\s*\}\s+from\s+['"]\/x6-proxy\.js['"];?/g, (match, imports) => {
        const safeImports = imports.replace(/\b(\w+)\s+as\s+(\w+)\b/g, '$1: $2');
        return `const { ${safeImports} } = window.X6 || {};`;
      })
      .replace(/import\s+\*\s+as\s+(\w+)\s+from\s+['"]\/x6-proxy\.js['"];?/g, 'const $1 = window.X6;')
      .replace(/import\s+(\w+)\s+from\s+['"]\/x6-proxy\.js['"];?/g, 'const $1 = window.X6;');

    fs.writeFileSync(pageJsPath, jsContent, 'utf-8');
    logger(`[BUILD] Post-build optimization applied successfully to page.js!`);
  } catch (err) {
    logger(`[BUILD ERROR] Post-build compilation failed: ${err.message}`);
  }

  const remoteEntryContent = `// remoteEntry.js for ${pageCode}@${version}
const get = async (module) => {
    if (module === './Page') {
        const m = await import('./page.js');
        return () => m.default || m;
    }
    throw new Error('Module ' + module + ' not found');
};
const init = () => {};
export { get, init };`;

  fs.writeFileSync(path.join(buildOutDir, 'remoteEntry.js'), remoteEntryContent);

  let publishedDist = finalDist;
  if (artifactId) {
    // 发布前再查一次幂等（并发竞态）
    const raced = readArtifactIndex(baseDir, artifactId);
    const racedStatus = checkArtifactIdempotency(raced, sourceHash);
    if (racedStatus === 'hit') {
      try { fs.rmSync(buildOutDir, { recursive: true, force: true }); } catch (_) { /* ignore */ }
      logger(`[BUILD] Idempotent hit after build for artifactId=${artifactId}`);
      return {
        distFile: raced.path,
        modulePath: raced.modulePath || modulePath,
        artifactId,
        idempotent: true,
      };
    }
    if (racedStatus === 'conflict') {
      try { fs.rmSync(buildOutDir, { recursive: true, force: true }); } catch (_) { /* ignore */ }
      throw createHashConflictError(artifactId);
    }
    try {
      atomicPublishDir(buildOutDir, finalDist);
    } catch (renameErr) {
      try { fs.rmSync(buildOutDir, { recursive: true, force: true }); } catch (_) { /* ignore */ }
      throw renameErr;
    }
    writeArtifactIndex(baseDir, artifactId, {
      path: finalDist,
      sourceHash,
      modulePath,
      category: category || 'default',
      pageCode,
      version,
    });
    publishedDist = finalDist;
  }

  logger(`[BUILD] Build complete. Output in ${publishedDist}`);

  const result = {
    distFile: publishedDist,
    modulePath,
  };
  if (artifactId) {
    result.artifactId = artifactId;
  }
  return result;
}

/**
 * 将 compiler-sfc 错误格式化为带行号/片段的文本，便于 AI 回灌与人工定位。
 */
function formatSfcError(err, vueSource) {
  if (typeof err === 'string') {
    return err;
  }
  const msg = (err && err.message) ? err.message : String(err);
  const loc = err && err.loc;
  if (!loc || !loc.start || !vueSource) {
    return msg;
  }
  const line = loc.start.line;
  const col = loc.start.column || 1;
  const lines = vueSource.replace(/\r\n/g, '\n').split('\n');
  const parts = [`Page.vue:${line}:${col}: ${msg}`];
  if (line >= 1 && line <= lines.length) {
    const from = Math.max(1, line - 2);
    const to = Math.min(lines.length, line + 2);
    const gutter = String(to).length;
    for (let i = from; i <= to; i++) {
      parts.push(`${String(i).padStart(gutter, ' ')}| ${lines[i - 1]}`);
      if (i === line) {
        parts.push(`${' '.repeat(gutter)}| ${' '.repeat(Math.max(0, col - 1))}^`);
      }
    }
  }
  return parts.join('\n');
}

/**
 * 轻量 SFC 语法校验（parse + compileScript），用于合并后快速失败，避免完整 Vite 构建排队。
 */
function validateVueSource(vueSource) {
  if (!vueSource || typeof vueSource !== 'string') {
    throw new Error('vueSource 为空');
  }
  const sanitized = repairVueSourceMultilineStringLiterals(vueSource);
  const { parse: parseSfc, compileScript } = require('@vue/compiler-sfc');
  if (!/<script\b/i.test(sanitized)) {
    throw new Error('缺少 <script> 或 <script setup> 区块');
  }
  const { descriptor, errors } = parseSfc(sanitized, { filename: 'Page.vue' });
  if (errors && errors.length > 0) {
    throw new Error(errors.map((e) => formatSfcError(e, sanitized)).join('\n\n'));
  }
  if (descriptor.scriptSetup || descriptor.script) {
    const compiled = compileScript(descriptor, {
      id: 'Page',
      inlineTemplate: false,
    });
    if (compiled.errors && compiled.errors.length > 0) {
      throw new Error(compiled.errors.map((e) => formatSfcError(e, sanitized)).join('\n\n'));
    }
  }
  return { success: true };
}

module.exports = {
  buildPage,
  validateVueSource,
  transformVueSource,
  extractMissingPackages,
  loadServiceDependencyPins,
  isPackageResolvableFromService,
  toInstallSpec,
  buildModulePath,
  resolveBuildPaths,
  readArtifactIndex,
  writeArtifactIndex,
  checkArtifactIdempotency,
  deleteArtifactById,
  atomicPublishDir,
  validateArtifactId,
  validateSourceHash,
  getDefaultOutputDir,
};
