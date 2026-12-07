// 【占位符说明】本文件中的服务器地址、密钥、Token 与密码均为模拟占位值，非真实可用凭据，部署时请自行配置
const express = require('express');
const cors = require('cors');
const path = require('path');
const fs = require('fs');

console.log("#################################################");
console.log("##          LOWCODE BUILD SERVICE              ##");
console.log("#################################################");

const { buildPage, validateVueSource, getDefaultOutputDir } = require('./build.js');
const {
    unpackVueSource,
    finalizeStaticFieldExpansion,
    getLowcodeDir,
    assertLowcodeComponentsAvailable,
} = require('./unpack.js');
const {
    readArtifactIndex,
    deleteArtifactById,
    validateArtifactId,
    validateSourceHash,
    cloneAppArtifacts,
    deleteAppArtifacts,
    ensurePrototypeDir,
} = require('./artifact.js');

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

function dumpValidateFailure(vueSource, errorMsg) {
    try {
        const dir = path.resolve(__dirname, '.validate-failures');
        if (!fs.existsSync(dir)) {
            fs.mkdirSync(dir, { recursive: true });
        }
        const stamp = new Date().toISOString().replace(/[:.]/g, '-');
        const base = path.join(dir, `fail-${stamp}`);
        fs.writeFileSync(`${base}.vue`, vueSource, 'utf-8');
        fs.writeFileSync(`${base}.txt`, errorMsg, 'utf-8');
        // 只保留最近 20 份，避免磁盘膨胀
        const files = fs.readdirSync(dir)
            .filter((n) => n.startsWith('fail-') && n.endsWith('.vue'))
            .map((n) => ({ n, t: fs.statSync(path.join(dir, n)).mtimeMs }))
            .sort((a, b) => b.t - a.t);
        for (const f of files.slice(20)) {
            const stem = f.n.replace(/\.vue$/, '');
            for (const ext of ['.vue', '.txt']) {
                const p = path.join(dir, stem + ext);
                if (fs.existsSync(p)) fs.unlinkSync(p);
            }
        }
        return `${base}.vue`;
    } catch (e) {
        logToFile(`[VALIDATE DUMP WARN] ${e.message}`);
        return null;
    }
}

app.post('/validate', async (req, res) => {
    const token = req.headers['x-build-token'];
    // 【占位符】模拟构建服务鉴权 Token，非真实可用凭据；部署时请通过环境变量 BUILD_SECRET_TOKEN 覆盖
    const BUILD_SECRET_TOKEN = process.env.BUILD_SECRET_TOKEN || 'CHANGE_ME_BUILD_SERVICE_TOKEN';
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
        const dumpPath = dumpValidateFailure(vueSource, errorMsg);
        logToFile(`[VALIDATE ERROR] ${errorMsg}${dumpPath ? ` | dumped=${dumpPath}` : ''}`);
        res.json({ success: false, error: errorMsg });
    }
});

