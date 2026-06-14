<template>
  <div class="lc-list-container">
    <div class="lc-list-layout">
      <!-- 0. 左侧分类/部门组织树 -->
      <div 
        v-if="showTree" 
        class="lc-tree-aside" 
        :class="{ 'is-collapsed': isTreeCollapsed }"
      >
        <div class="tree-aside-header">
          <span class="tree-aside-title">{{ treeTitle }}</span>
          <el-input
            v-model="treeFilterText"
            placeholder="输入搜索..."
            clearable
            prefix-icon="Search"
            size="small"
            class="tree-search-input"
          />
        </div>
        <div class="tree-aside-body">
          <el-scrollbar>
            <el-tree
              ref="treeRef"
              :data="treeData"
              :props="treeProps"
              node-key="id"
              :expand-on-click-node="false"
              highlight-current
              default-expand-all
              :filter-node-method="filterTreeNode"
              @node-click="handleTreeNodeClick"
              class="lc-tree-component"
            />
          </el-scrollbar>
        </div>
        
        <!-- 左树收缩展开拉手 -->
        <div class="tree-toggle-handle" @click="isTreeCollapsed = !isTreeCollapsed">
          <el-icon><component :is="isTreeCollapsed ? 'ArrowRight' : 'ArrowLeft'" /></el-icon>
        </div>
      </div>

      <!-- 右侧核心列表及表单展示 -->
      <div class="lc-list-main">
        <!-- 1. 顶部查询过滤面板 -->
        <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-if="showSearch && queryColumns.length > 0" class="query-form">
          <el-form-item
            v-for="col in queryColumns"
            :key="col.columnName"
            :label="col.columnComment"
            :prop="col.columnName"
          >
            <!-- 下拉或备选项条件搜索 -->
            <el-select
              v-if="isOptionsField(col)"
              v-model="queryParams[col.columnName]"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            >
              <el-option
                v-for="opt in fieldOptions[col.columnName] || []"
                :key="opt.id !== undefined ? opt.id : opt.value"
                :label="opt.name || opt.label"
                :value="opt.id !== undefined ? opt.id : opt.value"
              />
            </el-select>
            <!-- 日期条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'date'"
              v-model="queryParams[col.columnName]"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 200px"
            />
            <!-- 日期时间条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'datetime'"
              v-model="queryParams[col.columnName]"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="选择日期时间"
              style="width: 200px"
            />
            <!-- 默认普通文本搜索 -->
            <el-input
              v-else
              v-model="queryParams[col.columnName]"
              :placeholder="'请输入' + col.columnComment"
              clearable
              style="width: 200px"
              @keyup.enter="handleQuery"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
          </el-form-item>
        </el-form>

        <!-- 2. 工具栏 -->
        <div class="table-toolbar" style="margin-bottom: 15px; display: flex; justify-content: space-between; align-items: center;">
          <div class="toolbar-left-actions">
            <slot name="toolbar" :selectedRows="selectedRows">
              <el-button type="primary" icon="Plus" @click="handleAdd" v-if="canOperate">新增</el-button>
              <el-button type="danger" icon="Delete" :disabled="selectedRows.length === 0" @click="handleBatchDelete" v-if="canOperate">批量删除</el-button>
              <el-button type="warning" icon="Download" @click="handleExport" v-if="canOperate">导出</el-button>
            </slot>
          </div>
          <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
        </div>

        <!-- 3. 核心数据呈现区 -->
        <div class="data-view-wrapper" v-loading="loading">
          <!-- A. 表格布局模式 -->
          <el-table
            v-if="viewType === 'table'"
            :data="dataList"
            @selection-change="handleSelectionChange"
            style="width: 100%"
            border
          >
            <el-table-column type="selection" width="55" align="center" />
            
            <!-- 动态生成字段列 -->
            <el-table-column
              v-for="col in listColumns"
              :key="col.columnName"
              :label="col.columnComment"
              :prop="col.columnName"
              align="center"
              :show-overflow-tooltip="true"
            >
              <template #default="scope">
                <slot :name="col.columnName" :row="scope.row">
                  <!-- 图片类型自动预览渲染 -->
                  <span v-if="col.componentType === 'upload-image' || col.componentType === 'image'">
                    <el-image
                      v-if="scope.row[col.columnName]"
                      style="width: 40px; height: 40px; border-radius: 4px;"
                      :src="getImgPreviewUrl(scope.row[col.columnName])"
                      :preview-src-list="[getImgPreviewUrl(scope.row[col.columnName])]"
                      preview-teleported
                    />
                    <span v-else>-</span>
                  </span>
                  <!-- 下拉/单选选项类翻译渲染 -->
                  <span v-else-if="isOptionsField(col)">
                    {{ getLabel(fieldOptions[col.columnName], scope.row[col.columnName]) }}
                  </span>
                  <!-- 普通文本展示 -->
                  <span v-else>{{ scope.row[col.columnName] !== undefined && scope.row[col.columnName] !== null ? scope.row[col.columnName] : '-' }}</span>
                </slot>
              </template>
            </el-table-column>

            <!-- 表格行操作列 -->
            <el-table-column
              v-if="showOperations"
              label="操作"
              align="center"
              class-name="small-padding fixed-width"
              width="240"
              fixed="right"
            >
              <template #default="scope">
                <slot name="operation" :row="scope.row">
                  <el-button link type="primary" icon="View" @click="handleView(scope.row)">详情</el-button>
                  <el-button link type="primary" icon="Edit" @click="handleEdit(scope.row)" v-if="canOperate">修改</el-button>
                  <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-if="canOperate">删除</el-button>
                </slot>
              </template>
            </el-table-column>
          </el-table>

          <!-- B. 卡片网格布局模式 -->
          <el-row v-else :gutter="20" class="card-view-list">
            <el-col
              v-for="row in dataList"
              :key="row.id"
              :xs="24"
              :sm="12"
              :md="8"
              :lg="6"
              style="margin-bottom: 20px;"
            >
              <!-- 卡片自定义展示插槽 -->
              <slot name="card" :row="row">
                <el-card shadow="hover" class="lc-card-item">
                  <div class="card-header-title" style="font-weight: bold; font-size: 15px; margin-bottom: 12px; border-bottom: 1px solid var(--el-border-color-light); padding-bottom: 8px;">
                    {{ row.title || row.name || ('记录 ID: ' + row.id) }}
                  </div>
                  <div class="card-fields" style="font-size: 13px; color: var(--el-text-color-regular); line-height: 1.8;">
                    <div v-for="col in listColumns.slice(0, 4)" :key="col.columnName" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">{{ col.columnComment }}: </span>
                      <span>
                        <span v-if="isOptionsField(col)">{{ getLabel(fieldOptions[col.columnName], row[col.columnName]) }}</span>
                        <span v-else>{{ row[col.columnName] !== null ? row[col.columnName] : '-' }}</span>
                      </span>
                    </div>
                  </div>
                  <!-- 卡片的操作区 -->
                  <div v-if="showOperations" class="card-actions" style="margin-top: 15px; padding-top: 10px; border-top: 1px dashed var(--el-border-color-light); display: flex; justify-content: flex-end; gap: 8px;">
                    <el-button link type="primary" @click="handleView(row)">详情</el-button>
                    <el-button link type="primary" @click="handleEdit(row)" v-if="canOperate">修改</el-button>
                    <el-button link type="danger" @click="handleDelete(row)" v-if="canOperate">删除</el-button>
                  </div>
                </el-card>
              </slot>
            </el-col>
            <el-col v-if="dataList.length === 0" :span="24">
              <el-empty description="暂无符合筛选条件的数据" />
            </el-col>
          </el-row>
        </div>

        <!-- 4. 底部分页 -->
        <pagination
          v-show="total > 0"
          :total="total"
          v-model:page="queryParams.pageNum"
          v-model:limit="queryParams.pageSize"
          @pagination="getList"
        />
      </div>
    </div>

    <!-- 5. 内置表单弹窗 -->
    <el-dialog
      v-if="formOpenType === 'dialog'"
      v-model="formDialog.open"
      :title="formDialog.title"
      width="800px"
      append-to-body
      destroy-on-close
    >
      <dynamic-renderer
        v-if="formDialog.open"
        :path="formDialog.path"
        :mode="formDialog.mode"
        :id="formDialog.id"
        @success="handleFormSuccess"
      />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request, { download } from '@/utils/request'
