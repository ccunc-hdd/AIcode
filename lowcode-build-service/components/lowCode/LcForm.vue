<template>
  <div class="lc-form-wrapper" :class="`layout-${layoutMode}`" v-loading="loading">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
      <el-row :gutter="20">
        <el-col
          v-for="col in activeColumns"
          :key="col.columnName"
          :span="isFullRow(col) ? 24 : 12"
        >
          <el-form-item :label="col.columnComment" :prop="col.columnName">
            <!-- 1. 只读详情状态展示 -->
            <template v-if="isReadOnly">
              <!-- 富文本只读 -->
              <div v-if="col.componentType === 'editor'" v-html="form[col.columnName]" class="editor-content-view"></div>
              <!-- 代码编辑器只读 -->
              <MonacoEditor v-else-if="col.componentType === 'code-editor'" v-model="form[col.columnName]" language="javascript" height="150px" :read-only="true" />
              <!-- 图片上传只读 -->
              <image-upload v-else-if="col.componentType === 'upload-image' || col.componentType === 'image' || col.componentType === 'image-upload'" v-model="form[col.columnName]" :disabled="true" />
              <!-- 音频上传只读 -->
              <audio-upload v-else-if="col.componentType === 'audio'" v-model="form[col.columnName]" :disabled="true" />
              <!-- 视频上传只读 -->
              <video-upload v-else-if="col.componentType === 'video'" v-model="form[col.columnName]" :disabled="true" />
              <!-- 文件上传只读 -->
              <file-upload v-else-if="col.componentType === 'upload-file' || col.componentType === 'file' || col.componentType === 'upload'" v-model="form[col.columnName]" :disabled="true" />
              <!-- 关联字段只读 -->
              <RelatedField v-else-if="col.componentType === 'related' || col.relate || col.componentType === 'input-relate' || col.componentType === 'relate-user'" v-model="form[col.columnName]" :table-name="props.tableName" :column-name="col.columnName" :dialog-type="col.relateType || 'select'" :show-type="(col.relateType || 'select') === 'select' ? 'title' : 'table'" :disabled="true" />
              <!-- 多选框只读 -->
              <el-checkbox v-else-if="col.componentType === 'checkbox'" v-model="form[col.columnName]" :label="col.columnComment" :disabled="true" />
              <!-- 开关只读 -->
              <el-switch v-else-if="col.componentType === 'switch'" v-model="form[col.columnName]" :disabled="true" />
              <!-- 评分只读 -->
              <el-rate v-else-if="col.componentType === 'rate'" v-model="form[col.columnName]" :disabled="true" />
              <!-- 滑块只读 -->
              <el-slider v-else-if="col.componentType === 'slider'" v-model="form[col.columnName]" :disabled="true" />
              <!-- 颜色选择只读 -->
              <el-color-picker v-else-if="col.componentType === 'color-picker'" v-model="form[col.columnName]" :disabled="true" />
              <!-- 穿梭框只读 -->
              <div v-else-if="col.componentType === 'transfer'">{{ getLabel(fieldOptions[col.columnName], form[col.columnName]) }}</div>
              <!-- 选项翻译只读 -->
              <span v-else-if="isOptionsField(col)">{{ getLabel(fieldOptions[col.columnName], form[col.columnName]) }}</span>
              <!-- 普通文本 -->
              <span v-else class="text-detail">{{ form[col.columnName] }}</span>
            </template>

            <!-- 2. 可编辑模式（新增/修改/复制） -->
            <template v-else>
              <!-- 单行文本 -->
              <el-input v-if="col.componentType === 'input-text' || col.componentType === 'input' || !col.componentType" v-model="form[col.columnName]" :placeholder="'请输入' + col.columnComment" />
              <!-- 文本域 -->
              <el-input v-else-if="col.componentType === 'textarea'" type="textarea" :rows="3" v-model="form[col.columnName]" :placeholder="'请输入' + col.columnComment" />
              <!-- 数字输入 -->
              <el-input-number v-else-if="col.componentType === 'input-number'" v-model="form[col.columnName]" :placeholder="'请输入' + col.columnComment" style="width: 100%" />
              <!-- 下拉选择 -->
              <el-select v-else-if="col.componentType === 'select' || col.componentType === 'options'" v-model="form[col.columnName]" :placeholder="'请选择' + col.columnComment" style="width: 100%" clearable>
                <el-option v-for="opt in fieldOptions[col.columnName] || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" />
              </el-select>
              <!-- 级联选择（分类树数据） -->
              <el-cascader v-else-if="col.componentType === 'cascader'" v-model="form[col.columnName]" :options="fieldOptions[col.columnName] || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" :placeholder="'请选择' + col.columnComment" style="width: 100%" clearable />
              <!-- 树选择 -->
              <el-tree-select v-else-if="col.componentType === 'tree-select'" v-model="form[col.columnName]" :data="fieldOptions[col.columnName] || []" :props="{ label: 'label', value: 'id', children: 'children' }" :placeholder="'请选择' + col.columnComment" style="width: 100%" clearable />
              <!-- 单选按钮 -->
              <el-radio-group v-else-if="col.componentType === 'radio'" v-model="form[col.columnName]">
                <el-radio v-for="opt in fieldOptions[col.columnName] || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio>
              </el-radio-group>
              <!-- 单个多选框 -->
              <el-checkbox v-else-if="col.componentType === 'checkbox'" v-model="form[col.columnName]" :label="col.columnComment" />
              <!-- 多选框组 -->
              <el-checkbox-group v-else-if="col.componentType === 'checkbox-group'" v-model="form[col.columnName]">
                <el-checkbox v-for="opt in fieldOptions[col.columnName] || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-checkbox>
              </el-checkbox-group>
              <!-- 开关 -->
              <el-switch v-else-if="col.componentType === 'switch'" v-model="form[col.columnName]" />
              <!-- 日期选择 -->
              <el-date-picker v-else-if="col.componentType === 'date' || col.componentType === 'date-picker'" v-model="form[col.columnName]" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
              <!-- 日期时间选择 -->
              <el-date-picker v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker'" v-model="form[col.columnName]" type="datetime" format="YYYY-MM-DD HH:mm:ss" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择日期时间" style="width: 100%" />
              <!-- 时间选择 -->
              <el-time-picker v-else-if="col.componentType === 'time-picker'" v-model="form[col.columnName]" placeholder="选择时间" style="width: 100%" value-format="HH:mm:ss" />
              <!-- 固定时间选择 -->
              <el-time-select v-else-if="col.componentType === 'time-select'" v-model="form[col.columnName]" placeholder="选择时间" style="width: 100%" />
              <!-- 评分 -->
              <el-rate v-else-if="col.componentType === 'rate'" v-model="form[col.columnName]" />
              <!-- 滑块 -->
              <el-slider v-else-if="col.componentType === 'slider'" v-model="form[col.columnName]" />
              <!-- 颜色选择 -->
              <el-color-picker v-else-if="col.componentType === 'color-picker'" v-model="form[col.columnName]" />
              <!-- 穿梭框 -->
              <el-transfer v-else-if="col.componentType === 'transfer'" v-model="form[col.columnName]" :data="fieldOptions[col.columnName] || []" :props="{ label: 'label', key: 'id' }" />
              <!-- 富文本编辑器 -->
              <Editor v-else-if="col.componentType === 'editor'" v-model="form[col.columnName]" :min-height="300" />
              <!-- 代码编辑器 -->
              <MonacoEditor v-else-if="col.componentType === 'code-editor'" v-model="form[col.columnName]" language="javascript" height="500px" />
              <!-- 关联字段弹窗选择 -->
              <RelatedField v-else-if="col.componentType === 'related' || col.relate || col.componentType === 'input-relate' || col.componentType === 'relate-user'" v-model="form[col.columnName]" :table-name="props.tableName" :column-name="col.columnName" :dialog-type="col.relateType || 'select'" :show-type="(col.relateType || 'select') === 'select' ? 'title' : 'table'" :placeholder="'请选择' + col.columnComment" />
              <!-- 图片上传 -->
              <image-upload v-else-if="col.componentType === 'upload-image' || col.componentType === 'image' || col.componentType === 'image-upload'" v-model="form[col.columnName]" :action="getUploadAction()" />
              <!-- 音频上传 -->
              <audio-upload v-else-if="col.componentType === 'audio'" v-model="form[col.columnName]" :action="getUploadAction()" />
              <!-- 视频上传 -->
              <video-upload v-else-if="col.componentType === 'video'" v-model="form[col.columnName]" :action="getUploadAction()" />
              <!-- 文件上传 -->
              <file-upload v-else-if="col.componentType === 'upload-file' || col.componentType === 'file' || col.componentType === 'upload'" v-model="form[col.columnName]" :action="getUploadAction()" />
              <!-- 城市选择 -->
              <city-select v-else-if="col.componentType === 'city-select'" v-model="form[col.columnName]" :placeholder="'请选择' + col.columnComment" />
              <!-- 部门选择 -->
              <el-cascader v-else-if="col.componentType === 'relate-dept' || col.componentType === 'dept'" v-model="form[col.columnName]" :options="fieldOptions[col.columnName] || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" :placeholder="'请选择' + col.columnComment" style="width: 100%" clearable />
              <!-- 地图选择 -->
              <map-select v-else-if="col.componentType === 'map'" v-model="form[col.columnName]" :placeholder="'请选择' + col.columnComment" />
              <!-- 默认输入框兜底 -->
              <el-input v-else v-model="form[col.columnName]" :placeholder="'请输入' + col.columnComment" />
            </template>
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>

    <!-- 3. 流程审批操作面板 (仅在启用工作流且 mode === 'audit' 时可见) -->
    <div v-if="isWorkflowEnabled && innerMode === 'audit'" class="audit-panel-area">
      <el-divider content-position="left">工作流审批处理</el-divider>
      <el-form :model="auditForm" ref="auditFormRef" label-width="120px" style="margin-top: 15px;">
        <el-form-item label="审批意见" prop="message" :rules="[{ required: true, message: '请填写审批意见', trigger: 'blur' }]">
          <el-input type="textarea" :rows="3" v-model="auditForm.message" placeholder="请在此输入审核审批处理意见..." />
        </el-form-item>
        <el-form-item>
          <div class="audit-actions">
            <el-button type="success" icon="Check" @click="handleAuditApprove">审批通过</el-button>
            <el-button type="danger" icon="Close" @click="handleAuditReject">审批驳回</el-button>
          </div>
        </el-form-item>
      </el-form>
    </div>

    <!-- 3.5 流程审批历史记录面板 (在启用工作流且实例存在时可见) -->
    <div v-if="isWorkflowEnabled && instanceId" class="audit-record-area">
      <el-divider content-position="left">审核记录</el-divider>
      <LcAuditRecord :instance-id="instanceId" />
    </div>

    <!-- 4. 底部标准保存操作按钮 -->
    <div v-if="!isReadOnly" class="form-footer-actions">
      <el-button type="primary" :loading="submitLoading" @click="handleSubmit">保存</el-button>
      <el-button @click="handleCancel">取消</el-button>
    </div>
    <div v-else-if="innerMode === 'detail' || innerMode === 'view'" class="form-footer-actions">
      <el-button type="primary" icon="Edit" @click="handleSwitchToEdit">修改</el-button>
      <el-button @click="handleCancel">返回</el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed, watch, getCurrentInstance } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import useMetadataStore from '@/store/modules/metadata'

