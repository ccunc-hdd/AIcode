import { defineStore } from 'pinia'
import type { ComponentItem, FormConf, VisualizationTemplateData } from '../types/designer'

export interface DesignerState {
  template: VisualizationTemplateData
  layout: ComponentItem[]
  formConf: FormConf
  selectedId: string | null
  deviceMode: 'pc' | 'mobile'
  previewMode: boolean
  historyList: string[]
  historyIndex: number
}

function generateId(): string {
  return 'c_' + Math.random().toString(36).substring(2, 10)
}

function deepFind(list: ComponentItem[], id: string): ComponentItem | null {
  for (const item of list) {
    if (item.i === id || item.id === id) return item
    if (item.children && item.children.length > 0) {
      const found = deepFind(item.children, id)
      if (found) return found
    }
    if (item.tabs && item.tabs.length > 0) {
      for (const tab of item.tabs) {
        if (tab.children && tab.children.length > 0) {
          const found = deepFind(tab.children, id)
          if (found) return found
        }
      }
    }
  }
  return null
}

function deepRemove(list: ComponentItem[], id: string): boolean {
  const idx = list.findIndex(item => item.i === id || item.id === id)
  if (idx !== -1) {
    list.splice(idx, 1)
    return true
  }
  for (const item of list) {
    if (item.children && deepRemove(item.children, id)) return true
    if (item.tabs) {
      for (const tab of item.tabs) {
        if (tab.children && deepRemove(tab.children, id)) return true
      }
    }
  }
  return false
}

export const useVisualizationDesignerStore = defineStore('visualizationDesigner', {
  state: (): DesignerState => ({
    template: {
      name: '未命名设计',
      isPc: 1,
      isTemplate: 0,
      showType: 1
    },
    layout: [],
    formConf: {
      formRef: 'elForm',
      formModel: 'formData',
      size: 'default',
      labelPosition: 'right',
      labelWidth: 120,
      gutter: 15,
      bgColor: '#ffffff',
      borderRadius: 4
    },
    selectedId: null,
    deviceMode: 'pc',
    previewMode: false,
    historyList: [],
    historyIndex: -1
  }),

  getters: {
    selectedComponent(state): ComponentItem | null {
      if (!state.selectedId) return null
      return deepFind(state.layout, state.selectedId)
    },
    canUndo(state): boolean {
      return state.historyIndex > 0
    },
    canRedo(state): boolean {
      return state.historyIndex < state.historyList.length - 1
    }
  },

  actions: {
    recordHistory() {
      const snapshot = JSON.stringify({
        layout: this.layout,
        formConf: this.formConf
      })
      if (this.historyIndex < this.historyList.length - 1) {
        this.historyList = this.historyList.slice(0, this.historyIndex + 1)
      }
      this.historyList.push(snapshot)
      if (this.historyList.length > 30) {
        this.historyList.shift()
      } else {
        this.historyIndex++
      }
    },

    undo() {
      if (!this.canUndo) return
      this.historyIndex--
      const data = JSON.parse(this.historyList[this.historyIndex])
      this.layout = data.layout
      this.formConf = data.formConf
    },

    redo() {
      if (!this.canRedo) return
      this.historyIndex++
      const data = JSON.parse(this.historyList[this.historyIndex])
      this.layout = data.layout
      this.formConf = data.formConf
    },

    selectComponent(id: string | null) {
      this.selectedId = id
    },

    addComponent(component: Partial<ComponentItem>, targetContainerId?: string) {
      const newId = generateId()
      const newItem: ComponentItem = {
        id: newId,
        i: newId,
        nameDisplay: component.nameDisplay || '新组件',
        displayType: component.displayType || 'string',
        x: component.x ?? 0,
        y: component.y ?? 0,
        w: component.w ?? (this.deviceMode === 'mobile' ? 24 : 12),
        h: component.h ?? 4,
        span: component.span ?? 12,
        columnName: component.columnName || newId,
        placeholder: component.placeholder || '',
        required: component.required ?? 0,
        disabled: component.disabled ?? 0,
        readonly: component.readonly ?? 0,
        style: component.style ? { ...component.style } : { 'text-align': 'left' },
        props: component.props ? { ...component.props } : {},
        config: component.config ? { ...component.config } : {},
        children: component.children ? [...component.children] : undefined,
        tabs: component.tabs ? JSON.parse(JSON.stringify(component.tabs)) : undefined,
        optionsArray: component.optionsArray ? [...component.optionsArray] : undefined
      }

      if (targetContainerId) {
        const container = deepFind(this.layout, targetContainerId)
        if (container) {
          if (container.children) {
            container.children.push(newItem)
          } else if (container.tabs && container.tabs.length > 0) {
            const active = container.tabs.find(t => t.name === container.activeTab) || container.tabs[0]
            if (active) active.children.push(newItem)
          }
        } else {
          this.layout.push(newItem)
        }
      } else {
        this.layout.push(newItem)
      }

      this.selectedId = newId
      this.recordHistory()
    },

    removeComponent(id: string) {
      deepRemove(this.layout, id)
      if (this.selectedId === id) {
        this.selectedId = null
      }
      this.recordHistory()
    },

    cloneComponent(id: string) {
      const target = deepFind(this.layout, id)
      if (!target) return
      const cloneItem: ComponentItem = JSON.parse(JSON.stringify(target))
      const newId = generateId()
      cloneItem.id = newId
      cloneItem.i = newId
      cloneItem.nameDisplay += ' (副本)'
      cloneItem.columnName = newId

      this.layout.push(cloneItem)
      this.selectedId = newId
      this.recordHistory()
    },

    clearLayout() {
      this.layout = []
      this.selectedId = null
      this.recordHistory()
    },

    setDeviceMode(mode: 'pc' | 'mobile') {
      this.deviceMode = mode
      this.template.isPc = mode === 'pc' ? 1 : 0
    },

    initFromTemplate(data: VisualizationTemplateData) {
      this.template = data
      if (data.isPc !== undefined) {
        this.deviceMode = data.isPc === 1 ? 'pc' : 'mobile'
      }
      if (data.result) {
        this.layout = data.result.html || []
        this.formConf = data.result.form || this.formConf
      } else if (data.configs) {
        try {
          const parsed = JSON.parse(data.configs)
          this.layout = parsed.html || []
          this.formConf = parsed.form || this.formConf
        } catch (e) {
          console.error('配置反序列化失败:', e)
        }
      }
      if (this.layout.length > 0) {
        this.selectedId = this.layout[0].i || this.layout[0].id
      }
      this.historyList = []
      this.historyIndex = -1
      this.recordHistory()
    }
  }
})
