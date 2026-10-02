/**
 * 不可变构建产物：路径解析、索引读写、幂等/冲突判定、精确删除。
 * 可在无 Vite 环境下单测。
 */
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

const ARTIFACT_ID_REGEX = /^[a-zA-Z0-9_\-]+$/;
const SOURCE_HASH_REGEX = /^[a-fA-F0-9]{64}$/;

function getDefaultOutputDir() {
  return process.env.OUTPUT_DIR || path.resolve(__dirname, '../huidiandian-ui/public/modules');
}

function artifactsDir(outputDir) {
  return path.join(outputDir, '.artifacts');
}

function artifactIndexPath(outputDir, artifactId) {
  return path.join(artifactsDir(outputDir), `${artifactId}.json`);
}

function buildModulePath(category, pageCode, version, artifactId) {
  const cat = category || 'default';
  if (artifactId) {
    return `/modules/${cat}/${pageCode}/${version}/${artifactId}/remoteEntry.js`;
  }
  return `/modules/${cat}/${pageCode}/${version}/remoteEntry.js`;
}

/**
 * 解析工作区与最终产物目录。
 * @returns {{ workDir, finalDist, modulePath, appIdOrMain }}
 */
function resolveBuildPaths({
  outputDir,
  workspaceRoot,
  category,
  pageCode,
  version,
  artifactId,
  appId,
}) {
  const baseDir = outputDir || getDefaultOutputDir();
  const wsRoot = workspaceRoot || path.resolve(__dirname, 'workspace');
  const cat = category || 'default';
  const appIdOrMain = (appId && appId !== 'master' && String(appId).trim() !== '')
    ? String(appId).trim()
    : 'main';

  if (artifactId) {
    return {
      workDir: path.join(wsRoot, appIdOrMain, `${pageCode}_${version}_${artifactId}`),
      finalDist: path.join(baseDir, cat, pageCode, version, artifactId),
      modulePath: buildModulePath(cat, pageCode, version, artifactId),
      appIdOrMain,
    };
  }

  return {
    workDir: path.join(wsRoot, `${pageCode}_${version}`),
    finalDist: path.join(baseDir, cat, pageCode, version),
    modulePath: buildModulePath(cat, pageCode, version),
    appIdOrMain,
  };
}

function readArtifactIndex(outputDir, artifactId) {
  if (!artifactId) return null;
  const indexFile = artifactIndexPath(outputDir, artifactId);
  if (!fs.existsSync(indexFile)) {
    return null;
  }
  try {
    return JSON.parse(fs.readFileSync(indexFile, 'utf-8'));
  } catch (err) {
    throw new Error(`Failed to read artifact index ${artifactId}: ${err.message}`);
  }
}

function writeArtifactIndex(outputDir, artifactId, index) {
  const dir = artifactsDir(outputDir);
  fs.mkdirSync(dir, { recursive: true });
  const payload = {
    path: index.path,
    sourceHash: index.sourceHash,
    modulePath: index.modulePath,
    category: index.category,
    pageCode: index.pageCode,
    version: index.version,
    artifactId,
  };
  fs.writeFileSync(artifactIndexPath(outputDir, artifactId), JSON.stringify(payload, null, 2), 'utf-8');
  return payload;
}

/**
 * @returns {'hit'|'conflict'|'miss'}
 */
function checkArtifactIdempotency(existingIndex, sourceHash) {
  if (!existingIndex) {
    return 'miss';
  }
  if (existingIndex.sourceHash === sourceHash) {
    return 'hit';
  }
  return 'conflict';
}

/**
 * 将临时目录原子发布到最终目录（同文件系统 rename）。
 * 若最终目录已存在则抛错，避免覆盖有效产物。
 */
function atomicPublishDir(tempDir, finalDir) {
  if (!fs.existsSync(tempDir)) {
    throw new Error(`Temp build dir not found: ${tempDir}`);
  }
  if (fs.existsSync(finalDir)) {
    throw new Error(`Final artifact dir already exists: ${finalDir}`);
  }
  fs.mkdirSync(path.dirname(finalDir), { recursive: true });
  fs.renameSync(tempDir, finalDir);
}

