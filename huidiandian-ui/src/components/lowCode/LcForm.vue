<template>
  <div class="lc-form-wrapper" :class="`layout-${layoutMode}`" v-loading="loading">
    <!-- 查看页 Tabs：基础信息 / 相关信息 / 审核记录 / 流程图 -->
    <template v-if="showViewTabs">
      <el-tabs v-model="viewActiveTab" class="lc-form-view-tabs">
        <el-tab-pane label="基础信息" name="base">
          <el-form ref="formRef" :model="form" :rules="rules" label-width="160px" class="lc-table-form">
            <el-row :gutter="0">
              <el-col
                v-for="col in baseInfoColumns"
                :key="col.columnName"
                :span="getColSpan(col)"
              >
                <el-form-item :label="col.columnComment" :prop="col.columnName" :class="{ 'is-vertical': col.componentType === 'editor' }">
                  <div v-if="col.componentType === 'editor'" v-html="form[col.columnName]" class="editor-content-view"></div>
                  <MonacoEditor v-else-if="col.componentType === 'code-editor'" v-model="form[col.columnName]" language="javascript" height="150px" :read-only="true" />
                  <image-upload v-else-if="col.componentType === 'upload-image' || col.componentType === 'image' || col.componentType === 'image-upload'" v-model="form[col.columnName]" :disabled="true" />
                  <audio-upload v-else-if="col.componentType === 'audio'" v-model="form[col.columnName]" :disabled="true" />
                  <video-upload v-else-if="col.componentType === 'video'" v-model="form[col.columnName]" :disabled="true" />
                  <file-upload v-else-if="col.componentType === 'upload-file' || col.componentType === 'file' || col.componentType === 'upload'" v-model="form[col.columnName]" :disabled="true" />
                  <el-checkbox v-else-if="col.componentType === 'checkbox'" v-model="form[col.columnName]" :label="col.columnComment" :disabled="true" />
                  <el-switch v-else-if="col.componentType === 'switch'" v-model="form[col.columnName]" :disabled="true" />
                  <el-rate v-else-if="col.componentType === 'rate'" v-model="form[col.columnName]" :disabled="true" />
                  <el-slider v-else-if="col.componentType === 'slider'" v-model="form[col.columnName]" :disabled="true" />
                  <el-color-picker v-else-if="col.componentType === 'color-picker'" v-model="form[col.columnName]" :disabled="true" />
                  <div v-else-if="col.componentType === 'transfer'">{{ getLabel(fieldOptions[col.columnName], form[col.columnName]) }}</div>
                  <span v-else-if="isOptionsField(col)">{{ getLabel(fieldOptions[col.columnName], form[col.columnName]) }}</span>
                  <span v-else class="text-detail">{{ form[col.columnName] }}</span>
                </el-form-item>
              </el-col>
            </el-row>
          </el-form>
        </el-tab-pane>
        <el-tab-pane v-if="hasRelateFormCols" label="相关信息" name="relate" lazy>
          <div class="lc-form-relate-pane">
            <LcRelateFormList :table-name="tableName" :id="effectiveId" nav-position="top" />
          </div>
        </el-tab-pane>
        <el-tab-pane v-if="instanceId" label="审核记录" name="auditRecord" lazy>
          <div class="lc-form-flow-pane">
            <LcAuditRecord :instance-id="instanceId" />
          </div>
        </el-tab-pane>
        <el-tab-pane v-if="instanceId" label="流程图" name="flowChart" lazy>
          <div class="lc-form-flow-pane">
            <LcFlowChart v-if="viewActiveTab === 'flowChart'" :instance-id="instanceId" :key="instanceId" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </template>

    <!-- 新增/编辑/复制/审批：全量表单（含 RelatedField） -->
    <el-form v-else ref="formRef" :model="form" :rules="rules" label-width="160px" class="lc-table-form">
      <el-row :gutter="0">
        <el-col
          v-for="col in activeColumns"
          :key="col.columnName"
          :span="getColSpan(col)"
        >
          <el-form-item :label="col.columnComment" :prop="col.columnName" :class="{ 'is-vertical': col.componentType === 'editor' }">
            <!-- 1. 只读详情状态展示 -->
            <template v-if="isReadOnly">
              <div v-if="col.componentType === 'editor'" v-html="form[col.columnName]" class="editor-content-view"></div>
              <MonacoEditor v-else-if="col.componentType === 'code-editor'" v-model="form[col.columnName]" language="javascript" height="150px" :read-only="true" />
              <image-upload v-else-if="col.componentType === 'upload-image' || col.componentType === 'image' || col.componentType === 'image-upload'" v-model="form[col.columnName]" :disabled="true" />
              <audio-upload v-else-if="col.componentType === 'audio'" v-model="form[col.columnName]" :disabled="true" />
              <video-upload v-else-if="col.componentType === 'video'" v-model="form[col.columnName]" :disabled="true" />
              <file-upload v-else-if="col.componentType === 'upload-file' || col.componentType === 'file' || col.componentType === 'upload'" v-model="form[col.columnName]" :disabled="true" />
              <RelatedField v-else-if="col.componentType === 'related' || col.relate || col.componentType === 'input-relate' || col.componentType === 'relate-user'" v-model="form[col.columnName]" :table-name="props.tableName" :column-name="col.columnName" :dialog-type="col.relateType || 'select'" :show-type="(col.relateType || 'select') === 'select' ? 'title' : 'table'" :disabled="true" />
              <el-checkbox v-else-if="col.componentType === 'checkbox'" v-model="form[col.columnName]" :label="col.columnComment" :disabled="true" />
              <el-switch v-else-if="col.componentType === 'switch'" v-model="form[col.columnName]" :disabled="true" />
              <el-rate v-else-if="col.componentType === 'rate'" v-model="form[col.columnName]" :disabled="true" />
              <el-slider v-else-if="col.componentType === 'slider'" v-model="form[col.columnName]" :disabled="true" />
              <el-color-picker v-else-if="col.componentType === 'color-picker'" v-model="form[col.columnName]" :disabled="true" />
              <div v-else-if="col.componentType === 'transfer'">{{ getLabel(fieldOptions[col.columnName], form[col.columnName]) }}</div>
              <span v-else-if="isOptionsField(col)">{{ getLabel(fieldOptions[col.columnName], form[col.columnName]) }}</span>
              <span v-else class="text-detail">{{ form[col.columnName] }}</span>
            </template>

            <!-- 2. 可编辑模式（新增/修改/复制） -->
            <template v-else>
              <el-input v-if="col.componentType === 'input-text' || col.componentType === 'input' || !col.componentType" v-model="form[col.columnName]" :placeholder="'请输入' + col.columnComment" />
              <el-input v-else-if="col.componentType === 'textarea'" type="textarea" :rows="3" v-model="form[col.columnName]" :placeholder="'请输入' + col.columnComment" />
              <el-input-number v-else-if="col.componentType === 'input-number'" v-model="form[col.columnName]" :placeholder="'请输入' + col.columnComment" style="width: 100%" />
              <el-select v-else-if="col.componentType === 'select' || col.componentType === 'options'" v-model="form[col.columnName]" :placeholder="'请选择' + col.columnComment" style="width: 100%" clearable>
                <el-option v-for="opt in fieldOptions[col.columnName] || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" />
              </el-select>
              <el-cascader v-else-if="col.componentType === 'cascader'" v-model="form[col.columnName]" :options="fieldOptions[col.columnName] || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" :placeholder="'请选择' + col.columnComment" style="width: 100%" clearable />
              <el-tree-select v-else-if="col.componentType === 'tree-select'" v-model="form[col.columnName]" :data="fieldOptions[col.columnName] || []" :props="{ label: 'label', value: 'id', children: 'children' }" :placeholder="'请选择' + col.columnComment" style="width: 100%" clearable />
              <el-radio-group v-else-if="col.componentType === 'radio'" v-model="form[col.columnName]">
                <el-radio v-for="opt in fieldOptions[col.columnName] || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio>
              </el-radio-group>
              <el-checkbox v-else-if="col.componentType === 'checkbox'" v-model="form[col.columnName]" :label="col.columnComment" />
              <el-checkbox-group v-else-if="col.componentType === 'checkbox-group'" v-model="form[col.columnName]">
                <el-checkbox v-for="opt in fieldOptions[col.columnName] || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-checkbox>
              </el-checkbox-group>
              <el-switch v-else-if="col.componentType === 'switch'" v-model="form[col.columnName]" />
              <el-date-picker v-else-if="col.componentType === 'date' || col.componentType === 'date-picker'" v-model="form[col.columnName]" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
              <el-date-picker v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker'" v-model="form[col.columnName]" type="datetime" format="YYYY-MM-DD HH:mm:ss" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择日期时间" style="width: 100%" />
              <el-time-picker v-else-if="col.componentType === 'time-picker'" v-model="form[col.columnName]" placeholder="选择时间" style="width: 100%" value-format="HH:mm:ss" />
              <el-time-select v-else-if="col.componentType === 'time-select'" v-model="form[col.columnName]" placeholder="选择时间" style="width: 100%" />
              <el-rate v-else-if="col.componentType === 'rate'" v-model="form[col.columnName]" />
              <el-slider v-else-if="col.componentType === 'slider'" v-model="form[col.columnName]" />
              <el-color-picker v-else-if="col.componentType === 'color-picker'" v-model="form[col.columnName]" />
              <el-transfer v-else-if="col.componentType === 'transfer'" v-model="form[col.columnName]" :data="fieldOptions[col.columnName] || []" :props="{ label: 'label', key: 'id' }" />
              <Editor v-else-if="col.componentType === 'editor'" v-model="form[col.columnName]" :min-height="300" />
              <MonacoEditor v-else-if="col.componentType === 'code-editor'" v-model="form[col.columnName]" language="javascript" height="500px" />
              <RelatedField v-else-if="col.componentType === 'related' || col.relate || col.componentType === 'input-relate' || col.componentType === 'relate-user'" v-model="form[col.columnName]" :table-name="props.tableName" :column-name="col.columnName" :dialog-type="col.relateType || 'select'" :show-type="(col.relateType || 'select') === 'select' ? 'title' : 'table'" :placeholder="'请选择' + col.columnComment" />
              <image-upload v-else-if="col.componentType === 'upload-image' || col.componentType === 'image' || col.componentType === 'image-upload'" v-model="form[col.columnName]" :action="getUploadAction()" />
              <audio-upload v-else-if="col.componentType === 'audio'" v-model="form[col.columnName]" :action="getUploadAction()" />
              <video-upload v-else-if="col.componentType === 'video'" v-model="form[col.columnName]" :action="getUploadAction()" />
              <file-upload v-else-if="col.componentType === 'upload-file' || col.componentType === 'file' || col.componentType === 'upload'" v-model="form[col.columnName]" :action="getUploadAction()" />
              <city-select v-else-if="col.componentType === 'city-select'" v-model="form[col.columnName]" :placeholder="'请选择' + col.columnComment" />
              <el-cascader v-else-if="col.componentType === 'relate-dept' || col.componentType === 'dept'" v-model="form[col.columnName]" :options="fieldOptions[col.columnName] || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" :placeholder="'请选择' + col.columnComment" style="width: 100%" clearable />
              <map-select v-else-if="col.componentType === 'map'" v-model="form[col.columnName]" :placeholder="'请选择' + col.columnComment" />
              <el-input v-else v-model="form[col.columnName]" :placeholder="'请输入' + col.columnComment" />
            </template>
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>

    <!-- 3. 流程审批操作面板：有待办任务时可办（查看页 / audit 模式） -->
    <div v-if="canShowAuditActions" class="audit-panel-area">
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

    <!-- 3.5 audit 模式保留下方审核记录（查看页已迁入 Tab） -->
    <div v-if="innerMode === 'audit' && isWorkflowEnabled && instanceId" class="audit-record-area">
      <el-divider content-position="left">审核记录</el-divider>
      <LcAuditRecord :instance-id="instanceId" />
    </div>

    <!-- 4. 底部标准保存操作按钮 -->
    <div v-if="!isReadOnly" class="form-footer-actions">
      <el-button type="primary" :loading="submitLoading" @click="handleSubmit">保存</el-button>
      <el-button @click="handleCancel">取消</el-button>
    </div>
    <div v-else-if="innerMode === 'detail' || innerMode === 'view'" class="form-footer-actions">
      <el-button v-if="canShowSubmitReview" type="success" icon="Promotion" :loading="submitReviewLoading" @click="handleSubmitReview">提交审核</el-button>
      <el-button v-if="canShowEditInView" type="primary" icon="Edit" @click="handleSwitchToEdit">修改</el-button>
      <el-button @click="handleCancel">返回</el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed, watch, getCurrentInstance } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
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
const resolvedTaskId = ref(null) // 待办匹配到的 taskId
const submitReviewLoading = ref(false)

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

