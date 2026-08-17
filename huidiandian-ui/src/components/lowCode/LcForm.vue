<template>
  <div class="lc-form-wrapper" :class="[`layout-${layoutMode}`, customClass]" :style="customStyle" v-loading="api.loading">
    <!-- 查看页 Tabs：基础信息 / 相关信息 / 审核记录 / 流程图 -->
    <template v-if="api.showViewTabs">
      <el-tabs v-model="api.viewActiveTab" class="lc-form-view-tabs">
        <el-tab-pane label="基础信息" name="base">
          <el-form :ref="(el) => { api.formRef = el }" :model="api.form" :rules="api.rules" label-width="160px" class="lc-table-form">
            <el-row :gutter="0">
              <el-col
                v-for="col in api.baseInfoColumns"
                :key="col.columnName"
                :span="api.getColSpan(col)"
              >
                <el-form-item :label="col.columnComment" :prop="col.columnName" :class="{ 'is-vertical': col.componentType === 'editor' }">
                  <div v-if="col.componentType === 'editor'" v-html="api.form[col.columnName]" class="editor-content-view"></div>
                  <MonacoEditor v-else-if="col.componentType === 'code-editor'" v-model="api.form[col.columnName]" language="javascript" height="150px" :read-only="true" />
                  <image-upload v-else-if="col.componentType === 'upload-image' || col.componentType === 'image' || col.componentType === 'image-upload'" v-model="api.form[col.columnName]" :disabled="true" />
                  <audio-upload v-else-if="col.componentType === 'audio'" v-model="api.form[col.columnName]" :disabled="true" />
                  <video-upload v-else-if="col.componentType === 'video'" v-model="api.form[col.columnName]" :disabled="true" />
                  <file-upload v-else-if="col.componentType === 'upload-file' || col.componentType === 'file' || col.componentType === 'upload'" v-model="api.form[col.columnName]" :disabled="true" />
                  <el-checkbox v-else-if="col.componentType === 'checkbox'" v-model="api.form[col.columnName]" :label="col.columnComment" :disabled="true" />
                  <el-switch v-else-if="col.componentType === 'switch'" v-model="api.form[col.columnName]" :disabled="true" />
                  <el-rate v-else-if="col.componentType === 'rate'" v-model="api.form[col.columnName]" :disabled="true" />
                  <el-slider v-else-if="col.componentType === 'slider'" v-model="api.form[col.columnName]" :disabled="true" />
                  <el-color-picker v-else-if="col.componentType === 'color-picker'" v-model="api.form[col.columnName]" :disabled="true" />
                  <div v-else-if="col.componentType === 'transfer'">{{ api.getLabel(api.fieldOptions[col.columnName], api.form[col.columnName]) }}</div>
                  <span v-else-if="api.isOptionsField(col)">{{ api.getLabel(api.fieldOptions[col.columnName], api.form[col.columnName]) }}</span>
                  <span v-else class="text-detail">{{ api.form[col.columnName] }}</span>
                </el-form-item>
              </el-col>
            </el-row>
          </el-form>
        </el-tab-pane>
        <el-tab-pane v-if="api.hasRelateFormCols" label="相关信息" name="relate" lazy>
          <div class="lc-form-relate-pane">
            <lc-relate-form-list
              :key="`nested-relate-${api.tableName}-${api.effectiveId || 'new'}`"
              :table-name="api.tableName"
              :id="api.effectiveId"
              nav-position="top"
            />
          </div>
        </el-tab-pane>
        <el-tab-pane v-if="api.isWorkflowEnabled" label="审核记录" name="auditRecord" lazy>
          <div class="lc-form-flow-pane">
            <LcAuditRecord :instance-id="api.instanceId" />
          </div>
        </el-tab-pane>
        <el-tab-pane v-if="api.isWorkflowEnabled" label="流程图" name="flowChart" lazy>
          <div class="lc-form-flow-pane">
            <LcFlowChart v-if="api.viewActiveTab === 'flowChart'" :instance-id="api.instanceId" :key="api.instanceId || 'no-flow'" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </template>

    <!-- 新增/编辑/复制/审批：全量表单（含 RelatedField） -->
    <el-form v-else :ref="(el) => { api.formRef = el }" :model="api.form" :rules="api.rules" label-width="160px" class="lc-table-form">
      <el-row :gutter="0">
        <el-col
          v-for="col in api.activeColumns"
          :key="col.columnName"
          :span="api.getColSpan(col)"
        >
          <el-form-item :label="col.columnComment" :prop="col.columnName" :class="{ 'is-vertical': col.componentType === 'editor' }">
            <!-- 1. 只读详情状态展示 -->
            <template v-if="api.isReadOnly">
              <div v-if="col.componentType === 'editor'" v-html="api.form[col.columnName]" class="editor-content-view"></div>
              <MonacoEditor v-else-if="col.componentType === 'code-editor'" v-model="api.form[col.columnName]" language="javascript" height="150px" :read-only="true" />
              <image-upload v-else-if="col.componentType === 'upload-image' || col.componentType === 'image' || col.componentType === 'image-upload'" v-model="api.form[col.columnName]" :disabled="true" />
              <audio-upload v-else-if="col.componentType === 'audio'" v-model="api.form[col.columnName]" :disabled="true" />
              <video-upload v-else-if="col.componentType === 'video'" v-model="api.form[col.columnName]" :disabled="true" />
              <file-upload v-else-if="col.componentType === 'upload-file' || col.componentType === 'file' || col.componentType === 'upload'" v-model="api.form[col.columnName]" :disabled="true" />
              <RelatedField v-else-if="col.componentType === 'related' || col.relate || col.componentType === 'input-relate' || col.componentType === 'relate-user'" v-model="api.form[col.columnName]" :table-name="api.tableName" :column-name="col.columnName" :dialog-type="col.relateType || 'select'" :show-type="(col.relateType || 'select') === 'select' ? 'title' : 'table'" :disabled="true" />
              <el-checkbox v-else-if="col.componentType === 'checkbox'" v-model="api.form[col.columnName]" :label="col.columnComment" :disabled="true" />
              <el-switch v-else-if="col.componentType === 'switch'" v-model="api.form[col.columnName]" :disabled="true" />
              <el-rate v-else-if="col.componentType === 'rate'" v-model="api.form[col.columnName]" :disabled="true" />
              <el-slider v-else-if="col.componentType === 'slider'" v-model="api.form[col.columnName]" :disabled="true" />
              <el-color-picker v-else-if="col.componentType === 'color-picker'" v-model="api.form[col.columnName]" :disabled="true" />
              <div v-else-if="col.componentType === 'transfer'">{{ api.getLabel(api.fieldOptions[col.columnName], api.form[col.columnName]) }}</div>
              <span v-else-if="api.isOptionsField(col)">{{ api.getLabel(api.fieldOptions[col.columnName], api.form[col.columnName]) }}</span>
              <span v-else class="text-detail">{{ api.form[col.columnName] }}</span>
            </template>

            <!-- 2. 可编辑模式（新增/修改/复制） -->
            <template v-else>
              <el-input v-if="col.componentType === 'input-text' || col.componentType === 'input' || !col.componentType" v-model="api.form[col.columnName]" :placeholder="'请输入' + col.columnComment" />
              <el-input v-else-if="col.componentType === 'textarea'" type="textarea" :rows="3" v-model="api.form[col.columnName]" :placeholder="'请输入' + col.columnComment" />
              <el-input-number v-else-if="col.componentType === 'input-number'" v-model="api.form[col.columnName]" :placeholder="'请输入' + col.columnComment" style="width: 100%" />
              <el-select v-else-if="col.componentType === 'select' || col.componentType === 'options'" v-model="api.form[col.columnName]" :placeholder="'请选择' + col.columnComment" style="width: 100%" clearable>
                <el-option v-for="opt in api.fieldOptions[col.columnName] || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" />
              </el-select>
              <el-cascader v-else-if="col.componentType === 'cascader'" v-model="api.form[col.columnName]" :options="api.fieldOptions[col.columnName] || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" :placeholder="'请选择' + col.columnComment" style="width: 100%" clearable />
              <el-tree-select v-else-if="col.componentType === 'tree-select'" v-model="api.form[col.columnName]" :data="api.fieldOptions[col.columnName] || []" :props="{ label: 'label', value: 'id', children: 'children' }" :placeholder="'请选择' + col.columnComment" style="width: 100%" clearable />
              <el-radio-group v-else-if="col.componentType === 'radio'" v-model="api.form[col.columnName]">
                <el-radio v-for="opt in api.fieldOptions[col.columnName] || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio>
              </el-radio-group>
              <el-checkbox v-else-if="col.componentType === 'checkbox'" v-model="api.form[col.columnName]" :label="col.columnComment" />
              <el-checkbox-group v-else-if="col.componentType === 'checkbox-group'" v-model="api.form[col.columnName]">
                <el-checkbox v-for="opt in api.fieldOptions[col.columnName] || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-checkbox>
              </el-checkbox-group>
              <el-switch v-else-if="col.componentType === 'switch'" v-model="api.form[col.columnName]" />
              <el-date-picker v-else-if="col.componentType === 'date' || col.componentType === 'date-picker'" v-model="api.form[col.columnName]" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
              <el-date-picker v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker'" v-model="api.form[col.columnName]" type="datetime" format="YYYY-MM-DD HH:mm:ss" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择日期时间" style="width: 100%" />
              <el-time-picker v-else-if="col.componentType === 'time-picker'" v-model="api.form[col.columnName]" placeholder="选择时间" style="width: 100%" value-format="HH:mm:ss" />
              <el-time-select v-else-if="col.componentType === 'time-select'" v-model="api.form[col.columnName]" placeholder="选择时间" style="width: 100%" />
              <el-rate v-else-if="col.componentType === 'rate'" v-model="api.form[col.columnName]" />
              <el-slider v-else-if="col.componentType === 'slider'" v-model="api.form[col.columnName]" />
              <el-color-picker v-else-if="col.componentType === 'color-picker'" v-model="api.form[col.columnName]" />
              <el-transfer v-else-if="col.componentType === 'transfer'" v-model="api.form[col.columnName]" :data="api.fieldOptions[col.columnName] || []" :props="{ label: 'label', key: 'id' }" />
              <Editor v-else-if="col.componentType === 'editor'" v-model="api.form[col.columnName]" :min-height="300" />
              <MonacoEditor v-else-if="col.componentType === 'code-editor'" v-model="api.form[col.columnName]" language="javascript" height="500px" />
              <RelatedField v-else-if="col.componentType === 'related' || col.relate || col.componentType === 'input-relate' || col.componentType === 'relate-user'" v-model="api.form[col.columnName]" :table-name="api.tableName" :column-name="col.columnName" :dialog-type="col.relateType || 'select'" :show-type="(col.relateType || 'select') === 'select' ? 'title' : 'table'" :placeholder="'请选择' + col.columnComment" />
              <image-upload v-else-if="col.componentType === 'upload-image' || col.componentType === 'image' || col.componentType === 'image-upload'" v-model="api.form[col.columnName]" :action="api.getUploadAction()" />
              <audio-upload v-else-if="col.componentType === 'audio'" v-model="api.form[col.columnName]" :action="api.getUploadAction()" />
              <video-upload v-else-if="col.componentType === 'video'" v-model="api.form[col.columnName]" :action="api.getUploadAction()" />
              <file-upload v-else-if="col.componentType === 'upload-file' || col.componentType === 'file' || col.componentType === 'upload'" v-model="api.form[col.columnName]" :action="api.getUploadAction()" />
              <city-select v-else-if="col.componentType === 'city-select'" v-model="api.form[col.columnName]" :placeholder="'请选择' + col.columnComment" />
              <el-cascader v-else-if="col.componentType === 'relate-dept' || col.componentType === 'dept'" v-model="api.form[col.columnName]" :options="api.fieldOptions[col.columnName] || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" :placeholder="'请选择' + col.columnComment" style="width: 100%" clearable />
              <map-select v-else-if="col.componentType === 'map'" v-model="api.form[col.columnName]" :placeholder="'请选择' + col.columnComment" />
              <el-input v-else v-model="api.form[col.columnName]" :placeholder="'请输入' + col.columnComment" />
            </template>
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>

    <!-- 3. 流程审批操作面板：有待办任务时可办（查看页 / audit 模式） -->
    <div v-if="api.canShowAuditActions" class="audit-panel-area">
      <el-divider content-position="left">工作流审批处理</el-divider>
      <el-form :model="api.auditForm" :ref="(el) => { api.auditFormRef = el }" label-width="120px" style="margin-top: 15px;">
        <el-form-item label="审批意见" prop="message" :rules="[{ required: true, message: '请填写审批意见', trigger: 'blur' }]">
          <el-input type="textarea" :rows="3" v-model="api.auditForm.message" placeholder="请在此输入审核审批处理意见..." />
        </el-form-item>
        <el-form-item>
          <div class="audit-actions">
            <el-button type="success" icon="Check" @click="api.handleAuditApprove">审批通过</el-button>
            <el-button type="danger" icon="Close" @click="api.handleAuditReject">审批驳回</el-button>
          </div>
        </el-form-item>
      </el-form>
    </div>

    <!-- 3.5 audit 模式保留下方审核记录（查看页已迁入 Tab） -->
    <div v-if="api.innerMode === 'audit' && api.isWorkflowEnabled && api.instanceId" class="audit-record-area">
      <el-divider content-position="left">审核记录</el-divider>
      <LcAuditRecord :instance-id="api.instanceId" />
    </div>

    <!-- 4. 底部标准保存操作按钮 -->
    <div v-if="!api.isReadOnly && api.canShowSave" class="form-footer-actions">
      <slot name="footer" :form="api.form" :mode="api.formMode" :submit="api.handleSubmit">
        <slot name="action" :form="api.form" :mode="api.formMode">
          <el-button type="primary" :loading="api.submitLoading" @click="api.handleSubmit">保存</el-button>
        </slot>
      </slot>
    </div>
    <div
      v-else-if="(api.innerMode === 'detail' || api.innerMode === 'view') && (api.canShowSubmitReview || api.canShowEditInView)"
      class="form-footer-actions"
    >
      <slot name="footer" :form="api.form" :mode="api.formMode">
        <slot name="action" :form="api.form" :mode="api.formMode">
          <el-button v-if="api.canShowSubmitReview" type="success" icon="Promotion" :loading="api.submitReviewLoading" @click="api.handleSubmitReview">提交审核</el-button>
          <el-button v-if="api.canShowEditInView" type="primary" icon="Edit" @click="api.handleSwitchToEdit">修改</el-button>
        </slot>
      </slot>
    </div>
  </div>