import { listModelColumnWithParam } from '@/api/lowCode/model'
import DynamicRenderer from './DynamicRenderer.vue'

const props = defineProps({
  // 主表物理表名 (传统物理表模式必填)
  tableName: {
    type: String,
    default: ''
  },
  // 数据服务接口编码 (自定义 SQL 数据接口模式必填)
  serviceCode: {
    type: String,
    default: ''
  },
  // 打开表单的链接地址或表名 (如 /dynamic/lc_cgd/form 或 lc_cgd)
  formPath: {
    type: String,
    default: ''
  },
  // 表单打开方式：dialog (弹窗渲染)、router (内部路由跳转)、_blank (新窗口打开)
  formOpenType: {
    type: String,
    default: 'dialog'
  },
  // 是否在左侧显示树形过滤面板
  showTree: {
    type: Boolean,
    default: false
  },
  // 左树对应的表名、类别前缀或数据服务编码。例如 'sys_dept' 或 'lc_cgd_category'
  treeTableName: {
    type: String,
    default: ''
  },
  // 树节点选中联动过滤右侧列表的参数字段名。例如 'deptId' 或 'categoryId'
  treeRelationField: {
    type: String,
    default: 'categoryId'
  },
  // 树形字段映射配置关系
  treeProps: {
    type: Object,
    default: () => ({ label: 'label', children: 'children' })
  },
  // 树面板顶端展示的中文标题
  treeTitle: {
    type: String,
    default: '组织与分类架构'
  },
  // 外部直接配置的展示列元数据 (具有最高优先级)
  customColumns: {
    type: Array,
    default: () => null
  },
  // 外部直接配置的查询区过滤列
  customQueryColumns: {
    type: Array,
    default: () => null
  },
  // 自适应模式下，字段别名到中文列名的映射
  labelsMap: {
    type: Object,
    default: () => ({})
  },
  // 展示风格形式：table (标准表格布局)、card (卡片列表网格布局)
  viewType: {
    type: String,
    default: 'table'
  },
  // 是否显示每一行/卡片默认的操作项
  showOperations: {
    type: Boolean,
    default: true
  },
  // 额外默认附带的后台查询过滤条件参数对象
  defaultQueryParams: {
    type: Object,
    default: () => ({})
  }
})

