<template>
  <div class="lc-list-container" :class="`layout-${layoutMode}`">
    <div class="lc-list-layout">
      <!-- 0. ??????/????????-->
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
                :expand-on-click-node="false"
                highlight-current
                default-expand-all
                @node-click="handleTreeNodeClick"
                class="lc-tree-component"
              />
            </el-scrollbar>
          </div>
        </div>

      <!-- ???????????? -->
      <div 
        v-if="showTree"
        class="tree-toggle-handle" 
        :class="{ 'is-collapsed': isTreeCollapsed }"
        @click="isTreeCollapsed = !isTreeCollapsed"
      >
        <el-icon><component :is="isTreeCollapsed ? 'ArrowRight' : 'ArrowLeft'" /></el-icon>
      </div>

      <!-- ?????????????????-->
      <div class="lc-list-main">
        <!-- 1. ???????????? -->
        <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-if="showSearch && queryColumns.length > 0" class="query-form">
          <el-form-item
            v-for="col in queryColumns.filter(col => col.columnName !== treeRelationField).slice(0, 3)"
            :key="col.columnName"
            :label="col.columnComment"
            :prop="col.columnName"
          >
            <!-- ???????????? -->
            <el-cascader
              v-if="col.componentType === 'cascader'"
              v-model="queryParams[col.columnName]"
              :options="fieldOptions[col.columnName] || []"
              :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
              :placeholder="'?????' + col.columnComment"
              clearable
              style="width: 200px"
            />
            <!-- ??????????????? -->
            <el-select
              v-else-if="isOptionsField(col)"
              v-model="queryParams[col.columnName]"
              :placeholder="'?????' + col.columnComment"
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
            <!-- ????????? -->
            <el-date-picker
              v-else-if="col.componentType === 'date' || col.componentType === 'date-picker'"
              v-model="queryParams[col.columnName]"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="??????"
              style="width: 200px"
            />
            <!-- ???????????? -->
            <el-date-picker
              v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker'"
              v-model="queryParams[col.columnName]"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="?????????"
              style="width: 200px"
            />
            <!-- ????????? -->
            <el-time-picker
              v-else-if="col.componentType === 'time-picker'"
              v-model="queryParams[col.columnName]"
              value-format="HH:mm:ss"
              placeholder="??????"
              style="width: 200px"
            />
            <!-- ??????????? -->
            <el-time-select
              v-else-if="col.componentType === 'time-select'"
              v-model="queryParams[col.columnName]"
              placeholder="??????"
              style="width: 200px"
            />
            <!-- ?????????????-->
            <el-input
              v-else
              v-model="queryParams[col.columnName]"
              :placeholder="'????? + col.columnComment"
              clearable
              style="width: 200px"
              @keyup.enter="handleQuery"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">???</el-button>
            <el-button icon="Refresh" @click="resetQuery">???</el-button>
            <el-button type="info" plain icon="Search" @click="showAdvancedQuery = true" v-if="showAdvanced && queryColumns.length > 3">??????</el-button>
          </el-form-item>
        </el-form>

        <!-- 2. ?????-->
        <div v-if="showToolbar" class="table-toolbar">
          <div class="toolbar-left-actions">
            <slot name="toolbar" :selectedRows="selectedRows">
              <el-button type="primary" icon="Plus" @click="handleAdd" v-if="canOperate && getButtonTypes(normalizedToolbarButtons).includes('add')">
                {{ normalizedToolbarButtons.find(b => b.type === 'add')?.label || '???' }}
              </el-button>
              <el-button type="primary" plain icon="DocumentCopy" :disabled="selectedRows.length !== 1" @click="handleToolbarCopy" v-if="canOperate && getButtonTypes(normalizedToolbarButtons).includes('copy')">
                {{ normalizedToolbarButtons.find(b => b.type === 'copy')?.label || '???' }}
              </el-button>
              <el-button type="danger" icon="Delete" :disabled="selectedRows.length === 0" @click="handleBatchDelete" v-if="canOperate && getButtonTypes(normalizedToolbarButtons).includes('batchDelete')">
                {{ normalizedToolbarButtons.find(b => b.type === 'batchDelete')?.label || '??????' }}
              </el-button>
              <el-button type="success" plain icon="Promotion" :disabled="selectedRows.length === 0" @click="handleBatchSubmitReview" v-if="canOperate && hasAuditStatus && getButtonTypes(normalizedToolbarButtons).includes('batchSubmitReview')">
                {{ normalizedToolbarButtons.find(b => b.type === 'batchSubmitReview')?.label || '??????' }}
              </el-button>
              <el-button type="warning" plain icon="Checked" :disabled="selectedRows.length === 0" @click="handleBatchAudit" v-if="canOperate && hasAuditStatus && getButtonTypes(normalizedToolbarButtons).includes('batchAudit')">
                {{ normalizedToolbarButtons.find(b => b.type === 'batchAudit')?.label || '??????' }}
              </el-button>
              <el-button type="info" plain icon="Upload" @click="handleImport" v-if="canOperate && getButtonTypes(normalizedToolbarButtons).includes('import')">
                {{ normalizedToolbarButtons.find(b => b.type === 'import')?.label || '???' }}
              </el-button>
              <el-button type="warning" icon="Download" @click="handleExport" v-if="canOperate && getButtonTypes(normalizedToolbarButtons).includes('export')">
                {{ normalizedToolbarButtons.find(b => b.type === 'export')?.label || '???' }}
              </el-button>
              <el-button type="primary" plain icon="Operation" @click="showBatchDialog = true" v-if="canOperate && getButtonTypes(normalizedToolbarButtons).includes('batchEdit')">
                {{ normalizedToolbarButtons.find(b => b.type === 'batchEdit')?.label || '??????' }}
              </el-button>
            </slot>
          </div>
        </div>

        <!-- 3. ??????????????? el-card????????el-table???????????????????????? -->
        <div class="data-view-wrapper" v-loading="loading">
          <el-row :gutter="20" class="card-view-list">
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
                <div class="card-content-click-area" @click="handleCardClick(row)" @dblclick.stop="canOperate && shouldShowRowButton('edit', row) && handleEdit(row)">
                  <div class="card-header-title">
                    {{ listColumns.length > 0 ? (isOptionsField(listColumns[0]) ? getLabel(fieldOptions[listColumns[0].columnName], row[listColumns[0].columnName]) : (row[listColumns[0].columnName] !== null ? row[listColumns[0].columnName] : ('??? ID: ' + row.id))) : ('??? ID: ' + row.id) }}
                  </div>
                  <div class="card-fields">
                    <div v-for="col in listColumns.slice(1, 5)" :key="col.columnName" class="card-field-line">
                      <span class="card-field-label">{{ col.columnComment }}: </span>
                      <span class="card-field-value">
                        <span v-if="isOptionsField(col)">{{ getLabel(fieldOptions[col.columnName], row[col.columnName]) }}</span>
                        <span v-else>{{ row[col.columnName] !== null ? row[col.columnName] : '-' }}</span>
                      </span>
                    </div>
                  </div>
                </div>
                <!-- ?????????????????.card-actions -->
                <div v-if="hasCardActions" class="card-actions">
                  <slot name="operation" :row="row">
                    <el-button
                      v-if="canOperate && shouldShowRowButton('edit', row)"
                      type="primary"
                      plain
                      size="small"
                      icon="Edit"
                      @click.stop="handleEdit(row)"
                    >
                      ???
                    </el-button>
                    <template v-for="btn in normalizedRowButtons" :key="btn.type || btn">
                      <el-button
                        v-if="(btn.type || btn) !== 'edit' && shouldShowRowButton(btn.type || btn, row)"
                        link
                        :type="getButtonType(btn.type || btn)"
                        :icon="getButtonIcon(btn.type || btn)"
                        :title="btn.label || getDefaultLabel(btn.type || btn)"
                        @click.stop="handleRowAction(btn.type || btn, row)"
                      >
                        {{ btn.label || getDefaultLabel(btn.type || btn) }}
                      </el-button>
                    </template>
                  </slot>
                </div>
              </el-card>
            </el-col>
            <el-col v-if="dataList.length === 0" :span="24">
              <el-empty description="?????????????????" />
            </el-col>
          </el-row>
        </div>

        <!-- 4. ?????? -->
        <pagination
          v-show="showPagination && total > 0"
          :total="total"
          v-model:page="queryParams.pageNum"
          v-model:limit="queryParams.pageSize"
          @pagination="getList"
        />
      </div>
    </div>

    <!-- 5. ????????? -->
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

    <!-- ?????? -->
    <el-dialog v-model="importDialogVisible" title="??????" width="500px" append-to-body destroy-on-close>
      <div class="import-area" style="text-align: center; padding: 10px 0;">
        <el-button icon="Download" @click="downloadTemplate" style="margin-bottom:15px">??????</el-button>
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
          <div class="el-upload__text">??????????????em>??????</em></div>
          <template #tip>
            <div class="el-upload__tip text-center">??? .xlsx .xls .csv ???</div>
          </template>
        </el-upload>
      </div>
      <template #footer>
        <el-button @click="importDialogVisible = false">???</el-button>
        <el-button type="primary" @click="handleImportSubmit" :loading="importLoading">??????</el-button>
      </template>
    </el-dialog>

    <!-- ????????? -->
    <el-dialog v-model="showBatchDialog" title="??????" width="500px" append-to-body destroy-on-close>
      <el-form :model="batchForm" label-width="110px">
        <el-form-item label="??????">
          <el-select v-model="batchForm.field" placeholder="?????????????????" style="width:100%" @change="batchForm.value = ''">
            <el-option
              v-for="col in batchFields"
              :key="col.columnName"
              :label="col.columnComment"
              :value="col.columnName"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="??????">
          <el-radio-group v-model="batchForm.scope">
            <el-radio value="selected">???????({{ selectedRows.length }}??</el-radio>
            <el-radio value="all">?????? ({{ total }}??</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="????? v-if="batchForm.field">
          <!-- ???????????????????-->
          <el-select
            v-if="isOptionsField(getBatchFieldCol(batchForm.field))"
            v-model="batchForm.value"
            placeholder="?????"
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
            placeholder="??????"
            style="width: 100%"
          />
          <el-date-picker
            v-else-if="getBatchFieldCol(batchForm.field).componentType === 'datetime' || getBatchFieldCol(batchForm.field).componentType === 'datetime-picker'"
            v-model="batchForm.value"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="?????????"
            style="width: 100%"
          />
          <el-input
            v-else
            v-model="batchForm.value"
            placeholder="????????
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showBatchDialog = false">???</el-button>
        <el-button type="primary" @click="handleBatchSubmit" :loading="batchSubmitting">??????</el-button>
      </template>
    </el-dialog>

    <!-- ????????? -->
    <el-drawer v-model="showAdvancedQuery" title="??????" size="450px" append-to-body>
      <el-form :model="advancedParams" label-position="top" style="padding: 0 10px;">
        <el-form-item
          v-for="col in advancedSearchFields"
          :key="col.columnName"
          :label="col.columnComment"
        >
          <!-- ?????? -->
          <el-cascader
            v-if="col.componentType === 'cascader'"
            v-model="advancedParams[col.columnName]"
            :options="fieldOptions[col.columnName] || []"
            :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
            :placeholder="'?????' + col.columnComment"
            clearable
            style="width: 100%"
          />
          <!-- ?????? -->
          <el-select
            v-else-if="isOptionsField(col)"
            v-model="advancedParams[col.columnName]"
            :placeholder="'?????' + col.columnComment"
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
          <!-- ????????? -->
          <el-date-picker
            v-else-if="col.componentType === 'date' || col.componentType === 'date-picker' || col.componentType === 'date-range'"
            v-model="advancedParams[col.columnName + '_range']"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="??
            start-placeholder="???????
            end-placeholder="??????"
            style="width: 100%"
          />
          <!-- ???????????? -->
          <el-date-picker
            v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker' || col.componentType === 'datetime-range'"
            v-model="advancedParams[col.columnName + '_range']"
            type="datetimerange"
            value-format="YYYY-MM-DD HH:mm:ss"
            range-separator="??
            start-placeholder="???????
            end-placeholder="??????"
            style="width: 100%"
          />
          <!-- ????????? -->
          <el-time-picker
            v-else-if="col.componentType === 'time-picker' || col.componentType === 'time-range'"
            v-model="advancedParams[col.columnName + '_range']"
            is-range
            value-format="HH:mm:ss"
            range-separator="??
            start-placeholder="???????
            end-placeholder="??????"
            style="width: 100%"
          />
          <!-- ??????????? -->
          <el-time-select
            v-else-if="col.componentType === 'time-select'"
            v-model="advancedParams[col.columnName]"
            placeholder="??????"
            style="width: 100%"
          />
          <!-- ??????????-->
          <el-input
            v-else
            v-model="advancedParams[col.columnName]"
            :placeholder="'????? + col.columnComment"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item v-if="hasAuditStatus" label="???????>
          <el-select v-model="advancedParams.audit_status" placeholder="???????????? clearable style="width: 100%">
            <el-option label="????? value="0" />
            <el-option label="????? value="1" />
            <el-option label="?????" value="2" />
            <el-option label="????? value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div style="flex: auto">
          <el-button @click="handleAdvancedReset">???</el-button>
          <el-button type="primary" @click="handleAdvancedQuery">???</el-button>
        </div>
      </template>
    </el-drawer>
  </div>
</template>