</template>

<script setup>
import { useRoute } from 'vue-router'
import { createLcFormRuntime } from './createLcFormRuntime'

/**
 * 低代码自适应通用表单组件 LcForm（薄壳）
 * 业务逻辑见 createLcFormRuntime.js
 */
const props = defineProps({
  customClass: { type: String, default: '' },
  customStyle: { type: [String, Object], default: '' },
  tableName: { type: String, required: true },
  id: { type: [String, Number], default: null },
  mode: { type: String, default: 'add' },
  layoutMode: {
    type: String,
    default: 'standard',
    validator: (value) => ['standard', 'compact'].includes(value)
  },
  extraData: { type: Object, default: () => ({}) }
})

const emit = defineEmits(['success', 'save-success', 'edit'])
const route = useRoute()

const api = createLcFormRuntime({
  get tableName() { return props.tableName },
  get id() { return props.id },
  get mode() { return props.mode },
  get layoutMode() { return props.layoutMode },
  get extraData() { return props.extraData },
  route,
  emit
})

defineExpose({
  handleSubmit: api.handleSubmit,
  form: api.form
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
  /* 与 LcRelateFormList 一致：保留高度链，子菜单靠 teleport 不被裁切 */
  overflow: hidden;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.lc-form-flow-pane {
  min-height: 480px;
  height: calc(100vh - 320px);
  max-height: 720px;
}
</style>
