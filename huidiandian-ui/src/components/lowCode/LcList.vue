<template>
  <div class="lc-list-container" :class="[`layout-${layoutMode}`, customClass]" :style="customStyle">
    <div class="lc-list-layout">
      <!-- 0. 左侧分类/部门组织树 -->
        <div 
          v-if="showTree" 
          class="lc-tree-aside" 
          :class="{ 'is-collapsed': api.isTreeCollapsed }"
        >
          <div class="tree-aside-header">
            <span class="tree-aside-title">{{ treeTitle }}</span>
          </div>
          <div class="tree-aside-body">
            <el-scrollbar>
              <el-tree
                :ref="(el) => { api.treeRef = el }"
                :data="api.treeData"
                :props="treeProps"
                node-key="id"
                :expand-on-click-node="false"
                highlight-current
                default-expand-all
                @node-click="api.handleTreeNodeClick"
                class="lc-tree-component"
              />
            </el-scrollbar>
          </div>
        </div>

      <!-- 左树收缩展开拉手 -->
      <div 
        v-if="showTree"
        class="tree-toggle-handle" 
        :class="{ 'is-collapsed': api.isTreeCollapsed }"
        @click="api.isTreeCollapsed = !api.isTreeCollapsed"
      >
        <el-icon><component :is="api.isTreeCollapsed ? 'ArrowRight' : 'ArrowLeft'" /></el-icon>
      </div>

      <!-- 右侧核心列表及表单展示 -->
      <div class="lc-list-main">
        <!-- 1. 顶部查询过滤面板 -->
        <el-form :model="api.queryParams" ref="queryFormRef" :inline="true" v-if="api.showSearch && api.queryColumns.length > 0" class="query-form">
          <el-form-item
            v-for="col in api.queryColumns.filter(col => col.columnName !== treeRelationField).slice(0, 3)"
            :key="col.columnName"
            :label="col.columnComment"
            :prop="col.columnName"
          >
            <!-- 级联选择条件搜索 -->
            <el-cascader
              v-if="col.componentType === 'cascader'"
              v-model="api.queryParams[col.columnName]"
              :options="api.fieldOptions[col.columnName] || []"
              :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            />
            <!-- 下拉或备选项条件搜索 -->
            <el-select
              v-else-if="api.isOptionsField(col)"
              v-model="api.queryParams[col.columnName]"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            >
              <el-option
                v-for="opt in api.fieldOptions[col.columnName] || []"
                :key="opt.id !== undefined ? opt.id : opt.value"
                :label="opt.label || opt.name"
                :value="opt.id !== undefined ? opt.id : opt.value"
              />
            </el-select>
            <!-- 日期条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'date' || col.componentType === 'date-picker'"
              v-model="api.queryParams[col.columnName]"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 200px"
            />
            <!-- 日期时间条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker'"
              v-model="api.queryParams[col.columnName]"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="选择日期时间"
              style="width: 200px"
            />
            <!-- 时间条件选择 -->
            <el-time-picker
              v-else-if="col.componentType === 'time-picker'"
              v-model="api.queryParams[col.columnName]"
              value-format="HH:mm:ss"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 固定时间点选择 -->
            <el-time-select
              v-else-if="col.componentType === 'time-select'"
              v-model="api.queryParams[col.columnName]"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 默认普通文本搜索 -->
            <el-input
              v-else
              v-model="api.queryParams[col.columnName]"
              :placeholder="'请输入' + col.columnComment"
              clearable
              style="width: 200px"
              @keyup.enter="api.handleQuery"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="api.handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="api.resetQuery">重置</el-button>
            <el-button type="info" plain icon="Search" @click="api.showAdvancedQuery = true" v-if="showAdvanced && api.queryColumns.length > 3">高级搜索</el-button>
          </el-form-item>
        </el-form>

        <!-- 2. 工具栏 -->
        <div v-if="showToolbar" class="table-toolbar">
          <div class="toolbar-left-actions">
            <slot name="toolbar" :selectedRows="api.selectedRows">
              <el-button type="primary" icon="Plus" @click="api.handleAdd" v-if="canOperate && api.hasToolbarPermission('add') && api.getButtonTypes(api.normalizedToolbarButtons).includes('add')">
                {{ api.normalizedToolbarButtons.find(b => b.type === 'add')?.label || '新增' }}
              </el-button>
              <el-button type="primary" plain icon="DocumentCopy" :disabled="api.selectedRows.length !== 1" @click="api.handleToolbarCopy" v-if="canOperate && api.hasToolbarPermission('copy') && api.getButtonTypes(api.normalizedToolbarButtons).includes('copy')">
                {{ api.normalizedToolbarButtons.find(b => b.type === 'copy')?.label || '复制' }}
              </el-button>
              <el-button type="danger" icon="Delete" :disabled="api.selectedRows.length === 0" @click="api.handleBatchDelete" v-if="canOperate && api.hasToolbarPermission('batchDelete') && api.getButtonTypes(api.normalizedToolbarButtons).includes('batchDelete')">
                {{ api.normalizedToolbarButtons.find(b => b.type === 'batchDelete')?.label || '批量删除' }}
              </el-button>
              <el-button type="success" plain icon="Promotion" :disabled="api.selectedRows.length === 0" @click="api.handleBatchSubmitReview" v-if="canOperate && api.hasToolbarPermission('batchSubmitReview') && api.hasAuditStatus && api.getButtonTypes(api.normalizedToolbarButtons).includes('batchSubmitReview')">
                {{ api.normalizedToolbarButtons.find(b => b.type === 'batchSubmitReview')?.label || '批量提审' }}
              </el-button>
              <el-button type="warning" plain icon="Checked" :disabled="api.selectedRows.length === 0" @click="api.handleBatchAudit" v-if="canOperate && api.hasToolbarPermission('batchAudit') && api.hasAuditStatus && api.getButtonTypes(api.normalizedToolbarButtons).includes('batchAudit')">
                {{ api.normalizedToolbarButtons.find(b => b.type === 'batchAudit')?.label || '批量审核' }}
              </el-button>
              <el-button type="info" plain icon="Upload" @click="api.handleImport" v-if="canOperate && api.hasToolbarPermission('import') && api.getButtonTypes(api.normalizedToolbarButtons).includes('import')">
                {{ api.normalizedToolbarButtons.find(b => b.type === 'import')?.label || '导入' }}
              </el-button>
              <el-button type="warning" icon="Download" @click="api.handleExport" v-if="canOperate && api.hasToolbarPermission('export') && api.getButtonTypes(api.normalizedToolbarButtons).includes('export')">
                {{ api.normalizedToolbarButtons.find(b => b.type === 'export')?.label || '导出' }}
              </el-button>
              <el-button type="primary" plain icon="Operation" @click="api.showBatchDialog = true" v-if="canOperate && api.hasToolbarPermission('batchEdit') && api.getButtonTypes(api.normalizedToolbarButtons).includes('batchEdit')">
                {{ api.normalizedToolbarButtons.find(b => b.type === 'batchEdit')?.label || '批量修改' }}
              </el-button>
            </slot>
          </div>
        </div>

        <!-- 3. 核心数据呈现区：统一 el-card，不再使用 el-table（便于页面优化识别循环体操作区） -->
        <div class="data-view-wrapper" v-loading="api.loading">
          <el-row :gutter="20" class="card-view-list">
            <el-col
              v-for="row in api.dataList"
              :key="row.id"
              :xs="layoutMode === 'compact' ? 24 : 24"
              :sm="layoutMode === 'compact' ? 24 : 12"
              :md="layoutMode === 'compact' ? 24 : 8"
              :lg="layoutMode === 'compact' ? 24 : 6"
              style="margin-bottom: 20px;"
            >
              <el-card shadow="hover" class="lc-card-item" :class="{ 'card-selected': api.isSelected(row) }">
                <slot name="card" :row="row" :columns="api.listColumns">
                  <slot :row="row" :columns="api.listColumns">
                    <div class="card-content-click-area" @click="api.handleCardClick(row)" @dblclick.stop="canOperate && api.shouldShowRowButton('edit', row) && api.handleEdit(row)">
                      <div class="card-header-title">
                        <lc-map-cell v-if="api.listColumns.length > 0 && !api.isOptionsField(api.listColumns[0])" :value="row[api.listColumns[0].columnName]" :fallback="'记录 ID: ' + row.id" />
                        <span v-else-if="api.listColumns.length > 0 && api.isOptionsField(api.listColumns[0])">{{ api.getLabel(api.fieldOptions[api.listColumns[0].columnName], row[api.listColumns[0].columnName]) }}</span>
                        <span v-else>{{ '记录 ID: ' + row.id }}</span>
                      </div>
                      <div class="card-fields">
                        <div v-for="col in api.listColumns.slice(1, 5)" :key="col.columnName" class="card-field-line">
                          <span class="card-field-label">{{ col.columnComment }}: </span>
                          <span class="card-field-value">
                            <span v-if="api.isOptionsField(col)">{{ api.getLabel(api.fieldOptions[col.columnName], row[col.columnName]) }}</span>
                            <lc-map-cell v-else :value="row[col.columnName]" />
                          </span>
                        </div>
                      </div>
                    </div>
                  </slot>
                </slot>
                <!-- 行操作固定落在卡片底部 .card-actions -->
                <div v-if="hasCardActions" class="card-actions">
                  <slot name="operation" :row="row">
                    <slot name="action" :row="row">
                      <el-button
                        v-if="canOperate && api.shouldShowRowButton('edit', row)"
                        type="primary"
                        plain
                        size="small"
                        icon="Edit"
                        @click.stop="api.handleEdit(row)"
                      >
                        修改
                      </el-button>
                      <template v-for="btn in api.normalizedRowButtons" :key="btn.type || btn">
                        <el-button
                          v-if="(btn.type || btn) !== 'edit' && api.shouldShowRowButton(btn.type || btn, row)"
                          link
                          :type="api.getButtonType(btn.type || btn)"
                          :icon="api.getButtonIcon(btn.type || btn)"
                          :title="btn.label || api.getDefaultLabel(btn.type || btn)"
                          @click.stop="api.handleRowAction(btn.type || btn, row)"
                        >
                          {{ btn.label || api.getDefaultLabel(btn.type || btn) }}
                        </el-button>
                      </template>
                    </slot>
                  </slot>
                </div>
              </el-card>
            </el-col>
            <el-col v-if="api.dataList.length === 0" :span="24">
              <el-empty description="暂无符合筛选条件的数据" />
            </el-col>
          </el-row>
        </div>

        <!-- 4. 底部分页 -->
        <pagination
          v-show="showPagination && api.total > 0"
          :total="api.total"
          v-model:page="api.queryParams.pageNum"
          v-model:limit="api.queryParams.pageSize"
          @pagination="api.getList"
        />
      </div>
    </div>

    <!-- 5. 内置表单弹窗 -->
    <el-dialog
      v-if="formOpenType === 'dialog'"
      v-model="api.formDialog.open"
      :title="api.formDialog.title"
      width="80%"
      append-to-body
      destroy-on-close
      class="lc-form-dialog"
      @close="api.getList"
    >
      <dynamic-renderer
        v-if="api.formDialog.open"
        :path="api.formDialog.path"
        :mode="api.formDialog.mode"
        :id="api.formDialog.id"
        :extra-data="api.formDialog.extraData"
        @success="api.handleFormSuccess"
      />
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog v-model="api.importDialogVisible" title="数据导入" width="500px" append-to-body destroy-on-close>
      <div class="import-area" style="text-align: center; padding: 10px 0;">
        <el-button icon="Download" @click="api.downloadTemplate" style="margin-bottom:15px">下载模板</el-button>
        <el-upload
          :ref="(el) => { api.uploadRef = el }"
          :action="api.importUploadUrl"
          :auto-upload="false"
          :on-change="api.handleImportFileChange"
          :limit="1"
          accept=".xlsx,.xls,.csv"
          drag
        >
          <el-icon class="el-icon--upload"><upload-filled /></el-icon>
          <div class="el-upload__text">拖拽文件到此处，或<em>点击上传</em></div>
          <template #tip>
            <div class="el-upload__tip text-center">支持 .xlsx .xls .csv 格式</div>
          </template>
        </el-upload>
      </div>
      <template #footer>
        <el-button @click="api.importDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="api.handleImportSubmit" :loading="api.importLoading">确认导入</el-button>
      </template>
    </el-dialog>

    <!-- 批量操作弹窗 -->
    <el-dialog v-model="api.showBatchDialog" title="批量操作" width="500px" append-to-body destroy-on-close>
      <el-form :model="api.batchForm" label-width="110px">
        <el-form-item label="选择字段">
          <el-select v-model="api.batchForm.field" placeholder="请选择要批量修改的字段" style="width:100%" @change="api.batchForm.value = ''">
            <el-option
              v-for="col in api.batchFields"
              :key="col.columnName"
              :label="col.columnComment"
              :value="col.columnName"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-radio-group v-model="api.batchForm.scope">
            <el-radio value="selected">所选数据 ({{ api.selectedRows.length }}条)</el-radio>
            <el-radio value="all">全部数据 ({{ api.total }}条)</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="设置值" v-if="api.batchForm.field">
          <!-- 动态渲染该字段的输入组件 -->
          <el-select
            v-if="api.isOptionsField(api.getBatchFieldCol(api.batchForm.field))"
            v-model="api.batchForm.value"
            placeholder="请选择"
            style="width: 100%"
          >
            <el-option
              v-for="opt in api.fieldOptions[api.batchForm.field] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <el-date-picker
            v-else-if="api.getBatchFieldCol(api.batchForm.field).componentType === 'date' || api.getBatchFieldCol(api.batchForm.field).componentType === 'date-picker'"
            v-model="api.batchForm.value"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
          <el-date-picker
            v-else-if="api.getBatchFieldCol(api.batchForm.field).componentType === 'datetime' || api.getBatchFieldCol(api.batchForm.field).componentType === 'datetime-picker'"
            v-model="api.batchForm.value"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择日期时间"
            style="width: 100%"
          />
          <el-input
            v-else
            v-model="api.batchForm.value"
            placeholder="请输入新值"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="api.showBatchDialog = false">取消</el-button>
        <el-button type="primary" @click="api.handleBatchSubmit" :loading="api.batchSubmitting">确认更新</el-button>
      </template>
    </el-dialog>

    <!-- 高级搜索抽屉 -->
    <el-drawer v-model="api.showAdvancedQuery" title="高级搜索" size="450px" append-to-body>
      <el-form :model="api.advancedParams" label-position="top" style="padding: 0 10px;">
        <el-form-item
          v-for="col in api.advancedSearchFields"
          :key="col.columnName"
          :label="col.columnComment"
        >
          <!-- 级联选择 -->
          <el-cascader
            v-if="col.componentType === 'cascader'"
            v-model="api.advancedParams[col.columnName]"
            :options="api.fieldOptions[col.columnName] || []"
            :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          />
          <!-- 下拉选择 -->
          <el-select
            v-else-if="api.isOptionsField(col)"
            v-model="api.advancedParams[col.columnName]"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="opt in api.fieldOptions[col.columnName] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <!-- 日期范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'date' || col.componentType === 'date-picker' || col.componentType === 'date-range'"
            v-model="api.advancedParams[col.columnName + '_range']"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 100%"
          />
          <!-- 日期时间范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker' || col.componentType === 'datetime-range'"
            v-model="api.advancedParams[col.columnName + '_range']"
            type="datetimerange"
            value-format="YYYY-MM-DD HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
          <!-- 时间范围选择 -->
          <el-time-picker
            v-else-if="col.componentType === 'time-picker' || col.componentType === 'time-range'"
            v-model="api.advancedParams[col.columnName + '_range']"
            is-range
            value-format="HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
          <!-- 固定时间点选择 -->
          <el-time-select
            v-else-if="col.componentType === 'time-select'"
            v-model="api.advancedParams[col.columnName]"
            placeholder="选择时间"
            style="width: 100%"
          />
          <!-- 默认普通文本 -->
          <el-input
            v-else
            v-model="api.advancedParams[col.columnName]"
            :placeholder="'请输入' + col.columnComment"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item v-if="api.hasAuditStatus" label="审核状态">
          <el-select v-model="api.advancedParams.audit_status" placeholder="请选择审核状态" clearable style="width: 100%">
            <el-option label="待提交" value="0" />
            <el-option label="审核中" value="1" />
            <el-option label="已通过" value="2" />
            <el-option label="已驳回" value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div style="flex: auto">
          <el-button @click="api.handleAdvancedReset">重置</el-button>
          <el-button type="primary" @click="api.handleAdvancedQuery">查询</el-button>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, useSlots } from 'vue'
