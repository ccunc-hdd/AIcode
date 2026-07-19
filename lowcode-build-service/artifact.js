/**
 * 不可变构建产物：路径解析、索引读写、幂等/冲突判定、精确删除。
 * 可在无 Vite 环境下单测。
 */
const fs = require('fs');
const path = require('path');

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
};
