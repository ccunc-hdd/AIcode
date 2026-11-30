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

function findLocation(list: ComponentItem[], id: string, parent: ComponentItem | null = null): { list: ComponentItem[]; index: number; parent: ComponentItem | null } | null {
  for (let i = 0; i < list.length; i++) {
    const item = list[i]
    if (item.i === id || item.id === id) {
      return { list, index: i, parent }
    }
    if (item.children && item.children.length > 0) {
      const found = findLocation(item.children, id, item)
      if (found) return found
    }
    if (item.tabs && item.tabs.length > 0) {
      for (const tab of item.tabs) {
        if (tab.children && tab.children.length > 0) {
          const found = findLocation(tab.children, id, item)
          if (found) return found
        }
      }
    }
  }
  return null
}

function normalizeLayoutItem(item: any, existingIds = new Set<string>()): ComponentItem {
  if (!item || typeof item !== 'object') return item
  let uid = item.i || item.id
  if (!uid || existingIds.has(uid)) {
    uid = generateId()
  }
  existingIds.add(uid)
  item.i = uid
  item.id = uid

  // 确保 props 存在
  if (!item.props || typeof item.props !== 'object') {
    item.props = {}
  }

  // 兼容老格式或 dataConfig 映射（确保进入设计器时能正确读取到已配置的数据服务接口）
  if (item.dataConfig && typeof item.dataConfig === 'object') {
    if (!item.props.serviceCode && item.dataConfig.url) {
      item.props.serviceCode = item.dataConfig.url
    }
    if (!item.props.dataSourceMode) {
      item.props.dataSourceMode = item.dataConfig.type === 'mock' ? 'mock' : 'service'
    }
    if (item.dataConfig.categoryField && !item.props.categoryField) {
      item.props.categoryField = item.dataConfig.categoryField
    }
    if (item.dataConfig.valueField && !item.props.valueField) {
      item.props.valueField = item.dataConfig.valueField
    }
    if (item.dataConfig.series && !item.props.series) {
      item.props.series = item.dataConfig.series
    }
    if (item.dataConfig.xField && !item.props.xField) {
      item.props.xField = item.dataConfig.xField
    }
    if (item.dataConfig.yField && !item.props.yField) {
      item.props.yField = item.dataConfig.yField
    }
    if (item.dataConfig.viewMode && !item.props.listStyle) {
      item.props.listStyle = item.dataConfig.viewMode
    }
  }

  // 兼容根节点上的 title/nameDisplay 映射到 props
  if (item.title && !item.props.title) {
    item.props.title = item.title
  } else if (!item.props.title && item.nameDisplay) {
    item.props.title = item.nameDisplay
  }

  // 若组件已配置 serviceCode 则确保数据源模式为 service
  if (item.props.serviceCode && !item.props.dataSourceMode) {
    item.props.dataSourceMode = 'service'
  }

  // 纠正 w 和 span，全宽组件强制 24 栅格，其余组件 4-24 栅格
  const fullWidthTypes = ['alert', 'divider', 'canvas', 'collapse', 'tabs']
  if (fullWidthTypes.includes(item.displayType)) {
    item.w = 24
    item.span = 24
  } else {
    let raw = Number(item.span ?? item.w)
    if (!raw || isNaN(raw) || raw < 4) {
      raw = 12
    }
    const safe = Math.min(24, Math.max(4, Math.round(raw)))
    item.w = safe
    item.span = safe
  }

  // 递归处理子容器
  if (Array.isArray(item.children)) {
    item.children = item.children.map((child: any) => normalizeLayoutItem(child, existingIds))
  }
  if (Array.isArray(item.tabs)) {
    item.tabs.forEach((tab: any) => {
      if (Array.isArray(tab.children)) {
        tab.children = tab.children.map((child: any) => normalizeLayoutItem(child, existingIds))
      }
    })
  }
  return item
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
      // 如果未指定 columnName，且是需要建表的新字段组件，生成规范的小写英文下划线字段标识符
      const isField = component.isNewColumn ?? ['input', 'select', 'upload', 'business'].includes(component.category || '')
      const generatedColName = isField ? `col_${Math.random().toString(36).slice(2, 8)}` : newId

      const newItem: ComponentItem = {
        id: newId,
        i: newId,
        nameDisplay: component.nameDisplay || '新组件',
        displayType: component.displayType || 'string',
        category: component.category,
        fromModel: component.fromModel ?? false,
        isNewColumn: component.isNewColumn ?? (isField && !component.fromModel),
        columnType: component.columnType,
        x: component.x ?? 0,
        y: component.y ?? 0,
        w: component.w ?? (this.deviceMode === 'mobile' ? 24 : 12),
        h: component.h ?? 4,
        span: component.span ?? 12,
        columnName: component.columnName || generatedColName,
        placeholder: component.placeholder || '',
        required: component.required ?? 0,
        disabled: component.disabled ?? 0,
        readonly: component.readonly ?? 0,
        defaultValue: component.defaultValue,
        style: component.style ? { ...component.style } : { 'text-align': 'left' },
        props: component.props ? { ...component.props } : {},
        config: component.config ? { ...component.config } : {},
        children: component.children ? [...component.children] : (['canvas', 'cards', 'collapse'].includes(component.displayType || '') ? [] : undefined),
        tabs: component.tabs ? JSON.parse(JSON.stringify(component.tabs)) : undefined,
        optionsArray: component.optionsArray ? [...component.optionsArray] : undefined
      }

      if (targetContainerId) {
        const container = deepFind(this.layout, targetContainerId)
        if (container) {
          if (container.displayType === 'tabs') {
            if (!container.tabs || container.tabs.length === 0) {
              container.tabs = [
                { label: '页签一', name: 'tab1', children: [] },
                { label: '页签二', name: 'tab2', children: [] }
              ]
            }
            const activeTabName = container.activeTab || container.tabs[0].name
            const targetTab = container.tabs.find(t => t.name === activeTabName) || container.tabs[0]
            if (!targetTab.children) targetTab.children = []
            targetTab.children.push(newItem)
          } else {
            if (!container.children) container.children = []
            container.children.push(newItem)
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
      if (cloneItem.fromModel) {
        // 模型字段组件复制时依然保持来自模型
      } else if (cloneItem.isNewColumn) {
        // 新建列组件复制时分配新的合法数据库字段名
        cloneItem.columnName = `col_${Math.random().toString(36).slice(2, 8)}`
      } else {
        cloneItem.columnName = newId
      }

      const loc = findLocation(this.layout, id)
      if (loc) {
        loc.list.splice(loc.index + 1, 0, cloneItem)
      } else {
        this.layout.push(cloneItem)
      }
      this.selectedId = newId
      this.recordHistory()
    },

    moveStep(id: string, direction: 'up' | 'down') {
      const loc = findLocation(this.layout, id)
      if (!loc) return
      const targetIndex = direction === 'up' ? loc.index - 1 : loc.index + 1
      if (targetIndex < 0 || targetIndex >= loc.list.length) return
      const [item] = loc.list.splice(loc.index, 1)
      loc.list.splice(targetIndex, 0, item)
      this.selectedId = item.i || item.id
      this.recordHistory()
    },

    insertComponent(component: Partial<ComponentItem>, targetId: string, position: 'before' | 'after' = 'before') {
      const newId = generateId()
      const isField = component.isNewColumn ?? ['input', 'select', 'upload', 'business'].includes(component.category || '')
      const generatedColName = isField ? `col_${Math.random().toString(36).slice(2, 8)}` : newId

      const newItem: ComponentItem = {
        id: newId,
        i: newId,
        nameDisplay: component.nameDisplay || '新组件',
        displayType: component.displayType || 'string',
        category: component.category,
        fromModel: component.fromModel ?? false,
        isNewColumn: component.isNewColumn ?? (isField && !component.fromModel),
        columnType: component.columnType,
        x: component.x ?? 0,
        y: component.y ?? 0,
        w: component.w ?? (this.deviceMode === 'mobile' ? 24 : 12),
        h: component.h ?? 4,
        span: component.span ?? 12,
        columnName: component.columnName || generatedColName,
        placeholder: component.placeholder || '',
        required: component.required ?? 0,
        disabled: component.disabled ?? 0,
        readonly: component.readonly ?? 0,
        defaultValue: component.defaultValue,
        style: component.style ? { ...component.style } : { 'text-align': 'left' },
        props: component.props ? { ...component.props } : {},
        config: component.config ? { ...component.config } : {},
        children: component.children ? [...component.children] : (['canvas', 'cards', 'collapse'].includes(component.displayType || '') ? [] : undefined),
        tabs: component.tabs ? JSON.parse(JSON.stringify(component.tabs)) : undefined,
        optionsArray: component.optionsArray ? [...component.optionsArray] : undefined
      }

      const targetLoc = findLocation(this.layout, targetId)
      if (targetLoc) {
        let insertIndex = position === 'after' ? targetLoc.index + 1 : targetLoc.index
        targetLoc.list.splice(insertIndex, 0, newItem)
      } else {
        this.layout.push(newItem)
      }

      this.selectedId = newId
      this.recordHistory()
    },

    moveComponent(sourceId: string, targetId: string, position: 'before' | 'after' = 'before') {
      if (sourceId === targetId) return

      const sourceNode = deepFind(this.layout, sourceId)
      if (!sourceNode) return
      // 防止将父节点移入自己的子节点内部
      if (deepFind(sourceNode.children || [], targetId)) return
      if (sourceNode.tabs && sourceNode.tabs.some(tab => deepFind(tab.children || [], targetId))) return

      const sourceLoc = findLocation(this.layout, sourceId)
      if (!sourceLoc) return
      const [removedItem] = sourceLoc.list.splice(sourceLoc.index, 1)

      const targetLoc = findLocation(this.layout, targetId)
      if (!targetLoc) {
        sourceLoc.list.splice(sourceLoc.index, 0, removedItem)
        return
      }

      let insertIndex = position === 'after' ? targetLoc.index + 1 : targetLoc.index
      targetLoc.list.splice(insertIndex, 0, removedItem)

      this.selectedId = removedItem.i || removedItem.id
      this.recordHistory()
    },

    moveToContainer(sourceId: string, targetContainerId?: string) {
      if (sourceId === targetContainerId) return

      const sourceNode = deepFind(this.layout, sourceId)
      if (!sourceNode) return
      // 防止将父节点移入自己的子节点内部
      if (targetContainerId) {
        if (deepFind(sourceNode.children || [], targetContainerId)) return
        if (sourceNode.tabs && sourceNode.tabs.some(tab => deepFind(tab.children || [], targetContainerId))) return
      }

      const sourceLoc = findLocation(this.layout, sourceId)
      if (!sourceLoc) return
      const [removedItem] = sourceLoc.list.splice(sourceLoc.index, 1)

      if (targetContainerId) {
        const container = deepFind(this.layout, targetContainerId)
        if (container) {
          if (container.displayType === 'tabs') {
            if (!container.tabs || container.tabs.length === 0) {
              container.tabs = [
                { label: '页签一', name: 'tab1', children: [] },
                { label: '页签二', name: 'tab2', children: [] }
              ]
            }
            const activeTabName = container.activeTab || container.tabs[0].name
            const targetTab = container.tabs.find(t => t.name === activeTabName) || container.tabs[0]
            if (!targetTab.children) targetTab.children = []
            targetTab.children.push(removedItem)
          } else {
            if (!container.children) container.children = []
            container.children.push(removedItem)
          }
        } else {
          this.layout.push(removedItem)
        }
      } else {
        this.layout.push(removedItem)
      }

      this.selectedId = removedItem.i || removedItem.id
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

    initFromTemplate(data: any) {
      if (!data) return
      this.template = { ...data }
      if (data.isPc !== undefined) {
        this.deviceMode = data.isPc === 1 ? 'pc' : 'mobile'
      }

      let parsedResult: any = data.result
      if (!parsedResult && data.configs) {
        try {
          parsedResult = typeof data.configs === 'string' ? JSON.parse(data.configs) : data.configs
        } catch (e) {
          console.error('配置反序列化失败:', e)
        }
      }

      // 如果 parsedResult 是字符串（例如未被自动转为对象的 JSON 字符串）
      if (typeof parsedResult === 'string') {
        try {
          parsedResult = JSON.parse(parsedResult)
        } catch (e) {
          console.error('解析 parsedResult 字符串失败:', e)
        }
      }

      if (parsedResult && typeof parsedResult === 'object') {
        const rawList = parsedResult.html || []
        const existingIds = new Set<string>()
        this.layout = rawList.map((cItem: any) => normalizeLayoutItem(cItem, existingIds))
        this.formConf = parsedResult.form || this.formConf
      } else {
        this.layout = []
      }

      if (this.layout.length > 0) {
        this.selectedId = this.layout[0].i || this.layout[0].id
      } else {
        this.selectedId = null
      }
      this.historyList = []
      this.historyIndex = -1
      this.recordHistory()
    }
  }
})
