import useAppStore from '@/store/modules/app'
import { getLoginAppId } from '@/utils/appSession'
import { isRedirectExceeded } from './redirectCounter'

function redirectSubAppTo404(boundAppId, fromPath) {
  return {
    name: '404',
    query: {
      reason: 'subAppAccessDenied',
      appKey: boundAppId,
      from: fromPath
    },
    replace: true
  }
}

export async function runRootGuard(to, from) {
  const boundAppId = getLoginAppId()

  if (to.path === '/index' && boundAppId) {
    return redirectSubAppTo404(boundAppId, to.fullPath)
  }

  if (to.path === '/') {
    if (boundAppId) {
      return redirectSubAppTo404(boundAppId, '/')
    }
    const appStore = useAppStore()
    const targetPath = appStore.terminal === 'portal' ? '/portal' : '/index'
    return { path: targetPath, replace: true }
  }

  // 防死循环盾：计数存于内存，F5 刷新不会从 URL 继承历史 _rd
  if (isRedirectExceeded(to.path)) {
    console.error('[Router Guard] Max redirection limit reached for:', to.path)
    if (to.name !== '404') {
      return { name: '404', replace: true }
    }
    return true
  }

  return true
}
