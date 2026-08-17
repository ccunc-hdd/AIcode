/**
 * artifact 路径/索引/幂等/删除 单测（不跑 Vite）。
 * 运行：node test-artifact.js
 */
const assert = require('assert');
const fs = require('fs');
const os = require('os');
const path = require('path');
const {
  resolveBuildPaths,
  buildModulePath,
  writeArtifactIndex,
  readArtifactIndex,
  checkArtifactIdempotency,
  deleteArtifactById,
  atomicPublishDir,
  createHashConflictError,
  validateArtifactId,
  validateSourceHash,
  cloneAppArtifacts,
  deleteAppArtifacts,
} = require('./artifact.js');

const HASH_A = 'a'.repeat(64);
const HASH_B = 'b'.repeat(64);

function mkTempOutput() {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'lc-artifact-'));
  return dir;
}

function testResolvePaths() {
  const outputDir = '/tmp/modules';
  const workspaceRoot = '/tmp/ws';
  const legacy = resolveBuildPaths({
    outputDir,
    workspaceRoot,
    category: 'main/orders',
    pageCode: 'page1',
    version: 'v1',
  });
  assert.strictEqual(legacy.finalDist, path.join(outputDir, 'main/orders', 'page1', 'v1'));
  assert.strictEqual(legacy.workDir, path.join(workspaceRoot, 'page1_v1'));
  assert.strictEqual(legacy.modulePath, '/modules/main/orders/page1/v1/remoteEntry.js');

  const withArt = resolveBuildPaths({
    outputDir,
    workspaceRoot,
    category: 'main/orders',
    pageCode: 'page1',
    version: 'v1',
    artifactId: 'art123',
    appId: 'tenantA',
  });
  assert.strictEqual(
    withArt.finalDist,
    path.join(outputDir, 'main/orders', 'page1', 'v1', 'art123')
  );
  assert.strictEqual(
    withArt.workDir,
    path.join(workspaceRoot, 'tenantA', 'page1_v1_art123')
  );
  assert.strictEqual(
    withArt.modulePath,
    '/modules/main/orders/page1/v1/art123/remoteEntry.js'
  );

  const masterApp = resolveBuildPaths({
    outputDir,
    workspaceRoot,
    category: 'c',
    pageCode: 'p',
    version: '1',
    artifactId: 'x',
    appId: 'master',
  });
  assert.ok(masterApp.workDir.includes(`${path.sep}main${path.sep}`));
  console.log('[OK] resolveBuildPaths');
}

function testIdempotentAndConflict() {
  const outputDir = mkTempOutput();
  const artifactId = 'idempotent1';
  const modulePath = buildModulePath('main/t', 'p', 'v1', artifactId);
  const distPath = path.join(outputDir, 'main/t', 'p', 'v1', artifactId);
  fs.mkdirSync(distPath, { recursive: true });
  fs.writeFileSync(path.join(distPath, 'remoteEntry.js'), 'export {};');

  writeArtifactIndex(outputDir, artifactId, {
    path: distPath,
    sourceHash: HASH_A,
    modulePath,
    category: 'main/t',
    pageCode: 'p',
    version: 'v1',
  });

  const existing = readArtifactIndex(outputDir, artifactId);
  assert.ok(existing);
  assert.strictEqual(checkArtifactIdempotency(existing, HASH_A), 'hit');
  assert.strictEqual(checkArtifactIdempotency(existing, HASH_B), 'conflict');
  assert.strictEqual(checkArtifactIdempotency(null, HASH_A), 'miss');

  const err = createHashConflictError(artifactId);
  assert.strictEqual(err.statusCode, 409);

  fs.rmSync(outputDir, { recursive: true, force: true });
  console.log('[OK] idempotent + 409 conflict');
}

function testDeleteMissingAndExisting() {
  const outputDir = mkTempOutput();

  const missing = deleteArtifactById(outputDir, 'not-exists-id');
  assert.strictEqual(missing.success, true);
  assert.strictEqual(missing.deleted, false);

  const artifactId = 'to-delete';
  const distPath = path.join(outputDir, 'main', 'p', 'v1', artifactId);
  fs.mkdirSync(distPath, { recursive: true });
  fs.writeFileSync(path.join(distPath, 'remoteEntry.js'), 'export {};');
  writeArtifactIndex(outputDir, artifactId, {
    path: distPath,
    sourceHash: HASH_A,
    modulePath: buildModulePath('main', 'p', 'v1', artifactId),
    category: 'main',
    pageCode: 'p',
    version: 'v1',
  });

  const deleted = deleteArtifactById(outputDir, artifactId);
  assert.strictEqual(deleted.success, true);
  assert.strictEqual(deleted.deleted, true);
  assert.ok(!fs.existsSync(distPath));
  assert.strictEqual(readArtifactIndex(outputDir, artifactId), null);

  // 再次删除仍成功
  const again = deleteArtifactById(outputDir, artifactId);
  assert.strictEqual(again.success, true);
  assert.strictEqual(again.deleted, false);

  fs.rmSync(outputDir, { recursive: true, force: true });
  console.log('[OK] DELETE missing/existing');
}