import { useRouter } from 'vue-router'
import DynamicRenderer from './DynamicRenderer.vue'
import { createLcListRuntime } from './createLcListRuntime'

const props = defineProps({
  customClass: { type: String, default: '' },
  customStyle: { type: [String, Object], default: '' },
  tableName: { type: String, default: '' },
  serviceCode: { type: String, default: '' },
  formPath: { type: String, default: '' },
  formOpenType: { type: String, default: 'dialog' },
  showTree: { type: Boolean, default: false },
  treeTableName: { type: String, default: '' },
  treeRelationField: { type: String, default: 'categoryId' },
  treeProps: { type: Object, default: () => ({ label: 'label', children: 'children', value: 'id' }) },
  treeTitle: { type: String, default: '组织与分类架构' },
  customColumns: { type: Array, default: () => null },
  customQueryColumns: { type: Array, default: () => null },
  labelsMap: { type: Object, default: () => ({}) },
  viewType: { type: String, default: 'card' },
  showOperations: { type: Boolean, default: false },
  defaultQueryParams: { type: Object, default: () => ({}) },
  toolbarButtons: {
    type: Array,
    default: () => ['add','edit','copy','batchDelete', 'batchSubmitReview', 'batchAudit', 'import', 'export', 'batchEdit']
  },
  showAdvanced: { type: Boolean, default: true },
  rowButtons: { type: Array, default: () => ['view', 'edit', 'delete', 'submit', 'audit'] },
  showSearch: { type: Boolean, default: true },
  showToolbar: { type: Boolean, default: true },
  showPagination: { type: Boolean, default: true },
  pageSize: { type: Number, default: 10 },
  layoutMode: {
    type: String,
    default: 'standard',
    validator: (value) => ['standard', 'compact'].includes(value)
  },
  extraFormData: { type: Object, default: () => ({}) }
})

