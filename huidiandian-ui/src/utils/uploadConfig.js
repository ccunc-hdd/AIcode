import request from '@/utils/request'

let cached = null
let fetching = null

export function getUploadConfig() {
  if (cached) return Promise.resolve(cached)
  if (fetching) return fetching
  fetching = request({ url: '/lowCode/file/config', method: 'get' })
    .then(res => {
      cached = { blacklist: res.data?.blacklist || [], uploadAction: res.data?.uploadAction || '' }
      return cached
    })
    .catch(() => { cached = { blacklist: [], uploadAction: '' }; return cached })
    .finally(() => { fetching = null })
  return fetching
}

export async function isBlacklisted(fileName) {
  const cfg = await getUploadConfig()
  if (!cfg.blacklist || cfg.blacklist.length === 0) return false
  const ext = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase()
  return cfg.blacklist.some(b => b.toLowerCase() === ext)
}
