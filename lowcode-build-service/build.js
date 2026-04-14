const fs = require('fs');
const path = require('path');
const { build } = require('vite');

/**
 * Transform vue source code to replace host-app imports with global variable references.
 */
function transformVueSource(vueSource) {
    let transformed = vueSource;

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
    transformed = transformed.replace(
        /import\s+(\w+)\s+from\s+['"]@\/utils\/request['"]/g,
        'const $1 = (window.__HC_REQUEST__ || function(){ return Promise.reject(new Error("request not injected")); })'
    );
    // 3. Handle: import { ... } from '@/utils/request'
    transformed = transformed.replace(
        /import\s+\{([^}]+)\}\s+from\s+['"]@\/utils\/request['"]/g,
        (match, imports) => {
            const names = imports.split(',').map(s => s.trim());
            return names.map(name => {
                const localName = name.includes(' as ') ? name.split(' as ')[1].trim() : name;
                return `const ${localName} = window.__HC_REQUEST__;`;
            }).join('\n');
        }
    );

    // 4. Handle useHead and other missing imports by stripping them and providing a mock if needed
    transformed = transformed.replace(/import\s+[\w\s{},*]+\s+from\s+['"](@vueuse\/head|@unhead\/vue)['"];?/g, '');
    if (transformed.includes('useHead(')) {
        transformed = 'const useHead = () => {};\n' + transformed;
    }

    // Strip all @/components imports (they should be global or injected at runtime)
    transformed = transformed.replace(/import\s+[\w\s{},*]+\s+from\s+['"]@\/components\/[^'"]+['"];?/g, '');
    
    return transformed;
}

async function buildPage(pageCode, version, vueSource, category = 'default', logToFile) {
    const baseDir = process.env.OUTPUT_DIR || path.resolve(__dirname, '../huidiandian-ui/public/modules');
    const workDir = path.resolve(__dirname, 'workspace', `${pageCode}_${version}`);
    const finalDist = path.join(baseDir, category, pageCode, version);

    // 1. Prepare Workspace
    if (fs.existsSync(workDir)) {
        fs.rmSync(workDir, { recursive: true });
    }
    fs.mkdirSync(workDir, { recursive: true });
    fs.mkdirSync(finalDist, { recursive: true });

    const vueFile = path.join(workDir, 'Page.vue');
    const entryFile = path.join(workDir, 'main.js');

    const transformedSource = transformVueSource(vueSource);
    fs.writeFileSync(vueFile, transformedSource);
    fs.writeFileSync(entryFile, `import Page from './Page.vue';\nexport default Page;\nexport { Page };`);

    logToFile(`[BUILD] Building ${pageCode}@${version}...`);

    try {
        await build({
            root: workDir,
            build: {
                outDir: finalDist,
                emptyOutDir: true,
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
                    external: ['vue', 'vue-router', 'echarts'],
                    output: {
                        entryFileNames: 'page.js',
                        assetFileNames: (assetInfo) => {
                            if (assetInfo.name && assetInfo.name.endsWith('.css')) {
                                return 'page.css';
                            }
                            return '[name].[ext]';
                        },
                        // Map the imports to our proxy files in the host app's public directory.
                        paths: {
                            'vue': '/vue-proxy.js',
                            'vue-router': '/vue-router-proxy.js',
                            'echarts': '/echarts-proxy.js'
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
                require('@vitejs/plugin-vue')(),
            ]
        });
    } catch (viteError) {
        logToFile(`[VITE ERROR] ${viteError.stack || viteError.message}`);
        throw viteError;
    }

    // 3. Ensure page.css exists to avoid 404 in host app
    // Sometimes assetFileNames is ignored or hashed anyway, so let's find it.
    const files = fs.readdirSync(finalDist);
    const cssFile = files.find(f => f.startsWith('page') && f.endsWith('.css'));
    
    if (cssFile && cssFile !== 'page.css') {
        fs.renameSync(path.join(finalDist, cssFile), path.join(finalDist, 'page.css'));
    } else if (!cssFile) {
        fs.writeFileSync(path.join(finalDist, 'page.css'), '/* empty styles */');
    }

    // 4. Generate remoteEntry.js
    const pageJsPath = path.join(finalDist, 'page.js');
    if (!fs.existsSync(pageJsPath)) {
        throw new Error(`Build failed: page.js not found at ${pageJsPath}`);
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

    fs.writeFileSync(path.join(finalDist, 'remoteEntry.js'), remoteEntryContent);
    logToFile(`[BUILD] Build complete. Output in ${finalDist}`);

    return finalDist;
}

module.exports = { buildPage };
