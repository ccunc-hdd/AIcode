const fs = require('fs');
const path = require('path');
const { build } = require('vite');

/**
 * Transform vue source code to replace host-app imports with global variable references.
 */
function transformVueSource(vueSource) {
    let transformed = vueSource;
    // Replace: import request from '@/utils/request'
    transformed = transformed.replace(
        /import\s+(\w+)\s+from\s+['"]@\/utils\/request['"]/g,
        'const $1 = (window.__HC_REQUEST__ || function(){ return Promise.reject(new Error("request not injected")); })'
    );
    // Handle: import { ... } from '@/utils/request'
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
    return transformed;
}

async function buildPage(pageCode, version, vueSource, logToFile) {
    const baseDir = path.resolve(__dirname, '../huidiandian-ui/public/modules');
    const workDir = path.resolve(__dirname, 'workspace', `${pageCode}_${version}`);
    const finalDist = path.join(baseDir, pageCode, version);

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
                lib: {
                    entry: entryFile,
                    name: 'RemotePage',
                    fileName: 'page',
                    formats: ['es']
                },
                rollupOptions: {
                    // Externalize vue - do NOT bundle it.
                    external: ['vue'],
                    output: {
                        entryFileNames: 'page.js',
                        assetFileNames: '[name].[hash][extname]',
                        // Map the 'vue' import to our proxy file in the host app's public directory.
                        // This ensures the remote page uses the SAME Vue instance as the host.
                        paths: {
                            'vue': '/vue-proxy.js'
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

    // 3. Generate remoteEntry.js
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
