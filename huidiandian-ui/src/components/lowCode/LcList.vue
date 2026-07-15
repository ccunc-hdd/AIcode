<template>
  <div class="lc-list-container" :class="`layout-${layoutMode}`">
    <div class="lc-list-layout">
      <!-- 0. 左侧分类/部门组织树 -->
        <div 
          v-if="showTree" 
          class="lc-tree-aside" 
          :class="{ 'is-collapsed': isTreeCollapsed }"
        >
          <div class="tree-aside-header">
            <span class="tree-aside-title">{{ treeTitle }}</span>
          </div>
          <div class="tree-aside-body">
            <el-scrollbar>
              <el-tree
                ref="treeRef"
                :data="treeData"
                :props="treeProps"
                node-key="id"
                :indent="0"
                :expand-on-click-node="false"
                highlight-current
                default-expand-all
                @node-click="handleTreeNodeClick"
                class="lc-tree-component"
              />
            </el-scrollbar>
          </div>
        </div>

      <!-- 左树收缩展开拉手 -->
      <div 
        v-if="showTree"
        class="tree-toggle-handle" 
        :class="{ 'is-collapsed': isTreeCollapsed }"
        @click="isTreeCollapsed = !isTreeCollapsed"
      >
        <el-icon><component :is="isTreeCollapsed ? 'ArrowRight' : 'ArrowLeft'" /></el-icon>
      </div>

      <!-- 右侧核心列表及表单展示 -->
      <div class="lc-list-main">
        <!-- 1. 顶部查询过滤面板 -->
        <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-if="showSearch && queryColumns.length > 0" class="query-form">
          <el-form-item
            v-for="col in queryColumns.filter(col => col.columnName !== treeRelationField).slice(0, 3)"
            :key="col.columnName"
            :label="col.columnComment"
            :prop="col.columnName"
          >
            <!-- 级联选择条件搜索 -->
            <el-cascader
              v-if="col.componentType === 'cascader'"
              v-model="queryParams[col.columnName]"
              :options="fieldOptions[col.columnName] || []"
              :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            />
            <!-- 下拉或备选项条件搜索 -->
            <el-select
              v-else-if="isOptionsField(col)"
              v-model="queryParams[col.columnName]"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            >
              <el-option
                v-for="opt in fieldOptions[col.columnName] || []"
                :key="opt.id !== undefined ? opt.id : opt.value"
                :label="opt.label || opt.name"
                :value="opt.id !== undefined ? opt.id : opt.value"
              />
            </el-select>
            <!-- 日期条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'date' || col.componentType === 'date-picker'"
              v-model="queryParams[col.columnName]"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 200px"
            />
            <!-- 日期时间条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker'"
              v-model="queryParams[col.columnName]"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="选择日期时间"
              style="width: 200px"
            />
            <!-- 时间条件选择 -->
            <el-time-picker
              v-else-if="col.componentType === 'time-picker'"
              v-model="queryParams[col.columnName]"
              value-format="HH:mm:ss"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 固定时间点选择 -->
            <el-time-select
              v-else-if="col.componentType === 'time-select'"
              v-model="queryParams[col.columnName]"
              placeholder="选择时间"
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
            <el-button type="info" plain icon="Search" @click="showAdvancedQuery = true" v-if="showAdvanced && queryColumns.length > 3">高级搜索</el-button>
          </el-form-item>
        </el-form>

        <!-- 2. 工具栏 -->
        <div v-if="showToolbar" class="table-toolbar">
          <div class="toolbar-left-actions">
            <slot name="toolbar" :selectedRows="selectedRows">
              <el-button type="primary" icon="Plus" @click="handleAdd" v-if="canOperate && getButtonTypes(normalizedToolbarButtons).includes('add')">
                {{ normalizedToolbarButtons.find(b => b.type === 'add')?.label || '新增' }}
              </el-button>
              <el-button type="success" plain icon="Edit" :disabled="selectedRows.length !== 1" @click="handleEdit(selectedRows[0])" v-if="canOperate && getButtonTypes(normalizedToolbarButtons).includes('edit')">
                {{ normalizedToolbarButtons.find(b => b.type === 'edit')?.label || '修改' }}
              </el-button>
              <el-button type="primary" plain icon="DocumentCopy" :disabled="selectedRows.length !== 1" @click="handleToolbarCopy" v-if="canOperate && getButtonTypes(normalizedToolbarButtons).includes('copy')">
                {{ normalizedToolbarButtons.find(b => b.type === 'copy')?.label || '复制' }}
              </el-button>
              <el-button type="danger" icon="Delete" :disabled="selectedRows.length === 0" @click="handleBatchDelete" v-if="canOperate && getButtonTypes(normalizedToolbarButtons).includes('batchDelete')">
                {{ normalizedToolbarButtons.find(b => b.type === 'batchDelete')?.label || '批量删除' }}
              </el-button>
              <el-button type="success" plain icon="Promotion" :disabled="selectedRows.length === 0" @click="handleBatchSubmitReview" v-if="canOperate && hasAuditStatus && getButtonTypes(normalizedToolbarButtons).includes('batchSubmitReview')">
                {{ normalizedToolbarButtons.find(b => b.type === 'batchSubmitReview')?.label || '批量提审' }}
              </el-button>
              <el-button type="warning" plain icon="Checked" :disabled="selectedRows.length === 0" @click="handleBatchAudit" v-if="canOperate && hasAuditStatus && getButtonTypes(normalizedToolbarButtons).includes('batchAudit')">
                {{ normalizedToolbarButtons.find(b => b.type === 'batchAudit')?.label || '批量审核' }}
              </el-button>
              <el-button type="info" plain icon="Upload" @click="handleImport" v-if="canOperate && getButtonTypes(normalizedToolbarButtons).includes('import')">
                {{ normalizedToolbarButtons.find(b => b.type === 'import')?.label || '导入' }}
              </el-button>
              <el-button type="warning" icon="Download" @click="handleExport" v-if="canOperate && getButtonTypes(normalizedToolbarButtons).includes('export')">
                {{ normalizedToolbarButtons.find(b => b.type === 'export')?.label || '导出' }}
              </el-button>
              <el-button type="primary" plain icon="Operation" @click="showBatchDialog = true" v-if="canOperate && getButtonTypes(normalizedToolbarButtons).includes('batchEdit')">
                {{ normalizedToolbarButtons.find(b => b.type === 'batchEdit')?.label || '批量修改' }}
              </el-button>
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
            @row-click="(row) => $emit('row-click', row)"
            style="width: 100%"
            border
            :scroll="{ x: 'max-content' }"
          >
            <el-table-column type="selection" width="55" align="center" fixed="left" />
            
            <!-- 动态生成字段列 -->
            <el-table-column
              v-for="col in (layoutMode === 'compact' ? listColumns.slice(0, 2) : listColumns)"
              :key="col.columnName"
              :label="col.columnComment"
              :prop="col.columnName"
              align="center"
              :show-overflow-tooltip="true"
              :min-width="120"
            >
              <template #default="scope">
                <slot :name="col.columnName" :row="scope.row">
                  <!-- 第一个字段支持点击查看详情 -->
                  <span v-if="col.columnName === (layoutMode === 'compact' ? listColumns.slice(0, 2)[0]?.columnName : listColumns[0]?.columnName)">
                    <el-button link type="primary" @click.stop="handleView(scope.row)" style="padding: 0; height: auto;">
                      <span v-if="isOptionsField(col)">
                        {{ getLabel(fieldOptions[col.columnName], scope.row[col.columnName]) }}
                      </span>
                      <span v-else>
                        {{ scope.row[col.columnName] !== undefined && scope.row[col.columnName] !== null ? scope.row[col.columnName] : '-' }}
                      </span>
                    </el-button>
                  </span>
                  <!-- 审核状态展示 -->
                  <span v-else-if="col.columnName === 'audit_status'">
                    <el-tag v-if="scope.row.audit_status == '0' || !scope.row.audit_status" type="info">待提交</el-tag>
                    <el-tag v-else-if="scope.row.audit_status == '1'" type="warning">审核中</el-tag>
                    <el-tag v-else-if="scope.row.audit_status == '2'" type="success">已通过</el-tag>
                    <el-tag v-else-if="scope.row.audit_status == '3'" type="danger">已驳回</el-tag>
                    <span v-else>{{ scope.row.audit_status }}</span>
                  </span>
                  <!-- 图片类型自动预览渲染 -->
                  <span v-else-if="col.componentType === 'image-upload'">
                    <el-image
                      v-if="scope.row[col.columnName]"
                      style="width: 40px; height: 40px; border-radius: 4px;"
                      :src="getImgPreviewUrl(scope.row[col.columnName])"
                      :preview-src-list="[getImgPreviewUrl(scope.row[col.columnName])]"
                      preview-teleported
                    />
                    <span v-else>-</span>
                  </span>
                  <!-- 附件类型渲染 -->
                  <span v-else-if="col.componentType === 'upload' || col.componentType === 'file' || col.componentType === 'upload-file'">
                    <file-upload :modelValue="scope.row[col.columnName]" :disabled="true" />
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
              v-if="hasOperation"
              label="操作"
              align="center"
              class-name="small-padding fixed-width"
              :width="operationColumnWidth"
              fixed="right"
            >
              <template #default="scope">
                <slot name="operation" :row="scope.row">
                  <!-- 动态渲染行操作按钮 -->
                  <template v-for="btn in normalizedRowButtons" :key="btn.type || btn">
                    <el-button 
                      link 
                      :type="getButtonType(btn.type || btn)" 
                      :icon="getButtonIcon(btn.type || btn)" 
                      :title="btn.label || getDefaultLabel(btn.type || btn)" 
                      @click.stop="handleRowAction(btn.type || btn, scope.row)" 
                      v-if="shouldShowRowButton(btn.type || btn, scope.row)"
                    >
                      <span v-if="layoutMode !== 'compact'">{{ btn.label || getDefaultLabel(btn.type || btn) }}</span>
                    </el-button>
                  </template>
                </slot>
              </template>
            </el-table-column>
          </el-table>

          <!-- B. 卡片网格布局模式 -->
          <el-row v-else :gutter="20" class="card-view-list">
            <el-col
              v-for="row in dataList"
              :key="row.id"
              :xs="layoutMode === 'compact' ? 24 : 24"
              :sm="layoutMode === 'compact' ? 24 : 12"
              :md="layoutMode === 'compact' ? 24 : 8"
              :lg="layoutMode === 'compact' ? 24 : 6"
              style="margin-bottom: 20px;"
            >
              <el-card shadow="hover" class="lc-card-item" :class="{ 'card-selected': isSelected(row) }">
                <div class="card-content-click-area" @click="handleCardClick(row)" style="cursor: pointer;">
                  <div class="card-header-title" style="font-weight: bold; font-size: 15px; border-bottom: 1px solid var(--el-border-color-light); padding-bottom: 8px;">
                    {{ listColumns.length > 0 ? (isOptionsField(listColumns[0]) ? getLabel(fieldOptions[listColumns[0].columnName], row[listColumns[0].columnName]) : (row[listColumns[0].columnName] !== null ? row[listColumns[0].columnName] : ('记录 ID: ' + row.id))) : ('记录 ID: ' + row.id) }}
                  </div>
                  <div class="card-fields" style="font-size: 13px; color: var(--el-text-color-regular); line-height: 1.8; margin-top: 10px;">
                    <div v-for="col in listColumns.slice(1, 5)" :key="col.columnName" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">{{ col.columnComment }}: </span>
                      <span>
                        <span v-if="isOptionsField(col)">{{ getLabel(fieldOptions[col.columnName], row[col.columnName]) }}</span>
                        <span v-else>{{ row[col.columnName] !== null ? row[col.columnName] : '-' }}</span>
                      </span>
                    </div>
                  </div>
                </div>
                <!-- 卡片的操作区 -->
                <div v-if="hasOperation" class="card-actions" style="margin-top: 15px; padding-top: 10px; border-top: 1px dashed var(--el-border-color-light); display: flex; justify-content: flex-end; gap: 8px;">
                  <template v-for="btn in normalizedRowButtons" :key="btn.type || btn">
                    <el-button 
                      link 
                      :type="getButtonType(btn.type || btn)" 
                      :icon="getButtonIcon(btn.type || btn)" 
                      :title="btn.label || getDefaultLabel(btn.type || btn)" 
                      @click.stop="handleRowAction(btn.type || btn, row)" 
                      v-if="shouldShowRowButton(btn.type || btn, row)"
                    >
                      {{ btn.label || getDefaultLabel(btn.type || btn) }}
                    </el-button>
                  </template>
                </div>
              </el-card>
            </el-col>
            <el-col v-if="dataList.length === 0" :span="24">
              <el-empty description="暂无符合筛选条件的数据" />
            </el-col>
          </el-row>
        </div>

        <!-- 4. 底部分页 -->
        <pagination
          v-show="showPagination && total > 0"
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
      width="80%"
      append-to-body
      destroy-on-close
      class="lc-form-dialog"
      @close="getList"
    >
      <dynamic-renderer
        v-if="formDialog.open"
        :path="formDialog.path"
        :mode="formDialog.mode"
        :id="formDialog.id"
        :extra-data="formDialog.extraData"
        @success="handleFormSuccess"
      />
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog v-model="importDialogVisible" title="数据导入" width="500px" append-to-body destroy-on-close>
      <div class="import-area" style="text-align: center; padding: 10px 0;">
        <el-button icon="Download" @click="downloadTemplate" style="margin-bottom:15px">下载模板</el-button>
        <el-upload
          ref="uploadRef"
          :action="importUploadUrl"
          :auto-upload="false"
          :on-change="handleImportFileChange"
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
        <el-button @click="importDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleImportSubmit" :loading="importLoading">确认导入</el-button>
      </template>
    </el-dialog>

    <!-- 批量操作弹窗 -->
    <el-dialog v-model="showBatchDialog" title="批量操作" width="500px" append-to-body destroy-on-close>
      <el-form :model="batchForm" label-width="110px">
        <el-form-item label="选择字段">
          <el-select v-model="batchForm.field" placeholder="请选择要批量修改的字段" style="width:100%" @change="batchForm.value = ''">
            <el-option
              v-for="col in batchFields"
              :key="col.columnName"
              :label="col.columnComment"
              :value="col.columnName"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-radio-group v-model="batchForm.scope">
            <el-radio value="selected">所选数据 ({{ selectedRows.length }}条)</el-radio>
            <el-radio value="all">全部数据 ({{ total }}条)</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="设置值" v-if="batchForm.field">
          <!-- 动态渲染该字段的输入组件 -->
          <el-select
            v-if="isOptionsField(getBatchFieldCol(batchForm.field))"
            v-model="batchForm.value"
            placeholder="请选择"
            style="width: 100%"
          >
            <el-option
              v-for="opt in fieldOptions[batchForm.field] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <el-date-picker
            v-else-if="getBatchFieldCol(batchForm.field).componentType === 'date' || getBatchFieldCol(batchForm.field).componentType === 'date-picker'"
            v-model="batchForm.value"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
          <el-date-picker
            v-else-if="getBatchFieldCol(batchForm.field).componentType === 'datetime' || getBatchFieldCol(batchForm.field).componentType === 'datetime-picker'"
            v-model="batchForm.value"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择日期时间"
            style="width: 100%"
          />
          <el-input
            v-else
            v-model="batchForm.value"
            placeholder="请输入新值"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showBatchDialog = false">取消</el-button>
        <el-button type="primary" @click="handleBatchSubmit" :loading="batchSubmitting">确认更新</el-button>
      </template>
    </el-dialog>

    <!-- 高级搜索抽屉 -->
    <el-drawer v-model="showAdvancedQuery" title="高级搜索" size="450px" append-to-body>
      <el-form :model="advancedParams" label-position="top" style="padding: 0 10px;">
        <el-form-item
          v-for="col in advancedSearchFields"
          :key="col.columnName"
          :label="col.columnComment"
        >
          <!-- 级联选择 -->
          <el-cascader
            v-if="col.componentType === 'cascader'"
            v-model="advancedParams[col.columnName]"
            :options="fieldOptions[col.columnName] || []"
            :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          />
          <!-- 下拉选择 -->
          <el-select
            v-else-if="isOptionsField(col)"
            v-model="advancedParams[col.columnName]"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="opt in fieldOptions[col.columnName] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <!-- 日期范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'date' || col.componentType === 'date-picker' || col.componentType === 'date-range'"
            v-model="advancedParams[col.columnName + '_range']"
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
            v-model="advancedParams[col.columnName + '_range']"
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
            v-model="advancedParams[col.columnName + '_range']"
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
            v-model="advancedParams[col.columnName]"
            placeholder="选择时间"
            style="width: 100%"
          />
          <!-- 默认普通文本 -->
          <el-input
            v-else
            v-model="advancedParams[col.columnName]"
            :placeholder="'请输入' + col.columnComment"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item v-if="hasAuditStatus" label="审核状态">
          <el-select v-model="advancedParams.audit_status" placeholder="请选择审核状态" clearable style="width: 100%">
            <el-option label="待提交" value="0" />
            <el-option label="审核中" value="1" />
            <el-option label="已通过" value="2" />
            <el-option label="已驳回" value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div style="flex: auto">
          <el-button @click="handleAdvancedReset">重置</el-button>
          <el-button type="primary" @click="handleAdvancedQuery">查询</el-button>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch, computed, useSlots } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request, { download } from '@/utils/request'