function safeJsonParse(str) {
  if (!str) return [];
  try {
    const trimmed = str.trim();
    if (trimmed.startsWith('[') || trimmed.startsWith('{')) {
      const processedStr = trimmed
        .replace(/:\s*(-?\d{15,})(?=\s*[,}\]])/g, ': "$1"')
        .replace(/([\[,]\s*)(-?\d{15,})(?=\s*[,}\]])/g, '$1"$2"');
      return JSON.parse(processedStr);
    }
    return trimmed;
  } catch (e) {
    try {
      return JSON.parse(str);
    } catch (err) {
      return [];
    }
  }
}

const { proxy } = getCurrentInstance()
const metadataStore = useMetadataStore()

/** 将 id prop 规范为标量（兼容误传整行 row 对象） */
function resolveRecordId(id) {
  if (id == null || id === '') return id
  if (typeof id === 'object') return id.id ?? id.recordId ?? null
  return id
}

/** 将 mode prop 规范为字符串（兼容误传 ref/对象） */
function resolveMode(mode) {
  if (mode == null || mode === '') return 'add'
  if (typeof mode === 'object') return String(mode.mode ?? mode.value ?? 'add')
  return String(mode)
}

const effectiveId = computed(() => resolveRecordId(props.id))

/**
 * 低代码自适应通用表单组件 LcForm
 * 
 * 用于快速根据表名渲染对应的新增、修改、查看只读表单，包含校验与上传支持。
 * 
 * Props 属性说明：
 * @property {String} tableName 必填。物理主表名（如 'lc_order'）
 * @property {String|Number} id 选填。单条业务数据的 ID（在修改、复制、详情、审批等模式下必填）
 * @property {String} mode 选填。模式选择，可选值：
 *   - 'add' (默认) - 新增模式
 *   - 'edit' / 'update' - 可编辑修改模式
 *   - 'copy' - 复制新增模式
 *   - 'detail' / 'view' - 详情只读模式
 *   - 'audit' - 工作流审批处理模式
 * @property {String} layoutMode 布局模式，可选：
 *   - 'standard' (默认) - 标准模式，适用于宽敞布局区域
 *   - 'compact' - 紧凑模式，适用于狭窄区域（如侧边栏、弹窗等）
 * 
 * Events 事件监听：
 * @event success / save-success 保存成功后派发此事件，携带返回的记录数据
 * @event cancel 点击"取消"按钮后触发
 * 
 * 核心逻辑机制：
 * 1. 字段自适应控制：新增时渲染 isInsert === 1 的字段；修改与查看时渲染 isDetail === 1 的字段。
 * 2. 智能取消逻辑：若组件处于 el-dialog 弹窗中，点击取消时会自动模拟点击关闭弹窗；若在系统路由下，则自动关闭当前多页签。
 * 
 * 【AI 使用指南 - layoutMode 选择规则】
 * 
 * 1. 使用 layout-mode="standard" 的场景（宽敞布局）：
 *    - 独立的表单页面，占据整个页面主内容区域
 *    - 全屏或接近全屏的展示
 *    - 有充足的水平空间（宽度 > 800px）
 *    - 示例：<LcForm :table-name="xxx" layout-mode="standard" />
 * 
 * 2. 使用 layout-mode="compact" 的场景（狭窄布局）：
 *    - 在弹窗（Dialog）中嵌入表单
 *    - 在侧边栏中展示表单
 *    - 在卡片（Card）组件中展示表单
 *    - 在分栏布局的窄列中展示
 *    - 水平空间有限的区域（宽度 < 600px）
 *    - 示例：<LcForm :table-name="xxx" layout-mode="compact" />
 * 
 * 3. 默认行为：
 *    - 如果不指定 layoutMode，默认为 'standard'
 *    - 但 AI 应根据实际布局场景主动选择合适的模式
 * 
 * 【AI 决策示例】
 * ✓ 正确：在弹窗中使用 <LcForm layout-mode="compact" />
 * ✓ 正确：在独立页面使用 <LcForm layout-mode="standard" />
 * ✗ 错误：在弹窗中使用 <LcForm layout-mode="standard" />（会导致内容拥挤）
 * ✗ 错误：在侧边栏中使用 <LcForm />（应显式指定为 compact）
 */
