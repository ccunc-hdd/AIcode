import { ref, reactive, onMounted, computed, watch, unref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import useMetadataStore from '@/store/modules/metadata'

/**
 * LcForm 业务运行时工厂。必须在 <script setup> 顶层同步调用。
 * 禁止 getCurrentInstance。
 * @param {object} opts
 */
export function createLcFormRuntime(opts = {}) {
  const o = (key, fallback) => {
    const v = opts[key]
    if (v === undefined || v === null) {
      return fallback
    }
    return unref(v)
  }
  const emit = (...args) => {
    if (typeof opts.emit === 'function') {
      opts.emit(...args)
    }
  }
  const route = opts.route || {}
  const metadataStore = useMetadataStore()

  function safeJsonParse(str) {
    if (!str) return []
    try {
      const trimmed = str.trim()
      if (trimmed.startsWith('[') || trimmed.startsWith('{')) {
        const processedStr = trimmed
          .replace(/:\s*(-?\d{15,})(?=\s*[,}\]])/g, ': "$1"')
          .replace(/([\[,]\s*)(-?\d{15,})(?=\s*[,}\]])/g, '$1"$2"')
        return JSON.parse(processedStr)
      }
      return trimmed
    } catch (e) {
      try {
        return JSON.parse(str)
      } catch (err) {
        return []
      }
    }
  }

  function resolveRecordId(id) {
    if (id == null || id === '') return id
    if (typeof id === 'object') return id.id ?? id.recordId ?? null
    return id
  }

  function resolveMode(mode) {
    if (mode == null || mode === '') return 'add'
    if (typeof mode === 'object') return String(mode.mode ?? mode.value ?? 'add')
    return String(mode)
  }

  const effectiveId = computed(() => resolveRecordId(o('id')))

  const loading = ref(false)
  const submitLoading = ref(false)
  const columns = ref([])
  const form = reactive({})
  const formRef = ref(null)

  const auditForm = reactive({ message: '' })
  const auditFormRef = ref(null)
  const modelId = ref(null)
  const isWorkflowEnabled = ref(false)
  const instanceId = ref(null)
  const resolvedTaskId = ref(null)
  const submitReviewLoading = ref(false)
  // 默认无权：权限加载完成前不展示保存/修改等操作按钮
  const modelPermission = reactive({
    loaded: false,
    canList: 0,
    canView: 0,
    canAdd: 0,
    canEdit: 0,
    canDelete: 0,
    canImport: 0,
    canExport: 0
  })

  const innerMode = ref('add')
  watch(() => o('mode'), (newVal) => {
    innerMode.value = resolveMode(newVal)
  }, { immediate: true })

  const handleSwitchToEdit = () => {
    if (!modelPermission.loaded || Number(modelPermission.canEdit) !== 1) {
      ElMessage.warning('没有修改权限')
      return
    }
    innerMode.value = 'edit'
    emit('edit')
  }

  const UPLOAD_COMPONENTS = ['upload', 'image-upload', 'audio', 'video']

  const isReadOnly = computed(() => innerMode.value === 'detail' || innerMode.value === 'view' || innerMode.value === 'audit')

  const FULL_ROW_COMPONENT_TYPES = [
    'textarea', 'editor', 'code-editor', 'transfer', 'map', 'remark',
    'upload-file', 'file', 'image', 'upload-image',
    'input-relate', 'related', 'relate-user', 'relate-dept',
    ...UPLOAD_COMPONENTS
  ]

  const isRelateFullRowCol = (col) => {
    const t = col.componentType || ''
    if (['input-relate', 'related', 'relate-user', 'relate-dept'].includes(t)) return true
    return !!(col.relate && String(col.relate).trim())
  }

  const isRelateFormCol = (col) => {
    const t = col.componentType || ''
    if (t === 'input-relate' || t === 'related') return true
    return !!(col.relate && String(col.relate).trim())
  }

  const getColSpan = (col) => {
    if (isRelateFullRowCol(col)) return 24
    if (FULL_ROW_COMPONENT_TYPES.includes(col.componentType)) return 24
    if (col.span != null && col.span !== '') {
      const n = Number(col.span)
      if (!Number.isNaN(n) && n > 0) {
        return Math.min(24, Math.max(1, n))
      }
    }
    return 12
  }

  const activeColumns = computed(() => {
    return columns.value.filter(col => {
      if (innerMode.value === 'add' || innerMode.value === 'copy') {
        return col.isInsert === 1
      } else if (innerMode.value === 'edit' || innerMode.value === 'update') {
        return col.isDetail === 1
      } else if (innerMode.value === 'detail' || innerMode.value === 'view' || innerMode.value === 'audit') {
        return col.isDetail === 1
      }
      return true
    })
  })

  const baseInfoColumns = computed(() => activeColumns.value.filter(col => !isRelateFormCol(col)))
  const relateFormColumns = computed(() => activeColumns.value.filter(col => isRelateFormCol(col)))
  const hasRelateFormCols = computed(() => relateFormColumns.value.length > 0)
  const viewActiveTab = ref('base')
  const isViewMode = computed(() => innerMode.value === 'detail' || innerMode.value === 'view')

  const showViewTabs = computed(() => {
    return isViewMode.value
      && effectiveId.value != null
      && effectiveId.value !== ''
      && (hasRelateFormCols.value || isWorkflowEnabled.value || !!instanceId.value)
  })

  const showViewRelateTabs = showViewTabs

  const canShowSubmitReview = computed(() => {
    if (!isViewMode.value || !isWorkflowEnabled.value) return false
    const status = form.audit_status
    return status == '0' || status === 0 || status == null || status === ''
  })

  const canShowEditInView = computed(() => {
    if (!modelPermission.loaded || Number(modelPermission.canEdit) !== 1) return false
    const status = form.audit_status
    return !['1', '2', 1, 2].includes(status)
  })

  const canShowSave = computed(() => {
    if (!modelPermission.loaded) return false
    if (innerMode.value === 'add' || innerMode.value === 'copy') {
      return Number(modelPermission.canAdd) === 1
    }
    if (innerMode.value === 'edit' || innerMode.value === 'update') {
      return Number(modelPermission.canEdit) === 1
    }
    return false
  })

  const canShowAuditActions = computed(() => {
    if (!isWorkflowEnabled.value || !resolvedTaskId.value) return false
    return isViewMode.value || innerMode.value === 'audit'
  })

  const rules = computed(() => {
    const r = {}
    activeColumns.value.forEach(col => {
      const fieldRules = []
      if (col.isRequired == 1 || col.isRequired === true) {
        const type = ['select', 'cascader', 'tree-select', 'radio', 'checkbox', 'transfer', 'date', 'datetime', 'date-picker', 'time-picker', 'time-select', 'input-relate', 'relate-user', 'relate-dept', 'dept'].includes(col.componentType)
          ? 'change'
          : 'blur'
        fieldRules.push({ required: true, message: `请输入/选择 ${col.columnComment}`, trigger: type })
      }
      if (col.minLength) {
        fieldRules.push({ min: col.minLength, message: `最小长度不能低于 ${col.minLength} 位`, trigger: 'blur' })
      }
      if (col.maxLength) {
        fieldRules.push({ max: col.maxLength, message: `最大长度不能超过 ${col.maxLength} 位`, trigger: 'blur' })
      }
      if (fieldRules.length > 0) {
        r[col.columnName] = fieldRules
      }
    })
    return r
  })

  const fieldOptions = reactive({})

  const isOptionsField = (col) => {
    return ['select', 'options', 'cascader', 'tree-select', 'radio', 'checkbox-group', 'transfer', 'relate-dept', 'dept'].includes(col.componentType)
  }

  const getLabel = (options, value) => {
    if (!options || options.length === 0 || value === undefined || value === null || value === '') return value
    let valArr = value
    if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
      try { valArr = safeJsonParse(value) } catch (e) { valArr = value }
    }
    const resolve = (val) => {
      const stack = [...options]
      while (stack.length > 0) {
        const node = stack.pop()
        if (String(node.id !== undefined ? node.id : node.value) === String(val)) return node.name || node.label
        if (node.children && node.children.length > 0) stack.push(...node.children)
      }
      return val
    }
    if (Array.isArray(valArr)) return valArr.map(v => resolve(v)).join(', ')
    return resolve(valArr)
  }

  const getUploadAction = () => `/lowCode/file/upload/${o('tableName')}`

  const applyColumnsData = async (columnsData) => {
    if (!columnsData) return
    const list = Array.isArray(columnsData) ? columnsData : (columnsData.records || [])
    columns.value = list.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
    for (const col of columns.value) {
      if (isOptionsField(col)) {
        await loadFieldOptions(col)
      }
    }
  }

  const loadModelColumns = async () => {
    loading.value = true
    try {
      const columnsData = await metadataStore.getBusinessColumns(o('tableName'))
      await applyColumnsData(columnsData)
    } catch (e) {
      console.error('加载低代码元数据失败:', e)
    } finally {
      loading.value = false
    }
  }

  const applyStaticColumns = async () => {
    const staticColumns = o('staticColumns')
    if (!staticColumns || !Array.isArray(staticColumns)) return false
    loading.value = true
    try {
      await applyColumnsData(staticColumns)
    } catch (e) {
      console.error('应用静态列配置失败:', e)
    } finally {
      loading.value = false
    }
    return true
  }

  const loadFieldOptions = async (col) => {
    const optionType = col.optionType === 'text' ? 'text' : 'remote'

    if (optionType === 'text') {
      if (col.options) {
        try {
          const parsed = JSON.parse(col.options)
          if (Array.isArray(parsed)) {
            fieldOptions[col.columnName] = parsed
            return
          }
        } catch (e) {
          const opts = col.options.split(',').map(item => {
            const parts = item.split(':')
            return { id: parts[0], name: parts[1] || parts[0] }
          })
          fieldOptions[col.columnName] = opts
          return
        }
      }
      fieldOptions[col.columnName] = []
      return
    }

    if (col.componentType === 'relate-dept' || col.componentType === 'dept') {
      try {
        const res = await request({
          url: '/system/user/deptTree',
          method: 'get'
        })
        if (res.code === 200 && res.data) {
          fieldOptions[col.columnName] = res.data
        }
      } catch (e) {
        console.error('加载部门树失败:', e)
      }
      return
    }

    try {
      const res = await request({
        url: '/system/categoryTree/tree',
        method: 'get',
        params: { categoryType: `${o('tableName')}_${col.columnName}` }
      })
      if (res.code === 200 && res.data) {
        const data = res.data
        if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes(col.componentType)) {
          fieldOptions[col.columnName] = (data && data.length > 0 && data[0].children) ? data[0].children : (data || [])
        } else {
          fieldOptions[col.columnName] = data || []
        }
      }
    } catch (e) {
      console.error(`加载字段 ${col.columnName} 下拉树失败:`, e)
    }
  }

  const loadRecordData = async () => {
    Object.keys(form).forEach(key => delete form[key])
    if (!effectiveId.value || innerMode.value === 'add') return
    loading.value = true
    try {
      const res = await request({
        url: `/lowCode/data/${o('tableName')}/${effectiveId.value}`,
        method: 'get'
      })
      if (res.code === 200 && res.data) {
        const row = res.data
        columns.value.forEach(col => {
          if (UPLOAD_COMPONENTS.includes(col.componentType)) {
            if (row[col.columnName] && typeof row[col.columnName] === 'string') {
              try {
                row[col.columnName] = safeJsonParse(row[col.columnName])
              } catch (e) {
                row[col.columnName] = []
              }
            } else if (!row[col.columnName]) {
              row[col.columnName] = []
            }
          }
        })
        Object.assign(form, row)
        if (innerMode.value === 'copy') {
          if (form.id) delete form.id
        }
      }
    } catch (e) {
      console.error('加载业务详情数据失败:', e)
    } finally {
      loading.value = false
    }
  }

  const loadModelTableInfo = async () => {
    try {
      const res = await request({
        url: '/api/lc/model/table/page',
        method: 'get',
        params: { tableName: o('tableName') }
      })
      if (res.code === 200 && res.data) {
        const rows = res.data.rows || res.data.records || []
        if (rows.length > 0) {
          modelId.value = rows[0].id
          isWorkflowEnabled.value = rows[0].isWorkflowEnabled === '1'
        } else {
          modelId.value = null
          isWorkflowEnabled.value = false
        }
      }
    } catch (e) {
      console.error('查询模型表配置失败:', e)
    }
    await loadModelPermission()
  }

  const loadModelPermission = async () => {
    try {
      if (!modelId.value) {
        modelPermission.loaded = true
        return
      }
      const res = await request({
        url: `/lowCode/modelRole/currentUserInfo/${modelId.value}`,
        method: 'get'
      })
      if (res.code === 200 && res.data) {
        const perm = res.data
        Object.keys(modelPermission).forEach((key) => {
          if (key === 'loaded') return
          if (perm[key] !== undefined && perm[key] !== null) {
            modelPermission[key] = Number(perm[key]) === 1 ? 1 : 0
          }
        })
        if (perm.canList == null) {
          modelPermission.canList = Number(perm.canView) === 1 ? 1 : 0
        }
      }
    } catch (e) {
      console.error('加载模块权限失败:', e)
    } finally {
      modelPermission.loaded = true
    }
  }

  const loadInstanceId = async () => {
    if (!effectiveId.value || !isWorkflowEnabled.value || innerMode.value === 'add') {
      instanceId.value = null
      return
    }
    if (innerMode.value === 'audit' && route.query?.instanceId) {
      instanceId.value = route.query.instanceId
      return
    }
    try {
      const res = await request({
        url: '/api/lc/flow/instanceId',
        method: 'get',
        params: {
          tableName: o('tableName'),
          recordId: effectiveId.value
        }
      })
      if (res.code === 200 && res.data) {
        instanceId.value = res.data
      } else {
        instanceId.value = null
      }
    } catch (e) {
      console.error('获取工作流实例 ID 失败:', e)
      instanceId.value = null
    }
  }

  const loadTodoTask = async () => {
    resolvedTaskId.value = null
    if (!effectiveId.value || !modelId.value || !isWorkflowEnabled.value) return
    if (innerMode.value === 'add' || innerMode.value === 'copy') return
    try {
      const todoRes = await request({
        url: '/flow/execute/toDoPage',
        method: 'get',
        params: { pageNum: 1, pageSize: 999 }
      })
      const businessId = `${modelId.value}:${effectiveId.value}`
      const hit = (todoRes.rows || []).find(task => String(task.businessId) === businessId)
      if (hit) {
        resolvedTaskId.value = hit.id
      }
    } catch (e) {
      console.error('匹配待办任务失败:', e)
      resolvedTaskId.value = null
    }
  }

  const handleSubmit = async () => {
    if (!formRef.value) return
    if (innerMode.value === 'add' || innerMode.value === 'copy') {
      if (!modelPermission.loaded || Number(modelPermission.canAdd) !== 1) {
        ElMessage.warning('没有新增权限')
        return
      }
    } else if (innerMode.value === 'edit' || innerMode.value === 'update') {
      if (!modelPermission.loaded || Number(modelPermission.canEdit) !== 1) {
        ElMessage.warning('没有修改权限')
        return
      }
    }

    await formRef.value.validate(async (valid) => {
      if (!valid) return
      submitLoading.value = true
      try {
        const postData = { ...form, ...o('extraData', {}) }
        columns.value.forEach(col => {
          if (UPLOAD_COMPONENTS.includes(col.componentType)) {
            if (Array.isArray(postData[col.columnName])) {
              postData[col.columnName] = JSON.stringify(postData[col.columnName])
            }
          }
        })

        let res
        if (innerMode.value === 'add' || innerMode.value === 'copy') {
          res = await request({
            url: `/lowCode/data/${o('tableName')}`,
            method: 'post',
            data: postData
          })
        } else if (innerMode.value === 'edit' || innerMode.value === 'update') {
          res = await request({
            url: `/lowCode/data/${o('tableName')}/${effectiveId.value}`,
            method: 'put',
            data: postData
          })
        }

        if (res && res.code === 200) {
          ElMessage.success('保存成功')
          emit('success', res.data)
          emit('save-success', res.data)
        }
      } catch (e) {
        console.error('表单提交失败:', e)
      } finally {
        submitLoading.value = false
      }
    })
  }

  const handleSubmitReview = async () => {
    if (!modelId.value || !effectiveId.value) {
      ElMessage.error('无法获取模型或记录信息，无法提审')
      return
    }
    try {
      await ElMessageBox.confirm('确认提交审核吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
      submitReviewLoading.value = true
      const res = await request({
        url: '/api/lc/flow/submit',
        method: 'post',
        data: { modelId: modelId.value, recordId: effectiveId.value }
      })
      if (res.code === 200) {
        ElMessage.success('提交审核成功')
        await loadRecordData()
        await loadInstanceId()
        await loadTodoTask()
        emit('success', res.data)
      } else {
        ElMessage.error(res.msg || '提交审核失败')
      }
    } catch (e) {
      if (e !== 'cancel') console.error('提交审核失败:', e)
    } finally {
      submitReviewLoading.value = false
    }
  }

  const handleAuditApprove = async () => {
    if (!auditFormRef.value || !resolvedTaskId.value) return
    await auditFormRef.value.validate(async (valid) => {
      if (!valid) return
      loading.value = true
      try {
        const res = await request({
          url: '/api/lc/flow/approve',
          method: 'post',
          data: {
            taskId: resolvedTaskId.value,
            modelId: modelId.value,
            recordId: effectiveId.value,
            message: auditForm.message,
            data: {}
          }
        })
        if (res.code === 200) {
          ElMessage.success('审批通过成功')
          await loadRecordData()
          await loadInstanceId()
          await loadTodoTask()
          emit('success')
        }
      } catch (e) {
        console.error('审批通过失败:', e)
      } finally {
        loading.value = false
      }
    })
  }

  const handleAuditReject = async () => {
    if (!auditFormRef.value || !resolvedTaskId.value) return
    await auditFormRef.value.validate(async (valid) => {
      if (!valid) return
      loading.value = true
      try {
        const res = await request({
          url: '/api/lc/flow/reject',
          method: 'post',
          data: {
            taskId: resolvedTaskId.value,
            modelId: modelId.value,
            recordId: effectiveId.value,
            message: auditForm.message
          }
        })
        if (res.code === 200) {
          ElMessage.success('审批驳回成功')
          await loadRecordData()
          await loadInstanceId()
          await loadTodoTask()
          emit('success')
        }
      } catch (e) {
        console.error('审批驳回失败:', e)
      } finally {
        loading.value = false
      }
    })
  }

  const refreshAfterMeta = async () => {
    await loadModelTableInfo()
    await loadRecordData()
    await loadInstanceId()
    await loadTodoTask()
  }

  onMounted(async () => {
    const usedStatic = await applyStaticColumns()
    if (!usedStatic) {
      await loadModelColumns()
    }
    await refreshAfterMeta()
  })

  // 解包后共享单例：用 computed 保证追踪到 opts getter（activeField.relate 等）
  const tableName = computed(() => o('tableName', '') || '')
  const layoutMode = computed(() => o('layoutMode', 'standard') || 'standard')
  const extraData = computed(() => o('extraData', {}) || {})
  const id = computed(() => o('id', null))
  const mode = computed(() => resolveMode(o('mode', 'add')))
  const instanceKey = computed(() => {
    const k = o('key')
    return k == null || k === '' ? '' : String(k)
  })

  const reloadFormForBind = async (forceMeta) => {
    if (forceMeta || columns.value.length === 0) {
      const usedStatic = await applyStaticColumns()
      if (!usedStatic) {
        await loadModelColumns()
      }
      await loadModelTableInfo()
    }
    await loadRecordData()
    await loadInstanceId()
    await loadTodoTask()
  }

  watch([() => effectiveId.value, mode, tableName], async (newVal, oldVal) => {
    const [newId, newMode, newTableName] = newVal
    const [oldId, oldMode, oldTableName] = oldVal || []
    const forceMeta = newTableName !== oldTableName || columns.value.length === 0
    await reloadFormForBind(forceMeta)
  }, { immediate: false })

  // 对齐解包前 <lc-form :key="formInstanceKey">：tab 切换时 key 变则整实例重载
  watch(instanceKey, async (k, prev) => {
    if (!k || k === prev) return
    await reloadFormForBind(true)
  })

  // 嵌套 relate：staticColumns 随 activeTab 的 subColumns 变化
  watch(() => o('staticColumns'), async (cols, prev) => {
    if (!cols || !Array.isArray(cols)) return
    if (cols === prev) return
    await applyStaticColumns()
    await refreshAfterMeta()
  }, { deep: true })

  return reactive({
    loading,
    submitLoading,
    columns,
    form,
    formRef,
    auditForm,
    auditFormRef,
    modelId,
    isWorkflowEnabled,
    instanceId,
    resolvedTaskId,
    submitReviewLoading,
    innerMode,
    effectiveId,
    isReadOnly,
    activeColumns,
    baseInfoColumns,
    relateFormColumns,
    hasRelateFormCols,
    viewActiveTab,
    isViewMode,
    showViewTabs,
    showViewRelateTabs,
    canShowSubmitReview,
    canShowEditInView,
    canShowSave,
    canShowAuditActions,
    modelPermission,
    rules,
    fieldOptions,
    tableName,
    layoutMode,
    extraData,
    id,
    mode,
    getColSpan,
    isOptionsField,
    getLabel,
    getUploadAction,
    handleSwitchToEdit,
    handleSubmit,
    handleSubmitReview,
    handleAuditApprove,
    handleAuditReject,
    loadModelColumns,
    loadRecordData,
    loadModelTableInfo,
    loadInstanceId,
    loadTodoTask,
    reloadFromBind: reloadFormForBind
  })
}
