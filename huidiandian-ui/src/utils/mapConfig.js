import { getConfigKey } from '@/api/system/config'

export const MAP_CONFIG_KEY = 'sys.map.config'

export const DEFAULT_MAP_CONFIG = {
  activeProvider: 'amap', // 'none' | 'amap' | 'baidu' | 'tianditu' | 'supermap'
  amap: {
    key: '',
    securityJsCode: ''
  },
  baidu: {
    ak: ''
  },
  tianditu: {
    tk: ''
  },
  supermap: {
    serverUrl: '',
    token: ''
  }
}

export const MAP_PROVIDERS = [
  { value: 'none', label: '全部关闭', desc: '关闭所有地图服务，禁用地图展示与选点组件' },
  { value: 'amap', label: '高德地图', desc: '高德开放平台 JS API 2.0，支持路线规划与行政区划' },
  { value: 'baidu', label: '百度地图', desc: '百度地图 WebGL 开放平台，支持 3D 矢量地图与地点检索' },
  { value: 'tianditu', label: '天地图', desc: '国家地理信息公共服务平台，标准测绘地理底图' },
  { value: 'supermap', label: '超图 (SuperMap)', desc: 'SuperMap GIS iServer REST 地图与空间数据服务' }
]

let currentConfig = { ...DEFAULT_MAP_CONFIG }
let hasLoaded = false
const scriptLoadPromises = {}

/**
 * 获取当前地图配置对象（深拷贝副本）
 */
export function getMapConfig() {
  return JSON.parse(JSON.stringify(currentConfig))
}

/**
 * 获取当前激活的地图平台
 * @returns {'none' | 'amap' | 'baidu' | 'tianditu' | 'supermap'}
 */
export function getActiveProvider() {
  return currentConfig.activeProvider || 'none'
}

/**
 * 判断当前是否启用了地图服务
 */
export function isMapEnabled() {
  return getActiveProvider() !== 'none'
}

/**
 * 将配置同步到全局 window 变量，保证历史组件兼容
 */
export function syncGlobalMapConfig(cfg = currentConfig) {
  if (typeof window === 'undefined') return
  window.__MAP_CONFIG__ = JSON.parse(JSON.stringify(cfg))
  const amapCfg = cfg.amap || {}
  if (amapCfg.key) {
    window.__AMAP_KEY__ = amapCfg.key
  }
  if (amapCfg.securityJsCode) {
    window.__AMAP_SECURITY_JS_CODE__ = amapCfg.securityJsCode
    window._AMapSecurityConfig = { securityJsCode: amapCfg.securityJsCode }
  }
}

/**
 * 从后端加载地图配置
 * @param {boolean} forceRefresh 是否强制刷新
 */
export async function fetchMapConfig(forceRefresh = false) {
  if (hasLoaded && !forceRefresh) {
    return getMapConfig()
  }
  try {
    const res = await getConfigKey(MAP_CONFIG_KEY)
    const raw = res?.msg || res?.data || ''
    if (raw) {
      try {
        const parsed = typeof raw === 'string' ? JSON.parse(raw) : raw
        currentConfig = {
          activeProvider: parsed.activeProvider || 'amap',
          amap: {
            key: parsed.amap?.key || DEFAULT_MAP_CONFIG.amap.key,
            securityJsCode: parsed.amap?.securityJsCode || DEFAULT_MAP_CONFIG.amap.securityJsCode
          },
          baidu: {
            ak: parsed.baidu?.ak || ''
          },
          tianditu: {
            tk: parsed.tianditu?.tk || ''
          },
          supermap: {
            serverUrl: parsed.supermap?.serverUrl || '',
            token: parsed.supermap?.token || ''
          }
        }
      } catch (err) {
        console.warn('[MapConfig] 解析地图配置 JSON 失败，回退默认配置', err)
      }
    }
  } catch (err) {
    console.warn('[MapConfig] 获取地图配置接口异常，使用当前配置', err)
  }
  hasLoaded = true
  syncGlobalMapConfig(currentConfig)
  return getMapConfig()
}

/**
 * 动态加载指定平台的地图 SDK
 * @param {'amap' | 'baidu' | 'tianditu' | 'supermap'} [provider] 可选，不传时加载当前激活的平台
 */
