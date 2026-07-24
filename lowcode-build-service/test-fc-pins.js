const assert = require('assert');
const {
  extractMissingPackages,
  loadServiceDependencyPins,
  isPackageResolvableFromService,
  toInstallSpec,
} = require('./build.js');

const vue = `
import FullCalendar from '@fullcalendar/vue3';
import dayGridPlugin from '@fullcalendar/daygrid';
import interactionPlugin from '@fullcalendar/interaction';
`;

const pkgs = extractMissingPackages(vue);
assert.deepStrictEqual(
  pkgs.sort(),
  ['@fullcalendar/daygrid', '@fullcalendar/interaction', '@fullcalendar/vue3'].sort()
);

const pins = loadServiceDependencyPins();
assert.ok(pins['@fullcalendar/vue3'], 'package.json should pin @fullcalendar/vue3');
assert.ok(pins['@fullcalendar/core'], 'package.json should pin @fullcalendar/core');
assert.strictEqual(
  toInstallSpec('@fullcalendar/vue3', pins),
  `@fullcalendar/vue3@${String(pins['@fullcalendar/vue3']).replace(/^[\^~]/, '')}`
);
assert.strictEqual(toInstallSpec('unknown-pkg', pins), 'unknown-pkg');
assert.strictEqual(
  toInstallSpec('pkg', { pkg: '^1.2.3' }),
  'pkg@1.2.3',
  'caret must be stripped for Windows-safe npm install'
);

assert.strictEqual(isPackageResolvableFromService('@fullcalendar/vue3'), true);
assert.strictEqual(isPackageResolvableFromService('@fullcalendar/core'), true);
assert.strictEqual(isPackageResolvableFromService('definitely-not-installed-xyz'), false);

const { transformVueSource } = require('./build.js');
const withGlob = `
const modules = import.meta.glob('../../../**/*.vue');
const eager = import.meta.glob('../../foo/**/*.vue', { eager: true });
`;
const transformed = transformVueSource(withGlob, []);
assert.ok(
  !/import\.meta\.glob\s*\(/.test(transformed),
  'import.meta.glob(...) must be neutralized'
);
assert.ok(
  (transformed.match(/import\.meta\.glob neutralized/g) || []).length >= 2,
  'both glob calls should be neutralized'
);

console.log('[OK] fullcalendar pin / reuse helpers + glob neutralize');