/**
 * 按索引精确删除产物目录与索引；索引不存在也视为成功。
 * @returns {{ success: true, deleted: boolean, path?: string }}
 */
function deleteArtifactById(outputDir, artifactId) {
  const baseDir = outputDir || getDefaultOutputDir();
  const index = readArtifactIndex(baseDir, artifactId);
  const indexFile = artifactIndexPath(baseDir, artifactId);

  if (!index) {
    if (fs.existsSync(indexFile)) {
      fs.rmSync(indexFile, { force: true });
    }
    return { success: true, deleted: false };
  }

  if (index.path && fs.existsSync(index.path)) {
    fs.rmSync(index.path, { recursive: true, force: true });
  }
  if (fs.existsSync(indexFile)) {
    fs.rmSync(indexFile, { force: true });
  }
  return { success: true, deleted: true, path: index.path };
}

function validateArtifactId(artifactId) {
  return typeof artifactId === 'string' && ARTIFACT_ID_REGEX.test(artifactId);
}

function validateSourceHash(sourceHash) {
  return typeof sourceHash === 'string' && SOURCE_HASH_REGEX.test(sourceHash);
}

function createHashConflictError(artifactId) {
  const err = new Error(`Artifact ${artifactId} already exists with a different sourceHash`);
  err.statusCode = 409;
  err.code = 'ARTIFACT_HASH_CONFLICT';
  return err;
}

function listRemoteEntries(dir) {
  if (!fs.existsSync(dir)) {
    return [];
  }
  const entries = [];
  for (const item of fs.readdirSync(dir, { withFileTypes: true })) {
    const itemPath = path.join(dir, item.name);
    if (item.isDirectory()) {
      entries.push(...listRemoteEntries(itemPath));
    } else if (item.isFile() && item.name === 'remoteEntry.js') {
      entries.push(itemPath);
    }
  }
  return entries;
}

function toModulePath(appId, relativePath) {
  return `/modules/${appId}/${relativePath.split(path.sep).join('/')}`;
}

/**
 * 将一个子应用的不可变前端产物复制到另一个子应用目录。
 * 新产物使用新的 artifactId，避免删除目标页面时误删源应用产物。
 */
function cloneAppArtifacts(outputDir, sourceAppId, targetAppId) {
  const baseDir = outputDir || getDefaultOutputDir();
  if (!validateArtifactId(sourceAppId) || !validateArtifactId(targetAppId)) {
    throw new Error('Invalid sourceAppId or targetAppId');
  }
  if (sourceAppId === targetAppId) {
    throw new Error('sourceAppId and targetAppId must be different');
  }

  const sourceRoot = path.join(baseDir, sourceAppId);
  const targetRoot = path.join(baseDir, targetAppId);
  if (!fs.existsSync(sourceRoot)) {
    return { success: true, copied: 0, mappings: [] };
  }
  if (fs.existsSync(targetRoot)) {
    throw new Error(`Target app artifact directory already exists: ${targetRoot}`);
  }

  const mappings = [];
  const createdArtifactIds = [];
  try {
    for (const remoteEntry of listRemoteEntries(sourceRoot)) {
      const sourceArtifactDir = path.dirname(remoteEntry);
      const sourceArtifactId = path.basename(sourceArtifactDir);
      const sourceRelativeDir = path.relative(sourceRoot, sourceArtifactDir);
      const sourceModulePath = toModulePath(
        sourceAppId,
        path.join(sourceRelativeDir, 'remoteEntry.js')
      );
      const sourceIndex = validateArtifactId(sourceArtifactId)
        ? readArtifactIndex(baseDir, sourceArtifactId)
        : null;

      let targetRelativeDir = sourceRelativeDir;
      let targetArtifactId = null;
      if (sourceIndex && sourceIndex.modulePath === sourceModulePath) {
        targetArtifactId = crypto.randomUUID().replace(/-/g, '');
        const relativeParent = path.dirname(sourceRelativeDir);
        targetRelativeDir = path.join(relativeParent, targetArtifactId);
      }

      const targetArtifactDir = path.join(targetRoot, targetRelativeDir);
      fs.mkdirSync(path.dirname(targetArtifactDir), { recursive: true });
      fs.cpSync(sourceArtifactDir, targetArtifactDir, { recursive: true, errorOnExist: true });

      const targetModulePath = toModulePath(
        targetAppId,
        path.join(targetRelativeDir, 'remoteEntry.js')
      );
      if (targetArtifactId) {
        const targetCategory = sourceIndex.category === sourceAppId
          ? targetAppId
          : sourceIndex.category.replace(`${sourceAppId}/`, `${targetAppId}/`);
        writeArtifactIndex(baseDir, targetArtifactId, {
          path: targetArtifactDir,
          sourceHash: sourceIndex.sourceHash,
          modulePath: targetModulePath,
          category: targetCategory,
          pageCode: sourceIndex.pageCode,
          version: sourceIndex.version,
        });
        createdArtifactIds.push(targetArtifactId);
      }
      mappings.push({ sourceModulePath, targetModulePath });
    }
    return { success: true, copied: mappings.length, mappings };
  } catch (err) {
    fs.rmSync(targetRoot, { recursive: true, force: true });
    for (const artifactId of createdArtifactIds) {
      fs.rmSync(artifactIndexPath(baseDir, artifactId), { force: true });
    }
    throw err;
  }
}