const emit = defineEmits(['add', 'edit', 'copy', 'view', 'selection-change', 'row-click'])
const slots = useSlots()
const router = useRouter()
const canOperate = computed(() => !!(props.tableName || props.formPath))

const api = createLcListRuntime({
  get tableName() { return props.tableName },
  get serviceCode() { return props.serviceCode },
  get formPath() { return props.formPath },
  get formOpenType() { return props.formOpenType },
  get showTree() { return props.showTree },
  get treeTableName() { return props.treeTableName },
  get treeRelationField() { return props.treeRelationField },
  get treeProps() { return props.treeProps },
  get treeTitle() { return props.treeTitle },
  get customColumns() { return props.customColumns },
  get customQueryColumns() { return props.customQueryColumns },
  get labelsMap() { return props.labelsMap },
  get viewType() { return props.viewType },
  get showOperations() { return props.showOperations },
  get defaultQueryParams() { return props.defaultQueryParams },
  get toolbarButtons() { return props.toolbarButtons },
  get showAdvanced() { return props.showAdvanced },
  get rowButtons() { return props.rowButtons },
  get showSearch() { return props.showSearch },
  get showToolbar() { return props.showToolbar },
  get showPagination() { return props.showPagination },
  get pageSize() { return props.pageSize },
  get layoutMode() { return props.layoutMode },
  get extraFormData() { return props.extraFormData },
  router,
  emit,
  canOperate,
  hasOperationSlot: !!slots.operation
})

