const express = require('express');
const cors = require('cors');
const path = require('path');
const fs = require('fs');

console.log("#################################################");
console.log("##          LOWCODE BUILD SERVICE              ##");
console.log("#################################################");

const { buildPage, validateVueSource } = require('./build.js');
const {
    unpackVueSource,
    finalizeStaticFieldExpansion,
    getLowcodeDir,
    assertLowcodeComponentsAvailable,
} = require('./unpack.js');

const app = express();
app.use(cors());
app.use(express.json({ limit: '50mb' }));
app.use(express.urlencoded({ limit: '50mb', extended: true }));

const logFile = path.resolve(__dirname, 'build_service.log');

function logToFile(msg) {
    const time = new Date().toLocaleString();
    fs.appendFileSync(logFile, `[${time}] ${msg}\n`);
    console.log(`[${time}] ${msg}`);
}

try {
    const lowcodeDir = assertLowcodeComponentsAvailable();
    logToFile(`[BOOT] unpack components dir OK: ${lowcodeDir}`);
} catch (err) {
    logToFile(`[BOOT WARN] ${err.message}`);
}

function stripAnsi(str) {
    if (typeof str !== 'string') return str;
    return str.replace(/[\u001b\u009b][[()#;?]*(?:[0-9]{1,4}(?:;[0-9]{0,4})*)?[0-9A-ORZcf-nqry=><]/g, '');
}

app.post('/validate', async (req, res) => {
    const token = req.headers['x-build-token'];
    const BUILD_SECRET_TOKEN = process.env.BUILD_SECRET_TOKEN || 'HC_LOWCODE_SECURE_TOKEN_2026';
    if (token !== BUILD_SECRET_TOKEN) {
        logToFile(`[SECURITY ERROR] Unauthorized validate attempt`);
        return res.status(401).json({ error: 'Unauthorized access' });
    }
    const { vueSource } = req.body;
    if (!vueSource) {
        return res.status(400).json({ error: 'Missing vueSource' });
    }
    try {
        logToFile('[VALIDATE] Dry-run SFC parse...');
        validateVueSource(vueSource);
        res.json({ success: true, message: 'SFC syntax validation passed' });
    } catch (err) {
        let errorMsg = stripAnsi(err.message || String(err));
        logToFile(`[VALIDATE ERROR] ${errorMsg}`);
        res.json({ success: false, error: errorMsg });
    }
});

app.post('/unpack-components', async (req, res) => {
    const token = req.headers['x-build-token'];
    const BUILD_SECRET_TOKEN = process.env.BUILD_SECRET_TOKEN || 'HC_LOWCODE_SECURE_TOKEN_2026';
    if (token !== BUILD_SECRET_TOKEN) {
        logToFile('[SECURITY ERROR] Unauthorized unpack-components attempt');
        return res.status(401).json({ error: 'Unauthorized access' });
    }
    const { vueSource, tableMetadata } = req.body;
    if (!vueSource) {
        return res.status(400).json({ error: 'Missing vueSource' });
    }
    try {
        logToFile('[UNPACK] Unpacking lc-* components...');
        const result = unpackVueSource(vueSource, tableMetadata || null);
        if (!result.unpacked) {
            logToFile(`[UNPACK] No lc-* components unpacked: ${result.message}`);
            return res.json({ success: true, unpacked: false, vueSource: result.vueSource, message: result.message });
        }
        logToFile(`[UNPACK] Unpacked ${result.count} lc-* component instance(s)`);
        res.json({ success: true, unpacked: true, vueSource: result.vueSource, count: result.count });
    } catch (err) {
        let errorMsg = stripAnsi(err.message || String(err));
        logToFile(`[UNPACK ERROR] ${errorMsg}`);
        res.json({ success: false, error: errorMsg });
    }
});

/** W4 之后再次机械展开：把残留的 activeColumns/listColumns v-for 写成可编辑静态字段 */
app.post('/finalize-static-fields', async (req, res) => {
    const token = req.headers['x-build-token'];
    const BUILD_SECRET_TOKEN = process.env.BUILD_SECRET_TOKEN || 'HC_LOWCODE_SECURE_TOKEN_2026';
    if (token !== BUILD_SECRET_TOKEN) {
        logToFile('[SECURITY ERROR] Unauthorized finalize-static-fields attempt');
        return res.status(401).json({ error: 'Unauthorized access' });
    }
    const { vueSource, tableMetadata } = req.body;
    if (!vueSource) {
        return res.status(400).json({ error: 'Missing vueSource' });
    }
    try {
        const result = finalizeStaticFieldExpansion(vueSource, tableMetadata || null);
        logToFile(`[FINALIZE] static fields changed=${!!result.changed}${result.reason ? ' reason=' + result.reason : ''}`);
        res.json({ success: true, changed: !!result.changed, vueSource: result.vueSource, reason: result.reason || null });
    } catch (err) {
        let errorMsg = stripAnsi(err.message || String(err));
        logToFile(`[FINALIZE ERROR] ${errorMsg}`);
        res.json({ success: false, error: errorMsg });
    }
});

app.post('/build', async (req, res) => {
    // 1. 接口鉴权校验
    const token = req.headers['x-build-token'];
    const BUILD_SECRET_TOKEN = process.env.BUILD_SECRET_TOKEN || 'HC_LOWCODE_SECURE_TOKEN_2026';
    if (token !== BUILD_SECRET_TOKEN) {
        logToFile(`[SECURITY ERROR] Unauthorized build attempt`);
        return res.status(401).json({ error: "Unauthorized access" });
    }

    const { pageCode, version, vueSource, category } = req.body;

    if (!pageCode || !version || !vueSource) {
        logToFile(`[ERROR] Missing required fields in request`);
        return res.status(400).json({ error: "Missing required fields" });
    }

    // 2. 路径穿越防护 (严格白名单正则校验)
    const secureRegex = /^[a-zA-Z0-9_\-]+$/;
    const categoryRegex = /^[a-zA-Z0-9_\-\/]+$/;
    const versionRegex = /^[a-zA-Z0-9_\-\.]+$/;

    if (!secureRegex.test(pageCode) || (category && !categoryRegex.test(category))) {
        logToFile(`[SECURITY ERROR] Invalid characters in pageCode or category, potential path traversal: ${pageCode}, ${category}`);
        return res.status(400).json({ error: "Invalid path parameters" });
    }

    if (!versionRegex.test(version) || version.includes('..') || version.includes('/')) {
        logToFile(`[SECURITY ERROR] Invalid version string: ${version}`);
        return res.status(400).json({ error: "Invalid version parameter" });
    }

    try {
        logToFile(`[BUILD] Building ${pageCode}@${version}...`);
        const resultDist = await buildPage(pageCode, version, vueSource, category, logToFile);
        res.json({ success: true, distFile: resultDist, message: "Build completed successfully" });
    } catch (err) {
        logToFile(`[BUILD ERROR] ${err.stack || err.message}`);
        let errorMsg = err.message || String(err);
        if (err.frame) {
            if (!errorMsg.includes(err.frame)) {
                errorMsg += `\n\nCode Context:\n${err.frame}`;
            }
        }
        errorMsg = stripAnsi(errorMsg);
        res.json({ success: false, error: errorMsg });
    }
});

app.post('/generate-list-sfc', async (req, res) => {
    const token = req.headers['x-build-token'];
    const BUILD_SECRET_TOKEN = process.env.BUILD_SECRET_TOKEN || 'HC_LOWCODE_SECURE_TOKEN_2026';
    if (token !== BUILD_SECRET_TOKEN) {
        logToFile('[SECURITY ERROR] Unauthorized generate-list-sfc attempt');
        return res.status(401).json({ error: 'Unauthorized access' });
    }
    const { table, columns, agentMode, queryFields, listFields, treeField, fullList, subTableMode } = req.body;
    if (!table || !columns) {
        return res.status(400).json({ error: 'Missing table or columns' });
    }
    try {
        logToFile(`[GENERATE-LIST-SFC] table=${table.tableName}, columns=${columns.length}, agentMode=${!!agentMode}, fullList=${!!fullList}, subTableMode=${!!subTableMode}`);
        const { generateListSfc } = await import('./generate-list-sfc.mjs');
        const parts = await generateListSfc({ table, columns, agentMode, queryFields, listFields, treeField, fullList, subTableMode });
        res.json({ success: true, ...parts });
    } catch (err) {
        let errorMsg = stripAnsi(err.message || String(err));
        logToFile(`[GENERATE-LIST-SFC ERROR] ${errorMsg}`);
        res.json({ success: false, error: errorMsg });
    }
});

const PORT = process.env.PORT || 3000;
app.listen(PORT, () => {
    console.log(`Build service listening on port ${PORT}`);
    console.log(`Unpack components dir: ${getLowcodeDir()}`);
});