import { listBusinessColumnSimple } from '@/api/lowCode/model'
import useMetadataStore from '@/store/modules/metadata'
import { getCustomDetailPage } from '@/api/lowCode/dynamicPage'
import DynamicRenderer from './DynamicRenderer.vue'

const customDetailRoutePath = ref('')
const metadataStore = useMetadataStore()

const slots = useSlots()
const hasOperation = computed(() => props.showOperations || !!slots.operation)


/**
 * 将数据类型映射为组件类型
 * @param {String} type - 数据类型 (String, number, Integer, Date, Boolean 等)
 * @returns {String} 对应的组件类型
 */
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

/**
 * 低代码自适应通用列表组件 LcList
 * 
 * 提供物理表自适应渲染、自定义 SQL 数据服务、左树联动过滤、顶部及高级搜索过滤、工具栏配置、弹窗挂载等完整列表表格模块功能。
 * 
 * Props 属性说明：
 * @property {String} tableName 物理主表名（如 'lc_order'）。传统物理表模式下必填。
 * @property {String} serviceCode 自定义 SQL 数据服务接口编码。自定义 SQL 接口模式下必填。
 * @property {String} formPath 表单操作关联的页面路径（如 '/dynamic/lc_cgd/form'）。
 * @property {String} formOpenType 表单打开方式：'dialog' (默认弹窗)、'router' (路由跳转)、'_blank' (新窗口打开)。
 * @property {Array} toolbarButtons 工具栏显示的按钮列表，可选值有：
 *   - 'add' - 新增
 *   - 'batchDelete' - 批量删除
 *   - 'batchSubmitReview' - 批量提审
 *   - 'batchAudit' - 批量审核
 *   - 'import' - 导入
 *   - 'export' - 导出
 *   - 'batchEdit' - 批量修改
 *   - 默认值：['add', 'batchDelete', 'batchSubmitReview', 'batchAudit', 'import', 'export', 'batchEdit', 'copy']
 * @property {Boolean} showTree 是否显示左侧分类/部门组织树面板（默认 false）。
 * @property {String} treeTableName 左侧分类树对应的后台表名（如 'sys_dept'）。
 * @property {String} treeRelationField 树节点选中时联动过滤右侧列表的参数键名（默认 'categoryId'）。
 * @property {Object} treeProps 树组件的 props 映射，默认 { label: 'label', children: 'children' }。
 * @property {String} treeTitle 左侧分类树面板顶端的中文标题（默认 '组织与分类架构'）。
 * @property {Array} customColumns 外部覆盖配置的列表展示列元数据。
 * @property {Array} customQueryColumns 外部覆盖配置的查询过滤列。
 * @property {Object} labelsMap 字段别名到中文标题的映射。
 * @property {String} viewType 列表展示风格，可选：'table' (默认表格样式)、'card' (卡片网格样式)。
 * @property {Boolean} showOperations 是否显示右侧行级操作按钮（默认 true）。
 * @property {Object} defaultQueryParams 默认附带的后台查询过滤条件参数对象。
 * @property {String} layoutMode 布局模式，可选：
 *   - 'standard' (默认) - 标准模式，适用于宽敞布局区域
 *   - 'compact' - 紧凑模式，适用于狭窄区域（如侧边栏、弹窗等）
 * 
 * Events 事件监听：
 * @event add / edit / copy / view 相关的表单触发事件
 * @event selection-change 表格多选行改变时派发
 * 
 * 【AI 使用指南 - layoutMode 选择规则】
 * 
 * 1. 使用 layout-mode="standard" 的场景（宽敞布局）：
 *    - 独立的列表页面，占据整个页面主内容区域
 *    - 全屏或接近全屏的展示
 *    - 有充足的水平空间（宽度 > 800px）
 *    - 需要展示较多数据列
 *    - 示例：<LcList :table-name="xxx" layout-mode="standard" />
 * 
 * 2. 使用 layout-mode="compact" 的场景（狭窄布局）：
 *    - 在侧边栏中嵌入列表
 *    - 在弹窗（Dialog）中展示列表
 *    - 在卡片（Card）组件中展示列表
 *    - 在分栏布局的窄列中展示
 *    - 水平空间有限的区域（宽度 < 600px）
 *    - 示例：<LcList :table-name="xxx" layout-mode="compact" />
 * 
 * 3. 默认行为：
 *    - 如果不指定 layoutMode，默认为 'standard'
 *    - 但 AI 应根据实际布局场景主动选择合适的模式
 * 
 * 【AI 决策示例】
 * ✓ 正确：在侧边栏中使用 <LcList layout-mode="compact" />
 * ✓ 正确：在独立页面使用 <LcList layout-mode="standard" />
 * ✗ 错误：在侧边栏中使用 <LcList layout-mode="standard" />（会导致内容拥挤）
 * ✗ 错误：在弹窗中使用 <LcList />（应显式指定为 compact）
 */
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
    default: () => ({ label: 'label', children: 'children', value: 'id' })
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
    default: 'card'
  },
  // 是否显示每一行/卡片默认的操作项
  showOperations: {
    type: Boolean,
    default: false
  },
  // 额外默认附带的后台查询过滤条件参数对象
  defaultQueryParams: {
    type: Object,
    default: () => ({})
  },
  // 工具栏显示的按钮列表，可选值：add (新增)、edit (修改)、batchDelete (批量删除)、batchSubmitReview (批量提审)、batchAudit (批量审核)、import (导入)、export (导出)、batchEdit (批量修改)
  toolbarButtons: {
    type: Array,
    default: () => ['add','edit','copy','batchDelete', 'batchSubmitReview', 'batchAudit', 'import', 'export', 'batchEdit']
  },
  // 是否显示高级搜索按钮
  showAdvanced: {
    type: Boolean,
    default: true
  },
  // 表格行/卡片操作列显示的按钮列表，可选值：edit (修改)、delete (删除)、submit (提交审核)、audit (审核)、view (查看)
  rowButtons: {
    type: Array,
    default: () => ['view', 'edit', 'delete', 'submit', 'audit']
  },
  // 是否显示查询区域
  showSearch: {
    type: Boolean,
    default: true
  },
  // 是否显示工具栏区域
  showToolbar: {
    type: Boolean,
    default: true
  },
  // 是否显示分页区域
  showPagination: {
    type: Boolean,
    default: true
  },
  // 默认每页查询数量
  pageSize: {
    type: Number,
    default: 10
  },
  // 布局模式：standard (标准模式)、compact (紧凑模式，适用于狭窄区域)
  layoutMode: {
    type: String,
    default: 'standard',
    validator: (value) => ['standard', 'compact'].includes(value)
  },
  // 新增/复制表单的额外数据，会在打开表单时透传给 DynamicRenderer → LcForm 的 extraData
  extraFormData: {
    type: Object,
    default: () => ({})
  }
})