function testAtomicPublish() {
  const outputDir = mkTempOutput();
  const parent = path.join(outputDir, 'cat', 'p', 'v1');
  const tempDir = path.join(parent, '.tmp_art');
  const finalDir = path.join(parent, 'art');
  fs.mkdirSync(tempDir, { recursive: true });
  fs.writeFileSync(path.join(tempDir, 'remoteEntry.js'), 'ok');
  atomicPublishDir(tempDir, finalDir);
  assert.ok(fs.existsSync(path.join(finalDir, 'remoteEntry.js')));
  assert.ok(!fs.existsSync(tempDir));

  let threw = false;
  try {
    const temp2 = path.join(parent, '.tmp_art2');
    fs.mkdirSync(temp2, { recursive: true });
    atomicPublishDir(temp2, finalDir);
  } catch (e) {
    threw = true;
  }
  assert.ok(threw, 'should refuse overwrite of existing final dir');

  fs.rmSync(outputDir, { recursive: true, force: true });
  console.log('[OK] atomicPublishDir');
}

function testValidators() {
  assert.ok(validateArtifactId('1234567890123456789'));
  assert.ok(!validateArtifactId('../x'));
  assert.ok(validateSourceHash(HASH_A));
  assert.ok(!validateSourceHash('abc'));
  console.log('[OK] validators');
}

function testCloneAppArtifacts() {
  const outputDir = mkTempOutput();
  const sourceAppId = 'sourceApp';
  const targetAppId = 'targetApp';
  const sourceArtifactId = 'sourceArtifact';
  const sourceDist = path.join(
    outputDir,
    sourceAppId,
    'orders',
    'page1',
    'v1',
    sourceArtifactId
  );
  fs.mkdirSync(sourceDist, { recursive: true });
  fs.writeFileSync(path.join(sourceDist, 'remoteEntry.js'), 'export {};');
  const sourceModulePath = buildModulePath(
    `${sourceAppId}/orders`,
    'page1',
    'v1',
    sourceArtifactId
  );
  writeArtifactIndex(outputDir, sourceArtifactId, {
    path: sourceDist,
    sourceHash: HASH_A,
    modulePath: sourceModulePath,
    category: `${sourceAppId}/orders`,
    pageCode: 'page1',
    version: 'v1',
  });

  const result = cloneAppArtifacts(outputDir, sourceAppId, targetAppId);
  assert.strictEqual(result.copied, 1);
  assert.strictEqual(result.mappings[0].sourceModulePath, sourceModulePath);
  assert.notStrictEqual(result.mappings[0].targetModulePath, sourceModulePath);
  assert.ok(result.mappings[0].targetModulePath.startsWith(`/modules/${targetAppId}/orders/`));

  const targetParts = result.mappings[0].targetModulePath.split('/');
  const targetArtifactId = targetParts[targetParts.length - 2];
  assert.notStrictEqual(targetArtifactId, sourceArtifactId);
  const targetIndex = readArtifactIndex(outputDir, targetArtifactId);
  assert.ok(targetIndex);
  assert.strictEqual(targetIndex.sourceHash, HASH_A);
  assert.strictEqual(targetIndex.category, `${targetAppId}/orders`);
  assert.ok(fs.existsSync(path.join(targetIndex.path, 'remoteEntry.js')));
  assert.ok(fs.existsSync(path.join(sourceDist, 'remoteEntry.js')));

  const deleteResult = deleteAppArtifacts(outputDir, targetAppId);
  assert.strictEqual(deleteResult.deleted, 1);
  assert.strictEqual(readArtifactIndex(outputDir, targetArtifactId), null);
  assert.ok(!fs.existsSync(path.join(outputDir, targetAppId)));
  assert.ok(fs.existsSync(path.join(sourceDist, 'remoteEntry.js')));

  fs.rmSync(outputDir, { recursive: true, force: true });
  console.log('[OK] cloneAppArtifacts');
}

function main() {
  testResolvePaths();
  testIdempotentAndConflict();
  testDeleteMissingAndExisting();
  testAtomicPublish();
  testValidators();
  testCloneAppArtifacts();
  console.log('\nAll artifact tests passed.');
}

main();
