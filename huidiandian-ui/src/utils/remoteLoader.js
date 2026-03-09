const remoteCache = {}

export async function loadRemoteModule(url, scope, module) {
    // Use dynamic import() directly - works with our custom remoteEntry.js (plain ESM module)
    if (!remoteCache[url]) {
        remoteCache[url] = import(/* @vite-ignore */ url);
    }

    const remoteContainer = await remoteCache[url];

    if (!remoteContainer || typeof remoteContainer.get !== 'function') {
        throw new Error(`Remote module at ${url} does not export a 'get' function`);
    }

    // Initialize sharing scope (optional)
    if (typeof remoteContainer.init === 'function') {
        try {
            await remoteContainer.init({});
        } catch (e) {
            // ignore init errors
        }
    }

    const factory = await remoteContainer.get(module);
    if (typeof factory !== 'function') {
        throw new Error(`Remote module.get('${module}') did not return a factory function`);
    }

    const Module = factory();
    // Return the component directly
    if (Module && Module.__esModule) return Module.default;
    if (Module && Module.default) return Module.default;
    return Module;
}
