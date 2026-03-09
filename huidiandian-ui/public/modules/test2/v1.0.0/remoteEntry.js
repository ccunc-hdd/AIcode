// Auto-generated remoteEntry.js for test2@v1.0.0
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