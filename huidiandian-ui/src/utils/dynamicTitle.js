import defaultSettings from '@/settings'
import useSettingsStore from '@/store/modules/settings'

/**
 * 动态修改标题
 * 基础标题优先取当前应用配置的系统名称（sys.index.title，请求按 X-App-Id 区分主/子应用库），未就绪时回退默认标题
 */
export function useDynamicTitle() {
  const settingsStore = useSettingsStore()
  const applyTitle = () => {
    const baseTitle = settingsStore.systemName || defaultSettings.title
    if (settingsStore.dynamicTitle && settingsStore.title) {
      document.title = settingsStore.title + ' - ' + baseTitle
    } else {
      document.title = baseTitle
    }
  }
  applyTitle()
  // 系统名称尚未加载时异步补取，避免切换页面后标题停留在默认值
  if (!settingsStore.systemName) {
    settingsStore.getSystemName().then(applyTitle).catch(() => {})
  }
}