const emit = defineEmits(['add', 'edit', 'copy', 'view', 'selection-change', 'row-click'])

const router = useRouter()
const loading = ref(false)
const showSearch = ref(props.showSearch)
const columns = ref([])
const dataList = ref([])
const total = ref(0)
const selectedRows = ref([])

// 左侧分类树相关状态
const isTreeCollapsed = ref(false)
const treeData = ref([])
const treeRef = ref(null)

// 搜索表单条件模型
const queryParams = reactive({
  pageNum: 1,
  pageSize: props.pageSize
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

// 导入相关状态
const importDialogVisible = ref(false)
const importLoading = ref(false)
const uploadRef = ref(null)
const importFile = ref(null)

// 批量操作状态
const showBatchDialog = ref(false)
const batchSubmitting = ref(false)
const batchForm = reactive({
  field: '',
  scope: 'selected',
  value: ''
})

// 高级搜索状态
const showAdvancedQuery = ref(false)
const advancedParams = reactive({})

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

// 可用于高级搜索的字段
const advancedSearchFields = computed(() => {
  return queryColumns.value.filter(col => {
    return !['id', 'audit_status'].includes(col.columnName)
  })
})

// 筛选出可用于过滤条件 (isQuery === 1) 的字段
const queryColumns = ref([])
// 筛选出可在列表 (isList === 1) 中呈现的字段
const listColumns = ref([])
// 各字段对应的备选项字典映射
const fieldOptions = reactive({})

// 处理 rowButtons，支持字符串数组和对象数组两种格式
const normalizedRowButtons = computed(() => {
  if (!props.rowButtons) return ['view', 'edit', 'delete', 'submit', 'audit']
  if (!Array.isArray(props.rowButtons)) return ['view', 'edit', 'delete', 'submit', 'audit']
  return props.rowButtons.map(btn => {
    if (typeof btn === 'string') {
      return { type: btn, label: getDefaultLabel(btn) }
    }
    return btn
  })
})

// 处理 toolbarButtons，支持字符串数组和对象数组两种格式
const normalizedToolbarButtons = computed(() => {
  if (!props.toolbarButtons) return ['add','edit','copy','batchDelete', 'batchSubmitReview', 'batchAudit', 'import', 'export', 'batchEdit']
  if (!Array.isArray(props.toolbarButtons)) return ['add','edit','copy','batchDelete', 'batchSubmitReview', 'batchAudit', 'import', 'export', 'batchEdit']
  return props.toolbarButtons.map(btn => {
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

// 判断行按钮是否应该显示
const shouldShowRowButton = (type, row) => {
  if (type === 'view') return true
  if (!canOperate) return false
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

// 根据按钮数量动态计算操作列宽度
const operationColumnWidth = computed(() => {
  const buttonCount = getButtonTypes(normalizedRowButtons).length
  if (props.layoutMode === 'compact') {
    // 紧凑模式下如果只有图标，每个按钮只需要大约 32px，再加上一些边距
    return Math.max(70, buttonCount * 32 + 10)
  }
  // 每个按钮大概需要 60px 宽度，再加上一些边距
  return Math.max(120, buttonCount * 60 + 20) // 最小 120px
})

// 是否有增删改查对应实体的入口
const canOperate = computed(() => {
  return !!(props.tableName || props.formPath)
})

// 左树节点点击联动逻辑：分类树节点结构为 { id, label, children }，列表过滤必须传 id
const handleTreeNodeClick = (nodeData) => {
  if (!nodeData) return
  const cfgValKey = props.treeProps && props.treeProps.value
  let selectedVal
  if (cfgValKey && cfgValKey !== 'label' && nodeData[cfgValKey] !== undefined && nodeData[cfgValKey] !== null) {
    selectedVal = nodeData[cfgValKey]
  } else {
    selectedVal = nodeData.id !== undefined && nodeData.id !== null ? nodeData.id : nodeData.value
  }
  queryParams[props.treeRelationField] = selectedVal
  handleQuery()
}

// 获取左树分类数据（默认走 /system/categoryTree/tree，仅 sys_dept / api_* 例外）
const loadTreeData = async () => {
  if (!props.showTree) return
  const treeSource = props.treeTableName || props.tableName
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
      params = { categoryType: `${treeSource}_${props.treeRelationField}` }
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
  
  // 1. 若 formPath 为空，优先使用自定义详情页路由；若都为空则使用默认的表单页
  if (!path) {
    if (customDetailRoutePath.value) {
      path = customDetailRoutePath.value
    } else if (props.tableName) {
      path = `/dynamic/${props.tableName}/form`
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

  if (props.formOpenType === 'dialog') {
    const rendererPath = path.split('?')[0]
    formDialog.title = mode === 'add' ? '新增数据' : mode === 'edit' ? '修改数据' : mode === 'copy' ? '复制数据' : '数据详情'
    formDialog.path = rendererPath
    formDialog.mode = mode
    formDialog.id = row.id || null
    formDialog.extraData = props.extraFormData || {}
    formDialog.open = true
  } else if (props.formOpenType === 'router') {
    router.push(getRoutePath(path))
  } else if (props.formOpenType === '_blank') {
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
          relateTable: props.tableName,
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
        return { id: parts[0], label: parts[1] || parts[0] }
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
        if (!props.customColumns && config.resParamsJson) {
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
    else if (props.tableName && !props.serviceCode) {
      const columnsData = await metadataStore.getBusinessColumns(props.tableName)
      if (columnsData) {
        columns.value = [...columnsData].sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
        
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
  if (props.showTree && props.treeRelationField) {
    delete queryParams[props.treeRelationField]
    if (treeRef.value) {
      treeRef.value.setCurrentKey(null)
    }
  }
  handleAdvancedReset()
  queryParams.pageNum = 1
  getList()
}

// 工具栏/操作列行为抛出
const handleAdd = () => openForm('add')
const handleView = (row) => openForm('view', row)
const handleEdit = (row) => openForm('edit', row)
const handleCopy = (row) => openForm('copy', row)
const handleToolbarCopy = () => {
  if (selectedRows.value.length === 1) {
    handleCopy(selectedRows.value[0])
  }
}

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
  const searchParams = { ...queryParams, ...(props.defaultQueryParams || {}) }
  download(`/lowCode/data/${actionTable}/export`, searchParams, `列表_${Date.now()}.xlsx`, { method: 'get' })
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

onMounted(async () => {
  await loadMetadata()
  await loadTreeData()
  await getList()
  await loadCustomDetailPage()
})

// 监听外层传入默认过滤参数变化
watch(() => props.defaultQueryParams, () => {
  handleQuery()
}, { deep: true })

watch(() => props.showSearch, (val) => {
  showSearch.value = val
})

watch(() => props.pageSize, (val) => {
  queryParams.pageSize = val || 10
  handleQuery()
})

// --- 导入功能实现 ---
const importUploadUrl = computed(() => {
  const table = getActionTableName()
  const baseUrl = import.meta.env.VITE_APP_BASE_API || ''
  return baseUrl + `/lowCode/data/${table}/import`
})

const handleImport = () => {
  importFile.value = null
  uploadRef.value?.clearFiles?.()
  importDialogVisible.value = true
}

const downloadTemplate = () => {
  const table = getActionTableName()
  if (!table) return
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
    const formData = new FormData()
    formData.append('file', importFile.value)
    const res = await request({
      url: `/lowCode/data/${table}/import`,
      method: 'post',
      data: formData,
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.code === 200) {
      ElMessage.success('数据导入成功')
      importDialogVisible.value = false
      getList()
    } else {
      ElMessage.error(res.msg || '数据导入失败')
    }
  } catch (e) {
    console.error('导入数据出错:', e)
    ElMessage.error('导入失败')
  } finally {
    importLoading.value = false
  }
}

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

defineExpose({ handleEdit, handleView, handleAdd })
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

  /* 整棵子树为一块，margin 落在兄弟节点之间 */
  > :deep(.el-tree-node) {
    margin-bottom: 10px;
  }

  > :deep(.el-tree-node:last-child) {
    margin-bottom: 0;
  }

  /* 子级整体左移，边框随层级缩进，而不是只增大卡片内 padding */
  :deep(.el-tree-node__children) {
    padding-left: 14px;
    margin-top: 10px;
    overflow: visible;
  }

  :deep(.el-tree-node__children > .el-tree-node) {
    margin-bottom: 10px;
  }

  :deep(.el-tree-node__children > .el-tree-node:last-child) {
    margin-bottom: 0;
  }

  :deep(.el-tree-node__content) {
    height: auto;
    min-height: 44px;
    padding: 12px 14px;
    border: 1px solid var(--el-border-color-light, #e4e7ed);
    border-radius: 8px;
    background: var(--el-bg-color, #fff);
    box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
    transition: border-color 0.2s ease, background-color 0.2s ease, box-shadow 0.2s ease;
  }

  :deep(.el-tree-node__content:hover) {
    background: var(--el-fill-color-light, #f5f7fa);
    border-color: var(--el-border-color, #dcdfe6);
  }

  :deep(.el-tree-node.is-current > .el-tree-node__content),
  :deep(.el-tree--highlight-current .el-tree-node.is-current > .el-tree-node__content) {
    background-color: var(--el-color-primary-light-9, #ecf5ff) !important;
    border-color: var(--el-color-primary, #409eff);
    color: var(--el-text-color-primary);
    box-shadow: none;
  }

  :deep(.el-tree-node__expand-icon) {
    flex-shrink: 0;
    color: var(--el-text-color-secondary, #909399);
    font-size: 14px;
    padding: 0 4px 0 0;
  }

  :deep(.el-tree-node__expand-icon.is-leaf) {
    color: transparent;
    cursor: default;
  }

  :deep(.el-tree-node__label) {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 14px;
    color: var(--el-text-color-primary);
    line-height: 1.4;
  }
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
  cursor: pointer;
  transition: all 0.3s ease;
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