const emit = defineEmits(['add', 'edit', 'copy', 'view', 'selection-change'])

const router = useRouter()
const loading = ref(false)
const showSearch = ref(true)
const columns = ref([])
const dataList = ref([])
const total = ref(0)
const selectedRows = ref([])

// 左侧分类树相关状态
const isTreeCollapsed = ref(false)
const treeFilterText = ref('')
const treeData = ref([])
const treeRef = ref(null)

// 搜索表单条件模型
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10
})

// 内置表单弹窗的状态管理
const formDialog = reactive({
  open: false,
  title: '表单详情',
  path: '',
  mode: 'view',
  id: null
})

// 筛选出可用于过滤条件 (isQuery === 1) 的字段
const queryColumns = ref([])
// 筛选出可在列表 (isList === 1) 中呈现的字段
const listColumns = ref([])
// 各字段对应的备选项字典映射
const fieldOptions = reactive({})

// 是否有增删改查对应实体的入口
const canOperate = computed(() => {
  return !!(props.tableName || props.formPath)
})

// 左侧分类树节点过滤方法
const filterTreeNode = (value, data) => {
  if (!value) return true
  const labelKey = props.treeProps.label || 'label'
  return data[labelKey] && data[labelKey].indexOf(value) !== -1
}

// 监听树过滤文字输入联动
watch(treeFilterText, (val) => {
  treeRef.value?.filter(val)
})

// 左树节点点击联动逻辑
const handleTreeNodeClick = (nodeData) => {
  const valKey = props.treeProps.value || 'id'
  const selectedVal = nodeData[valKey] !== undefined ? nodeData[valKey] : nodeData.value
  
  queryParams[props.treeRelationField] = selectedVal
  handleQuery()
}

