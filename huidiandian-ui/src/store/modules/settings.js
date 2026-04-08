import defaultSettings from '@/settings'
import { useDark, useToggle } from '@vueuse/core'
import { useDynamicTitle } from '@/utils/dynamicTitle'

import { getConfigKey } from "@/api/system/config";

const isDark = useDark()
const toggleDark = useToggle(isDark)

const { sideTheme, showSettings, navType, tagsView, tagsIcon, fixedHeader, sidebarLogo, dynamicTitle, footerVisible, footerContent } = defaultSettings

const storageSetting = JSON.parse(localStorage.getItem('layout-setting')) || ''

const useSettingsStore = defineStore(
  'settings',
  {
    state: () => ({
      title: '',
      theme: storageSetting.theme || '#409EFF',
      sideTheme: storageSetting.sideTheme || sideTheme,
      showSettings: showSettings,
      navType: storageSetting.navType === undefined ? navType : storageSetting.navType,
      tagsView: storageSetting.tagsView === undefined ? tagsView : storageSetting.tagsView,
      tagsIcon: storageSetting.tagsIcon === undefined ? tagsIcon : storageSetting.tagsIcon,
      fixedHeader: storageSetting.fixedHeader === undefined ? fixedHeader : storageSetting.fixedHeader,
      sidebarLogo: storageSetting.sidebarLogo === undefined ? sidebarLogo : storageSetting.sidebarLogo,
      dynamicTitle: storageSetting.dynamicTitle === undefined ? dynamicTitle : storageSetting.dynamicTitle,
      footerVisible: storageSetting.footerVisible === undefined ? footerVisible : storageSetting.footerVisible,
      footerContent: footerContent,
      isDark: isDark.value,
      systemName: '',
      systemNamePromise: null
    }),
    actions: {
      getSystemName() {
        if (this.systemName) return Promise.resolve(this.systemName);
        if (this.systemNamePromise) return this.systemNamePromise;

        this.systemNamePromise = getConfigKey("sys.index.title").then(res => {
          this.systemName = res.msg || import.meta.env.VITE_APP_TITLE;
          return this.systemName;
        }).finally(() => {
          this.systemNamePromise = null;
        });
        return this.systemNamePromise;
      },
      // 从后端读取布局设置
      getLayoutSettings() {
        return getConfigKey("sys.index.layoutSet").then(res => {
          if (res.code === 200 && res.msg) {
            try {
              const layout = JSON.parse(res.msg);
              this.theme = layout.theme || this.theme;
              this.sideTheme = layout.sideTheme || this.sideTheme;
              this.navType = layout.navType === undefined ? this.navType : layout.navType;
              this.tagsView = layout.tagsView === undefined ? this.tagsView : layout.tagsView;
              this.tagsIcon = layout.tagsIcon === undefined ? this.tagsIcon : layout.tagsIcon;
              this.fixedHeader = layout.fixedHeader === undefined ? this.fixedHeader : layout.fixedHeader;
              this.sidebarLogo = layout.sidebarLogo === undefined ? this.sidebarLogo : layout.sidebarLogo;
              this.dynamicTitle = layout.dynamicTitle === undefined ? this.dynamicTitle : layout.dynamicTitle;
              this.footerVisible = layout.footerVisible === undefined ? this.footerVisible : layout.footerVisible;
              // 更新本地存储
              localStorage.setItem('layout-setting', res.msg);
            } catch (e) {
              console.error("解析布局设置失败", e);
            }
          }
        });
      },
      // 修改布局设置
      changeSetting(data) {
        const { key, value } = data
        if (this.hasOwnProperty(key)) {
          this[key] = value
        }
      },
      // 设置网页标题
      setTitle(title) {
        this.title = title
        useDynamicTitle()
      },
      // 切换暗黑模式
      toggleTheme() {
        this.isDark = !this.isDark
        toggleDark()
      }
    }
  })

export default useSettingsStore