// 默认独占一行的组件类型（含关联型：相关字段）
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

/** 查看页需迁入 lc-relate-form-list 的关联表字段（不含无关联表的 dept/user 选择器） */
const isRelateFormCol = (col) => {
  const t = col.componentType || ''
  if (t === 'input-relate' || t === 'related') return true
  return !!(col.relate && String(col.relate).trim())
}

// 解析列宽：相关字段 / 整行组件类型固定整行；其余优先元数据 span，默认 12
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

// 过滤当前模式下需要展示的字段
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

/** 查看页基础信息：去掉关联表字段 */
const baseInfoColumns = computed(() => activeColumns.value.filter(col => !isRelateFormCol(col)))

/** 查看页可迁入相关信息 Tab 的关联字段 */
const relateFormColumns = computed(() => activeColumns.value.filter(col => isRelateFormCol(col)))

const hasRelateFormCols = computed(() => relateFormColumns.value.length > 0)

const viewActiveTab = ref('base')

const isViewMode = computed(() => innerMode.value === 'detail' || innerMode.value === 'view')

/** detail/view：有关联字段或有流程实例时启用 Tabs */
const showViewTabs = computed(() => {
  return isViewMode.value
    && effectiveId.value != null
    && effectiveId.value !== ''
    && (hasRelateFormCols.value || !!instanceId.value)
})