const hasCardActions = computed(() => {
  if (slots.operation || slots.action) return true
  if (props.showOperations) return true
  const buttons = props.rowButtons
  if (!buttons || !Array.isArray(buttons)) return true
  return buttons.length > 0
})

defineExpose({
  handleEdit: api.handleEdit,
  handleView: api.handleView,
  handleAdd: api.handleAdd
})
</script>

<style scoped>
/* ========== 基础样式 ========== */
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
  min-width: 0;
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
  left: 228px;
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
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}

.tree-toggle-handle.is-collapsed {
  left: -10px;
  border-left: 1px solid var(--el-border-color-light);
  border-radius: 8px;
}

.tree-toggle-handle:hover {
  color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
}

.lc-list-main {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}

/* 紧凑模式：嵌入 lc-relate-form-list 等窄容器，高度随内容撑开，由外层滚动 */
.layout-compact .lc-list-main {
  flex: none;
  height: auto;
  overflow: visible;
}

.layout-compact .lc-tree-aside {
  height: auto;
  max-height: 280px;
}

.query-form {
  background: var(--el-fill-color-blank);
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  padding: 18px 18px 0;
  margin-bottom: 15px;
}

:deep(.query-form .el-form-item) {
  margin-right: 18px;
  margin-bottom: 18px;
}