export async function loadMapSdk(provider) {
  if (!hasLoaded) {
    try {
      await fetchMapConfig()
    } catch (e) {
      console.warn('[MapConfig] 自动加载地图配置异常:', e)
    }
  }
  const targetProvider = provider || getActiveProvider()
  if (targetProvider === 'none') {
    throw new Error('当前系统已关闭地图服务')
  }

  if (scriptLoadPromises[targetProvider]) {
    return scriptLoadPromises[targetProvider]
  }

  const p = new Promise((resolve, reject) => {
    try {
      if (targetProvider === 'amap') {
        const cfg = currentConfig.amap || {}
        const key = cfg.key || window.__AMAP_KEY__
        const securityJsCode = cfg.securityJsCode || window.__AMAP_SECURITY_JS_CODE__

        // 必须在 AMap SDK 脚本载入之前设置全局安全密钥配置
        if (securityJsCode) {
          window._AMapSecurityConfig = {
            securityJsCode: securityJsCode
          }
        }

        if (window.AMap) return resolve(window.AMap)
        if (!key) return reject(new Error('未配置高德地图 API Key'))
        const existing = document.querySelector('script[src*="webapi.amap.com/maps"]')
        if (existing) {
          if (existing.src.includes(`key=${key}`) && window.AMap) {
            return resolve(window.AMap)
          }
          if (!existing.src.includes(`key=${key}`)) {
            existing.remove()
            delete scriptLoadPromises['amap']
            if (window.AMap) {
              try { delete window.AMap } catch (e) { window.AMap = undefined }
            }
          } else {
            existing.addEventListener('load', () => resolve(window.AMap))
            existing.addEventListener('error', (e) => reject(e))
            if (window.AMap) resolve(window.AMap)
            return
          }
        }
        const script = document.createElement('script')
        script.type = 'text/javascript'
        script.async = true
        script.src = `https://webapi.amap.com/maps?v=2.0&key=${key}&plugin=AMap.PlaceSearch,AMap.AutoComplete,AMap.Geocoder,AMap.DistrictSearch,AMap.Driving,AMap.Riding,AMap.Walking`
        script.onload = () => resolve(window.AMap)
        script.onerror = (e) => reject(new Error('高德地图 SDK 加载失败，请检查网络或 Key 配置'))
        document.head.appendChild(script)
      } else if (targetProvider === 'baidu') {
        if (window.BMapGL) return resolve(window.BMapGL)
        if (window.BMap) return resolve(window.BMap)
        const cfg = currentConfig.baidu || {}
        const ak = cfg.ak
        if (!ak) return reject(new Error('未配置百度地图 AK'))
        const callbackName = `__bmap_init_${Date.now()}`
        window[callbackName] = () => {
          resolve(window.BMapGL || window.BMap)
          try { delete window[callbackName] } catch (e) {}
        }
        const script = document.createElement('script')
        script.type = 'text/javascript'
        script.src = `https://api.map.baidu.com/api?v=1.0&type=webgl&ak=${ak}&callback=${callbackName}`
        script.onerror = () => reject(new Error('百度地图 SDK 加载失败，请检查网络或 AK 配置'))
        document.head.appendChild(script)
      } else if (targetProvider === 'tianditu') {
        if (window.T) return resolve(window.T)
        const cfg = currentConfig.tianditu || {}
        const tk = cfg.tk
        if (!tk) return reject(new Error('未配置天地图 tk 密钥'))
        const existing = document.querySelector('script[src*="api.tianditu.gov.cn/api"]')
        if (existing) {
          existing.addEventListener('load', () => resolve(window.T))
          existing.addEventListener('error', (e) => reject(e))
          if (window.T) resolve(window.T)
          return
        }
        const script = document.createElement('script')
        script.type = 'text/javascript'
        script.src = `https://api.tianditu.gov.cn/api?v=4.0&tk=${tk}`
        script.onload = () => resolve(window.T)
        script.onerror = () => reject(new Error('天地图 SDK 加载失败，请检查网络或 tk 密钥'))
        document.head.appendChild(script)
      } else if (targetProvider === 'supermap') {
        const cfg = currentConfig.supermap || {}
        if (!cfg.serverUrl) return reject(new Error('未配置超图服务地址 (Server URL)'))
        // 动态加载 Leaflet 及 iClient for Leaflet
        const loadScript = (url) => {
          return new Promise((res, rej) => {
            const sc = document.createElement('script')
            sc.src = url
            sc.onload = () => res()
            sc.onerror = () => rej(new Error(`加载脚本失败: ${url}`))
            document.head.appendChild(sc)
          })
        }
        const loadCss = (url) => {
          if (document.querySelector(`link[href="${url}"]`)) return
          const link = document.createElement('link')
          link.rel = 'stylesheet'
          link.href = url
          document.head.appendChild(link)
        }
        loadCss('https://cdn.jsdelivr.net/npm/leaflet@1.7.1/dist/leaflet.css')
        loadScript('https://cdn.jsdelivr.net/npm/leaflet@1.7.1/dist/leaflet.js')
          .then(() => loadScript('https://iclient.supermap.io/dist/leaflet/iclient-leaflet.min.js'))
          .then(() => {
            resolve({
              L: window.L,
              SuperMap: window.SuperMap,
              serverUrl: cfg.serverUrl,
              token: cfg.token
            })
          })
          .catch((e) => reject(new Error(`超图 iClient SDK 加载失败: ${e.message}`)))
      } else {
        reject(new Error(`不支持的地图平台类型: ${targetProvider}`))
      }
    } catch (err) {
      reject(err)
    }
  })

  scriptLoadPromises[targetProvider] = p
  return p
}

export default {
  MAP_CONFIG_KEY,
  DEFAULT_MAP_CONFIG,
  MAP_PROVIDERS,
  getMapConfig,
  getActiveProvider,
  isMapEnabled,
  syncGlobalMapConfig,
  fetchMapConfig,
  loadMapSdk
}