/** 兼容旧名，供解包测试等引用 */
const showViewRelateTabs = showViewTabs

/** 查看页：待提交时可提审 */
const canShowSubmitReview = computed(() => {
  if (!isViewMode.value || !isWorkflowEnabled.value) return false
  const status = form.audit_status
  return status == '0' || status === 0 || status == null || status === ''
})

/** 查看页：审核中/已通过时不允许就地改 */
const canShowEditInView = computed(() => {
  const status = form.audit_status
  return !['1', '2', 1, 2].includes(status)
})

/** 有待办任务时可显示通过/驳回（查看页与 audit 模式） */
const canShowAuditActions = computed(() => {
  if (!isWorkflowEnabled.value || !resolvedTaskId.value) return false
  return isViewMode.value || innerMode.value === 'audit'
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

/** 按 modelId:recordId 匹配当前用户待办，得到可办理的 taskId */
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

// 提交审核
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

// 审批同意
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

// 审批驳回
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

// 初始化加载
onMounted(async () => {
  await loadModelColumns()
  await loadModelTableInfo()
  await loadRecordData()
  await loadInstanceId()
  await loadTodoTask()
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
  await loadTodoTask()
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

/* 表格边框表单：灰底标签格 + 白底控件格 */
.lc-form-wrapper :deep(.lc-table-form) {
  border: 1px solid #e4e7ed;
  border-bottom: none;
  border-right: none;
  background: #fff;
}

.lc-form-wrapper :deep(.lc-table-form > .el-row) {
  margin: 0 !important;
}

.lc-form-wrapper :deep(.lc-table-form > .el-row > .el-col) {
  padding: 0 !important;
  border-right: 1px solid #e4e7ed;
  border-bottom: 1px solid #e4e7ed;
}

.lc-form-wrapper :deep(.lc-table-form .el-form-item) {
  margin-bottom: 0;
  height: 100%;
  display: flex;
  align-items: stretch;
}

.lc-form-wrapper :deep(.lc-table-form .el-form-item__label) {
  background: #f5f7fa;
  border-right: 1px solid #e4e7ed;
  color: #606266;
  font-weight: 400;
  padding: 12px 12px;
  line-height: 1.5;
  height: auto !important;
  min-height: 48px;
  white-space: normal;
  text-align: right;
  justify-content: flex-end;
  align-items: center;
  box-sizing: border-box;
}

.lc-form-wrapper :deep(.lc-table-form .el-form-item__content) {
  background: #fff;
  padding: 8px 12px;
  line-height: normal;
  align-items: center;
  min-height: 48px;
  box-sizing: border-box;
}

.lc-form-wrapper :deep(.lc-table-form .el-input),
.lc-form-wrapper :deep(.lc-table-form .el-select),
.lc-form-wrapper :deep(.lc-table-form .el-cascader),
.lc-form-wrapper :deep(.lc-table-form .el-date-editor),
.lc-form-wrapper :deep(.lc-table-form .el-textarea) {
  width: 100%;
}

.text-detail {
  color: var(--el-text-color-regular);
  font-size: 14px;
  word-break: break-all;
}

.lc-form-wrapper :deep(.el-form-item.is-vertical) {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}
.lc-form-wrapper :deep(.el-form-item.is-vertical .el-form-item__label) {
  width: auto !important;
  text-align: left;
}
.lc-form-wrapper :deep(.el-form-item.is-vertical .el-form-item__content) {
  width: 100%;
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

.layout-compact :deep(.lc-table-form .el-form-item__label) {
  font-size: 13px;
  min-height: 40px;
  padding: 8px 10px;
}

.layout-compact :deep(.lc-table-form .el-form-item__content) {
  min-height: 40px;
  padding: 6px 10px;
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

/* 查看页：基础信息 / 相关信息 Tabs */
.lc-form-view-tabs {
  width: 100%;
}

.lc-form-view-tabs :deep(.el-tabs__content) {
  overflow: visible;
}

.lc-form-view-tabs :deep(.el-tab-pane) {
  outline: none;
}

.lc-form-relate-pane {
  min-height: 420px;
  height: calc(100vh - 280px);
  max-height: 720px;
  overflow: visible;
}

.lc-form-relate-pane :deep(.lc-relate-form-list-container) {
  height: 100%;
  min-height: 400px;
}

.lc-form-relate-pane :deep(.lc-relate-form-list-container.is-nav-top) {
  overflow: visible;
}

.lc-form-flow-pane {
  min-height: 480px;
  height: calc(100vh - 320px);
  max-height: 720px;
}
</style>
