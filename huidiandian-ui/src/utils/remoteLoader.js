const remoteCache = {}

export async function loadRemoteModule(url, scope, module) {
    // 补全完整 URL 以绕过 Vite 对 public 目录下 JS 文件的 import 限制 (Vite dev server 会报错)
    const fullUrl = url.startsWith('/') ? (window.location.origin + url) : url;
    
    // 自动加载配套的 CSS 文件（如果存在）
    try {
        const baseUrl = fullUrl.substring(0, fullUrl.lastIndexOf('/') + 1);
        const cssUrl = baseUrl + 'page.css';
        const targetCssPath = cssUrl.split('?')[0];
        
        const links = document.getElementsByTagName('link');
        let cssLoaded = false;
        for (let i = 0; i < links.length; i++) {
            if (links[i].href.split('?')[0] === targetCssPath) {
                cssLoaded = true;
                break;
            }
        }
        
        if (!cssLoaded) {
            const link = document.createElement('link');
            link.rel = 'stylesheet';
            link.type = 'text/css';
            link.href = `${cssUrl}?t=${Date.now()}`;
            document.head.appendChild(link);
            console.log('[RemoteLoader] Injected CSS:', cssUrl);
        }
    } catch (e) {
        console.warn('[RemoteLoader] Failed to inject CSS, skipping:', e);
    }
    
    // Use dynamic import() directly - works with our custom remoteEntry.js (plain ESM module)
    if (!remoteCache[fullUrl]) {
        remoteCache[fullUrl] = import(/* @vite-ignore */ fullUrl).catch(err => {
            // 清理缓存中的失败 Promise，以便在重新编译后能够再次尝试加载
            delete remoteCache[fullUrl];
            throw err;
        });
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