:deep(.query-form .el-form-item__label) {
  white-space: nowrap;
}

:deep(.query-form .el-input),
:deep(.query-form .el-select),
:deep(.query-form .el-cascader),
:deep(.query-form .el-date-picker) {
  width: 180px;
}

.data-view-wrapper {
  overflow-x: auto;
}

:deep(.el-table th),
:deep(.el-table td) {
  white-space: nowrap;
}

.table-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 15px;
}

.toolbar-left-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.lc-card-item {
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  transition: all 0.3s ease;
}

.lc-card-item :deep(.el-card__body) {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 14px 16px;
}

.card-content-click-area {
  flex: 1;
  cursor: pointer;
  min-height: 0;
}

.card-header-title {
  font-weight: 600;
  font-size: 15px;
  border-bottom: 1px solid var(--el-border-color-light);
  padding-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.card-fields {
  font-size: 13px;
  color: var(--el-text-color-regular);
  line-height: 1.8;
  margin-top: 10px;
}

.card-field-line {
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.card-field-label {
  font-weight: 500;
  color: var(--el-text-color-secondary);
}

.card-actions {
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid var(--el-border-color-lighter);
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  align-items: center;
  gap: 6px;
}

.lc-card-item.card-selected {
  border: 2px solid var(--el-color-primary);
  box-shadow: 0 4px 12px rgba(64, 128, 255, 0.2);
}

.lc-card-item:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

/* ========== 标准模式 (layout-standard) ========== */
.layout-standard .lc-list-container {
  /* 标准模式：无特殊限制 */
}

/* ========== 紧凑模式 (layout-compact) - 适用于狭窄区域 ========== */
.layout-compact .lc-list-container {
  padding: 6px;
}

.layout-compact .lc-list-layout {
  gap: 10px;
}

.layout-compact .lc-tree-aside {
  width: 180px;
  padding: 10px;
}

.layout-compact .tree-toggle-handle {
  left: 168px;
}

.layout-compact .query-form {
  padding: 10px 10px 0;
  margin-bottom: 10px;
}

.layout-compact :deep(.query-form .el-form-item) {
  margin-right: 10px;
  margin-bottom: 10px;
}

.layout-compact :deep(.query-form .el-input),
.layout-compact :deep(.query-form .el-select),
.layout-compact :deep(.query-form .el-cascader),
.layout-compact :deep(.query-form .el-date-picker) {
  width: 120px;
}

.layout-compact .table-toolbar {
  margin-bottom: 10px;
  gap: 6px;
}

.layout-compact .toolbar-left-actions {
  gap: 6px;
}

.layout-compact :deep(.el-button) {
  padding: 7px 12px;
  font-size: 13px;
}

.layout-compact :deep(.el-table) {
  font-size: 13px;
}

.layout-compact :deep(.el-table th),
.layout-compact :deep(.el-table td) {
  padding: 8px 0;
}

.layout-compact :deep(.el-pagination) {
  padding: 8px 5px;
}

:deep(.lc-form-dialog) {
  display: flex;
  flex-direction: column;
  max-height: 80vh;
}

:deep(.lc-form-dialog .el-dialog__body) {
  flex: 1;
  overflow-y: auto;
}
</style>
