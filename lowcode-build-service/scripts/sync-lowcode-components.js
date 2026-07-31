#!/usr/bin/env node
/**
 * 将 huidiandian-ui 的 lowCode 组件源码同步到本服务 components/lowCode，
 * 供 Docker / 1Panel 独立部署时解包使用。
 *
 * 用法：node scripts/sync-lowcode-components.js
 */
const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const SRC = path.resolve(ROOT, '../huidiandian-ui/src/components/lowCode');
const DEST = path.resolve(ROOT, 'components/lowCode');

const { COMPONENT_MAP } = require('../unpack.js');
const FILES = [...new Set([
  ...Object.values(COMPONENT_MAP).map((info) => info.file),
  'DynamicRenderer.vue',
  'createLcListRuntime.js',
  'createLcFormRuntime.js',
])];

if (!fs.existsSync(SRC)) {
  console.error(`[sync-components] 源目录不存在: ${SRC}`);
  process.exit(1);
}

fs.mkdirSync(DEST, { recursive: true });
let copied = 0;
for (const file of FILES) {
  const from = path.join(SRC, file);
  const to = path.join(DEST, file);
  if (!fs.existsSync(from)) {
    console.error(`[sync-components] 缺少文件: ${from}`);
    process.exit(1);
  }
  fs.copyFileSync(from, to);
  copied += 1;
  console.log(`[sync-components] ${file}`);
}

console.log(`[sync-components] 完成: ${copied} 个文件 -> ${DEST}`);
