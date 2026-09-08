import defaultSettings from '@/settings'
import { useDark, useToggle } from '@vueuse/core'
import { useDynamicTitle } from '@/utils/dynamicTitle'

import { getConfigKey } from "@/api/system/config";

const isDark = useDark()
const toggleDark = useToggle(isDark)

const { sideTheme, showSettings, navType, tagsView, tagsIcon, fixedHeader, sidebarLogo, sidebarLogoUrl, dynamicTitle, footerVisible, footerContent, sidebarCollapse, showSearch, showScreenfull, showTheme, showSize, showNotice, showMode, maxTags, menuTextColor, menuActiveBg } = defaultSettings

const useSettingsStore = defineStore(
  'settings',
  {
    state: () => {
      const currentAppId = sessionStorage.getItem('App-Id')
      const storageKey = currentAppId ? `layout-setting_${currentAppId}` : `layout-setting`
      const storageSetting = JSON.parse(localStorage.getItem(storageKey)) || ''
      return {
        title: '',
        theme: storageSetting.theme || '#409EFF',
        sideTheme: storageSetting.sideTheme || sideTheme,
        showSettings: showSettings,
        navType: storageSetting.navType === undefined ? navType : storageSetting.navType,
        tagsView: storageSetting.tagsView === undefined ? tagsView : storageSetting.tagsView,
        tagsIcon: storageSetting.tagsIcon === undefined ? tagsIcon : storageSetting.tagsIcon,
        fixedHeader: storageSetting.fixedHeader === undefined ? fixedHeader : storageSetting.fixedHeader,
        sidebarLogo: storageSetting.sidebarLogo === undefined ? sidebarLogo : storageSetting.sidebarLogo,
        sidebarLogoUrl: storageSetting.sidebarLogoUrl === undefined ? sidebarLogoUrl : storageSetting.sidebarLogoUrl,
        dynamicTitle: storageSetting.dynamicTitle === undefined ? dynamicTitle : storageSetting.dynamicTitle,
        footerVisible: storageSetting.footerVisible === undefined ? footerVisible : storageSetting.footerVisible,
        footerContent: storageSetting.footerContent === undefined ? footerContent : storageSetting.footerContent,
        sidebarCollapse: storageSetting.sidebarCollapse === undefined ? sidebarCollapse : storageSetting.sidebarCollapse,
        showSearch: storageSetting.showSearch === undefined ? showSearch : storageSetting.showSearch,
        showScreenfull: storageSetting.showScreenfull === undefined ? showScreenfull : storageSetting.showScreenfull,
        showTheme: storageSetting.showTheme === undefined ? showTheme : storageSetting.showTheme,
        showSize: storageSetting.showSize === undefined ? showSize : storageSetting.showSize,
        showNotice: storageSetting.showNotice === undefined ? showNotice : storageSetting.showNotice,
        showMode: storageSetting.showMode === undefined ? showMode : storageSetting.showMode,
        maxTags: storageSetting.maxTags === undefined ? maxTags : Number(storageSetting.maxTags),
        menuTextColor: storageSetting.menuTextColor === undefined ? menuTextColor : storageSetting.menuTextColor,
        menuActiveBg: storageSetting.menuActiveBg === undefined ? menuActiveBg : storageSetting.menuActiveBg,
        isDark: isDark.value,
        systemName: '',
        systemNamePromise: null
      }
    },
    getters: {
      themeGradientStart: (state) => {
        const hex = state.theme || '#409EFF'
        const shorthandRegex = /^#?([a-f\d])([a-f\d])([a-f\d])$/i
        const fullHex = hex.replace(shorthandRegex, (m, r, g, b) => r + r + g + g + b + b)
        const result = /^#?([a-f\d]{2})([a-f\d]{2})([a-f\d]{2})$/i.exec(fullHex)
        if (!result) return '#1E293B'
        const r = parseInt(result[1], 16)
        const g = parseInt(result[2], 16)
        const b = parseInt(result[3], 16)
        const nr = Math.round(r * 0.15 + 15)
        const ng = Math.round(g * 0.18 + 20)
        const nb = Math.round(b * 0.22 + 30)
        return `rgb(${nr}, ${ng}, ${nb})`
      },
      themeGradientEnd: (state) => {
        const hex = state.theme || '#409EFF'
        const shorthandRegex = /^#?([a-f\d])([a-f\d])([a-f\d])$/i
        const fullHex = hex.replace(shorthandRegex, (m, r, g, b) => r + r + g + g + b + b)
        const result = /^#?([a-f\d]{2})([a-f\d]{2})([a-f\d]{2})$/i.exec(fullHex)
        if (!result) return '#0F172A'
        const r = parseInt(result[1], 16)
        const g = parseInt(result[2], 16)
        const b = parseInt(result[3], 16)
        const nr = Math.round(r * 0.05 + 10)
        const ng = Math.round(g * 0.06 + 12)
        const nb = Math.round(b * 0.08 + 18)
        return `rgb(${nr}, ${ng}, ${nb})`
      }
    },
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
      getLayoutSettings() {
        const currentAppId = sessionStorage.getItem('App-Id')
        const configKey = currentAppId ? `sys.index.layoutSet_${currentAppId}` : `sys.index.layoutSet`
        
        return getConfigKey(configKey).then(res => {
          if (res.code === 200 && res.msg) {
            this.applyLayoutSettings(res.msg)
          } else if (currentAppId) {
            return this.fallbackToGlobalSettings()
          }
        }).catch(() => {
          if (currentAppId) {
            return this.fallbackToGlobalSettings()
          }
        });
      },
      fallbackToGlobalSettings() {
        return getConfigKey("sys.index.layoutSet").then(fallbackRes => {
          if (fallbackRes.code === 200 && fallbackRes.msg) {
            this.applyLayoutSettings(fallbackRes.msg)
          }
        }).catch(err => {
          console.error("加载全局兜底布局设置失败", err)
        })
      },
      applyLayoutSettings(msg) {
        try {
          const layout = JSON.parse(msg);
          this.theme = layout.theme || this.theme;
          this.sideTheme = layout.sideTheme || this.sideTheme;
          this.navType = layout.navType === undefined ? this.navType : layout.navType;
          this.tagsView = layout.tagsView === undefined ? this.tagsView : layout.tagsView;
          this.tagsIcon = layout.tagsIcon === undefined ? this.tagsIcon : layout.tagsIcon;
          this.fixedHeader = layout.fixedHeader === undefined ? this.fixedHeader : layout.fixedHeader;
          this.sidebarLogo = layout.sidebarLogo === undefined ? this.sidebarLogo : layout.sidebarLogo;
          // 缺省必须清空：否则切应用时会残留上一应用的 logo，再保存还会污染当前应用配置
          this.sidebarLogoUrl = layout.sidebarLogoUrl || '';
          this.dynamicTitle = layout.dynamicTitle === undefined ? this.dynamicTitle : layout.dynamicTitle;
          this.footerVisible = layout.footerVisible === undefined ? this.footerVisible : layout.footerVisible;
          this.footerContent = layout.footerContent === undefined ? this.footerContent : layout.footerContent;
          this.sidebarCollapse = layout.sidebarCollapse === undefined ? this.sidebarCollapse : layout.sidebarCollapse;
          this.showSearch = layout.showSearch === undefined ? this.showSearch : layout.showSearch;
          this.showScreenfull = layout.showScreenfull === undefined ? this.showScreenfull : layout.showScreenfull;
          this.showTheme = layout.showTheme === undefined ? this.showTheme : layout.showTheme;
          this.showSize = layout.showSize === undefined ? this.showSize : layout.showSize;
          this.showNotice = layout.showNotice === undefined ? this.showNotice : layout.showNotice;
          this.showMode = layout.showMode === undefined ? this.showMode : layout.showMode;
          this.maxTags = layout.maxTags === undefined ? this.maxTags : Number(layout.maxTags);
          this.menuTextColor = layout.menuTextColor === undefined ? this.menuTextColor : layout.menuTextColor;
          this.menuActiveBg = layout.menuActiveBg === undefined ? this.menuActiveBg : layout.menuActiveBg;
          // 更新本地存储
          const currentAppId = sessionStorage.getItem('App-Id')
          const storageKey = currentAppId ? `layout-setting_${currentAppId}` : `layout-setting`
          localStorage.setItem(storageKey, msg);
        } catch (e) {
          console.error("解析布局设置失败", e);
        }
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