function deleteAppArtifacts(outputDir, appId) {
  const baseDir = outputDir || getDefaultOutputDir();
  if (!validateArtifactId(appId)) {
    throw new Error('Invalid appId');
  }
  const appRoot = path.join(baseDir, appId);
  if (!fs.existsSync(appRoot)) {
    return { success: true, deleted: 0 };
  }

  let deleted = 0;
  for (const remoteEntry of listRemoteEntries(appRoot)) {
    const artifactId = path.basename(path.dirname(remoteEntry));
    if (!validateArtifactId(artifactId)) {
      continue;
    }
    const index = readArtifactIndex(baseDir, artifactId);
    if (index && index.modulePath && index.modulePath.startsWith(`/modules/${appId}/`)) {
      fs.rmSync(artifactIndexPath(baseDir, artifactId), { force: true });
      deleted++;
    }
  }
  fs.rmSync(appRoot, { recursive: true, force: true });
  return { success: true, deleted };
}

/**
 * 原型归档目录：`<outputDir>/<appId>/<appId>-prototype/`。
 *
 * 与已发布的页面模块同级。前端工程的 `public/` 被原样静态托管，所以这个目录
 * 下的 `index.html` 可以直接用 URL 打开，DSH 工作区产出的系统原型归档到这里。
 * @param {string} [outputDir] 输出根，缺省为 {@link getDefaultOutputDir}
 * @param {string} appId 应用标识（appKey）
 * @returns {string} 原型归档目录的绝对路径
 */
function prototypeDirOf(outputDir, appId) {
  const baseDir = outputDir || getDefaultOutputDir();
  if (!validateArtifactId(appId)) {
    throw new Error('Invalid appId');
  }
  return path.join(baseDir, appId, `${appId}-prototype`);
}

/**
 * 幂等创建原型归档目录。
 * @param {string} [outputDir] 输出根，缺省为 {@link getDefaultOutputDir}
 * @param {string} appId 应用标识（appKey）
 * @returns {{ success: boolean, dir: string, created: boolean }} 目录路径与是否新建
 */
function ensurePrototypeDir(outputDir, appId) {
  const dir = prototypeDirOf(outputDir, appId);
  const created = !fs.existsSync(dir);
  fs.mkdirSync(dir, { recursive: true });
  return { success: true, dir, created };
}

module.exports = {
  ARTIFACT_ID_REGEX,
  SOURCE_HASH_REGEX,
  getDefaultOutputDir,
  artifactsDir,
  artifactIndexPath,
  buildModulePath,
  resolveBuildPaths,
  readArtifactIndex,
  writeArtifactIndex,
  checkArtifactIdempotency,
  atomicPublishDir,
  deleteArtifactById,
  validateArtifactId,
  validateSourceHash,
  createHashConflictError,
  cloneAppArtifacts,
  deleteAppArtifacts,
  prototypeDirOf,
  ensurePrototypeDir,
};
