import { ref, reactive, onMounted, watch, computed, unref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request, { download } from '@/utils/request'
import useMetadataStore from '@/store/modules/metadata'
import { getCustomDetailPage } from '@/api/lowCode/dynamicPage'
import { publishListSelection } from '@/utils/octopHostContext'

/**
 * LcList 业务运行时工厂。必须在 <script setup> 顶层同步调用。
 * @param {object} opts
 */
export function createLcListRuntime(opts = {}) {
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
  const router = opts.router

  const customDetailRoutePath = ref('')
  const metadataStore = useMetadataStore()

  const mapTypeToComponent = (type) => {
    if (!type) return 'input'
    
    const typeMap = {
      'String': 'input',
      'number': 'input-number',
      'Integer': 'input-number',
      'Long': 'input-number',
      'Double': 'input-number',
      'Float': 'input-number',
      'BigDecimal': 'input-number',
      'Date': 'date',
      'DateTime': 'datetime',
      'Timestamp': 'datetime',
      'Boolean': 'select'
    }
    
    return typeMap[type] || 'input'
  }
  
  
  const loading = ref(false)
  const showSearch = ref(o('showSearch', true))
  const columns = ref([])
  const dataList = ref([])
  const total = ref(0)
  const selectedRows = ref([])
  
  // #region unpack-feature:tree
  // 左侧分类树相关状态
  const isTreeCollapsed = ref(false)
  const treeData = ref([])
  const treeRef = ref(null)
  // #endregion unpack-feature:tree
  
  // 搜索表单条件模型
  const queryParams = reactive({
    pageNum: 1,
    pageSize: o('pageSize', 10)
  })
  
  // 内置表单弹窗的状态管理
  const formDialog = reactive({
    open: false,
    title: '表单详情',
    path: '',
    mode: 'view',
    id: null,
    extraData: {}
  })
  
  // #region unpack-feature:import
  // 导入相关状态
  const importDialogVisible = ref(false)
  const importLoading = ref(false)
  const uploadRef = ref(null)
  const importFile = ref(null)
  // #endregion unpack-feature:import
  
  // 批量操作状态
  const showBatchDialog = ref(false)
  const batchSubmitting = ref(false)
  const batchForm = reactive({
    field: '',
    scope: 'selected',
    value: ''
  })
  
  // #region unpack-feature:advanced
  // 高级搜索状态
  const showAdvancedQuery = ref(false)
  const advancedParams = reactive({})
  // #endregion unpack-feature:advanced
  
  // 审核状态判断
  const hasAuditStatus = computed(() => {
    return listColumns.value.some(col => col.columnName === 'audit_status') || columns.value.some(col => col.columnName === 'audit_status')
  })
  
  // 可进行批量修改的字段
  const batchFields = computed(() => {
    return listColumns.value.filter(col => {
      return !['id', 'audit_status', 'createTime', 'updateTime', 'delFlag', 'userId', 'deptId', 'unitId'].includes(col.columnName) &&
             !['image-upload', 'upload'].includes(col.componentType)
    })
  })
  
  const getBatchFieldCol = (fieldName) => {
    return batchFields.value.find(c => c.columnName === fieldName) || {}
  }
  
  // #region unpack-feature:advanced
  // 可用于高级搜索的字段
  const advancedSearchFields = computed(() => {
    return queryColumns.value.filter(col => {
      return !['id', 'audit_status'].includes(col.columnName)
    })
  })
  // #endregion unpack-feature:advanced
  
  // 筛选出可用于过滤条件 (isQuery === 1) 的字段
  const queryColumns = ref([])
  // 筛选出可在列表 (isList === 1) 中呈现的字段
  const listColumns = ref([])
  // 各字段对应的备选项字典映射
  const fieldOptions = reactive({})
  
  // 处理 rowButtons，支持字符串数组和对象数组两种格式
  const normalizedRowButtons = computed(() => {
    if (!o('rowButtons')) return ['view', 'edit', 'delete', 'submit', 'audit']
    if (!Array.isArray(o('rowButtons'))) return ['view', 'edit', 'delete', 'submit', 'audit']
    return o('rowButtons').map(btn => {
      if (typeof btn === 'string') {
        return { type: btn, label: getDefaultLabel(btn) }
      }
      return btn
    })
  })
  
  // 处理 toolbarButtons，支持字符串数组和对象数组两种格式
  const normalizedToolbarButtons = computed(() => {
    if (!o('toolbarButtons')) return ['add','edit','copy','batchDelete', 'batchSubmitReview', 'batchAudit', 'import', 'export', 'batchEdit']
    if (!Array.isArray(o('toolbarButtons'))) return ['add','edit','copy','batchDelete', 'batchSubmitReview', 'batchAudit', 'import', 'export', 'batchEdit']
    return o('toolbarButtons').map(btn => {
      if (typeof btn === 'string') {
        return { type: btn, label: getDefaultToolLabel(btn) }
      }
      return btn
    })
  })
  
  // 获取按钮默认标签
  const getDefaultLabel = (type) => {
    const labels = {
      'view': '查看',
      'edit': '编辑',
      'delete': '删除',
      'submit': '提审',
      'audit': '审核'
    }
    return labels[type] || type
  }
  
  const getDefaultToolLabel = (type) => {
    const labels = {
      'add': '新增',
      'edit': '修改',
      'batchDelete': '批量删除',
      'batchSubmitReview': '批量提审',
      'batchAudit': '批量审核',
      'import': '导入',
      'export': '导出',
      'batchEdit': '批量修改',
      'copy': '复制'
    }
    return labels[type] || type
  }
  
  // 获取按钮类型列表（用于兼容）
  const getButtonTypes = (normalizedButtons) => {
    if (!Array.isArray(normalizedButtons)) return []
    return normalizedButtons.map(btn => {
      if (typeof btn === 'object' && btn !== null) {
        return btn.type
      }
      return btn
    })
  }
  
  // 获取按钮类型对应的 Element Plus 类型
  const getButtonType = (type) => {
    const typeMap = {
      'view': 'primary',
      'edit': 'primary',
      'delete': 'danger',
      'submit': 'success',
      'audit': 'warning'
    }
    return typeMap[type] || 'primary'
  }
  
  // 获取按钮图标
  const getButtonIcon = (type) => {
    const iconMap = {
      'view': 'View',
      'edit': 'Edit',
      'delete': 'Delete',
      'submit': 'Promotion',
      'audit': 'Checked'
    }
    return iconMap[type] || 'View'
  }
  
  // 是否有增删改查对应实体的入口（opts 可能是 Ref/computed/字面量，统一 unref）
  const canOperate = computed(() => {
    if (opts.canOperate !== undefined) return !!unref(opts.canOperate)
    return !!(o('tableName') || o('formPath'))
  })

  // 模块操作权限（列表/详情/增删改等）
  // 默认无权：权限加载完成前不展示操作按钮，避免短暂闪出无权入口
  const modelPermission = reactive({
    loaded: false,
    canList: 0,
    canView: 0,
    canAdd: 0,
    canEdit: 0,
    canDelete: 0,
    canDownload: 0,
    canPreview: 0,
    canImport: 0,
    canExport: 0
  })
  const TOOLBAR_ACTION_PERM = {
    add: 'canAdd',
    copy: 'canAdd',
    edit: 'canEdit',
    batchEdit: 'canEdit',
    batchDelete: 'canDelete',
    import: 'canImport',
    export: 'canExport',
    batchSubmitReview: 'canEdit',
    batchAudit: 'canEdit',
    view: 'canView'
  }
  const hasModelAction = (action) => {
    if (!modelPermission.loaded) return false
    const field = TOOLBAR_ACTION_PERM[action]
    if (!field) return false
    return Number(modelPermission[field]) === 1
  }
  const hasToolbarPermission = (type) => hasModelAction(type)

  // 判断行按钮是否应该显示
  const shouldShowRowButton = (type, row) => {
    if (type === 'view') return hasModelAction('view')
    if (!canOperate.value) return false
    if (!hasModelAction(type)) return false
    if (type === 'edit' || type === 'delete') {
      if (hasAuditStatus.value && ['1', '2'].includes(row.audit_status)) {
        return false
      }
      return true
    }
    if (type === 'submit') {
      return hasAuditStatus.value && (row.audit_status == '0' || !row.audit_status)
    }
    if (type === 'audit') {
      return hasAuditStatus.value && row.audit_status == '1'
    }
    return true
  }
  
  // 处理行按钮操作
  const handleRowAction = (type, row) => {
    switch (type) {
      case 'view':
        handleView(row)
        break
      case 'edit':
        handleEdit(row)
        break
      case 'delete':
        handleDelete(row)
        break
      case 'submit':
        handleSubmit(row)
        break
      case 'audit':
        handleAudit(row)
        break
      default:
        // 自定义按钮可以通过事件监听
        emit('custom-action', { type, row })
    }
  }
  
  // #region unpack-feature:tree
  // 左树节点点击联动逻辑：分类树节点结构为 { id, label, children }，列表过滤必须传 id
  const handleTreeNodeClick = (nodeData) => {
    if (!nodeData) return
    const cfgValKey = o('treeProps') && o('treeProps').value
    let selectedVal
    if (cfgValKey && cfgValKey !== 'label' && nodeData[cfgValKey] !== undefined && nodeData[cfgValKey] !== null) {
      selectedVal = nodeData[cfgValKey]
    } else {
      selectedVal = nodeData.id !== undefined && nodeData.id !== null ? nodeData.id : nodeData.value
    }
    queryParams[o('treeRelationField')] = selectedVal
    handleQuery()
  }
  
  // 获取左树分类数据（默认走 /system/categoryTree/tree，仅 sys_dept / api_* 例外）
  const loadTreeData = async () => {
    if (!o('showTree')) return
    const treeSource = o('treeTableName') || o('tableName')
    if (!treeSource) return
    try {
      let url = ''
      let params = {}
      let method = 'get'
  
      if (treeSource === 'sys_dept') {
        url = '/system/user/deptTree'
      } else if (treeSource.startsWith('api_')) {
        url = `/api/lc/data-service/${treeSource}`
        method = 'post'
      } else {
        url = '/system/categoryTree/tree'
        params = { categoryType: `${treeSource}_${o('treeRelationField')}` }
      }
  
      const res = await request({
        url,
        method,
        params: method === 'get' ? params : undefined,
        data: method === 'post' ? params : undefined
      })
  
      if (res.code === 200) {
        let data = res.data || res.rows || []
        treeData.value = Array.isArray(data) ? data : [data]
      }
    } catch (e) {
      console.error('获取左侧分类树数据失败:', e)
    }
  }
  // #endregion unpack-feature:tree
  
  // 获取通用写/删接口的主物理表名
  const getActionTableName = () => {
    if (o('tableName')) return o('tableName')
    if (o('formPath')) {
      // 试图从 /dynamic/lc_cgd/form 解析出物理表名 lc_cgd
      const match = o('formPath').match(/\/dynamic\/([a-zA-Z0-9_]+)/)
      if (match && match[1]) return match[1]
      
      // 如果形式就是表名，直接返回
      if (!o('formPath').includes('/')) return o('formPath')
    }
    return ''
  }
  
  // 自动补全应用级路由前缀 (低代码多租户应用支持)
  const getRoutePath = (path) => {
    const appId = sessionStorage.getItem('App-Id')
    let resPath = appId ? `/app/${appId}${path}` : path
    if (router && router.currentRoute && router.currentRoute.value && router.currentRoute.value.query) {
      const ver = router.currentRoute.value.query._version
      if (ver && !resPath.includes('_version=')) {
        resPath += (resPath.includes('?') ? '&' : '?') + `_version=${ver}`
      }
    }
    return resPath
  }
  
  // 解析并格式化表单路径
  const resolveFormPath = (mode, row = {}) => {
    let path = o('formPath')
    
    // 1. 若 formPath 为空，优先使用自定义详情页路由；若都为空则使用默认的表单页
    if (!path) {
      if (customDetailRoutePath.value) {
        path = customDetailRoutePath.value
      } else if (o('tableName')) {
        path = `/dynamic/${o('tableName')}/form`
      }
    }
    
    if (!path) return ''
    
    // 2. 如果只是表名，自动包装为标准的低代码动态路由
    if (!path.includes('/')) {
      path = `/dynamic/${path}/form`
    }
  
    // 3. 处理参数占位符替换
    let targetPath = path
    if (targetPath.includes(':mode')) {
      targetPath = targetPath.replace(':mode', mode)
    }
    if (targetPath.includes(':id') && row.id) {
      targetPath = targetPath.replace(':id', row.id)
    }
  
    // 4. 若无问号，智能补全基础 Query
    if (!targetPath.includes('?')) {
      if (mode === 'add') {
        targetPath += `?mode=${mode}`
      } else if (row.id) {
        targetPath += `?id=${row.id}&mode=${mode}`
      }
    }
    
    return targetPath
  }
  
  // 内置流程统一打开表单
  const openForm = (mode, row = {}) => {
    emit(mode, row)
    
    const path = resolveFormPath(mode, row)
    if (!path) return
  
    if (o('formOpenType') === 'dialog') {
      const rendererPath = path.split('?')[0]
      formDialog.title = mode === 'add' ? '新增数据' : mode === 'edit' ? '修改数据' : mode === 'copy' ? '复制数据' : '数据详情'
      formDialog.path = rendererPath
      formDialog.mode = mode
      formDialog.id = row.id || null
      formDialog.extraData = o('extraFormData') || {}
      formDialog.open = true
    } else if (o('formOpenType') === 'router') {
      router.push(getRoutePath(path))
    } else if (o('formOpenType') === '_blank') {
      const resolved = router.resolve(getRoutePath(path))
      window.open(resolved.href, '_blank')
    }
  }
  
  // 弹窗提交成功后自动回调刷新
  const handleFormSuccess = async (recordId) => {
    const ed = formDialog.extraData || {}
    // 反向关联绑定：新增模式下，自动在中间表建立主表→子表关联
    if (formDialog.mode === 'add' && recordId && ed._relateMainTable && ed._relateMainId && ed._relateFieldName) {
      try {
        await request({
          url: '/lowCode/data/relations/bind',
          method: 'post',
          data: {
            mainTable: ed._relateMainTable,
            mainId: ed._relateMainId,
            fieldName: ed._relateFieldName,
            relateTable: o('tableName'),
            relateIds: [recordId]
          }
        })
      } catch (e) {
        console.error('绑定反向关联失败:', e)
      }
    }
    formDialog.open = false
  }
  
  // 判断是否是需要翻译的选项列
  const isOptionsField = (col) => {
    if (!col || !col.componentType) return false
    if (col.componentType.includes('date') || col.componentType.includes('time')) return false
    return ['select', 'options', 'cascader', 'radio'].includes(col.componentType)
  }
  
  // 选项标签反查与逗号拼接
  const getLabel = (options, value) => {
    if (!options || options.length === 0 || value === undefined || value === null || value === '') return value
    let valArr = value
    if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
      try { valArr = JSON.parse(value) } catch (e) { valArr = value }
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
  
  // 图片预览路径转换
  const getImgPreviewUrl = (val) => {
    if (!val) return ''
    const baseUrl = import.meta.env.VITE_APP_BASE_API || ''
    const firstFile = val.split(',')[0]
    return firstFile.startsWith('http') ? firstFile : window.location.origin + baseUrl + '/file/' + firstFile
  }
  
  
  // 选项列数据初始化获取（text 用 options，remote 用分类树）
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
            return { id: parts[0], label: parts[1] || parts[0] }
          })
          fieldOptions[col.columnName] = opts
          return
        }
      }
      fieldOptions[col.columnName] = []
      return
    }
  
    const categoryTable = getActionTableName() || 'dataService'
    try {
      const res = await request({
        url: '/system/categoryTree/tree',
        method: 'get',
        params: { categoryType: `${categoryTable}_${col.columnName}` }
      })
      if (res.code === 200 && res.data) {
        const rootChildren = res.data[0]?.children || res.data
        fieldOptions[col.columnName] = Array.isArray(rootChildren) ? rootChildren : [rootChildren]
      }
    } catch (e) {
      console.error(`列表加载字段 ${col.columnName} 下拉选项失败:`, e)
    }
  }
  
  // 加载模型列表列及查询列配置元数据
  const loadMetadata = async () => {
    loading.value = true
    try {
      // 1. 若外部有手动配置列及查询参数，直接使用外部配置
      if (o('customColumns')) {
        listColumns.value = o('customColumns')
      }
      if (o('customQueryColumns')) {
        queryColumns.value = o('customQueryColumns')
      }
  
      // 2. 数据服务接口模式（若无手动配置，则通过数据服务配置元数据自适应）
      if (o('serviceCode') && (!o('customColumns') || !o('customQueryColumns'))) {
        const res = await request({
          url: `/api/lc/data-service/${o('serviceCode')}/config`,
          method: 'get'
        })
        if (res.code === 200 && res.data) {
          const config = res.data
          
          // 解析请求参数绑定为查询项
          if (!o('customQueryColumns') && config.reqParamsJson) {
            try {
              const reqFields = JSON.parse(config.reqParamsJson)
              if (Array.isArray(reqFields)) {
                queryColumns.value = reqFields.map(item => ({
                  columnName: item.name,
                  columnComment: item.desc || item.name,
                  componentType: mapTypeToComponent(item.type),
                  options: item.options
                }))
              }
            } catch (e) {
              console.error("解析请求参数定义 JSON 失败:", e)
            }
          }
          
          // 解析响应参数绑定为表格列
          if (!o('customColumns') && config.resParamsJson) {
            try {
              const resFields = JSON.parse(config.resParamsJson)
              if (Array.isArray(resFields)) {
                listColumns.value = resFields.map(item => ({
                  columnName: item.name,
                  columnComment: item.desc || item.name,
                  componentType: mapTypeToComponent(item.type),
                  options: item.options
                }))
              }
            } catch (e) {
              console.error("解析响应参数定义 JSON 失败:", e)
            }
          }
        }
      } 
      // 3. 传统物理表模式元数据加载
      else if (o('tableName') && !o('serviceCode')) {
        const columnsData = await metadataStore.getBusinessColumns(o('tableName'))
        if (columnsData) {
          columns.value = [...columnsData].sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
          
          if (!o('customQueryColumns')) {
            queryColumns.value = columns.value.filter(col => col.isQuery === 1)
          }
          if (!o('customColumns')) {
            listColumns.value = columns.value.filter(col => col.isList === 1)
          }
        }
      }
  
      // 提取查询列模型对象初值并绑定
      queryColumns.value.forEach(col => {
        if (queryParams[col.columnName] === undefined) {
          queryParams[col.columnName] = ''
        }
      })
  
      // #region unpack-feature:tree
      // 如果启用了左树且指定了关联字段，把该字段预先注入查询模型中
      if (o('showTree') && o('treeRelationField') && queryParams[o('treeRelationField')] === undefined) {
        queryParams[o('treeRelationField')] = ''
      }
      // #endregion unpack-feature:tree
  
      // 异步加载所有有选项列的字典值
      for (const col of listColumns.value) {
        if (isOptionsField(col)) {
          await loadFieldOptions(col)
        }
      }
      for (const col of queryColumns.value) {
        if (isOptionsField(col) && !fieldOptions[col.columnName]) {
          await loadFieldOptions(col)
        }
      }
  
      // #region unpack-feature:advanced
      // 初始化高级搜索表单参数
      advancedSearchFields.value.forEach(col => {
        if (col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) {
          advancedParams[col.columnName + '_range'] = []
        } else {
          advancedParams[col.columnName] = ''
        }
      })
      if (hasAuditStatus.value) {
        advancedParams.audit_status = ''
      }
      // #endregion unpack-feature:advanced
    } catch (e) {
      console.error('获取列表配置元数据失败:', e)
    } finally {
      loading.value = false
    }
  }
  
  /** 空串/null/undefined 不参与合并，避免盖掉 defaultQueryParams（导航树/外层过滤） */
  const omitEmptyQueryValues = (params) => {
    const result = {}
    if (!params) return result
    Object.keys(params).forEach(key => {
      const val = params[key]
      if (val !== '' && val !== null && val !== undefined) {
        result[key] = val
      }
    })
    return result
  }
  
  // 请求数据列表数据
  // 请求参数直接内联，避免局部变量与 handleExport 同名后被 dedupe/优化误删
  const getList = async () => {
    loading.value = true
    try {
      // A. 数据服务接口模式
      if (o('serviceCode')) {
        const payload = {
          page: queryParams.pageNum,
          perPage: queryParams.pageSize,
          ...o('defaultQueryParams'),
          ...omitEmptyQueryValues(queryParams)
        }
        
        const res = await request({
          url: `/api/lc/data-service/${o('serviceCode')}`,
          method: 'post',
          data: payload
        })
  
        if (res.code === 200) {
          const rows = Array.isArray(res.data)
            ? res.data
            : (res.rows || (res.data && (res.data.rows || res.data.records || res.data.list)) || [])
          dataList.value = rows
          total.value = res.total || (res.data && res.data.total) || (Array.isArray(res.data) ? res.data.length : 0) || 0
  
          // 兜底机制：若未配置列且列表有数据，自动通过第一行返回数据的 key 推导生成列
          if (listColumns.value.length === 0 && rows.length > 0) {
            const firstRow = rows[0]
            listColumns.value = Object.keys(firstRow)
              .filter(key => !['id', 'createTime', 'updateTime', 'delFlag'].includes(key))
              .map(key => ({
                columnName: key,
                columnComment: o('labelsMap')[key] || key,
                componentType: 'text'
              }))
          }
        }
      } 
      // B. 传统物理表 CRUD 模式
      else if (o('tableName')) {
        const res = await request({
          url: `/lowCode/data/${o('tableName')}/list`,
          method: 'get',
          params: { ...o('defaultQueryParams'), ...omitEmptyQueryValues(queryParams) }
        })
        if (res.code === 200) {
          dataList.value = Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || [])
          total.value = res.total || (Array.isArray(res.data) ? res.data.length : 0) || (res.data && res.data.total) || 0
        }
      }
    } catch (e) {
      console.error('获取列表数据失败:', e)
    } finally {
      loading.value = false
    }
  }
  
  // 行勾选改变事件
  const handleSelectionChange = (selection) => {
    selectedRows.value = selection
    emit('selection-change', selection)
    publishListSelection(selection, {
      pageName: o('tableName') || o('title') || ''
    })
  }
  
  // 判断卡片是否被选中
  const isSelected = (row) => {
    return selectedRows.value.some(item => item.id === row.id)
  }
  
  // 卡片点击事件（切换选中状态）
  const handleCardClick = (row) => {
    const index = selectedRows.value.findIndex(item => item.id === row.id)
    if (index !== -1) {
      // 已选中，取消选中
      selectedRows.value.splice(index, 1)
    } else {
      // 未选中，添加选中
      selectedRows.value.push(row)
    }
    emit('selection-change', [...selectedRows.value])
    emit('row-click', row)
  }
  
  // 触发查询
  const handleQuery = () => {
    queryParams.pageNum = 1
    getList()
  }
  
  // 重置查询
  const resetQuery = () => {
    queryColumns.value.forEach(col => {
      delete queryParams[col.columnName]
    })
    // #region unpack-feature:tree
    if (o('showTree') && o('treeRelationField')) {
      delete queryParams[o('treeRelationField')]
      if (treeRef.value) {
        treeRef.value.setCurrentKey(null)
      }
    }
    // #endregion unpack-feature:tree
    // #region unpack-feature:advanced
    handleAdvancedReset()
    // #endregion unpack-feature:advanced
    queryParams.pageNum = 1
    getList()
  }
  
  // 工具栏/操作列行为抛出
  const handleAdd = () => {
    if (!hasModelAction('add')) {
      ElMessage.warning('没有新增权限')
      return
    }
    openForm('add')
  }
  const handleView = (row) => {
    if (!hasModelAction('view')) {
      ElMessage.warning('没有查看详情权限')
      return
    }
    openForm('view', row)
  }
  const handleEdit = (row) => {
    if (!hasModelAction('edit')) {
      ElMessage.warning('没有修改权限')
      return
    }
    openForm('edit', row)
  }
  const handleCopy = (row) => {
    if (!hasModelAction('copy')) {
      ElMessage.warning('没有新增权限')
      return
    }
    openForm('copy', row)
  }
  const handleToolbarCopy = () => {
    if (selectedRows.value.length === 1) {
      handleCopy(selectedRows.value[0])
    }
  }
  
  // 行数据单条删除逻辑
  const handleDelete = async (row) => {
    if (!hasModelAction('delete')) {
      ElMessage.warning('没有删除权限')
      return
    }
    const actionTable = getActionTableName()
    if (!row.id || !actionTable) return
    try {
      await ElMessageBox.confirm('确认删除该记录吗？此操作不可逆。', '系统提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
      const res = await request({
        url: `/lowCode/data/${actionTable}/${row.id}`,
        method: 'delete'
      })
      if (res.code === 200) {
        ElMessage.success('删除成功')
        getList()
      }
    } catch (e) {
      if (e !== 'cancel') console.error('删除单条数据失败:', e)
    }
  }
  
  // 批量数据删除逻辑
  const handleBatchDelete = async () => {
    if (!hasModelAction('batchDelete')) {
      ElMessage.warning('没有删除权限')
      return
    }
    const actionTable = getActionTableName()
    if (selectedRows.value.length === 0) {
      ElMessage.warning('请先勾选要删除的数据')
      return
    }
    if (!actionTable) {
      ElMessage.warning('未配置表名，无法批量删除')
      return
    }
    const ids = selectedRows.value.map(row => row.id).filter(Boolean)
    try {
      await ElMessageBox.confirm(`确认批量删除选中的 ${ids.length} 条数据吗？`, '系统提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
      const res = await request({
        url: `/lowCode/data/${actionTable}/batchDelete`,
        method: 'post',
        data: ids
      })
      if (res.code === 200) {
        ElMessage.success('批量删除成功')
        selectedRows.value = []
        getList()
      }
    } catch (e) {
      if (e !== 'cancel') console.error('批量删除异常:', e)
    }
  }
  
  // 导出文件操作
  const handleExport = () => {
    if (!hasModelAction('export')) {
      ElMessage.warning('没有导出权限')
      return
    }
    const actionTable = getActionTableName()
    if (!actionTable) {
      ElMessage.warning('未配置表名，无法导出')
      return
    }
    download(`/lowCode/data/${actionTable}/export`, { ...(o('defaultQueryParams') || {}), ...omitEmptyQueryValues(queryParams) }, `列表_${Date.now()}.xlsx`, { method: 'get' })
  }
  
  // 获取自定义详情页信息
  const loadCustomDetailPage = async () => {
    const tableName = getActionTableName()
    if (!tableName) return
    try {
      const res = await getCustomDetailPage({ tableName, terminalType: 'pc' })
      if (res.code === 200 && res.data) {
        customDetailRoutePath.value = res.data
      }
    } catch (e) {
      console.error('获取自定义详情页配置失败:', e)
    }
  }
  
  const applyColumnsAfterMeta = async () => {
      queryColumns.value.forEach(col => {
        if (queryParams[col.columnName] === undefined) {
          queryParams[col.columnName] = ''
        }
      })
      // #region unpack-feature:tree
      if (o('showTree') && o('treeRelationField') && queryParams[o('treeRelationField')] === undefined) {
        queryParams[o('treeRelationField')] = ''
      }
      // #endregion unpack-feature:tree
      for (const col of listColumns.value) {
        if (isOptionsField(col)) {
          await loadFieldOptions(col)
        }
      }
      for (const col of queryColumns.value) {
        if (isOptionsField(col) && !fieldOptions[col.columnName]) {
          await loadFieldOptions(col)
        }
      }
      // #region unpack-feature:advanced
      advancedSearchFields.value.forEach(col => {
        if (col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) {
          advancedParams[col.columnName + '_range'] = []
        } else {
          advancedParams[col.columnName] = ''
        }
      })
      if (hasAuditStatus.value) {
        advancedParams.audit_status = ''
      }
      // #endregion unpack-feature:advanced
    }
  
  onMounted(async () => {
    await loadModelPermission()
    const staticColumns = o('staticColumns')
    if (staticColumns && Array.isArray(staticColumns)) {
      loading.value = true
      try {
        listColumns.value = staticColumns.filter(c => c.isList === 1)
        queryColumns.value = staticColumns.filter(c => c.isQuery === 1)
        columns.value = [...staticColumns]
        await applyColumnsAfterMeta()
      } catch (e) {
        console.error('应用静态列配置失败:', e)
      } finally {
        loading.value = false
      }
    } else {
      await loadMetadata()
    }
    // #region unpack-feature:tree
    await loadTreeData()
    // #endregion unpack-feature:tree
    await getList()
    await loadCustomDetailPage()
  })
  
  // 监听外层传入默认过滤参数变化
  watch(() => o('defaultQueryParams'), () => {
    handleQuery()
  }, { deep: true })

  // 解包后共享单例：用 computed 追踪 opts getter（activeField.relate / columnName）
  const boundTableName = computed(() => o('tableName', '') || '')
  const boundInstanceKey = computed(() => {
    const k = o('key')
    return k == null || k === '' ? '' : String(k)
  })

  const reloadListForBind = async () => {
    const staticCols = o('staticColumns')
    if (staticCols && Array.isArray(staticCols)) {
      listColumns.value = staticCols.filter(c => c.isList === 1)
      queryColumns.value = staticCols.filter(c => c.isQuery === 1)
      columns.value = [...staticCols]
      await applyColumnsAfterMeta()
    } else {
      await loadMetadata()
    }
    await getList()
    await loadCustomDetailPage()
  }

  // 嵌套 relate 共享面板：tableName 随 activeTab 变化时重载（解包前靠 :key 重挂载）
  watch(boundTableName, async (table, prev) => {
    if (!table || table === prev) return
    await reloadListForBind()
  })

  // 对齐解包前 <lc-list :key="list_${columnName}">：字段切换时强制重载元数据+列表
  watch(boundInstanceKey, async (k, prev) => {
    if (!k || k === prev) return
    await reloadListForBind()
  })

  // customColumns 随 activeField.subColumns 变化（同表不同字段时 tableName 可能不变）
  watch(() => o('customColumns'), async (cols, prev) => {
    if (cols === prev) return
    if (!boundTableName.value) return
    await reloadListForBind()
  }, { deep: true })
  
  watch(() => o('showSearch'), (val) => {
    showSearch.value = val
  })
  
  watch(() => o('pageSize'), (val) => {
    queryParams.pageSize = val || 10
    handleQuery()
  })
  
  // #region unpack-feature:import
  // --- 导入功能实现 ---
  const importUploadUrl = computed(() => {
    const table = getActionTableName()
    const baseUrl = import.meta.env.VITE_APP_BASE_API || ''
    return baseUrl + `/lowCode/data/${table}/import`
  })
  
  const handleImport = () => {
    if (!hasModelAction('import')) {
      ElMessage.warning('没有导入权限')
      return
    }
    importFile.value = null
    uploadRef.value?.clearFiles?.()
    importDialogVisible.value = true
  }
  
  const downloadTemplate = () => {
    const table = getActionTableName()
    if (!table) {
      ElMessage.warning('未配置表名，无法下载导入模板')
      return
    }
    download(`/lowCode/data/${table}/importTemplate`, {}, `导入模板_${Date.now()}.xlsx`, { method: 'get' })
  }
  
  const handleImportFileChange = (file) => {
    importFile.value = file.raw
  }
  
  const handleImportSubmit = async () => {
    if (!importFile.value) {
      ElMessage.warning('请选择要导入的文件')
      return
    }
    importLoading.value = true
    try {
      const table = getActionTableName()
      if (!table) {
        ElMessage.warning('未配置表名，无法导入')
        return
      }
      const formData = new FormData()
      formData.append('file', importFile.value)
      const res = await request({
        url: `/lowCode/data/${table}/import`,
        method: 'post',
        data: formData,
        headers: { 'Content-Type': 'multipart/form-data' }
      })
      if (res.code === 200) {
        ElMessage.success(res.msg || '数据导入成功')
        importDialogVisible.value = false
        getList()
      } else {
        ElMessage.error(res.msg || '数据导入失败')
      }
    } catch (e) {
      // code=500 时 request 拦截器已展示服务端文案（含未匹配列提示），此处不再重复 toast
      console.error('导入数据出错:', e)
    } finally {
      importLoading.value = false
    }
  }
  // #endregion unpack-feature:import
  
  // --- 批量修改功能实现 ---
  const handleBatchSubmit = async () => {
    if (!batchForm.field) {
      ElMessage.warning('请选择要批量修改的字段')
      return
    }
    if (batchForm.value === undefined || batchForm.value === '') {
      ElMessage.warning('请输入新值')
      return
    }
  
    let targetIds = []
    if (batchForm.scope === 'selected') {
      targetIds = selectedRows.value.map(row => row.id).filter(Boolean)
      if (targetIds.length === 0) {
        ElMessage.warning('请先选择要修改的数据行')
        return
      }
    } else {
      targetIds = dataList.value.map(row => row.id).filter(Boolean)
      if (targetIds.length === 0) {
        ElMessage.warning('当前列表无数据')
        return
      }
    }
  
    batchSubmitting.value = true
    try {
      const table = getActionTableName()
      if (!table) {
        ElMessage.warning('未配置表名，无法批量修改')
        return
      }
      const payload = targetIds.map(id => ({
        id,
        [batchForm.field]: batchForm.value
      }))
      const res = await request({
        url: `/lowCode/data/${table}/batch`,
        method: 'put',
        data: payload
      })
      if (res.code === 200) {
        ElMessage.success('批量更新成功')
        showBatchDialog.value = false
        getList()
      } else {
        ElMessage.error(res.msg || '批量更新失败')
      }
    } catch (e) {
      console.error('批量修改发生异常:', e)
    } finally {
      batchSubmitting.value = false
    }
  }
  
  // --- 审核/工作流审批功能实现 ---
  const getModelId = async () => {
    const table = getActionTableName()
    if (!table) return null
    try {
      const res = await request({
        url: `/lowCode/model/table/info/${table}`,
        method: 'get'
      })
      if (res.code === 200 && res.data) {
        return res.data.id
      }
    } catch (e) {
      console.error('获取模型信息失败:', e)
    }
    return null
  }

  const loadModelPermission = async () => {
    try {
      const modelId = await getModelId()
      if (!modelId) {
        modelPermission.loaded = true
        return
      }
      const res = await request({
        url: `/lowCode/modelRole/currentUserInfo/${modelId}`,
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
  
  const showBatchFlowResult = (res, actionLabel) => {
    if (res.code !== 200) {
      ElMessage.error(res.msg || `${actionLabel}失败`)
      return
    }
    const result = res.data || {}
    const successCount = result.successCount || 0
    const failCount = result.failCount || 0
    if (failCount > 0) {
      ElMessage.warning(`${actionLabel}完成：成功 ${successCount} 条，失败 ${failCount} 条`)
    } else {
      ElMessage.success(`${actionLabel}成功，共 ${successCount} 条`)
    }
    getList()
  }
  
  const handleSubmit = async (row) => {
    try {
      await ElMessageBox.confirm('确认提交审核吗？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' })
      const modelId = await getModelId()
      if (!modelId) {
        ElMessage.error('无法获取该低代码模块的模型ID，无法提审')
        return
      }
      const res = await request({
        url: '/api/lc/flow/submit',
        method: 'post',
        data: { modelId, recordId: row.id }
      })
      if (res.code === 200) {
        ElMessage.success('提交审核成功')
        getList()
      } else {
        ElMessage.error(res.msg || '提交审核失败')
      }
    } catch (e) {
      if (e !== 'cancel') console.error(e)
    }
  }
  
  const handleAudit = (row) => {
    openForm('audit', row)
  }
  
  const handleBatchSubmitReview = async () => {
    const rows = selectedRows.value.filter(row => row.audit_status == '0' || !row.audit_status)
    if (rows.length === 0) {
      ElMessage.warning('请勾选处于“待提交”状态的数据')
      return
    }
    try {
      await ElMessageBox.confirm(`确认批量提交这 ${rows.length} 条数据进行审核吗？`, '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' })
      const modelId = await getModelId()
      if (!modelId) {
        ElMessage.error('获取模型ID失败')
        return
      }
      const res = await request({
        url: '/api/lc/flow/batchSubmit',
        method: 'post',
        data: { modelId, recordIds: rows.map(r => r.id) }
      })
      showBatchFlowResult(res, '批量提审')
    } catch (e) {
      if (e !== 'cancel') console.error(e)
    }
  }
  
  const handleBatchAudit = async () => {
    const rows = selectedRows.value.filter(row => row.audit_status == '1')
    if (rows.length === 0) {
      ElMessage.warning('请勾选处于“审核中”状态的数据')
      return
    }
    try {
      const modelId = await getModelId()
      if (!modelId) {
        ElMessage.error('获取模型ID失败')
        return
      }
      const todoRes = await request({
        url: '/flow/execute/toDoPage',
        method: 'get',
        params: { pageNum: 1, pageSize: 999 }
      })
      const todoList = todoRes.rows || []
      const businessIdSet = new Set(rows.map(row => `${modelId}:${row.id}`))
      const taskMap = new Map()
      todoList.forEach(task => {
        if (task.businessId && businessIdSet.has(task.businessId)) {
          taskMap.set(task.businessId, task.id)
        }
      })
      const paramsList = []
      const missingIds = []
      rows.forEach(row => {
        const businessId = `${modelId}:${row.id}`
        const taskId = taskMap.get(businessId)
        if (taskId) {
          paramsList.push({
            modelId,
            recordId: row.id,
            taskId,
            message: '同意',
            data: {}
          })
        } else {
          missingIds.push(row.id)
        }
      })
      if (paramsList.length === 0) {
        ElMessage.warning('未找到对应的待审批任务，请确认您是否拥有该节点的审批权限')
        return
      }
      const confirmMsg = missingIds.length > 0
        ? `共勾选 ${rows.length} 条，可办理 ${paramsList.length} 条（有 ${missingIds.length} 条无待办任务将被跳过），确认批量审核通过吗？`
        : `确认批量审核通过这 ${paramsList.length} 条数据吗？`
      
      await ElMessageBox.confirm(confirmMsg, '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' })
      const res = await request({
        url: '/api/lc/flow/batchApprove',
        method: 'post',
        data: paramsList
      })
      showBatchFlowResult(res, '批量审核')
    } catch (e) {
      if (e !== 'cancel') {
        console.error(e)
        ElMessage.error('获取待办任务失败或批量审核失败')
      }
    }
  }
  
  // #region unpack-feature:advanced
  // --- 高级搜索功能实现 ---
  const handleAdvancedQuery = () => {
    advancedSearchFields.value.forEach(col => {
      const rangeVal = advancedParams[col.columnName + '_range']
      if ((col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) && Array.isArray(rangeVal) && rangeVal.length === 2) {
        queryParams[col.columnName] = `${rangeVal[0]},${rangeVal[1]}`
      } else if (advancedParams[col.columnName] !== undefined && advancedParams[col.columnName] !== '') {
        queryParams[col.columnName] = advancedParams[col.columnName]
      } else {
        queryParams[col.columnName] = ''
      }
    })
    
    if (hasAuditStatus.value) {
      if (advancedParams.audit_status !== undefined && advancedParams.audit_status !== '') {
        queryParams.audit_status = advancedParams.audit_status
      } else {
        queryParams.audit_status = ''
      }
    }
    
    showAdvancedQuery.value = false
    queryParams.pageNum = 1
    getList()
  }
  
  const handleAdvancedReset = () => {
    advancedSearchFields.value.forEach(col => {
      if (col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) {
        advancedParams[col.columnName + '_range'] = []
      } else {
        advancedParams[col.columnName] = ''
      }
      delete queryParams[col.columnName]
    })
    if (hasAuditStatus.value) {
      advancedParams.audit_status = ''
      delete queryParams.audit_status
    }
  }
  // #endregion unpack-feature:advanced
  // 模板配置项：解包后绑 lc_lclist_N.xxx，与薄壳裸 props 对齐
  // #region unpack-feature:tree
  const showTree = computed(() => !!o('showTree', false))
  const treeTitle = computed(() => o('treeTitle', '组织与分类架构') || '组织与分类架构')
  const treeProps = computed(() => o('treeProps', { label: 'label', children: 'children', value: 'id' }) || { label: 'label', children: 'children', value: 'id' })
  // #endregion unpack-feature:tree
  const layoutMode = computed(() => o('layoutMode', 'standard') || 'standard')
  const treeRelationField = computed(() => o('treeRelationField', 'categoryId') || 'categoryId')
  const formOpenType = computed(() => o('formOpenType', 'dialog') || 'dialog')
  const viewType = computed(() => o('viewType', 'card') || 'card')
  const showOperations = computed(() => !!o('showOperations', false))
  const showToolbar = computed(() => o('showToolbar', true) !== false)
  const showPagination = computed(() => o('showPagination', true) !== false)
  // #region unpack-feature:advanced
  const showAdvanced = computed(() => o('showAdvanced', true) !== false)
  // #endregion unpack-feature:advanced
  const extraFormData = computed(() => o('extraFormData', {}) || {})
  const hasCardActions = computed(() => {
    if (opts.hasOperationSlot) return true
    if (o('showOperations')) return true
    const buttons = o('rowButtons')
    if (!buttons || !Array.isArray(buttons)) return true
    return buttons.length > 0
  })

  return reactive({
    loading,
    showSearch,
    columns,
    dataList,
    total,
    selectedRows,
    // #region unpack-feature:tree
    isTreeCollapsed,
    treeData,
    treeRef,
    // #endregion unpack-feature:tree
    queryParams,
    formDialog,
    // #region unpack-feature:import
    importDialogVisible,
    importLoading,
    uploadRef,
    importFile,
    // #endregion unpack-feature:import
    showBatchDialog,
    batchSubmitting,
    batchForm,
    // #region unpack-feature:advanced
    showAdvancedQuery,
    advancedParams,
    advancedSearchFields,
    // #endregion unpack-feature:advanced
    hasAuditStatus,
    batchFields,
    getBatchFieldCol,
    queryColumns,
    listColumns,
    fieldOptions,
    normalizedRowButtons,
    normalizedToolbarButtons,
    getDefaultLabel,
    getDefaultToolLabel,
    getButtonTypes,
    getButtonType,
    getButtonIcon,
    shouldShowRowButton,
    hasToolbarPermission,
    hasModelAction,
    modelPermission,
    handleRowAction,
    canOperate,
    // #region unpack-feature:tree
    showTree,
    treeTitle,
    treeProps,
    handleTreeNodeClick,
    loadTreeData,
    // #endregion unpack-feature:tree
    layoutMode,
    treeRelationField,
    formOpenType,
    viewType,
    showOperations,
    showToolbar,
    showPagination,
    // #region unpack-feature:advanced
    showAdvanced,
    handleAdvancedQuery,
    handleAdvancedReset,
    // #endregion unpack-feature:advanced
    extraFormData,
    hasCardActions,
    getActionTableName,
    getRoutePath,
    resolveFormPath,
    openForm,
    handleFormSuccess,
    isOptionsField,
    getLabel,
    getImgPreviewUrl,
    loadFieldOptions,
    loadMetadata,
    getList,
    handleSelectionChange,
    isSelected,
    handleCardClick,
    handleQuery,
    resetQuery,
    handleAdd,
    handleView,
    handleEdit,
    handleCopy,
    handleToolbarCopy,
    handleDelete,
    handleBatchDelete,
    handleExport,
    loadCustomDetailPage,
    // #region unpack-feature:import
    importUploadUrl,
    handleImport,
    downloadTemplate,
    handleImportFileChange,
    handleImportSubmit,
    // #endregion unpack-feature:import
    handleBatchSubmit,
    getModelId,
    handleSubmit,
    handleAudit,
    handleBatchSubmitReview,
    handleBatchAudit,
    customDetailRoutePath,
    reloadFromBind: reloadListForBind
  })
}
