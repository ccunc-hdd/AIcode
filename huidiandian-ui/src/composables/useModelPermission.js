import { reactive, toRefs } from 'vue'
import { getCurrentUserPermission } from '@/api/lowCode/modelRole'
import request from '@/utils/request'

const ACTION_FIELD_MAP = {
  list: 'canList',
  view: 'canView',
  add: 'canAdd',
  copy: 'canAdd',
  edit: 'canEdit',
  batchEdit: 'canEdit',
  delete: 'canDelete',
  batchDelete: 'canDelete',
  import: 'canImport',
  export: 'canExport',
  download: 'canDownload',
  preview: 'canPreview',
  batchSubmitReview: 'canEdit',
  batchAudit: 'canEdit'
}

function createDefaultPermission(enabled = false) {
  const flag = enabled ? 1 : 0
  return {
    loaded: false,
    canList: flag,
    canView: flag,
    canAdd: flag,
    canEdit: flag,
    canDelete: flag,
    canDownload: flag,
    canPreview: flag,
    canImport: flag,
    canExport: flag
  }
}

/**
 * 加载并消费低代码模块操作权限（列表/详情/增删改等）。
 * @param {object} options
 * @param {import('vue').Ref|number|string|Function} [options.modelId]
 * @param {import('vue').Ref|string|Function} [options.tableName]
 */
export function useModelPermission(options = {}) {
  // 默认无权，等接口返回后再放开对应按钮
  const state = reactive(createDefaultPermission(false))

  const resolveValue = (value) => {
    if (typeof value === 'function') {
      return value()
    }
    if (value && typeof value === 'object' && 'value' in value) {
      return value.value
    }
    return value
  }

  const applyPermission = (perm) => {
    if (!perm) {
      return
    }
    Object.keys(state).forEach((key) => {
      if (key === 'loaded') {
        return
      }
      if (perm[key] !== undefined && perm[key] !== null) {
        state[key] = Number(perm[key]) === 1 ? 1 : 0
      }
    })
    if (state.canList == null) {
      state.canList = Number(perm.canView) === 1 ? 1 : 0
    }
    state.loaded = true
  }

  const resolveModelId = async () => {
    const directId = resolveValue(options.modelId)
    if (directId !== undefined && directId !== null && directId !== '') {
      return directId
    }
    const tableName = resolveValue(options.tableName)
    if (!tableName) {
      return null
    }
    const res = await request({
      url: `/lowCode/model/table/info/${tableName}`,
      method: 'get'
    })
    if (res.code === 200 && res.data) {
      return res.data.id
    }
    return null
  }

  const loadPermission = async () => {
    try {
      const modelId = await resolveModelId()
      if (!modelId) {
        state.loaded = true
        return state
      }
      const res = await getCurrentUserPermission(modelId)
      if (res.code === 200 && res.data) {
        applyPermission(res.data)
      } else {
        state.loaded = true
      }
    } catch (e) {
      console.error('加载模块权限失败:', e)
      state.loaded = true
    }
    return state
  }

  const hasAction = (action) => {
    const field = ACTION_FIELD_MAP[action]
    if (!field) {
      return false
    }
    if (!state.loaded) {
      return false
    }
    return Number(state[field]) === 1
  }

  return {
    ...toRefs(state),
    permission: state,
    loadPermission,
    hasAction,
    ACTION_FIELD_MAP
  }
}

export { ACTION_FIELD_MAP }
