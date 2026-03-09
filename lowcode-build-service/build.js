const fs = require('fs');
const path = require('path');
const { build } = require('vite');

async function buildPage(pageCode, version, vueSource) {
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

    fs.writeFileSync(vueFile, vueSource);
    // Entry file that properly exports the component as default
    fs.writeFileSync(entryFile, `import Page from './Page.vue';\nexport default Page;\nexport { Page };`);

    console.log(`[BUILD] Building ${pageCode}@${version}...`);

    // 2. Build using Vite library mode - this reliably compiles a Vue SFC to a self-contained ESM file
    await build({
        root: workDir,
        build: {
            outDir: finalDist,
            emptyOutDir: true,
            target: 'esnext',
            lib: {
                entry: entryFile,
                name: 'RemotePage',
                fileName: 'page',
                formats: ['es']
            },
            rollupOptions: {
                // Bundle everything inline so browser can load it directly without importmap
                output: {
                    entryFileNames: 'page.js',
                    assetFileNames: '[name].[hash][extname]'
                }
            }
        },
        // Replace process.env.NODE_ENV so Vue doesn't produce 'process is not defined' in browser
        define: {
            'process.env.NODE_ENV': JSON.stringify('production'),
            'process.env': '{}',
            '__VUE_OPTIONS_API__': 'true',
            '__VUE_PROD_DEVTOOLS__': 'false',
            '__VUE_PROD_HYDRATION_MISMATCH_DETAILS__': 'false'
        },
        plugins: [
            require('@vitejs/plugin-vue')(),
        ],
        resolve: {
            alias: {
                // Use the esm runtime build (without bundler-specific features)
                "vue": path.resolve(__dirname, "node_modules/@vue/runtime-dom/dist/runtime-dom.esm-bundler.js"),
                "vue-router": path.resolve(__dirname, "node_modules/vue-router"),
                "pinia": path.resolve(__dirname, "node_modules/pinia"),
                "element-plus": path.resolve(__dirname, "node_modules/element-plus")
            }
        }
    });

    // 3. Generate a remoteEntry.js that works like a Module Federation entry
    // This is a hand-crafted ESM file that exposes the Page component
    const pageJsPath = path.join(finalDist, 'page.js');
    if (!fs.existsSync(pageJsPath)) {
        throw new Error(`Build failed: page.js not found at ${pageJsPath}`);
    }

    // The remoteEntry.js follows the Module Federation runtime API expected by
    // @originjs/vite-plugin-federation on the host side
    const remoteEntryContent = `
// Auto-generated remoteEntry.js for ${pageCode}@${version}
const moduleMap = {
  './Page': () => import('./page.js').then(m => () => m.default || m)
};

const get = (module) => {
  if (!moduleMap[module]) throw new Error('Module ' + module + ' not found');
  return moduleMap[module]();
};

const init = (shareScope) => {
  // No-op for simple library mode
};

export { get, init };
`.trim();

    fs.writeFileSync(path.join(finalDist, 'remoteEntry.js'), remoteEntryContent);
    console.log(`[BUILD] Generated remoteEntry.js for ${pageCode}@${version}`);
    console.log(`[BUILD] Build complete. Output in ${finalDist}`);

    return finalDist;
}

module.exports = { buildPage };
