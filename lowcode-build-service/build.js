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

    // 5. Handle: import { xxx } from '@/utils/file'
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
        (match, imports) => {
            return `const { ${imports} } = window.ElementPlus || {};\n`;
        }
    );

    // 14. FINAL FALLBACK: For any remaining @/ imports that weren't caught by the rules above,
    // we comment them out so Vite doesn't fail the build, but we leave a comment for debugging.
    transformed = transformed.replace(
        /import\s+(?:[\w\s{},*]+\s+from\s+)?['"]@\/[^'"]+['"];?\s*/g,
        (match) => {
            return `// Unresolved host import: ${match.trim()}\n`;
        }
    );
    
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
    // Debug: Print a snippet of transformed source to see what we're building
    if (transformedSource) {
        console.log(`[DEBUG] Transformed Source (first 200 chars): ${transformedSource.substring(0, 200)}...`);
    }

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
                        'vue-echarts'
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
                            'vue-echarts': '/vue-echarts-proxy.js'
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
                    return (vuePlugin.default || vuePlugin)();
                })(),
            ],
            logLevel: 'info'
        });
    } catch (viteError) {
        console.error('Vite build error:', viteError);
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
