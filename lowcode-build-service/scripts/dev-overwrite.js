#!/usr/bin/env node
'use strict';

/**
 * dev-overwrite.js — 本地实体源码「一键编译并覆盖最新版本产物 + 同步数据库源码」
 *
 * 场景（本机开发专用的"版本冻结"覆盖工作流）：
 *   - 源码：C:\chen\work\dynamic\{appKey}\{业务目录}\{页面}.vue（可用 --src-root 修改）
 *   - 平台版本不迭代：不升 version、不新建 artifactId、不动 registry；
 *   - 覆盖产物：把编译出的 3 个文件（remoteEntry.js / page.js / page.css）
 *     覆盖到「最新版本目录」下已存在的 artifactId 目录；
 *   - 同步数据库：更新 sys_lc_page_source.vue_source（编辑态源码，带乐观锁 version+1）
 *     与 sys_lc_page_version.vue_source（同版本快照）——否则平台内再次「编译发布」
 *     会用 DB 旧源码把产物覆盖回去。
 *
 * 用法（在 lowcode-build-service 目录下执行）：
 *   node scripts/dev-overwrite.js --app e86enb --page lc_xxkc/list
 *   node scripts/dev-overwrite.js --app e86enb --page lc_xxkc/list --artifact 367929765602136064
 *   node scripts/dev-overwrite.js --app e86enb --all --dry              # 批量预览
 *   node scripts/dev-overwrite.js --src C:\chen\work\dynamic\e86enb\lc_xxkc\list.vue
 *   node scripts/dev-overwrite.js --app e86enb --page lc_xxkc/list --sql sql/e86enb_sync_demo.sql
 *
 * 选项说明：
 *   --app <appKey>       应用标识（如 e86enb）；给 --src 时可省略（自动从路径推导）
 *   --page <目录/页面>    页面相对路径（如 lc_xxkc/list）
 *   --all                批量：处理 {srcRoot}/{app} 下全部 .vue
 *   --src <文件>          直接指定源码文件绝对路径（与 --page 二选一）
 *   --src-root <目录>     源码根目录，默认 C:\chen\work\dynamic
 *   --artifact <id>      仅覆盖指定 artifactId 目录（默认：最新版本下全部 artifactId 目录）
 *   --dry                仅预览（产物目标 + 数据库目标行），不做任何写操作
 *   --verbose            打印编译服务完整日志
 *   --no-db              跳过数据库同步（仅覆盖产物文件）
 *   --db-only            仅同步数据库源码（不编译、不覆盖产物）
 *   --sql <file>         额外生成生产库同步 SQL（幂等；只读定位、不执行；批量追加到同一文件）
 *
 * 数据库连接（默认本地 33080，可用环境变量覆盖）：
 *   DB_HOST=127.0.0.1  DB_PORT=33080  DB_USER=root  DB_PASSWORD=root  DB_NAME=db_<appKey>
 *
 * 定位规则：
 *   - 业务目录名（如 lc_xxkc）= sys_lc_model_table.table_name → model_id；
 *   - 模板页（业务目录为 category_id，如 343400000000000001）→ model_id IS NULL，按 page_category 定位；
 *   - source/version 均按 page_code + terminal_type='pc' +（model_id 或 page_category）唯一定位。
 *
 * 提示：
 *   - 覆盖完成后在 .scratch/ 生成 sha256 清单（相对 modules/），供本地核对与生产上传校验：
 *       cd huidiandian-ui/public/modules && sha256sum -c <清单文件>
 *   - 若之后在平台内重新「发布」该页面，平台会生成新 artifactId 目录并更新 registry，
 *     届时前端以平台新记录为准，本覆盖自然被替代（可再次执行本脚本覆盖新目录）。
 */

const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

const { buildPage } = require('../build.js');
const { getDefaultOutputDir, artifactIndexPath } = require('../artifact.js');

const THREE_FILES = ['remoteEntry.js', 'page.js', 'page.css'];
const VERSION_RE = /^v(\d+)\.(\d+)\.(\d+)$/;
const ARTIFACT_RE = /^[A-Za-z0-9_-]+$/;
const REPO_ROOT = path.resolve(__dirname, '..', '..');
const SERVICE_ROOT = path.resolve(__dirname, '..');
const DEFAULT_SRC_ROOT = 'C:\\chen\\work\\dynamic';

