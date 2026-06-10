import useAppStore from '@/store/modules/app'
import { isRedirectExceeded } from './redirectCounter'

export async function runRootGuard(to, from) {
  if (to.path === '/') {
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