const props = defineProps({
  // 低代码物理主表名
  tableName: {
    type: String,
    required: true
  },
  // 单条数据记录 ID (修改、详情、复制、审核模式时必填)
  id: {
    type: [String, Number],
    default: null
  },
  // 模式：add (新增)、edit (修改)、copy (复制)、detail (详情只读)、view (详情只读)、audit (提交审核/流程处理)
  mode: {
    type: String,
    default: 'add'
  },
  // 布局模式：standard (标准)、compact (紧凑)
  layoutMode: {
    type: String,
    default: 'standard',
    validator: (value) => ['standard', 'compact'].includes(value)
  },
  // 额外数据，会在提交时合并到请求体中（不会被 filterValidColumns 过滤，也不显示在表单上）
  extraData: {
    type: Object,
    default: () => ({})
  }
})

const emit = defineEmits(['success', 'save-success', 'cancel', 'edit'])

const route = useRoute()

const loading = ref(false)
const submitLoading = ref(false)
const columns = ref([])
const form = reactive({})
const formRef = ref(null)

const auditForm = reactive({ message: '' })
const auditFormRef = ref(null)
const modelId = ref(null) // 表配置主键 ID
const isWorkflowEnabled = ref(false)
const instanceId = ref(null)

// 内部模式管理，初始化为属性的模式，支持就地切换编辑态
const innerMode = ref('add')
watch(() => props.mode, (newVal) => {
  innerMode.value = resolveMode(newVal)
}, { immediate: true })

