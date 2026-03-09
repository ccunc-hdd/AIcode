// Auto-generated remoteEntry.js for test@v1.0.3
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