/* ------------------------------------------------------------------ */
/* 参数解析与通用工具                                                    */
/* ------------------------------------------------------------------ */

function parseArgs(argv) {
  const opts = {
    app: null,
    page: null,
    all: false,
    src: null,
    srcRoot: DEFAULT_SRC_ROOT,
    artifact: null,
    dry: false,
    verbose: false,
    noDb: false,
    dbOnly: false,
    sql: null,
  };
  for (let i = 2; i < argv.length; i++) {
    const a = argv[i];
    switch (a) {
      case '--app': opts.app = argv[++i]; break;
      case '--page': opts.page = argv[++i]; break;
      case '--all': opts.all = true; break;
      case '--src': opts.src = argv[++i]; break;
      case '--src-root': opts.srcRoot = argv[++i]; break;
      case '--artifact': opts.artifact = argv[++i]; break;
      case '--dry': opts.dry = true; break;
      case '--verbose': opts.verbose = true; break;
      case '--no-db': opts.noDb = true; break;
      case '--db-only': opts.dbOnly = true; break;
      case '--sql': opts.sql = argv[++i]; break;
      default:
        console.error(`未知参数: ${a}`);
        printUsage();
        process.exit(1);
    }
  }
  return opts;
}

function printUsage() {
  console.error('用法:');
  console.error('  node scripts/dev-overwrite.js --app <appKey> --page <业务目录/页面> [选项]');
  console.error('  node scripts/dev-overwrite.js --app <appKey> --all [选项]');
  console.error('  node scripts/dev-overwrite.js --src <vue 绝对路径> [选项]');
  console.error('选项: --artifact <id> --dry --verbose --no-db --db-only --sql <file> --src-root <dir>');
}

function normalizePageRel(input) {
  return String(input || '').replace(/\\/g, '/').replace(/^\/+|\/+$/g, '');
}

function listDirs(dir) {
  if (!fs.existsSync(dir)) return [];
  return fs.readdirSync(dir, { withFileTypes: true })
    .filter((d) => d.isDirectory())
    .map((d) => d.name);
}

function cmpVersion(a, b) {
  const ma = VERSION_RE.exec(a);
  const mb = VERSION_RE.exec(b);
  if (!ma || !mb) return 0;
  for (let i = 1; i <= 3; i++) {
    const d = Number(ma[i]) - Number(mb[i]);
    if (d !== 0) return d;
  }
  return 0;
}

function sha256Buf(buf) {
  return crypto.createHash('sha256').update(buf).digest('hex');
}

function toPosix(p) {
  return p.replace(/\\/g, '/');
}

function walkVueFiles(dir, base, out) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    if (entry.name.startsWith('.')) continue;
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      walkVueFiles(full, base, out);
    } else if (entry.isFile() && entry.name.toLowerCase().endsWith('.vue')) {
      out.push(toPosix(path.relative(base, full)).replace(/\.vue$/i, ''));
    }
  }
  return out;
}

/** 读取源码并统一为 \n 行尾（与 DB 既有 vue_source 风格一致，避免行尾差异） */
function readVueSource(srcFile) {
  return fs.readFileSync(srcFile, 'utf8').replace(/^\uFEFF/, '').replace(/\r\n/g, '\n');
}

/* ------------------------------------------------------------------ */
/* 数据库：定位与同步                                                   */
/* ------------------------------------------------------------------ */

async function connectDb(app) {
  let mysql;
  try {
    mysql = require('mysql2/promise');
  } catch (e) {
    throw new Error('缺少 mysql2 依赖，请先在 lowcode-build-service 目录执行: npm install mysql2 --save');
  }
  return mysql.createConnection({
    host: process.env.DB_HOST || '127.0.0.1',
    port: Number(process.env.DB_PORT || 33080),
    user: process.env.DB_USER || 'root',
    password: process.env.DB_PASSWORD || 'root',
    database: process.env.DB_NAME || `db_${app}`,
    charset: 'utf8mb4',
    supportBigNumbers: true,
    bigNumberStrings: true,
  });
}