// 获取左树分类数据
const loadTreeData = async () => {
  if (!props.showTree || !props.treeTableName) return
  try {
    let url = ''
    let params = {}
    let method = 'get'

    if (props.treeTableName === 'sys_dept') {
      url = '/system/user/deptTree'
    } else if (props.treeTableName.startsWith('api_')) {
      url = `/api/lc/data-service/${props.treeTableName}`
      method = 'post'
    } else {
      url = '/system/categoryTree/tree'
      params = { categoryType: props.treeTableName }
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

// 获取通用写/删接口的主物理表名
const getActionTableName = () => {
  if (props.tableName) return props.tableName
  if (props.formPath) {
    // 试图从 /dynamic/lc_cgd/form 解析出物理表名 lc_cgd
    const match = props.formPath.match(/\/dynamic\/([a-zA-Z0-9_]+)/)
    if (match && match[1]) return match[1]
    
    // 如果形式就是表名，直接返回
    if (!props.formPath.includes('/')) return props.formPath
  }
  return ''
}

// 自动补全应用级路由前缀 (低代码多租户应用支持)
const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id')
  return appId ? `/app/${appId}${path}` : path
}

// 解析并格式化表单路径
const resolveFormPath = (mode, row = {}) => {
  let path = props.formPath
  
  // 1. 若无 formPath 但配有 tableName，自动推导标准表单路径
  if (!path && props.tableName) {
    path = `/dynamic/${props.tableName}/form`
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

  if (props.formOpenType === 'dialog') {
    const rendererPath = path.split('?')[0]
    formDialog.title = mode === 'add' ? '新增数据' : mode === 'edit' ? '修改数据' : '数据详情'
    formDialog.path = rendererPath
    formDialog.mode = mode
    formDialog.id = row.id || null
    formDialog.open = true
  } else if (props.formOpenType === 'router') {
    router.push(getRoutePath(path))
  } else if (props.formOpenType === '_blank') {
    const resolved = router.resolve(getRoutePath(path))
    window.open(resolved.href, '_blank')
  }
}

// 弹窗提交成功后自动回调刷新
const handleFormSuccess = () => {
  formDialog.open = false
  getList()
}

// 判断是否是需要翻译的选项列
const isOptionsField = (col) => {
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

// 选项列数据初始化获取
const loadFieldOptions = async (col) => {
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
    if (props.customColumns) {
      listColumns.value = props.customColumns
    }
    if (props.customQueryColumns) {
      queryColumns.value = props.customQueryColumns
    }

    // 2. 数据服务接口模式（若无手动配置，则通过数据服务配置元数据自适应）
    if (props.serviceCode && (!props.customColumns || !props.customQueryColumns)) {
      const res = await request({
        url: `/api/lc/data-service/${props.serviceCode}/config`,
        method: 'get'
      })
      if (res.code === 200 && res.data) {
        const config = res.data
        
        // 解析请求参数绑定为查询项
        if (!props.customQueryColumns && config.reqParamsJson) {
          try {
            const reqFields = JSON.parse(config.reqParamsJson)
            if (Array.isArray(reqFields)) {
              queryColumns.value = reqFields.map(item => ({
                columnName: item.columnName,
                columnComment: item.columnComment || item.columnName,
                componentType: item.componentType || 'input',
                options: item.options
              }))
            }
          } catch (e) {
            console.error("解析请求参数定义 JSON 失败:", e)
          }
        }
        
        // 解析响应参数绑定为表格列
        if (!props.customColumns && config.resParamsJson) {
          try {
            const resFields = JSON.parse(config.resParamsJson)
            if (Array.isArray(resFields)) {
              listColumns.value = resFields.map(item => ({
                columnName: item.columnName,
                columnComment: item.columnComment || item.columnName,
                componentType: item.componentType || 'text',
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
    else if (props.tableName && !props.serviceCode) {
      const res = await listModelColumnWithParam({ tableName: props.tableName })
      if (res.code === 200 && res.data) {
        const list = Array.isArray(res.data) ? res.data : (res.data.records || [])
        columns.value = list.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
        
        if (!props.customQueryColumns) {
          queryColumns.value = columns.value.filter(col => col.isQuery === 1)
        }
        if (!props.customColumns) {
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

    // 如果启用了左树且指定了关联字段，把该字段预先注入查询模型中
    if (props.showTree && props.treeRelationField && queryParams[props.treeRelationField] === undefined) {
      queryParams[props.treeRelationField] = ''
    }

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
  } catch (e) {
    console.error('获取列表配置元数据失败:', e)
  } finally {
    loading.value = false
  }
}

// 请求数据列表数据
const getList = async () => {
  loading.value = true
  try {
    const searchParams = { ...queryParams, ...props.defaultQueryParams }

    // A. 数据服务接口模式
    if (props.serviceCode) {
      const payload = {
        page: queryParams.pageNum,
        perPage: queryParams.pageSize,
        ...searchParams
      }
      
      const res = await request({
        url: `/api/lc/data-service/${props.serviceCode}`,
        method: 'post',
        data: payload
      })

      if (res.code === 200) {
        const rows = Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || [])
        dataList.value = rows
        total.value = res.total || (res.data && res.data.total) || (Array.isArray(res.data) ? res.data.length : 0) || 0

        // 兜底机制：若未配置列且列表有数据，自动通过第一行返回数据的 key 推导生成列
        if (listColumns.value.length === 0 && rows.length > 0) {
          const firstRow = rows[0]
          listColumns.value = Object.keys(firstRow)
            .filter(key => !['id', 'createTime', 'updateTime', 'delFlag'].includes(key))
            .map(key => ({
              columnName: key,
              columnComment: props.labelsMap[key] || key,
              componentType: 'text'
            }))
        }
      }
    } 
    // B. 传统物理表 CRUD 模式
    else if (props.tableName) {
      const res = await request({
        url: `/lowCode/data/${props.tableName}/list`,
        method: 'get',
        params: searchParams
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
}

// 触发查询
const handleQuery = () => {
  queryParams.pageNum = 1
  getList()
}

// 重置查询
const resetQuery = () => {
  queryColumns.value.forEach(col => {
    queryParams[col.columnName] = ''
  })
  if (props.showTree && props.treeRelationField) {
    queryParams[props.treeRelationField] = ''
    if (treeRef.value) {
      treeRef.value.setCurrentKey(null)
    }
  }
  queryParams.pageNum = 1
  getList()
}

// 工具栏/操作列行为抛出
const handleAdd = () => openForm('add')
const handleView = (row) => openForm('view', row)
const handleEdit = (row) => openForm('edit', row)

// 行数据单条删除逻辑
const handleDelete = async (row) => {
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
  const actionTable = getActionTableName()
  if (selectedRows.value.length === 0 || !actionTable) return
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
  const actionTable = getActionTableName()
  if (!actionTable) return
  const searchParams = { ...queryParams, ...props.defaultQueryParams }
  download(`/lowCode/data/${actionTable}/export`, searchParams, `${actionTable}_列表_${Date.now()}.xlsx`)
}

onMounted(async () => {
  await loadMetadata()
  await loadTreeData()
  await getList()
})

// 监听外层传入默认过滤参数变化
watch(() => props.defaultQueryParams, () => {
  handleQuery()
}, { deep: true })
</script>

<style scoped>
.lc-list-container {
  width: 100%;
  padding: 10px;
  box-sizing: border-box;
}

.lc-list-layout {
  display: flex;
  width: 100%;
  gap: 20px;
  position: relative;
}

.lc-tree-aside {
  width: 240px;
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-light);
  border-radius: 12px;
  padding: 16px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  height: calc(100vh - 120px);
  position: relative;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  flex-shrink: 0;
}

.lc-tree-aside.is-collapsed {
  width: 0;
  padding: 0;
  border: none;
  overflow: hidden;
}

.tree-aside-header {
  margin-bottom: 12px;
}

.tree-aside-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  display: block;
  margin-bottom: 8px;
}

.tree-search-input {
  width: 100%;
}

.tree-aside-body {
  flex: 1;
  overflow: hidden;
  margin-top: 10px;
}

.lc-tree-component {
  background: transparent;
}

.tree-toggle-handle {
  position: absolute;
  top: 50%;
  right: -12px;
  transform: translateY(-50%);
  width: 24px;
  height: 48px;
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-light);
  border-left: none;
  border-radius: 0 8px 8px 0;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  z-index: 10;
  box-shadow: 2px 0 8px rgba(0, 0, 0, 0.05);
  color: var(--el-text-color-secondary);
  transition: all 0.2s;
}

.tree-toggle-handle:hover {
  color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
}

.lc-list-main {
  flex: 1;
  overflow: hidden;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}

.query-form {
  background: var(--el-fill-color-blank);
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  padding: 18px 18px 0;
  margin-bottom: 15px;
}

.lc-card-item {
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}
</style>