const handleSwitchToEdit = () => {
  innerMode.value = 'edit'
  emit('edit')
}

// 上传类组件类型列表
const UPLOAD_COMPONENTS = ['upload', 'image-upload', 'audio', 'video']

// 是否为只读模式 (详情及审批状态为只读)
const isReadOnly = computed(() => innerMode.value === 'detail' || innerMode.value === 'view' || innerMode.value === 'audit')

// 栅格是否独占一行
const isFullRow = (col) => {
  return ['textarea', 'editor', 'code-editor', 'transfer','input-realte' ,'map', ...UPLOAD_COMPONENTS].includes(col.componentType)
}

// 过滤当前模式下需要展示 hometown 的字段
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

// 动态生成 Element Plus 校验规则
const rules = computed(() => {
  const r = {}
  activeColumns.value.forEach(col => {
    const fieldRules = []
    if (col.isRequired == 1  || col.isRequired === true) {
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

// 下拉等备选项存储对象
const fieldOptions = reactive({})

// 判断是否是具有备选项 of 列
const isOptionsField = (col) => {
  return ['select', 'options', 'cascader', 'tree-select', 'radio', 'checkbox-group', 'transfer', 'relate-dept', 'dept'].includes(col.componentType)
}

// 选项值翻译匹配逻辑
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

// 文件和图片上传 Action 地址
const getUploadAction = () => `/lowCode/file/upload/${props.tableName}`

// 加载模型元数据及其对应的选项列表
const loadModelColumns = async () => {
  loading.value = true
  try {
    const columnsData = await metadataStore.getBusinessColumns(props.tableName)
    if (columnsData) {
      // 依 sortOrder 排序
      const list = Array.isArray(columnsData) ? columnsData : (columnsData.records || [])
      columns.value = list.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
      
      // 遍历加载选项
      for (const col of columns.value) {
        if (isOptionsField(col)) {
          await loadFieldOptions(col)
        }
      }
    }
  } catch (e) {
    console.error('加载低代码元数据失败:', e)
  } finally {
    loading.value = false
  }
}

// 加载指定字段的下拉备选项（text 用 options，remote 用分类树）
const loadFieldOptions = async (col) => {
  const optionType = col.optionType === 'text' ? 'text' : 'remote'

  // 1. 文本选项：仅解析 options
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

  // 2. 部门树接口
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

  // 3. 远程分类树
  try {
    const res = await request({
      url: '/system/categoryTree/tree',
      method: 'get',
      params: { categoryType: `${props.tableName}_${col.columnName}` }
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

// 异步加载单条业务记录数据
const loadRecordData = async () => {
  // 清空表单旧数据，避免切换或新增时数据残留
  Object.keys(form).forEach(key => delete form[key])
  if (!effectiveId.value || innerMode.value === 'add') return
  loading.value = true
  try {
    const res = await request({
      url: `/lowCode/data/${props.tableName}/${effectiveId.value}`,
      method: 'get'
    })
    if (res.code === 200 && res.data) {
      const row = res.data

      // 处理上传组件的 JSON 数据转换 (将 JSON 字符串还原为组件所需的数组)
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
      
      // 复制模式清除主键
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

// 加载当前表主键配置 ID 及工作流启用状态
const loadModelTableInfo = async () => {
  try {
    const res = await request({
      url: '/api/lc/model/table/page',
      method: 'get',
      params: { tableName: props.tableName }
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
}

// 加载工作流实例 ID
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
        tableName: props.tableName,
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

// 提交保存操作
const handleSubmit = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    submitLoading.value = true
    try {
      // 浅拷贝 form 数据，避免序列化上传组件字段时直接修改表单绑定数据影响视图
      const postData = { ...form, ...props.extraData }
      
      // 上传字段转换回 JSON 字符串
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
          url: `/lowCode/data/${props.tableName}`,
          method: 'post',
          data: postData
        })
      } else if (innerMode.value === 'edit' || innerMode.value === 'update') {
        res = await request({
          url: `/lowCode/data/${props.tableName}/${effectiveId.value}`,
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

// 取消操作
const handleCancel = () => {
  emit('cancel')
  
  // 检查是否在 dialog 或 drawer 中被引用
  const dialogEl = proxy.$el && proxy.$el.closest('.el-dialog')
  const drawerEl = proxy.$el && proxy.$el.closest('.el-drawer')
  if (dialogEl) {
    // 模拟点击 Element Plus 默认 Dialog 关闭按钮
    const closeBtn = dialogEl.querySelector('.el-dialog__headerbtn')
    if (closeBtn) {
      closeBtn.click()
    }
  } else if (drawerEl) {
    // 模拟点击 Element Plus 默认 Drawer 关闭按钮
    const closeBtn = drawerEl.querySelector('.el-drawer__close-btn')
    if (closeBtn) {
      closeBtn.click()
    }
  } else {
    // 独立路由模式下，关闭当前标签页/路由
    if (proxy.$tab) {
      proxy.$tab.closePage(route)
    } else {
      window.history.back()
    }
  }
}

// 审批同意
const handleAuditApprove = async () => {
  if (!auditFormRef.value) return
  await auditFormRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      const res = await request({
        url: '/api/lc/flow/approve',
        method: 'post',
        data: {
          taskId: route.query?.taskId,
          modelId: modelId.value,
          recordId: effectiveId.value,
          message: auditForm.message,
          data: {}
        }
      })
      if (res.code === 200) {
        ElMessage.success('审批通过成功')
        emit('success')
      }
    } catch (e) {
      console.error('审批通过失败:', e)
    } finally {
      loading.value = false
    }
  })
}

// 审批驳回
const handleAuditReject = async () => {
  if (!auditFormRef.value) return
  await auditFormRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      const res = await request({
        url: '/api/lc/flow/reject',
        method: 'post',
        data: {
          taskId: route.query?.taskId,
          modelId: modelId.value,
          recordId: effectiveId.value,
          message: auditForm.message
        }
      })
      if (res.code === 200) {
        ElMessage.success('审批驳回成功')
        emit('success')
      }
    } catch (e) {
      console.error('审批驳回失败:', e)
    } finally {
      loading.value = false
    }
  })
}

// 初始化加载
onMounted(async () => {
  await loadModelColumns()
  await loadModelTableInfo()
  await loadRecordData()
  await loadInstanceId()
})

// 监听 ID、模式或表名变化
watch(() => [effectiveId.value, props.mode, props.tableName], async (newVal, oldVal) => {
  // 如果表名变化，需要重新加载模型列
  const [newId, newMode, newTableName] = newVal
  const [oldId, oldMode, oldTableName] = oldVal || []
  
  if (newTableName !== oldTableName || columns.value.length === 0) {
    await loadModelColumns()
    await loadModelTableInfo()
  }
  
  await loadRecordData()
  await loadInstanceId()
}, { immediate: false })

defineExpose({
  handleSubmit,
  form
})
</script>

<style scoped>
/* 基础样式 */
.lc-form-wrapper {
  width: 100%;
  padding: 10px;
  box-sizing: border-box;
}

.text-detail {
  color: var(--el-text-color-regular);
  font-size: 14px;
  word-break: break-all;
}

.editor-content-view {
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  padding: 12px;
  min-height: 150px;
  background: var(--el-fill-color-blank);
  width: 100%;
}

.audit-panel-area {
  margin-top: 30px;
  background: var(--el-fill-color-light);
  padding: 20px;
  border-radius: 8px;
  border: 1px dashed var(--el-border-color);
}

.audit-record-area {
  margin-top: 30px;
}

.audit-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 15px;
}

.form-footer-actions {
  margin-top: 30px;
  display: flex;
  justify-content: flex-end;
  gap: 15px;
  border-top: 1px solid var(--el-border-color-light);
  padding-top: 20px;
}

/* 紧凑模式样式 */
.layout-compact.lc-form-wrapper {
  padding: 6px;
}

.layout-compact :deep(.el-form-item) {
  margin-bottom: 14px;
}

.layout-compact :deep(.el-form-item__label) {
  font-size: 13px;
}

.layout-compact :deep(.el-button) {
  padding: 7px 12px;
  font-size: 13px;
}

.layout-compact .audit-panel-area {
  margin-top: 20px;
  padding: 14px;
}

.layout-compact .audit-record-area {
  margin-top: 20px;
}

.layout-compact .audit-actions {
  gap: 8px;
  margin-top: 10px;
}

.layout-compact .form-footer-actions {
  margin-top: 20px;
  gap: 10px;
  padding-top: 14px;
}

.layout-compact :deep(.el-row) {
  margin: 0 -8px;
}

.layout-compact :deep(.el-col) {
  padding: 0 8px;
}
</style>