/**
 * 唯一定位 DB 目标行。
 * @returns {{ modelId: string|null, pageCategory: string|null, source: object, versions: object[] }}
 */
async function resolveDbTarget(conn, pageCode, catalogSegs, version) {
  const cat = catalogSegs[0] || null;
  let modelId = null;
  let pageCategory = null;

  if (cat) {
    const [mrows] = await conn.query(
      "SELECT id FROM sys_lc_model_table WHERE table_name = ? AND del_flag = '0' LIMIT 2",
      [cat]
    );
    if (mrows.length === 1) {
      modelId = String(mrows[0].id);
    } else if (mrows.length > 1) {
      throw new Error(`sys_lc_model_table 中 table_name='${cat}' 存在多行，无法唯一定位`);
    }
    if (!modelId) pageCategory = cat;
  }

  let sourceRows;
  if (modelId) {
    [sourceRows] = await conn.query(
      "SELECT id, page_name, version, CHAR_LENGTH(vue_source) AS len FROM sys_lc_page_source WHERE page_code = ? AND terminal_type = 'pc' AND model_id = ? LIMIT 2",
      [pageCode, modelId]
    );
  } else if (pageCategory) {
    [sourceRows] = await conn.query(
      "SELECT id, page_name, version, CHAR_LENGTH(vue_source) AS len FROM sys_lc_page_source WHERE page_code = ? AND terminal_type = 'pc' AND page_category = ? AND model_id IS NULL LIMIT 2",
      [pageCode, pageCategory]
    );
  } else {
    throw new Error('无法定位 DB 行：源码路径无业务目录且未匹配到业务模型');
  }
  if (sourceRows.length !== 1) {
    throw new Error(`sys_lc_page_source 定位到 ${sourceRows.length} 行（需唯一），请人工确认 page_code/model_id`);
  }

  let versionRows;
  if (modelId) {
    [versionRows] = await conn.query(
      "SELECT id, version_num, module_path, CHAR_LENGTH(vue_source) AS len FROM sys_lc_page_version WHERE page_code = ? AND version_num = ? AND terminal_type = 'pc' AND model_id = ?",
      [pageCode, version, modelId]
    );
  } else {
    [versionRows] = await conn.query(
      "SELECT id, version_num, module_path, CHAR_LENGTH(vue_source) AS len FROM sys_lc_page_version WHERE page_code = ? AND version_num = ? AND terminal_type = 'pc' AND model_id IS NULL",
      [pageCode, version]
    );
  }

  return { modelId, pageCategory, source: sourceRows[0], versions: versionRows };
}

/** 同步 vue_source：source 表（乐观锁 +1）+ version 表快照 */
async function applyDbUpdate(conn, pageCode, version, target, vueSource) {
  const [r1] = await conn.query(
    "UPDATE sys_lc_page_source SET vue_source = ?, version = version + 1, update_by = 'local-dev', update_time = NOW() WHERE id = ? AND version = ?",
    [vueSource, target.source.id, target.source.version]
  );

  let versionAffected = 0;
  if (target.modelId) {
    const [r2] = await conn.query(
      "UPDATE sys_lc_page_version SET vue_source = ?, update_by = 'local-dev', update_time = NOW() WHERE page_code = ? AND version_num = ? AND terminal_type = 'pc' AND model_id = ?",
      [vueSource, pageCode, version, target.modelId]
    );
    versionAffected = r2.affectedRows;
  } else {
    const [r2] = await conn.query(
      "UPDATE sys_lc_page_version SET vue_source = ?, update_by = 'local-dev', update_time = NOW() WHERE page_code = ? AND version_num = ? AND terminal_type = 'pc' AND model_id IS NULL",
      [vueSource, pageCode, version]
    );
    versionAffected = r2.affectedRows;
  }
  return { sourceAffected: r1.affectedRows, versionAffected };
}

/* ------------------------------------------------------------------ */
/* 生产 SQL 生成                                                        */
/* ------------------------------------------------------------------ */

