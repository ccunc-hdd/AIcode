import useAppStore from '@/store/modules/app'

export async function runRootGuard(to, from) {
  if (to.path === '/') {
    const appStore = useAppStore()
    const targetPath = appStore.terminal === 'portal' ? '/portal' : '/index'
    return { path: targetPath, replace: true }
  }
  
  // 防死循环盾 (Infinite Loop Guard)
  if (to.query && to.query._rd) {
    if (parseInt(to.query._rd) > 5) {
      console.error('[Router Guard] Max redirection limit reached for:', to.path)
      // 跳出死循环逻辑
      if (to.name !== '404') {
        return { name: '404', replace: true }
      }
      return true
    }
  }

  return true
}