app.post('/unpack-components', async (req, res) => {
    const token = req.headers['x-build-token'];
    // 【占位符】模拟构建服务鉴权 Token，非真实可用凭据；部署时请通过环境变量 BUILD_SECRET_TOKEN 覆盖
    const BUILD_SECRET_TOKEN = process.env.BUILD_SECRET_TOKEN || 'CHANGE_ME_BUILD_SERVICE_TOKEN';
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
    // 【占位符】模拟构建服务鉴权 Token，非真实可用凭据；部署时请通过环境变量 BUILD_SECRET_TOKEN 覆盖
    const BUILD_SECRET_TOKEN = process.env.BUILD_SECRET_TOKEN || 'CHANGE_ME_BUILD_SERVICE_TOKEN';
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
    // 【占位符】模拟构建服务鉴权 Token，非真实可用凭据；部署时请通过环境变量 BUILD_SECRET_TOKEN 覆盖
    const BUILD_SECRET_TOKEN = process.env.BUILD_SECRET_TOKEN || 'CHANGE_ME_BUILD_SERVICE_TOKEN';
    if (token !== BUILD_SECRET_TOKEN) {
        logToFile(`[SECURITY ERROR] Unauthorized build attempt`);
        return res.status(401).json({ error: "Unauthorized access" });
    }

    const { pageCode, version, vueSource, category, artifactId, sourceHash, appId } = req.body;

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

    if (artifactId != null && artifactId !== '') {
        if (!validateArtifactId(artifactId)) {
            logToFile(`[SECURITY ERROR] Invalid artifactId: ${artifactId}`);
            return res.status(400).json({ error: "Invalid artifactId parameter" });
        }
        if (!sourceHash || !validateSourceHash(sourceHash)) {
            return res.status(400).json({ error: "sourceHash (sha256 hex) is required when artifactId is provided" });
        }
        if (appId != null && appId !== '' && !secureRegex.test(String(appId))) {
            return res.status(400).json({ error: "Invalid appId parameter" });
        }
    }

    try {
        logToFile(`[BUILD] Building ${pageCode}@${version}${artifactId ? ' artifact=' + artifactId : ''}...`);
        const buildOptions = artifactId
            ? { artifactId, sourceHash, appId: appId || null }
            : {};
        const result = await buildPage(pageCode, version, vueSource, category, logToFile, buildOptions);
        const distFile = typeof result === 'string' ? result : result.distFile;
        const payload = {
            success: true,
            distFile,
            message: result && result.idempotent
                ? 'Build artifact already exists (idempotent)'
                : 'Build completed successfully',
        };
        if (result && result.modulePath) {
            payload.modulePath = result.modulePath;
        }
        if (result && result.artifactId) {
            payload.artifactId = result.artifactId;
        }
        res.json(payload);
    } catch (err) {
        if (err && err.statusCode === 409) {
            logToFile(`[BUILD CONFLICT] ${err.message}`);
            return res.status(409).json({
                success: false,
                error: err.message,
                code: err.code || 'ARTIFACT_HASH_CONFLICT',
            });
        }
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

function requireBuildToken(req, res) {
    const token = req.headers['x-build-token'];
    // 【占位符】模拟构建服务鉴权 Token，非真实可用凭据；部署时请通过环境变量 BUILD_SECRET_TOKEN 覆盖
    const BUILD_SECRET_TOKEN = process.env.BUILD_SECRET_TOKEN || 'CHANGE_ME_BUILD_SERVICE_TOKEN';
    if (token !== BUILD_SECRET_TOKEN) {
        logToFile(`[SECURITY ERROR] Unauthorized artifacts attempt`);
        res.status(401).json({ error: 'Unauthorized access' });
        return false;
    }
    return true;
}

app.get('/artifacts/:artifactId', (req, res) => {
    if (!requireBuildToken(req, res)) {
        return;
    }
    const { artifactId } = req.params;
    if (!validateArtifactId(artifactId)) {
        return res.status(400).json({ error: 'Invalid artifactId' });
    }
    const index = readArtifactIndex(getDefaultOutputDir(), artifactId);
    if (!index) {
        return res.status(404).json({ error: 'Artifact not found' });
    }
    res.json({ success: true, ...index });
});

app.delete('/artifacts/:artifactId', (req, res) => {
    if (!requireBuildToken(req, res)) {
        return;
    }
    const { artifactId } = req.params;
    if (!validateArtifactId(artifactId)) {
        return res.status(400).json({ error: 'Invalid artifactId' });
    }
    try {
        const result = deleteArtifactById(getDefaultOutputDir(), artifactId);
        logToFile(`[ARTIFACT DELETE] artifactId=${artifactId} deleted=${result.deleted}`);
        res.json({ success: true, deleted: !!result.deleted });
    } catch (err) {
        logToFile(`[ARTIFACT DELETE ERROR] ${err.message}`);
        res.status(500).json({ success: false, error: err.message });
    }
});

app.post('/clone-app-artifacts', (req, res) => {
    if (!requireBuildToken(req, res)) {
        return;
    }
    const { sourceAppId, targetAppId } = req.body;
    if (!validateArtifactId(sourceAppId) || !validateArtifactId(targetAppId)) {
        return res.status(400).json({ error: 'Invalid sourceAppId or targetAppId' });
    }
    try {
        const result = cloneAppArtifacts(getDefaultOutputDir(), sourceAppId, targetAppId);
        logToFile(`[ARTIFACT CLONE] source=${sourceAppId} target=${targetAppId} copied=${result.copied}`);
        res.json(result);
    } catch (err) {
        logToFile(`[ARTIFACT CLONE ERROR] source=${sourceAppId} target=${targetAppId} error=${err.message}`);
        res.status(500).json({ success: false, error: err.message });
    }
});

app.post('/prototype/init', (req, res) => {
    if (!requireBuildToken(req, res)) {
        return;
    }
    const { appId } = req.body || {};
    if (!validateArtifactId(appId)) {
        return res.status(400).json({ error: 'Invalid appId' });
    }
    try {
        const result = ensurePrototypeDir(getDefaultOutputDir(), appId);
        logToFile(`[PROTOTYPE INIT] appId=${appId} dir=${result.dir} created=${result.created}`);
        res.json(result);
    } catch (err) {
        logToFile(`[PROTOTYPE INIT ERROR] appId=${appId} error=${err.message}`);
        res.status(500).json({ success: false, error: err.message });
    }
});

app.delete('/app-artifacts/:appId', (req, res) => {
    if (!requireBuildToken(req, res)) {
        return;
    }
    const { appId } = req.params;
    if (!validateArtifactId(appId)) {
        return res.status(400).json({ error: 'Invalid appId' });
    }
    try {
        const result = deleteAppArtifacts(getDefaultOutputDir(), appId);
        logToFile(`[APP ARTIFACT DELETE] appId=${appId} deleted=${result.deleted}`);
        res.json(result);
    } catch (err) {
        logToFile(`[APP ARTIFACT DELETE ERROR] appId=${appId} error=${err.message}`);
        res.status(500).json({ success: false, error: err.message });
    }
});

app.post('/generate-list-sfc', async (req, res) => {
    const token = req.headers['x-build-token'];
    // 【占位符】模拟构建服务鉴权 Token，非真实可用凭据；部署时请通过环境变量 BUILD_SECRET_TOKEN 覆盖
    const BUILD_SECRET_TOKEN = process.env.BUILD_SECRET_TOKEN || 'CHANGE_ME_BUILD_SERVICE_TOKEN';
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