function escapeSqlString(s) {
  return String(s).replace(/\\/g, '\\\\').replace(/'/g, "\\'").replace(/\u0000/g, '\\0');
}

function buildProductionSql({ app, pageCode, version, target, vueSource }) {
  const whereSource = target.modelId
    ? `page_code = '${pageCode}' AND terminal_type = 'pc' AND model_id = ${target.modelId}`
    : `page_code = '${pageCode}' AND terminal_type = 'pc' AND page_category = '${target.pageCategory}' AND model_id IS NULL`;
  const whereVersion = target.modelId
    ? `page_code = '${pageCode}' AND version_num = '${version}' AND terminal_type = 'pc' AND model_id = ${target.modelId}`
    : `page_code = '${pageCode}' AND version_num = '${version}' AND terminal_type = 'pc' AND model_id IS NULL`;

  const sql = [];
  sql.push('-- ---------------------------------------------------------------------');
  sql.push(`-- [${app}] ${pageCode} @ ${version}  生产库源码同步（幂等，可重复执行）`);
  sql.push('-- 背景：平台内再次「编译发布」会以 DB vue_source 为准，故生产库需与本地源码同步；');
  sql.push('--       产物 3 文件（remoteEntry.js / page.js / page.css）另按覆盖方式同步到生产 modules/ 同名目录。');
  sql.push('-- 执行：mysql --default-character-set=utf8mb4 -h<HOST> -P<PORT> -uroot -p <DB> < 本文件');
  sql.push('-- ---------------------------------------------------------------------');
  sql.push('');
  sql.push('-- 【1/3】编辑态源码（sys_lc_page_source，乐观锁 +1）');
  sql.push(`UPDATE sys_lc_page_source
SET vue_source = '${escapeSqlString(vueSource)}', version = version + 1, update_by = 'local-dev', update_time = NOW()
WHERE ${whereSource};`);
  sql.push('');
  sql.push('-- 【2/3】同版本快照（sys_lc_page_version）');
  sql.push(`UPDATE sys_lc_page_version
SET vue_source = '${escapeSqlString(vueSource)}', update_by = 'local-dev', update_time = NOW()
WHERE ${whereVersion};`);
  sql.push('');
  sql.push('-- 【3/3】验证（应各返回 1 行，len 与本地源码字符数一致）');
  sql.push(`SELECT id, page_code, page_name, version, update_time, CHAR_LENGTH(vue_source) AS len FROM sys_lc_page_source WHERE ${whereSource};`);
  sql.push(`SELECT id, page_code, version_num, module_path, update_time, CHAR_LENGTH(vue_source) AS len FROM sys_lc_page_version WHERE ${whereVersion};`);
  sql.push('');
  return sql.join('\n');
}

/* ------------------------------------------------------------------ */
/* 单页处理                                                             */
/* ------------------------------------------------------------------ */

async function processPage(opts, app, pageRel, ctx) {
  const { modulesRoot, manifestLines, sqlChunks } = ctx;
  const segs = pageRel.split('/');
  const pageCode = segs[segs.length - 1];
  const catalogSegs = segs.slice(0, -1);
  const category = [app, ...catalogSegs].join('/');
  const relPage = `${app}/${pageRel}`;

  const srcFile = path.join(opts.srcRoot, app, ...catalogSegs, pageCode + '.vue');
  if (!fs.existsSync(srcFile)) {
    return { status: 'skip', reason: `源码不存在: ${srcFile}` };
  }

  console.log('');
  console.log(`── ${relPage} ─────────────────────────────`);
  console.log(`  源码       ${srcFile}`);

  /* ---------- 产物定位（非 --db-only） ---------- */
  let version = null;
  let artifactDirs = [];
  let versionDir = null;
  if (!opts.dbOnly) {
    const pageDir = path.join(modulesRoot, app, ...catalogSegs, pageCode);
    if (!fs.existsSync(pageDir)) {
      return { status: 'skip', reason: `无对应产物目录: ${toPosix(path.relative(modulesRoot, pageDir))}` };
    }
    const allVersions = listDirs(pageDir).filter((n) => VERSION_RE.test(n)).sort(cmpVersion);
    version = allVersions.length ? allVersions[allVersions.length - 1] : null;
    if (!version) {
      return { status: 'skip', reason: `产物目录下无版本目录: ${toPosix(path.relative(modulesRoot, pageDir))}` };
    }
    versionDir = path.join(pageDir, version);
    artifactDirs = listDirs(versionDir).filter((n) => !n.startsWith('.') && ARTIFACT_RE.test(n));
    if (opts.artifact) {
      artifactDirs = artifactDirs.filter((n) => n === opts.artifact);
      if (!artifactDirs.length) {
        return { status: 'skip', reason: `指定 artifactId 不存在: ${opts.artifact} @ ${toPosix(path.relative(modulesRoot, versionDir))}` };
      }
    }
    if (!artifactDirs.length) {
      return { status: 'skip', reason: `最新版本下无 artifactId 目录: ${toPosix(path.relative(modulesRoot, versionDir))}` };
    }
    console.log(`  最新版本   ${version}${allVersions.length > 1 ? `（该页共 ${allVersions.length} 个版本：${allVersions.join('、')}）` : ''}`);
    console.log(`  覆盖目标   ${artifactDirs.length} 个 artifactId 目录：`);
    for (const id of artifactDirs) {
      console.log(`    - ${toPosix(path.relative(modulesRoot, path.join(versionDir, id)))}`);
    }
  } else {
    // --db-only：版本取产物目录最大版本（仅用于定位 version 表行）
    const pageDir = path.join(modulesRoot, app, ...catalogSegs, pageCode);
    const allVersions = listDirs(pageDir).filter((n) => VERSION_RE.test(n)).sort(cmpVersion);
    version = allVersions.length ? allVersions[allVersions.length - 1] : null;
    if (!version) {
      return { status: 'skip', reason: `无法确定版本（产物目录不存在或无版本目录）: ${toPosix(path.relative(modulesRoot, pageDir))}` };
    }
    console.log(`  模式       --db-only（仅同步数据库；版本取 ${version}）`);
  }

  const vueSource = readVueSource(srcFile);
  if (!vueSource.trim()) {
    return { status: 'fail', reason: `源码为空: ${srcFile}` };
  }

  /* ---------- DB 定位（--dry 也执行；--no-db 跳过） ---------- */
  let dbTarget = null;
  let dbConn = null;
  if (!opts.noDb) {
    try {
      dbConn = await connectDb(app);
      dbTarget = await resolveDbTarget(dbConn, pageCode, catalogSegs, version);
      const key = dbTarget.modelId ? `model_id=${dbTarget.modelId}` : `page_category=${dbTarget.pageCategory}`;
      console.log(`  DB 目标    ${key} | source id=${dbTarget.source.id}（${dbTarget.source.page_name}，version=${dbTarget.source.version}，len ${dbTarget.source.len}）`);
      console.log(`             version 记录 ${dbTarget.versions.length} 行${dbTarget.versions.length ? `：${dbTarget.versions.map((v) => `${v.version_num}(len ${v.len})`).join('、')}` : '（无，快照同步将跳过）'}`);
    } catch (err) {
      if (dbConn) { try { await dbConn.end(); } catch (_) { /* ignore */ } dbConn = null; }
      return { status: 'fail', reason: `DB 定位失败: ${err.message}` };
    }
  }

  if (opts.dry) {
    if (dbConn) { try { await dbConn.end(); } catch (_) { /* ignore */ } }
    return { status: 'dry', dbSkipped: opts.noDb };
  }

  let ok = true;
  let reason = null;
  let builtDir = null;
  const tmpId = `devtmp${Date.now()}${Math.floor(Math.random() * 900) + 100}`;

  /* ---------- 产物编译覆盖（非 --db-only） ---------- */
  if (!opts.dbOnly) {
    const sourceHash = sha256Buf(Buffer.from(vueSource, 'utf8'));
    console.log(`  编译中…（临时 artifactId: ${tmpId}，不生成新版本记录）`);
    try {
      const result = await buildPage(
        pageCode,
        version,
        vueSource,
        category,
        opts.verbose ? (msg) => console.log(`    ${msg}`) : () => {},
        { artifactId: tmpId, sourceHash, appId: app }
      );
      builtDir = result.distFile;

      for (const f of THREE_FILES) {
        if (!fs.existsSync(path.join(builtDir, f))) {
          throw new Error(`编译产物缺少 ${f}: ${builtDir}`);
        }
      }

      const fileHashes = {};
      for (const f of THREE_FILES) {
        fileHashes[f] = sha256Buf(fs.readFileSync(path.join(builtDir, f)));
      }

      for (const id of artifactDirs) {
        const targetDir = path.join(versionDir, id);
        for (const f of THREE_FILES) {
          fs.copyFileSync(path.join(builtDir, f), path.join(targetDir, f));
          manifestLines.push(`${fileHashes[f]}  ${toPosix(path.relative(modulesRoot, path.join(targetDir, f)))}`);
        }
      }
      console.log(`  [产物覆盖] ${artifactDirs.length} 个目录 × 3 文件（page.js ${fileHashes['page.js'].slice(0, 12)}…）`);
    } catch (err) {
      ok = false;
      reason = `产物覆盖失败: ${err.message}`;
      console.error(`  [产物覆盖] 失败: ${err.message}`);
    } finally {
      if (builtDir) {
        try { fs.rmSync(builtDir, { recursive: true, force: true }); } catch (_) { /* ignore */ }
      }
      try { fs.rmSync(artifactIndexPath(modulesRoot, tmpId), { force: true }); } catch (_) { /* ignore */ }
      try {
        fs.rmSync(path.join(SERVICE_ROOT, 'workspace', app, `${pageCode}_${version}_${tmpId}`), { recursive: true, force: true });
      } catch (_) { /* ignore */ }
    }
  }

  /* ---------- DB 同步 ---------- */
  if (!opts.noDb && dbConn) {
    if (ok) {
      try {
        const affected = await applyDbUpdate(dbConn, pageCode, version, dbTarget, vueSource);
        if (affected.sourceAffected === 0) {
          ok = false;
          reason = 'DB 同步失败: sys_lc_page_source 乐观锁 CAS 未命中（并发修改），请重跑';
          console.error(`  [DB 同步] 失败: ${reason}`);
        } else {
          console.log(`  [DB 同步] sys_lc_page_source version ${dbTarget.source.version} -> ${dbTarget.source.version + 1}；version 快照更新 ${affected.versionAffected} 行`);
        }
      } catch (err) {
        ok = false;
        reason = `DB 同步失败: ${err.message}（产物已覆盖，可重跑本命令或加 --db-only）`;
        console.error(`  [DB 同步] 失败: ${err.message}`);
      }
    }
    try { await dbConn.end(); } catch (_) { /* ignore */ }
  }

  /* ---------- 生产 SQL 生成 ---------- */
  if (opts.sql && dbTarget) {
    sqlChunks.push(buildProductionSql({ app, pageCode, version, target: dbTarget, vueSource }));
    console.log(`  [SQL] 已生成 ${relPage} @ ${version} 的生产同步 SQL 片段`);
  }

  if (!ok) return { status: 'fail', reason };
  return { status: 'ok', pageCode, version };
}

/* ------------------------------------------------------------------ */
/* 主流程                                                               */
/* ------------------------------------------------------------------ */

async function main() {
  const opts = parseArgs(process.argv);
  const modulesRoot = getDefaultOutputDir();

  let targets = [];
  if (opts.src) {
    const abs = path.resolve(opts.src);
    const rel = path.relative(path.resolve(opts.srcRoot), abs);
    if (rel.startsWith('..') || path.isAbsolute(rel)) {
      console.error(`--src 必须位于源码根目录 ${opts.srcRoot} 内: ${abs}`);
      process.exit(1);
    }
    const segs = rel.split(path.sep);
    const appFromSrc = segs[0];
    const pageFromSrc = normalizePageRel(segs.slice(1).join('/').replace(/\.vue$/i, ''));
    if (opts.app && opts.app !== appFromSrc) {
      console.error(`--app(${opts.app}) 与 --src 推导的应用(${appFromSrc}) 不一致`);
      process.exit(1);
    }
    if (!pageFromSrc) {
      console.error('--src 需指向 {srcRoot}/{appKey}/{业务目录}/{页面}.vue');
      process.exit(1);
    }
    targets.push({ app: appFromSrc, page: pageFromSrc });
  } else if (opts.all) {
    if (!opts.app) { console.error('--all 需要 --app'); process.exit(1); }
    const appDir = path.join(opts.srcRoot, opts.app);
    if (!fs.existsSync(appDir)) { console.error(`源码目录不存在: ${appDir}`); process.exit(1); }
    const pages = walkVueFiles(appDir, appDir, []);
    if (!pages.length) { console.error(`未发现 .vue 源码: ${appDir}`); process.exit(1); }
    targets = pages.map((p) => ({ app: opts.app, page: p }));
  } else {
    if (!opts.app || !opts.page) {
      printUsage();
      process.exit(1);
    }
    targets.push({ app: opts.app, page: normalizePageRel(opts.page) });
  }

  console.log('======================================================================');
  console.log('  低代码页面「覆盖式更新」（版本冻结模式：不升版本 / 不动 registry）');
  console.log(`  产物根目录   ${toPosix(modulesRoot)}`);
  console.log(`  源码根目录   ${opts.srcRoot}`);
  console.log(`  模式         ${opts.dry ? '预览（--dry，无写操作）' : opts.dbOnly ? '仅同步数据库（--db-only）' : '编译覆盖产物' + (opts.noDb ? '（--no-db，不同步数据库）' : ' + 同步数据库')}`);
  if (opts.sql) console.log(`  生产 SQL     将生成至 ${opts.sql}`);
  console.log('======================================================================');

  const manifestLines = [];
  const sqlChunks = [];
  const stats = { ok: 0, dry: 0, skip: 0, fail: 0 };

  for (const t of targets) {
    const r = await processPage(opts, t.app, t.page, { modulesRoot, manifestLines, sqlChunks });
    if (r.status === 'ok') stats.ok++;
    else if (r.status === 'dry') stats.dry++;
    else if (r.status === 'skip') { stats.skip++; console.log(`  [跳过] ${t.app}/${t.page}: ${r.reason}`); }
    else { stats.fail++; console.error(`  [失败] ${t.app}/${t.page}: ${r.reason}`); }
  }

  if (manifestLines.length) {
    const scratchDir = path.join(REPO_ROOT, '.scratch');
    fs.mkdirSync(scratchDir, { recursive: true });
    const stamp = new Date().toISOString().replace(/[-:T]/g, '').slice(0, 14);
    const manifestFile = path.join(scratchDir, `dev-overwrite-sha256-${stamp}.txt`);
    fs.writeFileSync(manifestFile, manifestLines.join('\n') + '\n', 'utf8');
    console.log('');
    console.log(`sha256 清单   ${manifestFile}`);
    console.log(`核对方式      cd huidiandian-ui/public/modules && sha256sum -c "${path.basename(manifestFile)}"`);
  }

  if (sqlChunks.length) {
    const sqlFile = path.isAbsolute(opts.sql) ? opts.sql : path.join(REPO_ROOT, opts.sql);
    fs.mkdirSync(path.dirname(sqlFile), { recursive: true });
    const header = `-- =====================================================================\n-- 由 lowcode-build-service/scripts/dev-overwrite.js 生成\n-- 应用: ${targets[0].app}   生成时间: ${new Date().toISOString()}\n-- 用途: 生产库源码同步（sys_lc_page_source / sys_lc_page_version）\n-- =====================================================================\n\n`;
    fs.writeFileSync(sqlFile, header + sqlChunks.join('\n'), 'utf8');
    console.log('');
    console.log(`生产 SQL      ${toPosix(sqlFile)}`);
  }

  console.log('');
  console.log(`完成：成功 ${stats.ok}，跳过 ${stats.skip}，失败 ${stats.fail}${opts.dry ? `，预览 ${stats.dry}` : ''}`);
  if (!opts.dry && stats.ok > 0) {
    console.log('提示：浏览器 Ctrl+F5 强刷；生产资料按覆盖方式同步同名目录（本工作流不动 registry）。');
  }
  process.exit(stats.fail > 0 ? 1 : 0);
}

main().catch((err) => {
  console.error('执行失败:', err);
  process.exit(1);
});
