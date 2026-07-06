import Cookies from 'js-cookie'
import { isMobile } from '@/utils/device'
import { TerminalType } from '@/utils/routeContext'
import useSettingsStore from './settings'

const useAppStore = defineStore(
  'app',
  {
    state: () => ({
      appKey: null,
      terminal: localStorage.getItem('last-work-type') || TerminalType.ADMIN,
      sidebar: {
        opened: Cookies.get('sidebarStatus') !== undefined ? !!+Cookies.get('sidebarStatus') : !useSettingsStore().sidebarCollapse,
        withoutAnimation: false,
        hide: false
      },
      device: isMobile() ? 'mobile' : 'desktop',
      size: Cookies.get('size') || 'default'
    }),
    getters: {
      isMobileDevice: (state) => state.device === 'mobile',
      contextId: (state) => `${state.terminal}@${state.appKey || 'main'}`,
    },
    actions: {
      setContext({ appKey, terminal }) {
        this.appKey = appKey ?? null
        if (terminal) {
          this.terminal = terminal
          if (this.terminal !== TerminalType.PORTAL) {
            localStorage.setItem('last-work-type', this.terminal)
          }
        }
        if (this.appKey) {
          sessionStorage.setItem('App-Id', this.appKey)
        } else {
          sessionStorage.removeItem('App-Id')
        }
      },
      clearAppKey() {
        this.appKey = null
        sessionStorage.removeItem('App-Id')
      },
      toggleSideBar(withoutAnimation) {
        if (this.sidebar.hide) {
          return false
        }
        this.sidebar.opened = !this.sidebar.opened
        this.sidebar.withoutAnimation = withoutAnimation
        if (this.sidebar.opened) {
          Cookies.set('sidebarStatus', 1, { path: '/' })
        } else {
          Cookies.set('sidebarStatus', 0, { path: '/' })
        }
      },
      closeSideBar({ withoutAnimation }) {
        Cookies.set('sidebarStatus', 0, { path: '/' })
        this.sidebar.opened = false
        this.sidebar.withoutAnimation = withoutAnimation
      },
      toggleDevice(device) {
        this.device = device
      },
      setSize(size) {
        this.size = size
        Cookies.set('size', size, { path: '/' })
      },
      toggleSideBarHide(status) {
        this.sidebar.hide = status
      }
    }
  })

export default useAppStore
