const remoteCache = {}

export async function loadRemoteModule(url, scope, module) {
    // 补全完整 URL 以绕过 Vite 对 public 目录下 JS 文件的 import 限制 (Vite dev server 会报错)
    const fullUrl = url.startsWith('/') ? (window.location.origin + url) : url;
    
    // Use dynamic import() directly - works with our custom remoteEntry.js (plain ESM module)
    if (!remoteCache[fullUrl]) {
        remoteCache[fullUrl] = import(/* @vite-ignore */ fullUrl);
    }

    const remoteContainer = await remoteCache[fullUrl];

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
