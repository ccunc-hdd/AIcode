/**
 * 地图字段 JSON 智能解析与格式化工具
 * 专门处理 lowCode / 数据列表 / 表格单元格中地图存储的各类数据结构
 */

/**
 * 尝试安全解析 JSON
 * @param {any} val
 * @returns {any}
 */
export function safeJsonParse(val) {
  if (val === null || val === undefined) return null
  if (typeof val === 'object') return val
  if (typeof val !== 'string') return null
  const trimmed = val.trim()
  if (!trimmed) return null
  if ((trimmed.startsWith('{') && trimmed.endsWith('}')) || (trimmed.startsWith('[') && trimmed.endsWith(']'))) {
    try {
      const parsed = JSON.parse(trimmed)
      // 处理多次 stringify 的脏数据
      if (typeof parsed === 'string' && (parsed.startsWith('{') || parsed.startsWith('['))) {
        try {
          return JSON.parse(parsed)
        } catch (_) {
          return parsed
        }
      }
      return parsed
    } catch (_) {
      return null
    }
  }
  return null
}

/**
 * 校验是否为经纬度数字
 * @param {any} num
 * @param {'lng' | 'lat'} type
 */
function isValidCoord(num, type) {
  const n = Number(num)
  if (!Number.isFinite(n)) return false
  if (type === 'lng') return n >= -180 && n <= 180
  if (type === 'lat') return n >= -90 && n <= 90
  return true
}

/**
 * 深度解析地图字段存储的值
 * @param {any} val - 原始字段存储值（JSON字符串、对象或经纬度字符串）
 * @returns {Object} 解析结果结构体
 */
export function parseMapValue(val) {
  const emptyRes = {
    isMap: false,
    type: 'none',
    displayText: '',
    raw: val
  }

  if (val === null || val === undefined || val === '') {
    return emptyRes
  }

  // 1. 尝试匹配纯经纬度字符串 "116.397428,39.90923"
  if (typeof val === 'string') {
    const coordMatch = val.trim().match(/^([+-]?\d+(?:\.\d+)?)\s*,\s*([+-]?\d+(?:\.\d+)?)$/)
    if (coordMatch) {
      const lng = parseFloat(coordMatch[1])
      const lat = parseFloat(coordMatch[2])
      if (isValidCoord(lng, 'lng') && isValidCoord(lat, 'lat')) {
        return {
          isMap: true,
          type: 'coords',
          point: { lng, lat, name: '', address: '' },
          displayText: `📍 ${lng.toFixed(6)}, ${lat.toFixed(6)}`,
          raw: val
        }
      }
    }
  }

  const obj = safeJsonParse(val)
  if (!obj) {
    return emptyRes
  }

  // 2. 路线规划模式 (mode === 'route' 或包含 start 和 end 对象)
  if (obj && typeof obj === 'object' && !Array.isArray(obj)) {
    if (obj.mode === 'route' || (obj.start && obj.end && (obj.start.lng != null || obj.start.name))) {
      const startName = obj.start?.name || obj.start?.address || '起点'
      const startAddr = obj.start?.address || ''
      const endName = obj.end?.name || obj.end?.address || '终点'
      const endAddr = obj.end?.address || ''
      const distanceText = obj.distanceText || (obj.distance ? `${(obj.distance / 1000).toFixed(1)}公里` : '')
      const durationText = obj.durationText || ''
      const waypoints = Array.isArray(obj.waypoints) ? obj.waypoints : []
      const transportMap = { driving: '驾车', riding: '骑行', walking: '步行' }
      const transportLabel = transportMap[obj.transport] || '驾车'

      let distDurSuffix = ''
      if (distanceText && durationText) {
        distDurSuffix = ` (${distanceText} / ${durationText})`
      } else if (distanceText) {
        distDurSuffix = ` (${distanceText})`
      } else if (durationText) {
        distDurSuffix = ` (${durationText})`
      }

      const summary = `${startName} ➔ ${endName}${distDurSuffix}`

      return {
        isMap: true,
        type: 'route',
        route: {
          transport: obj.transport || 'driving',
          transportLabel,
          start: { ...obj.start, name: startName, address: startAddr },
          end: { ...obj.end, name: endName, address: endAddr },
          waypoints,
          distance: obj.distance,
          duration: obj.duration,
          distanceText,
          durationText,
          polyline: Array.isArray(obj.polyline) ? obj.polyline : [],
          summary
        },
        displayText: `🚩 ${summary}`,
        raw: obj
      }
    }

    // 3. 单点选点模式 (含 lng, lat，且可能有 address 或 name)
    if (obj.lng != null && obj.lat != null && (isValidCoord(obj.lng, 'lng') || isValidCoord(obj.lat, 'lat'))) {
      const name = obj.name || ''
      const address = obj.address || ''
      let display = ''
      if (address && name && address !== name) {
        display = `${address} (${name})`
      } else {
        display = address || name || `${Number(obj.lng).toFixed(6)}, ${Number(obj.lat).toFixed(6)}`
      }

      return {
        isMap: true,
        type: 'point',
        point: {
          lng: Number(obj.lng),
          lat: Number(obj.lat),
          name,
          address
        },
        displayText: `📍 ${display}`,
        raw: obj
      }
    }

    // 4. 行政区划结构 { adcode, name }
    if (obj.adcode && (obj.name || obj.citycode)) {
      return {
        isMap: true,
        type: 'adcode',
        adcode: obj.adcode,
        name: obj.name || obj.adcode,
        displayText: `🗺️ ${obj.name || obj.adcode}`,
        raw: obj
      }
    }
  }

  // 5. 路径点列表 / 多边形围栏模式 (数组格式)
  if (Array.isArray(obj) && obj.length > 0) {
    const first = obj[0]
    if (first && (first.lng != null || first[0] != null)) {
      // 检查是否首尾闭合（多边形）
      const last = obj[obj.length - 1]
      const isClosed = obj.length >= 3 && first.lng === last.lng && first.lat === last.lat
      const label = isClosed ? `🔷 电子围栏 (${obj.length} 个顶点)` : `🛣️ 路径规划 (${obj.length} 个节点)`
      return {
        isMap: true,
        type: isClosed ? 'polygon' : 'path',
        path: {
          points: obj,
          count: obj.length,
          isPolygon: isClosed
        },
        displayText: label,
        raw: obj
      }
    }
  }

  return emptyRes
}

/**
 * 获取简明易读的格式化文本（用于表格、卡片、摘要展示）
 * @param {any} val
 * @param {string} [fallback='']
 * @returns {string}
 */
export function formatMapDisplayText(val, fallback = '') {
  if (val === null || val === undefined || val === '') return fallback
  const parsed = parseMapValue(val)
  if (parsed.isMap) {
    return parsed.displayText
  }
  // 非地图数据，返回原始文本
  return typeof val === 'object' ? JSON.stringify(val) : String(val)
}
