import { computed, onActivated, onBeforeUnmount, onDeactivated, shallowRef } from 'vue'

const activeOwners = new Set()
const currentOwner = shallowRef(null)

// 仅动态页解析伴随入口；与动态路由守卫保持相同的 pageCode 取尾段口径
export function resolveAgentEntryPageCode(route) {
  const path = route?.path || ''
  if (!/\/(mobile\/)?dynamic\//.test(path)) return ''
  if (route.meta?.pageCode) return String(route.meta.pageCode)

  const segments = path.split('/').filter(segment =>
    segment && !['dev', 'user-mode', 'portal'].includes(segment)
  )
  return segments[segments.length - 1] || ''
}

// 布局与 renderer 可能同时存在时，仅最早激活的实例渲染悬浮入口
export function useAgentEntryRegistry() {
  const owner = Symbol('AgentEntryButton')
  const isAgentEntryOwner = computed(() => currentOwner.value === owner)

  function acquire() {
    activeOwners.add(owner)
    if (currentOwner.value === null) currentOwner.value = owner
  }

  function release() {
    activeOwners.delete(owner)
    if (currentOwner.value === owner) {
      currentOwner.value = activeOwners.values().next().value || null
    }
  }

  acquire()
  onActivated(acquire)
  onDeactivated(release)
  onBeforeUnmount(release)

  return { isAgentEntryOwner, acquire, release }
}
