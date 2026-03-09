const remoteCache = {}

export async function loadRemoteModule(url, scope, module) {
    if (!remoteCache[url]) {
        remoteCache[url] = new Promise((resolve, reject) => {
            const script = document.createElement("script")
            script.src = url
            script.type = "module"
            script.onload = resolve
            script.onerror = reject
            document.head.appendChild(script)
        })
    }

    await remoteCache[url]

    const container = window[scope]
    if (!container) {
        throw new Error(`Remote container ${scope} not found inside window object`);
    }

    // Initialize sharing scope
    await container.init(__webpack_share_scopes__.default)

    const factory = await container.get(module)
    const Module = factory()
    return Module
}
